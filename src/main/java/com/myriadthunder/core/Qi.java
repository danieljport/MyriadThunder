package com.myriadthunder.core;

import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Phase;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The qi of the world: how dense it is in a place, phase by phase. Pure Java, worked out from the world seed,
 * so the server, the client display and the balance bot all agree on it.
 *
 * Density is 1 on plain ground. The land adds to single phases (water in a glacier or jungle, wood in jungle or
 * forest, earth in desert, caves or plains, fire in the Nether or desert, metal underground or in villages),
 * qi veins add the most, and crystals, formations and mats are what a cultivator adds by hand.
 */
public final class Qi {
	private Qi() {}

	/** One qi vein. phase: the element it carries. body: a tempering ground, which feeds martial training instead of Qi. */
	public record Vein(int x, int z, int grade, Phase phase, boolean body) {
		public int radius() { return Data.VEIN_RADIUS[grade]; }
		/** Density this vein adds at a point: strongest at its heart, fading to nothing at its reach. */
		public double at(double px, double pz) {
			double dx = px - x, dz = pz - z, R = radius();
			double d2 = dx * dx + dz * dz;
			if (d2 >= R * R) return 0;
			// 2.4.22: a smooth plateau that eases out to nothing at the reach (was (1 - d/R)^2, a narrow spike)
			double t2 = d2 / (R * R), f = 1 - t2;
			return Data.VEIN_PEAK[grade] * f * f;
		}
	}

	static long mix(long seed, long a, long b, long salt) {
		long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
		h ^= h >>> 31; h *= 0x7FB5D329728EA185L; h ^= h >>> 27; h *= 0x81DADEF4BC2DD44DL; h ^= h >>> 33;
		return h;
	}

	public static Random rng(long seed, long a, long b, long salt) { return new Random(mix(seed, a, b, salt)); }

	public static int rollGrade(Random r) {
		double x = r.nextDouble();
		for (int g = 0; g < Data.VEIN_ODDS.length; g++) { if (x < Data.VEIN_ODDS[g]) return g; x -= Data.VEIN_ODDS[g]; }
		return 0;
	}

	/**
	 * The natural veins of one cell of the grid (about one per biome). Usually one, of a random grade; a second in
	 * the same place is far less likely, a third less likely again, and so on.
	 */
	public static List<Vein> cell(long seed, int cx, int cz) {
		Random r = rng(seed, cx, cz, 71);
		List<Vein> out = new ArrayList<>(1);
		if (r.nextDouble() >= Data.VEIN_CELL_ODDS) return out;
		int m = Data.VEIN_CELL / 8;
		int x = cx * Data.VEIN_CELL + m + r.nextInt(Data.VEIN_CELL - 2 * m), z = cz * Data.VEIN_CELL + m + r.nextInt(Data.VEIN_CELL - 2 * m);
		do out.add(new Vein(x, z, rollGrade(r), Phase.values()[r.nextInt(5)], false));
		while (r.nextDouble() < Data.VEIN_EXTRA && out.size() < 6);
		return out;
	}

	/** Every natural vein that could reach this point. */
	public static List<Vein> near(long seed, double x, double z) {
		int cx = (int) Math.floor(x / Data.VEIN_CELL), cz = (int) Math.floor(z / Data.VEIN_CELL);
		List<Vein> out = new ArrayList<>(4);
		int n = Data.VEIN_REACH;
		for (int i = -n; i <= n; i++) for (int k = -n; k <= n; k++) out.addAll(cell(seed, cx + i, cz + k));
		Vein st = start(seed);
		if (st.at(x, z) > 0) out.add(st);
		return out;
	}

	/**
	 * 2.4.22 (†): the start's vein. Every world has a Low vein within a few chunks of the world's middle (where players begin), so a
	 * start in poor land is not much poorer than the average. A field only: it has no outcrop.
	 */
	public static Vein start(long seed) {
		Random r = rng(seed, 0, 0, 113);
		return new Vein(r.nextInt(97) - 48, r.nextInt(97) - 48, 1, Phase.values()[r.nextInt(5)], false);
	}

	/** What the land itself adds. */
	public static final class Land {
		public boolean glacier, jungle, forest, desert, plains, nether, underground, village;
	}

	/** The density of each of the Five Phases (index: Phase.ordinal()), and of body tempering at index 5. */
	public static double[] plain() { return new double[]{1, 1, 1, 1, 1, 1}; }

	public static void addLand(double[] dens, Land l) {
		if (l.glacier) dens[Phase.WATER.ordinal()] += 0.5;
		if (l.jungle) { dens[Phase.WATER.ordinal()] += 0.3; dens[Phase.WOOD.ordinal()] += 0.4; }
		if (l.forest) dens[Phase.WOOD.ordinal()] += 0.3;
		if (l.desert) { dens[Phase.EARTH.ordinal()] += 0.3; dens[Phase.FIRE.ordinal()] += 0.3; }
		if (l.plains) dens[Phase.EARTH.ordinal()] += 0.25;
		if (l.nether) dens[Phase.FIRE.ordinal()] += 0.6;
		if (l.underground) { dens[Phase.EARTH.ordinal()] += 0.3; dens[Phase.METAL.ordinal()] += 0.35; }
		if (l.village) dens[Phase.METAL.ordinal()] += 0.3;
	}

	public static void addVein(double[] dens, Vein v, double x, double z) {
		double s = v.at(x, z);
		if (s <= 0) return;
		if (v.body()) { dens[5] += s; return; }
		for (int p = 0; p < 5; p++) dens[p] += s * (v.phase() == null ? 0.75 : v.phase().ordinal() == p ? 1 : 0.5);
	}

	/** Crystals and formations carry qi of no one phase. */
	public static void addPlain(double[] dens, double s) {
		for (int p = 0; p < 5; p++) dens[p] += s;
	}

	/** Several placed crystals in reach: the strongest counts in full, each one after it for less. strengths must be sorted, strongest first. */
	public static double stack(double[] strengths, int n) {
		double sum = 0, w = 1;
		for (int i = 0; i < n; i++) { sum += strengths[i] * w; w *= Data.CRYSTAL_STACK; }
		return sum;
	}

	/** The density a cultivator with this root draws on: the mean over the elements of the root. */
	public static double field(double[] dens, List<Element> root) {
		double s = 0;
		int n = 0;
		for (Element e : root) { s += dens[e.phase.ordinal()]; n++; }
		if (n == 0) { for (int p = 0; p < 5; p++) s += dens[p]; n = 5; }
		return Math.max(0.1, Math.min(Data.FIELD_CAP, s / n));
	}

	/** What a place does for body training: half of the qi above plain ground, plus any tempering ground. */
	public static double bodyField(double[] dens, List<Element> root) {
		return Math.max(0.1, Math.min(Data.FIELD_CAP, 1 + Data.BODY_SHARE * (field(dens, root) - 1) + (dens[5] - 1)));
	}

	/** The phase that is densest here, for the display. */
	public static Phase strongest(double[] dens) {
		int best = -1;
		for (int p = 0; p < 5; p++) if (dens[p] > 1.02 && (best < 0 || dens[p] > dens[best])) best = p;
		return best < 0 ? null : Phase.values()[best];
	}
}
