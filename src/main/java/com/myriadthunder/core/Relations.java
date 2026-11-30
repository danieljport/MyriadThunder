package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Relations between sects (2.4.14, feature 4), the rules without Minecraft. Every pair of sects has a standing from
 * -100 to 100. Only pairs that differ from where they started are kept; the rest read their start. Standing drifts
 * back toward the start each day, and wars, truces, tournaments and spies move it. Two enemies may go to war: the war
 * lasts some days and ends in a truce, the side that lost more raiders paying tribute.
 */
public final class Relations {
	private Relations() {}

	static final String P = Lang.NS;

	public enum Band {
		ALLIED, FRIENDLY, NEUTRAL, RIVAL, ENEMY;
		public String key() { return P + "rel.band." + name().toLowerCase(); }
	}

	/** Band edges (†): allied from 60, friendly from 20, neutral above -20, rival above -60, enemy below. */
	public static final double ALLY = 60, FRIEND = 20, RIVAL = -20, ENEMY = -60;
	/** Proposals (†): the drift back each day, the standing after a truce, a tournament win, a spy caught. */
	public static final double DRIFT = 1, TRUCE = -40, TOURNEY_WIN = 2, SPY = -10;
	/** A war (†): the chance each day that two enemies at peace go to war, and its length in days. */
	public static final double WAR_CHANCE = 0.25;
	public static final int WAR_MIN = 3, WAR_MAX = 5;

	/** A declared war: the two sects, the days it runs (from, to), and how many raiders each side has lost. */
	public static final class War {
		public String a, b;
		public long from, to;
		public int lostA, lostB;
		/** 2.4.16: a siege: the sect whose own gate this war comes to (null: a border war, on the camps only). */
		public String siege;
		public War() {}
		public War(String a, String b, long from, long to) { this.a = a; this.b = b; this.from = from; this.to = to; }
		public boolean has(String s) { return a.equals(s) || b.equals(s); }
		public String foe(String s) { return a.equals(s) ? b : b.equals(s) ? a : null; }
		/** The side that lost the war: the one that lost more raiders, or null for a draw. */
		public String loser() { return lostA > lostB ? a : lostB > lostA ? b : null; }
	}

	public static String key(String a, String b) { return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a; }

	static boolean orthodox(Sects.Kind k) { return k != Sects.Kind.UNORTHODOX; }

	/** Where a pair starts (†): sworn rivals -50; hidden sects keep to themselves at 0; orthodox and unorthodox -30; two of a kind +25. */
	public static double start(String a, String b) {
		if (a.equals(b)) return 100;
		Data.Sect A = Data.sect(a), B = Data.sect(b);
		if (A == null || B == null) return 0;
		if (b.equals(A.rival()) || a.equals(B.rival())) return -50;
		Sects.Kind ka = Sects.kind(a), kb = Sects.kind(b);
		if (ka == Sects.Kind.HIDDEN || kb == Sects.Kind.HIDDEN) return 0;
		if (orthodox(ka) != orthodox(kb)) return -30;
		if (ka == kb) return 25;
		return 0;
	}

	public static Band band(double v) { return v >= ALLY ? Band.ALLIED : v >= FRIEND ? Band.FRIENDLY : v > RIVAL ? Band.NEUTRAL : v > ENEMY ? Band.RIVAL : Band.ENEMY; }

	public static double get(Map<String, Double> m, String a, String b) {
		if (a == null || b == null) return 0;
		if (a.equals(b)) return 100;
		Double v = m.get(key(a, b));
		return v != null ? v : start(a, b);
	}

	public static Band bandOf(Map<String, Double> m, String a, String b) { return band(get(m, a, b)); }

	public static void set(Map<String, Double> m, String a, String b, double v) {
		if (a.equals(b)) return;
		v = Math.max(-100, Math.min(100, v));
		if (Math.abs(v - start(a, b)) < 1e-9) m.remove(key(a, b)); else m.put(key(a, b), v);
	}

	public static void add(Map<String, Double> m, String a, String b, double d) { if (a != null && b != null) set(m, a, b, get(m, a, b) + d); }

	/** A day passes: every pair moves back toward its start by DRIFT. */
	public static void drift(Map<String, Double> m) {
		for (String k : new ArrayList<>(m.keySet())) {
			int i = k.indexOf('|');
			String a = k.substring(0, i), b = k.substring(i + 1);
			double v = m.get(k), s = start(a, b);
			set(m, a, b, v > s ? Math.max(s, v - DRIFT) : Math.min(s, v + DRIFT));
		}
	}

	/** The war a sect is in, or null. */
	public static War warOf(List<War> wars, String s) {
		if (s == null || wars == null) return null;
		for (War w : wars) if (w.has(s)) return w;
		return null;
	}

	/**
	 * A new day: each pair of enemies at peace, neither already at war, may go to war (rolled from the world's seed and
	 * the day, so the same world does the same thing). Returns the wars declared.
	 */
	public static List<War> declare(Map<String, Double> m, List<War> wars, List<String> sects, long seed, long day) {
		List<War> out = new ArrayList<>();
		Random r = new Random(seed * 31 + day * 0x9E3779B97F4A7C15L);
		for (int i = 0; i < sects.size(); i++) for (int j = i + 1; j < sects.size(); j++) {
			String a = sects.get(i), b = sects.get(j);
			double roll = r.nextDouble();
			int len = WAR_MIN + r.nextInt(WAR_MAX - WAR_MIN + 1);
			if (band(get(m, a, b)) != Band.ENEMY || warOf(wars, a) != null || warOf(wars, b) != null || roll >= WAR_CHANCE) continue;
			War w = new War(a.compareTo(b) <= 0 ? a : b, a.compareTo(b) <= 0 ? b : a, day, day + len);
			wars.add(w);
			out.add(w);
		}
		return out;
	}

	/* ---- border wars and sieges (2.4.16, Daniel 2026-11-17) ---- */

	/** A sect that has won this many border wars against another has the upper hand: its next war is a siege. A count fades by one each 30 days without a war. */
	public static final int SIEGE_WINS = 2, FADE_DAYS = 30;

	public static String winKey(String winner, String loser) { return winner + ">" + loser; }

	public static int wins(Map<String, Integer> m, String a, String b) { return m == null ? 0 : m.getOrDefault(winKey(a, b), 0); }

	static void addWins(Map<String, Integer> m, String a, String b, int d) {
		int v = Math.max(0, wins(m, a, b) + d);
		if (v == 0) m.remove(winKey(a, b)); else m.put(winKey(a, b), v);
	}

	/** The sect a war between the two would besiege, or null for a border war. */
	public static String siegeOf(Map<String, Integer> m, String a, String b) {
		if (wins(m, a, b) >= SIEGE_WINS) return b;
		if (wins(m, b, a) >= SIEGE_WINS) return a;
		return null;
	}

	/**
	 * A war ends: a border war won counts for the winner (and takes one from the loser's count against them); a
	 * draw takes one from both. A siege the besieger won ends the run (its count goes back to 0); one it lost or
	 * drew takes one from its count.
	 */
	public static void tally(Map<String, Integer> m, War w) {
		String lost = w.loser();
		if (w.siege != null) {
			String by = w.foe(w.siege);
			if (w.siege.equals(lost)) m.remove(winKey(by, w.siege)); else addWins(m, by, w.siege, -1);
			return;
		}
		if (lost == null) { addWins(m, w.a, w.b, -1); addWins(m, w.b, w.a, -1); return; }
		String won = w.foe(lost);
		addWins(m, won, lost, 1);
		addWins(m, lost, won, -1);
	}

	/** A new day: each count fades by one when the pair has not fought for FADE_DAYS (last: the day of their last truce, by pair key). */
	public static void fade(Map<String, Integer> m, Map<String, Long> last, long day) {
		for (String k : new ArrayList<>(m.keySet())) {
			int i = k.indexOf('>');
			String a = k.substring(0, i), b = k.substring(i + 1), pair = key(a, b);
			Long l = last.get(pair);
			if (l == null) { last.put(pair, day); continue; }
			if (day - l >= FADE_DAYS) { addWins(m, a, b, -1); last.put(pair, day); }
		}
	}

	/** The wars that have run their days: each is removed, and its pair set to the truce standing. Returns them. */
	public static List<War> truces(Map<String, Double> m, List<War> wars, long day) {
		List<War> out = new ArrayList<>();
		for (java.util.Iterator<War> it = wars.iterator(); it.hasNext();) {
			War w = it.next();
			if (w.to > day) continue;
			it.remove();
			set(m, w.a, w.b, Math.max(get(m, w.a, w.b), TRUCE));
			out.add(w);
		}
		return out;
	}

	/** A raider of this sect, sent against that one, has fallen: counted against its side, only in a war between the two (Fable, handoff 33). */
	public static void fell(List<War> wars, String sect, String against) {
		War w = warOf(wars, sect);
		if (w == null || against == null || !against.equals(w.foe(sect))) return;
		if (w.a.equals(sect)) w.lostA++; else w.lostB++;
	}

	public static void init() {
		Lang.def(P + "rel.band.allied", "allied");
		Lang.def(P + "rel.band.friendly", "friendly");
		Lang.def(P + "rel.band.neutral", "neutral");
		Lang.def(P + "rel.band.rival", "rival");
		Lang.def(P + "rel.band.enemy", "enemy");
		Lang.def(P + "rel.head", "Standing with the other sects:");
		RelationsText.init();
		TourneyText.init();
		MissionText.init();
		RuntimeText.init();
	}
}
