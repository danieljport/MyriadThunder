package com.myriadthunder.core;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 2.5.1.7 (D-C9): the Right of First Raising, a pure rank of who stands first in the capital's building queue, from a frozen
 * stance table (the families data's charter.capital_queue, spec Part B.2):
 * 1 the Crown (House Xuan); 2 the six Pillars; 3 the chartered houses; 4 the licensed houses, higher tier first; 5 the loyal
 * houses and the other sects with an office in the Hall of Sects; 6 the tolerated and unknown houses and everyone else;
 * 0 refused: the wary houses (Wen and Ren), whose petitions the Censorate refuses.
 *
 * Nothing reads the families data here (D-G4): the stances and tiers are a frozen copy of the data's empire and tier fields,
 * and coretest checks the copy against the JSON. A branch stands where its house stands. No world hook in this build.
 */
public final class CapitalQueue {
	private CapitalQueue() {}

	/** The six Pillars of the Charter, in the data's order. */
	static final List<String> PILLARS = List.of("thunder", "sword", "furnace", "verdant", "frost", "ironmountain");
	/** The sects other than the Pillars with an office in the Hall of Sects (world.Travel.hall: neither hidden nor unorthodox). */
	static final List<String> HALL = List.of("tigercrane");

	/** Every house's stance to the throne and its tier, frozen from myriadthunder_families.json (houses[].empire, houses[].tier). */
	static final Map<String, String> STANCE = new LinkedHashMap<>();
	static final Map<String, Integer> TIER = new LinkedHashMap<>();
	private static void h(String id, String stance, int tier) { STANCE.put(id, stance); TIER.put(id, tier); }
	static {
		h("xuan", "crown", 6); h("shangguan", "chartered", 5); h("ouyang", "chartered", 5); h("murong", "chartered", 5); h("dugu", "tolerated", 5);
		h("ning", "licensed", 5); h("wen", "wary", 5); h("lei", "chartered", 4); h("yue", "licensed", 4); h("qiao", "tolerated", 4);
		h("hou", "loyal", 4); h("tie", "loyal", 4); h("pei", "licensed", 4); h("wei", "chartered", 4); h("zeng", "licensed", 4);
		h("tian", "licensed", 4); h("cui", "chartered", 4); h("meng", "licensed", 4); h("jin", "loyal", 4); h("sheng", "tolerated", 3);
		h("rong", "licensed", 3); h("hu", "loyal", 3); h("rao", "licensed", 3); h("fu", "licensed", 3); h("mu", "unknown", 3);
		h("gong", "unknown", 3); h("ren", "wary", 3); h("lan", "licensed", 3); h("du", "licensed", 3); h("ding", "unknown", 3);
		h("shou", "unknown", 3); h("tan", "licensed", 3); h("yin", "tolerated", 3); h("yang", "tolerated", 3); h("kong", "loyal", 3);
		h("bao", "licensed", 3); h("shu", "loyal", 2); h("yan", "loyal", 2); h("dong", "loyal", 2); h("fan", "loyal", 2);
		h("wan", "loyal", 2); h("zong", "loyal", 2); h("hong", "loyal", 2); h("pan", "loyal", 2);
	}

	/** A house id, or a branch's house ("xuan_b1" gives "xuan"). */
	static String house(String id) {
		if (id == null) return null;
		int b = id.lastIndexOf("_b");
		return b > 0 && b + 2 < id.length() && id.substring(b + 2).chars().allMatch(Character::isDigit) ? id.substring(0, b) : id;
	}

	/**
	 * 1 the Crown, 2 the six Pillars, 3 chartered houses, 4 licensed, 5 loyal and sects with a Hall office, 6 tolerated and
	 * unknown, 0 refused. kind: "house" (a house or a branch) or "sect"; anything else stands with everyone else (6).
	 */
	public static int rank(String kind, String id) {
		if (kind == null || id == null) return 6;
		if (kind.equals("sect")) return PILLARS.contains(id) ? 2 : HALL.contains(id) ? 5 : 6;
		if (!kind.equals("house")) return 6;
		String st = STANCE.get(house(id));
		if (st == null) return 6;
		return switch (st) {
			case "crown" -> 1;
			case "chartered" -> 3;
			case "licensed" -> 4;
			case "loyal" -> 5;
			case "wary" -> 0;
			default -> 6;
		};
	}

	/** A house's frozen tier (a branch takes its house's), 0 for a sect or an unknown id. */
	static int tier(String kind, String id) {
		if (!"house".equals(kind)) return 0;
		Integer t = TIER.get(house(id));
		return t == null ? 0 : t;
	}

	/**
	 * Queue order of two (kind, id) pairs, "kind:id": rank first (the refused last of all), then tier, higher first, then the
	 * pair itself, so the order is total and the same on every run. Negative when a stands before b.
	 */
	public static int order(String a, String b) {
		String[] pa = a.split(":", 2), pb = b.split(":", 2);
		String ka = pa[0], ia = pa.length > 1 ? pa[1] : "", kb = pb[0], ib = pb.length > 1 ? pb[1] : "";
		int ra = rank(ka, ia), rb = rank(kb, ib);
		int qa = ra == 0 ? Integer.MAX_VALUE : ra, qb = rb == 0 ? Integer.MAX_VALUE : rb;
		if (qa != qb) return Integer.compare(qa, qb);
		int ta = tier(ka, ia), tb = tier(kb, ib);
		if (ta != tb) return Integer.compare(tb, ta);
		return a.compareTo(b);
	}

	static final class Book { List<H> houses; List<Br> branches; Charter charter; }
	static final class Charter { List<Pillar> pillars; List<String> unorthodox; }
	static final class Pillar { String sect, court; }
	static final class H { String id, empire; int tier; }
	static final class Br { String id, parent; }

	/** Run from coretest. */
	public static void selfTest(BiConsumer<Boolean, String> check) {
		CharterText.selfTest(check);   // 2.5.1.7: the courts' words, with the queue (WP-C's one coretest entry)
		check.accept(rank("house", "xuan") == 1, "the queue: the Crown (House Xuan) stands first");
		for (String p : PILLARS) check.accept(rank("sect", p) == 2, "the queue: the Pillar " + p + " stands second");
		check.accept(rank("house", "wen") == 0 && rank("house", "ren") == 0, "the queue: the wary houses Wen and Ren are refused");
		check.accept(rank("house", "wen_b2") == 0 && rank("house", "xuan_b1") == 1, "the queue: a branch stands where its house stands");
		for (String c : List.of("shangguan", "ouyang", "murong", "lei", "wei", "cui")) check.accept(rank("house", c) == 3, "the queue: the chartered house " + c + " stands third");
		check.accept(rank("house", "ning") == 4 && rank("house", "hou") == 5 && rank("house", "dugu") == 6 && rank("house", "mu") == 6, "the queue: licensed 4, loyal 5, tolerated and unknown 6");
		check.accept(rank("sect", "tigercrane") == 5 && rank("sect", "bloodmoon") == 6 && rank("sect", "bagua") == 6 && rank("house", "nobody") == 6 && rank("camp", "x") == 6,
			"the queue: a sect with a Hall office 5; an unorthodox sect, a hidden sect, an unknown house and anything else 6");
		// the order: the Crown, the Pillars, the chartered, then the licensed by tier, the refused last
		List<String> all = new ArrayList<>();
		for (String id : STANCE.keySet()) all.add("house:" + id);
		for (Data.Sect S : Data.ALL_SECTS) all.add("sect:" + S.id());
		List<String> sorted = new ArrayList<>(all);
		sorted.sort(CapitalQueue::order);
		check.accept(sorted.get(0).equals("house:xuan"), "the queue's order begins with the Crown (" + sorted.get(0) + ")");
		boolean pillars = true;
		for (int i = 1; i <= 6; i++) pillars &= sorted.get(i).startsWith("sect:") && PILLARS.contains(sorted.get(i).substring(5));
		check.accept(pillars, "the queue's order puts the six Pillars second");
		boolean mono = true, tiers = true;
		for (int i = 1; i < sorted.size(); i++) {
			String a = sorted.get(i - 1), b = sorted.get(i);
			int ra = rank(a.split(":")[0], a.split(":")[1]), rb = rank(b.split(":")[0], b.split(":")[1]);
			int qa = ra == 0 ? 99 : ra, qb = rb == 0 ? 99 : rb;
			if (qa > qb) mono = false;
			if (qa == qb && tier(a.split(":")[0], a.split(":")[1]) < tier(b.split(":")[0], b.split(":")[1])) tiers = false;
		}
		check.accept(mono && tiers, "the queue's order goes by rank, then by tier, higher first");
		check.accept(sorted.get(sorted.size() - 1).equals("house:wen") || sorted.get(sorted.size() - 1).equals("house:ren"), "the queue's order ends with the refused (" + sorted.get(sorted.size() - 1) + ")");
		check.accept(order("house:ning", "house:yue") < 0 && order("house:yue", "house:ning") > 0 && order("house:ning", "house:ning") == 0, "the queue: a tier 5 licensed house before a tier 4 one, and the order is antisymmetric");
		// the Hall: every sect neither hidden nor unorthodox that is not a Pillar has an office there (Travel.hall)
		List<String> hall = new ArrayList<>();
		for (Data.Sect S : Data.ALL_SECTS) if (!S.hidden() && Sects.kind(S.id()) != Sects.Kind.UNORTHODOX && !PILLARS.contains(S.id())) hall.add(S.id());
		check.accept(hall.equals(HALL), "the queue's Hall sects are the sects neither hidden nor unorthodox, less the Pillars (" + hall + ")");
		// the frozen stance copy against the data's empire field, and the tiers
		Book bk;
		try (InputStream in = CapitalQueue.class.getResourceAsStream("/myriadthunder_families.json")) {
			bk = in == null ? null : new com.google.gson.Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Book.class);
		} catch (java.io.IOException e) { bk = null; }
		check.accept(bk != null && bk.houses != null, "the queue reads the families data for its check");
		if (bk == null || bk.houses == null) return;
		Map<String, String> want = new LinkedHashMap<>();
		Map<String, Integer> wantT = new LinkedHashMap<>();
		for (H x : bk.houses) { want.put(x.id, x.empire); wantT.put(x.id, x.tier); }
		check.accept(want.equals(STANCE), "the queue's frozen stance table equals the data's empire field (" + STANCE.size() + " houses, " + want.size() + " in the data)");
		check.accept(wantT.equals(TIER), "the queue's frozen tiers equal the data's");
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String v : STANCE.values()) counts.merge(v, 1, Integer::sum);
		check.accept(Integer.valueOf(13).equals(counts.get("licensed")) && Integer.valueOf(13).equals(counts.get("loyal")) && Integer.valueOf(6).equals(counts.get("chartered"))
			&& Integer.valueOf(5).equals(counts.get("tolerated")) && Integer.valueOf(4).equals(counts.get("unknown")) && Integer.valueOf(2).equals(counts.get("wary")) && Integer.valueOf(1).equals(counts.get("crown")),
			"the queue's stances: 13 licensed, 13 loyal, 6 chartered, 5 tolerated, 4 unknown, 2 wary, 1 crown (" + counts + ")");
		// the courts' frozen Pillars and names (TownWards, D-G4) against the data's charter.pillars, and the unorthodox four
		boolean pil = bk.charter != null && bk.charter.pillars != null && bk.charter.pillars.size() == PILLARS.size();
		if (pil) for (int i = 0; i < PILLARS.size(); i++) pil &= PILLARS.get(i).equals(bk.charter.pillars.get(i).sect) && PILLARS.get(i).equals(com.myriadthunder.world.TownWards.PILLARS[i])
			&& bk.charter.pillars.get(i).court.equals(com.myriadthunder.world.TownWards.COURTS[i]);
		check.accept(pil, "the frozen Pillars and court names equal the data's charter.pillars, in order");
		boolean un = bk.charter != null && bk.charter.unorthodox != null;
		if (un) for (String u : bk.charter.unorthodox) un &= Sects.kind(u) == Sects.Kind.UNORTHODOX;
		check.accept(un, "the data's unorthodox sects are the unorthodox of the code");
		boolean branches = true;
		if (bk.branches != null) for (Br x : bk.branches) if (!x.parent.equals(house(x.id))) branches = false;
		check.accept(branches, "every branch of the data names its house by its id, as the queue reads it");
	}
}
