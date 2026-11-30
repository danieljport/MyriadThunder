package com.myriadthunder.test;

import com.myriadthunder.AuraSync;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.AuraClient;
import com.myriadthunder.client.effects.AuraFilmLayer;
import com.myriadthunder.client.effects.AuraFx;
import com.myriadthunder.client.effects.FxApi;
import com.myriadthunder.client.effects.FxEngine;
import com.myriadthunder.client.effects.FxSettings;
import com.myriadthunder.client.effects.FxStrips;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.fx.AuraSpec;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 2.5.1.13 (MT_TEST=aura): the cultivation aura in a real client. Your aura is synced and drawn; it stays concealed (a
 * faint haze) until released, and the release key's message releases it; twelve realm pictures on the cultivator's path
 * and the martial and dual forms, with the skin films; a breakthrough sends its burst; sect members carry auras by their
 * realm, an elder's bigger than a disciple's; twenty auras inside the frame budget; the setting off hides all.
 */
final class AuraTour {
	private AuraTour() {}

	static void say(String f, Object... a) { System.out.println("[aura] " + String.format(Locale.ROOT, f, a)); }

	static final int Y = 120;

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			FxSettings.level(FxSettings.Level.FULL);
			FxSettings.ring(FxSettings.Ring.RELEASE);
			int pid = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
					lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
					for (int y = Y; y <= Y + 8; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
				for (String c : new String[]{"time set 6000", "gamerule advance_time false", "difficulty peaceful"})
					s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
				p.teleportTo(0.5, Y, 0.5);
				p.setYRot(180); p.setXRot(0);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, com.myriadthunder.core.Data.Path.CULTIVATOR, "Tester");
				c.path = "CULTIVATOR"; c.r = 3; c.j = 0; c.core = 2;
				AuraSync.update(p);
				return p.getId();
			});
			ctx.runOnClient(mc -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			ctx.waitTicks(30);

			// 1. your aura is synced and drawn, concealed while idle (standing still two seconds is meditation: cultivating)
			server.runOnServer(s -> AuraSync.stir(ClientTests.player(s)));
			ctx.waitTicks(6);
			String v0 = ctx.computeOnClient(mc -> mc.player.getAttached(AuraSync.AURA_V));
			boolean live0 = ctx.computeOnClient(mc -> FxEngine.find(pid, "aura") != null);
			int idleQ = ctx.computeOnClient(mc -> FxEngine.lastQuads);
			say("your aura: %s, effect live %b, idle quads %d", v0, live0, idleQ);
			if (v0 == null || !live0) fails.add("your aura reaches your client and plays; ");
			AuraSpec s0 = AuraSpec.decode(v0);
			if (s0 == null || s0.state != AuraSpec.IDLE) fails.add("standing about, the aura is concealed (idle); ");

			// 2. the release key's message releases it; drawn back in, it is concealed again
			ctx.runOnClient(mc -> AuraClient.release(mc, true));
			ctx.waitTicks(25);
			boolean rel = ctx.computeOnClient(AuraClient::released);
			int relQ = ctx.computeOnClient(mc -> FxEngine.lastQuads);
			say("released %b, quads %d (idle %d)", rel, relQ, idleQ);
			if (!rel) fails.add("the release message releases the aura; ");
			if (relQ <= idleQ + 4) fails.add("a released aura shows far more than a concealed one (" + relQ + " against " + idleQ + "); ");
			ctx.runOnClient(mc -> AuraClient.release(mc, false));
			ctx.waitTicks(10);
			server.runOnServer(s -> AuraSync.stir(ClientTests.player(s)));
			ctx.waitTicks(6);
			AuraSpec s1 = AuraSpec.decode(ctx.computeOnClient(mc -> mc.player.getAttached(AuraSync.AURA_V)));
			if (ctx.computeOnClient(AuraClient::released) || s1 == null || s1.state != AuraSpec.IDLE) fails.add("drawn back in, the aura is concealed again; ");
			ctx.takeScreenshot("aura-concealed");

			// 3. twelve realms on the cultivator's path, released, from in front; a breakthrough sends its burst
			ctx.runOnClient(mc -> AuraClient.release(mc, true));
			int rec0 = ctx.computeOnClient(mc -> FxApi.received), most = 0;
			double lastScale = 0;
			for (int r = 0; r <= 11; r++) {
				final int rr = r;
				server.runOnServer(s -> {
					ServerPlayer p = ClientTests.player(s);
					Cultivator c = ServerLogic.get(p);
					c.r = rr; c.j = 0; c.fp = 20 + rr * 12; c.core = rr >= 3 ? Math.min(5, 1 + rr / 2) : -1; c.soul = rr >= 4 ? 1 : -1;
					c.laws.clear();
					if (rr >= 5) for (String l : new String[]{"yang", "l2", "z1", "k1"}) c.laws.put(l, 1);
					if (rr >= 9) c.laws.put("l3", 1);
					p.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4 + rr * 0.55);
					AuraSync.update(p);
				});
				ctx.waitTicks(60);   // past the breakthrough's burst
				String v = ctx.computeOnClient(mc -> mc.player.getAttached(AuraSync.AURA_V));
				AuraSpec a = AuraSpec.decode(v);
				int q = ctx.computeOnClient(mc -> FxEngine.lastQuads);
				most = Math.max(most, q);
				ctx.takeScreenshot(String.format(Locale.ROOT, "aura-realm-%02d", r));
				double sc = a == null ? 0 : AuraFx.scaleOf(a);
				say("realm %d: %s, %d quads, scale %.2f", r, v, q, sc);
				if (a == null || a.r != r) fails.add("realm " + r + " reaches the client; ");
				else if (sc < lastScale) fails.add("realm " + r + " is not drawn smaller than the last; ");
				lastScale = sc;
			}
			int bursts = ctx.computeOnClient(mc -> FxApi.received) - rec0;
			say("breakthroughs: %d messages for 11 realms gained", bursts);
			if (bursts < 11) fails.add("each breakthrough sends its burst (" + bursts + "); ");

			// 4. the martial path and the dual aura, with the films on the skin
			int films0 = AuraFilmLayer.drawn;
			int[][] mart = {{4, 0}, {5, 0}, {6, 0}, {8, 0}, {11, 0}, {6, 7}, {9, 10}};
			for (int[] mm : mart) {
				server.runOnServer(s -> {
					ServerPlayer p = ClientTests.player(s);
					Cultivator c = ServerLogic.get(p);
					c.path = mm[1] > 0 ? "DUAL" : "MARTIAL"; c.ms = mm[0] * 3; c.r = mm[1]; c.j = 0;
					c.laws.clear();
					if (mm[0] >= 8) c.laws.put("i_fist", 1);
					p.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(5.5);
					AuraSync.update(p);
				});
				ctx.waitTicks(60);
				String v = ctx.computeOnClient(mc -> mc.player.getAttached(AuraSync.AURA_V));
				ctx.takeScreenshot(String.format(Locale.ROOT, "aura-%s-m%02d%s", mm[1] > 0 ? "dual" : "martial", mm[0], mm[1] > 0 ? "-r" + mm[1] : ""));
				say("%s m%d r%d: %s", mm[1] > 0 ? "dual" : "martial", mm[0], mm[1], v);
			}
			// the film lies over armour and robes, not under them (Fable audit 1)
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
				p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
				Cultivator c = ServerLogic.get(p);
				c.path = "MARTIAL"; c.ms = 18; c.r = 0;
				p.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(3);
				AuraSync.update(p);
			});
			ctx.waitTicks(40);
			ctx.takeScreenshot("aura-martial-m06-armoured");
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY); p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.item.ItemStack.EMPTY); });
			int films = AuraFilmLayer.drawn - films0;
			say("films drawn: %d frames", films);
			if (films <= 0) fails.add("the martial path wears its films on the skin; ");

			// 5. first person: the owner sees only a trace
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			ctx.waitTicks(10);
			ctx.takeScreenshot("aura-first-person");
			ctx.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));

			// 6. sect members by realm: an elder's aura is bigger than a disciple's
			int[] npcs = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				ServerLogic.get(p).path = "CULTIVATOR"; ServerLogic.get(p).r = 2; ServerLogic.get(p).ms = 0;
				p.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4);
				p.connection.teleport(0.5, Y, 8.5, 180, 10);
				int[] out = new int[22];
				double[] taus = {1.2, 7.0};
				for (int i = 0; i < 22; i++) {
					Npc n = Creatures.NPC.create(lv, EntitySpawnReason.COMMAND);
					n.temp = true; n.rival = "frost"; n.against = null; n.lifeEnd = Long.MAX_VALUE / 4;
					n.tau = i < 2 ? taus[i] : 0.5 + (i % 10);
					n.setSkin("frost_rival_" + (i % 2 == 0 ? "m" : "f"));
					n.setNoAi(true);
					double x = i < 2 ? -1.5 + i * 3 : -9 + (i - 2) % 10 * 2, z = i < 2 ? 3.5 : (i < 12 ? -2.5 : -6.5);
					n.snapTo(x, Y, z, 0, 0);
					lv.addFreshEntity(n);
					out[i] = n.getId();
				}
				return out;
			});
			ctx.waitTicks(45);
			ctx.runOnClient(AuraClient::look);
			String vd = ctx.computeOnClient(mc -> { Entity e = mc.level.getEntity(npcs[0]); return e == null ? null : e.getAttached(AuraSync.AURA_V); });
			String ve = ctx.computeOnClient(mc -> { Entity e = mc.level.getEntity(npcs[1]); return e == null ? null : e.getAttached(AuraSync.AURA_V); });
			AuraSpec dsp = AuraSpec.decode(vd), esp = AuraSpec.decode(ve);
			say("disciple %s; elder %s", vd, ve);
			if (dsp == null || esp == null) fails.add("sect members carry auras; ");
			else if (!(AuraFx.scaleOf(esp) > AuraFx.scaleOf(dsp) && AuraFx.grows(dsp, esp))) fails.add("an elder's aura is bigger than a disciple's; ");

			// 7. twenty auras on screen, all showing (in a fight), inside the budget
			// a blow just taken counts as fighting for five seconds (AuraSync.FIGHT_TICKS)
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				for (int id : npcs) if (s.overworld().getEntity(id) instanceof Npc n) n.setLastHurtByMob(p);
			});
			ctx.waitTicks(25);
			ctx.runOnClient(AuraClient::look);
			ctx.waitTicks(20);
			int live = ctx.computeOnClient(mc -> FxEngine.live()), q22 = ctx.computeOnClient(mc -> FxEngine.lastQuads);
			double ms = ctx.computeOnClient(mc -> FxEngine.frameMs());
			ctx.takeScreenshot("aura-twenty");
			int fighting = ctx.computeOnClient(mc -> { int n = 0; for (int id : npcs) { Entity e = mc.level.getEntity(id); AuraSpec q = e == null ? null : AuraSpec.decode(e.getAttached(AuraSync.AURA_V)); if (q != null && q.state == AuraSpec.FIGHTING) n++; } return n; });
			say("sect members fighting: %d of %d", fighting, npcs.length);
			if (fighting < 20) fails.add("sect members in a fight show their aura (" + fighting + "); ");
			say("twenty-two sect members and you: %d live, %d quads, %.3f ms a frame (budget %.1f)", live, q22, ms, FxSettings.budgetMs());
			if (live < 21) fails.add("twenty auras play at once (" + live + "); ");
			if (ms > FxSettings.budgetMs()) fails.add(String.format(Locale.ROOT, "twenty auras inside %.1f ms (%.3f); ", FxSettings.budgetMs(), ms));

			// 8. the setting off hides everything, films included
			FxSettings.level(FxSettings.Level.OFF);
			ctx.waitTicks(25);
			int f0 = AuraFilmLayer.drawn;
			ctx.waitTicks(10);
			int offLive = ctx.computeOnClient(mc -> FxEngine.live()), offQ = ctx.computeOnClient(mc -> FxEngine.lastQuads), offF = AuraFilmLayer.drawn - f0;
			say("off: %d live, %d quads, %d film frames", offLive, offQ, offF);
			if (offLive != 0 || offQ != 0 || offF != 0) fails.add("the setting off hides every aura; ");
			FxSettings.level(FxSettings.Level.FULL);

			int errors = ctx.computeOnClient(mc -> FxEngine.hookErrors);
			String missing = ctx.computeOnClient(mc -> String.join(", ", FxStrips.MISSING));
			say("failures %d (%s); missing strips [%s]", errors, ctx.computeOnClient(mc -> String.valueOf(FxEngine.lastError)), missing);
			if (errors > 0) fails.add("no aura fails to draw (" + errors + "); ");
			if (!missing.isEmpty()) fails.add("every aura strip exists (" + missing + "); ");

			ctx.runOnClient(mc -> { mc.options.setCameraType(CameraType.FIRST_PERSON); if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			if (!fails.isEmpty()) throw new AssertionError("[aura] " + fails);
			say("PASS");
		}
	}
}
