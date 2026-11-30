package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/**
 * 2.4.21 (plan generation 10): a coastal sect's dock. Once the main gate of a new sect is built and the land in
 * front of it is loaded, the road out of the gate is followed on for up to 48 blocks; if it meets open water, a road
 * of three blocks is paved on to the shore, a dock of planks on log posts runs out over the water, and two boats are
 * moored beside it. Done once a site, whatever is found (WorldData keeps the answer), so a dock and its boats are
 * never made twice. Built in the world, outside the plan, so the plan and its second draw are untouched. A sect
 * whose gate faces away from water has no dock. Tiger-Crane Dojo (square plan) and camps have none.
 */
public final class SectDock {
	private SectDock() {}

	/** How far from the end of the gate's road the shore may be, and how long the dock is. */
	static final int REACH = 48, LEN = 9;

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 37) return;
		ServerLevel lv = server.overworld();
		WorldData d = WorldData.get(server);
		if (d == null) return;
		Landforms.refresh(d);
		if (SectAudit.ON && !PROBED.contains("land")) { PROBED.add("land"); Landforms.survey(lv); String lf = System.getenv("MT_LANDFORMS"); if (lf != null && !lf.isBlank()) Landforms.sample(lv, Integer.parseInt(lf.trim())); }
		for (WorldData.Site s : d.sites) {
			if (SectAudit.ON && "sect".equals(s.kind) && s.planV >= 10 && !PROBED.contains(s.id)) probe(lv, s);
			if (SectAudit.ON && "sect".equals(s.kind) && !PROBED.contains("net:" + s.id) && SectNetwork.audit(lv, s)) PROBED.add("net:" + s.id);
			if (!"sect".equals(s.kind) || s.planV < 10 || s.dockDone || "tigercrane".equals(s.sect) || !near(lv, s)) continue;
			try { if (attempt(lv, s)) { s.dockDone = true; d.touch(); } }
			catch (RuntimeException e) { s.dockDone = true; d.touch(); MyriadThunder.LOGGER.warn("No dock for {}", s.id, e); }
		}
	}

	/** A player is near enough for the gate's land to be loaded (so the plot is not asked for every sect in the world). */
	private static boolean near(ServerLevel lv, WorldData.Site s) {
		double r = (s.x1 - s.x0) / 2.0 + REACH + 32;
		for (var p : lv.players()) if (Math.abs(p.getX() - s.x) < r && Math.abs(p.getZ() - s.z) < r) return true;
		return false;
	}

	/** Try to build a site's dock; true when it is settled (built, or there is none to build), false to try again later. */
	public static boolean attempt(ServerLevel lv, WorldData.Site s) {
		BlueprintPlot plot = BlueprintSect.plotSoon(s);
		if (plot == null || plot.gates.isEmpty()) return false;
		BlueprintPlot.Gate g = plot.gates.get(0);
		if (g.from() >= 0) return none(s, "no main gate");
		int lz = g.z() + g.deep() + BlueprintPlot.RING + 1;
		int[] a = BlueprintSect.world(s, g.x(), lz), b = BlueprintSect.world(s, g.x(), lz + 1), c = BlueprintSect.world(s, g.x() + 1, lz);
		int dx = b[0] - a[0], dz = b[1] - a[1], sx = c[0] - a[0], sz = c[1] - a[1];
		// the gate's chunk built, and the land ahead loaded
		if (!s.isBuilt(net.minecraft.world.level.ChunkPos.pack(a[0] >> 4, a[1] >> 4))) return false;
		for (int k = 0; k <= REACH + LEN + 2; k += 4) for (int o = -3; o <= 3; o += 6)
			if (lv.getChunkSource().getChunkNow((a[0] + dx * k + sx * o) >> 4, (a[1] + dz * k + sz * o) >> 4) == null) return false;
		// walk out to the shore; the land may fall but not climb more than a block a step
		int shore = -1, prev = mid(lv, a[0], a[1], sx, sz);
		for (int k = 0; k <= REACH; k++) {
			int x = a[0] + dx * k, z = a[1] + dz * k, t = mid(lv, x, z, sx, sz);
			// the dock is its own mark: WorldData is saved minutes after the chunks, so after a crash the answer may be lost (Fable 56)
			int tc = top(lv, x, z);   // the deck's middle (the rails either side would lift the median)
			if (lv.getBlockState(new BlockPos(x, tc - 1, z)).is(Blocks.SPRUCE_PLANKS) && water(lv, x, tc - 2, z)) return none(s, "a dock is already built " + k + " blocks out");
			if (water(lv, x, t - 1, z)) { shore = k; break; }
			if (t > prev + 2 || t < prev - 4) return none(s, "a cliff " + k + " blocks out (" + prev + " to " + t + ")");   // a cliff or a wall in the way: no road, no dock
			prev = t;
		}
		if (shore < 0) return none(s, "no water within " + REACH);
		int wx = a[0] + dx * shore, wz = a[1] + dz * shore, wy = top(lv, wx, wz) - 1;
		// open water: the dock's length and both its sides over water two deep
		for (int j = 1; j < LEN; j++) for (int o = -2; o <= 2; o++) {
			int x = wx + dx * j + sx * o, z = wz + dz * j + sz * o;
			if (!water(lv, x, wy, z)) return none(s, "water too small at the shore " + shore + " blocks out");
		}
		// the road from the gate's road to the shore
		BlockState[] pave = {Blocks.STONE_BRICKS.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState()};
		for (int k = 0; k < shore; k++) for (int o = -1; o <= 1; o++) {
			int x = a[0] + dx * k + sx * o, z = a[1] + dz * k + sz * o, t = top(lv, x, z);
			if (Math.abs(t - mid(lv, a[0] + dx * k, a[1] + dz * k, sx, sz)) > 1) continue;   // a trunk or a rock, not the road's ground
			BlockPos under = new BlockPos(x, t - 1, z);
			BlockState u = lv.getBlockState(under);
			if (lv.getBlockEntity(under) != null || !u.isSolidRender() && !u.is(Blocks.DIRT_PATH)) continue;
			lv.setBlock(under, pave[Math.floorMod(x * 7 + z * 13, pave.length)], 2);
			for (int y = t; y <= t + 1; y++) { BlockPos q = new BlockPos(x, y, z); if (lv.getBlockState(q).canBeReplaced() && lv.getFluidState(q).isEmpty()) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
		}
		// the dock: a deck a block over the water on posts to the bed, a rail down each side, a lantern at the end
		BlockState deck = Blocks.SPRUCE_PLANKS.defaultBlockState(), post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), rail = Blocks.SPRUCE_FENCE.defaultBlockState();
		int dy = wy + 1;
		for (int j = 0; j < LEN; j++) for (int o = -1; o <= 1; o++) {
			int x = wx + dx * j + sx * o, z = wz + dz * j + sz * o;
			lv.setBlock(new BlockPos(x, dy, z), deck, 2);
			if (o != 0 && (j % 4 == 0 || j == LEN - 1)) for (int y = dy - 1; y > lv.getMinY() && !lv.getFluidState(new BlockPos(x, y, z)).isEmpty(); y--) lv.setBlock(new BlockPos(x, y, z), post, 2);
			if (o != 0 && j > 0 && j != 2 && j != 6) lv.setBlock(new BlockPos(x, dy + 1, z), rail, 2);
		}
		lv.setBlock(new BlockPos(wx + dx * (LEN - 1), dy + 1, wz + dz * (LEN - 1)), Blocks.LANTERN.defaultBlockState(), 2);
		// two boats, moored at the gaps in the rail
		int boats = 0;
		for (int[] m : new int[][]{{2, -2}, {6, 2}}) {
			Entity boat = EntityTypes.SPRUCE_BOAT.create(lv, EntitySpawnReason.STRUCTURE);
			if (boat == null) continue;
			int x = wx + dx * m[0] + sx * m[1], z = wz + dz * m[0] + sz * m[1];
			boat.snapTo(x + 0.5, wy + 1.0, z + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), 0);
			if (lv.addFreshEntity(boat)) boats++;
		}
		s.dock = new int[]{wx + dx * (LEN / 2), dy + 1, wz + dz * (LEN / 2)};
		MyriadThunder.LOGGER.info("Dock for {}: road {} blocks, dock at {} {} {}, {} boats", s.id, shore, s.dock[0], s.dock[1], s.dock[2], boats);
		return true;
	}

	private static boolean none(WorldData.Site s, String why) {
		MyriadThunder.LOGGER.info("No dock for {}: {}", s.id, why);
		return true;
	}

	static final java.util.Set<String> PROBED = new java.util.HashSet<>();

	/** The audit: from the generator alone (no chunk loaded), how far ahead of the gate's road open water lies, if within reach. */
	static void probe(ServerLevel lv, WorldData.Site s) {
		int[] w = ahead(lv, s);
		if (w == null) return;
		PROBED.add(s.id);
		MyriadThunder.LOGGER.info("[audit] {}: water ahead of the gate {}", s.id, w[2] < 0 ? "none within " + REACH : "at " + w[2] + " blocks");
	}

	/** {x, z of the end of the gate's road, blocks on to open water two deep (room for the dock) or -1}, from the generator; null until the plot is to hand. */
	public static int[] ahead(ServerLevel lv, WorldData.Site s) {
		BlueprintPlot plot = BlueprintSect.plotSoon(s);
		if (plot == null || plot.gates.isEmpty()) return null;
		BlueprintPlot.Gate g = plot.gates.get(0);
		int lz = g.z() + g.deep() + BlueprintPlot.RING + 1, found = -1;
		for (int k = 0; k <= REACH && found < 0; k++) if (deep(lv, s, g.x(), lz + k)) found = k;
		// as the dock asks: open water the dock's length and both its sides, or no dock (a pond or a brook is not a harbour)
		for (int j = 1; found >= 0 && j < LEN; j++) for (int o = -2; o <= 2; o++) if (!deep(lv, s, g.x() + o, lz + found + j)) { found = -1; break; }
		int[] a = BlueprintSect.world(s, g.x(), lz);
		return new int[]{a[0], a[1], found};
	}

	/** Water two deep at a plot cell, from the generator. */
	private static boolean deep(ServerLevel lv, WorldData.Site s, int lx, int lz) {
		var gen = lv.getChunkSource().getGenerator(); var rs = lv.getChunkSource().randomState();
		int[] w = BlueprintSect.world(s, lx, lz);
		return gen.getBaseHeight(w[0], w[1], Heightmap.Types.WORLD_SURFACE_WG, lv, rs) - gen.getBaseHeight(w[0], w[1], Heightmap.Types.OCEAN_FLOOR_WG, lv, rs) >= 2;
	}

	/** The first free block over the ground or water (leaves not counted). */
	private static int top(ServerLevel lv, int x, int z) { return lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); }

	/** The middle of three heights across the road, so a tree trunk is not taken for a cliff. */
	private static int mid(ServerLevel lv, int x, int z, int sx, int sz) {
		int a = top(lv, x - sx, z - sz), b = top(lv, x, z), c = top(lv, x + sx, z + sz);
		return Math.max(Math.min(a, b), Math.min(Math.max(a, b), c));
	}

	private static boolean water(ServerLevel lv, int x, int y, int z) { return lv.getFluidState(new BlockPos(x, y, z)).is(Fluids.WATER) && lv.getFluidState(new BlockPos(x, y, z)).isSource(); }

	/** The dock as a zone of the sect, for the guide (null where it has none). */
	static WorldData.Zone zone(WorldData.Site s) {
		if (s.dock == null) return null;
		WorldData.Zone z = new WorldData.Zone();
		z.name = "docks"; z.label = "Docks";
		z.x0 = s.dock[0] - 2; z.x1 = s.dock[0] + 2; z.z0 = s.dock[2] - 2; z.z1 = s.dock[2] + 2; z.y0 = s.dock[1] - 2; z.y1 = s.dock[1] + 4;
		return z;
	}
}
