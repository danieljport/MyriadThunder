package com.myriadthunder;

import com.myriadthunder.core.Data;
import com.myriadthunder.core.Gear;
import com.myriadthunder.core.Lang;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.32 (plan 3C): spiritual storage. What is stored is kept in a player attachment (bound to the cultivator, not to the
 * pouch or ring, so the inner world of 2.5.2.4 can take it over); the storage item worn in the equipment page's storage
 * slot opens places (27, 54 or 108) and a martial body carries 9 of its own (core/Gear). The menu shows 54 places a page.
 * Places beyond those open (after changing to a smaller item) keep what they hold: it can be taken out, not added to.
 * No storage item may be stored (no nesting). Only this menu writes the attachment, and only while it is open.
 */
public final class SpiritStorage {
	private SpiritStorage() {}

	/** What is stored: MAX_PLACES stacks. Kept on death (bound to the soul, †). */
	public static final AttachmentType<List<ItemStack>> STORE = AttachmentRegistry.create(MyriadThunder.id("storage"), b -> b
		.persistent(ItemStack.OPTIONAL_CODEC.listOf())
		.copyOnDeath()
		.initializer(SpiritStorage::empty));

	static List<ItemStack> empty() { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < Gear.MAX_PLACES; i++) l.add(ItemStack.EMPTY); return l; }

	public static final MenuType<Menu> MENU = Registry.register(BuiltInRegistries.MENU, MyriadThunder.id("storage"),
		new MenuType<>(Menu::new, FeatureFlags.VANILLA_SET));

	public static void init() {}

	/** A pouch or ring: worn in the storage slot; right-click opens the storage (at the larger of it and the worn one). */
	public static final class StorageItem extends Item {
		public StorageItem(Item.Properties p) { super(p); }
		@Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (player instanceof ServerPlayer sp) open(sp, placesOf(player.getItemInHand(hand)));
			return InteractionResult.SUCCESS;
		}
	}

	public static boolean isStorage(ItemStack st) { return !st.isEmpty() && "storage".equals(st.get(ModContent.GEAR)); }

	/** Places a storage item opens, or 0. */
	public static int placesOf(ItemStack st) {
		if (!isStorage(st)) return 0;
		Integer n = Gear.STORAGE_ITEMS.get(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath());
		return n == null ? 0 : n;
	}

	/** The open places now: the worn storage item's and the martial body's. */
	public static int places(ServerPlayer p, int held) {
		ItemStack worn = SpiritGear.worn(p).get(Gear.STORAGE);
		boolean martial = ServerLogic.get(p).path() == Data.Path.MARTIAL;
		return Gear.places(Math.max(held, placesOf(worn)), martial);
	}

	/** The stored things: a fresh list of copies. */
	public static List<ItemStack> stored(Player p) {
		List<ItemStack> g = p.getAttached(STORE), l = empty();
		if (g != null) for (int i = 0; i < Math.min(g.size(), Gear.MAX_PLACES); i++) l.set(i, g.get(i).copy());
		return l;
	}

	/** Whether anything is stored in a closed place. */
	static boolean over(List<ItemStack> l, int places) {
		for (int i = places; i < l.size(); i++) if (!l.get(i).isEmpty()) return true;
		return false;
	}

	public static void open(ServerPlayer p, int held) {
		int n = places(p, held);
		List<ItemStack> l = stored(p);
		if (n == 0 && !over(l, 0)) { ServerLogic.say(p, Lang.k(Lang.NS + "storage.none")); return; }
		if (over(l, n)) p.sendOverlayMessage(V6Logic.of(Lang.k(Lang.NS + "storage.over")));
		p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Menu(id, inv, new Backed((ServerPlayer) pl), n),
			Component.translatable(Lang.NS + "storage.title")));
	}

	/** The whole store, written back to the attachment at every change. */
	static final class Backed extends SimpleContainer {
		final ServerPlayer p;
		Backed(ServerPlayer p) {
			super(Gear.MAX_PLACES);
			this.p = p;
			List<ItemStack> l = stored(p);
			for (int i = 0; i < Gear.MAX_PLACES; i++) super.setItem(i, l.get(i));
		}
		@Override public void setChanged() {
			super.setChanged();
			List<ItemStack> l = new ArrayList<>(Gear.MAX_PLACES);
			for (int i = 0; i < Gear.MAX_PLACES; i++) l.add(getItem(i).copy());
			p.setAttached(STORE, l);
		}
		@Override public boolean stillValid(Player pl) { return pl == p && p.isAlive(); }
	}

	/** One page of the store: PAGE places from the page's start. */
	static final class View implements Container {
		final Container all;
		final ContainerData data;
		View(Container all, ContainerData data) { this.all = all; this.data = data; }
		int at(int i) { return data.get(0) * Gear.PAGE + i; }
		boolean in(int i) { return at(i) < all.getContainerSize(); }
		@Override public int getContainerSize() { return Gear.PAGE; }
		@Override public boolean isEmpty() { for (int i = 0; i < Gear.PAGE; i++) if (!getItem(i).isEmpty()) return false; return true; }
		@Override public ItemStack getItem(int i) { return in(i) ? all.getItem(at(i)) : ItemStack.EMPTY; }
		@Override public ItemStack removeItem(int i, int n) { return in(i) ? all.removeItem(at(i), n) : ItemStack.EMPTY; }
		@Override public ItemStack removeItemNoUpdate(int i) { return in(i) ? all.removeItemNoUpdate(at(i)) : ItemStack.EMPTY; }
		@Override public void setItem(int i, ItemStack st) { if (in(i)) all.setItem(at(i), st); }
		@Override public void setChanged() { all.setChanged(); }
		@Override public boolean stillValid(Player p) { return all.stillValid(p); }
		@Override public void clearContent() {}
	}

	/** The menu: a page of 54 places, then the player's inventory and hotbar. Data: 0 the page, 1 the open places, 2 the pages. */
	public static final class Menu extends AbstractContainerMenu {
		public static final int TOP = 18, INV = TOP + 6 * 18 + 14;
		public final ContainerData data;

		/** The client side: a page mirrored from the server. */
		public Menu(int id, Inventory inv) { this(id, inv, new SimpleContainer(Gear.PAGE), new SimpleContainerData(3), true); }

		Menu(int id, Inventory inv, Backed all, int places) {
			this(id, inv, null, new SimpleContainerData(3), false);
			bind(all);
			data.set(1, places);
			// every page up to the last that holds anything stays reachable, open or not
			data.set(2, Gear.pages(Math.max(places, highest() + 1)));
		}

		private Container page;

		private Menu(int id, Inventory inv, Container page, ContainerData data, boolean client) {
			super(MENU, id);
			this.data = data;
			this.page = page;
			addDataSlots(data);
			for (int r = 0; r < 6; r++) for (int c = 0; c < 9; c++) {
				int k = c + r * 9;
				addSlot(new Slot(new Proxy(this), k, 8 + c * 18, TOP + r * 18) {
					@Override public boolean mayPlace(ItemStack st) { return open(k) && !isStorage(st); }
					@Override public boolean isActive() { return Menu.this.data.get(0) * Gear.PAGE + k < Gear.MAX_PLACES; }
				});
			}
			for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, INV + r * 18));
			for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, INV + 58));
		}

		private void bind(Backed all) { this.page = new View(all, data); }

		/** Whether place k of the page shown is open. */
		public boolean open(int k) { return data.get(0) * Gear.PAGE + k < data.get(1); }

		public int pages() { return Math.max(1, data.get(2)); }

		/** The last place holding anything (the server's view only), or -1. */
		int highest() {
			if (page instanceof View v) { for (int i = Gear.MAX_PLACES - 1; i >= 0; i--) if (!v.all.getItem(i).isEmpty()) return i; }
			return -1;
		}

		@Override public boolean clickMenuButton(Player p, int id) {
			int pg = data.get(0), last = pages() - 1;
			if (id == 0 && pg > 0) data.set(0, pg - 1);
			else if (id == 1 && pg < last) data.set(0, pg + 1);
			else return false;
			broadcastChanges();
			return true;
		}

		@Override public boolean stillValid(Player p) { return page.stillValid(p); }

		@Override
		public ItemStack quickMoveStack(Player p, int index) {
			Slot s = slots.get(index);
			if (!s.hasItem()) return ItemStack.EMPTY;
			ItemStack st = s.getItem(), was = st.copy();
			if (index < Gear.PAGE) {
				if (!moveItemStackTo(st, Gear.PAGE, slots.size(), true)) return ItemStack.EMPTY;
			} else {
				if (isStorage(st)) return ItemStack.EMPTY;
				// first onto like stacks in open places, then into empty open places of this page
				for (int i = 0; i < Gear.PAGE && !st.isEmpty(); i++) {
					Slot g = slots.get(i);
					if (!open(i) || !g.hasItem() || !ItemStack.isSameItemSameComponents(g.getItem(), st)) continue;
					ItemStack in = g.getItem();
					int room = Math.min(g.getMaxStackSize(in), in.getMaxStackSize()) - in.getCount();
					if (room <= 0) continue;
					int n = Math.min(room, st.getCount());
					in.grow(n); st.shrink(n); g.setChanged();
				}
				for (int i = 0; i < Gear.PAGE && !st.isEmpty(); i++) {
					Slot g = slots.get(i);
					if (!open(i) || g.hasItem()) continue;
					g.setByPlayer(st.split(Math.min(st.getCount(), g.getMaxStackSize(st))));
				}
				if (st.getCount() == was.getCount()) return ItemStack.EMPTY;
			}
			if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
			return was;
		}

		Container page() { return page; }
	}

	/** The slots' container: whatever page the menu shows now (the client's mirror, or the server's view). */
	static final class Proxy implements Container {
		final Menu m;
		Proxy(Menu m) { this.m = m; }
		Container c() { return m.page(); }
		@Override public int getContainerSize() { return Gear.PAGE; }
		@Override public boolean isEmpty() { return c().isEmpty(); }
		@Override public ItemStack getItem(int i) { return c().getItem(i); }
		@Override public ItemStack removeItem(int i, int n) { return c().removeItem(i, n); }
		@Override public ItemStack removeItemNoUpdate(int i) { return c().removeItemNoUpdate(i); }
		@Override public void setItem(int i, ItemStack st) { c().setItem(i, st); }
		@Override public void setChanged() { c().setChanged(); }
		@Override public boolean stillValid(Player p) { return c().stillValid(p); }
		@Override public void clearContent() {}
	}
}
