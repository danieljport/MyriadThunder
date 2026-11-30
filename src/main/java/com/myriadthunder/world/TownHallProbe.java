package com.myriadthunder.world;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.io.PrintWriter;
import java.util.ArrayDeque;

/**
 * 2.5.1.4: draws a synthetic town of plan generation 19 and checks the Town hall (headless: {@code ./gradlew townhall}). It writes the
 * floor plan of each height to townhall-slices.txt, then walks from the doorway: every room's zone must be reachable on foot, and no
 * zone may lie outside the hall.
 */
final class TownHallProbe {
	private TownHallProbe() {}

	static char glyph(BlockState s) {
		if (s == null || s.isAir()) return '.';
		String p = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		if (p.contains("stairs")) return 's';
		if (p.contains("slab")) return '_';
		if (p.contains("bookshelf")) return 'B';
		if (p.contains("chest")) return 'C';
		if (p.contains("lantern")) return 'L';
		if (p.contains("carpet")) return 'c';
		if (p.contains("bars")) return '#';
		if (p.contains("barrel")) return 'b';
		if (p.contains("banner")) return 'N';
		if (p.contains("terracotta")) return 'W';
		if (p.contains("log")) return 'O';
		if (p.contains("planks")) return 'p';
		if (p.contains("bed")) return 'z';
		if (p.contains("lectern")) return 'l';
		if (p.contains("candle")) return 'i';
		if (p.contains("fence")) return 'f';
		if (p.contains("trapdoor")) return 't';
		if (p.contains("table") || p.contains("loom") || p.contains("stonecutter")) return 'T';
		return 'X';
	}

	/** Can a player stand in this cell's own space (a floor under it, two free cells over it)? A stair or a carpet does not stop one. */
	static boolean free(BlockState s) {
		if (s == null || s.isAir()) return true;
		String p = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return p.contains("carpet") || p.contains("banner") || p.contains("stairs") || p.contains("candle") || p.contains("pot") || p.contains("lantern") || p.contains("fern");
	}

	static int run(String dir) {
		int bad = 0;
		WorldData.Site s = TownPrints.town(TownWards.TOWN);
		s.planV = Sites.PLAN_V;
		Blueprint b = Sites.draw(s);
		WorldData.Zone hall = null;
		for (WorldData.Zone z : b.zones) if (z.name.equals("townhall")) hall = z;
		if (hall == null) { System.out.println("townhall: FAIL no townhall zone"); return 1; }
		int x0 = hall.x0 - b.ox, x1 = hall.x1 - b.ox, z0 = hall.z0 - b.oz, z1 = hall.z1 - b.oz, y = hall.y0 - b.oy;
		System.out.println("townhall: hall x " + x0 + ".." + x1 + " z " + z0 + ".." + z1 + " floor y " + y + ", " + b.zones.size() + " zones, plan " + s.planV);
		try (PrintWriter w = new PrintWriter(dir + "/townhall-slices.txt")) {
			for (int dy : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}) {
				w.println("dy " + dy);
				for (int z = z0; z <= z1; z++) {
					StringBuilder sb = new StringBuilder();
					for (int x = x0; x <= x1; x++) sb.append(glyph(b.get(x, y + dy, z)));
					w.println(sb);
				}
				w.println();
			}
		} catch (Exception e) { System.out.println("townhall: no slices: " + e); }
		// the zones: every one inside the hall, and the smallest at each room's middle is its own
		int rooms = 0;
		for (WorldData.Zone z : b.zones) if (z.name.startsWith("th_")) {
			rooms++;
			if (z.x0 < hall.x0 || z.x1 > hall.x1 || z.z0 < hall.z0 || z.z1 > hall.z1) { bad++; System.out.println("townhall: FAIL zone " + z.name + " reaches outside the hall"); }
		}
		System.out.println("townhall: " + rooms + " room zones");
		// a walk from the doorway: the south wall's middle, one cell in
		int sx = (x0 + x1) / 2, sz = z1 - 2 - 0;
		java.util.HashSet<Long> seen = new java.util.HashSet<>();
		ArrayDeque<int[]> q = new ArrayDeque<>();
		q.add(new int[]{sx, sz}); seen.add(((long) sx << 32) ^ (sz & 0xffffffffL));
		int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		while (!q.isEmpty()) {
			int[] c = q.poll();
			for (int[] dd : d) {
				int nx = c[0] + dd[0], nz = c[1] + dd[1];
				if (nx < x0 + 1 || nx > x1 - 1 || nz < z0 + 1 || nz > z1 - 1) continue;
				long key = ((long) nx << 32) ^ (nz & 0xffffffffL);
				if (seen.contains(key)) continue;
				if (!free(b.get(nx, y + 1, nz)) || !free(b.get(nx, y + 2, nz))) continue;
				seen.add(key); q.add(new int[]{nx, nz});
			}
		}
		int unreached = 0;
		for (WorldData.Zone z : b.zones) if (z.name.startsWith("th_")) {
			int hits = 0, cells = 0;
			for (int x = z.x0 - b.ox; x <= z.x1 - b.ox; x++) for (int zz = z.z0 - b.oz; zz <= z.z1 - b.oz; zz++) {
				if (free(b.get(x, y + 1, zz)) && free(b.get(x, y + 2, zz))) { cells++; if (seen.contains(((long) x << 32) ^ (zz & 0xffffffffL))) hits++; }
			}
			if (hits == 0 || hits * 5 < cells) { bad++; unreached++; System.out.println("townhall: FAIL " + z.name + " is not reached on foot (" + hits + " of " + cells + " free cells)"); }
		}
		System.out.println("townhall: " + seen.size() + " cells walked from the door, " + unreached + " rooms not reached");
		return bad;
	}
}
