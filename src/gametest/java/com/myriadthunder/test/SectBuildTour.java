package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.world.Residence;
import com.myriadthunder.world.SectBuild;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * Who may build in a sect (2.4.11, Daniel's rule; MT_TEST=build), lessons at the training ground (O34 to O38) and the
 * farmers (O32). Building: an outer disciple nowhere; an inner disciple inside their own room but not on its walls; an
 * elder anywhere but on the buildings; a grand elder anything. Lessons: at sunrise a disciple on the meditation field is
 * given a lesson by someone who outranks them, with one of Daniel's four boosts.
 */
final class SectBuildTour {
	private SectBuildTour() {}

	static void say(String f, Object... a) { System.out.println("[build] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site thunder(ServerPlayer p) { return Sites.homeOf(WorldData.get(p.level().getServer()), "thunder"); }

	static void rank(TestServerContext server, int rank) { ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = rank; }); }

	static boolean may(TestServerContext server, BlockPos at) { return ClientTests.fromPlayer(server, p -> SectBuild.why(p, at, true) == null); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode survival @p"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			int[] at = server.computeOnServer(s -> { WorldData.Site t = Sites.homeOf(WorldData.get(s), "thunder"); return new int[]{t.x, t.y, t.z}; });
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			rank(server, Data.RANK_OUTER);
			ClientTests.check(server.waitFor(s -> SectBuild.sample(Sites.homeOf(WorldData.get(s), "thunder"), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			BlockPos wall = ClientTests.fromPlayer(server, p -> SectBuild.sample(thunder(p), 0)), ground = ClientTests.fromPlayer(server, p -> SectBuild.sample(thunder(p), 1));
			ClientTests.check(ground != null, "an open path cell in the outer court");
			say("a building's wall at %s, a path at %s", wall.toShortString(), ground.toShortString());

			// outer disciple: nowhere
			ClientTests.check(!may(server, wall) && !may(server, ground), "an outer disciple may build nowhere in the sect");
			// inner disciple with a room: inside it yes (not its walls), outside no
			rank(server, Data.RANK_INNER);
			ClientTests.onPlayer(server, p -> Residence.issue(p, thunder(p), false));
			ctx.setScreen(() -> null);
			WorldData.Claim cl = ClientTests.fromPlayer(server, p -> Residence.of(WorldData.get(p.level().getServer()), p.getUUID()));
			ClientTests.check(cl != null && cl.key.equals("inner") && !cl.box.isEmpty(), "an inner room was claimed");
			int[] box = cl.box.get(0);
			BlockPos inRoom = new BlockPos(cl.bx, cl.by + 1, cl.bz);   // the air over the bed's head
			ClientTests.check(may(server, inRoom), "an inner disciple may build inside their own room");
			say("own room: box %d..%d %d..%d %d..%d", box[0], box[3], box[1], box[4], box[2], box[5]);
			ClientTests.check(may(server, new BlockPos(cl.bx, cl.by, cl.bz)), "and may move their own bed (furniture)");
			ClientTests.check(!may(server, ground) && !may(server, wall), "but not outside it");
			ClientTests.check(!may(server, new BlockPos(box[3] + 4, cl.by + 1, cl.bz)), "nor in the next bed's corner of the dormitory");
			// elder: anywhere but the buildings
			rank(server, Data.RANK_ELDER);
			ClientTests.check(may(server, ground) && !may(server, wall), "an elder may dig the paths but not take a building's wall");
			// grand elder: anything
			rank(server, Data.RANK_GRAND);
			ClientTests.check(may(server, ground) && may(server, wall), "a grand elder may change anything");
			// a visitor of another sect
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "sword"; c.rank = Data.RANK_GRAND; });
			ClientTests.check(!may(server, ground), "a grand elder of another sect may not");

			// the farmers and the market's merchants stand at their posts
			ClientTests.check(server.waitFor(s -> Sites.homeOf(WorldData.get(s), "thunder").staffed == 2, 2400) >= 0, "the site was staffed");
			int[] staff = server.computeOnServer(s -> {
				WorldData.Site t = Sites.homeOf(WorldData.get(s), "thunder");
				int f = 0, m = 0, r = 0;
				for (Roster.Member q : t.roster) { if ("farmer".equals(q.role)) f++; if ("merchant".equals(q.role)) m++; if ("registrar".equals(q.role)) r++; }
				return new int[]{f, m, r, t.staffed};
			});
			say("staff: %d farmers, %d merchants, %d registrar, round %d", staff[0], staff[1], staff[2], staff[3]);
			ClientTests.check(staff[0] >= 2 && staff[1] == 8 && staff[3] == 2, "farmers and merchants were added to the roster");

			// a lesson at sunrise on the meditation field
			rank(server, Data.RANK_OUTER);
			int[] field = server.computeOnServer(s -> {
				// plan generation 9: lessons are held in the lesson pavilion; before it, on the meditation field
				for (WorldData.Zone z : Sites.homeOf(WorldData.get(s), "thunder").zones) if (z.name.startsWith("lesson_")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				for (WorldData.Zone z : Sites.homeOf(WorldData.get(s), "thunder").zones) if (z.name.equals("field")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return null;
			});
			ClientTests.check(field != null, "Thunder has a meditation field");
			server.runCommand("tp @p " + field[0] + " " + (field[1] + 1) + " " + field[2]);
			ctx.waitTicks(40);
			server.runCommand("time set 23900");
			server.runCommand("gamerule advance_time true");
			int got = server.waitFor(s -> ServerLogic.get(ClientTests.player(s)).lessonLeft > 0, 1200);
			server.runCommand("gamerule advance_time false");
			ClientTests.check(got >= 0, "a lesson began at sunrise for a disciple on the field");
			double[] l = ClientTests.fromPlayer(server, p -> { Cultivator c = ServerLogic.get(p); return new double[]{c.lessonMult, c.lessonLeft}; });
			String by = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).lessonBy);
			say("lesson from %s: x%.1f, %.0f s", by, l[0], l[1]);
			ClientTests.check((l[0] == 1.1 || l[0] == 1.2 || l[0] == 1.3 || l[0] == 1.5) && l[1] > 0 && l[1] <= 120, "one of Daniel's boosts, for at most two minutes");
			ClientTests.check(ClientTests.fromPlayer(server, p -> com.myriadthunder.core.Halls.lesson(ServerLogic.get(p)) == ServerLogic.get(p).lessonMult), "the boost is in the cultivation rate");
			ctx.setScreen(() -> null);
			ctx.waitTicks(60);
			ctx.takeScreenshot("lesson-field");
			// stepping off the field ends it
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 60) + " " + at[2]);
			ClientTests.check(server.waitFor(s -> ServerLogic.get(ClientTests.player(s)).lessonLeft == 0, 200) >= 0, "the lesson ends off the field");
			say("all build, staff and lesson checks passed");
		}
	}
}
