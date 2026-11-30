package com.myriadthunder.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * The mod's calibrated curves, the twin of TUNE in the browser game. Never edit the numbers in
 * myriadthunder_tune.json by hand: change a rule, then run the balance bot (gradlew calibrate).
 */
public final class Tune {
	/** Qi needed to leave each global step. */
	public double[] qiNeed;
	/** Martial experience needed to leave each martial stage. */
	public double[] mNeed;
	/** Where each martial stage stands on the cultivation ladder (realm + progress), for combat power. */
	public double[] mTau;
	/** Target active seconds per step and stage for a typical player (the shape the bot calibrates to). */
	public double[] qiTarget, mTarget;
	/** Tribulation strike strength, solved so a typical prepared player passes about 70% of the time. */
	public double tribK = 0.30;
	/** Heart-Demon Duel strength against your own power. */
	public double duelK = 0.85;
	/** Region master strength against the expected player at step 7 of its realm. */
	public double masterK = 1.0;
	public String calibrated = "uncalibrated";

	private static Tune INSTANCE;

	public static Tune get() {
		if (INSTANCE == null) INSTANCE = load();
		return INSTANCE;
	}

	public static void set(Tune t) { INSTANCE = t; }

	public static Gson gson() { return new GsonBuilder().setPrettyPrinting().create(); }

	private static Tune load() {
		try (InputStream in = Tune.class.getResourceAsStream("/myriadthunder_tune.json")) {
			if (in != null) {
				Tune t = gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Tune.class);
				if (t != null && t.qiNeed != null && t.qiNeed.length == Data.K_END && t.mNeed != null && t.mNeed.length == Data.M_STAGE_N) return t;
			}
		} catch (Exception ignored) {
		}
		return defaults();
	}

	/** A first guess, used only before calibration. */
	public static Tune defaults() {
		Tune t = new Tune();
		t.qiTarget = new double[Data.K_END];
		t.qiNeed = new double[Data.K_END];
		for (int k = 0; k < Data.K_END; k++) {
			int r = Data.STEP_R[k], j = Data.STEP_J[k];
			t.qiTarget[k] = Shape.qiTarget(r, j, 0.26, 1.0);
			t.qiNeed[k] = t.qiTarget[k] * Data.qiBase(r, j) * 3;
		}
		t.mTarget = new double[Data.M_STAGE_N];
		t.mNeed = new double[Data.M_STAGE_N];
		t.mTau = new double[Data.M_STAGE_N + 1];
		for (int s = 0; s < Data.M_STAGE_N; s++) {
			t.mTarget[s] = Shape.mTarget(s, 1.0, 1.0);
			t.mTau[s] = Shape.mTauGuess(s);
			t.mNeed[s] = t.mTarget[s] * Data.qiBaseF(t.mTau[s]) * 3;
		}
		t.mTau[Data.M_STAGE_N] = 11;
		return t;
	}

	/** The shape of the pacing curve, taken from the browser game's own TUNE so the mod keeps its rhythm. */
	public static final class Shape {
		// The browser game's TUNE.STEP_T and TUNE.QR_T, read for their shape only.
		static final double[] STEP_T = {16.42, 0, 7060, 8509, 8822, 8094, 6876, 6229, 5067, 4915, 5586};
		static final double[] QR_T = {161, 371, 447, 573, 791, 866, 771, 856, 956, 1022, 979, 854, 956, 974};
		/** Hours of play at which a typical player enters each martial realm (from the v6 "level with" table, with Second-Rate at the first-hour gate). */
		public static final double[] M_HOURS = {0, 0.35, 1.0, 1.8, 2.6, 3.3, 4.0, 4.7, 5.5, 10.9, 16.5, 21.7, 30.1, 36.4, 38.4, 40.0};

		public static double qiTarget(int r, int j, double early, double late) {
			if (r == 0) return STEP_T[0] * (1 + 0.6 * j);
			if (r == 1) return QR_T[Math.min(j, QR_T.length - 1)] * early;
			return STEP_T[r] * (0.72 + 0.06 * j) * late;
		}

		public static double mTarget(int s, double early, double late) {
			int m = s / 3;
			double span = (M_HOURS[m + 1] - M_HOURS[m]) * 3600 / 3.0;
			return span * (m < 3 ? early : late);
		}

		static double mTauGuess(int s) {
			double h = M_HOURS[s / 3] + (M_HOURS[s / 3 + 1] - M_HOURS[s / 3]) * (s % 3) / 3.0;
			double[] hr = {0, 0.02, 1.0, 5.5, 10.9, 16.5, 21.7, 26.1, 30.1, 33.3, 36.4, 40.0};
			for (int r = 0; r < 11; r++) if (h < hr[r + 1]) return r + (h - hr[r]) / (hr[r + 1] - hr[r]);
			return 11;
		}
	}
}
