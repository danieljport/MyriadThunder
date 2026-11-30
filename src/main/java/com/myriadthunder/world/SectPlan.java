package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.axis;
import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * The plan of a sect: a walled compound in the manner of a feudal Chinese palace, on one axis from the gate in
 * the south to the back mountains in the north. Every sect has the same parts in the same order; the tiles, timber
 * and walls are its own.
 *
 * South to north: the sect gate; the outer courtyard (examiner, mission pavilion, meditation field, library,
 * arena, trial pagoda, herb gardens, beast pens, outer dormitories); the inner gate and inner courtyard (inner
 * rooms, alchemy pavilion, forging hall); the grand meeting hall between the ancestral shrine and the vault; the
 * core courtyard over the spirit vein, with the cultivation rooms at its heart, between the elder peaks; the
 * sect leader's courtyard; and behind the north wall the back mountains, with the seclusion caves, the sword
 * cemetery, the punishment cliff and the sealed abyss.
 */
public final class SectPlan {
	private SectPlan() {}

	/** Local z of the vein's heart: the middle of the core courtyard. */
	public static final int HEART_Z = -28;
	public static final int FX0 = -96, FZ0 = -176, FX1 = 96, FZ1 = 160;
	/** The walled part, and the way through the sect gate (local). */
	public static final int WX0 = -92, WZ0 = -92, WX1 = 92, WZ1 = 156, GATE_HALF = 4;

	static BlockState terracotta(DyeColor c) { return Blocks.DYED_TERRACOTTA.pick(c).defaultBlockState(); }

	public static Pal pal(String sect) {
		BlockState stone = st(Blocks.STONE_BRICKS), floor = st(Blocks.POLISHED_ANDESITE);
		return switch (sect) {
			case "furnace" -> new Pal(Blocks.RED_NETHER_BRICK_STAIRS, Blocks.RED_NETHER_BRICK_SLAB, Blocks.RED_NETHER_BRICKS, st(Blocks.STRIPPED_MANGROVE_LOG), st(Blocks.SMOOTH_SANDSTONE), stone, floor, st(Blocks.MANGROVE_PLANKS), Blocks.MANGROVE_FENCE, DyeColor.ORANGE);
			case "sword" -> new Pal(Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE, st(Blocks.STRIPPED_SPRUCE_LOG), st(Blocks.CALCITE), stone, floor, st(Blocks.SPRUCE_PLANKS), Blocks.SPRUCE_FENCE, DyeColor.LIGHT_BLUE);
			case "ironmountain" -> new Pal(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICKS, st(Blocks.DARK_OAK_LOG), st(Blocks.STONE_BRICKS), st(Blocks.COBBLED_DEEPSLATE), floor, st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.GRAY);
			case "tigercrane" -> new Pal(Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS, st(Blocks.STRIPPED_ACACIA_LOG), terracotta(DyeColor.WHITE), stone, floor, st(Blocks.ACACIA_PLANKS), Blocks.ACACIA_FENCE, DyeColor.YELLOW);
			case "vajra" -> new Pal(Blocks.CONCRETE_STAIRS.pick(DyeColor.YELLOW), Blocks.CONCRETE_SLAB.pick(DyeColor.YELLOW), Blocks.CONCRETE.pick(DyeColor.YELLOW), st(Blocks.STRIPPED_CRIMSON_STEM), st(Blocks.SMOOTH_QUARTZ), stone, floor, st(Blocks.CRIMSON_PLANKS), Blocks.CRIMSON_FENCE, DyeColor.YELLOW);
			case "cauldron" -> new Pal(Blocks.PRISMARINE_BRICK_STAIRS, Blocks.PRISMARINE_BRICK_SLAB, Blocks.PRISMARINE_BRICKS, st(Blocks.STRIPPED_CHERRY_LOG), st(Blocks.CALCITE), stone, floor, st(Blocks.CHERRY_PLANKS), Blocks.CHERRY_FENCE, DyeColor.CYAN);
			case "bagua" -> new Pal(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.POLISHED_BLACKSTONE_BRICKS, st(Blocks.STRIPPED_BIRCH_LOG), st(Blocks.SMOOTH_QUARTZ), stone, floor, st(Blocks.BIRCH_PLANKS), Blocks.BIRCH_FENCE, DyeColor.BLACK);
			case "evergreen" -> new Pal(Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICKS, st(Blocks.STRIPPED_JUNGLE_LOG), terracotta(DyeColor.WHITE), stone, floor, st(Blocks.JUNGLE_PLANKS), Blocks.JUNGLE_FENCE, DyeColor.GREEN);
			case "starpalace" -> new Pal(Blocks.PURPUR_STAIRS, Blocks.PURPUR_SLAB, Blocks.PURPUR_BLOCK, st(Blocks.STRIPPED_WARPED_STEM), st(Blocks.SMOOTH_QUARTZ), stone, floor, st(Blocks.WARPED_PLANKS), Blocks.WARPED_FENCE, DyeColor.PURPLE);
			default -> new Pal(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, st(Blocks.STRIPPED_DARK_OAK_LOG), terracotta(DyeColor.WHITE), stone, floor, st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.BLUE);
		};
	}

	/** The six elder peaks (local x, z). */
	static final int[][] PEAKS = {{-70, -14}, {70, -14}, {-70, -44}, {70, -44}, {-68, -76}, {68, -76}};

	public static Blueprint build(WorldData.Site site) {
		Data.Sect S = Data.sect(site.sect);
		boolean body = S.body(), hid = S.hidden();
		Pal p = pal(site.sect);
		Blueprint b = new Blueprint(site.x, site.y, site.z - HEART_Z, FX0, FZ0, FX1, FZ1, st(Blocks.GRASS_BLOCK), site.seed);
		BlockState paving = st(Blocks.STONE_BRICKS), path = st(Blocks.POLISHED_ANDESITE), yard = st(Blocks.SMOOTH_STONE);
		int cg = hid ? 3 : 2;                       // the grade of crystal its elders keep
		Block mat = Wares.MAT[hid ? 2 : 1];
		BlockState seat = body ? st(Wares.BATH) : st(mat);

		/* ---- the back mountains first, so everything after is cut into them ---- */
		BlockState grass = st(Blocks.GRASS_BLOCK), rock = st(Blocks.STONE);
		b.mound(-62, -136, 34, 30, 22, grass, rock);
		b.mound(58, -140, 32, 30, 26, grass, rock);
		b.mound(0, -152, 30, 24, 16, grass, rock);
		b.mound(-30, -168, 26, 10, 12, grass, rock);
		b.mound(30, -170, 26, 9, 10, grass, rock);
		for (int[] pk : PEAKS) b.mound(pk[0], pk[1], 20, 14, 12, grass, rock);

		/* ---- walls and gates ---- */
		b.pave(-6, WZ1 + 1, 6, FZ1, path);
		b.wall(WX0, WZ0, WX1, WZ1, 0, 6, p);
		b.wall(WX0, 82, WX1, 82, 0, 5, p);
		b.wall(WX0, 0, WX1, 0, 0, 5, p);
		b.gate(0, WZ1, 0, GATE_HALF - 1, true, p);
		b.gate(0, 82, 0, 2, true, p);
		b.gate(0, 0, 0, 2, true, p);
		b.gate(48, WZ0, 0, 2, true, p);
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = 0; sz < 2; sz++) {
			int x = sx * 92, z = sz == 0 ? WZ0 : WZ1;
			b.fill(x - 1, 0, z - 1, x + 1, 8, z + 1, p.base());
			b.roof(x - 3, z - 3, x + 3, z + 3, 9, p, -1);
			b.set(x - sx * 3, 0, z + (sz == 0 ? 3 : -3), st(Wares.FORMATION));
		}
		b.post("gate", -3, 0, WZ1 + 3);
		b.post("gate", 3, 0, WZ1 + 3);
		b.post("gate", -3, 0, 80);
		b.post("gate", 50, 0, WZ0 + 3);
		b.zone("grounds", S.name(), FX0, -40, FZ0, FX1, 120, FZ1, -1, 0, 0);

		/* ---- the outer courtyard ---- */
		b.zone("outer", "Outer courtyard", WX0 + 1, -20, 83, WX1 - 1, 80, WZ1 + 4, -1, 0, 0);
		b.pave(-4, 83, 4, WZ1 - 1, path);
		b.pave(-30, 122, 30, 126, path);
		for (int z = 88; z <= 150; z += 12) { b.lamp(-6, 0, z, p); b.lamp(6, 0, z, p); }
		// the examiner and the proving ring
		b.pave(12, 130, 28, 146, st(Blocks.SAND));
		for (int x = 12; x <= 28; x++) for (int z = 130; z <= 146; z++) if ((x == 12 || x == 28 || z == 130 || z == 146) && !(x == 12 && Math.abs(z - 138) <= 1)) b.set(x, 0, z, st(p.fence()));
		b.post("examiner", 8, 0, 138);
		b.post("ring", 20, 0, 138);
		b.zone("ring", "Proving ring", 12, 0, 130, 28, 12, 146, -1, 0, 0);
		// the mission pavilion
		b.hall(-30, 130, -12, 142, 0, 5, p, Direction.EAST, 3, false);
		for (int z = 133; z <= 139; z += 3) b.set(-29, 1, z, st(Wares.STATION.get("mission_board")));
		b.set(-27, 1, 131, st(Blocks.BARREL)); b.set(-27, 1, 141, st(Blocks.CHEST));
		b.post("mission", -25, 1, 136);
		b.zone("mission", "Mission pavilion", -30, 0, 130, -12, 12, 142, -1, 0, 0);
		// the meditation field (a training ground, in a body sect)
		b.ground(-22, 90, 22, 118, 1, yard);
		for (int x = -23; x <= 23; x++) for (int z = 89; z <= 119; z++) if (x == -23 || x == 23 || z == 89 || z == 119) { b.ground(x, z, x, z, 0, paving); b.set(x, 0, z, st(Blocks.STONE_BRICK_SLAB)); }
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			int x = (int) Math.round(Math.cos(a) * 5), z = 104 + (int) Math.round(Math.sin(a) * 5);
			b.pave(x, z, x, z, st(Blocks.CHISELED_STONE_BRICKS));
		}
		b.pave(0, 104, 0, 104, st(Blocks.CHISELED_QUARTZ_BLOCK));
		for (int x = -18; x <= 18; x += 4) for (int z = 93; z <= 115; z += 4) {
			if (Math.abs(x) < 8 && Math.abs(z - 104) < 8) continue;
			if (body) { b.set(x, 1, z, st(p.fence())); b.set(x, 2, z, st(p.fence())); b.set(x, 3, z, st(Blocks.TARGET)); }
			else b.set(x, 1, z, st(Wares.MAT[0]));
		}
		b.zone("field", body ? "Training ground" : "Meditation field", -22, 0, 90, 22, 14, 118, 0, body ? 0 : 0.25, body ? 0.25 : 0);
		b.post("field", 0, 1, 110);
		// the library pavilion: one floor to a rank
		b.pagoda(-52, 102, 0, 5, 7, p);
		for (int f = 0; f < 5; f++) {
			int rr = Math.max(2, 7 - f), y = f * 5 + 1;
			for (int x = -52 - rr + 2; x <= -52 + rr - 2; x += 2) { b.set(x, y, 102 - rr + 1, st(Wares.STATION.get("scripture_shelf"))); b.set(x, y + 1, 102 - rr + 1, st(Blocks.BOOKSHELF)); }
			b.set(-52 + rr - 1, y, 102, st(Blocks.LECTERN));
			b.zone("library" + f, "Library pavilion, " + (f == 0 ? "ground" : f == 1 ? "second" : f == 2 ? "third" : f == 3 ? "fourth" : "top") + " floor", -52 - rr, y - 1, 102 - rr, -52 + rr, y + 3, 102 + rr, f == 0 ? 0 : Math.min(Data.RANK_GRAND, f), 0, 0);
		}
		b.post("library", -52, 1, 105);
		// the arena
		b.ground(34, 90, 58, 114, 1, yard);
		for (int x = 34; x <= 58; x++) for (int z = 90; z <= 114; z++) {
			boolean edge = x == 34 || x == 58 || z == 90 || z == 114, corner = (x == 34 || x == 58) && (z == 90 || z == 114);
			if (corner) { b.fill(x, 1, z, x, 4, z, p.pillar()); b.set(x, 5, z, st(Blocks.LANTERN)); }
			else if (edge && (x + z) % 6 == 0) b.set(x, 1, z, st(Blocks.IRON_BARS));
		}
		b.pave(44, 100, 48, 104, st(Blocks.CHISELED_STONE_BRICKS));
		for (int z = 100; z <= 104; z++) { b.ground(33, z, 33, z, 0, paving); b.set(33, 0, z, st(Blocks.STONE_BRICK_SLAB)); }
		b.zone("arena", "Arena", 34, 0, 90, 58, 16, 114, -1, 0, 0);
		b.post("arena", 31, 0, 102);
		b.post("duel", 46, 1, 102);
		// the trial pagoda
		b.pagoda(72, 102, 0, 7, 5, p);
		b.set(72, 1, 100, st(Wares.STATION.get("trial_stele")));
		b.zone("trial", "Trial pagoda", 66, 0, 96, 78, 40, 108, 0, 0, 0);
		b.post("trial", 72, 0, 110);
		// spirit herb gardens, in terraces
		for (int t = 0; t < 3; t++) {
			int z0 = 126 + t * 9;
			b.ground(-76, z0, -36, z0 + 7, 2 - t, st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7));
			for (int x = -76; x <= -36; x++) {
				b.pave(x, z0 + 3, x, z0 + 3, st(Blocks.PODZOL));
				for (int z = z0; z <= z0 + 7; z++) {
					if (z == z0 + 3) { if (x % 8 == 0) { b.ground(x, z, x, z, 1 - t, st(Blocks.DIRT)); b.set(x, 1 - t, z, st(Blocks.WATER)); } continue; }
					Block crop = (z + t) % 3 == 0 ? Blocks.CARROTS : (z + t) % 3 == 1 ? Blocks.WHEAT : Blocks.BEETROOTS;
					if (b.v >= 7) { b.set(x, 2 - t, z, com.myriadthunder.V6Wares.SPIRIT_HERB.defaultBlockState().setValue(com.myriadthunder.block.SpiritHerbBlock.AGE, b.rand.nextInt(4))); continue; }   // 2.4.15: spirit herbs in the beds
					b.set(x, 2 - t, z, crop == Blocks.BEETROOTS ? st(crop) : st(crop).setValue(CropBlock.AGE, 3 + b.rand.nextInt(5)));
				}
			}
		}
		b.zone("herbs", "Spirit herb gardens", -77, -2, 125, -35, 12, 153, 0, 0, 0);
		b.post("herbs", -32, 0, 138);
		// spirit beast pens
		for (int i = 0; i < 3; i++) {
			int x0 = 36 + i * 14;
			for (int x = x0; x <= x0 + 12; x++) for (int z = 128; z <= 150; z++) if ((x == x0 || x == x0 + 12 || z == 128 || z == 150) && !(z == 128 && x == x0 + 6)) { b.set(x, 0, z, st(p.fence())); b.set(x, 1, z, st(p.fence())); }
			b.set(x0 + 6, 0, 128, st(Blocks.SPRUCE_FENCE_GATE));
			b.pave(x0 + 1, 129, x0 + 11, 149, st(Blocks.COARSE_DIRT));
			b.fill(x0 + 2, 0, 146, x0 + 4, 0, 148, st(Blocks.HAY_BLOCK));
			b.set(x0 + 9, 0, 147, st(Blocks.WATER_CAULDRON));
			b.extra(x0 + 6, 0, 138, "beast:" + i);
			if (b.v >= 7) for (int k = 0; k < 7; k++) { int sx = x0 + 4 + b.rand.nextInt(5), sz = 136 + b.rand.nextInt(5); if (sx != x0 + 6 || sz != 138) b.set(sx, 0, sz, st(Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.YELLOW))); }   // a little straw about the beast (2.4.15)
		}
		b.zone("pens", "Spirit beast pens", 35, 0, 127, 78, 12, 151, 0, 0, 0);
		b.post("beastkeeper", 42, 0, 125);
		// outer dormitories: four long houses, five rooms each, five to a room
		for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 2; k++) {
			int ax = side < 0 ? -89 : 81, az = 86 + k * 34;
			Direction door = side < 0 ? Direction.EAST : Direction.WEST;
			b.hall(ax, az, ax + 8, az + 30, 0, 4, p, door, 0, false);
			for (int r = 0; r < 5; r++) {
				int rz = az + r * 6;
				if (r > 0) b.fill(ax + 1, 1, rz, ax + 7, 4, rz, p.wall());
				int dx = side < 0 ? ax + 8 : ax;
				b.set(dx, 1, rz + 3, Blueprint.AIR); b.set(dx, 2, rz + 3, Blueprint.AIR);
				b.door(dx, 1, rz + 3, door);
				int back = side < 0 ? ax + 1 : ax + 7, in = side < 0 ? 1 : -1;
				Direction foot = side < 0 ? Direction.EAST : Direction.WEST;
				b.bed(back, 1, rz + 1, foot, p.accent()); b.bed(back, 1, rz + 3, foot, p.accent()); b.bed(back, 1, rz + 5, foot, p.accent());
				b.bed(back + in * 4, 1, rz + 1, foot, p.accent()); b.bed(back + in * 4, 1, rz + 5, foot, p.accent());
				b.set(back + in * 6, 1, rz + 1, st(Blocks.BARREL));
				b.set(back + in * 3, 4, rz + 3, Blueprint.hanging(Blocks.LANTERN));
				b.post("outer", back + in * 3, 1, rz + 2);
				b.post("outer", back + in * 3, 1, rz + 4);
			}
		}

		/* ---- the inner courtyard ---- */
		b.zone("inner", "Inner courtyard", WX0 + 1, -20, 1, WX1 - 1, 80, 81, 0, 0, 0);
		b.pave(-4, 27, 4, 81, path);
		b.pave(-26, 26, 26, 30, path);
		// a garden pond in the middle
		for (int x = -14; x <= 14; x++) for (int z = 48; z <= 70; z++) {
			double f = (x / 14.0) * (x / 14.0) + ((z - 59) / 11.0) * ((z - 59) / 11.0);
			if (Math.abs(x) <= 4) continue;
			if (f < 0.75) { b.ground(x, z, x, z, -1, st(Blocks.CLAY)); b.set(x, -1, z, st(Blocks.WATER)); if (b.rand.nextInt(9) == 0) b.set(x, 0, z, st(Blocks.LILY_PAD)); }
			else if (f < 1) b.pave(x, z, x, z, st(Blocks.MOSSY_COBBLESTONE));
		}
		b.tree(-18, 0, 46, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
		b.tree(18, 0, 72, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
		b.tree(18, 0, 46, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		// inner rooms: one disciple to a room, five by five, with a mat
		for (int side = -1; side <= 1; side += 2) {
			int ax = side < 0 ? -44 : 14;
			b.hall(ax, 32, ax + 30, 38, 0, 4, p, Direction.SOUTH, 0, false);
			for (int r = 0; r < 5; r++) {
				int rx = ax + r * 6;
				if (r > 0) b.fill(rx, 1, 33, rx, 4, 37, p.wall());
				b.set(rx + 3, 1, 38, Blueprint.AIR); b.set(rx + 3, 2, 38, Blueprint.AIR);
				b.door(rx + 3, 1, 38, Direction.SOUTH);
				b.bed(rx + 1, 1, 33, Direction.SOUTH, p.accent());
				b.set(rx + 4, 1, 34, seat);
				b.set(rx + 5, 1, 33, st(Wares.CRYSTAL[hid ? 1 : 0]));
				b.set(rx + 5, 1, 37, st(Blocks.BARREL));
				b.post("inner", rx + 3, 1, 36);
			}
		}
		b.zone("innerrooms", "Inner disciples' rooms", -44, 0, 32, 44, 10, 38, Data.RANK_INNER, 0.1, 0);
		// the alchemy pavilion
		b.hall(44, 52, 68, 68, 0, 6, p, Direction.WEST, 3, false);
		for (int z = 55; z <= 65; z += 5) { b.set(64, 1, z, st(ModContent.PILL_FURNACE)); b.set(66, 1, z, st(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true)); }
		for (int x = 48; x <= 60; x += 4) { b.set(x, 1, 53, st(Blocks.BARREL)); b.set(x, 1, 67, st(Blocks.COMPOSTER)); b.set(x + 1, 1, 53, st(Blocks.POTTED_AZURE_BLUET)); }
		b.post("alchemy", 58, 1, 60);
		b.zone("alchemy", "Alchemy pavilion", 44, 0, 52, 68, 14, 68, 0, 0, 0);
		// the forging hall: sunk into the ground beside a channel of lava
		b.ground(70, 30, 88, 46, -4, st(Blocks.POLISHED_BLACKSTONE));
		for (int i = 0; i < 4; i++) b.ground(66 + i, 37, 66 + i, 39, -1 - i, paving);
		for (int z = 31; z <= 45; z++) { b.ground(87, z, 87, z, -5, st(Blocks.BLACKSTONE)); b.set(87, -5, z, st(Blocks.LAVA)); b.set(86, -4, z, st(Blocks.IRON_BARS)); }
		for (int x = 70; x <= 88; x += 6) for (int z = 30; z <= 46; z += 8) b.fill(x, -4, z, x, 3, z, p.pillar());
		b.roof(68, 28, 90, 48, 4, p, -1);
		b.set(78, -4, 34, st(Wares.STATION.get("spirit_forge")));
		b.set(80, -4, 34, st(Blocks.ANVIL)); b.set(82, -4, 34, st(Blocks.BLAST_FURNACE)); b.set(78, -4, 42, st(Blocks.SMITHING_TABLE)); b.set(80, -4, 42, st(Blocks.GRINDSTONE)); b.set(82, -4, 42, st(Blocks.WATER_CAULDRON));
		b.post("forge", 76, -4, 38);
		b.zone("forge", "Forging hall", 66, -6, 28, 90, 10, 48, 0, 0, 0);

		/* ---- the grand meeting hall, between the shrine and the vault ---- */
		b.hall(-16, 4, 16, 24, 0, 8, p, Direction.SOUTH, 3, true);
		for (int x = -11; x <= 11; x += 22) for (int z = 8; z <= 20; z += 4) b.fill(x, 1, z, x, 8, z, p.pillar());
		b.fill(-3, 1, 5, 3, 1, 8, st(Blocks.SMOOTH_QUARTZ));
		b.fill(-1, 2, 5, 1, 2, 6, st(Blocks.SMOOTH_QUARTZ));
		b.set(0, 3, 5, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
		b.set(-1, 3, 5, st(Blocks.GOLD_BLOCK)); b.set(1, 3, 5, st(Blocks.GOLD_BLOCK));
		b.set(0, 2, 7, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
		for (int z = 9; z <= 23; z++) b.set(0, 1, z, Blocks.CARPET.pick(p.accent()).defaultBlockState());
		for (int z = 10; z <= 20; z += 5) for (int x = -6; x <= 6; x += 12) b.set(x, 1, z, st(mat));
		b.post("leader", 0, 2, 8);
		b.post("hall", 4, 1, 12);
		b.zone("hall", "Grand meeting hall", -16, 0, 4, 16, 20, 24, 0, 0, 0);
		// the ancestral shrine: soul plaques and life lamps
		b.hall(-40, 8, -28, 22, 0, 5, p, Direction.EAST, 1, false);
		for (int z = 10; z <= 20; z += 2) {
			b.set(-39, 1, z, st(Blocks.POLISHED_DEEPSLATE)); b.set(-39, 2, z, st(Wares.STATION.get("ancestral_tablet")));
			b.set(-38, 1, z, st(Blocks.SOUL_LANTERN));
		}
		b.set(-35, 1, 15, st(Wares.MAT[0]));
		for (int x = -37; x <= -31; x += 3) b.set(x, 5, 15, Blueprint.hanging(Blocks.SOUL_LANTERN));
		b.post("shrine", -32, 1, 12);
		b.zone("shrine", "Ancestral shrine", -40, 0, 8, -28, 12, 22, 0, 0, 0);
		// the vault: stone, bars and one door
		Pal strong = new Pal(p.rs(), p.rslab(), p.rfull(), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), Blocks.IRON_BARS, p.accent());
		b.hall(28, 8, 40, 22, 0, 5, strong, Direction.WEST, 1, false);
		b.set(38, 1, 15, st(Wares.STATION.get("sect_vault")));
		for (int z = 10; z <= 20; z += 5) { b.set(39, 1, z, st(Blocks.GOLD_BLOCK)); b.set(39, 2, z, st(Wares.CRYSTAL[cg])); }
		b.post("vault", 26, 0, 15);
		b.zone("vault", "Sect vault", 28, 0, 8, 40, 12, 22, 0, 0, 0);

		/* ---- the core courtyard, over the vein ---- */
		b.zone("core", "Core courtyard", WX0 + 1, -20, WZ0 + 1, WX1 - 1, 80, -1, Data.RANK_CORE, body ? 0 : 0.3, body ? 0.3 : 0);
		b.pave(-4, -20, 4, -1, path);
		b.pave(-44, -60, 44, -58, path);
		// the cultivation rooms at the heart: four closed chambers on the vein itself
		Pal fort = new Pal(p.rs(), p.rslab(), p.rfull(), p.pillar(), st(Blocks.STONE_BRICKS), p.base(), p.floor(), p.beam(), Blocks.IRON_BARS, p.accent());
		int hz = HEART_Z;
		b.hall(-7, hz - 7, 7, hz + 7, 0, 5, fort, Direction.SOUTH, 0, false);
		b.fill(0, 1, hz - 6, 0, 5, hz + 6, st(Blocks.STONE_BRICKS));
		b.fill(-6, 1, hz, 6, 5, hz, st(Blocks.STONE_BRICKS));
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
			int rx = sx * 4, rz = hz + sz * 4, wz = hz + sz * 7;
			b.set(rx, 1, wz, Blueprint.AIR); b.set(rx, 2, wz, Blueprint.AIR);
			b.set(rx, 1, wz, Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, sz < 0 ? Direction.SOUTH : Direction.NORTH).setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true));
			b.set(rx, 2, wz, Blocks.IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, sz < 0 ? Direction.SOUTH : Direction.NORTH).setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true).setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
			b.fill(rx - 1, 0, rz - 1, rx + 1, 0, rz + 1, st(body ? Blocks.MAGMA_BLOCK : Wares.VEIN[Math.max(0, site.grade)]));
			b.set(rx, 0, rz, st(body ? Blocks.POLISHED_BASALT : Blocks.CHISELED_QUARTZ_BLOCK));
			b.set(rx, 1, rz, body ? st(Wares.BATH) : st(Wares.MAT[2]));
			b.set(rx + sx * 2, 1, rz + sz * 2, st(Wares.CRYSTAL[Math.min(5, cg + 1)]));
			b.set(rx - sx * 2, 1, rz + sz * 2, st(Wares.CRYSTAL[cg]));
			b.set(rx, 5, rz, Blueprint.hanging(Blocks.SOUL_LANTERN));
		}
		b.set(0, 0, hz - 9, st(Wares.FORMATION));
		if (b.v >= 7) { b.set(0, 1, hz - 9, st(com.myriadthunder.V6Wares.VEIN_HEART)); b.post("vein_heart", 0, 1, hz - 9); }   // the vein's heart (2.4.15)
		b.zone("veinrooms", body ? "Tempering hall" : "Spirit vein cultivation rooms", -7, -1, hz - 7, 7, 8, hz + 7, Data.RANK_CORE, body ? 0 : 0.8, body ? 0.8 : 0);
		// small courtyards for the core disciples, and spares
		int n = 0;
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = 0; sz < 2; sz++) {
			int cx = sx * 30, cz = sz == 0 ? -12 : -46;
			Pal low = p;
			b.wall(cx - 7, cz - 7, cx + 7, cz + 7, 0, 3, low);
			b.air(cx - sx * 7, 0, cz - 1, cx - sx * 7, 5, cz + 1);
			b.pave(cx - 6, cz - 6, cx + 6, cz + 6, yard);
			b.hall(cx - 3, cz - 5, cx + 3, cz + 1, 0, 4, p, Direction.SOUTH, 1, false);
			b.bed(cx - 2, 1, cz - 4, Direction.SOUTH, p.accent());
			b.set(cx + 1, 1, cz - 3, seat);
			b.set(cx + 2, 1, cz - 4, st(Wares.CRYSTAL[cg - 1])); b.set(cx + 2, 1, cz, st(Wares.CRYSTAL[cg - 1]));
			b.set(cx - 2, 1, cz, st(Blocks.CHEST));
			b.tree(cx + 4, 0, cz + 4, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
			b.set(cx - 4, 0, cz + 4, st(mat));
			b.post("core", cx, 0, cz + 4);
			b.zone("coreyard" + n, n < (hid ? 2 : 1) ? "A core disciple's courtyard" : "A spare courtyard", cx - 7, 0, cz - 7, cx + 7, 10, cz + 7, Data.RANK_CORE, 0.2, 0);
			n++;
		}
		// the elder peaks: a summit each, with a palace, a garden and mats for their disciples
		for (int i = 0; i < PEAKS.length; i++) {
			int cx = PEAKS[i][0], cz = PEAKS[i][1], sx = cx < 0 ? 1 : -1, h = 12;
			b.ground(cx - 8, cz - 7, cx + 8, cz + 7, h, yard);
			for (int k = 1; k <= 11; k++) b.ground(cx + sx * (8 + k), cz - 1, cx + sx * (8 + k), cz + 1, h - k, paving);
			b.hall(cx - 5 + sx, cz - 5, cx + 3 + sx, cz + 3, h, 5, p, sx > 0 ? Direction.EAST : Direction.WEST, 1, false);
			b.bed(cx + sx - 4, h + 1, cz - 4, Direction.SOUTH, p.accent());
			b.set(cx + sx, h + 1, cz - 1, st(Wares.MAT[2]));
			b.set(cx + sx - 2, h + 1, cz + 1, seat); b.set(cx + sx + 2, h + 1, cz + 1, seat);
			for (int k = 0; k < (hid ? 4 : 2); k++) b.set(cx + sx - 4 + k * 2, h + 1, cz + 2, st(Wares.CRYSTAL[cg]));
			b.set(cx + sx + 2, h + 1, cz - 4, st(Blocks.CHEST));
			b.tree(cx - sx * 6, h, cz + 5, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 5);
			b.set(cx - sx * 6, h, cz - 5, st(Wares.FORMATION));
			b.set(cx + sx * 7, h, cz + 5, st(Blocks.PEONY)); b.set(cx + sx * 7, h, cz - 5, st(Blocks.AZALEA));
			b.lamp(cx + sx * 7, h, cz - 2, p); b.lamp(cx + sx * 7, h, cz + 2, p);
			b.post("elder", cx + sx * 6, h, cz);
			b.zone("peak" + i, "Elder peak", cx - 9, h - 1, cz - 8, cx + 9, h + 16, cz + 8, Data.RANK_ELDER, 0.4, 0);
		}
		// grand elders' pavilions beside the leader's courtyard
		for (int sx = -1; sx <= 1; sx += 2) {
			int cx = sx * 34;
			b.hall(cx - 6, -82, cx + 6, -72, 0, 5, p, Direction.SOUTH, 1, false);
			b.bed(cx - 5, 1, -81, Direction.SOUTH, p.accent());
			b.set(cx, 1, -78, st(Wares.MAT[2])); b.set(cx - 3, 1, -75, seat); b.set(cx + 3, 1, -75, seat);
			for (int k = 0; k < 4; k++) b.set(cx - 3 + k * 2, 1, -81, st(Wares.CRYSTAL[cg]));
			b.post("grand", cx, 0, -68);
			b.zone("grand" + (sx < 0 ? 0 : 1), "A grand elder's pavilion", cx - 6, 0, -82, cx + 6, 12, -72, Data.RANK_GRAND, 0.5, 0);
		}
		// the sect leader's courtyard
		b.wall(-18, -90, 18, -62, 0, 4, p);
		b.gate(0, -62, 0, 1, true, p);
		b.pave(-17, -89, 17, -63, yard);
		b.hall(-9, -88, 9, -78, 0, 6, p, Direction.SOUTH, 3, true);
		b.bed(-8, 1, -87, Direction.SOUTH, DyeColor.RED);
		b.set(0, 1, -85, st(Wares.MAT[2]));
		for (int x = -6; x <= 6; x += 4) b.set(x, 1, -87, st(Wares.CRYSTAL[Math.min(5, cg + 1)]));
		b.set(7, 1, -86, st(Blocks.CHEST)); b.extra(7, 1, -86, "chest:leader");
		for (int x = -14; x <= 14; x += 28) { b.tree(x, 0, -68, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5); b.set(x, 0, -74, st(Wares.MAT[2])); }
		b.zone("leader", "Sect leader's courtyard", -18, 0, -90, 18, 16, -62, Data.RANK_GRAND, 0.6, 0);
		b.post("leaderhome", 0, 0, -70);

		/* ---- the back mountains ---- */
		b.zone("back", "The back mountains", FX0, -30, FZ0, FX1, 90, WZ0 - 1, Data.RANK_CORE, 0.2, 0);
		b.ground(-26, -126, 26, -94, 0, st(Blocks.COARSE_DIRT));
		b.pave(44, -100, 52, -93, path);
		// seclusion caves, cut into the mountain
		for (int k = -1; k <= 1; k++) {
			int cx = k * 12;
			b.air(cx, 0, -131, cx, 2, -127);
			b.air(cx - 2, 0, -137, cx + 2, 3, -132);
			b.fill(cx - 2, -1, -137, cx + 2, -1, -132, st(Blocks.SMOOTH_BASALT));
			b.set(cx, 0, -135, st(Wares.MAT[2]));
			b.set(cx - 2, 0, -137, st(Wares.CRYSTAL[Math.min(5, cg + 1)])); b.set(cx + 2, 0, -137, st(Wares.CRYSTAL[Math.min(5, cg + 1)]));
			b.set(cx - 2, 0, -132, st(Blocks.SOUL_LANTERN));
			b.set(cx, 0, -126, st(Blocks.MOSSY_COBBLESTONE_WALL)); b.set(cx + 1, 0, -126, st(Blocks.SOUL_LANTERN));
			b.zone("seclusion" + (k + 1), "Seclusion cave", cx - 3, -1, -138, cx + 3, 4, -127, Data.RANK_ELDER, 0.9, 0);
			b.post("ancestor", cx, 0, -134);
		}
		// the sword cemetery
		b.pave(-24, -122, -4, -98, st(Blocks.GRAVEL));
		for (int i = 0; i < 26; i++) {
			int x = -23 + b.rand.nextInt(19), z = -121 + b.rand.nextInt(23);
			if (i < 5) { b.set(x, 0, z, st(Blocks.COBBLED_DEEPSLATE)); b.set(x, 1, z, st(Wares.STATION.get("sword_grave"))); }
			else if (i % 3 == 0) { b.set(x, 0, z, st(Blocks.MOSSY_COBBLESTONE_WALL)); }
			else { b.set(x, 0, z, st(Blocks.END_ROD)); if (i % 2 == 0) b.set(x, 1, z, st(Blocks.END_ROD)); }
		}
		b.zone("cemetery", "The sword cemetery", -24, -1, -122, -4, 12, -98, Data.RANK_CORE, 0, 0);
		// the sealed abyss
		b.ground(8, -118, 22, -104, 0, st(Blocks.BLACKSTONE));
		for (int x = 10; x <= 20; x++) for (int z = -116; z <= -106; z++) {
			int depth = 14 - Math.max(Math.abs(x - 15), Math.abs(z + 111)) / 2;
			b.ground(x, z, x, z, -depth, st(Blocks.OBSIDIAN));
		}
		for (int x = 9; x <= 21; x++) for (int k = 0; k < 3; k++) b.set(x, -1 - k * 4, -111 + (k - 1) * 3, axis(Blocks.IRON_CHAIN, Direction.Axis.X));
		for (int z = -117; z <= -105; z++) b.set(15, -3, z, axis(Blocks.IRON_CHAIN, Direction.Axis.Z));
		b.set(15, -14, -111, st(Wares.STATION.get("seal_stone")));
		for (int i = 0; i < 4; i++) b.set(15 + (i % 2 == 0 ? -2 : 2), -14, -111 + (i < 2 ? -2 : 2), st(Blocks.SOUL_LANTERN));
		for (int k = 0; k < 13; k++) { b.ground(9, -117 + k, 9, -117 + k, -1 - k, st(Blocks.BLACKSTONE)); }
		b.ground(10, -105, 14, -105, -14, st(Blocks.OBSIDIAN));
		b.ground(9, -105, 9, -105, -14, st(Blocks.OBSIDIAN));
		b.zone("abyss", "The sealed abyss", 8, -16, -118, 22, 10, -104, Data.RANK_GRAND, 0, 0);
		b.post("abyss", 15, -14, -109);
		// the punishment cliff
		b.ground(50, -148, 66, -134, 26, st(Blocks.STONE));
		b.ground(44, -176, 72, -149, 1, st(Blocks.GRAVEL));
		for (int k = 1; k <= 25; k++) b.ground(57, -134 + k, 59, -134 + k, 26 - k, st(Blocks.COBBLESTONE));
		for (int x = 52; x <= 64; x += 4) { b.fill(x, 26, -146, x, 28, -146, st(Blocks.POLISHED_DEEPSLATE)); b.set(x, 29, -146, st(Blocks.IRON_CHAIN)); b.set(x + 1, 28, -146, axis(Blocks.IRON_CHAIN, Direction.Axis.X)); }
		b.zone("cliff", "The punishment cliff", 50, 25, -148, 66, 40, -134, Data.RANK_CORE, 0, 0);
		b.post("cliff", 58, 26, -141);

		/* ---- where the outer disciples spend the day ---- */
		int[][] spots = {{-14, 96, 28, 20}, {-40, 114, 30, 8}, {8, 124, 24, 4}, {30, 116, 30, 8}, {-70, 112, 12, 10}, {62, 116, 16, 8}};
		for (int i = 0; i < 60; i++) {
			int[] s = spots[i % spots.length];
			for (int tries = 0; tries < 12; tries++) {
				int x = s[0] + b.rand.nextInt(s[2]), z = s[1] + b.rand.nextInt(s[3]);
				int g = b.gh(x, z);
				if (b.get(x, g, z) == null && b.get(x, g + 1, z) == null) { b.post("outer", x, g, z); break; }
			}
		}
		return b.finish();
	}
}
