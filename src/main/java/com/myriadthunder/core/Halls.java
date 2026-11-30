package com.myriadthunder.core;

import java.util.Set;

/**
 * Sect life (Daniel's decisions of 2026-11-11): the dining halls of each courtyard and personal masters.
 * Pure Java: the server says which hall or elder the player stands before; the rules here decide what follows.
 * Every number here is a proposal.
 */
public final class Halls {
	private Halls() {}

	static final String P = Lang.NS;

	/* ===================================================================== dining halls */

	/** Hall tiers: 0 outer courtyard, 1 inner, 2 core, 3 the residences of the leader and elders. */
	public static final int HALLS = 4;
	/** Today's day number, kept by the server (2.4.13), for the wait after leaving a master; -1 in tests and the bot. */
	public static long TODAY = -1;
	/** Cultivation (qi and martial experience) while a meal lasts, by hall tier. Proposal. */
	public static final double[] MEAL_MULT = {1.10, 1.20, 1.35, 1.50};
	/** A meal lasts twenty minutes; the next may be taken when it is digested. Proposal. */
	public static final double MEAL_LEN = 1200, MEAL_CD = 1200;

	/** The highest hall a rank may eat in: outer 0, inner 1, core 2, elders and above 3. */
	public static int rankTier(int rank) { return Math.max(0, Math.min(HALLS - 1, rank)); }

	public static String hallKey(int tier) { return P + "hall.name." + Math.max(0, Math.min(HALLS - 1, tier)); }

	/** null if this cultivator may sit at a table of this hall in this sect, else why not (encoded). */
	public static String whyNotSit(Cultivator c, String hallSect, int hall) {
		if (hallSect == null || !hallSect.equals(c.sect)) return Lang.dk(P + "hall.why.sect", "The stewards serve only the sect's own disciples.");
		if (hall > rankTier(c.rank)) return Lang.dk(P + "hall.why.rank", "This table is laid for the %s and above.", Lang.k(P + "hall.who." + hall));
		return null;
	}

	/** null if this cultivator may eat the hall's meal now, else why not (encoded). */
	public static String whyNotEat(Cultivator c, String hallSect, int hall) {
		String why = whyNotSit(c, hallSect, hall);
		if (why != null) return why;
		if (c.mealCd > 0) return Lang.dk(P + "hall.why.full", "You are still full. Come back in %s min.", (int) Math.ceil(c.mealCd / 60));
		return null;
	}

	/** 2.4.45 (Daniel): a plain bowl at any table you may sit at, at any time. It feeds, and gives no boost. */
	public static String plain(Cultivator c, String hallSect, int hall) { return whyNotSit(c, hallSect, hall); }

	/** 2.4.45 (†): the finer meals bought with contribution, each added to the hall's own meal, and their price in bouts' worth ({@link #meritScale}). */
	public static final double[] FINE_ADD = {0.05, 0.10, 0.15};
	public static final double[] FINE_PRICE = {1, 2, 4};

	public static double finePrice(int grade, double tau) { return Math.round(FINE_PRICE[grade] * meritScale(tau)); }

	/** What a finer meal of this grade gives at this hall: the hall's multiplier and the grade's addition. */
	public static double fineMult(int hall, int grade) { return MEAL_MULT[Math.max(0, Math.min(HALLS - 1, hall))] + FINE_ADD[grade]; }

	/** Buy and eat a finer meal: null when eaten, else why not (encoded). It may be eaten while full, if it is better than the meal still at work. */
	public static String fine(Cultivator c, String hallSect, int hall, int grade, double tau) {
		String why = whyNotSit(c, hallSect, hall);
		if (why != null) return why;
		double mult = fineMult(hall, grade), price = finePrice(grade, tau);
		if (c.mealLeft > 0 && c.mealMult >= mult) return Lang.k(P + "hall.why.better");
		if (c.merit < price) return Lang.k(P + "hall.why.merit", Math.round(price));
		c.merit -= price;
		c.mealLeft = MEAL_LEN;
		c.mealCd = MEAL_CD;
		c.mealMult = mult;
		return null;
	}

	/** Eat at a hall's table. Returns null when eaten, else why not (encoded). */
	public static String eat(Cultivator c, String hallSect, int hall) {
		String why = whyNotEat(c, hallSect, hall);
		if (why != null) return why;
		int t = Math.max(0, Math.min(HALLS - 1, hall));
		c.mealLeft = MEAL_LEN;
		c.mealCd = MEAL_CD;
		c.mealMult = MEAL_MULT[t];
		return null;
	}

	/** The meal's multiplier on cultivation and martial training while it lasts (1 when none). */
	public static double meal(Cultivator c) { return c.mealLeft > 0 && c.mealMult > 0 ? c.mealMult : 1; }

	/** A lesson's boost while it lasts (1 when none). */
	public static double lesson(Cultivator c) { return c.lessonLeft > 0 && c.lessonMult > 0 ? c.lessonMult : 1; }

	/* ===================================================================== personal masters */

	/** What a master teaches. qi, mxp, ins: added to the cultivation, martial and insight multipliers. method: taught at FAVOUR_TEACH. */
	/** 2.4.13 (†): an elder takes at most this many personal disciples; leaving one means waiting this many days; a stipend every so many days. */
	public static final int MAX_DISCIPLES = 3, LEAVE_WAIT = 7, STIPEND_EVERY = 10;

	/** A personal disciple at a lesson takes at least their master's group boost: an elder's 1.3, a grand elder's or the leader's 1.5. */
	public static double masterLesson(Cultivator c, double mult) {
		if (c.master == null || c.masterRank < Data.RANK_ELDER) return mult;
		return Math.max(mult, c.masterRank >= Data.RANK_GRAND ? 1.5 : 1.3);
	}

	/** What a contribution reward is worth at this realm: the bout's own scale (3 x 1.9 to the realm). */
	public static double meritScale(double tau) { return 3 * Math.pow(1.9, Math.max(1, Math.floor(tau))); }

	/** The gift a method master asks before taking a disciple (†: ten bouts' worth), and the stipend (†: five). */
	public static double gift(double tau) { return Math.round(10 * meritScale(tau)); }
	public static double stipend(double tau) { return Math.round(5 * meritScale(tau)); }

	/**
	 * The test an elder sets, by the kind of master (2.4.13): null when passed, else what is still wanted (encoded).
	 * A qi master wants a realm, a body master a floor of the trial pagoda, a Dao master stars of the Laws, a method
	 * master a gift of contribution. A grand elder or the leader asks more than an elder.
	 */
	public static String test(Cultivator c, Rules.D d, Kind k, int masterRank) {
		int up = Math.max(0, Math.min(2, masterRank - Data.RANK_ELDER));
		return switch (k) {
			case QI -> { int r = 2 + up; yield Math.floor(d.tau) >= r ? null : Lang.dk(P + "master.test.qi", "\"Reach %s, and I will take you.\"", Data.REALMS[Math.min(r, Data.REALMS.length - 1)].name()); }
			case BODY -> { int f = 3 + 2 * up; yield c.pagoda >= f ? null : Lang.dk(P + "master.test.body", "\"Clear floor %s of the trial pagoda, and I will take you.\"", f); }
			case DAO -> { int n = 1 + up, have = 0; for (int v : c.laws.values()) have += v; yield have >= n ? null : Lang.dk(P + "master.test.dao", "\"Comprehend %s stars of the Laws, and I will take you.\"", n); }
			case METHOD -> { double g = gift(d.tau); yield c.merit >= g ? null : Lang.dk(P + "master.test.method", "\"A gift of %s contribution to my library, and I will take you.\"", Math.round(g)); }
		};
	}

	public enum Kind {
		QI(0.15, 0, 0), BODY(0, 0.15, 0), DAO(0, 0, 0.15), METHOD(0.08, 0.08, 0);
		public final double qi, mxp, ins;
		Kind(double qi, double mxp, double ins) { this.qi = qi; this.mxp = mxp; this.ins = ins; }
		public String id() { return name().toLowerCase(); }
		public String key() { return P + "master.kind." + id(); }
	}

	/** Grand elders and the leader teach this much more than an elder. */
	public static final double GRAND_MORE = 1.33, LEADER_MORE = 1.66;
	/** Favour: one point per ten minutes played as a disciple, two per mission handed in. A method is taught at 12. */
	public static final double FAVOUR_PER_SEC = 1 / 600.0, FAVOUR_MISSION = 2, FAVOUR_TEACH = 12;

	/** The methods a master may teach, by the sect's kind. */
	static final String[] BODY_METHODS = {"meth_iron_body", "meth_tiger_fist", "meth_hundred_battles"};
	static final String[] QI_METHODS = {"meth_taiji_heart"};

	/** What an elder of a sect teaches: fixed by who they are, so it is the same every time you ask. */
	public static Kind kindOf(String sect, int memberId) {
		int h = Math.floorMod((sect == null ? 0 : sect.hashCode()) * 31 + memberId * 7919, 97);
		return Kind.values()[h % Kind.values().length];
	}

	/** The method a METHOD master teaches: body sects their fist and body arts, qi sects an elemental method of the sect, or Taiji. */
	public static String methodOf(String sect, int memberId) {
		Data.Sect S = sect == null ? null : Data.sect(sect);
		int h = Math.floorMod(memberId * 131 + (sect == null ? 0 : sect.hashCode()), 997);
		if (S != null && S.body()) return BODY_METHODS[h % BODY_METHODS.length];
		if (S != null && S.el() != null && h % 3 != 0) {
			for (Methods.Method m : Methods.ALL.values())
				if (m.sources().contains("master") && m.reqEls().contains(S.el().name()) && m.grade() <= 3) return m.id();
		}
		return QI_METHODS[h % QI_METHODS.length];
	}

	/** The lowest rank an elder of this rank takes as a personal disciple: elders take inner disciples, grand elders and the leader core disciples. */
	public static int minRank(int masterRank) { return masterRank >= Data.RANK_GRAND ? Data.RANK_CORE : Data.RANK_INNER; }

	static double more(int masterRank) { return masterRank >= Data.RANK_LEADER ? LEADER_MORE : masterRank >= Data.RANK_GRAND ? GRAND_MORE : 1; }

	public static String masterId(String sect, int memberId) { return sect + "#" + memberId; }

	public static boolean isMaster(Cultivator c, String sect, int memberId) { return masterId(sect, memberId).equals(c.master); }

	/** null if this elder would take the cultivator as a personal disciple, else why not (encoded). masterTau: the elder's standing. */
	public static String whyNotAccept(Cultivator c, String sect, int masterRank, double masterTau, double tau) { return whyNotAccept(c, sect, masterRank, masterTau, tau, -1); }

	/** As above, with today's day number for the wait after leaving a master (-1: not checked). */
	public static String whyNotAccept(Cultivator c, String sect, int masterRank, double masterTau, double tau, long today) {
		if (sect == null || !sect.equals(c.sect)) return Lang.dk(P + "master.why.sect", "Elders take personal disciples only from their own sect.");
		if (masterRank < Data.RANK_ELDER) return Lang.dk(P + "master.why.elder", "Only elders take personal disciples.");
		if (c.master != null) return Lang.dk(P + "master.why.has", "You already have a master. Leave them first.");
		if (today >= 0 && c.masterFreeDay > today) return Lang.dk(P + "master.why.wait", "You left a master not long ago. No elder will take you for %s more days.", c.masterFreeDay - today);
		int need = minRank(masterRank);
		if (c.rank < need) return Lang.dk(P + "master.why.rank", "Only a %s or above may be taken as a personal disciple here.", Lang.k(P + "master.rank." + need));
		if (masterTau < tau + 1) return Lang.dk(P + "master.why.weak", "\"There is nothing more I can teach you.\"");
		return null;
	}

	/** Become this elder's personal disciple. Returns null when taken, else why not. */
	public static String accept(Cultivator c, String sect, int memberId, String name, int masterRank, double masterTau, double tau) {
		String why = whyNotAccept(c, sect, masterRank, masterTau, tau);
		if (why != null) return why;
		c.master = masterId(sect, memberId);
		c.masterName = name;
		c.masterRank = masterRank;
		c.masterKind = kindOf(sect, memberId).id();
		c.masterMethod = c.masterKind.equals(Kind.METHOD.id()) ? methodOf(sect, memberId) : null;
		c.favour = 0;
		return null;
	}

	/** Leave your master (or lose them): the favour goes with them. */
	public static void leave(Cultivator c) {
		if (c.master != null && TODAY >= 0) c.masterFreeDay = TODAY + LEAVE_WAIT;
		c.master = null; c.masterName = null; c.masterKind = null; c.masterMethod = null; c.masterRank = 0; c.favour = 0;
	}

	public static Kind kind(Cultivator c) {
		if (c.master == null || c.masterKind == null) return null;
		for (Kind k : Kind.values()) if (k.id().equals(c.masterKind)) return k;
		return null;
	}

	/** The master's guidance on the multipliers (only while you are still of their sect). */
	static void fold(Cultivator c, Rules.Bag fx, Set<String> rules) {
		Kind k = kind(c);
		if (k == null || c.sect == null || !c.master.startsWith(c.sect + "#")) return;
		double m = more(c.masterRank);
		fx.add("qi", k.qi * m);
		fx.add("mxp", k.mxp * m);
		fx.add("ins", k.ins * m);
		rules.add("master");
	}

	/** Time as a disciple: the master's favour grows. Returns an encoded message when a method is taught, else null. */
	public static String tick(Cultivator c, double dt) {
		if (c.mealLeft > 0) { c.mealLeft = Math.max(0, c.mealLeft - dt); if (c.mealLeft == 0) c.mealMult = 1; }
		if (c.mealCd > 0) c.mealCd = Math.max(0, c.mealCd - dt);
		if (c.lectureLeft > 0) c.lectureLeft = Math.max(0, c.lectureLeft - dt);
		if (c.lessonLeft > 0) { c.lessonLeft = Math.max(0, c.lessonLeft - dt); if (c.lessonLeft == 0) { c.lessonMult = 1; c.lessonBy = null; } }
		if (kind(c) == null) return null;
		return addFavour(c, dt * FAVOUR_PER_SEC);
	}

	/** Favour from a mission handed in, or from time. A METHOD master teaches their art once favour reaches FAVOUR_TEACH. */
	public static String addFavour(Cultivator c, double f) {
		if (kind(c) == null) return null;
		double was = c.favour;
		c.favour = Math.min(100, c.favour + f);
		if (was < FAVOUR_TEACH && c.favour >= FAVOUR_TEACH && c.masterMethod != null) return teach(c);
		return null;
	}

	/** The master hands down their method if the disciple can take it in. */
	static String teach(Cultivator c) {
		Methods.Method m = Methods.get(c.masterMethod);
		if (m == null || c.methods.known.containsKey(m.id())) return null;
		String why = Methods.whyNot(c, m);
		if (why != null) return Lang.dk(P + "master.cannot", "Your master would teach you the %s, but it is not for you: %s", Lang.k(m.key()), why);
		Methods.learn(c, m.id());
		return Lang.dk(P + "master.taught", "Your master hands down the %s. Practise it from the Methods tab.", Lang.k(m.key()));
	}

	/** May the cultivator enter an elder's reception court? Their personal disciples, anyone of elder rank, and anyone summoned. */
	public static boolean mayEnterCourt(Cultivator c, String sect, int memberId, boolean summoned) {
		if (summoned) return true;
		if (sect == null || !sect.equals(c.sect)) return false;
		return c.rank >= Data.RANK_ELDER || isMaster(c, sect, memberId);
	}

	/** One line about the master for the Sect tab (encoded), or null. */
	public static String line(Cultivator c) {
		Kind k = kind(c);
		if (k == null) return null;
		return Lang.dk(P + "master.line", "Master: %s (%s). Favour %s.", c.masterName, Lang.k(k.key()), (int) Math.floor(c.favour));
	}

	static void init() {
		String[] halls = {"Outer Courtyard Dining Hall", "Inner Courtyard Dining Hall", "Core Disciples' Dining Hall", "Elders' Dining Hall"};
		String[] who = {"outer disciples", "inner disciples", "core disciples", "elders"};
		for (int i = 0; i < HALLS; i++) {
			Lang.def(P + "hall.name." + i, halls[i]);
			Lang.def(P + "hall.who." + i, who[i]);
		}
		Lang.def(P + "hall.ate", "You eat at the %s. Cultivation and training +%s%% for %s min.");
		Lang.def(P + "hall.line", "Meal: +%s%% cultivation for %s min more.");
		Lang.def(P + "hall.none", "The table is bare. The stewards have not laid it yet.");
		Lang.def(P + "hall.why.better", "You have eaten as well as this already. Let it settle.");
		Lang.def(P + "hall.why.merit", "That dish costs %s contribution.");
		Lang.def(P + "hall.menu", "What will you eat?");
		Lang.def(P + "hall.plain", "A plain bowl of rice and greens");
		Lang.def(P + "hall.plain.tip", "Free, at any time. It fills you, and gives no boost.");
		Lang.def(P + "hall.plain.ate", "You eat a plain bowl. It fills you.");
		Lang.def(P + "hall.meal", "The hall's meal: +%s%% for %s min");
		Lang.def(P + "hall.meal.tip", "Free, once it has settled (every %s min).");
		Lang.def(P + "hall.fine.0", "Spirit rice and pickled lotus: +%s%% for %s contribution");
		Lang.def(P + "hall.fine.1", "Beast broth with qi herbs: +%s%% for %s contribution");
		Lang.def(P + "hall.fine.2", "A steward's banquet of spirit fish: +%s%% for %s contribution");
		Lang.def(P + "hall.fine.tip", "Lasts %s min. You hold %s contribution.");
		Lang.def(P + "master.kind.qi", "teaches the gathering of qi");
		Lang.def(P + "master.kind.body", "teaches the forging of the body");
		Lang.def(P + "master.kind.dao", "expounds the Dao");
		Lang.def(P + "master.kind.method", "hands down a method");
		Lang.def(P + "master.rank." + Data.RANK_INNER, "inner disciple");
		Lang.def(P + "master.rank." + Data.RANK_CORE, "core disciple");
		Lang.def(P + "master.offer", "Ask to become their personal disciple");
		Lang.def(P + "master.offer.tip", "This elder %s: %s.");
		Lang.def(P + "master.fx.qi", "+%s%% cultivation");
		Lang.def(P + "master.fx.mxp", "+%s%% martial experience");
		Lang.def(P + "master.fx.ins", "+%s%% insight");
		Lang.def(P + "master.fx.method", "+%s%% cultivation and martial experience, and the %s once you have their favour");
		Lang.def(P + "master.accepted", "%s takes you as a personal disciple.");
		Lang.def(P + "master.greet", "\"My disciple. Your favour with me stands at %s.\"");
		Lang.def(P + "master.leave", "Leave your master");
		Lang.def(P + "master.left", "You bow and leave %s's teaching.");
		Lang.def(P + "master.lost", "Your master %s is gone. Their teaching stays with you, but their guidance does not.");
		Lang.def(P + "master.court", "The reception court of an elder. Only their personal disciples and those summoned may enter.");
		Lang.def(P + "master.leave.btn", "Leave");
		Lang.def(P + "master.hint", "Elders take personal disciples: inner disciples and above for an elder, core disciples for a grand elder or the leader. Speak to one in person.");
		Lang.def(P + "hall.hint", "Eat at a dining hall of your sect: +10% cultivation in the outer courtyard, up to +50% in the elders' hall.");
		Lang.def(P + "master.test.qi", "\"Reach %s, and I will take you.\"");
		Lang.def(P + "master.test.body", "\"Clear floor %s of the trial pagoda, and I will take you.\"");
		Lang.def(P + "master.test.dao", "\"Comprehend %s stars of the Laws, and I will take you.\"");
		Lang.def(P + "master.test.method", "\"A gift of %s contribution to my library, and I will take you.\"");
		Lang.def(P + "master.why.wait", "You left a master not long ago. No elder will take you for %s more days.");
		Lang.def(P + "master.why.full", "\"I have three personal disciples already. Ask another elder.\"");
		Lang.def(P + "master.offer.gift", "This elder %s: %s. They ask a gift of %s contribution.");
		Lang.def(P + "master.stipend", "\"Your stipend.\" Contribution +%s.");
		Lang.def(P + "master.stipend.next", "Your next stipend falls due in %s days.");
		Lang.def(P + "sit.on", "You sit on the mat and settle your breath. Sneak to stand.");
	}
}
