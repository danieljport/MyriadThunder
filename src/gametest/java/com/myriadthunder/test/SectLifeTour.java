package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Life in the sect (2.4.12, feature 7; MT_TEST=life). At Thunder: the evening lecture of a lecture day, heard to the
 * end in the main hall, gives the insight boost; at night the disciples lie on their own beds; at the morning meal
 * they are in their court's dining halls.
 */
final class SectLifeTour {
	private SectLifeTour() {}

	static void say(String f, Object... a) { System.out.println("[life] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site thunder(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	/** Thunder's people in the world now. */
	static List<Npc> people(MinecraftServer s) {
		String id = thunder(s).id;
		List<Npc> l = new ArrayList<>();
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n && id.equals(n.site) && n.isAlive()) l.add(n);
		return l;
	}

	/** How many of Thunder's people are doing a thing, and how many of those stand inside a zone of a kind. */
	static int[] doing(TestServerContext server, Schedule.Act a, String zone) {
		return server.computeOnServer(s -> {
			int n = 0, in = 0;
			for (Npc p : people(s)) {
				if (p.act != a) continue;
				n++;
				for (WorldData.Zone z : thunder(s).zones) if (z.name.startsWith(zone) && z.inside(p.getBlockX(), p.getBlockY(), p.getBlockZ())) { in++; break; }
			}
			return new int[]{n, in, people(s).size()};
		});
	}

	static String census(MinecraftServer s) {
		java.util.Map<String, Integer> m = new java.util.TreeMap<>();
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n) m.merge(n.site + (n.act == null ? "" : ":" + n.act), 1, Integer::sum);
		return m + " player at " + ClientTests.player(s).blockPosition().toShortString() + " site " + thunder(s).id + " " + thunder(s).x + "," + thunder(s).z;
	}

	static String sleeper(MinecraftServer s) {
		for (Npc p : people(s)) if (p.act == Schedule.Act.SLEEP && p.home != null) return p.home.toShortString() + " " + s.overworld().getBlockState(p.home) + " below " + s.overworld().getBlockState(p.home.below()) + ", stands at " + p.blockPosition().toShortString();
		return "none";
	}

	/** Festival banners and lanterns standing within 64 blocks of the player. */
	static int[] decor(MinecraftServer s) {
		net.minecraft.core.BlockPos c = ClientTests.player(s).blockPosition();
		int b = 0, l = 0;
		for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(c.offset(-64, -20, -64), c.offset(64, 30, 64))) {
			var st = s.overworld().getBlockState(q);
			if (st.is(com.myriadthunder.V6Wares.FESTIVAL_BANNER)) b++;
			if (st.is(com.myriadthunder.V6Wares.FESTIVAL_LANTERN)) l++;
		}
		return new int[]{b, l};
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode creative @p"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_INNER; });
			int[] hall = server.computeOnServer(s -> {
				// plan generation 9: lectures are held in the lecture pavilion; before it, in the main hall
				for (WorldData.Zone z : thunder(s).zones) if (z.name.equals("lecture")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				for (WorldData.Zone z : thunder(s).zones) if (z.name.equals("hall")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return null;
			});
			int[] at = server.computeOnServer(s -> { WorldData.Site t = thunder(s); return new int[]{t.x, t.y, t.z}; });
			ClientTests.check(hall != null, "Thunder has a main hall");
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(thunder(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> thunder(s).staffed == 2, 2400) >= 0, "the site was staffed");
			// people appear only within 56 blocks of a player, where the sect's day has them now

			// the lecture: day 31 is a lecture day; in the hall from before it starts to after it ends
			server.runCommand("tp @p " + hall[0] + " " + hall[1] + " " + hall[2]);
			server.runCommand("time set " + (24000L * 31 + Schedule.LECTURE_AT - 300));
			server.runCommand("gamerule advance_time true");
			try { server.waitFor(s -> { for (Npc n : people(s)) if (n.act == Schedule.Act.LECTURE) return true; return false; }, 600); } catch (AssertionError e) { say("no one at the lecture"); }
			ctx.waitTicks(200);
			say("census: %s", server.computeOnServer(SectLifeTour::census));
			int[] lec = doing(server, Schedule.Act.LECTURE, "hall");
			say("at the lecture: %d of %d people, %d of them in the hall", lec[0], lec[2], lec[1]);
			ClientTests.check(lec[0] > 0, "disciples go to the lecture");
			ctx.setScreen(() -> null);
			ctx.takeScreenshot("life-lecture");
			int got = server.waitFor(s -> ServerLogic.get(ClientTests.player(s)).lectureLeft > 0, Schedule.LECTURE_LEN + 400);
			ClientTests.check(got >= 0, "a disciple who heard the whole lecture comprehends faster");
			double left = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).lectureLeft);
			say("lecture boost: x%.1f for %.0f s", Data.LECTURE_MULT, left);

			// the night: people on their own beds
			int[] dorm = server.computeOnServer(s -> {
				for (com.myriadthunder.core.Roster.Member m : thunder(s).roster) if (!m.dead && m.rank == Data.RANK_OUTER && !m.hasPost && m.role.isEmpty()) return new int[]{m.hx, m.hy, m.hz};
				return null;
			});
			server.runCommand("tp @p " + dorm[0] + " " + (dorm[1] + 1) + " " + dorm[2]);
			server.runCommand("time set " + (24000L * 32 + 19000));
			ctx.waitTicks(600);
			say("census: %s", server.computeOnServer(SectLifeTour::census));
			int[] sl = server.computeOnServer(s -> {
				int n = 0, b = 0;
				for (Npc p : people(s)) if (p.act == Schedule.Act.SLEEP) { n++; if (p.isSleeping()) b++; }
				return new int[]{n, b, people(s).size()};
			});
			say("at night: %d of %d to bed, %d lying down", sl[0], sl[2], sl[1]);
			say("a sleeper's home: %s", server.computeOnServer(SectLifeTour::sleeper));
			ClientTests.check(sl[0] > 0 && sl[1] > 0, "disciples sleep in their beds at night");
			int[] bed = server.computeOnServer(s -> {
				for (Npc p : people(s)) if (p.isSleeping()) return new int[]{p.getBlockX(), p.getBlockY(), p.getBlockZ()};
				return null;
			});
			// morning: they rise and go to the day's place
			server.runCommand("time set " + (24000L * 33 + 100));
			ctx.waitTicks(400);
			int still = server.computeOnServer(s -> { int n = 0; for (Npc p : people(s)) if (p.isSleeping()) n++; return n; });
			say("after dawn: %d still in bed", still);
			ClientTests.check(still == 0, "the sleepers rise at dawn");
			server.runCommand("time set " + (24000L * 32 + 19000));
			ctx.waitTicks(300);
			bed = server.computeOnServer(s -> {
				for (Npc p : people(s)) if (p.isSleeping()) return new int[]{p.getBlockX(), p.getBlockY(), p.getBlockZ()};
				return null;
			});
			if (bed != null) {
				server.runCommand("gamerule advance_time false");
				server.runCommand("tp @p " + (bed[0] + 2) + " " + (bed[1] + 1) + " " + (bed[2] + 2) + " facing " + bed[0] + " " + bed[1] + " " + bed[2]);
				ctx.waitTicks(60);
				ctx.takeScreenshot("life-sleep");
				server.runCommand("gamerule advance_time true");
			}

			// the morning meal (outer and inner disciples, not keepers of a post): in a dining hall
			int[] dining = server.computeOnServer(s -> {
				for (WorldData.Zone z : thunder(s).zones) if (z.name.startsWith("dining0")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return null;
			});
			ClientTests.check(dining != null, "Thunder has an outer dining hall");
			server.runCommand("tp @p " + dining[0] + " " + dining[1] + " " + dining[2]);
			server.runCommand("time set " + (24000L * 33 + 2400));
			ctx.waitTicks(700);
			say("census: %s", server.computeOnServer(SectLifeTour::census));
			int[] meal = doing(server, Schedule.Act.MEAL, "dining");
			say("at the meal: %d of %d people, %d of them in a dining hall", meal[0], meal[2], meal[1]);
			ClientTests.check(meal[0] > 0 && meal[1] > 0, "disciples eat in the dining halls");
			// Founding Day: the banners and lanterns of the poles near a player are swapped for the festival's, and put back after
			int[] pole = server.computeOnServer(s -> {
				com.myriadthunder.world.Blueprint b = Sites.plan(thunder(s));
				java.util.List<int[]> l = b == null ? null : b.posts.get("festival_banner");
				return l == null || l.isEmpty() ? null : l.get(l.size() / 2);
			});
			ClientTests.check(pole != null, "Thunder's banner poles have festival posts");
			server.runCommand("tp @p " + (pole[0] + 3) + " " + (pole[1] - 5) + " " + (pole[2] + 3));
			server.runCommand("time set " + (24000L * 35 + 1000));
			ctx.waitTicks(260);
			int[] deco = server.computeOnServer(SectLifeTour::decor);
			say("Founding Day: %d festival banners and %d lanterns up near the player", deco[0], deco[1]);
			ClientTests.check(deco[0] > 0 && deco[1] > 0, "festival decor is hung on Founding Day");
			server.runCommand("gamerule advance_time false");
			ctx.setScreen(() -> null);
			server.runCommand("tp @p " + (pole[0] + 6) + " " + (pole[1] - 4) + " " + (pole[2] + 6) + " facing " + pole[0] + " " + pole[1] + " " + pole[2]);
			ctx.waitTicks(60);
			ctx.takeScreenshot("life-festival");
			server.runCommand("time set " + (24000L * 36 + 1000));
			server.runCommand("gamerule advance_time true");
			ctx.waitTicks(260);
			int[] after = server.computeOnServer(SectLifeTour::decor);
			say("the day after: %d banners and %d lanterns left", after[0], after[1]);
			ClientTests.check(after[0] == 0 && after[1] == 0, "festival decor is taken down the day after");
			server.runCommand("gamerule advance_time false");
			say("all sect life checks passed");
		}
	}
}
