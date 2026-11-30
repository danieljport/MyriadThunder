package com.myriadthunder.test;

import com.myriadthunder.Motion;
import com.myriadthunder.client.motion.MotionClient;
import com.myriadthunder.client.motion.PoseBook;
import com.myriadthunder.core.Abilities;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 2.5.1.14 and 2.5.1.15 (MT_TEST=motion): attack movement and pill effects.
 * <ol>
 * <li>Every pose of poses.json, held at its wind-up and at its hit, on two bodies (one side on with a sword, one facing the
 * camera, unarmed): screenshots motion-&lt;pose&gt;-a and -b. Every ability resolves to a pose.</li>
 * <li>The server's message reaches the client: a cast, a talisman and a pill announced on the server start a move there.</li>
 * <li>A melee swing by an NPC with a sword poses it (no message: vanilla's swing).</li>
 * <li>Pill effects: every kind at its grade, screenshots; ten pills in one second stay under the cap.</li>
 * <li>First person: the arm is vanilla while a pose plays (screenshot motion-first-person).</li>
 * </ol>
 */
final class MotionTour {
	private MotionTour() {}

	static void say(String f, Object... a) { System.out.println("[motion] " + String.format(Locale.ROOT, f, a)); }

	static final int Y = 120;

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			int[] ids = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -8; x <= 10; x++) for (int z = -8; z <= 8; z++) { lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2); for (int y = Y; y <= Y + 5; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				p.teleportTo(0.5, Y, 0.5);
				p.setYRot(-90); p.setXRot(8);
				Npc side = npc(lv, "sword_disciple_m_1", 4.0, -0.9, 0f);
				side.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
				Npc front = npc(lv, "ironmountain_disciple_m_1", 4.0, 1.1, 90f);
				return new int[]{side.getId(), front.getId(), p.getId()};
			});
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(40);
			ctx.runOnClient(mc -> { mc.player.setYRot(-90f); mc.player.setXRot(8f); mc.player.setYHeadRot(-90f); mc.player.yRotO = -90f; mc.player.xRotO = 8f; });
			ctx.waitTicks(5);
			String seen = ctx.computeOnClient(mc -> (mc.level.getEntity(ids[0]) != null) + "/" + (mc.level.getEntity(ids[1]) != null));
			say("the two bodies on the client: %s", seen);
			if (!"true/true".equals(seen)) fails.add("the posing bodies are not on the client; ");

			// 1. every pose at two times
			List<String> poses = ctx.computeOnClient(mc -> PoseBook.get().ids());
			say("poses.json: %d poses", poses.size());
			if (poses.size() < 38) fails.add("poses.json has " + poses.size() + " poses; ");
			int unmapped = ctx.computeOnClient(mc -> {
				int n = 0;
				for (String a : Abilities.ALL.keySet()) if (PoseBook.get().forKey("ability:" + a) == null) { n++; say("ability with no pose: %s", a); }
				return n;
			});
			if (unmapped > 0) fails.add(unmapped + " abilities have no pose; ");
			MotionClient.holdA = ids[0]; MotionClient.holdB = ids[1];
			for (String id : poses) {
				for (int k = 0; k < 2; k++) {
					MotionClient.holdPose = id;
					MotionClient.holdT = k == 0 ? 0.18f : 0.45f;
					ctx.waitTicks(2);
					ctx.takeScreenshot("motion-" + id + (k == 0 ? "-a" : "-b"));
				}
			}
			MotionClient.holdPose = null;

			// 2. the server's message
			for (String key : new String[]{"ability:palm", "ability:abil_boulder_fist", "talisman", "flying_sword", "point_strike", "pill:qi:2"}) {
				server.runOnServer(s -> Motion.send(s.overworld().getEntity(ids[0]), key, 1));
				ctx.waitTicks(2);
				int active = ctx.computeOnClient(mc -> PoseBook.counts()[0]);
				say("server move %s: %d moves playing on the client", key, active);
				if (active < 1) fails.add("the client never started " + key + "; ");
				ctx.waitTicks(30);
			}

			// 3. a melee swing poses the swinging body
			server.runOnServer(s -> ((Npc) s.overworld().getEntity(ids[0])).swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true));
			for (int i = 1; i <= 4; i++) { ctx.waitTicks(1); ctx.takeScreenshot("motion-swing-sword-" + i); }
			int swung = ctx.computeOnClient(mc -> PoseBook.counts()[2]);
			say("bodies posed by a melee swing: %d", swung);
			if (swung < 1) fails.add("a sword swing was not posed; ");
			// a zombie with a sword keeps vanilla's swing (its own model poses its arms after ours)
			int zid = server.computeOnServer(s -> {
				net.minecraft.world.entity.monster.zombie.Zombie z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(s.overworld(), EntitySpawnReason.COMMAND);
				z.setNoAi(true); z.snapTo(6.0, Y, 3.0, 90f, 0); z.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
				s.overworld().addFreshEntity(z);
				return z.getId();
			});
			ctx.waitTicks(10);
			server.runOnServer(s -> ((net.minecraft.world.entity.LivingEntity) s.overworld().getEntity(zid)).swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true));
			ctx.waitTicks(3);
			boolean zPosed = ctx.computeOnClient(mc -> MotionClient.swung(zid));
			say("a zombie's sword swing posed: %s", zPosed);
			if (zPosed) fails.add("a zombie's swing was posed; ");
			server.runOnServer(s -> s.overworld().getEntity(zid).discard());
			ctx.waitTicks(10);

			// 4. pill effects, every kind
			String[] kinds = {"breakthrough", "qi", "enlightenment", "ward", "essence", "longevity", "harmony", "attribute", "martial", "blood_essence", "tempering", "bloodline"};
			for (int i = 0; i < kinds.length; i++) {
				String kind = kinds[i];
				int grade = 1 + i % 4;
				server.runOnServer(s -> Motion.pill(s.overworld().getEntity(ids[1]), kind, grade));
				ctx.waitTicks(9);
				ctx.takeScreenshot("motion-pill-" + kind + "-g" + grade);
				ctx.waitTicks(20);
			}
			for (int g = 1; g <= 4; g++) {
				int grade = g;
				server.runOnServer(s -> Motion.pill(s.overworld().getEntity(ids[1]), "qi", grade));
				ctx.waitTicks(9);
				ctx.takeScreenshot("motion-pill-qi-grade" + grade);
				ctx.waitTicks(20);
			}
			for (int i = 0; i < 10; i++) {
				server.runOnServer(s -> { Motion.pill(s.overworld().getEntity(ids[0]), "blood_essence", 4); Motion.pill(s.overworld().getEntity(ids[1]), "breakthrough", 4); });
				ctx.waitTicks(2);
			}
			// one pill effect per body at a time (same owner and key replaces), and the engine's own cap holds
			String burst = ctx.computeOnClient(mc -> com.myriadthunder.client.effects.FxEngine.live() + "/" + com.myriadthunder.client.effects.FxSettings.maxEffects()
				+ "/" + (com.myriadthunder.client.effects.FxEngine.find(ids[0], "pill") != null) + "/" + (com.myriadthunder.client.effects.FxEngine.find(ids[1], "pill") != null)
				+ "/" + String.format(Locale.ROOT, "%.2f", com.myriadthunder.client.effects.FxEngine.frameMs()));
			say("ten pills on each of two bodies in a second: live/cap/body A/body B/frame ms %s", burst);
			String[] b = burst.split("/");
			if (Integer.parseInt(b[0]) > Integer.parseInt(b[1])) fails.add("effects above the cap; ");
			if (!"true".equals(b[2]) || !"true".equals(b[3])) fails.add("a burst pill effect is missing; ");
			ctx.takeScreenshot("motion-pill-burst");
			ctx.waitTicks(40);

			// the effects setting OFF hides pill effects (poses still play: they are movement, not effects)
			ctx.runOnClient(mc -> { com.myriadthunder.client.effects.FxEngine.clear(); com.myriadthunder.client.effects.FxSettings.level(com.myriadthunder.client.effects.FxSettings.Level.OFF); });
			server.runOnServer(s -> Motion.pill(s.overworld().getEntity(ids[1]), "qi", 4));
			ctx.waitTicks(4);
			String offSeen = ctx.computeOnClient(mc -> (com.myriadthunder.client.effects.FxEngine.find(ids[1], "pill") != null) + "/" + MotionClient.playing(ids[1]));
			say("effects OFF: pill effect shown/pose playing %s", offSeen);
			if (!offSeen.startsWith("false")) fails.add("a pill effect showed with effects OFF; ");
			ctx.takeScreenshot("motion-pill-effects-off");
			ctx.runOnClient(mc -> com.myriadthunder.client.effects.FxSettings.level(com.myriadthunder.client.effects.FxSettings.Level.FULL));
			ctx.waitTicks(20);

			// 5. first person: the player's own pose plays, the arm on screen stays vanilla
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.gui.hud.toggle(); });
			server.runOnServer(s -> ClientTests.player(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD)));
			ctx.waitTicks(40);
			ctx.takeScreenshot("motion-first-person-idle");
			server.runOnServer(s -> Motion.send(ClientTests.player(s), "ability:abil_heaven_splitting_sword", 1));
			ctx.waitTicks(8);
			ctx.takeScreenshot("motion-first-person-cast");
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.gui.hud.toggle(); mc.player.setYRot(90f); mc.player.yRotO = 90f; mc.player.setYHeadRot(90f); mc.player.setXRot(15f); });
			server.runOnServer(s -> Motion.send(ClientTests.player(s), "ability:abil_heaven_splitting_sword", 1));
			ctx.waitTicks(10);
			ctx.takeScreenshot("motion-third-person-player");
			ctx.runOnClient(mc -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.gui.hud.toggle(); });
			if (!fails.isEmpty()) throw new AssertionError("[motion] " + fails);
			say("PASS");
		}
	}

	static Npc npc(ServerLevel lv, String skin, double x, double z, float yaw) {
		Npc b = Creatures.NPC.create(lv, EntitySpawnReason.COMMAND);
		b.setNoAi(true); b.temp = true;
		b.setSkin(skin);
		b.snapTo(x, Y, z, yaw, 0); b.setYBodyRot(yaw); b.setYHeadRot(yaw);
		lv.addFreshEntity(b);
		return b;
	}
}
