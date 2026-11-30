package com.myriadthunder.core;

/**
 * 2.4.33 (plan 4A): realm-scaled digging. A cultivator's body digs faster as it rises, by the realm-equivalent tau (so
 * the martial path is never the slow miner). Gentle in the first hour (Mortal to Qi Building), strong later, so that at
 * True Immortal mundane rock falls at once to a good pick while obsidian and the spirit ores still take a moment. It is
 * an attribute modifier (block break speed), so client and server agree and unbreakable blocks stay unbreakable. All †.
 */
public final class Mining {
	private Mining() {}

	/** The extra digging speed (added to x1) at each whole realm, Mortal (0) to True Immortal (11). */
	public static final double[] BONUS = {0, 0.15, 0.35, 0.6, 1.0, 1.6, 2.4, 3.5, 5, 7, 10, 15};

	/** The extra digging speed at a tau, between the realms' values. */
	public static double bonus(double tau) {
		if (!(tau > 0)) return 0;
		int i = (int) Math.floor(tau);
		if (i >= BONUS.length - 1) return BONUS[BONUS.length - 1];
		double f = tau - i;
		return BONUS[i] + (BONUS[i + 1] - BONUS[i]) * f;
	}

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(bonus(0) == 0 && bonus(-1) == 0 && bonus(Double.NaN) == 0, "a mortal digs as anyone");
		check.accept(bonus(2) < 0.4, "the first hour is barely changed");
		check.accept(Math.abs(bonus(4.5) - 1.3) < 1e-9 && bonus(11) == 15 && bonus(30) == 15, "between realms the speed is drawn between them, and stops at the top");
		boolean rising = true;
		for (int i = 1; i < BONUS.length; i++) rising &= BONUS[i] > BONUS[i - 1];
		check.accept(rising, "each realm digs faster than the last");
		// a diamond pick (8) on stone (1.5) breaks at once from a speed of 45: at the top, yes; at Core Formation, no
		check.accept(8 * (1 + bonus(11)) >= 45 && 8 * (1 + bonus(3)) < 45, "stone falls at once only at the top");
	}
}
