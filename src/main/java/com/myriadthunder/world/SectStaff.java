package com.myriadthunder.world;

import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;

import java.util.List;
import java.util.Random;

/**
 * People a sect's newer buildings need, added to its roster the first time the site is near a player and its plan is
 * at hand (2.4.10): a merchant behind each market stall and the registrar of the token hall. A site's roster is made
 * once, when it is sited, so these come after; `Site.staffed` keeps which round a site has had, so a later round
 * (farmers, trainers) adds only its own.
 */
public final class SectStaff {
	private SectStaff() {}

	/** 1: merchants and the registrar (2.4.10). 2: farmers on the walks of each farm (O32). */
	public static final int ROUND = 2;

	/** Give the site the people of each round it has not had yet; false while its plan is still being drawn. */
	static boolean ensure(WorldData d, WorldData.Site s) {
		if (s.kind.equals("capital")) return envoys(d, s);
		if (TownWards.is(s)) return recruiters(d, s);   // 2.4.54: a ward town's sect offices
		if (!s.kind.equals("sect") || s.staffed >= ROUND || !s.homes) return true;
		Blueprint b = Sites.planSoon(s);
		if (b == null) return false;
		Random r = new Random(s.seed ^ 0x5157AFFL);
		if (s.staffed < 1) {
			add(s, b.posts.get("merchant"), "merchant", Data.RANK_OUTER, r);
			List<int[]> reg = b.posts.get("registrar");
			if (reg != null && !reg.isEmpty()) add(s, reg.subList(0, 1), "registrar", Data.RANK_INNER, r);
		}
		if (s.staffed < 2) add(s, b.posts.get("farmer"), "farmer", Data.RANK_OUTER, r);
		s.staffed = ROUND;
		d.touch();
		return true;
	}

	/** 2.4.45: the capital's envoys, one at each sect's post in the Hall of Sects (or below the market), each by its sect's array. */
	static boolean envoys(WorldData d, WorldData.Site s) {
		if (s.staffed >= ROUND || !s.homes) return true;
		Blueprint b = Sites.planSoon(s);
		if (b == null) return false;
		Random r = new Random(s.seed ^ 0xE470L);
		List<String> keys = new java.util.ArrayList<>();
		for (String k : b.posts.keySet()) if (k.startsWith(Travel.ENVOY)) keys.add(k);
		java.util.Collections.sort(keys);
		for (String k : keys) add(s, b.posts.get(k).subList(0, 1), k, Data.RANK_INNER, r);
		s.staffed = ROUND;
		d.touch();
		return true;
	}

	/** 2.4.54: a recruiter behind the counter of each sect office in a ward town (new worlds only: PLAN_V 16). */
	static boolean recruiters(WorldData d, WorldData.Site s) {
		if (s.staffed >= ROUND || !s.homes) return true;
		Blueprint b = Sites.planSoon(s);
		if (b == null) return false;
		add(s, b.posts.get("recruiter"), "recruiter", Data.RANK_INNER, new Random(s.seed ^ 0x2EC2L));
		s.staffed = ROUND;
		d.touch();
		return true;
	}

	/** One member at each post: they keep it by day and stand by it at night. */
	static void add(WorldData.Site s, List<int[]> posts, String role, int rank, Random r) {
		if (posts == null) return;
		for (int[] q : posts) {
			Roster.Member m = new Roster.Member();
			m.id = s.roster.size();
			m.female = r.nextInt(100) < 45;
			m.name = Roster.name(r, m.female);
			m.rank = rank;
			m.role = role;
			m.r = rank == Data.RANK_INNER ? 2 : 1;
			m.j = r.nextInt(Data.REALMS[m.r].n());
			m.ms = rank == Data.RANK_INNER ? 3 + r.nextInt(3) : r.nextInt(3);
			m.px = q[0]; m.py = q[1]; m.pz = q[2]; m.hasPost = true;
			m.hx = q[0]; m.hy = q[1]; m.hz = q[2];
			s.roster.add(m);
		}
	}
}
