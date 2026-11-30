package com.myriadthunder.core;

import java.util.List;

/**
 * 2.4.34 (plan 6a): roadside masters and inheritance sites, the first exploration shortcuts. A hermit in the countryside
 * takes one disciple at a time (a bout proves you) and teaches, a lesson a day, a method one grade above what your sect
 * rank opens: a qi hermit two canons of the Earth or Heaven road, a martial hermit the body methods. An inheritance site
 * (a forgotten master's grave) gives each cultivator once a fragment of a lost method and some insight. Every number is †;
 * the saving is bounded (a method a grade early, once) and counts against the roadside share of the shortcut budget.
 */
public final class Roadside {
	private Roadside() {}

	/** Hermitages a world holds (half qi, half martial) and inheritance sites (†). */
	public static final int HERMITAGES = 12, INHERITANCES = 3;
	/** How far from a town or a sect's edge a hermitage or grave stands (blocks). */
	public static final int NEAR = 150, FAR = 400;
	/** The realm (tau) a hermit asks before a bout: Qi Building or Second-Rate. */
	public static final double ASK_TAU = 2.0;
	/** How much stronger than you the hermit fights in the test bout (it holds back). */
	public static final double TEST_GAP = 0.3;
	/** Lessons: one a game day, each one fragment (Methods.FRAGMENTS make a method). */
	public static final int LESSON_DAYS = 1;
	/** A canon kept for rank DEEP_RANK or above (the Heaven canon) is taught one lesson every DEEP_DAYS days, so the Heaven road saves no more than its share (Fable audit 69, †). */
	public static final int DEEP_RANK = 3, DEEP_DAYS = 3;
	/** Days between lessons in this method. */
	public static int days(String id) { return !MARTIAL.contains(id) && canonRank(id) >= DEEP_RANK ? DEEP_DAYS : LESSON_DAYS; }
	/** The martial hermit's methods, in the order taught. */
	public static final List<String> MARTIAL = List.of("meth_iron_body", "meth_tiger_fist", "meth_hundred_battles");
	/** An inheritance gives this many seconds of base insight at your realm (half an hour), and one fragment. */
	public static final double INHERIT_INSIGHT_S = 1800;

	/** The library rank a cultivator may read: their sect rank, or the ground floor without a sect. */
	public static int opens(String sect, int rank) { return sect == null ? 0 : Math.max(0, Math.min(Data.RANK_GRAND, rank)); }

	/**
	 * 2.4.59 polish (†): what a hermit counts as the rank of a disciple with no sect: the rank a sect would give their
	 * realm. Without it a reclusive cultivator could be taken in by a hermit with nothing to teach them, for ever.
	 */
	public static int sectlessOpens(double tau) {
		for (int r = Data.RANK_GRAND; r > 0; r--) if (Math.floor(tau) >= Data.RANKS[r].minR()) return r;
		return 0;
	}

	/** The rank a hermit teaches to: the sect rank, or for one with no sect the rank of their realm. */
	public static int hermitOpens(String sect, int rank, double tau) { return sect == null ? sectlessOpens(tau) : opens(sect, rank); }

	/** A qi hermit's canons: the two of its road (earth or heaven) at ranks lo and lo + 1 (lo is 1 or 2). */
	public static String[] canons(boolean earth, int lo) {
		String[] by = {"y", "m", "e", "h", "i"};
		int a = Math.max(1, Math.min(3, lo));
		return new String[]{canonMethod(by[a] + (earth ? "_earth" : "_heaven")), canonMethod(by[a + 1] + (earth ? "_earth" : "_heaven"))};
	}

	static String canonMethod(String canon) { return "m_earth".equals(canon) ? "canon_m_earth" : canon; }

	/** The rank a general canon is kept for, by its id's grade letter. */
	public static int canonRank(String methodId) {
		String id = methodId.startsWith("canon_") ? methodId.substring(6) : methodId;
		return switch (id.charAt(0)) { case 'y' -> 0; case 'm' -> 1; case 'e' -> 2; case 'h' -> 3; case 'i' -> 4; default -> 9; };
	}

	/** The one a qi hermit teaches you now: its canon kept one rank above what you may read, or null. */
	public static String canonFor(String[] held, int opens) {
		for (String m : held) if (canonRank(m) == opens + 1) return m;
		return null;
	}

	/** The one a martial hermit teaches you now: the first not known whose grade is at most one above your realm, or null. */
	public static String martialFor(java.util.Set<String> known, double tau, java.util.function.ToIntFunction<String> gradeTau) {
		for (String m : MARTIAL) {
			if (known.contains(m)) continue;
			return gradeTau.applyAsInt(m) <= Math.floor(tau) + 1 ? m : null;
		}
		return null;
	}

	/** The text of hermits and graves (2.4.34). */
	static void text() {
		String P = Lang.NS + "roadside.";
		Lang.def(P + "intro", "An old cultivator looks up from the garden. \"Few find this place. Fewer are worth teaching.\"");
		Lang.def(P + "martial.intro", "A weathered fighter sets down a water bucket. \"You walk like someone who wants to learn.\"");
		Lang.def(P + "young", "\"Come back when you have reached Qi Building, or Second-Rate on the martial road.\"");
		Lang.def(P + "notqi", "\"My art is of the body. A pure qi cultivator has nothing to learn from me.\"");
		Lang.def(P + "notmartial", "\"My teaching is of qi. A pure martial artist has nothing to learn from me.\"");
		Lang.def(P + "other", "\"You already follow another wandering master. One road at a time.\"");
		Lang.def(P + "ask", "Ask to become their disciple");
		Lang.def(P + "ask.tip", "A bout: the master holds back, a little stronger than you. Win it and you are taken in.");
		Lang.def(P + "accepted", "\"Good. Come to me each day, and I will teach you.\"");
		Lang.def(P + "refused", "\"Not yet. Come back when your foundation is firmer.\"");
		Lang.def(P + "lesson", "Ask for today's lesson (%s)");
		Lang.def(P + "tomorrow", "\"That is enough for today. Come back tomorrow.\"");
		Lang.def(P + "later", "\"The Heaven canon cannot be hurried. Let today's lesson settle, and come back in three days.\"");
		Lang.def(P + "nothing", "\"I have nothing for you now. Come back when your rank, or your realm, has risen.\"");
		Lang.def(P + "fragment", "You take in a part of %s (%s of %s).");
		Lang.def(P + "learned", "You have learned %s.");
		Lang.def(P + "leave", "Leave this master");
		Lang.def(P + "left", "You bow and take your leave. Another master may take you in.");
		Lang.def(P + "remnant.intro", "A pale figure stands over the grave, half made of mist. \"Centuries I have waited for someone to carry my art.\"");
		Lang.def(P + "remnant.kneel", "Kneel and receive the inheritance");
		Lang.def(P + "remnant.done", "\"You have what I could give. Go, and do not waste it.\"");
		Lang.def(P + "remnant.fragment", "Words of %s settle in your mind, and %s insight with them.");
		Lang.def(P + "remnant.learned", "The last of %s settles in your mind: you have learned it. %s insight comes with it.");
		Lang.def(P + "remnant.insight", "Nothing of the art is left for you, but %s insight settles in your mind.");
		Lang.def(P + "hint", "\"They say a hermit lives out %s, some %s blocks off. Takes in a disciple now and then, if you can prove yourself.\"");
		Lang.def(P + "hint.martial", "\"There is a wandering master out %s, some %s blocks off. Teaches the body arts to anyone who can hold their own against that master.\"");
		Lang.def(Lang.NS + "journal.kind.hermitage", "hermitage");
		// 2.4.60: the rogue's road
		Lang.def(Lang.NS + "rogue.canon.disciple", "A disciple has their sect's library. The seller keeps these for wanderers.");
		Lang.def(Lang.NS + "rogue.canon.sect", "A sect keeps that one to itself.");
		Lang.def(Lang.NS + "rogue.canon.have", "You already hold it.");
		Lang.def(Lang.NS + "rogue.canon.realm", "The seller will not sell it to anyone below %s.");
		Lang.def(Lang.NS + "rogue.canon.renown", "Needs %s renown (you have %s).");
		Lang.def(Lang.NS + "rogue.seller", "\"Scriptures? Not for disciples: they have their libraries. For a wanderer with a name on the roads, I have copies of the common canons.\"");
		Lang.def(Lang.NS + "rogue.seller.opt", "Ask after scriptures");
		Lang.def(Lang.NS + "rogue.seller.tip", "The general canons, sold to cultivators of no sect for renown, the name you make on the roads.");
		Lang.def(Lang.NS + "rogue.seller.renown", "Your renown: %s. Renown comes as a disciple's contribution would: from beasts felled, steps and realms reached, pills brewed and masters beaten.");
		Lang.def(Lang.NS + "rogue.seller.buy", "%s: %s renown");
		Lang.def(Lang.NS + "rogue.seller.bought", "You learn %s from the seller's copy.");
		Lang.def(Lang.NS + "journal.kind.inheritance", "grave");
	}

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		String[] e1 = canons(true, 1), h2 = canons(false, 2);
		check.accept(e1[0].equals("canon_m_earth") && e1[1].equals("e_earth") && h2[0].equals("e_heaven") && h2[1].equals("h_heaven"), "a hermit holds two canons of its road");
		check.accept(canonRank("canon_m_earth") == 1 && canonRank("h_heaven") == 3, "canon ranks by grade");
		check.accept(days("canon_m_earth") == 1 && days("e_heaven") == 1 && days("h_heaven") == 3 && days("meth_iron_body") == 1, "the Heaven canon a lesson every third day");
		check.accept("canon_m_earth".equals(canonFor(e1, 0)) && "e_earth".equals(canonFor(e1, 1)) && canonFor(e1, 2) == null, "a hermit teaches one rank above what you may read, not two");
		check.accept(opens(null, 3) == 0 && opens("thunder", 2) == 2, "without a sect only the ground floor is open");
		check.accept(hermitOpens(null, 0, 1.5) == 0 && hermitOpens(null, 0, 2.0) == 1 && hermitOpens(null, 0, 3.2) == 2 && hermitOpens("thunder", 0, 3.2) == 0, "a hermit counts a sectless disciple's realm as their rank");
		check.accept(canonFor(canons(true, 2), hermitOpens(null, 0, 2.0)) != null && canonFor(canons(false, 1), hermitOpens(null, 0, 0.5)) != null, "every qi hermit has something for a sectless disciple of Qi Building");
		java.util.Map<String, Integer> g = java.util.Map.of("meth_iron_body", 1, "meth_tiger_fist", 2, "meth_hundred_battles", 3);
		check.accept("meth_iron_body".equals(martialFor(java.util.Set.of(), 2.0, g::get)), "a martial hermit starts with the first body method");
		check.accept(martialFor(java.util.Set.of("meth_iron_body", "meth_tiger_fist"), 1.0, g::get) == null, "nor more than one grade above your realm");
	}
}
