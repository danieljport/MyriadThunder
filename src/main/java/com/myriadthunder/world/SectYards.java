package com.myriadthunder.world;

import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintPlot.Piece;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.st;

/**
 * Release 2.4.9 pieces of the sect plan (generation 3 only): the farm and the small plot (S11), the training ground's dais and rows (S13) and
 * the arena's teaching area, the market and the bazaar (S14). A piece is a pure function of its frame: no reading of the world, no clock, no
 * chance but {@link BlueprintKit#rnd}. Frame: origin the middle of the front edge, +z toward the path, the first free block is y = 0.
 *
 * Posts and zones for the people (O32, O38, O39): `farmer` (on the walks of a farm), `trainer` and `pupil` (dais and mats of a training
 * ground), `merchant` (behind each stall); zones `farm_<n>`, `lesson_<n>`, `market`, `bazaar` (inner rank).
 */
final class SectYards {
	private SectYards() {}

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	/* ---------------------------------------------------------------- the farm (S11) */

	/**
	 * Paddies of farmland in rows along x with a water channel every fifth row, wheat and carrots of random ages, a walk down the middle
	 * from the path, a scarecrow, and (the full farm) a well on one side of the front and a tool shed on the other.
	 */
	static Piece farm(String id, int w, int d, boolean fixtures) {
		return BlueprintPieces.of(id, w, d, (f, lot) -> {
			int hx = w / 2 - 1;                                       // the paddy runs from -hx to hx
			int back = -(d - 2), front = fixtures ? -9 : -4;          // rows z back .. front
			BlueprintPieces.pave(f, w, d, BlueprintPieces.YARD, 0);
			BlockState farmland = st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7);
			int row = 0;
			for (int z = back; z <= front; z++, row++) {
				boolean channel = row % 5 == 2;
				for (int x = -hx; x <= hx; x++) {
					if (Math.abs(x) <= 1) { f.column(x, z, 0, f.pick(Role.FLOOR, x, -1, z), 0); continue; }   // the walk down the middle
					if (channel) { f.column(x, z, -1, st(Blocks.DIRT), 0); f.set(x, -1, z, st(Blocks.WATER)); continue; }
					f.column(x, z, 0, farmland, 0);
					double r = BlueprintKit.rnd(f.seed, f.bx(x, z), 41, f.bz(x, z));
					f.set(x, 0, z, st(r < 0.5 ? Blocks.WHEAT : Blocks.CARROTS).setValue(CropBlock.AGE, 2 + (int) (BlueprintKit.rnd(f.seed, f.bx(x, z), 42, f.bz(x, z)) * 6)));
				}
			}
			// the scarecrow: a fence post with arms, a hay bale and a pumpkin, in the middle of the left paddy
			int sx = -(hx / 2) - 1, sz = (back + front) / 2;
			f.column(sx, sz, 0, farmland, 0);
			f.set(sx, 0, sz, st(Blocks.OAK_FENCE)); f.set(sx, 1, sz, st(Blocks.OAK_FENCE));
			f.set(sx - 1, 1, sz, st(Blocks.OAK_FENCE)); f.set(sx + 1, 1, sz, st(Blocks.OAK_FENCE));
			f.set(sx, 2, sz, st(Blocks.HAY_BLOCK));
			f.set(sx, 3, sz, st(Blocks.PUMPKIN));      // a plain pumpkin: a carved one looks for a golem pattern when placed and fails in a chunk that is not full (Fable F6)
			f.lamp(-3, 0, front + 2); f.lamp(3, 0, front + 2);
			if (fixtures) {
				int z0 = front + 2;
				// a well on the left: a ring of stone brick with water in the middle, four posts and a slab roof
				int wx = -9;
				for (int x = wx - 1; x <= wx + 1; x++) for (int z = z0 + 1; z <= z0 + 3; z++) {
					boolean mid = x == wx && z == z0 + 2;
					f.column(x, z, mid ? -1 : 0, st(Blocks.STONE_BRICKS), 0);
					if (mid) f.set(x, -1, z, st(Blocks.WATER));
				}
				for (int sxs = -1; sxs <= 1; sxs += 2) for (int szs = -1; szs <= 1; szs += 2) {
					int px = wx + sxs, pz = z0 + 2 + szs;
					f.set(px, 0, pz, st(Blocks.STONE_BRICK_WALL)); f.set(px, 1, pz, st(Blocks.OAK_FENCE)); f.set(px, 2, pz, st(Blocks.OAK_FENCE));
				}
				for (int x = wx - 1; x <= wx + 1; x++) for (int z = z0 + 1; z <= z0 + 3; z++) f.set(x, 3, z, Role.ROOF_SLAB);
				f.set(wx, 2, z0 + 2, Blueprint.hanging(Blocks.LANTERN));
				// a tool shed on the right: a small hall with barrels, a composter and a chest of hoes
				f.hall(6, z0, 12, z0 + 5, 0, 4, S, 1, false);
				f.set(7, 1, z0 + 1, st(Blocks.BARREL)); f.set(8, 1, z0 + 1, st(Blocks.BARREL)); f.set(11, 1, z0 + 1, st(Blocks.COMPOSTER));
				f.set(11, 1, z0 + 2, st(Blocks.CHEST).setValue(net.minecraft.world.level.block.ChestBlock.FACING, W)); f.extra(11, 1, z0 + 2, "chest:tools");
				f.set(9, 3, z0 + 3, Blueprint.hanging(Blocks.LANTERN));
			}
			f.post("farmer", 0, 0, back + 3); f.post("farmer", 0, 0, (back + front) / 2 + 3);
			f.zone("farm_" + lot.index, "Farm", -w / 2, -2, -d, w - w / 2 - 1, 8, -1, -1, 0, 0);
		});
	}

	/* ---------------------------------------------------------------- the training ground (S13) */

	/**
	 * The meditation field of generation 3: rows of mats, five apart in x by three in z and centred, each row marked by a line of the
	 * sect's floor stone, and a dais for the trainer at the back with a stair up the front.
	 */
	static Piece field(boolean body) {
		return BlueprintPieces.yard("field", 27, 21, BlueprintPieces.YARD, (f, lot) -> {
			BlockState seat = body ? st(Wares.BATH) : BlueprintPieces.mat(0);
			for (int z = -17; z <= -5; z += 3) {
				for (int x = -9; x <= 9; x++) f.column(x, z + 1, 0, f.pick(Role.FLOOR, x, -1, z + 1), 0);   // the line of the row, behind its mats
				for (int x = -9; x <= 9; x += 3) f.set(x, 0, z, seat);
			}
			// the dais: three deep and nine wide, a block high, with its stair
			for (int x = -4; x <= 4; x++) for (int z = -21; z <= -19; z++) { f.column(x, z, 1, f.pick(Role.FLOOR, x, 0, z), 0); }
			for (int x = -1; x <= 1; x++) f.set(x, 0, -18, f.pick(Role.STAIR, x, 0, -18).trySetValue(net.minecraft.world.level.block.StairBlock.FACING, S));
			f.set(-4, 1, -21, st(Blocks.LANTERN)); f.set(4, 1, -21, st(Blocks.LANTERN));
			if (f.b.v < 9) f.post("trainer", 0, 1, -20);                   // plan generation 9: lessons are held in the lecture pavilion
			f.post("field", 0, 0, -2);
			// the pupils stand on the first two rows of mats while a lesson runs
			if (f.b.v < 9) for (int x = -6; x <= 6; x += 3) { f.post("pupil", x, 0, -14); f.post("pupil", x, 0, -11); }
			f.zone("field", body ? "Training ground" : "Meditation field", -13, 0, -21, 13, 14, -1, 0, body ? 0 : 0.25, body ? 0.25 : 0);
		});
	}

	/**
	 * 2.4.20 (plan generation 9): the lecture pavilion, open to the sky. A paved plaza of cushions in rows (each a `lecture` post, one
	 * listener to each), a terrace a step up for the core disciples (`lecture_core`), and at the back a dais two steps up with the
	 * lecturer's podium, incense burners either side and formation pillars at the corners. The daily lessons are held here too (the
	 * `trainer` post on the dais, `pupil` posts on the front rows, the `lesson_pavilion` zone). cols: cushions each side of the aisle.
	 */
	static Piece lecturePavilion(BlockState seat, int cols, int rows) {
		int w = 4 * cols + 5, last = -4 - 2 * (rows - 1), tz0 = last - 2, dz0 = tz0 - 6, d = -(dz0 - 4) + 2;
		return BlueprintPieces.yard("lecture", w, d, BlueprintPieces.YARD, (f, lot) -> {
			int hw = w / 2;
			// the plaza: rows of cushions, a clear aisle down the middle
			for (int k = 0; k < rows; k++) {
				int z = -4 - 2 * k;
				for (int c = 1; c <= cols; c++) for (int sd = -1; sd <= 1; sd += 2) { f.set(sd * 2 * c, 0, z, seat); f.post("lecture", sd * 2 * c, 0, z); }
			}
			for (int c = 1; c <= Math.min(3, cols); c++) for (int sd = -1; sd <= 1; sd += 2) { f.post("pupil", sd * 2 * c, 0, -4); f.post("pupil", sd * 2 * c, 0, -6); }
			// the core disciples' terrace, a step up, with its stair along the front
			for (int x = -hw + 2; x <= hw - 2; x++) for (int z = tz0 - 4; z <= tz0 - 1; z++) f.column(x, z, 1, f.pick(Role.FLOOR, x, 0, z), 0);
			for (int x = -hw + 2; x <= hw - 2; x++) f.set(x, 0, tz0, f.pick(Role.STAIR, x, 0, tz0).trySetValue(net.minecraft.world.level.block.StairBlock.FACING, S));
			for (int z : new int[]{tz0 - 1, tz0 - 3}) for (int c = 1; c < cols; c++) for (int sd = -1; sd <= 1; sd += 2) { f.set(sd * 2 * c, 1, z, seat); f.post("lecture_core", sd * 2 * c, 1, z); }
			// the dais, two steps up, and on it the podium, the burners and the pillars
			for (int x = -7; x <= 7; x++) {
				for (int z = dz0 - 4; z <= dz0 - 1; z++) f.column(x, z, 2, f.pick(Role.FLOOR, x, 1, z), 0);
				f.column(x, dz0, 1, f.pick(Role.FLOOR, x, 0, dz0), 0);
			}
			for (int x = -2; x <= 2; x++) {
				f.set(x, 0, dz0 + 1, f.pick(Role.STAIR, x, 0, dz0 + 1).trySetValue(net.minecraft.world.level.block.StairBlock.FACING, S));
				f.set(x, 1, dz0, f.pick(Role.STAIR, x, 1, dz0).trySetValue(net.minecraft.world.level.block.StairBlock.FACING, S));
			}
			f.set(0, 2, dz0 - 1, block("lecture_podium", Blocks.LECTERN.defaultBlockState()).trySetValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, S));
			f.post("lecturer", 0, 2, dz0 - 2);
			f.post("trainer", 2, 2, dz0 - 2);
			for (int sd = -1; sd <= 1; sd += 2) {
				f.set(sd * 3, 2, dz0 - 1, block("incense_burner", st(Blocks.CAMPFIRE).trySetValue(net.minecraft.world.level.block.CampfireBlock.LIT, false)));
				for (int y = 2; y <= 5; y++) f.set(sd * 6, y, dz0 - 4, block("jade_pillar", null) != null ? block("jade_pillar", null) : f.pick(Role.PILLAR, sd * 6, y, dz0 - 4));
				f.set(sd * 6, 6, dz0 - 4, st(Blocks.LANTERN));
			}
			f.set(0, 2, dz0 - 4, block("jade_formation_core", st(Blocks.LANTERN)));
			f.lamp(-hw + 1, 0, last - 1); f.lamp(hw - 1, 0, last - 1);
			f.zone("lecture", "Lecture pavilion", -hw, 0, -d, hw, 10, -1, 0, 0, 0);
			f.zone("lesson_pavilion", "Lecture pavilion", -hw, 0, -d, hw, 10, -1, 0, 0, 0);
		});
	}

	/** A block of the mod's by its id (Sonnet's), or the fallback while it does not exist. */
	static BlockState block(String id, BlockState fallback) {
		return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("myriadthunder", id)).map(b -> b.defaultBlockState()).orElse(fallback);
	}

	/** The arena's teaching area, at the far end inside the rail: a dais for the trainer and two rows of pupils' marks on the sand. */
	static void arenaTeaching(Frame f, BlueprintPlot.Lot lot) {
		for (int x = -4; x <= 4; x++) for (int z = -23; z <= -21; z++) f.column(x, z, 1, f.pick(Role.FLOOR, x, 0, z), 0);
		for (int x = -1; x <= 1; x++) f.set(x, 0, -20, f.pick(Role.STAIR, x, 0, -20).trySetValue(net.minecraft.world.level.block.StairBlock.FACING, S));
		f.set(-4, 1, -23, st(Blocks.LANTERN)); f.set(4, 1, -23, st(Blocks.LANTERN));
		for (int z = -18; z <= -16; z += 2) for (int x = -6; x <= 6; x += 3) f.column(x, z, 0, f.pick(Role.FLOOR, x, -1, z), 0);
		if (f.b.v >= 9) return;                                          // plan generation 9: lessons are held in the lecture pavilion
		f.post("trainer", 0, 1, -22);
		for (int x = -6; x <= 6; x += 3) f.post("pupil", x, 0, -17);
	}

	/* ---------------------------------------------------------------- markets (S14) */

	/** One stall: four fence posts, a cloth roof in the sect's colour, a counter on the aisle side, a chest of stock and a lantern; the merchant stands behind the counter. */
	private static void stall(Frame f, int cx, int cz, DyeColor cloth, int fx, int fz) {
		int px = -fz, pz = fx;                                         // along the stall's width
		BlockState wool = Blocks.WOOL.pick(cloth).defaultBlockState(), white = Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState();
		for (int su = -1; su <= 1; su += 2) for (int sv = -2; sv <= 2; sv += 4) for (int y = 0; y <= 2; y++) f.set(cx + fx * su + px * sv, y, cz + fz * su + pz * sv, st(Blocks.SPRUCE_FENCE));
		for (int du = -1; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) f.set(cx + fx * du + px * dv, 3, cz + fz * du + pz * dv, du == 2 ? white : wool);
		for (int dv = -1; dv <= 1; dv++)
			f.set(cx + fx + px * dv, 0, cz + fz + pz * dv, dv == 0 ? st(Blocks.BARREL) : st(Blocks.SPRUCE_SLAB).trySetValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
		f.set(cx - fx + px, 0, cz - fz + pz, st(Blocks.CHEST).setValue(net.minecraft.world.level.block.ChestBlock.FACING, fx > 0 ? E : W));
		f.set(cx - fx - px, 0, cz - fz - pz, st(Blocks.BARREL));
		f.set(cx, 2, cz, Blueprint.hanging(Blocks.LANTERN));
		f.post("merchant", cx, 0, cz);
	}

	/**
	 * A market square: paved, stalls down both sides facing the aisle (the sect's colour and white in turn), a well in the middle of the aisle,
	 * and a banner pole at each front corner. stalls: how many a side (4 for the outer market, 2 for the inner bazaar). minRank: -1 open to
	 * guests, Data.RANK_INNER for the bazaar.
	 */
	static Piece market(String id, int w, int d, int stalls, int minRank, String label) {
		return BlueprintPieces.of(id, w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, BlueprintPieces.YARD, 0);
			DyeColor accent = f.pal.pal().accent();
			int cx = w / 2 - 4;                                        // the stall columns, 4 in from the edge
			for (int i = 0; i < stalls; i++) {
				int cz = -(3 + i * 5);
				stall(f, -cx, cz, i % 2 == 0 ? accent : DyeColor.WHITE, 1, 0);
				stall(f, cx, cz, i % 2 == 0 ? accent : DyeColor.WHITE, -1, 0);
			}
			// a well in the middle of the aisle
			int wz = -(d / 2);
			for (int x = -1; x <= 1; x++) for (int z = wz - 1; z <= wz + 1; z++) {
				boolean mid = x == 0 && z == wz;
				f.column(x, z, mid ? -1 : 0, st(Blocks.STONE_BRICKS), 0);
				if (mid) f.set(x, -1, z, st(Blocks.WATER));
			}
			f.lamp(-2, 0, wz - 2); f.lamp(2, 0, wz - 2); f.lamp(-2, 0, wz + 2); f.lamp(2, 0, wz + 2);
			String sect = f.pal.id;
			if (sect != null) { SectLayouts.bannerPole(f, sect, -(w / 2 - 2), -2, 1, tierOf(lot)); SectLayouts.bannerPole(f, sect, w / 2 - 2, -2, -1, tierOf(lot)); }
			f.zone(id, label, -w / 2, 0, -d, w - w / 2 - 1, 8, -1, minRank, 0, 0);
		});
	}

	/* ---------------------------------------------------------------- town pieces (S2) */


	private static BlockState noticeBoard(Direction face) {
		return com.myriadthunder.V6Wares.NOTICE_BOARD.defaultBlockState().setValue(com.myriadthunder.block.NoticeBoardBlock.FACING, face);
	}

	/**
	 * A sect's office in a town (plan S2, O7): a small hall in the sect's own palette (15 by 13, for a lot of 16). At the back a counter with the
	 * ledger, shelves, the recruiter (post "recruiter") and the clerk (post "clerk"); a sand test pad on the floor before the counter; benches,
	 * a banner and a brazier; and a notice board outside by the door. Zone "office_" + sect. Drawn by TownPlan on a lot, not in a sect plot.
	 */
	static Piece office(String sect) {
		String name = Data.sect(sect) == null ? sect : Data.sect(sect).name();
		return BlueprintPieces.hall("office_" + sect, 15, 13, 4, false, (f, lot) -> {
			Furnish.Room r = Furnish.Room.of(f, 15, 13, 2, sect);
			int zb = r.z0;
			for (int x = 1; x <= 3; x++) r.shelf(x, 1, zb, 2);                                         // the ledgers, mirrored across the back wall
			r.shelf(0, 1, zb, 2);
			r.row(1, 3, 1, zb + 2, Furnish.slab(r.wood.slab(), true));                                  // the counter
			r.one(0, 1, zb + 2, Furnish.facing(Blocks.LECTERN, S));                                     // the ledger of the day
			r.barrel(4, 1, zb + 1, S); r.chest(4, 1, zb + 3, S);
			r.post("recruiter", -2, 1, zb + 1); r.post("clerk", 2, 1, zb + 1);
			for (int x = -1; x <= 1; x++) for (int z = zb + 5; z <= zb + 7; z++) f.set(x, -1, z, st(Blocks.SMOOTH_SANDSTONE));   // the test pad
			r.seat(r.x1, 1, r.z1 - 1, W); r.seat(r.x1, 1, r.z1 - 2, W);
			r.banner(r.x1, 3, zb + 3, W);
			r.brazier(r.x1 - 1, 1, zb + 7);
			f.set(6, 0, -3, noticeBoard(S));                                                            // outside, to the right of the door
			f.lamp(-6, 0, -3);
			f.zone("office_" + sect, name + " sect office", -7, 0, -13, 7, 12, -1, -1, 0, 0);
		});
	}

	/**
	 * The Hall of Sects of the capital (plan S2, O8): one long hall, 51 by 14, with an alcove for every sect in the list, each five wide and three
	 * deep with the sect's banner on the wall behind a counter and its recruiter (post "recruiter_" + sect, zone "alcove_" + sect). Seven alcoves
	 * stand along the back wall and up to six more either side of the door, which opens in the middle of the front into the aisle.
	 */
	static Piece hallOfSects(java.util.List<String> sects) {
		int w = 51, d = 14;
		return BlueprintPieces.of("hallofsects", w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, BlueprintPieces.YARD, 0);
			f.hall(-w / 2 + 2, -d + 2, w - w / 2 - 3, -3, 0, 6, S, 3, false);
			BlueprintLight.fill(f, -w / 2 + 3, 1, -d + 3, w - w / 2 - 4, 5, -4, BlueprintLight.Mode.LANTERNS);
			int[] back = {0, -6, 6, -12, 12, -18, 18}, front = {-6, 6, -12, 12, -18, 18};
			int placed = 0;
			for (int k = 0; k < sects.size() && k < back.length + front.length; k++) {
				boolean atBack = k < back.length;
				int c = atBack ? back[k] : front[k - back.length];
				alcove(f, sects.get(k), c, atBack);
				placed++;
			}
			// the pillars between alcoves, then the lamps and notice boards at the door
			for (int[] row : new int[][]{{-11, -9}, {-6, -4}}) for (int x = -21; x <= 21; x += 6) {
				if (row[0] == -6 && Math.abs(x) < 3) continue;       // the door's bay
				for (int z = row[0]; z <= row[1]; z++) for (int y = 1; y <= 4; y++) f.set(x, y, z, f.pick(Role.PILLAR, x, y, z));
			}
			f.set(-5, 0, -1, noticeBoard(S)); f.set(5, 0, -1, noticeBoard(S));
			f.zone("hallofsects", "Hall of Sects", -w / 2, 0, -d, w - w / 2 - 1, 12, -1, -1, 0, 0);
		});
	}

	/**
	 * The tournament grounds of a town (2.4.14, plan generation 6), 15 by 15 on a lot of 16, its front to the avenue: a paved forecourt with the judge's table
	 * on the right of the ring's gate, a fenced ring of sand (9 by 9 inside) with the fighters' marks facing each other, and stands of two steps on the
	 * two long sides, seated with stairs facing the ring. Zone "tourney" (open to all); posts tourney_judge (1), tourney_fighter (2), tourney_seat (20).
	 */
	static Piece tourney() {
		int w = 15, d = 15;
		return BlueprintPieces.of("tourney", w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, BlueprintPieces.YARD, 0);
			// the ring: sand inside a rail, the gate in the middle of the front rail
			for (int x = -5; x <= 5; x++) for (int z = -14; z <= -4; z++) {
				boolean rim = Math.abs(x) == 5 || z == -14 || z == -4;
				if (!rim) f.column(x, z, 0, st(Blocks.SMOOTH_SANDSTONE), 0);
				else if (x == 0 && z == -4) f.set(x, 0, z, st(Blocks.SPRUCE_FENCE_GATE));
				else f.set(x, 0, z, Role.RAIL);
			}
			// the stands: two steps up on each long side, a seat (a stair, back to the outside) on every other cell of each step
			for (int side = -1; side <= 1; side += 2) for (int step = 1; step <= 2; step++) {
				int x = side * (5 + step);
				for (int z = -14; z <= -4; z++) {
					f.column(x, z, step, st(Blocks.STONE_BRICKS), 0);
					if (z % 2 != 0) {
						f.set(x, step, z, Blueprint.stair(Blocks.SPRUCE_STAIRS, side < 0 ? W : E));
						f.post("tourney_seat", x, step, z);
					}
				}
			}
			f.lamp(-7, 2, -14); f.lamp(7, 2, -14); f.lamp(-7, 2, -4); f.lamp(7, 2, -4);
			f.lamp(-2, 0, -2); f.lamp(-5, 0, -2);
			// the judge's table at the right of the gate: slabs with a lectern in the middle, the judge behind it
			BlockState slab = Furnish.slab(Blocks.SPRUCE_SLAB, true);
			f.set(2, 0, -2, slab); f.set(4, 0, -2, slab); f.set(3, 0, -2, Furnish.facing(Blocks.LECTERN, S));
			f.post("tourney_judge", 3, 0, -3);
			// the fighters' marks, six apart, on the middle line of the ring
			f.set(-3, -1, -9, st(Blocks.POLISHED_ANDESITE)); f.set(3, -1, -9, st(Blocks.POLISHED_ANDESITE));
			f.post("tourney_fighter", -3, 0, -9); f.post("tourney_fighter", 3, 0, -9);
			f.zone("tourney", "Tournament grounds", -7, -2, -15, 7, 8, -1, -1, 0, 0);
		});
	}

	/** One alcove of the Hall of Sects, centred on x = c: against the back wall (z -11 to -9) or the front wall (z -6 to -4, facing the aisle). */
	private static void alcove(Frame f, String sect, int c, boolean atBack) {
		int wall = atBack ? -11 : -4, step = atBack ? 1 : -1;                  // the wall row, and the way into the room
		Direction toAisle = atBack ? S : Direction.NORTH;
		BlockState banner = Furnish.banner(sect, toAisle);
		if (banner != null) f.set(c, 3, wall, banner);
		BlockState slab = Furnish.slab(Blocks.SPRUCE_SLAB, true);
		for (int dx = -1; dx <= 1; dx++) f.set(c + dx, 1, wall + 2 * step, dx == 0 ? Furnish.facing(Blocks.LECTERN, toAisle) : slab);     // the counter, a lectern in the middle
		f.set(c - 2, 1, wall, st(Blocks.BOOKSHELF)); f.set(c - 2, 2, wall, st(Blocks.BOOKSHELF));
		f.set(c + 2, 1, wall, st(Blocks.BOOKSHELF)); f.set(c + 2, 2, wall, st(Blocks.BOOKSHELF));
		f.set(c + 1, 2, wall + 2 * step, Furnish.candles(1, true));
		f.post("recruiter_" + sect, c, 1, wall + step);
		String name = Data.sect(sect) == null ? sect : Data.sect(sect).name();
		f.zone("alcove_" + sect, name + " alcove", c - 2, 0, atBack ? -11 : -6, c + 2, 6, atBack ? -9 : -4, -1, 0, 0);
	}

	private static int tierOf(BlueprintPlot.Lot lot) { return lot == null || lot.sector == null ? 4 : Math.max(0, Math.min(3, lot.sector.tier)); }
}
