package com.myriadthunder.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 2.5.1.14: coretest's checks of poses.json (the attack movement data the client reads): every ability, weapon list and
 * move names a pose that exists, every pose is well formed and within the engine's bounds, and every sect has an unarmed
 * style. Reads the file from the classpath, so it needs no game.
 */
public final class MotionChecks {
	private MotionChecks() {}

	static final String FILE = "/assets/myriadthunder/motion/poses.json";
	static final String[] PARTS = {"body", "head", "rightArm", "leftArm", "rightLeg", "leftLeg"};
	static final String[] SECTS = {"thunder", "furnace", "sword", "ironmountain", "tigercrane", "vajra", "cauldron", "bagua", "evergreen", "starpalace",
		"frost", "verdant", "bloodmoon", "poison", "soul", "wind", "taijisword", "phoenix", "dragon"};

	public static void selfTest(BiConsumer<Boolean, String> check) {
		JsonObject root;
		try (InputStream in = MotionChecks.class.getResourceAsStream(FILE)) {
			check.accept(in != null, "motion: poses.json is in the jar");
			if (in == null) return;
			root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) { check.accept(false, "motion: poses.json reads (" + e + ")"); return; }
		JsonObject poses = root.getAsJsonObject("poses");
		check.accept(poses != null && poses.size() >= 38, "motion: at least 38 poses");
		if (poses == null) return;
		for (Map.Entry<String, JsonElement> e : poses.entrySet()) pose(check, e.getKey(), e.getValue().getAsJsonObject());

		JsonObject melee = root.getAsJsonObject("melee");
		for (String k : new String[]{"sword", "sabre", "spear", "flying_sword", "fist", "palm", "unarmed"}) {
			JsonArray list = melee == null ? null : melee.getAsJsonArray(k);
			check.accept(list != null && !list.isEmpty(), "motion: melee list " + k);
			if (list != null) for (JsonElement id : list) check.accept(poses.has(id.getAsString()), "motion: melee " + k + " pose " + id.getAsString() + " exists");
		}
		JsonObject cast = root.getAsJsonObject("cast");
		JsonObject abil = cast == null ? null : cast.getAsJsonObject("abilities"), kinds = cast == null ? null : cast.getAsJsonObject("kinds");
		for (Abilities.Kind k : Abilities.Kind.values()) check.accept(kinds != null && kinds.has(k.id()) && poses.has(kinds.get(k.id()).getAsString()), "motion: kind " + k.id() + " has a pose");
		int mapped = 0;
		for (String id : Abilities.ALL.keySet()) {
			boolean ok = abil != null && abil.has(id) && poses.has(abil.get(id).getAsString());
			check.accept(ok, "motion: ability " + id + " has its own pose");
			if (ok) mapped++;
		}
		check.accept(mapped == Abilities.ALL.size(), "motion: all " + Abilities.ALL.size() + " abilities posed");
		for (String k : new String[]{"talisman", "pill", "flying_sword", "point_strike"})
			check.accept(cast != null && cast.has(k) && poses.has(cast.get(k).getAsString()), "motion: move " + k + " has a pose");
		JsonObject style = root.getAsJsonObject("npcStyle");
		for (String s : SECTS) {
			String v = style == null || !style.has(s) ? "" : style.get(s).getAsString();
			check.accept(v.equals("fist") || v.equals("palm"), "motion: sect " + s + " has an unarmed style");
		}
	}

	static void pose(BiConsumer<Boolean, String> check, String id, JsonObject p) {
		String w = "motion: pose " + id + " ";
		int ticks = p.has("ticks") ? p.get("ticks").getAsInt() : 10;
		check.accept(ticks >= 2 && ticks <= 40, w + "lasts 2 to 40 ticks");
		JsonArray keys = p.getAsJsonArray("keys");
		check.accept(keys != null && keys.size() >= 2, w + "has two keys or more");
		if (keys == null) return;
		double last = -1;
		for (JsonElement k : keys) {
			JsonObject key = k.getAsJsonObject();
			double t = key.has("t") ? key.get("t").getAsDouble() : -1;
			check.accept(t >= 0 && t <= 1 && t >= last, w + "keys in order within 0 to 1");
			last = t;
			for (String part : PARTS) {
				if (!key.has(part)) continue;
				JsonArray v = key.getAsJsonArray(part);
				boolean ok = v != null && v.size() == 3;
				if (ok) for (JsonElement x : v) ok &= x.isJsonPrimitive() && x.getAsJsonPrimitive().isNumber() && Math.abs(x.getAsDouble()) <= 200;
				check.accept(ok, w + part + " is three angles");
				if (ok && part.equals("head")) for (JsonElement x : v) check.accept(Math.abs(x.getAsDouble()) <= 25, w + "head stays within 25 degrees");
			}
		}
		JsonArray l = p.getAsJsonArray("lunge");
		if (l != null) for (JsonElement e : l) {
			JsonArray a = e.getAsJsonArray();
			check.accept(a.size() >= 2 && a.get(1).getAsDouble() >= 0 && a.get(1).getAsDouble() <= 0.6 && (a.size() < 3 || a.get(2).getAsDouble() >= 0 && a.get(2).getAsDouble() <= 0.4), w + "lunge within 0.6 forward and 0.4 up");
		}
	}
}
