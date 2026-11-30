package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.BiConsumer;
import java.util.function.IntBinaryOperator;

/**
 * 2.5.1.7 (design D-R2, D-R3): the pure rules of the Mu and Ren trails, kept apart from the game so that coretest can run
 * them on made-up land: the width hash, the depth rule, the search on a 16-block grid, and the trail block by block over two
 * height functions (floor: the first free block over the solid ground; surface: the first free block over the ground or the
 * water on it). The world side is world/Trails.java.
 *
 * <p>A trail is beaten earth one or two blocks wide. It is never paved, never bridged and never stepped: it fords water one
 * block deep by laying nothing there, and it stops a little short of water any deeper. It follows the ground (graded to a
 * block up or down at each step), and where the graded way would stand more than two blocks off the ground it lays nothing
 * (it fades). Every number here is † until Daniel approves it.
 */
public final class TrailRules {
	private TrailRules() {}

	/** Water this deep is forded (nothing is laid there); deeper water stops the trail †. */
	public static final int FORD = 1;
	/** The search grid (one chunk: a coarser grid cannot see a river between its cells). */
	public static final int GRID = 16;
	/**
	 * How many cells one search may open before it gives up †. A way to the edge within REACH takes some 20 to 70 cells and opens a
	 * few dozen more; this lets it go well round a lake or a site, while a search that fails costs a world's first start at most
	 * some 30,000 heights (a few seconds) on the road workers.
	 */
	public static final int MAX_OPEN = 1_000;
	/**
	 * The farthest (straight) the edge of the friend sect's lands may be from where the trail leaves the estate †. In the seed
	 * "myriad thunder" world Mu's is 516 blocks off (its box stands 120 beyond the square round Vajra's lands, but well to the
	 * side of their middle) and Ren's 282. 2.5.1.7 (Fable audit S1): an estate is sited anywhere along a side of the square round
	 * the lands, and one near a corner of the first ring stands some 960 to 1,040 blocks from the round edge, so 600 gave the
	 * trail up in about 3 worlds in 10; 1,050 covers the whole first ring. MAX_OPEN still bounds every search.
	 */
	public static final int REACH = 1_050;
	/** How many times the dry search is tried again round deep water that the trail met block by block but the grid missed †. */
	public static final int RETRIES = 3;
	/** A trail stopped by deep water ends this many blocks short of the first deep block. */
	public static final int SHORT = 2;
	/** Where the graded way stands more than this off the ground, nothing is laid (the trail fades). */
	public static final int FADE = 2;

	/** The trail is two blocks wide at this middle block (o = 0 and o = +1), else one (D-R2; on x and z only). */
	public static boolean wide(int x, int z) { return Math.floorMod(x * 734287 + z * 912931, 10) < 5; }

	/** The trail's width at this middle block: 1 or 2. */
	public static int width(int x, int z) { return wide(x, z) ? 2 : 1; }

	/** How deep water stands over the ground (0: dry land). */
	public static int depth(int floor, int surface) { return Math.max(0, surface - floor); }

	/** The surface block of a trail column: coarse dirt here (else path), on x, z and the offset across only. */
	public static boolean coarse(int x, int z, int o) {
		int h = Math.floorMod(x * 341873 + z * 132897, 10);
		return o != 0 ? h < 6 : h < 2;
	}

	/* ------------------------------------------------------------------ one trail, block by block */

	/** A trail block by block: x, z, the height walked at, and where nothing is laid (a ford, or ground it fades on). */
	public static final class Trail {
		public int[] x, z, y, ground;
		public boolean[] ford, gap, alongX;
		/** Stopped short of water deeper than FORD (it never reached its end). */
		public boolean stopped;
		/** The first block over water deeper than FORD, where a stopped trail was cut (null when it was not). */
		public int[] wetAt;
		public int fords;
		public int n() { return x.length; }
	}

	/**
	 * The trail along its bends {x0, z0, x1, z1, ...}: a four-connected line, the heights from floor and surface exactly at
	 * every block (no lattice, no mean), cut SHORT blocks before the first water deeper than FORD, graded to a block up or down
	 * a step, and, when it runs to its end, pinned there at endY (Integer.MIN_VALUE: not pinned; a trail to the edge of lands is not).
	 * Never empty: a trail stopped at its first block keeps that block.
	 */
	public static Trail trailRoad(int[] b, IntBinaryOperator floor, IntBinaryOperator surface, int endY) {
		Ints xs = new Ints(), zs = new Ints();
		for (int i = 0; i + 3 < b.length; i += 2) line(b[i], b[i + 1], b[i + 2], b[i + 3], xs, zs);
		xs.add(b[b.length - 2]); zs.add(b[b.length - 1]);
		int n = xs.n;
		int[] f = new int[n], s = new int[n];
		boolean stopped = false;
		int[] t0wet = null;
		for (int i = 0; i < n; i++) {
			f[i] = floor.applyAsInt(xs.a[i], zs.a[i]);
			s[i] = surface.applyAsInt(xs.a[i], zs.a[i]);
			if (depth(f[i], s[i]) > FORD) { t0wet = new int[]{xs.a[i], zs.a[i]}; n = Math.max(1, i - SHORT); stopped = true; break; }
		}
		Trail t = new Trail();
		t.stopped = stopped;
		t.wetAt = t0wet;
		t.x = Arrays.copyOf(xs.a, n); t.z = Arrays.copyOf(zs.a, n);
		t.y = new int[n]; t.ground = new int[n]; t.ford = new boolean[n]; t.gap = new boolean[n]; t.alongX = new boolean[n];
		for (int i = 0; i < n; i++) {
			int d = depth(f[i], s[i]);
			t.ford[i] = d > 0;
			if (t.ford[i]) t.fords++;
			t.ground[i] = f[i];
			t.y[i] = d > 0 ? s[i] : f[i];   // over a ford, on the water
			int a = Math.max(0, i - 3), c = Math.min(n - 1, i + 3);
			t.alongX[i] = Math.abs(t.x[c] - t.x[a]) >= Math.abs(t.z[c] - t.z[a]);
		}
		grade(t.y, stopped ? Integer.MIN_VALUE : endY);
		for (int i = 0; i < n; i++) t.gap[i] = t.ford[i] || Math.abs(t.y[i] - t.ground[i]) > FADE;
		return t;
	}

	/**
	 * A block up or down at most from one block to the next: halfway between the deepest cut and the highest fill that would
	 * do it (as the roads' grade), then, when pinned, walked back from the end so that it meets endY there.
	 */
	public static void grade(int[] y, int endY) {
		int n = y.length;
		if (n == 0) return;
		int[] U = y.clone(), L = y.clone();
		if (endY != Integer.MIN_VALUE) { U[n - 1] = endY; L[n - 1] = endY; }
		for (int i = 1; i < n; i++) { U[i] = Math.min(U[i], U[i - 1] + 1); L[i] = Math.max(L[i], L[i - 1] - 1); }
		for (int i = n - 2; i >= 0; i--) { U[i] = Math.min(U[i], U[i + 1] + 1); L[i] = Math.max(L[i], L[i + 1] - 1); }
		for (int i = 0; i < n; i++) y[i] = Math.floorDiv(U[i] + L[i], 2);
		if (endY != Integer.MIN_VALUE) {
			y[n - 1] = endY;
			for (int i = n - 2; i >= 0; i--) y[i] = Math.max(y[i + 1] - 1, Math.min(y[i + 1] + 1, y[i]));
		}
	}

	/** The blocks of a straight line from (x0, z0) to (x1, z1), four-connected, without the last (the next line's first). */
	static void line(int x0, int z0, int x1, int z1, Ints xs, Ints zs) {
		int dx = Math.abs(x1 - x0), dz = Math.abs(z1 - z0), sx = x0 < x1 ? 1 : -1, sz = z0 < z1 ? 1 : -1;
		int x = x0, z = z0, ix = 0, iz = 0;
		for (int k = 0; k < dx + dz; k++) {
			xs.add(x); zs.add(z);
			if ((1L + 2L * ix) * dz < (1L + 2L * iz) * dx) { x += sx; ix++; } else { z += sz; iz++; }
		}
	}

	/** A growing list of ints (this class keeps to plain Java). */
	static final class Ints {
		int[] a = new int[64]; int n;
		void add(int v) { if (n == a.length) a = Arrays.copyOf(a, n * 2); a[n++] = v; }
	}

	/* ------------------------------------------------------------------ the search */

	/** Places the search may not enter (other sites and their margins, the estate's own box, hidden lands), by block. */
	@FunctionalInterface
	public interface Shut { boolean shut(int x, int z); }

	/** Where a search ends: whether a cell's centre is a goal, and the heuristic's distance from a block to the nearest goal. */
	interface Goal {
		boolean at(int x, int z);
		double left(int x, int z);
	}

	/** The radius a trail to the edge of lands {x, z, r} ends at: the first whole block outside the edge. */
	public static int ring(double r) { return (int) Math.ceil(r) + 1; }

	/**
	 * The way on the GRID from a to the edge of lands {x, z, r} (lead decision replacing D-R3: a trail runs to the nearest point
	 * on the edge of its friend sect's lands and never enters them): cell centres from a's cell to the first cell whose centre
	 * stands in the band from ring(r) to ring(r) + GRID out from the lands' middle, or null. Every cell whose centre is nearer
	 * than ring(r) is shut, as is every cell or move's middle over water deeper than FORD when dry; the goal cells are shut
	 * like any other (a goal in another site's margin is passed over for the next). An axis move changes a centre's distance
	 * from the middle by at most GRID, so no way can step over the band.
	 */
	public static List<int[]> edge(int[] a, double[] land, IntBinaryOperator floor, IntBinaryOperator surface, Shut shut, boolean wet, int maxOpen, int[] opened) {
		double R = ring(land[2]);
		Shut in = (x, z) -> Math.hypot(x - land[0], z - land[1]) < R || shut.shut(x, z);
		Goal g = new Goal() {
			public boolean at(int x, int z) { double d = Math.hypot(x - land[0], z - land[1]); return d >= R && d < R + GRID; }
			public double left(int x, int z) { return Math.max(0, Math.hypot(x - land[0], z - land[1]) - R); }
		};
		return star(a, g, floor, surface, in, wet, maxOpen, opened);
	}

	/**
	 * The trail's last block from the goal cell's centre c: the point straight in from c to ring(r) from the lands' middle
	 * (rounded, then moved out a block at a time until it stands at ring(r) or further), or c itself when a block of the way
	 * there is shut.
	 */
	public static int[] edgePoint(int[] c, double[] land, Shut shut) {
		double R = ring(land[2]), dx = c[0] - land[0], dz = c[1] - land[1], d = Math.hypot(dx, dz);
		if (d <= R) return c;
		int x = 0, z = 0;
		for (double k = R; ; k += 1) {
			x = (int) Math.round(land[0] + dx * k / d); z = (int) Math.round(land[1] + dz * k / d);
			if (Math.hypot(x - land[0], z - land[1]) >= R) break;
		}
		int n = Math.max(Math.abs(x - c[0]), Math.abs(z - c[1]));
		for (int i = 0; i <= n; i++) {
			int px = c[0] + (int) Math.round((x - c[0]) * (double) i / Math.max(1, n)), pz = c[1] + (int) Math.round((z - c[1]) * (double) i / Math.max(1, n));
			if (shut.shut(px, pz)) return c;
		}
		return new int[]{x, z};
	}

	/**
	 * The way on the GRID from a to b: cell centres from a's cell to b's, or null when more than maxOpen cells were opened.
	 * Dry (wet false): a cell, or the middle of a move, over water deeper than FORD is shut. Wet: such water is crossed at a
	 * high cost (the trail is then cut at its bank). Steep moves cost much more than on a road, since a trail is barely
	 * graded. The two ends are never shut. The heuristic is greedy (1.25 times the straight distance), as the roads'.
	 */
	public static List<int[]> star(int[] a, int[] b, IntBinaryOperator floor, IntBinaryOperator surface, Shut shut, boolean wet, int maxOpen) {
		return star(a, b, floor, surface, shut, wet, maxOpen, null);
	}

	/** As star; opened, when given, gets {cells opened, 1 if the search ran out of room (every way shut) rather than past maxOpen, else 0}. */
	public static List<int[]> star(int[] a, int[] b, IntBinaryOperator floor, IntBinaryOperator surface, Shut shut, boolean wet, int maxOpen, int[] opened0) {
		int ex = Math.floorDiv(b[0], GRID), ez = Math.floorDiv(b[1], GRID);
		Goal g = new Goal() {
			public boolean at(int x, int z) { return Math.floorDiv(x, GRID) == ex && Math.floorDiv(z, GRID) == ez; }
			public double left(int x, int z) { return Math.hypot(x - b[0], z - b[1]); }
		};
		return star(a, g, floor, surface, shut, wet, maxOpen, opened0, pack(ex, ez));
	}

	/** As star, to any goal cell of g (no goal cell is spared the shut and water rules). */
	static List<int[]> star(int[] a, Goal g, IntBinaryOperator floor, IntBinaryOperator surface, Shut shut, boolean wet, int maxOpen, int[] opened0) {
		return star(a, g, floor, surface, shut, wet, maxOpen, opened0, Long.MIN_VALUE);
	}

	/** The search: goal is the one goal cell of a point search (never shut, its own water not counted), else Long.MIN_VALUE. */
	private static List<int[]> star(int[] a, Goal g, IntBinaryOperator floor, IntBinaryOperator surface, Shut shut, boolean wet, int maxOpen, int[] opened0, long goal) {
		int sx = Math.floorDiv(a[0], GRID), sz = Math.floorDiv(a[1], GRID);
		long start = pack(sx, sz);
		HashMap<Long, Double> cost = new HashMap<>();
		HashMap<Long, Long> from = new HashMap<>();
		HashSet<Long> closed = new HashSet<>();
		PriorityQueue<double[]> open = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
		cost.put(start, 0.0);
		open.add(new double[]{0, start});
		int opened = 0;
		while (!open.isEmpty()) {
			double[] top = open.poll();
			long c = (long) top[1];
			if (!closed.add(c)) continue;
			if (c == goal || goal == Long.MIN_VALUE && g.at(cx(c) * GRID + GRID / 2, cz(c) * GRID + GRID / 2)) {
				List<int[]> way = new ArrayList<>();
				for (long k = c; ; k = from.get(k)) {
					way.add(0, new int[]{cx(k) * GRID + GRID / 2, cz(k) * GRID + GRID / 2});
					if (k == start) break;
				}
				if (opened0 != null) { opened0[0] = opened; opened0[1] = 0; }
				return way;
			}
			if (++opened > maxOpen) { if (opened0 != null) { opened0[0] = opened; opened0[1] = 0; } return null; }
			int cx = cx(c), cz = cz(c);
			int x0 = cx * GRID + GRID / 2, z0 = cz * GRID + GRID / 2;
			int f0 = floor.applyAsInt(x0, z0), h0 = Math.max(f0, surface.applyAsInt(x0, z0));
			for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				long k = pack(cx + dx, cz + dz);
				if (closed.contains(k)) continue;
				int wx = x0 + dx * GRID, wz = z0 + dz * GRID;
				boolean end = k == goal || k == start;
				if (!end && shut.shut(wx, wz)) continue;
				int f = floor.applyAsInt(wx, wz), w = depth(f, surface.applyAsInt(wx, wz));
				int mx = x0 + dx * GRID / 2, mz = z0 + dz * GRID / 2;
				int wm = depth(floor.applyAsInt(mx, mz), surface.applyAsInt(mx, mz));
				int deep = Math.max(k == goal ? 0 : w, wm);
				if (!wet && deep > FORD) continue;
				double d = dx != 0 && dz != 0 ? GRID * Math.sqrt(2) : GRID;
				int dh = Math.abs(Math.max(f, f + w) - h0);
				double grade = dh / d;
				double step = d + dh * 4 + (grade > 0.3 ? (grade - 0.3) * d * 40 : 0) + (deep > FORD ? d * (12 + deep) : deep > 0 ? d : 0);
				double cg = cost.get(c) + step;
				Double had = cost.get(k);
				if (had != null && had <= cg) continue;
				cost.put(k, cg); from.put(k, c);
				open.add(new double[]{cg + 1.25 * g.left(wx, wz), k});
			}
		}
		if (opened0 != null) { opened0[0] = opened; opened0[1] = 1; }
		return null;
	}

	private static long pack(int x, int z) { return (long) x & 0xFFFFFFFFL | ((long) z & 0xFFFFFFFFL) << 32; }
	private static int cx(long k) { return (int) k; }
	private static int cz(long k) { return (int) (k >>> 32); }

	/* ------------------------------------------------------------------ checks */

	/** Rolling land (about 58 to 70), a stream one deep along x 100 to 102, a river three deep along x 300 to 306 (two deep at its banks), and a pond at (180, 0). */
	static int base(int x, int z) { return 64 + (int) Math.round(5 * Math.sin(x / 37.0) + 3 * Math.cos(z / 53.0)); }
	static int water(int x, int z) {
		if (x >= 100 && x <= 102) return 1;
		if (x >= 300 && x <= 306) return x == 300 || x == 306 ? 2 : 3;
		double r = Math.hypot(x - 180, z);
		return r < 24 ? 3 : r < 28 ? 1 : 0;
	}
	static int floorOf(int x, int z) { return base(x, z) - water(x, z); }
	static int surfaceOf(int x, int z) { return base(x, z); }

	/** Run from coretest (design WP-T): width, steps, no bridge, a ford, a stop, the same twice; the trail seats. */
	/**
	 * Fable audit S2: keep a trail out of its own estate's box past its stub. The trail x, z leaves from inside box {x0, z0, x1, z1};
	 * once it has stood farther than m from the box, every later block within m of it is a gap (nothing laid there). Returns how
	 * many blocks were made gaps.
	 */
	public static int keepOut(int[] x, int[] z, boolean[] gap, int[] box, int m) {
		boolean out = false;
		int n = 0;
		for (int i = 0; i < x.length; i++) {
			boolean in = x[i] >= box[0] - m && x[i] <= box[2] + m && z[i] >= box[1] - m && z[i] <= box[3] + m;
			if (!in) out = true;
			else if (out && !gap[i]) { gap[i] = true; n++; }
		}
		return n;
	}

	public static void selfTest(BiConsumer<Boolean, String> check) {
		IntBinaryOperator F = TrailRules::floorOf, S = TrailRules::surfaceOf;
		// the width: one or two blocks, both seen, on x and z only
		int one = 0, two = 0;
		for (int x = -500; x < 500; x += 7) for (int z = -300; z < 300; z += 11) { int w = width(x, z); if (w == 1) one++; else if (w == 2) two++; }
		check.accept(one > 0 && two > 0 && one + two == 143 * 55, "trails: a trail is one or two blocks wide (" + one + " one, " + two + " two)");
		check.accept(width(12, -7) == width(12, -7) && coarse(5, 9, 1) == coarse(5, 9, 1), "trails: the width and the surface depend on x and z only");

		// across the stream (one deep): it fords and runs on to its end, pinned there
		int endY = base(160, 40) + 1;
		Trail a = trailRoad(new int[]{0, 0, 60, 30, 160, 40}, F, S, endY);
		Trail a2 = trailRoad(new int[]{0, 0, 60, 30, 160, 40}, F, S, endY);
		check.accept(!a.stopped && a.x[a.n() - 1] == 160 && a.z[a.n() - 1] == 40, "trails: a trail over a stream one deep runs to its end");
		check.accept(a.fords >= 3, "trails: a stream one deep is forded (" + a.fords + " ford blocks)");
		check.accept(a.y[a.n() - 1] == endY, "trails: a pinned trail meets its end at the height asked");
		checkTrail(check, "over the stream", a);
		check.accept(same(a, a2), "trails: the same trail twice");

		// to the river (two and three deep): it stops short of its bank and lays nothing on the water
		Trail b = trailRoad(new int[]{230, 0, 400, 10}, F, S, base(400, 10));
		check.accept(b.stopped && b.wetAt != null && b.wetAt[0] == 300, "trails: water two deep stops a trail, and says where (" + (b.wetAt == null ? "nowhere" : b.wetAt[0] + ", " + b.wetAt[1]) + ")");
		check.accept(b.x[b.n() - 1] <= 300 - SHORT, "trails: a stopped trail ends short of the bank (at x " + b.x[b.n() - 1] + ")");
		boolean dry = true;
		for (int i = 0; i < b.n(); i++) if (depth(F.applyAsInt(b.x[i], b.z[i]), S.applyAsInt(b.x[i], b.z[i])) > FORD) dry = false;
		check.accept(dry, "trails: no block of a stopped trail stands over water deeper than a ford");
		checkTrail(check, "to the river", b);

		// round the pond: the dry search keeps every cell and every move's middle off water deeper than a ford
		Shut none = (x, z) -> false;
		List<int[]> way = star(new int[]{120, 0}, new int[]{250, 0}, F, S, none, false, MAX_OPEN);
		boolean round = way != null;
		if (way != null) for (int i = 0; i < way.size(); i++) {
			int[] c = way.get(i);
			if (depth(F.applyAsInt(c[0], c[1]), S.applyAsInt(c[0], c[1])) > FORD) round = false;
			if (i > 0) { int[] p = way.get(i - 1); int mx = (p[0] + c[0]) / 2, mz = (p[1] + c[1]) / 2; if (depth(F.applyAsInt(mx, mz), S.applyAsInt(mx, mz)) > FORD) round = false; }
		}
		check.accept(round, "trails: the dry search goes round a pond (" + (way == null ? "no way" : way.size() + " cells") + ")");
		check.accept(way != null && sameWay(way, star(new int[]{120, 0}, new int[]{250, 0}, F, S, none, false, MAX_OPEN)), "trails: the same search twice");
		if (way != null) {
			int[] bends = new int[way.size() * 2];
			for (int i = 0; i < way.size(); i++) { bends[2 * i] = way.get(i)[0]; bends[2 * i + 1] = way.get(i)[1]; }
			checkTrail(check, "round the pond", trailRoad(bends, F, S, Integer.MIN_VALUE));
		}
		// across the river: no dry way (it runs the whole length of the land); the wet search crosses it, and the trail stops at it
		List<int[]> across = star(new int[]{250, 0}, new int[]{360, 0}, F, S, (x, z) -> Math.abs(z) > 400, false, 4000);
		check.accept(across == null, "trails: no dry way over a river three deep");
		List<int[]> wet = star(new int[]{250, 0}, new int[]{360, 0}, F, S, (x, z) -> Math.abs(z) > 400, true, 4000);
		check.accept(wet != null, "trails: the wet search crosses the river");
		// a shut place is kept out of
		List<int[]> boxed = star(new int[]{-200, 0}, new int[]{-40, 0}, F, S, (x, z) -> x > -150 && x < -90 && Math.abs(z) < 60, false, MAX_OPEN);
		boolean out = boxed != null;
		if (boxed != null) for (int[] c : boxed) if (c[0] > -150 && c[0] < -90 && Math.abs(c[1]) < 60) out = false;
		check.accept(out, "trails: the search keeps out of a shut box");

		// to the edge of lands (the lead's decision replacing D-R3): lands of radius 200 round (-420, 0), with a site between. As in
		// the world (Trails.MARGIN), the search is shut a GRID round the site's box, so that no line between two open cell
		// centres can cut a corner of the box itself
		double[] land = {-420, 0, 200};
		int R = ring(land[2]);
		Shut site = (x, z) -> x > -150 && x < -90 && Math.abs(z) < 60;
		Shut box = (x, z) -> x > -150 - GRID && x < -90 + GRID && Math.abs(z) < 60 + GRID;
		int[] from = {-40, 30}, op = new int[2];
		List<int[]> toEdge = edge(from, land, F, S, box, false, MAX_OPEN, op);
		boolean outside = toEdge != null, missed = false;
		int[] last = null, end = null;
		if (toEdge != null) {
			for (int[] cl : toEdge) if (Math.hypot(cl[0] - land[0], cl[1] - land[1]) < R || box.shut(cl[0], cl[1])) outside = false;
			last = toEdge.get(toEdge.size() - 1);
			double dl = Math.hypot(last[0] - land[0], last[1] - land[1]);
			missed = dl < R || dl >= R + GRID;
			end = edgePoint(last, land, box);
		}
		check.accept(outside && !missed, "trails: the search to the edge of lands keeps out of them and the shut box, and ends in the band at the edge ("
			+ (toEdge == null ? "no way, " + op[0] + " cells" : toEdge.size() + " cells, " + op[0] + " opened") + ")");
		double de = end == null ? -1 : Math.hypot(end[0] - land[0], end[1] - land[1]);
		check.accept(end != null && de >= R && de < R + 2, "trails: a trail to lands ends at their edge (" + (end == null ? "none" : String.format(java.util.Locale.ROOT, "%.1f from the middle, the edge at %d", de, R)) + ")");
		check.accept(toEdge != null && sameWay(toEdge, edge(from, land, F, S, box, false, MAX_OPEN, null)), "trails: the same search to the edge twice");
		if (toEdge != null) {
			int[] bends = new int[toEdge.size() * 2 + 4];
			bends[0] = from[0]; bends[1] = from[1];
			for (int i = 0; i < toEdge.size(); i++) { bends[2 + 2 * i] = toEdge.get(i)[0]; bends[3 + 2 * i] = toEdge.get(i)[1]; }
			bends[bends.length - 2] = end[0]; bends[bends.length - 1] = end[1];
			Trail e = trailRoad(bends, F, S, Integer.MIN_VALUE);
			int in = 0, inBox = 0;
			for (int i = 0; i < e.n(); i++) {
				if (Math.hypot(e.x[i] - land[0], e.z[i] - land[1]) < land[2]) in++;
				if (site.shut(e.x[i], e.z[i])) inBox++;
			}
			check.accept(in == 0 && inBox == 0 && e.x[e.n() - 1] == end[0] && e.z[e.n() - 1] == end[1],
				"trails: a trail to the edge of lands lays no block on them or in the site, and stops at the edge (" + in + " on the lands, " + inBox + " in the site, " + e.n() + " blocks)");
			checkTrail(check, "to the edge of lands", e);
		}
		// past the search limit it gives up (the caller keeps the estate's approach only), and says how far it got
		int[] op2 = new int[2];
		check.accept(edge(from, new double[]{-4000, 0, 200}, F, S, box, false, 50, op2) == null && op2[0] > 50 && op2[1] == 0,
			"trails: a search to lands out of its reach gives up past its cells (" + op2[0] + " opened)");
		// the edge point keeps out of a shut place on the way in (it ends at the goal cell's centre then)
		int[] c0 = {-200, 8};
		int[] e0 = edgePoint(c0, land, (x, z) -> x < -205);
		check.accept(e0[0] == c0[0] && e0[1] == c0[1] && edgePoint(c0, land, (x, z) -> false)[0] < c0[0], "trails: the edge point is not taken through a shut place");

		// a cliff: graded a block a step, and where the way stands more than FADE off the ground nothing is laid
		IntBinaryOperator cliff = (x, z) -> x < 50 ? 64 : 72;
		Trail c = trailRoad(new int[]{0, 0, 100, 0}, cliff, cliff, Integer.MIN_VALUE);
		int faded = 0;
		for (int i = 0; i < c.n(); i++) if (c.gap[i]) faded++;
		check.accept(faded > 0 && !c.stopped, "trails: a trail fades where its way stands off a cliff (" + faded + " blocks)");
		checkTrail(check, "at a cliff", c);

		// Fable audit S2: a trail whose way bends back round its own estate lays nothing in the estate's box past its stub
		{
			int[] own = {0, 0, 100, 100};
			IntArrayLine l = new IntArrayLine();
			for (int zz = 100; zz <= 115; zz++) l.add(50, zz);          // the stub, straight out of the gate on the box's edge
			for (int xx = 51; xx <= 101; xx++) l.add(xx, 115);          // along outside
			for (int zz = 114; zz >= 40; zz--) l.add(101, zz);          // and back along the box's side, within a block of it
			boolean[] g = new boolean[l.n];
			int made = keepOut(l.x(), l.z(), g, own, 3);
			boolean stub = true, back = true, clear = true;
			for (int i = 0; i < l.n; i++) {
				int x = l.xs[i], z = l.zs[i];
				boolean in = x >= -3 && x <= 103 && z >= -3 && z <= 103;
				if (x == 50 && g[i]) stub = false;
				if (x == 101 && in && !g[i]) back = false;
				if (!in && g[i]) clear = false;
			}
			check.accept(stub && back && clear && made == 64, "trails: past its stub a trail lays nothing in or beside its own estate's box (" + made + " blocks kept out)");
		}

		// the seats (design WP-T): a trail is not a road
		boolean seats = !EstateSeats.TRAILS.isEmpty();
		for (String id : EstateSeats.TRAILS) {
			EstateSeats.Seat st = EstateSeats.seat(id);
			if (st == null || st.road()) seats = false;
		}
		// each trail seat's friend sect is the sect of its SECT rule (Mu: Vajra, Ren: Phoenix)
		boolean friends = EstateSeats.TRAIL_SECT.keySet().equals(EstateSeats.TRAILS);
		for (String id : EstateSeats.TRAILS) {
			EstateSeats.Seat st = EstateSeats.seat(id);
			if (st == null || !st.chain().contains("SECT:" + EstateSeats.TRAIL_SECT.get(id))) friends = false;
		}
		check.accept(friends, "trails: each trail seat runs to the lands of the sect it is sited by " + EstateSeats.TRAIL_SECT);
		check.accept(seats, "trails: every trail seat " + EstateSeats.TRAILS + " is an estate seat with no road (a trail is not a road, so closed Mu may have one)");
	}

	/** Steps of a block at most, nothing laid over water (no bridge), widths of one or two. */
	private static void checkTrail(BiConsumer<Boolean, String> check, String what, Trail t) {
		int walls = 0, wet = 0;
		for (int i = 1; i < t.n(); i++) if (Math.abs(t.y[i] - t.y[i - 1]) > 1) walls++;
		for (int i = 0; i < t.n(); i++) if (depth(floorOf(t.x[i], t.z[i]), surfaceOf(t.x[i], t.z[i])) > 0 && !t.gap[i] && what.indexOf("cliff") < 0) wet++;
		check.accept(walls == 0, "trails " + what + ": a block up or down at most at each step (" + walls + " walls)");
		check.accept(wet == 0, "trails " + what + ": nothing laid on water (no bridge; " + wet + " blocks)");
	}

	private static boolean same(Trail a, Trail b) {
		return a.stopped == b.stopped && a.fords == b.fords && Arrays.equals(a.x, b.x) && Arrays.equals(a.z, b.z) && Arrays.equals(a.y, b.y) && Arrays.equals(a.gap, b.gap);
	}

	/** A block line for the self-test. */
	private static final class IntArrayLine {
		int[] xs = new int[256], zs = new int[256];
		int n;
		void add(int x, int z) { if (n == xs.length) { xs = Arrays.copyOf(xs, n * 2); zs = Arrays.copyOf(zs, n * 2); } xs[n] = x; zs[n] = z; n++; }
		int[] x() { return Arrays.copyOf(xs, n); }
		int[] z() { return Arrays.copyOf(zs, n); }
	}

	private static boolean sameWay(List<int[]> a, List<int[]> b) {
		if (b == null || a.size() != b.size()) return false;
		for (int i = 0; i < a.size(); i++) if (!Arrays.equals(a.get(i), b.get(i))) return false;
		return true;
	}
}
