package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every table of Myriad Thunder that the mod uses, ported from the browser game's data.js.
 * Nothing here touches Minecraft classes, so the balance bot can run it on its own.
 */
public final class Data {
	private Data() {}

	private static boolean inited;
	/** Loads every v6 table, so their lang keys are known. Safe to call often. */
	public static synchronized void init() {
		if (inited) return;
		inited = true;
		for (Element e : Element.values()) {
			Lang.def(Lang.NS + "element." + e.id(), e.label);
			Lang.def(Lang.NS + "element." + e.id() + ".role", e.role);
		}
		for (Polarity p : Polarity.values()) Lang.def(Lang.NS + "polarity." + p.name().toLowerCase(), p.label);
		for (Sect s : ALL_SECTS) Lang.def(Lang.NS + "sect." + s.id(), s.name());
		Status.ALL.size();
		Abilities.ALL.size();
		Methods.ALL.size();
		Physiques.init();
		Points.init();
		Halls.init();
		Jump.init();
		Sects.init();
		V6Text.init();
		SectText.init();
		FormationText.init();
		BathText.init();
		TraitText.init();
		GearText.init();
		ForgeText.init();   // 2.4.30: the forge and Formations II
		Roadside.text();    // 2.4.34: hermits and graves
		Trials.text();      // 2.4.35: promotion trials
		Discipline.text();  // 2.4.36: rules and punishment
		Stories.text();     // 2.4.37: the storyline engine
		CultText.init();
		SectDayText.init();
		VillageText.init();   // 2.4.48: outskirt villages
		FamilyText.init();    // 2.5.1.1: the named houses and their branches
		FamilyTrees.load();   // 2.5.1.7: the family trees, parsed once at mod start on both sides (D-H1)
		TitleText.init();     // 2.5.1.7: the trees' titles and the family role lines
		CharterText.init();   // 2.5.1.7: the Charter Courts
		FallenText.init();    // 2.5.1.9: the fallen disciples' lines
		ImperialText.init();  // 2.5.1.7: Imperial Support
		EntryText.init();     // 2.4.54: the way into a sect
		AccessText.init();    // 2.4.55: closed doors and guards
		EventText.init();     // 2.4.57: sect events
		Pavilion.init();
		Relations.init();
		Resources.init();
		EncounterRules.init();   // 2.4.32: what an encounter gives
		UiText.init();        // 2.5.0.0: the screens, the HUD and the Codex
		CodexText.init();
		Codex.init();
	}

	public static final String[] TEN = {"Early I", "Early II", "Early III", "Middle I", "Middle II", "Middle III", "Late I", "Late II", "Late III", "Great Perfection"};

	/* ---------- cultivation realms ---------- */
	public record Realm(String name, String han, String[] steps, String blurb, int color) {
		public int n() { return steps.length; }
	}

	private static String[] stars() {
		String[] s = new String[14];
		for (int i = 0; i < 14; i++) s[i] = ord(i + 1) + " Star";
		return s;
	}

	public static String ord(int n) {
		int a = n % 10, b = n % 100;
		String suf = (a == 1 && b != 11) ? "st" : (a == 2 && b != 12) ? "nd" : (a == 3 && b != 13) ? "rd" : "th";
		return n + suf;
	}

	public static final Realm[] REALMS = {
		new Realm("Qi Gathering", "丹修", new String[]{"Stirring", "Gathering", "Sealing"}, "Sense the qi of heaven and earth, and draw it into a dantian of your own.", 0x7ee0c3),
		new Realm("Qi Refining", "練氣", stars(), "Refine the qi you gather through fourteen stars, and open your meridians.", 0x45d6b0),
		new Realm("Qi Building", "築氣", TEN, "Build your qi into a foundation, and temper a body that can bear greater force.", 0x5fc9e8),
		new Realm("Core Formation", "結丹", TEN, "Condense your foundation into a single core: energy of a higher order.", 0xf2c76b),
		new Realm("Nascent Soul", "元嬰", TEN, "Your soul and your qi fuse, and a nascent soul is born. It perceives the laws.", 0xffb8d0),
		new Realm("Heavenly Being", "天人", TEN, "Tribulations refine your soul until it can hold a heaven of its own.", 0xa6c8ff),
		new Realm("Four Axis", "四軸", TEN, "The seed of a world takes root within you. Raise the axes on which it turns.", 0xd9b36c),
		new Realm("Integration", "合體", TEN, "Body and world become one: your world draws on its laws, and you on its strength.", 0x9fe6c8),
		new Realm("Star Shattering", "碎星", TEN, "Shatter stars and set their light in the sky of your world.", 0xf5df8f),
		new Realm("Sacred Vessel", "聖盤", TEN, "Your world becomes a vessel, and a law of your own flows through it.", 0xc9b2ff),
		new Realm("Quasi-Immortal", "眞人", TEN, "A True Person whose world is nearly whole, at the last threshold of mortality.", 0xffe3a3),
		new Realm("True Immortal", "尸解仙", new String[]{"Ascended"}, "Vestige Liberation. You shed your mortal shell, and your world lives on.", 0xfff2c4),
	};
	public static final int TRUE_IMMORTAL = 11;
	/** Lightning strikes when breaking OUT of realm r. */
	public static final int[] TRIB_N = {0, 0, 3, 6, 9, 9, 12, 12, 15, 15, 27};

	/* global step index k <-> (r, j) */
	public static final int[] STEP_R, STEP_J, STEP_K;
	public static final int K_END;
	static {
		List<int[]> rj = new ArrayList<>();
		for (int r = 0; r < REALMS.length; r++) for (int j = 0; j < REALMS[r].n(); j++) rj.add(new int[]{r, j});
		STEP_R = new int[rj.size()];
		STEP_J = new int[rj.size()];
		for (int i = 0; i < rj.size(); i++) { STEP_R[i] = rj.get(i)[0]; STEP_J[i] = rj.get(i)[1]; }
		STEP_K = new int[REALMS.length];
		for (int r = 0; r < REALMS.length; r++) for (int i = 0; i < STEP_R.length; i++) if (STEP_R[i] == r) { STEP_K[r] = i; break; }
		K_END = STEP_K[TRUE_IMMORTAL];
	}
	public static int kOf(int r, int j) { return STEP_K[r] + j; }
	public static double tauOf(int r, int j) { return r >= TRUE_IMMORTAL ? 11 : r + (double) j / REALMS[r].n(); }

	/** Qi base per second: a big leap at each realm, small growth per step (the game's own curve). */
	public static double qiBase(int r, int j) {
		if (r == 0) return Math.pow(1.3, j);
		if (r == 1) return 4 * Math.pow(1.085, j);
		if (r >= 11) return 4 * Math.pow(10, 9) * 3.2;
		return 4 * Math.pow(10, r - 1) * Math.pow(1.12, j);
	}

	/** Combat base: x8 per realm overall. */
	public static double combatBase(int r, double j) {
		if (r == 0) return 1 + 0.15 * j;
		if (r == 1) return 2 * Math.pow(1.075, j);
		if (r >= 11) return 2 * Math.pow(8, 9) * 3;
		return 2 * Math.pow(8, r - 1) * Math.pow(1.12, j);
	}

	/** Combat base for a fractional realm (tau = realm + progress through it). */
	public static double combatBaseF(double tau) {
		if (tau >= 11) return combatBase(11, 0);
		int r = (int) Math.floor(Math.max(0, tau));
		double f = tau - r;
		return combatBase(r, f * REALMS[r].n());
	}

	/** Qi base for a fractional realm, used as the martial path's training base. */
	public static double qiBaseF(double tau) {
		if (tau >= 11) return qiBase(11, 0);
		int r = (int) Math.floor(Math.max(0, tau));
		double f = tau - r;
		int n = REALMS[r].n();
		double jf = f * n;
		int j0 = (int) Math.floor(jf);
		double a = qiBase(r, Math.min(j0, n - 1));
		double b = j0 + 1 < n ? qiBase(r, j0 + 1) : qiBase(r + 1, 0);
		return a * Math.pow(b / a, jf - j0);
	}

	public static double insightBase(double tau) { return 0.5 * Math.pow(3, tau); }

	/* ---------- attributes ---------- */
	public enum Attr {
		STR("Strength", "力", "Raises attack and critical damage."),
		CON("Constitution", "體", "Raises health and defence."),
		AGI("Agility", "敏", "Raises attack speed, movement, critical chance and dodge."),
		SPI("Spirit", "神", "Raises cultivation speed (+1% per point)."),
		COM("Comprehension", "悟", "Raises insight for Laws and Intents (+2% per point) and alchemy experience."),
		LUK("Fortune", "運", "Raises loot, herb finds and finer pill grades."),
		WIL("Will", "意", "Raises tribulation resistance and reduces damage taken.");
		public final String label, han, desc;
		Attr(String label, String han, String desc) { this.label = label; this.han = han; this.desc = desc; }
	}

	/* ---------- Five Phases and elements ---------- */
	/** The Five Phases in generating order: Wood feeds Fire, Fire makes Earth, Earth bears Metal, Metal carries Water, Water nourishes Wood. */
	public enum Phase { WOOD, FIRE, EARTH, METAL, WATER }

	/** Damage multiplier of an attacker's phase against a defender's phase. */
	public static double phaseMult(Phase a, Phase d) {
		if (a == null || d == null) return 1.0;
		int ai = a.ordinal(), di = d.ordinal();
		if (ai == di) return 1.0;
		if ((ai + 2) % 5 == di) return 1.30; // overcomes it
		if ((di + 2) % 5 == ai) return 0.80; // is overcome by it
		if ((di + 1) % 5 == ai) return 1.10; // is fed by it
		return 0.90;                         // feeds it
	}

	public static String phaseRelText(Phase a, Phase d) {
		double m = phaseMult(a, d);
		if (m >= 1.29) return "overcomes";
		if (m >= 1.09) return "is fed by";
		if (m <= 0.81) return "is overcome by";
		if (m < 0.99) return "feeds";
		return "matches";
	}

	public enum Polarity {
		YIN("Yin", "陰", -1), YANG("Yang", "陽", 1), BALANCED("Balanced", "衡", 0);
		public final String label, han; public final int sign;
		Polarity(String label, String han, int sign) { this.label = label; this.han = han; this.sign = sign; }
		public static Polarity byName(String s) { for (Polarity p : values()) if (p.name().equalsIgnoreCase(s)) return p; return BALANCED; }
	}

	/**
	 * The eight elements. phase: the Five Phases parent (Lightning and Wind are Wood, Ice is Water). status: the status
	 * effect its abilities lean on. rule: the element's unique rule, which a root of that element carries (see Elements).
	 */
	public enum Element {
		METAL("Metal", "金", Phase.METAL, 0xe8d7a0, "+15% critical damage, +5% armour penetration", "str", 0.7, "luk", 0.3, Fx.of("cdmg", 0.15, "pen", 0.05),
			Polarity.YANG, "qian", "Precision, armour break", "sunder", "edge"),
		WOOD("Wood", "木", Phase.WOOD, 0x86d97f, "+0.5% health regeneration per second, +5% cultivation speed", "con", 0.5, "com", 0.5, Fx.of("regen", 0.005, "qi", 0.05),
			Polarity.YANG, "zhen", "Growth, sustain", "entangle", "growth"),
		WATER("Water", "水", Phase.WATER, 0x6cb8ff, "+10% insight, enemies deal 4% less damage", "spi", 0.5, "com", 0.5, Fx.of("ins", 0.10, "eatk", 0.04),
			Polarity.YIN, "kan", "Control, counter", "chill", "tide"),
		FIRE("Fire", "火", Phase.FIRE, 0xff7a55, "+8% attack, sets foes burning, +3% alchemy success", "str", 0.5, "spi", 0.5, Fx.of("atk", 0.08, "burn", 0.04, "alch", 0.03),
			Polarity.YANG, "li", "Burst, damage over time", "burn", "overheat"),
		EARTH("Earth", "土", Phase.EARTH, 0xd4a464, "+12% defence, +6% health", "con", 0.7, "wil", 0.3, Fx.of("def", 0.12, "hp", 0.06),
			Polarity.YIN, "kun", "Defence, weight", "stagger", "bulwark"),
		LIGHTNING("Lightning", "雷", Phase.WOOD, 0xa493ff, "+8% attack speed, +3% critical chance, +3% tribulation resistance", "agi", 0.6, "str", 0.4, Fx.of("spd", 0.08, "crit", 0.03, "lr", 0.03),
			Polarity.YANG, "zhen", "Speed, chain", "paralyse", "affinity"),
		WIND("Wind", "風", Phase.WOOD, 0x8fe3d2, "+4% dodge, +5% attack speed", "agi", 0.7, "luk", 0.3, Fx.of("dodge", 0.04, "spd", 0.05),
			Polarity.YIN, "xun", "Evasion, many hits", "gale", "slipstream"),
		ICE("Ice", "冰", Phase.WATER, 0xbfe6ff, "3% chance per hit to freeze, +6% defence", "spi", 0.5, "wil", 0.5, Fx.of("freeze", 0.03, "def", 0.06),
			Polarity.YIN, "dui", "Freeze, shatter", "frost", "shatter");
		public final String label, han, specialText;
		public final Phase phase;
		public final int color;
		public final String a1, a2;
		public final double s1, s2;
		public final Fx special;
		public final Polarity pol;
		public final String trigram, role, status, rule;
		Element(String label, String han, Phase phase, int color, String specialText, String a1, double s1, String a2, double s2, Fx special,
				Polarity pol, String trigram, String role, String status, String rule) {
			this.label = label; this.han = han; this.phase = phase; this.color = color; this.specialText = specialText;
			this.a1 = a1; this.s1 = s1; this.a2 = a2; this.s2 = s2; this.special = special;
			this.pol = pol; this.trigram = trigram; this.role = role; this.status = status; this.rule = rule;
		}
		public String id() { return name().toLowerCase(); }
		/** 2.5.1.7: the elements once, so that byName makes nothing (values() copies the array on every call; a root is read on every blow). */
		private static final Element[] ALL = values();
		public static Element byName(String s) {
			if (s == null) return null;
			for (Element e : ALL) if (e.name().equalsIgnoreCase(s) || e.label.equalsIgnoreCase(s)) return e;
			return null;
		}
	}

	public static final double[] PURITY = {0, 3.0, 1.6, 1.1, 0.8, 0.6};
	public static final double[] ROOT_QI = {0, 0.6, 0.4, 0.28, 0.16, 0.08};
	public static String rootGrade(int n) { return n == 1 ? "Heavenly Root" : n <= 3 ? "True Root" : "Mixed Root"; }
	public static final double ROOT_RES = 0.1, FLOW = 0.06, CLASH = 0.06;

	/* ---------- Taiji ---------- */
	public record TaijiBand(int min, int max, String name, String text) {}
	public static final TaijiBand[] TAIJI_BANDS = {
		new TaijiBand(-100, -60, "Extreme Yin", "+25% defence, 3% of damage dealt drains back as health"),
		new TaijiBand(-59, -20, "Yin-leaning", "+10% defence"),
		new TaijiBand(-19, 19, "Taiji", "+8% attack, health and defence"),
		new TaijiBand(20, 59, "Yang-leaning", "+10% attack"),
		new TaijiBand(60, 100, "Extreme Yang", "+25% attack, and every hit burns"),
	};
	public static int taijiBand(double t) {
		int v = (int) Math.round(t);
		for (int i = 0; i < TAIJI_BANDS.length; i++) if (v >= TAIJI_BANDS[i].min && v <= TAIJI_BANDS[i].max) return i;
		return 2;
	}

	/* ---------- foundation ---------- */
	public static final double FOUND_CAP = 0.3;          // spare Qi up to this share of a step tempers it fully
	public static final int CIRC_MAX = 3;
	public static final double CIRC_REGEN = 30;           // seconds per charge
	public static final double CIRC_PERFECT = 0.25, CIRC_GOOD = 0.15, CIRC_POOR = 0.06;
	public static final double CIRC_PERIOD = 2.0;
	/** 2.4.12 (Daniel): a circulation gives a burst of this many seconds of the meditating rate: Perfect, Good (Weak: none). */
	public static final double CIRC_PERFECT_SEC = 30, CIRC_GOOD_SEC = 10;
	/** Sudden enlightenment: rolled every EPIPHANY_ROLL seconds of cultivating, at these odds; x10 for a minute. */
	public static final double EPIPHANY_ODDS = 0.001, EPIPHANY_ROLL = 10, EPIPHANY_LEN = 60, EPIPHANY_MULT = 10;
	/** A herb eaten: seconds of the meditating rate for a common and a rare herb of your level; cooldown in ticks. */
	public static final double HERB_SEC = 5, HERB_RARE_SEC = 15;
	public static final int HERB_CD = 10;
	/** Sect life (2.4.12): a whole lecture heard (†: x1.5 for 20 min, a fragment one time in 5); festival days (†). */
	public static final double LECTURE_MULT = 1.5, LECTURE_SEC = 1200, LECTURE_FRAG = 0.2;
	public static final double FOUNDING_PRICE = 0.75, FEAST_LEN = 2, RITE_BLESS = 2, TOURNEY_PRIZE = 5;
	/** Food a body needs by realm level (floor of tau): none from Core Formation (2.4.27, Daniel 2026-11-19). */
	public static final double[] HUNGER = {1, 0.75, 0.5, 0, 0};
	/** 2.4.27: how much longer a breath lasts by realm level (floor of tau): Qi Refining 1.5x, Qi Building 2x, Core Formation 4x, none needed from Nascent Soul; a water root is a level ahead. */
	public static final double[] BREATH = {1, 1.5, 2, 4};
	public static final double ZONE_PERFECT = 0.08, ZONE_GOOD = 0.22;
	public static final double FOUND_BONUS = 0.015, FOUND_QI = 0.005;
	public static final String[][] STEP_QUAL = {{"1", "Flawless"}, {"0.75", "Firm"}, {"0.5", "Even"}, {"0.25", "Rough"}, {"0", "Cracked"}};
	public static String qualName(double f) {
		for (String[] q : STEP_QUAL) if (f >= Double.parseDouble(q[0]) - 1e-9) return q[1];
		return "Cracked";
	}

	public record Grade(double fp, String name, String han, int pts, String text) {}
	public static final Grade[] FOUND_GRADES = {
		new Grade(3, "Settled Foundation", "穩", 0, "Circulation holds a fourth charge."),
		new Grade(8, "Steady Foundation", "固", 5, "+5 attribute points."),
		new Grade(14, "Solid Foundation", "實", 0, "Breakthrough chance +10%, tribulation lightning 5% softer."),
		new Grade(22, "Jade Foundation", "玉", 0, "Your spirit root grows 20% faster."),
		new Grade(32, "Golden Foundation", "金", 10, "+10 attribute points, lightning 5% softer, and the Laws open at Core Formation."),
		new Grade(45, "Heaven Foundation", "天", 0, "Cultivation +10%."),
		new Grade(60, "Dao Foundation", "道", 0, "Each foundation point adds a third more attack, health and defence."),
		new Grade(78, "Immaculate Foundation", "淨", 0, "Tribulation vitality +20%."),
		new Grade(96, "Perfect Foundation", "完", 0, "Attack, health and defence +20%."),
	};
	public static int foundGrade(double fp) {
		int g = -1;
		for (int i = 0; i < FOUND_GRADES.length; i++) if (fp >= FOUND_GRADES[i].fp - 1e-9) g = i;
		return g;
	}

	/* ---------- age and lifespan ---------- */
	public static final double AGE_START = 16, AGE_PER_HOUR = 2;
	public static final double[] LIFESPAN = {80, 100, 130, 220, 450, 700, 1000, 1500, 2200, 3200, 5000, Double.POSITIVE_INFINITY};
	public static final double KARMA_QI = 0.05, KARMA_INS = 0.03, KARMA_MXP = 0.05, KARMA_CAP = 0.6;

	/* ---------- golden cores and nascent souls, and their martial twins ---------- */
	public record Core(String name, String martial, String han, double min, double qi, double combat, double life, double trib) {}
	public static final Core[] CORES = {
		new Core("Cracked Core", "Cracked Pool", "裂丹", 0, 0.92, 0.92, 0, -0.05),
		new Core("Mortal Core", "Mortal Spring", "凡丹", 0.45, 1.0, 1.0, 20, 0),
		new Core("Golden Core", "Inner Force Lake", "金丹", 0.60, 1.06, 1.05, 50, 0),
		new Core("Jade-Veined Golden Core", "Jade Lake", "玉紋金丹", 0.75, 1.12, 1.10, 80, 0.03),
		new Core("Purple-Gold Core", "Purple Tide Sea", "紫金丹", 0.88, 1.18, 1.15, 120, 0.05),
		new Core("Nine-Turn Golden Core", "Boundless Sea", "九轉金丹", 0.97, 1.26, 1.22, 200, 0.08),
	};
	public static int coreFor(double avg) {
		int g = 0;
		for (int i = 0; i < CORES.length; i++) if (avg >= CORES[i].min - 1e-9) g = i;
		return g;
	}

	public record Soul(String name, String martial, String han, int needCore, double min, double ins, double law, double combat, double life, double trib) {}
	public static final Soul[] SOULS = {
		new Soul("Hazy Nascent Soul", "Hazy Image", "虛嬰", 0, 0, 0.94, 1.0, 1.0, 0, -0.03),
		new Soul("Nascent Soul", "Martial Soul", "元嬰", 1, 0.55, 1.0, 1.0, 1.0, 60, 0),
		new Soul("Jade Infant", "Iron Soul", "玉嬰", 2, 0.75, 1.08, 1.04, 1.03, 120, 0.02),
		new Soul("Golden-Body Infant", "Golden-Body Soul", "金身嬰", 4, 0.88, 1.14, 1.08, 1.08, 200, 0.04),
		new Soul("Element Infant", "Element Soul", "靈嬰", 4, 0.90, 1.14, 1.10, 1.06, 200, 0.04),
		new Soul("Dao Infant", "Dao Soul", "道嬰", 5, 0.97, 1.22, 1.14, 1.10, 320, 0.07),
	};
	public static final Map<Element, String> EL_INFANT = new LinkedHashMap<>();
	static {
		EL_INFANT.put(Element.METAL, "Golden Edge Infant"); EL_INFANT.put(Element.WOOD, "Verdant Infant");
		EL_INFANT.put(Element.WATER, "Tide Infant"); EL_INFANT.put(Element.FIRE, "Blazing Infant");
		EL_INFANT.put(Element.EARTH, "Mountain Infant"); EL_INFANT.put(Element.LIGHTNING, "Thunder Infant");
		EL_INFANT.put(Element.WIND, "Gale Infant"); EL_INFANT.put(Element.ICE, "Frost Infant");
	}

	/* ---------- martial realms ---------- */
	public record Martial(String name, String han, String perk, Fx fx) {}
	public static final Martial[] MARTIAL = {
		new Martial("Untrained", "凡", null, Fx.of()),
		new Martial("Third-Rate", "三流", null, Fx.of()),
		new Martial("Second-Rate", "二流", null, Fx.of()),
		new Martial("First-Rate", "一流", null, Fx.of()),
		new Martial("Peak Master", "絕頂", "Intent Reading: +6% dodge", Fx.of("dodge", 0.06)),
		new Martial("Three Flowers Gather at the Summit", "三花聚頂", "Gang Qi: +12% damage", Fx.of("dmg", 0.12)),
		new Martial("Five Energies Converging at the Origin", "五氣朝元", "Your spirit root can be refined (remove one element)", Fx.of()),
		new Martial("Ultimate Pinnacle", "登峰造極", "+8% critical chance", Fx.of("crit", 0.08)),
		new Martial("Entering Heavens Beyond the Path", "越道入天", "Manifestation: every 4th attack hits for 250%", Fx.of()),
		new Martial("Treading Heavens Beyond the Path", "越道踏天", "Mind Image: +15% insight", Fx.of("ins", 0.15)),
		new Martial("Shattering Heavens Beyond the Path", "越道碎天", "+12% armour penetration", Fx.of("pen", 0.12)),
		new Martial("Seated Liberation", "坐脫立亡", "Survive one lethal blow per fight", Fx.of()),
		new Martial("Shattering the Void", "虛空粉碎", "+20% damage", Fx.of("dmg", 0.20)),
		new Martial("Severing Heaven", "斷天", "Tribulation lightning 12% softer", Fx.of("trib", 0.12)),
		new Martial("Limitless", "無極", "Attack and health +15%", Fx.of("atk", 0.15, "hp", 0.15)),
	};
	public static final int M_MAX = MARTIAL.length - 1;
	public static final String[] M_STAGES = {"Initial", "Middle", "Peak"};
	public static final int M_STAGE_N = MARTIAL.length * 3; // 45 stages, the last is Limitless Peak
	/** Region tier of the herbs each martial pill needs. The pills below Peak Master take the first region's herbs (2.4.16b: they asked for tier 0, which no herb has, so they could never be brewed). */
	public static final int[] MART_T = {0, 1, 1, 1, 1, 1, 2, 2, 3, 4, 5, 6, 7, 8, 9};
	public static final String[] MART_PILL = {null, "Blood-Stirring Pill", "Sinew-Forging Pill", "Marrow-Cleansing Pill", "Peak Vitality Pill", "Three Flowers Pill", "Origin-Returning Pill", "Pinnacle Marrow Pill",
		"Heaven-Entering Pill", "Heaven-Treading Pill", "Heaven-Shattering Pill", "Seated Liberation Pill", "Void-Shattering Pill", "Heaven-Severing Pill", "Limitless Pill"};
	/** The first martial realm whose gate needs a pill: Third-Rate from v6 (2.0.0 began at Peak Master). */
	public static final int FIRST_MART_PILL = 1;
	public static final double[] MARTIAL_LIFE = {0, 0, 0, 0, 0, 0, 0, 0, 40, 90, 160, 260, 400, 600, 900};
	public static final int MART_GOLDEN = 8, MART_SOUL = 9;
	/** Martial realms whose gate is a Heart-Demon Duel, the martial twin of a tribulation. */
	/** Martial realms whose entry carries the qi deviation risk at an extreme balance (the martial twin of a breakthrough). */
	public static final boolean[] DUAL_GATE_DEVIATE = {false, false, false, false, true, false, false, true, true, true, true, true, true, true, true};
	public static final boolean[] DUEL_GATE = {false, false, false, false, true, false, false, true, true, true, true, true, true, true, true};

	/* ---------- paths ---------- */
	public enum Path {
		DUAL("Dual", "Both ladders: Qi at full speed, martial experience at 60%. Your power is the better ladder plus a quarter of the other."),
		CULTIVATOR("Cultivator", "Qi only. A single-minded path: +30% power and perks on the cultivation ladder."),
		MARTIAL("Martial Artist", "The martial ladder only, from mortal to ascension. A single-minded path: +30% power and perks.");
		public final String label, desc;
		Path(String label, String desc) { this.label = label; this.desc = desc; }
		public boolean qi() { return this != MARTIAL; }
		public boolean martial() { return this != CULTIVATOR; }
		public static Path byName(String s) {
			for (Path p : values()) if (p.name().equalsIgnoreCase(s) || p.label.equalsIgnoreCase(s)) return p;
			if ("martial".equalsIgnoreCase(s)) return MARTIAL;
			return null;
		}
	}
	public static final double SINGLE_MINDED = 0.30, DUAL_OTHER = 0.25, DUAL_MXP = 0.60;

	/* ---------- sects ---------- */
	/**
	 * A sect. body: a body cultivation sect (martial ladder). test: what an outer disciple must pass in the courtyard
	 * ("combat", "alchemy" or "realm"). color: the robes its members wear. rival: the sect it is on bad terms with.
	 */
	public record Sect(String id, String name, String han, Element el, int needR, int needM, int needAlch, Fx fx, String[] perks, String why,
			boolean body, String test, int color, String rival) {
		public boolean hidden() { return needR > 0 || needM > 0 || needAlch > 0; }
	}
	public static final Sect[] SECTS = {
		new Sect("thunder", "Azure Thunder Peak", "雷", Element.LIGHTNING, 0, 0, 0, Fx.of("lr", 0.08, "lawcut", 0.25), new String[]{"Thunder and Heaven Laws cost 25% less insight", "+8% tribulation resistance"}, null,
			false, "realm", 0x5a78d8, "frost"),
		new Sect("furnace", "Crimson Furnace Valley", "丹", Element.FIRE, 0, 0, 0, Fx.of("alch", 0.10, "brew", 0.5, "slots", 3), new String[]{"+10% alchemy success", "Pills brew 50% faster", "+3 furnace slots"}, null,
			false, "alchemy", 0xc0462c, "poison"),
		new Sect("sword", "Myriad Sword Pavilion", "劍", Element.METAL, 0, 0, 0, Fx.of("atk", 0.15, "mxp", 0.30), new String[]{"+15% attack", "+30% martial experience"}, null,
			false, "combat", 0xd8dce6, "bloodmoon"),
		new Sect("ironmountain", "Iron Mountain Fist Hall", "鐵", Element.EARTH, 0, 0, 0, Fx.of("def", 0.12, "mxp", 0.30), new String[]{"+30% martial experience", "+12% defence"}, null,
			true, "combat", 0x7a6a58, "wind"),
		new Sect("tigercrane", "Tiger-Crane Dojo", "虎", Element.WIND, 0, 0, 0, Fx.of("spd", 0.05, "crit", 0.03, "mxp", 0.25), new String[]{"+25% martial experience", "+5% attack speed, +3% critical chance"}, null,
			true, "realm", 0xd89a3c, null),
		new Sect("vajra", "Vajra Body Monastery", "剛", Element.EARTH, 0, 6, 0, Fx.of("hp", 0.15, "mxp", 0.40, "mbrew", 0.5), new String[]{"+40% martial experience", "+15% health", "Martial pills brew 50% faster"}, "Reveals itself at Five Energies Converging at the Origin on the martial path.",
			true, "realm", 0xc8a030, null),
		new Sect("cauldron", "Heavenly Cauldron Pavilion", "鼎", Element.FIRE, 3, 0, 12, Fx.of("alch", 0.15, "alchq", 0.35, "lifepill", 0.5), new String[]{"Pills of higher grades far more often", "+15% alchemy success", "Longevity Pills add 50% more years"}, "Reveals itself at Core Formation to alchemists of level 12.",
			false, "alchemy", 0x8c3a6e, null),
		new Sect("bagua", "Eight Trigrams Hall", "卦", null, 4, 0, 0, Fx.of("ins", 0.15, "lawcut", 0.15), new String[]{"Laws cost 15% less insight", "+15% insight"}, "Reveals itself once your nascent soul perceives the Laws.",
			false, "realm", 0x3c3c48, null),
		new Sect("evergreen", "Evergreen Immortal Valley", "壽", Element.WOOD, 5, 0, 0, Fx.of("qi", 0.10, "life", 0.25), new String[]{"Lifespan +25%", "+10% cultivation"}, "Reveals itself to Heavenly Beings.",
			false, "realm", 0x3e8c4e, null),
		new Sect("starpalace", "Primordial Star Palace", "星", Element.METAL, 6, 0, 0, Fx.of("qi", 0.15, "ins", 0.15, "atk", 0.10, "hp", 0.10), new String[]{"+15% cultivation and insight", "+10% attack and health"}, "Reveals itself once a world seed takes root within you.",
			false, "realm", 0x2c2c6a, null),
	};
	/**
	 * The nine sects new in v6 (contents section 7; perks, colours and test kinds are proposals). They are not placed in
	 * the world until the siting of release 2.4.1 takes them in: Sites places {@link #SECTS} only. Unorthodox entry
	 * conditions and the 3 hours of Taiji balance come with release 2.4.5.
	 */
	public static final Sect[] NEW_SECTS = {
		new Sect("frost", "Profound Frost Palace", "寒", Element.ICE, 0, 0, 0, Fx.of("qi", 0.08, "def", 0.08), new String[]{"+8% cultivation", "+8% defence"}, null,
			false, "realm", 0x9fd8f0, "thunder"),
		new Sect("verdant", "Verdant Spring Sect", "青", Element.WOOD, 0, 0, 0, Fx.of("qi", 0.08, "regen", 0.003), new String[]{"+8% cultivation", "+0.3% health regeneration per second"}, null,
			false, "alchemy", 0x6cc070, "soul"),
		new Sect("bloodmoon", "Blood Moon Cult", "血", Element.WATER, 0, 0, 0, Fx.of("atk", 0.10, "ls", 0.02, "mxp", 0.15), new String[]{"+10% attack", "+2% lifesteal", "+15% martial experience"}, null,
			false, "combat", 0x9a1c2c, "sword"),
		new Sect("poison", "Ten-Thousand Poison Valley", "毒", Element.WOOD, 0, 0, 0, Fx.of("alch", 0.08, "eatk", 0.05), new String[]{"+8% alchemy success", "Enemies deal 5% less damage"}, null,
			false, "alchemy", 0x6a3c8c, "furnace"),
		new Sect("soul", "Soul-Reaping Hall", "魂", Element.METAL, 0, 0, 0, Fx.of("pen", 0.08, "atk", 0.08), new String[]{"+8% armour penetration", "+8% attack"}, null,
			false, "combat", 0x3a3a5a, "verdant"),
		new Sect("wind", "Wandering Wind Brotherhood", "風", Element.WIND, 0, 0, 0, Fx.of("spd", 0.06, "dodge", 0.04, "mxp", 0.15), new String[]{"+6% attack speed", "+4% dodge", "+15% martial experience"}, null,
			false, "combat", 0xb8d8c8, "ironmountain"),
		new Sect("taijisword", "Taiji Sword Palace", "太極", null, 4, 0, 0, Fx.of("atk", 0.10, "ins", 0.10, "mxp", 0.20), new String[]{"+10% attack and insight", "+20% martial experience"}, "Reveals itself at Nascent Soul, to one who holds the Taiji balance.",
			false, "realm", 0xe8e8e8, null),
		new Sect("phoenix", "Phoenix Nirvana Sect", "凰", Element.FIRE, 3, 0, 0, Fx.of("atk", 0.10, "hp", 0.10, "lr", 0.05), new String[]{"+10% attack and health", "+5% tribulation resistance"}, "Reveals itself at Core Formation, to a Fire-only root or the Nine Yang Body.",
			false, "realm", 0xe0602c, null),
		new Sect("dragon", "Abyssal Dragon Palace", "龍", Element.WATER, 0, 10, 0, Fx.of("hp", 0.15, "mxp", 0.40), new String[]{"+40% martial experience", "+15% health"}, "Reveals itself at Shattering Heavens Beyond the Path on the martial path.",
			true, "realm", 0x2c8c8c, null),
	};
	/** Every sect: the ten of 2.0.0 (with the legacy Tiger-Crane Dojo), then the nine new ones. */
	public static final Sect[] ALL_SECTS;
	static {
		ALL_SECTS = java.util.Arrays.copyOf(SECTS, SECTS.length + NEW_SECTS.length);
		System.arraycopy(NEW_SECTS, 0, ALL_SECTS, SECTS.length, NEW_SECTS.length);
	}
	public static Sect sect(String id) {
		if (id == null) return null;
		for (Sect s : ALL_SECTS) if (s.id.equals(id)) return s;
		return null;
	}

	/**
	 * Sect ranks. minR: the cultivation realm a qi sect asks for; minM: the martial realm a body sect asks for.
	 * merit: contribution earned in the sect. Nobody is promoted by itself: you ask for it at the sect.
	 */
	public record Rank(String name, int minR, int minM, double merit, double qi, int canonRank) {}
	public static final int RANK_OUTER = 0, RANK_INNER = 1, RANK_CORE = 2, RANK_ELDER = 3, RANK_GRAND = 4, RANK_LEADER = 5, RANK_ANCESTOR = 6;
	public static final Rank[] RANKS = {
		new Rank("Outer Disciple", 0, 0, 0, 0.05, 0),
		new Rank("Inner Disciple", 2, 3, 300, 0.10, 1),
		new Rank("Core Disciple", 3, 4, 2500, 0.17, 2),
		new Rank("Elder", 4, 5, 12000, 0.25, 3),
		new Rank("Grand Elder", 5, 6, 50000, 0.35, 4),
		new Rank("Sect Leader", 6, 6, 250000, 0.47, 4),
		new Rank("Ancestor", 6, 6, 250000, 0.60, 4),
	};
	/** A sect leader steps down after this many years and becomes an ancestor. */
	public static final double LEADER_TERM = 100;
	/** An elder receives a vault token every this many years. */
	public static final double ELDER_TOKEN_YEARS = 10;
	public static final int CORE_TOKENS_MAX = 5;
	public static final double TOKEN_PRICE = 25000;

	/**
	 * Cultivation methods. rank: the library floor (the sect rank that may read it). sect: the one sect whose library
	 * holds it, or null. Generic Heaven and Immortal methods are kept only by hidden sects.
	 */
	public record Canon(String id, String name, String grade, String path, double qi, int rank, double cost, Fx side, String note, String sect) {}
	public static final Canon[] CANONS;
	static {
		List<Canon> l = new ArrayList<>();
		l.add(new Canon("c0", "Plain Breathing Method", "Mortal", "", 0, 0, 0, Fx.of(), "Where every cultivator begins.", null));
		l.add(new Canon("y_earth", "Stone-Root Breathing Canon", "Yellow", "Earth", 0.25, 0, 100, Fx.of("hp", 0.10), "Gather qi downward and steady the body.", null));
		l.add(new Canon("y_heaven", "Starlight Gazing Canon", "Yellow", "Heaven", 0.25, 0, 100, Fx.of("ins", 0.10), "Lift your awareness towards the stars.", null));
		l.add(new Canon("m_earth", "Mountain-Bearing Canon", "Mystic", "Earth", 0.6, 1, 1500, Fx.of("hp", 0.15, "def", 0.10), "Carry qi as a mountain carries snow.", null));
		l.add(new Canon("m_heaven", "Cloud-Reading Canon", "Mystic", "Heaven", 0.6, 1, 1500, Fx.of("ins", 0.20), "Read the patterns of heaven in passing clouds.", null));
		l.add(new Canon("e_earth", "Earth Axis Heart Canon", "Earth", "Earth", 1.0, 2, 8000, Fx.of("hp", 0.25, "def", 0.10), "Anchor your heart to the axis of the world.", null));
		l.add(new Canon("e_heaven", "Heaven-Gazing Heart Canon", "Earth", "Heaven", 1.0, 2, 8000, Fx.of("ins", 0.30), "Direct your rituals towards the plane of fate.", null));
		l.add(new Canon("h_earth", "Four-Pillar Foundation Canon", "Heaven", "Earth", 1.6, 3, 40000, Fx.of("hp", 0.35, "def", 0.15), "Four pillars, one unshakeable body.", null));
		l.add(new Canon("h_heaven", "Myriad Stars Canon", "Heaven", "Heaven", 1.6, 3, 40000, Fx.of("ins", 0.40), "Every star is a law waiting to be read.", null));
		l.add(new Canon("i_earth", "Vestige of the Immortals Canon", "Immortal", "Earth", 2.4, 4, 220000, Fx.of("hp", 0.5, "def", 0.2), "The method a True Immortal left behind.", null));
		l.add(new Canon("i_heaven", "Primordial Thunder Canon", "Immortal", "Heaven", 2.4, 4, 220000, Fx.of("ins", 0.5, "lr", 0.10), "Cultivate as the first thunder cultivated.", null));
		// each sect's own methods: one on the elders' floor, one on the top floor
		String[][] own = {
			{"thunder", "Azure Thunder Heart Sutra", "Nine Heavens Thunder Scripture", "lr"},
			{"furnace", "Crimson Furnace Breathing Art", "True Fire Cauldron Scripture", "alch"},
			{"sword", "Myriad Swords Returning Art", "One Sword Opens Heaven Scripture", "atk"},
			{"ironmountain", "Iron Mountain Bone-Forging Art", "Unmoving Mountain Scripture", "def"},
			{"tigercrane", "Tiger-Crane Twin Forms", "White Crane Soaring Scripture", "crit"},
			{"vajra", "Vajra Indestructible Body", "Golden Body of the Arhat", "hp"},
			{"cauldron", "Heavenly Cauldron Refining Art", "Nine Turns Golden Elixir Scripture", "alch"},
			{"bagua", "Eight Trigrams Heart Sutra", "Book of Unwritten Changes", "ins"},
			{"evergreen", "Evergreen Longevity Art", "Undying Pine Scripture", "regen"},
			{"starpalace", "Star-Swallowing Art", "Primordial Star Scripture", "ins"},
		};
		for (String[] o : own) {
			Sect S = sect(o[0]);
			boolean strong = S.hidden();
			double v = o[3].equals("regen") ? 0.01 : o[3].equals("crit") ? 0.06 : o[3].equals("lr") ? 0.10 : 0.20;
			l.add(new Canon(o[0] + "_h", o[1], "Heaven", S.name(), strong ? 1.9 : 1.6, 3, 40000, Fx.of(o[3], v), "Kept on the elders' floor of " + S.name() + ".", o[0]));
			l.add(new Canon(o[0] + "_i", o[2], "Immortal", S.name(), strong ? 2.7 : 2.1, 4, 220000, Fx.of(o[3], v * 2), "The founding scripture of " + S.name() + ".", o[0]));
		}
		CANONS = l.toArray(new Canon[0]);
	}
	public static Canon canon(String id) {
		for (Canon c : CANONS) if (c.id.equals(id)) return c;
		return CANONS[0];
	}
	/** Does this sect's library hold the method? */
	public static boolean canonSold(Canon C, Sect S) {
		if (S == null || C.id().equals("c0")) return false;
		if (C.sect() != null) return C.sect().equals(S.id());
		if (C.rank() >= 3) return S.hidden();
		return true;
	}

	/* ---------- flight ---------- */
	/** Where the body grows light enough to fly (realm + progress). The game speaks of it only from Core Formation. */
	public static final double FLIGHT_TAU = 2.6, FLIGHT_TOLD = 3.0;
	/** Qi burned per second in the air. It rises with every step, by less each time: the increments shrink exponentially. */
	public static double flightCost(double tau) {
		double n = Math.max(0, tau - FLIGHT_TAU) * 10;
		return 2.0 * qiBase(2, 6) * (1 + 9 * (1 - Math.exp(-n / 8)));
	}
	/** Minecraft flying speed (creative flight is 0.05). */
	public static double flightSpeed(double tau) {
		return Math.min(0.16, 0.02 + 0.016 * Math.max(0, tau - FLIGHT_TAU));
	}
	public static final double SWORD_FLIGHT_COST = 0.6, SWORD_FLIGHT_SPEED = 1.3;
	/** 2.4.58 † Effortless flight: from Heavenly Being (or its martial equal) flying costs nothing at all, and needs nothing in hand to take off. The Light Streak still costs. */
	public static final double EFFORTLESS_TAU = 5.0;
	/**
	 * 2.4.60 (polish, the rogue's road, †): a cultivator with no sect earns renown where a disciple would earn
	 * contribution, and a town's scripture seller sells the general canons for it, at this many times the library's price.
	 */
	public static final double ROGUE_CANON_PRICE = 1.5;
	/** 2.4.60 (†): the share of the rank their realm would hold that a cultivator of no sect cultivates with (the wanderer's way). */
	public static final double ROGUE_RANK_SHARE = 1.0;

	/* ---------- qi density, veins, crystals, mats and baths ---------- */
	public static final String[] VEIN_GRADES = {"Lowest", "Low", "Medium", "High", "Supreme", "Immortal"};
	public static final int[] VEIN_COLORS = {0x9aa7b0, 0x7fd0c0, 0x6fb4ff, 0xb48cff, 0xffc861, 0xff7a9c};
	/** How likely a vein is to be of each grade. */
	public static final double[] VEIN_ODDS = {0.55, 0.28, 0.115, 0.044, 0.010, 0.001};
	/** Density a vein adds at its heart, and how far it reaches (blocks). */
	public static final double[] VEIN_PEAK = {0.3, 0.6, 1.0, 1.6, 2.5, 4.0};
	/** 2.4.22 (Daniel 2026-11-18: same peak, much wider): 16 to 32 chunks; was 48 to 160. The baseline is held by calibration (BalanceBot.ROAM_FIELD). */
	public static final int[] VEIN_RADIUS = {256, 288, 320, 384, 448, 512};
	/** 2.4.22: how many grid cells out a vein can reach from (ceil of the widest radius over the cell). */
	public static final int VEIN_REACH = 2;
	/** 2.4.22 (†): in veinless land (desert, badlands) the ability reserve refills only where the field is raised by hand: none at 1.2, full at 2.0. */
	public static double depletedRegen(double field) { return Math.max(0, Math.min(1, (field - 1.2) / 0.8)); }
	/** A second vein in the same place is this likely, a third this likely again, and so on. */
	public static final double VEIN_EXTRA = 0.15;
	/** One cell of the vein grid, about the size of a biome. */
	public static final int VEIN_CELL = 320;
	public static final double VEIN_CELL_ODDS = 0.85;
	/** A placed qi crystal: density at the crystal, and its reach. Each further crystal nearby adds less. */
	public static final double[] CRYSTAL_QI = {0.03, 0.06, 0.10, 0.16, 0.25, 0.40};
	public static final int CRYSTAL_RADIUS = 8;
	public static final double CRYSTAL_STACK = 0.7;
	/** A block of vein stone gives this many times what a loose crystal of its grade gives. */
	public static final double VEIN_STONE = 2.5;
	/** A formation gathers the crystals around its core: their strength, multiplied, over a wider reach. */
	public static final double FORMATION_MULT = 2.5;
	public static final int FORMATION_RADIUS = 24, FORMATION_MIN = 4, FORMATION_MAX = 8;
	/** Cultivation mats: reed, silk, jade. They multiply the density you draw on while you meditate on them. */
	public static final String[] MATS = {"Reed", "Spirit Silk", "Jade"};
	public static final double[] MAT_MULT = {1.2, 1.4, 1.7};
	/** The most density anything can add up to. */
	public static final double FIELD_CAP = 8;
	/** How much of the qi around them a martial artist's body can use. */
	public static final double BODY_SHARE = 0.5;
	/** Herbal bath: seconds of soaking per herb, and the training multiplier by herb. */
	public static final double BATH_COMMON = 90, BATH_RARE = 240, BATH_MAX = 3600;
	/** 2.4.26: a great bath (a pool of still water with a herb infuser on its rim) gives half as much again of the bath's gain (†); its pool holds 9 to 100 blocks of water. */
	public static final double GREAT_BATH = 1.5;
	public static final int POOL_MIN = 9, POOL_MAX = 100;
	public static double bathMult(boolean rare, double potency) { return 1 + (rare ? 0.6 : 0.35) * potency; }
	/** The ancestors' blessing at a sect shrine. */
	public static final double BLESS_MULT = 1.10, BLESS_LEN = 600, BLESS_CD = 1200;
	/** In seclusion (logged out in a seclusion cave) time away counts this much more. */
	public static final double SECLUSION = 2.0;

	/* ---------- weapons ---------- */
	public enum WeaponKind {
		SWORD("sword", "Sword", "劍", 3.0, -2.4), SABRE("sabre", "Sabre", "刀", 4.0, -2.8), SPEAR("spear", "Spear", "槍", 2.0, -2.6), FLYING_SWORD("flying_sword", "Flying Sword", "飛劍", 2.5, -2.2);
		public final String id, label, han;
		public final double damage, speed;
		WeaponKind(String id, String label, String han, double damage, double speed) { this.id = id; this.label = label; this.han = han; this.damage = damage; this.speed = speed; }
	}
	/** Weapon grades: what they are forged from, and the crystal grade a forge asks to raise one. */
	public static final String[] WEAPON_GRADES = {"Spirit Iron", "Mystic Steel", "Heaven Gold"};
	public static final String[] WEAPON_GRADE_IDS = {"spirit_iron", "mystic_steel", "heaven_gold"};
	public static final double[] WEAPON_BONUS = {2, 5, 9};
	public static final int[] WEAPON_DURABILITY = {600, 1800, 4000};

	/* ---------- missions ---------- */
	public record MissionKind(String id, String name, String text, int need, double reward) {}
	public static final MissionKind[] MISSIONS = {
		new MissionKind("hunt", "Hunt demon beasts", "Defeat %d hostile creatures.", 10, 8),
		new MissionKind("herbs", "Gather spirit herbs", "Bring %d spirit herbs of your region to the pavilion.", 12, 9),
		new MissionKind("cores", "Collect beast cores", "Bring %d beast cores of your region to the pavilion.", 5, 10),
		new MissionKind("pills", "Refine pills", "Brew %d pills.", 3, 8),
	};
	/** 2.4.14: missions of a war, offered only while the sect is at war or has a rival to watch; not in MISSIONS, which the balance bot runs. */
	public static final MissionKind WAR_MISSION = new MissionKind("war", "Fight in the war", "Defeat raiders of the sect you are at war with.", 5, 14);
	public static final MissionKind SPY_MISSION = new MissionKind("spy", "Spy on the enemy", "Wear their robe into their sect, reach the ground floor of their library, and come back.", 1, 60);
	/** 2.4.15: work for the sect's own producers (†), offered at the board; not in MISSIONS either. */
	public static final MissionKind TEND_MISSION = new MissionKind("tend", "Tend the fields", "Harvest %d ripe crops in the sect's farms and herb gardens: right-click them.", 12, 7);
	public static final MissionKind FEED_MISSION = new MissionKind("feed", "Feed the beasts", "Feed %d of the sect's beasts with spirit herbs or wheat.", 5, 8);
	public static final MissionKind MEND_MISSION = new MissionKind("mend", "Mend the spirit vein", "Sit in the vein rooms for %d seconds and pour your qi into the vein.", 60, 12);
	public static MissionKind mission(String id) {
		if (WAR_MISSION.id.equals(id)) return WAR_MISSION;
		if (TEND_MISSION.id.equals(id)) return TEND_MISSION;
		if (FEED_MISSION.id.equals(id)) return FEED_MISSION;
		if (MEND_MISSION.id.equals(id)) return MEND_MISSION;
		if (SPY_MISSION.id.equals(id)) return SPY_MISSION;
		for (MissionKind m : MISSIONS) if (m.id.equals(id)) return m;
		return null;
	}

	/* ---------- regions, beasts and region masters ---------- */
	public record Master(String name, String han, Element el, String[] abilities, String body, double scale) {}
	public record Region(int t, String name, String han, String herbA, String herbB, String core, String bossCore, Master master, int color) {}
	public static final Region[] REGIONS = {
		null,
		new Region(1, "Misty Pine Foothills", "松", "Spirit Grass", "Dewdrop Lotus", "Beast Core", "Twin-Serpent Core",
			new Master("Twin-Headed Crimson Serpent", "蛇", Element.FIRE, new String[]{"double"}, "myriadthunder:crimson_serpent", 1.0), 0x6fbf73),
		new Region(2, "Jade Cloud Valley", "雲", "Cloud Mushroom", "Jade Bamboo Heart", "Demon Core", "Roc Spirit Core",
			new Master("Jadewing Roc", "鵬", Element.WIND, new String[]{"shield", "double"}, "myriadthunder:jadewing_roc", 1.0), 0x59c3a6),
		new Region(3, "Crimson Ember Wastes", "炎", "Fire Lotus", "Sunstone Root", "Flame Core", "Flamecrown Core",
			new Master("Flamecrown Lion", "獅", Element.FIRE, new String[]{"burn", "enrage"}, "myriadthunder:flamecrown_lion", 1.0), 0xe87a4f),
		new Region(4, "Thunderclap Highlands", "雷", "Thunder Bamboo", "Storm Orchid", "Thunder Core", "Qilin Thunder Core",
			new Master("Thunder Qilin", "麟", Element.LIGHTNING, new String[]{"thunder", "stun"}, "myriadthunder:thunder_qilin", 1.0), 0x9c8cff),
		new Region(5, "Frostmirror Lake", "霜", "Moon Kelp", "Frost Pearl Lily", "Frost Core", "Kun Abyss Core",
			new Master("Glacier Kun", "鯤", Element.WATER, new String[]{"regen", "shield"}, "myriadthunder:glacier_kun", 1.0), 0x7cc8f2),
		new Region(6, "Four-Pillar Ruins", "柱", "Axis Moss", "Earthblood Ginseng", "Stone Core", "Titan Heart Core",
			new Master("Four-Axis Titan", "巨", Element.EARTH, new String[]{"shield", "enrage"}, "myriadthunder:four_axis_titan", 1.0), 0xc9a46a),
		new Region(7, "Galeborn Sky Islands", "風", "Windchime Lily", "Cloudsilk Fruit", "Gale Core", "Phoenix Core",
			new Master("Storm Phoenix", "鳳", Element.FIRE, new String[]{"burn", "double", "regen"}, "myriadthunder:storm_phoenix", 1.0), 0x8fe3d2),
		new Region(8, "Starfall Desert", "星", "Star Moss", "Meteor Fern", "Star Core", "Star-Devourer Core",
			new Master("Star-Devouring Toad", "蟾", Element.METAL, new String[]{"drain", "enrage"}, "myriadthunder:star_devouring_toad", 1.0), 0xe9d38a),
		new Region(9, "Abyssal Rift", "淵", "Shadow Lotus", "Netherbloom", "Abyss Core", "Devil Lord Core",
			new Master("Abyssal Devil Lord", "鬼", Element.FIRE, new String[]{"stun", "drain", "void"}, "myriadthunder:abyssal_devil_lord", 1.0), 0xb06bd8),
		new Region(10, "Heavenpiercing Peak", "天", "Tribulation Thunderwood", "Heaven Dew", "Heaven Core", "Heart of Heaven's Will",
			new Master("Will of Heaven", "道", Element.LIGHTNING, new String[]{"thunder", "shield", "enrage", "regen"}, "myriadthunder:will_of_heaven", 1.0), 0xf2d27a),
	};
	public static final Map<String, String> ABILITY_TEXT = new LinkedHashMap<>();
	static {
		ABILITY_TEXT.put("double", "strikes twice every third attack");
		ABILITY_TEXT.put("shield", "takes 40% less damage for its first 8 seconds");
		ABILITY_TEXT.put("burn", "sets you alight");
		ABILITY_TEXT.put("enrage", "hits 50% harder below half health");
		ABILITY_TEXT.put("thunder", "calls lightning (tribulation resistance helps)");
		ABILITY_TEXT.put("stun", "can stun you");
		ABILITY_TEXT.put("regen", "regenerates");
		ABILITY_TEXT.put("drain", "heals from the damage it deals");
		ABILITY_TEXT.put("void", "ignores 30% of your defence");
	}
	public static final int BOSS_TIME = 45;
	public static final int MASTER_HEAL_KILLS = 10;
	/** 2.4.61 polish (†): on peaceful, every this many seconds of play count as one foe toward the masters' rest (10 foes: 20 minutes). */
	public static final int PEACE_REST = 120;
	public static final double MASTER_WEAKEN = 0.07;
	public static final int MASTER_WEAKEN_MAX = 8;

	/* ---------- pills ---------- */
	public static final String[] BT_PILL = {null, "Qi Building Pill", "Core Formation Pill", "Nascent Soul Pill", "Heaven-Completing Pill", "Axis-Founding Pill",
		"Integration Pill", "Star-Shattering Pill", "Sacred Vessel Pill", "True Person Pill", "Vestige Liberation Pill"};
	public record PillGrade(String name, String han, double m, int color) {}
	public static final PillGrade[] GRADES = {
		new PillGrade("Low", "下品", 0.75, 0x9aa0b8),
		new PillGrade("Mid", "中品", 1.0, 0x7fd8b0),
		new PillGrade("High", "上品", 1.3, 0x6cb8ff),
		new PillGrade("Peak", "極品", 1.7, 0xf2c76b),
	};
	public static final String[] GRADE_NAMES = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
	public static double pillQi(int t) { return 0.8 + 0.12 * t; }
	public static double pillEnl(int t) { return 0.8 + 0.12 * t; }
	public static double pillWard(int t) { return 0.10 + 0.01 * t; }
	public static double pillAttr(int t) { return 2 + 0.5 * (t - 1); }
	public static double pillLife(int t) { return 6 + 6 * t; }
	public static final double PILL_DUR = 300, PILL_STACK = 3600;
	public static final int ATTR_PILL_MAX = 5, LIFE_PILL_MAX = 3;
	public static final double HARMONY_STEP = 20;
	public static final double[] BT_TRIB = {1.06, 1, 0.95, 0.9}, BT_CHANCE = {-0.05, 0, 0.05, 0.1};
	public static final Map<Attr, String> ATTR_PILL = new LinkedHashMap<>();
	static {
		ATTR_PILL.put(Attr.STR, "Ox Strength Pill"); ATTR_PILL.put(Attr.CON, "Iron Bone Pill"); ATTR_PILL.put(Attr.AGI, "Swallow Flight Pill");
		ATTR_PILL.put(Attr.SPI, "Spirit Gathering Pill"); ATTR_PILL.put(Attr.COM, "Clear Mind Pill"); ATTR_PILL.put(Attr.LUK, "Lucky Clover Pill");
		ATTR_PILL.put(Attr.WIL, "Steel Heart Pill");
	}

	/** Pill kinds. Each is one Minecraft item; its tier and grade live on the item stack. */
	public enum PillKind { BREAKTHROUGH, QI, ENLIGHTENMENT, WARD, ESSENCE, LONGEVITY, HARMONY, ATTRIBUTE, MARTIAL, BLOOD_ESSENCE }

	/** Blood Essence (2.4.6): brewed from the second region on, it holds only at High grade or finer; a master drops one now and then. */
	public static final int BLOOD_MIN_GRADE = 2, BLOOD_FIRST_TIER = 2;
	public static final double BLOOD_MASTER_DROP = 0.12;

	/** Ingredient kinds, also one item each with a tier on the stack. */
	public enum Ingredient { HERB_COMMON, HERB_RARE, BEAST_CORE, MASTER_CORE }

	public record Input(Ingredient kind, int tier, int count) {}
	public record Recipe(String id, PillKind kind, int tier, Attr attr, int martial, String name, List<Input> inputs, double time, double base, String desc) {}
	public static final Map<String, Recipe> RECIPES = new LinkedHashMap<>();
	static {
		for (int t = 1; t <= 10; t++) {
			add(new Recipe("bt_" + t, PillKind.BREAKTHROUGH, t, null, 0, BT_PILL[t],
				List.of(new Input(Ingredient.HERB_COMMON, t, 6), new Input(Ingredient.HERB_RARE, t, 4), new Input(Ingredient.BEAST_CORE, t, 2), new Input(Ingredient.MASTER_CORE, t, 1)),
				Math.round(180 * (1 + 0.2 * t)), 0.6, "Needed to break through from " + REALMS[t].name + " to " + REALMS[t + 1].name + ". A finer grade softens the tribulation."));
			add(new Recipe("qi_" + t, PillKind.QI, t, null, 0, "Qi Gathering Pill", List.of(new Input(Ingredient.HERB_COMMON, t, 3)), 20, 0.75,
				String.format("Cultivation x%.2f for 5 minutes of play at Mid grade (stacks to 60 minutes).", 1 + pillQi(t))));
			add(new Recipe("enl_" + t, PillKind.ENLIGHTENMENT, t, null, 0, "Enlightenment Pill", List.of(new Input(Ingredient.HERB_COMMON, t, 2), new Input(Ingredient.HERB_RARE, t, 1)), 45, 0.75,
				String.format("Insight x%.2f for 5 minutes of play at Mid grade (stacks to 60 minutes).", 1 + pillEnl(t))));
			if (t >= 2) add(new Recipe("ward_" + t, PillKind.WARD, t, null, 0, "Thunder Ward Pill", List.of(new Input(Ingredient.HERB_RARE, t, 1), new Input(Ingredient.BEAST_CORE, t, 2)), 90, 0.75,
				"+" + Math.round(pillWard(t) * 100) + "% resistance at your next tribulation or duel at Mid grade (hold up to 2)."));
			add(new Recipe("ess_" + t, PillKind.ESSENCE, t, null, 0, "Martial Essence Pill", List.of(new Input(Ingredient.HERB_COMMON, t, 2), new Input(Ingredient.BEAST_CORE, t, 2)), 50, 0.75,
				"Martial experience worth about 30 fights, at Mid grade."));
			add(new Recipe("life_" + t, PillKind.LONGEVITY, t, null, 0, "Longevity Pill", List.of(new Input(Ingredient.HERB_COMMON, t, 3), new Input(Ingredient.HERB_RARE, t, 2), new Input(Ingredient.BEAST_CORE, t, 1)), 120, 0.7,
				"+" + (int) pillLife(t) + " years of lifespan at Mid grade. Your body takes three of each tier."));
			add(new Recipe("harm_" + t, PillKind.HARMONY, t, null, 0, "Yin-Yang Harmony Pill", List.of(new Input(Ingredient.HERB_COMMON, t, 2), new Input(Ingredient.HERB_RARE, t, 2)), 60, 0.75,
				"Moves your Taiji balance 20 toward the centre at Mid grade."));
			if (t >= BLOOD_FIRST_TIER) add(new Recipe("blood_" + t, PillKind.BLOOD_ESSENCE, t, null, 0, "Blood Essence Pill", List.of(new Input(Ingredient.HERB_RARE, t, 2), new Input(Ingredient.BEAST_CORE, t, 3)), 150, 0.6,
				"Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost."));
			for (Attr a : Attr.values()) add(new Recipe("attr_" + a.name().toLowerCase() + "_" + t, PillKind.ATTRIBUTE, t, a, 0, ATTR_PILL.get(a),
				List.of(new Input(Ingredient.HERB_RARE, t, 2), new Input(Ingredient.BEAST_CORE, t, 1)), 60, 0.75,
				String.format("+%s %s at Mid grade. Your body takes five of each tier.", trim(pillAttr(t)), a.label)));
		}
		for (int m = FIRST_MART_PILL; m <= M_MAX; m++) {
			int t = MART_T[m];
			// the three pills below Peak Master (v6, a proposal) are light: a first furnace and a morning's hunting brew them
			List<Input> in = m < 4 ? List.of(new Input(Ingredient.HERB_COMMON, t, 2 + m), new Input(Ingredient.BEAST_CORE, t, m))
				: List.of(new Input(Ingredient.HERB_COMMON, t, 5), new Input(Ingredient.HERB_RARE, t, 3), new Input(Ingredient.BEAST_CORE, t, 4));
			add(new Recipe("mart_" + m, PillKind.MARTIAL, t, null, m, MART_PILL[m], in,
				Math.round(150 * (1 + 0.2 * t)), 0.65, "Needed to enter " + MARTIAL[m].name + " on the martial path. Swallowed by itself once your martial experience is full."));
		}
	}
	private static void add(Recipe r) { RECIPES.put(r.id, r); }
	public static String trim(double d) { return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d); }

	public static String ingredientName(Ingredient k, int t) {
		Region R = REGIONS[Math.max(1, Math.min(10, t))];
		return switch (k) {
			case HERB_COMMON -> R.herbA;
			case HERB_RARE -> R.herbB;
			case BEAST_CORE -> R.core;
			case MASTER_CORE -> R.bossCore;
		};
	}

	/* ---------- Laws (the Dao of Changes) and their martial twins, the Intents ---------- */
	public record Law(String id, String name, String han, String tri, int tier, String[] pre, Fx fx, String desc, boolean martial) {}
	/** tier: 0 Form, 1 first law, 2 second, 3 third, 4 Dao. Level and the realm each opens at. */
	public static final int[] LAW_LVL = {1, 2, 3, 4, 6};
	public static final int[] LAW_MIN_R = {3, 4, 4, 5, 6};
	public static final double[] LAW_T = {300, 520, 820, 1150, 1700};
	public static final int MAX_STARS = 5;
	public static final Map<String, Law> LAWS = new LinkedHashMap<>();
	static {
		law("yang", "Law of Yang", "陽", null, 0, new String[]{}, Fx.of("atk", 0.05, "spd", 0.03), "Movement. The Supreme Ultimate in motion gives birth to yang.");
		law("yin", "Law of Yin", "陰", null, 0, new String[]{}, Fx.of("hp", 0.05, "def", 0.05), "Stillness. The Supreme Ultimate at rest gives birth to yin.");
		law("q1", "Law of Vigour", "乾", "qian", 1, new String[]{"yang"}, Fx.of("atk", 0.08, "qi", 0.03), "Heaven moves and never rests.");
		law("q2", "Law of Sovereignty", "乾", "qian", 2, new String[]{"q1"}, Fx.of("dmg", 0.05, "dr", 0.03, "press", 0.05), "The weight of what stands above.");
		law("q3", "Law of Heaven's Mandate", "乾", "qian", 3, new String[]{"q2"}, Fx.of("lr", 0.06, "atk", 0.10), "What Heaven decrees, its lightning enforces.");
		law("d1", "Law of Joy", "兌", "dui", 1, new String[]{"yin"}, Fx.of("loot", 0.12, "qi", 0.03), "Delight draws good things to it.");
		law("d2", "Law of the Still Mirror", "兌", "dui", 2, new String[]{"d1"}, Fx.of("dr", 0.05, "eatk", 0.04), "A calm lake gives back every blow as a reflection.");
		law("d3", "Law of Gathered Waters", "兌", "dui", 3, new String[]{"d2"}, Fx.of("ls", 0.04, "hp", 0.08), "The marsh takes in whatever flows to it.");
		law("l1", "Law of Flame", "離", "li", 1, new String[]{"yin"}, Fx.of("burn", 0.05, "atk", 0.05), "Flame that clings and keeps burning.");
		law("l2", "Law of Light", "離", "li", 2, new String[]{"l1"}, Fx.of("crit", 0.04, "ins", 0.06), "Clarity: see the seam before you strike it.");
		law("l3", "Law of the Furnace", "離", "li", 3, new String[]{"l2"}, Fx.of("cdmg", 0.25, "alch", 0.04), "Fire that refines instead of consuming.");
		law("z1", "Law of Lightning", "震", "zhen", 1, new String[]{"yang"}, Fx.of("spd", 0.06, "dmg", 0.04, "lr", 0.02), "The first glimpse of what lightning is.");
		law("z2", "Law of the Thunderclap", "震", "zhen", 2, new String[]{"z1"}, Fx.of("stun", 0.04, "dmg", 0.06), "The shock that rouses everything asleep.");
		law("z3", "Punishment Lightning", "震", "zhen", 3, new String[]{"z2"}, Fx.of("lr", 0.05, "absorb", 0.06), "Heaven's own judgement, wielded by you.");
		law("k1", "Law of Bearing", "坤", "kun", 1, new String[]{"yin"}, Fx.of("hp", 0.12), "The earth carries all things and complains of none.");
		law("k2", "Law of Nourishment", "坤", "kun", 2, new String[]{"k1"}, Fx.of("regen", 0.008, "qi", 0.05), "Whatever is planted, the earth feeds.");
		law("k3", "Law of Gravity", "坤", "kun", 3, new String[]{"k2"}, Fx.of("def", 0.12, "eatk", 0.04), "Everything falls towards you.");
		law("g1", "Law of Stillness", "艮", "gen", 1, new String[]{"yang"}, Fx.of("dr", 0.05, "ins", 0.04), "Keep still, and the blow passes by.");
		law("g2", "Law of the Peak", "艮", "gen", 2, new String[]{"g1"}, Fx.of("def", 0.15, "hp", 0.04), "The patience of stone.");
		law("g3", "Law of Boundaries", "艮", "gen", 3, new String[]{"g2"}, Fx.of("freeze", 0.03, "dr", 0.03, "press", 0.05), "A mountain is where one thing ends and another begins.");
		law("w1", "Law of Flowing Water", "坎", "kan", 1, new String[]{"yang"}, Fx.of("ins", 0.08, "qi", 0.03), "Water finds every path.");
		law("w2", "Law of Cold", "坎", "kan", 2, new String[]{"w1"}, Fx.of("freeze", 0.03, "eatk", 0.05), "Cold that slows every motion.");
		law("w3", "Law of Danger", "坎", "kan", 3, new String[]{"w2"}, Fx.of("dodge", 0.05, "crit", 0.03), "The abyss: feel the blow before it is thrown.");
		law("x1", "Law of Wind", "巽", "xun", 1, new String[]{"yin"}, Fx.of("dodge", 0.04, "spd", 0.04), "Never where the blow lands.");
		law("x2", "Law of Penetration", "巽", "xun", 2, new String[]{"x1"}, Fx.of("pen", 0.10), "The gentle wind enters every crack.");
		law("x3", "Law of Growth", "巽", "xun", 3, new String[]{"x2"}, Fx.of("qi", 0.06, "regen", 0.006), "Wood that returns after every winter.");
		law("dao_qian", "Dao of Heaven", "乾", "qian", 4, new String[]{"q1", "q2", "q3"}, Fx.of("atk", 0.15, "dmg", 0.10, "lr", 0.05), "The creative force: strength that never tires.");
		law("dao_dui", "Dao of the Lake", "兌", "dui", 4, new String[]{"d1", "d2", "d3"}, Fx.of("loot", 0.15, "ls", 0.05, "qi", 0.06), "Joy shared, and joy returned.");
		law("dao_li", "Dao of Fire", "離", "li", 4, new String[]{"l1", "l2", "l3"}, Fx.of("burn", 0.08, "cdmg", 0.30, "crit", 0.03), "Brightness that clings to all it touches.");
		law("dao_zhen", "Dao of Thunder", "震", "zhen", 4, new String[]{"z1", "z2", "z3"}, Fx.of("absorb", 0.06, "spd", 0.08, "dmg", 0.06), "The first movement of spring.");
		law("dao_kun", "Dao of Earth", "坤", "kun", 4, new String[]{"k1", "k2", "k3"}, Fx.of("hp", 0.20, "def", 0.10, "dr", 0.03), "The receptive force: devotion that bears all things.");
		law("dao_gen", "Dao of the Mountain", "艮", "gen", 4, new String[]{"g1", "g2", "g3"}, Fx.of("def", 0.18, "dr", 0.04, "hp", 0.06), "Stillness at the right time, and movement at the right time.");
		law("dao_kan", "Dao of Water", "坎", "kan", 4, new String[]{"w1", "w2", "w3"}, Fx.of("ins", 0.12, "eatk", 0.06, "regen", 0.005), "Water flows through danger and loses nothing of itself.");
		law("dao_xun", "Dao of Wind", "巽", "xun", 4, new String[]{"x1", "x2", "x3"}, Fx.of("spd", 0.08, "pen", 0.10, "dodge", 0.03), "Gentle and unceasing, it enters everywhere.");
		// The martial twins: Intents, bought with Comprehension that fighting earns.
		intent("i_taiji", "Taiji Intent", "太極", 0, new String[]{}, Fx.of("dr", 0.04, "ls", 0.02), "Yield and return. The root of every intent.");
		intent("i_body", "Body Intent", "體", 1, new String[]{"i_taiji"}, Fx.of("hp", 0.12, "def", 0.06), "The body itself becomes the weapon and the wall.");
		intent("i_fist", "Fist Intent", "拳", 1, new String[]{"i_taiji"}, Fx.of("atk", 0.08, "stun", 0.03), "One fist, struck ten thousand times.");
		intent("i_palm", "Palm Intent", "掌", 2, new String[]{"i_fist"}, Fx.of("dmg", 0.06, "eatk", 0.04), "The open hand that turns a blow aside.");
		intent("i_blade", "Blade Intent", "刀", 2, new String[]{"i_body"}, Fx.of("dmg", 0.08, "cdmg", 0.10), "A blade's intent is to cut once and finish.");
		intent("i_spear", "Spear Intent", "槍", 3, new String[]{"i_palm"}, Fx.of("pen", 0.12, "spd", 0.04), "The point that enters where nothing else can.");
		intent("i_sword", "Sword Intent", "劍", 3, new String[]{"i_blade"}, Fx.of("crit", 0.05, "cdmg", 0.25), "Ten thousand cuts make one sword.");
	}
	private static void law(String id, String name, String han, String tri, int tier, String[] pre, Fx fx, String desc) {
		LAWS.put(id, new Law(id, name, han, tri, tier, pre, fx, desc, false));
	}
	private static void intent(String id, String name, String han, int tier, String[] pre, Fx fx, String desc) {
		LAWS.put(id, new Law(id, name, han, null, tier, pre, fx, desc, true));
	}
	public static List<Law> lawsFor(boolean martial) {
		List<Law> out = new ArrayList<>();
		for (Law l : LAWS.values()) if (l.martial == martial) out.add(l);
		return Collections.unmodifiableList(out);
	}
}
