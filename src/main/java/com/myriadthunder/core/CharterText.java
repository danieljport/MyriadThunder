package com.myriadthunder.core;

/**
 * 2.5.1.7: the words of the Charter Courts (myriadthunder.charter.*) and the wing's name (myriadthunder.palace.wing), by
 * Lang.def (design 2.2, D-C6, D-C7). The greetings, the Pillars' news, the rest line and the refusals are Haiku's court text
 * (handoff haiku-2517-courts.json), two greetings to the unorthodox made general (they named one sect where any may stand);
 * the spoken lines are quoted as every talk line is. Pure: the world reads it through world.CharterCourts.
 */
public final class CharterText {
	private CharterText() {}

	public static final String P = Lang.NS + "charter.";
	/** The kinds of visitor an envoy greets by: the Pillar's own disciple, another Pillar's, an unorthodox sect's, and anyone else. */
	public static final String[] KINDS = {"own", "pillar", "unorthodox", "unsected"};
	/** How many lines of news each Pillar has (one a day, in turn). */
	public static final int NEWS = 4;
	/** The Pillars, in the data's order (world.TownWards.PILLARS draws them in this order). */
	static final String[] PILLARS = {"thunder", "sword", "furnace", "verdant", "frost", "ironmountain"};
	static final String[] COURTS = {"The Oath Court", "The Court of Arms", "The Dispensary Court", "The Spring House", "The Quiet Court", "The Bearers' Yard"};
	/** For each Pillar in order: its four greetings (KINDS order), then its four lines of news. */
	static final String[][] TEXT = {
		{"\"Good, you are of the Peak, so you will not waste my time. Speak your oath plainly and the rod will hear it.\"", "\"You are a disciple of another Pillar, and the Oath Court will witness your words as it witnesses anyone's. Keep your oaths true and we shall get on.\"", "\"You bear the marks of an unorthodox house, and the Oath Court owes you no courtesy, only a witness. State your business and keep your hands still.\"", "\"You carry no sect's name, so the Oath Court will treat you as any other witness. The rod will hear whether you lie.\""},
		{"\"The rod did not hum at a magistrate's oath this week, and the Peak has sent no word about why.\"", "\"The Peak will hold a storm trial at the turn of the season, and every Warden must sit through the reading.\"", "\"A Warden has been reproved for refusing to pass sentence on a Blood Moon captive, and the Peak will not say more.\"", "\"The Oath Court has lodged a complaint with the Censorate about a trade licence granted in haste.\""},
		{"\"Report your number and your line, disciple of the Pavilion. The court is inspected at the hour, and you are not late.\"", "\"A Pillar's disciple in the Court of Arms. You are welcome so long as your blade stays sheathed within these walls.\"", "\"You wear the colours of an unorthodox house. Lay your weapon on the rack before you cross the gate, and state your business.\"", "\"A sword without a sect is a sword without a law. Keep to the court's rules and you will leave as you came in.\""},
		{"\"The Law Hall has ordered a new roster of every blade in the Sword Forest, and the count is being checked twice.\"", "\"A line of drill disciples will march the ridge road at dawn for a month, and the court asks travellers to yield the way.\"", "\"An accusation has gone out under a seal, and the Law Hall will not discuss it until the answer comes back.\"", "\"The Court of Arms has protested to the Thunder Peak over a sentence read without a witness present.\""},
		{"\"Welcome to the Dispensary, disciple of the Valley. Tell me what you need, and I will tell you honestly what it costs.\"", "\"A Pillar's disciple at the Dispensary Court. The fire is hot and the stock is fair, so pay in full and take a pill that works.\"", "\"I know an unorthodox sign when I see one on a sleeve. Such houses buy nothing in this court, so state your business and keep your hands in sight.\"", "\"No sect, no discount, but this Dispensary sells honest pills to anyone who can pay. What do you need?\""},
		{"\"The great furnace in the inner court will be tended through the night this week, and the watch is open to any disciple who asks.\"", "\"A caravan of common pills leaves for the poor wards at the new moon, sold at cost and not a copper more.\"", "\"A batch of pills sold to a town last season was found spoiled, and the Valley is buying every crate back at its own cost.\"", "\"The Hall of Sects has been asked to register a recipe the Valley insists is its own, and the elders are not pleased.\""},
		{"\"Come in, child of the spring. Your bed is waiting, and you look as if you have walked far, so sit and drink.\"", "\"You are welcome at the Spring House, friend of another Pillar. Whatever ails you, the spring will not ask where you come from.\"", "\"The spring heals all who come to its door, but I will watch you while you drink. Tell me what you need, and keep it plain.\"", "\"You belong to no sect, and that is no bar to the spring. Sit by the bed, and tell me where it hurts.\""},
		{"\"The Spirit Garden has had a wet spring, and every bed is in flower, though the Gardeners are puzzled why.\"", "\"The open wards are full of travellers from the north road, and the common table is set for anyone who arrives hungry.\"", "\"A Gardener has asked after a disciple who left the sect decades ago, and nobody has the heart to correct her.\"", "\"The Spring House has complained to the Hall of Sects that a licence was granted to a house with no healer in it.\""},
		{"\"Welcome, disciple of the palace. Sit and be still, and the Quiet Court will hear you once you have finished being hurried.\"", "\"Another Pillar, and we are not enemies here. Keep your voice low, and the court will keep its silence for you.\"", "\"You are unorthodox, and the court is quiet. Be still while I look at you, and state your business in few words.\"", "\"You carry no sect. The court asks only that you be still, and it will hear what you have to say.\""},
		{"\"The frozen lake sang in the night, and the Winters say it is only ice settling, though nobody slept well after.\"", "\"A vow of quiet was broken on a mission board, once, and the court is still deciding whether to answer it.\"", "\"A visiting disciple of another school was turned from the gate, and the court will not explain the refusal to anyone.\"", "\"The Quiet Court has been asked to calm a quarrel over the building queue, and has agreed with reluctance.\""},
		{"\"You're of the Hall, so you're family, and family eats first. Put your load down and tell me what you need.\"", "\"You're a Pillar's disciple and welcome in the Yard, provided you carry your share. Nobody here cares whose cloth you wear.\"", "\"Unorthodox colours in the Bearers' Yard. Keep your hands where I can see them, and state your business plainly.\"", "\"No sect's name on you, so you're a traveller of the road. Carry something heavy through this Yard and you'll get a meal.\""},
		{"\"A disciple lifted a corner of the mountain stone this morning, and the whole Yard came out to cheer.\"", "\"A Body Trial is set for the turn of the month, and the timed fights will be fought on the quarry floor.\"", "\"A wall in the library has been sealed off, and the Yard's masons will not say why.\"", "\"The Yard has complained to the Court of Arms about a levy of stone that came in late and short.\""}};

	public static String name(String sect) { return P + sect + ".name"; }
	public static String greet(String sect, String kind) { return P + sect + ".greet." + kind + ".0"; }
	public static String news(String sect, int k) { return P + sect + ".news." + k; }
	public static final String ENVOY = P + "title.envoy", GUARD = P + "title.guard", REST = P + "rest", BED = P + "bed.refused", CHEST = P + "chest.refused",
		GUARD_SAY = P + "guard.say", RUMOUR = P + "opt.rumour", AVENUE = P + "zone.avenue", WING = Lang.NS + "palace.wing";

	/** Defines the keys; called from Data.init. */
	public static void init() {
		for (int i = 0; i < PILLARS.length; i++) {
			String s = PILLARS[i];
			Lang.def(name(s), COURTS[i]);
			for (int k = 0; k < KINDS.length; k++) Lang.def(greet(s, KINDS[k]), TEXT[2 * i][k]);
			for (int k = 0; k < NEWS; k++) Lang.def(news(s, k), TEXT[2 * i + 1][k]);
		}
		Lang.def(ENVOY, "Envoy %1$s");
		Lang.def(GUARD, "Court Guard %1$s");
		Lang.def(REST, "\"Rest in the court's bed and keep your goods in its chest, for you are among your own here.\"");
		Lang.def(BED, "This bed is kept for disciples of the %1$s.");
		Lang.def(CHEST, "This chest is kept for disciples of the %1$s.");
		Lang.def(GUARD_SAY, "\"You stand at the gate of %1$s, the court of the %2$s in the capital. The envoy will hear you in the yard.\"");
		Lang.def(RUMOUR, "Ask about the sects nearby");
		Lang.def(AVENUE, "The Avenue of Seats");
		Lang.def(WING, "The Inner Court");
	}

	/** Every key the courts speak with, in the order init defines them. */
	public static java.util.List<String> keys() {
		java.util.List<String> out = new java.util.ArrayList<>();
		for (String s : PILLARS) {
			out.add(name(s));
			for (String k : KINDS) out.add(greet(s, k));
			for (int k = 0; k < NEWS; k++) out.add(news(s, k));
		}
		out.addAll(java.util.List.of(ENVOY, GUARD, REST, BED, CHEST, GUARD_SAY, RUMOUR, AVENUE, WING));
		return out;
	}

	/** Words that must not stand in British text (spot checks of the usual American spellings). */
	static final String[] AMERICAN = {"color", "honor", "favor", "armor", "center", "defense", "license ", "licensed by", "traveler", "gray", "neighbor", "labor", "harbor", "rumor", "vigor", "odor"};

	/** Run from coretest (through CapitalQueue.selfTest): every key defined, in British English, no dashes, no lone %, the frozen names as the plan draws them. */
	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		java.util.List<String> ks = keys();
		int missing = 0, dashes = 0, percent = 0, quotes = 0, american = 0;
		for (String k : ks) {
			if (!Lang.has(k)) { missing++; continue; }
			String v = Lang.en(k);
			if (v.indexOf('\u2014') >= 0 || v.indexOf('\u2013') >= 0) dashes++;
			if (v.replace("%%", "").replaceAll("%[0-9]+\\$s", "").replace("%s", "").indexOf('%') >= 0) percent++;
			if (v.chars().filter(c -> c == '"').count() % 2 != 0) quotes++;
			String low = v.toLowerCase();
			for (String a : AMERICAN) if (low.contains(a)) american++;
		}
		check.accept(missing == 0, "the courts' text: all " + ks.size() + " keys defined (" + missing + " missing)");
		check.accept(dashes == 0 && percent == 0 && quotes == 0 && american == 0, "the courts' text: no dash, no lone %, quotes paired, British spelling (" + dashes + ", " + percent + ", " + quotes + ", " + american + ")");
		check.accept(Lang.en(ENVOY).contains("%1$s") && Lang.en(GUARD).contains("%1$s") && Lang.en(BED).contains("%1$s") && Lang.en(CHEST).contains("%1$s") && Lang.en(GUARD_SAY).contains("%2$s"), "the courts' titles and refusals take their names");
		check.accept(java.util.Arrays.equals(PILLARS, com.myriadthunder.world.TownWards.PILLARS) && java.util.Arrays.equals(COURTS, com.myriadthunder.world.TownWards.COURTS), "the courts' text names the Pillars and courts the plan draws");
		check.accept(Lang.t(BED, "Azure Thunder Peak").equals("This bed is kept for disciples of the Azure Thunder Peak."), "the bed's refusal reads as D-C6 has it");
	}
}
