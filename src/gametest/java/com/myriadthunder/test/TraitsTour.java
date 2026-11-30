package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Traits;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/**
 * 2.4.27 (MT_TEST=traits): on a platform high in the air, each trait in turn. Breath from Nascent Soul, a fire root
 * unburnt, an ice root's frozen water, an earth root's knockback and digging, a wind root's slow fall, a lightning
 * root's Lightning Step and its blow on the undead, a wood root healing in the sun, the demonic path's night vision.
 */
final class TraitsTour {
	private TraitsTour() {}

	static void say(String f, Object... a) { System.out.println("[traits] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 220;

	static void root(TestServerContext server, String el, int realm) {
		server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.root = new java.util.ArrayList<>(java.util.List.of(el)); c.r = realm; c.j = 0; c.sect = null; ServerLogic.sendView(ClientTests.player(s), true); });
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			java.util.List<String> fails = new java.util.ArrayList<>();
			server.runOnServer(s -> {
				ServerLevel lv = s.overworld();
				for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) { lv.setBlock(new BlockPos(x, Y, z), Blocks.STONE.defaultBlockState(), 2); for (int y = Y + 1; y <= Y + 30; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				// a pool two deep for the breath, and a shallow one with a stone in its middle for the ice
				for (int x = 10; x <= 12; x++) for (int z = 10; z <= 12; z++) for (int y = Y - 1; y <= Y + 2; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
				for (int x = -14; x <= -6; x++) for (int z = -14; z <= -6; z++) lv.setBlock(new BlockPos(x, Y, z), Blocks.WATER.defaultBlockState(), 2);
				lv.setBlock(new BlockPos(-10, Y, -10), Blocks.STONE.defaultBlockState(), 2);
			});
			// breath: none needed from Nascent Soul
			root(server, "METAL", 4);
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.teleportTo(11.5, Y, 11.5); p.setAirSupply(100); });
			ctx.waitTicks(60);
			int air = server.computeOnServer(s -> ClientTests.player(s).getAirSupply());
			say("Nascent Soul under water: air %d of %d", air, 300);
			if (air < 300) fails.add("no breath needed from Nascent Soul");
			root(server, "METAL", 0);
			server.runOnServer(s -> ClientTests.player(s).setAirSupply(300));
			ctx.waitTicks(60);
			int mortal = server.computeOnServer(s -> ClientTests.player(s).getAirSupply());
			root(server, "WATER", 1);   // a water root at Qi Refining breathes as Qi Building: twice as long
			server.runOnServer(s -> ClientTests.player(s).setAirSupply(300));
			ctx.waitTicks(60);
			int water = server.computeOnServer(s -> ClientTests.player(s).getAirSupply());
			say("60 ticks under water: Qi Gathering lost %d air, a water root at Qi Refining %d", 300 - mortal, 300 - water);
			if (!(300 - water < (300 - mortal) * 0.7)) fails.add("a water root a realm ahead holds its breath longer");
			// fire
			root(server, "FIRE", 0);
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.teleportTo(0.5, Y + 1, 0.5); p.setHealth(20); p.igniteForSeconds(5); });
			ctx.waitTicks(60);
			float hp = server.computeOnServer(s -> ClientTests.player(s).getHealth());
			say("a fire root set alight: health %.1f, burning %s", hp, server.computeOnServer(s -> ClientTests.player(s).getRemainingFireTicks() > 0));
			if (hp < 20) fails.add("fire does not burn a fire root");
			// ice: water freezes underfoot
			root(server, "ICE", 2);
			server.runOnServer(s -> ClientTests.player(s).teleportTo(-9.5, Y + 1, -9.5));
			ctx.waitTicks(20);
			int ice = server.computeOnServer(s -> { int n = 0; for (int x = -14; x <= -6; x++) for (int z = -14; z <= -6; z++) if (s.overworld().getBlockState(new BlockPos(x, Y, z)).is(Blocks.FROSTED_ICE)) n++; return n; });
			say("an ice root by the water: %d blocks frozen", ice);
			if (ice < 5) fails.add("an ice root freezes the water underfoot");
			// earth
			root(server, "EARTH", 3);
			server.runOnServer(s -> ClientTests.player(s).teleportTo(0.5, Y + 1, 0.5));
			ctx.waitTicks(30);
			double[] earth = server.computeOnServer(s -> new double[]{ClientTests.player(s).getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), ClientTests.player(s).getAttributeValue(Attributes.BLOCK_BREAK_SPEED)});
			say("an earth root at Core Formation: knockback resistance %.2f, digging x%.2f", earth[0], earth[1]);
			if (earth[0] < 0.2 || earth[1] < 1.3) fails.add("an earth root resists knockback and digs faster");
			// wind
			root(server, "WIND", 1);
			server.runOnServer(s -> ClientTests.player(s).teleportTo(0.5, Y + 25, 0.5));
			ctx.waitTicks(25);
			boolean slow = server.computeOnServer(s -> ClientTests.player(s).hasEffect(MobEffects.SLOW_FALLING));
			say("a wind root falling: slow falling %s", slow);
			if (!slow) fails.add("a wind root falls slowly");
			ctx.waitTicks(200);
			// lightning
			root(server, "LIGHTNING", 1);
			server.runOnServer(s -> ClientTests.player(s).teleportTo(0.5, Y + 1, 0.5));
			ctx.waitTicks(30);
			String li = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				var z = EntityTypes.ZOMBIE.create(s.overworld(), EntitySpawnReason.COMMAND);
				var pig = EntityTypes.PIG.create(s.overworld(), EntitySpawnReason.COMMAND);
				return ServerLogic.get(p).abil.known.contains("abil_lightning_step") + " " + Traits.lightning(z, p, 4) + " " + Traits.lightning(p, z, 4) + " " + Traits.lightning(pig, p, 4);
			});
			say("a lightning root: knows Lightning Step, blow on a zombie, blow from a zombie, blow on a pig: %s", li);
			if (!li.equals("true 8.0 2.0 4.0")) fails.add("a lightning root: Lightning Step and twice against the undead");
			// wood: heals in the sun (food below the game's own healing)
			root(server, "WOOD", 1);
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.getFoodData().setFoodLevel(10); p.setHealth(10); });
			ctx.waitTicks(80);
			float wood = server.computeOnServer(s -> ClientTests.player(s).getHealth());
			say("a wood root in the sun for 4 s: health 10 to %.1f", wood);
			if (wood < 11) fails.add("a wood root heals in sunlight");
			// the demonic path
			root(server, "METAL", 1);
			server.runOnServer(s -> ServerLogic.get(ClientTests.player(s)).sect = "poison");
			ctx.waitTicks(30);
			boolean nv = server.computeOnServer(s -> ClientTests.player(s).hasEffect(MobEffects.NIGHT_VISION) && Traits.demonic(ServerLogic.get(ClientTests.player(s))));
			say("a member of an unorthodox sect: demonic with night vision %s", nv);
			if (!nv) fails.add("the demonic path sees in the dark");
			server.runOnServer(s -> ServerLogic.get(ClientTests.player(s)).sect = null);
			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}
}
