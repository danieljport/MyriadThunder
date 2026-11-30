package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Gear;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.29: the equipment page. Ten slots (four spiritual armour, two rings, a pendant, a belt clasp, a soul artifact and
 * the charging slot) kept in a player attachment, opened as a container menu from the cultivation screen. The numbers
 * are in core/Gear. Worn pieces work while their qi lasts; meditating charges them. The items drop on death like the
 * inventory (kept with the keep-inventory rule).
 */
public final class SpiritGear {
	private SpiritGear() {}

	public static final AttachmentType<List<ItemStack>> GEAR = AttachmentRegistry.create(MyriadThunder.id("gear"), b -> b
		.persistent(ItemStack.OPTIONAL_CODEC.listOf())
		.copyOnDeath()
		.initializer(SpiritGear::empty));

	static List<ItemStack> empty() { List<ItemStack> l = new ArrayList<>(); for (int i = 0; i < Gear.N; i++) l.add(ItemStack.EMPTY); return l; }

	public static final MenuType<Menu> MENU = Registry.register(BuiltInRegistries.MENU, MyriadThunder.id("gear"),
		new MenuType<>(Menu::new, FeatureFlags.VANILLA_SET));

	public static void init() {
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> refreshLook(h.player));
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> refreshLook(now));
		// death: the worn gear falls with the inventory, unless the keep-inventory rule holds
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			// the game keeps the inventory with the rule on and for a spectator: so does the page. Drop and clear in one step.
			if (!(entity instanceof ServerPlayer p) || p.isSpectator() || p.level().getGameRules().get(GameRules.KEEP_INVENTORY)) return;
			List<ItemStack> g = worn(p);
			p.setAttached(GEAR, empty());
			p.removeAttached(LOOK);
			for (ItemStack st : g) if (!st.isEmpty()) Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), st);
		});
	}

	/** The worn gear: a fresh list of N copies, so a change is saved only through {@link #save}. */
	public static List<ItemStack> worn(Player p) {
		List<ItemStack> g = p.getAttached(GEAR), l = empty();
		if (g != null) for (int i = 0; i < Math.min(g.size(), Gear.N); i++) l.set(i, g.get(i).copy());
		return l;
	}

	/** Writes the worn gear back (copies, so a later change inside a stack cannot slip past the attachment). */
	static void save(Player p, List<ItemStack> g) {
		List<ItemStack> l = new ArrayList<>(Gear.N);
		for (int i = 0; i < Gear.N; i++) l.add(i < g.size() ? g.get(i).copy() : ItemStack.EMPTY);
		p.setAttached(GEAR, l);
		look(p, l);
	}

	/** 2.4.31: the look everyone sees: the robe key of the look slot, synced to all; none when empty. */
	public static final AttachmentType<String> LOOK = AttachmentRegistry.create(MyriadThunder.id("look"), b -> b
		.syncWith(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.all()));

	static void look(Player p, List<ItemStack> g) {
		String key = g.size() > Gear.LOOK ? ModContent.robeKey(g.get(Gear.LOOK)) : null;
		String had = p.getAttached(LOOK);
		if (key == null) { if (had != null) p.removeAttached(LOOK); }
		else if (!key.equals(had)) p.setAttached(LOOK, key);
	}

	/** Sets the look from the saved gear (on joining and after respawning, as the look is not saved itself). */
	public static void refreshLook(Player p) { look(p, worn(p)); }

	/** The slot kind of a gear item (its myriadthunder:gear component), or null. */
	public static String kind(ItemStack st) { return st.isEmpty() ? null : st.get(ModContent.GEAR); }

	public static ModContent.Qi qi(ItemStack st) { return st.isEmpty() ? null : st.get(ModContent.QI); }

	/** The grade of a piece from its material (core/Materials): 1 to 3. */
	public static int grade(ItemStack st) {
		var m = com.myriadthunder.core.Materials.of(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath());
		return m == null ? 0 : Math.max(1, Math.min(3, m.grade()));
	}

	/** A sect robe's cloth grade by its rank (cotton, silk, jade silk), or 0 for anything else. */
	public static int robeGrade(ItemStack st) { return ModContent.robeRank(st) + 1; }

	/* ------------------------------------------------------------------ open */

	public static void open(ServerPlayer p) {
		p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new Menu(id, inv, new Backed((ServerPlayer) pl)), Component.translatable("myriadthunder.gear.title")));
	}

	/** The container a server menu works on: the attachment, written back at every change. */
	static final class Backed extends SimpleContainer {
		final ServerPlayer p;
		Backed(ServerPlayer p) {
			super(Gear.N);
			this.p = p;
			List<ItemStack> g = worn(p);
			for (int i = 0; i < Gear.N; i++) super.setItem(i, g.get(i).copy());
		}
		@Override public void setChanged() {
			super.setChanged();
			List<ItemStack> l = new ArrayList<>();
			for (int i = 0; i < Gear.N; i++) l.add(getItem(i).copy());
			p.setAttached(GEAR, l);
			look(p, l);
		}
		@Override public boolean stillValid(Player pl) { return pl == p && p.isAlive(); }
	}

	/** The menu: the ten gear slots, then the player's inventory (27) and hotbar (9). */
	public static final class Menu extends AbstractContainerMenu {
		/** Slot places in the screen (x, y), by gear slot. */
		public static final int[][] AT = {{8, 8}, {8, 26}, {8, 44}, {8, 62}, {44, 8}, {62, 8}, {44, 26}, {44, 44}, {80, 26}, {152, 62}, {116, 44}, {80, 62}};
		final SimpleContainer box;

		/** The client side (an empty box mirrored from the server). */
		public Menu(int id, Inventory inv) { this(id, inv, new SimpleContainer(Gear.N)); }

		Menu(int id, Inventory inv, SimpleContainer box) {
			super(MENU, id);
			this.box = box;
			for (int i = 0; i < Gear.N; i++) {
				int k = i;
				addSlot(new Slot(box, i, AT[i][0], AT[i][1]) {
					@Override public boolean mayPlace(ItemStack st) { return Gear.fits(k, ModContent.isRobe(st) ? "robe" : kind(st), qi(st) != null); }
					@Override public int getMaxStackSize() { return 1; }
				});
			}
			for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
			for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
		}

		@Override public boolean stillValid(Player p) { return box.stillValid(p); }

		@Override
		public ItemStack quickMoveStack(Player p, int index) {
			Slot s = slots.get(index);
			if (!s.hasItem()) return ItemStack.EMPTY;
			ItemStack st = s.getItem(), was = st.copy();
			if (index < Gear.N) {
				if (!moveItemStackTo(st, Gear.N, slots.size(), true)) return ItemStack.EMPTY;
			} else {
				// to the first free gear slot that takes it, else nowhere
				boolean moved = false;
				for (int i = 0; i < Gear.N && !moved; i++) {
					Slot g = slots.get(i);
					if (!g.hasItem() && g.mayPlace(st)) { g.setByPlayer(st.split(1)); moved = true; }
				}
				if (!moved) return ItemStack.EMPTY;
			}
			if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
			return was;
		}
	}

	/* ------------------------------------------------------------------ each second */

	public static final net.minecraft.resources.Identifier HEALTH = MyriadThunder.id("gear_health");

	/** Each second: what the worn pieces give, a ring's qi, and charging while meditating. */
	public static void second(ServerPlayer p, Cultivator c, boolean meditating) {
		List<ItemStack> g = worn(p);
		// while the page is open its menu owns the items (it writes them back): no qi moves meanwhile
		boolean open = p.containerMenu instanceof Menu;
		boolean dirty = false;
		List<Gear.Piece> pieces = new ArrayList<>();
		for (int i = 0; i < Gear.CHARGE; i++) {
			ItemStack st = g.get(i);
			ModContent.Qi q = qi(st);
			if (q == null) continue;
			pieces.add(new Gear.Piece(Gear.SLOTS[i], grade(st), q.current() > 0));
		}
		ItemStack robe = p.getItemBySlot(EquipmentSlot.CHEST);
		// a robe issued before 2.4.29 holds no qi yet: it starts empty and charges like the rest
		if (robeGrade(robe) > 0 && qi(robe) == null) robe.set(ModContent.QI, new ModContent.Qi(0, ModContent.robeQi(robeGrade(robe) - 1)));
		ModContent.Qi rq = qi(robe);
		if (rq != null && robeGrade(robe) > 0) pieces.add(new Gear.Piece("robe", robeGrade(robe), rq.current() > 0));
		Gear.Bonus b = Gear.sum(pieces);
		c.gearRegen = b.regen();
		var hp = p.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) {
			AttributeModifier m = hp.getModifier(HEALTH);
			if (b.health() <= 0) { if (m != null) hp.removeModifier(HEALTH); }
			else if (m == null || m.amount() != b.health()) hp.addOrUpdateTransientModifier(new AttributeModifier(HEALTH, b.health(), AttributeModifier.Operation.ADD_VALUE));
		}
		// a ring spends a little qi while the reserve is filling
		if (open) return;
		if (c.abil.reserve < 1) for (int i = 4; i <= 5; i++) dirty |= spend(g, i, Gear.RING_QI);
		// the pendant shortens what ails you
		if (b.ease() > 0) {
			boolean eased = false;
			for (var e : new ArrayList<>(p.getActiveEffects())) {
				if (e.getEffect().value().isBeneficial() || e.getDuration() < 40 || e.isInfiniteDuration()) continue;
				int cut = (int) Math.round(20 * b.ease() / (1 - b.ease()));   // so the whole effect lasts that share less
				p.removeEffect(e.getEffect());
				p.addEffect(new net.minecraft.world.effect.MobEffectInstance(e.getEffect(), Math.max(1, e.getDuration() - cut), e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
				eased = true;
			}
			if (eased && p.tickCount % 100 < 20) dirty |= spend(g, 6, Gear.PENDANT_QI);
		}
		// charging while meditating: the charging slot fast, the worn pieces slowly; it costs a little of the reserve
		if (meditating && c.abil.reserve > Gear.CHARGE_RESERVE) {
			boolean any = false;
			for (int i = 0; i <= Gear.CHARGE; i++) {
				ItemStack st = g.get(i);
				ModContent.Qi q = qi(st);
				if (q == null || q.current() >= q.max()) continue;
				st.set(ModContent.QI, new ModContent.Qi((float) Math.min(q.max(), q.current() + q.max() * (i == Gear.CHARGE ? Gear.CHARGE_RATE : Gear.WORN_RATE)), q.max()));
				any = true;
			}
			if (rq != null && rq.current() < rq.max()) { robe.set(ModContent.QI, new ModContent.Qi((float) Math.min(rq.max(), rq.current() + rq.max() * Gear.WORN_RATE), rq.max())); any = true; }
			if (any) { c.abil.reserve -= Gear.CHARGE_RESERVE; dirty = true; }
		}
		if (dirty) save(p, g);
	}

	static boolean spend(List<ItemStack> g, int i, double amount) {
		ItemStack st = g.get(i);
		ModContent.Qi q = qi(st);
		if (q == null || q.current() <= 0) return false;
		st.set(ModContent.QI, new ModContent.Qi((float) Math.max(0, q.current() - amount), q.max()));
		return true;
	}

	/**
	 * 2.5.1.7: whether turn has anything to do: an armour piece worn (the first four slots) or a sect robe with qi left. It
	 * reads the stacks where they are, with no copies, and answers as turn's own tests would on worn(p)'s copies.
	 */
	static boolean charged(ServerPlayer p) {
		List<ItemStack> g = p.getAttached(GEAR);
		if (g != null) for (int i = 0, n = Math.min(4, Math.min(g.size(), Gear.N)); i < n; i++) {
			ModContent.Qi q = qi(g.get(i));
			if (q != null && q.current() > 0) return true;
		}
		ItemStack robe = p.getItemBySlot(EquipmentSlot.CHEST);
		ModContent.Qi rq = qi(robe);
		return rq != null && rq.current() > 0 && robeGrade(robe) > 0;
	}

	/** A blow landing on a player: the share the worn armour and robe turn, spending a little of each piece's qi. */
	public static float turn(ServerPlayer p, float amount) {
		if (p.containerMenu instanceof Menu) return amount;
		if (!charged(p)) return amount;   // 2.5.1.7: nothing worn holds qi, so nothing turns the blow or is spent: and nothing is copied on the way (DamageTour check 9)
		List<ItemStack> g = worn(p);
		List<Gear.Piece> pieces = new ArrayList<>();
		boolean dirty = false;
		for (int i = 0; i < 4; i++) {
			ItemStack st = g.get(i);
			ModContent.Qi q = qi(st);
			if (q == null || q.current() <= 0) continue;
			pieces.add(new Gear.Piece(Gear.SLOTS[i], grade(st), true));
			dirty |= spend(g, i, Gear.HIT_QI);
		}
		ItemStack robe = p.getItemBySlot(EquipmentSlot.CHEST);
		ModContent.Qi rq = qi(robe);
		if (rq != null && rq.current() > 0 && robeGrade(robe) > 0) {
			pieces.add(new Gear.Piece("robe", robeGrade(robe), true));
			robe.set(ModContent.QI, new ModContent.Qi((float) Math.max(0, rq.current() - Gear.HIT_QI), rq.max()));
		}
		if (dirty) save(p, g);
		if (pieces.isEmpty()) return amount;
		return amount * (float) (1 - Gear.sum(pieces).armour());
	}
}
