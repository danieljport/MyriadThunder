package com.myriadthunder.world;

import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;
import com.myriadthunder.core.NamelessTree;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.TreeRoster;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 2.5.1.7: PRINTS21, the prints of plan generation 21 (release design w517/design.md, section 5.2), so that a later build
 * cannot move what 2.5.1.7 worlds draw. Run from PieceProbe's towns chain (./gradlew townprints). OWNER: WP-R.
 *
 * In order:
 * 1. the capital at generation 21 (CharterChecks.town21: the plan 20 prints' capital, every seat filled, at TownWards.CHARTER),
 *    its digest (EstatePrints.digest: cells, ground and zones, posts) and cells;
 * 2. the small town, the town and the city at generation 21, asserted equal to PRINTS20's plan 20 values (a check, no print:
 *    the Charter Courts and the wing are the capital's only);
 * 3. the 38 estates at gate 0 with their tree households at generation 21 (PieceProbe.estateSite with planV 21 and trees,
 *    D-M2), each asserted planV 21 with a tree person at its head before its digest is taken, and put through the estate probe's
 *    checks as PRINTS20's are: the 31 seats whose spec is 2.5.1.6's are asserted equal to their PRINTS20 values (a check), and
 *    the seven whose spec the trees changed (NEW) are printed and pinned;
 * 4. roster digests, each member hashed by an explicit string (name|r|j|ms|role|female|rank|id|pid|title|age|rel) and then by
 *    People.title on a site that holds them: TreeRoster.estate for the 38 estates (on the sites of item 3), TreeRoster.house for
 *    the 60 town seats at three seeds, TreeRoster.wing at three seeds, and NamelessTree.of for 60 seeds.
 * Prints the Java literal of everything it took; with PRINTS21 empty it passes and asks for the literal to be pasted here.
 */
public final class Prints21 {
	private Prints21() {}

	/** Taken from the finished 2.5.1.7 tree (2026-11-28, WP-R): the capital, the seven new estates, then four roster digests. */
	static final long[] PRINTS21 = {
		// the capital at plan 21
		7452199193104625848L, 1951771L,
		// the seven new estates at gate 0 with their tree households, in EstateSeats.ORDER
		-3455932602742181396L, 31160L, 6884116813993380864L, 27763L, -7202294254230015620L, 28591L, 5087738658647806641L, 14611L,
		-7423939571761381403L, 14673L, -2597072652293226816L, 17122L, -3682235236132329250L, 4749L,
		// tree rosters: the 38 estates, the 60 town seats, the wing, the nameless families. 2.5.1.8: the first three pinned again
		// for the trees' r2 ages (2.5.1.7: 2380819847365205433L, -2747466788543197098L, 2083653517951713065L); the land is unchanged
		-2330970253354009531L, -2276341530473847738L, -2329223297228513151L, 9218805417636775143L};

	/** The estates whose 2.5.1.7 spec differs from 2.5.1.6's (D-H3 and Wen, TreeChecks): their gate 0 prints are new pins. */
	static final Set<String> NEW = Set.of("wen", "xuan_b1", "xuan_b2", "shangguan_b1", "wen_b2", "lei", "gong");

	static final long GOLDEN = 0x9E3779B97F4A7C15L;

	static int bad;

	static void fail(String what) { bad++; System.out.println("townprints: FAIL plan 21: " + what); }

	static long member(long h, WorldData.Site s, Roster.Member m) {
		h = 31 * h + (m.name + "|" + m.r + "|" + m.j + "|" + m.ms + "|" + m.role + "|" + m.female + "|" + m.rank + "|" + m.id
			+ "|" + m.pid + "|" + m.title + "|" + m.age + "|" + m.rel).hashCode();
		return 31 * h + String.valueOf(People.title(s, m)).hashCode();
	}

	static long roster(long h, WorldData.Site s, List<Roster.Member> ro) {
		for (Roster.Member m : ro) h = member(h, s, m);
		return h;
	}

	/** A family site of a seat's house (as RosterPrints.houses makes them). */
	static WorldData.Site seatSite(String seat) {
		WorldData.Site s = RosterPrints.family();
		s.house = Families.houseOf(seat).id;
		s.branch = Families.branch(seat) != null ? seat : null;
		s.family = Families.surname(s.house);
		return s;
	}

	/** Draw and check everything, and compare with PRINTS21 (or print it when PRINTS21 is empty). Returns the number of failures. */
	public static int run() {
		bad = 0;
		long t0 = System.nanoTime();
		List<Long> got = new ArrayList<>();
		List<String> names = new ArrayList<>();
		long[] p20 = EstatePrints.PRINTS20;
		// 1. the capital at generation 21
		{
			WorldData.Site s = CharterChecks.town21();
			if (s.planV != TownWards.CHARTER) fail("the capital is drawn at plan " + s.planV);
			Blueprint b = Sites.draw(s);
			got.add(EstatePrints.digest(b)); got.add((long) b.cells()); names.add("capital at plan 21");
		}
		// 2. the small town, the town and the city at 21 draw as at 20
		int towns = 0;
		for (int k = 0; k < TownWards.CAPITAL; k++) {
			WorldData.Site s = EstatePrints.town20(k);
			s.planV = TownWards.CHARTER;
			Blueprint b = Sites.draw(s);
			int at = p20.length - 8 + 2 * k;
			long d = EstatePrints.digest(b);
			if (d != p20[at] || b.cells() != p20[at + 1]) fail("town kind " + k + " at plan 21 is not its plan 20 print (" + d + ", " + b.cells() + "; was " + p20[at] + ", " + p20[at + 1] + ")");
			else towns++;
		}
		// 3. the 38 estates with their tree households at gate 0
		List<String> order = EstateSeats.ORDER;
		int same = 0, checked = 0;
		long estates = 1125899906842597L;
		for (int i = 0; i < order.size(); i++) {
			String seat = order.get(i);
			WorldData.Site s = PieceProbe.estateSite(seat, 0, EstatePrints.seed(i), PieceProbe.ROLLING, TownWards.CHARTER, true);
			if (s.planV != TownWards.CHARTER || s.roster == null || s.roster.isEmpty() || s.roster.get(0).pid == null) {
				fail("estate " + seat + " is not a tree estate at plan 21 (planV " + s.planV + ")");
				continue;
			}
			long[] p = new long[2];
			int b = PieceProbe.estate(s, false, bp -> { p[0] = EstatePrints.digest(bp); p[1] = bp.cells(); });
			if (b > 0) fail("estate " + seat + " at plan 21: its checks failed (the lines above)");
			else checked++;
			if (NEW.contains(seat)) { got.add(p[0]); got.add(p[1]); names.add("estate " + seat + " at plan 21"); }
			else if (p[0] != p20[2 * i] || p[1] != p20[2 * i + 1]) fail("estate " + seat + " at plan 21 is not its plan 20 print (" + p[0] + ", " + p[1] + "; was " + p20[2 * i] + ", " + p20[2 * i + 1] + ")");
			else same++;
			estates = roster(estates, s, s.roster);
		}
		if (same + NEW.size() != order.size()) fail(same + " estates as at plan 20 and " + NEW.size() + " new do not make the " + order.size());
		// 4. the roster digests
		long houses = 1125899906842597L, wing = 1125899906842597L, nameless = 1125899906842597L;
		for (String seat : Families.SEATS.keySet()) {
			WorldData.Site s = seatSite(seat);
			for (long seed = 1; seed <= 3; seed++) houses = roster(houses, s, TreeRoster.house(seat, seed * GOLDEN));
		}
		{
			WorldData.Site s = RosterPrints.family();
			s.id = PalaceWing.ID; s.house = "xuan"; s.family = Families.surname("xuan"); s.tier = 6;
			for (long seed = 1; seed <= 3; seed++) wing = roster(wing, s, TreeRoster.wing(seed * GOLDEN));
		}
		{
			WorldData.Site s = RosterPrints.family();
			List<String> res = Families.reserved();
			for (long seed = 1; seed <= 60; seed++) nameless = roster(nameless, s, NamelessTree.of(seed * GOLDEN, res));
		}
		got.add(estates); names.add("tree rosters of the 38 estates");
		got.add(houses); names.add("tree rosters of the " + Families.SEATS.size() + " town seats");
		got.add(wing); names.add("the wing's rosters");
		got.add(nameless); names.add("nameless families");
		System.out.println("townprints: plan 21 checks: " + towns + " of 3 towns and " + same + " of " + (order.size() - NEW.size()) + " estates as at plan 20, "
			+ checked + " of " + order.size() + " tree estates pass the estate checks");
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 21 {" + sb + "}");
		int changed = 0;
		if (PRINTS21.length == 0) System.out.println("townprints: no plan 21 prints kept yet");
		else for (int i = 0; i < Math.max(got.size(), PRINTS21.length); i++) {
			Long g = i < got.size() ? got.get(i) : null;
			if (g != null && i < PRINTS21.length && g == PRINTS21[i]) continue;
			changed++;
			String what = i < 2 ? names.get(0) + (i == 1 ? ", cells" : "") : i < 2 + 2 * NEW.size() ? names.get(i / 2) + (i % 2 == 1 ? ", cells" : "") : i - NEW.size() - 1 < names.size() ? names.get(i - NEW.size() - 1) : "?";
			System.out.println("townprints: FAIL plan 21 print " + i + " (" + what + ") " + g + " (was " + (i < PRINTS21.length ? PRINTS21[i] : null) + ")");
		}
		System.out.println("townprints: plan 21, " + got.size() + " prints, " + changed + " changed (" + (System.nanoTime() - t0) / 1_000_000 + " ms)");
		return changed + bad;
	}
}
