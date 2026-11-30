package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A dome of glass or crystal, on land or under the sea.
 *
 * Under water the inside is a dry place: every open cell in it is marked dry, and three things together keep the
 * sea out, whatever order the chunks are built in and however often they are drawn.
 * <ol>
 * <li>The plan is closed. When a blueprint is finished, any dry cell with something beside or above it that water
 * could enter is closed with glass ({@link Blueprint#plugged} counts them; a dome drawn here has none).</li>
 * <li>A chunk is laid from the top down, a whole layer at a time, so there is never open water above or beside a
 * dry cell within the chunk.</li>
 * <li>Where a dry cell lies on the edge of its chunk and the chunk beyond is not built, glass is laid in its
 * place (a bulkhead); when the chunk beyond is built, the first chunk is looked at again and the glass comes out.</li>
 * </ol>
 * Build inside a dome with {@link Frame#build} (or fill and air), which keep a cell dry; a plain set does not.
 * Roles: GLASS (the shell), RIB (the ribs and the ring at its foot), GLOW (its crown), FLOOR, BASE, WATER.
 */
public final class BlueprintDome {
	private BlueprintDome() {}

	/** A dome that has been drawn: where it stands, and what to build inside. */
	public static final class Dome {
		public final Frame f;
		public final int x, y, z, r, height;
		public final boolean dry;
		Dome(Frame f, int x, int y, int z, int r, int height, boolean dry) { this.f = f; this.x = x; this.y = y; this.z = z; this.r = r; this.height = height; this.dry = dry; }

		/** Is this cell inside the shell? */
		public boolean holds(int px, int py, int pz) { return inside(px - x, py - y, pz - z, r - 1.2, height - 1.2); }

		static boolean inside(double dx, double dy, double dz, double r, double h) { return dy >= 0 && (dx * dx + dz * dz) / (r * r) + dy * dy / (h * h) <= 1; }
	}

	/**
	 * A dome with the middle of its floor at (x, y, z): y is where one stands inside. r: half its width. height: to
	 * its crown. dry: mark the inside as a dry place (under water, or wherever water may stand against it). The
	 * floor is carried down to firm ground, so it may stand on any sea bed.
	 */
	public static Dome dome(Frame f, int x, int y, int z, int r, int height, boolean dry) {
		double rr = r + 0.5, hh = height + 0.5;
		int ribs = Math.max(6, (r / 4) * 2);
		double stepA = Math.PI * 2 / ribs;
		for (int dz = -r - 1; dz <= r + 1; dz++) for (int dx = -r - 1; dx <= r + 1; dx++) {
			double rho = Math.sqrt(dx * dx + dz * dz);
			if (rho > rr) continue;
			// the floor and its footing
			f.anchor(x + dx, y - 1, z + dz, f.pick(rho > rr - 1.5 ? Role.BASE : Role.FLOOR, x + dx, y - 1, z + dz));
			double ang = Math.atan2(dz, dx), off = Math.abs(ang - Math.round(ang / stepA) * stepA) * rho;
			for (int dy = 0; dy <= height; dy++) {
				if (!Dome.inside(dx, dy, dz, rr, hh)) break;
				boolean shell = !Dome.inside(dx + 1, dy, dz, rr, hh) || !Dome.inside(dx - 1, dy, dz, rr, hh) || !Dome.inside(dx, dy, dz + 1, rr, hh) || !Dome.inside(dx, dy, dz - 1, rr, hh) || !Dome.inside(dx, dy + 1, dz, rr, hh);
				if (shell) {
					Role role = rho < 1.5 && dy >= height - 1 ? Role.GLOW : off < 0.6 || dy == 0 ? Role.RIB : Role.GLASS;
					f.set(x + dx, y + dy, z + dz, f.pick(role, x + dx, y + dy, z + dz));
				} else if (dry) f.dry(x + dx, y + dy, z + dz, Blueprint.AIR);
				else f.set(x + dx, y + dy, z + dz, Blueprint.AIR);
			}
		}
		return new Dome(f, x, y, z, r, height, dry);
	}

	/**
	 * The way into a dome under water: a pool in the floor near the wall, joined by a flooded passage under the
	 * shell to a shaft outside. One swims down the shaft, along the passage and up into the dome. Water does not
	 * rise, so the pool stands level with the floor and the dome stays dry. side: which wall it is by.
	 */
	public static void moonPool(Dome d, Direction side) {
		Frame f = d.f.at(d.x, d.y, d.z).facing(side);
		BlockState water = f.pick(Role.WATER, 0, 0, 0);
		int zin = -(d.r - 4), zout = -(d.r + 4);
		// the lining first, then the water in it
		for (int pass = 0; pass < 2; pass++) {
			int g = pass == 0 ? 1 : 0;
			// inside shaft, passage, outside shaft
			box(f, -1 - g, -5 - g, zin - 1 - g, 1 + g, -1, zin + 1 + g, pass, water);
			box(f, -1 - g, -5 - g, zout - 1 - g, 1 + g, -3 + g, zin + 1 + g, pass, water);
			box(f, -1 - g, -5 - g, zout - 1 - g, 1 + g, -1, zout + 1 + g, pass, water);
		}
		// a light at each turn
		f.build(0, -6, zin, f.pick(Role.GLOW, 0, -6, zin));
		f.build(0, -6, zout, f.pick(Role.GLOW, 0, -6, zout));
	}

	private static void box(Frame f, int ax, int ay, int az, int bx, int by, int bz, int pass, BlockState water) {
		for (int x = ax; x <= bx; x++) for (int y = ay; y <= by; y++) for (int z = az; z <= bz; z++)
			f.set(x, y, z, pass == 0 ? f.pick(Role.BASE, x, y, z) : water);
	}

	/**
	 * A doorway through the wall of a dome on land: three wide, four high, framed in the RIB role. Not for a dry
	 * dome: an opening in one would be closed again when the blueprint is finished.
	 */
	public static void door(Dome d, Direction side) {
		if (d.dry) throw new IllegalStateException("A dry dome is entered by its moon pool, not by a door");
		Frame f = d.f.at(d.x, d.y, d.z).facing(side);
		for (int z = -d.r - 1; z <= -d.r + 3; z++) for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++) {
			boolean frame = Math.abs(x) == 2 || y == 4;
			if (frame) { if (f.get(x, y, z) != null && !f.get(x, y, z).isAir()) f.set(x, y, z, f.pick(Role.RIB, x, y, z)); }
			else if (f.get(x, y, z) != null) f.set(x, y, z, Blueprint.AIR);
		}
	}
}
