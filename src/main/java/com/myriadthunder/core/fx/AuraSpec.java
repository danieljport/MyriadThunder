package com.myriadthunder.core.fx;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Rules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 2.5.1.13: what someone's cultivation aura shows, as one short string that the server syncs to everyone near (a player's
 * or a sect member's body). It reads the realm, the martial stage, the foundation, the core, the root's elements, the Laws
 * and the state, and adds no rule. The client draws the aura from it (client/effects/AuraFx).
 *
 * The state is how much shows (graphics design, "states"; Daniel 2026-11-19, concealed until released): idle shows a faint
 * haze only, a fight a dimmed aura, cultivation the full aura, a release the full aura with its pressure.
 */
public final class AuraSpec {
	public static final int IDLE = 0, CULTIVATING = 1, FIGHTING = 2, RELEASED = 3;

	public char path = 'C';        // C cultivator, M martial artist, D dual
	public int r, j, ms, grade = -1, core = -1, soul = -1, state;
	public List<String> els = new ArrayList<>();
	/** yin, yang, a trigram and its highest tier ("li3", a Dao is 4), a martial intent ("i_sword"). */
	public List<String> laws = new ArrayList<>();
	public double tauC, tauM;

	public boolean cult() { return path != 'M'; }
	public boolean martial() { return path != 'C'; }
	public boolean dual() { return path == 'D'; }
	public int mRealm() { return Math.min(Data.M_MAX, ms / 3); }
	public double tau() { return path == 'C' ? tauC : path == 'M' ? tauM : Math.max(tauC, tauM); }
	public String element() { return els.isEmpty() ? (path == 'M' ? "martial" : "none") : els.get(0); }

	/** A trigram's highest tier among the Laws (0: none). */
	public int lawTier(String tri) {
		for (String l : laws) if (l.startsWith(tri) && l.length() == tri.length() + 1 && Character.isDigit(l.charAt(tri.length()))) return l.charAt(tri.length()) - '0';
		return 0;
	}
	public boolean has(String law) { return laws.contains(law); }

	public static AuraSpec of(Cultivator c, Rules.D d, int state) {
		AuraSpec a = new AuraSpec();
		Data.Path p = c.path();
		a.path = p == Data.Path.CULTIVATOR ? 'C' : p == Data.Path.MARTIAL ? 'M' : 'D';
		a.r = c.r; a.j = c.j; a.ms = c.ms;
		a.grade = Data.foundGrade(c.fp); a.core = c.core; a.soul = c.soul;
		for (Data.Element e : c.rootEls()) a.els.add(e.name().toLowerCase(Locale.ROOT));
		a.laws = laws(c.laws);
		a.state = state;
		a.tauC = d.tauC; a.tauM = d.tauM;
		return a;
	}

	/** A sect member, family member or rival: realm, step and martial stage from the roster, one element (the sect's). */
	public static AuraSpec ofMember(int r, int j, int ms, double tau, String el, int state) {
		AuraSpec a = new AuraSpec();
		double qTau = r >= Data.TRUE_IMMORTAL ? 11 : r + (double) j / Data.REALMS[Math.min(r, Data.TRUE_IMMORTAL)].n();
		a.path = qTau + 1e-6 >= tau ? 'C' : 'M';
		a.r = r; a.j = j; a.ms = ms;
		// people of the roster carry no foundation or core of their own: a fair one by realm (Steady below Core Formation)
		a.grade = r >= 2 ? Math.min(8, 1 + r / 2) : -1;
		a.core = r >= 3 ? Math.min(5, 1 + (r - 3) / 2) : -1;
		if (el != null) a.els.add(el);
		a.state = state;
		a.tauC = qTau; a.tauM = a.path == 'M' ? tau : 0;
		return a;
	}

	static List<String> laws(Map<String, Integer> have) {
		Map<String, Integer> tri = new LinkedHashMap<>();
		List<String> out = new ArrayList<>();
		for (String id : have.keySet()) {
			Data.Law l = Data.LAWS.get(id);
			if (l == null) continue;
			if (l.martial()) { out.add(l.id()); continue; }
			if (l.tri() == null) { out.add(l.id()); continue; }   // yin, yang
			tri.merge(l.tri(), l.tier(), Math::max);
		}
		for (Map.Entry<String, Integer> e : tri.entrySet()) out.add(e.getKey() + e.getValue());
		return out;
	}

	public String encode() {
		return String.format(Locale.ROOT, "a1;%c;%d;%d;%d;%d;%d;%d;%s;%s;%d;%.2f;%.2f", path, r, j, ms, grade, core, soul,
			String.join(",", els), String.join(",", laws), state, tauC, tauM);
	}

	/** null when the text is not an aura of this version. */
	public static AuraSpec decode(String s) {
		if (s == null || !s.startsWith("a1;")) return null;
		String[] f = s.split(";", -1);
		if (f.length < 13) return null;
		try {
			AuraSpec a = new AuraSpec();
			a.path = f[1].isEmpty() ? 'C' : f[1].charAt(0);
			a.r = Integer.parseInt(f[2]); a.j = Integer.parseInt(f[3]); a.ms = Integer.parseInt(f[4]);
			a.grade = Integer.parseInt(f[5]); a.core = Integer.parseInt(f[6]); a.soul = Integer.parseInt(f[7]);
			if (!f[8].isEmpty()) a.els = new ArrayList<>(List.of(f[8].split(",")));
			if (!f[9].isEmpty()) a.laws = new ArrayList<>(List.of(f[9].split(",")));
			a.state = Integer.parseInt(f[10]);
			a.tauC = Double.parseDouble(f[11]); a.tauM = Double.parseDouble(f[12]);
			return a;
		} catch (RuntimeException e) {
			return null;
		}
	}

	public static void selfTest(BiConsumer<Boolean, String> check) {
		Cultivator c = new Cultivator();
		Rules.create(c, Data.Path.DUAL, "Aura");
		c.r = 5; c.j = 3; c.ms = 16; c.fp = 50; c.core = 4; c.soul = 2;
		for (String l : new String[]{"yang", "l1", "l2", "z1", "i_taiji", "i_fist"}) c.laws.put(l, 1);
		AuraSpec a = of(c, Rules.derive(c), RELEASED), b = decode(a.encode());
		check.accept(b != null && b.path == 'D' && b.r == 5 && b.j == 3 && b.ms == 16 && b.grade == a.grade && b.core == 4 && b.soul == 2 && b.state == RELEASED,
			"aura spec: the realm, stage, foundation, core and state come back whole (" + a.encode() + ")");
		check.accept(b != null && b.lawTier("li") == 2 && b.lawTier("zhen") == 1 && b.lawTier("kan") == 0 && b.has("yang") && b.has("i_fist"),
			"aura spec: the Laws come back as trigram tiers, yin or yang and intents");
		check.accept(b != null && b.els.equals(a.els) && Math.abs(b.tau() - a.tau()) < 0.01, "aura spec: the elements and realm size come back");
		check.accept(decode("") == null && decode("a1;C;x") == null && decode(null) == null, "aura spec: a damaged text is no aura");
		AuraSpec m = ofMember(4, 2, 0, 4.2, "fire", IDLE), e = ofMember(7, 0, 0, 7, "water", FIGHTING);
		check.accept(m.cult() && e.tau() > m.tau() && "fire".equals(m.element()), "aura spec: a sect elder's aura is bigger than a disciple's");
		check.accept(a.encode().length() < 120, "aura spec: the synced text stays short (" + a.encode().length() + " chars)");
	}
}
