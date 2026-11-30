package com.myriadthunder.core;

import java.util.function.BiConsumer;

/**
 * 2.4.57 Sect events: now and then a day in a sect brings something out of the ordinary, while one of its disciples is
 * at home to see it. Pure rules, so the coretest can check them; the world side is SectEventRun.
 * <ul>
 *   <li>a beast tide at dusk: three waves come at the main gate from the land outside, the last led by a great beast;</li>
 *   <li>a rival sect's spy by night: a figure in dark robes near the library, who fights when found and runs when beaten;</li>
 *   <li>a visiting elder of another sect at midday, who spares each disciple a word of guidance.</li>
 * </ul>
 */
public final class SectEvents {
	private SectEvents() {}

	public enum Kind { NONE, TIDE, SPY, VISITOR }

	/** † One day in five a sect has an event. */
	public static final double CHANCE = 0.2;
	/** The hours (ticks of the day) each begins in, and when it is over whatever happened. */
	public static final int TIDE_FROM = 12500, TIDE_BY = 14500, TIDE_TO = 18000;
	public static final int SPY_FROM = 14000, SPY_BY = 20000, SPY_TO = 22500;
	public static final int VISIT_FROM = 6000, VISIT_BY = 9000, VISIT_TO = 11500;
	/** † The tide: three waves, of 3, 4 and 5 beasts; the next comes when one is driven off, or after this many seconds anyway. */
	public static final int WAVES = 3, WAVE_GAP = 45;
	/** † The spy is found by a disciple this near who can see them. */
	public static final int SPOT = 8;
	/** An event with none of the sect's players in its grounds for this long passes by. */
	public static final int ABSENT_SECONDS = 60;
	/** † Rewards, in bouts' worth of contribution (Halls.meritScale): each beast felled, the tide held, the spy taken. */
	public static final double BEAST_BOUTS = 0.5, HELD_BOUTS = 2, SPY_BOUTS = 3;

	static long mix(long z) {
		z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
		z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
		return z ^ (z >>> 33);
	}

	static double unit(long seed, long day, int salt) { return (mix(seed * 0x9E3779B97F4A7C15L + day * 0xC2B2AE3D27D4EB4FL + salt) >>> 11) * 0x1.0p-53; }

	/** The day's event in a sect (seed: the site's), if any. A sect with no rival or enemy is visited rather than spied on. */
	public static Kind of(long seed, long day, boolean hasFoe) {
		if (unit(seed, day, 1) >= CHANCE) return Kind.NONE;
		double k = unit(seed, day, 2);
		return k < 0.4 ? Kind.TIDE : k < 0.7 && hasFoe ? Kind.SPY : Kind.VISITOR;
	}

	/** Does the event begin at this time of day (it begins once, with a player there to see it)? */
	public static boolean opens(Kind k, long t) {
		long u = Math.floorMod(t, 24000L);
		return switch (k) {
			case TIDE -> u >= TIDE_FROM && u < TIDE_BY;
			case SPY -> u >= SPY_FROM && u < SPY_BY;
			case VISITOR -> u >= VISIT_FROM && u < VISIT_BY;
			default -> false;
		};
	}

	/** The time of day by which the event is over. */
	public static int until(Kind k) { return switch (k) { case TIDE -> TIDE_TO; case SPY -> SPY_TO; case VISITOR -> VISIT_TO; default -> 0; }; }
	/** The time of day it may begin from (a forced event lasts as long as a natural one). */
	public static int from(Kind k) { return switch (k) { case TIDE -> TIDE_FROM; case SPY -> SPY_FROM; case VISITOR -> VISIT_FROM; default -> 0; }; }

	/** How many beasts in wave w (from 0). */
	public static int waveSize(int w) { return 3 + w; }

	/** † A tide beast's health, as a multiple of its kind's (at least 30): by the band of the disciple it comes against; the leader as a named beast. */
	public static double beastHealth(int band, boolean leader) { return leader ? 3 + band : 1 + band; }
	/** † Its bite, as a multiple of its kind's. */
	public static double beastBite(int band) { return 1.25 + 0.25 * band; }

	/** Contribution for so many bouts' worth at this strength. */
	public static double merit(double bouts, double tau) { return Math.round(bouts * Halls.meritScale(tau)); }

	public static void selfTest(BiConsumer<Boolean, String> check) {
		int[] n = new int[4];
		for (long d = 0; d < 4000; d++) n[of(77, d, true).ordinal()]++;
		double share = (4000 - n[0]) / 4000.0;
		check.accept(share > 0.17 && share < 0.23, "about one day in five has a sect event (" + share + ")");
		check.accept(n[1] > 200 && n[2] > 120 && n[3] > 120, "tides, spies and visitors all come");
		boolean spy = false;
		for (long d = 0; d < 4000; d++) spy |= of(77, d, false) == Kind.SPY;
		check.accept(!spy, "a sect with no foe is never spied on");
		check.accept(of(77, 123, true) == of(77, 123, true) && of(5, 9, true) == of(5, 9, true), "the day's event is fixed by the sect and the day");
		int same = 0;
		for (long d = 0; d < 400; d++) if (of(1, d, true) == of(2, d, true)) same++;
		check.accept(same < 400, "sects keep their own days");
		check.accept(opens(Kind.TIDE, 24000L * 5 + 13000) && !opens(Kind.TIDE, 15000) && opens(Kind.SPY, 19000) && !opens(Kind.SPY, 21000)
			&& opens(Kind.VISITOR, 7000) && !opens(Kind.VISITOR, 12000) && !opens(Kind.NONE, 7000), "the tide at dusk, the spy by night, the visitor by day");
		for (Kind k : new Kind[]{Kind.TIDE, Kind.SPY, Kind.VISITOR}) check.accept(until(k) > from(k) && until(k) <= 24000, k + " ends the day it began");
		check.accept(waveSize(0) + waveSize(1) + waveSize(2) == 12 && beastHealth(1, true) > beastHealth(1, false) && beastBite(2) == 1.75, "the tide's waves and beasts");
		check.accept(merit(SPY_BOUTS, 3) > merit(HELD_BOUTS, 3) && merit(HELD_BOUTS, 3) > merit(BEAST_BOUTS, 3) && merit(BEAST_BOUTS, 1) > 0, "a spy pays most, the tide held next, a beast least");
	}
}
