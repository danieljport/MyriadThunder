package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.world.Blueprint;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * (MT_TEST=townedge, MT_SEED, MT_TOWN) Playtest report of 2026-11-25: terrain cut into sheer walls and raw earth round a
 * town's edges, floating blocks near roofs, "Anping Town" shown far outside the town. A new world, one ward town drawn
 * whole (every chunk of its ground loaded), then numbers: where the made ground departs from the land the generator
 * planned and stands sheer, blocks floating free, and how far from the town the label reaches; pictures of the worst.
 */
final class TownEdgeTour {
	private TownEdgeTour() {}

	static void say(String f, Object... a) { System.out.println("[townedge] " + String.format(java.util.Locale.ROOT, f, a)); }

	static String env(String k, String d) { String v = System.getenv(k); return v == null || v.isBlank() ? d : v; }

	record Spot(int x, int z, int score, int drop, String note) {}

	static void shot(ClientGameTestContext ctx, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch, int wait) {
		server.runCommand("gamemode spectator @p");
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %.1f %.1f %.1f %.1f", x, y, z, yaw, pitch));
		ctx.waitTicks(wait);
		ctx.takeScreenshot(name);
		say("shot %s at %.0f %.0f %.0f", name, x, y, z);
	}

	static void run(ClientGameTestContext ctx) {
		String seed = env("MT_SEED", "myriad thunder"), want = env("MT_TOWN", "Anping");
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed(seed)).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true", "effect give @p minecraft:slow_falling 3000 0 true", "gamemode spectator @p"}) server.runCommand(c);
			ctx.runOnClient(mc -> mc.options.renderDistance().set(2));
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			String list = server.computeOnServer(s -> {
				StringBuilder sb = new StringBuilder();
				for (WorldData.Site o : WorldData.get(s).sites) if (o.kind.equals("city") || o.kind.equals("capital")) sb.append(String.format("  %s \"%s\" kind=%s size=%d at %d %d %d plan %d near=%s%n", o.id, o.name, o.kind, o.size, o.x, o.y, o.z, o.planV, o.near));
				return sb.toString();
			});
			say("ward towns of seed '%s':%n%s", seed, list);
			String id = server.computeOnServer(s -> {
				WorldData.Site t = null;
				for (WorldData.Site o : WorldData.get(s).sites) if ((o.kind.equals("city") || o.kind.equals("capital")) && (o.id.equals(want) || o.name.contains(want))) { t = o; break; }
				return t == null ? "" : t.id;
			});
			ClientTests.check(!id.isEmpty(), "no town matching " + want);
			int[] box = server.computeOnServer(s -> { WorldData.Site t = WorldData.get(s).site(id); return new int[]{t.x0, t.z0, t.x1, t.z1, t.x, t.y, t.z, t.planV, t.size}; });
			say("town %s: ground %d %d to %d %d, middle %d %d %d, plan %d, size %d", id, box[0], box[1], box[2], box[3], box[4], box[5], box[6], box[7], box[8]);
			// draw the whole town: every chunk of its ground, loaded from the server thread in batches
			server.runCommand(String.format("tp @p %d %d %d", box[4], box[5] + 80, box[6]));
			List<int[]> chunks = new ArrayList<>();
			int cx0 = (box[0] >> 4) - 2, cx1 = (box[2] >> 4) + 2, cz0 = (box[1] >> 4) - 2, cz1 = (box[3] >> 4) + 2;
			for (int cz = cz0; cz <= cz1; cz++) for (int cx = cx0; cx <= cx1; cx++) chunks.add(new int[]{cx, cz});
			say("loading %d chunks", chunks.size());
			for (int i = 0; i < chunks.size(); i += 24) {
				final int a = i;
				server.runOnServer(s -> { ServerLevel lv = s.overworld(); for (int k = a; k < Math.min(chunks.size(), a + 24); k++) { lv.setChunkForced(chunks.get(k)[0], chunks.get(k)[1], true); lv.getChunk(chunks.get(k)[0], chunks.get(k)[1]); } });
				ctx.waitTicks(2);
				if ((i / 24) % 10 == 0) say("loaded %d of %d, %d draws pending", Math.min(chunks.size(), i + 24), chunks.size(), server.computeOnServer(s -> Sites.pending()));
			}
			int want2 = ((box[2] >> 4) - (box[0] >> 4) + 1) * ((box[3] >> 4) - (box[1] >> 4) + 1);
			int last = -1, still = 0;
			for (int round = 0; round < 600; round++) {
				int pend = server.computeOnServer(s -> Sites.pending()), built = server.computeOnServer(s -> WorldData.get(s).site(id).built.size());
				if (round % 6 == 0) say("waiting: %d draws pending, %d of about %d chunks built", pend, built, want2);
				if (built >= want2 * 0.97) break;
				still = built == last ? still + 1 : 0;
				last = built;
				if (still > 40) { say("no progress for a long while, going on"); break; }
				ctx.waitTicks(100);
			}
			ctx.waitTicks(40);
			ctx.runOnClient(mc -> mc.options.renderDistance().set(10));

			// numbers
			List<Spot> scars = new ArrayList<>(), floaters = new ArrayList<>();
			String out = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				var gen = lv.getChunkSource().getGenerator();
				var rs = lv.getChunkSource().randomState();
				int X0 = box[0] - 40, Z0 = box[1] - 40, X1 = box[2] + 40, Z1 = box[3] + 40, W = X1 - X0 + 1, D = Z1 - Z0 + 1;
				int[] top = new int[W * D], nat = new int[W * D];
				boolean[] ground = new boolean[W * D];
				boolean[] dirt = new boolean[W * D];
				BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
				int sea = lv.getSeaLevel();
				for (int z = Z0; z <= Z1; z++) {
					for (int x = X0; x <= X1; x++) {
						int i = (x - X0) + (z - Z0) * W;
						ChunkAccess ch = lv.getChunk(x >> 4, z >> 4);
						int y = ch.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);   // the first air over the solid ground, fluids ignored
						top[i] = y;
						nat[i] = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
						BlockState b = ch.getBlockState(m.set(x, y - 1, z));
						ground[i] = b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.PODZOL) || b.is(Blocks.STONE) || b.is(Blocks.SAND) || b.is(Blocks.GRAVEL)
							|| b.is(Blocks.ANDESITE) || b.is(Blocks.GRANITE) || b.is(Blocks.DIORITE) || b.is(Blocks.SANDSTONE) || b.is(Blocks.DIRT_PATH) || b.is(Blocks.MUD) || b.is(Blocks.CLAY) || b.is(Blocks.ROOTED_DIRT)
							|| b.is(Blocks.SNOW_BLOCK) || b.is(Blocks.DEEPSLATE) || b.is(Blocks.TUFF) || b.is(Blocks.RED_SAND) || b.is(Blocks.COBBLESTONE) || b.is(Blocks.PACKED_MUD) || b.is(Blocks.MOSS_BLOCK);
						dirt[i] = b.is(Blocks.DIRT) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.STONE) || b.is(Blocks.GRAVEL) || b.is(Blocks.ANDESITE) || b.is(Blocks.COBBLESTONE) || b.is(Blocks.ROOTED_DIRT);
					}
				}
				// sheer faces: exposed ground whose neighbour's exposed ground is 4 or more away, where the town made the ground (or its neighbour)
				int cells = 0;
				int CW = (W + 15) / 16, CD = (D + 15) / 16;
				int[] cellScore = new int[CW * CD], cellDrop = new int[CW * CD], cellDirt = new int[CW * CD], cellMade = new int[CW * CD], cellMadeDrop = new int[CW * CD], cellPairI = new int[CW * CD], cellPairJ = new int[CW * CD];
				int steep3 = 0, sheer6 = 0, modified = 0, made4 = 0, made6 = 0;
				for (int z = Z0 + 1; z < Z1; z++) for (int x = X0 + 1; x < X1; x++) {
					int i = (x - X0) + (z - Z0) * W;
					boolean mod = Math.abs(top[i] - nat[i]) >= 2;
					if (mod) modified++;
					if (!ground[i]) continue;
					for (int dd = 0; dd < 2; dd++) {
						int j = dd == 0 ? i + 1 : i + W;
						if (!ground[j]) continue;
						if (!mod && Math.abs(top[j] - nat[j]) < 2) continue;
						int drop = Math.abs(top[i] - top[j]);
						if (drop < 3) continue;
						steep3++;
						if (drop >= 6) sheer6++;
						int c = ((x - X0) >> 4) + ((z - Z0) >> 4) * CW;
						cellScore[c] += drop >= 6 ? 3 : drop >= 4 ? 2 : 1;
						cellDrop[c] = Math.max(cellDrop[c], drop);
							// town-made faces: the drop is 4 or more beyond what the land's own height gives between the two columns
							int made = drop - Math.abs(nat[i] - nat[j]);
							if (made >= 4) { made4++; if (made >= 6) made6++; cellMade[c] += made >= 6 ? 3 : 2; if (made > cellMadeDrop[c]) { cellMadeDrop[c] = made; cellPairI[c] = i; cellPairJ[c] = j; } }
						if (dirt[i] || dirt[j]) cellDirt[c]++;
					}
				}
				StringBuilder sb = new StringBuilder();
				sb.append(String.format("modified columns %d, steep faces (3+) %d, sheer faces (6+) %d%n", modified, steep3, sheer6));
				sb.append(String.format("town-made faces (4+ beyond the land's own) %d, (6+) %d%n", made4, made6));
				// the worst 16 by 16 cells
				List<int[]> order = new ArrayList<>();
				for (int c = 0; c < cellScore.length; c++) if (cellMade[c] > 0) order.add(new int[]{c, cellMade[c]});
				order.sort((p, q) -> q[1] - p[1]);
				for (int k = 0; k < Math.min(24, order.size()); k++) {
					int c = order.get(k)[0];
					int cx = X0 + (c % CW) * 16 + 8, cz = Z0 + (c / CW) * 16 + 8;
					scars.add(new Spot(cx, cz, cellMade[c], cellMadeDrop[c], "made faces, dirt/stone faces " + cellDirt[c] + " | " + pairInfo(lv, id, X0, Z0, W, top, nat, cellPairI[c], cellPairJ[c])));
				}
				// the map: one character per 16 by 16 cell
				sb.append("scar map (. none, 1-9 by score/8, # worse), north up, west left:\n");
				for (int cz = 0; cz < CD; cz++) {
					for (int cx = 0; cx < CW; cx++) { int sc = cellScore[cx + cz * CW]; sb.append(sc == 0 ? '.' : sc >= 72 ? '#' : (char) ('0' + Math.max(1, sc / 8))); }
					sb.append('\n');
				}
				// floating blocks: a solid block (not leaves, not a fluid) none of whose six neighbours is solid
				int float0 = 0;
				int lo = 1000, hi = -1000;
				for (int i = 0; i < top.length; i++) { lo = Math.min(lo, top[i]); hi = Math.max(hi, top[i]); }
				for (int z = Z0 + 1; z < Z1; z += 1) {
					for (int x = X0 + 1; x < X1; x++) {
						ChunkAccess ch = lv.getChunk(x >> 4, z >> 4);
						int i = (x - X0) + (z - Z0) * W;
						int ytop = Math.min(hi + 45, ch.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1);
						for (int y = Math.max(lo - 2, nat[i] - 2); y <= ytop; y++) {
							BlockState b = ch.getBlockState(m.set(x, y, z));
							if (b.isAir() || !b.getFluidState().isEmpty() || b.is(net.minecraft.tags.BlockTags.LEAVES) || !b.canOcclude()) continue;
							boolean any = false;
							for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
								BlockState n = lv.getBlockState(m.set(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ()));
								if (!n.isAir() && n.getFluidState().isEmpty() && !n.is(net.minecraft.tags.BlockTags.LEAVES)) { if (n.canOcclude() || n.isSolid() || !n.getCollisionShape(lv, m).isEmpty()) { any = true; break; } }
							}
							if (!any) { float0++; if (floaters.size() < 400) floaters.add(new Spot(x, z, y, 0, b.getBlock().getDescriptionId().replace("block.minecraft.", ""))); }
						}
					}
				}
				sb.append(String.format("floating blocks: %d%n", float0));
				return sb.toString();
			});
			say("%n%s", out);
			for (Spot sp : scars) say("scar cell at %d %d score %d max drop %d %s", sp.x(), sp.z(), sp.score(), sp.drop(), sp.note());
			java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
			for (Spot f : floaters) kinds.merge(f.note(), 1, Integer::sum);
			say("floating block kinds (first %d): %s", floaters.size(), kinds);
			for (int k = 0; k < Math.min(40, floaters.size()); k++) say("floating %s at %d %d %d", floaters.get(k).note(), floaters.get(k).x(), floaters.get(k).score(), floaters.get(k).z());

			// the label: how far from the town's middle does the HUD still say its name
			String label = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Site t = d.site(id);
				StringBuilder sb = new StringBuilder();
				for (int[] p : new int[][]{{0, 0}, {200, 0}, {300, 0}, {400, 0}, {0, 300}, {0, 450}, {0, -450}, {-300, 0}, {-420, 0}}) {
					WorldData.Site at = d.siteAt(t.x + p[0], t.z + p[1]);
					WorldData.Zone z = at == null ? null : at.zoneAt(t.x + p[0], t.y + 2, t.z + p[1]);
					sb.append(String.format("(%d,%d): site %s zone %s; ", p[0], p[1], at == null ? "-" : at.id, z == null ? "-" : z.label));
				}
				return sb.toString();
			});
			say("label reach: %s", label);

			// pictures of the worst scars, seen from outside the town
			int n = 0;
			for (Spot sp : scars) {
				if (n >= Integer.parseInt(env("MT_SHOTS", "6"))) break;
				double dx = sp.x() - box[4], dz = sp.z() - box[6], l = Math.max(1, Math.hypot(dx, dz));
				double cx = sp.x() + dx / l * 28, cz = sp.z() + dz / l * 28;
				// the camera stands above the higher of the ground at the cell and at its own place, so that it is never inside a hill
				int gy = server.computeOnServer(s -> Math.max(s.overworld().getChunk(sp.x() >> 4, sp.z() >> 4).getHeight(Heightmap.Types.OCEAN_FLOOR, sp.x() & 15, sp.z() & 15),
					s.overworld().getChunk((int) Math.floor(cx) >> 4, (int) Math.floor(cz) >> 4).getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(cx) & 15, (int) Math.floor(cz) & 15)));
				float yaw = (float) Math.toDegrees(Math.atan2(-(sp.x() - cx), sp.z() - cz));
				shot(ctx, server, "scar-" + n, cx, gy + 12, cz, yaw, 25, 500);
				n++;
			}
			int fl = 0;
			// slabs and stairs first: a tree's log hanging in a crown is the land's own, a slab in the air is a roof's
			floaters.sort((p, q) -> Boolean.compare(q.note().contains("slab") || q.note().contains("stair"), p.note().contains("slab") || p.note().contains("stair")));
			for (Spot f : floaters) {
				if (fl >= Integer.parseInt(env("MT_FSHOTS", "3"))) break;
				shot(ctx, server, "floating-" + fl, f.x() + 0.5, f.score() + 4, f.z() + 8.5, 180, 15, 200);
				fl++;
			}
			// a view of the whole town from above its south gate and the middle
			shot(ctx, server, "overview-south", box[4], box[5] + 120, box[6] + 330, 180, 38, 700);
			shot(ctx, server, "overview-north", box[4], box[5] + 120, box[6] - 330, 0, 38, 700);
			say("done");
		}
	}

	/** For the report: the two columns of the worst town-made face in a cell, what the land gave there, what the plan did (levelled, eased, or nothing) and how far each is from the plan's edge. */
	private static String pairInfo(ServerLevel lv, String id, int X0, int Z0, int W, int[] top, int[] nat, int i, int j) {
		try {
			WorldData.Site site = WorldData.get(lv.getServer()).site(id);
			Blueprint b = Sites.plan(site);
			StringBuilder sb = new StringBuilder();
			for (int k : new int[]{i, j}) {
				int x = X0 + k % W, z = Z0 + k / W;
				int lx = x - (int) field(b, "ox"), lz = z - (int) field(b, "oz");
				int bx0 = (int) field(b, "x0"), bz0 = (int) field(b, "z0"), bw = (int) field(b, "w");
				int idx = (lx - bx0) + (lz - bz0) * bw;
				boolean inside = lx >= (int) field(b, "fx0") && lx <= (int) field(b, "fx1") && lz >= (int) field(b, "fz0") && lz <= (int) field(b, "fz1");
				short[] gh = (short[]) fieldObj(b, "gh");
				byte[] ef = (byte[]) fieldObj(b, "easeF");
				short[] eh = (short[]) fieldObj(b, "easeH");
				boolean in = lx >= bx0 && lz >= bz0 && lx < bx0 + bw && lz < bz0 + (int) field(b, "d");
				String st = !in ? "outside the plan" : gh[idx] != Blueprint.NONE ? "levelled " + gh[idx] : ef != null && ef[idx] != 0 ? "eased from " + eh[idx] + " f " + ef[idx] : "plain";
				int edge = Math.min(Math.min(lx - (int) field(b, "fx0"), (int) field(b, "fx1") - lx), Math.min(lz - (int) field(b, "fz0"), (int) field(b, "fz1") - lz));
				sb.append(String.format("[%d,%d top %d land %d %s%s, %d from the plan's edge] ", x, z, top[k], nat[k], st, inside ? "" : " (in the margin)", edge));
			}
			return sb.toString();
		} catch (ReflectiveOperationException e) { return "(no plan: " + e + ")"; }
	}

	private static Object fieldObj(Object o, String name) throws ReflectiveOperationException { var f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); }

	private static long field(Object o, String name) throws ReflectiveOperationException { return ((Number) fieldObj(o, name)).longValue(); }
}
