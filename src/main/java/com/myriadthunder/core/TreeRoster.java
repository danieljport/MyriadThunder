package com.myriadthunder.core;

import com.myriadthunder.world.WorldData;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2.5.1.7: rosters built from the family trees at siting (seatsV 4 worlds), the wing's household and the Emperor.
 * Roster.house, Roster.family and EstateRoster are never changed: older worlds and their late towns keep calling them.
 *
 * OWNER: WP-H (release design w517/design.md, section 3.2, section 3.4 item 3, D-H4 to D-H7, D-X3).
 *
 * A tree household is the seat's family's household list (exactly members_target people), in a fixed order (D-H5): the
 * head, the heirs, the stewards, the office holders (tree order), the wardens, then everyone else in tree order. Names,
 * sexes, realms, ages and title slugs come from the trees; each member keeps its pid. Only j and ms are drawn, from
 * new Random(seed ^ 0x7EE5EEDL) (†, D-H6), with the 2.5.1.6 shapes. Post keys stay patriarch|matriarch, heir, steward,
 * office, warden and kin: the trees' partners, servants and kin all take kin (their tree role is read by pid).
 */
public final class TreeRoster {
	private TreeRoster() {}

	/** † The salt of the j and ms draws (D-H6). */
	public static final long SALT = 0x7EE5EEDL;
	/** The Emperor's pid (D-X3). */
	public static final String EMPEROR = "xuan:9";
	/** The posts in roster order after the head. */
	static final String[] ORDER = {"heir", "steward", "office", "warden"};

	/** An estate's household from the trees (D-H4, D-H5). */
	public static List<Roster.Member> estate(String seat, long seed) { return seat(seat, seed, true); }

	/** A town seat's household from the trees (D-H7). Called from Sites.house when trees is set. */
	public static List<Roster.Member> house(String seat, long seed) { return seat(seat, seed, true); }

	/** House Xuan's household minus xuan:9, for the wing (PalaceWing.POSTS people, no leader): heir, steward, offices, wardens, then the rest. */
	public static List<Roster.Member> wing(long seed) { return seat("xuan", seed, false); }

	/** The tree people at home at a seat, in roster order: the head first (when wanted), then the posts of ORDER, then everyone else. */
	static List<FamilyTrees.Person> ordered(String seat, boolean head) {
		List<FamilyTrees.Person> hh = FamilyTrees.household(seat);
		if (hh.isEmpty()) throw new IllegalArgumentException("no tree household for " + seat);
		List<FamilyTrees.Person> out = new ArrayList<>(hh.size());
		if (head) for (FamilyTrees.Person p : hh) if ("head".equals(p.o())) out.add(p);
		for (String role : ORDER) for (FamilyTrees.Person p : hh) if (role.equals(p.o())) out.add(p);
		for (FamilyTrees.Person p : hh) if (!"head".equals(p.o()) && !isPost(p.o())) out.add(p);
		return out;
	}

	static boolean isPost(String o) { for (String r : ORDER) if (r.equals(o)) return true; return false; }

	static List<Roster.Member> seat(String seat, long seed, boolean withHead) {
		List<FamilyTrees.Person> ps = ordered(seat, withHead);
		Random r = new Random(seed ^ SALT);
		List<Roster.Member> out = new ArrayList<>(ps.size());
		// the head's step: near the top of their realm, as Roster.house and EstateRoster draw it; the wing's top is the Emperor's
		int hr, hj;
		if (withHead) {
			FamilyTrees.Person hp = ps.get(0);
			if (!"head".equals(hp.o())) throw new IllegalStateException(seat + "'s household has no head first");
			hr = realm(hp.r());
			hj = Data.REALMS[hr].n() - 1 - r.nextInt(Math.min(3, Data.REALMS[hr].n()));
		} else {
			hr = realm(FamilyTrees.person(EMPEROR).r());
			hj = Data.REALMS[hr].n() - 1;
		}
		for (FamilyTrees.Person p : ps) {
			Roster.Member m = new Roster.Member();
			m.id = out.size();
			m.name = p.n();
			m.female = p.f();
			m.r = Math.min(realm(p.r()), hr);
			m.pid = p.i();
			m.title = p.t();
			m.age = p.g();
			if (withHead && m.id == 0) {
				m.rank = Data.RANK_LEADER;
				m.j = hj;
				m.ms = ms(Roster.stage(r, 0, Math.min(6, m.r + 1)));
				m.role = m.female ? "matriarch" : "patriarch";
			} else {
				boolean post = isPost(p.o());
				m.rank = 0;
				m.j = r.nextInt(Data.REALMS[m.r].n());
				m.ms = ms(post ? Roster.stage(r, 0, Math.min(6, m.r + 1)) : Roster.stage(r, 0, Math.max(0, m.r)));
				if (m.r == hr) m.j = Math.min(m.j, Math.max(0, hj - 1));
				m.role = post ? p.o() : "kin";
			}
			out.add(m);
		}
		return out;
	}

	static int realm(int r) { return Math.max(0, Math.min(10, r)); }
	static int ms(int ms) { return Math.max(0, Math.min(Data.M_STAGE_N - 1, ms)); }

	/**
	 * The capital's Emperor becomes xuan:9 (pid, tree name and sex, age, realm 7 at its last step), with no draws, so every
	 * family seed keeps its value; ms and his title ("The Emperor", by his role) are unchanged. Called once from
	 * Sites.townRaised for a capital at generation 21; a capital without an emperor, or one already crowned, is left alone.
	 */
	public static void crown(WorldData.Site capital) {
		if (capital == null || capital.roster == null) return;
		FamilyTrees.Person p = FamilyTrees.person(EMPEROR);
		if (p == null) throw new IllegalStateException("the trees hold no " + EMPEROR);
		for (Roster.Member m : capital.roster) if (EMPEROR.equals(m.pid)) return;
		for (Roster.Member m : capital.roster) {
			if (!"emperor".equals(m.role)) continue;
			m.pid = p.i();
			m.name = p.n();
			m.female = p.f();
			m.age = p.g();
			m.r = realm(p.r());
			m.j = Data.REALMS[m.r].n() - 1;
			m.title = p.t();
			return;
		}
	}

	/**
	 * The English title of each office holder's slug by member id from 0 (TitleText.en), "" for anyone else or a slug with no
	 * English: an estate spec's titles, as EstateRoster.titles gives them (EstateHousehold.title reads them for an office holder,
	 * by member id). Ends at the last office holder, and is empty when the household holds no office, as EstateRoster.titles.
	 */
	public static List<String> titles(List<Roster.Member> roster) {
		int last = -1;
		for (Roster.Member m : roster) if ("office".equals(m.role)) last = Math.max(last, m.id);
		List<String> out = new ArrayList<>();
		for (int id = 0; id <= last; id++) {
			Roster.Member m = id < roster.size() ? roster.get(id) : null;
			String t = m != null && m.id == id && "office".equals(m.role) && m.title != null ? TitleText.en(m.title) : null;
			out.add(t == null ? "" : t);
		}
		return out;
	}
}
