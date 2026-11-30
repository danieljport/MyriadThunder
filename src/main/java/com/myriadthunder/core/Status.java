package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The status effects of v6 (contents section 2): one for each element, plus Poison. Pure rules: the server keeps a
 * {@link Set} on every creature that carries one and ticks it once a second; the arena in the balance bot uses the
 * same class, so what the bot measures is what a player sees.
 */
public final class Status {
	private Status() {}

	/** maxStacks: the cap; seconds: how long a stack lasts; per: the effect of one stack. */
	public record Def(String id, String name, String han, Data.Element el, int maxStacks, double seconds, double per, String text) {
		public String key() { return Lang.NS + "status." + id; }
		public String textKey() { return Lang.NS + "status." + id + ".text"; }
	}

	public static final Map<String, Def> ALL = new LinkedHashMap<>();
	public static final double BURN_PER = 0.04, POISON_PER = 0.03, SUNDER_PER = 0.04, ENTANGLE = 0.20, CHILL = 0.15;
	public static final double PARALYSE_CHANCE = 0.15, PARALYSE_SEC = 1, FREEZE_SEC = 2, SHATTER = 0.60, OVERCOME_LONGER = 0.5;
	public static final int FROST_FREEZE = 5;

	static {
		def("sunder", "Sunder", "破", Data.Element.METAL, 10, 8, SUNDER_PER, "Defence -4% per stack, up to 10 stacks.");
		def("entangle", "Entangle", "縛", Data.Element.WOOD, 1, 4, ENTANGLE, "Attack speed -20%.");
		def("chill", "Chill", "寒", Data.Element.WATER, 1, 5, CHILL, "Attack speed -15%.");
		def("burn", "Burn", "焚", Data.Element.FIRE, 5, 5, BURN_PER, "Takes 4% of the attacker's attack each second, stacking 5 times.");
		def("stagger", "Stagger", "震", Data.Element.EARTH, 1, 3, 0, "Its next attack is interrupted.");
		def("paralyse", "Paralyse", "麻", Data.Element.LIGHTNING, 1, 1, PARALYSE_CHANCE, "A 15% chance to be stunned for 1 second.");
		def("gale", "Gale", "颶", Data.Element.WIND, 1, 4, 0.5, "Every hit it takes strikes twice, the second at half power.");
		def("frost", "Frost", "霜", Data.Element.ICE, FROST_FREEZE, 6, 0, "At 5 stacks it freezes for 2 seconds. A frozen target takes 60% more from the next hit.");
		def("poison", "Poison", "毒", null, 5, 6, POISON_PER, "Takes 3% of the attacker's attack each second, ignoring defence, stacking 5 times.");
	}

	private static void def(String id, String name, String han, Data.Element el, int max, double sec, double per, String text) {
		Def d = new Def(id, name, han, el, max, sec, per, text);
		ALL.put(id, d);
		Lang.def(d.key(), name);
		Lang.def(d.textKey(), text);
	}

	public static Def get(String id) { return id == null ? null : ALL.get(id); }

	/** The status an element's abilities apply. */
	public static String of(Data.Element e) { return e == null ? null : e.status; }

	/** One status on one creature. */
	public static final class Inst {
		public int stacks;
		public double left;
		/** Attack of whoever applied it, for Burn and Poison (in the same units as the damage the server deals). */
		public double power;
		public Inst() {}
	}

	/** What happened when a status was applied. */
	public enum Event { NONE, FROZEN, PARALYSED, STAGGERED }

	/** The statuses one creature carries. Plain fields so it is cheap and needs no Minecraft classes. */
	public static final class Set {
		public final Map<String, Inst> on = new LinkedHashMap<>();
		public double frozen, stunned;      // seconds left
		public boolean shatterReady;        // frozen: the next hit takes +60%
		public int burnCap = 5;
		/** The applier's body bends these (Golden Bone, Ice Soul, Thunder Spirit): set from its rules before applying. */
		public int sunderCap = 10, frostAt = FROST_FREEZE;
		public double shatter = SHATTER, paralyseChance = PARALYSE_CHANCE;
		/** Point strikes on it: effect id to seconds left (see {@link Points}). */
		public final Map<String, Double> seal = new LinkedHashMap<>();

		/** Read the applier's rules: physiques that bend element statuses. */
		public void tune(java.util.Set<String> rules) {
			burnCap = rules.contains("burncap7") ? 7 : rules.contains("burncap6") ? 6 : 5;
			sunderCap = rules.contains("sunder12") ? 12 : 10;
			frostAt = rules.contains("frost4") ? 4 : FROST_FREEZE;
			shatter = rules.contains("shatter80") ? 0.80 : SHATTER;
			paralyseChance = rules.contains("paralyse20") ? 0.20 : PARALYSE_CHANCE;
		}

		public boolean sealed(String id) { Double d = seal.get(id); return d != null && d > 0; }

		/**
		 * A point strike lands: the region's effect for sec seconds. Paralyse and Stun disable it outright (a boss is
		 * stunned for 0.5 s only); Stagger and Silence cost it its next blow.
		 */
		public Event strike(String id, double sec, boolean boss) {
			switch (id) {
				case "paralyse" -> { stunned = Math.max(stunned, sec); return Event.PARALYSED; }
				case "stun" -> { stunned = Math.max(stunned, boss ? Points.BOSS_STUN : sec); return Event.PARALYSED; }
				case "stagger" -> { Inst x = on.computeIfAbsent("stagger", k -> new Inst()); x.stacks = 1; x.left = Math.max(x.left, sec); return Event.STAGGERED; }
				default -> { seal.merge(id, sec, Math::max); return Event.NONE; }
			}
		}
		/** Its outgoing damage as a share of normal: Disarm. */
		public double outMult() { return sealed("disarm") ? 1 - Points.DISARM : 1; }
		/** Does this attack miss (Blind)? */
		public boolean misses(Random rng) { return sealed("blind") && rng.nextDouble() < Points.BLIND; }

		public boolean isEmpty() { return on.isEmpty() && seal.isEmpty() && frozen <= 0 && stunned <= 0; }
		public int stacks(String id) { Inst i = on.get(id); return i == null ? 0 : i.stacks; }
		public boolean has(String id) { return stacks(id) > 0; }

		/**
		 * Apply n stacks. longer: the attacker's phase overcomes this creature's (statuses last 50% longer).
		 * power: the attacker's attack, for damage over time.
		 */
		public Event apply(String id, int n, boolean longer, double power, Random rng) {
			Def d = ALL.get(id);
			if (d == null || n <= 0) return Event.NONE;
			double sec = d.seconds * (longer ? 1 + OVERCOME_LONGER : 1);
			Event ev = Event.NONE;
			switch (id) {
				case "paralyse" -> {
					for (int i = 0; i < n; i++) if (rng.nextDouble() < paralyseChance) { stunned = Math.max(stunned, PARALYSE_SEC * (longer ? 1.5 : 1)); ev = Event.PARALYSED; }
					Inst x = on.computeIfAbsent(id, k -> new Inst());
					x.stacks = 1; x.left = Math.max(x.left, sec);
					return ev;
				}
				case "stagger" -> ev = Event.STAGGERED;
				default -> {}
			}
			int cap = id.equals("burn") ? burnCap : d.maxStacks;
			Inst x = on.computeIfAbsent(id, k -> new Inst());
			if (id.equals("sunder")) cap = sunderCap;
			if (id.equals("frost")) cap = frostAt;
			x.stacks = Math.min(cap, x.stacks + n);
			x.left = Math.max(x.left, sec);
			x.power = Math.max(x.power, power);
			if (id.equals("frost") && x.stacks >= frostAt) {
				on.remove("frost");
				frozen = Math.max(frozen, FREEZE_SEC * (longer ? 1.5 : 1));
				shatterReady = true;
				ev = Event.FROZEN;
			}
			return ev;
		}

		/** One second passes: returns the damage over time it takes (Burn plus Poison), and whether Poison ignores defence is the caller's business via {@link #lastPoison}. */
		public double tick(double dt) {
			double dmg = 0;
			lastPoison = 0;
			List<String> gone = new ArrayList<>();
			for (Map.Entry<String, Inst> e : on.entrySet()) {
				Inst x = e.getValue();
				if (e.getKey().equals("burn")) dmg += x.power * BURN_PER * x.stacks * dt;
				if (e.getKey().equals("poison")) { double p = x.power * POISON_PER * x.stacks * dt; dmg += p; lastPoison += p; }
				x.left -= dt;
				if (x.left <= 0) gone.add(e.getKey());
			}
			for (String g : gone) on.remove(g);
			lastDrain = sealed("drain") ? Points.DRAIN * dt : 0;
			seal.replaceAll((k, v) -> v - dt);
			seal.values().removeIf(v -> v <= 0);
			if (frozen > 0) { frozen = Math.max(0, frozen - dt); if (frozen == 0) shatterReady = false; }
			if (stunned > 0) stunned = Math.max(0, stunned - dt);
			return dmg;
		}
		public transient double lastPoison;
		/** Drain from a point strike this tick, as a share of its maximum health. */
		public transient double lastDrain;

		/** Its defence, as a share of normal. */
		public double defMult() { return 1 - SUNDER_PER * stacks("sunder"); }
		/** Its attack speed, as a share of normal. */
		public double speedMult() {
			return (has("entangle") ? 1 - ENTANGLE : 1) * (has("chill") ? 1 - CHILL : 1)
				* (sealed("slow") ? 1 - Points.SLOW : 1) * (sealed("numb") ? 1 - Points.NUMB : 1) * (sealed("bind") ? 1 - Points.BIND : 1);
		}
		/** Can it act at all right now? */
		public boolean disabled() { return frozen > 0 || stunned > 0; }
		/** Its next attack is interrupted: consume the Stagger and say so. */
		public boolean consumeStagger() { return on.remove("stagger") != null | seal.remove("silence") != null; }
		/** A hit lands on it: the multiplier from Shatter (an Ice root's rule, consumed) and Gale (an echo at half power). */
		public double hitMult(boolean shatter) {
			double m = 1;
			if (shatter && shatterReady && frozen > 0) { m *= 1 + this.shatter; shatterReady = false; frozen = 0; }
			if (sealed("exposed")) m *= 1 + Points.EXPOSED;
			if (sealed("breach")) m *= 1 + Points.BREACH;
			if (has("gale")) m *= 1 + ALL.get("gale").per();
			return m;
		}
		/** Short form for the client: "burn:3,sunder:5,frozen". */
		public String pack() {
			StringBuilder sb = new StringBuilder();
			for (Map.Entry<String, Inst> e : on.entrySet()) { if (sb.length() > 0) sb.append(','); sb.append(e.getKey()).append(':').append(e.getValue().stacks); }
			if (frozen > 0) { if (sb.length() > 0) sb.append(','); sb.append("frozen:1"); }
			if (stunned > 0) { if (sb.length() > 0) sb.append(','); sb.append("stunned:1"); }
			for (String k : seal.keySet()) { if (sb.length() > 0) sb.append(','); sb.append("pt_").append(k).append(":1"); }
			return sb.toString();
		}
	}
}
