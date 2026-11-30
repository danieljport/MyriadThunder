package com.myriadthunder.core.fx;

import java.util.function.BiConsumer;

/**
 * 2.5.1.11 (F5): how big an effect is drawn, from the caster's realm (tau) and the kind of effect. The size staircase of the
 * graphics design (design.json "reach", Daniel 2026-11-25): a small step for each realm inside a tier and a jump at each
 * new tier, so an ultimate is 5 blocks across at Qi Gathering, 13 at Core Formation, 32 at Heavenly Being, 80 at Star
 * Shattering and 109 at True Immortal. Pictures only: the hit areas of the rules are not read from here.
 */
public final class FxReach {
	private FxReach() {}

	/** tau where each tier starts (Spark, Form, Manifestation, Law and World) and the size at that start. */
	public static final double[] TIER_AT = {0, 3, 5, 8}, TIER_X = {1, 2.6, 6.4, 16};
	public static final double STEP = 0.12;
	/** blocks at x1: an ultimate's footprint across, an area's radius per block of rule radius, a strike's impact, a ward. */
	public static final double ULT_BASE = 5, AREA_BASE = 0.7, STRIKE_BASE = 1.5, WARD_BASE = 2.9;

	/** 1 to 4: Spark (tau under 3), Form (3 to 5), Manifestation (5 to 8), Law and World (8 and up). */
	public static int tier(double tau) { return tau >= 8 ? 4 : tau >= 5 ? 3 : tau >= 3 ? 2 : 1; }

	/** The realm's size factor X: 1 at Qi Gathering, 21.76 at True Immortal. */
	public static double x(double tau) {
		double t = Math.max(0, tau);
		int i = tier(t) - 1;
		return TIER_X[i] * (1 + STEP * (t - TIER_AT[i]));
	}

	/** How strongly a kind of effect follows the staircase (an ultimate fully, a buff hardly). */
	public static double power(String kind) {
		return switch (kind == null ? "" : kind) {
			case "ultimate" -> 1;
			case "area" -> 0.85;
			case "strike" -> 0.6;
			case "ward" -> 0.35;
			case "buff", "movement" -> 0.3;
			default -> 0.5;
		};
	}

	/** The kind's own size factor K = X to the kind's power. */
	public static double k(String kind, double tau) { return Math.pow(x(tau), power(kind)); }

	public static double ultimateAcross(double tau) { return ULT_BASE * x(tau); }
	public static double areaRadius(double ruleRadius, double tau) { return (ruleRadius > 0 ? ruleRadius : 4) * AREA_BASE * k("area", tau); }
	public static double strikeImpact(double tau) { return STRIKE_BASE * k("strike", tau); }
	public static double projectile(double tau) { return 1.3 * Math.pow(k("strike", tau), 0.8); }
	public static double ward(double tau) { return WARD_BASE * k("ward", tau); }

	/** The element palettes the effects know, in a fixed order (the index travels in FxNet's arg). */
	public static final String[] PALS = {"none", "metal", "wood", "water", "fire", "earth", "lightning", "wind", "ice", "martial", "taiji"};

	public static int pal(String el) {
		for (int i = 0; i < PALS.length; i++) if (PALS[i].equals(el)) return i;
		return 0;
	}

	public static String pal(int i) { return i >= 0 && i < PALS.length ? PALS[i] : "none"; }

	/** The mastery fraction f = (stage - 1) / (stages - 1), 0 at the first stage and 1 at the last. */
	public static double mastery(int stage, int stages) { return stages <= 1 ? 1 : Math.max(0, Math.min(1, (stage - 1) / (double) (stages - 1))); }

	public static void selfTest(BiConsumer<Boolean, String> check) {
		double[][] want = {{0, 5}, {3, 13}, {5, 32}, {8, 80}, {11, 108.8}};
		for (double[] w : want) check.accept(Math.abs(ultimateAcross(w[0]) - w[1]) < 0.06, "fx reach: an ultimate at tau " + w[0] + " is " + w[1] + " blocks across, got " + ultimateAcross(w[0]));
		boolean up = true;
		for (double t = 0; t < 11; t += 0.05) if (x(t + 0.05) < x(t) - 1e-9) up = false;
		check.accept(up, "fx reach: the staircase never shrinks as the realm rises");
		check.accept(x(3) / x(2.99) > 1.8 && x(5) / x(4.99) > 1.8 && x(8) / x(7.99) > 1.8, "fx reach: each new tier is a jump of nearly twice or more");
		check.accept(x(2.99) / x(0) < 1.4, "fx reach: the steps inside a tier are small");
		check.accept(k("buff", 11) < k("strike", 11) && k("strike", 11) < k("area", 11) && k("area", 11) < k("ultimate", 11), "fx reach: kinds grow in the order buff, strike, area, ultimate");
		check.accept(tier(0) == 1 && tier(3) == 2 && tier(5) == 3 && tier(8) == 4 && tier(11) == 4, "fx reach: the four tiers start at 0, 3, 5 and 8");
		check.accept(mastery(1, 4) == 0 && mastery(4, 4) == 1 && mastery(1, 1) == 1, "fx reach: mastery runs from 0 at the first stage to 1 at the last");
	}
}
