package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.SectLand;
import com.myriadthunder.world.Landforms;
import com.myriadthunder.world.SectLandFunction;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.46 (MT_TEST=lands): a new world lays the sect lands. The generator and the server agree on the lands (Fable 74
 * S1); a fire sect's volcano stands where SectLand says, its caldera under its rim; a water sect's lake is water at the
 * sea level, the central island dry; no ocean biome at either heart. Pictures from above.
 */
final class LandsTour {
	private LandsTour() {}

	static void say(String f, Object... a) { System.out.println("[lands] " + String.format(java.util.Locale.ROOT, f, a)); }

	/** The ground's height, the chunk made first if it is not. */
	static int top(ServerLevel lv, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return lv.getChunk(bx >> 4, bz >> 4).getHeight(Heightmap.Types.OCEAN_FLOOR, bx & 15, bz & 15) + 1;
	}

	static void shot(ClientGameTestContext ctx, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch) {
		server.runCommand("gamemode spectator @p");
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %.1f %.1f %.1f %.1f", x, y, z, yaw, pitch));
		ctx.waitTicks(700);
		ctx.waitTicks(20);
		ctx.takeScreenshot(name);
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true", "effect give @p minecraft:slow_falling 3000 0 true"}) server.runCommand(c);
			ctx.runOnClient(mc -> mc.options.renderDistance().set(12));
			List<String> fails = new ArrayList<>();
			boolean on = server.computeOnServer(s -> Landforms.sectLands(s.overworld().getChunkSource().getGenerator()));
			say("the world lays the sect lands: %s", on);
			ClientTests.check(on, "a new world uses the overworld4 settings");
			ClientTests.check(server.computeOnServer(s -> Landforms.landsV(s.overworld().getChunkSource().getGenerator())) == SectLand.V, "a new world lays every sect's lands");
			double[][] at = server.computeOnServer(s -> {
				List<SectLand.Land> ls = SectLandFunction.lands(s.overworld());
				SectLand.Land f = ls.stream().filter(l -> l.kind() == SectLand.Kind.FIRE).findFirst().orElseThrow();
				SectLand.Land wa = ls.stream().filter(l -> l.kind() == SectLand.Kind.WATER).findFirst().orElseThrow();
				return new double[][]{{f.x(), f.z(), f.volcanoes().get(0).caldera(), f.volcanoes().get(0).inert() ? 1 : 0}, {wa.x(), wa.z(), wa.lake()}};
			});
			double fx = at[0][0], fz = at[0][1], cal = at[0][2], wx = at[1][0], wz = at[1][1], lake = at[1][2];
			say("a fire sect's volcano at %.0f %.0f (caldera %.0f, %s), a water sect's lake at %.0f %.0f (radius %.0f)", fx, fz, cal, at[0][3] > 0 ? "inert" : "active", wx, wz, lake);
			// the fire and water sects stand at the hearts of their lands, and nothing else is sited in the lands
			String sited = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				List<SectLand.Land> ls = SectLandFunction.lands(s.overworld());
				StringBuilder sb = new StringBuilder();
				for (SectLand.Land l : ls) {
					if (l.sect() == null) continue;
					WorldData.Site site = com.myriadthunder.world.Sites.homeOf(d, l.sect());
					boolean camp = site != null && site.kind.equals("camp");
					if (site == null || !camp && (site.lands == 0 || site.landsV != SectLand.V) || Math.abs(site.x - l.x()) > 1 || Math.abs(site.z - l.z()) > 1) sb.append(l.sect()).append(" not at its land; ");
				}
				for (WorldData.Site o : d.sites) {
					if (o.parent != null || o.lands != 0) continue;
					for (SectLand.Land l : ls) if (l.sect() != null && !l.sect().equals(o.sect) && Math.hypot(o.x - l.x(), o.z - l.z()) < l.reach()) sb.append(o.id).append(" in the lands of ").append(l.sect()).append("; ");
				}
				return sb.toString();
			});
			say("siting: %s", sited.isEmpty() ? "every sect at its land's heart, nothing else in the lands" : sited);
			if (!sited.isEmpty()) fails.add(sited);
			// 2.4.47: every sect's lands have their own edge and climate: Frost's snow, Eight Trigrams' river round its fields
			String edges = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				List<SectLand.Land> ls = SectLandFunction.lands(lv);
				SectLand.Land fr = ls.stream().filter(l -> "frost".equals(l.sect())).findFirst().orElseThrow(), bg = ls.stream().filter(l -> "bagua".equals(l.sect())).findFirst().orElseThrow();
				var gen = lv.getChunkSource().getGenerator(); var rs = lv.getChunkSource().randomState();
				int fy = gen.getBaseHeight((int) fr.x() + 500, (int) fr.z(), net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
				String biome = lv.getBiome(new BlockPos((int) fr.x() + 500, fy, (int) fr.z())).getRegisteredName();
				int wet = 0, n = 0; StringBuilder dry = new StringBuilder();
				for (int k = 0; k < 36; k++) {
					double th = k * Math.PI / 18, r = SectLand.ring(bg, th);
					// the river lies within 12 of the ring, winding: the lowest of the land's planned heights across it
					double best = 1e9; int bx = 0, bz = 0;
					for (int o = -16; o <= 16; o++) { int x = (int) Math.round(bg.x() + Math.cos(th) * (r + o)), z = (int) Math.round(bg.z() + Math.sin(th) * (r + o)); double h = SectLand.at(ls, x, z)[0]; if (h < best) { best = h; bx = x; bz = z; } }
					n++;
					int made = gen.getBaseHeight(bx, bz, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
					if (made < SectLand.SEA) wet++; else if (dry.length() < 120) dry.append(' ').append(bx).append(',').append(bz).append(':').append(Math.round(best)).append('/').append(made);
				}
				return biome + " " + wet + " " + n + (dry.length() > 0 ? " dry" + dry : "");
			});
			say("edges: Frost's biome 500 out, Eight Trigrams' river under the sea at points of: %s", edges);
			String[] eg = edges.split(" ");
			if (!eg[0].contains("snow") && !eg[0].contains("frozen") && !eg[0].contains("ice") && !eg[0].contains("grove") && !eg[0].contains("taiga")) fails.add("no cold biome round Frost (" + edges + ")");
			if (Integer.parseInt(eg[1]) < Integer.parseInt(eg[2]) * 0.8) fails.add("no river round Eight Trigrams (" + edges + ")");

			// 2.4.47 (Fable 77 A): the world's spawn is outside every land
			String sp = server.computeOnServer(s -> {
				BlockPos o = s.overworld().getRespawnData().pos();
				for (SectLand.Land l : SectLandFunction.lands(s.overworld())) if (l.sect() != null && Math.hypot(o.getX() - l.x(), o.getZ() - l.z()) < SectLand.ring(l, Math.atan2(o.getZ() - l.z(), o.getX() - l.x()))) return o.getX() + " " + o.getZ() + " in " + l.sect();
				return "";
			});
			say("the spawn: %s", sp.isEmpty() ? "outside every land" : sp);
			if (!sp.isEmpty()) fails.add("the spawn is in a sect's land: " + sp);
			// 2.4.48: the villages on every sect's outskirts, out in its fields, each with the people of its kind
			String vil = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				List<SectLand.Land> ls = SectLandFunction.lands(s.overworld());
				int n = 0, want = 0;
				StringBuilder bad = new StringBuilder();
				for (SectLand.Land l : ls) if (l.sect() != null) want += com.myriadthunder.core.Villages.count(l.sect());
				for (WorldData.Site o : d.sites) {
					if (!"hamlet".equals(o.kind)) continue;
					n++;
					SectLand.Land l = ls.stream().filter(q -> o.sect.equals(q.sect())).findFirst().orElse(null);
					double r = l == null ? -1 : Math.hypot(o.x - l.x(), o.z - l.z());
					if (r < 400 || r > 800) bad.append(o.id).append(" at ").append(Math.round(r)).append("; ");
					java.util.Set<String> roles = new java.util.HashSet<>();
					for (var m : o.roster) roles.add(m.role);
					var st = com.myriadthunder.core.Villages.style(o.sect);
					boolean hidden = com.myriadthunder.core.Data.sect(o.sect).hidden();
					List<String> need = new ArrayList<>(List.of("headman"));
					if (st == com.myriadthunder.core.Villages.Style.OPEN) need.addAll(List.of("innkeeper", "healer"));
					if (st == com.myriadthunder.core.Villages.Style.WARY) need.add("host");
					if (st == com.myriadthunder.core.Villages.Style.SHUT) need.add("watcher");
					if (st != com.myriadthunder.core.Villages.Style.SHUT && !hidden) need.add("liaison");
					for (String q : need) if (!roles.contains(q)) bad.append(o.id).append(" has no ").append(q).append("; ");
				}
				return n + " " + want + " " + bad;
			});
			say("villages: sited, wanted, faults: %s", vil);
			String[] vv = vil.split(" ", 3);
			if (Integer.parseInt(vv[0]) < Integer.parseInt(vv[1]) * 0.9 || !vv[2].isBlank()) fails.add("villages: " + vil);
			int[] tv = server.computeOnServer(s -> { WorldData.Site h = WorldData.get(s).site("hamlet_thunder_0"); return h == null ? null : new int[]{h.x, h.y, h.z}; });
			if (tv == null) fails.add("no village of Azure Thunder to visit");
			else {
				server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %d %d %d", tv[0], tv[1] + 12, tv[2] + 16));
				ctx.waitTicks(400);
				String seen = server.computeOnServer(s -> {
					ServerLevel lv = s.overworld();
					int rod = 0, well = 0;
					for (int y = tv[1] - 4; y <= tv[1] + 16; y++) if (lv.getBlockState(new BlockPos(tv[0] - 6, y, tv[2] - 6)).getBlock() instanceof net.minecraft.world.level.block.LightningRodBlock) rod++;
					for (int y = tv[1] - 4; y <= tv[1] + 2; y++) if (lv.getFluidState(new BlockPos(tv[0], y, tv[2])).is(net.minecraft.tags.FluidTags.WATER)) well++;
					List<String> who = new ArrayList<>();
					for (var e : lv.getEntitiesOfClass(com.myriadthunder.creature.Npc.class, new net.minecraft.world.phys.AABB(tv[0] - 48, tv[1] - 16, tv[2] - 48, tv[0] + 48, tv[1] + 32, tv[2] + 48))) if (e.getCustomName() != null) who.add(e.getCustomName().getString().split(" ")[0]);
					java.util.Collections.sort(who);
					return rod + " " + well + " " + String.join(",", who);
				});
				say("a village of Azure Thunder: its copper rod, its well, its people: %s", seen);
				String[] sv = seen.split(" ", 3);
				if (Integer.parseInt(sv[0]) < 1 || Integer.parseInt(sv[1]) < 1 || sv.length < 3 || !sv[2].contains("Innkeeper") || !sv[2].contains("Healer") || !sv[2].contains("Liaison")) fails.add("the Thunder village is not built or not peopled (" + seen + ")");
			}

			// the volcano
			server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f 260 %.1f", fx + 0.5, fz + 160.5));
			ctx.waitTicks(300);
			String fire = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				List<SectLand.Land> ls = SectLandFunction.lands(lv);
				int rim = 0, rimLand = 0;
				StringBuilder rims = new StringBuilder();
				for (int k = 0; k < 8; k++) {
					double t = k * Math.PI / 4, rx = fx + Math.cos(t) * (cal + 6), rz = fz + Math.sin(t) * (cal + 6);
					int h = top(lv, rx, rz);
					rim = Math.max(rim, h);
					rimLand = Math.max(rimLand, (int) SectLand.at(ls, rx, rz)[0]);
					rims.append(h).append('/').append((int) SectLand.at(ls, rx, rz)[0]).append(':').append(lv.getBlockState(new BlockPos((int) Math.floor(rx), h - 1, (int) Math.floor(rz))).getBlock().getDescriptionId().replace("block.minecraft.", "")).append(' ');
				}
				say("the rim, made/land and the block on top, every eighth of the way round: %s", rims);
				int mid = top(lv, fx, fz), foot = top(lv, fx + 260, fz), want = (int) SectLand.at(ls, fx + cal + 6, fz)[0];
				String biome = lv.getBiome(new BlockPos((int) fx, mid, (int) fz)).getRegisteredName();
				int lava = 0, holes = 0, ly = SectLand.lavaTop(SectLandFunction.lands(lv).stream().filter(l -> l.kind() == SectLand.Kind.FIRE).findFirst().orElseThrow().volcanoes().get(0));
				SectLand.Land fl = ls.stream().filter(l -> l.kind() == SectLand.Kind.FIRE).findFirst().orElseThrow();
				for (int k = 0; k < 16; k++) {
					double t = k * Math.PI / 8, r = cal * 0.6;
					int bx = (int) Math.floor(fx + Math.cos(t) * r), bz = (int) Math.floor(fz + Math.sin(t) * r);
					if (SectLand.court(fl, bx - fl.x(), bz - fl.z()) != SectLand.HOLE) continue;
					holes++;
					top(lv, bx, bz);
					if (lv.getFluidState(new BlockPos(bx, ly, bz)).is(net.minecraft.tags.FluidTags.LAVA)) lava++;
				}
				// the rim is read from the land: the fire sect's terraces (2.4.49) are cut into it and built on, so blocks there say little
				return rimLand + " " + mid + " " + foot + " " + want + " " + biome + " " + lava + " " + holes;
			});
			say("the volcano: highest rim of the land, the dais, foot 260 out, rim wanted, biome, lava, of the open caldera: %s", fire);
			String[] f = fire.split(" ");
			int rim = Integer.parseInt(f[0]), mid = Integer.parseInt(f[1]), foot = Integer.parseInt(f[2]), want = Integer.parseInt(f[3]);
			if (rim < foot + 60) fails.add("the volcano does not rise over its fields (" + fire + ")");
			if (mid > rim - 10) fails.add("no caldera under the rim (" + fire + ")");
			if (Math.abs(rim - want) > 16) fails.add("the rim is not where the lands put it (" + fire + ")");
			if (f[4].contains("ocean")) fails.add("an ocean at the volcano");
			if (at[0][3] == 0 && Integer.parseInt(f[5]) < Integer.parseInt(f[6]) * 0.7) fails.add("no lava lake round the dais (" + fire + ")");

			// the lake
			server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f 200 %.1f", wx + 0.5, wz + 120.5));
			ctx.waitTicks(300);
			String water = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				int wet = 0, n = 0;
				List<SectLand.Land> ls = SectLandFunction.lands(lv);
				SectLand.Land wl = ls.stream().filter(l -> l.kind() == SectLand.Kind.WATER).findFirst().orElseThrow();
				// the open water between the islands (what the courts leave as it is)
				for (int k = 0; k < 72 && n < 12; k++) {
					double t = k * Math.PI / 36, r = lake * (k % 2 == 0 ? 0.45 : 0.75);
					int bx = (int) Math.floor(wx + Math.cos(t) * r), bz = (int) Math.floor(wz + Math.sin(t) * r);
					if (SectLand.court(wl, bx - wl.x(), bz - wl.z()) != SectLand.HOLE) continue;
					top(lv, bx, bz);
					n++; if (lv.getFluidState(new BlockPos(bx, SectLand.SEA - 1, bz)).is(net.minecraft.tags.FluidTags.WATER)) wet++;
				}
				StringBuilder prof = new StringBuilder();
				for (int k = -140; k <= 140; k += 10) prof.append(k).append(':').append((int) SectLand.at(ls, wx + k, wz)[0]).append('/').append(top(lv, wx + k, wz)).append(' ');
				say("the lake across, planned/made: %s", prof);
				int isle = top(lv, wx, wz);
				boolean dry = !lv.getFluidState(new BlockPos((int) wx, isle - 1, (int) wz)).is(net.minecraft.tags.FluidTags.WATER);
				String biome = lv.getBiome(new BlockPos((int) (wx + lake * 0.8), 62, (int) wz)).getRegisteredName();
				return wet + " " + n + " " + isle + " " + dry + " " + biome;
			});
			say("the lake: wet points of, the island's top and dry, the biome on the water: %s", water);
			String[] q = water.split(" ");
			if (Integer.parseInt(q[1]) < 6 || Integer.parseInt(q[0]) < Integer.parseInt(q[1]) - 2) fails.add("the lake is not water at the sea level (" + water + ")");
			if (!q[3].equals("true") || Integer.parseInt(q[2]) <= SectLand.SEA) fails.add("the central island is not dry land (" + water + ")");
			shot(ctx, server, "lands-lake", wx + 0.5, 150, wz + 95.5, 180, 45);

			// the fields round the lake: some chunks of the belt are fields, farmland under crops
			String fields = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				int farmed = 0, looked = 0;
				for (int k = 0; k < 24; k++) {
					double t = k * Math.PI / 12, r = 480;
					int bx = (int) Math.floor(wx + Math.cos(t) * r), bz = (int) Math.floor(wz + Math.sin(t) * r);
					int y = lv.getChunk(bx >> 4, bz >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, (bx & 15) | 3, (bz & 15) | 3);
					looked++;
					if (lv.getBlockState(new BlockPos((bx & ~15) | 3, y - 1, (bz & ~15) | 3)).is(net.minecraft.world.level.block.Blocks.FARMLAND)) farmed++;
				}
				return farmed + " " + looked;
			});
			say("fields 480 out from the lake: %s chunks of those looked at", fields);
			if (fields.startsWith("0 ")) fails.add("no fields round the lake (" + fields + ")");
			// the volcano's picture last: by now its courts are drawn
			// a long way from the lake: let the cone's chunks come in and render before the picture
			server.runCommand("gamemode spectator @p");
			server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %d %.1f 180 30", fx + 0.5, rim + 45, fz + 125.5));
			ctx.waitTicks(900);
			shot(ctx, server, "lands-volcano", fx + 0.5, rim + 45, fz + 125.5, 180, 30);

			say("result: %s", fails.isEmpty() ? "PASS" : "FAIL " + fails);
			ClientTests.check(fails.isEmpty(), String.join("; ", fails));
		}
	}
}
