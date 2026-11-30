package com.myriadthunder.test;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Trials;
import com.myriadthunder.world.RankTrials;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Promotion trials (2.4.35, MT_TEST=trials): outer to inner by three pagoda phantoms in a row, with onlookers; a lost
 * duel for core waits three days, then is won; the trial by lightning for elder strikes where you stand; the leader's
 * own test for grand elder; the onlookers go back to their day when it ends.
 */
final class TrialTour {
	private TrialTour() {}

	static void say(String f, Object... a) { System.out.println("[trials] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static int rank(MinecraftServer s) { return ServerLogic.get(ClientTests.player(s)).rank; }

	static String gate(MinecraftServer s) { String g = Gates.gateName(ClientTests.player(s)); return g == null ? "-" : g; }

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
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.r = 7; c.meritEarned = 1e6; c.merit = 1e6; });
			int[] at = server.computeOnServer(s -> { var z = home(s).zone("arena"); return z == null ? new int[]{home(s).x, 100, home(s).z} : new int[]{z.cx(), z.y0 + 1, z.cz()}; });
			say("arena at %d %d %d", at[0], at[1], at[2]);
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> home(s).staffed == 2, 2400) >= 0, "the site was staffed");
			server.runCommand("tp @p " + at[0] + " " + at[1] + " " + at[2]);
			ctx.waitTicks(200);
			try { server.waitFor(s -> { for (var e : s.overworld().getAllEntities()) if (e instanceof com.myriadthunder.creature.Npc n && home(s).id.equals(n.site) && n.distanceToSqr(at[0], at[1], at[2]) < 56 * 56) return true; return false; }, 1200); }
			catch (AssertionError e) { say("no one near the arena yet"); }

			String near = server.computeOnServer(s -> {
				int all = 0, ours = 0;
				for (var e : s.overworld().getAllEntities()) if (e instanceof com.myriadthunder.creature.Npc n && n.distanceToSqr(at[0], at[1], at[2]) < 96 * 96) { all++; if ("thunder".equals(n.site) || home(s).id.equals(n.site)) ours++; }
				return all + " npcs near, " + ours + " of the sect; arena zone " + (home(s).zone("arena") != null) + ", site id " + home(s).id;
			});
			say("%s", near);
			// 1. outer to inner: three phantoms in a row, watched
			server.runOnServer(s -> RankTrials.begin(ClientTests.player(s), home(s)));
			ctx.waitTicks(5);
			String g1 = server.computeOnServer(TrialTour::gate);
			int watching = server.computeOnServer(s -> RankTrials.onlookers(ClientTests.player(s)));
			say("pagoda run: %s, %d onlookers", g1, watching);
			ClientTests.check(g1.contains("1"), "the pagoda run begins with phantom 1 (" + g1 + ")");
			ClientTests.check(watching > 0, "sect members come to watch");
			ctx.waitTicks(200);
			ctx.takeScreenshot("trial-onlookers");
			for (int i = 0; i < 3; i++) {
				String g = server.computeOnServer(TrialTour::gate);
				ClientTests.check(g.contains(String.valueOf(i + 1)), "phantom " + (i + 1) + " stands (" + g + ")");
				server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
				ctx.waitTicks(Trials.PAGODA_BREATH + 10);
			}
			ClientTests.check(server.computeOnServer(TrialTour::rank) == Data.RANK_INNER, "three phantoms make an inner disciple");

			// 2. inner to core: a lost duel waits three days
			server.runOnServer(s -> RankTrials.begin(ClientTests.player(s), home(s)));
			ctx.waitTicks(5);
			String g2 = server.computeOnServer(TrialTour::gate);
			say("core duel: %s", g2);
			ClientTests.check(!g2.equals("-"), "the core duel begins");
			server.runOnServer(s -> Gates.settle(ClientTests.player(s), false));
			ctx.waitTicks(5);
			server.runOnServer(s -> RankTrials.begin(ClientTests.player(s), home(s)));
			ctx.waitTicks(5);
			ClientTests.check(server.computeOnServer(TrialTour::gate).equals("-") && server.computeOnServer(TrialTour::rank) == Data.RANK_INNER, "a lost trial cannot be taken again the same day");
			ctx.setScreen(() -> null);
			server.runOnServer(s -> ServerLogic.get(ClientTests.player(s)).trialFail -= Trials.RETRY_DAYS);
			server.runOnServer(s -> RankTrials.begin(ClientTests.player(s), home(s)));
			ctx.waitTicks(5);
			server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
			ctx.waitTicks(5);
			ClientTests.check(server.computeOnServer(TrialTour::rank) == Data.RANK_CORE, "three days on, the duel won makes a core disciple");

			// 3. core to elder: the trial by lightning strikes where you stand
			server.runCommand("effect clear @p");
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.setHealth(p.getMaxHealth()); RankTrials.begin(p, home(s)); });
			ctx.waitTicks(5);
			String g3 = server.computeOnServer(TrialTour::gate);
			say("lightning: %s", g3);
			ClientTests.check(!g3.equals("-"), "the trial by lightning begins");
			ctx.waitTicks(30);
			ctx.takeScreenshot("trial-lightning-mark");
			ctx.waitTicks(70);
			float hp = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return p.getHealth() / p.getMaxHealth(); });
			say("health after standing still: %.2f", hp);
			ClientTests.check(hp < 0.95f, "standing still, the bolt strikes you");
			ctx.takeScreenshot("trial-lightning");
			server.runOnServer(s -> Gates.settleStorm(ClientTests.player(s), true));
			ctx.waitTicks(5);
			ClientTests.check(server.computeOnServer(TrialTour::rank) == Data.RANK_ELDER, "the lightning stood makes an elder");

			// 4. elder to grand elder: the sect leader's own test
			server.runOnServer(s -> RankTrials.begin(ClientTests.player(s), home(s)));
			ctx.waitTicks(5);
			String g4 = server.computeOnServer(TrialTour::gate);
			say("the leader's test: %s", g4);
			ClientTests.check(!g4.equals("-"), "the leader's test begins");
			server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
			ctx.waitTicks(45);
			ClientTests.check(server.computeOnServer(TrialTour::rank) == Data.RANK_GRAND, "the leader's test won makes a grand elder");
			ClientTests.check(server.computeOnServer(s -> RankTrials.onlookers(ClientTests.player(s))) == 0, "the onlookers go back to their day");
			say("PASS");
		}
	}
}
