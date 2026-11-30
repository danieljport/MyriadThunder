package com.myriadthunder.core;

import java.util.function.BiConsumer;

/**
 * 2.5.1.7: Imperial Support: the pure rule of who holds it and what it multiplies (release design w517/design.md,
 * section 3.3 item 1, D-I1 and D-I2; spec plan-2.5/imperial-charter-spec.md Part A). OWNER: WP-I.
 *
 * The Crown's banners and wards lend a Pillar's disciples strength against the unorthodox sects: blows dealt to an
 * unorthodox foe x1.10 (x1.15 inside an imperial ward), blows taken from one x0.95. It lasts 15 seconds from the last
 * blow either way and is one instance, never stacking. A Retainer of the Court holds it at half strength
 * (1 + (m - 1) x 0.5); no Retainer state exists in 2.5.1.7, so the world always passes courtRank 0, and Charter
 * standing is always kept (outOfCharter false). Both stay inputs so the rule and its tests are whole.
 * Every number here is † (taken on "carry on" 2026-11-23); they are constants here, never in myriadthunder_tune.json.
 */
public final class ImperialSupport {
	private ImperialSupport() {}

	/** Blows dealt to an unorthodox foe, outside and inside an imperial ward; blows taken from one. † */
	public static final double DEALT = 1.10, DEALT_WARD = 1.15, TAKEN = 0.95;
	/** A Retainer of the Court holds the support at this share of its strength. † */
	public static final double HALF = 0.5;
	/** Seconds the support lasts from the last blow with an unorthodox foe. † */
	public static final double FADE_SEC = 15;
	/** Cultivator.status keys: the support is on; the support is withdrawn for the rest of the fight. */
	public static final String KEY = "imperial_support", WITHDRAWN = "imperial_withdrawn";

	/** Whether a sect is one of the six Pillars (Sects.kind OPEN). */
	public static boolean pillar(String sect) { return sect != null && Sects.of(sect) != null && Sects.kind(sect) == Sects.Kind.OPEN; }

	/** Whether a sect is unorthodox (Blood Moon, Poison Valley, Soul-Reaping, the Wandering Wind). */
	public static boolean unorthodox(String sect) { return sect != null && Sects.of(sect) != null && Sects.kind(sect) == Sects.Kind.UNORTHODOX; }

	/** The share of the support a holder has: 1 for a Pillar's disciple, HALF for a Retainer of the Court, 0 for anyone else. */
	public static double strength(String holderSect, int courtRank) {
		if (unorthodox(holderSect)) return 0;   // an unorthodox disciple never holds the Crown's support
		if (pillar(holderSect)) return 1;
		return courtRank > 0 ? HALF : 0;
	}

	/** {dealt, taken} multipliers; {1, 1} when the support does not apply. */
	public static double[] mult(String holderSect, int courtRank, String targetSect, boolean inWard, boolean lawBroken, boolean outOfCharter, boolean targetYielded) {
		return new double[]{factor(holderSect, courtRank, targetSect, inWard, lawBroken, outOfCharter, targetYielded, true),
			factor(holderSect, courtRank, targetSect, inWard, lawBroken, outOfCharter, targetYielded, false)};
	}

	/** One of the two multipliers (dealt when dealt is true, else taken), with nothing made on the way: the blow's hook calls this. */
	public static double factor(String holderSect, int courtRank, String targetSect, boolean inWard, boolean lawBroken, boolean outOfCharter, boolean targetYielded, boolean dealt) {
		if (!unorthodox(targetSect) || lawBroken || outOfCharter || targetYielded) return 1;
		double s = strength(holderSect, courtRank);
		if (s <= 0) return 1;
		double m = dealt ? (inWard ? DEALT_WARD : DEALT) : TAKEN;
		return 1 + (m - 1) * s;
	}

	/** Run from coretest: the spec's table (D-I1, D-I2). */
	public static void selfTest(BiConsumer<Boolean, String> check) {
		row(check, "a Pillar disciple against a Blood Moon raider", mult("sword", 0, "bloodmoon", false, false, false, false), 1.10, 0.95);
		row(check, "the same fight inside an imperial ward", mult("sword", 0, "bloodmoon", true, false, false, false), 1.15, 0.95);
		row(check, "a Dojo disciple (tigercrane, legacy)", mult("tigercrane", 0, "bloodmoon", false, false, false, false), 1.00, 1.00);
		row(check, "a hidden sect's target (bagua)", mult("sword", 0, "bagua", false, false, false, false), 1.00, 1.00);
		row(check, "a beast (no sect)", mult("sword", 0, null, false, false, false, false), 1.00, 1.00);
		row(check, "a Pillar against a Pillar (thunder on frost)", mult("thunder", 0, "frost", false, false, false, false), 1.00, 1.00);
		row(check, "a Retainer of the Court (court rank 1, no sect)", mult(null, 1, "poison", false, false, false, false), 1.05, 0.975);
		row(check, "a Retainer inside a ward", mult(null, 1, "soul", true, false, false, false), 1.075, 0.975);
		row(check, "a Pillar who is also a Retainer holds it at full strength", mult("frost", 1, "wind", false, false, false, false), 1.10, 0.95);
		row(check, "law broken during the fight", mult("sword", 0, "bloodmoon", true, true, false, false), 1.00, 1.00);
		row(check, "a yielded target", mult("sword", 0, "bloodmoon", true, false, false, true), 1.00, 1.00);
		row(check, "the holder's sect out of Charter standing", mult("sword", 0, "bloodmoon", false, false, true, false), 1.00, 1.00);
		row(check, "an unorthodox holder", mult("soul", 0, "bloodmoon", false, false, false, false), 1.00, 1.00);
		row(check, "an unorthodox holder with a court rank", mult("wind", 1, "poison", true, false, false, false), 1.00, 1.00);
		row(check, "no sect and no court rank", mult(null, 0, "bloodmoon", true, false, false, false), 1.00, 1.00);
		// every Pillar holds it, and every unorthodox sect is its target; no other sect is either
		int pillars = 0, unorth = 0;
		for (String s : Sects.ALL.keySet()) { if (pillar(s)) pillars++; if (unorthodox(s)) unorth++; }
		check.accept(pillars == 6 && unorth == 4, "Imperial Support: six Pillars hold it and four unorthodox sects are its targets (" + pillars + ", " + unorth + ")");
		for (String s : new String[]{"thunder", "sword", "furnace", "verdant", "frost", "ironmountain"}) check.accept(pillar(s), "Imperial Support: " + s + " is a Pillar");
		for (String s : new String[]{"bloodmoon", "poison", "soul", "wind"}) check.accept(unorthodox(s), "Imperial Support: " + s + " is unorthodox");
		check.accept(!pillar("tigercrane") && !unorthodox("tigercrane") && !pillar(null) && !unorthodox(null) && !pillar("nosuch"), "Imperial Support: the Dojo, no sect and an unknown sect are neither");
		// the hook's single multiplier is the table's
		check.accept(factor("sword", 0, "bloodmoon", true, false, false, false, true) == mult("sword", 0, "bloodmoon", true, false, false, false)[0]
			&& factor("sword", 0, "bloodmoon", true, false, false, false, false) == mult("sword", 0, "bloodmoon", true, false, false, false)[1], "Imperial Support: factor agrees with mult");
		check.accept(FADE_SEC == 15 && !KEY.equals(WITHDRAWN), "Imperial Support: 15 seconds from the last blow, two status keys");
	}

	private static void row(BiConsumer<Boolean, String> check, String what, double[] m, double dealt, double taken) {
		check.accept(Math.abs(m[0] - dealt) < 1e-9 && Math.abs(m[1] - taken) < 1e-9,
			String.format(java.util.Locale.ROOT, "Imperial Support: %s deals x%.3f and takes x%.3f (want %.3f, %.3f)", what, m[0], m[1], dealt, taken));
	}
}
