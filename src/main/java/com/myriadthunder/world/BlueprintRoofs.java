package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * Roofs with curved eaves and upswept corners. The curve is made in half blocks: the eave is slabs, rising half
 * a block a ring; the body is stairs, a block a ring; and, if wanted, the top is steeper still. At the corners
 * the eave lifts.
 *
 * Roles used: ROOF (a stair block), ROOF_SLAB, ROOF_FULL, TRIM (the outermost ring; the roof slab if not set),
 * RIDGE (the ridge and apex; the full roof block if not set), WALL (gable ends).
 *
 * Every 2.0.0 hall, gate and pagoda is drawn with these roofs once {@link Blueprint#roofs} is set, or for one
 * call with {@link #with}.
 */
public final class BlueprintRoofs {
	private BlueprintRoofs() {}

	public enum Kind {
		/** A pyramid on a square, hip and gable on a wide hall, a plain hip otherwise. */
		AUTO,
		/** Four slopes. */
		HIP,
		/** Two slopes and an upright end wall. */
		GABLE,
		/** A hip below and a gable above: the hall roof of the concept art. */
		HIP_GABLE,
		/** Four slopes to a point. */
		PYRAMID
	}

	/** How a roof curves. */
	public static final class Style {
		public Kind kind = Kind.AUTO;
		/** Rings of slab at the eave: the shallow foot of the curve. 0, 2 or 4. */
		public int sweep = 2;
		/** How far the corners lift, in half blocks. */
		public int upturn = 3;
		/** Rings at the top that rise two blocks each. */
		public int steep = 0;
		/** Hip and gable: how many rings the hip runs before the gable end stands up. */
		public int gable = 3;
		/** A raised ridge (and apex) of the RIDGE role. */
		public boolean ridge = true;
		/** What stands on the apex, or on each end of the ridge. Null: nothing. */
		public BlockState finial;

		public Style kind(Kind k) { kind = k; return this; }
		public Style sweep(int rings) { sweep = Math.max(0, rings) & ~1; return this; }
		public Style upturn(int halves) { upturn = Math.max(0, halves); return this; }
		public Style steep(int rings) { steep = Math.max(0, rings); return this; }
		public Style gable(int rings) { gable = Math.max(1, rings); return this; }
		public Style ridge(boolean on) { ridge = on; return this; }
		public Style finial(BlockState s) { finial = s; return this; }
	}

	/** The height of a ring's tiles above the eave, in half blocks. n: how many rings the roof has in all. */
	static int rise(int d, int n, Style st) {
		if (d < st.sweep) return d;
		int body = Math.max(st.sweep, n - st.steep);
		return d < body ? st.sweep + 2 * (d - st.sweep) : st.sweep + 2 * (body - st.sweep) + 4 * (d - body);
	}

	private static BlockState slab(BlockState s, boolean top) {
		return s.hasProperty(SlabBlock.TYPE) ? s.setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM) : s;
	}

	/**
	 * A roof over a rectangle. (ax, az) to (bx, bz): the eave line, which usually overhangs the walls by two or
	 * three. y: the height of the eave. rings: how many rings to draw from the eave inwards; below zero, all of
	 * them (a skirt round a tower is two or three rings). Returns the height of the highest tile.
	 */
	public static int roof(Frame f, int ax, int az, int bx, int bz, int y, Style st, int rings) {
		int x0 = Math.min(ax, bx), x1 = Math.max(ax, bx), z0 = Math.min(az, bz), z1 = Math.max(az, bz);
		int w = x1 - x0 + 1, d = z1 - z0 + 1;
		boolean alongX = w >= d;      // the ridge runs east and west
		int span = Math.min(w, d), n = (span + 1) / 2;
		Kind kind = st.kind;
		if (rings >= 0) kind = Kind.HIP;
		else if (kind == Kind.AUTO) kind = w == d ? Kind.PYRAMID : span >= 11 ? Kind.HIP_GABLE : Kind.HIP;
		if (kind == Kind.PYRAMID && w != d) kind = Kind.HIP;
		int g = kind == Kind.GABLE ? 1 : Math.min(st.gable, n - 1);
		int top = y;
		for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
			int a = Math.min(x - x0, x1 - x), c = Math.min(z - z0, z1 - z);
			int dl = alongX ? c : a, ds = alongX ? a : c;
			boolean gabled = kind == Kind.GABLE || (kind == Kind.HIP_GABLE && ds >= g);
			int ring = gabled ? dl : Math.min(dl, ds);
			if (rings >= 0 && ring >= rings) continue;
			int h = rise(ring, n, st);
			if (ring < st.sweep) {
				// the eave: slabs, lifted towards the corners
				h += Math.max(0, st.upturn - Math.max(dl, ds));
				int yy = y + (h >> 1);
				f.set(x, yy, z, slab(f.pick(ring == 0 ? Role.TRIM : Role.ROOF_SLAB, x, yy, z), (h & 1) != 0));
				top = Math.max(top, yy);
				continue;
			}
			int yy = y + (h >> 1);
			boolean steep = ring >= Math.max(st.sweep, n - st.steep);
			if (steep) { f.set(x, yy, z, f.pick(Role.ROOF_FULL, x, yy, z)); yy++; }
			// which way is up the slope?
			boolean crest = gabled || dl < ds ? isMiddle(alongX ? z : x, alongX ? z0 : x0, alongX ? z1 : x1) : dl == ds && ring == n - 1 && (span & 1) == 1;
			if (crest) {
				f.set(x, yy, z, st.ridge ? f.pick(Role.RIDGE, x, yy, z) : slab(f.pick(Role.ROOF_SLAB, x, yy, z), false));
				if (st.finial != null && (kind == Kind.PYRAMID || ds == (kind == Kind.HIP ? n - 1 : gabled && kind == Kind.HIP_GABLE ? g : 0))) f.set(x, yy + 1, z, st.finial);
				top = Math.max(top, yy);
			} else if (gabled || dl < ds) {
				boolean low = alongX ? z - z0 < z1 - z : x - x0 < x1 - x;
				Direction up = alongX ? (low ? Direction.SOUTH : Direction.NORTH) : (low ? Direction.EAST : Direction.WEST);
				f.set(x, yy, z, stair(f, x, yy, z, up, StairsShape.STRAIGHT));
			} else if (ds < dl) {
				boolean low = alongX ? x - x0 < x1 - x : z - z0 < z1 - z;
				Direction up = alongX ? (low ? Direction.EAST : Direction.WEST) : (low ? Direction.SOUTH : Direction.NORTH);
				f.set(x, yy, z, stair(f, x, yy, z, up, StairsShape.STRAIGHT));
			} else {
				// on the hip line: an outer corner
				boolean west = x - x0 < x1 - x, north = z - z0 < z1 - z;
				f.set(x, yy, z, stair(f, x, yy, z, north ? Direction.SOUTH : Direction.NORTH, north == west ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT));
			}
			top = Math.max(top, yy);
			// the gable end: an upright wall under the tiles
			if (gabled && ds == g && rings < 0) {
				int from = y + (rise(kind == Kind.GABLE ? 0 : Math.min(dl, g), n, st) >> 1) + 1;
				for (int wy = from; wy < y + (h >> 1); wy++) f.set(x, wy, z, f.pick(Role.WALL, x, wy, z));
			}
		}
		return top;
	}

	private static boolean isMiddle(int v, int lo, int hi) { return v - lo == hi - v; }

	private static BlockState stair(Frame f, int x, int y, int z, Direction up, StairsShape shape) {
		BlockState s = f.pick(Role.ROOF, x, y, z);
		if (!s.hasProperty(StairBlock.FACING)) return s;
		return s.setValue(StairBlock.FACING, up).setValue(StairBlock.SHAPE, shape);
	}

	/** Draw 2.0.0 parts (hall, gate, pagoda, roof) with curved roofs: with(b, style, () -> b.hall(...)). */
	public static void with(Blueprint b, Style st, Runnable draw) {
		Style was = b.roofs;
		b.roofs = st;
		try { draw.run(); } finally { b.roofs = was; }
	}

	/**
	 * A tiered tower: 2 to 5 storeys, each a little narrower than the one below, an eave at every floor and a
	 * pointed roof on top. It is the 2.0.0 pagoda (floors five apart, a ladder up the west wall, the door on the
	 * south side) under curved roofs. r: half the width of the lowest storey.
	 */
	public static void tower(Frame f, int x, int z, int y, int tiers, int r, Style st) {
		with(f.b, st, () -> f.b.pagoda(f.bx(x, z), f.bz(x, z), f.oy + y, Math.max(2, Math.min(5, tiers)), r, f.pal.pal()));
	}

	/** What {@link Blueprint#roof} calls when a style is set: the 2.0.0 eave line, drawn curved. */
	static void eaves(Blueprint b, int ax, int az, int bx, int bz, int y, Pal p, int rings, Style st) {
		Frame f = Frame.of(b, Palette.of(p));
		int top = roof(f, ax, az, bx, bz, y, st, rings);
		int w = Math.abs(bx - ax) + 1, d = Math.abs(bz - az) + 1;
		if (rings < 0 && w == d && (w & 1) == 1) {
			// a 2.0.0 pagoda stands its finial where the straight roof ended: carry the apex up to it
			int cx = (ax + bx) / 2, cz = (az + bz) / 2;
			for (int yy = top + 1; yy <= y + w / 2; yy++) f.set(cx, yy, cz, f.pick(Role.RIDGE, cx, yy, cz));
		}
	}
}
