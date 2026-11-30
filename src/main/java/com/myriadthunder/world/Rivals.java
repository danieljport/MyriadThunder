package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rival disciples (2.4.5): patrols of a sect's sworn rival on shared roads, and the raiders of a sect war (the
 * Director asks through Hooks.rivals). They are bodies only, never saved and never on a roster: they hunt the
 * members of the sect they came against, run at a quarter of their health, and leave the field when their time is up.
 * Felling one pays contribution to a member of the sect it came against, or of its rival.
 */
public final class Rivals {
	private Rivals() {}

	static final String P = Lang.NS + "sig.";
	private static final Map<UUID, Long> NEXT = new HashMap<>();
	private static volatile MinecraftServer server;

	public static void init() { Hooks.rivals = Rivals::spawn; }

	public static void clear() { NEXT.clear(); server = null; }

	/** The Director's sect wars: raiders of r.sect() against a camp of r.againstSect(). Returns how many came. */
	static int spawn(Hooks.RivalSpawnRequest r) {
		MinecraftServer s = server;
		if (s == null || Data.sect(r.sect()) == null) return 0;
		ServerLevel lv = s.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(r.dimension())));
		if (lv == null) return 0;
		ServerPlayer p = s.getPlayerList().getPlayer(r.player());
		return spawn(lv, p, r.sect(), r.againstSect(), r.count(), r.tau(), r.x(), r.z(), true);
	}

	/** Stand count disciples of sect around (x, z), against the sect `against`. */
	public static int spawn(ServerLevel lv, ServerPlayer p, String sect, String against, int count, double tau, double x, double z, boolean war) {
		RandomSource rnd = lv.getRandom();
		Data.Sect S = Data.sect(sect);
		int came = 0;
		for (int i = 0; i < count; i++) {
			int bx = (int) Math.floor(x + rnd.nextInt(7) - 3), bz = (int) Math.floor(z + rnd.nextInt(7) - 3);
			if (!lv.hasChunk(bx >> 4, bz >> 4)) continue;
			int by = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
			Npc n = Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
			if (n == null) continue;
			n.temp = true;
			n.rival = sect; n.against = against; n.war = war;
			n.tau = Sects.rivalTau(tau, rnd.nextDouble());
			n.lifeEnd = lv.getGameTime() + (war ? Sects.WAR_LIFE : Sects.RIVAL_LIFE);
			n.setSkin(sect + "_rival_" + (rnd.nextDouble() < 0.4 ? "f" : "m"));
			n.setCustomName(V6Logic.tx(P + "rival.name", Lang.k(Lang.NS + "sect." + sect)).withStyle(ChatFormatting.RED));
			if (S != null && !S.body()) {
				Data.WeaponKind k = "sword".equals(sect) || "taijisword".equals(sect) ? Data.WeaponKind.SWORD : Data.WeaponKind.values()[rnd.nextInt(3)];
				n.setItemSlot(EquipmentSlot.MAINHAND, Wares.weapon(k, 0));
				n.setDropChance(EquipmentSlot.MAINHAND, 0);
			}
			if (war) n.addTag(Director.WAR_TAG);
			n.snapTo(bx + 0.5, by, bz + 0.5, rnd.nextFloat() * 360, 0);
			if (!lv.addFreshEntity(n)) continue;
			if (p != null && foe(n, p)) n.setTarget(p);
			came++;
		}
		return came;
	}

	/** Whether this rival disciple sets on t unprovoked. */
	public static boolean foe(Npc n, LivingEntity t) {
		if (!(t instanceof ServerPlayer p) || p.isCreative() || p.isSpectator()) return false;
		Cultivator c = ServerLogic.get(p);
		return c.created && Sects.rivalFoe(c, n.rival, n.against);
	}

	/** Each AI step of a rival: leave when its time is up, run when beaten, slip away once clear. */
	public static void step(Npc n, ServerLevel lv) {
		long now = lv.getGameTime();
		if (now > n.lifeEnd && (n.getTarget() == null || now > n.lifeEnd + 20 * 60)) { n.discard(); return; }
		if (!n.fleeing && n.getHealth() < n.getMaxHealth() * Sects.RIVAL_FLEE) {
			n.fleeing = true;
			n.fledAt = now;
			tell(n, lv, P + "rival.flees");
		}
		if (!n.fleeing) return;
		LivingEntity from = n.getTarget() != null ? n.getTarget() : n.getLastHurtByMob();
		n.setTarget(null);
		if (n.getNavigation().isDone() || (now - n.fledAt) % 20 == 0) {
			Vec3 away = from == null ? null : DefaultRandomPos.getPosAway(n, 16, 7, from.position());
			if (away != null) n.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
		}
		ServerPlayer near = lv.getNearestPlayer(n, 24) instanceof ServerPlayer q ? q : null;
		if (now - n.fledAt > 20 * 12 || (near == null && now - n.fledAt > 20 * 3)) {
			tell(n, lv, P + "rival.escaped");
			n.discard();
		}
	}

	private static void tell(Npc n, ServerLevel lv, String key) {
		for (ServerPlayer q : lv.players()) if (q.distanceToSqr(n) < 32 * 32) q.sendOverlayMessage(V6Logic.tx(key, Lang.k(Lang.NS + "sect." + n.rival)).withStyle(ChatFormatting.GRAY));
	}

	/** A rival disciple has fallen: contribution to the one who felled it, or the thanks of the sect it raided. */
	public static void died(Npc n, DamageSource src) {
		SectEventRun.spyDied(n, src);   // 2.4.57: a spy of the night's event
		if (n.war) SectRelations.fell(n.rival, n.against);   // 2.4.14: a raider lost counts against its side in a declared war
		if (!(src.getEntity() instanceof ServerPlayer p)) return;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		SectRelations.deed(c.sect, n.rival);
		SectSpies.felled(c, n.rival);
		String sect = Lang.k(Lang.NS + "sect." + n.rival);
		if (Sects.paysMerit(c, n.rival, n.against)) {
			double v = Sects.rivalMerit(Rules.derive(c).tau, n.war);
			Rules.addMerit(c, v);
			ServerLogic.say(p, Lang.k(P + "rival.merit", sect, Math.round(v * Sects.meritMult(c))));
		} else if (n.war && n.against != null && Data.sect(n.against) != null && !n.rival.equals(c.sect)) {
			c.rep.merge(n.against, 3.0, Double::sum);
			ServerLogic.say(p, Lang.k(P + "rival.thanks", sect, Lang.k(Lang.NS + "sect." + n.against)));
		}
	}

	/** Patrols: every five minutes a member out on shared ground may meet disciples of their sect's rival. */
	public static void tick(MinecraftServer s) {
		server = s;
		ServerLevel lv = s.overworld();
		long now = lv.getGameTime();
		if (now % 100 != 37) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		for (ServerPlayer p : ServerLogic.players(s)) {
			if (p.level() != lv || p.isSpectator() || p.isCreative() || !p.isAlive()) continue;
			Long next = NEXT.get(p.getUUID());
			if (next == null) { NEXT.put(p.getUUID(), now + Sects.PATROL_EVERY); continue; }
			if (now < next) continue;
			NEXT.put(p.getUUID(), now + Sects.PATROL_EVERY);
			Cultivator c = ServerLogic.get(p);
			if (!c.created) continue;
			Rules.D dd = Rules.derive(c);
			if (!Sects.patrolled(c, dd.tau) || Gates.busy(p) || d.siteAt(p.getBlockX(), p.getBlockZ()) != null) continue;
			String rival = Data.sect(c.sect).rival();
			if (!shared(d, rival, c.sect, p.getX(), p.getZ()) || lv.getRandom().nextDouble() >= Sects.PATROL_ODDS) continue;
			int[] at = Director.ground(lv, d, p.getX(), p.getZ(), p.getBlockY(), 20, 36, lv.getRandom().nextLong(), 2);
			if (at == null) continue;
			int came = spawn(lv, p, rival, c.sect, Sects.patrolSize(lv.getRandom().nextDouble()), dd.tau, at[0] + 0.5, at[2] + 0.5, false);
			if (came == 0) continue;
			NEXT.put(p.getUUID(), now + Sects.PATROL_GAP);
			ServerLogic.say(p, Lang.k(P + "rival.patrol", Lang.k(Lang.NS + "sect." + rival)));
		}
	}

	/** Shared ground: within reach of a sect or camp of the rival, or near one's own sect when the rival stands anywhere. */
	static boolean shared(WorldData d, String rival, String own, double x, double z) {
		boolean rivalAnywhere = false, home = false;
		for (WorldData.Site st : d.sites) {
			if (st.sect == null) continue;
			if (st.sect.equals(rival) && (st.kind.equals("sect") || st.kind.equals("camp"))) {
				if (st.dist(x, z) < Sects.SHARED_NEAR) return true;
				rivalAnywhere = true;
			}
		}
		WorldData.Site h = Sites.homeOf(d, own); // the Brotherhood's home is its great camp
		if (h != null && h.dist(x, z) < Sects.HOME_NEAR) home = true;
		return rivalAnywhere && home;
	}
}
