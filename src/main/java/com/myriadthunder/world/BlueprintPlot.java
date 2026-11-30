package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Role;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ground plan of a sect that follows the land instead of flattening it.
 *
 * A plot is an irregular outline (never a square) cut into four tiers from the gate inwards: the outer sect, the
 * inner sect, the core, and the residences of the elders and the leader. Each tier is cut into sectors. A sector
 * is levelled at its own height, taken from the land under it, so the sect steps up and down with the hills; the
 * banks between sectors are graded and broken up with noise; footpaths with half-block steps join the sectors;
 * walls with gates part the tiers. Buildings are {@link Piece}s: a piece says how much room it needs and is given
 * a {@link Lot} on a sector, turned to face the nearest path.
 *
 * A plot is a pure function of its seed, its {@link Spec} and the {@link Land} it is given, so it can be made on
 * any thread and made again later to answer "which tier is this block in?".
 *
 * Coordinates are the plot's own: (0, 0) its middle, the gate at the south end (+z), the leader at the north.
 * Draw it through a {@link Frame}; turn the frame to point the gate downhill.
 */
public final class BlueprintPlot {
	public static final int OUTER = 0, INNER = 1, CORE = 2, HIGH = 3;
	public static final String[] TIERS = {"Outer sect", "Inner sect", "Core sect", "Residences"};
	/** Where a piece would like to stand. */
	public static final int ANY = 0, SPINE = 1, PEAK = 2, LEADER = 3, BACK = 4;
	/** Generation 3 (O5): as near the inside of the main gate as it will go, its door to the main way. */
	public static final int GATE = 5;
	static final int RING = 12;

	/** What makes one plot differ from another. */
	public static final class Spec {
		/** Ground area in blocks. The 2.0.0 sect is about 45,000. */
		public int area = 180_000;
		/** Shares of the area: outer, inner, core, residences. */
		public double[] share = {0.60, 0.20, 0.05, 0.15};
		/** About how large one sector is, by tier (the core is one court). */
		public int[] sector = {4200, 3600, 1 << 30, 2700};
		/** Length over width. */
		public double stretch = 1.3;
		/** How much higher than the land each tier stands. */
		public int[] lift = {0, 3, 6, 8};
		/** Elder peaks among the residences, and how far they rise over their neighbours. */
		public int peaks = 6, peakLift = 9;
		/** The most two neighbouring sectors may differ by (peaks apart). */
		public int maxStep = 9;
		/** Height of the walls between tiers and round the plot (0: none). */
		public int wall = 4;
		/** No sector is levelled lower than this (keep it over the water). */
		public int floor = -64;
		/** The plan generation (set from the site, not by a layout): 3 and up fits gates to walls, joins walls and lays straight flights. */
		public int v;
		/** 2.4.46: courts whose outline, tiers and sectors are given (a fire or water sect's, from its lands); null for a drawn plot. */
		public Shape shape;
		/** 2.4.46: whether a peak's rim falls away in crags (an elder's small island keeps its ground to the water instead). */
		public boolean crags = true;
	}

	/** 2.4.46: given courts, in the plot's coordinates (codes as {@link com.myriadthunder.core.SectLand#court}). */
	public interface Shape {
		/** A column's tier, plus DECK where the courts stand over water; HOLE (lava or open water inside) or OUT. */
		int zone(int x, int z);
		/** The sectors' middles, {x, z, tier, role}: role 1 the leader's court, 2 an elder's peak. */
		List<double[]> seeds();
		/** The lowest the plan may set a column's ground, over the plot's level (Fable 75 A: kept above a caldera's lava), or MIN_VALUE. */
		default int floor(int x, int z) { return Integer.MIN_VALUE; }
		/** 2.4.50: whether a column lies under the land (a sunken sect's courts), so that the plan cuts only as high as it builds. */
		default boolean covered(int x, int z) { return false; }
	}

	/** The height of the land at a place, in the plot's coordinates, as the first free block (0: the site's own level). */
	public interface Land { int h(int x, int z); }

	/**
	 * A building or a garden. It is drawn in a frame whose origin is the middle of its front edge at ground level:
	 * the piece fills x from -w/2 to w - w/2 - 1 and z from -d to -1, and its way in faces +z, where the path is.
	 */
	public interface Piece {
		String id();
		int w();
		int d();
		void draw(Frame f, Lot lot);
	}

	public static final class Sector {
		public int id, tier, level, x, z, area, pieces;
		/** Where the sector's paths meet: off to one side where they can be, so that most of the sector stays in one piece. */
		public int px, pz;
		public boolean peak, spine, leader;
		int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
		double fx, fz, lv, more;
		final IntArrayList nb = new IntArrayList();
	}

	/**
	 * A way through a wall. from: the tier outside it (-1: the world). open: half the width of the opening; half:
	 * half the width of the whole gatehouse with its towers; deep: half its depth through the wall. From plan
	 * generation 3 the wall runs straight east to west across the gate, three thick, into the towers' faces.
	 */
	public record Gate(int x, int z, int level, int from, int to, int open, int half, int deep) {
		/** Is a column inside the gatehouse (opening and towers)? */
		public boolean holds(int px, int pz) { return Math.abs(px - x) <= half && Math.abs(pz - z) <= deep; }
	}
	/** Generation 3: how far either side of a gate's towers the wall is three thick and levelled. */
	static final int GATE_WING = 6;

	/** Where a piece stands: its door (x, z), the ground level, and how many quarter turns it was given. */
	public static final class Lot {
		public Sector sector;
		public Piece piece;
		public int x, z, level, quarters, x0, z0, x1, z1, index;
	}

	private record Edge(int a, int b, int mx, int mz) {}

	public final long seed;
	/** The land the plot stands on (plot coordinates, levels as the sectors'). */
	private final Land land;
	public final Spec spec;
	public final int hx, hz;
	final int W, D;
	final short[] sec;        // sector of a column, -1 outside
	final short[] h2;         // ground height in half blocks
	final byte[] path;        // 0 none, 1 footpath, 2 the main way, 3 a spur to a door
	byte[] ringD;
	short[] ringH;
	boolean[] blocked;
	final boolean[] wall;
	/** Generation 3: the wall round the leader's court (a block higher). */
	boolean[] lead;
	short[] pd;               // steps to the nearest path
	private int[] sat;
	private boolean satDirty = true;
	public final List<Sector> sectors = new ArrayList<>();
	public final List<Gate> gates = new ArrayList<>();
	public final List<Lot> lots = new ArrayList<>();
	private final List<int[]> lamps = new ArrayList<>();
	private final List<Edge> edges = new ArrayList<>();
	public final int[] tierArea = new int[4];
	public int coreX, coreZ, gateZ;
	/** 2.4.21 (plan generation 10): the stream (1) and its banks (2) by column, null where none was drawn; its size and crossings (see {@link BlueprintStream}). */
	byte[] water;
	public int streamCells, bridges, streamLevel;
	/** How long the plot took to make, in milliseconds. */
	public long madeMs;
	/** 2.4.46 (shaped courts): columns over water, drawn as decks on posts; and holes inside the courts, left as the land made them. Null for drawn plots. */
	boolean[] deck, hole;

	public static BlueprintPlot of(long seed, Spec spec, Land land) { return new BlueprintPlot(seed, spec, land); }

	int idx(int x, int z) { return (x + hx) + (z + hz) * W; }
	boolean in(int x, int z) { return x >= -hx && x <= hx && z >= -hz && z <= hz; }

	/** The sector a column is in, or -1 outside the plot. */
	public int sectorAt(int x, int z) { return in(x, z) ? sec[idx(x, z)] : -1; }
	/** The tier a column is in (OUTER to HIGH), or -1 outside the plot. */
	public int tierAt(int x, int z) { int s = sectorAt(x, z); return s < 0 ? -1 : sectors.get(s).tier; }
	/** Inside the outline: within the sect's walls. */
	public boolean walled(int x, int z) { return sectorAt(x, z) >= 0; }
	/** The ground height of a column (the first free block), 0 outside. */
	public boolean inSector(int x, int z) { return in(x, z) && sec[idx(x, z)] >= 0; }
	/** 2.4.50: a column of the courts that lies under the land, roofed by its rock (a sunken sect). */
	public boolean covered(int x, int z) { return spec.shape != null && inSector(x, z) && spec.shape.covered(x, z); }
	public int heightAt(int x, int z) { return in(x, z) && sec[idx(x, z)] >= 0 ? h2[idx(x, z)] >> 1 : 0; }
	/** Ground with nothing on it: inside the plot, not a path, a wall or a piece. */
	public boolean bare(int x, int z) {
		if (!in(x, z)) return false;
		int i = idx(x, z);
		if (sec[i] < 0 || path[i] != 0 || wall[i] || gateAt(x, z) || water != null && water[i] != 0) return false;
		for (Lot l : lots) if (x >= l.x0 - 1 && x <= l.x1 + 1 && z >= l.z0 - 1 && z <= l.z1 + 1) return false;
		return true;
	}
	/** 2.4.52: ground that a room may be cut under: in the courts, no wall, gate, water or building there or beside it (a path may run over it). */
	public boolean undisturbed(int x, int z) {
		if (!in(x, z)) return false;
		int i = idx(x, z);
		if (sec[i] < 0 || wall[i] || gateAt(x, z) || water != null && water[i] != 0) return false;
		for (Lot l : lots) if (x >= l.x0 - 1 && x <= l.x1 + 1 && z >= l.z0 - 1 && z <= l.z1 + 1) return false;
		return true;
	}
	/** 2.4.52: a column of a lot (a building's ground). */
	public boolean inLot(int x, int z) { for (Lot l : lots) if (x >= l.x0 && x <= l.x1 && z >= l.z0 && z <= l.z1) return true; return false; }
	/** A lamp stands on this column (2.4.21). */
	boolean lampAt(int x, int z) { for (int[] l : lamps) if (l[0] == x && l[1] == z) return true; return false; }
	public boolean pathAt(int x, int z) { return in(x, z) && path[idx(x, z)] != 0; }

	/** Plot cells {x, z} of the ways in a court (tier; -1 every court), main way and footpaths, not the spurs to doors. */
	public List<int[]> pathCells(int tier) {
		List<int[]> out = new ArrayList<>();
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if ((path[i] == 1 || path[i] == 2) && (tier < 0 || (sec[i] >= 0 && sectors.get(sec[i]).tier == tier))) out.add(new int[]{x, z});
		}
		return out;
	}

	/** Plot cells {x, z, tier of the court it stands in, 1 if it is the leader's wall} of every wall: outline, court borders, the leader's wall. */
	public List<int[]> wallCells() {
		List<int[]> out = new ArrayList<>();
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if (wall[i]) out.add(new int[]{x, z, sec[i] >= 0 ? sectors.get(sec[i]).tier : -1, lead != null && lead[i] ? 1 : 0});
		}
		return out;
	}

	/** Plot cells {x, z} down the middle of the main way (the one line of a way five wide, 2.4.8 S1), for the trail inlay. */
	public List<int[]> wayCore() {
		List<int[]> out = new ArrayList<>();
		for (int z = -hz + 2; z <= hz - 2; z++) for (int x = -hx + 2; x <= hx - 2; x++) {
			if (path[idx(x, z)] != 2 || sec[idx(x, z)] < 0 || gateAt(x, z)) continue;
			boolean ax = path[idx(x - 2, z)] == 2 && path[idx(x + 2, z)] == 2 && path[idx(x - 1, z)] == 2 && path[idx(x + 1, z)] == 2;
			boolean az = path[idx(x, z - 2)] == 2 && path[idx(x, z + 2)] == 2 && path[idx(x, z - 1)] == 2 && path[idx(x, z + 1)] == 2;
			if (ax != az) out.add(new int[]{x, z});
		}
		return out;
	}

	/**
	 * The way on foot between two places on the plot (O6), in plot coordinates: the cells {x, z} from the way nearest
	 * (fx, fz) to the way nearest (tx, tz), first to last, along paths, spurs to doors and gateways. Null if either
	 * end is more than 40 blocks from a way, or the ways do not join them.
	 */
	public List<int[]> route(int fx, int fz, int tx, int tz) { return route(fx, fz, tx, tz, tx, tz); }

	/**
	 * The same to a place that covers a box (a piece's zone): the way ends at a spur to a door in the box if there is
	 * one (so not on a path that runs behind the piece), else at the way nearest its middle.
	 */
	public synchronized List<int[]> route(int fx, int fz, int bx0, int bz0, int bx1, int bz1) {
		int a = nearestWay(fx, fz, 40);
		if (a < 0) return null;
		// the search's arrays are kept with the plot and a visit is marked by a stamp, not cleared (Fable, 55: 5 MB a call before)
		if (rPrev == null) { rPrev = new int[W * D]; rQueue = new int[W * D]; rSeen = new int[W * D]; rEnd = new int[W * D]; }
		int stamp = ++rStamp;
		boolean any = false;
		for (int z = Math.min(bz0, bz1) - 2; z <= Math.max(bz0, bz1) + 2; z++) for (int x = Math.min(bx0, bx1) - 2; x <= Math.max(bx0, bx1) + 2; x++)
			if (in(x, z) && path[idx(x, z)] == 3) { rEnd[idx(x, z)] = stamp; any = true; }
		if (!any) { int b = nearestWay((bx0 + bx1) / 2, (bz0 + bz1) / 2, 40); if (b < 0) return null; rEnd[b] = stamp; }
		int[] prev = rPrev, queue = rQueue, seen = rSeen;
		int head = 0, tail = 0, hit = -1;
		prev[a] = a; seen[a] = stamp; queue[tail++] = a;
		while (head < tail) {
			int i = queue[head++];
			if (rEnd[i] == stamp) { hit = i; break; }
			int x = i % W, z = i / W;
			for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dz == 0 || x + dx < 0 || x + dx >= W || z + dz < 0 || z + dz >= D) continue;
				int j = i + dx + dz * W;
				if (seen[j] == stamp || !walkable(j)) continue;
				seen[j] = stamp; prev[j] = i; queue[tail++] = j;
			}
		}
		if (hit < 0) return null;
		java.util.ArrayList<int[]> out = new java.util.ArrayList<>();
		for (int i = hit; ; i = prev[i]) { out.add(new int[]{i % W - hx, i / W - hz}); if (i == a) break; }
		java.util.Collections.reverse(out);
		return out;
	}
	private int[] rPrev, rQueue, rSeen, rEnd;
	private int rStamp;

	/** Can one walk this column as a way: a path, a spur, or a gateway? */
	private boolean walkable(int i) {
		if (path[i] != 0) return true;
		int x = i % W - hx, z = i / W - hz;
		for (Gate g : gates) if (Math.abs(g.x - x) <= g.open && Math.abs(g.z - z) <= g.deep + 1) return true;
		return false;
	}

	/** The index of the way column nearest (x, z), within r; -1 if there is none. */
	private int nearestWay(int x, int z, int r) {
		int best = -1, bd = Integer.MAX_VALUE;
		for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
			int d = dx * dx + dz * dz;
			if (d >= bd || !in(x + dx, z + dz)) continue;
			int i = idx(x + dx, z + dz);
			if (walkable(i)) { bd = d; best = i; }
		}
		return best;
	}

	/** The first lot holding the piece with this id, or null. Its way in is at (x, z), facing +z turned by quarters (see Piece). */
	public Lot lot(String id) { for (Lot l : lots) if (l.piece != null && id.equals(l.piece.id())) return l; return null; }
	/** Is this column in a gateway (within three blocks of a gate)? */
	public boolean gateAt(int x, int z) {
		if (spec.v >= 3) { for (Gate g : gates) if (Math.abs(g.x - x) <= g.half + 1 && Math.abs(g.z - z) <= g.deep + 1) return true; return false; }
		for (Gate g : gates) if (Math.abs(g.x - x) <= 4 && Math.abs(g.z - z) <= 3) return true;
		return false;
	}
	private Gate gateHolding(int x, int z) { for (Gate g : gates) if (g.holds(x, z)) return g; return null; }

	private BlueprintPlot(long seed, Spec sp, Land land) {
		long t0 = System.nanoTime();
		this.seed = seed; this.spec = sp; this.land = land;
		double rx = Math.sqrt(sp.area / (Math.PI * sp.stretch)), rz = rx * sp.stretch;
		hx = (int) Math.ceil(rx * 1.28) + RING + 3; hz = (int) Math.ceil(rz * 1.28) + RING + 3;
		W = 2 * hx + 1; D = 2 * hz + 1;
		sec = new short[W * D]; h2 = new short[W * D]; path = new byte[W * D]; ringD = new byte[W * D]; ringH = new short[W * D];
		blocked = new boolean[W * D]; wall = new boolean[W * D]; pd = new short[W * D];
		if (sp.v >= 3) lead = new boolean[W * D];
		Arrays.fill(sec, (short) -1);
		byte[] zone = null;
		if (sp.shape != null) zone = shapeOutline(); else outline(rx, rz);
		if (sp.v >= 3) straightGate();
		if (zone != null) shapeTiers(zone); else tiers(rx, rz);
		cut();
		if (zone != null) {
			// the core's heart (the vein rooms) is the largest sector of the core, not the plot's middle (the leader's)
			Sector big = null;
			for (Sector q : sectors) if (q.tier == CORE && (big == null || q.area > big.area)) big = q;
			if (big != null) { coreX = big.x; coreZ = big.z; }
		}
		List<Edge> all = borders();
		levels(land);
		paths(all);
		heights();
		walls();
		ring();
		distances();
		madeMs = (System.nanoTime() - t0) / 1_000_000;
	}

	/* ------------------------------------------------------------------ the outline and the tiers */

	private void outline(double rx, double rz) {
		double p1 = BlueprintKit.rnd(seed, 1, 0, 0) * Math.PI * 2, p2 = BlueprintKit.rnd(seed, 2, 0, 0) * Math.PI * 2, p3 = BlueprintKit.rnd(seed, 3, 0, 0) * Math.PI * 2;
		for (int z = -hz + RING; z <= hz - RING; z++) for (int x = -hx + RING; x <= hx - RING; x++) {
			double a = Math.atan2(z / rz, x / rx), r = Math.sqrt(x * x / (rx * rx) + z * z / (rz * rz));
			double lim = 1 + 0.10 * Math.sin(2 * a + p1) + 0.07 * Math.sin(3 * a + p2) + 0.04 * Math.sin(5 * a + p3) + 0.035 * BlueprintKit.rough(seed + 3, x / 28.0, z / 28.0);
			if (r <= lim) sec[idx(x, z)] = -2;
		}
	}

	/** 2.4.46: the outline of given courts; returns each column's code (tier, DECK, HOLE, OUT). */
	private byte[] shapeOutline() {
		byte[] zone = new byte[W * D];
		Arrays.fill(zone, (byte) com.myriadthunder.core.SectLand.OUT);
		deck = new boolean[W * D]; hole = new boolean[W * D];
		for (int z = -hz + RING; z <= hz - RING; z++) for (int x = -hx + RING; x <= hx - RING; x++) {
			int i = idx(x, z), c = spec.shape.zone(x, z);
			zone[i] = (byte) c;
			if (c == com.myriadthunder.core.SectLand.HOLE) { hole[i] = true; continue; }
			if (c < 0) continue;
			sec[i] = -2;
			deck[i] = (c & com.myriadthunder.core.SectLand.DECK) != 0;
		}
		return zone;
	}

	/** 2.4.46: every inside column of given courts takes its tier (as -2 - tier); a column the gate's straight stretch added is the outer sect's. */
	private void shapeTiers(byte[] zone) {
		for (int i = 0; i < sec.length; i++) {
			if (sec[i] != -2) continue;
			int c = zone[i];
			sec[i] = (short) (-2 - (c < 0 ? OUTER : c & 3));
			if (c >= 0 || !hole[i]) continue;
			hole[i] = false;
		}
		coreX = 0; coreZ = 0;
		for (int z = hz; z >= -hz; z--) if (sec[idx(0, z)] < -1) { gateZ = z; break; }
	}

	/** Generation 3: the outline runs straight across the main gate's stretch, so the gate and its towers stand square on the wall. */
	private void straightGate() {
		int zb = Integer.MIN_VALUE;
		for (int z = hz; z >= -hz; z--) if (sec[idx(0, z)] == -2) { zb = z; break; }
		if (zb == Integer.MIN_VALUE) return;
		int run = 5 + 7 + GATE_WING;
		for (int x = -run; x <= run; x++) for (int z = zb - 14; z <= hz - RING; z++) sec[idx(x, z)] = (short) (z <= zb ? -2 : -1);
	}

	private double u(int x, int z, double rx, double rz) { return 0.5 - z / (2 * rz) + 0.05 * BlueprintKit.noise(seed + 5, x / 80.0, z / 80.0) - 0.04 * (x / rx) * (x / rx); }

	/** Mark every inside column with its tier (as -2 - tier), by area: the core a round court, the rest in bands from the gate. */
	private void tiers(double rx, double rz) {
		int n = 0;
		for (short s : sec) if (s == -2) n++;
		double[] us = new double[n];
		int k = 0;
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) if (sec[idx(x, z)] == -2) us[k++] = u(x, z, rx, rz);
		Arrays.sort(us);
		// the core sits astride the line between the inner sect and the residences
		double uc = us[(int) (n * (spec.share[0] + spec.share[1] + spec.share[2] * 0.5))], rc = Math.sqrt(n * spec.share[2] / Math.PI);
		coreX = 0; coreZ = 0;
		for (int z = hz; z >= -hz; z--) if (sec[idx(0, z)] == -2 && u(0, z, rx, rz) >= uc) { coreZ = z - (int) (rc * 0.3); break; }
		int rest = 0;
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if (sec[i] != -2) continue;
			double d = Math.sqrt((x - coreX) * (x - coreX) + (z - coreZ) * (z - coreZ)) + 3 * BlueprintKit.noise(seed + 7, x / 14.0, z / 14.0);
			if (d <= rc) sec[i] = -2 - CORE; else rest++;
		}
		double[] ur = new double[rest];
		k = 0;
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) if (sec[idx(x, z)] == -2) ur[k++] = u(x, z, rx, rz);
		Arrays.sort(ur);
		double left = 1 - spec.share[2], t1 = ur[Math.min(rest - 1, (int) (rest * spec.share[0] / left))], t2 = ur[Math.min(rest - 1, (int) (rest * (spec.share[0] + spec.share[1]) / left))];
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if (sec[i] != -2) continue;
			double uu = u(x, z, rx, rz);
			sec[i] = (short) (-2 - (uu < t1 ? OUTER : uu < t2 ? INNER : HIGH));
		}
		for (int z = hz; z >= -hz; z--) if (sec[idx(0, z)] < -1) { gateZ = z; break; }
	}

	/** Cut each tier into sectors of about the same size and give every column its sector. */
	private void cut() {
		int[] first = new int[5];
		for (int t = 0; t < 4; t++) {
			first[t] = sectors.size();
			IntArrayList cx = new IntArrayList(), cz = new IntArrayList();
			int cols = 0;
			for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) if (sec[idx(x, z)] == -2 - t) { cols++; if ((x & 3) == 0 && (z & 3) == 0) { cx.add(x); cz.add(z); } }
			tierArea[t] = cols;
			if (cx.isEmpty()) continue;
			if (spec.shape != null) { shapeSeeds(t, cx.getInt(0), cz.getInt(0)); continue; }
			int n = Math.max(1, (int) Math.round(cols / (double) spec.sector[t]));
			if (t == HIGH) n = Math.max(n, spec.peaks + 3);
			n = Math.min(n, cx.size());
			double[] sx = new double[n], sz = new double[n];
			// start well apart, then let each seed drift to the middle of what is nearest to it
			int f0 = (int) (BlueprintKit.rnd(seed, 20 + t, 0, 0) * cx.size());
			sx[0] = cx.getInt(f0); sz[0] = cz.getInt(f0);
			double[] best = new double[cx.size()];
			Arrays.fill(best, Double.MAX_VALUE);
			for (int s = 1; s < n; s++) {
				int far = 0;
				for (int c = 0; c < cx.size(); c++) {
					double d = sq(cx.getInt(c) - sx[s - 1]) + sq(cz.getInt(c) - sz[s - 1]);
					if (d < best[c]) best[c] = d;
					if (best[c] > best[far]) far = c;
				}
				sx[s] = cx.getInt(far); sz[s] = cz.getInt(far);
			}
			for (int it = 0; it < 8; it++) {
				double[] ax = new double[n], az = new double[n];
				int[] an = new int[n];
				for (int c = 0; c < cx.size(); c++) {
					int b = 0;
					double bd = Double.MAX_VALUE;
					for (int s = 0; s < n; s++) { double d = sq(cx.getInt(c) - sx[s]) + sq(cz.getInt(c) - sz[s]); if (d < bd) { bd = d; b = s; } }
					ax[b] += cx.getInt(c); az[b] += cz.getInt(c); an[b]++;
				}
				for (int s = 0; s < n; s++) if (an[s] > 0) { sx[s] = ax[s] / an[s]; sz[s] = az[s] / an[s]; }
			}
			for (int s = 0; s < n; s++) {
				Sector q = new Sector();
				q.id = sectors.size(); q.tier = t; q.fx = sx[s]; q.fz = sz[s];
				sectors.add(q);
			}
			if (t == HIGH) roles(sectors.subList(first[t], sectors.size()));
		}
		first[4] = sectors.size();
		// every column joins the nearest seed of its tier; the borders wander a little so that no edge is straight
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if (sec[i] >= -1) continue;
			int t = -2 - sec[i], b = first[t];
			double wx = x + 3 * BlueprintKit.noise(seed + 11, x / 9.0, z / 9.0), wz = z + 3 * BlueprintKit.noise(seed + 12, x / 9.0, z / 9.0), bd = Double.MAX_VALUE;
			for (int s = first[t]; s < first[t + 1]; s++) { Sector q = sectors.get(s); double d = sq(wx - q.fx) + sq(wz - q.fz) - q.more; if (d < bd) { bd = d; b = s; } }
			sec[i] = (short) b;
		}
		if (spec.shape != null) dropEmpty();
		double[] mx = new double[sectors.size()], mz = new double[sectors.size()];
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int s = sec[idx(x, z)];
			if (s < 0) continue;
			Sector q = sectors.get(s);
			q.area++; mx[s] += x; mz[s] += z;
			q.x0 = Math.min(q.x0, x); q.x1 = Math.max(q.x1, x); q.z0 = Math.min(q.z0, z); q.z1 = Math.max(q.z1, z);
		}
		// the middle of a sector must be a column of its own (a sector that bends round the core has its mean outside it)
		double[] bd = new double[sectors.size()];
		Arrays.fill(bd, Double.MAX_VALUE);
		for (Sector q : sectors) if (q.area > 0) { q.fx = mx[q.id] / q.area; q.fz = mz[q.id] / q.area; }
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int s = sec[idx(x, z)];
			if (s < 0) continue;
			Sector q = sectors.get(s);
			double d = sq(x - q.fx) + sq(z - q.fz);
			if (d < bd[s]) { bd[s] = d; q.x = x; q.z = z; }
		}
	}

	/** 2.4.46: the sectors of one tier of given courts, from the shape's seeds (one at the tier's first column if it gives none). */
	private void shapeSeeds(int t, int x0, int z0) {
		int before = sectors.size();
		for (double[] sd : spec.shape.seeds()) {
			if ((int) sd[2] != t) continue;
			Sector q = new Sector();
			q.id = sectors.size(); q.tier = t; q.fx = sd[0]; q.fz = sd[1];
			q.leader = sd[3] == 1; q.peak = sd[3] == 2;
			sectors.add(q);
		}
		if (sectors.size() > before) return;
		Sector q = new Sector();
		q.id = sectors.size(); q.tier = t; q.fx = x0; q.fz = z0;
		sectors.add(q);
	}

	/** 2.4.46: a given seed whose ground all went to its neighbours is dropped, and the sectors numbered again. */
	private void dropEmpty() {
		int[] n = new int[sectors.size()];
		for (short v : sec) if (v >= 0) n[v]++;
		int[] to = new int[n.length];
		List<Sector> kept = new ArrayList<>();
		for (int s = 0; s < n.length; s++) {
			if (n[s] == 0) { to[s] = -1; continue; }
			Sector q = sectors.get(s);
			to[s] = kept.size(); q.id = kept.size(); kept.add(q);
		}
		if (kept.size() == sectors.size()) return;
		for (int i = 0; i < sec.length; i++) if (sec[i] >= 0) sec[i] = (short) to[sec[i]];
		sectors.clear(); sectors.addAll(kept);
	}

	/**
	 * Who lives where among the residences: the leader behind the core, the elders' peaks out on the two flanks,
	 * the rest (grand elders, seclusion, the cemetery) in the middle at the back. The peaks give up some of their
	 * ground to the others: a peak holds one palace, the leader's sector a great hall.
	 */
	private void roles(List<Sector> high) {
		double rc = Math.sqrt(tierArea[CORE] / Math.PI);
		Sector lead = null;
		for (Sector q : high) if (lead == null || sq(q.fx - coreX) + sq(q.fz - (coreZ - rc - 30)) < sq(lead.fx - coreX) + sq(lead.fz - (coreZ - rc - 30))) lead = q;
		List<Sector> rest = new ArrayList<>(high);
		if (lead != null) { lead.leader = true; rest.remove(lead); }
		rest.sort((a, b) -> Math.abs(a.fx - coreX) != Math.abs(b.fx - coreX) ? Double.compare(Math.abs(b.fx - coreX), Math.abs(a.fx - coreX)) : Integer.compare(a.id, b.id));
		for (int i = 0; i < Math.min(spec.peaks, rest.size()); i++) rest.get(i).peak = true;
		for (Sector q : high) q.more = q.peak ? 0 : q.leader ? 450 : 350;
	}

	private static double sq(double v) { return v * v; }

	/** Which sectors touch, and the middle of the border each pair shares. */
	private List<Edge> borders() {
		Map<Integer, long[]> sum = new HashMap<>();
		for (int z = -hz; z < hz; z++) for (int x = -hx; x < hx; x++) {
			int a = sec[idx(x, z)];
			if (a < 0) continue;
			for (int k = 0; k < 2; k++) {
				int b = sec[idx(x + (k == 0 ? 1 : 0), z + k)];
				if (b < 0 || b == a) continue;
				long[] v = sum.computeIfAbsent(Math.min(a, b) * 4096 + Math.max(a, b), q -> new long[5]);
				v[0] += x; v[1] += z; v[2]++;
			}
		}
		for (long[] v : sum.values()) { v[0] = Math.round(v[0] / (double) v[2]); v[1] = Math.round(v[1] / (double) v[2]); v[3] = Long.MAX_VALUE; }
		// the border column nearest that middle: the middle of a curved border may lie off it
		Map<Integer, int[]> at = new HashMap<>();
		for (int z = -hz; z < hz; z++) for (int x = -hx; x < hx; x++) {
			int a = sec[idx(x, z)];
			if (a < 0) continue;
			for (int k = 0; k < 2; k++) {
				int b = sec[idx(x + (k == 0 ? 1 : 0), z + k)];
				if (b < 0 || b == a) continue;
				int key = Math.min(a, b) * 4096 + Math.max(a, b);
				long[] v = sum.get(key);
				long d = (x - v[0]) * (x - v[0]) + (z - v[1]) * (z - v[1]);
				if (d < v[3]) { v[3] = d; at.put(key, new int[]{x, z}); }
			}
		}
		List<Edge> out = new ArrayList<>();
		List<Integer> keys = new ArrayList<>(sum.keySet());
		java.util.Collections.sort(keys);
		for (int key : keys) {
			if (sum.get(key)[2] < 8) continue;   // a border too short to put a path through
			int a = key / 4096, b = key % 4096;
			int[] m = at.get(key);
			out.add(new Edge(a, b, m[0], m[1]));
			sectors.get(a).nb.add(b); sectors.get(b).nb.add(a);
		}
		return out;
	}

	/* ------------------------------------------------------------------ levels */

	private void levels(Land land) {
		List<IntArrayList> hs = new ArrayList<>();
		for (int i = 0; i < sectors.size(); i++) hs.add(new IntArrayList());
		for (int z = -hz; z <= hz; z += 6) for (int x = -hx; x <= hx; x += 6) { int s = sec[idx(x, z)]; if (s >= 0) hs.get(s).add(land.h(x, z)); }
		for (Sector q : sectors) {
			IntArrayList l = hs.get(q.id);
			if (l.isEmpty()) l.add(land.h(q.x, q.z));
			int[] a = l.toIntArray();
			Arrays.sort(a);
			q.lv = a[a.length / 2] + spec.lift[q.tier] + (q.tier <= INNER ? (int) (BlueprintKit.rnd(seed, 30, q.id, 0) * 3) : 0);
		}
		for (int it = 0; it < 10; it++) for (Sector a : sectors) for (int j = 0; j < a.nb.size(); j++) {
			Sector b = sectors.get(a.nb.getInt(j));
			double d = a.lv - b.lv;
			if (Math.abs(d) > spec.maxStep) { double m = (Math.abs(d) - spec.maxStep) / 2 * Math.signum(d); a.lv -= m; b.lv += m; }
		}
		for (Sector q : sectors) {
			if (q.peak) q.lv += spec.peakLift + (int) (BlueprintKit.rnd(seed, 31, q.id, 0) * 4);
			if (q.leader) q.lv += 2;
			q.level = Math.max(spec.floor, (int) Math.round(q.lv));
		}
		if (spec.shape == null) return;
		// 2.4.46: no sector lies under the floor its shape gives anywhere in it (a caldera's lava)
		int[] low = new int[sectors.size()];
		Arrays.fill(low, Integer.MIN_VALUE);
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) { int s = sec[idx(x, z)]; if (s >= 0) low[s] = Math.max(low[s], spec.shape.floor(x, z)); }
		for (Sector q : sectors) if (low[q.id] > q.level) { q.level = low[q.id]; q.lv = q.level; }
	}

	/* ------------------------------------------------------------------ paths */

	private double cost(Sector a, Sector b) { return Math.sqrt(sq(a.x - b.x) + sq(a.z - b.z)) * (1 + Math.abs(a.level - b.level) / 5.0) * (a.peak || b.peak ? 2 : 1); }

	/** The cheapest way from one sector to another through sectors that are allowed. Empty if there is none. */
	private IntArrayList route(int from, int to, boolean high) {
		int n = sectors.size();
		double[] dist = new double[n];
		int[] prev = new int[n];
		boolean[] done = new boolean[n];
		Arrays.fill(dist, Double.MAX_VALUE); Arrays.fill(prev, -1);
		dist[from] = 0;
		for (;;) {
			int a = -1;
			for (int i = 0; i < n; i++) if (!done[i] && dist[i] < Double.MAX_VALUE && (a < 0 || dist[i] < dist[a])) a = i;
			if (a < 0 || a == to) break;
			done[a] = true;
			Sector A = sectors.get(a);
			for (int j = 0; j < A.nb.size(); j++) {
				Sector B = sectors.get(A.nb.getInt(j));
				if (B.peak || (B.tier == HIGH) != high && B.id != to) continue;
				double d = dist[a] + cost(A, B);
				if (d < dist[B.id]) { dist[B.id] = d; prev[B.id] = a; }
			}
		}
		IntArrayList out = new IntArrayList();
		if (prev[to] < 0 && to != from) return out;
		for (int c = to; c >= 0; c = prev[c]) out.add(0, c);
		return out;
	}

	private Edge edge(List<Edge> all, int a, int b) { for (Edge e : all) if ((e.a == a && e.b == b) || (e.a == b && e.b == a)) return e; return null; }

	private void paths(List<Edge> all) {
		int n = sectors.size();
		int g0 = sec[idx(0, gateZ)], core = sec[idx(coreX, coreZ)], lead = -1;
		for (Sector q : sectors) if (q.leader) lead = q.id;
		boolean[] joined = new boolean[n];
		List<int[]> use = new ArrayList<>();   // {a, b, kind}
		IntArrayList way = route(g0, core, false);
		if (lead >= 0) { IntArrayList back = route(core, lead, true); for (int i = 1; i < back.size(); i++) way.add(back.getInt(i)); }
		if (way.isEmpty()) way.add(g0);
		for (int i = 0; i < way.size(); i++) {
			sectors.get(way.getInt(i)).spine = true; joined[way.getInt(i)] = true;
			if (i > 0) use.add(new int[]{way.getInt(i - 1), way.getInt(i), 2});
		}
		// everything else hangs off the main way: within a tier first, through a wall only when there is no other way
		for (int pass = 0; pass < 2 * n; pass++) {
			Edge bestE = null;
			double bd = Double.MAX_VALUE;
			boolean cross = false;
			for (int c = 0; c < 2 && bestE == null; c++) {
				cross = c == 1;
				for (Edge e : all) {
					if (joined[e.a] == joined[e.b]) continue;
					Sector A = sectors.get(e.a), B = sectors.get(e.b), in = joined[e.a] ? A : B;
					if ((A.tier != B.tier) != cross || ((in.peak || in.leader) && !cross)) continue;   // a peak and the leader's court are ends, not ways through
					double d = cost(A, B);
					if (d < bd) { bd = d; bestE = e; }
				}
			}
			if (bestE == null) break;
			joined[bestE.a] = joined[bestE.b] = true;
			use.add(new int[]{bestE.a, bestE.b, 1});
		}
		// and a few ways round, so that the paths make loops to wander
		for (Edge e : all) {
			Sector A = sectors.get(e.a), B = sectors.get(e.b);
			if (A.tier != B.tier || A.peak || B.peak || A.leader || B.leader || Math.abs(A.level - B.level) > 6) continue;
			boolean have = false;
			for (int[] u : use) if ((u[0] == e.a && u[1] == e.b) || (u[0] == e.b && u[1] == e.a)) { have = true; break; }
			if (!have && BlueprintKit.rnd(seed, 40, e.a, e.b) < 0.3) use.add(new int[]{e.a, e.b, 1});
		}
		// where the paths of a sector meet: a dead end stops a third of the way in, a way through cuts the corner
		double[] sx = new double[n], sz = new double[n];
		int[] sk = new int[n];
		for (int[] u : use) {
			Edge e = edge(all, u[0], u[1]);
			if (e == null) continue;
			for (int k = 0; k < 2; k++) { sx[u[k]] += e.mx; sz[u[k]] += e.mz; sk[u[k]]++; }
		}
		sz[g0] += gateZ - 8; sk[g0]++;
		for (Sector q : sectors) {
			q.px = q.x; q.pz = q.z;
			if (sk[q.id] == 0) continue;
			double mx = sx[q.id] / sk[q.id], mz = sz[q.id] / sk[q.id], w = sk[q.id] == 1 ? (q.peak || q.leader ? 0.2 : 0.35) : sk[q.id] == 2 ? 0.25 : 0.5;
			for (int step = 0; step <= 10; step++) {
				double t = w + (1 - w) * step / 10.0;
				int x = (int) Math.round(mx + (q.x - mx) * t), z = (int) Math.round(mz + (q.z - mz) * t);
				if (in(x, z) && sec[idx(x, z)] == q.id) { q.px = x; q.pz = z; break; }
			}
		}
		// the way in from the world
		Sector G = sectors.get(g0);
		if (spec.v >= 3) gates.add(new Gate(0, gateZ - 1, G.level, -1, OUTER, 5, 12, 3));
		else gates.add(new Gate(0, gateZ - 2, G.level, -1, OUTER, 3, 5, 1));
		stamp(new double[]{0, 0, G.px}, new double[]{gateZ, gateZ - 8, G.pz}, G.level, G.level, 0, 0, 5, 2, false);
		for (int[] u : use) {
			Sector A = sectors.get(u[0]), B = sectors.get(u[1]);
			Edge e = edge(all, u[0], u[1]);
			if (e == null) continue;
			edges.add(e);
			boolean gate = A.tier != B.tier || (spec.v >= 3 && A.leader != B.leader);
			int wide = u[2] == 2 ? 5 : 3;
			double len = Math.sqrt(sq(A.px - e.mx) + sq(A.pz - e.mz)) + Math.sqrt(sq(B.px - e.mx) + sq(B.pz - e.mz));
			int dl = B.level - A.level;
			double ramp = Math.min(len - 6, 2 * Math.abs(dl) + 2);
			if (gate) {
				// straight through the wall, north to south, with the climb on the near side of the gate
				int s = A.pz >= B.pz ? 1 : -1, run = 7;
				if (spec.v >= 3) {
					// the border runs straight across the gate, and the gate stands on the middle of the three wall rows
					straighten(A, B, e.mx, e.mz, s, 3 + 4 + GATE_WING);
					boolean lowerA = A.tier < B.tier || (A.tier == B.tier && B.leader);
					gates.add(new Gate(e.mx, lowerA ? e.mz + 2 * s : e.mz - s, B.level, A.tier, B.tier, 3, 7, 2));
					run = 9;
				} else gates.add(new Gate(e.mx, e.mz, B.level, A.tier, B.tier, 2, 4, 1));
				double[] xs = {A.px, e.mx, e.mx, B.px}, zs = {A.pz, e.mz + run * s, e.mz - run * s, B.pz};
				double near = Math.sqrt(sq(A.px - e.mx) + sq(A.pz - (e.mz + run * s)));
				ramp = Math.max(2, Math.min(near - 3, 2 * Math.abs(dl) + 2));
				stamp(xs, zs, A.level, B.level, Math.max(spec.v >= 3 ? 3 : 2, near - ramp), ramp, wide, u[2], spec.v >= 3);
			} else {
				double at = Math.sqrt(sq(A.px - e.mx) + sq(A.pz - e.mz));
				stamp(new double[]{A.px, e.mx, B.px}, new double[]{A.pz, e.mz, B.pz}, A.level, B.level, Math.max(spec.v >= 3 ? 3 : 2, Math.min(len - ramp - 2, at - ramp / 2)), Math.max(2, ramp), wide, u[2], false);
			}
		}
	}

	/** Generation 3: give the cells of sectors A and B near a gate to one side or the other of a straight east to west border at z = mz. */
	private void straighten(Sector A, Sector B, int mx, int mz, int s, int run) {
		for (int z = mz - 10; z <= mz + 10; z++) for (int x = mx - run; x <= mx + run; x++) {
			if (!in(x, z)) continue;
			int i = idx(x, z), t = sec[i];
			if (t != A.id && t != B.id) continue;
			if ((x == A.x && z == A.z) || (x == B.x && z == B.z) || (x == A.px && z == A.pz) || (x == B.px && z == B.pz)) continue;
			boolean aSide = s > 0 ? z > mz : z < mz;
			sec[i] = (short) (aSide ? A.id : B.id);
		}
	}

	/**
	 * Lay a path along a line. It climbs from one level to the other over the stretch (start, length), half a block
	 * at a time; from generation 3 the main way and a way through a gate (whole) climb a whole block a step, to be
	 * laid as a straight flight of stairs, and no path frays at its edges.
	 */
	private void stamp(double[] xs, double[] zs, int la, int lb, double start, double length, int wide, int kind, boolean whole) {
		boolean v3 = spec.v >= 3;
		whole = v3 && (whole || kind == 2);
		double s = 0;
		int lampAt = 6;
		for (int k = 1; k < xs.length; k++) {
			double dx = xs[k] - xs[k - 1], dz = zs[k] - zs[k - 1], len = Math.sqrt(dx * dx + dz * dz);
			if (len < 0.01) continue;
			for (double t = 0; t <= len; t += 0.5) {
				double px = xs[k - 1] + dx * t / len, pz = zs[k - 1] + dz * t / len, f = lb == la ? 0 : Math.max(0, Math.min(1, (s + t - start) / length));
				short hh = (short) (whole ? 2 * Math.round(la + (lb - la) * f) : Math.round(2 * (la + (lb - la) * f)));
				double r = wide / 2.0 + 0.2 + (v3 ? 0 : 0.5 * BlueprintKit.noise(seed + 50, px / 5.0, pz / 5.0));
				int R = (int) Math.ceil(r);
				for (int oz = -R; oz <= R; oz++) for (int ox = -R; ox <= R; ox++) {
					if (ox * ox + oz * oz > r * r) continue;
					int x = (int) Math.round(px) + ox, z = (int) Math.round(pz) + oz;
					if (!in(x, z) || sec[idx(x, z)] < 0) continue;
					int i = idx(x, z);
					if (path[i] == 0 || ox * ox + oz * oz <= 1) h2[i] = hh;
					path[i] = (byte) Math.max(path[i], kind);
				}
				if (kind == 2 && (int) (s + t) >= lampAt) {
					lampAt += 12;
					int side = (lampAt / 12) % 2 == 0 ? 1 : -1;
					lamps.add(new int[]{(int) Math.round(px - dz / len * (wide / 2.0 + 2) * side), (int) Math.round(pz + dx / len * (wide / 2.0 + 2) * side)});
				}
			}
			s += len;
		}
	}

	/* ------------------------------------------------------------------ heights, walls, the rim */

	private static final int[][] BLUR = {{0, 0}, {0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {3, 3}, {-3, 3}, {3, -3}, {-3, -3}};

	private void heights() {
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z), s = sec[i];
			if (s < 0) { blocked[i] = true; continue; }
			if (path[i] != 0) { blocked[i] = true; continue; }
			Sector own = sectors.get(s);
			double sum = 0;
			boolean same = true;
			for (int[] o : BLUR) {
				int t = in(x + o[0], z + o[1]) ? sec[idx(x + o[0], z + o[1])] : -1;
				if (t != s) same = false;
				Sector q = t < 0 ? own : sectors.get(t);
				// a peak keeps a sheer face: neither it nor the ground at its foot is graded
				sum += q.peak != own.peak || (q.peak && q != own) ? own.level : q.level;
			}
			double h = sum / BLUR.length;
			if (!same && Math.abs(h - own.level) > 0.01) h += 0.45 * BlueprintKit.rough(seed + 21, x / 6.0, z / 6.0);
			h2[i] = (short) (2 * (int) Math.round(h));
			blocked[i] = !same;
		}
		if (spec.crags) crags();
		// the ground beside a path leans towards it, so that a path on a slope is not a trench or a causeway
		short[] nh = h2.clone();
		for (int z = -hz + 2; z <= hz - 2; z++) for (int x = -hx + 2; x <= hx - 2; x++) {
			int i = idx(x, z);
			if (sec[i] < 0 || path[i] != 0) continue;
			int best = 9, ph = 0;
			for (int oz = -2; oz <= 2; oz++) for (int ox = -2; ox <= 2; ox++) {
				int j = idx(x + ox, z + oz), d = Math.max(Math.abs(ox), Math.abs(oz));
				if (path[j] != 0 && d < best) { best = d; ph = h2[j] >> 1; }
			}
			if (best > 2) continue;
			blocked[i] = true;
			int g = h2[i] >> 1;
			nh[i] = (short) (2 * (int) Math.round(best == 1 ? (g + 2.0 * ph) / 3 : (2.0 * g + ph) / 3));
		}
		System.arraycopy(nh, 0, h2, 0, nh.length);
		// 2.4.46: nor any column, ways and crags too
		if (spec.shape != null) for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z);
			if (sec[i] < 0) continue;
			int lo = spec.shape.floor(x, z);
			if (lo > Integer.MIN_VALUE && (h2[i] >> 1) < lo) h2[i] = (short) (2 * lo);
		}
	}

	private static final double[] FALL = {0.80, 0.55, 0.33, 0.16, 0.05};

	/** A peak is a crag, not a box: its rim falls away in broken ledges to the ground beside it. */
	private void crags() {
		byte[] far = new byte[W * D];
		short[] foot = new short[W * D];
		IntArrayList q = new IntArrayList();
		for (int z = -hz + 1; z < hz; z++) for (int x = -hx + 1; x < hx; x++) {
			int i = idx(x, z), s = sec[i];
			if (s < 0 || !sectors.get(s).peak) continue;
			Sector own = sectors.get(s);
			int low = Integer.MAX_VALUE;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] != s) low = Math.min(low, sec[j] < 0 ? own.level - spec.peakLift : sectors.get(sec[j]).level);
			if (low == Integer.MAX_VALUE) continue;
			far[i] = 1; foot[i] = (short) low; q.add(i);
		}
		for (int at = 0; at < q.size(); at++) {
			int i = q.getInt(at);
			if (far[i] >= FALL.length) continue;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] == sec[i] && far[j] == 0) { far[j] = (byte) (far[i] + 1); foot[j] = foot[i]; q.add(j); }
		}
		for (int k = 0; k < q.size(); k++) {
			int i = q.getInt(k), x = i % W - hx, z = i / W - hz;
			blocked[i] = true;
			if (path[i] != 0) continue;
			Sector own = sectors.get(sec[i]);
			double drop = Math.max(0, own.level - foot[i]) * FALL[far[i] - 1] + 0.9 * BlueprintKit.rough(seed + 23, x / 5.0, z / 5.0);
			h2[i] = (short) (2 * (int) Math.round(Math.min(own.level, own.level - drop)));
		}
	}

	private void walls() {
		if (spec.wall <= 0) return;
		if (spec.v >= 3) { walls3(); return; }
		for (int z = -hz + 2; z <= hz - 2; z++) for (int x = -hx + 2; x <= hx - 2; x++) {
			int i = idx(x, z), s = sec[i];
			if (s < 0) continue;
			int t = sectors.get(s).tier;
			boolean edge = false, way = false;
			for (int oz = -2; oz <= 2; oz++) for (int ox = -2; ox <= 2; ox++) {
				int j = idx(x + ox, z + oz);
				if (path[j] != 0) way = true;
				if (Math.abs(ox) > 1 || Math.abs(oz) > 1) continue;
				int o = sec[j];
				// a crag is its own wall: none round a peak, none at the foot of one
				if (o < 0 ? !sectors.get(s).peak : sectors.get(o).tier > t && !sectors.get(o).peak) edge = true;
			}
			if (edge && !way) { wall[i] = true; blocked[i] = true; }
			else if (edge) blocked[i] = true;
		}
	}

	/**
	 * Generation 3 walls. A wall stands on the lower side of every border with a higher tier, round the outside,
	 * and round the leader's court (rule O15; a crag is still its own wall), and nowhere is it left out for a path:
	 * the only ways through are the gates. Near a gate it is three thick and level with the gate, and runs into the
	 * towers' faces. Where a wall line steps diagonally a filler joins it (O46), so that nothing can slip through.
	 */
	private void walls3() {
		for (int z = -hz + 2; z <= hz - 2; z++) for (int x = -hx + 2; x <= hx - 2; x++) {
			int i = idx(x, z), s = sec[i];
			if (s < 0) continue;
			Sector own = sectors.get(s);
			boolean edge = false, toLeader = false;
			for (int oz = -1; oz <= 1; oz++) for (int ox = -1; ox <= 1; ox++) {
				int o = sec[idx(x + ox, z + oz)];
				if (o == s) continue;
				if (o < 0) { if (!own.peak) edge = true; continue; }
				Sector q = sectors.get(o);
				if (q.peak) continue;
				if (q.tier > own.tier) edge = true;
				if (q.leader && !own.leader && !own.peak) { edge = true; toLeader = true; }
			}
			if (!edge || gateHolding(x, z) != null) continue;
			wall[i] = true; blocked[i] = true; lead[i] = toLeader;
		}
		for (Gate g : gates) {
			int run = g.half + GATE_WING;
			for (int z = g.z - g.deep - 1; z <= g.z + g.deep + 1; z++) for (int x = g.x - run; x <= g.x + run; x++) {
				if (!in(x, z)) continue;
				int i = idx(x, z);
				blocked[i] = true;
				if (sec[i] >= 0 && path[i] == 0) h2[i] = (short) (2 * g.level);
				boolean row = Math.abs(z - g.z) <= 1;
				if (g.holds(x, z)) { wall[i] = false; continue; }
				if (row && Math.abs(x - g.x) > g.half && sec[i] >= 0) { wall[i] = true; if (g.from >= 0 && g.from == g.to) lead[i] = true; h2[i] = (short) (2 * g.level); }
			}
		}
		// join diagonal steps
		for (int z = -hz + 2; z < hz - 2; z++) for (int x = -hx + 2; x <= hx - 2; x++) {
			int i = idx(x, z);
			if (!wall[i]) continue;
			for (int dx = -1; dx <= 1; dx += 2) {
				int j = idx(x + dx, z + 1), a = idx(x + dx, z), b = idx(x, z + 1);
				if (!wall[j] || wall[a] || wall[b]) continue;
				int c = pick(a, b, x + dx, z, x, z + 1);
				if (c < 0) continue;
				wall[c] = true; blocked[c] = true; lead[c] = lead[i] && lead[j];
			}
		}
	}

	/** Of two cells that would join a diagonal step in a wall, the one inside the plot, outside any gate, in the lower tier. -1: neither. */
	private int pick(int a, int b, int ax, int az, int bx, int bz) {
		boolean okA = sec[a] >= 0 && gateHolding(ax, az) == null, okB = sec[b] >= 0 && gateHolding(bx, bz) == null;
		if (okA && okB) return sectors.get(sec[a]).tier <= sectors.get(sec[b]).tier ? a : b;
		return okA ? a : okB ? b : -1;
	}

	/**
	 * The continuity check (O12), pure: with every gate shut, can one walk from outside the plot into it, from a tier
	 * into a higher one, or from the residences into the leader's court? A peak is a crag and counts as a wall.
	 * Returns the cells where one gets through, {x, z, what}: 0 the outline, 1 to 3 the tier above, 4 the leader.
	 */
	public List<int[]> leaks() {
		List<int[]> out = new ArrayList<>();
		for (int t = -1; t <= 3; t++) flood(t, out);
		return out;
	}

	private void flood(int t, List<int[]> out) {
		boolean[] seen = new boolean[W * D];
		IntArrayList q = new IntArrayList();
		// t = -1: from outside; 0 to 2: from that tier up; 3: within the residences, to the leader's court
		for (int z = -hz; z <= hz; z++) for (int x = -hx; x <= hx; x++) {
			int i = idx(x, z), s = sec[i];
			boolean start = t < 0 ? s < 0 && (Math.abs(x) == hx || Math.abs(z) == hz) : s >= 0 && !wall[i] && !sectors.get(s).peak && sectors.get(s).tier == t && !sectors.get(s).leader && gateHolding(x, z) == null;
			if (start) { seen[i] = true; q.add(i); }
		}
		int found = 0;
		for (int n = 0; n < q.size(); n++) {
			int i = q.getInt(n), x = i % W - hx, z = i / W - hz;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) {
				int jx = j % W - hx, jz = j / W - hz;
				if (j < 0 || j >= sec.length || seen[j] || !in(jx, jz) || Math.abs(jx - x) > 1) continue;
				int s = sec[j];
				if (s >= 0 && (wall[j] || sectors.get(s).peak || gateHolding(jx, jz) != null)) continue;
				Sector q2 = s < 0 ? null : sectors.get(s);
				boolean beyond = t < 0 ? q2 != null : q2 != null && (t < 3 ? q2.tier > t : q2.leader);
				if (beyond) { if (found++ < 20) out.add(new int[]{x, z, t + 1}); seen[j] = true; continue; }
				if (t >= 0 && s < 0) continue;
				seen[j] = true; q.add(j);
			}
		}
	}

	/** Outside the outline the land is eased towards the plot over a few blocks. */
	private void ring() {
		IntArrayList q = new IntArrayList();
		for (int z = -hz + 1; z < hz; z++) for (int x = -hx + 1; x < hx; x++) {
			int i = idx(x, z);
			if (sec[i] >= 0 && (sec[i - 1] < 0 || sec[i + 1] < 0 || sec[i - W] < 0 || sec[i + W] < 0)) { q.add(i); ringH[i] = (short) (h2[i] >> 1); }
		}
		for (int at = 0; at < q.size(); at++) {
			int i = q.getInt(at), d = ringD[i];
			if (d >= RING) continue;
			int x = i % W, z = i / W;
			if (x < 1 || z < 1 || x >= W - 1 || z >= D - 1) continue;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] < 0 && ringD[j] == 0 && (hole == null || !hole[j])) { ringD[j] = (byte) (d + 1); ringH[j] = ringH[i]; q.add(j); }
		}
	}

	private void distances() {
		Arrays.fill(pd, Short.MAX_VALUE);
		IntArrayList q = new IntArrayList();
		for (int i = 0; i < pd.length; i++) if (path[i] != 0) { pd[i] = 0; q.add(i); }
		for (int at = 0; at < q.size(); at++) {
			int i = q.getInt(at), x = i % W, z = i / W;
			if (x < 1 || z < 1 || x >= W - 1 || z >= D - 1 || pd[i] >= 120) continue;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] >= 0 && !wall[j] && pd[j] == Short.MAX_VALUE) { pd[j] = (short) (pd[i] + 1); q.add(j); }
		}
	}

	/* ------------------------------------------------------------------ lots */

	private void sat() {
		if (sat == null) sat = new int[(W + 1) * (D + 1)];
		for (int z = 0; z < D; z++) {
			int row = 0;
			for (int x = 0; x < W; x++) { row += blocked[x + z * W] ? 1 : 0; sat[(x + 1) + (z + 1) * (W + 1)] = sat[(x + 1) + z * (W + 1)] + row; }
		}
		satDirty = false;
	}

	private boolean free(int x0, int z0, int x1, int z1) {
		if (x0 < -hx || z0 < -hz || x1 > hx || z1 > hz) return false;
		int a = x0 + hx, b = z0 + hz, c = x1 + hx + 1, d = z1 + hz + 1;
		return sat[c + d * (W + 1)] - sat[a + d * (W + 1)] - sat[c + b * (W + 1)] + sat[a + b * (W + 1)] == 0;
	}

	static int rx(int q, int lx, int lz) { return switch (q & 3) { case 1 -> -lz; case 2 -> -lx; case 3 -> lz; default -> lx; }; }
	static int rz(int q, int lx, int lz) { return switch (q & 3) { case 1 -> lx; case 2 -> -lz; case 3 -> -lx; default -> lz; }; }

	/**
	 * Find room for a piece. tier: which tier it belongs in. want: ANY, SPINE (on the main way), PEAK (an elder
	 * peak that has nothing yet), LEADER (the leader's sector) or BACK (residences that are neither). Null if no
	 * sector of that kind has room left. The lot is remembered and drawn by {@link #draw}.
	 */
	public Lot place(Piece p, int tier, int want) {
		if (want == GATE) return nearGate(List.of(p), tier, Integer.MAX_VALUE);
		List<Sector> c = new ArrayList<>();
		for (Sector q : sectors) {
			if (q.tier != tier) continue;
			if (want == SPINE && !q.spine) continue;
			if (want == PEAK && (!q.peak || q.pieces > 0)) continue;
			if (want == LEADER && !q.leader) continue;
			if (want == BACK && (q.peak || q.leader)) continue;
			if (want == ANY && tier == HIGH && q.peak) continue;
			c.add(q);
		}
		c.sort((a, b) -> a.pieces != b.pieces ? Integer.compare(a.pieces, b.pieces) : Long.compare(BlueprintKit.mix(seed, 60, a.id, lots.size()), BlueprintKit.mix(seed, 60, b.id, lots.size())));
		for (Sector q : c) { Lot l = placeIn(p, q, want == PEAK || want == LEADER); if (l != null) return l; }
		return null;
	}

	/**
	 * Keep only what answers questions about the plot (sector, tier, height, path, wall, gate) and let go of what
	 * is needed to place and draw pieces: about half the memory. A plot kept to be asked is kept like this.
	 */
	public BlueprintPlot lean() { blocked = null; pd = null; ringD = null; ringH = null; sat = null; return this; }

	/** Find room for a piece on one sector. middle: as near the middle as it will go (else as near a path). */
	public Lot placeIn(Piece p, Sector q, boolean middle) { return placeIn(p, q, middle, null); }

	/**
	 * Generation 3 (O5): put the first of these pieces (largest first) whose door can be within maxWalk steps on foot
	 * of the inside of the main gate, on any sector of the tier, where the walk is shortest; if none can, the one with
	 * the shortest walk. Null if none fits anywhere.
	 */
	public Lot nearGate(List<? extends Piece> sizes, int tier, int maxWalk) {
		Gate g = gates.isEmpty() ? null : gates.get(0);
		if (g == null || g.from() >= 0) return null;
		int[] walk = walk(g.x, g.z - g.deep - 2);
		if (walk == null) return null;
		Piece bp = null; Sector bs = null; double[] bt = null;
		for (Piece p : sizes) {
			for (Sector q : sectors) {
				if (q.tier != tier) continue;
				double[] at = spot(p, q, false, walk);
				if (at != null && (bt == null || at[0] < bt[0])) { bp = p; bs = q; bt = at; }
			}
			if (bt != null && bt[0] <= maxWalk) break;
		}
		return bt == null ? null : commit(bp, bs, (int) bt[1], (int) bt[2], (int) bt[3]);
	}

	/** Steps on foot along the ways from the way nearest (x, z) to every way column (-1 where none goes); null if no way is near. */
	private int[] walk(int x, int z) {
		int a = nearestWay(x, z, 40);
		if (a < 0) return null;
		int[] dist = new int[W * D];
		java.util.Arrays.fill(dist, -1);
		int[] queue = new int[W * D];
		int head = 0, tail = 0;
		dist[a] = 0; queue[tail++] = a;
		while (head < tail) {
			int i = queue[head++], cx = i % W, cz = i / W;
			for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dz == 0 || cx + dx < 0 || cx + dx >= W || cz + dz < 0 || cz + dz >= D) continue;
				int j = i + dx + dz * W;
				if (dist[j] >= 0 || !walkable(j)) continue;
				dist[j] = dist[i] + 1; queue[tail++] = j;
			}
		}
		return dist;
	}

	/** Steps from a door down its spur to a way and on along the ways to where walk was measured from; -1 if it does not get there. */
	private int walkFrom(int[] walk, int door) {
		int i = door, n = 0;
		for (; n < 200 && pd[i] > 0; n++) {
			int nx = i;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (pd[j] < pd[nx]) nx = j;
			if (nx == i) break;
			i = nx;
		}
		return walk[i] < 0 ? -1 : walk[i] + n;
	}

	/** As {@link #placeIn(Piece, Sector, boolean)}, or with walk (see {@link #walk}): the door where the walk is shortest. */
	private Lot placeIn(Piece p, Sector q, boolean middle, int[] walk) {
		double[] at = spot(p, q, middle, walk);
		return at == null ? null : commit(p, q, (int) at[1], (int) at[2], (int) at[3]);
	}

	/** The best place for a piece on a sector: {score, quarters, door x, door z}, or null if it does not fit. */
	private double[] spot(Piece p, Sector q, boolean middle, int[] walk) {
		if (blocked == null) throw new IllegalStateException("this plot was made lean: make one with BlueprintPlot.of to place pieces on");
		if (satDirty) sat();
		int w = p.w(), d = p.d(), bq = -1, bx = 0, bz = 0;
		double best = Double.MAX_VALUE;
		for (int z = q.z0; z <= q.z1; z += 2) for (int x = q.x0; x <= q.x1; x += 2) {
			int i = idx(x, z);
			if (sec[i] != q.id || pd[i] == Short.MAX_VALUE || pd[i] < 2) continue;
			for (int t = 0; t < 4; t++) {
				int ax = x + rx(t, -w / 2 - 1, -d - 1), az = z + rz(t, -w / 2 - 1, -d - 1), cx = x + rx(t, w - w / 2, 0), cz = z + rz(t, w - w / 2, 0);
				int x0 = Math.min(ax, cx), x1 = Math.max(ax, cx), z0 = Math.min(az, cz), z1 = Math.max(az, cz);
				if (!free(x0, z0, x1, z1)) continue;
				int mx = x + rx(t, 0, -d / 2), mz = z + rz(t, 0, -d / 2);
				if (pd[idx(mx, mz)] <= pd[i]) continue;   // the door must be the side nearer the path
				int on = walk == null ? 0 : walkFrom(walk, i);
				if (on < 0) continue;
				double score = walk != null ? on
					: middle ? sq(mx - q.x) + sq(mz - q.z) + pd[i] : pd[i] * 40 + Math.sqrt(sq(mx - q.x) + sq(mz - q.z)) + 8 * BlueprintKit.rnd(seed, 61 + t, x, z);
				if (score < best) { best = score; bq = t; bx = x; bz = z; }
			}
		}
		return bq < 0 ? null : new double[]{best, bq, bx, bz};
	}

	/** Put a piece down at a spot found by {@link #spot}: its lot, the room it takes, and a spur from its door to the path. */
	private Lot commit(Piece p, Sector q, int bq, int bx, int bz) {
		int w = p.w(), d = p.d();
		Lot l = new Lot();
		l.sector = q; l.piece = p; l.x = bx; l.z = bz; l.level = q.level; l.quarters = bq; l.index = lots.size();
		int ax = bx + rx(bq, -w / 2, -d), az = bz + rz(bq, -w / 2, -d), cx = bx + rx(bq, w - w / 2 - 1, -1), cz = bz + rz(bq, w - w / 2 - 1, -1);
		l.x0 = Math.min(ax, cx); l.x1 = Math.max(ax, cx); l.z0 = Math.min(az, cz); l.z1 = Math.max(az, cz);
		for (int z = l.z0 - 2; z <= l.z1 + 2; z++) for (int x = l.x0 - 2; x <= l.x1 + 2; x++) if (in(x, z)) blocked[idx(x, z)] = true;
		// a spur from the door to the path
		int i = idx(bx, bz);
		for (int n = 0; n < 200 && pd[i] > 0; n++) {
			if (path[i] == 0) path[i] = 3;
			blocked[i] = true;
			int nx = i;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (pd[j] < pd[nx]) nx = j;
			if (nx == i) break;
			i = nx;
		}
		satDirty = true;
		q.pieces++;
		lots.add(l);
		return l;
	}

	/** How many columns of a sector are still free to build on. */
	public int room(Sector q) {
		int n = 0;
		for (int z = q.z0; z <= q.z1; z++) for (int x = q.x0; x <= q.x1; x++) { int i = idx(x, z); if (sec[i] == q.id && !blocked[i]) n++; }
		return n;
	}

	/** Fill what room is left in a tier with pieces taken in turn from a list, up to so many. Returns how many were placed. */
	public int fill(int tier, List<? extends Piece> from, int upTo) {
		int n = 0, miss = 0;
		for (int k = 0; n < upTo && miss < from.size(); k++) {
			if (place(from.get(k % from.size()), tier, ANY) != null) { n++; miss = 0; } else miss++;
		}
		return n;
	}

	/* ------------------------------------------------------------------ drawing */

	private static final Mat WAY = Mat.mix(Blocks.STONE_BRICKS, 6, Blocks.CRACKED_STONE_BRICKS, 1, Blocks.MOSSY_STONE_BRICKS, 1, Blocks.POLISHED_ANDESITE, 3).patches(4);
	private static final Mat FOOT = Mat.mix(Blocks.GRAVEL, 4, Blocks.COBBLESTONE, 3, Blocks.MOSSY_COBBLESTONE, 1, Blocks.COARSE_DIRT, 2, Blocks.STONE, 1).patches(3);

	/** The main way and the gates in clean paving (generation 3, O45): no cracked or mossy brick. */
	private static final Mat WAY_CLEAN = Mat.mix(Blocks.STONE_BRICKS, 6, Blocks.POLISHED_ANDESITE, 2).patches(4);

	/** Draw the ground: the sectors at their levels, the banks between them, the paths and their steps, the walls and gates, the lamps along the main way. */
	public void ground(Frame f) {
		if (spec.v >= 3) { ground3(f); return; }
		int bands = BlueprintTerrain.bands(f, 3, 0);
		BlockState wayStep = Blocks.STONE_BRICK_SLAB.defaultBlockState(), footStep = Blocks.COBBLESTONE_SLAB.defaultBlockState();
		for (int z = -hz + 1; z < hz; z++) for (int x = -hx + 1; x < hx; x++) {
			int i = idx(x, z);
			if (sec[i] < 0) {
				if (ringD[i] > 0) f.ease(x, z, ringH[i], ringD[i] / (RING + 1.0));
				continue;
			}
			int h = h2[i] >> 1, steep = 0;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] >= 0) steep = Math.max(steep, Math.abs((h2[j] >> 1) - h));
			if (path[i] == 1 || path[i] == 2) {
				f.column(x, z, h, f.pick(path[i] == 2 ? WAY : FOOT, x, h - 1, z), steep >= 2 ? bands : 0);
				if ((h2[i] & 1) != 0) f.set(x, h, z, path[i] == 2 ? wayStep : footStep);
				continue;
			}
			boolean rock = steep >= 2 || (steep == 1 && sectors.get(sec[i]).peak && BlueprintKit.rnd(seed, x, 70, z) < 0.5);
			BlockState top = path[i] == 3 ? f.pick(FOOT, x, h - 1, z) : f.pick(rock ? Role.ROCK : Role.TURF, x, h - 1, z);
			f.column(x, z, h, top, rock ? bands : 0);
			if (wall[i]) {
				for (int k = 0; k < spec.wall; k++) f.set(x, h + k, z, k == 0 ? Role.BASE : Role.WALL);
				f.set(x, h + spec.wall, z, Role.ROOF_SLAB);
			}
		}
		for (Gate g : gates) f.gate(g.x, g.z, g.level, g.from < 0 ? 3 : 2, true);
		for (int[] l : lamps) {
			if (!in(l[0], l[1])) continue;
			int i = idx(l[0], l[1]);
			if (sec[i] >= 0 && path[i] == 0 && !wall[i] && !gateAt(l[0], l[1])) { f.lamp(l[0], h2[i] >> 1, l[1]); blocked[i] = true; }
		}
		satDirty = true;
	}

	private int h(int i) { return h2[i] >> 1; }

	/**
	 * Generation 3, rule O15: a small gate in the leader's court, the leader's private way to the sealed abyss. The
	 * court stands at the back of the plot, so the abyss is almost never behind it (2 of 18 sects): the gate is on the
	 * side that faces the abyss instead (Opus's reading, flagged in the notes). It is cut through the leader's wall where the wall runs straight
	 * for five cells, the ground is level for three cells either side and the abyss is nearest: an opening three wide
	 * and four high under an arched lintel, a post either side, the ground before it kept clear. It counts as a gate
	 * from then on (the flood check, {@link #gates}). Draw it after the pieces. Returns false where there is none.
	 */
	/** Why the last backGate drew none (for the audit log). */
	public String backWhy = "";

	public boolean backGate(Frame f) {
		if (spec.v < 3 || lead == null) return false;
		Lot ab = lot("abyss");
		Sector q = null;
		for (Sector s : sectors) if (s.leader) q = s;
		if (ab == null || q == null) { backWhy = "no abyss or no leader's court"; return false; }
		backWhy = "abyss at " + ab.x + "," + ab.z + ", court " + q.x + "," + q.z + " (" + q.x0 + ".." + q.x1 + ", " + q.z0 + ".." + q.z1 + ")";
		int best = -1, bestD = Integer.MAX_VALUE;
		boolean bestX = true;
		for (int z = -hz + 4; z < hz - 4; z++) for (int x = -hx + 4; x < hx - 4; x++) {
			int i = idx(x, z);
			if (!wall[i] || !lead[i] || nearGate(x, z, 4)) continue;
			for (int k = 0; k < 2; k++) {
				boolean alongX = k == 0;
				int ux = alongX ? 1 : 0, uz = alongX ? 0 : 1, nx = uz, nz = ux;
				boolean ok = true;
				for (int o = -2; o <= 2 && ok; o++) { int j = idx(x + o * ux, z + o * uz); ok = wall[j] && lead[j] && h(j) == h(i); }
				// a level landing either side, in the court and out of it, at most a block above or below the
				// threshold (and not both above), and nothing else of the wall there
				int above = 0;
				for (int sgn = -1; sgn <= 1 && ok; sgn += 2) {
					int land = Integer.MIN_VALUE;
					for (int o = -1; o <= 1 && ok; o++) for (int t = 1; t <= 3 && ok; t++) {
						int jx = x + o * ux + sgn * t * nx, jz = z + o * uz + sgn * t * nz;
						if (!in(jx, jz)) { ok = false; break; }
						int j = idx(jx, jz);
						if (land == Integer.MIN_VALUE) land = h(j);
						ok = sec[j] >= 0 && !wall[j] && h(j) == land && Math.abs(land - h(i)) <= 1;
						// nothing drawn there that a clear way in would not take away (a building, a pool, a stone)
						for (int yy = land; yy <= land + 2 && ok; yy++) { BlockState there = f.get(jx, yy, jz); ok = there == null || there.isAir() || BlueprintStyle.obstructs(there); }
					}
					if (land > h(i)) above++;
				}
				if (!ok || above > 1) continue;
				int d = (x - ab.x) * (x - ab.x) + (z - ab.z) * (z - ab.z);
				if (d < bestD) { bestD = d; best = i; bestX = alongX; }
			}
		}
		if (best < 0) { backWhy += ": no straight stretch of wall with a landing either side"; return false; }
		int x = best % W - hx, z = best / W - hz, h = h(best), ux = bestX ? 1 : 0, uz = bestX ? 0 : 1, nx = uz, nz = ux;
		int hi = spec.wall + 1;
		net.minecraft.core.Direction plus = bestX ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.SOUTH;
		for (int o = -1; o <= 1; o++) {
			int cx = x + o * ux, cz = z + o * uz;
			for (int yy = h; yy < h + 4; yy++) f.set(cx, yy, cz, Blocks.AIR.defaultBlockState());
			f.set(cx, h + 4, cz, Role.BEAM);
			if (o != 0) {
				BlockState st = f.pick(Role.ROOF, cx, h + 3, cz);
				if (st.hasProperty(net.minecraft.world.level.block.StairBlock.FACING))
					f.set(cx, h + 3, cz, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, o > 0 ? plus : plus.getOpposite()).setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
			}
			f.retop(cx, cz, f.pick(WAY_CLEAN, cx, h - 1, cz));
			wall[idx(cx, cz)] = false;
			// the landings, paved, with a step where a landing lies a block below or above the threshold
			for (int sgn = -1; sgn <= 1; sgn += 2) for (int t = 1; t <= 3; t++) {
				int jx = cx + sgn * t * nx, jz = cz + sgn * t * nz, hl = h(idx(jx, jz));
				f.retop(jx, jz, f.pick(WAY_CLEAN, jx, hl - 1, jz));
				net.minecraft.core.Direction toward = bestX ? (sgn > 0 ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.SOUTH) : (sgn > 0 ? net.minecraft.core.Direction.WEST : net.minecraft.core.Direction.EAST);
				BlockState step = f.pick(Role.STEP, jx, hl, jz);
				if (!step.hasProperty(net.minecraft.world.level.block.StairBlock.FACING)) continue;
				if (t == 1 && hl == h - 1) f.set(jx, hl, jz, step.setValue(net.minecraft.world.level.block.StairBlock.FACING, toward));
				if (t == 1 && hl == h + 1) f.set(cx, h, cz, step.setValue(net.minecraft.world.level.block.StairBlock.FACING, toward.getOpposite()));
			}
		}
		for (int sgn = -1; sgn <= 1; sgn += 2) {
			int px = x + sgn * 2 * ux, pz = z + sgn * 2 * uz;
			for (int yy = h; yy <= h + hi; yy++) f.set(px, yy, pz, Role.PILLAR);
			f.set(px, h + hi + 1, pz, Role.ROOF_SLAB);
			// the ground kept clear three deep before it, inside and out
			if (bestX) f.clear(x - 1, h, sgn > 0 ? z + 1 : z - 3, 3, 3);
			else f.clear(sgn > 0 ? x + 1 : x - 3, h, z - 1, 3, 3);
		}
		// held as the square of the opening and its first landing cells, as its wall may run either way
		gates.add(new Gate(x, z, h, HIGH, HIGH, 1, 1, 1));
		// for pictures and tests: the gate, and a place 8 out from it on the abyss's side
		int out = (bestX ? (ab.z < z ? -1 : 1) : (ab.x < x ? -1 : 1)) * 8, vx = x + nx * out, vz = z + nz * out;
		Blueprint b = f.b;
		b.placed.put("backgate", new int[]{b.ox + f.bx(x, z), b.oy + f.oy + h, b.oz + f.bz(x, z), b.ox + f.bx(x, z), b.oz + f.bz(x, z), b.ox + f.bx(vx, vz), b.oz + f.bz(vx, vz), b.ox + f.bx(vx, vz), b.oz + f.bz(vx, vz)});
		return true;
	}

	/** Generation 3: the way up to the main gate from outside, a level at each step from the gate (null: none). */
	private int[] approach;

	/**
	 * Generation 3: the road outside the sect's main gate (screenshot 06 of 2026-11-11, and a gate that opened into a
	 * hillside). From the gate's face the road runs straight out across the ring, three blocks level, then a block a
	 * step towards the land, paved clean with a stair at each step; a bank either side is faced with the sect's stone
	 * and capped. Returns false for a column it does not hold.
	 */
	private boolean approach(Frame f, int x, int z, BlockState baseSt, int retain) {
		Gate g = gates.isEmpty() || gates.get(0).from >= 0 ? null : gates.get(0);
		if (g == null || land == null) return false;
		int o = x - g.x, d = z - (g.z + g.deep);
		if (d >= RING || d < (Math.abs(o) > g.half ? 2 - g.deep : 1)) return false;
		if (Math.abs(o) > g.open + 2) {
			// an apron of the sect's stone along the face of the towers and of the thick wall beside them, out to two
			// beyond the towers' face (O42)
			if (d > 3 || Math.abs(o) > g.half + GATE_WING + 1) return false;
			if (d <= 2 && Math.abs(o) <= g.half + GATE_WING) { f.column(x, z, g.level, baseSt, retain); return true; }
			// round the apron, where the land stands higher, a stone kerb a block high instead of a cut of bare earth
			int top = land.h(x, z) > g.level ? g.level + 1 : g.level;
			f.column(x, z, top, baseSt, retain);
			if (top > g.level) f.set(x, top, z, Role.ROOF_SLAB);
			return true;
		}
		if (approach == null) {
			approach = new int[RING + 1];
			approach[0] = g.level;
			for (int k = 1; k <= RING; k++) {
				int want = land.h(g.x, g.z + g.deep + Math.min(k + 2, RING)), was = approach[k - 1];
				approach[k] = k <= 3 ? g.level : was + Integer.signum(want - was);
			}
		}
		int w = approach[d];
		if (Math.abs(o) <= g.open) {
			f.column(x, z, w, f.pick(WAY_CLEAN, x, w - 1, z), retain);
			int next = approach[Math.min(d + 1, RING)], prev = approach[d - 1];
			if (next == w + 1 || prev == w + 1) {
				BlockState st = f.pick(Role.STEP, x, w, z);
				if (st.hasProperty(net.minecraft.world.level.block.StairBlock.FACING))
					f.set(x, w, z, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, next == w + 1 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH));
			}
			return true;
		}
		// the banks: faced stone from the road up to the land beside it (at most three), capped
		int side = land.h(x, z), top = Math.max(w, Math.min(side, w + 3));
		f.column(x, z, top, baseSt, retain);
		if (top > w) f.set(x, top, z, Role.ROOF_SLAB);
		return true;
	}
	private boolean way(int i) { return path[i] == 2; }

	/** Is a main way within r columns? */
	private boolean nearWay(int x, int z, int r) {
		for (int oz = -r; oz <= r; oz++) for (int ox = -r; ox <= r; ox++) if (in(x + ox, z + oz) && path[idx(x + ox, z + oz)] == 2) return true;
		return false;
	}

	private boolean nearGate(int x, int z, int r) {
		for (Gate g : gates) if (Math.abs(x - g.x) <= g.half + r && Math.abs(z - g.z) <= g.deep + r) return true;
		return false;
	}

	/**
	 * Generation 3 ground. The main way and every way through a gate are paved clean and climb in straight flights
	 * of stairs, a block a step (O43, O45). A bank beside a flight or near a gate is faced with the sect's stone and
	 * capped (O44). A wall's foot goes down to the lowest ground beside it, so a wall on a slope is one line (O46).
	 * Gates are drawn at their new size on the wall line (O9, O10, O42). The leader's court is a zone of its own (O16).
	 */
	private void ground3(Frame f) {
		int bands = BlueprintTerrain.bands(f, 3, 0);
		BlockState baseSt = f.pal.get(Role.BASE).first();
		int retain = f.strata((wx, wy, wz, dep) -> baseSt);
		BlockState footStep = Blocks.COBBLESTONE_SLAB.defaultBlockState();
		for (int z = -hz + 1; z < hz; z++) for (int x = -hx + 1; x < hx; x++) {
			int i = idx(x, z);
			Gate gate = gateHolding(x, z);
			if (hole != null && hole[i] && gate == null) {
				// 2.4.46: lava or open water inside the courts, left as it is; but the way through a gate is not left
				// to the land where it runs into a hole (the bench found grass standing there on the volcano)
				Gate w = null;
				for (Gate g : gates) if (Math.abs(x - g.x) <= g.open && Math.abs(z - g.z) <= g.deep + 4) { w = g; break; }
				if (w != null) f.column(x, z, w.level, f.pick(WAY_CLEAN, x, w.level - 1, z), retain);
				continue;
			}
			if (deck != null && deck[i] && sec[i] >= 0 && gate == null) { deck(f, x, z, i); continue; }
			if (sec[i] < 0 && gate == null) {
				if (approach(f, x, z, baseSt, retain)) continue;
				if (ringD[i] > 0) f.ease(x, z, ringH[i], ringD[i] / (RING + 1.0));
				continue;
			}
			int h = h(i), steep = 0, lo = h;
			for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (sec[j] >= 0) { steep = Math.max(steep, Math.abs(h(j) - h)); lo = Math.min(lo, h(j)); }
			if (gate != null) { f.column(x, z, gate.level, f.pick(WAY_CLEAN, x, gate.level - 1, z), retain); continue; }
			if (path[i] == 2 || (path[i] != 0 && nearGate(x, z, 9))) {
				f.column(x, z, h, f.pick(WAY_CLEAN, x, h - 1, z), steep >= 2 ? retain : 0);
				// a stair where the way climbs a block
				int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
				for (int[] dd : dirs) {
					int j = idx(x + dd[0], z + dd[1]);
					if (sec[j] < 0 || path[j] == 0 || h(j) != h + 1) continue;
					BlockState st = f.pick(Role.STEP, x, h, z);
					if (st.hasProperty(net.minecraft.world.level.block.StairBlock.FACING)) {
						net.minecraft.core.Direction up = dd[0] > 0 ? net.minecraft.core.Direction.EAST : dd[0] < 0 ? net.minecraft.core.Direction.WEST : dd[1] > 0 ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.NORTH;
						f.set(x, h, z, st.setValue(net.minecraft.world.level.block.StairBlock.FACING, up));
					}
					break;
				}
				continue;
			}
			if (path[i] == 1) {
				f.column(x, z, h, f.pick(FOOT, x, h - 1, z), steep >= 2 ? bands : 0);
				if ((h2[i] & 1) != 0) f.set(x, h, z, footStep);
				continue;
			}
			boolean face = steep >= 2 && (nearWay(x, z, 2) || nearGate(x, z, 6));
			boolean rock = steep >= 2 || (steep == 1 && sectors.get(sec[i]).peak && BlueprintKit.rnd(seed, x, 70, z) < 0.5);
			BlockState top = face ? baseSt : path[i] == 3 ? f.pick(FOOT, x, h - 1, z) : f.pick(rock ? Role.ROCK : Role.TURF, x, h - 1, z);
			f.column(x, z, h, top, face ? retain : rock ? bands : 0);
			if (face && !wall[i]) {
				// the cap of a facing wall, on the side above a lower way
				boolean above = false;
				for (int j : new int[]{i - 1, i + 1, i - W, i + W}) if (path[j] != 0 && h(j) < h) above = true;
				if (above) f.set(x, h, z, Role.ROOF_SLAB);
			}
			if (wall[i]) {
				int hi = spec.wall + (lead[i] ? 1 : 0);
				for (int yy = lo; yy < h; yy++) f.set(x, yy, z, Role.BASE);
				for (int k = 0; k < hi; k++) f.set(x, h + k, z, k == 0 ? Role.BASE : Role.WALL);
				f.set(x, h + hi, z, lead[i] ? Role.ROOF_FULL : Role.ROOF_SLAB);
				if (lead[i]) f.set(x, h + hi + 1, z, Role.ROOF_SLAB);
			}
		}
		for (Gate g : gates) {
			f.greatGate(g.x, g.z, g.level, g.from < 0, g.from >= 0, g.from == INNER && g.to == CORE ? 2 : 1);
			if (g.from < 0 && spec.v >= 11) f.gateLeaves(g.x, g.z, g.level);   // 2.4.28: the colossal leaves
		}
		for (int[] l : lamps) {
			if (!in(l[0], l[1])) continue;
			int i = idx(l[0], l[1]);
			if (sec[i] >= 0 && path[i] == 0 && !wall[i] && !gateAt(l[0], l[1])) { f.lamp(l[0], h2[i] >> 1, l[1]); blocked[i] = true; }
		}
		// the leader's court: one zone a run of columns, rows of the same run merged
		for (Sector q : sectors) {
			if (!q.leader) continue;
			int rz0 = 0, ra = 0, rb = -1;
			for (int z = q.z0; z <= q.z1 + 1; z++) {
				int a = Integer.MAX_VALUE, b = Integer.MIN_VALUE;
				if (z <= q.z1) for (int x = q.x0; x <= q.x1; x++) if (sec[idx(x, z)] == q.id && !wall[idx(x, z)]) { a = Math.min(a, x); b = Math.max(b, x); }
				if (a == ra && b == rb) continue;
				if (rb >= ra) f.zone("leadercourt", "The sect leader's court", ra, q.level - 6, rz0, rb, q.level + 40, z - 1, com.myriadthunder.core.Data.RANK_GRAND, 0, 0);
				ra = a; rb = b; rz0 = z;
			}
		}
		satDirty = true;
	}

	/**
	 * 2.4.46: a column of the courts over water (piers, bridges, an island's shallows): a deck of planks at the
	 * sector's level on posts down to the bed every fourth block, the water left under it; a rail where a wall would stand.
	 */
	private void deck(Frame f, int x, int z, int i) {
		int h = h(i), bed = land.h(x, z);
		f.set(x, h - 1, z, Role.PLANK);
		// the posts start well under the planned bed (Fable 75: the real bed lies up to 6 lower)
		if ((x & 3) == 0 && (z & 3) == 0 || wall[i] && ((x + z) & 3) == 0) for (int y = bed - 6; y < h - 1; y++) f.set(x, y, z, Role.LOG);
		if (wall[i]) f.set(x, h, z, Role.RAIL);
	}

	/** Draw every piece that has been placed, each in a frame of its own turned to face its path. */
	public void draw(Frame f) {
		Blueprint b = f.b;
		for (Lot l : lots) {
			b.look = BlueprintStyle.of(b.v, l.sector.tier, l.piece.id());
			b.drawing = l.piece.id();
			int zones = b.zones.size(), built = b.buildings.size();
			Frame g = f.at(l.x, l.level, l.z).turned(l.quarters).salt(1000 + l.index);
			int pw = l.piece.w(), pd = l.piece.d();
			// where each piece stands, in world coordinates, for pictures and tests: middle, front corner, a view of that corner, a view of the way in
			b.placed.putIfAbsent(l.piece.id(), new int[]{b.ox + g.bx(0, -pd / 2), b.oy + g.oy, b.oz + g.bz(0, -pd / 2),
				b.ox + g.bx(pw - pw / 2 - 1, -1), b.oz + g.bz(pw - pw / 2 - 1, -1), b.ox + g.bx(pw - pw / 2 + 5, 5), b.oz + g.bz(pw - pw / 2 + 5, 5),
				b.ox + g.bx(0, 7), b.oz + g.bz(0, 7)});
			l.piece.draw(g, l);
			// a zone of a building of more than one storey reaches its top floor
			int top = Integer.MIN_VALUE;
			for (int i = built; i < b.buildings.size(); i++) {
				b.buildings.get(i).tier = l.sector.tier;
				if (b.buildings.get(i).floors > 1) top = Math.max(top, b.buildings.get(i).top);
			}
			if (top != Integer.MIN_VALUE) for (int i = zones; i < b.zones.size(); i++) b.zones.get(i).y1 = Math.max(b.zones.get(i).y1, b.oy + top);
		}
		b.look = null; b.drawing = null;
	}

	/**
	 * A map of the plot as a picture, one pixel a column: tiers by colour (outer green, inner blue, core gold,
	 * residences red), shaded by height, with paths, walls and the lots of the pieces. For looking at a plot
	 * without starting the game (MT_PLOTMAP=1 writes one for every plot drawn).
	 */
	public java.awt.image.BufferedImage map() {
		java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W, D, java.awt.image.BufferedImage.TYPE_INT_RGB);
		int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
		for (Sector q : sectors) { lo = Math.min(lo, q.level); hi = Math.max(hi, q.level); }
		int[][] base = {{96, 160, 88}, {88, 132, 190}, {214, 180, 70}, {190, 96, 88}};
		for (int z = 0; z < D; z++) for (int x = 0; x < W; x++) {
			int i = x + z * W, rgb;
			if (sec[i] < 0) rgb = ringD != null && ringD[i] > 0 ? 0x30382c : 0x202420;
			else {
				Sector q = sectors.get(sec[i]);
				double k = 0.62 + 0.38 * ((h2[i] >> 1) - lo) / Math.max(1.0, hi - lo) + ((q.id * 37) % 7 - 3) * 0.012;
				int[] c = base[q.tier];
				rgb = ((int) Math.min(255, c[0] * k) << 16) | ((int) Math.min(255, c[1] * k) << 8) | (int) Math.min(255, c[2] * k);
				if (path[i] == 2) rgb = 0xf2ead8; else if (path[i] == 1) rgb = 0xcfc4a8; else if (path[i] == 3) rgb = 0xa89f88;
				if (wall[i]) rgb = 0x1a1a1a;
				if (water != null && water[i] == 1) rgb = path[i] != 0 ? 0x8a6a4a : 0x2a6af0;
			}
			im.setRGB(x, z, rgb);
		}
		for (Lot l : lots) for (int z = l.z0; z <= l.z1; z++) for (int x = l.x0; x <= l.x1; x++) {
			boolean edge = x == l.x0 || x == l.x1 || z == l.z0 || z == l.z1;
			im.setRGB(x + hx, z + hz, edge ? 0x3a2a1a : 0x8a6a4a);
		}
		for (Lot l : lots) im.setRGB(l.x + hx, l.z + hz, 0xff3030);
		for (Gate g : gates) for (int o = -3; o <= 3; o++) im.setRGB(g.x + o + hx, g.z + hz, 0xff00ff);
		return im;
	}

	/** One line for the log: the area of each tier and its share, how many sectors, how many pieces. */
	public String describe() {
		int all = tierArea[0] + tierArea[1] + tierArea[2] + tierArea[3], lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
		for (Sector q : sectors) { lo = Math.min(lo, q.level); hi = Math.max(hi, q.level); }
		StringBuilder sb = new StringBuilder("plot " + all + " blocks (");
		for (int t = 0; t < 4; t++) sb.append(t == 0 ? "" : ", ").append(TIERS[t].toLowerCase()).append(' ').append(Math.round(1000.0 * tierArea[t] / all) / 10.0).append('%');
		return sb.append("), ").append(sectors.size()).append(" sectors at levels ").append(lo).append(" to ").append(hi).append(", ").append(edges.size()).append(" paths, ").append(gates.size()).append(" gates, ").append(lots.size()).append(" pieces, made in ").append(madeMs).append(" ms").toString();
	}
}
