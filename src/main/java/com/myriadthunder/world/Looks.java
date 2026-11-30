package com.myriadthunder.world;

import com.myriadthunder.core.Families;
import com.myriadthunder.core.FamilyTrees;
import com.myriadthunder.core.LookCode;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.TreeRoster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * 2.5.1.7: the look of a family member (design w517 section 3.6 item 4, D-L3 to D-L5, Addendum B). OWNER: WP-L.
 *
 * <p>A code computed on the server and synced as {@code Npc.LOOK}; the client composes it over the robe {@code People.skin} picks
 * (client/creature/NpcLooks). Kind "family" only (D-L4): estates, town families and seats, village families, the Xuan wing.
 * A person of the trees (a member with a pid) wears the trees' look; anyone else gets one by the walk of {@link LookCode}.
 *
 * <p>A group is every family site whose root is the same (the root itself only when it is a family site, such as an estate).
 * Townsfolk, envoys and staff on the root's own roster are never in it. The group's codes are cached per root on the server
 * thread and extended, never recomputed, when a family site is appended to the world's sites: so the walk after a restart, which
 * sees the same sites in the same saved order, gives every member the same code. Nothing here is saved, and no plan or roster
 * changes.
 *
 * <p>fix-looks: a group's tree people may stand on a site that comes after a per-world family in saved order (the capital's
 * town families come before the Xuan wing). So each group holds, from the start, the looks of every tree person who can ever
 * stand under its root ({@link #reserved}: the root's own pid members, the households of the root's named seats, and in a
 * capital the wing), worked out from the root's saved seats and the pack, never from the sites present: appending a site still
 * changes no earlier code. A world before the trees (seatsV below HouseSeats.TREES) has no tree people, so its set is empty
 * and its codes are those of 2.5.1.6's walk.
 */
public final class Looks {
	private Looks() {}

	/** Looks reach old worlds too (D-L5); if not, the switch is keyed on seatsV, never on a site's planV. */
	public static final boolean OLD_WORLDS = true;

	/** One root's walk: how far through the world's sites it has looked, and each member's code by "site#member". */
	static final class Group {
		final String root;
		final LookCode.Walk walk = new LookCode.Walk();
		final Map<String, Integer> codes = new HashMap<>();
		final Map<String, Integer> walked = new HashMap<>();   // site id: members walked
		final List<String> sites = new ArrayList<>();
		int scanned, order;
		Group(String root) { this.root = root; }
	}

	private static WorldData owner;
	private static final Map<String, Group> GROUPS = new HashMap<>();

	/** A member's look code, 0 for none (every kind but "family"). Hooked in People.body and the family head's bout (Gates.spar). */
	public static int code(WorldData.Site s, Roster.Member m) { return code(WorldData.peek(), s, m); }

	/** As {@link #code(WorldData.Site, Roster.Member)} in a given world (coretest; the game passes WorldData.peek()). */
	static int code(WorldData d, WorldData.Site s, Roster.Member m) {
		if (s == null || m == null || !"family".equals(s.kind)) return 0;
		if (!OLD_WORLDS && (d == null || d.seatsV < HouseSeats.TREES)) return 0;
		if (m.pid != null) { int c = LookCode.tree(m.pid); if (c != 0) return c; }   // the trees' own look: fixed by the pid
		if (d == null || !d.sites.contains(s)) return LookCode.assign(List.of(LookCode.of(0, s.id, m)))[0];   // a site of no world (a probe): alone
		synchronized (GROUPS) {
			Group g = group(d, s);
			Integer c = g.codes.get(s.id + "#" + m.id);
			if (c == null) c = late(g, s, m);
			return c;
		}
	}

	/** The root whose family sites make one group. */
	static WorldData.Site root(WorldData d, WorldData.Site s) {
		if (s.parent == null) return s;
		WorldData.Site r = d.site(s.parent);
		return r == null ? s : r;
	}

	static boolean of(WorldData.Site t, WorldData.Site root) {
		return "family".equals(t.kind) && (t == root || root.id.equals(t.parent));
	}

	/** The group of s's root, extended over every site appended since it last looked. */
	static Group group(WorldData d, WorldData.Site s) {
		if (owner != d) { GROUPS.clear(); owner = d; }
		WorldData.Site root = root(d, s);
		Group g = GROUPS.get(root.id);
		if (g == null) {
			GROUPS.put(root.id, g = new Group(root.id));
			for (String pid : reserved(d, root)) g.walk.reserve(pid);
		}
		for (; g.scanned < d.sites.size(); g.scanned++) {
			WorldData.Site t = d.sites.get(g.scanned);
			if (of(t, root)) walk(g, t);
		}
		return g;
	}

	/**
	 * The pids of every tree person who can ever stand in the group of this root, in pid order: the root's own pid members (an
	 * estate), the households of the root's named seats (TreeRoster.house's people, Sites.townRaised's rule for a named seat), and
	 * in a capital House Xuan's household less the Emperor (TreeRoster.wing, PalaceWing). Read from the root's saved seats and the
	 * pack only, so it does not change as sites are appended. Empty in a world before the trees (the one new-world test, D-G2).
	 */
	public static List<String> reserved(WorldData d, WorldData.Site root) {
		TreeSet<String> out = new TreeSet<>();
		if (d == null || root == null || d.seatsV < HouseSeats.TREES) return List.of();
		if ("family".equals(root.kind) && root.roster != null) for (Roster.Member m : root.roster) if (m.pid != null) out.add(m.pid);
		if (root.seats != null) for (String seat : root.seats)
			if (seat != null && !seat.isEmpty() && Families.houseOf(seat) != null) for (FamilyTrees.Person p : FamilyTrees.household(seat)) out.add(p.i());
		if ("capital".equals(root.kind)) for (FamilyTrees.Person p : FamilyTrees.household(WING_HOUSE)) if (!TreeRoster.EMPEROR.equals(p.i())) out.add(p.i());
		return new ArrayList<>(out);
	}

	/** The house of the capital's wing (PalaceWing.raise: house "xuan", roster TreeRoster.wing). */
	static final String WING_HOUSE = "xuan";

	/** Walk a site's members: pid people by pid, then the rest by id, the dead included (LookCode.ORDER). */
	private static void walk(Group g, WorldData.Site t) {
		int order = g.order++;
		g.sites.add(t.id);
		List<LookCode.Person> people = new ArrayList<>(t.roster.size());
		Map<LookCode.Person, Roster.Member> by = new HashMap<>();
		for (Roster.Member m : t.roster) { LookCode.Person p = LookCode.of(order, t.id, m); people.add(p); by.put(p, m); }
		people.sort(LookCode.ORDER);
		for (LookCode.Person p : people) g.codes.put(t.id + "#" + by.get(p).id, g.walk.add(p));
		g.walked.put(t.id, t.roster.size());
	}

	/** A member the walk has not seen (a family roster does not grow today; if one did, the newcomer is walked at the end). */
	private static int late(Group g, WorldData.Site s, Roster.Member m) {
		int c = g.walk.add(LookCode.of(g.order++, s.id, m));
		g.codes.put(s.id + "#" + m.id, c);
		return c;
	}

	/** Forget every group (LooksTour's restart; also when the world changes). */
	public static void clear() {
		synchronized (GROUPS) { GROUPS.clear(); owner = null; }
	}

	/**
	 * coretest (fix-looks): a capital whose town families come before its named seat and the wing in saved order. In a world of
	 * the trees every per-world person keeps clear of every tree person of the group (no shared head key, two strong
	 * differences), tree people keep the pack's looks and an appended site moves no code; in a 2.5.1.6 world (seatsV 3) the
	 * reserved set is empty and every code is the plain walk's, as 2.5.1.6 drew it.
	 */
	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		String seat = null;
		for (var e : Families.SEATS.entrySet()) if ("capital".equals(e.getValue()) && !FamilyTrees.household(e.getKey()).isEmpty()) { seat = e.getKey(); break; }
		check.accept(seat != null, "looks: the data seats a house with a tree household in the capital");
		if (seat == null) return;
		for (int v : new int[]{HouseSeats.TREES, 3}) {
			boolean trees = v >= HouseSeats.TREES;
			WorldData d = new WorldData();
			d.seatsV = v;
			WorldData.Site cap = new WorldData.Site();
			cap.id = "town_0"; cap.kind = "capital";
			cap.seats = new ArrayList<>(List.of(seat, "", "", "", "", "", "", "", "", "", "", ""));
			d.add(cap);
			for (int k = 1; k < cap.seats.size(); k++) d.add(site("family_town_0_" + k, cap.id, trees ? com.myriadthunder.core.NamelessTree.of(0x10C5L * k, Families.reserved()) : Roster.family(0x10C5L * k, Families.reserved())));
			d.add(site("family_town_0_0", cap.id, trees ? TreeRoster.house(seat, 0x5EA7L) : Roster.house(seat, 0x5EA7L, true)));
			if (trees) d.add(site(PalaceWing.ID, cap.id, TreeRoster.wing(0x3A1A2EL)));
			List<String> held = reserved(d, cap);
			clear();
			List<Integer> codes = new ArrayList<>();
			List<LookCode.Person> people = new ArrayList<>();
			List<Boolean> world = new ArrayList<>();
			int order = 0;
			for (WorldData.Site t : d.sites) {
				if (t == cap) continue;
				for (Roster.Member m : t.roster) { codes.add(code(d, t, m)); people.add(LookCode.of(order, t.id, m)); world.add(m.pid == null); }
				order++;
			}
			if (!trees) {
				int[] plain = LookCode.assign(people);
				boolean same = plain.length == codes.size();
				for (int i = 0; same && i < plain.length; i++) same = plain[i] == codes.get(i);
				check.accept(held.isEmpty() && same, "looks: a 2.5.1.6 capital (seatsV 3) reserves no one and every code is the plain walk's (" + held.size() + " reserved)");
				continue;
			}
			int want = FamilyTrees.household(seat).size() + PalaceWing.POSTS;
			int shared = 0, close = 0, moved = 0, pids = 0;
			for (int i = 0; i < codes.size(); i++) {
				if (!world.get(i)) { pids++; if (codes.get(i) != LookCode.tree(people.get(i).pid())) moved++; continue; }
				int[] a = LookCode.decode(codes.get(i));
				for (int q = 0; q < codes.size(); q++) {
					if (q == i) continue;
					if (LookCode.headKey(codes.get(i)) == LookCode.headKey(codes.get(q))) shared++;
					if (LookCode.strongDiff(a, LookCode.decode(codes.get(q))) < 2) close++;
				}
			}
			check.accept(held.size() == want && pids == want, "looks: a capital of the trees reserves its seat's household and the wing up front (" + held.size() + " reserved, " + pids + " tree people, " + want + " wanted)");
			check.accept(shared == 0 && close == 0 && moved == 0, "looks: the capital's town families, walked before its seat and the wing, keep clear of every tree person (" + shared + " shared head keys, " + close + " close, " + moved + " tree looks moved)");
			d.add(site("family_town_0_12", cap.id, com.myriadthunder.core.NamelessTree.of(0xADDL, Families.reserved())));
			boolean kept = true;
			int i = 0;
			for (WorldData.Site t : d.sites) if (t != cap && !t.id.equals("family_town_0_12")) for (Roster.Member m : t.roster) kept &= code(d, t, m) == codes.get(i++);
			check.accept(kept, "looks: a family site appended to the capital changes no earlier code");
			clear();
		}
	}

	private static WorldData.Site site(String id, String parent, List<Roster.Member> roster) {
		WorldData.Site f = new WorldData.Site();
		f.id = id; f.kind = "family"; f.parent = parent; f.roster = roster;
		return f;
	}

	/** For LooksTour: the root ids whose groups are cached, and the sites of one group in walk order. */
	public static List<String> groupSites(WorldData d, WorldData.Site s) {
		synchronized (GROUPS) { return new ArrayList<>(group(d, s).sites); }
	}
}
