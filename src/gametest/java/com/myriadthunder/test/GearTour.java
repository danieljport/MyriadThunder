package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.SpiritGear;
import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Gear;
import com.myriadthunder.core.LightStreak;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Streak;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.29 (MT_TEST=gear): spiritual gear and Light Streak. Worn pieces give their bonus while they hold qi (health from a
 * belt clasp, a faster reserve from rings), armour turns part of a blow and spends qi, a piece with no qi gives nothing,
 * the charging slot fills while meditating, a robe is issued with qi, the page opens as a menu, and a streak from
 * Nascent Soul carries the player to a place two hundred blocks away and sets them down, faster than flight.
 */
final class GearTour {
	private GearTour() {}

	static void say(String f, Object... a) { System.out.println("[gear] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 120;

	static ItemStack item(String id) { return new ItemStack(V6Wares.GEAR_ITEM.get(id)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			String r1 = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				p.setGameMode(GameType.SURVIVAL);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, Data.Path.CULTIVATOR, "Tester");
				StringBuilder f = new StringBuilder();
				// the items carry their kind and a full store
				ItemStack helm = item("spirit_steel_spirit_helm"), vest = item("spirit_steel_spirit_vest"), ring = item("spirit_steel_ring"), belt = item("spirit_steel_belt_clasp");
				if (!"head".equals(SpiritGear.kind(helm)) || !"belt".equals(SpiritGear.kind(belt))) f.append("gear items carry their slot kind; ");
				if (SpiritGear.qi(helm) == null || SpiritGear.qi(helm).current() <= 0) f.append("gear is made full of qi; ");
				// worn: the bonus
				List<ItemStack> g = new ArrayList<>();
				for (int i = 0; i < Gear.N; i++) g.add(ItemStack.EMPTY);
				g.set(0, helm); g.set(1, vest); g.set(4, ring); g.set(7, belt);
				p.setAttached(SpiritGear.GEAR, g);
				SpiritGear.second(p, c, false);
				double extra = p.getAttribute(Attributes.MAX_HEALTH).getValue() - p.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
				say("worn: reserve x%.2f faster, health modifier present %s", c.gearRegen, p.getAttribute(Attributes.MAX_HEALTH).getModifier(SpiritGear.HEALTH) != null);
				if (Math.abs(c.gearRegen - Gear.RING[3]) > 1e-9) f.append("a spirit steel ring quickens the reserve by its share; ");
				if (p.getAttribute(Attributes.MAX_HEALTH).getModifier(SpiritGear.HEALTH) == null) f.append("a belt clasp adds health; ");
				// a blow: armour turns part of it and spends qi
				float before = SpiritGear.qi(SpiritGear.worn(p).get(0)).current();
				float hit = SpiritGear.turn(p, 10);
				float after = SpiritGear.qi(SpiritGear.worn(p).get(0)).current();
				say("a blow of 10 lands as %.2f; the helm's qi %.0f to %.0f", hit, before, after);
				if (hit >= 10 || hit < 10 * (1 - 2 * Gear.ARMOUR[3]) - 0.01) f.append("two spirit steel pieces turn their share of a blow; ");
				if (after != before - (float) Gear.HIT_QI) f.append("turning a blow spends the piece's qi; ");
				// empty: nothing
				List<ItemStack> e = SpiritGear.worn(p);
				for (int i : new int[]{0, 1}) e.get(i).set(ModContent.QI, new ModContent.Qi(0, SpiritGear.qi(e.get(i)).max()));
				p.setAttached(SpiritGear.GEAR, e);
				if (SpiritGear.turn(p, 10) != 10) f.append("armour with no qi turns nothing; ");
				// charging: meditating fills the charging slot fast, worn pieces slowly
				e = SpiritGear.worn(p);
				ItemStack spare = item("cold_iron_ring");
				spare.set(ModContent.QI, new ModContent.Qi(0, SpiritGear.qi(spare).max()));
				e.set(Gear.CHARGE, spare);
				p.setAttached(SpiritGear.GEAR, e);
				c.abil.reserve = 1;
				for (int i = 0; i < 10; i++) SpiritGear.second(p, c, true);
				float charged = SpiritGear.qi(SpiritGear.worn(p).get(Gear.CHARGE)).current(), worn = SpiritGear.qi(SpiritGear.worn(p).get(0)).current();
				say("ten seconds of meditation: charging slot %.2f, worn helm %.2f, reserve %.2f", charged, worn, c.abil.reserve);
				if (charged <= 0 || worn <= 0 || charged / SpiritGear.qi(spare).max() <= worn / SpiritGear.qi(helm).max()) f.append("meditating charges the charging slot faster than worn pieces; ");
				if (c.abil.reserve >= 1) f.append("charging costs the reserve; ");
				// a robe is issued with qi by its cloth
				ItemStack robe = ModContent.robe("thunder", 2);
				if (SpiritGear.qi(robe) == null || SpiritGear.qi(robe).max() != ModContent.robeQi(2)) f.append("a jade silk robe is issued holding its qi; ");
				p.setItemSlot(EquipmentSlot.CHEST, robe);
				// the page
				SpiritGear.open(p);
				if (!(p.containerMenu instanceof SpiritGear.Menu)) f.append("the equipment page opens as a menu; ");
				return f.toString();
			});
			if (!r1.isEmpty()) fails.add(r1);
			ctx.waitTicks(10);
			boolean screen = ctx.computeOnClient(mc -> mc.gui.screen() instanceof com.myriadthunder.client.GearScreen);
			say("the client shows the equipment page: %s", screen);
			if (!screen) fails.add("the client shows the equipment page; ");
			ctx.takeScreenshot("gear-page");
			ctx.setScreen(() -> null);
			ctx.setScreen(() -> new com.myriadthunder.client.CultivationScreen(com.myriadthunder.client.CultivationScreen.Tab.GEAR));
			ctx.waitTicks(5);
			ctx.takeScreenshot("gear-tab");
			ctx.setScreen(() -> null);

			// Light Streak: from Nascent Soul, 200 blocks east over flat land
			String r2 = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				for (int x = -8; x <= 216; x++) for (int z = -4; z <= 4; z++) lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState(), 2);
				p.teleportTo(0.5, Y, 0.5);
				c.r = 3; c.j = 0;
				Streak.start(p, 200, 0);
				if (Streak.active(p)) return "a streak waits for Nascent Soul; ";
				c.r = 4; c.j = 0; c.qi = 1e9;
				Streak.start(p, 200, 0);
				return Streak.active(p) ? "" : "a streak starts at Nascent Soul; ";
			});
			if (!r2.isEmpty()) fails.add(r2);
			long start = System.nanoTime();
			int ticks = 0;
			for (; ticks < 400; ticks += 5) {
				ctx.waitTicks(5);
				if (ticks == 40) ctx.takeScreenshot("gear-streak");
				if (!server.computeOnServer(s -> Streak.active(ClientTests.player(s)))) break;
			}
			int t = ticks + 5;
			String r3 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				double tau = Rules.derive(ServerLogic.get(p)).tau;
				double dist = Math.hypot(p.getX() - 200.5, p.getZ() - 0.5);
				say("streak ended after about %d ticks at %.1f, %.1f, %.1f (%.1f from the place); full speed %.1f blocks a second, flight %.1f; gravity %s",
					t, p.getX(), p.getY(), p.getZ(), dist, LightStreak.speed(tau), LightStreak.flightBps(tau), !p.isNoGravity());
				StringBuilder f = new StringBuilder();
				if (Streak.active(p)) f.append("the streak arrives within twenty seconds; ");
				if (dist > 2 || Math.abs(p.getY() - Y) > 2) f.append("the streak sets the player down at the place; ");
				if (p.isNoGravity()) f.append("gravity returns at the end; ");
				// slower than this would be no faster than flight
				if (t / 20.0 > 200 / LightStreak.flightBps(tau) + 3) f.append("the streak beats flight; ");
				return f.toString();
			});
			if (!r3.isEmpty()) fails.add(r3);
			say("wall time %.1f s", (System.nanoTime() - start) / 1e9);
			if (!fails.isEmpty()) throw new AssertionError("[gear] " + fails);
			say("PASS");
		}
	}
}
