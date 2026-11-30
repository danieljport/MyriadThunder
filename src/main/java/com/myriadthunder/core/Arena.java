package com.myriadthunder.core;

import com.myriadthunder.core.Abilities.Ability;
import com.myriadthunder.core.Data.Phase;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The jumpcheck arena (framework, balance targets): at each realm's Peak, the balance bot's own cultivator fights an
 * early foe of the next realm. Built for it (phase advantage, combos and a burst consumable: three levers), the target
 * is 40 to 60% wins; not built for it, under 10%; two realms up, 0%. Fights use the same damage pipeline, statuses
 * and abilities as the server ({@link Combat}, {@link Status}, {@link Abilities}).
 *
 * BEAST_GAP is how much stronger an Early I foe of the next realm is than a typical player at the Peak of this one:
 * 15 in v5, 2.5 since wave 3 (framework phase 4; the brief asks for about 3), with realm pressure, the gulf and ratio
 * defence on. "Stronger" is measured by fights: the foe's plain numbers are first scaled by the mirror factor, so that
 * a typical player (slotted loadout, no phase choice, no burst) wins half the fights against a foe of their own realm.
 * MT_GAPS=1 in the environment prints the measurement and the win rates at other gaps.
 */
public final class Arena {
	private Arena() {}

	public static double BEAST_GAP = 2.5;
	static final double DT = 0.1, LIMIT = 90;
	static final int FIGHTS = 120;

	/** One fighter in the arena. */
	static final class Fighter {
		double hp, maxHp, atk, def, k, spd, crit, cdmg, dodge, dr, skill = 1;
		Phase phase;
		Status.Set st = new Status.Set();
		boolean shatter;
		double swing, absorb, absorbLeft, dmgBuff, dmgBuffLeft, drBuff, drBuffLeft;
	}

	public record Result(int realm, double built, double unbuilt, double twoUp) {}

	public static void report(List<BalanceBot.Run> runs) {
		if (runs == null) return;
		System.out.println();
		System.out.printf("Jumpcheck arena (beast gap x%.1f, realm pressure %s, ratio defence %s): wins one realm up at each realm's Peak%n",
			BEAST_GAP, Combat.PRESSURE_PER_REALM > 0 ? "on" : "off", Combat.RATIO_DEFENCE ? "on" : "off");
		System.out.println("  realm               built   unbuilt  two up    (targets 40 to 60%, under 10%, 0%)");
		double sb = 0, su = 0, s2 = 0; int n = 0;
		for (int r = 1; r <= 9; r++) {
			List<Cultivator> peaks = new ArrayList<>();
			for (BalanceBot.Run x : runs) if (x.peaks[r] != null) peaks.add(x.peaks[r]);
			if (peaks.isEmpty()) continue;
			Result res = check(r, peaks, 991 + r);
			if (System.getenv("MT_GAPS") != null) {
				Typical ty = Typical.of(peaks);
				System.out.printf("    typical skill x%.2f mirror x%.2f; typical play one up %.0f%%, same realm %.0f%%%n", ty.skill(), ty.mirror(), 100 * winRate(peaks, ty, 1, TYPICAL, 6, 5), 100 * winRate(peaks, ty, 0, TYPICAL, 6, 6));
			}
			if (System.getenv("MT_GAPS") != null) { double g0 = BEAST_GAP; StringBuilder gs = new StringBuilder("    gaps:"); for (double g : new double[]{2, 2.5, 3, 9}) { BEAST_GAP = g; Result x = check(r, peaks, 991 + r); gs.append(String.format(" x%.1f %.0f/%.0f/%.0f", g, 100 * x.built(), 100 * x.unbuilt(), 100 * x.twoUp())); } BEAST_GAP = g0; System.out.println(gs); }
			System.out.printf("  %-18s  %5.0f%%  %6.0f%%  %6.0f%%%n", Data.REALMS[r].name(), 100 * res.built, 100 * res.unbuilt, 100 * res.twoUp);
			sb += res.built; su += res.unbuilt; s2 += res.twoUp; n++;
		}
		if (n > 0) System.out.printf("  mean                %5.0f%%  %6.0f%%  %6.0f%%%n", 100 * sb / n, 100 * su / n, 100 * s2 / n);
	}

	/** Win rates at the Peak of realm r against Early I foes of r+1 (built, unbuilt) and of r+2. */
	public static Result check(int r, List<Cultivator> peaks, long seed) {
		Random rng = new Random(seed);
		Typical typ = Typical.of(peaks);
		int wb = 0, wu = 0, w2 = 0, all = 0;
		for (Cultivator c : peaks) for (int i = 0; i < FIGHTS / Math.max(1, Math.min(FIGHTS, peaks.size())) + 1; i++) {
			Phase foe = Phase.values()[rng.nextInt(5)];
			if (fight(c, typ, 1, foe, true, rng)) wb++;
			if (fight(c, typ, 1, foe, false, rng)) wu++;
			if (fight(c, typ, 2, foe, true, rng)) w2++;
			all++;
		}
		return new Result(r, (double) wb / all, (double) wu / all, (double) w2 / all);
	}

	/** Share of fights won against foes `up` realms above, each peak fighting `per` times against random phases. */
	public static double winRate(List<Cultivator> peaks, Typical t, int up, int mode, int per, long seed) {
		Random rng = new Random(seed);
		int w = 0, n = 0;
		for (Cultivator c : peaks) for (int i = 0; i < per; i++) { if (run(c, t, up, Phase.values()[rng.nextInt(5)], mode, false, rng) > 0) w++; n++; }
		return n == 0 ? 0 : (double) w / n;
	}

	/** A typical player at the Peak of a realm: the mean attack, defence and health of the bot's own cultivators there. */
	public record Typical(double atk, double def, double hp, double k, double spd, double crit, double cdmg, double dr, double dodge, double skill, double mirror) {
		public static Typical of(List<Cultivator> peaks) {
			double[] v = new double[9];
			for (Cultivator c : peaks) {
				Rules.D x = Rules.derive(c);
				double[] a = {x.atk, x.def, x.hp, x.k, x.spd, x.crit, x.cdmg, x.dr, x.dodge};
				for (int i = 0; i < 9; i++) v[i] += a[i];
			}
			int n = Math.max(1, peaks.size());
			for (int i = 0; i < 9; i++) v[i] /= n;
			Typical t = new Typical(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], 1, 1);
			// the typical player's skill: what their slotted loadout deals over swinging alone, against their own kind
			double withLoad = 0, plain = 0;
			Random rng = new Random(77);
			for (Cultivator c : peaks) {
				withLoad += run(c, t, 0, null, TYPICAL, true, rng);
				plain += swings(c, t);
			}
			double skill = plain <= 0 ? 1 : Math.max(1, withLoad / plain);
			t = new Typical(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], skill, 1);
			// the mirror: how much stronger the foe's plain numbers must be to match the typical player's whole play
			// (wards, statuses, buffs) so that a typical player wins half the fights against their own realm
			double lo = 0.25, hi = 64;
			for (int it = 0; it < 12; it++) {
				double m = Math.sqrt(lo * hi);
				Typical tm = new Typical(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], skill, m);
				if (winRate(peaks, tm, 0, TYPICAL, Math.max(8, 48 / Math.max(1, peaks.size())), 31) > 0.5) lo = m; else hi = m;
			}
			return new Typical(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], skill, Math.sqrt(lo * hi));
		}

		/** The same make with attack, defence and health scaled by f (a typical player from one stronger or weaker by f). */
		public Typical scaled(double f) { return new Typical(atk * f, def * f, hp * f, k * f, spd, crit, cdmg, dr, dodge, skill, mirror); }

		/** Damage from basic swings alone over LIMIT seconds against the typical defence (no crits, no dodge counted). */
		static double swings(Cultivator c, Typical t) {
			Rules.D x = Rules.derive(c);
			double crit = 1 + x.crit * (x.cdmg - 1);
			return LIMIT * x.spd * (1 - t.dodge()) * Combat.damage(x.atk, 1, 1, 1, 0, t.def()) * crit * (1 - t.dr());
		}
	}

	/**
	 * The foe: an Early I creature `up` realms above, BEAST_GAP times as strong as the typical player per realm. With
	 * ratio defence, raising attack, defence and health each by the square root of the gap makes the whole fight that
	 * many times harder (its blows land that much harder relative to yours, and it lasts that much longer).
	 */
	static Fighter foe(Typical t, int up, Phase phase) {
		Fighter f = new Fighter();
		double s = Math.sqrt(t.mirror() * Math.pow(BEAST_GAP, up));
		f.k = t.k() * Math.pow(BEAST_GAP, up); f.maxHp = f.hp = t.hp() * s; f.atk = t.atk() * s; f.def = t.def() * s;
		f.spd = t.spd(); f.crit = t.crit(); f.cdmg = t.cdmg(); f.dr = t.dr(); f.dodge = t.dodge(); f.skill = t.skill(); f.phase = phase;
		return f;
	}

	static double mitigation(double def, double kAttacker) {
		if (Combat.RATIO_DEFENCE) return 0;
		return Math.min(0.85, def / (def + 50 * kAttacker));
	}

	/** How a fighter plays. BUILT: the slotted loadout cast in the order that beats this foe's phase, phase choice, combos and a Blood Essence Pill (three levers). TYPICAL: the slotted loadout as it is. UNBUILT: Palm Strike only. */
	public static final int BUILT = 0, TYPICAL = 1, UNBUILT = 2;

	static boolean fight(Cultivator c, Typical typ, int up, Phase foeReal, boolean built, Random rng) {
		return run(c, typ, up, foeReal, built ? BUILT : UNBUILT, false, rng) > 0;
	}

	/**
	 * One fight (returns 1 for a win, 0 for a loss), or with dummy, the damage dealt in LIMIT seconds to a foe of the
	 * typical player's own make that never strikes back (how the foe's skill is measured).
	 */
	static double run(Cultivator c, Typical typ, int up, Phase foeReal, int mode, boolean dummy, Random rng) {
		boolean built = mode == BUILT;
		Phase foePhase = foeReal;
		Rules.D d = Rules.derive(c);
		Fighter p = new Fighter();
		p.k = d.k; p.maxHp = p.hp = d.hp; p.atk = d.atk; p.def = d.def; p.spd = d.spd; p.crit = d.crit; p.cdmg = d.cdmg; p.dodge = d.dodge; p.dr = d.dr; p.shatter = d.rules.contains("shatter");
		Fighter f = foe(typ, up, foeReal);
		if (dummy) f.maxHp = f.hp = Math.max(1, typ.hp()) * 1e6;
		f.st.tune(d.rules);
		double press = Combat.pressure(up, d.pressRes);
		boolean gulf = Combat.gulf(up);
		List<Ability> load = new ArrayList<>();
		if (built) {
			// the slotted loadout, ordered so the casts that beat this foe's phase come first
			for (String id : c.abil.slots) { Ability a = id == null ? null : Abilities.get(id); if (a != null) load.add(a); }
			if (load.isEmpty()) load.add(Abilities.get("palm"));
			load.sort((a, b) -> Double.compare(score(b, c, foeReal), score(a, c, foeReal)));
			p.dmgBuff = 1.0; p.dmgBuffLeft = Rules.BLOOD_ESSENCE_SEC; // Blood Essence: damage doubled for 60 s
		} else if (mode == TYPICAL) {
			for (String id : c.abil.slots) { Ability a = id == null ? null : Abilities.get(id); if (a != null) load.add(a); }
			if (load.isEmpty()) load.add(Abilities.get("palm"));
		} else load.add(Abilities.get("palm"));
		double[] cd = new double[load.size()];
		double reserve = 1;
		Phase lastPhase = null; boolean lastTaiji = false; String lastStatus = null; double sinceLast = 99;
		List<Data.Element> root = c.rootEls();
		Phase basicPhase = built ? bestRootPhase(root, foePhase) : (root.isEmpty() ? null : root.get(0).phase);
		if (!built) foePhase = null; // not built for it: no phase choice, no advantage counted
		for (double t = 0; t < LIMIT; t += DT) {
			// timers
			reserve = Math.min(1, reserve + Rules.RESERVE_REGEN * DT);
			sinceLast += DT;
			for (int i = 0; i < cd.length; i++) cd[i] -= DT;
			for (Fighter x : new Fighter[]{p, f}) {
				x.absorbLeft -= DT; if (x.absorbLeft <= 0) x.absorb = 0;
				x.dmgBuffLeft -= DT; if (x.dmgBuffLeft <= 0) x.dmgBuff = 0;
				x.drBuffLeft -= DT; if (x.drBuffLeft <= 0) x.drBuff = 0;
			}
			if (Math.abs(t - Math.rint(t)) < DT / 2) {
				double dot = f.st.tick(1);
				f.hp -= dot * (1 - (Combat.RATIO_DEFENCE ? 0 : mitigation(f.def * f.st.defMult(), p.k)) * (f.st.lastPoison > 0 ? 0 : 1));
			}
			// the player: an ability when one is ready, otherwise the basic attack
			for (int i = 0; i < load.size(); i++) {
				Ability a = load.get(i);
				if (cd[i] > 0 || reserve < a.kind().cost()) continue;
				if (a.kind() == Abilities.Kind.WARD && p.hp > p.maxHp * 0.6) continue;
				reserve -= a.kind().cost();
				int mastery = c.abil.mastery.getOrDefault(a.id(), 1);
				cd[i] = Abilities.cooldown(a, mastery);
				Combat.Cast cast = Combat.cast(a, root, foePhase, mastery, mode != UNBUILT ? lastPhase : null, lastTaiji, lastStatus, sinceLast, d.rules.contains("allphase"));
				switch (a.kind()) {
					case WARD -> { p.absorb = a.param("absorb", 0) * p.maxHp; p.absorbLeft = a.param("dur", 6); p.drBuff = Math.max(p.drBuff, a.param("dr", 0)); p.drBuffLeft = Math.max(p.drBuffLeft, a.param("dur", 6)); }
					case BUFF -> { p.dmgBuff = Math.max(p.dmgBuff, a.param("dmg", 0)); p.dmgBuffLeft = Math.max(p.dmgBuffLeft, a.param("dur", 6)); p.hp = Math.min(p.maxHp, p.hp + p.maxHp * a.param("heal", 0)); }
					default -> {}
				}
				if (cast.mult > 0) hit(p, f, cast.mult * a.param("hits", 1), press, cast.phaseMult, rng);
				boolean takes = !gulf && rng.nextDouble() >= press; // pressure: a foe above you shrugs off statuses as often
				if (cast.status != null && takes) f.st.apply(cast.status, Math.max(1, cast.stacks), cast.longer, p.atk, rng);
				if (cast.comboStatus != null && takes) f.st.apply(cast.comboStatus, 1, cast.longer, p.atk, rng);
				lastPhase = cast.phase; lastTaiji = a.taiji(); lastStatus = cast.status; sinceLast = 0;
				break;
			}
			p.swing += DT * p.spd;
			if (p.swing >= 1 && rng.nextDouble() < f.dodge) p.swing -= 1;
			if (p.swing >= 1) { p.swing -= 1; hit(p, f, 1, press, foePhase == null || basicPhase == null ? 1 : Data.phaseMult(basicPhase, foePhase), rng); }
			if (dummy) continue;
			if (f.hp <= 0) return 1;
			// the foe: its blows carry the typical player's own skill (abilities included)
			if (!f.st.disabled()) {
				f.swing += DT * f.spd * f.st.speedMult();
				if (f.swing >= 1) {
					f.swing -= 1;
					if (f.st.consumeStagger()) continue;
					if (rng.nextDouble() >= p.dodge) {
						double fc = rng.nextDouble() < f.crit ? f.cdmg : 1;
						double dmg = (Combat.RATIO_DEFENCE ? Combat.damage(f.atk, f.skill, 1, 1, 0, p.def) : f.atk * f.skill * (1 - mitigation(p.def, f.k))) * fc * (1 - p.dr) * (1 - p.drBuff);
						double soak = Math.min(p.absorb, dmg);
						p.absorb -= soak;
						p.hp -= dmg - soak;
					}
				}
			}
			if (p.hp <= 0) return 0;
		}
		return dummy ? f.maxHp - f.hp : 0;
	}

	static void hit(Fighter a, Fighter t, double skill, double pressure, double phase, Random rng) {
		double crit = rng.nextDouble() < a.crit ? a.cdmg : 1;
		double dmg = Combat.damage(a.atk, skill, phase, 1, pressure, t.def * t.st.defMult()) * crit * (1 + a.dmgBuff) * t.st.hitMult(a.shatter) * (1 - t.dr);
		dmg *= 1 - mitigation(t.def * t.st.defMult(), a.k);
		t.hp -= dmg;
	}

	static double score(Ability a, Cultivator c, Phase foe) {
		Phase ph = Abilities.phaseOf(a, c.rootEls(), foe);
		double pm = ph == null || foe == null ? 1 : Data.phaseMult(ph, foe);
		double v = a.mult() / Math.max(1, a.cd()) * pm;
		if (a.kind() == Abilities.Kind.WARD) v += 0.25;
		if (a.kind() == Abilities.Kind.BUFF) v += 0.2 + a.param("dmg", 0);
		return v;
	}

	static Phase bestRootPhase(List<Data.Element> root, Phase foe) {
		Phase best = null; double bm = -1;
		for (Data.Element e : root) { double m = Data.phaseMult(e.phase, foe); if (m > bm) { bm = m; best = e.phase; } }
		return best;
	}
}
