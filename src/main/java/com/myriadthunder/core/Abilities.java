package com.myriadthunder.core;

import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Phase;
import com.myriadthunder.core.Data.Polarity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The abilities of v6 (contents section 5): about 80, replacing the four fixed skills. Each has a kind, a phase, a
 * polarity, a cooldown, a status and a mastery from 1 to 10 that rises with use. Abilities not named in the contents
 * file are proposals ({@link Ability#proposal}), listed for Daniel.
 */
public final class Abilities {
	private Abilities() {}

	public enum Kind { STRIKE, AREA, WARD, BUFF, MOVEMENT, ULTIMATE;
		public String id() { return name().toLowerCase(); }
		/** Share of the qi reserve one cast costs. */
		public double cost() { return switch (this) { case STRIKE -> 0.15; case AREA -> 0.25; case WARD, BUFF -> 0.20; case MOVEMENT -> 0.10; case ULTIMATE -> 0.45; }; }
	}

	/**
	 * el: the element (null for the neutral and Taiji ones). phaseRule: "el" (the element's phase), "root" (the best of
	 * your root's phases against the target), "art" (your root's first element), "taiji" (every phase) or "none".
	 * mult: damage as a multiple of your attack (0 for none). p: kind-specific numbers (radius, hits, chain, range,
	 * absorb, dr, dur, dmg, spd, move, heal, reflect, hpcost, dist).
	 */
	public record Ability(String id, String name, String han, Kind kind, Element el, String phaseRule, Polarity pol, double cd, double mult,
			String status, int stacks, Fx p, String text, boolean proposal, boolean martial) {
		public String key() { return Lang.NS + "ability." + id; }
		public String textKey() { return Lang.NS + "ability." + id + ".text"; }
		public double param(String k, double def) { return p.map().containsKey(k) ? p.get(k) : def; }
		public boolean taiji() { return "taiji".equals(phaseRule); }
		/** The element id used for art and grouping: the element, "taiji" or "none". */
		public String elId() { return el != null ? el.id() : taiji() ? "taiji" : "none"; }
	}

	public static final Map<String, Ability> ALL = new LinkedHashMap<>();
	public static final int[] SLOTS = {4, 5, 6};          // slots at the start, at Core Formation, at Nascent Soul (or their martial equals)
	public static final int MAX_SLOTS = 6, MAX_MASTERY = 10;
	public static final double MASTERY_DMG = 0.05, MASTERY_CD = 0.02;
	public static final double COMBO_WINDOW = 3.0, COMBO_DMG = 0.40;
	/** Casts needed for each mastery level (from 1 to 2, 2 to 3, ...). */
	public static int usesFor(int lvl) { return 10 + 12 * (lvl - 1) * lvl / 2; }

	/** The five phase combos: cast a phase, then within 3 seconds the phase it generates. */
	public record Combo(String id, String name, Phase from, Phase to) { public String key() { return Lang.NS + "combo." + id; } }
	public static final List<Combo> COMBOS = List.of(
		new Combo("wildfire", "Wildfire", Phase.WOOD, Phase.FIRE),
		new Combo("magma", "Magma Seal", Phase.FIRE, Phase.EARTH),
		new Combo("ironmountain", "Iron Mountain", Phase.EARTH, Phase.METAL),
		new Combo("mercury", "Mercury Tide", Phase.METAL, Phase.WATER),
		new Combo("springrain", "Spring Rain", Phase.WATER, Phase.WOOD));

	/** The combo that casting {@code now} after {@code before} sets off, or null. Taiji abilities count as every phase. */
	public static Combo combo(Phase before, boolean beforeTaiji, Phase now, boolean nowTaiji) {
		for (Combo k : COMBOS) {
			boolean a = beforeTaiji || k.from == before, b = nowTaiji || k.to == now;
			if (a && b && (before != null || beforeTaiji) && (now != null || nowTaiji)) return k;
		}
		return null;
	}

	static {
		Element M = Element.METAL, W = Element.WOOD, A = Element.WATER, F = Element.FIRE, E = Element.EARTH, L = Element.LIGHTNING, N = Element.WIND, I = Element.ICE;
		Kind S = Kind.STRIKE, R = Kind.AREA, D = Kind.WARD, B = Kind.BUFF, V = Kind.MOVEMENT, U = Kind.ULTIMATE;
		Polarity yin = Polarity.YIN, yang = Polarity.YANG, bal = Polarity.BALANCED;
		// the four skills of v5, now the first abilities of the starter method
		add("palm", "Palm Strike", "掌", S, null, "root", bal, 5, 3.5, null, 0, Fx.of(), "A palm of condensed qi for 350% of attack.", false, false);
		add("art", "Element Art", "術", S, null, "art", bal, 12, 6, "art", 1, Fx.of(), "Your root's first element unleashed for 600% of attack, with that element's status.", false, false);
		add("bell", "Golden Bell", "鐘", D, M, "el", yin, 20, 0, null, 0, Fx.of("absorb", 0.40, "dur", 6), "A bell of qi that absorbs damage equal to 40% of your health for 6 seconds.", false, false);
		add("wrath", "Thunder Wrath", "雷", U, L, "el", yang, 30, 12, "paralyse", 3, Fx.of(), "Heavenly lightning for 1200% of attack, with three rolls to paralyse.", false, false);

		// Metal: precision and armour break
		add("abil_golden_edge", "Golden Edge Slash", "金刃", S, M, "el", yang, 6, 3.8, "sunder", 2, Fx.of(), "A cut of metal qi for 380% of attack and 2 Sunder.", true, false);
		add("abil_thousand_blades", "Thousand Blade Storm", "千刃", R, M, "el", yang, 14, 2.6, "sunder", 1, Fx.of("radius", 4), "Blades of qi strike every foe within 4 blocks for 260% and 1 Sunder.", true, false);
		add("abil_iron_skin", "Iron Skin", "鐵膚", D, M, "el", yang, 20, 0, null, 0, Fx.of("absorb", 0.25, "dr", 0.15, "dur", 6), "Absorbs 25% of your health and cuts damage taken by 15% for 6 seconds.", true, false);
		add("abil_sword_qi_arc", "Sword Qi Crescent", "劍氣", S, M, "el", yang, 9, 4.5, "sunder", 3, Fx.of("range", 16), "A crescent of sword qi that flies 16 blocks for 450% and 3 Sunder.", true, false);
		add("abil_metal_resonance", "Metal Resonance", "金鳴", B, M, "el", yang, 24, 0, null, 0, Fx.of("crit", 0.15, "dur", 10), "Your qi rings like a struck blade: +15% critical chance for 10 seconds.", true, false);
		add("abil_flash_step", "Flashing Edge Step", "閃刃", V, M, "el", yang, 8, 2.0, "sunder", 1, Fx.of("dist", 6), "Dash 6 blocks, cutting every foe you pass for 200% and 1 Sunder.", true, false);
		add("abil_heaven_splitting_sword", "Heaven-Splitting Sword", "裂天劍", U, M, "el", yang, 45, 12, "sunder", 5, Fx.of("range", 10), "One sword that splits the sky: 1200% and 5 Sunder.", true, false);

		// Wood: growth and sustain
		add("abil_thorn_bind", "Thorn Bind", "棘縛", S, W, "el", yang, 6, 3.2, "entangle", 1, Fx.of("heal", 0.05), "Thorns for 320% that Entangle, and heal you for 5% of your health.", true, false);
		add("abil_verdant_burst", "Verdant Burst", "青爆", R, W, "el", yang, 14, 2.4, "entangle", 1, Fx.of("radius", 4), "Living wood bursts from the ground: 240% to foes within 4 blocks, with Entangle.", true, false);
		add("abil_bark_ward", "Ancient Bark Ward", "古木", D, W, "el", yang, 20, 0, null, 0, Fx.of("absorb", 0.30, "regen", 0.02, "dur", 6), "Absorbs 30% of your health and heals 2% each second for 6 seconds.", true, false);
		add("abil_vine_lash", "Vine Lash", "藤鞭", S, W, "el", yang, 8, 3.6, "entangle", 1, Fx.of("range", 12, "pull", 1), "A vine for 360% that reaches 12 blocks, Entangles and pulls.", true, false);
		add("abil_spring_renewal", "Spring Renewal", "回春", B, W, "el", yang, 28, 0, null, 0, Fx.of("heal", 0.20, "dur", 5), "Heals 20% of your health over 5 seconds.", true, false);
		add("abil_root_step", "Root-Walking Step", "行根", V, W, "el", yang, 10, 1.5, "entangle", 1, Fx.of("dist", 7), "Travel 7 blocks through the roots, entangling foes where you rise.", true, false);
		add("abil_world_tree", "Descent of the World Tree", "世界樹", U, W, "el", yang, 45, 10, "entangle", 1, Fx.of("radius", 6, "heal", 0.15), "The world tree descends: 1000% to foes within 6 blocks, and you heal 15%.", true, false);

		// Water: control and counter
		add("abil_tidal_palm", "Tidal Palm", "潮掌", S, A, "el", yin, 6, 3.4, "chill", 1, Fx.of(), "A palm like a breaking wave for 340% that Chills.", true, false);
		add("abil_whirlpool", "Whirlpool Prison", "漩渦", R, A, "el", yin, 14, 2.2, "chill", 1, Fx.of("radius", 5, "pull", 1), "Draws foes within 5 blocks inwards for 220% and Chills them.", true, false);
		add("abil_water_mirror", "Water Mirror", "水鏡", D, A, "el", yin, 20, 0, null, 0, Fx.of("absorb", 0.30, "reflect", 0.20, "dur", 6), "Absorbs 30% of your health and returns 20% of every blow for 6 seconds.", true, false);
		add("abil_rain_needles", "Rain of Needles", "雨針", R, A, "el", yin, 12, 2.8, "chill", 1, Fx.of("radius", 4, "range", 12), "Needles of rain fall around the target: 280% within 4 blocks.", true, false);
		add("abil_still_heart", "Still Heart", "靜心", B, A, "el", yin, 26, 0, null, 0, Fx.of("dr", 0.20, "cleanse", 1, "dur", 8), "Clears your ailments and cuts damage taken by 20% for 8 seconds.", true, false);
		add("abil_flowing_step", "Flowing Water Step", "流步", V, A, "el", yin, 8, 0, null, 0, Fx.of("dist", 8), "Flow 8 blocks like water around a stone.", true, false);
		add("abil_great_flood", "Great Flood of Kan", "大洪", U, A, "el", yin, 45, 10, "chill", 1, Fx.of("radius", 7), "A flood for 1000% to foes within 7 blocks, all of them Chilled.", true, false);

		// Fire: burst and damage over time
		add("abil_blazing_lotus", "Blazing Lotus Palm", "炎蓮", S, F, "el", yang, 6, 3.6, "burn", 2, Fx.of(), "A lotus of flame for 360% and 2 Burn.", true, false);
		add("abil_sun_palm", "Sun Palm", "日掌", S, F, "el", yang, 6, 4.2, "burn", 2, Fx.of(), "A palm of sunfire for 420% of attack and 2 Burn.", false, false);
		add("abil_flame_ring", "Ring of Flame", "火環", R, F, "el", yang, 12, 2.6, "burn", 1, Fx.of("radius", 4), "A ring of fire for 260% to foes within 4 blocks, and 1 Burn.", true, false);
		add("abil_overheat", "Overheat", "過熱", B, F, "el", yang, 30, 0, null, 0, Fx.of("hpcost", 0.10, "dmg", 0.50, "dur", 6), "Spend 10% of your health for +50% damage for 6 seconds.", false, false);
		add("abil_scorching_aura", "Scorching Aura", "灼氣", B, F, "el", yang, 24, 0, "burn", 1, Fx.of("radius", 4, "dur", 8), "For 8 seconds, every foe within 4 blocks gains 1 Burn each second.", false, false);
		add("abil_ember_dash", "Ember Dash", "燼衝", V, F, "el", yang, 8, 1.8, "burn", 1, Fx.of("dist", 6), "Dash 6 blocks through your foes for 180% and 1 Burn.", true, false);
		add("abil_great_sun_descends", "Great Sun Descends", "大日降", U, F, "el", yang, 45, 11, "burn", 3, Fx.of("radius", 6), "A sun falls: 1100% and 3 Burn to foes within 6 blocks.", false, false);

		// Earth: defence and weight
		add("abil_mountain_seal", "Mountain Seal", "山印", S, E, "el", yin, 7, 3.4, "stagger", 1, Fx.of("absorb", 0.10, "dur", 6), "A seal for 340% that Staggers, and a shield of 10% of your health.", true, false);
		add("abil_quake_stomp", "Quaking Stomp", "震地", R, E, "el", yin, 14, 2.4, "stagger", 1, Fx.of("radius", 4), "Shake the ground: 240% to foes within 4 blocks, all Staggered.", true, false);
		add("abil_stone_bulwark", "Stone Bulwark", "石壁", D, E, "el", yin, 22, 0, null, 0, Fx.of("absorb", 0.45, "dur", 6), "A wall of stone qi that absorbs 45% of your health for 6 seconds.", true, false);
		add("abil_boulder_fist", "Boulder Fist", "巨石拳", S, E, "el", yin, 10, 4.4, "stagger", 1, Fx.of(), "A fist like a falling boulder for 440% that Staggers.", true, false);
		add("abil_earth_heart", "Earthen Heart", "地心", B, E, "el", yin, 26, 0, null, 0, Fx.of("dr", 0.15, "steady", 1, "dur", 10), "Root yourself: damage taken -15% and no knockback for 10 seconds.", true, false);
		add("abil_ground_shift", "Ground-Shifting Step", "移地", V, E, "el", yin, 10, 1.6, "stagger", 1, Fx.of("dist", 5), "The ground carries you 5 blocks and throws your foes off balance.", true, false);
		add("abil_five_peaks", "Five Peaks Suppress", "五嶽鎮", U, E, "el", yin, 45, 11, "stagger", 1, Fx.of("radius", 6), "Five mountains fall: 1100% to foes within 6 blocks, all Staggered.", true, false);

		// Lightning: speed and chain
		add("abil_thunder_spear", "Thunder Spear", "雷槍", S, L, "el", yang, 6, 4.0, "paralyse", 1, Fx.of("range", 16), "A spear of lightning thrown 16 blocks for 400%, with a roll to paralyse.", true, false);
		add("abil_chain_lightning", "Chain Lightning", "連雷", S, L, "el", yang, 10, 3.2, "paralyse", 1, Fx.of("chain", 3, "range", 12), "Lightning for 320% that leaps to 3 more foes at 70% each.", true, false);
		add("abil_thunder_armour", "Thunder Armour", "雷甲", D, L, "el", yang, 20, 0, "paralyse", 1, Fx.of("absorb", 0.25, "thorns", 1, "dur", 6), "Absorbs 25% of your health for 6 seconds; whoever strikes you may be paralysed.", true, false);
		add("abil_lightning_step", "Lightning Step", "雷步", V, L, "el", yang, 6, 0, null, 0, Fx.of("dist", 10), "Cross 10 blocks in a flash.", true, false);
		add("abil_storm_drum", "Storm Drum", "雷鼓", R, L, "el", yang, 14, 2.6, "paralyse", 1, Fx.of("radius", 5), "A drumroll of thunder for 260% to foes within 5 blocks, each with a roll to paralyse.", true, false);
		add("abil_thunder_heart", "Thunder Heart", "雷心", B, L, "el", yang, 24, 0, null, 0, Fx.of("spd", 0.20, "dur", 10), "Your heart beats with thunder: +20% attack speed for 10 seconds.", true, false);

		// Wind: evasion and many hits
		add("abil_gale_blades", "Gale Blades", "風刃", S, N, "el", yin, 6, 1.3, "gale", 1, Fx.of("hits", 3), "Three blades of wind for 130% each, with Gale.", true, false);
		add("abil_cyclone", "Cyclone", "旋風", R, N, "el", yin, 14, 2.2, "gale", 1, Fx.of("radius", 4, "lift", 1), "A cyclone throws foes within 4 blocks into the air for 220%, with Gale.", true, false);
		add("abil_wind_veil", "Wind Veil", "風幕", D, N, "el", yin, 20, 0, null, 0, Fx.of("dodge", 0.30, "dur", 6), "+30% dodge for 6 seconds.", true, false);
		add("abil_drifting_leaf", "Drifting Leaf Step", "飄葉", V, N, "el", yin, 8, 0, null, 0, Fx.of("dist", 9, "glide", 1), "Drift 9 blocks and fall like a leaf.", true, false);
		add("abil_slipstream", "Slipstream Surge", "順風", B, N, "el", yin, 24, 0, null, 0, Fx.of("spd", 0.15, "move", 0.30, "dur", 8), "+15% attack speed and +30% movement for 8 seconds.", true, false);
		add("abil_wind_lance", "Piercing Wind Lance", "風槍", S, N, "el", yin, 9, 4.0, "gale", 1, Fx.of("range", 16, "pierce", 1), "A lance of wind that pierces every foe in a line of 16 blocks for 400%.", true, false);
		add("abil_heavenly_tempest", "Heavenly Tempest", "天罡風", U, N, "el", yin, 45, 10, "gale", 1, Fx.of("radius", 6, "lift", 1), "A tempest for 1000% to foes within 6 blocks, with Gale.", true, false);

		// Ice: freeze and shatter
		add("abil_frost_lotus", "Frost Lotus", "霜蓮", S, I, "el", yin, 6, 3.4, "frost", 2, Fx.of(), "A lotus of ice for 340% and 2 Frost.", true, false);
		add("abil_ice_shards", "Ice Shard Volley", "冰片", R, I, "el", yin, 12, 2.4, "frost", 1, Fx.of("radius", 4, "range", 10), "A volley of shards for 240% around the target, and 1 Frost.", true, false);
		add("abil_glacier_ward", "Glacier Ward", "冰壁", D, I, "el", yin, 20, 0, "frost", 1, Fx.of("absorb", 0.35, "thorns", 1, "dur", 6), "Absorbs 35% of your health for 6 seconds; whoever strikes you gains Frost.", true, false);
		add("abil_frozen_lake_step", "Frozen Lake Step", "冰湖", V, I, "el", yin, 9, 1.4, "frost", 1, Fx.of("dist", 7), "Skate 7 blocks, leaving Frost on every foe you pass.", true, false);
		add("abil_cold_moon", "Cold Moon Focus", "寒月", B, I, "el", yin, 26, 0, "frost", 1, Fx.of("onhit", 1, "dur", 8), "For 8 seconds every hit you land adds 1 Frost.", true, false);
		add("abil_shattering_palm", "Shattering Palm", "碎冰掌", S, I, "el", yin, 8, 3.0, "frost", 1, Fx.of("frozen", 2.0), "A palm for 300%, doubled against a frozen foe.", true, false);
		add("abil_eternal_winter", "Eternal Winter", "永冬", U, I, "el", yin, 45, 9, "frost", 5, Fx.of("radius", 6), "Winter without end: 900% and 5 Frost (a freeze) to foes within 6 blocks.", true, false);

		// Taiji: count as every phase, learned only in the Taiji state
		add("abil_taiji_palm", "Taiji Palm", "太極掌", S, null, "taiji", bal, 7, 4.0, null, 0, Fx.of(), "Yin and yang turn in one palm for 400%. Counts as every phase.", true, false);
		add("abil_yin_yang_turn", "Turning of Yin and Yang", "陰陽轉", D, null, "taiji", bal, 22, 0, null, 0, Fx.of("absorb", 0.30, "reflect", 0.30, "dur", 6), "Absorbs 30% of your health and turns 30% of every blow back for 6 seconds.", true, false);
		add("abil_two_forms", "Two Forms Return to One", "兩儀", B, null, "taiji", bal, 30, 0, null, 0, Fx.of("heal", 0.15, "cleanse", 1, "dmg", 0.15, "dur", 8), "Clears your ailments, heals 15% and adds 15% damage for 8 seconds.", true, false);
		add("abil_supreme_ultimate", "Supreme Ultimate Fist", "太極拳", U, null, "taiji", bal, 50, 13, null, 0, Fx.of(), "The fist of the Supreme Ultimate for 1300%. Counts as every phase.", true, false);

		// the body: martial arts, any root
		add("abil_iron_fist", "Iron Fist Barrage", "鐵拳", S, null, "root", bal, 6, 1.0, null, 0, Fx.of("hits", 4), "Four fists for 100% each.", true, true);
		add("abil_tiger_roar", "Tiger Roar", "虎嘯", R, null, "root", yang, 16, 1.8, "stagger", 1, Fx.of("radius", 5, "weaken", 1), "A roar for 180% that Staggers and weakens foes within 5 blocks.", true, true);
		add("abil_golden_body", "Golden Body", "金身", D, null, "root", bal, 24, 0, null, 0, Fx.of("absorb", 0.40, "dr", 0.20, "dur", 6), "Absorbs 40% of your health and cuts damage taken by 20% for 6 seconds.", true, true);
		add("abil_crushing_palm", "Mountain-Crushing Palm", "碎山掌", S, null, "root", bal, 12, 5.0, null, 0, Fx.of(), "A palm that cracks mountains: 500%.", true, true);
		add("abil_light_body", "Light Body Art", "輕功", V, null, "none", bal, 6, 0, null, 0, Fx.of("dist", 8, "glide", 1), "Leap 8 blocks and land light as a feather.", true, true);
		add("abil_blood_surge", "Blood Surge", "血湧", B, null, "none", yang, 30, 0, null, 0, Fx.of("hpcost", 0.05, "dmg", 0.30, "dur", 8), "Spend 5% of your health for +30% damage for 8 seconds.", true, true);
		add("abil_hundred_steps", "Hundred Steps Divine Fist", "百步神拳", U, null, "root", bal, 45, 14, null, 0, Fx.of("range", 16), "A fist that strikes from a hundred steps away: 1400%.", true, true);

		// plain arts every cultivator can learn
		add("abil_qi_bolt", "Qi Bolt", "氣彈", S, null, "root", bal, 4, 2.8, null, 0, Fx.of("range", 16), "A bolt of qi thrown 16 blocks for 280%.", true, false);
		add("abil_qi_shield", "Qi Shield", "氣盾", D, null, "none", bal, 18, 0, null, 0, Fx.of("absorb", 0.25, "dur", 6), "Absorbs 25% of your health for 6 seconds.", true, false);
		add("abil_spirit_sense", "Spirit Sense", "神識", B, null, "none", bal, 30, 0, null, 0, Fx.of("reveal", 24, "crit", 0.05, "dur", 15), "Your senses spread 24 blocks: foes glow, and +5% critical chance for 15 seconds.", true, false);
		Sects.abilities();
		Stories.arts();   // 2.4.39: the arts the stories teach
	}

	static void add(String id, String name, String han, Kind kind, Element el, String phaseRule, Polarity pol, double cd, double mult,
			String status, int stacks, Fx p, String text, boolean proposal, boolean martial) {
		Ability a = new Ability(id, name, han, kind, el, phaseRule, pol, cd, mult, status, stacks, p, text, proposal, martial);
		ALL.put(id, a);
		Lang.def(a.key(), name);
		Lang.def(a.textKey(), text);
	}

	public static Ability get(String id) { return id == null ? null : ALL.get(id); }

	/** Every ability of an element (for the gate: at least six each). */
	public static List<Ability> ofElement(Element e) {
		List<Ability> out = new ArrayList<>();
		for (Ability a : ALL.values()) if (a.el == e) out.add(a);
		return Collections.unmodifiableList(out);
	}

	/** The phase a cast strikes with against a target of phase {@code target}, for a cultivator with these root elements. */
	public static Phase phaseOf(Ability a, List<Element> root, Phase target) {
		switch (a.phaseRule) {
			case "el": return a.el == null ? null : a.el.phase;
			case "art": return root.isEmpty() ? null : root.get(0).phase;
			case "root": case "taiji": {
				Phase best = null; double bm = -1;
				if (a.taiji()) { for (Phase p : Phase.values()) { double m = Data.phaseMult(p, target); if (m > bm) { bm = m; best = p; } } return best; }
				for (Element e : root) { double m = Data.phaseMult(e.phase, target); if (m > bm) { bm = m; best = e.phase; } }
				return best;
			}
			default: return null;
		}
	}

	/** The status a cast applies: the ability's own, or for Element Art the status of the root's first element. */
	public static String statusOf(Ability a, List<Element> root) {
		if ("art".equals(a.status)) return root.isEmpty() ? null : root.get(0).status;
		return a.status;
	}

	public static String elementOf(Ability a, List<Element> root) {
		if ("art".equals(a.phaseRule)) return root.isEmpty() ? "none" : root.get(0).id();
		return a.elId();
	}

	public static double cooldown(Ability a, int mastery) { return a.cd * (1 - MASTERY_CD * (Math.max(1, mastery) - 1)); }
	public static double masteryMult(int mastery) { return 1 + MASTERY_DMG * (Math.max(1, mastery) - 1); }
}
