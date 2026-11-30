package com.myriadthunder.core;

import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Path;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The 24 physiques of v6 (contents section 6): the body you are born with, rolled beside the spirit root. Pure rules:
 * the numbers fold into {@link Rules#derive}, the named rules land in {@code D.rules} for the fight code to read.
 * Ids follow the id contract (brief section 1.8).
 */
public final class Physiques {
	private Physiques() {}

	public enum Rarity {
		COMMON("Common", 0.60, 0xb9bbd6), UNCOMMON("Uncommon", 0.28, 0x7fd8b0), RARE("Rare", 0.10, 0x6cb8ff), LEGENDARY("Legendary", 0.02, 0xf2c76b);
		public final String label; public final double p; public final int color;
		Rarity(String label, double p, int color) { this.label = label; this.p = p; this.color = color; }
		public String id() { return name().toLowerCase(); }
		public String key() { return Lang.NS + "rarity." + id(); }
	}

	/**
	 * path: "any", "martial" (Martial Artist only), "qi" (a path that gathers Qi), "dual" (Dual only). el: the element
	 * whose rules it bends, or null. fx: numbers scaled by purity (good ones only). draw: drawbacks, never scaled.
	 * rules: named rules (see the end of this file for their meaning).
	 */
	public record Phys(String id, String name, String han, Rarity rarity, String path, Element el, Fx fx, Fx draw, List<String> rules,
			String text, String drawText, boolean proposal) {
		public String key() { return Lang.NS + "physique." + id; }
		public String effectKey() { return Lang.NS + "physique." + id + ".effect"; }
		public String drawKey() { return Lang.NS + "physique." + id + ".drawback"; }
	}

	public static final Map<String, Phys> ALL = new LinkedHashMap<>();
	public static final int MAX_PURITY = 5;
	public static final double PURITY_STEP = 0.25, DORMANT = 0.20;
	/** Purity points needed for purity 2, 3, 4 and 5. */
	public static final double[] PURITY_AT = {0, 0, 2, 5, 9, 14};
	/** Twin Path Body: what each ladder costs, and how fast it levels. */
	public static final double TWIN_COST = 0.5, TWIN_RATE = 0.65;
	/** Purity points from a Body Tempering Pill, and how much more each grade above Low gives. */
	public static final double TEMPER_PILL = 1.0, TEMPER_GRADE = 0.5;

	static {
		Rarity C = Rarity.COMMON, U = Rarity.UNCOMMON, R = Rarity.RARE, L = Rarity.LEGENDARY;
		Element M = Element.METAL, W = Element.WOOD, A = Element.WATER, F = Element.FIRE, E = Element.EARTH, T = Element.LIGHTNING, N = Element.WIND, I = Element.ICE;
		add("ordinary", "Ordinary Body", "凡體", C, "any", null, Fx.of("xp", 0.10), Fx.of(), List.of("reroll1"), "+10% to all experience", "None", false);
		add("ironbone", "Iron Bone Body", "鐵骨", U, "any", null, Fx.of("hp", 0.20, "mxp", 0.15), Fx.of("qi", -0.05), List.of(), "+20% health, +15% martial experience", "-5% cultivation", false);
		add("spiritsensing", "Spirit-Sensing Body", "靈感", U, "any", null, Fx.of("ins", 0.10, "field", 0.10), Fx.of("hp", -0.10), List.of("selfcult25"), "+10% insight, the qi around you is 10% richer, and you gather a quarter of your meditating rate even when not cultivating", "-10% health", false);
		add("herbkin", "Herb-Kin Body", "藥體", U, "any", null, Fx.of("alch", 0.10, "pill", 0.10), Fx.of("atk", -0.10), List.of(), "+10% alchemy success, and pills are 10% stronger", "-10% attack", false);
		add("goldenbone", "Golden Bone Body", "金骨", U, "any", M, Fx.of("cdmg", 0.20), Fx.of("hp", -0.05), List.of("sunder12"), "Metal: +20% critical damage, Sunder stacks to 12", "-5% health", true);
		add("woodspirit", "Wood Spirit Body", "木靈", U, "any", W, Fx.of("regen", 0.01), Fx.of("spd", -0.05), List.of("growth55"), "Wood: +1% health regeneration per second, Growth caps at +55%", "-5% attack speed", true);
		add("profoundwater", "Profound Water Body", "玄水", U, "any", A, Fx.of("ins", 0.10), Fx.of("atk", -0.05), List.of("tide30"), "Water: Tide stores 30%, +10% insight", "-5% attack", true);
		add("firespirit", "Fire Spirit Body", "火靈", U, "any", F, Fx.of("alch", 0.05), Fx.of("def", -0.05), List.of("burncap6"), "Fire: Burn stacks to 6, +5% alchemy success", "-5% defence", true);
		add("greatearth", "Great Earth Body", "厚土", U, "any", E, Fx.of("def", 0.15), Fx.of("move", -0.05), List.of("bulwark20"), "Earth: +15% defence, Bulwark adds 20% of defence", "-5% speed", true);
		add("thunderspirit", "Thunder Spirit Body", "雷靈", U, "any", T, Fx.of("spd", 0.05), Fx.of("hp", -0.05), List.of("paralyse20"), "Lightning: Paralyse chance 20%, +5% attack speed", "-5% health", true);
		add("windspirit", "Wind Spirit Body", "風靈", U, "any", N, Fx.of("dodge", 0.06), Fx.of("def", -0.08), List.of("slip8"), "Wind: +6% dodge, Slipstream lasts 8 s", "-8% defence", true);
		add("icesoul", "Ice Soul Body", "冰魄", U, "any", I, Fx.of(), Fx.of("spd", -0.05), List.of("frost4", "shatter80"), "Ice: Frost freezes at 4 stacks, Shatter +80%", "-5% attack speed", true);
		add("nineyang", "Nine Yang Body", "九陽", R, "any", null, Fx.of("atk", 0.30), Fx.of(), List.of("burnhit", "yangbound", "refuseyin"), "+30% attack, Burn on every hit", "Balance cannot fall below +40, and Yin methods are refused", false);
		add("nineyin", "Nine Yin Meridians", "九陰", R, "any", null, Fx.of("def", 0.30, "ls", 0.05), Fx.of(), List.of("yinbound", "refuseyang"), "+30% defence, 5% life drain", "Balance cannot rise above -40, and Yang methods are refused", false);
		add("innatesword", "Innate Sword Body", "劍體", R, "any", null, Fx.of("weapon", 0.40), Fx.of(), List.of("swordlayers", "notalisman"), "+40% weapon damage, and sword methods level twice as fast", "Talisman slot disabled", false);
		add("thundertempered", "Thunder-Tempered Body", "雷體", R, "any", null, Fx.of("tribheal", 0.20, "press", 0.10), Fx.of(), List.of("beastdef"), "Tribulations heal 20% of the damage they deal, and realm pressure weighs 10% less", "-15% defence against beasts", false);
		add("asurablood", "Asura Blood Body", "修羅", R, "any", null, Fx.of("rage", 0.40, "ragespd", 0.20), Fx.of(), List.of("healcut", "asuradrift"), "Berserk: below 50% health, +40% attack and +20% speed", "-20% healing. Taiji drifts 1 toward Yang per kill.", true);
		add("evergreenlife", "Evergreen Longevity Body", "長生", R, "any", null, Fx.of("life", 0.50), Fx.of("atk", -0.10), List.of("injuryfast"), "+50% lifespan, and injuries heal twice as fast", "-10% attack", true);
		add("heavenfavoured", "Heaven-Favoured Body", "天運", R, "any", null, Fx.of("loot", 0.25), Fx.of(), List.of("finer", "tribmore"), "+25% luck, encounter rewards one grade finer", "10% more tribulation strikes", true);
		add("severed", "Severed Meridians", "絕脈", R, "martial", null, Fx.of("mxp", 0.20, "perk", 0.50), Fx.of(), List.of("noqi"), "+20% martial experience, and every martial perk is 50% stronger", "Cannot gather Qi at all, so the martial path is required", false);
		add("chaos", "Primordial Chaos Body", "混沌", L, "any", null, Fx.of(), Fx.of(), List.of("noclash", "allphase", "chaosqi", "selfcult50"), "No Clash between phases, every phase counts for combos, and you gather half your meditating rate even when not cultivating", "Steps need 30% more Qi before Core Formation", false);
		add("heavendao", "Heavenly Dao Body", "道體", L, "qi", null, Fx.of("lawcut", 0.30, "press", 0.10), Fx.of(), List.of("daodrift", "martialcap4", "selfcult50"), "Balance drifts to Taiji by itself, Laws cost 30% less, realm pressure weighs 10% less, and you gather half your meditating rate even when not cultivating", "No martial realms above Peak Master", false);
		add("vajrabody", "Indestructible Vajra Body", "金剛", L, "martial", null, Fx.of("mxp", 0.20, "dr", 0.30), Fx.of(), List.of("nocore", "selfcult50"), "+20% martial experience, damage taken -30%, and your body trains at half its meditating rate even when you are not training", "Cannot form a golden core", false);
		add("twinpath", "Twin Path Body", "雙修", L, "dual", null, Fx.of(), Fx.of(), List.of("twin"), "Both paths cost half", "Both paths level at 65%", true);
	}

	private static void add(String id, String name, String han, Rarity r, String path, Element el, Fx fx, Fx draw, List<String> rules, String text, String drawText, boolean proposal) {
		Phys p = new Phys(id, name, han, r, path, el, fx, draw, rules, text, drawText, proposal);
		ALL.put(id, p);
		Lang.def(p.key(), name);
		Lang.def(p.effectKey(), text);
		Lang.def(p.drawKey(), drawText);
	}

	static void init() {
		for (Rarity r : Rarity.values()) Lang.def(r.key(), r.label);
		Lang.def(Lang.NS + "physique.unknown", "Unknown body");
		String P = Lang.NS;
		Lang.def(P + "physique.awake", "Your blood wakes: you were born with the %s.");
		Lang.def(P + "physique.purity", "Your body grows purer: purity %s.");
		Lang.def(P + "item.temper.done", "The pill tempers your body.");
		Lang.def(P + "why.physique.awake", "Your body is already awake.");
		Lang.def(P + "why.physique.temper.dormant", "Your body sleeps: wake it before you temper it.");
		Lang.def(P + "why.physique.temper.max", "Your body is as pure as it can be.");
		Lang.def(P + "why.physique.noroll", "You have no free roll of your body.");
		Lang.def(P + "why.path.body", "Your %s allows only the %s.");
		Lang.def(P + "physique.title", "Physique");
		Lang.def(P + "physique.purity.line", "Purity %s of 5");
		Lang.def(P + "physique.effect.line", "Gift: %s");
		Lang.def(P + "physique.drawback.line", "Drawback: %s");
		Lang.def(P + "physique.path.line", "Allows only the %s");
		Lang.def(P + "physique.roll", "Free roll");
		Lang.def(P + "physique.purity.how", "Each level above 1 makes its gifts 25% stronger. Body Tempering Pills, martial breakthroughs and Body Trials raise it.");
		Lang.def(P + "physique.roll.tip", "Your body from before v6 was set as an Ordinary Body. Roll once: a rarer body replaces it, a lesser one is ignored.");
		Lang.def(P + "physique.odds", "Odds this life: Common %s, Uncommon %s, Rare %s, Legendary %s");
		Lang.def(P + "physique.reveal", "Body: %s");
		Lang.def(P + "physique.unknown.text", "Something sleeps in your blood. It wakes at Qi Building (or Second-Rate), through an encounter, or with a Bloodline Awakening Pill.");
	}

	public static Phys get(String id) { return id == null ? null : ALL.get(id); }

	/** The physique in force: null while dormant. */
	public static Phys active(Cultivator c) { return c.physDormant ? null : get(c.phys); }

	/** Which paths a physique allows. */
	public static boolean allows(Phys p, Path path) {
		if (p == null) return true;
		return switch (p.path) {
			case "martial" -> path == Path.MARTIAL;
			case "qi" -> path.qi();
			case "dual" -> path == Path.DUAL;
			default -> true;
		};
	}

	/** The only path a physique allows, or null when it leaves a choice. */
	public static Path locked(Phys p) {
		if (p == null) return null;
		return switch (p.path) { case "martial" -> Path.MARTIAL; case "dual" -> Path.DUAL; default -> null; };
	}

	/* ===================================================================== rolling */

	/** The rarity odds for a cultivator: each past life adds 1% to Rare and 0.25% to Legendary, up to double. */
	public static double[] odds(int lives) {
		int past = Math.max(0, lives - 1);
		double rare = Math.min(2 * Rarity.RARE.p, Rarity.RARE.p + 0.01 * past);
		double leg = Math.min(2 * Rarity.LEGENDARY.p, Rarity.LEGENDARY.p + 0.0025 * past);
		double unc = Rarity.UNCOMMON.p;
		return new double[]{1 - unc - rare - leg, unc, rare, leg};
	}

	public static Rarity rollRarity(int lives, Random rng) {
		double[] o = odds(lives);
		double x = rng.nextDouble();
		for (int i = 0; i < o.length; i++) { if (x < o[i]) return Rarity.values()[i]; x -= o[i]; }
		return Rarity.COMMON;
	}

	/** Roll a body for a cultivator: rarity, then one of that rarity the given path allows (any path when null). */
	public static void roll(Cultivator c, Path path, Random rng) {
		Rarity r = rollRarity(c.lives, rng);
		List<Phys> pool = new ArrayList<>();
		for (Phys p : ALL.values()) if (p.rarity == r && (path == null || allows(p, path))) pool.add(p);
		if (pool.isEmpty()) pool.add(ALL.get("ordinary"));
		Phys p = pool.get(rng.nextInt(pool.size()));
		c.phys = p.id;
		c.physDormant = (r == Rarity.RARE || r == Rarity.LEGENDARY) && rng.nextDouble() < DORMANT;
		c.physPurity = 0;
		bound(c);
	}

	/** At creation: a fresh roll beside the root; Ordinary Body gives one extra reroll, once. */
	public static void rollAtCreation(Cultivator c, Random rng) {
		roll(c, null, rng);
		if ("ordinary".equals(c.phys) && !c.physBonusReroll && c.entry == Entry.OLD) { c.physBonusReroll = true; c.rerolls++; }   // 2.4.54: no rerolls in a new life
	}

	/**
	 * The free roll a v5 cultivator keeps: a new body the current path allows, taken only if it is at least as rare as
	 * the one you have. Returns the encoded message.
	 */
	public static String freeRoll(Cultivator c, Random rng) {
		if (c.physFree <= 0) return Lang.dk(Lang.NS + "why.physique.noroll", "You have no free roll of your body.");
		c.physFree--;
		Phys old = get(c.phys);
		String oldId = c.phys; boolean oldDormant = c.physDormant; double oldPur = c.physPurity;
		roll(c, c.path(), rng);
		Phys now = get(c.phys);
		if (old != null && now.rarity.ordinal() < old.rarity.ordinal()) {
			String rolled = now.id;
			c.phys = oldId; c.physDormant = oldDormant; c.physPurity = oldPur;
			bound(c);
			return Lang.dk(Lang.NS + "physique.roll.kept", "Your blood stirs (%s) but settles back. You keep your %s.", Lang.k(get(rolled).key()), Lang.k(old.key()));
		}
		c.chronicle.add("Life " + c.lives + ": your body revealed itself as " + (c.physDormant ? "something still asleep" : now.name()) + ".");
		return c.physDormant ? Lang.dk(Lang.NS + "physique.roll.dormant", "Something stirs in your blood, then sleeps again: an Unknown body.")
			: Lang.dk(Lang.NS + "physique.roll.new", "Your blood answers: %s.", Lang.k(now.key()));
	}

	/** Wake a dormant body. Returns true if it was asleep. */
	public static boolean awaken(Cultivator c) {
		if (!c.physDormant) return false;
		c.physDormant = false;
		Phys was = get(c.phys);
		if (was != null && c.created && !allows(was, c.path())) {
			// a body that would forbid the path already walked wakes as another of its rarity that allows it
			List<Phys> pool = new ArrayList<>();
			for (Phys q : ALL.values()) if (q.rarity == was.rarity && allows(q, c.path())) pool.add(q);
			if (!pool.isEmpty()) c.phys = pool.get(Math.floorMod(c.phys.hashCode() + c.lives, pool.size())).id;
		}
		bound(c);
		Phys p = get(c.phys);
		if (p != null) c.chronicle.add("Life " + c.lives + ": your body awoke as " + p.name() + ".");
		return true;
	}

	/** Purity 1 to 5 from purity points. */
	public static int purity(Cultivator c) {
		int p = 1;
		for (int i = 2; i <= MAX_PURITY; i++) if (c.physPurity >= PURITY_AT[i]) p = i;
		return p;
	}

	/** Add purity points (Body Tempering Pills, martial realms, Body Trials). Returns true when the level rose. */
	public static boolean addPurity(Cultivator c, double pts) {
		int before = purity(c);
		c.physPurity = Math.min(PURITY_AT[MAX_PURITY], c.physPurity + pts);
		return purity(c) > before;
	}

	/** Raise purity one whole level (Dragon Blood, Body Trials, Heaven-Defying encounters). Returns true if it rose. */
	public static boolean purityLevel(Cultivator c) {
		int p = purity(c);
		if (p >= MAX_PURITY) return false;
		return addPurity(c, PURITY_AT[p + 1] - c.physPurity);
	}

	/** Keep the balance inside a physique's bounds (Nine Yang, Nine Yin). */
	public static void bound(Cultivator c) {
		Phys p = active(c);
		if (p == null) return;
		if (p.rules.contains("yangbound")) c.taiji = Math.max(40, c.taiji);
		if (p.rules.contains("yinbound")) c.taiji = Math.min(-40, c.taiji);
	}

	/** Fold the body's effects into derive: good effects scaled by purity, drawbacks as they are. */
	static void fold(Cultivator c, Rules.Bag fx, Set<String> rules) {
		Phys p = active(c);
		if (p == null) return;
		double m = 1 + PURITY_STEP * (purity(c) - 1);
		for (var e : p.fx.map().entrySet()) fx.add(e.getKey(), e.getValue() * m);
		for (var e : p.draw.map().entrySet()) fx.add(e.getKey(), e.getValue());
		rules.addAll(p.rules);
		rules.add("phys_" + p.id);
	}

	/** Does the body refuse a method of this polarity? */
	public static String refuses(Cultivator c, Data.Polarity pol) {
		Phys p = active(c);
		if (p == null) return null;
		if (pol == Data.Polarity.YIN && p.rules.contains("refuseyin")) return Lang.dk(Lang.NS + "why.method.nineyang", "Your Nine Yang Body refuses a Yin method.");
		if (pol == Data.Polarity.YANG && p.rules.contains("refuseyang")) return Lang.dk(Lang.NS + "why.method.nineyin", "Your Nine Yin Meridians refuse a Yang method.");
		return null;
	}

	/*
	 * Rules: reroll1 (one more reroll at creation), sunder12, growth55, tide30, burncap6, bulwark20, paralyse20, slip8,
	 * frost4, shatter80 (element rules bent), burnhit (every hit Burns), yangbound / yinbound and refuseyin / refuseyang
	 * (Nine Yang and Nine Yin), swordlayers (sword methods level twice as fast), notalisman, beastdef (+15% from beasts),
	 * healcut (healing -20%), asuradrift (+1 Yang per kill), injuryfast, finer (encounters, wave 5), tribmore (+10% strikes),
	 * noqi (Severed Meridians), noclash, allphase, chaosqi (+30% Qi per step before Core Formation), daodrift (the balance
	 * walks to the centre), martialcap4 (no martial realm above Peak Master), nocore (no golden core), twin (Twin Path).
	 * Numbers: xp (all experience), field (qi density), pill, weapon, tribheal, rage and ragespd (below half health),
	 * perk (martial perks), lawcut, move.
	 */
}
