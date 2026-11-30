package com.myriadthunder.world;

import com.myriadthunder.core.Roster;

import java.util.List;

/**
 * 2.5.1.6: how an estate's household lives (the estates design, section 6, with override O1): who is at home on a given
 * day, who takes the head's seat, and the titles the house's officers go by. Pure: nothing here is saved or reads the game,
 * so coretest checks it as it is. Every caller tests s.estate != null first; nothing here touches any other site.
 */
public final class EstateHousehold {
	private EstateHousehold() {}

	/** O1 (†11): the most people of an estate at home on one day, by tier (5, 4); a tier 3 estate has everyone at home. */
	public static final int HOME_5 = 30, HOME_4 = 22;
	/** How many kin the rota turns over from one day to the next. */
	public static final int TURN = 4;

	/** The most at home on a day for an estate of this tier, or Integer.MAX_VALUE for everyone. */
	public static int cap(int tier) { return tier >= 5 ? HOME_5 : tier == 4 ? HOME_4 : Integer.MAX_VALUE; }

	/** The head, heir, steward, office holders and wardens: the first members of the roster, always at home. */
	public static int officers(EstateSpec e) { return 1 + e.heirs + e.stewards + e.offices + e.wardens; }

	/**
	 * Whether a member is at home on clock day {@code day} (the world clock / 24000). Everyone keeps a bed and a post; on a
	 * given day a tier 5 estate keeps at most 30 at home and a tier 4 at most 22, the officers always among them, and the
	 * kin take turns through a window that moves on by four each day. A body already out is left until nobody is near.
	 */
	public static boolean present(WorldData.Site s, Roster.Member m, long day) {
		EstateSpec e = s.estate;
		if (e == null) return true;
		int n = s.roster.size(), cap = cap(e.tier);
		if (n <= cap) return true;
		if (m.rank == com.myriadthunder.core.Data.RANK_LEADER) return true;   // a successor from the kin is head, and the head is always home
		int off = officers(e);
		if (m.id < off) return true;
		int k = n - off, c = Math.max(0, cap - off);
		return Math.floorMod((long) (m.id - off) - (long) TURN * day, (long) k) < c;
	}

	/** Who takes an estate head's seat (†15): the living heir, else the living steward, else the strongest of the living. */
	public static Roster.Member successor(List<Roster.Member> roster) {
		for (Roster.Member m : roster) if (!m.dead && "heir".equals(m.role)) return m;
		for (Roster.Member m : roster) if (!m.dead && "steward".equals(m.role)) return m;
		return Roster.strongest(roster);
	}

	/**
	 * An estate member's title (†14): an office holder's data title ("Captain of the Nine Flags Murong Yuan"), "Warden",
	 * "Heir" or "Steward" before the name; null for anyone else (the head keeps "Patriarch" or "Matriarch").
	 */
	public static String title(WorldData.Site s, Roster.Member m) {
		EstateSpec e = s.estate;
		if (e == null || m.role == null) return null;
		switch (m.role) {
			case "office": {
				String t = e.titles != null && m.id >= 0 && m.id < e.titles.size() ? e.titles.get(m.id) : null;
				return t == null || t.isEmpty() ? null : t + " " + m.name;
			}
			case "warden": return "Warden " + m.name;
			case "heir": return "Heir " + m.name;
			case "steward": return "Steward " + m.name;
			default: return null;
		}
	}
}
