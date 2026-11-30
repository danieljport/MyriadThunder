package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 2.5.1.6: the 38 family estates (the estates design, section 2): which seats keep one, at what size, drawn as what, and by
 * which town each stands. Pure Java, kept apart from {@link Families#SEATS} so that the town seating, its checks and the
 * town prints never see an estate seat. Also the square-ring sampler the siting uses (section 3.4), pure so that coretest
 * can check its geometry. Every rule here is † until Daniel approves it.
 */
public final class EstateSeats {
	private EstateSeats() {}

	/**
	 * One estate. tier 5, 4 or 3 and its walled side 140, 90 or 56; people: the data's members_target; drawn: the archetype
	 * its plan is drawn as; chain: the anchor rules in order, the first the seat's own and the last always BIG; wish: the
	 * side wished for on the first ring of the first anchor (null none, "cap" facing the capital, "land" facing the anchor
	 * sect's land, "land:<sect>" facing that sect's land); rise: 0 flat, 14 hill, 28 mountain; water: a harbour, wanting the
	 * sea's edge; road: a spur to its town is wanted.
	 */
	public record Seat(String id, int tier, int side, int people, String drawn, List<String> chain, String wish, int rise, boolean water, boolean road) {
		/** The skirt round the walled square: 16, 12 or 10 blocks. */
		public int skirt() { return EstateSeats.skirt(tier); }
		/** The ground's half (the survey's half): side / 2 + skirt. */
		public int ground() { return side / 2 + skirt(); }
		/** The site box's half: the ground plus the plan margin. */
		public int box() { return ground() + MARGIN; }
		/** A great house or one of Xuan's princely lines: only ever by a full town or larger. */
		public boolean great() { return tier == 5; }
	}

	/** The plan margin outside a site's ground (Blueprint.MARGIN, kept here so this class needs no game class). */
	public static final int MARGIN = 8;
	/** The anchor rules a chain may name (section 2's codes, and HIGH: Dugu's highest full town). */
	public static final List<String> RULES = List.of("CAP", "CITY-LOW", "CITY-NEAR-CAP", "CITY-FEW", "CITY-SOUTH", "CITY-NEAR", "MT", "NEAR", "RIM", "RIM-HIGH", "RIM-EAST", "SECT", "HIGH", "BIG");
	/** The archetypes an estate may be drawn as (the 17th, memorial, has no estate in 2.5.1.6). */
	public static final List<String> DRAWN = List.of("court", "counting_house", "harbour", "gatehouse", "mountain_stronghold", "medicine_market", "warren",
		"courthouse", "theatre", "gaming_hall", "stone_fort", "fortress", "foundry", "library", "observatory", "ranch");

	/** The first and second rings: gaps from the anchor's box, lowest and highest, and tries a ring. */
	public static final int GAP = 96, RING1 = 384, RING2 = 768, TRIES = 12;
	/** A town gate's corridor kept clear for the great roads: its length, half its width, and the room kept round an estate's box. */
	public static final int CORRIDOR = 640, CORRIDOR_HALF = 48, CORRIDOR_PAD = 16;

	public static int skirt(int tier) { return tier >= 5 ? 16 : tier == 4 ? 12 : 10; }
	public static int sideOf(int tier) { return tier >= 5 ? 140 : tier == 4 ? 90 : 56; }

	/** Every estate seat, in the order they are sited (contested ground goes to the earlier seat). */
	public static final List<Seat> ALL;
	/** The seat ids in siting order: the six great houses, Xuan's four, the twelve major houses, the ten branches, then the six tier 3 houses. */
	public static final List<String> ORDER;
	private static final Map<String, Seat> BY_ID;

	static {
		List<Seat> l = new ArrayList<>();
		// the six great houses, in data order
		l.add(row("shangguan", 5, 60, "counting_house", null, 0, false, true, "CAP:W", "CITY-NEAR-CAP", "BIG"));
		l.add(row("ouyang", 5, 55, "harbour", null, 0, true, true, "CITY-LOW", "CAP", "BIG"));
		l.add(row("murong", 5, 70, "gatehouse", "cap", 0, false, true, "CITY-NEAR-CAP:skip=ouyang", "CITY-FEW", "CAP", "BIG"));
		l.add(row("dugu", 5, 45, "mountain_stronghold", null, 28, false, false, "RIM-HIGH", "HIGH", "BIG"));
		l.add(row("ning", 5, 50, "medicine_market", "land", 0, false, true, "MT:verdant", "NEAR:verdant", "CAP", "BIG"));
		l.add(row("wen", 5, 55, "warren", null, 0, false, false, "CITY-FEW", "BIG"));
		// Xuan's four princely lines
		l.add(row("xuan_b1", 5, 35, "court", null, 0, false, true, "CAP:E", "CITY-NEAR-CAP", "BIG"));
		l.add(row("xuan_b2", 5, 35, "court", null, 0, false, true, "CAP:E", "CITY-NEAR-CAP", "BIG"));
		l.add(row("xuan_b3", 5, 35, "court", "cap", 0, false, true, "CITY-SOUTH", "CAP:S", "BIG"));
		l.add(row("xuan_b4", 5, 35, "court", null, 14, false, true, "CAP:W", "CITY-NEAR-CAP", "BIG"));
		// the twelve major houses, in data order
		l.add(row("lei", 4, 30, "courthouse", "land", 14, false, true, "MT:thunder", "NEAR:thunder", "CAP", "BIG"));
		l.add(row("yue", 4, 35, "theatre", null, 0, false, true, "CITY-FEW", "CAP", "BIG"));
		l.add(row("qiao", 4, 30, "gaming_hall", null, 0, false, true, "MT:wind", "NEAR:wind", "BIG"));
		l.add(row("hou", 4, 28, "stone_fort", "land:poison", 14, false, true, "MT:furnace", "NEAR:furnace", "BIG"));
		l.add(row("tie", 4, 32, "mountain_stronghold", "land", 28, false, true, "MT:ironmountain", "NEAR:ironmountain", "BIG"));
		l.add(row("pei", 4, 30, "foundry", null, 0, false, true, "MT:sword", "NEAR:sword", "BIG"));
		l.add(row("wei", 4, 28, "library", null, 14, false, true, "MT:bagua", "NEAR:bagua", "BIG"));
		l.add(row("zeng", 4, 26, "observatory", null, 14, false, true, "MT:starpalace", "NEAR:starpalace", "BIG"));
		l.add(row("tian", 4, 28, "gatehouse", null, 0, false, true, "RIM", "BIG"));
		l.add(row("cui", 4, 30, "courthouse", null, 0, false, true, "CAP:W", "CITY-NEAR-CAP", "BIG"));
		l.add(row("meng", 4, 28, "ranch", null, 0, false, true, "RIM", "BIG"));
		l.add(row("jin", 4, 32, "fortress", null, 0, false, true, "RIM-EAST", "RIM", "BIG"));
		// the ten branches of tier 4, in data order
		l.add(row("shangguan_b1", 4, 18, "counting_house", null, 0, false, true, "CAP:E", "CITY-NEAR-CAP", "BIG"));
		l.add(row("shangguan_b2", 4, 18, "counting_house", null, 0, false, true, "CITY-NEAR:furnace:4000", "MT:furnace", "NEAR:furnace", "BIG"));
		l.add(row("ouyang_b1", 4, 18, "harbour", "land", 0, true, true, "MT:dragon", "NEAR:dragon", "BIG"));
		l.add(row("ouyang_b2", 4, 18, "harbour", null, 0, true, true, "CITY-NEAR:verdant:not=ouyang", "MT:verdant", "BIG"));
		l.add(row("murong_b1", 4, 18, "gatehouse", null, 0, false, true, "CAP:S", "CITY-NEAR-CAP", "BIG"));
		l.add(row("murong_b2", 4, 18, "gatehouse", "land", 0, false, true, "MT:sword", "NEAR:sword", "BIG"));
		l.add(row("ning_b1", 4, 18, "medicine_market", "land", 0, false, true, "MT:verdant", "NEAR:verdant", "BIG"));
		l.add(row("ning_b2", 4, 18, "medicine_market", null, 0, false, true, "MT:furnace", "NEAR:furnace", "BIG"));
		l.add(row("wen_b1", 4, 18, "warren", null, 0, false, false, "CAP:S", "CITY-FEW", "BIG"));
		l.add(row("wen_b2", 4, 18, "warren", null, 0, false, false, "MT:bloodmoon", "NEAR:bloodmoon", "BIG"));
		// the six established houses with an estate, in data order
		l.add(row("rao", 3, 14, "gatehouse", null, 0, false, true, "RIM", "BIG"));
		l.add(row("mu", 3, 10, "ranch", null, 0, false, false, "SECT:vajra", "NEAR:vajra", "BIG"));
		l.add(row("gong", 3, 12, "harbour", "land", 0, true, false, "MT:dragon", "NEAR:dragon", "BIG"));
		l.add(row("ren", 3, 12, "foundry", null, 0, false, false, "SECT:phoenix", "NEAR:phoenix", "BIG"));
		l.add(row("lan", 3, 14, "ranch", null, 0, false, true, "MT:verdant", "NEAR:verdant", "BIG"));
		l.add(row("shou", 3, 10, "ranch", null, 0, false, false, "MT:evergreen", "NEAR:evergreen", "BIG"));
		ALL = Collections.unmodifiableList(l);
		List<String> o = new ArrayList<>();
		Map<String, Seat> m = new LinkedHashMap<>();
		for (Seat s : l) { o.add(s.id()); m.put(s.id(), s); }
		ORDER = Collections.unmodifiableList(o);
		BY_ID = Collections.unmodifiableMap(m);
	}

	private static Seat row(String id, int tier, int people, String drawn, String wish, int rise, boolean water, boolean road, String... chain) {
		return new Seat(id, tier, sideOf(tier), people, drawn, List.of(chain), wish, rise, water, road);
	}

	/** The estate seat of this id, or null if the seat keeps no estate. */
	public static Seat seat(String id) { return BY_ID.get(id); }

	/**
	 * 2.5.1.7 (design D-R1, and the lead's decision that replaces D-R3): the estates that get a beaten-earth trail in a seatsV 4
	 * world, from the edge of their ground to the nearest point on the edge of their friend sect's lands (Mu to Vajra's, Ren to
	 * Phoenix's; {@link #TRAIL_SECT}). A trail is not a road: both seats keep road == false, and Mu stays closed.
	 */
	public static final java.util.Set<String> TRAILS = java.util.Set.of("mu", "ren");

	/** The friend sect whose lands each trail runs to (the sect of the seat's SECT rule): every key is in TRAILS. */
	public static final Map<String, String> TRAIL_SECT = Map.of("mu", "vajra", "ren", "phoenix");

	/** A rule's code ("MT" of "MT:verdant") and its arguments. */
	public static String code(String rule) { int i = rule.indexOf(':'); return i < 0 ? rule : rule.substring(0, i); }
	public static String[] args(String rule) { int i = rule.indexOf(':'); return i < 0 ? new String[0] : rule.substring(i + 1).split(":"); }

	/* ------------------------------------------------------------------ the square-ring sampler */

	/** The 24 tries of one estate, three draws each (side, gap, lateral), drawn up front so that no rejection moves another try. */
	public static double[][] draws(Random r) {
		double[][] u = new double[2 * TRIES][3];
		for (double[] t : u) { t[0] = r.nextDouble(); t[1] = r.nextDouble(); t[2] = r.nextDouble(); }
		return u;
	}

	/** The capital's sides an estate may stand on: south, west, east (the north is the altar mountain). */
	static final int[] CAPITAL_SIDES = {0, 1, 3};

	/**
	 * The side a try stands on (0 south, 1 west, 2 north, 3 east): the wished side on the first ring when there is one, else
	 * drawn (never the capital's north).
	 */
	public static int side(int index, double u0, int wish, boolean capital) {
		if (index < TRIES && wish >= 0) return wish;
		return capital ? CAPITAL_SIDES[Math.min(2, (int) Math.floor(u0 * 3))] : Math.min(3, (int) Math.floor(u0 * 4));
	}

	/** A try's gap from the anchor's box: 96 to 384 on the first ring, 96 to 768 on the second. */
	public static int gap(int index, double u1) {
		return GAP + (int) Math.floor(u1 * ((index < TRIES ? RING1 : RING2) - GAP));
	}

	/**
	 * Where an estate's middle stands for a try: gap blocks beyond the anchor's box a = {x0, z0, x1, z1} on that side (from
	 * box edge to box edge, the estate's box of this half), anywhere along the side from the near corner less the half to the
	 * far corner plus the half (lateral t, 0 to 1). Returns {x, z}.
	 */
	public static int[] point(int[] a, int half, int side, int gap, double t) {
		int along;
		switch (side) {
			case 0: along = a[0] - half + (int) Math.floor(t * (a[2] - a[0] + 2 * half)); return new int[]{along, a[3] + gap + half};
			case 1: along = a[1] - half + (int) Math.floor(t * (a[3] - a[1] + 2 * half)); return new int[]{a[0] - gap - half, along};
			case 2: along = a[0] - half + (int) Math.floor(t * (a[2] - a[0] + 2 * half)); return new int[]{along, a[1] - gap - half};
			default: along = a[1] - half + (int) Math.floor(t * (a[3] - a[1] + 2 * half)); return new int[]{a[2] + gap + half, along};
		}
	}

	/** The side an estate's gate faces: back at its anchor, opposite the side it stands on. */
	public static int gate(int side) { return (side + 2) & 3; }

	/** The side of a box facing a point (0 south, 1 west, 2 north, 3 east): the larger of the two leanings. */
	public static int facing(int[] a, double px, double pz) {
		double dx = px - (a[0] + a[2]) / 2.0, dz = pz - (a[1] + a[3]) / 2.0;
		return Math.abs(dx) >= Math.abs(dz) ? (dx >= 0 ? 3 : 1) : (dz >= 0 ? 0 : 2);
	}

	/**
	 * Whether an estate's box (middle x, z, this half), grown by CORRIDOR_PAD, meets a town gate's corridor: the strip from
	 * the gate (gx, gz) CORRIDOR blocks out along (dx, dz), CORRIDOR_HALF to each side.
	 */
	public static boolean corridorHit(int gx, int gz, int dx, int dz, int x, int z, int half) {
		int sx0, sx1, sz0, sz1;
		if (dx != 0) { sx0 = Math.min(gx, gx + dx * CORRIDOR); sx1 = Math.max(gx, gx + dx * CORRIDOR); sz0 = gz - CORRIDOR_HALF; sz1 = gz + CORRIDOR_HALF; }
		else { sz0 = Math.min(gz, gz + dz * CORRIDOR); sz1 = Math.max(gz, gz + dz * CORRIDOR); sx0 = gx - CORRIDOR_HALF; sx1 = gx + CORRIDOR_HALF; }
		int g = half + CORRIDOR_PAD;
		return x + g >= sx0 && x - g <= sx1 && z + g >= sz0 && z - g <= sz1;
	}

	/** The siting score of a probe (lower is better), or -1 for land the seat may not stand on (section 3.5). */
	public static int score(Seat st, int y, int range, int wet, boolean lake) {
		if (lake || range > 64 || wet >= (st.water() ? 4 : 3)) return -1;
		int hp = Math.max(0, y - 110) * 2;
		if (st.rise() == 28) return Math.abs(range - 28) + wet * 21;
		if (st.rise() > 0) return Math.abs(range - st.rise()) + wet * 21 + hp;
		if (st.water()) return range + (wet == 0 ? 15 : wet * 4) + hp;
		return range + wet * 21 + hp;
	}

	public static final String[] SIDES = {"south", "west", "north", "east"};
}
