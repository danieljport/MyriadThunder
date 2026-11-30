package com.myriadthunder.core;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myriadthunder.world.EstateSpec;
import com.myriadthunder.world.Estates;
import com.myriadthunder.world.PalaceWing;
import com.myriadthunder.world.WorldData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 2.5.1.7: the coretest checks of the trees, their rosters and LINKS_R1 (the release design's WP-H tests): the pack and its
 * links, the families data inside the trees, the 38 estate households and their specs (the old spec against a dump of
 * 2.5.1.6's), the 60 town seats, the wing and the Emperor, and the nameless families' per-world trees on 10,000 seeds.
 *
 * OWNER: WP-H (release design w517/design.md, section 4.2 WP-H Tests, D-H9, D-G4).
 */
public final class TreeChecks {
	private TreeChecks() {}

	static void check(boolean ok, String what) { SelfTest.check(ok, "trees: " + what); }

	/** The Gson dump of the 2.5.1.6 Estates.spec, taken before the overload (WP-H's first step); one line per call. */
	static final Path SPECS = Paths.get("fixtures", "estate-specs-2516", "specs.txt");

	/**
	 * D-H9: the trees are lore, and a later revision may only append people and links. LINKS_R1 is FNV-1a 64 over every r1
	 * pid's n, f, fa, mo, p and c (links to pids outside r1 left out), in pack order; R1 holds the highest r1 number of each
	 * house's pids, so a person appended later (a higher number) is left out and a moved or deleted one fails.
	 */
	static final long LINKS_R1 = -8659767100924998217L;
	static final int R1_PEOPLE = 2584;
	static final Map<String, Integer> R1 = r1();

	static Map<String, Integer> r1() {
		Object[] t = {"xuan", 307, "shangguan", 139, "ouyang", 149, "murong", 161, "dugu", 51, "ning", 137, "wen", 138, "lei", 85, "yue", 92, "qiao", 77,
			"hou", 61, "tie", 83, "pei", 74, "wei", 77, "zeng", 57, "tian", 65, "cui", 66, "meng", 62, "jin", 61, "sheng", 41, "rong", 32, "hu", 41,
			"rao", 34, "fu", 33, "mu", 18, "gong", 22, "ren", 22, "lan", 42, "du", 58, "ding", 19, "shou", 23, "tan", 31, "yin", 26, "yang", 24,
			"kong", 37, "bao", 37, "shu", 10, "yan", 11, "dong", 10, "fan", 10, "wan", 11, "zong", 11, "hong", 10, "pan", 12,
			"nameless_1", 9, "nameless_2", 7, "nameless_3", 6};
		Map<String, Integer> m = new LinkedHashMap<>();
		for (int i = 0; i < t.length; i += 2) m.put((String) t[i], (Integer) t[i + 1]);
		return m;
	}

	/** The estates whose tree household differs from 2.5.1.6's spec, and how (D-H3 and Wen, D-H11): field to tree value. */
	static final Map<String, Map<String, Object>> DIFFER = Map.of(
		"wen", Map.of("headRole", "matriarch"),
		"xuan_b1", Map.of("heirs", 0, "kin", 30),
		"xuan_b2", Map.of("heirs", 0, "kin", 30),
		"shangguan_b1", Map.of("heirs", 0, "kin", 15),
		"wen_b2", Map.of("heirs", 0, "kin", 15),
		"lei", Map.of("offices", 1, "kin", 24),
		"gong", Map.of("stewards", 0, "kin", 9));

	/** Run from coretest (SelfTest.main). */
	public static void run() {
		if (System.getenv("MT_RECORD_SPECS") != null) recordSpecs();
		int c0 = SelfTest.checks, f0 = SelfTest.fails;
		pack();
		data();
		families();
		estates();
		oldSpecs();
		towns();
		wing();
		crown();
		nameless();
		System.out.println("Trees: " + FamilyTrees.people().size() + " people of " + FamilyTrees.families().size() + " families; " + (SelfTest.checks - c0) + " checks, " + (SelfTest.fails - f0) + " failed");
	}

	/* ------------------------------------------------------------------ 1. the pack */

	static void pack() {
		Map<String, Object> meta = FamilyTrees.meta();
		int people = FamilyTrees.people().size(), families = FamilyTrees.families().size(), living = 0;
		for (FamilyTrees.Person p : FamilyTrees.people()) if (p.a()) living++;
		check(people == 2584 && families == 151 && living == 2077, "the pack loads: 151 families, 2,584 people, 2,077 living (" + families + ", " + people + ", " + living + ")");
		check(Integer.valueOf(people).equals(meta.get("people")) && Integer.valueOf(living).equals(meta.get("living")) && Integer.valueOf(families).equals(meta.get("families")), "the pack's meta counts agree with its lists");
		check("trees 2.5.1.7 r1".equals(meta.get("version")), "the pack is trees r1 (" + meta.get("version") + ")");
		int broken = 0, oneWay = 0, partners = 0, homes = 0;
		StringBuilder why = new StringBuilder();
		for (FamilyTrees.Person p : FamilyTrees.people()) {
			List<String> links = new ArrayList<>(p.p());
			links.addAll(p.c());
			if (p.fa() != null) links.add(p.fa());
			if (p.mo() != null) links.add(p.mo());
			for (String l : links) if (FamilyTrees.person(l) == null) { broken++; if (why.length() < 200) why.append(' ').append(p.i()).append('>').append(l); }
			for (String c : p.c()) { FamilyTrees.Person k = FamilyTrees.person(c); if (k != null && !p.i().equals(k.fa()) && !p.i().equals(k.mo())) oneWay++; }
			for (String par : new String[]{p.fa(), p.mo()}) { FamilyTrees.Person q = FamilyTrees.person(par); if (q != null && !q.c().contains(p.i())) oneWay++; }
			for (String s : p.p()) { FamilyTrees.Person q = FamilyTrees.person(s); if (q != null && !q.p().contains(p.i())) partners++; }
			if (p.fa() != null && FamilyTrees.person(p.fa()) != null && FamilyTrees.person(p.fa()).f()) oneWay++;
			if (p.mo() != null && FamilyTrees.person(p.mo()) != null && !FamilyTrees.person(p.mo()).f()) oneWay++;
		}
		check(broken == 0, "every link of the trees resolves (" + broken + " broken" + why + ")");
		check(oneWay == 0, "parents and children agree both ways, fathers men and mothers women (" + oneWay + " do not)");
		check(partners == 0, "partners name each other (" + partners + " do not)");
		Map<String, Integer> seats = new TreeMap<>();
		Set<String> est = new HashSet<>(), town = new HashSet<>(), palace = new HashSet<>();
		int examples = 0;
		for (FamilyTrees.Family f : FamilyTrees.families()) {
			seats.merge(f.seat(), 1, Integer::sum);
			if ("estate".equals(f.seat())) est.add(f.id());
			if ("town".equals(f.seat())) town.add(f.id());
			if ("palace".equals(f.seat())) palace.add(f.id());
			if ("example".equals(f.kind())) examples++;
			for (String pid : f.household()) { FamilyTrees.Person p = FamilyTrees.person(pid); if (p == null || !p.a() || !f.id().equals(p.h())) homes++; }
			check(f.head() == null || f.household().isEmpty() || f.household().get(0).equals(f.head()), f.id() + ": the household begins with its head");
		}
		check(seats.getOrDefault("estate", 0) == 38 && seats.getOrDefault("town", 0) == 60 && seats.getOrDefault("palace", 0) == 1
			&& seats.getOrDefault("hearth", 0) == 8 && seats.getOrDefault("hamlet", 0) == 41 && seats.getOrDefault("none", 0) == 3, "seat classes 38 estate, 60 town, 1 palace, 8 hearth, 41 hamlet, 3 none (" + seats + ")");
		check(est.equals(new HashSet<>(EstateSeats.ORDER)), "the estate class is exactly EstateSeats' 38 seats");
		check(town.equals(new HashSet<>(Families.SEATS.keySet())), "the town class is exactly Families.SEATS' 60 seats");
		check(palace.equals(Set.of("xuan")) && examples == 3, "the palace class is Xuan alone, and 3 nameless examples ship");
		check(homes == 0, "everyone at home in a household is alive and of that family (" + homes + " are not)");
		// looks: one index per part, inside its vocabulary (Addendum B)
		List<String> keys = FamilyTrees.lookKeys();
		int badLook = 0, withLook = 0;
		for (FamilyTrees.Person p : FamilyTrees.people()) {
			int[] l = FamilyTrees.look(p.i());
			if (l == null) continue;
			withLook++;
			for (int k = 0; k < l.length; k++) if (l[k] < -1 || l[k] >= FamilyTrees.lookVocab().get(keys.get(k)).size()) badLook++;
		}
		check(keys.size() == 16 && keys.equals(new ArrayList<>(FamilyTrees.lookVocab().keySet())) && withLook == people && badLook == 0, "every person has a look of 16 parts inside the vocabulary (" + withLook + " looks, " + badLook + " parts out of range)");
		// D-H9: LINKS_R1
		int r1 = 0;
		for (FamilyTrees.Person p : FamilyTrees.people()) if (inR1(p.i())) r1++;
		long links = linksR1();
		check(r1 == R1_PEOPLE, "every r1 pid is still in the trees (" + r1 + " of " + R1_PEOPLE + ")");
		check(links == LINKS_R1, String.format("LINKS_R1: the r1 people's names, sexes and links are unchanged (%dL)", links));
	}

	static boolean inR1(String pid) {
		Integer max = R1.get(FamilyTrees.houseOf(pid));
		int n = FamilyTrees.index(pid);
		return max != null && n >= 1 && n <= max;
	}

	/** FNV-1a 64 over every r1 person's name, sex, parents, partners and children, links outside r1 left out. */
	static long linksR1() {
		long h = 0xcbf29ce484222325L;
		for (FamilyTrees.Person p : FamilyTrees.people()) {
			if (!inR1(p.i())) continue;
			StringBuilder sb = new StringBuilder();
			sb.append(p.i()).append('|').append(p.n()).append('|').append(p.f() ? 1 : 0).append('|').append(r1(p.fa())).append('|').append(r1(p.mo())).append('|');
			for (String s : p.p()) if (inR1(s)) sb.append(s).append(',');
			sb.append('|');
			for (String s : p.c()) if (inR1(s)) sb.append(s).append(',');
			sb.append('\n');
			for (byte b : sb.toString().getBytes(StandardCharsets.UTF_8)) { h ^= b & 0xff; h *= 0x100000001b3L; }
		}
		return h;
	}

	static String r1(String pid) { return pid != null && inR1(pid) ? pid : ""; }

	/* ------------------------------------------------------------------ 2. the families data inside the trees */

	static void data() {
		int heads = 0, named = 0, heirs = 0;
		for (Families.House hs : Families.houses().values()) {
			FamilyTrees.Family f = FamilyTrees.family(hs.id);
			check(f != null && "house".equals(f.kind()), "house " + hs.id + " has its tree");
			if (f == null) continue;
			FamilyTrees.Person h = FamilyTrees.person(f.head());
			int hr = Math.max(0, Math.min(10, hs.head.realm));
			// the hearth families' heads are "Shu (generated)" in the data: the trees gave them their names
			boolean generated = hs.head.name.endsWith("(generated)");
			check(h != null && h.a() && (generated ? h.n().startsWith(Families.surname(hs.id) + " ") : hs.head.name.equals(h.n()) && h.f() == hs.head.female) && h.r() == hr,
				hs.id + "'s head in the tree is the data's " + (generated ? "(a generated name and sex)" : hs.head.name + " (sex,") + " realm " + hr + ")");
			heads++;
			for (Families.Person p : hs.roster_seed) {
				if (!"heir".equals(p.role) && !"steward".equals(p.role) && !"office".equals(p.role)) continue;
				FamilyTrees.Person t = living(hs.id, p.name);
				int want = Math.max(0, Math.min(hr, p.realm));
				check(t != null && t.f() == p.female && t.r() == want && p.role.equals(t.o()), hs.id + "'s " + p.role + " " + p.name + " is in the tree with the data's sex and realm " + want + (t == null ? " (missing)" : " (" + t.i() + ", realm " + t.r() + ", " + t.o() + ")"));
				if (t != null && "office".equals(p.role)) check(slug(p.title).equals(t.t()), hs.id + "'s office holder " + p.name + " has the slug of the data's title (" + t.t() + ")");
				named++;
			}
		}
		for (Families.Branch b : Families.branches().values()) {
			FamilyTrees.Family f = FamilyTrees.family(b.id);
			check(f != null && "branch".equals(f.kind()) && b.parent.equals(f.house()), "branch " + b.id + " has its tree under " + b.parent);
			if (f == null) continue;
			FamilyTrees.Person h = FamilyTrees.person(f.head());
			int hr = Math.max(0, Math.min(10, b.head.realm));
			check(h != null && h.a() && b.head.name.equals(h.n()) && h.f() == b.head.female && h.r() == hr, b.id + "'s head in the tree is the data's " + b.head.name + " (sex, realm " + hr + ")");
			heads++;
			if (b.heir != null) {
				FamilyTrees.Person t = living(b.id, b.heir.name);
				check(t != null && t.f() == b.heir.female && "heir".equals(t.o()), b.id + "'s heir " + b.heir.name + " is in the tree with the data's sex");
				heirs++;
			}
		}
		check(heads == 148 && named == 120, "148 heads and 120 named officers of the data checked in the trees (" + heads + ", " + named + ", and " + heirs + " branch heirs)");
		FamilyTrees.Person wen = FamilyTrees.person(FamilyTrees.family("wen").head());
		check(wen != null && "Wen Yin".equals(wen.n()) && wen.f() && Families.house("wen").head.female, "Wen Yin is a matriarch in the data and the trees (D-H11)");
	}

	static FamilyTrees.Person living(String family, String name) {
		for (FamilyTrees.Person p : FamilyTrees.members(family)) if (p.a() && name.equals(p.n())) return p;
		return null;
	}

	static String slug(String title) {
		if (title == null) return null;
		String s = title.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
		return s.replaceAll("^_+|_+$", "");
	}

	/* ------------------------------------------------------------------ 3. every family */

	static void families() {
		int dupFamilies = 0, above = 0, sized = 0, wrong = 0;
		StringBuilder why = new StringBuilder();
		for (FamilyTrees.Family f : FamilyTrees.families()) {
			Set<String> names = new HashSet<>();
			for (FamilyTrees.Person p : FamilyTrees.members(f.id())) if (p.a() && !names.add(p.n())) { dupFamilies++; why.append(' ').append(p.n()); }
			if (f.household().isEmpty()) continue;
			int hr = FamilyTrees.person(f.household().get(0)).r();
			for (String pid : f.household()) if (FamilyTrees.person(pid).r() > hr) above++;
			if (!"estate".equals(f.seat()) && !"town".equals(f.seat()) && !"palace".equals(f.seat())) continue;
			sized++;
			Families.Branch b = Families.branch(f.id());
			int target = b != null ? b.members_target : Families.house(f.id()).members_target;
			if (f.household().size() != target || FamilyTrees.target(f.id()) != target) { wrong++; why.append(' ').append(f.id()).append('=').append(f.household().size()).append('/').append(target); }
		}
		check(dupFamilies == 0, "living names are unique within each family (" + dupFamilies + why + ")");
		check(above == 0, "nobody at home stands above their household's head (" + above + ")");
		check(sized == 99 && wrong == 0, "each of the 99 placed households is exactly its members_target (" + sized + " checked, " + wrong + " not" + why + ")");
		check("qiao:67".equals(FamilyTrees.fixedByName("qiao_b4", "Qiao Wei", false)) && FamilyTrees.fixedByName("qiao", "Qiao Wei", false) == null
			&& FamilyTrees.fixedByName("qiao_b4", "Qiao Wei", true) == null, "fixedByName: Qiao Wei is qiao:67 within qiao_b4 only, and nobody within qiao (the dead past head) or as a woman");
		check("murong".equals(FamilyTrees.houseOf("murong:12")) && FamilyTrees.index("murong:12") == 12 && FamilyTrees.household("nobody").isEmpty() && FamilyTrees.person("nobody:1") == null, "houseOf, index, an unknown seat and pid");
	}

	/* ------------------------------------------------------------------ 4. the 38 estates */

	static final String[] RANKED = {"head", "heir", "steward", "office", "warden", "kin"};

	static int place(Roster.Member m) {
		if (m.id == 0) return 0;
		for (int i = 1; i < RANKED.length; i++) if (RANKED[i].equals(m.role)) return i;
		return -1;
	}

	/** One member as a string, every field a roster keeps. */
	static String text(Roster.Member m) {
		return m.id + "|" + m.name + "|" + m.rank + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female + "|" + m.pid + "|" + m.title + "|" + m.age + "|" + m.rel;
	}

	static String text(List<Roster.Member> ro) {
		StringBuilder sb = new StringBuilder();
		for (Roster.Member m : ro) sb.append(text(m)).append('\n');
		return sb.toString();
	}

	/** Checks a tree household: ids in order, pids of that seat's household, ranks and roles, order head, heirs, stewards, offices, wardens, kin. */
	static boolean household(String seat, List<Roster.Member> ro, boolean head, StringBuilder why) {
		List<String> want = new ArrayList<>(FamilyTrees.family(seat).household());
		if (!head) want.remove(TreeRoster.EMPEROR);
		boolean ok = ro.size() == want.size();
		Set<String> pids = new HashSet<>();
		int last = 0;
		for (int i = 0; ok && i < ro.size(); i++) {
			Roster.Member m = ro.get(i);
			FamilyTrees.Person p = FamilyTrees.person(m.pid);
			ok = m.id == i && p != null && pids.add(m.pid) && want.contains(m.pid) && p.n().equals(m.name) && p.f() == m.female && java.util.Objects.equals(p.g(), m.age)
				&& java.util.Objects.equals(p.t(), m.title) && m.r == p.r() && m.rel == null && m.j >= 0 && m.j < Data.REALMS[m.r].n() && m.ms >= 0 && m.ms < Data.M_STAGE_N;
			if (!ok) { why.append(" member ").append(i).append(" is not its tree person"); break; }
			if (head && i == 0) ok = "head".equals(p.o()) && m.rank == Data.RANK_LEADER && m.role.equals(m.female ? "matriarch" : "patriarch");
			else {
				int at = head ? place(m) : Math.max(1, place(m));
				ok = m.rank == 0 && at >= last && at >= 1 && (at == 5 ? !TreeRoster.isPost(p.o()) : p.o().equals(m.role));
				last = at;
			}
			if (!ok) why.append(" member ").append(i).append(" (").append(m.role).append(") is out of order or rank");
		}
		return ok;
	}

	static void estates() {
		Map<String, JsonObject> old = firstSpecs();
		int same = 0, differ = 0, bad = 0;
		for (int i = 0; i < EstateSeats.ORDER.size(); i++) {
			String seat = EstateSeats.ORDER.get(i);
			long seed = 0xE57A7E00L + i * 7919L;
			List<Roster.Member> ro = TreeRoster.estate(seat, seed), again = TreeRoster.estate(seat, seed), other = TreeRoster.estate(seat, seed * 31 + 7);
			StringBuilder why = new StringBuilder();
			check(household(seat, ro, true, why), seat + ": the tree household in order head, heirs, stewards, offices, wardens, kin, every member its tree person" + why);
			check(text(ro).equals(text(again)), seat + ": the same seed gives the same people twice");
			boolean names = ro.size() == other.size();
			for (int k = 0; names && k < ro.size(); k++) names = ro.get(k).name.equals(other.get(k).name) && ro.get(k).r == other.get(k).r && ro.get(k).pid.equals(other.get(k).pid);
			check(names, seat + ": another seed draws only steps and martial stages, never the people");
			List<String> titles = TreeRoster.titles(ro);
			EstateSpec e = Estates.spec(seat, ro, titles, seed, i % 4, 77L, 63, "print");
			check(e.v == 1, seat + ": the tree spec is drawer version 1");
			// titles by member id: the office holders' English (TitleText), "" elsewhere, up to the last office holder
			boolean tOk = true;
			int lastOffice = -1;
			for (Roster.Member m : ro) if ("office".equals(m.role)) lastOffice = m.id;
			tOk = titles.size() == lastOffice + 1 && (lastOffice < 0 ? e.titles == null : e.titles == titles);
			for (int k = 0; tOk && k < titles.size(); k++) {
				Roster.Member m = ro.get(k);
				String en = "office".equals(m.role) && m.title != null ? TitleText.en(m.title) : null;
				tOk = titles.get(k).equals(en == null ? "" : en);
			}
			check(tOk, seat + ": the spec's titles are indexed by member id (" + titles + ")");
			JsonObject a = old.get(seat);
			if (a == null) { bad++; continue; }
			// the same draw as the dump's first line (the print seed, gate 0, world seed 77, anchor "print")
			JsonObject b = new Gson().toJsonTree(Estates.spec(seat, ro, titles, seed, 0, 77L, 63, "print")).getAsJsonObject();
			Map<String, Object> diff = new TreeMap<>();
			for (String k : new String[]{"headRole", "heirs", "stewards", "offices", "wardens", "kin"})
				if (!a.get(k).equals(b.get(k))) diff.put(k, k.equals("headRole") ? b.get(k).getAsString() : (Object) b.get(k).getAsInt());
			Map<String, Object> want = DIFFER.getOrDefault(seat, Map.of());
			check(diff.equals(new TreeMap<>(want)), seat + ": the tree household's posts differ from 2.5.1.6's spec exactly as D-H3 and D-H11 say (" + diff + ", wanted " + want + ")");
			if (diff.isEmpty()) same++; else differ++;
			// every field but the counts and titles is the old spec's
			List<String> others = new ArrayList<>();
			for (String k : a.keySet()) if (!Set.of("headRole", "heirs", "stewards", "offices", "wardens", "kin", "titles").contains(k) && !a.get(k).equals(b.get(k))) others.add(k);
			for (String k : b.keySet()) if (!a.has(k)) others.add(k);
			check(others.isEmpty(), seat + ": the tree spec keeps every other field of the old one (" + others + ")");
		}
		check(same == 31 && differ == 7 && bad == 0, "31 estates keep 2.5.1.6's posts and 7 differ (" + same + ", " + differ + ", " + bad + " without a dump line)");
	}

	/** The dump's first line of each seat (its print seed, gate 0, world seed 77, anchor "print"). */
	static Map<String, JsonObject> firstSpecs() {
		Map<String, JsonObject> out = new HashMap<>();
		try { for (String l : Files.readAllLines(SPECS, StandardCharsets.UTF_8)) { String[] w = l.split("\t", 6); out.putIfAbsent(w[0], JsonParser.parseString(w[5]).getAsJsonObject()); } }
		catch (IOException ex) { check(false, "the old spec dump " + SPECS.toAbsolutePath() + " is readable (" + ex + ")"); }
		return out;
	}

	/* ------------------------------------------------------------------ 4b. the old Estates.spec, field by field */

	/** The calls the dump covers: {seed, gate, worldSeed, anchorId} for seat i of EstateSeats.ORDER. */
	static List<Object[]> calls(int i) {
		List<Object[]> out = new ArrayList<>();
		long[] seeds = {0xE57A7E00L + i * 7919L, 1L, 42L, 0x9E3779B97F4A7C15L * (i + 1)};
		for (long seed : seeds) for (int gate = 0; gate < 4; gate++) out.add(new Object[]{seed, gate, 77L, "print"});
		out.add(new Object[]{seeds[0], i % 4, 123456789L, ""});
		return out;
	}

	static String line(String seat, Object[] c, EstateSpec e) {
		return seat + "\t" + c[0] + "\t" + c[1] + "\t" + c[2] + "\t" + c[3] + "\t" + new Gson().toJson(e);
	}

	/** MT_RECORD_SPECS=1: writes the dump when it is not there yet (never over an existing one). Taken on 2.5.1.6's Estates.spec. */
	static void recordSpecs() {
		if (Files.exists(SPECS)) { System.out.println("trees: " + SPECS + " is already recorded; not rewritten"); return; }
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < EstateSeats.ORDER.size(); i++) {
			String seat = EstateSeats.ORDER.get(i);
			for (Object[] c : calls(i)) lines.add(line(seat, c, Estates.spec(seat, (Long) c[0], (Integer) c[1], (Long) c[2], 63, (String) c[3])));
		}
		try {
			Files.createDirectories(SPECS.getParent());
			Files.write(SPECS, lines, StandardCharsets.UTF_8);
			System.out.println("trees: recorded " + lines.size() + " old specs to " + SPECS.toAbsolutePath());
		} catch (IOException ex) { throw new IllegalStateException(ex); }
	}

	/** The old spec(seat, seed, ...) equals the pre-change dump field by field on all 38 seats, titles included. */
	static void oldSpecs() {
		List<String> want;
		try { want = Files.readAllLines(SPECS, StandardCharsets.UTF_8); }
		catch (IOException ex) { check(false, "the old spec dump " + SPECS.toAbsolutePath() + " is readable (" + ex + ")"); return; }
		int at = 0, same = 0, bad = 0;
		Set<String> seats = new HashSet<>();
		for (int i = 0; i < EstateSeats.ORDER.size(); i++) {
			String seat = EstateSeats.ORDER.get(i);
			for (Object[] c : calls(i)) {
				if (at >= want.size()) { bad++; continue; }
				String[] w = want.get(at++).split("\t", 6);
				if (!w[0].equals(seat) || !w[1].equals(String.valueOf(c[0])) || !w[2].equals(String.valueOf(c[1]))) { bad++; continue; }
				JsonObject a = JsonParser.parseString(w[5]).getAsJsonObject();
				JsonObject b = new Gson().toJsonTree(Estates.spec(seat, (Long) c[0], (Integer) c[1], (Long) c[2], 63, (String) c[3])).getAsJsonObject();
				List<String> diff = new ArrayList<>();
				for (String k : a.keySet()) if (!a.get(k).equals(b.get(k))) diff.add(k);
				for (String k : b.keySet()) if (!a.has(k)) diff.add(k);
				if (diff.isEmpty()) { same++; seats.add(seat); }
				else { bad++; if (bad <= 5) check(false, "old spec of " + seat + " seed " + c[0] + " gate " + c[1] + " differs in " + diff); }
			}
		}
		check(bad == 0 && at == want.size() && seats.size() == 38, "the old Estates.spec equals the 2.5.1.6 dump field by field, titles included (" + same + " of " + want.size() + " calls on " + seats.size() + " seats the same, " + bad + " differ)");
	}

	/* ------------------------------------------------------------------ 5. the 60 town seats */

	static void towns() {
		int ok = 0;
		for (String seat : Families.SEATS.keySet()) {
			Families.Branch b = Families.branch(seat);
			int target = b != null ? b.members_target : Families.houseOf(seat).members_target;
			List<Roster.Member> ro = TreeRoster.house(seat, 77L);
			StringBuilder why = new StringBuilder();
			boolean good = household(seat, ro, true, why);
			check(good, seat + ": the town seat's tree household, in order, every member its tree person" + why);
			// a lot keeps 9 posts; an established house's compound clamp(members_target, 4, 16)
			int room = Families.established(seat) ? Math.max(4, Math.min(target, 16)) : 9;
			check(ro.size() == target && ro.size() <= room, seat + ": " + ro.size() + " people, its members_target " + target + ", within the " + room + " posts of its " + (Families.established(seat) ? "compound" : "lot"));
			Families.Person head = b != null ? b.head : Families.houseOf(seat).head;
			check(ro.get(0).name.equals(head.name), seat + " is led by " + head.name);
			check(text(ro).equals(text(TreeRoster.house(seat, 77L))), seat + ": the same seed gives the same people twice");
			if (good) ok++;
		}
		check(ok == 60, "60 town seats take their tree households (" + ok + ")");
	}

	/* ------------------------------------------------------------------ 6. the wing and the Emperor */

	static void wing() {
		List<Roster.Member> w = TreeRoster.wing(21L);
		StringBuilder why = new StringBuilder();
		check(household("xuan", w, false, why), "the wing's household is Xuan's minus the Emperor, in order heir, steward, offices, wardens, the rest" + why);
		int officers = 0, leaders = 0, firstOfficers = 0;
		for (Roster.Member m : w) {
			if (TreeRoster.isPost(m.role)) officers++;
			if (m.rank == Data.RANK_LEADER || "patriarch".equals(m.role) || "matriarch".equals(m.role) || TreeRoster.EMPEROR.equals(m.pid)) leaders++;
		}
		for (int i = 0; i < Math.min(PalaceWing.OFFICERS, w.size()); i++) if (TreeRoster.isPost(w.get(i).role)) firstOfficers++;
		check(w.size() == PalaceWing.POSTS && PalaceWing.POSTS == FamilyTrees.household("xuan").size() - 1, "the wing keeps PalaceWing.POSTS (" + PalaceWing.POSTS + ") people, Xuan's household less one (" + w.size() + ", " + FamilyTrees.household("xuan").size() + ")");
		check(leaders == 0, "nobody in the wing leads it, and the Emperor is not there (" + leaders + ")");
		check(officers == PalaceWing.OFFICERS && firstOfficers == PalaceWing.OFFICERS, "the wing's " + PalaceWing.OFFICERS + " officers (heir, steward, two offices, ten wardens) come first (" + officers + ", " + firstOfficers + ")");
		check(PalaceWing.BEDS > 0 && PalaceWing.BEDS < PalaceWing.POSTS, "the wing's frozen bed count is a share of its people (" + PalaceWing.BEDS + ")");
		check(text(w).equals(text(TreeRoster.wing(21L))), "the wing: the same seed gives the same people twice");
	}

	static void crown() {
		WorldData.Site cap = new WorldData.Site();
		cap.kind = "capital";
		cap.id = "capital_test";
		String[] roles = {"guard", "guard", "palaceguard", "captain", "emperor", "tourney_judge"};
		for (String role : roles) {
			Roster.Member m = new Roster.Member();
			m.id = cap.roster.size(); m.role = role; m.name = "Li Wei " + m.id; m.r = role.equals("captain") ? 3 : 0; m.j = 1; m.ms = 7;
			cap.roster.add(m);
		}
		String before = text(cap.roster);
		TreeRoster.crown(cap);
		Roster.Member e = cap.roster.get(4);
		FamilyTrees.Person p = FamilyTrees.person(TreeRoster.EMPEROR);
		check(p != null && "head".equals(p.o()) && "xuan".equals(p.h()) && p.r() == 7 && Integer.valueOf(200).equals(p.g()), "xuan:9 is House Xuan's head, realm 7, age 200");
		check(TreeRoster.EMPEROR.equals(e.pid) && "The Emperor".equals(e.name) && !e.female && Integer.valueOf(200).equals(e.age) && e.r == 7 && e.j == Data.REALMS[7].n() - 1 && e.ms == 7 && "emperor".equals(e.role) && e.rank == 0,
			"crown: the Emperor is xuan:9, The Emperor, age 200, realm 7 at its last step, his martial stage and role kept (" + text(e) + ")");
		boolean others = true;
		String[] b = before.split("\n"), a = text(cap.roster).split("\n");
		for (int i = 0; i < b.length; i++) if (i != 4 && !b[i].equals(a[i])) others = false;
		check(others, "crown touches nobody but the Emperor");
		String once = text(cap.roster);
		TreeRoster.crown(cap);
		check(once.equals(text(cap.roster)), "crowning twice changes nothing");
		WorldData.Site town = new WorldData.Site();
		town.kind = "town";
		Roster.Member g = new Roster.Member(); g.role = "guard"; g.name = "Wang Jun"; town.roster.add(g);
		String t0 = text(town.roster);
		TreeRoster.crown(town);
		check(t0.equals(text(town.roster)), "a roster without an emperor is left alone");
	}

	/* ------------------------------------------------------------------ 7. nameless families */

	static void nameless() {
		List<String> reserved = Families.reserved();
		int seeds = 10000, bad = 0, partnered = 0, married = 0, people = 0;
		int[] sizes = new int[10];
		String first = null;
		for (int s = 1; s <= seeds; s++) {
			long seed = s * 0x9E3779B97F4A7C15L;
			boolean ages2 = (s & 1) == 0;   // 2.5.1.8: half the seeds on the first minimum ages, half on the r2 row
			List<Roster.Member> ro = NamelessTree.of(seed, reserved, ages2);
			String why = nameless(ro, reserved, ages2 ? NamelessTree.MIN_AGE_R2 : NamelessTree.MIN_AGE);
			if (why == null && !text(ro).equals(text(NamelessTree.of(seed, reserved, ages2)))) why = "not the same twice";
			if (why != null) { bad++; if (first == null) first = "seed " + s + ": " + why + "\n" + text(ro); continue; }
			sizes[ro.size()]++;
			people += ro.size();
			if (ro.get(0).rel.startsWith("p=")) partnered++;
			for (Roster.Member m : ro) if (m.rel.contains("p=") && m.id > 1 && !m.rel.startsWith("p=")) { married++; break; }
		}
		check(bad == 0, "NamelessTree.of on " + seeds + " seeds: 4 to 8 people, ages and realms by the minimum ages and inside their life, the head at least 48, children 18 under each parent, partners opposite, no lone parent but a widowed one, unique names, no reserved surname, rel ids in range, the same twice (" + bad + " fail" + (first == null ? "" : "; " + first) + ")");
		check(partnered > seeds * 0.74 && partnered < seeds * 0.86, "about 80 % of nameless heads have a living partner (" + partnered + " of " + seeds + ")");
		boolean spread = true;
		for (int n = 4; n <= 8; n++) spread &= sizes[n] > seeds / 10;
		check(spread, "nameless families of every size 4 to 8 (" + java.util.Arrays.toString(java.util.Arrays.copyOfRange(sizes, 4, 9)) + ")");
		check(married > seeds / 10, "some eldest children have a partner and children at home (" + married + ")");
		System.out.printf(java.util.Locale.ROOT, "Trees: nameless families on %d seeds: %.2f people each, %d with a living partner, %d with the eldest married, sizes 4..8 %s%n",
			seeds, people / (double) seeds, partnered, married, java.util.Arrays.toString(java.util.Arrays.copyOfRange(sizes, 4, 9)));
	}

	/** The first rule a nameless household breaks, or null. */
	static String nameless(List<Roster.Member> ro, List<String> reserved, int[] minAge) {
		if (ro.size() < 4 || ro.size() > 8) return ro.size() + " people";
		Set<String> names = new HashSet<>();
		Roster.Member h = ro.get(0);
		if (h.rank != Data.RANK_LEADER || !h.role.equals(h.female ? "matriarch" : "patriarch")) return "the head is not first";
		if (h.age == null || h.age < NamelessTree.HEAD_AGE) return "the head is under 48";
		String surname = h.name.split(" ")[0];
		int heirs = 0;
		List<Map<String, String>> rel = new ArrayList<>();
		for (int i = 0; i < ro.size(); i++) {
			Roster.Member m = ro.get(i);
			if (m.id != i) return "ids out of order";
			if (!names.add(m.name)) return "two named " + m.name;
			if (reserved.contains(m.name.split(" ")[0])) return m.name + " has a reserved surname";
			if (m.pid != null || m.title != null) return m.name + " has a pid or title";
			if (m.age == null || m.age < minAge[Math.min(7, m.r)] || m.age > Data.LIFESPAN[m.r]) return m.name + " is " + m.age + " at realm " + m.r;
			if (m.r > h.r) return m.name + " stands above the head";
			if (m.j < 0 || m.j >= Data.REALMS[m.r].n() || m.ms < 0 || m.ms >= Data.M_STAGE_N) return m.name + "'s step or stage is out of range";
			if (i > 0 && m.rank != 0) return m.name + " has a rank";
			if ("heir".equals(m.role)) heirs++;
			if (m.rel == null || m.rel.isEmpty()) return m.name + " has no rel";
			Map<String, String> kv = new HashMap<>();
			for (String part : m.rel.split(",")) {
				String[] q = part.split("=");
				if (q.length == 1 && q[0].equals("w")) { kv.put("w", ""); continue; }
				if (q.length != 2 || !Set.of("f", "m", "p").contains(q[0]) || kv.containsKey(q[0])) return m.name + "'s rel " + m.rel;
				int id;
				try { id = Integer.parseInt(q[1]); } catch (NumberFormatException e) { return m.name + "'s rel " + m.rel; }
				if (id < 0 || id >= ro.size() || id == i) return m.name + "'s rel id out of range: " + m.rel;
				kv.put(q[0], q[1]);
			}
			rel.add(kv);
		}
		if (heirs != 1) return heirs + " heirs";
		for (int i = 0; i < ro.size(); i++) {
			Roster.Member m = ro.get(i);
			Map<String, String> kv = rel.get(i);
			if (kv.containsKey("p")) {
				int q = Integer.parseInt(kv.get("p"));
				if (ro.get(q).female == m.female) return m.name + " and their partner are of one sex";
				if (!String.valueOf(i).equals(rel.get(q).get("p"))) return m.name + "'s partner does not name them";
				if (kv.containsKey("w")) return m.name + " is widowed with a living partner";
			}
			if (kv.containsKey("f") && ro.get(Integer.parseInt(kv.get("f"))).female) return m.name + "'s father is a woman";
			if (kv.containsKey("m") && !ro.get(Integer.parseInt(kv.get("m"))).female) return m.name + "'s mother is a man";
			List<Integer> parents = new ArrayList<>();
			if (kv.containsKey("f")) parents.add(Integer.parseInt(kv.get("f")));
			if (kv.containsKey("m")) parents.add(Integer.parseInt(kv.get("m")));
			for (int q : parents) if (ro.get(q).age - m.age < NamelessTree.GAP) return m.name + " is not 18 younger than " + ro.get(q).name;
			if (parents.size() == 2 && !String.valueOf(parents.get(1)).equals(rel.get(parents.get(0)).get("p"))) return m.name + "'s parents are not partners";
			if (parents.size() == 1 && !rel.get(parents.get(0)).containsKey("w")) return m.name + "'s one parent is a lone parent, not widowed";
			if (i > 0 && parents.isEmpty() && !kv.containsKey("p")) return m.name + " is nobody's kin";
			if (parents.isEmpty() && i > 0 && kv.containsKey("p") && m.name.startsWith(surname + " ") && ro.size() > 0) return m.name + " married in with the family's own surname";
			if (!parents.isEmpty() && !m.name.startsWith(surname + " ")) return m.name + " is of the blood without its surname";
			if ("heir".equals(m.role) && (parents.isEmpty() || parents.get(0) != 0 && (parents.size() < 2 || parents.get(1) != 0))) return "the heir is not the head's child";
		}
		// the heir is the head's eldest child
		int eldest = -1, oldest = -1;
		for (int i = 1; i < ro.size(); i++) {
			Map<String, String> kv = rel.get(i);
			if (("0".equals(kv.get("f")) || "0".equals(kv.get("m"))) && ro.get(i).age > oldest) { oldest = ro.get(i).age; eldest = i; }
		}
		if (eldest < 0 || !"heir".equals(ro.get(eldest).role)) return "the heir is not the eldest child";
		return null;
	}
}
