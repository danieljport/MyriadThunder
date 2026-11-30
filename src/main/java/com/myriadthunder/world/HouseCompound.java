package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Families;
import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * 2.5.1.3 (plan generation 18, the families design's tier table): an established house's own compound, 56 by 56, in its town.
 *
 * One layout for every house, drawn in a frame turned so that its gate faces the street (local u across, v from the back
 * wall at 0 to the gate wall at 55): an outer wall with a gatehouse, the house's banners and a hook for its sign over the
 * gate; a spirit screen; a court with a well and two trees; the house's grand hall, where the head sits; an ancestral hall
 * at the back with the altar and the beds of the head and the house's own people; two wings of beds for the kin; a kitchen
 * and a store. There are exactly as many beds and posts as the data's household (members_target, ten to sixteen). In the
 * front court each house has one feature of its own, from its lore. Nothing here draws at random.
 */
final class HouseCompound {
	private HouseCompound() {}

	/** The last cell across and along (the compound is 56 by 56). */
	static final int S = 55;
	/** The most beds a wing holds, so a household of more than 4 + 2 * WING is clamped. */
	static final int WING = 6;

	/** The corner a frame turned q quarter turns starts from, so that the gate (local v = 55) faces q: 0 south, 1 west, 2 north, 3 east. */
	static int[] origin(int x0, int z0, int x1, int z1, int q) {
		return switch (Math.floorMod(q, 4)) { case 1 -> new int[]{x1, z0}; case 2 -> new int[]{x1, z1}; case 3 -> new int[]{x0, z1}; default -> new int[]{x0, z0}; };
	}

	/** A local cell (u, v) of the compound on rect {x0, z0, x1, z1} turned q: {x, z} in the plan. */
	static int[] at(int[] rect, int q, int u, int v) {
		int[] o = origin(rect[0], rect[1], rect[2], rect[3], q);
		return switch (Math.floorMod(q, 4)) {
			case 1 -> new int[]{o[0] - v, o[1] + u};
			case 2 -> new int[]{o[0] - u, o[1] - v};
			case 3 -> new int[]{o[0] + v, o[1] - u};
			default -> new int[]{o[0] + u, o[1] + v};
		};
	}

	/** A local rectangle as the plan's {x0, z0, x1, z1}. */
	static int[] rect(int[] rect, int q, int u0, int v0, int u1, int v1) {
		int[] a = at(rect, q, u0, v0), c = at(rect, q, u1, v1);
		return new int[]{Math.min(a[0], c[0]), Math.min(a[1], c[1]), Math.max(a[0], c[0]), Math.max(a[1], c[1])};
	}

	/** How many beds and posts the house has: its household, at most four in the ancestral hall and WING in each wing. */
	static int people(String seat) {
		Families.House h = Families.houseOf(seat);
		int n = h == null ? 10 : h.members_target;
		if (n > 4 + 2 * WING) { MyriadThunder.LOGGER.warn("The household of {} ({}) is more than a compound holds; it keeps {} beds", seat, n, 4 + 2 * WING); n = 4 + 2 * WING; }
		return Math.max(4, n);
	}

	/**
	 * Draw the compound. y: the court's height (first air); p: the house's look (accent = its dye); outer: the outer wall's look;
	 * roofs: the roof style its halls take; fam: its family zone; label: the name over its gate.
	 */
	static void draw(Blueprint b, int x0, int z0, int x1, int z1, int q, int y, Pal p, Pal outer, BlueprintRoofs.Style roofs, String seat, int fam, DyeColor dye, String label) {
		int[] o = origin(x0, z0, x1, z1, q);
		Frame f = Frame.of(b, Palette.of(p)).at(o[0], y, o[1]).turned(q);
		int[] box = {x0, z0, x1, z1};
		Families.House hs = Families.houseOf(seat);
		String house = hs == null ? "" : hs.id;
		int n = people(seat);
		BlueprintRoofs.with(b, roofs, () -> {
			ground(f);
			int[] w = rect(box, q, 0, 0, S, S);
			b.wall(w[0], w[1], w[2], w[3], y, house.equals("hu") ? 6 : 5, outer);
			gate(b, f, y, house, dye, seat);
			if (!house.equals("bao")) screen(b, f, box, q, y, p, house, dye);
			halls(b, f, house);
			mainHall(f, dye, house);
			rearHall(f, dye, house);
			wings(f, n);
			kitchenAndStore(f);
			court(b, f, y);
			feature(b, f, y, p, roofs, house);
			posts(f, fam, n);
			f.zone("family" + fam, label, 0, 0, 0, S, 24, S, -1, 0.1, 0);
			BlueprintLight.fill(f, 0, 0, 0, S, 14, S, BlueprintLight.Mode.LANTERNS);
		});
	}

	/* ------------------------------------------------------------------ the shared layout */

	static void ground(Frame f) {
		for (int u = 1; u < S; u++) for (int v = 1; v < S; v++) f.retop(u, v, st((u + v) % 8 == 0 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE));
		BlockState way = st(Blocks.POLISHED_ANDESITE);
		for (int u = 25; u <= 29; u++) for (int v = 33; v < S; v++) f.retop(u, v, way);
		for (int u = 26; u <= 28; u++) for (int v = 12; v <= 22; v++) f.retop(u, v, way);
	}

	static int half(String house) { return house.equals("bao") ? 4 : 3; }

	/** The gatehouse in the front wall, the house's banners either side of the way, and a hook for its sign over it. The Ding keep theirs shut. */
	static void gate(Blueprint b, Frame f, int y, String house, DyeColor dye, String seat) {
		int h = half(house);
		f.gate(27, S - 1, 0, h, true);
		if (house.equals("ding")) {
			// "keep the house clean and wait": the gate stays shut but for a wicket, with no banner and no sign
			f.fill(24, 0, S - 1, 30, 5, S - 1, st(Blocks.SPRUCE_PLANKS));
			b.door(f.bx(27, S - 1), y, f.bz(27, S - 1), f.dir(Direction.SOUTH));
			return;
		}
		BlockState flag = Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH);
		f.set(27 - (h + 1), 3, S + 1, flag);
		f.set(27 + (h + 1), 3, S + 1, flag);
		f.extra(27, 6, S + 1, "sign:" + seat);
	}

	/** The spirit screen inside the gate, with the house's banner on it. */
	static void screen(Blueprint b, Frame f, int[] box, int q, int y, Pal p, String house, DyeColor dye) {
		int[] w = rect(box, q, 23, 49, 31, 49);
		b.wall(w[0], w[1], w[2], w[3], y, 3, p);
		if (!house.equals("ding")) f.set(27, 2, 50, Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH));
	}

	/** The six halls (every door side odd, so each door stands in its middle). The Ding's have no windows. */
	static void halls(Blueprint b, Frame f, String house) {
		BlueprintStyle.Look was = b.look;
		if (house.equals("ding")) b.look = new BlueprintStyle.Look(BlueprintStyle.Roof.CURVED, false, false, 1, false);
		try {
			f.hall(8, 24, 46, 32, 0, 7, Direction.SOUTH, 3, true);     // the house's hall
			f.hall(15, 3, 39, 11, 0, 5, Direction.SOUTH, 1, false);    // the ancestral hall
			f.hall(3, 3, 9, 17, 0, 4, Direction.EAST, 1, false);       // the west wing
			f.hall(46, 3, 52, 17, 0, 4, Direction.WEST, 1, false);     // the east wing
			f.hall(3, 38, 11, 46, 0, 5, Direction.EAST, 1, false);     // the kitchen
			f.hall(44, 38, 52, 46, 0, 5, Direction.WEST, 1, false);    // the store
		} finally { b.look = was; }
	}

	/** The house's hall: a dais and the head's chair, the house's banner behind it, and two long tables where the house eats. */
	static void mainHall(Frame f, DyeColor dye, String house) {
		f.fill(25, 1, 25, 29, 1, 26, f.pal.pal().base());
		f.set(27, 2, 25, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
		f.set(27, 5, 25, Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH));
		for (int u = 15; u <= 23; u++) f.set(u, 1, 28, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		for (int u = 31; u <= 39; u++) f.set(u, 1, 28, Blueprint.slabTop(Blocks.SPRUCE_SLAB));
		for (int u : new int[]{15, 17, 19, 21, 23, 31, 33, 35, 37, 39}) {
			f.set(u, 1, 27, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
			f.set(u, 1, 29, stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
		}
		for (int u : new int[]{18, 27, 36}) f.set(u, 7, 28, Blueprint.hanging(Blocks.LANTERN));
	}

	/** The ancestral hall: the altar, four beds (the head's and the house's own people's), the family chest. */
	static void rearHall(Frame f, DyeColor dye, String house) {
		for (int u : new int[]{17, 20, 23, 31}) f.bed(u, 1, 4, Direction.SOUTH);
		f.fill(26, 1, 4, 28, 1, 4, st(Blocks.CHISELED_STONE_BRICKS));
		f.set(27, 2, 4, st(Wares.CRYSTAL[1]));
		f.set(26, 2, 4, Furnish.candles(3, true));
		f.set(28, 2, 4, Furnish.candles(3, true));
		f.set(27, 4, 4, Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH));
		f.set(35, 1, 4, Furnish.facing(Blocks.CHEST, Direction.SOUTH));
		f.extra(35, 1, 4, "chest:family");
		f.set(37, 1, 4, st(Wares.CRYSTAL[0]));
		f.set(33, 1, 8, st(Wares.MAT[1]));
		f.set(36, 1, 8, st(Wares.MAT[0]));
		f.set(27, 5, 7, Blueprint.hanging(Blocks.LANTERN));
		if (house.equals("ding")) {
			// the bed kept made for the one who went away, and a lantern left burning by it
			f.bed(33, 1, 4, Direction.SOUTH);
			f.set(34, 1, 5, st(Blocks.LANTERN));
		}
	}

	/** The kin's beds: four in the ancestral hall, the rest shared between the wings, west first. */
	static void wings(Frame f, int n) {
		int kin = n - 4, west = Math.min(WING, (kin + 1) / 2), east = Math.min(WING, kin - west);
		for (int i = 0; i < west; i++) f.bed(4, 1, 4 + 2 * i, Direction.EAST);
		for (int i = 0; i < east; i++) f.bed(51, 1, 4 + 2 * i, Direction.WEST);
		f.set(6, 4, 10, Blueprint.hanging(Blocks.LANTERN));
		f.set(49, 4, 10, Blueprint.hanging(Blocks.LANTERN));
	}

	static void kitchenAndStore(Frame f) {
		f.set(4, 1, 40, Furnish.facing(Blocks.SMOKER, Direction.EAST));
		f.set(4, 1, 41, Furnish.facing(Blocks.FURNACE, Direction.EAST));
		f.set(4, 1, 43, st(Blocks.WATER_CAULDRON));
		f.set(4, 1, 44, st(Blocks.BARREL));
		f.set(7, 5, 42, Blueprint.hanging(Blocks.LANTERN));
		for (int v : new int[]{40, 41, 43, 44}) f.set(51, 1, v, st(Blocks.BARREL));
		f.set(49, 1, 45, st(Blocks.HAY_BLOCK));
		f.set(50, 1, 45, st(Blocks.HAY_BLOCK));
	}

	/** The back court's well and trees, and lamps along the ways. */
	static void court(Blueprint b, Frame f, int y) {
		int wx = f.bx(27, 17), wz = f.bz(27, 17);
		b.ground(wx, wz, wx, wz, y - 1, st(Blocks.STONE_BRICKS));
		f.fill(26, 0, 16, 28, 0, 18, st(Blocks.STONE_BRICKS));
		f.air(27, 0, 17, 27, 0, 17);
		f.set(27, -1, 17, st(Blocks.WATER));
		for (int su = -1; su <= 1; su += 2) for (int sv = -1; sv <= 1; sv += 2) f.fill(27 + su, 1, 17 + sv, 27 + su, 2, 17 + sv, st(Blocks.SPRUCE_FENCE));
		f.fill(26, 3, 16, 28, 3, 18, st(Blocks.SPRUCE_SLAB));
		f.tree(18, 0, 17, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		f.tree(36, 0, 17, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		int[][] lamps = {{14, 50}, {41, 50}, {14, 14}, {41, 14}, {1, 21}, {54, 21}, {1, 35}, {54, 35}};
		for (int[] l : lamps) f.lamp(l[0], 0, l[1]);
	}

	/**
	 * The posts, in the household's order: the head before the dais, the house's own three in the ancestral hall, the kin by
	 * their beds, west and east in turn. Every post stands two or more from a wall, with air round it.
	 */
	static void posts(Frame f, int fam, int n) {
		String role = "family" + fam;
		f.post(role, 27, 1, 28);
		int[][] rear = {{18, 7}, {21, 7}, {24, 7}};
		for (int i = 0; i < Math.min(3, n - 1); i++) f.post(role, rear[i][0], 1, rear[i][1]);
		for (int j = 0; j < n - 4; j++) f.post(role, j % 2 == 0 ? 6 : 49, 1, 5 + 2 * (j / 2));
	}

	/* ------------------------------------------------------------------ one feature for each house */

	/** The front court's feature: left panel u 15..23, right panel u 31..39, v 37..47; the axis between stays free. */
	static void feature(Blueprint b, Frame f, int y, Pal p, BlueprintRoofs.Style roofs, String house) {
		BlockState slab = Blueprint.slabTop(Blocks.SPRUCE_SLAB);
		switch (house) {
			case "hu" -> {
				// the Old Square: a chequered court where they teach the old square courtesies, two benches facing for the bow
				for (int u = 19; u <= 35; u++) for (int v = 37; v <= 47; v++) f.retop(u, v, st((u + v) % 2 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS));
				for (int[] l : new int[][]{{17, 37}, {37, 37}, {17, 47}, {37, 47}}) f.lamp(l[0], 0, l[1]);
				f.set(20, 0, 42, stair(Blocks.SPRUCE_STAIRS, Direction.WEST));
				f.set(34, 0, 42, stair(Blocks.SPRUCE_STAIRS, Direction.EAST));
			}
			case "fu" -> {
				// the dispensary front: six counter windows through the front wall onto the street, and the warranty clerk's desk
				Block[] goods = {Blocks.BREWING_STAND, Blocks.WATER_CAULDRON, Blocks.BARREL, Blocks.BARREL, Blocks.WATER_CAULDRON, Blocks.BREWING_STAND};
				int[] mid = {4, 9, 14, 40, 45, 50};
				for (int i = 0; i < mid.length; i++) {
					int m = mid[i];
					for (int u = m - 1; u <= m + 1; u++) { f.set(u, 1, S, slab); f.set(u, 2, S, Blueprint.AIR); }
					f.set(m - 1, 0, S - 1, slab);
					f.set(m, 0, S - 1, st(goods[i]));
					f.set(m + 1, 0, S - 1, slab);
				}
				for (int u : new int[]{16, 19, 22}) for (int v : new int[]{39, 43, 47}) {
					f.fill(u, 0, v, u, 1, v, st(Blocks.SPRUCE_FENCE));
					f.set(u, 2, v, st(Blocks.DRIED_KELP_BLOCK));
				}
				f.fill(32, 0, 38, 38, 1, 38, st(Blocks.BOOKSHELF));
				f.set(35, 0, 43, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
				f.set(32, 0, 43, st(Blocks.BARREL));
				f.set(38, 0, 43, st(Blocks.BARREL));
			}
			case "du" -> {
				// the nine jars of the brewery's nine stages under a shed, the ninth raised apart; a tasting counter
				for (int[] c : new int[][]{{31, 37}, {39, 37}, {31, 47}, {39, 47}}) f.fill(c[0], 0, c[1], c[0], 3, c[1], p.pillar());
				BlueprintRoofs.roof(f, 30, 36, 40, 48, 4, roofs, -1);
				for (int u : new int[]{33, 35, 37}) for (int v : new int[]{39, 42, 45}) {
					if (u == 37 && v == 45) { f.set(u, 0, v, st(Blocks.CHISELED_STONE_BRICKS)); f.set(u, 1, v, st(Blocks.DECORATED_POT)); }
					else f.set(u, 0, v, st(Blocks.DECORATED_POT));
				}
				for (int u = 16; u <= 22; u++) { f.set(u, 0, 42, slab); f.set(u, 0, 46, st(Blocks.BARREL)); }
				for (int u : new int[]{16, 18, 20, 22}) f.set(u, 0, 41, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
			}
			case "kong" -> {
				// the first-year yard: mats for the first nine breathing exercises, and five desks for First Year's class of five
				for (int u : new int[]{16, 19, 22}) for (int v : new int[]{39, 42, 45}) f.set(u, 0, v, st(Wares.MAT[0]));
				f.set(19, 0, 47, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
				for (int v : new int[]{38, 40, 42, 44, 46}) {
					for (int u = 34; u <= 36; u++) f.set(u, 0, v, slab);
					f.set(35, 0, v + 1, stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
				}
				f.fill(39, 0, 38, 39, 1, 46, st(Blocks.BOOKSHELF));
			}
			case "bao" -> {
				// the stone yard: an arch across the way whose keystone is missing, stone waiting to be cut, the smiths' bench
				f.fill(23, 0, 44, 23, 4, 44, st(Blocks.STONE_BRICKS));
				f.fill(31, 0, 44, 31, 4, 44, st(Blocks.STONE_BRICKS));
				for (int u = 23; u <= 31; u++) if (u != 27) f.set(u, 5, 44, st(Blocks.STONE_BRICKS));
				f.set(24, 4, 44, Blueprint.stairTop(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
				f.set(30, 4, 44, Blueprint.stairTop(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
				f.fill(16, 0, 38, 18, 1, 40, st(Blocks.STONE));
				f.fill(16, 0, 44, 18, 0, 46, st(Blocks.COBBLESTONE));
				f.set(21, 0, 41, st(Blocks.STONECUTTER));
				f.set(34, 0, 42, st(Blocks.SMITHING_TABLE));
				f.set(35, 0, 42, st(Blocks.ANVIL));
			}
			case "rong" -> {
				// the lantern court of the funeral house, one lamp left unlit for the dead who asked not to be lit
				for (int u : new int[]{16, 19, 22, 32, 35, 38}) for (int v : new int[]{38, 41, 44, 47}) {
					if (u == 38 && v == 47) {
						f.set(u, 0, v, p.base());
						f.fill(u, 1, v, u, 2, v, st(p.fence()));
						f.set(u, 3, v, st(Blocks.IRON_CHAIN));
					} else f.lamp(u, 0, v);
				}
			}
			case "sheng" -> {
				// the teahouse's pond and pavilion, and the back door in the back wall
				for (int u = 15; u <= 23; u++) for (int v = 37; v <= 47; v++) {
					double du = (u - 19) / 4.5, dv = (v - 42) / 5.5;
					if (du * du + dv * dv > 1) continue;
					b.ground(f.bx(u, v), f.bz(u, v), f.bx(u, v), f.bz(u, v), y - 1, st(Blocks.CLAY));
					f.set(u, -1, v, st(Blocks.WATER));
					if ((u + 2 * v) % 5 == 0) f.set(u, 0, v, st(Blocks.LILY_PAD));
				}
				f.fill(32, 0, 39, 38, 0, 45, p.floor());
				for (int[] c : new int[][]{{32, 39}, {38, 39}, {32, 45}, {38, 45}}) f.fill(c[0], 1, c[1], c[0], 3, c[1], p.pillar());
				BlueprintRoofs.roof(f, 31, 38, 39, 46, 4, roofs, -1);
				f.set(35, 1, 42, st(Blocks.SPRUCE_FENCE));
				f.set(35, 2, 42, st(Blocks.SPRUCE_PRESSURE_PLATE));
				f.set(34, 1, 42, stair(Blocks.SPRUCE_STAIRS, Direction.WEST));
				f.set(36, 1, 42, stair(Blocks.SPRUCE_STAIRS, Direction.EAST));
				f.set(35, 1, 41, stair(Blocks.SPRUCE_STAIRS, Direction.NORTH));
				f.set(35, 1, 43, stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
				f.air(27, 0, 0, 27, 1, 0);
				b.door(f.bx(27, 0), y, f.bz(27, 0), f.dir(Direction.NORTH));
			}
			case "ding" -> {
				// the shuttered house: its feature is what it lacks (shut gate, no banners, no sign, no windows) and the waiting bed
			}
			case "tan" -> {
				// the print shed, and the star chart of the Dipper with an eighth star the sky does not have
				for (int[] c : new int[][]{{15, 37}, {23, 37}, {15, 47}, {23, 47}}) f.fill(c[0], 0, c[1], c[0], 3, c[1], p.pillar());
				BlueprintRoofs.roof(f, 14, 36, 24, 48, 4, roofs, -1);
				f.fill(16, 0, 37, 22, 1, 37, st(Blocks.BOOKSHELF));
				f.set(17, 0, 41, st(Blocks.CARTOGRAPHY_TABLE));
				f.set(19, 0, 41, st(Blocks.LOOM));
				f.set(21, 0, 41, st(Blocks.LOOM));
				f.set(19, 0, 44, Furnish.facing(Blocks.LECTERN, Direction.SOUTH));
				BlockState sky = Blocks.DYED_TERRACOTTA.pick(DyeColor.BLUE).defaultBlockState();
				for (int u = 31; u <= 39; u++) for (int v = 37; v <= 47; v++) f.retop(u, v, sky);
				for (int[] s : new int[][]{{32, 38}, {34, 39}, {35, 41}, {37, 42}, {39, 42}, {39, 45}, {37, 45}, {33, 45}}) f.retop(s[0], s[1], st(Blocks.SEA_LANTERN));
			}
			case "yin", "yang" -> {
				// the halves of one disc, each house holding its own half; and the plate by the gate that goes between them
				boolean yin = house.equals("yin");
				for (int u = 21; u <= 33; u++) for (int v = 36; v <= 48; v++) {
					int d2 = (u - 27) * (u - 27) + (v - 42) * (v - 42);
					if (d2 <= 25) {
						if (yin && u <= 27) f.retop(u, v, st(Blocks.POLISHED_BLACKSTONE));
						else if (!yin && u >= 27) f.retop(u, v, st(Blocks.CALCITE));
					} else if (d2 <= 36) f.retop(u, v, st(Blocks.STONE_BRICKS));
				}
				if (yin) f.retop(25, 42, st(Blocks.CALCITE)); else f.retop(29, 42, st(Blocks.POLISHED_BLACKSTONE));
				f.set(21, 0, 51, st(Blocks.BARREL));
				f.set(21, 1, 51, st(Blocks.DECORATED_POT));
			}
			default -> {}
		}
	}
}
