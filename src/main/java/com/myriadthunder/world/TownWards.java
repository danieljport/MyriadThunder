package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Wares;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntConsumer;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * Towns, cities and the imperial capital at the size of the layout sheet (2.4.53, plan generation 16: new worlds only).
 *
 * A town of 2.4.52 and before was a flat square of 96 to 200 blocks. From plan generation 16 a town is laid out as
 * the sheet draws it: a small town inside a palisade (about 220 by 180), a town inside one wall (300 by 310) with its
 * river outside the west wall, a city inside an outer and an inner wall (600 by 670) with a river through it and
 * water gates, and the capital (880 by 1,260) in three wards along one axis, the palace precinct at the north end
 * under a mountain with the Imperial Altar up its stair, the Jade Canal, a moat and a harbour.
 *
 * Such a town follows the land rather than flattening it. Its land is surveyed (as a sect's is) before it is drawn;
 * the town keeps a share of the land's rise, smoothed so that no street climbs more than one block in three; the
 * squares, halls and courts that must be flat are levelled each at one height and the streets climb between them,
 * with half steps where they rise. Each house lot is levelled at the height of the street at its door, so lots step
 * down a slope on terraces of stone. Outside the walls the houses spill along the roads at the land's own height,
 * and fields, manors and hamlets fill the land round.
 *
 * Coordinates are the plan's own: (0, 0) the town's middle (the capital's Grand Market, over the undercity), the
 * main gate to the south (+z), as on the sheet. A town is never turned.
 */
public final class TownWards {
	private TownWards() {}

	/** The plan generation from which towns are drawn this way. */
	public static final int GEN = 16;
	/** 2.5.1.1: the plan generation from which every town holds family zones (small towns and towns too), named houses take them, and their compounds wear the house's colours. */
	public static final int HOUSES = 17;
	/**
	 * 2.5.1.2: plan generation 18: the families at the size the families design gives them: an established house in a compound of
	 * its own (56 by 56, ten to sixteen people), and every family home able to wear any sect's look (FamilyLooks).
	 */
	public static final int FULL = 18;
	/**
	 * 2.5.1.4: plan generation 19, the fixes of the Anping Town playtest (Daniel, 2026-11-25): the Town hall as a house of rooms
	 * (TownHalls), and the town's label held to the town (not the whole survey box).
	 */
	public static final int FIXES = 19;
	/**
	 * 2.5.1.6: plan generation 20: the great and major houses' estates beside their towns, family homes with no sect's mark
	 * on them (FamilyLooks.plain), banners near the colour of the sect a family is tied to (Families.banner), and the pond
	 * rim that no longer spills a spring of the land's own.
	 */
	public static final int ESTATES = 20;
	/**
	 * 2.5.1.7: plan generation 21: the Charter Courts on the Avenue of Seats, House Xuan's wing in the palace and the
	 * link streets in the palace ward. Every capital change is behind s.planV >= CHARTER; nothing else may test it (D-G2).
	 */
	public static final int CHARTER = 21;
	/** The survey's spacing (as a sect's). */
	static final int STEP = 12;
	/** The steepest a street may climb, and how much of the land's rise a town keeps †. */
	static final double SLOPE = 1.0 / 3, KEEP = 0.6;
	public static final int SMALL = 0, TOWN = 1, CITY = 2, CAPITAL = 3;
	/** Each kind's ground from its middle: x0, z0, x1, z1. */
	static final int[][] BOX = {{-180, -180, 180, 180}, {-260, -250, 250, 250}, {-470, -480, 470, 480}, {-720, -1300, 720, 450}};
	/** Each kind's gates for roads: {x, z, dx, dz}, the way out through each. The capital's north gate leads only to the altar. */
	static final int[][][] GATES = {
		{{0, -90, 0, -1}, {0, 90, 0, 1}, {-110, 0, -1, 0}, {110, 0, 1, 0}},
		{{0, -150, 0, -1}, {0, 160, 0, 1}, {150, 20, 1, 0}},
		{{0, -340, 0, -1}, {0, 330, 0, 1}, {-300, -60, -1, 0}, {300, -60, 1, 0}},
		{{0, 218, 0, 1}, {-440, -322, -1, 0}, {440, -322, 1, 0}}};
	/** What a compound slot is near, for the house whose seat text asks for it (2.5.1.3). */
	static final int AT_CENTRE = 1, AT_MARKET = 2, AT_GATE = 4, AT_EDGE = 8, AT_WATER = 16, AT_QUIET = 32, AT_FACING = 64;
	/**
	 * 2.5.1.3 (plan generation 18): where each kind of town has room for an established house's own compound, 56 by 56:
	 * {x0, z0, x1, z1, the side its gate faces (0 south, 1 west, 2 north, 3 east), what it is near}. Each was checked cell by
	 * cell against the kind's plan: on the town's own ground, clear of every way, gate, wall, hall and water, its gate onto a
	 * street the town's gates reach. Slots 0 and 1 of a small town and 2 and 3 of a town or city open onto the two ends of one
	 * street, for Yin and Yang. The capital has none: no established house is seated there.
	 */
	static final int[][][] COMPOUNDS = {
		{{6, -72, 61, -17, 1, 0}, {-61, -72, -6, -17, 3, 0}},
		{{-127, 56, -72, 111, 2, AT_MARKET | AT_FACING}, {8, -45, 63, 10, 0, AT_CENTRE | AT_MARKET}, {-145, -45, -90, 10, 0, AT_WATER | AT_EDGE | AT_QUIET | AT_FACING}, {85, -45, 140, 10, 0, AT_GATE | AT_EDGE}},
		{{93, -290, 148, -235, 2, AT_MARKET | AT_CENTRE | AT_FACING}, {20, 178, 75, 233, 2, AT_WATER | AT_QUIET}, {-280, -122, -225, -67, 0, AT_GATE | AT_EDGE}, {225, -122, 280, -67, 0, AT_GATE | AT_EDGE}},
		{}};
	/**
	 * 2.5.1.7 (plan generation 21, D-C1, D-C3): the six Charter Courts on the north side of the Avenue of Seats (the cross
	 * avenue, z -328 to -316), 48 by 29 each, their gates facing south onto it at x 35, -35, 89, -89, 143 and -143: {x0, z0,
	 * x1, z1}, inner to outer, east before west, in the Pillars' data order. Frozen (D-G4): measured in the capital's port,
	 * every cell ground before the fills, no family lot lost.
	 */
	static final int[][] CHARTER_SLOTS = {{12, -357, 59, -329}, {-59, -357, -12, -329}, {66, -357, 113, -329}, {-113, -357, -66, -329}, {120, -357, 167, -329}, {-167, -357, -120, -329}};
	/** The Pillars of the Charter, one to each slot of CHARTER_SLOTS (the data's charter.pillars order). */
	public static final String[] PILLARS = {"thunder", "sword", "furnace", "verdant", "frost", "ironmountain"};
	/** Each Pillar's court, by slot (the data's charter.pillars[].court, approved lore of 2026-11-23). */
	public static final String[] COURTS = {"The Oath Court", "The Court of Arms", "The Dispensary Court", "The Spring House", "The Quiet Court", "The Bearers' Yard"};
	/** The cross avenue's name (D-C2), a zone only. */
	static final String AVENUE_NAME = "The Avenue of Seats";
	/** 2.5.1.7 (D-X1): House Xuan's wing, "The Inner Court", in the palace's free band east of the terraces: {x0, z0, x1, z1}, its gate on the west side. */
	static final int[] WING = {92, -958, 168, -808};
	static final String WING_NAME = "The Inner Court";
	/** The wing's three halls, north to south: {x0, z0, x1, z1}, doors to the west, onto the wing's court. */
	static final int[][] WING_HALLS = {{120, -945, 160, -931}, {120, -890, 160, -876}, {120, -835, 160, -821}};
	/** The link streets (D-C10) from the palace flanks' homes to the middle ward's craft strips: {x0, z0, x1, z1}. */
	static final int[][] LINKS = {{334, -565, 436, -561}, {-436, -565, -334, -561}};

	/** The two slots of each kind whose gates share one street: Yin's, then Yang's (Yin west, Yang east, as in plan generation 17). */
	static final int[][] PAIR_SLOTS = {{1, 0}, {2, 3}, {2, 3}, {}};
	/** What each established house's seat text asks its compound to be near, first and second wish. */
	static final java.util.Map<String, int[]> WISH = java.util.Map.of(
		"hu", new int[]{AT_FACING, AT_CENTRE}, "fu", new int[]{AT_WATER, AT_MARKET}, "du", new int[]{AT_CENTRE, AT_MARKET}, "kong", new int[]{AT_QUIET, AT_CENTRE},
		"bao", new int[]{AT_GATE, AT_EDGE}, "rong", new int[]{AT_EDGE, AT_QUIET}, "sheng", new int[]{AT_WATER, AT_MARKET}, "ding", new int[]{AT_QUIET, AT_EDGE},
		"tan", new int[]{AT_QUIET, AT_CENTRE});
	/** How many established houses' compounds a kind of town holds. */
	static int compounds(int kind) { return COMPOUNDS[kind].length; }

	/** How many people of the town's own each kind may have as villagers in its houses, and merchants at its stalls. */
	static final int[] VILLAGERS = {10, 16, 30, 60}, MERCHANTS = {6, 8, 12, 16};

	public static boolean is(WorldData.Site s) { return s != null && s.planV >= GEN && ("capital".equals(s.kind) || "city".equals(s.kind)); }

	public static int kind(WorldData.Site s) { return "capital".equals(s.kind) ? CAPITAL : Math.max(SMALL, Math.min(CITY, s.size)); }

	/** Set a town's ground about its middle (s.x, s.z). */
	static void box(WorldData.Site s) {
		int[] b = BOX[kind(s)];
		s.x0 = s.x + b[0] - Blueprint.MARGIN; s.z0 = s.z + b[1] - Blueprint.MARGIN;
		s.x1 = s.x + b[2] + Blueprint.MARGIN; s.z1 = s.z + b[3] + Blueprint.MARGIN;
	}

	/** Where to look for land for a kind: the middle of its ground from its own middle {dx, dz}, and half its larger side. */
	static int[] probe(int k) {
		int[] b = BOX[k];
		return new int[]{(b[0] + b[2]) / 2, (b[1] + b[3]) / 2, Math.max(b[2] - b[0], b[3] - b[1]) / 2};
	}

	/** The gate a road to another place leaves by: {x, z, dx, dz} in the world. */
	public static int[] gate(WorldData.Site s, WorldData.Site to) {
		int[] best = null;
		double bd = -2;
		double ax = to.x - s.x, az = to.z - s.z, l = Math.max(1, Math.hypot(ax, az));
		for (int[] g : GATES[kind(s)]) {
			double d = (g[2] * ax + g[3] * az) / l;
			if (d > bd) { bd = d; best = g; }
		}
		return new int[]{s.x + best[0], s.z + best[1], best[2], best[3]};
	}

	/* ------------------------------------------------------------------ the survey */

	private static final java.util.concurrent.ExecutorService LAND = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Myriad Thunder town surveys");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		return t;
	});

	/** The land under a town's ground every STEP blocks, from the generator only (any thread may call it). */
	static int[] heights(ServerLevel lv, int x, int z, int k) {
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		int[] b = BOX[k];
		int nx = (b[2] - b[0]) / STEP + 1, nz = (b[3] - b[1]) / STEP + 1, sea = lv.getSeaLevel();
		int[] h = new int[nx * nz];
		for (int j = 0; j < nz; j++) for (int i = 0; i < nx; i++)
			h[i + j * nx] = Math.max(sea + 1, gen.getBaseHeight(x + b[0] + i * STEP, z + b[1] + j * STEP, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs));
		return h;
	}

	static CompletableFuture<int[]> surveySoon(ServerLevel lv, WorldData.Site s) {
		int x = s.x, z = s.z, k = kind(s);
		return CompletableFuture.supplyAsync(() -> heights(lv, x, z, k), LAND);
	}

	static void survey(ServerLevel lv, WorldData.Site s) { surveyed(s, heights(lv, s.x, s.z, kind(s))); }

	/** Take a survey in: the town's level is the land at its middle (the median within 48 blocks), the rest is kept as rise and fall about it. */
	static void surveyed(WorldData.Site s, int[] h) {
		int[] b = BOX[kind(s)];
		int nx = (b[2] - b[0]) / STEP + 1, nz = h.length / nx, i0 = -b[0] / STEP, j0 = -b[1] / STEP;
		List<Integer> near = new ArrayList<>();
		for (int j = Math.max(0, j0 - 4); j <= Math.min(nz - 1, j0 + 4); j++) for (int i = Math.max(0, i0 - 4); i <= Math.min(nx - 1, i0 + 4); i++) near.add(h[i + j * nx]);
		Collections.sort(near);
		s.y = near.get(near.size() / 2);
		short[] rel = new short[h.length];
		for (int i = 0; i < h.length; i++) rel[i] = (short) (h[i] - s.y);
		s.reliefN = nx;
		s.relief = rel;
		int[] sorted = h.clone();
		Arrays.sort(sorted);
		MyriadThunder.LOGGER.info("The land of {}: level {}, from {} to {}", s.id, s.y, sorted[0], sorted[sorted.length - 1]);
	}

	/** The land's height at a place of the plan, over the town's level (bilinear between the survey's heights). */
	static double relief(WorldData.Site s, double x, double z) {
		if (s.relief == null) return 0;
		int[] b = BOX[kind(s)];
		int nx = s.reliefN, nz = s.relief.length / nx;
		double fx = Math.max(0, Math.min(nx - 1.001, (x - b[0]) / STEP)), fz = Math.max(0, Math.min(nz - 1.001, (z - b[1]) / STEP));
		int i = (int) fx, j = (int) fz;
		double a = s.relief[i + j * nx], c = s.relief[i + 1 + j * nx], d = s.relief[i + (j + 1) * nx], e = s.relief[i + 1 + (j + 1) * nx];
		return (a + (c - a) * (fx - i)) * (1 - (fz - j)) + (d + (e - d) * (fx - i)) * (fz - j);
	}

	/* ------------------------------------------------------------------ the plan */

	public static Blueprint build(WorldData.Site s) { return new Plan(s).draw(); }

	/** What a column is used for. */
	static final byte FREE = 0, GROUND = 1, STREET = 2, AVENUE = 3, LOT = 4, WALL = 5, WATER = 6, SPECIAL = 7, ROAD = 8, FIELD = 9, MOUNT = 10;

	/** Ground that must lie flat at one height: rectangles and bands along lines. */
	static final class Flat {
		final List<int[]> rects = new ArrayList<>();
		final List<double[]> segs = new ArrayList<>();
		double c = Double.NaN;
		int ax, az;
		boolean natural;

		double dist(double x, double z) {
			double best = 1e9;
			for (int[] r : rects) {
				double dx = Math.max(0, Math.max(r[0] - x, x - r[2])), dz = Math.max(0, Math.max(r[1] - z, z - r[3]));
				best = Math.min(best, Math.hypot(dx, dz));
			}
			for (double[] g : segs) best = Math.min(best, Math.max(0, seg(g, x, z) - g[4]));
			return best;
		}

		/** The least distance to another flat (a little short where bands are sampled, so that heights stay consistent). */
		double dist(Flat o) {
			double best = 1e9;
			for (int[] a : rects) for (int[] r : o.rects) {
				double dx = Math.max(0, Math.max(r[0] - a[2], a[0] - r[2])), dz = Math.max(0, Math.max(r[1] - a[3], a[1] - r[3]));
				best = Math.min(best, Math.hypot(dx, dz));
			}
			for (double[] g : segs) best = Math.min(best, sample(g, o) - 4);
			for (double[] g : o.segs) best = Math.min(best, sample(g, this) - 4);
			return Math.max(0, best);
		}

		static double sample(double[] g, Flat o) {
			double len = Math.hypot(g[2] - g[0], g[3] - g[1]), best = 1e9;
			int n = Math.max(1, (int) (len / 4));
			for (int i = 0; i <= n; i++) best = Math.min(best, o.dist(g[0] + (g[2] - g[0]) * i / n, g[1] + (g[3] - g[1]) * i / n) - g[4]);
			return best;
		}

		int[] bbox() {
			int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
			for (int[] r : rects) { x0 = Math.min(x0, r[0]); z0 = Math.min(z0, r[1]); x1 = Math.max(x1, r[2]); z1 = Math.max(z1, r[3]); }
			for (double[] g : segs) {
				x0 = Math.min(x0, (int) Math.floor(Math.min(g[0], g[2]) - g[4])); z0 = Math.min(z0, (int) Math.floor(Math.min(g[1], g[3]) - g[4]));
				x1 = Math.max(x1, (int) Math.ceil(Math.max(g[0], g[2]) + g[4])); z1 = Math.max(z1, (int) Math.ceil(Math.max(g[1], g[3]) + g[4]));
			}
			return new int[]{x0, z0, x1, z1};
		}
	}

	static double seg(double[] g, double x, double z) {
		double vx = g[2] - g[0], vz = g[3] - g[1], l2 = vx * vx + vz * vz;
		double t = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - g[0]) * vx + (z - g[1]) * vz) / l2));
		return Math.hypot(x - g[0] - t * vx, z - g[1] - t * vz);
	}

	record Wall(int x0, int z0, int x1, int z1, int h, int thick, Pal p, boolean towers, boolean ellipse) {}
	/** A gate: type 0 a town's main gate (the sect engine's great gate), 1 an inner gate, 2 a small gatehouse, 3 the palisade's. */
	record Gate(int x, int z, boolean alongX, int type, Pal p) {
		int half() { return switch (type) { case 0 -> 12; case 1 -> 7; default -> 5; }; }
		int deep() { return switch (type) { case 0 -> 3; case 1, 2 -> 2; default -> 1; }; }
	}
	record Special(int x0, int z0, int x1, int z1, Flat flat, IntConsumer draw) {}
	/** A house lot: its corner, which way its door faces (the street), and what stands on it. */
	static final class Lot { int ax, az, y; Direction face; int mix; boolean out; }
	static final int RES = 0, CRAFT = 1, FAMILYROW = 2, SUBURB = 3;

	static final class Plan {
		final WorldData.Site s;
		final int k;
		final Blueprint b;
		final Random r;
		final int X0, Z0, X1, Z1, W, D;
		final byte[] use;
		final boolean[] wallAt, bridge;
		float[] fr, nat;
		short[] g;
		/** Heights given outright (roads outside the walls, the altar stair): Short.MIN_VALUE where none. */
		short[] over;
		final List<Flat> flats = new ArrayList<>();
		final List<Wall> walls = new ArrayList<>();
		final List<Gate> gates = new ArrayList<>();
		final List<Special> specials = new ArrayList<>();
		final List<Lot> lots = new ArrayList<>();
		final List<int[]> roads = new ArrayList<>();          // {x0, z0, x1, z1, gx, gz}: a road out of a gate
		final List<int[]> lamps = new ArrayList<>();
		/** 2.5.1.3: the family zone in each compound slot (-1: none), the side its gate faces, and the forecourts before the gates. */
		final int[] compFam = {-1, -1, -1, -1}, compSide = new int[4];
		final List<int[]> fores = new ArrayList<>();
		Flat water;
		int villagers, merchants;
		final Pal wallPal = TownPlan.cityWall();
		final BlockState street, avenue, path, grass = st(Blocks.GRASS_BLOCK);
		int mason;

		Plan(WorldData.Site s) {
			this.s = s;
			this.k = kind(s);
			int[] bx = BOX[k];
			X0 = bx[0]; Z0 = bx[1]; X1 = bx[2]; Z1 = bx[3];
			W = X1 - X0 + 1; D = Z1 - Z0 + 1;
			b = Blueprint.wild(s.x, s.y, s.z, X0, Z0, X1, Z1, s.seed);
			r = new Random(s.seed ^ 0x70A2D5L);
			use = new byte[W * D];
			wallAt = new boolean[W * D];
			bridge = new boolean[W * D];
			street = st(k >= CITY ? Blocks.COBBLESTONE : Blocks.PACKED_MUD);
			avenue = st(Blocks.STONE_BRICKS);
			path = st(Blocks.DIRT_PATH);
			villagers = VILLAGERS[k];
			merchants = MERCHANTS[k];
		}

		int idx(int x, int z) { return (x - X0) + (z - Z0) * W; }
		boolean in(int x, int z) { return x >= X0 && x <= X1 && z >= Z0 && z <= Z1; }
		byte use(int x, int z) { return in(x, z) ? use[idx(x, z)] : FREE; }
		void mark(int x0, int z0, int x1, int z1, byte u, boolean overAll) {
			for (int z = Math.max(z0, Z0); z <= Math.min(z1, Z1); z++) for (int x = Math.max(x0, X0); x <= Math.min(x1, X1); x++) {
				int i = idx(x, z);
				if (use[i] == WATER) { if (u == AVENUE || u == STREET || u == ROAD) bridge[i] = true; continue; }
				if (overAll || use[i] == FREE || use[i] == GROUND) use[i] = u;
			}
		}

		/* -------------------------------------------------------------- registering the layout */

		Flat flat(int x0, int z0, int x1, int z1) {
			Flat f = new Flat();
			f.rects.add(new int[]{x0, z0, x1, z1});
			f.ax = (x0 + x1) / 2; f.az = (z0 + z1) / 2;
			flats.add(f);
			return f;
		}

		void special(int x0, int z0, int x1, int z1, IntConsumer draw) {
			Flat f = flat(x0, z0, x1, z1);
			specials.add(new Special(x0, z0, x1, z1, f, draw));
			mark(x0, z0, x1, z1, SPECIAL, true);
		}

		/** A special out in the fields: levelled at the land's own height there. */
		void outSpecial(int x0, int z0, int x1, int z1, IntConsumer draw) {
			special(x0, z0, x1, z1, draw);
			specials.get(specials.size() - 1).flat.natural = true;
		}

		void rectWall(int x0, int z0, int x1, int z1, int h, int thick, Pal p, boolean towers) {
			walls.add(new Wall(x0, z0, x1, z1, h, thick, p, towers, false));
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
				if (x >= x0 + thick && x <= x1 - thick && z >= z0 + thick && z <= z1 - thick) continue;
				if (!in(x, z)) continue;
				int i = idx(x, z);
				wallAt[i] = true;
				if (use[i] != WATER) use[i] = WALL;
			}
			if (towers) for (int sx = 0; sx < 2; sx++) for (int sz = 0; sz < 2; sz++) {
				int cx = sx == 0 ? x0 + thick / 2 : x1 - thick / 2, cz = sz == 0 ? z0 + thick / 2 : z1 - thick / 2;
				flat(cx - 6, cz - 6, cx + 6, cz + 6);
			}
		}

		/** Mark the inside of a rectangle as the town's ground. */
		void inside(int x0, int z0, int x1, int z1) {
			mark(x0, z0, x1, z1, GROUND, false);
			bx0 = Math.min(bx0, x0); bz0 = Math.min(bz0, z0); bx1 = Math.max(bx1, x1); bz1 = Math.max(bz1, z1);
		}
		/** 2.5.1.4: the walled ground's extent, as far as inside() has marked it (the town's own label is held to this and a margin). */
		int bx0 = Integer.MAX_VALUE, bz0 = Integer.MAX_VALUE, bx1 = Integer.MIN_VALUE, bz1 = Integer.MIN_VALUE;

		/** A gate: a flat floor, the way paved through, the wall opened. (x, z) is the gate's middle, in the middle of the wall. */
		void gate(int x, int z, boolean alongX, int type, Pal p) {
			Gate gt = new Gate(x, z, alongX, type, p);
			gates.add(gt);
			int a = gt.half() + 2, c = gt.deep() + 4;
			int x0 = alongX ? x - a : x - c, x1 = alongX ? x + a : x + c, z0 = alongX ? z - c : z - a, z1 = alongX ? z + c : z + a;
			flat(x0, z0, x1, z1);
			for (int zz = z0; zz <= z1; zz++) for (int xx = x0; xx <= x1; xx++) {
				if (!in(xx, zz)) continue;
				int i = idx(xx, zz);
				boolean open = alongX ? Math.abs(xx - x) <= gt.half() && Math.abs(zz - z) <= gt.deep() : Math.abs(zz - z) <= gt.half() && Math.abs(xx - x) <= gt.deep();
				if (open) { wallAt[i] = false; if (use[i] != WATER) use[i] = AVENUE; }
				else if (!wallAt[i] && use[i] != WATER) use[i] = AVENUE;
			}
		}

		void avenue(int x0, int z0, int x1, int z1) { mark(x0, z0, x1, z1, AVENUE, false); }

		/** A road out of a gate to the edge of the ground: levelled near the gate, at the land's own height further out. */
		void road(int gx, int gz, int dx, int dz, int half) {
			int x0, z0, x1, z1;
			if (dx != 0) { x0 = dx > 0 ? gx : X0; x1 = dx > 0 ? X1 : gx; z0 = gz - half; z1 = gz + half; }
			else { z0 = dz > 0 ? gz : Z0; z1 = dz > 0 ? Z1 : gz; x0 = gx - half; x1 = gx + half; }
			roads.add(new int[]{x0, z0, x1, z1, gx, gz});
			mark(x0, z0, x1, z1, ROAD, false);
		}

		/** Water along a line through points {x, z, ...}, half a width across: one level for all the town's water. */
		void channel(double hw, int... pts) {
			if (water == null) { water = new Flat(); water.ax = pts[0]; water.az = pts[1]; flats.add(water); }
			for (int i = 0; i + 3 < pts.length; i += 2) water.segs.add(new double[]{pts[i], pts[i + 1], pts[i + 2], pts[i + 3], hw});
			markWater();
		}

		void basin(int x0, int z0, int x1, int z1) {
			if (water == null) { water = new Flat(); water.ax = (x0 + x1) / 2; water.az = (z0 + z1) / 2; flats.add(water); }
			water.rects.add(new int[]{x0, z0, x1, z1});
			markWater();
		}

		void markWater() {
			int[] bb = water.bbox();
			for (int z = Math.max(bb[1] - 4, Z0); z <= Math.min(bb[3] + 4, Z1); z++) for (int x = Math.max(bb[0] - 4, X0); x <= Math.min(bb[2] + 4, X1); x++) {
				double d = water.dist(x, z);
				int i = idx(x, z);
				// the water itself, never within six of the ground's edge (so that it never meets land the plan leaves), and banks of three
				boolean edge = x < X0 + 6 || x > X1 - 6 || z < Z0 + 6 || z > Z1 - 6;
				if (d <= 0 && !edge) { use[i] = WATER; }
				else if (d <= 3 && use[i] == FREE) use[i] = GROUND;
			}
		}

		/** A circle of water (a pond). */
		void pond(int cx, int cz, int rad) {
			if (water == null) { water = new Flat(); water.ax = cx; water.az = cz; flats.add(water); }
			water.segs.add(new double[]{cx, cz, cx, cz, rad});
			markWater();
		}

		/**
		 * House lots over a rectangle of a ward: rows of blocks two lots deep with a back lane, a street between the rows
		 * and every four lots across. Only ground that nothing else uses is taken.
		 */
		void fill(int x0, int z0, int x1, int z1, int mix) {
			int LOT = TownPlan.LOT;
			for (int bz = z0; bz + 43 <= z1 + 5; bz += 39) {
				// the street along the top of the row
				for (int x = x0; x <= x1; x++) for (int z = bz; z <= bz + 4; z++) if (in(x, z) && use[idx(x, z)] == GROUND) use[idx(x, z)] = STREET;
				if (bz + 43 <= z1) for (int x = x0; x <= x1; x++) for (int z = bz + 39; z <= bz + 43; z++) if (in(x, z) && use[idx(x, z)] == GROUND) use[idx(x, z)] = STREET;
				for (int bx = x0; bx + 4 <= x1; bx += 75) {
					for (int z = bz; z <= Math.min(z1, bz + 43); z++) for (int x = bx; x <= bx + 4; x++) if (in(x, z) && use[idx(x, z)] == GROUND) use[idx(x, z)] = STREET;
					for (int i = 0; i < 4; i++) {
						int ax = bx + 5 + i * (LOT + 2);
						if (ax + LOT - 1 > x1) break;
						lot(ax, bz + 5, Direction.NORTH, mix);
						if (bz + 43 <= z1) lot(ax, bz + 23, Direction.SOUTH, mix == FAMILYROW ? FAMILYROW : mix);
					}
				}
			}
		}

		boolean lot(int ax, int az, Direction face, int mix) {
			int LOT = TownPlan.LOT;
			for (int z = az - 1; z <= az + LOT; z++) for (int x = ax - 1; x <= ax + LOT; x++) {
				if (!in(x, z)) return false;
				byte u = use[idx(x, z)];
				boolean edge = z == az - 1 || z == az + LOT || x == ax - 1 || x == ax + LOT;
				if (u == GROUND || (edge && (u == STREET || u == AVENUE))) continue;
				return false;
			}
			Lot l = new Lot();
			l.ax = ax; l.az = az; l.face = face; l.mix = mix;
			lots.add(l);
			mark(ax, az, ax + LOT - 1, az + LOT - 1, LOT_U, true);
			return true;
		}
		static final byte LOT_U = LOT;

		/** Lots along a road outside the walls, both sides, from a distance out to a distance. */
		void suburb(int gx, int gz, int dx, int dz, int from, int to, int half) {
			int LOT = TownPlan.LOT;
			for (int t = from; t + LOT <= to; t += LOT + 3) for (int side = -1; side <= 1; side += 2) {
				if (r.nextInt(5) == 0) continue;
				int ax, az;
				Direction face;
				if (dx != 0) {
					int x = gx + dx * t;
					ax = dx > 0 ? x : x - LOT + 1;
					az = side < 0 ? gz - half - LOT : gz + half + 1;
					face = side < 0 ? Direction.SOUTH : Direction.NORTH;
				} else {
					int z = gz + dz * t;
					az = dz > 0 ? z : z - LOT + 1;
					ax = side < 0 ? gx - half - LOT : gx + half + 1;
					face = side < 0 ? Direction.EAST : Direction.WEST;
				}
				if (outLot(ax, az, face)) lots.get(lots.size() - 1).mix = SUBURB;
			}
		}

		boolean outLot(int ax, int az, Direction face) {
			int LOT = TownPlan.LOT;
			for (int z = az; z < az + LOT; z++) for (int x = ax; x < ax + LOT; x++) {
				if (!in(x, z) || x < X0 + 10 || x > X1 - 10 || z < Z0 + 10 || z > Z1 - 10) return false;
				if (use[idx(x, z)] != FREE) return false;
				if (relief(s, x, z) + s.y <= 64) return false;   // not on the shore or in the water
			}
			Lot l = new Lot();
			l.ax = ax; l.az = az; l.face = face; l.out = true;
			lots.add(l);
			mark(ax, az, ax + LOT - 1, az + LOT - 1, LOT_U, true);
			return true;
		}

		/* -------------------------------------------------------------- heights */

		void heights() {
			int nx = s.reliefN, nz = s.relief.length / nx;
			double[] v = new double[nx * nz];
			for (int i = 0; i < v.length; i++) v[i] = KEEP * s.relief[i];
			for (int pass = 0; pass < 2; pass++) v = smooth(v, nx, nz);
			lipschitz(v, nx, nz, STEP * SLOPE);
			fr = new float[W * D];
			nat = new float[W * D];
			float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				double fx = Math.max(0, Math.min(nx - 1.001, (double) (x - X0) / STEP)), fz = Math.max(0, Math.min(nz - 1.001, (double) (z - Z0) / STEP));
				int i = (int) fx, j = (int) fz;
				double a = v[i + j * nx], c = v[i + 1 + j * nx], d = v[i + (j + 1) * nx], e = v[i + 1 + (j + 1) * nx];
				float f = (float) ((a + (c - a) * (fx - i)) * (1 - (fz - j)) + (d + (e - d) * (fx - i)) * (fz - j));
				int q = idx(x, z);
				fr[q] = f;
				nat[q] = (float) relief(s, x, z);
				lo = Math.min(lo, f); hi = Math.max(hi, f);
			}
			// each flat's height: its own (or the land's, out in the fields), kept within reach of those set before it
			for (int n = 0; n < flats.size(); n++) {
				Flat f = flats.get(n);
				if (Double.isNaN(f.c)) f.c = Math.round(f.natural ? nat[idx(clampX(f.ax), clampZ(f.az))] : fr[idx(clampX(f.ax), clampZ(f.az))]);
				double l = -1e9, h = 1e9;
				for (int m = 0; m < n; m++) {
					Flat o = flats.get(m);
					double d = f.dist(o) * SLOPE;
					l = Math.max(l, o.c - d); h = Math.min(h, o.c + d);
				}
				f.c = Math.max(Math.ceil(l), Math.min(Math.floor(h), f.c));
			}
			float[] t = fr.clone();
			for (Flat f : flats) {
				double reach = Math.max(hi - f.c, f.c - lo) / SLOPE + 2;
				int[] bb = f.bbox();
				int x0 = Math.max(X0, (int) (bb[0] - reach)), x1 = Math.min(X1, (int) (bb[2] + reach)), z0 = Math.max(Z0, (int) (bb[1] - reach)), z1 = Math.min(Z1, (int) (bb[3] + reach));
				for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
					int i = idx(x, z);
					double d = f.dist(x, z) * SLOPE;
					if (t[i] < f.c - d) t[i] = (float) (f.c - d);
					else if (t[i] > f.c + d) t[i] = (float) (f.c + d);
				}
			}
			g = new short[W * D];
			for (int i = 0; i < g.length; i++) g[i] = (short) Math.round(t[i]);
			over = new short[W * D];
			Arrays.fill(over, Short.MIN_VALUE);
			// roads out of the gates: the town's height at the gate, the land's further out
			for (int[] rd : roads) {
				int gy = g[idx(clampX(rd[4]), clampZ(rd[5]))];
				for (int z = rd[1]; z <= rd[3]; z++) for (int x = rd[0]; x <= rd[2]; x++) {
					if (!in(x, z)) continue;
					int i = idx(x, z);
					if (use[i] != ROAD) continue;
					double tt = Math.min(1, Math.max(0, (Math.abs(x - rd[4]) + Math.abs(z - rd[5]) - 6) / 60.0));
					over[i] = (short) Math.round(gy * (1 - tt) + nat[i] * tt);
				}
			}
		}

		int clampX(int x) { return Math.max(X0, Math.min(X1, x)); }
		int clampZ(int z) { return Math.max(Z0, Math.min(Z1, z)); }

		/** The height a column is levelled at. */
		int h(int x, int z) {
			int i = idx(clampX(x), clampZ(z));
			return over[i] != Short.MIN_VALUE ? over[i] : g[i];
		}

		static double[] smooth(double[] v, int nx, int nz) {
			double[] o = new double[v.length];
			for (int j = 0; j < nz; j++) for (int i = 0; i < nx; i++) {
				double s = 0; int n = 0;
				for (int dj = -1; dj <= 1; dj++) for (int di = -1; di <= 1; di++) {
					int a = i + di, c = j + dj;
					if (a < 0 || c < 0 || a >= nx || c >= nz) continue;
					s += v[a + c * nx]; n++;
				}
				o[i + j * nx] = s / n;
			}
			return o;
		}

		/** Make the land no steeper than s a step: the mean of the highest such land under it and the lowest over it. */
		static void lipschitz(double[] v, int nx, int nz, double s) {
			double[] lo = v.clone(), up = v.clone();
			double sd = s * Math.sqrt(2);
			for (int pass = 0; pass < 2; pass++) {
				for (int j = 0; j < nz; j++) for (int i = 0; i < nx; i++) {
					int q = i + j * nx;
					if (i > 0) { lo[q] = Math.min(lo[q], lo[q - 1] + s); up[q] = Math.max(up[q], up[q - 1] - s); }
					if (j > 0) {
						lo[q] = Math.min(lo[q], lo[q - nx] + s); up[q] = Math.max(up[q], up[q - nx] - s);
						if (i > 0) { lo[q] = Math.min(lo[q], lo[q - nx - 1] + sd); up[q] = Math.max(up[q], up[q - nx - 1] - sd); }
						if (i < nx - 1) { lo[q] = Math.min(lo[q], lo[q - nx + 1] + sd); up[q] = Math.max(up[q], up[q - nx + 1] - sd); }
					}
				}
				for (int j = nz - 1; j >= 0; j--) for (int i = nx - 1; i >= 0; i--) {
					int q = i + j * nx;
					if (i < nx - 1) { lo[q] = Math.min(lo[q], lo[q + 1] + s); up[q] = Math.max(up[q], up[q + 1] - s); }
					if (j < nz - 1) {
						lo[q] = Math.min(lo[q], lo[q + nx] + s); up[q] = Math.max(up[q], up[q + nx] - s);
						if (i < nx - 1) { lo[q] = Math.min(lo[q], lo[q + nx + 1] + sd); up[q] = Math.max(up[q], up[q + nx + 1] - sd); }
						if (i > 0) { lo[q] = Math.min(lo[q], lo[q + nx - 1] + sd); up[q] = Math.max(up[q], up[q + nx - 1] - sd); }
					}
				}
			}
			for (int q = 0; q < v.length; q++) v[q] = (lo[q] + up[q]) / 2;
		}

		/* -------------------------------------------------------------- drawing */

		Blueprint draw() {
			b.kerb = true;
			if (s.planV < FIXES) b.zone("town", s.name, X0, -40, Z0, X1, 140, Z1, -1, 0, 0);
			assignCompounds();
			switch (k) {
				case SMALL -> small();
				case TOWN -> town();
				case CITY -> city();
				default -> capital();
			}
			// 2.5.1.4 (plan generation 19): the label "Anping Town" held to the walls and the streets just outside them, not the whole survey box
			// (a quarter of a mile of fields and hillside round it read as the town)
			if (s.planV >= FIXES && bx0 <= bx1) b.zone("town", s.name, Math.max(X0, bx0 - 24), -40, Math.max(Z0, bz0 - 24), Math.min(X1, bx1 + 24), 140, Math.min(Z1, bz1 + 24), -1, 0, 0);
			if (s.relief == null) { s.relief = new short[((X1 - X0) / STEP + 1) * ((Z1 - Z0) / STEP + 1)]; s.reliefN = (X1 - X0) / STEP + 1; }
			heights();
			for (Lot l : lots) {
				int LOT = TownPlan.LOT;
				int fx = l.face == Direction.EAST ? l.ax + LOT : l.face == Direction.WEST ? l.ax - 1 : l.ax + LOT / 2;
				int fz = l.face == Direction.SOUTH ? l.az + LOT : l.face == Direction.NORTH ? l.az - 1 : l.az + LOT / 2;
				l.y = h(fx, fz);
			}
			// each lot is level at its front street's height (gh is the first air above the ground; a kitchen garden's water ran out of a sloping lot)
			for (Lot l : lots) for (int z = l.az; z < l.az + TownPlan.LOT; z++) for (int x = l.ax; x < l.ax + TownPlan.LOT; x++)
				if (in(x, z) && use[idx(x, z)] == LOT) g[idx(x, z)] = (short) l.y;
			mason = b.strata((wx, wy, wz, depth) -> ((wx * 31 + wy * 17 + wz * 13) & 7) == 0 ? st(Blocks.MOSSY_STONE_BRICKS) : st(Blocks.STONE_BRICKS));
			mountain();
			groundPass();
			ease();
			waterCells();
			steps();
			wallsDraw();
			for (Gate gt : gates) gateDraw(gt);
			for (Special sp : specials) sp.draw().accept((int) sp.flat().c);
			lotsDraw();
			for (int[] l : lamps) if (s.planV < FULL || !inFore(l[0], l[1])) b.lamp(l[0], h(l[0], l[1]), l[1], wallPal);
			fields();
			furnishAll();
			turf();
			if (System.getenv("MT_PLOTMAP") != null) picture();
			MyriadThunder.LOGGER.info("Drew {} ({}): {} lots, {} flats, {} gates", s.id, new String[]{"small town", "town", "city", "capital"}[k], lots.size(), flats.size(), gates.size());
			return b.finish();
		}

		void groundPass() {
			BlockState bed = st(Blocks.GRAVEL), wallTop = st(Blocks.STONE_BRICKS);
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z);
				byte u = use[i];
				if (u == FREE || u == FIELD || u == MOUNT) continue;
				if (u == WATER) { b.column(x, z, (int) water.c - 3, bed, mason); continue; }
				if (u == ROAD && over[i] != Short.MIN_VALUE && Math.abs(over[i] - nat[i]) < 0.5f && !nearLevelled(x, z)) { b.drape(x, z, path); continue; }
				BlockState top = switch (u) {
					case STREET -> street;
					case AVENUE -> avenue;
					case ROAD -> path;
					case WALL -> wallTop;
					case SPECIAL -> st(Blocks.POLISHED_ANDESITE);
					default -> grass;
				};
				b.column(x, z, h(x, z), top, mason);
			}
		}

		boolean nearLevelled(int x, int z) {
			for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
				byte u = use(x + dx, z + dz);
				if (u != FREE && u != FIELD && u != ROAD) return true;
			}
			return false;
		}

		/** The land round what the plan levels is eased towards it over twenty blocks (from plan generation 19, see {@link #easeFine}). */
		void ease() {
			if (s.planV >= FIXES) { easeFine(); return; }
			final int E = 20;
			int[] dist = new int[W * D];
			short[] src = new short[W * D];
			Arrays.fill(dist, Integer.MAX_VALUE);
			ArrayDeque<Integer> q = new ArrayDeque<>();
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z);
				if (!b.levelled(x, z)) continue;
				dist[i] = 0; src[i] = (short) b.gh(x, z);
				q.add(i);
			}
			while (!q.isEmpty()) {
				int i = q.poll();
				int x = i % W + X0, z = i / W + Z0;
				if (dist[i] >= E) continue;
				for (int dd = 0; dd < 4; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					if (!in(xx, zz)) continue;
					int j = idx(xx, zz);
					if (dist[j] != Integer.MAX_VALUE || b.levelled(xx, zz) || b.top(xx, zz) != null) continue;
					dist[j] = dist[i] + 1; src[j] = src[i];
					q.add(j);
					b.ease(xx, zz, src[i], dist[j] / (double) E);
				}
			}
			reach = dist;
		}

		/**
		 * 2.5.1.4 (plan generation 19): the land round what the plan levels is eased back to its own height over as long a bank as the cut needs,
		 * about two blocks across for each block it climbs or falls (twenty across at least, 56 at most), so that it does not stand as a sheer wall
		 * of earth and stone. Where banks from two kinds of ground meet (a gate road and a wall, say) a column takes the one that bends it most, so that
		 * a short bank never ends beside a long one that has not finished. The reach that the fields keep clear of is the whole of the eased bank.
		 */
		void easeFine() {
			final int E = 20, EMAX = 56, NONE = Integer.MAX_VALUE;
			int n = W * D;
			int[] dist = new int[n], len = new int[n];
			short[] src = new short[n];
			double[] dev = new double[n];
			boolean[] queued = new boolean[n];
			Arrays.fill(dist, NONE);
			ArrayDeque<Integer> q = new ArrayDeque<>();
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z);
				if (!b.levelled(x, z)) continue;
				dist[i] = 0; src[i] = (short) b.gh(x, z);
				q.add(i); queued[i] = true;
			}
			while (!q.isEmpty()) {
				int i = q.poll();
				queued[i] = false;
				int x = i % W + X0, z = i / W + Z0;
				if (dist[i] >= EMAX - 1) continue;
				for (int dd = 0; dd < 4; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					if (!in(xx, zz)) continue;
					int j = idx(xx, zz);
					if (dist[j] == 0 || b.levelled(xx, zz) || b.top(xx, zz) != null) continue;
					int d = dist[i] + 1, l = (int) Math.min(EMAX, Math.max(E, Math.ceil(Math.abs(nat[j] - src[i]) * 2.2)));
					// a bank is no longer than the way to the plan's edge and the margin beyond it, where Chunk.rim finishes it (it used to end in a cliff there)
					l = Math.min(l, d + Math.min(Math.min(xx - X0, X1 - xx), Math.min(zz - Z0, Z1 - zz)) + Blueprint.MARGIN);
					if (d >= l) continue;
					double bend = Math.abs(nat[j] - src[i]) * (1 - d / (double) l);
					if (dist[j] != NONE && bend <= dev[j]) continue;
					dist[j] = d; len[j] = l; src[j] = src[i]; dev[j] = bend;
					if (!queued[j]) { q.add(j); queued[j] = true; }
				}
			}
			for (int j = 0; j < n; j++) if (dist[j] > 0 && dist[j] != NONE) b.ease(j % W + X0, j / W + Z0, src[j], dist[j] / (double) len[j]);
			reach = dist;
		}
		int[] reach;

		void waterCells() {
			if (water == null) return;
			int c = (int) water.c;
			BlockState w = st(Blocks.WATER), deck = st(Blocks.STONE_BRICKS), rail = st(Blocks.STONE_BRICK_WALL);
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z);
				if (use[i] != WATER) continue;
				b.set(x, c - 3, z, w); b.set(x, c - 2, z, w);
				// the banks are built solid beside the water, down to its bed: a cave the cut opens there would drain it
				for (int dd = 0; dd < 4; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					if (!in(xx, zz) || use[idx(xx, zz)] == WATER) continue;
					for (int y = c - 4; y <= c - 2; y++) b.set(xx, y, zz, deck);
				}
				if (bridge[i]) {
					b.set(x, c - 1, z, deck);
					// a rail where the bridge's edge meets the water
					boolean edge = false;
					for (int dd = 0; dd < 4; dd++) {
						int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
						if (in(xx, zz) && use[idx(xx, zz)] == WATER && !bridge[idx(xx, zz)]) edge = true;
					}
					if (edge && !wallAt[i]) b.set(x, c, z, rail);
				}
			}
			if (s.planV >= TownWards.ESTATES) bankKerb(deck);
		}

		/**
		 * Plan generation 20 (ESTATES): a spring of the land's own above the town, which had not yet run when its chunk was
		 * made, runs down the eased slope to the lowest ground the plan cut, over the bank and into the water; a second draw
		 * then clears its water off the bank and Job.kerb turns what lies beside the bank to stone (town_cauldron). So where a
		 * bank column meets eased ground on the high side (the land it is eased towards stands at or above the bank's surface;
		 * water cannot run uphill into the bank, so the low side is left open), the eased column takes a kerb of stone from the
		 * bank's surface to two blocks above it, or up to the eased ground where that lies higher, so that it reads as a
		 * retaining edge (its foot anchored down to firm ground): the water held behind it lies only beside eased ground,
		 * which no draw touches again.
		 */
		void bankKerb(BlockState st) {
			int[] top = new int[W * D];
			Arrays.fill(top, Integer.MIN_VALUE);
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z);
				if (use[i] != GROUND || !b.levelled(x, z) || water.dist(x, z) > 3) continue;
				int g = b.gh(x, z);
				for (int dd = 0; dd < 4; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					if (!in(xx, zz) || b.levelled(xx, zz) || b.top(xx, zz) != null) continue;
					int j = idx(xx, zz);
					if (nat[j] < g) continue;   // the land lies below the bank's surface here
					top[j] = Math.max(top[j], g + 1);
				}
			}
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				int i = idx(x, z), t = top[i];
				if (t == Integer.MIN_VALUE) continue;
				// the eased ground's surface as the job will lay it (Job.rim, with the survey's land): the kerb's top is flush with it where it lies higher
				int k = b.idx(x, z), f = b.easeF == null ? 0 : b.easeF[k];
				int hi = f == 0 ? t : Math.max(t, (int) Math.round(b.easeH[k] + (nat[i] - b.easeH[k]) * f / (double) b.easeSteps()) - 1);
				b.anchor(x, t - 2, z, st);
				for (int y = t - 1; y <= hi; y++) b.set(x, y, z, st);
			}
		}

		/** Half steps where a street climbs a block. */
		void steps() {
			for (int z = Z0 + 1; z < Z1; z++) for (int x = X0 + 1; x < X1; x++) {
				int i = idx(x, z);
				byte u = use[i];
				if (u != STREET && u != AVENUE && u != ROAD) continue;
				if (!b.levelled(x, z)) continue;
				int hh = b.gh(x, z);
				boolean up = false;
				for (int dd = 0; dd < 4; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					byte v = use[idx(xx, zz)];
					if ((v == STREET || v == AVENUE || v == ROAD) && b.levelled(xx, zz) && b.gh(xx, zz) == hh + 1) up = true;
				}
				if (!up) continue;
				Block slab = u == AVENUE ? Blocks.STONE_BRICK_SLAB : u == ROAD ? Blocks.MUD_BRICK_SLAB : k >= CITY ? Blocks.COBBLESTONE_SLAB : Blocks.MUD_BRICK_SLAB;
				b.set(x, hh, z, st(slab));
			}
		}

		void wallsDraw() {
			for (Wall wl : walls) {
				Pal p = wl.p;
				for (int z = wl.z0; z <= wl.z1; z++) for (int x = wl.x0; x <= wl.x1; x++) {
					if (!in(x, z) || !wallAt[idx(x, z)]) continue;
					if (wl.ellipse) {
						// the palisade: logs, a fence along the top every other post
						int y = b.gh(x, z);
						b.fill(x, y, z, x, y + wl.h - 1, z, st(Blocks.SPRUCE_LOG));
						if (((x + z) & 1) == 0) b.set(x, y + wl.h, z, st(Blocks.SPRUCE_FENCE));
						continue;
					}
					if (x >= wl.x0 + wl.thick && x <= wl.x1 - wl.thick && z >= wl.z0 + wl.thick && z <= wl.z1 - wl.thick) continue;
					boolean outer = x == wl.x0 || x == wl.x1 || z == wl.z0 || z == wl.z1;
					if (use[idx(x, z)] == WATER) {
						int c = (int) water.c;
						for (int y = c - 1; y <= c + wl.h - 1; y++) b.set(x, y, z, y <= c + 1 ? st(Blocks.IRON_BARS) : p.wall());
						b.set(x, c + wl.h, z, st(p.rfull()));
						continue;
					}
					int y = b.gh(x, z);
					for (int yy = y; yy < y + wl.h; yy++) b.set(x, yy, z, yy == y ? p.base() : p.wall());
					b.set(x, y + wl.h, z, st(p.rfull()));
					if (outer && ((x + z) & 1) == 0) b.set(x, y + wl.h + 1, z, st(p.rslab()));
				}
				if (wl.towers) for (int sx = 0; sx < 2; sx++) for (int sz = 0; sz < 2; sz++) {
					int cx = sx == 0 ? wl.x0 + wl.thick / 2 : wl.x1 - wl.thick / 2, cz = sz == 0 ? wl.z0 + wl.thick / 2 : wl.z1 - wl.thick / 2;
					int y = h(cx, cz);
					for (int z = cz - 4; z <= cz + 4; z++) for (int x = cx - 4; x <= cx + 4; x++) {
						boolean shell = Math.abs(x - cx) == 4 || Math.abs(z - cz) == 4;
						for (int yy = y; yy < y + wl.h + 4; yy++) b.set(x, yy, z, yy == y ? p.base() : shell ? ((yy - y) % 6 == 3 && (x == cx || z == cz) ? st(p.fence()) : p.wall()) : yy == y + wl.h ? p.floor() : Blueprint.AIR);
					}
					b.roof(cx - 6, cz - 6, cx + 6, cz + 6, y + wl.h + 4, p, -1);
					BlueprintStyle.seal(b, cx - 4, cz - 4, cx + 4, cz + 4, y + wl.h + 3, p, false);
				}
			}
		}

		void gateDraw(Gate gt) {
			int y = b.gh(gt.x, gt.z);
			switch (gt.type) {
				case 0 -> b.greatGate(gt.x, gt.z, y, gt.alongX, gt.p, true, true);
				case 1 -> b.greatGate(gt.x, gt.z, y, gt.alongX, gt.p, false, true);
				case 2 -> b.gate(gt.x, gt.z, y, 3, gt.alongX, gt.p);
				default -> {
					// the palisade's gate: two posts and a lintel of logs
					for (int s = -1; s <= 1; s += 2) {
						int px = gt.alongX ? gt.x + s * 4 : gt.x, pz = gt.alongX ? gt.z : gt.z + s * 4;
						b.fill(px, y, pz, px, y + 6, pz, st(Blocks.SPRUCE_LOG));
						b.set(gt.alongX ? px : px + 1, y + 4, gt.alongX ? pz + 1 : pz, Blueprint.hanging(Blocks.LANTERN));
					}
					for (int o = -4; o <= 4; o++) b.set(gt.alongX ? gt.x + o : gt.x, y + 6, gt.alongX ? gt.z : gt.z + o, Blueprint.axis(Blocks.SPRUCE_LOG, gt.alongX ? Direction.Axis.X : Direction.Axis.Z));
				}
			}
			// two guards outside every way into the town
			if (gt.type != 1) {
				int ox = gt.alongX ? 0 : Integer.signum(gt.x) * (gt.deep() + 3), oz = gt.alongX ? Integer.signum(gt.z == 0 ? 1 : gt.z) * (gt.deep() + 3) : 0;
				int sx = gt.alongX ? 4 : 0, sz = gt.alongX ? 0 : 4;
				b.post("guard", gt.x + ox - sx, y, gt.z + oz - sz);
				b.post("guard", gt.x + ox + sx, y, gt.z + oz + sz);
			}
		}

		void lotsDraw() {
			int houses = 0;
			for (Lot l : lots) if (l.mix != FAMILYROW) houses++;
			int every = Math.max(1, houses / Math.max(1, villagers));
			int fam = 0, n = 0, inns = 0;
			List<String> offs = k == CAPITAL ? List.of() : TownOffices.offices(s);
			int oi = 0;
			// offices and the tournament ground on the lots nearest the middle
			List<Lot> byNear = new ArrayList<>(lots);
			byNear.removeIf(l -> l.out);
			byNear.sort((a, c) -> Integer.compare(Math.abs(a.ax + 8) + Math.abs(a.az + 8), Math.abs(c.ax + 8) + Math.abs(c.az + 8)));
			java.util.Set<Lot> taken = new java.util.HashSet<>();
			if (!byNear.isEmpty()) { Lot t = byNear.get(0); taken.add(t); tourney(t); }
			if (k != SMALL && s.planV >= FULL && !offs.isEmpty() && nextTo(offs.get(0), byNear, taken)) oi = 1;
			if (k != SMALL) for (Lot l : byNear) {
				if (oi >= offs.size()) break;
				if (taken.contains(l)) continue;
				taken.add(l);
				office(offs.get(oi++), l);
			}
			// 2.5.1.1 (plan generation 17): which lot each family zone takes, chosen before the houses are drawn
			java.util.Map<Lot, Integer> famAt = s.planV >= HOUSES ? famLots(taken) : null;
			for (Lot l : lots) {
				if (taken.contains(l)) continue;
				n++;
				int people = n % every == 0 ? 1 : 0;
				Pal p = TownPlan.house(n);
				if (famAt != null ? famAt.containsKey(l) : l.mix == FAMILYROW && l.face == Direction.SOUTH && fam < s.families) {
					if (famAt != null) house(l, famAt.get(l));
					else TownPlan.family(b, l.ax + 8, l.az + 8, l.y, SectPlan.pal(new String[]{"thunder", "sword", "cauldron", "bagua", "furnace"}[fam % 5]), "family" + fam, Direction.SOUTH);
					fam++;
				} else if (!l.out && r.nextInt(5) == 0) shop(l, p, people);
				else {
					TownPlan.house(b, l.ax, l.az, l.y, p, l.face, r, people);
					if (l.mix == CRAFT) {
						Block[] tools = {Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.SMITHING_TABLE, Blocks.LOOM, Blocks.STONECUTTER, Blocks.CAULDRON};
						b.set(l.ax + 2, l.y, l.az + 2, st(tools[r.nextInt(tools.length)]));
						b.set(l.ax + 13, l.y, l.az + 2, st(Blocks.BARREL));
					}
				}
			}
			// families the rows did not take go on whatever south-facing lots are left: none here (the zones are read in order)
		}

		/**
		 * 2.5.1.1 (plan generation 17): a lot a family may take. In a city or the capital the family rows' south-facing lots,
		 * as before; in a town or small town, which have no family rows, its south-facing house lots inside the walls.
		 */
		boolean famLot(Lot l) {
			if (l.face != Direction.SOUTH || l.out) return false;
			return l.mix == FAMILYROW || k <= TOWN && l.mix == RES;
		}

		/**
		 * 2.5.1.1: the lot of each family zone, 0 to families - 1: the family lots in order, except that the second of a pair
		 * stands where its seat text puts it from the first (Families.PAIR_WAY): at the far end of the same street, or two
		 * streets away. Deterministic: lists in order, no randomness.
		 */
		java.util.Map<Lot, Integer> famLots(java.util.Set<Lot> taken) {
			List<Lot> el = new ArrayList<>();
			for (Lot l : lots) if (!taken.contains(l) && famLot(l)) el.add(l);
			java.util.Map<Lot, Integer> at = new java.util.HashMap<>();
			Lot[] byFam = new Lot[Math.max(0, s.families)];
			int next = 0;
			for (int f = 0; f < s.families; f++) {
				if (compOf(f) >= 0) continue;   // 2.5.1.3: an established house in its own compound takes no lot as well
				String seat = seatOf(f);
				Integer way = com.myriadthunder.core.Families.PAIR_WAY.get(seat);
				Lot first = f > 0 && way != null && seatOf(f - 1).equals(com.myriadthunder.core.Families.mate(seat)) ? byFam[f - 1] : null;
				Lot pick = null;
				if (first != null) {
					long best = Long.MAX_VALUE;
					for (Lot l : el) {
						if (at.containsKey(l)) continue;
						int dx = Math.abs(l.ax - first.ax), dz = Math.abs(l.az - first.az);
						long cost = way == 1 ? (dz == 0 ? -dx : Long.MAX_VALUE) : Math.abs(dz - 78) * 4L + dx;   // 78: two rows of lots, two streets
						if (cost < best) { best = cost; pick = l; }
					}
				}
				// the first of a pair: Yin takes the west end of the street with the longest run of free family lots, so that
				// Yang can take its east end; a cadet branch takes the first lot with a free one two streets away
				Integer then = f + 1 < s.families ? com.myriadthunder.core.Families.PAIR_WAY.get(seatOf(f + 1)) : null;
				if (pick == null && then != null && seat.equals(com.myriadthunder.core.Families.mate(seatOf(f + 1)))) {
					int bestRun = -1;
					for (Lot l : el) {
						if (at.containsKey(l)) continue;
						if (then == 1) {
							int far = -1;
							for (Lot o : el) if (o != l && !at.containsKey(o) && o.az == l.az && o.ax > l.ax) far = Math.max(far, o.ax - l.ax);
							if (far > bestRun) { bestRun = far; pick = l; }
						} else {
							boolean two = false;
							for (Lot o : el) if (!at.containsKey(o) && Math.abs(Math.abs(o.az - l.az) - 78) <= 1) { two = true; break; }
							if (two) { pick = l; break; }
						}
					}
				}
				if (pick == null) {
					while (next < el.size() && at.containsKey(el.get(next))) next++;
					if (next < el.size()) pick = el.get(next);
				}
				if (pick == null) break;   // no lot left: the zone is not drawn (the caps keep well inside the family lots)
				at.put(pick, f);
				byFam[f] = pick;
			}
			return at;
		}

		String seatOf(int f) { return s.seats != null && f < s.seats.size() ? s.seats.get(f) : ""; }

		/** 2.5.1.1: family zone fam on this lot: a named house in its own colours and palette, or a procedural family as before. */
		void house(Lot l, int fam) {
			Pal p = lookPal(fam);
			if (p == null) {
				Pal np = SectPlan.pal(new String[]{"thunder", "sword", "cauldron", "bagua", "furnace"}[fam % 5]);
				if (s.planV >= ESTATES) np = FamilyLooks.plain(np);
				TownPlan.house(b, l.ax + 8, l.az + 8, l.y, np, "family" + fam, null, null);
				// 2.5.1.6: a nameless family flies a banner too, of a soft colour drawn at random (Daniel 2026-11-25)
				if (s.planV >= ESTATES) TownPlan.flags(b, l.ax + 8, l.az + 8, l.y, net.minecraft.world.item.DyeColor.valueOf(com.myriadthunder.core.Banners.wild(1, new java.util.Random(s.seed * 31 + fam ^ 0xF1A65L)).toUpperCase(java.util.Locale.ROOT)));
				return;
			}
			String seat = seatOf(fam);
			String label = com.myriadthunder.core.Families.houseOf(seat) != null ? com.myriadthunder.core.Families.seatName(seat) : null;
			TownPlan.house(b, l.ax + 8, l.az + 8, l.y, p, "family" + fam, label, p.accent());
		}

		/** A named seat's look split into {palette, dye}, or null for a procedural family. */
		String[] look(int fam) {
			String look = s.looks != null && fam < s.looks.size() ? s.looks.get(fam) : "";
			String[] lk = look.split(":", 2);
			return seatOf(fam).isEmpty() || lk.length < 2 ? null : lk;
		}

		/**
		 * 2.5.1.1: the look of a named seat's home (its palette with its dye for the accent), or null for a procedural family. From
		 * plan generation 18 any sect's look (FamilyLooks), and the Yin under grey tiles: the Taiji Sword Palace's look, which
		 * they borrow, has a white roof, and the data's Yin house is "grey-roofed" beside the Yang's white.
		 */
		Pal lookPal(int fam) {
			String[] lk = look(fam);
			if (lk == null) return null;
			net.minecraft.world.item.DyeColor dye;
			try { dye = net.minecraft.world.item.DyeColor.valueOf(lk[1].toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException e) { dye = net.minecraft.world.item.DyeColor.WHITE; }
			Pal p = s.planV >= FULL && !lk[0].equals("white") ? FamilyLooks.pal(lk[0]) : SectPlan.pal(lk[0]);
			com.myriadthunder.core.Families.House hs = com.myriadthunder.core.Families.houseOf(seatOf(fam));
			if (lk[0].equals("white")) p = new Pal(Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB, Blocks.QUARTZ_BLOCK, p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), dye);   // Yang's white roof
			else if (s.planV >= FULL && hs != null && hs.id.equals("yin")) p = new Pal(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), dye);
			else p = new Pal(p.rs(), p.rslab(), p.rfull(), p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), dye);
			if (s.planV >= ESTATES) p = FamilyLooks.plain(p);   // the sect's colours without its marks (Daniel 2026-11-25)
			return p;
		}

		/* -------------------------------------------------------------- 2.5.1.3: established houses' compounds */

		/** The compound slot family zone fam stands in, or -1. */
		int compOf(int fam) {
			for (int i = 0; i < compounds(k); i++) if (compFam[i] == fam) return i;
			return -1;
		}

		/**
		 * Which established house takes which slot (plan generation 18; pure, no randomness): Yin and Yang first, on the two
		 * slots at the ends of one street (in a small town both gates turned north onto it); then each other house, in zone
		 * order, the first free slot near what its seat text names, else its second wish, else any free slot. A house with no
		 * slot keeps a family lot as in plan generation 17.
		 */
		void assignCompounds() {
			if (s.planV < FULL || compounds(k) == 0) return;
			List<Integer> est = new ArrayList<>();
			for (int f = 0; f < s.families; f++) if (com.myriadthunder.core.Families.established(seatOf(f))) est.add(f);
			if (est.isEmpty()) return;
			int yin = -1, yang = -1;
			for (int f : est) if (com.myriadthunder.core.Families.PAIRS.containsKey(seatOf(f))) { yin = f; break; }
			if (yin >= 0) for (int f : est) if (seatOf(f).equals(com.myriadthunder.core.Families.mate(seatOf(yin)))) { yang = f; break; }
			if (yin >= 0 && yang >= 0 && PAIR_SLOTS[k].length == 2) {
				int a = PAIR_SLOTS[k][0], c = PAIR_SLOTS[k][1];
				compFam[a] = yin; compFam[c] = yang;
				compSide[a] = k == SMALL ? 2 : COMPOUNDS[k][a][4];
				compSide[c] = k == SMALL ? 2 : COMPOUNDS[k][c][4];
			}
			for (int f : est) {
				if (compOf(f) >= 0) continue;
				com.myriadthunder.core.Families.House hs = com.myriadthunder.core.Families.houseOf(seatOf(f));
				int[] w = WISH.getOrDefault(hs.id, new int[]{AT_EDGE, AT_QUIET});
				int slot = freeSlot(w[0]);
				if (slot < 0) slot = freeSlot(w[1]);
				if (slot < 0) slot = freeSlot(0);
				if (slot < 0) { MyriadThunder.LOGGER.warn("No compound slot for {} in {}; it keeps a family lot", seatOf(f), s.name); continue; }
				compFam[slot] = f;
				compSide[slot] = COMPOUNDS[k][slot][4];
			}
		}

		/** The first free slot near this (0: any). */
		int freeSlot(int trait) {
			for (int i = 0; i < compounds(k); i++) if (compFam[i] < 0 && (trait == 0 || (COMPOUNDS[k][i][5] & trait) != 0)) return i;
			return -1;
		}

		/** How far the forecourt runs out from a slot's gate: two to the avenue in a small town, seven to the street for the pair, else one. */
		int foreDepth(int slot) { return k == SMALL ? (compSide[slot] == 2 ? 7 : 2) : 1; }

		/** The forecourt before a slot's gate, {x0, z0, x1, z1}: eleven wide, joining the gate to its street. */
		int[] fore(int slot) { return HouseCompound.rect(COMPOUNDS[k][slot], compSide[slot], 22, HouseCompound.S + 1, 32, HouseCompound.S + foreDepth(slot)); }

		/** The cell before a slot's gate, {x, z}. */
		int[] front(int slot) { return HouseCompound.at(COMPOUNDS[k][slot], compSide[slot], 27, HouseCompound.S + 1); }

		boolean inFore(int x, int z) {
			for (int[] r : fores) if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) return true;
			return false;
		}

		/** Whether every cell of a rectangle is the town's own free ground. */
		boolean open(int[] r) {
			for (int z = r[1]; z <= r[3]; z++) for (int x = r[0]; x <= r[2]; x++) {
				if (!in(x, z)) return false;
				byte u = use[idx(x, z)];
				if (u != GROUND && u != FREE) return false;
			}
			return true;
		}

		/**
		 * Reserve the used slots before the lots are laid (plan generation 18): each a flat of its own with its forecourt, drawn by
		 * HouseCompound; in a small town a lane from the street the slot cuts to the next one, so that no lot is left without a
		 * way. A slot not clear (never on the checked layouts) is given up, and its house keeps a family lot.
		 */
		void reserveCompounds() {
			if (s.planV < FULL) return;
			for (int i = 0; i < compounds(k); i++) {
				if (compFam[i] < 0) continue;
				int[] c = COMPOUNDS[k][i], fo = fore(i);
				if (!open(c) || !open(fo)) {
					MyriadThunder.LOGGER.warn("Compound slot {} of {} is not clear; {} keeps a family lot", i, s.name, seatOf(compFam[i]));
					compFam[i] = -1;
					continue;
				}
				int slot = i;
				special(c[0], c[1], c[2], c[3], y -> drawCompound(slot, y));
				specials.get(specials.size() - 1).flat().rects.add(fo);
				mark(fo[0], fo[1], fo[2], fo[3], AVENUE, false);
				fores.add(fo);
				if (k == SMALL) {
					if (i == 0) mark(62, -45, 65, -2, STREET, false); else mark(-65, -45, -62, -2, STREET, false);
				}
			}
		}

		/** Draw the compound in a slot: the house's look, an outer wall by its trade, its sect friend's roofs. */
		void drawCompound(int slot, int y) {
			int fam = compFam[slot];
			String seat = seatOf(fam);
			Pal p = lookPal(fam);
			String[] lk = look(fam);
			com.myriadthunder.core.Families.House hs = com.myriadthunder.core.Families.houseOf(seat);
			Block face = switch (hs.archetype == null ? "" : hs.archetype) {
				case "stone_fort" -> Blocks.STONE_BRICKS;
				case "foundry" -> Blocks.SMOOTH_SANDSTONE;
				case "memorial" -> Blocks.CALCITE;
				default -> null;
			};
			Pal outer = face == null ? p : new Pal(p.rs(), p.rslab(), p.rfull(), p.pillar(), st(face), p.base(), p.floor(), p.beam(), p.fence(), p.accent());
			BlueprintRoofs.Style roofs = SectLayouts.roofs("white".equals(lk[0]) ? "taijisword" : lk[0]);
			int[] c = COMPOUNDS[k][slot];
			HouseCompound.draw(b, c[0], c[1], c[2], c[3], compSide[slot], y, p, outer, roofs, seat, fam, p.accent(), com.myriadthunder.core.Families.seatName(seat));
		}

		/**
		 * An established house whose seat text stands it next to a sect's office (Families.NEXT_TO: the Hu beside the Tiger-Crane
		 * Dojo): that office takes the free lot nearest the compound's gate. True if it did.
		 */
		boolean nextTo(String office, List<Lot> byNear, java.util.Set<Lot> taken) {
			for (int i = 0; i < compounds(k); i++) {
				if (compFam[i] < 0) continue;
				com.myriadthunder.core.Families.House hs = com.myriadthunder.core.Families.houseOf(seatOf(compFam[i]));
				if (hs == null || !office.equals(com.myriadthunder.core.Families.NEXT_TO.get(hs.id))) continue;
				int[] fr = front(i);
				Lot best = null;
				int bd = Integer.MAX_VALUE;
				for (Lot l : byNear) {
					if (taken.contains(l)) continue;
					int d = Math.abs(l.ax + 8 - fr[0]) + Math.abs(l.az + 8 - fr[1]);
					if (d < bd) { bd = d; best = l; }
				}
				if (best == null) return false;
				taken.add(best);
				office(office, best);
				return true;
			}
			return false;
		}

		/**
		 * The town's own halls (offices, ministries, guild and temple halls, the palace) are furnished along their walls until
		 * they hold a thing for every twelve cells of floor, as the sect plan's audit asks: shelves, barrels, chests and
		 * lecterns, two high, never within two blocks of a way in and never on a cell a building of the old pieces furnished.
		 */
		void furnishAll() {
			BlockState[][] sets = {
				{st(Blocks.BOOKSHELF), st(Blocks.BOOKSHELF)}, {st(Blocks.BARREL), st(Blocks.BARREL)}, {st(Blocks.CHEST), null},
				{st(Blocks.BOOKSHELF), st(Blocks.BOOKSHELF)}, {st(Blocks.LECTERN), null}, {st(Blocks.BARREL), st(Blocks.LANTERN)}};
			int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
			for (BlueprintStyle.Building bd : new ArrayList<>(b.buildings)) {
				int area = (bd.bx - bd.ax - 1) * (bd.bz - bd.az - 1);
				for (int k = 0; k < bd.floors; k++) {
					int yb = bd.y + 5 * k, things = 0;
					for (int x = bd.ax + 1; x < bd.bx; x++) for (int z = bd.az + 1; z < bd.bz; z++) for (int y = yb + 1; y <= yb + 4; y++) {
						BlockState st = b.get(x, y, z);
						if (st != null && !st.isAir() && !st.is(Blocks.SPRUCE_STAIRS)) things++;
					}
					int need = (area + CELLS - 1) / CELLS + 2, n = 0;
					for (int x = bd.ax + 1; x < bd.bx && things < need; x++) for (int z = bd.az + 1; z < bd.bz && things < need; z++) {
						if (!air(x, yb + 1, z) || !air(x, yb + 2, z) || air(x, yb, z)) continue;
						int[] wall = null;
						for (int[] d : dirs) if (!air(x + d[0], yb + 1, z + d[1]) && !air(x + d[0], yb + 2, z + d[1])) { wall = d; break; }
						if (wall == null) continue;
						// no opening in that wall within two blocks either way, and no stair or ladder beside
						boolean near = false;
						for (int t = -2; t <= 2 && !near; t++) {
							int px = x + (wall[1] != 0 ? t : 0), pz = z + (wall[0] != 0 ? t : 0);
							if (air(px + wall[0], yb + 1, pz + wall[1]) || air(px + wall[0], yb + 2, pz + wall[1])) near = true;
							for (int[] d : dirs) {
								BlockState o = b.get(px + d[0], yb + 1, pz + d[1]);
								if (o != null && (o.getBlock() instanceof net.minecraft.world.level.block.StairBlock || o.is(Blocks.LADDER) || o.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) near = true;
							}
						}
						if (near) continue;
						BlockState[] set = sets[Math.floorMod(n++ + bd.ax + bd.az, sets.length)];
						b.set(x, yb + 1, z, set[0]); things++;
						if (set[1] != null) { b.set(x, yb + 2, z, set[1]); things++; }
					}
				}
			}
		}

		/** MT_PLOTMAP: a picture of the plan from above, a pixel a block (run/plot-<id>.png), shaded by height. */
		void picture() {
			try {
				java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(X1 - X0 + 1, Z1 - Z0 + 1, java.awt.image.BufferedImage.TYPE_INT_RGB);
				for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
					int i = idx(x, z), base = h(x, z), rgb;
					BlockState hit = null; int hy = base;
					for (int y = base + 40; y >= base - 6 && hit == null; y--) { BlockState st = b.get(x, y, z); if (st != null && !st.isAir()) { hit = st; hy = y; } }
					if (hit == null && b.levelled(x, z)) { hit = b.top(x, z); hy = b.gh(x, z) - 1; }
					if (hit != null) rgb = hit.getBlock().defaultMapColor().col;
					else rgb = use[i] == FIELD ? 0x9c8a3c : use[i] == ROAD ? 0xa08860 : 0x6f8f4f;
					double sh = Math.max(0.6, Math.min(1.25, 1 + (hy - nat[i]) * 0.02 + (hy - (int) Math.round(nat[i])) * 0.0));
					int rr = Math.min(255, (int) (((rgb >> 16) & 255) * sh)), gg = Math.min(255, (int) (((rgb >> 8) & 255) * sh)), bb = Math.min(255, (int) ((rgb & 255) * sh));
					im.setRGB(x - X0, z - Z0, (rr << 16) | (gg << 8) | bb);
				}
				javax.imageio.ImageIO.write(im, "png", new java.io.File("plot-" + s.id + ".png"));
			} catch (Exception e) { MyriadThunder.LOGGER.warn("No picture of {}: {}", s.id, e.toString()); }
		}

		/** Grass under anything the plan stands on it (a wall, a hall's plinth, a lamp's foot) would die to earth: it is earth from the start. */
		void turf() {
			BlockState dirt = st(Blocks.DIRT);
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				if (!b.levelled(x, z)) continue;
				BlockState t = b.top(x, z);
				if (t == null || !t.is(Blocks.GRASS_BLOCK)) continue;
				BlockState up = b.get(x, b.gh(x, z), z);
				if (up != null && (up.canOcclude() || !up.getFluidState().isEmpty())) b.pave(x, z, x, z, dirt);
			}
		}

		static final int CELLS = SectAudit.CELLS_PER_THING;

		boolean air(int x, int y, int z) { BlockState st = b.get(x, y, z); return st == null || st.isAir(); }

		void shop(Lot l, Pal p, int people) {
			int ax = l.ax, az = l.az, y = l.y;
			b.pave(ax, az, ax + 15, az + 15, st(Blocks.POLISHED_ANDESITE));
			int fl = 2 + r.nextInt(k == CAPITAL ? 3 : 2);
			b.pagoda(ax + 8, az + 7, y, fl, 5, p);
			b.set(ax + 6, y + 1, az + 5, st(TownPlan.JOBS[r.nextInt(TownPlan.JOBS.length)]));
			b.bed(ax + 10, y + 6, az + 4, Direction.SOUTH, DyeColor.WHITE);
			b.bed(ax + 8, y + 6, az + 4, Direction.SOUTH, DyeColor.WHITE);
			b.set(ax + 10, y + 1, az + 9, st(Blocks.BARREL));
			for (int i = 0; i < people; i++) b.extra(ax + 8 + i, y + 1, az + 8, "villager");
		}

		BlueprintKit.Frame front(BlueprintKit.Frame f, Lot l) {
			int LOT = TownPlan.LOT;
			return switch (l.face) {
				case NORTH -> f.at(l.ax + 8, l.y, l.az - 1).turned(2);
				case EAST -> f.at(l.ax + LOT, l.y, l.az + 8).turned(3);
				case WEST -> f.at(l.ax - 1, l.y, l.az + 8).turned(1);
				default -> f.at(l.ax + 8, l.y, l.az + LOT);
			};
		}

		void office(String sect, Lot l) {
			BlueprintRoofs.Style was = b.roofs;
			SectYards.office(sect).draw(front(SectLayouts.frameFor(b, sect, s), l), null);
			SectLayouts.done(b, was);
		}

		void tourney(Lot l) {
			BlueprintRoofs.Style was = b.roofs;
			SectYards.tourney().draw(front(SectLayouts.frameFor(b, "sword", s), l), null);
			SectLayouts.done(b, was);
		}

		/* -------------------------------------------------------------- the land round: mountain, fields */

		/** The capital's mountain north of the walls: {centre x, z, half widths x, z, height}. */
		int[] mount;
		/** The altar stair: {x0, x1, z from, z to} and the altar's terrace. */
		int[] stairs, terrace;

		void mountain() {
			if (mount == null) return;
			int cx = mount[0], cz = mount[1], rx = mount[2], rz = mount[3], top = mount[4];
			int base = h(0, stairs[3] + 3);
			int ca = base + 40;
			for (int z = Z0; z <= Z1; z++) for (int x = X0; x <= X1; x++) {
				double dx = (x - cx) / (double) rx, dz = (z - cz) / (double) rz, f = 1 - dx * dx - dz * dz;
				if (f <= 0) continue;
				int i = idx(x, z);
				if (use[i] != FREE && use[i] != MOUNT) continue;
				double rough = 1.5 * Math.sin(x * 0.071 + z * 0.023) + 1.2 * Math.cos(z * 0.057 - x * 0.031) + 0.6 * Math.sin(x * 0.29 + z * 0.17);
				int hh = (int) Math.round(Math.max(nat[i], base + top * Math.pow(f, 0.7) + rough * Math.min(1, f * 3)));
				boolean onStair = x >= stairs[0] - 2 && x <= stairs[1] + 2 && z >= stairs[2] && z <= stairs[3];
				boolean onTerrace = x >= terrace[0] - 2 && x <= terrace[2] + 2 && z >= terrace[1] - 2 && z <= terrace[3] + 2;
				if (onStair || onTerrace) continue;
				use[i] = MOUNT;
				b.column(x, z, hh, hh > base + top * 0.55 ? st(Blocks.STONE) : grass, 0);
			}
			// the stair: from the north gate up to the terrace, one block a step, walled on both sides
			int run = stairs[3] - stairs[2];
			for (int z = stairs[3]; z >= stairs[2]; z--) {
				int hh = base + (int) Math.floor((stairs[3] - z) * (double) (ca - base) / run);
				for (int x = stairs[0] - 2; x <= stairs[1] + 2; x++) {
					int i = idx(x, z);
					boolean side = x < stairs[0] || x > stairs[1];
					b.column(x, z, hh, side ? st(Blocks.SMOOTH_QUARTZ) : st(Blocks.QUARTZ_BRICKS), mason);
					use[i] = MOUNT;
					if (side) { b.set(x, hh, z, st(Blocks.QUARTZ_PILLAR)); continue; }
					int next = base + (int) Math.floor((stairs[3] - (z - 1)) * (double) (ca - base) / run);
					if (next > hh) b.set(x, hh, z, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
				}
				if ((stairs[3] - z) % 12 == 6) for (int x = stairs[0] - 2; x <= stairs[1] + 2; x += stairs[1] - stairs[0] + 4) {
					b.set(x, hh + 1, z, st(Blocks.QUARTZ_PILLAR)); b.set(x, hh + 2, z, st(Blocks.LANTERN));
				}
			}
			for (int z = terrace[1] - 2; z <= terrace[3] + 2; z++) for (int x = terrace[0] - 2; x <= terrace[2] + 2; x++) {
				boolean rim = x < terrace[0] || x > terrace[2] || z < terrace[1] || z > terrace[3];
				b.column(x, z, ca, rim ? st(Blocks.SMOOTH_QUARTZ) : st(Blocks.POLISHED_ANDESITE), mason);
				use[idx(x, z)] = MOUNT;
				if (rim && !(z > terrace[3] && x >= stairs[0] && x <= stairs[1])) b.set(x, ca, z, st(Blocks.QUARTZ_PILLAR));
			}
			altar((terrace[0] + terrace[2]) / 2, (terrace[1] + terrace[3]) / 2, ca);
		}

		void altar(int cx, int cz, int y) {
			for (int dz = -6; dz <= 6; dz++) for (int dx = -6; dx <= 6; dx++) {
				double d = Math.hypot(dx, dz);
				if (d <= 6.3) b.set(cx + dx, y, cz + dz, st(d <= 3.3 ? Blocks.SMOOTH_QUARTZ : Blocks.QUARTZ_BRICKS));
				if (d <= 3.3) b.set(cx + dx, y + 1, cz + dz, st(d <= 1.2 ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_QUARTZ_SLAB));
			}
			b.set(cx, y + 2, cz, st(Wares.CRYSTAL[2]));
			for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) {
				b.set(cx + s * 8, y, cz + t * 8, st(Blocks.CHISELED_QUARTZ_BLOCK));
				b.set(cx + s * 8, y + 1, cz + t * 8, st(Blocks.CAMPFIRE));
			}
			b.zone("altar", "The Imperial Altar", cx - 10, y - 1, cz - 10, cx + 10, y + 12, cz + 10, -1, 0.2, 0);
		}

		/** Fields in the land left round the town: plots of crops at the land's own height, away from all else. */
		void fields() {
			Block[] crops = {Blocks.WHEAT, Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
			int cap = new int[]{9000, 16000, 40000, 70000}[k], laid = 0;
			for (int z0 = Z0 + 12; z0 + 14 < Z1 - 12; z0 += 18) for (int x0 = X0 + 12; x0 + 22 < X1 - 12; x0 += 27) {
				if (laid >= cap) return;
				if (r.nextInt(10) < 4) continue;
				float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
				boolean ok = true;
				for (int z = z0; z <= z0 + 13 && ok; z++) for (int x = x0; x <= x0 + 21 && ok; x++) {
					int i = idx(x, z);
					if (use[i] != FREE || reach[i] != Integer.MAX_VALUE || nat[i] + s.y <= 64) ok = false;
					lo = Math.min(lo, nat[i]); hi = Math.max(hi, nat[i]);
				}
				if (!ok || hi - lo > 3) continue;
				// a level field (a draped one kept the land's grass over its farmland, so nothing could be sown and the
				// bare farmland dried to earth), watered by a ditch down its middle
				double sum = 0;
				for (int z = z0; z <= z0 + 13; z++) for (int x = x0; x <= x0 + 21; x++) sum += nat[idx(x, z)];
				int c = (int) Math.round(sum / (14 * 22));
				Block crop = crops[r.nextInt(crops.length)];
				BlockState farm = st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7);
				for (int z = z0; z <= z0 + 13; z++) for (int x = x0; x <= x0 + 21; x++) {
					use[idx(x, z)] = FIELD;
					b.column(x, z, c, farm, 0);
					if (z == z0 + 7 && x > x0 && x < x0 + 21) { b.column(x, z, c - 1, st(Blocks.DIRT), 0); b.set(x, c - 1, z, st(Blocks.WATER)); continue; }
					BlockState cs = st(crop);
					if (cs.hasProperty(CropBlock.AGE)) cs = cs.setValue(CropBlock.AGE, Math.min(crop == Blocks.BEETROOTS ? 3 : 7, 2 + r.nextInt(5)));
					b.set(x, c, z, cs);
					laid++;
				}
			}
		}

		/* -------------------------------------------------------------- set pieces */

		/** A market square: stalls round its edge facing in, merchants at as many as the town keeps, a fountain and the bell in the middle. */
		void market(int x0, int z0, int x1, int z1, String label, boolean bell, int y) {
			BlockState paving = st(Blocks.POLISHED_ANDESITE), border = st(Blocks.STONE_BRICKS);
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) b.column(x, z, y, x == x0 || x == x1 || z == z0 || z == z1 || ((x - x0) % 12 == 0 && (z - z0) % 12 == 0) ? border : paving, mason);
			DyeColor[] awn = {DyeColor.RED, DyeColor.YELLOW, DyeColor.BLUE, DyeColor.GREEN, DyeColor.ORANGE, DyeColor.PURPLE, DyeColor.WHITE, DyeColor.CYAN};
			int n = 0;
			for (int cx = x0 + 8; cx <= x1 - 8; cx += 11) for (int side = 0; side < 2; side++) {
				int cz = side == 0 ? z0 + 4 : z1 - 4;
				if (Math.abs(cx) <= 6) continue;     // the way through the middle stays open
				TownPlan.stall(b, cx, cz, y, awn[n % awn.length], side == 0 ? Direction.SOUTH : Direction.NORTH, TownPlan.house(n));
				if (merchants > 0) { b.post("merchant", cx, y, cz); merchants--; }
				n++;
			}
			int mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
			// the fountain: a basin of water flush with the paving, a rim and a spout
			for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
				boolean rim = Math.abs(dx) == 3 || Math.abs(dz) == 3;
				if (rim) b.set(mx + dx, y, mz + dz, st(Blocks.STONE_BRICK_SLAB));
				else { b.column(mx + dx, mz + dz, y - 1, st(Blocks.STONE_BRICKS), mason); b.set(mx + dx, y - 1, mz + dz, st(Blocks.WATER)); }
			}
			b.column(mx, mz, y - 1, st(Blocks.STONE_BRICKS), mason);
			b.set(mx, y - 1, mz, st(Blocks.CHISELED_STONE_BRICKS)); b.set(mx, y, mz, st(Blocks.STONE_BRICK_WALL)); b.set(mx, y + 1, mz, st(Blocks.STONE_BRICK_WALL));
			b.set(mx, y + 2, mz, st(Blocks.LANTERN));
			if (bell) { b.set(mx + 6, y, mz, st(Blocks.STONE_BRICKS)); b.set(mx + 6, y + 1, mz, st(Blocks.STONE_BRICK_WALL)); b.set(mx + 6, y + 2, mz, st(Blocks.BELL)); }
			for (int x = x0 + 2; x <= x1 - 2; x += 16) for (int z = z0 + 9; z <= z1 - 9; z += 16) if (Math.abs(x - mx) > 6 || Math.abs(z - mz) > 6) b.lamp(x, y, z, wallPal);
			b.zone("market", label, x0, y, z0, x1, y + 12, z1, -1, 0, 0);
		}

		/** An inn on a lot in the north-west corner of a yard, the healer's house beside it if asked, and a carriage yard in what is left. */
		void innYard(int x0, int z0, int x1, int z1, int y, Direction face, int n, boolean healer) {
			int LOT = TownPlan.LOT;
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) b.column(x, z, y, st(Blocks.COARSE_DIRT), mason);
			TownPlan.inn(b, x0 + 1, z0 + 1, y, TownPlan.house(n + 1), face, n);
			int nx = x0 + LOT + 3;
			if (healer && nx + LOT <= x1) {
				TownPlan.house(b, nx, z0 + 1, y, TownPlan.house(n + 2), face, r, 0);
				b.set(nx + 4, y + 1, z0 + 8, st(Blocks.BREWING_STAND)); b.set(nx + 11, y + 1, z0 + 8, st(Blocks.CAULDRON));
				b.zone("healer", "The healer's house", nx, y, z0 + 1, nx + LOT - 1, y + 8, z0 + LOT, -1, 0, 0);
				nx += LOT + 2;
			}
			int yx0, yz0, yx1 = x1 - 2, yz1 = z1 - 2;
			if (z1 - (z0 + LOT + 3) >= 10) { yx0 = x0 + 2; yz0 = z0 + LOT + 3; }
			else { yx0 = nx; yz0 = z0 + 2; }
			if (yz1 - yz0 < 6 || yx1 - yx0 < 8) return;
			int cx = (yx0 + yx1) / 2, cz = (yz0 + yz1) / 2;
			for (int x = yx0; x <= yx1; x++) for (int z = yz0; z <= yz1; z++) {
				boolean edge = x == yx0 || x == yx1 || z == yz0 || z == yz1;
				boolean way = (z == yz0 || z == yz1) && Math.abs(x - cx) <= 2 || (x == yx0 || x == yx1) && Math.abs(z - cz) <= 2;
				if (edge && !way) b.set(x, y, z, st(Blocks.SPRUCE_FENCE));
			}
			for (int dx = -1; dx <= 1; dx++) for (int dz = -2; dz <= 2; dz++) b.set(cx + dx, y + 1, cz + dz, st(Blocks.SPRUCE_SLAB));
			for (int sx = -1; sx <= 1; sx += 2) for (int t = -1; t <= 1; t += 2) b.set(cx + sx * 2, y, cz + t * 2, st(Blocks.DARK_OAK_FENCE));
			b.set(yx0 + 1, y, yz0 + 1, st(Blocks.HAY_BLOCK)); b.set(yx0 + 2, y, yz0 + 1, st(Blocks.HAY_BLOCK)); b.set(yx0 + 1, y + 1, yz0 + 1, st(Blocks.HAY_BLOCK));
			b.set(yx1 - 1, y, yz0 + 1, st(Blocks.CAULDRON));
			b.post("carriage", cx + 3, y, cz);
			b.zone("carriage" + n, "Carriage yard", yx0, y, yz0, yx1, y + 8, yz1, -1, 0, 0);
		}

		/**
		 * A walled compound: a gateway on one side, a main hall across the far end, two side halls and a court between.
		 * style: 0 a temple (a pagoda in the court), 1 an academy (desks and shelves), 2 a garden estate (a pond and a
		 * pavilion), 3 a guild or office (counters and chests), 4 a manor in the fields (beds and a granary).
		 */
		void compound(int x0, int z0, int x1, int z1, int y, Pal p, Direction gateSide, int style, String tag, String label) {
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) b.column(x, z, y, (x + z & 7) == 0 ? st(Blocks.STONE_BRICKS) : st(Blocks.SMOOTH_STONE), mason);
			b.wall(x0, z0, x1, z1, y, 4, p);
			boolean ns = gateSide.getAxis() == Direction.Axis.Z;
			int gx = ns ? (x0 + x1) / 2 : gateSide == Direction.EAST ? x1 : x0, gz = ns ? (gateSide == Direction.SOUTH ? z1 : z0) : (z0 + z1) / 2;
			b.air(ns ? gx - 2 : gx, y, ns ? gz : gz - 2, ns ? gx + 2 : gx, y + 6, ns ? gz : gz + 2);
			b.gate(gx, gz, y, 3, ns, p);
			// the halls, turned so that the main hall faces the gate across the court
			int w = x1 - x0, d = z1 - z0;
			Direction in = gateSide.getOpposite();
			int mainDepth = Math.max(9, (ns ? d : w) * 2 / 7), sideW = Math.max(7, (ns ? w : d) / 5);
			int[] main = rect(x0, z0, x1, z1, in, 3, mainDepth, 4);
			// 2.5.1.7: a Charter Court's hall is an odd number of blocks across, so its doorway stands on its middle (an even court, 48)
			if (style == 5 && ns && (main[2] - main[0]) % 2 != 0) main[2]--;
			b.hall(main[0], main[1], main[2], main[3], y, style == 2 ? 6 : 8, p, gateSide, 3, style != 4);
			int[][] sides = sides(x0, z0, x1, z1, in, sideW, mainDepth);
			for (int[] sd : sides) b.hall(sd[0], sd[1], sd[2], sd[3], y, 5, p, sd[4] == 0 ? (ns ? Direction.EAST : Direction.SOUTH) : (ns ? Direction.WEST : Direction.NORTH), 1, false);
			int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
			int mcx = (main[0] + main[2]) / 2, mcz = (main[1] + main[3]) / 2;
			switch (style) {
				case 0 -> {
					b.pagoda(cx, cz, y, 3, 4, p);
					b.set(mcx, y + 1, mcz, st(Blocks.CAMPFIRE)); b.set(mcx - 2, y + 1, mcz, st(Wares.MAT[0])); b.set(mcx + 2, y + 1, mcz, st(Wares.MAT[0]));
				}
				case 1 -> {
					for (int i = -2; i <= 2; i++) b.set(mcx + i * 2, y + 1, mcz, st(Blocks.LECTERN));
					for (int i = -3; i <= 3; i++) b.set(mcx + i, y + 1, ns ? (in == Direction.NORTH ? main[1] + 1 : main[3] - 1) : mcz, st(Blocks.BOOKSHELF));
					b.tree(cx, y, cz, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
				}
				case 2 -> {
					for (int dz = -4; dz <= 4; dz++) for (int dx = -6; dx <= 6; dx++) {
						if ((dx * dx) / 36.0 + (dz * dz) / 16.0 > 1) continue;
						b.column(cx + dx, cz + dz, y - 1, st(Blocks.CLAY), mason);
						b.set(cx + dx, y - 1, cz + dz, st(Blocks.WATER));
					}
					b.tree(cx - 9, y, cz - 5, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5); b.tree(cx + 9, y, cz + 5, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
					b.set(mcx, y + 1, mcz, st(Wares.MAT[1]));
				}
				case 3 -> {
					for (int i = -3; i <= 3; i++) b.set(mcx + i, y + 1, mcz, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
					b.set(mcx - 5, y + 1, mcz - 1, st(Blocks.CHEST)); b.set(mcx + 5, y + 1, mcz - 1, st(Blocks.BARREL));
					b.set(mcx, y + 1, mcz + 2, st(Blocks.LECTERN));
				}
				case 5 -> {
					// 2.5.1.7 (plan generation 21): a Charter Court's hall: two beds and the court's chest along the back wall
					// (for its Pillar's disciples, Residence), the envoy's counter across the middle
					int back = in == Direction.NORTH ? main[1] + 1 : main[3] - 1;
					Direction foot = in == Direction.NORTH ? Direction.SOUTH : Direction.NORTH;
					b.bed(mcx - 4, y + 1, back, foot, p.accent()); b.bed(mcx + 4, y + 1, back, foot, p.accent());
					b.set(mcx, y + 1, back, st(Blocks.CHEST)); b.extra(mcx, y + 1, back, "chest:charter");
					for (int i = -3; i <= 3; i++) b.set(mcx + i, y + 1, mcz, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
				}
				default -> {
					b.bed(mcx - 3, y + 1, mcz, Direction.SOUTH, DyeColor.BROWN); b.bed(mcx + 3, y + 1, mcz, Direction.SOUTH, DyeColor.BROWN);
					b.set(mcx, y + 1, mcz, st(Blocks.CHEST));
					b.fill(cx - 2, y, cz - 2, cx + 2, y + 1, cz + 2, st(Blocks.HAY_BLOCK));
				}
			}
			b.set(mcx, y + 6, mcz, Blueprint.hanging(Blocks.LANTERN));
			b.zone(tag, label, x0, y, z0, x1, y + 16, z1, -1, 0, 0);
		}

		/**
		 * 2.5.1.7 (plan generation 21, D-C1 to D-C6): Charter Court i, a walled compound of style 5 in its Pillar's own palette
		 * (FamilyLooks.pal, frozen at LOOK_V, marks and all), its gate onto the Avenue of Seats. The envoy stands in the open
		 * yard before the hall's door, the two court guards just inside the gate: never inside a hall, so no furnishing covers
		 * them. Draws nothing from the plan's random. The first court also names the avenue (it has a level to hang it from).
		 */
		void court(int i, int y) {
			int[] c = CHARTER_SLOTS[i];
			String sect = PILLARS[i];
			compound(c[0], c[1], c[2], c[3], y, FamilyLooks.pal(sect), Direction.SOUTH, 5, "charter" + i, COURTS[i]);
			int gx = (c[0] + c[2]) / 2;
			b.post("envoy_" + sect, gx, y, c[1] + 15);
			b.post("charter_guard_" + sect, gx - 2, y, c[3] - 2);
			b.post("charter_guard_" + sect, gx + 2, y, c[3] - 2);
			if (i == 0) b.zone("avenue", AVENUE_NAME, -330, y - 8, -328, 330, y + 16, -316, -1, 0, 0);
		}

		/**
		 * 2.5.1.7 (plan generation 21, D-X1, D-X2): House Xuan's wing, The Inner Court, in the palace's east band: a walled court
		 * in the palace's red, its gate on the west side facing the axis, three halls north to south holding PalaceWing.BEDS
		 * beds, and PalaceWing.POSTS posts under the key "xuan" in the open court west of the halls. Frozen counts only
		 * (D-G4): it never reads the trees, and draws nothing from the plan's random.
		 */
		void wing(int y) {
			Pal p = TownPlan.palace();
			int x0 = WING[0], z0 = WING[1], x1 = WING[2], z1 = WING[3], gz = (z0 + z1) / 2;
			b.wall(x0, z0, x1, z1, y, 5, p);
			b.air(x0, y, gz - 2, x0, y + 6, gz + 2);
			b.gate(x0, gz, y, 3, false, p);
			int beds = PalaceWing.BEDS;
			for (int h = 0; h < WING_HALLS.length; h++) {
				int[] hl = WING_HALLS[h];
				b.hall(hl[0], hl[1], hl[2], hl[3], y, 6, p, Direction.WEST, 3, h == 1);
				// beds head to the north and south walls, their feet into the hall, every third block from the east wall in
				int here = beds / (WING_HALLS.length - h);
				beds -= here;
				for (int k = 0; k < here; k++) {
					boolean north = k % 2 == 0;
					int x = hl[2] - 2 - 3 * (k / 2);
					b.bed(x, y + 1, north ? hl[1] + 1 : hl[3] - 1, north ? Direction.SOUTH : Direction.NORTH, DyeColor.YELLOW);
				}
				int mz = (hl[1] + hl[3]) / 2;
				b.set(hl[0] + 6, y + 1, mz, st(Wares.MAT[1]));
				b.set(hl[2] - 1, y + 1, mz, st(Blocks.CHEST));
				b.set((hl[0] + hl[2]) / 2, y + 5, mz, Blueprint.hanging(Blocks.LANTERN));
			}
			// the posts: five files down the court, every fifth block, clear of the gateway's way in
			int n = 0;
			for (int z = z0 + 4; z <= z1 - 4 && n < PalaceWing.POSTS; z += 5) {
				if (Math.abs(z - gz) <= 6) continue;
				for (int x = x0 + 4; x <= x0 + 20 && n < PalaceWing.POSTS; x += 4) { b.post("xuan", x, y, z); n++; }
			}
			for (int z = z0 + 8; z <= z1 - 8; z += 45) b.lamp(x0 + 26, y, z, p);
			b.zone("palacewing0", WING_NAME, x0, y - 2, z0, x1, y + 24, z1, -1, 0, 0);
		}

		/** The rectangle of a hall across the far end of a compound (the side "in" faces), inset from the walls. */
		static int[] rect(int x0, int z0, int x1, int z1, Direction in, int inset, int depth, int side) {
			return switch (in) {
				case NORTH -> new int[]{x0 + side, z0 + inset, x1 - side, z0 + inset + depth - 1};
				case SOUTH -> new int[]{x0 + side, z1 - inset - depth + 1, x1 - side, z1 - inset};
				case WEST -> new int[]{x0 + inset, z0 + side, x0 + inset + depth - 1, z1 - side};
				default -> new int[]{x1 - inset - depth + 1, z0 + side, x1 - inset, z1 - side};
			};
		}

		/** The two side halls of a compound, along its walls between the gate and the main hall: {x0, z0, x1, z1, which}. */
		static int[][] sides(int x0, int z0, int x1, int z1, Direction in, int w, int mainDepth) {
			boolean ns = in.getAxis() == Direction.Axis.Z;
			if (ns) {
				int za = in == Direction.NORTH ? z0 + 3 + mainDepth + 3 : z0 + 8, zb = in == Direction.NORTH ? z1 - 8 : z1 - 3 - mainDepth - 3;
				if (zb - za < 6) return new int[0][];
				return new int[][]{{x0 + 3, za, x0 + 2 + w, zb, 0}, {x1 - 2 - w, za, x1 - 3, zb, 1}};
			}
			int xa = in == Direction.WEST ? x0 + 3 + mainDepth + 3 : x0 + 8, xb = in == Direction.WEST ? x1 - 8 : x1 - 3 - mainDepth - 3;
			if (xb - xa < 6) return new int[0][];
			return new int[][]{{xa, z0 + 3, xb, z0 + 2 + w, 0}, {xa, z1 - 2 - w, xb, z1 - 3, 1}};
		}

		/** A gate tower over the way (the capital's Drum and Bell Towers): the sect engine's gate with a room over it. */
		void tower(int x, int z, int y, boolean bell, String tag, String label) {
			for (int dz = -8; dz <= 8; dz++) for (int dx = -15; dx <= 15; dx++) b.column(x + dx, z + dz, y, avenue, mason);
			b.greatGate(x, z, y, true, wallPal, true, true, 2);
			b.set(x, y + 11, z, st(bell ? Blocks.BELL : Blocks.NOTE_BLOCK));
			if (!bell) { b.set(x - 2, y + 11, z, st(Blocks.NOTE_BLOCK)); b.set(x + 2, y + 11, z, st(Blocks.NOTE_BLOCK)); }
			b.zone(tag, label, x - 15, y, z - 8, x + 15, y + 22, z + 8, -1, 0, 0);
		}

		/* -------------------------------------------------------------- the four kinds */

		void small() {
			int rx = 110, rz = 90;
			// the palisade, and the ground inside it
			for (int z = -rz; z <= rz; z++) for (int x = -rx; x <= rx; x++) {
				double e = (x * x) / (double) (rx * rx) + (z * z) / (double) (rz * rz);
				if (e > 1) continue;
				boolean ring = false;
				for (int dd = 0; dd < 4 && !ring; dd++) {
					int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
					ring = (xx * xx) / (double) (rx * rx) + (zz * zz) / (double) (rz * rz) > 1;
				}
				int i = idx(x, z);
				if (ring) { use[i] = WALL; wallAt[i] = true; } else if (use[i] == FREE) use[i] = GROUND;
			}
			walls.add(new Wall(-rx, -rz, rx, rz, 4, 1, wallPal, false, true));
			// the palisade's own box is the town's extent for its label (a small town marks its ground by the ellipse, not by inside())
			bx0 = -rx; bz0 = -rz; bx1 = rx; bz1 = rz;
			Pal wood = TownPlan.house(1);
			gate(0, -rz, true, 3, wood); gate(0, rz, true, 3, wood); gate(-rx, 0, false, 3, wood); gate(rx, 0, false, 3, wood);
			pond(-140, -105, 26);
			avenue(-3, -rz, 3, rz); avenue(-rx, -3, rx, 3);
			road(0, -rz, 0, -1, 3); road(0, rz, 0, 1, 3); road(-rx, 0, -1, 0, 3); road(rx, 0, 1, 0, 3);
			special(-60, -15, 60, 40, y -> market(-60, -15, 60, 40, "Market ground", true, y));
			// 2.5.1.3: a compound in the east slot moves the inn yard south of the avenue (inside the palisade, where the old
			// yard crossed it), and one in the west slot moves the shrine
			if (compFam[0] >= 0) special(8, 44, 51, 78, y -> innYard(8, 44, 51, 78, y, Direction.WEST, 0, false));
			else special(30, -82, 76, -30, y -> innYard(30, -82, 76, -30, y, Direction.SOUTH, 0, false));
			if (compFam[1] >= 0) special(-97, 8, -67, 30, y -> shrine(-97, 8, -67, 30, y));
			else special(-82, -62, -52, -40, y -> shrine(-82, -62, -52, -40, y));
			List<String> offs = TownOffices.offices(s);
			if (!offs.isEmpty()) {
				String sect = offs.get(0);
				special(-64, 46, -40, 70, y -> {
					for (int z = 46; z <= 70; z++) for (int x = -64; x <= -40; x++) b.column(x, z, y, st(Blocks.POLISHED_ANDESITE), mason);
					BlueprintRoofs.Style was = b.roofs;
					SectYards.office(sect).draw(SectLayouts.frameFor(b, sect, s).at(-52, y, 47).turned(2), null);
					SectLayouts.done(b, was);
				});
			}
			reserveCompounds();
			fill(-rx + 6, -rz + 6, rx - 6, rz - 6, RES);
			for (int[] gg : GATES[SMALL]) suburb(gg[0], gg[1], gg[2], gg[3], 14, 70, 3);
			for (int t = 12; t < rz - 6; t += 14) for (int sgn = -1; sgn <= 1; sgn += 2) { lamps.add(new int[]{4, sgn * t}); lamps.add(new int[]{-4, sgn * t}); }
		}

		void shrine(int x0, int z0, int x1, int z1, int y) {
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) b.column(x, z, y, st(Blocks.SMOOTH_STONE), mason);
			Pal p = SectPlan.pal("thunder");
			b.hall(x0 + 6, z0 + 2, x1 - 6, z1 - 6, y, 5, p, Direction.SOUTH, 1, true);
			int cx = (x0 + x1) / 2;
			b.set(cx, y + 1, z0 + 4, st(Blocks.CHISELED_STONE_BRICKS)); b.set(cx, y + 2, z0 + 4, st(Wares.CRYSTAL[0]));
			b.set(cx - 2, y + 1, z0 + 6, st(Wares.MAT[0])); b.set(cx + 2, y + 1, z0 + 6, st(Wares.MAT[0]));
			b.set(cx, y, z1 - 2, st(Blocks.CAMPFIRE));
			b.zone("shrine", "Shrine", x0, y, z0, x1, y + 10, z1, -1, 0.1, 0);
		}

		void town() {
			int x0 = -150, z0 = -150, x1 = 150, z1 = 160;
			channel(6, -252, -5, -230, 40, -205, 100, -190, 150, -160, 200, -134, 240);
			inside(x0, z0, x1, z1);
			rectWall(x0, z0, x1, z1, 8, 3, wallPal, true);
			gate(0, z0 + 1, true, 0, wallPal); gate(0, z1 - 1, true, 0, wallPal); gate(x1 - 1, 20, false, 0, wallPal);
			avenue(-4, z0, 4, z1); avenue(0, 16, x1, 24);
			road(0, z0, 0, -1, 4); road(0, z1, 0, 1, 4); road(x1, 20, 1, 0, 4);
			special(-70, 30, 70, 100, y -> market(-70, 30, 70, 100, "Market square", true, y));
			special(-132, -134, -40, -60, y -> townHall(-132, -134, -40, -60, y));
			special(45, -134, 134, -50, y -> innYard(45, -134, 134, -50, y, Direction.SOUTH, 0, true));
			reserveCompounds();
			fill(x0 + 5, z0 + 5, x1 - 5, z1 - 5, RES);
			for (int[] gg : GATES[TOWN]) suburb(gg[0], gg[1], gg[2], gg[3], 18, 90, 4);
			for (int t = 12; t < 145; t += 16) for (int sgn = -1; sgn <= 1; sgn += 2) { lamps.add(new int[]{6, sgn * t}); lamps.add(new int[]{-6, sgn * t}); }
		}

		/** A town hall with the sects' offices in a row before it. */
		void townHall(int x0, int z0, int x1, int z1, int y) {
			for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) b.column(x, z, y, (x + z & 7) == 0 ? st(Blocks.STONE_BRICKS) : st(Blocks.POLISHED_ANDESITE), mason);
			Pal p = TownPlan.cityWall();
			if (s.planV >= FIXES) {
				// 2.5.1.4: the same hall, six rows deeper, divided into rooms
				b.hall(x0 + 8, z0 + 3, x1 - 8, z0 + 31, y, 8, p, Direction.SOUTH, 3, true);
				TownHalls.build(b, p, x0 + 8, z0 + 3, x1 - 8, z0 + 31, y);
				b.zone("townhall", "Town hall", x0 + 8, y, z0 + 3, x1 - 8, y + 14, z0 + 31, -1, 0, 0);
				return;
			}
			b.hall(x0 + 8, z0 + 3, x1 - 8, z0 + 24, y, 8, p, Direction.SOUTH, 3, true);
			int cx = (x0 + x1) / 2;
			for (int i = -3; i <= 3; i++) b.set(cx + i, y + 1, z0 + 8, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
			b.set(cx, y + 1, z0 + 5, st(Blocks.LECTERN));
			b.set(cx, y + 7, z0 + 13, Blueprint.hanging(Blocks.LANTERN));
			b.zone("townhall", "Town hall", x0 + 8, y, z0 + 3, x1 - 8, y + 14, z0 + 24, -1, 0, 0);
		}

		void city() {
			int ox0 = -300, oz0 = -340, ox1 = 300, oz1 = 330;
			channel(8, -462, -52, -400, -25, -340, 15, -300, 40, -240, 80, -200, 115, -170, 150, -130, 215, -95, 275, -60, 330, -30, 385, 0, 440, 8, 466);
			channel(6, -170, 150, -120, 142, -60, 142, 0, 152, 60, 165, 120, 165, 160, 150, 210, 132, 260, 118, 300, 105, 360, 72, 420, 48, 462, 38);
			inside(ox0, oz0, ox1, oz1);
			rectWall(ox0, oz0, ox1, oz1, 10, 3, wallPal, true);
			rectWall(-130, -150, 130, 120, 8, 3, wallPal, true);
			gate(0, oz0 + 1, true, 0, wallPal); gate(0, oz1 - 1, true, 0, wallPal); gate(ox0 + 1, -60, false, 0, wallPal); gate(ox1 - 1, -60, false, 0, wallPal);
			gate(0, -149, true, 1, wallPal); gate(0, 119, true, 1, wallPal); gate(-129, -60, false, 1, wallPal); gate(129, -60, false, 1, wallPal);
			avenue(-5, oz0, 5, oz1); avenue(ox0, -65, ox1, -55);
			road(0, oz0, 0, -1, 5); road(0, oz1, 0, 1, 5); road(ox0, -60, -1, 0, 5); road(ox1, -60, 1, 0, 5);
			Pal gov = TownPlan.palace();
			special(-40, 60, 40, 108, y -> { compound(-40, 60, 40, 108, y, gov, Direction.SOUTH, 3, "governor", "The governor's hall"); b.post("guard", -4, y, 110); b.post("guard", 4, y, 110); });
			special(-115, -128, -45, -72, y -> compound(-115, -128, -45, -72, y, wallPal, Direction.EAST, 3, "tribunal", "The tribunal"));
			special(45, -128, 115, -72, y -> compound(45, -128, 115, -72, y, wallPal, Direction.WEST, 1, "academy", "The city academy"));
			special(-115, -35, -55, 15, y -> compound(-115, -35, -55, 15, y, wallPal, Direction.EAST, 3, "granary", "The granary office"));
			special(55, -35, 115, 15, y -> compound(55, -35, 115, 15, y, wallPal, Direction.WEST, 2, "garden", "The governor's garden"));
			special(-290, 170, -150, 290, y -> market(-290, 170, -150, 290, "West market", true, y));
			special(150, -300, 280, -200, y -> market(150, -300, 280, -200, "East market", false, y));
			special(160, 175, 290, 290, y -> innYard(160, 175, 290, 290, y, Direction.WEST, 0, true));
			reserveCompounds();
			fill(-125, -145, 125, 115, FAMILYROW);
			fill(ox0 + 5, oz0 + 5, ox1 - 5, oz1 - 5, RES);
			for (int[] gg : GATES[CITY]) suburb(gg[0], gg[1], gg[2], gg[3], 20, 130, 5);
			for (int t = 14; t < 330; t += 16) for (int sgn = -1; sgn <= 1; sgn += 2) { lamps.add(new int[]{7, sgn * t}); lamps.add(new int[]{-7, sgn * t}); }
		}

		void capital() {
			// the Grand Market first, at the town's own level: the undercity lies under it
			Flat gm = flat(-135, -80, 135, 85);
			gm.c = 0;
			specials.add(new Special(-135, -80, 135, 85, gm, y -> grandMarket(y)));
			mark(-135, -80, 135, 85, SPECIAL, true);
			channel(6, -464, -100, 600, -100);
			channel(6, -464, -100, -464, 246, 464, 246, 464, -100);
			basin(560, -260, 660, -106);
			int ox0 = -440, oz0 = -1042, ox1 = 440, oz1 = 218;
			inside(ox0, oz0, ox1, oz1);
			Pal red = TownPlan.palace();
			rectWall(ox0, oz0, ox1, oz1, 12, 4, wallPal, true);
			rectWall(-330, -562, 330, -122, 10, 3, wallPal, true);
			rectWall(-240, -1022, 240, -562, 10, 3, red, true);
			gate(0, oz1 - 2, true, 0, wallPal); gate(ox0 + 2, -322, false, 0, wallPal); gate(ox1 - 2, -322, false, 0, wallPal);
			gate(0, oz0 + 2, true, 2, wallPal);
			gate(0, -123, true, 1, wallPal); gate(-329, -322, false, 1, wallPal); gate(329, -322, false, 1, wallPal);
			gate(0, -562, true, 0, red);       // the Gate of Harmony
			gate(0, -1021, true, 1, red);
			avenue(-6, -562, 6, oz1); avenue(ox0, -328, ox1, -316);
			avenue(-6, -1042, 6, -1022);
			road(0, oz1, 0, 1, 6); road(ox0, -322, -1, 0, 6); road(ox1, -322, 1, 0, 6);
			// the palace precinct: one court, levelled whole
			special(-237, -1019, 237, -565, y -> palace(y));
			// the outer ward's south: the Hall of Sects, the inn, the Bell Tower
			special(-262, -60, -150, 20, y -> hallOfSects(y));
			special(150, -57, 262, 13, y -> innYard(150, -57, 262, 13, y, Direction.WEST, 0, false));
			special(-16, 116, 16, 146, y -> tower(0, 131, y, true, "belltower", "The Bell Tower"));
			special(-16, -184, 16, -154, y -> tower(0, -169, y, false, "drumtower", "The Drum Tower"));
			// the middle ward's compounds
			String[][] guild = {{"alchemy", "The Alchemists' Guild"}, {"escort", "The Azure Cloud Escort Agency"}, {"merchants", "The Merchants' Guild"}, {"pavilion", "The Pavilion of Falling Petals"},
				{"smiths", "The Smiths' Guild"}, {"physicians", "The Hall of Physicians"}, {"auction", "The Auction House"}, {"scholars", "The Scholars' Guild"}};
			int[][] mw = {{-290, -527, -170, -437}, {-285, -422, -175, -342}, {-280, -312, -180, -232}, {-275, -212, -175, -142}};
			for (int i = 0; i < 4; i++) for (int sd = 0; sd < 2; sd++) {
				int[] q = mw[i];
				int x0 = sd == 0 ? q[0] : -q[2], x1 = sd == 0 ? q[2] : -q[0];
				String[] gd = guild[i * 2 + sd];
				int style = gd[0].equals("pavilion") ? 2 : gd[0].equals("scholars") ? 1 : 3;
				Pal p = SectPlan.pal(new String[]{"cauldron", "sword", "thunder", "bagua"}[i]);
				Direction gs = sd == 0 ? Direction.EAST : Direction.WEST;
				special(x0, q[1], x1, q[3], y -> compound(x0, q[1], x1, q[3], y, p, gs, style, gd[0], gd[1]));
			}
			// temples and academies to the west of the palace, garden estates to the east
			String[] temples = {"Temple of the Jade Emperor", "Hanlin Academy", "Temple of Ten Thousand Buddhas", "Imperial Academy", "Temple of the Earth"};
			for (int i = 0; i < 5; i++) {
				int z0 = -1014 + i * 88, z1 = z0 + 64;
				int style = i % 2 == 0 ? 0 : 1;
				String label = temples[i];
				int n = i;
				special(-383, z0, -301, z1, y -> compound(-383, z0, -301, z1, y, TownPlan.palace(), Direction.EAST, style, (style == 0 ? "temple" : "academy") + n, label));
				special(301, z0, 383, z1, y -> compound(301, z0, 383, z1, y, TownPlan.house(n), Direction.WEST, 2, "estate" + n, "A garden estate"));
			}
			// manors and hamlets in the fields
			int[][] manors = {{-660, -170, -580, -110}, {-660, -760, -580, -700}, {580, -760, 660, -700}};
			for (int i = 0; i < manors.length; i++) {
				int[] m = manors[i];
				int n = i;
				outSpecial(m[0], m[1], m[2], m[3], y -> compound(m[0], m[1], m[2], m[3], y, TownPlan.house(n + 3), m[0] < 0 ? Direction.EAST : Direction.WEST, 4, "manor" + n, "A manor"));
			}
			int[][] hamlets = {{-600, 300}, {560, 330}, {640, 60}};
			for (int i = 0; i < hamlets.length; i++) {
				int cx = hamlets[i][0], cz = hamlets[i][1], n = i;
				outSpecial(cx - 22, cz - 22, cx + 21, cz + 21, y -> hamlet(cx, cz, y, n));
			}
			// 2.5.1.7 (plan generation 21): the six Charter Courts on the Avenue of Seats, and the link streets from the palace
			// flanks to the craft strips (D-C1, D-C10). Specials and streets before the fills, so the lots give way to them.
			if (s.planV >= CHARTER) {
				for (int i = 0; i < CHARTER_SLOTS.length; i++) {
					int[] c = CHARTER_SLOTS[i];
					int n = i;
					special(c[0], c[1], c[2], c[3], y -> court(n, y));
				}
				for (int[] l : LINKS) mark(l[0], l[1], l[2], l[3], STREET, false);
			}
			// the mountain behind the palace, its stair and the altar
			mount = new int[]{0, -1250, 560, 215, 70};
			stairs = new int[]{-4, 4, -1111, -1043};
			terrace = new int[]{-24, -1160, 24, -1114};
			// house lots: families in the middle ward, crafts in its flanks, homes everywhere else
			fill(-325, -557, 325, -127, FAMILYROW);
			fill(-436, -1038, -244, -566, RES);
			fill(244, -1038, 436, -566, RES);
			fill(-436, -560, -334, -124, CRAFT);
			fill(334, -560, 436, -124, CRAFT);
			fill(ox0 + 5, -120, ox1 - 5, oz1 - 5, RES);
			for (int[] gg : GATES[CAPITAL]) suburb(gg[0], gg[1], gg[2], gg[3], 40, 220, 6);
			for (int t = -110; t > -560; t -= 16) { lamps.add(new int[]{9, t}); lamps.add(new int[]{-9, t}); }
			for (int t = 92; t < 214; t += 16) { lamps.add(new int[]{9, t}); lamps.add(new int[]{-9, t}); }
		}

		void hamlet(int cx, int cz, int y, int n) {
			for (int z = cz - 22; z <= cz + 21; z++) for (int x = cx - 22; x <= cx + 21; x++) b.column(x, z, y, grass, mason);
			int[][] at = {{-20, -20, 0}, {4, -20, 0}, {-20, 4, 1}, {4, 4, 1}};
			for (int[] a : at) TownPlan.house(b, cx + a[0], cz + a[1], y, TownPlan.house(n + a[0] + 30), a[2] == 0 ? Direction.SOUTH : Direction.NORTH, r, 0);
			b.column(cx, cz, y - 1, st(Blocks.STONE_BRICKS), mason);
			b.set(cx, y - 1, cz, st(Blocks.WATER));
			for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) b.set(cx + s, y, cz + t, st(Blocks.STONE_BRICK_WALL));
			b.zone("hamlet" + n, "A hamlet", cx - 22, y, cz - 22, cx + 21, y + 10, cz + 21, -1, 0, 0);
		}

		void grandMarket(int y) {
			market(-135, -80, 135, 85, "The Grand Market", false, y);
		}

		void hallOfSects(int y) {
			for (int z = -60; z <= 20; z++) for (int x = -262; x <= -150; x++) b.column(x, z, y, (x + z & 7) == 0 ? st(Blocks.STONE_BRICKS) : st(Blocks.POLISHED_ANDESITE), mason);
			List<String> hs = Travel.hall(s, TownOffices.hall(s));
			if (!hs.isEmpty()) {
				BlueprintRoofs.Style was = b.roofs;
				SectYards.hallOfSects(hs).draw(SectLayouts.frameFor(b, "sword", s).at(-151, y, -20).turned(3), null);
				SectLayouts.done(b, was);
			}
			List<String> below = new ArrayList<>(TownOffices.hall(s));
			below.removeAll(hs);
			Travel.undercity(b, below);
		}

		/** The emperor's palace: three halls on marble terraces along the axis, the treasury and the armoury, ministries, ponds and gardens. */
		void palace(int y) {
			Pal p = TownPlan.palace();
			BlockState court = st(Blocks.SMOOTH_STONE), axis = st(Blocks.POLISHED_ANDESITE), marble = st(Blocks.SMOOTH_QUARTZ);
			for (int z = -1019; z <= -565; z++) for (int x = -237; x <= 237; x++) b.column(x, z, y, Math.abs(x) <= 6 ? axis : (x + z & 15) == 0 ? st(Blocks.STONE_BRICKS) : court, mason);
			// the terraces and halls: {x half, z0, z1, lift, hall x half, hall z inset, hall height}
			int[][] halls = {{105, -687, -617, 3, 60, 12, 12}, {85, -798, -736, 3, 45, 9, 9}, {65, -903, -851, 3, 40, 8, 8}};
			String[] names = {"The Hall of Supreme Harmony", "The Hall of Middle Harmony", "The Hall of Preserving Harmony"};
			for (int hI = 0; hI < halls.length; hI++) {
				int[] hh = halls[hI];
				int top = y + hh[3];
				for (int z = hh[1]; z <= hh[2]; z++) for (int x = -hh[0]; x <= hh[0]; x++) {
					b.fill(x, y, z, x, top - 1, z, marble);
					boolean rim = Math.abs(x) == hh[0] || z == hh[1] || z == hh[2];
					if (rim && !(z == hh[2] && Math.abs(x) <= 6)) b.set(x, top, z, st(Blocks.QUARTZ_PILLAR));
				}
				// a stair up the front, the width of the axis
				for (int i = 0; i < hh[3]; i++) for (int x = -6; x <= 6; x++) b.set(x, y + i, hh[2] + hh[3] - i, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
				int hx = hh[4], hz0 = hh[1] + hh[5], hz1 = hh[2] - hh[5];
				b.hall(-hx, hz0, hx, hz1, top, hh[6], p, Direction.SOUTH, 3, true);
				for (int z = hz0 + 3; z <= hz1 - 3; z++) b.set(0, top + 1, z, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
				for (int x = -hx + 8; x <= hx - 8; x += 8) for (int z = hz0 + 4; z <= hz1 - 4; z += Math.max(4, (hz1 - hz0 - 8))) b.fill(x, top + 1, z, x, top + hh[6] - 1, z, p.pillar());
				b.set(0, top + hh[6] - 1, (hz0 + hz1) / 2, Blueprint.hanging(Blocks.LANTERN));
				b.zone("palacehall" + hI, names[hI], -hx, top, hz0, hx, top + hh[6] + 12, hz1, -1, 0.1, 0);
				if (hI == 0) {
					// the throne
					int tz = hz0 + 3;
					b.fill(-3, top + 1, tz, 3, top + 1, tz + 3, st(Blocks.GOLD_BLOCK));
					b.set(0, top + 2, tz, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
					b.set(-1, top + 2, tz, st(Blocks.GOLD_BLOCK)); b.set(1, top + 2, tz, st(Blocks.GOLD_BLOCK));
					b.post("emperor", 0, top + 2, tz + 2);
					b.post("captain", 3, top + 1, tz + 8);
					for (int z = tz + 6; z <= hz1 - 4; z += 6) { b.post("palaceguard", -4, top + 1, z); b.post("palaceguard", 4, top + 1, z); }
				} else if (hI == 1) {
					for (int x = -12; x <= 12; x += 4) { b.set(x, top + 1, hz0 + 4, stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH)); b.set(x, top + 1, hz1 - 4, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH)); }
				} else {
					b.bed(-hx + 3, top + 1, hz0 + 2, Direction.SOUTH, DyeColor.YELLOW);
					b.set(hx - 3, top + 1, hz0 + 2, st(Blocks.CHEST)); b.extra(hx - 3, top + 1, hz0 + 2, "chest:treasury");
					b.set(0, top + 1, hz0 + 3, st(Wares.MAT[1]));
				}
			}
			// the treasury and the armoury
			Pal strong = new Pal(p.rs(), p.rslab(), p.rfull(), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), Blocks.IRON_BARS, DyeColor.YELLOW);
			for (int sd = -1; sd <= 1; sd += 2) {
				int x0 = sd < 0 ? -200 : 160, x1 = x0 + 40;
				b.hall(x0, -712, x1, -680, y, 6, strong, sd < 0 ? Direction.EAST : Direction.WEST, 1, false);
				for (int z = -708; z <= -684; z += 3) {
					int cx = sd < 0 ? x0 + 1 : x1 - 1;
					b.set(cx, y + 1, z, st(Blocks.CHEST)); b.extra(cx, y + 1, z, sd < 0 ? "chest:treasury" : "chest:armoury");
				}
				b.set((x0 + x1) / 2, y + 1, -710, st(Blocks.GOLD_BLOCK)); b.set((x0 + x1) / 2, y + 2, -710, st(Wares.CRYSTAL[2]));
				int gx = sd < 0 ? x1 + 3 : x0 - 3;
				b.post("palaceguard", gx, y, -700); b.post("palaceguard", gx, y, -692);
				b.zone(sd < 0 ? "treasury" : "armoury", sd < 0 ? "Imperial treasury" : "Imperial armoury", x0, y, -712, x1, y + 12, -680, -1, 0, 0);
				// the ministries along the sides of the court
				for (int i = 0; i < 4; i++) {
					int z0 = -980 + i * 90, mx0 = sd < 0 ? -225 : 175;
					if (z0 <= -712 && z0 + 40 >= -680) continue;
					if (s.planV >= CHARTER && z0 == -710) continue;   // 2.5.1.7 (D-C11): the fourth row overlaps the treasury and the armoury
					b.hall(mx0, z0, mx0 + 50, z0 + 30, y, 6, p, sd < 0 ? Direction.EAST : Direction.WEST, 3, false);
					b.set(mx0 + 25, y + 1, z0 + 15, st(Blocks.LECTERN));
				}
				// the ponds and gardens in the north corners
				int pcx = sd * 150, pcz = -990;
				for (int dz = -14; dz <= 14; dz++) for (int dx = -24; dx <= 24; dx++) {
					double e = (dx * dx) / 484.0 + (dz * dz) / 144.0;
					if (e > 1) { if (e < 1.35) b.set(pcx + dx, y - 2, pcz + dz, st(Blocks.CLAY)); continue; }   // a bank under the court's paving
					b.column(pcx + dx, pcz + dz, y - 2, st(Blocks.CLAY), mason);
					b.set(pcx + dx, y - 2, pcz + dz, st(Blocks.WATER)); b.set(pcx + dx, y - 1, pcz + dz, st(Blocks.WATER));
				}
				for (int t = 0; t < 4; t++) b.tree(pcx + (t - 2) * 12 + 6, y, pcz + 18, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
				for (int z = -600; z >= -980; z -= 40) b.post("palaceguard", sd * 20, y, z);
			}
			if (s.planV >= CHARTER) wing(y);   // 2.5.1.7 (D-X2): House Xuan's wing
			for (int z = -575; z >= -1000; z -= 24) { b.lamp(-10, y, z, p); b.lamp(10, y, z, p); }
			b.zone("palace", "The emperor's palace", -240, y - 4, -1022, 240, y + 60, -562, -1, 0, 0);
		}
	}
}
