package com.myriadthunder.core;

import java.util.Random;

/**
 * 2.4.22: what the natural veins add to the field a roaming cultivator draws on, measured over many seeds (the `fieldsample` of
 * plan section 4), so the balance bot's ROAM_FIELD is a measured value, not a guess. Biomes are not read (core knows no game), so
 * veinless land is counted as if veined: an upper bound. A root draws on its own phases, about 0.6 of a vein's strength on average.
 */
public final class FieldSample {
	private FieldSample() {}

	/** {mean added, 5th, 50th and 95th percentile over seeds, and at the world's middle the 5th, 50th and 95th}. */
	public static double[] measure(int seeds, int points) {
		Random r = new Random(1);
		double[] per = new double[seeds], start = new double[seeds];
		double sum = 0;
		for (int s = 0; s < seeds; s++) {
			long seed = r.nextLong();
			double ss = 0;
			for (int i = 0; i < points; i++) {
				double x = r.nextDouble() * 20000 - 10000, z = r.nextDouble() * 20000 - 10000;
				ss += added(seed, x, z);
			}
			per[s] = ss / points; sum += per[s];
			start[s] = added(seed, 0, 0);
		}
		java.util.Arrays.sort(per); java.util.Arrays.sort(start);
		int p5 = seeds / 20, p50 = seeds / 2, p95 = seeds - 1 - seeds / 20;
		return new double[]{sum / seeds, per[p5], per[p50], per[p95], start[p5], start[p50], start[p95]};
	}

	static double added(long seed, double x, double z) {
		double a = 0;
		for (Qi.Vein v : Qi.near(seed, x, z)) a += v.at(x, z) * 0.6;
		return a;
	}

	public static void main(String[] args) {
		double[] m = measure(200, 300);
		System.out.printf(java.util.Locale.ROOT, "fieldsample: veins add %.3f on average (seeds: 5%% %.3f, median %.3f, 95%% %.3f); at the world's middle 5%% %.3f, median %.3f, 95%% %.3f%n", m[0], m[1], m[2], m[3], m[4], m[5], m[6]);
	}
}
