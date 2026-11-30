package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Realm jumping (contents section 9, framework phase 4): challenging the master of the next region from the Peak of
 * your realm, the honest odds the altar shows, and what a win pays. Numbers marked in the contents as proposals.
 */
public final class Jump {
	private Jump() {}

	static final String P = Lang.NS + "jump.";

	/** A win one realm up: drops are tripled, and this is the chance of a Heaven-Defying encounter. */
	public static final int DROPS = 3;
	public static final double HEAVEN_DEFYING = 0.10;

	/** At the last step (or the Peak stage) of the realm that counts: the altar offers the master above. */
	public static boolean atPeak(Cultivator c, Rules.D d) {
		if (d.tau >= 11) return false;
		boolean qi = c.path().qi() && d.tau == d.tauC;
		if (qi) return c.r < Data.TRUE_IMMORTAL && c.j >= Data.REALMS[Math.min(c.r, 11)].n() - 1;
		return c.path().martial() && c.ms % 3 == 2;
	}

	/** The region tier the altar calls for this cultivator now (1 to 10). */
	public static int tier(Cultivator c, Rules.D d) { return Math.max(1, Math.min(Math.min(10, c.regions), (int) Math.floor(d.tau))); }

	/** null if the master one realm up may be challenged, else why not (encoded). */
	public static String whyNot(Cultivator c, Rules.D d) {
		if (!atPeak(c, d)) return Lang.dk(P + "why.peak", "Only from the Peak of your realm may you challenge the master above it.");
		if ((int) Math.floor(d.tau) + 1 > 10) return Lang.dk(P + "why.top", "No region lies above yours.");
		return null;
	}

	/**
	 * The honest odds of beating a foe one realm up, by the jumpcheck arena's own maths: { as you fight now (your
	 * slotted loadout, no burst), built for it (phase choice, combos and a Blood Essence Pill) }.
	 */
	public static double[] odds(Cultivator c) {
		Rules.D d = Rules.derive(c);
		int r = Math.max(1, Math.min(9, (int) Math.floor(d.tau)));
		// the foe is measured against a typical cultivator at this Peak, not against you: rescale your own numbers
		double typ = Rules.expectedK(r, Data.REALMS[r].n() - 1) / Math.max(1e-9, d.k);
		Arena.Typical self = Arena.Typical.of(List.of(c));
		Arena.Typical t = self.scaled(typ);
		return new double[]{Arena.winRate(List.of(c), t, 1, Arena.TYPICAL, 40, 17), Arena.winRate(List.of(c), t, 1, Arena.BUILT, 40, 19)};
	}

	/** What a win one realm up pays (besides the triple drops). Returns the messages to show, encoded. */
	public static List<String> win(Cultivator c, int tier, Random rng) {
		List<String> out = new ArrayList<>();
		c.jumps++;
		if (c.willAura < Combat.WILL_AURA_MAX) {
			c.willAura++;
			out.add(Lang.k(P + "aura", c.willAura, Math.round(100 * Combat.WILL_AURA * c.willAura)));
		}
		c.chronicle.add(Lang.say(P + "chronicle", "Life %s: defeated the master of %s, a realm above, at %s.", c.lives, Data.REGIONS[tier].name(), Rules.hours(c)));
		if (rng.nextDouble() < HEAVEN_DEFYING) {
			c.heavenDefying++;
			String gift = heavenDefying(c, rng);
			out.add(gift);
		}
		return out;
	}

	/** A Heaven-Defying encounter: a method you can practise (one you do not know), or else purity for your body. */
	public static String heavenDefying(Cultivator c, Random rng) {
		List<Methods.Method> can = new ArrayList<>();
		for (Methods.Method m : Methods.ALL.values())
			if ((m.sources().contains("encounter") || m.sources().contains("master")) && !c.methods.known.containsKey(m.id()) && Methods.whyNot(c, m) == null && Methods.whyNotLearn(c, m) == null) can.add(m);
		if (!can.isEmpty() && (c.phys == null || rng.nextBoolean())) {
			Methods.Method m = can.get(rng.nextInt(can.size()));
			Methods.learn(c, m.id());
			return Lang.k(P + "defy.method", Lang.k(m.key()));
		}
		if (c.phys != null) {
			Physiques.purityLevel(c);
			return Lang.k(P + "defy.purity", Physiques.purity(c));
		}
		return Lang.k(P + "defy.none");
	}

	static void init() {
		Lang.def(P + "aura", "Will-Aura %s: realm pressure on you is %s%% lighter.");
		Lang.def(P + "defy.method", "Heaven-Defying encounter! In the master's lair you find the %s, and take it in.");
		Lang.def(P + "defy.purity", "Heaven-Defying encounter! The master's essence tempers your body: purity %s.");
		Lang.def(P + "defy.none", "Heaven-Defying encounter! Heaven itself takes note of you.");
		Lang.def(P + "title", "Heaven-Challenging Altar");
		Lang.def(P + "sub", "Your realm: %s");
		Lang.def(P + "here", "Challenge the master of %s");
		Lang.def(P + "below", "Call the master below (%s)");
		Lang.def(P + "above", "Challenge above your realm: the master of %s");
		Lang.def(P + "odds", "Honest odds: %s%% as you fight now, %s%% built for it (the right phase, combos, a Blood Essence Pill). Realm pressure on you: %s%%.");
		Lang.def(P + "pays", "A win pays triple spoils, a level of Will-Aura (realm pressure 5% lighter, up to four), a chronicle entry, and a 1 in 10 chance of a Heaven-Defying encounter.");
		Lang.def(P + "won", "You have defeated a master a realm above your own.");
		Lang.def(P + "pressure", "Realm pressure: %s%%");
		Lang.def(Lang.NS + "item.talisman.done", "The talisman burns: +%s%% damage for %s seconds.");
		Lang.def(P + "gulf", "The gulf: two realms apart. Your blows barely reach, and your arts take no hold.");
	}
}
