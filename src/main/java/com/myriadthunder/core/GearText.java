package com.myriadthunder.core;

/** 2.4.29: the text of the equipment page, spiritual gear and Light Streak. */
public final class GearText {
	private GearText() {}

	public static final String P = Lang.NS + "gear.", S = Lang.NS + "streak.";

	static void init() {
		Lang.def(P + "title", "Equipment");
		Lang.def(P + "tab", "Gear");
		for (String[] k : new String[][]{{"head", "Head"}, {"body", "Body"}, {"legs", "Legs"}, {"feet", "Feet"}, {"ring", "Ring"}, {"pendant", "Pendant"}, {"belt", "Belt"}, {"soul", "Soul artifact"}, {"charge", "Charging"}, {"look", "Look"}, {"storage", "Storage"}})
			Lang.def(P + "slot." + k[0], k[1]);
		Lang.def(P + "qi", "Qi %s / %s");
		Lang.def(P + "empty", "Out of qi: it gives nothing until charged. Meditate with it worn, or in the charging slot.");
		Lang.def(P + "intro", "Spiritual gear is worn here, beside your armour. Each piece works while its qi lasts; meditate to charge what you wear, faster in the charging slot.");
		Lang.def(P + "open", "Open the equipment page");
		Lang.def(P + "look", "Look: a sect robe here is drawn in place of the robe you wear (your rank and sect stay those of the worn robe).");
		Lang.def(P + "worn", "Worn: armour turns %s of a blow, the reserve fills %s faster, ailments %s shorter, %s extra health.");

		Lang.def(Lang.NS + "mining.line", "Your body digs x%s as fast (it quickens with each realm).");
		// 2.4.32: spiritual storage
		Lang.def(Lang.NS + "storage.title", "Spiritual storage");
		Lang.def(Lang.NS + "storage.places", "%s places");
		Lang.def(Lang.NS + "storage.page", "Page %s of %s");
		Lang.def(Lang.NS + "storage.none", "You carry no spiritual storage. Wear a qiankun pouch or a spatial ring in the storage slot of the equipment page.");
		Lang.def(Lang.NS + "storage.over", "Some places hold things but are closed: a smaller pouch or ring is worn. You can take them out, not put more in.");
		Lang.def(Lang.NS + "storage.intro", "What you store is kept with you, bound to your soul, and stays with you when you die. The pouch or ring in the storage slot opens places: a qiankun pouch 27, a spatial ring 54, a sumeru ring 108. A martial body carries 9 of its own. Press O to open it.");
		Lang.def(Lang.NS + "storage.open", "Open spiritual storage");
		Lang.def(Lang.NS + "storage.nest", "A pouch or ring cannot hold another.");

		Lang.def(S + "head", "Light Streak");
		Lang.def(S + "intro", "Your body can become a streak of light and cross the land at %s blocks a second, on its own. It spends %s qi a hundred blocks. Choose a place you have recorded, or give coordinates.");
		Lang.def(S + "locked", "From Nascent Soul your body can become a streak of light and cross the land on its own.");
		Lang.def(S + "places", "Choose a place");
		Lang.def(S + "coords", "Coordinates");
		Lang.def(S + "title", "Light Streak");
		Lang.def(S + "choose", "Where shall the light carry you?");
		Lang.def(S + "line", "%s (%s), %s blocks");
		Lang.def(S + "go", "Streak");
		Lang.def(S + "x", "East (x)");
		Lang.def(S + "z", "South (z)");
		Lang.def(S + "start", "You become a streak of light. %s blocks to go.");
		Lang.def(S + "arrive", "The light sets you down.");
		Lang.def(S + "stopped", "The streak breaks: %s");
		Lang.def(S + "why.hit", "you were struck.");
		Lang.def(S + "why.qi", "your qi ran dry.");
		Lang.def(S + "why.world", "you can only streak in the overworld.");
		Lang.def(S + "why.far", "that is too far (at most %s blocks).");
		Lang.def(S + "why.near", "that is too near to streak.");
		Lang.def(S + "why.realm", "your body cannot become light before Nascent Soul.");
		Lang.def(S + "why.qi_short", "you need %s qi for that distance.");
		Lang.def(S + "why.busy", "you cannot streak now.");
		Lang.def(S + "why.sky", "you need open sky above you to become light.");
		Lang.def(S + "why.cancel", "you let it go.");
	}
}
