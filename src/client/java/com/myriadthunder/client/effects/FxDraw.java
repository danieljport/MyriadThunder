package com.myriadthunder.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.1.11 (F5): one frame's quads, gathered per render type and handed to the game as custom geometry. Every effect and
 * aura draws through here, so the quad cap of the effects setting holds for all of them together. Coordinates are kept
 * relative to the camera; frames are picked by their u range in the strip, and a fractional frame is drawn as two quads
 * whose weights fade one into the next (frame interpolation, Daniel 2026-11-25).
 */
public final class FxDraw {
	static final int FULL_BRIGHT = 0xF000F0;
	private static final float EPS = 0.0005f;

	/** One growing float list per render type: x y z u v r g b a per vertex, four vertices a quad. */
	static final class Buf {
		final RenderType type;
		float[] v = new float[9 * 4 * 64];
		int n;   // floats used
		Buf(RenderType t) { type = t; }
		void put(float x, float y, float z, float u, float vv, float r, float g, float b, float a) {
			if (n + 9 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
			v[n++] = x; v[n++] = y; v[n++] = z; v[n++] = u; v[n++] = vv; v[n++] = r; v[n++] = g; v[n++] = b; v[n++] = a;
		}
	}

	private final Map<RenderType, Buf> bufs = new IdentityHashMap<>();
	private final List<Buf> order = new ArrayList<>();
	double cx, cy, cz;
	final Vector3f right = new Vector3f(1, 0, 0), up = new Vector3f(0, 1, 0), hr = new Vector3f(1, 0, 0);
	int quads, cap;
	boolean lerp = true;
	/** Quads refused this frame because the cap was reached. */
	int refused;

	void begin(Vec3 cam, Quaternionf rot, int cap, boolean lerp) {
		for (Buf b : order) b.n = 0;
		cx = cam.x; cy = cam.y; cz = cam.z;
		right.set(1, 0, 0).rotate(rot); up.set(0, 1, 0).rotate(rot);
		hr.set(right.x, 0, right.z);
		if (hr.lengthSquared() < 1e-6f) hr.set(1, 0, 0); else hr.normalize();
		this.cap = cap; this.lerp = lerp; quads = 0; refused = 0;
	}

	public double camX() { return cx; }
	public double camY() { return cy; }
	public double camZ() { return cz; }
	public boolean full() { return quads >= cap; }

	private Buf buf(FxStrips.Strip s) {
		RenderType t = FxPipelines.of(s);
		Buf b = bufs.get(t);
		if (b == null) { b = new Buf(t); bufs.put(t, b); order.add(b); }
		return b;
	}

	/** The four corners p0..p3 (camera relative) with frame i of the strip; additive strips carry the weight in the colour. */
	private void quad(FxStrips.Strip s, int i, float[] p, int rgb, float a, boolean flipU) {
		if (quads >= cap) { refused++; return; }
		if (a <= 0.003f) return;
		quads++;
		Buf b = buf(s);
		float u0 = (float) i / s.n() + EPS, u1 = (float) (i + 1) / s.n() - EPS;
		if (flipU) { float t = u0; u0 = u1; u1 = t; }
		float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, bl = (rgb & 255) / 255f;
		if (s.add()) { r *= a; g *= a; bl *= a; a = 1; }
		b.put(p[0], p[1], p[2], u0, 1 - EPS, r, g, bl, a);
		b.put(p[3], p[4], p[5], u0, EPS, r, g, bl, a);
		b.put(p[6], p[7], p[8], u1, EPS, r, g, bl, a);
		b.put(p[9], p[10], p[11], u1, 1 - EPS, r, g, bl, a);
	}

	private final float[] P = new float[12];

	/** Draw frame fr (fractional when lerping) as two weighted quads, or one. */
	private void frames(FxStrips.Strip s, float fr, float[] p, int rgb, float a, boolean flipU) {
		int n = s.n();
		float f = Math.max(0, Math.min(n - 1, fr));
		int i = (int) Math.floor(f);
		float w = f - i;
		if (!lerp || w < 0.02f || i >= n - 1) { quad(s, w >= 0.5f && !lerp && i < n - 1 ? i + 1 : i, p, rgb, a, flipU); return; }
		quad(s, i, p, rgb, a * (1 - w), flipU);
		quad(s, i + 1, p, rgb, a * w, flipU);
	}

	/**
	 * A sprite facing the camera, centred at x, y, z (world), size blocks square, turned by roll (radians). upright: turn
	 * only about the vertical, so it stands like a column however high the camera is.
	 */
	public void billboard(FxStrips.Strip s, float fr, double x, double y, double z, float size, float roll, int rgb, float a, boolean upright, boolean flipU) {
		if (s == null || size <= 0) return;
		float h = size / 2, ox = (float) (x - cx), oy = (float) (y - cy), oz = (float) (z - cz);
		Vector3f R = upright ? hr : right;
		float ux = upright ? 0 : up.x, uy = upright ? 1 : up.y, uz = upright ? 0 : up.z;
		float c = (float) Math.cos(roll), sn = (float) Math.sin(roll);
		float rx = (R.x * c + ux * sn) * h, ry = (R.y * c + uy * sn) * h, rz = (R.z * c + uz * sn) * h;
		float qx = (ux * c - R.x * sn) * h, qy = (uy * c - R.y * sn) * h, qz = (uz * c - R.z * sn) * h;
		P[0] = ox - rx - qx; P[1] = oy - ry - qy; P[2] = oz - rz - qz;
		P[3] = ox - rx + qx; P[4] = oy - ry + qy; P[5] = oz - rz + qz;
		P[6] = ox + rx + qx; P[7] = oy + ry + qy; P[8] = oz + rz + qz;
		P[9] = ox + rx - qx; P[10] = oy + ry - qy; P[11] = oz + rz - qz;
		frames(s, fr, P, rgb, a, flipU);
	}

	/**
	 * A flat quad centred at x, y, z: sizeX by sizeZ blocks, turned by yaw about the vertical and tipped by tilt (radians,
	 * 0 lies on the ground, pi/2 stands up facing along yaw).
	 */
	public void flat(FxStrips.Strip s, float fr, double x, double y, double z, float sizeX, float sizeZ, float yaw, float tilt, int rgb, float a) {
		if (s == null || sizeX <= 0) return;
		float ox = (float) (x - cx), oy = (float) (y - cy), oz = (float) (z - cz);
		float c = (float) Math.cos(yaw), sn = (float) Math.sin(yaw), ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt);
		float ax = c * sizeX / 2, az = sn * sizeX / 2;
		float bx = -sn * ct * sizeZ / 2, by = st * sizeZ / 2, bz = c * ct * sizeZ / 2;
		P[0] = ox - ax - bx; P[1] = oy - by; P[2] = oz - az - bz;
		P[3] = ox - ax + bx; P[4] = oy + by; P[5] = oz - az + bz;
		P[6] = ox + ax + bx; P[7] = oy + by; P[8] = oz + az + bz;
		P[9] = ox + ax - bx; P[10] = oy - by; P[11] = oz + az - bz;
		frames(s, fr, P, rgb, a, false);
	}

	/**
	 * 2.5.1.13: a strip stretched along the line from (x0, y0, z0) to (x1, y1, z1), width blocks wide, turned to face the
	 * camera about the line (a beam, a thread, a pole).
	 */
	public void beam(FxStrips.Strip s, float fr, double x0, double y0, double z0, double x1, double y1, double z1, float width, int rgb, float a) {
		if (s == null || width <= 0) return;
		float ax = (float) (x0 - cx), ay = (float) (y0 - cy), az = (float) (z0 - cz), bx = (float) (x1 - cx), by = (float) (y1 - cy), bz = (float) (z1 - cz);
		float dx = bx - ax, dy = by - ay, dz = bz - az;
		// across = line x (view direction to the middle)
		float mx = (ax + bx) / 2, my = (ay + by) / 2, mz = (az + bz) / 2;
		float wx = dy * mz - dz * my, wy = dz * mx - dx * mz, wz = dx * my - dy * mx;
		float l = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
		if (l < 1e-6f) return;
		float h = width / 2 / l; wx *= h; wy *= h; wz *= h;
		P[0] = ax - wx; P[1] = ay - wy; P[2] = az - wz;
		P[3] = bx - wx; P[4] = by - wy; P[5] = bz - wz;
		P[6] = bx + wx; P[7] = by + wy; P[8] = bz + wz;
		P[9] = ax + wx; P[10] = ay + wy; P[11] = az + wz;
		frames(s, fr, P, rgb, a, false);
	}

	/**
	 * 2.5.1.13: a band round x, y, z standing upright, its face towards yaw (radians, 0 faces south): the vessel ring behind
	 * the back. Laid out as ring() does.
	 */
	public void ringUp(FxStrips.Strip s, int frame, double x, double y, double z, float r0, float r1, float angle, int segs, int repeats, float yaw, int rgb, float a) {
		if (s == null || r1 <= 0) return;
		float ox = (float) (x - cx), oy = (float) (y - cy), oz = (float) (z - cz);
		float rx = (float) Math.cos(yaw), rz = (float) Math.sin(yaw);   // the ring's own right, across the facing
		int per = Math.max(1, segs / Math.max(1, repeats));
		int n = s.n();
		float fu0 = (float) frame / n, fw = 1f / n;
		float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, bl = (rgb & 255) / 255f, al = a;
		if (s.add()) { r *= a; g *= a; bl *= a; al = 1; }
		for (int k = 0; k < segs; k++) {
			if (quads >= cap) { refused++; return; }
			double a0 = angle + k * Math.PI * 2 / segs, a1 = angle + (k + 1) * Math.PI * 2 / segs;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			float u0 = fu0 + fw * (k % per) / per + EPS, u1 = fu0 + fw * ((k % per) + 1) / per - EPS;
			quads++;
			Buf b = buf(s);
			b.put(ox + rx * c0 * r1, oy + s0 * r1, oz + rz * c0 * r1, u0, EPS, r, g, bl, al);
			b.put(ox + rx * c0 * r0, oy + s0 * r0, oz + rz * c0 * r0, u0, 1 - EPS, r, g, bl, al);
			b.put(ox + rx * c1 * r0, oy + s1 * r0, oz + rz * c1 * r0, u1, 1 - EPS, r, g, bl, al);
			b.put(ox + rx * c1 * r1, oy + s1 * r1, oz + rz * c1 * r1, u1, EPS, r, g, bl, al);
		}
	}

	/**
	 * A band round x, y, z on the ground between radii r0 and r1, turned by angle: the strip's frame is laid round it
	 * repeats times (each repeat spans segs / repeats segments), as the design's rune rings are.
	 */
	public void ring(FxStrips.Strip s, int frame, double x, double y, double z, float r0, float r1, float angle, int segs, int repeats, float tilt, int rgb, float a) {
		if (s == null || r1 <= 0) return;
		float ox = (float) (x - cx), oy = (float) (y - cy), oz = (float) (z - cz);
		int per = Math.max(1, segs / Math.max(1, repeats));
		float ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt);
		int n = s.n();
		float fu0 = (float) frame / n, fw = 1f / n;
		for (int k = 0; k < segs; k++) {
			if (quads >= cap) { refused++; return; }
			double a0 = angle + k * Math.PI * 2 / segs, a1 = angle + (k + 1) * Math.PI * 2 / segs;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			float u0 = fu0 + fw * (k % per) / per + EPS, u1 = fu0 + fw * ((k % per) + 1) / per - EPS;
			quads++;
			Buf b = buf(s);
			float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, bl = (rgb & 255) / 255f, al = a;
			if (s.add()) { r *= a; g *= a; bl *= a; al = 1; }
			// tilted about the x axis: z moves into y
			b.put(ox + c0 * r1, oy + s0 * r1 * st, oz + s0 * r1 * ct, u0, EPS, r, g, bl, al);
			b.put(ox + c0 * r0, oy + s0 * r0 * st, oz + s0 * r0 * ct, u0, 1 - EPS, r, g, bl, al);
			b.put(ox + c1 * r0, oy + s1 * r0 * st, oz + s1 * r0 * ct, u1, 1 - EPS, r, g, bl, al);
			b.put(ox + c1 * r1, oy + s1 * r1 * st, oz + s1 * r1 * ct, u1, EPS, r, g, bl, al);
		}
	}

	/** Hand the frame's quads to the game, one custom geometry per render type. */
	void submit(SubmitNodeCollector out, PoseStack pose) {
		for (Buf b : order) {
			if (b.n == 0) continue;
			final float[] v = b.v;
			final int n = b.n;
			out.submitCustomGeometry(pose, b.type, (p, vc) -> emit(p, vc, v, n));
		}
	}

	/** Nanoseconds spent writing vertices since the engine last read it: the game calls emit after collect (Fable audit C). */
	static long emitNanos;

	private static void emit(PoseStack.Pose p, VertexConsumer vc, float[] v, int n) {
		long t0 = System.nanoTime();
		for (int i = 0; i < n; i += 9)
			vc.addVertex(p, v[i], v[i + 1], v[i + 2]).setColor(v[i + 5], v[i + 6], v[i + 7], v[i + 8]).setUv(v[i + 3], v[i + 4])
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(p, 0, 1, 0);
		emitNanos += System.nanoTime() - t0;
	}
}
