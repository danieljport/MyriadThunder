package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

import static com.myriadthunder.world.Blueprint.hanging;
import static com.myriadthunder.world.Blueprint.slabTop;
import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * 2.5.1.4 (plan generation 19): the inside of a ward town's Town hall. Until then the hall was a single shell, 77 blocks long,
 * with a lectern and a lantern in it and the shelves and chests the furnishing quota ran along its walls: an empty barn. From
 * plan generation 19 it is a house of rooms, as a yamen is: a reception hall at the door, behind it the great hall where the
 * town meets (a dais, benches, a red runner), and behind that the town lord's office. Two wings run off a corridor either
 * side of the great hall, six rooms in each: the Hall of Records, the financier's office, the treasury, the clerks' hall, the
 * west meeting hall and the petitions office on the west; the envoys' office, the guest rooms, the magistrate's office, the
 * watch office, the east meeting hall and the works office on the east. Every room is a zone with its own name, so the
 * HUD says where you stand.
 *
 * The shell (walls, windows, roof, doorway) is the same hall as before, only deeper (28 rows, not 22), and is drawn by
 * {@link Blueprint#hall}; this class draws the floors, ceilings, partitions, ways and furniture inside it. Coordinates are
 * (u, v): u eastward from the inside's west wall (0 to 74), v southward from its north wall (0 to 26), dy up from the floor
 * (the floor is dy 0; rooms are four high and the great hall seven).
 */
final class TownHalls {
	/** The inside of the shell: 75 across, 27 deep. */
	static final int W = 75, D = 27;
	static final BlockState AIR = Blueprint.AIR;

	private final Blueprint b;
	private final Pal p;
	private final int ox, oz, y;
	private final BlockState wall = TownPlan.terracotta(DyeColor.WHITE);
	private final BlockState planks = st(Blocks.SPRUCE_PLANKS);
	private final BlockState shelf = st(Blocks.BOOKSHELF);
	private final List<int[]> attic = new ArrayList<>();

	private TownHalls(Blueprint b, Pal p, int ax, int az, int y) {
		this.b = b; this.p = p; this.ox = ax + 1; this.oz = az + 1; this.y = y;
	}

	/** Draws the rooms into a hall shell whose walls stand at ax, az and bx, bz (the shell must be 77 by 28). */
	static void build(Blueprint b, Pal p, int ax, int az, int bx, int bz, int y) {
		if (bx - ax - 1 != W || bz - az - 1 != D) return;
		new TownHalls(b, p, ax, az, y).draw();
	}

	/* ---------------------------------------------------------------- the plan */

	/** One of the twelve side rooms: its inside, the way it opens (door on the south wall, or the north), its name, and what it holds. */
	private record Rm0(int u0, int v0, int u1, int v1, boolean south, String id, String name) {}

	private static final Rm0[] ROOMS = {
		new Rm0(0, 0, 7, 9, true, "records", "Hall of Records"),
		new Rm0(9, 0, 16, 9, true, "financier", "Financier's Office"),
		new Rm0(18, 0, 25, 9, true, "treasury", "Treasury"),
		new Rm0(0, 15, 7, 26, false, "clerks", "Clerks' Hall"),
		new Rm0(9, 15, 16, 26, false, "westmeet", "West Meeting Hall"),
		new Rm0(18, 15, 25, 26, false, "petitions", "Petitions Office"),
		new Rm0(49, 0, 56, 9, true, "envoys", "Envoys' Office"),
		new Rm0(58, 0, 65, 9, true, "guests", "Guest Rooms"),
		new Rm0(67, 0, 74, 9, true, "magistrate", "Magistrate's Office"),
		new Rm0(49, 15, 56, 26, false, "watch", "Watch Office"),
		new Rm0(58, 15, 65, 26, false, "eastmeet", "East Meeting Hall"),
		new Rm0(67, 15, 74, 26, false, "works", "Works Office"),
	};

	private void draw() {
		// floors
		fill(0, 0, 0, 74, 0, 26, st(Blocks.POLISHED_ANDESITE));
		for (Rm0 r : ROOMS) fill(r.u0, 0, r.v0, r.u1, 0, r.v1, planks);
		fill(27, 0, 0, 47, 0, 5, planks);
		fill(27, 0, 18, 47, 0, 26, st(Blocks.STONE_BRICKS));
		// ceilings: four rooms high, the great hall seven
		fill(0, 5, 0, 26, 5, 26, p.beam());
		fill(48, 5, 0, 74, 5, 26, p.beam());
		fill(27, 5, 0, 47, 5, 5, p.beam());
		fill(27, 5, 18, 47, 5, 26, p.beam());
		fill(26, 8, 6, 48, 8, 17, p.beam());
		// partitions
		for (int u : new int[]{8, 17, 57, 66}) { part(u, 0, u, 9, 4); part(u, 15, u, 26, 4); }
		// the partitions at u 17 and 57 meet the shell where it has a window: that window is walled up (it would look onto a blank wall)
		for (int u : new int[]{17, 57}) for (int v : new int[]{-1, 27}) for (int dy = 2; dy <= 4; dy++) set(u, dy, v, b.get(x(u + 1), y + dy, z(v)));
		part(0, 10, 25, 10, 4); part(0, 14, 25, 14, 4); part(49, 10, 74, 10, 4); part(49, 14, 74, 14, 4);
		for (int u : new int[]{26, 48}) { part(u, 0, u, 5, 4); part(u, 6, u, 17, 7); part(u, 18, u, 26, 4); }
		part(27, 6, 47, 6, 7); part(27, 17, 47, 17, 7);
		// ways: each side room onto its corridor, the corridors into the great hall, the lord's door, the reception arch
		for (Rm0 r : ROOMS) way(r.u0 + 2, r.south ? 10 : 14, true, 3);
		way(26, 11, false, 3); way(48, 11, false, 3);
		way(36, 6, true, 3);
		way(34, 17, true, 7);
		way(26, 19, false, 3); way(48, 19, false, 3);
		// lanterns in the corridors, then the rooms
		for (int u = 4; u < 26; u += 6) { hang(u, 12, 4); hang(74 - u, 12, 4); }
		for (Rm0 r : ROOMS) { Rm m = new Rm(r); m.furnish(); }
		reception(); greatHall(); office();
		// a light on the floor of every attic, so that nothing spawns up there
		for (int[] a : new int[][]{{6, 6}, {19, 6}, {6, 20}, {19, 20}, {55, 6}, {68, 6}, {55, 20}, {68, 20}, {37, 3}, {37, 22}}) set(a[0], 6, a[1], st(Blocks.LANTERN));
		for (int u : new int[]{31, 37, 43}) set(u, 9, 11, st(Blocks.LANTERN));
		// zones: the whole hall is "Town hall", each room under its own name (the smallest zone is the one the HUD reads)
		for (Rm0 r : ROOMS) zone("th_" + r.id, "Town hall: the " + r.name, r.u0, r.v0, r.u1, r.v1, 5);
		zone("th_corridor_w", "Town hall: the west corridor", 0, 11, 25, 13, 5);
		zone("th_corridor_e", "Town hall: the east corridor", 49, 11, 74, 13, 5);
		zone("th_reception", "Town hall: the Reception Hall", 27, 18, 47, 26, 5);
		zone("th_great", "Town hall: the Great Hall", 27, 7, 47, 16, 8);
		zone("th_lord", "Town hall: the Town Lord's Office", 27, 0, 47, 5, 5);
		// two guards at the door, two on the dais
		b.post("guard", x(34), y + 1, z(25)); b.post("guard", x(40), y + 1, z(25));
		b.post("guard", x(33), y + 2, z(8)); b.post("guard", x(41), y + 2, z(8));
	}

	/* ---------------------------------------------------------------- the great hall, the reception and the lord's office */

	private void reception() {
		fill(36, 1, 18, 38, 1, 26, carpet(DyeColor.RED));
		// two counters with a clerk behind each, an aisle between
		for (int a : new int[]{29, 41}) {
			boolean east = a > 37; // the east counter is the west one turned about the runner (u 37), candle and lantern included
			fill(a, 1, 21, a + 4, 1, 21, slabTop(Blocks.SPRUCE_SLAB));
			set(a + (east ? 3 : 1), 2, 21, Furnish.candles(2, true)); set(a + (east ? 1 : 3), 2, 21, st(Blocks.LANTERN));
			seat(a + 1, 20, Direction.SOUTH); seat(a + 3, 20, Direction.SOUTH);
			set(a + 2, 1, 19, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
		}
		// benches for those who wait, along both side walls, facing across the hall
		for (int v = 23; v <= 25; v += 2) {
			seat(28, v, Direction.EAST); seat(29, v, Direction.EAST);
			seat(46, v, Direction.WEST); seat(45, v, Direction.WEST);
		}
		// notice boards by the door, and a brazier either side of the runner
		for (int u : new int[]{33, 41}) set(u, 1, 26, noticeBoard(Direction.NORTH));
		for (int u : new int[]{35, 39}) { set(u, 1, 24, st(Blocks.STONE_BRICKS)); set(u, 2, 24, st(Blocks.LANTERN)); }
		for (int u = 30; u <= 44; u += 7) { hang(u, 20, 4); hang(u, 24, 4); }
		hang(37, 22, 4);
		set(28, 1, 19, st(Blocks.POTTED_FERN)); set(46, 1, 19, st(Blocks.POTTED_FERN));
	}

	private void greatHall() {
		// the runner, the dais and its steps, the lord's seat, the benches
		fill(36, 1, 10, 38, 1, 16, carpet(DyeColor.RED));
		fill(30, 1, 8, 44, 1, 9, planks);
		for (int u = 34; u <= 40; u++) set(u, 1, 10, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
		fill(34, 2, 8, 40, 2, 9, carpet(DyeColor.RED));
		set(37, 2, 8, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
		set(36, 2, 8, st(Blocks.SPRUCE_FENCE)); set(38, 2, 8, st(Blocks.SPRUCE_FENCE));
		for (int a : new int[]{30, 40}) for (int v = 12; v <= 16; v += 2) for (int u = a; u <= a + 4; u++) seat(u, v, Direction.NORTH);
		// banners behind the dais, lanterns on beams across the roof of the hall
		for (int u : new int[]{29, 31, 33, 41, 43, 45}) set(u, 3, 7, modBanner(Direction.SOUTH));
		BlockState beam = st(Blocks.STRIPPED_SPRUCE_LOG).setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
		for (int u = 29; u <= 45; u += 4) {
			fill(u, 7, 7, u, 7, 16, beam);
			for (int v : new int[]{9, 14}) set(u, 6, v, hanging(Blocks.LANTERN));
		}
		for (int u : new int[]{27, 47}) { set(u, 1, 8, st(Blocks.POTTED_FERN)); set(u, 1, 15, st(Blocks.POTTED_FERN)); }
	}

	private void office() {
		// bookshelves behind, the desk, the lord's chair and two for the callers, a map table and a sitting corner
		for (int dy = 1; dy <= 3; dy++) { for (int u = 28; u <= 34; u++) set(u, dy, 0, shelf); for (int u = 40; u <= 46; u++) set(u, dy, 0, shelf); }
		for (int u : new int[]{36, 38}) set(u, 3, 0, modBanner(Direction.SOUTH)); // not 37: a window is there
		fill(33, 1, 1, 41, 1, 4, carpet(DyeColor.RED));
		fill(34, 1, 2, 40, 1, 2, slabTop(Blocks.SPRUCE_SLAB));
		seat(37, 1, Direction.SOUTH);
		seat(35, 4, Direction.NORTH); seat(39, 4, Direction.NORTH);
		set(35, 2, 2, Furnish.candles(1, true)); set(39, 2, 2, st(Blocks.LANTERN)); set(37, 2, 2, st(Blocks.POTTED_FERN));
		// the map table (west) and the sitting corner (east)
		set(29, 1, 3, st(Blocks.CARTOGRAPHY_TABLE)); set(30, 1, 3, slabTop(Blocks.SPRUCE_SLAB)); set(31, 1, 3, slabTop(Blocks.SPRUCE_SLAB));
		seat(44, 4, Direction.EAST); seat(46, 4, Direction.WEST); set(45, 1, 4, slabTop(Blocks.SPRUCE_SLAB)); set(45, 2, 4, Furnish.candles(1, false));
		for (int u : new int[]{28, 46}) set(u, 1, 1, Furnish.facing(Blocks.CHEST, Direction.SOUTH));
		for (int u : new int[]{31, 33, 41, 43}) set(u, 2, 5, modBanner(Direction.NORTH));
		for (int u : new int[]{32, 42}) hang(u, 3, 4);
		hang(37, 2, 4);
	}

	/* ---------------------------------------------------------------- one side room */

	/**
	 * A side room, seen from its door: a is across (0 the west side), c deep into the room from the door (0 the row nearest it).
	 * The door's own cells (a 2 to 4) and the two rows before them are kept clear, and so are the cells before a second door
	 * onto the reception (a 0 or 7, c 4 to 6, in the petitions and watch offices).
	 */
	private final class Rm {
		final Rm0 r;
		Rm(Rm0 r) { this.r = r; }
		int d() { return r.v1 - r.v0 + 1; }
		int U(int a) { return r.u0 + a; }
		int V(int c) { return r.south ? r.v1 - c : r.v0 + c; }
		Direction in() { return r.south ? Direction.NORTH : Direction.SOUTH; }
		Direction out() { return in().getOpposite(); }
		void set(int a, int dy, int c, BlockState s) { TownHalls.this.set(U(a), dy, V(c), s); }
		/** A block over a rectangle of a (a0 to a1) and c (c0 to c1) at one height. */
		void put(int a0, int a1, int c0, int c1, int dy, BlockState s) { for (int a = a0; a <= a1; a++) for (int c = c0; c <= c1; c++) set(a, dy, c, s); }
		void shelves(int a0, int a1, int c, int h) { for (int a = a0; a <= a1; a++) for (int dy = 1; dy <= h; dy++) set(a, dy, c, shelf); }
		void seat(int a, int c, Direction look) { TownHalls.this.seat(U(a), 1, V(c), look); }
		void desk(int a0, int a1, int c) { put(a0, a1, c, c, 1, slabTop(Blocks.SPRUCE_SLAB)); }
		void lamp(int a, int c) { set(a, 4, c, hanging(Blocks.LANTERN)); }
		void lectern(int a, int c, Direction face) { set(a, 1, c, Furnish.facing(Blocks.LECTERN, face)); }
		void chest(int a, int c, int dy) { set(a, dy, c, Furnish.facing(Blocks.CHEST, out())); }
		void barrel(int a, int c) { set(a, 1, c, Furnish.facing(Blocks.BARREL, Direction.UP)); }
		void candle(int a, int c, int n) { set(a, 2, c, Furnish.candles(n, true)); }
		void bed(int a, int c, DyeColor col) { b.bed(x(U(a)), y + 1, z(V(c)), out(), col); }

		void furnish() {
			int d = d();
			lamp(3, 2); lamp(3, d - 3); lamp(5, 6);
			switch (r.id) {
				case "records" -> {
					put(2, 5, 4, 6, 1, carpet(DyeColor.BROWN));
					shelves(0, 7, d - 1, 3);
					for (int c = 3; c <= d - 2; c++) { shelves(0, 0, c, 3); shelves(7, 7, c, 3); }
					desk(3, 4, 5); seat(2, 5, Direction.EAST); seat(5, 5, Direction.WEST); candle(3, 5, 2);
					lectern(3, 7, out()); lectern(4, 7, out());
				}
				case "financier" -> {
					put(1, 6, 2, 7, 1, carpet(DyeColor.YELLOW));
					desk(2, 5, 6); seat(3, 7, out()); seat(4, 7, out()); seat(2, 4, in()); seat(5, 4, in());
					candle(2, 6, 1); set(4, 2, 6, st(Blocks.RAW_GOLD_BLOCK)); set(5, 2, 6, st(Blocks.GOLD_BLOCK));
					for (int a = 0; a <= 7; a++) if (a != 3 && a != 4) chest(a, d - 1, 1);
					shelves(3, 4, d - 1, 3);
					for (int c = 4; c <= 6; c += 2) { barrel(0, c); barrel(7, c); }
					lectern(0, 2, Direction.EAST);
				}
				case "treasury" -> {
					put(0, 7, 0, d - 1, 0, st(Blocks.DEEPSLATE_TILES));
					// a barred vault at the back, a gap in its bars, and the keeper's desk before it
					for (int a = 0; a <= 7; a++) if (a != 3 && a != 4) for (int dy = 1; dy <= 3; dy++) set(a, dy, 6, st(Blocks.IRON_BARS));
					for (int a = 0; a <= 7; a++) { chest(a, d - 1, 1); set(a, 2, d - 1, st(a % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.RAW_GOLD_BLOCK)); if (a != 3 && a != 4) barrel(a, 7); }
					for (int a : new int[]{1, 5}) set(a, 2, 7, st(Blocks.LANTERN));
					desk(2, 5, 3); seat(3, 4, out()); seat(4, 4, out()); candle(2, 3, 1);
				}
				case "clerks" -> {
					shelves(0, 7, d - 1, 3);
					for (int a : new int[]{1, 5}) for (int c = 3; c <= 9; c += 3) { desk(a, a + 1, c); seat(a, c + 1, out()); seat(a + 1, c + 1, out()); candle(a, c, 1); }
				}
				case "westmeet", "eastmeet" -> {
					put(2, 5, 2, d - 2, 1, carpet(r.id.equals("westmeet") ? DyeColor.GREEN : DyeColor.BLUE));
					put(3, 4, 3, d - 3, 1, slabTop(Blocks.SPRUCE_SLAB));
					for (int c = 3; c <= d - 3; c++) { seat(2, c, Direction.EAST); seat(5, c, Direction.WEST); }
					seat(3, d - 2, out()); seat(4, d - 2, out());
					candle(3, 5, 2); set(4, 2, 7, st(Blocks.LANTERN)); candle(3, d - 3, 1);
					shelves(0, 2, d - 1, 2); shelves(5, 7, d - 1, 2);
					set(2, 3, d - 1, modBanner(out())); set(5, 3, d - 1, modBanner(out()));
				}
				case "petitions" -> {
					put(0, 5, 8, 8, 1, planks);
					for (int c = 1; c <= 5; c += 2) seat(0, c, Direction.EAST);
					desk(1, 3, 9); seat(1, 10, out()); seat(2, 10, out()); seat(3, 10, out()); candle(2, 9, 1);
					shelves(0, 7, d - 1, 3);
					set(7, 1, 3, noticeBoard(Direction.WEST));
				}
				case "envoys" -> {
					put(2, 5, 3, 7, 1, carpet(DyeColor.RED));
					desk(2, 5, 5); seat(3, 6, out()); seat(4, 6, out()); seat(2, 3, in()); seat(5, 3, in());
					candle(2, 5, 1); set(5, 2, 5, st(Blocks.POTTED_FERN)); lectern(3, 8, out());
					// the banners of the sects whose envoys come, along the back and the side walls
					List<String> sects = new ArrayList<>();
					for (Data.Sect S : Data.ALL_SECTS) if (!S.hidden() && V6Wares.BANNER.containsKey(S.id())) sects.add(S.id());
					int i = 0;
					for (int a = 0; a <= 7 && i < sects.size(); a++) {
							if (window(U(a))) continue; // a banner hung on a window would hang on nothing
							BlockState bn = Furnish.banner(sects.get(i++), out()); if (bn != null) set(a, 3, d - 1, bn);
						}
					for (int c = d - 2; c >= 3 && i < sects.size(); c--) {
						BlockState bn = Furnish.banner(sects.get(i++), Direction.EAST); if (bn != null) set(0, 3, c, bn);
						if (i < sects.size()) { bn = Furnish.banner(sects.get(i++), Direction.WEST); if (bn != null) set(7, 3, c, bn); }
					}
					for (int a = 0; a <= 7; a++) { set(a, 1, d - 1, shelf); set(a, 2, d - 1, shelf); }
				}
				case "guests" -> {
					put(2, 5, 3, 8, 1, carpet(DyeColor.BROWN));
					bed(1, 9, DyeColor.RED); bed(6, 9, DyeColor.BLUE); bed(1, 5, DyeColor.GREEN); bed(6, 5, DyeColor.YELLOW);
					desk(3, 4, 6); candle(3, 6, 1); set(4, 2, 6, st(Blocks.POTTED_FERN)); seat(3, 7, out()); seat(4, 5, in());
					for (int c : new int[]{9, 5}) { barrel(0, c); barrel(7, c); }
					set(2, 1, 9, Furnish.facing(Blocks.CHEST, Direction.EAST)); set(5, 1, 9, Furnish.facing(Blocks.CHEST, Direction.WEST));
				}
				case "magistrate" -> {
					put(2, 5, 2, 7, 1, carpet(DyeColor.BLACK));
					desk(2, 5, 6); seat(3, 7, out()); seat(4, 7, out()); seat(2, 4, in()); seat(5, 4, in());
					candle(2, 6, 1); set(5, 2, 6, st(Blocks.BELL));
					shelves(0, 7, d - 1, 3); lectern(1, 8, out()); lectern(6, 8, out());
				}
				case "watch" -> {
					for (int a = 0; a <= 7; a++) { set(a, 1, d - 1, st(Blocks.IRON_BARS)); set(a, 2, d - 1, rackTrapdoor(out())); }
					bed(0, 10, DyeColor.RED); bed(7, 10, DyeColor.RED); bed(7, 7, DyeColor.RED);
					desk(3, 4, 6); seat(2, 6, Direction.EAST); seat(5, 6, Direction.WEST); candle(3, 6, 1);
					for (int c = 7; c <= 9; c += 2) barrel(1, c);
					lectern(6, 3, Direction.WEST);
				}
				case "works" -> {
					set(1, 1, d - 1, st(Blocks.CARTOGRAPHY_TABLE)); set(3, 1, d - 1, st(Blocks.CARTOGRAPHY_TABLE)); set(5, 1, d - 1, st(Blocks.LOOM)); set(7, 1, d - 1, st(Blocks.STONECUTTER));
					put(2, 5, 4, 8, 1, slabTop(Blocks.SPRUCE_SLAB)); candle(3, 6, 1); set(4, 2, 7, st(Blocks.LANTERN));
					for (int c : new int[]{4, 8}) { seat(1, c, Direction.EAST); seat(6, c, Direction.WEST); }
					for (int c = 3; c <= 9; c += 2) barrel(0, c);
					shelves(7, 7, 3, 3); shelves(7, 7, 4, 3); shelves(7, 7, 9, 3); shelves(7, 7, 10, 3);
				}
				default -> {}
			}
		}
	}

	/* ---------------------------------------------------------------- drawing helpers */

	/** Whether the shell has a window at this u (on its north and south walls: every fourth cell, counted from the middle). */
	private static boolean window(int u) { return Math.floorMod(u, 4) == 1; }

	private int x(int u) { return ox + u; }
	private int z(int v) { return oz + v; }

	private void set(int u, int dy, int v, BlockState s) { b.set(x(u), y + dy, z(v), s); }

	private void fill(int u0, int dy0, int v0, int u1, int dy1, int v1, BlockState s) { b.fill(x(u0), y + dy0, z(v0), x(u1), y + dy1, z(v1), s); }

	private void hang(int u, int v, int dy) { set(u, dy, v, hanging(Blocks.LANTERN)); }

	/** A seat at (u, dy, v) for someone looking toward {@code look}: a stair with its tall back behind them. */
	private void seat(int u, int dy, int v, Direction look) { set(u, dy, v, stair(Blocks.SPRUCE_STAIRS, look.getOpposite())); }

	/** A seat in the hall's own cells (dy 1) for someone looking toward {@code look}. */
	private void seat(int u, int v, Direction look) { seat(u, 1, v, look); }

	private static BlockState noticeBoard(Direction face) { return V6Wares.NOTICE_BOARD.defaultBlockState().setValue(com.myriadthunder.block.NoticeBoardBlock.FACING, face); }

	/** The hall's banner (a festival banner, red) hung facing {@code face}. */
	private static BlockState modBanner(Direction face) { return Furnish.facing(V6Wares.FESTIVAL_BANNER, face); }

	private static BlockState rackTrapdoor(Direction face) {
		return Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, face)
			.setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP);
	}

	private static BlockState carpet(DyeColor c) { return Blocks.CARPET.pick(c).defaultBlockState(); }

	/** A partition wall, hh high, with a beam course at its fourth row (and seventh, in the great hall's tall walls). */
	private void part(int u0, int v0, int u1, int v1, int hh) {
		for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int dy = 1; dy <= hh; dy++) set(u, dy, v, dy == 4 || dy == 7 ? p.beam() : wall);
	}

	/** A way through a partition, w wide from (u, v) along u or along v, three high, a post at each side. */
	private void way(int u, int v, boolean alongU, int w) {
		for (int i = 0; i < w; i++) for (int dy = 1; dy <= 3; dy++) set(alongU ? u + i : u, dy, alongU ? v : v + i, AIR);
		for (int dy = 1; dy <= 4; dy++) {
			set(alongU ? u - 1 : u, dy, alongU ? v : v - 1, p.pillar());
			set(alongU ? u + w : u, dy, alongU ? v : v + w, p.pillar());
		}
	}

	private void zone(String name, String label, int u0, int v0, int u1, int v1, int top) {
		b.zone(name, label, x(u0), y, z(v0), x(u1), y + top + 2, z(v1), -1, 0, 0);
	}
}
