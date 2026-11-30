package com.myriadthunder.core;

import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Path;
import com.myriadthunder.core.Data.Polarity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Cultivation methods (contents section 4): one main method sets your cultivation speed and Taiji drift, two supporting
 * arts add passives and abilities (a third slot at Nascent Soul or Treading Heavens), nine layers each, five grades
 * plus Immortal. Every v5 canon is a method with the same id, except the Mystic canon m_earth, whose method id is
 * canon_m_earth because the starter Earth method owns m_earth.
 */
public final class Methods {
	private Methods() {}

	public record Grade(String name, String han, double mult, double qi, int tau, double layerH, int color) {}
	/** qi: cultivation bonus of a main method at layer 9. tau: the realm it suits (above it, layers come at half speed). layerH: hours of practice per layer. */
	public static final Grade[] GRADES = {
		new Grade("Mortal", "凡", 1.0, 0.10, 0, 0.25, 0xb9bbd6),
		new Grade("Yellow", "黃", 1.6, 0.25, 1, 0.5, 0xe6d36b),
		new Grade("Mystic", "玄", 2.56, 0.60, 2, 1.0, 0x7fb8ff),
		new Grade("Earth", "地", 4.1, 1.00, 3, 1.6, 0xd9a35a),
		new Grade("Heaven", "天", 6.55, 1.60, 5, 2.4, 0xff8fc8),
		new Grade("Immortal", "仙", 10.5, 2.40, 7, 3.2, 0xfff2a0),
	};
	public static final int LAYERS = 9, GRANT_A = 3, GRANT_B = 6, GRANT_C = 9;
	public static final double REVERSED = 1200, REVERSED_MULT = 0.5, AUX_RATE = 0.5, UP_MULT = 1.6;
	/** Practice a finished step or martial stage adds to the main method (seconds). */
	public static final double STEP_PRACTICE = 60;

	/**
	 * path: "qi", "martial" or "dual" (anyone). reqEls: the root must hold one of these. reqSect: members only.
	 * taiji: learned only in the Taiji state. centre: drifts the balance toward the centre instead of a pole.
	 * qi: the cultivation bonus at layer 9 as main method. side: passives at layer 9 (main or supporting).
	 * grants: abilities at layers 3, 6, 9. cap: the layer 9 capstone (text, effects, and an optional rule id).
	 */
	public record Method(String id, String name, String han, int grade, Element el, Polarity pol, String path, List<String> reqEls, String reqSect,
			boolean taiji, boolean centre, double drift, double qi, Fx side, String[] grants, String capText, Fx capFx, String capRule,
			List<String> sources, boolean proposal, String canon) {
		public String key() { return Lang.NS + "method." + id; }
		public String capKey() { return Lang.NS + "method." + id + ".capstone"; }
		public Grade gradeOf() { return GRADES[grade]; }
	}

	public static final Map<String, Method> ALL = new LinkedHashMap<>();
	/** The two methods each region master holds in fragments (index by region tier, 1 to 10). */
	public static final String[][] REGION_METHODS = new String[11][];
	public static final int FRAGMENTS = 3;

	static {
		Element M = Element.METAL, W = Element.WOOD, A = Element.WATER, F = Element.FIRE, E = Element.EARTH, L = Element.LIGHTNING, N = Element.WIND, I = Element.ICE;
		// starters (contents section 4, proposals): one per element, the four skills of v5 come from them
		String[][] st = {
			{"metal", "Iron Edge Breathing", "鐵刃息", "abil_golden_edge"}, {"wood", "Green Sprout Breathing", "青芽息", "abil_thorn_bind"},
			{"water", "Still Pool Breathing", "靜水息", "abil_tidal_palm"}, {"fire", "Ember Heart Breathing", "燼心息", "abil_blazing_lotus"},
			{"earth", "Grounded Root Breathing", "厚土息", "abil_mountain_seal"}, {"lightning", "Spark Pulse Breathing", "雷脈息", "abil_thunder_spear"},
			{"wind", "Drifting Leaf Breathing", "飄葉息", "abil_gale_blades"}, {"ice", "Frost Breath Method", "霜息法", "abil_frost_lotus"},
		};
		for (String[] s : st) {
			Element e = Element.byName(s[0]);
			add("m_" + s[0], s[1], s[2], 0, e, e.pol, "dual", List.of(e.name()), null, false, false, e.pol.sign, GRADES[0].qi, e.special.scaledBy(0.25),
				new String[]{"art", s[3], "bell"}, "The Element Art strikes with your root's full purity.", Fx.of("dmg", 0.05), "artpure", List.of("start"), true, null);
		}
		add("m_mortal_body", "Mortal Body Tempering", "凡體鍛", 0, null, Polarity.BALANCED, "martial", null, null, false, false, 0, GRADES[0].qi, Fx.of("hp", 0.05, "def", 0.03),
			new String[]{"abil_iron_fist", "abil_light_body", "abil_golden_body"}, "The body remembers every blow: +5% health.", Fx.of("hp", 0.05), null, List.of("start"), true, null);

		// the v5 canons, now methods with the same ids: the Earth path is Yin and Earth, the Heaven path Yang and Metal (Qian)
		String[][] canonGrants = {
			{"c0", "abil_qi_bolt", "abil_qi_shield", "abil_spirit_sense"},
			{"y_earth", "abil_mountain_seal", "abil_stone_bulwark", "abil_ground_shift"},
			{"y_heaven", "abil_golden_edge", "abil_metal_resonance", "abil_flash_step"},
			{"m_earth", "abil_boulder_fist", "abil_earth_heart", "abil_quake_stomp"},
			{"m_heaven", "abil_sword_qi_arc", "abil_spirit_sense", "abil_thousand_blades"},
			{"e_earth", "abil_quake_stomp", "abil_earth_heart", "abil_five_peaks"},
			{"e_heaven", "abil_thousand_blades", "abil_iron_skin", "abil_heaven_splitting_sword"},
			{"h_earth", "abil_golden_body", "abil_stone_bulwark", "abil_five_peaks"},
			{"h_heaven", "abil_sword_qi_arc", "abil_metal_resonance", "abil_heaven_splitting_sword"},
			{"i_earth", "abil_stone_bulwark", "abil_golden_body", "abil_five_peaks"},
			{"i_heaven", "abil_thunder_heart", "abil_chain_lightning", "wrath"},
		};
		String[] han = {"凡息法", "石根息經", "星光觀經", "負山經", "讀雲經", "地軸心經", "觀天心經", "四柱基經", "萬星經", "仙遺經", "太初雷經"};
		int hi = 0;
		for (String[] g : canonGrants) {
			Data.Canon C = Data.canon(g[0]);
			boolean earth = "Earth".equals(C.path()), heaven = "Heaven".equals(C.path());
			int gr = gradeIndex(C.grade());
			add(ofCanon(C.id()), C.name(), han[hi++], gr, earth ? E : heaven ? M : null, earth ? Polarity.YIN : heaven ? Polarity.YANG : Polarity.BALANCED, "dual", null, null, false, false,
				earth ? -2 : heaven ? 2 : 0, C.qi(), C.side(), new String[]{g[1], g[2], g[3]}, null, Fx.of(), null, List.of(C.id().equals("c0") ? "start" : "library"), false, C.id());
		}
		// each sect's two library methods, of the sect's element
		Map<Element, String[]> elAbil = new LinkedHashMap<>();
		elAbil.put(M, new String[]{"abil_golden_edge", "abil_thousand_blades", "abil_iron_skin", "abil_sword_qi_arc", "abil_metal_resonance", "abil_flash_step", "abil_heaven_splitting_sword"});
		elAbil.put(W, new String[]{"abil_thorn_bind", "abil_verdant_burst", "abil_bark_ward", "abil_vine_lash", "abil_spring_renewal", "abil_root_step", "abil_world_tree"});
		elAbil.put(A, new String[]{"abil_tidal_palm", "abil_whirlpool", "abil_water_mirror", "abil_rain_needles", "abil_still_heart", "abil_flowing_step", "abil_great_flood"});
		elAbil.put(F, new String[]{"abil_blazing_lotus", "abil_flame_ring", "abil_ember_dash", "abil_sun_palm", "abil_scorching_aura", "abil_overheat", "abil_great_sun_descends"});
		elAbil.put(E, new String[]{"abil_mountain_seal", "abil_quake_stomp", "abil_stone_bulwark", "abil_boulder_fist", "abil_earth_heart", "abil_ground_shift", "abil_five_peaks"});
		elAbil.put(L, new String[]{"abil_thunder_spear", "abil_chain_lightning", "abil_thunder_armour", "abil_storm_drum", "abil_lightning_step", "abil_thunder_heart", "wrath"});
		elAbil.put(N, new String[]{"abil_gale_blades", "abil_cyclone", "abil_wind_veil", "abil_wind_lance", "abil_drifting_leaf", "abil_slipstream", "abil_heavenly_tempest"});
		elAbil.put(I, new String[]{"abil_frost_lotus", "abil_ice_shards", "abil_glacier_ward", "abil_shattering_palm", "abil_frozen_lake_step", "abil_cold_moon", "abil_eternal_winter"});
		String[] taijiAbil = {"abil_taiji_palm", "abil_yin_yang_turn", "abil_two_forms", "abil_spirit_sense", "abil_qi_shield", "abil_two_forms", "abil_supreme_ultimate"};
		for (Data.Canon C : Data.CANONS) {
			if (C.sect() == null) continue;
			Data.Sect S = Data.sect(C.sect());
			boolean top = C.id().endsWith("_i");
			String[] pool = S.el() == null ? taijiAbil : elAbil.get(S.el());
			String[] gr = top ? new String[]{pool[1], pool[3], pool[6]} : new String[]{pool[0], pool[2], pool[4]};
			Polarity pol = S.el() == null ? Polarity.BALANCED : S.el().pol;
			add(C.id(), C.name(), S.han() + (top ? "經" : "訣"), gradeIndex(C.grade()), S.el(), pol, "dual", null, S.id(), S.el() == null, S.el() == null, 2 * pol.sign, C.qi(), C.side(),
				gr, null, Fx.of(), null, List.of("sect:" + S.id()), false, C.id());
		}

		// element methods held in fragments by the region masters (proposals, except the Blazing Sun Scripture of the framework)
		el("meth_golden_crow_sword", "Golden Crow Sword Canon", "金烏劍經", 2, M, 3, Fx.of("cdmg", 0.15, "crit", 0.03), "abil_sword_qi_arc", "abil_flash_step", "abil_heaven_splitting_sword", "+5% critical chance.", Fx.of("crit", 0.05), null, true);
		el("meth_white_tiger", "White Tiger Killing Scripture", "白虎殺經", 3, M, 4, Fx.of("atk", 0.12, "pen", 0.08), "abil_thousand_blades", "abil_metal_resonance", "abil_iron_skin", "+20% critical damage.", Fx.of("cdmg", 0.20), null, true);
		el("meth_green_emperor", "Green Emperor Longevity Art", "青帝長生訣", 2, W, 2, Fx.of("regen", 0.004, "hp", 0.08), "abil_bark_ward", "abil_spring_renewal", "abil_root_step", "+0.4% health regeneration per second.", Fx.of("regen", 0.004), null, true);
		el("meth_azure_dragon", "Azure Dragon Scripture", "青龍經", 3, W, 3, Fx.of("atk", 0.08, "hp", 0.10), "abil_vine_lash", "abil_verdant_burst", "abil_world_tree", "+10% damage.", Fx.of("dmg", 0.10), null, true);
		el("meth_still_lake_sutra", "Still Lake Sutra", "靜湖經", 2, A, -3, Fx.of("ins", 0.10, "eatk", 0.03), "abil_water_mirror", "abil_still_heart", "abil_flowing_step", "+10% insight.", Fx.of("ins", 0.10), null, true);
		el("meth_black_tortoise", "Black Tortoise Scripture", "玄武經", 3, A, -4, Fx.of("def", 0.12, "eatk", 0.04), "abil_whirlpool", "abil_rain_needles", "abil_great_flood", "Enemies deal 5% less damage.", Fx.of("eatk", 0.05), null, true);
		el("meth_blazing_sun", "Blazing Sun Scripture", "烈陽經", 2, F, 4, Fx.of("atk", 0.10, "burn", 0.02), "abil_sun_palm", "abil_scorching_aura", "abil_great_sun_descends", "Burn stacks up to 7.", Fx.of(), "burncap7", false);
		el("meth_vermilion_bird", "Vermilion Bird Rebirth Canon", "朱雀經", 3, F, 3, Fx.of("atk", 0.10, "cdmg", 0.10), "abil_blazing_lotus", "abil_flame_ring", "abil_ember_dash", "+10% critical damage.", Fx.of("cdmg", 0.10), null, true);
		el("meth_mountain_king", "Mountain King Body Art", "山王功", 2, E, -3, Fx.of("def", 0.10, "hp", 0.08), "abil_stone_bulwark", "abil_earth_heart", "abil_ground_shift", "+8% defence.", Fx.of("def", 0.08), null, true);
		el("meth_kunlun_foundation", "Kunlun Foundation Canon", "崑崙基經", 3, E, -4, Fx.of("hp", 0.15, "def", 0.08), "abil_boulder_fist", "abil_quake_stomp", "abil_five_peaks", "+10% health.", Fx.of("hp", 0.10), null, true);
		el("meth_purple_thunder", "Purple Thunder Art", "紫雷訣", 2, L, 3, Fx.of("spd", 0.06, "lr", 0.05), "abil_thunder_heart", "abil_lightning_step", "abil_storm_drum", "+5% tribulation resistance.", Fx.of("lr", 0.05), null, true);
		el("meth_nine_heavens_lightning", "Nine Heavens Lightning Scripture", "九天雷經", 3, L, 4, Fx.of("dmg", 0.08, "lr", 0.06), "abil_chain_lightning", "abil_thunder_armour", "wrath", "+8% attack speed.", Fx.of("spd", 0.08), null, true);
		el("meth_cloud_drifting", "Cloud-Drifting Art", "流雲訣", 2, N, -2, Fx.of("dodge", 0.04, "spd", 0.04), "abil_drifting_leaf", "abil_wind_veil", "abil_slipstream", "+3% dodge.", Fx.of("dodge", 0.03), null, true);
		el("meth_heavenly_gale", "Heavenly Gale Scripture", "天罡風經", 3, N, -3, Fx.of("spd", 0.06, "pen", 0.06), "abil_cyclone", "abil_wind_lance", "abil_heavenly_tempest", "+8% armour penetration.", Fx.of("pen", 0.08), null, true);
		el("meth_frost_moon", "Frost Moon Scripture", "霜月經", 2, I, -3, Fx.of("freeze", 0.02, "def", 0.06), "abil_ice_shards", "abil_cold_moon", "abil_frozen_lake_step", "+2% freeze chance.", Fx.of("freeze", 0.02), null, true);
		el("meth_eternal_ice_palace", "Eternal Ice Palace Canon", "永冰宮經", 3, I, -4, Fx.of("def", 0.10, "freeze", 0.03), "abil_glacier_ward", "abil_shattering_palm", "abil_eternal_winter", "+10% defence.", Fx.of("def", 0.10), null, true);
		// the body: martial-only methods (refuse anyone who has formed a golden core)
		add("meth_iron_body", "Iron Body Scripture", "鐵身經", 1, null, Polarity.YIN, "martial", null, null, false, false, -1, GRADES[1].qi, Fx.of("hp", 0.10, "def", 0.05),
			new String[]{"abil_qi_shield", "abil_crushing_palm", "abil_blood_surge"}, "+5% damage reduction.", Fx.of("dr", 0.05), null, List.of("master"), true, null);
		add("meth_tiger_fist", "Tiger Fist Canon", "虎拳經", 2, null, Polarity.YANG, "martial", null, null, false, false, 2, GRADES[2].qi, Fx.of("atk", 0.10, "stun", 0.02),
			new String[]{"abil_tiger_roar", "abil_boulder_fist", "abil_hundred_steps"}, "+3% stun chance.", Fx.of("stun", 0.03), null, List.of("master"), true, null);
		add("meth_hundred_battles", "Hundred Battles Body", "百戰體經", 3, null, Polarity.BALANCED, "martial", null, null, false, false, 0, GRADES[3].qi, Fx.of("atk", 0.10, "hp", 0.10, "dr", 0.03),
			new String[]{"abil_iron_skin", "abil_earth_heart", "abil_quake_stomp"}, "+10% damage.", Fx.of("dmg", 0.10), null, List.of("master"), true, null);
		add("meth_heaven_breaking_body", "Heaven-Breaking Body", "破天體", 4, null, Polarity.YANG, "martial", null, null, false, false, 2, GRADES[4].qi, Fx.of("atk", 0.15, "hp", 0.15),
			new String[]{"abil_lightning_step", "abil_metal_resonance", "abil_heaven_splitting_sword"}, "+15% damage.", Fx.of("dmg", 0.15), null, List.of("encounter", "auction"), true, null);
		// Taiji methods: learned only in the Taiji state, they pull the balance toward the centre
		add("meth_taiji_heart", "Taiji Heart Method", "太極心法", 2, null, Polarity.BALANCED, "dual", null, null, true, true, 3, GRADES[2].qi, Fx.of("dr", 0.04, "ls", 0.02),
			new String[]{"abil_taiji_palm", "abil_yin_yang_turn", "abil_two_forms"}, "The Taiji state's bonus counts 50% more.", Fx.of(), "taijiplus", List.of("master"), true, null);
		add("meth_two_forms", "Two Forms Primordial Canon", "兩儀元經", 3, null, Polarity.BALANCED, "dual", null, null, true, true, 4, GRADES[3].qi, Fx.of("atk", 0.06, "hp", 0.06, "def", 0.06),
			new String[]{"abil_spirit_sense", "abil_two_forms", "abil_supreme_ultimate"}, "+8% attack, health and defence.", Fx.of("atk", 0.08, "hp", 0.08, "def", 0.08), null, List.of("encounter", "auction"), true, null);

		region(1, "meth_blazing_sun", "meth_green_emperor");
		region(2, "meth_cloud_drifting", "meth_still_lake_sutra");
		region(3, "meth_vermilion_bird", "meth_mountain_king");
		region(4, "meth_purple_thunder", "meth_iron_body");
		region(5, "meth_frost_moon", "meth_black_tortoise");
		region(6, "meth_kunlun_foundation", "meth_tiger_fist");
		region(7, "meth_heavenly_gale", "meth_taiji_heart");
		region(8, "meth_golden_crow_sword", "meth_white_tiger");
		region(9, "meth_eternal_ice_palace", "meth_hundred_battles");
		region(10, "meth_nine_heavens_lightning", "meth_azure_dragon");

		Sects.methods();
		for (Grade g : GRADES) Lang.def(Lang.NS + "grade." + g.name().toLowerCase(), g.name());
	}

	private static void el(String id, String name, String han, int grade, Element e, double drift, Fx side, String g3, String g6, String g9, String cap, Fx capFx, String capRule, boolean proposal) {
		add(id, name, han, grade, e, e.pol, "dual", List.of(e.name()), null, false, false, drift, GRADES[grade].qi, side, new String[]{g3, g6, g9}, cap, capFx, capRule,
			List.of("master", "encounter"), proposal, null);
	}

	private static void region(int t, String a, String b) { REGION_METHODS[t] = new String[]{a, b}; }

	static void add(String id, String name, String han, int grade, Element el, Polarity pol, String path, List<String> reqEls, String reqSect, boolean taiji, boolean centre,
			double drift, double qi, Fx side, String[] grants, String capText, Fx capFx, String capRule, List<String> sources, boolean proposal, String canon) {
		Method m = new Method(id, name, han, grade, el, pol, path, reqEls == null ? List.of() : reqEls, reqSect, taiji, centre, drift, qi, side, grants, capText, capFx, capRule, sources, proposal, canon);
		ALL.put(id, m);
		Lang.def(m.key(), name);
		if (capText != null) Lang.def(m.capKey(), capText);
	}

	static int gradeIndex(String name) {
		for (int i = 0; i < GRADES.length; i++) if (GRADES[i].name().equalsIgnoreCase(name)) return i;
		return 0;
	}

	/** The method id of a v5 canon id (only m_earth differs). */
	public static String ofCanon(String canonId) { return "m_earth".equals(canonId) ? "canon_m_earth" : canonId; }

	public static Method get(String id) { return id == null ? null : ALL.get(id); }

	/** The starter method for a root: the method of its first (strongest) element; martial-only characters start with Mortal Body Tempering. */
	public static String starter(Cultivator c) {
		if (c.path() == Path.MARTIAL) return "m_mortal_body";
		// the first root element's method, or the next one the body does not refuse (Nine Yang, Nine Yin)
		for (Element e : c.rootEls()) { Method m = get("m_" + e.id()); if (m != null && Physiques.refuses(c, m.pol) == null) return m.id; }
		return "c0";
	}

	/* ===================================================================== rules */

	/** null if this cultivator may practise the method (as main or supporting art), else why not (an encoded lang string). */
	public static String whyNot(Cultivator c, Method m) {
		Path p = c.path();
		if ("qi".equals(m.path) && p == Path.MARTIAL) return Lang.dk(Lang.NS + "why.method.qi", "A method of the Qi path. The martial path cannot practise it.");
		if ("martial".equals(m.path)) {
			if (p == Path.CULTIVATOR) return Lang.dk(Lang.NS + "why.method.martial", "A martial method. The cultivation path cannot practise it.");
			if (c.core >= 0) return Lang.dk(Lang.NS + "why.method.core", "A martial method refuses anyone who has formed a golden core.");
		}
		if (!m.reqEls.isEmpty()) {
			boolean ok = false;
			for (String e : m.reqEls) if (c.root.contains(e)) { ok = true; break; }
			if (!ok) return Lang.dk(Lang.NS + "why.method.root", "Needs a %s root.", Lang.k(Element.byName(m.reqEls.get(0)) == null ? "" : Lang.NS + "element." + m.reqEls.get(0).toLowerCase()));
		}
		String body = Physiques.refuses(c, m.pol);
		if (body != null) return body;
		if (m.reqSect != null && !m.reqSect.equals(c.sect) && !(Sects.signature(m) && c.methods.known.containsKey(m.id))) return Lang.dk(Lang.NS + "why.method.sect", "Only members of %s may practise it.", Lang.k(Lang.NS + "sect." + m.reqSect));
		return null;
	}

	/** null if the cultivator may take it in now (learn it), else why not. Taiji methods need the Taiji state. */
	public static String whyNotLearn(Cultivator c, Method m) {
		if (c.methods.known.containsKey(m.id)) return Lang.dk(Lang.NS + "why.method.known", "You already know it.");
		if (Sects.signature(m) && !m.reqSect.equals(c.sect)) return Lang.dk(Lang.NS + "why.method.sect", "Only members of %s may practise it.", Lang.k(Lang.NS + "sect." + m.reqSect));
		if (m.taiji && Data.taijiBand(c.taiji) != 2) return Lang.dk(Lang.NS + "why.method.taiji", "Only the Taiji state can take in this method.");
		return null;
	}

	/** Learn a method: it starts at layer 1. Returns false if already known. */
	public static boolean learn(Cultivator c, String id) {
		Method m = get(id);
		if (m == null || c.methods.known.containsKey(id)) return false;
		Cultivator.Known k = new Cultivator.Known();
		k.layer = 1;
		c.methods.known.put(id, k);
		if (m.canon != null && !c.canons.contains(m.canon)) c.canons.add(m.canon);
		return true;
	}

	/** Effective grade (Comprehension raises one grade). */
	public static int grade(Cultivator c, Method m) {
		Cultivator.Known k = c.methods.known.get(m.id);
		return Math.min(GRADES.length - 1, m.grade + (k != null && k.up ? 1 : 0));
	}

	public static int layer(Cultivator c, String id) { Cultivator.Known k = c.methods.known.get(id); return k == null ? 0 : k.layer; }

	/** Seconds of practice from one layer to the next. */
	public static double layerNeed(Cultivator c, Method m) { return GRADES[grade(c, m)].layerH * 3600; }

	/** How fast a method's layers come: half above your realm, half again for a pole you lean away from at an extreme. */
	public static double layerRate(Cultivator c, Method m, double tau, boolean main) {
		double r = main ? 1 : AUX_RATE;
		Physiques.Phys body = Physiques.active(c);
		if (body != null && body.rules().contains("swordlayers") && m.id.contains("sword")) r *= 2;
		if (GRADES[grade(c, m)].tau > Math.floor(tau)) r *= 0.5;
		int band = Data.taijiBand(c.taiji);
		if ((band == 0 && m.pol == Polarity.YANG) || (band == 4 && m.pol == Polarity.YIN)) r *= 0.5;
		return r;
	}

	/** Number of supporting slots open. */
	public static int auxSlots(Cultivator c) {
		Path p = c.path();
		boolean third = (p.qi() && c.r >= 4) || (p.martial() && c.martialRealm() >= 9);
		return third ? 3 : 2;
	}

	/** Practice time passes: layers fill, drift moves the balance, grants are learned. dt in seconds (already scaled for time away). */
	public static void practise(Cultivator c, double dt, double tau, Rules.Env env) {
		Cultivator.Meth mt = c.methods;
		if (mt.revLeft > 0) mt.revLeft = Math.max(0, mt.revLeft - dt);
		if (mt.main != null) grow(c, mt.main, dt * layerRate(c, get(mt.main), tau, true), env);
		for (String a : mt.aux) if (a != null && get(a) != null) grow(c, a, dt * layerRate(c, get(a), tau, false), env);
	}

	/** Add practice to one method (it must be known). */
	public static void grow(Cultivator c, String id, double sec, Rules.Env env) {
		Method m = get(id);
		Cultivator.Known k = c.methods.known.get(id);
		int cap = Sects.cap(c, m); // a signature method stops at layer 6 once you leave its sect
		if (m == null || k == null || k.layer >= cap || sec <= 0) return;
		k.xp += sec;
		while (k.layer < cap && k.xp >= layerNeed(c, m)) {
			k.xp -= layerNeed(c, m);
			k.layer++;
			drift(c, m);
			if (env != null) env.onLayer(m, k.layer);
		}
		if (k.layer >= cap) k.xp = 0;
		grants(c, m, env);
	}

	/** The Taiji drift of one layer. */
	static void drift(Cultivator c, Method m) {
		if (m.centre) c.taiji = c.taiji > 0 ? Math.max(0, c.taiji - m.drift) : Math.min(0, c.taiji + m.drift);
		else c.taiji = Math.max(-100, Math.min(100, c.taiji + m.drift));
	}

	/** Learn the abilities a method's layers have reached (Taiji abilities wait for the Taiji state). */
	public static void grants(Cultivator c, Method m, Rules.Env env) {
		int L = layer(c, m.id);
		int[] at = {GRANT_A, GRANT_B, GRANT_C};
		for (int i = 0; i < 3; i++) if (L >= at[i] && m.grants[i] != null) Rules.learnAbility(c, m.grants[i], env);
	}

	/** Switch the main method. The layers stay; the meridians reverse for 20 minutes (cultivation x0.5). */
	public static String setMain(Cultivator c, String id) {
		Method m = get(id);
		if (m == null || !c.methods.known.containsKey(id)) return Lang.dk(Lang.NS + "why.method.unknown", "You do not know that method.");
		if (id.equals(c.methods.main)) return null;
		String why = whyNot(c, m);
		if (why != null) return why;
		boolean first = c.methods.main == null;
		c.methods.aux.remove(id);
		c.methods.main = id;
		if (m.canon != null) c.canon = m.canon;
		if (!first) c.methods.revLeft = REVERSED;
		return null;
	}

	/** Put a known method in a supporting slot (index 0 to 2), or clear the slot with a null id. */
	public static String setAux(Cultivator c, int slot, String id) {
		int n = auxSlots(c);
		if (slot < 0 || slot >= n) return Lang.dk(Lang.NS + "why.method.slot", "That supporting slot is not open yet.");
		List<String> aux = c.methods.aux;
		while (aux.size() < n) aux.add(null);
		if (id == null || id.isEmpty()) { aux.set(slot, null); return null; }
		Method m = get(id);
		if (m == null || !c.methods.known.containsKey(id)) return Lang.dk(Lang.NS + "why.method.unknown", "You do not know that method.");
		if (id.equals(c.methods.main)) return Lang.dk(Lang.NS + "why.method.ismain", "That is your main method.");
		String why = whyNot(c, m);
		if (why != null) return why;
		for (int i = 0; i < aux.size(); i++) if (id.equals(aux.get(i))) aux.set(i, null);
		aux.set(slot, id);
		return null;
	}

	/** Comprehension: from Heavenly Being, spend insight to raise a method one grade, once per method. */
	public static double comprehendCost(Method m) { return Math.round(Data.LAW_T[3] * Data.insightBase(5) * (1 + 0.5 * m.grade)); }

	public static String comprehend(Cultivator c, double tau, String id) {
		Method m = get(id);
		Cultivator.Known k = m == null ? null : c.methods.known.get(id);
		if (k == null) return Lang.dk(Lang.NS + "why.method.unknown", "You do not know that method.");
		if (tau < 5) return Lang.dk(Lang.NS + "why.method.comprehend_realm", "Comprehension opens at Heavenly Being.");
		if (k.up) return Lang.dk(Lang.NS + "why.method.comprehended", "You have already raised this method once.");
		if (m.grade >= GRADES.length - 1) return Lang.dk(Lang.NS + "why.method.top", "It cannot rise higher.");
		double cost = comprehendCost(m);
		if (c.insight < cost) return Lang.dk(Lang.NS + "why.method.insight", "Needs %s insight.", Math.round(cost));
		c.insight -= cost;
		k.up = true;
		return null;
	}

	/* ---- fragments ---- */

	/** A region master yields a fragment of one of its two methods (the one you are further from completing is chosen second). Returns the method id, or null when both are complete. */
	public static String fragmentFor(Cultivator c, int tier, Random rng) {
		if (tier < 1 || tier > 10 || REGION_METHODS[tier] == null) return null;
		List<String> open = new ArrayList<>();
		for (String id : REGION_METHODS[tier]) if (!c.methods.known.containsKey(id)) open.add(id);
		if (open.isEmpty()) return null;
		open.sort((a, b) -> Integer.compare(c.methods.frags.getOrDefault(b, 0), c.methods.frags.getOrDefault(a, 0)));
		return open.size() > 1 && rng.nextDouble() < 0.25 ? open.get(1) : open.get(0);
	}

	/** Add one fragment: true when it completes the method (which is then learned). */
	public static boolean addFragment(Cultivator c, String id) {
		if (get(id) == null || c.methods.known.containsKey(id)) return false;
		int n = c.methods.frags.merge(id, 1, Integer::sum);
		if (n >= FRAGMENTS) { c.methods.frags.remove(id); learn(c, id); return true; }
		return false;
	}

	/* ---- what the methods add to derive() ---- */

	/** Fold the practised methods' passives into fx; returns the main method's cultivation bonus. */
	static double fold(Cultivator c, Rules.Bag fx, java.util.Set<String> rules) {
		double qi = 0;
		Cultivator.Meth mt = c.methods;
		Method main = get(mt.main);
		if (main != null && whyNot(c, main) == null) {
			int L = layer(c, main.id);
			double up = c.methods.known.get(main.id).up ? UP_MULT : 1;
			qi = main.qi * up * (0.55 + 0.05 * L);
			side(c, main, L, up, fx, rules);
		}
		for (String a : mt.aux) {
			Method m = get(a);
			if (m == null || !mt.known.containsKey(a) || whyNot(c, m) != null) continue;
			side(c, m, layer(c, a), mt.known.get(a).up ? UP_MULT : 1, fx, rules);
		}
		return qi;
	}

	private static void side(Cultivator c, Method m, int L, double up, Rules.Bag fx, java.util.Set<String> rules) {
		for (var e : m.side.map().entrySet()) fx.add(e.getKey(), e.getValue() * up * L / LAYERS);
		if (L >= LAYERS) {
			for (var e : m.capFx.map().entrySet()) fx.add(e.getKey(), e.getValue() * up);
			if (m.capRule != null) rules.add(m.capRule);
		}
	}

	public static List<Method> all() { return Collections.unmodifiableList(new ArrayList<>(ALL.values())); }
}
