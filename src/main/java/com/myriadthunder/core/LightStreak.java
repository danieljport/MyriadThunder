package com.myriadthunder.core;

/**
 * 2.4.29: Light Streak, the numbers. From Nascent Soul (or its martial equal) the body can become a streak of light and
 * cross the land on its own to a chosen place. It is always faster than flight: twice sprinting flight at Nascent Soul,
 * rising to eight times at True Immortal. It spends half what flight would for the same distance. Late game, so it is
 * not held to the pacing (Daniel 2026-11-19). Every number is †.
 */
public final class LightStreak {
	private LightStreak() {}

	/** Where the body can first become light: Nascent Soul. */
	public static final double MIN_TAU = 4;
	/** Sprinting flight, in blocks a second, at Minecraft flying speed 0.05 (creative flight). */
	public static final double SPRINT_FLIGHT_BPS = 21.6;
	/** The streak's multiple of sprinting flight: at Nascent Soul, and at True Immortal (tau 11). */
	public static final double MULT_LOW = 2, MULT_HIGH = 8;
	/** On land not yet loaded the streak slows to this (blocks a second), and never below a little over flight. */
	public static final double FLOOR_BPS = 24, FLOOR_OVER_FLIGHT = 1.1;
	/** Its cost for a block, as a share of what flight spends for that block. */
	public static final double COST_SHARE = 0.5;
	/** How far it can go in one streak, and how near is too near to bother. */
	public static final int MAX_DIST = 30000, MIN_DIST = 64;
	/** How high above the ground ahead it flies. */
	public static final int CRUISE = 12;

	public static boolean open(double tau) { return tau >= MIN_TAU; }

	/** Sprinting flight at this realm, in blocks a second. */
	public static double flightBps(double tau) { return Data.flightSpeed(tau) / 0.05 * SPRINT_FLIGHT_BPS; }

	public static double mult(double tau) { return MULT_LOW + (MULT_HIGH - MULT_LOW) * Math.max(0, Math.min(1, (tau - MIN_TAU) / (11 - MIN_TAU))); }

	/** Full speed, in blocks a second. */
	public static double speed(double tau) { return flightBps(tau) * mult(tau); }

	/** The speed over land not yet loaded, in blocks a second. */
	public static double floor(double tau) { return Math.min(speed(tau), Math.max(FLOOR_BPS, FLOOR_OVER_FLIGHT * flightBps(tau))); }

	/** Qi (or martial training) for one block. */
	public static double costPerBlock(double tau) { return Data.flightCost(tau) / flightBps(tau) * COST_SHARE; }

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		boolean faster = true;
		for (double t = MIN_TAU; t <= 11; t += 0.1) faster &= speed(t) > flightBps(t) * 1.5 && floor(t) > flightBps(t);
		check.accept(faster, "a light streak always outruns flight, even on new land");
		check.accept(speed(MIN_TAU) > 30 && speed(MIN_TAU) < 45, "a streak at Nascent Soul runs at about 37 blocks a second");
		check.accept(speed(11) > 8 * speed(MIN_TAU), "a streak is far faster at the top of the realms");
		check.accept(costPerBlock(6) * flightBps(6) < Data.flightCost(6), "a streak spends less for a block than flight");
		check.accept(!open(3.9) && open(4), "the body becomes light from Nascent Soul");
	}
}
