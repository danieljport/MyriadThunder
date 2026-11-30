package com.myriadthunder.core;

/**
 * A sect's resources (2.4.15, feature 6), the rules without Minecraft. The spirit vein, the herb fields and the beast
 * garden produce every game day into a ledger kept on the sect's site; the vault's goods shelf sells from it, so its
 * stock grows and shrinks with what the sect makes. Units are shelf lines: one herb unit is one "8 spirit herbs" sale.
 */
public final class Resources {
	private Resources() {}

	static final String P = Lang.NS;

	/** The produced lines of the goods shelf, in the order the ledger keeps them (SectTrade.GOODS keys). */
	public static final String[] KEYS = {"herbs", "rareherbs", "cores", "lowcrystals", "medcrystals"};
	public static final int HERBS = 0, RARE = 1, CORES = 2, LOW = 3, MED = 4;
	/** A normal week's output of each line for a sect of usual size, fully staffed, in summer, with a whole vein: the old fixed shelf. */
	public static final double[] WEEK = {8, 6, 6, 4, 3};
	/** Proposals (†): the ledger keeps at most three weeks of normal output; a new ledger starts with one week. */
	public static final double CAP_WEEKS = 3, START_WEEKS = 1;

	/** Seasons (†): the 30-day year in quarters of 8, 7, 8 and 7 days; herbs grow by these factors. */
	public enum Season {
		SPRING(1.0), SUMMER(1.2), AUTUMN(1.4), WINTER(0.4);
		public final double herbs;
		Season(double h) { herbs = h; }
		public String key() { return P + "res.season." + name().toLowerCase(); }
	}

	public static final int YEAR = 30;

	public static Season season(long day) {
		int d = (int) Math.floorMod(day, YEAR);
		return d < 8 ? Season.SPRING : d < 15 ? Season.SUMMER : d < 23 ? Season.AUTUMN : Season.WINTER;
	}

	/** The vein (†): a raid that gets through takes 0.2 of its health; it mends 0.05 a day by itself and 0.25 for each mending mission. */
	public static final double RAID_HIT = 0.2, HEAL_DAY = 0.05, MEND = 0.25;
	/** A raid that gets through tramples half a normal day's herbs and rare herbs (†). */
	public static final double RAID_HERBS = 0.5;
	/** The sect's vein density at health h: 0.4 + 0.6 h of what a whole vein gives (†). */
	public static double veinFactor(double health) { return 0.4 + 0.6 * Math.max(0, Math.min(1, health)); }

	/** 2.4.16 (†): a grand tournament champion's sect has its vein's qi raised by 20% for 15 days, a town champion's by 5% for 7. Blessings do not stack: the larger holds. */
	public static final double GRAND_BLESS = 0.2, TOWN_BLESS = 0.05;
	public static final int GRAND_BLESS_DAYS = 15, TOWN_BLESS_DAYS = 7;

	/** The blessing on a vein today (0 if none). */
	public static double blessing(Ledger l, long day) { return l != null && day <= l.blessUntil ? l.bless : 0; }

	/** A champion's blessing from today: it replaces a smaller one still holding, never a larger. Returns true if it took. */
	public static boolean bless(Ledger l, double by, int days, long day) {
		double now = blessing(l, day);
		if (now > by) return false;
		long end = day + days - 1;
		l.blessUntil = now == by ? Math.max(l.blessUntil, end) : end;
		l.bless = by;
		return true;
	}

	/** Missions (†): one ripe crop is one herb (an eighth of a unit); one beast fed is a fifth of a unit of cores. */
	public static final double PER_CROP = 1 / 8.0, PER_BEAST = 0.2;
	/** A tended day: each mission's work adds this much to the staff of its producer that day, up to STAFF_MAX. */
	public static final double TEND_STAFF = 0.25, STAFF_MAX = 1.5;

	/** The sizes a usual sect has (measured in the bench, 2.4.15): farmed area in blocks, garden area, beasts, vein grade. */
	public static final double REF_FIELD = 3500, REF_GARDEN = 500, REF_BEASTS = 4, REF_GRADE = 3;

	/** What a sect has to produce with: measured from its zones and roster each day. */
	public static final class Means {
		public double field, garden;          // farmed area, herb garden area (blocks)
		public int beasts = -1;               // beasts in the pens (-1: not known, as usual)
		public int grade = -1;                // vein grade (-1: no vein)
		public int farmers, farmerPosts, herbKeepers, beastKeepers;
		public double tendField, tendBeasts;  // work players did today, in staff
	}

	/** The ledger kept on a sect's site. */
	public static final class Ledger {
		public double[] stock;
		public double health = 1;
		public long day = -1;                  // the last day produced
		public long raidDay = -1;              // the last day raided, and by whom
		public String raider;
		public double tendField, tendBeasts;  // today's work by players (cleared each day)
		public double[] last;                  // what the last day made (for the screens)
		public double bless;                   // 2.4.16: a champion's blessing on the vein, and the last day it holds
		public long blessUntil = -1;
		public Ledger() {}
	}

	public static Ledger fresh() {
		Ledger l = new Ledger();
		l.stock = new double[KEYS.length];
		for (int i = 0; i < KEYS.length; i++) l.stock[i] = WEEK[i] * START_WEEKS;
		l.last = new double[KEYS.length];
		return l;
	}

	/** Ledgers saved by an older build: arrays of the right length. */
	public static void fix(Ledger l) {
		if (l.stock == null || l.stock.length != KEYS.length) { double[] o = l.stock; l.stock = new double[KEYS.length]; for (int i = 0; i < KEYS.length; i++) l.stock[i] = o != null && i < o.length ? o[i] : WEEK[i] * START_WEEKS; }
		if (l.last == null || l.last.length != KEYS.length) l.last = new double[KEYS.length];
		if (Double.isNaN(l.health)) l.health = 1;
	}

	static double size(double v, double ref) { return v <= 0 ? 0 : Math.max(0.5, Math.min(2, v / ref)); }

	/** How well a producer is staffed: half with nobody, whole with all its posts filled, more for players' work that day. */
	static double staff(int have, int want, double tended) {
		double base = want <= 0 ? 1 : 0.5 + 0.5 * Math.min(1, have / (double) want);
		return Math.min(STAFF_MAX, base + tended);
	}

	/** One day's output of each line. */
	public static double[] output(Means m, Season se, double health) {
		double[] o = new double[KEYS.length];
		double fieldStaff = staff(m.farmers, m.farmerPosts, m.tendField);
		double gardenStaff = staff(m.herbKeepers, 1, m.tendField);
		o[HERBS] = WEEK[HERBS] / 7 * size(m.field + m.garden, REF_FIELD + REF_GARDEN) * fieldStaff * se.herbs;
		o[RARE] = WEEK[RARE] / 7 * size(m.garden, REF_GARDEN) * gardenStaff * se.herbs;
		double beasts = m.beasts < 0 ? REF_BEASTS : m.beasts;
		o[CORES] = WEEK[CORES] / 7 * size(beasts, REF_BEASTS) * staff(m.beastKeepers, 1, m.tendBeasts);
		if (m.grade >= 0) {
			double v = size(m.grade + 1, REF_GRADE + 1) * health;
			o[LOW] = WEEK[LOW] / 7 * v;
			// the medium-grade crystals of a weak vein come slowly
			o[MED] = WEEK[MED] / 7 * v * (m.grade >= 2 ? 1 : 0.5);
		}
		return o;
	}

	public static double cap(int i) { return WEEK[i] * CAP_WEEKS; }

	/** A day passes: the vein mends a little (not on a day it was raided), then the day's output goes into the ledger, up to its cap. Players' work is cleared. */
	public static void day(Ledger l, Means m, long day) {
		fix(l);
		if (l.raidDay < day - 1) l.health = Math.min(1, l.health + HEAL_DAY);
		m.tendField = l.tendField; m.tendBeasts = l.tendBeasts;
		double[] o = output(m, season(day), l.health);
		for (int i = 0; i < KEYS.length; i++) { l.stock[i] = Math.min(cap(i), l.stock[i] + o[i]); }
		l.last = o;
		l.tendField = 0; l.tendBeasts = 0;
		l.day = day;
	}

	/** Raiders got past the sect's defenders: the vein is struck and half a day's herbs are trampled. */
	public static void raid(Ledger l, long day, String raider) {
		fix(l);
		l.health = Math.max(0, l.health - RAID_HIT);
		l.stock[HERBS] = Math.max(0, l.stock[HERBS] - WEEK[HERBS] / 7 * RAID_HERBS);
		l.stock[RARE] = Math.max(0, l.stock[RARE] - WEEK[RARE] / 7 * RAID_HERBS);
		l.raidDay = day;
		l.raider = raider;
	}

	/** Whole units on the shelf now. */
	public static int units(Ledger l, int i) { fix(l); return (int) Math.floor(l.stock[i] + 1e-9); }

	/** Take one unit off the shelf. */
	public static boolean take(Ledger l, int i) {
		if (units(l, i) <= 0) return false;
		l.stock[i] -= 1;
		return true;
	}

	/** A player's work: a crop cut, a beast fed. Adds to the ledger and to that producer's staff today. */
	public static void crop(Ledger l) { fix(l); l.stock[HERBS] = Math.min(cap(HERBS), l.stock[HERBS] + PER_CROP); l.tendField = Math.min(TEND_STAFF * 2, l.tendField + TEND_STAFF / 12); }
	public static void beast(Ledger l) { fix(l); l.stock[CORES] = Math.min(cap(CORES), l.stock[CORES] + PER_BEAST); l.tendBeasts = Math.min(TEND_STAFF * 2, l.tendBeasts + TEND_STAFF / 5); }
	public static void mend(Ledger l) { fix(l); l.health = Math.min(1, l.health + MEND); }

	/** The index of a goods shelf key in the ledger, or -1 if that line is not produced. */
	public static int index(String key) { for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i; return -1; }

	public static void init() { ResourcesText.init(); }
}
