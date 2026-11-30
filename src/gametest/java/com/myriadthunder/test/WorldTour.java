package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.client.TalkScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Qi;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.PeakPlan;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A tour of what version 2 adds to the world: flight, qi density, the new blocks and weapons, a sect, a city, the capital and a camp. */
final class WorldTour {
	private WorldTour() {}

	static TestSingleplayerContext world;
	static TestServerContext server;
	static ClientGameTestContext ctx;

	static void hud(boolean show) { ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden() == show) mc.gui.hud.toggle(); }); }

	static double lastX = 1e9, lastZ = 1e9;

	/** Stand somewhere, wait for the place to be built and drawn, and take a picture. */
	static void shot(String name, double x, double y, double z, float yaw, float pitch) {
		boolean far = Math.abs(x - lastX) + Math.abs(z - lastZ) > 400;
		lastX = x; lastZ = z;
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %.1f %.1f %.1f %.1f", x, y, z, yaw, pitch));
		ctx.waitTicks(far ? 500 : 60);
		try { server.waitFor(s -> Sites.pending() == 0, 2400); } catch (AssertionError e) { System.out.println("[tour] still building at " + name); }
		ctx.waitTicks(far ? 300 : 100);
		ctx.takeScreenshot(name);
		System.out.println("[tour] shot " + name);
	}

	/** Wait for the chunks to draw; a slow software renderer may not finish, and the picture is still worth taking. */
	static void settle(int ticks) {
		try { world.getConnection().waitForChunksRender(ticks); }
		catch (AssertionError e) { System.out.println("[tour] chunks still drawing after " + ticks + " ticks"); }
	}

	/** Where the holder of a post stands, or null if nobody holds it. */
	static int[] postOf(WorldData.Site s, String role) {
		for (Roster.Member m : s.roster) if (m.hasPost && role.equals(m.role)) return new int[]{m.px, m.py, m.pz};
		return null;
	}

	/** A sect on a plot has its halls where the land put them: each is found by the post kept there, and looked at from the south. */
	static void sectOnPlot(WorldData.Site t) {
		String[][] views = {{"20-sect-gate", "gate"}, {"22-meditation-field", "field"}, {"23-library", "library"}, {"24-arena", "arena"}, {"25-mission-pavilion", "mission"},
			{"26-herb-gardens", "herbs"}, {"27-trial-pagoda", "trial"}, {"28-grand-hall", "hall"}, {"29-alchemy-pavilion", "alchemy"}, {"30-forging-hall", "forge"}, {"31-shrine", "shrine"}, {"32-vault", "vault"}};
		for (String[] v : views) {
			int[] p = postOf(t, v[1]);
			if (p == null) { System.out.println("[tour] nobody keeps the post " + v[1]); continue; }
			shot(v[0], p[0] + 0.5, p[1] + 9, p[2] + 16.5, 180, 25);
		}
		shot("37-sect-from-above", t.x, t.y + 110, t.z + 130, 180, 55);
	}

	static WorldData.Site site(String id) { return server.computeOnServer(s -> WorldData.get(s).site(id)); }

	static void run(ClientGameTestContext c) {
		ctx = c;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			world = w;
			server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(10));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("weather clear");
			server.runCommand("gamemode creative @p");
			int placed = server.waitFor(s -> WorldData.get(s).placed, 1200);
			ClientTests.check(placed >= 0, "the world was sited");
			List<String> log = server.computeOnServer(s -> {
				List<String> out = new java.util.ArrayList<>();
				WorldData d = WorldData.get(s);
				for (WorldData.Site x : d.sites) {
					if (x.parent == null && !x.kind.equals("camp")) out.add(x.kind + " " + x.name + " at " + x.x + " " + x.y + " " + x.z + " people " + x.roster.size());
					if (x.kind.equals("sect")) { String bad = Roster.check(Data.sect(x.sect), x.roster); if (bad != null) throw new AssertionError(x.name + ": " + bad); }
				}
				return out;
			});
			log.forEach(l -> System.out.println("[tour] " + l));

			/* ---- qi density on a natural vein, the blocks, the weapons, flight ---- */
			int[] vein = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Qi.Vein best = null;
				for (Qi.Vein v : Qi.near(s.overworld().getSeed(), p.getX(), p.getZ())) if (best == null || v.grade() > best.grade()) best = v;
				return best == null ? null : new int[]{best.x(), best.z(), best.grade()};
			});
			ClientTests.check(vein != null, "a natural vein lies near spawn");
			server.runCommand("tp @p " + vein[0] + " 200 " + (vein[1] + 6));
			ctx.waitTicks(400);
			// a stone terrace over whatever the land is here (the first try found a lava lake)
			int gy = server.computeOnServer(s -> {
				var lv = s.overworld();
				int top = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, vein[0], vein[1] + 6) + 2;
				for (int dx = -9; dx <= 13; dx++) for (int dz = -5; dz <= 11; dz++) {
					lv.setBlockAndUpdate(new BlockPos(vein[0] + dx, top - 1, vein[1] + dz), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
					for (int dy = 0; dy < 6; dy++) lv.setBlockAndUpdate(new BlockPos(vein[0] + dx, top + dy, vein[1] + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
				}
				return top;
			});
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator cu = ServerLogic.get(p);
				cu.r = 3; cu.j = 2; cu.qi = Rules.need(cu) * 0.9;
				BlockPos b = new BlockPos(vein[0] - 5, gy, vein[1] + 2);
				for (int i = 0; i < 6; i++) p.level().setBlockAndUpdate(b.offset(i * 2, 0, 0), Wares.CRYSTAL[i].defaultBlockState());
				for (int i = 0; i < 6; i++) p.level().setBlockAndUpdate(b.offset(i * 2, 0, -2), Wares.VEIN[i].defaultBlockState());
				for (int i = 0; i < 3; i++) p.level().setBlockAndUpdate(b.offset(i * 2, 0, 2), Wares.MAT[i].defaultBlockState());
				p.level().setBlockAndUpdate(b.offset(7, 0, 2), Wares.BATH.defaultBlockState());
				p.level().setBlockAndUpdate(b.offset(9, 0, 2), Wares.FORMATION.defaultBlockState());
				int k = 0;
				for (String st : Wares.STATIONS) p.level().setBlockAndUpdate(b.offset(k++ * 2 - 2, 0, -4), Wares.STATION.get(st).defaultBlockState());
				for (Data.WeaponKind wk : Data.WeaponKind.values()) for (int g = 0; g < 3; g++) ServerLogic.give(p, Wares.weapon(wk, g));
			});
			server.runCommand("gamemode survival @p");
			server.runCommand(String.format("tp @p %d %d %d 180 35", vein[0], gy + 1, vein[1] + 7));
			ctx.waitTicks(80);
			ctx.takeScreenshot("10-vein-blocks-density");
			ClientTests.check(server.computeOnServer(s -> ServerLogic.live(ClientTests.player(s)).qi.field > 1.05), "the vein thickens the qi");
			ctx.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
			ctx.waitTicks(10);
			ctx.takeScreenshot("11-weapons");
			ctx.setScreen(() -> null);
			// flight: granted at Core Formation, costs Qi, shows on the HUD
			ClientTests.check(server.computeOnServer(s -> ClientTests.player(s).getAbilities().mayfly), "a Core Formation cultivator may fly");
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.getAbilities().flying = true; p.onUpdateAbilities(); p.teleportTo(p.getX(), p.getY() + 12, p.getZ()); });
			ctx.waitTicks(60);
			ctx.takeScreenshot("12-flight");
			double q0 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).qi);
			ctx.waitTicks(60);
			double q1 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).qi);
			System.out.println("[tour] qi in flight " + q0 + " -> " + q1 + ", flying " + server.computeOnServer(s -> ClientTests.player(s).getAbilities().flying));
			ClientTests.check(server.computeOnServer(s -> ClientTests.player(s).isAlive()), "the cultivator lived through the flight");
			server.runCommand("gamemode creative @p");
			server.runOnServer(s -> { Cultivator cu = ServerLogic.get(ClientTests.player(s)); cu.r = 9; cu.j = 0; });
			hud(false);

			/* ---- a sect ---- */
			WorldData.Site t = site("sect_thunder");
			ClientTests.check(t != null, "the Thunder sect was sited");
			// a sect on a plot is surveyed and drawn off the server thread when the world starts: it is ready within the minute
			ClientTests.check(server.waitFor(s -> Sites.ready(WorldData.get(s).site("sect_thunder")), 2400) >= 0, "the Thunder sect is ready to be built");
			double sx = t.x, sy = t.y, sz = t.z + 28;
			if (Sites.plotted(t)) sectOnPlot(t);
			else {
				shot("20-sect-gate", sx, sy + 7, sz + 186, 180, 2);
				shot("21-sect-from-the-south", sx, sy + 85, sz + 250, 180, 32);
				shot("22-outer-courtyard", sx, sy + 24, sz + 152, 180, 28);
				shot("23-library-and-field", sx - 14, sy + 10, sz + 126, 140, 8);
				shot("24-arena-and-trial-pagoda", sx + 14, sy + 10, sz + 126, -140, 8);
				shot("25-dormitory", sx - 70, sy + 3, sz + 104, 90, 5);
				shot("26-herb-gardens-and-pens", sx, sy + 20, sz + 120, 0, 35);
				shot("27-inner-courtyard", sx, sy + 22, sz + 80, 180, 30);
				shot("28-grand-hall", sx, sy + 2, sz + 22.5, 180, -5);
				shot("29-core-courtyard-and-peaks", sx, sy + 45, sz + 20, 180, 38);
				shot("30-vein-room", sx + 5.5, sy + 1, sz - 22.5, 150, 25);
				shot("31-elder-peak", sx - 44, sy + 20, sz - 14, 90, 12);
				shot("32-leader-courtyard", sx, sy + 14, sz - 50, 180, 25);
				shot("33-back-mountains", sx, sy + 50, sz - 80, 180, 28);
				shot("34-sword-cemetery", sx - 14, sy + 5, sz - 95, 180, 18);
				shot("35-sealed-abyss", sx + 15, sy + 4, sz - 101, 180, 55);
				shot("36-punishment-cliff", sx + 40, sy + 34, sz - 128, -120, 15);
				shot("37-sect-from-above", sx, sy + 110, sz + 130, 180, 55);
			}
			// people: the examiner, and what they say
			int[] ex = postOf(t, "examiner");
			if (Sites.plotted(t) && ex != null) shot("38-examiner", ex[0] + 0.5, ex[1], ex[2] + 3.5, 180, 0);
			else shot("38-examiner", sx + 8.5, sy, sz + 142.5, 180, 0);
			int seen = server.waitFor(s -> { WorldData.Site x = WorldData.get(s).site("sect_thunder"); for (Roster.Member m : x.roster) if (m.role.equals("examiner") && People.bodyOf(x, m) != null) return true; return false; }, 400);
			ClientTests.check(seen >= 0, "the examiner stands at their post");
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator cu = ServerLogic.get(p);
				cu.r = 1; cu.j = 2;
				WorldData.Site x = WorldData.get(s).site("sect_thunder");
				for (Roster.Member m : x.roster) if (m.role.equals("examiner")) { Npc n = People.bodyOf(x, m); if (n != null) SectLife.talk(p, n); }
			});
			ctx.waitForScreen(TalkScreen.class);
			ctx.waitTicks(10);
			ctx.takeScreenshot("39-examiner-talk");
			ctx.clickScreenButton("Take the test");
			ctx.waitTicks(20);
			ClientTests.check(server.computeOnServer(s -> "thunder".equals(ServerLogic.get(ClientTests.player(s)).sect)), "passing the test joins the sect");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.SECT));
			ctx.waitTicks(25);
			ctx.takeScreenshot("40-sect-tab");
			ctx.setScreen(() -> null);
			server.runOnServer(s -> { Cultivator cu = ServerLogic.get(ClientTests.player(s)); cu.r = 9; cu.j = 0; });

			/* ---- a city, the capital, a camp ---- */
			WorldData.Site city = site("town_1"), cap = site("town_0"), camp = site("camp_0");
			if (city != null) {
				shot("50-city-from-above", city.x, city.y + 95, city.z + 120, 180, 40);
				shot("51-city-market", city.x, city.y + 9, city.z + 26, 180, 18);
				shot("52-city-street", city.x + 1, city.y + 2, city.z + 60, 180, 0);
				for (WorldData.Zone zn : city.zones) if (zn.name.equals("tourney")) {       // the tournament grounds (2.4.14)
					shot("52t-tournament-grounds", zn.cx() + 0.5, city.y + 24, zn.cz() + 3.5, 180, 85);
					shot("52u-tournament-ring", zn.cx() + 0.5, city.y + 12, zn.cz() + 19.5, 180, 30);
					break;
				}
				int oi = 0;
				for (WorldData.Zone zn : city.zones) if (zn.name.startsWith("office_") && oi < 3) {
					oi++;
					shot("52" + (char) ('a' + oi) + "-sect-office", zn.cx() + 0.5, city.y + 12, zn.cz() + 24.5, 180, 25);
					shot("52" + (char) ('a' + oi) + "-sect-office-inside", zn.cx() + 0.5, city.y + 1.6, zn.z1 + 0.5 - 1, 180, 5);
				}
			}
			if (cap != null) {
				shot("53-capital-from-above", cap.x, cap.y + 120, cap.z + 150, 180, 40);
				shot("54-palace", cap.x, cap.y + 16, cap.z - 4, 180, 12);
				shot("55-throne-hall", cap.x, cap.y + 4, cap.z - 62.5, 180, -3);
				shot("57-hall-of-sects", cap.x + 50, cap.y + 16, cap.z - 24, 0, 22);
				shot("58-hall-of-sects-aisle", cap.x + 28, cap.y + 2, cap.z + 12.5, 270, 2);
				shot("59-hall-of-sects-alcoves", cap.x + 50, cap.y + 2, cap.z + 12.5, 0, 0);
			}
			if (camp != null) shot("56-camp", camp.x + 10, camp.y + 5, camp.z + 16, 150, 15);
			// the Peak of Gathered Heavens (2.4.16): sited in every world, with its judge and onlookers
			WorldData.Site pk = site("peak");
			ClientTests.check(pk != null, "the Peak of Gathered Heavens was sited");
			if (pk != null) {
				int judges = 0, seats = 0;
				for (Roster.Member m : pk.roster) { if (m.role.equals("peak_judge")) judges++; if (m.role.equals("peak_seat")) seats++; }
				ClientTests.check(judges == 1 && seats == 30, "the peak has a judge and thirty onlookers (" + judges + ", " + seats + ")");
				boolean ring = false;
				for (WorldData.Zone zn : pk.zones) if (zn.name.equals("peak_ring")) ring = true;
				ClientTests.check(ring, "the peak has its ring zone");
				System.out.println("[tour] the peak stands at " + pk.x + " " + pk.y + " " + pk.z);
				server.runCommand("time set noon");
				int top = pk.y + PeakPlan.TOP;
				shot("60-peak-from-afar", pk.x, pk.y + 55, pk.z + 125, 180, 12);
				shot("61-peak-from-above", pk.x, pk.y + 150, pk.z + 100, 180, 52);
				shot("62-peak-ring", pk.x + 0.5, top + 16, pk.z + 34, 180, 28);
				shot("63-peak-gate-and-ring", pk.x + 0.5, top + 3, pk.z + 17.5, 180, 5);
				shot("64-peak-pavilion", pk.x + 0.5, top + 2, pk.z - 5, 180, 4);
				shot("65-peak-stair", pk.x + 0.5, top + 8, pk.z + 23.5, 0, 28);
				shot("66-peak-banner-screen", pk.x - 5.5, top + 5, pk.z + 4, -90, -6);
				shot("67-peak-gate-flags", pk.x + 0.5, top + 4, pk.z + 28, 180, 4);
			}
			hud(true);
		}
	}
}
