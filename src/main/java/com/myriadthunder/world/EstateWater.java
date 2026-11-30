package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import static com.myriadthunder.world.Blueprint.st;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

/**
 * 2.5.1.6: the estates drawn as the harbour (ouyang 140; ouyang_b1 and b2, 90; gong 56) and the foundry (pei 90; ren 56),
 * design sections 5.4.3 and 5.4.13 with the lore of 5.3.3 and 5.3.14.
 *
 * Every drop of water here is drawn by {@link Pool}: one level, a bed of gravel on masonry, banks of stone down to the bed,
 * a rail on every bank a body can walk along, steps out of it, and nothing of it within a block of anything but the open
 * levelled ground inside the walls. So no drawn water meets the wall ring, the forecourt, the axis stairs or the land's own
 * water, and none is ever joined to it (dagger 17). Water is laid after the halls beside it and before the quarters, so
 * the halls' footings cannot move its banks and the quarters keep their dorms off it.
 *
 * The small pieces both trade and water drawers share (sheds, towers, cellars, doors, lamps, light) are here as well.
 */
final class EstateWater {
	private EstateWater() {}

	static final BlockState WATER = st(Blocks.WATER), BED = st(Blocks.GRAVEL), BANK = st(Blocks.STONE_BRICKS), RAIL = st(Blocks.STONE_BRICK_WALL),
		QUAY = st(Blocks.POLISHED_ANDESITE), AIR = Blueprint.AIR;

	/* ------------------------------------------------------------------ the archetypes */

	/** The harbour: the canal, the basin and the lock at 140; a canal and basin with the branch's mark at 90; Gong's fishers at 56. */
	static void harbour(EstateKit k) {
		if (k.N > 100) harbour140(k);
		else if (k.N > 60) harbour90(k);
		else gong(k);
	}

	/** The foundry: Pei's forge yard at 90; Ren's yard round the square of trees at 56. */
	static void foundry(EstateKit k) {
		if (k.N > 60) pei(k);
		else ren(k);
	}

	/** The four bands as flats across the inside (the skeleton's ground), levelled; the wall ring and the gate by openness. */
	static void frame(EstateKit k, boolean towers) {
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.back1, 0);
		k.flat(lo, n.rear0, hi, n.rear1, 0);
		k.flat(lo, n.mid0, hi, n.mid1, 0);
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(towers, false);
		k.gate(EstateKit.GATE_OPEN);
	}

	/* ------------------------------------------------------------------ ouyang, 140 */

	/**
	 * Ouyang (140): the harbour hall in M with its court to the canal; the canal, 5 wide, crossing M from flank to flank and
	 * opening at its west end into the basin (24 by 14) with a pier, a moored grain barge, a boat slip and the long covered
	 * gallery on its far side; the bridge on the axis with nine prismarine slabs in a wave; the lock of two gates and the
	 * lock-keeper's tower (the signature) on the canal's east reach; store halls; the toll desk at the gate lodge.
	 */
	static void harbour140(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		k.wardens();
		// the harbour hall: 37 by 21, two floors, its door to the court and the canal
		k.hall(ax - 18, 56, ax + 18, 76, 7, SOUTH, true, 2);
		hallTables(k, ax - 18, 56, ax + 18, 76, 2);
		// store halls in M either side, their doors to the water
		k.hall(8, 58, 30, 72, 6, SOUTH, false, 1);
		stores(k, 8, 58, 30, 72);
		k.hall(N - 1 - 30, 58, N - 1 - 8, 72, 6, SOUTH, false, 1);
		stores(k, N - 1 - 30, 58, N - 1 - 8, 72);
		k.court(ax - 18, 78, ax + 18, 90, EstateKit.COURT);
		// the desks: the Harbour-Master at the toll window by the gate, the Bridge-Warden at the bridge head
		int tollU = ax - 11, tollV = N - 1 - k.bands.t - 10;
		k.desk("office", tollU, tollV, EAST);
		k.desk("office", ax + 5, 86, SOUTH);
		// the water: the basin at the west end, the canal across to the east flank
		Pool p = new Pool(k).add(8, 85, 31, 98).add(32, 94, N - 1 - 11, 98);
		p.lay(QUAY);
		p.bridge(ax - 2, 92, ax + 2, 100, true);
		// the bridge of Bridge Guard: nine prismarine slabs in a wavy line on its deck, from quay to quay
		for (int i = 0; i < 9; i++) {
			int v = 92 + i, u = ax + (i % 4 == 1 ? 1 : i % 4 == 3 ? -1 : 0);
			BlockState s = Blueprint.slabTop(Blocks.PRISMARINE_SLAB);
			if (p.wet(u, v)) set(k, u, p.c - 1, v, s); else k.F.retop(u, v, s);
		}
		k.place("bridge", "The unblessed bridge", ax - 2, 92, ax + 2, 100);
		k.hook("bridge", ax, p.c, 96);
		// the pier into the basin, on log posts, and the grain barge moored beside it
		p.pier(18, 85, 20, 91, NORTH);
		barge(k, p, 23, 87, 28, 89);
		k.place("barge", "The grain barge", 22, 86, 29, 90);
		k.hook("barge", 25, p.c, 88);
		// the boat slip on the basin's west bank
		p.slip(7, 90, 92, EAST);
		k.place("boat_slip", "The boat slip", 6, 89, 10, 93);
		// the lock and the lock-keeper's tower: the signature, on the canal's east reach
		int lu0 = 104, lu1 = 112;
		k.signature(N - 1 - 6 - k.bands.sig + 1, 80, () -> {
			p.gate(lu0);
			p.gate(lu1);
			tower(k, (lu0 + lu1) / 2, 107, 3, 4, WEST, null);
		});
		p.finish(RAIL, true);
		// the capstans that work the gates, on the quay beside each
		for (int lu : new int[]{lu0, lu1}) { set(k, lu, p.c, 92, st(Blocks.SPRUCE_FENCE)); set(k, lu, p.c + 1, 92, st(Blocks.BARREL)); }
		k.place("lock", "The lock and the lock-keeper's tower", lu0 - 2, 92, lu1 + 2, 112);
		k.hook("lock", (lu0 + lu1) / 2, p.c, 92);
		// the long covered gallery of rope and tarred timber along the basin's far side
		gallery(k, 8, 102, 31, 106);
		// lamps along both quays, clear of the bridge and the lock
		for (int u = 38; u <= N - 1 - 12; u += 12) {
			if (Math.abs(u - ax) < 6 || (u >= lu0 - 3 && u <= lu1 + 3)) continue;
			k.lamp(u, 91);
			k.lamp(u, 101);
		}
		for (int u = 10; u <= 30; u += 10) k.lamp(u, 83);
		k.quarters(EstateKit.BOTH);
		// the grounds by the gate: horses in the right corner, lamps on the forecourt's flanks
		k.beasts(N - 1 - 14, N - 1 - 16);
		for (int u : new int[]{ax - 26, ax + 26}) k.lamp(u, N - 1 - 12);
	}

	/* ------------------------------------------------------------------ ouyang_b1 and b2, 90 */

	/**
	 * A harbour branch (90): the house hall in M; the canal, 3 wide, crossing M with the basin (14 by 9) at its west end and
	 * a pier; the bridge on the axis; and, in the mark panel on the canal's east reach, the branch's own mark: the pilots'
	 * house with its lantern mast and pearl strongbox (ouyang_b1), or the patients' quay with its benches and feast-day
	 * board (ouyang_b2).
	 */
	static void harbour90(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		k.wardens();
		k.hall(ax - 14, 39, ax + 14, 51, 6, SOUTH, true, 2);
		hallTables(k, ax - 14, 39, ax + 14, 51, 2);
		k.hall(5, 38, 19, 48, 5, SOUTH, false, 1);
		stores(k, 5, 38, 19, 48);
		k.court(ax - 12, 53, ax + 12, 57, EstateKit.COURT);
		Pool p = new Pool(k).add(6, 54, 19, 62).add(20, 60, N - 1 - 7, 62);
		p.lay(QUAY);
		p.bridge(ax - 2, 58, ax + 2, 64, false);
		p.pier(11, 54, 13, 57, NORTH);
		int su = N - 1 - 3 - k.bands.sig + 1, sv = 48;
		String mark = k.e.mark == null ? "" : k.e.mark;
		k.signature(su, sv, () -> {
			if (mark.endsWith("_b2")) patientsQuay(k, p, 60, 64, 80);
			else pilots(k, p, 64);
		});
		p.finish(RAIL, true);
		for (int u = 24; u <= N - 1 - 8; u += 12) { if (Math.abs(u - ax) < 6) continue; k.lamp(u, 58); }
		k.lamp(8, 52);
		k.quarters(EstateKit.BOTH);
		k.beasts(N - 1 - 10, N - 1 - 12);
	}

	/** ouyang_b1: the pilots' house on the canal, a mast twelve high with a lantern on top, and the pearl strongbox. */
	private static void pilots(EstateKit k, Pool p, int u0) {
		int u1 = u0 + 10, v0 = 47, v1 = 55;
		k.hall(u0, v0, u1, v1, 5, NORTH, false, 1);
		int y = k.y((u0 + u1) / 2, (v0 + v1) / 2) + 1;
		set(k, u0 + 2, y, v1 - 1, st(Blocks.CARTOGRAPHY_TABLE));
		set(k, u0 + 3, y, v1 - 1, Furnish.facing(Blocks.LECTERN, NORTH));
		k.chest(u1 - 2, y, v1 - 1);
		k.hook("pearls", u1 - 2, y, v1 - 2);
		k.place("pearl_strongbox", "The pearl strongbox", u0, v0, u1, v1);
		// the mast on the south quay: a lantern lit at its top when the tide is high
		int mu = u0 + 5, mv = p.b1 + 3, g = k.y(mu, mv);
		set(k, mu, g, mv, k.wallPal.base());
		for (int h = 1; h <= 11; h++) set(k, mu, g + h, mv, st(Blocks.STRIPPED_SPRUCE_LOG));
		for (int o = -2; o <= 2; o++) if (o != 0) set(k, mu + o, g + 9, mv, Blueprint.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
		set(k, mu, g + 12, mv, st(Blocks.SPRUCE_FENCE));
		set(k, mu, g + 13, mv, st(Blocks.LANTERN));
		for (int o : new int[]{-2, 2}) set(k, mu + o, g + 8, mv, Blueprint.hanging(Blocks.LANTERN));
	}

	/** ouyang_b2: the patients' quay along the canal: benches facing the water, a feast-day board, a sheltered bench. */
	private static void patientsQuay(EstateKit k, Pool p, int u0, int vq, int u1) {
		for (int u = u0; u <= u1; u++) for (int v = vq; v <= vq + 3; v++) k.F.retop(u, v, QUAY);
		for (int u = u0 + 1; u <= u1 - 1; u++) {
			if ((u - u0) % 5 == 4) continue;
			set(k, u, k.y(u, vq + 1), vq + 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, SOUTH));
		}
		// the feast-day board: dark oak, blank signs, under a little roof
		int bu = (u0 + u1) / 2, bv = vq + 6, g = k.y(bu, bv);
		for (int o = -2; o <= 2; o++) for (int h = 0; h <= 2; h++) set(k, bu + o, g + h, bv, st(Blocks.DARK_OAK_PLANKS));
		for (int o = -2; o <= 2; o++) set(k, bu + o, g + 1, bv - 1, Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, NORTH));
		for (int o = -3; o <= 3; o++) set(k, bu + o, g + 3, bv, st(Blocks.DARK_OAK_SLAB));
		k.lamp(u0, vq + 5);
		k.lamp(u1, vq + 5);
		k.place("patients_quay", "The patients' quay", u0, vq, u1, vq + 6);
		k.hook("quay", bu, g, bv - 2);
	}

	/* ------------------------------------------------------------------ gong, 56 */

	/**
	 * Gong (56, closed): the fishers' compound round a small basin (8 by 5) in M, the offering ledge with its barrel of fish
	 * at the water's edge, a seat on the bank for the tide watch, the boat shed, two stilt houses on fence posts (one the
	 * pearl loft), drying racks; the tide book on a lectern in the head's hall. Shut gate, no banner, no sign.
	 */
	static void gong(EstateKit k) {
		int ax = k.axis;
		frame(k, false);
		k.wardens();
		Pool p = new Pool(k).add(32, 24, 39, 28);
		p.lay(QUAY);
		// the offering ledge: a slab shelf on the south bank with a barrel of fish
		int lv = 29;
		for (int u = 34; u <= 36; u++) { set(k, u, p.c, lv, st(Blocks.SMOOTH_STONE_SLAB)); p.opened(u, lv); }
		set(k, 37, p.c, lv, Furnish.facing(Blocks.BARREL, Direction.UP));
		p.opened(37, lv);
		k.place("offering_ledge", "The offering ledge", 33, 28, 38, 31);
		k.hook("ledge", 35, p.c, lv + 1);
		// the tide watch: a seat behind the east bank's rail, facing the water
		set(k, 41, p.c, 26, Blueprint.stair(Blocks.SPRUCE_STAIRS, EAST));
		k.hook("tide_watch", 41, p.c, 25);
		p.finish(st(Blocks.SPRUCE_FENCE), true);
		// the boat shed south of the basin: an open shed with an upturned hull
		shed(k, 32, 33, 40, 37, 4, st(Blocks.STRIPPED_SPRUCE_LOG), st(Blocks.SPRUCE_PLANKS), k.pal);
		int sy = k.y(36, 35);
		for (int u = 33; u <= 39; u++) set(k, u, sy, 35, Blueprint.stair(Blocks.SPRUCE_STAIRS, u < 36 ? EAST : WEST));
		set(k, 36, sy, 35, st(Blocks.SPRUCE_PLANKS));
		// two stilt houses on fence posts west of the axis; the pearl loft keeps the house's chest
		stilt(k, 4, 30, 10, 35, true);
		stilt(k, 14, 30, 20, 35, false);
		// drying racks: fence posts with trapdoors laid across, in rows
		for (int r = 0; r < 2; r++) for (int u = 5; u <= 19; u += 2) rack(k, u, 38 + 3 * r);
		k.quarters(EstateKit.BOTH);
		// the tide book on a lectern in the head's hall
		BlueprintStyle.Building rh = building(k, "estate rear hall");
		if (rh != null) {
			int[] r = local(k, rh);
			int tu = r[0] + 2, tv = r[3] - 2;
			set(k, tu, rh.y + 1, tv, Furnish.facing(Blocks.LECTERN, SOUTH));
			k.place("tide_book", "The tide book", r[0], r[1], r[2], r[3]);
			k.hook("tide_book", tu, rh.y + 1, tv - 1);
		}
		for (int u : new int[]{ax - 9, ax + 9}) k.lamp(u, 42);
		k.lamp(ax + 5, 31);
		k.lamp(ax - 5, 31);
	}

	/** A stilt house: a hut of planks raised on fence posts, a ladder up, a lantern inside. loft: the pearl loft's chest. */
	private static void stilt(EstateKit k, int u0, int v0, int u1, int v1, boolean loft) {
		int g = k.y((u0 + u1) / 2, (v0 + v1) / 2), f = g + 2;
		for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
			boolean edge = u == u0 || u == u1 || v == v0 || v == v1, corner = (u == u0 || u == u1) && (v == v0 || v == v1);
			if (corner) for (int h = k.y(u, v); h < f; h++) set(k, u, h, v, st(Blocks.SPRUCE_FENCE));
			set(k, u, f, v, st(Blocks.SPRUCE_PLANKS));
			if (edge) for (int h = f + 1; h <= f + 3; h++) set(k, u, h, v, corner ? st(Blocks.STRIPPED_SPRUCE_LOG) : h == f + 2 && (u + v) % 3 == 0 ? st(Blocks.SPRUCE_FENCE) : st(Blocks.SPRUCE_PLANKS));
		}
		roof(k, u0, v0, u1, v1, f + 4, k.pal);
		// the way in: a gap in the south wall and a ladder up to it
		int du = (u0 + u1) / 2;
		set(k, du, f + 1, v1, AIR);
		set(k, du, f + 2, v1, AIR);
		for (int h = k.y(du, v1); h < f; h++) set(k, du, h, v1, Blueprint.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y));   // the post the ladder hangs on
		for (int h = k.y(du, v1 + 1); h <= f; h++) set(k, du, h, v1 + 1, Furnish.facing(Blocks.LADDER, SOUTH));
		set(k, du, f + 3, v0 + 1, Blueprint.hanging(Blocks.LANTERN));
		if (loft) { k.chest(u0 + 1, f + 1, v0 + 1); k.place("pearl_loft", "The pearl loft", u0, v0, u1, v1); }
		else set(k, u0 + 1, f + 1, v0 + 1, st(Blocks.BARREL));
	}

	/** A drying rack: two fence posts with a trapdoor across the top. */
	private static void rack(EstateKit k, int u, int v) {
		int g = k.y(u, v);
		set(k, u, g, v, st(Blocks.SPRUCE_FENCE));
		set(k, u, g + 1, v, st(Blocks.SPRUCE_FENCE));
		set(k, u, g + 2, v, Blueprint.st(Blocks.SPRUCE_TRAPDOOR).setValue(TrapDoorBlock.HALF, Half.BOTTOM));
	}

	/* ------------------------------------------------------------------ pei, 90 */

	/**
	 * Pei (90): the nine anvils in a row under the open forge shed (the signature, M centre); the quench pool (5 by 9)
	 * before it; the waterwheel street in the west flank, a channel 3 wide with three wheels of stripped logs and their
	 * trip-hammers; the long show-hall in R with the tempering room behind it, shut and with no post; the slag heap by the
	 * back wall. The household's dorms are in the east flank.
	 */
	static void pei(EstateKit k) {
		int N = k.N, ax = k.axis;
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.rear1, 0);
		k.flat(lo, n.mid0, hi, n.mid1, 0);
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(k.e.tier >= 5, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		// the forge shed and its nine anvils: the signature
		int s0 = ax - 14, s1 = ax + 14, sv0 = 42, sv1 = 50;
		k.signature(ax - 13, 36, () -> {
			shed(k, s0, sv0, s1, sv1, 5, st(Blocks.DARK_OAK_LOG), st(Blocks.POLISHED_BLACKSTONE_BRICKS), k.pal);
			int y = k.y(ax, (sv0 + sv1) / 2);
			for (int i = 0; i < 9; i++) set(k, s0 + 2 + 3 * i, y, 46, Furnish.facing(Blocks.ANVIL, EAST));
			for (int u = s0 + 2; u <= s1 - 2; u += 3) {
				BlockState back = switch (((u - s0) / 3) % 4) { case 0 -> Furnish.facing(Blocks.BLAST_FURNACE, SOUTH); case 1 -> Furnish.facing(Blocks.FURNACE, SOUTH); case 2 -> st(Blocks.GRINDSTONE); default -> st(Blocks.SMITHING_TABLE); };
				set(k, u, y, sv0 + 1, back);
			}
			for (int u = s0 + 3; u <= s1 - 3; u += 6) set(k, u, y, sv1 - 1, st(Blocks.CAULDRON));
		});
		k.place("anvils", "The nine anvils", s0, sv0, s1, sv1);
		k.hook("ninth_strike", s0 + 2 + 3 * 8, k.y(ax, 46), 47);
		// the Master of the Ninth Forge at the ninth anvil; the Quench-Keeper overlooking the pool from the path
		k.desk("office", s1 - 1, 48, NORTH);
		k.desk("office", ax - 4, 58, EAST);
		// the quench pool, closed, before the shed and off the axis
		Pool q = new Pool(k).add(ax + 6, 56, ax + 14, 60);
		q.lay(QUAY);
		q.finish(RAIL, true);
		k.place("quench_pool", "The quench pool", ax + 5, 55, ax + 15, 61);
		// the waterwheel street: the channel in the west flank, three wheels, three trip-hammers
		Pool ch = new Pool(k).add(6, 40, 8, 66);
		ch.lay(QUAY);
		ch.finish(RAIL, true);
		for (int wv : new int[]{46, 53, 60}) wheel(k, ch, 7, wv);
		for (int v = 43; v <= 63; v += 10) k.lamp(16, v);
		k.court(ax - 12, 52, ax + 3, 64, EstateKit.YARD);
		// the slag heap by the back wall
		slag(k, N - 1 - 26, 3, N - 1 - 8, 8);
		k.place("slag", "The slag heap", N - 1 - 27, 2, N - 1 - 7, 9);
		k.hook("slag", N - 1 - 17, k.y(N - 1 - 17, 10), 10);
		k.quarters(EstateKit.RIGHT);
		// the long show-hall of racks in R, west of the head's hall, and the tempering room behind it
		k.hall(6, 16, 26, 26, 6, SOUTH, true, 1);
		showHall(k, 6, 16, 26, 26);
		k.hall(8, 5, 16, 11, 5, SOUTH, false, 1);
		int ty = k.y(12, 8);
		door(k, 12, ty + 1, 11, SOUTH, Blocks.IRON_DOOR);
		set(k, 10, ty + 1, 6, st(Blocks.BLAST_FURNACE));
		set(k, 14, ty + 1, 6, st(Blocks.CAULDRON));
		k.place("tempering_room", "The tempering room", 8, 5, 16, 11);
		k.hook("stolen_sword", 12, ty + 1, 7);
		for (int u : new int[]{ax - 20, ax + 20}) k.lamp(u, N - 1 - 12);
		k.lamp(ax - 8, 34);
		k.lamp(ax + 8, 34);
	}

	/** A waterwheel of stripped logs standing in the channel, an axle east over the bank, and a trip-hammer frame at its end. */
	private static void wheel(EstateKit k, Pool ch, int u, int v) {
		int c = ch.c, yc = c;
		BlockState rim = Blueprint.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X), axle = Blueprint.axis(Blocks.STRIPPED_OAK_LOG, Direction.Axis.X);
		for (int dv = -3; dv <= 3; dv++) for (int dy = -3; dy <= 3; dy++) {
			double r = Math.sqrt(dv * dv + dy * dy);
			boolean ring = Math.abs(r - 3) < 0.5, spoke = (dv == 0 || dy == 0) && r < 3;
			if (ring || spoke) set(k, u, yc + dy, v + dv, rim);
		}
		for (int du = 1; du <= 5; du++) set(k, u + du, yc, v, axle);
		// the trip-hammer: two posts and a beam, the hammer's head hung over an anvil block
		int hu = u + 6, g = k.y(hu, v);
		for (int o : new int[]{-1, 1}) for (int h = g; h <= g + 4; h++) set(k, hu, h, v + o, st(Blocks.DARK_OAK_LOG));
		for (int o = -1; o <= 1; o++) set(k, hu, g + 5, v + o, Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
		set(k, hu, g + 4, v, st(Blocks.IRON_CHAIN));
		set(k, hu, g + 3, v, st(Blocks.POLISHED_BLACKSTONE_BRICKS));
		set(k, hu, g, v, st(Blocks.SMOOTH_STONE));
		set(k, hu - 1, g, v, Blueprint.axis(Blocks.STRIPPED_OAK_LOG, Direction.Axis.X));
	}

	/** The show-hall's racks: armour stands are not drawn, so racks of fences and iron bars along the walls, and display chests. */
	private static void showHall(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = k.y((u0 + u1) / 2, (v0 + v1) / 2) + 1;
		for (int u = u0 + 2; u <= u1 - 2; u += 2) {
			if (Math.abs(u - (u0 + u1) / 2) <= 2) continue;
			set(k, u, y, v0 + 1, st(Blocks.IRON_BARS));
			set(k, u, y + 1, v0 + 1, st(Blocks.IRON_BARS));
			set(k, u, y + 2, v0 + 1, st(Blocks.SPRUCE_SLAB));
		}
		for (int v = v0 + 3; v <= v1 - 3; v += 2) for (int u : new int[]{u0 + 1, u1 - 1}) set(k, u, y, v, Furnish.facing(Blocks.BARREL, Direction.UP));
	}

	/** The slag heap: a mound of blackstone and basalt under a crust of gravel, each column solid from the ground up. */
	private static void slag(EstateKit k, int u0, int v0, int u1, int v1) {
		double cu = (u0 + u1) / 2.0, cv = (v0 + v1) / 2.0, ru = (u1 - u0) / 2.0 + 0.5, rv = (v1 - v0) / 2.0 + 0.5;
		for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
			double du = (u - cu) / ru, dv = (v - cv) / rv, f = 1 - du * du - dv * dv;
			if (f <= 0) continue;
			int g = k.y(u, v), h = (int) Math.round(4 * Math.sqrt(f) + 0.6 * Math.sin(u * 0.9 + v * 1.7));
			for (int y = g; y < g + h; y++) set(k, u, y, v, y == g + h - 1 ? st(Blocks.GRAVEL) : ((u * 7 + v * 3 + y) % 3 == 0) ? st(Blocks.BASALT) : st(Blocks.BLACKSTONE));
		}
	}

	/* ------------------------------------------------------------------ ren, 56 */

	/**
	 * Ren (56, guarded, the rebuilt village): the square of trees in M (the signature), oaks and saplings on grass, one
	 * for every house that burned, and one prepared, empty planting place of podzol; the well with its row of water jars;
	 * the forge corner with its anvil, furnace and the flame in an urn (a lit candle on a pot: no fire). The plain stone
	 * wings of the household stand round it.
	 */
	static void ren(EstateKit k) {
		int ax = k.axis;
		frame(k, false);
		k.wardens();
		int q0 = ax - 7, q1 = ax + 7, w0 = 24, w1 = 38;
		k.signature(ax - 9, 22, () -> {
			k.court(q0, w0, q1, w1, EstateKit.GARDEN);
			int[] cols = {ax - 6, ax - 3, ax + 3, ax + 6};
			for (int j = 0; j < 5; j++) for (int i = 0; i < cols.length; i++) {
				int u = cols[i], v = w0 + 1 + 3 * j, g = k.y(u, v);
				if (i == cols.length - 1 && j == 4) {
					// the prepared, empty planting place
					k.F.retop(u, v, st(Blocks.PODZOL));
					k.place("planting", "The empty planting place", u - 1, v - 1, u + 1, v + 1);
					k.hook("plant_tree", u, g, v);
				}
				else if (((i + j) & 1) == 0) k.F.tree(u, g, v, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 4);
				else set(k, u, g, v, st(Blocks.OAK_SAPLING));
			}
		});
		// the well, closed and railed all round, and its row of water jars
		Pool w = new Pool(k).add(14, 32, 14, 32);
		w.lay(QUAY);
		w.finish(RAIL, false);
		int g = k.y(14, 31);
		for (int[] o : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) for (int h = 0; h <= 2; h++) set(k, 14 + o[0], w.c + h, 32 + o[1], st(Blocks.STRIPPED_SPRUCE_LOG));
		for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) set(k, 14 + du, w.c + 3, 32 + dv, st(Blocks.SPRUCE_SLAB));
		set(k, 14, w.c + 2, 32, st(Blocks.IRON_CHAIN));
		for (int u = 11; u <= 17; u += 2) set(k, u, k.y(u, 36), 36, st(Blocks.DECORATED_POT));
		k.place("well", "The well and its water jars", 11, 30, 17, 37);
		// the forge corner: a little open shed with the anvil, the furnace and the urn
		shed(k, 42, 29, 50, 35, 4, st(Blocks.STRIPPED_SPRUCE_LOG), st(Blocks.STONE_BRICKS), k.pal);
		int fy = k.y(46, 32);
		set(k, 44, fy, 30, Furnish.facing(Blocks.FURNACE, SOUTH));
		set(k, 46, fy, 30, Furnish.facing(Blocks.BLAST_FURNACE, SOUTH));
		set(k, 46, fy, 33, Furnish.facing(Blocks.ANVIL, EAST));
		set(k, 48, fy, 30, st(Blocks.GRINDSTONE));
		set(k, 49, fy, 34, st(Blocks.DECORATED_POT));
		set(k, 49, fy + 1, 34, Furnish.candles(3, true));
		k.hook("unburned", 48, fy, 34);
		k.quarters(EstateKit.BOTH);
		for (int u : new int[]{ax - 10, ax + 10}) k.lamp(u, 40);
		k.lamp(ax - 10, 22);
		k.lamp(ax + 10, 22);
	}

	/* ------------------------------------------------------------------ the harbour's pieces */

	/** A hall's long tables and benches in rows down its middle, clear of its doorway, its stair and its walls. */
	static void hallTables(EstateKit k, int u0, int v0, int u1, int v1, int floors) {
		int y = k.y((u0 + u1) / 2, (v0 + v1) / 2) + 1, mu = (u0 + u1) / 2;
		for (int v = v0 + 3; v <= v1 - 5; v += 4) for (int u = u0 + 3; u + 4 <= u1 - 3; u += 7) {
			if (u <= mu + 2 && u + 4 >= mu - 2) continue;
			for (int o = 0; o <= 4; o++) {
				set(k, u + o, y, v, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
				set(k, u + o, y, v - 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, NORTH));
				set(k, u + o, y, v + 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, SOUTH));
			}
		}
	}

	/** A store hall's goods: barrels and hay against its long walls. */
	static void stores(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = k.y((u0 + u1) / 2, (v0 + v1) / 2) + 1;
		for (int u = u0 + 2; u <= u1 - 2; u++) {
			if (Math.abs(u - (u0 + u1) / 2) <= 2) continue;
			set(k, u, y, v0 + 1, (u & 1) == 0 ? Furnish.facing(Blocks.BARREL, Direction.UP) : st(Blocks.HAY_BLOCK));
			if ((u % 3) == 0) set(k, u, y + 1, v0 + 1, Furnish.facing(Blocks.BARREL, Direction.UP));
		}
	}

	/** The grain barge: a hull of planks at the water's face, a rim of slabs, hay and barrels for its cargo, moored by a rope. */
	static void barge(EstateKit k, Pool p, int u0, int v0, int u1, int v1) {
		int c = p.c;
		for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
			if (!p.wet(u, v)) continue;
			boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
			set(k, u, c - 2, v, st(Blocks.SPRUCE_PLANKS));
			if (edge) set(k, u, c - 1, v, st(Blocks.SPRUCE_SLAB));
			else set(k, u, c - 1, v, (u + v) % 2 == 0 ? st(Blocks.HAY_BLOCK) : Furnish.facing(Blocks.BARREL, Direction.UP));
		}
	}

	/** The long covered gallery: dark log posts, chains hung between them, a roof of the house's tiles, a floor of dark planks. */
	static void gallery(EstateKit k, int u0, int v0, int u1, int v1) {
		int g = k.y((u0 + u1) / 2, (v0 + v1) / 2);
		for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) k.F.retop(u, v, st(Blocks.DARK_OAK_PLANKS));
		for (int u = u0; u <= u1; u++) for (int v : new int[]{v0, v1}) {
			boolean post = (u - u0) % 4 == 0 || u == u1;
			if (post) for (int h = g; h <= g + 3; h++) set(k, u, h, v, st(Blocks.DARK_OAK_LOG));
			else set(k, u, g + 3, v, st(Blocks.IRON_CHAIN));
			set(k, u, g + 4, v, Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X));
		}
		for (int v = v0 + 1; v < v1; v++) for (int u : new int[]{u0, u1}) set(k, u, g + 4, v, Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z));
		roof(k, u0 - 1, v0 - 1, u1 + 1, v1 + 1, g + 5, k.pal);
		for (int u = u0 + 2; u < u1; u += 4) set(k, u, g + 4, (v0 + v1) / 2, Blueprint.hanging(Blocks.LANTERN));
		light(k, u0, g, v0, u1, g + 3, v1);
	}

	/* ------------------------------------------------------------------ water */

	/**
	 * A closed body of drawn water: the union of rectangles of local cells, all at one level c (the ground of its banks),
	 * the water two deep at c - 3 and c - 2 on a bed of gravel at c - 4 over masonry, its banks stone from c - 4 to c - 2
	 * under a quay of the given top. Every cell of it lies at least a block inside the inside and every cell round it is open
	 * ground inside, else it throws: so the water never meets the ring, the forecourt, the stairs or the land.
	 */
	static final class Pool {
		final EstateKit k;
		final int N;
		final boolean[] wet, open, decked;
		int c = Integer.MIN_VALUE, a0 = Integer.MAX_VALUE, b0 = Integer.MAX_VALUE, a1 = Integer.MIN_VALUE, b1 = Integer.MIN_VALUE, steps;

		Pool(EstateKit k) {
			this.k = k;
			N = k.N;
			wet = new boolean[N * N];
			open = new boolean[N * N];
			decked = new boolean[N * N];
		}

		boolean in(int u, int v) { return u >= 0 && v >= 0 && u < N && v < N; }
		boolean wet(int u, int v) { return in(u, v) && wet[u + v * N]; }
		boolean decked(int u, int v) { return in(u, v) && decked[u + v * N]; }
		void opened(int u, int v) { if (in(u, v)) open[u + v * N] = true; }

		Pool add(int u0, int v0, int u1, int v1) {
			if (c != Integer.MIN_VALUE) throw new IllegalStateException("A pool is shaped before it is laid");
			for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
				if (!in(u, v)) throw new IllegalArgumentException("Water outside the estate at " + u + ", " + v);
				wet[u + v * N] = true;
				a0 = Math.min(a0, u); a1 = Math.max(a1, u); b0 = Math.min(b0, v); b1 = Math.max(b1, v);
			}
			return this;
		}

		/** The direction from a bank cell to the water beside it (null: no water beside it, or it is water itself). */
		Direction bank(int u, int v) {
			if (wet(u, v)) return null;
			for (Direction d : Direction.Plane.HORIZONTAL) if (wet(u + d.getStepX(), v + d.getStepZ())) return d;
			return null;
		}

		int sides(int u, int v) {
			int n = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) if (wet(u + d.getStepX(), v + d.getStepZ())) n++;
			return n;
		}

		/** Lay the water at the level of the ground at its middle: relevel it and the ring round it, the bed, the water, the banks. */
		Pool lay(BlockState quay) {
			if (c != Integer.MIN_VALUE) throw new IllegalStateException("A pool is laid once");
			int t = k.bands.t;
			int mu = (a0 + a1) / 2, mv = (b0 + b1) / 2, lu = -1, lv = -1;
			for (int v = b0; v <= b1; v++) for (int u = a0; u <= a1; u++) {
				if (!wet(u, v)) continue;
				if (lu < 0 || Math.abs(u - mu) + Math.abs(v - mv) < Math.abs(lu - mu) + Math.abs(lv - mv)) { lu = u; lv = v; }
				if (u < t + 1 || v < t + 1 || u > N - 2 - t || v > N - 2 - t) throw new IllegalStateException(k.s.id + ": drawn water at " + u + ", " + v + " is within a block of the wall ring");
				for (int dv = -1; dv <= 1; dv++) for (int du = -1; du <= 1; du++) {
					int[] p = k.plan(u + du, v + dv);
					if (k.ground.useAt(p[0], p[1]) != EstateGround.INSIDE) throw new IllegalStateException(k.s.id + ": drawn water at " + u + ", " + v + " would touch ground that is not open inside (" + k.ground.useAt(p[0], p[1]) + " at " + (u + du) + ", " + (v + dv) + ")");
				}
			}
			if (lu < 0) throw new IllegalStateException("A pool with no water");
			c = k.y(lu, lv);
			for (int v = b0 - 1; v <= b1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) {
				boolean near = false;
				for (int dv = -1; dv <= 1 && !near; dv++) for (int du = -1; du <= 1 && !near; du++) near = wet(u + du, v + dv);
				if (near) k.relevel(u, v, c);
			}
			EstateGround gr = k.ground;
			for (int v = b0; v <= b1; v++) for (int u = a0; u <= a1; u++) {
				if (!wet(u, v)) continue;
				int[] p = k.plan(u, v);
				int i = gr.idx(p[0], p[1]);
				gr.use[i] = EstateGround.WATER;
				gr.h[i] = (short) (c - 3);
				k.b.column(p[0], p[1], c - 3, BED, gr.mason);
				set(k, u, c - 3, v, WATER);
				set(k, u, c - 2, v, WATER);
			}
			for (int v = b0 - 1; v <= b1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) {
				if (bank(u, v) == null) continue;
				for (int y = c - 4; y <= c - 2; y++) set(k, u, y, v, BANK);
				if (quay != null) k.F.retop(u, v, quay);
			}
			return this;
		}

		void laid() { if (c == Integer.MIN_VALUE) throw new IllegalStateException("The pool is laid first"); }

		/** A deck flush with the quays over the water of a rectangle. */
		void deck(int u0, int v0, int u1, int v1, BlockState deck) {
			laid();
			for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
				if (!wet(u, v)) continue;
				set(k, u, c - 1, v, deck);
				decked[u + v * N] = true;
			}
		}

		/**
		 * A bridge over the water of a rectangle that runs the way it is longer: a deck flush with the quays, a rail along each
		 * side where it crosses the water, and its banks left open at both ends. alongV: it runs along v (north to south).
		 */
		void bridge(int u0, int v0, int u1, int v1, boolean stone) {
			deck(u0, v0, u1, v1, stone ? BANK : st(Blocks.SPRUCE_PLANKS));
			boolean alongV = v1 - v0 >= u1 - u0;
			BlockState rail = stone ? RAIL : st(Blocks.SPRUCE_FENCE);
			for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
				boolean side = alongV ? u == u0 || u == u1 : v == v0 || v == v1;
				if (wet(u, v) && side) set(k, u, c, v, rail);
				if (!wet(u, v)) opened(u, v);
			}
		}

		/** A pier of planks on log posts from a bank into the water, a fence along its sides and end, open at its root. */
		void pier(int u0, int v0, int u1, int v1, Direction root) {
			deck(u0, v0, u1, v1, st(Blocks.SPRUCE_PLANKS));
			for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
				if (!wet(u, v)) continue;
				boolean corner = (u == u0 || u == u1) && (v == v0 || v == v1);
				if (corner || ((u == u0 || u == u1) && (v - v0) % 3 == 2)) { set(k, u, c - 3, v, st(Blocks.SPRUCE_LOG)); set(k, u, c - 2, v, st(Blocks.SPRUCE_LOG)); }
				int ru = u + root.getStepX(), rv = v + root.getStepZ();
				boolean atRoot = !wet(ru, rv);
				boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
				if (edge && !atRoot) set(k, u, c, v, st(Blocks.SPRUCE_FENCE));
				if (atRoot) opened(ru, rv);
			}
		}

		/** A boat slip: a ramp of stone stairs from the bank (u, v0..v1) down to the bed, running into the water towards in. */
		void slip(int u, int v0, int v1, Direction in) {
			laid();
			for (int v = v0; v <= v1; v++) {
				for (int i = 0; i <= 2; i++) {
					int su = u + in.getStepX() * i, sv = v + in.getStepZ() * i;
					k.step(su, c - 1 - i, sv, in.getOpposite());
				}
				opened(u, v);
			}
			steps++;
		}

		/** A lock gate across the water along v at u: spruce planks from the bed to the quay, a fence along its top. */
		void gate(int u) {
			laid();
			for (int v = b0; v <= b1; v++) {
				if (!wet(u, v)) continue;
				for (int y = c - 3; y <= c - 1; y++) set(k, u, y, v, st(Blocks.SPRUCE_PLANKS));
				set(k, u, c, v, st(Blocks.SPRUCE_FENCE));
			}
		}

		/**
		 * The rails and the steps: on every bank not opened, a rail at the quay's height, or every eighth cell along a
		 * straight bank a stair in the water up to it. At least one step is drawn unless stepless (a well, railed all round).
		 */
		void finish(BlockState rail, boolean stepped) {
			laid();
			for (int v = b0 - 1; v <= b1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) {
				Direction d = bank(u, v);
				if (d == null || open[u + v * N]) continue;
				int[] p = k.plan(u, v);
				if (k.b.get(p[0], c, p[1]) != null || k.b.cleared(p[0], c, p[1])) continue;
				int wu = u + d.getStepX(), wv = v + d.getStepZ();
				if (stepped && sides(u, v) == 1 && Math.floorMod(u + v, 8) == 0 && step(wu, wv, d)) continue;
				set(k, u, c, v, rail);
			}
			if (stepped && steps == 0) {
				for (int v = b0 - 1; v <= b1 + 1 && steps == 0; v++) for (int u = a0 - 1; u <= a1 + 1 && steps == 0; u++) {
					Direction d = bank(u, v);
					if (d == null || open[u + v * N] || sides(u, v) != 1) continue;
					int[] p = k.plan(u, v);
					BlockState at = k.b.get(p[0], c, p[1]);
					if (at != null && at != rail) continue;
					if (step(u + d.getStepX(), v + d.getStepZ(), d)) set(k, u, c, v, AIR);
				}
			}
		}

		private boolean step(int wu, int wv, Direction toWater) {
			if (!wet(wu, wv) || decked(wu, wv)) return false;
			int[] p = k.plan(wu, wv);
			BlockState s = k.b.get(p[0], c - 2, p[1]);
			if (s != WATER) return false;
			k.step(wu, c - 2, wv, toWater.getOpposite());
			steps++;
			return true;
		}
	}

	/* ------------------------------------------------------------------ small pieces, shared with EstateTrade */

	/** A block at a local cell, y in plan y, turned with the estate. */
	static void set(EstateKit k, int u, int y, int v, BlockState s) { k.F.set(u, y, v, s); }

	static void fill(EstateKit k, int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) { k.F.fill(u0, y0, v0, u1, y1, v1, s); }

	/** Light every dark place under cover in a box of local cells (plan y), with lanterns hung where there is a ceiling. */
	static void light(EstateKit k, int u0, int y0, int v0, int u1, int y1, int v1) {
		BlueprintLight.fill(k.F, u0, y0, v0, u1, y1, v1, BlueprintLight.Mode.LANTERNS);
	}

	/** The plan rectangle under a local one: {x0, z0, x1, z1}. */
	static int[] box(EstateKit k, int u0, int v0, int u1, int v1) {
		int[] a = k.plan(u0, v0), b = k.plan(u1, v1);
		return new int[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
	}

	/** A local rectangle from a building's plan box: {u0, v0, u1, v1}. */
	static int[] local(EstateKit k, BlueprintStyle.Building bd) {
		int ua = k.ground.lu(bd.ax, bd.az), va = k.ground.lv(bd.ax, bd.az), ub = k.ground.lu(bd.bx, bd.bz), vb = k.ground.lv(bd.bx, bd.bz);
		return new int[]{Math.min(ua, ub), Math.min(va, vb), Math.max(ua, ub), Math.max(va, vb)};
	}

	/** The first building drawn under an id, or null. */
	static BlueprintStyle.Building building(EstateKit k, String id) {
		for (BlueprintStyle.Building bd : k.b.buildings) if (id.equals(bd.id)) return bd;
		return null;
	}

	/** A tiled roof of the given look over a local rectangle (its eave line) at a height. */
	static void roof(EstateKit k, int u0, int v0, int u1, int v1, int y, Pal p) {
		int[] r = box(k, u0, v0, u1, v1);
		k.b.roof(r[0], r[1], r[2], r[3], y, p, -1);
	}

	/**
	 * A shed open on every side: posts at the corners and every fourth block, a beam round the top, a tiled roof, a paved
	 * floor; lit under its roof. h: the posts' height.
	 */
	static void shed(EstateKit k, int u0, int v0, int u1, int v1, int h, BlockState post, BlockState floor, Pal look) {
		int g = k.y((u0 + u1) / 2, (v0 + v1) / 2);
		for (int v = v0 - 1; v <= v1 + 1; v++) for (int u = u0 - 1; u <= u1 + 1; u++) k.relevel(u, v, g);
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) k.F.retop(u, v, floor);
		BlockState beamU = Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.X), beamV = Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z);
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			boolean eu = u == u0 || u == u1, ev = v == v0 || v == v1;
			if (!eu && !ev) continue;
			boolean p = (eu && ev) || (ev && (u - u0) % 4 == 0) || (eu && (v - v0) % 4 == 0);
			if (p) for (int y = g; y < g + h; y++) set(k, u, y, v, post);
			set(k, u, g + h, v, ev ? beamU : beamV);
		}
		roof(k, u0 - 1, v0 - 1, u1 + 1, v1 + 1, g + h + 1, look);
		light(k, u0, g, v0, u1, g + h - 1, v1);
	}

	/** A door in a local cell: lower half at y, opening out towards side. */
	static void door(EstateKit k, int u, int y, int v, Direction side, Block door) {
		BlockState d = door.defaultBlockState().setValue(DoorBlock.FACING, side.getOpposite());
		set(k, u, y, v, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		set(k, u, y + 1, v, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** A stone button on a wall, facing out towards d. */
	static BlockState button(Direction d) {
		return Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, d);
	}

	/** A bell hung from a beam over it. */
	static BlockState bell(Direction facing) {
		return Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, facing);
	}

	static BlockState copper() { return st(Blocks.COPPER_BLOCK.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED)); }

	static BlockState rod() { return st(Blocks.LIGHTNING_ROD.waxed().pick(WeatheringCopper.WeatherState.UNAFFECTED)); }

	/**
	 * A tower (the vault's, the lock-keeper's): Blueprint.pagoda centred at (cu, cv) on its ground, its way in to the given
	 * side with a step before it, lit on every floor. Returns the plan y of its ground floor (where one stands, less one).
	 */
	static int tower(EstateKit k, int cu, int cv, int floors, int r, Direction door, Pal look) {
		int turn = switch (door) { case WEST -> 1; case NORTH -> 2; case EAST -> 3; default -> 0; };
		int y = k.y(cu, cv);
		for (int v = cv - r - 1; v <= cv + r + 1; v++) for (int u = cu - r - 1; u <= cu + r + 1; u++) k.relevel(u, v, y);
		Frame f = k.at(cu, cv);
		if (look != null) f = f.with(Palette.of(look));
		f = f.turned(turn);
		f.pagoda(0, 0, 0, floors, r);
		if (f.rot != net.minecraft.world.level.block.Rotation.NONE) {
			// the pagoda's own step stands to the plan's south; the way in faces the given side instead
			int[] p = k.plan(cu, cv);
			BlockState stray = k.b.get(p[0], y, p[1] + r + 1);
			if (stray != null && stray.getBlock() == Blocks.STONE_BRICK_STAIRS) k.b.set(p[0], y, p[1] + r + 1, AIR);
		}
		set(k, cu + door.getStepX() * (r + 1), y, cv + door.getStepZ() * (r + 1), Blueprint.stair(Blocks.STONE_BRICK_STAIRS, door.getOpposite()));
		light(k, cu - r + 1, y + 1, cv - r + 1, cu + r - 1, y + 5 * floors - 1, cv + r - 1);
		return y;
	}

	/** Is a local cell clear of a pagoda's ladder and the wall beside it (both in plan coordinates, west of its middle)? */
	static boolean offLadder(EstateKit k, int cu, int cv, int r, int floors, int u, int v) {
		int[] c = k.plan(cu, cv), p = k.plan(u, v);
		int lx = c[0] - Math.max(2, r - floors + 1) + 1;
		return !(p[1] == c[1] - 1 && (p[0] == lx || p[0] == lx - 1));
	}

	/**
	 * A cellar under a building whose floor block is at plan y top: a room of the local rectangle, depth blocks high, its air
	 * kept dry (Blueprint.dry), walled, floored and roofed in stone. The way down is a ladder in a nook at (shaftU, v0), shut
	 * off from the room by a wall and a door at (shaftU, v0 + 1), with a trapdoor in the floor above. Lit with lanterns.
	 * Returns the plan y of the cellar's floor block.
	 */
	static int cellar(EstateKit k, int u0, int v0, int u1, int v1, int top, int depth, int shaftU) {
		int floor = top - 2 - depth, ceil = top - 1;
		BlockState stone = st(Blocks.STONE_BRICKS), deep = st(Blocks.DEEPSLATE_BRICKS), ladder = Furnish.facing(Blocks.LADDER, SOUTH);
		BlockState dr = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, SOUTH);
		for (int v = v0 - 1; v <= v1 + 1; v++) for (int u = u0 - 1; u <= u1 + 1; u++) {
			boolean ring = u == u0 - 1 || u == u1 + 1 || v == v0 - 1 || v == v1 + 1;
			boolean nook = v == v0 && Math.abs(u - shaftU) <= 1, doorway = v == v0 + 1 && u == shaftU;
			set(k, u, floor, v, deep);
			set(k, u, ceil, v, stone);
			for (int y = floor + 1; y < ceil; y++) {
				if (ring || (nook && u != shaftU)) set(k, u, y, v, stone);
				else if (nook) set(k, u, y, v, ladder);
				else if (doorway) {
					// the door between the nook and the room: dry, and nothing over it but wall
					if (y == floor + 1) k.F.dry(u, y, v, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
					else if (y == floor + 2) k.F.dry(u, y, v, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
					else set(k, u, y, v, stone);
				}
				else k.F.dry(u, y, v, AIR);
			}
		}
		set(k, shaftU, ceil, v0, ladder);
		set(k, shaftU, top, v0, Blueprint.st(Blocks.SPRUCE_TRAPDOOR).setValue(TrapDoorBlock.HALF, Half.TOP));
		light(k, u0, floor + 1, v0, u1, ceil - 1, v1);
		return floor;
	}
}
