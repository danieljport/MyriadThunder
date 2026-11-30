package com.myriadthunder.core;

import java.util.Map;

/**
 * 2.5.0.0: the entries the game itself writes into the Codex, and the rule that finds each one. A rule reads only the
 * cultivator (and the view, when the server has one); it must be cheap, because every rule of every unmet entry runs
 * twice a second per player. The words are in CodexText (generated from tools/ui/codex_text.py).
 */
final class CodexData {
	private CodexData() {}

	private static int order;

	static boolean created(Cultivator c, View v) { return c.created; }

	static boolean qi(Cultivator c) { return c.path().qi(); }

	static boolean martial(Cultivator c) { return c.path().martial(); }

	static int sum(int[] a) { int n = 0; if (a != null) for (int x : a) n += x; return n; }

	static boolean anyLaw(Cultivator c, boolean intents) {
		if (c.laws == null) return false;
		for (Map.Entry<String, Integer> e : c.laws.entrySet()) if (e.getValue() > 0 && e.getKey().startsWith("i_") == intents) return true;
		return false;
	}

	static boolean sealed(Cultivator c) { return c.sealed >= 1 || c.msealed >= 1 || c.ms >= 1 || c.r >= 1; }

	static boolean measured(Cultivator c) { return !Entry.unread(c); }

	static int wins(Cultivator c) { return sum(c.masterWins); }

	static boolean anyMastery(Cultivator c, int atLeast) {
		if (c.abil == null || c.abil.mastery == null) return false;
		for (int m : c.abil.mastery.values()) if (m >= atLeast) return true;
		return false;
	}

	static boolean sect(Cultivator c) { return c.sect != null; }

	private static Codex.Entry e(String id, String cat) { return Codex.add(new Codex.Entry(id, cat, order++)); }

	static void register() {
		String[][] cats = {{"first", "First steps"}, {"self", "Your body and root"}, {"arts", "Arts and laws"}, {"craft", "Crafts and gear"}, {"world", "The world"}, {"sects", "Sects and people"}};
		for (int i = 0; i < cats.length; i++) Codex.cat(cats[i][0], Codex.P + "cat." + cats[i][0], i * 10);

		/* first steps */
		e("welcome", "first").rule(2, CodexData::created);
		e("controls", "first").rule(2, CodexData::created);
		e("qi", "first").rule(2, CodexData::created).rule(4, (c, v) -> sealed(c));
		e("meditation", "first").rule(2, CodexData::created).rule(4, (c, v) -> c.meditate >= 120);
		e("circulation", "first").rule(2, CodexData::created).rule(4, (c, v) -> sealed(c));   // circulating no longer tempers (2.4.12): the first sealed step is what the entry waits for
		e("breath", "first").rule(2, CodexData::created).rule(4, (c, v) -> c.breathLeft > 0 || c.breathCd > 0);
		e("foundation", "first").rule(2, (c, v) -> sealed(c)).rule(4, (c, v) -> Data.foundGrade(Math.max(c.fp, c.tq)) >= 0);
		e("realms", "first").rule(2, (c, v) -> qi(c)).rule(4, (c, v) -> qi(c) && c.r >= 1);
		e("breakthrough", "first").rule(2, (c, v) -> qi(c) && Rules.atLastStep(c)).rule(4, (c, v) -> qi(c) && c.r >= 1);
		e("tribulation", "first").rule(2, (c, v) -> qi(c) && (c.r >= 2 || (c.r >= 1 && Rules.atLastStep(c)))).rule(4, (c, v) -> c.lessons > 0);
		e("masters", "first").rule(2, (c, v) -> (qi(c) && c.r >= 1 && Rules.atLastStep(c)) || wins(c) > 0).rule(4, (c, v) -> wins(c) > 0);
		e("heartdemon", "first").rule(2, (c, v) -> c.duelPending > 0 || c.ascendReady).rule(4, (c, v) -> martial(c) && c.martialRealm() > 4);

		/* your body and root */
		e("paths", "self").rule(2, CodexData::created).rule(4, (c, v) -> c.r >= 1 || c.ms >= 3);
		e("root", "self").rule(2, CodexData::created).rule(4, (c, v) -> measured(c));
		for (Data.Element el : Data.Element.values()) e("el_" + el.id(), "self").rule(4, (c, v) -> measured(c) && c.root != null && c.root.contains(el.name()));
		e("physique", "self").rule(2, (c, v) -> c.phys != null && !c.physDormant && measured(c)).rule(4, (c, v) -> Physiques.purity(c) >= 2);
		e("attributes", "self").rule(2, (c, v) -> c.freePts > 0 || sum(c.attrs) > 0).rule(4, (c, v) -> sum(c.attrs) >= 10);
		e("age", "self").rule(2, (c, v) -> c.playSec > 900 || c.r >= 1).rule(4, (c, v) -> c.lifePills > 0 || c.r >= 2 || c.lives > 1);
		e("pills", "self").rule(2, (c, v) -> c.brewed > 0 || c.qiPillLeft > 0 || c.enlPillLeft > 0 || c.playSec > 420).rule(4, (c, v) -> c.brewed >= 5);
		e("martial_training", "self").rule(2, (c, v) -> martial(c)).rule(4, (c, v) -> martial(c) && c.ms >= 1);
		e("flight", "self").rule(2, (c, v) -> c.flightTold).rule(4, (c, v) -> c.flightFreeTold);

		/* arts and laws */
		e("methods", "arts").rule(2, (c, v) -> (c.methods != null && c.methods.known.size() >= 3) || c.r >= 1 || c.ms >= 3).rule(4, (c, v) -> c.methods != null && c.methods.known.size() >= 5);
		e("abilities", "arts").rule(2, CodexData::created).rule(4, (c, v) -> c.abil != null && (c.abil.known.size() >= 6 || c.abil.casts >= 30));
		e("mastery", "arts").rule(2, (c, v) -> c.abil != null && c.abil.casts >= 1).rule(4, (c, v) -> anyMastery(c, 2));
		e("laws", "arts").rule(2, (c, v) -> qi(c) && ((v != null && v.lawsOpen) || anyLaw(c, false))).rule(4, (c, v) -> anyLaw(c, false));
		e("intents", "arts").rule(2, (c, v) -> martial(c) && ((v != null && v.lawsOpen) || anyLaw(c, true))).rule(4, (c, v) -> anyLaw(c, true));
		e("points", "arts").rule(2, (c, v) -> martial(c)).rule(4, (c, v) -> sum(c.points) > 0);
		e("taiji", "arts").rule(2, (c, v) -> c.taiji != 0 || c.laws.containsKey("yin") || c.laws.containsKey("yang")).rule(4, (c, v) -> (c.taiji != 0 || c.laws.containsKey("yin") || c.laws.containsKey("yang")) && Data.taijiBand(c.taiji) == 2);
		e("streak", "arts").rule(2, (c, v) -> v != null && v.streakOpen).rule(4, (c, v) -> v != null && v.streakOpen && !c.places.isEmpty());

		/* crafts and gear */
		e("alchemy", "craft").rule(2, (c, v) -> c.brewed > 0 || !c.furnace.isEmpty() || c.alchXp > 0 || c.waitingPill || c.playSec > 420 || (v != null && v.nearFurnace)).rule(4, (c, v) -> c.alchLvl >= 2);
		e("furnace", "craft").rule(2, (c, v) -> c.brewed > 0 || (v != null && v.nearFurnace)).rule(4, (c, v) -> c.brewed > 0);
		e("forge", "craft").viaNote(2).viaNote(4);
		e("formations", "craft").viaNote(2).viaNote(4);
		e("gear", "craft").rule(2, (c, v) -> v != null && v.gearFound).viaNote(4);
		e("storage", "craft").viaNote(2).viaNote(4);
		e("baths", "craft").rule(2, (c, v) -> v != null && (v.nearBath || v.bathing)).rule(4, (c, v) -> v != null && v.bathing);

		/* the world */
		e("qi_density", "world").rule(2, (c, v) -> c.meditate > 0).rule(4, (c, v) -> v != null && v.field >= 2);
		e("veins", "world").rule(2, (c, v) -> v != null && v.veinText != null).rule(4, (c, v) -> v != null && v.depleted);
		e("journal", "world").rule(2, (c, v) -> c.journalGiven || !c.places.isEmpty()).rule(4, (c, v) -> c.places.size() >= 5);
		e("regions", "world").rule(2, (c, v) -> c.regions >= 2).rule(4, (c, v) -> c.regions >= 3);
		e("dungeons", "world").rule(2, (c, v) -> c.stories != null && !c.stories.isEmpty()).rule(4, (c, v) -> c.stories != null && c.stories.size() >= 2);

		/* sects and people */
		e("sects", "sects").rule(2, (c, v) -> !c.known.isEmpty() || sect(c)).rule(4, (c, v) -> sect(c));
		e("entry", "sects").rule(2, (c, v) -> !c.known.isEmpty() || sect(c)).rule(4, (c, v) -> sect(c) && measured(c));
		e("ranks", "sects").rule(2, (c, v) -> sect(c)).rule(4, (c, v) -> sect(c) && c.rank >= 1);
		e("merit", "sects").rule(2, (c, v) -> sect(c)).rule(4, (c, v) -> sect(c) && (c.meritEarned > 0 || c.tokens > 0));
		e("missions", "sects").rule(2, (c, v) -> sect(c)).rule(4, (c, v) -> c.mission != null || (sect(c) && c.meritEarned > 0));
		e("residence", "sects").rule(2, (c, v) -> sect(c) && (c.tokens > 0 || c.journalGiven)).rule(4, (c, v) -> sect(c) && c.rank >= 1);
		e("master", "sects").rule(2, (c, v) -> c.master != null).rule(4, (c, v) -> c.master != null && c.favour > 0);
		e("daily_life", "sects").rule(2, (c, v) -> sect(c) && (c.mealLeft > 0 || c.lessonLeft > 0 || c.lectureLeft > 0 || c.dutyDay >= 0)).rule(4, (c, v) -> c.dutyDone);
		e("tournaments", "sects").rule(2, (c, v) -> c.tourneyDay >= 0 || c.peakKnown || c.grandDay >= 0).rule(4, (c, v) -> c.sectWins > 0 || c.grandWins > 0);
		e("wars", "sects").rule(2, (c, v) -> sect(c) && v != null && v.relations != null && !v.relations.isEmpty()).rule(4, (c, v) -> sect(c) && c.rank >= Data.RANK_ELDER);
		e("law", "sects").rule(2, (c, v) -> c.offences > 0 || !c.banned.isEmpty()).rule(4, (c, v) -> !c.banned.isEmpty());
		e("villages", "sects").rule(2, (c, v) -> !c.village.isEmpty()).rule(4, (c, v) -> c.village.values().stream().anyMatch(x -> Math.abs(x) >= 1));
		e("wandering", "sects").rule(2, (c, v) -> c.renown > 0 || c.noSectSec > 3600).rule(4, (c, v) -> c.renown >= 10);
		e("hermits", "sects").rule(2, (c, v) -> c.hermit != null || !c.graves.isEmpty()).rule(4, (c, v) -> c.hermitDay >= 0 || !c.graves.isEmpty());
	}
}
