package com.myriadthunder.core;

import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Polarity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What every v6 sect gives its own (contents section 7, release 2.4.2): a signature method, free on joining and for
 * members only (leave, and you keep your layers but cannot pass layer 6); a signature ability at layer 6 of it; and a
 * sect treasure at Core Disciple, bound to the sect and dormant once you leave. The legacy Tiger-Crane Dojo has none.
 * Grades, abilities and treasure effects are proposals, listed in the handoff.
 */
public final class Sects {
	private Sects() {}

	static final String P = Lang.NS + "sig.";
	/** The balance bot's sect report waives the entry conditions (not the realms), to weigh the sects themselves. */
	static volatile boolean waiveEntry;
	public static final int CAP_IF_LEFT = 6;

	public enum Kind { OPEN, UNORTHODOX, HIDDEN, LEGACY;
		public String id() { return name().toLowerCase(); }
		/** The grade of the signature method: Yellow for the open sects, Mystic for the unorthodox, Earth for the hidden ones (joined later). */
		int grade() { return switch (this) { case OPEN -> 1; case UNORTHODOX -> 2; default -> 3; }; }
	}

	/**
	 * One sect's signature. path: "qi", "martial" or "dual" (who may practise the method). g3, g9: the abilities of
	 * layers 3 and 9 (layer 6 is the signature ability). treasure: its name, effects while you belong to the sect, and
	 * what they read as.
	 */
	public record Sig(String sect, Kind kind, Polarity pol, String path, String method, String methodHan, Fx side, String g3, String g9, String capText, Fx capFx,
			String treasure, Fx treasureFx, String treasureText) {
		public String methodId() { return "sig_" + sect; }
		public String abilityId() { return "sig_" + sect; }
		public String treasureKey() { return P + "treasure." + sect; }
		public String treasureTextKey() { return P + "treasure." + sect + ".text"; }
	}

	public static final Map<String, Sig> ALL = new LinkedHashMap<>();
	private static final Polarity YIN = Polarity.YIN, YANG = Polarity.YANG, BAL = Polarity.BALANCED;

	static {
		Kind O = Kind.OPEN, U = Kind.UNORTHODOX, H = Kind.HIDDEN;
		sig("thunder", O, YANG, "qi", "Nine Heavens Thunder Scripture", "九天雷經", Fx.of("lr", 0.06, "spd", 0.04), "abil_thunder_spear", "abil_thunder_heart",
			"+8% tribulation resistance.", Fx.of("lr", 0.08), "Thunder-Calling Banner", Fx.of("lr", 0.10, "dmg", 0.05), "+10% tribulation resistance, +5% damage");
		sig("furnace", O, YANG, "qi", "Furnace Heart Method", "爐心法", Fx.of("alch", 0.06, "atk", 0.04), "abil_blazing_lotus", "abil_scorching_aura",
			"+8% alchemy success.", Fx.of("alch", 0.08), "Nine-Dragon Furnace", Fx.of("alch", 0.10, "brew", 0.30), "+10% alchemy success, pills brew 30% faster");
		sig("sword", O, YANG, "dual", "Myriad Swords Return", "萬劍歸宗", Fx.of("atk", 0.06, "crit", 0.03), "abil_sword_qi_arc", "abil_metal_resonance",
			"+10% critical damage.", Fx.of("cdmg", 0.10), "Sword Embryo", Fx.of("atk", 0.04), "+4% attack, and 2% more for each realm you reach (up to +24%): a weapon that levels with you");
		sig("frost", O, YIN, "qi", "Frozen Heart Sutra", "冰心經", Fx.of("def", 0.06, "freeze", 0.02), "abil_frost_lotus", "abil_cold_moon",
			"+8% insight.", Fx.of("ins", 0.08), "Frost Jade Bed", Fx.of("qi", 0.08, "def", 0.05), "+8% cultivation, +5% defence");
		sig("verdant", O, BAL, "qi", "Evergreen Breath", "長青息", Fx.of("hp", 0.06, "regen", 0.002), "abil_thorn_bind", "abil_bark_ward",
			"+10% lifespan.", Fx.of("life", 0.10), "Eternal Spring Seed", Fx.of("regen", 0.004, "life", 0.10), "+0.4% health regeneration per second, +10% lifespan");
		sig("ironmountain", O, YIN, "martial", "Mountain-Bearing Fist", "負山拳", Fx.of("def", 0.06, "hp", 0.06), "abil_boulder_fist", "abil_earth_heart",
			"+10% martial experience.", Fx.of("mxp", 0.10), "Mountain Gauntlets", Fx.of("atk", 0.08, "def", 0.08), "+8% attack and defence");
		sig("bloodmoon", U, YIN, "dual", "Blood Refining Art", "煉血術", Fx.of("atk", 0.08, "ls", 0.02), "abil_tidal_palm", "abil_whirlpool",
			"+3% lifesteal.", Fx.of("ls", 0.03), "Blood Lotus", Fx.of("ls", 0.03, "atk", 0.05), "+3% lifesteal, +5% attack");
		sig("poison", U, YIN, "qi", "Myriad Venom Canon", "萬毒經", Fx.of("eatk", 0.04, "alch", 0.04), "abil_thorn_bind", "abil_verdant_burst",
			"Enemies deal 5% less damage.", Fx.of("eatk", 0.05), "Gu Mother Worm", Fx.of("eatk", 0.05, "alch", 0.05), "Enemies deal 5% less damage, +5% alchemy success");
		sig("soul", U, YIN, "qi", "Soul-Severing Scripture", "斷魂經", Fx.of("pen", 0.06, "crit", 0.03), "abil_golden_edge", "abil_metal_resonance",
			"+8% armour penetration.", Fx.of("pen", 0.08), "Soul Bell", Fx.of("pen", 0.08, "stun", 0.02), "+8% armour penetration, +2% stun chance");
		sig("wind", U, BAL, "dual", "Free Wind Steps", "逍遙風步", Fx.of("dodge", 0.04, "spd", 0.04), "abil_gale_blades", "abil_slipstream",
			"+5% dodge.", Fx.of("dodge", 0.05), "Wind-Walking Boots", Fx.of("dodge", 0.05, "spd", 0.05), "+5% dodge, +5% attack speed");
		sig("vajra", H, YANG, "martial", "Indestructible Vajra Sutra", "金剛不壞經", Fx.of("dr", 0.05, "hp", 0.08), "abil_golden_body", "abil_crushing_palm",
			"+8% damage reduction.", Fx.of("dr", 0.08), "Vajra Prayer Beads", Fx.of("dr", 0.06, "hp", 0.08), "+6% damage reduction, +8% health");
		sig("cauldron", H, BAL, "dual", "Heaven and Earth Furnace Art", "天地爐訣", Fx.of("alch", 0.06, "alchq", 0.10), "abil_flame_ring", "abil_great_sun_descends",
			"Pills of a higher grade 15% more often.", Fx.of("alchq", 0.15), "Heavenly Cauldron", Fx.of("alchq", 0.20, "alch", 0.05), "Pills of a higher grade 20% more often, +5% alchemy success");
		sig("bagua", H, BAL, "qi", "Eight Trigrams Mind Method", "八卦心法", Fx.of("ins", 0.08, "lawcut", 0.05), "abil_taiji_palm", "abil_yin_yang_turn",
			"Laws cost 8% less insight.", Fx.of("lawcut", 0.08), "Bagua Mirror", Fx.of("ins", 0.10, "lawcut", 0.05), "+10% insight, laws cost 5% less");
		sig("evergreen", H, YIN, "qi", "Long Life Scripture", "長生經", Fx.of("life", 0.08, "regen", 0.002), "abil_spring_renewal", "abil_world_tree",
			"+10% lifespan.", Fx.of("life", 0.10), "Peach of Ten Thousand Years", Fx.of("life", 0.15, "regen", 0.003), "+15% lifespan, +0.3% health regeneration per second");
		sig("starpalace", H, YANG, "qi", "Star-Swallowing Canon", "吞星經", Fx.of("qi", 0.05, "ins", 0.05), "abil_thousand_blades", "abil_heaven_splitting_sword",
			"+8% damage.", Fx.of("dmg", 0.08), "Star Map", Fx.of("ins", 0.08, "qi", 0.08), "+8% cultivation and insight");
		sig("taijisword", H, BAL, "dual", "Taiji Sword Art", "太極劍法", Fx.of("atk", 0.06, "crit", 0.03), "abil_taiji_palm", "abil_supreme_ultimate",
			"+10% critical damage.", Fx.of("cdmg", 0.10), "Yin-Yang Sword Pair", Fx.of("atk", 0.06, "crit", 0.04, "cdmg", 0.10), "+6% attack, +4% critical chance, +10% critical damage");
		sig("phoenix", H, YANG, "dual", "Nirvana Fire Scripture", "涅槃火經", Fx.of("atk", 0.06, "hp", 0.06), "abil_blazing_lotus", "abil_great_sun_descends",
			"+8% tribulation resistance.", Fx.of("lr", 0.08), "Phoenix Feather", Fx.of("hp", 0.10, "burn", 0.02, "lr", 0.05), "+10% health, +2% burn, +5% tribulation resistance");
		sig("dragon", H, YANG, "martial", "Dragon Elephant Prajna", "龍象般若", Fx.of("hp", 0.08, "atk", 0.06), "abil_boulder_fist", "abil_hundred_steps",
			"+10% martial experience.", Fx.of("mxp", 0.10), "Dragon Pearl", Fx.of("hp", 0.08, "mxp", 0.10, "def", 0.05), "+8% health, +10% martial experience, +5% defence");
	}

	private static void sig(String sect, Kind kind, Polarity pol, String path, String method, String han, Fx side, String g3, String g9, String capText, Fx capFx,
			String treasure, Fx tfx, String ttext) {
		ALL.put(sect, new Sig(sect, kind, pol, path, method, han, side, g3, g9, capText, capFx, treasure, tfx, ttext));
	}

	public static Sig of(String sect) { return sect == null ? null : ALL.get(sect); }
	public static Kind kind(String sect) { Sig s = of(sect); return s == null ? Kind.LEGACY : s.kind; }

	/** The signature abilities, granted at layer 6 (called from the Abilities table). */
	static void abilities() {
		Abilities.Kind S = Abilities.Kind.STRIKE, R = Abilities.Kind.AREA, D = Abilities.Kind.WARD, B = Abilities.Kind.BUFF, U = Abilities.Kind.ULTIMATE;
		Element M = Element.METAL, W = Element.WOOD, A = Element.WATER, F = Element.FIRE, E = Element.EARTH, L = Element.LIGHTNING, N = Element.WIND, I = Element.ICE;
		ab("thunder", "Heaven's Judgement Bolt", "天罰雷", U, L, "el", YANG, 40, 11, "paralyse", 3, Fx.of("range", 16), "Heaven passes judgement: a bolt thrown 16 blocks for 1100%, with three rolls to paralyse.", false);
		ab("furnace", "Pill Flame Burst", "丹焰爆", R, F, "el", YANG, 16, 3.0, "burn", 2, Fx.of("radius", 5), "Pill fire bursts from you: 300% and 2 Burn to foes within 5 blocks.", false);
		ab("sword", "Ten Thousand Swords Rain", "萬劍雨", U, M, "el", YANG, 45, 11, "sunder", 3, Fx.of("radius", 6, "range", 12), "Ten thousand swords fall around the target: 1100% and 3 Sunder within 6 blocks.", false);
		ab("frost", "Glacial Prison", "冰獄", R, I, "el", YIN, 20, 2.4, "frost", 5, Fx.of("radius", 5), "A prison of glacier ice: 240% and 5 Frost (a freeze) to foes within 5 blocks.", false);
		ab("verdant", "Spring Rebirth Bloom", "春生花", B, W, "el", BAL, 40, 0, null, 0, Fx.of("heal", 0.35, "cleanse", 1, "regen", 0.02, "dur", 6), "Spring returns: clears your ailments and heals 35% of your health over 6 seconds.", false);
		ab("ironmountain", "Collapsing Mountain Fist", "崩山拳", S, E, "el", YIN, 14, 6.0, "stagger", 2, Fx.of(), "A fist that brings the mountain down: 600% and a heavy Stagger.", true);
		ab("bloodmoon", "Crimson Moon Harvest", "血月收", R, A, "el", YIN, 18, 2.8, "chill", 1, Fx.of("radius", 5, "heal", 0.10), "The crimson moon reaps: 280% to foes within 5 blocks, Chilled, and you heal 10%.", false);
		ab("poison", "Hundred Poison Mist", "百毒霧", R, W, "el", YIN, 18, 2.4, "poison", 2, Fx.of("radius", 5, "weaken", 1), "A mist of a hundred poisons: 240% and 2 Poison to foes within 5 blocks, and they are weakened.", false);
		ab("soul", "Soul Reaper's Toll", "攝魂鐘", S, M, "el", YIN, 12, 5.0, "sunder", 2, Fx.of("range", 12), "A bell tolls for one soul, 12 blocks away: 500% and 2 Sunder.", false);
		ab("wind", "Thousand Mile Gust", "千里風", Abilities.Kind.MOVEMENT, N, "el", BAL, 10, 2.0, "gale", 1, Fx.of("dist", 14, "glide", 1), "Ride the wind 14 blocks, striking every foe you pass for 200% with Gale.", false);
		ab("vajra", "Vajra Subduing Palm", "降魔掌", S, E, "el", YANG, 14, 5.5, "stagger", 1, Fx.of("absorb", 0.20, "dur", 6), "A palm that subdues demons: 550% that Staggers, and a shield of 20% of your health.", true);
		ab("cauldron", "Cauldron Suppression", "鼎鎮", U, F, "el", BAL, 45, 11, "burn", 3, Fx.of("radius", 6), "A cauldron the size of a hall descends: 1100% and 3 Burn to foes within 6 blocks.", false);
		ab("bagua", "Bagua Formation", "八卦陣", D, null, "taiji", BAL, 30, 0, null, 0, Fx.of("absorb", 0.35, "reflect", 0.25, "dr", 0.10, "dur", 8), "Eight trigrams turn around you: absorbs 35% of your health, returns 25% of every blow and cuts damage by 10% for 8 seconds.", false);
		ab("evergreen", "Withering Spring", "枯春", R, W, "el", YIN, 20, 3.0, "entangle", 1, Fx.of("radius", 6, "heal", 0.10, "weaken", 1), "Spring withers for your foes: 300% within 6 blocks, Entangled and weakened, and you heal 10%.", false);
		ab("starpalace", "Falling Star Seal", "隕星印", U, M, "el", YANG, 45, 12, "sunder", 3, Fx.of("radius", 5, "range", 16), "A star falls where you point, 16 blocks away: 1200% and 3 Sunder within 5 blocks.", false);
		ab("taijisword", "Yin-Yang Sword Circle", "陰陽劍圈", U, null, "taiji", BAL, 45, 11, null, 0, Fx.of("radius", 5), "Two swords turn a circle of yin and yang: 1100% to foes within 5 blocks. Counts as every phase.", false);
		ab("phoenix", "Phoenix Ascends", "鳳凰升", U, F, "el", YANG, 50, 10, "burn", 3, Fx.of("radius", 6, "heal", 0.20), "The phoenix rises from you: 1000% and 3 Burn to foes within 6 blocks, and you heal 20%.", false);
		ab("dragon", "Dragon Elephant Stomp", "龍象踏", R, A, "el", YANG, 16, 3.4, "stagger", 1, Fx.of("radius", 5), "The weight of a dragon and an elephant: 340% to foes within 5 blocks, all Staggered.", true);
	}

	private static void ab(String sect, String name, String han, Abilities.Kind kind, Element el, String rule, Polarity pol, double cd, double mult, String status, int stacks, Fx p, String text, boolean martial) {
		Abilities.add("sig_" + sect, name, han, kind, el, rule, pol, cd, mult, status, stacks, p, text, true, martial);
	}

	/** The signature methods (called from the Methods table). Layer 6 grants the signature ability. */
	static void methods() {
		for (Sig s : ALL.values()) {
			Data.Sect S = Data.sect(s.sect);
			int g = s.kind.grade();
			boolean taiji = S.el() == null;
			Methods.add(s.methodId(), s.method, s.methodHan, g, S.el(), s.pol, s.path, null, s.sect, false, taiji, 2 * s.pol.sign, Methods.GRADES[g].qi(), s.side,
				new String[]{s.g3, s.abilityId(), s.g9}, s.capText, s.capFx, null, List.of("signature:" + s.sect), true, null);
		}
	}

	/* ===================================================================== entry (release 2.4.5) */

	public static final int BLOOD_KILLS = 300, POISON_ALCH = 8;
	public static final double SOUL_TAIJI = -60, WIND_SEC = 7200, TAIJI_SEC = 3 * 3600, UNORTHODOX_MERIT = 0.80;
	public static final double AFFINITY_UP = 1.15, AFFINITY_DOWN = 0.90;

	/** null if this cultivator meets the sect's own entry condition (unorthodox and the new hidden sects), else why not. */
	public static String entryWhy(Cultivator c, Data.Sect s) {
		if (waiveEntry) return null;
		return switch (s.id()) {
			case "bloodmoon" -> c.killsAbove >= BLOOD_KILLS ? null : Lang.dk(P + "entry.bloodmoon", "The cult takes those who have slain %s foes above their own realm (you have %s).", BLOOD_KILLS, c.killsAbove);
			case "poison" -> c.alchLvl >= POISON_ALCH ? null : Lang.dk(P + "entry.poison", "The valley takes alchemists of level %s.", POISON_ALCH);
			case "soul" -> c.taiji <= SOUL_TAIJI ? null : Lang.dk(P + "entry.soul", "The hall takes those whose balance has sunk to %s or below (Yin).", (int) SOUL_TAIJI);
			case "wind" -> c.sect == null && c.noSectSec >= WIND_SEC ? null : Lang.dk(P + "entry.wind", "The brotherhood takes those who have belonged to no sect for two hours (%s minutes so far).", (int) Math.floor((c.sect == null ? c.noSectSec : 0) / 60));
			case "taijisword" -> c.taijiHeldSec >= TAIJI_SEC ? null : Lang.dk(P + "entry.taijisword", "The palace opens to one who has held the Taiji balance for three hours unbroken (%s minutes so far).", (int) Math.floor(c.taijiHeldSec / 60));
			case "phoenix" -> fireOnly(c) || "nineyang".equals(c.phys) ? null : Lang.dk(P + "entry.phoenix", "The phoenix answers only a Fire-only root or the Nine Yang Body.");
			default -> null;
		};
	}

	static boolean fireOnly(Cultivator c) {
		List<Element> r = c.rootEls();
		return !r.isEmpty() && r.stream().allMatch(e -> e == Element.FIRE);
	}

	/** Element affinity: +15% to the sect's perks if your root holds its element, -10% if its phase overcomes one of yours. */
	public static double affinity(Cultivator c, Data.Sect s) {
		if (s == null || s.el() == null) return 1;
		List<Element> r = c.rootEls();
		if (r.contains(s.el())) return AFFINITY_UP;
		for (Element e : r) if (Data.phaseMult(s.el().phase, e.phase) >= 1.29) return AFFINITY_DOWN;
		return 1;
	}

	/** Contribution from an open sect is cooler for one who once joined an unorthodox sect. */
	public static double meritMult(Cultivator c) {
		return c.unorthodox && kind(c.sect) == Kind.OPEN ? UNORTHODOX_MERIT : 1;
	}

	/** Counters the entry conditions read, each second of play. */
	static void count(Cultivator c, double dt) {
		if (c.sect == null) c.noSectSec += dt;
		c.taijiHeldSec = Data.taijiBand(c.taiji) == 2 ? c.taijiHeldSec + dt : 0;
	}

	/** Joining: unorthodox sects mark you; leaving resets the sectless clock and remembers the sect. */
	static void joined(Cultivator c, String id) {
		if (kind(id) == Kind.UNORTHODOX) c.unorthodox = true;
		c.noSectSec = 0;
	}

	static void leaving(Cultivator c) {
		if (c.sect != null && !c.left.contains(c.sect)) c.left.add(c.sect);
		c.noSectSec = 0;
	}

	/**
	 * Defection: a member may go straight to their sect's rival by taking a Betrayal mark. The rival keeps half of the
	 * contribution you had; your old sect becomes your enemy. null if allowed now, else why not.
	 */
	public static String whyNotDefect(Cultivator c, Data.Sect to) {
		Data.Sect from = Data.sect(c.sect);
		if (from == null || to == null || !to.id().equals(from.rival())) return Lang.dk(P + "defect.norival", "Only the sworn rival of your sect would take a deserter.");
		return null;
	}

	/* ===================================================================== mechanics (release 2.4.5) */

	public static final int STORM_KILLS = 10, STORM_MAX = 3, SWORD_INTENT = 10, PILL_FIRE_EVERY = 5;
	public static final double BLOOD_DEBT = 0.0001, BLOOD_DEBT_MAX = 0.50, SOUL_STRIKE = 0.10, REVERSAL = 0.20, STARFALL = 0.50;
	public static final double GARDEN_SEC = 1200, STILL_MIND_AWAY = 0.35, TRIAL_CD = 3600, EVERGREEN_YEARS = 50, DRAGON_PERKS = 1.10;
	/** 2.4.61 polish (†): Still Mind gathers qi while away at this share (others gather none since 2.4.12); 35% left the Frost Palace 16% fast. */
	public static final double STILL_MIND_QI = 0.10;
	public static final int PILL_FIRE_SLOTS = 2, PILL_REFINE = 3;

	/** Does the cultivator belong to this sect now? */
	public static boolean member(Cultivator c, String sect) { return sect.equals(c.sect); }

	/** The mechanic's name and what it does (lang keys sig.mech.<sect> and .text). */
	public static String mechKey(String sect) { return P + "mech." + sect; }

	/** A kill: Storm Charge and Blood Debt. Returns a message for the player, or null. */
	public static String onKill(Cultivator c) {
		if (member(c, "thunder")) {
			if (++c.stormKills >= STORM_KILLS) {
				c.stormKills = 0;
				if (c.stormCharges < STORM_MAX) { c.stormCharges++; return Lang.k(P + "storm.charged", c.stormCharges); }
			}
		}
		if (member(c, "bloodmoon")) c.bloodDebt = Math.min(BLOOD_DEBT_MAX, c.bloodDebt + BLOOD_DEBT);
		return null;
	}

	/** Storm Charge: a free Thunder Wrath when one is held (no cooldown, no qi). */
	public static boolean useStorm(Cultivator c, String abilityId) {
		if (!"wrath".equals(abilityId) || !member(c, "thunder") || c.stormCharges <= 0) return false;
		c.stormCharges--;
		return true;
	}

	/** Pill Fire: every fifth brew of a Crimson Furnace disciple comes out one grade finer. */
	public static int pillFire(Cultivator c, int grade) {
		if (!member(c, "furnace")) return grade;
		return ++c.sectBrews % PILL_FIRE_EVERY == 0 ? Math.min(3, grade + 1) : grade;
	}

	/** Spirit Garden: herbs grow while you play and while you are away. Returns how many are ready now. */
	public static int garden(Cultivator c, double dt) {
		if (!member(c, "verdant")) return 0;
		c.gardenSec += dt;
		int n = (int) Math.floor(c.gardenSec / GARDEN_SEC);
		c.gardenSec -= n * GARDEN_SEC;
		return n;
	}

	/** Still Mind: methods and insight grow at 35% while away, instead of 25%. */
	public static double awayRate(Cultivator c, double base) { return member(c, "frost") ? STILL_MIND_AWAY : base; }

	/** Still Mind: no qi deviation. */
	public static boolean stillMind(Cultivator c) { return member(c, "frost"); }

	/** Dragon Blood: every martial perk 10% stronger. */
	public static double martialPerks(Cultivator c) { return member(c, "dragon") ? DRAGON_PERKS : 1; }

	/** Starfall: your strongest slotted ability strikes again at half power (an echo from the stars). */
	public static double starfall(Cultivator c, Abilities.Ability a) {
		if (!member(c, "starpalace") || a == null || a.mult() <= 0) return 1;
		double best = 0;
		for (String id : c.abil.slots) { Abilities.Ability b = Abilities.get(id); if (b != null) best = Math.max(best, b.mult()); }
		return a.mult() >= best ? 1 + STARFALL : 1;
	}

	/** Evergreen or Phoenix: refuse a death of old age once a life. Returns the message, or null if death comes. */
	public static String refuseOldAge(Cultivator c, Rules.D d) {
		if (member(c, "evergreen") && !c.deathRefused) {
			c.deathRefused = true;
			c.age = Math.max(0, c.age - EVERGREEN_YEARS);
			return Lang.k(P + "evergreen.refuse");
		}
		if (member(c, "phoenix") && !c.rebirthUsed) {
			c.rebirthUsed = true;
			c.age = Math.max(0, d.lifespan * 0.5);
			return Lang.k(P + "phoenix.age");
		}
		return null;
	}

	/** Phoenix: once a life, a death in battle is a rebirth at full health. */
	public static boolean rebirthInBattle(Cultivator c) {
		if (!member(c, "phoenix") || c.rebirthUsed) return false;
		c.rebirthUsed = true;
		return true;
	}

	/** Dragon Blood: physique purity +1, once. */
	static String dragonBlood(Cultivator c) {
		if (!member(c, "dragon") || c.dragonBlood || c.phys == null) return null;
		c.dragonBlood = true;
		Physiques.purityLevel(c);
		return Lang.k(P + "dragon.blood", Physiques.purity(c));
	}

	/** Body Trials: an Iron Mountain disciple may stand a trial at a trial pillar once an hour. null if allowed, else why not. */
	public static String whyNotTrial(Cultivator c) {
		if (!member(c, "ironmountain")) return Lang.dk(P + "trial.member", "Only disciples of the Iron Mountain Fist Hall stand the Body Trials.");
		if (c.trialCd > 0) return Lang.dk(P + "trial.wait", "Your body still aches from the last trial: %s minutes more.", (int) Math.ceil(c.trialCd / 60));
		return null;
	}

	/** A Body Trial won: purity +1 (or martial experience for one without a physique). */
	public static String trialWon(Cultivator c) {
		c.trialCd = TRIAL_CD;
		if (c.phys != null) { Physiques.purityLevel(c); return Lang.k(P + "trial.purity", Physiques.purity(c)); }
		c.mxp += 500 * Math.pow(1.6, c.ms);
		return Lang.k(P + "trial.mxp");
	}

	/** Pill Refinement (Heavenly Cauldron): three pills of one kind and grade become one of the next grade. */
	public static boolean mayRefine(Cultivator c) { return member(c, "cauldron"); }

	/** Every second of play: the garden, the trial clock, Dragon Blood. */
	static void tickMech(Cultivator c, double dt, Rules.Env env) {
		if (c.trialCd > 0) c.trialCd = Math.max(0, c.trialCd - dt);
		int herbs = garden(c, dt);
		if (herbs > 0) env.onGarden(herbs);
		String m = dragonBlood(c);
		if (m != null) env.msg(m);
	}

	/** Rules the derived bag carries for the server's combat code. */
	static void mechRules(Cultivator c, java.util.Set<String> rules, Rules.Bag fx) {
		if (c.sect == null || of(c.sect) == null) return;
		rules.add("mech_" + c.sect);
		if (member(c, "bloodmoon")) fx.add("atk", c.bloodDebt);
		if (member(c, "furnace")) fx.add("slots", PILL_FIRE_SLOTS);
	}

	static void initMech() {
		String[][] m = {
			{"thunder", "Storm Charge", "Every 10 kills store a free Thunder Wrath (up to 3): cast it with no cooldown and no qi."},
			{"furnace", "Pill Fire", "Two more furnace slots, and every 5th brew comes out one grade finer."},
			{"sword", "Sword Intent", "Each hit adds Sword Intent; at 10 it is released as a rain of swords around your foe."},
			{"frost", "Still Mind", "Immune to qi deviation. While you are away your qi still gathers at 10% (no one else's does), and your methods and insight grow at 35% instead of 25%."},
			{"verdant", "Spirit Garden", "Your spirit garden grows a herb every 20 minutes, while you play and while you are away."},
			{"ironmountain", "Body Trials", "Once an hour, stand a timed trial in the arena (ask the trial keeper or an elder): a win raises physique purity."},
			{"bloodmoon", "Blood Debt", "Each kill adds 0.01% attack for good, up to +50%."},
			{"poison", "Poison", "Every hit leaves a stack of Poison, which ignores defence."},
			{"soul", "Soul Strikes", "A tenth of your damage goes straight to the foe's health, past every shield."},
			{"wind", "Roam", "Twice as many encounters, but no sect home and no sect tasks."},
			{"vajra", "Unbroken", "Survive the first lethal blow of each fight. This stacks with Seated Liberation."},
			{"cauldron", "Pill Refinement", "Sneak and use a Pill Furnace (or a furnace of the alchemy pavilion) holding three pills of one kind and grade: they become one of the next grade."},
			{"bagua", "Divination", "See your next encounter before it comes, and keep it or let it pass (Sect tab)."},
			{"evergreen", "Long Life", "Lifespan +25%, and once a life you refuse death for 50 years."},
			{"starpalace", "Starfall", "Your strongest slotted ability strikes again at half power."},
			{"taijisword", "Reversal", "A fifth of the damage you take turns back on the attacker."},
			{"phoenix", "Rebirth Flame", "Once a life, death in battle or by age restores you to full."},
			{"dragon", "Dragon Blood", "Physique purity +1, and every martial perk 10% stronger."},
		};
		for (String[] x : m) { Lang.def(mechKey(x[0]), x[1]); Lang.def(mechKey(x[0]) + ".text", x[2]); }
		Lang.def(P + "storm.charged", "Storm Charge: %s free Thunder Wrath held.");
		Lang.def(P + "storm.used", "Storm Charge spent: Thunder Wrath falls free.");
		Lang.def(P + "evergreen.refuse", "Your years run out, and you refuse. The Evergreen arts hold death back fifty years, once in this life.");
		Lang.def(P + "phoenix.age", "Your years run out, and the phoenix fire burns you young again. Once in this life.");
		Lang.def(P + "phoenix.battle", "Rebirth Flame: you burn, and rise again whole.");
		Lang.def(P + "vajra.unbroken", "Unbroken: the blow that should have killed you does not.");
		Lang.def(P + "dragon.blood", "Dragon Blood wakes in you: physique purity %s.");
		Lang.def(P + "trial.purity", "Body Trial passed: physique purity %s.");
		Lang.def(P + "trial.mxp", "Body Trial passed: your body hardens.");
		Lang.def(P + "trial.start", "Body Trial: break the trial puppet within 60 seconds.");
		Lang.def(P + "trial.lost", "The trial puppet still stands. Rest an hour, and try again.");
		Lang.def(P + "garden", "Your spirit garden yields %s herbs.");
		Lang.def(P + "sword.rain", "Sword Intent released: a rain of swords.");
		Lang.def(P + "refine.done", "Pill Refinement: three pills become one of %s grade.");
		Lang.def(P + "refine.need", "Hold at least three pills of one kind and grade to refine them.");
		Lang.def(P + "divine.next", "Divination: your next encounter will be %s.");
		Lang.def(P + "divine.none", "Divination: no encounter waits for you yet.");
		Lang.def(P + "divine.skip", "Let it pass");
		Lang.def(P + "divine.skipped", "You let the encounter pass.");
		Lang.def(P + "roam.nohome", "The Wandering Wind has no sect home and sets no tasks.");
		Lang.def(P + "mech.line", "%s: %s");
		Lang.def(P + "mech.held", "Held now: %s.");
		Lang.def(P + "mech.debt", "Now +%s attack.");
		Lang.def(P + "about", "Signature method: %s (ability: %s). Treasure: the %s.");
		String[][] enc = {{"cave_abode", "a sealed cave abode"}, {"elder_legacy", "a dying elder's legacy"}, {"jade_slip", "a jade slip in a beast den"},
			{"inheritance_trial", "an inheritance trial"}, {"heaven_defying", "a Heaven-Defying encounter"}, {"sect_war", "a sect war"}, {"body_trial", "a Body Trial"}};
		for (String[] e : enc) Lang.def(Lang.NS + "encounter." + e[0], e[1]);
		Lang.def(P + "rival.name", "%s disciple");
		Lang.def(P + "rival.patrol", "Disciples of the %s are on the road nearby, and they have seen you.");
		Lang.def(P + "rival.merit", "You defeat a disciple of the %s. Contribution +%s.");
		Lang.def(P + "rival.thanks", "You struck down a raider of the %s. The %s will remember it.");
		Lang.def(P + "rival.flees", "The %s disciple breaks and runs!");
		Lang.def(P + "rival.escaped", "The %s disciple gets away.");
	}

	/* ===================================================================== rules */

	/** Is this a signature method? */
	public static boolean signature(Methods.Method m) { return m != null && m.id().startsWith("sig_") && m.reqSect() != null; }

	/** The highest layer a signature method may reach: 9 for a member, 6 once you have left the sect. */
	public static int cap(Cultivator c, Methods.Method m) {
		return signature(m) && !m.reqSect().equals(c.sect) ? CAP_IF_LEFT : Methods.LAYERS;
	}

	/** On joining, and for members from older saves: the signature method is given free. */
	public static void grant(Cultivator c, Rules.Env env) {
		Sig s = of(c.sect);
		if (s == null || c.methods.known.containsKey(s.methodId())) return;
		Methods.learn(c, s.methodId());
		if (env != null) env.msg(Lang.k(P + "given", Lang.k(Lang.NS + "method." + s.methodId()), Lang.k(Lang.NS + "sect." + s.sect)));
	}

	/** Core Disciple and above earn the sect treasure once; it is kept for life, and wakes only within its own sect. */
	public static boolean earn(Cultivator c, Rules.Env env) {
		Sig s = of(c.sect);
		if (s == null || c.rank < Data.RANK_CORE || c.treasures.contains(s.sect)) return false;
		c.treasures.add(s.sect);
		c.chronicle.add(Lang.say(P + "chronicle", "Life %s: received the %s of %s at %s.", c.lives, s.treasure, Data.sect(s.sect).name(), Rules.hours(c)));
		if (env != null) env.msg(Lang.k(P + "earned", Lang.k(s.treasureKey()), Lang.k(s.treasureTextKey())));
		return true;
	}

	/** The treasure that works now: your own sect's, if you have earned it. */
	public static Sig activeTreasure(Cultivator c) {
		Sig s = of(c.sect);
		return s != null && c.treasures.contains(s.sect) ? s : null;
	}

	/** Treasure effects into the derived bag (the Sword Embryo grows with your realm). */
	static void fold(Cultivator c, Rules.Bag fx) {
		Tune t = Tune.get();
		double tau = Math.max(c.path().qi() ? Math.min(c.r, 11) : 0, c.path().martial() ? t.mTau[Math.min(c.ms, t.mTau.length - 1)] : 0);
		Sig s = activeTreasure(c);
		if (s == null) return;
		for (Map.Entry<String, Double> e : s.treasureFx.map().entrySet()) fx.add(e.getKey(), e.getValue());
		if (s.sect.equals("sword")) fx.add("atk", 0.02 * Math.max(0, Math.min(10, Math.floor(tau))));
	}

	/** One line for the Sect tab: the signature method, its layer, and the treasure. (Nested keys carry no arguments.) */
	public static String line(Cultivator c) {
		Sig s = of(c.sect);
		if (s == null) return null;
		int L = Methods.layer(c, s.methodId());
		String m = Lang.k(Lang.NS + "method." + s.methodId());
		if (c.treasures.contains(s.sect)) return Lang.k(P + "line.has", m, L, Lang.k(s.treasureKey()), Lang.k(s.treasureTextKey()));
		return Lang.k(P + "line.core", m, L, Lang.k(s.treasureKey()));
	}

	/** What right-clicking a treasure item says, for this cultivator. */
	public static String tip(Cultivator c, String sect) {
		Sig s = of(sect);
		if (s == null) return "";
		String t = Lang.k(s.treasureKey()), name = Lang.k(Lang.NS + "sect." + sect);
		if (!c.treasures.contains(sect)) return Lang.k(P + "tip.none", t, name);
		if (sect.equals(c.sect)) return Lang.k(P + "tip.active", t, name, Lang.k(s.treasureTextKey()));
		return Lang.k(P + "tip.dormant", t, name);
	}

	/** Treasures earned in sects you have since left: they sleep. */
	public static List<String> dormant(Cultivator c) {
		return c.treasures.stream().filter(t -> !t.equals(c.sect) && of(t) != null).toList();
	}

	static void init() {
		initMech();
		for (Sig s : ALL.values()) {
			Lang.def(s.treasureKey(), s.treasure);
			Lang.def(s.treasureTextKey(), s.treasureText);
		}
		Lang.def(P + "given", "The sect hands you its signature method, the %s. Only members of %s may learn it; leave, and it stops at layer 6.");
		Lang.def(P + "earned", "As a Core Disciple you receive the sect's treasure, the %s: %s. It is bound to the sect, and sleeps if you leave.");
		Lang.def(P + "line.has", "Signature method: %s, layer %s. Treasure: the %s (%s).");
		Lang.def(P + "line.core", "Signature method: %s, layer %s. Treasure: the %s, earned at Core Disciple.");
		Lang.def(P + "defect.done", "You go over to %s with a Betrayal mark. Half your contribution, %s, goes with you; your old sect will not forget.");
		Lang.def(P + "dormant", "Dormant treasures: %s. They wake only in their own sect.");
		Lang.def(P + "tip.active", "The %s, bound to %s and awake: %s.");
		Lang.def(P + "tip.dormant", "The %s, bound to %s. It sleeps while you are outside the sect.");
		Lang.def(P + "tip.none", "The %s, a treasure of %s earned at Core Disciple. It answers no one else.");
		Lang.def(P + "kind.open", "open");
		Lang.def(P + "kind.unorthodox", "unorthodox");
		Lang.def(P + "kind.hidden", "hidden");
		Lang.def(P + "kind.legacy", "legacy");
	}
	/* ===================================================================== rivals (2.4.5) */

	/** Rival disciples run at a quarter of their health, and leave the field after six minutes (ten in a sect war). */
	public static final double RIVAL_FLEE = 0.25;
	public static final int RIVAL_LIFE = 20 * 360, WAR_LIFE = 20 * 600;
	/** A patrol is weighed every five minutes outside a sect, town or camp, with these odds, and at most once in twenty minutes. */
	public static final int PATROL_EVERY = 20 * 300, PATROL_GAP = 20 * 1200;
	public static final double PATROL_ODDS = 0.30;
	/** How far from a site of the rival sect a road counts as shared ground, and how far from home rivals come raiding. */
	public static final double SHARED_NEAR = 1500, HOME_NEAR = 600;

	/** Contribution for felling a rival disciple: two thirds of a sparring win, half again in a sect war. */
	public static double rivalMerit(double tau, boolean war) {
		return Math.round(2 * Math.pow(1.9, Math.max(1, Math.floor(tau))) * (war ? 1.5 : 1));
	}

	/** A rival disciple's realm: a little below the player's, now and then a little above (roll in [0, 1)). */
	public static double rivalTau(double tau, double roll) { return Math.max(0, tau - 0.8 + roll); }

	/** Two to four disciples to a patrol (roll in [0, 1)). */
	public static int patrolSize(double roll) { return roll < 0.4 ? 2 : roll < 0.85 ? 3 : 4; }

	/** Whether disciples of `rival`, out against the sect `against`, set on this cultivator unprovoked. */
	public static boolean rivalFoe(Cultivator c, String rival, String against) {
		if (rival == null || rival.equals(c.sect)) return false;
		if (c.sect != null && c.sect.equals(against)) return true;
		Data.Sect S = Data.sect(rival);
		return (S != null && c.sect != null && c.sect.equals(S.rival())) || c.rep.getOrDefault(rival, 0.0) <= -20;
	}

	/** Who earns contribution for felling one: a member of the sect it came against, or of its sworn rival. */
	public static boolean paysMerit(Cultivator c, String rival, String against) {
		if (c.sect == null || c.sect.equals(rival)) return false;
		Data.Sect S = Data.sect(rival);
		return c.sect.equals(against) || (S != null && c.sect.equals(S.rival()));
	}

	/** Whether rival patrols may find this cultivator at all: a member of a sect that has a rival, past the first realm. */
	public static boolean patrolled(Cultivator c, double tau) {
		Data.Sect S = c.sect == null ? null : Data.sect(c.sect);
		return S != null && S.rival() != null && (Math.floor(tau) >= 1 || c.martialRealm() >= 1);
	}
}
