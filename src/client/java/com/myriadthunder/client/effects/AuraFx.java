package com.myriadthunder.client.effects;

import com.myriadthunder.AuraSync;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.fx.AuraSpec;
import com.myriadthunder.core.fx.FxReach;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

/**
 * 2.5.1.13: the cultivation aura, drawn each frame by a hook on the effects engine, one effect per body that carries an
 * aura (AuraSync.AURA_V). Ported from the approved design (graphics-2.5 viewer, stage.js buildCult and buildMart, aura v10,
 * Daniel 2026-11-23 "what I want"): one form per realm, each the last transformed; the foundation is a slim ring at the
 * waist shown by the ring setting; Laws are trigrams on the ring; the martial path is the body's own form (its films are
 * drawn on the model by AuraFilmLayer); a dual cultivator has one aura (both forms round one centre and one heartbeat).
 *
 * How much shows is the state: idle a faint haze only (concealed until released, Daniel 2026-11-19), a fight a dimmed aura
 * with nothing drawn in, cultivation the full aura with qi drawn in, a release the full aura with pressure waves. For the
 * owner in first person it fades to a trace, so it never blocks the view.
 */
public final class AuraFx {
	private AuraFx() {}

	static final String KEY = "aura";

	/** Seasons of the Heavenly Circle: colour, character strip. */
	static final int[] SEASON = {0x7ed36a, 0xff6a4a, 0xf2a64a, 0xe8f0ff};
	static final String[] SEASON_HAN = {"han_spring", "han_summer", "han_autumn", "han_winter"};
	/** The Earthly Bearings: east, south, west, north. */
	static final int[] AXIS = {0x5ad0b0, 0xff6a4a, 0xf0f0f8, 0x7a8ae0};
	static final String[] TRI = {"li", "kun", "dui", "qian", "kan", "gen", "zhen", "xun"};
	/** Later-heaven bearing of each trigram on the ring (degrees, li in front). */
	static final int[] TRI_ANG = {90, 135, 180, 225, 270, 315, 0, 45};
	static final int[] TRI_COL = {0xff9a5a, 0xd4a464, 0xbfe3ff, 0xfff2c4, 0x6cb8ff, 0xe0d0b0, 0xb49cff, 0x9af0c8};
	static final String[] CORE = {"cracked", "mortal", "golden", "jade", "purple", "nineturn"};
	static final int[] CORE_COL = {0x9a8a7a, 0xd8d0c0, 0xf2c76b, 0x9af0c8, 0xc890ff, 0xfff2c4};
	static final int BLOOD = 0xc83228, GANG = 0xf2c76b;
	/** Qi taken in per second while cultivating, by realm (Daniel 2026-11-23); drawn as this many motes on screen. */
	static final int[] QI_IN = {40, 55, 70, 85, 100, 115, 130, 145, 160, 175, 190, 205};

	/** The aura effect of one body; it ends when the body or its aura goes. */
	public static FxEffect of(Entity e) {
		FxEffect fx = new FxEffect();
		fx.owner = e.getId(); fx.key = KEY;
		fx.centre = FxPos.on(e, 0.5f, 0, 0, 0);
		fx.radius = 4;
		Minecraft mc = Minecraft.getInstance();
		fx.priority = e == mc.player ? 3 : 1;   // your own aura is never dropped by the cap
		State st = new State(e.getId());
		fx.hook = (d, f, t, partial) -> st.draw(d, f, partial);
		return fx;
	}

	static final class State {
		final int id;
		String text;
		AuraSpec a;
		float since;   // when the state last changed (game seconds), for fades
		int lastState = -1;
		State(int id) { this.id = id; }

		boolean draw(FxDraw d, FxEffect fx, float partial) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null) return false;
			Entity e = mc.level.getEntity(id);
			if (e == null || e.isRemoved()) return false;
			// a sect member past the server's reach keeps a stale aura: stop it (Fable audit 7)
			Entity cam = mc.getCameraEntity();
			if (!(e instanceof net.minecraft.world.entity.player.Player) && cam != null && e.distanceToSqr(cam) > (AuraSync.NPC_REACH + 4) * (AuraSync.NPC_REACH + 4)) return false;
			String v = e.getAttached(AuraSync.AURA_V);
			if (v == null) return false;
			if (!v.equals(text)) { text = v; a = AuraSpec.decode(v); }
			if (a == null || e.isInvisible()) return true;
			float now = (float) FxEngine.now();
			if (a.state != lastState) { lastState = a.state; since = now; }
			double x = lerp(partial, e.xo, e.getX()), y = lerp(partial, e.yo, e.getY()), z = lerp(partial, e.zo, e.getZ());
			float yaw = (float) Math.toRadians(e instanceof LivingEntity le ? le.yBodyRot : e.getYRot());
			boolean first = e == mc.getCameraEntity() && mc.options.getCameraType() == CameraType.FIRST_PERSON;
			Body b = new Body(d, a, x, y, z, e.getBbHeight(), yaw, now + (id % 97) * 0.37f, first);
			fx.radius = b.reach();
			b.draw();
			return true;
		}
	}

	static double lerp(float p, double a, double b) { return a + (b - a) * p; }

	/** One frame of one aura. */
	static final class Body {
		final FxDraw d; final AuraSpec a;
		final double x, y, z, h, B, cy;
		final float yaw, t, S, k;
		final int col, light;
		final boolean full, ringOn, first;

		Body(FxDraw d, AuraSpec a, double x, double y, double z, double h, float yaw, float t, boolean first) {
			this.d = d; this.a = a; this.x = x; this.y = y; this.z = z; this.h = h; this.yaw = yaw; this.t = t; this.first = first;
			B = y + h * 0.5; cy = y + h;
			S = (float) (1 + 0.12 * a.tau());   // aura scale (design rule 3)
			col = colour(a.element()); light = FxData.mix(col, 0xffffff, 0.45);
			// how much shows: the state, then a trace for the owner in first person
			float kk = a.state == AuraSpec.IDLE ? 0 : a.state == AuraSpec.FIGHTING ? 0.5f : 1;
			if (first) kk *= 0.2f;
			k = kk;
			full = a.state == AuraSpec.CULTIVATING || a.state == AuraSpec.RELEASED;
			FxSettings.Ring rs = FxSettings.ring();
			ringOn = a.r >= 2 && a.cult() && (rs == FxSettings.Ring.ALWAYS ? a.state != AuraSpec.IDLE : rs == FxSettings.Ring.RELEASE && a.state == AuraSpec.RELEASED);
		}

		float reach() { return 3 * S + 1; }

		static int colour(String el) {
			if ("martial".equals(el)) return BLOOD;
			if ("taiji".equals(el)) return 0xf4f1ea;
			for (Data.Element e : Data.Element.values()) if (e.name().toLowerCase(Locale.ROOT).equals(el)) return e.color;
			return 0xbfe8ff;
		}

		FxStrips.Strip st(String n) { return FxStrips.get(n); }
		String mote() { String m = "mote_" + a.element(); return FxStrips.has(m) ? m : "ascension_mote"; }
		/** The heart: one beat a second, shared by every part (dual: one heartbeat). */
		float beat() { float u = (t % 1f); return u < 0.15f ? (float) Math.sin(Math.PI * u / 0.15f) : 0; }

		void draw() {
			// idle: concealed, only the faintest haze of the element (Daniel 2026-11-19)
			float haze = a.state == AuraSpec.IDLE ? 0.10f : 0.16f;
			if (!first) d.billboard(st("dot_soft"), 0, x, B, z, 1.4f, 0, col, haze, false, false);   // none for the owner in first person (Fable audit 5)
			if (k <= 0) return;
			// your own aura in first person: only a trace on the ground, so nothing comes between you and the world
			if (first) { if (a.state == AuraSpec.RELEASED) pressure(); return; }
			if (a.cult()) cult();
			if (a.martial()) mart();
			if (ringOn) foundation();
			if (a.state == AuraSpec.RELEASED) pressure();
		}

		/* ---------------------------------------------------------------- cultivation forms */

		void heart(float s0) {
			float s = s0 * (1 + 0.08f * (float) Math.sin(t * 2) + 0.35f * beat());
			int c = a.dual() ? FxData.mix(light, BLOOD, 0.35) : light;
			d.billboard(st("dot_soft"), 0, x, B, z, s * 2.2f, 0, c, 0.6f * k, false, false);
		}

		/** Qi drawn in: motes from the world turn to the root's colour as they spiral in (the foundation's tint, QI_TINT). */
		void inflow(int rate, float r0, boolean spiral) {
			if (!full || first) return;
			int n = Math.max(6, Math.min(40, rate / 4));
			FxStrips.Strip m = st(mote());
			float R = r0 * S;
			for (int i = 0; i < n; i++) {
				float u = ((t * 0.55f) + i / (float) n) % 1f, th = i * 2.399f + (spiral ? u * 3.5f : 0);
				float rr = R * (1 - u), yy = (float) (B + (1 - u) * ((i % 5) * 0.35f - 0.4f));
				int c = FxData.mix(i % 3 == 0 ? 0xffffff : AXIS[i % 4], col, Math.min(1, u * (1.2f + 0.15f * Math.max(0, a.grade))));
				d.billboard(m, (t * 6 + i) % Math.max(1, m == null ? 1 : m.n()), x + Math.cos(th) * rr, yy, z + Math.sin(th) * rr, 0.22f * (1 - 0.4f * u), 0, c, 0.85f * k * (float) Math.sin(Math.PI * u), false, false);
			}
		}

		void cult() {
			int r = Math.min(11, a.r);
			switch (r) {
				case 0 -> { heart(0.35f); inflow(QI_IN[0], 2.6f, false); }
				case 1 -> {   // the motes circle: an orbit at the waist with a star for each star refined
					heart(0.3f);
					int lit = Math.max(1, Math.min(14, a.j + 1));
					float spin = t * 0.6f;
					d.ring(st("ring_soft"), 0, x, B, z, 0.93f, 0.97f, spin, 48, 1, 0, col, 0.35f * k);
					for (int i = 0; i < lit; i++) {
						double th = spin + i * Math.PI * 2 / lit;
						d.billboard(st("refining_star_grey"), (t * 5 + i * 0.7f) % 4 + 1, x + Math.cos(th) * 0.95, B, z + Math.sin(th) * 0.95, 0.36f, 0, light, 0.95f * k, false, false);
					}
					inflow(QI_IN[1], 2.5f, true);
				}
				case 2 -> { heart(0.4f); inflow(QI_IN[2], 2.2f, true); }
				case 3 -> core();
				case 4 -> soul();
				case 5 -> heavenly();
				case 6 -> axes();
				case 7 -> integration();
				case 8 -> shattering();
				case 9 -> vessel();
				case 10 -> quasi();
				default -> immortal();
			}
		}

		/** Core Formation: the core breathes, in-breath shells close in, out-breath rays and sparks (2.8 s a breath). */
		void core() {
			int ci = Math.max(0, Math.min(5, a.core < 0 ? 1 : a.core));
			int cc = CORE_COL[ci], cl = FxData.mix(cc, 0xffffff, 0.35);
			float P = 2.8f, PRESS = 0.62f, u = (t % P) / P;
			inflow(QI_IN[3] / 2, 2.0f, true);
			float coreS;
			if (u < PRESS) {
				float p = u / PRESS, f = (float) Math.sin(Math.PI * p);
				for (int i = 0; i < 3; i++) { float v = (p * 1.5f + i / 3f) % 1; d.billboard(st("ring_soft"), 0, x, B, z, 0.24f + 1.5f * (1 - v), 0, cl, Math.min(1, 1.1f * v * f) * k * 0.8f, false, false); }
				coreS = 0.6f - 0.16f * p;
			} else {
				float o = (u - PRESS) / (1 - PRESS), f = (float) Math.sin(Math.PI * o);
				d.billboard(st("rays_soft"), 0, x, B, z, 1.4f + 1.4f * o, t * 0.15f, cl, 0.9f * f * k, false, false);
				coreS = 0.44f + 0.4f * f;
			}
			coreS += 0.25f * beat();
			d.billboard(st("dot_soft"), 0, x, B, z, coreS * 2, 0, cc, 0.6f * k, false, false);
			FxStrips.Strip cs = st("core_" + CORE[ci] + "_flow");
			d.billboard(cs, (t * 8) % (cs == null ? 1 : cs.n()), x, B, z, 0.42f, 0, 0xffffff, k, false, false);
			for (int i = 0; i < 14; i++) {
				double th = t * 1.4 + i * Math.PI * 2 / 14;
				d.billboard(st("spark_px"), (t * 6 + i) % 4, x + Math.cos(th) * 0.34, B + Math.sin(th) * 0.34 * 0.4, z + Math.sin(th) * 0.34, 0.1f, 0, cl, 0.9f * k, false, false);
			}
		}

		/** Nascent Soul: the core rises to the crown and opens; the infant sits in its light, a thread to the dantian. */
		void soul() {
			double c0 = cy + 0.3, by = Math.sin(t * 1.5) * 0.04;
			d.billboard(st("dot_soft"), 0, x, c0, z, 1.0f, 0, col, 0.45f * k, false, false);
			FxStrips.Strip ns = st("nascent_soul");
			d.billboard(ns, Math.max(0, a.soul) % Math.max(1, ns == null ? 1 : ns.n()), x, c0 + 0.05 + by, z, 0.62f, 0, light, 0.95f * k, true, false);
			float sp = t * 0.5f, fx = (float) Math.cos(yaw), fz = (float) Math.sin(yaw);
			for (int i = 0; i < 14; i++) {
				double th = sp + i * Math.PI * 2 / 14, u = Math.cos(th) * 0.34, v = Math.sin(th) * 0.34;
				d.billboard(st("spark_px"), 2, x + fx * u + Math.sin(yaw) * 0.14, c0 + 0.1 + v, z + fz * u - Math.cos(yaw) * 0.14, 0.09f, 0, light, 0.9f * k, false, false);
			}
			if (full) d.beam(st("dot_soft"), 0, x, B, z, x, c0, z, 0.08f, col, 0.5f * k);
			heart(0.25f);
		}

		/** The Heavenly Circle: four arcs over the head, one per season; built parts bright, the rest faint outlines. */
		void halo(int built, int bright, float spin) {
			double hy = cy + 0.38; float Rh = 0.42f;
			for (int i = 0; i < 4; i++) {
				boolean on = i < built;
				float al = (i == bright ? 0.95f : on ? 0.6f : 0.18f) * k;
				for (int s = 0; s < 8; s++) {   // the arc as a run of glows
					double th = spin + i * Math.PI / 2 + 0.11 + s * (Math.PI / 2 - 0.22) / 7;
					d.billboard(st("dot_soft"), 0, x + Math.cos(th) * Rh, hy, z + Math.sin(th) * Rh, on ? 0.12f : 0.06f, 0, SEASON[i], al, false, false);
				}
				double mid = spin + i * Math.PI / 2 + Math.PI / 4;
				d.billboard(st(SEASON_HAN[i]), 0, x + Math.cos(mid) * Rh, hy + 0.13, z + Math.sin(mid) * Rh, 0.24f, 0, SEASON[i], (i == bright ? 0.95f : on ? 0.45f : 0.15f) * k, false, false);
			}
		}

		/** Season motes drifting down round the body. */
		void seasonFall(int si) {
			if (!full || first) return;
			for (int i = 0; i < 10; i++) {
				float u = ((t * 0.3f) + i / 10f) % 1f; double th = i * 2.1 + t * 0.1, rr = 0.4 + (i % 4) * 0.25;
				d.billboard(st("spark_px"), 1, x + Math.cos(th) * rr, cy + 0.4 - u * (h + 0.4), z + Math.sin(th) * rr, 0.12f, 0, SEASON[si], 0.7f * k * (float) Math.sin(Math.PI * u), false, false);
			}
		}

		void heavenly() {
			int hb = Math.max(1, Math.min(4, a.j * 4 / 10 + 1)), si = hb - 1;
			halo(hb, si, t * 0.25f);
			// the Nascent Soul ages with the seasons: a youth above the head, a double at its peak, old and lifting, flickering
			float op = si == 3 ? ((int) (t * 7) % 3 == 0 ? 0.05f : 0.18f) : new float[]{0.32f, 0.2f, 0.17f}[si];
			double sy = new double[]{cy + 0.15, y + h * 0.5, y + h * 0.5 + 0.14, y + h * 0.5 + 0.28}[si];
			float ss = si == 0 ? 0.5f : 1.9f;
			int sc = FxData.mix(light, new int[]{0xffffff, 0xfff2c4, 0xc8b8a0, 0xe8f0ff}[si], 0.4);
			FxStrips.Strip ns = st("nascent_soul");
			d.billboard(ns, Math.max(0, a.soul) % Math.max(1, ns == null ? 1 : ns.n()), x, sy, z, ss * (si == 0 ? 1 : (float) h / 1.8f), 0, sc, op * k, true, false);
			seasonFall(si);
			heart(0.3f);
		}

		void axes() {
			int n = Math.max(0, Math.min(4, a.j * 5 / 10));
			int si = (int) (t / 4) % 4;
			halo(4, si, t * 0.12f);
			float Rb = 1.4f * Math.min(S, 1.8f);
			for (int i = 0; i < 4; i++) {
				double an = Math.toRadians(i * 90);
				double ax = x + Math.cos(an) * Rb, az = z + Math.sin(an) * Rb;
				if (i >= n) { d.flat(st("ring_soft"), 0, ax, y + 0.03, az, 0.32f, 0.32f, 0, 0, AXIS[i], 0.25f * k); continue; }
				double sy = B + 0.35 + Math.sin(t * 1.3 + i * 1.6) * 0.05;
				d.billboard(st("nascent_soul"), 0, ax, sy, az, 0.5f, 0, AXIS[i], 0.95f * k, true, false);
				d.billboard(st("ring_soft"), 0, ax, sy, az, 0.7f, 0, AXIS[i], 0.3f * k, false, false);
				d.beam(st("dot_soft"), 0, ax, y + 0.05, az, ax, y + 1.85, az, 0.04f, AXIS[i], 0.45f * k);
				d.beam(st("dot_soft"), 0, ax, sy, az, x, B + 0.35, z, 0.03f, AXIS[i], 0.22f * k);
				int j = (i + 1) % 4;
				if (j < n) {
					double bn = Math.toRadians(j * 90);
					d.beam(st("dot_soft"), 0, ax, y + 0.04, az, x + Math.cos(bn) * Rb, y + 0.04, z + Math.sin(bn) * Rb, 0.04f, FxData.mix(AXIS[i], AXIS[j], 0.5), 0.45f * k);
				}
			}
			if (n == 4) d.billboard(st("world_sphere"), (t * 4) % Math.max(1, nOf("world_sphere")), x, B + 0.35, z, 0.34f, 0, 0xffffff, 0.95f * k, false, false);
			else d.billboard(st("dot_soft"), 0, x, B + 0.35, z, 0.6f, 0, light, (0.15f + 0.12f * n) * k, false, false);
			seasonFall(si);
			heart(0.3f);
		}

		int nOf(String strip) { FxStrips.Strip s = st(strip); return s == null ? 1 : s.n(); }

		/** Integration: heaven round and earth square as a coin over the head; the world lies on the skin (AuraFilmLayer). */
		void integration() {
			int si = (int) (t / 4) % 4;
			float hs = t * 0.12f;
			halo(4, si, hs);
			double hy = cy + 0.38; float Rs = 0.42f * 0.74f, sq = -t * 0.32f;
			for (int i = 0; i < 4; i++) {
				double a0 = sq + i * Math.PI / 2, a1 = sq + (i + 1) * Math.PI / 2;
				d.beam(st("dot_soft"), 0, x + Math.cos(a0) * Rs, hy, z + Math.sin(a0) * Rs, x + Math.cos(a1) * Rs, hy, z + Math.sin(a1) * Rs, 0.05f, FxData.mix(AXIS[i], AXIS[(i + 1) % 4], 0.5), 0.85f * k);
			}
			// the axes climb the spine as one line of light
			double bx = -Math.sin(yaw) * -0.17, bz = Math.cos(yaw) * -0.17;
			for (int i = 0; i < 4; i++) {
				float p = (t * 0.35f + i / 4f) % 1;
				d.billboard(st("dot_soft"), 0, x + bx, y + h * (0.4 + 0.45 * p), z + bz, 0.17f, 0, FxData.mix(AXIS[i], 0xffffff, p), 0.9f * k * (float) Math.sin(Math.PI * p), false, false);
			}
			// every 4.5 s a faint circle and square spread over the ground
			float w = (t % 4.5f) / 3.4f;
			if (w < 1 && full) {
				float sc = 0.7f + 2.1f * w, fade = Math.min(1, w * 13) * (1 - w);
				d.flat(st("ring_soft"), 0, x, y + 0.04, z, 2 * sc, 2 * sc, 0, 0, 0xffffff, 0.3f * fade * k);
				for (int i = 0; i < 4; i++) {
					double a0 = hs + sq + i * Math.PI / 2, a1 = a0 + Math.PI / 2; float R = 0.74f * sc;
					d.beam(st("dot_soft"), 0, x + Math.cos(a0) * R, y + 0.05, z + Math.sin(a0) * R, x + Math.cos(a1) * R, y + 0.05, z + Math.sin(a1) * R, 0.04f, FxData.mix(AXIS[i], AXIS[(i + 1) % 4], 0.5), 0.5f * fade * k);
				}
			}
			heart(0.3f);
		}

		/** Star Shattering: shards drift up from the broken world and set into a crown of nine stars. */
		void shattering() {
			double crownY = cy + 0.9;
			float spin = t * 0.2f;
			double[] px = new double[9], pz = new double[9], py = new double[9];
			for (int i = 0; i < 9; i++) {
				double an = spin + i * Math.PI * 2 / 9, R = (1.2 + (i % 3) * 0.25) * Math.min(S, 1.6);
				px[i] = x + Math.cos(an) * R; pz[i] = z + Math.sin(an) * R; py[i] = crownY + (i % 2) * 0.25;
				d.billboard(st("refining_star_grey"), 3, px[i], py[i], pz[i], 0.44f, 0, 0xffffff, 0.95f * k, false, false);
			}
			for (int i = 0; i < 9; i++) { int j = (i + 2) % 9; d.beam(st("dot_soft"), 0, px[i], py[i], pz[i], px[j], py[j], pz[j], 0.025f, light, 0.45f * k); }
			FxStrips.Strip sh = st("star_shard_grey");
			for (int i = 0; i < 18; i++) {
				float p = (t * 0.11f + i / 18f) % 1; double R = 0.7 + p, an = i * 0.83 + p * 1.8;
				d.billboard(sh, p * Math.max(1, sh == null ? 1 : sh.n()), x + Math.cos(an) * R, B - 0.4 + p * (crownY - B + 0.4), z + Math.sin(an) * R, 0.34f, t * ((i % 5) - 2) * 0.5f, i % 3 == 0 ? light : col, 0.9f * k * (float) Math.sin(Math.PI * p), false, false);
			}
			heart(0.3f);
		}

		/** Sacred Vessel: the nine stars set into a vessel ring behind the back; the Laws turn inside it. */
		void vessel() {
			float R = Math.min(2.1f * S * 0.7f, 3.2f);
			double vx = x + Math.sin(yaw) * 0.55, vz = z - Math.cos(yaw) * 0.55, vy = B + 0.75;
			d.ringUp(st("vessel_runes_grey"), 0, vx, vy, vz, R * 0.8f, R, -t * 0.12f, 72, 8, yaw, light, 0.85f * k);
			d.ringUp(st("ring_soft"), 0, vx, vy, vz, R * 0.97f, R * 1.03f, 0, 48, 1, yaw, light, 0.7f * k);
			float rx = (float) Math.cos(yaw), rz = (float) Math.sin(yaw);
			for (int i = 0; i < 9; i++) {
				double an = -t * 0.1 + i * Math.PI * 2 / 9;
				d.billboard(st("refining_star_grey"), 3, vx + rx * Math.cos(an) * R, vy + Math.sin(an) * R, vz + rz * Math.cos(an) * R, 0.5f, 0, 0xffffff, 0.95f * k, false, false);
			}
			int n = 0; String[] han = new String[6];
			for (String tri : TRI) if (a.lawTier(tri) > 0 && n < 6) han[n++] = "han_" + tri;
			for (int i = 0; i < n; i++) {
				double an = t * 0.35 + i * Math.PI * 2 / n;
				d.billboard(st(han[i]), 0, vx + rx * Math.cos(an) * R * 0.72, vy + Math.sin(an) * R * 0.72, vz + rz * Math.cos(an) * R * 0.72, 0.5f, 0, light, 0.85f * k, false, false);
			}
			heart(0.3f);
		}

		/** Quasi-Immortal: a sun and moon circle the body on a tilted path, their day and night on the skin (film layer). */
		void quasi() {
			float Ro = 1.05f * Math.min(S, 1.6f), an = t * 0.3f;
			double oy = B + 0.3;
			double sx = x + Math.cos(an) * Ro, sz = z + Math.sin(an) * Ro, sy = oy + Math.sin(an) * Ro * 0.3;
			double mx = x - Math.cos(an) * Ro, mz = z - Math.sin(an) * Ro, my = oy - Math.sin(an) * Ro * 0.3;
			d.ring(st("ring_soft"), 0, x, oy, z, Ro - 0.01f, Ro + 0.01f, 0, 48, 1, 0.3f, light, 0.22f * k);
			d.billboard(st("dot_soft"), 0, sx, sy, sz, 0.75f, 0, 0xffc860, 0.45f * k, false, false);
			d.billboard(st("sun_disc"), (t * 4) % 4, sx, sy, sz, 0.34f, 0, 0xffd27a, 0.95f * k, false, false);
			d.billboard(st("dot_soft"), 0, mx, my, mz, 0.55f, 0, 0xb8c8ff, 0.3f * k, false, false);
			d.billboard(st("moon_crescent"), 0, mx, my, mz, 0.3f, 0, 0xe4ecff, 0.95f * k, false, false);
			for (int i = 0; i < 9; i++) {   // the nine stars come out on the night side
				double sa = i * Math.PI * 2 / 9 + 0.35, rr = Ro * (i % 2 == 1 ? 0.92 : 1.08);
				float op = (float) Math.max(0, Math.min(1, -Math.cos(sa - an) * 1.8 - 0.2)) * 0.9f;
				if (op > 0.02f) d.billboard(st("refining_star_grey"), 3, x + Math.cos(sa) * rr, oy + (i % 3 - 1) * 0.08, z + Math.sin(sa) * rr, 0.24f, 0, 0xffffff, op * k, false, false);
			}
			d.flat(st("dot_soft"), 0, x, y + 0.08, z, 1.4f, 1.0f, yaw, 0, 0xf4f0ff, 0.22f * k);   // the little cloud underfoot
			heart(0.35f);
		}

		/** True Immortal: everything returns inward; the old body is shed like a husk; a small world turns in the chest. */
		void immortal() {
			float u = (t % 6) / 6;
			double hx = x + Math.cos(yaw) * Math.sin(t * 0.9) * 0.35 + Math.sin(yaw) * 0.3, hz = z + Math.sin(yaw) * Math.sin(t * 0.9) * 0.35 - Math.cos(yaw) * 0.3;
			String hs = u < 0.45 ? "husk_cracks" : "husk_crumble";
			float hp = u < 0.45 ? u / 0.45f : Math.min(1, (u - 0.45f) / 0.45f);
			d.billboard(st(hs), hp * nOf(hs), hx, y + 0.98, hz, 2.0f, 0, 0xffffff, (u < 0.9f ? 0.9f : 0) * k, true, false);
			if (u >= 0.45f && u < 0.9f) d.billboard(st("rising_light"), hp * nOf("rising_light"), hx, y + 0.98, hz, 2.0f, 0, 0xffffff, 0.8f * k, true, false);
			d.billboard(st("world_sphere"), (t * 4) % Math.max(1, nOf("world_sphere")), x, B + 0.35, z, 0.26f, 0, 0xffffff, 0.95f * k, false, false);
			d.flat(st("ring_soft"), 0, x, y + 0.04, z, 2.6f, 2.6f, 0, 0, 0xfff2c4, 0.8f * k);
			d.billboard(st("dot_soft"), 0, x, B, z, 2.4f, 0, 0xfff2c4, 0.25f * k, false, false);
		}

		/* ---------------------------------------------------------------- the foundation ring and the Laws */

		void foundation() {
			int g = Math.max(0, Math.min(8, a.grade));
			float R = 0.95f, w = 0.05f + 0.01f * g, spin = g == 7 ? 0 : t * (g == 6 ? 0.4f : 0.15f);
			double ry = B - 0.05 + (g == 5 ? Math.sin(t * 1.6) * 0.03 : 0);
			int tint = g == 0 ? 0xb09070 : 0xffffff;
			d.ring(st("f" + (g + 1) + "_top"), 0, x, ry, z, R - w, R + w, spin, 48, 14, 0, tint, 0.75f * k);
			if (g >= 2) d.ring(st("ring_soft"), 0, x, ry, z, R + w, R + w + 0.03f, 0, 48, 1, 0, light, (0.2f + 0.4f * beat()) * k);
			FxStrips.Strip stud = st("f" + (g + 1) + "_stud");
			for (int i = 0; i < 14; i++) {
				double th = spin + i * Math.PI * 2 / 14;
				d.billboard(stud, 0, x + Math.cos(th) * R, ry + 0.03, z + Math.sin(th) * R, 0.12f, 0, 0xffffff, 0.9f * k, false, false);
			}
			if (g == 8) for (int i = 0; i < 3; i++) d.ring(st("ring_soft"), 0, x, ry, z, R * (1.15f + 0.12f * i), R * (1.17f + 0.12f * i), t * (0.3f + 0.2f * i), 48, 1, 0.3f * (i - 1), 0xfff2c4, 0.35f * k);
			laws(R, ry, spin);
		}

		/** Each trigram learned is set into the ring at its later-heaven place; from its second law its character turns
		 *  above the mark; a Dao raises it as a great sigil behind the head. Yin and yang light half the ring each. */
		void laws(float R, double ry, float spin) {
			boolean yin = a.has("yin"), yang = a.has("yang");
			if (yin || yang) {
				for (int i = 0; i < 24; i++) {
					double th = i * Math.PI * 2 / 24; boolean warm = Math.cos(th - t * 0.2) > 0;
					if (warm ? !yang : !yin) continue;
					d.billboard(st("dot_soft"), 0, x + Math.cos(th) * (R + 0.08), ry, z + Math.sin(th) * (R + 0.08), 0.1f, 0, warm ? 0xffb070 : 0x8ab8ff, 0.5f * k, false, false);
				}
			}
			for (int i = 0; i < TRI.length; i++) {
				int tier = a.lawTier(TRI[i]);
				if (tier <= 0) continue;
				double th = Math.toRadians(TRI_ANG[i]) + yaw + Math.PI / 2 - Math.PI / 2;
				double mx = x + Math.cos(th) * R, mz = z + Math.sin(th) * R;
				d.billboard(st("trigram_" + TRI[i]), 0, mx, ry + 0.12, mz, 0.16f, 0, TRI_COL[i], (tier == 1 ? 0.5f : 0.95f) * k, false, false);
				if (tier >= 2) d.billboard(st("han_" + TRI[i]), 0, mx, ry + 0.34 + Math.sin(t * 2 + i) * 0.03, mz, 0.22f, 0, TRI_COL[i], 0.85f * k, false, false);
				if (tier >= 3 && full) {   // the full effect: the law's light runs round the ring
					double run = t * 1.2 + i;
					d.billboard(st("dot_soft"), 0, x + Math.cos(run) * R, ry, z + Math.sin(run) * R, 0.3f, 0, TRI_COL[i], 0.7f * k, false, false);
				}
				if (tier >= 4) {   // a Dao: the great sigil behind the head
					double bx = x + Math.sin(yaw) * 0.45, bz = z - Math.cos(yaw) * 0.45;
					d.ringUp(st("ring_soft"), 0, bx, cy + 0.2, bz, 0.55f, 0.6f, 0, 32, 1, yaw, TRI_COL[i], 0.6f * k);
					d.billboard(st("han_" + TRI[i]), 0, bx, cy + 0.2, bz, 0.7f, 0, TRI_COL[i], 0.8f * k, false, false);
				}
			}
		}

		/** A release: pressure waves spread over the ground from the feet, wider the higher the realm. */
		void pressure() {
			for (int i = 0; i < 2; i++) {
				float u = ((t * 0.6f) + i * 0.5f) % 1;
				float R = (0.8f + 2.4f * u) * S;
				d.flat(st("ring_soft"), 0, x, y + 0.03, z, 2 * R, 2 * R, 0, 0, FxData.mix(col, 0x302040, 0.5), 0.45f * (1 - u) * k);
			}
		}

		/* ---------------------------------------------------------------- the martial path (films: AuraFilmLayer) */

		void mart() {
			int m = a.mRealm();
			double hx = Math.cos(yaw) * 0.38, hz = Math.sin(yaw) * 0.38, fwx = -Math.sin(yaw), fwz = Math.cos(yaw);
			switch (m) {
				case 0 -> {}
				case 1, 2 -> {   // breath steam; at Second-Rate the fists smoulder
					float u = (t % 1.5f) / 1.5f;
					d.billboard(st("dot_soft"), 0, x + fwx * (0.3 + u * 0.5), cy - 0.15 + u * 0.2, z + fwz * (0.3 + u * 0.5), 0.15f + 0.4f * u, 0, 0xd8d8e0, 0.35f * (1 - u) * k, false, false);
					if (m == 2) for (int sd = -1; sd <= 1; sd += 2) d.billboard(st("spark_px"), (t * 8) % 4, x + hx * sd, y + h * 0.42, z + hz * sd, 0.12f, 0, 0xff7a3a, 0.8f * k, false, false);
				}
				case 3 -> {   // First-Rate: a red haze at fists and feet
					for (int sd = -1; sd <= 1; sd += 2) {
						d.billboard(st("blood_haze_grey"), (t * 6) % nOf("blood_haze_grey"), x + hx * sd, y + h * 0.42, z + hz * sd, 0.45f, 0, BLOOD, 0.6f * k, false, false);
						d.billboard(st("blood_haze_grey"), (t * 6 + 2) % nOf("blood_haze_grey"), x + hx * sd * 0.4, y + 0.15, z + hz * sd * 0.4, 0.5f, 0, BLOOD, 0.45f * k, false, false);
					}
				}
				case 4 -> {   // Peak Master: the haze closes over the body (film); the eyes catch light
					float op = (0.4f + 0.6f * (float) Math.max(0, Math.sin(t * 1.3))) * k;
					for (int sd = -1; sd <= 1; sd += 2) d.billboard(st("spark_px"), 2, x + fwx * 0.27 + Math.cos(yaw) * 0.06 * sd, cy - 0.18, z + fwz * 0.27 + Math.sin(yaw) * 0.06 * sd, 0.18f, 0, 0xffd0a0, op, false, false);
				}
				case 5 -> d.billboard(st("three_flowers"), 2 + Math.abs(((t * 3) % 4) - 2), x, cy + 0.5 + Math.sin(t * 2) * 0.03, z, 1.0f, 0, 0xffffff, 0.95f * k, true, false);
				case 6 -> d.flat(st("five_energies"), (t * 5) % nOf("five_energies"), x, y + 0.06, z, 2.6f, 2.6f, 0, 0, 0xffffff, 0.9f * k);
				case 7 -> {   // Ultimate Pinnacle: nine Gang Spheres on three orbits, heaven, man and earth; an inner dantian glows
					double[] oy = {cy + 0.35, B + 0.25, y + 0.45}; float[] rr = {0.75f, 0.9f, 1.0f}; int[] oc = {0xfff2c4, GANG, FxData.mix(0xd4a464, GANG, 0.4)};
					float b = beat();
					for (int j = 0; j < 3; j++) for (int i = 0; i < 3; i++) {
						double an = i * Math.PI * 2 / 3 + j * 0.6 + t * (0.7 + 0.25 * j) * (j == 1 ? -1 : 1);
						d.billboard(st("dot_soft"), 0, x + Math.cos(an) * rr[j], oy[j], z + Math.sin(an) * rr[j], 0.4f * (1 + 0.25f * b), 0, oc[j], 0.8f * k, false, false);
					}
					d.billboard(st("dot_soft"), 0, x, B, z, 0.9f + 0.4f * b, 0, 0xfff2c4, 0.8f * k, false, false);
				}
				case 8 -> {   // Entering Heavens: the Manifestation behind (crystal film on the skin)
					float ph = (t % 4) / 4, op = ph < 0.15f ? ph / 0.15f : ph < 0.5f ? 1 - (ph - 0.15f) / 0.35f * 0.6f : 0.4f;
					d.billboard(st("martial_soul"), 0, x + Math.sin(yaw) * 1.6, y + 2.7, z - Math.cos(yaw) * 1.6, 5.4f, 0, GANG, 0.32f * op * k, true, false);
					d.billboard(st("gold_shimmer"), (t * 6) % nOf("gold_shimmer"), x + Math.sin(yaw) * 1.6, y + 2.4, z - Math.cos(yaw) * 1.6, 2.2f, 0, 0xffffff, 0.5f * k, true, false);
				}
				case 9, 10 -> {   // Treading Heavens: the Mind Image a step ahead; the tenth sphere rises into the head; then a hundred spheres
					double ahead = 0.35 + Math.sin(t * 2) * 0.1;
					d.billboard(st("martial_soul_alt"), 0, x + fwx * ahead, y + h * 0.5, z + fwz * ahead, (float) h * 1.1f, 0, FxData.mix(0xffd8b0, a.dual() ? light : 0xffd8b0, 0.4), (0.16f + 0.06f * (float) Math.sin(t * 2)) * k, true, false);
					float u = (t % 3.2f) / 3.2f;
					d.billboard(st("dot_soft"), 0, x, B + (cy - 0.15 - B) * u * u * (3 - 2 * u), z, 0.45f * (u < 0.85f ? 1 : (1 - u) / 0.15f), 0, 0xfff2c4, 0.9f * k, false, false);
					if (m == 10) for (int i = 0; i < 100; i++) {
						double a0 = i * 2.399, v = ((i * 37) % 100) / 50.0 - 1, sp = (0.3 + (i % 7) * 0.1) * (i % 2 == 0 ? 1 : -1), r0 = 1.0 + (i % 11) / 10.0;
						double an = a0 + t * sp, c = Math.sqrt(1 - v * v);
						d.billboard(st("dot_soft"), 0, x + Math.cos(an) * c * r0, B + 0.2 + v * r0 * 0.8, z + Math.sin(an) * c * r0, 0.13f, 0, i % 5 == 0 ? 0xffffff : 0xffd8b0, 0.8f * k, false, false);
					}
					if ((t % 2.4f) < 0.5f) d.billboard(st("razor_edge"), ((t % 2.4f) / 0.5f) * nOf("razor_edge"), x + fwx * 0.5, y + 1.1, z + fwz * 0.5, 0.7f, 0, 0xffffff, 0.95f * k, false, false);
				}
				case 12 -> {   // Shattering the Void: space tears round the calm outline
					float u = (t % 3.2f) / 1.2f;
					if (u < 1) { double an = Math.floor(t / 3.2f) * 2.3; d.billboard(st("void_rift"), u * nOf("void_rift"), x + Math.cos(an) * 1.2, y + 1.4, z + Math.sin(an) * 1.2, 1.8f, 0, 0xffffff, 0.9f * k, false, false); }
				}
				case 13 -> {   // Severing Heaven: one white line cuts the sky
					float u = (t % 2.6f) / 2.0f;
					if (u < 1 && full) d.beam(st("dot_soft"), 0, x - 14 * Math.cos(yaw) + Math.sin(yaw) * 7, y + 4.2, z - 14 * Math.sin(yaw) - Math.cos(yaw) * 7, x + 14 * Math.cos(yaw) + Math.sin(yaw) * 7, y + 4.7, z + 14 * Math.sin(yaw) - Math.cos(yaw) * 7, 0.12f, 0xffffff, (1 - u) * k);
				}
				case 14 -> d.flat(st("ring_soft"), 0, x, y + 0.04, z, 2.6f, 2.6f, 0, 0, 0xffffff, 0.9f * k);
				default -> {}
			}
		}
	}

	/**
	 * A breakthrough (AuraSync sends "breakthrough:cult" or ":martial"): the old form gathers into the heart, then the new
	 * one bursts out of it as a flash, rays and two rings along the ground. The size follows the new realm.
	 */
	public static FxEffect breakthrough(FxApi.Event e) {
		if (e.src() == null) return null;
		boolean mart = "martial".equals(e.rest());
		String v = e.src().getAttached(AuraSync.AURA_V);
		AuraSpec a = AuraSpec.decode(v);
		int col = mart ? GANG : a == null ? 0xbfe8ff : Body.colour(a.element());
		float S = (float) (1 + 0.12 * Math.max(0, e.tau()));
		FxEffect fx = new FxEffect();
		FxPos heart = FxPos.on(e.src(), 0.5f, 0, 0, 0), feet = FxPos.on(e.src(), 0, 0, 0.05, 0);
		fx.add(FxSprite.of("dot_soft").at(heart).grow(3.2f * S, 0.5f).time(0, 0.8f).tint(col).alpha(0.8f).fade(0.25f, 0.05f));
		fx.add(FxSprite.of("dot_soft").at(heart).grow(0.6f, 5 * S).time(0.8f, 0.6f).tint(FxData.mix(col, 0xffffff, 0.5)).fade(0.02f, 0.45f));
		fx.add(FxSprite.of("rays_soft").at(heart).grow(1.2f, 6.5f * S).time(0.82f, 1.3f).tint(col).turn(0, 0.6f).fade(0.04f, 0.8f));
		for (int i = 0; i < 2; i++)
			fx.add(FxSprite.of("ring_soft").at(feet).mode(FxSprite.FLAT).grow(1, (9 + 4 * i) * S).time(0.85f + 0.22f * i, 1.2f).tint(col).alpha(0.9f - 0.3f * i).fade(0.03f, 0.7f));
		fx.centre = heart; fx.radius = 7 * S + 2;
		fx.priority = 2;
		return fx;
	}

	/** For tests: the aura size factor drawn for a spec (the design's 1 + 0.12 tau). */
	public static double scaleOf(AuraSpec a) { return 1 + 0.12 * a.tau(); }

	/** For tests: whether the staircase and the aura agree on order (a higher realm is never drawn smaller). */
	public static boolean grows(AuraSpec lo, AuraSpec hi) { return scaleOf(hi) >= scaleOf(lo) && FxReach.x(hi.tau()) >= FxReach.x(lo.tau()); }
}
