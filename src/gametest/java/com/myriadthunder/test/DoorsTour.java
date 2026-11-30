package com.myriadthunder.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * MT_TEST=doors (2.4.28, Sonnet): the large doors' models and blockstates. Doubles of the tall, grand and colossal doors are set up part by part, closed and
 * open, and photographed; a model or blockstate that does not resolve shows as a purple and black block (and as a line in the log).
 */
final class DoorsTour {
	private DoorsTour() {}

	/** One leaf of W x H at (x0, y, z0) facing north: the hinge column at x0 (left) or at x0 (right, the leaf running west). */
	static void leaf(TestServerContext server, String id, int W, int H, int x0, int y, int z0, String hinge, boolean open) {
		for (int px = 0; px < W; px++) for (int py = 0; py < H; py++) {
			int x = open ? x0 : (hinge.equals("left") ? x0 + px : x0 - px);
			int z = open ? z0 - px : z0;
			server.runCommand("setblock " + x + " " + (y + py) + " " + z + " myriadthunder:" + id + "[facing=north,hinge=" + hinge + ",open=" + open + "," + (W > 1 ? "px=" + px + "," : "") + "py=" + py + "]");
		}
	}

	/** A double door: the left-hinged leaf at x0 and the right-hinged leaf beside it. */
	static void pair(TestServerContext server, String id, int W, int H, int x0, int y, int z0, boolean open) {
		leaf(server, id, W, H, x0, y, z0, "left", open);
		leaf(server, id, W, H, x0 + 2 * W - 1, y, z0, "right", open);
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode creative @p", "effect give @p minecraft:night_vision 999 0 true"}) server.runCommand(c);
			ctx.setScreen(() -> null);
			String[] st = {"dark_oak", "spruce", "cherry", "red_lacquer"};
			server.runCommand("fill -40 -61 -30 40 -61 10 minecraft:stone_bricks");
			server.runCommand("fill -40 -60 -30 40 -30 10 minecraft:air");
			server.runCommand("fill -30 -60 -12 30 -50 -12 minecraft:stone_bricks");   // a wall behind the doors so that gaps read
			for (boolean open : new boolean[]{false, true}) {
				// tall doors: four doubles
				for (int i = 0; i < 4; i++) pair(server, "tall_door_" + st[i], 1, 3, -14 + i * 7, -60, -10, open);
				server.runCommand("tp @p -4 -58 0 180 8");
				ctx.waitTicks(60);
				ctx.takeScreenshot("doors-tall-" + (open ? "open" : "closed"));
				for (int i = 0; i < 4; i++) { server.runCommand("fill " + (-16 + i * 7) + " -60 -14 " + (-6 + i * 7) + " -50 -8 minecraft:air"); }
				server.runCommand("fill -30 -60 -12 30 -50 -12 minecraft:stone_bricks");
				// grand doors: four doubles
				for (int i = 0; i < 4; i++) pair(server, "grand_door_" + st[i], 2, 4, -22 + i * 11, -60, -10, open);
				server.runCommand("tp @p -4 -58 6 180 6");
				ctx.waitTicks(60);
				ctx.takeScreenshot("doors-grand-" + (open ? "open" : "closed"));
				for (int i = 0; i < 4; i++) { server.runCommand("fill " + (-24 + i * 11) + " -60 -16 " + (-12 + i * 11) + " -50 -8 minecraft:air"); }
				server.runCommand("fill -30 -60 -12 30 -50 -12 minecraft:stone_bricks");
			}
			// colossal gates: a pair of five-wide leaves, each style
			String[] gates = {"red_lacquer", "bronze", "stone"};
			for (String g : gates) {
				for (boolean open : new boolean[]{false, true}) {
					server.runCommand("fill -30 -60 -20 30 -40 -8 minecraft:air");
					server.runCommand("fill -12 -60 -12 12 -48 -12 minecraft:stone_bricks");
					server.runCommand("fill -5 -60 -12 4 -53 -12 minecraft:air");   // the opening, 10 wide
					pair(server, "colossal_gate_" + g, 5, 7, -5, -60, -12, open);
					server.runCommand("tp @p 0 -57 4 180 8");
					ctx.waitTicks(80);
					ctx.takeScreenshot("doors-colossal-" + g + (open ? "-open" : "-closed"));
				}
			}
		}
	}
}
