package com.myriadthunder.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.EstateMartial.fill;
import static com.myriadthunder.world.EstateMartial.hall;
import static com.myriadthunder.world.EstateMartial.lamp;
import static com.myriadthunder.world.EstateMartial.put;

/**
 * 2.5.1.6: the estates drawn as the court (design section 5.4.1, with the lore's marks and quest hooks): Xuan's four
 * princely lines, each at 140. A red wall with corner towers and a two-storey court gate; in the middle a raised marble
 * terrace under the audience hall (roofed in imperial yellow, graft G2) with a gallery of rooms either side; the head's
 * hall and the dorm halls in the rear; kitchen and store in the back band. The branch's mark fills the signature slot at
 * the front left; a garden balances it on the right.
 */
final class EstateCourt {
	private EstateCourt() {}

	static void court(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		// the rear and the back; the middle under the terrace; the front court with the mark, the garden and the gate, one
		// level; then the terrace, raised 3 over its band, under the audience hall and its galleries
		int tu0 = ax - 39, tu1 = ax + 39, tv0 = n.mid0, tv1 = n.mid0 + 38;
		k.flat(lo, n.back0, hi, n.rear1, 0);
		k.flat(lo, tv0, hi, tv1, 0);
		k.flat(lo, tv1 + 1, hi, n.gate1, 0);
		k.flat(tu0, tv0, tu1, tv1, 3);
		k.levelGround();
		k.wall(true, false);
		k.gate(EstateKit.GATE_GREAT);
		k.wardens();
		// the terrace's face in smooth quartz, a white rail on its edge, the court before the hall paved
		terraceFace(k, tu0, tv0, tu1, tv1);
		k.court(ax - 24, tv1 - 10, ax + 24, tv1, EstateKit.COURT);
		k.court(ax - 22, tv1 + 1, ax + 22, n.mid1, EstateKit.COURT);
		k.court(ax - 22, n.gate0, ax + 22, n.gate1 - 8, EstateKit.COURT);
		// the audience hall, two floors, its roof imperial yellow; the galleries of rooms on the terrace's flanks
		hall(k, ax - 16, tv0 + 6, ax + 16, tv0 + 26, 9, Direction.SOUTH, true, 2, k.roofed("yellow"));
		hall(k, tu0 + 3, tv0 + 4, tu0 + 13, tv1 - 4, 5, Direction.EAST, false);
		hall(k, tu1 - 13, tv0 + 4, tu1 - 3, tv1 - 4, 5, Direction.WEST, false);
		// the kitchen and the store in the back band, the household's chest in the store
		hall(k, ax - 33, n.back0 + 3, ax - 17, n.back1 - 3, 5, Direction.SOUTH, false);
		hall(k, ax + 17, n.back0 + 3, ax + 33, n.back1 - 3, 5, Direction.SOUTH, false);
		EstateMartial.store(k, ax + 17, n.back0 + 3, ax + 33, n.back1 - 3);
		// the branch's mark, front left; the garden, front right
		int s0 = tv1 + 3, su = lo + 1;
		k.signature(su, s0, () -> mark(k, su, s0));
		garden(k, hi - n.sig + 1, s0, hi, s0 + n.sig - 1);
		for (int v = tv1 + 4; v <= n.gate1 - 10; v += 10) { lamp(k, ax - 5, v); lamp(k, ax + 5, v); }
		k.quarters(EstateKit.BOTH);
	}

	/** The terrace's exposed faces in smooth quartz, and a quartz rail along its upper edge where it stands over the court. */
	private static void terraceFace(EstateKit k, int u0, int v0, int u1, int v1) {
		BlockState face = st(Blocks.SMOOTH_QUARTZ), rail = st(Blocks.DIORITE_WALL);
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			if (u != u0 && u != u1 && v != v0 && v != v1) continue;
			if (!EstateMartial.open(k, u, v)) continue;
			int top = k.y(u, v);
			int low = top;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				int nu = u + d.getStepX(), nv = v + d.getStepZ();
				if (nu >= u0 && nu <= u1 && nv >= v0 && nv <= v1) continue;
				if (!EstateMartial.open(k, nu, nv)) continue;
				low = Math.min(low, k.y(nu, nv));
			}
			if (low >= top) continue;
			int[] p = k.plan(u, v);
			for (int y = low; y < top; y++) put(k, u, y, v, face);
			if (top - low > 2 && !k.nearBuilding(p[0], p[1], 2) && !k.ground.nearStair(p[0], p[1]) && !k.b.cleared(p[0], top, p[1])) put(k, u, top, v, rail);
		}
	}

	/** The garden balancing the mark: grass, a ring of trees, lanterns at its corners. */
	private static void garden(EstateKit k, int u0, int v0, int u1, int v1) {
		k.court(u0 + 1, v0 + 1, u1 - 1, v1 - 1, EstateKit.GARDEN);
		int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2;
		for (int[] t : new int[][]{{-12, -12}, {0, -14}, {12, -12}, {-14, 0}, {14, 0}, {-12, 12}, {12, 12}}) {
			int u = mu + t[0], v = mv + t[1];
			if (!EstateMartial.open(k, u, v)) continue;
			k.F.tree(u, k.y(u, v), v, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
		}
		for (int[] c : new int[][]{{u0 + 3, v0 + 3}, {u1 - 3, v0 + 3}, {u0 + 3, v1 - 3}, {u1 - 3, v1 - 3}}) lamp(k, c[0], c[1]);
	}

	/** The branch's mark in the signature slot (44 a side from su, s0). */
	private static void mark(EstateKit k, int su, int s0) {
		int S = k.bands.sig, mu = su + S / 2, mv = s0 + S / 2;
		String m = k.e.mark == null ? "" : k.e.mark;
		switch (m) {
			case "xuan_b2" -> sealCourt(k, su, s0, S);
			case "xuan_b3" -> granaries(k, su, s0, S);
			case "xuan_b4" -> observatory(k, su, s0, S);
			default -> oathRod(k, mu, mv, su, s0, S);
		}
	}

	/** xuan_b1, the heir's line: the copper oath rod on its plinth, the witness's stone seat facing it. */
	private static void oathRod(EstateKit k, int mu, int mv, int su, int s0, int S) {
		k.court(su + 2, s0 + 2, su + S - 3, s0 + S - 3, EstateKit.COURT);
		int y = k.y(mu, mv);
		fill(k, mu - 1, y, mv - 1, mu + 1, y, mv + 1, st(Blocks.STONE_BRICKS));
		Block copper = Blocks.CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED);
		for (int yy = y + 1; yy <= y + 6; yy++) put(k, mu, yy, mv, st(copper));
		put(k, mu, y + 7, mv, st(Blocks.LIGHTNING_ROD.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED)));
		int sv = mv + 6, sy = k.y(mu, sv);
		put(k, mu, sy, sv, Blueprint.stair(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
		put(k, mu - 1, sy, sv, st(Blocks.STONE_BRICK_SLAB));
		put(k, mu + 1, sy, sv, st(Blocks.STONE_BRICK_SLAB));
		for (int[] c : new int[][]{{su + 4, s0 + 4}, {su + S - 5, s0 + 4}, {su + 4, s0 + S - 5}, {su + S - 5, s0 + S - 5}}) lamp(k, c[0], c[1]);
		k.place("oath_rod", "The oath rod", mu - 5, mv - 5, mu + 5, sv + 2);
		k.hook("oath_rod", mu, k.y(mu, sv - 1), sv - 1);
	}

	/** xuan_b2, the Jade Seal: the roll room behind an iron door, the seal room, the board of outlawed names, the hunters' pay table. */
	private static void sealCourt(EstateKit k, int su, int s0, int S) {
		k.court(su + 2, s0 + 2, su + S - 3, s0 + S - 3, EstateKit.COURT);
		// the roll room: nine wide, so its door is a single one, made iron and given no button
		int r0 = su + 5, r1 = su + 13, rv0 = s0 + 4, rv1 = s0 + 14, rm = (r0 + r1) / 2;
		hall(k, r0, rv0, r1, rv1, 5, Direction.SOUTH, false);
		int ry = k.floorY(rm, rv0 + 2);
		BlockState iron = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		put(k, rm, ry, rv1, iron.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		put(k, rm, ry + 1, rv1, iron.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		for (int u = r0 + 1; u <= r1 - 1; u++) { put(k, u, ry, rv0 + 1, st(Blocks.BOOKSHELF)); put(k, u, ry + 1, rv0 + 1, st(Blocks.BOOKSHELF)); }
		put(k, r0 + 1, ry, rv0 + 3, st(Blocks.CHEST));
		put(k, r1 - 1, ry, rv0 + 3, st(Blocks.CHEST));
		k.place("rolls", "The roll room", r0, rv0, r1, rv1);
		k.hook("rolls", rm, ry, rv0 + 5);
		// the seal room: lecterns and the seals' chests
		int c0 = su + 21, c1 = su + 35, cm = (c0 + c1) / 2;
		hall(k, c0, rv0, c1, rv1, 5, Direction.SOUTH, false);
		int cy = k.floorY(cm, rv0 + 2);
		for (int u = c0 + 3; u <= c1 - 3; u += 4) put(k, u, cy, rv0 + 3, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
		put(k, c0 + 1, cy, rv0 + 1, st(Blocks.CHEST));
		put(k, c1 - 1, cy, rv0 + 1, st(Blocks.CHEST));
		k.hook("list_room", cm, cy, rv0 + 6);
		// the board of outlawed names: a dark oak wall of blank signs, lecterns before it
		int bv = s0 + 30, b0 = su + 9, b1 = su + 19;
		for (int u = b0; u <= b1; u++) {
			int y = k.y(u, bv);
			for (int h = 0; h <= 2; h++) put(k, u, y + h, bv, st(Blocks.DARK_OAK_PLANKS));
			put(k, u, y + 3, bv, st(Blocks.DARK_OAK_SLAB));
			for (int h = 1; h <= 2; h++) put(k, u, y + h, bv + 1, EstateMartial.wallSign(Direction.SOUTH));
		}
		for (int u : new int[]{b0 + 1, b1 - 1}) put(k, u, k.y(u, bv + 3), bv + 3, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
		k.hook("board", (b0 + b1) / 2, k.y((b0 + b1) / 2, bv + 3), bv + 3);
		// the pay table of the Pavilion's hunters: a counter and a chest
		int pu = su + 27, py = k.y(pu, bv);
		for (int u = pu; u <= pu + 4; u++) put(k, u, k.y(u, bv), bv, st(Blocks.DARK_OAK_PLANKS));
		put(k, pu + 5, py, bv, st(Blocks.CHEST));
		lamp(k, su + 4, s0 + S - 5); lamp(k, su + S - 5, s0 + S - 5);
	}

	/** xuan_b3, the Southern Granaries: four granary halls of hay and barrels, the record room, a loaded cart at the gate. */
	private static void granaries(EstateKit k, int su, int s0, int S) {
		k.court(su + 2, s0 + 2, su + S - 3, s0 + S - 3, EstateKit.YARD);
		for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++) {
			int u0 = su + 2 + 22 * c, u1 = u0 + 16, v0 = s0 + 3 + 14 * r, v1 = v0 + 8;
			hall(k, u0, v0, u1, v1, 5, Direction.SOUTH, false);
			int y = k.floorY(u0 + 1, v0 + 1);
			for (int u = u0 + 1; u <= u1 - 1; u++) {
				put(k, u, y, v0 + 1, st(Blocks.HAY_BLOCK));
				put(k, u, y + 1, v0 + 1, st(Blocks.HAY_BLOCK));
			}
			for (int v = v0 + 2; v <= v1 - 2; v++) { put(k, u0 + 1, y, v, st(Blocks.BARREL)); put(k, u1 - 1, y, v, st(Blocks.BARREL)); }
		}
		// the record room where the siege order is kept
		int rv0 = s0 + 32, rv1 = rv0 + 8, r0 = su + 4, r1 = r0 + 8;
		hall(k, r0, rv0, r1, rv1, 5, Direction.EAST, false);
		int ry = k.floorY(r0 + 2, rv0 + 2);
		for (int v = rv0 + 1; v <= rv1 - 1; v++) put(k, r0 + 1, ry, v, st(Blocks.BOOKSHELF));
		put(k, r0 + 4, ry, rv0 + 2, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
		k.place("siege_order", "The record room", r0, rv0, r1, rv1);
		k.hook("siege_order", r0 + 4, ry, rv0 + 3);
		// the grain cart for the Monastery, loaded, at the gate
		EstateMartial.wagon(k, su + S - 9, s0 + S - 13, true);
		k.hook("cart", su + S - 8, k.y(su + S - 8, s0 + S - 15), s0 + S - 15);
	}

	/** xuan_b4, the Western Observatory: an observing platform with an armillary of three rings on a column, the calendar hall. */
	private static void observatory(EstateKit k, int su, int s0, int S) {
		k.court(su + 2, s0 + 2, su + S - 3, s0 + S - 3, EstateKit.COURT);
		// the platform: 11 square and 5 high, a stair up its south face, a rail round its top
		int pu = su + 16, pv = s0 + 14, y = k.y(pu, pv), top = y + 5;
		fill(k, pu - 5, y, pv - 5, pu + 5, y + 4, pv + 5, st(Blocks.STONE_BRICKS));
		for (int u = pu - 5; u <= pu + 5; u++) for (int v = pv - 5; v <= pv + 5; v++) {
			boolean edge = Math.abs(u - pu) == 5 || Math.abs(v - pv) == 5;
			if (edge && !(v == pv + 5 && Math.abs(u - pu) <= 1)) put(k, u, top, v, st(Blocks.STONE_BRICK_WALL));
		}
		for (int j = 0; j < 5; j++) for (int du = -1; du <= 1; du++) {
			int v = pv + 6 + j, h = y + 4 - j;
			fill(k, pu + du, k.y(pu + du, v), v, pu + du, h - 1, v, st(Blocks.STONE_BRICKS));
			put(k, pu + du, h, v, Blueprint.stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
		}
		for (int yy = top; yy <= top + 4; yy++) put(k, pu, yy, pv, st(Blocks.QUARTZ_PILLAR));
		BlueprintKit.Frame f = k.F;
		BlueprintShapes.ring(f, pu, top + 8, pv, 3.5, 0.6, Direction.Axis.X, BlueprintShapes.Skin.of(st(Blocks.GOLD_BLOCK)));
		BlueprintShapes.ring(f, pu, top + 8, pv, 3.5, 0.6, Direction.Axis.Z, BlueprintShapes.Skin.of(st(Blocks.CUT_COPPER.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED))));
		BlueprintShapes.ring(f, pu, top + 8, pv, 4.5, 0.6, Direction.Axis.Y, BlueprintShapes.Skin.of(st(Blocks.GOLD_BLOCK)));
		// the calendar hall, its floor a dial
		int c0 = su + 27, c1 = su + 39, cv0 = s0 + 29, cv1 = s0 + 37, cm = (c0 + c1) / 2, cmv = (cv0 + cv1) / 2;
		hall(k, c0, cv0, c1, cv1, 5, Direction.SOUTH, false);
		int fy = k.floorY(cm, cmv);
		for (int u = c0 + 1; u <= c1 - 1; u++) for (int v = cv0 + 1; v <= cv1 - 1; v++) {
			double d = Math.hypot(u - cm, v - cmv);
			if (Math.abs(d - 3) < 0.5) put(k, u, fy - 1, v, st(Blocks.CHISELED_STONE_BRICKS));
			else if (d < 0.5) put(k, u, fy - 1, v, st(Blocks.GOLD_BLOCK));
		}
		put(k, c0 + 1, fy, cv0 + 1, st(Blocks.CHEST));   // the locked chart chest
		k.place("chart", "The chart chest", c0, cv0, c1, cv1);
		k.hook("chart", c0 + 2, fy, cv0 + 2);
		// the lamps burn long after dusk: lanterns along the paths
		for (int v = s0 + 4; v <= s0 + S - 5; v += 8) { lamp(k, su + 4, v); if (v <= s0 + 20) lamp(k, su + S - 5, v); }
	}
}
