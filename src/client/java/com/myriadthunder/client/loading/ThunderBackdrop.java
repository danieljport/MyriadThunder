package com.myriadthunder.client.loading;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

/**
 * The loading animation: the thunder peak above the cloud sea, drawn live from a handful of layers.
 *
 * A calm night picture and the painted lightning strike are cross-faded for each bolt; cloud shadow, fog and mist are
 * one tiling noise picture scrolled at several depths; the trees and the stone platform sit on their own layer and
 * move a little more than the peak; distant bolts, sheet lightning, qi motes and leaves are small sprites placed by
 * arithmetic on the clock, so there is nothing to tick or save. tools/loading/preview.py draws the same thing frame
 * for frame, and is the place to try a change first.
 *
 * Everything is measured in the scene's own 3840 by 2160 pixels and fitted to cover the window.
 */
public final class ThunderBackdrop {
	private ThunderBackdrop() {}

	private static final float SW = 3840f, SH = 2160f;

	private static final Identifier CALM = LoadingArt.id("calm"), STRIKE = LoadingArt.id("strike"), FG = LoadingArt.id("fg"),
		FOG_A = LoadingArt.id("fog_a"), FOG_B = LoadingArt.id("fog_b"), GLOW = LoadingArt.id("glow"), MOTE = LoadingArt.id("mote"),
		VIGNETTE = LoadingArt.id("vignette"), LEAF = LoadingArt.id("leaf"), BOLT_A = LoadingArt.id("bolt_a"), BOLT_B = LoadingArt.id("bolt_b"),
		TITLE = LoadingArt.id("title"), CULT_M = LoadingArt.id("cultivator_m"), CULT_F = LoadingArt.id("cultivator_f");

	/** Where the scene stands in time. A session ends when nothing has drawn it for a moment; the next one opens afresh. */
	private static long sessionStart = -1, lastDraw = -1, fullStart = -1, lastFull = -1, lastPlainNanos = 0;
	private static boolean female;
	/** How much of the seated figure shows: it steps aside for a message in the middle of the screen. */
	private static float figLevel = 1f;
	private static long figLast = -1;
	private static float shownProgress;
	private static long lastUi = -1;
	/** For tests and pictures: a fixed time in seconds, or negative for the real clock. */
	public static float freeze = -1f;
	/** For tests: how many frames have drawn the menu scene and the whole loading picture. */
	public static int plainFrames, fullFrames;

	// ------------------------------------------------------------------ arithmetic shared with preview.py

	static float hash01(double n) { double x = Math.sin(n * 127.1 + 311.7) * 43758.5453; return (float) (x - Math.floor(x)); }
	static float smooth(float x) { x = Math.clamp(x, 0f, 1f); return x * x * (3 - 2 * x); }
	static float lerp(float a, float b, float k) { return a + (b - a) * k; }

	static float pulse(float dt, float start, float rise, float fall) {
		float x = dt - start;
		if (x < 0) return 0;
		if (x < rise) return x / rise;
		return (float) Math.exp(-(x - rise) / fall);
	}
	static float envMain(float dt) { return dt < 0 ? 0 : Math.min(1f, Math.max(pulse(dt, 0, 0.04f, 0.09f), Math.max(0.72f * pulse(dt, 0.15f, 0.03f, 0.11f), 0.5f * pulse(dt, 0.33f, 0.04f, 0.35f)))); }
	static float envSide(float dt) { return dt < 0 ? 0 : Math.max(pulse(dt, 0, 0.03f, 0.07f), 0.6f * pulse(dt, 0.12f, 0.03f, 0.18f)); }
	static float envSheet(float dt) { return dt < 0 ? 0 : Math.max(pulse(dt, 0, 0.05f, 0.12f), 0.7f * pulse(dt, 0.2f, 0.05f, 0.2f)); }

	/** A schedule of events: first, period, jitter, salt. */
	private static final float[] MAIN = {1.15f, 9.5f, 3.0f, 7.13f}, SIDE_A = {4.6f, 11.0f, 4.0f, 3.7f}, SIDE_B = {7.9f, 12.5f, 4.0f, 5.3f},
		SHEET_1 = {3.1f, 6.3f, 2.0f, 2.3f}, SHEET_2 = {5.2f, 7.7f, 2.5f, 4.1f};

	/** The latest event at or before t: its index in {@code out[0]} and its time in {@code out[1]}; index -1 when none yet. */
	private static void sched(float t, float[] s, int firstIndex, float[] out) {
		out[0] = -1; out[1] = -1e9f;
		int k0 = (int) Math.floor((t - s[0]) / s[1]);
		for (int k = k0 - 1; k <= k0 + 1; k++) {
			if (k < firstIndex) continue;
			float tk = k == 0 ? s[0] : s[0] + s[1] * k + s[2] * (hash01(k * (double) s[3]) - 0.5f);
			if (tk <= t && tk > out[1]) { out[0] = k; out[1] = tk; }
		}
	}

	// ------------------------------------------------------------------ drawing

	private static final int Q = 1024, UQ = 8192;

	/** One picture into a rectangle given in GUI units (floats), with a part of the texture in 0..1, a tint and a turn about its middle. */
	private static void quad(GuiGraphicsExtractor g, Identifier tex, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float r, float gr, float b, float a, float rot) {
		if (a <= 0.002f) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		if (rot != 0f) {
			float cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
			pose.translate(cx, cy); pose.rotate(rot); pose.translate(-cx, -cy);
		}
		pose.translate(x0, y0);
		pose.scale((x1 - x0) / Q, (y1 - y0) / Q);
		g.blit(RenderPipelines.GUI_TEXTURED, tex, 0, 0, u0 * UQ, v0 * UQ, Q, Q, Math.round((u1 - u0) * UQ), Math.round((v1 - v0) * UQ), UQ, UQ, ARGB.colorFromFloat(Math.min(1f, a), Math.clamp(r, 0f, 1f), Math.clamp(gr, 0f, 1f), Math.clamp(b, 0f, 1f)));
		pose.popMatrix();
	}
	private static void quad(GuiGraphicsExtractor g, Identifier tex, float x0, float y0, float x1, float y1, float r, float gr, float b, float a) { quad(g, tex, x0, y0, x1, y1, 0, 0, 1, 1, r, gr, b, a, 0); }

	/** A view of the scene: zoom about its middle and a slide, both in scene pixels. */
	private record View(float s, float ox, float oy) {
		float x(float sx) { return (sx - SW / 2) * s + ox; }
		float y(float sy) { return (sy - SH / 2) * s + oy; }
	}
	private static View view(float W, float H, float fit, float zoom, float px, float py) { return new View(fit * zoom, W / 2 + px * fit, H / 2 + py * fit); }

	private static void scene(GuiGraphicsExtractor g, View v, Identifier tex, float x0, float y0, float x1, float y1, float u0, float u1, float r, float gr, float b, float a) {
		quad(g, tex, v.x(x0), v.y(y0), v.x(x1), v.y(y1), u0, 0, u1, 1, r, gr, b, a, 0);
	}

	/** Moves the clock on and says how long this session and this run of full screens have lasted. */
	private static void clock(boolean full, float[] out) {
		long now = Util.getMillis();
		if (sessionStart < 0 || now - lastDraw > 1500) {
			sessionStart = now;
			String f = LoadingArt.config().figure;
			female = "female".equals(f) || (!"male".equals(f) && (System.nanoTime() >> 8 & 1) == 1);
		}
		lastDraw = now;
		if (full) {
			if (fullStart < 0 || now - lastFull > 1500) fullStart = now;
			lastFull = now;
		}
		out[0] = (now - sessionStart) / 1000f;
		out[1] = full ? (now - fullStart) / 1000f : -1f;
		out[2] = full && fullStart == sessionStart ? 1f : 0f;
		if (freeze >= 0) { out[0] = freeze; if (full) out[1] = freeze; }
	}

	/** The scene without title or figure, for the title screen and the menus. False while the pictures are not ready. */
	public static boolean plain(GuiGraphicsExtractor g) {
		if (!LoadingArt.usable() || !LoadingArt.ready()) return false;
		draw(g, false, 1f, false);
		lastPlainNanos = System.nanoTime();
		return true;
	}

	/** True when the plain scene was drawn a moment ago in this same frame (the title screen under a fading overlay). */
	public static boolean plainJustDrawn() { return System.nanoTime() - lastPlainNanos < 4_000_000L; }

	/**
	 * The whole loading picture: scene, seated cultivator and title. Black until the pictures are ready.
	 * @param alpha    for an overlay fading in or out over a screen
	 * @param extras   draw only the figure and the title, over a plain scene already drawn this frame
	 */
	public static void full(GuiGraphicsExtractor g, float alpha, boolean extras) { full(g, alpha, extras, true); }

	/** As above; {@code figure} false leaves the middle of the picture free (a message box stands there). */
	public static void full(GuiGraphicsExtractor g, float alpha, boolean extras, boolean figure) {
		if (!LoadingArt.ready()) {
			if (!extras) g.fill(0, 0, g.guiWidth(), g.guiHeight(), ARGB.colorFromFloat(alpha, 0, 0, 0));
			return;
		}
		long now = Util.getMillis();
		float want = figure ? 1f : 0f;
		if (figLast < 0 || now - figLast > 1500) figLevel = want;
		else figLevel += Math.clamp(want - figLevel, -(now - figLast) / 400f, (now - figLast) / 400f);
		figLast = now;
		draw(g, true, alpha, extras);
	}

	private static void draw(GuiGraphicsExtractor g, boolean full, float al, boolean extras) {
		float[] c = new float[3];
		clock(full, c);
		float t = c[0], tf = c[1];
		if (full) fullFrames++; else plainFrames++;
		boolean fresh = c[2] > 0;
		float W = g.guiWidth(), H = g.guiHeight();
		float fit = Math.max(W / SW, H / SH);

		// the bolts on the peak: the opening strike of a loading screen, then a loose schedule
		float[] ev = new float[2];
		sched(t, MAIN, 1, ev);
		float F = ev[0] >= 0 ? envMain(t - ev[1]) : 0f, dtStrike = ev[0] >= 0 ? t - ev[1] : 99f;
		if (full && tf >= MAIN[0]) {
			float fi = envMain(tf - MAIN[0]);
			if (tf - MAIN[0] < dtStrike) dtStrike = tf - MAIN[0];
			F = Math.max(F, fi);
		}

		float push = 1f - (float) Math.exp(-t / 6.0);
		float zb = 1.040f - 0.018f * push + 0.003f * (float) Math.sin(t * 0.21f), zf = zb + 0.040f - 0.018f * push;
		float shake = dtStrike < 0.6f ? (float) Math.exp(-dtStrike * 9) * 7f : 0f;
		float panx = 14f * (float) Math.sin(t * 0.13f) + shake * (float) Math.sin(dtStrike * 90f);
		float pany = 5f * (float) Math.sin(t * 0.17f + 1f) + shake * (float) Math.cos(dtStrike * 77f);
		View bg = view(W, H, fit, zb, panx, pany), mid = view(W, H, fit, lerp(zb, zf, 0.35f), panx * 1.5f, pany * 1.3f),
			mid2 = view(W, H, fit, lerp(zb, zf, 0.6f), panx * 1.9f, pany * 1.6f), fgv = view(W, H, fit, zf, panx * 2.4f, pany * 2.0f),
			near = view(W, H, fit, zf + 0.02f, panx * 3.0f, pany * 2.4f);

		// the figure sits on the platform; on very wide windows it moves back and shrinks so the bar stays clear
		float fs = fit * 1.07f;
		String figure = LoadingArt.config().figure;
		boolean showFigure = full && !"none".equals(figure) && figLevel > 0.004f;
		Identifier cult = female ? CULT_F : CULT_M;
		float ch = Math.min(500f, 0.25f * H / fs) * (1f + 0.006f * (float) Math.sin(t * 1.6f)), cw = ch * LoadingArt.aspect(female ? "cultivator_f" : "cultivator_m");
		float by = Math.max(1610f, Math.min(1750f, 1080f + 0.335f * H / fs));
		float breath = 0.5f + 0.5f * (float) Math.sin(t * 1.6f);
		float figA = full ? al * smooth(tf / 0.6f) * smooth(figLevel) : 0f;
		float fgr = lerp(0.56f, 1f, F), fgb = lerp(0.70f, 1f, F);

		if (!extras) {
			scene(g, bg, CALM, 0, 0, SW, SH, 0, 1, 1, 1, 1, al);
			scene(g, bg, STRIKE, 0, 0, SW, SH, 0, 1, 1, 1, 1, al * F);
			float fogR = lerp(0.60f, 1f, F), fogB = lerp(0.80f, 1f, F);
			scene(g, bg, FOG_B, -200, -150, 4040, 850, t * 0.004f, t * 0.004f + 1.1f, 0.05f, 0.03f, 0.12f, al * 0.50f * (1 - 0.6f * F));
			scene(g, bg, FOG_A, -200, 100, 4040, 1000, 0.37f + t * 0.007f, 0.37f + t * 0.007f + 1.6f, 0.05f, 0.03f, 0.12f, al * 0.30f * (1 - 0.6f * F));
			sheet(g, bg, t, 1500, 180, 1500, 600, SHEET_1, 0.50f * al, ev);
			sheet(g, bg, t, 2900, 330, 1300, 520, SHEET_2, 0.45f * al, ev);
			side(g, bg, t, BOLT_A, 1110, 380, 300, 480, SIDE_A, al, ev);
			side(g, bg, t, BOLT_B, 2560, 420, 300, 470, SIDE_B, al, ev);
			scene(g, mid, FOG_A, -200, 860, 4040, 1560, t * 0.010f, t * 0.010f + 1.25f, fogR, fogR, fogB, al * 0.55f);
			scene(g, mid2, FOG_B, -200, 1000, 4040, 1640, 0.5f + t * 0.017f, 0.5f + t * 0.017f + 0.9f, fogR, fogR, fogB, al * 0.45f);
			scene(g, fgv, FG, 0, 0, SW, SH, 0, 1, fgr, fgr, fgb, al);
		}
		if (showFigure) {
			quad(g, GLOW, fgv.x(1920 - cw * 0.85f), fgv.y(by - ch * 0.22f), fgv.x(1920 + cw * 0.85f), fgv.y(by + ch * 0.10f), 0, 0, 0, 0.55f * figA);
			quad(g, GLOW, fgv.x(1920 - cw * 1.1f), fgv.y(by - ch * 1.05f), fgv.x(1920 + cw * 1.1f), fgv.y(by + ch * 0.25f), 1.0f, 0.80f, 0.42f, (0.16f + 0.12f * breath) * figA);
			quad(g, cult, fgv.x(1920 - cw / 2), fgv.y(by - ch), fgv.x(1920 + cw / 2), fgv.y(by), lerp(0.80f, 1f, F), lerp(0.78f, 1f, F), lerp(0.90f, 1f, F), figA);
		}
		if (!extras) {
			scene(g, near, FOG_A, -200, 1500, 4040, 2260, 0.2f + t * 0.028f, 0.2f + t * 0.028f + 0.7f, lerp(0.5f, 0.95f, F), lerp(0.5f, 0.95f, F), lerp(0.68f, 1f, F), al * 0.22f);
			float u = H / 1080f;
			for (int i = 0; i < 6; i++) {
				float h1 = hash01(i * 1.91 + 0.2), h2 = hash01(i * 3.17 + 0.6), h3 = hash01(i * 4.73 + 0.4), h4 = hash01(i * 6.31 + 0.8);
				float life = 7 + 5 * h2, ph = t / life + h1, uu = ph - (float) Math.floor(ph);
				float x = (1.08f - uu * 1.25f) * W, y = ((0.15f + 0.6f * h3) + 0.06f * (float) Math.sin(uu * 9 + i) + 0.12f * uu) * H, sz = (14 + 12 * h4) * u;
				float a = Math.min(1f, Math.min(6 * uu, 6 * (1 - uu))) * 0.9f;
				quad(g, LEAF, x - sz, y - sz, x + sz, y + sz, 0, 0, 1, 1, lerp(0.5f, 1f, F), lerp(0.5f, 1f, F), lerp(0.62f, 1f, F), al * a, t * (1.5f + 2 * h4) + i);
			}
			for (int i = 0; i < 34; i++) {
				float h1 = hash01(i * 1.37 + 0.11), h2 = hash01(i * 2.71 + 0.53), h3 = hash01(i * 4.19 + 0.97), h4 = hash01(i * 5.93 + 0.31);
				float life = 9 + 8 * h2, ph = t / life + h1, cyc = (float) Math.floor(ph), uu = ph - cyc;
				float xb = h3 + 0.37f * cyc; xb -= (float) Math.floor(xb);
				float x = (xb + 0.025f * (float) Math.sin(t * 0.5f + i * 1.7f) + 0.03f * (uu - 0.5f)) * W, y = (1.02f - uu * (0.75f + 0.3f * h4)) * H, sz = (5 + 11 * h4) * u * 2;
				float a = (float) Math.pow(Math.sin(Math.PI * uu), 0.7) * (0.55f + 0.45f * (float) Math.sin(t * (1.3f + 2 * h1) + i)) * 0.85f;
				if (h2 > 0.72f) quad(g, MOTE, x - sz, y - sz, x + sz, y + sz, 1f, 0.86f, 0.55f, al * a);
				else quad(g, MOTE, x - sz, y - sz, x + sz, y + sz, 0.80f, 0.72f, 1.0f, al * a);
			}
			float veil = 0.20f * F * F * F * al;
			if (veil > 0.002f) g.fill(0, 0, (int) W, (int) H, ARGB.colorFromFloat(veil, 0.86f, 0.80f, 1.0f));
			quad(g, VIGNETTE, 0, 0, W, H, 0, 0, 0, 0.55f * al);
		}
		if (full) {
			float a = smooth((tf - 1.35f) / 1.0f);
			if (a > 0) {
				float tw = Math.min(W * 0.56f, H * 1.05f) * (1.05f - 0.05f * a), th = tw * 720f / 2400f, cx = W / 2, cy = H * 0.155f;
				quad(g, TITLE, cx - tw / 2, cy - th * 229f / 720f, cx + tw / 2, cy + th * (1 - 229f / 720f), 1, 1, 1, a * al);
			}
			if (fresh && !extras) {
				float black = (1 - smooth(tf / 0.7f)) * al;
				if (black > 0.002f) g.fill(0, 0, (int) W, (int) H, ARGB.colorFromFloat(black, 0, 0, 0));
			}
		}
	}

	private static void sheet(GuiGraphicsExtractor g, View v, float t, float cx, float cy, float w, float h, float[] s, float amp, float[] ev) {
		sched(t, s, 0, ev);
		if (ev[0] < 0) return;
		float e = envSheet(t - ev[1]), jx = (hash01(ev[0] * 9.1 + s[3]) - 0.5f) * 500;
		quad(g, GLOW, v.x(cx + jx - w / 2), v.y(cy - h / 2), v.x(cx + jx + w / 2), v.y(cy + h / 2), 0.74f, 0.62f, 1.0f, amp * e);
	}

	private static void side(GuiGraphicsExtractor g, View v, float t, Identifier tex, float x, float y, float w, float h, float[] s, float al, float[] ev) {
		sched(t, s, 0, ev);
		if (ev[0] < 0) return;
		float e = envSide(t - ev[1]);
		if (e <= 0.004f) return;
		float jx = (hash01(ev[0] * 6.7 + s[3]) - 0.5f) * 130;
		boolean flip = hash01(ev[0] * 1.9 + s[3]) > 0.5f;
		quad(g, GLOW, v.x(x + jx + w / 2 - 700), v.y(y - 330), v.x(x + jx + w / 2 + 700), v.y(y + 370), 0.74f, 0.62f, 1.0f, 0.5f * e * al);
		quad(g, tex, v.x(x + jx), v.y(y), v.x(x + jx + w), v.y(y + h), flip ? 1 : 0, 0, flip ? 0 : 1, 1, 1, 1, 1, Math.min(1f, e * 1.2f) * al, 0);
	}

	// ------------------------------------------------------------------ the bar and its words

	private static final String[] TIPS = {
		"Thunder tempers what it does not break.",
		"Qi gathers where the mind is still.",
		"A firm foundation outlasts a swift ascent.",
		"The heart demon wears your own face.",
		"Every tribulation survived is a step towards heaven.",
		"Even a master began as a mortal.",
		"Brew with patience and the furnace repays you.",
		"The martial path asks for sweat before it gives strength.",
		"Where a vein runs rich, cultivation quickens.",
		"A sect gives shelter and asks loyalty in return.",
	};
	public static int tipCount() { return TIPS.length; }
	public static String tipKey(int i) { return "myriadthunder.loading.tip." + i; }
	public static String tipText(int i) { return TIPS[i]; }

	/**
	 * The progress bar, with words when a font is given (there is none to trust while the game is still starting).
	 * @param progress 0..1, or negative for a bar that only glows
	 */
	public static void bar(GuiGraphicsExtractor g, Font font, float progress, Component status, boolean tips, float alpha) {
		if (alpha <= 0.01f || !LoadingArt.ready()) return;
		long now = Util.getMillis();
		if (lastUi < 0 || now - lastUi > 1500 || progress < shownProgress - 0.3f) shownProgress = Math.max(0, progress);
		else if (progress >= 0) shownProgress += (progress - shownProgress) * (1f - (float) Math.exp(-(now - lastUi) / 1000f * 8f));
		lastUi = now;
		float W = g.guiWidth(), H = g.guiHeight();
		float bw = W * 0.34f, x0 = W / 2 - bw / 2, y = H * 0.905f, th = Math.max(1f, H / 360f);
		// on a very wide window the platform, and so the figure, stands lower: the bar and its words move down to clear it
		float drop = 0f;
		if (font != null && status != null && !"none".equals(LoadingArt.config().figure)) {
			float fit = Math.max(W / SW, H / SH), fs = fit * 1.07f;
			float base = H / 2 + (Math.max(1610f, Math.min(1750f, 1080f + 0.335f * H / fs)) - 1080f) * fs;
			drop = Math.clamp(base + 4f - (y - th - 12f), 0f, H * 0.03f);
			y += drop;
		}
		float p = progress < 0 ? 0f : Math.clamp(shownProgress, 0f, 1f);
		fillf(g, x0, y - th / 2, x0 + bw, y + th / 2, 1, 1, 1, 0.18f * alpha);
		if (p > 0) fillf(g, x0, y - th / 2, x0 + bw * p, y + th / 2, 0.98f, 0.84f, 0.46f, 0.95f * alpha);
		float gl = th * 7, hx = x0 + bw * p;
		if (progress >= 0) quad(g, GLOW, hx - gl * 1.6f, y - gl, hx + gl * 1.6f, y + gl, 1f, 0.93f, 0.70f, 0.9f * alpha);
		if (font == null) return;
		int a8 = Math.round(alpha * 255);
		if (a8 < 8) return;
		if (status != null) g.centeredText(font, status, (int) (W / 2), (int) (y - th - 12), a8 << 24 | 0xEDE6FF);
		if (progress >= 0) g.text(font, (int) (p * 100) + "%", (int) (x0 + bw + 6), (int) (y - 4), a8 << 24 | 0xFAD675);
		if (tips) {
			float tt = (now - Math.max(0, fullStart)) / 1000f / 6f;
			int cyc = (int) Math.floor(tt);
			float fr = tt - cyc, ta = Math.min(1f, Math.min(fr * 8, (1 - fr) * 8));
			int i = Math.floorMod(cyc + (int) (fullStart / 1000 % TIPS.length), TIPS.length);
			int ta8 = Math.round(alpha * ta * 255);
			if (ta8 >= 8) g.centeredText(font, Component.translatableWithFallback(tipKey(i), TIPS[i]), (int) (W / 2), (int) (H * 0.94f + drop), ta8 << 24 | 0xC7BDEB);
		}
	}

	/** A filled rectangle at float positions, so a thin bar is the same on every GUI scale. */
	private static void fillf(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float r, float gr, float b, float a) {
		if (a <= 0.002f || x1 <= x0) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x0, y0);
		pose.scale((x1 - x0) / Q, (y1 - y0) / Q);
		g.fill(0, 0, Q, Q, ARGB.colorFromFloat(a, r, gr, b));
		pose.popMatrix();
	}
}
