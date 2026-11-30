package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintRoofs.Style;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * The Peak of Gathered Heavens (plan generation 8, 2.4.16): the hidden mountain where the grand tournament is held.
 *
 * A lone mountain of banded rock, 64 blocks high, rising from a levelled square of grass 117 blocks across. A stair
 * of stone winds up it more than halfway round, with a low wall on its outer edge and a lantern every eight blocks,
 * and comes out on the summit's south edge through a gate. On the flat top: the ring (a disc of sandstone 8 blocks
 * across from the middle, a fence round it with a gate on the south), two stands of three rows facing it on the
 * east and west, the judges' pavilion on the north, a balustrade round the edge, and lanterns.
 *
 * Frame: origin the middle of the mountain, +z south, y 0 the grass at its foot (the summit stands at y = {@link #TOP}).
 * Zones: `peak` (the whole mountain) and `peak_ring` (the ring, open to all). Posts: `peak_judge` (1, behind the
 * judges' table), `peak_fighter` (2, on marks four blocks either side of the middle), `peak_seat` (30, a stair of a
 * stand each; the post is at the stair's level).
 *
 * A pure function of the site: no reading of the world, no clock, no chance but the site's seed.
 */
public final class PeakPlan {
	private PeakPlan() {}

	public static final int HALF = 58, TOP = 64, PLATEAU = 22, FOOT = 56;
	public static final String NAME = "The Peak of Gathered Heavens";
	private static final Direction S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	/** The height of the mountain at a radius, without noise. */
	static double profile(double d) {
		if (d <= PLATEAU) return TOP;
		double t = (d - PLATEAU) / (FOOT - PLATEAU);
		return t >= 1 ? 0 : TOP * Math.pow(1 - t, 1.7);
	}

	public static Blueprint build(WorldData.Site site) {
		Blueprint b = new Blueprint(site.x, site.y, site.z, -HALF, -HALF, HALF, HALF, st(Blocks.GRASS_BLOCK), site.seed);
		Pal pal = TownPlan.palace();
		Palette pl = Palette.of(pal);
		Frame f = Frame.of(b, pl);
		long seed = site.seed;
		int rock = BlueprintTerrain.bands(f, 3, 0);

		/* ---- the mountain ---- */
		Mat pave = Mat.mix(Blocks.STONE_BRICKS, 5, Blocks.POLISHED_ANDESITE, 3, Blocks.CRACKED_STONE_BRICKS, 1);
		for (int z = -HALF; z <= HALF; z++) for (int x = -HALF; x <= HALF; x++) {
			double d = Math.sqrt(x * x + z * z);
			double w = Math.max(0, Math.min(1, (d - 20) / 6));
			double dn = d + w * 2.6 * BlueprintKit.rough(seed, x / 7.0, z / 7.0);
			int h = (int) Math.round(profile(dn) + w * (BlueprintKit.noise(seed + 5, x / 4.0, z / 4.0) * 1.6));
			if (d <= 21.5) h = TOP;
			if (h <= 0) continue;
			BlockState top = d <= 21.5 ? f.pick(pave, x, h - 1, z) : h <= 6 ? f.pick(Role.TURF, x, h - 1, z) : f.pick(Role.ROCK, x, h - 1, z);
			f.column(x, z, h, top, rock);
		}

		/* ---- the stair up: it hugs the slope, climbing a third of a block a block, and ends on the south edge of the summit ---- */
		List<double[]> trail = new ArrayList<>();      // radius, angle, height, length so far
		double rho = FOOT - 1.5, theta = 0, y = profile(rho), len = 0;
		trail.add(new double[]{rho, theta, y, len});
		while (rho > PLATEAU + 0.5) {
			double nr = rho - 0.25, ny = profile(nr);
			double ds = Math.max(0.25, Math.abs(ny - y) / 0.34);
			double dth = Math.sqrt(Math.max(0, ds * ds - 0.0625)) / rho;
			int n = Math.max(1, (int) Math.ceil(ds / 0.5));
			for (int i = 1; i <= n; i++) trail.add(new double[]{rho + (nr - rho) * i / n, theta + dth * i / n, y + (ny - y) * i / n, len + ds * i / n});
			theta += dth; rho = nr; y = ny; len += ds;
		}
		double turn = Math.PI / 2 - theta;      // rotate it all so that it ends due south
		BlockState way = st(Blocks.STONE_BRICKS), wayAlt = st(Blocks.POLISHED_ANDESITE);
		double lastLamp = -99;
		for (double[] t : trail) {
			double a = t[1] + turn, cs = Math.cos(a), sn = Math.sin(a);
			int hy = Math.max(1, (int) Math.round(t[2]));
			for (int o = -1; o <= 1; o++) {
				int x = (int) Math.round((t[0] + o) * cs), z = (int) Math.round((t[0] + o) * sn);
				f.column(x, z, hy, (x + z) % 5 == 0 ? wayAlt : way, rock);
			}
			// a low wall on the outer edge, with a lantern every eight blocks
			if (t[0] < FOOT - 3) {
				int ox = (int) Math.round((t[0] + 2) * cs), oz = (int) Math.round((t[0] + 2) * sn);
				f.column(ox, oz, hy, way, rock);
				b.set(ox, hy, oz, st(Blocks.STONE_BRICK_WALL));
				if (t[3] - lastLamp >= 8) { b.set(ox, hy + 1, oz, st(Blocks.STONE_BRICK_WALL)); b.set(ox, hy + 2, oz, st(Blocks.LANTERN)); lastLamp = t[3]; }
			}
		}

		/* ---- the summit ---- */
		// the edge: a balustrade round the plateau, open where the stair arrives
		for (int z = -23; z <= 23; z++) for (int x = -23; x <= 23; x++) {
			double d = Math.sqrt(x * x + z * z);
			if (d < 20.8 || d > 22.0) continue;
			if (z > 0 && Math.abs(x) <= 3) continue;
			b.set(x, TOP, z, st(Blocks.STONE_BRICK_WALL));
			if (Math.floorMod(x * 3 + z * 5, 7) == 0) b.set(x, TOP + 1, z, st(Blocks.LANTERN));
		}
		// the gate where the stair arrives: two pillars, a beam and a lintel, a lantern hanging between
		for (int sx = -1; sx <= 1; sx += 2) b.fill(sx * 3, TOP, 19, sx * 3, TOP + 5, 19, pal.pillar());
		b.fill(-4, TOP + 5, 19, 4, TOP + 5, 19, pal.beam());
		b.fill(-5, TOP + 6, 19, 5, TOP + 6, 19, st(pal.rslab()));
		b.set(-5, TOP + 7, 19, st(pal.rslab())); b.set(5, TOP + 7, 19, st(pal.rslab()));
		b.set(0, TOP + 4, 19, Blueprint.hanging(Blocks.LANTERN));

		// the ring: a disc of sandstone with a middle of quartz, a rim of andesite and a fence with a gate on the south
		for (int z = -10; z <= 10; z++) for (int x = -10; x <= 10; x++) {
			double d = Math.sqrt(x * x + z * z);
			if (d <= 8.4) b.column(x, z, TOP, d <= 1.5 ? st(Blocks.CHISELED_QUARTZ_BLOCK) : d <= 3.2 ? st(Blocks.SMOOTH_QUARTZ) : (x + z) % 7 == 0 ? st(Blocks.SANDSTONE) : st(Blocks.SMOOTH_SANDSTONE), 0);
			else if (d <= 9.4) b.column(x, z, TOP, st(Blocks.POLISHED_ANDESITE), 0);
		}
		for (int z = -10; z <= 10; z++) for (int x = -10; x <= 10; x++) {
			double d = Math.sqrt(x * x + z * z);
			if (d < 8.5 || d > 9.5) continue;
			if (x == 0 && z > 0) b.set(x, TOP, z, st(Blocks.DARK_OAK_FENCE_GATE).setValue(FenceGateBlock.FACING, S));
			else b.set(x, TOP, z, st(Blocks.DARK_OAK_FENCE));
		}
		// the fighters' marks, eight apart on the middle line
		b.set(-4, TOP - 1, 0, st(Blocks.POLISHED_BLACKSTONE)); b.set(4, TOP - 1, 0, st(Blocks.POLISHED_BLACKSTONE));
		b.post("peak_fighter", -4, TOP, 0); b.post("peak_fighter", 4, TOP, 0);
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) b.lamp(sx * 10, TOP, sz * 10, pal);

		// the stands: three rows a side, each a step higher than the one before, every cell a stair facing the ring, a post on every fourth
		for (int side = -1; side <= 1; side += 2) for (int row = 0; row < 3; row++) {
			int x = side * (11 + row);
			for (int z = -8; z <= 8; z++) {
				if (row > 0) b.fill(x, TOP, z, x, TOP + row - 1, z, st(Blocks.STONE_BRICKS));
				b.set(x, TOP + row, z, stair(Blocks.SPRUCE_STAIRS, side < 0 ? E : W));
				if (z % 4 == 0) b.post("peak_seat", x, TOP + row, z);
			}
		}
		// behind each stand a screen wall nine high, and on its face towards the ring the banners of the sects (the great banner, two blocks long)
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -9; z <= 9; z++) { b.fill(side * 14, TOP, z, side * 14, TOP + 9, z, st(Blocks.STONE_BRICKS)); b.set(side * 14, TOP + 10, z, st(Blocks.STONE_BRICK_SLAB)); }
			for (int z = -8; z <= 8; z += 8) { b.set(side * 14, TOP + 10, z, st(Blocks.STONE_BRICK_WALL)); b.set(side * 14, TOP + 11, z, st(Blocks.LANTERN)); }
		}
		List<String> sects = new ArrayList<>();
		for (com.myriadthunder.core.Data.Sect s : com.myriadthunder.core.Data.ALL_SECTS) if (!s.hidden() && com.myriadthunder.V6Wares.BANNER.containsKey(s.id())) sects.add(s.id());
		for (int i = 0; i < sects.size() && i < 18; i++) {
			// the sects take the two screens by turns, one banner every second block, the row centred on the screen
			int side = i % 2 == 0 ? -1 : 1, n = (sects.size() - (i % 2 == 0 ? 0 : 1) + 1) / 2, k = i / 2;
			int z = -8 + 2 * k + (9 - n);
			net.minecraft.world.level.block.Block banner = com.myriadthunder.V6Wares.BANNER.get(sects.get(i));
			BlockState bs = banner.defaultBlockState();
			bs = bs.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, side < 0 ? E : W);
			if (bs.hasProperty(com.myriadthunder.block.WallBannerBlock.TIER)) bs = bs.setValue(com.myriadthunder.block.WallBannerBlock.TIER, 5);
			b.set(side * 13, TOP + 8, z, bs);
		}
		// the war flag and the white flag of truce hang on the outer faces of the gate's two pillars, towards the stair
		if (com.myriadthunder.V6Wares.WAR_BANNER != null && com.myriadthunder.V6Wares.TRUCE_BANNER != null) {
			b.set(-3, TOP + 3, 20, com.myriadthunder.V6Wares.WAR_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, S));
			b.set(3, TOP + 3, 20, com.myriadthunder.V6Wares.TRUCE_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, S));
		}

		// the judges' pavilion on the north: a raised floor, pillars, a plank ceiling and a roof of the palace's tiles, open but for the back wall
		b.fill(-6, TOP, -18, 6, TOP, -12, st(Blocks.POLISHED_ANDESITE));
		for (int x = -2; x <= 2; x++) b.set(x, TOP, -11, stair(Blocks.POLISHED_ANDESITE_STAIRS, S));
		for (int px : new int[]{-6, -2, 2, 6}) for (int pz : new int[]{-18, -12}) b.fill(px, TOP + 1, pz, px, TOP + 4, pz, pal.pillar());
		b.fill(-6, TOP + 5, -18, 6, TOP + 5, -12, pal.beam());
		b.fill(-5, TOP + 1, -18, -3, TOP + 4, -18, pal.wall() != null ? pal.wall() : st(Blocks.SMOOTH_QUARTZ));
		b.fill(-1, TOP + 1, -18, 1, TOP + 4, -18, pal.wall() != null ? pal.wall() : st(Blocks.SMOOTH_QUARTZ));
		b.fill(3, TOP + 1, -18, 5, TOP + 4, -18, pal.wall() != null ? pal.wall() : st(Blocks.SMOOTH_QUARTZ));
		for (int px : new int[]{-6, -2, 2, 6}) b.set(px, TOP + 4, -12, Blueprint.hanging(Blocks.LANTERN));
		BlueprintRoofs.with(b, new Style().upturn(3).finial(st(Blocks.END_ROD)), () -> b.roof(-7, -19, 7, -11, TOP + 6, pal, -1));
		// the judges' table and chairs
		BlockState slab = Furnish.slab(Blocks.SPRUCE_SLAB, true);
		for (int x = -3; x <= 3; x++) if (x != 0) b.set(x, TOP + 1, -14, slab);
		b.set(0, TOP + 1, -14, Furnish.facing(Blocks.LECTERN, S));
		for (int x : new int[]{-4, 4}) b.set(x, TOP + 1, -16, stair(Blocks.SPRUCE_STAIRS, S));
		b.post("peak_judge", 0, TOP + 1, -15);

		b.zone("peak", NAME, -HALF, -20, -HALF, HALF, TOP + 60, HALF, -1, 0, 0);
		b.zone("peak_ring", "Ring of the Peak", -9, TOP - 2, -9, 9, TOP + 8, 9, -1, 0, 0);
		return b.finish();
	}
}
