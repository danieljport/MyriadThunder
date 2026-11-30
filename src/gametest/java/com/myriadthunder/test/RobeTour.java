package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.SpiritGear;
import com.myriadthunder.core.Gear;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.31 (MT_TEST=robe): the full-length robe and the look slot. A robe worn in the chest slot is drawn by the mod's
 * armour renderer (upper robe and skirt); a robe of another sect in the look slot changes the look everyone sees
 * (synced to the client) and the look goes when the slot is emptied. Screenshots from the front, before and after.
 */
final class RobeTour {
	private RobeTour() {}

	static void say(String f, Object... a) { System.out.println("[robe] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 120;

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			server.runOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) { lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2); for (int y = Y; y <= Y + 4; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				p.teleportTo(0.5, Y, 0.5);
				p.setYRot(0); p.setXRot(0);
				p.setItemSlot(EquipmentSlot.CHEST, ModContent.robe("thunder", 2));
			});
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			ctx.waitTicks(20);
			ctx.takeScreenshot("robe-worn");
			String key = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				List<ItemStack> g = SpiritGear.worn(p);
				g.set(Gear.LOOK, ModContent.robe("frost", 1));
				p.setAttached(SpiritGear.GEAR, g);
				SpiritGear.refreshLook(p);
				return p.getAttached(SpiritGear.LOOK);
			});
			ctx.waitTicks(10);
			String seen = ctx.computeOnClient(mc -> mc.player.getAttached(SpiritGear.LOOK));
			say("look set on the server %s, seen on the client %s", key, seen);
			if (!"frost_1".equals(key) || !"frost_1".equals(seen)) fails.add("the look slot's robe is the look, synced to the client; ");
			ctx.takeScreenshot("robe-look");
			String gone = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				List<ItemStack> g = SpiritGear.worn(p);
				g.set(Gear.LOOK, ItemStack.EMPTY);
				p.setAttached(SpiritGear.GEAR, g);
				SpiritGear.refreshLook(p);
				return p.getAttached(SpiritGear.LOOK);
			});
			if (gone != null) fails.add("an empty look slot shows the worn robe again; ");
			ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			if (!fails.isEmpty()) throw new AssertionError("[robe] " + fails);
			say("PASS");
		}
	}
}
