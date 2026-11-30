package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything one player's cultivator carries: the mod's equivalent of the game's state object S.
 * Plain fields so it serialises to JSON with Gson; the save version lets later releases migrate it.
 */
public final class Cultivator {
	public static final int SAVE_VERSION = 4;
	public int v = SAVE_VERSION;
	/** 2.5.1.8 (review M2): the saved text when it could not be read; written back unchanged instead of this cultivator. Not saved. */
	public transient String unread;

	/* creation */
	public boolean created;
	public String path = "DUAL";
	public List<String> root = new ArrayList<>();
	public int rerolls = 3;
	public String name = "";

	/* cultivation ladder */
	public int r, j;
	public double qi;
	public double temper;          // circulation tempering of the step you stand on (0..1)
	public double fp;              // foundation points: the sum of every sealed step's quality
	// 2.4.30 Formations II: tribulations faced in a row with an array's help; today's sacrifices (game day, count, minutes drawn)
	public int tribAided;
	public long sacDay = -1;
	public int sacCount;
	public double sacDrawn;
	public int sealed;             // steps sealed
	public double avgAtCore = -1, avgAtSoul = -1;
	public int core = -1, soul = -1;
	public double circ = Data.CIRC_MAX;
	public boolean autoAdvance = true, onlyFlawless = true;

	/* attributes */
	public int[] attrs = new int[Data.Attr.values().length];
	public int freePts;
	public double rootGrowth;      // fractional root growth carried between steps
	public Map<String, Integer> attrPills = new HashMap<>(); // "str_3" -> eaten

	/* martial ladder */
	public int ms;                 // martial stage index: realm * 3 + stage
	public double mxp;
	public double lectureLeft;                   // a whole lecture heard (2.4.12): seconds of faster insight left
	public long grandDay = -1;                   // the grand tournament entered (2.4.14): its day, bouts won, and whether beaten
	public int grandWins;
	public boolean grandOut;
	public boolean grandWaiver;                  // 2.4.16: an unaffiliated grand champion may skip one sect's entry test
	public boolean peakKnown;                    // 2.4.16: the player has found the grand tournament's peak, or been told the way
	public int sectWins; public boolean sectOut;    // the sect tournament today: bouts won, beaten (2.4.16)
	public long tourneyDay = -1;                 // the day of the last sect tournament entered (2.4.12)
	public double epiphanyLeft, epiphanyRoll;   // sudden enlightenment (2.4.12): seconds left, seconds towards the next roll
	public double mtemper;         // tempering of the stage you stand on (0..1)
	public double tq;              // tempering quality: the martial foundation
	public int msealed;
	public double avgAtSea = -1, avgAtMSoul = -1;
	public int sea = -1, msoul = -1;
	public boolean ascendReady;    // Limitless Peak with full experience: the final duel waits
	public int duelPending;        // martial realm whose Heart-Demon Duel waits (0: none)
	public int mPill = -1;         // grade of the martial pill already swallowed for the next gate
	public boolean waitingPill;
	/** Qi and martial experience gained since the bot last looked (not saved). */
	public transient double gainQi, gainM;
	public transient double bathBoost = 1;
	public transient double gearRegen;   // 2.4.29: how much faster the worn rings fill the ability reserve (core/Gear)   // 2.4.26: how much more the bath gives where you soak (a great bath with an infuser)

	/* insight, Laws and Intents */
	public double insight;
	public Map<String, Integer> laws = new LinkedHashMap<>();

	/* timers (seconds of active play) */
	public double breathCd, breathLeft;
	public double qiPillLeft, qiPillMult = 1;
	public double enlPillLeft, enlPillMult = 1;
	public double injuryLeft;
	public double meditate;        // seconds spent still in meditation, for the bonus
	public List<Double> wards = new ArrayList<>();
	public double lessons;         // tribulation and duel lessons: +10% resistance each, up to 40%

	/* Taiji */
	public double taiji;

	/* age */
	public double age = Data.AGE_START;
	public double lifePills;       // years from Longevity Pills
	public Map<String, Integer> lifePillCount = new HashMap<>();

	/* sect */
	public String sect;
	public String robeSide;   // 2.5.1.9: an Eight Trigrams Hall disciple's robe, "yin" or "yang" (chosen at the registrar); null before the choice
	public int rank;
	public double merit, meritEarned;
	public List<String> canons = new ArrayList<>(List.of("c0"));
	public String canon = "c0";
	public int tokens;             // sect vault tokens
	public double tokenAge = -1;   // your age when the last elder's token was given
	public double leaderAge = -1;  // your age when you became sect leader
	public Mission mission;        // the sect mission you hold, if any
	public Map<String, Double> elderFavour = new HashMap<>();   // 2.4.17: favour with each elder for their tasks, by "<sect>#<roster id>"
	public Map<String, String> chains = new HashMap<>();         // 2.4.17: a run of tasks under way, by giver: the kinds in order
	public Map<String, Long> askedDay = new HashMap<>();        // 2.4.17: the clock day a master or elder last gave a personal task
	public Map<String, Double> rep = new HashMap<>(); // standing with each sect
	public Map<String, Double> village = new HashMap<>();   // 2.4.48: what each outskirt village thinks of you, by village site id (core/Villages)
	public List<String> known = new ArrayList<>();    // sects whose gates you have found
	public String hermit;                        // 2.4.34: the hermitage (site id) whose master you follow, or null
	public Map<String, Integer> stories = new HashMap<>();   // 2.4.37: story id -> progress bits (core/Stories)
	public int offences;                         // 2.4.36: offences on the sect's record (before quiet days forgive them)
	public long offenceDay = -1;                 // 2.4.36: the game day of the last
	public java.util.Map<String, Long> banned = new java.util.HashMap<>();   // 2.4.36: sect -> the game day its ban on you ends
	public int haunt;                            // 2.4.39: souls that follow you (Soul Devour)
	public long hauntDay;                        // 2.4.39: the game day one last faded
	public int wood;                             // 2.4.40: grains of heartwood in you (Heartwood Graft)
	public long woodDay;                         // 2.4.40: the game day one last faded
	public long numbUntil;                       // 2.4.41: game tick until which you feel nothing (Absolute Zero Heart)
	public String forgot;                        // 2.4.41: the art the spring took for a while (Spring's Embrace), or null
	public long forgotUntil;                     // 2.4.41: game tick it comes back
	public int debt;                             // 2.4.41: blood debts owed (Crimson Eclipse): less max health
	public long debtDay;                         // 2.4.41: the game day one last faded
	public int scars;                            // 2.4.43: rebirth scars (Nirvana Rebirth): less max health
	public long scarDay;                         // 2.4.43: the game day the scars last faded
	public java.util.Map<String, Long> artDay = new java.util.HashMap<>();   // 2.4.39: story art -> the game day it was last used (the arts that wait days)
	public long trialFail = -1;                  // 2.4.35: the game day a promotion trial was last failed
	public long hermitDay = -1;                  // 2.4.34: the game day of your last lesson there
	public List<String> graves = new ArrayList<>();   // 2.4.34: the inheritance graves whose will you have received
	public List<String> places = new ArrayList<>();   // 2.4.18: towns, cities, families and the peak found (site ids), for the journal
	public boolean journalGiven;                      // 2.4.18: the first token's journal has been given
	/** 2.5.0.0: the Codex. Entry id -> state (1 to 4) plus 16 while unread; "ui." ids are the screens' own memory (core/Codex, core/Disclosure). Kept through rebirth. */
	public Map<String, Integer> codex = new LinkedHashMap<>();
	/** 2.5.0.0: the player's own line on an entry (core/Codex.setLine), by entry id; "_journal" is the free page. Kept through rebirth. */
	public Map<String, String> notes = new LinkedHashMap<>();
	/** 2.5.1.7: the family-tree people you have met, house -> URL-safe base64 of a bitset by person number (core/FamilyMet). Null until the first meeting; no initialiser and never normalised, so an old save gains no key (D-G3). Kept through rebirth. */
	public Map<String, String> met;
	public double blessLeft, blessCd; // the ancestors' blessing from a sect shrine
	public int pagoda;             // highest trial pagoda floor cleared
	public int cliffWill;          // Will tempered on the punishment cliff in this life
	public boolean inherited;      // a weapon from the sword cemetery has chosen you
	public double chained;         // seconds of punishment left on the cliff

	/* the qi around you */
	public double restField = 1;   // the density where you last sat down, used while you are away
	public double bathLeft, bathMult = 1; // herbal bath: seconds of soaking left, and its strength
	public boolean flightTold;     // the game has told you that you can fly
	public boolean flightFreeTold; // 2.4.58: and that flying costs nothing now

	/* alchemy */
	public int alchLvl = 1;
	public double alchXp;
	public List<Brew> furnace = new ArrayList<>();
	public List<Brew> done = new ArrayList<>();

	/* regions and masters */
	public int regions = 1;        // highest region tier unlocked
	public int[] masterLosses = new int[11];
	public int[] masterWins = new int[11];
	public int killsSinceWin = Data.MASTER_HEAL_KILLS;

	/* lives and karma */
	public int lives = 1;
	public int bestRealm, bestMartial;
	public List<String> chronicle = new ArrayList<>();

	/* bookkeeping */
	public double playSec, offlineSec;
	public long lastSeen;
	public int kills;
	public boolean ascended;
	public int brewed;

	/* v6 (save version 3): methods, abilities and the cultivator's own timed effects */
	public Meth methods = new Meth();
	public Abil abil = new Abil();
	/** The cultivator's own effects with seconds left: buffs from abilities (dmg, spd, dr, ...) and wards. */
	public Map<String, Double> status = new HashMap<>();

	/* v6 (save version 4): the body and the pressure points */
	public String phys;               // physique id (Physiques), rolled beside the root
	public boolean physDormant;       // an Unknown body, still asleep
	public double physPurity;         // purity points (purity 1 to 5 by Physiques.PURITY_AT)
	public int physFree;              // free rolls of the body banked (a v5 cultivator keeps one)
	public boolean physBonusReroll;   // the Ordinary Body's extra reroll was given
	/* 2.4.54: the way into a sect (Entry) */
	public int entry;                 // 0 a life begun before 2.4.54, 1 root not yet measured, 2 measured
	public long dutyDay = -1;          // 2.4.56: the day of the duty below, its seconds done, and whether it was done
	public int dutySecs;
	public boolean dutyDone;
	public String chores;             // the sect whose menial work is in hand (a poor reading)
	public int choreSecs;             // seconds of that work done
	public long retakeAt;             // game time before which a failed assessment may not be taken again
	public int[] points = new int[12]; // pressure points opened in each of the 12 regions (6 minor, then 3 vital)
	public int strikeRegion = -1;     // the region the point strike key aims at

	// ---- v6 wave 3: sect life
	public double mealLeft, mealCd, mealMult = 1; // a meal in a dining hall: seconds left, until the next, and its strength
	public double lessonLeft, lessonMult = 1;     // a lesson at the training ground (SectLessons): seconds left, and its boost
	public String lessonBy;                       // who gives it
	public String master;             // personal master: "<sect>#<roster id>", or null
	public String masterName, masterKind, masterMethod;
	public int masterRank;
	public long masterFreeDay = -1;   // 2.4.13: the day a cultivator who left a master may choose another
	public long stipendDay = -1;      // 2.4.13: the day the master's next stipend falls due
	public double favour;             // the master's favour (Halls.FAVOUR_TEACH: a method is taught)
	// ---- v6 wave 3: realm jumping
	public int willAura;              // Will-Aura levels from wins one realm up (Combat.WILL_AURA each)
	public int jumps;                 // fights won one realm up
	public int killsAbove;            // foes defeated above your realm (Blood Moon Cult entry)
	public double noSectSec;          // seconds without a sect since you last left one (Wandering Wind entry)
	public double renown;             // 2.4.60: a rogue's name on the roads, earned as a disciple earns contribution; buys canons in towns
	public double taijiHeldSec;       // seconds the Taiji balance has been held without a break (Taiji Sword Palace)
	public boolean unorthodox;        // has joined an unorthodox sect: open sects grant 20% less merit
	public List<String> left = new ArrayList<>();       // sects you have left
	public List<String> betrayals = new ArrayList<>();  // Betrayal marks: sects you abandoned for their rival
	public List<String> treasures = new ArrayList<>();
	// sect mechanics (release 2.4.5)
	public int stormKills, stormCharges;  // Storm Charge: every 10 kills a free Thunder Wrath (up to 3 held)
	public double bloodDebt;              // Blood Debt: +0.01% attack a kill, up to +50%
	public int sectBrews;                 // Pill Fire: every 5th brew comes out one grade finer
	public double gardenSec;              // Spirit Garden: a herb every 20 minutes, played or away
	public double trialCd;                // Body Trials: an hour between trials
	public boolean deathRefused, rebirthUsed, dragonBlood; // Evergreen and Phoenix (once a life), Dragon Blood (once) // sect treasures earned (each wakes only in its own sect)
	public int heavenDefying;         // Heaven-Defying encounters met

	public static final class Meth {
		public String main;
		public List<String> aux = new ArrayList<>();
		public Map<String, Known> known = new LinkedHashMap<>();
		/** Fragments of methods held by region masters, by method id. */
		public Map<String, Integer> frags = new HashMap<>();
		/** Seconds of Reversed Meridians left after switching the main method. */
		public double revLeft;
	}

	public static final class Known {
		public int layer = 1;
		public double xp;
		/** Raised one grade by Comprehension. */
		public boolean up;
	}

	public static final class Abil {
		/** Ability ids in slots 1 to 6 (null: empty). */
		public List<String> slots = new ArrayList<>();
		public List<String> known = new ArrayList<>();
		public Map<String, Integer> mastery = new HashMap<>();
		/** Casts towards the next mastery level. */
		public Map<String, Integer> uses = new HashMap<>();
		/** The qi reserve abilities draw on, 0 to 1 of its maximum. */
		public double reserve = 1;
		/** Casts in total, for the chronicle and the bot. */
		public int casts;
	}

	public static final class Mission {
		public String kind, sect;
		public String target;   // 2.4.14: the sect a war or spy mission is against
		public int tier, need, have;
		public double reward;
		// 2.4.17: the board and personal tasks. An older mission has none of these and keeps no time.
		public int posting = -1, band, text;   // its place on the board that day, its rank band, its wording
		public long day = -1, due = -1;        // the clock day it was taken and the last day to do it in (-1: no limit)
		public String giver, giverName;        // a personal task: "<sect>#<roster id>" of the master or elder, and their title
		public int chain, step;                // a chain's length and this step (from 0); 0 when not a chain
		public String place, name;             // the site (escort: town, letter: sect home) or the named beast's name
		public int x, z;                       // where it leads: the beast's ground, the town's middle
		public boolean met;                    // escort: the ambush has come; guard: the night's beasts have come
	}

	public static final class Brew {
		public String recipe;
		public double left, total;
		public Brew() {}
		public Brew(String recipe, double total) { this.recipe = recipe; this.left = total; this.total = total; }
	}

	public Data.Path path() {
		Data.Path p = Data.Path.byName(path);
		return p == null ? Data.Path.DUAL : p;
	}

	public List<Data.Element> rootEls() {
		List<Data.Element> out = new ArrayList<>();
		for (String s : root) { Data.Element e = Data.Element.byName(s); if (e != null) out.add(e); }
		return out;
	}

	/** 2.5.1.7: whether the root holds this element, as rootEls().contains(e) answers, but making nothing (asked on every blow by Traits). */
	public boolean hasRoot(Data.Element e) {
		if (e == null || root == null) return false;
		for (int i = 0, n = root.size(); i < n; i++) if (Data.Element.byName(root.get(i)) == e) return true;
		return false;
	}

	public int martialRealm() { return Math.min(Data.M_MAX, ms / 3); }
	public int martialStage() { return ms % 3; }
	public int stepK() { return Data.kOf(r, Math.min(j, Data.REALMS[r].n() - 1)); }
	public int attr(Data.Attr a) { return attrs[a.ordinal()]; }
}
