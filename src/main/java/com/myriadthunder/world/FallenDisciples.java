package com.myriadthunder.world;

import com.myriadthunder.core.Data;
import com.myriadthunder.core.FallenText;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.1.9 (Daniel 2026-11-29 19:22Z): about one disciple in twenty (outer, inner or core) has fallen to the lowest echelon of
 * their rank. They keep their sect robe, poorly kept (the skin "<sect>_<rank>_<sex>_fallen"), eat with the outer disciples,
 * spend the lessons, the training and the lectures at the chores in the outer yards (SectRoutine), and each tells how they
 * fell in a line of their own: no two fallen disciples of one world share a line while the lines last.
 *
 * Who has fallen is fixed by the site's seed and the member's id, so it is the same on every load and in every older world.
 * The people of the trees and anyone with an office never fall.
 */
public final class FallenDisciples {
	private FallenDisciples() {}

	/** † One in twenty (robekit.FALLEN_CHANCE). */
	public static final int IN_A_HUNDRED = 5;

	public static boolean is(WorldData.Site s, Roster.Member m) {
		if (s == null || m == null || !"sect".equals(s.kind) || m.pid != null) return false;
		if (m.rank < Data.RANK_OUTER || m.rank > Data.RANK_CORE) return false;
		if (m.role != null && !m.role.isEmpty() && !"disciple".equals(m.role)) return false;
		long h = com.myriadthunder.core.LookCode.fnv(s.id + "#fallen#" + m.id) ^ s.seed;
		return Math.floorMod(h ^ (h >>> 29), 100L) < IN_A_HUNDRED;
	}

	/** The lines given out in this world: (site id + "#" + member id) to line, the sects in id order, members in id order. */
	static final Map<String, Integer> LINES = new HashMap<>();
	static WorldData OF;

	/** The line key of a fallen disciple, or null for anyone else. */
	public static String line(WorldData d, WorldData.Site s, Roster.Member m) {
		if (!is(s, m) || d == null) return null;
		if (OF != d) {
			LINES.clear(); OF = d;
			List<WorldData.Site> sects = new ArrayList<>();
			for (WorldData.Site x : d.sites) if ("sect".equals(x.kind)) sects.add(x);
			sects.sort(Comparator.comparing(x -> x.id));
			int k = 0;
			for (WorldData.Site x : sects) for (Roster.Member q : x.roster) if (is(x, q)) LINES.put(x.id + "#" + q.id, k++);
		}
		Integer k = LINES.get(s.id + "#" + m.id);
		if (k == null) return null;
		// a world with more fallen than lines starts the list again at a different place, so neighbours still differ
		int n = FallenText.N, i = k % n, round = k / n;
		return FallenText.P + Math.floorMod(i + round * 37, n);
	}

	/** In the talk with a sect member: the fallen say how they fell. */
	public static void talk(WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		String key = line(WorldData.peek(), s, m);
		if (key != null) t.say(Lang.k(key));
	}

	/** Coretest: about one in twenty, never a tree person or an officer, and the line pool covers a world's fallen. */
	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		int fallen = 0, n = 0;
		WorldData.Site s = new WorldData.Site();
		s.kind = "sect"; s.id = "test_sect"; s.seed = 12345L;
		for (int i = 0; i < 4000; i++) {
			Roster.Member m = new Roster.Member();
			m.id = i; m.rank = i % 3 == 0 ? Data.RANK_INNER : Data.RANK_OUTER; m.role = "disciple";
			n++; if (is(s, m)) fallen++;
		}
		Roster.Member e = new Roster.Member(); e.rank = Data.RANK_ELDER; e.role = "disciple";
		check.accept(fallen > n * 3 / 100 && fallen < n * 7 / 100 && !is(s, e), "fallen disciples: about one in twenty, never an elder (" + fallen + " of " + n + ")");
		check.accept(FallenText.N >= 120, "fallen disciples: enough lines for a world (" + FallenText.N + ")");
	}
}
