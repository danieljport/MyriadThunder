package com.myriadthunder.core;

import com.myriadthunder.world.EstateHousehold;
import com.myriadthunder.world.EstateSpec;
import com.myriadthunder.world.Estates;
import com.myriadthunder.world.WorldData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 2.5.1.6: coretest's checks of the family estates (the estates design, section 8.1, checks 1 to 7, with O1's rota caps):
 * the seat table, the households, the rota, succession, the ring's geometry, the banners and the data the estates read.
 * Pure: no world, no game running. One call from {@link SelfTest#main}.
 */
public final class EstateChecks {
	private EstateChecks() {}

	static void check(boolean ok, String what) { SelfTest.check(ok, "estates: " + what); }

	public static void run() {
		table();
		rosters();
		rota();
		succession();
		ring();
		banners();
		data();
		System.out.println("Estates: " + EstateSeats.ALL.size() + " seats checked (table, households on 200 seeds, rota, succession, ring, banners, data)");
	}

	/* ------------------------------------------------------------------ 1. the table */

	static void table() {
		check(EstateSeats.ALL.size() == 38, "38 estate seats (" + EstateSeats.ALL.size() + ")");
		Set<String> seen = new HashSet<>();
		int house5 = 0, house4 = 0, house3 = 0, xuan = 0, branch4 = 0;
		for (int i = 0; i < EstateSeats.ALL.size(); i++) {
			EstateSeats.Seat s = EstateSeats.ALL.get(i);
			String id = s.id();
			check(seen.add(id), id + " is listed once");
			check(EstateSeats.ORDER.get(i).equals(id) && EstateSeats.seat(id) == s, id + " stands in ORDER at its place");
			Families.House h = Families.houseOf(id);
			Families.Branch b = Families.branch(id);
			check(h != null, id + " is a house or branch of the data");
			if (h == null) continue;
			check(!Families.SEATS.containsKey(id), id + " is not a town seat (Families.SEATS)");
			check(s.tier() == Families.tier(id), id + " has the data's tier");
			check((s.tier() == 5 && s.side() == 140) || (s.tier() == 4 && s.side() == 90) || (s.tier() == 3 && s.side() == 56), id + " has the side of its tier");
			int target = b != null ? b.members_target : h.members_target;
			check(s.people() == target, id + " keeps the data's members_target (" + s.people() + ", " + target + ")");
			boolean xuanB = b != null && "xuan".equals(b.parent);
			int lo, hi;
			if (xuanB) { lo = hi = 35; xuan++; }
			else if (b != null) { lo = hi = 18; if (s.tier() == 4) branch4++; }
			else if (s.tier() == 5) { lo = 45; hi = 70; house5++; }
			else if (s.tier() == 4) { lo = 26; hi = 35; house4++; }
			else { lo = 10; hi = 14; house3++; }
			check(target >= lo && target <= hi, id + " has " + target + " people, within " + lo + " to " + hi);
			check(EstateSeats.DRAWN.contains(s.drawn()), id + " is drawn as one of the 16 drawn archetypes (" + s.drawn() + ")");
			check(!s.chain().isEmpty() && "BIG".equals(s.chain().get(s.chain().size() - 1)), id + "'s chain ends in BIG");
			for (String rule : s.chain()) {
				String code = EstateSeats.code(rule);
				check(EstateSeats.RULES.contains(code), id + " names a known anchor rule (" + rule + ")");
				// a great house or princely line never names a rule that may give a small town (MT and NEAR are filtered for them)
				if (s.great()) check(!code.equals("RIM") && !code.equals("RIM-EAST") && !code.equals("SECT"), id + " names no small-town rule (" + rule + ")");
				String[] a = EstateSeats.args(rule);
				if (code.equals("MT") || code.equals("NEAR") || code.equals("SECT") || code.equals("CITY-NEAR")) check(a.length > 0 && Data.sect(a[0]) != null, id + "'s rule " + rule + " names a sect");
			}
			check(s.great() == (s.tier() == 5), id + " is great exactly at tier 5");
			check(s.wish() == null || s.wish().equals("cap") || s.wish().equals("land") || (s.wish().startsWith("land:") && Data.sect(s.wish().substring(5)) != null), id + " has a known side wish");
			check(s.rise() == 0 || s.rise() == 14 || s.rise() == 28, id + " wishes for flat land, a hill or a mountain");
			boolean closed = "closed".equals(h.openness);
			check(!(s.road() && closed), id + ": a closed estate wants no road");
			check(s.ground() == s.side() / 2 + (s.tier() == 5 ? 16 : s.tier() == 4 ? 12 : 10) && s.box() == s.ground() + 8, id + "'s ground and box halves");
			// the spec a print or a world takes from it
			EstateSpec e = Estates.spec(id, 0xE57A7E00L + i * 7919L, 0, 77, 63, "print");
			check(e.v == 1 && id.equals(e.seat) && h.id.equals(e.house) && s.drawn().equals(e.archetype) && e.tier == s.tier() && e.side == s.side() && e.ground == s.ground(), id + "'s spec carries its seat");
			check(1 + e.heirs + e.stewards + e.offices + e.wardens + e.kin == target, id + "'s spec counts every person once");
			check((e.mark != null) == (b != null), id + " draws a branch mark exactly when a branch");
			check(e.openness != null && e.openness.equals(h.openness), id + " takes its house's openness");
			check(e.road == s.road(), id + "'s spec wants a road as its table does");
			check(e.titles == null ? e.offices == 0 : e.titles.size() == 1 + e.heirs + e.stewards + e.offices, id + "'s titles run to its last office holder");
		}
		check(house5 == 6 && house4 == 12 && house3 == 6 && xuan == 4 && branch4 == 10, "6 great, 12 major and 6 established houses, 4 Xuan lines and 10 tier 4 branches (" + house5 + ", " + house4 + ", " + house3 + ", " + xuan + ", " + branch4 + ")");
		// the siting order: great houses, Xuan's lines, major houses, branches, then tier 3
		int[] group = new int[38];
		for (int i = 0; i < 38 && i < EstateSeats.ALL.size(); i++) {
			EstateSeats.Seat s = EstateSeats.ALL.get(i);
			boolean br = Families.branch(s.id()) != null;
			group[i] = s.tier() == 5 && !br ? 0 : s.tier() == 5 ? 1 : s.tier() == 4 && !br ? 2 : s.tier() == 4 ? 3 : 4;
		}
		boolean sorted = true;
		for (int i = 1; i < 38; i++) if (group[i] < group[i - 1]) sorted = false;
		check(sorted, "the seats are sited great houses first, then Xuan's lines, major houses, branches and tier 3");
		check(EstateSeats.seat("hu") == null && EstateSeats.seat("rong") == null && EstateSeats.seat("xuan") == null, "no estate for a town house, the memorial house or the throne");
	}

	/* ------------------------------------------------------------------ 2. the households */

	static void rosters() {
		// 2.5.1.7 (D-H11): the data's Wen Yin is a woman; the generation 20 household keeps its patriarch
		check(Families.house("wen").head.female, "the families data makes Wen Yin a woman");
		check(!EstateRoster.v1Female("wen") && EstateRoster.V1_SEX.keySet().equals(Set.of("wen")), "generation 20 reads Wen Yin as a man, and only Wen's head is pinned");
		boolean wenV1 = true;
		for (int n = 0; n < 20; n++) {
			Roster.Member wh = EstateRoster.estate("wen", n * 0x9E3779B97F4A7C15L + 17).get(0);
			wenV1 &= "patriarch".equals(wh.role) && !wh.female && "Wen Yin".equals(wh.name);
		}
		check(wenV1, "EstateRoster.estate(\"wen\", seed) still gives the patriarch Wen Yin on the v1 path");
		for (EstateSeats.Seat s : EstateSeats.ALL) {
			String id = s.id();
			Families.House h = Families.houseOf(id);
			Families.Branch b = Families.branch(id);
			int target = b != null ? b.members_target : h.members_target;
			int hr = Math.max(0, Math.min(10, (b != null ? b.head : h.head).realm));
			Set<String> kept = Roster.named(h);
			List<String> want = new ArrayList<>();
			want.add(EstateRoster.v1Female(id) ? "matriarch" : "patriarch");
			for (Families.Person p : EstateRoster.named(id)) want.add(p.role);
			int w = s.tier() >= 5 ? 4 : s.tier() == 4 ? 2 : "open".equals(h.openness) ? 0 : 1;
			check(EstateRoster.wardens(id) == w, id + " keeps " + w + " wardens");
			for (int k = 0; k < w; k++) want.add("warden");
			while (want.size() < target) want.add("kin");
			List<String> titles = EstateRoster.titles(id);
			String size = null, order = null, names = null, taken = null, realms = null, title = null, same = null;
			for (int n = 0; n < 200; n++) {
				long seed = n * 0x9E3779B97F4A7C15L + 17;
				List<Roster.Member> ro = EstateRoster.estate(id, seed);
				if (ro.size() != target && size == null) size = ro.size() + " people, not " + target;
				List<String> roles = new ArrayList<>();
				Set<String> nm = new HashSet<>();
				for (Roster.Member m : ro) {
					roles.add(m.role);
					if (!nm.add(m.name) && names == null) names = "two of seed " + seed + " are called " + m.name;
					boolean kin = m.role.equals("kin") || m.role.equals("warden");
					if (kin && kept.contains(m.name) && taken == null) taken = m.name + " (seed " + seed + ")";
					if (kin && (m.r < Math.max(0, hr - 4) || m.r > Math.max(0, hr - 2)) && realms == null) realms = m.name + " at realm " + m.r + " under a head of " + hr;
					if (m.role.equals("office") && (m.id >= titles.size() || titles.get(m.id).isEmpty()) && title == null) title = m.name + " holds no title";
					if (m.id != ro.indexOf(m) && order == null) order = m.name + " has id " + m.id;
				}
				if (!roles.equals(want) && order == null) order = "roles " + roles + ", not " + want;
				if (ro.get(0).rank != Data.RANK_LEADER && order == null) order = "the head is not of the leader's rank";
				List<Roster.Member> again = EstateRoster.estate(id, seed);
				for (int i = 0; i < ro.size() && same == null; i++) {
					Roster.Member a = ro.get(i), c = again.get(i);
					if (!a.name.equals(c.name) || !a.role.equals(c.role) || a.r != c.r || a.j != c.j || a.ms != c.ms || a.female != c.female) same = "seed " + seed + " differs at " + i;
				}
			}
			check(size == null, id + "'s household is exactly members_target: " + size);
			check(order == null, id + "'s household runs head, heir, steward, offices, wardens, kin: " + order);
			check(names == null, id + ": no two people share a name: " + names);
			check(taken == null, id + ": no kin takes a named person's name: " + taken);
			check(realms == null, id + ": kin stand two to four realms under the head: " + realms);
			check(title == null, id + ": every office holder has a title: " + title);
			check(same == null, id + ": the same seed gives the same household: " + same);
		}
		check(EstateRoster.pool(false).size() == 72 && EstateRoster.pool(true).size() == 68, "the estates deal from 72 men's and 68 women's given names");
		Set<String> all = new HashSet<>(EstateRoster.pool(false));
		check(all.size() == 72, "the men's given names are all different");
		Set<String> fem = new HashSet<>(EstateRoster.pool(true));
		check(fem.size() == 68, "the women's given names are all different");
	}

	/* ------------------------------------------------------------------ 3. the rota (O1) */

	static WorldData.Site site(String id, long seed) {
		WorldData.Site s = new WorldData.Site();
		s.id = "family_estate_" + id;
		s.kind = "family";
		s.seed = seed;
		s.estate = Estates.spec(id, seed, 0, 77, 63, "check");
		s.roster = EstateRoster.estate(id, seed);
		return s;
	}

	static void rota() {
		for (EstateSeats.Seat st : EstateSeats.ALL) {
			WorldData.Site s = site(st.id(), 0x5EED5L);
			int n = s.roster.size(), cap = st.tier() >= 5 ? 30 : st.tier() == 4 ? 22 : n, want = Math.min(n, cap);
			int off = EstateHousehold.officers(s.estate);
			String bad = null;
			Set<Integer> before = null;
			for (long day = 0; day <= 60 && bad == null; day++) {
				Set<Integer> home = new HashSet<>();
				for (Roster.Member m : s.roster) if (EstateHousehold.present(s, m, day)) home.add(m.id);
				if (home.size() != want) bad = "day " + day + ": " + home.size() + " at home, not " + want;
				for (int i = 0; i < off && bad == null; i++) if (!home.contains(i)) bad = "day " + day + ": officer " + i + " is away";
				if (before != null && bad == null) {
					int left = 0, came = 0;
					for (int i : before) if (!home.contains(i)) left++;
					for (int i : home) if (!before.contains(i)) came++;
					if (left > 4 || came > 4) bad = "day " + day + ": " + left + " left and " + came + " came";
				}
				before = home;
			}
			check(bad == null, st.id() + "'s rota keeps " + want + " of " + n + " at home, the officers always, at most four changing a day: " + bad);
		}
		// a site with no estate is never cut
		WorldData.Site plain = new WorldData.Site();
		Roster.Member m = new Roster.Member();
		m.id = 40;
		check(EstateHousehold.present(plain, m, 3), "a site with no estate keeps everyone at home");
	}

	/* ------------------------------------------------------------------ 4. succession */

	static Roster.Member person(List<Roster.Member> into, String role, int realm) {
		Roster.Member m = new Roster.Member();
		m.id = into.size();
		m.name = "Test " + role + " " + m.id;
		m.role = role;
		m.r = realm;
		m.rank = role.equals("patriarch") ? Data.RANK_LEADER : 0;
		into.add(m);
		return m;
	}

	static void succession() {
		List<Roster.Member> ro = new ArrayList<>();
		Roster.Member head = person(ro, "patriarch", 5), heir = person(ro, "heir", 2), steward = person(ro, "steward", 3);
		person(ro, "office", 3);
		Roster.Member strong = person(ro, "kin", 4);
		head.dead = true;
		check(EstateHousehold.successor(ro) == heir, "a fallen estate head is followed by the heir");
		heir.dead = true;
		check(EstateHousehold.successor(ro) == steward, "with the heir dead, by the steward");
		steward.dead = true;
		check(EstateHousehold.successor(ro) == strong, "with heir and steward dead, by the strongest");
		for (Roster.Member x : ro) x.dead = true;
		check(EstateHousehold.successor(ro) == null, "with everyone dead, by nobody");
		// titles
		WorldData.Site s = site("murong", 9);
		for (Roster.Member x : s.roster) {
			String t = EstateHousehold.title(s, x);
			boolean ok = switch (x.role) {
				case "office" -> t != null && t.endsWith(" " + x.name) && t.length() > x.name.length() + 1;
				case "warden" -> ("Warden " + x.name).equals(t);
				case "heir" -> ("Heir " + x.name).equals(t);
				case "steward" -> ("Steward " + x.name).equals(t);
				default -> t == null;
			};
			check(ok, "murong's " + x.role + " " + x.name + " is titled " + t);
		}
	}

	/* ------------------------------------------------------------------ 5. the ring */

	static void ring() {
		Random r = new Random(81);
		String bad = null;
		for (int n = 0; n < 2000 && bad == null; n++) {
			int x0 = r.nextInt(4000) - 2000, z0 = r.nextInt(4000) - 2000;
			int[] a = {x0, z0, x0 + 100 + r.nextInt(1400), z0 + 100 + r.nextInt(1700)};
			int half = new int[]{94, 65, 46}[r.nextInt(3)];
			int side = r.nextInt(4), gap = EstateSeats.gap(r.nextInt(24), r.nextDouble());
			double t = r.nextDouble();
			int[] p = EstateSeats.point(a, half, side, gap, t);
			int ex0 = p[0] - half, ez0 = p[1] - half, ex1 = p[0] + half, ez1 = p[1] + half;
			int got = switch (side) { case 0 -> ez0 - a[3]; case 1 -> a[0] - ex1; case 2 -> a[1] - ez1; default -> ex0 - a[2]; };
			if (got != gap) bad = "side " + side + ": " + got + " from the anchor's box, not " + gap;
			boolean along = side == 0 || side == 2 ? p[0] >= a[0] - half && p[0] <= a[2] + half : p[1] >= a[1] - half && p[1] <= a[3] + half;
			if (!along && bad == null) bad = "side " + side + ": the middle stands beyond the side's corners";
			if (EstateSeats.gate(side) != ((side + 2) & 3) || EstateSeats.gate(side) == side) bad = "the gate of side " + side + " is not opposite it";
			// the gate faces back at the anchor: its way out points towards the anchor's middle
			int g = EstateSeats.gate(side);
			int gx = g == 1 ? -1 : g == 3 ? 1 : 0, gz = g == 0 ? 1 : g == 2 ? -1 : 0;
			if (bad == null && gx * ((a[0] + a[2]) / 2.0 - p[0]) + gz * ((a[1] + a[3]) / 2.0 - p[1]) <= 0) bad = "side " + side + ": the gate does not face the anchor";
		}
		check(bad == null, "every try's box keeps its gap from the anchor's box on its side, and its gate faces back: " + bad);
		boolean ring1 = true, ring2 = true, capN = false, wished = true;
		for (int n = 0; n < 1000; n++) {
			double u = n / 1000.0;
			int g1 = EstateSeats.gap(n % 12, u), g2 = EstateSeats.gap(12 + n % 12, u);
			if (g1 < 96 || g1 >= 384) ring1 = false;
			if (g2 < 96 || g2 >= 768) ring2 = false;
			for (int t = 0; t < 24; t++) if (EstateSeats.side(t, u, -1, true) == 2) capN = true;
			if (EstateSeats.side(n % 12, u, 1, false) != 1) wished = false;
		}
		check(ring1 && ring2, "the first ring's gaps run 96 to 384 and the second's 96 to 768");
		check(!capN, "no estate stands on the capital's north side (the altar mountain)");
		check(wished, "the first ring stands on the wished side");
		check(EstateSeats.side(12, 0.99, 1, false) == 3, "the second ring takes any side");
		// a gate going south from (0, 100): a box on its strip is hit, one just beside it is not
		check(EstateSeats.corridorHit(0, 100, 0, 1, 0, 400, 46), "a box on a gate's corridor is hit");
		check(EstateSeats.corridorHit(0, 100, 0, 1, 48 + 16 + 46, 400, 46), "a box at the corridor's edge is hit");
		check(!EstateSeats.corridorHit(0, 100, 0, 1, 48 + 16 + 46 + 1, 400, 46), "a box beside a gate's corridor is not hit");
		check(!EstateSeats.corridorHit(0, 100, 0, 1, 0, 100 + 640 + 16 + 46 + 1, 46), "a box beyond the corridor's end is not hit");
		check(EstateSeats.corridorHit(-440, -322, -1, 0, -900, -322, 94) && !EstateSeats.corridorHit(-440, -322, -1, 0, -900, -322 + 48 + 16 + 95, 94), "a west gate's corridor runs west");
	}

	/* ------------------------------------------------------------------ 6. banners */

	static void banners() {
		Set<String> dyes = Set.of(Banners.DYES);
		for (EstateSeats.Seat s : EstateSeats.ALL) {
			String bad = null;
			for (long seed = 1; seed <= 50 && bad == null; seed++) { String dye = Banners.of(s.id(), seed * 7919L); if (!dyes.contains(dye)) bad = dye; }
			check(bad == null, s.id() + " flies one of the 16 dyes on 50 worlds: " + bad);
		}
		check(Families.friend("gong") == null, "the Gong have no friendly tie");
		boolean wild = true;
		for (long seed = 1; seed <= 50; seed++) {
			Random r = new Random(seed * 0x9E3779B97F4A7C15L ^ "gong".hashCode() ^ 0xBA22E25L);
			if (!Banners.of("gong", seed).equals(Banners.wild(Families.tier("gong"), r))) wild = false;
		}
		check(wild, "the Gong's banner is drawn wild, by their tier");
	}

	/* ------------------------------------------------------------------ 7. the data */

	static void data() {
		Set<String> kinds = Set.of("open", "guarded", "closed");
		for (Families.House h : Families.houses().values()) {
			check(h.openness != null && kinds.contains(h.openness), "house " + h.id + " is open, guarded or closed (" + h.openness + ")");
			for (Families.Person p : h.roster_seed) if ("office".equals(p.role)) {
				check(p.title != null && !p.title.isBlank(), h.id + "'s office holder " + p.name + " has a title");
				check(p.duty != null && !p.duty.isBlank(), h.id + "'s office holder " + p.name + " has a duty");
			}
		}
	}
}
