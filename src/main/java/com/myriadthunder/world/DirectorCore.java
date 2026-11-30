package com.myriadthunder.world;

import com.myriadthunder.core.Hooks.EncounterKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Encounter Director's rules: when a cultivator comes upon something, what it is, and whether it carries a
 * method or a scroll. Plain Java with no Minecraft types, so that it can be played headless (see DirectorSim).
 * {@link Director} is the side that knows the world: it looks at each player, finds a place for the marker and
 * keeps the state in the world's save.
 *
 * Nothing here is random in the usual sense. Every roll is a function of the world seed, the player and a counter
 * kept with the player's state, and the counter moves only when a roll is spent. Logging out, waiting or coming
 * back another way cannot change what the next roll is.
 */
public final class DirectorCore {
	private DirectorCore() {}

	/** Ticks between two looks at one player: 20 seconds. */
	public static final int EVERY = 400;
	/** Events in an hour of travel through fresh country. */
	public static final double PER_HOUR = 3.0;
	/** Markers one player may have at once. */
	public static final int MAX_LIVE = 3;
	/** How long a marker waits to be answered: ten minutes. */
	public static final int LIFE = 12_000;
	/** The side of the square of land that counts as one place. */
	public static final int CELL = 512;
	/** The heat of a place halves in this many ticks (15 minutes): it is all but gone in an hour. */
	public static final double HEAT_HALF = 18_000;
	/** What one kill adds to the heat of a place (an event adds 1). */
	public static final double KILL_HEAT = 0.04;
	/** The chance that a win above one's realm earns a Heaven-Defying encounter. */
	public static final double DEFY = 0.10;
	/**
	 * The chance that an event carries a method or a scroll, by how many have gone by without one. It averages
	 * one in six and can never run past nine.
	 */
	static final double[] PITY = {0.048, 0.049, 0.059, 0.089, 0.152, 0.26, 0.427, 0.669, 1};

	/** Something waiting for a player in the world. */
	public static final class Marker {
		public String id, kind, sect, dim, ticket;
		public int tier, x, y, z, tries;
		/** 1 once the player has been told that it is close. */
		public int told;
		/** A war skirmish: 1 once its end has been judged (did its raiders get through? SectResources.raidThrough). */
		public int judged;
		public long seed, expires;
		public boolean placed;
		public EncounterKind kind() { return EncounterKind.valueOf(kind); }
	}

	/** What the Director remembers about one player. Saved with the world. */
	public static final class State {
		/** Rolls spent so far. */
		public long counter;
		/** Events since the last that carried a method or a scroll. */
		public int pity;
		public int events, carried;
		public List<Marker> live = new ArrayList<>();
		/** Rolled but not yet placed: the same roll is tried again until it finds ground. */
		public Marker pending;
		/** The last two kinds, which are not chosen again straight away. */
		public List<String> last = new ArrayList<>();
		/** Heat by place: {heat, the time it was last counted}. */
		public Map<String, double[]> heat = new HashMap<>();
		public String cell;
		public long cellSince, looked;
		/** Wins above one's realm that have earned a Heaven-Defying encounter not yet given. */
		public int defy;
	}

	/**
	 * What the Director is told about a player at each look. tier: the difficulty tier the player fights at (1 to
	 * 10). qi: how rich the qi is here, 0 to 1. bodyHall: near the Iron Mountain Fist Hall. roam: the player's
	 * sect doubles encounters (the Wandering Wind Brotherhood). inSite: inside a sect, a town or a camp.
	 */
	public record Context(int realm, int tier, boolean martial, String sect, int rank, String cell, double qi, boolean bodyHall, boolean roam, boolean inSite) {}

	/** The karma of a player (decision D3): a slot for a later system. Nothing is weighed by it yet. */
	public static double karma(State st) { return 0; }

	/** Whether the event with this seed carries a method or a scroll: the resolver must honour it. */
	public static boolean carries(long seed) { return (seed & 1) == 1; }

	public static String cell(double x, double z) { return Math.floorDiv((int) Math.floor(x), CELL) + "," + Math.floorDiv((int) Math.floor(z), CELL); }

	/* ------------------------------------------------------------------ rolls */

	static long mix(long a, long b, long c, long d) {
		long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ d * 0x27D4EB2F165667C5L;
		h ^= h >>> 33; h *= 0xFF51AFD7ED558CCDL; h ^= h >>> 33; h *= 0xC4CEB9FE1A85EC53L; h ^= h >>> 33;
		return h;
	}

	static double rnd(long a, long b, long c, long d) { return (mix(a, b, c, d) >>> 11) / (double) (1L << 53); }

	/* ------------------------------------------------------------------ heat */

	public static double heat(State st, String cell, long now) {
		double[] h = st.heat.get(cell);
		return h == null ? 0 : h[0] * Math.pow(0.5, Math.max(0, now - h[1]) / HEAT_HALF);
	}

	static void warm(State st, String cell, long now, double by) {
		st.heat.put(cell, new double[]{heat(st, cell, now) + by, now});
	}

	/** A kill warms the place it was made in. gap: the creature's realm over the player's; a win above one's realm may earn a Heaven-Defying encounter. */
	public static void kill(State st, String cell, long now, double gap, long world, long player) {
		warm(st, cell, now, KILL_HEAT);
		if (gap >= 1 && st.defy < 2 && rnd(world, player, st.counter++, 7) < DEFY) st.defy++;
	}

	/** The chance of an event at one look. */
	public static double hazard(State st, Context c, long now) {
		double novelty = 1 / (1 + heat(st, c.cell(), now));
		double minutes = (now - st.cellSince) / 1200.0, stay = minutes <= 20 ? 1 : Math.max(0.1, 1 / (1 + (minutes - 20) / 40));   // at home it never quite stops
		double qi = 0.8 + 0.4 * Math.max(0, Math.min(1, c.qi()));
		double p = PER_HOUR / (72_000.0 / EVERY) * novelty * stay * qi * (c.roam() ? 2 : 1) * (c.inSite() ? 0.25 : 1) * (1 + karma(st));
		return Math.min(0.25, p);
	}

	/* ------------------------------------------------------------------ one look */

	/**
	 * Look at a player. Returns a marker to be placed, or null. The marker returned is the state's pending one:
	 * call {@link #placed} when ground has been found for it. Until then every look returns the same marker.
	 */
	public static Marker look(State st, Context c, long world, long player, long now) {
		if (!c.cell().equals(st.cell)) { st.cell = c.cell(); st.cellSince = now; }
		st.looked = now;
		for (Iterator<Map.Entry<String, double[]>> it = st.heat.entrySet().iterator(); it.hasNext();) {
			Map.Entry<String, double[]> e = it.next();
			if (!e.getKey().equals(c.cell()) && heat(st, e.getKey(), now) < 0.02) it.remove();
		}
		if (st.pending != null) return st.pending;
		if (st.live.size() >= MAX_LIVE) return null;   // nothing is rolled, so nothing is spent
		boolean defy = st.defy > 0;
		long n = st.counter++;
		if (!defy && rnd(world, player, n, 1) >= hazard(st, c, now)) return null;
		EncounterKind k = defy ? EncounterKind.HEAVEN_DEFYING : kind(st, c, rnd(world, player, n, 2));
		if (k == null) return null;
		if (defy) st.defy--;
		boolean carry = rnd(world, player, n, 3) < PITY[Math.min(st.pity, PITY.length - 1)];
		Marker m = new Marker();
		m.kind = k.name();
		m.tier = c.tier();
		m.sect = k == EncounterKind.BODY_TRIAL ? "ironmountain" : null;
		m.seed = (mix(world, player, n, 5) & ~1L) | (carry ? 1 : 0);
		m.id = Long.toHexString(player) + "-" + n;
		st.pity = carry ? 0 : st.pity + 1;
		st.pending = m;
		return m;
	}

	/** What a player may come upon here, by weight. A sect war is not among them: those are raised between rival sects. */
	static double weight(EncounterKind k, Context c) {
		return switch (k) {
			case CAVE_ABODE -> c.qi() > 0.5 ? 4 : 3;
			case ELDER_LEGACY -> 1.5;
			case JADE_SLIP -> 2.5;
			case INHERITANCE_TRIAL -> c.realm() >= 2 ? 1 : 0;
			case BODY_TRIAL -> c.bodyHall() && c.martial() ? 3 : 0;
			case HEAVEN_DEFYING, SECT_WAR -> 0;
		};
	}

	static EncounterKind kind(State st, Context c, double u) {
		EncounterKind[] all = EncounterKind.values();
		double sum = 0;
		for (EncounterKind k : all) if (!st.last.contains(k.name())) sum += weight(k, c);
		if (sum <= 0) return null;
		double at = u * sum;
		EncounterKind pick = null;
		for (EncounterKind k : all) {
			double w = st.last.contains(k.name()) ? 0 : weight(k, c);
			if (w <= 0) continue;
			pick = k;
			if ((at -= w) < 0) break;
		}
		return pick;
	}

	/** Ground was found for the pending marker: it is live from now and warms the place. */
	public static void placed(State st, Marker m, long now, String dim, int x, int y, int z) {
		m.placed = true; m.dim = dim; m.x = x; m.y = y; m.z = z; m.expires = now + LIFE;
		st.live.add(m);
		if (st.pending == m) st.pending = null;
		st.last.add(m.kind);
		while (st.last.size() > 2) st.last.remove(0);
		st.events++;
		if (carries(m.seed)) st.carried++;
		warm(st, cell(x, z), now, 1);
	}

	/** Take the markers whose time has run out off the list and return them. */
	public static List<Marker> expire(State st, long now) {
		List<Marker> out = new ArrayList<>();
		for (Iterator<Marker> it = st.live.iterator(); it.hasNext();) { Marker m = it.next(); if (m.expires <= now) { out.add(m); it.remove(); } }
		return out;
	}

	/** The player answered a marker (or it was withdrawn): it no longer counts against the cap. Returns it, or null. */
	public static Marker done(State st, String id) {
		for (Iterator<Marker> it = st.live.iterator(); it.hasNext();) { Marker m = it.next(); if (m.id.equals(id) || id.equals(m.ticket)) { it.remove(); return m; } }
		return null;
	}

	/* ------------------------------------------------------------------ sect wars */

	/** A day of the world: skirmishes are spaced in these. */
	public static final long DAY = 24_000;

	/** The two sects of a feud as one name, the same whichever is given first. */
	public static String pair(String a, String b) { return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a; }

	/**
	 * When the n-th skirmish of a feud falls due after the one before it: two to five days on, by the world's
	 * seed. One a day sooner if the player who would see it belongs to either sect.
	 */
	public static long nextSkirmish(long world, String pair, long n, long after) {
		return after + 2 * DAY + (long) (rnd(world, pair.hashCode(), n, 11) * 3 * DAY);
	}

	/** How many rival disciples come: three to six, one more for each two tiers of the player. */
	public static int skirmishSize(long world, String pair, long n, int tier) {
		return 3 + (int) (rnd(world, pair.hashCode(), n, 12) * 4) + tier / 2;
	}
}
