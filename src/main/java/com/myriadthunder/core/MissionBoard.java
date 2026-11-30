package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The sect's mission board (2.4.17): what is posted each day, for which rank, for how long, and what it pays; and the
 * personal tasks and task chains of masters and elders. Plain Java, so the coretest can check it; the world side is
 * world/Missions.
 */
public final class MissionBoard {
	private MissionBoard() {}

	/** Postings a day: 6 to 10 (approved in the sect features plan). */
	public static final int POSTS_MIN = 6, POSTS_MAX = 10;
	/** The rank bands of a posting: outer, inner, core disciples and above (†). */
	public static final int BANDS = 3;
	/** What a band pays and asks, against an outer disciple's posting (†). */
	public static final double[] BAND_PAY = {1, 1.5, 2.2}, BAND_NEED = {1, 1.25, 1.5};
	/** How often each band is posted, of 100 (†). */
	public static final int[] BAND_ODDS = {50, 30, 20};
	/** A posting not done in time costs half its pay in contribution (†). */
	public static final double FAIL_COST = 0.5;
	/** A personal task pays half as much again as the board, and brings favour (†). */
	public static final double PERSONAL_PAY = 1.5, FAVOUR_TASK = 3, FAVOUR_FAIL = 3, FAVOUR_CHAIN = 6;
	/** A chain is three tasks from the same master or elder (†); an elder offers chains once their favour reaches this. */
	public static final int CHAIN_STEPS = 3;
	public static final double CHAIN_FAVOUR = 10;
	/** The qi crystals a finished chain adds (†). */
	public static final int CHAIN_CRYSTALS = 3;
	/** No more than two postings of one kind a day. */
	static final int SAME_MAX = 2;
	/** How many wordings each kind has (missions.post.<kind>.<n>); Haiku's texts raise it. */
	public static final int VARIANTS = 4;

	/**
	 * A kind of task. need is an outer disciple's count, reward the contribution before the realm's scale (as Data.MissionKind),
	 * days the time to do it in (it is due at the end of the day taken plus days - 1).
	 */
	public record Kind(String id, int need, double reward, int days) {}

	public static final Kind HUNT = new Kind("hunt", 10, 8, 1), HERBS = new Kind("herbs", 12, 9, 1), CORES = new Kind("cores", 5, 10, 1), PILLS = new Kind("pills", 3, 8, 1);
	public static final Kind TEND = new Kind("tend", 12, 7, 1), FEED = new Kind("feed", 5, 8, 1);
	/** New in 2.4.17: escort a merchant to a town, carry a letter to a sect, hunt a named beast, guard the fields by night, gather in the beast garden. */
	public static final Kind ESCORT = new Kind("escort", 1, 24, 2), LETTER = new Kind("letter", 1, 18, 2), BEAST = new Kind("beast", 1, 26, 2), GUARD = new Kind("guard", 6, 14, 1), GARDEN = new Kind("garden", 5, 9, 1);
	public static final Kind[] KINDS = {HUNT, HERBS, CORES, PILLS, TEND, FEED, ESCORT, LETTER, BEAST, GUARD, GARDEN};

	/** 2.4.59: the tasks that need hostile beasts in the world (none come on peaceful). */
	public static boolean hunting(Kind k) { return k == HUNT || k == GUARD || k == BEAST; }

	public static Kind kind(String id) {
		for (Kind k : KINDS) if (k.id.equals(id)) return k;
		return null;
	}

	/** What a sect's grounds and neighbours allow: fields to tend and guard, a beast garden, a sect to write to, a town to trade with. */
	public record Means(boolean fields, boolean pens, boolean letter, boolean town, boolean beasts) {
		public Means(boolean fields, boolean pens, boolean letter, boolean town) { this(fields, pens, letter, town, true); }
		boolean has(Kind k) {
			if (!beasts && hunting(k)) return false;   // 2.4.59: on peaceful no beasts come to be hunted or driven off
			if (k == TEND || k == GUARD) return fields;
			if (k == GARDEN) return pens;
			if (k == LETTER) return letter;
			if (k == ESCORT) return town;
			return true;
		}
	}

	/** One posting on the board. no is its place on the board that day; text picks its wording. */
	public record Posting(int no, Kind kind, int band, int need, int text) {
		public int minRank() { return band; }
		public double pay(double tau) { return Math.round(kind.reward * Math.pow(1.9, Math.max(1, Math.floor(tau))) * BAND_PAY[band]); }
	}

	static long mix(long a, long b, long c) {
		long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L;
		h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
		return h;
	}

	/** The board of a sect on a clock day: the same for everyone, every time it is read. */
	public static List<Posting> board(long seed, String sect, long day, Means m) {
		SplittableRandom r = new SplittableRandom(mix(seed, sect.hashCode(), day));
		int n = POSTS_MIN + r.nextInt(POSTS_MAX - POSTS_MIN + 1);
		List<Kind> open = new ArrayList<>();
		for (Kind k : KINDS) if (m.has(k)) open.add(k);
		int[] used = new int[KINDS.length];
		List<Posting> out = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			Kind k = null;
			for (int t = 0; t < 12 && k == null; t++) {
				Kind c = open.get(r.nextInt(open.size()));
				int ix = index(c);
				if (used[ix] < SAME_MAX) { k = c; used[ix]++; }
			}
			if (k == null) break;
			int roll = r.nextInt(100), band = roll < BAND_ODDS[0] ? 0 : roll < BAND_ODDS[0] + BAND_ODDS[1] ? 1 : 2;
			out.add(new Posting(i, k, band, need(k, band), r.nextInt(64)));
		}
		return out;
	}

	static int index(Kind k) {
		for (int i = 0; i < KINDS.length; i++) if (KINDS[i] == k) return i;
		return -1;
	}

	public static int need(Kind k, int band) { return k.need <= 1 ? k.need : (int) Math.round(k.need * BAND_NEED[band]); }

	/** The wording of a posting or task: one of VARIANTS. */
	public static int variant(int text) { return Math.floorMod(text, Math.max(1, VARIANTS)); }

	/** The clock day by the end of which a task taken today must be done. */
	public static long due(Kind k, long today) { return today + k.days - 1; }

	/** What failing costs: half the pay, never below nothing. */
	public static double failCost(double pay, double merit) { return Math.min(Math.max(0, merit), Math.round(pay * FAIL_COST)); }

	/**
	 * A personal task from a master or elder: a kind their sect can give, at the disciple's own band, and paid as a
	 * personal task. For a chain the steps follow one another; the kinds of a chain are drawn so that no two steps repeat.
	 */
	public static List<Kind> chain(long seed, String giver, long day, Means m, int steps) {
		SplittableRandom r = new SplittableRandom(mix(seed, giver.hashCode(), day * 31 + 7));
		List<Kind> open = new ArrayList<>();
		for (Kind k : KINDS) if (m.has(k)) open.add(k);
		List<Kind> out = new ArrayList<>();
		for (int i = 0; i < steps && !open.isEmpty(); i++) out.add(open.remove(r.nextInt(open.size())));
		return out;
	}

	/** The band a disciple's rank takes on a personal task. */
	public static int band(int rank) { return Math.max(0, Math.min(BANDS - 1, rank)); }

	/** A personal task's pay. */
	public static double personalPay(Kind k, int band, double tau) { return Math.round(new Posting(0, k, band, 1, 0).pay(tau) * PERSONAL_PAY); }

	/** The crystals' grade a chain's end gives: the realm's, 0 to 4 (as a fallen member's). */
	public static int crystalGrade(double tau) { return Math.max(0, Math.min(4, (int) Math.floor(tau) - 1)); }
}
