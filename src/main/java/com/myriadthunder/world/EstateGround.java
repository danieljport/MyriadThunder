package com.myriadthunder.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.myriadthunder.world.Blueprint.st;

/**
 * 2.5.1.6: the ground of a family estate (design section 4): terraces for the flats its drawer declares, the wall ring, the
 * gate's forecourt and the approach out to the ground's edge, stairs where the axis climbs a face, the skirt eased to the
 * land and kerbed where the land stands higher.
 *
 * The terrace math is a copy of the town's, not a call into it, so that the town prints cannot move and the town's own ease
 * can change freely: TownWards.Plan.heights (the relief kept at 0.6, smoothed twice and made no steeper than a third, then
 * each flat clamped against those declared before it), TownWards.Plan.smooth and lipschitz, the ease walk of
 * TownWards.Plan.ease, the kerb of TownWards.Plan.bankKerb, the half steps of TownWards.Plan.steps and the mason strata of
 * TownWards.Plan.draw. Only the bound between two flats differs: a third of the gap between them, but never less than a
 * face (4 blocks, 8 in a mountain stronghold), so that bands that touch can stand as terraces.
 */
final class EstateGround {
	/** The survey's spacing, and the steepest the land is kept (as a town's). */
	static final int STEP = 12;
	static final double SLOPE = 1.0 / 3, KEEP = 0.6;
	/** What a column of the ground is. */
	static final byte FREE = 0, INSIDE = 1, RING = 2, PAD = 3, APPROACH = 4, STAIR = 5, WATER = 6;

	final EstateKit k;
	final int G, W;
	final float[] fr, nat;
	final short[] h;
	final byte[] use;
	final List<int[]> flats = new ArrayList<>();   // local u0, v0, u1, v1, lift, and the height it takes
	int mason;
	boolean levelled;
	/** The gate's height, the forecourt's half width and its rows inside and out, and the approach's half width. */
	int hg, padHalf, padIn, padOut, apHalf;
	/** The faces of more than two blocks a parapet stands on (filled in by parapets()). */
	int parapets;

	EstateGround(EstateKit k) {
		this.k = k;
		G = k.e.ground;
		W = 2 * G + 1;
		fr = new float[W * W];
		nat = new float[W * W];
		h = new short[W * W];
		use = new byte[W * W];
		Arrays.fill(h, Short.MIN_VALUE);
	}

	int idx(int x, int z) { return (x + G) + (z + G) * W; }
	boolean in(int x, int z) { return x >= -G && x <= G && z >= -G && z <= G; }

	/* ------------------------------------------------------------------ the land */

	/** The surveyed land over the estate's level at a place of the plan (BlueprintSect.relief's rule, with the ground half). */
	double relief(double x, double z) {
		WorldData.Site s = k.s;
		if (s.relief == null || s.reliefN < 2) return 0;
		int n = s.reliefN, nz = s.relief.length / n;
		double fx = Math.max(0, Math.min(n - 1.001, (x + G) / STEP)), fz = Math.max(0, Math.min(nz - 1.001, (z + G) / STEP));
		int i = (int) fx, j = (int) fz;
		double a = s.relief[i + j * n], b = s.relief[i + 1 + j * n], c = s.relief[i + (j + 1) * n], d = s.relief[i + 1 + (j + 1) * n];
		return (a + (b - a) * (fx - i)) * (1 - (fz - j)) + (c + (d - c) * (fx - i)) * (fz - j);
	}

	/** The land kept, smoothed and no steeper than a third (copied from TownWards.Plan.heights), and the land itself, at every column. */
	void land() {
		WorldData.Site s = k.s;
		if (s.relief == null || s.reliefN < 2) return;   // no survey yet: the land is taken as flat (and s.relief is never written)
		int nx = s.reliefN, nz = s.relief.length / nx;
		double[] v = new double[nx * nz];
		for (int i = 0; i < v.length; i++) v[i] = KEEP * s.relief[i];
		for (int pass = 0; pass < 2; pass++) v = smooth(v, nx, nz);
		lipschitz(v, nx, nz, STEP * SLOPE);
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			double fx = Math.max(0, Math.min(nx - 1.001, (double) (x + G) / STEP)), fz = Math.max(0, Math.min(nz - 1.001, (double) (z + G) / STEP));
			int i = (int) fx, j = (int) fz;
			double a = v[i + j * nx], c = v[i + 1 + j * nx], d = v[i + (j + 1) * nx], e = v[i + 1 + (j + 1) * nx];
			int q = idx(x, z);
			fr[q] = (float) ((a + (c - a) * (fx - i)) * (1 - (fz - j)) + (d + (e - d) * (fx - i)) * (fz - j));
			nat[q] = (float) relief(x, z);
		}
	}

	/** Copied from TownWards.Plan.smooth. */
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

	/** Copied from TownWards.Plan.lipschitz: no steeper than s a step, the mean of the highest such land under it and the lowest over it. */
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

	/* ------------------------------------------------------------------ flats */

	int flat(int u0, int v0, int u1, int v1, int lift) {
		if (levelled) throw new IllegalStateException("An estate's flats are declared before its ground is levelled");
		flats.add(new int[]{Math.min(u0, u1), Math.min(v0, v1), Math.max(u0, u1), Math.max(v0, v1), lift, 0});
		return flats.size() - 1;
	}

	/** The least distance between two flats (local; a turn keeps distances), as TownWards.Flat.dist for rectangles. */
	static double dist(int[] a, int[] r) {
		double dx = Math.max(0, Math.max(r[0] - a[2], a[0] - r[2])), dz = Math.max(0, Math.max(r[1] - a[3], a[1] - r[3]));
		return Math.hypot(dx, dz);
	}

	static double dist(int[] r, int u, int v) {
		double dx = Math.max(0, Math.max(r[0] - u, u - r[2])), dz = Math.max(0, Math.max(r[1] - v, v - r[3]));
		return Math.hypot(dx, dz);
	}

	/** The local cell of a plan column (the inverse of the kit's frame). */
	int lu(int x, int z) { return switch (k.q) { case 1 -> z - k.oz; case 2 -> k.ox - x; case 3 -> k.oz - z; default -> x - k.ox; }; }
	int lv(int x, int z) { return switch (k.q) { case 1 -> k.ox - x; case 2 -> k.oz - z; case 3 -> x - k.ox; default -> z - k.oz; }; }

	/* ------------------------------------------------------------------ levelling */

	void level() {
		if (levelled) throw new IllegalStateException("An estate's ground is levelled once");
		levelled = true;
		int N = k.N, t = k.bands.t, axis = k.axis;
		land();
		int face = "mountain_stronghold".equals(k.e.archetype) ? 8 : 4;
		// each flat at its own height, kept within reach of those declared before it
		for (int n = 0; n < flats.size(); n++) {
			int[] f = flats.get(n);
			int[] m = k.plan((f[0] + f[2]) / 2, (f[1] + f[3]) / 2);
			double c = Math.round(in(m[0], m[1]) ? fr[idx(m[0], m[1])] : 0) + f[4];
			double l = -1e9, hi = 1e9;
			for (int j = 0; j < n; j++) {
				int[] o = flats.get(j);
				double d = Math.max(face, dist(f, o) * SLOPE);
				l = Math.max(l, o[5] - d); hi = Math.min(hi, o[5] + d);
			}
			f[5] = (int) Math.max(Math.ceil(l), Math.min(Math.floor(hi), c));
		}
		padHalf = N < 60 ? 5 : "court".equals(k.e.archetype) ? 9 : 14;
		padIn = N < 60 ? 5 : 7;
		padOut = 3;
		apHalf = N < 60 ? 1 : 2;
		// the inside: the last flat declared over a cell, else the nearest
		for (int v = t; v <= N - 1 - t; v++) for (int u = t; u <= N - 1 - t; u++) {
			int[] p = k.plan(u, v);
			int i = idx(p[0], p[1]);
			use[i] = INSIDE;
			h[i] = (short) inside(u, v);
		}
		hg = inside(axis, N - 1 - t);
		// the gate's forecourt, inside and out
		for (int v = N - t - padIn; v <= N - 1 + padOut; v++) for (int u = axis - padHalf; u <= axis + padHalf; u++) {
			int[] p = k.plan(u, v);
			if (!in(p[0], p[1])) continue;
			int i = idx(p[0], p[1]);
			if (v >= N - t && v <= N - 1) continue;   // the ring, below
			use[i] = PAD; h[i] = (short) hg;
		}
		// the ring takes the height of the ground inside it
		for (int v = 0; v < N; v++) for (int u = 0; u < N; u++) {
			if (u >= t && u <= N - 1 - t && v >= t && v <= N - 1 - t) continue;
			int[] p = k.plan(u, v), c = k.plan(Math.max(t, Math.min(N - 1 - t, u)), Math.max(t, Math.min(N - 1 - t, v)));
			int i = idx(p[0], p[1]);
			use[i] = RING; h[i] = h[idx(c[0], c[1])];
		}
		// the approach: from the forecourt to the ground's edge, no steeper than a third, meeting the land at the edge
		int vEdge = N - 1 + padOut;
		while (true) { int[] p = k.plan(axis, vEdge + 1); if (!in(p[0], p[1])) break; vEdge++; }
		int L = vEdge - (N - 1 + padOut);
		if (L > 0) {
			int[] pe = k.plan(axis, vEdge);
			int he = Math.round(nat[idx(pe[0], pe[1])]);
			for (int i = 1; i <= L; i++) {
				int dh = (int) Math.round((he - hg) * (double) i / L), lim = i / 3;
				int hh = hg + Math.max(-lim, Math.min(lim, dh));
				for (int u = axis - apHalf; u <= axis + apHalf; u++) {
					int[] p = k.plan(u, N - 1 + padOut + i);
					if (!in(p[0], p[1])) continue;
					int j = idx(p[0], p[1]);
					use[j] = APPROACH; h[j] = (short) hh;
				}
			}
		}
		mason = k.b.strata((wx, wy, wz, depth) -> ((wx * 31 + wy * 17 + wz * 13) & 7) == 0 ? st(Blocks.MOSSY_STONE_BRICKS) : st(Blocks.STONE_BRICKS));
		BlockState grass = st(Blocks.GRASS_BLOCK), stone = st(Blocks.STONE_BRICKS), path = st(Blocks.POLISHED_ANDESITE);
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			int i = idx(x, z);
			byte u = use[i];
			if (u == FREE) continue;
			BlockState top = u == INSIDE ? grass : stone;
			if (u == INSIDE) {
				int lu = lu(x, z), lv = lv(x, z);
				if (Math.abs(lu - axis) <= 1 && lv >= k.bands.rear0 && lv < N - t - padIn) top = path;
			}
			k.b.column(x, z, h[i], top, mason);
		}
		axisStairs();
		ease();
		kerb();
	}

	/** The height of an inside cell: the last flat declared over it, else the nearest (the first of equals). */
	int inside(int u, int v) {
		for (int n = flats.size() - 1; n >= 0; n--) {
			int[] f = flats.get(n);
			if (u >= f[0] && u <= f[2] && v >= f[1] && v <= f[3]) return f[5];
		}
		double best = Double.MAX_VALUE; int c = 0;
		for (int[] f : flats) { double d = dist(f, u, v); if (d < best) { best = d; c = f[5]; } }
		return c;
	}

	int hAt(int x, int z) { return in(x, z) && h[idx(x, z)] != Short.MIN_VALUE ? h[idx(x, z)] : in(x, z) ? Math.round(nat[idx(x, z)]) : 0; }
	byte useAt(int x, int z) { return in(x, z) ? use[idx(x, z)] : FREE; }

	/** Level one column of the inside again (a hall's footprint, a dorm's, a basin), keeping its surface. */
	void relevel(int x, int z, int hh) {
		if (!in(x, z)) return;
		int i = idx(x, z);
		if (use[i] == FREE || h[i] == hh) return;
		BlockState top = k.b.top(x, z);
		h[i] = (short) hh;
		k.b.column(x, z, hh, top == null ? st(Blocks.GRASS_BLOCK) : top, mason);
	}

	/** Stairs where the axis climbs a face between the gate and the rear band, on the lower side, or the upper where the lower is the forecourt. */
	void axisStairs() {
		int N = k.N, axis = k.axis, w = N < 60 ? 1 : 2;
		for (int v = N - k.bands.t - 1; v > k.bands.rear0; v--) {
			int a = k.y(axis, v), c = k.y(axis, v - 1);
			int[] pa = k.plan(axis, v), pc = k.plan(axis, v - 1);
			if (a == c || useAt(pa[0], pa[1]) == STAIR || useAt(pc[0], pc[1]) == STAIR) continue;
			if (c > a) stairs(axis, v, Direction.NORTH, w);      // the north side is higher: the stairs climb north from v
			else stairs(axis, v - 1, Direction.SOUTH, w);       // the south side is higher: the stairs climb south from v - 1
		}
	}

	/**
	 * A flight over a face: (u, v) the first cell on the lower side, up the way to the higher side, w the half width. It
	 * stands on the lower side where that is open ground inside, else cut into the higher side.
	 */
	void stairs(int u, int v, Direction up, int w) {
		int du = up.getStepX(), dv = up.getStepZ();
		int lo = k.y(u, v), hi = k.y(u + du, v + dv);
		if (hi < lo) { stairs(u + du, v + dv, up.getOpposite(), w); return; }
		int d = hi - lo;
		if (d <= 0) return;
		boolean lower = true;
		for (int j = 0; j < d && lower; j++) for (int o = -w; o <= w; o++) {
			int cu = u - du * j + (dv != 0 ? o : 0), cv = v - dv * j + (du != 0 ? o : 0);
			int[] p = k.plan(cu, cv);
			if (useAt(p[0], p[1]) != INSIDE || k.y(cu, cv) != lo) { lower = false; break; }
		}
		Block step = Blocks.STONE_BRICK_STAIRS;
		BlockState stone = st(Blocks.STONE_BRICKS);
		for (int j = 0; j < d; j++) for (int o = -w; o <= w; o++) {
			// the lower side: columns stepping down from just under the top; the higher: columns cut down from the foot
			int cu = lower ? u - du * j : u + du * (j + 1), cv = lower ? v - dv * j : v + dv * (j + 1);
			cu += dv != 0 ? o : 0; cv += du != 0 ? o : 0;
			int[] p = k.plan(cu, cv);
			if (!in(p[0], p[1])) continue;
			int i = idx(p[0], p[1]);
			if (use[i] != INSIDE && use[i] != STAIR) continue;
			int gh = lower ? hi - 1 - j : lo + j;
			h[i] = (short) gh;
			use[i] = STAIR;
			k.b.column(p[0], p[1], gh, stone, mason);
			k.F.set(cu, gh, cv, Blueprint.stair(step, up));
		}
	}

	/** The land round the levelled ground is eased towards it over the skirt (copied from TownWards.Plan.ease, E the skirt). */
	void ease() {
		final int E = Math.max(1, G - k.e.side / 2);   // the skirt: the ground half less the walled square's half
		Blueprint b = k.b;
		int[] dist = new int[W * W];
		short[] src = new short[W * W];
		Arrays.fill(dist, Integer.MAX_VALUE);
		ArrayDeque<Integer> q = new ArrayDeque<>();
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			int i = idx(x, z);
			if (!b.levelled(x, z)) continue;
			dist[i] = 0; src[i] = (short) b.gh(x, z);
			q.add(i);
		}
		while (!q.isEmpty()) {
			int i = q.poll();
			int x = i % W - G, z = i / W - G;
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
	}

	/**
	 * The skirt's kerb (the rule of TownWards.Plan.bankKerb, copied): where the wall ring's outer foot, the forecourt outside
	 * or the approach meets eased ground whose land stands at or above the levelled surface, the eased column takes stone
	 * from the surface to two above it, or flush with the eased ground where that lies higher, its foot anchored.
	 */
	void kerb() {
		Blueprint b = k.b;
		BlockState st = st(Blocks.STONE_BRICKS);
		int[] top = new int[W * W];
		Arrays.fill(top, Integer.MIN_VALUE);
		int N = k.N;
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			int i = idx(x, z);
			byte u = use[i];
			if (!b.levelled(x, z)) continue;
			int lu = lu(x, z), lv = lv(x, z);
			boolean outer = u == RING && (lu == 0 || lv == 0 || lu == N - 1 || lv == N - 1);
			if (!outer && u != APPROACH && !(u == PAD && lv >= N)) continue;
			int g = b.gh(x, z);
			for (int dd = 0; dd < 4; dd++) {
				int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
				if (!in(xx, zz) || b.levelled(xx, zz) || b.top(xx, zz) != null) continue;
				int j = idx(xx, zz);
				if (nat[j] < g) continue;   // the land lies below the levelled surface here
				top[j] = Math.max(top[j], g + 1);
			}
		}
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			int i = idx(x, z), t = top[i];
			if (t == Integer.MIN_VALUE) continue;
			int kk = b.idx(x, z), f = b.easeF == null ? 0 : b.easeF[kk];
			int hi = f == 0 ? t : Math.max(t, (int) Math.round(b.easeH[kk] + (nat[i] - b.easeH[kk]) * f / (double) b.easeSteps()) - 1);
			b.anchor(x, t - 2, z, st);
			for (int y = t - 1; y <= hi; y++) b.set(x, y, z, st);
		}
	}

	/** Half steps where the forecourt or the approach climbs a block (the rule of TownWards.Plan.steps). */
	void steps() {
		Blueprint b = k.b;
		for (int z = -G + 1; z < G; z++) for (int x = -G + 1; x < G; x++) {
			int i = idx(x, z);
			if (use[i] != APPROACH && use[i] != PAD) continue;
			int hh = h[i];
			boolean up = false;
			for (int dd = 0; dd < 4; dd++) {
				int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
				byte v = use[idx(xx, zz)];
				if ((v == APPROACH || v == PAD) && h[idx(xx, zz)] == hh + 1) up = true;
			}
			if (up && b.get(x, hh, z) == null) b.set(x, hh, z, st(Blocks.STONE_BRICK_SLAB));
		}
	}

	/**
	 * A parapet of the wall's block, one high, on the upper edge of every face inside of more than two blocks, except at
	 * stairs, before ways in, on anything already drawn and within two of a building.
	 */
	void parapets() {
		Blueprint b = k.b;
		BlockState wall = k.wallPal.wall();
		for (int z = -G + 1; z < G; z++) for (int x = -G + 1; x < G; x++) {
			int i = idx(x, z);
			if (use[i] != INSIDE) continue;
			int hh = h[i];
			boolean edge = false;
			for (int dd = 0; dd < 4 && !edge; dd++) {
				int xx = x + (dd == 0 ? 1 : dd == 1 ? -1 : 0), zz = z + (dd == 2 ? 1 : dd == 3 ? -1 : 0);
				int j = idx(xx, zz);
				if ((use[j] == INSIDE || use[j] == PAD) && h[j] < hh - 2) edge = true;
			}
			if (!edge || b.get(x, hh, z) != null || b.get(x, hh + 1, z) != null || b.cleared(x, hh, z) || nearStair(x, z) || k.nearBuilding(x, z, 2)) continue;
			b.set(x, hh, z, wall);
			parapets++;
		}
	}

	boolean nearStair(int x, int z) {
		for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (useAt(x + dx, z + dz) == STAIR) return true;
		return false;
	}
}
