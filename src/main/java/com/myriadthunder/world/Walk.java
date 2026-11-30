package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.4.18: a sect member walks to a far place in legs instead of being snapped there. The way follows the plot's paths
 * (BlueprintPlot.route, as the guide's lit way) where the sect has a plot, else a straight line; each leg is a point
 * about 12 blocks along it, which the pathfinder can reach with its range of 48. Runtime only, so every sect has it.
 * A snap is kept only for a body inside a block, below the world, or stuck for half a minute out of every player's sight.
 */
public final class Walk {
	private Walk() {}

	/** Farther than this from its place, a member walks in legs. */
	public static final int FAR = 20;
	/** Blocks between legs, and how near a leg counts as reached. */
	public static final int LEG = 12, NEAR = 4;
	/** Ticks without getting nearer before a stuck body may be moved, and how far a player must be for that. */
	static final int STUCK = 600, UNSEEN = 32;
	/** The range of a sect member's pathfinder (was 24 for every cultivator). */
	public static final double RANGE = 48;
	/** Routes worked out per tick at most; the rest walk straight this time and ask again soon. */
	static final int ROUTES_PER_TICK = 4;

	private static final Map<String, List<BlockPos>> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<String, List<BlockPos>> e) { return size() > 128; }
	};
	private static long tick = -1;
	private static int routes;
	/** Snaps of walking members since the server started (tests read it; logged with MT_WALK_LOG). */
	public static int snaps;
	/** The entity ids of the members snapped (tests read it). */
	public static final java.util.Set<Integer> snapped = new java.util.HashSet<>();
	/** Ways worked out for walking members since the server started (tests read it). */
	public static int ways;
	static final boolean LOG = System.getenv("MT_WALK_LOG") != null;
	/** The last way was turned away by the budget: the member asks again next time. */
	static boolean deferred;

	/** Per member: where the way leads, its points, the next one, and the nearest it has been. */
	public static final class State {
		BlockPos to;
		/** The leg the pathfinder was last sent to. */
		public BlockPos aim;
		List<BlockPos> legs;
		int next, still;
		double best = Double.MAX_VALUE;
	}

	/** A sect member's pathfinder asks for paths up to 48 blocks (once, when it first walks). FOLLOW_RANGE stays 24, so target searches do not widen (Fable, 51). */
	public static void range(Npc n) { n.getNavigation().setRequiredPathLength((float) RANGE); }

	/**
	 * Called every evaluation (about once a second while walking) when the member is more than FAR from its place a:
	 * aims it at the next leg. Returns the point to walk to.
	 */
	public static BlockPos leg(Npc n, ServerLevel lv, BlockPos a, State w) {
		if (!a.equals(w.to)) {
			ways++; w.to = a; w.legs = way(n, lv, a); w.next = 0; w.still = 0; w.best = Double.MAX_VALUE;
			if (deferred) w.to = null;
			if (LOG) MyriadThunder.LOGGER.info("[walk] {} from {} to {}: {} legs, first {}", n.member, n.blockPosition().toShortString(), a.toShortString(), w.legs.size(), w.legs.get(0).toShortString());
		}
		while (w.next < w.legs.size() - 1 && w.legs.get(w.next).distSqr(n.blockPosition()) <= NEAR * NEAR) w.next++;
		// skip legs it has passed: the nearest to it from here on
		double bestD = Double.MAX_VALUE; int bestI = w.next;
		for (int i = w.next; i < Math.min(w.legs.size(), w.next + 4); i++) { double d = w.legs.get(i).distSqr(n.blockPosition()); if (d < bestD) { bestD = d; bestI = i; } }
		w.next = bestI;
		if (w.legs.get(w.next).distSqr(n.blockPosition()) <= NEAR * NEAR && w.next < w.legs.size() - 1) w.next++;
		double d = a.distSqr(n.blockPosition());
		if (d < w.best - 1) { w.best = d; w.still = 0; } else w.still += 20;
		// within the pathfinder's reach, it finds its own way in (through the door of a walled court, say)
		if (d <= (RANGE - 8) * (RANGE - 8)) return a;
		return w.legs.get(w.next);
	}

	/** Whether a body must be moved after all: inside a block, below the world, or stuck long and unseen. */
	public static boolean mustSnap(Npc n, ServerLevel lv, State w) {
		if (n.getY() < lv.getMinY() || n.isInWall()) return true;
		if (w.still < STUCK) return false;
		for (ServerPlayer p : lv.players()) if (p.distanceToSqr(n) < UNSEEN * UNSEEN) return false;
		return true;
	}

	public static void snapped(Npc n, BlockPos a, String why) {
		snaps++; snapped.add(n.getId());
		if (LOG) MyriadThunder.LOGGER.info("[walk] snap {} to {} ({})", n.member, a.toShortString(), why);
	}

	/** The points of the way to a, last = a. */
	static List<BlockPos> way(Npc n, ServerLevel lv, BlockPos a) {
		List<BlockPos> out = new ArrayList<>();
		WorldData.Site s = People.siteOf(n);
		BlockPos from = n.blockPosition();
		deferred = false;
		if (s != null && Sites.plotted(s)) {
			// keyed by the 8-block cell of the place and the chunk of the start, so members bound for one hall share it; an empty list keeps "go straight" (Fable, 55)
			String key = s.id + ":" + (a.getX() >> 3) + ":" + (a.getZ() >> 3) + ":" + (from.getX() >> 4) + ":" + (from.getZ() >> 4);
			List<BlockPos> hit = CACHE.get(key);
			if (hit != null && !hit.isEmpty()) { out.addAll(hit); out.add(a); return out; }
			if (hit == null) {
				BlueprintPlot plot = budget(lv) ? BlueprintSect.plotSoon(s) : null;
				if (plot == null) deferred = true;   // asked again at the next evaluation
				else {
					int[] f = BlueprintSect.local(s, from.getX(), from.getZ()), t = BlueprintSect.local(s, a.getX(), a.getZ());
					List<int[]> cells = plot.route(f[0], f[1], t[0], t[1]);
					List<BlockPos> legs = new ArrayList<>();
					// a way far longer than the straight line (round a wall the long way) is worse than the pathfinder's own
					if (cells != null && cells.size() <= 2 * Math.sqrt(from.distSqr(a)) + 24)
						for (int i = LEG; i < cells.size(); i += LEG) {
							int[] c = cells.get(i), wc = BlueprintSect.world(s, c[0], c[1]);
							legs.add(new BlockPos(wc[0], ground(lv, wc[0], wc[1], s.y + plot.heightAt(c[0], c[1])), wc[1]));
						}
					CACHE.put(key, legs);
					if (!legs.isEmpty()) { out.addAll(legs); out.add(a); return out; }
				}
			}
		}
		// straight, a leg every LEG blocks
		double dx = a.getX() - from.getX(), dz = a.getZ() - from.getZ(), len = Math.sqrt(dx * dx + dz * dz);
		for (int i = LEG; i < len - NEAR; i += LEG) {
			int x = from.getX() + (int) Math.round(dx * i / len), z = from.getZ() + (int) Math.round(dz * i / len);
			out.add(new BlockPos(x, ground(lv, x, z, from.getY() + (int) Math.round((a.getY() - from.getY()) * i / len)), z));
		}
		out.add(a);
		return out;
	}

	private static boolean budget(ServerLevel lv) {
		long t = lv.getGameTime();
		if (t != tick) { tick = t; routes = 0; }
		return routes++ < ROUTES_PER_TICK;
	}

	private static int ground(ServerLevel lv, int x, int z, int guess) {
		if (lv.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return guess;
		int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		return Math.abs(top - guess) <= 3 ? top : guess;
	}

	public static void clear() { CACHE.clear(); snapped.clear(); snaps = 0; ways = 0; }
}
