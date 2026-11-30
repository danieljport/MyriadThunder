package com.myriadthunder.core;

import com.myriadthunder.core.Hooks.EncounterKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What an encounter gives when the player opens it (release 2.4.32, the fix for "I can click them but nothing
 * happens"). The Encounter Director stands the thing in the world; this decides, in plain Java, what is behind it, so
 * that the rules can be tested without a world. The world side is {@code world.Encounters}.
 *
 * Every number here is a proposal (marked with a dagger in the release notes) until Daniel approves it.
 */
public final class EncounterRules {
	private EncounterRules() {}

	/** What is found. */
	public enum Gift {
		/** A method the player takes in at once (an elder's legacy, an inheritance). */
		METHOD,
		/** A method scroll, found in a sealed cave (the player reads it when they like). */
		METHOD_SCROLL,
		/** An ability scroll (a jade slip in a beast's den). */
		ABILITY_SCROLL,
		/** Qi crystals: the treasure when no method came with the event. */
		CRYSTALS,
		/** The Heaven-Defying gift: a method or purity, decided when it is opened (Jump.heavenDefying). */
		DEFY,
		/** A fight first (an inheritance trial, a Body Trial); the reward comes on a win. */
		TRIAL,
		/** Nothing to take: a sect war's standard says what to do. */
		NONE
	}

	/**
	 * What the thing holds. id: the method or ability (null for crystals). grade: of the method or scroll, or the crystal
	 * grade (0 to 5). count: crystals.
	 */
	public record Outcome(Gift gift, String id, int grade, int count) {}

	/** Seconds a trial may take: a minute, as the Body Trials at the pillars. */
	public static final int TRIAL_SECONDS = 60;
	/** How many realms the inheritance trial's guardian stands above the player: none, it is a test of skill, not of rank. */
	public static final double TRIAL_GAP = 0;
	/** The crystals of a treasure: this many, plus up to two more. */
	public static final int TREASURE_MIN = 2, TREASURE_EXTRA = 3;

	/** Whether the event carries a method or a scroll (the Director's low bit of the seed). */
	public static boolean carries(long seed) { return (seed & 1L) == 1L; }

	/** The grade of method a place of this tier gives: the best whose realm the tier has reached. */
	public static int methodGrade(int tier) {
		int g = 0;
		for (int i = 0; i < Methods.GRADES.length; i++) if (Methods.GRADES[i].tau() <= tier) g = i;
		return g;
	}

	/** Crystals by tier: grade 0 at tier 1 and 2, one grade up for every two tiers, at most grade 5. */
	public static int crystalGrade(int tier) { return Math.max(0, Math.min(5, (tier - 1) / 2)); }

	/** Methods the cultivator could be given by an encounter now, no finer than {@code top} and no coarser than {@code low}. */
	public static List<Methods.Method> methods(Cultivator c, int low, int top) {
		List<Methods.Method> out = new ArrayList<>();
		for (Methods.Method m : Methods.all()) {
			if (m.grade() < low || m.grade() > top) continue;
			if (!(m.sources().contains("encounter") || m.sources().contains("master"))) continue;
			if (c.methods.known.containsKey(m.id()) || Methods.whyNot(c, m) != null || Methods.whyNotLearn(c, m) != null) continue;
			out.add(m);
		}
		return out;
	}

	/** Abilities the cultivator could be given by a scroll: not known, of their root or neutral, not Taiji. */
	public static List<Abilities.Ability> abilities(Cultivator c) {
		List<Abilities.Ability> out = new ArrayList<>();
		List<Data.Element> root = c.rootEls();
		for (Abilities.Ability a : Abilities.ALL.values()) {
			if (c.abil.known.contains(a.id()) || a.taiji() || a.id().startsWith("story_")) continue;   // a story's art is taught only by its story
			if (a.martial() ? !c.path().martial() : a.el() != null && !root.contains(a.el())) continue;
			out.add(a);
		}
		return out;
	}

	/** A method of this grade or one below it, the finest the cultivator may have; null if there is none. */
	static Methods.Method pickMethod(Cultivator c, int grade, Random rng) {
		for (int g = Math.min(grade, Methods.GRADES.length - 1); g >= Math.max(0, grade - 1); g--) {
			List<Methods.Method> can = methods(c, g, g);
			if (!can.isEmpty()) return can.get(rng.nextInt(can.size()));
		}
		return null;
	}

	/** One grade finer for a Heaven-Favoured body (its rule "finer"). */
	static int finer(Cultivator c) {
		Physiques.Phys body = Physiques.active(c);
		return body != null && body.rules().contains("finer") ? 1 : 0;
	}

	private static Outcome crystals(int tier, Random rng) {
		return new Outcome(Gift.CRYSTALS, null, crystalGrade(tier), TREASURE_MIN + rng.nextInt(TREASURE_EXTRA));
	}

	/**
	 * What opening an encounter gives. The same seed gives the same thing to the same cultivator, so that a marker
	 * cannot be reloaded for a better roll. For a trial it says TRIAL; the prize of a win is {@link #prize}.
	 */
	public static Outcome plan(Cultivator c, EncounterKind kind, long seed, int tier) {
		Random rng = new Random(seed >>> 1);
		int grade = Math.min(Methods.GRADES.length - 1, methodGrade(Math.max(1, tier)) + finer(c));
		boolean carries = carries(seed);
		switch (kind) {
			case CAVE_ABODE: {
				if (!carries) return crystals(tier, rng);
				Methods.Method m = pickMethod(c, grade, rng);
				if (m != null) return new Outcome(Gift.METHOD_SCROLL, m.id(), m.grade(), 1);
				return scrollOrCrystals(c, tier, rng);
			}
			case ELDER_LEGACY: {
				if (!carries) return crystals(tier, rng);
				Methods.Method m = pickMethod(c, grade, rng);
				if (m != null) return new Outcome(Gift.METHOD, m.id(), m.grade(), 1);
				return scrollOrCrystals(c, tier, rng);
			}
			case JADE_SLIP:
				return carries ? scrollOrCrystals(c, tier, rng) : crystals(tier, rng);
			case INHERITANCE_TRIAL:
			case BODY_TRIAL:
				return new Outcome(Gift.TRIAL, null, 0, 0);
			case HEAVEN_DEFYING:
				return new Outcome(Gift.DEFY, null, 0, 0);
			case SECT_WAR:
			default:
				return new Outcome(Gift.NONE, null, 0, 0);
		}
	}

	private static Outcome scrollOrCrystals(Cultivator c, int tier, Random rng) {
		List<Abilities.Ability> can = abilities(c);
		if (can.isEmpty()) return crystals(tier, rng);
		Abilities.Ability a = can.get(rng.nextInt(can.size()));
		// scroll grades 0 to 4 (mortal to heaven): one for every two tiers, as the crystals
		return new Outcome(Gift.ABILITY_SCROLL, a.id(), Math.min(4, crystalGrade(tier)), 1);
	}

	/**
	 * The prize of a won inheritance trial: a method one grade finer than a cave gives, always (it is a test, not
	 * a roll), else an ability scroll, else crystals. The Body Trial's prize is {@link Sects#trialWon}.
	 */
	public static Outcome prize(Cultivator c, long seed, int tier) {
		Random rng = new Random((seed >>> 1) ^ 0x5DEECE66DL);
		int grade = Math.min(Methods.GRADES.length - 1, methodGrade(Math.max(1, tier)) + 1 + finer(c));
		Methods.Method m = pickMethod(c, grade, rng);
		if (m != null) return new Outcome(Gift.METHOD, m.id(), m.grade(), 1);
		return scrollOrCrystals(c, tier, rng);
	}

	/** Why an encounter cannot be opened by this cultivator now, or null (a Body Trial is for Iron Mountain disciples, an hour apart). */
	public static String whyNot(Cultivator c, EncounterKind kind) {
		if (kind == EncounterKind.BODY_TRIAL) return Sects.whyNotTrial(c);
		return null;
	}

	/* ------------------------------------------------------------------ text */

	static final String P = Lang.NS + "encounter.";

	static void init() {
		Lang.def(P + "gift.method", "You take in a method that was left here: %s.");
		Lang.def(P + "gift.method_scroll", "Behind the seal lies a scroll: %s.");
		Lang.def(P + "gift.ability_scroll", "Under the jade slip is a scroll: %s.");
		Lang.def(P + "gift.crystals", "There is no method here, only a small hoard: %s qi crystals.");
		Lang.def(P + "gift.none", "It is empty. Whoever came first took everything.");
		Lang.def(P + "war", "Raiders of %s hold this ground. Cut them down and the sect pays you merit for it.");
		Lang.def(P + "trial.start", "The stele wakes. A guardian rises from the stone: beat it within %s seconds.");
		Lang.def(P + "trial.lost", "The guardian stands. The stele goes dark and the way closes.");
		Lang.def(P + "trial.won", "The guardian bows and crumbles. The stele opens.");
		Lang.def(P + "spent", "It is spent. Whatever was here has been taken, and the place is quiet.");
		Lang.def(P + "other", "This was not meant for you. It does not stir.");
		Lang.def(P + "faded", "Whatever was here has faded.");
		Lang.def(P + "begin", "Begin your cultivation first (press K).");
		Lang.def(P + "chronicle", "Life %s: came upon %s, at %s.");
		Lang.def(P + "guardian", "Stele Guardian");
		Lang.def(P + "puppet", "Trial Puppet");
	}
}
