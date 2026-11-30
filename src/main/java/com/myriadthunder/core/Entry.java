package com.myriadthunder.core;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * 2.4.54 The way into a sect (Daniel, 2026-11-20, the layout sheet's entry flow). Pure rules, so the coretest can check them.
 * <ul>
 * <li>Root and physique are fixed at the start of a life: no reroll. A new life does not know them until it is measured, at
 * a sect's liaison hut (a measuring stone), by a shuttered village's watcher (a bowl of water), by a sect office's recruiter
 * in a town or an envoy in the capital, or at last by the sect's own examiner.</li>
 * <li>The reading is graded for each sect: poor, fair, good or exceptional. Poor: menial work first, then the assessment.
 * Fair or good: the assessment as before. Exceptional: no assessment; the sect takes you as an inner disciple under an elder.</li>
 * </ul>
 * A life begun before 2.4.54 (entry 0) knows its root already and keeps the old way in. Every number here is a proposal (†).
 */
public final class Entry {
	private Entry() {}

	/** Cultivator.entry: 0 a life begun before 2.4.54 (the old way in), 1 not yet measured, 2 measured. */
	public static final int OLD = 0, UNREAD = 1, READ = 2;
	public static final int POOR = 0, FAIR = 1, GOOD = 2, EXCEPTIONAL = 3;
	public static final String[] GRADES = {"poor", "fair", "good", "exceptional"};

	/** † Menial work: three tasks of three minutes each in the sect's outer court. */
	public static final int CHORES = 3, CHORE_SECONDS = 180;
	public static final String[] CHORE_NAMES = {"carrying water", "sweeping the courts", "sorting herbs"};
	/** † The walk to be measured and to the testing ground, for the balance bot: two minutes off cultivating. */
	public static final int MEASURE_SECONDS = 120;
	/** † After a failed assessment: ten minutes of play before you may try again. */
	public static final long RETAKE_TICKS = 20L * 600;

	/** A new life: its root and body are fixed and unknown until measured, with no rerolls. */
	public static void begin(Cultivator c) { c.entry = UNREAD; c.rerolls = 0; }

	/** Does this life still not know its root? */
	public static boolean unread(Cultivator c) { return c != null && c.entry == UNREAD; }

	/** Measure: from now on the root and body are known. Returns true if this was the first reading. */
	public static boolean measure(Cultivator c) {
		if (c.entry != UNREAD) return false;
		c.entry = READ;
		return true;
	}

	/** The root's own grade: a one-element root 3, two 2, three 1, four or five 0. */
	static int rootScore(int n) { return n <= 1 ? 3 : n == 2 ? 2 : n == 3 ? 1 : 0; }

	/**
	 * The reading for a sect †: the root's grade, one up for a rare body and the top for a legendary one, one up if the root
	 * holds the sect's element and one down if its element clashes with the sect's (one overcomes the other); a body sect
	 * counts a rare or legendary body once more. Between POOR and EXCEPTIONAL.
	 */
	public static int reading(Cultivator c, Data.Sect s) {
		int g = rootScore(c.root.size());
		Physiques.Phys ph = Physiques.get(c.phys);
		Physiques.Rarity r = ph == null ? Physiques.Rarity.COMMON : ph.rarity();
		if (r == Physiques.Rarity.RARE) g++;
		if (s != null && s.body() && (r == Physiques.Rarity.RARE || r == Physiques.Rarity.LEGENDARY)) g++;
		if (s != null && s.el() != null) {
			List<Data.Element> els = c.rootEls();
			if (els.contains(s.el())) g++;
			else {
				boolean clash = false;
				for (Data.Element e : els) {
					double m = Data.phaseMult(e.phase, s.el().phase);
					if (m >= 1.29 || m <= 0.81) clash = true;
				}
				if (clash) g--;
			}
		}
		if (r == Physiques.Rarity.LEGENDARY) g = Math.max(g, EXCEPTIONAL);
		return Math.max(POOR, Math.min(EXCEPTIONAL, g));
	}

	/** The way in for a reading: the old way for a life begun before 2.4.54 (as a fair reading). */
	public static int route(Cultivator c, Data.Sect s) { return c.entry == OLD ? FAIR : reading(c, s); }

	/** Has the menial work for this sect been done? */
	public static boolean choresDone(Cultivator c, String sect) { return sect.equals(c.chores) && c.choreSecs >= CHORES * CHORE_SECONDS; }

	/** A second of menial work in the sect's outer court. Returns the number of the task just finished (1 to 3), or 0. */
	public static int work(Cultivator c, String sect) {
		if (!sect.equals(c.chores) || c.choreSecs >= CHORES * CHORE_SECONDS) return 0;
		c.choreSecs++;
		return c.choreSecs % CHORE_SECONDS == 0 ? c.choreSecs / CHORE_SECONDS : 0;
	}

	/** Begin the menial work for a sect (a new sect starts it over). */
	public static void startChores(Cultivator c, String sect) {
		if (!sect.equals(c.chores)) { c.chores = sect; c.choreSecs = 0; }
	}

	/** The task in hand, for the action bar. */
	public static String chore(Cultivator c) { return CHORE_NAMES[Math.min(CHORES - 1, c.choreSecs / CHORE_SECONDS)]; }

	/** May the assessment be taken now (game time in ticks)? */
	public static boolean mayRetake(Cultivator c, long now) { return now >= c.retakeAt; }

	public static void failed(Cultivator c, long now) { c.retakeAt = now + RETAKE_TICKS; }

	public static void selfTest(BiConsumer<Boolean, String> check) {
		Data.Sect thunder = Data.sect("thunder"), sword = Data.sect("sword");
		Cultivator c = new Cultivator();
		begin(c);
		check.accept(c.entry == UNREAD && c.rerolls == 0 && unread(c), "a new life does not know its root and has no rerolls");
		check.accept(measure(c) && !unread(c) && !measure(c), "measuring reads the root once");
		c.phys = "ordinary";
		c.root = new java.util.ArrayList<>(List.of("METAL", "WOOD", "WATER", "FIRE", "EARTH"));
		check.accept(reading(c, null) == POOR, "a five-element root reads poor");
		c.root = new java.util.ArrayList<>(List.of(thunder.el().name()));
		check.accept(reading(c, thunder) == EXCEPTIONAL, "a one-element root of the sect's own element reads exceptional");
		c.root = new java.util.ArrayList<>(List.of("WOOD", "WATER"));
		int g = reading(c, null);
		check.accept(g == GOOD, "a two-element root reads good");
		Cultivator o = new Cultivator();
		o.root = new java.util.ArrayList<>(List.of("WOOD", "WATER", "FIRE", "EARTH"));
		check.accept(route(o, sword) == FAIR, "a life begun before 2.4.54 keeps the old way in");
		o.phys = Physiques.ALL.values().stream().filter(p -> p.rarity() == Physiques.Rarity.LEGENDARY).findFirst().map(Physiques.Phys::id).orElse(null);
		o.entry = READ;
		check.accept(o.phys == null || reading(o, sword) == EXCEPTIONAL, "a legendary body reads exceptional whatever the root");
		startChores(c, "sword");
		int done = 0;
		for (int i = 0; i < CHORES * CHORE_SECONDS + 10; i++) if (work(c, "sword") > 0) done++;
		check.accept(done == CHORES && choresDone(c, "sword") && !choresDone(c, "thunder"), "three tasks of menial work, then the assessment");
		startChores(c, "thunder");
		check.accept(c.choreSecs == 0 && work(c, "sword") == 0, "menial work for another sect starts over");
		failed(c, 1000);
		check.accept(!mayRetake(c, 1000 + RETAKE_TICKS - 1) && mayRetake(c, 1000 + RETAKE_TICKS), "a failed assessment waits ten minutes");
	}
}
