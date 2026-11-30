package com.myriadthunder.world;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintShapes.Skin;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Things in the air: floating islands, the cloud and mist round them, and the bridges and stairs that reach them.
 *
 * Heights are the level one walks at (the first free block), as everywhere in the toolkit. An island is drawn
 * wholly in the plan, so each chunk it crosses lays its own share; nothing is placed outside the chunks drawn.
 */
public final class BlueprintIslands {
	private BlueprintIslands() {}

	/**
	 * A floating island: the outline's top is level at y (turf, then earth), and under it rock tapers away to
	 * nothing at the rim, deepest (about depth blocks) under the middle, with a few hanging spikes.
	 */
	public static void island(Frame f, Shape s, int y, int depth) {
		int[] bx = s.box();
		double maxIn = 1;
		for (int z = bx[1]; z <= bx[3]; z++) for (int x = bx[0]; x <= bx[2]; x++) maxIn = Math.max(maxIn, -s.sd(x, z));
		long seed = BlueprintKit.mix(f.seed, bx[0], y, bx[1]);
		for (int z = bx[1]; z <= bx[3]; z++) for (int x = bx[0]; x <= bx[2]; x++) {
			double in = -s.sd(x, z);
			if (in < 0) continue;
			int wx = f.bx(x, z), wz = f.bz(x, z);
			double k = Math.pow(Math.min(1, (in + 0.5) / (maxIn * 0.85)), 0.65);
			double th = 1 + depth * k * (0.7 + 0.3 * BlueprintKit.noise(seed, wx / 6.0, wz / 6.0));
			if (in > 1.5 && BlueprintKit.rnd(seed, wx, 0, wz) < 0.04) th += 2 + BlueprintKit.rnd(seed, wx, 1, wz) * depth * 0.4;
			int t = (int) Math.round(th);
			for (int dy = 1; dy <= t; dy++) {
				Role r = dy == 1 ? Role.TURF : dy <= 3 && t >= 5 ? Role.SOIL : Math.floorMod(y - dy + (int) Math.round(BlueprintKit.noise(seed + 9, wx / 14.0, wz / 14.0) * 2), 6) == 0 ? Role.ROCK_BAND : Role.ROCK;
				f.build(x, y - dy, z, f.pick(r, x, y - dy, z));
			}
		}
	}

	/** The block a cloud is drawn with: Sonnet's myriadthunder:cloud_block once it is registered, snow until then. */
	public static BlockState cloudState() {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("myriadthunder", "cloud_block")).orElse(Blocks.SNOW_BLOCK).defaultBlockState();
	}

	private static void sheet(Frame f, int x, int y, int z, double sx, double sy, double sz) {
		boolean quarter = f.rot == Rotation.CLOCKWISE_90 || f.rot == Rotation.COUNTERCLOCKWISE_90;
		f.extra(x, y, z, String.format(java.util.Locale.ROOT, "cloud:%.1f:%.1f:%.1f", quarter ? sz : sx, sy, quarter ? sx : sz));
	}

	/** One billow of a cloud: four layers, broad in the middle and small at the top and underneath, so that it is not a slab. */
	private static void billow(Frame f, int x, int y, int z, double w, double h, double d) {
		double[] wide = {0.6, 1, 0.72, 0.42}, thick = {0.2, 0.3, 0.27, 0.23};
		double at = y - Math.max(1, h * thick[0]);
		for (int k = 0; k < 4; k++) {
			double t = Math.max(1, Math.round(h * thick[k]));
			sheet(f, x, (int) Math.round(at), z, Math.max(1, w * wide[k]), t, Math.max(1, d * wide[k]));
			at += t;
		}
	}

	/**
	 * A cloud: a heap of white billows. It is made of display entities, not blocks: nothing to walk into, nothing
	 * to mine, nothing that ticks, and it is there or not as its chunk is built. rx, ry, rz: half its size each
	 * way.
	 */
	public static void cloud(Frame f, int x, int y, int z, double rx, double ry, double rz) {
		long seed = BlueprintKit.mix(f.seed, f.bx(x, z), y, f.bz(x, z));
		billow(f, x, y, z, rx * 1.15, ry * 1.5, rz * 1.15);
		int n = 3 + (int) (BlueprintKit.rnd(seed, 0, 0, 1) * 3);
		for (int k = 0; k < n; k++) {
			double a = BlueprintKit.rnd(seed, k, 1, 0) * Math.PI * 2, r = 0.45 + BlueprintKit.rnd(seed, k, 2, 0) * 0.45, sc = 0.5 + BlueprintKit.rnd(seed, k, 4, 0) * 0.4;
			billow(f, x + (int) Math.round(Math.cos(a) * rx * r), y + (int) Math.round((BlueprintKit.rnd(seed, k, 3, 0) - 0.4) * ry), z + (int) Math.round(Math.sin(a) * rz * r), rx * sc, ry * (0.8 + BlueprintKit.rnd(seed, k, 5, 0) * 0.8), rz * sc);
		}
	}

	/** Mist: thin, broken sheets of cloud at about one height over an outline. share: how much of it is covered, 0 to 1. Entities, like cloud. */
	public static void mist(Frame f, Shape s, int y, double share) {
		int[] bx = s.box();
		for (int z = bx[1]; z <= bx[3]; z += 7) for (int x = bx[0]; x <= bx[2]; x += 7) {
			int wx = f.bx(x, z), wz = f.bz(x, z);
			int px = x + (int) (BlueprintKit.rnd(f.seed + 41, wx, 0, wz) * 6), pz = z + (int) (BlueprintKit.rnd(f.seed + 42, wx, 0, wz) * 6);
			if (s.sd(px, pz) > 0 || BlueprintKit.rnd(f.seed + 43, wx, 0, wz) > share * 2.2) continue;
			sheet(f, px, y + (int) (BlueprintKit.rnd(f.seed + 44, wx, 0, wz) * 3), pz, 6 + BlueprintKit.rnd(f.seed + 45, wx, 0, wz) * 6, 0.35 + BlueprintKit.rnd(f.seed + 46, wx, 0, wz) * 0.3, 5 + BlueprintKit.rnd(f.seed + 47, wx, 0, wz) * 5);
		}
	}

	/**
	 * A bridge from one point to another, in any direction and at any slope. The points are where one stands at
	 * each end. width: the deck, in blocks (odd). sag: how far the middle hangs below a straight line (a rope
	 * bridge); below zero it arches instead (a lacquer bridge). lanternEvery: a lantern on the rail every so many
	 * blocks (0: none). piers: carry a pillar down to the ground every eight blocks (over water or a valley; not
	 * between islands).
	 *
	 * Roles: DECK (a slab), PLANK (the beams along each side), RAIL (a fence), LANTERN, PILLAR.
	 */
	public static void bridge(Frame f, int x0, int y0, int z0, int x1, int y1, int z1, int width, double sag, int lanternEvery, boolean piers) {
		int dx = x1 - x0, dz = z1 - z0, n = Math.max(1, Math.max(Math.abs(dx), Math.abs(dz))), half = Math.max(0, width / 2);
		boolean alongX = Math.abs(dx) >= Math.abs(dz);
		int prev = Integer.MIN_VALUE;
		for (int i = 0; i <= n; i++) {
			double t = i / (double) n;
			int major = alongX ? x0 + (int) Math.round(dx * t) : z0 + (int) Math.round(dz * t);
			int minor = alongX ? z0 + (int) Math.round(dz * t) : x0 + (int) Math.round(dx * t);
			int hs = (int) Math.round((y0 + (y1 - y0) * t - sag * 4 * t * (1 - t)) * 2);
			boolean topSlab = (hs & 1) == 0;
			int y = topSlab ? (hs >> 1) - 1 : (hs - 1) >> 1;
			for (int pass = 0; pass < 2; pass++) {
				// where the line steps sideways, draw this slice at both places so deck and rails stay joined
				int m = pass == 0 ? minor : prev;
				if (pass == 1 && (prev == Integer.MIN_VALUE || prev == minor)) break;
				for (int o = -half - 1; o <= half + 1; o++) {
					int x = alongX ? major : m + o, z = alongX ? m + o : major;
					if (Math.abs(o) <= half) {
						BlockState dk = f.pick(Role.DECK, x, y, z);
						f.build(x, y, z, dk.hasProperty(SlabBlock.TYPE) ? dk.setValue(SlabBlock.TYPE, topSlab ? SlabType.TOP : SlabType.BOTTOM) : dk);
						for (int k = 1; k <= 3; k++) f.build(x, y + k, z, Blueprint.AIR);   // the way is kept clear, whatever it crosses
						continue;
					}
					f.build(x, y, z, f.pick(Role.PLANK, x, y, z));
					f.build(x, y + 1, z, f.pick(Role.RAIL, x, y + 1, z));
					if (lanternEvery > 0 && i % lanternEvery == lanternEvery / 2 && pass == 0) f.build(x, y + 2, z, f.pick(Role.LANTERN, x, y + 2, z));
					if (piers && i % 8 == 4 && pass == 0) f.anchor(x, y - 1, z, f.pick(Role.PILLAR, x, y - 1, z));
				}
			}
			prev = minor;
		}
	}

	/**
	 * A straight flight of steps. (x, y, z): the middle of the lowest step. up: the way it climbs. width: odd.
	 * solid: built up from the ground under every step (against a cliff or a terrace); otherwise a single course
	 * under the steps, for a flight that hangs between two levels. Three blocks are cleared over every step, so a
	 * flight may be cut into a cliff or a bank.
	 *
	 * Roles: STEP (a stair block), BASE.
	 */
	public static void stairs(Frame f, int x, int y, int z, Direction up, int rise, int width, boolean solid) {
		int half = width / 2;
		Direction side = up.getClockWise();
		for (int i = 0; i < rise; i++) for (int o = -half; o <= half; o++) {
			int sx = x + up.getStepX() * i + side.getStepX() * o, sz = z + up.getStepZ() * i + side.getStepZ() * o;
			BlockState st = f.pick(Role.STEP, sx, y + i, sz);
			f.build(sx, y + i, sz, st.hasProperty(StairBlock.FACING) ? st.setValue(StairBlock.FACING, up) : st);
			BlockState under = f.pick(Role.BASE, sx, y + i - 1, sz);
			if (solid) f.anchor(sx, y + i - 1, sz, under); else f.build(sx, y + i - 1, sz, under);
			for (int k = 1; k <= 3; k++) f.build(sx, y + i + k, sz, Blueprint.AIR);
		}
	}

	/**
	 * A winding stair round a pillar, climbing half a block a step. (x, y, z): the foot of the pillar; y is where
	 * one stands at the bottom. radius: 3 or more. At the top is a landing, half the way round, level with
	 * y + height; arrive: the side its middle faces (lead a bridge off it that way). Roles: DECK (a slab), PILLAR.
	 */
	public static void spiral(Frame f, int x, int y, int z, int height, int radius, Direction arrive) {
		double step = Math.min(0.72, 1.3 / (radius * 0.75));
		double start = Math.atan2(arrive.getStepZ(), arrive.getStepX()) - Math.PI / 2 - height * 2 * step;
		for (int dy = -1; dy < height; dy++) f.build(x, y + dy, z, f.pick(Role.PILLAR, x, y + dy, z));
		for (int k = 0; k <= height * 2; k++) {
			boolean landing = k == height * 2;
			double a0 = start + k * step, a1 = a0 + (landing ? Math.PI : step * 1.6);
			int yy = y + (k >> 1) - ((k & 1) == 0 ? 1 : 0);
			// even steps: a top slab (level with the block); odd: a bottom slab half a block higher
			for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d < 0.5 || d > radius + 0.3) continue;
				double a = Math.atan2(dz, dx);
				double rel = (a - a0) % (Math.PI * 2);
				if (rel < 0) rel += Math.PI * 2;
				if (rel > a1 - a0) continue;
				BlockState dk = f.pick(Role.DECK, x + dx, yy, z + dz);
				f.build(x + dx, yy, z + dz, dk.hasProperty(SlabBlock.TYPE) ? dk.setValue(SlabBlock.TYPE, (k & 1) == 0 ? SlabType.TOP : SlabType.BOTTOM) : dk);
				if (landing && d > radius - 0.7 && rel > 0.2) f.build(x + dx, yy + 1, z + dz, f.pick(Role.RAIL, x + dx, yy + 1, z + dz));
			}
		}
	}
}
