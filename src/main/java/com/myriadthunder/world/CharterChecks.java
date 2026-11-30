package com.myriadthunder.world;

import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 2.5.1.7: the townprints checks of the Charter Courts and House Xuan's wing (design 4.2 WP-C tests, D-C12), on town21(CAPITAL):
 * the capital of the plan 20 prints (EstatePrints.town20, every seat filled) at plan generation 21. Run from PieceProbe's towns
 * chain (./gradlew townprints); prints one line per check that fails and a summary, and returns the number of failures.
 *
 * The capital: the six courts' zones, labels, posts (clear of every block), beds and chests, their gates reached from the
 * town's gates, no court cell outside its rect, no overlap with the palace, the guilds or the axis; the wing's zone, its
 * PalaceWing.POSTS posts and PalaceWing.BEDS beds, its gate and every post reached across the palace's court, and nothing
 * else in the palace changed but the wing and the skipped ministry; lots cut off at most 20 and family lots at least CAP[3];
 * SectAudit with no fault; the same digest twice; the capital at plan 20 still PRINTS20's; a stray top-level charter site
 * drawn as nothing. The people: townRaised on a synthetic seatsV 4 world gives six courts of three and the wing of 119 at
 * their posts, the Emperor crowned, and a second raise writes nothing; a capital at plan 20 gets neither.
 */
public final class CharterChecks {
	private CharterChecks() {}

	/** The palace's pieces the wing must keep clear of, copied from TownWards.palace: {x0, z0, x1, z1}. */
	static final int[][] PALACE_KEEP = {
		{-105, -687, 105, -617}, {-85, -798, 85, -736}, {-65, -903, 65, -851},           // the terraces
		{-200, -712, -160, -680}, {160, -712, 200, -680},                                  // the treasury and the armoury
		{-225, -980, -175, -950}, {175, -980, 225, -950}, {-225, -890, -175, -860}, {175, -890, 225, -860}, {-225, -800, -175, -770}, {175, -800, 225, -770},   // the ministries kept
		{-178, -1006, -122, -974}, {122, -1006, 178, -974}, {-150, -975, 150, -969},       // the ponds, their banks and cherry trees
		{-21, -1000, 21, -565}};                                                            // the axis, its lamps and guards' line
	/** The guild compounds of the middle ward (TownWards.capital's mw and their mirrors), and the axis avenue. */
	static final int[][] COURT_KEEP = {
		{-290, -527, -170, -437}, {-285, -422, -175, -342}, {-280, -312, -180, -232}, {-275, -212, -175, -142},
		{170, -527, 290, -437}, {175, -422, 285, -342}, {180, -312, 280, -232}, {175, -212, 275, -142},
		{-6, -1042, 6, 218}, {-240, -1022, 240, -562}};
	/** The fourth row of ministries, skipped from generation 21 (D-C11). */
	static final int[][] MINISTRY_SKIPPED = {{-229, -714, -171, -676}, {171, -714, 229, -676}};   // the halls with their plinths and eaves

	static int bad;

	static void fail(String what) { bad++; System.out.println("townprints: FAIL charter: " + what); }

	static void check(boolean ok, String what) { if (!ok) fail(what); }

	/** The capital of the plan 20 prints at plan generation 21. */
	static WorldData.Site town21() {
		WorldData.Site s = EstatePrints.town20(TownWards.CAPITAL);
		s.planV = TownWards.CHARTER;
		return s;
	}

	static boolean in(int[] r, int x, int z) { return x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]; }

	static boolean overlap(int[] a, int[] b) { return a[0] <= b[2] && b[0] <= a[2] && a[1] <= b[3] && b[1] <= a[3]; }

	static WorldData.Zone zone(Blueprint b, String name) {
		for (WorldData.Zone z : b.zones) if (z.name.equals(name)) return z;
		return null;
	}

	/** Is a post's cell (and the one above it) empty of blocks? */
	static boolean clear(Blueprint b, int[] q) {
		for (int dy = 0; dy <= 1; dy++) {
			BlockState st = b.get(q[0] - b.ox, q[1] - b.oy + dy, q[2] - b.oz);
			if (st != null && !st.isAir()) return false;
		}
		return true;
	}

	/** Bed heads in a rectangle (plan coordinates) from local height y0 to y1. */
	static int beds(Blueprint b, int[] r, int y0, int y1) {
		int n = 0;
		for (int x = r[0]; x <= r[2]; x++) for (int z = r[1]; z <= r[3]; z++) for (int y = y0; y <= y1; y++) {
			BlockState st = b.get(x, y, z);
			if (st != null && st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD) n++;
		}
		return n;
	}

	public static int run() {
		bad = 0;
		long t0 = System.nanoTime();
		WorldData.Site s = town21();
		TownWards.Plan p = TownPrints.plan(s);
		Blueprint b = p.b;
		boolean[] seen = TownPrints.reach(p);
		// 1. the courts
		int chests = 0;
		List<int[]> courtChests = new ArrayList<>();
		for (List<Blueprint.Extra> l : b.extras.values()) for (Blueprint.Extra e : l) if (e.kind().equals("chest:charter")) courtChests.add(new int[]{e.x() - b.ox, e.y() - b.oy, e.z() - b.oz});
		for (int i = 0; i < TownWards.CHARTER_SLOTS.length; i++) {
			int[] c = TownWards.CHARTER_SLOTS[i];
			String sect = TownWards.PILLARS[i], what = "court " + i + " (" + sect + ")";
			WorldData.Zone zn = zone(b, "charter" + i);
			if (zn == null) { fail(what + " has no zone"); continue; }
			check(TownWards.COURTS[i].equals(zn.label), what + " is labelled " + zn.label);
			check(zn.x0 - b.ox == c[0] && zn.z0 - b.oz == c[1] && zn.x1 - b.ox == c[2] && zn.z1 - b.oz == c[3], what + "'s zone is not its slot");
			List<int[]> env = b.posts.getOrDefault("envoy_" + sect, List.of()), gd = b.posts.getOrDefault("charter_guard_" + sect, List.of());
			check(env.size() == 1, what + " has " + env.size() + " envoy posts, not 1");
			check(gd.size() == 2, what + " has " + gd.size() + " guard posts, not 2");
			List<int[]> all = new ArrayList<>(env);
			all.addAll(gd);
			for (int[] q : all) {
				check(in(c, q[0] - b.ox, q[2] - b.oz), what + "'s post at " + q[0] + "," + q[2] + " lies outside the court");
				check(clear(b, q), what + "'s post at " + q[0] + "," + q[1] + "," + q[2] + " is filled");
			}
			int y = zn.y0 - b.oy;
			int nb = beds(b, c, y, y + 8);
			check(nb >= 1, what + " has no bed");
			int ch = 0;
			for (int[] q : courtChests) if (in(c, q[0], q[2])) { ch++; check(b.get(q[0], q[1], q[2]) != null && b.get(q[0], q[1], q[2]).is(net.minecraft.world.level.block.Blocks.CHEST), what + "'s chest:charter at " + q[0] + "," + q[2] + " is no chest"); }
			check(ch == 1, what + " has " + ch + " chest:charter extras, not 1");
			chests += ch;
			int gx = (c[0] + c[2]) / 2;
			check(p.in(gx, c[3] + 1) && seen[p.idx(gx, c[3] + 1)], what + "'s gate at " + gx + "," + (c[3] + 1) + " has no way to the town's gates");
			for (int[] k : COURT_KEEP) check(!overlap(c, k), what + " overlaps " + java.util.Arrays.toString(k));
			check(c[3] < -328, what + " reaches the avenue");
			for (int j = 0; j < i; j++) check(!overlap(c, TownWards.CHARTER_SLOTS[j]), what + " overlaps court " + j);
			System.out.println("townprints: charter " + what + ": " + zn.label + ", posts " + env.size() + " and " + gd.size() + ", " + nb + " beds, " + ch + " chest");
		}
		check(chests == courtChests.size(), "chest:charter extras outside every court: " + (courtChests.size() - chests));
		WorldData.Zone av = zone(b, "avenue");
		check(av != null && TownWards.AVENUE_NAME.equals(av.label), "the Avenue of Seats has no zone");
		// 2. the wing
		int[] w = TownWards.WING;
		WorldData.Zone wz = zone(b, "palacewing0");
		WorldData.Zone pz = zone(b, "palace");
		int wingPosts = 0, wingBeds = 0;
		if (wz == null || pz == null) fail("the wing (palacewing0) or the palace has no zone");
		else {
			check(TownWards.WING_NAME.equals(wz.label), "the wing is labelled " + wz.label);
			check(wz.x0 - b.ox == w[0] && wz.z0 - b.oz == w[1] && wz.x1 - b.ox == w[2] && wz.z1 - b.oz == w[3], "the wing's zone is not its rect");
			List<int[]> xs = b.posts.getOrDefault("xuan", List.of());
			wingPosts = xs.size();
			check(wingPosts == PalaceWing.POSTS, "the wing has " + wingPosts + " posts, not " + PalaceWing.POSTS);
			Set<Long> distinct = new HashSet<>();
			for (int[] q : xs) {
				distinct.add(((long) q[0] << 32) ^ (q[2] & 0xFFFFFFFFL));
				check(in(new int[]{w[0] + 1, w[1] + 1, w[2] - 1, w[3] - 1}, q[0] - b.ox, q[2] - b.oz), "the wing's post at " + q[0] + "," + q[2] + " lies outside it");
				check(clear(b, q), "the wing's post at " + q[0] + "," + q[1] + "," + q[2] + " is filled");
			}
			check(distinct.size() == wingPosts, "the wing's posts are not all apart");
			int yp = pz.y0 - b.oy + 4;
			wingBeds = beds(b, w, yp, yp + 6);
			check(wingBeds == PalaceWing.BEDS, "the wing has " + wingBeds + " beds, not " + PalaceWing.BEDS);
			check(in(new int[]{-237, -1019, 237, -565}, w[0], w[1]) && in(new int[]{-237, -1019, 237, -565}, w[2], w[3]), "the wing leaves the palace's court");
			for (int[] k : PALACE_KEEP) check(!overlap(w, k), "the wing overlaps " + java.util.Arrays.toString(k));
			// the wing's gate and every post, walked across the palace's court from inside the Gate of Harmony
			boolean[] walk = walkPalace(b, yp);
			int gz = (w[1] + w[3]) / 2;
			check(walk[widx(w[0] - 2, gz)], "the wing's gate at " + (w[0] - 2) + "," + gz + " cannot be walked to from the Gate of Harmony");
			int lost = 0;
			for (int[] q : xs) if (!walk[widx(q[0] - b.ox, q[2] - b.oz)]) lost++;
			check(lost == 0, lost + " of the wing's posts cannot be walked to");
			for (int[] q : b.posts.getOrDefault("emperor", List.of())) check(!in(w, q[0] - b.ox, q[2] - b.oz), "the throne lies in the wing");
		}
		// 3. the ward: lots cut off, family lots, the link streets
		int cut = TownPrints.unreached(p, seen), fam = 0;
		for (TownWards.Lot l : p.lots) if (!l.out && p.famLot(l)) fam++;
		check(cut <= 20, cut + " lots without a way (at most 20 with the link streets)");
		check(fam >= HouseSeats.CAP[TownWards.CAPITAL], fam + " family lots, under " + HouseSeats.CAP[TownWards.CAPITAL]);
		// 4. nothing drawn outside the courts' and the wing's rects (each drawn alone), and the palace otherwise as at plan 20
		courtsAlone(s);
		palaceAlone(s);
		// 5. the audit, the same plan twice, the capital at plan 20 still PRINTS20's, a stray top-level court
		// (as the release audit reads a town, BlueprintProf: a town is not one building on an axis, so "asymmetric" is not a fault of
		// the whole plan; the courts' and the wing's own buildings are held to it all the same)
		SectAudit.Report rep = SectAudit.audit(s, null, b);
		if (rep.total() - rep.faults.get("asymmetric") != 0) { fail("SectAudit: " + rep.summary()); for (String l : rep.lines.subList(0, Math.min(12, rep.lines.size()))) System.out.println("townprints:   " + l); }
		SectAudit.Report own = new SectAudit.Report(s.id + " courts and wing");
		for (BlueprintStyle.Building bd : b.buildings) {
			boolean mine = in(TownWards.WING, bd.ax, bd.az) && in(TownWards.WING, bd.bx, bd.bz);
			for (int[] c : TownWards.CHARTER_SLOTS) mine |= in(c, bd.ax, bd.az) && in(c, bd.bx, bd.bz);
			if (mine) SectAudit.building(own, b, bd);
		}
		check(own.buildings == TownWards.CHARTER_SLOTS.length + TownWards.WING_HALLS.length, "the courts and the wing hold " + own.buildings + " buildings, not " + (TownWards.CHARTER_SLOTS.length + TownWards.WING_HALLS.length));
		if (own.total() != 0) { fail("SectAudit of the courts and the wing: " + own.summary()); for (String l : own.lines.subList(0, Math.min(12, own.lines.size()))) System.out.println("townprints:   " + l); }
		long d1 = EstatePrints.digest(b);
		Blueprint b2 = Sites.draw(town21());
		check(EstatePrints.digest(b2) == d1 && b2.cells() == b.cells(), "the capital at plan 21 draws differently the second time");
		Blueprint b20 = Sites.draw(EstatePrints.town20(TownWards.CAPITAL));
		long[] P = EstatePrints.PRINTS20;
		check(EstatePrints.digest(b20) == P[P.length - 2] && b20.cells() == P[P.length - 1], "the capital at plan 20 is no longer PRINTS20's (" + EstatePrints.digest(b20) + ", " + b20.cells() + ")");
		check(zone(b20, "charter0") == null && zone(b20, "palacewing0") == null && b20.posts.get("xuan") == null, "the capital at plan 20 has courts or a wing");
		WorldData.Site stray = new WorldData.Site();
		stray.id = "charter_stray"; stray.kind = "charter"; stray.sect = "thunder"; stray.name = "A stray court"; stray.x = 0; stray.y = 70; stray.z = 0; stray.planV = TownWards.CHARTER; stray.seed = 7;
		Blueprint bs = Sites.draw(stray);
		check(bs.cells() == 0 && bs.zones.isEmpty() && bs.posts.isEmpty(), "a stray top-level charter site is drawn (" + bs.cells() + " cells)");
		// 6. the people
		people(s, b, b20);
		System.out.println("townprints: charter capital at plan 21: " + p.lots.size() + " lots, " + fam + " family lots, " + cut + " without a way; " + chests + " court chests; wing "
			+ wingPosts + " posts, " + wingBeds + " beds; audit " + rep.summary() + "; digest " + d1 + ", " + b.cells() + " cells");
		System.out.println("townprints: charter, " + bad + " failures (" + (System.nanoTime() - t0) / 1_000_000 + " ms)");
		return bad;
	}

	/** The palace precinct, with a margin of three: walkable cells at the court's own height from inside the Gate of Harmony. */
	static final int PX0 = -240, PZ0 = -1022, PX1 = 240, PZ1 = -562, PW = PX1 - PX0 + 1;

	static int widx(int x, int z) { return (x - PX0) + (z - PZ0) * PW; }

	static boolean[] walkPalace(Blueprint b, int y) {
		boolean[] seen = new boolean[PW * (PZ1 - PZ0 + 1)];
		java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
		q.add(new int[]{0, -566});
		seen[widx(0, -566)] = true;
		while (!q.isEmpty()) {
			int[] c = q.poll();
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int x = c[0] + d[0], z = c[1] + d[1];
				if (x < -237 || x > 237 || z < -1019 || z > -565 || seen[widx(x, z)]) continue;
				BlockState a = b.get(x, y, z), h = b.get(x, y + 1, z);
				if ((a != null && !a.isAir() && !passable(a)) || (h != null && !h.isAir() && !passable(h))) continue;
				seen[widx(x, z)] = true;
				q.add(new int[]{x, z});
			}
		}
		return seen;
	}

	/** Blocks a body walks through: doors, carpets and the like, which never stand in a court's way in this plan. */
	static boolean passable(BlockState st) {
		return st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || st.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock;
	}

	/** A fresh plan of the site's kind (its grids empty), for drawing one piece alone. */
	static TownWards.Plan bare(WorldData.Site s) {
		Blueprint.GEN.set(s.planV);
		try { return new TownWards.Plan(s); } finally { Blueprint.GEN.remove(); }
	}

	/** Every court drawn alone on an empty plan: no cell outside its rect, but for its gatehouse's posts and eaves over the avenue. */
	static void courtsAlone(WorldData.Site s) {
		TownWards.Plan q = bare(s);
		Blueprint.GEN.set(s.planV);
		try { for (int i = 0; i < TownWards.CHARTER_SLOTS.length; i++) q.court(i, 0); } finally { Blueprint.GEN.remove(); }
		int[] out = {0};
		int[] first = null;
		List<int[]> stray = new ArrayList<>();
		q.b.each((x, y, z, v) -> {
			int lx = x - q.b.ox, lz = z - q.b.oz;
			for (int[] c : TownWards.CHARTER_SLOTS) {
				if (in(c, lx, lz)) return;
				int gx = (c[0] + c[2]) / 2;
				if (lx >= gx - 8 && lx <= gx + 8 && lz > c[3] && lz <= c[3] + 3) return;   // the gatehouse: its posts on the avenue's edge, its eaves above
			}
			out[0]++;
			if (stray.size() < 3) stray.add(new int[]{lx, y - q.b.oy, lz});
		});
		check(out[0] == 0, out[0] + " court cells drawn outside the courts, e.g. " + (stray.isEmpty() ? "" : java.util.Arrays.toString(stray.get(0))));
	}

	/** The palace drawn alone at plan 20 and 21: every cell that differs lies in the wing (with its gatehouse) or the skipped ministry row. */
	static void palaceAlone(WorldData.Site s21) {
		WorldData.Site s20 = EstatePrints.town20(TownWards.CAPITAL);
		TownWards.Plan a = bare(s20), c = bare(s21);
		Blueprint.GEN.set(20);
		try { a.palace(0); } finally { Blueprint.GEN.remove(); }
		Blueprint.GEN.set(s21.planV);
		try { c.palace(0); } finally { Blueprint.GEN.remove(); }
		int[] w = TownWards.WING;
		int gz = (w[1] + w[3]) / 2;
		int diff = 0, outside = 0, skipped = 0;
		int[] eg = null;
		for (int x = PX0; x <= PX1; x++) for (int z = PZ0; z <= PZ1; z++) for (int y = -4; y <= 62; y++) {
			BlockState u = a.b.get(x, y, z), v = c.b.get(x, y, z);
			if (u == v || (u != null && u.equals(v))) continue;
			diff++;
			boolean ok = in(w, x, z) || (x >= w[0] - 4 && x < w[0] && Math.abs(z - gz) <= 9);
			boolean min = in(MINISTRY_SKIPPED[0], x, z) || in(MINISTRY_SKIPPED[1], x, z);
			if (min) skipped++;
			if (!ok && !min) { outside++; if (eg == null) eg = new int[]{x, y, z}; }
		}
		check(diff > 0 && skipped > 0, "the palace at plan 21 draws no wing or keeps the fourth ministry row (" + diff + " cells differ)");
		check(outside == 0, outside + " palace cells changed outside the wing and the skipped ministries, e.g. " + java.util.Arrays.toString(eg));
		// and the wing alone holds its posts' cells clear (as the whole capital does)
		for (int[] pt : c.b.posts.getOrDefault("xuan", List.of())) if (!clear(c.b, pt)) { fail("the wing drawn alone fills its post at " + pt[0] + "," + pt[2]); break; }
	}

	/** townRaised on a synthetic world of the family trees (seatsV 4): the courts' and the wing's people, and a second raise writes nothing. */
	static void people(WorldData.Site template, Blueprint b, Blueprint b20) {
		WorldData d = new WorldData();
		d.seatsV = HouseSeats.TREES;
		WorldData.Site cap = town21();
		d.add(cap);
		Sites.townRaised(d, cap, b);
		Roster.Member emperor = null;
		for (Roster.Member m : cap.roster) if ("emperor".equals(m.role)) emperor = m;
		check(emperor != null && "xuan:9".equals(emperor.pid) && emperor.r == 7, "the Emperor of a capital at plan 21 is not xuan:9 at realm 7");
		check(SectLife.guardStrongest(cap) < 5, "the palace's trespass threshold counts the Emperor (" + SectLife.guardStrongest(cap) + ")");
		for (int i = 0; i < TownWards.PILLARS.length; i++) {
			String sect = TownWards.PILLARS[i], what = "court " + sect;
			WorldData.Site f = d.site(CharterCourts.id(sect));
			if (f == null) { fail(what + " was not raised"); continue; }
			check("charter".equals(f.kind) && sect.equals(f.sect) && cap.id.equals(f.parent) && TownWards.COURTS[i].equals(f.name) && f.homes, what + "'s site is not a court of the capital");
			check(f.zones.size() == 1 && ("charter" + i).equals(f.zones.get(0).name), what + "'s site has zones " + f.zones.size());
			check(f.roster.size() == 3, what + " has " + f.roster.size() + " people, not 3");
			if (f.roster.size() != 3) continue;
			Roster.Member e = f.roster.get(0);
			check(("envoy_" + sect).equals(e.role) && e.rank == Data.RANK_ELDER && ((Data.sect(sect).body() ? e.ms / 3 : e.r) - CharterCourts.ENVOY_REALM & ~1) == 0, what + "'s envoy is not an elder of realm 4 or 5 (" + e.role + ", " + e.rank + ", " + e.r + ", " + e.ms + ")");
			Set<String> homes = new HashSet<>();
			for (Roster.Member m : f.roster) {
				List<int[]> at = b.posts.getOrDefault(m.role, List.of());
				boolean onPost = false;
				for (int[] q : at) if (q[0] == m.hx && q[1] == m.hy && q[2] == m.hz) onPost = true;
				check(onPost, what + ": " + m.name + " (" + m.role + ") is not at a post of the role");
				homes.add(m.hx + "," + m.hy + "," + m.hz);
				check(f.covers(m.hx, m.hz), what + ": " + m.name + " lives outside the court");
				String t = People.title(f, m), k = People.skin(f, m);
				check(t.startsWith(m.role.startsWith("envoy_") ? "Envoy " : "Court Guard ") && t.endsWith(m.name), what + ": " + m.name + " is titled " + t);
				check(CharterChecks.class.getResource("/assets/myriadthunder/textures/entity/npc/" + k + ".png") != null, what + ": no texture " + k);
				check(!com.myriadthunder.core.Families.reserved().contains(m.name.split(" ")[0]), what + ": " + m.name + " bears a house's surname");
			}
			for (int k = 1; k < 3; k++) { Roster.Member g = f.roster.get(k); check(("charter_guard_" + sect).equals(g.role) && g.rank == Data.RANK_OUTER, what + "'s guard " + k + " is " + g.role); }
			check(homes.size() == 3, what + "'s people share a post");
			check(f.roster.get(1).role.contains("guard") && Schedule.sentry(f.roster.get(1).role) && Schedule.keeper(e.role), what + ": the guards are no sentries, or the envoy keeps no post");
		}
		WorldData.Site wing = d.site(PalaceWing.ID);
		if (wing == null) fail("the wing was not raised");
		else {
			check(PalaceWing.is(wing) && "xuan".equals(wing.house) && wing.tier == 6 && cap.id.equals(wing.parent) && wing.zones.size() == 1 && "palacewing0".equals(wing.zones.get(0).name), "the wing's site is not House Xuan's child of the capital");
			check(wing.roster.size() == PalaceWing.POSTS, "the wing has " + wing.roster.size() + " people, not " + PalaceWing.POSTS);
			Set<String> homes = new HashSet<>();
			boolean leader = false, onPost = true, pids = true;
			Set<String> posts = new HashSet<>();
			for (int[] q : b.posts.getOrDefault("xuan", List.of())) posts.add(q[0] + "," + q[1] + "," + q[2]);
			for (Roster.Member m : wing.roster) {
				homes.add(m.hx + "," + m.hy + "," + m.hz);
				if (!posts.contains(m.hx + "," + m.hy + "," + m.hz)) onPost = false;
				if (m.rank == Data.RANK_LEADER) leader = true;
				if (m.pid == null || m.pid.equals("xuan:9")) pids = false;
			}
			check(onPost && homes.size() == wing.roster.size(), "the wing's people are not each at a post of their own (" + homes.size() + ")");
			check(!leader, "the wing holds a leader");
			check(pids, "the wing holds someone who is not a tree person, or the Emperor");
			// the rota: at most HOME a day, the officers always, everyone some day within a turn of the window
			int most = 0;
			boolean officers = true;
			int[] seenOn = new int[wing.roster.size()];
			int days = (wing.roster.size() - PalaceWing.OFFICERS) / PalaceWing.TURN + 2;
			for (long day = 0; day < days; day++) {
				int n = 0;
				for (Roster.Member m : wing.roster) if (PalaceWing.present(wing, m, day)) { n++; seenOn[m.id]++; } else if (m.id < PalaceWing.OFFICERS && !PalaceWing.HEIR_EAST.equals(m.pid)) officers = false;   // 2.5.1.8: the heir's days away
				most = Math.max(most, n);
			}
			int never = 0;
			for (int v : seenOn) if (v == 0) never++;
			check(most <= PalaceWing.HOME && most >= PalaceWing.OFFICERS, "the wing has " + most + " at home on a day (at most " + PalaceWing.HOME + ")");
			check(officers, "the wing's officers are not always at home");
			int east = 0;
			for (long day = 0; day < 40; day++) if (PalaceWing.east(day)) east++;
			Roster.Member heir = null;
			for (Roster.Member m : wing.roster) if (PalaceWing.HEIR_EAST.equals(m.pid)) heir = m;
			boolean split = heir != null;
			for (long day = 0; day < 40 && heir != null; day++) split &= PalaceWing.present(wing, heir, day) != PalaceWing.east(day);
			check(east > 8 && east < 32 && split, "Xuan Chuan is in the wing or at the Eastern Palace by chance, never both (" + east + " of 40 days east)");
			check(never == 0, never + " of the wing are never at home");
			check(PalaceWing.present(cap, cap.roster.get(0), 0) && PalaceWing.present(d.site(CharterCourts.id("thunder")), d.site(CharterCourts.id("thunder")).roster.get(0), 3), "the rota touches a site that is not the wing");
		}
		// a second raise writes nothing
		com.google.gson.Gson g = new com.google.gson.Gson();
		String before = g.toJson(d.sites);
		int n = d.sites.size();
		Sites.townRaised(d, cap, b);
		check(d.sites.size() == n && g.toJson(d.sites).equals(before), "a second townRaised changes the world (" + n + " sites, then " + d.sites.size() + ")");
		// a capital at plan 20 gets neither courts nor a wing, and its Emperor stays as he was
		WorldData d20 = new WorldData();
		d20.seatsV = HouseSeats.TREES;
		WorldData.Site c20 = EstatePrints.town20(TownWards.CAPITAL);
		d20.add(c20);
		Sites.townRaised(d20, c20, b20);
		boolean any = false, crowned = false;
		for (WorldData.Site x : d20.sites) if ("charter".equals(x.kind) || PalaceWing.ID.equals(x.id)) any = true;
		for (Roster.Member m : c20.roster) if (m.pid != null) crowned = true;
		check(!any && !crowned, "a capital at plan 20 gains courts, a wing or a crowned Emperor");
		CharterCourts.raise(d20, c20, b);
		PalaceWing.raise(d20, c20, b);
		check(d20.site(CharterCourts.id("thunder")) == null && d20.site(PalaceWing.ID) == null, "the raises act on a capital at plan 20");
		System.out.println("townprints: charter people: " + (d.sites.size() - 1) + " child sites of the capital at plan 21 (families, 6 courts, the wing), " + (wing == null ? 0 : wing.roster.size()) + " in the wing; the plan 20 capital " + (d20.sites.size() - 1));
	}
}
