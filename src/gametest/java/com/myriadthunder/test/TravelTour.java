package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.45 (MT_TEST=travel): the capital's envoys (the orthodox in the Hall of Sects, the unorthodox in the chamber under
 * the market, reached by the drain grate); a carriage from an inn to a town found; the array from the capital to a sect's
 * gate and back; the dining table's plain bowl and finer meal.
 */
final class TravelTour {
	private TravelTour() {}

	static void say(String f, Object... a) { System.out.println("[travel] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site cap(MinecraftServer s) { for (WorldData.Site x : WorldData.get(s).sites) if ("capital".equals(x.kind)) return x; return null; }

	static WorldData.Site thunder(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	/** The index of the open talk's first option whose label starts so, or -1. */
	static int opt(ServerPlayer p, String start) {
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return -1;
		for (int i = 0; i < t.opts.size(); i++) if (t.opts.get(i).label().startsWith(start)) return t.opts.get(i).active() ? i : -2;
		return -1;
	}

	static String talkTo(ServerPlayer p, WorldData.Site s, String role) {
		for (Roster.Member m : s.roster) if (!m.dead && role.equals(m.role)) {
			Npc n = People.summon(p.level(), s, m, p.blockPosition().north(2));
			if (n == null) return "no body for " + role;
			SectLife.talk(p, n);
			return null;
		}
		return "no " + role + " in " + s.id;
	}

	static boolean built(WorldData.Site s, int x, int z) { return s.isBuilt(ChunkPos.pack(x >> 4, z >> 4)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			List<String> fails = new ArrayList<>();

			// 1. the capital: drawn, built round the market, its envoys at their posts
			int[] c0 = server.computeOnServer(s -> new int[]{cap(s).x, cap(s).y, cap(s).z, cap(s).planV});
			say("the capital at %d %d %d, plan generation %d", c0[0], c0[1], c0[2], c0[3]);
			server.runCommand("tp @p " + c0[0] + " " + (c0[1] + 30) + " " + c0[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> built(cap(s), cap(s).x - 17, cap(s).z + 17) && built(cap(s), cap(s).x, cap(s).z), 3600) >= 0, "the capital's market was built");
			ClientTests.check(server.waitFor(s -> cap(s).staffed == 2, 2400) >= 0, "the capital was staffed");
			ctx.waitTicks(60);
			String under = server.computeOnServer(s -> {
				WorldData.Site c = cap(s);
				var lv = s.overworld();
				int open = 0, below = 0, deep = 0;
				for (Roster.Member m : c.roster) if (m.role.startsWith("recruiter_")) {
					var k = com.myriadthunder.core.Sects.kind(m.role.substring(10));
					if (k == com.myriadthunder.core.Sects.Kind.UNORTHODOX) { below++; if (m.py < c.y - 10) deep++; } else open++;
				}
				boolean grate = lv.getBlockState(new BlockPos(c.x - 17, c.y - 1, c.z + 17)).getBlock() instanceof TrapDoorBlock;
				boolean floor = lv.getBlockState(new BlockPos(c.x, c.y - 17, c.z)).is(Blocks.POLISHED_ANDESITE);
				boolean air = lv.getBlockState(new BlockPos(c.x, c.y - 14, c.z)).isAir();
				return open + " " + below + " " + deep + " " + grate + " " + floor + " " + air + " " + (c.zone("undercity") != null);
			});
			say("envoys in the hall, unorthodox envoys, of them below the market; the grate, the chamber's floor and air, its zone: %s", under);
			if (!under.equals("6 4 4 true true true true")) fails.add("the capital's envoys and the chamber under the market: " + under);
			// a look into the chamber
			server.runCommand("tp @p " + (c0[0] - 8) + " " + (c0[1] - 16) + " " + c0[2] + " -90 10");
			ctx.waitTicks(60);
			ctx.takeScreenshot("travel-undercity");

			// 2. a carriage from the capital's inn to the nearest town found
			String carriage = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				WorldData.Site to = null;
				for (WorldData.Site x : WorldData.get(s).sites) if (x.parent == null && ("city".equals(x.kind) || "town".equals(x.kind)) && (to == null || Math.hypot(x.x - cap(s).x, x.z - cap(s).z) < Math.hypot(to.x - cap(s).x, to.z - cap(s).z))) to = x;
				if (to == null) return "no town";
				c.places.add(cap(s).id); c.places.add(to.id);
				p.getInventory().add(new ItemStack(Items.EMERALD, 64));
				String why = talkTo(p, cap(s), "innkeeper");
				if (why != null) return why;
				int i = opt(p, "A carriage to " + to.name);
				if (i < 0) return "no carriage offered (" + i + ")";
				SectLife.answer(p, i);
				double d = Math.hypot(p.getX() - to.x, p.getZ() - to.z);
				return d < 12 ? null : "set down " + Math.round(d) + " blocks from " + to.name;
			});
			say("carriage: %s", carriage == null ? "set down in the town" : carriage);
			if (carriage != null) fails.add("carriage: " + carriage);

			// 3. back to the capital, and the array to Azure Thunder's gate
			server.runCommand("tp @p " + c0[0] + " " + (c0[1] + 30) + " " + c0[2]);
			ctx.waitTicks(40);
			String there = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.known.add("thunder");
				p.getInventory().add(new ItemStack(Wares.CRYSTAL_ITEM[0], 64));
				String why = talkTo(p, cap(s), "recruiter_thunder");
				if (why != null) return why;
				int i = opt(p, "Take the array to");
				if (i < 0) return "no array offered (" + i + ")";
				SectLife.answer(p, i);
				double d = Math.hypot(p.getX() - thunder(s).x, p.getZ() - thunder(s).z);
				for (Roster.Member m : thunder(s).roster) if ("gate".equals(m.role) && m.hasPost) d = Math.min(d, Math.hypot(p.getX() - m.px, p.getZ() - m.pz));   // the nearest gate keeper
				return d < 8 ? null : "set down " + Math.round(d) + " blocks from the gate";
			});
			say("array to Thunder: %s", there == null ? "at the gate" : there);
			if (there != null) fails.add("array to the sect: " + there);
			ClientTests.check(server.waitFor(s -> thunder(s).homes, 2400) >= 0, "Thunder was housed");
			ctx.waitTicks(100);
			String back = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				String why = talkTo(p, thunder(s), "gate");
				if (why != null) return why;
				int i = opt(p, "Take the array to the capital");
				if (i < 0) return "no array back offered (" + i + ")";
				SectLife.answer(p, i);
				for (Roster.Member m : cap(s).roster) if ("recruiter_thunder".equals(m.role)) {
					double d = Math.hypot(p.getX() - m.px, p.getZ() - m.pz);
					return d < 8 ? null : "set down " + Math.round(d) + " blocks from the envoy";
				}
				return "no envoy";
			});
			say("array back: %s", back == null ? "by the envoy" : back);
			if (back != null) fails.add("array back: " + back);

			// 4. a dining table in Thunder: the plain bowl at any time, then a finer meal while full
			int[] t0 = server.computeOnServer(s -> new int[]{thunder(s).x, thunder(s).y, thunder(s).z});
			server.runCommand("tp @p " + t0[0] + " " + (t0[1] + 30) + " " + t0[2]);
			ctx.waitTicks(100);
			String meal = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.merit = 10000;
				BlockPos at = p.blockPosition().above(3);
				p.level().setBlock(at, V6Wares.DINING_TABLE.defaultBlockState(), 3);
				p.getFoodData().setFoodLevel(4);
				com.myriadthunder.Dining.eat(p, at, p.level().getBlockState(at));
				int i = opt(p, "A plain bowl");
				if (i < 0) return "no plain bowl (" + i + ")";
				SectLife.answer(p, i);
				if (p.getFoodData().getFoodLevel() < 20) return "the bowl did not fill (" + p.getFoodData().getFoodLevel() + ")";
				com.myriadthunder.Dining.eat(p, at, p.level().getBlockState(at));
				i = opt(p, "The hall's meal");
				if (i < 0) return "no hall's meal (" + i + ")";
				SectLife.answer(p, i);
				double m0 = c.mealMult;
				com.myriadthunder.Dining.eat(p, at, p.level().getBlockState(at));
				if (opt(p, "The hall's meal") != -2) return "the hall's meal is offered while full";
				i = opt(p, "Beast broth");
				if (i < 0) return "no finer meal while full (" + i + ")";
				double paid = c.merit;
				SectLife.answer(p, i);
				return c.mealMult > m0 && c.merit < paid ? null : "the finer meal did nothing (" + c.mealMult + ")";
			});
			say("dining: %s", meal == null ? "bowl, meal, finer meal" : meal);
			if (meal != null) fails.add("dining: " + meal);

			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}
}
