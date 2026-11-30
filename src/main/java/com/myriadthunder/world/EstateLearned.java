package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static com.myriadthunder.world.Blueprint.st;

/**
 * 2.5.1.6: the estates drawn as the courthouse (Lei, and Cui in its censorate form), the theatre (Yue), the library (Wei)
 * and the observatory (Zeng), all at 90 (design sections 5.4.8, 5.4.9, 5.4.14 and 5.4.15, with the lore's named pieces
 * and quest hooks, lore 5.3.8, 5.3.9, 5.3.15 and 5.3.16). Each drawer declares its flats, levels the ground once, has the
 * kit draw the wall ring, the gate and the wardens' lodge, draws its own halls and pieces in the estate's local cells (u
 * east, v from the back to the gate side), and leaves the household's beds and posts to the kit: desks for office holders,
 * the rear hall and the dorm halls for everyone else. The rear band's middle and its two outer columns are kept clear for
 * the kit's rear hall and its first row of dorm halls, which hold every household these drawers draw.
 *
 * Named roofs (graft G2): Cui's three court halls are tiled in deepslate, and Wei's pagoda is white. Every other roof is
 * the house's plain look. The helpers at the foot of the file are shared with EstateLand.
 */
final class EstateLearned {
	private EstateLearned() {}

	/* ================================================================== the courthouse */

	/**
	 * Lei and Cui (90): three halls round a bare court of smooth stone in the middle band (the north hall, and a hall either
	 * side), the head's hall and the dorm halls behind, the kitchen and the store in the back band. Lei's court holds the
	 * copper rod, Cui's a single stone bench, and only Cui's halls are tiled black.
	 */
	static void courthouse(EstateKit k) {
		if (k.N != 89) { plain(k); return; }
		boolean cui = "cui".equals(k.e.seat);
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		twoFlats(k);
		k.levelGround();
		k.wall(false, !"open".equals(k.e.openness));
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		Pal look = cui ? k.roofed("deepslate") : null;
		// the court, and the halls round it: the north hall across the axis, the west and east halls facing in
		int n0 = 31, n1 = 57, nv0 = n.mid0 + 1, nv1 = n.mid0 + 11;
		int w0 = 20, w1 = 28, e0 = 60, e1 = 68, sv0 = n.mid0 + 16, sv1 = n.mid0 + 30, sm = (sv0 + sv1) / 2;
		retop(k, n0 - 1, nv1 + 2, n1 + 1, n.mid1 - 2, st(Blocks.SMOOTH_STONE));
		hall(k, "court hall", n0, nv0, n1, nv1, 6, Direction.SOUTH, true, 1, look);
		hall(k, "court hall", w0, sv0, w1, sv1, 5, Direction.EAST, false, 1, look);
		hall(k, "court hall", e0, sv0, e1, sv1, 5, Direction.WEST, false, 1, look);
		int ny = k.floorY(ax, nv0 + 3), wy = k.floorY(w0 + 3, sm), ey = k.floorY(e0 + 3, sm);
		int cv = (nv1 + 2 + n.mid1 - 2 + 1) / 2;   // the court's middle row
		if (cui) {
			// the censors' hall: desks in pairs, each member set across from the one who inspects them; the Chief Censor's first
			int[] pu = {34, 38, 49, 53};
			for (int row : new int[]{nv0 + 4, nv0 + 7}) for (int u : pu) {
				put(k, u, ny, row, Furnish.facing(Blocks.LECTERN, Direction.WEST));
				put(k, u + 1, ny, row, Furnish.facing(Blocks.LECTERN, Direction.EAST));
			}
			desks(k, new int[][]{{pu[0] - 1, nv0 + 4}}, Direction.EAST, 0);
			// the letter room (west): the Reader of Letters at a desk before the letter cases
			for (int v = sv0 + 1; v <= sv1 - 1; v++) if (Math.abs(v - sm) > 1) shelf(k, w0 + 1, wy, v, Direction.EAST, 2);
			desks(k, new int[][]{{w0 + 4, sm}}, Direction.WEST, 1);
			k.place("letters", "The letter room", w0, sv0, w1, sv1);
			k.hook("letters", w0 + 5, wy, sv1 - 3);
			// the holding room (east): bars across its way in
			for (int o = -1; o <= 1; o++) for (int y = ey; y <= ey + 2; y++) put(k, e0, y, sm + o, st(Blocks.IRON_BARS));
			k.place("holding", "The holding room", e0, sv0, e1, sv1);
			k.hook("arrest", e0 + 4, ey, sm);
			// the signature: a single stone bench in the middle of the bare court, facing the gate
			int bv = cv;
			k.signature(ax - 14, bv - 14, () -> {
				int y = k.y(ax, bv);
				for (int o = -1; o <= 1; o++) put(k, ax + o, y, bv, Blueprint.stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
				k.place("bench", "The stone bench", ax - 3, bv - 2, ax + 3, bv + 2);
			});
		} else {
			// the hall of ledgers (north): chiseled shelves round its walls, the Chief Notary's sealing desk on the axis
			for (int u = n0 + 1; u <= n1 - 1; u++) shelf(k, u, ny, nv0 + 1, Direction.SOUTH, 3);
			for (int v = nv0 + 2; v <= nv1 - 3; v++) { shelf(k, n0 + 1, ny, v, Direction.EAST, 3); shelf(k, n1 - 1, ny, v, Direction.WEST, 3); }
			for (int u = n0 + 4; u <= n1 - 4; u++) if (Math.abs(u - ax) > 3 && (u - n0) % 4 != 3) shelf(k, u, ny, nv0 + 4, Direction.SOUTH, 2);
			desks(k, new int[][]{{ax, nv1 - 3}}, Direction.NORTH, 0);
			put(k, ax - 1, ny, nv1 - 4, st(Blocks.CANDLE));
			k.place("ledgers", "The hall of ledgers", n0, nv0, n1, nv1);
			k.hook("missing_clause", n0 + 5, ny, nv0 + 6);
			// the oath hall (west): the witnessing stone, a lodestone on a polished andesite plinth on a low dais
			int su = w0 + 2;
			for (int dv = -1; dv <= 1; dv++) for (int du = -1; du <= 1; du++) if (du != 0 || dv != 0) put(k, su + du, wy, sm + dv, Furnish.slab(Blocks.SMOOTH_STONE_SLAB, false));
			put(k, su, wy, sm, st(Blocks.POLISHED_ANDESITE));
			put(k, su, wy + 1, sm, st(Blocks.LODESTONE));
			k.place("witness_stone", "The witnessing stone", w0, sm - 4, w1, sm + 4);
			k.hook("witness", su + 3, wy, sm);
			// the notaries' office (east): the sealed letter case on its back wall, clerks' lecterns either side
			k.chest(e1 - 1, ey, sm);
			put(k, e1 - 1, ey, sm - 1, st(Blocks.DARK_OAK_PLANKS));
			put(k, e1 - 1, ey, sm + 1, st(Blocks.DARK_OAK_PLANKS));
			for (int v : new int[]{sv0 + 2, sv1 - 2}) put(k, e0 + 3, ey, v, Furnish.facing(Blocks.LECTERN, Direction.WEST));
			k.place("letter", "The sealed letter case", e0 + 2, sm - 3, e1, sm + 3);
			k.hook("letter", e1 - 3, ey, sm);
			// the signature: the copper rod in the middle of the court, the Keeper of the Rod at his desk beside it
			int rv = cv;
			k.signature(ax - 14, rv - 14, () -> {
				int y = k.y(ax, rv);
				for (int dv = -1; dv <= 1; dv++) for (int du = -1; du <= 1; du++) put(k, ax + du, y, rv + dv, st(Blocks.POLISHED_ANDESITE));
				for (int yy = y + 1; yy <= y + 8; yy++) put(k, ax, yy, rv, st(wax(Blocks.CUT_COPPER)));
				put(k, ax, y + 9, rv, st(wax(Blocks.LIGHTNING_ROD)));
				k.place("rod", "The copper rod", ax - 4, rv - 4, ax + 4, rv + 4);
			});
			desks(k, new int[][]{{ax + 5, rv}}, Direction.WEST, 1);
		}
		backHalls(k);
		for (int v : new int[]{n.gate0 + 3, n.gate0 + 7}) { lamp(k, ax - 5, v); lamp(k, ax + 5, v); }
		lamp(k, w0 - 2, n.mid1 - 1); lamp(k, e1 + 2, n.mid1 - 1);
		k.quarters(EstateKit.BOTH);
	}

	/* ================================================================== the theatre */

	/**
	 * Yue (90): the tall painted stage house at the back of the middle band, two floors, its front glazed in the house's
	 * dye, opening onto a stage two blocks over the court; before it three blocks of raked stair seats with a gap of three
	 * rows between each ("rival sect envoys sit three rows apart"), boxes along both sides; the dressing galleries on the
	 * right, the dry tea garden and its tea house on the left; the empty hall apart, in the back band. One flat: no water.
	 */
	static void theatre(EstateKit k) {
		if (k.N != 89) { plain(k); return; }
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, lo, hi, hi, 0);
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		int Y = k.y(ax, n.mid0 + 20);
		// the stage house: two floors, its way in and its balcony over the stage, the front panels glazed in the dye
		int h0 = ax - 12, h1 = ax + 12, hv0 = n.rear1 - 3, hv1 = hv0 + 14;
		BlueprintStyle.Building house = hall(k, "theatre", h0, hv0, h1, hv1, 6, Direction.SOUTH, false, 2, null);
		int hy = k.floorY(ax, hv0 + 3);
		BlockState glaze = Furnish.facing(Blocks.GLAZED_TERRACOTTA.pick(k.dye), Direction.SOUTH);
		for (int u = h0; u <= h1; u++) for (int y = hy; y <= hy + 9; y++) if (k.F.get(u, y, hv1) == k.pal.wall()) put(k, u, y, hv1, glaze);
		k.chest(h0 + 1, hy, hv0 + 3);   // the locked chest of notation
		upper(k, house);
		// the stage: two blocks over the court, a plank deck, a step up at each front corner, lamps at its corners
		int s0 = ax - 10, s1 = ax + 10, sv0 = hv1 + 2, sv1 = sv0 + 7;
		for (int v = sv0; v <= sv1; v++) for (int u = s0; u <= s1; u++) { k.relevel(u, v, Y + 2); k.F.retop(u, v, st(Blocks.DARK_OAK_PLANKS)); }
		for (int u : new int[]{s0 + 1, s1 - 1}) put(k, u, Y, sv1 + 1, Blueprint.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
		k.lamp(s0, sv1); k.lamp(s1, sv1);
		desks(k, new int[][]{{ax - 4, sv0 + 4}}, Direction.EAST, 0);   // the Mistress of Songs, at her stand on the stage
		// the seats: three blocks of three raked rows, three empty rows between blocks, an aisle on the axis
		int r0 = sv1 + 3, q0 = ax - 13, q1 = ax + 13;
		k.court(q0 - 2, r0 - 1, q1 + 2, r0 + 15, EstateKit.COURT);
		int quietU = ax - 6, quietV = r0 + 7;
		for (int blk = 0; blk < 3; blk++) for (int i = 0; i < 3; i++) {
			int v = r0 + 6 * blk + i, yy = Y + i;
			for (int u = q0; u <= q1; u++) {
				if (Math.abs(u - ax) <= 1) continue;
				if (i > 0) k.relevel(u, v, yy);
				Block seat = u == quietU && v == quietV ? Blocks.CHERRY_STAIRS : Blocks.DARK_OAK_STAIRS;
				put(k, u, yy, v, Blueprint.stair(seat, Direction.SOUTH));
			}
		}
		k.place("quiet_seat", "The seat of a different cushion", quietU - 1, quietV - 1, quietU + 1, quietV + 1);
		k.hook("quiet_seat", quietU, Y + 1, quietV);
		// the boxes along both sides, one level with each block
		for (int blk = 0; blk < 3; blk++) { box(k, q0 - 7, r0 + 6 * blk, Y, true); box(k, q1 + 3, r0 + 6 * blk, Y, false); }
		// the dressing galleries (right), two floors, their door onto the court beside the stage, clear of the stage house
		int d0 = hi - 23, d1 = d0 + 8, dv0 = n.mid0 + 1, dv1 = dv0 + 16;
		upper(k, hall(k, "theatre", d0, dv0, d1, dv1, 5, Direction.WEST, false, 2, null));
		k.place("dressing_room", "The dressing galleries", d0, dv0, d1, dv1);
		// the dry tea garden (left): cherry trees, azaleas, a packed path to the tea house; no pond
		teaGarden(k, lo + 1, n.mid0, lo + 18, r0 + 16, Y);
		// the empty hall apart (back band, right): a low stage and no seats
		int e0 = hi - 20, e1 = e0 + 14, ev0 = n.back0 + 1, ev1 = ev0 + 6;
		hall(k, "theatre", e0, ev0, e1, ev1, 5, Direction.SOUTH, false, 1, null);
		int ey = k.floorY((e0 + e1) / 2, ev0 + 2);
		for (int u = e0 + 1; u <= e1 - 1; u++) for (int v = ev0 + 1; v <= ev0 + 2; v++) put(k, u, ey, v, Furnish.slab(Blocks.DARK_OAK_SLAB, false));
		k.place("empty_hall", "The empty hall", e0, ev0, e1, ev1);
		k.hook("empty_hall", (e0 + e1) / 2, ey, ev0 + 4);
		// the kitchen (back band, left), the household's chest in it
		int c0 = lo + 6, c1 = c0 + 14;
		hall(k, "theatre", c0, ev0, c1, ev1, 5, Direction.SOUTH, false, 1, null);
		store(k, c0, ev0, c1, ev1);
		// the Door-Warden at the gate
		desks(k, new int[][]{{ax + 8, k.N - n.t - 8}}, Direction.WEST, 1);
		for (int v : new int[]{r0 + 17, r0 + 20}) { lamp(k, ax - 6, v); lamp(k, ax + 6, v); }
		k.quarters(EstateKit.BOTH);
	}

	/** An envoys' box: a floor two blocks up, five by three, a rail, three seats facing the stage, a step at the back, a slab roof on four posts. */
	private static void box(EstateKit k, int u0, int v0, int Y, boolean west) {
		int u1 = u0 + 4, v1 = v0 + 2, y = Y + 2;
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) { k.relevel(u, v, y); k.F.retop(u, v, st(Blocks.POLISHED_ANDESITE)); }
		BlockState fence = st(k.pal.fence()), post = k.pal.pillar(), slab = st(k.pal.rslab());
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
			if (corner) for (int yy = y; yy <= y + 2; yy++) put(k, u, yy, v, post);
			else if (v == v0 || u == u0 || u == u1 || (v == v1 && u != u0 + 2)) put(k, u, y, v, fence);
			put(k, u, y + 3, v, slab);
		}
		for (int u = u0 + 1; u <= u1 - 1; u++) put(k, u, y, v0 + 1, Blueprint.stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
		put(k, u0 + 2, Y, v1 + 1, Blueprint.stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
		put(k, west ? u0 + 1 : u1 - 1, y + 2, v0 + 1, Blueprint.hanging(Blocks.LANTERN));
	}

	/** A dry garden in a rectangle: grass, cherry trees round its edge, azaleas, lamps, and a tea house with a packed path to the court. */
	private static void teaGarden(EstateKit k, int u0, int v0, int u1, int v1, int Y) {
		k.court(u0, v0, u1, v1, EstateKit.GARDEN);
		int mv = (v0 + v1) / 2, t0 = u0 + 3, t1 = t0 + 8;
		hall(k, "tea house", t0, mv - 4, t1, mv + 4, 5, Direction.EAST, false, 1, null);
		retop(k, t1 + 2, mv, u1 + 12, mv, st(Blocks.PACKED_MUD));
		int[][] trees = {{u0 + 2, v0 + 3}, {u0 + 9, v0 + 2}, {u1 - 1, v0 + 6}, {u0 + 2, v1 - 3}, {u0 + 9, v1 - 2}, {u1 - 1, v1 - 6}};
		for (int[] t : trees) if (clear(k, t[0], t[1], 6)) k.F.tree(t[0], k.y(t[0], t[1]), t[1], Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		int[][] bush = {{u0 + 5, v0 + 8}, {u1 - 3, v0 + 11}, {u0 + 5, v1 - 8}, {u1 - 3, v1 - 11}};
		for (int[] b : bush) if (clear(k, b[0], b[1], 2)) put(k, b[0], k.y(b[0], b[1]), b[1], st((b[0] + b[1]) % 2 == 0 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA));
		lamp(k, t1 + 3, mv - 3); lamp(k, t1 + 3, mv + 3);
	}

	/* ================================================================== the library */

	/**
	 * Wei (90): the white pagoda of nine floors in the middle of the rear band (graft G2: its roof white, its walls calcite
	 * and quartz), shelved on every floor; the head's hall behind it in the back band; the two reading rooms of two floors
	 * facing each other across the middle court, the scroll tied with three cords over the west one's door; the
	 * scriptorium on the left; the unmarked door on the right, an iron door in a plain hall with the Keeper of Keys before it.
	 */
	static void library(EstateKit k) {
		if (k.N != 89) { plain(k); return; }
		EstateKit.Bands n = k.bands;
		int ax = k.axis;
		twoFlats(k);
		k.levelGround();
		k.wall(false, !"open".equals(k.e.openness));
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		// the head's hall in the back band: the chambers of the head, the heirs, the stewards and the office holders
		int m0 = ax - 16, m1 = ax + 16, mv0 = n.back0 + 1, mv1 = n.back1 - 1;
		hall(k, "library", m0, mv0, m1, mv1, 6, Direction.SOUTH, true, 1, null);
		// the office holders' desks first, so that their day posts lead their lists
		int r0 = 22, r1 = 34, rv0 = n.mid0 + 2, rv1 = rv0 + 18, rm = (rv0 + rv1) / 2;
		int x0 = 4, x1 = 16, xv0 = n.mid0 + 4, xv1 = xv0 + 16, xm = (xv0 + xv1) / 2;
		int l0 = 72, l1 = 84, lv0 = rm - 4, lv1 = rm + 4;
		hall(k, "library", x0, xv0, x1, xv1, 5, Direction.EAST, false, 1, null);
		hall(k, "library", l0, lv0, l1, lv1, 5, Direction.WEST, false, 1, null);
		desks(k, new int[][]{{x1 - 3, xm}}, Direction.WEST, 0);              // the Chief Librarian in the scriptorium
		desks(k, new int[][]{{l0 - 3, lv0 + 1}}, Direction.SOUTH, 1);        // the Keeper of Keys before the unmarked door
		chambers(k, m0 + 1, mv0 + 1);
		int my = k.floorY(ax, mv0 + 2);
		k.chest(m1 - 1, my, mv0 + 1);
		// the white pagoda
		int pu = ax, pv = n.rear0 + 12;
		k.signature(ax - 14, n.rear0 - 2, () -> {
			Pal p = k.roofed("white");
			Pal white = new Pal(p.rs(), p.rslab(), p.rfull(), st(Blocks.QUARTZ_PILLAR), st(Blocks.CALCITE), st(Blocks.SMOOTH_QUARTZ), st(Blocks.QUARTZ_BRICKS), st(Blocks.QUARTZ_BRICKS), Blocks.PALE_OAK_FENCE, p.accent());
			tower(k, pu, pv, 9, 8, white, true);
		});
		// the reading rooms, two floors, facing each other across the court
		int e0 = 54, e1 = 66;
		BlueprintStyle.Building rw = hall(k, "library", r0, rv0, r1, rv1, 5, Direction.EAST, false, 2, null);
		BlueprintStyle.Building re = hall(k, "library", e0, rv0, e1, rv1, 5, Direction.WEST, false, 2, null);
		int ry = k.floorY(r0 + 3, rm) - 1;
		for (int f = 0; f < 2; f++) for (int v : new int[]{rv0 + 2, rv0 + 4, rv0 + 6, rv1 - 6, rv1 - 4, rv1 - 2}) for (int d = 3; d <= 9; d++) {
			for (int yy = 1; yy <= 2; yy++) { put(k, r0 + d, ry + 5 * f + yy, v, st(Blocks.BOOKSHELF)); put(k, e1 - d, ry + 5 * f + yy, v, st(Blocks.BOOKSHELF)); }
		}
		upper(k, rw); upper(k, re);
		// the motif over the west reading room's door: a scroll of white wool tied with three cords
		BlockState wool = st(Blocks.WOOL.pick(DyeColor.WHITE)), cord = st(Blocks.PALE_OAK_FENCE);
		for (int o = -1; o <= 1; o++) put(k, r1, ry + 4, rm + o, wool);
		for (int o = -2; o <= 2; o++) put(k, r1 - 1, ry + 4, rm + o, wool);
		for (int o = -2; o <= 2; o += 2) put(k, r1 - 1, ry + 3, rm + o, cord);
		// the scriptorium (left): copyists' lecterns in two files, a seat at each
		int xy = k.floorY(x0 + 3, xm);
		for (int v : new int[]{xv0 + 2, xv0 + 5, xv1 - 5, xv1 - 2}) for (int u : new int[]{x0 + 3, x0 + 7}) {
			put(k, u, xy, v, Furnish.facing(Blocks.LECTERN, Direction.EAST));
			put(k, u + 1, xy, v, Blueprint.stair(Blocks.OAK_STAIRS, Direction.EAST));
		}
		k.place("scriptorium", "The scriptorium", x0, xv0, x1, xv1);
		k.hook("copy", x0 + 6, xy, xm);
		// the unmarked door: an iron door, no sign and no banner
		int ly = k.floorY(l0 + 3, rm);
		ironDoor(k, l0, ly, rm, Direction.WEST);
		k.place("locked_room", "The unmarked door", l0 - 3, lv0, l1, lv1);
		k.hook("locked_room", l0 + 6, ly, rm);
		k.court(r1 + 2, n.rear1 - 1, e0 - 2, n.mid1, EstateKit.COURT);
		for (int v : new int[]{rv0, rv1}) { lamp(k, r1 + 3, v); lamp(k, e0 - 3, v); }
		for (int v : new int[]{n.gate0 + 3, n.gate0 + 7}) { lamp(k, ax - 5, v); lamp(k, ax + 5, v); }
		k.quarters(EstateKit.BOTH);
	}

	/* ================================================================== the observatory */

	/**
	 * Zeng (90): the bronze compass floor in the middle court, a disc 21 across of waxed cut copper with a needle of iron
	 * laid true north and south and four cardinal stones; the survey room of clay maps on the left, its floor laid in
	 * coloured terracotta, the test basin a cauldron of water; the tower (a pagoda of four floors) on the right; three
	 * marked stones, copper capped, by the walls.
	 */
	static void observatory(EstateKit k) {
		if (k.N != 89) { plain(k); return; }
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		twoFlats(k);
		k.levelGround();
		k.wall(false, !"open".equals(k.e.openness));
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		int cu = ax, cv = n.mid0 + 18;
		k.court(ax - 14, n.mid0 + 3, ax + 14, n.mid1 - 2, EstateKit.COURT);
		k.signature(ax - 14, cv - 14, () -> compass(k, cu, cv));
		desks(k, new int[][]{{cu + 13, cv}}, Direction.WEST, 0);   // the Master of the Compass Floor
		// the survey room (left): its floor a map of coloured clay, the Keeper of Maps at his desk, the test basin
		int s0 = lo + 2, s1 = s0 + 14, sv0 = n.mid0 + 4, sv1 = sv0 + 12, sm = (sv0 + sv1) / 2;
		hall(k, "observatory", s0, sv0, s1, sv1, 5, Direction.EAST, false, 1, null);
		int sy = k.floorY(s0 + 3, sm);
		DyeColor[] clay = {DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.BROWN, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE};
		for (int v = sv0 + 1; v <= sv1 - 1; v++) for (int u = s0 + 1; u <= s1 - 1; u++) {
			int[] p = k.plan(u, v);
			double w = BlueprintKit.noise(k.s.seed ^ 0x2E46L, p[0] / 3.5, p[1] / 3.5);
			int c = Math.max(0, Math.min(clay.length - 1, (int) ((w + 1) / 2 * clay.length)));
			put(k, u, sy - 1, v, Blocks.DYED_TERRACOTTA.pick(clay[c]).defaultBlockState());
		}
		desks(k, new int[][]{{s1 - 3, sm}}, Direction.WEST, 1);
		put(k, s0 + 1, sy, sv0 + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
		k.place("survey_room", "The survey room", s0, sv0, s1, sv1);
		// the tower (right), four floors
		tower(k, hi - 10, n.mid0 + 10, 4, 4, k.pal, false);
		// three marked stones by the walls, copper capped
		int[][] stones = {{lo + 2, n.mid0 + 1, 1}, {hi - 2, n.mid0 + 1, -1}, {lo + 2, n.mid1 - 2, 1}};
		for (int i = 0; i < stones.length; i++) {
			int u = stones[i][0], v = stones[i][1], y = k.y(u, v);
			put(k, u, y, v, st(Blocks.POLISHED_ANDESITE));
			put(k, u, y + 1, v, st(Blocks.POLISHED_ANDESITE));
			put(k, u, y + 2, v, Furnish.slab(wax(Blocks.CUT_COPPER_SLAB), false));
			k.place("stone_" + (i + 1), "The marked stone", u - 1, v - 1, u + 1, v + 1);
			k.hook("stone" + (i + 1), u + stones[i][2], y, v);
		}
		backHalls(k);
		for (int v : new int[]{n.gate0 + 3, n.gate0 + 7}) { lamp(k, ax - 5, v); lamp(k, ax + 5, v); }
		k.quarters(EstateKit.BOTH);
	}

	/** The compass floor: a disc of waxed cut copper 21 across, a stone rim, a needle of iron true north and south, four cardinal stones. */
	private static void compass(EstateKit k, int cu, int cv) {
		int[] c = k.plan(cu, cv);
		BlockState copper = st(wax(Blocks.CUT_COPPER)), iron = st(Blocks.IRON_BLOCK), rim = st(Blocks.POLISHED_ANDESITE), stone = st(Blocks.CHISELED_STONE_BRICKS);
		for (int dv = -11; dv <= 11; dv++) for (int du = -11; du <= 11; du++) {
			int d2 = du * du + dv * dv, u = cu + du, v = cv + dv;
			if (d2 > 132 || !open(k, u, v)) continue;
			int[] p = k.plan(u, v);
			int dx = p[0] - c[0], dz = p[1] - c[1];
			BlockState top = d2 > 110 ? rim : copper;
			if (dx == 0 && Math.abs(dz) <= 9) top = iron;
			if ((Math.abs(dx) == 10 && dz == 0) || (dx == 0 && Math.abs(dz) == 10)) top = stone;
			k.F.retop(u, v, top);
		}
		k.place("compass_floor", "The bronze compass floor", cu - 10, cv - 10, cu + 10, cv + 10);
	}

	/* ================================================================== helpers (shared with EstateLand) */

	/** A drawer asked for at a size it is never drawn at: the bands, the frame and the quarters only. */
	static void plain(EstateKit k) {
		EstateKit.Bands n = k.bands;
		k.flat(n.t, n.t, k.N - 1 - n.t, k.N - 1 - n.t, 0);
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		k.quarters(EstateKit.BOTH);
	}

	/** Two flats across the inside: the back, rear and middle bands as one, and the gate band. */
	static void twoFlats(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.mid1, 0);
		k.flat(lo, n.gate0, hi, n.gate1, 0);
	}

	static void put(EstateKit k, int u, int y, int v, BlockState s) { k.F.set(u, y, v, s); }

	static Block wax(net.minecraft.world.level.block.WeatheringCopperCollection<Block> c) { return c.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED); }

	/** Is a local cell open ground inside (not the ring, the forecourt, stairs or water)? */
	static boolean open(EstateKit k, int u, int v) {
		int[] p = k.plan(u, v);
		return k.ground.useAt(p[0], p[1]) == EstateGround.INSIDE;
	}

	/** Open ground with nothing drawn on it from a block under the surface to h over it. */
	static boolean clear(EstateKit k, int u, int v, int h) {
		if (!open(k, u, v)) return false;
		int[] p = k.plan(u, v);
		int y = k.y(u, v);
		for (int yy = y - 1; yy <= y + h; yy++) if (k.b.get(p[0], yy, p[1]) != null) return false;
		return !k.b.cleared(p[0], y, p[1]);
	}

	/** A new surface over the open ground inside a rectangle. */
	static void retop(EstateKit k, int u0, int v0, int u1, int v1, BlockState top) {
		for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) if (open(k, u, v)) k.F.retop(u, v, top);
	}

	/** A hall the kit draws, its drawing named for the audit's lines; the building it recorded. */
	static BlueprintStyle.Building hall(EstateKit k, String id, int u0, int v0, int u1, int v1, int h, Direction door, boolean grand, int floors, Pal look) {
		String drew = k.b.drawing;
		k.b.drawing = "estate " + id;
		k.hall(u0, v0, u1, v1, h, door, grand, floors, look);
		k.b.drawing = drew;
		return k.b.buildings.get(k.b.buildings.size() - 1);
	}

	/** Lanterns over a hall's upper floors (the kit lights the ground floor of every hall), once what stands on them is drawn. */
	static void upper(EstateKit k, BlueprintStyle.Building bd) {
		Frame lf = Frame.of(k.b, Palette.of(k.pal));
		for (int f = 1; f < bd.floors; f++) {
			int yb = bd.y + 5 * f;
			BlueprintLight.fill(lf, bd.ax + 1, yb + 1, bd.az + 1, bd.bx - 1, yb + 1, bd.bz - 1, BlueprintLight.Mode.LANTERNS);
			BlueprintLight.fill(lf, bd.ax + 1, yb + 1, bd.az + 1, bd.bx - 1, yb + 4, bd.bz - 1, BlueprintLight.Mode.LANTERNS);
		}
	}

	/** A lantern on a post where the ground is open and nothing stands. */
	static void lamp(EstateKit k, int u, int v) { if (clear(k, u, v, 4)) k.lamp(u, v); }

	/** Office holders' desks: the i-th office holder from first stands at each cell, a lectern before them towards facing. */
	static void desks(EstateKit k, int[][] at, Direction facing, int first) {
		for (int i = 0; i < at.length; i++) if (first + i < k.e.offices) k.desk("office", at[i][0], at[i][1], facing);
	}

	/** A column of shelves against a wall, h high, the chiseled kind facing into the room. */
	static void shelf(EstateKit k, int u, int y, int v, Direction facing, int h) {
		for (int yy = y; yy < y + h; yy++) put(k, u, yy, v, Furnish.facing(Blocks.CHISELED_BOOKSHELF, facing));
	}

	/** An iron door with no button in a hall's one-wide way in (feet at y), facing out of side. */
	static void ironDoor(EstateKit k, int u, int y, int v, Direction side) {
		BlockState d = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, side.getOpposite());
		put(k, u, y, v, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		put(k, u, y + 1, v, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** Chambers for the head, the heirs, the stewards and the office holders along a hall's back wall from (u, v), beds running south. */
	static void chambers(EstateKit k, int u, int v) {
		String[] r = k.roles;
		int[] need = {1, k.e.heirs, k.e.stewards, k.e.offices};
		for (int role = 0; role < need.length; role++) for (int i = 0; i < need[role]; i++) { k.chamber(r[role], u, v, Direction.SOUTH); u += 3; }
	}

	/** A store's goods: barrels along its back wall and the household's chest (extra "chest:family") in the middle. */
	static void store(EstateKit k, int u0, int v0, int u1, int v1) {
		int fy = k.floorY((u0 + u1) / 2, v0 + 1), mu = (u0 + u1) / 2;
		for (int u = u0 + 1; u <= u1 - 1; u++) if (Math.abs(u - mu) > 1) { put(k, u, fy, v0 + 1, st(Blocks.BARREL)); if ((u & 1) == 0) put(k, u, fy + 1, v0 + 1, st(Blocks.BARREL)); }
		k.chest(mu, fy, v0 + 1);
	}

	/** The back band's two halls at 90: the kitchen on the left, the store with the household's chest on the right. */
	static void backHalls(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, v0 = n.back0 + 1, v1 = n.back1 - 2;
		hall(k, "kitchen", ax - 24, v0, ax - 10, v1, 5, Direction.SOUTH, false, 1, null);
		int fy = k.floorY(ax - 17, v0 + 1);
		for (int u = ax - 23; u <= ax - 11; u += 2) if (Math.abs(u - (ax - 17)) > 1) put(k, u, fy, v0 + 1, st(Blocks.BARREL));
		put(k, ax - 17, fy, v0 + 1, st(Blocks.CAULDRON));
		put(k, ax - 16, fy, v0 + 1, st(Blocks.CRAFTING_TABLE));
		hall(k, "store", ax + 10, v0, ax + 24, v1, 5, Direction.SOUTH, false, 1, null);
		store(k, ax + 10, v0, ax + 24, v1);
	}

	/** The household's chest in the head's hall, by its front wall's west end, when no store holds it. */
	static void headChest(EstateKit k) {
		BlueprintStyle.Building bd = k.headHall;
		if (bd == null) return;
		int[] r = local(k, bd);
		k.chest(r[0] + 1, bd.y + 1, r[3] - 1);
	}

	/** A building's box in the estate's local cells: {u0, v0, u1, v1}. */
	static int[] local(EstateKit k, BlueprintStyle.Building bd) {
		int ua = k.ground.lu(bd.ax, bd.az), va = k.ground.lv(bd.ax, bd.az), ub = k.ground.lu(bd.bx, bd.bz), vb = k.ground.lv(bd.bx, bd.bz);
		return new int[]{Math.min(ua, ub), Math.min(va, vb), Math.max(ua, ub), Math.max(va, vb)};
	}

	/**
	 * A tower of floors five apart at (u, v) in a look of its own (Blueprint.pagoda, its door to the estate's south, its
	 * ladder the pagoda's own), lit on every floor; shelves: bookshelves round the inside of every floor, clear of the
	 * ladder and the way in.
	 */
	static void tower(EstateKit k, int u, int v, int floors, int r, Pal p, boolean shelves) {
		int y = k.y(u, v);
		k.F.at(u, y, v).with(Palette.of(p)).pagoda(0, 0, 0, floors, r);
		int[] c = k.plan(u, v);
		int lx = c[0] - Math.max(2, r - floors + 1) + 1, lz = c[1] - 1;   // the pagoda's ladder, in the plan
		if (shelves) for (int f = 0; f < floors; f++) {
			int rr = Math.max(2, r - f), yb = y + 5 * f, in = rr - 1;
			for (int dv = -in; dv <= in; dv++) for (int du = -in; du <= in; du++) {
				if (Math.max(Math.abs(du), Math.abs(dv)) != in) continue;
				if (f == 0 && dv > 0 && Math.abs(du) <= 2) continue;   // the way in
				int[] q = k.plan(u + du, v + dv);
				if (Math.abs(q[0] - lx) <= 1 && Math.abs(q[1] - lz) <= 1) continue;
				if ((du + dv) % 3 == 0) continue;
				for (int yy = yb + 1; yy <= yb + 2; yy++) k.b.set(q[0], yy, q[1], st(Blocks.BOOKSHELF));
			}
		}
		Frame lf = Frame.of(k.b, Palette.of(p));
		for (int f = 0; f < floors; f++) {
			int rr = Math.max(2, r - f), yb = y + 5 * f;
			BlueprintLight.fill(lf, c[0] - rr + 1, yb + 1, c[1] - rr + 1, c[0] + rr - 1, yb + 4, c[1] + rr - 1, BlueprintLight.Mode.LANTERNS);
		}
	}
}
