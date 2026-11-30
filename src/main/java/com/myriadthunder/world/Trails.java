package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.TrailRules;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 2.5.1.7 (design 3.7, D-R1, D-R2, D-R4, D-R5, and the lead's decision that replaces D-R3; Daniel: "a trail, but no road"):
 * the Mu and Ren estates' trails. In a world sited by 2.5.1.7 (seatsV 4) each estate of
 * {@link com.myriadthunder.core.EstateSeats#TRAILS} gets a trail of beaten earth from the edge of its ground (where its own
 * approach ends, Estates.roadEnd) to the nearest point on the edge of its friend sect's lands
 * ({@link com.myriadthunder.core.EstateSeats#TRAIL_SECT}): one or two blocks wide, following the ground, fording water a
 * block deep and stopping a little short of anything deeper. It stops at the edge of the lands and never enters them, nor
 * any other site's kept margin. It is found once, with the world's roads, kept with the world as its bends
 * ({@link WorldData#trails}) and laid with the roads as each chunk is first seen near a player.
 *
 * <p>A trail is never a road: it comes after every great road and spur in the plan (no road's ref or saved index moves), a
 * road beats it at any column they share, a road's steps never see it, and the roads' log and audit lines do not count it
 * (it has its own audit line, {@link #AUDIT}). In every older world no estate wants one, so nothing here runs and the
 * roads are laid exactly as before. The pure rules (width, depth, search, grade) are {@link TrailRules}.
 */
public final class Trails {
	private Trails() {}

	/** Frozen (section 2.4): printed verbatim; tools/release.sh parses it (the trail audit FAIL rule). */
	public static final String AUDIT = "[audit] estate trails: %d wanted, %d laid, %d given up, %d stopped at water, %d fords, %d blocks, walls %d, inside %d, %d ms";

	/** The search keeps a trail this far from every other site's box (a road keeps a whole road cell). */
	static final int MARGIN = 16;

	/** The trails of one plan, for the log, the audit and the tests. */
	static final class Tally {
		int wanted, found, laid, given, stopped, fords, blocks, walls, inside, asked;
		long ms;
		/** Each trail's last block: how far outside the edge of its friend sect's lands (negative: on them), and 1 if it stopped at water. */
		final List<double[]> ends = new ArrayList<>();
	}

	/* ------------------------------------------------------------------ the plan (the roads' planner thread) */

	/**
	 * The friend sect's lands of each estate of sp.trails as {x, z, r} (taken on the server thread): the sect's lands and how far
	 * anything of them reaches (SectLand.Land.reach), or, in a world without lands, its home's box and MARGIN as a circle; null
	 * where the sect has neither (that trail is given up).
	 */
	static double[][] lands(ServerLevel lv, WorldData d, Roads.Spurs sp) {
		double[][] out = new double[sp.trails.size()][];
		for (int k = 0; k < out.length; k++) {
			String sect = com.myriadthunder.core.EstateSeats.TRAIL_SECT.get(sp.trails.get(k).estate.seat);
			if (sect == null) continue;
			com.myriadthunder.core.SectLand.Land l = SectCourts.landOf(lv, sect);
			if (l != null && l.reach() > 0) { out[k] = new double[]{l.x(), l.z(), l.reach()}; continue; }
			WorldData.Site home = Sites.homeOf(d, sect);
			if (home != null) out[k] = new double[]{(home.x0 + home.x1) / 2.0, (home.z0 + home.z1) / 2.0, Math.hypot(home.x1 - home.x0, home.z1 - home.z0) / 2 + MARGIN};
		}
		return out;
	}

	/**
	 * Find (routing) or read back (saved, null when none was found) the trails of sp.trails, and append them to the plan after
	 * every road. lands: each trail estate's friend sect's lands (lands()). Returns the bends found when routing (to be saved
	 * with the roads), else null.
	 */
	static List<int[]> plan(Supplier<Roads.Heights> h, Roads.Plan p, Roads.Spurs sp, int[][] boxes, Roads.Bar bar, double[][] lands, boolean routing, List<int[]> saved) throws Exception {
		long t0 = System.nanoTime();
		int asked0 = Roads.ASKED.get();
		Tally t = new Tally();
		t.wanted = sp.trails.size();
		p.trailTally = t;
		List<int[]> bends = List.of();
		List<Roads.Road> made = new ArrayList<>();
		try {
			bends = routing ? route(h, sp, boxes, bar, lands) : saved == null ? List.of() : saved;
			Roads.Heights hh = h.get();
			for (int[] b : bends) made.add(trailRoad(hh, b, boxes));
		} catch (Exception e) {
			// a fault in a trail never costs the world its roads: the trails are given up (and nothing of them is saved)
			MyriadThunder.LOGGER.error("Could not find the estates' trails", e);
			bends = List.of();
			made.clear();
		}
		t.found = bends.size();
		t.given = t.wanted - t.found;
		for (Roads.Road r : made) append(p, r, boxes, sp, lands, bar, t);
		t.ms = (System.nanoTime() - t0) / 1_000_000L;
		t.asked = Roads.ASKED.get() - asked0;
		return routing ? bends : null;
	}

	/** Each estate's trail, one job each on the road workers (in order), the given up left out. */
	private static List<int[]> route(Supplier<Roads.Heights> h, Roads.Spurs sp, int[][] boxes, Roads.Bar bar, double[][] lands) throws Exception {
		List<java.util.concurrent.Callable<int[]>> jobs = new ArrayList<>();
		for (int k = 0; k < sp.trails.size(); k++) {
			WorldData.Site s = sp.trails.get(k);
			double[] land = lands[k];
			jobs.add(() -> trailStar(h.get(), s, land, boxes, bar));
		}
		List<int[]> out = new ArrayList<>();
		int k = 0;
		for (int[] b : Roads.all(jobs)) {
			WorldData.Site s = sp.trails.get(k);
			String sect = com.myriadthunder.core.EstateSeats.TRAIL_SECT.get(s.estate.seat);
			if (b != null) {
				out.add(b);
				MyriadThunder.LOGGER.info("Trail from {} to the edge of the lands of {} at {}, {}: {} bends, {} blocks straight", s.id, sect, b[b.length - 2], b[b.length - 1], b.length / 2,
					(int) Math.hypot(b[b.length - 2] - b[0], b[b.length - 1] - b[1]));
			} else MyriadThunder.LOGGER.warn("No trail was found from {} to the edge of the lands of {} within {} blocks: the estate keeps its approach only", s.id, sect, TrailRules.REACH);
			k++;
		}
		return out;
	}

	/**
	 * One estate's trail (the lead's decision replacing D-R3): from the point straight out of its road end past its box, to the
	 * nearest point on the edge of its friend sect's lands land = {x, z, r}, when that edge is within REACH; dry first, then over
	 * deep water (the trail is then cut at the bank). It never enters those lands, another site's box or MARGIN, or another
	 * hidden sect's lands. Its bends, or null when it is given up.
	 */
	static int[] trailStar(Roads.Heights hh, WorldData.Site s, double[] land, int[][] boxes, Roads.Bar bar) {
		int[][] ea = Roads.end(s, null, s);
		if (ea == null || land == null) return null;
		int[] from = ea[1];
		double reach = Math.hypot(from[0] - land[0], from[1] - land[1]) - land[2];
		if (reach > TrailRules.REACH) {
			MyriadThunder.LOGGER.warn("[trails] {} from {}, {}: the edge of its friend sect's lands is {} blocks away, past {}", s.id, from[0], from[1], (int) reach, TrailRules.REACH);
			return null;
		}
		// the estate's own box is shut (no margin: the trail leaves from the edge of its ground); other boxes with MARGIN; the
		// friend's lands by the search itself (TrailRules.edge); other hidden lands, but near an end that lies on them, as the roads' search
		boolean shutS = bar.barred(from[0], from[1]);
		Roads.Bar others = new Roads.Bar(java.util.Arrays.stream(bar.lands()).filter(l -> l[0] != land[0] || l[1] != land[1]).toArray(double[][]::new), bar.margin());
		TrailRules.Shut shut = (x, z) -> {
			if (s.covers(x, z)) return true;
			for (int[] b : boxes) {
				if (b[0] == s.x0 && b[1] == s.z0 && b[2] == s.x1 && b[3] == s.z1) continue;
				if (x >= b[0] - MARGIN && x <= b[2] + MARGIN && z >= b[1] - MARGIN && z <= b[3] + MARGIN) return true;
			}
			boolean nearStart = shutS && Math.max(Math.abs(x - from[0]), Math.abs(z - from[1])) <= 2 * TrailRules.GRID;
			return !nearStart && others.barred(x, z);
		};
		// the grid sees water only at its cells' centres and between them; where the trail laid block by block still meets deep
		// water the search missed, that water is shut for GRID round and the dry search tried again (RETRIES times), and the
		// trail that got furthest is kept when every try stops at water (it then stops short of the bank, as D-R2)
		List<int[]> wetAt = new ArrayList<>();
		TrailRules.Shut dry = (x, z) -> {
			for (int[] w : wetAt) if (Math.abs(x - w[0]) <= TrailRules.GRID && Math.abs(z - w[1]) <= TrailRules.GRID) return true;
			return shut.shut(x, z);
		};
		StringBuilder why = new StringBuilder();
		long t0 = System.nanoTime();
		int cells = 0;
		int[] best = null;
		int bestN = -1;
		for (int k = 0; k <= TrailRules.RETRIES; k++) {
			int[] opened = new int[2];
			List<int[]> way = TrailRules.edge(from, land, hh::floor, hh::surface, dry, false, TrailRules.MAX_OPEN, opened);
			cells += opened[0];
			if (way == null) { why.append(String.format(java.util.Locale.ROOT, "; dry try %d: %d cells, %s", k, opened[0], opened[1] == 1 ? "every way shut" : "too far round")); break; }
			int[] last = way.get(way.size() - 1), to = TrailRules.edgePoint(last, land, shut);
			int[] b = Roads.bends(ea, way, new int[][]{to, last});
			TrailRules.Trail tr = TrailRules.trailRoad(b, hh::floor, hh::surface, Integer.MIN_VALUE);
			if (!tr.stopped) {
				MyriadThunder.LOGGER.info("[trails] {} from {}, {} ({} blocks from the edge): dry search, try {}, {} cells in the way, {} cells opened, {} ms", s.id, from[0], from[1], (int) reach, k, way.size(), cells, (System.nanoTime() - t0) / 1_000_000L);
				return b;
			}
			if (tr.n() > bestN) { bestN = tr.n(); best = b; }
			wetAt.add(tr.wetAt);
		}
		if (best != null) {
			MyriadThunder.LOGGER.info("[trails] {} from {}, {} ({} blocks from the edge): every dry way meets deep water; the furthest stops after {} blocks; {} cells opened, {} ms", s.id, from[0], from[1], (int) reach, bestN, cells, (System.nanoTime() - t0) / 1_000_000L);
			return best;
		}
		int[] opened = new int[2];
		List<int[]> way = TrailRules.edge(from, land, hh::floor, hh::surface, shut, true, TrailRules.MAX_OPEN, opened);
		cells += opened[0];
		if (way != null) {
			int[] last = way.get(way.size() - 1), to = TrailRules.edgePoint(last, land, shut);
			MyriadThunder.LOGGER.info("[trails] {} from {}, {} ({} blocks from the edge): wet search, {} cells in the way, {} cells opened, {} ms", s.id, from[0], from[1], (int) reach, way.size(), cells, (System.nanoTime() - t0) / 1_000_000L);
			return Roads.bends(ea, way, new int[][]{to, last});
		}
		why.append(String.format(java.util.Locale.ROOT, "; wet: %d cells, %s; %d ms", opened[0], opened[1] == 1 ? "every way shut" : "too far round", (System.nanoTime() - t0) / 1_000_000L));
		MyriadThunder.LOGGER.warn("[trails] {} from {}, {}{} ({} blocks from the edge of its friend sect's lands){}", s.id, from[0], from[1], shutS ? " (on hidden lands)" : "", (int) reach, why);
		return null;
	}

	/** One trail block by block from its bends (not pinned at its end: it stops at the edge of lands, not on a road). */
	private static Roads.Road trailRoad(Roads.Heights hh, int[] b, int[][] boxes) {
		TrailRules.Trail tr = TrailRules.trailRoad(b, hh::floor, hh::surface, Integer.MIN_VALUE);
		int n = tr.n();
		Roads.Road r = new Roads.Road();
		r.trail = true;
		r.x = tr.x; r.z = tr.z; r.y = tr.y; r.alongX = tr.alongX; r.gap = tr.gap; r.ground = tr.ground;
		r.bridge = new boolean[n];
		r.a = Roads.box(boxes, r.x[0], r.z[0]); r.b = Roads.box(boxes, r.x[n - 1], r.z[n - 1]);
		r.stopped = tr.stopped; r.fords = tr.fords;
		// Fable audit S2: Roads.kept lets a road lay in its own end boxes (r.a, r.b), and a trail's r.a is its own estate. Only the
		// straight stub out of the gate may lie there: once the trail has left the box and KEEP_OFF, every later block that comes
		// back within a block of them (a way bent round the estate, its corner cut by Roads.bends; the block more is the trail's
		// second column) lays nothing
		if (r.a >= 0) TrailRules.keepOut(r.x, r.z, r.gap, boxes[r.a], Roads.KEEP_OFF + 1);
		return r;
	}

	/** A trail appended to the plan with its chunks (its refs after every road's), and counted. */
	private static void append(Roads.Plan p, Roads.Road r, int[][] boxes, Roads.Spurs sp, double[][] lands, Roads.Bar bar, Tally t) {
		int n = r.n();
		int id = p.roads.size();
		p.roads.add(r);
		p.trails++;
		for (int i = 0; i < n; i++) {
			LongOpenHashSet cs = new LongOpenHashSet(2);
			cs.add(ChunkPos.pack(r.x[i] >> 4, r.z[i] >> 4));
			int x = r.x[i] + (r.alongX[i] ? 0 : 1), z = r.z[i] + (r.alongX[i] ? 1 : 0);
			cs.add(ChunkPos.pack(x >> 4, z >> 4));
			for (long c : cs) p.chunks.computeIfAbsent(c, q -> new LongArrayList()).add((long) id << 32 | i);
		}
		if (r.stopped) t.stopped++; else t.laid++;
		t.fords += r.fords;
		t.blocks += n;
		for (int i = 1; i < n; i++) if (Math.abs(r.y[i] - r.y[i - 1]) >= 2) t.walls++;
		// inside: points (every fourth block and the last) in another site's box, in its own estate's ground past the edge, or
		// on its friend sect's lands or any hidden sect's (nearer their middle than SectLand.Land.reach)
		WorldData.Site own = null;
		for (int j = 0; j < sp.estates.size(); j++) if (sp.at.getInt(j) == r.a) own = sp.estates.get(j);
		double[] land = null;
		for (int k = 0; k < sp.trails.size(); k++) if (own == sp.trails.get(k) && lands != null) land = lands[k];
		if (land != null) t.ends.add(new double[]{Math.hypot(r.x[n - 1] - land[0], r.z[n - 1] - land[1]) - land[2], r.stopped ? 1 : 0});
		for (int i = 0; i < n; i++) {
			if (i % 4 != 0 && i != n - 1) continue;
			if (land != null && Math.hypot(r.x[i] - land[0], r.z[i] - land[1]) < land[2]) t.inside++;
			else for (double[] l : bar.lands()) if (Math.hypot(r.x[i] - l[0], r.z[i] - l[1]) < l[2]) { t.inside++; break; }
			for (int k = 0; k < boxes.length; k++) {
				int[] bx = boxes[k];
				if (k == r.a) {
					if (own != null && own.estate != null && Math.abs(r.x[i] - own.x) < own.estate.ground && Math.abs(r.z[i] - own.z) < own.estate.ground) t.inside++;
				} else if (r.x[i] >= bx[0] && r.x[i] <= bx[2] && r.z[i] >= bx[1] && r.z[i] <= bx[3]) t.inside++;
			}
		}
	}

	/* ------------------------------------------------------------------ the log and the audit */

	/** The roads' log line's word on the trails (only when one is in the plan). */
	static String note(Roads.Plan p) {
		Tally t = p.trailTally;
		return t == null ? "" : String.format(java.util.Locale.ROOT, "; %d estate trails (%d laid, %d stopped at water, %d given up; %d blocks, %d fords, %d heights asked)",
			p.trails, t.laid, t.stopped, t.given, t.blocks, t.fords, t.asked);
	}

	/** The audit line, in the frozen format (zeros when no trail is wanted: a world with estates sited before 2.5.1.7). */
	static String audit(Roads.Plan p, Roads.Spurs sp) {
		Tally t = p.trailTally == null ? new Tally() : p.trailTally;
		return String.format(java.util.Locale.ROOT, AUDIT, t.wanted, t.laid, t.given, t.stopped, t.fords, t.blocks, t.walls, t.inside, t.ms);
	}

	/** {wanted, laid, given up, stopped at water, fords, blocks, walls, inside} of the plan's trails, or null with no plan (the tests). */
	public static int[] trailCounts() {
		Roads.Plan p = Roads.PLAN;
		if (p == null) return null;
		Tally t = p.trailTally == null ? new Tally() : p.trailTally;
		return new int[]{t.wanted, t.laid, t.given, t.stopped, t.fords, t.blocks, t.walls, t.inside};
	}

	/** Each trail's end for TrailsTour: {blocks outside the edge of its friend sect's lands, 1 if stopped at water}, or null with no plan. */
	public static List<double[]> trailEnds() {
		Roads.Plan p = Roads.PLAN;
		return p == null ? null : p.trailTally == null ? List.of() : p.trailTally.ends;
	}

	/** A column on a laid trail for TrailsTour: {x, walk y, z, across x, across z}, or null when no trail is laid. */
	public static int[] trailSample() { return trailSample(0); }

	/**
	 * The k-th sample along the plan's trails (one every 48 blocks): a block where the trail runs straight along x or z for
	 * three blocks each way, nothing faded or forded within three, on its own ground, and at least six blocks clear of every
	 * site's kept margin and twelve from either end. Null when there are no more.
	 */
	public static int[] trailSample(int k) {
		Roads.Plan p = Roads.PLAN;
		if (p == null) return null;
		int seen = 0;
		for (Roads.Road r : p.roads) {
			if (!r.trail) continue;
			int last = -1000;
			for (int i = 12; i < r.n() - 12; i++) {
				if (i - last < 48) continue;
				boolean ok = r.y[i] == r.ground[i];
				boolean sx = true, sz = true;
				for (int j = i - 3; j <= i + 3 && ok; j++) { if (r.gap[j]) ok = false; sx &= r.x[j] == r.x[i]; sz &= r.z[j] == r.z[i]; }
				if (!ok || !(sx || sz)) continue;
				for (int o = -6; o <= 6 && ok; o += 3) if (Roads.kept(p, r.x[i] + o, r.z[i] + o, null) || Roads.kept(p, r.x[i] - o, r.z[i] + o, null)) ok = false;
				if (!ok) continue;
				last = i;
				// across: sx (x constant) means it runs along z, so across is x
				if (seen++ == k) return new int[]{r.x[i], r.y[i], r.z[i], sx ? 1 : 0, sx ? 0 : 1};
			}
		}
		return null;
	}

	/* ------------------------------------------------------------------ laying it in the world (server thread) */

	/**
	 * One column of trail, walked at y: beaten earth (path, or coarse dirt) at y - 1 on earth, the plants, snow-free headroom
	 * and trunks over it cleared. A block of earth over the way is cut, and a hollow of a block or two under it is filled with
	 * dirt, but never deeper; on sand, stone, snow, ice, water or anything built it lays nothing (the trail fades). No planks,
	 * slabs, stairs or fences, ever. Laying it again changes nothing.
	 */
	static void ground(ServerLevel lv, int x, int y, int z, int o) {
		for (int yy = y - 3; yy <= y + 2; yy++) {
			BlockPos q = new BlockPos(x, yy, z);
			if (lv.getFluidState(q).is(Fluids.LAVA) || Roads.volcanic(lv.getBlockState(q)) || lv.getBlockEntity(q) != null) return;
		}
		for (int yy = y - 1; yy <= y + 1; yy++) if (!lv.getFluidState(new BlockPos(x, yy, z)).isEmpty()) return;   // a ford, a bank
		BlockPos at = new BlockPos(x, y - 1, z), mid = at.above(), head = mid.above(), top = head.above();
		BlockState sMid = lv.getBlockState(mid), sHead = lv.getBlockState(head), sAt = lv.getBlockState(at);
		if (sMid.is(Blocks.SNOW) || sAt.is(Blocks.SNOW)) return;          // snow lies on it: it fades
		if (!open(sHead)) return;
		if (!open(sMid) && !earthy(sMid)) return;                        // rock or something built over the way
		int fill = 0;
		if (open(sAt) && !sAt.is(BlockTags.LOGS)) {
			if (earthy(lv.getBlockState(at.below()))) fill = 1;
			else if (open(lv.getBlockState(at.below())) && !lv.getBlockState(at.below()).is(BlockTags.LOGS) && earthy(lv.getBlockState(at.below(2)))) fill = 2;
			else return;
			if (!lv.getFluidState(at.below()).isEmpty()) return;
		} else if (!earthy(sAt)) return;                                  // sand, stone, ice, a log, or built: it fades
		if (fill == 2) lv.setBlock(at.below(), Blocks.DIRT.defaultBlockState(), 2);
		BlockState want = (TrailRules.coarse(x, z, o) ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState();
		if (sAt != want) lv.setBlock(at, want, 2);
		for (BlockPos q : new BlockPos[]{mid, head}) {
			BlockState s = lv.getBlockState(q);
			if (s.is(BlockTags.LOGS)) Roads.fell(lv, q);
			else if (!s.isAir()) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
		}
		BlockState s = lv.getBlockState(top);
		if (s.is(BlockTags.LOGS)) Roads.fell(lv, top);
		else if (!s.isAir() && lv.getFluidState(top).isEmpty() && plant(s)) lv.setBlock(top, Blocks.AIR.defaultBlockState(), 2);
	}

	/** Air, a plant, leaves or a trunk: what the trail clears. */
	private static boolean open(BlockState s) {
		return s.isAir() || s.is(BlockTags.LOGS) || plant(s);
	}

	private static boolean plant(BlockState s) {
		return s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.SUGAR_CANE)
			|| s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM);
	}

	/** Earth a trail is beaten into (and its own path and coarse dirt, so that laying again changes nothing). */
	private static boolean earthy(BlockState s) {
		return Roads.earth(s) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT);
	}
}
