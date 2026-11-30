package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Duties;
import com.myriadthunder.core.Roster;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectRoutine;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sect daily life (2.4.56, MT_TEST=duty): a disciple on the night watch by a gate for a minute of its slot is paid once;
 * the next minute pays nothing more; a few of the roster keep the gates at night instead of sleeping.
 */
final class DutyTour {
	private DutyTour() {}

	static void say(String f, Object... a) { System.out.println("[duty] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String cmd : new String[]{"gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true", "effect give @p minecraft:slow_falling 900 0 true"}) server.runCommand(cmd);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.entry = 2; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> home(s).staffed == 2 && !home(s).zones.isEmpty(), 2400) >= 0, "the site was staffed");

			// a night on which the player keeps the watch, and a gate guard's post to keep it by
			long day = server.computeOnServer(s -> {
				int who = ClientTests.player(s).getUUID().hashCode();
				for (long d = 10; d < 20; d++) if (Duties.of(d, who, Data.RANK_OUTER) == Duties.Duty.WATCH) return d;
				return -1L;
			});
			ClientTests.check(day > 0, "a night of watch was found");
			int[] gate = server.computeOnServer(s -> {
				for (Roster.Member m : home(s).roster) if (!m.dead && "gate".equals(m.role) && m.hasPost) return new int[]{m.px, m.py, m.pz};
				return null;
			});
			ClientTests.check(gate != null, "a gate guard keeps a post");
			server.runCommand("time set " + (day * 24000L + Duties.WATCH_FROM + 200));
			server.runCommand("tp @p " + gate[0] + " " + gate[1] + " " + (gate[2] + 2));
			double m0 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
			ctx.waitTicks(20 * (Duties.NEED_SECONDS + 10));
			double m1 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
			ctx.waitTicks(20 * 30);
			double m2 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
			say("night watch: contribution %.0f, then %.0f, then %.0f", m0, m1, m2);
			ClientTests.check(m1 == m0 + Duties.MERIT && m2 == m1, "a minute of the night watch by a gate pays once");

			// the roster at night: most asleep, a few by the gates
			String night = server.computeOnServer(s -> {
				WorldData.Site h = home(s);
				long clock = s.overworld().getOverworldClockTime();
				int watch = 0, sleep = 0;
				for (Roster.Member m : h.roster) {
					if (m.dead || m.hasPost) continue;
					SectRoutine.Place pl = SectRoutine.place(h, m, new BlockPos(m.hx, m.hy, m.hz), null, 2, clock + 1000);
					if (pl == null) continue;
					if (pl.act() == Schedule.Act.WATCH) watch++;
					else if (pl.act() == Schedule.Act.SLEEP) sleep++;
				}
				return watch + " " + sleep;
			});
			say("the roster at night, on watch and asleep: %s", night);
			String[] n = night.split(" ");
			ClientTests.check(Integer.parseInt(n[0]) > 0 && Integer.parseInt(n[1]) > Integer.parseInt(n[0]), "a few keep the gates at night, the rest sleep");
			say("PASS");
		}
	}
}
