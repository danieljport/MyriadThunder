package com.myriadthunder.core;

import java.util.function.BiConsumer;

/**
 * 2.4.56 Sect daily life: the duty roster. Pure rules, so the coretest can check them. A disciple below the core keeps a
 * duty on two days in three, by turns: the morning chores (in the fields, the pens or the dining hall) or the night
 * watch (by a gate). Doing it for a minute of its slot earns a little contribution; missing it costs nothing †. The
 * dawn lesson, the meals and the rest of the day were already kept (2.4.12, Schedule and SectLessons).
 */
public final class Duties {
	private Duties() {}

	public enum Duty { NONE, CHORES, WATCH }

	/** † The morning chores: the morning work slot (ticks of the day). The night watch: the first two hours of the night. */
	public static final int CHORES_FROM = 3600, CHORES_TO = 5400, WATCH_FROM = 18000, WATCH_TO = 20400;
	/** † A minute's work in the slot does the duty; it pays this much contribution, once a day. */
	public static final int NEED_SECONDS = 60, MERIT = 3;
	/** † One disciple in this many of the roster stands the night watch on a given night. */
	public static final int NPC_WATCH_EVERY = 6;

	/** Today's duty of a disciple: core disciples and above keep none; the rest by turns, from who they are. */
	public static Duty of(long day, int who, int rank) {
		if (rank >= Data.RANK_CORE || rank < Data.RANK_OUTER) return Duty.NONE;
		return switch ((int) Math.floorMod(day + who, 3L)) { case 0 -> Duty.CHORES; case 1 -> Duty.WATCH; default -> Duty.NONE; };
	}

	/** Is this the duty's slot (t: ticks into the day)? */
	public static boolean inSlot(Duty d, long t) {
		long u = Math.floorMod(t, 24000L);
		return d == Duty.CHORES ? u >= CHORES_FROM && u < CHORES_TO : d == Duty.WATCH && u >= WATCH_FROM && u < WATCH_TO;
	}

	/** A second of the duty done in its place. Returns true when this second completes it (the reward is due). */
	public static boolean work(Cultivator c, long day) {
		if (c.dutyDay != day) { c.dutyDay = day; c.dutySecs = 0; c.dutyDone = false; }
		if (c.dutyDone) return false;
		if (++c.dutySecs < NEED_SECONDS) return false;
		c.dutyDone = true;
		c.merit += MERIT;
		c.meritEarned += MERIT;
		return true;
	}

	/** Has today's duty been done? */
	public static boolean done(Cultivator c, long day) { return c.dutyDay == day && c.dutyDone; }

	/** Does this roster member stand the night watch tonight (instead of sleeping)? */
	public static boolean npcWatch(long day, int id, int rank) {
		return rank >= Data.RANK_OUTER && rank < Data.RANK_CORE && Math.floorMod(day * 7 + id, (long) NPC_WATCH_EVERY) == 0;
	}

	public static void selfTest(BiConsumer<Boolean, String> check) {
		int[] seen = new int[3];
		for (long d = 0; d < 30; d++) seen[of(d, 11, Data.RANK_OUTER).ordinal()]++;
		check.accept(seen[0] == 10 && seen[1] == 10 && seen[2] == 10, "an outer disciple rests one day in three and keeps chores and watch by turns");
		check.accept(of(4, 11, Data.RANK_CORE) == Duty.NONE && of(4, 11, Data.RANK_ELDER) == Duty.NONE, "core disciples and above keep no duty");
		check.accept(inSlot(Duty.CHORES, 4000) && !inSlot(Duty.CHORES, 6000) && inSlot(Duty.WATCH, 24000L * 3 + 19000) && !inSlot(Duty.WATCH, 21000), "the slots: morning chores, the first hours of the night");
		Cultivator c = new Cultivator();
		double m0 = c.merit;
		boolean paid = false;
		for (int i = 0; i < NEED_SECONDS + 30; i++) paid |= work(c, 7);
		check.accept(paid && done(c, 7) && c.merit == m0 + MERIT && !done(c, 8), "a minute of duty pays once a day");
		work(c, 8);
		check.accept(c.dutySecs == 1 && !c.dutyDone, "a new day starts the duty over");
		int watch = 0;
		for (int id = 0; id < 60; id++) if (npcWatch(3, id, Data.RANK_OUTER)) watch++;
		check.accept(watch == 60 / NPC_WATCH_EVERY && !npcWatch(3, 0, Data.RANK_ELDER), "one disciple in six stands the night watch; elders sleep");
	}
}
