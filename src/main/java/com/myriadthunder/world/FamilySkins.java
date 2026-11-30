package com.myriadthunder.world;

import java.util.HashMap;
import java.util.Map;

/**
 * 2.5.1.16: the drawn skin of a person of the family trees (tools/v6/famskins.py writes fam_<pid with : as _>.png and its 3D
 * pieces). The skin names are known from the jar's own resources, so a dedicated server answers the same as a client.
 */
public final class FamilySkins {
	private FamilySkins() {}

	private static final Map<String, String> CACHE = new HashMap<>();

	/** The skin name of a person of the trees, or null when no skin was drawn for them. */
	public static synchronized String of(String pid) {
		if (pid == null || pid.isEmpty()) return null;
		return CACHE.computeIfAbsent(pid, p -> {
			String name = "fam_" + p.replace(':', '_');
			return FamilySkins.class.getResource("/assets/myriadthunder/textures/entity/npc/" + name + ".png") != null ? name : "";
		}).transform(n -> n.isEmpty() ? null : n);
	}

	/** Coretest: every living person of the trees has a drawn skin, and a made-up pid has none. */
	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		int living = 0, missing = 0;
		StringBuilder sb = new StringBuilder();
		for (com.myriadthunder.core.FamilyTrees.Person p : com.myriadthunder.core.FamilyTrees.people()) {
			if (!p.a()) continue;
			living++;
			if (of(p.i()) == null) { missing++; if (sb.length() < 200) sb.append(' ').append(p.i()); }
		}
		check.accept(living > 2000 && missing == 0, "family skins: " + (living - missing) + " of " + living + " living people of the trees have a drawn skin" + sb);
		check.accept(of("nobody:999") == null && "fam_xuan_11".equals(of("xuan:11")), "family skins: names follow the pid (xuan:11 -> fam_xuan_11)");
	}
}
