package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.GearText;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.LightStreak;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.4.29: Light Streak. From Nascent Soul the body becomes a streak of light and crosses the land on its own to a place
 * from the Wanderer's Journal or to typed coordinates. Server driven (Fable, handoff 63): a relative teleport each tick
 * (smooth on the client, and the client's own moves are ignored meanwhile), no gravity, one absolute teleport a second.
 * Full speed while the chunk two ahead is loaded, else the floor speed: no tickets, so it never makes land it leaves
 * behind. Breaks on a blow, dry qi, death, a change of level, leaving, riding, sleeping or crouching. Numbers in core.
 */
public final class Streak {
	private Streak() {}

	static final String S = GearText.S;

	static final class Run {
		final double tx, tz;
		final double full, floor, perBlock;
		final Map<Long, Integer> base = new HashMap<>();   // generator height of chunks not loaded, by chunk
		int ticks, hover;
		Run(double tx, double tz, double tau) {
			this.tx = tx; this.tz = tz;
			full = LightStreak.speed(tau) / 20; floor = LightStreak.floor(tau) / 20; perBlock = LightStreak.costPerBlock(tau);
		}
	}

	static final Map<UUID, Run> RUNS = new HashMap<>();

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Streak::tick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			// the climb may graze rock: that is not a blow (Fable 66, S1)
			if (taken > 0 && entity instanceof ServerPlayer p && RUNS.containsKey(p.getUUID())
					&& !source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)) stop(p, "hit");
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> { if (entity instanceof ServerPlayer p) end(p, false); });
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((p, from, to) -> { if (RUNS.containsKey(p.getUUID())) stop(p, "world"); });
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.LEAVE.register(p -> end(p, true));   // Fable audit S5: server thread, before the save
		// single player reuses the game across worlds
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> RUNS.clear());
		// a player who left mid-streak before 2.4.29's guard (or a crash) must not stay weightless
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> { if (h.player.isNoGravity()) h.player.setNoGravity(false); });
	}

	public static boolean active(ServerPlayer p) { return RUNS.containsKey(p.getUUID()); }

	/** Why this player cannot streak to (x, z) now, encoded, or null. */
	static String why(ServerPlayer p, Cultivator c, double tau, double x, double z, double cost) {
		if (!LightStreak.open(tau)) return Lang.k(S + "why.realm");
		if (p.level().dimension() != Level.OVERWORLD) return Lang.k(S + "why.world");
		// a streak climbs straight up from where it starts: never through a roof (Fable 66, S1)
		if (!p.level().canSeeSky(p.blockPosition())) return Lang.k(S + "why.sky");
		if (Gates.gateName(p) != null || c.chained > 0 || p.isPassenger() || p.isSleeping() || p.isSpectator() || RUNS.containsKey(p.getUUID())) return Lang.k(S + "why.busy");
		double d = Math.hypot(x - p.getX(), z - p.getZ());
		if (d < LightStreak.MIN_DIST) return Lang.k(S + "why.near");
		if (d > LightStreak.MAX_DIST || !p.level().getWorldBorder().isWithinBounds(x, z)) return Lang.k(S + "why.far", LightStreak.MAX_DIST);
		if (fuel(c) < cost) return Lang.k(S + "why.qi_short", (long) Math.ceil(cost));
		return null;
	}

	/** Become light and set off toward (x, z). */
	public static void start(ServerPlayer p, double x, double z) {
		Cultivator c = ServerLogic.get(p);
		double tau = Rules.derive(c).tau;
		x = Math.floor(x) + 0.5; z = Math.floor(z) + 0.5;
		double d = Math.hypot(x - p.getX(), z - p.getZ());
		String why = why(p, c, tau, x, z, d * LightStreak.costPerBlock(tau));
		// an encoded argument may not carry arguments of its own: decode the reason first
		if (why != null) { ServerLogic.say(p, Lang.k(S + "stopped", V6Logic.of(why).getString())); return; }
		var ab = p.getAbilities();
		if (ab.flying) { ab.flying = false; p.onUpdateAbilities(); }
		p.setNoGravity(true);
		p.resetFallDistance();
		RUNS.put(p.getUUID(), new Run(x, z, tau));
		p.sendOverlayMessage(V6Logic.of(Lang.k(S + "start", Math.round(d))));
		p.level().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.15);
	}

	/** The streak breaks, with a reason (an encoded why key's tail). */
	public static void stop(ServerPlayer p, String why) {
		if (!end(p, false)) return;
		// never left inside rock: up onto the top of this column
		ServerLevel lv = p.level();
		if (!lv.noCollision(p)) {
			int bx = p.getBlockX(), bz = p.getBlockZ();
			p.teleportTo(bx + 0.5, lv.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz) + 0.0, bz + 0.5);
		}
		if (!p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
		ServerLogic.say(p, Lang.k(S + "stopped", Lang.k(S + "why." + why)));
	}

	/** Ends the run without a word; true if there was one. */
	static boolean end(ServerPlayer p, boolean quiet) {
		Run r = RUNS.remove(p.getUUID());
		if (r == null) return false;
		p.setNoGravity(false);
		p.resetFallDistance();
		return true;
	}

	static double fuel(Cultivator c) {
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) return c.qi;
		if (c.path().martial() && !c.ascended) return c.mxp;
		return Double.MAX_VALUE;
	}

	/** Spends the cost of a stretch; false when the store ran dry. */
	static boolean spend(Cultivator c, double cost) {
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) { c.qi -= cost; if (c.qi <= 0) { c.qi = 0; return false; } }
		else if (c.path().martial() && !c.ascended) { c.mxp -= cost; if (c.mxp <= 0) { c.mxp = 0; return false; } }
		return true;
	}

	static void tick(MinecraftServer server) {
		if (RUNS.isEmpty()) return;
		for (Iterator<Map.Entry<UUID, Run>> it = new ArrayList<>(RUNS.entrySet()).iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Run> e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			if (p == null) { RUNS.remove(e.getKey()); continue; }
			step(p, e.getValue());
		}
	}

	static void step(ServerPlayer p, Run r) {
		ServerLevel lv = p.level();
		if (p.isPassenger() || p.isSleeping() || p.isSpectator()) { stop(p, "busy"); return; }
		if (p.isShiftKeyDown() && r.ticks > 10) { stop(p, "cancel"); return; }
		r.ticks++;
		double dx = r.tx - p.getX(), dz = r.tz - p.getZ(), left = Math.hypot(dx, dz);
		double ux = left > 1e-6 ? dx / left : 0, uz = left > 1e-6 ? dz / left : 0;
		// full speed while the land two chunks ahead is loaded; else the floor
		double ahead = Math.max(32, 2 * r.full);
		boolean loaded = loaded(lv, p.getX() + ux * Math.min(left, ahead), p.getZ() + uz * Math.min(left, ahead));
		double v = Math.min(left, loaded ? r.full : r.floor);
		// the height: above the highest ground on the next stretch, coming down at the end
		double y = p.getY(), want;
		boolean landing = left <= Math.max(48, 3 * v);
		if (landing) {
			Integer g = ground(lv, r, r.tx, r.tz, true);
			want = g == null ? y : g;
			// never down into a hill on the way in: keep over the ground still between here and the place
			for (double k = 8; k < left - 4; k += 8) {
				Integer h = ground(lv, r, p.getX() + ux * k, p.getZ() + uz * k, false);
				if (h != null) want = Math.max(want, h + 2);
			}
		} else {
			int top = Integer.MIN_VALUE;
			for (double k = Math.min(8, left); k <= Math.min(left, Math.max(48, 3 * v)); k += 8) {
				Integer g = ground(lv, r, p.getX() + ux * k, p.getZ() + uz * k, false);
				if (g != null) top = Math.max(top, g);
			}
			Integer here = ground(lv, r, p.getX(), p.getZ(), false);
			if (here != null) top = Math.max(top, here);
			want = top == Integer.MIN_VALUE ? y : top + LightStreak.CRUISE;
		}
		want = Math.min(want, lv.getMaxY() - 2);
		double up = Math.max(3, v), down = Math.max(1.5, v * 0.6);
		double my = Math.max(-down, Math.min(up, want - y));
		// pay for the stretch
		if (!spend(ServerLogic.get(p), v * r.perBlock)) { stop(p, "qi"); return; }
		p.resetFallDistance();
		if (v < 1e-3 && Math.abs(my) < 0.05) {
			// over the place: set down once the ground there is known (it may still be loading)
			if (landing && (ground(lv, r, r.tx, r.tz, true) != null || ++r.hover > 200)) arrive(p, r);
			return;
		}
		p.teleportRelative(ux * v, my, uz * v);
		if (r.ticks % 20 == 0) p.teleportTo(p.getX(), p.getY(), p.getZ());
		lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 6, 0.25, 0.5, 0.25, 0.02);
		if (r.ticks % 3 == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 3, 0.3, 0.5, 0.3, 0.05);
	}

	static void arrive(ServerPlayer p, Run r) {
		end(p, true);
		ServerLevel lv = p.level();
		Integer g = ground(lv, r, r.tx, r.tz, true);
		p.teleportTo(r.tx, g == null ? p.getY() : g, r.tz);
		p.resetFallDistance();
		if (g == null) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
		lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.15);
		p.sendOverlayMessage(V6Logic.of(Lang.k(S + "arrive")));
	}

	static boolean loaded(ServerLevel lv, double x, double z) {
		return lv.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) != null;
	}

	/**
	 * The ground at (x, z): the height map where the chunk is loaded, else (when exact is false) the generator's guess
	 * for the chunk, kept per chunk. Null when exact is asked of land not loaded.
	 */
	static Integer ground(ServerLevel lv, Run r, double x, double z, boolean exact) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		var ch = lv.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
		if (ch != null) return ch.getHeight(Heightmap.Types.MOTION_BLOCKING, bx & 15, bz & 15) + 1;
		if (exact) return null;
		long key = ((long) (bx >> 4) << 32) ^ ((bz >> 4) & 0xFFFFFFFFL);
		return r.base.computeIfAbsent(key, k -> {
			var src = lv.getChunkSource();
			return src.getGenerator().getBaseHeight(((bx >> 4) << 4) + 8, ((bz >> 4) << 4) + 8, Heightmap.Types.WORLD_SURFACE_WG, lv, src.randomState());
		});
	}

	/* ------------------------------------------------------------------ choosing where */

	/** The places menu: recorded places, nearest first, each with its distance. */
	public static void places(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		double tau = Rules.derive(c).tau;
		SectLife.Talk t = new SectLife.Talk(Lang.k(S + "title"), null);
		List<WorldData.Site> all = Journal.places(SectLife.data(p), c);
		all.sort(Comparator.comparingDouble(s -> Journal.dist(p, s)));
		if (!LightStreak.open(tau)) t.say(Lang.k(S + "locked"));
		else if (p.level().dimension() != Level.OVERWORLD) t.say(Lang.k(S + "why.world"));
		else if (all.isEmpty()) t.say(Lang.k(Journal.P + "empty"));
		else {
			t.say(Lang.k(S + "choose"));
			for (int i = 0; i < Math.min(Journal.LIST, all.size()); i++) {
				WorldData.Site s = all.get(i);
				long d = Math.round(Journal.dist(p, s));
				t.opt(Lang.k(S + "line", Journal.name(s), Lang.k(Journal.P + "kind." + Journal.kind(s)), d), null, d >= LightStreak.MIN_DIST, q -> start(q, s.x, s.z));
			}
		}
		SectLife.show(p, t);
	}

	/** An action from the screen: "places", "stop", or "x,z". */
	public static void act(ServerPlayer p, String arg) {
		if ("places".equals(arg)) { places(p); return; }
		if ("stop".equals(arg)) { stop(p, "cancel"); return; }
		String[] xz = arg.split(",");
		try {
			if (xz.length == 2) { start(p, Double.parseDouble(xz[0].trim()), Double.parseDouble(xz[1].trim())); return; }
		} catch (NumberFormatException ignored) {}
		ServerLogic.say(p, Lang.k(S + "stopped", V6Logic.of(Lang.k(S + "why.busy")).getString()));
	}
}
