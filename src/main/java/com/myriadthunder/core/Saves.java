package com.myriadthunder.core;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Reading a cultivator from its saved JSON, and bringing older saves up to date. Every version migrates in order, so a
 * 1.x or 2.0.0 cultivator always carries over with nothing lost (brief section 1.5).
 */
public final class Saves {
	private Saves() {}

	static final Gson GSON = new Gson();

	public static Cultivator fromJson(String s) {
		Cultivator c = GSON.fromJson(s, Cultivator.class);
		return c == null ? new Cultivator() : migrate(c);
	}

	public static String toJson(Cultivator c) { return GSON.toJson(c); }

	public static Cultivator migrate(Cultivator c) {
		if (c.attrs == null || c.attrs.length != Data.Attr.values().length) c.attrs = new int[Data.Attr.values().length];
		if (c.masterLosses == null || c.masterLosses.length != 11) c.masterLosses = new int[11];
		if (c.masterWins == null || c.masterWins.length != 11) c.masterWins = new int[11];
		if (c.v < 2) {
			// 1.x ranks: Outer, Inner, Core, True Disciple, Elder, Grand Elder, Supreme Elder
			int[] to = {Data.RANK_OUTER, Data.RANK_INNER, Data.RANK_CORE, Data.RANK_CORE, Data.RANK_ELDER, Data.RANK_GRAND, Data.RANK_GRAND};
			c.rank = to[Math.max(0, Math.min(6, c.rank))];
			if (c.sect != null && c.rank >= Data.RANK_CORE) c.tokens = Math.max(c.tokens, 1);
			if (c.known != null && c.sect != null && !c.known.contains(c.sect)) c.known.add(c.sect);
		}
		if (c.rep == null) c.rep = new HashMap<>();
		if (c.village == null) c.village = new HashMap<>();   // 2.4.48
		if (c.known == null) c.known = new ArrayList<>();
		if (c.codex == null) c.codex = new java.util.LinkedHashMap<>();   // 2.5.0.0
		if (c.notes == null) c.notes = new java.util.LinkedHashMap<>();
		// 2.5.1.7: met is never normalised: an old save must gain no key (D-G3). It stays null until the first meeting.
		if (c.canons == null) c.canons = new ArrayList<>(List.of("c0"));
		if (c.canon == null) c.canon = "c0";
		if (c.restField < 1) c.restField = 1;
		if (c.bathMult < 1) c.bathMult = 1;
		c.rank = Math.max(0, Math.min(Data.RANKS.length - 1, c.rank));
		if (c.methods == null) c.methods = new Cultivator.Meth();
		if (c.methods.aux == null) c.methods.aux = new ArrayList<>();
		if (c.methods.known == null) c.methods.known = new java.util.LinkedHashMap<>();
		if (c.methods.frags == null) c.methods.frags = new HashMap<>();
		if (c.abil == null) c.abil = new Cultivator.Abil();
		if (c.abil.slots == null) c.abil.slots = new ArrayList<>();
		if (c.abil.known == null) c.abil.known = new ArrayList<>();
		if (c.abil.mastery == null) c.abil.mastery = new HashMap<>();
		if (c.abil.uses == null) c.abil.uses = new HashMap<>();
		if (c.status == null) c.status = new HashMap<>();
		if (c.v < 3 && c.created) migrate3(c);
		if (c.points == null || c.points.length != Points.REGIONS.length) c.points = java.util.Arrays.copyOf(c.points == null ? new int[0] : c.points, Points.REGIONS.length);
		if (c.v < 4 && c.created && c.phys == null) {
			// v5 and 2.x saves: an Ordinary Body and one free roll banked (contents section 6)
			c.phys = "ordinary"; c.physDormant = false; c.physFree = 1;
		}
		if (c.phys != null && Physiques.get(c.phys) == null) c.phys = "ordinary";
		c.v = Cultivator.SAVE_VERSION;
		return c;
	}

	/**
	 * 2.0.0 to 3 (contents section 12): canons become methods with layers from the time already played, the active
	 * canon becomes the main method; the four skills become abilities (2.0.0 had no skill levels, so mastery follows the
	 * realm); the balance starts at plus or minus 40 for a one-pole Law set; sect, rank, merit and the martial ladder are
	 * untouched (2.0.0 already keeps Tempering Quality of its own).
	 */
	static void migrate3(Cultivator c) {
		double hours = c.playSec / 3600.0;
		// the starter method of the root, then every canon owned
		String st = Methods.starter(c);
		Methods.learn(c, st);
		setLayers(c, st, hours);
		for (String id : c.canons) {
			String mid = Methods.ofCanon(id);
			if (Methods.get(mid) == null) continue;
			Methods.learn(c, mid);
			setLayers(c, mid, id.equals(c.canon) ? hours : hours * 0.5);
		}
		String main = Methods.ofCanon(c.canon);
		Methods.Method mm = Methods.get(main);
		if (mm == null || Methods.whyNot(c, mm) != null || c.canon.equals("c0")) main = st;
		c.methods.main = main;
		c.methods.revLeft = 0;
		// supporting arts: the starter (if it is not the main), then the Plain Breathing Method
		for (String a : new String[]{st, "c0"}) if (!a.equals(main) && c.methods.known.containsKey(a) && c.methods.aux.size() < 2 && Methods.whyNot(c, Methods.get(a)) == null) c.methods.aux.add(a);
		// the balance: a one-pole Law set leans 40 that way
		if (c.taiji == 0) {
			boolean yin = c.laws.containsKey("yin"), yang = c.laws.containsKey("yang");
			if (yang && !yin) c.taiji = 40;
			else if (yin && !yang) c.taiji = -40;
		}
		// abilities: the four skills, then whatever the layers grant
		Rules.D d = Rules.derive(c);
		int mastery = Math.max(1, Math.min(Abilities.MAX_MASTERY, 1 + (int) Math.floor(d.tau)));
		Rules.learnAbility(c, "palm", null);
		if (d.tau >= 1) Rules.learnAbility(c, "art", null);
		if (d.tau >= 2) Rules.learnAbility(c, "bell", null);
		if (c.laws.containsKey("z1")) Rules.learnAbility(c, "wrath", null);
		if (c.root.contains(Data.Element.FIRE.name())) Rules.learnAbility(c, "abil_overheat", null);
		for (String id : new ArrayList<>(c.methods.known.keySet())) Methods.grants(c, Methods.get(id), null);
		for (String id : c.abil.known) c.abil.mastery.put(id, mastery);
		c.abil.reserve = 1;
		c.chronicle.add("Life " + c.lives + ": the methods of v6 opened to you (" + c.methods.known.size() + " methods, " + c.abil.known.size() + " abilities).");
	}

	/** Layers earned from hours of practice at the method's grade (no faster than its own layer time). */
	static void setLayers(Cultivator c, String id, double hours) {
		Methods.Method m = Methods.get(id);
		Cultivator.Known k = c.methods.known.get(id);
		if (m == null || k == null) return;
		double per = Methods.GRADES[m.grade()].layerH();
		k.layer = Math.max(1, Math.min(Methods.LAYERS, 1 + (int) Math.floor(hours / per)));
		k.xp = 0;
	}
}
