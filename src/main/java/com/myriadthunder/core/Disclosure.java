package com.myriadthunder.core;

/**
 * 2.5.0.0, F8: which sections of the cultivation screen (K) the player has met. A section appears the first time its
 * subject is found, and stays (the answer is written on the cultivator, so it is kept when you leave a sect or the next
 * life begins). Nothing about a rule is ever hidden, only the screen that shows it; the options page can turn the
 * hiding off, and a screen the game itself opens is always shown.
 *
 * The rule of thumb: a section is met no later than the first moment the game points at it (a hint that names its tab).
 */
public final class Disclosure {
	private Disclosure() {}

	/** The sections, in the order the screen lists them. These ids are CultivationScreen.Tab ids. */
	public static final String[] TABS = {"cultivate", "codex", "methods", "body", "martial", "laws", "alchemy", "sect", "gear", "chronicle"};

	/** The two sections every life has from its first moment. */
	public static boolean always(String tab) { return tab.equals("cultivate") || tab.equals("codex"); }

	/** Does the subject of this section exist for this cultivator now? v is null where there is no view. */
	public static boolean met(Cultivator c, View v, String tab) {
		if (c == null || !c.created) return always(tab);
		switch (tab) {
			case "cultivate": case "codex": return true;
			case "body": return c.freePts > 0 || CodexData.sum(c.attrs) > 0 || c.sealed >= 1 || c.msealed >= 1 || c.r >= 1 || c.ms >= 1 || CodexData.measured(c);   // being measured shows the root and the body: the section comes with it
			case "methods": return (c.abil != null && (c.abil.casts >= 1 || c.abil.known.size() >= 3)) || (c.methods != null && c.methods.known.size() >= 3) || c.r >= 1 || c.ms >= 3;
			case "martial": return c.path().martial();
			case "laws": return (v != null && v.lawsOpen) || (c.laws != null && !c.laws.isEmpty());
			case "alchemy": return c.brewed > 0 || !c.furnace.isEmpty() || c.alchXp > 0 || c.waitingPill || c.qiPillLeft > 0 || c.enlPillLeft > 0 || c.playSec > 420 || (v != null && v.nearFurnace);
			case "sect": return c.sect != null || !c.known.isEmpty() || !c.places.isEmpty() || c.journalGiven || !c.left.isEmpty() || (v != null ? v.tau >= 1 : c.r >= 1) || c.martialRealm() >= 1;
			case "gear": return (v != null && (v.gearFound || v.streakOpen)) || c.r >= 3 || c.martialRealm() >= 3 || Codex.state(c, "gear") > 0 || Codex.state(c, "storage") > 0;
			case "chronicle": return c.chronicle.size() > 1 || c.kills > 0 || c.regions > 1 || c.lives > 1;
			default: return true;
		}
	}

	/** Has the player met this section (the flag the screen reads)? */
	public static boolean shown(Cultivator c, String tab) { return always(tab) || Codex.flag(c, "tab." + tab); }

	/** Writes the flag of every section whose subject is now met; returns how many appeared. */
	public static int observe(Cultivator c, View v) {
		if (c == null || !c.created) return 0;
		int n = 0;
		for (String t : TABS) if (!always(t) && !Codex.flag(c, "tab." + t) && met(c, v, t) && Codex.setFlag(c, "tab." + t)) n++;
		return n;
	}

	/** A section the game opened itself (an item, a message) is met from then on. */
	public static void reveal(Cultivator c, String tab) { if (c != null && c.created && !always(tab)) Codex.setFlag(c, "tab." + tab); }

	/** New since the player last opened it. */
	public static boolean isNew(Cultivator c, String tab) { return !always(tab) && Codex.flagNew(c, "tab." + tab); }

	public static void seen(Cultivator c, String tab) { Codex.flagSeen(c, "tab." + tab); }

	public static int selfTest() {
		Data.init();
		int n = 0;
		Cultivator c = new Cultivator();
		c.created = true;
		c.path = "CULTIVATOR";
		Entry.begin(c);   // a new life is not measured yet (2.4.54)
		observe(c, null);
		for (String t : new String[]{"body", "methods", "martial", "laws", "alchemy", "sect", "gear", "chronicle"}) {
			n++;
			if (shown(c, t)) throw new IllegalStateException("a new cultivator has not met the " + t + " section");
		}
		n++; if (!shown(c, "cultivate") || !shown(c, "codex")) throw new IllegalStateException("cultivate and codex are always shown");
		c.freePts = 2; c.playSec = 500;
		observe(c, null);
		n++; if (!shown(c, "body") || !shown(c, "alchemy")) throw new IllegalStateException("free points open Body, the pill hint opens Alchemy");
		c.freePts = 0; c.playSec = 0;
		observe(c, null);
		n++; if (!shown(c, "body") || !shown(c, "alchemy")) throw new IllegalStateException("a section stays once met");
		n++; if (!isNew(c, "body")) throw new IllegalStateException("a newly met section is new");
		seen(c, "body");
		n++; if (isNew(c, "body") || !shown(c, "body")) throw new IllegalStateException("opening a section clears its mark and keeps it");
		Cultivator m = new Cultivator();
		m.created = true; m.path = "MARTIAL";
		observe(m, null);
		n++; if (!shown(m, "martial")) throw new IllegalStateException("the martial path meets Martial at once");
		Cultivator q = new Cultivator();
		q.created = true; q.path = "CULTIVATOR";
		observe(q, null);
		n++; if (shown(q, "martial")) throw new IllegalStateException("the cultivator path does not");
		// 2.5.1.5: being measured shows the root and the body, so the Body section comes with it, even with no points and a body asleep
		Cultivator b = new Cultivator();
		b.created = true; b.path = "CULTIVATOR";
		Entry.begin(b);
		observe(b, null);
		n++; if (shown(b, "body")) throw new IllegalStateException("a character who has not been measured has not met the Body section");
		Entry.measure(b);
		observe(b, null);
		n++; if (!shown(b, "body")) throw new IllegalStateException("being measured shows the Body section");
		Cultivator o = new Cultivator();
		o.created = true; o.path = "CULTIVATOR"; o.entry = 0;   // a life begun before the entry flow knew its root already
		observe(o, null);
		n++; if (!shown(o, "body")) throw new IllegalStateException("a life begun before the entry flow has met the Body section");
		return n;
	}
}
