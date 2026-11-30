package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lighting by rule: no dark interiors.
 *
 * The plan is lit in memory the way the game lights the world: light spreads from every block that gives it,
 * losing one level a block, stopped by solid blocks. Any place under cover where someone could stand and where no
 * light reaches (so a monster could appear) is found, and a light is added there, until none is left. Lanterns
 * hang from the ceiling where there is one within reach; otherwise, or if asked, a glow block is set into the
 * floor. Run it over a hall, a cave or a whole site once everything else is drawn.
 *
 * Roles: LANTERN (a soul lantern for a ghostly sect), GLOW (the block set in floors and crystals).
 */
public final class BlueprintLight {
	private BlueprintLight() {}

	public enum Mode {
		/** Lanterns hung under the ceiling; a glow block in the floor only where there is no ceiling in reach. */
		LANTERNS,
		/** Glow blocks set into the floor. */
		GLOW
	}

	/** Light every dark place in a box (frame coordinates). Returns how many lights were added. */
	public static int fill(Frame f, int ax, int ay, int az, int bx, int by, int bz, Mode mode) { return run(f, ax, ay, az, bx, by, bz, mode); }

	/** How many places in a box are dark, under cover and fit to stand in. Changes nothing. For tests. */
	public static int dark(Frame f, int ax, int ay, int az, int bx, int by, int bz) { return run(f, ax, ay, az, bx, by, bz, null); }

	private static int run(Frame f, int ax, int ay, int az, int bx, int by, int bz, Mode mode) {
		Blueprint b = f.b;
		int x0 = Math.min(f.bx(ax, az), f.bx(bx, bz)), x1 = Math.max(f.bx(ax, az), f.bx(bx, bz)), z0 = Math.min(f.bz(ax, az), f.bz(bx, bz)), z1 = Math.max(f.bz(ax, az), f.bz(bx, bz));
		int y0 = f.oy + Math.min(ay, by) - 1, y1 = f.oy + Math.max(ay, by) + 1;
		x0--; z0--; x1++; z1++;
		int w = x1 - x0 + 1, d = z1 - z0 + 1, h = y1 - y0 + 1;
		byte[] kind = new byte[w * d * h];      // 0 open, 1 solid, 2 open but not free to stand in
		byte[] light = new byte[w * d * h];
		int[] roof = new int[w * d];
		IntArrayList queue = new IntArrayList();
		for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
			int px = x + x0, pz = z + z0;
			boolean lev = b.levelled(px, pz);
			int g = lev ? b.gh(px, pz) : Integer.MIN_VALUE;
			// cover: the highest thing the plan has over this column
			int r = b.topY(px, pz, y1 + 96, y1 + 1);
			roof[x + z * w] = r == Integer.MIN_VALUE ? Integer.MIN_VALUE : r;
			for (int y = 0; y < h; y++) {
				int py = y + y0, i = x + z * w + y * w * d;
				BlockState s = b.get(px, py, pz);
				if (s == null) { kind[i] = (byte) (lev && py < g ? 1 : 0); continue; }
				kind[i] = (byte) (s.isAir() ? 0 : s.isSolidRender() ? 1 : 2);
				int e = s.getLightEmission();
				if (e > 0) { light[i] = (byte) e; queue.add(i); }
			}
		}
		spread(kind, light, queue, w, d, h);
		int added = 0, dark = 0;
		for (int y = 1; y < h - 1; y++) for (int z = 1; z < d - 1; z++) for (int x = 1; x < w - 1; x++) {
			int i = x + z * w + y * w * d, up = i + w * d, down = i - w * d;
			if (kind[i] != 0 || kind[up] == 1 || light[i] > 0) continue;
			int px = x + x0, py = y + y0, pz = z + z0;
			// something to stand on: a solid block, or a slab or stair
			if (kind[down] == 0) continue;
			// under cover: a roof in this box, one the plan has higher up, or the ground itself over a cut room
			boolean cover = roof[x + z * w] != Integer.MIN_VALUE || (b.levelled(px, pz) && py < b.gh(px, pz));
			for (int yy = y + 1; yy < h && !cover; yy++) cover = kind[x + z * w + yy * w * d] != 0;
			if (!cover) continue;
			dark++;
			if (mode == null) continue;
			int at = -1;
			if (mode == Mode.LANTERNS) {
				for (int yy = y + 3; yy < h && yy <= y + 10; yy++) {
					int c = x + z * w + yy * w * d;
					if (kind[c] == 0) continue;
					if (kind[c] == 1) at = c - w * d;
					break;
				}
			}
			if (at >= 0) {
				int ly = at / (w * d) + y0;
				BlockState lan = f.pal.get(Role.LANTERN).first();
				b.build(px, ly, pz, lan.hasProperty(LanternBlock.HANGING) ? lan.setValue(LanternBlock.HANGING, true) : lan);
				kind[at] = 2;
				light[at] = (byte) Math.max(1, lan.getLightEmission());
				queue.add(at);
			} else {
				BlockState glow = f.pal.get(Role.GLOW).first();
				b.build(px, py - 1, pz, glow);
				kind[down] = 1;
				light[down] = (byte) Math.max(1, glow.getLightEmission());
				queue.add(down);
			}
			spread(kind, light, queue, w, d, h);
			added++;
		}
		return mode == null ? dark : added;
	}

	private static void spread(byte[] kind, byte[] light, IntArrayList queue, int w, int d, int h) {
		int plane = w * d;
		for (int n = 0; n < queue.size(); n++) {
			int i = queue.getInt(n), l = light[i] - 1;
			if (l <= 0) continue;
			int x = i % w, z = (i / w) % d, y = i / plane;
			if (x > 0) push(kind, light, queue, i - 1, l);
			if (x < w - 1) push(kind, light, queue, i + 1, l);
			if (z > 0) push(kind, light, queue, i - w, l);
			if (z < d - 1) push(kind, light, queue, i + w, l);
			if (y > 0) push(kind, light, queue, i - plane, l);
			if (y < h - 1) push(kind, light, queue, i + plane, l);
		}
		queue.clear();
	}

	private static void push(byte[] kind, byte[] light, IntArrayList queue, int i, int l) {
		if (kind[i] == 1 || light[i] >= l) return;
		light[i] = (byte) l;
		queue.add(i);
	}
}
