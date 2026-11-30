package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.EstateSeats;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 2.4.26: the great roads of a new world (Daniel 2026-11-19: "more major paths and bridges ... traversing the world is
 * going to get harder"). Once the sects of a world made from 2.4.23 on are sited and surveyed, the open sects and the
 * towns are joined by roads: a spanning tree of the nearest pairs, and a few more where the tree would send a
 * traveller far round. Each road is found off the server thread on a 32-block grid of the generator's heights (it
 * keeps out of other sites, out of deep water and off steep ground where it can), smoothed into a curve and kept with
 * the world as its bends. It leaves a sect by the main gate's road and a town by the gate that faces its way.
 *
 * <p>The road is laid on the land in the world as each chunk is first seen near a player, once (WorldData keeps the
 * chunks done, and laying is the same each time, so a chunk laid twice after a crash is unharmed): three blocks wide,
 * of path on grass, of cobbles on rock and of sandstone on sand, levelled a little, with the ground cleared above it
 * and the trunks of trees in its way felled. Over water it is a spruce bridge with rails, on posts to the bed.
 * Nothing is laid inside a site (sects and towns build their own ground). Old worlds have no roads.
 */
public final class Roads {
	private Roads() {}

	/** The routing grid, and how far a road may be found round before it is given up. */
	static final int G = 48, MAX_OPEN = 40_000, LATTICE = 8;
	/** Water deeper than this is not crossed (the open sea); and a road is not laid inside a site or so near one. */
	static final int DEEP = 10, KEEP_OFF = 2;

	/* ------------------------------------------------------------------ the plan, as laid out in memory */

	/** One road, a block at a time: x, z, the height a traveller walks at, and whether it is a bridge there. */
	static final class Road {
		int[] x, z, y; boolean[] bridge; boolean[] alongX;
		/** The sites the road leaves from and goes to (indices into the plan's boxes, -1 none): inside them it is laid only on its way out of the gate. */
		int a = -1, b = -1;
		/** 2.5.1.7 (design D-R2): an estate's beaten-earth trail (Trails), never a road; gap: where nothing of it is laid (a ford, or ground it fades on); stopped short of deep water. */
		boolean trail, stopped; boolean[] gap; int[] ground; int fords;
		int n() { return x.length; }
	}

	static final class Plan {
		final List<Road> roads = new ArrayList<>();
		final Long2ObjectOpenHashMap<LongArrayList> chunks = new Long2ObjectOpenHashMap<>();   // chunk: refs (road << 32 | point)
		int[][] boxes = new int[0][];
		int blocks, bridgeBlocks, bridges, longest;
		/** 2.5.1.7 (D-R5): how many of the roads are estate trails (the last ones, after every great road and spur); 0 in every older world. */
		int trails;
		/** 2.5.1.7: the trails' tally for the log and the audit, null while no trail is wanted. */
		Trails.Tally trailTally;
	}

	static volatile Plan PLAN;
	static volatile boolean busy;
	static LongOpenHashSet done;
	static long waitFrom = -1;

	/** Roads are found and drawn three at a time (the generator's noise is safe to ask from many threads). */
	private static final ExecutorService WORKERS = Executors.newFixedThreadPool(3, r -> {
		Thread t = new Thread(r, "Myriad Thunder road worker");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	static final java.util.concurrent.atomic.AtomicInteger ASKED = new java.util.concurrent.atomic.AtomicInteger();

	/** Run jobs on the workers and wait for them all, in order. */
	static <T> List<T> all(List<java.util.concurrent.Callable<T>> jobs) throws Exception {
		List<java.util.concurrent.Future<T>> fs = WORKERS.invokeAll(jobs);
		List<T> out = new ArrayList<>();
		for (var f : fs) out.add(f.get());
		return out;
	}

	private static final ExecutorService PLANNER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Myriad Thunder roads");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	public static void clear() { PLAN = null; busy = false; done = null; waitFrom = -1; }

	/** The roads of a new world are still being found (the audit waits for them). */
	public static boolean pending(MinecraftServer server) {
		WorldData d = WorldData.peek();
		return PLAN == null && d != null && (busy || d.roads == null && Landforms.newLand(server.overworld().getChunkSource().getGenerator()));
	}

	/** The plan is to hand (the tests). */
	public static boolean ready() { return PLAN != null; }

	/* ------------------------------------------------------------------ each tick */

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 5 != 3) return;
		ServerLevel lv = server.overworld();
		WorldData d = WorldData.get(server);
		if (d == null || !d.placed) return;
		if (PLAN == null) {
			if (busy) return;
			if (d.roads == null) {
				if (!Landforms.newLand(lv.getChunkSource().getGenerator())) return;   // an old world: no roads, ever
				if (!surveyed(d) && (waitFrom < 0 ? (waitFrom = server.getTickCount()) >= 0 : server.getTickCount() - waitFrom < 20 * 180)) return;
				start(server, lv, d, null);
			} else start(server, lv, d, new ArrayList<>(d.roads));
			return;
		}
		if (done == null) done = new LongOpenHashSet(d.roadDone);
		lay(server, lv, d);
	}

	/** Every open sect's land surveyed (its plot can be drawn, so its main gate is known). */
	private static boolean surveyed(WorldData d) {
		for (WorldData.Site s : d.sites) if (open(s) && Sites.forPlot(s) && s.relief == null) return false;
		return true;
	}

	private static boolean open(WorldData.Site s) {
		if (!"sect".equals(s.kind) || s.sect == null) return false;
		Data.Sect S = Data.sect(s.sect);
		return S != null && !S.hidden();
	}

	/** Find the roads (bends == null) or read them back from the world's bends, off the server thread. */
	private static void start(MinecraftServer server, ServerLevel lv, WorldData d, List<int[]> bends) {
		busy = true;
		List<WorldData.Site> nodes = new ArrayList<>();
		for (WorldData.Site s : d.sites) if (open(s) || "capital".equals(s.kind) || "city".equals(s.kind)) nodes.add(s);
		List<int[]> boxes = new ArrayList<>();
		for (WorldData.Site s : d.sites) boxes.add(new int[]{s.x0, s.z0, s.x1, s.z1});
		// 2.5.1.6: the family estates (none in a world sited before 2.5.1.6) are no nodes; each that wants a road has a spur to its town
		Spurs sp = Spurs.of(d, bends == null);
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		int sea = lv.getSeaLevel();
		// 2.5.1.2 (Fable 81 A): in a world sited by 2.5.1.2 no great road crosses a hidden sect's lands (its market town is a
		// road's end, the sect is not), and a road keeps a whole grid cell clear of every other site's box
		Bar bar = new Bar(d.seatsV >= 2 ? hiddenLands(lv) : new double[0][], d.seatsV >= 2 ? G : G / 2);
		// 2.5.1.7 (D-R4): a seatsV 4 world's estate trails are found on the roads' first routing, else read back from the world
		List<int[]> savedTrails = d.trails == null ? null : new ArrayList<>(d.trails);
		double[][] trailLands = sp.trails.isEmpty() ? null : Trails.lands(lv, d, sp);   // the friend sects' lands, read here on the server thread
		PLANNER.execute(() -> {
			long t0 = System.nanoTime();
			ASKED.set(0);
			java.util.function.Supplier<Heights> h = () -> new Heights(gen, rs, lv, sea);
			List<int[]> found = bends;
			int[] tally = {0, 0};
			try {
				if (found == null) found = route(h, nodes, boxes.toArray(new int[0][]), tally, bar, sp.pairs);
				Plan p = lay(h, found, boxes.toArray(new int[0][]));
				// 2.5.1.7 (D-R4, and the lead's decision replacing D-R3): the trails after every great road and spur, so no road's ref or saved index moves
				List<int[]> trails = sp.trails.isEmpty() ? null : Trails.plan(h, p, sp, boxes.toArray(new int[0][]), bar, trailLands, bends == null, savedTrails);
				sp.count(p);
				Trails.Tally tt = p.trailTally;
				long ms = (System.nanoTime() - t0) / 1_000_000L - (tt == null ? 0 : tt.ms);
				int asked = ASKED.get() - (tt == null ? 0 : tt.asked);
				List<int[]> keep = found;
				server.execute(() -> {
					if (WorldData.peek() != d) return;
					if (d.roads == null) { d.roads = keep; d.touch(); }
					// D-R4: written once, only in a seatsV 4 world and only when a trail was found (an older world never gains "trails")
					if (bends == null && d.trails == null && d.seatsV >= HouseSeats.TREES && trails != null && !trails.isEmpty()) { d.trails = trails; d.touch(); }
					PLAN = p; busy = false;
					MyriadThunder.LOGGER.info("{} {} roads between {} places: {} blocks, {} bridges ({} blocks, the longest {}), in {} ms ({} heights asked){}",
						bends == null ? "Found" : "Read back", p.roads.size() - p.trails, nodes.size(), p.blocks, p.bridges, p.bridgeBlocks, p.longest, ms, asked,
						(bends == null ? ", " + tally[0] + " pairs found and " + tally[1] + " given up" : "") + sp.note() + (p.trails > 0 ? Trails.note(p) : ""));
					int[] wl = walls();
					if (SectAudit.ON) MyriadThunder.LOGGER.info("[audit] roads: {} roads, {} blocks, {} bridges, longest bridge {}, {} given up, {} ms, {} walls, {} steep steps", p.roads.size() - p.trails, p.blocks, p.bridges, p.longest, tally[1], ms, wl[0], wl[1]);
					if (SectAudit.ON && !sp.estates.isEmpty()) MyriadThunder.LOGGER.info("[audit] estate roads: {}", sp.audit());
					if (SectAudit.ON && !sp.estates.isEmpty()) MyriadThunder.LOGGER.info("{}", Trails.audit(p, sp));
				});
			} catch (Throwable e) {
				MyriadThunder.LOGGER.error("Could not find the world's roads", e);
				server.execute(() -> { PLAN = new Plan(); busy = false; });   // nothing saved: found again on the next start
			}
		});
	}

	/* ------------------------------------------------------------------ heights, from the generator (no chunk made) */

	static final class Heights {
		final ChunkGenerator gen; final RandomState rs; final net.minecraft.world.level.LevelHeightAccessor lv; final int sea;
		final Long2IntOpenHashMap floor = new Long2IntOpenHashMap(), surface = new Long2IntOpenHashMap();
		Heights(ChunkGenerator gen, RandomState rs, net.minecraft.world.level.LevelHeightAccessor lv, int sea) { this.gen = gen; this.rs = rs; this.lv = lv; this.sea = sea; floor.defaultReturnValue(Integer.MIN_VALUE); surface.defaultReturnValue(Integer.MIN_VALUE); }
		/** The first free block over the solid ground. */
		int floor(int x, int z) {
			long k = ChunkPos.pack(x, z);
			int v = floor.get(k);
			if (v == Integer.MIN_VALUE) { v = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs); floor.put(k, v); ASKED.incrementAndGet(); }
			return v;
		}
		/** The first free block over the ground or the water on it. */
		int surface(int x, int z) {
			long k = ChunkPos.pack(x, z);
			int v = surface.get(k);
			if (v == Integer.MIN_VALUE) { v = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, lv, rs); surface.put(k, v); ASKED.incrementAndGet(); }
			return v;
		}
		/** How deep the sea or a river stands over a place (lakes above the sea are found when the road is laid). */
		int water(int x, int z) { int f = floor(x, z); return f < sea ? sea - f : 0; }
		/** The ground's height between the lattice's corners. */
		double floorAt(int x, int z) {
			int x0 = Math.floorDiv(x, LATTICE) * LATTICE, z0 = Math.floorDiv(z, LATTICE) * LATTICE;
			double fx = (x - x0) / (double) LATTICE, fz = (z - z0) / (double) LATTICE;
			double a = floor(x0, z0), b = floor(x0 + LATTICE, z0), c = floor(x0, z0 + LATTICE), e = floor(x0 + LATTICE, z0 + LATTICE);
			return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + e * fx) * fz;
		}
	}

	/* ------------------------------------------------------------------ which places are joined, and the way between */

	/** The roads' bends, each as {x0, z0, x1, z1, ...}: a spanning tree of the places, and the shortcuts it lacks. */
	/** What a road keeps out of besides the sites' boxes: circles {x, z, r} (hidden sects' lands) and the margin round a box. */
	record Bar(double[][] lands, int margin) {
		static final Bar OLD = new Bar(new double[0][], G / 2);
		boolean barred(int x, int z) {
			for (double[] l : lands) if (Math.hypot(x - l[0], z - l[1]) < l[2] + G / 2.0) return true;
			return false;
		}
	}

	/** The hidden sects' lands as circles {x, z, reach}: no road is laid over them. */
	static double[][] hiddenLands(ServerLevel lv) {
		List<double[]> out = new ArrayList<>();
		if (!Landforms.sectLands(lv.getChunkSource().getGenerator())) return new double[0][];
		for (com.myriadthunder.core.SectLand.Land l : SectLandFunction.lands(lv)) {
			if (l.sect() == null || l.reach() <= 0) continue;
			Data.Sect S = Data.sect(l.sect());
			if (S != null && S.hidden()) out.add(new double[]{l.x(), l.z(), l.reach()});
		}
		return out.toArray(new double[0][]);
	}

	/**
	 * 2.5.1.6 (the estates design, section 7): the family estates' spurs. Every open or guarded estate anchored to a town
	 * (spec.road) wants one, from the edge of its ground to the gate of its town that faces it. The pairs are routed only on a
	 * world's first start (bends == null); a later start reads the spurs back with the great roads. After the laying, count
	 * what was laid and where every road runs against every estate's box, for the log and the audit (design 7.4). A world
	 * with no estate (every world sited before 2.5.1.6) has nothing here, and nothing of it runs.
	 */
	static final class Spurs {
		/** (estate, its town) for each spur to be found, in the order of the sites. */
		final List<WorldData.Site[]> pairs = new ArrayList<>();
		/** Every estate, and its index in the plan's boxes (the sites' order). */
		final List<WorldData.Site> estates = new ArrayList<>();
		final it.unimi.dsi.fastutil.ints.IntArrayList at = new it.unimi.dsi.fastutil.ints.IntArrayList();
		/** 2.5.1.7 (D-R1): the estates that want a trail (Mu and Ren in a seatsV 4 world; none in any older world), in the sites' order. */
		final List<WorldData.Site> trails = new ArrayList<>();
		/** Spurs wanted; laid (a road from an estate's road end); road points in a foreign estate's box, in a spur's own ground; roads crossing one. */
		int wanted, laid, inside, own, crossing;

		/** Taken on the server thread from the world's sites; routing: find the spurs (else they are read back). */
		static Spurs of(WorldData d, boolean routing) {
			Spurs sp = new Spurs();
			for (int k = 0; k < d.sites.size(); k++) {
				WorldData.Site s = d.sites.get(k);
				if (s.estate == null) continue;
				sp.estates.add(s);
				sp.at.add(k);
				if (d.seatsV >= HouseSeats.TREES && EstateSeats.TRAILS.contains(s.estate.seat)) sp.trails.add(s);
				if (!s.estate.road) continue;
				sp.wanted++;
				WorldData.Site t = d.site(s.estate.anchor);
				if (t == null) MyriadThunder.LOGGER.warn("{}'s town {} is not in the world: the estate has no road", s.id, s.estate.anchor);
				else if (routing) sp.pairs.add(new WorldData.Site[]{s, t});
			}
			return sp;
		}

		/** Count the spurs laid and every road's points (every fourth block and the last) inside an estate, off the server thread. */
		void count(Plan p) {
			if (estates.isEmpty()) return;
			int shown = 0;
			for (int ri = 0; ri < p.roads.size(); ri++) {
				Road r = p.roads.get(ri);
				if (r.trail) continue;   // 2.5.1.7 (D-R5): a trail is no road; Trails counts its own
				int mine = -1;   // the estate this road leaves (a spur), an index into estates
				for (int j = 0; j < estates.size(); j++) if (at.getInt(j) == r.a || at.getInt(j) == r.b) mine = j;
				if (mine >= 0) {
					WorldData.Site s = estates.get(mine);
					int[] e = Estates.roadEnd(s);
					if (s.estate.road && r.x[0] == e[0] && r.z[0] == e[1]) laid++;
				}
				boolean crosses = false;
				for (int i = 0; i < r.n(); i++) {
					if (i % 4 != 0 && i != r.n() - 1) continue;
					int x = r.x[i], z = r.z[i];
					for (int j = 0; j < estates.size(); j++) {
						WorldData.Site s = estates.get(j);
						if (j == mine) {
							// its own estate: from the edge of the ground outward only (the plan draws the approach inside)
							int G = s.estate.ground;
							if (Math.abs(x - s.x) < G && Math.abs(z - s.z) < G) own++;
						} else if (s.covers(x, z)) {
							inside++;
							crosses = true;
							if (SectAudit.ON && shown++ < 12) MyriadThunder.LOGGER.warn("[audit] estate roads: road {} runs inside {} at {}, {}", ri, s.id, x, z);
						}
					}
				}
				if (crosses) crossing++;
			}
		}

		/** The log's word on the spurs ("" in a world with no estate). */
		String note() { return estates.isEmpty() ? "" : "; " + laid + " of " + wanted + " estate spurs laid"; }

		/** The audit line (design 7.4): any count above 0 but the first two fails the release. */
		String audit() {
			return String.format(java.util.Locale.ROOT, "%d wanted, %d laid, %d given up; inside %d (road points in a foreign estate, every 4 blocks), %d in a spur's own ground past its edge; %d roads crossing an estate",
				wanted, laid, wanted - laid, inside, own, crossing);
		}
	}

	static List<int[]> route(java.util.function.Supplier<Heights> h, List<WorldData.Site> nodes, int[][] boxes, int[] tally) throws Exception { return route(h, nodes, boxes, tally, Bar.OLD); }

	static List<int[]> route(java.util.function.Supplier<Heights> h, List<WorldData.Site> nodes, int[][] boxes, int[] tally, Bar bar) throws Exception { return route(h, nodes, boxes, tally, bar, List.of()); }

	/** As route, then a spur for each pair (estate, its town) after the great roads, counted in the tally with them (2.5.1.6). */
	static List<int[]> route(java.util.function.Supplier<Heights> h, List<WorldData.Site> nodes, int[][] boxes, int[] tally, Bar bar, List<WorldData.Site[]> spurs) throws Exception {
		int n = nodes.size();
		List<int[]> out = new ArrayList<>();
		if (n < 2 && spurs.isEmpty()) return out;
		double[][] dist = new double[n][n];
		for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) dist[i][j] = Math.hypot(nodes.get(i).x - nodes.get(j).x, nodes.get(i).z - nodes.get(j).z);
		// the main gates of the sects, drawn here from their plots
		int[][] gates = new int[n][];
		for (int i = 0; i < n; i++) if (Sites.plotted(nodes.get(i))) gates[i] = sectGate(nodes.get(i));
		// Prim's tree
		List<int[]> pairs = new ArrayList<>();
		boolean[] in = new boolean[n]; if (n > 0) in[0] = true;
		for (int k = 1; k < n; k++) {
			int bi = -1, bj = -1;
			for (int i = 0; i < n; i++) if (in[i]) for (int j = 0; j < n; j++) if (!in[j] && (bi < 0 || dist[i][j] < dist[bi][bj])) { bi = i; bj = j; }
			in[bj] = true; pairs.add(new int[]{bi, bj});
		}
		// shortcuts: a pair within 3,500 blocks whose way round the tree is more than 1.7 times as far
		List<int[]> all = new ArrayList<>();
		for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) if (dist[i][j] < 3500) all.add(new int[]{i, j});
		all.sort((a, b) -> Double.compare(dist[a[0]][a[1]], dist[b[0]][b[1]]));
		int extra = 0;
		for (int[] a : all) {
			if (extra >= n / 3) break;
			if (round(pairs, dist, n, a[0], a[1]) > 1.7 * dist[a[0]][a[1]]) { pairs.add(a); extra++; }
		}
		List<java.util.concurrent.Callable<int[]>> jobs = new ArrayList<>();
		for (int[] pr : pairs) jobs.add(() -> join(h, nodes.get(pr[0]), gates[pr[0]], nodes.get(pr[1]), gates[pr[1]], boxes, bar));
		// 2.5.1.6: then each estate's spur, from the edge of its ground to its town's gate that faces it, by the same search. No
		// estate is a node, so the tree, the shortcuts and the great roads above are found as they would be without the spurs
		for (WorldData.Site[] sp : spurs) jobs.add(() -> join(h, sp[0], null, sp[1], Sites.plotted(sp[1]) ? sectGate(sp[1]) : null, boxes, bar));
		int k = 0;
		for (int[] b : all(jobs)) {
			if (b == null) tally[1]++; else { tally[0]++; out.add(b); }
			if (b == null && k >= pairs.size()) { WorldData.Site[] sp = spurs.get(k - pairs.size()); MyriadThunder.LOGGER.warn("No road was found from {} to {}: the estate keeps its approach and has no road", sp[0].id, sp[1].id); }
			k++;
		}
		return out;
	}

	/** The road from A (leaving by gate ga, or null) to B (gate gb): its bends, or null when no way is found. */
	private static int[] join(java.util.function.Supplier<Heights> h, WorldData.Site A, int[] ga, WorldData.Site B, int[] gb, int[][] boxes, Bar bar) {
		int[][] ea = end(A, ga, B), eb = end(B, gb, A);
		if (ea == null || eb == null) return null;
		Heights hh = h.get();
		List<int[]> way = astar(hh, ea[1], eb[1], boxes, A, B, bar);
		// 2.5.1.3 (review): when the bar shuts every way, try the old margin round other places with the lands still barred,
		// then the 2.5.1.1 rule, rather than leave a town without a road. Old worlds' bar is the old one: they search once.
		if (way == null && bar.margin() != G / 2) way = astar(hh, ea[1], eb[1], boxes, A, B, new Bar(bar.lands(), G / 2));
		if (way == null && bar.lands().length > 0) way = astar(hh, ea[1], eb[1], boxes, A, B, Bar.OLD);
		return way == null ? null : bends(ea, way, eb);
	}

	/** How far it is from i to j along the roads so far (straight lengths). */
	private static double round(List<int[]> pairs, double[][] dist, int n, int a, int b) {
		double[] best = new double[n];
		java.util.Arrays.fill(best, Double.MAX_VALUE);
		best[a] = 0;
		boolean[] seen = new boolean[n];
		for (int k = 0; k < n; k++) {
			int u = -1;
			for (int i = 0; i < n; i++) if (!seen[i] && best[i] < Double.MAX_VALUE && (u < 0 || best[i] < best[u])) u = i;
			if (u < 0) break;
			if (u == b) return best[u];
			seen[u] = true;
			for (int[] p : pairs) {
				int v = p[0] == u ? p[1] : p[1] == u ? p[0] : -1;
				if (v >= 0 && best[u] + dist[u][v] < best[v]) best[v] = best[u] + dist[u][v];
			}
		}
		return best[b];
	}

	/** A sect's main gate: {x, z at the end of its road, dx, dz outwards}, or null. */
	private static int[] sectGate(WorldData.Site s) {
		try {
			BlueprintPlot plot = BlueprintSect.plot(s);
			if (plot == null || plot.gates.isEmpty()) return null;
			BlueprintPlot.Gate g = plot.gates.get(0);
			if (g.from() >= 0) return null;
			int lz = g.z() + g.deep() + BlueprintPlot.RING + 1;
			int[] a = BlueprintSect.world(s, g.x(), lz), b = BlueprintSect.world(s, g.x(), lz + 1);
			return new int[]{a[0], a[1], Integer.signum(b[0] - a[0]), Integer.signum(b[1] - a[1])};
		} catch (RuntimeException e) {
			MyriadThunder.LOGGER.warn("No main gate for the road to {}", s.id, e);
			return null;
		}
	}

	/** Where a road leaves a place for another: {{the gate}, {a point outside the place's ground, straight out from it}}. */
	static int[][] end(WorldData.Site s, int[] gate, WorldData.Site to) {
		int gx, gz, dx, dz;
		if (s.estate != null) {
			// 2.5.1.6: a family estate's spur leaves where its gate's axis meets the edge of its ground (its plan draws the approach to there)
			int[] r = Estates.roadEnd(s);
			gx = r[0]; gz = r[1]; dx = r[2]; dz = r[3];
		} else if ("sect".equals(s.kind)) {
			if (gate == null) {
				// no main gate found: leave from the side of the ground that faces the other place
				int[] u = facing(s, to, false);
				dx = u[0]; dz = u[1]; gx = s.x + dx * (s.x1 - s.x0) / 2; gz = s.z + dz * (s.z1 - s.z0) / 2;
			} else { gx = gate[0]; gz = gate[1]; dx = gate[2]; dz = gate[3]; }
		} else if (TownWards.is(s)) {
			int[] g = TownWards.gate(s, to);   // 2.4.53: the gate of the town's own that faces the way
			gx = g[0]; gz = g[1]; dx = g[2]; dz = g[3];
		} else {
			int H = TownPlan.half(s);
			int[] u = facing(s, to, "capital".equals(s.kind));
			dx = u[0]; dz = u[1]; gx = s.x + dx * H; gz = s.z + dz * H;
		}
		if (dx == 0 && dz == 0) return null;
		int k = 0;
		while (k < 600 && s.covers(gx + dx * k, gz + dz * k)) k++;
		k += 12;
		return new int[][]{{gx, gz}, {gx + dx * k, gz + dz * k}};
	}

	/** The side of a place facing another: {dx, dz}, one of the four ways (the capital has no north gate). */
	private static int[] facing(WorldData.Site s, WorldData.Site to, boolean noNorth) {
		int ax = to.x - s.x, az = to.z - s.z;
		if (Math.abs(ax) >= Math.abs(az) || noNorth && az < 0) return new int[]{ax >= 0 ? 1 : -1, 0};
		return new int[]{0, az >= 0 ? 1 : -1};
	}

	/** The way on the grid from a to b: cell centres, or null. Steep ground, water and other sites cost more or are shut. */
	static List<int[]> astar(Heights h, int[] a, int[] b, int[][] boxes, WorldData.Site A, WorldData.Site B) { return astar(h, a, b, boxes, A, B, Bar.OLD); }

	static List<int[]> astar(Heights h, int[] a, int[] b, int[][] boxes, WorldData.Site A, WorldData.Site B, Bar bar) {
		int sx = Math.floorDiv(a[0], G), sz = Math.floorDiv(a[1], G), ex = Math.floorDiv(b[0], G), ez = Math.floorDiv(b[1], G);
		long start = ChunkPos.pack(sx, sz), goal = ChunkPos.pack(ex, ez);
		boolean shutS = bar.barred(sx * G + G / 2, sz * G + G / 2), shutE = bar.barred(ex * G + G / 2, ez * G + G / 2);
		// with the wider margin (2.5.1.3) the places inside either end's own box (its family zones) are no bar to its road
		boolean kin = bar.margin() != G / 2;
		it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap cost = new it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap();
		Long2ObjectOpenHashMap<Long> from = new Long2ObjectOpenHashMap<>();
		LongOpenHashSet closed = new LongOpenHashSet();
		PriorityQueue<double[]> open = new PriorityQueue<>((p, q) -> Double.compare(p[0], q[0]));
		cost.put(start, 0);
		open.add(new double[]{0, start});
		int opened = 0;
		while (!open.isEmpty()) {
			double[] top = open.poll();
			long c = (long) top[1];
			if (!closed.add(c)) continue;
			if (c == goal) {
				List<int[]> way = new ArrayList<>();
				for (Long k = c; k != null; k = from.get((long) k)) way.add(0, new int[]{ChunkPos.getX(k) * G + G / 2, ChunkPos.getZ(k) * G + G / 2});
				return way;
			}
			if (++opened > MAX_OPEN) return null;
			int cx = ChunkPos.getX(c), cz = ChunkPos.getZ(c);
			int h0 = level(h, cx, cz);
			for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				int nx = cx + dx, nz = cz + dz;
				long k = ChunkPos.pack(nx, nz);
				if (closed.contains(k)) continue;
				int wx = nx * G + G / 2, wz = nz * G + G / 2;
				// an end whose own cell lies on a hidden sect's lands (a claimed town close by them) keeps the cells round it open
				// (review, 2.5.1.3); an end outside the lands keeps the whole bar
				boolean nearEnd = shutS && Math.max(Math.abs(nx - sx), Math.abs(nz - sz)) <= 2 || shutE && Math.max(Math.abs(nx - ex), Math.abs(nz - ez)) <= 2;
				if (k != goal && k != start && (inside(boxes, wx, wz, bar.margin(), A, B, kin) || !nearEnd && bar.barred(wx, wz))) continue;
				int w = h.water(wx, wz);
				if (w > DEEP && k != goal) continue;
				double d = dx != 0 && dz != 0 ? G * Math.sqrt(2) : G;
				int dh = Math.abs(level(h, nx, nz) - h0);
				double grade = dh / d;
				double step = d + dh * 3 + (grade > 0.5 ? (grade - 0.5) * d * 30 : 0) + (w > 0 ? d * (4 + w * 0.5) : 0);
				double g = cost.get(c) + step;
				if (cost.containsKey(k) && cost.get(k) <= g) continue;
				cost.put(k, g); from.put(k, (Long) c);
				open.add(new double[]{g + 1.25 * Math.hypot(wx - b[0], wz - b[1]), k});
			}
		}
		return null;
	}

	/** The height a traveller would walk at in a grid cell (on the water, its top). */
	private static int level(Heights h, int cx, int cz) { return Math.max(h.sea, h.floor(cx * G + G / 2, cz * G + G / 2)); }

	/** Within (margin of) a site other than the road's two ends, or within an estate end's own box. */
	private static boolean inside(int[][] boxes, int x, int z, int m, WorldData.Site A, WorldData.Site B, boolean kin) {
		for (int[] b : boxes) {
			if (x < b[0] - m || x > b[2] + m || z < b[1] - m || z > b[3] + m) continue;
			boolean ownA = b[0] == A.x0 && b[1] == A.z0, ownB = b[0] == B.x0 && b[1] == B.z0;
			if (ownA || ownB) {
				// 2.5.1.6: an estate end's own box (no margin) is shut to its road, which leaves from the edge of its ground
				if (ownA && A.estate != null && in(A, x, z) || ownB && B.estate != null && in(B, x, z)) return true;
				continue;
			}
			// only the margin is waived, outside the end's own box: a road never runs over the zones themselves
			if (kin && (within(b, A) && !in(A, x, z) || within(b, B) && !in(B, x, z))) continue;
			return true;
		}
		return false;
	}

	private static boolean within(int[] b, WorldData.Site S) { return b[0] >= S.x0 && b[2] <= S.x1 && b[1] >= S.z0 && b[3] <= S.z1; }

	private static boolean in(WorldData.Site S, int x, int z) { return x >= S.x0 && x <= S.x1 && z >= S.z0 && z <= S.z1; }

	/** The road's bends: out of the first gate, along the way (smoothed into curves), and in at the other. */
	static int[] bends(int[][] ea, List<int[]> way, int[][] eb) {
		List<double[]> p = new ArrayList<>();
		p.add(new double[]{ea[1][0], ea[1][1]});
		for (int i = 1; i < way.size() - 1; i++) p.add(new double[]{way.get(i)[0], way.get(i)[1]});
		p.add(new double[]{eb[1][0], eb[1][1]});
		// drop the cells that go straight on
		List<double[]> q = new ArrayList<>();
		for (int i = 0; i < p.size(); i++) {
			if (i > 0 && i < p.size() - 1) {
				double[] u = p.get(i - 1), v = p.get(i), w = p.get(i + 1);
				if ((v[0] - u[0]) * (w[1] - v[1]) - (v[1] - u[1]) * (w[0] - v[0]) == 0) continue;
			}
			q.add(p.get(i));
		}
		// Chaikin's corners, twice, keeping the two ends
		for (int it = 0; it < 2; it++) {
			List<double[]> r = new ArrayList<>();
			r.add(q.get(0));
			for (int i = 0; i < q.size() - 1; i++) {
				double[] u = q.get(i), v = q.get(i + 1);
				if (i > 0) r.add(new double[]{u[0] * 0.75 + v[0] * 0.25, u[1] * 0.75 + v[1] * 0.25});
				if (i < q.size() - 2) r.add(new double[]{u[0] * 0.25 + v[0] * 0.75, u[1] * 0.25 + v[1] * 0.75});
			}
			r.add(q.get(q.size() - 1));
			q = r;
		}
		int[] out = new int[(q.size() + 2) * 2];
		out[0] = ea[0][0]; out[1] = ea[0][1];
		for (int i = 0; i < q.size(); i++) { out[2 + i * 2] = (int) Math.round(q.get(i)[0]); out[3 + i * 2] = (int) Math.round(q.get(i)[1]); }
		out[out.length - 2] = eb[0][0]; out[out.length - 1] = eb[0][1];
		return out;
	}

	/* ------------------------------------------------------------------ the bends, block by block */

	/** Each road block by block, its heights, its bridges, and which chunks each block touches. */
	static Plan lay(java.util.function.Supplier<Heights> hs, List<int[]> bends, int[][] boxes) throws Exception {
		Plan p = new Plan();
		p.boxes = boxes;
		List<java.util.concurrent.Callable<Road>> jobs = new ArrayList<>();
		for (int[] b : bends) jobs.add(() -> road(hs.get(), b));
		for (Road r : all(jobs)) {
			int n = r.n();
			int run = 0;
			for (int i = 0; i < n; i++) {
				if (r.bridge[i]) { if (run == 0) p.bridges++; run++; p.bridgeBlocks++; p.longest = Math.max(p.longest, run); } else run = 0;
			}
			p.blocks += n;
			r.a = box(boxes, r.x[0], r.z[0]); r.b = box(boxes, r.x[n - 1], r.z[n - 1]);
			int id = p.roads.size();
			p.roads.add(r);
			for (int i = 0; i < n; i++) {
				LongOpenHashSet cs = new LongOpenHashSet(2);
				for (int o = -2; o <= 2; o += 4) {
					int x = r.x[i] + (r.alongX[i] ? 0 : o), z = r.z[i] + (r.alongX[i] ? o : 0);
					cs.add(ChunkPos.pack(x >> 4, z >> 4));
				}
				cs.add(ChunkPos.pack(r.x[i] >> 4, r.z[i] >> 4));
				for (long c : cs) p.chunks.computeIfAbsent(c, q -> new LongArrayList()).add((long) id << 32 | i);
			}
		}
		return p;
	}

	static int box(int[][] boxes, int x, int z) {
		for (int k = 0; k < boxes.length; k++) { int[] b = boxes[k]; if (x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3]) return k; }
		return -1;
	}

	/** One road block by block from its bends: the line, the heights a traveller walks at, and its bridges. */
	static Road road(Heights h, int[] b) {
		{
			// a line four-connected, so a band three wide across it has no gaps
			it.unimi.dsi.fastutil.ints.IntArrayList xs = new it.unimi.dsi.fastutil.ints.IntArrayList(), zs = new it.unimi.dsi.fastutil.ints.IntArrayList();
			for (int i = 0; i + 3 < b.length; i += 2) line(b[i], b[i + 1], b[i + 2], b[i + 3], xs, zs);
			xs.add(b[b.length - 2]); zs.add(b[b.length - 1]);
			Road r = new Road();
			int n = xs.size();
			r.x = xs.toIntArray(); r.z = zs.toIntArray(); r.y = new int[n]; r.bridge = new boolean[n]; r.alongX = new boolean[n];
			int[] t = new int[n], w = new int[n];
			for (int i = 0; i < n; i++) {
				// the ground from the lattice, but exactly near the sea or a lake (where the bridges begin)
				double f = h.floorAt(r.x[i], r.z[i]);
				int lx = Math.round(r.x[i] / (float) LATTICE) * LATTICE, lz = Math.round(r.z[i] / (float) LATTICE) * LATTICE;
				if (f < h.sea + 1.5 || h.surface(lx, lz) > h.floor(lx, lz)) { t[i] = h.floor(r.x[i], r.z[i]); w[i] = h.surface(r.x[i], r.z[i]); }
				else { t[i] = (int) Math.round(f); w[i] = t[i]; }
				r.bridge[i] = w[i] > t[i];
				int a = Math.max(0, i - 3), c = Math.min(n - 1, i + 3);
				r.alongX[i] = Math.abs(r.x[c] - r.x[a]) >= Math.abs(r.z[c] - r.z[a]);
			}
			// land: the ground's mean over nine blocks, where it is within three of the ground; bridges a block over the water
			for (int i = 0; i < n; i++) {
				if (r.bridge[i]) { r.y[i] = w[i] + 2; continue; }
				long sum = 0; int k = 0;
				for (int j = Math.max(0, i - 4); j <= Math.min(n - 1, i + 4); j++) if (!r.bridge[j]) { sum += t[j]; k++; }
				int m = (int) Math.round((double) sum / k);
				r.y[i] = Math.abs(m - t[i]) <= 3 ? m : t[i];
			}
			// a ramp on to each bridge
			for (int i = 0; i < n; i++) if (r.bridge[i]) for (int j = Math.max(0, i - 3); j <= Math.min(n - 1, i + 3); j++)
				if (!r.bridge[j]) r.y[j] = Math.max(r.y[j], Math.min(r.y[i] - Math.abs(i - j), t[j] + 3));
			grade(r);
			return r;
		}
	}

	/**
	 * No wall on the road (Fable's audit 60 D; Daniel 2026-11-19: ramps, and stone steps on the steepest spots): at most a
	 * block up or down from one block to the next, halfway between the deepest cut and the highest fill that would do it,
	 * and never lower than a bridge's deck. Where it climbs a block at every step, the laying sets stone steps.
	 */
	static void grade(Road r) {
		int n = r.n();
		int[] U = r.y.clone(), L = r.y.clone();
		for (int i = 1; i < n; i++) { U[i] = Math.min(U[i], U[i - 1] + 1); L[i] = Math.max(L[i], L[i - 1] - 1); }
		for (int i = n - 2; i >= 0; i--) { U[i] = Math.min(U[i], U[i + 1] + 1); L[i] = Math.max(L[i], L[i + 1] - 1); }
		int[] y = new int[n];
		for (int i = 0; i < n; i++) y[i] = Math.floorDiv(U[i] + L[i], 2);
		for (int i = 0; i < n; i++) if (r.bridge[i]) y[i] = Math.max(y[i], r.y[i]);
		for (int i = 1; i < n; i++) y[i] = Math.max(y[i], y[i - 1] - 1);
		for (int i = n - 2; i >= 0; i--) y[i] = Math.max(y[i], y[i + 1] - 1);
		r.y = y;
	}

	/** The blocks of a straight line from (x0, z0) to (x1, z1), four-connected, without the last (the next line's first). */
	private static void line(int x0, int z0, int x1, int z1, it.unimi.dsi.fastutil.ints.IntArrayList xs, it.unimi.dsi.fastutil.ints.IntArrayList zs) {
		int dx = Math.abs(x1 - x0), dz = Math.abs(z1 - z0), sx = x0 < x1 ? 1 : -1, sz = z0 < z1 ? 1 : -1;
		int x = x0, z = z0, ix = 0, iz = 0;
		for (int k = 0; k < dx + dz; k++) {
			xs.add(x); zs.add(z);
			// step along whichever axis keeps the line nearest
			if ((1L + 2L * ix) * dz < (1L + 2L * iz) * dx) { x += sx; ix++; } else { z += sz; iz++; }
		}
	}

	/* ------------------------------------------------------------------ laying the road in the world */

	/** Chunks laid so far this tick are kept within a few milliseconds. */
	static final long BUDGET = 3_000_000L;
	/** A chunk players have spent more than five minutes near is lived in: the road passes it by. */
	static final long LIVED_IN = 20 * 60 * 5;

	private static void lay(MinecraftServer server, ServerLevel lv, WorldData d) {
		Plan p = PLAN;
		if (p.chunks.isEmpty()) return;
		long until = System.nanoTime() + BUDGET;
		int view = Math.min(server.getPlayerList().getViewDistance(), 12);
		for (var pl : lv.players()) {
			int px = pl.blockPosition().getX() >> 4, pz = pl.blockPosition().getZ() >> 4;
			for (int dz = -view; dz <= view; dz++) for (int dx = -view; dx <= view; dx++) {
				long c = ChunkPos.pack(px + dx, pz + dz);
				LongArrayList refs = p.chunks.get(c);
				if (refs == null || done.contains(c)) continue;
				var ch = lv.getChunkSource().getChunkNow(px + dx, pz + dz);
				if (ch == null) continue;
				// its four neighbours loaded too, or a write on the edge would load or make one on the server thread (audit 60 A)
				if (lv.getChunkSource().getChunkNow(px + dx + 1, pz + dz) == null || lv.getChunkSource().getChunkNow(px + dx - 1, pz + dz) == null
					|| lv.getChunkSource().getChunkNow(px + dx, pz + dz + 1) == null || lv.getChunkSource().getChunkNow(px + dx, pz + dz - 1) == null) continue;
				// land lived in (a world made before the roads, or a player's first minutes): passed over, never laid (audit 60 C)
				if (ch.getInhabitedTime() <= LIVED_IN) layChunk(lv, p, px + dx, pz + dz, refs);
				done.add(c); d.roadDone.add(c); d.touch();
				if (System.nanoTime() > until) return;
			}
		}
	}

	/** Which road middle lays each column of a chunk: {ref per column, offset across + 3 (0: no road)}; the nearest middle wins. */
	static Object[] claims(Plan p, int cx, int cz) {
		long[] pick = new long[256];
		int[] off = new int[256];
		LongArrayList refs = p.chunks.get(ChunkPos.pack(cx, cz));
		if (refs != null) for (int k = 0; k < refs.size(); k++) {
			long ref = refs.getLong(k);
			Road r = p.roads.get((int) (ref >>> 32));
			int i = (int) ref;
			boolean br = r.bridge[i], tr = r.trail;
			// 2.5.1.7 (D-R2): a trail's middle claims o = 0, and o = +1 where it is two wide
			for (int o = tr ? 0 : br ? -2 : -1; o <= (tr ? (com.myriadthunder.core.TrailRules.wide(r.x[i], r.z[i]) ? 1 : 0) : br ? 2 : 1); o++) {
				int x = r.x[i] + (r.alongX[i] ? 0 : o), z = r.z[i] + (r.alongX[i] ? o : 0);
				if (x >> 4 != cx || z >> 4 != cz) continue;
				int c = (x & 15) | (z & 15) << 4;
				// 2.5.1.7 (D-R3): where a trail meets a claim, a road beats a trail whatever the offsets, and two trails are decided as two
				// roads. Only a trail reaches this branch (none is in an older world's plan), so road against road is decided below as before
				if (off[c] != 0 && (tr || p.roads.get((int) (pick[c] >>> 32)).trail)) {
					boolean had = p.roads.get((int) (pick[c] >>> 32)).trail;
					if (tr && !had) continue;
					if (!tr || Math.abs(o) < Math.abs(off[c] - 3) || Math.abs(o) == Math.abs(off[c] - 3) && ref < pick[c]) { pick[c] = ref; off[c] = o + 3; }
					continue;
				}
				// between equals, the lowest ref (the same answer every time)
				if (off[c] == 0 || Math.abs(o) < Math.abs(off[c] - 3) || Math.abs(o) == Math.abs(off[c] - 3) && ref < pick[c]) { pick[c] = ref; off[c] = o + 3; }
			}
		}
		return new Object[]{pick, off};
	}

	/** Lay every road block of one chunk (writes stay inside it). Each column is laid once, from the nearest road middle. */
	static void layChunk(ServerLevel lv, Plan p, int cx, int cz, LongArrayList refs) {
		Long2ObjectOpenHashMap<Object[]> near = new Long2ObjectOpenHashMap<>();
		Object[] own = claims(p, cx, cz);
		near.put(ChunkPos.pack(cx, cz), own);
		long[] pick = (long[]) own[0];
		int[] off = (int[]) own[1];
		for (int c = 0; c < 256; c++) {
			if (off[c] == 0) continue;
			int x = cx * 16 + (c & 15), z = cz * 16 + (c >> 4), o = off[c] - 3;
			Road r = p.roads.get((int) (pick[c] >>> 32));
			int i = (int) pick[c];
			if (kept(p, x, z, r)) continue;
			if (r.trail) { if (!r.gap[i]) Trails.ground(lv, x, r.y[i], z, o); continue; }   // 2.5.1.7: beaten earth, never ground() (no planks, no cutting)
			if (!r.bridge[i]) { ground(lv, x, r.y[i], z, o, i, climb(p, near, x, r.y[i], z)); continue; }
			// a rail wherever the deck has open water beside it (no road there)
			boolean edge = false;
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = x + d[0], nz = z + d[1];
				Object[] cl = near.computeIfAbsent(ChunkPos.pack(nx >> 4, nz >> 4), k -> claims(p, nx >> 4, nz >> 4));
				int nc = (nx & 15) | (nz & 15) << 4;
				// 2.5.1.7: a trail beside the deck is open water to the bridge (its rail stands as it would without the trail)
				if (((int[]) cl[1])[nc] == 0 || p.trails > 0 && p.roads.get((int) (((long[]) cl[0])[nc] >>> 32)).trail) { edge = true; break; }
			}
			bridge(lv, x, r.y[i], z, edge, i % 4 == 0);
		}
	}

	private static boolean kept(Plan p, int x, int z) { return kept(p, x, z, null); }

	/** Inside a site or near one; but a road's own ends are laid, since it runs straight out from the gate over open ground (audit 60 B). */
	static boolean kept(Plan p, int x, int z, Road r) {
		for (int k = 0; k < p.boxes.length; k++) {
			int[] b = p.boxes[k];
			if (r != null && (k == r.a || k == r.b)) continue;
			if (x >= b[0] - KEEP_OFF && x <= b[2] + KEEP_OFF && z >= b[1] - KEEP_OFF && z <= b[3] + KEEP_OFF) return true;
		}
		return false;
	}

	/** The walk height of the road column at (x, z), or MIN_VALUE where there is none or it is a bridge. */
	private static int walk(Plan p, Long2ObjectOpenHashMap<Object[]> near, int x, int z) {
		Object[] cl = near.computeIfAbsent(ChunkPos.pack(x >> 4, z >> 4), k -> claims(p, x >> 4, z >> 4));
		int c = (x & 15) | (z & 15) << 4;
		if (((int[]) cl[1])[c] == 0) return Integer.MIN_VALUE;
		long ref = ((long[]) cl[0])[c];
		Road r = p.roads.get((int) (ref >>> 32));
		int i = (int) ref;
		if (r.trail) return Integer.MIN_VALUE;   // 2.5.1.7 (D-R3): a trail is invisible to a road's steps
		return r.bridge[i] ? Integer.MIN_VALUE : r.y[i];
	}

	/** Where the next column of road is a block higher: that way (its 2D index) times two, plus one where it keeps climbing (a stone step, else a slab); -1 level. */
	private static int climb(Plan p, Long2ObjectOpenHashMap<Object[]> near, int x, int y, int z) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (walk(p, near, x + d.getStepX(), z + d.getStepZ()) != y + 1) continue;
			return d.get2DDataValue() * 2 + (walk(p, near, x + 2 * d.getStepX(), z + 2 * d.getStepZ()) >= y + 2 ? 1 : 0);
		}
		return -1;
	}

	/** The step at a climb: a stone (or sandstone) stair facing up the road, or a slab. */
	private static BlockState step(int climb, boolean sand) {
		if ((climb & 1) == 0) return (sand ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.COBBLESTONE_SLAB).defaultBlockState();
		return (sand ? Blocks.SANDSTONE_STAIRS : Blocks.STONE_BRICK_STAIRS).defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue(climb >> 1));
	}

	/** One block of road on land, walked at y: the surface at y - 1, filled under and cleared over. */
	static BlockState ground(ServerLevel lv, int x, int y, int z, int o, int i, int climb) {
		BlockPos at = new BlockPos(x, y - 1, z);
		// lava or a volcano's stone in the way: leave it be
		for (int yy = y - 2; yy <= y + 3; yy++) {
			BlockPos q = new BlockPos(x, yy, z);
			if (lv.getFluidState(q).is(Fluids.LAVA) || volcanic(lv.getBlockState(q)) || lv.getBlockEntity(q) != null) return null;
		}
		BlockState was = lv.getBlockState(at);
		if (!lv.getFluidState(at).isEmpty()) { if (lv.getFluidState(at).is(Fluids.WATER)) lv.setBlock(at, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2); return null; }
		if (was.is(BlockTags.LOGS)) { fell(lv, at); was = Blocks.AIR.defaultBlockState(); }   // a tree on the road's own level: no stump
		if (!natural(was) && !was.isAir()) return null;   // something built: leave it
		// what the ground is made of, from the first solid block at or below the road
		BlockState ground = was;
		for (int yy = y - 1; yy >= y - 6 && (ground.isAir() || ground.canBeReplaced() || ground.is(BlockTags.LEAVES)); yy--) ground = lv.getBlockState(new BlockPos(x, yy, z));
		// fill under (a road above the ground: an embankment where it ramps)
		for (int yy = y - 2; yy >= y - 2 - DEPTH; yy--) {
			BlockPos q = new BlockPos(x, yy, z);
			BlockState s = lv.getBlockState(q);
			if (!(s.isAir() || s.canBeReplaced() && lv.getFluidState(q).isEmpty() || s.is(BlockTags.LEAVES))) break;
			lv.setBlock(q, fill(ground), 2);
		}
		boolean sand = ground.is(BlockTags.SAND) || ground.is(Blocks.SANDSTONE) || ground.is(Blocks.RED_SANDSTONE);
		// under a step, stone (a path under a block turns to dirt)
		lv.setBlock(at, climb < 0 ? surface(ground, x, z, o, i) : (sand ? Blocks.SANDSTONE : (climb & 1) == 1 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState(), 2);
		// clear over: plants, snow, leaves, the ground of a cutting, and the trunks of trees (felled whole)
		for (int yy = y; yy <= y + 3; yy++) {
			BlockPos q = new BlockPos(x, yy, z);
			BlockState s = lv.getBlockState(q);
			if (s.isAir() || !lv.getFluidState(q).isEmpty()) continue;
			if (s.is(BlockTags.LOGS)) { fell(lv, q); continue; }
			if (natural(s)) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
		}
		// a cutting where it ramps through a rise: the ground over the headroom up to the open air
		for (int yy = y + 4; yy <= y + 4 + DEPTH; yy++) {
			BlockPos q = new BlockPos(x, yy, z);
			BlockState s = lv.getBlockState(q);
			if (s.isAir() || !lv.getFluidState(q).isEmpty() || !natural(s) || lv.getBlockEntity(q) != null) break;
			if (s.is(BlockTags.LOGS)) { fell(lv, q); break; }
			lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
		}
		if (climb >= 0) {
			BlockPos q = new BlockPos(x, y, z);
			BlockState was2 = lv.getBlockState(q);
			if (was2.isAir() || natural(was2) || was2.getBlock() instanceof StairBlock || was2.getBlock() instanceof net.minecraft.world.level.block.SlabBlock) lv.setBlock(q, step(climb, sand), 2);
		}
		return ground;
	}

	/** The deepest fill under a road and the deepest cutting over its headroom. */
	static final int DEPTH = 40;

	/** One block of bridge, its deck walked at y: rails on its sides, posts down to the bed every fourth block. */
	static void bridge(ServerLevel lv, int x, int y, int z, boolean side, boolean post) {
		BlockPos deck = new BlockPos(x, y - 1, z);
		BlockState was = lv.getBlockState(deck);
		if (lv.getBlockEntity(deck) != null || !was.isAir() && !natural(was) && lv.getFluidState(deck).isEmpty() && !was.is(Blocks.SPRUCE_PLANKS)) return;
		lv.setBlock(deck, Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
		for (int yy = y; yy <= y + 2; yy++) {
			BlockPos q = new BlockPos(x, yy, z);
			BlockState s = lv.getBlockState(q);
			if (s.is(BlockTags.LOGS)) fell(lv, q);
			else if (!s.isAir() && lv.getFluidState(q).isEmpty() && natural(s)) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
		}
		BlockPos rail = new BlockPos(x, y, z);
		if (side && !lv.getBlockState(rail).is(Blocks.SPRUCE_FENCE)) lv.setBlock(rail, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(Blocks.SPRUCE_FENCE.defaultBlockState(), lv, rail), 2);
		if (side && post) for (int yy = y - 2; yy > lv.getMinY() && yy > y - 48; yy--) {
			BlockPos q = new BlockPos(x, yy, z);
			BlockState s = lv.getBlockState(q);
			if (!s.isAir() && lv.getFluidState(q).isEmpty() && !s.canBeReplaced()) break;
			lv.setBlock(q, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), 2);
		}
	}

	/** A tree's trunk in the road: the logs from here up go (the leaves fall away in time). */
	static void fell(ServerLevel lv, BlockPos q) {
		for (int k = 0; k < 32; k++) {
			BlockPos u = q.above(k);
			if (!lv.getBlockState(u).is(BlockTags.LOGS)) break;
			lv.setBlock(u, Blocks.AIR.defaultBlockState(), 2);
		}
	}

	/** Ground the road may be laid on or cut through: earth, sand, rock, snow, plants, leaves. Never a volcano's stone or anything built. */
	static boolean natural(BlockState s) {
		if (volcanic(s)) return false;
		return earth(s) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.LEAVES) || s.is(BlockTags.TERRACOTTA)
			|| s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.SNOW) || s.is(Blocks.ICE) || s.is(Blocks.PACKED_ICE)
			|| s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.CALCITE)
			|| s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM)
			|| s.canBeReplaced();
	}

	/** Earth: dirt, grass, podzol, mycelium, mud, moss (in 26.3 #dirt holds only dirt, coarse dirt and rooted dirt). */
	static boolean earth(BlockState s) { return s.is(BlockTags.SUBSTRATE_OVERWORLD) || s.is(BlockTags.TURNS_INTO_DIRT_PATH); }

	static boolean volcanic(BlockState s) {
		return s.is(Blocks.TUFF) || s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.OBSIDIAN);
	}

	/** The road's own surface on this ground: path on earth, cobbles on rock, sandstone on sand. */
	static BlockState surface(BlockState ground, int x, int z, int o, int i) {
		int hsh = Math.floorMod(x * 734287 + z * 912931, 10);
		if (ground.is(BlockTags.SAND) || ground.is(Blocks.SANDSTONE) || ground.is(Blocks.RED_SANDSTONE))
			return ground.is(Blocks.RED_SAND) || ground.is(Blocks.RED_SANDSTONE) ? (hsh < 7 ? Blocks.SMOOTH_RED_SANDSTONE : Blocks.RED_SANDSTONE).defaultBlockState() : (hsh < 7 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE).defaultBlockState();
		if (earth(ground) || ground.is(Blocks.DIRT_PATH) || ground.is(Blocks.CLAY))
			return (o != 0 && hsh < 3 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH).defaultBlockState();
		return (hsh < 5 ? Blocks.COBBLESTONE : hsh < 8 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
	}

	private static BlockState fill(BlockState ground) {
		if (ground.is(BlockTags.SAND)) return Blocks.SANDSTONE.defaultBlockState();
		if (earth(ground)) return Blocks.DIRT.defaultBlockState();
		return Blocks.COBBLESTONE.defaultBlockState();
	}

	/** Whether a block is one a road is laid in (the tests). */
	public static boolean isRoad(BlockState s) {
		return s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.ANDESITE) || s.is(Blocks.STONE) || s.is(Blocks.SMOOTH_SANDSTONE)
			|| s.is(Blocks.SANDSTONE) || s.is(Blocks.SMOOTH_RED_SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.SPRUCE_PLANKS) || s.is(Blocks.STONE_BRICKS);
	}

	/**
	 * A road block for the tests, away from every site and chunk already laid: {x, walk y, z, 1 if a bridge, side x, side z}
	 * (side: the way across the road), or null. bridge: a block in the middle of a bridge of five or more.
	 */
	public static int[] sample(boolean bridge, int near) {
		Plan p = PLAN;
		if (p == null) return null;
		int[] best = null; double bd = Double.MAX_VALUE;
		for (Road r : p.roads) if (!r.trail) for (int i = 4; i < r.n() - 4; i++) {   // 2.5.1.7: roads only (Trails.trailSample for a trail)
			if (bridge ? !(r.bridge[i - 2] && r.bridge[i] && r.bridge[i + 2]) : (r.bridge[i] || r.bridge[i - 4] || r.bridge[i + 4])) continue;
			boolean far = true;
			for (int o = -6; o <= 6 && far; o += 3) if (kept(p, r.x[i] + o, r.z[i] + o)) far = false;
			if (!far) continue;
			double dd = Math.abs(Math.hypot(r.x[i], r.z[i]) - near);
			if (dd < bd) { bd = dd; best = new int[]{r.x[i], r.y[i], r.z[i], r.bridge[i] ? 1 : 0, r.alongX[i] ? 0 : 1, r.alongX[i] ? 1 : 0}; }
		}
		return best;
	}

	/** Lay a chunk's road again and count the blocks that changed (0: laying is the same each time; the tests). */
	public static int relay(ServerLevel lv, int cx, int cz, int y0, int y1) {
		Plan p = PLAN;
		LongArrayList refs = p == null ? null : p.chunks.get(ChunkPos.pack(cx, cz));
		if (refs == null) return -1;
		BlockState[] was = new BlockState[16 * 16 * (y1 - y0 + 1)];
		int k = 0;
		for (int y = y0; y <= y1; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) was[k++] = lv.getBlockState(new BlockPos(cx * 16 + x, y, cz * 16 + z));
		layChunk(lv, p, cx, cz, refs);
		int changed = 0; k = 0;
		for (int y = y0; y <= y1; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
			BlockState now = lv.getBlockState(new BlockPos(cx * 16 + x, y, cz * 16 + z));
			if (was[k++] != now) { if (changed++ < 12) MyriadThunder.LOGGER.info("[roads] laid again, changed at {} {} {}: {} to {}", cx * 16 + x, y, cz * 16 + z, was[k - 1], now); }
		}
		return changed;
	}

	/** Along the roads: {places where the next block is two or more up or down (walls), places climbing a block at each of two steps (stone steps)}. */
	public static int[] walls() {
		Plan p = PLAN;
		int[] out = {0, 0};
		if (p == null) return out;
		for (Road r : p.roads) if (!r.trail) for (int i = 1; i < r.n(); i++) {   // 2.5.1.7: roads only (a trail's walls are in its audit line)
			int dy = Math.abs(r.y[i] - r.y[i - 1]);
			if (dy >= 2) out[0]++;
			if (i >= 2 && dy == 1 && r.y[i] - r.y[i - 1] == r.y[i - 1] - r.y[i - 2]) out[1]++;
		}
		return out;
	}

	/** 2.5.1.7: whether a chunk's road (or trail) has been laid or passed over (the tests). */
	public static boolean laid(int cx, int cz) { LongOpenHashSet dn = done; return dn != null && dn.contains(ChunkPos.pack(cx, cz)); }

	/** 2.5.1.7 (D-R5): {roads in the plan, of which trails} (the tests: the roads the log counts are the first less the second). */
	public static int[] roadCount() { Plan p = PLAN; return p == null ? new int[]{0, 0} : new int[]{p.roads.size(), p.trails}; }

	/** How many chunks hold road, and how many are laid (the tests). */
	public static int[] counts() {
		Plan p = PLAN;
		return p == null ? new int[]{0, 0} : new int[]{p.chunks.size(), done == null ? 0 : done.size()};
	}
}
