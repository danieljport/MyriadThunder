package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * 2.4.21 (plan generation 10): a stream through a sect. It is designed, not carved from the land: a sect's ground is
 * levelled into sectors, so the stream keeps to the flat middle of one large sector (the one with the farms if it
 * can), between a pond at each end, and crosses the paths under flat bridges. All its water is still and lies at one
 * height, two blocks deep, with firm ground at its sides, so it has nowhere to flow (the {@link BlueprintFalls} rule).
 *
 * The banks follow the sect's character (plan 1B, Daniel's v2 answer): natural (gravel, sand, reeds and boulders,
 * plank bridges with fences), garden (cut-stone banks, lilies, stone bridges) and formal (a straight lined channel
 * with a kerb, stone bridges with walls). Tiger-Crane Dojo and the Wandering Wind camp have none.
 */
public final class BlueprintStream {
	private BlueprintStream() {}

	public static final int NONE = 0, NATURAL = 1, GARDEN = 2, FORMAL = 3;

	/** A sect's water style († the lists are a first guess; any sect can be moved). */
	public static int style(String sect) {
		if (sect == null) return NONE;
		return switch (sect) {
			case "tigercrane", "wind" -> NONE;
			case "verdant", "evergreen", "phoenix", "starpalace", "taijisword", "bagua", "vajra" -> GARDEN;
			case "sword", "cauldron", "furnace", "frost" -> FORMAL;
			default -> NATURAL;
		};
	}

	/** Shortest stream drawn, in cells along its middle. */
	static final int MIN_LEN = 24;

	/** Draw the stream on a plot that has all its pieces. Marks its cells (and its banks) on the plot, so later passes leave them bare of trees. */
	public static void draw(BlueprintPlot p, Frame f, int style) {
		why = "";
		if (style == NONE || p.spec.v < 10 || p.spec.shape != null) return;   // 2.4.46: given courts have their own water
		int W = p.W, D = p.D, n = W * D;
		boolean[] lotM = new boolean[n];
		for (BlueprintPlot.Lot l : p.lots) for (int z = l.z0 - 1; z <= l.z1 + 1; z++) for (int x = l.x0 - 1; x <= l.x1 + 1; x++) if (p.in(x, z)) lotM[p.idx(x, z)] = true;
		// the tier: the outer court (a garden sect's inner court too); the water's level: one of its sectors' common heights,
		// the one with most room to run (farms count half again). Higher ground on the way is cut through, two blocks at most.
		boolean[] farmT = new boolean[n], nearFarm = new boolean[n];
		for (BlueprintPlot.Lot l : p.lots) if (farm(l))
			for (int z = l.z0 - 6; z <= l.z1 + 6; z++) for (int x = l.x0 - 6; x <= l.x1 + 6; x++) if (p.in(x, z)) nearFarm[p.idx(x, z)] = true;
		java.util.TreeSet<Integer> levels = new java.util.TreeSet<>();
		for (BlueprintPlot.Sector q : p.sectors) if (tier(q, style)) levels.add(mode(p, q));
		record Try(int L, double score, boolean[] ok) {}
		List<Try> tries = new ArrayList<>();
		for (int L : levels) {
			boolean[] ok = new boolean[n];
			double score = 0;
			for (int z = -p.hz + 1; z < p.hz; z++) for (int x = -p.hx + 1; x < p.hx; x++) if (wet(p, x, z, L, style, lotM)) { int i = p.idx(x, z); ok[i] = true; score += nearFarm[i] ? 1.5 : 1; }
			if (score >= 150) tries.add(new Try(L, score, ok));
		}
		tries.sort((u, v) -> Double.compare(v.score(), u.score()));
		if (tries.isEmpty()) { why = "no level with room"; return; }
		for (Try t : tries) if (draw(p, f, style, t.L(), t.ok(), nearFarm, lotM)) return;
	}

	/** Why the last plot has no stream (for the audit log). */
	public static String why = "";

	private static boolean tier(BlueprintPlot.Sector q, int style) { return q.tier == BlueprintPlot.OUTER || style == GARDEN && q.tier == BlueprintPlot.INNER; }

	private static boolean draw(BlueprintPlot p, Frame f, int style, int L, boolean[] ok, boolean[] nearFarm, boolean[] lotM) {
		int W = p.W, n = W * p.D;
		// the ends: room for a pond (every cell within 2 can hold water, at the water's own level), as far apart as they can be
		List<int[]> ends = new ArrayList<>();
		for (int z = -p.hz + 3; z < p.hz - 2; z++) for (int x = -p.hx + 3; x < p.hx - 2; x++) {
			boolean all = true;
			for (int dz = -2; dz <= 2 && all; dz++) for (int dx = -2; dx <= 2 && all; dx++) { int j = p.idx(x + dx, z + dz); if (!ok[j] || (p.h2[j] >> 1) != L || p.path[j] != 0) all = false; }
			if (all) ends.add(new int[]{x, z});
		}
		if (ends.size() < 2) { why = "no room for ponds at " + L; return false; }
		double ang = BlueprintKit.rnd(p.seed, 41, 7, 13) * Math.PI * 2, cx = Math.cos(ang), cz = Math.sin(ang);
		int[] a = ends.get(0);
		for (int[] e : ends) if (e[0] * cx + e[1] * cz > a[0] * cx + a[1] * cz) a = e;
		// the far end: as far as the water can reach from a
		int[] prev = dijkstra(p, ok, nearFarm, a, null, style, L);
		int[] b = null;
		for (int[] e : ends) if (prev[p.idx(e[0], e[1])] >= 0 && (b == null || d2(e, a) > d2(b, a))) b = e;
		if (b == null || d2(a, b) < MIN_LEN * MIN_LEN) { why = "ponds too near at " + L; return false; }
		prev = dijkstra(p, ok, nearFarm, a, b, style, L);
		List<int[]> mid = new ArrayList<>();
		for (int i = p.idx(b[0], b[1]); ; i = prev[i]) { mid.add(new int[]{i % W - p.hx, i / W - p.hz}); if (prev[i] == i) break; }
		if (mid.size() < MIN_LEN) { why = "too short at " + L; return false; }
		// it crosses ways, it does not follow them: no more than a quarter on ways, and no run along one longer than a wide way
		int onWay = 0, run = 0, longest = 0;
		for (int[] c : mid) { if (p.pathAt(c[0], c[1])) { onWay++; run++; longest = Math.max(longest, run); } else run = 0; }
		if (onWay * 4 > mid.size() || longest > 8) { why = "follows a way at " + L; return false; }
		// the bed: the middle widened (a natural stream by turns one and three wide), a pond at each end
		boolean[] w = new boolean[n];
		for (int k = 0; k < mid.size(); k++) {
			int x = mid.get(k)[0], z = mid.get(k)[1];
			int r = style == NATURAL ? (noise(p.seed + 5, x, z, 6) > 0.45 ? 1 : 0) : 1;
			boolean cross = p.pathAt(x, z);   // widened onto a way only where it crosses it
			for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) if (cross || !p.pathAt(x + dx, z + dz)) mark(p, ok, w, x + dx, z + dz);
			if (k > 0) { int px = mid.get(k - 1)[0], pz = mid.get(k - 1)[1]; if (px != x && pz != z) mark(p, ok, w, px, z); }   // a diagonal step is joined edge to edge
		}
		for (int[] e : new int[][]{a, b}) {
			int r = style == FORMAL ? 2 : 2 + (BlueprintKit.rnd(p.seed, e[0], 43, e[1]) < 0.5 ? 1 : 0);
			for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++)
				if (style == FORMAL || dx * dx + dz * dz <= r * r + 1) mark(p, ok, w, e[0] + dx, e[1] + dz);
		}
		// draw it
		BlockState water = Blocks.WATER.defaultBlockState();
		BlockState deck = switch (style) { case NATURAL -> Blocks.SPRUCE_PLANKS.defaultBlockState(); case GARDEN -> Blocks.STONE_BRICKS.defaultBlockState(); default -> Blocks.SMOOTH_STONE.defaultBlockState(); };
		BlockState rail = switch (style) { case NATURAL -> Blocks.SPRUCE_FENCE.defaultBlockState(); case GARDEN -> Blocks.STONE_BRICK_WALL.defaultBlockState(); default -> Blocks.ANDESITE_WALL.defaultBlockState(); };
		byte[] mk = new byte[n];
		int cells = 0, bridges = 0;
		for (int i = 0; i < n; i++) {
			if (!w[i]) continue;
			int x = i % W - p.hx, z = i / W - p.hz, h = p.h2[i] >> 1;
			mk[i] = 1; cells++;
			f.build(x, L - 2, z, water);
			f.anchor(x, L - 3, z, f.pick(Role.BED, x, L - 3, z));
			if (p.path[i] != 0) {
				// a crossing: a deck at the way's own height (over the cut where the ground is higher), the water under it
				bridges++;
				if (h > L) f.build(x, L - 1, z, water);
				for (int y = L; y < h - 1; y++) f.build(x, y, z, Blueprint.AIR);
				f.build(x, h - 1, z, deck);
				for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int j = p.idx(x + dd[0], z + dd[1]), o = p.idx(x - dd[0], z - dd[1]);
					if (w[j] && p.path[j] == 0 && p.path[o] != 0) { f.build(x, h, z, rail); break; }
				}
			} else {
				f.build(x, L - 1, z, water);
				for (int y = L; y <= Math.max(L, h); y++) f.build(x, y, z, Blueprint.AIR);
				if (style != FORMAL && BlueprintKit.rnd(p.seed, x, 47, z) < (style == GARDEN ? 0.07 : 0.03)) f.build(x, L, z, Blocks.LILY_PAD.defaultBlockState());
			}
		}
		// the banks
		for (int i = 0; i < n; i++) {
			int x = i % W - p.hx, z = i / W - p.hz;
			if (w[i] || x <= -p.hx || x >= p.hx || z <= -p.hz || z >= p.hz || !beside(p, w, x, z)) continue;
			if (p.sec[i] < 0 || p.path[i] != 0 || p.wall[i] || p.blocked[i] || lotM[i] || (p.h2[i] & 1) != 0) continue;
			int h = p.h2[i] >> 1;
			mk[i] = 2;
			double r = BlueprintKit.rnd(p.seed, x, 53, z);
			switch (style) {
				case NATURAL -> {
					BlockState top = r < 0.35 ? Blocks.GRAVEL.defaultBlockState() : r < 0.6 ? Blocks.SAND.defaultBlockState() : r < 0.75 ? Blocks.COARSE_DIRT.defaultBlockState() : null;
					if (top != null) f.build(x, h - 1, z, top);
					double s = BlueprintKit.rnd(p.seed, x, 59, z);
					if (s < 0.06) f.build(x, h, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
					else if (s < 0.22 && h == L && top != null && top.is(Blocks.SAND) && besideEdge(p, w, x, z)) {
						f.build(x, L, z, Blocks.SUGAR_CANE.defaultBlockState());
						if (s < 0.14) f.build(x, L + 1, z, Blocks.SUGAR_CANE.defaultBlockState());
					}
				}
				case GARDEN -> {
					f.build(x, h - 1, z, r < 0.8 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.MOSSY_STONE_BRICKS.defaultBlockState());
					double s = BlueprintKit.rnd(p.seed, x, 59, z);
					if (s < 0.12) f.build(x, h, z, (s < 0.04 ? Blocks.POTTED_AZALEA : s < 0.08 ? Blocks.POTTED_BLUE_ORCHID : Blocks.POTTED_LILY_OF_THE_VALLEY).defaultBlockState());
				}
				default -> {
					f.build(x, h - 1, z, Blocks.POLISHED_ANDESITE.defaultBlockState());
					f.build(x, h, z, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
				}
			}
		}
		p.water = mk;
		p.streamCells = cells; p.bridges = bridges; p.streamLevel = L;
		why = "level " + L;
		return true;
	}

	/** The water columns of the streams drawn this session, by site: {level, x, z, x, z, ...} in world coordinates (for {@link #check}). */
	static final java.util.Map<String, int[]> DRAWN = new java.util.concurrent.ConcurrentHashMap<>();

	/** Why a sect drawn this session has no stream (steep land may leave no level with room), by site id. */
	public static final java.util.Map<String, String> MISSING = new java.util.concurrent.ConcurrentHashMap<>();

	static void remember(WorldData.Site s, BlueprintPlot p) {
		if (p.water == null || p.streamCells == 0) { if (p.spec.v >= 10) MISSING.put(s.id, why); return; }
		it.unimi.dsi.fastutil.ints.IntArrayList l = new it.unimi.dsi.fastutil.ints.IntArrayList();
		l.add(p.streamLevel);
		for (int i = 0; i < p.water.length; i++) if (p.water[i] == 1) { int[] w = BlueprintSect.world(s, i % p.W - p.hx, i / p.W - p.hz); l.add(w[0]); l.add(w[1]); }
		DRAWN.put(s.id, l.toIntArray());
	}

	/**
	 * A built sect's stream in the world (tests and audits): {columns looked at, still water blocks, running water
	 * blocks}. Running water in the stream means it has spread; it should be 0. Only loaded chunks are looked at.
	 */
	public static int[] check(net.minecraft.server.level.ServerLevel lv, WorldData.Site s) {
		// (the plot that is kept to be asked has no pieces on it, so the drawn stream is remembered apart)
		int[] cols = DRAWN.get(s.id);
		int[] out = new int[3];
		if (cols == null) return out;
		int level = cols[0];
		for (int k = 1; k + 1 < cols.length; k += 2) {
			int[] w = {cols[k], cols[k + 1]};
			if (lv.getChunkSource().getChunkNow(w[0] >> 4, w[1] >> 4) == null) continue;
			out[0]++;
			for (int y = s.y + level - 3; y <= s.y + level + 1; y++) {
				var fl = lv.getFluidState(new net.minecraft.core.BlockPos(w[0], y, w[1]));
				if (fl.isEmpty()) continue;
				if (fl.isSource()) out[1]++; else out[2]++;
			}
		}
		return out;
	}

	private static boolean farm(BlueprintPlot.Lot l) { String id = l.piece.id(); return id.startsWith("farm") || id.startsWith("herb") || id.startsWith("field"); }

	private static void mark(BlueprintPlot p, boolean[] ok, boolean[] w, int x, int z) { if (p.in(x, z) && ok[p.idx(x, z)]) w[p.idx(x, z)] = true; }

	private static boolean beside(BlueprintPlot p, boolean[] w, int x, int z) {
		for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (p.in(x + dx, z + dz) && w[p.idx(x + dx, z + dz)]) return true;
		return false;
	}

	/** Edge to edge with water (sugar cane needs that). */
	private static boolean besideEdge(BlueprintPlot p, boolean[] w, int x, int z) {
		for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (p.in(x + dd[0], z + dd[1]) && w[p.idx(x + dd[0], z + dd[1])] && p.path[p.idx(x + dd[0], z + dd[1])] == 0) return true;
		return false;
	}

	/**
	 * Can a column hold the stream: in the sector, level at its common height, not under a half block, clear of
	 * walls, pieces (two blocks), lamps, spurs to doors and gates (eight blocks), and with no lower ground beside it
	 * (so the water at its sides always meets firm ground).
	 */
	static boolean wet(BlueprintPlot p, int x, int z, int L, int style, boolean[] lotM) {
		if (x <= -p.hx || x >= p.hx || z <= -p.hz || z >= p.hz) return false;
		int i = p.idx(x, z), h = p.h2[i] >> 1;
		if (p.sec[i] < 0 || !tier(p.sectors.get(p.sec[i]), style) || p.wall[i] || lotM[i] || p.blocked[i] && p.path[i] == 0 && !verge(p, i) || p.path[i] == 3 || (p.h2[i] & 1) != 0 || h < L || h > L + 2) return false;
		for (BlueprintPlot.Gate g : p.gates) if (Math.abs(x - g.x()) <= g.half() + 8 && Math.abs(z - g.z()) <= g.deep() + 8) return false;
		for (int j : new int[]{i - 1, i + 1, i - p.W, i + p.W}) if (p.sec[j] < 0 || p.wall[j] || (p.h2[j] >> 1) < L) return false;
		return true;
	}

	/** A column kept clear beside a way (blocked only so no piece stands on it), not a lamp. */
	private static boolean verge(BlueprintPlot p, int i) {
		if (p.lampAt(i % p.W - p.hx, i / p.W - p.hz)) return false;
		for (int j : new int[]{i - 1, i + 1, i - p.W, i + p.W, i - p.W - 1, i - p.W + 1, i + p.W - 1, i + p.W + 1}) if (p.path[j] != 0) return true;
		return false;
	}

	/** The commonest ground height in a sector. */
	static int mode(BlueprintPlot p, BlueprintPlot.Sector q) {
		java.util.HashMap<Integer, Integer> c = new java.util.HashMap<>();
		for (int z = q.z0; z <= q.z1; z++) for (int x = q.x0; x <= q.x1; x++) if (p.sec[p.idx(x, z)] == q.id) c.merge(p.h2[p.idx(x, z)] >> 1, 1, Integer::sum);
		int best = q.level, n = -1;
		for (var e : c.entrySet()) if (e.getValue() > n) { n = e.getValue(); best = e.getKey(); }
		return best;
	}

	private static int d2(int[] a, int[] b) { int dx = a[0] - b[0], dz = a[1] - b[1]; return dx * dx + dz * dz; }

	/** Smooth noise in 0..1 on a grid of the given size. */
	static double noise(long seed, int x, int z, int grid) {
		int gx = Math.floorDiv(x, grid), gz = Math.floorDiv(z, grid);
		double fx = (x - gx * grid) / (double) grid, fz = (z - gz * grid) / (double) grid;
		fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
		double a = BlueprintKit.rnd(seed, gx, 61, gz), b = BlueprintKit.rnd(seed, gx + 1, 61, gz), c = BlueprintKit.rnd(seed, gx, 61, gz + 1), d = BlueprintKit.rnd(seed, gx + 1, 61, gz + 1);
		return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
	}

	/** The cheapest ways from a over columns that can hold water (to b, or everywhere if b is null); prev[i] leads back to a (prev[a] = a), -1 where none reaches. */
	private static int[] dijkstra(BlueprintPlot p, boolean[] ok, boolean[] nearFarm, int[] a, int[] b, int style, int L) {
		int W = p.W, n = W * p.D, from = p.idx(a[0], a[1]), to = b == null ? -1 : p.idx(b[0], b[1]);
		double[] dist = new double[n];
		Arrays.fill(dist, Double.MAX_VALUE);
		int[] prev = new int[n];
		Arrays.fill(prev, -1);
		dist[from] = 0; prev[from] = from;
		PriorityQueue<double[]> pq = new PriorityQueue<>((u, v) -> Double.compare(u[0], v[0]));
		pq.add(new double[]{0, from});
		int[][] steps = style == FORMAL ? new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}} : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
		double wiggle = style == NATURAL ? 6 : style == GARDEN ? 3 : 0;
		while (!pq.isEmpty()) {
			double[] top = pq.poll();
			int i = (int) top[1];
			if (top[0] > dist[i]) continue;
			if (i == to) return prev;
			int x = i % W - p.hx, z = i / W - p.hz;
			for (int[] s : steps) {
				int nx = x + s[0], nz = z + s[1];
				if (!p.in(nx, nz)) continue;
				int j = p.idx(nx, nz);
				if (!ok[j]) continue;
				double c = (s[0] != 0 && s[1] != 0 ? 1.414 : 1) * (1 + wiggle * noise(p.seed, nx, nz, 9)) * (nearFarm[j] ? 0.6 : 1) + (p.path[j] != 0 ? 3 : p.blocked[j] ? 2 : 0) + 1.5 * ((p.h2[j] >> 1) - L);
				// a formal channel keeps straight: a turn costs more
				if (style == FORMAL && prev[i] != i) { int pi = prev[i]; if ((i - pi) != (j - i)) c += 3; }
				if (dist[i] + c < dist[j]) { dist[j] = dist[i] + c; prev[j] = i; pq.add(new double[]{dist[j], j}); }
			}
		}
		return prev;
	}
}
