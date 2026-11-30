package com.myriadthunder.core;

/** 2.5.1.1: the words of the named houses: their names, their branches' names, and what their people say at home. */
public final class FamilyText {
	private FamilyText() {}

	public static final String P = Lang.NS + "family.";

	public static String houseKey(String id) { return Lang.NS + "house." + id + ".name"; }
	public static String branchKey(String id) { return Lang.NS + "branch." + id + ".name"; }
	/** The keys of a house's and a branch's name as it stands inside a sentence ("the Tie Clan", "House Lei"). */
	public static String houseIn(String id) { return houseKey(id) + ".in"; }
	public static String branchIn(String id) { return branchKey(id) + ".in"; }
	/** The key of a seat's name, house or branch. */
	public static String seatKey(String seat) { return Families.branch(seat) != null ? branchKey(seat) : houseKey(seat); }

	public static void init() {
		for (Families.House h : Families.houses().values()) { Lang.def(houseKey(h.id), h.name); Lang.def(houseKey(h.id) + ".in", Families.inSentence(h.name)); }
		for (Families.Branch b : Families.branches().values()) { Lang.def(branchKey(b.id), b.name); Lang.def(branchKey(b.id) + ".in", Families.inSentence(b.name)); }
		for (var e : Families.MARKET_TOWNS.entrySet()) Lang.def(P + "town." + e.getKey(), e.getValue() + " Town");
		Lang.def(P + "seat.house", "\"You are in the home of %s. We keep it in the name of our ancestors.\"");
		Lang.def(P + "seat.branch", "\"This is %s, a branch of %s.\"");
	}
}
