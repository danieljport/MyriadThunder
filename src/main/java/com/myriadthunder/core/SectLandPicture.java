package com.myriadthunder.core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * 2.4.46: pictures of the sect lands from above, from {@link SectLand} alone (no world): a map of a world's lands and
 * clusters, and a shaded relief of each sect's lands. Usage: SectLandPicture <seed> <out dir>.
 */
public final class SectLandPicture {
	private SectLandPicture() {}

	public static void main(String[] args) throws Exception {
		Data.init();
		long seed = Long.parseLong(args[0]);
		File out = new File(args[1]);
		out.mkdirs();
		List<SectLand.Land> lands = SectLand.lands(seed, args.length > 2 ? Integer.parseInt(args[2]) : 1);
		map(lands, new File(out, "lands-map.png"));
		for (SectLand.Land l : lands) if (l.kind() != SectLand.Kind.WILD) relief(lands, l.x(), l.z(), 2600, 1000, new File(out, "land-" + l.sect() + ".png"), l.sect());
		SectLand.Land wild = lands.stream().filter(l -> l.kind() == SectLand.Kind.WILD).findFirst().orElse(null);
		if (wild != null) relief(lands, wild.x(), wild.z(), 1600, 800, new File(out, "cluster-wild.png"), "wild cluster");
		for (SectLand.Land l : lands) System.out.printf(java.util.Locale.ROOT, "%s %s at %.0f %.0f, %d volcanoes%s%n", l.kind(), l.sect() == null ? "" : l.sect(), l.x(), l.z(), l.volcanoes().size(),
			l.kind() == SectLand.Kind.WATER ? String.format(java.util.Locale.ROOT, ", lake radius %.0f", l.lake()) : "");
	}

	/** The whole world out to 26,000 blocks: the lands as discs, the volcanoes as dots. */
	static void map(List<SectLand.Land> lands, File f) throws Exception {
		int n = 1040; double span = 52000, s = span / n;
		BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = im.createGraphics();
		g.setColor(new Color(0xEDE7DA)); g.fillRect(0, 0, n, n);
		g.setColor(new Color(0xB8B0A0));
		for (int k = 5000; k <= 25000; k += 5000) { int r = (int) (k / s); g.drawOval(n / 2 - r, n / 2 - r, 2 * r, 2 * r); }
		g.setColor(Color.BLACK); g.fillOval(n / 2 - 3, n / 2 - 3, 6, 6);
		for (SectLand.Land l : lands) {
			int cx = (int) (n / 2 + l.x() / s), cz = (int) (n / 2 + l.z() / s);
			if (l.kind() != SectLand.Kind.WILD) {
				int r = (int) (l.reach() / s);
				g.setColor(l.kind() == SectLand.Kind.FIRE ? new Color(0xD9825B) : new Color(0x5B8FD9)); g.fillOval(cx - r, cz - r, 2 * r, 2 * r);
				g.setColor(Color.BLACK); g.drawString(l.sect(), cx + r + 2, cz + 4);
			}
			for (SectLand.Volcano v : l.volcanoes()) { int x = (int) (n / 2 + v.x() / s), z = (int) (n / 2 + v.z() / s); g.setColor(v.inert() ? new Color(0x555555) : new Color(0xC0201A)); g.fillOval(x - 3, z - 3, 7, 7); }
		}
		g.setColor(Color.BLACK); g.drawString("rings every 5,000 blocks from the world's middle; red: active volcano, grey: inert", 10, n - 10);
		g.dispose();
		javax.imageio.ImageIO.write(im, "png", f);
	}

	/** A shaded relief of span blocks round (x, z), n pixels a side; outside the lands, flat grey. */
	static void relief(List<SectLand.Land> lands, double x0, double z0, double span, int n, File f, String title) throws Exception {
		double s = span / n;
		double[][] h = new double[n][n], w = new double[n][n];
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) { double[] a = SectLand.at(lands, x0 - span / 2 + i * s, z0 - span / 2 + j * s); h[j][i] = a[0]; w[j][i] = a[1]; }
		BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
		for (int j = 1; j < n - 1; j++) for (int i = 1; i < n - 1; i++) {
			if (w[j][i] <= 0) { im.setRGB(i, j, 0xBDBDBD); continue; }
			double y = h[j][i];
			double dx = (h[j][i + 1] - h[j][i - 1]) / (2 * s), dz = (h[j + 1][i] - h[j - 1][i]) / (2 * s);
			double shade = Math.max(0.35, Math.min(1.25, 0.85 - 0.9 * (dx * 0.7 + dz * 0.7)));
			Color c;
			if (y < SectLand.SEA) { double d = Math.min(1, (SectLand.SEA - y) / 16); c = mix(new Color(0x7EC3E6), new Color(0x1E5A8C), d); shade = 1; }
			else if (lava(lands, x0 - span / 2 + i * s, z0 - span / 2 + j * s, y)) c = new Color(0xE0461A);
			else if (y < 80) c = mix(new Color(0x7FB35A), new Color(0x5E8F3A), (y - SectLand.SEA) / 17);
			else if (y < 120) c = mix(new Color(0x6E7A45), new Color(0x7A6650), (y - 80) / 40);
			else c = mix(new Color(0x6B5D52), new Color(0x3E3A38), Math.min(1, (y - 120) / 60));
			c = mix(new Color(0xBDBDBD), c, Math.min(1, w[j][i] * 1.5));
			im.setRGB(i, j, new Color(clamp(c.getRed() * shade), clamp(c.getGreen() * shade), clamp(c.getBlue() * shade)).getRGB());
		}
		Graphics2D g = im.createGraphics();
		g.setColor(Color.BLACK);
		g.drawString(title + ": " + Math.round(span) + " blocks across; the courts lie within 300 of the middle", 10, 16);
		int r300 = (int) (300 / s); g.setColor(new Color(255, 255, 255, 120)); g.drawOval(n / 2 - r300, n / 2 - r300, 2 * r300, 2 * r300);
		g.dispose();
		javax.imageio.ImageIO.write(im, "png", f);
	}

	/** Lava in an active caldera, a little over its floor. */
	static boolean lava(List<SectLand.Land> lands, double x, double z, double y) {
		for (SectLand.Land l : lands) for (SectLand.Volcano v : l.volcanoes()) {
			if (v.inert()) continue;
			double d = Math.hypot(x - v.x(), z - v.z());
			if (d < v.caldera() * 0.85 && y < SectLand.lavaTop(v) + 1) return true;
		}
		return false;
	}

	static Color mix(Color a, Color b, double t) {
		t = Math.max(0, Math.min(1, t));
		return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
