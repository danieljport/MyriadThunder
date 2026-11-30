package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.SpiritGear;
import com.myriadthunder.SpiritStorage;
import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Gear;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.32 (MT_TEST=storage): spiritual storage. A worn spatial ring opens 54 places; shift-clicking moves a stack in and
 * leaves none behind; a pouch or ring cannot be stored; what is stored stays with the player when the menu closes; a
 * smaller pouch closes places but what they hold can still be taken out; a martial body carries 9 places of its own; a
 * sumeru ring and a martial body make three pages.
 */
final class StorageTour {
	private StorageTour() {}

	static void say(String f, Object... a) { System.out.println("[storage] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void wear(ServerPlayer p, String id) {
		List<ItemStack> g = SpiritGear.worn(p);
		g.set(Gear.STORAGE, id == null ? ItemStack.EMPTY : new ItemStack(V6Wares.STORAGE_ITEM.get(id)));
		p.setAttached(SpiritGear.GEAR, g);
	}

	static int count(List<ItemStack> l, net.minecraft.world.item.Item it) { int n = 0; for (ItemStack s : l) if (s.is(it)) n += s.getCount(); return n; }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			String r1 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setGameMode(GameType.SURVIVAL);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, Data.Path.CULTIVATOR, "Tester");
				StringBuilder f = new StringBuilder();
				p.getInventory().clearContent();
				wear(p, "spatial_ring");
				p.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 64));
				p.getInventory().setItem(10, new ItemStack(V6Wares.STORAGE_ITEM.get("qiankun_pouch")));
				p.getInventory().setItem(11, new ItemStack(Items.DIAMOND, 5));
				SpiritStorage.open(p, 0);
				if (!(p.containerMenu instanceof SpiritStorage.Menu m)) return "a worn ring opens the storage; ";
				say("places %d, pages %d", m.data.get(1), m.pages());
				if (m.data.get(1) != 54 || m.pages() != 1) f.append("a spatial ring opens 54 places on one page; ");
				// inventory slot 9 is menu slot 54 (the first of the three rows)
				m.clicked(Gear.PAGE, 0, ContainerInput.QUICK_MOVE, p);
				m.clicked(Gear.PAGE + 1, 0, ContainerInput.QUICK_MOVE, p);
				m.clicked(Gear.PAGE + 2, 0, ContainerInput.QUICK_MOVE, p);
				boolean pouchStays = p.getInventory().getItem(10).is(V6Wares.STORAGE_ITEM.get("qiankun_pouch"));
				p.closeContainer();
				List<ItemStack> st = SpiritStorage.stored(p);
				int inInv = p.getInventory().countItem(Items.COBBLESTONE), inStore = count(st, Items.COBBLESTONE);
				say("cobble: inventory %d, stored %d; diamonds stored %d; pouch stays in the bag %s", inInv, inStore, count(st, Items.DIAMOND), pouchStays);
				if (inInv != 0 || inStore != 64 || count(st, Items.DIAMOND) != 5) f.append("shift-click moves a stack in whole, none left behind; ");
				if (!pouchStays || count(st, V6Wares.STORAGE_ITEM.get("qiankun_pouch")) != 0) f.append("a pouch cannot be stored; ");
				// a smaller pouch: places past 27 close, and what they hold comes out
				List<ItemStack> l = SpiritStorage.stored(p);
				l.set(40, new ItemStack(Items.EMERALD, 7));
				p.setAttached(SpiritStorage.STORE, l);
				wear(p, "qiankun_pouch");
				SpiritStorage.open(p, 0);
				SpiritStorage.Menu m2 = (SpiritStorage.Menu) p.containerMenu;
				boolean shut = !m2.slots.get(40).mayPlace(new ItemStack(Items.DIRT)), open = m2.slots.get(20).mayPlace(new ItemStack(Items.DIRT));
				m2.clicked(40, 0, ContainerInput.QUICK_MOVE, p);
				p.closeContainer();
				say("pouch: places %d, place 40 closed %s, place 20 open %s, emeralds taken out %d, left stored %d", m2.data.get(1), shut, open, p.getInventory().countItem(Items.EMERALD), count(SpiritStorage.stored(p), Items.EMERALD));
				if (m2.data.get(1) != 27 || !shut || !open) f.append("a pouch opens 27 places and closes the rest; ");
				if (p.getInventory().countItem(Items.EMERALD) != 7 || count(SpiritStorage.stored(p), Items.EMERALD) != 0) f.append("what a closed place holds can be taken out; ");
				// a martial body without a pouch: 9 places
				wear(p, null);
				String was = c.path;
				c.path = Data.Path.MARTIAL.name();
				int martial = SpiritStorage.places(p, 0);
				// a sumeru ring and a martial body: 117 places on three pages
				wear(p, "sumeru_ring");
				SpiritStorage.open(p, 0);
				SpiritStorage.Menu m3 = (SpiritStorage.Menu) p.containerMenu;
				m3.clickMenuButton(p, 1);
				m3.clickMenuButton(p, 1);
				boolean third = m3.data.get(0) == 2 && m3.slots.get(8).isActive() && !m3.slots.get(9).isActive();
				m3.clickMenuButton(p, 0);
				m3.clickMenuButton(p, 0);
				say("martial alone %d places; sumeru and martial %d places, %d pages, third page has 9 places %s", martial, m3.data.get(1), m3.pages(), third);
				if (martial != Gear.MARTIAL_PLACES) f.append("a martial body carries 9 places; ");
				if (m3.data.get(1) != 117 || m3.pages() != 3 || !third) f.append("a sumeru ring and a martial body make 117 places on three pages; ");
				c.path = was;
				return f.toString();
			});
			if (!r1.isEmpty()) fails.add(r1);
			ctx.waitTicks(10);
			boolean screen = ctx.computeOnClient(mc -> mc.gui.screen() instanceof com.myriadthunder.client.StorageScreen);
			say("the storage screen opened: %s", screen);
			if (!screen) fails.add("the storage screen opens; ");
			ctx.takeScreenshot("storage-page");
			ctx.setScreen(() -> null);
			if (!fails.isEmpty()) throw new AssertionError("[storage] " + fails);
			say("PASS");
		}
	}
}
