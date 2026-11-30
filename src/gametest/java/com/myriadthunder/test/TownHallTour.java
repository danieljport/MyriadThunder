package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerLevel;

/**
 * (MT_TEST=townhall, MT_SEED, MT_TOWN) 2.5.1.4: the Town hall of a ward town of plan generation 19, drawn for real and walked through
 * with the camera: the reception, the great hall, the lord's office, both corridors and each of the twelve rooms.
 */
final class TownHallTour {
	private TownHallTour() {}

	static void say(String f, Object... a) { System.out.println("[townhall] " + String.format(java.util.Locale.ROOT, f, a)); }

	/** u0, v0, u1, v1, door on the south wall. Names as in TownHalls. */
	static final Object[][] ROOMS = {
		{0, 0, 7, 9, true, "records"}, {9, 0, 16, 9, true, "financier"}, {18, 0, 25, 9, true, "treasury"},
		{0, 15, 7, 26, false, "clerks"}, {9, 15, 16, 26, false, "westmeet"}, {18, 15, 25, 26, false, "petitions"},
		{49, 0, 56, 9, true, "envoys"}, {58, 0, 65, 9, true, "guests"}, {67, 0, 74, 9, true, "magistrate"},
		{49, 15, 56, 26, false, "watch"}, {58, 15, 65, 26, false, "eastmeet"}, {67, 15, 74, 26, false, "works"}};

	static void run(ClientGameTestContext ctx) {
		String seed = TownEdgeTour.env("MT_SEED", "myriad thunder"), want = TownEdgeTour.env("MT_TOWN", "Anping");
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed(seed)).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode spectator @p"}) server.runCommand(c);
			ctx.runOnClient(mc -> mc.options.renderDistance().set(4));
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			String id = server.computeOnServer(s -> {
				for (WorldData.Site o : WorldData.get(s).sites) if ((o.kind.equals("city") || o.kind.equals("capital")) && (o.id.equals(want) || o.name.contains(want))) return o.id;
				return "";
			});
			ClientTests.check(!id.isEmpty(), "no town matching " + want);
			int[] at = server.computeOnServer(s -> { WorldData.Site t = WorldData.get(s).site(id); return new int[]{t.x, t.y, t.z, t.planV, t.size}; });
			say("town %s at %d %d %d, plan %d, size %d", id, at[0], at[1], at[2], at[3], at[4]);
			// the hall stands at x -132 to -40 and z -134 to -60 of a town; force its chunks
			server.runCommand(String.format("tp @p %d %d %d", at[0] - 86, at[1] + 40, at[2] - 110));
			int cx0 = (at[0] - 140) >> 4, cx1 = (at[0] - 30) >> 4, cz0 = (at[2] - 140) >> 4, cz1 = (at[2] - 55) >> 4;
			server.runOnServer(s -> { ServerLevel lv = s.overworld(); for (int cz = cz0; cz <= cz1; cz++) for (int cx = cx0; cx <= cx1; cx++) { lv.setChunkForced(cx, cz, true); lv.getChunk(cx, cz); } });
			int[] hall = null;
			for (int round = 0; round < 300 && hall == null; round++) {
				ctx.waitTicks(40);
				hall = server.computeOnServer(s -> {
					WorldData.Site t = WorldData.get(s).site(id);
					for (WorldData.Zone z : t.zones) if (z.name.equals("townhall")) return new int[]{z.x0, z.y0, z.z0, z.x1, z.z1};
					return null;
				});
				if (round % 5 == 0) say("waiting for the hall: %d draws pending, zone %s", server.computeOnServer(s -> Sites.pending()), hall == null ? "none" : "found");
			}
			ClientTests.check(hall != null, "the town hall zone was drawn");
			// the hall's own chunks built: wait for the draw queue to run dry a while
			for (int round = 0, quiet = 0; round < 200 && quiet < 4; round++) { ctx.waitTicks(40); quiet = server.computeOnServer(s -> Sites.pending()) == 0 ? quiet + 1 : 0; }
			ctx.waitTicks(60);
			double ox = hall[0] + 1, oz = hall[2] + 1, fy = hall[1];
			say("hall inside from %.0f %.0f, floor %.0f", ox, oz, fy);
			TownEdgeTour.shot(ctx, server, "0-outside", hall[0] + 38, fy + 10, hall[4] + 28, 180, 12, 60);
			// u, v, yaw (0 south, 90 west, 180 north, 270 east), pitch
			double[][] views = {
				{37.5, 25.5, 180, 6}, {37.5, 18.5, 0, 6}, {37.5, 16.5, 180, 8}, {37.5, 8.5, 0, 8}, {37.5, 4.5, 180, 8}, {37.5, 1.5, 0, 10},
				{22.5, 12.5, 90, 4}, {50.5, 12.5, 270, 4}, {30.5, 12.5, 270, 12}, {44.5, 12.5, 90, 12}};
			String[] names = {"reception-in", "reception-out", "great-north", "great-south", "lord-north", "lord-south", "corridor-w", "corridor-e", "great-east", "great-west"};
			for (int i = 0; i < views.length; i++) TownEdgeTour.shot(ctx, server, (i + 1) + "-" + names[i], ox + views[i][0], fy + 1, oz + views[i][1], (float) views[i][2], (float) views[i][3], 20);
			int n = 11;
			for (Object[] r : ROOMS) {
				boolean south = (Boolean) r[4];
				double u = (Integer) r[0] + 3.5, v = south ? (Integer) r[3] - 0.5 : (Integer) r[1] + 0.5;
				TownEdgeTour.shot(ctx, server, (n++) + "-room-" + r[5], ox + u, fy + 1, oz + v, south ? 180 : 0, 14, 20);
			}
		}
	}
}
