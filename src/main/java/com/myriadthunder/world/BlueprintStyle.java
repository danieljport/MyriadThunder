package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.myriadthunder.world.Blueprint.AIR;
import static com.myriadthunder.world.Blueprint.hanging;
import static com.myriadthunder.world.Blueprint.slabTop;
import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;
import static com.myriadthunder.world.Blueprint.stairTop;

/**
 * Buildings by court (plan generation 3, Myriad Thunder 2.4.8): the tier a building stands in picks its roof, its
 * openings and its storeys (see {@link #of}, the TierStyle table), and every hall is drawn so that its roof rests
 * on its walls, it is mirror symmetric about the line through its door, and nothing stands in front of a way in.
 *
 * Outer court: a flat roof with a parapet. Inner court: a barrel vault and arched openings. Core and residences:
 * the vault, solid walls, two or three storeys with a stair inside and a balcony on each upper floor.
 *
 * Plans of generation 2 and below never come here, so a sect or town that already stands is drawn as before.
 */
public final class BlueprintStyle {
	private BlueprintStyle() {}

	public enum Roof { CURVED, FLAT, VAULT }

	/**
	 * How a building looks. roof: its roof. arch: arched doorway and window heads. windows: openings in the walls
	 * (a multi-storey building has none). storeys: floors, five blocks apart. sideBalconies: balconies on the two
	 * sides as well as the front (the leader's hall and the elder palaces).
	 */
	public record Look(Roof roof, boolean arch, boolean windows, int storeys, boolean sideBalconies) {
		public static final Look PLAIN = new Look(Roof.CURVED, false, true, 1, false);
		public static final Look OUTER = new Look(Roof.FLAT, false, true, 1, false);
		public static final Look INNER = new Look(Roof.VAULT, true, true, 1, false);
		public Look storeys(int n, boolean sides) { return new Look(roof, arch, n <= 1 && windows, n, sides); }
	}

	/** A way into a building: the middle of its opening at floor level (world coordinates), the side it faces, its width. */
	public record Door(int x, int y, int z, Direction side, int w) {}

	/** A building as drawn, for the audit: its walls (local coordinates), floor, top, door side and its ways in. */
	public static final class Building {
		public final String id;
		public final int ax, az, bx, bz, y, floors;
		public final Direction door;
		public final Roof roof;
		public int top, beam;
		/** The tier it stands in (set by the plot), -1 off a plot. */
		public int tier = -1;
		public final List<Door> doors = new ArrayList<>();
		Building(String id, int ax, int az, int bx, int bz, int y, int floors, Direction door, Roof roof) {
			this.id = id; this.ax = ax; this.az = az; this.bx = bx; this.bz = bz; this.y = y; this.floors = floors; this.door = door; this.roof = roof;
		}
	}

	/* ------------------------------------------------------------------ the TierStyle table */

	private static final Map<String, Look> OVERRIDE = new ConcurrentHashMap<>();

	/** A layout's own look for a piece id, whatever tier it stands in (call when the mod starts). */
	public static void override(String pieceId, Look look) { OVERRIDE.put(pieceId, look); }

	/** Has a layout given this piece a look of its own? */
	public static boolean overridden(String pieceId) { return pieceId != null && OVERRIDE.containsKey(pieceId); }

	/**
	 * The look of a piece by the tier it stands in (not the tier it was made for), or null for a plan older than
	 * generation 3. Pagodas, pavilions and gates draw their own forms and are not changed by this.
	 */
	public static Look of(int v, int tier, String id) {
		if (v < 3) return null;
		Look o = OVERRIDE.get(id);
		if (o != null) return o;
		String kind = id.replaceAll("\\d+$", "");
		return switch (tier) {
			case BlueprintPlot.OUTER -> Look.OUTER;
			case BlueprintPlot.INNER -> Look.INNER;
			case BlueprintPlot.CORE -> switch (kind) {
				case "veinrooms" -> Look.INNER.storeys(3, false);
				case "coreyard", "dining" -> Look.INNER.storeys(2, false);
				default -> Look.INNER;
			};
			default -> switch (kind) {
				case "leader" -> Look.INNER.storeys(3, true);
				case "peak" -> Look.INNER.storeys(2, true);
				case "dining" -> Look.INNER.storeys(2, false);
				default -> Look.INNER;
			};
		};
	}

	/* ------------------------------------------------------------------ a side of a building */

	/**
	 * One face of a rectangle of walls, in its own terms: u along the face from its middle, v inwards from the
	 * face (0 the wall itself, below zero outside).
	 */
	static final class Face {
		final Direction out, along;
		final int ax, az, bx, bz, mid, lo, hi, depth;
		Face(int ax, int az, int bx, int bz, Direction out) {
			this.ax = ax; this.az = az; this.bx = bx; this.bz = bz; this.out = out;
			boolean ns = out.getAxis() == Direction.Axis.Z;
			along = ns ? Direction.EAST : Direction.SOUTH;
			mid = ns ? (ax + bx) / 2 : (az + bz) / 2;
			lo = (ns ? ax : az) - mid; hi = (ns ? bx : bz) - mid;
			depth = ns ? bz - az + 1 : bx - ax + 1;
		}
		int x(int u, int v) { return switch (out) { case NORTH, SOUTH -> mid + u; case WEST -> ax + v; default -> bx - v; }; }
		int z(int u, int v) { return switch (out) { case NORTH -> az + v; case SOUTH -> bz - v; default -> mid + u; }; }
		/** Half the face's length on its shorter side of the middle. */
		int half() { return Math.min(-lo, hi); }
		Direction in() { return out.getOpposite(); }
		Direction toward(int sign) { return sign > 0 ? along : along.getOpposite(); }
	}

	/* ------------------------------------------------------------------ halls */

	/** {@link Blueprint#hall} for plans of generation 3 and up. */
	static void hall(Blueprint b, int ax, int az, int bx, int bz, int y, int h, Pal p, Direction door, int doorW, boolean grand) {
		Look lk = b.look != null ? b.look : Look.PLAIN;
		Face front = new Face(ax, az, bx, bz, door);
		int floors = Math.max(1, Math.min(3, lk.storeys()));
		if (floors > 1 && (front.half() < 4 || front.depth < 7)) floors = 1;   // too small for a stair and a balcony
		boolean windows = floors == 1 && lk.windows();
		int fh = floors > 1 ? 4 : h;
		b.fill(ax - 1, y, az - 1, bx + 1, y, bz + 1, p.base());
		b.fill(ax + 1, y, az + 1, bx - 1, y, bz - 1, p.floor());
		Building bd = new Building(b.drawing, ax, az, bx, bz, y, floors, door, lk.roof());
		for (int k = 0; k < floors; k++) {
			int yb = y + 5 * k;
			walls(b, ax, az, bx, bz, yb, fh, p, windows, lk.arch());
			if (k > 0) storey(b, ax, az, bx, bz, yb, p);
		}
		// the way in
		if (lk.arch()) arch(b, front, y, p, Math.max(3, doorW | 1), Math.min(4, fh - 1), doorW == 1, bd);
		else { b.doorway(ax, az, bx, bz, y, p, door, doorW); opened(b, front, y, doorW, bd); }
		for (int k = 0; k + 1 < floors; k++) flight(b, front, y + 5 * k, k);
		for (int k = 1; k < floors; k++) {
			balcony(b, front, y + 5 * k, p, k == floors - 1, bd);
			if (lk.sideBalconies()) for (Direction s : new Direction[]{front.along, front.along.getOpposite()}) {
				Face side = new Face(ax, az, bx, bz, s);
				if (side.half() >= 4) balcony(b, side, y + 5 * k, p, k == floors - 1, bd);
			}
		}
		int beam = y + 5 * (floors - 1) + fh;
		bd.beam = beam;
		bd.top = switch (lk.roof()) {
			case FLAT -> flat(b, front, beam, p);
			case VAULT -> vault(b, ax, az, bx, bz, beam, p, windows);
			default -> {
				if (grand && floors == 1) b.roof(ax - 2, az - 2, bx + 2, bz + 2, y + 4, p, 2);
				int ov = grand ? 3 : 2;
				b.roof(ax - ov, az - ov, bx + ov, bz + ov, beam + 1, p, -1);
				seal(b, ax, az, bx, bz, beam, p, true);
				yield b.topY((ax + bx) / 2, (az + bz) / 2, beam + 40, beam);
			}
		};
		if (floors > 1) {
			Frame f = Frame.of(b, Palette.of(p));
			for (int k = 1; k < floors; k++) BlueprintLight.fill(f, ax + 1, y + 5 * k + 1, az + 1, bx - 1, y + 5 * k + 4, bz - 1, BlueprintLight.Mode.LANTERNS);
		}
		b.buildings.add(bd);
	}

	/**
	 * The walls of one floor, pillars and windows counted from the middle of each side outwards so that both halves
	 * match: a pillar two from the middle and every fourth after it, a window between each pair.
	 */
	static void walls(Blueprint b, int ax, int az, int bx, int bz, int yb, int fh, Pal p, boolean windows, boolean arched) {
		for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
			int a = Blueprint.along(x, z, ax, az, bx, bz);
			if (a < 0) continue;
			boolean corner = (x == ax || x == bx) && (z == az || z == bz);
			int len = (z == az || z == bz) ? bx - ax : bz - az, off = Math.abs(2 * a - len) / 2;
			boolean pillar = corner || off % 4 == 2;
			boolean window = windows && !pillar && off % 4 == 0;
			Direction in = z == az ? Direction.SOUTH : z == bz ? Direction.NORTH : x == ax ? Direction.EAST : Direction.WEST;
			for (int yy = yb + 1; yy <= yb + fh; yy++) {
				BlockState s;
				if (pillar) s = p.pillar();
				else if (yy == yb + fh) s = p.beam();
				else if (window && yy >= yb + 2 && yy <= Math.min(yb + 3, yb + fh - 1)) s = st(p.fence());
				else if (window && arched && yy == yb + 4) s = stairTop(p.rs(), in);
				else s = p.wall();
				b.set(x, yy, z, s);
			}
		}
	}

	/** An upper floor: a painted band at the floor line, the floor, a stepped eave of slabs, and brackets under it at each pillar. */
	static void storey(Blueprint b, int ax, int az, int bx, int bz, int yb, Pal p) {
		b.fill(ax + 1, yb, az + 1, bx - 1, yb, bz - 1, p.floor());
		for (int x = ax - 1; x <= bx + 1; x++) for (int z = az - 1; z <= bz + 1; z++) {
			boolean ring = x == ax || x == bx || z == az || z == bz, outer = x == ax - 1 || x == bx + 1 || z == az - 1 || z == bz + 1;
			if (ring && !outer && x >= ax && x <= bx && z >= az && z <= bz) b.set(x, yb, z, p.beam());
			if (!outer) continue;
			b.set(x, yb, z, slabTop(p.rslab()));
			// a bracket under the eave wherever a pillar stands behind it
			int wx = Math.max(ax, Math.min(bx, x)), wz = Math.max(az, Math.min(bz, z));
			if ((wx == x || wz == z) && b.get(wx, yb - 1, wz) == p.pillar()) {
				Direction toWall = x < ax ? Direction.EAST : x > bx ? Direction.WEST : z < az ? Direction.SOUTH : Direction.NORTH;
				b.set(x, yb - 1, z, stairTop(p.rs(), toWall));
			}
		}
	}

	/**
	 * A rounded opening in the middle of a face: w wide (odd), h high, its top corners turned with stairs, a step and
	 * a lantern either side. door: a wooden door in the middle with lattice to either side, for a room that is shut.
	 */
	static void arch(Blueprint b, Face fc, int yb, Pal p, int w, int h, boolean door, Building bd) {
		int half = w / 2;
		for (int u = -half; u <= half; u++) {
			int x = fc.x(u, 0), z = fc.z(u, 0);
			for (int yy = yb + 1; yy <= yb + h; yy++) b.set(x, yy, z, AIR);
			if (half > 0 && Math.abs(u) == half) b.set(x, yb + h, z, stairTop(p.rs(), fc.toward(u)));
			if (door && u != 0) for (int yy = yb + 1; yy < yb + h; yy++) b.set(x, yy, z, st(p.fence()));
			if (bd != null) b.set(fc.x(u, -2), yb, fc.z(u, -2), stair(Blocks.STONE_BRICK_STAIRS, fc.in()));
		}
		if (door) { b.door(fc.x(0, 0), yb + 1, fc.z(0, 0), fc.out); if (h >= 4) b.set(fc.x(0, 0), yb + 3, fc.z(0, 0), st(p.fence())); }
		// 2.4.28 (plan 11): a sect hall's open arched way has a pair of large doors, standing open, swung in: tall in a way three wide, grand in five
		else if (b.v >= 11 && b.sect != null && bd != null && h >= 4 && (w == 3 || w == 5)) {
			var big = com.myriadthunder.V6Wares.LARGE_DOOR.get((w == 3 ? "tall_door_" : "grand_door_") + Blueprint.doorStyle(b.sect));
			b.leaves(big, half, fc.x(0, 0), yb + 1, fc.z(0, 0), fc.along, fc.in(), p.pillar());
		}
		for (int s = -1; s <= 1; s += 2) {
			int x = fc.x(s * (half + 1), -1), z = fc.z(s * (half + 1), -1);
			b.set(x, yb + 3, z, hanging(Blocks.LANTERN));
			b.set(x, yb + 4, z, st(Blocks.IRON_CHAIN));
		}
		opened(b, fc, yb, w, bd);
	}

	/** A way in has been cut: note it and keep the ground in front of it clear (3 deep, a block wider each side). */
	static void opened(Blueprint b, Face fc, int yb, int w, Building bd) {
		int half = w / 2;
		if (bd != null) bd.doors.add(new Door(b.ox + fc.x(0, 0), b.oy + yb + 1, b.oz + fc.z(0, 0), fc.out, w));
		for (int u = -half - 1; u <= half + 1; u++) for (int v = -1; v >= -3; v--) b.keepClear(fc.x(u, v), fc.z(u, v), yb, yb + 2);
	}

	/** A straight flight of five stairs along the back wall, up to the next floor; floors alternate the way it runs. */
	static void flight(Blueprint b, Face fc, int yb, int k) {
		int v = fc.depth - 2 - (k & 1), sign = (k & 1) == 0 ? 1 : -1;
		BlockState st = stair(Blocks.SPRUCE_STAIRS, fc.toward(sign));
		for (int i = 0; i <= 4; i++) {
			int u = sign * (i - 2);
			b.set(fc.x(u, v), yb + 1 + i, fc.z(u, v), st);
			if (i >= 1 && i <= 3) b.set(fc.x(u, v), yb + 5, fc.z(u, v), AIR);   // headroom: a head passes the floor above while stepping up
		}
	}

	/**
	 * A balcony on an upper floor: four deep (so the three before its doorway stay clear), the floor on a course of
	 * slabs, a rail with a pillar at each outer corner up to the eave, a lantern at each end, and an arched doorway
	 * from the room. The floor above, or on the top floor a slab roof, keeps the rain off.
	 */
	static void balcony(Blueprint b, Face fc, int yb, Pal p, boolean top, Building bd) {
		int bh = Math.max(3, Math.min(fc.half() - 1, 4)), deep = 4;
		for (int u = -bh; u <= bh; u++) for (int v = -1; v >= -deep; v--) {
			int x = fc.x(u, v), z = fc.z(u, v);
			b.set(x, yb, z, p.floor());
			b.set(x, yb - 1, z, slabTop(p.rslab()));
			for (int yy = yb + 1; yy <= yb + 4; yy++) b.set(x, yy, z, AIR);
			boolean edge = v == -deep || Math.abs(u) == bh;
			if (edge && Math.abs(u) == bh && v == -deep) for (int yy = yb + 1; yy <= yb + 4; yy++) b.set(x, yy, z, p.pillar());
			else if (edge) b.set(x, yb + 1, z, st(p.fence()));
		}
		for (int s = -1; s <= 1; s += 2) b.set(fc.x(s * (bh - 1), -deep + 1), yb + 4, fc.z(s * (bh - 1), -deep + 1), hanging(Blocks.LANTERN));
		if (top) for (int u = -bh - 1; u <= bh + 1; u++) for (int v = -1; v >= -deep - 1; v--) b.set(fc.x(u, v), yb + 5, fc.z(u, v), st(p.rslab()));
		// the doorway onto it: three wide, rounded at the top
		for (int u = -1; u <= 1; u++) {
			int x = fc.x(u, 0), z = fc.z(u, 0);
			for (int yy = yb + 1; yy <= yb + 3; yy++) b.set(x, yy, z, AIR);
			if (u != 0) b.set(x, yb + 3, z, stairTop(p.rs(), fc.toward(u)));
		}
		opened(b, fc, yb, 3, bd);
	}

	/* ------------------------------------------------------------------ roofs */

	/**
	 * Fill each wall column from its top up to the first roof block over it, from the plan itself (not the world),
	 * so that no slit is left under the eaves. ring: only the edge of the rectangle (walls); else every column (a
	 * gatehouse). Pillar columns carry on as pillar; others are wall with the beam on the top row.
	 */
	static void seal(Blueprint b, int ax, int az, int bx, int bz, int yTop, Pal p, boolean ring) {
		for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
			if (ring && Blueprint.along(x, z, ax, az, bx, bz) < 0) continue;
			BlockState under = b.get(x, yTop, z);
			if (under == null || under.isAir()) continue;
			int hit = Integer.MIN_VALUE;
			for (int yy = yTop + 1; yy <= yTop + 8; yy++) { BlockState s = b.get(x, yy, z); if (s != null && !s.isAir()) { hit = yy; break; } }
			if (hit == Integer.MIN_VALUE || hit == yTop + 1) continue;
			boolean pillar = under == p.pillar();
			for (int yy = yTop + 1; yy < hit; yy++) b.set(x, yy, z, pillar ? p.pillar() : yy == hit - 1 ? p.beam() : p.wall());
		}
	}

	/** How many wall columns have air between the beam on top of them and the roof over them (the O17 check). */
	public static int gaps(Blueprint b, Building bd) {
		int n = 0;
		for (int x = bd.ax; x <= bd.bx; x++) for (int z = bd.az; z <= bd.bz; z++) {
			if (Blueprint.along(x, z, bd.ax, bd.az, bd.bx, bd.bz) < 0) continue;
			BlockState w = b.get(x, bd.beam, z);
			if (w == null || w.isAir()) continue;
			int hit = Integer.MAX_VALUE;
			for (int yy = bd.beam + 1; yy <= Math.max(bd.top, bd.beam + 1) + 1; yy++) { BlockState s = b.get(x, yy, z); if (s != null && !s.isAir()) { hit = yy; break; } }
			if (hit > bd.beam + 1) n++;
		}
		return n;
	}

	/** A flat roof: an eave slab round the walls, a deck, a parapet one block high, a spout out of each side near the back. */
	static int flat(Blueprint b, Face fc, int yb, Pal p) {
		int ax = fc.ax, az = fc.az, bx = fc.bx, bz = fc.bz;
		for (int x = ax - 1; x <= bx + 1; x++) for (int z = az - 1; z <= bz + 1; z++) {
			boolean outer = x == ax - 1 || x == bx + 1 || z == az - 1 || z == bz + 1;
			boolean ring = !outer && (x == ax || x == bx || z == az || z == bz);
			boolean corner = (x == ax || x == bx) && (z == az || z == bz);
			if (outer) b.set(x, yb, z, slabTop(p.rslab()));
			else if (ring) {
				b.set(x, yb + 1, z, p.beam());
				b.set(x, yb + 2, z, corner ? p.pillar() : p.wall());
				if (corner) b.set(x, yb + 3, z, st(p.rslab()));
			} else b.set(x, yb + 1, z, st(p.rfull()));
		}
		// a spout out of each side wall near the back
		for (int s = -1; s <= 1; s += 2) {
			Face side = new Face(ax, az, bx, bz, fc.toward(s));
			int u = fc.out == Direction.NORTH || fc.out == Direction.WEST ? side.hi - 1 : side.lo + 1;
			b.set(side.x(u, -1), yb + 1, side.z(u, -1), stairTop(p.rs(), side.in()));
		}
		return yb + 3;
	}

	/**
	 * A barrel vault over a rectangle of walls: a low curve (rising 3 to 6 over the short span) of slabs and stairs,
	 * the ridge along the long side, the ends closed by a wall to the curve and overhanging by one. Every column of
	 * the shell reaches down to the one outside it, so no gap shows, and the wall line starts on the beam.
	 * window: a small opening in each end wall.
	 */
	static int vault(Blueprint b, int ax, int az, int bx, int bz, int yb, Pal p, boolean window) {
		boolean alongX = bx - ax >= bz - az;
		int s0 = (alongX ? az : ax) - 1, s1 = (alongX ? bz : bx) + 1, l0 = (alongX ? ax : az) - 1, l1 = (alongX ? bx : bz) + 1;
		int n = s1 - s0 + 1, ye = yb + 1;
		double c = (s0 + s1) / 2.0, r = (s1 - s0) / 2.0;
		int rise = Math.max(3, Math.min(6, (int) Math.round((s1 - s0 - 2) / 4.0)));
		int[] h2 = new int[n], t = new int[n], low = new int[n];
		for (int i = 0; i < n; i++) {
			double q = (s0 + i - c) / r;
			h2[i] = Math.max(1, (int) Math.round(2 * rise * Math.sqrt(Math.max(0, 1 - q * q))));
			t[i] = (h2[i] + 1) / 2 - 1;
		}
		for (int i = 0; i < n; i++) {
			int s = s0 + i;
			boolean eave = i == 0 || i == n - 1, wall = i == 1 || i == n - 2;
			int outer = s < c ? i - 1 : i + 1;
			low[i] = eave ? t[i] : wall ? 0 : t[outer];
		}
		int topY = ye;
		for (int l = l0; l <= l1; l++) for (int i = 0; i < n; i++) {
			int s = s0 + i, x = alongX ? l : s, z = alongX ? s : l;
			int inner = Math.abs(s0 + i - c) < 0.75 ? i : s < c ? i + 1 : i - 1;
			for (int k = low[i]; k < t[i]; k++) b.set(x, ye + k, z, st(p.rfull()));
			BlockState top;
			if ((h2[i] & 1) != 0) top = st(p.rslab());
			else if (inner != i && t[inner] > t[i]) {
				Direction up = alongX ? (s < c ? Direction.SOUTH : Direction.NORTH) : (s < c ? Direction.EAST : Direction.WEST);
				top = stair(p.rs(), up);
			} else top = st(p.rfull());
			b.set(x, ye + t[i], z, top);
			topY = Math.max(topY, ye + t[i]);
			// the end walls, up to the shell
			if ((l == l0 + 1 || l == l1 - 1) && i > 1 && i < n - 2) {
				for (int k = 0; k < low[i]; k++) b.set(x, ye + k, z, p.wall());
				boolean mid = Math.abs(s - c) < 0.75;
				if (window && mid && low[i] >= 3) { b.set(x, ye + 1, z, st(p.fence())); if (low[i] >= 4) b.set(x, ye + 2, z, st(p.fence())); }
			}
		}
		return topY;
	}

	/* ------------------------------------------------------------------ the way in */

	/** Things that may not stand in front of a door: fences and gates, walls, rails, bars and panes, leaves, trunks, crops, furniture. */
	public static boolean obstructs(BlockState s) {
		Block k = s.getBlock();
		return k instanceof FenceBlock || k instanceof FenceGateBlock || k instanceof WallBlock || k instanceof IronBarsBlock || k instanceof LeavesBlock
			|| k instanceof CropBlock || s.is(BlockTags.LOGS) || s.hasBlockEntity() || k == Blocks.BARREL;
	}
}
