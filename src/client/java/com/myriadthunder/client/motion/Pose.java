package com.myriadthunder.client.motion;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Arrays;

/**
 * One pose of poses.json: keys over time 0 to 1 for six parts (degrees in the file, radians here) and a lunge. A part no key
 * names is left to vanilla. Sampling allocates nothing.
 */
public final class Pose {
	/** Part order in every array: body, head, right arm, left arm, right leg, left leg. */
	public static final String[] PARTS = {"body", "head", "rightArm", "leftArm", "rightLeg", "leftLeg"};
	public static final int N = PARTS.length, HEAD = 1;
	static final int LINEAR = 0, IN = 1, OUT = 2, INOUT = 3;

	public final String id;
	public final int ticks;
	public final float fadeIn, fadeOut;
	final float[] keyT;
	final int[] keyEase;
	/** [key][part * 3 + axis], NaN where a key leaves the part out. */
	final float[][] keyVal;
	public final boolean[] used = new boolean[N];
	final float[] lungeT, lungeF, lungeU;

	Pose(String id, JsonObject o) {
		this.id = id;
		this.ticks = Math.max(2, o.has("ticks") ? o.get("ticks").getAsInt() : 10);
		this.fadeIn = clamp(o.has("fadeIn") ? o.get("fadeIn").getAsFloat() : 0.12f, 0.01f, 0.5f);
		this.fadeOut = clamp(o.has("fadeOut") ? o.get("fadeOut").getAsFloat() : 0.25f, 0.01f, 0.6f);
		JsonArray keys = o.getAsJsonArray("keys");
		int n = keys == null ? 0 : keys.size();
		keyT = new float[n]; keyEase = new int[n]; keyVal = new float[n][N * 3];
		for (int k = 0; k < n; k++) {
			JsonObject key = keys.get(k).getAsJsonObject();
			keyT[k] = clamp(key.has("t") ? key.get("t").getAsFloat() : 0, 0, 1);
			keyEase[k] = ease(key.has("ease") ? key.get("ease").getAsString() : "inout");
			Arrays.fill(keyVal[k], Float.NaN);
			for (int p = 0; p < N; p++) {
				JsonElement v = key.get(PARTS[p]);
				if (v == null || !v.isJsonArray() || v.getAsJsonArray().size() != 3) continue;
				for (int a = 0; a < 3; a++) keyVal[k][p * 3 + a] = (float) Math.toRadians(v.getAsJsonArray().get(a).getAsFloat());
				used[p] = true;
			}
		}
		JsonArray l = o.getAsJsonArray("lunge");
		int m = l == null ? 0 : l.size();
		lungeT = new float[m]; lungeF = new float[m]; lungeU = new float[m];
		for (int i = 0; i < m; i++) {
			JsonArray e = l.get(i).getAsJsonArray();
			lungeT[i] = clamp(e.get(0).getAsFloat(), 0, 1);
			lungeF[i] = clamp(e.get(1).getAsFloat(), -0.2f, 0.8f);
			lungeU[i] = clamp(e.size() > 2 ? e.get(2).getAsFloat() : 0, -0.2f, 0.5f);
		}
	}

	static int ease(String s) {
		return switch (s) { case "linear" -> LINEAR; case "in" -> IN; case "out" -> OUT; default -> INOUT; };
	}

	static float shape(int ease, float x) {
		return switch (ease) {
			case LINEAR -> x;
			case IN -> x * x * x;
			case OUT -> 1 - (1 - x) * (1 - x) * (1 - x);
			default -> x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
		};
	}

	/** The envelope at time t: 0 to 1 over the fade in, 1, then down to 0 over the fade out. */
	public float weight(float t) {
		if (t <= 0 || t >= 1) return 0;
		float w = Math.min(1, Math.min(t / fadeIn, (1 - t) / fadeOut));
		return shape(INOUT, w);
	}

	/** Rotations at time t into out[part * 3 + axis] (NaN where the part is not posed). */
	public void sample(float t, float[] out) {
		int n = keyT.length;
		for (int c = 0; c < N * 3; c++) {
			int before = -1, after = -1;
			for (int k = 0; k < n; k++) {
				if (Float.isNaN(keyVal[k][c])) continue;
				if (keyT[k] <= t) before = k;
				else { after = k; break; }
			}
			if (before < 0 && after < 0) { out[c] = Float.NaN; continue; }
			if (before < 0) { out[c] = keyVal[after][c]; continue; }
			if (after < 0) { out[c] = keyVal[before][c]; continue; }
			float span = keyT[after] - keyT[before];
			float x = span <= 1e-5f ? 1 : (t - keyT[before]) / span;
			float e = shape(keyEase[after], x);
			out[c] = keyVal[before][c] + (keyVal[after][c] - keyVal[before][c]) * e;
		}
	}

	/** Lunge at time t in blocks: out[0] forward, out[1] up. */
	public void lunge(float t, float[] out) {
		out[0] = 0; out[1] = 0;
		int m = lungeT.length;
		if (m == 0) return;
		if (t <= lungeT[0]) { out[0] = lungeF[0]; out[1] = lungeU[0]; return; }
		for (int i = 1; i < m; i++) {
			if (t <= lungeT[i]) {
				float span = lungeT[i] - lungeT[i - 1];
				float x = span <= 1e-5f ? 1 : (t - lungeT[i - 1]) / span;
				out[0] = lungeF[i - 1] + (lungeF[i] - lungeF[i - 1]) * x;
				out[1] = lungeU[i - 1] + (lungeU[i] - lungeU[i - 1]) * x;
				return;
			}
		}
		out[0] = lungeF[m - 1]; out[1] = lungeU[m - 1];
	}

	static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }
}
