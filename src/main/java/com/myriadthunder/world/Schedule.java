package com.myriadthunder.world;

import com.myriadthunder.core.Data;

/**
 * A sect's day (2.4.12, sect plan 2.7, O20): what a member of the roster is doing at a moment of the clock. Pure: the
 * same member, clock and day always give the same activity, so nothing about it is saved. Clock ticks follow the game
 * (0 sunrise, 6000 midday, 12000 sunset, 18000 midnight); each person keeps their own few minutes of slack (their id)
 * so that a sect does not move in step.
 */
public final class Schedule {
	private Schedule() {}

	public enum Act { LESSON, MEAL, WORK, MEDITATE, SPAR, READ, LECTURE, FESTIVAL, SLEEP, WATCH }

	/** A festival year of 30 days (†): the days each festival falls on, and a lecture every third day. */
	public static final int YEAR = 30, FOUNDING = 5, ANCESTOR = 15, TOURNAMENT = 25, LECTURE_EVERY = 3;

	public enum Festival { NONE, FOUNDING, ANCESTOR, TOURNAMENT }

	/** The day number of a clock reading (the game's own day count, which a time set moves too). */
	public static long day(long clockTime) { return Math.floorDiv(clockTime, 24000L); }

	public static Festival festival(long day) {
		int d = (int) Math.floorMod(day, YEAR);
		return d == FOUNDING ? Festival.FOUNDING : d == ANCESTOR ? Festival.ANCESTOR : d == TOURNAMENT ? Festival.TOURNAMENT : Festival.NONE;
	}

	/** 2.4.16: the sect tournament, every ten days (†), on days 5, 15 and 25 of the year, so the festivals hold one too. */
	public static final int SECT_TOURNEY_EVERY = 10, SECT_TOURNEY_ON = 5;
	public static boolean sectTourney(long day) { return Math.floorMod(day, SECT_TOURNEY_EVERY) == SECT_TOURNEY_ON; }

	/** Is there an evening lecture on this day? (Not on a festival day.) */
	public static boolean lectureDay(long day) { return Math.floorMod(day, LECTURE_EVERY) == 1 && festival(day) == Festival.NONE; }

	/** The evening lecture: from LECTURE_AT for LECTURE_LEN ticks (75 s). */
	public static final int LECTURE_AT = 14600, LECTURE_LEN = 1500;

	/** Roles that keep their post the whole working day: a stall, a counter, a gate. */
	public static boolean keeper(String role) {
		return switch (role) {
			case "merchant", "registrar", "examiner", "vault", "mission", "library", "cook", "beastkeeper", "gate", "guard", "palaceguard", "captain", "innkeeper", "healer", "liaison", "watcher", "host", "emperor", "ancestor" -> true;
			default -> role.startsWith("envoy_");   // 2.5.1.7: a Charter Court's envoy keeps the court's yard
		};
	}

	/** Gatekeepers and guards never leave their post, day or night. */
	public static boolean sentry(String role) { return role.equals("gate") || role.contains("guard") || role.equals("captain"); }

	/** Up to 400 ticks of personal slack. */
	static int slack(int id) { return Math.floorMod(id * 7919 + 13, 400); }

	/**
	 * What a sect member does now. rank is Data.RANK_*, role the roster role ("" for none), id the member's id (for
	 * slack and for splitting the afternoon), clockTime the overworld clock (not taken modulo).
	 */
	public static Act at(int rank, String role, int id, long clockTime) {
		long t = Math.floorMod(clockTime - slack(id), 24000L);
		long day = day(clockTime - slack(id));
		Festival f = festival(day);
		boolean lecture = lectureDay(day);
		if (sentry(role)) return Act.WORK;
		boolean elder = rank >= Data.RANK_ELDER, leader = rank >= Data.RANK_LEADER, core = rank == Data.RANK_CORE;
		if (t >= 18000 && t < 23000) return com.myriadthunder.core.Duties.npcWatch(day, id, rank) ? Act.WATCH : Act.SLEEP;   // 2.4.56: the night watch by turns
		if (keeper(role)) {
			if (t >= 13000 && t < 14500) return Act.MEAL;
			if (t >= 23000 || t < 13000) return Act.WORK;
			return f == Festival.FOUNDING ? Act.FESTIVAL : Act.MEDITATE;
		}
		if (t >= 23000 || t < 2400) return leader ? Act.WORK : Act.LESSON;
		if (t < 3600) return Act.MEAL;
		if (t < 5400) {
			if (f == Festival.ANCESTOR) return Act.FESTIVAL;
			return core ? Act.MEDITATE : Act.WORK;
		}
		if (t < 7800) return leader ? Act.WORK : Act.LESSON;
		if (t < 9000) return Act.MEAL;
		if (t < 11000) {
			if (f == Festival.TOURNAMENT) return elder ? Act.FESTIVAL : Act.SPAR;
			if (elder) return Act.WORK;
			if (core) return Act.MEDITATE;
			if ("farmer".equals(role)) return Act.WORK;
			return switch (Math.floorMod(id, 3)) { case 0 -> Act.SPAR; case 1 -> Act.READ; default -> Act.WORK; };
		}
		if (t < 13000) return leader ? Act.WORK : Act.LESSON;
		if (t < 14500) return Act.MEAL;
		// evening
		if (f == Festival.FOUNDING) return Act.FESTIVAL;
		if (lecture && !leader && t >= LECTURE_AT - 200 && t < LECTURE_AT + LECTURE_LEN) return Act.LECTURE;
		return elder ? Act.MEDITATE : Act.MEDITATE;
	}
}
