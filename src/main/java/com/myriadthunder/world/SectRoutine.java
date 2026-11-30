package com.myriadthunder.world;

import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a sect member is at each hour (2.4.12, sect plan 2.7): Schedule says what they are doing, and this finds the
 * place for it in their own sect. Pure apart from a cache of each site's zones by kind; the answer for a member, site
 * and clock is always the same, so nothing is saved and a reload puts everyone back where they were.
 */
public final class SectRoutine {
	private SectRoutine() {}

	/** A place to keep to: its middle, how far one may wander from it, and what is done there. */
	public record Place(BlockPos at, int r, Schedule.Act act) {}

	/** How far a member may stray inside a yard or a hall while at an activity there. */
	static final int ROAM = 3;

	/** Zone lists by site and kind ("dining", "field", ...), built on first use. Cleared with the world. */
	static final Map<String, Map<String, List<WorldData.Zone>>> ZONES = new HashMap<>();

	/** Each home post's bed head, by site (Residence's own pairing of posts and beds). */
	static final Map<String, Map<Long, BlockPos>> BEDS = new HashMap<>();

	public static void clear() { ZONES.clear(); BEDS.clear(); }

	/** The bed that goes with a member's home (a post stands a few blocks in front of its bed), or null. */
	public static BlockPos bed(WorldData.Site s, BlockPos home) {
		if (s == null || home == null) return null;
		Map<Long, BlockPos> m = BEDS.get(s.id);
		if (m == null) {
			Map<String, List<Residence.Bed>> all = Residence.beds(s);
			if (all == null) return null;
			m = new HashMap<>();
			for (List<Residence.Bed> l : all.values()) for (Residence.Bed bd : l) if (bd.head() != null) {
				int[] q = bd.post();
				m.put(BlockPos.asLong(q[0], q[1], q[2]), bd.head());
				m.putIfAbsent(BlockPos.asLong(q[0] + 1, q[1], q[2]), bd.head());   // a second member on the same post (Sites.assign)
			}
			BEDS.put(s.id, m);
		}
		return m.get(home.asLong());
	}

	/** The place of a sect member at a moment of the clock, or null when they are not a sect's (a town, a camp). */
	public static Place place(WorldData.Site s, Roster.Member m, BlockPos home, BlockPos post, int postR, long clock) {
		if (s == null || m == null || home == null || !"sect".equals(s.kind)) return null;
		Schedule.Act a = Schedule.at(m.rank, m.role, m.id, clock);
		Schedule.Festival f = Schedule.festival(Schedule.day(clock));
		// 2.5.1.9: a fallen disciple eats with the outer disciples and spends the lessons, the training and the lectures at
		// the chores in the outer yards (the pens, the kitchens by the outer dining hall, else the outer field)
		if (FallenDisciples.is(s, m)) {
			WorldData.Zone low = switch (a) {
				case MEAL -> zone(s, Data.RANK_OUTER, home, "dining");
				case LESSON, MEDITATE, SPAR, READ, LECTURE -> first(first(zone(s, Data.RANK_OUTER, home, "pens"), zone(s, Data.RANK_OUTER, home, "dining")), zone(s, Data.RANK_OUTER, home, "field"));
				default -> null;
			};
			if (low != null) return new Place(spot(low, m.id), ROAM + 2, a == Schedule.Act.MEAL ? a : Schedule.Act.WORK);
		}
		WorldData.Zone z = switch (a) {
			case SLEEP, WATCH -> null;
			case WORK -> null;
			case MEAL -> zone(s, m, home, "dining");
			case LESSON -> SectDays.v9(s) ? first(zone(s, m, home, "lecture"), zone(s, m, home, body(s) ? "arena" : "field")) : zone(s, m, home, body(s) ? "arena" : "field");
			case MEDITATE -> m.rank >= Data.RANK_ELDER ? null : zone(s, m, home, body(s) ? "arena" : "field");
			case SPAR -> first(zone(s, m, home, "arena"), zone(s, m, home, "ring"));
			case READ -> zone(s, m, home, "library");
			case LECTURE -> SectDays.leaderDay(s, Schedule.day(clock)) ? zone(s, m, home, "hall") : first(zone(s, m, home, "lecture"), zone(s, m, home, "hall"));
			case FESTIVAL -> switch (f) {
				case FOUNDING -> zone(s, m, home, "dining");
				case ANCESTOR -> zone(s, m, home, "shrine");
				case TOURNAMENT -> zone(s, m, home, "arena");
				default -> null;
			};
		};
		// at a lecture, a listener takes a cushion where the hall has them (plan generation 5)
		if (a == Schedule.Act.LECTURE) {
			Blueprint b = Sites.planSoon(s);
			// 2.4.20: by rank where the venue has seats by rank (the pavilion's core terrace, the hall's on the sect leader's days)
			long day = Schedule.day(clock);
			boolean lead = SectDays.leaderDay(s, day);
			String[] keys = lead ? (m.rank >= Data.RANK_ELDER ? new String[]{"hall_elder", "hall_core"} : m.rank >= Data.RANK_CORE ? new String[]{"hall_core", "hall_seat"} : new String[]{"hall_seat"})
				: m.rank >= Data.RANK_CORE ? new String[]{"lecture_core", "lecture"} : new String[]{"lecture"};
			if (b != null) for (String key : keys) {
				List<int[]> cushions = b.posts.get(key);
				int c = cushions == null || cushions.isEmpty() ? -1 : cushion(s, key, m.id, cushions.size(), day);
				if (c >= 0) { int[] q = cushions.get(c); return new Place(new BlockPos(q[0], q[1], q[2]), 1, a); }
			}
		}
		// 2.4.56: the night watch keeps a gate, one of the gate posts by turns, walking a little either side of it
		if (a == Schedule.Act.WATCH) {
			Blueprint b = Sites.planSoon(s);
			List<int[]> gates = b == null ? null : b.posts.get("gate");
			if (gates != null && !gates.isEmpty()) { int[] q = gates.get(Math.floorMod(m.id, gates.size())); return new Place(new BlockPos(q[0], q[1], q[2]), 6, a); }
			BlockPos bed = bed(s, home);
			return new Place(bed != null ? bed : home, 1, Schedule.Act.SLEEP);
		}
		if (z != null) return new Place(spot(z, m.id), ROAM, a);
		// at work: at their post, or (with none) about their own lodging; asleep or an elder at rest: at home
		if (a == Schedule.Act.WORK && post != null) return new Place(post, postR, a);
		if (a == Schedule.Act.SLEEP) { BlockPos bed = bed(s, home); return new Place(bed != null ? bed : home, 1, a); }
		return new Place(home, 4, a);
	}

	/** 2.4.18: today's cushion of each listener, one listener to a cushion (by site: the day, then member to cushion). */
	static final Map<String, long[]> SEAT_DAY = new HashMap<>();
	static final Map<String, Map<Integer, Integer>> SEATS = new HashMap<>();

	/**
	 * A listener's own cushion for today's lecture: the one they took earlier today, else the first free one from a
	 * place of their own along the rows, else -1 (the hall is full: they stand in the hall, as before 2.4.18).
	 */
	static int cushion(WorldData.Site s, String key, int member, int count, long day) {
		long[] d = SEAT_DAY.computeIfAbsent(s.id + "/" + key, k -> new long[]{Long.MIN_VALUE});
		Map<Integer, Integer> taken = SEATS.computeIfAbsent(s.id + "/" + key, k -> new HashMap<>());
		if (d[0] != day) { d[0] = day; taken.clear(); }
		Integer had = taken.get(member);
		if (had != null) return had < count ? had : -1;
		if (taken.size() >= count) return -1;
		java.util.BitSet used = new java.util.BitSet(count);
		for (int v : taken.values()) used.set(v);
		int start = Math.floorMod(member * 7919, count), c = used.nextClearBit(start);
		if (c >= count) c = used.nextClearBit(0);
		if (c >= count) return -1;
		taken.put(member, c);
		return c;
	}

	static WorldData.Zone first(WorldData.Zone a, WorldData.Zone b) { return a != null ? a : b; }

	static boolean body(WorldData.Site s) {
		Data.Sect S = Data.sect(s.sect);
		return S != null && S.body();
	}

	/**
	 * The zone of a kind for this member: their own court's where there is one for each court (the dining halls are
	 * by rank), never one their rank may not enter, and of those the nearest to their lodging.
	 */
	static WorldData.Zone zone(WorldData.Site s, Roster.Member m, BlockPos home, String kind) { return zone(s, m.rank, home, kind); }

	/** As {@link #zone(WorldData.Site, Roster.Member, BlockPos, String)}, for a rank. */
	static WorldData.Zone zone(WorldData.Site s, int rank, BlockPos home, String kind) {
		Map<String, List<WorldData.Zone>> bySite = ZONES.computeIfAbsent(s.id, k -> new HashMap<>());
		List<WorldData.Zone> all = bySite.get(kind);
		if (all == null) {
			all = new java.util.ArrayList<>();
			List<WorldData.Zone> zs = SectGuide.zones(s);
			for (WorldData.Zone zn : zs) if (zn.name.equals(kind) || zn.name.startsWith(kind) && !Character.isLetter(zn.name.charAt(kind.length()))) all.add(zn);
			if (!zs.isEmpty()) bySite.put(kind, all);   // a plan not yet to hand is asked again next time
		}
		WorldData.Zone best = null;
		int bestRank = Integer.MIN_VALUE;
		long bestD = Long.MAX_VALUE;
		for (WorldData.Zone zn : all) {
			int need = zn.minRank;
			if (need > rank) continue;
			long dx = zn.cx() - home.getX(), dz = zn.cz() - home.getZ(), d = dx * dx + dz * dz;
			if (need > bestRank || need == bestRank && d < bestD) { best = zn; bestRank = need; bestD = d; }
		}
		return best;
	}

	/** A member's own spot in a zone (kept from the edges, the same each time), at its floor. */
	static BlockPos spot(WorldData.Zone z, int id) {
		int w = Math.max(1, z.x1 - z.x0 - 3), d = Math.max(1, z.z1 - z.z0 - 3);
		int x = z.x0 + 2 + Math.floorMod(id * 7919 + 31, w), zz = z.z0 + 2 + Math.floorMod(id * 104729 + 17, d);
		return new BlockPos(Math.min(x, z.x1), z.y0 + 1, Math.min(zz, z.z1));
	}
}
