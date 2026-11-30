package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shaping the land: plateaus with a cliff, a slope or a skirt that fades into the land around; foundations;
 * rooms cut into rock; hills and peaks; and basins that hold water or lava.
 *
 * All of it works on columns (see {@link Blueprint#column}): a column is given a height, a surface and what lies
 * under it, and the job that lays the chunk fills it down to firm ground and clears what stood above. Heights are
 * the first free block: a column at height 12 has its surface block at 11.
 */
public final class BlueprintTerrain {
	private BlueprintTerrain() {}

	/** How a plateau meets the land around it. */
	public enum Edge {
		/** A sheer face, showing the strata. */
		CLIFF,
		/** A slope down to the frame's own ground (height 0), over the given run. */
		SLOPE,
		/** A skirt that fades into whatever land is there, over the given run. For land the plan does not level. */
		EASE
	}

	/** How high the ground stands at a place. sd: how far outside the outline (negative inside). */
	public interface Height { double at(int x, int z, double sd); }

	/**
	 * Rock in level bands a few blocks thick that wander a little, as a cliff shows where it is cut. Returns the
	 * id to give to plateau, relief or column. soil: how many blocks of earth lie under the surface (0 for bare rock).
	 */
	public static int bands(Frame f, int thick, int soil) {
		Palette pal = f.pal;
		long seed = f.seed;
		Mat rock = pal.get(Role.ROCK), band = pal.get(Role.ROCK_BAND), earth = pal.get(Role.SOIL);
		int th = Math.max(1, thick);
		return f.strata((wx, wy, wz, depth) -> {
			if (depth <= soil) return earth.at(seed, wx, wy, wz);
			int k = Math.floorDiv(wy + (int) Math.round(BlueprintKit.noise(seed, wx / 24.0, wz / 24.0) * 2), th);
			return ((BlueprintKit.mix(seed, k, 7, 0) & 7) < 3 ? band : rock).at(seed, wx, wy, wz);
		});
	}

	/**
	 * Raise or lower an outline to a level top. The top is turf. A cliff has bare rock along its lip, a broken
	 * edge (the outermost columns stand a little lower, unevenly) and fallen rock at its foot, so that it does not
	 * read as a box; give the outline a rough edge as well ({@link Shape#rough}).
	 * strata: from {@link #bands}, or 0 for plain earth and stone.
	 */
	public static void plateau(Frame f, Shape s, int h, Edge edge, int run, int strata) {
		int[] bx = s.box();
		int pad = edge == Edge.CLIFF ? 4 : run + 1;
		for (int z = bx[1] - pad; z <= bx[3] + pad; z++) for (int x = bx[0] - pad; x <= bx[2] + pad; x++) {
			double sd = s.sd(x, z);
			if (sd <= 0) {
				int wx = f.bx(x, z), wz = f.bz(x, z), hh = h;
				boolean lip = edge == Edge.CLIFF && sd > -1.2 - BlueprintKit.rnd(f.seed, wx, 3, wz) * 1.6;
				// the broken edge: a notch here and there in the outermost columns of a raised cliff
				if (edge == Edge.CLIFF && h > 6 && sd > -1.5) hh -= (int) (Math.max(0, BlueprintKit.rough(f.seed + 17, wx / 3.0, wz / 3.0) + 0.25) * Math.min(4, h / 5.0) * (1.5 + sd));
				f.column(x, z, hh, f.pick(lip ? Role.ROCK : Role.TURF, x, hh - 1, z), strata);
			} else if (edge == Edge.CLIFF && h > 6 && sd <= 4) {
				// fallen rock at the foot, in heaps
				int wx = f.bx(x, z), wz = f.bz(x, z);
				double heap = (BlueprintKit.rough(f.seed + 29, wx / 5.0, wz / 5.0) + 0.35) * (1 - sd / 4.0);
				int hh = (int) Math.round(heap * Math.min(7, h * 0.3));
				if (hh <= 0 || (f.levelled(x, z) && f.gh(x, z) >= hh)) continue;
				if (!f.levelled(x, z)) continue;   // only on ground the plan knows the height of
				f.column(x, z, f.gh(x, z) + hh, f.pick(Role.ROCK, x, hh - 1, z), strata);
			} else if (edge == Edge.SLOPE && sd <= run) {
				double t = sd / (run + 1.0);
				int hh = (int) Math.round(h * (1 - t * t * (3 - 2 * t)));
				if (hh == 0) continue;
				boolean lev = f.levelled(x, z);
				// only ever towards the plateau: never cut into something that already stands higher (or lower)
				if (lev && (h > 0 ? f.gh(x, z) >= hh : f.gh(x, z) <= hh)) continue;
				f.column(x, z, hh, f.pick(Math.abs(h) > run ? Role.ROCK : Role.TURF, x, hh - 1, z), strata);
			} else if (edge == Edge.EASE && sd <= run) {
				f.ease(x, z, h, sd / (run + 1.0));
			}
		}
	}

	/** Level an outline for a foundation and fade its edge into the land. top: the surface it is given. */
	public static void flatten(Frame f, Shape s, int h, BlockState top, int run) {
		int[] bx = s.box();
		for (int z = bx[1] - run - 1; z <= bx[3] + run + 1; z++) for (int x = bx[0] - run - 1; x <= bx[2] + run + 1; x++) {
			double sd = s.sd(x, z);
			if (sd <= 0) f.column(x, z, h, top, 0);
			else if (sd <= run) f.ease(x, z, h, sd / (run + 1.0));
		}
	}

	/** Ground of any form: every column inside the outline stands as high as the function says. */
	public static void relief(Frame f, Shape s, Height fn, Role top, int strata) {
		int[] bx = s.box();
		for (int z = bx[1]; z <= bx[3]; z++) for (int x = bx[0]; x <= bx[2]; x++) {
			double sd = s.sd(x, z);
			if (sd > 0) continue;
			int h = (int) Math.round(fn.at(x, z, sd));
			f.column(x, z, h, f.pick(top, x, h - 1, z), strata);
		}
	}

	/** A rough peak: a cone with a broken outline and a ridged face. It only ever raises ground the plan has levelled. */
	public static void peak(Frame f, int cx, int cz, double r, int h, Role top, int strata) {
		long seed = BlueprintKit.mix(f.seed, cx, h, cz);
		for (int z = (int) (cz - r - 2); z <= cz + r + 2; z++) for (int x = (int) (cx - r - 2); x <= cx + r + 2; x++) {
			double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) / r + BlueprintKit.rough(seed, x / 9.0, z / 9.0) * 0.18;
			if (d >= 1) continue;
			double k = Math.pow(1 - d, 1.35) * (0.82 + 0.18 * BlueprintKit.noise(seed + 3, x / 5.0, z / 5.0));
			int hh = (int) Math.round(h * k);
			if (hh <= 0 || (f.levelled(x, z) && f.gh(x, z) >= hh)) continue;
			f.column(x, z, hh, f.pick(top, x, hh - 1, z), strata);
		}
	}

	/**
	 * Cut a room into rock (or anything else): the space is cleared, a floor is laid under it, and, with vault,
	 * the two long sides of the ceiling are left a little lower so that it reads as an arch. The rock around it
	 * must come from columns that stand higher than the room (a plateau, a peak). Light it with
	 * {@link BlueprintLight#fill}.
	 */
	public static void carve(Frame f, int ax, int ay, int az, int bx, int by, int bz, boolean vault) {
		int x0 = Math.min(ax, bx), x1 = Math.max(ax, bx), z0 = Math.min(az, bz), z1 = Math.max(az, bz), y0 = Math.min(ay, by), y1 = Math.max(ay, by);
		boolean alongX = x1 - x0 >= z1 - z0;
		for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
			int t = alongX ? Math.min(z - z0, z1 - z) : Math.min(x - x0, x1 - x);
			int top = vault ? y1 - Math.max(0, 2 - t) : y1;
			for (int y = y0; y <= top; y++) f.build(x, y, z, Blueprint.AIR);
			f.build(x, y0 - 1, z, f.pick(Role.FLOOR, x, y0 - 1, z));
		}
	}

	/**
	 * A hollow in the ground that holds water or lava (or, with no fluid, stays dry: a sunken court). The bed
	 * shelves down from the bank to the given depth; the fluid stands level with the ground at height h; and every
	 * column round the edge is made at least that high, so what it holds cannot run out.
	 */
	public static void basin(Frame f, Shape s, int h, int depth, BlockState fluid) {
		int[] bx = s.box();
		int x0 = bx[0] - 1, z0 = bx[1] - 1, w = bx[2] - bx[0] + 3, d = bx[3] - bx[1] + 3;
		boolean[] in = new boolean[w * d];
		for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) in[x + z * w] = s.sd(x + x0, z + z0) <= 0;
		int shelf = Math.max(2, Math.min(5, depth + 1));
		for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
			int fx = x + x0, fz = z + z0;
			if (in[x + z * w]) {
				double sd = s.sd(fx, fz);
				int dd = Math.max(1, (int) Math.round(depth * Math.min(1, (0.6 - sd) / shelf)));
				f.column(fx, fz, h - dd, f.pick(Role.BED, fx, h - dd - 1, fz), 0);
				if (fluid != null) for (int y = h - dd; y < h; y++) f.set(fx, y, fz, fluid);
			} else {
				boolean rim = (x > 0 && in[x - 1 + z * w]) || (x < w - 1 && in[x + 1 + z * w]) || (z > 0 && in[x + (z - 1) * w]) || (z < d - 1 && in[x + (z + 1) * w]);
				if (rim && !(f.levelled(fx, fz) && f.gh(fx, fz) >= h)) f.column(fx, fz, h, f.pick(Role.BED, fx, h - 1, fz), 0);
			}
		}
		// beyond the rim, on land the plan leaves alone, fade the bank into the land
		for (int z = bx[1] - 5; z <= bx[3] + 5; z++) for (int x = bx[0] - 5; x <= bx[2] + 5; x++) {
			double sd = s.sd(x, z);
			if (sd > 1 && sd <= 5) f.ease(x, z, h, (sd - 1) / 5.0);
		}
	}
}
