package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.st;

/**
 * 2.5.1.6: the estates drawn as the gatehouse, the fortress, the stone fort and the mountain stronghold (design sections
 * 5.4.4, 5.4.5, 5.4.11 and 5.4.12, with the lore's named pieces and quest hooks). Each drawer declares its flats, levels
 * the ground, has the kit draw the wall ring and the gate, draws its own pieces in the estate's local cells (u east, v
 * from the back to the gate side), and leaves the household's beds and posts to the kit: desks for office holders,
 * chambers where a drawer houses the head itself, the wardens' lodges and the quarters for everyone else. The helpers
 * at the foot of the file are shared with EstateCourt.
 */
final class EstateMartial {
	private EstateMartial() {}

	/* ================================================================== the gatehouse */

	/** The gatehouse: Murong at 140, Tian and Murong's two branches at 90, Rao's road station at 56. */
	static void gatehouse(EstateKit k) {
		if (k.N > 100) gatehouseGreat(k);
		else if (k.N > 60) gatehouseRoad(k);
		else station(k);
	}

	/**
	 * Murong (140): the flag gatehouse is the gate, nine flag poles on its roof; the wagon yard inside it; the drill yard in
	 * the middle; the stables in the left flank; the long ranks of dorm halls in the right; the captains' hall in the rear.
	 */
	private static void gatehouseGreat(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		bands(k, 0, 0, 0);
		k.levelGround();
		k.wall(true, true);
		k.gate(EstateKit.GATE_GREAT);
		nineFlags(k);
		k.wardens();
		// the wagon yard inside the gate: six wagon beds, three either side of the way
		int wv0 = n.gate0 + 2, wv1 = n.gate0 + 13;
		k.court(ax - 19, wv0, ax + 19, wv1, EstateKit.YARD);
		for (int i = 0; i < 3; i++) {
			wagon(k, ax - 17 + 4 * i, wv0 + 2, i == 1);
			wagon(k, ax + 7 + 4 * i, wv0 + 2, i == 1);
		}
		k.place("wagon_yard", "The wagon yard", ax - 19, wv0, ax + 19, wv1);
		k.hook("caravan", ax, k.y(ax, wv1 - 4), wv1 - 4);
		// the drill yard, sand, 51 by 40
		k.court(ax - 25, n.mid0 + 10, ax + 25, n.mid0 + 49, EstateKit.SAND);
		// the stables: a long stable along the left wall, a paddock beside it, horses every twelve blocks
		stables(k, 5, 15, n.mid0 + 4, n.mid1 - 2, 19, 30, 12);
		// the captains' hall (the Captain of the Nine Flags and the Quartermaster at their desks), the store across the axis
		hall(k, ax - 35, n.rear0 + 6, ax - 19, n.rear0 + 18, 6, Direction.SOUTH, false);
		desks(k, ax - 27, n.rear0 + 10, Direction.NORTH);
		hall(k, ax + 19, n.rear0 + 6, ax + 35, n.rear0 + 18, 6, Direction.SOUTH, false);
		store(k, ax + 19, n.rear0 + 6, ax + 35, n.rear0 + 18);
		for (int v : new int[]{n.mid0 + 4, n.mid1 - 6, n.gate0 + 16}) { lamp(k, ax - 4, v); lamp(k, ax + 4, v); }
		k.quarters(EstateKit.RIGHT);
	}

	/**
	 * Tian, murong_b1 and murong_b2 (90): the gatehouse is the gate (Tian's roofed red); the drill yard in the middle; the
	 * long stable in the left flank, or a branch's mark there; the ranks of dorm halls in the right; the captains' hall and
	 * the store in the rear.
	 */
	private static void gatehouseRoad(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		boolean tian = "tian".equals(k.e.seat);
		bands(k, 0, 0, 0);
		k.levelGround();
		k.wall(true, true);
		k.gate(EstateKit.GATE_GREAT, tian ? k.roofed("red") : null);   // graft G2: Tian's red gatehouse
		k.wardens();
		k.court(ax - 12, n.mid0 + 4, ax + 12, n.mid1 - 4, EstateKit.SAND);   // the drill yard
		int s0 = n.mid0 + 4;
		if (k.branch) k.signature(n.t, s0, () -> gateMark(k, n.t, s0));
		else stables(k, 4, 12, s0, n.mid1 - 2, 16, 28, 12);
		// the captains' hall in the rear, left of the head's hall; the store right of it
		hall(k, ax - 31, n.rear0 + 3, ax - 17, n.rear0 + 13, 6, Direction.SOUTH, false);
		desks(k, ax - 24, n.rear0 + 6, Direction.NORTH);
		hall(k, ax + 17, n.rear0 + 3, ax + 23, n.rear0 + 13, 5, Direction.SOUTH, false);
		store(k, ax + 17, n.rear0 + 3, ax + 23, n.rear0 + 13);
		if (tian) {
			// one old Murong standard in the captains' hall (crimson, Murong's colour), and the cart of belongings at the gate
			int fy = k.floorY(ax - 24, n.rear0 + 4);
			banner(k, ax - 24, fy + 2, n.rear0 + 4, Direction.SOUTH, DyeColor.RED);
			wagon(k, ax + 6, n.gate0 + 2, true);
			k.place("small_wagon", "The small wagon", ax + 5, n.gate0 + 1, ax + 9, n.gate0 + 7);
			k.hook("small_wagon", ax + 7, k.y(ax + 7, n.gate0 + 1), n.gate0 + 1);
		}
		for (int v : new int[]{n.mid0 + 1, n.gate0 + 2}) { lamp(k, ax - 4, v); lamp(k, ax + 4, v); }
		k.quarters(EstateKit.RIGHT);
	}

	/** A Murong branch's mark in its slot (28 a side from u0, v0): murong_b1's muster stand, murong_b2's shared muster yard. */
	private static void gateMark(EstateKit k, int u0, int v0) {
		if ("murong_b2".equals(k.e.mark)) {
			// the muster yard shared with the Pavilion's hunters, the visiting drill-master's room, a pen for the hunters' mounts
			k.court(u0 + 2, v0 + 2, u0 + 25, v0 + 14, EstateKit.YARD);
			lamp(k, u0 + 2, v0 + 2); lamp(k, u0 + 25, v0 + 2);
			int r0 = v0 + 17, r1 = v0 + 25;
			hall(k, u0 + 2, r0, u0 + 10, r1, 5, Direction.EAST, false);
			int fy = k.floorY(u0 + 4, r0 + 2);
			// the guest's bed (kept empty of household posts) and a sword rack
			k.b.bed(k.plan(u0 + 3, r0 + 1)[0], fy, k.plan(u0 + 3, r0 + 1)[1], k.F.dir(Direction.SOUTH), DyeColor.WHITE);
			put(k, u0 + 9, fy, r0 + 1, st(Blocks.GRINDSTONE));
			for (int v = r0 + 2; v <= r0 + 3; v++) { put(k, u0 + 9, fy, v, st(Blocks.SPRUCE_FENCE)); put(k, u0 + 9, fy + 1, v, st(Blocks.IRON_BARS)); }
			k.hook("drill_master", u0 + 6, fy, r0 + 4);
			pen(k, u0 + 14, r0, u0 + 25, r1 + 1, Direction.WEST);
			k.beasts(u0 + 20, r0 + 4);
		} else {
			// the south-gate post: an escorts' stable and pen, a muster stand with a flag, the board of promise-flags
			hall(k, u0 + 2, v0 + 2, u0 + 10, v0 + 14, 5, Direction.EAST, false);
			pen(k, u0 + 14, v0 + 2, u0 + 25, v0 + 14, Direction.WEST);
			k.beasts(u0 + 20, v0 + 8);
			int sv = v0 + 19, su = u0 + 12, y = k.y(su, sv);
			fill(k, su - 6, y, sv - 1, su + 6, y, sv + 1, st(Blocks.STONE_BRICKS));
			for (int du = -1; du <= 1; du++) put(k, su + du, y, sv + 2, Blueprint.stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
			for (int yy = y + 1; yy <= y + 6; yy++) put(k, su, yy, sv, st(Blocks.SPRUCE_FENCE));
			k.banner(su, y + 6, sv + 1, Direction.SOUTH);
			int bv = v0 + 25;
			for (int u = su - 6; u <= su + 6; u++) for (int yy = k.y(u, bv); yy <= k.y(u, bv) + 2; yy++) put(k, u, yy, bv, st(Blocks.DARK_OAK_PLANKS));
			for (int u = su - 5; u <= su + 5; u += 2) k.banner(u, k.y(u, bv) + 2, bv - 1, Direction.NORTH);
		}
	}

	/** Rao (56), the salt-road station: a plain gate with a watch tower beside it, the salt warehouse, the pay chest, a stable yard, the caravan yard. */
	private static void station(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		// one level for the whole station: a step between its bands would put the axis stairs under the rear hall's porch
		k.levelGround();
		k.wall(false, true);
		k.gate(EstateKit.GATE_OPEN);
		// the watch tower beside the gate, three floors
		k.at(ax + 11, n.gate0 + 3).pagoda(0, 0, 0, 3, 3);
		int tu = ax + 11, tv = n.gate0 + 3, ty = k.y(tu, tv);
		EstateWater.light(k, tu - 2, ty + 1, tv - 2, tu + 2, ty + 14, tv + 2);   // a pagoda lights nothing of its own
		// the salt warehouse: barrels along its walls, a cone of white calcite under its roof (the house's motif)
		int w0 = ax - 13, w1 = ax + 11, wv0 = n.mid0 + 5, wv1 = n.mid0 + 13;
		hall(k, w0, wv0, w1, wv1, 6, Direction.SOUTH, false);
		int fy = k.floorY(ax, wv0 + 2), cu = (w0 + w1) / 2, cv = wv0 + 3;
		for (int v = wv0 + 1; v <= wv1 - 2; v++) for (int u : new int[]{w0 + 1, w1 - 1}) { put(k, u, fy, v, st(Blocks.BARREL)); put(k, u, fy + 1, v, st(Blocks.BARREL)); }
		for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
			double d = Math.sqrt(du * du + dv * dv);
			for (int h = 0; h < 3; h++) if (d <= 2.3 - h * 0.9) put(k, cu + du, fy + h, cv + dv, st(Blocks.CALCITE));
		}
		// the caravan forms in the yard before it
		k.court(w0, wv1 + 3, w1 + 2, n.mid1, EstateKit.YARD);
		k.place("caravan", "The caravan yard", w0, wv1 + 3, w1 + 2, n.mid1);
		k.hook("caravan", ax + 7, k.y(ax + 7, wv1 + 6), wv1 + 6);
		// the pay office: the Station-Master's desk, the pay chest and fifteen blank signs for the fifteen lost guards
		int p0 = ax + 16, p1 = ax + 22, pv0 = n.mid0 + 9, pv1 = n.mid0 + 17, pm = (pv0 + pv1) / 2;
		hall(k, p0, pv0, p1, pv1, 5, Direction.WEST, false);
		k.desk("office", p0 + 3, pm, Direction.EAST);
		int py = k.floorY(p0 + 3, pm);
		k.chest(p1 - 1, py, pv1 - 1);
		for (int u = p0 + 1; u <= p1 - 1; u++) for (int h = 1; h <= 3; h++) put(k, u, py + h, pv0 + 1, wallSign(Direction.SOUTH));
		k.place("pay_chest", "The pay chest", p0, pv0, p1, pv1);
		k.hook("fifteen", p1 - 1, py, pv1 - 2);
		// the stable yard inside the gate
		pen(k, n.t + 2, n.gate0 + 3, ax - 8, n.gate1 - 1, Direction.EAST);
		k.beasts(n.t + 9, n.gate0 + 6);
		lamp(k, ax - 3, n.mid0 + 1); lamp(k, ax + 3, n.mid0 + 1);
		k.quarters(EstateKit.BOTH);
	}

	/** Murong's nine flag poles along the ridge of the gatehouse roof: six new in the house's dye, three old, the third old one bare. */
	private static void nineFlags(EstateKit k) {
		int c = k.N - k.bands.t, hg = k.ground.hg;
		DyeColor[] old = {DyeColor.LIGHT_GRAY, DyeColor.GRAY};
		int o = 0;
		for (int i = 0; i < 9; i++) {
			int u = k.axis - 12 + 3 * i;
			int[] p = k.plan(u, c);
			int top = k.b.topY(p[0], p[1], hg + 60, hg);
			boolean isOld = i == 2 || i == 4 || i == 6;
			BlockState pole = st(isOld ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.SPRUCE_FENCE);
			for (int y = top + 1; y <= top + 5; y++) put(k, u, y, c, pole);
			if (!isOld) k.banner(u, top + 5, c + 1, Direction.SOUTH);
			else if (o < old.length) banner(k, u, top + 5, c + 1, Direction.SOUTH, old[o++]);
			else {
				// pole 7, the third old one, is bare: "Find out what happened to one of the three old flags"
				k.place("old_flag", "The bare flag pole", u - 1, c - 3, u + 1, c + 3);
				k.hook("old_flag", u, top + 1, c);
			}
		}
	}

	/* ================================================================== the mountain stronghold */

	/** The mountain stronghold: Dugu at 140 (three terraces, closed), Tie at 90 (two terraces, open, the quarry fort). */
	static void stronghold(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = k.N - 1 - n.t;
		// the terraces rise from the gate band, each up to 8 above the last (the stronghold's clamp)
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		if (k.N > 100) {
			k.flat(lo, n.mid0, hi, n.mid1, 4);
			k.flat(lo, n.back0, hi, n.rear1, 8);
		} else k.flat(lo, n.back0, hi, n.mid1, 5);
		k.levelGround();
		k.wall(true, true);
		k.gate(EstateKit.GATE_OPEN);   // by openness: Dugu's shut with a wicket, Tie's open
		k.wardens();
		if (k.N > 100) dugu(k); else tie(k);
		k.quarters(EstateKit.BOTH);
	}

	/**
	 * Dugu (140): the duel ground on the first terrace, the only ground a stranger stands on; on the higher of the other
	 * two, the slate wall of duels, the swept court before it, the head's cell beside it and the keep; on the lower, the
	 * training yard, bare stone and racks. Nothing ornamental.
	 */
	private static void dugu(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		boolean rearTop = k.y(ax, n.rear0 + 10) >= k.y(ax, n.mid0 + 30);
		int a = rearTop ? n.back0 : n.mid0, ya = rearTop ? n.mid0 : n.back0, yz = rearTop ? n.mid1 : n.rear1;
		// the duel ground, swept smooth stone, 15 by 15, beside the approach
		int du0 = ax + 33, dv0 = n.gate0;
		retop(k, du0, dv0, du0 + 14, dv0 + 14, st(Blocks.SMOOTH_STONE));
		k.place("duel_ground", "The duel ground", du0, dv0, du0 + 14, dv0 + 14);
		k.hook("duel", du0 + 7, k.y(du0 + 7, dv0 + 7), dv0 + 7);
		// the summit: the slate wall of duels, 40 long and 6 high, facing the court; one entry in another hand
		int s0 = a + 2, wv = a + 4;
		k.signature(ax - 22, s0, () -> {
			int y = k.y(ax, wv + 1);
			for (int u = ax - 20; u <= ax + 19; u++) {
				for (int h = 0; h < 6; h++) {
					put(k, u, y + h, wv, st(Blocks.DEEPSLATE_TILES));
					boolean entry = Math.floorMod(u - ax, 4) != 0;
					put(k, u, y + h, wv + 1, !entry ? st(Blocks.CHISELED_DEEPSLATE) : st(h % 2 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_BLACKSTONE));
				}
				put(k, u, y + 6, wv, st(Blocks.DEEPSLATE_TILE_SLAB));
				put(k, u, y + 6, wv + 1, st(Blocks.DEEPSLATE_TILE_SLAB));
			}
			put(k, ax - 6, y + 2, wv + 1, st(Blocks.CALCITE));
			retop(k, ax - 22, wv + 2, ax + 21, wv + 16, st(Blocks.SMOOTH_STONE));
			k.place("slate_wall", "The slate wall of duels", ax - 20, wv, ax + 19, wv + 4);
			k.place("first_loss", "The first loss", ax - 7, wv + 1, ax - 5, wv + 4);
			k.hook("slate_wall", ax, y, wv + 4);
			k.hook("first_loss", ax - 6, y, wv + 3);
		});
		// the head's cell beside the wall
		int c0 = ax + 24, c1 = ax + 34;
		hall(k, c0, wv, c1, wv + 8, 5, Direction.WEST, false);
		k.chamber(k.roles[EstateKit.HEAD], c0 + 2, wv + 2, Direction.EAST);
		// the keep: the heir's and the steward's chambers, the household's chest
		int kv0 = a + 24, kv1 = a + 38;
		hall(k, ax - 12, kv0, ax + 12, kv1, 7, Direction.SOUTH, true);
		chambers(k, ax - 11, ax + 9, kv0 + 1);
		k.chest(ax, k.floorY(ax, kv0 + 1), kv0 + 1);
		// the training yard: bare stone, racks of plain blocks along its sides, stone posts to strike
		retop(k, ax - 33, ya + 4, ax + 33, yz - 4, st(Blocks.SMOOTH_STONE));
		for (int v = ya + 6; v <= yz - 6; v += 4) for (int u : new int[]{ax - 31, ax + 31}) {
			int y = k.y(u, v);
			if (!open(k, u, v)) continue;
			put(k, u, y, v, st(Blocks.STONE_BRICK_WALL));
			put(k, u, y + 1, v, st(Blocks.SMOOTH_STONE_SLAB));
		}
		for (int v : new int[]{ya + 14, yz - 14}) for (int u : new int[]{ax - 19, ax - 11, ax + 11, ax + 19}) {
			if (!open(k, u, v)) continue;
			int y = k.y(u, v);
			put(k, u, y, v, st(Blocks.COBBLESTONE_WALL));
			put(k, u, y + 1, v, st(Blocks.COBBLESTONE_WALL));
		}
		lamp(k, ax - 4, n.gate0 + 14); lamp(k, ax + 4, n.gate0 + 14);
	}

	/**
	 * Tie (90), the quarry fort: the lifting yard of graded stones on the upper terrace (the Master of Stones at its desk),
	 * the dining hall for forty, the bath (a roofed basin, the only drawn water), and at the back the quarry gate, an inner
	 * gate onto the cut-stone yard, with the block for Carry the Stone on its pallet and a niche for one page.
	 */
	private static void tie(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		// the lifting yard: rows of stones of one, two and three cubes, in order
		int s0 = n.mid0 + 4, su = n.t + 2;
		k.signature(su, s0, () -> {
			k.court(su, s0, su + 27, s0 + 27, EstateKit.YARD);
			Block[] stone = {Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.GRANITE};
			for (int r = 0; r < 4; r++) for (int t = 0; t < 3; t++) {
				int v = s0 + 3 + 6 * r, u = su + 2 + 9 * t;
				for (int z = 0; z < 3; z++) {
					int size = z + 1, uu = u + (z == 0 ? 0 : z == 1 ? 2 : 5), y = k.y(uu, v);
					fill(k, uu, y, v, uu + size - 1, y + size - 1, v + size - 1, st(stone[z]));
				}
			}
		});
		k.desk("office", su + 14, s0 + 27, Direction.NORTH);   // the Master of Stones
		// the dining hall for forty: four long tables, forty seats
		int d0 = ax - 8, d1 = ax + 8, dv0 = n.mid0 + 14, dv1 = n.mid0 + 26;
		hall(k, d0, dv0, d1, dv1, 6, Direction.SOUTH, false);
		int fy = k.floorY(ax, dv0 + 4);
		for (int tb = 0; tb < 4; tb++) {
			int tu = d0 + 2 + 4 * tb;
			for (int v = dv0 + 3; v <= dv0 + 7; v++) {
				put(k, tu, fy, v, Furnish.slab(Blocks.SPRUCE_SLAB, true));
				put(k, tu - 1, fy, v, Blueprint.stair(Blocks.SPRUCE_STAIRS, Direction.WEST));
				put(k, tu + 1, fy, v, Blueprint.stair(Blocks.SPRUCE_STAIRS, Direction.EAST));
			}
		}
		// the bath: a closed basin of 5 by 7 under a roof on four pillars
		int bu0 = ax + 17, bu1 = ax + 21, bv0 = n.mid0 + 4, bv1 = n.mid0 + 10;
		k.water(bu0, bv0, bu1, bv1, false);
		pavilion(k, bu0 - 2, bv0 - 2, bu1 + 2, bv1 + 2, k.y(bu0 - 2, bv0 - 2));
		// the quarry yard behind an inner wall at the back, its gate, the pallet and the block, the page's niche
		int q0 = ax + 13, qv = n.back1, qy = k.y(q0 + 8, qv - 3);
		retop(k, q0 + 1, n.t, k.N - 1 - n.t, qv - 1, st(Blocks.STONE));
		int g = q0 + 7;
		for (int u = q0; u <= k.N - 1 - n.t; u++) if (Math.abs(u - g) > 1) innerWall(k, u, qv);
		for (int v = n.t; v < qv; v++) innerWall(k, q0, v);
		int gy = k.y(g, qv);
		for (int yy = gy; yy <= gy + 3; yy++) { put(k, g - 2, yy, qv, st(Blocks.POLISHED_BLACKSTONE)); put(k, g + 2, yy, qv, st(Blocks.POLISHED_BLACKSTONE)); }
		for (int u = g - 2; u <= g + 2; u++) put(k, u, gy + 4, qv, st(Blocks.POLISHED_BLACKSTONE_BRICKS));
		for (int u = q0 + 1; u <= k.N - 1 - n.t - 2; u++) {   // clear of the corner tower
			int y = k.y(u, n.t);
			int h = 2 + Math.floorMod(u * 7, 3);
			for (int yy = y; yy < y + h; yy++) put(k, u, yy, n.t, st(Math.floorMod(u + yy, 5) == 0 ? Blocks.ANDESITE : Blocks.STONE));
			if (Math.floorMod(u, 3) == 0) put(k, u, y, n.t + 1, st(Blocks.STONE));
		}
		int nu = q0 + 20;
		put(k, nu, k.y(nu, n.t) + 1, n.t, st(Blocks.CHISELED_BOOKSHELF));
		put(k, nu, k.y(nu, n.t + 1), n.t + 1, Blueprint.AIR);
		int pu = g + 4, pv = qv - 3;
		put(k, pu, qy, pv, st(Blocks.SPRUCE_PLANKS));
		put(k, pu, qy + 1, pv, st(Blocks.POLISHED_ANDESITE));
		k.place("quarry_block", "The quarry block", pu - 2, pv - 2, pu + 2, pv + 2);
		k.hook("quarry_gate", g, gy, qv + 1);
		k.hook("stone", pu, qy, pv + 1);
		k.hook("page", nu, k.y(nu, n.t + 1), n.t + 1);
		k.desk("office", g - 4, qv + 2, Direction.NORTH);   // the Quarry-Steward
		lamp(k, ax - 4, n.gate0 + 4); lamp(k, ax + 4, n.gate0 + 4);
	}

	/* ================================================================== the stone fort */

	/**
	 * Hou (90), the stone fort holding the memorial: the lamp court of 400 candles in the middle ("Count them again"),
	 * the tomb hall with the ledger of the dead on the upper terrace beside the head's hall, the hospital ward in the right
	 * flank (beds that are not the household's), the herb shelf for the lamps.
	 */
	static void stoneFort(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, 35, hi, hi, 0);       // the lower terrace: the lamp court, the ward, the gate
		k.flat(lo, lo, hi, 34, 4);       // the upper: the tomb hall and the quarters, a dorm's doorway clear of the edge
		k.levelGround();
		k.wall(true, true);
		k.gate(EstateKit.GATE_GUARDED);
		k.wardens();
		// the lamp court: 43 by 40, a 20 by 20 grid of lit candles on stone-brick posts at a 2 block pitch, either side of
		// a lane five wide on the axis (where the stairs come down from the upper terrace)
		int c0 = ax - 21, c1 = ax + 21, cv0 = 37;
		k.signature(ax - 14, cv0 + 6, () -> {
			k.court(c0, cv0, c1, cv0 + 39, EstateKit.COURT);
			BlockState candle = st(Blocks.CANDLE).setValue(CandleBlock.LIT, true);
			for (int i = 0; i < 20; i++) for (int j = 0; j < 20; j++) {
				int u = i < 10 ? ax - 3 - 2 * i : ax + 3 + 2 * (i - 10), v = cv0 + 1 + 2 * j, y = k.y(u, v);
				if (!open(k, u, v)) continue;
				put(k, u, y, v, st(Blocks.STONE_BRICKS));
				put(k, u, y + 1, v, candle);
			}
			k.place("lamp_court", "The lamp court", c0, cv0, c1, cv0 + 39);
			k.hook("lamps", ax, k.y(ax, cv0 + 20), cv0 + 20);
		});
		// the tomb hall: an altar with a candle on a cracked brick (the house's motif), the ledger of the dead on its lectern
		int t0 = n.t + 4, t1 = t0 + 18, tv0 = n.t + 6, tv1 = tv0 + 14, tm = (t0 + t1) / 2;
		hall(k, t0, tv0, t1, tv1, 7, Direction.SOUTH, true);
		int fy = k.floorY(tm, tv0 + 1);
		for (int du = -1; du <= 1; du++) {
			put(k, tm + du, fy, tv0 + 1, st(du == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS));
			put(k, tm + du, fy + 1, tv0 + 1, st(Blocks.CANDLE).setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, du == 0 ? 1 : 3));
		}
		k.desk("office", tm, tv0 + 5, Direction.NORTH);   // the Mourner-in-Chief at the ledger
		k.chest(t0 + 1, fy, tv0 + 1);
		k.place("ledger_of_the_dead", "The ledger of the dead", t0, tv0, t1, tv1);
		k.hook("ledger_page", tm - 2, fy, tv0 + 4);
		k.hook("extra_name", tm + 2, fy, tv0 + 4);
		// the hospital ward: ten beds that are not household beds, the Head Healer's desk, the herb shelf for the lamps
		int w0 = hi - 17, w1 = hi - 5, wv0 = cv0 + 4, wv1 = cv0 + 32, wm = (wv0 + wv1) / 2;
		hall(k, w0, wv0, w1, wv1, 6, Direction.WEST, true);
		int wy = k.floorY(w1 - 1, wm);
		for (int v = wv0 + 2; v <= wv1 - 2; v += 2) {
			if (Math.abs(v - wm) <= 3) continue;
			int[] p = k.plan(w1 - 1, v);
			k.b.bed(p[0], wy, p[1], k.F.dir(Direction.WEST), DyeColor.WHITE);
		}
		k.desk("office", w0 + 6, wm, Direction.EAST);     // the Head Healer
		Block[] herbs = {Blocks.POTTED_FERN, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_LILY_OF_THE_VALLEY};
		for (int u = w0 + 1; u <= w0 + 7; u++) {
			put(k, u, wy, wv0 + 1, st(Blocks.BARREL));
			put(k, u, wy + 1, wv0 + 1, st(herbs[Math.floorMod(u, herbs.length)]));
		}
		// the herbs' hook on the back wall walk, facing Poison Valley
		k.hook("herbs", ax, k.y(ax, 1) + k.wallH() + 1, 1);
		lamp(k, ax - 4, cv0 - 2); lamp(k, ax + 4, cv0 - 2);
		lamp(k, ax - 4, k.N - n.t - 10); lamp(k, ax + 4, k.N - n.t - 10);
		k.quarters(EstateKit.BOTH);
	}

	/* ================================================================== the fortress */

	/**
	 * Jin (90): the high wall and the world gate, the banner wall on the gate's face; the armoury and the hall of the
	 * day-book either side of the parade ground; barracks in both flanks; the lord's hall in the rear with the sealed order.
	 */
	static void fortress(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		bands(k, 0, 0, 0);
		k.levelGround();
		k.wall(true, true);
		k.gate(EstateKit.GATE_GREAT);
		// the banner wall: a column of five banners in the house's dye on the gatehouse's outer face, raised every dawn
		int c = k.N - n.t, hg = k.ground.hg, fv = c + k.gateDeep + 1;
		for (int i = 0; i < 5; i++) k.banner(ax, hg + 10 + 2 * i, fv, Direction.SOUTH);
		k.place("banner_wall", "The banner wall", ax - 3, c - k.gateDeep, ax + 3, fv);
		k.hook("banner", ax, hg, c - k.gateDeep - 2);
		k.wardens();
		// the parade ground, the armoury west of it, the day-book's hall east
		k.court(ax - 7, n.mid0 + 2, ax + 7, n.mid1 - 2, EstateKit.COURT);
		int a0 = ax - 21, a1 = ax - 9, av0 = n.mid0 + 6, av1 = n.mid0 + 18, am = (av0 + av1) / 2;
		hall(k, a0, av0, a1, av1, 6, Direction.EAST, false);
		int fy = k.floorY(a0 + 1, am);
		for (int v = av0 + 2; v <= av1 - 2; v += 2) { put(k, a0 + 1, fy, v, st(Blocks.SPRUCE_FENCE)); put(k, a0 + 1, fy + 1, v, st(Blocks.IRON_BARS)); }
		for (int u = a0 + 3; u <= a1 - 3; u++) put(k, u, fy, av0 + 1, st(Blocks.BARREL));
		k.chest(a1 - 1, fy, av0 + 1);
		k.place("armoury", "The armoury", a0, av0, a1, av1);
		hall(k, ax + 9, av0, ax + 21, av1, 6, Direction.WEST, false);
		k.desk("office", ax + 13, av0 + 4, Direction.NORTH);   // the Marshal of the March
		k.desk("office", ax + 17, av0 + 4, Direction.NORTH);   // the Keeper of the Day-book
		k.place("day_book", "The day-book", ax + 9, av0, ax + 21, av1);
		for (int v : new int[]{n.mid0 + 1, n.gate0 + 3}) { lamp(k, ax - 9, v); lamp(k, ax + 9, v); }
		k.quarters(EstateKit.BOTH);
		// the lord's hall is the head's hall: the sealed order on a lectern in its middle
		BlueprintStyle.Building lord = k.headHall;
		if (lord != null) {
			int[] r = local(k, lord);
			int mu = (r[0] + r[2]) / 2, mv = (r[1] + r[3]) / 2, ly = lord.y + 1;
			put(k, mu, ly, mv, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
			k.place("sealed_order", "The sealed order", r[0], r[1], r[2], r[3]);
			k.hook("sealed_order", mu, ly, mv + 1);
		}
		// the wall walk is held: a hook on the west wall's walk
		k.hook("hold_wall", 1, k.y(1, ax) + k.wallH() + 1, ax);
	}

	/* ================================================================== helpers (shared with EstateCourt) */

	/** The gate band, the middle and the back with the rear, as three flats across the inside, each with its lift. */
	static void bands(EstateKit k, int rear, int mid, int gate) {
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.rear1, rear);
		k.flat(lo, n.mid0, hi, n.mid1, mid);
		k.flat(lo, n.gate0, hi, n.gate1, gate);
	}

	static void put(EstateKit k, int u, int y, int v, BlockState s) { k.F.set(u, y, v, s); }

	static void fill(EstateKit k, int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) { k.F.fill(u0, y0, v0, u1, y1, v1, s); }

	/** Is a local cell open ground inside (not the ring, the forecourt, stairs or water)? */
	static boolean open(EstateKit k, int u, int v) {
		int[] p = k.plan(u, v);
		return k.ground.useAt(p[0], p[1]) == EstateGround.INSIDE;
	}

	/** A new surface over the open ground inside a rectangle. */
	static void retop(EstateKit k, int u0, int v0, int u1, int v1, BlockState top) {
		for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) if (open(k, u, v)) k.F.retop(u, v, top);
	}

	/** A hall the kit draws, its drawing named for the audit's lines. */
	static void hall(EstateKit k, int u0, int v0, int u1, int v1, int h, Direction door, boolean grand) { hall(k, u0, v0, u1, v1, h, door, grand, 1, null); }

	static void hall(EstateKit k, int u0, int v0, int u1, int v1, int h, Direction door, boolean grand, int floors, Pal look) {
		String drew = k.b.drawing;
		k.b.drawing = "estate " + k.e.archetype;
		k.hall(u0, v0, u1, v1, h, door, grand, floors, look);
		k.b.drawing = drew;
	}

	/** The office holders' desks in a row across (u centred on mid), each with its lectern towards facing. */
	static void desks(EstateKit k, int mid, int v, Direction facing) {
		int n = k.e.offices;
		for (int i = 0; i < n; i++) k.desk("office", mid - 2 * (n - 1) + 4 * i, v, facing);
	}

	/** Chambers along a hall's back wall (beds running south from row v) for the heir and the steward, one at each end. */
	static void chambers(EstateKit k, int uWest, int uEast, int v) {
		String[] r = k.roles;
		for (int i = 0; i < k.e.heirs; i++) k.chamber(r[EstateKit.HEIR], uWest + 3 * i, v, Direction.SOUTH);
		for (int i = 0; i < k.e.stewards; i++) k.chamber(r[EstateKit.STEWARD], uEast - 3 * i, v, Direction.SOUTH);
	}

	/** A store hall's goods: barrels along its back wall and the household's chest (extra "chest:family"). */
	static void store(EstateKit k, int u0, int v0, int u1, int v1) {
		int fy = k.floorY((u0 + u1) / 2, v0 + 1), mu = (u0 + u1) / 2;
		for (int u = u0 + 1; u <= u1 - 1; u++) if (Math.abs(u - mu) > 1) { put(k, u, fy, v0 + 1, st(Blocks.BARREL)); put(k, u, fy + 1, v0 + 1, st(Blocks.BARREL)); }
		k.chest(mu, fy, v0 + 1);
	}

	/** A long stable (u0 to u1, its doorway east) with stalls of hay and troughs, and a paddock beside it with horses every so many blocks. */
	static void stables(EstateKit k, int u0, int u1, int v0, int v1, int p0, int p1, int every) {
		if ((v1 - v0) % 2 != 0) v1--;
		hall(k, u0, v0, u1, v1, 5, Direction.EAST, false);
		int fy = k.floorY(u0 + 1, v0 + 2), mv = (v0 + v1) / 2;
		for (int v = v0 + 2; v <= v1 - 3; v += 4) {
			if (Math.abs(v - mv) <= 3) continue;
			put(k, u0 + 1, fy, v, st(Blocks.HAY_BLOCK));
			put(k, u0 + 1, fy, v + 1, st(Blocks.CAULDRON));
		}
		pen(k, p0, v0, p1, v1, Direction.WEST);
		for (int v = v0 + every / 2; v < v1; v += every) k.beasts((p0 + p1) / 2, v);
		for (int v = v0 + 3; v <= v1 - 3; v += every) { int y = k.y(p1 - 1, v); put(k, p1 - 1, y, v, st(Blocks.HAY_BLOCK)); put(k, p1 - 1, y, v + 1, st(Blocks.CAULDRON)); }
	}

	/** A fence round a rectangle at the ground's own height, a fence gate in the middle of one side. */
	static void pen(EstateKit k, int u0, int v0, int u1, int v1, Direction gateSide) {
		BlockState fence = st(Blocks.SPRUCE_FENCE);
		BlockState gate = Furnish.facing(Blocks.SPRUCE_FENCE_GATE, gateSide.getAxis() == Direction.Axis.Z ? Direction.NORTH : Direction.EAST);
		int gu = (u0 + u1) / 2, gv = (v0 + v1) / 2;
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			if (u != u0 && u != u1 && v != v0 && v != v1) continue;
			if (!open(k, u, v)) continue;
			boolean g = switch (gateSide) { case NORTH -> v == v0 && u == gu; case SOUTH -> v == v1 && u == gu; case WEST -> u == u0 && v == gv; default -> u == u1 && v == gv; };
			put(k, u, k.y(u, v), v, g ? gate : fence);
		}
	}

	/** A wagon three wide and five long from (u, v) towards the gate: log wheels, a plank bed, a load of barrels, or hay. */
	static void wagon(EstateKit k, int u, int v, boolean hay) {
		int y = k.y(u + 1, v + 2);
		BlockState wheel = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		for (int dv : new int[]{1, 3}) { put(k, u, y, v + dv, wheel); put(k, u + 2, y, v + dv, wheel); }
		fill(k, u, y + 1, v, u + 2, y + 1, v + 4, st(Blocks.SPRUCE_PLANKS));
		put(k, u + 1, y, v - 1, st(Blocks.SPRUCE_FENCE));
		for (int dv = 1; dv <= 3; dv++) for (int du = 0; du <= 2; du += 2) put(k, u + du, y + 2, v + dv, st(hay ? Blocks.HAY_BLOCK : Blocks.BARREL));
		put(k, u + 1, y + 2, v + 2, st(hay ? Blocks.HAY_BLOCK : Blocks.BARREL));
	}

	/** A lantern on a post on open ground (none on stairs, water or the ring). */
	static void lamp(EstateKit k, int u, int v) { if (open(k, u, v)) k.lamp(u, v); }

	/** A wall banner in a colour of its own (an old flag, a standard), never on a closed estate (the kit's rule for banners). */
	static void banner(EstateKit k, int u, int y, int v, Direction d, DyeColor dye) {
		if ("closed".equals(k.e.openness)) return;
		put(k, u, y, v, Furnish.facing(Blocks.WALL_BANNER.pick(dye), d));
	}

	/** A blank dark oak sign on a wall, facing d. */
	static BlockState wallSign(Direction d) { return Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, d); }

	/** One cell of an inner wall (not the outer ring): three high in the outer wall's face, capped. */
	static void innerWall(EstateKit k, int u, int v) {
		int y = k.y(u, v);
		for (int yy = y; yy < y + 3; yy++) put(k, u, yy, v, k.wallPal.wall());
		put(k, u, y + 3, v, st(k.wallPal.rslab()));
	}

	/** An open roof on four pillars over a rectangle (its corners), eaves two out: the bath's roof. */
	static void pavilion(EstateKit k, int u0, int v0, int u1, int v1, int y) {
		for (int[] c : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}}) for (int yy = y; yy <= y + 3; yy++) put(k, c[0], yy, c[1], k.pal.pillar());
		for (int u = u0; u <= u1; u++) { put(k, u, y + 4, v0, k.pal.beam()); put(k, u, y + 4, v1, k.pal.beam()); }
		for (int v = v0; v <= v1; v++) { put(k, u0, y + 4, v, k.pal.beam()); put(k, u1, y + 4, v, k.pal.beam()); }
		int[] a = k.plan(u0 - 2, v0 - 2), b = k.plan(u1 + 2, v1 + 2);
		k.b.roof(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1]), y + 5, k.pal, -1);
	}

	/** A building's box in the estate's local cells: {u0, v0, u1, v1}. */
	static int[] local(EstateKit k, BlueprintStyle.Building bd) {
		int ua = k.ground.lu(bd.ax, bd.az), va = k.ground.lv(bd.ax, bd.az), ub = k.ground.lu(bd.bx, bd.bz), vb = k.ground.lv(bd.bx, bd.bz);
		return new int[]{Math.min(ua, ub), Math.min(va, vb), Math.max(ua, ub), Math.max(va, vb)};
	}
}
