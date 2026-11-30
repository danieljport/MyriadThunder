package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintShapes.Skin;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Scattering small things over an area: plantings, lanterns, banners, rocks, trees, mist.
 *
 * Where a thing lands depends only on the seed and on the place itself, never on the order chunks are drawn in or
 * on which way the frame is turned: a place is tried if it is the chosen point of its square of the grid, and
 * kept if the density map says so. Draw the same area twice and the same things stand in the same places.
 *
 * Things stand on bare levelled ground (never where something has been drawn on it), on the top of whatever the
 * plan has drawn in the air (an island), or, where the plan leaves the land alone, on the land itself.
 */
public final class BlueprintScatter {
	private BlueprintScatter() {}

	/** No ground was drawn here: the thing stands on whatever the land turns out to be. */
	public static final int WILD = Integer.MIN_VALUE;

	/** How likely a place is to be taken, 0 to 1. */
	public interface Density {
		double at(int x, int z);

		static Density flat(double v) { return (x, z) -> v; }
		/** Patches: full in some places, empty in others, in lumps about this many blocks across. */
		static Density patches(long seed, double lump) { return (x, z) -> Math.max(0, Math.min(1, BlueprintKit.rough(seed, x / lump, z / lump) * 1.4 + 0.5)); }
		/** Full well inside an outline, fading to nothing at its edge over so many blocks. */
		static Density within(Shape s, double fade) { return (x, z) -> Math.max(0, Math.min(1, -s.sd(x, z) / fade)); }
		/** Full at the edge of an outline, fading towards its middle: a border planting. */
		static Density border(Shape s, double fade) { return (x, z) -> { double in = -s.sd(x, z); return in < 0 ? 0 : Math.max(0, 1 - in / fade); }; }
		default Density times(Density o) { return (x, z) -> at(x, z) * o.at(x, z); }
	}

	/** Puts one thing at one place. y: where it stands (the first free block), or {@link #WILD}. */
	public interface Placer {
		void place(Frame f, int x, int y, int z, long seed);

		/** One block that needs earth under it: a flower, a fern, a sapling, a herb. */
		static Placer herb(Mat m) {
			return (f, x, y, z, seed) -> {
				BlockState s = m.at(seed, x, 0, z);
				if (y == WILD) { f.plant(x, z, s); return; }
				BlockState under = f.get(x, y - 1, z);
				if (under == null) under = f.top(x, z);
				if (under != null && under.is(BlockTags.DIRT)) f.build(x, y, z, s);
			};
		}
		/** A column of blocks standing on anything: fence, fence, lantern makes a lamp; fence, fence, a banner. */
		static Placer stack(BlockState... column) {
			return (f, x, y, z, seed) -> {
				if (y == WILD) { f.plant(x, z, column); return; }
				for (int i = 0; i < column.length; i++) f.build(x, y + i, z, column[i]);
			};
		}
		/** A small tree, 4 to 7 high, on ground the plan has drawn. Roles: LOG, LEAF. */
		static Placer tree(int minH, int maxH) {
			return (f, x, y, z, seed) -> {
				if (y == WILD) return;
				int h = minH + (int) (BlueprintKit.rnd(seed, x, 1, z) * (maxH - minH + 1));
				for (int i = 0; i < h; i++) f.build(x, y + i, z, f.pick(Role.LOG, x, y + i, z));
				BlueprintShapes.blob(f.salt(seed), x, y + h, z, 2.6, 2.1, 2.6, 0.3, Skin.of(Role.LEAF), false);
			};
		}
		/** A conifer, minH to maxH high, its boughs in tiers that narrow to the top. Roles: LOG, LEAF. */
		static Placer pine(int minH, int maxH) {
			return (f, x, y, z, seed) -> {
				if (y == WILD) return;
				int h = minH + (int) (BlueprintKit.rnd(seed, x, 1, z) * (maxH - minH + 1)), bare = 1 + (int) (BlueprintKit.rnd(seed, x, 4, z) * 2);
				for (int i = 0; i < h; i++) f.build(x, y + i, z, f.pick(Role.LOG, x, y + i, z));
				for (int i = bare; i <= h + 1; i++) {
					double r = i > h ? 0 : (h - i) * 2.9 / (h - bare) + ((h - i) % 2 == 0 ? 0.9 : 0.2);
					int R = (int) Math.ceil(r);
					for (int oz = -R; oz <= R; oz++) for (int ox = -R; ox <= R; ox++) {
						if ((ox != 0 || oz != 0 || i >= h) && ox * ox + oz * oz <= r * r + 0.3 && BlueprintKit.rnd(seed, ox * 31 + i, 5, oz) > 0.08) f.build(x + ox, y + i, z + oz, f.pick(Role.LEAF, x + ox, y + i, z + oz));
					}
				}
			};
		}
		/** A broad tree with a full round crown that begins half way up the trunk. Roles: LOG, LEAF. */
		static Placer shade(int minH, int maxH) {
			return (f, x, y, z, seed) -> {
				if (y == WILD) return;
				int h = minH + (int) (BlueprintKit.rnd(seed, x, 1, z) * (maxH - minH + 1));
				for (int i = 0; i < h; i++) f.build(x, y + i, z, f.pick(Role.LOG, x, y + i, z));
				double r = 2.6 + h * 0.22;
				BlueprintShapes.blob(f.salt(seed), x, y + h, z, r, r * 0.72, r, 0.35, Skin.of(Role.LEAF), false);
				BlueprintShapes.blob(f.salt(seed + 1), x + (int) (BlueprintKit.rnd(seed, x, 6, z) * 5) - 2, y + h - 1, z + (int) (BlueprintKit.rnd(seed, x, 7, z) * 5) - 2, r * 0.7, r * 0.5, r * 0.7, 0.35, Skin.of(Role.LEAF), false);
			};
		}
		/** One of several placers at each place, chosen by the place. */
		static Placer mixed(Placer... of) {
			return (f, x, y, z, seed) -> of[(int) (BlueprintKit.rnd(seed, x, 8, z) * of.length) % of.length].place(f, x, y, z, seed);
		}
		/** A boulder half sunk in ground the plan has drawn. Role: ROCK. */
		static Placer rock(double minR, double maxR) {
			return (f, x, y, z, seed) -> {
				if (y == WILD) return;
				double r = minR + BlueprintKit.rnd(seed, x, 2, z) * (maxR - minR);
				BlueprintShapes.blob(f.salt(seed), x, y, z, r, r * 0.8, r * (0.7 + BlueprintKit.rnd(seed, x, 3, z) * 0.6), 0.15, Skin.of(Role.ROCK), false);
			};
		}
	}

	/**
	 * Scatter things over an outline. spacing: the side of a grid square, of which at most one place is tried (1:
	 * every block; 6: about one thing every six blocks each way where the density is full). top: the height to
	 * look down from for something to stand on; pass a height above everything in the area. Returns how many
	 * were placed.
	 */
	public static int scatter(Frame f, Shape area, int spacing, Density density, int top, Placer placer) {
		int[] bx = area.box();
		int sp = Math.max(1, spacing), n = 0;
		long seed = f.seed;
		Blueprint b = f.b;
		for (int z = bx[1]; z <= bx[3]; z++) for (int x = bx[0]; x <= bx[2]; x++) {
			if (area.sd(x, z) > 0) continue;
			int wx = b.ox + f.bx(x, z), wz = b.oz + f.bz(x, z);
			if (sp > 1) {
				int gx = Math.floorDiv(wx, sp), gz = Math.floorDiv(wz, sp);
				if (wx != gx * sp + (int) (BlueprintKit.rnd(seed, gx, 11, gz) * sp) || wz != gz * sp + (int) (BlueprintKit.rnd(seed, gx, 12, gz) * sp)) continue;
			}
			if (BlueprintKit.rnd(seed, wx, 13, wz) >= density.at(x, z)) continue;
			int y;
			if (f.levelled(x, z)) {
				// bare ground only: nothing is scattered where something has been drawn on the ground (a hall, a lake)
				y = f.gh(x, z);
				if (b.topY(f.bx(x, z), f.bz(x, z), f.oy + top, f.oy + y) != Integer.MIN_VALUE) continue;
			} else {
				int ty = b.topY(f.bx(x, z), f.bz(x, z), f.oy + top, Blueprint.SEC_MIN * 16 - b.oy);
				y = ty == Integer.MIN_VALUE ? WILD : ty - f.oy + 1;
			}
			placer.place(f, x, y, z, BlueprintKit.mix(seed, wx, 14, wz));
			n++;
		}
		return n;
	}
}
