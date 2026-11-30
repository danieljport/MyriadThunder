package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.world.BlueprintPlot;
import com.myriadthunder.world.BlueprintSect;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Pictures of the Blueprint toolkit's showcases (see BlueprintDemo and BlueprintSect). Run with MT_TEST=demo
 * MT_DEMO=1; MT_TOUR=sect takes only the pictures of the showcase sect, MT_TOUR=land only the other two.
 * Yaw: 180 looks north, 90 west, 0 south, -90 east.
 */
final class DemoTour {
	private DemoTour() {}

	static void run(ClientGameTestContext ctx) {
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(14));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "gamemode spectator @p", "effect give @p minecraft:night_vision infinite 0 true"}) WorldTour.server.runCommand(c);
			int sited = WorldTour.server.waitFor(s -> WorldData.get(s).placed && WorldData.get(s).site("demo") != null, 2400);
			ClientTests.check(sited >= 0, "the showcase was sited (is MT_DEMO set?)");
			WorldTour.hud(false);
			WorldData.Site d = WorldTour.site("demo"), sea = WorldTour.site("demo_sea"), sect = WorldTour.site("demo_sect");
			String only = System.getenv("MT_TOUR");
			if (!"sect".equals(only)) {
				double x = d.x, y = d.y, z = d.z;
				WorldTour.shot("d02-crag-tower-and-fall", x - 14, y + 34, z - 14, 125, 8);
				WorldTour.shot("d03-crystals-sword-and-bell", x + 42, y + 24, z + 2, 180, 8);
				WorldTour.shot("d04-floating-island", x + 44, y + 50, z + 34, 135, 6);
				WorldTour.shot("d05-island-hall-and-bridge", x + 2, y + 52, z + 30, 180, 20);
				WorldTour.shot("d06-roofs", x - 66, y + 16, z + 24, 180, 22);
				WorldTour.shot("d07-giant-tree", x - 6, y + 26, z + 74, 122, 4);
				WorldTour.shot("d07b-tree-roots-and-strands", x - 48, y + 16, z + 76, 180, 5);
				WorldTour.shot("d08-lake-and-dome", x + 46, y + 22, z + 86, 180, 28);
				WorldTour.shot("d09-inside-the-lake-dome", x + 52, y - 4, z + 52, 135, -12);
				WorldTour.shot("d10-hall-cut-in-the-crag", x - 57, y + 2, z - 43, 180, 0);
				WorldTour.shot("d11-lava-fall-and-tower", x + 46, y + 16, z + 20, -160, 12);
				WorldTour.server.runCommand("effect clear @p");
				WorldTour.server.runCommand("time set midnight");
				WorldTour.shot("d12-showcase-at-night", x, y + 150, z + 70, 180, 66);
				WorldTour.server.runCommand("time set noon");
				WorldTour.server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
				// last, when every chunk of the showcase has reached the client
				WorldTour.shot("d13-showcase-by-day", x, y + 150, z + 70, 180, 66);
				if (sea != null) {
					WorldTour.shot("d20-sea-dome-from-outside", sea.x, sea.y + 20, sea.z + 62, 180, 12);
					WorldTour.shot("d21-sea-dome-inside", sea.x + 6, sea.y + 2, sea.z + 26, 170, -14);
					WorldTour.shot("d22-sea-dome-moon-pool", sea.x + 5, sea.y + 4, sea.z + 22, 20, 35);
				}
			}
			if (sect != null && !"land".equals(only)) sect(sect);
			WorldTour.hud(true);
		}
	}

	private static WorldData.Site at;
	private static BlueprintPlot plot;

	/** Stand over a place on the plot (so far along and so high above the ground there) and look at another. */
	private static void look(String name, int fx, int fz, double up, int tx, int tz, double tup) {
		int[] a = BlueprintSect.world(at, fx, fz), b = BlueprintSect.world(at, tx, tz);
		double ay = at.y + plot.heightAt(fx, fz) + up, by = at.y + plot.heightAt(tx, tz) + tup;
		double dx = b[0] - a[0], dz = b[1] - a[1], flat = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		WorldTour.shot(name, a[0] + 0.5, ay, a[1] + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(ay - by, flat)));
	}

	/** Look at a named part of the sect from so far off, so high up, on the side it is nearest the middle of. */
	private static void part(String name, java.util.List<WorldData.Zone> zones, String zone, int off, double up) {
		for (WorldData.Zone zn : zones) {
			if (!zn.name.startsWith(zone)) continue;
			int[] l = BlueprintSect.local(at, zn.cx(), zn.cz());
			// from the path side if there is one near: try the four sides and take the one with the nearest path
			int bx = l[0], bz = l[1] + off, best = 999;
			for (int[] o : new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}}) {
				int n = 999;
				for (int k = 6; k <= off + 6; k++) if (plot.pathAt(l[0] + o[0] * k, l[1] + o[1] * k)) { n = k; break; }
				if (n < best) { best = n; bx = l[0] + o[0] * off; bz = l[1] + o[1] * off; }
			}
			// never from under it: a peak is looked at from its own height
			look(name, bx, bz, up + Math.max(0, plot.heightAt(l[0], l[1]) - plot.heightAt(bx, bz)), l[0], l[1], 3);
			return;
		}
		System.out.println("[tour] no zone " + zone + " for " + name);
	}

	/** The showcase sect: the plot's sectors, paths, banks, walls and gates, and the pieces on it. */
	private static void sect(WorldData.Site s) {
		at = s;
		plot = BlueprintSect.plot(s);
		java.util.List<WorldData.Zone> zones = WorldTour.server.computeOnServer(sv -> Sites.plan(s).zones);
		placed = WorldTour.server.computeOnServer(sv -> new java.util.HashMap<>(Sites.plan(s).placed));
		BlueprintPlot.Gate g = plot.gates.get(0);
		BlueprintPlot.Sector first = plot.sectors.get(plot.sectorAt(0, g.z() - 6)), core = plot.sectors.get(plot.sectorAt(plot.coreX, plot.coreZ));
		look("s01-gate-from-outside", 14, g.z() + 34, 12, 0, g.z() - 10, 3);
		look("s02-main-way-from-the-gate", 0, g.z() - 6, 4, first.px, first.pz, 2);
		// the steepest footpath between two sectors that are not peaks
		BlueprintPlot.Sector lo = null, hi = null;
		for (BlueprintPlot.Sector a : plot.sectors) for (BlueprintPlot.Sector b : plot.sectors)
			if (a.tier == b.tier && !a.peak && !b.peak && !b.leader && b.level > a.level && plot.pathAt(a.px, a.pz) && plot.pathAt(b.px, b.pz) && near(a, b) && (lo == null || b.level - a.level > hi.level - lo.level)) { lo = a; hi = b; }
		if (lo != null) {
			look("s03-footpath-climbing", lo.px, lo.pz, 5, hi.px, hi.pz, 1);
			look("s04-footpath-from-above", hi.px, hi.pz, 7, lo.px, lo.pz, 0);
		}
		part("s05-arena", zones, "arena", 30, 14);
		part("s06-meditation-field", zones, "field", 24, 10);
		part("s07-outer-dining-hall", zones, "dining0", 20, 7);
		part("s08-library-pagoda", zones, "library0", 26, 12);
		part("s09-herb-garden", zones, "herbs", 22, 8);
		for (BlueprintPlot.Gate t : plot.gates) if (t.from() == BlueprintPlot.OUTER) { look("s10-inner-wall-and-gate", t.x() + 10, t.z() + 26, 9, t.x(), t.z(), 3); break; }
		part("s11-grand-hall", zones, "hall", 34, 14);
		look("s12-core-court", core.x + 6, core.z + 44, 22, core.x, core.z, 2);
		part("s13-elder-peak-and-clouds", zones, "peak0", 40, 14);
		part("s14-elder-reception-court", zones, "court0", 18, 9);
		part("s15-leader-court", zones, "leader", 34, 14);
		part("s16-residences-dining-hall", zones, "dining3", 20, 7);
		// close pictures from the spots of Daniel's playtest of 2026-11-11 (sect plan phase 1)
		lot("p01-outer-hall-corner-eaves", "dining0", 'c');
		lot("p01b-inner-hall-corner-eaves", "alchemy", 'c');
		look("p03-gate-tower-meets-wall", 19, g.z() + 9, 2, 12, g.z(), 4);
		lot("p04-grand-hall-inside", "hall", 'i');
		if (!lot("p05-pavilion", "pavilion", 'p')) lot("p05-pavilion", "pavilion2", 'p');
		look("p06-gate-stairs", 3, g.z() + 9, 1.7, 0, g.z() - 2, 1);
		lot("p07-elder-peak-balconies", "peak0", 'c');
		for (BlueprintPlot.Gate t : plot.gates) if (t.from() == BlueprintPlot.OUTER) { look("p08-inner-gate-close", t.x() + 5, t.z() + 9, 1.7, t.x(), t.z(), 3); break; }
		for (BlueprintPlot.Gate t : plot.gates) if (t.from() == BlueprintPlot.INNER && t.to() == BlueprintPlot.CORE) { look("p09-core-gate-tower", t.x() + 6, t.z() + 18, 5, t.x(), t.z(), 9); break; }
		lot("p10-leader-back-gate", "backgate", 'p');
		// sect plan phase 2: the trial court inside the main gate, and the gate guard's lights to the library
		lot("p11-trial-court", "trialcourt", 'p');
		int ix = g.x(), iz = g.z() - g.deep() - 4, iy = s.y + plot.heightAt(ix, iz);
		int[] in = BlueprintSect.world(s, ix, iz);
		WorldTour.server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %d %d %d", in[0], iy, in[1]));
		WorldTour.ctx.waitTicks(40);
		java.util.List<double[]> trail = WorldTour.server.computeOnServer(sv -> com.myriadthunder.world.SectGuide.light(sv.getPlayerList().getPlayers().get(0), s, "library"));
		System.out.println("[tour] the lights to the library: " + (trail == null ? "none" : trail.size() + " points"));
		if (trail != null && trail.size() > 4) { double[] q = trail.get(Math.min(trail.size() - 1, 12)); aim("p12-guide-lights", in[0], iy + 2.5, in[1], q[0], q[1], q[2]); }
		// no picture from the air: the test client draws in software and never has more than a few chunks of so large a
		// place at once. MT_PLOTMAP=1 writes a map of the whole plot instead.
	}

	private static java.util.Map<String, int[]> placed = java.util.Map.of();

	/** A close look at a piece: 'c' its front corner and eaves, 'i' inside it, 'p' a small piece from in front of its way in. */
	private static boolean lot(String name, String id, char how) {
		int[] q = placed.get(id);
		if (q == null) { System.out.println("[tour] no piece " + id + " for " + name); return false; }
		int y = q[1];
		switch (how) {
			case 'c' -> aim(name, q[5], y + 3, q[6], q[3], y + 6, q[4]);
			case 'i' -> aim(name, q[0] + (q[7] - q[0]) / 3, y + 2.6, q[2] + (q[8] - q[2]) / 3, 2 * q[0] - q[7], y + 2.2, 2 * q[2] - q[8]);
			default -> aim(name, q[7], y + 2.5, q[8], q[0], y + 1.5, q[2]);
		}
		return true;
	}

	/** Stand at one world place and look at another. */
	private static void aim(String name, double ax, double ay, double az, double bx, double by, double bz) {
		double dx = bx - ax, dz = bz - az, flat = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		WorldTour.shot(name, ax + 0.5, ay, az + 0.5, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) Math.toDegrees(Math.atan2(ay - by, flat)));
	}

	private static boolean near(BlueprintPlot.Sector a, BlueprintPlot.Sector b) {
		double d = Math.sqrt((a.px - b.px) * (a.px - b.px) + (a.pz - b.pz) * (a.pz - b.pz));
		return d > 20 && d < 70;
	}
}
