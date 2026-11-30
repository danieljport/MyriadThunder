package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.world.BlueprintPlot;
import com.myriadthunder.world.BlueprintSect;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Pictures of one sect's own layout on the showcase plot (Sonnet thread). Run with MT_TEST=assets MT_DEMO=1 MT_TOUR=layout
 * MT_DEMO_SECT=<sect id>: the gate, the plaza and its emblem, the landmark, the grand hall with its banner poles, the leader's court.
 */
final class LayoutTour {
	private LayoutTour() {}

	private static WorldData.Site at;
	private static BlueprintPlot plot;

	static void run(ClientGameTestContext ctx) {
		String id = System.getenv("MT_DEMO_SECT");
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(12));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "gamemode spectator @p", "effect give @p minecraft:night_vision infinite 0 true"}) WorldTour.server.runCommand(c);
			int sited = WorldTour.server.waitFor(s -> WorldData.get(s).placed && WorldData.get(s).site("demo_sect") != null, 2400);
			ClientTests.check(sited >= 0, "the showcase sect was sited (is MT_DEMO set?)");
			WorldTour.hud(false);
			at = WorldTour.site("demo_sect");
			plot = BlueprintSect.plot(at);
			java.util.List<WorldData.Zone> zones = WorldTour.server.computeOnServer(sv -> Sites.plan(at).zones);
			BlueprintPlot.Gate g = plot.gates.get(0);
			look(id + "-1-gate", 14, g.z() + 34, 12, 0, g.z() - 10, 3);
			part(id + "-2-plaza", zones, "plaza", 30, 24, 14);
			part(id + "-3-landmark", zones, "landmark", 38, 14, 10);
			part(id + "-4-hall", zones, "hall", 36, 12, 8);
			part(id + "-5-crown", zones, "crown", 32, 12, 6);
			part(id + "-6-leader", zones, "leader", 34, 14, 8);
			WorldTour.hud(true);
		}
	}

	/** MT_TOUR=camp: the Wandering Wind's great camp (a site of kind camp, size 1) from the gate side, the fire plaza, the felt hall and the yurts. */
	static void runCamp(ClientGameTestContext ctx) {
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(12));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "gamemode spectator @p", "effect give @p minecraft:night_vision infinite 0 true"}) WorldTour.server.runCommand(c);
			int sited = WorldTour.server.waitFor(s -> {
				WorldData d = WorldData.get(s);
				for (WorldData.Site x : d.sites) if (x.kind.equals("camp") && x.size == 1 && "wind".equals(x.sect)) return Sites.ready(x);
				return false;
			}, 6000);
			ClientTests.check(sited >= 0, "the Wandering Wind's great camp was sited");
			WorldTour.hud(false);
			WorldData.Site c = WorldTour.server.computeOnServer(s -> { for (WorldData.Site x : WorldData.get(s).sites) if (x.kind.equals("camp") && x.size == 1 && "wind".equals(x.sect)) return x; return null; });
			System.out.println("[tour] great camp at " + c.x + " " + c.y + " " + c.z);
			WorldTour.server.runCommand("tp @p " + c.x + " " + (c.y + 30) + " " + (c.z + 60));
			ctx.waitTicks(400);
			camp(c, "camp-1-gate", 0, 56, 14, 0, 0, 2);
			camp(c, "camp-2-fire", 12, 18, 9, 0, 0, 1);
			camp(c, "camp-3-hall", 0, 10, 14, 0, -22, 8);
			camp(c, "camp-4-yurts", -30, 24, 12, -22, -4, 2);
			camp(c, "camp-5-sky", 0, 70, 46, 0, 0, 0);
			WorldTour.hud(true);
		}
	}

	/**
	 * MT_TOUR=interiors MT_DEMO=1 MT_DEMO_SECT=<sect>: stand inside each stock building of the showcase sect, by its door, and look at its
	 * back wall (spectator, so the walls do not matter). One picture per building; MT_ONLY=a,b limits it to those zone names.
	 */
	static void runInteriors(ClientGameTestContext ctx) {
		String id = System.getenv("MT_DEMO_SECT");
		String only = System.getenv("MT_ONLY");
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(12));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "gamemode spectator @p", "effect give @p minecraft:night_vision infinite 0 true"}) WorldTour.server.runCommand(c);
			int sited = WorldTour.server.waitFor(s -> WorldData.get(s).placed && WorldData.get(s).site("demo_sect") != null, 2400);
			ClientTests.check(sited >= 0, "the showcase sect was sited (is MT_DEMO set?)");
			WorldTour.hud(false);
			at = WorldTour.site("demo_sect");
			plot = BlueprintSect.plot(at);
			java.util.List<WorldData.Zone> zones = WorldTour.server.computeOnServer(sv -> Sites.plan(at).zones);
			// zone name, camera height above the floor, how far in from the door, height looked at
			Object[][] list = {
				{"mission", 3.0, 3, 2.0}, {"shrine", 3.0, 3, 2.0}, {"vault", 3.0, 3, 2.0}, {"alchemy", 3.5, 3, 2.0}, {"forge", 3.5, 3, 2.0},
				{"hall", 4.0, 7, 4.0}, {"leader", 4.0, 4, 2.0}, {"grand0", 3.0, 3, 2.0}, {"seclusion1", 2.6, 2, 1.5}, {"coreyard0", 3.0, 3, 2.0},
				{"innerrooms", 3.0, 3, 2.0}, {"dining0", 3.0, 3, 2.0}, {"peak0", 3.5, 4, 2.0}, {"veinrooms", 4.0, 4, 2.0},
				{"library0", 3.0, 3, 2.0}, {"library2", 3.0, 3, 2.0}, {"trial", 3.0, 3, 2.0},
				// upper floors of the buildings of more than one storey (plan generation 3): the camera 3 up from the floor, floors five apart
				{"coreyard0", 8.0, 3, 7.0}, {"dining2", 3.0, 3, 2.0}, {"dining2", 8.0, 3, 7.0}, {"veinrooms", 8.0, 4, 7.0}, {"veinrooms", 13.0, 4, 12.0},
				{"leader", 8.0, 4, 7.0}, {"leader", 13.0, 4, 12.0}, {"peak0", 8.0, 4, 7.0}, {"array", 6.0, 0, 0.5}};
			for (Object[] e : list) {
				String zn = (String) e[0];
				if (only != null && !java.util.Arrays.asList(only.split(",")).contains(zn)) continue;
				inside(id + "-in-" + zn + ((double) e[1] >= 7 ? "-floor" + (1 + (int) ((double) e[1] / 5) - 1) : ""), zones, zn, (double) e[1], (int) e[2], (double) e[3]);
			}
			if (only != null && only.contains("gate")) {
				// the court markers beside the main gate and the first gate between courts, seen from the south side
				for (int i = 0; i < Math.min(3, plot.gates.size()); i++) {
					BlueprintPlot.Gate g = plot.gates.get(i);
					int sd = i == 0 ? -1 : 1;
					int mx = g.x() + sd * (g.open() + 2), mz = g.z() + sd * (g.deep() + 6);
					look(id + "-gate" + i, mx, mz + sd * 8, 3.0, mx, mz, 1.5);
					look(id + "-gate" + i + "-wide", g.x(), g.z() + 20 * (i == 0 ? -1 : 1), 8.0, g.x(), g.z(), 3.0);
				}
			}
			if (only != null && only.contains("lines")) {
				// the banner lines, wall banners, gate banners, door poles, pylons and the trail: the first two of each kind, from a few blocks off
				java.util.List<int[]> ls = com.myriadthunder.world.SectPieces.BY_PLOT.get(plot.seed);
				String[] kinds = {"pole", "wall", "gate", "door", "pylon", "trail"};
				if (ls != null) for (int k = 0; k < 6; k++) {
					int seen = 0, shown = 0;
					for (int[] r : ls) {
						if (r[0] != k) continue;
						seen++;
						if (k == 5 ? (seen % 150 != 1 || shown >= 1) : shown >= (k == 0 ? 2 : 1)) continue;
						shown++;
						look(id + "-" + kinds[k] + shown, r[1] + (k == 0 ? 7 : 0), r[2] + (k == 2 ? 14 : k == 4 ? 12 : 10), k == 5 ? 14.0 : k == 4 ? 9.0 : 6.0, r[1], r[2], k == 5 ? 0.5 : k == 4 ? 2.0 : 5.0);
					}
				}
			}
			if (only != null && only.contains("yards")) {
				// 2.4.9: the farm, the small plot, the market, the bazaar, the training field with its dais and the arena's teaching end, from above and off to the front
				for (String zn : new String[]{"farm_", "market", "field", "arena", "trialcourt", "tokenhall", "herbs", "pens"}) {
					part(id + "-yard-" + zn.replace("_", ""), zones, zn, 16, 14.0, 1.0);
					part(id + "-yard-" + zn.replace("_", "") + "-close", zones, zn, 6, 5.0, 1.0);
				}
				inside(id + "-in-examhall", zones, "examhall", 3.0, 3, 2.0);
				inside(id + "-in-tokenhall", zones, "tokenhall", 3.0, 4, 2.0);
				inside(id + "-in-lecturehall", zones, "lecture", 3.0, 3, 2.0);
				inside(id + "-in-veinrooms", zones, "veinrooms", 4.0, 4, 2.0);
			}
			if (only == null || only.contains("hall")) {
				inside(id + "-in-hall-high", zones, "hall", 9.0, 6, 5.0);
			}
			WorldTour.hud(true);
		}
	}

	/** Stand inside a zone's building, in from its door (the side its path is nearest), and look at the far wall. */
	private static void inside(String name, java.util.List<WorldData.Zone> zones, String zone, double up, int in, double tup) {
		for (WorldData.Zone zn : zones) {
			if (!zn.name.equals(zone) && !((zone.startsWith("dining") || zone.equals("array")) && zn.name.startsWith(zone + "_"))) continue;
			int[] a = BlueprintSect.local(at, zn.x0, zn.z0), b = BlueprintSect.local(at, zn.x1, zn.z1);
			int cx = (a[0] + b[0]) / 2, cz = (a[1] + b[1]) / 2, hx = Math.abs(a[0] - b[0]) / 2, hz = Math.abs(a[1] - b[1]) / 2;
			int[] o = {0, 1}, best = null; int bn = 999;
			for (int[] d : new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) {
				int ext = d[0] != 0 ? hx : hz;
				for (int k = ext + 1; k <= ext + 30; k++) if (plot.pathAt(cx + d[0] * k, cz + d[1] * k)) { if (k < bn) { bn = k; best = d; } break; }
			}
			if (best != null) o = best;
			int ext = o[0] != 0 ? hx : hz;
			int fx = cx + o[0] * (ext - in), fz = cz + o[1] * (ext - in), tx = cx - o[0] * ext, tz = cz - o[1] * ext;
			int[] wa = BlueprintSect.world(at, fx, fz), wb = BlueprintSect.world(at, tx, tz);
			double ay = zn.y0 + up, by = zn.y0 + tup;
			double dx = wb[0] - wa[0], dz = wb[1] - wa[1], flat = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
			WorldTour.shot(name, wa[0] + 0.5, ay, wa[1] + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(ay - by, flat)));
			return;
		}
		System.out.println("[tour] no zone " + zone + " for " + name);
	}

	private static void camp(WorldData.Site c, String name, int fx, int fz, double up, int tx, int tz, double tup) {
		double ax = c.x + fx + 0.5, az = c.z + fz + 0.5, ay = c.y + up, bx = c.x + tx + 0.5, bz = c.z + tz + 0.5, by = c.y + tup;
		double dx = bx - ax, dz = bz - az, flat = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		WorldTour.server.runCommand("tp @p " + ax + " " + ay + " " + az);
		ctx0().waitTicks(60);
		WorldTour.shot(name, ax, ay, az, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(ay - by, flat)));
	}

	private static ClientGameTestContext ctx0() { return WorldTour.ctx; }

	private static void look(String name, int fx, int fz, double up, int tx, int tz, double tup) {
		int[] a = BlueprintSect.world(at, fx, fz), b = BlueprintSect.world(at, tx, tz);
		double ay = at.y + plot.heightAt(fx, fz) + up, by = at.y + plot.heightAt(tx, tz) + tup;
		double dx = b[0] - a[0], dz = b[1] - a[1], flat = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		WorldTour.shot(name, a[0] + 0.5, ay, a[1] + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(ay - by, flat)));
	}

	/** Stand off a named zone, on the side its path is nearest, and look at its middle from a given height. */
	private static void part(String name, java.util.List<WorldData.Zone> zones, String zone, int off, double up, double tup) {
		for (WorldData.Zone zn : zones) {
			if (!zn.name.startsWith(zone)) continue;
			int[] l = BlueprintSect.local(at, zn.cx(), zn.cz());
			int bx = l[0], bz = l[1] + off, best = 999;
			for (int[] o : new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) {
				int n = 999;
				for (int k = 6; k <= off + 6; k++) if (plot.pathAt(l[0] + o[0] * k, l[1] + o[1] * k)) { n = k; break; }
				if (n < best) { best = n; bx = l[0] + o[0] * off; bz = l[1] + o[1] * off; }
			}
			look(name, bx, bz, up + Math.max(0, plot.heightAt(l[0], l[1]) - plot.heightAt(bx, bz)), l[0], l[1], tup);
			return;
		}
		System.out.println("[tour] no zone " + zone + " for " + name);
	}
}
