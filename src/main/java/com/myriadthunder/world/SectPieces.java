package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintPieces.Fit;
import com.myriadthunder.world.BlueprintPlot.Lot;
import com.myriadthunder.world.BlueprintPlot.Piece;
import com.myriadthunder.world.Furnish.Room;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.st;

/**
 * What stands inside the stock buildings of a sect (Sonnet, 2.4.8): the furnishing sets of plan 2.8, the meeting hall
 * with its tables, three levels and gallery (2.15), the leader's hall, the elders' palaces and the dormitories.
 * Ids, posts and zones are the stock pieces' own; only what fills the rooms is new.
 *
 * Every set draws one half of the room and its mirror image through {@link Room#put}, so a building is symmetrical about
 * its entrance axis by construction (plan O51, S22). The way in is kept clear: nothing stands in x -1 to 1 within three
 * blocks of the door, and nothing at all where a post is (a post is where somebody stands).
 */
public final class SectPieces {
	private SectPieces() {}

	private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;

	private static Fit both(Fit a, Fit b) { return (f, lot) -> { a.fit(f, lot); b.fit(f, lot); }; }

	/** A stock fit with a furnishing set drawn after it. in: the wall inset of the hall (2, or 3 if grand). */
	private static Fit furnished(Fit base, int w, int d, int in, Set set) {
		return lit(w, d, in, both(base, (f, lot) -> set.draw(Room.of(f, w, d, in, f.pal.id), lot)));
	}

	interface Set { void draw(Room r, Lot lot); }

	/** Light the floors again after the furnishing (shelves and desks shade corners that were lit before): lanterns only where it is still dark. */
	static void relight(Frame f, int x1, int z0, int z1, int n) {
		for (int k = 0; k < n; k++) BlueprintLight.fill(f, -x1, 5 * k + 1, z0, x1, 5 * k + 4, z1, BlueprintLight.Mode.LANTERNS);
	}

	/** A fit followed by a second lighting of every floor, for the buildings of more than one storey. */
	private static Fit lit(int w, int d, int in, Fit fit) {
		return (f, lot) -> {
			fit.fit(f, lot);
			int n = storeys(f);
			if (n > 1) { Room r = Room.of(f, w, d, in, f.pal.id); relight(f, r.x1, r.z0, r.z1, n); }
		};
	}

	/**
	 * How many storeys the building just drawn in this frame has: 1 for a plan older than generation 3, for any court that is
	 * flat or vaulted on one floor, and for a building too small to hold a stair. The two back rows (z0 and z0 + 1) between
	 * x -3 and 3 are the stair and the cells above it; the three cells inside a balcony doorway are left empty too (Opus, 6-o-to-s).
	 */
	static int storeys(Frame f) {
		var bs = f.b.buildings;
		return bs.isEmpty() ? 1 : Math.max(1, bs.get(bs.size() - 1).floors);
	}

	/** The mission pavilion: a notice board wall, a counter, benches, a chest and barrels behind it. Interior x -5 to 5, z -10 to -4. */
	public static Fit mission(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			r.one(0, 1, r.z0, Furnish.station("mission_board"));
			r.lectern(2, 1, r.z0, S);
			r.shelf(3, 1, r.z0, 2); r.shelf(4, 1, r.z0, 2); r.shelf(5, 1, r.z0, 2);
			r.row(2, 4, 1, r.z0 + 3, Furnish.slab(r.wood.slab(), true));          // the counter
			r.barrel(4, 1, r.z0 + 2, S); r.chest(3, 1, r.z0 + 2, S); r.barrel(2, 1, r.z0 + 2, S);
			r.seat(5, 1, r.z1 - 1, W); r.seat(5, 1, r.z1, W);                  // benches along the walls, by the door
			r.banner(5, 3, r.z0 + 4, W);
			r.brazier(5, 1, r.z0 + 5);
		});
	}

	/**
	 * The token hall (2.4.10): where a disciple is given a residence token, and exchanges it after a promotion. A rack of chiseled bookshelves
	 * (the pigeonholes) across the back wall, the registrar behind a long counter with the ledger on a lectern in the middle, benches for those
	 * who wait, a banner and a brazier. Post "registrar" behind the counter. Interior x -7 to 7, z -14 to -4 (21 by 17).
	 */
	public static Fit tokenHall(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			int zb = r.z0;
			for (int x = 0; x <= r.x1 - 1; x++) for (int y = 1; y <= 3; y++) r.put(x, y, zb, Furnish.facing(Blocks.CHISELED_BOOKSHELF, S));   // the racks
			r.row(1, r.x1 - 1, 1, zb + 4, Furnish.slab(r.wood.slab(), true));                                                                  // the counter
			r.one(0, 1, zb + 4, Furnish.facing(Blocks.LECTERN, S));                                                                           // the ledger
			r.chest(3, 1, zb + 2, S); r.barrel(5, 1, zb + 2, S); r.barrel(2, 1, zb + 1, S);                                                   // the registrar's stores
			r.post("registrar", 0, 1, zb + 2);
			for (int z = zb + 7; z <= r.z1 - 1; z += 2) r.seat(r.x1, 1, z, W);                                                               // benches along the walls
			r.banner(r.x1, 3, zb + 6, W);
			r.brazier(r.x1 - 2, 1, zb + 7);
		});
	}

	/** The ancestral shrine: an altar with candles and incense, a row of tablets, six mats, a bell. Interior x -4 to 4, z -12 to -4. */
	public static Fit shrine(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			BlockState deep = r.f.pal.get(Role.BASE).first();
			for (int x = 2; x <= 4; x++) { r.put(x, 1, r.z0, deep); r.put(x, 2, r.z0, Furnish.station("ancestral_tablet")); }
			r.one(0, 1, r.z0, deep); r.one(0, 2, r.z0, Furnish.station("ancestral_tablet"));
			// the altar: a plinth of three, candles at each end, the sect's lantern in the middle
			r.row(0, 1, 1, r.z0 + 3, deep);
			r.put(1, 2, r.z0 + 3, Furnish.candles(3, true));
			r.one(0, 2, r.z0 + 3, Furnish.lantern(r.f));
			r.put(3, 1, r.z0 + 3, Furnish.slab(r.wood.slab(), false));
			r.brazier(4, 1, r.z0 + 4);
			// mats to kneel on, two rows, kept off the aisle
			for (int z = r.z1 - 5; z <= r.z1 - 3; z += 2) { r.mat(2, 1, z, 1); r.mat(4, 1, z, 1); }
			r.mat(2, 1, r.z1 - 1, 1); r.mat(4, 1, r.z1 - 1, 1);
			r.bell(3, 2, r.z0 + 3);
			r.banner(4, 3, r.z0 + 6, W);
		});
	}

	/** The vault: a counter, bars across the strongroom behind it, rows of chests and barrels, display stands. Interior x -4 to 4, z -12 to -4. */
	public static Fit vault(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			BlockState bars = st(Blocks.IRON_BARS);
			int cage = r.z0 + 3;
			for (int x = 1; x <= 4; x++) for (int y = 1; y <= 3; y++) r.put(x, y, cage, bars);
			for (int y = 1; y <= 3; y++) r.put(1, y, cage, st(Blocks.CHISELED_STONE_BRICKS));       // the frame of the doorway into the strongroom
			for (int z = r.z0; z <= r.z0 + 2; z++) for (int x = 1; x <= 4; x++) {
				r.put(x, 1, z, (x + z) % 2 == 0 ? Furnish.facing(Blocks.CHEST, S) : Furnish.facing(Blocks.BARREL, S));
				if (z == r.z0) r.put(x, 2, z, Furnish.facing(Blocks.BARREL, S));
			}
			r.one(0, 1, cage + 1, Furnish.station("sect_vault"));
			r.row(2, 4, 1, cage + 2, Furnish.slab(r.wood.slab(), true));                              // the counter
			r.put(3, 1, cage + 4, st(V6Wares.TREASURE_PEDESTAL));
			r.put(3, 2, cage + 4, Furnish.candles(1, true));
			r.brazier(4, 1, r.z1 - 2);
			r.banner(4, 3, cage + 3, W);
		});
	}

	/** The alchemy pavilion: three furnace stations with cauldrons, herb shelves, brewing stands. Interior x -8 to 8, z -16 to -4. */
	public static Fit alchemy(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			int zb = r.z0 + 1;
			for (int x : new int[]{0, 5}) {
				r.put(x, 1, zb, Furnish.facing(Blocks.BLAST_FURNACE, S));
				r.put(x, 2, zb, st(Blocks.CAULDRON));
				r.put(x, 1, zb + 1, st(Blocks.CAULDRON));
				if (x != 0) { r.put(x - 1, 1, zb, Furnish.facing(Blocks.SMOKER, S)); r.put(x + 1, 1, zb, st(Blocks.BREWING_STAND)); }
			}
			r.row(2, 3, 1, r.z0, st(Blocks.BOOKSHELF)); r.row(2, 3, 2, r.z0, st(Blocks.BOOKSHELF));
			r.row(7, 8, 1, r.z0, st(Blocks.BOOKSHELF)); r.row(7, 8, 2, r.z0, st(Blocks.BOOKSHELF));
			// herb racks along both side walls: barrels with pots of herbs on them
			for (int z = r.z0 + 4; z <= r.z1 - 2; z += 2) {
				r.barrel(8, 1, z, W);
				r.put(8, 2, z, st(z % 4 == 0 ? Blocks.POTTED_FERN : Blocks.POTTED_ALLIUM));
			}
			// two work tables with brewing stands, one on each side of the aisle
			r.put(4, 1, r.z0 + 7, st(Blocks.BREWING_STAND)); r.put(4, 1, r.z0 + 8, Furnish.slab(r.wood.slab(), true));
			r.put(6, 1, r.z0 + 8, Furnish.facing(Blocks.COMPOSTER, S));
			r.banner(8, 4, r.z0 + 6, W);
			r.brazier(8, 1, r.z1 - 1);
		});
	}

	/** The forging hall: a row of furnaces, anvils, grindstones, smithing tables, water troughs, weapon racks. Interior x -8 to 8, z -16 to -4. */
	public static Fit forge(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			int zb = r.z0;
			for (int x = 2; x <= 8; x += 2) r.put(x, 1, zb, Furnish.facing(x == 2 ? Blocks.BLAST_FURNACE : Blocks.FURNACE, S));
			r.one(0, 1, zb, Furnish.station("spirit_forge"));
			for (int x : new int[]{3, 6}) r.put(x, 1, zb + 3, Furnish.facing(Blocks.ANVIL, E));
			r.put(2, 1, zb + 3, st(Blocks.SMITHING_TABLE));
			r.put(7, 1, zb + 3, st(Blocks.GRINDSTONE));
			r.trough(8, 1, zb + 3);
			r.rack(8, 1, r.z1 - 5, W, 3, true);                                  // weapon racks on the side walls
			r.put(7, 1, r.z0 + 7, st(Blocks.GRINDSTONE)); r.trough(7, 1, r.z0 + 8);
			r.banner(5, 4, r.z0 + 1, S);
			r.brazier(8, 1, r.z1 - 1);
		});
	}

	/** A grand elder's pavilion: a bed, study desks, shelves, a mat, braziers. Interior x -4 to 4, z -10 to -4. */
	public static Fit grand(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			r.f.bed(0, 1, r.z0, S);
			r.chest(2, 1, r.z0, S); r.table(1, 1, r.z0);
			r.table(3, 1, r.z0 + 3); r.lectern(3, 2, r.z0 + 3, S); r.seat(3, 1, r.z0 + 4, N);
			r.shelf(4, 1, r.z0 + 1, 3); r.shelf(4, 1, r.z0 + 2, 3);
			r.mat(0, 1, r.z0 + 3, 2);
			r.brazier(4, 1, r.z1);
			r.banner(4, 3, r.z0 + 5, W);
		});
	}

	/** A seclusion cave: a mat on a dais, a formation core with crystals round it, one lantern. Interior x -2 to 2, z -8 to -4. */
	public static Fit seclusion(Fit base, int w, int d, int n) {
		return furnished(base, w, d, 2, (r, lot) -> {
			BlockState dais = r.f.pal.get(Role.FLOOR).first();
			for (int x = 0; x <= 1; x++) for (int z = r.z0; z <= r.z0 + 1; z++) r.put(x, 1, z, dais);
			r.mat(0, 2, r.z0 + 1, 2);
			r.one(0, 2, r.z0, st(Wares.FORMATION));
			r.put(1, 2, r.z0, st(Wares.CRYSTAL[Math.min(5, 1 + n)]));
			r.put(2, 1, r.z0, st(Wares.CRYSTAL[Math.min(5, 1 + n)]));
			r.put(2, 1, r.z0 + 1, st(Wares.CRYSTAL[Math.min(5, 1 + n)]));
			r.put(2, 1, r.z1, Furnish.lantern(r.f));
		});
	}

	/** The small tea house: a counter with the tea set, two tables with stools. Interior x -3 to 3, z -8 to -4. */
	public static Fit teahouse(Fit base, int w, int d) {
		return furnished(base, w, d, 2, (r, lot) -> {
			r.row(0, 2, 1, r.z0, Furnish.slab(r.wood.slab(), true));
			r.put(1, 2, r.z0, st(Blocks.POTTED_FERN)); r.one(0, 2, r.z0, st(Blocks.CAULDRON)); r.put(2, 2, r.z0, Furnish.candles(2, true));
			r.barrel(3, 1, r.z0, S);
			r.table(3, 1, r.z0 + 3); r.tea(3, 2, r.z0 + 3);
			r.seat(2, 1, r.z0 + 3, E); r.seat(3, 1, r.z0 + 4, N); r.seat(3, 1, r.z0 + 2, S);
			r.banner(3, 3, r.z0 + 1, W);
		});
	}

	/** An open pavilion (9 by 9): a low table with a tea set between two seats, a hanging lantern over it (the roof draws that). */
	public static Fit pavilion(Fit base) {
		return both(base, (f, lot) -> {
			Room r = Room.of(f, 9, 9, 2, f.pal.id);
			r.one(0, 1, -5, Furnish.slab(r.wood.slab(), true));
			r.one(0, 2, -5, st(Blocks.POTTED_FERN));
			r.put(1, 1, -5, Furnish.facing(r.wood.stairs(), W));
			r.put(0, 1, -4, Furnish.facing(r.wood.stairs(), N));
		});
	}

	/* ---------------------------------------------------------------- pagodas */

	/**
	 * The library pagoda: bookshelves along every wall of every floor (kept off the door, the ladder and the middle of
	 * each side), lecterns, reading desks with stools, lanterns. r is half the width of the lowest floor, floors their number.
	 * The pagoda's centre is (0, -r - 4) in the piece's frame.
	 */
	public static Fit library(Fit base, int r, int floors) {
		return both(base, (f, lot) -> {
			Room rm = Room.of(f, 2 * r + 7, 2 * r + 7, 0, f.pal.id);
			int cz = -r - 4;
			for (int fl = 0; fl < floors; fl++) {
				int rr = Math.max(2, r - fl), y = fl * 5 + 1, in = rr - 1;
				if (in < 1) continue;
				for (int t = -in; t <= in; t++) {
					boolean midX = t == 0;
					// back wall and the two side walls; the front wall too except the door on the ground floor
					for (int h = 0; h < 2; h++) {
						if (!midX) rm.put(Math.abs(t), y + h, cz - in, st(Blocks.BOOKSHELF)); // back wall (north): mirrored pairs
						if (t != 0 && Math.abs(t) < in) rm.one(in, y + h, cz + t, st(Blocks.BOOKSHELF));
						if (t != 0 && Math.abs(t) < in) rm.one(-in, y + h, cz + t, st(Blocks.BOOKSHELF));
					}
				}
				// the ladder stands at x -1, z cz - 1 and needs the cells about it
				rm.f.set(0, y, cz - in, Furnish.facing(Blocks.LECTERN, S));
				if (rr >= 4) {
					int dz = cz + 1;
					rm.table(2, y, dz); rm.seat(2, y, dz + 1, N); rm.seat(3, y, dz, W);
					rm.f.set(0, y, cz + in - 1, Furnish.lantern(f));
				}
			}
		});
	}

	/** The trial pagoda: a dummy on every floor, a stele on the ground floor, a weapon rack, the sect's banner. */
	public static Fit trial(Fit base, int r, int floors) {
		return both(base, (f, lot) -> {
			Room rm = Room.of(f, 2 * r + 7, 2 * r + 7, 0, f.pal.id);
			int cz = -r - 4;
			for (int fl = 0; fl < floors; fl++) {
				int rr = Math.max(2, r - fl), y = fl * 5 + 1, in = rr - 1;
				rm.f.set(1, y, cz + (in > 1 ? 1 : 0), st(V6Wares.PRESSURE_DUMMY));
				rm.f.set(0, y, cz - in, Furnish.facing(Blocks.GRINDSTONE, S));
				if (in >= 2) { rm.put(in, y, cz - in + 1, Furnish.facing(Blocks.SMITHING_TABLE, W)); rm.rack(in, y, cz - 1, W, 2, true); }
				rm.banner(1, y + 2, cz - in, S);
				if (fl == 0) rm.f.set(0, y, cz - in + 1, Furnish.station("trial_stele"));
			}
		});
	}

	/**
	 * The spirit vein rooms (or tempering hall): mats in rows, shelves of scrolls on the back wall, braziers and banners. Interior x -6 to 6,
	 * z -17 to -5. With three storeys the shelves keep off the stair, the first floor is a gallery of mats (or dummies, for a body sect)
	 * between crystals on the side walls, and the second a study with desks and shelves.
	 */
	public static Fit veinrooms(Fit base, int w, int d, boolean body) {
		return furnished(base, w, d, 3, (r, lot) -> {
			int n = storeys(r.f), sx = n > 1 ? 4 : 2;
			for (int x = sx; x <= r.x1; x++) { r.put(x, 1, r.z0, st(Blocks.BOOKSHELF)); r.put(x, 2, r.z0, st(Blocks.BOOKSHELF)); }
			r.brazier(r.x1, 1, r.z0 + 3); r.brazier(r.x1, 1, r.z1 - 2);
			r.banner(r.x1, 3, r.z0 + 7, W); r.banner(sx, 3, r.z0, S);
			r.lectern(r.x1, 1, r.z0 + 5, W);
			if (n < 2) return;
			Room g = r.floor(1);
			for (int z : new int[]{-13, -9}) g.put(3, 1, z, body ? st(V6Wares.PRESSURE_DUMMY) : BlueprintPieces.mat(2));
			for (int z : new int[]{-11}) g.one(0, 1, z, BlueprintPieces.mat(2));
			for (int z : new int[]{-13, -9}) g.put(r.x1, 1, z, st(Wares.CRYSTAL[3]));
			g.brazier(r.x1, 1, -6); g.brazier(r.x1, 1, -16);
			g.banner(r.x1, 3, -11, W);
			if (n < 3) return;
			Room u = r.floor(2);
			for (int z = -16; z <= -13; z++) { u.put(r.x1, 1, z, st(Blocks.BOOKSHELF)); u.put(r.x1, 2, z, st(Blocks.BOOKSHELF)); }
			for (int x = 4; x <= 5; x++) { u.put(x, 1, r.z0, st(Blocks.BOOKSHELF)); u.put(x, 2, r.z0, st(Blocks.BOOKSHELF)); }
			u.table(4, 1, -12); u.lectern(4, 2, -12, S); u.seat(4, 1, -11, N);
			u.table(4, 1, -9); u.lectern(4, 2, -9, S); u.seat(4, 1, -8, N);
			u.mat(0, 1, -11, 2);
			u.brazier(r.x1, 1, -6);
			u.banner(r.x1, 3, -10, W);
		});
	}

	/* ---------------------------------------------------------------- spirit arrays (S7) */

	/** The inlay of a court's array, in the court's colour (plan S4): outer grey, inner blue, core gold, residences red. */
	private static final net.minecraft.world.level.block.Block[] ARRAY_INLAY = {Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY), Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLUE), Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.YELLOW), Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.RED)};
	/** 2.4.25: one of the blocks a spirit array's ring is inlaid with (a player's full array is ringed with them). */
	public static boolean isInlay(net.minecraft.world.level.block.Block b) { for (var x : ARRAY_INLAY) if (x == b) return true; return false; }

	/**
	 * A spirit array: a ring of inlay 11 blocks across with a smaller ring inside it and six spokes, a formation core in the middle, six
	 * crystals ring-set round it (grade by court: outer low, inner medium, core and residences high, supreme in a hidden sect's residences),
	 * and a pillar with an end rod (a lightning rod for the Thunder Sect) at each corner of the ring. 15 by 15; the way in is left open.
	 */
	public static Piece array(int tier, boolean hidden, String sect) {
		return BlueprintPieces.of("array" + tier, 15, 15, (f, lot) -> {
			BlueprintPieces.pave(f, 15, 15, BlueprintPieces.YARD, 0);
			int cz = -8;
			BlockState inlay = st(ARRAY_INLAY[Math.max(0, Math.min(3, tier))]);
			for (int z = cz - 6; z <= cz + 6; z++) for (int x = -6; x <= 6; x++) {
				double dx = x, dz = z - cz, d = Math.hypot(dx, dz);
				boolean ring = d >= 4.5 && d <= 5.5, inner = d >= 1.6 && d <= 2.4;
				double ang = (Math.toDegrees(Math.atan2(dz, dx)) + 360) % 60;                      // spokes midway between the crystals
				boolean spoke = d > 2.4 && d < 4.5 && (ang < 8 || ang > 52);
				if (ring || inner || spoke) f.set(x, 0, z, inlay);
			}
			f.set(0, 1, cz, st(Wares.FORMATION));
			int grade = tier == BlueprintPlot.HIGH && hidden ? 5 : tier == 0 ? 1 : tier == 1 ? 2 : 3;
			for (int k = 0; k < 6; k++) {
				double a = Math.toRadians(k * 60 + 30);
				f.set((int) Math.round(Math.cos(a) * 3.4), 1, cz + (int) Math.round(Math.sin(a) * 3.4), st(Wares.CRYSTAL[grade]));
			}
			BlockState top = sect != null && sect.equals("thunder") ? st(Blocks.LIGHTNING_ROD.waxed().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED)) : st(Blocks.END_ROD);
			for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
				int x = sx * 4, z = cz + sz * 4;
				for (int y = 1; y <= 4; y++) f.set(x, y, z, Role.PILLAR);
				f.set(x, 5, z, top);
			}
			f.zone("array_" + lot.index, "Spirit array", -6, 0, cz - 6, 6, 8, cz + 6, tier == BlueprintPlot.HIGH ? Data.RANK_ELDER : tier, new double[]{0.3, 0.45, 0.6, 0.7}[Math.max(0, Math.min(3, tier))], 0);
		});
	}

	/* ---------------------------------------------------------------- court markers (S3) */

	/**
	 * Court markers at the gates (plan S3): two at every gate, one at each side of the road in front of the towers, on opposite sides of the wall,
	 * each showing the court it stands in and facing the people who come up to the gate. Fork and hub markers wait for the plot's path accessors.
	 */
	public static void markers(BlueprintPlot plot, Frame f) {
		if (plot.spec.v < 3 || V6Wares.COURT_MARKER == null) return;
		for (BlueprintPlot.Gate g : plot.gates) for (int side = -1; side <= 1; side += 2) {
			int x = g.x() + side * (g.open() + 2), z = g.z() + side * (g.deep() + 6);
			int sec = plot.sectorAt(x, z);
			if (sec < 0 || plot.pathAt(x, z)) continue;
			int lv = plot.sectors.get(sec).level, h = plot.heightAt(x, z);
			if (System.getenv("MT_MARKERDBG") != null) System.out.println("[marker] gate " + g.x() + "," + g.z() + " side " + side + " at " + x + "," + z + " tier " + plot.sectors.get(sec).tier + " level " + lv + " height " + h);
			if (Math.abs(h - lv) > 1) continue;      // on a bank or a ramp: no place for a stele
			if (plot.spec.v >= 15 && (crowded(f, x, h + 1, z) || onLot(plot, x, z))) continue;   // 2.4.51 (plan generation 15): not in a piece's lot nor against a wall (one stood in the open corner of Vajra's mission hall)
			BlockState m = V6Wares.COURT_MARKER.defaultBlockState()
				.setValue(com.myriadthunder.block.CourtMarkerBlock.TIER, Math.min(3, plot.sectors.get(sec).tier))
				.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, side > 0 ? S : N);
			f.set(x, h + 1, z, m);
		}
	}

	/** Whether a place lies within a placed piece's lot, or a block from one. */
	private static boolean onLot(BlueprintPlot plot, int x, int z) {
		for (BlueprintPlot.Lot l : plot.lots) if (x >= l.x0 - 1 && x <= l.x1 + 1 && z >= l.z0 - 1 && z <= l.z1 + 1) return true;
		return false;
	}

	/** Whether anything of the plan stands at or beside a place, a block either way. */
	private static boolean crowded(Frame f, int x, int y, int z) {
		for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (f.get(x + dx, y, z + dz) != null) return true;
		return false;
	}

	/* ---------------------------------------------------------------- banner lines, trail and pylons (S1, S9, S10) */

	/** What lines() put where, for the tour and the audit: {kind, x, z} with kind 0 path pole, 1 wall banner, 2 gate banner, 3 door pole, 4 pylon, 5 trail cell. */
	public static final java.util.Map<Long, java.util.List<int[]>> BY_PLOT = new java.util.concurrent.ConcurrentHashMap<>();

	private static int run(BlueprintPlot plot, int x, int z, int dx, int dz) {
		int n = 1;
		for (int k = 1; k < 12 && plot.pathAt(x + dx * k, z + dz * k); k++) n++;
		for (int k = 1; k < 12 && plot.pathAt(x - dx * k, z - dz * k); k++) n++;
		return n;
	}

	private static BlockState bannerState(net.minecraft.world.level.block.Block banner, Direction face, int tier) {
		BlockState bs = banner.defaultBlockState();
		if (bs.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) bs = bs.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, face);
		if (bs.hasProperty(com.myriadthunder.block.WallBannerBlock.TIER)) bs = bs.setValue(com.myriadthunder.block.WallBannerBlock.TIER, tier);
		return bs;
	}

	/** A pole seven high with an arm of two running (ax, az) from its head and a banner hung beside the first block of the arm; y: the first free block. */
	private static void pole(Frame f, net.minecraft.world.level.block.Block banner, int x, int y, int z, int ax, int az, int tier) {
		for (int k = 0; k <= 6; k++) f.set(x, y + k, z, Role.PILLAR);
		for (int k = 0; k <= 2; k++) f.set(x + ax * k, y + 7, z + az * k, Role.BEAM);
		f.set(x + ax, y + 6, z + az, bannerState(banner, az == 0 ? S : E, tier));
		f.set(x + 2 * ax, y + 6, z + 2 * az, Blueprint.hanging(Blocks.LANTERN));
		if (f.b.v >= 5) { f.post("festival_banner", x + ax, y + 6, z + az); f.post("festival_lantern", x + 2 * ax, y + 6, z + 2 * az); }   // where a festival hangs its own (2.4.12)
	}

	private static boolean near(java.util.List<int[]> taken, int x, int z, int d) {
		for (int[] t : taken) { int dx = t[0] - x, dz = t[1] - z; if (dx * dx + dz * dz < d * d) return true; }
		return false;
	}

	/**
	 * Banners, the trail and pylons of a plot (plan S1, S9, S10, S8). Poles with the sect's banner every 12 blocks along the main way and
	 * the paths, on alternate sides, each in the trim and pennant of the court it stands in; a banner hung on the tower of every gate
	 * (a large one each side of the main gate); wall banners at the corners and about every 36 blocks of the walls; a pair of poles at the
	 * door of every dormitory and dining hall; a pylon (a pillar capped with a crystal) every 48 blocks of the outer wall; and the main
	 * way inlaid down its middle in the stone of the sect's emblem.
	 */
	public static void lines(BlueprintPlot plot, Frame f) {
		java.util.List<int[]> LINES = new java.util.ArrayList<>();
		BY_PLOT.put(plot.seed, LINES);
		if (plot.spec.v < 3) return;
		String id = f.pal.id;
		net.minecraft.world.level.block.Block banner = id == null ? null : V6Wares.BANNER.get(id);
		if (banner == null) return;
		java.util.List<int[]> poles = new java.util.ArrayList<>(), walls = new java.util.ArrayList<>(), pylons = new java.util.ArrayList<>();

		// the trail: the middle of the main way in the emblem's stone
		Mat inlay = SectLayouts.inlay(id);
		if (inlay != null) for (int[] c : plot.wayCore()) {
			int h = plot.heightAt(c[0], c[1]);
			f.retop(c[0], c[1], f.pick(inlay, c[0], h - 1, c[1]));
			LINES.add(new int[]{5, c[0], c[1]});
		}

		// banner poles along the ways
		int n = 0;
		for (int[] c : plot.pathCells(-1)) {
			if (near(poles, c[0], c[1], 12) || plot.gateAt(c[0], c[1])) continue;
			int wx = run(plot, c[0], c[1], 1, 0), wz = run(plot, c[0], c[1], 0, 1);
			if (wx == wz) continue;
			boolean perpX = wx < wz;                                  // the way runs along z when it is narrow across x
			int tier = plot.tierAt(c[0], c[1]), hc = plot.heightAt(c[0], c[1]);
			for (int attempt = 0; attempt < 2; attempt++) {
				int sd = ((n + attempt) % 2 == 0) ? 1 : -1;
				int px = c[0], pz = c[1];
				int k = 0;
				while (k < 6 && plot.pathAt(px, pz)) { if (perpX) px += sd; else pz += sd; k++; }
				if (plot.pathAt(px, pz) || !plot.bare(px, pz)) continue;
				int hp = plot.heightAt(px, pz);
				if (hp - hc < -1 || hp - hc > 2) continue;
				// the arm runs back over the verge of the way
				int ax = perpX ? -sd : 0, az = perpX ? 0 : -sd;
				if (near(poles, px, pz, 12)) continue;
				pole(f, banner, px, hp, pz, ax, az, tier < 0 ? 4 : Math.min(3, tier));
				poles.add(new int[]{px, pz});
				LINES.add(new int[]{0, px, pz});
				n++;
				break;
			}
		}

		// banners on the towers of every gate
		for (BlueprintPlot.Gate g : plot.gates) {
			boolean main = g.from() < 0;
			int sz = -1;                                              // the side the people come from
			for (int s2 = -1; s2 <= 1; s2 += 2) if (plot.tierAt(g.x(), g.z() + s2 * (g.deep() + 3)) == g.from() || (main && plot.sectorAt(g.x(), g.z() + s2 * (g.deep() + 3)) < 0)) sz = s2;
			int tw = main ? 7 : 4, mo = g.open() + 1 + tw / 2, y = g.level() + (main ? 11 : 6);
			int tier = Math.max(0, Math.min(3, plot.tierAt(g.x(), g.z() - sz * (g.deep() + 3))));
			for (int sx = -1; sx <= 1; sx += 2) for (int face = (main ? 1 : -1); face <= 1; face += 2) {
				int fz = main ? sz : face;
				int bx = g.x() + sx * (main ? mo : mo - 1), bz = g.z() + fz * (g.deep() + 1);
				f.set(bx, y, bz, bannerState(banner, fz > 0 ? S : N, main ? 5 : tier));
				LINES.add(new int[]{2, bx, bz});
			}
		}

		// wall banners and pylons
		java.util.List<int[]> cells = plot.wallCells();
		java.util.Set<Long> wallSet = new java.util.HashSet<>();
		for (int[] w : cells) wallSet.add(((long) w[0] << 32) ^ (w[1] & 0xffffffffL));
		java.util.function.BiPredicate<Integer, Integer> isWall = (x, z) -> wallSet.contains(((long) x << 32) ^ (z & 0xffffffffL));
		int[][] D = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		java.util.List<int[]> corners = new java.util.ArrayList<>(), straight = new java.util.ArrayList<>();   // {x, z, dir, tier, lead}
		for (int[] w : cells) {
			int x = w[0], z = w[1];
			boolean wx = isWall.test(x - 1, z) || isWall.test(x + 1, z), wz = isWall.test(x, z - 1) || isWall.test(x, z + 1);
			if (wx && wz && !(isWall.test(x - 1, z) && isWall.test(x + 1, z) && isWall.test(x, z - 1) && isWall.test(x, z + 1))) corners.add(w);
			for (int d = 0; d < 4; d++) {
				int nx = x + D[d][0], nz = z + D[d][1];
				if (isWall.test(x - D[d][0], z - D[d][1]) && !isWall.test(nx, nz) && plot.bare(nx, nz) && plot.sectorAt(nx, nz) >= 0 && !plot.gateAt(x, z))
					straight.add(new int[]{x, z, d, w[2], w[3]});
			}
		}
		java.util.function.Consumer<int[]> hang = c -> {
			int nx = c[0] + D[c[2]][0], nz = c[1] + D[c[2]][1];
			int hi = plot.spec.wall + c[4], y = plot.heightAt(c[0], c[1]) + hi - 1;
			Direction face = c[2] == 0 ? E : c[2] == 1 ? W : c[2] == 2 ? S : N;
			f.set(nx, y, nz, bannerState(banner, face, c[3] < 0 ? 4 : Math.min(3, c[3])));
			walls.add(new int[]{nx, nz});
			LINES.add(new int[]{1, nx, nz});
		};
		// at the corners: the nearest straight stretch within 5 blocks of each
		for (int[] k : corners) {
			if (near(walls, k[0], k[1], 9)) continue;
			int[] best = null; int bd = Integer.MAX_VALUE;
			for (int[] c : straight) {
				int dx = c[0] - k[0], dz = c[1] - k[1], dd = dx * dx + dz * dz;
				if (dd >= 9 && dd <= 36 && dd < bd && !near(walls, c[0], c[1], 5)) { best = c; bd = dd; }
			}
			if (best != null) hang.accept(best);
		}
		for (int[] c : straight) if (!near(walls, c[0], c[1], 36)) hang.accept(c);
		// pylons: the outer wall only (the court at the world's edge), clear of every banner
		for (int[] c : straight) {
			if (c[3] != BlueprintPlot.OUTER || near(pylons, c[0], c[1], 48) || near(walls, c[0], c[1], 6) || near(poles, c[0], c[1], 5)) continue;
			int px = c[0] + D[c[2]][0] * 2, pz = c[1] + D[c[2]][1] * 2;
			if (!plot.bare(px, pz) || plot.sectorAt(px, pz) < 0) continue;
			int hp = plot.heightAt(px, pz);
			for (int k = 0; k < 3; k++) f.set(px, hp + k, pz, k == 0 ? Role.BASE : Role.PILLAR);
			f.set(px, hp + 3, pz, st(Wares.CRYSTAL[2]));
			if (System.getenv("MT_LINESDBG") != null && pylons.size() < 2) System.out.println("[pylon] at " + px + "," + pz + " ground " + hp + " wall cell " + c[0] + "," + c[1] + " dir " + c[2] + " reads " + f.b.get(f.bx(px, pz), f.oy + hp + 3, f.bz(px, pz)) + " / " + f.b.get(f.bx(px, pz), f.oy + hp, f.bz(px, pz)));
			pylons.add(new int[]{px, pz});
			LINES.add(new int[]{4, px, pz});
		}

		// the doors of dormitories and dining halls
		for (BlueprintPlot.Lot l : plot.lots) {
			String pid = l.piece.id();
			if (!(pid.contains("dorm") || pid.contains("rooms") || pid.contains("dining"))) continue;
			Frame g = f.at(l.x, l.level, l.z).turned(l.quarters);
			int tier = Math.max(0, Math.min(3, l.sector.tier));
			for (int sx = -1; sx <= 1; sx += 2) {
				int x = sx * 4;
				pole(g, banner, x, 0, 2, -sx, 0, tier);
				LINES.add(new int[]{3, l.x, l.z});
			}
		}
		if (System.getenv("MT_LINESDBG") != null) {
			int[] cnt = new int[6];
			for (int[] r : LINES) cnt[r[0]]++;
			System.out.println("[lines] " + id + " poles " + cnt[0] + " wall " + cnt[1] + " gate " + cnt[2] + " door " + cnt[3] + " pylons " + cnt[4] + " trail " + cnt[5]);
		}
	}

	/* ---------------------------------------------------------------- dormitories, yards, dining */

	/**
	 * A dormitory: four beds in matched pairs either side of a table, a chest at each end, one post at the foot of each
	 * bed (S6: as many posts as beds). Interior x -6 to 6 for 19 wide.
	 */
	public static Piece dorm(String id, int w, String role, Fit extra) {
		return BlueprintPieces.hall(id, w, 11, 4, false, (f, lot) -> {
			Room r = Room.of(f, w, 11, 2, f.pal.id);
			int xs = r.x1 - 1;
			for (int x : new int[]{2, xs}) {
				f.bed(x, 1, r.z0, S); f.bed(-x, 1, r.z0, S);
				f.post(role, x, 1, r.z0 + 3); f.post(role, -x, 1, r.z0 + 3);
			}
			r.table(0, 1, r.z0); r.seat(1, 1, r.z0, W); r.tea(0, 2, r.z0);
			r.chest(r.x1, 1, r.z0, S);
			r.chest(r.x1, 1, r.z1 - 1, W);
			r.banner(r.x1, 3, r.z0 + 3, W);
			extra.fit(f, lot);
		});
	}

	/**
	 * 2.4.20 (plan generation 9): an outer barracks. One long open floor, a row of double bunks along the back wall (nine, so eighteen
	 * beds), a ladder up to each upper bunk, a table, two chests by the door. Every bed is its own claim and its own home post: the
	 * lower bunk's post three steps in front of it on the floor, the upper's at the upper bed's height (Residence.beds looks one block
	 * up or down, so each post finds its own bed).
	 */
	public static Piece barracks(String id, String role, Fit extra) {
		int w = 25, d = 15, h = 6;
		return BlueprintPieces.hall(id, w, d, h, false, (f, lot) -> {
			Room r = Room.of(f, w, d, 2, f.pal.id);
			BlockState plank = st(r.wood.planks());
			for (int x = -8; x <= 8; x += 2) {
				f.bed(x, 1, r.z0, S);
				f.set(x, 2, r.z0, plank); f.set(x, 2, r.z0 + 1, plank);
				f.bed(x, 3, r.z0, S);
				f.post(role, x, 1, r.z0 + 3);
				f.post(role, x, 3, r.z0 + 2);
				int lx = x + (x < 0 ? -1 : 1);                                   // the ladder in the gap beside the bunk, away from the middle
				for (int y = 1; y <= 3; y++) f.set(lx, y, r.z0, plank);
				for (int y = 1; y <= 3; y++) f.set(lx, y, r.z0 + 1, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, S));
				if (x == 0) { for (int y = 1; y <= 3; y++) f.set(-1, y, r.z0, plank); for (int y = 1; y <= 3; y++) f.set(-1, y, r.z0 + 1, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, S)); }
			}
			r.table(4, 1, r.z1 - 1); r.seat(5, 1, r.z1 - 1, W);
			r.chest(r.x1, 1, r.z1 - 2, W);
			r.banner(r.x1, 3, r.z0 + 5, W);
			extra.fit(f, lot);
		});
	}

	/**
	 * 2.4.20 (plan generation 9): inner disciples' quarters. A shared hall down the middle and four rooms off it, two each side, each
	 * walled to the ceiling with a door to the hall: a bed, a chest, a desk and a stool. Residence.room() walks from the bed until walls
	 * and doors stop it, so each room is exactly one inner disciple's own.
	 */
	public static Piece innerQuarters(String id, String role, Fit extra) {
		int w = 23, d = 17, h = 5;
		return BlueprintPieces.hall(id, w, d, h, false, (f, lot) -> {
			Room r = Room.of(f, w, d, 2, f.pal.id);                         // x1 8, z0 -14, z1 -4
			int mid = (r.z0 + r.z1) / 2;                                      // the wall between the back and the front rooms
			for (int y = 1; y <= h - 1; y++) {
				for (int z = r.z0; z <= r.z1; z++) { f.set(3, y, z, Role.WALL); f.set(-3, y, z, Role.WALL); }
				for (int x = 4; x <= r.x1; x++) { f.set(x, y, mid, Role.WALL); f.set(-x, y, mid, Role.WALL); }
			}
			// a plank ceiling over the rooms, so a vaulted roof does not open them to each other above the walls
			BlockState ceil = st(r.wood.planks());
			for (int x = 3; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) { f.set(x, h, z, ceil); f.set(-x, h, z, ceil); }
			for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 2; k++) {
				int za = k == 0 ? r.z0 : mid + 1, zb = k == 0 ? mid - 1 : r.z1;   // the room's depth
				int dz = (za + zb) / 2;
				Direction out = side > 0 ? W : E;                             // the door opens toward the hall
				BlockState dr = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, out);
				f.set(side * 3, 1, dz, dr.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
				f.set(side * 3, 2, dz, dr.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
				f.bed(side * 6, 1, za, S);
				f.set(side * r.x1, 1, za, Furnish.facing(Blocks.CHEST, side > 0 ? W : E));
				f.set(side * r.x1, 1, zb, Furnish.slab(r.wood.slab(), true));
				f.set(side * (r.x1 - 1), 1, zb, Furnish.facing(r.wood.stairs(), side > 0 ? E : W));
				f.post(role, side * 6, 1, za + 2);
			}
			// the shared hall: a long table and a brazier
			for (int z = r.z0 + 2; z <= r.z1 - 3; z++) f.set(0, 1, z, Furnish.slab(r.wood.slab(), true));
			r.brazier(2, 1, r.z0);
			extra.fit(f, lot);
		});
	}

	/**
	 * A dining hall for a tier: tables across the middle with a seat each side, the cook's post and stoves by the back wall. In the core
	 * and the residences it has an upper room (two storeys): a tea room with low tables and cushions, reached by the stair at the back.
	 */
	public static Piece dining(int tier) {
		return BlueprintPieces.hall("dining" + tier, 17, 13, 4, false, lit(17, 13, 2, (f, lot) -> {
			Room r = Room.of(f, 17, 13, 2, f.pal.id);
			int n = storeys(f), sx = n > 1 ? 4 : 2;
			for (int x : new int[]{3, 4}) {
				r.put(x, 1, -7, BlueprintPieces.diningTable(tier));
				r.seat(x, 1, -5, N); r.seat(x, 1, -9, S);
			}
			r.put(sx, 1, r.z0, Furnish.facing(Blocks.SMOKER, S)); r.put(sx + 1, 1, r.z0, st(Blocks.BARREL));
			if (n > 1) r.put(r.x1, 1, r.z0 + 1, st(Blocks.CAULDRON)); else { r.put(5, 1, r.z0, st(Blocks.BARREL)); r.one(0, 1, r.z0, st(Blocks.CAULDRON)); }
			r.shelf(5, 1, -6, 2);
			r.banner(5, 3, -7, W);
			f.post("cook", 0, 1, n > 1 ? -8 : r.z0 + 1);
			f.zone("dining" + tier + "_" + lot.index, "Dining hall", -6, 0, -11, 6, 6, -2, tier == BlueprintPlot.HIGH ? Data.RANK_ELDER : tier, 0, 0);
			if (n < 2) return;
			Room u = r.floor(1);
			for (int z = -8; z <= -6; z++) { u.table(3, 1, z); u.cushion(2, 1, z); u.cushion(4, 1, z); }
			u.tea(3, 2, -7);
			u.shelf(5, 1, -9, 2); u.shelf(5, 1, -10, 2);
			u.brazier(5, 1, -5);
			u.banner(5, 3, -7, W);
		}));
	}

	/**
	 * A core disciple's courtyard house. One storey: the bed at the back between two chests, two study desks, shelves, a mat, braziers.
	 * Two storeys: the stair takes the back, so the ground floor is the study and the bed stands in a loft above it.
	 */
	public static Piece coreyard(int n, boolean seatBody, BlockState seat, boolean hidden) {
		return BlueprintPieces.hall("coreyard" + n, 15, 13, 4, false, lit(15, 13, 2, (f, lot) -> {
			Room r = Room.of(f, 15, 13, 2, f.pal.id);
			int fl = storeys(f);
			if (fl < 2) {
				f.bed(0, 1, r.z0, S);
				r.chest(2, 1, r.z0, S); r.chest(3, 1, r.z0, S);
				r.shelf(4, 1, r.z0 + 1, 2);
			} else {
				r.shelf(4, 1, r.z0, 2); r.shelf(4, 1, r.z0 + 1, 2);
				r.chest(4, 1, r.z0 + 2, W);
			}
			r.table(3, 1, r.z0 + 3); r.lectern(3, 2, r.z0 + 3, S); r.seat(3, 1, r.z0 + 4, N);
			f.set(0, 1, r.z0 + 3, seat);
			r.brazier(4, 1, r.z1);
			f.post("core", 0, 0, -1);
			f.zone("coreyard" + n, n < (hidden ? 2 : 1) ? "A core disciple's courtyard" : "A spare courtyard", -7, 0, -13, 7, 10, -1, Data.RANK_CORE, 0.2, 0);
			if (fl < 2) return;
			Room u = r.floor(1);      // the loft: the bed on the axis in front of the stair, a chest and a shelf either side
			u.bed(0, 1, r.z0 + 2);
			u.chest(2, 1, r.z0 + 2, S);
			u.shelf(4, 1, r.z0 + 2, 2); u.shelf(4, 1, r.z0 + 3, 2);
			u.table(3, 1, r.z1 - 1); u.tea(3, 2, r.z1 - 1);
			u.brazier(4, 1, r.z1);
			u.banner(4, 3, r.z0 + 2, W);
		}));
	}

	/* ---------------------------------------------------------------- the meeting hall (2.15) */

	/**
	 * The grand meeting hall at a size. All sizes: two long rows of low tables with a seat each side on the entrance floor,
	 * a platform one step up for the core disciples, a dais two steps up for the elders and the leader's seat, braziers and
	 * the sect's banners. The largest (35 by 25, 10 high) has a gallery on both sides, one storey up, reached by a flight
	 * of stairs at the front of each side. Posts: the leader on the dais, the elders' post beside it on the dais.
	 */
	public static Piece meetingHall(int w, int d, int h, BlockState seat) {
		boolean gallery = h >= 10;
		return BlueprintPieces.hall("hall", w, d, h, true, (f, lot) -> {
			Room r = Room.of(f, w, d, 3, f.pal.id);
			int x1 = r.x1, z0 = r.z0, z1 = r.z1;
			int step2 = z0 + 4, step1 = gallery ? z0 + 9 : z0 + 5;             // the stair rows: up to the dais, up to the platform
			boolean platform = gallery;
			BlockState floor = f.pal.get(Role.FLOOR).first();
			BlockState stair = f.pal.get(Role.STEP).first();
			int daisTop = platform ? 2 : 1;
			// ---- the dais (and the platform below it): raised floors with a stair run across the front of each
			for (int z = z0; z < step2; z++) for (int x = -x1; x <= x1; x++) { f.set(x, 1, z, floor); if (platform) f.set(x, 2, z, floor); }
			if (platform) {
				for (int z = step2; z < step1; z++) for (int x = -x1; x <= x1; x++) f.set(x, 1, z, floor);
				for (int x = -x1; x <= x1; x++) f.set(x, 2, step2, Furnish.facing(stair, N));
				for (int x = -x1; x <= x1; x++) f.set(x, 1, step1, Furnish.facing(stair, N));
			} else {
				for (int x = -x1; x <= x1; x++) f.set(x, 1, step2, Furnish.facing(stair, N));
				step1 = step2;
			}
			int dy = daisTop + 1;                                           // the y to stand on the dais
			// ---- the leader's seat: a throne of stairs against the back wall, banners above it
			f.set(0, dy, z0, Furnish.facing(r.wood.stairs(), S));
			for (int y = dy + 1; y <= dy + 2; y++) f.set(0, y, z0, Role.PILLAR);
			r.put(1, dy, z0, Furnish.slab(r.wood.slab(), false)); r.put(1, dy + 1, z0, r.wood.fence().defaultBlockState());
			r.put(2, dy, z0, r.f.pal.get(Role.BASE).first());
			r.banner(2, dy + 2, z0, S); r.banner(4, dy + 2, z0, S); r.banner(7, dy + 2, z0, S);
			f.post("leader", 0, dy, z0 + 2);
			f.post("hall", 5, dy, z0 + 2);
			// elders on mats either side of the throne
			for (int x : new int[]{3, 8, Math.max(9, x1 - 2)}) if (x <= x1) r.put(x, dy, z0 + 1, seat);
			r.brazier(x1, dy, z0);
			// ---- the platform: two rows of mats for the core disciples
			if (platform) {
				for (int z = step2 + 2; z <= step1 - 1; z += 2) for (int x = 2; x <= x1 - 1; x += 3) r.put(x, 2, z, seat);
				r.brazier(x1, 2, step1 - 1);
			}
			// ---- the entrance floor: long tables in matched pairs, a seat each side
			int zt0 = z1 - 1, zt1 = Math.max(step1 + 3, z1 - (gallery ? 6 : 8));
			int[] cols = w >= 35 ? new int[]{4, 9} : w >= 29 ? new int[]{4, 8} : new int[]{4};
			for (int x : cols) for (int z = zt0; z >= zt1; z--) {
				r.table(x, 1, z);
				if (((zt0 - z) & 1) == 0) { r.put(x - 1, 1, z, seat); r.put(x + 1, 1, z, seat); }
			}
			r.brazier(x1, 1, z1);
			r.banner(x1, 3, z1 - 3, W);
			if (gallery) gallery(f, r, w, d, h, seat, stair);
			if (f.b.v >= 5) {
				// 2.4.12, lectures: a lectern each side at the front of the dais (the lecturer stands behind the left one), and rows of cushions on the
				// entrance floor between the long tables, a pair each side of a clear aisle down the middle, for the pupils
				// plan generation 9 (2.4.20): lectures move to the lecture pavilion; the hall's seats serve the sect leader's own teachings,
				// with seats by rank: elders' mats by the throne, the core platform's mats, and the cushions below for the rest
				boolean v9 = f.b.v >= 9;
				r.lectern(4, dy, z0 + 3, S);
				f.post(v9 ? "hall_teacher" : "lecturer", -4, dy, z0 + 2);
				int rows = 0;
				for (int z = zt0; z >= zt1 && rows < 3; z -= 2, rows++) {
					r.put(1, 1, z, seat); r.put(2, 1, z, seat);
					for (int x : new int[]{-2, -1, 1, 2}) f.post(v9 ? "hall_seat" : "lecture", x, 1, z);
				}
				if (v9) {
					for (int x : new int[]{3, 8, Math.max(9, x1 - 2)}) if (x <= x1) { f.post("hall_elder", x, dy, z0 + 1); f.post("hall_elder", -x, dy, z0 + 1); }
					if (platform) for (int z = step2 + 2; z <= step1 - 1; z += 2) for (int x = 2; x <= x1 - 1; x += 3) { f.post("hall_core", x, 2, z); f.post("hall_core", -x, 2, z); }
				} else f.zone("lecture", "Lecture hall", -x1, 0, z0, x1, 8, z1, 0, 0, 0);
			}
			f.zone("hall", "Grand meeting hall", -(w / 2), 0, -d, w / 2, 20, -1, 0, 0, 0);
		});
	}

	/** The gallery of the grand hall: a floor at y 5 on a colonnade, four blocks deep on each side, rails, cushions, a flight up at the front. */
	private static void gallery(Frame f, Room r, int w, int d, int h, BlockState seat, BlockState stair) {
		int x1 = r.x1, z1 = r.z1;
		int gx0 = x1 - 3;                                                    // the gallery runs from gx0 to the wall
		int fz1 = z1 - 1, fz0 = fz1 - 4;                                     // the flight: five steps, z -6 down to -10 for the grand size
		int gz1 = fz0 - 1, gz0 = gz1 - 8;                                    // and the gallery floor beyond it
		BlockState floor = f.pal.get(Role.FLOOR).first(), beam = f.pal.get(Role.BEAM).first();
		for (int x = gx0; x <= x1; x++) for (int z = gz0; z <= gz1; z++) r.put(x, 5, z, x == gx0 ? beam : floor);
		// the flight at the wall: step k at y k + 1, with the block under it
		for (int k = 0; k < 5; k++) {
			int z = fz1 - k;
			for (int x = x1 - 1; x <= x1; x++) {
				for (int y = 1; y <= k; y++) r.put(x, y, z, floor);
				r.put(x, k + 1, z, Furnish.facing(stair, N));
			}
			r.put(x1 - 2, k + 2, z, r.wood.fence().defaultBlockState());   // a rail on the open side of the flight
		}
		// the rail along the inner edge, a post at every fourth block
		for (int z = gz0; z <= gz1; z++) r.put(gx0, 6, z, (z - gz0) % 4 == 0 ? r.f.pal.get(Role.PILLAR).first() : f.pal.get(Role.RAIL).first());
		for (int z = gz0; z <= gz1; z += 4) for (int y = 1; y <= 4; y++) r.put(gx0, y, z, f.pal.get(Role.PILLAR).first());
		for (int z = gz0 + 1; z <= gz1; z += 2) { r.put(gx0 + 1, 6, z, seat); r.put(gx0 + 3, 6, z, seat); }
		for (int z = gz0 + 2; z <= gz1; z += 4) r.put(gx0 + 2, 6, z, Furnish.slab(r.wood.slab(), false));
		for (int z = gz0; z <= gz1; z += 4) r.put(gx0, 7, z, Furnish.lantern(f));
		r.brazier(x1 - 1, 6, gz0);
	}

	/* ---------------------------------------------------------------- the leader's hall and the elders' peaks */

	/**
	 * The leader's hall. Three storeys: the ground floor is the audience and study (desks, shelves, the leader's mat), the first floor a library
	 * with a tea table and a balcony on each side, the second the bedchamber. With one storey (an older plan) the bed stands at the back as before.
	 */
	public static Piece leaderHall(int w, int d, int h) {
		return BlueprintPieces.hall("leader", w, d, h, true, lit(w, d, 3, (p, lot) -> {
			Room r = Room.of(p, w, d, 3, p.pal.id);
			int z0 = r.z0, x1 = r.x1, n = storeys(p);
			if (n < 2) {
				p.bed(0, 1, z0, S);
				p.set(2, 1, z0, st(Blocks.CHEST)); p.extra(2, 1, z0, "chest:leader"); p.set(-2, 1, z0, st(Blocks.CHEST));
				for (int x = 4; x <= x1; x++) r.shelf(x, 1, z0, 3);
			} else {
				for (int x = 4; x <= x1; x++) r.shelf(x, 1, z0, 3);
				p.set(4, 1, z0 + 2, Furnish.facing(Blocks.CHEST, S)); p.extra(4, 1, z0 + 2, "chest:leader");
				p.set(-4, 1, z0 + 2, Furnish.facing(Blocks.CHEST, S));
			}
			p.set(0, 1, z0 + 4, BlueprintPieces.mat(2));
			jadeFloor(p, z0 + 4);
			r.table(5, 1, z0 + 4); r.lectern(5, 2, z0 + 4, S); r.seat(5, 1, z0 + 5, N);
			r.banner(3, 3, z0, S); r.banner(7, 3, z0, S);
			r.brazier(x1, 1, z0 + 2); r.brazier(x1, 1, r.z1 - 1);
			r.banner(x1, 3, z0 + 6, W);
			p.post("leaderhome", 0, 1, -Math.min(8, d - 11));
			p.zone("leader", "Sect leader's courtyard", -(w / 2), 0, -d, w / 2, 16, -1, Data.RANK_GRAND, 0.6, 0);
			if (n < 2) return;
			// floor 1: the library. The side balconies' doorways are at z -12 to -10 (x 7 to 9 inside them), kept empty.
			Room l = r.floor(1);
			for (int z = z0; z <= z0 + 3; z++) { l.put(x1, 1, z, st(Blocks.BOOKSHELF)); l.put(x1, 2, z, st(Blocks.BOOKSHELF)); l.put(x1, 3, z, st(Blocks.BOOKSHELF)); }
			for (int z = -9; z <= -6; z++) { l.put(x1, 1, z, st(Blocks.BOOKSHELF)); l.put(x1, 2, z, st(Blocks.BOOKSHELF)); }
			l.table(5, 1, -8); l.lectern(5, 2, -8, S); l.seat(5, 1, -7, N);
			l.table(5, 1, -14); l.lectern(5, 2, -14, S); l.seat(5, 1, -13, N);
			l.mat(3, 1, -12, 2);
			l.table(0, 1, -11); l.tea(0, 2, -11); l.cushion(-1, 1, -11); l.cushion(1, 1, -11);
			l.brazier(6, 1, z0); l.brazier(6, 1, -6);
			l.banner(4, 3, z0, S);
			if (n < 3) return;
			// floor 2: the bedchamber, the bed on the axis in front of the stair
			Room c = r.floor(2);
			c.bed(0, 1, z0 + 2);
			c.chest(2, 1, z0 + 2, S);
			for (int z = z0; z <= z0 + 3; z++) { c.put(x1, 1, z, st(Blocks.BOOKSHELF)); c.put(x1, 2, z, st(Blocks.BOOKSHELF)); }
			c.brazier(6, 1, z0 + 1);
			c.banner(4, 3, z0, S);
			c.table(0, 1, -10); c.tea(0, 2, -10); c.cushion(-1, 1, -10); c.cushion(1, 1, -10);
			c.brazier(6, 1, -6);
		}));
	}

	/** 2.4.20 (plan generation 9): jade tiles in the floor round the cultivation mat of an elder's or the leader's hall (x -1 to 1). */
	static void jadeFloor(Frame p, int zm) {
		if (p.b.v < 9) return;
		BlockState t = SectYards.block("jade_tiles", null);
		if (t == null) return;
		for (int z = zm - 1; z <= zm + 1; z++) for (int x = -1; x <= 1; x++) p.set(x, 0, z, t);
	}

	/** An elder's peak: a reception court in front (a seat each side), the palace behind it furnished like a grand pavilion. */
	public static Piece peak(int n, int w, int d, boolean hidden, BlockState seat) {
		return BlueprintPieces.of("peak" + n, w, d, (p, lot) -> {
			int hw = w / 2, hx = hw - 3, back = -(d - 3), front = back + (d >= 25 ? 11 : 7);
			BlueprintPieces.pave(p, w, d, BlueprintPieces.YARD, 0);
			p.hall(-hx, back, hx, front, 0, 5, S, 1, false);
			BlueprintLight.fill(p, -(hx - 1), 1, back + 1, hx - 1, 4, front - 1, BlueprintLight.Mode.LANTERNS);
			Room r = Room.of(p, w, front - back + 5, 2, p.pal.id);       // the palace only: x -(hx - 1) to hx - 1, z back + 1 to front - 1
			int x1 = hx - 1, z0 = back + 1, z1 = front - 1;
			int fl = storeys(p), mid = (back + front) / 2;
			if (fl < 2) {
				p.bed(0, 1, z0, S);
				r.put(2, 1, z0, st(Blocks.CHEST)); r.table(1, 1, z0);
				r.shelf(x1, 1, z0, 2); r.shelf(x1, 1, z0 + 1, 2); r.shelf(x1 - 1, 1, z0, 2);
			} else {
				r.shelf(x1, 1, z0, 2); r.shelf(x1, 1, z0 + 1, 2); r.shelf(x1 - 1, 1, z0, 2);
				r.chest(x1 - 1, 1, z0 + 1, S);
			}
			r.table(x1 - 1, 1, z0 + 4); r.lectern(x1 - 1, 2, z0 + 4, S); r.seat(x1 - 1, 1, z0 + 5, N);
			p.set(0, 1, z0 + 3, BlueprintPieces.mat(2));
			jadeFloor(p, z0 + 3);
			for (int k = 0; k < Math.min(hidden ? 2 : 1, x1 / 2); k++) r.put(2 + 2 * k, 1, z1, st(Wares.CRYSTAL[Math.min(5, hidden ? 3 : 2)]));
			r.brazier(x1, 1, z1);
			r.banner(x1, 3, z0 + 3, W);
			if (fl > 1) {
				// the chamber above: the bed in front of the stair, chests, a desk and a tea table. The side balconies of a wide palace open at
				// z mid - 1 to mid + 1 (x x1 - 2 to x1 inside them), the front one at x -1 to 1: nothing stands there. A narrow palace
				// (15 wide) has only the front balcony and the bed goes to one side.
				Room u = r.floor(1);
				boolean roomy = z1 - z0 >= 8;
				if (roomy) { u.bed(0, 1, z0 + 2); u.chest(2, 1, z0 + 2, S); }
				else { u.bed(-x1, 1, z0 + 2); u.one(x1, 1, z0 + 2, Furnish.facing(Blocks.CHEST, S)); }
				u.shelf(x1, 1, z0, 2); u.shelf(x1, 1, z0 + 1, 2); u.shelf(x1 - 1, 1, z0, 2);
				if (roomy) {
					u.table(x1 - 1, 1, mid + 3); u.lectern(x1 - 1, 2, mid + 3, S); u.seat(x1 - 1, 1, mid + 4, N);
					u.table(0, 1, mid); u.tea(0, 2, mid); u.cushion(-1, 1, mid); u.cushion(1, 1, mid);
				}
				u.brazier(x1, 1, z1);
				u.banner(x1, 3, z0 + 3, W);
				relight(p, x1, z0, z1, fl);
			}
			p.set(-(hx / 2), 0, front + 5, seat); p.set(hx / 2, 0, front + 5, seat);
			p.set(-(hw - 1), 0, -3, st(Wares.FORMATION));
			p.lamp(-(hw - 1), 0, front + 2); p.lamp(hw - 1, 0, front + 2);
			if (w >= 19) p.tree(hw - 2, 0, -3, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 5);
			// the grounds are not mirrored (plan O51a, Daniel 16:15Z): a training corner at the left of the court, a herb bed and a bench at the right.
			// Both stand well clear of the way in (the middle three blocks) and of the doors of the palace (O51c).
			if (w >= 19) {
				BlockState dummy = st(com.myriadthunder.V6Wares.PRESSURE_DUMMY);
				p.set(-(hw - 3), 0, front + 5, dummy); p.set(-(hw - 3), 0, front + 8, dummy);
				p.set(-(hw - 5), 0, front + 7, BlueprintPieces.mat(0));
				for (int z = front + 5; z <= front + 8; z++) p.set(hw - 2, 0, z, Blueprint.stair(Blocks.SPRUCE_STAIRS, Direction.WEST));
				for (int z = front + 5; z <= front + 9; z++) for (int x = hw - 4; x <= hw - 3; x++) if (BlueprintKit.rnd(p.seed, p.bx(x, z), 31, p.bz(x, z)) < 0.7) p.set(x, 0, z, st(Blocks.ALLIUM));
			}
			// 2.4.20 (plan generation 9): two jade pillars either side of the way up to the palace door
			BlockState jp = p.b.v >= 9 ? SectYards.block("jade_pillar", null) : null;
			if (jp != null) for (int x : new int[]{-3, 3}) for (int y = 0; y <= 1; y++) p.set(x, y, front + 2, jp);
			p.post("elder", 0, 0, front + 3);
			p.zone("peak" + n, "Elder peak", -hw, 0, -d, hw, 16, front + 1, Data.RANK_ELDER, 0.4, 0);
			p.zone("court" + n, "An elder's reception court", -hw, 0, front + 2, hw, 16, -1, Data.RANK_ELDER, 0.2, 0);
		});
	}
}
