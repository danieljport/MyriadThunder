package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2.5.1.5: a life begins in a town (Daniel, 2026-11-25: "making the player spawn in a town, even if the town is not at 0,0";
 * 2026-11-27: "randomise where they start", and the same for a new life). The world's spawn stays where the sects were sited
 * from, so no site moves. A character who joins with no life begun, and a character who begins a new life (old age,
 * ascension), is set down in a town that keeps sect offices, picked by chance, in front of its fountain or its town hall, as
 * soon as that place is built (in a new world the first character's town has its plan drawn before any other place's is asked
 * for, so that is some seconds after the world is made). The spot becomes their spawn point: they wake there if they fall
 * before they have a bed (a bed's own claim replaces it). A sect office's recruiter can measure them there at once, which is
 * what shows the root and the body.
 *
 * Only a life that is still new is moved. The first life of a character who joins: at most a few minutes old, with no sect and
 * no bed, still near the world's spawn, in the overworld and not riding (so that no life begun before this rule is ever
 * moved). A later life: at most a few minutes old, with no sect, in the overworld, wherever the last one ended and bed or no
 * bed. Anyone who has settled while the town was being built stays where they are, and nothing is tried again. It is done
 * once for each life (a flag on the cultivator), and only where there is such a town: a world sited before the ward towns
 * (plan generation 16) has none, and its characters stay where they are as before.
 */
public final class StartTown {
	private StartTown() {}

	static final String P = Lang.NS + "entry.";
	/** The flags (kept apart from the Codex's entries): waiting to be set down, and done with it. */
	static final String WAIT = "start.wait", DONE = "start.done";
	/**
	 * The flag of a life. The first life keeps the names it had in 2.5.1.5; a later life adds its number, so that a life that
	 * has been set down never stops the next one from being (the Codex is carried from life to life).
	 */
	static String key(Cultivator c, String base) { return c.lives <= 1 ? base : base + "." + c.lives; }
	/**
	 * How long a character waits for the town to be drawn and built, in ticks, in one visit (time spent dead does not count);
	 * after it they stay where they are. The town is ready in seconds, so this is only the end of the road for a world where it
	 * cannot be built, and it is the same five minutes a life stays new for.
	 */
	static final int PATIENCE = 20 * 300;
	/** A life older than this many seconds of play has settled; so has a first life that has walked this many blocks from the spawn. */
	static final int NEW_SECONDS = 300, NEAR_SPAWN = 300;
	/** How far they are set down from the middle of the fountain, or from the town hall's wall: clear of the rim, the bell and the stalls. */
	public static final int FRONT = 7;
	/** The client tests that run scripted scenarios by the spawn switch the move off; the tour of the move itself switches it on. */
	public static boolean enabled = true;
	/** The dice. The tour of the move swaps in its own to prove that the places differ. */
	public static Random rng = new Random();
	/** The town drawn first in a new world (a site id): the first life that needs a town takes it, so that it is ready in seconds. */
	static String reserved;

	static void clear() { reserved = null; }

	/** Is this a life that is still new and is to be moved to a town? */
	public static boolean fresh(ServerPlayer p, Cultivator c) {
		if (c.sect != null || c.playSec > NEW_SECONDS || !p.isAlive()) return false;
		ServerLevel lv = p.level().getServer().overworld();
		if (p.level() != lv) return false;
		if (c.lives > 1) return true;   // a new life begins in a town wherever the last one ended, bed or no bed
		if (p.getRespawnConfig() != null) return false;
		BlockPos s = lv.getRespawnData().pos();
		double dx = p.getX() - s.getX(), dz = p.getZ() - s.getZ();
		return dx * dx + dz * dz <= (double) NEAR_SPAWN * NEAR_SPAWN;
	}

	/** Someone has joined: a life that is not begun is to be set down in a town. */
	public static void join(ServerPlayer p, Cultivator c) {
		if (!enabled || c.created || Codex.flag(c, key(c, DONE)) || !fresh(p, c)) return;
		Codex.setFlag(c, key(c, WAIT));
	}

	/** A new life has begun for this player (old age, or the ascended's choice): it is to be set down in a town by chance too. */
	public static void newLife(ServerPlayer p, Cultivator n) {
		ServerLogic.Live L = ServerLogic.live(p);
		L.startWait = 0;
		L.startTown = null;
		if (!enabled || !fresh(p, n)) return;
		Codex.setFlag(n, key(n, WAIT));
	}

	/** Is this character waiting to be set down? */
	public static boolean waiting(Cultivator c) { return Codex.flag(c, key(c, WAIT)) && !Codex.flag(c, key(c, DONE)); }

	/** Does this town keep sect offices (a town or a city, not a small town and not the capital)? */
	public static boolean hasOffices(WorldData.Site s) {
		return TownWards.is(s) && s.parent == null && !"capital".equals(s.kind) && TownWards.kind(s) >= TownWards.TOWN;
	}

	/** Every town a life may begin in, in the world's own order. */
	public static List<WorldData.Site> towns(WorldData d) {
		List<WorldData.Site> out = new ArrayList<>();
		for (WorldData.Site s : d.sites) if (hasOffices(s)) out.add(s);
		return out;
	}

	static WorldData.Site site(WorldData d, String id) {
		if (id == null) return null;
		for (WorldData.Site s : d.sites) if (s.id.equals(id)) return s;
		return null;
	}

	/**
	 * The town a life begins in: any town or city that keeps sect offices, by chance. Where some are already drawn and
	 * built-up those are chosen from (a town whose plan is not drawn yet is waited for); in a new world none is, and any may be.
	 * Null where the world has none.
	 */
	public static WorldData.Site choose(WorldData d, Random r) {
		List<WorldData.Site> all = towns(d);
		if (all.isEmpty()) return null;
		List<WorldData.Site> ready = new ArrayList<>();
		for (WorldData.Site s : all) if (Sites.ready(s)) ready.add(s);
		List<WorldData.Site> from = ready.isEmpty() ? all : ready;
		return from.get(r.nextInt(from.size()));
	}

	/** The town this player's life began in, or null before one is chosen. */
	public static WorldData.Site chosen(ServerPlayer p, WorldData d) { return site(d, ServerLogic.live(p).startTown); }

	/**
	 * In a new world, the town the first life will begin in is chosen by chance now (from the towns, not the cities: a city's
	 * land takes too long to survey), and its plan is drawn before any other place's plan is asked for (Sites.FIRST: plans are drawn one at a time in the order they are asked for, and the sects'
	 * come to some thirty seconds). The order changes no result: each plan is a function of its own site. Only ever called when
	 * a world is first sited.
	 */
	static void prioritise(MinecraftServer server, WorldData d) {
		if (!enabled) return;
		// a city's land takes some forty seconds to survey (a town's, ten), so the first life of a new world is set down in a
		// town; every life after it may begin in a city
		List<WorldData.Site> quick = new ArrayList<>();
		for (WorldData.Site q : towns(d)) if (TownWards.kind(q) == TownWards.TOWN) quick.add(q);
		WorldData.Site s = quick.isEmpty() ? choose(d, rng) : quick.get(rng.nextInt(quick.size()));
		if (s == null) return;
		reserved = s.id;
		if (Sites.RAISING.remove(s)) Sites.RAISING.add(0, s);   // its land is surveyed first as well
		Sites.FIRST = s;
		Sites.FIRST_BY = server.overworld().getGameTime() + Sites.FIRST_HOLD;
	}

	/**
	 * Where in the town they are set down, from the roll: {x, y, z, yaw}, or null while the town's plan is not yet drawn. The
	 * places are the town's fountains (in a city, one in each market) and its town hall, each as likely as the next. Before a
	 * fountain they stand to the north, the south or the west of it (the bell is on its east), looking at it; before the town
	 * hall they stand in front of its door, looking at it.
	 */
	public static int[] spot(WorldData.Site s, int roll) {
		List<WorldData.Zone> places = new ArrayList<>();
		for (WorldData.Zone z : s.zones) if (z.name.equals("market") || z.name.equals("townhall")) places.add(z);
		if (places.isEmpty()) return null;
		WorldData.Zone z = places.get(Math.floorMod(roll, places.size()));
		if (z.name.equals("townhall")) return new int[]{z.cx(), z.y0, z.z1 + FRONT, 180};
		int mx = z.cx(), mz = z.cz();
		return switch (Math.floorMod(roll >>> 8, 3)) {
			case 0 -> new int[]{mx, z.y0, mz - FRONT, 0};
			case 1 -> new int[]{mx, z.y0, mz + FRONT, 180};
			default -> new int[]{mx - FRONT, z.y0, mz, 270};
		};
	}

	/** Is the ground about the spot built (the chunks the town covers, round the spot's own)? */
	static boolean built(WorldData.Site s, int[] at) {
		int cx = at[0] >> 4, cz = at[2] >> 4;
		for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
			if (!s.covers((cx + dx) * 16 + 8, (cz + dz) * 16 + 8)) continue;
			if (!s.isBuilt(ChunkPos.pack(cx + dx, cz + dz))) return false;
		}
		return true;
	}

	/** Standing in a town that keeps sect offices: the creation message names them. */
	public static boolean inTown(ServerPlayer p) {
		WorldData d = WorldData.peek();
		if (d == null || p.level().dimension() != Level.OVERWORLD) return false;
		WorldData.Site s = d.siteAt(p.getBlockX(), p.getBlockZ());
		return s != null && hasOffices(s);
	}

	/** Once a second for each player: set a waiting character down in their town when it is ready. */
	public static void tick(ServerPlayer p, Cultivator c) {
		if (!enabled || !waiting(c)) return;
		if (!p.isAlive()) return;   // dead on the death screen: not settled, only waiting for the respawn (the wait does not run meanwhile)
		ServerLogic.Live L = ServerLogic.live(p);
		L.startWait += 20;
		boolean late = L.startWait >= PATIENCE;
		if (!fresh(p, c)) { finish(p, c, null, 0); return; }   // they have settled: a bed, a sect, a walk, a life of some minutes
		MinecraftServer server = p.level().getServer();
		ServerLevel lv = server.overworld();
		WorldData d = WorldData.peek();
		if (d == null) return;
		if (!d.placed) { if (late) finish(p, c, null, 0); return; }
		WorldData.Site s = site(d, L.startTown);
		if (s == null) {
			// the first life of a new world takes the town that was drawn first; any other life draws one by chance
			WorldData.Site first = site(d, reserved);
			reserved = null;
			s = first != null && hasOffices(first) ? first : choose(d, rng);
			if (s == null) { finish(p, c, null, 0); return; }   // a world with no ward towns: where they are, as before
			L.startTown = s.id;
			L.startRoll = rng.nextInt();
		}
		int[] at = spot(s, L.startRoll);
		if (at == null) { if (late) finish(p, c, null, 0); return; }   // the plan is still being drawn
		// load the place so that it is built: the ticket lapses by itself a few seconds after the last time it is asked for
		lv.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(at[0] >> 4, at[2] >> 4), 2);
		if (!built(s, at) || p.isPassenger()) { if (late) finish(p, c, null, 0); return; }   // not built yet (or on a mount: Travel.go does not get down)
		finish(p, c, s, L.startRoll);
	}

	/** Set the character down in the town (null: not at all) and have done. */
	static void finish(ServerPlayer p, Cultivator c, WorldData.Site s, int roll) {
		Codex.setFlag(c, key(c, DONE));
		if (s == null) return;
		int[] at = spot(s, roll);
		if (!Travel.go(p, at[0], at[1], at[2], at[3], 0f)) return;
		BlockPos here = p.blockPosition();
		// their spawn from now on: where they stand (a bed's own claim replaces it)
		p.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, here, at[3], 0f), true), false);
		Travel.flash(p);
		ServerLogic.say(p, Lang.dk(P + "start.arrive", "You find yourself in %s. Sect offices stand in this town, and their recruiters will read your spirit root and your body: ask at any of them.", s.name));
		MyriadThunder.LOGGER.info("{} begins in {} at {} {} {}", p.getName().getString(), s.id, here.getX(), here.getY(), here.getZ());
	}
}
