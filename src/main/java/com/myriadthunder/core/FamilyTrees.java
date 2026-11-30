package com.myriadthunder.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.1.7: the family trees (src/main/resources/myriadthunder_family_trees.json, packed by tools/derive/trees_pack.py from
 * the r1 trees), loaded once from Data.init on both sides; immutable maps by pid and by family. Nothing reads it at draw
 * time (D-G4): tree rosters are built at siting and saved, so a plan stays a pure function of its site.
 *
 * OWNER: WP-H (release design w517/design.md, section 2.1, section 3.4 item 2, D-H1).
 *
 * The records keep the fields WP-0's stub gave them; the pack's further fields (gn, look, la, a family's target) and the
 * look vocabulary are read through their own methods (generation, look, apparentAge, target, lookKeys, lookVocab).
 */
public final class FamilyTrees {
	private FamilyTrees() {}

	/** One person of the trees (section 2.1's fields): pid, name, female, alive, age (living only), realm, tree role, title slug, family id, father, mother, partners, children. */
	public record Person(String i, String n, boolean f, boolean a, Integer g, int r, String o, String t, String h, String fa, String mo, List<String> p, List<String> c) {}

	/** One family: a house, a branch or a nameless example (section 2.1's fields; seat is the derived class of D-H13). */
	public record Family(String id, String kind, String house, String parent, int tier, String head, List<String> household, List<String> elsewhere, List<String> line, String founder, String seat) {}

	static final String RESOURCE = "/myriadthunder_family_trees.json";

	private static volatile Map<String, Person> PEOPLE;
	private static volatile Map<String, Family> FAMILIES;
	private static volatile Map<String, List<Person>> BY_FAMILY;
	private static volatile Map<String, Integer> GEN, LA, TARGET;
	private static volatile Map<String, int[]> LOOK;
	private static volatile List<String> LOOK_KEYS;
	private static volatile Map<String, List<String>> LOOK_VOCAB;
	private static volatile Map<String, Object> META;

	/** Loads the resource once (synchronized, volatile fields); a missing or broken file throws. Called from Data.init. */
	public static synchronized void load() {
		if (PEOPLE != null) return;
		JsonObject root;
		try (InputStream in = FamilyTrees.class.getResourceAsStream(RESOURCE)) {
			if (in == null) throw new IllegalStateException("myriadthunder_family_trees.json is missing from the jar");
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (java.io.IOException | RuntimeException e) {
			throw new IllegalStateException("myriadthunder_family_trees.json could not be read", e);
		}
		try {
			Map<String, Object> meta = new LinkedHashMap<>();
			JsonObject jm = root.getAsJsonObject("meta");
			for (String k : jm.keySet()) {
				JsonElement v = jm.get(k);
				meta.put(k, v.isJsonPrimitive() ? (v.getAsJsonPrimitive().isNumber() ? (Object) v.getAsInt() : v.getAsString()) : v.toString());
			}
			List<String> keys = new ArrayList<>();
			for (JsonElement e : root.getAsJsonArray("lookKeys")) keys.add(e.getAsString());
			Map<String, List<String>> vocab = new LinkedHashMap<>();
			JsonObject jv = root.getAsJsonObject("lookVocab");
			for (String k : jv.keySet()) vocab.put(k, strings(jv.getAsJsonArray(k)));
			Map<String, Family> fams = new LinkedHashMap<>();
			Map<String, Integer> target = new LinkedHashMap<>();
			for (JsonElement e : root.getAsJsonArray("families")) {
				JsonObject o = e.getAsJsonObject();
				Family f = new Family(str(o, "id"), str(o, "kind"), str(o, "house"), str(o, "parent"), o.get("tier").getAsInt(), str(o, "head"),
					strings(o.getAsJsonArray("household")), strings(o.getAsJsonArray("elsewhere")), strings(o.getAsJsonArray("line")), str(o, "founder"), str(o, "seat"));
				if (fams.put(f.id(), f) != null) throw new IllegalStateException("family " + f.id() + " is listed twice");
				if (o.has("target") && !o.get("target").isJsonNull()) target.put(f.id(), o.get("target").getAsInt());
			}
			Map<String, Person> people = new LinkedHashMap<>();
			Map<String, Integer> gen = new LinkedHashMap<>(), la = new LinkedHashMap<>();
			Map<String, int[]> look = new LinkedHashMap<>();
			Map<String, List<Person>> by = new LinkedHashMap<>();
			for (JsonElement e : root.getAsJsonArray("people")) {
				JsonObject o = e.getAsJsonObject();
				Integer g = o.has("g") && !o.get("g").isJsonNull() ? o.get("g").getAsInt() : null;
				Person p = new Person(str(o, "i"), str(o, "n"), o.get("f").getAsInt() == 1, o.get("a").getAsInt() == 1, g, o.get("r").getAsInt(), str(o, "o"), str(o, "t"),
					str(o, "h"), str(o, "fa"), str(o, "mo"), strings(o.getAsJsonArray("p")), strings(o.getAsJsonArray("c")));
				if (p.i() == null || p.i().indexOf(':') <= 0) throw new IllegalStateException("a person without a pid: " + o);
				if (people.put(p.i(), p) != null) throw new IllegalStateException("pid " + p.i() + " is listed twice");
				if (!fams.containsKey(p.h())) throw new IllegalStateException(p.i() + " belongs to no family (" + p.h() + ")");
				by.computeIfAbsent(p.h(), k -> new ArrayList<>()).add(p);
				if (o.has("gn") && !o.get("gn").isJsonNull()) gen.put(p.i(), o.get("gn").getAsInt());
				if (o.has("la") && !o.get("la").isJsonNull()) la.put(p.i(), o.get("la").getAsInt());
				if (o.has("look") && o.get("look").isJsonArray()) {
					JsonArray a = o.getAsJsonArray("look");
					int[] l = new int[a.size()];
					for (int k = 0; k < l.length; k++) l[k] = a.get(k).getAsInt();
					if (l.length != keys.size()) throw new IllegalStateException(p.i() + "'s look has " + l.length + " parts, not " + keys.size());
					look.put(p.i(), l);
				}
			}
			for (Family f : fams.values()) for (String pid : f.household()) if (!people.containsKey(pid)) throw new IllegalStateException("family " + f.id() + " keeps " + pid + " at home, who is not in the trees");
			Map<String, List<Person>> byRo = new LinkedHashMap<>();
			for (Map.Entry<String, List<Person>> en : by.entrySet()) byRo.put(en.getKey(), List.copyOf(en.getValue()));
			META = Collections.unmodifiableMap(meta);
			LOOK_KEYS = List.copyOf(keys);
			LOOK_VOCAB = Collections.unmodifiableMap(vocab);
			FAMILIES = Collections.unmodifiableMap(fams);
			TARGET = Collections.unmodifiableMap(target);
			BY_FAMILY = Collections.unmodifiableMap(byRo);
			GEN = Collections.unmodifiableMap(gen);
			LA = Collections.unmodifiableMap(la);
			LOOK = Collections.unmodifiableMap(look);
			PEOPLE = Collections.unmodifiableMap(people);   // last: the loaded marker
		} catch (RuntimeException e) {
			throw new IllegalStateException("myriadthunder_family_trees.json is broken: " + e.getMessage(), e);
		}
	}

	static String str(JsonObject o, String k) { JsonElement e = o.get(k); return e == null || e.isJsonNull() ? null : e.getAsString(); }

	static List<String> strings(JsonArray a) {
		if (a == null) return List.of();
		List<String> out = new ArrayList<>(a.size());
		for (JsonElement e : a) out.add(e.getAsString());
		return List.copyOf(out);
	}

	static void ensure() { if (PEOPLE == null) load(); }

	public static Person person(String pid) { ensure(); return pid == null ? null : PEOPLE.get(pid); }
	public static Family family(String id) { ensure(); return id == null ? null : FAMILIES.get(id); }

	/** Every person, in pid order as packed. */
	public static Collection<Person> people() { ensure(); return PEOPLE.values(); }
	/** Every family (houses, branches, the nameless examples), in the pack's order. */
	public static Collection<Family> families() { ensure(); return FAMILIES.values(); }
	/** Everyone whose family is this one (h == id), dead and living, in pid order; empty for an unknown id. */
	public static List<Person> members(String familyId) { ensure(); List<Person> l = familyId == null ? null : BY_FAMILY.get(familyId); return l == null ? List.of() : l; }

	/** The people at home at a seat (estate, town seat or the palace), in tree order; empty for an unknown seat. */
	public static List<Person> household(String seatId) {
		Family f = family(seatId);
		if (f == null) return List.of();
		List<Person> out = new ArrayList<>(f.household().size());
		for (String pid : f.household()) out.add(PEOPLE.get(pid));
		return Collections.unmodifiableList(out);
	}

	/** The house of a pid ("murong" for "murong:12"): the pid's own prefix, which a person keeps when they marry into another house. */
	public static String houseOf(String pid) {
		if (pid == null) return null;
		int k = pid.indexOf(':');
		return k <= 0 ? null : pid.substring(0, k);
	}

	/** A pid's number n within its house (12 for "murong:12"), or -1 for a malformed pid. */
	public static int index(String pid) {
		if (pid == null) return -1;
		int k = pid.indexOf(':');
		try { return k <= 0 ? -1 : Integer.parseInt(pid.substring(k + 1)); } catch (NumberFormatException e) { return -1; }
	}

	/**
	 * Old worlds (D-T7): the pid of the living person of that one family (house or branch id, as a person's h) with this name and
	 * sex, or null. Keyed on the family and living people because the trees hold two "Qiao Wei" (a dead past head of qiao and
	 * the head of qiao_b4).
	 */
	public static String fixedByName(String familyId, String name, boolean female) {
		if (name == null) return null;
		for (Person p : members(familyId)) if (p.a() && p.f() == female && name.equals(p.n())) return p.i();
		return null;
	}

	/** A person's generation in their house (the pack's gn), or -1. */
	public static int generation(String pid) { ensure(); Integer g = pid == null ? null : GEN.get(pid); return g == null ? -1 : g; }
	/** A person's apparent age (the pack's la: 18 + 62 x age / lifespan, never above the true age), or null (the dead). */
	public static Integer apparentAge(String pid) { ensure(); return pid == null ? null : LA.get(pid); }
	/** A person's look: one index into lookVocab per lookKeys entry, -1 where the part is absent; a copy, or null. */
	public static int[] look(String pid) { ensure(); int[] l = pid == null ? null : LOOK.get(pid); return l == null ? null : l.clone(); }
	/** The look parts in the order of every look array. */
	public static List<String> lookKeys() { ensure(); return LOOK_KEYS; }
	/** The vocabulary of each look part, by part name. */
	public static Map<String, List<String>> lookVocab() { ensure(); return LOOK_VOCAB; }
	/** A family's members_target as packed (the household's size), or -1. */
	public static int target(String familyId) { ensure(); Integer t = familyId == null ? null : TARGET.get(familyId); return t == null ? -1 : t; }
	/** The pack's meta block (version, counts, source, sha256 of the source trees). */
	public static Map<String, Object> meta() { ensure(); return META; }
}
