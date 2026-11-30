package com.myriadthunder.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 2.5.1.11 (F5): plays the effects. Everything is drawn in one place each frame, after the game has gathered its own
 * entities, and through one budget: a cap on effects, a cap on quads, a distance past which nothing is drawn, the camera's
 * view (what it cannot see is skipped), and a guard on the time the effects take, which drops the minor parts and the
 * frame blending while the frame is over budget. With the setting off nothing is kept or drawn at all.
 */
public final class FxEngine {
	private FxEngine() {}

	private static final List<FxEffect> LIVE = new ArrayList<>();
	private static final FxDraw DRAW = new FxDraw();
	private static double emaMs;
	private static int degrade;   // 0 none, 1 no blending, 2 no minor parts
	private static long frames;
	/** For the tests: what the last frame drew and refused. */
	public static int lastDrawn, lastQuads, lastRefused, lastCulled;
	/** A hook that throws is dropped, counted here (the client tour fails on any). */
	public static int hookErrors; public static String lastError;

	/** Seconds of game time (stops when the game is paused). */
	public static double now() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return 0;
		return (mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 20.0;
	}

	public static int live() { return LIVE.size(); }
	public static double frameMs() { return emaMs; }
	public static int degrade() { return degrade; }

	/** Start an effect now. Refused with the setting off; with the cap reached the least important, oldest one goes. */
	public static synchronized void play(FxEffect e) {
		if (e == null || !FxSettings.on()) return;
		if (e.sprites.isEmpty() && e.hook == null) return;
		e.start = now();
		if (e.key != null) LIVE.removeIf(o -> o.owner == e.owner && e.key.equals(o.key));
		int cap = FxSettings.maxEffects();
		while (LIVE.size() >= cap) {
			FxEffect worst = null;
			for (FxEffect o : LIVE) if (o.priority < 3 && (worst == null || o.priority < worst.priority || o.priority == worst.priority && o.start < worst.start)) worst = o;
			if (worst == null || worst.priority > e.priority) return;
			LIVE.remove(worst);
		}
		LIVE.add(e);
	}

	public static synchronized void remove(int owner, String key) { LIVE.removeIf(o -> o.owner == owner && key.equals(o.key)); }
	public static synchronized FxEffect find(int owner, String key) { for (FxEffect o : LIVE) if (o.owner == owner && key.equals(o.key)) return o; return null; }
	public static synchronized void clear() { LIVE.clear(); }

	private static final double[] A = new double[3], B = new double[3];

	private static Object lastLevel;

	static synchronized void collect(LevelRenderContext ctx) {
		// a new level (another dimension, a respawn): what played in the old one stops (Fable audit E)
		Object lvNow = Minecraft.getInstance().level;
		if (lvNow != lastLevel) { lastLevel = lvNow; LIVE.clear(); }
		if (!FxSettings.on()) { if (!LIVE.isEmpty()) LIVE.clear(); lastDrawn = lastQuads = 0; return; }
		if (LIVE.isEmpty()) { lastDrawn = lastQuads = 0; return; }
		long t0 = System.nanoTime();
		Minecraft mc = Minecraft.getInstance();
		CameraRenderState cam = ctx.levelState().cameraRenderState;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double now = now();
		boolean full = FxSettings.full();
		DRAW.begin(cam.pos, cam.orientation, degrade >= 2 ? FxSettings.maxQuads() / 2 : FxSettings.maxQuads(), full && degrade == 0);
		double maxD = FxSettings.maxDistance();
		Frustum fr = cam.cullFrustum;
		// most important first, so the cap cuts the least
		LIVE.sort(Comparator.comparingInt((FxEffect e) -> -e.priority).thenComparingDouble(e -> -e.start));
		int drawn = 0, culled = 0;
		for (int i = LIVE.size() - 1; i >= 0; i--) {
			FxEffect e = LIVE.get(i);
			float t = (float) (now - e.start);
			if (e.hook == null && t > e.length()) LIVE.remove(i);
		}
		for (int i = 0; i < LIVE.size(); i++) {
			FxEffect e = LIVE.get(i);
			float t = (float) (now - e.start);
			if (e.centre != null) {
				e.centre.resolve(partial, A);
				double dx = A[0] - cam.pos.x, dy = A[1] - cam.pos.y, dz = A[2] - cam.pos.z, r = e.radius;
				if (dx * dx + dy * dy + dz * dz > (maxD + r) * (maxD + r)) { culled++; continue; }
				if (fr != null && !fr.isVisible(new AABB(A[0] - r, A[1] - r, A[2] - r, A[0] + r, A[1] + r, A[2] + r))) { culled++; continue; }
			}
			drawn++;
			for (FxSprite s : e.sprites) {
				if (DRAW.full()) break;
				if (s.minor && (degrade >= 2 || !full)) continue;
				sprite(s, t, partial);
			}
			if (e.hook != null) {
				boolean keep;
				try { keep = e.hook.draw(DRAW, e, t, partial); } catch (RuntimeException ex) { keep = false; hookErrors++; lastError = ex.toString(); }
				if (!keep) { LIVE.remove(i); i--; }
			}
		}
		PoseStack pose = ctx.poseStack();
		DRAW.submit(ctx.submitNodeCollector(), pose);
		lastDrawn = drawn; lastQuads = DRAW.quads; lastRefused = DRAW.refused; lastCulled = culled;
		// the guard: an average of the time spent here; over budget, simplify; well under it, restore
		// the vertices of the last frame were written after its collect: their time counts with this frame's (Fable audit C)
		double ms = (System.nanoTime() - t0 + FxDraw.emitNanos) / 1e6;
		FxDraw.emitNanos = 0;
		emaMs = frames++ == 0 ? ms : emaMs * 0.9 + ms * 0.1;
		double budget = FxSettings.budgetMs();
		if (emaMs > budget && degrade < 2) degrade++;
		else if (emaMs < budget * 0.4 && degrade > 0 && frames % 60 == 0) degrade--;
	}

	private static float ease(float k, int e) {
		k = Math.max(0, Math.min(1, k));
		return e == 1 ? k * k * (3 - 2 * k) : e == 2 ? k * k : k;
	}

	static void sprite(FxSprite s, float t, float partial) {
		if (s.strip == null || t < s.t0 || t > s.t0 + s.life) return;
		float lt = t - s.t0, u = s.life <= 0 ? 1 : lt / s.life;
		if (s.pin && !s.pinned) { s.from = s.from.copyFixed(partial); s.pinned = true; }
		s.from.resolve(partial, A);
		double x = A[0], y = A[1], z = A[2];
		if (s.to != null) {
			s.to.resolve(partial, B);
			float k = s.travel <= 0 ? 1 : ease(lt / s.travel, s.ease);
			x += (B[0] - x) * k; y += (B[1] - y) * k; z += (B[2] - z) * k;
		}
		float size = s.size1 >= 0 ? s.size + (s.size1 - s.size) * u : s.size;
		float a = s.alpha;
		if (s.fadeIn > 0) a *= Math.min(1, lt / s.fadeIn);
		if (s.fadeOut > 0) a *= Math.min(1, (s.life - lt) / s.fadeOut);
		if (a <= 0.003f) return;
		int n = s.strip.n();
		float fr;
		if (s.loops > 0) fr = (float) Math.floor(u * s.loops * n) % n;
		else { float f1 = s.frame1 < 0 ? n - 1 : s.frame1; fr = s.frame0 + (f1 - s.frame0) * u; }
		y += s.dy;
		if (s.anchor != 'n' && s.mode != FxSprite.FLAT && s.mode != FxSprite.RING) y += size * (s.strip.anchor(s.anchor) - 0.5f);
		float yaw = s.yaw + s.spin * lt;
		switch (s.mode) {
			case FxSprite.FLAT -> DRAW.flat(s.strip, fr, x, y, z, size, size * s.sizeY, yaw, s.tilt, s.rgb, a);
			case FxSprite.RING -> DRAW.ring(s.strip, (int) fr, x, y, z, size / 2 * s.inner, size / 2, yaw, s.segs, s.repeats, s.tilt, s.rgb, a);
			default -> DRAW.billboard(s.strip, fr, x, y, z, size, s.roll + s.spin * lt * (s.mode == FxSprite.BILL ? 0 : 0), s.rgb, a, s.mode == FxSprite.UPRIGHT, s.flipU);
		}
	}
}
