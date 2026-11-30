package com.myriadthunder.test;

import com.myriadthunder.world.Roads;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * 2.4.26 (MT_TEST=roads): in a new world the roads are found, a stretch of road on land is laid when the player comes
 * near (the road's block under the traveller's feet, nothing over it), a bridge is laid over water (a deck, rails at its
 * sides), and laying a chunk again changes nothing.
 */
final class RoadsTour {
	private RoadsTour() {}

	static void say(String f, Object... a) { System.out.println("[roads] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			int waited = 0;
			while (!server.computeOnServer(s -> Roads.ready()) && waited < 20 * 300) { ctx.waitTicks(100); waited += 100; }
			boolean ready = server.computeOnServer(s -> Roads.ready());
			say("roads found after %d ticks: %s; chunks with road %d", waited, ready, (int) server.computeOnServer(s -> Roads.counts()[0]));
			ClientTests.check(ready, "the roads are found");
			java.util.List<String> fails = new java.util.ArrayList<>();
			int[] wl = server.computeOnServer(s -> Roads.walls());
			say("walls of two or more along the roads: %d; steep steps: %d", wl[0], wl[1]);
			if (wl[0] != 0) fails.add(wl[0] + " walls along the roads");
			for (boolean bridge : new boolean[]{false, true}) {
				int[] p = server.computeOnServer(s -> Roads.sample(bridge, 0));
				if (p == null) { say("%s: none in this world", bridge ? "bridge" : "road"); if (!bridge) fails.add("no road on land"); continue; }
				say("%s sample at %d %d %d", bridge ? "bridge" : "road", p[0], p[1], p[2]);
				server.runOnServer(s -> ClientTests.player(s).teleportTo(p[0] + 0.5, p[1] + 4, p[2] + 0.5));
				int t = 0;
				while (t < 1200 && !server.computeOnServer(s -> s.overworld().getChunkSource().getChunkNow(p[0] >> 4, p[2] >> 4) != null && Roads.counts()[1] > 0 && laid(s.overworld(), p))) { ctx.waitTicks(40); t += 40; }
				String got = server.computeOnServer(s -> {
					ServerLevel lv = s.overworld();
					BlockPos under = new BlockPos(p[0], p[1] - 1, p[2]), over = new BlockPos(p[0], p[1], p[2]), head = new BlockPos(p[0], p[1] + 1, p[2]);
					String r = "under " + lv.getBlockState(under).getBlock() + ", over " + lv.getBlockState(over).getBlock() + ", head " + lv.getBlockState(head).getBlock();
					if (bridge) r += ", rails " + lv.getBlockState(new BlockPos(p[0] + 2 * p[4], p[1], p[2] + 2 * p[5])).getBlock() + " " + lv.getBlockState(new BlockPos(p[0] - 2 * p[4], p[1], p[2] - 2 * p[5])).getBlock();
					r += ", laid again: " + Roads.relay(lv, p[0] >> 4, p[2] >> 4, p[1] - 8, p[1] + 4) + " changed";
					return r;
				});
				say("%s after %d ticks: %s", bridge ? "bridge" : "road", t, got);
				boolean ok = server.computeOnServer(s -> {
					ServerLevel lv = s.overworld();
					boolean base = Roads.isRoad(lv.getBlockState(new BlockPos(p[0], p[1] - 1, p[2]))) && lv.getBlockState(new BlockPos(p[0], p[1] + 1, p[2])).isAir();
					if (!bridge) return base && !lv.getBlockState(new BlockPos(p[0], p[1], p[2])).isSolidRender();
					// a rail on each side, two to four blocks out across the deck
					int rails = 0;
					for (int side = -1; side <= 1; side += 2) { found: for (int k = 1; k <= 4; k++) for (int dy = -1; dy <= 1; dy++) if (lv.getBlockState(new BlockPos(p[0] + side * k * p[4], p[1] + dy, p[2] + side * k * p[5])).is(Blocks.SPRUCE_FENCE)) { rails++; break found; } }
					return base && lv.getBlockState(new BlockPos(p[0], p[1] - 1, p[2])).is(Blocks.SPRUCE_PLANKS) && rails == 2;
				});
				if (!ok) fails.add((bridge ? "bridge" : "road") + " not laid as it should be: " + got);
				if (!got.endsWith(": 0 changed")) fails.add((bridge ? "bridge" : "road") + " changed when laid again: " + got);
			}
			say("chunks laid %d", (int) server.computeOnServer(s -> Roads.counts()[1]));
			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}

	private static boolean laid(ServerLevel lv, int[] p) { return Roads.isRoad(lv.getBlockState(new BlockPos(p[0], p[1] - 1, p[2]))); }
}
