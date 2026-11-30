package com.myriadthunder.core;

import java.util.Map;

/**
 * The villages on a sect's outskirts (2.4.48): three kinds by the sect's alignment, and what each village thinks of
 * you. A village's opinion of you carries to its sect (the standing link): half of every change in the village is
 * a change in the sect's standing with you. Pure rules, so the coretest can check them.
 */
public final class Villages {
	private Villages() {}

	/** Open (orthodox sects), wary (neutral, hidden and nomadic sects), shuttered (unorthodox sects). */
	public enum Style { OPEN, WARY, SHUT }

	/** Each sect's villages, from the approved layout sheet (sect-layouts-data.json, village_style). */
	static final Map<String, Style> STYLE = Map.ofEntries(
		Map.entry("thunder", Style.OPEN), Map.entry("sword", Style.OPEN), Map.entry("frost", Style.WARY), Map.entry("verdant", Style.OPEN),
		Map.entry("ironmountain", Style.OPEN), Map.entry("tigercrane", Style.OPEN), Map.entry("poison", Style.SHUT), Map.entry("soul", Style.SHUT),
		Map.entry("wind", Style.WARY), Map.entry("vajra", Style.OPEN), Map.entry("bagua", Style.WARY), Map.entry("evergreen", Style.WARY),
		Map.entry("starpalace", Style.WARY), Map.entry("taijisword", Style.WARY), Map.entry("furnace", Style.OPEN), Map.entry("cauldron", Style.SHUT),
		Map.entry("phoenix", Style.OPEN), Map.entry("bloodmoon", Style.SHUT), Map.entry("dragon", Style.WARY));

	public static Style style(String sect) { return STYLE.getOrDefault(sect, Style.WARY); }

	/** How many villages a sect has on its outskirts †: three round an open sect's fields, two round the others. */
	public static int count(String sect) { return SectForms.of(sect) == SectForms.Form.PLATEAU ? SectForms.ROADS : style(sect) == Style.OPEN ? 3 : 2; }   // 2.4.49 †: Wind's, one on each of its roads

	/** The share of a change in a village's opinion that reaches its sect †. */
	public static final double CARRY = 0.5;
	/** Paying the inn or the healer †; it counts only while the village thinks less of you than TRADE_CAP. */
	public static final double TRADE = 1, TRADE_CAP = 15;
	/** Killing one of the village's people †. */
	public static final double KILL = -30;
	/** Below this the village will not serve you †. */
	public static final double SHUN = -20;
	/** A sect this hostile to you closes its villages to you as well (the same line as the sect's own "an enemy"). */
	public static final double ENEMY = -50;

	public static double opinion(Cultivator c, String village) { return c.village.getOrDefault(village, 0.0); }

	/** Change what a village thinks of you, and carry its share to the sect. Returns the village's new opinion. */
	public static double change(Cultivator c, String village, String sect, double delta) {
		double was = opinion(c, village), now = Math.max(-100, Math.min(100, was + delta));
		c.village.put(village, now);
		double moved = now - was;
		if (sect != null && moved != 0) c.rep.merge(sect, moved * CARRY, Double::sum);
		return now;
	}

	/** A paid service: the village warms to you a little, until it already thinks well of you. */
	public static double traded(Cultivator c, String village, String sect) {
		return opinion(c, village) < TRADE_CAP ? change(c, village, sect, TRADE) : opinion(c, village);
	}

	/** Whether the village's inn, healer and lodge will serve you. */
	public static boolean serves(Cultivator c, String village, String sect) {
		return opinion(c, village) > SHUN && (sect == null || c.rep.getOrDefault(sect, 0.0) > ENEMY);
	}

	/** The word for an opinion: 0 cold, 1 wary, 2 neutral, 3 friendly, 4 warm. */
	public static int band(double o) { return o <= SHUN ? 0 : o < -5 ? 1 : o < 5 ? 2 : o < TRADE_CAP ? 3 : 4; }

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		Cultivator c = new Cultivator();
		for (String s : STYLE.keySet()) check.accept(count(s) >= 2, "every sect's villages are counted: " + s);
		check.accept(STYLE.size() == 19, "the village style of all 19 sects");
		check.accept(style("thunder") == Style.OPEN && style("soul") == Style.SHUT && style("wind") == Style.WARY, "open, shuttered and wary villages by sect");
		double o = change(c, "hamlet_thunder_0", "thunder", 4);
		check.accept(o == 4 && c.rep.get("thunder") == 2.0, "the standing link: half of a village's opinion carries to its sect");
		for (int i = 0; i < 40; i++) traded(c, "hamlet_thunder_0", "thunder");
		check.accept(opinion(c, "hamlet_thunder_0") == TRADE_CAP, "trade warms a village only up to its cap");
		change(c, "hamlet_soul_0", "soul", KILL);
		check.accept(!serves(c, "hamlet_soul_0", "soul") && c.rep.get("soul") == KILL * CARRY, "a killing shuts the village and costs the sect's standing too");
		change(c, "hamlet_soul_0", "soul", -500);
		check.accept(opinion(c, "hamlet_soul_0") == -100 && c.rep.get("soul") == -50, "an opinion stops at -100, and only what moved carries");
		Cultivator e = new Cultivator();
		e.rep.put("poison", -60.0);
		check.accept(!serves(e, "hamlet_poison_0", "poison") && serves(e, "hamlet_verdant_0", "verdant"), "an enemy of the sect is not served in its villages");
		check.accept(band(-30) == 0 && band(0) == 2 && band(20) == 4, "opinion bands");
	}
}
