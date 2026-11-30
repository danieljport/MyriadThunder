package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintShapes.Profile;
import com.myriadthunder.world.BlueprintShapes.Skin;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A giant tree: a flared trunk on buttress roots, boughs, a canopy in lumps, hanging strands, and a knot high on
 * the trunk where a waterfall may spring. Roles: LOG, LEAF, VINE (the hanging strands; leaves if not changed).
 */
public final class BlueprintTrees {
	private BlueprintTrees() {}

	/** A tree that has been drawn. Coordinates are the frame's. */
	public static final class Tree {
		/** The tip of each bough: a place for a platform, a lantern, a bridge. {x, y, z}. */
		public final List<int[]> boughs = new ArrayList<>();
		/** A knot on the trunk for {@link BlueprintFalls#fall}: the spring's place, and the way it pours. */
		public int springX, springY, springZ;
		public Direction springOut;
		/** The top of the crown. */
		public int topY;
	}

	/**
	 * A giant tree with the middle of its foot at (x, y, z). height: to the top of the crown, 24 or more. girth:
	 * the trunk's radius at chest height, 2 to 9.
	 */
	public static Tree giant(Frame f, int x, int y, int z, int height, int girth) {
		Tree t = new Tree();
		Random rnd = new Random(BlueprintKit.mix(f.seed, x, y, z));
		Skin log = Skin.of(Role.LOG), leaf = Skin.of(Role.LEAF);
		int trunkH = (int) (height * 0.72);
		Profile flare = p -> (1 + 0.9 * Math.exp(-p * 7)) * (1 - 0.4 * p);
		BlueprintShapes.solid(trunkH, girth).profile(flare).rough(0.6).skin(log).anchored().draw(f, x, y, z);
		// buttress roots: each runs out and down from the trunk, and is carried down to the ground under it
		int roots = 5 + girth / 2;
		double turn = rnd.nextDouble() * Math.PI * 2;
		for (int i = 0; i < roots; i++) {
			double a = turn + (i + rnd.nextDouble() * 0.5) * Math.PI * 2 / roots, len = girth * (2.2 + rnd.nextDouble() * 1.1);
			BlueprintShapes.line(f, x + Math.cos(a) * girth * 0.8, y + girth * (1.1 + rnd.nextDouble() * 0.6), z + Math.sin(a) * girth * 0.8,
				x + Math.cos(a) * len, y, z + Math.sin(a) * len, Math.max(1, girth * 0.42), 0.7, log, true);
		}
		// boughs, and a lump of leaves at the tip of each
		int boughs = 5 + rnd.nextInt(3);
		double spread = height * 0.24;
		for (int i = 0; i < boughs; i++) {
			double a = turn + 1 + (i + rnd.nextDouble() * 0.4) * Math.PI * 2 / boughs, len = height * (0.3 + rnd.nextDouble() * 0.16);
			double h0 = trunkH * (0.55 + 0.4 * i / (double) boughs), rise = len * (0.25 + rnd.nextDouble() * 0.3);
			int tx = x + (int) Math.round(Math.cos(a) * len), ty = y + (int) Math.round(h0 + rise), tz = z + (int) Math.round(Math.sin(a) * len);
			BlueprintShapes.line(f, x, y + h0, z, tx, ty, tz, Math.max(1, girth * 0.38), 0.8, log, false);
			t.boughs.add(new int[]{tx, ty + 1, tz});
			double r = spread * (0.75 + rnd.nextDouble() * 0.4);
			BlueprintShapes.blob(f.salt(i + 1), tx, ty + (int) (r * 0.25), tz, r, r * 0.55, r, 0.28, leaf, false);
		}
		double cr = spread * 1.25;
		BlueprintShapes.blob(f.salt(99), x, y + trunkH + (int) (cr * 0.2), z, cr, cr * 0.62, cr, 0.25, leaf, false);
		t.topY = y + trunkH + (int) (cr * 0.2 + cr * 0.62);
		// hanging strands under the canopy
		int reach = (int) (height * 0.5 + spread);
		for (int dz = -reach; dz <= reach; dz++) for (int dx = -reach; dx <= reach; dx++) {
			if (BlueprintKit.rnd(f.seed, f.bx(x + dx, z + dz), 5, f.bz(x + dx, z + dz)) > 0.07) continue;
			for (int yy = y + trunkH / 3; yy <= t.topY; yy++) {
				BlockState s = f.get(x + dx, yy, z + dz);
				if (s == null) continue;
				if (s.getBlock() instanceof LeavesBlock) {
					int n = 2 + (int) (BlueprintKit.rnd(f.seed, f.bx(x + dx, z + dz), 6, f.bz(x + dx, z + dz)) * 7);
					for (int k = 1; k <= n && f.get(x + dx, yy - k, z + dz) == null; k++) f.soft(x + dx, yy - k, z + dz, f.pick(Role.VINE, x + dx, yy - k, z + dz));
				}
				break;
			}
		}
		// the knot: on the side with the widest gap between boughs, a short stub to carry the spring
		Direction out = Direction.from2DDataValue(rnd.nextInt(4));
		int ky = y + (int) (trunkH * 0.5);
		double kr = girth * flare.at(0.5);
		t.springOut = out;
		t.springX = x + out.getStepX() * (int) Math.round(kr + 1);
		t.springY = ky;
		t.springZ = z + out.getStepZ() * (int) Math.round(kr + 1);
		BlueprintShapes.line(f, x, ky - 1, z, t.springX, ky - 1, t.springZ, 1.5, 1.5, log, false);
		return t;
	}
}
