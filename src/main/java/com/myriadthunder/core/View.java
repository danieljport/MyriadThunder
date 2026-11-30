package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;

/**
 * What the client needs to draw the HUD and the screens: the cultivator plus the numbers the rules work out.
 * Built on the server and sent as JSON.
 */
public final class View {
	public Cultivator c;
	public boolean full;
	public double need, mNeed, qiRate, mRate, insRate, found, mTemper, lifespan, power;
	public double mcAttack, mcHealth, mcArmor, mcMove;
	public double crit, cdmg, dodge, dr, lr, spd, pen, ls, regen, loot, resonance;
	public double qiMult, mxpMult, insMult;
	public String phase, taijiBand, realm, step, martial, rootGrade;
	public String core, soul, sea, msoul, foundGrade, temperGrade;
	public boolean canBreak, lawsOpen, atLast, flight, nearFurnace, meditating;
	public String breakWhy, gate;
	public double gateVit = -1;
	public int circMax, furnaceSlots, regions;
	public String sectName, rankName, canonName;
	/* the qi around you */
	public double field = 1, bodyField = 1, matMult = 1;
	public String fieldPhase, veinText, zone;
	public boolean depleted;          // 2.4.22: veinless land
	public boolean flying, flightOpen, bathing, nearBath;
	public double treeYears;          // 2.5.1.8: world years since the family trees' ages were true (TreeAges)
	public boolean gearFound;         // 2.5.0.0: spiritual gear or a storage item is in the bag, worn or held
	public double flightCost;
	/** 2.4.29: Light Streak: open from Nascent Soul; its speed (blocks a second) and cost for a hundred blocks; in flight now. */
	public boolean streakOpen, streaking;
	public double streakSpeed, streakCost;
	/* your sect */
	public String promoteWhy, nextRank, missionText, sectWhere;
	public java.util.List<String> relations = new java.util.ArrayList<>(); // 2.4.14: the sect's standing with the others that are not neutral (encoded)
	public java.util.List<String> resources = new java.util.ArrayList<>(); // 2.4.15: the sect's stores and its vein (encoded)
	public String divination; // Eight Trigrams Hall: the next encounter (encoded), or null
	public boolean promoteDuel, missionDone, inSect;
	public int tokens;
	public List<String> places = new ArrayList<>();
	public List<RecipeV> recipes = new ArrayList<>();
	public List<LawV> laws = new ArrayList<>();
	public List<SectV> sects = new ArrayList<>();
	public List<CanonV> canons = new ArrayList<>();
	public String hint;
	/** 2.5.0.0: the advice is something that waits on the player (not the idle filler), so the compact HUD keeps it. */
	public boolean hintWait;
	public boolean inLibrary;
	/* v6: methods and abilities */
	public double tau, reserveMax;
	public int abilSlots, auxSlots;
	public List<String> rules = new ArrayList<>();

	/** A conversation, as the client shows it. */
	public static final class TalkV {
		public String title, sub;
		public String style;                 // 2.4.17: "board" for the mission board's pinned notes
		public List<String> lines = new ArrayList<>();
		public List<OptV> opts = new ArrayList<>();
	}

	public static final class OptV {
		public String label, tip;
		public boolean active;
		public int note = -1;                // 2.4.17: a posting pinned on the board, by its rank band (0 to 2); -1 for an answer
	}

	public static final class RecipeV {
		public String id, name, desc;
		public int tier, have; // have: 1 if every ingredient is in the bag
		public double chance, time;
		public String inputs;
	}

	public static final class LawV {
		public String id, name, han, tri, desc, fx, why;
		public int stars, tier;
		public double cost;
		public boolean martial;
	}

	public static final class SectV {
		public String id, name, han, perks, why, where, test, kind;
		public String mech, sig, entry; // encoded: the mechanic, the signature method and treasure, the sect's own entry condition (2.4.5)
		public boolean visible, joined, known;
	}

	public static final class CanonV {
		public String id, name, grade, side, why;
		public double qi, cost;
		public int floor;
		public boolean owned, active, sold;
	}
}
