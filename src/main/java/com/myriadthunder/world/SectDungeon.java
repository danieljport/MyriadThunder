package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Stories;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Map;

/**
 * The dungeon under a sect (2.4.38, plan generation 12), for the eight sects whose story ends below ground
 * ({@link Stories#DUNGEON}). A hatch in the floor of the grand hall, a ladder shaft down, a corridor, the guard
 * hall ("guards"), a passage and the sanctum ("sanctum"). Drawn last, in the blueprint's own axes, by Fable's rules
 * (handoff 71):
 * <ul>
 * <li>D1, D2: the floor at min(site level - 40, low - 8 - height - 2), never under y 2, where low is the least surveyed
 * height over the rooms and 8 round them; a sect whose land leaves no room for it has no dungeon, and says why.</li>
 * <li>F1, F2: every room, corridor and the shaft is written whole: a shell of one full block on all six faces, then
 * the air inside, whatever stood there (stone, a cave, water, lava, gravel).</li>
 * <li>M1: floors are bottom slabs, and lanterns hang every few blocks, so nothing spawns in the dark.</li>
 * </ul>
 * The plan never reads the world: the depth comes from the survey kept with the site.
 */
public final class SectDungeon {
	private SectDungeon() {}

	public static final int GEN = 12;
	static final int SEA = 63;
	static final int DEPTH = 40, COVER = 16, MIN_FLOOR = 2;   // COVER 16: the survey reads up to 9 over the real least height (Fable 72)
	/* the rooms, along the way from the shaft: a corridor, the guard hall, a passage, the sanctum */
	static final int CORRIDOR = 12, GUARD_HALF = 7, GUARD_H = 7, PASSAGE = 6, SANCTUM_HALF = 10, SANCTUM_H = 9, WAY_H = 4;
	static final int LENGTH = CORRIDOR + 2 * GUARD_HALF + 1 + PASSAGE + 2 * SANCTUM_HALF + 1;

	/** Why a site has no dungeon, for sectcheck. */
	public static final Map<String, String> WHY = new java.util.concurrent.ConcurrentHashMap<>();

	record Look(Block shell, Block slab, Block pillar, Block lamp, Block relic, Block accent) {}

	static final Map<String, Look> LOOKS = Map.of(
		"soul", new Look(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.CHISELED_DEEPSLATE, Blocks.SOUL_LANTERN, Blocks.SOUL_CAMPFIRE, Blocks.CRYING_OBSIDIAN),
		"furnace", new Look(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, Blocks.GILDED_BLACKSTONE, Blocks.LANTERN, Blocks.LAVA_CAULDRON, Blocks.MAGMA_BLOCK),
		"cauldron", new Look(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.CHISELED_STONE_BRICKS, Blocks.LANTERN, Blocks.CAULDRON, Blocks.MOSSY_STONE_BRICKS),
		"bagua", new Look(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_SLAB, Blocks.CHISELED_STONE_BRICKS, Blocks.LANTERN, Blocks.ENCHANTING_TABLE, Blocks.POLISHED_DIORITE),
		"ironmountain", new Look(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_SLAB, Blocks.IRON_BLOCK, Blocks.LANTERN, Blocks.ANVIL, Blocks.CHISELED_DEEPSLATE),
		"frost", new Look(Blocks.PACKED_ICE, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.BLUE_ICE, Blocks.SOUL_LANTERN, Blocks.AMETHYST_CLUSTER, Blocks.QUARTZ_BRICKS),
		"dragon", new Look(Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICK_SLAB, Blocks.DARK_PRISMARINE, Blocks.LANTERN, Blocks.CONDUIT, Blocks.PRISMARINE),
		"taijisword", new Look(Blocks.POLISHED_DEEPSLATE, Blocks.SMOOTH_QUARTZ_SLAB, Blocks.QUARTZ_PILLAR, Blocks.LANTERN, Blocks.LECTERN, Blocks.POLISHED_BLACKSTONE));

	static boolean wanted(WorldData.Site s, Blueprint b) { return b.v >= GEN && s.sect != null && Stories.DUNGEON.contains(s.sect) && LOOKS.containsKey(s.sect); }

	/** Draw the dungeon of a sect, if it has one and its land has room. Returns a line for the audit. */
	static String draw(WorldData.Site s, Blueprint b) {
		if (!wanted(s, b)) return null;
		String why = drawn(s, b);
		if (why != null) { WHY.put(s.id, why); MyriadThunder.LOGGER.info("No dungeon under {}: {}", s.id, why); }
		else WHY.remove(s.id);
		return why == null ? "dungeon drawn" : "no dungeon: " + why;
	}

	private static String drawn(WorldData.Site s, Blueprint b) {
		WorldData.Zone hall = null;
		for (WorldData.Zone z : b.zones) if (z.name.equals("hall")) { hall = z; break; }
		if (hall == null) return "the plan has no grand hall";
		int[] hatch = hatch(b, hall);
		if (hatch == null) return "no clear floor in the grand hall for the hatch";
		int hx = hatch[0], hz = hatch[1], floorY = hall.y0;
		// the way runs towards the middle of the plot first, then the other three ways
		Direction[] order = order(b, hx, hz);
		String last = "no way from the hall stays inside the plot";
		for (Direction d : order) {
			int[] box = box(hx, hz, d);
			if (!inside(b, box)) continue;
			int low = low(s, b, box);
			int f = Math.min(s.y - DEPTH, low - COVER - SANCTUM_H - 2);
			if (f < MIN_FLOOR) { last = "the land under it is too low (floor would be " + f + ")"; continue; }
			if (f > floorY - 12) { last = "the hall stands too low over the rooms"; continue; }
			lay(s, b, LOOKS.get(s.sect), hx, hz, floorY, f, d);
			MyriadThunder.LOGGER.info("The dungeon of {}: hatch at {} {} {}, floor at y {}, running {}", s.id, hx, floorY, hz, f, d.getSerializedName());
			return null;
		}
		return last;
	}

	/** A cell of the hall's floor clear of furniture three high, as near a corner as can be. World x, z. */
	static int[] hatch(Blueprint b, WorldData.Zone h) {
		int best = -1, bx = 0, bz = 0, mx = h.cx(), mz = h.cz();
		for (int x = h.x0 + 3; x <= h.x1 - 3; x++) for (int z = h.z0 + 3; z <= h.z1 - 3; z++) {
			int lx = x - b.ox, lz = z - b.oz, ly = h.y0 - b.oy;
			BlockState fl = b.get(lx, ly, lz);
			if (fl == null || !fl.isSolidRender() ) continue;
			boolean clear = true;
			for (int dy = 1; dy <= 3 && clear; dy++) { BlockState a = b.get(lx, ly + dy, lz); clear = a == null || a.isAir(); }
			// and its four sides clear at the feet, so a player can step off it
			for (Direction d : Direction.Plane.HORIZONTAL) { BlockState a = b.get(lx + d.getStepX(), ly + 1, lz + d.getStepZ()); if (a != null && !a.isAir()) clear = false; }
			if (!clear) continue;
			int score = Math.abs(x - mx) + Math.abs(z - mz);
			if (score > best) { best = score; bx = x; bz = z; }
		}
		return best < 0 ? null : new int[]{bx, bz};
	}

	static Direction[] order(Blueprint b, int hx, int hz) {
		int tx = b.ox - hx, tz = b.oz - hz;
		Direction[] all = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
		java.util.Arrays.sort(all, java.util.Comparator.comparingInt(d -> -(d.getStepX() * tx + d.getStepZ() * tz)));
		return all;
	}

	/** The rooms' extent in world x and z, shell included: {x0, z0, x1, z1}. */
	static int[] box(int hx, int hz, Direction d) {
		int ax = hx, az = hz, cx = hx + d.getStepX() * (LENGTH + 1), cz = hz + d.getStepZ() * (LENGTH + 1);
		int px = Math.abs(d.getStepZ()), pz = Math.abs(d.getStepX()), w = SANCTUM_HALF + 1;
		return new int[]{Math.min(ax, cx) - px * w - 1, Math.min(az, cz) - pz * w - 1, Math.max(ax, cx) + px * w + 1, Math.max(az, cz) + pz * w + 1};
	}

	static boolean inside(Blueprint b, int[] box) {
		return b.in(box[0] - b.ox, box[1] - b.oz) && b.in(box[2] - b.ox, box[3] - b.oz);
	}

	/** D2: the least surveyed height over the rooms and 8 round them, on a grid of 8. Height under the sea's level counts as 16 under it. */
	static int low(WorldData.Site s, Blueprint b, int[] box) {
		int low = Integer.MAX_VALUE;
		for (int x = box[0] - 8; x <= box[2] + 8; x += Math.min(8, Math.max(1, box[2] + 8 - x))) {
			for (int z = box[1] - 8; z <= box[3] + 8; z += Math.min(8, Math.max(1, box[3] + 8 - z))) {
				int h = s.y + (int) Math.floor(BlueprintSect.relief(s, x - s.x, z - s.z));
				if (h <= SEA + 1) h = SEA - 24;            // the survey keeps nothing under the sea's level: assume a lake bed (Fable 72: one bed at 48)
				low = Math.min(low, h);
				if (z == box[3] + 8) break;
			}
			if (x == box[2] + 8) break;
		}
		return low;
	}

	/* ------------------------------------------------------------------ laying it out */

	private static void lay(WorldData.Site s, Blueprint b, Look k, int hx, int hz, int hallY, int f, Direction d) {
		W w = new W(b, hx, hz, d);
		BlockState shell = k.shell.defaultBlockState(), slab = k.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
		BlockState pillar = k.pillar.defaultBlockState(), accent = k.accent.defaultBlockState();
		// rooms as {along0, along1, across half, height}
		int g0 = CORRIDOR + 1, g1 = g0 + 2 * GUARD_HALF, p0 = g1 + 1, p1 = p0 + PASSAGE - 1, s0 = p1 + 1, s1 = s0 + 2 * SANCTUM_HALF;
		int[][] rooms = {{1, CORRIDOR, 1, WAY_H}, {g0, g1, GUARD_HALF, GUARD_H}, {p0, p1, 1, WAY_H}, {s0, s1, SANCTUM_HALF, SANCTUM_H}};
		// 1. every shell, whole (F1): the shaft from its pit to the hall's floor, then the rooms
		for (int y = f - 2; y < hallY; y++) for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) w.set(a, y, c, shell);
		for (int[] r : rooms) for (int a = r[0] - 1; a <= r[1] + 1; a++) for (int c = -r[2] - 1; c <= r[2] + 1; c++) for (int y = f - 1; y <= f + r[3]; y++) w.set(a, y, c, shell);
		// 2. the air (F2: it takes the place of anything, fluid too), with a slab floor (M1)
		for (int[] r : rooms) for (int a = r[0] - (r[0] == 1 ? 1 : 0); a <= r[1]; a++) for (int c = -r[2]; c <= r[2]; c++) {
			w.set(a, f, c, slab);
			for (int y = f + 1; y < f + r[3]; y++) w.set(a, y, c, Blueprint.AIR);
		}
		// the doorways between rooms are the width of the corridor, so the shells between are cut by the loop above already
		// 3. the shaft: a pit of water to fall into, a ladder up the far wall, the hatch in the hall's floor
		w.set(0, f - 1, 0, Blocks.WATER.defaultBlockState());
		w.set(0, f, 0, Blueprint.AIR);
		// the ladder hangs on the wall behind (the shell at -1 along), facing the way
		for (int y = f + 1; y < hallY; y++) w.set(0, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, d));
		w.set(0, hallY, 0, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.FACING, d));   // the ladder's FACING, so the open hatch is the top rung (Fable 72, H1)
		w.zone("hatch", "A hatch in the floor", 0, hallY, 0, 0, hallY, 0);
		if (s.sect.equals("taijisword"))
			for (int a = s0; a <= s1; a++) for (int c = -SANCTUM_HALF; c <= SANCTUM_HALF; c++) if (((a + c) & 1) == 0) w.set(a, f, c, Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
		// 4. pillars, the relic, the wet sects' water, the lamps (last)
		for (int a : new int[]{g0 + 2, g1 - 2}) for (int c : new int[]{-GUARD_HALF + 2, GUARD_HALF - 2}) for (int y = f; y < f + GUARD_H; y++) w.set(a, y, c, pillar);
		for (int a : new int[]{s0 + 3, s1 - 3}) for (int c : new int[]{-SANCTUM_HALF + 3, SANCTUM_HALF - 3}) for (int y = f; y < f + SANCTUM_H; y++) w.set(a, y, c, pillar);
		int mid = (s0 + s1) / 2;
		// the walls of the sanctum banded with the accent
		for (int a = s0 - 1; a <= s1 + 1; a++) for (int c : new int[]{-SANCTUM_HALF - 1, SANCTUM_HALF + 1}) w.set(a, f + 3, c, accent);
		for (int c = -SANCTUM_HALF; c <= SANCTUM_HALF; c++) if (Math.abs(c) > 1) w.set(s1 + 1, f + 3, c, accent);
		if (s.sect.equals("frost") || s.sect.equals("dragon")) {
			// a still pool before the relic, sunk one block in the floor, its sides and bed of the shell
			for (int a = mid - 6; a <= mid - 3; a++) for (int c = -3; c <= 3; c++) { w.set(a, f - 2, c, shell); w.set(a, f - 1, c, Blocks.WATER.defaultBlockState()); w.set(a, f, c, Blocks.AIR.defaultBlockState()); }
		}
		// the relic on a plinth, the plinth's top taken by the relic (never a full block: nothing may stand on it, Fable 72)
		w.set(mid + 3, f, 0, pillar);
		w.set(mid + 3, f + 1, 0, k.relic.defaultBlockState());
		BlockState lamp = Blueprint.hanging(k.lamp);
		for (int a = 2; a <= CORRIDOR; a += 4) w.set(a, f + WAY_H - 1, 0, lamp);
		for (int a = p0 + 1; a <= p1; a += 4) w.set(a, f + WAY_H - 1, 0, lamp);
		for (int a = g0 + 3; a <= g1 - 3; a += 4) for (int c = -4; c <= 4; c += 4) w.set(a, f + GUARD_H - 1, c, lamp);
		for (int a = s0 + 2; a <= s1 - 2; a += 4) for (int c = -8; c <= 8; c += 4) if (!(a == mid + 2 && c == 0)) w.set(a, f + SANCTUM_H - 1, c, lamp);
		w.zone("guards", "The guard hall below", g0, f, -GUARD_HALF, g1, f + GUARD_H - 1, GUARD_HALF);
		w.zone("sanctum", "The hidden sanctum", s0, f, -SANCTUM_HALF, s1, f + SANCTUM_H - 1, SANCTUM_HALF);
		w.post("dungeon_foot", 1, f + 1, 0);
		w.post("sanctum", mid, f + 1, 0);
	}

	/** Writing in the dungeon's own axes: a along the way, c across it, y the world's height; world cells to the blueprint. */
	private static final class W {
		final Blueprint b; final int hx, hz; final Direction d;
		W(Blueprint b, int hx, int hz, Direction d) { this.b = b; this.hx = hx; this.hz = hz; this.d = d; }
		int x(int a, int c) { return hx + d.getStepX() * a - d.getStepZ() * c; }
		int z(int a, int c) { return hz + d.getStepZ() * a + d.getStepX() * c; }
		void set(int a, int y, int c, BlockState s) { b.set(x(a, c) - b.ox, y - b.oy, z(a, c) - b.oz, s); }
		void post(String role, int a, int y, int c) { b.post(role, x(a, c) - b.ox, y - b.oy, z(a, c) - b.oz); }
		WorldData.Zone zone(String name, String label, int a0, int y0, int c0, int a1, int y1, int c1) {
			return b.zone(name, label, x(a0, c0) - b.ox, y0 - b.oy, z(a0, c0) - b.oz, x(a1, c1) - b.ox, y1 - b.oy, z(a1, c1) - b.oz, -1, 0, 0);
		}
	}
}
