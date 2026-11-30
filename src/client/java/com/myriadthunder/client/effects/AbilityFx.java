package com.myriadthunder.client.effects;

import com.myriadthunder.core.fx.FxReach;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * 2.5.1.12: the attack graphics. Every ability, combo, chain hop, status and point strike is drawn from the ChatGPT pixel
 * strips only (Daniel 2026-11-23 and 2026-11-25), ported from the design preview (graphics-2.5/viewer/src/stage.js,
 * pxStrike, pxArea, pxWard, pxBuff, pxMove, pxUlt, pxCombo and the realm layer). The eight rules: colour is the element
 * (the strips), shape is the kind (these recipes), size is the realm (FxReach, the staircase), detail is mastery (the rune
 * ring from half mastery, the ladder colour), and polarity turns the rings (yang clockwise, yin anticlockwise).
 */
public final class AbilityFx {
	private AbilityFx() {}

	public static void register() {
		FxApi.register("ability", AbilityFx::ability);
		FxApi.register("chain", AbilityFx::chain);
		FxApi.register("combo", AbilityFx::combo);
		FxApi.register("status", AbilityFx::status);
		FxApi.register("point", AbilityFx::point);
	}

	/** What one cast needs: where, how big, which colours. */
	static final class Ctx {
		FxApi.Event e;
		FxData.Ability ab;
		String pal, kind, id;
		double tau, f, X, K;
		int tier, c, l, d;
		Entity src, dst;
		Vec3 at, fwd, side, handV, tgtV;
		FxPos hand, tgt, tgtFeet, feet;
		Random rnd;
		FxEffect fx = new FxEffect();
		float land = 0.3f;
		boolean yin;

		String row(String r) {
			if (ab != null && ab.rows != null && !"root".equals(ab.pal)) {
				String s = switch (r) { case "strike" -> ab.rows.strike; case "impact" -> ab.rows.impact; case "area" -> ab.rows.area; case "ward" -> ab.rows.ward; default -> ab.rows.status; };
				if (s != null || !"none".equals(pal)) return s;
			}
			return rowOf(pal, r);
		}
	}

	static final String[] EL = {"metal", "wood", "water", "fire", "earth", "lightning", "wind", "ice", "martial", "taiji"};

	/** The strip for a row of an element, or of pure qi where it has one (pxName). */
	static String rowOf(String pal, String row) {
		for (String e : EL) if (e.equals(pal)) return FxStrips.has(pal + "_" + row) ? pal + "_" + row : null;
		return switch (row) { case "strike" -> "qi_bolt"; case "impact" -> "qi_bolt_impact"; case "ward" -> "qi_shield"; default -> null; };
	}

	static Ctx ctx(FxApi.Event e, String id) {
		Ctx x = new Ctx();
		x.e = e; x.id = id;
		x.ab = FxData.ability(id);
		x.kind = x.ab != null && x.ab.kind != null ? x.ab.kind : "strike";
		String pal = x.ab != null && x.ab.pal != null ? x.ab.pal : "none";
		if ("root".equals(pal) || x.ab == null) pal = FxReach.pal(e.arg());   // the element art follows the caster's root
		x.pal = pal;
		x.tau = e.tau(); x.f = e.f();
		x.X = FxReach.x(x.tau); x.K = FxReach.k(x.kind, x.tau); x.tier = FxReach.tier(x.tau);
		x.src = e.src(); x.dst = e.dst();
		x.rnd = new Random(e.seed());
		x.at = e.at();
		int mid = x.ab != null && x.ab.ramp != null && x.ab.ramp.size() > 1 ? FxData.hex(x.ab.ramp.get(1), 0xA8D8FF) : 0xA8D8FF;
		x.c = x.ab != null ? FxData.ladderAt(x.ab.ladder, x.f, mid) : mid;
		x.l = FxData.mix(x.c, 0xFFFFFF, 0.5);
		x.d = x.ab != null && x.ab.ramp != null && !x.ab.ramp.isEmpty() ? FxData.hex(x.ab.ramp.get(0), 0x24405A) : 0x24405A;
		x.yin = x.ab != null && x.ab.han != null && x.rnd.nextBoolean() && false;
		Vec3 from = x.src != null ? x.src.position() : x.at;
		Vec3 to = x.dst != null ? x.dst.position() : x.at;
		Vec3 dir = new Vec3(to.x - from.x, 0, to.z - from.z);
		if (dir.lengthSqr() < 0.01 && x.src != null) { Vec3 lk = x.src.getLookAngle(); dir = new Vec3(lk.x, 0, lk.z); }
		if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
		x.fwd = dir.normalize();
		x.side = new Vec3(-x.fwd.z, 0, x.fwd.x);
		if (x.src != null) {
			x.hand = FxPos.on(x.src, 0, x.fwd.x * 0.6 + x.side.x * 0.35, 1.25, x.fwd.z * 0.6 + x.side.z * 0.35);
			x.feet = FxPos.on(x.src, 0, 0, 0, 0);
			x.handV = from.add(x.fwd.scale(0.6)).add(x.side.scale(0.35)).add(0, 1.25, 0);
		} else {
			x.hand = FxPos.at(from.add(0, 1.25, 0)); x.feet = FxPos.at(from); x.handV = from.add(0, 1.25, 0);
		}
		if (x.dst != null) { x.tgt = FxPos.on(x.dst, 0.5f, 0, 0, 0); x.tgtFeet = FxPos.on(x.dst, 0, 0, 0, 0); x.tgtV = to.add(0, x.dst.getBbHeight() * 0.5, 0); }
		else { x.tgt = FxPos.at(to.add(0, 1.1, 0)); x.tgtFeet = FxPos.at(to); x.tgtV = to.add(0, 1.1, 0); }
		x.fx.centre = FxPos.at(to.add(from).scale(0.5));
		x.fx.radius = (float) (from.distanceTo(to) / 2 + 4);
		return x;
	}

	/* ------------------------------------------------------------------ pieces */

	/** An impact standing on the ground under a place (pxBoom). */
	static FxSprite boom(String strip, FxPos feet, float size, float t0, float life) {
		if (strip == null) return null;
		return FxSprite.of(strip).at(feet).up(0.3f + size * 0.42f).size(size).time(t0, life).fade(0.04f, 0.2f).mode(size > 4 ? FxSprite.UPRIGHT : FxSprite.BILL);
	}

	/** A flat strip on the ground (pxFlat), pinned where it lands. */
	static FxSprite ground(String strip, FxPos at, float size, float t0, float life, float loops, float spin) {
		if (strip == null) return null;
		FxSprite s = FxSprite.of(strip).at(at).mode(FxSprite.FLAT).up(0.07f).size(size).time(t0, life).fade(0.08f, 0.3f).turn(0, spin).pin();
		if (loops > 0) s.loops(loops);
		return s;
	}

	/** A projectile from a to b (frames 0 to 0.8 of the strip over the flight, pxAt(k * 0.8)). */
	static FxSprite shot(String strip, FxPos a, FxPos b, float t0, float dur, float size) {
		if (strip == null) return null;
		FxSprite s = FxSprite.of(strip).fly(a, b, dur, 0).time(t0, dur + 0.03f).size(size).fade(0.03f, 0.04f);
		if (s.strip != null) s.frames(0, (s.strip.n() - 1) * 0.8f);
		return s;
	}

	static FxPos off(FxPos p, Entity e, double dx, double dy, double dz) {
		if (e != null) return FxPos.on(e, p.yFrac, p.x + dx, p.y + dy, p.z + dz);
		return FxPos.at(p.x + dx, p.y + dy, p.z + dz);
	}

	static void status(Ctx x, FxPos feet, float t0) {
		String st = x.ab == null ? null : x.ab.rows == null ? null : x.ab.rows.status;
		if (st == null || x.ab.status == null) return;
		x.fx.add(FxSprite.of(st).at(feet).up(2.3f * 0.43f).size(2.3f).time(t0, 2.4f).loops(2).fade(0.1f, 0.2f).alpha(0.95f));
	}

	/* ------------------------------------------------------------------ casts */

	static FxEffect ability(FxApi.Event e) {
		Ctx x = ctx(e, e.rest());
		if (x.ab != null && x.ab.ult != null && x.ab.ult.gather != null) ultimate(x);
		else switch (x.kind) {
			case "area" -> area(x);
			case "ward" -> ward(x);
			case "buff" -> buff(x);
			case "movement" -> move(x);
			case "ultimate" -> { if (x.ab != null && x.ab.radius != null && x.ab.radius > 0) area(x); else strike(x); }
			default -> strike(x);
		}
		realm(x);
		return x.fx;
	}

	static void strike(Ctx x) {
		String arch = x.ab == null || x.ab.arch == null ? "bolt" : x.ab.arch, mo = x.ab == null ? null : x.ab.motif;
		boolean qp = "none".equals(x.pal) && "palm".equals(mo);
		String sn = qp ? "qi_palm" : x.row("strike"), imn = x.row("impact"), an = x.row("area");
		float ps = (float) FxReach.projectile(x.tau), is = (float) FxReach.strikeImpact(x.tau);
		boolean pierce = x.ab != null && x.ab.pierce;
		if (x.dst == null && !pierce) {   // nothing to fly at: the impact where the server put it
			x.fx.add(boom(imn, x.tgtFeet, is, 0.05f, 0.55f));
			return;
		}
		if ("crescent".equals(arch)) {
			int n = "windblades".equals(mo) ? 3 : 1;
			float big = "crescent".equals(mo) ? 1.3f : 1;
			for (int i = 0; i < n; i++) {
				double o = (i - (n - 1) / 2.0);
				FxPos a = off(x.hand, x.src, x.side.x * o * 0.5 * ps, o * 0.25 * ps, x.side.z * o * 0.5 * ps), b = off(x.tgt, x.dst, x.side.x * o * 0.5 * ps, o * 0.25 * ps, x.side.z * o * 0.5 * ps);
				x.fx.add(shot(sn, a, b, 0.01f + i * 0.12f, 0.3f, ps * big));
				x.fx.add(boom(imn, x.tgtFeet, is * (n > 1 ? 0.7f : 1), 0.31f + i * 0.12f, 0.55f));
			}
			x.land = 0.32f;
		} else if ("imprint".equals(arch)) {
			int n = x.ab.hits == null ? 1 : Math.max(1, x.ab.hits);
			for (int i = 0; i < n; i++) {
				double oy = n > 1 ? (x.rnd.nextDouble() * 0.6 - 0.3) * ps : 0, os = n > 1 ? (x.rnd.nextDouble() * 0.8 - 0.4) * ps : 0;
				FxPos a = off(x.hand, x.src, x.side.x * os, oy, x.side.z * os), b = off(x.tgt, x.dst, x.side.x * os, oy, x.side.z * os);
				float t0 = 0.01f + i * 0.13f;
				FxSprite s = shot(sn, a, b, t0, 0.28f, ps * (n > 1 ? 0.7f : 1));
				if (qp && s != null) s.frames(0, 3);
				x.fx.add(s);
				x.fx.add(boom(imn, x.tgtFeet, is * (n > 1 ? 0.6f : 1), t0 + 0.28f, 0.55f));
				if (qp) x.fx.add(FxSprite.of("qi_palm").at(b).size(ps * 1.15f).time(t0 + 0.28f, 0.5f).frames(4, 5).fade(0.03f, 0.4f));
				if (x.ab.extra != null && i == n - 1) x.fx.add(ground(an, x.tgtFeet, is * 1.5f, t0 + 0.28f, 0.9f, 0, 0));
			}
			x.land = 0.3f + (n - 1) * 0.13f;
		} else if ("bloom".equals(arch) || "lash".equals(arch)) {
			x.fx.add(shot(sn, x.hand, x.tgt, 0.01f, 0.28f, ps));
			x.fx.add(boom(imn, x.tgtFeet, is, 0.29f, 0.55f));
			x.fx.add(ground(an, x.tgtFeet, is * ("bloom".equals(arch) ? 1.8f : 1.3f), 0.29f, 0.9f, 0, 0));
			x.land = 0.3f;
		} else if ("chain".equals(arch)) {
			x.fx.add(shot(sn, x.hand, x.tgt, 0.01f, 0.1f, ps));
			x.fx.add(boom(imn, x.tgtFeet, is * 0.8f, 0.11f, 0.55f));
			x.land = 0.12f;
		} else {   // bolt and the element art
			FxPos end = x.tgt;
			if (pierce) {
				double reach = (x.ab.range == null ? 16 : x.ab.range);
				Vec3 lk = x.src != null ? x.src.getLookAngle() : x.fwd;
				end = FxPos.at(x.handV.add(lk.scale(reach)));
			}
			x.fx.add(shot(sn, x.hand, end, 0.01f, pierce ? 0.45f : 0.3f, ps));
			if (x.dst != null) x.fx.add(boom(imn, x.tgtFeet, is, pierce ? 0.2f : 0.31f, 0.55f));
			x.land = 0.3f;
		}
		if (x.dst != null) status(x, x.tgtFeet, x.land + 0.1f);
		x.fx.radius = Math.max(x.fx.radius, is * 2 + ps);
	}

	static void area(Ctx x) {
		String arch = x.ab == null || x.ab.arch == null ? "ring" : x.ab.arch, mo = x.ab == null ? null : x.ab.motif;
		double rr = x.ab != null && x.ab.radius != null ? x.ab.radius : 4;
		float R = (float) FxReach.areaRadius(rr, x.tau);
		FxPos ctr = FxPos.at(x.at);
		String an = x.row("area"), imn = x.row("impact"), sn = x.row("strike");
		float spinDir = x.yin ? -1 : 1;
		if ("rain".equals(arch)) {
			float H = Math.max(7, R * 1.1f), ps = (float) FxReach.projectile(x.tau) * 0.8f;
			if (an != null) x.fx.add(FxSprite.of(an).at(ctr).up(H).mode(FxSprite.FLAT).tilt(0.75f).size(R * 2.2f).time(0, 1.9f).alpha(0.55f).fade(0.3f, 0.5f).turn(0, 0.7f));
			int n = (int) Math.round(Math.max(10, Math.min(32, 10 * Math.sqrt(x.K))));
			for (int i = 0; i < n; i++) {
				double a = x.rnd.nextDouble() * Math.PI * 2, r = R * Math.sqrt(x.rnd.nextDouble());
				double px = x.at.x + Math.cos(a) * r, pz = x.at.z + Math.sin(a) * r * 0.8;
				float t0 = 0.3f + (i / (float) n) * 0.9f + x.rnd.nextFloat() * 0.08f;
				FxSprite s = shot(sn, FxPos.at(px + x.fwd.x * H * 0.12, x.at.y + H, pz + x.fwd.z * H * 0.12), FxPos.at(px, x.at.y + 0.2, pz), t0, 0.35f, ps);
				if (s != null) { s.roll = (float) (-Math.PI / 2); x.fx.add(s); }
				if (i < 14) x.fx.add(boom(imn, FxPos.at(px, x.at.y, pz), ps * 0.9f, t0 + 0.35f, 0.4f));
			}
			x.fx.add(ground(an, ctr, R * 2.2f, 0.6f, 1.1f, 0, 0));
			x.land = 0.65f;
		} else if ("vortex".equals(arch)) {
			x.fx.add(ground(an, ctr, R * 2.2f, 0, 1.8f, 2, ("tornado".equals(mo) ? 2.5f : -2.5f)));
			if (x.dst != null) x.fx.add(boom(imn, x.tgtFeet, (float) Math.min(R, 3 * Math.sqrt(x.K)), 0.4f, 0.55f));
			x.land = 0.4f;
		} else if ("mist".equals(arch)) {
			FxSprite g = ground(an, ctr, R * 2.2f, 0, 2.4f, 2, 0.3f * spinDir);
			if (g != null) g.alpha(0.75f);
			x.fx.add(g);
			x.land = 0.6f;
		} else {   // ring: spreads from the caster (or closes on the target)
			x.fx.add(ground(an, ctr, R * 2.2f, 0, 0.9f, 0, 0));
			if (x.dst != null) x.fx.add(boom(imn, x.tgtFeet, (float) Math.min(4, 1.5 * Math.sqrt(x.K)), 0.25f, 0.55f));
			x.land = 0.25f;
		}
		if (x.dst != null) status(x, x.tgtFeet, x.land + 0.15f);
		x.fx.centre = FxPos.at(x.at);
		x.fx.radius = R * 1.3f + 8;
	}

	static void ward(Ctx x) {
		String pw = x.row("ward"), imn = x.row("impact");
		float sz = (float) FxReach.ward(x.tau), life = 2.2f;
		if (pw != null) x.fx.add(FxSprite.of(pw).at(x.feet).up(sz * 0.36f).size(sz).time(0, life).loops(2).alpha(0.95f).fade(0.1f, 0.25f));
		for (int i = 0; i < 2; i++) {
			float t0 = i == 0 ? 0.8f : 1.4f;
			x.fx.add(imn == null ? null : FxSprite.of(imn).at(FxPos.on(x.src, 0, x.fwd.x * sz * 0.36, sz * (0.3 + 0.12 * i), x.fwd.z * sz * 0.36)).size(sz * 0.32f).time(t0, 0.4f));
		}
		x.land = 0.1f;
		x.fx.centre = x.feet; x.fx.radius = sz + 2;
	}

	static void buff(Ctx x) {
		float life = 2.4f, k = (float) Math.min(1 + 0.2 * x.tau, 1.6) / 1.2f;
		FxData.Buff q = x.ab == null ? null : x.ab.buff;
		if (q == null) {   // a buff with no sheet of its own: the element's body row, or its ward
			String body = FxStrips.has(x.pal + "_buff_body") ? x.pal + "_buff_body" : x.row("ward");
			if (body != null) x.fx.add(FxSprite.of(body).at(x.feet).stand('b').size(2.6f).time(0, life).frames(0, 5).loops(2).fade(0.1f, 0.2f).alpha(0.95f));
			String gr = FxStrips.has(x.pal + "_buff_ground") ? x.pal + "_buff_ground" : null;
			x.fx.add(ground(gr, x.feet, 3.2f * k, 0, life, 2, 0));
		} else {
			if (q.body != null && q.body.size() >= 4) {
				String nm = (String) q.body.get(0);
				float sz = num(q.body.get(1)), y = num(q.body.get(3));
				char an = ((String) q.body.get(2)).charAt(0);
				boolean back = q.body.size() > 4 && Boolean.TRUE.equals(q.body.get(4));
				FxPos at = back ? FxPos.on(x.src, 0, -x.fwd.x * 0.35, 0, -x.fwd.z * 0.35) : x.feet;
				FxSprite s = FxSprite.of(nm).at(at).stand(an).up(y).size(sz).alpha(0.95f);
				if (q.then != null && q.then.size() >= 4) {
					s.time(0, life * 0.5f).loops(2).fade(0.1f, 0.15f);
					String n2 = (String) q.then.get(0);
					x.fx.add(FxSprite.of(n2).at(x.feet).stand(((String) q.then.get(2)).charAt(0)).up(num(q.then.get(3))).size(num(q.then.get(1))).time(life * 0.45f, life * 0.55f).loops(2).fade(0.16f, 0.3f).alpha(0.95f));
				} else s.time(0, life).loops(2).fade(0.1f, 0.2f);
				x.fx.add(s);
			}
			if (q.ground != null && q.ground.size() >= 2) {
				FxSprite g = ground((String) q.ground.get(0), x.feet, num(q.ground.get(1)) * k, 0, q.once ? 1.6f : life, q.once ? 0 : 2, 0);
				if (g != null) { g.sizeY = (float) q.oval; g.pin = false; x.fx.add(g); }
			}
		}
		x.land = 0.1f;
		x.fx.centre = x.feet; x.fx.radius = 8;
	}

	static float num(Object o) { return o instanceof Number n ? n.floatValue() : 1; }

	static void move(Ctx x) {
		FxData.Move mv = x.ab == null ? null : x.ab.move;
		String el = mv != null ? mv.element : x.pal;
		String start = mv != null && mv.start != null ? mv.start : el + "_move_start", trail = mv != null && mv.trail != null ? mv.trail : el + "_move_trail";
		String end = mv != null ? mv.end : el + "_move_end";
		String mo = x.ab == null ? null : x.ab.motif;
		double dist = Math.min(x.ab != null && x.ab.dist != null ? x.ab.dist : 7, 10);
		float dur = "bolt".equals(mo) ? 0.06f : 0.3f, sz = 2.4f * (float) Math.min(1 + 0.2 * x.tau, 1.6) / 1.2f;
		boolean glide = "leaf".equals(mo) || "feather".equals(mo), ride = "cloud".equals(mo);
		Vec3 from = x.src != null ? x.src.position() : x.at;
		Vec3 lk = x.src != null ? x.src.getLookAngle() : x.fwd;
		Vec3 flat = new Vec3(lk.x, 0, lk.z);
		flat = flat.lengthSqr() < 1e-4 ? x.fwd : flat.normalize();
		x.fx.add(FxSprite.of(start).at(FxPos.at(from)).stand('b').size(sz).time(0, 0.55f).fade(0.04f, 0.2f));
		if (ride) {
			x.fx.add(FxSprite.of("wind_gust_ride").at(FxPos.on(x.src, 0, 0, 0.15, 0)).stand('c').size(sz * 1.2f).time(0, 1.3f).loops(1.3f * 8 / 6f).fade(0.05f, 0.3f));
		} else {
			// the trail is laid where the body actually passes: each piece follows the caster and stays where it began
			int n = Math.max(2, (int) Math.round(dist / (sz * 0.8)));
			float tdur = Math.max(dur, 0.12f);
			Double ty = mv == null ? null : mv.trailY;
			for (int i = 0; i < n; i++) {
				float u = (i + 0.5f) / n;
				FxSprite s = FxSprite.of(trail).at(x.src != null ? FxPos.on(x.src, 0, 0, 0, 0) : FxPos.at(from.add(flat.scale(u * dist)))).size(sz).time(tdur * u, 0.7f).alpha(0.95f).fade(0.04f, 0.35f).pin();
				if (glide) s.stand('c').up(0.7f); else if (ty != null) s.stand('c').up(ty.floatValue()); else s.stand('b');
				x.fx.add(s);
			}
			if (end != null) x.fx.add(FxSprite.of(end).at(x.src != null ? FxPos.on(x.src, 0, 0, 0, 0) : FxPos.at(from.add(flat.scale(dist)))).stand('b').size(sz).time(dur + 0.25f, 0.6f).fade(0.04f, 0.25f).pin());
			else x.fx.add(FxSprite.of(start).at(x.src != null ? FxPos.on(x.src, 0, 0, 0, 0) : FxPos.at(from.add(flat.scale(dist)))).stand('b').size(sz).time(dur + 0.25f, 0.6f).frames(5, 0).fade(0.04f, 0.25f).pin());
		}
		x.land = 0.1f;
		x.fx.centre = FxPos.at(from.add(flat.scale(dist / 2))); x.fx.radius = (float) dist + 6;
	}

	/**
	 * Sheet P ultimates (pxUlt): the build-up forms high over the target, drops with a smooth ease that arrives at the
	 * speed of the fall row and cross-fades into it; grounded ones (flood, phoenix, sword circle) rise from the ground;
	 * Hundred Steps flies its fist from the hand. The impact stands on the ground and the decal is left behind. Drawn by
	 * a hook, since the drop is not a straight line.
	 */
	static void ultimate(Ctx x) {
		FxData.Ult u = x.ab.ult;
		FxStrips.Strip G = FxStrips.get(u.gather), F = FxStrips.get(u.fall), I = FxStrips.get(u.impact);
		if (G == null || F == null) { area(x); return; }
		float Dd = (float) FxReach.ultimateAcross(x.tau), L = Dd / 0.8f;
		boolean bolt = "bolt".equals(x.ab.arch), grounded = u.grounded;
		Vec3 at = x.dst != null ? x.dst.position() : x.at;
		float land;
		if (bolt) {
			float s3 = (float) Math.pow(x.X, 0.85), gs = 3.2f * s3, fs = 3.6f * s3;
			FxPos hand = off(x.hand, x.src, x.fwd.x * (0.6 + gs * 0.15), gs * 0.1, x.fwd.z * (0.6 + gs * 0.15));
			x.fx.add(FxSprite.of(u.gather).at(hand).size(gs).time(0, 0.9f).frames(0, 5).fade(0.12f, 0.15f));
			FxPos to = FxPos.at(at.x - x.fwd.x * fs * 0.3, at.y + Math.max(1.1, fs * 0.3), at.z - x.fwd.z * fs * 0.3);
			FxSprite f = FxSprite.of(u.fall).fly(hand, to, 0.5f, 0).size(fs).time(0.75f, 0.5f).frames(0, 5).fade(0.08f, 0.05f);
			x.fx.add(f);
			land = 1.25f;
		} else {
			final float yF = L * (F.y1() - 0.5f), yG = grounded ? L * (G.y1() - 0.5f) : yF + L * (G.y0() - F.y0());
			final float lift = grounded ? 0 : L * 1.1f, TF = 1.0f, TD = grounded ? 0 : 0.6f, TX = 0.2f, TL = 0.8f, tEnd = TF + TD + TL;
			final float h = lift * 0.92f, tx0 = TF + TD - TX;
			final double gx = at.x, gy = at.y, gz = at.z;
			x.fx.hook = (d, e, t, partial) -> {
				if (t > tEnd + 0.05f) return false;
				float o = grounded ? 0 : t < TF ? lift - (lift - h) * t / TF : t < TF + TD ? h * hermite((t - TF) / TD) : 0;
				float w = Math.max(0, Math.min(1, (t - tx0) / TX));
				float ga = Math.min(1, t * 5) * (1 - w), fa = w * Math.min(1, (tEnd - t) / 0.15f);
				float gfr = 5 * Math.min(1, t / TF), ffr = t < TF + TD ? 0 : 5 * (t - TF - TD) / TL;
				d.billboard(G, Math.min(G.n() - 1, gfr * (G.n() - 1) / 5f), gx, gy + yG + o, gz, L, 0, 0xFFFFFF, ga, true, false);
				d.billboard(F, Math.min(F.n() - 1, ffr * (F.n() - 1) / 5f), gx, gy + yF + o, gz, L, 0, 0xFFFFFF, fa, true, false);
				if (!grounded && t > TF && t < TF + TD && FxSettings.full()) for (int i = 0; i < 3; i++) {   // the smear behind the drop
					float dt = 0.045f * (i + 1), tt = Math.max(0, t - dt);
					float oo = tt < TF ? lift - (lift - h) * tt / TF : h * hermite((tt - TF) / TD);
					d.billboard(G, G.n() - 1, gx, gy + yG + oo, gz, L, 0, 0xFFFFFF, (0.32f / (i + 1)) * (1 - w), true, false);
				}
				return true;
			};
			x.fx.end = tEnd + 0.1f;
			land = TF + TD + TL * 0.85f;
		}
		float isz = L * (bolt ? 0.7f : 1);
		if (I != null) x.fx.add(FxSprite.of(u.impact).at(FxPos.at(at)).stand('b').size(isz).time(land, 0.95f).frames(0, I.n() - 1).fade(0.1f, 0.25f).mode(FxSprite.UPRIGHT));
		if (u.decal != null && FxStrips.has(u.decal)) {
			FxSprite dc = FxSprite.of(u.decal).at(FxPos.at(at)).mode(FxSprite.FLAT).up(0.05f).size(Dd).time(land, 2.8f).fade(0.3f, 0.6f);
			x.fx.add(dc);
		}
		if (x.dst != null) status(x, x.tgtFeet, land + 0.1f);
		x.land = land;
		x.fx.centre = FxPos.at(at.add(0, L * 0.6, 0));
		x.fx.radius = L * 1.4f + 6;
		x.fx.end = Math.max(x.fx.end, land + 2.9f);
	}

	static float hermite(float s) { s = Math.max(0, Math.min(1, s)); return 1.4f * s * s * s - 2.4f * s * s + 1; }

	/**
	 * The realm layer (Daniel 2026-11-25, pixel only): from half mastery a rune ring turns under the caster (from Form under
	 * every ultimate); from Manifestation strikes and areas throw a giant faint phantom of themselves into the sky; from
	 * Law and World a law ring circles the target as it lands, opening out. The sky tint of the preview is not drawn yet.
	 */
	static void realm(Ctx x) {
		String k = x.kind;
		boolean body = "ward".equals(k) || "buff".equals(k) || "movement".equals(k);
		float dir = x.yin ? -1 : 1;
		if (x.f >= 0.5 || x.tier >= 2 && "ultimate".equals(k)) {
			float R = 1.25f * (float) Math.pow(x.X, 0.3);
			FxSprite r = FxSprite.of("vessel_runes_grey").at(x.feet).mode(FxSprite.RING).up(0.06f).size(R * 2).time(0, 1.7f).fade(0.25f, 0.5f).turn(0, 0.8f * dir).tint(x.c).pin();
			r.segs = 48; r.repeats = 8; r.alpha = 0.9f;
			x.fx.add(r);
		}
		if (x.tier >= 3 && ("strike".equals(k) || "area".equals(k)) && x.dst != null) phantom(x);
		if (x.tier >= 4) {
			boolean mid = body || "area".equals(k) && x.dst == null;
			FxPos at = mid ? x.feet : x.tgtFeet;
			double R = body ? 2.4 * Math.pow(x.X, 0.3) : "ultimate".equals(k) ? FxReach.ultimateAcross(x.tau) * 0.62
				: "area".equals(k) ? FxReach.areaRadius(x.ab != null && x.ab.radius != null ? x.ab.radius : 4, x.tau) * 1.1 : Math.max(3, FxReach.strikeImpact(x.tau) * 0.9);
			FxSprite r = FxSprite.of("vessel_runes_grey").at(at).mode(FxSprite.RING).up(0.08f).grow((float) R * 1.6f, (float) R * 2).time(body ? 0.1f : x.land, 2.6f).fade(0.25f, 0.5f).turn(0, -0.8f * dir).tint(x.l).pin();
			r.segs = 64; r.repeats = 12; r.alpha = 0.9f;
			x.fx.add(r);
			x.fx.radius = Math.max(x.fx.radius, (float) R + 4);
		}
	}

	/** Manifestation: a giant faint copy of the technique's own pixel art in the sky over the target (pxPhantom). */
	static void phantom(Ctx x) {
		if ("strike".equals(x.kind)) {
			String nm = "none".equals(x.pal) && x.ab != null && "palm".equals(x.ab.motif) ? "qi_palm" : x.row("strike");
			if (nm == null) return;
			float sz = (float) FxReach.projectile(x.tau) * 2.6f, y0 = sz * 0.8f + 2.5f, y1 = sz * 0.45f;
			FxPos a = FxPos.on(x.dst, 0, -x.fwd.x * sz * 0.15, y0, -x.fwd.z * sz * 0.15), b = FxPos.on(x.dst, 0, -x.fwd.x * sz * 0.15, y1, -x.fwd.z * sz * 0.15);
			FxSprite s = FxSprite.of(nm).fly(a, b, 0.6f, 1).size(sz).time(0, 1.5f).alpha(0.4f).fade(0.2f, 0.6f).mode(FxSprite.UPRIGHT).minor();
			s.frames(0, 5);
			x.fx.add(s);
			x.fx.radius = Math.max(x.fx.radius, sz + y0);
		} else {
			String an = x.row("area");
			if (an == null) return;
			float R = (float) FxReach.areaRadius(x.ab != null && x.ab.radius != null ? x.ab.radius : 4, x.tau), h = Math.max(6, R);
			x.fx.add(FxSprite.of(an).at(FxPos.at(x.at)).mode(FxSprite.FLAT).up(h).tilt(0.75f).size(R * 1.5f).time(0, 1.6f).alpha(0.4f).fade(0.25f, 0.6f).turn(0, 0.5f).minor());
		}
	}

	/* ------------------------------------------------------------------ chains, combos, statuses, point strikes */

	/** One hop of a chain: the bolt jumps from the last creature to the next. */
	static FxEffect chain(FxApi.Event e) {
		Ctx x = ctx(e, e.rest());
		if (x.src == null || x.dst == null) return null;
		float ps = (float) FxReach.projectile(x.tau), is = (float) FxReach.strikeImpact(x.tau);
		x.fx.add(shot(x.row("strike"), FxPos.on(x.src, 0.5f, 0, 0, 0), x.tgt, 0.01f, 0.1f, ps));
		x.fx.add(boom(x.row("impact"), x.tgtFeet, is * 0.8f, 0.11f, 0.55f));
		status(x, x.tgtFeet, 0.2f);
		return x.fx;
	}

	/** A combo (pxCombo): a qi bolt lands, the first step's six frames play on the target, the second's turn them, a decal stays. */
	static FxEffect combo(FxApi.Event e) {
		FxData.Combo co = FxData.combo(e.rest());
		if (co == null) return null;
		Ctx x = ctx(e, "");
		String fs = rowOf(co.from, "strike"), fi = rowOf(co.from, "impact"), ti = rowOf(co.to, "impact");
		x.fx.add(shot(fs != null ? fs : "qi_bolt", x.hand, x.tgt, 0, 0.3f, 1.2f));
		x.fx.add(boom(fi != null ? fi : "qi_bolt_impact", x.tgtFeet, 1.4f, 0.3f, 0.55f));
		float sz = 2.8f;
		x.fx.add(FxSprite.of(co.strip).at(x.tgtFeet).up(sz * 0.42f).size(sz).time(0.3f, 2.4f).frames(0, Math.max(0, co.n - 1)).fade(0.02f, 0.2f));
		x.fx.add(boom(ti != null ? ti : "qi_bolt_impact", x.tgtFeet, 1.8f, 1.4f, 0.55f));
		x.fx.add(FxSprite.of(co.decal).at(x.tgtFeet).mode(FxSprite.FLAT).up(0.05f).size(3.4f).time(2.0f, 2.2f).fade(0.4f, 0.6f).pin());
		x.fx.centre = x.tgtFeet; x.fx.radius = 6;
		return x.fx;
	}

	/** A status taking hold that the rules mark (frozen, paralysed): its element's status row over the creature. */
	static FxEffect status(FxApi.Event e) {
		Entity t = e.dst();
		if (t == null) return null;
		String strip = switch (e.rest()) { case "frozen" -> "ice_status"; case "paralysed" -> "lightning_status"; default -> null; };
		if (strip == null) return null;
		FxEffect fx = new FxEffect();
		float sz = Math.max(2.0f, t.getBbHeight() * 1.4f);
		fx.add(FxSprite.of(strip).at(FxPos.on(t, 0, 0, 0, 0)).up(sz * 0.43f).size(sz).time(0, 1.6f).loops(2).fade(0.08f, 0.3f));
		fx.centre = FxPos.on(t, 0.5f, 0, 0, 0); fx.radius = sz + 2; fx.priority = 0;
		return fx;
	}

	/** A point strike (J): a needle of qi from the fingers and a small burst on the point. */
	static FxEffect point(FxApi.Event e) {
		Ctx x = ctx(e, "");
		FxPos at = x.dst != null ? x.tgt : FxPos.at(e.at().add(0, 0.4, 0));
		x.fx.add(shot("qi_bolt", x.hand, at, 0, 0.12f, 0.5f));
		FxSprite b = FxSprite.of("qi_bolt_impact").at(at).size(0.9f).time(0.12f, 0.4f).fade(0.02f, 0.2f).tint(0xF2D27A);
		x.fx.add(b);
		x.fx.radius = 4;
		return x.fx;
	}

	/** For tests: an ability's effect as if cast by src at dst. */
	public static FxEffect preview(String id, Entity src, Entity dst, double tau, double f) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 at = dst != null ? dst.position() : src.position();
		return ability(new FxApi.Event("ability:" + id, "ability", id, src, dst, at, tau, f, 4, mc.level == null ? 0 : mc.level.getGameTime()));
	}
}
