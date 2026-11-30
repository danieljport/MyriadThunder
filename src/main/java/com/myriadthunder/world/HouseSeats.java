package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Families;
import com.myriadthunder.core.SectLand;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 2.5.1.1 (Daniel, 2026-11-23: "Start creating the family zones, or add more towns, just make sure it fits in with the
 * lore"): every town of a new world holds family zones, and the named houses and branches of the families data take
 * their seats in them where their lore puts them.
 *
 * <ul>
 *   <li><b>Market towns.</b> Each sect a seat text names keeps a market town outside its lands ("a court town below Azure
 *   Thunder Peak", "the quarry town of Iron Mountain", "a caravan town" for the Wind). An existing town already that near
 *   is claimed; otherwise a new town is sited on a ring just outside the sect's lands.</li>
 *   <li><b>Seats.</b> The 60 houses and branches of {@link Families#SEATS} are given zones: the capital's, the cities', a
 *   sect's market town, or any town with room. Yin and Yang stay on one street.</li>
 *   <li><b>Zones.</b> Each town then keeps a few procedural families besides its named ones, up to what its family lots
 *   hold.</li>
 * </ul>
 *
 * Runs once, at the end of {@link Sites#place} (after the hermitages, on its own random), so every site an older build
 * would have placed stands where it stood. Older worlds never run it: their towns keep plan generation 16 and their
 * families. All numbers and names here are † until Daniel approves them.
 */
public final class HouseSeats {
	private HouseSeats() {}

	/** Sects whose market town is a town (511 by 501); the rest keep a small town (361 square) †. */
	static final List<String> TOWN_SIZED = List.of("thunder", "sword", "ironmountain", "tigercrane", "furnace", "verdant", "frost", "wind");
	/**
	 * 2.5.1.7: seatsV 4, the households from the family trees (estates, town seats and nameless families take tree
	 * rosters, the Mu and Ren trails, looks). Written by site() in new worlds only (WP-H); the one new-world test for
	 * households, looks and trails is d.seatsV >= TREES, never a family site's planV (D-G2).
	 */
	public static final int TREES = 4;
	/** 2.5.1.8: seatsV 5, town and village families drawn with the ages from simulated play (NamelessTree.MIN_AGE_R2). Every TREES test still holds. */
	public static final int AGES = 5;
	/** The most family zones a town of each kind holds (small, town, city, capital), well inside its family lots †. */
	static final int[] CAP = {4, 8, 14, 16};
	/** Procedural families each kind keeps beside its named ones, lowest and highest †. */
	static final int[][] EXTRA = {{1, 2}, {1, 3}, {4, 6}, {6, 8}};
	/** How far beyond a sect's lands its market town may stand. */
	static final int RING = 900;

	/** What the last siting did, for the log and the bench. */
	static String last = "";

	static void site(ServerLevel lv, WorldData d) {
		if (d.seatsV >= 1) return;
		d.seatsV = AGES;   // 2.5.1.8: 5 (ages from simulated play); 2.5.1.2: 2 (roads keep off hidden sects' lands, Fable 81); 2.5.1.6: 3 (town sizes vary by world); 2.5.1.7: 4 (the family trees, D-G2); 2.5.1.1 worlds keep 1
		long t0 = System.nanoTime();
		String[] fate = fortunes(d.seed);
		if (fate[0] != null || fate[1] != null) MyriadThunder.LOGGER.info("In this world {} wanes and {} rises", fate[0] == null ? "no old sect" : fate[0], fate[1] == null ? "no young sect" : fate[1]);
		Map<String, WorldData.Site> market = new LinkedHashMap<>();
		int claimed = 0, raised = 0, missed = 0;
		for (var e : Families.MARKET_TOWNS.entrySet()) {
			String sect = e.getKey();
			WorldData.Site home = Sites.homeOf(d, sect);
			if (home == null) { missed++; MyriadThunder.LOGGER.warn("No home for {} yet; it keeps no market town", sect); continue; }
			int[] c = centre(lv, home, sect);
			WorldData.Site t = claim(lv, d, c, sect);
			if (t != null) claimed++;
			else if ((t = raise(lv, d, sect, e.getValue(), c, kind(sect, fate))) != null) raised++;
			else { missed++; continue; }
			market.put(sect, t);
		}
		int[] got = allocate(d, market);
		last = String.format("market towns: %d claimed, %d new, %d without; seats: %d given, %d dropped; zones: %d named, %d in all; %.0f ms",
			claimed, raised, missed, got[0], got[1], got[2], got[3], (System.nanoTime() - t0) / 1e6);
		MyriadThunder.LOGGER.info("Myriad Thunder seated its named houses: {}", last);
	}

	/** {x, z, lo}: where a sect's market town is looked for about, and the nearest its middle may stand. */
	static int[] centre(ServerLevel lv, WorldData.Site home, String sect) {
		SectLand.Land l = SectCourts.landOf(lv, sect);
		if (l != null) return new int[]{(int) l.x(), (int) l.z(), (int) l.reach() + 60};
		return new int[]{home.x, home.z, Math.max(home.x1 - home.x0, home.z1 - home.z0) / 2 + 300};
	}

	/** A town already standing near enough to a sect to be its market town (the nearest, not the capital, not another's). */
	static WorldData.Site claim(ServerLevel lv, WorldData d, int[] c, String sect) {
		WorldData.Site best = null;
		double bd = Double.MAX_VALUE;
		boolean great = greatNear().contains(sect);   // 2.5.1.6 (†2): a sect a great house stands near never claims a small town; a full one is raised instead
		for (WorldData.Site o : d.sites) {
			if (o.parent != null || !"city".equals(o.kind) || o.near != null || o.planV < TownWards.HOUSES) continue;
			if (great && TownWards.kind(o) < TownWards.TOWN) continue;
			int half = TownWards.probe(TownWards.kind(o))[2];
			double dist = Math.hypot((o.x0 + o.x1) / 2.0 - c[0], (o.z0 + o.z1) / 2.0 - c[1]);
			if (dist > c[2] + half + RING) continue;
			if (doorstep(lv, sect, (o.x0 + o.x1) / 2, (o.z0 + o.z1) / 2) > 0) continue;   // Fable 81 B: nearer another sect's lands than its own
			if (dist < bd) { bd = dist; best = o; }
		}
		if (best != null) {
			best.near = sect;
			MyriadThunder.LOGGER.info("{} is the market town of {}", best.name, sect);
		}
		return best;
	}

	/**
	 * 2.5.1.6 (Daniel 2026-11-25: town sizes "should vary a bit from world to world"): {waning, rising}, each or both may be null.
	 * Two worlds in three one of the old open sects (TOWN_SIZED but the Wind, whose town is its trade) is waning and keeps only a
	 * small town, and two in three one of the smaller open sects (a market sect not TOWN_SIZED and not hidden) is rising and
	 * keeps a full one. A town already standing that a sect claims keeps its own size. A sect a great house stands near never
	 * wanes (Daniel 2026-11-25: "the seven major families should always get a full town or small city, as their compounds will
	 * be the largest"), so the town its estate stands by stays a full town.
	 */
	public static String[] fortunes(long seed) {
		java.util.Random r = new java.util.Random(seed ^ 0x5EC7F0E15L);
		List<String> old = new ArrayList<>(), young = new ArrayList<>();
		java.util.Set<String> great = greatNear();
		for (String s : TOWN_SIZED) if (!s.equals("wind") && !great.contains(s)) old.add(s);
		for (String s : Families.MARKET_TOWNS.keySet()) { var S = com.myriadthunder.core.Data.sect(s); if (!TOWN_SIZED.contains(s) && S != null && !S.hidden()) young.add(s); }
		String wane = r.nextInt(3) < 2 ? old.get(r.nextInt(old.size())) : null;
		String rise = !young.isEmpty() && r.nextInt(3) < 2 ? young.get(r.nextInt(young.size())) : null;
		return new String[]{wane, rise};
	}

	/** The sects a house of tier 5 or above (the throne and the six great houses) names as the one it stands near. */
	public static java.util.Set<String> greatNear() {
		java.util.Set<String> near = new java.util.TreeSet<>();
		for (Families.House h : Families.houses().values()) if (h.tier >= 5 && h.placement != null && h.placement.near != null) near.add(h.placement.near);
		return near;
	}

	/** The kind of town raised for a sect's market: a town for the old open sects and the Wind, else a small town; then this world's fortunes. */
	static int kind(String sect, String[] fate) {
		if (sect.equals(fate[0])) return TownWards.SMALL;
		if (sect.equals(fate[1])) return TownWards.TOWN;
		return TOWN_SIZED.contains(sect) ? TownWards.TOWN : TownWards.SMALL;
	}

	/** A new market town on the ring just outside a sect's lands: dry, level land clear of every other site and of saved chunks. */
	static WorldData.Site raise(ServerLevel lv, WorldData d, String sect, String name, int[] c, int kind) {
		int H = TownWards.probe(kind)[2];
		Random r = new Random(d.seed ^ 0x3A2C7E75L ^ sect.hashCode() * 0x9E3779B97F4A7C15L);
		double lo = c[2] + H;
		Sites.Probe p = look(lv, d, r, sect, c, lo, lo + RING, H, 20);
		if (p == null) p = look(lv, d, r, sect, c, lo, lo + 2 * RING, H, 24);   // the second draw doubles the ring once
		if (p == null) { MyriadThunder.LOGGER.warn("No land for the market town of {}; its families go to other towns", sect); return null; }
		WorldData.Site s = new WorldData.Site();
		s.planV = Sites.PLAN_V;
		s.kind = "city"; s.size = kind;
		s.id = "town_" + sect;
		s.name = name + " Town";
		s.near = sect;
		s.seed = r.nextLong();
		int[] m = TownWards.probe(kind);
		s.x = p.x() - m[0]; s.y = p.y(); s.z = p.z() - m[1];
		TownWards.box(s);
		d.add(s);
		Sites.RAISING.add(s);
		MyriadThunder.LOGGER.info("Sited {}, the market town of {}, at ({}, {})", s.name, sect, s.x, s.z);
		return s;
	}

	static Sites.Probe look(ServerLevel lv, WorldData d, Random r, String sect, int[] c, double rmin, double rmax, int half, int tries) {
		Sites.Probe best = null;
		for (int t = 0; t < tries; t++) {
			double a = r.nextDouble() * Math.PI * 2, rad = rmin + r.nextDouble() * (rmax - rmin);
			int x = c[0] + (int) (Math.cos(a) * rad), z = c[1] + (int) (Math.sin(a) * rad);
			if (!Sites.clear(d, null, x, z, half + Blueprint.MARGIN, 80)) continue;
			if (SectCourts.barred(lv, x, z, half)) continue;
			if (Sites.saved(lv, x, z, half + Blueprint.MARGIN)) continue;
			if (doorstep(lv, sect, x, z) > 0) continue;   // Fable 81 B: not on another sect's doorstep
			int[] wet = {0};
			Sites.Probe p = probe(lv, x, z, half, wet);
			if (wet[0] >= 3) continue;                     // Fable 81 D: a third or more of it under water
			if (best == null || p.score() < best.score()) best = p;
			if (best.score() <= 12) break;
		}
		return best;
	}

	/**
	 * 2.5.1.2 (Fable 81 C, D): the land under a square from nine heights (Sites.probe asks sixteen; the stop at a good score
	 * never fired there, so every try paid for all sixteen), and how many of them stand under the sea.
	 */
	static Sites.Probe probe(ServerLevel lv, int x, int z, int half, int[] wet) {
		net.minecraft.world.level.chunk.ChunkGenerator gen = lv.getChunkSource().getGenerator();
		net.minecraft.world.level.levelgen.RandomState rs = lv.getChunkSource().randomState();
		int[] hs = new int[9];
		int i = 0, sea = lv.getSeaLevel();
		for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) {
			int h = gen.getBaseHeight(x - half + a * half, z - half + b * half, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
			if (h <= sea) wet[0]++;
			hs[i++] = h;
		}
		java.util.Arrays.sort(hs);
		int y = Math.max(sea + 2, hs[5]);
		return new Sites.Probe(x, y, z, (hs[8] - hs[0]) + wet[0] * 21 + Math.max(0, y - 110) * 2);
	}

	/**
	 * 2.5.1.2 (Fable 81 B): how much nearer a point stands to another sect's lands than to this sect's own (above 0: on a
	 * neighbour's doorstep). -1 in a world without the sect lands, or for a sect without lands.
	 */
	static double doorstep(ServerLevel lv, String sect, int x, int z) {
		if (!Landforms.sectLands(lv.getChunkSource().getGenerator())) return -1;
		double own = Double.MAX_VALUE, other = Double.MAX_VALUE;
		for (SectLand.Land l : SectLandFunction.lands(lv)) {
			if (l.sect() == null || l.reach() <= 0) continue;   // a wild volcano is no sect's doorstep
			double e = Math.hypot(x - l.x(), z - l.z()) - l.reach();
			if (sect.equals(l.sect())) own = Math.min(own, e); else other = Math.min(other, e);
		}
		return own == Double.MAX_VALUE ? -1 : own - other;
	}

	/**
	 * Give every seat a zone and every town its zones: {seats given, seats dropped, named zones, zones in all}. Deterministic:
	 * the seats in the data's order, the towns by id, ties to the town with the fewest named families.
	 */
	static int[] allocate(WorldData d, Map<String, WorldData.Site> market) {
		List<WorldData.Site> towns = new ArrayList<>();
		for (WorldData.Site o : d.sites) if (o.parent == null && ("city".equals(o.kind) || "capital".equals(o.kind)) && o.planV >= TownWards.HOUSES) towns.add(o);
		towns.sort(Comparator.comparing(o -> o.id));
		Map<WorldData.Site, List<String>> named = new LinkedHashMap<>();
		for (WorldData.Site t : towns) named.put(t, new ArrayList<>());
		List<String> done = new ArrayList<>();
		int given = 0, dropped = 0;
		for (var e : Families.SEATS.entrySet()) {
			String seat = e.getKey();
			if (done.contains(seat)) continue;
			String mate = Families.mate(seat);
			List<String> group = mate != null && Families.SEATS.containsKey(mate) && !done.contains(mate) ? List.of(seat, mate) : List.of(seat);
			WorldData.Site t = choose(d, seat, e.getValue(), group, towns, named, market);
			done.addAll(group);
			if (t == null) { dropped += group.size(); MyriadThunder.LOGGER.warn("No town with room for {}", group); continue; }
			named.get(t).addAll(group);
			given += group.size();
		}
		int nz = 0, all = 0;
		for (WorldData.Site t : towns) {
			int k = TownWards.kind(t);
			List<String> seats = new ArrayList<>(named.get(t));
			Random r = new Random(t.seed ^ 0x5EA75EEDL);
			int extra = EXTRA[k][0] + r.nextInt(EXTRA[k][1] - EXTRA[k][0] + 1);
			while (seats.size() < CAP[k] && extra-- > 0) seats.add("");
			List<String> looks = new ArrayList<>();
			for (String s : seats) looks.add(s.isEmpty() ? "" : Families.palette(s) + ":" + (d.seatsV >= 3 ? com.myriadthunder.core.Banners.of(s, d.seed) : Families.dye(s)));   // 2.5.1.6: banners near the sect's colour, by tier
			t.seats = seats;
			t.looks = looks;
			t.families = seats.size();
			nz += named.get(t).size();
			int est = 0;
			for (String s : named.get(t)) if (Families.established(s)) est++;
			MyriadThunder.LOGGER.info("Seats of {} ({}{}): {} named {}, {} procedural, {} in compounds", t.name, new String[]{"small town", "town", "city", "capital"}[k], t.near == null ? "" : ", market town of " + t.near, named.get(t).size(), named.get(t), seats.size() - named.get(t).size(), t.planV >= TownWards.FULL ? est : 0);
			all += seats.size();
		}
		return new int[]{given, dropped, nz, all};
	}

	static int room(WorldData.Site t, Map<WorldData.Site, List<String>> named) { return CAP[TownWards.kind(t)] - named.get(t).size(); }

	/**
	 * Whether a group of seats fits a town: room for its zones, and (2.5.1.3, plan generation 18) no more established houses than
	 * the town has compound slots (TownWards.COMPOUNDS: two in a small town, four in a town or a city, none in the capital).
	 */
	static boolean fits(WorldData.Site t, Map<WorldData.Site, List<String>> named, List<String> group) {
		if (room(t, named) < group.size()) return false;
		if (t.planV < TownWards.FULL) return true;
		int n = 0;
		for (String s : named.get(t)) if (Families.established(s)) n++;
		for (String s : group) if (Families.established(s)) n++;
		return n == 0 || n <= TownWards.compounds(TownWards.kind(t));
	}

	/** The town a seat goes to: where its lore puts it if there is room, else the nearest town with room. */
	static WorldData.Site choose(WorldData d, String seat, String where, List<String> group, List<WorldData.Site> towns, Map<WorldData.Site, List<String>> named, Map<String, WorldData.Site> market) {
		switch (where) {
			case "capital" -> { for (WorldData.Site t : towns) if ("capital".equals(t.kind) && fits(t, named, group)) return t; return fewest(towns, named, group, 2); }
			case "city" -> {
				// "a town far from the Palace": the city with room farthest from that sect, never its market town
				String far = Families.FAR.get(seat);
				WorldData.Site home = far == null ? null : Sites.homeOf(d, far);
				if (home != null) {
					WorldData.Site best = null;
					double bd = -1;
					for (WorldData.Site t : towns) {
						if (TownWards.kind(t) != TownWards.CITY || far.equals(t.near) || !fits(t, named, group)) continue;
						double dist = Math.hypot(t.x - home.x, t.z - home.z);
						if (dist > bd) { bd = dist; best = t; }
					}
					if (best != null) return best;
				}
				return fewest(towns, named, group, 2);
			}
			case "town" -> { WorldData.Site t = fewest(towns, named, group, 1); return t != null ? t : fewest(towns, named, group, 2); }
			default -> {
				WorldData.Site m = market.get(where);
				if (m != null && fits(m, named, group)) return m;
				WorldData.Site home = Sites.homeOf(d, where);
				WorldData.Site best = null;
				double bd = Double.MAX_VALUE;
				for (WorldData.Site t : towns) {
					if ("capital".equals(t.kind) || !fits(t, named, group)) continue;
					double dist = home == null ? 0 : Math.hypot(t.x - home.x, t.z - home.z);
					if (dist < bd) { bd = dist; best = t; }
				}
				return best;
			}
		}
	}

	/** Of the towns of this size and below (1: towns and small towns, 2: cities too; never the capital), the one with fewest named seats and room. */
	static WorldData.Site fewest(List<WorldData.Site> towns, Map<WorldData.Site, List<String>> named, List<String> group, int size) {
		WorldData.Site best = null;
		for (WorldData.Site t : towns) {
			if ("capital".equals(t.kind) || !fits(t, named, group)) continue;
			int k = TownWards.kind(t);
			if (size == 1 ? k > TownWards.TOWN : k != TownWards.CITY) continue;
			if (best == null || named.get(t).size() < named.get(best).size()) best = t;
		}
		return best;
	}
}
