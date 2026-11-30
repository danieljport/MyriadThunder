package com.myriadthunder.core;

/**
 * 2.5.0.0: where the families add their Codex entries. 2.5.1.7 (WP-K, design section 3.5 item 1, D-T4): one page per house
 * (44), id "family.&lt;house&gt;", category "families" (order 60), in Families.houses() order. States: MET (3) when you talk to a
 * member of the house (TreePeople.greet notes it), UNDERSTOOD (4) when you have met at least half of the people at its main
 * seat (†). No rules, so Codex.observe stays cheap. Texts: s3 the house's paragraph, s4 a short line (tools/ui/codex_text.json,
 * written by tools/ui/people_text.py). Branches are folds inside their house's page (the client's FamilyTree), not entries.
 */
final class FamilyCodex {
	private FamilyCodex() {}

	static final String CAT = "families";
	static final int CAT_ORDER = 60;

	static void register() {
		Codex.cat(CAT, Codex.P + "cat." + CAT, CAT_ORDER);
		int order = 0;
		for (String id : Families.houses().keySet())
			Codex.add(new Codex.Entry(page(id), CAT, order++, FamilyText.houseKey(id), Codex.P + "family." + id).viaNote(Codex.MET).viaNote(Codex.UNDERSTOOD));
	}

	/** The Codex id of a house's page. */
	static String page(String house) { return "family." + house; }
}
