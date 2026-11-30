package com.myriadthunder.core;

/**
 * 2.4.30 (plan 7B): the forge, its numbers. Forging is heat, five hammer strikes and a quench. Each strike is judged
 * by where the hammer's mark lies when it falls and whether the metal is hot enough; the quench by the glow. Together
 * they make the piece's purity: 100 is the grade's base (every item made before 2.4.30, and anything from a crafting
 * table, counts as 100), up to 120 with skill. An average attempt makes a usable piece: the floor is high for the
 * easy grades, so the martial path is never held back by the minigame. Purity scales a weapon's damage and durability
 * and a gear piece's qi, and from 105 and 115 opens one and two sockets for beast cores. A thermal array by the forge
 * keeps the heat longer and widens its band. Every number is †.
 */
public final class Forging {
	private Forging() {}

	public static final int STRIKES = 5;
	/** By difficulty (0 easiest: a first spirit weapon or cold iron; 3 hardest: heaven gold or spirit steel). */
	public static final double[] BAND = {0.34, 0.28, 0.22, 0.16};          // the width of the heat band (heat runs 0 to 1)
	public static final double[] MARK = {0.30, 0.24, 0.18, 0.14};          // the width of the hammer's gold mark (of the sweep)
	public static final double[] SWEEP_S = {1.6, 1.35, 1.15, 0.95};        // seconds for the hammer's mark to cross and come back
	public static final double[] FLOOR = {90, 85, 78, 70};                 // the least purity a finished piece can have
	public static final double HEAT_FALL = 0.10, BELLOWS = 0.09;            // heat lost a second; heat a pump of the bellows adds
	public static final double QUENCH_S = 3.0;                             // seconds for the glow to fade from white to dark
	public static final double TOP = 120, BASE = 100;
	/** A thermal array by the forge: the heat falls this much slower, and the band is this much wider. */
	public static final double THERMAL_FALL = 0.6, THERMAL_BAND = 0.06;
	/** Socket bonuses: attack damage for a weapon for each tier of the beast core set in it; qi for a gear piece (share a tier). */
	public static final double SOCKET_DAMAGE = 0.35, SOCKET_QI = 0.03;
	/** The crystals a temper costs (of the piece's grade), and how many crystals a reforge one grade up costs (as before). */
	public static final int TEMPER_CRYSTALS = 2, REFORGE_CRYSTALS = 8;

	/** The heat band's centre and half width for a difficulty. */
	public static double band(int diff, boolean thermal) { return (BAND[clamp(diff)] + (thermal ? THERMAL_BAND : 0)) / 2; }
	public static final double BAND_MID = 0.7;

	/** One strike's quality: mark is 0 at the gold centre and 1 at the sweep's end; hot whether the heat was in the band. */
	public static double strike(int diff, double mark, boolean hot) {
		double half = MARK[clamp(diff)];
		double q = mark <= half ? 1 - 0.3 * mark / half : Math.max(0, 0.7 * (1 - (mark - half) / (1 - half)));
		return Math.max(0, Math.min(1, q)) * (hot ? 1 : 0.4);
	}

	/** The quench: glow 0 (dark) to 1 (white) when it was pressed; best at a cherry red, 0.45. */
	public static double quench(double glow) { return Math.max(0, 1 - Math.abs(glow - 0.45) / 0.45); }

	/** The purity of a finished piece. */
	public static double purity(int diff, double[] strikes, double quench) {
		double avg = 0;
		for (double s : strikes) avg += Math.max(0, Math.min(1, s));
		avg /= Math.max(1, strikes.length);
		double p = 70 + 50 * (0.75 * avg + 0.25 * Math.max(0, Math.min(1, quench)));
		return Math.round(Math.max(FLOOR[clamp(diff)], Math.min(TOP, p)));
	}

	public static int sockets(double purity) { return purity >= 115 ? 2 : purity >= 105 ? 1 : 0; }

	/** What purity does to damage, durability and qi: in proportion. */
	public static double factor(double purity) { return purity / BASE; }

	static int clamp(int d) { return Math.max(0, Math.min(3, d)); }

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		double[] avg = {0.55, 0.55, 0.55, 0.55, 0.55}, best = {1, 1, 1, 1, 1}, worst = {0, 0, 0, 0, 0};
		check.accept(purity(0, avg, 0.5) >= 90 && purity(0, avg, 0.5) <= 105, "an average attempt at an easy forge makes a usable piece (about base)");
		check.accept(purity(3, best, 1) == TOP, "a perfect attempt reaches the top of the band");
		check.accept(purity(0, worst, 0) == FLOOR[0] && purity(3, worst, 0) == FLOOR[3], "a failed attempt still makes a piece, at the floor");
		check.accept(strike(1, 0, true) == 1 && strike(1, 0, false) < 0.5 && strike(1, 1, true) == 0, "a strike is best on the mark and when hot");
		check.accept(sockets(100) == 0 && sockets(110) == 1 && sockets(120) == 2, "purity opens sockets");
		check.accept(quench(0.45) == 1 && quench(1) < quench(0.6), "the quench is best at cherry red");
	}
}
