package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintStyle.Building;
import com.myriadthunder.world.BlueprintStyle.Door;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The sect audit (2.4.8, rules O1, O12, O17, O24, O48 to O51c): a pure look at a sect's plan as drawn in memory,
 * never at the world. MT_AUDIT=1 audits every plan drawn and, on the bench, every sect of the world before the
 * bench starts; /myriad sectcheck site audits one. Each line names the piece and the sect, and the summary must
 * read 0 for every fault before a release.
 */
public final class SectAudit {
	private SectAudit() {}

	public static final boolean ON = System.getenv("MT_AUDIT") != null;
	static final boolean DEBUG = "debug".equals(System.getenv("MT_AUDIT"));
	/** MT_AUDIT_V: audit every plan drawn as this generation instead (a control: 2 must show faults). */
	public static final int AS_V = Integer.parseInt(System.getenv().getOrDefault("MT_AUDIT_V", "0"));
	/** A building needs at least one furnishing for every this many cells of floor. */
	public static final int CELLS_PER_THING = 12;
	static final Map<String, Report> LAST = new java.util.concurrent.ConcurrentHashMap<>();
	/** Sites whose next plan is to be audited (the sectcheck command). */
	static final java.util.Set<String> ASKED = java.util.concurrent.ConcurrentHashMap.newKeySet();

	public static final class Report {
		public final String site;
		public final Map<String, Integer> faults = new LinkedHashMap<>();
		public final List<String> lines = new ArrayList<>();
		public int buildings, flat, vault, curved, multi;
		public Report(String site) { this.site = site; for (String k : KEYS) faults.put(k, 0); }
		void fault(String k, int n, String line) { if (n <= 0) return; faults.merge(k, n, Integer::sum); if (line != null && lines.size() < 60) lines.add(line); }
		public int total() { int t = 0; for (int v : faults.values()) t += v; return t; }
		public String summary() {
			StringBuilder sb = new StringBuilder(site + ": " + buildings + " buildings (" + flat + " flat, " + vault + " vaulted, " + curved + " curved, " + multi + " of more than one storey)");
			for (Map.Entry<String, Integer> e : faults.entrySet()) sb.append(", ").append(e.getKey()).append(' ').append(e.getValue());
			return sb.toString();
		}
	}

	static final String[] KEYS = {"wall gaps", "roof gaps", "under-furnished", "doors blocked", "asymmetric", "dark cells", "floors unreached", "wall openings", "floors without balcony", "wrong style", "bare ground at gates"};

	/** Audit a site's plan. plot: the plot it was drawn on (null for a town or a 2.0.0 sect). */
	public static Report audit(WorldData.Site s, BlueprintPlot plot, Blueprint b) {
		Report r = new Report(s.id);
		if (plot != null) {
			List<int[]> leaks = plot.leaks();
			String[] what = {"the outline", "the inner wall", "the core wall", "the residences' wall", "the leader's wall"};
			for (int[] l : leaks) r.fault("wall gaps", 1, "wall gap in " + what[Math.min(4, l[2])] + " at plot " + l[0] + ", " + l[1]);
			Frame f = Frame.of(b, Palette.natural()).turned(BlueprintSect.quarters(s));
			int bare = 0;
			for (BlueprintPlot.Gate g : plot.gates) {
				for (int z = g.z() - g.deep() - 3; z <= g.z() + g.deep() + 3; z++) for (int x = g.x() - g.half() - 3; x <= g.x() + g.half() + 3; x++) {
					BlockState t = f.top(x, z);
					if (t != null && (t.is(Blocks.GRASS_BLOCK) || t.is(Blocks.DIRT) || t.is(Blocks.COARSE_DIRT))) {
						// only where it shows: beside a column lower than it (a bank face) or under the gate's own floor
						int h = f.gh(x, z);
						boolean shows = g.holds(x, z);
						for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (f.levelled(x + o[0], z + o[1]) && f.gh(x + o[0], z + o[1]) < h - 1) shows = true;
						if (shows) bare++;
					}
				}
			}
			r.fault("bare ground at gates", bare, bare > 0 ? bare + " columns of earth or grass show within 3 blocks of a gate" : null);
		}
		if (s.estate != null) EstateAudit.walls(s, b, r);   // 2.5.1.6: an estate's wall ring and gate
		for (Building bd : b.buildings) building(r, b, bd);
		LAST.put(s.id, r);
		return r;
	}

	public static void building(Report r, Blueprint b, Building bd) {
		r.buildings++;
		switch (bd.roof) { case FLAT -> r.flat++; case VAULT -> r.vault++; default -> r.curved++; }
		if (bd.floors > 1) r.multi++;
		String who = bd.id == null ? "a building" : bd.id;
		// O17: the roof rests on the walls
		r.fault("roof gaps", BlueprintStyle.gaps(b, bd), who + ": air between wall and roof");
		// O50: style by the court it stands in
		if (bd.tier >= 0) {
			BlueprintStyle.Roof want = bd.tier == BlueprintPlot.OUTER ? BlueprintStyle.Roof.FLAT : BlueprintStyle.Roof.VAULT;
			if (bd.roof != want && b.v >= 3 && !BlueprintStyle.overridden(bd.id)) r.fault("wrong style", 1, who + ": " + bd.roof + " roof in the " + BlueprintPlot.TIERS[bd.tier].toLowerCase());
		}
		int ax = bd.ax, az = bd.az, bx = bd.bx, bz = bd.bz;
		// O24: furnishing, a floor at a time
		int things = 0, area = (bx - ax - 1) * (bz - az - 1);
		for (int k = 0; k < bd.floors; k++) {
			int yb = bd.y + 5 * k;
			for (int x = ax + 1; x < bx; x++) for (int z = az + 1; z < bz; z++) for (int y = yb + 1; y <= yb + 4; y++) {
				BlockState st = b.get(x, y, z);
				if (st == null || st.isAir() || st.is(Blocks.SPRUCE_STAIRS)) continue;
				things++;
			}
		}
		if (area * bd.floors >= 24 && things * CELLS_PER_THING < area * bd.floors)
			r.fault("under-furnished", 1, who + ": " + things + " things on " + area * bd.floors + " cells of floor (needs " + (area * bd.floors + CELLS_PER_THING - 1) / CELLS_PER_THING + ")");
		// O51c: the ground before every way in
		int blocked = 0;
		for (Door dr : bd.doors) {
			BlueprintStyle.Face fc = face(bd, dr.side());
			int lx = dr.x() - b.ox, ly = dr.y() - b.oy - 1, lz = dr.z() - b.oz;
			int u0 = dr.side().getAxis() == Direction.Axis.Z ? lx - fc.mid : lz - fc.mid;
			for (int u = u0 - dr.w() / 2 - 1; u <= u0 + dr.w() / 2 + 1; u++) for (int v = -1; v >= -3; v--) for (int y = ly; y <= ly + 2; y++) {
				BlockState st = b.get(fc.x(u, v), y, fc.z(u, v));
				if (st != null && BlueprintStyle.obstructs(st)) blocked++;
			}
		}
		r.fault("doors blocked", blocked, who + ": " + blocked + " things in front of a way in");
		// O51: the shell (walls and roof) matches its mirror about the line through the door
		int odd = 0;
		boolean ns = bd.door.getAxis() == Direction.Axis.Z;
		for (int x = ax - 1; x <= bx + 1; x++) for (int z = az - 1; z <= bz + 1; z++) {
			boolean shell = x <= ax || x >= bx || z <= az || z >= bz;
			int mx = ns ? ax + bx - x : x, mz = ns ? z : az + bz - z;
			for (int y = bd.y; y <= bd.top; y++) {
				if (!shell && y <= bd.beam) continue;
				if (kind(b.get(x, y, z)) != kind(b.get(mx, y, mz))) {
					odd++;
					if (odd <= 4 && "debug".equals(System.getenv("MT_AUDIT")) && r.lines.size() < 60) r.lines.add(who + " odd at " + (x - ax) + "," + (y - bd.y) + "," + (z - az) + " of " + (bx - ax) + "x" + (bz - az) + " door " + bd.door + ": " + b.get(x, y, z) + " vs " + b.get(mx, y, mz));
				}
			}
		}
		r.fault("asymmetric", odd / 2, who + ": " + odd / 2 + " cells of its shell differ from their mirror");
		if (bd.floors <= 1) return;
		// O48d: lit, so nothing is born inside
		int dark = BlueprintLight.dark(Frame.of(b, Palette.natural()), ax + 1, bd.y + 1, az + 1, bx - 1, bd.beam, bz - 1);
		r.fault("dark cells", dark, who + ": " + dark + " dark places to stand inside");
		// O48b: no openings but the entrance and the balcony doorways
		int holes = 0;
		for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
			if (Blueprint.along(x, z, ax, az, bx, bz) < 0) continue;
			for (int y = bd.y + 1; y <= bd.beam; y++) {
				BlockState st = b.get(x, y, z);
				boolean hole = st == null || st.isAir() || st.getBlock() instanceof FenceBlock || st.getBlock() instanceof IronBarsBlock || st.is(Blocks.GLASS);
				if (hole && !inDoor(b, bd, x, y, z)) holes++;
			}
		}
		r.fault("wall openings", holes, who + ": " + holes + " openings in the walls besides its doorways");
		// O48c: a balcony on every upper floor
		for (int k = 1; k < bd.floors; k++) {
			int yk = b.oy + bd.y + 5 * k + 1;
			boolean has = false;
			for (Door dr : bd.doors) if (dr.y() == yk) has = true;
			if (!has) r.fault("floors without balcony", 1, who + ": floor " + (k + 1) + " has no balcony");
		}
		// O49: every floor can be walked to from the door
		int reached = walk(b, bd);
		if (reached < bd.floors) r.fault("floors unreached", bd.floors - reached, who + ": " + (bd.floors - reached) + " floors cannot be walked to from the door");
		if (reached < bd.floors && "debug".equals(System.getenv("MT_AUDIT")) && r.lines.size() < 40) {
			BlueprintStyle.Face fc = face(bd, bd.door);
			for (int v = fc.depth - 3; v <= fc.depth - 1; v++) {
				StringBuilder sb = new StringBuilder(who + " row v=" + v + ":");
				for (int y = bd.y; y <= bd.beam + 1; y++) {
					sb.append(" y").append(y - bd.y).append('[');
					for (int u = fc.lo; u <= fc.hi; u++) { BlockState st = b.get(fc.x(u, v), y, fc.z(u, v)); sb.append(st == null ? '.' : st.isAir() ? '_' : st.getBlock() instanceof StairBlock ? '/' : solid(st) ? '#' : 'o'); }
					sb.append(']');
				}
				r.lines.add(sb.toString());
			}
			r.lines.add(who + " door " + bd.doors.get(0) + " origin " + b.ox + "," + b.oy + "," + b.oz + " box " + bd.ax + "," + bd.az + " " + bd.bx + "," + bd.bz + " y " + bd.y);
		}
	}

	static BlueprintStyle.Face face(Building bd, Direction side) { return new BlueprintStyle.Face(bd.ax, bd.az, bd.bx, bd.bz, side); }

	private static int kind(BlockState s) {
		// the grounds' trees may lean over a building (O51a): only the building is compared
		if (s == null || s.isAir() || s.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) return 0;
		if (s.getBlock() instanceof StairBlock || s.getBlock() instanceof SlabBlock) return 2;
		return s.isSolidRender() ? 1 : 3;
	}

	private static boolean inDoor(Blueprint b, Building bd, int x, int y, int z) {
		for (Door dr : bd.doors) {
			int lx = dr.x() - b.ox, ly = dr.y() - b.oy, lz = dr.z() - b.oz;
			boolean ns = dr.side().getAxis() == Direction.Axis.Z;
			if ((ns ? z == lz && Math.abs(x - lx) <= dr.w() / 2 : x == lx && Math.abs(z - lz) <= dr.w() / 2) && y >= ly && y <= ly + 3) return true;
		}
		return false;
	}

	/** How many floors one can walk to from the ground door, climbing a block at a time, inside the building. */
	static int walk(Blueprint b, Building bd) {
		int ax = bd.ax, az = bd.az, bx = bd.bx, bz = bd.bz, y0 = bd.y, y1 = bd.beam + 1;
		int w = bx - ax + 1, d = bz - az + 1, h = y1 - y0 + 1;
		boolean[] seen = new boolean[w * d * h];
		it.unimi.dsi.fastutil.ints.IntArrayList q = new it.unimi.dsi.fastutil.ints.IntArrayList();
		Door dr = bd.doors.isEmpty() ? null : bd.doors.get(0);
		if (dr == null) return 0;
		// step in from the doorway
		int sx = Math.max(ax + 1, Math.min(bx - 1, dr.x() - b.ox - dr.side().getStepX())), sz = Math.max(az + 1, Math.min(bz - 1, dr.z() - b.oz - dr.side().getStepZ()));
		int sy = dr.y() - b.oy;
		if (!stand(b, sx, sy, sz)) return 0;
		int i0 = (sx - ax) + (sz - az) * w + (sy - y0) * w * d;
		seen[i0] = true; q.add(i0);
		boolean[] floor = new boolean[bd.floors];
		for (int n = 0; n < q.size(); n++) {
			int i = q.getInt(n), x = i % w + ax, z = (i / w) % d + az, y = i / (w * d) + y0;
			for (int k = 0; k < bd.floors; k++) if (y == bd.y + 5 * k + 1) floor[k] = true;
			for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int dy = -1; dy <= 1; dy++) {
				int nx = x + o[0], nz = z + o[1], ny = y + dy;
				if (nx <= ax || nx >= bx || nz <= az || nz >= bz || ny < y0 || ny > y1) continue;
				if (dy > 0 && !clearAt(b, x, y + 2, z)) continue;   // room overhead to step up
				int j = (nx - ax) + (nz - az) * w + (ny - y0) * w * d;
				if (seen[j] || !stand(b, nx, ny, nz)) continue;
				seen[j] = true; q.add(j);
			}
		}
		int c = 0;
		for (boolean f : floor) if (f) c++;
		return c;
	}

	private static boolean solid(BlockState s) { return !s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty(); }

	private static boolean clearAt(Blueprint b, int x, int y, int z) {
		BlockState s = b.get(x, y, z);
		return s == null || s.isAir() || !solid(s);
	}

	/** Can someone stand with their feet at y: room for feet and head, and something under them. */
	private static boolean stand(Blueprint b, int x, int y, int z) {
		if (!clearAt(b, x, y, z) || !clearAt(b, x, y + 1, z)) return false;
		BlockState under = b.get(x, y - 1, z);
		return under != null && !under.isAir() && solid(under);
	}

	/** Log a report: the summary, and the faults line by line. */
	public static void log(Report r) {
		MyriadThunder.LOGGER.info("[audit] {}", r.summary());
		for (String l : r.lines) MyriadThunder.LOGGER.info("[audit]   {}", l);
	}

	/** The last audit of a site, if one was made. */
	public static Report last(String site) { return LAST.get(site); }

	/**
	 * In the built world: the way through every gate of a plot sect, 4 blocks either side of it and from the way up
	 * to the beam, must hold only what the plan put there or air. Counts natural land left standing in it (screenshot
	 * 06 of 2026-11-11 showed grass floating in a gate). With MT_AUDIT=debug each one is logged.
	 */
	public static int gatesInWorld(net.minecraft.server.level.ServerLevel lv, WorldData.Site s, Blueprint b) {
		BlueprintPlot plot = BlueprintSect.plot(s);
		int n = 0;
		for (BlueprintPlot.Gate g : plot.gates) {
			int beam = g.from() < 0 ? 9 : 7;
			for (int o = -g.open(); o <= g.open(); o++) for (int t = -g.deep() - 4; t <= g.deep() + 4; t++) {
				int[] w = BlueprintSect.world(s, g.x() + o, g.z() + t);
				int lx = w[0] - b.ox, lz = w[1] - b.oz;
				// the ground the plan levels the column to (a way, a gate floor, the road outside), else the plot's height
				// (2.4.46: a cell outside every sector, a lava or water hole, has no height of its own: the way there is at the gate's)
				int y0 = b.levelled(lx, lz) ? b.oy + b.gh(lx, lz) : plot.spec.shape == null || plot.inSector(g.x() + o, g.z() + t) ? s.y + plot.heightAt(g.x() + o, g.z() + t) : s.y + g.level();
				for (int y = y0; y < s.y + g.level() + beam; y++) {
					BlockState have = lv.getBlockState(new net.minecraft.core.BlockPos(w[0], y, w[1]));
					if (have.isAir() || !have.getFluidState().isEmpty()) continue;
					BlockState plan = b.get(w[0] - b.ox, y - b.oy, w[1] - b.oz);
					if (plan != null && plan.getBlock() == have.getBlock()) continue;
					n++;
					if (DEBUG && n <= 60) MyriadThunder.LOGGER.info("[audit] {} gate {},{} (from {}): {} at {} {} {} (way at {}, plan {})", s.id, g.x(), g.z(), g.from(), have, w[0], y, w[1], y0, plan);
				}
			}
		}
		return n;
	}
}
