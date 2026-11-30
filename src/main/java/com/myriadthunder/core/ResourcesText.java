package com.myriadthunder.core;

/** The lines of a sect's resources (2.4.15): the ledger, the shelf, raids and the missions of the fields, beasts and vein. */
public final class ResourcesText {
	private ResourcesText() {}

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "res.raided", "Raiders of the %s were not driven from our gate: they got through to our fields and struck the spirit vein (%s%% whole). Hold the gate, and mend the vein.");
		Lang.def(P + "res.season.line", "Season: %s");
		Lang.def(P + "res.line", "%s: %s in store (+%s a day)");
		Lang.def(P + "res.unripe", "Not ripe yet.");
		Lang.def(P + "res.nofood", "The beast sniffs your empty hand. Bring spirit herbs or wheat.");
		Lang.def(P + "res.full", "This one has eaten. Try another.");
		Lang.def(P + "res.done", "The work is done. Hand the mission in at the pavilion.");
		Lang.def(P + "res.progress", "%s of %s");
		Lang.def(P + "res.mended", "The vein drinks your qi and runs stronger (%s%% whole). Hand the mission in at the pavilion.");
		Lang.def(P + "res.mending", "You pour qi into the vein: %s of %s seconds");
		Lang.def(P + "res.shelf", "Herbs, beast cores and crystals are what the sect's fields, beasts and vein have made: the more they make, the fuller the shelf.");
		Lang.def(P + "res.goods.line", "%s: %s contribution (%s in store)");
		Lang.def(P + "res.mission.tend", "Tend the fields (+%s)");
		Lang.def(P + "res.mission.feed", "Feed the beasts (+%s)");
		Lang.def(P + "res.mission.mend", "Mend the spirit vein (+%s)");
		Lang.def(P + "res.mission.tend.tip", "Harvest %s ripe crops in the sect's farms and herb gardens: right-click them. Each one fills the stores.");
		Lang.def(P + "res.mission.feed.tip", "Feed %s of the sect's beasts with spirit herbs or wheat: right-click them with it in hand.");
		Lang.def(P + "res.mission.mend.tip", "Sit in the vein rooms for %s seconds and pour your qi into the vein. The mission opens the rooms to you.");
		Lang.def(P + "res.head", "The sect's stores:");
		Lang.def(P + "res.ground.line", "Tempering ground: %s%% whole");
		Lang.def(P + "res.vein.line", "Spirit vein: %s%% whole");
		Lang.def(P + "res.season.spring", "spring");
		Lang.def(P + "res.season.summer", "summer");
		Lang.def(P + "res.season.autumn", "autumn");
		Lang.def(P + "res.season.winter", "winter");
		Lang.def(P + "res.key.herbs", "Spirit herbs (bundles of 8)");
		Lang.def(P + "res.key.rareherbs", "Rare spirit herbs (bundles of 4)");
		Lang.def(P + "res.key.cores", "Beast cores (pairs)");
		Lang.def(P + "res.key.lowcrystals", "Low-grade qi crystals (bundles of 8)");
		Lang.def(P + "res.key.medcrystals", "Medium-grade qi crystals (pairs)");
	}
}
