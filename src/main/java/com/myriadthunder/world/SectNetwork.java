package com.myriadthunder.world;

import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.4.24: a sect's qi network and the ring gradient (plan 6B and 6C).
 *
 * The network: the sect's vein lies at the heart, and the spirit arrays in each court are its relay nodes; the courts are
 * the endpoints. Qi runs from the heart outwards, high court to core, inner and outer, so a court gets the share of its
 * own arrays that stand, times the share of every court nearer the heart. An array stands while its core is in place with
 * at least {@link Data#FORMATION_MIN} crystals about it; break the core or take the crystals and the courts behind it lose
 * qi until it is set right. The vein can feed so many arrays ({@link #capacity}); more than that and every court's share is
 * diluted. A siphon (a storyline's hook, {@code Site.siphon}) draws a share off the top. No block changes: every sect drawn
 * since plan generation 3 has its arrays, so built sects have the network too.
 *
 * The gradient: inside the walls the qi never falls below a floor that multiplies the land's own density (outer court 1.5
 * times, inner and core 2, vein and seclusion rooms 5: Daniel's floors of 2026-11-11), and each court's floor rises
 * smoothly towards the heart. The floor follows the network: a court cut off falls back to the land's own qi.
 */
public final class SectNetwork {
	private SectNetwork() {}

	/** Court floors at the wall and at the heart, times the land's density, by tier (outer, inner, core, high) (†). */
	static final double[][] FLOOR = {{1.5, 1.7}, {2.0, 2.3}, {2.0, 2.6}, {2.5, 3.0}};
	/** Vein and seclusion rooms, and the cap (Daniel: 5 times, at most 10). */
	static final double ROOMS = 5, CAP = 10;

	/** How many arrays a vein of this grade feeds in full (†): every plan drawn today has fewer, so dilution waits on player-built arrays (2.4.25). */
	static int capacity(int grade) { return 8 + 3 * Math.max(0, grade); }

	/** One sect's network as last looked at. */
	public static final class Net {
		public final int[] total = new int[4], standing = new int[4];
		public final double[] deliver = {1, 1, 1, 1};
		public final List<String> cut = new ArrayList<>();
		public double dilution = 1;
		long at = Long.MIN_VALUE;
	}

	static final Map<String, Net> NETS = new HashMap<>();
	public static void clear() { NETS.clear(); }

	/** A spirit array's core (zones array_N: the core stands a block over the zone's floor, in its middle). */
	static BlockPos core(WorldData.Zone z) { return new BlockPos(z.cx(), z.y0 + 1, z.cz()); }

	/** The network of a sect, looked at again every ten seconds; arrays in land not loaded keep the state last seen. */
	public static Net net(ServerLevel lv, WorldData.Site s) {
		Net n = NETS.get(s.id);
		long now = lv.getGameTime();
		if (n != null && now - n.at < 200) return n;
		Net m = new Net();
		m.at = now;
		BlueprintPlot plot = Sites.plotted(s) ? BlueprintSect.plotSoon(s) : null;
		if (Sites.plotted(s) && plot == null) return n != null ? n : m;       // the plot not to hand yet: as it was (or all flowing)
		boolean changed = false;
		for (WorldData.Zone z : s.zones) {
			if (!z.name.startsWith("array_")) continue;
			int t = tierOf(s, plot, z);
			m.total[t]++;
			BlockPos c = core(z);
			boolean was = s.netCut == null || !s.netCut.contains(z.name), stands = was;
			if (lv.getChunkSource().getChunkNow(c.getX() >> 4, c.getZ() >> 4) != null)
				stands = lv.getBlockState(c).is(Wares.FORMATION) && QiField.formation(lv, c)[2] >= Data.FORMATION_MIN;
			if (stands) m.standing[t]++;
			else m.cut.add(z.name);
			if (stands != was) changed = true;
		}
		if (changed) { s.netCut = m.cut.isEmpty() ? null : new ArrayList<>(m.cut); WorldData d = WorldData.peek(); if (d != null) d.touch(); }
		int all = 0;
		for (int t = 0; t < 4; t++) all += m.standing[t];
		m.dilution = all > capacity(s.grade) ? (double) capacity(s.grade) / all : 1;
		double run = Math.max(0, 1 - s.siphon) * m.dilution;
		for (int t = 3; t >= 0; t--) {
			if (m.total[t] > 0) run *= (double) m.standing[t] / m.total[t];
			m.deliver[t] = run;
		}
		NETS.put(s.id, m);
		return m;
	}

	private static int tierOf(WorldData.Site s, BlueprintPlot plot, WorldData.Zone z) {
		if (plot != null) { int[] l = BlueprintSect.local(s, z.cx(), z.cz()); return Math.max(0, Math.min(3, plot.tierAt(l[0], l[1]))); }
		return z.minRank >= Data.RANK_ELDER ? 3 : Math.max(0, Math.min(3, z.minRank));
	}

	/** The share of the sect's qi that reaches a court of this tier (1 when the network is whole). */
	public static double deliver(ServerLevel lv, WorldData.Site s, int tier) { return net(lv, s).deliver[Math.max(0, Math.min(3, tier))]; }

	/**
	 * The floor at a place inside a sect's walls, times the land's own density: the court's floor rising smoothly towards
	 * the heart, at least {@link #ROOMS} in the vein and seclusion rooms, never more than {@link #CAP}, and scaled back to 1
	 * (the land's own) as the network fails that court.
	 */
	public static double floor(WorldData.Site s, int tier, WorldData.Zone at, double x, double z, double deliver) {
		int t = Math.max(0, Math.min(3, tier));
		double r = Math.max(8, Math.max(s.x1 - s.x0, s.z1 - s.z0) / 2.0), d = Math.hypot(x - s.x, z - s.z);
		double g = Math.max(0, Math.min(1, 1 - d / r));
		g = g * g * (3 - 2 * g);                                                 // smooth at the wall and at the heart
		double m = FLOOR[t][0] + (FLOOR[t][1] - FLOOR[t][0]) * g;
		if (at != null && (at.name.equals("veinrooms") || at.name.startsWith("seclusion"))) m = Math.max(m, ROOMS);
		return Math.min(CAP, 1 + (m - 1) * deliver);
	}

	/**
	 * The audit (MT_AUDIT=1): the sect's arrays, and the field (the mean of the five phases, no player's crystals or mat)
	 * every three blocks inside its walls, before 2.4.24 and now, by court. False until the plot is to hand.
	 */
	public static boolean audit(ServerLevel lv, WorldData.Site s) {
		BlueprintPlot plot = Sites.plotted(s) ? BlueprintSect.plotSoon(s) : null;
		if (plot == null || !Sites.ready(s)) return false;
		Net net = net(lv, s);
		double[] was = new double[4], now = new double[4];
		int[] n = new int[4];
		int lifted = 0, all = 0;
		for (int z = s.z0; z <= s.z1; z += 3) for (int x = s.x0; x <= s.x1; x += 3) {
			int[] l = BlueprintSect.local(s, x, z);
			int t = plot.tierAt(l[0], l[1]);
			if (t < 0) continue;
			BlockPos at = new BlockPos(x, s.y + plot.heightAt(l[0], l[1]), z);
			QiField.Sample a = QiField.place(lv, at, x + 0.5, z + 0.5, false), b = QiField.place(lv, at, x + 0.5, z + 0.5, true);
			t = Math.min(3, t);
			was[t] += com.myriadthunder.core.Qi.field(a.dens, List.of()); now[t] += com.myriadthunder.core.Qi.field(b.dens, List.of()); n[t]++;
			all++; if (b.floored) lifted++;
		}
		StringBuilder sb = new StringBuilder();
		String[] name = {"outer", "inner", "core", "high"};
		for (int t = 0; t < 4; t++) if (n[t] > 0) sb.append(String.format(java.util.Locale.ROOT, "%s %.2f to %.2f (%d arrays), ", name[t], was[t] / n[t], now[t] / n[t], net.total[t]));
		com.myriadthunder.MyriadThunder.LOGGER.info("[audit] network {} (grade {}, feeds {}): field by court {}lifted by the floor at {}% of {} places", s.id, s.grade, capacity(s.grade), sb, all == 0 ? 0 : lifted * 100 / all, all);
		return true;
	}
}
