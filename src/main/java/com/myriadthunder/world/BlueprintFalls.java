package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Waterfalls and lava falls that stay where they are put.
 *
 * A fall is not poured: every block of it is drawn in the state the game's own flow would bring it to and leave
 * it in. A spring of still water lies in a trough; one block of running water crosses the lip; falling water
 * drops from there; and it lands in a pool of still water in a bowl with a rim. Nothing in that arrangement has
 * anywhere to flow, so it never spreads, whether the game wakes it or not. (It is also laid asleep, so that it
 * cannot start to run before the chunks round it are built.)
 *
 * Lava sets fire to wood near it unless the world's fire rule is off: keep planks, logs and leaves three blocks
 * clear of a lava fall and its pool.
 */
public final class BlueprintFalls {
	private BlueprintFalls() {}

	private static BlockState level(BlockState fluid, int level) { return fluid.setValue(LiquidBlock.LEVEL, level); }

	/**
	 * A fall. (x, y, z): the spring, in the top of whatever it springs from (the surface block of a cliff's
	 * edge, a knot in a tree). out: the way it pours; the block beyond the spring that way must be the open edge.
	 * width: how many blocks wide (odd). drop: how far the pool lies below the spring. poolR: the pool's radius,
	 * which is as far as any of it reaches. lining: what the trough is made of (ROCK, LOG). Returns the middle
	 * of the pool's surface, in the frame's coordinates.
	 */
	public static int[] fall(Frame f, int x, int y, int z, Direction out, int width, int drop, boolean lava, int poolR, Role lining) {
		BlockState fluid = f.pick(lava ? Role.LAVA : Role.WATER, x, y, z);
		Direction side = out.getClockWise();
		int half = width / 2, ox = out.getStepX(), oz = out.getStepZ(), sx = side.getStepX(), sz = side.getStepZ();
		for (int o = -half - 1; o <= half + 1; o++) {
			int px = x + sx * o, pz = z + sz * o;
			if (Math.abs(o) > half) {
				// the ends of the trough, and a cheek each side of the lip so the running water has a channel
				f.build(px, y, pz, f.pick(lining, px, y, pz));
				f.build(px + ox, y, pz + oz, f.pick(lining, px + ox, y, pz + oz));
				continue;
			}
			f.build(px - ox, y, pz - oz, f.pick(lining, px - ox, y, pz - oz));
			f.build(px, y - 1, pz, f.pick(lining, px, y - 1, pz));
			f.build(px, y, pz, fluid);
			f.build(px + ox, y, pz + oz, level(fluid, lava ? 2 : 1));
			for (int k = 1; k < drop; k++) f.build(px + ox, y - k, pz + oz, level(fluid, 8));
		}
		int cx = x + ox, cy = y - drop, cz = z + oz;
		pool(f, cx, cy, cz, Math.max(poolR, half + 1), 2, fluid);
		return new int[]{cx, cy, cz};
	}

	/**
	 * A round pool with a rim. (x, y, z): the middle of its surface; on levelled ground at height h that is
	 * h - 1, which leaves the pool level with the ground. Its bowl is carried down to firm ground, so it may lie
	 * on any land. Roles: BED.
	 */
	public static void pool(Frame f, int x, int y, int z, int r, int depth, BlockState fluid) {
		double rr = r + 0.3;
		boolean[] wet = new boolean[(2 * r + 5) * (2 * r + 5)];
		int w = 2 * r + 5;
		for (int dz = -r - 2; dz <= r + 2; dz++) for (int dx = -r - 2; dx <= r + 2; dx++) wet[dx + r + 2 + (dz + r + 2) * w] = dx * dx + dz * dz <= rr * rr;
		for (int dz = -r - 1; dz <= r + 1; dz++) for (int dx = -r - 1; dx <= r + 1; dx++) {
			int i = dx + r + 2 + (dz + r + 2) * w;
			if (wet[i]) {
				int dd = Math.max(1, Math.min(depth, (int) Math.round(rr - Math.sqrt(dx * dx + dz * dz) + 0.5)));
				for (int k = 0; k < dd; k++) f.build(x + dx, y - k, z + dz, fluid);
				f.anchor(x + dx, y - dd, z + dz, f.pick(Role.BED, x + dx, y - dd, z + dz));
			} else if (wet[i - 1] || wet[i + 1] || wet[i - w] || wet[i + w]) {
				f.anchor(x + dx, y, z + dz, f.pick(Role.BED, x + dx, y, z + dz));
			}
		}
	}
}
