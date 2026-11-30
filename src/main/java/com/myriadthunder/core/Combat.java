package com.myriadthunder.core;

import com.myriadthunder.core.Abilities.Ability;
import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Phase;

import java.util.List;
import java.util.Locale;

/**
 * The damage pipeline of v6, in one place:
 * damage = attack x skill x phase x combo x (1 - pressure) x defence term.
 * The defence term is the ratio attack / (attack + defence) once ratio defence switches on (wave 3, framework phase 4);
 * until then it is 1 and Minecraft's own armour does the work, as in 2.0.0. Statuses and element rules act here too,
 * so the server and the balance bot's arena share them.
 */
public final class Combat {
	private Combat() {}

	/** Ratio defence (framework phase 4, wave 3): on. The defence term is attack / (attack + defence). */
	public static boolean RATIO_DEFENCE = true;
	/** Realm pressure per realm of gap and its cap; two realms or more is the gulf (proposal numbers from contents section 9). */
	public static double PRESSURE_PER_REALM = 0.15, PRESSURE_CAP = 0.60, GULF = 0.90, GULF_AT = 2;
	/** Will, Will-Aura, the Laws of Sovereignty and Boundaries and some physiques take off at most this much pressure. */
	public static final double RESIST_CAP = 0.30;
	/** Each Will-Aura level (won by beating a foe one realm up) takes off 5% pressure, up to four levels. */
	public static final double WILL_AURA = 0.05;
	public static final int WILL_AURA_MAX = 4;

	/** The one damage formula. defence and attack in the same units; pressure 0 to 1. */
	public static double damage(double attack, double skill, double phase, double combo, double pressure, double defence) {
		double d = attack * skill * phase * combo * (1 - Math.max(0, Math.min(0.95, pressure)));
		if (RATIO_DEFENCE && defence > 0 && attack > 0) d *= attack / (attack + defence);
		return d;
	}

	/** Realm pressure on someone gap realms below their foe, with no resistance. */
	public static double pressure(double gap) { return pressure(gap, 0); }

	/** Realm pressure on someone gap realms below their foe. resist: their pressure resistance (Rules.D.pressRes). The gulf ignores it. */
	public static double pressure(double gap, double resist) {
		if (gap <= 0) return 0;
		if (gap >= GULF_AT) return GULF;
		double p = Math.min(PRESSURE_CAP, PRESSURE_PER_REALM * gap);
		return Math.max(0, p - Math.max(0, Math.min(RESIST_CAP, resist)));
	}

	/** Two realms or more above: the foe ignores status effects. */
	public static boolean gulf(double gap) { return gap >= GULF_AT; }

	/* ------------------------------------------------------------------ casting */

	/** What one cast does, before Minecraft or the arena carries it out. */
	public static final class Cast {
		public Ability a;
		public Phase phase;              // the phase it strikes with (null: none)
		public double mult;              // skill x mastery x phase x combo x element rules
		public double phaseMult = 1;
		public String status;            // the status it applies
		public int stacks;
		public boolean longer;           // the target's phase is overcome: statuses last 50% longer
		public Abilities.Combo combo;
		public String comboStatus;       // a combo adds the status of the earlier cast too
		public int comboStacks;
		public double tide;              // Tide released into this cast (added damage, same units as attack)
	}

	/**
	 * Work out a cast. lastPhase / lastTaiji / sinceLast: the previous cast (for combos). target: the target's phase, or
	 * null. mastery: the ability's mastery. rules: capstone rules in force.
	 */
	public static Cast cast(Ability a, List<Element> root, Phase target, int mastery, Phase lastPhase, boolean lastTaiji, String lastStatus, double sinceLast) {
		return cast(a, root, target, mastery, lastPhase, lastTaiji, lastStatus, sinceLast, false);
	}

	/** allPhase: a Primordial Chaos Body, for which any two phases in a row make a combo. */
	public static Cast cast(Ability a, List<Element> root, Phase target, int mastery, Phase lastPhase, boolean lastTaiji, String lastStatus, double sinceLast, boolean allPhase) {
		Cast c = new Cast();
		c.a = a;
		c.phase = Abilities.phaseOf(a, root, target);
		c.phaseMult = target == null ? 1 : a.taiji() ? Math.max(1, Data.phaseMult(c.phase, target)) : Data.phaseMult(c.phase, target);
		c.longer = c.phaseMult >= 1.29;
		c.status = Abilities.statusOf(a, root);
		c.stacks = a.stacks();
		double m = a.mult() * Abilities.masteryMult(mastery) * c.phaseMult;
		if (sinceLast <= Abilities.COMBO_WINDOW && (lastPhase != null || lastTaiji) && (c.phase != null || a.taiji())) {
			c.combo = Abilities.combo(lastPhase, lastTaiji, c.phase, a.taiji());
			if (c.combo == null && allPhase) c.combo = Abilities.combo(lastPhase, true, c.phase, a.taiji());
			if (c.combo != null) {
				m *= 1 + Abilities.COMBO_DMG;
				c.comboStatus = lastStatus;
				c.comboStacks = 1;
			}
		}
		c.mult = m;
		return c;
	}

	/* ------------------------------------------------------------------ the phases of creatures */

	/**
	 * The phase of a creature by its entity type id (such as "minecraft:blaze"). Region masters and NPCs carry their own;
	 * every other creature gets one from this table, or from its name when it is not listed, so every fight has a phase.
	 */
	public static Phase phaseOfMob(String typeId) {
		if (typeId == null) return null;
		String id = typeId.toLowerCase(Locale.ROOT);
		int c = id.indexOf(':');
		String path = c >= 0 ? id.substring(c + 1) : id;
		switch (path) {
			case "blaze", "magma_cube", "ghast", "strider", "hoglin", "zoglin", "piglin", "piglin_brute", "zombified_piglin", "wither_skeleton", "creeper", "breeze_wind_charge", "parched", "sulfur_cube" -> { return Phase.FIRE; }
			case "drowned", "guardian", "elder_guardian", "squid", "glow_squid", "dolphin", "stray", "witch", "phantom", "frog", "axolotl", "polar_bear", "nautilus", "zombie_nautilus", "happy_ghast" -> { return Phase.WATER; }
			case "zombie", "husk", "zombie_villager", "ravager", "iron_golem", "silverfish", "endermite", "camel", "armadillo", "sniffer", "warden", "camel_husk", "giant" -> { return Phase.EARTH; }
			case "skeleton", "bogged", "pillager", "vindicator", "evoker", "illusioner", "vex", "shulker", "wither", "creaking", "copper_golem", "skeleton_horse" -> { return Phase.METAL; }
			case "spider", "cave_spider", "slime", "bee", "fox", "wolf", "breeze", "enderman", "ender_dragon", "parrot", "horse", "bat", "rabbit", "zombie_horse" -> { return Phase.WOOD; }
			default -> { return Phase.values()[Math.floorMod(path.hashCode(), 5)]; }
		}
	}

	public static Phase phaseOf(Element e) { return e == null ? null : e.phase; }
}
