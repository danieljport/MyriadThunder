package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The scripture pavilion (2.4.13, feature 3), the rules without Minecraft: each floor of a sect's library keeps the
 * methods of one rank. A disciple copies a method to a jade slip at a shelf of that floor, paying its contribution once
 * the copy is done and sitting with it for the reading time; the core disciples' floor and above also want their
 * master's leave. A slip is sealed to its sect and rank: anyone else reads the words and keeps nothing.
 */
public final class Pavilion {
	private Pavilion() {}

	static final String P = Lang.NS;

	/** Reading time to copy a slip, by the floor's rank (†: one minute on the ground floor, a minute more for each floor up). */
	public static int copySec(int rank) { return 60 * (1 + Math.max(0, rank)); }

	/** The favour with one's master at which they give leave to copy from the core disciples' floor and above (†). */
	public static final double LEAVE_FAVOUR = 6;

	/** The rank a floor of the library keeps (as SectPlan draws them: ground 0, then one rank a floor, up to the grand elders). */
	public static int floorRank(int floor) { return floor <= 0 ? 0 : Math.min(Data.RANK_GRAND, floor); }

	/** The methods on a floor of this sect's library. */
	public static List<Data.Canon> shelf(String sect, int rank) {
		List<Data.Canon> l = new ArrayList<>();
		Data.Sect S = sect == null ? null : Data.sect(sect);
		if (S == null) return l;
		for (Data.Canon C : Data.CANONS) if (C.rank() == rank && Data.canonSold(C, S)) l.add(C);
		return l;
	}

	/** Does copying this method want the master's leave? The core floor and above, unless one is an elder oneself. */
	public static boolean wantsLeave(Cultivator c, Data.Canon C) { return C.rank() >= Data.RANK_CORE && c.rank < Data.RANK_ELDER; }

	public static boolean hasLeave(Cultivator c) { return c.master != null && c.favour >= LEAVE_FAVOUR; }

	/** null if this cultivator may copy the method to a slip now, else why not (encoded). */
	public static String whyNotCopy(Cultivator c, Data.Canon C) {
		Data.Sect S = c.sect == null ? null : Data.sect(c.sect);
		if (S == null || !Data.canonSold(C, S)) return Lang.dk(P + "pavilion.why.sect", "Your sect's library does not keep it.");
		if (c.canons.contains(C.id()) || c.methods.known.containsKey(Methods.ofCanon(C.id()))) return Lang.dk(P + "pavilion.why.known", "You know it already.");
		if (c.rank < C.rank()) return Lang.dk(P + "pavilion.why.rank", "Kept for %s and above.", Lang.k(P + "pavilion.rank." + C.rank()));
		if (wantsLeave(c, C) && !hasLeave(c)) return c.master == null
			? Lang.dk(P + "pavilion.why.master", "The core floor's scriptures are copied only with a master's leave. Become an elder's personal disciple first.")
			: Lang.dk(P + "pavilion.why.leave", "Your master has not given you leave yet: their favour must reach %s (it is %s).", Math.round(LEAVE_FAVOUR), Math.round(c.favour));
		if (c.merit < C.cost()) return Lang.dk(P + "pavilion.why.merit", "Copying it costs %s contribution. You hold %s.", Math.round(C.cost()), Math.round(c.merit));
		return null;
	}

	/** null if this cultivator can learn from a slip of the method, sealed to the sect and rank, else why not (encoded). */
	public static String whyNotRead(Cultivator c, String method, String sect, int minRank) {
		Methods.Method m = Methods.get(method);
		if (m == null) return Lang.dk(P + "pavilion.slip.blank", "The slip is blank.");
		if (sect != null && !sect.isEmpty() && !sect.equals(c.sect)) {
			Data.Sect S = Data.sect(sect);
			return Lang.dk(P + "pavilion.slip.sealed", "The slip is sealed to the %s. The words slide away from you.", S == null ? sect : S.name());
		}
		if (c.rank < minRank) return Lang.dk(P + "pavilion.slip.rank", "The words slide away: this slip is for %s and above.", Lang.k(P + "pavilion.rank." + Math.max(0, Math.min(Data.RANK_GRAND, minRank))));
		if (c.methods.known.containsKey(method)) return Lang.dk(P + "pavilion.why.known", "You know it already.");
		return null;
	}

	/** Learn the method of a slip (already checked with whyNotRead): it becomes known and the main method, as a canon bought did. */
	public static void read(Cultivator c, String method) {
		Methods.Method m = Methods.get(method);
		if (m == null) return;
		if (m.canon() != null && !c.canons.contains(m.canon())) c.canons.add(m.canon());
		Methods.learn(c, method);
		Methods.grants(c, m, null);
		Methods.setMain(c, method);
	}

	/** What the Sect screen says of a scripture not yet known: it is copied at the pavilion now, not bought from the screen. */
	public static String screenWhy(Data.Canon C) {
		return Lang.dk(P + "pavilion.screen", "Copy it to a jade slip at a shelf of the library pavilion, on the floor kept for %s, then read the slip.", Lang.k(P + "pavilion.rank." + Math.max(0, Math.min(Data.RANK_GRAND, C.rank()))));
	}

	public static void init() {
		Lang.def(P + "pavilion.why.sect", "Your sect's library does not keep it.");
		Lang.def(P + "pavilion.why.known", "You know it already.");
		Lang.def(P + "pavilion.why.rank", "Kept for %s and above.");
		Lang.def(P + "pavilion.why.master", "The core floor's scriptures are copied only with a master's leave. Become an elder's personal disciple first.");
		Lang.def(P + "pavilion.why.leave", "Your master has not given you leave yet: their favour must reach %s (it is %s).");
		Lang.def(P + "pavilion.why.merit", "Copying it costs %s contribution. You hold %s.");
		Lang.def(P + "pavilion.slip.blank", "The slip is blank.");
		Lang.def(P + "pavilion.slip.sealed", "The slip is sealed to the %s. The words slide away from you.");
		Lang.def(P + "pavilion.slip.rank", "The words slide away: this slip is for %s and above.");
		Lang.def(P + "pavilion.rank.0", "outer disciples");
		Lang.def(P + "pavilion.rank.1", "inner disciples");
		Lang.def(P + "pavilion.rank.2", "core disciples");
		Lang.def(P + "pavilion.rank.3", "elders");
		Lang.def(P + "pavilion.rank.4", "grand elders");
		Lang.def(P + "pavilion.floor", "%s: the scriptures kept for %s.");
		Lang.def(P + "pavilion.shelf", "Pick a scripture to copy to a jade slip. Stay on this floor while you copy; the contribution is paid when the slip is done.");
		Lang.def(P + "pavilion.copy", "Copy the %s: %s contribution, %s min");
		Lang.def(P + "pavilion.copy.start", "You lay out a blank slip and begin to copy the %s. Stay on this floor for %s min.");
		Lang.def(P + "pavilion.copy.left", "Copying the %s: %s s left.");
		Lang.def(P + "pavilion.copy.lost", "You leave the floor, and the half-copied slip crumbles. Nothing is paid.");
		Lang.def(P + "pavilion.copy.done", "The slip is done: the %s, sealed to your sect. Contribution -%s. Right-click it to read it.");
		Lang.def(P + "pavilion.copy.busy", "You are copying the %s already.");
		Lang.def(P + "pavilion.empty", "The shelves of this floor hold nothing for your sect.");
		Lang.def(P + "pavilion.read", "You read the slip, and the %s settles into you. The slip's light goes out.");
		Lang.def(P + "pavilion.screen", "Copy it to a jade slip at a shelf of the library pavilion, on the floor kept for %s, then read the slip.");
		Lang.def(P + "pavilion.title", "Library pavilion");
	}
}
