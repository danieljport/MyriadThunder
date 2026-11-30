package com.myriadthunder.test;

import com.myriadthunder.Net;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.client.UiProbe;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Disclosure;
import com.myriadthunder.core.Entry;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.StartTown;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * 2.5.1.5 (MT_TEST=start): a new character, who begins at once as a player does, is set down in front of the fountain or the
 * town hall of a town with sect offices, picked by chance, once it is built, wakes there if they fall, and is never moved
 * again in that life; one who has settled is not moved at all; a new life (old age, ascension) is set down by chance again; and
 * the Body section appears the moment they are measured, even when the body is still asleep.
 */
final class StartTour {
	private StartTour() {}

	/** The most seconds the move may take from the creation screen opening: measured 9 s here (7 of them the world being sited); with the town's plan drawn behind the sects' it was 41 to 47 s. */
	static final double START_SECONDS = 25;
	/** The most seconds a new life may take to be set down in a town (a town far off has its land loaded and built first). */
	static final double LIFE_SECONDS = 120;

	static void say(String f, Object... a) { System.out.println("[start] " + String.format(java.util.Locale.ROOT, f, a)); }

	static ServerPlayer player(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

	/** 1: in a fountain's market, on the paving; 2: in front of the town hall's door, on the paving; 0: neither. */
	static int where(WorldData.Site t, int x, int y, int z) {
		for (WorldData.Zone m : t.zones) {
			boolean paved = y >= m.y0 - 1 && y <= m.y0 + 2;
			if (m.name.equals("market") && x >= m.x0 && x <= m.x1 && z >= m.z0 && z <= m.z1 && paved) return 1;
			if (m.name.equals("townhall") && x >= m.x0 && x <= m.x1 && z > m.z1 && z <= m.z1 + StartTown.FRONT + 4 && paved) return 2;
		}
		return 0;
	}

	/** After a move: {town has offices, where, spawn is forced and here, faces the way set, in a town}, all as 0 or 1 but where. */
	static int[] checkMove(net.minecraft.server.MinecraftServer s) {
		ServerPlayer p = player(s);
		WorldData d = WorldData.get(s);
		WorldData.Site t = StartTown.chosen(p, d);
		if (t == null) return new int[]{-1, 0, 0, 0, 0};
		ServerPlayer.RespawnConfig rc = p.getRespawnConfig();
		boolean wakes = rc != null && rc.forced() && rc.respawnData().pos().equals(p.blockPosition());
		int[] sp = StartTown.spot(t, ServerLogic.live(p).startRoll);
		double turn = Math.abs(((p.getYRot() - sp[3] + 540) % 360) - 180);
		return new int[]{StartTown.hasOffices(t) ? 1 : 0, where(t, p.getBlockX(), p.getBlockY(), p.getBlockZ()), wakes ? 1 : 0, turn <= 2 ? 1 : 0, StartTown.inTown(p) ? 1 : 0};
	}

	static void run(ClientGameTestContext ctx) {
		StartTown.rng = new Random(20261127);   // the dice are fixed for the tour, so that a failure can be run again (the world's seed is fixed too)
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ClientTests.check(StartTown.enabled, "the move is on for this tour");
			ctx.waitForScreen(CultivationScreen.class);   // the creation screen: the character has not begun
			long opened = System.nanoTime();   // the clock for how long the town takes (the character joined a moment before)
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			// 1. a new character is marked, and each way of having settled makes them not new
			ClientTests.check(server.computeOnServer(s -> { ServerPlayer p = player(s); Cultivator c = ServerLogic.get(p); return StartTown.waiting(c) && StartTown.fresh(p, c); }), "a new character is marked to be set down and is new");
			boolean settled = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				Cultivator c = ServerLogic.get(p);
				boolean ok = true;
				c.lives = 2; ok &= StartTown.fresh(p, c); c.sect = "thunder"; ok &= !StartTown.fresh(p, c); c.sect = null; c.lives = 1;   // a new life is new, in a sect it is not
				c.sect = "thunder"; ok &= !StartTown.fresh(p, c); c.sect = null;         // in a sect
				double ps = c.playSec; c.playSec = 1000; ok &= !StartTown.fresh(p, c); c.lives = 2; ok &= !StartTown.fresh(p, c); c.lives = 1; c.playSec = ps;   // a life some minutes old
				p.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(Level.OVERWORLD, p.blockPosition(), 0f, 0f), false), false);
				ok &= !StartTown.fresh(p, c);                                            // a first life with a bed
				c.lives = 2; ok &= StartTown.fresh(p, c); c.lives = 1;                   // but a new life is new, bed or no bed
				p.setRespawnPosition(null, false);
				return ok && StartTown.fresh(p, c);
			});
			ClientTests.check(settled, "a first life with a bed, a sect member and an old life are not new; a new life is, bed or no bed");
			// a character who dies while the town is built has not settled: the wait is paused, neither ended nor run on (one server task, so no tick falls between)
			boolean paused = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				Cultivator c = ServerLogic.get(p);
				int before = ServerLogic.live(p).startWait;
				float health = p.getHealth();
				p.setHealth(0f);
				boolean dead = !p.isAlive();
				StartTown.tick(p, c);
				p.setHealth(health);
				return dead && StartTown.waiting(c) && ServerLogic.live(p).startWait == before;
			});
			ClientTests.check(paused, "a dead character is still waiting when the second comes round (the wait neither ends nor runs)");
			// 2. they begin at once, as a player does, and are set down when the town is built
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(10);
			ctx.setScreen(() -> null);
			int waited = server.waitFor(s -> !StartTown.waiting(ServerLogic.get(player(s))), 20 * 240);
			double secs = (System.nanoTime() - opened) / 1e9;
			say("set down %.1f s after the creation screen opened (%d ticks after Begin)", secs, waited);
			// the town's plan is drawn before any other place's is asked for (Sites.FIRST); behind the sects' it took 41 to 64 s
			ClientTests.check(secs < START_SECONDS, "the new character is set down within " + START_SECONDS + " s of joining (" + secs + " s)");
			ClientTests.check(waited >= 0, "the new character was dealt with within 240 seconds");
			int[] r = server.computeOnServer(s -> {
				ServerPlayer p = player(s);
				WorldData d = WorldData.get(s);
				WorldData.Site t = StartTown.chosen(p, d);
				int[] m = checkMove(s);
				net.minecraft.core.BlockPos sp = s.overworld().getRespawnData().pos();
				return new int[]{m[0], m[1], m[2], m[3], m[4], p.getBlockX(), p.getBlockY(), p.getBlockZ(), t == null ? 0 : t.x, t == null ? 0 : t.z, sp.getX(), sp.getZ(),
					Codex.flag(ServerLogic.get(p), "start.done") ? 1 : 0, t == null ? 0 : com.myriadthunder.world.TownWards.kind(t)};
			});
			ClientTests.check(r[0] != -1, "the world has a town with sect offices to begin in");
			say("at %d %d %d, town middle %d %d, world spawn %d %d, kind %d, place %s", r[5], r[6], r[7], r[8], r[9], r[10], r[11], r[13], r[1] == 1 ? "fountain" : r[1] == 2 ? "town hall" : "elsewhere");
			ClientTests.check(r[0] == 1, "the town keeps sect offices");
			ClientTests.check(r[1] != 0, "set down in front of a fountain or the town hall, on the paving");
			ClientTests.check(r[2] == 1, "the character wakes there if they fall (a forced respawn point where they stand)");
			ClientTests.check(r[3] == 1, "set down looking at the fountain or the town hall");
			ClientTests.check(r[12] == 1, "it is done once");
			ClientTests.check(r[4] == 1, "the creation message of a character in the town names its sect offices");
			ClientTests.check(Math.hypot(r[8] - r[10], r[9] - r[11]) > 100, "the town is not at the world's spawn");
			ctx.waitTicks(60);
			ctx.takeScreenshot("start-01-square");
			// 3. begun, unmeasured, and not moved again
			ClientTests.check(server.computeOnServer(s -> { Cultivator c = ServerLogic.get(player(s)); return c.created && Entry.unread(c) && !Disclosure.shown(c, "body"); }), "a begun character is unmeasured and has not met the Body section");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(25);
			ClientTests.check(!ctx.computeOnClient(mc -> UiProbe.tabs().contains("body")), "the K screen does not list Body before the measuring");
			ctx.waitTicks(60);
			ClientTests.check(server.computeOnServer(s -> player(s).getBlockX() == r[5] && player(s).getBlockZ() == r[7]), "the character stays where they were set down");
			// 4. measured: the Body section is met at once, though the body is still asleep
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(player(s)); c.physDormant = true; Entry.measure(c); });
			ClientTests.check(server.waitFor(s -> Disclosure.shown(ServerLogic.get(player(s)), "body"), 100) >= 0, "being measured shows the Body section");
			ctx.waitTicks(70);   // the full view comes every two seconds while the screen is open
			ClientTests.check(ctx.computeOnClient(mc -> UiProbe.tabs().contains("body")), "the K screen lists Body once measured");
			ctx.takeScreenshot("start-02-body-listed");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.BODY));
			ctx.waitTicks(25);
			ctx.takeScreenshot("start-03-body");
			ctx.setScreen(() -> null);
			// 5. the Codex key has no default: K is the only key the screens need
			ClientTests.check(ctx.computeOnClient(mc -> UiProbe.codexKeyUnbound()), "the Codex key has no default");
			// 6. by chance: the town and the place in it are drawn from every town with sect offices, and from every place in it
			ClientTests.check(server.waitFor(s -> StartTown.towns(WorldData.get(s)).stream().filter(Sites::ready).count() >= 3, 20 * 240) >= 0, "three towns with sect offices are drawn");
			int[] v = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				Random dice = new Random(5);
				Set<String> ids = new HashSet<>();
				for (int i = 0; i < 60; i++) ids.add(StartTown.choose(d, dice).id);
				WorldData.Site t = StartTown.chosen(player(s), d);
				Set<String> spots = new HashSet<>();
				int fountain = 0, hall = 0, fits = 1;
				for (int i = 0; i < 240; i++) {
					int[] a = StartTown.spot(t, dice.nextInt());
					int wh = where(t, a[0], a[1], a[2]);
					if (wh == 0) fits = 0;
					if (wh == 1) fountain++;
					if (wh == 2) hall++;
					spots.add(a[0] + "," + a[2]);
				}
				return new int[]{ids.size(), spots.size(), fountain, hall, fits};
			});
			say("60 draws gave %d different towns; %d different places in the first town (fountain %d, hall %d of 240 rolls)", v[0], v[1], v[2], v[3]);
			ClientTests.check(v[0] >= 2, "the town is drawn by chance (60 draws gave " + v[0] + " different towns)");
			ClientTests.check(v[4] == 1, "every place that can be drawn is on the paving of a market or in front of the town hall");
			ClientTests.check(v[2] > 0 && v[3] > 0 && v[1] >= 4, "both the fountain and the town hall are drawn, from several sides (" + v[1] + " places)");
			// 7. a new life (ascension, then old age works the same way) is set down by chance again, every time
			for (int life = 2; life <= 3; life++) {
				final int n = life;
				long born = System.nanoTime();
				server.runOnServer(s -> { ServerPlayer p = player(s); Cultivator c = ServerLogic.get(p); c.ascended = true; ServerLogic.action(p, new Net.Action("rebirth", "", 0)); });
				ClientTests.check(server.computeOnServer(s -> { Cultivator c = ServerLogic.get(player(s)); return c.lives == n && !c.created && StartTown.waiting(c); }), "life " + n + " has begun and waits to be set down");
				int took = server.waitFor(s -> !StartTown.waiting(ServerLogic.get(player(s))), 20 * 240);
				double lsecs = (System.nanoTime() - born) / 1e9;
				int[] m = server.computeOnServer(s -> checkMove(s));
				say("life %d set down %.1f s after it began; town offices %d, place %d, spawn %d, faces %d", n, lsecs, m[0], m[1], m[2], m[3]);
				ClientTests.check(took >= 0 && lsecs < LIFE_SECONDS, "life " + n + " is set down within " + LIFE_SECONDS + " s (" + lsecs + " s)");
				ClientTests.check(m[0] == 1 && m[1] != 0, "life " + n + " is in front of a fountain or the town hall of a town with sect offices");
				ClientTests.check(m[2] == 1 && m[3] == 1, "life " + n + " has its spawn there and looks at it");
				ClientTests.check(server.computeOnServer(s -> { Cultivator c = ServerLogic.get(player(s)); return c.lives == n && Codex.flag(c, "start.done." + n); }), "life " + n + " is done once");
			}
			// 8. pictures of the two kinds of place, in the first town that has a town hall
			int[][] views = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				for (WorldData.Site t : StartTown.towns(d)) {
					if (!Sites.ready(t) || t.zone("townhall") == null) continue;
					Random dice = new Random(9);
					int[] f = null, h = null;
					for (int i = 0; i < 200 && (f == null || h == null); i++) {
						int[] a = StartTown.spot(t, dice.nextInt());
						int wh = where(t, a[0], a[1], a[2]);
						if (wh == 1 && f == null) f = a;
						if (wh == 2 && h == null) h = a;
					}
					if (f != null && h != null) return new int[][]{f, h};
				}
				return null;
			});
			ClientTests.check(views != null, "a town with a fountain and a town hall to take pictures of");
			String[] names = {"start-04-fountain", "start-05-hall"};
			ctx.setScreen(() -> null);   // the creation screen of the new life is open
			for (int k = 0; k < 2; k++) {
				int[] a = views[k];
				server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %d %d %d %d 0", a[0], a[1] + 1, a[2], a[3]));
				ctx.waitTicks(200);   // the land about is loaded and built
				ctx.takeScreenshot(names[k]);
			}
			say("ok");
		}
	}
}
