package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.effects.AbilityFx;
import com.myriadthunder.client.effects.FxApi;
import com.myriadthunder.client.effects.FxData;
import com.myriadthunder.client.effects.FxEffect;
import com.myriadthunder.client.effects.FxEngine;
import com.myriadthunder.client.effects.FxPos;
import com.myriadthunder.client.effects.FxSettings;
import com.myriadthunder.client.effects.FxSprite;
import com.myriadthunder.client.effects.FxStrips;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 2.5.1.11 and 2.5.1.12 (MT_TEST=effects): the effects framework (F5) and the attack graphics in a real client.
 * A cast on the server reaches the client as one message and becomes an effect. Every ability in fx/abilities.json is
 * drawn at three realms (tau 0.5, 4 and 9) with no strip missing and no recipe failing. Thirty effects at once stay
 * inside the frame budget (2 ms of the frame, †); the light setting keeps its cap of 20; off draws nothing; an effect
 * far away is culled. Pictures of each kind and of an ultimate at each tier, by day and at dusk.
 */
final class EffectsTour {
	private EffectsTour() {}

	static void say(String f, Object... a) { System.out.println("[effects] " + String.format(Locale.ROOT, f, a)); }

	static final int Y = 120;
	/** The husk stands this far north of the player's start, inside a strike's reach of 5 blocks. */
	static final double HZ = -3.5;

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			FxSettings.level(FxSettings.Level.FULL);
			int[] ids = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -14; x <= 50; x++) for (int z = -20; z <= 72; z++) {
					lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
					for (int y = Y; y <= Y + 6; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
				}
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "difficulty normal");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set 6000");
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "gamerule advance_time false");
				p.teleportTo(0.5, Y, 0.5);
				p.setYRot(180); p.setXRot(0);
				net.minecraft.world.entity.Mob m = net.minecraft.world.entity.EntityTypes.HUSK.create(lv, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				m.snapTo(0.5, Y, HZ, 0, 0);
				m.setNoAi(true);
				m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100000);
				m.setHealth(100000);
				lv.addFreshEntity(m);
				p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.position().add(0, 1, 0));
				return new int[]{p.getId(), m.getId()};
			});
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(30);

			// 1. a real cast reaches the client as one message and plays
			int before = ctx.computeOnClient(mc -> FxApi.received);
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, com.myriadthunder.core.Data.Path.CULTIVATOR, "Tester");
				Rules.learnAbility(c, "abil_frost_lotus", null);
				Rules.slotAbility(c, Rules.derive(c), 0, "abil_frost_lotus");
				c.abil.reserve = 1;
				com.myriadthunder.V6Logic.cast(p, 0, ids[1]);
			});
			ctx.waitTicks(6);
			int got = ctx.computeOnClient(mc -> FxApi.received) - before, live = ctx.computeOnClient(mc -> FxEngine.live());
			say("a cast: %d message(s) reached the client, %d effect(s) live", got, live);
			if (got < 1 || live < 1) fails.add("a cast on the server plays an effect on the client; ");
			ctx.waitTicks(40);

			// 2. every ability at three realms
			List<String> all = ctx.computeOnClient(mc -> new ArrayList<>(FxData.abilityIds()));
			say("%d abilities in the data, %d strips", all.size(), ctx.computeOnClient(mc -> FxStrips.count()));
			if (all.size() < 100) fails.add("fx/abilities.json lists every ability (got " + all.size() + "); ");
			int maxQuads = 0, made = 0;
			for (double tau : new double[]{0.5, 4, 9}) {
				for (int i = 0; i < all.size(); i += 8) {
					List<String> batch = all.subList(i, Math.min(all.size(), i + 8));
					final double tt = tau;
					made += ctx.computeOnClient(mc -> { int n = 0; for (String id : batch) if (play(mc, id, ids, tt, 0.7)) n++; return n; });
					ctx.waitTicks(25);
					maxQuads = Math.max(maxQuads, ctx.computeOnClient(mc -> FxEngine.lastQuads));
				}
				ctx.runOnClient(mc -> FxEngine.clear());
			}
			int errors = ctx.computeOnClient(mc -> FxEngine.hookErrors);
			String missing = ctx.computeOnClient(mc -> String.join(", ", FxStrips.MISSING));
			say("%d of %d effects made; most quads in a frame %d; %d failures (%s); missing strips: [%s]", made, all.size() * 3, maxQuads, errors, ctx.computeOnClient(mc -> String.valueOf(FxEngine.lastError)), missing);
			if (made < all.size() * 3) fails.add("every ability makes an effect at every realm (" + made + "); ");
			if (errors > 0) fails.add("no effect recipe fails (" + errors + "); ");
			if (!missing.isEmpty()) fails.add("every strip asked for exists (" + missing + "); ");

			// 3. pictures by kind and an ultimate at each tier, by day and at dusk
			String[][] shots = {
				{"abil_frost_lotus", "0.5", "10"}, {"abil_flame_ring", "4", "14"}, {"abil_iron_skin", "4", "12"},
				{"abil_scorching_aura", "4", "14"}, {"abil_flash_step", "4", "6"}, {"abil_chain_lightning", "4", "8"},
				{"abil_great_sun_descends", "0", "30"}, {"abil_great_sun_descends", "3", "30"}, {"abil_great_sun_descends", "5", "30"},
				{"abil_great_sun_descends", "8", "30"}, {"abil_eternal_winter", "5", "30"}};
			ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			for (String time : new String[]{"6000", "13200"}) {
				server.runOnServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set " + time));
				ctx.waitTicks(5);
				for (String[] sh : shots) {
					double tau = Double.parseDouble(sh[1]);
					boolean ult = sh[0].startsWith("abil_great_sun") || sh[0].startsWith("abil_eternal_winter");
					// stand back far enough to see the whole picture: an ultimate's width grows with the realm
					double dist = ult ? com.myriadthunder.core.fx.FxReach.ultimateAcross(tau) * 0.7 + 8 : 4;
					// from the side and behind, so the husk is not hidden behind the caster
					double px = 0.5 + dist * 0.45, pz = HZ + dist * 0.9;
					float yaw = (float) Math.toDegrees(Math.atan2(-(0.5 - px), HZ - pz));
					server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.connection.teleport(px, Y, pz, yaw, ult ? -18 : 12); });
					ctx.waitTicks(4);
					String name = "effects-" + ("6000".equals(time) ? "day" : "dusk") + "-" + sh[0].substring(5) + "-t" + sh[1];
					ctx.runOnClient(mc -> play(mc, sh[0], ids, tau, 1));
					if (ult) { ctx.waitTicks(12); ctx.takeScreenshot(name + "-gather"); ctx.waitTicks(22); ctx.takeScreenshot(name + "-impact"); }
					else { ctx.waitTicks(Integer.parseInt(sh[2])); ctx.takeScreenshot(name); }
					ctx.runOnClient(mc -> FxEngine.clear());
					ctx.waitTicks(2);
				}
			}
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.connection.teleport(0.5, Y, 0.5, 180, 8); });
			ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			server.runOnServer(s -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "time set 6000"));

			// 4. thirty at once inside the budget
			List<String> thirty = all.subList(0, Math.min(30, all.size()));
			ctx.runOnClient(mc -> { for (String id : thirty) play(mc, id, ids, 4, 0.7); });
			ctx.waitTicks(30);
			double ms = ctx.computeOnClient(mc -> FxEngine.frameMs());
			int live30 = ctx.computeOnClient(mc -> FxEngine.live()), q30 = ctx.computeOnClient(mc -> FxEngine.lastQuads), deg = ctx.computeOnClient(mc -> FxEngine.degrade());
			ctx.takeScreenshot("effects-thirty");
			say("thirty at once: %d live, %d quads, %.3f ms a frame (budget %.1f), degrade %d", live30, q30, ms, FxSettings.budgetMs(), deg);
			if (ms > FxSettings.budgetMs()) fails.add(String.format(Locale.ROOT, "thirty effects inside %.1f ms (%.3f); ", FxSettings.budgetMs(), ms));
			ctx.runOnClient(mc -> FxEngine.clear());

			// 5. the light setting keeps its cap
			FxSettings.level(FxSettings.Level.LOW);
			ctx.runOnClient(mc -> { for (String id : thirty) play(mc, id, ids, 4, 0.7); });
			ctx.waitTicks(5);
			int lowLive = ctx.computeOnClient(mc -> FxEngine.live());
			say("light: %d live of 30 played (cap %d)", lowLive, FxSettings.maxEffects());
			if (lowLive > 20) fails.add("the light setting keeps 20 effects at most (" + lowLive + "); ");
			ctx.runOnClient(mc -> FxEngine.clear());

			// 6. off draws nothing, and a cast plays nothing
			FxSettings.level(FxSettings.Level.OFF);
			ctx.runOnClient(mc -> { for (String id : thirty) play(mc, id, ids, 4, 0.7); });
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); ServerLogic.get(p).abil.reserve = 1; com.myriadthunder.V6Logic.cast(p, 0, ids[1]); });
			ctx.waitTicks(10);
			int offLive = ctx.computeOnClient(mc -> FxEngine.live()), offQuads = ctx.computeOnClient(mc -> FxEngine.lastQuads);
			say("off: %d live, %d quads", offLive, offQuads);
			if (offLive != 0 || offQuads != 0) fails.add("off draws nothing; ");
			FxSettings.level(FxSettings.Level.FULL);

			// 7. far away is culled; behind the camera is culled
			ctx.runOnClient(mc -> {
				FxEffect e = new FxEffect();
				FxPos far = FxPos.at(mc.player.getX() + 400, Y + 1, mc.player.getZ());
				e.add(FxSprite.of("fire_impact").at(far).size(4).time(0, 3));
				e.centre = far; e.radius = 4;
				FxEngine.play(e);
			});
			ctx.waitTicks(5);
			int culled = ctx.computeOnClient(mc -> FxEngine.lastCulled), farQuads = ctx.computeOnClient(mc -> FxEngine.lastQuads);
			say("far: %d culled, %d quads", culled, farQuads);
			if (culled < 1 || farQuads != 0) fails.add("an effect 400 blocks away is culled; ");
			ctx.runOnClient(mc -> FxEngine.clear());

			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			if (!fails.isEmpty()) throw new AssertionError("[effects] " + fails);
			say("PASS");
		}
	}

	/** Plays an ability's effect as the player casting at the husk, as a message from the server would. */
	static boolean play(Minecraft mc, String id, int[] ids, double tau, double f) {
		Entity src = mc.level.getEntity(ids[0]), dst = mc.level.getEntity(ids[1]);
		if (src == null) src = mc.player;
		FxEffect e = AbilityFx.preview(id, src, dst, tau, f);
		if (e == null) return false;
		if (e.centre == null) e.centre = FxPos.at(dst != null ? dst.position() : src.position());
		if (e.priority < 2) e.priority = 2;
		FxEngine.play(e);
		return true;
	}
}
