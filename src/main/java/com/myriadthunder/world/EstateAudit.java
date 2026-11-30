package com.myriadthunder.world;

import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 2.5.1.6: the audit's look at a family estate's outer wall and gate (design section 8.3), called from SectAudit.audit for a
 * site with an estate. The ring and the opening come from the spec by the kit's fixed geometry; the gatehouse's width is the
 * one the kit recorded on the plan when it cut the gate (EstateKit.GATE_KEY), or a plain gate's where none was cut.
 *
 * "wall gaps": a ring cell with no solid wall block at its levelled height plus one and plus two, outside the gatehouse.
 * "bare ground at gates": grass, earth or coarse earth that shows within 3 blocks of the opening or under it, as
 * SectAudit counts for plots: under the way through, or beside a column more than a block lower.
 */
final class EstateAudit {
	private EstateAudit() {}

	static void walls(WorldData.Site s, Blueprint b, SectAudit.Report r) {
		EstateSpec e = s.estate;
		if (e == null) return;
		int N = e.side - 1;
		if (N != 139 && N != 89 && N != 55) return;
		int t = EstateKit.thick(N), axis = N / 2, q = Math.floorMod(e.gate, 4);
		int[] o = EstateKit.origin(e.side, q);
		Frame f = Frame.of(b, Palette.natural()).at(o[0], 0, o[1]).turned(q);
		int[] g = b.placed.get(EstateKit.GATE_KEY);
		int plain = N < 60 ? 1 : 2;
		int span = g != null ? g[0] : plain + 2, open = g != null ? g[1] : plain, deep = g != null ? g[2] : 1, c = g != null ? g[3] : N - t;
		int gaps = 0;
		for (int v = 0; v < N; v++) for (int u = 0; u < N; u++) {
			if (u >= t && u <= N - 1 - t && v >= t && v <= N - 1 - t) continue;
			if (v >= N - t && Math.abs(u - axis) <= span) continue;
			if (!f.levelled(u, v)) { gaps++; continue; }
			int gh = f.gh(u, v);
			if (!solid(f.get(u, gh + 1, v)) || !solid(f.get(u, gh + 2, v))) gaps++;
		}
		r.fault("wall gaps", gaps, gaps > 0 ? s.id + ": " + gaps + " cells of the estate's wall ring stand open" : null);
		int bare = 0;
		for (int v = c - deep - 3; v <= c + deep + 3; v++) for (int u = axis - open - 3; u <= axis + open + 3; u++) {
			BlockState top = f.top(u, v);
			if (top == null || !(top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.DIRT) || top.is(Blocks.COARSE_DIRT))) continue;
			int h = f.gh(u, v);
			boolean shows = Math.abs(u - axis) <= open && Math.abs(v - c) <= deep;
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (f.levelled(u + d[0], v + d[1]) && f.gh(u + d[0], v + d[1]) < h - 1) shows = true;
			if (shows) bare++;
		}
		r.fault("bare ground at gates", bare, bare > 0 ? s.id + ": " + bare + " columns of earth or grass show within 3 blocks of the estate's gate" : null);
	}

	private static boolean solid(BlockState st) {
		return st != null && !st.isAir() && !st.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty();
	}
}
