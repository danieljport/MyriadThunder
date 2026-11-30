package com.myriadthunder.core;

/**
 * 2.4.36 (plan feature 5): a sect's rules and their punishment. An offence counts when someone of the sect sees it
 * (striking a fellow disciple is always seen: by the one struck). Each counted offence climbs the ladder: a fine in
 * contribution, the punishment cliff, demotion, expulsion. Ten quiet days forgive one offence, and an elder hears an
 * atonement for a price. Elders and above answer only for killing. Every number is †.
 */
public final class Discipline {
	private Discipline() {}

	public enum Offence { STRIKE, THEFT, TRESPASS, KILL, FORBIDDEN }   // FORBIDDEN (2.4.39): a forbidden art of the sect used where its people see
	public enum Penalty { FINE, CLIFF, DEMOTE, EXPEL }

	/** Quiet game days that forgive one offence. */
	public static final int FORGIVE_DAYS = 10;
	/** The fine at rank r: FINE_BASE * 1.9^r contribution (60 outer, 114 inner, 217 core). */
	public static final double FINE_BASE = 60;
	/** Seconds on the punishment cliff. */
	public static final int CLIFF_S = 300;
	/** Days an expelled disciple is an enemy of the sect. */
	public static final int BAN_DAYS = 30;
	/** An atonement costs this many fines, and clears one offence. */
	public static final double ATONE_FINES = 3;
	/** How far a witness sees an offence (blocks, with a clear line). */
	public static final int WITNESS = 16;

	/** How heavily an offence counts: killing a fellow disciple ends a membership in an orthodox sect at once. */
	public static int weight(Offence o, boolean orthodox) { return o == Offence.KILL ? (orthodox ? 4 : 2) : o == Offence.FORBIDDEN ? 2 : 1; }

	/** The penalty for the offence that brings the record to this count. */
	public static Penalty penalty(int count) {
		return count <= 1 ? Penalty.FINE : count == 2 ? Penalty.CLIFF : count == 3 ? Penalty.DEMOTE : Penalty.EXPEL;
	}

	/** The record after the quiet days since the last offence (lastDay -1: none). */
	public static int standing(int count, long lastDay, long today) {
		if (count <= 0 || lastDay < 0) return Math.max(0, count);
		return (int) Math.max(0, count - Math.max(0, today - lastDay) / FORGIVE_DAYS);
	}

	public static double fine(int rank) { return Math.round(FINE_BASE * Math.pow(1.9, Math.max(0, rank))); }

	public static double atonement(int rank) { return fine(rank) * ATONE_FINES; }

	/** Whether an elder or above answers for this (they answer only for a killing). */
	public static boolean answers(int rank, Offence o) { return rank < Data.RANK_ELDER || o == Offence.KILL || o == Offence.FORBIDDEN; }

	static final String P = Lang.NS + "law.";

	public static String name(Offence o) { return Lang.plain(Lang.k(P + "off." + o.name().toLowerCase())); }

	/** The words of the sect's rules (2.4.36). */
	static void text() {
		Lang.def(P + "off.strike", "raising your hand against a fellow disciple outside the arena");
		Lang.def(P + "off.theft", "taking from what is not yours");
		Lang.def(P + "off.trespass", "walking where your rank may not");
		Lang.def(P + "off.kill", "killing a fellow disciple");
		Lang.def(P + "off.forbidden", "using the sect's forbidden art where its people see");
		Lang.def(P + "seen", "%s saw it.");
		Lang.def(P + "fine", "The discipline elder hears of %s. You are fined %s contribution.");
		Lang.def(P + "cliff", "The discipline elder hears of %s, and not for the first time. You are chained to the punishment cliff for %s seconds.");
		Lang.def(P + "demote", "The discipline elder hears of %s, again. You are stripped of your rank: you are %s now.");
		Lang.def(P + "expel", "The discipline elder hears of %s. The %s casts you out. For %s days you are its enemy.");
		Lang.def(P + "banned", "You were cast out of this sect. Its gates are closed to you for %s more day(s).");
		Lang.def(P + "rules.ask", "Ask about the sect's rules");
		Lang.def(P + "rules.title", "The rules of the sect");
		Lang.def(P + "rules.1", "Do not raise your hand against a fellow disciple outside the arena.");
		Lang.def(P + "rules.2", "Take nothing from the sect's stores or another's room that is not given you.");
		Lang.def(P + "rules.3", "Walk only where your rank may walk.");
		Lang.def(P + "rules.4", "Whoever kills a fellow disciple is cast out.");
		Lang.def(P + "rules.4u", "Killing a fellow disciple weighs as two offences. The sect is not soft; it simply counts.");
		Lang.def(P + "rules.ladder", "An offence that is seen is punished: a fine, then the punishment cliff, then the loss of your rank, then expulsion. Ten quiet days forgive one offence.");
		Lang.def(P + "record.none", "Your record is clean.");
		Lang.def(P + "record", "Your record: %s offence(s). The next one brings %s.");
		Lang.def(P + "atone", "Atone for an offence (%s contribution)");
		Lang.def(P + "atone.done", "You make amends. The discipline elder strikes one offence from your record.");
		Lang.def(P + "atone.poor", "You have not the contribution to atone.");
		Lang.def(P + "next.fine", "a fine");
		Lang.def(P + "next.cliff", "the punishment cliff");
		Lang.def(P + "next.demote", "the loss of your rank");
		Lang.def(P + "next.expel", "expulsion");
	}

	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(penalty(1) == Penalty.FINE && penalty(2) == Penalty.CLIFF && penalty(3) == Penalty.DEMOTE && penalty(4) == Penalty.EXPEL && penalty(7) == Penalty.EXPEL, "the penalty ladder");
		check.accept(penalty(weight(Offence.KILL, true)) == Penalty.EXPEL && penalty(weight(Offence.KILL, false)) == Penalty.CLIFF, "a killing in an orthodox sect casts you out at once");
		check.accept(standing(3, 10, 19) == 3 && standing(3, 10, 20) == 2 && standing(3, 10, 39) == 1 && standing(3, 10, 100) == 0 && standing(2, -1, 5) == 2, "quiet days forgive offences");
		check.accept(fine(0) == 60 && fine(1) == 114 && atonement(0) == 180, "fines by rank");
		check.accept(!answers(Data.RANK_ELDER, Offence.THEFT) && answers(Data.RANK_ELDER, Offence.KILL) && answers(Data.RANK_CORE, Offence.TRESPASS), "elders answer only for a killing");
	}
}
