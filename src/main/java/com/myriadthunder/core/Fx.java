package com.myriadthunder.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** A small bag of named effects, such as {atk: 0.08, qi: 0.03}. Keys match the browser game's FX labels. */
public final class Fx {
	private final Map<String, Double> m;

	private Fx(Map<String, Double> m) { this.m = m; }

	public static Fx of(Object... kv) {
		Map<String, Double> m = new LinkedHashMap<>();
		for (int i = 0; i + 1 < kv.length; i += 2) m.put((String) kv[i], ((Number) kv[i + 1]).doubleValue());
		return new Fx(Collections.unmodifiableMap(m));
	}

	/** The same effects times f. */
	public Fx scaledBy(double f) {
		Map<String, Double> n = new LinkedHashMap<>();
		for (Map.Entry<String, Double> e : m.entrySet()) n.put(e.getKey(), e.getValue() * f);
		return new Fx(Collections.unmodifiableMap(n));
	}

	public double get(String k) { return m.getOrDefault(k, 0.0); }
	public Map<String, Double> map() { return m; }
	public boolean isEmpty() { return m.isEmpty(); }

	public static final Map<String, String> LABEL = new LinkedHashMap<>();
	static {
		String[][] l = {
			{"atk", "Attack"}, {"hp", "Health"}, {"def", "Defence"}, {"crit", "Critical chance"}, {"cdmg", "Critical damage"},
			{"spd", "Attack speed"}, {"stun", "Stun chance"}, {"freeze", "Freeze chance"}, {"burn", "Burn"}, {"pen", "Armour penetration"},
			{"dodge", "Dodge"}, {"dr", "Damage reduction"}, {"eatk", "Enemy damage"}, {"ls", "Lifesteal"}, {"regen", "Health regeneration per second"},
			{"lr", "Tribulation resistance"}, {"absorb", "Tribulation absorption"}, {"qi", "Cultivation speed"}, {"ins", "Insight"},
			{"dmg", "Damage"}, {"loot", "Loot"}, {"alch", "Alchemy success"}, {"mxp", "Martial experience"}, {"life", "Lifespan"},
			{"trib", "Tribulation damage"}, {"alchq", "Pill grade"}, {"lawcut", "Law cost"}, {"brew", "Brewing speed"}, {"slots", "Furnace slots"},
			{"mbrew", "Martial pill brewing"}, {"lifepill", "Longevity Pill years"}, {"press", "Realm pressure"},
		};
		for (String[] p : l) LABEL.put(p[0], p[1]);
	}

	/** "+8% Attack, +3% Cultivation speed" */
	public String describe(double scale) {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, Double> e : m.entrySet()) {
			if (sb.length() > 0) sb.append(", ");
			double v = e.getValue() * scale;
			String label = LABEL.getOrDefault(e.getKey(), e.getKey());
			if (e.getKey().equals("slots")) sb.append("+").append((int) Math.round(v)).append(" ").append(label);
			else if (e.getKey().equals("eatk") || e.getKey().equals("trib") || e.getKey().equals("lawcut") || e.getKey().equals("press")) sb.append(label).append(" -").append(pct(v));
			else sb.append("+").append(pct(v)).append(" ").append(label);
		}
		return sb.toString();
	}

	private static String pct(double v) {
		double p = v * 100;
		return (Math.abs(p - Math.rint(p)) < 0.05 ? String.valueOf((long) Math.rint(p)) : String.format("%.1f", p)) + "%";
	}
}
