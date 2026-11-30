package com.myriadthunder.test;

import com.myriadthunder.world.Roads;
import com.myriadthunder.world.Trails;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.1.7 (MT_TEST=trails, design WP-T and the lead's decision replacing D-R3): in a new world (seatsV 4) Mu and Ren have
 * their trails to the edge of their friend sects' lands. Once the roads are found: none given up, none through a wall or
 * inside a site or on a sect's lands, each that was not stopped at water ending at the edge of its friend's lands (within a
 * search cell of it, outside), and each stopped one short of it; the roads the log counts are the plan's roads less its trails, and
 * the world keeps exactly the trails found; at samples along a trail, once laid, the block under the way is path or coarse
 * dirt (or the native block where it fades), the head room is clear, nothing within three blocks is planks, a fence, a slab
 * or a stair, the trail is at most two wide, and laying the chunk again changes nothing.
 */
final class TrailsTour {
	private TrailsTour() {}

	static void say(String f, Object... a) { System.out.println("[trails] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			int waited = 0;
			while (!server.computeOnServer(s -> Roads.ready()) && waited < 20 * 600) { ctx.waitTicks(100); waited += 100; }
			boolean ready = server.computeOnServer(s -> Roads.ready());
			say("roads found after %d ticks: %s", waited, ready);
			ClientTests.check(ready, "the roads are found");
			List<String> fails = new ArrayList<>();
			int seatsV = server.computeOnServer(s -> WorldData.get(s).seatsV);
			if (seatsV < 4) fails.add("not a 2.5.1.7 world (seatsV " + seatsV + ")");
			int[] c = server.computeOnServer(s -> Trails.trailCounts());
			say("trails: %d wanted, %d laid, %d given up, %d stopped at water, %d fords, %d blocks, walls %d, inside %d", c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7]);
			if (c[0] != 2) fails.add(c[0] + " trails wanted, not 2 (Mu and Ren)");
			if (c[2] != 0) fails.add(c[2] + " trails given up");
			if (c[1] + c[3] != c[0]) fails.add("laid " + c[1] + " and stopped " + c[3] + " do not make the " + c[0] + " wanted");
			if (c[6] != 0) fails.add(c[6] + " walls on the trails");
			if (c[7] != 0) fails.add(c[7] + " trail points inside a site or on a sect's lands");
			// the lead's decision replacing D-R3: each trail stops at the edge of its friend sect's lands, never on them
			List<double[]> ends = server.computeOnServer(s -> new ArrayList<>(Trails.trailEnds()));
			for (double[] e : ends) {
				say("trail end %.1f blocks outside the edge of its friend sect's lands%s", e[0], e[1] == 1 ? " (stopped at water)" : "");
				if (e[0] < 0) fails.add("a trail ends " + String.format(java.util.Locale.ROOT, "%.1f", -e[0]) + " blocks inside its friend sect's lands");
				else if (e[1] == 0 && e[0] > com.myriadthunder.core.TrailRules.GRID + 2) fails.add("a laid trail ends " + String.format(java.util.Locale.ROOT, "%.1f", e[0]) + " blocks short of the edge of its friend sect's lands");
			}
			if (ends.size() != c[1] + c[3]) fails.add(ends.size() + " trail ends for " + (c[1] + c[3]) + " trails");
			// D-R5: the roads the log counts are the plan's roads less its trails, and the world keeps exactly the trails found
			int[] rc = server.computeOnServer(s -> Roads.roadCount());
			int saved = server.computeOnServer(s -> WorldData.get(s).roads == null ? -1 : WorldData.get(s).roads.size());
			int savedTrails = server.computeOnServer(s -> WorldData.get(s).trails == null ? -1 : WorldData.get(s).trails.size());
			say("plan: %d roads, of which %d trails; the world keeps %d roads and %d trails", rc[0], rc[1], saved, savedTrails);
			if (rc[0] - rc[1] != saved) fails.add("the roads counted (" + (rc[0] - rc[1]) + ") are not the roads kept (" + saved + ")");
			if (rc[1] != Math.max(0, savedTrails) || rc[1] > 0 && savedTrails <= 0) fails.add("the trails in the plan (" + rc[1] + ") are not the trails kept (" + savedTrails + ")");
			int[] wl = server.computeOnServer(s -> Roads.walls());
			if (wl[0] != 0) fails.add(wl[0] + " walls along the roads");

			int good = 0, tried = 0;
			for (int k = 0; k < 12 && good < 3; k++) {
				int kk = k;
				int[] p = server.computeOnServer(s -> Trails.trailSample(kk));
				if (p == null) break;
				tried++;
				say("sample %d at %d %d %d", k, p[0], p[1], p[2]);
				server.runOnServer(s -> ClientTests.player(s).teleportTo(p[0] + 0.5, p[1] + 4, p[2] + 0.5));
				int t = 0;
				while (t < 1200 && !server.computeOnServer(s -> s.overworld().getChunkSource().getChunkNow(p[0] >> 4, p[2] >> 4) != null && Roads.laid(p[0] >> 4, p[2] >> 4))) { ctx.waitTicks(40); t += 40; }
				boolean laid = server.computeOnServer(s -> Roads.laid(p[0] >> 4, p[2] >> 4));
				if (!laid) { fails.add("sample " + k + " at " + p[0] + " " + p[2] + " never laid"); continue; }
				String got = server.computeOnServer(s -> {
					ServerLevel lv = s.overworld();
					BlockState under = lv.getBlockState(new BlockPos(p[0], p[1] - 1, p[2]));
					String r = "under " + under.getBlock() + ", over " + lv.getBlockState(new BlockPos(p[0], p[1], p[2])).getBlock() + ", head " + lv.getBlockState(new BlockPos(p[0], p[1] + 1, p[2])).getBlock();
					r += ", width " + width(lv, p) + ", built near " + built(lv, p);
					r += ", laid again: " + Roads.relay(lv, p[0] >> 4, p[2] >> 4, p[1] - 8, p[1] + 4) + " changed";
					return r;
				});
				say("sample %d after %d ticks: %s", k, t, got);
				boolean path = server.computeOnServer(s -> earth(s.overworld().getBlockState(new BlockPos(p[0], p[1] - 1, p[2]))));
				boolean head = server.computeOnServer(s -> {
					ServerLevel lv = s.overworld();
					return !lv.getBlockState(new BlockPos(p[0], p[1], p[2])).isSolidRender() && !lv.getBlockState(new BlockPos(p[0], p[1] + 1, p[2])).isSolidRender();
				});
				int wd = server.computeOnServer(s -> width(s.overworld(), p));
				String near = server.computeOnServer(s -> built(s.overworld(), p));
				if (path) {
					good++;
					if (!head) fails.add("sample " + k + ": the head room is not clear: " + got);
					if (wd > 2) fails.add("sample " + k + ": the trail is " + wd + " wide: " + got);
				}
				if (!near.isEmpty()) fails.add("sample " + k + ": " + near + " within 3 of the trail");
				if (!got.endsWith(": 0 changed")) fails.add("sample " + k + " changed when laid again: " + got);
			}
			say("%d samples tried, %d on beaten earth", tried, good);
			if (good == 0) fails.add("no sample of beaten earth (" + tried + " tried)");
			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}

	private static boolean earth(BlockState s) { return s.is(Blocks.DIRT_PATH) || s.is(Blocks.COARSE_DIRT); }

	/** The run of path and coarse dirt across the trail through the sample, at its level. */
	private static int width(ServerLevel lv, int[] p) {
		int w = 0;
		for (int side = -1; side <= 1; side += 2) for (int k = side < 0 ? 0 : 1; k <= 3; k++) {
			if (!earth(lv.getBlockState(new BlockPos(p[0] + side * k * p[3], p[1] - 1, p[2] + side * k * p[4])))) break;
			w++;
		}
		return w;
	}

	/** Planks, fences, slabs or stairs within three blocks of the sample ("" none). */
	private static String built(ServerLevel lv, int[] p) {
		for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -3; dy <= 3; dy++) {
			BlockState s = lv.getBlockState(new BlockPos(p[0] + dx, p[1] + dy, p[2] + dz));
			if (s.is(Blocks.SPRUCE_PLANKS) || s.is(net.minecraft.tags.BlockTags.PLANKS) || s.is(net.minecraft.tags.BlockTags.FENCES)
				|| s.getBlock() instanceof SlabBlock || s.getBlock() instanceof StairBlock) return s.getBlock() + " at " + (p[0] + dx) + " " + (p[1] + dy) + " " + (p[2] + dz);
		}
		return "";
	}
}
