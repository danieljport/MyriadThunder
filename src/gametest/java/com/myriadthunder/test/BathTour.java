package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.block.InfuserBlock;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * 2.4.26 (MT_TEST=bath): a herbal bath needs no crouch (keeping still beside the tub is enough), and a great bath (a
 * pool of still water with a herb infuser on its rim) trains half as much again; a pool too big (a lake) is no bath.
 */
final class BathTour {
	private BathTour() {}

	static void say(String f, Object... a) { System.out.println("[bath] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 220;

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			ClientTests.onPlayer(server, p -> { ServerLogic.get(p).path = "MARTIAL"; ServerLogic.sendView(p, true); });
			java.util.List<String> fails = new java.util.ArrayList<>();
			// a platform, a pool of three by three with an infuser on its rim, a tub, and a lake of eleven by eleven
			int[] pool = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) { lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState(), 2); lv.setBlock(new BlockPos(x, Y, z), Blocks.STONE.defaultBlockState(), 2); for (int y = Y + 1; y <= Y + 4; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) lv.setBlock(new BlockPos(x, Y, z), Blocks.WATER.defaultBlockState(), 2);
				lv.setBlock(new BlockPos(2, Y + 1, 0), V6Wares.HERB_INFUSER.defaultBlockState(), 3);
				for (int x = 10; x <= 20; x++) for (int z = 10; z <= 20; z++) lv.setBlock(new BlockPos(x, Y, z), Blocks.WATER.defaultBlockState(), 2);
				lv.setBlock(new BlockPos(21, Y + 1, 15), V6Wares.HERB_INFUSER.defaultBlockState(), 3);
				lv.setBlock(new BlockPos(-15, Y + 1, -15), Wares.BATH.defaultBlockState(), 3);
				return new int[]{InfuserBlock.poolOf(lv, new BlockPos(2, Y + 1, 0)), InfuserBlock.inPool(lv, new BlockPos(0, Y, 0)) ? 1 : 0, InfuserBlock.poolOf(lv, new BlockPos(21, Y + 1, 15)), InfuserBlock.inPool(lv, new BlockPos(15, Y, 15)) ? 1 : 0};
			});
			say("pool %d blocks, in it %d; lake counted to %d, in it %d", pool[0], pool[1], pool[2], pool[3]);
			if (pool[0] != 9 || pool[1] != 1) fails.add("the pool of nine with an infuser is a great bath");
			if (pool[2] <= Data.POOL_MAX || pool[3] != 0) fails.add("a lake is no great bath");
			// soak in the pool, standing (no crouch)
			String why = server.computeOnServer(s -> { var p = ClientTests.player(s); p.teleportTo(0.5, Y, 0.5); return Rules.chargeBath(ServerLogic.get(p), false, 1); });
			if (why != null) fails.add("the bath would not charge: " + why);
			ctx.waitTicks(100);
			double[] great = server.computeOnServer(s -> ServerLogic.bath(ClientTests.player(s)));
			say("in the great bath, standing: bathing %s, boost %.2f, still for %d ticks", great[0] > 0, great[1], (int) great[2]);
			if (great[0] <= 0 || Math.abs(great[1] - Data.GREAT_BATH) > 1e-9) fails.add("standing still in the great bath trains half as much again");
			// beside the tub, standing
			server.runOnServer(s -> ClientTests.player(s).teleportTo(-13.5, Y + 1, -14.5));
			ctx.waitTicks(100);
			double[] tub = server.computeOnServer(s -> ServerLogic.bath(ClientTests.player(s)));
			say("beside the tub, standing: bathing %s, boost %.2f, crouching %s", tub[0] > 0, tub[1], server.computeOnServer(s -> ClientTests.player(s).isShiftKeyDown()));
			if (tub[0] <= 0 || Math.abs(tub[1] - 1) > 1e-9) fails.add("standing still beside the tub bathes, with no crouch");
			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}
}
