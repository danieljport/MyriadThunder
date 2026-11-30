package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Solid shapes: anything that is a radius changing with height (a spire, a cone, a crystal, a bell, a cauldron, a
 * ball, a mushroom), thick lines (boughs, roots, chains, a dragon's body), rings, lumps, and a giant sword.
 *
 * Build one with {@link #solid}: set what differs from a plain round column, then draw it.
 * <pre>solid(40, 7).profile(Profile.taper(1.6)).section(Section.HEX).skin(Skin.banded(Role.ROCK, Role.ROCK_BAND, 5)).lean(0.1, 0).draw(f, x, y, z);</pre>
 */
public final class BlueprintShapes {
	private BlueprintShapes() {}

	/** The radius at each height, as a share of the full radius. t runs from 0 at the foot to 1 at the tip. */
	public interface Profile {
		double at(double t);

		static Profile column() { return t -> 1; }
		static Profile cone() { return t -> 1 - t; }
		/** A cone whose side curves: below 1 it bulges (a dome, a beehive), above 1 it thins to a needle. */
		static Profile taper(double pow) { return t -> Math.pow(1 - t, pow); }
		static Profile ball() { return t -> 2 * Math.sqrt(Math.max(0, t * (1 - t))); }
		/** Radii at evenly spaced heights from foot to tip, joined by straight lines: points(0.7, 1, 1, 0.5, 0). */
		static Profile points(double... r) {
			return t -> {
				double p = Math.max(0, Math.min(1, t)) * (r.length - 1);
				int i = Math.min(r.length - 2, (int) p);
				return r[i] + (r[i + 1] - r[i]) * (p - i);
			};
		}
	}

	/** The outline of a slice. */
	public enum Section {
		ROUND, SQUARE, DIAMOND, HEX, OCT;

		double dist(double dx, double dz) {
			double ax = Math.abs(dx), az = Math.abs(dz);
			return switch (this) {
				case ROUND -> Math.sqrt(dx * dx + dz * dz);
				case SQUARE -> Math.max(ax, az);
				case DIAMOND -> ax + az;
				case HEX -> Math.max(ax, ax * 0.5 + az * 0.8660254);
				case OCT -> Math.max(Math.max(ax, az), (ax + az) * 0.7071068);
			};
		}
	}

	/** What a shape is made of, block by block. t: the height, 0 to 1. in: how many blocks under the surface. */
	public interface Skin {
		BlockState at(Frame f, int x, int y, int z, double t, double in);

		static Skin of(Role r) { return (f, x, y, z, t, in) -> f.pick(r, x, y, z); }
		static Skin of(Mat m) { return (f, x, y, z, t, in) -> f.pick(m, x, y, z); }
		static Skin of(BlockState s) { return (f, x, y, z, t, in) -> s; }
		/** Level bands: mostly a, with a band of b every so many blocks. */
		static Skin banded(Role a, Role b, int every) {
			return (f, x, y, z, t, in) -> f.pick(Math.floorMod(y + (int) Math.round(BlueprintKit.noise(f.seed, x / 12.0, z / 12.0) * 1.5), every) == 0 ? b : a, x, y, z);
		}
		/** One material at the foot shading into the next towards the tip, the joins broken up so they do not read as lines. */
		static Skin gradient(Skin... footToTip) {
			return (f, x, y, z, t, in) -> {
				double p = t * footToTip.length + (BlueprintKit.rnd(f.seed, f.bx(x, z), y, f.bz(x, z)) - 0.5) * 0.9;
				return footToTip[Math.max(0, Math.min(footToTip.length - 1, (int) Math.floor(p)))].at(f, x, y, z, t, in);
			};
		}
		/** Veins of a second material running through the first (glowing seams in a crystal, ore in rock). share: 0 to 1. */
		static Skin veined(Skin base, Skin vein, double share) {
			return (f, x, y, z, t, in) -> Math.abs(BlueprintKit.noise(f.seed + 91, f.bx(x, z) / 5.0, y / 7.0, f.bz(x, z) / 5.0)) < share * 0.5 ? vein.at(f, x, y, z, t, in) : base.at(f, x, y, z, t, in);
		}
		/** A different material more than so many blocks under the surface (a glowing heart, a cheap filling). */
		static Skin cored(Skin outer, Skin core, double depth) {
			return (f, x, y, z, t, in) -> in > depth ? core.at(f, x, y, z, t, in) : outer.at(f, x, y, z, t, in);
		}
	}

	public static Solid solid(int height, double radius) { return new Solid(height, radius); }

	/** A shape whose slices all have the same outline, wider or narrower as it rises. */
	public static final class Solid {
		final int height;
		final double radius;
		Profile profile = Profile.column();
		Section section = Section.ROUND;
		Skin skin = Skin.of(Role.ROCK);
		double leanX, leanZ, rough, wall;
		boolean openTop, openFoot, anchored, soft;

		Solid(int height, double radius) { this.height = height; this.radius = radius; }

		public Solid profile(Profile p) { profile = p; return this; }
		public Solid section(Section s) { section = s; return this; }
		public Solid skin(Skin s) { skin = s; return this; }
		public Solid skin(Role r) { skin = Skin.of(r); return this; }
		/** Lean: how far the centre moves east and south for each block it rises. */
		public Solid lean(double dx, double dz) { leanX = dx; leanZ = dz; return this; }
		/** A rough surface: the radius moves in and out by up to so many blocks. */
		public Solid rough(double amp) { rough = amp; return this; }
		/** Hollow, with walls this thick. The foot and the top stay closed unless opened. */
		public Solid hollow(double wall) { this.wall = wall; return this; }
		public Solid openTop() { openTop = true; return this; }
		public Solid openFoot() { openFoot = true; return this; }
		/** Carry the foot down to firm ground, whatever the land does under it. */
		public Solid anchored() { anchored = true; return this; }
		/** Laid only where the world has nothing firm (cloud, mist). */
		public Solid soft() { soft = true; return this; }

		private double r(Frame f, int x, int dy, int z) {
			if (dy < 0 || dy >= height) return -1;
			double r = radius * profile.at((dy + 0.5) / height);
			if (rough > 0 && r > 0.8) r += BlueprintKit.noise(f.seed, f.bx(x, z) / 3.1, dy / 3.1, f.bz(x, z) / 3.1) * rough;
			return r;
		}

		private double dist(int x, int dy, int z, int cx, int cz) { return section.dist(x - cx - leanX * dy, z - cz - leanZ * dy); }

		/** Draw it with the middle of its foot at (x, y, z). */
		public void draw(Frame f, int x, int y, int z) {
			double maxR = 0;
			for (int i = 0; i <= 16; i++) maxR = Math.max(maxR, radius * profile.at(i / 16.0));
			int reach = (int) Math.ceil(maxR + rough + 1);
			int w = (int) Math.ceil(wall);
			for (int dy = 0; dy < height; dy++) {
				int ccx = x + (int) Math.round(leanX * dy), ccz = z + (int) Math.round(leanZ * dy);
				double t = (dy + 0.5) / height;
				for (int zz = ccz - reach; zz <= ccz + reach; zz++) for (int xx = ccx - reach; xx <= ccx + reach; xx++) {
					double r = r(f, xx, dy, zz), d = dist(xx, dy, zz, x, z);
					if (d > r) continue;
					if (wall > 0 && d <= r - wall) {
						// inside the wall: open space, unless it is part of the floor or the cap
						boolean floor = !openFoot && !(dist(xx, dy - w, zz, x, z) <= r(f, xx, dy - w, zz) - wall + 0.01 && dy - w >= 0);
						boolean cap = !openTop && !(dist(xx, dy + w, zz, x, z) <= r(f, xx, dy + w, zz));
						if (openFoot && dy < w) floor = false;
						if (!floor && !cap) { f.build(xx, y + dy, zz, Blueprint.AIR); continue; }
					}
					BlockState s = skin.at(f, xx, y + dy, zz, t, r - d);
					if (soft) f.soft(xx, y + dy, zz, s);
					else if (anchored && dy == 0) f.anchor(xx, y, zz, s);
					else f.build(xx, y + dy, zz, s);
				}
			}
		}
	}

	/* ------------------------------------------------------------------ ready-made */

	/** A rock spire: a rough needle on firm footing. */
	public static void spire(Frame f, int x, int y, int z, int height, double radius, Skin skin) {
		solid(height, radius).profile(Profile.taper(1.5)).rough(0.7).skin(skin).anchored().draw(f, x, y, z);
	}

	/** A six-sided crystal, pointed, leaning if wanted. */
	public static void crystal(Frame f, int x, int y, int z, int height, double radius, double leanX, double leanZ, Skin skin) {
		solid(height, radius).section(Section.HEX).profile(Profile.points(0.72, 0.95, 1, 1, 0.9, 0.5, 0.05)).lean(leanX, leanZ).skin(skin).anchored().draw(f, x, y, z);
	}

	/** A ball with its lowest point at (x, y, z). */
	public static void ball(Frame f, int x, int y, int z, double radius, Skin skin) {
		solid((int) Math.round(radius * 2), radius).profile(Profile.ball()).skin(skin).draw(f, x, y, z);
	}

	/**
	 * A great bell, hollow and open underneath, with a glowing clapper and a loop on its crown. (x, y, z): the
	 * middle of its mouth. Hang it from a beam over the loop, or stand it on the ground as a bell rock.
	 */
	public static void bell(Frame f, int x, int y, int z, int height, double radius, Skin skin) {
		solid(height, radius).profile(Profile.points(1, 0.9, 0.84, 0.8, 0.76, 0.66, 0.42, 0.12)).hollow(1).openFoot().skin(skin).draw(f, x, y, z);
		for (int i = 0; i < 2; i++) f.build(x, y + height + i, z, skin.at(f, x, y + height + i, z, 1, 0));
		int cl = Math.max(2, height / 3);
		for (int i = 0; i < cl; i++) f.build(x, y + height - 2 - i, z, i == cl - 1 ? f.pick(Role.GLOW, x, y, z) : Blocks.IRON_CHAIN.defaultBlockState());
	}

	/**
	 * A cauldron on three legs, open at the top. fill: what stands in it (lava, water, a glow block), or null.
	 * (x, y, z): the ground under its middle.
	 */
	public static void cauldron(Frame f, int x, int y, int z, double radius, Skin skin, BlockState fill) {
		int legs = Math.max(2, (int) (radius / 2)), h = (int) Math.round(radius * 1.5);
		for (int i = 0; i < 3; i++) {
			double a = i * Math.PI * 2 / 3 + 0.5;
			int lx = x + (int) Math.round(Math.cos(a) * radius * 0.6), lz = z + (int) Math.round(Math.sin(a) * radius * 0.6);
			for (int dy = 0; dy < legs + 2; dy++) { BlockState s = skin.at(f, lx, y + dy, lz, 0, 0); if (dy == 0) f.anchor(lx, y, lz, s); else f.build(lx, y + dy, lz, s); }
		}
		solid(h, radius).profile(Profile.points(0.55, 0.86, 1, 1, 0.94, 1.02)).hollow(1).openTop().skin(skin).draw(f, x, y + legs, z);
		// two ears
		for (int s = -1; s <= 1; s += 2) for (int dy = 0; dy < 3; dy++) {
			int ex = x + s * (int) Math.round(radius + 1);
			if (dy != 1) f.build(ex - s, y + legs + h - 3 + dy, z, skin.at(f, ex, y, z, 1, 0));
			f.build(ex, y + legs + h - 3 + dy, z, skin.at(f, ex, y, z, 1, 0));
		}
		if (fill != null) {
			int top = y + legs + h - 3;
			for (int yy = y + legs + 1; yy <= top; yy++) for (int zz = (int) (z - radius); zz <= z + radius; zz++) for (int xx = (int) (x - radius); xx <= x + radius; xx++) {
				BlockState here = f.get(xx, yy, zz);
				if (here != null && here.isAir()) f.build(xx, yy, zz, fill);
			}
		}
	}

	/** A giant mushroom: a stem and a domed cap, hollow underneath. */
	public static void mushroom(Frame f, int x, int y, int z, int height, double capR, Skin stem, Skin cap) {
		int capH = (int) Math.max(3, Math.round(capR * 0.75));
		solid(height - 1, Math.max(1, capR / 4.5)).profile(Profile.points(1.25, 0.9, 0.85, 1)).skin(stem).anchored().draw(f, x, y, z);
		solid(capH, capR).profile(Profile.points(1, 0.97, 0.88, 0.7, 0.4)).hollow(1).openFoot().skin(cap).draw(f, x, y + height - capH, z);
	}

	/**
	 * A thick line from one point to another, its radius changing evenly along the way: a bough, a root, a chain,
	 * the body of a dragon. Logs turn to lie along it.
	 */
	public static void line(Frame f, double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, Skin skin, boolean anchored) {
		double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		int n = Math.max(1, (int) Math.ceil(len * 1.5));
		Direction.Axis axis = Math.abs(dy) >= Math.abs(dx) && Math.abs(dy) >= Math.abs(dz) ? Direction.Axis.Y : Math.abs(dx) >= Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
		for (int i = 0; i <= n; i++) {
			double t = i / (double) n, px = x0 + dx * t, py = y0 + dy * t, pz = z0 + dz * t, r = r0 + (r1 - r0) * t;
			int k = (int) Math.ceil(r);
			for (int ay = -k; ay <= k; ay++) for (int az = -k; az <= k; az++) for (int ax = -k; ax <= k; ax++) {
				int cx = (int) Math.round(px) + ax, cy = (int) Math.round(py) + ay, cz = (int) Math.round(pz) + az;
				double d = Math.sqrt((cx - px) * (cx - px) + (cy - py) * (cy - py) + (cz - pz) * (cz - pz));
				if (d > r) continue;
				BlockState s = skin.at(f, cx, cy, cz, t, r - d);
				if (s.hasProperty(RotatedPillarBlock.AXIS)) s = s.setValue(RotatedPillarBlock.AXIS, axis);
				if (anchored) f.anchor(cx, cy, cz, s); else f.build(cx, cy, cz, s);
			}
		}
	}

	/**
	 * A ring: R to the middle of the band, r the band's own radius. axis Y: lying flat. X or Z: standing, the way
	 * through it running along that axis (a moon gate).
	 */
	public static void ring(Frame f, int x, int y, int z, double R, double r, Direction.Axis axis, Skin skin) {
		int k = (int) Math.ceil(R + r);
		for (int a = -k; a <= k; a++) for (int b = -k; b <= k; b++) for (int c = (int) -Math.ceil(r); c <= Math.ceil(r); c++) {
			double q = Math.sqrt(a * a + b * b) - R;
			if (q * q + c * c > r * r) continue;
			int px = axis == Direction.Axis.X ? x + c : x + a, py = axis == Direction.Axis.Y ? y + c : y + b, pz = axis == Direction.Axis.Y ? z + b : axis == Direction.Axis.X ? z + a : z + c;
			f.build(px, py, pz, skin.at(f, px, py, pz, (b + k) / (2.0 * k), r - Math.sqrt(q * q + c * c)));
		}
	}

	/**
	 * A lump: a ball stretched to three radii with a broken surface. erosion 0 is smooth; 0.4 is ragged. soft: laid
	 * only where the world has nothing firm (cloud, leaves over land). Foliage, cloud, boulders.
	 */
	public static void blob(Frame f, int x, int y, int z, double rx, double ry, double rz, double erosion, Skin skin, boolean soft) {
		long seed = BlueprintKit.mix(f.seed, x, y, z);
		for (int dy = (int) -Math.ceil(ry); dy <= Math.ceil(ry); dy++) for (int dz = (int) -Math.ceil(rz); dz <= Math.ceil(rz); dz++) for (int dx = (int) -Math.ceil(rx); dx <= Math.ceil(rx); dx++) {
			double d = Math.sqrt(dx * dx / (rx * rx) + dy * dy / (ry * ry) + dz * dz / (rz * rz));
			if (d > 1) continue;
			if (erosion > 0 && d > 1 - erosion * (1 + BlueprintKit.noise(seed, (x + dx) / 2.7, (y + dy) / 2.7, (z + dz) / 2.7))) continue;
			BlockState s = skin.at(f, x + dx, y + dy, z + dz, (dy + ry) / (2 * ry), (1 - d) * Math.min(rx, Math.min(ry, rz)));
			if (soft) f.soft(x + dx, y + dy, z + dz, s); else f.build(x + dx, y + dy, z + dz, s);
		}
	}

	/**
	 * A giant sword standing point down in the ground, its flat facing north and south (turn the frame for
	 * another way). length: the whole of it, of which the lowest tenth is buried. width: half the blade's width.
	 * lean: how far the top leans east for each block of height.
	 */
	public static void sword(Frame f, int x, int y, int z, int length, int width, double lean, Skin blade, Skin edge, Skin hilt, Skin gem) {
		int buried = Math.max(2, length / 10), bladeH = (int) (length * 0.68), guardH = Math.max(1, width / 2), gripH = length - bladeH - guardH - Math.max(2, width);
		int thick = width >= 4 ? 1 : 0;
		for (int dy = -buried; dy < length - buried; dy++) {
			int i = dy + buried, cx = x + (int) Math.round(lean * dy);
			if (i < bladeH) {
				// the point, then the blade
				int hw = Math.min(width, 1 + i / 2);
				for (int a = -hw; a <= hw; a++) {
					int th = Math.abs(a) <= hw / 3 ? thick : 0;
					for (int b = -th; b <= th; b++) {
						BlockState s = (Math.abs(a) == hw ? edge : blade).at(f, cx + a, y + dy, z + b, i / (double) length, hw - Math.abs(a));
						if (dy == -buried) f.anchor(cx + a, y + dy, z + b, s); else f.build(cx + a, y + dy, z + b, s);
					}
				}
			} else if (i < bladeH + guardH) {
				int gw = width * 2 + 1;
				for (int a = -gw; a <= gw; a++) for (int b = -thick - 1; b <= thick + 1; b++)
					f.build(cx + a, y + dy + (Math.abs(a) > gw - 2 ? -1 : 0), z + b, (a == 0 && Math.abs(b) == thick + 1 ? gem : hilt).at(f, cx + a, y + dy, z + b, 0.7, 0));
			} else if (i < bladeH + guardH + gripH) {
				int gr = Math.max(0, width / 3);
				for (int a = -gr; a <= gr; a++) for (int b = -Math.min(gr, thick); b <= Math.min(gr, thick); b++) f.build(cx + a, y + dy, z + b, hilt.at(f, cx + a, y + dy, z + b, 0.85, 0));
			} else {
				int pr = Math.max(1, width / 2);
				for (int a = -pr; a <= pr; a++) for (int b = -Math.min(pr, thick + 1); b <= Math.min(pr, thick + 1); b++)
					if (Math.abs(a) + Math.abs(b) <= pr + 1) f.build(cx + a, y + dy, z + b, (a == 0 ? gem : hilt).at(f, cx + a, y + dy, z + b, 1, 0));
			}
		}
	}
}
