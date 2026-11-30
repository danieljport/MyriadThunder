package com.myriadthunder.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.1.6: the old-world fixtures. A world saved by an older version is loaded as the game loads it and must come out
 * unchanged: its JSON, written again, holds the same keys and values as the file (compared as parsed trees, not as text),
 * and every site but the sects draws the plan it drew on the tree it was recorded on (proofs.txt beside the fixture, one
 * "id hash" line a site, "id hash estate" for a family estate). Run from the townprints task.
 *
 * 2.5.1.7 (design D-M5): a list of fixtures, each with what its world must hold. 2.5.1.3 (seatsV 2, every site at plan 18)
 * keeps its checks: no site holds an estate. 2.5.1.6 (the --audit world of the published 2.5.1.6 tree, seed "myriad
 * thunder") holds exactly the 38 estates its proofs name, each at plan 20 with an estate drawer of version 1, seatsV 3, no
 * "trails" key, no member with a pid (or any other 2.5.1.7 member key), and no Charter Court or palace wing site. The
 * fixture's keys.txt holds the Gson key sets of today's saved classes and the 2.0.0 cultivator fixtures, and its
 * cultivator.json a fresh cultivator, both taken on the untouched 2.5.1.6 tree (design D-M1, D-G3).
 *
 * MT_RECORD_OLDWORLD=1 writes the proofs (and for 2.5.1.6 keys.txt and cultivator.json) of a fixture that has none yet;
 * MT_RECORD_OLDWORLD=<label> writes that fixture's afresh. Only on a tree known to draw as that version did.
 */
final class OldWorldPrints {
	private OldWorldPrints() {}

	/**
	 * What a fixture's world must hold. estates: how many sites hold an estate (0: none may). estatePlanV, estateV, seatsV: the
	 * plan generation and drawer version of every estate, and the world's seatsV, or -1 for no check. keys: the 2.5.1.7 keys
	 * must be absent and keys.txt and cultivator.json hold.
	 */
	record Expect(int estates, int estatePlanV, int estateV, int seatsV, boolean keys) {}

	record Fixture(Path dir, String label, Expect expect) {}

	static final List<Fixture> FIXTURES = List.of(
		new Fixture(Path.of("fixtures", "2.5.1.3"), "2.5.1.3", new Expect(0, -1, -1, -1, false)),
		new Fixture(Path.of("fixtures", "2.5.1.6"), "2.5.1.6", new Expect(38, TownWards.ESTATES, 1, 3, true)));

	/** The member keys 2.5.1.7 adds (design 2.3): none may stand in an older world's save. */
	static final List<String> NEW_MEMBER_KEYS = List.of("pid", "title", "age", "rel");

	/** Returns the number of failures over every fixture. */
	static int run() {
		int bad = 0;
		for (Fixture f : FIXTURES) bad += run(f);
		return bad;
	}

	static boolean recording(Fixture f) {
		String r = System.getenv("MT_RECORD_OLDWORLD");
		return r != null && (r.equals(f.label()) || r.equals("1") && !Files.exists(f.dir().resolve("proofs.txt")));
	}

	/** One fixture. Returns the number of failures. */
	static int run(Fixture f) {
		String L = f.label();
		Expect x = f.expect();
		Path file = f.dir().resolve("myriadthunder_world.json"), proofs = f.dir().resolve("proofs.txt");
		boolean record = recording(f);
		int bad = 0;
		String text;
		try { text = Files.readString(file, StandardCharsets.UTF_8); }
		catch (java.io.IOException e) { System.out.println("townprints: FAIL old world " + L + ": cannot read " + file.toAbsolutePath() + ": " + e); return 1; }
		WorldData d = WorldData.GSON.fromJson(text, WorldData.class);
		JsonObject raw = JsonParser.parseString(text).getAsJsonObject();
		// the save, written again, must be the file's own tree: no key gained, none lost, no value moved
		List<String> diffs = new ArrayList<>();
		same("", raw, JsonParser.parseString(WorldData.GSON.toJson(d)), diffs);
		for (String s : diffs.subList(0, Math.min(10, diffs.size()))) System.out.println("townprints: FAIL old world " + L + " save " + s);
		if (!diffs.isEmpty()) { bad++; System.out.println("townprints: FAIL old world " + L + ": " + diffs.size() + " differences in the save written again"); }
		if (x.estates() == 0) for (WorldData.Site s : d.sites) if (s.estate != null) { bad++; System.out.println("townprints: FAIL old world " + L + ": " + s.id + " holds an estate"); }
		if (x.estates() > 0) for (WorldData.Site s : d.sites) {
			if (s.estate == null) continue;
			if (x.estatePlanV() >= 0 && s.planV != x.estatePlanV()) { bad++; System.out.println("townprints: FAIL old world " + L + ": estate " + s.id + " at plan " + s.planV + ", not " + x.estatePlanV()); }
			if (x.estateV() >= 0 && s.estate.v != x.estateV()) { bad++; System.out.println("townprints: FAIL old world " + L + ": estate " + s.id + " drawer version " + s.estate.v + ", not " + x.estateV()); }
		}
		if (x.seatsV() >= 0 && d.seatsV != x.seatsV()) { bad++; System.out.println("townprints: FAIL old world " + L + ": seatsV " + d.seatsV + ", not " + x.seatsV()); }
		if (x.keys()) bad += newKeys(L, raw);
		// every plan but the sects' (whose plots need the world's land) against the hashes taken on the tree it was recorded on
		Map<String, Long> got = new LinkedHashMap<>();
		java.util.Set<String> estates = new java.util.LinkedHashSet<>();
		for (WorldData.Site s : d.sites) if (!"sect".equals(s.kind)) { got.put(s.id, Sites.proof(s, s.planV)[0]); if (s.estate != null) estates.add(s.id); }
		if (record) {
			StringBuilder sb = new StringBuilder();
			for (Map.Entry<String, Long> e : got.entrySet()) sb.append(e.getKey()).append(' ').append(e.getValue()).append(estates.contains(e.getKey()) ? " estate" : "").append('\n');
			try { Files.writeString(proofs, sb.toString(), StandardCharsets.UTF_8); }
			catch (java.io.IOException e) { System.out.println("townprints: FAIL old world " + L + ": cannot write " + proofs + ": " + e); return bad + 1; }
			System.out.println("townprints: old world " + L + ", " + got.size() + " plans recorded in " + proofs);
			if (x.keys()) bad += recordKeys(f);
		}
		Map<String, Long> want = new LinkedHashMap<>();
		java.util.Set<String> wantEstates = new java.util.LinkedHashSet<>();
		try {
			for (String line : Files.readAllLines(proofs, StandardCharsets.UTF_8)) {
				String[] p = line.trim().split(" ");
				if (p.length >= 2) want.put(p[0], Long.parseLong(p[1]));
				if (p.length == 3 && p[2].equals("estate")) wantEstates.add(p[0]);
			}
		} catch (java.io.IOException e) { System.out.println("townprints: FAIL old world " + L + ": cannot read " + proofs.toAbsolutePath() + ": " + e); return bad + 1; }
		if (x.estates() > 0 && (estates.size() != x.estates() || !estates.equals(wantEstates))) {
			bad++;
			System.out.println("townprints: FAIL old world " + L + ": " + estates.size() + " estates, the proofs name " + wantEstates.size() + " (must be " + x.estates() + ", the same sites)");
		}
		int changed = 0;
		for (Map.Entry<String, Long> e : got.entrySet()) {
			Long w = want.get(e.getKey());
			if (w == null || w.longValue() != e.getValue()) { changed++; System.out.println("townprints: FAIL old world " + L + " " + e.getKey() + " " + e.getValue() + " (was " + w + ")"); }
		}
		for (String id : want.keySet()) if (!got.containsKey(id)) { changed++; System.out.println("townprints: FAIL old world " + L + " " + id + " is gone"); }
		if (x.keys()) bad += checkKeys(f);
		System.out.println("townprints: old world " + L + ", " + got.size() + " plans" + (x.estates() > 0 ? " (" + estates.size() + " estates)" : "") + ", " + changed + " changed");
		return bad + changed;
	}

	/** The 2.5.1.7 keys in an older world's raw save: a "trails" list, a member's pid (title, age, rel), a Charter Court or the palace wing. */
	static int newKeys(String L, JsonObject raw) {
		int bad = 0;
		if (raw.has("trails")) { bad++; System.out.println("townprints: FAIL old world " + L + ": the save holds a trails key"); }
		int members = 0;
		for (JsonElement el : raw.getAsJsonArray("sites")) {
			JsonObject s = el.getAsJsonObject();
			String id = s.has("id") ? s.get("id").getAsString() : "?", kind = s.has("kind") ? s.get("kind").getAsString() : "";
			if (kind.equals("charter") || id.equals("family_capital_xuan")) { bad++; System.out.println("townprints: FAIL old world " + L + ": " + id + " is a 2.5.1.7 site"); }
			if (!s.has("roster") || !s.get("roster").isJsonArray()) continue;
			for (JsonElement me : s.getAsJsonArray("roster")) {
				members++;
				for (String k : NEW_MEMBER_KEYS) if (me.getAsJsonObject().has(k)) { bad++; if (bad < 10) System.out.println("townprints: FAIL old world " + L + ": a member of " + id + " holds " + k); }
			}
		}
		if (bad == 0) System.out.println("townprints: old world " + L + ": no 2.5.1.7 key in the save (" + members + " members)");
		return bad;
	}

	/* ------------------------------------------------------------------ the saved classes' key sets (design D-G3) */

	/** Every key path of a JSON tree ("" for the root, ".a.b" for a key, "[]" for any element of a list), sorted. */
	static java.util.TreeSet<String> keys(JsonElement e) {
		java.util.TreeSet<String> out = new java.util.TreeSet<>();
		keys("", e, out);
		return out;
	}

	static void keys(String at, JsonElement e, java.util.Set<String> out) {
		if (e.isJsonObject()) for (Map.Entry<String, JsonElement> en : e.getAsJsonObject().entrySet()) { out.add(at + "." + en.getKey()); keys(at + "." + en.getKey(), en.getValue(), out); }
		else if (e.isJsonArray()) for (JsonElement el : e.getAsJsonArray()) keys(at + "[]", el, out);
	}

	/** A fresh cultivator of the dual path, as the self test makes one (SelfTest.fresh). */
	static com.myriadthunder.core.Cultivator freshDual() {
		com.myriadthunder.core.Cultivator c = new com.myriadthunder.core.Cultivator();
		c.root.add("FIRE");
		c.phys = "ordinary";
		com.myriadthunder.core.Rules.create(c, com.myriadthunder.core.Data.Path.DUAL, "Test");
		return c;
	}

	/** The key sets keys.txt holds, by name: "name path path ...", one line each. */
	static List<String> keyLines() {
		List<String> out = new ArrayList<>();
		out.add(keyLine("member", JsonParser.parseString(WorldData.GSON.toJson(new com.myriadthunder.core.Roster.Member()))));
		out.add(keyLine("world", JsonParser.parseString(WorldData.GSON.toJson(new WorldData()))));
		out.add(keyLine("site", JsonParser.parseString(WorldData.GSON.toJson(new WorldData.Site()))));
		out.add(keyLine("cultivator", JsonParser.parseString(com.myriadthunder.core.Saves.toJson(freshDual()))));
		try (var files = Files.list(Path.of("fixtures", "2.0.0"))) {
			for (Path p : files.sorted().toList()) if (p.toString().endsWith(".json"))
				out.add(keyLine("fixture/2.0.0/" + p.getFileName(), JsonParser.parseString(com.myriadthunder.core.Saves.toJson(com.myriadthunder.core.Saves.fromJson(Files.readString(p, StandardCharsets.UTF_8))))));
		} catch (java.io.IOException e) { out.add("error " + e); }
		return out;
	}

	static String keyLine(String name, JsonElement e) { return name + " " + String.join(" ", keys(e)); }

	/** Write keys.txt and cultivator.json (a fresh dual cultivator after a round trip through Saves). */
	static int recordKeys(Fixture f) {
		try {
			Files.write(f.dir().resolve("keys.txt"), keyLines(), StandardCharsets.UTF_8);
			String c = com.myriadthunder.core.Saves.toJson(com.myriadthunder.core.Saves.fromJson(com.myriadthunder.core.Saves.toJson(freshDual())));
			Files.writeString(f.dir().resolve("cultivator.json"), c + "\n", StandardCharsets.UTF_8);
			System.out.println("townprints: old world " + f.label() + ", key sets and a fresh cultivator recorded in " + f.dir());
			return 0;
		} catch (java.io.IOException e) { System.out.println("townprints: FAIL old world " + f.label() + ": cannot write the key sets: " + e); return 1; }
	}

	/** Today's classes and fixtures give exactly keys.txt; cultivator.json through Saves and back gains no key. */
	static int checkKeys(Fixture f) {
		String L = f.label();
		int bad = 0;
		List<String> want, got = keyLines();
		String c;
		try { want = Files.readAllLines(f.dir().resolve("keys.txt"), StandardCharsets.UTF_8); c = Files.readString(f.dir().resolve("cultivator.json"), StandardCharsets.UTF_8); }
		catch (java.io.IOException e) { System.out.println("townprints: FAIL old world " + L + ": cannot read keys.txt or cultivator.json: " + e); return 1; }
		for (int i = 0; i < Math.max(want.size(), got.size()); i++) {
			String w = i < want.size() ? want.get(i) : null, g = i < got.size() ? got.get(i) : null;
			if (java.util.Objects.equals(w, g)) continue;
			bad++;
			String name = (w != null ? w : g).split(" ", 2)[0];
			java.util.Set<String> ws = w == null ? java.util.Set.of() : new java.util.TreeSet<>(List.of(w.split(" "))), gs = g == null ? java.util.Set.of() : new java.util.TreeSet<>(List.of(g.split(" ")));
			java.util.Set<String> gained = new java.util.TreeSet<>(gs), lost = new java.util.TreeSet<>(ws);
			gained.removeAll(ws); lost.removeAll(gs);
			System.out.println("townprints: FAIL old world " + L + ": the key set of " + name + " gained " + gained + ", lost " + lost);
		}
		java.util.TreeSet<String> before = keys(JsonParser.parseString(c)), after = keys(JsonParser.parseString(com.myriadthunder.core.Saves.toJson(com.myriadthunder.core.Saves.fromJson(c))));
		if (!before.equals(after)) {
			bad++;
			java.util.Set<String> gained = new java.util.TreeSet<>(after), lost = new java.util.TreeSet<>(before);
			gained.removeAll(before); lost.removeAll(after);
			System.out.println("townprints: FAIL old world " + L + ": cultivator.json through Saves gained " + gained + ", lost " + lost);
		}
		// 2.5.1.7 (D-G3): a rebirth of the fixture's cultivator (met null) keeps met null and writes no new key
		com.myriadthunder.core.Cultivator old = com.myriadthunder.core.Saves.fromJson(c), born = com.myriadthunder.core.Rules.rebirth(old, new java.util.Random(7));
		java.util.TreeSet<String> reborn = keys(JsonParser.parseString(com.myriadthunder.core.Saves.toJson(born)));
		if (old.met != null || born.met != null || reborn.contains(".met")) { bad++; System.out.println("townprints: FAIL old world " + L + ": a rebirth of cultivator.json does not keep met null"); }
		System.out.println("townprints: old world " + L + " key sets, " + got.size() + " sets, " + bad + " changed (a rebirth keeps met null)");
		return bad;
	}

	/** Collect where two JSON trees differ (numbers compared by value, so 1 and 1.0 are the same). */
	static void same(String at, JsonElement a, JsonElement b, List<String> out) {
		if (a.isJsonObject() && b.isJsonObject()) {
			JsonObject oa = a.getAsJsonObject(), ob = b.getAsJsonObject();
			for (String k : oa.keySet()) if (!ob.has(k)) out.add("lost key " + at + "." + k);
			for (String k : ob.keySet()) if (!oa.has(k)) out.add("new key " + at + "." + k);
			for (String k : oa.keySet()) if (ob.has(k)) same(at + "." + k, oa.get(k), ob.get(k), out);
			return;
		}
		if (a.isJsonArray() && b.isJsonArray()) {
			var xa = a.getAsJsonArray(); var xb = b.getAsJsonArray();
			if (xa.size() != xb.size()) { out.add("length " + at + " " + xa.size() + " to " + xb.size()); return; }
			for (int i = 0; i < xa.size(); i++) same(at + "[" + i + "]", xa.get(i), xb.get(i), out);
			return;
		}
		if (a.isJsonPrimitive() && b.isJsonPrimitive()) {
			var pa = a.getAsJsonPrimitive(); var pb = b.getAsJsonPrimitive();
			boolean eq = pa.isNumber() && pb.isNumber() ? pa.getAsBigDecimal().compareTo(pb.getAsBigDecimal()) == 0 : pa.equals(pb);
			if (!eq) out.add("value " + at + " " + pa + " to " + pb);
			return;
		}
		if (!a.equals(b)) out.add("kind " + at + " " + a + " to " + b);
	}
}
