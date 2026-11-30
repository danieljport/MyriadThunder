package com.myriadthunder.client.motion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myriadthunder.MyriadThunder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** poses.json (assets/myriadthunder/motion): the poses, the melee lists by weapon, which pose each cast shows, NPC styles. Read on first use and again after a resource reload. */
public final class PoseBook {
	public static final Identifier FILE = MyriadThunder.id("motion/poses.json");

	final Map<String, Pose> poses = new HashMap<>();
	final Map<String, Pose[]> melee = new HashMap<>();
	final Map<String, String> abilities = new HashMap<>(), kinds = new HashMap<>(), misc = new HashMap<>(), npcStyle = new HashMap<>();

	private static volatile PoseBook book;

	public static PoseBook get() {
		PoseBook b = book;
		if (b == null) book = b = load();
		return b;
	}

	public static void invalidate() { book = null; }

	static PoseBook load() {
		PoseBook b = new PoseBook();
		try {
			Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(FILE);
			if (r.isEmpty()) return b;
			try (Reader in = r.get().openAsReader()) { b.read(JsonParser.parseReader(in).getAsJsonObject()); }
		} catch (Exception e) {
			MyriadThunder.LOGGER.warn("poses.json could not be read: {}", e.toString());
		}
		return b;
	}

	/** Public for the core check, which reads the file without a game. */
	public void read(JsonObject root) {
		JsonObject ps = root.getAsJsonObject("poses");
		if (ps != null) for (Map.Entry<String, JsonElement> e : ps.entrySet()) poses.put(e.getKey(), new Pose(e.getKey(), e.getValue().getAsJsonObject()));
		JsonObject m = root.getAsJsonObject("melee");
		if (m != null) for (Map.Entry<String, JsonElement> e : m.entrySet()) {
			List<Pose> list = new java.util.ArrayList<>();
			for (JsonElement id : e.getValue().getAsJsonArray()) { Pose p = poses.get(id.getAsString()); if (p != null) list.add(p); }
			if (!list.isEmpty()) melee.put(e.getKey(), list.toArray(new Pose[0]));
		}
		JsonObject c = root.getAsJsonObject("cast");
		if (c != null) for (Map.Entry<String, JsonElement> e : c.entrySet()) {
			if (e.getKey().equals("abilities")) strings(e.getValue().getAsJsonObject(), abilities);
			else if (e.getKey().equals("kinds")) strings(e.getValue().getAsJsonObject(), kinds);
			else if (e.getValue().isJsonPrimitive()) misc.put(e.getKey(), e.getValue().getAsString());
		}
		JsonObject n = root.getAsJsonObject("npcStyle");
		if (n != null) strings(n, npcStyle);
	}

	static void strings(JsonObject o, Map<String, String> into) {
		for (Map.Entry<String, JsonElement> e : o.entrySet()) if (e.getValue().isJsonPrimitive()) into.put(e.getKey(), e.getValue().getAsString());
	}

	public Pose pose(String id) { return id == null ? null : poses.get(id); }

	/** The pose a server move key shows: "ability:id", "talisman", "flying_sword", "point_strike" or "pill:kind:grade". */
	public Pose forKey(String key) {
		if (key.startsWith("ability:")) {
			String id = key.substring(8);
			Pose p = pose(abilities.get(id));
			if (p != null) return p;
			com.myriadthunder.core.Abilities.Ability a = com.myriadthunder.core.Abilities.get(id);
			return a == null ? null : pose(kinds.get(a.kind().id()));
		}
		if (key.startsWith("pill:")) return pose(misc.get("pill"));
		return pose(misc.get(key));
	}

	public Pose[] melee(String kind) { return kind == null ? null : melee.get(kind); }

	public String npcStyle(String sect) { return npcStyle.getOrDefault(sect, "palm"); }

	public int size() { return poses.size(); }

	/** Pose ids in file order is lost to the map, so sorted. */
	public java.util.List<String> ids() { return poses.keySet().stream().sorted().toList(); }

	/** Live counts for the tour: announced moves playing, (unused), bodies posed by a swing. */
	public static int[] counts() { return new int[]{MotionClient.ACTIVE.size(), 0, MotionClient.SWINGS.size()}; }
}
