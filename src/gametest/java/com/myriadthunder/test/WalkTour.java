package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.creature.Seat;
import com.myriadthunder.world.Journal;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectGuide;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Walk;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/**
 * 2.4.18 (MT_TEST=walk): sect members walk to the lecture in legs with no snap; listeners sit on cushions of their own;
 * the residence token's guide offers the sect's places and the ranks' needs; the Wanderer's Journal lists Thunder.
 */
final class WalkTour {
	private WalkTour() {}

	static void say(String f, Object... a) { System.out.println("[walk] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode creative @p"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_INNER; });
			int[] hall = server.computeOnServer(s -> {
				// plan generation 9: lectures are held in the lecture pavilion; before it, in the main hall
				for (WorldData.Zone z : SectLifeTour.thunder(s).zones) if (z.name.equals("lecture")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				for (WorldData.Zone z : SectLifeTour.thunder(s).zones) if (z.name.equals("hall")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return null;
			});
			int[] at = server.computeOnServer(s -> { WorldData.Site t = SectLifeTour.thunder(s); return new int[]{t.x, t.y, t.z}; });
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(SectLifeTour.thunder(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> SectLifeTour.thunder(s).staffed == 2, 2400) >= 0, "the site was staffed");
			server.runOnServer(s -> Walk.clear());

			// the lecture: people walk in from the courts around, and listeners sit on cushions of their own
			server.runCommand("tp @p " + hall[0] + " " + hall[1] + " " + hall[2]);
			server.runCommand("time set " + (24000L * 31 + Schedule.LECTURE_AT - 300));
			server.runCommand("gamerule advance_time true");
			try { server.waitFor(s -> { for (Npc n : SectLifeTour.people(s)) if (n.act == Schedule.Act.LECTURE) return true; return false; }, 600); } catch (AssertionError e) { say("no one at the lecture"); }
			ctx.waitTicks(500);
			int[] lec = SectLifeTour.doing(server, Schedule.Act.LECTURE, "lecture");
			int[] seats = server.computeOnServer(s -> {
				Set<Long> at2 = new HashSet<>();
				int sat = 0;
				for (Npc n : SectLifeTour.people(s)) if (n.getVehicle() instanceof Seat st) { sat++; at2.add(st.blockPosition().asLong()); }
				return new int[]{sat, at2.size()};
			});
			int[] walk = server.computeOnServer(s -> new int[]{Walk.ways, Walk.snaps});
			say("at the lecture: %d of %d people, %d in the venue; %d seated on %d cushions; %d ways walked, %d snaps", lec[0], lec[2], lec[1], seats[0], seats[1], walk[0], walk[1]);
			ClientTests.check(lec[0] > 0, "disciples go to the lecture");
			ClientTests.check(seats[0] > 0, "listeners sit on the cushions");
			ClientTests.check(seats[0] == seats[1], "one listener to a cushion");
			ClientTests.check(walk[1] == 0, "nobody was snapped to the lecture");
			// a walk across the courts: one listener sent 25 to 50 blocks off walks there in legs, with no snap
			int[] sent = server.computeOnServer(s -> {
				var pl = ClientTests.player(s);
				Npc n = null;
				for (Npc q : SectLifeTour.people(s)) if (q.getVehicle() == null && (n == null || q.distanceToSqr(pl) < n.distanceToSqr(pl))) n = q;
				if (n == null) return null;
				// a post (a place someone stands) 30 to 80 blocks off, as the routine sends members to
				int[] best = null;
				var plan = com.myriadthunder.world.Sites.planSoon(SectLifeTour.thunder(s));
				if (plan != null) for (var e : plan.posts.entrySet()) for (int[] q : e.getValue()) {
					double dn = Math.hypot(q[0] - n.getX(), q[2] - n.getZ());
					if (dn >= 30 && dn <= 80 && Math.abs(q[1] - n.getY()) <= 6 && (best == null || dn < Math.hypot(best[0] - n.getX(), best[2] - n.getZ()))) best = q;
				}
				if (best == null) return null;
				if (n.isPassenger()) n.stopRiding();
				n.stage = new BlockPos(best[0], best[1], best[2]);
				return new int[]{n.getId(), best[0], best[2], (int) Math.hypot(best[0] - n.getX(), best[2] - n.getZ()), (int) n.getX(), (int) n.getZ()};
			});
			if (sent != null) server.runCommand("tp @p " + (sent[1] + sent[4]) / 2 + " " + (hall[1] + 20) + " " + (sent[2] + sent[5]) / 2);   // stand between, so both ends stay loaded and peopled
			if (sent == null) say("no one to send across the courts");
			else {
				// the player keeps above the walker, so it stays among the living and in sight
				try { server.waitFor(s -> {
					var e = s.overworld().getEntity(sent[0]);
					if (e == null) return true;
					if (s.getTickCount() % 20 == 0) ClientTests.player(s).teleportTo(e.getX(), e.getY() + 12, e.getZ());
					return Math.hypot(sent[1] - e.getX(), sent[2] - e.getZ()) < 8;
				}, 3600); } catch (AssertionError e) { say("not there in three minutes"); }
				int[] now = server.computeOnServer(s -> { var e = s.overworld().getEntity(sent[0]); return e == null ? null : new int[]{(int) Math.hypot(sent[1] - e.getX(), sent[2] - e.getZ()), Walk.ways, Walk.snapped.contains(sent[0]) ? 1 : 0}; });
				say("sent %d blocks: now %s blocks off, %s ways, walker snapped %s (others out of sight may be)", sent[3], now == null ? "gone" : now[0], now == null ? "?" : now[1], now == null ? "?" : now[2]);
				ClientTests.check(now != null && now[0] < 8 && now[1] > 0 && now[2] == 0, "a member walks across the courts in legs, with no snap");
				server.runOnServer(s -> { var e = s.overworld().getEntity(sent[0]); if (e instanceof Npc n) n.stage = null; });
			}
			// after it, they stand
			ctx.waitTicks(Schedule.LECTURE_LEN + 300);
			int still = server.computeOnServer(s -> { int n = 0; for (Npc p : SectLifeTour.people(s)) if (p.getVehicle() instanceof Seat) n++; return n; });
			say("seated after the lecture: %d", still);
			ClientTests.check(still == 0, "listeners stand when the lecture ends");
			// 2.4.21: the stream through the outer court lies still (plan generation 10); the player has walked over it with the walker
			int[] st = server.computeOnServer(s -> com.myriadthunder.world.BlueprintStream.check(s.overworld(), SectLifeTour.thunder(s)));
			say("stream: %d columns loaded, %d still water, %d running water", st[0], st[1], st[2]);
			String noStream = server.computeOnServer(s -> com.myriadthunder.world.BlueprintStream.MISSING.get(SectLifeTour.thunder(s).id));
			if (noStream != null) say("Thunder has no stream on this land (%s); the plan audit covers the streams", noStream);
			else ClientTests.check(st[1] > 0 && st[2] == 0, "the sect's stream is built and lies still");
			// 2.4.24: the sect's qi network: break a spirit array's core and the courts behind it lose qi; set it back and it returns
			String netw = server.computeOnServer(s -> {
				var lv = s.overworld();
				WorldData.Site site = SectLifeTour.thunder(s);
				for (WorldData.Zone z : site.zones) {
					if (!z.name.startsWith("array_")) continue;
					BlockPos c = new BlockPos(z.cx(), z.y0 + 1, z.cz());
					if (lv.getChunkSource().getChunkNow(c.getX() >> 4, c.getZ() >> 4) == null || !lv.getBlockState(c).is(com.myriadthunder.Wares.FORMATION)) continue;
					var core = lv.getBlockState(c);
					BlockPos ap = c.offset(2, 0, 0);
					com.myriadthunder.world.SectNetwork.clear();
					var a = com.myriadthunder.world.QiField.place(lv, ap, ap.getX() + 0.5, ap.getZ() + 0.5, true);
					lv.setBlock(c, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
					com.myriadthunder.world.SectNetwork.clear();
					var b = com.myriadthunder.world.QiField.place(lv, ap, ap.getX() + 0.5, ap.getZ() + 0.5, true);
					String cut = String.valueOf(site.netCut);
					lv.setBlock(c, core, 3);
					com.myriadthunder.world.SectNetwork.clear();
					var r = com.myriadthunder.world.QiField.place(lv, ap, ap.getX() + 0.5, ap.getZ() + 0.5, true);
					double fa = com.myriadthunder.core.Qi.field(a.dens, java.util.List.of()), fb = com.myriadthunder.core.Qi.field(b.dens, java.util.List.of()), fr = com.myriadthunder.core.Qi.field(r.dens, java.util.List.of());
					return String.format(java.util.Locale.ROOT, "%s: field %.2f (share %.2f), core broken %.2f (share %.2f, cut %s), set back %.2f (share %.2f, cut %s), %s", z.name, fa, a.deliver, fb, b.deliver, cut, fr, r.deliver, site.netCut, fb < fa - 0.05 && Math.abs(fr - fa) < 0.01 ? "the court lower while cut" : "not lower");
				}
				return "no array loaded";
			});
			say("network: %s", netw);
			ClientTests.check(netw.contains(" lower") && netw.matches(".*field ([0-9.]+) \\(share 1\\.00\\), core broken .*share 0\\.[0-9]+, cut \\[array_.*set back .*share 1\\.00, cut null\\).*"), "breaking a spirit array cuts its court's qi, and setting it back mends it");
			// 2.4.21: a sect whose gate faces water has a dock, built once, with two boats
			String[] coast = new String[1];
			try { server.waitFor(s -> {
				for (WorldData.Site x : WorldData.get(s).sites) {
					if (!"sect".equals(x.kind) || x.planV < 10) continue;
					int[] wa = com.myriadthunder.world.SectDock.ahead(s.overworld(), x);
					if (wa != null && wa[2] >= 0) { coast[0] = x.id; ClientTests.player(s).teleportTo(wa[0] + 0.5, s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, wa[0], wa[1]) + 30, wa[1] + 0.5); return true; }
				}
				return false;
			}, 1200); } catch (AssertionError e) { say("no sect faces water"); }
			if (coast[0] != null) {
				try { server.waitFor(s -> { for (WorldData.Site x : WorldData.get(s).sites) if (x.id.equals(coast[0])) return x.dockDone; return false; }, 6000); } catch (AssertionError e) { say("the dock was not settled in five minutes"); }
				String dock = server.computeOnServer(s -> {
					for (WorldData.Site x : WorldData.get(s).sites) if (x.id.equals(coast[0])) {
						if (x.dock == null) return "none";
						var box = new net.minecraft.world.phys.AABB(x.dock[0] - 12, x.dock[1] - 6, x.dock[2] - 12, x.dock[0] + 12, x.dock[1] + 6, x.dock[2] + 12);
						return x.dock[0] + " " + x.dock[1] + " " + x.dock[2] + ", boats " + s.overworld().getEntitiesOfClass(net.minecraft.world.entity.vehicle.boat.Boat.class, box).size() + ", " + s.overworld().getBlockState(new BlockPos(x.dock[0], x.dock[1] - 1, x.dock[2])).getBlock().getDescriptionId();
					}
					return "?";
				});
				say("dock of %s: %s", coast[0], dock);
				ClientTests.check(dock.contains("boats 2") && dock.contains("spruce_planks"), "a coastal sect has a dock with two boats");
				// the answer lost (a crash before WorldData is saved): asked again, the dock it finds is its mark, and nothing more is built
				String again = server.computeOnServer(s -> {
					for (WorldData.Site x : WorldData.get(s).sites) if (x.id.equals(coast[0]) && x.dock != null) {
						int[] at0 = x.dock.clone();
						x.dockDone = false; x.dock = null;
						boolean settled = com.myriadthunder.world.SectDock.attempt(s.overworld(), x);
						x.dockDone = true; if (x.dock == null) x.dock = at0;
						var box = new net.minecraft.world.phys.AABB(at0[0] - 24, at0[1] - 6, at0[2] - 24, at0[0] + 24, at0[1] + 6, at0[2] + 24);
						return (settled ? "settled" : "not settled") + ", boats " + s.overworld().getEntitiesOfClass(net.minecraft.world.entity.vehicle.boat.Boat.class, box).size();
					}
					return "?";
				});
				say("dock asked again: %s", again);
				ClientTests.check(again.equals("settled, boats 2"), "a dock is never built twice");
			}
			server.runCommand("gamerule advance_time false");

			// the token's guide (shift and use): the sect's places, and what each rank asks
			server.runOnServer(s -> SectGuide.tokenMenu(ClientTests.player(s), SectLifeTour.thunder(s)));
			String menu = server.computeOnServer(s -> MissionsTour.opts(ClientTests.player(s)));
			say("token guide: %s", menu);
			ClientTests.check(menu.contains("Where is the main hall?") && menu.contains("Where is the alchemy pavilion?") && menu.contains("What does each rank ask of me?"), "the token's guide offers the sect's places and the ranks");
			ClientTests.check(!menu.contains("spirit vein rooms"), "an inner disciple is not shown the core disciples' vein rooms");
			int ranks = server.computeOnServer(s -> { SectLife.Talk t = ServerLogic.live(ClientTests.player(s)).talk; for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).startsWith("What does")) return i; return -1; });
			server.runOnServer(s -> SectLife.answer(ClientTests.player(s), ranks));
			String note = server.computeOnServer(s -> { SectLife.Talk t = ServerLogic.live(ClientTests.player(s)).talk; return t == null ? "" : String.join(" | ", t.lines.stream().map(Lang::plain).toList()); });
			say("ranks: %s", note);
			ClientTests.check(note.contains("Inner Disciple") && note.contains("Grand Elder"), "the ranks' needs are told");
			int hallOpt = server.computeOnServer(s -> { SectGuide.tokenMenu(ClientTests.player(s), SectLifeTour.thunder(s)); SectLife.Talk t = ServerLogic.live(ClientTests.player(s)).talk; for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).contains("main hall")) return i; return -1; });
			server.runOnServer(s -> SectLife.answer(ClientTests.player(s), hallOpt));
			String lit = server.computeOnServer(s -> { SectLife.Talk t = ServerLogic.live(ClientTests.player(s)).talk; return t == null ? "" : Lang.plain(t.lines.getFirst()); });
			say("main hall: %s", lit);
			ClientTests.check(lit.contains("main hall"), "the way to the main hall is lit");

			// the journal: given with the first token in play; here handed over, then used
			server.runOnServer(s -> ClientTests.player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(Journal.ID)))));
			boolean is = server.computeOnServer(s -> Journal.is(ClientTests.player(s).getMainHandItem()));
			ClientTests.check(is, "the Wanderer's Journal is an item");
			server.runOnServer(s -> Journal.open(ClientTests.player(s)));
			String pages = server.computeOnServer(s -> MissionsTour.opts(ClientTests.player(s)));
			say("journal: %s", pages);
			ClientTests.check(pages.contains("Azure Thunder") || pages.contains("Thunder"), "the journal records Thunder");
			server.runOnServer(s -> SectLife.answer(ClientTests.player(s), 0));
			String way = server.computeOnServer(s -> { SectLife.Talk t = ServerLogic.live(ClientTests.player(s)).talk; return t == null ? "" : Lang.plain(t.lines.getFirst()); });
			say("journal way: %s", way);
			ClientTests.check(way.startsWith("The way toward"), "the journal lights the way");
			say("done");
		}
	}
}
