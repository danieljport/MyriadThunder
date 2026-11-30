package com.myriadthunder.core;

import com.myriadthunder.core.Data.Attr;
import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Path;
import com.myriadthunder.core.Data.Phase;
import com.myriadthunder.core.Data.PillKind;
import com.myriadthunder.core.Data.Recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The rules of Myriad Thunder as the mod plays them. Pure Java: the Minecraft layer and the balance bot
 * both call these, so what the bot measures is exactly what a player gets.
 */
public final class Rules {
	private Rules() {}

	/** What the rules need from whoever runs them (the Minecraft server, or the balance bot). */
	public interface Env {
		Random rng();
		default void msg(String text) {}
		default boolean meditating() { return false; }
		/** Take the martial pill for martial realm m from the player's inventory: its grade, or -1. */
		default int takeMartialPill(int m) { return -1; }
		default void pillDone(Recipe r, int grade) {}
		default void brewFailed(Recipe r) {}
		default void onRealm(int r) {}
		default void onMartialRealm(int m) {}
		default void onStep() {}
		default void onOldAge() {}
		default void onDuelReady(int m) {}
		/** The qi density the cultivator draws on where they stand (1 is plain ground), with any mat they sit on. */
		default double qiField() { return 1; }
		/** 2.4.22: standing in veinless land (desert, badlands) outside any sect. */
		default boolean depleted() { return false; }
		/** What the place does for body training: part of the qi, tempering grounds, and so on. */
		default double bodyField() { return 1; }
		/** Soaking in a herbal bath right now. */
		default boolean bathing() { return false; }
		/** 2.4.26: the bath's gain is multiplied by this where you soak (Data.GREAT_BATH in a great bath). */
		default double bathBoost() { return 1; }
		/** In the air under their own power right now; sword: riding a flying sword. */
		default boolean flying() { return false; }
		default boolean swordFlight() { return false; }
		default void onFlightSpent() {}
		default void onRank(int rank) {}
		/** The sect treasure was earned: hand the player its item. */
		default void onTreasure(String sect) {}
		/** Spirit Garden: herbs are ready. */
		default void onGarden(int herbs) {}
		/** v6: a method reached a new layer. */
		default void onLayer(Methods.Method m, int layer) {}
		/** v6: an ability was learned. */
		default void onAbility(Abilities.Ability a) {}
		/** v6: an ability rose a mastery level. */
		default void onMastery(Abilities.Ability a, int lvl) {}
	}

	/* ===================================================================== derived stats */

	public static final class D {
		public final int[] attrs = new int[Attr.values().length];
		public double qiMult, mxpMult, insMult;
		public double kc, km, k;          // combat bases: cultivation, martial, combined
		public double tauC, tauM, tau;    // where each ladder stands, and the one that counts
		public double atkMul, hpMul, defMul;
		public double atk, hp, def;       // the browser game's own scale
		public double crit, cdmg, spd, dodge, dmg, dr, pen, regen, burn, freeze, stun, ls, eatk, absorb, lrRaw, lr, tribSoft;
		public double loot, alch, alchq, lifeF, lawCut;
		public double pressRes;           // realm pressure taken off (Combat.pressure caps it at 30%)
		public double brewSpeed, mBrewSpeed;
		public int furnaceSlots;
		public double lifespan;
		public Phase phase;               // the best phase in your root
		public double resonance;          // +10% damage per point of purity
		public int taijiBand;
		public boolean lawsOpen;
		public double power;
		// Minecraft attribute bonuses (added to the player's base values)
		public double mcAttack, mcHealth, mcArmor, mcToughness, mcMove, mcAttackSpeed, mcKnockback;
		public boolean flight, flightOpen, noFall, manifest, lastStand;
		public double flightCost, flightSpeed;
		public boolean flightFree;   // 2.4.58: effortless flight
		/** v6: capstone rules in force (burncap7, taijiplus, artpure), and the root's element rules (edge, growth, ...). */
		public final java.util.Set<String> rules = new java.util.HashSet<>();
		public int abilSlots = 4;
		public double reserveMax = 100;
		/* v6 wave 2: the body */
		public double weapon, tribHeal, rage, rageSpd, fieldMult = 1, pillMult = 1, perk;
	}

	public static double purity(Cultivator c) { int n = Math.max(1, c.root.size()); return Data.PURITY[Math.min(5, n)]; }

	/** Flow and Clash factor for each element of the root. */
	public static double flowFactor(Cultivator c, Element e) {
		List<Element> els = c.rootEls();
		double f = 1;
		boolean[] ph = new boolean[5];
		for (Element x : els) ph[x.phase.ordinal()] = true;
		int a = e.phase.ordinal();
		Physiques.Phys body = Physiques.active(c);
		boolean noClash = body != null && body.rules().contains("noclash");
		for (int b = 0; b < 5; b++) {
			if (b == a || !ph[b]) continue;
			if ((a + 1) % 5 == b || (b + 1) % 5 == a) f += Data.FLOW;
			else {
				// overcoming pair: cancelled when the phase between them is also present
				int mid = ((a + 2) % 5 == b) ? (a + 1) % 5 : (b + 1) % 5;
				if (!ph[mid] && !noClash) f -= Data.CLASH;
			}
		}
		return f;
	}

	public static Phase bestPhase(Cultivator c) {
		List<Element> els = c.rootEls();
		return els.isEmpty() ? null : els.get(0).phase;
	}

	public static D derive(Cultivator c) {
		Tune t = Tune.get();
		D d = new D();
		Path path = c.path();
		Bag fx = new Bag(), dao = new Bag(), rt = new Bag();
		double P = purity(c);
		for (Element e : c.rootEls()) {
			double f = flowFactor(c, e);
			for (var en : e.special.map().entrySet()) rt.add(en.getKey(), en.getValue() * P * f);
		}
		d.taijiBand = Data.taijiBand(c.taiji);
		double tAtk = 0, tHp = 0, tDef = 0;
		switch (d.taijiBand) {
			case 0 -> { tDef = 0.25; fx.add("ls", 0.03); }
			case 1 -> tDef = 0.10;
			case 2 -> { tAtk = 0.08; tHp = 0.08; tDef = 0.08; }
			case 3 -> tAtk = 0.10;
			case 4 -> { tAtk = 0.25; fx.add("burn", 0.05); }
			default -> {}
		}
		// v6: the practised methods (main and supporting arts); their capstone rules
		double methQi = Methods.fold(c, fx, d.rules);
		// v6 wave 2: the body, and the pressure points opened
		Physiques.fold(c, fx, d.rules);
		Points.fold(c, fx, d.rules);
		Halls.fold(c, fx, d.rules);
		Sects.fold(c, fx); // v6 wave 4: the sect treasure
		Sects.mechRules(c, d.rules, fx); // and the sect mechanic
		if (d.rules.contains("taijiplus") && d.taijiBand == 2) { tAtk *= 1.5; tHp *= 1.5; tDef *= 1.5; }
		for (Element e : c.rootEls()) d.rules.add(e.rule);
		boolean sm = path != Path.DUAL; // single-minded
		// Laws and Intents
		double lawQi = 0;
		for (var en : c.laws.entrySet()) {
			Data.Law L = Data.LAWS.get(en.getKey());
			if (L == null) continue;
			double m = lawMult(en.getValue()) * soulLaw(c);
			for (var f : L.fx().map().entrySet()) dao.add(f.getKey(), f.getValue() * m);
			lawQi += 0.01 * Data.LAW_LVL[L.tier()] * m;
		}
		// Martial Intents (contents section 8): each owned intent adds its rule; Taiji Intent only in the Taiji state
		for (String id : c.laws.keySet()) {
			if (!id.startsWith("i_")) continue;
			if (id.equals("i_taiji") && d.taijiBand != 2) continue;
			d.rules.add("intent_" + id.substring(2));
		}
		if (d.rules.contains("intent_sword")) fx.add("pen", 0.15);
		if (d.rules.contains("intent_body")) fx.add("hp", 0.20);
		// sect (methods took the canon's place above)
		double canonQi = methQi, sectQi = 0;
		Data.Sect S = Data.sect(c.sect);
		if (S != null) {
			double aff = Sects.affinity(c, S); // element affinity: +15% or -10%
			for (var f : S.fx().map().entrySet()) { if (f.getKey().equals("qi")) sectQi += f.getValue() * aff; else fx.add(f.getKey(), f.getValue() * aff); }
			canonQi += Data.RANKS[c.rank].qi();
		} else if (c.created) {
			// 2.4.60 (the rogue's road, †): the wanderer's way. One of no sect cultivates as a disciple of the rank their
			// realm would hold, at a share of what that rank gives
			double tw = Math.max(path.qi() ? Data.tauOf(Math.min(c.r, 11), c.r >= 11 ? 0 : c.j) : 0, path.martial() ? t.mTau[Math.min(c.ms, t.mTau.length - 1)] : 0);
			canonQi += Data.RANKS[Roadside.sectlessOpens(tw)].qi() * Data.ROGUE_RANK_SHARE;
		}
		// martial perks (+30% for a single-minded martial artist)
		int mr = c.martialRealm();
		if (path.martial()) for (int i = 1; i <= mr; i++) for (var f : Data.MARTIAL[i].fx().map().entrySet()) fx.add(f.getKey(), f.getValue() * (sm ? 1.3 : 1) * (1 + fx.get("perk")) * Sects.martialPerks(c));
		// attributes, with growth from nothing else for now
		for (int i = 0; i < d.attrs.length; i++) d.attrs[i] = Math.max(0, c.attrs[i]);
		int str = d.attrs[0], con = d.attrs[1], agi = d.attrs[2], spi = d.attrs[3], com = d.attrs[4], luk = d.attrs[5], wil = d.attrs[6];
		// combat bases
		d.tauC = path.qi() ? Data.tauOf(Math.min(c.r, 11), c.r >= 11 ? 0 : c.j) : 0;
		d.tauM = path.martial() ? t.mTau[Math.min(c.ms, t.mTau.length - 1)] : 0;
		if (c.ascended && path == Path.MARTIAL) d.tauM = 11;
		double coreC = c.core >= 0 ? Data.CORES[c.core].combat() : 1, soulC = c.soul >= 0 ? Data.SOULS[c.soul].combat() : 1;
		double seaC = c.sea >= 0 ? Data.CORES[c.sea].combat() : 1, msoulC = c.msoul >= 0 ? Data.SOULS[c.msoul].combat() : 1;
		d.kc = path.qi() ? Data.combatBase(Math.min(c.r, 11), c.r >= 11 ? 0 : c.j) * coreC * soulC * foundBonus(c.fp) : 0;
		d.km = path.martial() ? Data.combatBaseF(d.tauM) * seaC * msoulC * foundBonus(c.tq) * (1 + 0.06 * mr) : 0;
		switch (path) {
			case CULTIVATOR -> { d.k = d.kc * (1 + Data.SINGLE_MINDED); d.tau = d.tauC; }
			case MARTIAL -> { d.k = d.km * (1 + Data.SINGLE_MINDED); d.tau = d.tauM; }
			default -> { d.k = Math.max(d.kc, d.km) + Data.DUAL_OTHER * Math.min(d.kc, d.km); d.tau = Math.max(d.tauC, d.tauM); }
		}
		d.k = Math.max(1, d.k);
		int fg = Data.foundGrade(Math.max(path.qi() ? c.fp : 0, path.martial() ? c.tq : 0));
		double perfect = fg >= 8 ? 1.2 : 1;
		double atkB = (1 + fx.get("atk")) * (1 + dao.get("atk")) * (1 + rt.get("atk"));
		double hpB = (1 + fx.get("hp")) * (1 + dao.get("hp")) * (1 + rt.get("hp"));
		double defB = (1 + fx.get("def")) * (1 + dao.get("def")) * (1 + rt.get("def"));
		d.atkMul = (1 + 0.03 * str) * atkB * (1 + tAtk) * perfect;
		d.hpMul = (1 + 0.03 * con) * hpB * (1 + tHp) * perfect;
		d.defMul = (1 + 0.01 * con) * defB * (1 + tDef) * perfect;
		d.atk = 10 * d.k * d.atkMul;
		d.hp = 100 * d.k * d.hpMul;
		d.def = 5 * d.k * d.defMul;
		if (d.rules.contains("bulwark")) { d.atk += (d.rules.contains("bulwark20") ? 0.20 : 0.15) * d.def; d.atkMul = d.atk / (10 * d.k); }
		d.spd = Math.min(3, 1 + 0.006 * agi + fx.get("spd") + dao.get("spd") + rt.get("spd"));
		d.crit = Math.min(0.75, 0.05 + 0.3 * agi / (agi + 300.0) + 0.15 * luk / (luk + 500.0) + fx.get("crit") + dao.get("crit") + rt.get("crit"));
		d.cdmg = 1.5 + str / (str + 400.0) + fx.get("cdmg") + dao.get("cdmg") + rt.get("cdmg");
		d.dodge = Math.min(0.5, 0.25 * agi / (agi + 500.0) + fx.get("dodge") + dao.get("dodge") + rt.get("dodge"));
		d.dmg = (1 + fx.get("dmg") + dao.get("dmg"));
		d.dr = Math.min(0.5, 0.15 * wil / (wil + 600.0) + fx.get("dr") + dao.get("dr"));
		d.pen = Math.min(0.7, fx.get("pen") + dao.get("pen") + rt.get("pen"));
		d.regen = Math.min(0.06, fx.get("regen") + dao.get("regen") + rt.get("regen"));
		d.burn = fx.get("burn") + dao.get("burn") + rt.get("burn");
		d.freeze = Math.min(0.15, fx.get("freeze") + dao.get("freeze") + rt.get("freeze"));
		d.stun = Math.min(0.2, fx.get("stun") + dao.get("stun"));
		d.ls = Math.min(0.25, fx.get("ls") + dao.get("ls"));
		if (d.rules.contains("healcut")) { d.regen *= 0.8; d.ls *= 0.8; }
		d.weapon = fx.get("weapon"); d.tribHeal = fx.get("tribheal"); d.rage = fx.get("rage"); d.rageSpd = fx.get("ragespd");
		d.fieldMult = 1 + fx.get("field"); d.pillMult = 1 + fx.get("pill"); d.perk = fx.get("perk");
		d.eatk = Math.min(0.4, fx.get("eatk") + dao.get("eatk") + rt.get("eatk"));
		d.absorb = Math.min(0.5, fx.get("absorb") + dao.get("absorb"));
		d.pressRes = 0.10 * wil / (wil + 400.0) + fx.get("press") + dao.get("press") + Combat.WILL_AURA * Math.min(Combat.WILL_AURA_MAX, c.willAura);
		d.lrRaw = 0.3 * wil / (wil + 400.0) + fx.get("lr") + dao.get("lr") + rt.get("lr");
		d.lr = d.lrRaw / (1 + d.lrRaw);
		d.tribSoft = fx.get("trib") + (c.core >= 0 ? Data.CORES[c.core].trib() : 0) + (c.soul >= 0 ? Data.SOULS[c.soul].trib() : 0)
			+ (c.sea >= 0 ? Data.CORES[c.sea].trib() : 0) + (c.msoul >= 0 ? Data.SOULS[c.msoul].trib() : 0)
			+ (fg >= 2 ? 0.05 : 0) + (fg >= 4 ? 0.05 : 0) + (d.rules.contains("affinity") ? 0.10 : 0);
		d.loot = 1 + 0.004 * luk + fx.get("loot") + dao.get("loot");
		d.alch = fx.get("alch") + dao.get("alch") + rt.get("alch");
		d.alchq = fx.get("alchq");
		d.lifeF = fx.get("life");
		d.lawCut = fx.get("lawcut");
		d.brewSpeed = 1 + fx.get("brew");
		d.mBrewSpeed = d.brewSpeed + fx.get("mbrew");
		d.furnaceSlots = 4 + (int) Math.round(fx.get("slots")) + c.alchLvl / 10;
		d.manifest = path.martial() && mr >= 8;
		d.lastStand = path.martial() && mr >= 11;
		// cultivation speed: each factor multiplies
		double karmaQi = Math.min(Data.KARMA_CAP, Data.KARMA_QI * c.bestRealm), karmaIns = Math.min(Data.KARMA_CAP, Data.KARMA_INS * c.bestRealm);
		double karmaM = Math.min(Data.KARMA_CAP, Data.KARMA_MXP * c.bestMartial);
		double rootQi = 1 + Data.ROOT_QI[Math.max(1, Math.min(5, c.root.size()))] + rt.get("qi");
		int fgq = Data.foundGrade(c.fp);
		d.qiMult = rootQi * (1 + canonQi) * (1 + lawQi) * (1 + 0.01 * spi + fx.get("qi")) * (1 + Data.FOUND_QI * c.fp) * (fgq >= 5 ? 1.1 : 1)
			* (c.core >= 0 ? Data.CORES[c.core].qi() : 1) * (1 + sectQi) * (1 + karmaQi);
		// martial training: the twin of each cultivation factor, so the martial path keeps the same pace
		int fgm = Data.foundGrade(c.tq);
		d.mxpMult = rootQi * (1 + (path == Path.MARTIAL ? canonQi : 0)) * (1 + lawQi) * (1 + 0.01 * con + fx.get("mxp")) * (1 + Data.FOUND_QI * c.tq) * (fgm >= 5 ? 1.1 : 1)
			* (c.sea >= 0 ? Data.CORES[c.sea].qi() : 1) * (1 + sectQi) * (1 + karmaM);
		double xpAll = 1 + fx.get("xp");
		d.qiMult *= xpAll; d.mxpMult *= xpAll;
		d.insMult = xpAll * (1 + 0.02 * com + fx.get("ins")) * (1 + dao.get("ins")) * (1 + rt.get("ins")) * (c.soul >= 0 ? Data.SOULS[c.soul].ins() : c.msoul >= 0 ? Data.SOULS[c.msoul].ins() : 1) * (1 + karmaIns);
		d.lawsOpen = lawsOpen(c);
		// phases
		d.phase = bestPhase(c);
		d.resonance = 1 + Data.ROOT_RES * purity(c);
		// lifespan
		double base;
		if (c.ascended || c.r >= Data.TRUE_IMMORTAL) base = Double.POSITIVE_INFINITY;
		else {
			int lr = path.qi() ? c.r : 0;
			if (path.martial()) lr = Math.max(lr, (int) Math.floor(d.tauM));
			base = Data.LIFESPAN[Math.min(10, lr)];
		}
		double extra = (c.core >= 0 ? Data.CORES[c.core].life() : 0) + (c.soul >= 0 ? Data.SOULS[c.soul].life() : 0)
			+ (c.sea >= 0 ? Data.CORES[c.sea].life() : 0) + (c.msoul >= 0 ? Data.SOULS[c.msoul].life() : 0)
			+ (path.martial() ? Data.MARTIAL_LIFE[mr] : 0) + c.lifePills + fx.get("lifeyears");
		d.lifespan = (base + extra) * (1 + d.lifeF);
		// one number to compare with the browser game
		double mit = Math.min(0.85, d.def / (d.def + 50 * d.k));
		d.power = Math.sqrt(d.atk * d.spd * d.dmg * (1 + d.crit * (d.cdmg - 1)) * d.hp / ((1 - d.dr) * (1 - d.dodge) * (1 - mit)));
		// Minecraft: exponential power folded onto a logarithmic scale, so a True Immortal is godlike but a fresh
		// cultivator plays like vanilla
		d.mcAttack = Math.max(0, 1.0 * log2(d.atk / 10) + 0.5 * log2(d.dmg));
		d.mcHealth = Math.max(0, 2.5 * log2(d.hp / 100));
		d.mcArmor = Math.max(0, Math.min(20, 0.5 * log2(d.def / 5)));
		d.mcToughness = Math.max(0, Math.min(12, 0.3 * log2(d.def / 5)));
		d.mcMove = Math.max(-0.2, Math.min(0.6, 0.002 * agi + 0.25 * (d.spd - 1) + fx.get("move")));
		d.mcAttackSpeed = Math.min(1.0, d.spd - 1);
		d.mcKnockback = Math.min(1.0, 0.03 * d.tau);
		d.flightOpen = d.tau >= Data.FLIGHT_TAU; // the body is light enough
		d.flight = d.tau >= Data.FLIGHT_TOLD;    // and from a golden core on, the cultivator knows it
		d.flightFree = d.tau >= Data.EFFORTLESS_TAU;   // 2.4.58: the soul is light, and the air bears it for nothing
		d.flightCost = d.flightFree ? 0 : Data.flightCost(d.tau);
		d.flightSpeed = Data.flightSpeed(d.tau);
		d.noFall = d.tau >= 3;    // Core Formation, or its martial equal
		d.abilSlots = abilitySlots(d.tau);
		d.reserveMax = 100 + 25 * Math.floor(d.tau);
		return d;
	}

	static double log2(double x) { return x <= 0 ? 0 : Math.log(x) / Math.log(2); }
	public static double foundBonus(double fp) {
		int g = Data.foundGrade(fp);
		double per = Data.FOUND_BONUS * (g >= 6 ? 4.0 / 3 : 1);
		return 1 + per * fp;
	}
	public static double lawMult(int stars) { return 1 + 0.2 * (Math.max(1, stars) - 1); }
	static double soulLaw(Cultivator c) { return c.soul >= 0 ? Data.SOULS[c.soul].law() : c.msoul >= 0 ? Data.SOULS[c.msoul].law() : 1; }

	public static boolean lawsOpen(Cultivator c) {
		Path p = c.path();
		if (p.qi() && (c.r >= 4 || (c.r == 3 && c.fp >= 32))) return true;
		return p.martial() && (c.martialRealm() >= Data.MART_SOUL || (c.martialRealm() >= Data.MART_GOLDEN && c.tq >= 32));
	}

	/** Small accumulator for effect keys. */
	static final class Bag {
		final java.util.HashMap<String, Double> m = new java.util.HashMap<>();
		void add(String k, double v) { m.merge(k, v, Double::sum); }
		double get(String k) { return m.getOrDefault(k, 0.0); }
	}

	/* ===================================================================== rates */

	public static double need(Cultivator c) {
		if (c.r >= Data.TRUE_IMMORTAL) return Double.POSITIVE_INFINITY;
		double n = Tune.get().qiNeed[c.stepK()];
		Physiques.Phys p = Physiques.active(c);
		if (p != null && p.rules().contains("chaosqi") && c.r < 3) n *= 1.3; // Primordial Chaos: steps need more before Core Formation
		return n;
	}

	public static double mNeed(Cultivator c) {
		return Tune.get().mNeed[Math.min(c.ms, Data.M_STAGE_N - 1)];
	}

	public static double mBase(Cultivator c) {
		return Data.qiBaseF(Tune.get().mTau[Math.min(c.ms, Data.M_STAGE_N - 1)]);
	}

	public static final double MEDITATE = 2.0, BREATH = 3.0, BREATH_LEN = 30, BREATH_CD = 120, OFFLINE = 0.25, OFFLINE_CAP = 12 * 3600;
	public static final double KILL_SEC = 20;

	public static double qiRate(Cultivator c, D d, boolean active, boolean meditating) { return qiRate(c, d, active, meditating, 1); }

	public static double qiRate(Cultivator c, D d, boolean active, boolean meditating, double field) {
		if (!c.path().qi() || c.r >= Data.TRUE_IMMORTAL) return 0;
		if (d.rules.contains("noqi")) return 0;
		double rate = Data.qiBase(c.r, c.j) * d.qiMult * field * d.fieldMult * (d.rules.contains("twin") ? Physiques.TWIN_RATE / Physiques.TWIN_COST : 1);
		if (c.injuryLeft > 0) rate *= 0.5;
		if (c.methods.revLeft > 0) rate *= Methods.REVERSED_MULT;
		if (active && c.blessLeft > 0) rate *= Data.BLESS_MULT;
		if (active) rate *= Halls.meal(c) * Halls.lesson(c);
		if (active) {
			if (c.breathLeft > 0) rate *= BREATH;
			if (c.qiPillLeft > 0) rate *= c.qiPillMult;
			if (meditating) rate *= MEDITATE;
			if (c.epiphanyLeft > 0) rate *= Data.EPIPHANY_MULT;
		}
		return rate;
	}

	public static double mRate(Cultivator c, D d, boolean active, boolean meditating) { return mRate(c, d, active, meditating, 1, false); }

	public static double mRate(Cultivator c, D d, boolean active, boolean meditating, double field, boolean bathing) {
		if (!c.path().martial() || c.ascended) return 0;
		if (d.rules.contains("martialcap4") && c.ms >= 4 * 3 + 2 && c.mxp >= mNeed(c)) return 0; // Heavenly Dao: no further than Peak Master
		double rate = mBase(c) * d.mxpMult * (c.path() == Path.DUAL ? Data.DUAL_MXP : 1) * field * (d.rules.contains("twin") ? Physiques.TWIN_RATE / Physiques.TWIN_COST : 1);
		if (c.injuryLeft > 0) rate *= 0.5;
		if (c.methods.revLeft > 0 && c.path() == Path.MARTIAL) rate *= Methods.REVERSED_MULT;
		if (active && c.blessLeft > 0) rate *= Data.BLESS_MULT;
		if (active && bathing && c.bathLeft > 0) rate *= 1 + (c.bathMult - 1) * c.bathBoost;
		if (active) rate *= Halls.meal(c) * Halls.lesson(c);
		if (active) {
			if (c.breathLeft > 0) rate *= BREATH;
			if (c.qiPillLeft > 0 && c.path() == Path.MARTIAL) rate *= c.qiPillMult; // the Qi Gathering Pill drives training on the martial path
			if (meditating) rate *= MEDITATE;
			if (c.epiphanyLeft > 0) rate *= Data.EPIPHANY_MULT;
		}
		return rate;
	}

	public static double insRate(Cultivator c, D d, boolean active) {
		if (!d.lawsOpen) return 0;
		double rate = Data.insightBase(d.tau) * d.insMult;
		if (active && c.blessLeft > 0) rate *= Data.BLESS_MULT;
		if (active && c.enlPillLeft > 0) rate *= c.enlPillMult;
		if (active && c.lectureLeft > 0) rate *= Data.LECTURE_MULT;
		return rate;
	}

	/** Martial experience for defeating a mob with this much maximum health. */
	public static double killXp(Cultivator c, D d, double mobMaxHp) {
		if (!c.path().martial()) return 0;
		double f = Math.max(0.5, Math.min(3, Math.sqrt(mobMaxHp / 20.0)));
		return mBase(c) * KILL_SEC * f * d.mxpMult * (c.path() == Path.DUAL ? Data.DUAL_MXP : 1);
	}

	/** A foe falls to the cultivator: martial experience, sect merit, and the master's healing clock. */
	public static void onKill(Cultivator c, D d, double mobMaxHp, Env env) {
		c.kills++;
		c.killsSinceWin++;
		String mech = Sects.onKill(c); // Storm Charge, Blood Debt
		if (mech != null) env.msg(mech);
		if (c.path().martial() && !c.ascended) {
			double g = killXp(c, d, mobMaxHp);
			c.gainM += g;
			c.mxp = Math.min(mNeed(c) * (1 + Data.FOUND_CAP), c.mxp + g);
			martialAdvance(c, env);
		}
		if (d.rules.contains("asuradrift")) { c.taiji = Math.min(100, c.taiji + 1); Physiques.bound(c); }
		addMerit(c, 0.2 * Math.pow(1.9, Math.max(1, Math.floor(d.tau))));
		missionProgress(c, "hunt", 1);
	}

	/* ===================================================================== the tick */

	public static void tick(Cultivator c, double dt, Env env) {
		if (!c.created) return;
		D d = derive(c);
		boolean med = env.meditating();
		c.playSec += dt;
		if (med) c.meditate += dt;
		if (c.breathLeft > 0) c.breathLeft = Math.max(0, c.breathLeft - dt);
		if (c.breathCd > 0) c.breathCd = Math.max(0, c.breathCd - dt);
		if (c.qiPillLeft > 0) { c.qiPillLeft = Math.max(0, c.qiPillLeft - dt); if (c.qiPillLeft == 0) c.qiPillMult = 1; }
		if (c.enlPillLeft > 0) { c.enlPillLeft = Math.max(0, c.enlPillLeft - dt); if (c.enlPillLeft == 0) c.enlPillMult = 1; }
		if (c.injuryLeft > 0) c.injuryLeft = Math.max(0, c.injuryLeft - dt * (d.rules.contains("injuryfast") ? 2 : 1) * (d.rules.contains("injuryhalf") ? 2 : 1));
		bodyTick(c, d, dt, env);
		if (c.blessLeft > 0) c.blessLeft = Math.max(0, c.blessLeft - dt);
		epiphany(c, dt, med || (env.bathing() && c.bathLeft > 0), env);
		if (c.blessCd > 0) c.blessCd = Math.max(0, c.blessCd - dt);
		Sects.count(c, dt);
		Sects.tickMech(c, dt, env);
		Sects.grant(c, env);
		if (Sects.earn(c, env)) env.onTreasure(c.sect);
		String taught = Halls.tick(c, dt);
		if (taught != null) env.msg(taught);
		if (c.chained > 0) c.chained = Math.max(0, c.chained - dt);
		boolean bath = env.bathing() && c.bathLeft > 0;
		c.bathBoost = bath ? env.bathBoost() : 1;
		Methods.practise(c, dt, d.tau, env);
		c.abil.reserve = Math.min(1, c.abil.reserve + dt * RESERVE_REGEN * (1 + c.gearRegen) * (med ? 2 : 1) * (env.depleted() ? Data.depletedRegen(env.qiField()) : 1));
		tickOwn(c, dt);
		regenCirc(c, d, dt);
		openRegions(c, d);
		double qf = Math.max(0.1, Math.min(Data.FIELD_CAP, env.qiField())), bf = Math.max(0.1, Math.min(Data.FIELD_CAP, env.bodyField()));
		gain(c, d, dt, true, med, env, qf, bf, bath);
		if (bath) { c.bathLeft = Math.max(0, c.bathLeft - dt); if (c.bathLeft == 0) c.bathMult = 1; }
		if (med) c.restField = qf;
		fly(c, d, dt, env);
		brew(c, d, dt, env);
		age(c, d, dt, env);
		sectClock(c, env);
	}

	/** Flight burns Qi (training, on the martial path) every second in the air. Out of it, you come down. */
	static void fly(Cultivator c, D d, double dt, Env env) {
		if (!env.flying() || d.flightFree) return;
		double cost = d.flightCost * dt * (env.swordFlight() ? Data.SWORD_FLIGHT_COST : 1);
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) {
			c.qi -= cost;
			if (c.qi <= 0) { c.qi = 0; env.onFlightSpent(); }
		} else if (c.path().martial() && !c.ascended) {
			c.mxp -= cost;
			if (c.mxp <= 0) { c.mxp = 0; env.onFlightSpent(); }
		}
	}

	/** Enough in hand to leave the ground: five seconds' worth. */
	public static boolean canFly(Cultivator c, D d) {
		if (!d.flightOpen) return false;
		if (d.flightFree) return true;
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) return c.qi >= d.flightCost * 5;
		if (c.path().martial() && !c.ascended) return c.mxp >= d.flightCost * 5;
		return true;
	}

	/** Regions open by realm level (the v6 rule), so the martial path is never locked out; masters still hold the cores. */
	public static void openRegions(Cultivator c, D d) {
		int lv = Math.min(10, (int) Math.floor(d.tau) + 1);
		if (lv > c.regions) c.regions = lv;
	}

	static void regenCirc(Cultivator c, D d, double dt) {
		int max = Data.CIRC_MAX + (Data.foundGrade(Math.max(c.fp, c.tq)) >= 0 ? 1 : 0);
		if (c.circ < max) c.circ = Math.min(max, c.circ + dt / Data.CIRC_REGEN);
	}

	static void gain(Cultivator c, D d, double dt, boolean active, boolean med, Env env, double qf, double bf, boolean bath) {
		// 2.4.12 (Daniel): no cultivation unless cultivating, except for the bodies that gather by themselves; away, only
		// those bodies and the Still Mind sect gather anything
		double share = selfShare(d);
		double off = active ? 1 : Math.max(share, Sects.stillMind(c) ? Sects.STILL_MIND_QI : 0);
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) {
			double need = need(c);
			double rate = !active ? qiRate(c, d, false, false, qf) : med ? qiRate(c, d, true, true, qf) : qiRate(c, d, true, true, qf) * share;
			double g = rate * dt * off;
			c.gainQi += g;
			c.qi = Math.min(need * (1 + Data.FOUND_CAP), c.qi + g);
			if (c.autoAdvance) autoAdvance(c, env);
		}
		if (c.path().martial() && !c.ascended) {
			double need = mNeed(c);
			boolean training = med || bath;
			double rate = !active ? mRate(c, d, false, false, bf, false) : training ? mRate(c, d, true, med, bf, bath) : mRate(c, d, true, true, bf, false) * share;
			double g = rate * dt * off;
			c.gainM += g;
			c.mxp = Math.min(need * (1 + Data.FOUND_CAP), c.mxp + g);
			martialAdvance(c, env);
		}
		if (d.lawsOpen) c.insight += insRate(c, d, active) * dt * (active ? 1 : Sects.awayRate(c, OFFLINE));
	}

	static void age(Cultivator c, D d, double dt, Env env) {
		c.age += Data.AGE_PER_HOUR * dt / 3600.0;
		if (c.age >= d.lifespan) {
			String refused = Sects.refuseOldAge(c, d); // Evergreen, Phoenix: once a life
			if (refused != null) env.msg(refused); else env.onOldAge();
		}
	}

	/** Sudden enlightenment (2.4.12, Daniel): while cultivating, a 0.1% chance every ten seconds of x10 for a minute. */
	static void epiphany(Cultivator c, double dt, boolean cultivating, Env env) {
		if (c.epiphanyLeft > 0) c.epiphanyLeft = Math.max(0, c.epiphanyLeft - dt);
		if (!cultivating) return;
		c.epiphanyRoll += dt;
		while (c.epiphanyRoll >= Data.EPIPHANY_ROLL) {
			c.epiphanyRoll -= Data.EPIPHANY_ROLL;
			if (c.epiphanyLeft <= 0 && env.rng().nextDouble() < Data.EPIPHANY_ODDS) {
				c.epiphanyLeft = Data.EPIPHANY_LEN;
				env.msg(Lang.dk(Lang.NS + "epiphany.start", "Sudden enlightenment! For one minute your cultivation runs ten times as fast."));
			}
		}
	}

	/** Time away: everything carries on at a quarter of base speed, with no buffs, for up to 12 hours. The place you sat down in still counts. */
	public static double offline(Cultivator c, double sec, Env env) {
		if (!c.created || sec <= 0) return 0;
		sec = Math.min(sec, OFFLINE_CAP);
		c.offlineSec += sec;
		double left = sec;
		while (left > 0) {
			double dt = Math.min(60, left);
			D d = derive(c);
			regenCirc(c, d, dt);
			double rest = Math.max(1, Math.min(Data.FIELD_CAP, c.restField));
			gain(c, d, dt, false, false, env, rest, 1 + Data.BODY_SHARE * (rest - 1), false);
			Methods.practise(c, dt * Sects.awayRate(c, OFFLINE), d.tau, env);
			int herbs = Sects.garden(c, dt);
			if (herbs > 0) env.onGarden(herbs);
			brewOffline(c, d, dt, env);
			c.age += Data.AGE_PER_HOUR * OFFLINE * dt / 3600.0;
			left -= dt;
		}
		return sec;
	}

	/* ===================================================================== foundation and steps */

	/** The foundation of the step you stand on: circulation plus spare Qi. At a realm's last step this is your solidity. */
	public static double stepFoundation(Cultivator c) {
		if (c.r >= Data.TRUE_IMMORTAL) return 1;
		double need = need(c);
		double spare = Math.max(0, c.qi - need) / (need * Data.FOUND_CAP);
		return spare > 1 - 1e-9 ? 1 : Math.max(0, spare);   // 2.4.12: built only by gathering past the goal (a full 30% is flawless despite rounding)
	}

	public static double stageTemper(Cultivator c) {
		double need = mNeed(c);
		double spare = Math.max(0, c.mxp - need) / (need * Data.FOUND_CAP);
		return spare > 1 - 1e-9 ? 1 : Math.max(0, spare);
	}

	public static boolean atLastStep(Cultivator c) { return c.r < Data.TRUE_IMMORTAL && c.j >= Data.REALMS[c.r].n() - 1; }

	/**
	 * Circulate as the sweeping light crosses the gold mark. dist: how far from the mark (0..1 of the track). Since
	 * 2.4.12 (Daniel) it no longer tempers the step: a Perfect press gives at once what thirty seconds of meditation
	 * would, a Good press ten seconds' worth, and a Weak one nothing.
	 */
	public static int circulate(Cultivator c, double dist, Env env) {
		if (c.circ < 1) return -1;
		c.circ -= 1;
		int q = dist <= Data.ZONE_PERFECT ? 0 : dist <= Data.ZONE_GOOD ? 1 : 2;
		double secs = q == 0 ? Data.CIRC_PERFECT_SEC : q == 1 ? Data.CIRC_GOOD_SEC : 0;
		if (secs > 0) burst(c, secs, env);
		return q;
	}

	/** Qi (and martial training) worth this many seconds of meditation where the cultivator stands, given at once. */
	public static void burst(Cultivator c, double secs, Env env) {
		D d = derive(c);
		double qf = Math.max(0.1, Math.min(Data.FIELD_CAP, env.qiField())), bf = Math.max(0.1, Math.min(Data.FIELD_CAP, env.bodyField()));
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) {
			double need = need(c), g = qiRate(c, d, true, true, qf) * secs;
			c.gainQi += g;
			c.qi = Math.min(need * (1 + Data.FOUND_CAP), c.qi + g);
			if (c.autoAdvance) autoAdvance(c, env);
		}
		if (c.path().martial() && !c.ascended) {
			double need = mNeed(c), g = mRate(c, d, true, true, bf, false) * secs;
			c.gainM += g;
			c.mxp = Math.min(need * (1 + Data.FOUND_CAP), c.mxp + g);
			martialAdvance(c, env);
		}
	}

	/** Eat a herb (2.4.12): a small burst, less for a herb below your level. Returns the seconds of meditation it was worth. */
	public static double eatHerb(Cultivator c, int tier, boolean rare, Env env) {
		D d = derive(c);
		int level = Math.min(10, (int) Math.floor(Math.max(0, d.tau)) + 1);
		double secs = (rare ? Data.HERB_RARE_SEC : Data.HERB_SEC) * Math.min(1, Math.max(1, tier) / (double) level);
		burst(c, secs, env);
		return secs;
	}

	/** 2.4.27: how many times longer a breath lasts at this realm (infinite: none needed); a water root is a level ahead. */
	public static double breath(D d, boolean water) {
		int i = (int) Math.floor(Math.max(0, d.tau)) + (water ? 1 : 0);
		return i >= Data.BREATH.length ? Double.POSITIVE_INFINITY : Data.BREATH[i];
	}

	/** Food a body needs at this realm (1 is a mortal's). */
	public static double hunger(D d) {
		int i = (int) Math.floor(Math.max(0, d.tau));
		return Data.HUNGER[Math.min(Data.HUNGER.length - 1, i)];
	}

	/**
	 * The share of the meditating rate a body gathers by itself when not cultivating (2.4.12): most gather nothing
	 * unless they sit or crouch to it; a few physiques never stop.
	 */
	public static double selfShare(D d) { return d.rules.contains("selfcult50") ? 0.5 : d.rules.contains("selfcult25") ? 0.25 : 0; }

	static void autoAdvance(Cultivator c, Env env) {
		for (int guard = 0; guard < 200; guard++) {
			if (atLastStep(c) || c.qi < need(c)) return;
			if (c.onlyFlawless && stepFoundation(c) < 1 - 1e-9) return;
			advance(c, env);
		}
	}

	/** Advance one step inside a realm. Returns null on success, or why not. */
	public static String advance(Cultivator c, Env env) {
		if (!c.path().qi()) return "The martial path does not gather Qi.";
		if (c.r >= Data.TRUE_IMMORTAL) return "You have ascended.";
		if (atLastStep(c)) return "This is the last step of the realm: break through.";
		double need = need(c);
		if (c.qi < need) return "Not enough Qi yet.";
		double f = stepFoundation(c);
		double spareUsed = Math.min(Math.max(0, c.qi - need), need * Data.FOUND_CAP);
		c.qi = Math.max(0, c.qi - need - spareUsed);
		seal(c, f, env);
		c.j++;
		c.temper = 0;
		Data.Sect s = Data.sect(c.sect);
		if (s != null) addMerit(c, 5 * Math.pow(1.9, c.r));
		env.onStep();
		return null;
	}

	static void seal(Cultivator c, double f, Env env) {
		Methods.grow(c, c.methods.main, Methods.STEP_PRACTICE, env);
		int before = Data.foundGrade(c.fp);
		c.fp += f;
		c.sealed++;
		c.freePts += 3 + (int) Math.round(Data.FOUND_BONUS > 0 ? 2 * f : 0);
		rootGrowth(c);
		int after = Data.foundGrade(c.fp);
		for (int g = before + 1; g <= after; g++) {
			c.freePts += Data.FOUND_GRADES[g].pts();
			env.msg("Foundation grade: " + Data.FOUND_GRADES[g].name() + ". " + Data.FOUND_GRADES[g].text());
		}
	}

	static void rootGrowth(Cultivator c) {
		double P = purity(c) * (Data.foundGrade(Math.max(c.fp, c.tq)) >= 3 ? 1.2 : 1);
		for (Element e : c.rootEls()) {
			addAttr(c, e.a1, e.s1 * P);
			addAttr(c, e.a2, e.s2 * P);
		}
	}

	static void addAttr(Cultivator c, String id, double v) {
		Attr a = Attr.valueOf(id.toUpperCase());
		// fractional growth carries over in a per-attribute remainder held in attrPills under "frac_x"
		String key = "frac_" + id;
		double acc = c.attrPills.getOrDefault(key, 0) / 1000.0 + v;
		int whole = (int) Math.floor(acc);
		c.attrs[a.ordinal()] += whole;
		c.attrPills.put(key, (int) Math.round((acc - whole) * 1000));
	}

	/* ===================================================================== breakthroughs */

	/** null if the cultivator may attempt the major breakthrough now, else the reason. */
	public static String canBreakthrough(Cultivator c) {
		if (!c.path().qi()) return "The martial path has no Qi breakthroughs.";
		if (c.r >= Data.TRUE_IMMORTAL) return "You have ascended.";
		if (!atLastStep(c)) return "Reach " + Data.REALMS[c.r].steps()[Data.REALMS[c.r].n() - 1] + " first.";
		if (c.qi < need(c)) return "Fill your Qi first.";
		return null;
	}

	public static double breakthroughChance(Cultivator c, int grade) {
		if (c.r != 1) return 1;
		int fg = Data.foundGrade(c.fp);
		return Math.min(1, 0.7 + 0.2 * stepFoundation(c) + (fg >= 2 ? 0.1 : 0) + Data.BT_CHANCE[Math.max(0, Math.min(3, grade))]);
	}

	/** One heavenly tribulation, worked out in advance; the Minecraft layer plays it strike by strike. */
	public static final class Trib {
		public int n;
		public double vitality;
		public double[] strike;
		public double resist;
		public double absorb;
		/** Thunder-Tempered Body: this share of each strike's damage heals back. */
		public double heal;
	}

	public static Trib tribulation(Cultivator c, D d, int grade) {
		Tune t = Tune.get();
		Trib tr = new Trib();
		int r = Math.min(10, Math.max(2, c.r));
		tr.n = Data.TRIB_N[r];
		if (d.rules.contains("tribmore")) tr.n = (int) Math.ceil(tr.n * 1.1); // Heaven-Favoured Body: heaven looks twice
		tr.heal = Math.min(0.5, d.tribHeal);
		int fg = Data.foundGrade(c.fp);
		tr.vitality = 1 + 0.6 * stepFoundation(c) + (fg >= 7 ? 0.2 : 0);
		double wards = 0;
		for (double w : c.wards) wards += w;
		double raw = d.lrRaw + wards + c.lessons;
		tr.resist = raw / (1 + raw);
		tr.absorb = d.absorb;
		double soft = Math.max(-0.2, Math.min(0.5, d.tribSoft));
		// a stronger body than a typical player at this step takes the lightning more easily
		double strength = Math.pow(expectedK(c.r, c.j) / Math.max(1, d.k), 0.15);
		double base = t.tribK * (3.0 / tr.n) * (1 - soft) * Data.BT_TRIB[Math.max(0, Math.min(3, grade))] * strength;
		tr.strike = new double[tr.n];
		for (int i = 0; i < tr.n; i++) {
			double shape = 0.6 + 0.8 * (tr.n == 1 ? 1 : (double) i / (tr.n - 1));
			if (i == tr.n - 1) shape *= 1.5;
			tr.strike[i] = base * shape;
		}
		return tr;
	}

	/** Guard multipliers: perfect, good, none. */
	public static final double[] GUARD = {0.35, 0.65, 0.90};

	public static double strikeDamage(Trib tr, int i, int guard, Random rng) {
		double noise = 0.85 + 0.3 * rng.nextDouble();
		return tr.strike[i] * GUARD[guard] * (1 - tr.resist) * (1 - tr.absorb) * (1 - tr.heal) * noise;
	}

	/** The expected combat base of a typical cultivator at this step (used to scale tribulations and masters). */
	public static double expectedK(int r, int j) {
		return Data.combatBase(Math.min(r, 11), j) * 1.9;
	}

	public static void breakthroughSuccess(Cultivator c, int grade, Env env) {
		double f = stepFoundation(c);
		c.qi = 0;
		seal(c, f, env);
		c.wards.clear();
		c.lessons = 0;
		c.temper = 0;
		c.r++;
		c.j = 0;
		c.freePts += 8;
		c.bestRealm = Math.max(c.bestRealm, c.r);
		if (c.r == 3) { c.avgAtCore = c.fp / Math.max(1, c.sealed); c.core = Data.coreFor(c.avgAtCore); env.msg("A " + Data.CORES[c.core].name() + " forms in your dantian."); }
		if (c.r == 4) { c.avgAtSoul = c.fp / Math.max(1, c.sealed); c.soul = soulFor(c, false); env.msg("A " + soulName(c, false) + " is born above your crown."); }
		if (c.r >= Data.TRUE_IMMORTAL) { c.ascended = true; c.chronicle.add("Life " + c.lives + ": ascended as a True Immortal after " + hours(c) + " of play."); }
		else c.chronicle.add("Life " + c.lives + ": reached " + Data.REALMS[c.r].name() + " at " + hours(c) + ".");
		if (Data.sect(c.sect) != null) addMerit(c, 40 * Math.pow(1.9, c.r));
		maybeDeviate(c, env);
		env.onRealm(c.r);
	}

	public static void breakthroughFail(Cultivator c, Env env) {
		// a quarter of your solidity is lost: tempering first, then spare Qi
		double lose = 0.25;
		double fromTemper = Math.min(c.temper, lose);
		c.temper -= fromTemper;
		lose -= fromTemper;
		if (lose > 0) { double need = need(c); c.qi = Math.max(need, c.qi - lose * need * Data.FOUND_CAP); }
		c.injuryLeft = Math.max(c.injuryLeft, 600);
		c.lessons = Math.min(0.4, c.lessons + 0.1);
		c.wards.clear();
		env.msg("The lightning breaks you. The pill is spent, you lose a quarter of your solidity and are injured for 10 minutes. Each failure teaches you: +10% resistance until you succeed.");
	}

	static void maybeDeviate(Cultivator c, Env env) {
		if (Sects.stillMind(c)) return; // Still Mind: no deviation
		int b = Data.taijiBand(c.taiji);
		if ((b == 0 || b == 4) && env.rng().nextDouble() < 0.10) {
			c.injuryLeft = Math.max(c.injuryLeft, 600);
			env.msg("Qi deviation! Your balance is too extreme: cultivation is halved for 10 minutes.");
		}
	}

	public static int soulFor(Cultivator c, boolean martial) {
		int core = martial ? c.sea : c.core;
		double avg = martial ? c.avgAtMSoul : c.avgAtSoul;
		boolean single = c.root.size() == 1;
		boolean yinYang = martial ? c.laws.containsKey("i_taiji") : (c.laws.containsKey("yin") && c.laws.containsKey("yang"));
		boolean taiji = Data.taijiBand(c.taiji) == 2;
		if (core >= 5 && avg >= 0.97 - 1e-9 && yinYang && taiji) return 5;
		if (core >= 4 && single && avg >= 0.90 - 1e-9) return 4;
		if (core >= 4 && avg >= 0.88 - 1e-9) return 3;
		if (core >= 2 && avg >= 0.75 - 1e-9) return 2;
		if (core >= 1 && avg >= 0.55 - 1e-9) return 1;
		return 0;
	}

	public static String soulName(Cultivator c, boolean martial) {
		int s = martial ? c.msoul : c.soul;
		if (s < 0) return "";
		if (s == 4 && !c.rootEls().isEmpty()) return martial ? c.rootEls().get(0).label + " Soul" : Data.EL_INFANT.get(c.rootEls().get(0));
		return martial ? Data.SOULS[s].martial() : Data.SOULS[s].name();
	}

	public static String hours(Cultivator c) { return String.format("%.1f hours", c.playSec / 3600.0); }

	/* ===================================================================== the martial ladder */

	public static String martialName(int ms) {
		int m = Math.min(Data.M_MAX, ms / 3);
		return (m == 0 ? "" : Data.M_STAGES[ms % 3] + " ") + Data.MARTIAL[m].name();
	}

	static void martialAdvance(Cultivator c, Env env) {
		for (int guard = 0; guard < 60; guard++) {
			if (c.ascendReady || c.duelPending > 0) return;
			double need = mNeed(c);
			if (c.mxp < need) return;
			if (c.onlyFlawless && stageTemper(c) < 1 - 1e-9 && c.path() == Path.MARTIAL) return;
			if (c.ms >= Data.M_STAGE_N - 1) {
				c.ascendReady = true;
				env.msg("Limitless, at its peak. The heavens wait to be broken with the flesh: face the final duel when you are ready.");
				env.onDuelReady(15);
				return;
			}
			int next = c.ms + 1, nm = next / 3;
			if (next % 3 == 0 && nm >= Data.FIRST_MART_PILL) {
				if (c.mPill < 0) {
					int g = env.takeMartialPill(nm);
					if (g < 0) {
						if (!c.waitingPill) env.msg("Your martial experience is full. Brew a " + Data.MART_PILL[nm] + " (tier " + Data.GRADE_NAMES[Data.MART_T[nm]] + ") to enter " + Data.MARTIAL[nm].name() + ".");
						c.waitingPill = true;
						return;
					}
					c.waitingPill = false;
					c.mPill = g;
					env.msg("You swallow the " + Data.MART_PILL[nm] + ".");
				}
				if (Data.DUEL_GATE[nm]) {
					c.duelPending = nm;
					env.msg("Your heart demon rises at the gate of " + Data.MARTIAL[nm].name() + ". Face it when you are ready.");
					env.onDuelReady(nm);
					return;
				}
			}
			enterStage(c, env);
		}
	}

	public static void enterStage(Cultivator c, Env env) {
		double f = stageTemper(c);
		double need = mNeed(c);
		double spareUsed = Math.min(Math.max(0, c.mxp - need), Math.max(0, 1 - c.mtemper) * need * Data.FOUND_CAP);
		c.mxp = Math.max(0, c.mxp - need - spareUsed);
		int before = Data.foundGrade(c.tq);
		if (c.path() == Path.MARTIAL) {
			c.tq += f;
			c.msealed++;
			c.freePts += 3 + (int) Math.round(2 * f);
			rootGrowth(c);
			int after = Data.foundGrade(c.tq);
			for (int g = before + 1; g <= after; g++) {
				c.freePts += Data.FOUND_GRADES[g].pts();
				env.msg("Tempering grade: " + Data.FOUND_GRADES[g].name().replace("Foundation", "Body") + ". " + Data.FOUND_GRADES[g].text());
			}
		} else {
			c.tq += f * 0.5;
			c.msealed++;
			c.freePts += 1;
		}
		c.mtemper = 0;
		c.ms++;
		if (c.path() == Path.MARTIAL) Methods.grow(c, c.methods.main, Methods.STEP_PRACTICE, env);
		if (c.ms % 3 == 0) {
			int m = c.ms / 3;
			c.mPill = -1;
			c.freePts += c.path() == Path.MARTIAL ? 8 : 3;
			c.bestMartial = Math.max(c.bestMartial, m);
			if (c.phys != null && Physiques.addPurity(c, c.path() == Path.MARTIAL ? 1 : 0.5))
				env.msg(Lang.say(Lang.NS + "physique.purity", "Your body grows purer: purity %s.", Physiques.purity(c)));
			if (m == Data.MART_GOLDEN) { c.avgAtSea = c.tq / Math.max(1, c.msealed); c.sea = Data.coreFor(c.avgAtSea); env.msg("Your inner force gathers into a " + Data.CORES[c.sea].martial() + "."); }
			if (m == Data.MART_SOUL) { c.avgAtMSoul = c.tq / Math.max(1, c.msealed); c.msoul = soulFor(c, true); env.msg("A " + soulName(c, true) + " awakens in your body."); }
			c.chronicle.add("Life " + c.lives + ": entered " + Data.MARTIAL[m].name() + " at " + hours(c) + ".");
			if (Data.DUAL_GATE_DEVIATE[m]) maybeDeviate(c, env);
			if (Data.sect(c.sect) != null) addMerit(c, 40 * Math.pow(1.9, Math.max(1, Tune.get().mTau[c.ms])));
			env.onMartialRealm(m);
		} else if (Data.sect(c.sect) != null) addMerit(c, 5 * Math.pow(1.9, Math.max(1, Tune.get().mTau[c.ms])));
	}

	/** The Heart-Demon Duel: a mirror of yourself. Returns {health, damage per hit} as shares of your own. */
	public static double[] duelMirror(Cultivator c, D d) {
		double k = Tune.get().duelK;
		double wards = 0;
		for (double w : c.wards) wards += w;
		double raw = wards + c.lessons;
		double soften = (1 - raw / (1 + raw)) * (derive(c).rules.contains("duel15") ? 0.85 : 1);
		return new double[]{1.25 * k * soften, 0.06 * k * soften}; // wave 3: softened so a prepared duellist wins about 9 in 10 at the first try
	}

	public static void duelWin(Cultivator c, Env env) {
		c.wards.clear();
		c.lessons = 0;
		if (c.ascendReady) {
			c.ascendReady = false;
			c.ascended = true;
			c.chronicle.add("Life " + c.lives + ": broke the heavens with the flesh and ascended after " + hours(c) + " of play.");
			env.msg("You break the heavens with the flesh. The martial path ends in ascension.");
			env.onMartialRealm(15);
			return;
		}
		c.duelPending = 0;
		maybeDeviate(c, env);
		enterStage(c, env);
	}

	public static void duelLose(Cultivator c, Env env) {
		c.wards.clear();
		c.injuryLeft = Math.max(c.injuryLeft, 600);
		c.lessons = Math.min(0.4, c.lessons + 0.1);
		if (!c.ascendReady) { c.duelPending = 0; c.mPill = -1; }
		env.msg("Your heart demon throws you down. You are injured for 10 minutes" + (c.ascendReady ? "" : " and the pill is spent") + ". Each defeat teaches you: the demon grows weaker until you win.");
	}

	/* ===================================================================== attributes, Laws, sects */

	public static String spend(Cultivator c, Attr a, int n) {
		n = Math.min(n, c.freePts);
		if (n <= 0) return "No points to spend.";
		c.freePts -= n;
		c.attrs[a.ordinal()] += n;
		return null;
	}

	public static int lawMinTier(Data.Law L, int star) { return Data.LAW_MIN_R[L.tier()] + star - 1; }

	public static double lawCost(Cultivator c, D d, Data.Law L, int star) {
		int minR = Math.min(10, lawMinTier(L, star));
		double cut = d.lawCut;
		if (L.tri() != null && (L.tri().equals("zhen") || L.tri().equals("qian")) && "thunder".equals(c.sect)) cut = Math.max(cut, 0.25);
		double cost = Data.LAW_T[L.tier()] * Data.insightBase(minR) * 1.6 * (star > 1 ? 0.8 : 1) * (1 - Math.min(0.5, cut));
		return Math.round(cost);
	}

	/** null if the cultivator can learn (or deepen) this Law or Intent now, else the reason. */
	public static String canLearn(Cultivator c, D d, String id) {
		Data.Law L = Data.LAWS.get(id);
		if (L == null) return "Unknown.";
		if (!d.lawsOpen) return "Your soul cannot perceive the Laws yet.";
		Path p = c.path();
		if (L.martial() && !p.martial()) return "Intents belong to the martial path.";
		if (!L.martial() && !p.qi()) return "Laws belong to the cultivation path.";
		int stars = c.laws.getOrDefault(id, 0);
		if (stars >= Data.MAX_STARS) return "Fully deepened.";
		for (String pre : L.pre()) if (!c.laws.containsKey(pre)) return "Needs " + Data.LAWS.get(pre).name() + " first.";
		int need = lawMinTier(L, stars + 1);
		if (Math.floor(d.tau) < need) return "Opens at " + Data.REALMS[Math.min(11, need)].name() + ".";
		if (c.insight < lawCost(c, d, L, stars + 1)) return "Not enough " + (L.martial() ? "comprehension" : "insight") + ".";
		return null;
	}

	public static String learn(Cultivator c, String id) {
		D d = derive(c);
		String why = canLearn(c, d, id);
		if (why != null) return why;
		Data.Law L = Data.LAWS.get(id);
		int stars = c.laws.getOrDefault(id, 0);
		c.insight -= lawCost(c, d, L, stars + 1);
		c.laws.put(id, stars + 1);
		return null;
	}

	public static boolean sectVisible(Cultivator c, D d, Data.Sect s) {
		if (!s.hidden()) return true;
		if (s.needM() > 0) return c.path().martial() && c.martialRealm() >= s.needM();
		if (s.needR() > 0 && Math.floor(d.tau) < s.needR()) return false;
		if (Sects.kind(s.id()) == Sects.Kind.HIDDEN && Sects.entryWhy(c, s) != null) return false; // the Taiji Sword Palace, the Phoenix Nirvana Sect
		return s.needAlch() <= 0 || c.alchLvl >= s.needAlch();
	}

	/** What the sect's examiner asks of a newcomer, in words. */
	public static String testText(Data.Sect s) {
		return switch (s.test()) {
			case "combat" -> "Defeat the examiner's training puppet in the outer courtyard.";
			case "alchemy" -> "Show the examiner an alchemy level of 3, or hand over a pill you brewed.";
			default -> s.body() ? "Show the examiner a body trained to Third-Rate." : "Show the examiner a cultivation of Qi Refining.";
		};
	}

	/** Where a cultivator stands for a sect's purposes: realms on its own ladder. */
	public static int standing(Cultivator c, D d, Data.Sect s) {
		return s.body() ? c.martialRealm() : (int) Math.floor(d.tau);
	}

	/**
	 * Whether ranks are measured for this cultivator in this sect by the martial realm: in a body sect, and (2.4.59
	 * polish) for a pure martial artist in the one qi sect that takes them, the Myriad Sword Pavilion, who was otherwise
	 * held to qi realms by name and kept back about four martial realms behind a body sect's disciple.
	 */
	public static boolean byMartial(Cultivator c, Data.Sect s) { return s.body() || c != null && c.path() == Path.MARTIAL; }

	public static boolean meetsRealm(Cultivator c, D d, Data.Sect s, int rank) {
		Data.Rank R = Data.RANKS[rank];
		return byMartial(c, s) ? c.martialRealm() >= R.minM() : Math.floor(d.tau) >= R.minR();
	}

	public static String realmNeed(Data.Sect s, int rank) { return realmNeed(null, s, rank); }

	public static String realmNeed(Cultivator c, Data.Sect s, int rank) {
		Data.Rank R = Data.RANKS[rank];
		return byMartial(c, s) ? Data.MARTIAL[R.minM()].name() : Data.REALMS[R.minR()].name();
	}

	/** null if the sect would take this cultivator (before its test), else why not. */
	public static String canJoin(Cultivator c, D d, Data.Sect s) {
		if (c.sect != null) return "Leave your sect first.";
		if (!sectVisible(c, d, s)) return s.why();
		if (s.body() && !c.path().martial()) return "A body cultivation sect takes only those who walk the martial path.";
		if (!s.body() && !c.path().qi() && !s.id().equals("sword")) return "This sect cultivates Qi. A pure martial artist belongs in a body cultivation sect.";
		if (c.rep.getOrDefault(s.id(), 0.0) <= -50) return "You have made an enemy of this sect.";
		String entry = Sects.entryWhy(c, s);
		if (entry != null) return Lang.plain(entry);
		return null;
	}

	/** Go straight from your sect to its rival with a Betrayal mark: half your contribution goes with you, your old sect becomes an enemy. */
	public static String defect(Cultivator c, String id, Env env) {
		Data.Sect to = Data.sect(id), from = Data.sect(c.sect);
		String why = Sects.whyNotDefect(c, to);
		if (why != null) return Lang.plain(why);
		double keep = Math.floor(c.merit / 2);
		String old = c.sect;
		leave(c);
		c.rep.put(old, -100.0);
		why = join(c, id);
		if (why != null) return why;
		c.merit = keep;
		c.betrayals.add(old);
		c.chronicle.add(Lang.say(Lang.NS + "sig.defect.chronicle", "Life %s: abandoned %s for its rival %s, and took a Betrayal mark, at %s.", c.lives, from.name(), to.name(), hours(c)));
		if (env != null) env.msg(Lang.k(Lang.NS + "sig.defect.done", Lang.k(Lang.NS + "sect." + id), (int) keep));
		return null;
	}

	/** Join a sect (its test already passed). Core Formation, or a Peak Master in a body sect, is taken straight in as a core disciple. */
	public static String join(Cultivator c, String id) {
		D d = derive(c);
		Data.Sect s = Data.sect(id);
		if (s == null) return "No such sect.";
		String why = canJoin(c, d, s);
		if (why != null) return why;
		Sects.joined(c, id);
		c.sect = id;
		c.rank = 0;
		c.merit = 0;
		c.meritEarned = 0;
		c.tokens = 0;
		c.tokenAge = -1;
		c.leaderAge = -1;
		c.mission = null;
		if (meetsRealm(c, d, s, Data.RANK_CORE)) { c.rank = Data.RANK_CORE; c.tokens = 1; }
		if (!c.canons.contains("y_earth") && !c.canons.contains("y_heaven")) {
			String free = c.path() == Path.MARTIAL ? "y_earth" : "y_heaven";
			c.canons.add(free);
			c.canon = free;
		}
		if (!c.known.contains(id)) c.known.add(id);
		return null;
	}

	public static void leave(Cultivator c) {
		if (c.sect != null) c.rep.merge(c.sect, -10.0, Double::sum);
		Sects.leaving(c);
		c.sect = null;
		Halls.leave(c);
		c.rank = 0;
		c.merit = 0;
		c.meritEarned = 0;
		c.tokens = 0;
		c.tokenAge = -1;
		c.leaderAge = -1;
		c.mission = null;
	}

	/** Contribution: the sect's own coin, earned by missions, steps, realms, pills and masters. Nobody is promoted by it alone. */
	public static void addMerit(Cultivator c, double v) {
		if (c.sect == null) { if (v > 0) c.renown += v; return; }   // 2.4.60: a rogue's renown
		v *= Sects.meritMult(c); // an unorthodox past cools the open sects
		c.merit += v;
		c.meritEarned += v;
	}

	/** The next rank a cultivator could ask for, or -1 at the top. Leader and ancestor are not asked for. */
	public static int nextRank(Cultivator c) {
		return c.sect == null || c.rank >= Data.RANK_GRAND ? -1 : c.rank + 1;
	}

	/** null if an elder would grant the next rank now (a duel may still stand in the way), else why not. */
	public static String canPromote(Cultivator c, D d) {
		Data.Sect s = Data.sect(c.sect);
		if (s == null) return "You belong to no sect.";
		int nx = nextRank(c);
		if (nx < 0) return c.rank == Data.RANK_GRAND ? "Above a grand elder stands only the sect leader. The seat is won in the arena, or inherited." : "There is no higher rank to ask for.";
		Data.Rank R = Data.RANKS[nx];
		if (!meetsRealm(c, d, s, nx)) return R.name() + " asks for " + realmNeed(c, s, nx) + ".";
		if (c.meritEarned < R.merit()) return R.name() + " asks for " + Math.round(R.merit()) + " contribution earned (you have " + Math.round(c.meritEarned) + ").";
		return null;
	}

	/** Does the next rank also ask for a duel in the arena? (Core disciple and above.) */
	public static boolean promotionDuel(Cultivator c) { return nextRank(c) >= Data.RANK_CORE; }

	/**
	 * 2.4.16 (Daniel 2026-11-17): a grand tournament champion who belongs to a sect may be raised one rank as a mark of
	 * promise, with no trial, realm or contribution asked, but never to elder or above. Once for each championship.
	 */
	public static boolean waived(Cultivator c) {
		int nx = nextRank(c);
		return c.grandWaiver && c.sect != null && nx >= 0 && nx < Data.RANK_ELDER;
	}

	public static void promoteWaived(Cultivator c, Env env) {
		if (!waived(c)) return;
		c.grandWaiver = false;
		setRank(c, nextRank(c), env);
	}

	/** The promotion itself, once asked for and (where it applies) fought for. */
	public static String promote(Cultivator c, Env env) {
		D d = derive(c);
		String why = canPromote(c, d);
		if (why != null) return why;
		setRank(c, c.rank + 1, env);
		return null;
	}

	public static void setRank(Cultivator c, int rank, Env env) {
		int old = c.rank;
		c.rank = rank;
		if (rank == Data.RANK_CORE && old < Data.RANK_CORE) {
			// one vault token, and one more for each time over that the contribution asked for was earned, up to five
			double need = Data.RANKS[Data.RANK_CORE].merit();
			c.tokens += 1 + (int) Math.max(0, Math.min(Data.CORE_TOKENS_MAX - 1, Math.floor((c.meritEarned - need) / need)));
		}
		if (rank == Data.RANK_ELDER) c.tokenAge = c.age;
		if (rank == Data.RANK_LEADER) c.leaderAge = c.age;
		Data.Sect s = Data.sect(c.sect);
		c.chronicle.add("Life " + c.lives + ": became " + Data.RANKS[rank].name() + (s == null ? "" : " of " + s.name()) + " at " + hours(c) + ".");
		env.onRank(rank);
	}

	/** Elders' tokens every ten years, and a leader's hundred-year term. */
	static void sectClock(Cultivator c, Env env) {
		if (c.sect == null) return;
		if (c.rank == Data.RANK_ELDER) {
			if (c.tokenAge < 0) c.tokenAge = c.age;
			while (c.age - c.tokenAge >= Data.ELDER_TOKEN_YEARS) {
				c.tokenAge += Data.ELDER_TOKEN_YEARS;
				c.tokens++;
				env.msg("Ten years an elder: the sect grants you a vault token.");
			}
		}
		if (c.rank == Data.RANK_LEADER) {
			if (c.leaderAge < 0) c.leaderAge = c.age;
			if (c.age - c.leaderAge >= Data.LEADER_TERM) {
				env.msg("A hundred years you have led the sect. You hand over the seat and withdraw as an ancestor.");
				setRank(c, Data.RANK_ANCESTOR, env);
			}
		}
	}

	/** A grand elder or ancestor may exchange contribution for vault tokens. */
	public static String buyToken(Cultivator c) {
		if (c.sect == null) return "You belong to no sect.";
		if (c.rank != Data.RANK_GRAND && c.rank != Data.RANK_ANCESTOR) return "Only a grand elder or an ancestor may exchange contribution for tokens.";
		if (c.merit < Data.TOKEN_PRICE) return "A token costs " + Math.round(Data.TOKEN_PRICE) + " contribution.";
		c.merit -= Data.TOKEN_PRICE;
		c.tokens++;
		return null;
	}

	/** Offer respects at the ancestral shrine: a blessing, once a day. */
	public static String respects(Cultivator c) {
		if (c.blessCd > 0) return "The lamps are still bright from your last visit. Come back in " + (int) Math.ceil(c.blessCd / 60) + " min.";
		c.blessLeft = Data.BLESS_LEN;
		c.blessCd = Data.BLESS_CD;
		return null;
	}

	/* ---- missions ---- */

	public static double missionReward(D d, Data.MissionKind k) {
		return Math.round(k.reward() * Math.pow(1.9, Math.max(1, Math.floor(d.tau))));
	}

	public static String takeMission(Cultivator c, String kind) {
		Data.MissionKind k = Data.mission(kind);
		if (c.sect == null) return "Missions are given to the sect's own disciples.";
		if ("wind".equals(c.sect)) return Lang.plain(Lang.k(Lang.NS + "sig.roam.nohome")); // Roam: no sect tasks
		if (k == null) return "No such mission.";
		if (c.mission != null) return "Finish or give up the mission you hold first.";
		D d = derive(c);
		Cultivator.Mission m = new Cultivator.Mission();
		m.kind = kind;
		m.sect = c.sect;
		m.tier = Math.max(1, Math.min(10, c.regions));
		m.need = k.need();
		m.reward = missionReward(d, k);
		c.mission = m;
		return null;
	}

	public static void missionProgress(Cultivator c, String kind, int n) {
		if (c.mission != null && c.mission.kind.equals(kind)) c.mission.have = Math.min(c.mission.need, c.mission.have + n);
	}

	public static boolean missionDone(Cultivator c) { return c.mission != null && c.mission.have >= c.mission.need; }

	/** Hand a finished mission in at the pavilion. Returns the contribution paid, or -1. */
	public static double finishMission(Cultivator c) {
		if (!missionDone(c)) return -1;
		double r = c.mission.reward;
		if (c.sect != null && c.sect.equals(c.mission.sect)) {
			addMerit(c, r);
			c.rep.merge(c.sect, 1.0, Double::sum);
			Halls.addFavour(c, Halls.FAVOUR_MISSION);
		}
		c.mission = null;
		return r;
	}

	/* ---- the library ---- */

	public static String canBuyCanon(Cultivator c, Data.Canon C) {
		if (c.canons.contains(C.id())) return null;
		Data.Sect S = Data.sect(c.sect);
		if (S == null) return "Methods are kept in sect libraries.";
		if (!Data.canonSold(C, S)) return "Your sect's library does not hold it.";
		if (c.rank < C.rank()) return "Kept on the " + Data.RANKS[C.rank()].name().toLowerCase() + "s' floor.";
		if (c.merit < C.cost()) return "Needs " + Math.round(C.cost()) + " contribution.";
		return null;
	}

	/** 2.4.60 (†): what a town's scripture seller asks of a rogue for a general canon, in renown. */
	public static double rogueCanonPrice(Data.Canon C) { return Math.ceil(C.cost() * Data.ROGUE_CANON_PRICE); }

	/** Whether a cultivator with no sect may buy this canon in a town: a general canon, of the rank their realm would hold. */
	public static String canBuyCanonRogue(Cultivator c, D d, Data.Canon C) {
		if (c.sect != null) return Lang.plain(Lang.k(Lang.NS + "rogue.canon.disciple"));
		if (C.sect() != null) return Lang.plain(Lang.k(Lang.NS + "rogue.canon.sect"));
		if (c.canons.contains(C.id())) return Lang.plain(Lang.k(Lang.NS + "rogue.canon.have"));
		if (C.rank() > Roadside.sectlessOpens(d.tau)) return Lang.plain(Lang.k(Lang.NS + "rogue.canon.realm", Data.REALMS[Math.min(Data.TRUE_IMMORTAL, Data.RANKS[C.rank()].minR())].name()));
		if (c.renown < rogueCanonPrice(C)) return Lang.plain(Lang.k(Lang.NS + "rogue.canon.renown", Math.round(rogueCanonPrice(C)), Math.round(c.renown)));
		return null;
	}

	public static String buyCanonRogue(Cultivator c, String id) {
		Data.Canon C = Data.canon(id);
		if (C == null) return "No such canon.";
		String why = canBuyCanonRogue(c, derive(c), C);
		if (why != null) return why;
		c.renown -= rogueCanonPrice(C);
		c.canons.add(id);
		String mid = Methods.ofCanon(C.id());
		Methods.learn(c, mid);
		Methods.grants(c, Methods.get(mid), null);
		Methods.setMain(c, mid);
		return null;
	}

	public static String buyCanon(Cultivator c, String id) {
		Data.Canon C = Data.canon(id);
		String mid = Methods.ofCanon(C.id());
		if (c.canons.contains(id) || c.methods.known.containsKey(mid)) {
			if (!c.methods.known.containsKey(mid)) Methods.learn(c, mid);
			return Lang.plain(Methods.setMain(c, mid));
		}
		String why = canBuyCanon(c, C);
		if (why != null) return why;
		c.merit -= C.cost();
		c.canons.add(id);
		Methods.learn(c, mid);
		Methods.grants(c, Methods.get(mid), null);
		Methods.setMain(c, mid);
		return null;
	}

	/* ---- herbal bath ---- */

	/** Steep a herb in the bath: more soaking time. A stronger herb sets the strength; a weaker one only adds a little time. */
	public static String chargeBath(Cultivator c, boolean rare, int tier) {
		if (!c.path().martial()) return "Only a body that trains the martial path can use a herbal bath.";
		if (c.bathLeft >= Data.BATH_MAX) return "The bath is as strong as it can be.";
		D d = derive(c);
		double mult = Data.bathMult(rare, potency(c, d, tier));
		double add = rare ? Data.BATH_RARE : Data.BATH_COMMON;
		if (mult >= c.bathMult - 1e-9 || c.bathLeft <= 0) c.bathMult = mult; else add *= (mult - 1) / Math.max(1e-9, c.bathMult - 1);
		c.bathLeft = Math.min(Data.BATH_MAX, c.bathLeft + add);
		return null;
	}

	/* ===================================================================== alchemy */

	public static double brewChance(Cultivator c, D d, Recipe R) {
		return Math.max(0.2, Math.min(0.98, R.base() + 0.03 * (c.alchLvl - 3 * (R.tier() - 1)) + d.alch + 0.002 * c.attr(Attr.LUK)));
	}

	/** Chance of each grade (Low, Mid, High, Peak) on a successful brew. */
	public static double[] gradeOdds(Cultivator c, D d, Recipe R) {
		double s = 0.02 * (c.alchLvl - 3 * (R.tier() - 1)) + 0.001 * c.attr(Attr.LUK) + d.alchq;
		double peak = Math.max(0.01, Math.min(0.35, 0.03 + 0.5 * s));
		double high = Math.max(0.05, Math.min(0.45, 0.15 + s));
		double low = Math.max(0.02, Math.min(0.5, 0.25 - s));
		double mid = Math.max(0, 1 - peak - high - low);
		return new double[]{low, mid, high, peak};
	}

	public static double brewTime(Cultivator c, D d, Recipe R) {
		double speed = R.kind() == PillKind.MARTIAL ? d.mBrewSpeed : d.brewSpeed;
		return R.time() / speed;
	}

	public static boolean recipeOpen(Cultivator c, Recipe R) { return R.tier() <= c.regions; }

	/** Puts a brew in the furnace (the Minecraft layer has already taken the herbs). */
	public static String startBrew(Cultivator c, Recipe R) {
		D d = derive(c);
		if (c.furnace.size() >= d.furnaceSlots) return "The furnace is full.";
		c.furnace.add(new Cultivator.Brew(R.id(), brewTime(c, d, R)));
		return null;
	}

	static void brew(Cultivator c, D d, double dt, Env env) {
		if (c.furnace.isEmpty()) return;
		Cultivator.Brew b = c.furnace.get(0);
		b.left -= dt;
		if (b.left <= 0) finishBrew(c, d, env);
	}

	static void brewOffline(Cultivator c, D d, double dt, Env env) {
		if (c.furnace.isEmpty()) return;
		c.furnace.get(0).left -= dt * OFFLINE;
		if (c.furnace.get(0).left <= 0) finishBrew(c, d, env);
	}

	static void finishBrew(Cultivator c, D d, Env env) {
		Cultivator.Brew b = c.furnace.remove(0);
		Recipe R = Data.RECIPES.get(b.recipe);
		if (R == null) return;
		c.alchXp += 10 * Math.pow(1.35, R.tier() - 1) * (1 + 0.02 * c.attr(Attr.COM));
		while (c.alchXp >= alchNeed(c.alchLvl)) { c.alchXp -= alchNeed(c.alchLvl); c.alchLvl++; env.msg("Alchemy level " + c.alchLvl + "."); }
		if (env.rng().nextDouble() < brewChance(c, d, R)) {
			double[] odds = gradeOdds(c, d, R);
			double x = env.rng().nextDouble();
			int g = 0;
			while (g < 3 && x >= odds[g]) { x -= odds[g]; g++; }
			g = Sects.pillFire(c, g); // Pill Fire: every 5th brew one grade finer
			if (R.kind() == PillKind.BLOOD_ESSENCE && g < Data.BLOOD_MIN_GRADE) {
				env.msg(Lang.dk(Lang.NS + "alch.blood.thin", "The Blood Essence comes out %s grade, too thin to hold, and seeps away. It holds only at High grade or finer.", Data.GRADES[g].name()));
				return;
			}
			c.brewed++;
			addMerit(c, 2 * Math.pow(1.9, R.tier()));
			missionProgress(c, "pills", 1);
			env.pillDone(R, g);
		} else env.brewFailed(R);
	}

	public static double alchNeed(int lvl) { return 20 * Math.pow(1.35, lvl - 1); }

	/* ===================================================================== pills */

	/** A pill's strength against your standing: half for every realm you have outgrown it. */
	public static double potency(Cultivator c, D d, int tier) {
		int now = Math.max(1, (int) Math.floor(d.tau));
		return Math.pow(0.5, Math.max(0, now - tier));
	}

	/** Use a pill. Returns a message for the player, or null if it was refused (reason in out[0]). */
	public static String usePill(Cultivator c, PillKind kind, int tier, int grade, Attr attr, String[] why) {
		D d = derive(c);
		double gm = Data.GRADES[Math.max(0, Math.min(3, grade))].m();
		double pot = potency(c, d, tier);
		switch (kind) {
			case QI -> {
				double mult = 1 + Data.pillQi(tier) * gm * pot;
				if (c.qiPillLeft > 0 && Math.abs(mult - c.qiPillMult) > 1e-6) {
					// keep the stronger effect, carry the time over
					c.qiPillMult = Math.max(mult, c.qiPillMult);
				} else c.qiPillMult = mult;
				c.qiPillLeft = Math.min(Data.PILL_STACK, c.qiPillLeft + Data.PILL_DUR);
				return String.format("Cultivation x%.2f, %d minutes left.", c.qiPillMult, (int) (c.qiPillLeft / 60));
			}
			case ENLIGHTENMENT -> {
				if (!d.lawsOpen) { why[0] = "Your soul cannot perceive the Laws yet."; return null; }
				c.enlPillMult = Math.max(c.enlPillLeft > 0 ? c.enlPillMult : 1, 1 + Data.pillEnl(tier) * gm * pot);
				c.enlPillLeft = Math.min(Data.PILL_STACK, c.enlPillLeft + Data.PILL_DUR);
				return String.format("Insight x%.2f, %d minutes left.", c.enlPillMult, (int) (c.enlPillLeft / 60));
			}
			case WARD -> {
				if (c.wards.size() >= 2) { why[0] = "You already hold two wards."; return null; }
				c.wards.add(Data.pillWard(tier) * gm);
				return String.format("A ward of +%d%% resistance waits for your next tribulation or duel.", Math.round(Data.pillWard(tier) * gm * 100));
			}
			case ESSENCE -> {
				if (!c.path().martial()) { why[0] = "Only the martial path can use martial essence."; return null; }
				double xp = killXp(c, d, 20) * 30 * gm * pot;
				c.mxp = Math.min(mNeed(c) * (1 + Data.FOUND_CAP), c.mxp + xp);
				return "Martial essence floods your meridians.";
			}
			case LONGEVITY -> {
				String key = String.valueOf(tier);
				int n = c.lifePillCount.getOrDefault(key, 0);
				if (n >= Data.LIFE_PILL_MAX) { why[0] = "Your body takes no more Longevity Pills of this tier."; return null; }
				c.lifePillCount.put(key, n + 1);
				double yrs = Data.pillLife(tier) * gm * ("cauldron".equals(c.sect) ? 1.5 : 1);
				c.lifePills += yrs;
				return String.format("+%d years of lifespan.", Math.round(yrs));
			}
			case HARMONY -> {
				double step = Data.HARMONY_STEP * gm;
				c.taiji = c.taiji > 0 ? Math.max(0, c.taiji - step) : Math.min(0, c.taiji + step);
				return String.format("Yin and yang settle: Taiji balance %+d (%s).", Math.round(c.taiji), Data.TAIJI_BANDS[Data.taijiBand(c.taiji)].name());
			}
			case ATTRIBUTE -> {
				if (attr == null) { why[0] = "Unknown pill."; return null; }
				String key = attr.name().toLowerCase() + "_" + tier;
				int n = c.attrPills.getOrDefault(key, 0);
				if (n >= Data.ATTR_PILL_MAX) { why[0] = "Your body takes no more of these at this tier."; return null; }
				c.attrPills.put(key, n + 1);
				int pts = Math.max(1, (int) Math.round(Data.pillAttr(tier) * gm));
				c.attrs[attr.ordinal()] += pts;
				return "+" + pts + " " + attr.label + ".";
			}
			default -> { why[0] = "This pill is used by itself when the time comes."; return null; }
		}
	}

	/* ===================================================================== creation and rebirth */

	public static List<String> rollRoot(Random rng) {
		double x = rng.nextDouble();
		int n = x < 0.06 ? 1 : x < 0.24 ? 2 : x < 0.60 ? 3 : x < 0.85 ? 4 : 5;
		List<Element> all = new ArrayList<>(List.of(Element.values()));
		Collections.shuffle(all, rng);
		List<String> out = new ArrayList<>();
		for (int i = 0; i < n; i++) out.add(all.get(i).name());
		return out;
	}

	/** null if this path suits the body, else why not. */
	public static String pathFits(Cultivator c, Path path) {
		Physiques.Phys p = Physiques.get(c.phys);
		if (p == null || c.physDormant || Physiques.allows(p, path)) return null;
		return Lang.dk(Lang.NS + "why.path.body", "Your %s allows only the %s.", Lang.k(p.key()), Lang.k(Lang.NS + "path.only." + p.path()));
	}

	/** Once a second: the body keeps its bounds, the Heavenly Dao walks the balance home, a sleeping body may wake. */
	static void bodyTick(Cultivator c, D d, double dt, Env env) {
		if (c.phys == null) return;
		Physiques.bound(c);
		if (d.rules.contains("daodrift") && Math.abs(c.taiji) > 0) {
			double step = Math.min(Math.abs(c.taiji), dt / 60.0);
			c.taiji -= Math.signum(c.taiji) * step;
		}
		if (c.physDormant && (c.path().qi() && c.r >= 2 || c.path().martial() && c.martialRealm() >= 2)) {
			Physiques.awaken(c);
			Physiques.Phys p = Physiques.get(c.phys);
			if (p != null) env.msg(Lang.say(Lang.NS + "physique.awake", "Your blood wakes: you were born with the %s.", p.name()));
		}
	}

	public static void create(Cultivator c, Path path, String name) {
		c.path = path.name();
		c.name = name;
		c.created = true;
		startV6(c, null);
		c.chronicle.add("Life " + c.lives + ": " + (name.isEmpty() ? "a mortal" : name) + " set out on the " + path.label + " path with a " + Data.rootGrade(c.root.size()) + " (" + rootText(c) + ").");
	}

	public static String rootText(Cultivator c) {
		StringBuilder sb = new StringBuilder();
		for (Element e : c.rootEls()) { if (sb.length() > 0) sb.append(", "); sb.append(e.label); }
		return sb.toString();
	}

	/** A new life: karma carries over, everything else begins again. */
	public static Cultivator rebirth(Cultivator old, Random rng) {
		Cultivator n = new Cultivator();
		n.lives = old.lives + 1;
		n.bestRealm = Math.max(old.bestRealm, old.r);
		n.bestMartial = Math.max(old.bestMartial, old.martialRealm());
		n.chronicle = new ArrayList<>(old.chronicle);
		n.alchLvl = Math.max(1, old.alchLvl / 2);
		n.name = old.name;
		n.root = rollRoot(rng);
		Entry.begin(n);   // 2.4.54: a new life is measured again
		n.lastSeen = old.lastSeen;
		n.known = new ArrayList<>(old.known);
		n.codex = new java.util.LinkedHashMap<>(old.codex == null ? java.util.Map.of() : old.codex);   // 2.5.0.0: what you have learnt of the world stays, and so do your notes
		n.notes = new java.util.LinkedHashMap<>(old.notes == null ? java.util.Map.of() : old.notes);
		n.met = old.met == null ? null : new java.util.LinkedHashMap<>(old.met);   // 2.5.1.7: who you have met stays; null stays null (D-G3)
		Physiques.rollAtCreation(n, rng);
		return n;
	}

	/* ===================================================================== v6: methods and abilities */

	/** Reserve regained per second (share of the maximum), doubled while meditating. */
	public static final double RESERVE_REGEN = 0.06;

	/** Ability slots: 4 at the start, 5 at Core Formation, 6 at Nascent Soul (or their martial equals). */
	public static int abilitySlots(double tau) { return tau >= 4 ? 6 : tau >= 3 ? 5 : 4; }

	/** A new cultivator's methods and first abilities: the starter method as main, the Plain Breathing Method as a supporting art. */
	public static void startV6(Cultivator c, Env env) {
		String st = Methods.starter(c);
		Methods.learn(c, st);
		Methods.learn(c, "c0");
		if (c.methods.main == null) Methods.setMain(c, st);
		if (c.methods.aux.isEmpty() && !st.equals("c0")) c.methods.aux.add("c0");
		learnAbility(c, "palm", env);
		if (c.root.contains(Element.FIRE.name())) learnAbility(c, "abil_overheat", env);
	}

	/** null if this ability can be learned now, else why not. */
	public static String whyNotAbility(Cultivator c, Abilities.Ability a) {
		if (a == null) return Lang.dk(Lang.NS + "why.ability.unknown", "No such ability.");
		if (c.abil.known.contains(a.id())) return Lang.dk(Lang.NS + "why.ability.known", "You already know it.");
		if (a.taiji() && Data.taijiBand(c.taiji) != 2) return Lang.dk(Lang.NS + "why.ability.taiji", "Only the Taiji state can learn a Taiji ability.");
		return null;
	}

	/** Learn an ability (mastery 1) and put it in the first free slot. Returns false if it could not be learned now. */
	public static boolean learnAbility(Cultivator c, String id, Env env) {
		Abilities.Ability a = Abilities.get(id);
		if (whyNotAbility(c, a) != null) return false;
		c.abil.known.add(id);
		c.abil.mastery.put(id, 1);
		int n = abilitySlots(derive(c).tau);
		while (c.abil.slots.size() < Abilities.MAX_SLOTS) c.abil.slots.add(null);
		for (int i = 0; i < n; i++) if (c.abil.slots.get(i) == null) { c.abil.slots.set(i, id); break; }
		if (env != null) env.onAbility(a);
		return true;
	}

	/** Put a known ability in a slot (0 to 5), or clear it with a null id. */
	public static String slotAbility(Cultivator c, D d, int slot, String id) {
		if (slot < 0 || slot >= d.abilSlots) return Lang.dk(Lang.NS + "why.ability.slot", "That slot is not open yet.");
		while (c.abil.slots.size() < Abilities.MAX_SLOTS) c.abil.slots.add(null);
		if (id == null || id.isEmpty()) { c.abil.slots.set(slot, null); return null; }
		if (!c.abil.known.contains(id)) return Lang.dk(Lang.NS + "why.ability.notknown", "You do not know that ability.");
		for (int i = 0; i < c.abil.slots.size(); i++) if (id.equals(c.abil.slots.get(i))) c.abil.slots.set(i, null);
		c.abil.slots.set(slot, id);
		return null;
	}

	/** A cast was made: mastery rises with use, and a polar ability nudges the balance one point toward its pole per level. */
	public static void castUsed(Cultivator c, String id, Env env) {
		Abilities.Ability a = Abilities.get(id);
		if (a == null) return;
		c.abil.casts++;
		int lvl = c.abil.mastery.getOrDefault(id, 1);
		if (lvl >= Abilities.MAX_MASTERY) return;
		int u = c.abil.uses.merge(id, 1, Integer::sum);
		if (u >= Abilities.usesFor(lvl)) {
			c.abil.uses.put(id, 0);
			c.abil.mastery.put(id, lvl + 1);
			c.taiji = Math.max(-100, Math.min(100, c.taiji + a.pol().sign));
			if (env != null) env.onMastery(a, lvl + 1);
		}
	}

	/** The cultivator's own timed effects run down. */
	static void tickOwn(Cultivator c, double dt) {
		if (c.status.isEmpty()) return;
		c.status.replaceAll((k, v) -> v - dt);
		c.status.values().removeIf(v -> v <= 0);
	}

	/** Blood Essence Pill: damage doubled for 60 seconds (2.4.6) at a cost of 5 years of lifespan (D7). */
	public static final double BLOOD_ESSENCE_SEC = 60, BLOOD_ESSENCE_YEARS = 5;
	public static String bloodEssence(Cultivator c) {
		c.age += BLOOD_ESSENCE_YEARS;
		c.status.put("blood_essence", BLOOD_ESSENCE_SEC);
		return null;
	}

	/** Sect talisman (burst consumable): damage x(1.25 + 0.15 per rarity) for 30 seconds; a sect-bound talisman serves only that sect. */
	public static final double TALISMAN_SEC = 30, TALISMAN_BASE = 1.25, TALISMAN_STEP = 0.15;
	public static double talismanMult(int rarity) { return TALISMAN_BASE + TALISMAN_STEP * Math.max(0, Math.min(4, rarity)); }
	public static String talisman(Cultivator c, int rarity, String sect) {
		if (derive(c).rules.contains("notalisman")) return Lang.dk(Lang.NS + "why.talisman.body", "Your body refuses talismans.");
		if (sect != null && !sect.equals(c.sect)) return Lang.dk(Lang.NS + "why.talisman.sect", "This talisman answers only to disciples of %s.", Lang.k(Lang.NS + "sect." + sect));
		c.status.keySet().removeIf(k -> k.startsWith("talisman_"));
		c.status.put("talisman_" + Math.max(0, Math.min(4, rarity)), TALISMAN_SEC);
		return null;
	}
	/** The burst a cultivator holds now: Blood Essence doubles damage; a talisman adds its own (the larger counts). */
	public static double burst(Cultivator c) {
		double m = c.status.containsKey("blood_essence") ? 2 : 1;
		for (String k : c.status.keySet()) if (k.startsWith("talisman_")) {
			try { m = Math.max(m, talismanMult(Integer.parseInt(k.substring(9)))); } catch (NumberFormatException e) { /* an old key */ }
		}
		return m;
	}

	/** Refine the spirit root at Five Energies Converging at the Origin: remove one element. */
	public static String refineRoot(Cultivator c, String el) {
		if (!c.path().martial() || c.martialRealm() < 6) return "Reach Five Energies Converging at the Origin on the martial path first.";
		if (c.root.size() <= 1) return "Your root is already pure.";
		if (c.attrPills.getOrDefault("refined", 0) > 0) return "You have already refined your root in this life.";
		Element e = Element.byName(el);
		if (e == null || !c.root.contains(e.name())) return "Your root holds no such element.";
		c.root.remove(e.name());
		c.attrPills.put("refined", 1);
		return null;
	}
}
