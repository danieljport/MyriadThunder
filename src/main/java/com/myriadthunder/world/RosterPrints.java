package com.myriadthunder.world;

import com.myriadthunder.core.EstateRoster;
import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;
import com.myriadthunder.core.Roster;

import java.util.List;

/**
 * 2.5.1.7 (design D-M3): fingerprints of the rosters an older world keeps, with the name tag each member wears, taken from
 * the published 2.5.1.6 tree before any 2.5.1.7 edit and never taken again. Each member is hashed by an explicit string,
 * name|r|j|ms|role|female|rank|id, and then by People.title on a site of the kind that holds them, so a new saved field never
 * enters a print and every old-world name tag is pinned. Five prints: the procedural families of a world with named houses
 * (Roster.family(seed, reserved)), the procedural families of older worlds (Roster.family(seed)), 60 seeds each; the 38
 * estates' households (EstateRoster.estate, seed EstatePrints.seed(i)) on a site carrying the 2.5.1.6 spec; and the named
 * houses at every town seat (Roster.house), at five to nine people and at full size, three seeds each. Run from the
 * townprints task (PieceProbe towns), where the game's classes load.
 */
final class RosterPrints {
	private RosterPrints() {}

	/** Taken on the untouched 2.5.1.6 tree (2026-11-27): family(seed, reserved), family(seed), estates, houses, houses at full size. */
	static final long[] ROSTERS2516 = {-5292418591031472785L, 8501910099042013333L, 4014973412660805552L, -2365200539444765143L, 1412488107309561675L};

	static final String[] WHAT = {"families (reserved surnames)", "families", "estate households", "town houses", "town houses at full size"};

	static long member(long h, WorldData.Site s, Roster.Member m) {
		h = 31 * h + (m.name + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female + "|" + m.rank + "|" + m.id).hashCode();
		return 31 * h + String.valueOf(People.title(s, m)).hashCode();
	}

	static WorldData.Site family() {
		WorldData.Site s = new WorldData.Site();
		s.kind = "family"; s.id = "family_print";
		return s;
	}

	static long families(boolean reserved) {
		long h = 1125899906842597L;
		WorldData.Site s = family();
		List<String> res = Families.reserved();
		for (long seed = 1; seed <= 60; seed++) {
			long sd = seed * 0x9E3779B97F4A7C15L;
			for (Roster.Member m : reserved ? Roster.family(sd, res) : Roster.family(sd)) h = member(h, s, m);
		}
		return h;
	}

	/** A seat's estate site as a 2.5.1.6 world holds it: plan 20, the spec Estates.spec gives (gate 0, the prints' world and sea). */
	static WorldData.Site estateSite(String seat, long seed) {
		WorldData.Site s = new WorldData.Site();
		s.kind = "family"; s.id = "family_estate_" + seat; s.planV = TownWards.ESTATES;
		s.seed = seed;
		s.estate = Estates.spec(seat, seed, 0, EstatePrints.WORLD, EstatePrints.SEA, "print");
		s.family = Families.surname(s.estate.house);
		s.house = s.estate.house; s.branch = s.estate.mark; s.tier = s.estate.tier;
		return s;
	}

	static long estates() {
		long h = 1125899906842597L;
		List<String> order = EstateSeats.ORDER;
		for (int i = 0; i < order.size(); i++) {
			WorldData.Site s = estateSite(order.get(i), EstatePrints.seed(i));
			for (Roster.Member m : EstateRoster.estate(order.get(i), EstatePrints.seed(i))) h = member(h, s, m);
		}
		return h;
	}

	static long houses(boolean full) {
		long h = 1125899906842597L;
		for (String seat : Families.SEATS.keySet()) {
			WorldData.Site s = family();
			s.house = Families.houseOf(seat).id;
			s.branch = Families.branch(seat) != null ? seat : null;
			s.family = Families.surname(s.house);
			for (long seed = 1; seed <= 3; seed++) for (Roster.Member m : Roster.house(seat, seed * 0x9E3779B97F4A7C15L, full)) h = member(h, s, m);
		}
		return h;
	}

	/** Take the prints and compare with ROSTERS2516 (or print them when it is empty). Returns the number of failures. */
	static int run() {
		long[] got = {families(true), families(false), estates(), houses(false), houses(true)};
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: rosters 2.5.1.6 {" + sb + "} (" + EstateSeats.ORDER.size() + " estates, " + Families.SEATS.size() + " seats)");
		if (ROSTERS2516.length == 0) { System.out.println("townprints: no 2.5.1.6 roster prints kept yet"); return 0; }
		int bad = 0;
		for (int i = 0; i < Math.max(got.length, ROSTERS2516.length); i++) {
			Long g = i < got.length ? got[i] : null, w = i < ROSTERS2516.length ? ROSTERS2516[i] : null;
			if (g != null && g.equals(w)) continue;
			bad++;
			System.out.println("townprints: FAIL rosters 2.5.1.6 print " + i + " (" + (i < WHAT.length ? WHAT[i] : "?") + ") " + g + " (was " + w + ")");
		}
		System.out.println("townprints: rosters 2.5.1.6, " + got.length + " prints, " + bad + " changed");
		return bad;
	}
}
