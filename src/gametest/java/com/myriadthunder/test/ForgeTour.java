package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.FormationRules;
import com.myriadthunder.core.Forging;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Forge;
import com.myriadthunder.world.Formations;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.30 (MT_TEST=forge): the forge and Formations II. A reforge opens the forge screen; five perfect strikes and a
 * good quench make a Mystic Steel sword of purity 120 with two sockets, more damage and durability; a poor temper keeps
 * the better purity; a beast core sets in a socket; a gear piece left half made comes out at the floor. A thermal,
 * a tribulation and a sacrifice core wake with crystals; a zombie slain in a demonic sacrifice array gives qi, and
 * in an orthodox one regeneration.
 */
final class ForgeTour {
	private ForgeTour() {}

	static void say(String f, Object... a) { System.out.println("[forge] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 120;

	static double attack(ItemStack st) {
		double[] v = {0};
		var m = st.get(DataComponents.ATTRIBUTE_MODIFIERS);
		if (m != null) for (var e : m.modifiers()) if (e.attribute().equals(Attributes.ATTACK_DAMAGE)) v[0] += e.modifier().amount();
		return v[0];
	}

	/** A core with five Low crystals round it, placed as by the player. */
	static BlockPos core(ServerLevel lv, ServerPlayer p, Block b, int x) {
		BlockPos at = new BlockPos(x, Y, 6);
		lv.setBlock(at, b.defaultBlockState(), 3);
		for (int i = 0; i < 5; i++) lv.setBlock(at.offset(i - 2, 0, 2), Wares.CRYSTAL[1].defaultBlockState(), 3);
		Formations.placed(lv, at, lv.getBlockState(at), p);
		return at;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			double[] before = new double[2];
			String r1 = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -10; x <= 30; x++) for (int z = -10; z <= 20; z++) { lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState(), 2); for (int y = Y; y <= Y + 4; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				p.teleportTo(0.5, Y, 0.5);
				p.setGameMode(GameType.SURVIVAL);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, Data.Path.CULTIVATOR, "Tester");
				ItemStack sword = Wares.weapon(Data.WeaponKind.SWORD, 0);
				before[0] = attack(new ItemStack(Wares.WEAPON[Data.WeaponKind.SWORD.ordinal()][1]));
				before[1] = Data.WEAPON_DURABILITY[1];
				p.setItemInHand(InteractionHand.MAIN_HAND, sword);
				ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[1], 16));
				Forge.begin(p, "reforge", Wares.CRYSTAL_ITEM[1], Forging.REFORGE_CRYSTALS, null, false);
				return Forge.active(p) && p.getMainHandItem().isEmpty() ? "" : "a reforge takes the sword and starts a session; ";
			});
			if (!r1.isEmpty()) fails.add(r1);
			ctx.waitTicks(5);
			boolean screen = ctx.computeOnClient(mc -> mc.gui.screen() instanceof com.myriadthunder.client.ForgeScreen);
			say("the forge screen opened: %s", screen);
			if (!screen) fails.add("the forge screen opens; ");
			ctx.waitTicks(20);
			ctx.takeScreenshot("forge-screen");
			ctx.setScreen(() -> null);   // closing sends a cancel: the piece is made at once, at the floor
			ctx.waitTicks(5);
			// the screen's close sent a cancel: the piece was made at the floor; make another with perfect strikes
			String r2 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				if (Forge.active(p)) return "closing the screen ends the session; ";
				ItemStack made = ItemStack.EMPTY;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Wares.weaponOf(p.getInventory().getItem(i)) != null) made = p.getInventory().getItem(i);
				say("left at once: %s, purity %d", made.getHoverName().getString(), Forge.purity(made));
				if (Wares.weaponOf(made) == null || Wares.weaponOf(made).grade != 1 || Forge.purity(made) != Forging.FLOOR[1]) return "a session left at once still makes the piece at the floor; ";
				p.setItemInHand(InteractionHand.MAIN_HAND, made.copy());
				made.setCount(0);
				Forge.begin(p, "temper", Wares.CRYSTAL_ITEM[3], 0, null, false);
				return "";
			});
			if (!r2.isEmpty()) fails.add(r2);
			for (int i = 0; i < Forging.STRIKES; i++) { ctx.waitTicks(8); server.runOnServer(s -> Forge.act(ClientTests.player(s), "strike", 1)); }
			server.runOnServer(s -> Forge.act(ClientTests.player(s), "quench", 1));
			ctx.waitTicks(3);
			ctx.setScreen(() -> null);
			String r3 = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				StringBuilder f = new StringBuilder();
				ItemStack made = ItemStack.EMPTY;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Wares.weaponOf(p.getInventory().getItem(i)) != null) made = p.getInventory().getItem(i);
				int pur = Forge.purity(made);
				double atk = attack(made);
				int dur = made.getMaxDamage();
				say("perfect temper: purity %d, attack %.2f (base %.2f), durability %d (base %.0f)", pur, atk, before[0], dur, before[1]);
				if (pur != (int) Forging.TOP) f.append("perfect strikes and quench reach the top purity; ");
				if (Math.abs(atk - before[0] * Forging.TOP / 100) > 0.01) f.append("purity scales the damage; ");
				if (dur != Math.round(before[1] * Forging.TOP / 100)) f.append("purity scales the durability; ");
				// a beast core in a socket
				p.setItemInHand(InteractionHand.MAIN_HAND, made.copy());
				made.setCount(0);
				ServerLogic.give(p, ModContent.ingredient(Data.Ingredient.BEAST_CORE, 5, 1));
				Forge.socket(p, 5);
				ItemStack sock = p.getMainHandItem();
				ModContent.Forged fo = sock.get(ModContent.FORGED);
				say("socketed: cores %s, attack %.2f", fo == null ? "none" : fo.cores(), attack(sock));
				if (fo == null || fo.cores().size() != 1 || Math.abs(attack(sock) - atk - 5 * Forging.SOCKET_DAMAGE) > 0.01) f.append("a beast core in a socket adds damage; ");
				// Fable 66: a reforge keeps the name and the set cores and leaves nothing on the anvil
				sock.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Thunder Edge"));
				ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[3], Forging.REFORGE_CRYSTALS));
				Forge.begin(p, "reforge", Wares.CRYSTAL_ITEM[3], Forging.REFORGE_CRYSTALS, null, false);
				boolean kept = p.getAttached(Forge.ANVIL) != null;
				Forge.act(p, "cancel", 0);
				ItemStack up = ItemStack.EMPTY;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack it = p.getInventory().getItem(i); if (Wares.weaponOf(it) != null && Wares.weaponOf(it).grade == 2) up = it; }
				ModContent.Forged uf = up.get(ModContent.FORGED);
				say("reforged: %s, grade %d, cores %s, anvil kept %s then %s", up.getHoverName().getString(), up.isEmpty() ? -1 : Wares.weaponOf(up).grade, uf == null ? "none" : uf.cores(), kept, p.getAttached(Forge.ANVIL) != null);
				if (up.isEmpty() || !"Thunder Edge".equals(up.getHoverName().getString()) || uf == null || uf.cores().size() != 1) f.append("a reforge keeps the name and the cores; ");
				if (!kept || p.getAttached(Forge.ANVIL) != null) f.append("the piece on the anvil is kept with the player until made; ");
				up.setCount(0);
				// a reforge asked of a gear piece takes nothing
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(V6Wares.GEAR_ITEM.get("cold_iron_spirit_vest")));
				ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[1], Forging.REFORGE_CRYSTALS));
				int cr = p.getInventory().countItem(Wares.CRYSTAL_ITEM[1]);
				Forge.begin(p, "reforge", Wares.CRYSTAL_ITEM[1], Forging.REFORGE_CRYSTALS, null, false);
				say("reforge of a vest: active %s, crystals %d to %d, hand %s", Forge.active(p), cr, p.getInventory().countItem(Wares.CRYSTAL_ITEM[1]), p.getMainHandItem().getHoverName().getString());
				if (Forge.active(p) || p.getInventory().countItem(Wares.CRYSTAL_ITEM[1]) != cr || p.getMainHandItem().isEmpty()) f.append("a reforge of a gear piece takes nothing; ");
				p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				// a gear piece left half made
				ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[1], 1));
				ItemStack helm = new ItemStack(V6Wares.GEAR_ITEM.get("cold_iron_spirit_helm"));
				float full = helm.get(ModContent.QI).max();
				Forge.begin(p, "gear", Wares.CRYSTAL_ITEM[1], 1, helm, false);
				Forge.act(p, "cancel", 0);
				ItemStack got = ItemStack.EMPTY;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(helm.getItem())) got = p.getInventory().getItem(i);
				say("half-made helm: purity %d, qi max %.0f of %.0f", Forge.purity(got), got.isEmpty() ? 0 : got.get(ModContent.QI).max(), full);
				if (got.isEmpty() || Forge.purity(got) != Forging.FLOOR[0] || Math.abs(got.get(ModContent.QI).max() - full * Forging.FLOOR[0] / 100) > 0.5) f.append("a gear piece comes out at the floor with its qi scaled; ");
				// Formations II: three cores wake
				BlockPos th = core(lv, p, V6Wares.THERMAL_ARRAY, 0), tr = core(lv, p, V6Wares.TRIBULATION_ARRAY, 12), sa = core(lv, p, V6Wares.SACRIFICE_ARRAY, 24);
				double hot = Formations.near(lv, th.offset(0, 0, -3), "thermal"), trib = Formations.near(lv, tr.offset(0, 0, -3), "tribulation");
				say("thermal strength %.2f, tribulation strength %.2f (share %.0f%%)", hot, trib, 100 * FormationRules.tribShare(trib));
				if (hot <= 0) f.append("a thermal core with crystals wakes; ");
				if (trib <= 0) f.append("a tribulation core with crystals wakes; ");
				// sacrifice: demonic first
				WorldData d = WorldData.get(s);
				Formations.Array arr = null;
				for (Formations.Array a : d.arrays) if (a.pos == sa.asLong()) arr = a;
				if (arr == null) return f.append("the sacrifice core is recorded; ").toString();
				arr.demonic = true;
				Cultivator c = ServerLogic.get(p);
				c.sacDay = -1;
				double qi0 = c.qi;
				Zombie z = new Zombie(EntityTypes.ZOMBIE, lv);
				z.snapTo(sa.getX() + 0.5, Y, sa.getZ() - 3.5, 0, 0);
				lv.addFreshEntity(z);
				z.hurtServer(lv, lv.damageSources().playerAttack(p), 1000);
				say("demonic: zombie dead %s, qi %.1f to %.1f, drawn today %.2f, meditating rate %.3f, way %s", !z.isAlive(), qi0, c.qi, c.sacDrawn, Rules.qiRate(c, Rules.derive(c), true, true), arr.demonic);
				if (c.qi <= qi0) f.append("a creature slain in a demonic array gives qi; ");
				arr.demonic = false;
				Zombie z2 = new Zombie(EntityTypes.ZOMBIE, lv);
				z2.snapTo(sa.getX() + 0.5, Y, sa.getZ() - 3.5, 0, 0);
				lv.addFreshEntity(z2);
				z2.hurtServer(lv, lv.damageSources().playerAttack(p), 1000);
				say("orthodox: regeneration %s", p.hasEffect(MobEffects.REGENERATION));
				if (!p.hasEffect(MobEffects.REGENERATION)) f.append("a creature slain in an orthodox array gives regeneration; ");
				return f.toString();
			});
			if (!r3.isEmpty()) fails.add(r3);
			if (!fails.isEmpty()) throw new AssertionError("[forge] " + fails);
			say("PASS");
		}
	}
}
