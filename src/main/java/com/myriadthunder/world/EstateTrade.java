package com.myriadthunder.world;

import com.myriadthunder.world.EstateWater.Pool;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.EstateWater.QUAY;
import static com.myriadthunder.world.EstateWater.RAIL;
import static com.myriadthunder.world.EstateWater.barge;
import static com.myriadthunder.world.EstateWater.building;
import static com.myriadthunder.world.EstateWater.button;
import static com.myriadthunder.world.EstateWater.cellar;
import static com.myriadthunder.world.EstateWater.copper;
import static com.myriadthunder.world.EstateWater.door;
import static com.myriadthunder.world.EstateWater.frame;
import static com.myriadthunder.world.EstateWater.light;
import static com.myriadthunder.world.EstateWater.local;
import static com.myriadthunder.world.EstateWater.rod;
import static com.myriadthunder.world.EstateWater.set;
import static com.myriadthunder.world.EstateWater.stores;
import static com.myriadthunder.world.EstateWater.tower;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

/**
 * 2.5.1.6: the estates drawn as the counting house (shangguan 140; shangguan_b1 and b2, 90), the gaming hall (qiao, 90),
 * the warren (wen 140; wen_b1 and b2, 90) and the medicine market (ning 140; ning_b1 and b2, 90): design sections 5.4.2,
 * 5.4.6, 5.4.7 and 5.4.10 with the lore of 5.3.2, 5.3.6, 5.3.7 and 5.3.10.
 *
 * The cellars (the strong room, the ledger room, the gaming hall's old cellar) are a stone box under a building's floor,
 * their room kept dry (Blueprint.dry), reached by a ladder in a nook behind a door with a trapdoor in the floor above
 * (EstateWater.cellar). The gaming hall's ford is a drawn pool like the harbour's, closed on every side.
 */
final class EstateTrade {
	private EstateTrade() {}

	static final BlockState STONE = st(Blocks.STONE_BRICKS), SHELF = st(Blocks.BOOKSHELF), BARS = st(Blocks.IRON_BARS), PLANKS = st(Blocks.SPRUCE_PLANKS);

	/** The counting house: Shangguan's at 140, a branch's at 90. */
	static void countingHouse(EstateKit k) { if (k.N > 100) shangguan(k); else countingBranch(k); }

	/** The gaming hall (qiao, 90). */
	static void gamingHall(EstateKit k) { qiao(k); }

	/** The warren: Wen's lane quarter at 140, a branch's at 90. */
	static void warren(EstateKit k) { if (k.N > 100) wen(k); else warrenBranch(k); }

	/** The medicine market: Ning's at 140, a branch's at 90. */
	static void medicineMarket(EstateKit k) { if (k.N > 100) ning(k); else marketBranch(k); }

	/** The bands with the back and rear as one flat, so a building may stand across them; the wall ring and the gate by openness. */
	static void frameBack(EstateKit k, boolean towers) {
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.rear1, 0);
		k.flat(lo, n.mid0, hi, n.mid1, 0);
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(towers, false);
		k.gate(EstateKit.GATE_OPEN);
	}

	/** Where one stands inside a hall drawn over the rectangle: a block over its floor. */
	static int floor(EstateKit k, int u0, int v0, int u1, int v1) { return k.y((u0 + u1) / 2, (v0 + v1) / 2) + 1; }

	/** A quest place that reaches down into a cellar: as EstateKit.place, from y0 to y1 (plan y). */
	static void deepPlace(EstateKit k, String id, String label, int u0, int v0, int u1, int v1, int y0, int y1) {
		k.F.zone("place:" + id, label, Math.min(u0, u1), y0, Math.min(v0, v1), Math.max(u0, u1), y1, Math.max(v0, v1), -1, 0, 0);
	}

	/* ------------------------------------------------------------------ shangguan, 140 */

	/**
	 * Shangguan (140, guarded): the green-roofed counting-house in M (two floors, the one named roof) with its counters,
	 * ledger shelves and the Ledger-Keeper's desk, the stone balance before its door; the clerks' hall and the exchange in
	 * the flanks; the walled clerks' yard with its desks and the Thunder rod by the gate; the vault-tower in the rear right
	 * (the signature) with its iron door, the Master of the Vault at it, and the strong room under it with the ledger case.
	 */
	static void shangguan(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		k.wardens();
		int h0 = ax - 22, h1 = ax + 22, hv0 = 62, hv1 = 84;
		k.hall(h0, hv0, h1, hv1, 8, SOUTH, true, 2, k.roofed("green"));
		countingFloor(k, h0, hv0, h1, hv1);
		k.desk("office", ax - 11, hv1 - 9, SOUTH);
		k.court(h0, hv1 + 2, h1, 110, EstateKit.COURT);
		balance(k, ax, hv1 + 8);
		// the clerks' hall and the exchange in the flanks of M
		k.hall(8, 64, 34, 80, 6, SOUTH, false, 1);
		deskRows(k, 8, 64, 34, 80);
		k.hall(N - 1 - 34, 64, N - 1 - 8, 80, 6, SOUTH, false, 1);
		stores(k, N - 1 - 34, 64, N - 1 - 8, 80);
		counters(k, N - 1 - 34, 64, N - 1 - 8, 80);
		// the vault-tower: the signature, rear right
		k.signature(N - 1 - k.bands.t - k.bands.sig + 1, 4, () -> vault(k, 112, 26, 4, 5, WEST, true));
		// the walled clerks' yard and the Thunder rod, front left
		clerksYard(k, 6, 114, 40, 134, EAST, 4);
		for (int u : new int[]{h0 + 2, h1 - 2}) { k.lamp(u, 96); k.lamp(u, 108); }
		for (int u : new int[]{12, 30, N - 1 - 30, N - 1 - 12}) k.lamp(u, 84);
		for (int u : new int[]{ax - 20, ax + 20}) k.lamp(u, 118);
		k.quarters(EstateKit.BOTH);
		k.beasts(N - 1 - 14, N - 1 - 16);
	}

	/**
	 * A counting floor after SectPieces.tokenHall's furnishing, in plain blocks: two rows of ledger shelves either side of
	 * the middle, a long counter before them, barrels at its ends; the middle and the back rows by the stair kept clear.
	 */
	static void countingFloor(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2, half = (u1 - u0) / 2;
		for (int s = -1; s <= 1; s += 2) for (int d = 7; d <= half - 3; d++) {
			int u = mu + s * d;
			for (int row : new int[]{v0 + 4, v0 + 7}) { set(k, u, y, row, SHELF); set(k, u, y + 1, row, (d & 1) == 0 ? SHELF : Furnish.facing(Blocks.BARREL, Direction.UP)); }
			boolean end = d == 7 || d == half - 3;
			set(k, u, y, v1 - 6, end ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		}
	}

	/** Rows of clerks' desks: a lectern, a stool behind it, clear of the middle and the walls. */
	static void deskRows(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2;
		for (int v = v0 + 3; v <= v1 - 4; v += 4) for (int u = u0 + 3; u <= u1 - 3; u += 3) {
			if (Math.abs(u - mu) <= 2) continue;
			set(k, u, y, v + 1, Furnish.facing(Blocks.LECTERN, NORTH));
			set(k, u, y, v, Blueprint.stair(Blocks.SPRUCE_STAIRS, NORTH));
		}
	}

	/** A counter of smooth stone across a hall's front third, clear of its doorway. */
	static void counters(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2, v = v1 - 4;
		for (int u = u0 + 2; u <= u1 - 2; u++) {
			if (Math.abs(u - mu) <= 2) continue;
			set(k, u, y, v, Math.abs(u - mu) == 3 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		}
	}

	/** The motif before the counting-house door: a stone post, a beam of slabs, a chain at each end, a gold block in each pan. */
	static void balance(EstateKit k, int u, int v) {
		int g = k.y(u, v);
		for (int h = 0; h <= 2; h++) set(k, u, g + h, v, st(Blocks.STONE_BRICK_WALL));
		set(k, u, g + 3, v, st(Blocks.CHISELED_STONE_BRICKS));
		for (int o = 1; o <= 3; o++) for (int s = -1; s <= 1; s += 2) set(k, u + s * o, g + 3, v, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		for (int s = -1; s <= 1; s += 2) {
			set(k, u + 3 * s, g + 2, v, st(Blocks.IRON_CHAIN));
			set(k, u + 3 * s, g + 1, v, st(Blocks.GOLD_BLOCK));
		}
	}

	/** A Thunder rod: a copper column on a stone plinth with a lightning rod on top, slabs round its foot. */
	static void thunderRod(EstateKit k, int u, int v) {
		int g = k.y(u, v);
		set(k, u, g, v, STONE);
		set(k, u, g + 1, v, copper());
		set(k, u, g + 2, v, copper());
		set(k, u, g + 3, v, rod());
		for (Direction d : Direction.Plane.HORIZONTAL) set(k, u + d.getStepX(), g, v + d.getStepZ(), st(Blocks.STONE_BRICK_SLAB));
	}

	/**
	 * The walled clerks' yard: an inner wall three high round a paved rectangle, open three wide in the middle of one
	 * side, rows of desks (a lectern with a stool behind it) either side of a middle aisle, the Thunder rod in the middle.
	 */
	static void clerksYard(EstateKit k, int u0, int v0, int u1, int v1, Direction open, int step) {
		int mu = (u0 + u1) / 2, mv = (v0 + v1) / 2;
		k.court(u0, v0, u1, v1, EstateKit.COURT);
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			if (u != u0 && u != u1 && v != v0 && v != v1) continue;
			boolean gap = switch (open) {
				case EAST -> u == u1 && Math.abs(v - mv) <= 1;
				case WEST -> u == u0 && Math.abs(v - mv) <= 1;
				case NORTH -> v == v0 && Math.abs(u - mu) <= 1;
				default -> v == v1 && Math.abs(u - mu) <= 1;
			};
			if (gap) continue;
			int g = k.y(u, v);
			for (int h = 0; h <= 2; h++) set(k, u, g + h, v, STONE);
		}
		for (int v = v0 + 4; v <= v1 - 3; v += 4) for (int u = u0 + 3; u <= u1 - 3; u += step) {
			if (Math.abs(u - mu) < 3) continue;
			int g = k.y(u, v);
			set(k, u, g, v, Furnish.facing(Blocks.LECTERN, NORTH));
			set(k, u, g, v - 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, NORTH));
		}
		thunderRod(k, mu, mv);
		k.place("clerks_yard", "The clerks' yard and the Thunder rod", u0, v0, u1, v1);
		k.lamp(u0 + 2, v0 + 2);
		k.lamp(u1 - 2, v0 + 2);
		k.lamp(u0 + 2, v1 - 2);
		k.lamp(u1 - 2, v1 - 2);
	}

	/**
	 * The vault-tower: a pagoda with an iron door and a button either side of it, iron-barred windows, chests in its
	 * corners, a sealed chest at its foot by the loading door; the strong room under it (four deep, dry) with the ledger
	 * case of iron bars: two ledgers and one empty place. office: the Master of the Vault's desk at the door.
	 */
	static void vault(EstateKit k, int cu, int cv, int floors, int r, Direction way, boolean office) {
		int y = tower(k, cu, cv, floors, r, way, null);
		Direction along = way.getClockWise();
		int du = cu + way.getStepX() * r, dv = cv + way.getStepZ() * r, ox = way.getStepX(), oz = way.getStepZ(), ax = along.getStepX(), az = along.getStepZ();
		door(k, du, y + 1, dv, way, Blocks.IRON_DOOR);
		for (int s = -1; s <= 1; s += 2) {
			int wu = du + ax * s, wv = dv + az * s;
			set(k, wu + ox, y + 2, wv + oz, button(way));
			set(k, wu - ox, y + 2, wv - oz, button(way.getOpposite()));
		}
		// the windows barred
		for (int f = 0; f < floors; f++) {
			int rr = Math.max(2, r - f), yb = y + 5 * f;
			for (int d = -rr + 1; d <= rr - 1; d++) for (Direction s : Direction.Plane.HORIZONTAL) {
				int wu = cu + s.getStepX() * rr + (s.getStepX() == 0 ? d : 0), wv = cv + s.getStepZ() * rr + (s.getStepZ() == 0 ? d : 0);
				int[] p = k.plan(wu, wv);
				BlockState was = k.b.get(p[0], yb + 2, p[1]);
				if (was != null && was.getBlock() instanceof FenceBlock) set(k, wu, yb + 2, wv, BARS);
			}
		}
		for (int a = -1; a <= 1; a += 2) for (int c = -1; c <= 1; c += 2) k.chest(cu + a * (r - 1), y + 1, cv + c * (r - 1));
		// the next floor's two back corners, away from the door
		int r1 = Math.max(2, r - 1) - 1;
		for (int s = -1; s <= 1; s += 2) k.chest(cu - ox * r1 + ax * r1 * s, y + 6, cv - oz * r1 + az * r1 * s);
		// the loading door's sealed chest at the tower's foot, and its place
		k.chest(du + ox - 2 * ax, k.y(du + ox - 2 * ax, dv + oz - 2 * az), dv + oz - 2 * az);
		k.place("vault_door", "The vault-tower's loading door", Math.min(du + 3 * ox - 2 * ax, du + 2 * ax), Math.min(dv + 3 * oz - 2 * az, dv + 2 * az),
			Math.max(du + 3 * ox - 2 * ax, du + 2 * ax), Math.max(dv + 3 * oz - 2 * az, dv + 2 * az));
		k.hook("vault_escort", du + 2 * ox, k.y(du + 2 * ox, dv + 2 * oz), dv + 2 * oz);
		if (office) k.desk("office", du + 3 * ox - 2 * ax, dv + 3 * oz - 2 * az, along);
		// the strong room under it, and the ledger case at its far side from the ladder
		int q = r - 2;
		int fl = cellar(k, cu - q, cv - q, cu + q, cv + q, y, 4, cu + 2), fy = fl + 1;
		for (int o = -1; o <= 1; o++) {
			if (o != 0) { set(k, cu + o, fy, cv + q, SHELF); set(k, cu + o, fy + 1, cv + q, SHELF); }
			set(k, cu + o, fy, cv + q - 1, BARS);
			set(k, cu + o, fy + 1, cv + q - 1, BARS);
			set(k, cu + o, fy + 2, cv + q, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
			set(k, cu + o, fy + 2, cv + q - 1, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		}
		k.chest(cu - q, fy, cv + q);
		light(k, cu - q, fy, cv - q, cu + q, fy + 3, cv + q);
		deepPlace(k, "strong_room", "The strong room", cu - q - 1, cv - q - 1, cu + q + 1, cv + q + 1, fl - 1, y);
		deepPlace(k, "third_ledger", "The ledger case with one empty place", cu - 1, cv + q - 1, cu + 1, cv + q, fl, fy + 3);
		k.hook("third_book", cu, fy, cv + q - 2);
	}

	/* ------------------------------------------------------------------ the branches, 90 */

	/**
	 * A counting-house branch (90): the counting hall in M with the balance before its door, the clerks' yard with the
	 * Thunder rod by the gate, and in the rear right the branch's mark: the casting floor of the mint with the Peak's
	 * wardens' posts at its door (shangguan_b1), or the single vault-tower with the pill price board and the dues counter
	 * (shangguan_b2).
	 */
	static void countingBranch(EstateKit k) {
		int N = k.N, ax = k.axis;
		frameBack(k, k.e.tier >= 5);
		k.wardens();
		int h0 = ax - 18, h1 = ax + 18, hv0 = 40, hv1 = 56;
		k.hall(h0, hv0, h1, hv1, 7, SOUTH, true, 1);
		countingFloor(k, h0, hv0, h1, hv1);
		k.court(h0, hv1 + 2, h1, 68, EstateKit.COURT);
		balance(k, ax, hv1 + 7);
		boolean mint = !k.e.seat.endsWith("_b2");
		int su = N - 1 - k.bands.t - k.bands.sig + 1;
		k.signature(su, 4, () -> {
			if (mint) castingFloor(k, su + 3, 8, su + 23, 24);
			else {
				vault(k, 72, 17, 3, 4, WEST, false);
				priceBoard(k, 72, 28);
			}
		});
		clerksYard(k, 4, 72, 16, 85, EAST, 3);
		for (int u : new int[]{h0 + 2, h1 - 2}) k.lamp(u, 66);
		k.quarters(EstateKit.BOTH);
		k.beasts(N - 1 - 10, N - 1 - 12);
	}

	/** shangguan_b1: the casting floor: blast furnaces along the back, anvils and cauldrons, the mould table by the door. */
	static void castingFloor(EstateKit k, int u0, int v0, int u1, int v1) {
		k.hall(u0, v0, u1, v1, 6, SOUTH, false, 1);
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2;
		for (int u = u0 + 2; u <= u1 - 2; u += 2) set(k, u, y, v0 + 1, Furnish.facing((u - u0) % 4 == 0 ? Blocks.BLAST_FURNACE : Blocks.FURNACE, SOUTH));
		for (int u = u0 + 3; u <= u1 - 3; u += 3) {
			if (Math.abs(u - mu) <= 2) continue;
			set(k, u, y, v0 + 5, Furnish.facing(Blocks.ANVIL, EAST));
			set(k, u, y, v0 + 9, st(Blocks.CAULDRON));
		}
		// the mould table by the door: "they show you the mould before you touch the silver"
		set(k, mu + 3, y, v1 - 2, st(Blocks.SMITHING_TABLE));
		set(k, mu + 4, y, v1 - 2, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		set(k, mu + 5, y, v1 - 2, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		k.place("casting_floor", "The casting floor of the mint", u0, v0, u1, v1);
		// the Peak's wardens guard its doors by custom: two day posts, hooks for a later build
		int g = k.y(mu, v1 + 2);
		k.hook("peak_wardens", mu - 3, g, v1 + 2);
		k.hook("peak_wardens", mu + 3, g, v1 + 2);
	}

	/** shangguan_b2: the pill price board facing the gate (blank signs on dark oak, under a little roof) and the dues counter before it. */
	static void priceBoard(EstateKit k, int u, int v) {
		int g = k.y(u, v);
		for (int o = -2; o <= 2; o++) {
			for (int h = 0; h <= 2; h++) set(k, u + o, g + h, v, st(Blocks.DARK_OAK_PLANKS));
			set(k, u + o, g + 1, v + 1, Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, SOUTH));
			set(k, u + o, g + 2, v + 1, Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, SOUTH));
		}
		for (int o = -3; o <= 3; o++) { set(k, u + o, g + 3, v, st(Blocks.DARK_OAK_SLAB)); set(k, u + o, g + 3, v + 1, st(Blocks.DARK_OAK_SLAB)); }
		for (int o = -2; o <= 2; o++) set(k, u + o, k.y(u + o, v + 3), v + 3, Math.abs(o) == 2 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		k.place("price_board", "The pill price board and the dues counter", u - 3, v, u + 3, v + 4);
		k.hook("dues", u, k.y(u, v + 4), v + 4);
	}

	/* ------------------------------------------------------------------ qiao, 90 */

	/**
	 * Qiao (90, the river inn): the main floor (two floors, smooth stone tables with bone dice in pairs showing one face,
	 * the watched table and the Master of the House Floor); the private rooms off a corridor and the kitchen that never
	 * closes (lit smokers and furnaces, no campfire) in the west flank; the vault of markers behind iron bars (the
	 * signature, rear left) with the Keeper of Markers' lectern; the closed ford across G under a bridge on the gate path;
	 * the cellar under the oldest hall, the head's.
	 */
	static void qiao(EstateKit k) {
		int N = k.N, ax = k.axis;
		EstateKit.Bands n = k.bands;
		int lo = n.t, hi = N - 1 - n.t;
		// the back and rear as one flat, M and G as another, so that no stair climbs the gate path at the ford
		k.flat(lo, n.back0, hi, n.rear1, 0);
		k.flat(lo, n.mid0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(k.e.tier >= 5, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		int m0 = ax - 15, m1 = ax + 15, mv0 = 41, mv1 = 61;
		k.hall(m0, mv0, m1, mv1, 8, SOUTH, true, 2);
		gameFloor(k, m0, mv0, m1, mv1);
		k.court(m0, mv1 + 2, m1, 69, EstateKit.COURT);
		// the private rooms and the kitchen, their doors to the east
		k.hall(5, 38, 21, 54, 6, EAST, false, 1);
		privateRooms(k, 5, 38, 21, 54);
		k.hall(5, 59, 21, 65, 5, EAST, false, 1);
		kitchen(k, 5, 59, 21, 65);
		// the vault of markers: the signature, rear left
		k.signature(3, 3, () -> markers(k, 8, 10, 20, 20));
		// the ford: three wide across G, the gate path over it on a bridge
		Pool p = new Pool(k).add(6, 72, N - 1 - 6, 74);
		p.lay(QUAY);
		p.bridge(ax - 2, 70, ax + 2, 76, false);
		p.finish(RAIL, true);
		k.place("ford", "The river crossing", 5, 71, N - 1 - 5, 75);
		for (int u : new int[]{12, 26, N - 1 - 26, N - 1 - 12}) k.lamp(u, 69);
		for (int u : new int[]{10, N - 1 - 10}) k.lamp(u, 77);
		for (int u : new int[]{m0 + 2, m1 - 2}) k.lamp(u, 67);
		k.quarters(EstateKit.RIGHT);
		// the cellar under the oldest hall, where the knucklebone dice wait
		BlueprintStyle.Building rh = building(k, "estate rear hall");
		if (rh != null) {
			int[] r = local(k, rh);
			int c0 = r[0] + 2, c1 = r[2] - 2, w0 = r[1] + 4, w1 = r[3] - 2;
			int fl = cellar(k, c0, w0, c1, w1, rh.y, 4, c0 + 1), fy = fl + 1;
			int cu = (c0 + c1) / 2, cv = (w0 + w1) / 2;
			for (int o = -1; o <= 1; o++) set(k, cu + o, fy, cv, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
			set(k, cu - 1, fy + 1, cv, st(Blocks.BONE_BLOCK));
			set(k, cu + 1, fy + 1, cv, st(Blocks.BONE_BLOCK));
			for (int u = c1 - 3; u <= c1; u++) set(k, u, fy, w1, Furnish.facing(Blocks.BARREL, Direction.UP));
			k.chest(c1, fy, w0 + 2);
			deepPlace(k, "cellar", "The cellar under the oldest hall", c0 - 1, w0 - 1, c1 + 1, w1 + 1, fl - 1, rh.y);
			k.hook("cellar", cu, fy, cv + 1);
		}
		k.beasts(N - 1 - 10, N - 1 - 12);
	}

	/** The main floor's tables: smooth stone with stools either side, a pair of bone dice on each; the watched table and its master. */
	static void gameFloor(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2;
		int[] starts = {u0 + 2, u0 + 7, mu + 5, mu + 10};
		for (int v = v0 + 4; v <= v1 - 5; v += 5) for (int a : starts) {
			for (int o = 0; o < 4; o++) {
				set(k, a + o, y, v, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
				set(k, a + o, y, v - 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, NORTH));
				set(k, a + o, y, v + 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, SOUTH));
			}
			set(k, a + 1, y + 1, v, st(Blocks.BONE_BLOCK));
			set(k, a + 2, y + 1, v, st(Blocks.BONE_BLOCK));
		}
		// the watched table: the second on the west of the middle row, the Master of the House Floor at its end
		int wv = v0 + 9, wa = u0 + 7;
		k.desk("office", wa + 5, wv, WEST);
		k.place("fair_game", "The watched table", wa - 1, wv - 2, wa + 5, wv + 2);
		k.hook("fair_game", wa + 2, y, wv + 2);
	}

	/** The private rooms: three walled cells either side of a corridor from the door, each with its door, a table and its dice. */
	static void privateRooms(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2;
		int n = mv - 2, s = mv + 2, c1 = u0 + 6, c2 = u0 + 11;
		for (int u = u0 + 1; u <= u1 - 1; u++) for (int h = 0; h <= 3; h++) { set(k, u, y + h, n, PLANKS); set(k, u, y + h, s, PLANKS); }
		for (int c : new int[]{c1, c2}) for (int h = 0; h <= 3; h++) {
			for (int v = v0 + 1; v < n; v++) set(k, c, y + h, v, PLANKS);
			for (int v = s + 1; v <= v1 - 1; v++) set(k, c, y + h, v, PLANKS);
		}
		int[][] rooms = {{u0 + 1, c1 - 1}, {c1 + 1, c2 - 1}, {c2 + 1, u1 - 1}};
		for (int[] rm : rooms) {
			int du = (rm[0] + rm[1]) / 2;
			door(k, du, y, n, NORTH, Blocks.SPRUCE_DOOR);
			door(k, du, y, s, SOUTH, Blocks.SPRUCE_DOOR);
			for (int[] side : new int[][]{{v0 + 1, n - 1}, {s + 1, v1 - 1}}) {
				int tv = (side[0] + side[1]) / 2, tu = rm[0] + 1;
				set(k, tu, y, tv, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
				set(k, tu, y + 1, tv, st(Blocks.BONE_BLOCK));
				set(k, tu + 1, y, tv, Blueprint.stair(Blocks.SPRUCE_STAIRS, EAST));
			}
		}
		k.place("private_rooms", "The private rooms", u0, v0, u1, v1);
	}

	/** The kitchen that never closes: lit smokers and furnaces along the back, barrels and a cauldron, a long table. */
	static void kitchen(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1);
		for (int u = u0 + 2; u <= u1 - 2; u++) {
			Block b = (u & 1) == 0 ? Blocks.SMOKER : Blocks.FURNACE;
			set(k, u, y, v0 + 1, Furnish.facing(b, SOUTH).setValue(BlockStateProperties.LIT, true));
		}
		for (int u = u0 + 2; u <= u1 - 4; u += 2) set(k, u, y, v1 - 1, (u & 2) == 0 ? Furnish.facing(Blocks.BARREL, Direction.UP) : st(Blocks.CAULDRON));
		for (int u = u0 + 4; u <= u1 - 5; u++) set(k, u, y, (v0 + v1) / 2, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		k.place("kitchen", "The kitchen that never closes", u0, v0, u1, v1);
	}

	/** The vault of markers: an iron-bar screen with an iron door across a small hall, chests behind it, the Keeper of Markers' lectern before it. */
	static void markers(EstateKit k, int u0, int v0, int u1, int v1) {
		k.hall(u0, v0, u1, v1, 6, SOUTH, false, 1);
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2, sv = v0 + 4;
		for (int u = u0 + 1; u <= u1 - 1; u++) {
			boolean post = Math.abs(u - mu) == 1;
			for (int h = 0; h <= 2; h++) if (u != mu || h == 2) set(k, u, y + h, sv, post || u == mu ? STONE : BARS);
		}
		door(k, mu, y, sv, SOUTH, Blocks.IRON_DOOR);
		set(k, mu + 1, y + 1, sv + 1, button(SOUTH));
		set(k, mu - 1, y + 1, sv - 1, button(NORTH));
		for (int u = u0 + 2; u <= u1 - 2; u += 2) if (u != mu) k.chest(u, y, v0 + 1);
		k.desk("office", mu - 3, sv + 2, NORTH);
		k.place("markers", "The vault of markers", u0, v0, u1, v1);
		k.hook("markers", mu, y, sv + 2);
	}

	/* ------------------------------------------------------------------ wen, 140 */

	/**
	 * Wen (140, closed): a back-lane quarter. The gate lane runs straight in between two rows of respectable shop-houses
	 * (two floors) facing it; the main shop on the west of the lane holds the Quiet Clerk's listening room, the blind
	 * hand-off hatch and, under it, the ledger room (the signature) with the locked case of the oldest pages and the eye
	 * in a keyhole over its door. Three safe-houses stand at the ends of their own lanes in the flanks, the Keeper of the
	 * Lanes at the lane gate. The household sleeps in the flank dorms, each with a shop front. No lamp outside a hall.
	 */
	static void wen(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		unlit(k);
		k.wardens();
		for (int[] r : new int[][]{{56, 64}, {70, 78}, {114, 122}}) {
			shopHouse(k, ax - 19, r[0], ax - 7, r[1], EAST);
			shopHouse(k, ax + 7, r[0], ax + 19, r[1], WEST);
		}
		shopHouse(k, ax + 7, 86, ax + 21, 100, WEST);
		k.signature(ax - 36, 72, () -> mainShop(k, ax - 21, 86, ax - 7, 100, true));
		// the three safe-houses and their lanes
		safeHouse(k, 1, 8, 80, EAST, 15, ax - 3);
		safeHouse(k, 2, N - 1 - 14, 80, WEST, ax + 3, N - 1 - 15);
		safeHouse(k, 3, 8, 100, EAST, 15, ax - 3);
		k.desk("office", ax - 5, N - 1 - k.bands.t - 9, EAST);
		k.quarters(EstateKit.BOTH);
		shopFronts(k);
	}

	/** No lamp outside a hall: the approach keeps its half steps but not its two lamps. */
	static void unlit(EstateKit k) {
		k.approached = true;
		k.ground.steps();
	}

	/** A respectable shop-house of two floors, its door to the lane: a shop counter across its front, clear of the doorway. */
	static void shopHouse(EstateKit k, int u0, int v0, int u1, int v1, Direction way) {
		k.hall(u0, v0, u1, v1, 8, way, false, 2);
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2;
		int cu = way == EAST ? u1 - 3 : u0 + 3;
		for (int v = v0 + 1; v <= v1 - 1; v++) {
			if (Math.abs(v - mv) <= 2) continue;
			set(k, cu, y, v, Math.abs(v - mv) == 3 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		}
	}

	/**
	 * The main shop (door east, two floors): across its north third the counter and, beside it, the Quiet Clerk's listening
	 * room walled off with the blind hand-off hatch in its wall; behind the counter the trapdoor and the ladder down to the
	 * ledger room, five deep and dry, with its shelves, its table, the locked case of the oldest pages behind iron bars,
	 * and the eye in a keyhole (an observer) over its door. clerk: the Quiet Clerk's desk in the listening room.
	 */
	static void mainShop(EstateKit k, int u0, int v0, int u1, int v1, boolean clerk) {
		k.hall(u0, v0, u1, v1, 8, EAST, false, 2);
		BlueprintStyle.Building bd = k.b.buildings.get(k.b.buildings.size() - 1);
		int y = floor(k, u0, v0, u1, v1);
		int line = v0 + 5, l0 = u1 - 6;
		// the listening room in the north-east corner, and the counter west of it
		for (int h = 0; h <= 3; h++) {
			for (int u = l0; u <= u1 - 1; u++) set(k, u, y + h, line, PLANKS);
			for (int v = v0 + 1; v < line; v++) set(k, l0, y + h, v, PLANKS);
		}
		door(k, l0, y, v0 + 3, WEST, Blocks.SPRUCE_DOOR);
		int hu = l0 + 2;
		set(k, hu, y, line, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		set(k, hu, y + 1, line, st(Blocks.SPRUCE_TRAPDOOR).setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, SOUTH));
		for (int u = u0 + 4; u < l0; u++) set(k, u, y, line, u == u0 + 4 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		if (clerk) k.desk("office", l0 + 3, v0 + 2, EAST);
		k.place("quiet_clerk", "The Quiet Clerk's listening room", l0, v0, u1, line);
		k.hook("quiet_clerk", l0 + 2, y, v0 + 3);
		k.place("handoff", "The blind hand-off hatch", hu - 1, line - 1, hu + 1, line + 1);
		k.hook("handoff", hu, y, line + 1);
		// the ledger room under the shop
		int c0 = u0 + 2, c1 = u1 - 2, w0 = v0 + 2, w1 = v1 - 2, shaft = u0 + 5;
		int fl = cellar(k, c0, w0, c1, w1, bd.y, 5, shaft), fy = fl + 1;
		set(k, shaft, fy + 2, w0 + 1, Furnish.facing(Blocks.OBSERVER, SOUTH));
		for (int v = w0 + 3; v <= w1 - 2; v++) for (int h = 0; h <= 2; h++) { set(k, c0, fy + h, v, SHELF); set(k, c1, fy + h, v, SHELF); }
		int cu = (c0 + c1) / 2, cv = (w0 + w1) / 2;
		for (int o = -1; o <= 1; o++) set(k, cu + o, fy, cv, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		set(k, cu, fy, cv - 1, Blueprint.stair(Blocks.SPRUCE_STAIRS, NORTH));
		set(k, cu - 2, fy, cv, Furnish.facing(Blocks.LECTERN, EAST));
		// the locked case of the oldest pages: shelves behind iron bars against the far wall
		for (int o = -2; o <= 2; o++) {
			for (int h = 0; h <= 1; h++) { set(k, cu + o, fy + h, w1, o == 0 ? st(Blocks.CHISELED_BOOKSHELF) : SHELF); set(k, cu + o, fy + h, w1 - 1, BARS); }
			set(k, cu + o, fy + 2, w1, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
			set(k, cu + o, fy + 2, w1 - 1, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		}
		light(k, c0, fy, w0, c1, fy + 4, w1);
		deepPlace(k, "ledger_room", "The ledger room", c0 - 1, w0 - 1, c1 + 1, w1 + 1, fl - 1, bd.y);
		deepPlace(k, "oldest_pages", "The locked case of the oldest pages", cu - 2, w1 - 1, cu + 2, w1, fl, fy + 3);
		k.hook("oldest_pages", cu, fy, w1 - 2);
	}

	/**
	 * A safe-house (7 by 7, a door), at the end of its own lane from the gate lane: a false shelf of books across it and,
	 * behind it, the bed. i: its number; (u0, v0) its north-west corner; way: its door's side; the lane from a0 to a1.
	 */
	static void safeHouse(EstateKit k, int i, int u0, int v0, Direction way, int a0, int a1) {
		int u1 = u0 + 6, v1 = v0 + 6, mv = v0 + 3;
		k.hall(u0, v0, u1, v1, 5, way, false, 1);
		int y = floor(k, u0, v0, u1, v1);
		int su = way == EAST ? u0 + 3 : u1 - 3, bu = way == EAST ? u0 + 1 : u1 - 1;
		for (int v = v0 + 1; v <= v1 - 1; v++) for (int h = 0; h <= 2; h++) if (v != v1 - 1 || h == 2) set(k, su, y + h, v, SHELF);
		door(k, su, y, v1 - 1, way.getOpposite(), Blocks.SPRUCE_DOOR);
		k.F.bed(bu, y, v0 + 1, SOUTH);
		for (int u = Math.min(a0, a1); u <= Math.max(a0, a1); u++) for (int v = mv - 1; v <= mv + 1; v++) {
			int[] p = k.plan(u, v);
			if (k.ground.useAt(p[0], p[1]) == EstateGround.INSIDE && k.b.get(p[0], k.y(u, v), p[1]) == null) k.F.retop(u, v, st(Blocks.PACKED_MUD));
		}
		k.place("safe_house_" + i, "A safe-house", u0, v0, u1, v1);
	}

	/** Every flank dorm gets a shop front: a barrel counter either side of its door and an awning of slabs over it. */
	static void shopFronts(EstateKit k) {
		for (BlueprintStyle.Building bd : k.b.buildings) {
			if (!"estate dorm".equals(bd.id)) continue;
			int[] r = local(k, bd);
			int mu = (r[0] + r[2]) / 2, v = r[3] + 1, y = bd.y + 1;
			for (int s = -1; s <= 1; s += 2) {
				set(k, mu + 2 * s, y, v, Furnish.facing(Blocks.BARREL, Direction.UP));
				set(k, mu + 3 * s, y, v, Furnish.facing(Blocks.BARREL, Direction.UP));
			}
			for (int u = mu - 3; u <= mu + 3; u++) if (Math.abs(u - mu) != 1) set(k, u, y + 3, v, Blueprint.slabTop(Blocks.SPRUCE_SLAB));   // the doorway lanterns hang on chains at mu - 1 and mu + 1
		}
	}

	/* ------------------------------------------------------------------ wen_b1 and b2, 90 */

	/**
	 * A warren branch (90): four lane houses either side of the gate lane, the main shop with the listening room, the
	 * hatch and the ledger room under it (the signature), three safe-houses in the flanks; across the lane the branch's
	 * mark: the tea shop and its rumour counter (wen_b1), or the letter drop behind closed shutters (wen_b2). No lamp
	 * outside a hall.
	 */
	static void warrenBranch(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		unlit(k);
		k.wardens();
		shopHouse(k, ax - 16, 38, ax - 6, 46, EAST);
		shopHouse(k, ax + 6, 38, ax + 16, 46, WEST);
		k.signature(ax - 22, 46, () -> mainShop(k, ax - 18, 52, ax - 6, 66, false));
		boolean letters = k.e.seat.endsWith("_b2");
		int t0 = ax + 6, t1 = ax + 18, tv0 = 52, tv1 = 66;
		k.hall(t0, tv0, t1, tv1, 6, WEST, false, 1);
		if (letters) letterDrop(k, t0, tv0, t1, tv1);
		else teaShop(k, t0, tv0, t1, tv1);
		safeHouse(k, 1, 5, 47, EAST, 12, ax - 1);
		safeHouse(k, 2, N - 1 - 11, 47, WEST, ax + 1, N - 1 - 12);
		safeHouse(k, 3, 5, 73, EAST, 12, ax - 1);
		k.quarters(EstateKit.BOTH);
		shopFronts(k);
	}

	/** wen_b1: the tea shop: the rumour counter across its back, tea tables with stools and pots for the Hall's inspectors. */
	static void teaShop(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2, cu = u1 - 3;
		for (int v = v0 + 2; v <= v1 - 2; v++) set(k, cu, y, v, Math.abs(v - mv) == 4 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		for (int v = v0 + 2; v <= v1 - 2; v += 2) set(k, u1 - 1, y, v, Furnish.facing(Blocks.BARREL, Direction.UP));
		set(k, cu, y + 1, mv, st(Blocks.DECORATED_POT));
		for (int tv : new int[]{v0 + 3, v1 - 3}) {
			int tu = u0 + 3;
			for (int o = 0; o <= 1; o++) set(k, tu + o, y, tv, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
			set(k, tu, y + 1, tv, st(Blocks.FLOWER_POT));
			set(k, tu - 1, y, tv, Blueprint.stair(Blocks.SPRUCE_STAIRS, WEST));
			set(k, tu + 2, y, tv, Blueprint.stair(Blocks.SPRUCE_STAIRS, EAST));
		}
		k.place("rumour_counter", "The rumour counter and the tea table", u0, v0, u1, v1);
		k.hook("rumours", cu - 1, y, mv);
	}

	/**
	 * wen_b2: the letter drop: shutters (trapdoors) closed over windows on its walls, a plank wall across its back with
	 * a blind hatch in it and a chest behind, and a door for the house's own at its end. Lit inside only.
	 */
	static void letterDrop(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2, pu = u1 - 3;
		BlockState shut = st(Blocks.SPRUCE_TRAPDOOR).setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM);
		for (int u : new int[]{u0 + 2, (u0 + u1) / 2, u1 - 2}) {
			set(k, u, y + 1, v0, shut.setValue(TrapDoorBlock.FACING, SOUTH));
			set(k, u, y + 1, v1, shut.setValue(TrapDoorBlock.FACING, NORTH));
		}
		for (int v : new int[]{v0 + 3, v1 - 3}) set(k, u1, y + 1, v, shut.setValue(TrapDoorBlock.FACING, WEST));
		for (int v = v0 + 1; v <= v1 - 1; v++) for (int h = 0; h <= 3; h++) set(k, pu, y + h, v, PLANKS);
		set(k, pu, y, mv, Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
		set(k, pu, y + 1, mv, st(Blocks.SPRUCE_TRAPDOOR).setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, WEST));
		set(k, pu + 1, y, mv, st(Blocks.CHEST));
		door(k, pu, y, v0 + 1, WEST, Blocks.SPRUCE_DOOR);
		k.place("letter_drop", "The letter drop", pu - 2, v0, u1, v1);
		k.hook("letter_drop", pu - 1, y, mv);
	}

	/* ------------------------------------------------------------------ ning, 140 */

	/**
	 * Ning (140, open): the long pharmacy hall in M (the signature) with its bell over the door on a dark oak beam, its
	 * counter of packets, its shelves, the label desk of the Chief Apothecary, the public price board on its front wall;
	 * three drying yards in the west flank; the herb garden in the east flank; the herb canal along the back band with a
	 * barge at its mooring and the Warden of the Herb River overlooking it; a grove at the back; the apprentices' dorms in
	 * the east flank.
	 */
	static void ning(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		k.wardens();
		int h0 = ax - 22, h1 = ax + 22, hv0 = 70, hv1 = 86;
		k.signature(ax - 22, 66, () -> pharmacy(k, h0, hv0, h1, hv1, true, 10));
		k.court(h0, hv1 + 2, h1, 110, EstateKit.COURT);
		// the herb canal along the back band, the barge at its mooring
		Pool p = new Pool(k).add(10, 6, N - 1 - 10, 8);
		p.lay(QUAY);
		barge(k, p, 30, 6, 37, 7);
		for (int u : new int[]{29, 38}) set(k, u, p.c, 9, st(Blocks.SPRUCE_FENCE));
		p.finish(RAIL, true);
		k.place("barge", "The herb barge at its mooring", 28, 5, 39, 10);
		k.hook("barge", 33, p.c, 9);
		k.place("herb_canal", "The herb canal", 9, 5, N - 1 - 9, 9);
		k.desk("office", 49, 17, NORTH);
		// three drying yards in the west flank, the herb garden in the east
		for (int v0 : new int[]{56, 74, 92}) dryingYard(k, 6, v0, 38, v0 + 12);
		herbGarden(k, N - 1 - 34, 90, N - 1 - 6, 108);
		grove(k, 6, 18, 40, 46);
		for (int u : new int[]{h0 + 2, h1 - 2}) { k.lamp(u, 98); k.lamp(u, 108); }
		for (int u : new int[]{20, 50, 88, 118}) k.lamp(u, 12);
		for (int u : new int[]{ax - 20, ax + 20}) k.lamp(u, 118);
		k.quarters(EstateKit.RIGHT);
		k.beasts(N - 1 - 14, N - 1 - 16);
	}

	/**
	 * The long pharmacy hall, door south: shelves of drawers either side of the middle, the counter of paper packets
	 * before them, the label desk (office: the Chief Apothecary's desk there), the bell hung from a dark oak beam over the
	 * door, the public price board of blank signs on the front wall either side of it.
	 */
	static void pharmacy(EstateKit k, int u0, int v0, int u1, int v1, boolean office, int boardAt) {
		k.hall(u0, v0, u1, v1, 7, SOUTH, false, 1);
		int y = floor(k, u0, v0, u1, v1), mu = (u0 + u1) / 2, half = (u1 - u0) / 2;
		for (int s = -1; s <= 1; s += 2) for (int d = 5; d <= half - 3; d++) {
			int u = mu + s * d;
			set(k, u, y, v0 + 5, (d & 1) == 0 ? Furnish.facing(Blocks.BARREL, Direction.UP) : st(Blocks.CHISELED_BOOKSHELF));
			set(k, u, y + 1, v0 + 5, (d & 1) == 0 ? st(Blocks.CHISELED_BOOKSHELF) : Furnish.facing(Blocks.BARREL, Direction.UP));
			set(k, u, y, v1 - 5, d == 5 || d == half - 3 ? Furnish.facing(Blocks.BARREL, Direction.UP) : Blueprint.slabTop(Blocks.SMOOTH_STONE_SLAB));
			if ((d % 3) == 0) set(k, u, y + 1, v1 - 5, Furnish.candles(1, false));
		}
		int lu = mu - 9, lv = v1 - 7;
		if (office) k.desk("office", lu, lv, SOUTH);
		else set(k, lu, y, lv + 1, Furnish.facing(Blocks.LECTERN, NORTH));
		k.place("label_desk", "The label desk", lu - 2, lv - 1, lu + 2, lv + 2);
		k.hook("label_test", lu + 1, y, lv);
		// the bell over the door, hung from a dark oak beam out of the wall
		BlockState beam = Blueprint.axis(Blocks.DARK_OAK_LOG, Direction.Axis.Z);
		set(k, mu, y + 5, v1 + 1, beam);
		set(k, mu, y + 5, v1 + 2, beam);
		set(k, mu, y + 4, v1 + 1, Blueprint.stair(Blocks.DARK_OAK_STAIRS, NORTH).setValue(net.minecraft.world.level.block.StairBlock.HALF, Half.TOP));
		set(k, mu, y + 4, v1 + 2, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, EAST));
		k.hook("wrong_bell", mu, k.y(mu, v1 + 4), v1 + 4);
		// the public price board: blank dark oak signs on the front wall, either side of the door
		for (int s = -1; s <= 1; s += 2) for (int d = 4; d <= boardAt; d += 2) set(k, mu + s * d, y + 1, v1 + 1, Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, SOUTH));
		k.place("price_board", "The public price board", mu - boardAt, v1 + 1, mu + boardAt, v1 + 3);
	}

	/** A drying yard: rows of fence racks hung with dried kelp and hay, barrels and composters along its edge. */
	static void dryingYard(EstateKit k, int u0, int v0, int u1, int v1) {
		k.court(u0, v0, u1, v1, EstateKit.YARD);
		for (int v = v0 + 2; v <= v1 - 3; v += 3) for (int u = u0 + 2; u <= u1 - 2; u += 2) {
			int g = k.y(u, v);
			set(k, u, g, v, st(Blocks.SPRUCE_FENCE));
			set(k, u, g + 1, v, ((u / 2 + v) & 1) == 0 ? st(Blocks.DRIED_KELP_BLOCK) : st(Blocks.HAY_BLOCK));
		}
		for (int u = u0 + 1; u <= u0 + 5; u++) set(k, u, k.y(u, v1), v1, st(Blocks.COMPOSTER));
		for (int u = u1 - 5; u <= u1 - 1; u++) set(k, u, k.y(u, v1), v1, Furnish.facing(Blocks.BARREL, Direction.UP));
		k.place("drying_yard_" + v0, "A drying yard", u0, v0, u1, v1);
		k.lamp((u0 + u1) / 2, v1);
	}

	/** The herb garden: rows of ferns, bushes and flowers on grass (no spirit herbs), a path down its middle. */
	static void herbGarden(EstateKit k, int u0, int v0, int u1, int v1) {
		k.court(u0, v0, u1, v1, EstateKit.GARDEN);
		Block[] plants = {Blocks.FERN, Blocks.BLUE_ORCHID, Blocks.BUSH, Blocks.ALLIUM, Blocks.FERN, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.OXEYE_DAISY};
		int mu = (u0 + u1) / 2;
		for (int v = v0 + 1; v <= v1 - 1; v += 2) for (int u = u0 + 1; u <= u1 - 1; u++) {
			if (Math.abs(u - mu) <= 1) { k.F.retop(u, v, st(Blocks.COARSE_DIRT)); continue; }
			set(k, u, k.y(u, v), v, st(plants[Math.floorMod(u * 3 + v * 7, plants.length)]));
		}
		k.place("herb_garden", "The herb garden", u0, v0, u1, v1);
		k.lamp(u0, v1 + 1);
		k.lamp(u1, v1 + 1);
	}

	/** The grove at the back: birches and oaks on grass, the old root of one of them a hook. */
	static void grove(EstateKit k, int u0, int v0, int u1, int v1) {
		k.court(u0, v0, u1, v1, EstateKit.GARDEN);
		int n = 0;
		for (int v = v0 + 3; v <= v1 - 3; v += 7) for (int u = u0 + 3 + ((v - v0) / 7 % 2) * 3; u <= u1 - 3; u += 7) {
			boolean birch = (n++ & 1) == 0;
			k.F.tree(u, k.y(u, v), v, birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG, birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES, 5);
		}
		k.place("grove", "The grove", u0, v0, u1, v1);
		int ru = u0 + 3, rv = v0 + 3;
		k.hook("grove_root", ru + 1, k.y(ru + 1, rv), rv);
	}

	/* ------------------------------------------------------------------ ning_b1 and b2, 90 */

	/**
	 * A medicine-market branch (90): the pharmacy hall with the parent's bell over its door and its price board, the herb
	 * canal along the back with a barge, a drying yard in the east flank and, in the west of M, the branch's mark: the
	 * training room with its lecterns, the ward counter and the cleanest shelves (ning_b1), or the lawsuit desk with its
	 * scales and the price board facing the gate (ning_b2).
	 */
	static void marketBranch(EstateKit k) {
		int N = k.N, ax = k.axis;
		frame(k, k.e.tier >= 5);
		k.wardens();
		int h0 = ax - 16, h1 = ax + 16, hv0 = 44, hv1 = 58;
		pharmacy(k, h0, hv0, h1, hv1, false, 8);
		k.court(h0, hv1 + 2, h1, 68, EstateKit.COURT);
		Pool p = new Pool(k).add(8, 5, N - 1 - 8, 7);
		p.lay(QUAY);
		barge(k, p, 14, 5, 19, 6);
		set(k, 13, p.c, 8, st(Blocks.SPRUCE_FENCE));
		set(k, 20, p.c, 8, st(Blocks.SPRUCE_FENCE));
		p.finish(RAIL, true);
		k.place("barge", "The herb barge at its mooring", 12, 4, 21, 9);
		boolean suit = k.e.seat.endsWith("_b2");
		k.signature(3, 38, () -> {
			k.hall(5, 40, 21, 56, 6, EAST, false, 1);
			if (suit) lawsuit(k, 5, 40, 21, 56);
			else training(k, 5, 40, 21, 56);
		});
		dryingYard(k, N - 1 - 20, 40, N - 1 - 4, 64);
		for (int u : new int[]{h0 + 2, h1 - 2}) k.lamp(u, 66);
		for (int u : new int[]{16, N - 1 - 16}) k.lamp(u, 10);
		k.quarters(EstateKit.BOTH);
		k.beasts(N - 1 - 10, N - 1 - 12);
	}

	/** ning_b1: the training room: rows of lecterns, the ward counter by the back, the cleanest shelves of white concrete and glass. */
	static void training(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2;
		for (int u = u0 + 4; u <= u1 - 4; u += 3) for (int v = v0 + 2; v <= v1 - 2; v += 3) {
			if (Math.abs(v - mv) <= 1) continue;
			set(k, u, y, v, Furnish.facing(Blocks.LECTERN, EAST));
			set(k, u - 1, y, v, Blueprint.stair(Blocks.SPRUCE_STAIRS, WEST));
		}
		for (int v = v0 + 2; v <= v1 - 2; v++) {
			if (Math.abs(v - mv) <= 1) continue;
			set(k, u0 + 1, y, v, st(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.WHITE)));
			set(k, u0 + 1, y + 1, v, st(Blocks.GLASS));
		}
		for (int v = mv - 1; v <= mv + 1; v++) set(k, u0 + 2, y, v, Blueprint.slabTop(Blocks.SMOOTH_QUARTZ_SLAB));
		set(k, u0 + 2, y + 1, mv, st(Blocks.BREWING_STAND));
		k.place("training_room", "The training room and the ward counter", u0, v0, u1, v1);
		k.hook("ward_counter", u0 + 3, y, mv);
	}

	/** ning_b2: the lawsuit desk and the scales (a lectern between two gold pressure plates on barrels); the price board facing the gate. */
	static void lawsuit(EstateKit k, int u0, int v0, int u1, int v1) {
		int y = floor(k, u0, v0, u1, v1), mv = (v0 + v1) / 2;
		int du = u0 + 4;
		for (int v = mv - 2; v <= mv + 2; v++) set(k, du, y, v, v == mv ? Furnish.facing(Blocks.LECTERN, EAST) : Blueprint.slabTop(Blocks.DARK_OAK_SLAB));
		set(k, du - 2, y, mv, Blueprint.stair(Blocks.DARK_OAK_STAIRS, WEST));
		int su = u0 + 2, sv = v0 + 3;
		set(k, su, y, sv, Furnish.facing(Blocks.LECTERN, EAST));
		for (int s = -1; s <= 1; s += 2) {
			set(k, su, y, sv + s, Furnish.facing(Blocks.BARREL, Direction.UP));
			set(k, su, y + 1, sv + s, st(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE));
		}
		k.place("lawsuit", "The lawsuit desk and the scales", u0, v0, u1, v1);
		k.hook("lawsuit", du + 1, y, mv);
		// the price board facing the gate: undercutting the Furnace's price
		int bu = (u0 + u1) / 2, bv = v1 + 5, g = k.y(bu, bv);
		for (int o = -2; o <= 2; o++) {
			for (int h = 0; h <= 2; h++) set(k, bu + o, g + h, bv, st(Blocks.DARK_OAK_PLANKS));
			set(k, bu + o, g + 1, bv + 1, Furnish.facing(Blocks.DARK_OAK_WALL_SIGN, SOUTH));
		}
		for (int o = -3; o <= 3; o++) for (int dv = 0; dv <= 1; dv++) set(k, bu + o, g + 3, bv + dv, st(Blocks.DARK_OAK_SLAB));
		k.place("furnace_board", "The price board facing the gate", bu - 3, bv, bu + 3, bv + 2);
	}
}
