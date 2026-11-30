package com.myriadthunder.core;

import com.google.gson.Gson;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 2.5.1.1: the named houses and their branches (the families design of 2026-11-23, plan-2.5/families), read from
 * myriadthunder_families.json in the jar. Pure Java, so siting, coretest and langdump all see the same data. Unlike the
 * tune file it fails loudly: a broken data file must stop the build, not quietly leave the world without its houses.
 *
 * Only what siting and the family compounds need is read here: names, tiers, heads and heirs, sect ties and colours.
 * Standing, quests and joining come in later builds and will read the same file.
 */
public final class Families {
	private Families() {}

	/** title, duty (2.5.1.6): an office holder's office and what it does, from the data (null for anyone else). */
	public static final class Person { public String name, role, title, duty; public boolean female; public int realm; }
	public static final class Tie { public String sect, kind; }
	public static final class Placement { public String belt, seat, terrain, near; }
	public static final class House {
		public String id, name, archetype;
		public String openness;              // 2.5.1.6: "open", "guarded" or "closed" (the data's; an estate's gate and wardens follow it)
		public int tier, wave, members_target;
		public List<String> colours = List.of();
		public Person head;
		public List<Person> roster_seed = List.of();
		public List<Tie> sect_ties = List.of();
		public Placement placement;
	}
	public static final class Branch {
		public String id, parent, name, seat, seat_class, archetype;
		public int tier, wave, members_target;
		public Person head, heir;
		public List<Tie> sect_ties = List.of();
	}
	static final class Book { List<House> houses; List<Branch> branches; }

	private static volatile Map<String, House> HOUSES;
	private static volatile Map<String, Branch> BRANCHES;

	static synchronized void load() {
		if (HOUSES != null) return;
		try (InputStream in = Families.class.getResourceAsStream("/myriadthunder_families.json")) {
			if (in == null) throw new IllegalStateException("myriadthunder_families.json is missing from the jar");
			Book b = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Book.class);
			Map<String, House> h = new LinkedHashMap<>();
			for (House x : b.houses) h.put(x.id, x);
			Map<String, Branch> br = new LinkedHashMap<>();
			for (Branch x : b.branches) br.put(x.id, x);
			BRANCHES = Collections.unmodifiableMap(br);
			HOUSES = Collections.unmodifiableMap(h);
		} catch (java.io.IOException e) {
			throw new IllegalStateException("myriadthunder_families.json could not be read", e);
		}
	}

	public static Map<String, House> houses() { load(); return HOUSES; }
	public static Map<String, Branch> branches() { load(); return BRANCHES; }
	public static House house(String id) { return houses().get(id); }
	public static Branch branch(String id) { return branches().get(id); }

	/** The house a seat belongs to: the house itself, or a branch's parent. */
	public static House houseOf(String seat) {
		Branch b = branch(seat);
		return house(b != null ? b.parent : seat);
	}

	/** A house's surname, from its id ("shangguan" gives "Shangguan"). */
	public static String surname(String houseId) {
		return Character.toUpperCase(houseId.charAt(0)) + houseId.substring(1);
	}

	/** The name over a seat's door: the branch's own name, or the house's. */
	public static String seatName(String seat) {
		Branch b = branch(seat);
		return b != null ? b.name : house(seat).name;
	}

	/** A house's or branch's name as it stands inside a sentence: "House Lei" and "Xuan of the Jade Seal" as they are, the rest with "the" ("the Tie Clan"). */
	public static String inSentence(String name) {
		return name.startsWith("House ") || name.matches("^\\S+ of .*") ? name : "the " + name;
	}

	public static int tier(String seat) {
		Branch b = branch(seat);
		return b != null ? b.tier : house(seat).tier;
	}

	/* ------------------------------------------------------------------ where each named family sits */

	/**
	 * Where each house or branch with a town seat lives (2.5.1.1, read from the seat texts of the data; † until Daniel
	 * approves): "capital", "city", "town" (any town with room), or a sect id for that sect's market town. These are the
	 * 49 branches of seat class city or town and the 11 established houses whose seat is a house in a town. Estates, the
	 * Charter Courts, hamlet branches and the hearth families come in later builds. A seat goes to the sect its seat text, its
	 * name or its story names (the Fu pharmacy and the Cui office of the Valley Road go to the Poison Valley's town, the Tie
	 * yard of the Wandering Road, in "a caravan town" like its neighbours, to the Wandering Wind's). The Wen shop of the Long
	 * Way ("a road town") goes to any town: its story names the Brotherhood, but nothing in it says where the shop stands.
	 */
	public static final Map<String, String> SEATS;
	/** Seats that always share a town: Yin and Yang, and their cadet branches. */
	public static final Map<String, String> PAIRS = Map.of("yin", "yang", "yin_b1", "yang_b1");
	/**
	 * Where the second of a pair stands from the first, in the same town (the data's seat texts): 1, at the other end of the
	 * same street ("a white-roofed house at the other end of the same street"); 2, two streets away ("Yang's cadet branch two
	 * streets away").
	 */
	public static final Map<String, Integer> PAIR_WAY = Map.of("yang", 1, "yang_b1", 2);

	/**
	 * City seats that keep away from a sect (the data's seat texts): Yin's and Yang's cadet branches stand in "a town far from
	 * the Palace", so they take the city farthest from the Taiji Sword Palace, and never its market town.
	 */
	public static final Map<String, String> FAR = Map.of("yin_b1", "taijisword", "yang_b1", "taijisword");

	/**
	 * Established houses (2.5.1.2, the families design's tier table): a house of tier 3, not a branch, with a town seat. Exactly
	 * hu, fu, du, kong, bao, rong, sheng, ding, tan, yin and yang. From plan generation 18 each has a compound of its own in its
	 * town (TownWards.COMPOUNDS) and its whole household.
	 */
	public static boolean established(String seat) {
		House h = house(seat);
		return h != null && branch(seat) == null && h.tier == 3 && SEATS.containsKey(seat);
	}

	/**
	 * Established houses whose seat text stands them beside a sect's office (2.5.1.2): the Hu, "a small square house next to
	 * the Tiger-Crane Dojo". In a town or city the sect's office takes the lot nearest the compound's gate.
	 */
	public static final Map<String, String> NEXT_TO = Map.of("hu", "tigercrane");

	/** The seat that shares a town with this one, or null. */
	public static String mate(String seat) {
		for (var p : PAIRS.entrySet()) {
			if (p.getKey().equals(seat)) return p.getValue();
			if (p.getValue().equals(seat)) return p.getKey();
		}
		return null;
	}
	static {
		Map<String, String> m = new LinkedHashMap<>();
		String[][] t = {
			// the capital
			{"lei_b3", "capital"}, {"wei_b1", "capital"}, {"tian_b1", "capital"}, {"cui_b3", "capital"},
			// the cities
			{"shangguan_b3", "city"}, {"yue_b1", "city"}, {"yin_b1", "city"}, {"yang_b1", "city"},
			// the sects' market towns, as the seat texts name them
			{"lei_b1", "thunder"}, {"wei_b3", "thunder"}, {"sheng_b3", "thunder"},
			{"lei_b2", "sword"}, {"pei_b1", "sword"},
			{"ouyang_b3", "ironmountain"}, {"tie_b1", "ironmountain"}, {"bao", "ironmountain"},
			{"hu", "tigercrane"}, {"lei_b4", "tigercrane"}, {"tie_b2", "tigercrane"}, {"meng_b2", "tigercrane"}, {"kong_b2", "tigercrane"},
			{"qiao_b2", "furnace"}, {"pei_b2", "furnace"},
			{"ning_b6", "verdant"}, {"fu_b2", "verdant"},
			{"ouyang_b5", "frost"}, {"lei_b5", "frost"},
			{"ning_b3", "poison"}, {"wen_b3", "poison"}, {"fu_b1", "poison"}, {"cui_b2", "poison"},
			{"rong", "soul"}, {"wen_b4", "soul"}, {"yue_b2", "soul"}, {"rong_b1", "soul"},
			{"sheng", "bloodmoon"}, {"sheng_b1", "bloodmoon"},
			{"shangguan_b5", "wind"}, {"yue_b3", "wind"}, {"qiao_b1", "wind"}, {"sheng_b2", "wind"}, {"hu_b1", "wind"},
			{"yue_b4", "dragon"},
			{"ding", "cauldron"}, {"ning_b5", "cauldron"},
			{"ning_b4", "evergreen"},
			{"tan", "starpalace"}, {"zeng_b1", "starpalace"}, {"wei_b4", "starpalace"}, {"tan_b1", "starpalace"},
			{"pei_b4", "bagua"},
			{"yin", "taijisword"}, {"yang", "taijisword"}, {"wei_b2", "taijisword"},
			// any town with room
			{"fu", "town"}, {"du", "town"}, {"kong", "town"}, {"ouyang_b4", "town"}, {"wen_b5", "town"}, {"tie_b3", "wind"}};
		for (String[] x : t) m.put(x[0], x[1]);
		SEATS = Collections.unmodifiableMap(m);
	}

	/**
	 * The sects that keep a market town (2.5.1.1 †): every sect a town seat names. Vajra and Phoenix have none; their
	 * families live in villages (later builds). The names are NEW and await Daniel's approval.
	 */
	public static final Map<String, String> MARKET_TOWNS;
	static {
		Map<String, String> m = new LinkedHashMap<>();
		String[][] t = {{"thunder", "Leixia"}, {"sword", "Jianmen"}, {"ironmountain", "Caishi"}, {"tigercrane", "Hehu"}, {"furnace", "Danshi"},
			{"verdant", "Qingquan"}, {"frost", "Hanhu"}, {"poison", "Gukou"}, {"soul", "Yinlu"}, {"bloodmoon", "Yuehu"}, {"wind", "Tuoling"},
			{"dragon", "Longtan"}, {"cauldron", "Jiuding"}, {"evergreen", "Taolin"}, {"starpalace", "Guanxing"}, {"bagua", "Baita"}, {"taijisword", "Liangyi"}};
		for (String[] x : t) m.put(x[0], x[1]);
		MARKET_TOWNS = Collections.unmodifiableMap(m);
	}

	/** Every surname a named house holds: procedural families never take one (the data's naming rule). */
	public static List<String> reserved() {
		List<String> out = new ArrayList<>();
		for (String id : houses().keySet()) out.add(surname(id));
		return out;
	}

	/** Sects whose palette a family compound may wear (the ones SectPlan.pal draws); others wear the default. */
	static final List<String> PALETTES = List.of("furnace", "sword", "ironmountain", "tigercrane", "vajra", "cauldron", "bagua", "evergreen", "starpalace");
	static final List<String> FRIENDLY = List.of("kin", "patron", "ally", "supplier", "servant");

	/**
	 * Houses whose roofs the data names: Yang's house is "white-roofed" (Yin's grey roof is the default palette's). Every seat
	 * of the house wears it, so Yang's cadet branch, "the mirror of Yin's cadet branch", is white beside Yin's grey too.
	 */
	static final Map<String, String> ROOFS = Map.of("yang", "white");

	/**
	 * The palette a seat's compound wears in a new world (2.5.1.2): "white" for a house whose roof the data names white, else
	 * the sect it is friendliest with (friend), any of the nineteen, whose look the family home borrows; else "" (the plain
	 * palette). Worlds made with 2.5.1.1 keep the looks saved under palette17.
	 */
	public static String palette(String seat) {
		String roof = ROOFS.get(houseOf(seat).id);
		if (roof != null) return roof;
		String s = friend(seat);
		return s != null ? s : "";
	}

	/** The palette rule worlds made with 2.5.1.1 drew by (their looks are saved; kept for the town prints of plan 17). */
	public static String palette17(String seat) {
		String roof = ROOFS.get(houseOf(seat).id);
		if (roof != null) return roof;
		String s = friend(seat);
		return s != null && PALETTES.contains(s) ? s : "";
	}

	/** The sect a seat is friendliest with: its branch's first friendly tie, else its house's; null if it has none. */
	public static String friend(String seat) {
		Branch b = branch(seat);
		if (b != null) for (Tie t : b.sect_ties) if (FRIENDLY.contains(t.kind)) return t.sect;
		for (Tie t : houseOf(seat).sect_ties) if (FRIENDLY.contains(t.kind)) return t.sect;
		return null;
	}

	/** A seat's banner colour, as a dye name ("yellow", "light_gray"...), from its house's first colour. */
	public static String dye(String seat) {
		House h = houseOf(seat);
		return dyeOf(h.colours.isEmpty() ? "" : h.colours.get(0));
	}

	static final String[][] DYES = {
		{"blue-green", "cyan"}, {"blue", "blue"}, {"yellow", "yellow"}, {"gold", "yellow"}, {"amber", "yellow"}, {"wheat", "yellow"},
		{"peach", "pink"}, {"pink", "pink"}, {"rose", "pink"}, {"black", "black"}, {"charcoal", "black"}, {"ink", "black"}, {"crimson", "red"}, {"scarlet", "red"}, {"wine", "red"}, {"red", "red"},
		{"plum", "purple"}, {"purple", "purple"}, {"terracotta", "orange"}, {"ember", "orange"},
		{"orange", "orange"}, {"green", "green"}, {"jade", "green"}, {"grey", "gray"}, {"slate", "gray"}, {"ash", "gray"}, {"silver", "light_gray"},
		{"bronze", "brown"}, {"copper", "brown"}, {"rust", "brown"}, {"oak", "brown"}, {"ochre", "brown"}, {"sandstone", "brown"},
		{"white", "white"}, {"ivory", "white"}, {"chalk", "white"}, {"cream", "white"}};

	public static String dyeOf(String colour) {
		String c = colour.toLowerCase(Locale.ROOT);
		for (String[] d : DYES) if (c.contains(d[0])) return d[1];
		return "white";
	}
}
