package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.TreeRoster;

/**
 * 2.5.1.7: House Xuan's wing in the palace, "The Inner Court" (design 3.1 item 8, 3.2, D-X1 to D-X6): the child site
 * family_capital_xuan of a generation 21 capital (kind "family", house "xuan", tier 6, the wing's box), its household from the
 * trees (TreeRoster.wing: Xuan's household less the Emperor, who keeps the throne), and its rota: at most HOME of the POSTS at
 * home on a day, the OFFICERS always among them, the rest turning by TURN a day, as a tier 5 estate's (EstateHousehold.present).
 *
 * The counts are frozen here (D-G4): TownWards.palace draws the wing's posts and beds from them and never reads the trees;
 * TreeChecks asserts POSTS against the trees. Nobody in the wing is a leader, so a death there never starts a succession.
 */
public final class PalaceWing {
	private PalaceWing() {}

	/** Frozen at generation 21 (D-G4): posts under the key "xuan", beds, and the officers always at home. TreeChecks asserts POSTS against the trees. */
	public static final int POSTS = 119, BEDS = 40, OFFICERS = 14;
	/**
	 * The most of the wing at home on one day, and how many of the rest the rota turns over a day. 2.5.1.8 (ruling 5, Daniel
	 * 2026-11-29): House Xuan's attendants count among the household, and four in five of it are at home each day (was a tier 5
	 * estate's 30).
	 */
	public static final int HOME = POSTS * 4 / 5, TURN = EstateHousehold.TURN;
	/** 2.5.1.8 (ruling 14): the imperial heir Xuan Chuan, and the branch whose estate is the Eastern Palace. */
	public static final String HEIR_EAST = "xuan:11", EAST = "xuan_b1";

	/** Whether Xuan Chuan spends clock day {@code day} at the Eastern Palace (else in the wing): by chance, one or the other, never both. */
	public static boolean east(long day) { return new java.util.SplittableRandom(day ^ SALT ^ 0xEA57L).nextInt(2) == 1; }

	/** The wing's site id. */
	public static final String ID = "family_capital_xuan";
	/** The wing's roster random: TreeRoster.wing(capital seed ^ SALT). */
	static final long SALT = 0x3A1A2EL;

	public static boolean is(WorldData.Site s) { return s != null && ID.equals(s.id) && "family".equals(s.kind); }

	/** The wing's household as a child site of a capital at planV >= TownWards.CHARTER; skips it when it exists. Called from Sites.townRaised. */
	public static void raise(WorldData d, WorldData.Site capital, Blueprint b) {
		if (capital == null || capital.planV < TownWards.CHARTER || !"capital".equals(capital.kind)) return;
		if (d.site(ID) != null) return;
		WorldData.Zone zn = null;
		for (WorldData.Zone q : b.zones) if (q.name.equals("palacewing0")) zn = q;
		if (zn == null) { MyriadThunder.LOGGER.warn("{} has no wing zone palacewing0", capital.name); return; }
		WorldData.Site f = new WorldData.Site();
		f.planV = Sites.PLAN_V;
		f.id = ID; f.kind = "family"; f.house = "xuan"; f.tier = 6; f.parent = capital.id;
		f.seed = capital.seed ^ SALT;
		f.x = zn.cx(); f.y = zn.y0; f.z = zn.cz();
		f.x0 = zn.x0; f.x1 = zn.x1; f.z0 = zn.z0; f.z1 = zn.z1;
		f.zones.add(zn);
		f.roster = TreeRoster.wing(f.seed);
		f.family = com.myriadthunder.core.Families.surname("xuan");
		f.name = TownWards.WING_NAME;
		f.grade = Math.min(3, Math.max(0, f.roster.get(0).r - 1));
		d.add(f);
		Sites.assign(f, b, "xuan");
	}

	/**
	 * Whether a member of the wing is at home on clock day {@code day} (D-X5); true for every site that is not the wing. The
	 * first OFFICERS of the roster (heir, steward, offices, wardens) are always at home; the rest take turns through a window
	 * of HOME - OFFICERS that moves on by TURN each day. Hooked in People.tick.
	 */
	public static boolean present(WorldData.Site s, Roster.Member m, long day) {
		if (!is(s)) return true;
		if (HEIR_EAST.equals(m.pid) && east(day)) return false;   // 2.5.1.8 (ruling 14): at the Eastern Palace today
		int n = s.roster.size();
		if (n <= HOME || m.id < OFFICERS) return true;
		int k = n - OFFICERS, c = Math.max(0, HOME - OFFICERS);
		return Math.floorMod((long) (m.id - OFFICERS) - (long) TURN * day, (long) k) < c;
	}
}
