package com.myriadthunder.client.effects;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myriadthunder.MyriadThunder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * 2.5.1.11 (F5): the pixel strips (rows of square frames in textures/fx/), read from fx/strips.json: frames, blending and
 * the lit box of each frame (where the light is inside the square, so an effect can stand on the ground).
 */
public final class FxStrips {
	private FxStrips() {}

	public record Strip(String name, Identifier tex, int n, boolean add, float x0, float y0, float x1, float y1) {
		/** The vertical place, as a fraction of the frame from the top, of the lit box's bottom (b), centre (c) or top (t). */
		public float anchor(char a) { return a == 'b' ? y1 : a == 't' ? y0 : a == 'c' ? (y0 + y1) / 2 : 0.5f; }
	}

	private static Map<String, Strip> all;

	public static synchronized Strip get(String name) {
		if (name == null) return null;
		if (all == null) load();
		Strip st = all.get(name);
		if (st == null) MISSING.add(name);
		return st;
	}

	/** Whether a strip of that name exists (a question, not a use: not listed as missing). */
	public static synchronized boolean has(String name) { if (all == null) load(); return name != null && all.containsKey(name); }

	/** Names asked for that no strip answers (drawn as nothing); the client tour fails on any. */
	public static final java.util.Set<String> MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();

	public static synchronized int count() { if (all == null) load(); return all.size(); }

	/** Read again after a resource reload. */
	public static synchronized void reset() { all = null; }

	static void load() {
		Map<String, Strip> m = new HashMap<>();
		// fx/strips.json and any fx/strips-<feature>.json of a later drop, in name order (a later row of the same name wins)
		var found = new java.util.TreeMap<String, net.minecraft.server.packs.resources.Resource>();
		try {
			Minecraft.getInstance().getResourceManager().listResources("fx", id -> id.getNamespace().equals(MyriadThunder.MOD_ID)
				&& id.getPath().startsWith("fx/strips") && id.getPath().endsWith(".json")).forEach((id, r) -> found.put(id.getPath(), r));
		} catch (Exception e) {
			MyriadThunder.LOGGER.warn("effects: the strip lists could not be listed: {}", e.toString());
		}
		for (var f : found.entrySet()) {
			try (Reader r = f.getValue().openAsReader()) {
				JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : o.entrySet()) {
					JsonObject s = e.getValue().getAsJsonObject();
					var b = s.getAsJsonArray("box");
					m.put(e.getKey(), new Strip(e.getKey(), MyriadThunder.id("textures/fx/" + e.getKey() + ".png"), Math.max(1, s.get("n").getAsInt()),
						!"alpha".equals(s.get("blend").getAsString()), b.get(0).getAsFloat(), b.get(1).getAsFloat(), b.get(2).getAsFloat(), b.get(3).getAsFloat()));
				}
			} catch (Exception e) {
				MyriadThunder.LOGGER.warn("effects: {} could not be read: {}", f.getKey(), e.toString());
			}
		}
		all = m;
	}
}
