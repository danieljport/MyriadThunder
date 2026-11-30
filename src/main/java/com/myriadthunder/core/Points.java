package com.myriadthunder.core;

import java.util.Set;

/**
 * The 108 pressure points (contents section 8, a proposal): 12 regions of 9 points, 6 minor then 3 vital (3x cost),
 * one region opening with each martial realm. Opened with martial experience. A full region gives its seal bonus
 * and a point strike against the same region on a foe; all 36 vital points give Hundred Points Unity.
 */
public final class Points {
	private Points() {}

	public static final int MINOR = 6, VITAL = 3, PER = MINOR + VITAL;
	/** A minor point costs this share of the martial experience the region's opening stage needs; a vital one three times as much. */
	public static final double COST = 0.05, VITAL_MULT = 3, VITAL_FX = 2, UNITY = 0.10;
	/** Point strikes: cooldown, reserve cost, damage as a share of attack, and how long a region stays sealed on a foe. */
	public static final double STRIKE_CD = 6, STRIKE_COST = 0.10, STRIKE_MULT = 1.0;
	/** What the strike effects do to a creature (the region texts say the same). */
	public static final double SLOW = 0.10, EXPOSED = 0.10, DISARM = 0.15, NUMB = 0.15, BIND = 0.10, DRAIN = 0.03, BREACH = 0.20, BLIND = 0.30, BOSS_STUN = 0.5;
	/** Reach of a point strike in blocks: it is a touch, not a throw. */
	public static final double REACH = 4.5;

	/**
	 * opens: the martial realm that unlocks it. minor: what each minor point gives (a vital point gives twice).
	 * seal: the bonus for all nine; sealRule: a named rule with it. strike: the effect id of a point strike there and
	 * its seconds.
	 */
	public record Region(String id, String name, String han, int opens, String vital, String vitalHan, Fx minor, Fx seal, String sealRule,
			String strike, double strikeSec, String minorText, String sealText, String strikeText) {
		public String key() { return Lang.NS + "points." + id; }
	}

	public static final Region[] REGIONS = {
		new Region("feet", "Feet", "足", 1, "Bubbling Spring", "湧泉", Fx.of("move", 0.004), Fx.of("dodge", 0.05), null, "slow", 5,
			"+0.4% speed", "+5% dodge", "Slows movement and attack speed 10%"),
		new Region("legs", "Legs", "腿", 2, "Leg Three Miles", "足三里", Fx.of("hp", 0.01), Fx.of("hp", 0.08), null, "stagger", 3,
			"+1% health", "+8% health", "Stagger"),
		new Region("hips", "Hips", "胯", 3, "Jumping Circle", "環跳", Fx.of("def", 0.005), Fx.of(), "kbimmune", "exposed", 5,
			"+0.5% defence", "Knockback immunity", "Lowers dodge 10% (a beast takes 10% more)"),
		new Region("hands", "Hands", "手", 4, "Joining Valley", "合谷", Fx.of("atk", 0.005), Fx.of("crit", 0.05), null, "disarm", 4,
			"+0.5% attack", "+5% critical chance", "Disarm: -15% attack for 4 s"),
		new Region("arms", "Arms", "臂", 5, "Inner Pass", "內關", Fx.of("spd", 0.004), Fx.of("spd", 0.06), null, "numb", 5,
			"+0.4% attack speed", "+6% attack speed", "-15% attack speed"),
		new Region("shoulders", "Shoulders", "肩", 6, "Shoulder Well", "肩井", Fx.of("def", 0.005), Fx.of("def", 0.08), null, "bind", 5,
			"+0.5% defence", "+8% defence", "Ability cooldowns +20% (a beast strikes 10% slower)"),
		new Region("abdomen", "Abdomen", "腹", 7, "Sea of Qi", "氣海", Fx.of("regen", 0.0002), Fx.of(), "injuryhalf", "drain", 5,
			"+0.02% health regeneration per second", "Halve injury time", "Drains 3% health per second"),
		new Region("back", "Back and spine", "背", 8, "Gate of Life", "命門", Fx.of("hp", 0.01), Fx.of("hp", 0.10, "lifeyears", 25), null, "breach", 5,
			"+1% health", "+10% health, +25 lifespan", "-20% defence (a beast takes 20% more)"),
		new Region("chest", "Chest", "胸", 9, "Chest Centre", "膻中", Fx.of("def", 0.005), Fx.of("dr", 0.10), null, "silence", 3,
			"+0.5% defence", "+10% damage reduction", "Silence: no abilities for 3 s (a beast loses its next blow)"),
		new Region("throat", "Throat and neck", "頸", 10, "Wind Pool", "風池", Fx.of("move", 0.004), Fx.of(), "pureneck", "paralyse", 1,
			"+0.4% speed", "Immune to Paralyse and Frost", "Paralyse for 1 s"),
		new Region("face", "Face and eyes", "面", 11, "Hall of Impression", "印堂", Fx.of("cdmg", 0.005), Fx.of("ins", 0.10), null, "blind", 4,
			"+0.5% critical damage", "+10% Comprehension", "Blind: 30% of attacks miss for 4 s"),
		new Region("crown", "Crown", "頂", 12, "Hundred Meetings", "百會", Fx.of("atk", 0.01, "hp", 0.01, "def", 0.01), Fx.of(), "duel15", "stun", 2,
			"+1% to all stats", "Heart-Demon Duels 15% easier", "Stun for 2 s (bosses: 0.5 s)"),
	};

	static void init() {
		String P = Lang.NS + "points.";
		for (int i = 0; i < Data.MARTIAL.length; i++) Lang.def(Lang.NS + "martial." + i, Data.MARTIAL[i].name());
		for (Region r : REGIONS) {
			Lang.def(r.key(), r.name());
			Lang.def(r.key() + ".vital", r.vital());
			Lang.def(r.key() + ".minor", r.minorText());
			Lang.def(r.key() + ".seal", r.sealText());
			Lang.def(r.key() + ".strike", r.strikeText());
		}
		Lang.def(P + "title", "Pressure points");
		Lang.def(P + "intro", "108 points in 12 regions. Open the 6 minor points of a region first, then its 3 vital points (each costs three times as much). A full region gives its seal bonus and a point strike there.");
		Lang.def(P + "region", "%s: %s of 9 open");
		Lang.def(P + "locked", "%s: opens at %s");
		Lang.def(P + "open", "Open");
		Lang.def(P + "open.tip", "Spend %s martial experience to open the next point.");
		Lang.def(P + "aim", "Aim");
		Lang.def(P + "aim.tip", "Point strikes (key J by default) hit this region.");
		Lang.def(P + "aimed", "Aimed");
		Lang.def(P + "unity", "Hundred Points Unity: +10% to every martial perk (all 36 vital points)");
		Lang.def(P + "unity.progress", "Vital points open: %s of 36");
		Lang.def(P + "opened", "You open a pressure point of the %s.");
		Lang.def(P + "sealed", "The %s are sealed: %s");
		Lang.def(P + "struck", "%s struck: %s");
		Lang.def(P + "dummy", "The dummy shows it: %s");
		Lang.def(P + "minor.line", "Each point: %s (a vital point gives twice as much)");
		Lang.def(P + "minor.word", "a minor point");
		Lang.def(Lang.NS + "sea.line", "Inner Force Sea: %s (grade %s of 6)");
		Lang.def(Lang.NS + "sea.title", "Inner Force Sea and Martial Soul");
		Lang.def(Lang.NS + "sea.none", "Your Inner Force Sea forms at the gate of Entering Heavens Beyond the Path; its grade follows your tempering.");
		Lang.def(Lang.NS + "msoul.line", "Martial Soul: %s (grade %s of 6)");
		Lang.def(Lang.NS + "msoul.none", "Your Martial Soul forms at the next great gate; its grade follows your tempering and your sea.");
		Lang.def("key.myriadthunder.point_strike", "Point strike");
		Lang.def(P + "none", "No region is aimed: open all nine points of one and choose it in the Martial tab.");
		Lang.def(P + "cooldown", "Point strike ready in %s s.");
		Lang.def(P + "key", "Point strike: %s");
		Lang.def(P + "vital.mark", "vital");
		Lang.def(P + "next", "Next: %s (%s martial experience)");
		Lang.def(P + "seal.preview", "Seal: %s");
		Lang.def(P + "strike.preview", "Strike: %s");
		Lang.def(Lang.NS + "why.points.aim", "Open all nine points of a region to strike there.");
		Lang.def(Lang.NS + "intent.spear", "Spear Intent: the first blow lands threefold.");
		Lang.def(Lang.NS + "intent.taiji", "Taiji Intent: the blow turns back on its sender.");
		Lang.def(Lang.NS + "intent.title", "Martial Intents");
		Lang.def(Lang.NS + "intent.sword", "Pierces: +15% armour penetration, and sword abilities cost 20% less reserve");
		Lang.def(Lang.NS + "intent.blade", "Cleaves: a blow carries on into a second foe for 40%");
		Lang.def(Lang.NS + "intent.fist", "Each blow within 3 s of the last adds +2% damage, up to +30%");
		Lang.def(Lang.NS + "intent.palm", "Bare-handed blows and palm abilities push internal force: +10% damage");
		Lang.def(Lang.NS + "intent.spearfx", "The first blow of each fight deals triple damage");
		Lang.def(Lang.NS + "intent.body", "+20% health, and 10% of damage taken is reflected");
		Lang.def(Lang.NS + "intent.taijifx", "In the Taiji state, every 4th blow you take turns back on the attacker");
		Lang.def(P + "unity.done", "Hundred Points Unity: every martial perk grows 10% stronger.");
	}

	public static int index(String id) { for (int i = 0; i < REGIONS.length; i++) if (REGIONS[i].id().equals(id)) return i; return -1; }

	public static boolean open(Cultivator c, int i) { return i >= 0 && i < REGIONS.length && c.path().martial() && c.martialRealm() >= REGIONS[i].opens() && !capped(c, i); }

	/** Heavenly Dao Body: no martial realm above Peak Master, so no region above Hands. */
	static boolean capped(Cultivator c, int i) { Physiques.Phys p = Physiques.active(c); return p != null && p.rules().contains("martialcap4") && REGIONS[i].opens() > 4; }

	public static boolean full(Cultivator c, int i) { return c.points != null && i >= 0 && i < c.points.length && c.points[i] >= PER; }

	public static int vitalOpen(Cultivator c) {
		int n = 0;
		if (c.points != null) for (int v : c.points) n += Math.max(0, Math.min(VITAL, v - MINOR));
		return n;
	}

	/** Martial experience the next point of a region costs. */
	public static double cost(Cultivator c, int i) {
		Region r = REGIONS[i];
		double base = Tune.get().mNeed[Math.min(Data.M_STAGE_N - 1, r.opens() * 3)] * COST;
		return c.points[i] >= MINOR ? base * VITAL_MULT : base;
	}

	/** null if the next point of region i can be opened now, else why not (encoded). */
	public static String whyNot(Cultivator c, int i) {
		if (i < 0 || i >= REGIONS.length) return Lang.dk(Lang.NS + "why.points.unknown", "No such region.");
		if (!c.path().martial()) return Lang.dk(Lang.NS + "why.points.path", "Only the martial path opens pressure points.");
		if (capped(c, i)) return Lang.dk(Lang.NS + "why.points.cap", "Your Heavenly Dao Body goes no further on the martial path.");
		if (c.martialRealm() < REGIONS[i].opens()) return Lang.dk(Lang.NS + "why.points.realm", "This region opens at %s.", Lang.k(Lang.NS + "martial." + REGIONS[i].opens()));
		if (c.points[i] >= PER) return Lang.dk(Lang.NS + "why.points.full", "Every point of this region is open.");
		double cost = cost(c, i);
		if (c.mxp < cost) return Lang.dk(Lang.NS + "why.points.mxp", "Needs %s martial experience.", Math.round(cost));
		return null;
	}

	/** Open the next point of region i. Returns null on success, else why not. */
	public static String openNext(Cultivator c, int i) {
		String why = whyNot(c, i);
		if (why != null) return why;
		c.mxp -= cost(c, i);
		c.points[i]++;
		return null;
	}

	/** Fold the opened points into derive. */
	static void fold(Cultivator c, Rules.Bag fx, Set<String> rules) {
		if (c.points == null || !c.path().martial()) return;
		for (int i = 0; i < REGIONS.length && i < c.points.length; i++) {
			int n = c.points[i];
			if (n <= 0) continue;
			Region r = REGIONS[i];
			double units = Math.min(MINOR, n) + VITAL_FX * Math.max(0, Math.min(VITAL, n - MINOR));
			for (var e : r.minor().map().entrySet()) fx.add(e.getKey(), e.getValue() * units);
			if (n >= PER) {
				for (var e : r.seal().map().entrySet()) fx.add(e.getKey(), e.getValue());
				if (r.sealRule() != null) rules.add(r.sealRule());
				rules.add("strike_" + r.id());
			}
		}
		if (vitalOpen(c) >= VITAL * REGIONS.length) { fx.add("perk", UNITY); rules.add("unity"); }
	}
}
