package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.world.Director;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The Encounter Director in a real world. Run with MT_TEST=director. It raises every kind of encounter beside
 * the player, takes a picture of each, and runs {@link Director#selfTest}: markers answered and run out,
 * eleven hours of looks timed, and a skirmish at the nearest camp.
 */
final class DirectorTour {
	private DirectorTour() {}

	static void run(ClientGameTestContext ctx) {
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(10));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "gamemode creative @p"}) WorldTour.server.runCommand(c);
			int sited = WorldTour.server.waitFor(s -> WorldData.get(s).placed, 2400);
			ClientTests.check(sited >= 0, "the world was sited");
			WorldTour.hud(false);
			// beside the nearest camp of a sect with a rival, so that a skirmish can be tried too
			WorldData.Site camp = WorldTour.server.computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				WorldData.Site best = null;
				for (WorldData.Site x : WorldData.get(s).sites) if (x.kind.equals("camp") && x.sect != null && (best == null || x.dist(p.getX(), p.getZ()) < best.dist(p.getX(), p.getZ()))) best = x;
				return best;
			});
			if (camp != null) {
				int cx = camp.x + 60, cz = camp.z + 60;
				WorldTour.server.runCommand("tp @p " + cx + " " + (camp.y + 60) + " " + cz);
				ctx.waitTicks(400);
				int top = WorldTour.server.computeOnServer(s -> s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, cx, cz));
				WorldTour.server.runCommand("tp @p " + cx + " " + (top + 1) + " " + cz);
				ctx.waitTicks(100);
			}
			double[] back = WorldTour.server.computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().get(0); return new double[]{p.getX(), p.getY(), p.getZ()}; });
			double backX = back[0], backY = back[1], backZ = back[2];
			List<com.myriadthunder.world.DirectorCore.Marker> stood = WorldTour.server.computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				List<com.myriadthunder.world.DirectorCore.Marker> ms = new java.util.ArrayList<>();
				for (Hooks.EncounterKind k : Hooks.EncounterKind.values()) { var m = Director.force(p, k, false); if (m != null) ms.add(m); }
				return ms;
			});
			System.out.println("[director] " + stood.size() + " encounters raised for the pictures");
			// a picture of each from six blocks in front of it, as a spectator, and of the first from further off
			WorldTour.server.runCommand("gamemode spectator @p");
			int n = 0;
			for (com.myriadthunder.world.DirectorCore.Marker m : stood) {
				double yaw = Director.yaw(m), fx = -Math.sin(Math.toRadians(yaw)), fz = Math.cos(Math.toRadians(yaw));
				if (n == 0) {
					WorldTour.server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f 6", m.x + 0.5 + 15 * fx, m.y + 2.2, m.z + 0.5 + 15 * fz, yaw + 180));
					ctx.waitTicks(60);
					ctx.takeScreenshot("e00-from-fifteen-blocks");
				}
				WorldTour.server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f 12", m.x + 0.5 + 6 * fx, m.y + 1.9, m.z + 0.5 + 6 * fz, yaw + 180));
				ctx.waitTicks(60);
				ctx.takeScreenshot(String.format("e%02d-%s", ++n, m.kind.toLowerCase(java.util.Locale.ROOT).replace('_', '-')));
			}
			WorldTour.server.runCommand("tp @p " + backX + " " + backY + " " + backZ);
			WorldTour.server.runCommand("gamemode creative @p");
			ctx.waitTicks(60);
			List<String> lines = WorldTour.server.computeOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().get(0);
				for (com.myriadthunder.world.DirectorCore.Marker m : new java.util.ArrayList<>(WorldData.get(s).director.get(p.getStringUUID()).live)) Director.done(p, m.id);
				return Director.selfTest(p);
			});
			boolean ok = true;
			for (String l : lines) { System.out.println("[director] " + l); if (l.startsWith("FAIL")) ok = false; }
			ClientTests.check(ok, "the Encounter Director keeps its promises in the world");
			WorldTour.hud(true);
		}
	}
}
