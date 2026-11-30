package com.myriadthunder.core;

import com.myriadthunder.core.Data.Attr;
import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Data.Path;
import com.myriadthunder.core.Data.PillKind;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * The balance bot: a typical engaged player who plays three one-hour sessions a day, run on every path.
 * gradlew calibrate   rewrites src/main/resources/myriadthunder_tune.json until the pacing targets hold
 * gradlew pacing      reports hours to the first gate and to the end on every path and root size
 *
 * Pacing targets (fixed unless Daniel changes them): about 1 hour of active play to the first major gate
 * (Qi Building, or Second-Rate on the martial path) and 38 to 46 hours to the end on every path.
 */
public final class BalanceBot {
	static final double DT = 5;
	static final double SESSION = 3600;
	static final double[] GAPS = {4 * 3600, 4 * 3600, 13 * 3600};
	static final double KILLS_PER_MIN_CULT = 1.0, KILLS_PER_MIN_DUAL = 1.2, KILLS_PER_MIN_MARTIAL = 2.0;
	static final double[] GUARD_ODDS = {0.35, 0.45, 0.20};
	/** First-try win odds the bot assumes for a Heart-Demon Duel (framework phase 4 gate: 85 to 95%). */
	static final double DUEL_WIN = 0.88;
	/** Tribulation calibration aims tribK at this first-try pass rate (framework phase 4 gate: 85 to 95%). */
	static final double TRIB_PASS = 0.90;
	/**
	 * 2.4.22: what the wider veins add to every place over the narrow veins before them, as FieldSample measures it (0.324 against
	 * 0.010 over 200 seeds). Coretest holds this number to the measurement, so a change to the veins cannot slip past the bot.
	 */
	public static final double VEIN_ADD = 0.324, VEIN_ADD_BEFORE = 0.010, VEIN_RISE = VEIN_ADD - VEIN_ADD_BEFORE;

	/**
	 * Where the typical player spends their time. Out in the world the land adds a little. Once in a sect they sit
	 * down to meditate on a reed mat in its meditation field, partway out from the heart of its High vein; a martial
	 * artist trains on the sect's tempering ground and soaks in a herbal bath some of that time.
	 */
	/**
	 * 2.4.24: what the court floors and their rise towards the heart add where a member sits, as the network audit measures it
	 * (MT_AUDIT=1, "[audit] network" lines: the mean rise of the outer, inner and core courts over the sects measured, 0.16,
	 * 0.58 and 1.00) (†). Calibrate holds the hours.
	 */
	public static final double COURT_ADD = 0.58;
	static final double ROAM_FIELD = 1.1 + VEIN_RISE, SIT_FIELD = (1.6 + VEIN_RISE + COURT_ADD) * Data.MAT_MULT[0], GROUND_FIELD = 1.6, BATH_SHARE = 0.4;
	/** Share of the time spent in the air once flight opens, and how often a promotion duel is won. */
	static final double FLY_SHARE = 0.04, RANK_DUEL_WIN = 0.75;
	/** 2.4.35: the odds of the other promotion trials (pagoda run, lightning, the leader's test); a failure waits three days. */
	static final double TRIAL_PAGODA_WIN = 0.9, TRIAL_STORM_WIN = 0.85, TRIAL_LEADER_WIN = 0.65;

	/**
	 * Who the typical player is: the path, the sect they join, and (from wave 2) the rarity of their physique. A policy
	 * per path, per physique rarity and per sect lets the gates compare like with like (brief O0).
	 */
	public record Policy(Path path, String sect, String rarity, String phys, String label) {
		/** The typical player: Ordinary Body, the common one (60% of rolls). */
		static Policy of(Path p) { return new Policy(p, p == Path.MARTIAL ? "ironmountain" : "thunder", "common", null, p.label); }
		Policy withSect(String id) { return new Policy(path, id, rarity, phys, path.label + ", " + Data.sect(id).name()); }
		/** A body of this rarity the path allows, drawn per run. */
		Policy withRarity(String r) { return new Policy(path, sect, r, null, path.label + ", " + r + " physique"); }
		Policy withPhys(String id) { return new Policy(path, sect, Physiques.get(id).rarity().id(), id, path.label + ", " + Physiques.get(id).name()); }
	}

	/**
	 * A player whose body refuses half the methods (Nine Yang, Nine Yin) joins a sect whose library it can read: the
	 * open sect of its kind with the fewest refused canons, the policy's own on a tie.
	 */
	static String fitSect(Cultivator c, Policy pol) {
		String best = pol.sect(); int bestN = refused(c, Data.sect(best));
		if (bestN == 0) return best;
		for (Data.Sect S : Data.SECTS) {
			if (S.hidden() || S.needR() > 0 || S.needM() > 0 || S.needAlch() > 0 || S.body() != Data.sect(pol.sect()).body()) continue;
			int n = refused(c, S);
			if (n < bestN) { bestN = n; best = S.id(); }
		}
		return best;
	}

	static int refused(Cultivator c, Data.Sect S) {
		int n = 0;
		for (Data.Canon C : Data.CANONS) {
			if (!Data.canonSold(C, S)) continue;
			Methods.Method m = Methods.get(Methods.ofCanon(C.id()));
			if (m != null && Physiques.refuses(c, m.pol()) != null) n++;
		}
		return n;
	}

	/** Give a bot its body by policy: awake, purity 1. */
	static void body(Cultivator c, Policy pol, Random rng) {
		Physiques.Phys p = pol.phys() == null ? null : Physiques.get(pol.phys());
		if (p == null) {
			List<Physiques.Phys> pool = new ArrayList<>();
			for (Physiques.Phys q : Physiques.ALL.values()) if (q.rarity().id().equals(pol.rarity()) && Physiques.allows(q, pol.path())) pool.add(q);
			p = pool.isEmpty() ? Physiques.get("ordinary") : pool.get(rng.nextInt(pool.size()));
		}
		c.phys = p.id(); c.physDormant = false; c.physPurity = 0;
		Physiques.bound(c);
	}

	/** What one run measured. */
	static final class Run {
		Path path; int rootN; long seed; Policy policy;
		/** The cultivator at the Peak of each cultivation realm (index: realm), for the jumpcheck arena. */
		Cultivator[] peaks = new Cultivator[Data.TRUE_IMMORTAL + 1];
		double gateH = -1, endH = -1;
		double[] stepActive = new double[Data.K_END], stepGain = new double[Data.K_END], stepOff = new double[Data.K_END];
		double[] stageActive = new double[Data.M_STAGE_N], stageGain = new double[Data.M_STAGE_N], stageOff = new double[Data.M_STAGE_N];
		double[] stepStartH = new double[Data.K_END + 1];
		double[] stageStartH = new double[Data.M_STAGE_N + 1];
		List<double[]> tribs = new ArrayList<>();
		int tribTries, tribWins, oldAge, duels, duelWins;
		double finalAge, finalLife;
		String stuck;
		double[] masterStepJ = new double[11];
	}

	public static void main(String[] args) throws IOException {
		Locale.setDefault(Locale.UK);
		String mode = args.length > 0 ? args[0] : "pacing";
		Data.init();
		if (mode.equals("calibrate")) {
			String out = args.length > 1 ? args[1] : "src/main/resources/myriadthunder_tune.json";
			calibrate(out);
		}
		if (mode.equals("sects")) { sectReport(); return; }
		if (mode.equals("phys")) { physReport(); return; }
		if (mode.equals("rogue")) { rogueReport(); return; }
		if (mode.equals("peaceful")) { peacefulReport(); return; }
		List<Run> dual = report();
		Arena.report(dual);
	}

	/* ------------------------------------------------------------------ calibration */

	/** Passes of the calibration, and how hard each pass steers the end of a ladder towards END_H. */
	static final int ITERS = 34;
	static final double LATE_GAIN = 0.4;

	static void calibrate(String out) throws IOException {
		Tune t = Tune.defaults();
		Tune.set(t);
		double early = 0.26, late = 1.0, mEarly = 1.0, mLate = 1.0;
		for (int it = 0; it < ITERS; it++) {
			fillTargets(t, early, late, mEarly, mLate);
			List<Run> dual = runs(Policy.of(Path.DUAL), 7000 + it);
			List<Run> mart = runs(Policy.of(Path.MARTIAL), 9000 + it);
			// 2.4.12: the Cultivator path now runs 7 to 8 h behind the Dual path, so the end is steered on the mean of the two
			List<Run> cult = it >= 3 ? runs(Policy.of(Path.CULTIVATOR), 8000 + it) : List.of();
			// 1. needs: each step's target time at the average gain per active second (damped)
			// time away is folded in per realm, so a step that happens to span a night does not skew its own need
			for (int r = 0; r < Data.TRUE_IMMORTAL; r++) {
				double on = 0, off = 0;
				for (int k = Data.STEP_K[r]; k < Data.STEP_K[r] + Data.REALMS[r].n(); k++) for (Run x : dual) { on += x.stepGain[k]; off += x.stepOff[k]; }
				double share = on > 0 ? off / on : 0;
				for (int k = Data.STEP_K[r]; k < Data.STEP_K[r] + Data.REALMS[r].n(); k++) {
					double g = 0, a = 0;
					for (Run x : dual) { g += x.stepGain[k]; a += x.stepActive[k]; }
					if (a > 0 && g > 0) t.qiNeed[k] = round3(t.qiNeed[k] * Math.pow(t.qiTarget[k] * g / a * (1 + share) / t.qiNeed[k], 0.8));
				}
			}
			for (int m = 0; m <= Data.M_MAX; m++) {
				double on = 0, off = 0;
				for (int s = 3 * m; s < 3 * m + 3; s++) for (Run x : mart) { on += x.stageGain[s]; off += x.stageOff[s]; }
				double share = on > 0 ? off / on : 0;
				for (int s = 3 * m; s < 3 * m + 3; s++) {
					double g = 0, a = 0;
					for (Run x : mart) { g += x.stageGain[s]; a += x.stageActive[s]; }
					if (a > 0 && g > 0) t.mNeed[s] = round3(t.mNeed[s] * Math.pow(t.mTarget[s] * g / a * (1 + share) / t.mNeed[s], 0.8));
				}
			}
			// 2. martial power: each stage stands where a typical cultivator stands at the same hour
			double[] stepH = avgStart(dual, true, Data.K_END + 1);
			double[] stageH = avgStart(mart, false, Data.M_STAGE_N + 1);
			for (int s = 0; s < Data.M_STAGE_N; s++) if (stageH[s] >= 0) t.mTau[s] = Math.max(0, Math.min(10.95, tauAtHour(stepH, stageH[s])));
			t.mTau[Data.M_STAGE_N] = 11;
			for (int s = 1; s < Data.M_STAGE_N; s++) t.mTau[s] = Math.max(t.mTau[s], t.mTau[s - 1] + 0.005);
			// 3. tribulations: about 70% for a typical prepared player
			List<double[]> samples = new ArrayList<>();
			for (Run r : dual) samples.addAll(r.tribs);
			if (!samples.isEmpty()) t.tribK = solveTrib(samples, t.tribK);
			// 4. scale the two halves of each ladder so the gates land on the hour
			double gate = mean(dual, true), end = cult.isEmpty() ? mean(dual, false) : (mean(dual, false) + mean(cult, false)) / 2, mGate = mean(mart, true), mEnd = mean(mart, false);
			int fin = 0, mfin = 0;
			for (Run r : dual) if (r.endH > 0) fin++;
			for (Run r : mart) if (r.endH > 0) mfin++;
			if (!cult.isEmpty()) System.out.printf("         cultivator: end %.2f h%n", mean(cult, false));
			System.out.printf("iter %2d  dual: gate %.2f h, end %.2f h (%d/%d) | martial: gate %.2f h, end %.2f h (%d/%d) | tribK %.3f%n", it, gate, end, fin, dual.size(), mGate, mEnd, mfin, mart.size(), t.tribK);
			for (Run r : dual) if (r.stuck != null) { System.out.println("   stuck dual: " + r.stuck); break; }
			for (Run r : mart) if (r.stuck != null) { System.out.println("   stuck martial: " + r.stuck); break; }
			if (it >= 3) {
				// END_H: the mean of the Dual and Cultivator ends (the Dual path runs ahead), so both stay in 38 to 46
				if (gate > 0) early *= Math.pow(1.0 / gate, 0.7);
				// 2.4.12: with cultivation by hand only, the end swings more from one pass to the next: steer it more gently
				if (end > 0) late *= Math.pow((END_H - gate) / Math.max(1, end - gate), LATE_GAIN);
				if (mGate > 0) mEarly *= Math.pow(1.0 / mGate, 0.7);
				if (mEnd > 0) mLate *= Math.pow((END_H - mGate) / Math.max(1, mEnd - mGate), LATE_GAIN);
			}
		}
		t.calibrated = "balance bot, " + java.time.LocalDate.now();
		Files.writeString(Paths.get(out), Tune.gson().toJson(t), StandardCharsets.UTF_8);
		System.out.println("wrote " + out);
	}

	/** The hour calibration aims the end of the Dual and Martial ladders at. */
	/** How often the bot eats when it visits its sect's halls (players will forget some meals). */
	static final double MEAL_SHARE = 0.75;
	/** 2.4.45: the bot buys a finer meal only while it holds this many times its price. */
	static final double FINE_SPARE = 20;
	static final double END_H = 42.0;

	static void fillTargets(Tune t, double early, double late, double mEarly, double mLate) {
		t.qiTarget = new double[Data.K_END];
		for (int k = 0; k < Data.K_END; k++) t.qiTarget[k] = Tune.Shape.qiTarget(Data.STEP_R[k], Data.STEP_J[k], early, late);
		t.mTarget = new double[Data.M_STAGE_N];
		for (int s = 0; s < Data.M_STAGE_N; s++) t.mTarget[s] = Tune.Shape.mTarget(s, mEarly, mLate);
	}

	/** Average hour at which each step (or stage) began, over the runs that reached it; -1 if none did. */
	static double[] avgStart(List<Run> runs, boolean steps, int n) {
		double[] out = new double[n];
		for (int i = 0; i < n; i++) {
			double s = 0; int c = 0;
			for (Run r : runs) { double v = steps ? r.stepStartH[i] : r.stageStartH[i]; if (v >= 0) { s += v; c++; } }
			out[i] = c > 0 ? s / c : -1;
		}
		for (int i = 1; i < n; i++) if (out[i] < 0) out[i] = -1;
		return out;
	}

	static double tauAtHour(double[] stepH, double h) {
		for (int k = 0; k < Data.K_END; k++) {
			if (stepH[k + 1] < 0) return Data.tauOf(Data.STEP_R[k], Data.STEP_J[k]);
			if (h < stepH[k + 1]) {
				double f = (h - stepH[k]) / Math.max(1e-9, stepH[k + 1] - stepH[k]);
				int r = Data.STEP_R[k], j = Data.STEP_J[k];
				return r + (j + Math.max(0, Math.min(1, f))) / Data.REALMS[r].n();
			}
		}
		return 11;
	}

	static double solveTrib(List<double[]> samples, double guess) {
		double lo = 0.01, hi = 5;
		for (int i = 0; i < 40; i++) {
			double mid = Math.sqrt(lo * hi);
			if (passRate(samples, mid, 12345) > TRIB_PASS) lo = mid; else hi = mid;
		}
		return Math.sqrt(lo * hi);
	}

	/** sample: {vitality, n, resistFactor, base(per tribK) ...shape} */
	static double passRate(List<double[]> samples, double k, long seed) {
		Random rng = new Random(seed);
		int ok = 0, all = 0;
		for (double[] s : samples) for (int rep = 0; rep < 40; rep++) {
			double vit = s[0], hp = vit;
			int n = (int) s[1];
			for (int i = 0; i < n && hp > 0; i++) {
				int g = guard(rng);
				hp -= k * s[3 + i] * Rules.GUARD[g] * s[2] * (0.85 + 0.3 * rng.nextDouble());
			}
			all++;
			if (hp > 0) ok++;
		}
		return (double) ok / all;
	}

	static int guard(Random rng) {
		double x = rng.nextDouble();
		return x < GUARD_ODDS[0] ? 0 : x < GUARD_ODDS[0] + GUARD_ODDS[1] ? 1 : 2;
	}

	static double mean(List<Run> runs, boolean gate) {
		double s = 0; int n = 0;
		for (Run r : runs) { double v = gate ? r.gateH : r.endH; if (v > 0) { s += v; n++; } else if (!gate) { s += 120; n++; } }
		return n == 0 ? -1 : s / n;
	}

	static double round3(double x) {
		if (x < 100) return Math.max(1, Math.round(x));
		double p = Math.pow(10, Math.floor(Math.log10(x)) - 2);
		return Math.round(x / p) * p;
	}

	/* ------------------------------------------------------------------ reporting */

	static List<Run> report() {
		System.out.println();
		System.out.println("Myriad Thunder balance bot: " + Tune.get().calibrated);
		System.out.println("Typical engaged player, three one-hour sessions a day, time away at 25% for up to 12 hours.");
		List<Run> dualRuns = null;
		for (Path p : Path.values()) {
			List<Run> rs = runs(Policy.of(p), 424242);
			if (p == Path.DUAL) dualRuns = rs;
			System.out.printf("%n%s path%n", p.label);
			System.out.println("  root  seed   first gate   end      trib pass  duels won  age/lifespan at end");
			double gs = 0, es = 0, mn = 1e9, mx = 0; int n = 0;
			int tribT = 0, tribW = 0;
			for (Run r : rs) {
				System.out.printf("   %d   %5d   %6.2f h    %6.2f h  %3d/%-3d    %3d/%-3d    %.0f/%s%n", r.rootN, r.seed, r.gateH, r.endH, r.tribWins, r.tribTries, r.duelWins, r.duels,
					r.finalAge, Double.isInfinite(r.finalLife) ? "ascended" : String.format("%.0f", r.finalLife));
				if (r.endH > 0) { gs += r.gateH; es += r.endH; mn = Math.min(mn, r.endH); mx = Math.max(mx, r.endH); n++; }
				tribT += r.tribTries; tribW += r.tribWins;
				if (r.oldAge > 0) System.out.println("      ! died of old age " + r.oldAge + " time(s)");
			}
			System.out.printf("  mean first gate %.2f h, mean end %.1f h (%.1f to %.1f)%s%n", gs / Math.max(1, n), es / Math.max(1, n), mn, mx,
				tribT > 0 ? String.format(", tribulations passed %.0f%%", 100.0 * tribW / tribT) : "");
		}
		System.out.println();
		System.out.println("Days to the end on the Dual path, three-element root:");
		for (double perDay : new double[]{1.5, 2, 3, 4}) {
			Run r = runOne(Policy.of(Path.DUAL), 3, 4242, perDay);
			System.out.printf("  %.1f h a day: about %.0f days (%.1f h of play)%n", perDay, r.finalAge >= 0 ? daysOf(r, perDay) : -1, r.endH);
		}
		return dualRuns;
	}

	/** 2.4.59 polish: a rogue cultivator, who never joins a sect (the bot otherwise joins at about minute 10). */
	static volatile boolean ROGUE = false;
	/** 2.4.61 polish (gradlew peacefulcheck): no hostile creatures, so only the beasts a player comes upon are killed, at this share of the usual rate. */
	static volatile double PEACE = 1;

	static void peacefulReport() {
		System.out.println("Myriad Thunder balance bot on peaceful (kills only of beasts come upon, as a share of the usual rate): " + Tune.get().calibrated);
		for (double share : new double[]{0.25, 0.10, 0.0}) {
			PEACE = share;
			for (Path p : Path.values()) {
				List<Run> rs = runs(Policy.of(p), 424242);
				double es = 0, mn = 1e9, mx = 0; int n = 0;
				for (Run r : rs) {
					if (r.endH > 0) { es += r.endH; mn = Math.min(mn, r.endH); mx = Math.max(mx, r.endH); n++; }
					else System.out.println("  kills x" + share + ", " + p.label + " root " + r.rootN + " stuck at 400 h: " + r.stuck);
				}
				System.out.printf("kills x%.2f, %s path: %d of %d reached the end, mean %.1f h (%.1f to %.1f)%n", share, p.label, n, rs.size(), es / Math.max(1, n), n > 0 ? mn : 0, mx);
			}
		}
		PEACE = 1;
	}

	/** gradlew roguecheck: hours to the end on each path for a player who never joins a sect, and where any run sticks. */
	static void rogueReport() {
		System.out.println("Myriad Thunder balance bot, a rogue cultivator who never joins a sect: " + Tune.get().calibrated);
		ROGUE = true;
		for (Path p : Path.values()) {
			List<Run> rs = runs(Policy.of(p), 424242);
			double es = 0, mn = 1e9, mx = 0; int n = 0, stuck = 0;
			for (Run r : rs) {
				if (r.endH > 0) { es += r.endH; mn = Math.min(mn, r.endH); mx = Math.max(mx, r.endH); n++; }
				else { stuck++; System.out.println("  " + p.label + " root " + r.rootN + " stuck at 400 h: " + r.stuck); }
			}
			System.out.printf("%s path: %d of %d reached the end, mean %.1f h (%.1f to %.1f)%n", p.label, n, rs.size(), es / Math.max(1, n), n > 0 ? mn : 0, mx);
		}
		ROGUE = false;
	}

	/**
	 * gradlew sectcheck: hours to the end with a policy per sect, all eighteen and the legacy dojo (the sect parity
	 * gate: the open sects of a path within 10% of that path's open mean). Entry conditions are waived for the bot.
	 */
	static void sectReport() {
		System.out.println("Myriad Thunder balance bot, one policy per sect: " + Tune.get().calibrated);
		java.util.Map<String, double[]> res = new java.util.LinkedHashMap<>();
		Sects.waiveEntry = true;
		for (Data.Sect S : Data.ALL_SECTS) {
			Path p = S.body() ? Path.MARTIAL : Path.DUAL;
			List<Run> rs = runs(Policy.of(p).withSect(S.id()), 424242);
			double es = 0, gs = 0; int n = 0;
			for (Run r : rs) if (r.endH > 0) { es += r.endH; gs += r.gateH; n++; }
			res.put(S.id(), new double[]{gs / Math.max(1, n), es / Math.max(1, n), n, rs.size()});
		}
		double[] open = new double[2]; int[] on = new int[2];
		for (Data.Sect S : Data.ALL_SECTS) if (Sects.kind(S.id()) == Sects.Kind.OPEN) { int k = S.body() ? 1 : 0; open[k] += res.get(S.id())[1]; on[k]++; }
		for (int k = 0; k < 2; k++) open[k] /= Math.max(1, on[k]);
		for (Data.Sect S : Data.ALL_SECTS) {
			double[] r = res.get(S.id());
			Path p = S.body() ? Path.MARTIAL : Path.DUAL;
			Sects.Kind kind = Sects.kind(S.id());
			double off = r[1] / open[S.body() ? 1 : 0] - 1;
			String gate = kind == Sects.Kind.OPEN ? (Math.abs(off) <= 0.10 ? "ok" : "OFF") : "";
			System.out.printf("  %-28s %-10s %-15s first gate %.2f h, end %.1f h (%d/%d finished)  %+.0f%% %s%n", S.name(), kind.name().toLowerCase(), p.label, r[0], r[1], (int) r[2], (int) r[3], 100 * off, gate);
		}
	}

	/**
	 * gradlew physcheck: hours to the end per physique against the Ordinary Body on the same path (the gate of framework
	 * phase 3: Legendary at most 20% faster than Ordinary, martial-only bodies within 10% of their path mean).
	 */
	static void physReport() {
		System.out.println("Myriad Thunder balance bot, one policy per physique: " + Tune.get().calibrated);
		for (Path p : Path.values()) {
			double[] base = meanOf(runs(Policy.of(p), 424242));
			System.out.printf("%n%s path: Ordinary Body first gate %.2f h, end %.1f h%n", p.label, base[0], base[1]);
			for (String r : new String[]{"uncommon", "rare", "legendary"}) {
				double[] m = meanOf(runs(Policy.of(p).withRarity(r), 424242));
				System.out.printf("  any %-10s           first gate %.2f h, end %5.1f h  (%+.0f%%)%n", r, m[0], m[1], 100 * (base[1] / m[1] - 1));
			}
			for (Physiques.Phys b : Physiques.ALL.values()) {
				if (b.id().equals("ordinary") || !Physiques.allows(b, p)) continue;
				if (b.rarity() != Physiques.Rarity.LEGENDARY && b.rarity() != Physiques.Rarity.RARE && !b.path().equals("martial")) continue;
				double[] m = meanOf(runs(Policy.of(p).withPhys(b.id()), 424242));
				String gate = b.rarity() == Physiques.Rarity.LEGENDARY ? (base[1] / m[1] <= 1.20 ? "ok" : "FAST") : b.path().equals("martial") ? (Math.abs(m[1] / base[1] - 1) <= 0.10 ? "ok" : "OFF") : "";
				System.out.printf("  %-26s first gate %.2f h, end %5.1f h  (%+.0f%% speed) %s%s%n", b.name(), m[0], m[1], 100 * (base[1] / m[1] - 1), gate, m[2] > 0 ? String.format("  [%d unfinished]", (int) m[2]) : "");
			}
		}
	}

	/** Mean first gate and end of the finished runs, and how many did not finish. */
	static double[] meanOf(List<Run> rs) {
		double g = 0, e = 0; int n = 0, un = 0;
		for (Run r : rs) if (r.endH > 0) { g += r.gateH; e += r.endH; n++; } else un++;
		return new double[]{g / Math.max(1, n), e / Math.max(1, n), un};
	}

	static double daysOf(Run r, double perDay) { return Math.ceil(r.endH / perDay); }

	/* ------------------------------------------------------------------ the typical player */

	static List<Run> runs(Policy p, long seed) {
		List<Run> out = new ArrayList<>();
		int[] roots = {1, 2, 3, 3, 3, 4, 5, 2, 3, 4, 3, 5};
		List<Thread> ts = new ArrayList<>();
		Run[] res = new Run[roots.length];
		for (int i = 0; i < roots.length; i++) {
			final int ii = i;
			Thread th = new Thread(() -> res[ii] = runOne(p, roots[ii], seed + ii * 31L, 3));
			ts.add(th);
			th.start();
		}
		for (Thread th : ts) { try { th.join(); } catch (InterruptedException e) { throw new RuntimeException(e); } }
		out.addAll(Arrays.asList(res));
		return out;
	}

	static Run runOne(Path path, int rootN, long seed, double hoursPerDay) { return runOne(Policy.of(path), rootN, seed, hoursPerDay); }

	static Run runOne(Policy pol, int rootN, long seed, double hoursPerDay) {
		Path path = pol.path();
		Run run = new Run();
		run.path = path; run.rootN = rootN; run.seed = seed; run.policy = pol;
		Random rng = new Random(seed);
		Cultivator c = new Cultivator();
		List<Element> all = new ArrayList<>(List.of(Element.values()));
		java.util.Collections.shuffle(all, rng);
		for (int i = 0; i < rootN; i++) c.root.add(all.get(i).name());
		body(c, pol, rng);
		Rules.create(c, path, "Bot");
		String fit = ROGUE ? pol.sect() : fitSect(c, pol);
		if (!fit.equals(pol.sect())) run.policy = pol = pol.withSect(fit);
		Bot bot = new Bot(c, rng, run);
		double active = 0, sessionLeft = SESSION;
		int gapIdx = 0;
		double sessions = hoursPerDay; // sessions of one hour a day
		Arrays.fill(run.stepStartH, -1);
		Arrays.fill(run.stageStartH, -1);
		run.stepStartH[0] = 0;
		run.stageStartH[0] = 0;
		double limit = (ROGUE || PEACE < 1 ? 400 : 120) * 3600;
		while (active < limit) {
			bot.act(DT);
			active += DT;
			sessionLeft -= DT;
			if (bot.done()) break;
			if (sessionLeft <= 0) {
				double gap;
				if (sessions >= 3) gap = GAPS[gapIdx++ % 3];
				else { gap = (24 - hoursPerDay) * 3600 / Math.max(1, Math.round(hoursPerDay)); }
				bot.away(gap);
				sessionLeft = SESSION;
			}
		}
		if (!bot.done()) run.stuck = String.format("r%d j%d qi %.3g/%.3g found %.2f btPill %d cores %d | ms %d mxp %.3g/%.3g duel %d mPill %d wait %s regions %d tauM %.2f", c.r, c.j, c.qi, Rules.need(c), Rules.stepFoundation(c), bot.btPill, bot.masterCores, c.ms, c.mxp, Rules.mNeed(c), c.duelPending, c.mPill, c.waitingPill, c.regions, Tune.get().mTau[Math.min(c.ms, 44)]);
		run.finalAge = c.age;
		run.finalLife = Rules.derive(c).lifespan;
		if (run.endH < 0) run.endH = c.playSec / 3600.0 * (bot.done() ? 1 : -1);
		return run;
	}

	/** The typical engaged player. */
	static final class Bot implements Rules.Env {
		final Cultivator c; final Random rng; final Run run;
		int btPill = -1;           // grade of a breakthrough pill held, -1 none
		int martPill = -1, martPillFor = -1;
		double brewLeft = 0; int brewFor = 0; // 1: breakthrough pill, 2: martial pill
		int masterCores = 0;
		double peaceAcc = 0, masterCd = 0, tribWait = 0, duelWait = 0, nextMin = 60, pillCheck = 0;
		int lastK, lastS;
		boolean med, fly, bath;
		double visit = 0, trialWait = 0;
		double chores = -1;        // 2.4.54: the menial work of a poor reading still to do, in seconds (-1 not yet read)

		Bot(Cultivator c, Random rng, Run run) { this.c = c; this.rng = rng; this.run = run; lastK = c.stepK(); lastS = c.ms; }

		public Random rng() { return rng; }
		public boolean meditating() { return med; }
		public int takeMartialPill(int m) {
			if (martPill >= 0 && martPillFor == m) { int g = martPill; martPill = -1; martPillFor = -1; return g; }
			return -1;
		}
		public void onOldAge() { run.oldAge++; c.age = 0; }
		public double qiField() { return med && c.sect != null ? SIT_FIELD : med && ROGUE ? ROAM_FIELD * Data.MAT_MULT[0] : med ? 1 : ROAM_FIELD; }   // a rogue sits on a mat of their own, on a vein in the wild
		public double bodyField() {
			if (!med) return 1 + Data.BODY_SHARE * (ROAM_FIELD - 1);
			if (c.sect == null) return 1;
			return Data.sect(c.sect).body() ? 1 + Data.BODY_SHARE * 0.6 + (GROUND_FIELD - 1) : 1 + Data.BODY_SHARE * (SIT_FIELD - 1);
		}
		public boolean bathing() { return bath; }
		public boolean flying() { return fly; }

		boolean done() {
			return c.path().qi() ? c.r >= Data.TRUE_IMMORTAL : c.ascended;
		}

		void act(double dt) {
			Rules.D d = Rules.derive(c);
			double h = c.playSec / 3600.0;
			// cultivating (2.4.12: qi gathers only then): half the time (†), the rest exploring and fighting
			med = chores <= 0 && (c.playSec % 40) < 20;   // 2.4.54: no cultivating during the menial work
			// a little flying once the body is light enough, and a herbal bath for part of the training
			fly = d.flightOpen && (c.playSec % 250) < 250 * FLY_SHARE && Rules.canFly(c, d);
			bath = med && c.path().martial() && c.sect != null && (c.playSec % 400) < 400 * BATH_SHARE;
			if (bath && c.bathLeft < 60) Rules.chargeBath(c, false, Math.max(1, Math.min(c.regions, (int) Math.floor(Math.max(1, d.tau)))));
			// Breath of Heaven, caught most of the time
			if (c.breathCd <= 0 && rng.nextDouble() < 0.85 * dt / 5) { c.breathLeft = Rules.BREATH_LEN; c.breathCd = Rules.BREATH_CD; }
			// circulate whenever a charge is ready (2.4.12: a burst of cultivation, no longer tempering)
			while (c.circ >= 1) {
				int g = BalanceBot.guard(rng);
				Rules.circulate(c, g == 0 ? 0.05 : g == 1 ? 0.15 : 0.3, this);
			}
			// spend points
			while (c.freePts > 0) Rules.spend(c, pickAttr(), 1);
			// Qi Gathering Pills once the furnace is going (about minute 7), kept up most of the time
			pillCheck -= dt;
			if (c.playSec > 420 && c.qiPillLeft <= 0 && pillCheck <= 0) {
				pillCheck = 60;
				if (rng.nextDouble() < 0.8) {
					int tier = Math.max(1, Math.min(c.regions, (int) Math.floor(Math.max(1, d.tau))));
					Rules.usePill(c, PillKind.QI, tier, 1, null, new String[1]);
				}
			}
			// sect at about minute 10
			if (!ROGUE && c.playSec > 600 && (Math.floor(d.tau) >= 1 || c.martialRealm() >= 1)) {
				String open = c.path() == Path.MARTIAL ? "ironmountain" : "thunder", want = run.policy == null || run.policy.sect() == null ? open : run.policy.sect();
				// a sect that will not take you yet (a hidden sect's realm): wait in an open one, and move when it will
				// 2.4.54: measured on the way (a couple of minutes off cultivating), then the route by the reading
				int grade = Entry.reading(c, Data.sect(want));
				if (c.sect == null && chores < 0) chores = Entry.MEASURE_SECONDS + (grade == Entry.POOR ? Entry.CHORES * Entry.CHORE_SECONDS : 0);
				if (c.sect == null && chores > 0) chores = Math.max(0, chores - dt);
				else if (c.sect == null && Rules.join(c, want) != null) Rules.join(c, open);
				else if (c.sect != null && grade == Entry.EXCEPTIONAL && c.sect.equals(want) && c.rank < Data.RANK_INNER && chores > -2) { Rules.setRank(c, Data.RANK_INNER, this); chores = -2; }
				else if (c.sect != null && !c.sect.equals(want) && (c.playSec - dt) % 60 > c.playSec % 60) {
					String was = c.sect;
					c.sect = null;
					boolean ok = Rules.canJoin(c, d, Data.sect(want)) == null;
					c.sect = was;
					if (ok) { Rules.leave(c); Rules.join(c, want); }
				}
			}
			// missions: always one in hand, handed in at the pavilion as soon as it is done
			if (c.sect != null) {
				if (Rules.missionDone(c)) Rules.finishMission(c);
				if (c.mission == null) Rules.takeMission(c, "hunt");
			}
			// a visit to the sect's halls every twenty minutes: respects at the shrine, and the next rank if it is due
			visit -= dt;
			trialWait -= dt;
			if (c.sect != null && visit <= 0) {
				visit = 1200;
				Rules.respects(c);
				// v6 wave 3: a meal in the best dining hall the rank allows (most visits), and a personal master once an inner disciple
				boolean ate = rng.nextDouble() < MEAL_SHARE && Halls.eat(c, c.sect, Halls.rankTier(c.rank)) == null;
				// 2.4.45: at a meal it goes to, a player with contribution to spare buys the first finer meal instead (twenty dishes' worth in hand)
				if (ate && c.merit > FINE_SPARE * Halls.finePrice(0, d.tau)) Halls.fine(c, c.sect, Halls.rankTier(c.rank), 0, d.tau);
				if (c.master == null && c.rank >= Data.RANK_INNER) {
					Halls.Kind want = c.path() == Path.MARTIAL ? Halls.Kind.BODY : c.path() == Path.CULTIVATOR ? Halls.Kind.QI : Halls.Kind.METHOD;
					for (int id = 0; id < 400; id++) if (Halls.kindOf(c.sect, id) == want) { Halls.accept(c, c.sect, id, "Elder", Data.RANK_ELDER, d.tau + 2, d.tau); break; }
				}
				if (Rules.canPromote(c, d) == null && trialWait <= 0) {
					Trials.Kind k = Trials.kind(Rules.nextRank(c));
					double win = k == null ? 1 : switch (k) { case PAGODA -> TRIAL_PAGODA_WIN; case DUEL -> RANK_DUEL_WIN; case STORM -> TRIAL_STORM_WIN; case LEADER -> TRIAL_LEADER_WIN; };
					if (rng.nextDouble() < win) Rules.promote(c, this); else trialWait = Trials.RETRY_DAYS * 1200;
				}
			}
			// once a minute: the library and the Laws
			nextMin -= dt;
			if (nextMin <= 0) {
				nextMin = 60;
				String side = c.path() == Path.MARTIAL ? "earth" : "heaven";
				// a body that refuses one polarity follows the other ladder
				if (Physiques.refuses(c, Data.Polarity.YANG) != null) side = "earth";
				if (Physiques.refuses(c, Data.Polarity.YIN) != null) side = "heaven";
				double mainQi = Methods.get(c.methods.main) == null ? 0 : Methods.get(c.methods.main).qi();
				for (int i = Data.CANONS.length - 1; i > 0; i--) {
					Data.Canon C = Data.CANONS[i];
					if (c.canons.contains(C.id()) || mainQi >= C.qi()) continue;
					if (C.sect() == null && !C.id().endsWith(side)) continue;
					Methods.Method cm = Methods.get(Methods.ofCanon(C.id()));
					if (cm != null && Methods.whyNot(c, cm) != null) continue;
					if ((c.sect == null ? Rules.buyCanonRogue(c, C.id()) : Rules.buyCanon(c, C.id())) == null) break;   // 2.4.60: a rogue buys in towns with renown
				}
				methods();
				if (d.lawsOpen) {
					String best = null; double bestCost = Double.MAX_VALUE;
					for (Data.Law L : Data.LAWS.values()) {
						if (Rules.canLearn(c, d, L.id()) != null) continue;
						double cost = Rules.lawCost(c, d, L, c.laws.getOrDefault(L.id(), 0) + 1);
						if (cost < bestCost) { bestCost = cost; best = L.id(); }
					}
					if (best != null) Rules.learn(c, best);
				}
			}
			// fights
			double kpm = c.path() == Path.MARTIAL ? KILLS_PER_MIN_MARTIAL : c.path() == Path.DUAL ? KILLS_PER_MIN_DUAL : KILLS_PER_MIN_CULT;
			if (PEACE < 1 && (peaceAcc += dt) >= Data.PEACE_REST) { peaceAcc -= Data.PEACE_REST; if (c.killsSinceWin < Data.MASTER_HEAL_KILLS) c.killsSinceWin++; }   // 2.4.61: the masters rest with time on peaceful
			if (rng.nextDouble() < kpm * PEACE * dt / 60) Rules.onKill(c, d, PEACE < 1 ? 10 + 10 * rng.nextDouble() : 20 + 20 * rng.nextDouble(), this);   // on peaceful, cows and sheep
			// region masters
			masters(d, dt);
			// brewing the pills a gate needs
			brewing(d, dt);
			// gates
			gates(d, dt);
			// pressure points: an engaged player opens each as soon as it is affordable
			if (c.path().martial()) for (int i = 0; i < Points.REGIONS.length; i++) while (Points.whyNot(c, i) == null) Points.openNext(c, i);
			// the clock
			double qi0 = c.qi, mx0 = c.mxp;
			int k0 = c.stepK(), s0 = c.ms;
			Rules.tick(c, dt, this);
			track(k0, s0, qi0, mx0, dt, true);
		}

		void away(double sec) {
			double left = Math.min(sec, Rules.OFFLINE_CAP);
			while (left > 0) {
				double dt = Math.min(300, left);
				double qi0 = c.qi, mx0 = c.mxp;
				int k0 = c.stepK(), s0 = c.ms;
				Rules.offline(c, dt, this);
				track(k0, s0, qi0, mx0, 0, false);
				if (brewLeft > 0) brewLeft -= dt * Rules.OFFLINE;
				left -= dt;
			}
		}

		/** Credit the Qi or experience gained to the step it was gained in. */
		void track(int k0, int s0, double qi0, double mx0, double dt, boolean active) {
			try { track0(k0, s0, dt, active); } finally { c.gainQi = 0; c.gainM = 0; }
		}

		void track0(int k0, int s0, double dt, boolean active) {
			if (c.path().qi() && c.r >= 1 && c.r < Data.TRUE_IMMORTAL && Rules.atLastStep(c) && run.peaks[c.r] == null) run.peaks[c.r] = Saves.fromJson(Saves.toJson(c));
			if (c.path().qi() && k0 < Data.K_END) {
				int k1 = c.stepK();
				run.stepActive[k0] += dt;
				if (active) run.stepGain[k0] += c.gainQi; else run.stepOff[k0] += c.gainQi;
				for (int k = k0 + 1; k <= Math.min(k1, Data.K_END); k++) if (run.stepStartH[k] < 0) run.stepStartH[k] = c.playSec / 3600.0;
				if (c.r >= 2 && run.gateH < 0) run.gateH = c.playSec / 3600.0;
				if (c.r >= Data.TRUE_IMMORTAL && run.endH < 0) run.endH = c.playSec / 3600.0;
			}
			if (c.path().martial() && s0 < Data.M_STAGE_N) {
				int s1 = c.ms;
				run.stageActive[s0] += dt;
				if (active) run.stageGain[s0] += c.gainM; else run.stageOff[s0] += c.gainM;
				for (int s = s0 + 1; s <= Math.min(s1, Data.M_STAGE_N); s++) if (run.stageStartH[s] < 0) run.stageStartH[s] = c.playSec / 3600.0;
				if (c.path() == Path.MARTIAL) {
					if (c.ms >= 6 && run.gateH < 0) run.gateH = c.playSec / 3600.0;
					if (c.ascended && run.endH < 0) { run.endH = c.playSec / 3600.0; run.stageStartH[Data.M_STAGE_N] = run.endH; }
				}
			}
		}

		/** The player's methods: the best main they may practise (switching costs Reversed Meridians), the next best as supporting arts. */
		void methods() {
			Methods.Method main = Methods.get(c.methods.main);
			String best = c.methods.main; double bq = main == null || Methods.whyNot(c, main) != null ? -1 : main.qi() * (c.methods.known.get(main.id()).up ? Methods.UP_MULT : 1);
			for (String id : c.methods.known.keySet()) {
				Methods.Method m = Methods.get(id);
				if (m == null || Methods.whyNot(c, m) != null) continue;
				double q = m.qi() * (c.methods.known.get(id).up ? Methods.UP_MULT : 1);
				if (q > bq * 1.15) { bq = q; best = id; }
			}
			if (best != null && !best.equals(c.methods.main)) Methods.setMain(c, best);
			List<String> rest = new ArrayList<>();
			for (String id : c.methods.known.keySet()) if (!id.equals(c.methods.main) && Methods.whyNot(c, Methods.get(id)) == null) rest.add(id);
			rest.sort((a, b) -> Integer.compare(Methods.get(b).grade(), Methods.get(a).grade()));
			int n = Methods.auxSlots(c);
			for (int i = 0; i < n && i < rest.size(); i++) Methods.setAux(c, i, rest.get(i));
			// Comprehension from Heavenly Being: raise the main method when the insight is spare
			if (main != null && Rules.derive(c).tau >= 5 && !c.methods.known.get(main.id()).up && c.insight > Methods.comprehendCost(main) * 3) Methods.comprehend(c, Rules.derive(c).tau, main.id());
			// abilities: keep every slot filled with the strongest known
			Rules.D d = Rules.derive(c);
			List<String> ab = new ArrayList<>(c.abil.known);
			ab.sort((a, b) -> Double.compare(Abilities.get(b).mult(), Abilities.get(a).mult()));
			for (int i = 0; i < d.abilSlots && i < ab.size(); i++) Rules.slotAbility(c, d, i, ab.get(i));
		}

		Attr pickAttr() {
			double x = rng.nextDouble();
			if (c.path() == Path.MARTIAL) return x < 0.30 ? Attr.STR : x < 0.60 ? Attr.CON : x < 0.80 ? Attr.AGI : x < 0.90 ? Attr.WIL : Attr.COM;
			return x < 0.35 ? Attr.SPI : x < 0.55 ? Attr.STR : x < 0.75 ? Attr.CON : x < 0.85 ? Attr.AGI : x < 0.93 ? Attr.WIL : Attr.COM;
		}

		/** Which region master to face next, and how ready the player is for it. */
		void masters(Rules.D d, double dt) {
			masterCd -= dt;
			if (masterCd > 0 || c.killsSinceWin < Data.MASTER_HEAL_KILLS) return;
			int tier; double ready;
			if (c.path().qi()) {
				if (c.r < 1 || c.r > 10) return;
				tier = c.r;
				boolean needCore = masterCores == 0 && btPill < 0 && brewFor != 1;
				boolean needRegion = c.regions <= tier;
				if (!needCore && !needRegion) return;
				ready = c.r == 1 ? (c.j - 9) / 5.0 : (c.j - 6) / 4.0;
			} else return; // regions open by level on the martial path; masters are for loot and merit
			if (ready < 0) return;
			masterCd = 90;
			double p = 0.5 + 0.25 * ready + 0.07 * Math.min(Data.MASTER_WEAKEN_MAX, c.masterLosses[tier]);
			if (rng.nextDouble() < p) {
				c.masterWins[tier]++;
				c.killsSinceWin = 0;
				c.regions = Math.max(c.regions, tier + 1);
				masterCores++;
				String frag = Methods.fragmentFor(c, tier, rng);
				if (frag != null) Methods.addFragment(c, frag);
				Rules.addMerit(c, 50 * Math.pow(1.9, tier));
			} else c.masterLosses[tier]++;
		}

		void brewing(Rules.D d, double dt) {
			if (brewFor != 0) {
				brewLeft -= dt;
				if (brewLeft <= 0) {
					int g = rng.nextDouble() < 0.15 ? 2 : 1;
					if (brewFor == 1) btPill = g; else { martPill = g; }
					brewFor = 0;
				}
				return;
			}
			if (c.path().qi() && c.r >= 1 && c.r <= 10 && btPill < 0 && masterCores > 0) {
				masterCores--;
				brewFor = 1;
				brewLeft = Rules.brewTime(c, d, Data.RECIPES.get("bt_" + c.r));
				return;
			}
			if (c.path().martial() && martPill < 0) {
				int m = c.martialRealm() + 1;
				if (m <= Data.M_MAX && m >= Data.FIRST_MART_PILL && c.mPill < 0 && c.martialStage() == 2 && c.regions >= Data.MART_T[m]) {
					brewFor = 2;
					martPillFor = m;
					brewLeft = Rules.brewTime(c, d, Data.RECIPES.get("mart_" + m));
				}
			}
		}

		void gates(Rules.D d, double dt) {
			cultGate(d, dt);
			martialGate(dt);
		}

		void cultGate(Rules.D d, double dt) {
			if (c.path().qi() && Rules.canBreakthrough(c) == null) {
				if (c.r == 0) { Rules.breakthroughSuccess(c, 1, this); return; }
				if (btPill < 0 || Rules.stepFoundation(c) < 0.999) return;
				tribWait -= dt;
				if (tribWait > 0) return;
				tribWait = 30;
				int g = btPill; btPill = -1;
				if (c.r == 1) {
					if (rng.nextDouble() < Rules.breakthroughChance(c, g)) Rules.breakthroughSuccess(c, g, this);
					else Rules.breakthroughFail(c, this);
					return;
				}
				Rules.Trib tr = Rules.tribulation(c, d, g);
				double[] sample = new double[3 + tr.n];
				sample[0] = tr.vitality; sample[1] = tr.n; sample[2] = (1 - tr.resist) * (1 - tr.absorb);
				for (int i = 0; i < tr.n; i++) sample[3 + i] = tr.strike[i] / Tune.get().tribK;
				run.tribs.add(sample);
				double hp = tr.vitality;
				for (int i = 0; i < tr.n && hp > 0; i++) hp -= Rules.strikeDamage(tr, i, BalanceBot.guard(rng), rng);
				run.tribTries++;
				if (hp > 0) { run.tribWins++; Rules.breakthroughSuccess(c, g, this); }
				else Rules.breakthroughFail(c, this);
			}
		}

		void martialGate(double dt) {
			if (c.path().martial() && (c.duelPending > 0 || c.ascendReady)) {
				duelWait -= dt;
				if (duelWait > 0) return;
				duelWait = 60;
				run.duels++;
				if (rng.nextDouble() < DUEL_WIN + 0.1 * c.lessons / 0.1 * 0.5) { run.duelWins++; Rules.duelWin(c, this); }
				else Rules.duelLose(c, this);
			}
		}
	}
}
