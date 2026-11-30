package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Mining;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.33 (MT_TEST=mining): realm-scaled digging. A mortal digs as anyone; at the realm below the top the block break speed carries the
 * realm bonus on the server and on the client alike, and a diamond pick then breaks stone at once but not obsidian.
 */
final class MiningTour {
	private MiningTour() {}

	static void say(String f, Object... a) { System.out.println("[mining] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void set(TestServerContext server, int r) {
		server.runOnServer(s -> {
			ServerPlayer p = ClientTests.player(s);
			Cultivator c = ServerLogic.get(p);
			if (!c.created) Rules.create(c, Data.Path.CULTIVATOR, "Tester");
			c.root.removeIf(x -> x.equalsIgnoreCase("earth"));
			c.r = r; c.j = 0;
			p.setGameMode(GameType.SURVIVAL);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
		});
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			set(server, 0);
			ctx.waitTicks(45);
			double low = server.computeOnServer(s -> ClientTests.player(s).getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
			say("mortal: block break speed %.2f", low);
			if (Math.abs(low - 1) > 1e-6) fails.add("a mortal digs as anyone; ");
			set(server, Data.TRUE_IMMORTAL - 1);   // the realm below the top (a bare r of 11 is not a state the game makes)
			ctx.waitTicks(45);
			double tau = server.computeOnServer(s -> Rules.derive(ServerLogic.get(ClientTests.player(s))).tau);
			double hi = server.computeOnServer(s -> ClientTests.player(s).getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
			double seen = ctx.computeOnClient(mc -> mc.player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
			float stone = ctx.computeOnClient(mc -> mc.player.getDestroySpeed(Blocks.STONE.defaultBlockState()));
			float obsidian = ctx.computeOnClient(mc -> mc.player.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState()));
			say("high realm: tau %.2f, block break speed server %.2f, client %.2f; diamond pick on stone %.1f (at once from 45), on obsidian %.1f (at once from 1500)", tau, hi, seen, stone, obsidian);
			if (Math.abs(hi - (1 + Mining.bonus(tau))) > 1e-6) fails.add("a high realm body digs by the realm bonus; ");
			if (Math.abs(seen - hi) > 1e-6) fails.add("the client agrees with the server; ");
			if (stone < 45 || obsidian >= 1500) fails.add("stone falls at once, obsidian does not; ");
			if (!fails.isEmpty()) throw new AssertionError("[mining] " + fails);
			say("PASS");
		}
	}
}
