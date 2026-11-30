package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.hanging;
import static com.myriadthunder.world.Blueprint.st;

/**
 * The Wandering Wind Brotherhood has no sect home: this is its great camp, 84 by 84 blocks. A round felt hall in the north, a ring of seven yurts,
 * a fire plaza in the middle with log seats, horse pens with hay, a wind mast with pennants, carts and supply heaps, and a tall pole with a banner at each corner.
 * A pure function of the site; it keeps the posts ("camp") and the zone ("camp") of every 2.0.0 camp.
 */
final class NomadCamp {
	private NomadCamp() {}

	private static final DyeColor[] CLOTH = {DyeColor.WHITE, DyeColor.RED, DyeColor.LIME, DyeColor.WHITE, DyeColor.YELLOW, DyeColor.WHITE, DyeColor.GREEN};

	static Blueprint draw(WorldData.Site site) {
		int half = 42;
		Blueprint b = new Blueprint(site.x, site.y, site.z, -half, -half, half, half, st(Blocks.GRASS_BLOCK), site.seed);
		b.pave(-9, -9, 9, 9, st(Blocks.COARSE_DIRT));
		b.pave(-6, -6, 6, 6, st(Blocks.DIRT_PATH));
		for (int[] f : new int[][] {{0, 0}, {-3, 2}, {3, 2}}) b.set(f[0], 0, f[1], st(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true));
		for (int a = 0; a < 12; a++) {                                       // log seats round the fire
			double th = a * Math.PI / 6;
			int x = (int) Math.round(7 * Math.cos(th)), z = (int) Math.round(7 * Math.sin(th));
			b.set(x, 0, z, st(Blocks.SPRUCE_LOG).setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
		}
		b.set(5, 0, 0, st(com.myriadthunder.Wares.MAT[0])); b.set(-5, 0, 0, st(com.myriadthunder.Wares.MAT[0]));
		b.post("camp", 2, 0, 5);

		// the great felt hall, north
		yurt(b, 0, -26, 9, 7, DyeColor.WHITE, DyeColor.RED);
		b.post("camp", 0, 0, -26 + 9 + 2);
		b.set(3, 0, -29, st(Blocks.CHEST)); b.extra(3, 0, -29, "chest:camp");
		b.set(-3, 0, -29, st(Blocks.BARREL));
		for (int dx = -4; dx <= 4; dx += 2) b.set(dx, 0, -22, st(Blocks.CARPET.pick(DyeColor.RED)));

		// seven yurts on a ring
		for (int i = 0; i < 7; i++) {
			double th = Math.toRadians(20 + i * 50 + (i > 3 ? 20 : 0));
			int cx = (int) Math.round(Math.cos(th) * 30), cz = (int) Math.round(Math.sin(th) * 22) + 6;
			if (Math.abs(cx) < 14 && cz < -14) cx += cx < 0 ? -18 : 18;
			DyeColor c = CLOTH[i % CLOTH.length];
			yurt(b, cx, cz, 4, 4, c, DyeColor.WHITE);
			b.post("camp", cx, 0, cz + 4 + 2);
			b.bed(cx - 1, 0, cz - 1, Direction.SOUTH, c);
			b.set(cx + 1, 0, cz - 1, st(Blocks.BARREL));
		}

		// horse pens with hay and troughs, east
		pen(b, 24, 18, 16, 11);
		pen(b, 24, 2, 16, 11);
		b.post("camp", 20, 0, 12);

		// the wind mast with its pennants, west
		for (int y = 0; y <= 14; y++) b.set(-26, y, 14, st(Blocks.STRIPPED_SPRUCE_LOG));
		for (int k = 0; k < 5; k++) {
			DyeColor c = CLOTH[k % CLOTH.length];
			int y = 14 - k * 2;
			for (int dx = 1; dx <= 5 - k / 2; dx++) b.set(-26 + dx, y, 14, st(Blocks.WOOL.pick(c)));
			b.set(-26 + 6 - k / 2, y, 14, st(Blocks.WOOL.pick(c)));
		}
		b.set(-26, 15, 14, st(Blocks.LIGHTNING_ROD.waxed().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED)));
		for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.abs(dx) + Math.abs(dz) == 3) b.set(-26 + dx, 0, 14 + dz, st(Blocks.SPRUCE_FENCE));

		// carts and supply heaps
		cart(b, -22, -8); cart(b, -30, 24);
		for (int[] h : new int[][] {{14, -10}, {16, -8}, {12, -8}}) { b.set(h[0], 0, h[1], st(Blocks.HAY_BLOCK)); b.set(h[0], 1, h[1], st(Blocks.BARREL)); }
		b.set(15, 0, -12, st(Blocks.CHEST));

		// a pole at each corner of the camp, with the sect's banner and a pennant
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
			int x = sx * 36, z = sz * 36;
			for (int y = 0; y <= 11; y++) b.set(x, y, z, st(Blocks.SPRUCE_LOG));
			b.set(x, 12, z, st(Blocks.LIGHTNING_ROD.waxed().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED)));
			DyeColor c = sx * sz > 0 ? DyeColor.RED : DyeColor.LIME;
			for (int dx = 1; dx <= 4; dx++) b.set(x + sx * -dx, 10, z, st(Blocks.WOOL.pick(c)));
			Block banner = V6Wares.BANNER.get("wind");
			if (banner != null) {
				BlockState bs = banner.defaultBlockState();
				if (bs.hasProperty(HorizontalDirectionalBlock.FACING)) bs = bs.setValue(HorizontalDirectionalBlock.FACING, sz > 0 ? Direction.NORTH : Direction.SOUTH);
				b.set(x, 8, z + (sz > 0 ? -1 : 1), bs);
			}
			b.set(x + (sx > 0 ? -1 : 1), 3, z, hanging(Blocks.LANTERN));
		}
		b.zone("camp", site.name, -half, -4, -half, half, 24, half, -1, 0, 0);
		return b.finish();
	}

	/** A round felt tent: a wall of wool with a doorway to the south, a coned roof in stripes of two colours, a lantern, a rug. */
	private static void yurt(Blueprint b, int cx, int cz, int r, int h, DyeColor wall, DyeColor stripe) {
		BlockState w = st(Blocks.WOOL.pick(wall)), s = st(Blocks.WOOL.pick(stripe));
		for (int dz = -r - 1; dz <= r + 1; dz++) for (int dx = -r - 1; dx <= r + 1; dx++) {
			double d = Math.hypot(dx, dz);
			if (d <= r + 0.5 && d > r - 0.7) {
				boolean door = dz > 0 && Math.abs(dx) <= 1;
				for (int y = 0; y < 3; y++) if (!door || y >= 2) b.set(cx + dx, y, cz + dz, y == 2 ? s : w);
			}
			if (d <= r - 0.7) b.set(cx + dx, 0, cz + dz, st(Blocks.CARPET.pick(DyeColor.RED)));
		}
		for (int k = 0; k <= h; k++) {                                      // the cone: rings getting smaller
			double rk = (r + 0.5) * (1 - k / (double) (h + 1));
			for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) {
				double d = Math.hypot(dx, dz);
				if (d <= rk && d > rk - 1.3) b.set(cx + dx, 3 + k, cz + dz, (int) Math.floor(Math.atan2(dz, dx) / (Math.PI / 4) + 8) % 2 == 0 ? w : s);
			}
		}
		b.set(cx, 3 + h, cz, st(Blocks.WOOL.pick(stripe)));
		b.set(cx, 4 + h, cz, st(Blocks.LIGHTNING_ROD.waxed().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED)));
		b.set(cx, 2, cz, hanging(Blocks.LANTERN));
	}

	private static void pen(Blueprint b, int x0, int z0, int w, int d) {
		for (int x = x0; x <= x0 + w; x++) { b.set(x, 0, z0, st(Blocks.SPRUCE_FENCE)); b.set(x, 0, z0 + d, st(Blocks.SPRUCE_FENCE)); }
		for (int z = z0; z <= z0 + d; z++) { b.set(x0, 0, z, st(Blocks.SPRUCE_FENCE)); b.set(x0 + w, 0, z, st(Blocks.SPRUCE_FENCE)); }
		b.set(x0, 0, z0 + d / 2, st(Blocks.SPRUCE_FENCE_GATE));
		b.set(x0 + w - 2, 0, z0 + 2, st(Blocks.HAY_BLOCK)); b.set(x0 + w - 3, 0, z0 + 2, st(Blocks.HAY_BLOCK));
		b.set(x0 + 3, 0, z0 + d - 2, st(Blocks.CAULDRON));
		b.set(x0 + 4, 0, z0 + d - 2, st(Blocks.HAY_BLOCK));
		b.fill(x0 + 1, 0, z0 + 1, x0 + w - 1, 0, z0 + d - 1, st(Blocks.COARSE_DIRT));
		b.set(x0 + w - 2, 0, z0 + 2, st(Blocks.HAY_BLOCK)); b.set(x0 + w - 3, 0, z0 + 2, st(Blocks.HAY_BLOCK));
		b.set(x0 + 3, 0, z0 + d - 2, st(Blocks.CAULDRON)); b.set(x0 + 4, 0, z0 + d - 2, st(Blocks.HAY_BLOCK));
	}

	private static void cart(Blueprint b, int x, int z) {
		for (int dx = 0; dx < 4; dx++) for (int dz = 0; dz < 2; dz++) b.set(x + dx, 1, z + dz, st(Blocks.SPRUCE_PLANKS));
		for (int dx = 0; dx < 4; dx += 3) for (int dz = 0; dz < 2; dz++) { b.set(x + dx, 0, z + dz, st(Blocks.SPRUCE_FENCE)); }
		for (int dx = 0; dx < 4; dx++) { b.set(x + dx, 2, z, st(Blocks.SPRUCE_FENCE)); }
		b.set(x + 1, 2, z + 1, st(Blocks.HAY_BLOCK)); b.set(x + 2, 2, z + 1, st(Blocks.BARREL));
		b.set(x - 1, 0, z, st(Blocks.SPRUCE_FENCE)); b.set(x - 2, 0, z, st(Blocks.SPRUCE_FENCE));
	}
}
