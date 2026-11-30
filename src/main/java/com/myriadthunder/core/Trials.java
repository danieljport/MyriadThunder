package com.myriadthunder.core;

/**
 * 2.4.35 (plan feature 2): promotion trials. Each rank is won by its own trial in the sect's arena, before onlookers:
 * outer to inner a run of three pagoda phantoms back to back, inner to core a duel with a core disciple (as before),
 * core to elder a trial by heavenly lightning, elder to grand elder the sect leader's own test. A failed trial waits
 * three days. Every number is †.
 */
public final class Trials {
	private Trials() {}

	public enum Kind { PAGODA, DUEL, STORM, LEADER }

	/** The trial that stands before a rank, or null for ranks that are not asked for. */
	public static Kind kind(int rank) {
		return switch (rank) {
			case Data.RANK_INNER -> Kind.PAGODA;
			case Data.RANK_CORE -> Kind.DUEL;
			case Data.RANK_ELDER -> Kind.STORM;
			case Data.RANK_GRAND -> Kind.LEADER;
			default -> null;
		};
	}

	/** Days a failed trial waits before it may be taken again. */
	public static final int RETRY_DAYS = 3;
	/** The pagoda run: three phantoms, each this many realms from yours, each with this many seconds. */
	public static final double[] PAGODA_GAPS = {-0.8, -0.5, -0.2};
	public static final int PAGODA_SECONDS = 90, PAGODA_BREATH = 60;   // ticks between floors
	/** The trial by lightning: seconds to stand, ticks between strikes and of warning, the strike's reach, its bite and the fall that ends it. */
	public static final int STORM_SECONDS = 60, STORM_EVERY = 50, STORM_WARN = 30, STORM_TWIN = 30;
	public static final double STORM_RADIUS = 2.5, STORM_HIT = 0.2, STORM_FAIL = 0.25, STORM_LEAVE = 20;
	/** The leader holds back to this many realms above you, for this long. */
	public static final double LEADER_GAP = 0.5;
	public static final int LEADER_SECONDS = 180;
	/** Onlookers drawn to the arena, and the ring they stand on. */
	public static final int ONLOOKERS = 10, RING = 11, DRAW = 96;

	/** null if a trial may be taken today, else why not (the day of the last failure is kept; -1 none). */
	public static String waitText(long failedDay, long today) {
		if (failedDay < 0) return null;
		long left = failedDay + RETRY_DAYS - today;
		return left <= 0 ? null : Lang.plain(Lang.k(P + "wait", left));
	}

	/** Whether a strike at (mx, mz) catches someone standing at (x, z). */
	public static boolean struck(double x, double z, double mx, double mz) {
		double dx = x - mx, dz = z - mz;
		return dx * dx + dz * dz <= STORM_RADIUS * STORM_RADIUS;
	}

	/** Health left after a strike, as a share of the most; the trial fails at or under STORM_FAIL. */
	public static double afterStrike(double share) { return share - STORM_HIT; }

	/** Strikes a careless cultivator takes before failing, from full health. */
	public static int strikesToFail() {
		int n = 0;
		for (double h = 1; h > STORM_FAIL + 1e-9; h = afterStrike(h)) n++;
		return n;
	}

	static final String P = Lang.NS + "trial.";

	/** The words of the trials (2.4.35). */
	static void text() {
		Lang.def(P + "wait", "The elders will not hear you again so soon. Come back in %s day(s).");
		Lang.def(P + "pagoda.ask", "To stand as %s you must clear three phantoms of the trial pagoda in a row, here in the arena.");
		Lang.def(P + "pagoda.floor", "Phantom %s of 3");
		Lang.def(P + "pagoda.next", "The phantom breaks apart. Another steps out of the mist: %s of 3.");
		Lang.def(P + "duel.ask", "To stand as %s you must hold the arena against %s.");
		Lang.def(P + "storm.ask", "To stand as %s you must stand %s seconds under heavenly lightning. Watch the sparks on the ground and step out before each bolt falls.");
		Lang.def(P + "storm.name", "Trial by lightning");
		Lang.def(P + "storm.left", "You left the trial ground.");
		Lang.def(P + "storm.fell", "The lightning brings you to your knees.");
		Lang.def(P + "leader.ask", "The sect leader rises. \"An elder asks to stand beside me. Show me.\" They will hold back, but not by much.");
		Lang.def(P + "passed", "The sect watched you win it.");
		Lang.def(P + "failed", "You are not ready for the rank. The elders will hear you again in %s days.");
		Lang.def(P + "onlookers", "Disciples gather around the arena to watch.");
		Lang.def(P + "elder.say", "You may stand for %s. The rank is won by its trial: %s.");
		Lang.def(P + "kind.pagoda", "three pagoda phantoms in a row");
		Lang.def(P + "kind.duel", "a duel in the arena");
		Lang.def(P + "kind.storm", "a trial by heavenly lightning");
		Lang.def(P + "kind.leader", "the sect leader's own test");
	}

	public static String kindText(Kind k) { return Lang.plain(Lang.k(P + "kind." + k.name().toLowerCase())); }

	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(kind(Data.RANK_INNER) == Kind.PAGODA && kind(Data.RANK_CORE) == Kind.DUEL && kind(Data.RANK_ELDER) == Kind.STORM && kind(Data.RANK_GRAND) == Kind.LEADER && kind(Data.RANK_LEADER) == null, "a trial for each rank");
		check.accept(waitText(-1L, 5L) == null && waitText(5L, 7L) != null && waitText(5L, 8L) == null, "a failed trial waits three days");
		check.accept(struck(0, 0, 2, 1) && !struck(0, 0, 2, 2), "a strike's reach");
		check.accept(strikesToFail() == 4, "four careless strikes end the lightning trial");
		check.accept(PAGODA_GAPS.length == 3 && PAGODA_GAPS[2] < 0, "the pagoda run's phantoms stay below you");
	}
}
