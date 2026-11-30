package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;

/**
 * The small parts every shape in the toolkit is drawn with: a {@link Frame} to draw in, a {@link Palette} of
 * {@link Mat}erials named by {@link Role}, flat {@link Shape}s for outlines, and noise that gives the same answer
 * for the same place every time it is asked.
 *
 * Nothing here reads the world or keeps state between calls: a plan drawn twice from the same seed is the same
 * plan, whatever thread draws it and whatever order its chunks are laid in.
 */
public final class BlueprintKit {
	private BlueprintKit() {}

	/* ------------------------------------------------------------------ noise */

	public static long mix(long seed, int x, int y, int z) {
		long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
		h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32;
		return h;
	}

	/** A number from 0 up to (not including) 1 that belongs to this place. */
	public static double rnd(long seed, int x, int y, int z) { return (mix(seed, x, y, z) >>> 11) * 0x1.0p-53; }

	private static double smooth(double t) { return t * t * (3 - 2 * t); }

	/** Smooth noise over a plane, from -1 to 1. One unit of x or z is one lump. */
	public static double noise(long seed, double x, double z) {
		int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
		double fx = smooth(x - xi), fz = smooth(z - zi);
		double a = rnd(seed, xi, 0, zi), b = rnd(seed, xi + 1, 0, zi), c = rnd(seed, xi, 0, zi + 1), d = rnd(seed, xi + 1, 0, zi + 1);
		return ((a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz) * 2 - 1;
	}

	/** Smooth noise through space, from -1 to 1. */
	public static double noise(long seed, double x, double y, double z) {
		int yi = (int) Math.floor(y);
		double fy = smooth(y - yi);
		return noise(seed + yi * 0x632BE59BD9B4E019L, x, z) * (1 - fy) + noise(seed + (yi + 1) * 0x632BE59BD9B4E019L, x, z) * fy;
	}

	/** Two layers of plane noise, the second finer and fainter: rock edges, shorelines, canopies. */
	public static double rough(long seed, double x, double z) { return noise(seed, x, z) * 0.67 + noise(seed + 77, x * 2.3, z * 2.3) * 0.33; }

	/* ------------------------------------------------------------------ materials */

	/** One material: a block, or several that take turns from place to place so a surface does not read as tiled. */
	public static final class Mat {
		final BlockState[] states;
		final int[] upTo;
		final int total;
		final double patch;

		private Mat(BlockState[] states, int[] weights, double patch) {
			this.states = states;
			this.upTo = new int[weights.length];
			int t = 0;
			for (int i = 0; i < weights.length; i++) { t += weights[i]; upTo[i] = t; }
			this.total = t;
			this.patch = patch;
		}

		public static Mat of(BlockState s) { return new Mat(new BlockState[]{s}, new int[]{1}, 0); }
		public static Mat of(Block b) { return of(b.defaultBlockState()); }

		/** Blocks (a Block or a BlockState) each followed by its weight: mix(STONE, 6, ANDESITE, 2, TUFF, 1). */
		public static Mat mix(Object... blockThenWeight) {
			int n = blockThenWeight.length / 2;
			BlockState[] s = new BlockState[n];
			int[] w = new int[n];
			for (int i = 0; i < n; i++) {
				Object o = blockThenWeight[i * 2];
				s[i] = o instanceof Block b ? b.defaultBlockState() : (BlockState) o;
				w[i] = (Integer) blockThenWeight[i * 2 + 1];
			}
			return new Mat(s, w, 0);
		}

		/** The same blocks in the same shares, but gathered in patches about this many blocks across. */
		public Mat patches(double size) { return new Mat(states, weights(), size); }

		private int[] weights() {
			int[] w = new int[upTo.length];
			for (int i = 0; i < w.length; i++) w[i] = upTo[i] - (i == 0 ? 0 : upTo[i - 1]);
			return w;
		}

		public BlockState first() { return states[0]; }
		public boolean single() { return states.length == 1; }

		/** The block for a place. The same place always gets the same block. */
		public BlockState at(long seed, int x, int y, int z) {
			if (states.length == 1) return states[0];
			double r = patch > 0 ? Math.min(0.999, Math.max(0, (noise(seed, x / patch, y / patch + 31.7, z / patch) + noise(seed + 5, x / patch + 9.1, z / patch) * 0.5 + 1.5) / 3.0 * 0.7 + rnd(seed, x, y, z) * 0.3)) : rnd(seed, x, y, z);
			int k = (int) (r * total);
			for (int i = 0; i < upTo.length; i++) if (k < upTo[i]) return states[i];
			return states[states.length - 1];
		}
	}

	/** What a material is for. A shape asks its frame's palette for a role, never for a block. */
	public enum Role {
		ROCK, ROCK_BAND, SOIL, TURF, CLOUD, GLASS, RIB, GLOW, LOG, LEAF, VINE, PLANK, DECK, RAIL, LANTERN,
		ROOF, ROOF_SLAB, ROOF_FULL, TRIM, RIDGE, PILLAR, WALL, BASE, FLOOR, BEAM, BED, WINDOW, STEP, WATER, LAVA,
		/** A clean stair of a sect's paving, and its slab (S19): one block a tread, no cracked or mossy brick. Falls back to STEP and DECK. */
		STAIR, STAIR_SLAB
	}

	/** The materials of a place, by role. Start from a 2.0.0 Pal or from nature, then change what differs. */
	public static final class Palette {
		final EnumMap<Role, Mat> mats = new EnumMap<>(Role.class);
		Pal pal;
		/** The sect whose look this is (for its banners), or null. */
		public String id;

		public static Palette natural() {
			Palette p = new Palette();
			p.with(Role.ROCK, Mat.mix(Blocks.STONE, 7, Blocks.ANDESITE, 2, Blocks.COBBLESTONE, 1).patches(5));
			p.with(Role.ROCK_BAND, Mat.mix(Blocks.TUFF, 3, Blocks.DEEPSLATE, 1).patches(6));
			p.with(Role.SOIL, Blocks.DIRT).with(Role.TURF, Blocks.GRASS_BLOCK);
			p.with(Role.CLOUD, Mat.mix(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE), 3, Blocks.STAINED_GLASS.pick(net.minecraft.world.item.DyeColor.WHITE), 2).patches(4));
			p.with(Role.GLASS, Blocks.GLASS).with(Role.RIB, Blocks.SEA_LANTERN).with(Role.GLOW, Blocks.SEA_LANTERN);
			p.with(Role.LOG, Blocks.OAK_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.OAK_LEAVES)).with(Role.VINE, Blueprint.leaves(Blocks.OAK_LEAVES));
			p.with(Role.PLANK, Blocks.SPRUCE_PLANKS).with(Role.DECK, Blocks.SPRUCE_SLAB).with(Role.RAIL, Blocks.SPRUCE_FENCE).with(Role.LANTERN, Blocks.LANTERN);
			p.with(Role.ROOF, Blocks.DEEPSLATE_TILE_STAIRS).with(Role.ROOF_SLAB, Blocks.DEEPSLATE_TILE_SLAB).with(Role.ROOF_FULL, Blocks.DEEPSLATE_TILES);
			p.with(Role.PILLAR, Blocks.STRIPPED_DARK_OAK_LOG).with(Role.WALL, Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.WHITE)).with(Role.BASE, Blocks.STONE_BRICKS);
			p.with(Role.FLOOR, Blocks.POLISHED_ANDESITE).with(Role.BEAM, Blocks.DARK_OAK_PLANKS).with(Role.WINDOW, Blocks.DARK_OAK_FENCE);
			p.with(Role.BED, Mat.mix(Blocks.GRAVEL, 3, Blocks.STONE, 2, Blocks.MOSSY_COBBLESTONE, 1).patches(3));
			p.with(Role.STEP, Blocks.STONE_BRICK_STAIRS).with(Role.WATER, Blocks.WATER).with(Role.LAVA, Blocks.LAVA);
			return p;
		}

		/** The roles a 2.0.0 look gives, with nature filling in the rest. */
		public static Palette of(Pal pal) {
			Palette p = natural();
			p.pal = pal;
			p.with(Role.ROOF, pal.rs()).with(Role.ROOF_SLAB, pal.rslab()).with(Role.ROOF_FULL, pal.rfull());
			p.with(Role.PILLAR, pal.pillar()).with(Role.BASE, pal.base()).with(Role.FLOOR, pal.floor()).with(Role.BEAM, pal.beam());
			if (pal.wall() != null) p.with(Role.WALL, pal.wall());
			p.with(Role.RAIL, pal.fence()).with(Role.WINDOW, pal.fence());
			return p;
		}

		public Palette with(Role r, Mat m) { mats.put(r, m); return this; }
		public Palette with(Role r, Block b) { return with(r, Mat.of(b)); }
		public Palette with(Role r, BlockState s) { return with(r, Mat.of(s)); }

		/** A copy, so one sect's changes do not leak into another's. */
		public Palette copy() { Palette p = new Palette(); p.mats.putAll(mats); p.pal = pal; p.id = id; return p; }

		public Mat get(Role r) {
			Mat m = mats.get(r);
			if (m != null) return m;
			// trim and ridge fall back to the roof itself
			return switch (r) { case TRIM -> get(Role.ROOF_SLAB); case RIDGE -> get(Role.ROOF_FULL); case STAIR -> get(Role.STEP); case STAIR_SLAB -> get(Role.DECK); default -> throw new IllegalStateException("The palette has nothing for " + r); };
		}

		/** The 2.0.0 look this palette was made from, for hall, gate and wall. */
		public Pal pal() {
			if (pal == null) pal = new Pal(get(Role.ROOF).first().getBlock(), get(Role.ROOF_SLAB).first().getBlock(), get(Role.ROOF_FULL).first().getBlock(), get(Role.PILLAR).first(), get(Role.WALL).first(),
				get(Role.BASE).first(), get(Role.FLOOR).first(), get(Role.BEAM).first(), get(Role.RAIL).first().getBlock(), net.minecraft.world.item.DyeColor.RED);
			return pal;
		}
	}

	/* ------------------------------------------------------------------ flat shapes */

	/** An outline on the ground. sd: how far a point is outside it (negative inside), in blocks. */
	public interface Shape {
		double sd(double x, double z);
		/** The rectangle that holds it: {x0, z0, x1, z1}. */
		int[] box();

		static Shape rect(int ax, int az, int bx, int bz) {
			return new Shape() {
				public double sd(double x, double z) {
					double dx = Math.max(ax - x, x - bx), dz = Math.max(az - z, z - bz);
					return dx > 0 && dz > 0 ? Math.sqrt(dx * dx + dz * dz) : Math.max(dx, dz);
				}
				public int[] box() { return new int[]{ax, az, bx, bz}; }
			};
		}

		static Shape ellipse(double cx, double cz, double rx, double rz) {
			return new Shape() {
				public double sd(double x, double z) {
					double dx = (x - cx) / rx, dz = (z - cz) / rz;
					return (Math.sqrt(dx * dx + dz * dz) - 1) * Math.min(rx, rz);
				}
				public int[] box() { return new int[]{(int) Math.floor(cx - rx), (int) Math.floor(cz - rz), (int) Math.ceil(cx + rx), (int) Math.ceil(cz + rz)}; }
			};
		}

		/** A regular figure of n sides (6: hexagon, 8: octagon), flat side to the south. r: centre to the middle of a side. */
		static Shape sides(double cx, double cz, double r, int n) {
			return new Shape() {
				public double sd(double x, double z) {
					double a = Math.atan2(z - cz, x - cx), d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)), step = Math.PI * 2 / n;
					double off = a - Math.PI / 2 - Math.round((a - Math.PI / 2) / step) * step;
					return d * Math.cos(off) - r;
				}
				public int[] box() { int R = (int) Math.ceil(r / Math.cos(Math.PI / n)) + 1; return new int[]{(int) Math.floor(cx - R), (int) Math.floor(cz - R), (int) Math.ceil(cx + R), (int) Math.ceil(cz + R)}; }
			};
		}

		/** The same outline with a rough, natural edge: it moves in and out by up to amp blocks, in lumps this long. */
		default Shape rough(long seed, double amp, double lump) {
			Shape s = this;
			return new Shape() {
				public double sd(double x, double z) { return s.sd(x, z) + BlueprintKit.rough(seed, x / lump, z / lump) * amp; }
				public int[] box() { int[] b = s.box(); int a = (int) Math.ceil(amp); return new int[]{b[0] - a, b[1] - a, b[2] + a, b[3] + a}; }
			};
		}

		/** The outline grown (or, with a negative number, shrunk) by so many blocks. */
		default Shape grow(double by) {
			Shape s = this;
			return new Shape() {
				public double sd(double x, double z) { return s.sd(x, z) - by; }
				public int[] box() { int[] b = s.box(); int a = (int) Math.ceil(Math.max(0, by)); return new int[]{b[0] - a, b[1] - a, b[2] + a, b[3] + a}; }
			};
		}
	}

	/* ------------------------------------------------------------------ the frame */

	/**
	 * Where a shape is drawn: a blueprint, a point in it that counts as (0, 0, 0), a quarter turn, and a palette.
	 * Draw a pavilion once facing north and stamp it four ways round by turning the frame; blocks that have a
	 * facing (stairs, doors, logs on their side) turn with it.
	 *
	 * Budget: every block drawn counts against the blueprint's allowance ({@link Blueprint#MAX_CELLS}); past it
	 * the plan is cut short and reported, never the server. The time a chunk takes to lay is the job's concern
	 * ({@link Blueprint.Job}), whatever the shapes in it.
	 */
	public static final class Frame {
		public final Blueprint b;
		public final Palette pal;
		public final int ox, oy, oz;
		public final Rotation rot;
		public final long seed;

		Frame(Blueprint b, Palette pal, int ox, int oy, int oz, Rotation rot, long seed) { this.b = b; this.pal = pal; this.ox = ox; this.oy = oy; this.oz = oz; this.rot = rot; this.seed = seed; }

		public static Frame of(Blueprint b, Palette pal) { return new Frame(b, pal, 0, 0, 0, Rotation.NONE, b.seed); }

		/** A frame whose origin is this point of this frame. */
		public Frame at(int x, int y, int z) { return new Frame(b, pal, bx(x, z), oy + y, bz(x, z), rot, seed); }
		public Frame with(Palette p) { return new Frame(b, p, ox, oy, oz, rot, seed); }
		/** A frame for something of its own, so its noise differs from its neighbour's. */
		public Frame salt(long s) { return new Frame(b, pal, ox, oy, oz, rot, mix(seed, (int) s, (int) (s >>> 32), 17)); }
		/** Turned a quarter turn clockwise (seen from above) so many times. */
		public Frame turned(int quarters) { return new Frame(b, pal, ox, oy, oz, rot.getRotated(Rotation.values()[Math.floorMod(quarters, 4)]), seed); }
		/** Turned so that what was drawn facing north (towards -z) faces this way. */
		public Frame facing(Direction d) { return turned(switch (d) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; }); }

		/** Frame coordinates to the blueprint's. */
		public int bx(int x, int z) { return ox + switch (rot) { case CLOCKWISE_90 -> -z; case CLOCKWISE_180 -> -x; case COUNTERCLOCKWISE_90 -> z; default -> x; }; }
		public int bz(int x, int z) { return oz + switch (rot) { case CLOCKWISE_90 -> x; case CLOCKWISE_180 -> -z; case COUNTERCLOCKWISE_90 -> -x; default -> z; }; }
		public Direction dir(Direction d) { return rot.rotate(d); }
		BlockState turn(BlockState s) { return rot == Rotation.NONE ? s : s.rotate(rot); }

		public BlockState pick(Role r, int x, int y, int z) { return pal.get(r).at(seed + r.ordinal() * 31L, bx(x, z), oy + y, bz(x, z)); }
		public BlockState pick(Mat m, int x, int y, int z) { return m.at(seed, bx(x, z), oy + y, bz(x, z)); }

		public void set(int x, int y, int z, BlockState s) { b.set(bx(x, z), oy + y, bz(x, z), turn(s)); }
		public void set(int x, int y, int z, Role r) { b.set(bx(x, z), oy + y, bz(x, z), pick(r, x, y, z)); }
		public void set(int x, int y, int z, Mat m) { b.set(bx(x, z), oy + y, bz(x, z), pick(m, x, y, z)); }
		/** Only where nothing is planned, and laid only where the world has nothing firm. */
		public void soft(int x, int y, int z, BlockState s) { b.soft(bx(x, z), oy + y, bz(x, z), turn(s)); }
		/** Carried on down to firm ground. */
		public void anchor(int x, int y, int z, BlockState s) { b.anchor(bx(x, z), oy + y, bz(x, z), turn(s)); }
		/** A cell of a dry place. */
		public void dry(int x, int y, int z, BlockState s) { b.dry(bx(x, z), oy + y, bz(x, z), turn(s)); }
		/** The same as set; kept so that drawing code can say it is building inside something. */
		public void build(int x, int y, int z, BlockState s) { b.build(bx(x, z), oy + y, bz(x, z), turn(s)); }
		public BlockState get(int x, int y, int z) { return b.get(bx(x, z), oy + y, bz(x, z)); }
		public boolean isDry(int x, int y, int z) { return b.isDry(bx(x, z), oy + y, bz(x, z)); }

		public void fill(int ax, int ay, int az, int cx, int cy, int cz, BlockState s) {
			for (int x = Math.min(ax, cx); x <= Math.max(ax, cx); x++) for (int z = Math.min(az, cz); z <= Math.max(az, cz); z++)
				for (int y = Math.min(ay, cy); y <= Math.max(ay, cy); y++) build(x, y, z, s);
		}
		public void fill(int ax, int ay, int az, int cx, int cy, int cz, Role r) {
			for (int x = Math.min(ax, cx); x <= Math.max(ax, cx); x++) for (int z = Math.min(az, cz); z <= Math.max(az, cz); z++)
				for (int y = Math.min(ay, cy); y <= Math.max(ay, cy); y++) build(x, y, z, pick(r, x, y, z));
		}
		public void air(int ax, int ay, int az, int cx, int cy, int cz) { fill(ax, ay, az, cx, cy, cz, Blueprint.AIR); }

		/* the ground */
		/** Level a column at a height (the surface block sits just under it). strataId: from {@link Blueprint#strata}, or 0. */
		public void column(int x, int z, int h, BlockState top, int strataId) { b.column(bx(x, z), bz(x, z), oy + h, top, strataId); }
		/** Change the surface block of a column already levelled (keeps height and strata). */
		public void retop(int x, int z, BlockState top) { b.retop(bx(x, z), bz(x, z), top); }
		public void drape(int x, int z, BlockState top) { b.drape(bx(x, z), bz(x, z), top); }
		public void ease(int x, int z, int h, double frac) { b.ease(bx(x, z), bz(x, z), oy + h, frac); }
		public boolean levelled(int x, int z) { return b.levelled(bx(x, z), bz(x, z)); }
		/** The levelled height of a column in this frame (0 where the plan does not level). */
		public int gh(int x, int z) { return b.gh(bx(x, z), bz(x, z)) - oy; }
		/** The first free height over whatever the plan has at a column: its ground, and anything drawn on it up to yMax. */
		public int surface(int x, int z, int yMax) {
			int g = levelled(x, z) ? gh(x, z) : Integer.MIN_VALUE;
			int t = b.topY(bx(x, z), bz(x, z), oy + yMax, levelled(x, z) ? oy + g : oy + yMax - 96);
			return t == Integer.MIN_VALUE ? g : Math.max(g, t - oy + 1);
		}

		/** The surface block of a column the plan levels or drapes, or null where the land is left as it is. */
		public BlockState top(int x, int z) { return b.top(bx(x, z), bz(x, z)); }
		/** Stand something small on the ground of a column, whatever height it turns out to have (see {@link Blueprint#plant}). */
		public void plant(int x, int z, BlockState... stack) { b.plant(bx(x, z), bz(x, z), stack); }
		/** Register strata (see {@link Blueprint#strata}); returns the id to give to column. */
		public int strata(Blueprint.Strata s) { return b.strata(s); }

		public void post(String role, int x, int y, int z) { b.post(role, bx(x, z), oy + y, bz(x, z)); }
		/** A named place (see {@link Blueprint#zone}), given in this frame. */
		public WorldData.Zone zone(String name, String label, int ax, int ay, int az, int cx, int cy, int cz, int minRank, double qi, double body) {
			WorldData.Zone zn = b.zone(name, label, bx(ax, az), oy + ay, bz(ax, az), bx(cx, cz), oy + cy, bz(cx, cz), minRank, qi, body);
			return zn;
		}

		/* the 2.0.0 buildings, drawn in this frame so that a piece can be turned to face its path */
		private boolean quarter() { return rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90; }
		/** A hall (see {@link Blueprint#hall}) with the frame's own look. */
		public void hall(int ax, int az, int cx, int cz, int y, int h, Direction door, int doorW, boolean grand) {
			int x0 = bx(ax, az), z0 = bz(ax, az), x1 = bx(cx, cz), z1 = bz(cx, cz);
			b.hall(Math.min(x0, x1), Math.min(z0, z1), Math.max(x0, x1), Math.max(z0, z1), oy + y, h, pal.pal(), dir(door), doorW, grand);
		}
		/** A pagoda (see {@link Blueprint#pagoda}) whose door faces this frame's south. */
		public void pagoda(int x, int z, int y, int floors, int r) {
			int px = bx(x, z), pz = bz(x, z);
			b.pagoda(px, pz, oy + y, floors, r, pal.pal());
			if (rot == Rotation.NONE) return;
			// the 2.0.0 pagoda opens to the south of the plan: close that and open the side that faces this frame's south
			for (int yy = 1; yy <= 2; yy++) { b.set(px, oy + y + yy, pz + r, pal.pal().wall()); b.set(bx(x, z + r), oy + y + yy, bz(x, z + r), Blueprint.AIR); }
		}
		/** A gatehouse through a wall that runs east to west in this frame (alongX) or north to south. */
		public void gate(int x, int z, int y, int half, boolean alongX) { b.gate(bx(x, z), bz(x, z), oy + y, half, alongX != quarter(), pal.pal()); }
		/** A 2.4.8 gatehouse with towers through a wall that runs east to west in this frame (see {@link Blueprint#greatGate}). */
		public void greatGate(int x, int z, int y, boolean world, boolean arched) { b.greatGate(bx(x, z), bz(x, z), oy + y, !quarter(), pal.pal(), world, arched); }
		/** The same, storeys 2 for a gate tower with a room over the way. */
		public void greatGate(int x, int z, int y, boolean world, boolean arched, int storeys) { b.greatGate(bx(x, z), bz(x, z), oy + y, !quarter(), pal.pal(), world, arched, storeys); }
		/** 2.4.28: the main gate's pair of colossal leaves, standing open, in the 11 wide way of {@link #greatGate} (world) at (x, z); the inside is towards -z in this frame. */
		public void gateLeaves(int x, int z, int y) {
			int gx = bx(x, z), gz = bz(x, z);
			Direction in = dir(bx(x, z - 1) - gx, bz(x, z - 1) - gz), across = dir(bx(x + 1, z) - gx, bz(x + 1, z) - gz);
			String sect = pal.id != null ? pal.id : b.sect;
			var K = sect == null ? null : com.myriadthunder.core.Sects.kind(sect);
			var door = com.myriadthunder.V6Wares.LARGE_DOOR.get("colossal_gate_" + (K == null || K == com.myriadthunder.core.Sects.Kind.OPEN ? "red_lacquer" : "bronze"));
			// shut a block outside the middle of the way, so the open leaves stand within the gatehouse's depth
			b.leaves(door, 5, gx - in.getStepX(), oy + y, gz - in.getStepZ(), across, in, pal.pal().pillar());
		}
		private static Direction dir(int dx, int dz) {
			for (Direction d : Direction.Plane.HORIZONTAL) if (d.getStepX() == dx && d.getStepZ() == dz) return d;
			throw new IllegalArgumentException(dx + " " + dz);
		}
		public void lamp(int x, int y, int z) { b.lamp(bx(x, z), oy + y, bz(x, z), pal.pal()); }
		/**
		 * Keep ground clear (2.4.8, rule O51c): from x, z (frame coordinates) w by d columns, heights y to y + 2 of
		 * this frame. Fences, rails, walls, leaves, trunks, crops and furniture already there are taken out and any
		 * drawn there later are left out. Halls do this for 3 blocks in front of every way in; a yard or garden
		 * drawn after a building finds its doors kept clear without asking.
		 */
		public void clear(int x, int y, int z, int w, int d) {
			for (int i = 0; i < w; i++) for (int j = 0; j < d; j++) b.keepClear(bx(x + i, z + j), bz(x + i, z + j), oy + y, oy + y + 2);
		}
		/** Is this cell (frame coordinates) kept clear before a way in? Ask before placing a fence, a rail or a tree by hand. */
		public boolean cleared(int x, int y, int z) { return b.cleared(bx(x, z), oy + y, bz(x, z)); }
		public void bed(int x, int y, int z, Direction foot) { b.bed(bx(x, z), oy + y, bz(x, z), dir(foot), pal.pal().accent()); }
		public void tree(int x, int y, int z, Block log, Block leaf, int h) { b.tree(bx(x, z), oy + y, bz(x, z), log, leaf, h); }
		public void extra(int x, int y, int z, String kind) { b.extra(bx(x, z), oy + y, bz(x, z), kind); }
	}
}
