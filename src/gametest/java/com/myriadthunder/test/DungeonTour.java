package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Stories;
import com.myriadthunder.world.SectDungeon;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The dungeons under the sects (2.4.38, MT_TEST=dungeon). First the proof that plan generation 12 changes nothing
 * but the dungeons: every sect drawn at 11 and at 12 from a copy of its site, one hash for the eleven without a
 * dungeon, more cells for the eight with one. Then in the nearest dungeon sect, with the way known: the hatch in
 * the grand hall opens, a fall down the shaft lands in the pit unhurt, no fluid in the rooms and light on every
 * floor, the guardian, then the confrontation in the sanctum and the choice.
 */
final class DungeonTour {
	private DungeonTour() {}

	static void say(String f, Object... a) { System.out.println("[dungeon] " + String.format(java.util.Locale.ROOT, f, a)); }

	static String ID;

	static WorldData.Site home(MinecraftServer s) { for (WorldData.Site x : WorldData.get(s).sites) if (x.id.equals(ID)) return x; return null; }

	static int bits(MinecraftServer s, String sect) { return ServerLogic.get(ClientTests.player(s)).stories.getOrDefault(Stories.BY_SECT.get(sect).id(), 0); }

	static String tp(WorldData.Zone z, int dy) { return "tp @p " + (z.cx() + 0.5) + " " + (z.y0 + dy) + " " + (z.cz() + 0.5); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");

			// 1. the proof: generation 12 against 11, every sect on a plot
			String proof = server.computeOnServer(s -> {
				int same = 0, deeper = 0, none = 0, bad = 0;
				StringBuilder b = new StringBuilder();
				for (WorldData.Site x : WorldData.get(s).sites) {
					if (!"sect".equals(x.kind) || x.relief == null || x.planV < SectDungeon.GEN) continue;
					long[] a = Sites.proof(x, SectDungeon.GEN - 1), c = Sites.proof(x, SectDungeon.GEN);
					boolean dungeon = Stories.DUNGEON.contains(x.sect);
					if (!dungeon) { if (a[0] == c[0]) same++; else { bad++; b.append(x.sect).append(" differs; "); } }
					else if (c[1] > a[1]) { deeper++; b.append(x.sect).append(" +").append(c[1] - a[1]).append("; "); }
					else if (SectDungeon.WHY.containsKey(x.id)) { none++; b.append(x.sect).append(" none (").append(SectDungeon.WHY.get(x.id)).append("); "); }
					else { bad++; b.append(x.sect).append(" no change; "); }
				}
				return same + " same, " + deeper + " with a dungeon, " + none + " without room, " + bad + " wrong: " + b;
			});
			say("the proof: %s", proof);
			ClientTests.check(proof.contains(" 0 wrong") && !proof.startsWith("0 same") && !proof.contains(" 0 with a dungeon"), "plan generation 12 adds the dungeons and nothing else");

			// 2. the nearest sect with a dungeon
			ID = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				WorldData.Site best = null;
				for (WorldData.Site x : WorldData.get(s).sites)
					if ("sect".equals(x.kind) && Stories.DUNGEON.contains(x.sect) && x.planV >= SectDungeon.GEN && x.relief != null && !SectDungeon.WHY.containsKey(x.id)
						&& (best == null || p.distanceToSqr(x.x, x.y, x.z) < p.distanceToSqr(best.x, best.y, best.z))) best = x;
				return best == null ? null : best.id;
			});
			ClientTests.check(ID != null, "a sect with a dungeon");
			String sect = server.computeOnServer(s -> home(s).sect);
			say("the sect: %s (%s)", ID, sect);
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = sect; c.rank = Data.RANK_CORE; c.r = 4; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> Sites.ready(home(s)) && home(s).zone("sanctum") != null, 3600) >= 0, "the plan has its sanctum");
			WorldData.Zone hall = server.computeOnServer(s -> home(s).zone("hall")), hatch = server.computeOnServer(s -> home(s).zone("hatch"));
			WorldData.Zone guards = server.computeOnServer(s -> home(s).zone("guards")), sanctum = server.computeOnServer(s -> home(s).zone("sanctum"));
			say("hall floor y %d, hatch at %d %d %d, guards floor y %d, sanctum %d..%d", hall.y0, hatch.x0, hatch.y0, hatch.z0, guards.y0, sanctum.y0, sanctum.y1);
			server.runCommand(tp(hall, 1));
			// built: the hatch, the guards' floor and the sanctum's floor stand as drawn
			ClientTests.check(server.waitFor(s -> {
				ServerLevel lv = s.overworld();
				return lv.getBlockState(new BlockPos(hatch.x0, hatch.y0, hatch.z0)).getBlock() instanceof TrapDoorBlock
					&& !lv.getBlockState(new BlockPos(guards.cx(), guards.y0, guards.cz())).isAir()
					&& !lv.getBlockState(new BlockPos(sanctum.cx(), sanctum.y0, sanctum.cz())).isAir()
					&& lv.getBlockState(new BlockPos(sanctum.cx(), sanctum.y0 + 4, sanctum.cz())).isAir();
			}, 4800) >= 0, "the dungeon was built");
			ctx.waitTicks(100);

			// 3. the rooms: no fluid, light on every floor
			String rooms = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				int fluid = 0, flowing = 0, dark = 0, cells = 0;
				boolean wet = sect.equals("frost") || sect.equals("dragon");
				for (WorldData.Zone z : new WorldData.Zone[]{guards, sanctum}) {
					for (BlockPos q : BlockPos.betweenClosed(z.x0, z.y0, z.z0, z.x1, z.y1, z.z1)) if (!lv.getFluidState(q).isEmpty()) fluid++;
					for (BlockPos q : BlockPos.betweenClosed(z.x0 - 1, z.y0 - 1, z.z0 - 1, z.x1 + 1, z.y1 + 1, z.z1 + 1)) if (!lv.getFluidState(q).isEmpty() && !(wet && q.getY() == z.y0 - 1)) flowing++;   // the shell
					for (int x = z.x0; x <= z.x1; x++) for (int zz = z.z0; zz <= z.z1; zz++) {
						BlockPos q = new BlockPos(x, z.y0 + 1, zz);
						if (!lv.getBlockState(q).isAir()) continue;
						cells++;
						if (lv.getBrightness(LightLayer.BLOCK, q) < 1) dark++;
					}
				}
				return fluid + " fluid, " + flowing + " in the shell, " + dark + " dark of " + cells + " floor cells";
			});
			say("the rooms: %s", rooms);
			ClientTests.check(rooms.startsWith("0 fluid, 0 in the shell, 0 dark"), "dry rooms, lit floors");

			// 4. the way known: in the hall, the hatch opens
			ClientTests.onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				Stories.Story st = Stories.BY_SECT.get(sect);
				int b = Stories.HEARD | Stories.WAY | Stories.SOLVED;   // the way's puzzle is proved in the story test
				for (int i = 0; i < st.clues().length; i++) b = Stories.find(b, i);
				c.stories.put(st.id(), b);
			});
			server.runCommand(tp(hall, 1));
			ctx.waitTicks(40);
			String inHall = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				WorldData.Zone z = home(s).zoneAt(p.getBlockX(), p.getBlockY(), p.getBlockZ());
				return (z == null ? "-" : z.name) + " at " + p.blockPosition().toShortString() + ", bits " + Integer.toBinaryString(bits(s, sect)) + ", busy " + com.myriadthunder.Gates.busy(p);
			});
			say("in the hall: %s", inHall);
			ClientTests.check(server.waitFor(s -> s.overworld().getBlockState(new BlockPos(hatch.x0, hatch.y0, hatch.z0)).getValue(TrapDoorBlock.OPEN), 200) >= 0, "the hatch opens to one who knows the way");
			ctx.waitTicks(10);
			ctx.setScreen(() -> null);

			// 5. down the shaft: the ladder slows the fall to a climb, and the pit takes what is left
			server.runCommand("effect clear @p");
			float before = server.computeOnServer(s -> ClientTests.player(s).getHealth());
			server.runCommand("tp @p " + (hatch.x0 + 0.5) + " " + (hatch.y0 + 1) + " " + (hatch.z0 + 0.5));
			ctx.waitTicks(60);
			String shaft = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				StringBuilder b = new StringBuilder(p.position().toString());
				for (int y = hatch.y0 + 1; y >= hatch.y0 - 4; y--) b.append(" | ").append(y).append(' ').append(s.overworld().getBlockState(new BlockPos(hatch.x0, y, hatch.z0)).getBlock().getName().getString());
				return b.toString();
			});
			say("in the shaft: %s", shaft);
			ClientTests.check(server.waitFor(s -> ClientTests.player(s).getY() < guards.y0 + 1, 1200) >= 0, "the shaft goes down");
			ctx.waitTicks(40);
			float after = server.computeOnServer(s -> ClientTests.player(s).getHealth());
			say("the fall: health %.1f to %.1f, at y %.1f", before, after, server.computeOnServer(s -> ClientTests.player(s).getY()));
			ClientTests.check(after >= before - 0.01f, "the pit breaks the fall");
			server.runCommand("effect give @p minecraft:resistance 3000 4 true");

			// 6. the guardian, then the sanctum
			server.runCommand(tp(guards, 1));
			ctx.waitTicks(40);
			String g = server.computeOnServer(s -> { String n = com.myriadthunder.Gates.gateName(ClientTests.player(s)); return n == null ? "-" : n; });
			say("the guard: %s", g);
			ClientTests.check(!g.equals("-"), "a guardian waits in the guards' hall");
			server.runOnServer(s -> com.myriadthunder.Gates.settle(ClientTests.player(s), true));
			ctx.waitTicks(10);
			ClientTests.check((server.computeOnServer(s -> bits(s, sect)) & Stories.GUARDS) != 0, "the guardian beaten");
			server.runCommand("tp @p " + (sanctum.cx() + 0.5) + " " + (sanctum.y0 + 1) + " " + (sanctum.z0 + 2.5) + " facing " + sanctum.cx() + " " + (sanctum.y0 + 2) + " " + sanctum.cz());
			ctx.waitTicks(40);
			String foe = server.computeOnServer(s -> { String n = com.myriadthunder.Gates.gateName(ClientTests.player(s)); return n == null ? "-" : n; });
			say("the confrontation: %s", foe);
			ClientTests.check(!foe.equals("-"), "the story's ending begins in the sanctum");
			server.runOnServer(s -> com.myriadthunder.Gates.settle(ClientTests.player(s), true));
			ctx.waitTicks(10);
			String chose = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				SectLife.Talk t = ServerLogic.live(p).talk;
				String opts = t == null ? "-" : Lang.plain(t.opts.get(0).label());
				SectLife.answer(p, 0);
				return opts + " | world " + home(s).story;
			});
			say("the choice: %s", chose);
			ClientTests.check((server.computeOnServer(s -> bits(s, sect)) & Stories.DONE) != 0 && chose.endsWith("world 1"), "the story ends below the sect");
			// the hatch is the top rung (the ladder's facing), and it shuts when nobody who knows the way is near (Fable 72)
			boolean rung = server.computeOnServer(s -> {
				BlockState top = s.overworld().getBlockState(new BlockPos(hatch.x0, hatch.y0, hatch.z0)), below = s.overworld().getBlockState(new BlockPos(hatch.x0, hatch.y0 - 1, hatch.z0));
				return below.is(net.minecraft.world.level.block.Blocks.LADDER) && top.getValue(TrapDoorBlock.FACING) == below.getValue(net.minecraft.world.level.block.LadderBlock.FACING);
			});
			ClientTests.check(rung, "the open hatch is the ladder's top rung");
			server.runCommand("tp @p " + (hatch.x0 + 0.5) + " " + (hall.y0 + 60) + " " + (hatch.z0 + 120.5));
			ClientTests.check(server.waitFor(s -> !s.overworld().getBlockState(new BlockPos(hatch.x0, hatch.y0, hatch.z0)).getValue(TrapDoorBlock.OPEN), 200) >= 0, "the hatch shuts behind you");
			ctx.setScreen(() -> null);
			ctx.waitTicks(60);
			ctx.takeScreenshot("dungeon-sanctum");
			say("PASS");
		}
	}
}
