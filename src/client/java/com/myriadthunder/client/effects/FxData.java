package com.myriadthunder.client.effects;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.myriadthunder.MyriadThunder;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 2.5.1.11/12: the effect data of every ability and combo (fx/abilities.json, fx/combos.json, made by tools/fx/make_fx_data.py). */
public final class FxData {
	private FxData() {}

	public static final class Rows { public String strike, impact, area, ward, status; }
	public static final class Buff { public List<Object> body, ground, then; public boolean once; public double oval = 1; }
	public static final class Move { public String element, start, trail, end; public Double trailY; }
	public static final class Ult { public String key, gather, fall, impact, decal; public boolean grounded; }
	public static final class Ability {
		public String kind, arch, motif, extra, han, pal, status, statusEl;
		public Integer hits, chain, stages;
		public boolean pierce, inferred;
		public Double radius, range, dist;
		public List<String> ladder, ramp;
		public Rows rows;
		public Buff buff;
		public Move move;
		public Ult ult;
	}
	public static final class Combo { public String strip, decal, from, to, hanFrom, hanTo; public int n; }

	private static Map<String, Ability> abilities;
	private static Map<String, Combo> combos;

	public static synchronized Ability ability(String id) { if (abilities == null) load(); return abilities.get(id); }
	public static synchronized Combo combo(String id) { if (combos == null) load(); return combos.get(id); }
	public static synchronized int abilityCount() { if (abilities == null) load(); return abilities.size(); }
	public static synchronized java.util.Set<String> abilityIds() { if (abilities == null) load(); return abilities.keySet(); }
	public static synchronized void reset() { abilities = null; combos = null; }

	static <T> Map<String, T> read(String path, TypeToken<Map<String, T>> type) {
		try {
			var res = Minecraft.getInstance().getResourceManager().getResource(MyriadThunder.id(path));
			if (res.isEmpty()) return new HashMap<>();
			try (Reader r = res.get().openAsReader()) {
				JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
				Map<String, T> m = new Gson().fromJson(o, type.getType());
				return m == null ? new HashMap<>() : m;
			}
		} catch (Exception e) {
			MyriadThunder.LOGGER.warn("effects: {} could not be read: {}", path, e.toString());
			return new HashMap<>();
		}
	}

	static void load() {
		abilities = read("fx/abilities.json", new TypeToken<>() {});
		combos = read("fx/combos.json", new TypeToken<>() {});
	}

	/** A colour of the ladder at mastery fraction f (the stops spread evenly from 0 to 1). */
	public static int ladderAt(List<String> stops, double f, int fallback) {
		if (stops == null || stops.isEmpty()) return fallback;
		if (stops.size() == 1) return hex(stops.get(0), fallback);
		double x = Math.max(0, Math.min(1, f)) * (stops.size() - 1);
		int i = (int) Math.min(stops.size() - 2, Math.floor(x));
		return mix(hex(stops.get(i), fallback), hex(stops.get(i + 1), fallback), x - i);
	}

	public static int hex(String s, int fallback) {
		try { return Integer.parseInt(s.startsWith("#") ? s.substring(1) : s, 16) & 0xFFFFFF; } catch (Exception e) { return fallback; }
	}

	public static int mix(int a, int b, double w) {
		int r = (int) Math.round(((a >> 16) & 255) * (1 - w) + ((b >> 16) & 255) * w);
		int g = (int) Math.round(((a >> 8) & 255) * (1 - w) + ((b >> 8) & 255) * w);
		int bl = (int) Math.round((a & 255) * (1 - w) + (b & 255) * w);
		return (r << 16) | (g << 8) | bl;
	}
}
