package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.1.8 (Daniel 2026-11-29, ruling 8): the people of the family trees age alongside the player. The trees hold each
 * person's age when the world first ran 2.5.1.8 (WorldData.agesFrom); every world year since (the same clock the player
 * ages by, two years to the hour of play) adds a year. Looks stay as the pack fixed them: only the age shown moves.
 * Nobody dies of it yet: a shown age stops a year short of the realm's life span, and {@link #lineEnds} (unused) names
 * who would have reached it, for the day tree lines are allowed to shrink.
 */
public final class TreeAges {
	private TreeAges() {}

	/** The age to show: the tree's age plus the whole years passed, never past a year short of the realm's life span. */
	public static Integer shown(Integer age, int r, double years) {
		if (age == null) return null;
		int add = (int) Math.max(0, Math.floor(years));
		double life = Data.LIFESPAN[Math.max(0, Math.min(Data.LIFESPAN.length - 1, r))];
		long cap = Double.isInfinite(life) ? Integer.MAX_VALUE : (long) life - 1;
		return (int) Math.max(age, Math.min((long) age + add, cap));
	}

	/** Whether a living person of the trees has run out of years after this many years (for the shrinking of lines). */
	public static boolean spent(FamilyTrees.Person p, double years) {
		if (!p.a() || p.g() == null) return false;
		double life = Data.LIFESPAN[Math.max(0, Math.min(Data.LIFESPAN.length - 1, p.r()))];
		return !Double.isInfinite(life) && p.g() + Math.max(0, Math.floor(years)) >= life;
	}

	/**
	 * Unused for now (ruling 8): the living people of the trees whose years have run out, eldest first, so a later
	 * release can let their lines shrink (a death, a successor). Never called by the game in 2.5.1.8.
	 */
	public static List<String> lineEnds(double years) {
		List<FamilyTrees.Person> out = new ArrayList<>();
		for (FamilyTrees.Person p : FamilyTrees.people()) if (spent(p, years)) out.add(p);
		out.sort((a, b) -> Integer.compare(b.g(), a.g()));
		List<String> ids = new ArrayList<>();
		for (FamilyTrees.Person p : out) ids.add(p.i());
		return ids;
	}

	/** Coretest: the arithmetic, and that nothing is spent on day one. */
	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(shown(40, 3, 0.0) == 40 && shown(40, 3, 10.7) == 50 && shown(215, 3, 30) == 219 && shown(225, 3, 5) == 225
			&& shown(null, 3, 5) == null && shown(300, 11, 1000) == 1300,
			"tree ages: a year for each world year, held a year short of the realm's life span");
		List<String> now = lineEnds(0), later = lineEnds(500);
		check.accept(later.containsAll(now) && later.size() > now.size() && now.size() <= 4,
			"tree ages: lines would shrink only with the years (" + now.size() + " past their span in the lore, " + later.size() + " after 500 years)");
	}
}
