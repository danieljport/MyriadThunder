package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Which sects keep a building in a town or in the capital (plan S2, O7 and O8). OFFICES defaults to a draw from the town seed; the engine thread may set it (the sects within reach of a
 * town, nearest first, at most three); the Hall of Sects of the capital holds one alcove for every sect that is not hidden, which is fixed
 * by the data. Both are asked only for sites of plan generation 4 or later, so a town already begun keeps its streets.
 */
public final class TownOffices {
	private TownOffices() {}

	/**
	 * The sects with an office in this town. The default draws them from the town's seed (two in a town, three in a larger city, from the
	 * sects that are not hidden), so a plan stays the same on every draw; the engine thread may set a nearer-sects rule in its place.
	 */
	public static volatile Function<WorldData.Site, List<String>> OFFICES = TownOffices::seeded;

	static List<String> seeded(WorldData.Site s) {
		List<String> all = hall(s);
		java.util.Collections.shuffle(all, new java.util.Random(s.seed ^ 0x0FF1CE5EEDL));
		if (s.planV >= TownWards.HOUSES && s.near != null && all.remove(s.near)) all.add(0, s.near);   // 2.5.1.1: a sect's market town keeps that sect's office first
		return all.subList(0, Math.min(all.size(), s.size >= 2 ? 3 : 2));
	}

	/** The sects with an office in this town (at most three). MT_OFFICES=thunder,sword names them for a test. */
	public static List<String> offices(WorldData.Site s) {
		String e = System.getenv("MT_OFFICES");
		List<String> l = e != null && !e.isBlank() ? List.of(e.trim().split("\\s*,\\s*")) : OFFICES.apply(s);
		return l.size() > 3 ? l.subList(0, 3) : l;
	}

	/** The sects of the Hall of Sects: every sect that is not hidden and has a banner of its own, in the order of the data. */
	public static List<String> hall(WorldData.Site s) {
		List<String> out = new ArrayList<>();
		for (Data.Sect S : Data.ALL_SECTS) if (!S.hidden() && V6Wares.BANNER.containsKey(S.id())) out.add(S.id());
		return out;
	}
}
