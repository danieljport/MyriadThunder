package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.Net;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.PillKind;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * MT_TEST=martial (2.4.16b): a Martial Artist with full experience at each gate below Peak Master brews that gate's pill from first-region herbs and cores at a
 * furnace, through the same action the Brew button sends, and the pill carries them through the gate. Before 2.4.16b these three pills asked for tier 0, which no
 * herb has, and the martial path stopped at Third-Rate.
 */
final class MartialTour {
	private MartialTour() {}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.phys = "ordinary"; c.physDormant = false; ServerLogic.sendView(p, true); });
			ctx.waitTicks(10);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			ClientTests.check(ClientTests.fromPlayer(server, p -> ServerLogic.get(p).created), "the cultivator began");
			ClientTests.onPlayer(server, p -> { ServerLogic.get(p).path = "MARTIAL"; ServerLogic.sendView(p, true); }); // the Martial Artist path, as chosen on the creation screen
			ClientTests.check(ClientTests.fromPlayer(server, p -> ServerLogic.get(p).path() == Data.Path.MARTIAL), "a Martial Artist");
			server.runCommand("time set noon");
			ClientTests.onPlayer(server, p -> p.level().setBlockAndUpdate(p.blockPosition().offset(2, 0, 0), ModContent.PILL_FURNACE.defaultBlockState()));
			ctx.waitTicks(5);

			for (int m = Data.FIRST_MART_PILL; m < 4; m++) {
				final int gate = m;
				Data.Recipe R = Data.RECIPES.get("mart_" + m);
				ClientTests.check(R != null, "a recipe for the " + Data.MART_PILL[m]);
				// a morning's hunting in the first region
				ClientTests.onPlayer(server, p -> {
					Cultivator c = ServerLogic.get(p);
					c.regions = 1;
					c.ms = gate * 3 - 1; c.mxp = 0; c.mPill = -1; c.waitingPill = false;
					for (Data.Input in : R.inputs()) ServerLogic.give(p, ModContent.ingredient(in.kind(), 1, in.count() * 8));
					Map<String, Integer> bag = ServerLogic.bagCounts(p);
					boolean have = true; // as the recipe view decides whether Brew is lit
					for (Data.Input in : R.inputs()) if (bag.getOrDefault(in.kind().name() + "_" + in.tier(), 0) < in.count()) have = false;
					ClientTests.check(have, R.name() + " is lit in the recipe view with first-region herbs");
				});
				// brew until the furnace gives a pill (a brew can crack)
				boolean got = false;
				for (int tries = 0; tries < 8 && !got; tries++) {
					String why = ClientTests.fromPlayer(server, p -> {
						Cultivator c = ServerLogic.get(p);
						c.furnace.clear();
						ServerLogic.action(p, new Net.Action("brew", R.id(), 1));
						if (c.furnace.isEmpty()) return "nothing went into the furnace";
						c.furnace.get(0).left = 0.05;
						return null;
					});
					ClientTests.check(why == null, R.name() + ": " + why);
					ctx.waitTicks(20);
					got = ClientTests.fromPlayer(server, p -> hasPill(p, gate));
				}
				ClientTests.check(got, "the furnace gave a " + R.name());
				// full martial experience at the gate: the pill is swallowed and the gate opens
				ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.mxp = 1e12; });
				int done = server.waitFor(s -> ServerLogic.get(ClientTests.player(s)).ms >= gate * 3, 200);
				ClientTests.check(done >= 0, "the " + R.name() + " carried the cultivator into " + Data.MARTIAL[gate].name());
				ClientTests.check(ClientTests.fromPlayer(server, p -> !hasPill(p, gate)), "the " + R.name() + " was swallowed");
			}
			ctx.takeScreenshot("martial-gates");
		}
	}

	static boolean hasPill(net.minecraft.server.level.ServerPlayer p, int m) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(ModContent.PILLS.get(PillKind.MARTIAL)) && Integer.valueOf(m).equals(s.get(ModContent.MREALM))) return true;
		}
		return false;
	}
}
