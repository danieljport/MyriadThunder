package com.myriadthunder.world;

import com.myriadthunder.core.Roster;

import java.util.List;

/**
 * 2.5.1.1: fingerprints of what plan generation 16 draws for towns and family homes, so that a later change can prove it
 * leaves old worlds alone. Synthetic towns of the four kinds stand on a fixed rolling land; a lone family compound and the
 * procedural family rosters are pinned beside them. Run headless through {@code ./gradlew townprints} (PieceProbe towns).
 * The prints were taken from the 2.4.61 tree before any 2.5.1.1 edit; a mismatch means an old world would draw differently.
 */
final class TownPrints {
	private TownPrints() {}

	/** {hash, cells} for capital, city, town, small town, a lone family compound; then the roster print. Taken from 2.4.61. */
	static final long[] PRINTS = {5517826235926515555L, 41051L, 6329204458437484875L, 143935L, 7953490437870036736L, 652172L,
		-1245724845099948863L, 1922190L, -1282618007131153342L, 875L, -3399369387530743801L};

	static WorldData.Site town(int k) {
		WorldData.Site s = new WorldData.Site();
		s.id = "print_" + k;
		s.kind = k == TownWards.CAPITAL ? "capital" : "city";
		s.size = k == TownWards.CAPITAL ? 3 : k;
		s.planV = 16;
		s.seed = 0x5EED00L + k * 7919L;
		s.families = new int[]{2, 3, 9, 9}[k];
		s.name = "Print " + k;
		s.x = 0; s.y = 70; s.z = 0;
		TownWards.box(s);
		int[] b = TownWards.BOX[k];
		int nx = (b[2] - b[0]) / TownWards.STEP + 1, nz = (b[3] - b[1]) / TownWards.STEP + 1;
		int[] h = new int[nx * nz];
		for (int j = 0; j < nz; j++) for (int i = 0; i < nx; i++)
			h[i + j * nx] = 70 + (int) Math.round(6 * Math.sin(i * 0.31 + k) + 4 * Math.cos(j * 0.23) + 3 * Math.sin((i + j) * 0.11));
		TownWards.surveyed(s, h);
		s.relief = s.relief.clone();
		return s;
	}

	static WorldData.Site lone() {
		WorldData.Site f = new WorldData.Site();
		f.id = "family_print"; f.kind = "family"; f.planV = 16; f.seed = 0xFA1L * 31337L;
		f.x = 0; f.y = 70; f.z = 0;
		f.x0 = -18; f.x1 = 18; f.z0 = -18; f.z1 = 19;
		return f;
	}

	static long rosters() {
		long h = 1125899906842597L;
		for (long seed = 1; seed <= 60; seed++) {
			List<Roster.Member> l = Roster.family(seed * 0x9E3779B97F4A7C15L);
			for (Roster.Member m : l) h = 31 * h + (m.name + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female).hashCode();
		}
		return h;
	}

	/**
	 * 2.5.1.1: the same towns drawn at plan generation 17, each holding as many families as its kind may (named seats of the
	 * families data first, then procedural ones). Every zone must be drawn, a named one under its house's name. Returns the
	 * number of failures.
	 */
	static int houses() {
		int bad = 0;
		List<String> seats = new java.util.ArrayList<>(com.myriadthunder.core.Families.SEATS.keySet());
		for (int k = 0; k <= TownWards.CAPITAL; k++) {
			WorldData.Site s = town(k);
			s.planV = TownWards.HOUSES;
			int n = HouseSeats.CAP[k];
			s.seats = new java.util.ArrayList<>();
			s.looks = new java.util.ArrayList<>();
			for (int i = 0; i < n; i++) {
				String seat = i < n - 1 ? seats.get((k * 16 + i) % seats.size()) : "";
				s.seats.add(seat);
				s.looks.add(seat.isEmpty() ? "" : com.myriadthunder.core.Families.palette(seat) + ":" + com.myriadthunder.core.Families.dye(seat));
			}
			s.families = n;
			Blueprint b = Sites.draw(s);
			int got = 0;
			for (int i = 0; i < n; i++) {
				WorldData.Zone zn = null;
				for (WorldData.Zone q : b.zones) if (q.name.equals("family" + i)) zn = q;
				if (zn == null) { bad++; System.out.println("townprints: FAIL " + s.id + " (plan 17) has no zone family" + i); continue; }
				got++;
				String seat = s.seats.get(i);
				String want = seat.isEmpty() ? "A cultivator family's home" : com.myriadthunder.core.Families.seatName(seat);
				if (!want.equals(zn.label)) { bad++; System.out.println("townprints: FAIL " + s.id + " family" + i + " is labelled " + zn.label + ", not " + want); }
				if (b.posts.get("family" + i) == null || b.posts.get("family" + i).size() != 9) { bad++; System.out.println("townprints: FAIL " + s.id + " family" + i + " has no nine posts"); }
			}
			System.out.println("townprints: " + s.id + " (plan 17) holds " + got + " of " + n + " family zones");
		}
		// Yin and Yang at the two ends of one street, and their cadet branches two streets apart
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) {
			WorldData.Site s = town(k);
			s.planV = TownWards.HOUSES;
			s.seats = new java.util.ArrayList<>(List.of("yin", "yang", "yin_b1", "yang_b1", ""));
			s.looks = new java.util.ArrayList<>();
			for (String seat : s.seats) s.looks.add(seat.isEmpty() ? "" : com.myriadthunder.core.Families.palette(seat) + ":" + com.myriadthunder.core.Families.dye(seat));
			s.families = s.seats.size();
			Blueprint b = Sites.draw(s);
			WorldData.Zone[] z = new WorldData.Zone[4];
			for (WorldData.Zone q : b.zones) for (int i = 0; i < 4; i++) if (q.name.equals("family" + i)) z[i] = q;
			if (z[0] == null || z[1] == null || z[2] == null || z[3] == null) { bad++; System.out.println("townprints: FAIL " + s.id + " has not drawn the Yin and Yang zones"); continue; }
			boolean street = z[0].cz() == z[1].cz() && Math.abs(z[0].cx() - z[1].cx()) >= 100;
			boolean apart = Math.abs(Math.abs(z[2].cz() - z[3].cz()) - 78) <= 1;
			if (!street) { bad++; System.out.println("townprints: FAIL " + s.id + ": Yin at " + z[0].cx() + "," + z[0].cz() + " and Yang at " + z[1].cx() + "," + z[1].cz() + " are not at two ends of one street"); }
			if (!apart) { bad++; System.out.println("townprints: FAIL " + s.id + ": the cadet branches at z " + z[2].cz() + " and " + z[3].cz() + " are not two streets apart"); }
			System.out.println("townprints: " + s.id + " Yin and Yang " + Math.abs(z[0].cx() - z[1].cx()) + " blocks apart on one street, their branches " + Math.abs(z[2].cz() - z[3].cz()) + " apart");
		}
		return bad;
	}

	/**
	 * 2.5.1.2: fingerprints of what plan generation 17 (2.5.1.1) draws for seated towns and named rosters, taken from the
	 * published 2.5.1.1 tree before any 2.5.1.2 edit, so worlds made with 2.5.1.1 keep their towns. {hash, cells} for the four
	 * kinds seated as houses() seats them, then the Yin and Yang towns (small town, town, city), then the named rosters.
	 */
	static final long[] PRINTS17 = {-2427734511263701113L, 39494L, 4634960175415797748L, 147835L, -5836057165073694916L, 653470L, -2044397517280995220L, 1928518L, 4271493444067579056L, 40842L, -7141737633937744528L, 144942L, -6339098830948804936L, 650881L, -7976146586026093461L};

	static WorldData.Site seated(int k, List<String> seats) {
		WorldData.Site s = town(k);
		s.planV = 17;
		s.seats = new java.util.ArrayList<>(seats);
		s.looks = new java.util.ArrayList<>();
		for (String seat : seats) s.looks.add(seat.isEmpty() ? "" : com.myriadthunder.core.Families.palette17(seat) + ":" + com.myriadthunder.core.Families.dye(seat));
		s.families = seats.size();
		return s;
	}

	static List<String> fullSeats(int k) {
		List<String> all = new java.util.ArrayList<>(com.myriadthunder.core.Families.SEATS.keySet());
		int n = HouseSeats.CAP[k];
		List<String> out = new java.util.ArrayList<>();
		for (int i = 0; i < n; i++) out.add(i < n - 1 ? all.get((k * 16 + i) % all.size()) : "");
		return out;
	}

	static long houseRosters() {
		long h = 1125899906842597L;
		for (String seat : com.myriadthunder.core.Families.SEATS.keySet()) for (long seed = 1; seed <= 3; seed++)
			for (Roster.Member m : Roster.house(seat, seed * 0x9E3779B97F4A7C15L)) h = 31 * h + (m.name + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female + "|" + m.rank).hashCode();
		return h;
	}

	static int run17() {
		List<Long> got = new java.util.ArrayList<>();
		for (int k = 0; k <= TownWards.CAPITAL; k++) { long[] p = Sites.proof(seated(k, fullSeats(k)), 17); got.add(p[0]); got.add(p[1]); }
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) { long[] p = Sites.proof(seated(k, List.of("yin", "yang", "yin_b1", "yang_b1", "")), 17); got.add(p[0]); got.add(p[1]); }
		got.add(houseRosters());
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 17 {" + sb + "}");
		if (PRINTS17.length == 0) { System.out.println("townprints: no plan 17 prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < got.size(); i++) if (got.get(i) != PRINTS17[i]) { bad++; System.out.println("townprints: FAIL plan 17 print " + i + " " + got.get(i) + " (was " + PRINTS17[i] + ")"); }
		System.out.println("townprints: plan 17, " + got.size() + " prints, " + bad + " changed");
		return bad;
	}

	/* ------------------------------------------------------------------ 2.5.1.3 worlds (plan generation 18), kept as they were drawn */

	/** Prints of plan 18 towns, taken from the published 2.5.1.3 tree (2026-11-25): worlds made with 2.5.1.3 must draw exactly these. */
	static final long[] PRINTS18 = {-7499899141858333433L, 39494L, -7701593497600509090L, 143715L, -6547255346167225198L, 650375L, 6029512235915640332L, 1928518L, 6870848760050375434L, 49128L, -3034673007364179058L, 147831L, -638633327138430556L, 649280L, -8719030435431580539L};

	static long houseRosters18() {
		long h = 1125899906842597L;
		java.util.List<String> all = new java.util.ArrayList<>(com.myriadthunder.core.Families.SEATS.keySet());
		for (String seat : all) for (long seed = 1; seed <= 3; seed++)
			for (Roster.Member m : Roster.house(seat, seed * 0x9E3779B97F4A7C15L, true)) h = 31 * h + (m.name + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female + "|" + m.rank).hashCode();
		return h;
	}

	static int run18() {
		List<Long> got = new java.util.ArrayList<>();
		String[][] est = {{"yin", "yang", "du"}, {"yin", "yang", "hu", "bao"}, {"rong", "ding", "kong", "fu"}};
		for (int k = 0; k <= TownWards.CAPITAL; k++) { long[] p = Sites.proof(seated18(k, fullSeats(k)), 18); got.add(p[0]); got.add(p[1]); }
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) {
			List<String> seats = new java.util.ArrayList<>(List.of(est[k]));
			while (seats.size() < HouseSeats.CAP[k]) seats.add(seats.size() % 2 == 0 ? "" : List.of("lei_b1", "ning_b3", "tie_b1", "wei_b2").get(seats.size() % 4));
			long[] p = Sites.proof(seated18(k, seats), 18); got.add(p[0]); got.add(p[1]);
		}
		got.add(houseRosters18());
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 18 {" + sb + "}");
		if (PRINTS18.length == 0) { System.out.println("townprints: no plan 18 prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < got.size(); i++) if (got.get(i) != PRINTS18[i]) { bad++; System.out.println("townprints: FAIL plan 18 print " + i + " " + got.get(i) + " (was " + PRINTS18[i] + ")"); }
		System.out.println("townprints: plan 18, " + got.size() + " prints, " + bad + " changed");
		return bad;
	}

	/**
	 * 2.5.1.4: fingerprints of what plan generation 18 (2.5.1.3) draws, taken from the published 2.5.1.3 tree before any plan 19 edit, so worlds
	 * made with 2.5.1.2 and 2.5.1.3 keep their towns: the four kinds seated as plan 17 seats them, the Yin and Yang towns, and the four kinds unseated.
	 */
	static final long[] PRINTS2513 = {-7499899141858333433L, 39494L, -7701593497600509090L, 143715L, -6547255346167225198L, 650375L, 6029512235915640332L, 1928518L, 1048475661686470004L, 49359L, 5143034768021676821L, 147804L, 2126324407732950680L, 650063L, 7503928478298130006L, 39408L, 7209671535614576243L, 144103L, -7156501336752907109L, 652181L, 4426408074175110047L, 1922199L};

	static int run2513() {
		List<Long> got = new java.util.ArrayList<>();
		for (int k = 0; k <= TownWards.CAPITAL; k++) { long[] p = Sites.proof(seated18(k, fullSeats(k)), 18); got.add(p[0]); got.add(p[1]); }
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) { long[] p = Sites.proof(seated18(k, List.of("yin", "yang", "yin_b1", "yang_b1", "")), 18); got.add(p[0]); got.add(p[1]); }
		for (int k = 0; k <= TownWards.CAPITAL; k++) { WorldData.Site t = town(k); t.planV = 18; long[] p = Sites.proof(t, 18); got.add(p[0]); got.add(p[1]); }
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 18 (2.5.1.3) {" + sb + "}");
		if (PRINTS2513.length == 0) { System.out.println("townprints: no plan 18 prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < got.size(); i++) if (got.get(i) != PRINTS2513[i]) { bad++; System.out.println("townprints: FAIL plan 18 print " + i + " " + got.get(i) + " (was " + PRINTS2513[i] + ")"); }
		System.out.println("townprints: plan 18, " + got.size() + " prints, " + bad + " changed");
		return bad;
	}

	/**
	 * 2.5.1.4: the ground that plan generation 18 shapes (levelled heights, eased columns and zones, which the cell prints cannot see), the same
	 * twelve towns as {@link #run2513}. Taken from the published 2.5.1.3 tree before any plan 19 edit.
	 */
	static final long[] GROUND2513 = {15160915105149988L, 5804429204197596470L, -3348728808854528024L, -5575181141561034023L, 2843390926188649198L, -9054429425164725464L, 7591085506767061123L, -5580929561648952274L, 458344652917685151L, 4900140566459935612L, -2756543437553982055L};

	static int runGround() {
		List<Long> got = new java.util.ArrayList<>();
		for (int k = 0; k <= TownWards.CAPITAL; k++) got.add(Sites.groundProof(seated18(k, fullSeats(k)), 18));
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) got.add(Sites.groundProof(seated18(k, List.of("yin", "yang", "yin_b1", "yang_b1", "")), 18));
		for (int k = 0; k <= TownWards.CAPITAL; k++) { WorldData.Site t = town(k); t.planV = 18; got.add(Sites.groundProof(t, 18)); }
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 18 ground {" + sb + "}");
		if (GROUND2513.length == 0) { System.out.println("townprints: no plan 18 ground prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < got.size(); i++) if (got.get(i) != GROUND2513[i]) { bad++; System.out.println("townprints: FAIL plan 18 ground print " + i + " " + got.get(i) + " (was " + GROUND2513[i] + ")"); }
		System.out.println("townprints: plan 18 ground, " + got.size() + " prints, " + bad + " changed");
		return bad;
	}

	/* ------------------------------------------------------------------ 2.5.1.3: established houses' compounds */

	/** A town seated at plan generation 18, its looks by the 2.5.1.2 rule (any sect's). */
	static WorldData.Site seated18(int k, List<String> seats) {
		WorldData.Site s = town(k);
		s.planV = TownWards.FULL;
		s.seats = new java.util.ArrayList<>(seats);
		s.looks = new java.util.ArrayList<>();
		for (String seat : seats) s.looks.add(seat.isEmpty() ? "" : com.myriadthunder.core.Families.palette(seat) + ":" + com.myriadthunder.core.Families.dye(seat));
		s.families = seats.size();
		return s;
	}

	static TownWards.Plan plan(WorldData.Site s) {
		Blueprint.GEN.set(s.planV);
		try { TownWards.Plan p = new TownWards.Plan(s); p.draw(); return p; } finally { Blueprint.GEN.remove(); }
	}

	/** Which cells the town's gates reach along its streets, avenues and roads (and over its bridges). */
	static boolean[] reach(TownWards.Plan p) {
		boolean[] seen = new boolean[p.use.length];
		java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
		for (TownWards.Gate g : p.gates) if (p.in(g.x(), g.z())) { int i = p.idx(g.x(), g.z()); seen[i] = true; q.add(i); }
		while (!q.isEmpty()) {
			int i = q.poll(), x = i % p.W + p.X0, z = i / p.W + p.Z0;
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = x + d[0], nz = z + d[1];
				if (!p.in(nx, nz)) continue;
				int j = p.idx(nx, nz);
				if (seen[j]) continue;
				byte u = p.use[j];
				if (u == TownWards.STREET || u == TownWards.AVENUE || u == TownWards.ROAD || u == TownWards.WATER && p.bridge[j]) { seen[j] = true; q.add(j); }
			}
		}
		return seen;
	}

	/** How many lots inside the town have no way to their door. */
	static int unreached(TownWards.Plan p, boolean[] seen) {
		int n = 0, L = TownPlan.LOT;
		for (TownWards.Lot l : p.lots) {
			if (l.out) continue;
			int fx = l.face == net.minecraft.core.Direction.EAST ? l.ax + L : l.face == net.minecraft.core.Direction.WEST ? l.ax - 1 : l.ax + L / 2;
			int fz = l.face == net.minecraft.core.Direction.SOUTH ? l.az + L : l.face == net.minecraft.core.Direction.NORTH ? l.az - 1 : l.az + L / 2;
			if (!p.in(fx, fz) || !seen[p.idx(fx, fz)]) n++;
		}
		return n;
	}

	/**
	 * 2.5.1.3: established houses at plan generation 18 stand in their own compounds: each in the slot it was given, under its
	 * house's name, with as many posts and beds as its household (the posts left clear), its gate reached from the town's
	 * gates, Yin and Yang at the two ends of one street, no more lots cut off than at plan 17, and the same plan drawn twice
	 * alike. Returns the number of failures.
	 */
	static int compounds() {
		int bad = 0;
		String[][][] cases = {
			{{"du"}, {"du", "fu"}, {"yin", "yang"}},
			{{"hu"}, {"yin", "yang", "hu", "bao"}, {"fu", "kong", "tan", "sheng"}},
			{{"du"}, {"yin", "yang", "hu", "bao"}, {"rong", "ding", "kong", "fu"}}};
		int[] apartMin = {60, 200, 500};
		for (int k = TownWards.SMALL; k <= TownWards.CITY; k++) for (String[] cs : cases[k]) {
			List<String> seats = new java.util.ArrayList<>(List.of(cs));
			while (seats.size() < HouseSeats.CAP[k]) seats.add("");
			WorldData.Site s = seated18(k, seats);
			TownWards.Plan p = plan(s);
			Blueprint b = p.b;
			boolean[] seen = reach(p);
			String what = s.id + " " + java.util.Arrays.toString(cs);
			for (int i = 0; i < seats.size(); i++) {
				String seat = seats.get(i);
				if (!com.myriadthunder.core.Families.established(seat)) continue;
				int slot = p.compOf(i);
				if (slot < 0) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + " has no compound"); continue; }
				int[] c = TownWards.COMPOUNDS[k][slot];
				WorldData.Zone zn = null;
				for (WorldData.Zone q : b.zones) if (q.name.equals("family" + i)) zn = q;
				if (zn == null || zn.x0 != c[0] || zn.z0 != c[1] || zn.x1 != c[2] || zn.z1 != c[3]) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + "'s zone is not its slot " + slot); continue; }
				if (!com.myriadthunder.core.Families.seatName(seat).equals(zn.label)) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + " is labelled " + zn.label); }
				for (int x = c[0]; x <= c[2]; x++) for (int z = c[1]; z <= c[3]; z++) {
					boolean inside = x >= TownWards.BOX[k][0] && x <= TownWards.BOX[k][2] && z >= TownWards.BOX[k][1] && z <= TownWards.BOX[k][3];
					if (k == TownWards.SMALL) inside &= (x * x) / (110.0 * 110) + (z * z) / (90.0 * 90) < 1;
					if (!inside) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + "'s compound leaves the town at " + x + "," + z); x = c[2] + 1; break; }
				}
				int[] fr = p.front(slot);
				if (!p.in(fr[0], fr[1]) || !seen[p.idx(fr[0], fr[1])]) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + "'s gate at " + fr[0] + "," + fr[1] + " has no way to the town's gates"); }
				int want = HouseCompound.people(seat);
				List<int[]> posts = b.posts.get("family" + i);
				if (posts == null || posts.size() != want) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + " has " + (posts == null ? 0 : posts.size()) + " posts, not " + want); }
				else for (int[] q : posts) {
					int ly = q[1] - s.y;
					for (int dy = 0; dy <= 1; dy++) {
						net.minecraft.world.level.block.state.BlockState st = b.get(q[0], ly + dy, q[2]);
						if (st != null && !st.isAir()) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + "'s post at " + q[0] + "," + q[1] + "," + q[2] + " is filled by " + st); }
					}
				}
				int beds = 0;
				for (int x = c[0]; x <= c[2]; x++) for (int z = c[1]; z <= c[3]; z++) for (int y = zn.y0 - s.y; y <= zn.y0 - s.y + 6; y++) {
					net.minecraft.world.level.block.state.BlockState st = b.get(x, y, z);
					if (st != null && st.getBlock() instanceof net.minecraft.world.level.block.BedBlock && st.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) beds++;
				}
				int wantBeds = want + (com.myriadthunder.core.Families.houseOf(seat).id.equals("ding") ? 1 : 0);
				if (beds != wantBeds) { bad++; System.out.println("townprints: FAIL " + what + ": " + seat + " has " + beds + " beds, not " + wantBeds); }
			}
			if (seats.contains("yin") && seats.contains("yang")) {
				int a = p.compOf(seats.indexOf("yin")), c2 = p.compOf(seats.indexOf("yang"));
				if (a < 0 || c2 < 0) { bad++; System.out.println("townprints: FAIL " + what + ": Yin and Yang are not both in compounds"); }
				else {
					int[] fa = p.front(a), fb = p.front(c2);
					if (fa[1] != fb[1] || Math.abs(fa[0] - fb[0]) < apartMin[k]) { bad++; System.out.println("townprints: FAIL " + what + ": Yin's gate " + fa[0] + "," + fa[1] + " and Yang's " + fb[0] + "," + fb[1] + " are not at two ends of one street"); }
					else System.out.println("townprints: " + what + " Yin and Yang gates " + Math.abs(fa[0] - fb[0]) + " apart on one street");
				}
			}
			// no more lots cut off than the same seats drew at plan generation 17
			WorldData.Site old = seated(k, seats);
			TownWards.Plan p17 = plan(old);
			int cut = unreached(p, seen), cut17 = unreached(p17, reach(p17));
			if (cut > cut17) { bad++; System.out.println("townprints: FAIL " + what + ": " + cut + " lots without a way (plan 17: " + cut17 + ")"); }
			int fam = 0;
			for (TownWards.Lot l : p.lots) if (!l.out && p.famLot(l)) fam++;
			long[] one = Sites.proof(s, TownWards.FULL), two = Sites.proof(s, TownWards.FULL);
			if (one[0] != two[0] || one[1] != two[1]) { bad++; System.out.println("townprints: FAIL " + what + " draws differently the second time"); }
			System.out.println("townprints: " + what + " (plan 18): " + p.lots.size() + " lots, " + fam + " family lots, " + cut + " without a way (plan 17: " + p17.lots.size() + " lots, " + cut17 + "); " + one[1] + " cells");
		}
		System.out.println("townprints: compounds, " + bad + " failures");
		return bad;
	}

	/**
	 * 2.5.1.6: at plan generation 20 no family home wears a sect's mark (Daniel 2026-11-25): the five marked looks have a marked
	 * block to swap, no look keeps one once plain, and in a town and a city seated with houses tied to the five marked sects no
	 * family zone holds a marked block; a nameless family's home flies its banners. Returns the number of failures.
	 */
	static int plain() {
		int bad = 0;
		java.util.Set<net.minecraft.world.level.block.Block> marked = FamilyLooks.plainOf().keySet();
		for (String[] m : FamilyLooks.MARKED) {
			Blueprint.Pal raw = FamilyLooks.pal(m[0]);
			if (!marked.contains(raw.rfull()) && !marked.contains(raw.floor().getBlock())) { bad++; System.out.println("townprints: FAIL the look of " + m[0] + " has no marked block to swap"); }
		}
		for (com.myriadthunder.core.Data.Sect sc : com.myriadthunder.core.Data.SECTS) {
			Blueprint.Pal p = FamilyLooks.plain(FamilyLooks.pal(sc.id()));
			for (net.minecraft.world.level.block.Block blk : new net.minecraft.world.level.block.Block[] {p.rs(), p.rslab(), p.rfull(), p.pillar().getBlock(), p.wall().getBlock(), p.base().getBlock(), p.floor().getBlock(), p.beam().getBlock(), p.fence()})
				if (marked.contains(blk)) { bad++; System.out.println("townprints: FAIL the plain look of " + sc.id() + " keeps " + blk); }
		}
		// seats tied to each marked sect, in the data's order
		List<String> tied = new java.util.ArrayList<>();
		for (String[] m : FamilyLooks.MARKED) for (String seat : com.myriadthunder.core.Families.SEATS.keySet())
			if (m[0].equals(com.myriadthunder.core.Families.palette(seat)) && !tied.contains(seat)) { tied.add(seat); break; }
		System.out.println("townprints: seats tied to the marked sects " + tied);
		for (int k = TownWards.TOWN; k <= TownWards.CITY; k++) {
			List<String> seats = new java.util.ArrayList<>(tied.subList(0, Math.min(tied.size(), HouseSeats.CAP[k] - 1)));
			while (seats.size() < HouseSeats.CAP[k]) seats.add("");
			int before = 0;
			for (int pass = 0; pass < 2; pass++) {
			WorldData.Site s = seated18(k, seats);
			if (pass == 1) s.planV = TownWards.ESTATES;
			TownWards.Plan p = plan(s);
			Blueprint b = p.b;
			int found = 0, flags = 0, zones = 0;
			for (int i = 0; i < seats.size(); i++) {
				WorldData.Zone zn = null;
				for (WorldData.Zone q : b.zones) if (q.name.equals("family" + i)) zn = q;
				if (zn == null) continue;
				zones++;
				int zf = 0;
				// the gate's banners hang on the outer face of the front wall, a block past the zone
				for (int x = zn.x0 - 1; x <= zn.x1 + 1; x++) for (int z = zn.z0 - 1; z <= zn.z1 + 1; z++) for (int y = zn.y0 - s.y - 2; y <= zn.y1 - s.y; y++) {
					net.minecraft.world.level.block.state.BlockState st = b.get(x, y, z);
					if (st == null) continue;
					if (marked.contains(st.getBlock())) found++;
					if (st.getBlock() instanceof net.minecraft.world.level.block.WallBannerBlock) zf++;
				}
				if (pass == 1 && seats.get(i).isEmpty() && zf < 3) { bad++; System.out.println("townprints: FAIL " + s.id + " family" + i + " (nameless) flies " + zf + " banners, not 3"); }
				flags += zf;
			}
			if (pass == 0) { before = found; continue; }
			if (found > 0) { bad++; System.out.println("townprints: FAIL " + s.id + " (plan 20): " + found + " marked blocks in family homes"); }
			if (before == 0) { bad++; System.out.println("townprints: FAIL " + s.id + ": the same seats at plan 18 show no marked block, so the test sees nothing"); }
			System.out.println("townprints: " + s.id + " (plan 20) " + seats + ": " + zones + " family zones, " + found + " marked blocks (plan 18: " + before + "), " + flags + " banners");
			}
		}
		System.out.println("townprints: plain looks, " + bad + " failures");
		return bad;
	}

	/**
	 * 2.5.1.6: a village family that an older world makes on new land is stamped with today's PLAN_V. It must draw exactly as
	 * plan 19 does: the lone family's last change is the Anping fixes' (2.5.1.4, plan 19: the roof's corner slabs), and
	 * nothing of the estates' generation 20 may reach it. Returns the number of failures.
	 */
	static final long[] LONE19 = {9209683278118129558L, 875L};

	static int loneNow() {
		long[] p = Sites.proof(lone(), Sites.PLAN_V), q = Sites.proof(lone(), TownWards.FIXES);
		boolean pin = q[0] == LONE19[0] && q[1] == LONE19[1], same = p[0] == q[0] && p[1] == q[1];
		if (!pin) System.out.println("townprints: FAIL lone family at plan 19 (" + q[0] + ", " + q[1] + ") is not the 2.5.1.4 print");
		System.out.println("townprints: lone family at plan " + Sites.PLAN_V + " " + (same ? "draws as at plan 19" : "FAIL draws differently from plan 19 (" + p[0] + ", " + p[1] + ")"));
		return (pin ? 0 : 1) + (same ? 0 : 1);
	}

	/**
	 * 2.5.1.6: the world's fortunes: over 3,000 seeds about two worlds in three see an old open sect wane and two in three a
	 * young open sect rise; the Wind, the hidden sects and any sect a great house stands near never wane; a waning sect is
	 * always an old one and a rising one never is. Returns the number of failures.
	 */
	static int fortunes() {
		int bad = 0, wane = 0, rise = 0, n = 3000;
		java.util.Set<String> great = HouseSeats.greatNear();
		java.util.Map<String, Integer> seen = new java.util.TreeMap<>();
		for (long seed = 1; seed <= n; seed++) {
			String[] f = HouseSeats.fortunes(seed * 0x9E3779B97F4A7C15L);
			if (f[0] != null) {
				wane++;
				seen.merge(f[0] + "-", 1, Integer::sum);
				if (!HouseSeats.TOWN_SIZED.contains(f[0]) || f[0].equals("wind") || great.contains(f[0])) { bad++; System.out.println("townprints: FAIL " + f[0] + " wanes"); }
			}
			if (f[1] != null) {
				rise++;
				seen.merge(f[1] + "+", 1, Integer::sum);
				var S = com.myriadthunder.core.Data.sect(f[1]);
				if (HouseSeats.TOWN_SIZED.contains(f[1]) || S == null || S.hidden()) { bad++; System.out.println("townprints: FAIL " + f[1] + " rises"); }
			}
			if (HouseSeats.kind("wind", f) != TownWards.TOWN) { bad++; System.out.println("townprints: FAIL the Wind's town is not full"); }
			for (String g : great) if (HouseSeats.kind(g, f) != TownWards.TOWN) { bad++; System.out.println("townprints: FAIL " + g + ", which a great house stands near, keeps no full town"); }
		}
		if (Math.abs(wane - 2000) > 120 || Math.abs(rise - 2000) > 120) { bad++; System.out.println("townprints: FAIL " + wane + " worlds of " + n + " wane and " + rise + " rise, not about two in three"); }
		if (great.isEmpty()) { bad++; System.out.println("townprints: FAIL no great house names a sect it stands near"); }
		System.out.println("townprints: fortunes over " + n + " worlds: " + wane + " wane, " + rise + " rise; never wane " + great + " or wind; " + seen);
		return bad;
	}

	/** Draw everything and compare with PRINTS (or print them when PRINTS is empty). Returns the number of mismatches. */
	static int run() {
		long[] got = new long[11];
		for (int k = 0; k <= TownWards.CAPITAL; k++) {
			long[] p = Sites.proof(town(k), 16);
			got[2 * k] = p[0]; got[2 * k + 1] = p[1];
		}
		long[] f = Sites.proof(lone(), 16);
		got[8] = f[0]; got[9] = f[1];
		got[10] = rosters();
		String[] what = {"small town", "small town cells", "town", "town cells", "city", "city cells", "capital", "capital cells", "lone family", "lone family cells", "family rosters"};
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: {" + sb + "}");
		if (PRINTS.length == 0) { System.out.println("townprints: no prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < got.length; i++) if (got[i] != PRINTS[i]) { bad++; System.out.println("townprints: FAIL " + what[i] + " " + got[i] + " (was " + PRINTS[i] + ")"); }
		System.out.println("townprints: " + got.length + " prints, " + bad + " changed");
		return bad;
	}
}
