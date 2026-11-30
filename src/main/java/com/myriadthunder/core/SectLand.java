package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * 2.4.46: the lands of the volcano and lake sects, and the wild volcano clusters (Daniel, 2026-11-19). Pure: from
 * the world's seed alone come the centres, and for any column its target height H and how far the land is given over
 * to it (w, 0 to 1). The world generator lays the land as lerp(w, its own, H); the sect plans and the siting read the
 * same numbers, so nothing reads the world. Every number here is a proposal (†).
 *
 * <ul>
 * <li>A fire sect (furnace, cauldron, phoenix) stands on a volcano at the heart of its lands: a cone 256 across with a
 * caldera (the leader's hall) and small peaks on its rim (the elders), one to three more volcanoes of its cluster
 * further out, plains of rich soil for its fields, and a ring of mountains at the edge, 900 to 1,200 out.</li>
 * <li>A water sect (bloodmoon, dragon) has a lake at its heart, 10 chunks across give or take 3, with a central island
 * (the leader's hall) and a ring of islands (the core court), low fields round it fed by rivers from the lake, and the
 * same ring of mountains.</li>
 * <li>Wild volcanoes come in clusters of two to four, the clusters thousands of blocks apart; about a third are inert.</li>
 * </ul>
 * Edges, shores and calderas are roughened with seeded noise; nothing is a clean circle.
 */
public final class SectLand {
	private SectLand() {}

	public static final int SEA = 63;
	/** The sects whose lands are drawn so. */
	public static final java.util.Set<String> FIRE = java.util.Set.of("furnace", "cauldron", "phoenix"), WATER = java.util.Set.of("bloodmoon", "dragon");

	/* † the shapes */
	/** The lands: the ring of mountains begins this far out (roughened by RING_ROUGH), rises over RING_W and is given back to the world's own land by RING_W + FADE. */
	public static final double LANDS = 900, RING_ROUGH = 0.12, RING_W = 220, FADE = 140, RING_H = 85;
	/** A sect's volcano: radius (blocks), height over the plain, caldera radius and depth; the rim peaks. */
	public static final double V_R = 128, V_H = 96, V_CALDERA = 48, V_DEPTH = 28, PEAK_H = 16, PEAK_R = 13;
	public static final int PEAKS = 5;
	/** The plain round a volcano, and round a lake (rising gently outward). */
	public static final double FIRE_PLAIN = 72, WATER_PLAIN = 66, WATER_PLAIN_RISE = 8;
	/**
	 * A lake: radius 98 give or take 6 (12 to 13 chunks across: the top of Daniel's 10 give or take 3, so the islands have room), its
	 * deepest; the central island (the leader), six islands in a ring (the core court), and on the shore between them six rocky
	 * promontories out into the water (five the elders', one the grand elders'), their sizes and places as shares of the lake's radius.
	 */
	public static final double LAKE_R = 98, LAKE_VAR = 6, LAKE_DEEP = 14, ISLE = 0.3, ISLE_H = 7, RING_ISLES = 6, RING_AT = 0.6, RING_ISLE = 0.15, RING_ISLE_H = 4,
		ELDER_AT = 0.93, ELDER_ISLE = 0.12, ELDER_ISLE_H = 8;
	public static final int ELDER_ISLES = 5, GRAND_ISLE = 11;
	/** The lake's bed at its shore and round its islands lies this far under the water (Fable 75 E: the world's noise adds up to 7). */
	public static final double BED = 8;
	/** The rivers from the lake to the mountains: how many, how wide (each side), the bed. */
	public static final int RIVERS = 4;
	public static final double RIVER_W = 4, RIVER_BED = SEA - 4;
	/** Wild clusters: how many, how far from the world's middle, how many volcanoes each and how far apart. */
	public static final int CLUSTERS = 6;
	public static final double CLUSTER_MIN = 2500, CLUSTER_MAX = 24000, IN_CLUSTER = 420;
	/** How far apart sect lands' centres must be, and from the middle of the world. */
	public static final double SECT_APART = 2900, SPAWN_CLEAR = 1700;
	/** About a third of volcanoes are inert (no lava in the caldera). */
	public static final double INERT = 0.34;

	public enum Kind { FIRE, WATER, WILD, PLAIN }

	/**
	 * 2.4.47: the edge of a sect's lands, from the approved layout sheet (Daniel 2026-11-20): RANDOM is 2.4.46's (a
	 * whole ring of mountains, part of one, or none, by the seed), CHANCE the same in lands of generation 2 (with the
	 * foothills' seam mended); the rest are each sect's own.
	 */
	public enum Edge { RANDOM, CHANCE, MOUNTAIN, HIGH, CLIFF, HILLS, VALLEY, RIVER, BADLANDS, NONE }

	/** † Each sect's edge (the sheet's "Plot edge" line); the fire and water sects keep 2.4.46's. */
	public static Edge edgeOf(String sect) {
		return switch (sect) {
			case "thunder", "vajra", "evergreen" -> Edge.MOUNTAIN;
			case "frost" -> Edge.HIGH;
			case "sword" -> Edge.CLIFF;
			case "verdant", "ironmountain", "tigercrane" -> Edge.HILLS;
			case "poison" -> Edge.VALLEY;
			case "bagua", "taijisword" -> Edge.RIVER;
			case "starpalace" -> Edge.BADLANDS;
			case "soul", "wind" -> Edge.NONE;
			default -> Edge.CHANCE;
		};
	}

	/** The lands' generations: 1 the five fire and water sects (2.4.46), 2 every sect (2.4.47). A world keeps the one it was made with. */
	public static final int V = 3;
	/** Every sect, in the order their lands are placed (the starting sect first, near the world's middle). */
	static final String[] ALL = {"thunder", "furnace", "sword", "ironmountain", "tigercrane", "frost", "verdant", "bloodmoon", "poison", "soul", "wind",
		"vajra", "cauldron", "bagua", "evergreen", "starpalace", "taijisword", "phoenix", "dragon"};
	/** † The plain of a sect's lands of generation 2 (not fire or water): its level, and gentle swells over it. */
	public static final double PLAIN_H = 70, PLAIN_SWELL = 5;

	/** One volcano: centre, radius, height over its base, caldera radius, whether inert, and its noise phases. */
	public record Volcano(double x, double z, double r, double h, double caldera, boolean inert, long seed) {}

	/** One land: a sect's (with its volcanoes or its lake) or a wild cluster's (base FIRE_PLAIN, no ring). */
	public record Land(Kind kind, String sect, double x, double z, double lake, long seed, List<Volcano> volcanoes, Edge edge, int gen) {
		public Land(Kind kind, String sect, double x, double z, double lake, long seed, List<Volcano> volcanoes) { this(kind, sect, x, z, lake, seed, volcanoes, Edge.RANDOM, 1); }
		public Land(Kind kind, String sect, double x, double z, double lake, long seed, List<Volcano> volcanoes, Edge edge) { this(kind, sect, x, z, lake, seed, volcanoes, edge, 2); }
		/** The same land in a later generation of the lands (the same place; what is drawn there may differ). */
		public Land gen(int g) { return new Land(kind, sect, x, z, lake, seed, volcanoes, edge, g); }
		/** Whether its courts are given by the land (on a volcano, round a lake) rather than drawn. */
		public boolean shaped() { return kind == Kind.FIRE || kind == Kind.WATER || kind == Kind.PLAIN && SectForms.form(this).plot(); }
		/** How far out anything of this land reaches. */
		public double reach() { return kind == Kind.WILD ? 0 : LANDS * (1 + RING_ROUGH) + RING_W + FADE; }
	}

	/* ------------------------------------------------------------------ the centres, from the seed */

	/**
	 * The lands of a world: one for each fire and water sect, at a distance like the sects' own (hidden sects further
	 * out), and the wild clusters. Pure: the same seed gives the same lands.
	 */
	public static List<Land> lands(long seed) { return lands(seed, 1); }

	/** The lands of a world of a given generation (see {@link #V}). */
	public static List<Land> lands(long seed, int v) {
		if (v >= 3) { List<Land> o = new ArrayList<>(); for (Land l : lands2(seed)) o.add(l.gen(3)); return o; }   // 2.4.50: the same places as generation 2
		if (v >= 2) return lands2(seed);
		List<Land> out = new ArrayList<>();
		for (String id : new String[]{"furnace", "bloodmoon", "cauldron", "phoenix", "dragon"}) {
			Data.Sect S = Data.sect(id);
			boolean hidden = S != null && S.hidden();
			double lo = hidden ? 10500 : 2500, hi = hidden ? 23500 : 9000;
			SplittableRandom r = new SplittableRandom(seed ^ 0x5EC71A4DL ^ id.hashCode() * 0x9E3779B97F4A7C15L);
			Land got = null;
			for (int tries = 0; tries < 200 && got == null; tries++) {
				double a = r.nextDouble() * Math.PI * 2, d = lo + r.nextDouble() * (hi - lo);
				double x = Math.cos(a) * d, z = Math.sin(a) * d;
				if (Math.hypot(x, z) < SPAWN_CLEAR + LANDS) continue;
				boolean ok = true;
				for (Land l : out) if (Math.hypot(l.x - x, l.z - z) < SECT_APART) { ok = false; break; }
				if (!ok) continue;
				long ls = r.nextLong();
				if (FIRE.contains(id)) got = new Land(Kind.FIRE, id, x, z, 0, ls, cluster(ls, x, z, true));
				else got = new Land(Kind.WATER, id, x, z, LAKE_R + (new SplittableRandom(ls).nextDouble() * 2 - 1) * LAKE_VAR, ls, List.of());
			}
			if (got != null) out.add(got);
		}
		SplittableRandom r = new SplittableRandom(seed ^ 0xC1057E25L);
		int made = 0;
		for (int tries = 0; tries < 400 && made < CLUSTERS; tries++) {
			double a = r.nextDouble() * Math.PI * 2, d = CLUSTER_MIN + Math.sqrt(r.nextDouble()) * (CLUSTER_MAX - CLUSTER_MIN);
			double x = Math.cos(a) * d, z = Math.sin(a) * d;
			boolean ok = true;
			for (Land l : out) {
				double need = l.kind == Kind.WILD ? 4000 : l.reach() + 900;
				if (Math.hypot(l.x - x, l.z - z) < need) { ok = false; break; }
			}
			if (!ok) continue;
			long ls = r.nextLong();
			out.add(new Land(Kind.WILD, null, x, z, 0, ls, cluster(ls, x, z, false)));
			made++;
		}
		return out;
	}

	/**
	 * 2.4.47: every sect's lands. The starting sect's lie just past the world's middle (its fields stop short of the
	 * spawn), the others' as far out as their sects were sited before, and further for the room they need; the wild
	 * clusters fill the gaps. A sect whose lands find no room is sited as before.
	 */
	static List<Land> lands2(long seed) {
		List<Land> out = new ArrayList<>();
		for (String id : ALL) {
			Data.Sect S = Data.sect(id);
			boolean hidden = S != null && S.hidden();
			double lo = hidden ? 11000 : id.equals("thunder") ? 1550 : 2700, hi = hidden ? 24000 : id.equals("thunder") ? 2100 : 10500;
			SplittableRandom r = new SplittableRandom(seed ^ 0x5EC71A4DL ^ id.hashCode() * 0x9E3779B97F4A7C15L ^ 0x2L);
			Land got = null;
			for (int tries = 0; tries < 300 && got == null; tries++) {
				double a = r.nextDouble() * Math.PI * 2, d = lo + r.nextDouble() * (hi - lo);
				double x = Math.cos(a) * d, z = Math.sin(a) * d;
				if (!id.equals("thunder") && Math.hypot(x, z) < SPAWN_CLEAR + LANDS) continue;
				boolean ok = true;
				for (Land l : out) if (Math.hypot(l.x - x, l.z - z) < SECT_APART) { ok = false; break; }
				if (!ok) continue;
				long ls = r.nextLong();
				if (FIRE.contains(id)) got = new Land(Kind.FIRE, id, x, z, 0, ls, cluster(ls, x, z, true), Edge.CHANCE);
				else if (WATER.contains(id)) got = new Land(Kind.WATER, id, x, z, LAKE_R + (new SplittableRandom(ls).nextDouble() * 2 - 1) * LAKE_VAR, ls, List.of(), Edge.CHANCE);
				else got = new Land(Kind.PLAIN, id, x, z, 0, ls, List.of(), edgeOf(id));
			}
			if (got != null) out.add(got);
		}
		SplittableRandom r = new SplittableRandom(seed ^ 0xC1057E25L ^ 0x2L);
		int made = 0;
		for (int tries = 0; tries < 600 && made < CLUSTERS; tries++) {
			double a = r.nextDouble() * Math.PI * 2, d = CLUSTER_MIN + Math.sqrt(r.nextDouble()) * (CLUSTER_MAX - CLUSTER_MIN);
			double x = Math.cos(a) * d, z = Math.sin(a) * d;
			boolean ok = true;
			for (Land l : out) {
				double need = l.kind == Kind.WILD ? 4000 : l.reach() + 900;
				if (Math.hypot(l.x - x, l.z - z) < need) { ok = false; break; }
			}
			if (!ok) continue;
			long ls = r.nextLong();
			out.add(new Land(Kind.WILD, null, x, z, 0, ls, cluster(ls, x, z, false)));
			made++;
		}
		return out;
	}

	/** A cluster: for a sect, its own volcano at the heart and one to three more out in its lands; wild, two to four close together. */
	static List<Volcano> cluster(long seed, double cx, double cz, boolean sect) {
		SplittableRandom r = new SplittableRandom(seed ^ 0x7015CA90L);
		List<Volcano> v = new ArrayList<>();
		int n = sect ? 1 + r.nextInt(3) : 2 + r.nextInt(3);
		if (sect) v.add(new Volcano(cx, cz, V_R, V_H, V_CALDERA, r.nextDouble() < 0.5, r.nextLong()));   // the sect's own: quiet or with a lava lake, by even chance
		double a0 = r.nextDouble() * Math.PI * 2;
		for (int i = 0; i < n; i++) {
			double rr = 90 + r.nextDouble() * 50, hh = 60 + r.nextDouble() * 50, cal = 22 + r.nextDouble() * 14;
			double a = a0 + i * Math.PI * 2 / n + (r.nextDouble() - 0.5) * 0.8;
			double d = sect ? 520 + r.nextDouble() * 240 : (i == 0 ? 0 : IN_CLUSTER * (0.8 + r.nextDouble() * 0.6));
			if (!sect && i > 0) a = r.nextDouble() * Math.PI * 2;
			double x = cx + Math.cos(a) * d, z = cz + Math.sin(a) * d;
			boolean clash = false;
			for (Volcano o : v) if (Math.hypot(o.x - x, o.z - z) < o.r + rr + 40) clash = true;
			if (clash) continue;
			v.add(new Volcano(x, z, rr, hh, cal, r.nextDouble() < INERT, r.nextLong()));
		}
		return v;
	}

	/* ------------------------------------------------------------------ the land of a column */

	/** The target height of a column and how much the land is given to it: {H, w}; w 0 where no land reaches. */
	public static double[] at(List<Land> lands, double x, double z) {
		for (Land l : lands) {
			double dx = x - l.x, dz = z - l.z;
			if (l.kind == Kind.WILD) {
				// every cone of the cluster that reaches the column: the greatest weight and the greatest height (Fable 75 B: the first alone cut the land where zones overlap)
				double h = FIRE_PLAIN, w = -1;
				for (Volcano v : l.volcanoes) {
					double d = Math.hypot(x - v.x, z - v.z);
					if (d > v.r + 140) continue;
					h = Math.max(h, FIRE_PLAIN + cone(v, x, z, d));
					w = Math.max(w, 1 - smooth((d - v.r - 20) / 120));
				}
				if (w >= 0) return new double[]{h, w};
				continue;
			}
			double r = Math.hypot(dx, dz);
			if (r > l.reach()) continue;
			double th = Math.atan2(dz, dx);
			double ring = ring(l, th);
			double w = 1 - smooth((r - ring - RING_W + 40) / FADE);
			double h;
			if (l.kind == Kind.FIRE) {
				h = FIRE_PLAIN + 3 * noise(l.seed, x / 90, z / 90);
				for (Volcano v : l.volcanoes) {
					double d = Math.hypot(x - v.x, z - v.z);
					if (d < v.r * 1.25) h = Math.max(h, FIRE_PLAIN + cone(v, x, z, d) + (v.x == l.x && v.z == l.z ? peaks(v, x, z, d) : 0));
				}
			} else if (l.kind == Kind.WATER) h = SectForms.height(l, dx, dz, lake(l, x, z, r, th));   // 2.4.52: Blood Moon's cavern (generation 3)
			else {
				h = PLAIN_H + 3 * noise(l.seed, x / 90, z / 90) + PLAIN_SWELL * noise(l.seed + 1, x / 260, z / 260);
				// (Fable 77 C) the square sect and the great camp are drawn flat at their level: the land is held flat under them
				int[] fl = flat(l.sect);
				if (fl != null) {
					double ox = Math.max(0, Math.max(fl[0] - dx, dx - fl[2])), oz = Math.max(0, Math.max(fl[1] - dz, dz - fl[3]));
					h = PLAIN_H + (h - PLAIN_H) * smooth(Math.hypot(ox, oz) / 48);
				}
				// 2.4.49: the sect's own landform (a peak, a mesa, a ravine, a plateau, a saddle, a pit, a cirque)
				h = SectForms.height(l, dx, dz, h);
			}
			// the ring of mountains: rising from the edge of the fields, craggy, its crest roughened (2.4.47: each sect's own edge)
			if (l.edge == Edge.RIVER && r > ring - 40 && r < ring + 40) {
				// a river round the lands, winding a little, at the sea's level in a cut of its own
				double off = Math.abs(r - ring - 12 * noise(l.seed + 23, Math.cos(th) * 3, Math.sin(th) * 3));
				// (cut 7 under the sea, as the lake's bed is, so the world's own roughness does not lift it dry)
				double wid = RIVER_W * 2, bed = SEA - 7;
				if (off < wid + 6) h = Math.min(h, bed + (h - bed) * smooth((off - wid) / 6));
			}
			// (generation 2 starts where the foothills begin, so they rise from nothing: 2.4.46's lands keep their seam)
			if (r > ring - (l.edge == Edge.RANDOM ? 60 : 160) && rises(l.edge)) {
				double[] e = edgeShape(l.edge);
				double t = (r - ring + 60) / (RING_W * 0.8 * e[1]);
				double crag = 0.35 + 0.75 * ridged(l.seed + 7, x / 240, z / 240) + 0.3 * noise(l.seed + 11, x / 45, z / 45) + 0.1 * noise(l.seed + 13, x / 13, z / 13);
				double rise = RING_H * e[0] * crag * smooth(t) * (1 + 0.45 * ang(l.seed + 3, th, 5)) * pass(l, th) * cover(l, th);
				if (l.edge == Edge.BADLANDS) { double q = rise / 5, f = q - Math.floor(q); rise = 5 * (Math.floor(q) + smooth((f - 0.75) / 0.25)); }   // stepped like the badlands' mesas, a steep riser to each
				// foothills reach into the fields here and there
				rise += 18 * Math.max(0, 0.6 * noise(l.seed + 17, (x * 0.8 + z * 0.6) / 110, (z * 0.8 - x * 0.6) / 110) + 0.4 * noise(l.seed + 19, (x * 0.6 - z * 0.8) / 70, (z * 0.6 + x * 0.8) / 70)) * smooth((r - ring + 160) / 120);
				h = Math.max(h, h + rise);
			}
			return new double[]{h, Math.max(0, Math.min(1, w))};
		}
		return new double[]{0, 0};
	}

	/** Where the ring of mountains begins, at this angle: roughened on the large scale and the middle one. */
	public static double ring(Land l, double th) {
		return LANDS * (1 + RING_ROUGH * ang(l.seed, th, 6)) + 55 * noise(l.seed + 9, Math.cos(th) * 4 + 9, Math.sin(th) * 4 + 9);
	}

	/** † Not every sect is ringed by mountains (Daniel, 2026-11-19): a third have the whole ring, two fifths part of it, the rest none. */
	public static final double RING_FULL = 0.35, RING_PART = 0.75;

	/**
	 * † 2.4.47: the climate the game's biomes see inside a sect's lands, {temperature, vegetation} in the router's
	 * terms: cold and snowy round Frost, dry and hot round the Star Palace, green round the wood sects; the plains'
	 * (2.4.46's) elsewhere. Lands of generation 1 take 2.4.46's for all.
	 */
	public static double[] climate(String sect) {
		// (Fable 77 B, the 26.3 table: temperature rows split at -0.45, -0.15, 0.2, 0.55; vegetation at -0.35, -0.1, 0.1, 0.3)
		return switch (sect == null ? "" : sect) {
			case "frost" -> new double[]{-0.75, 0.0};          // snowy plains and taiga
			case "starpalace" -> new double[]{0.85, -0.75};    // desert
			case "evergreen" -> new double[]{0.0, 0.6};        // dark forest
			case "verdant", "poison" -> new double[]{0.25, 0.4};   // jungle
			case "wind" -> new double[]{0.4, -0.5};            // savanna: the steppe
			case "soul" -> new double[]{0.0, -0.25};           // bare plains
			default -> new double[]{0.1, -0.15};               // plains
		};
	}

	/** The ground a sect is drawn flat on, round its heart (x0, z0, x1, z1), or null: the square sect (SectPlan's footprint) and the great camp. */
	static int[] flat(String sect) {
		if ("tigercrane".equals(sect)) return new int[]{-96 - 16, -176 + 28 - 16, 96 + 16, 160 + 28 + 16};   // SectPlan.FX0..FX1, FZ0..FZ1 less HEART_Z
		if ("wind".equals(sect)) return new int[]{-40 - 16, -40 - 16, 40 + 16, 40 + 16};                     // Sites.GREAT_CAMP_HALF
		return null;
	}

	/** Whether an edge rises (a ring of mountains, hills, cliffs, a valley's walls or badlands). */
	static boolean rises(Edge e) { return e != Edge.RIVER && e != Edge.NONE; }

	/** † An edge's height (times RING_H) and width (times the ring's). */
	static double[] edgeShape(Edge e) {
		return switch (e) {
			case HIGH -> new double[]{1.5, 1.1};
			case CLIFF -> new double[]{0.45, 0.25};
			case HILLS -> new double[]{0.35, 1.3};
			case BADLANDS -> new double[]{0.55, 0.8};
			default -> new double[]{1, 1};
		};
	}

	/** How much of the ring stands at this angle (0 to 1): all of it, an arc of 140 to 270 degrees, or none. */
	public static double cover(Land l, double th) {
		if (l.edge == Edge.VALLEY) {
			// the walls of a valley, east and west; open at its two ends
			double d = Math.abs(Math.sin(th));
			return 1 - smooth((d - 0.55) / 0.25);
		}
		if (l.edge != Edge.RANDOM && l.edge != Edge.CHANCE) return 1;
		SplittableRandom r = new SplittableRandom(l.seed ^ 0xA2C0L);
		double u = r.nextDouble();
		if (u < RING_FULL) return 1;
		if (u >= RING_PART) return 0;
		double half = Math.toRadians(70 + r.nextDouble() * 65), mid = r.nextDouble() * Math.PI * 2;
		double d = Math.abs(Math.atan2(Math.sin(th - mid), Math.cos(th - mid)));
		return 1 - smooth((d - half) / 0.5);
	}

	/** The passes through the ring of mountains, where the roads come in: the range sinks to a third. */
	static double pass(Land l, double th) {
		double f = 1;
		for (int i = 0; i < 3; i++) {
			double a = i * Math.PI * 2 / 3 + 0.7 * ang(l.seed + 60, i, 1), d = Math.atan2(Math.sin(th - a), Math.cos(th - a));
			f = Math.min(f, 1 - 0.7 * Math.exp(-(d / 0.07) * (d / 0.07)));
		}
		return f;
	}

	/** A volcano's height over its base at distance d: the cone, a ragged rim, the caldera's bowl. */
	static double cone(Volcano v, double x, double z, double d) {
		double th = Math.atan2(z - v.z, x - v.x);
		double R = v.r * (1 + 0.10 * ang(v.seed, th, 7)), c = bowl(v, th);
		double skirt = 6 * Math.max(0, Math.min(1, 1 - (d - R) / (0.25 * v.r)));   // a skirt of ejecta round the foot
		if (d >= R) return skirt;
		double rough = 3 * noise(v.seed + 5, x / 11, z / 11) * smooth((R - d) / 20);
		if (d >= c) return v.h * Math.pow((R - d) / (R - c), 1.35) + skirt + rough * (0.3 + 0.7 * smooth((d - c) / 8));
		// the bowl meets the rim without a step (Fable 75 B: it had the skirt's 6 blocks)
		double floor = v.h - (v.inert ? V_DEPTH * 0.8 : V_DEPTH);
		return floor + (v.h + skirt - floor) * Math.pow(d / c, 4) + rough * 0.3;
	}

	/** † The dais in a sect's caldera, where the leader's hall stands: this high over the caldera's floor; an active caldera's lava lies LAVA_UP over its floor (round the dais in a sect's). */
	public static final double DAIS_H = 11, DAIS_R = 0.32, LAVA_UP = 8;

	/** The radius of a volcano's bowl (its caldera) at this angle. */
	public static double bowl(Volcano v, double th) { return v.caldera * (1 + 0.16 * ang(v.seed + 1, th, 9)); }

	/** Whether a column lies in a volcano's bowl, or this many blocks round it. */
	public static boolean inBowl(Volcano v, double x, double z, double margin) {
		return Math.hypot(x - v.x, z - v.z) < bowl(v, Math.atan2(z - v.z, x - v.x)) + margin;
	}

	/**
	 * The lowest a sect's plan may set the ground in a column (Fable 75 A): over the lava lake of an active caldera and
	 * six blocks round it, one above the lava, so that nothing the plan clears or digs lies beside the lava; else MIN_VALUE.
	 */
	public static int lavaFloor(Land l, double x, double z) {
		if (l.kind != Kind.FIRE) return Integer.MIN_VALUE;
		Volcano v = l.volcanoes.get(0);
		return !v.inert && inBowl(v, x, z, 6) ? lavaTop(v) + 1 : Integer.MIN_VALUE;
	}

	/** The top of an active volcano's lava lake. */
	public static int lavaTop(Volcano v) { return (int) Math.floor(FIRE_PLAIN + v.h - V_DEPTH + LAVA_UP); }

	/** The small peaks on the rim of a sect's volcano, where the elders live, and the dais in its caldera. */
	static double peaks(Volcano v, double x, double z, double d) {
		double best = d < v.caldera ? DAIS_H * (1 - smooth((d - v.caldera * DAIS_R) / 8)) : 0;
		for (int i = 0; i < PEAKS; i++) {
			double a = i * Math.PI * 2 / PEAKS + 0.4 * ang(v.seed + 20, i, 1);
			double px = v.x + Math.cos(a) * (v.caldera + 16), pz = v.z + Math.sin(a) * (v.caldera + 16);
			double q = Math.hypot(x - px, z - pz);
			if (q < PEAK_R) best = Math.max(best, PEAK_H * 0.5 * (1 + Math.cos(Math.PI * q / PEAK_R)));
		}
		return best;
	}

	/** The lake: its bed, the shore, the central island and the ring of islands, the rivers out to the mountains, and the fields. */
	static double lake(Land l, double x, double z, double r, double th) {
		double R = l.lake * (1 + 0.18 * ang(l.seed + 2, th, 8));
		double plain = WATER_PLAIN + WATER_PLAIN_RISE * Math.min(1, r / 700) + 2 * noise(l.seed, x / 80, z / 80);
		double h;
		if (r < R) h = SEA - BED - (LAKE_DEEP - BED + 3) * (1 - (r / R) * (r / R));
		else if (r < R + 18) h = SEA - BED + (plain - SEA + BED) * smooth((r - R) / 18);
		else h = plain;
		// the central island
		double isle = isleR(l, th);
		if (r < isle + 8) h = Math.max(h, SEA - BED + (ISLE_H + BED) * (1 - smooth((r - isle + 4) / 12)));
		// the ring of islands, and the elders' islands further out
		for (double[] c : isles(l)) {
			double q = Math.hypot(x - c[0], z - c[1]);
			if (q > c[2] + 6) continue;
			double ir = c[2] * (1 + 0.15 * ang(l.seed + 40 + (long) c[3], Math.atan2(z - c[1], x - c[0]), 4));
			h = Math.max(h, SEA - BED + ((c[3] < RING_ISLES ? RING_ISLE_H : ELDER_ISLE_H) + BED) * (1 - smooth((q - ir + 3) / 9)));
		}
		// the rivers, from the mountains to the sect's outer wall (inside it the courts stand), winding
		// (2.4.52: from the foot of Blood Moon's dome of rock, in generation 3)
		if (r > (l.gen >= 3 && "bloodmoon".equals(l.sect) ? SectForms.N_REACH + SectForms.N_FALL : COURT_R + 25) && r < LANDS * 0.95) {
			for (int i = 0; i < RIVERS; i++) {
				double a = i * Math.PI * 2 / RIVERS + 0.5 * ang(l.seed + 50, i, 1) + 0.45 * noise(l.seed + 70 + i, r / 260, 3.5) * Math.min(1, r / 200) + 0.06 * noise(l.seed + 80 + i, r / 55, 7.5);
				double off = Math.abs(Math.sin(th - a)) * r;
				if (Math.cos(th - a) <= 0) continue;
				double wid = RIVER_W * (1.7 - 0.9 * Math.min(1, r / 800));
				if (off < wid + 4) h = Math.min(h, RIVER_BED + (h - RIVER_BED) * smooth((off - wid) / 4));
			}
		}
		return h;
	}

	/** The central island's radius at this angle. */
	static double isleR(Land l, double th) { return l.lake * ISLE * (1 + 0.15 * ang(l.seed + 4, th, 5)); }

	/**
	 * The lake's other islands, {x, z, radius, index}: indices 0 to 5 the ring (the core court), 6 to 10 the elders' (five of the six
	 * places between the ring's), 11 the grand elders' (the place nearest the gate, which faces +z).
	 */
	public static List<double[]> isles(Land l) { return ISLES.computeIfAbsent(l.gen >= 3 ? ~l.seed : l.seed, k -> islesOf(l)); }

	private static final java.util.Map<Long, List<double[]>> ISLES = new java.util.concurrent.ConcurrentHashMap<>();

	private static List<double[]> islesOf(Land l) {
		List<double[]> out = new ArrayList<>();
		// (2.4.52, generation 3: an island of the ring, the core's, faces the gate, so the way in crosses no elder's island;
		// the elders' lie between the ring's, the grand elders' at the back)
		boolean g3 = l.gen >= 3;
		double ringOff = g3 ? 0.5 : 0, elderOff = g3 ? 0 : 0.5, toward = g3 ? -Math.PI / 2 : Math.PI / 2;
		for (int i = 0; i < RING_ISLES; i++) {
			double a = (i + ringOff) * Math.PI * 2 / RING_ISLES + 0.12 * ang(l.seed + 30, i, 1);
			out.add(new double[]{l.x + Math.cos(a) * l.lake * RING_AT, l.z + Math.sin(a) * l.lake * RING_AT, l.lake * RING_ISLE, i});
		}
		int skip = 0;
		double best = 9;
		for (int k = 0; k < RING_ISLES; k++) { double a = (k + elderOff) * Math.PI * 2 / RING_ISLES, d = Math.abs(Math.atan2(Math.sin(a - toward), Math.cos(a - toward))); if (d < best) { best = d; skip = k; } }
		for (int k = 0, n = 0; k < RING_ISLES; k++) {
			double a = (k + elderOff) * Math.PI * 2 / RING_ISLES + 0.12 * ang(l.seed + 35, k, 1);
			out.add(new double[]{l.x + Math.cos(a) * l.lake * ELDER_AT, l.z + Math.sin(a) * l.lake * ELDER_AT, l.lake * ELDER_ISLE, k == skip ? GRAND_ISLE : RING_ISLES + n++});
		}
		return List.copyOf(out);
	}

	/* ------------------------------------------------------------------ the courts (the sect's walled plot) */

	/** † The courts of a fire or water sect: the walled plot round the heart of its lands reaches this far out (give or take a twentieth). */
	public static final double COURT_R = 285;
	/** A column of the courts: a hole (lava, or open water) inside them, or outside them; DECK is added to a tier where the courts stand over water. */
	public static final int HOLE = -1, OUT = -2, DECK = 16;
	/** The tiers' outer edges on a sect's volcano, from its middle: the residences (caldera and rim), the core, the inner sect; the outer sect to the wall. */
	public static final double V_HIGH = 40, V_CORE = 124, V_INNER = 196;
	/** By the lake: the piers reach in to this share of the shore's radius, and the inner sect's shore this far out from the water; the decks round the islands (the central, the ring's, the elders'). */
	public static final double PIERS = 0.9, SHORE = 75, APRON_MID = 8, APRON_RING = 7, APRON_ELDER = 16;
	/** Half the width of the causeway over a caldera's lava and of the bridges between the islands. */
	public static final int SPAN = 4;

	/** The tier of a column of a sect's courts, dx dz from its land's middle (0 outer to 3 the residences, plus DECK over water), or HOLE or OUT. */
	public static int court(Land l, double dx, double dz) {
		if (l.kind == Kind.PLAIN) return SectForms.court(l, dx, dz);   // 2.4.49
		double d = Math.hypot(dx, dz), th = Math.atan2(dz, dx);
		if (d > COURT_R * (1 + 0.05 * ang(l.seed + 90, th, 5))) return OUT;
		double x = l.x + dx, z = l.z + dz;
		double H = at(List.of(l), x, z)[0];
		if (l.kind == Kind.FIRE) {
			Volcano v = l.volcanoes.get(0);
			double c = v.caldera;
			if (!v.inert && d < bowl(v, th) && H < lavaTop(v) + 1 && !(Math.abs(dx) <= SPAN && dz > 0)) return HOLE;
			double rough = 1 + 0.04 * ang(l.seed + 91, th, 6);
			return d < (c + V_HIGH) * rough ? 3 : d < V_CORE * rough ? 2 : d < V_INNER * rough ? 1 : 0;
		}
		double R = l.lake * (1 + 0.18 * ang(l.seed + 2, th, 8));
		int t = -9;
		if (d < isleR(l, th) + APRON_MID) t = 3;
		for (double[] c : isles(l)) {
			if (t != -9) break;
			double q = Math.hypot(x - c[0], z - c[1]);
			if (q < c[2] + (c[3] < RING_ISLES ? APRON_RING : APRON_ELDER)) t = c[3] < RING_ISLES ? 2 : 3;
		}
		if (t == -9) for (double[] c : isles(l)) {
			if (c[3] >= RING_ISLES) continue;
			// a bridge from each island of the ring out to the piers, and from every other one in to the central island
			double cd = Math.hypot(c[0] - l.x, c[1] - l.z), ux = (c[0] - l.x) / cd, uz = (c[1] - l.z) / cd;
			double along = dx * ux + dz * uz, across = Math.abs(-dx * uz + dz * ux);
			if (across > SPAN) continue;
			if (along > cd && along < R * PIERS + 2) { t = 2; break; }
			if (((int) c[3] & 1) == (l.gen >= 3 ? 1 : 0) && along < cd && along > 0) { t = 2; break; }   // (generation 3: the one facing the gate among them)
		}
		if (t == -9) {
			if (d < R * PIERS) return HOLE;
			t = d < R + SHORE ? 1 : 0;
		}
		return H < SEA ? t + DECK : t;
	}

	/** Where the sectors of a sect's courts are centred, dx dz from its middle: {x, z, tier, role} with role 1 the leader, 2 an elder's peak. */
	public static List<double[]> courtSeeds(Land l) {
		if (l.kind == Kind.PLAIN) return SectForms.seeds(l);   // 2.4.49
		List<double[]> out = new ArrayList<>();
		if (l.kind == Kind.FIRE) {
			Volcano v = l.volcanoes.get(0);
			double c = v.caldera, pr = c + 16;
			out.add(new double[]{0, 0, 3, 1});
			double[] pa = new double[PEAKS];
			for (int i = 0; i < PEAKS; i++) { pa[i] = i * Math.PI * 2 / PEAKS + 0.4 * ang(v.seed + 20, i, 1); out.add(new double[]{Math.cos(pa[i]) * pr, Math.sin(pa[i]) * pr, 3, 2}); }
			for (int i : new int[]{0, 2, 3}) { double a = (pa[i] + pa[(i + 1) % PEAKS] + (i + 1 == PEAKS ? Math.PI * 2 : 0)) / 2; out.add(new double[]{Math.cos(a) * pr, Math.sin(a) * pr, 3, 0}); }
			ring(out, 2, (c + V_HIGH + V_CORE) / 2, 7, 0.5);
			ring(out, 1, V_CORE + (V_INNER - V_CORE) * 0.27, 8, 0);
			ring(out, 1, V_CORE + (V_INNER - V_CORE) * 0.75, 10, 0.5);
			ring(out, 0, V_INNER + 22, 12, 0);
			ring(out, 0, V_INNER + 62, 14, 0.5);
			return out;
		}
		out.add(new double[]{0, 0, 3, 1});
		for (double[] c : isles(l)) out.add(new double[]{c[0] - l.x, c[1] - l.z, c[3] < RING_ISLES ? 2 : 3, c[3] < RING_ISLES || c[3] == GRAND_ISLE ? 0 : 2});
		// the inner sect: each sector reaches from its piers to the back of its shore, so that its paths do not cross open water
		ring(out, 1, l.lake + SHORE * 0.35, 11, 0);
		double o0 = l.lake + SHORE, span = COURT_R - o0;
		ring(out, 0, o0 + span * 0.22, 12, 0.5);
		ring(out, 0, o0 + span * 0.68, 16, 0);
		return out;
	}

	private static void ring(List<double[]> out, int tier, double r, int n, double off) {
		for (int k = 0; k < n; k++) { double a = (k + off) * Math.PI * 2 / n; out.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, tier, 0}); }
	}

	/** The roughness the world's own 3D noise may add (its factor, Fable 74 W1): little in the fields, on the cones and the shore (the plans need the height), more in the ring of mountains. */
	public static final double FACTOR_FLAT = 12, FACTOR_RING = 5;

	public static double factor(List<Land> lands, double x, double z) {
		for (Land l : lands) {
			if (l.kind == Kind.WILD) continue;
			double r = Math.hypot(x - l.x, z - l.z);
			if (r > l.reach()) continue;
			double ring = ring(l, Math.atan2(z - l.z, x - l.x));
			return FACTOR_FLAT + (FACTOR_RING - FACTOR_FLAT) * smooth((r - ring + 20) / 120);
		}
		return 8;
	}

	/** Whether a column is the sects' fertile ground: inside a sect's lands, short of the mountains, above the water. */
	public static boolean fertile(List<Land> lands, double x, double z) {
		for (Land l : lands) {
			if (l.kind == Kind.WILD) continue;
			double r = Math.hypot(x - l.x, z - l.z);
			if (r > l.reach()) continue;
			return r < ring(l, Math.atan2(z - l.z, x - l.x)) - 40;
		}
		return false;
	}

	/** Whether a place is in a sect's field belt: outside its courts' wall (with room for the way round it), well short of the mountains, off its volcanoes. */
	public static boolean fields(Land l, double x, double z) {
		if (l.kind == Kind.WILD) return false;
		double r = Math.hypot(x - l.x, z - l.z);
		if (r < COURT_R * 1.05 + 30 || r > ring(l, Math.atan2(z - l.z, x - l.x)) - 140) return false;
		for (Volcano v : l.volcanoes) if (Math.hypot(x - v.x, z - v.z) < v.r * 1.2) return false;
		return true;
	}

	/** The land a point lies in, or null. */
	public static Land landAt(List<Land> lands, double x, double z) {
		for (Land l : lands) {
			if (l.kind == Kind.WILD) { for (Volcano v : l.volcanoes) if (Math.hypot(x - v.x, z - v.z) < v.r + 140) return l; continue; }
			if (Math.hypot(x - l.x, z - l.z) < l.reach()) return l;
		}
		return null;
	}

	/* ------------------------------------------------------------------ small noises, all pure */

	static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

	/** Angular roughness in [-1, 1]: a few seeded harmonics, the higher ones weaker. */
	static double ang(long seed, double th, int harmonics) {
		SplittableRandom r = new SplittableRandom(seed * 31 + 17);
		double s = 0, n = 0;
		for (int k = 1; k <= harmonics; k++) { double a = 1 / Math.pow(k, 0.8); s += a * Math.sin(k * th + r.nextDouble() * 6.283); n += a; }
		return s / n * 1.6 > 1 ? 1 : s / n * 1.6 < -1 ? -1 : s / n * 1.6;
	}

	public static double hash(long seed, int x, int z) {
		long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
		h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L; h = (h ^ (h >>> 29)) * 0x94D049BB133111EBL; h ^= h >>> 32;
		return (h & 0xFFFFFFL) / (double) 0xFFFFFF * 2 - 1;
	}

	/** Value noise in [-1, 1], smooth between whole coordinates. */
	public static double noise(long seed, double x, double z) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		double fx = x - x0, fz = z - z0, u = fx * fx * (3 - 2 * fx), v = fz * fz * (3 - 2 * fz);
		double a = hash(seed, x0, z0), b = hash(seed, x0 + 1, z0), c = hash(seed, x0, z0 + 1), d = hash(seed, x0 + 1, z0 + 1);
		return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
	}

	/** Ridged noise in [0, 1]: crests where the noise crosses zero, two octaves. */
	static double ridged(long seed, double x, double z) {
		return 0.65 * (1 - Math.abs(noise(seed, x, z))) + 0.35 * (1 - Math.abs(noise(seed + 1, x * 2.1, z * 2.1)));
	}

	/* ------------------------------------------------------------------ the checks */

	/**
	 * A fingerprint of a generation's lands (2.4.49): their places, the height and weight of the land and the courts, over
	 * a grid round every land of three seeds. A published generation must keep its fingerprint for ever: a world made with
	 * it lays its unmade chunks by the same code, so any change would leave a seam. Change the land in a new generation.
	 */
	public static long fingerprint(int v) {
		long h = 0xcbf29ce484222325L;
		for (long seed : new long[]{1, 77, 20261120}) for (Land l : lands(seed, v)) {
			h = mix(h, Double.doubleToLongBits(l.x) ^ Double.doubleToLongBits(l.z) * 31 ^ l.kind.ordinal());
			for (int dz = -1200; dz <= 1200; dz += 37) for (int dx = -1200; dx <= 1200; dx += 37) {
				double[] a = at(List.of(l), l.x + dx, l.z + dz);
				h = mix(h, Double.doubleToLongBits(a[0]) * 31 + Double.doubleToLongBits(a[1]));
			}
			if (l.kind == Kind.WILD) continue;
			for (int dz = -300; dz <= 300; dz += 13) for (int dx = -300; dx <= 300; dx += 13) {
				h = mix(h, court(l, dx, dz));
				// (from generation 3: the floors under the rock, which the land's dress seals round, and the fire sects' flanks)
				if (v >= 3) h = mix(h, Double.doubleToLongBits(SectForms.sunk(l, dx, dz)) ^ (SectForms.flank(l, dx, dz) ? 1 : 0));
			}
			for (double[] c : courtSeeds(l)) for (double q : c) h = mix(h, Double.doubleToLongBits(q));
		}
		return h;
	}
	private static long mix(long h, long x) { return (h ^ x) * 0x100000001b3L; }

	/** † The fingerprints of the published generations (1: 2.4.46, 2: 2.4.47 to 2.4.49, 3: 2.4.50 to 2.4.52). */
	static final long[] PRINTS = {0, 0x39cc001037f76e45L, 0x98743aeba405956fL, 0x841690b22868dd05L};

	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		for (int v = 1; v < PRINTS.length; v++) { long f = fingerprint(v); check.accept(f == PRINTS[v], "the published lands of generation " + v + " are unchanged (fingerprint " + Long.toHexString(f) + ")"); }
		List<Land> a = lands(42), b = lands(42);
		check.accept(a.size() == b.size() && a.get(0).x == b.get(0).x && a.get(a.size() - 1).z == b.get(b.size() - 1).z, "the same seed gives the same lands");
		long sects = a.stream().filter(l -> l.kind != Kind.WILD).count(), wild = a.stream().filter(l -> l.kind == Kind.WILD).count();
		check.accept(sects == 5 && wild >= 3, "every fire and water sect has its lands, and there are wild clusters (" + sects + ", " + wild + ")");
		boolean apart = true;
		for (int i = 0; i < a.size(); i++) for (int j = i + 1; j < a.size(); j++) if (Math.hypot(a.get(i).x - a.get(j).x, a.get(i).z - a.get(j).z) < 2900) apart = false;
		check.accept(apart, "the lands and clusters stand far apart");
		Land fire = a.stream().filter(l -> l.kind == Kind.FIRE).findFirst().orElseThrow(), water = a.stream().filter(l -> l.kind == Kind.WATER).findFirst().orElseThrow();
		Volcano fv = fire.volcanoes.get(0);
		double top = at(a, fire.x + fv.caldera + 8, fire.z)[0], foot = at(a, fire.x + 300, fire.z)[0], cal = at(a, fire.x + fv.caldera * 0.6, fire.z)[0], dais = at(a, fire.x, fire.z)[0];
		check.accept(top > foot + 70 && cal < top - 15 && at(a, fire.x, fire.z)[1] == 1, "a fire sect's volcano rises over its fields, with a caldera at the top");
		check.accept(dais > lavaTop(fv) + 1 && cal < lavaTop(fv), "the leader's dais stands over the caldera's lava (" + Math.round(dais) + ", lava " + lavaTop(fv) + ", floor " + Math.round(cal) + ")");
		int[] tiers = new int[4];
		int holes = 0;
		for (int k = 0; k < 300; k += 3) { int t = court(fire, 0, k); if (t >= 0) tiers[t & 3]++; }
		for (int k = 0; k < 360; k += 5) if (court(fire, Math.cos(Math.toRadians(k)) * fv.caldera * 0.6, Math.sin(Math.toRadians(k)) * fv.caldera * 0.6) == HOLE) holes++;
		check.accept(tiers[0] > 0 && tiers[1] > 0 && tiers[2] > 0 && tiers[3] > 0 && court(fire, 0, 320) == OUT && court(fire, 0, fv.caldera * 0.6) == 3 && (fv.inert || holes > 40),
			"a fire sect's courts climb its volcano, a causeway over the lava (" + java.util.Arrays.toString(tiers) + ", " + holes + " of 72 round the dais lava)");
		int deck = 0, open = 0, ring = 0;
		for (double[] c : isles(water)) if (c[3] < RING_ISLES && (court(water, c[0] - water.x, c[1] - water.z) & 3) == 2) ring++;
		for (int k = 0; k < 360; k += 5) { double r = water.lake * 0.95, t = court(water, Math.cos(Math.toRadians(k)) * r, Math.sin(Math.toRadians(k)) * r); if (t >= DECK) deck++; if (court(water, Math.cos(Math.toRadians(k)) * water.lake * 0.42, Math.sin(Math.toRadians(k)) * water.lake * 0.42) == HOLE) open++; }
		check.accept(ring == RING_ISLES && deck > 20 && open > 20 && court(water, 0, 0) == 3, "a water sect's courts: the core on the ring of islands, piers over the shallows, open water between (" + ring + ", " + deck + ", " + open + ")");
		int under = 0;
		for (double[] c : isles(water)) {
			if (c[3] >= RING_ISLES) continue;
			double mid = Math.atan2(c[1] - water.z, c[0] - water.x) + Math.PI / RING_ISLES;
			if (at(a, water.x + Math.cos(mid) * water.lake * RING_AT, water.z + Math.sin(mid) * water.lake * RING_AT)[0] < SEA) under++;
		}
		check.accept(under >= 5, "a water sect's lake lies under the sea level between its islands (" + under + " of 6)");
		check.accept(at(a, water.x, water.z)[0] > SEA, "the central island stands out of the lake");
		check.accept(at(a, fire.x + 2000, fire.z)[1] == 0 && at(a, fire.x + 600, fire.z)[1] == 1, "the lands are given back to the world beyond the mountains");
		double lo = 1e9, hi = -1e9;
		for (int k = 0; k < 72; k++) { double r = ring(fire, k * Math.PI / 36); lo = Math.min(lo, r); hi = Math.max(hi, r); }
		check.accept(hi - lo > 60, "the edge of the lands is not a circle");
		int full = 0, none = 0, part = 0;
		for (long sd = 1; sd <= 12; sd++) for (Land l : lands(sd)) {
			if (l.kind == Kind.WILD) continue;
			double c0 = cover(l, 0), c1 = cover(l, Math.PI);
			if (c0 == 1 && c1 == 1 && cover(l, 1.5) == 1) full++; else if (c0 == 0 && c1 == 0 && cover(l, 1.5) == 0 && cover(l, 4.5) == 0) none++; else part++;
		}
		check.accept(full > 0 && none > 0 && part > 0, "some lands are ringed by mountains, some in part, some not at all (" + full + ", " + part + ", " + none + ")");
		// Fable 75 B: no cut in the land where a cluster's cones overlap; E: the water the courts leave open lies BED under the sea
		double jump = 0, shallow = -1e9;
		for (long sd = 1; sd <= 12; sd++) for (Land l : lands(sd)) {
			if (l.kind == Kind.WILD) for (Volcano v : l.volcanoes) for (int k = 0; k < 360; k += 3) for (double d = v.r; d < v.r + 140; d += 2) {
				double x = v.x + Math.cos(Math.toRadians(k)) * d, z = v.z + Math.sin(Math.toRadians(k)) * d;
				double[] p0 = at(List.of(l), x, z), p1 = at(List.of(l), x + 0.02, z);
				jump = Math.max(jump, Math.abs(p0[0] * p0[1] - p1[0] * p1[1]));
			}
			if (l.kind == Kind.WATER) for (int dz = -120; dz <= 120; dz += 3) for (int dx = -120; dx <= 120; dx += 3)
				if (court(l, dx, dz) == HOLE) shallow = Math.max(shallow, at(List.of(l), l.x + dx, l.z + dz)[0] - SEA);
		}
		check.accept(jump < 1, "the land of a cluster of volcanoes has no cliffs where their cones meet (greatest step in a fiftieth of a block " + Math.round(jump * 10) / 10.0 + ")");
		check.accept(shallow <= -BED + 0.5, "the open water of a lake lies at least " + (int) BED + " deep (shallowest " + Math.round(shallow * 10) / 10.0 + ")");
		boolean kerb = fv.inert || lavaFloor(fire, fire.x + fv.caldera * 0.6, fire.z) == lavaTop(fv) + 1 && lavaFloor(fire, fire.x + 300, fire.z) == Integer.MIN_VALUE;
		check.accept(kerb, "a sect's plan keeps over the lava of its caldera and round it");
		// 2.4.47: every sect's lands (generation 2); generation 1 unchanged
		List<Land> one = lands(42, 1), two = lands(42, 2);
		double sum = 0; int cnt = 0;
		for (long sd : new long[]{42, 7, 123456789L}) {
			List<Land> ls = lands(sd, 1);
			for (Land l : ls) for (int i = -60; i <= 60; i++) for (int j = -60; j <= 60; j++) {
				double[] q = at(ls, l.x + i * 23.7, l.z + j * 23.7);
				sum += q[0] * q[1] * (1 + (cnt++ % 7)) + factor(ls, l.x + i * 23.7, l.z + j * 23.7);
			}
		}
		// the sum as 2.4.46's own classes give it (o-2.4.46c, 2026-11-20): a world of 2.4.46 keeps its land to the last block
		check.accept(one.size() == a.size() && Math.abs(sum - 47684289.732758) < 1e-3 && cnt == 483153, "a world of 2.4.46 keeps its lands (generation 1: " + String.format(java.util.Locale.ROOT, "%.6f", sum) + ")");
		int placed = 0, short2 = 0, apart2 = 0;
		for (long sd = 1; sd <= 12; sd++) {
			List<Land> ls = lands(sd, 2);
			long n = ls.stream().filter(l -> l.kind != Kind.WILD).count();
			if (n == ALL.length) placed++; else short2++;
			for (int i = 0; i < ls.size(); i++) for (int j = i + 1; j < ls.size(); j++) {
				Land p = ls.get(i), q = ls.get(j);
				double need = p.kind == Kind.WILD && q.kind == Kind.WILD ? 4000 : p.kind == Kind.WILD || q.kind == Kind.WILD ? (p.kind == Kind.WILD ? q : p).reach() + 900 : SECT_APART;
				if (Math.hypot(p.x - q.x, p.z - q.z) < need) apart2++;
			}
		}
		check.accept(short2 == 0 && apart2 == 0, "every sect has its lands in a world of 2.4.47, far apart (" + placed + " of 12 seeds, " + apart2 + " too close)");
		Land thunder = two.stream().filter(l -> "thunder".equals(l.sect)).findFirst().orElse(null);
		check.accept(thunder != null && Math.hypot(thunder.x, thunder.z) > thunder.reach() && Math.hypot(thunder.x, thunder.z) < 2200, "the starting sect's lands are near the world's middle but leave the spawn outside them");
		Land frost = two.stream().filter(l -> "frost".equals(l.sect)).findFirst().orElseThrow(), soul = two.stream().filter(l -> "soul".equals(l.sect)).findFirst().orElseThrow(),
			bagua = two.stream().filter(l -> "bagua".equals(l.sect)).findFirst().orElseThrow(), poison = two.stream().filter(l -> "poison".equals(l.sect)).findFirst().orElseThrow();
		double fr = ring(frost, 0), sr = ring(soul, 0), br = ring(bagua, 0);
		double frostHi = at(two, frost.x + fr + 150, frost.z)[0], soulHi = at(two, soul.x + sr + 150, soul.z)[0], baguaRiver = at(two, bagua.x + br, bagua.z)[0];
		double poisonEast = at(two, poison.x + ring(poison, 0) + 150, poison.z)[0], poisonNorth = at(two, poison.x, poison.z - ring(poison, -Math.PI / 2) - 150)[0];
		check.accept(frostHi > PLAIN_H + 60 && soulHi < PLAIN_H + 15 && baguaRiver < SEA && poisonEast > poisonNorth + 30,
			"each sect's lands have their own edge: high mountains, none, a river, a valley's walls (" + Math.round(frostHi) + ", " + Math.round(soulHi) + ", " + Math.round(baguaRiver) + ", " + Math.round(poisonEast) + "/" + Math.round(poisonNorth) + ")");
		double jump2 = 0;
		for (Land l : two) {
			if (l.kind != Kind.PLAIN) continue;
			for (int k = 0; k < 360; k += 4) for (double d = 0; d < l.reach(); d += 7) {
				double x = l.x + Math.cos(Math.toRadians(k)) * d, z = l.z + Math.sin(Math.toRadians(k)) * d;
				double[] p0 = at(two, x, z), p1 = at(two, x + 0.02, z);
				jump2 = Math.max(jump2, Math.abs(p0[0] * p0[1] - p1[0] * p1[1]));
			}
		}
		check.accept(jump2 < 1, "no sect's lands have a cliff cut into them by the code (greatest step in a fiftieth of a block " + Math.round(jump2 * 100) / 100.0 + ")");
	}
}
