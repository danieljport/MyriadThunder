package com.myriadthunder.core;

/** The words of the villages on a sect's outskirts (2.4.48). */
public final class VillageText {
	private VillageText() {}

	public static final String P = Lang.NS + "village.";

	public static void init() {
		Lang.def(P + "greet.open", "\"Welcome. The sect keeps this road safe, and we keep its fields. What can we do for you?\"");
		Lang.def(P + "greet.wary", "\"You are passing through, I think. Ask what you need, and then go on.\"");
		Lang.def(P + "greet.shut", "\"State your business. We do not keep strangers here after dusk.\"");
		Lang.def(P + "greet.cold", "\"We remember you. There is nothing here for you.\"");
		Lang.def(P + "greet.warm", "\"Our friend is back. Sit, sit. The children have been asking after you.\"");
		Lang.def(P + "opt.lore", "Ask about the village");
		Lang.def(P + "opt.mind", "Ask what the village thinks of you");
		Lang.def(P + "mind.0", "\"Nobody here will open a door to you.\"");
		Lang.def(P + "mind.1", "\"People here are wary of you. Give them time.\"");
		Lang.def(P + "mind.2", "\"Nobody here knows much about you yet.\"");
		Lang.def(P + "mind.3", "\"People speak well of you here.\"");
		Lang.def(P + "mind.4", "\"You are one of ours now, as far as this village is concerned.\"");
		Lang.def(P + "mind.link", "What this village thinks of you reaches the %s as well.");
		Lang.def(P + "refuse", "\"We have nothing for you. Please go.\"");
		Lang.def(P + "inn.hello", "\"A bed, a meal, or the news from the sect?\"");
		Lang.def(P + "inn.meal", "A hot meal: 1 emerald");
		Lang.def(P + "inn.room", "A room for the night: 3 emeralds");
		Lang.def(P + "inn.room.tip", "Restores your health and leaves you well rested.");
		Lang.def(P + "inn.slept", "You sleep soundly in a village bed.");
		Lang.def(P + "inn.news", "Ask for the news");
		Lang.def(P + "healer.hello", "\"Sit where the light is good and let me look at you.\"");
		Lang.def(P + "healer.heal", "Have your wounds seen to: 2 emeralds");
		Lang.def(P + "healer.heal.tip", "Restores your health and draws out poison, sickness and weakness.");
		Lang.def(P + "healer.done", "The healer's needles and a bitter tea leave you whole again.");
		Lang.def(P + "liaison.hello", "\"I keep the word of the %s in this village. The sect lies %s, about %s blocks.\"");
		Lang.def(P + "liaison.own", "\"Senior, the village is in good order. Nothing to report.\"");
		Lang.def(P + "watcher.out", "\"Outsiders keep to the lodge. Say your business, and say it quietly.\"");
		Lang.def(P + "watcher.own", "\"Go in. Nobody saw you come.\"");
		Lang.def(P + "host.hello", "\"Sit. You will be fed, and then you will go on.\"");
		Lang.def(P + "host.meal", "Take the bowl you are offered");
		Lang.def(P + "host.fed", "Plain rice and greens. It is enough.");
		Lang.def(P + "host.again", "\"You ate here today already.\"");
		Lang.def(P + "lore.thunder", "Tidy square villages along the Oath Road, a copper rod on the highest roof and a notice board of the Peak's verdicts. Small oaths are sworn at the village rod, and a visiting Warden settles disputes. Villagers love the Peak in storm season and resent its lectures the rest of the year.");
		Lang.def(P + "lore.sword", "Straight rows of identical houses, with a drill ground at the edge. Children are drilled by retired disciples. There is a strict curfew, fines for brawling, and a village militia wearing sash colours.");
		Lang.def(P + "lore.frost", "Deep-roofed stone houses, quiet lanes, no flags. Villagers speak softly and bury their dead on the sect's cold slopes, because they say the dead sleep easier there. Herbs are traded for silence.");
		Lang.def(P + "lore.verdant", "Herb gardens at every door, no walls, and a free ward house on the green. Villagers take in the sick for pay in kind, a stranger is always fed, and grudges are forgotten quickly, like the sect's own.");
		Lang.def(P + "lore.ironmountain", "Stout low houses of stone and clay beside quarry waste heaps, with loud inns. Working people, and the brawls are friendly. Village strongmen haul stone for the hall. They mock scholars and trust the sect.");
		Lang.def(P + "lore.tigercrane", "Scattered farmsteads round a small dojo yard. The strongman of each village once trained here. Masters bow to children, and promising children go to the dojo for a first year.");
		Lang.def(P + "lore.poison", "Fenced herb patches, warning signs painted on gates, jars of antidote on the sills. Villagers sell clean water and antidotes and accept the Valley as owner of the fen. They are wary of strangers who ask for doses.");
		Lang.def(P + "lore.soul", "Shuttered houses, a lantern on every door, the names of the dead on a wall. They will not say the Hall's name after dark. The bereaved come at night by the Spirit Way with a dead person's belongings. Outsiders are watched.");
		Lang.def(P + "lore.wind", "A camp of carts and tents at one of the seven stops, with a merchants' inn. Honest, generous with food, and wary of sects who find the Brotherhood unaccountable. The camps move with the seasons.");
		Lang.def(P + "lore.vajra", "Modest hill farms at the crater's foot, saffron cloth on the washing lines. Villagers know almost nothing. Golden-robed monks carry the heaviest sheaves at harvest and vanish before payment. A sheaf is left at the roadside shrine unpaid.");
		Lang.def(P + "lore.bagua", "A record house in every village, where villagers keep ledgers of births, weather and visitors. They tell no one the pattern.");
		Lang.def(P + "lore.evergreen", "Orchard hamlets with no fences, houses under old trees. Very old residents who do not remember the date. A visitor who stays a night may find a day or a week has passed.");
		Lang.def(P + "lore.starpalace", "Night markets under the open sky. Villagers sleep in shifts like the disciples and look up whenever they leave a room. They sell lamp oil, lenses and silence.");
		Lang.def(P + "lore.taijisword", "A village split by a stream, white houses on one side, dark on the other. Scrupulously fair, and distrusted by everyone. Each side sends a representative to settle disputes.");
		Lang.def(P + "lore.furnace", "Brick houses with a public furnace and herb-drying racks. Honest measure in trade, miners' stalls, and a healer who trained in the Valley. They talk about pills the way other villages talk about weather.");
		Lang.def(P + "lore.cauldron", "A tidy village with a pill dispensary open one day a month. Free medicine is accepted and no one asks where it comes from. Some children \"selected for study\" do not come home.");
		Lang.def(P + "lore.phoenix", "A rebuilt village with a burned house kept standing on purpose. Slow to trust the empire. They hold fire festivals and teach children to walk past flames. Strangers who mention the siege get silence.");
		Lang.def(P + "lore.bloodmoon", "An ordinary poor village, no banner, a faint red mark on some doors. Villagers left in peace do not know why. They are silent about armed strangers who come in pairs, and they mislead outside hunters.");
		Lang.def(P + "lore.dragon", "A fishing village with a tide gauge and sea-green nets. They tell of tides on no moon's schedule. They sell little and have no friends, like the palace.");
	}
}
