package com.myriadthunder.core;

/**
 * 2.4.30 Formations II (plan 6C): the numbers for the thermal, tribulation and sacrifice arrays, arrays of arrays
 * and the micro-formations (focus). Every number is †.
 *
 * Sacrifice values are in minutes of the offerer's own meditation, so an offering is worth the same share of a
 * cultivator's day at every realm (Daniel 2026-11-18: any living entity or qi item, members included, the reward in
 * proportion to the risk). A demonic array turns them into qi at once; an orthodox one into boons and sect merit.
 */
public final class FormationRules {
	private FormationRules() {}

	/* ---------- arrays of arrays and focus ---------- */
	/** Each other awake core within a full array's reach of this one adds this share of strength, up to NEST_MAX of them. */
	public static final double NEST = 0.25;
	public static final int NEST_MAX = 2;
	/** Focus (a micro-formation): spread widens the reach and weakens it; focus narrows and strengthens it. */
	public static final int FOCUS_REACH = 4;
	public static final double FOCUS_STRENGTH = 0.25;

	public static double nested(double strength, int others) { return strength * (1 + NEST * Math.min(NEST_MAX, Math.max(0, others))); }
	public static int focusReach(int reach, int focus) { return Math.max(4, reach - FOCUS_REACH * Integer.signum(focus)); }
	public static double focusStrength(double s, int focus) { return s * (1 + FOCUS_STRENGTH * Integer.signum(focus)); }

	/* ---------- thermal ---------- */
	/** A thermal array by a pill furnace: brews take this share less time. (By the forge, see Forging.THERMAL_*.) */
	public static final double THERMAL_BREW = 0.25;

	/* ---------- tribulation ---------- */
	/** A tribulation array takes this share of each bolt, from strength 1 up to the cap. */
	public static double tribShare(double strength) { return Math.min(TRIB_CAP, 0.12 + 0.08 * Math.max(0, strength)); }
	public static final double TRIB_CAP = 0.30;
	/** Tribulations faced with an array's help in a row before the foundation pays; what it pays each time after. */
	public static final int TRIB_FREE = 2;
	public static final double TRIB_FP = 1.0;

	/* ---------- sacrifice ---------- */
	/** Minutes a day (a game day, twenty minutes of play) an offerer can draw from sacrifice: a boost of at most two fifths of meditating, not a way round the ladder; each offering of a day is worth less than the last. */
	public static final double DAY_CAP = 8, REPEAT = 0.9;
	/** A fellow member of the offerer's sect is worth this much more: the risk is the membership. */
	public static final double MEMBER = 2.0;

	public static double crystal(int grade) { return 0.25 * Math.pow(2.2, Math.max(0, grade)); }
	public static double beastCore(int tier) { return 0.3 * Math.pow(1.25, Math.max(1, tier)); }
	public static double herb(int tier, boolean rare) { return (rare ? 0.12 : 0.05) * Math.max(1, tier); }
	public static double pill(int tier) { return 0.2 * Math.max(1, tier); }
	public static double weapon(int grade) { return 2 * Math.pow(3, Math.max(0, grade)); }
	/** An item that holds qi: by what it holds now. */
	public static double qiItem(double qi) { return Math.max(0, qi) / 100; }

	/** A creature: farm animal, ordinary hostile (by its health), a region master, a great one by name. */
	public static double animal() { return 0.05; }
	public static double hostile(double maxHealth) { return 0.1 + Math.max(0, maxHealth) / 40; }
	public static double master(double maxHealth) { return 20 + Math.max(0, maxHealth) / 20; }
	public static double great(String id) {
		return switch (id) {
			case "minecraft:ender_dragon" -> 300;
			case "minecraft:wither", "minecraft:warden" -> 200;
			case "minecraft:elder_guardian" -> 30;
			case "myriadthunder:heart_demon" -> 20;
			default -> -1;
		};
	}
	/** A cultivator: worth more the higher above you, less below, within bounds. */
	public static double cultivator(double tauVictim, double tauOfferer, boolean member) {
		double m = Math.max(0.5, Math.min(30, 5 * Math.pow(2, tauVictim - tauOfferer)));
		return member ? m * MEMBER : m;
	}

	/** What an offering of these minutes is worth today, after the day's offerings so far (count, minutes). */
	public static double today(double minutes, int count, double drawn) {
		double v = minutes * Math.pow(REPEAT, Math.max(0, count));
		return Math.max(0, Math.min(v, DAY_CAP - drawn));
	}

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(crystal(0) > 0.2 && crystal(0) < 0.3 && crystal(1) / crystal(0) > 2 && crystal(1) / crystal(0) < 2.5, "a Lowest crystal is a quarter minute, each grade about twice the last");
		check.accept(animal() < hostile(20) && hostile(20) < hostile(40) && hostile(40) < master(200) && master(200) < great("minecraft:wither"), "creatures rise from beasts of the field to the great ones");
		check.accept(cultivator(6, 4, false) > cultivator(4, 4, false) && cultivator(20, 4, false) == 30 && cultivator(4, 4, true) == 2 * cultivator(4, 4, false), "a cultivator is worth more above you, capped, and a member twice");
		check.accept(today(10, 0, 0) == DAY_CAP && today(2, 1, 0) < 2 && today(1, 0, DAY_CAP) == 0, "the day's cap and repeats hold");
		check.accept(nested(1, 5) == 1 + NEST * NEST_MAX && focusReach(16, 1) == 12 && focusStrength(1, -1) < 1, "nesting is capped; focus trades reach for strength");
		check.accept(tribShare(0) > 0.1 && tribShare(10) == TRIB_CAP, "a tribulation array takes a capped share of each bolt");
	}
}
