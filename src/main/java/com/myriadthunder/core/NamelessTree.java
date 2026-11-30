package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 2.5.1.7: a per-world tree for a nameless family of a seatsV 4 world (town and village families): 4 to 8 living people
 * with age and rel filled, by the family generator's rules (D-H8). Old worlds keep Roster.family(seed) and
 * Roster.family(seed, reserved) exactly.
 *
 * OWNER: WP-H (release design w517/design.md, section 3.4 item 4, D-H8, D-H9).
 *
 * The household: the head (Roster.HEAD_ODDS for the realm, at least 48 † and inside the realm's life); a living partner
 * 80 % of the time †, else the head is widowed (a late partner, not in the roster); their children, each at least 18 †
 * younger than the younger parent and old enough for their realm; and, when the count allows, the eldest child's partner
 * and their children. Ids in that order. Names are unique; the blood of the family takes its surname, drawn from
 * Roster.SURNAMES minus the named houses' (Families.reserved()), and partners take another such surname. Roles: the head
 * patriarch or matriarch (Data.RANK_LEADER), the eldest child heir, everyone else kin.
 *
 * rel (saved, D-H9): comma-separated keys inside the site: f=&lt;father id&gt;, m=&lt;mother id&gt;, p=&lt;partner id&gt;, and the bare
 * word w for a parent whose partner is dead. A child lists only its living parents, so a child with one parent listed has a
 * widowed parent.
 */
public final class NamelessTree {
	private NamelessTree() {}

	/** † The random's salt (D-H8). */
	public static final long SALT = 0xFA113L;
	/** † The youngest plausible age at each realm 0 to 7 (the generator's MIN_AGE). */
	public static final int[] MIN_AGE = {8, 14, 18, 30, 50, 80, 120, 180};
	/** † The head's least age; a parent's least lead on a child; a living partner's odds in 100. */
	public static final int HEAD_AGE = 48, GAP = 18, PARTNER = 80;
	/** 2.5.1.8 (ages r2): the youngest age at each realm for town and village families, the tier 1 row from simulated play
	 *  (five roots, cultivator path; families-trees/ages-r2/report.md). Used in worlds sited from 2.5.1.8 (HouseSeats.AGES). */
	public static final int[] MIN_AGE_R2 = {10, 11, 15, 43, 75, 109, 143, 171};
	/** The row this draw uses (a draw may run off the server thread). */
	static final ThreadLocal<int[]> ROW = ThreadLocal.withInitial(() -> MIN_AGE);

	static int minAge(int realm) { return ROW.get()[Math.max(0, Math.min(7, realm))]; }
	/** The oldest anyone of a realm is drawn: 80 % of its lifespan. */
	static int maxAge(int realm) { return (int) (Data.LIFESPAN[Math.max(0, Math.min(10, realm))] * 0.8); }
	static int between(Random r, int lo, int hi) { return hi <= lo ? lo : lo + r.nextInt(hi - lo + 1); }

	/** One person before the roster is made: sex, realm, age, given and surname. */
	static final class P { boolean female; int r; int age; String sur; int id; }

	/** Called from Sites.family when d.seatsV >= HouseSeats.TREES. The same seed and reserved list give the same people. */
	public static List<Roster.Member> of(long seed, List<String> reserved) { return of(seed, reserved, false); }

	/** As {@link #of(long, List)}; ages2: the 2.5.1.8 minimum ages ({@link #MIN_AGE_R2}) instead of the first ones. */
	public static List<Roster.Member> of(long seed, List<String> reserved, boolean ages2) {
		ROW.set(ages2 ? MIN_AGE_R2 : MIN_AGE);
		try { return draw(seed, reserved); } finally { ROW.remove(); }
	}

	static List<Roster.Member> draw(long seed, List<String> reserved) {
		final int CHILD = minAge(0);
		List<String> pool = new ArrayList<>();
		for (String n : Roster.SURNAMES) if (!reserved.contains(n)) pool.add(n);
		if (pool.isEmpty()) throw new IllegalStateException("every surname is reserved");
		Random r = new Random(seed ^ SALT);
		int n = between(r, 4, 8);
		// the head: a realm by HEAD_ODDS, an age of at least 48 inside the realm's life
		double x = r.nextDouble();
		int hr = 1;
		for (int g = 1; g < Roster.HEAD_ODDS.length; g++) { if (x < Roster.HEAD_ODDS[g]) { hr = g; break; } x -= Roster.HEAD_ODDS[g]; }
		String surname = pool.get(r.nextInt(pool.size()));
		P head = new P();
		head.female = r.nextInt(100) < 42;
		head.r = hr;
		head.sur = surname;
		head.age = between(r, Math.max(HEAD_AGE, minAge(hr)), Math.max(Math.max(HEAD_AGE, minAge(hr)), maxAge(hr)));
		List<P> all = new ArrayList<>();
		all.add(head);
		// a living partner, or a late one; a living partner is old enough that every child can be 18 younger
		P partner = null;
		if (r.nextInt(100) < PARTNER) {
			partner = new P();
			partner.female = !head.female;
			partner.r = fit(Math.max(0, hr - r.nextInt(2)), hr, 0);
			partner.sur = other(r, pool, surname);
			int lo = Math.max(HEAD_AGE - 4, minAge(partner.r));
			partner.age = Math.max(lo, Math.min(maxAge(partner.r), head.age + between(r, -8, 4)));
			partner.r = fit(partner.r, hr, partner.age);
			all.add(partner);
		}
		int rest = n - all.size();
		// the eldest child's own partner and children, when the count allows
		boolean married = rest >= 3 && r.nextInt(100) < 55;
		int grand = married ? between(r, 1, Math.min(2, rest - 2)) : 0;
		int kids = rest - (married ? 1 + grand : 0);
		int younger = partner == null ? head.age : Math.min(head.age, partner.age);
		int top = younger - GAP;   // the oldest a child may be
		List<P> children = new ArrayList<>();
		for (int k = 0; k < kids; k++) {
			P c = new P();
			c.female = r.nextInt(100) < 45;
			c.sur = surname;
			c.age = between(r, k == 0 && married ? Math.min(top, 2 * GAP + CHILD) : CHILD, top);
			children.add(c);
		}
		children.sort((a, b) -> Integer.compare(b.age, a.age));
		if (married && children.get(0).age < 2 * GAP + CHILD) { // no room for the eldest's children: they are the head's instead
			for (int k = 0; k < 1 + grand; k++) { P c = new P(); c.female = r.nextInt(100) < 45; c.sur = surname; c.age = between(r, CHILD, top); children.add(c); }
			children.sort((a, b) -> Integer.compare(b.age, a.age));
			married = false;
			grand = 0;
		}
		for (int k = 0; k < children.size(); k++) {
			P c = children.get(k);
			// most of a family stands one to three realms under its head (Roster.family's drop); the heir one under
			int drop = k == 0 && hr >= 2 ? 1 : Math.min(hr, 1 + (int) Math.floor(Math.abs(r.nextGaussian()) * 1.4));
			c.r = fit(Math.max(0, hr - drop), hr, c.age);
			while (c.r < hr && c.age > maxAge(c.r)) c.r++;   // never older than the realm's life (a child is 18 under the head, so the head's realm holds)
			c.age = Math.min(c.age, maxAge(c.r));
		}
		all.addAll(children);
		P eldest = children.get(0), spouse = null;
		List<P> grandkids = new ArrayList<>();
		if (married) {
			spouse = new P();
			spouse.female = !eldest.female;
			spouse.sur = other(r, pool, surname);
			spouse.age = Math.max(GAP + CHILD, Math.min(top, eldest.age + between(r, -6, 6)));
			spouse.r = fit(Math.max(0, eldest.r - r.nextInt(2)), hr, spouse.age);
			spouse.age = Math.max(GAP + CHILD, Math.min(spouse.age, maxAge(spouse.r)));
			all.add(spouse);
			int gtop = Math.min(eldest.age, spouse.age) - GAP;
			for (int k = 0; k < grand; k++) {
				P g = new P();
				g.female = r.nextInt(100) < 45;
				g.sur = surname;
				g.age = between(r, CHILD, gtop);
				g.r = fit(Math.max(0, Math.min(eldest.r, spouse.r) - 1 - r.nextInt(2)), hr, g.age);
				while (g.r < hr && g.age > maxAge(g.r)) g.r++;
				g.age = Math.min(g.age, maxAge(g.r));
				grandkids.add(g);
			}
			grandkids.sort((a, b) -> Integer.compare(b.age, a.age));
			all.addAll(grandkids);
		}
		for (int k = 0; k < all.size(); k++) all.get(k).id = k;
		// names: each given name dealt once, so no two people share a full name
		List<String> men = EstateRoster.pool(false), women = EstateRoster.pool(true);
		Collections.shuffle(men, r);
		Collections.shuffle(women, r);
		Set<String> taken = new HashSet<>();
		List<Roster.Member> out = new ArrayList<>();
		int hj = 0;
		for (P p : all) {
			Roster.Member m = new Roster.Member();
			m.id = p.id;
			m.female = p.female;
			m.r = p.r;
			m.age = p.age;
			m.name = name(p, p.female ? women : men, taken);
			if (p == head) {
				m.rank = Data.RANK_LEADER;
				m.j = Data.REALMS[hr].n() - 1 - r.nextInt(Math.min(3, Data.REALMS[hr].n()));
				m.ms = Math.max(0, Math.min(Data.M_STAGE_N - 1, Roster.stage(r, 0, Math.min(6, hr + 1))));
				m.role = m.female ? "matriarch" : "patriarch";
				hj = m.j;
			} else {
				m.j = r.nextInt(Data.REALMS[m.r].n());
				m.ms = Math.max(0, Math.min(Data.M_STAGE_N - 1, Roster.stage(r, 0, Math.max(0, m.r))));
				if (m.r == hr) m.j = Math.min(m.j, Math.max(0, hj - 1));
				m.role = p == eldest ? "heir" : "kin";
			}
			out.add(m);
		}
		// relations inside the site
		for (P c : children) out.get(c.id).rel = parents(head, partner, c.id == eldest.id && spouse != null ? spouse : null);
		out.get(head.id).rel = partner != null ? "p=" + partner.id : "w";
		if (partner != null) out.get(partner.id).rel = "p=" + head.id;
		if (spouse != null) {
			out.get(spouse.id).rel = "p=" + eldest.id;
			for (P g : grandkids) out.get(g.id).rel = parents(eldest, spouse, null);
		}
		return out;
	}

	/** "f=a,m=b" for a child of these parents (a late partner is left out), with ",p=c" for a child's own partner. */
	static String parents(P a, P b, P own) {
		StringBuilder sb = new StringBuilder();
		for (P q : new P[]{a, b}) if (q != null && !q.female) sb.append(sb.isEmpty() ? "" : ",").append("f=").append(q.id);
		for (P q : new P[]{a, b}) if (q != null && q.female) sb.append(sb.isEmpty() ? "" : ",").append("m=").append(q.id);
		if (own != null) sb.append(",p=").append(own.id);
		return sb.toString();
	}

	/** The highest realm at most want (and the head's) that this age is old enough for; an age of 0 asks only for the cap. */
	static int fit(int want, int cap, int age) {
		int r = Math.max(0, Math.min(want, cap));
		if (age > 0) while (r > 0 && age < minAge(r)) r--;
		return r;
	}

	/** Another surname of the pool than the family's, for a partner who married in. */
	static String other(Random r, List<String> pool, String not) {
		if (pool.size() < 2) return not;
		String s;
		do s = pool.get(r.nextInt(pool.size())); while (s.equals(not));
		return s;
	}

	/** The next given name whose full name nobody of the family holds. */
	static String name(P p, List<String> deck, Set<String> taken) {
		while (!deck.isEmpty()) {
			String given = deck.remove(0);
			if (given.equalsIgnoreCase(p.sur)) continue;
			String full = p.sur + " " + given;
			if (taken.add(full)) return full;
		}
		String full = p.sur + " " + (p.female ? Roster.GIVEN_F[0] : Roster.GIVEN_M[0]) + " the Younger";
		for (int k = 2; !taken.add(full); k++) full = p.sur + " " + (p.female ? Roster.GIVEN_F[0] : Roster.GIVEN_M[0]) + " " + k;
		return full;
	}
}
