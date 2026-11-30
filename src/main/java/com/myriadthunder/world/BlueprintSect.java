package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintPieces.Fit;
import com.myriadthunder.world.BlueprintPlot.Lot;
import com.myriadthunder.world.BlueprintPlot.Piece;
import com.myriadthunder.world.BlueprintPlot.Sector;
import com.myriadthunder.world.BlueprintScatter.Density;
import com.myriadthunder.world.BlueprintScatter.Placer;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.BlueprintPlot.CORE;
import static com.myriadthunder.world.BlueprintPlot.HIGH;
import static com.myriadthunder.world.BlueprintPlot.INNER;
import static com.myriadthunder.world.BlueprintPlot.OUTER;

/**
 * A whole sect on a {@link BlueprintPlot}: the land surveyed when the site is chosen, the plot laid over it, and
 * every part of the 2.0.0 sect placed on it as a {@link Piece} under the same post and zone names, so that the
 * sect's life (missions, library, arena, promotion) finds its places wherever the land has put them.
 *
 * This is the stock sect. A sect of its own look replaces pieces, not the plot: see {@link #compose}.
 */
public final class BlueprintSect {
	private BlueprintSect() {}

	/** The land is sampled every so many blocks when a site is chosen. */
	public static final int STEP = 12;

	/**
	 * How one sect differs from the stock sect: the shape of its plot, its materials, and what stands on it.
	 * Register one under the sect's id; a sect without one gets the stock sect in its own colours.
	 */
	public interface Layout {
		/** The plot's size and shape. It must give the same answer every time for the same site. */
		default BlueprintPlot.Spec spec(WorldData.Site s) { return new BlueprintPlot.Spec(); }
		/** The materials the plot's ground, walls and gates and the stock pieces are drawn in. */
		default Palette palette(WorldData.Site s) { return stockPalette(s); }
		/** Place the sect's pieces on the plot (see {@link #compose} for the stock sect, and {@link #REQUIRED}). */
		void compose(BlueprintPlot plot, Frame f, WorldData.Site s);
	}

	private static final Layout STOCK = (plot, f, s) -> compose(plot, f, s.body, s.grade >= 4);
	private static final Map<String, Layout> LAYOUTS = new java.util.concurrent.ConcurrentHashMap<>();

	/** Give a sect a layout of its own (call it once, when the mod starts). */
	public static void register(String sect, Layout l) { LAYOUTS.put(sect, l); }

	/** Whose layout and colours a site takes: its sect's, or for the showcase the sect named by MT_DEMO_SECT (sword if none). */
	static String look(WorldData.Site s) {
		if (s.sect != null) return s.sect;
		String env = System.getenv("MT_DEMO_SECT");
		return env == null || env.isEmpty() ? "sword" : env;
	}

	static Layout layout(WorldData.Site s) { return LAYOUTS.getOrDefault(look(s), STOCK); }

	public static BlueprintPlot.Spec spec(WorldData.Site s) {
		BlueprintPlot.Spec sp = layout(s).spec(s);
		com.myriadthunder.core.SectLand.Land l = SectCourts.land(s);
		if (l != null && l.shaped()) SectCourts.shape(sp, s, l);   // 2.4.46: courts given by the sect's lands (2.4.47: other sects' lands only change their survey)
		return sp;
	}

	public static Palette stockPalette(WorldData.Site s) {
		Pal look = SectPlan.pal(look(s));
		Palette p = Palette.of(look).with(Role.LOG, Blocks.SPRUCE_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.SPRUCE_LEAVES));
		p.id = look(s);
		return p;
	}

	/** The posts a sect's people are sent to by name. A layout that leaves one out leaves someone standing at the gate. */
	public static final String[] REQUIRED = {"gate", "outer", "inner", "core", "elder", "grand", "ancestor", "leaderhome", "leader", "hall", "vault", "shrine",
		"library", "alchemy", "forge", "arena", "trial", "beastkeeper", "examiner", "mission", "herbs", "field"};

	/** The required posts a plan does not have (empty: none missing). */
	public static List<String> missing(Blueprint b) {
		List<String> out = new java.util.ArrayList<>();
		for (String p : REQUIRED) { List<int[]> at = b.posts.get(p); if (at == null || at.isEmpty()) out.add(p); }
		return out;
	}

	/** Half the side of the square of land a plot of this spec may need, whichever way it is turned. */
	public static int half(BlueprintPlot.Spec sp) {
		double rx = Math.sqrt(sp.area / (Math.PI * sp.stretch));
		return (int) Math.ceil(rx * sp.stretch * 1.28) + BlueprintPlot.RING + 4;
	}

	static int half(WorldData.Site s) { return (s.x1 - s.x0) / 2 - Blueprint.MARGIN; }

	/**
	 * Survey the land of a site: its height every STEP blocks, without generating a chunk. Sets the site's level
	 * (the median) and keeps the heights with the site, so that the plan stays a pure function of the site.
	 * About 2.5 s: on the server thread use {@link #surveySoon} and {@link #surveyed}.
	 */
	static void survey(ServerLevel lv, WorldData.Site s) {
		long t0 = System.nanoTime();
		com.myriadthunder.core.SectLand.Land l = SectCourts.land(s);
		surveyed(s, l != null ? SectCourts.survey(s, l, half(s)) : heights(lv, s.x, s.z, half(s)));
		MyriadThunder.LOGGER.info("Surveyed {}: {} heights in {} ms", s.id, s.relief.length, (System.nanoTime() - t0) / 1_000_000);
	}

	/** The land's height every STEP blocks over a square, never under the sea. Reads the generator only, so any thread may call it. */
	static int[] heights(ServerLevel lv, int x, int z, int half) {
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		int n = 2 * half / STEP + 1, sea = lv.getSeaLevel();
		int[] h = new int[n * n];
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++)
			h[i + j * n] = Math.max(sea + 1, gen.getBaseHeight(x - half + i * STEP, z - half + j * STEP, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs));
		return h;
	}

	/** The survey of a site, made on another thread. Hand what it gives to {@link #surveyed} on the server thread. */
	static java.util.concurrent.CompletableFuture<int[]> surveySoon(ServerLevel lv, WorldData.Site s) {
		int x = s.x, z = s.z, half = half(s);
		com.myriadthunder.core.SectLand.Land l = SectCourts.land(s);
		if (l != null) return java.util.concurrent.CompletableFuture.completedFuture(SectCourts.survey(s, l, half));   // 2.4.46 (Fable 74 P2)
		return java.util.concurrent.CompletableFuture.supplyAsync(() -> heights(lv, x, z, half), LAND);
	}

	/** Take a survey into its site: the level is the median height, and the rest is kept as rise and fall about it. */
	static void surveyed(WorldData.Site s, int[] h) {
		int n = (int) Math.round(Math.sqrt(h.length));
		int[] sorted = h.clone();
		Arrays.sort(sorted);
		s.y = sorted[sorted.length / 2];
		short[] relief = new short[n * n];
		for (int i = 0; i < h.length; i++) relief[i] = (short) (h[i] - s.y);
		s.reliefN = n;
		s.relief = relief;
		MyriadThunder.LOGGER.info("The land of {}: level {}, from {} to {} (the middle four fifths from {} to {})", s.id, s.y, sorted[0], sorted[sorted.length - 1], sorted[sorted.length / 10], sorted[sorted.length * 9 / 10]);
	}

	/**
	 * A quick look at land before it is chosen: n by n heights across the square (7 by 7 takes about 30 ms, 4 by 4
	 * about 10). Returns {rise, wet, level}: the rise between the lowest and highest tenth, how many of the heights
	 * are under water, the median. Use it to pick between candidate places, then survey the one chosen.
	 */
	static int[] glance(ServerLevel lv, int x, int z, int half, int n) {
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		int[] h = new int[n * n];
		int wet = 0, sea = lv.getSeaLevel();
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
			int v = gen.getBaseHeight(x - half + i * 2 * half / (n - 1), z - half + j * 2 * half / (n - 1), Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
			if (v < sea) wet++;
			h[i + j * n] = Math.max(sea + 1, v);
		}
		Arrays.sort(h);
		int cut = h.length / 12;
		return new int[]{h[h.length - 1 - cut] - h[cut], wet, h[h.length / 2]};
	}

	static int[] glance(ServerLevel lv, int x, int z, int half) { return glance(lv, x, z, half, 7); }

	/** The surveyed height of the land at a place in the plan (0: the site's level). */
	static double relief(WorldData.Site s, double x, double z) {
		if (s.relief == null) return 0;
		int half = half(s), n = s.reliefN;
		double fx = Math.max(0, Math.min(n - 1.001, (x + half) / STEP)), fz = Math.max(0, Math.min(n - 1.001, (z + half) / STEP));
		int i = (int) fx, j = (int) fz;
		double a = s.relief[i + j * n], b = s.relief[i + 1 + j * n], c = s.relief[i + (j + 1) * n], d = s.relief[i + 1 + (j + 1) * n];
		return (a + (b - a) * (fx - i)) * (1 - (fz - j)) + (c + (d - c) * (fx - i)) * (fz - j);
	}

	/** How the plot is turned (quarter turns clockwise): the gate goes to the low side, the leader to the high. */
	static int quarters(WorldData.Site s) {
		if (SectCourts.shaped(s)) return 0;   // 2.4.46: given courts are drawn as they lie, the gate to the south
		int best = 0, r = half(s) * 6 / 10;
		double bd = Double.MAX_VALUE;
		for (int q = 0; q < 4; q++) {
			double d = 0;
			for (int o = -60; o <= 60; o += 20) d += relief(s, BlueprintPlot.rx(q, o, r), BlueprintPlot.rz(q, o, r)) - relief(s, BlueprintPlot.rx(q, o, -r), BlueprintPlot.rz(q, o, -r));
			if (d < bd - 0.01) { bd = d; best = q; }
		}
		return best;
	}

	private static final Map<String, BlueprintPlot> PLOTS = new LinkedHashMap<>(8, 0.75f, true);
	private static final java.util.Set<String> MAKING = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** Two threads for surveys, apart from the one that makes plots, so that a question about a sect that stands is not kept waiting by land being surveyed. */
	private static final java.util.concurrent.ExecutorService LAND = java.util.concurrent.Executors.newFixedThreadPool(2, r -> {
		Thread t = new Thread(r, "Myriad Thunder surveys");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		return t;
	});
	private static final java.util.concurrent.ExecutorService SURVEYOR = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Myriad Thunder plots");
		t.setDaemon(true);
		return t;
	});

	/** A plot of a site that pieces may still be placed on (the probe). */
	static BlueprintPlot fresh(WorldData.Site s) { return make(s); }

	private static BlueprintPlot make(WorldData.Site s) {
		int q = quarters(s);
		BlueprintPlot.Spec sp = spec(s);
		sp.v = s.planV;
		com.myriadthunder.core.SectLand.Land l = SectCourts.land(s);
		if (l != null && l.shaped()) return BlueprintPlot.of(s.seed, sp, (x, z) -> SectCourts.height(s, l, x, z));
		return BlueprintPlot.of(s.seed, sp, (x, z) -> (int) Math.round(relief(s, BlueprintPlot.rx(q, x, z), BlueprintPlot.rz(q, x, z))));
	}

	/**
	 * A site's plot without its pieces, to be asked which sector and tier a column is in and where its paths,
	 * walls and gates are. Six are kept (about 2.5 MB each). Making one takes 0.1 to 0.6 s: on the server thread
	 * use {@link #plotSoon}.
	 */
	public static BlueprintPlot plot(WorldData.Site s) {
		String key = s.id + ":" + s.seed;
		synchronized (PLOTS) { BlueprintPlot p = PLOTS.get(key); if (p != null) return p; }
		BlueprintPlot p = make(s).lean();
		synchronized (PLOTS) { PLOTS.put(key, p); if (PLOTS.size() > 6) PLOTS.remove(PLOTS.keySet().iterator().next()); }
		return p;
	}

	/** The site's plot if it is to hand, else null, and it is made on another thread to be there the next time. */
	public static BlueprintPlot plotSoon(WorldData.Site s) {
		String key = s.id + ":" + s.seed;
		synchronized (PLOTS) { BlueprintPlot p = PLOTS.get(key); if (p != null) return p; }
		if (MAKING.add(key)) SURVEYOR.execute(() -> { try { plot(s); } catch (Throwable e) { MyriadThunder.LOGGER.error("Could not make the plot of {}", s.id, e); } finally { MAKING.remove(key); } });
		return null;
	}

	/** A place in the world as the plot's own coordinates: {x, z}. */
	public static int[] local(WorldData.Site s, int wx, int wz) {
		int q = (4 - quarters(s)) & 3;
		return new int[]{BlueprintPlot.rx(q, wx - s.x, wz - s.z), BlueprintPlot.rz(q, wx - s.x, wz - s.z)};
	}

	/** A place on the plot as a place in the world: {x, z}. */
	public static int[] world(WorldData.Site s, int lx, int lz) {
		int q = quarters(s);
		return new int[]{s.x + BlueprintPlot.rx(q, lx, lz), s.z + BlueprintPlot.rz(q, lx, lz)};
	}

	static Blueprint build(WorldData.Site s) {
		int half = half(s);
		Blueprint b = Blueprint.wild(s.x, s.y, s.z, -half, -half, half, half, s.seed);
		b.roofs = new BlueprintRoofs.Style();
		Layout lay = layout(s);
		Frame f = Frame.of(b, lay.palette(s)).turned(quarters(s));
		// a plot of its own: lots are taken on it as pieces are placed, so the one kept to be asked is not drawn on
		BlueprintPlot plot = make(s);
		plot(s);
		plot.ground(f);
		lay.compose(plot, f, s);
		plot.draw(f);
		boolean back = plot.backGate(f);
		if (SectAudit.ON) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: leader's back gate {}", s.id, back ? "drawn" : "none: " + plot.backWhy);
		BlueprintStream.draw(plot, f, BlueprintStream.style(s.sect));   // 2.4.21: plan generation 10
		BlueprintStream.remember(s, plot);
		if (SectAudit.ON && plot.spec.v >= 10) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: stream {} cells, {} bridges (style {}, {})", s.id, plot.streamCells, plot.bridges, BlueprintStream.style(s.sect), BlueprintStream.why);
		if (SectAudit.ON && plot.spec.v >= 3) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: {}", s.id, SectGuide.check(s, plot, b) + "; " + Residence.check(b));
		if (SectAudit.ON && plot.spec.v >= 11) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: large doors {} leaves, {} broken", s.id, b.doorLeaves.size(), b.brokenLeaves());
		SectPieces.lines(plot, f);
		plant(plot, f);
		clouds(plot, f);
		String dungeon = SectDungeon.draw(s, b);   // 2.4.38: plan generation 12, eight sects
		if (SectAudit.ON && dungeon != null) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: {}", s.id, dungeon);
		int roofed = cover(s, plot, f, b);   // 2.4.50: the courts under the land
		if (SectAudit.ON && roofed > 0) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: {} columns of its courts under the land, roofed", s.id, roofed);
		if (System.getenv("MT_PLOTMAP") != null) {
			try { javax.imageio.ImageIO.write(plot.map(), "png", new java.io.File("plot-" + s.id + ".png")); }
			catch (Exception e) { MyriadThunder.LOGGER.warn("Could not write the plot map", e); }
		}
		if (SectAudit.ON || SectAudit.ASKED.remove(s.id)) SectAudit.log(SectAudit.audit(s, plot, b));
		List<String> missing = missing(b);
		if (!missing.isEmpty()) MyriadThunder.LOGGER.warn("The plan of {} has no post for: {}", s.id, missing);
		int puffs = 0;
		for (List<Blueprint.Extra> l : b.extras.values()) for (Blueprint.Extra e : l) if (e.kind().startsWith("cloud:")) puffs++;
		MyriadThunder.LOGGER.info("Drew {}: {}, {} cloud entities", s.id, plot.describe(), puffs);
		return b;
	}

	/**
	 * Place a piece that the sect cannot do without. It is tried where it is wanted, then anywhere in its tier
	 * (for the residences: beside an elder's palace on a peak, if the rest is full), then built smaller if smaller
	 * versions are given, and only then in a lower tier: rather a hall in the wrong tier than a sect without it,
	 * because the sect's life looks for its posts by name.
	 */
	private static Lot must(BlueprintPlot plot, Extras ex, Piece stock, int tier, int want, Piece... smaller) {
		Piece p = ex == null ? stock : ex.swap(stock);
		if (p == null) return null;
		Lot l = inTier(plot, p, tier, want);
		for (int i = 0; l == null && i < smaller.length; i++) {
			Piece q = ex == null ? smaller[i] : ex.swap(smaller[i]);
			if (q == null) continue;
			l = inTier(plot, q, tier, want);
			if (l != null) MyriadThunder.LOGGER.info("{} is built {} x {}, not {} x {}, to stand in the {}", q.id(), q.w(), q.d(), p.w(), p.d(), BlueprintPlot.TIERS[tier].toLowerCase());
		}
		for (int t = tier - 1; l == null && t >= 0; t--) l = plot.place(p, t, BlueprintPlot.ANY);
		if (l != null && l.sector.tier != tier) MyriadThunder.LOGGER.warn("{} stands in the {} for want of room in the {}", p.id(), BlueprintPlot.TIERS[l.sector.tier].toLowerCase(), BlueprintPlot.TIERS[tier].toLowerCase());
		if (l == null) {
			StringBuilder sb = new StringBuilder();
			for (Sector q : plot.sectors) if (q.tier == tier) sb.append(String.format(" [%d %s%s a%d %dx%d free%d n%d]", q.id, q.peak ? "P" : "", q.leader ? "L" : "", q.area, q.x1 - q.x0 + 1, q.z1 - q.z0 + 1, plot.room(q), q.pieces));
			MyriadThunder.LOGGER.warn("No room on the plot for {} ({} x {}):{}", p.id(), p.w(), p.d(), sb);
		}
		return l;
	}

	private static Lot inTier(BlueprintPlot plot, Piece p, int tier, int want) {
		Lot l = plot.place(p, tier, want);
		if (l == null && want != BlueprintPlot.ANY) l = plot.place(p, tier, BlueprintPlot.ANY);
		// the residences are the smallest tier and the peaks take most of it: what finds no room among them goes up beside an elder's palace
		if (l == null && tier == HIGH)
			for (Sector q : plot.sectors) { if (q.tier != HIGH || !q.peak) continue; l = plot.placeIn(p, q, false); if (l != null) break; }
		return l;
	}

	/*
	 * Plan generation 2 (a sect already begun in an old world) keeps the 2.4.7 pieces exactly as they were, cell for cell: a sect half built
	 * before an update must not show seams where its new chunks meet the old ones. The 2.4.8 pieces (SectPieces) are for generation 3.
	 */

	/**
	 * The trial court (O5, generation 3), 33 by 25, its door to the main way: the proving ring on one side with the
	 * examiner at its mouth, and on the other a small examination hall for the written and the alchemy tests. The
	 * post "trialcourt" is where the gate guard leads a visitor; the zone and post names "ring" and "examiner" stay.
	 */
	static Piece trialCourt(int w, int d) {
		return BlueprintPieces.yard("trialcourt", w, d, BlueprintPieces.YARD, (p, lot) -> {
			int L = -w / 2, R = w - w / 2 - 1;
			// the proving ring: sand inside a rail, open towards the court's door
			int r0 = L + 2, r1 = -2, rz0 = w < 25 ? -d + 3 : -d + 5, rz1 = -8, rc = (r0 + r1) / 2;
			for (int x = r0; x <= r1; x++) for (int z = rz0; z <= rz1; z++) {
				boolean rim = x == r0 || x == r1 || z == rz0 || z == rz1;
				if (!rim) p.column(x, z, 0, st(Blocks.SMOOTH_SANDSTONE), 0);
				else if (x != rc || z != rz1) p.set(x, 0, z, Role.RAIL);
			}
			p.post("examiner", rc - 2, 0, -6); p.post("ring", rc, 0, (rz0 + rz1) / 2); p.post("trialcourt", rc, 0, -5);
			// the examination hall: desks for the written test, a furnace for the alchemy test, shelves along both walls
			int h0 = 2, h1 = R - 2 - (R % 2), hz0 = -d + 3, hz1 = -10, hc = (h0 + h1) / 2;   // an odd width, so the door is in the middle
			if (w < 25) {
				// a small court by a cramped gate (Daniel, 2026-11-13: fine "so long as the style is in keeping"): the same kind of hall, only
				// smaller. The ring stands on the other side, so the hall may run on to z -8: five deep, three inside. At the back the lectern
				// between a cauldron and a brewing stand, then a mat on each row with a shelf either side, and lanterns, as in the big hall.
				int sz0 = -d + 3, sz1 = -8;
				p.hall(h0, sz0, h1, sz1, 0, 5, Direction.SOUTH, 1, false);
				p.set(hc, 1, sz0 + 1, st(Blocks.LECTERN)); p.set(hc - 1, 1, sz0 + 1, st(Blocks.CAULDRON)); p.set(hc + 1, 1, sz0 + 1, st(Blocks.BREWING_STAND));
				for (int z = sz0 + 2; z <= sz1 - 2; z += 2) {
					p.set(hc, 1, z, BlueprintPieces.mat(0));
					for (int y = 1; y <= 2; y++) { p.set(h0 + 1, y, z, st(Blocks.BOOKSHELF)); p.set(h1 - 1, y, z, st(Blocks.BOOKSHELF)); }
				}
				BlueprintLight.fill(p, h0 + 1, 1, sz0 + 1, h1 - 1, 4, sz1 - 1, BlueprintLight.Mode.LANTERNS);
				p.zone("trialcourt", "Trial court", L, 0, -d, R, 16, -1, -1, 0, 0);
				p.zone("ring", "Proving ring", r0, 0, rz0, r1, 12, rz1, -1, 0, 0);
				p.zone("examhall", "Examination hall", h0 + 1, 0, sz0 + 1, h1 - 1, 6, sz1 - 1, -1, 0, 0);
				return;
			}
			p.hall(h0, hz0, h1, hz1, 0, 5, Direction.SOUTH, 1, false);
			for (int x = hc - 3; x <= hc + 3; x += 3) { p.set(x, 1, hz0 + 3, st(Blocks.LECTERN)); p.set(x, 1, hz0 + 5, BlueprintPieces.mat(0)); }
			p.set(hc, 1, hz0 + 1, st(Blocks.CAULDRON)); p.set(hc - 1, 1, hz0 + 1, st(Blocks.BREWING_STAND)); p.set(hc + 1, 1, hz0 + 1, st(Blocks.BREWING_STAND));
			for (int z = hz0 + 2; z <= hz1 - 3; z += 2) for (int y = 1; y <= 2; y++) { p.set(h0 + 1, y, z, st(Blocks.BOOKSHELF)); p.set(h1 - 1, y, z, st(Blocks.BOOKSHELF)); }
			BlueprintLight.fill(p, h0 + 1, 1, hz0 + 1, h1 - 1, 4, hz1 - 1, BlueprintLight.Mode.LANTERNS);
			p.zone("trialcourt", "Trial court", L, 0, -d, R, 16, -1, -1, 0, 0);
			p.zone("ring", "Proving ring", r0, 0, rz0, r1, 12, rz1, -1, 0, 0);
			p.zone("examhall", "Examination hall", h0 + 1, 0, hz0 + 1, h1 - 1, 6, hz1 - 1, -1, 0, 0);
		});
	}

	/** The grand meeting hall, at a size (see {@link SectPieces#meetingHall}); v3 false: the 2.4.7 hall. */
	private static Piece meetingHall(boolean v3, int w, int d, int h, BlockState seat) {
		if (v3) return SectPieces.meetingHall(w, d, h, seat);
		return BlueprintPieces.hall("hall", w, d, h, true, (p, lot) -> {
			p.post("leader", 0, 1, -(d - 6)); p.post("hall", 5, 1, -(d - 10));
			for (int x = -(w / 4); x <= w / 4; x += 2 * (w / 4)) for (int z = -(d - 8); z <= -8; z += 3) p.set(x, 1, z, seat);
			p.zone("hall", "Grand meeting hall", -(w / 2), 0, -d, w / 2, 20, -1, 0, 0, 0);
		});
	}

	/** The sect leader's hall, at a size (see {@link SectPieces#leaderHall}); v3 false: the 2.4.7 hall. */
	private static Piece leaderHall(boolean v3, int w, int d, int h) {
		if (v3) return SectPieces.leaderHall(w, d, h);
		return BlueprintPieces.hall("leader", w, d, h, true, (p, lot) -> {
			int side = w / 2 - 6, far = d - 6;
			p.bed(-side, 1, -far, Direction.SOUTH); p.set(0, 1, -(d - 9), BlueprintPieces.mat(2));
			p.set(side, 1, -far, st(Blocks.CHEST)); p.extra(side, 1, -far, "chest:leader");
			p.post("leaderhome", 0, 1, -Math.min(8, d - 11));
			p.zone("leader", "Sect leader's courtyard", -(w / 2), 0, -d, w / 2, 16, -1, Data.RANK_GRAND, 0.6, 0);
		});
	}

	/** An elder's peak, at a size (see {@link SectPieces#peak}); v3 false: the 2.4.7 peak. */
	private static Piece peak(boolean v3, int n, int w, int d, boolean hidden, BlockState seat) {
		if (v3) return SectPieces.peak(n, w, d, hidden, seat);
		return BlueprintPieces.of("peak" + n, w, d, (p, lot) -> {
			int hw = w / 2, hx = hw - 3, back = -(d - 3), front = back + (d >= 25 ? 11 : 7);
			BlueprintPieces.pave(p, w, d, BlueprintPieces.YARD, 0);
			p.hall(-hx, back, hx, front, 0, 5, Direction.SOUTH, 1, false);
			BlueprintLight.fill(p, -(hx - 1), 1, back + 1, hx - 1, 4, front - 1, BlueprintLight.Mode.LANTERNS);
			p.bed(-(hx - 2), 1, back + 2, Direction.SOUTH);
			p.set(0, 1, back + 4, BlueprintPieces.mat(2));
			p.set(hx - 2, 1, back + 2, st(Blocks.CHEST));
			for (int k = 0; k < Math.min(hidden ? 4 : 2, hx - 1); k++) p.set(-(hx - 2) + k * 2, 1, front - 2, st(Wares.CRYSTAL[Math.min(5, hidden ? 3 : 2)]));
			p.set(-(hx / 2), 0, front + 5, seat); p.set(hx / 2, 0, front + 5, seat);
			p.set(-(hw - 1), 0, -3, st(Wares.FORMATION));
			p.lamp(-(hw - 1), 0, front + 2); p.lamp(hw - 1, 0, front + 2);
			if (w >= 19) p.tree(hw - 2, 0, -3, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 5);
			p.post("elder", 0, 0, front + 3);
			p.zone("peak" + n, "Elder peak", -hw, 0, -d, hw, 16, front + 1, Data.RANK_ELDER, 0.4, 0);
			p.zone("court" + n, "An elder's reception court", -hw, 0, front + 2, hw, 16, -1, Data.RANK_ELDER, 0.2, 0);
		});
	}

	private static Fit place(String post, String zone, String label, int minRank, double qi, int w, int d) {
		return (f, lot) -> {
			if (post != null) f.post(post, 0, 1, -d / 2);
			if (zone != null) f.zone(zone, label, -w / 2, 0, -d, w - w / 2 - 1, 16, -1, minRank, qi, 0);
		};
	}

	/**
	 * Put the parts of a sect on a plot. Every post and zone name of the 2.0.0 sect is here, so that the sect's
	 * life needs no change beyond finding places by name. To give a sect its own look, make pieces with the same
	 * ids, posts and zones and place them the same way.
	 */
	public static void compose(BlueprintPlot plot, Frame f, boolean body, boolean hidden) { compose(plot, f, body, hidden, null); }

	/**
	 * A sect's own changes to the stock sect, for a layout that wants most of it as it is. swap: called with each
	 * stock piece before it is placed; return another piece of the same id, posts and zones to stand in its
	 * place, the piece itself to keep it, or null to leave it out. place: called when the stock halls stand and
	 * before the small things fill the rest of the room, so that a sect's landmark finds room first.
	 */
	public interface Extras {
		default Piece swap(Piece stock) { return stock; }
		default void place(BlueprintPlot plot, Frame f) {}
		/** 2.4.50: the elders' retreats of the sect's own, set in the inner court after the peaks (Evergreen's tree hollows). */
		default List<Piece> byPeaks(BlueprintPlot plot) { return List.of(); }
	}

	/** The stock sect with a sect's own changes (see {@link Extras}; null: none). */
	public static void compose(BlueprintPlot plot, Frame f, boolean body, boolean hidden, Extras ex) {
		BlockState seat = body ? st(Wares.BATH) : BlueprintPieces.mat(hidden ? 2 : 1);
		int any = BlueprintPlot.ANY, spine = BlueprintPlot.SPINE;
		boolean v3 = plot.spec.v >= 3;
		// plan generation 14 (2.4.49): the service buildings by the one rule of the layout sheet: the scripture pavilion in the
		// inner court, the promotion trial between the outer and inner courts, the craft halls in the core, the vault behind the leader
		boolean rule = plot.spec.v >= 14;
		// the gate guards
		BlueprintPlot.Gate g = plot.gates.get(0);
		for (int sx = -1; sx <= 1; sx += 2) { f.post("gate", sx * 5, g.level(), g.z() + 5); f.post("gate", sx * 5, g.level(), g.z() - 6); }

		/* ---- the outer sect ---- */
		// generation 3 (O5): the trial court is the first lot inside the main gate, so a visitor finds the examiner at once
		if (v3) {
			// the largest that can stand within 45 steps of the gate (the audit's 60 counts from the road outside)
			Lot tc = plot.nearGate(List.of(trialCourt(33, 25), trialCourt(29, 23), trialCourt(27, 21), trialCourt(25, 19), trialCourt(21, 17), trialCourt(19, 15)), OUTER, 45);
			if (tc == null) must(plot, ex, trialCourt(19, 15), OUTER, spine);
		}
		// plan generation 4 (2.4.10): the token hall (residence tokens), then the market; a generation 3 plan keeps the layout it was given
		if (plot.spec.v >= 4) must(plot, ex, BlueprintPieces.hall("tokenhall", 21, 17, 5, false, SectPieces.tokenHall(place(null, "tokenhall", "Token hall", 0, 0, 21, 17), 21, 17)), OUTER, spine);
		// generation 3 (2.4.9): the market next, so that it finds a lot on the main way
		if (v3) must(plot, ex, SectYards.market("market", 27, 21, 4, -1, "The market"), OUTER, spine);
		must(plot, ex, BlueprintPieces.yard("arena", 27, 27, BlueprintPieces.SAND, (p, lot) -> {
			for (int x = -10; x <= 10; x++) for (int z = -24; z <= -4; z++) if ((Math.abs(x) == 10 || z == -24 || z == -4) && !(Math.abs(x) <= 1 && z == -4)) p.set(x, 0, z, Role.RAIL);
			if (v3) SectYards.arenaTeaching(p, lot);
			p.post("arena", -12, 0, -2); p.post("duel", 0, 0, -14);
			p.zone("arena", "Arena", -13, 0, -27, 13, 16, -1, -1, 0, 0);
		}), OUTER, any);
		must(plot, ex, v3 ? SectYards.field(body) : BlueprintPieces.yard("field", 27, 21, BlueprintPieces.YARD, (p, lot) -> {
			BlueprintPieces.mats(p, 27, 21, body ? st(Wares.BATH) : BlueprintPieces.mat(0));
			p.post("field", 0, 0, -2);
			p.zone("field", body ? "Training ground" : "Meditation field", -13, 0, -21, 13, 14, -1, 0, body ? 0 : 0.25, body ? 0.25 : 0);
		}), OUTER, spine);
		// plan generation 9 (2.4.20): the lecture pavilion, as large as the outer court has room for
		if (plot.spec.v >= 9) must(plot, ex, SectYards.lecturePavilion(seat, 6, 10), OUTER, spine, SectYards.lecturePavilion(seat, 5, 8), SectYards.lecturePavilion(seat, 4, 6));
		if (!v3) must(plot, ex, BlueprintPieces.yard("ring", 21, 17, BlueprintPieces.SAND, (p, lot) -> {
			for (int x = -6; x <= 6; x++) for (int z = -13; z <= -5; z++) if (Math.abs(x) == 6 || z == -13 || z == -5) { if (x != 0 || z != -5) p.set(x, 0, z, Role.RAIL); }
			p.post("examiner", 8, 0, -3); p.post("ring", 0, 0, -9);
			p.zone("ring", "Proving ring", -8, 0, -15, 8, 12, -2, -1, 0, 0);
		}), OUTER, spine);
		must(plot, ex, BlueprintPieces.hall("mission", 17, 13, 4, false, v3 ? SectPieces.mission(place("mission", "mission", "Mission pavilion", -1, 0, 17, 13), 17, 13) : place("mission", "mission", "Mission pavilion", -1, 0, 17, 13)), OUTER, spine);
		Fit libraryFit = (p, lot) -> {
			p.post("library", 0, 1, -8);
			for (int fl = 0; fl < 5; fl++) p.zone("library" + fl, "Library pavilion, " + (fl == 0 ? "ground" : fl == 1 ? "second" : fl == 2 ? "third" : fl == 3 ? "fourth" : "top") + " floor", -7, fl * 5, -17, 7, fl * 5 + 4, -3, fl, 0, 0);
		};
		Piece library = BlueprintPieces.pagoda("library", 6, 5, v3 ? SectPieces.library(libraryFit, 6, 5) : libraryFit);
		Piece trial = BlueprintPieces.pagoda("trial", 5, 7, v3 ? SectPieces.trial(place("trial", "trial", "Trial pagoda", 0, 0, 17, 17), 5, 7) : place("trial", "trial", "Trial pagoda", 0, 0, 17, 17));
		if (!rule) { must(plot, ex, library, OUTER, any); must(plot, ex, trial, OUTER, any); }
		must(plot, ex, BlueprintPieces.garden("herbs", 27, 19, place("herbs", "herbs", "Spirit herb gardens", 0, 0, 27, 19)), OUTER, any);
		must(plot, ex, BlueprintPieces.yard("pens", 27, 19, BlueprintKit.Mat.mix(Blocks.COARSE_DIRT, 3, Blocks.GRASS_BLOCK, 4, Blocks.PODZOL, 1).patches(4), (p, lot) -> {
			for (int x = -12; x <= 12; x++) for (int z = -18; z <= -3; z++) if ((Math.abs(x) == 12 || z == -18 || z == -3 || x == -4 || x == 4) && !(z == -3 && (Math.abs(x) == 8 || x == 0))) p.set(x, 0, z, Role.RAIL);
			for (int i = 0; i < 3; i++) p.extra(-8 + i * 8, 0, -10, "beast:" + i);
			if (p.b.v >= 7) for (int i = 0; i < 3; i++) {          // plan generation 7 (2.4.15): a trough along the back rail of each pen (hay and a water cauldron) and a little straw about the beast
				int c = -8 + i * 8;
				for (int x = c - 2; x <= c; x++) p.set(x, 0, -17, st(Blocks.HAY_BLOCK));
				p.set(c + 2, 0, -17, st(Blocks.WATER_CAULDRON));
				for (int dx = -2; dx <= 2; dx++) for (int dz = -3; dz <= 1; dz++)
					if ((dx != 0 || dz != 0) && BlueprintKit.rnd(p.seed, p.bx(c + dx, -10 + dz), 12, p.bz(c + dx, -10 + dz)) < 0.45) p.set(c + dx, 0, -10 + dz, st(Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.YELLOW)));
			}
			p.post("beastkeeper", 0, 0, -1);
			p.zone("pens", "Spirit beast pens", -13, 0, -19, 13, 12, -1, 0, 0, 0);
		}), OUTER, any);
		if (v3) for (int i = 0; i < 2; i++) must(plot, ex, SectYards.farm("farm" + i, 27, 21, true), OUTER, any);
		if (plot.spec.v >= 9) for (int i = 0; i < 4; i++) must(plot, ex, SectPieces.barracks("outerdorm" + i, "outer", BlueprintPieces.NOTHING), OUTER, any);   // 2.4.20: four barracks of eighteen bunks
		else for (int i = 0; i < 6; i++) must(plot, ex, v3 ? SectPieces.dorm("outerdorm" + i, 19, "outer", BlueprintPieces.NOTHING) : BlueprintPieces.dorm("outerdorm" + i, 19, "outer", 4, BlueprintPieces.NOTHING), OUTER, any);
		for (int i = 0; i < 2; i++) must(plot, ex, v3 ? SectPieces.dining(OUTER) : BlueprintPieces.dining(OUTER), OUTER, i == 0 ? spine : any);

		/* ---- the inner sect ---- */
		must(plot, ex, meetingHall(v3, 35, 25, v3 ? 10 : 7, seat), INNER, spine, meetingHall(v3, 29, 21, v3 ? 7 : 6, seat), meetingHall(v3, 23, 19, 6, seat));
		must(plot, ex, BlueprintPieces.hall("shrine", 15, 15, 5, false, v3 ? SectPieces.shrine(place("shrine", "shrine", "Ancestral shrine", 0, 0, 15, 15), 15, 15) : place("shrine", "shrine", "Ancestral shrine", 0, 0, 15, 15)), INNER, spine);
		Piece vault = BlueprintPieces.hall("vault", 15, 15, 5, false, v3 ? SectPieces.vault(place("vault", "vault", "Sect vault", 0, 0, 15, 15), 15, 15) : place("vault", "vault", "Sect vault", 0, 0, 15, 15));
		Piece alchemy = BlueprintPieces.hall("alchemy", 23, 19, 5, false, v3 ? SectPieces.alchemy(place("alchemy", "alchemy", "Alchemy pavilion", 0, 0, 23, 19), 23, 19) : place("alchemy", "alchemy", "Alchemy pavilion", 0, 0, 23, 19));
		Piece forge = BlueprintPieces.hall("forge", 23, 19, 5, false, v3 ? SectPieces.forge(place("forge", "forge", "Forging hall", 0, 0, 23, 19), 23, 19) : place("forge", "forge", "Forging hall", 0, 0, 23, 19));
		if (rule) {
			must(plot, ex, trial, INNER, BlueprintPlot.GATE);   // R: at the way in to the inner court
			must(plot, ex, library, INNER, any);                // P: the scripture pavilion
		} else {
			must(plot, ex, vault, INNER, spine);
			must(plot, ex, alchemy, INNER, any);
			must(plot, ex, forge, INNER, any);
		}
		for (int i = 0; i < 4; i++) {
			int n = i;
			Fit innerFit = (p, lot) -> {
				p.set(v3 ? 0 : -5, 1, v3 ? -6 : -5, seat);
				int zx = p.b.v >= 9 ? 11 : 9, zz = p.b.v >= 9 ? -17 : -11;   // 2.4.20: the quarters are 23 by 17
				p.zone(n == 0 ? "innerrooms" : "innerrooms" + (n + 1), "Inner disciples' rooms", -zx, 0, zz, zx, 10, -1, Data.RANK_INNER, 0.1, 0);
			};
			must(plot, ex, plot.spec.v >= 9 ? SectPieces.innerQuarters("innerrooms" + i, "inner", innerFit) : v3 ? SectPieces.dorm("innerrooms" + i, 19, "inner", innerFit) : BlueprintPieces.dorm("innerrooms" + i, 19, "inner", 3, innerFit), INNER, any);   // 2.4.20: walled rooms
		}
		must(plot, ex, v3 ? SectPieces.dining(INNER) : BlueprintPieces.dining(INNER), INNER, any);

		/* ---- the core ---- */
		Sector core = plot.sectors.get(plot.sectorAt(plot.coreX, plot.coreZ));
		Fit veinFit = (p, lot) -> {
			for (int x = -4; x <= 4; x += 4) for (int z = -14; z <= -6; z += 4) p.set(x, 1, z, body ? st(Wares.BATH) : BlueprintPieces.mat(2));
			if (p.b.v >= 7) { p.set(0, 1, -10, st(com.myriadthunder.V6Wares.VEIN_HEART)); p.post("vein_heart", 0, 1, -10); }   // plan generation 7 (2.4.15): the vein's heart, in the middle of the rooms
			p.zone("veinrooms", body ? "Tempering hall" : "Spirit vein cultivation rooms", -10, 0, -21, 10, 12, -1, Data.RANK_CORE, body ? 0 : 0.8, body ? 0.8 : 0);
		};
		Piece veinrooms = BlueprintPieces.hall("veinrooms", 21, 21, 6, true, v3 ? SectPieces.veinrooms(veinFit, 21, 21, body) : veinFit);
		if (ex != null) veinrooms = ex.swap(veinrooms);
		Lot vein = veinrooms == null ? null : plot.placeIn(veinrooms, core, true);
		if (vein == null && veinrooms != null && plot.spec.shape != null) vein = plot.place(veinrooms, CORE, BlueprintPlot.ANY);   // 2.4.46: the core of given courts is in several pieces
		if (vein == null && veinrooms != null && rule) vein = must(plot, null, veinrooms, INNER, any);   // 2.4.49: never without them (Crimson Furnace's narrow core had none)
		if (vein == null && veinrooms != null) MyriadThunder.LOGGER.warn("No room on the plot for the vein rooms");
		for (int i = 0; i < 5; i++) {
			int n = i;
			must(plot, ex, v3 ? SectPieces.coreyard(n, body, seat, hidden) : BlueprintPieces.hall("coreyard" + n, 15, 13, 4, false, (p, lot) -> {
				p.bed(-3, 1, -9, Direction.SOUTH); p.set(3, 1, -8, seat); p.set(3, 1, -5, st(Blocks.CHEST));
				p.post("core", 0, 0, -1);
				p.zone("coreyard" + n, n < (hidden ? 2 : 1) ? "A core disciple's courtyard" : "A spare courtyard", -7, 0, -13, 7, 10, -1, Data.RANK_CORE, 0.2, 0);
			}), CORE, any);
		}
		must(plot, ex, v3 ? SectPieces.dining(CORE) : BlueprintPieces.dining(CORE), CORE, any);
		if (rule) { must(plot, ex, forge, CORE, any); must(plot, ex, alchemy, CORE, any); }   // C: the craft halls (an inner court lot when the core is full)

		/* ---- the residences ---- */
		must(plot, ex, leaderHall(v3, 27, 21, 6), HIGH, BlueprintPlot.LEADER, leaderHall(v3, 21, 17, 5));
		for (int i = 0; i < plot.spec.peaks; i++) {
			must(plot, ex, peak(v3, i, 19, 25, hidden, seat), HIGH, BlueprintPlot.PEAK, peak(v3, i, 15, 19, hidden, seat));
		}
		// the elders' retreats of a sect's own (Evergreen's tree hollows): the residences are full by now, so in the groves of the inner court
		if (ex != null) for (Piece h : ex.byPeaks(plot)) must(plot, ex, h, BlueprintPlot.INNER, BlueprintPlot.ANY);
		if (rule) must(plot, ex, vault, HIGH, BlueprintPlot.BACK);   // V: behind the leader and the elders
		must(plot, ex, BlueprintPieces.yard("cemetery", 19, 19, BlueprintKit.Mat.mix(Blocks.COARSE_DIRT, 3, Blocks.GRAVEL, 2, Blocks.PODZOL, 2).patches(4), (p, lot) -> {
			for (int x = -6; x <= 6; x += 4) for (int z = -15; z <= -5; z += 5) BlueprintShapes.sword(p.salt(x * 31L + z), x, 0, z, 8 + (int) (BlueprintKit.rnd(p.seed, x, 9, z) * 5), 1, 0.05, BlueprintShapes.Skin.of(st(Blocks.IRON_BLOCK)), BlueprintShapes.Skin.of(st(Blocks.SMOOTH_STONE)), BlueprintShapes.Skin.of(st(Blocks.DARK_OAK_PLANKS)), BlueprintShapes.Skin.of(st(Blocks.GOLD_BLOCK)));
			p.zone("cemetery", "The sword cemetery", -9, -1, -19, 9, 14, -1, Data.RANK_CORE, 0, 0);
		}), HIGH, BlueprintPlot.BACK);
		must(plot, ex, BlueprintPieces.yard("cliff", 15, 15, BlueprintKit.Mat.mix(Blocks.STONE, 4, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 2).patches(3), (p, lot) -> {
			p.set(0, 0, -8, st(Blocks.IRON_BARS)); p.set(0, 1, -8, st(Blocks.IRON_BARS)); p.set(0, 2, -8, st(Blocks.IRON_CHAIN));
			p.post("cliff", 2, 0, -8);
			p.zone("cliff", "The punishment cliff", -7, 0, -15, 7, 14, -1, Data.RANK_CORE, 0, 0);
		}), HIGH, BlueprintPlot.BACK);
		must(plot, ex, BlueprintPieces.of("abyss", 17, 17, (p, lot) -> {
			BlueprintTerrain.basin(p, Shape.ellipse(0, -9, 5, 5).rough(p.seed, 1, 4), 0, 5, null);
			for (int a = 0; a < 8; a++) p.set((int) Math.round(Math.cos(a * Math.PI / 4) * 7), 0, -9 + (int) Math.round(Math.sin(a * Math.PI / 4) * 7), st(Blocks.SOUL_LANTERN));
			p.post("abyss", 0, 0, -1);
			p.zone("abyss", "The sealed abyss", -8, -8, -17, 8, 10, -1, Data.RANK_GRAND, 0, 0);
		}), HIGH, BlueprintPlot.BACK);
		must(plot, ex, v3 ? SectPieces.dining(HIGH) : BlueprintPieces.dining(HIGH), HIGH, BlueprintPlot.BACK);
		for (int i = 0; i < 2; i++) must(plot, ex, BlueprintPieces.hall("grand" + i, 15, 13, 5, false, v3 ? SectPieces.grand(place("grand", "grand" + i, "A grand elder's pavilion", Data.RANK_GRAND, 0.5, 15, 13), 15, 13) : place("grand", "grand" + i, "A grand elder's pavilion", Data.RANK_GRAND, 0.5, 15, 13)), HIGH, BlueprintPlot.BACK);
		for (int i = 0; i < 3; i++) must(plot, ex, BlueprintPieces.hall("seclusion" + (i + 1), 11, 11, 4, false, v3 ? SectPieces.seclusion(place("ancestor", "seclusion" + (i + 1), "Seclusion cave", Data.RANK_ELDER, 0.9, 11, 11), 11, 11, i) : place("ancestor", "seclusion" + (i + 1), "Seclusion cave", Data.RANK_ELDER, 0.9, 11, 11)), HIGH, BlueprintPlot.BACK);

		if (ex != null) ex.place(plot, f);
		if (plot.spec.v < 15) SectPieces.markers(plot, f);   // (from plan generation 15 after the rest of the room, so no hall is set against one)

		/* ---- and the rest of the room: things to come upon ---- */
		List<Piece> small = new java.util.ArrayList<>(List.of(
			BlueprintPieces.pavilion("pavilion", v3 ? SectPieces.pavilion(BlueprintPieces.NOTHING) : BlueprintPieces.NOTHING), BlueprintPieces.pond("pond", 19, 15), BlueprintPieces.grove("grove", 21, 17),
			BlueprintPieces.garden("garden", 15, 13, BlueprintPieces.NOTHING), BlueprintPieces.yard("matyard", 13, 13, BlueprintPieces.YARD, (p, lot) -> BlueprintPieces.mats(p, 13, 13, BlueprintPieces.mat(0))),
			v3 ? SectPieces.dorm("outerdorm", 19, "outer", BlueprintPieces.NOTHING) : BlueprintPieces.dorm("outerdorm", 19, "outer", 3, BlueprintPieces.NOTHING), BlueprintPieces.grove("grove2", 15, 15), BlueprintPieces.pond("pond2", 15, 13),
			BlueprintPieces.hall("teahouse", 13, 11, 4, false, v3 ? SectPieces.teahouse(BlueprintPieces.NOTHING, 13, 11) : BlueprintPieces.NOTHING), BlueprintPieces.pavilion("pavilion2", v3 ? SectPieces.pavilion((p, lot) -> p.set(0, 0, -5, BlueprintPieces.mat(0))) : (p, lot) -> p.set(0, 0, -5, BlueprintPieces.mat(0)))));
		if (v3) { small.add(SectYards.farm("smallfarm", 15, 13, false)); small.add(SectYards.farm("smallfarm2", 15, 13, false)); }   // 2.4.9: two small plots in the outer filler
		// spirit arrays (S7, S8): a few in every court, in the court's colour; the gate arrays and pylons wait for the plot's path and wall accessors
		// the guardian arrays (S8): one beside the main way in each court, first, so the road passes them
		// generation 3 only: placing them moves every later lot, so a generation 2 plan (an old world's sect) must not have them
		if (plot.spec.v >= 3) {
			for (int t = OUTER; t <= HIGH; t++) plot.place(SectPieces.array(t, hidden, f.pal.id), t, BlueprintPlot.SPINE);
			plot.fill(OUTER, List.of(SectPieces.array(OUTER, hidden, f.pal.id)), 8);
			plot.fill(INNER, List.of(SectPieces.array(INNER, hidden, f.pal.id)), 6);
			plot.fill(CORE, List.of(SectPieces.array(CORE, hidden, f.pal.id)), 3);
			plot.fill(HIGH, List.of(SectPieces.array(HIGH, hidden, f.pal.id)), 5);
		}
		plot.fill(OUTER, small, 90);
		plot.fill(INNER, small.subList(0, 5), 24);
		plot.fill(CORE, small.subList(0, 2), 4);
		plot.fill(HIGH, small.subList(0, 4), 10);
		if (plot.spec.v >= 15) SectPieces.markers(plot, f);
	}

	/** † 2.4.50: how far apart the lanterns stand in the courts under the land (soul lanterns, so that no creature spawns there). */
	static final int UNDER_LAMPS = 6;
	/** † 2.4.52: and in Blood Moon's cavern, lanterns of 15 every 8. (Fable 79 B: a soul lantern gives 10, so on a grid of 10 the far corner was dark.) */
	static final int HALL_LAMPS = 8;
	/** Where a lantern may stand for a point of its grid: there, or the nearest bare ground within two. */
	static final int[][] NEAR = {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {2, 0}, {0, 2}, {-2, 0}, {0, -2}};

	/** A lantern for a point of the grid under a roof, on the nearest bare ground of the same roof. */
	static void lamp(BlueprintPlot plot, Frame f, int x, int z, BlockState lamp, java.util.function.BiPredicate<Integer, Integer> under) {
		for (int[] o : NEAR) {
			int xx = x + o[0], zz = z + o[1];
			if (plot.inSector(xx, zz) && plot.bare(xx, zz) && under.test(xx, zz)) { f.set(xx, plot.heightAt(xx, zz), zz, lamp); return; }
		}
	}

	/**
	 * 2.4.50: roof the courts that lie under the land (a sunken sect). Each such column is cut only a little above the
	 * highest thing built in it or near it (at least 7 over its ground), and a block of stone is planned there as its roof,
	 * so that loose rock above cannot fall in; the land's own rock stays above. Where the land is too low to roof a
	 * column, it is left open to the sky. Soul lanterns stand on the bare ground in a grid. Returns the columns roofed.
	 */
	static int cover(WorldData.Site s, BlueprintPlot plot, Frame f, Blueprint b) {
		com.myriadthunder.core.SectLand.Land l = SectCourts.land(s);
		if (l == null || plot.spec.shape == null) return 0;
		int W = 2 * plot.hx + 1, D = 2 * plot.hz + 1, roofed = 0;
		int[] need = new int[W * D];
		Arrays.fill(need, Integer.MIN_VALUE);
		boolean cavern = com.myriadthunder.core.SectForms.form(l) == com.myriadthunder.core.SectForms.Form.CAVERN;
		// († 2.4.52: lanterns in Blood Moon's cavern, whose hall is wide: a soul lantern's light does not reach between them)
		BlockState lamp = (cavern ? Blocks.LANTERN : Blocks.SOUL_LANTERN).defaultBlockState(), stone = Blocks.STONE.defaultBlockState();
		for (int z = -plot.hz; z <= plot.hz; z++) for (int x = -plot.hx; x <= plot.hx; x++) {
			if (cavern) lid(s, l, plot, f, b, x, z, lamp);
			if (!plot.covered(x, z)) continue;
			int g = plot.heightAt(x, z);
			int grid = cavern ? HALL_LAMPS : UNDER_LAMPS;
			if (Math.floorMod(x, grid) == 0 && Math.floorMod(z, grid) == 0) lamp(plot, f, x, z, lamp, plot::covered);
			int t = b.topY(f.bx(x, z), f.bz(x, z), f.oy + g + 48, f.oy + g);
			need[(x + plot.hx) + (z + plot.hz) * W] = Math.max(g + 7, t == Integer.MIN_VALUE ? g : t - f.oy + 3);
		}
		for (int z = -plot.hz; z <= plot.hz; z++) for (int x = -plot.hx; x <= plot.hx; x++) {
			if (need[(x + plot.hx) + (z + plot.hz) * W] == Integer.MIN_VALUE) continue;
			int c = Integer.MIN_VALUE;
			for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
				int xx = x + dx, zz = z + dz;
				if (xx >= -plot.hx && xx <= plot.hx && zz >= -plot.hz && zz <= plot.hz) c = Math.max(c, need[(xx + plot.hx) + (zz + plot.hz) * W]);
			}
			if (cavern) c = Math.max(c, (int) Math.floor(com.myriadthunder.core.SectForms.vault(l, x, z)) - s.y);   // 2.4.52: the cavern's hall of rock
			if (SectCourts.surface(s, l, x, z) < c + 6) continue;   // too little land over it to make a roof: open to the sky
			b.ceiling(f.bx(x, z), f.bz(x, z), c);
			if (b.get(f.bx(x, z), f.oy + c, f.bz(x, z)) == null) f.set(x, c, z, cavern && glow(plot, x, z) ? GLOW : stone);
			roofed++;
		}
		// 2.4.52: a fire sect's cave lodgings, cut into the steps of its volcano's north flank
		if (com.myriadthunder.core.SectForms.form(l) == com.myriadthunder.core.SectForms.Form.FLANK) {
			int n = lodgings(l, plot, f, b);
			if (SectAudit.ON) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] {}: {} cave lodgings in the flank", s.id, n);
		}
		return roofed;
	}

	/** † 2.4.52: at most this many cave lodgings in a fire sect's flank, this far apart at least; how high a step they need (room and rock over it). */
	static final int LODGINGS = 8, LODGE_APART = 14, LODGE_STEP = 9;

	/**
	 * 2.4.52: cave lodgings (the layout sheet's "room cut into a cliff face, door and window") in Heavenly Cauldron's and
	 * Phoenix Nirvana's north flank: wherever a court steps up 9 or more to the next, a room 3 wide, 4 high and 4 deep is
	 * cut into the step from the lower ground (its first two columns may stand out as a porch), walled in the volcano's
	 * dark brick, with a door, two windows, a mat, a chest and lanterns. Returns how many.
	 */
	static int lodgings(com.myriadthunder.core.SectLand.Land l, BlueprintPlot plot, Frame f, Blueprint b) {
		List<int[]> made = new java.util.ArrayList<>();
		BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), glass = Blocks.GLASS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
		int[][] dirs = {{0, -1}, {1, 0}, {-1, 0}, {0, 1}};
		Direction[] faces = {Direction.NORTH, Direction.EAST, Direction.WEST, Direction.SOUTH};
		int[] why = new int[4];
		for (int z = -plot.hz + 10; z <= plot.hz - 10 && made.size() < LODGINGS; z++) for (int x = -plot.hx + 10; x <= plot.hx - 10 && made.size() < LODGINGS; x++) {
			if (!com.myriadthunder.core.SectForms.flank(l, x, z) || !plot.inSector(x, z) || plot.tierAt(x, z) < BlueprintPlot.CORE || !plot.bare(x, z)) continue;
			boolean near = false;
			for (int[] m : made) near |= Math.max(Math.abs(m[0] - x), Math.abs(m[1] - z)) < LODGE_APART;
			if (near) continue;
			int g = plot.heightAt(x, z);
			for (int d = 0; d < 4; d++) {
				int ux = dirs[d][0], uz = dirs[d][1], vx = -uz, vz = ux;   // in, and across
				// a step of 9 or more straight ahead (the cell's middle at the third column in)
				if (plot.heightAt(x + 3 * ux, z + 3 * uz) < g + LODGE_STEP || !plot.inSector(x + 3 * ux, z + 3 * uz)) continue;
				why[0]++;
				boolean ok = true;
				// a landing before the door, level with it
				for (int a = -1; a <= 1 && ok; a++) { int xx = x + a * vx, zz = z + a * vz; ok = plot.inSector(xx, zz) && plot.bare(xx, zz) && plot.heightAt(xx, zz) == g; }
				if (!ok) continue;
				why[1]++;
				// the room and its walls (5 wide, 6 deep): from the third column in, under ground of the step above high enough to
				// leave rock over it; the first two may stand out of the step on the lower ground, as its porch
				for (int k = 1; k <= 6 && ok; k++) for (int a = -2; a <= 2 && ok; a++) {
					int xx = x + k * ux + a * vx, zz = z + k * uz + a * vz, h = plot.heightAt(xx, zz);
					ok = plot.undisturbed(xx, zz) && com.myriadthunder.core.SectForms.flank(l, xx, zz) && (h >= g + LODGE_STEP || k <= 2 && h == g && plot.bare(xx, zz));
				}
				if (!ok) continue;
				why[2]++;
				for (int k = 1; k <= 6 && ok; k++) for (int a = -2; a <= 2 && ok; a++) for (int y = g - 1; y <= g + 4 && ok; y++) ok = f.get(x + k * ux + a * vx, y, z + k * uz + a * vz) == null;
				if (!ok) continue;
				why[3]++;
				for (int k = 1; k <= 6; k++) for (int a = -2; a <= 2; a++) for (int y = g - 1; y <= g + 4; y++) {
					int xx = x + k * ux + a * vx, zz = z + k * uz + a * vz;
					boolean shell = k == 1 || k == 6 || Math.abs(a) == 2 || y == g - 1 || y == g + 4;
					f.set(xx, y, zz, shell ? wall : air);
				}
				Direction in = faces[d];
				BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, in);
				f.set(x + ux, g, z + uz, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
				f.set(x + ux, g + 1, z + uz, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
				f.set(x + ux - vx, g + 2, z + uz - vz, glass);
				f.set(x + ux + vx, g + 2, z + uz + vz, glass);
				f.set(x + 3 * ux, g, z + 3 * uz, BlueprintPieces.mat(1));
				f.set(x + 5 * ux - vx, g, z + 5 * uz - vz, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, in.getOpposite()));
				f.set(x + 5 * ux + vx, g, z + 5 * uz + vz, Blocks.LANTERN.defaultBlockState());
				f.set(x + 2 * ux + vx, g + 3, z + 2 * uz + vz, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
				int n = made.size();
				int ax = x + 2 * ux - vx, az = z + 2 * uz - vz, cx = x + 5 * ux + vx, cz = z + 5 * uz + vz;
				f.zone("lodge" + n, "A cave lodging", Math.min(ax, cx), g, Math.min(az, cz), Math.max(ax, cx), g + 3, Math.max(az, cz), com.myriadthunder.core.Data.RANK_CORE, 0.9, 0);
				made.add(new int[]{x, z});
				break;
			}
		}
		if (SectAudit.ON) com.myriadthunder.MyriadThunder.LOGGER.info("[audit] lodgings: steps {}, landings {}, ground {}, room {}", why[0], why[1], why[2], why[3]);
		return made.size();
	}

	/** † 2.4.52: the cavern's roof is set with shroomlight here and there, one block in about sixty. */
	static final BlockState GLOW = Blocks.SHROOMLIGHT.defaultBlockState();

	static boolean glow(BlueprintPlot plot, int x, int z) { return BlueprintKit.rnd(plot.seed, x * 7919 + z, 93, 0) < 1 / 60.0; }

	/**
	 * 2.4.52: a column of Blood Moon's roof over its lake (generation 3): rock from the underside up to the dome's top, its
	 * top turf as the land's round it, a little higher over anything built under it; lanterns on the bare ground and the
	 * decks under it, as in the courts under the land.
	 */
	static void lid(WorldData.Site s, com.myriadthunder.core.SectLand.Land l, BlueprintPlot plot, Frame f, Blueprint b, int x, int z, BlockState lamp) {
		double[] lid = com.myriadthunder.core.SectForms.lid(l, x, z);
		if (lid == null) return;
		int top = (int) Math.round(lid[1]) - s.y, under = (int) Math.floor(lid[0]) - s.y;
		int t = b.topY(f.bx(x, z), f.bz(x, z), f.oy + top, f.oy + com.myriadthunder.core.SectLand.SEA - 8 - s.y);
		if (t != Integer.MIN_VALUE) under = Math.max(under, t - f.oy + 3);
		if (under > top - 3) return;   // (nothing is built so high under the dome: if it were, it stands in the open)
		for (int y = under; y <= top; y++) {
			if (b.get(f.bx(x, z), f.oy + y, f.bz(x, z)) != null) continue;
			f.set(x, y, z, y == top ? Blocks.GRASS_BLOCK.defaultBlockState() : y >= top - 2 ? Blocks.DIRT.defaultBlockState() : y == under && glow(plot, x, z) ? GLOW : Blocks.STONE.defaultBlockState());
		}
		if (Math.floorMod(x, HALL_LAMPS) == 0 && Math.floorMod(z, HALL_LAMPS) == 0) lamp(plot, f, x, z, lamp, (xx, zz) -> !plot.covered(xx, zz) && com.myriadthunder.core.SectForms.lid(l, xx, zz) != null);
	}

	/** Trees, boulders and flowers on whatever ground is still bare. */
	static void plant(BlueprintPlot plot, Frame f) {
		Shape bare = new Shape() {
			public double sd(double x, double z) { int ix = (int) Math.round(x), iz = (int) Math.round(z); return plot.bare(ix, iz) && !plot.covered(ix, iz) ? -1 : 1; }
			public int[] box() { return new int[]{-plot.hx, -plot.hz, plot.hx, plot.hz}; }
		};
		Density clumps = Density.patches(plot.seed + 91, 34);
		BlueprintScatter.scatter(f, bare, 9, clumps.times(Density.flat(0.7)), 60, Placer.mixed(Placer.pine(7, 11), Placer.pine(6, 9), Placer.shade(4, 6)));
		BlueprintScatter.scatter(f, bare, 11, Density.flat(0.25), 60, Placer.rock(0.9, 2.2));
		BlueprintScatter.scatter(f, bare, 2, Density.patches(plot.seed + 92, 18).times(Density.flat(0.5)), 60,
			Placer.herb(BlueprintKit.Mat.mix(Blocks.SHORT_GRASS, 6, Blocks.FERN, 2, Blocks.DANDELION, 1, Blocks.POPPY, 1, Blocks.CORNFLOWER, 1)));
	}

	/** Cloud round the peaks and over the leader's court: entities, not blocks. */
	static void clouds(BlueprintPlot plot, Frame f) {
		for (Sector q : plot.sectors) {
			if (!q.peak && !q.leader || plot.covered(q.x, q.z)) continue;
			for (int k = 0; k < 3; k++) {
				double a = BlueprintKit.rnd(plot.seed, q.id, 80, k) * Math.PI * 2, r = 16 + BlueprintKit.rnd(plot.seed, q.id, 81, k) * 14;
				BlueprintIslands.cloud(f.salt(q.id * 7L + k), q.x + (int) (Math.cos(a) * r), q.level + 15 + k * 6, q.z + (int) (Math.sin(a) * r), 7 + k, 3.4, 5 + k);
			}
		}
	}
}
