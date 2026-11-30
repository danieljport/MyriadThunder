package com.myriadthunder.core;

import java.util.Random;

/**
 * 2.5.1.6: a family's banner colour (Daniel 2026-11-25): "similar but not the same to a sect they are affiliated with, for
 * nameless families and unaffiliated families randomise the colours, they should be bolder the higher tier they are and
 * more muted the lower."
 *
 * A banner takes one of the sixteen dyes. A family tied to a sect takes one of the four dyes nearest the sect's colour, never
 * the nearest of all (which would read as the sect's own); of those four, a great or major house (tier 5 or 4) leans to the
 * strongest, an established house (tier 3) to a middling one and a hearth family or a branch of tier 2 to the softest. Where
 * two come out within a few points of each other the world's seed chooses, so the same house can fly a slightly different
 * colour in another world. A family tied to no sect, and a nameless family, draws its dye at random from the five softest
 * dyes (tier 2 and below), the five middling (tier 3) or the six strongest (tier 4 and up). Colours are compared in CIE Lab,
 * as the eye sees them; "strong" is the dye's Lab chroma.
 */
public final class Banners {
	private Banners() {}

	/** The sixteen dyes, by their DyeColor names, and the colour each shows on a banner. */
	public static final String[] DYES = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
	static final int[] RGB = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
	/** How strong a colour each tier wants (Lab chroma): tier 5 and 4, tier 3, tier 2 and below. */
	static final double BOLD = 70, SOFT = 40, MUTED = 12;
	/** How much a dye's strength counts against its nearness to the sect's colour, and how close two must be for the seed to choose. */
	static final double WEIGHT = 0.6, TIE = 8;
	/** The dyes from softest to strongest. */
	static final int[] BY_CHROMA;
	static {
		Integer[] ix = new Integer[16];
		for (int i = 0; i < 16; i++) ix[i] = i;
		java.util.Arrays.sort(ix, (a, b) -> Double.compare(chroma(RGB[a]), chroma(RGB[b])));
		BY_CHROMA = new int[16];
		for (int i = 0; i < 16; i++) BY_CHROMA[i] = ix[i];
	}

	/** The strength a tier's banner leans to. */
	static double want(int tier) { return tier >= 4 ? BOLD : tier == 3 ? SOFT : MUTED; }

	/** A seat's banner dye for a world: near its sect's colour, or at random by tier when it has no sect. */
	public static String of(String seat, long worldSeed) {
		Random r = new Random(worldSeed * 0x9E3779B97F4A7C15L ^ seat.hashCode() ^ 0xBA22E25L);
		String sect = Families.friend(seat);
		Data.Sect s = sect == null ? null : Data.sect(sect);
		int tier = Families.tier(seat);
		return s == null ? wild(tier, r) : near(s.color(), tier, r);
	}

	/** A dye near colour rgb but never the nearest, leaning to the strength the tier wants. */
	public static String near(int rgb, int tier, Random r) {
		Integer[] ix = new Integer[16];
		for (int i = 0; i < 16; i++) ix[i] = i;
		java.util.Arrays.sort(ix, (a, b) -> Double.compare(de(RGB[a], rgb), de(RGB[b], rgb)));
		double t = want(tier);
		int best = -1, second = -1;
		double bs = Double.MAX_VALUE, ss = Double.MAX_VALUE;
		for (int k = 1; k <= 4; k++) {   // ix[0], the nearest dye, would read as the sect's own banner
			int d = ix[k];
			double sc = de(RGB[d], rgb) + WEIGHT * Math.abs(chroma(RGB[d]) - t);
			if (sc < bs) { second = best; ss = bs; best = d; bs = sc; }
			else if (sc < ss) { second = d; ss = sc; }
		}
		return DYES[second >= 0 && ss - bs < TIE && r.nextBoolean() ? second : best];
	}

	/** A dye at random from the tier's third of the dyes: the five softest, the five middling or the six strongest. */
	public static String wild(int tier, Random r) {
		int from = tier >= 4 ? 10 : tier == 3 ? 5 : 0, n = tier >= 4 ? 6 : 5;
		return DYES[BY_CHROMA[from + r.nextInt(n)]];
	}

	/** Whether a dye is among the k nearest to a colour (for the tests). */
	static int rank(String dye, int rgb) {
		int me = java.util.Arrays.asList(DYES).indexOf(dye), rank = 0;
		for (int i = 0; i < 16; i++) if (i != me && de(RGB[i], rgb) < de(RGB[me], rgb)) rank++;
		return rank;
	}

	/* ------------------------------------------------------------------ colour */

	static double[] lab(int c) {
		double[] v = {((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0};
		for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.04045 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
		double x = (0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047, y = 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2], z = (0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883;
		double fx = f(x), fy = f(y), fz = f(z);
		return new double[] {116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
	}

	private static double f(double t) { return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116; }

	/** How far apart two colours look (CIE76). */
	static double de(int a, int b) {
		double[] p = lab(a), q = lab(b);
		return Math.sqrt((p[0] - q[0]) * (p[0] - q[0]) + (p[1] - q[1]) * (p[1] - q[1]) + (p[2] - q[2]) * (p[2] - q[2]));
	}

	/** How strong a colour is (Lab chroma). */
	static double chroma(int c) {
		double[] p = lab(c);
		return Math.hypot(p[1], p[2]);
	}
}
