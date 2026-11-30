package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.Net;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.SpiritGear;
import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.WeaponItem;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.ForgeText;
import com.myriadthunder.core.Forging;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Materials;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.4.30 (plan 7B): the spirit forge. Using it opens a menu: reforge a held spirit weapon one grade up, temper a held
 * weapon or gear piece for purity, set a beast core in a free socket, or forge a new gear piece from metal. Each but the
 * socket is worked in the forge screen: heat, five strikes and a quench. The client plays it and reports each strike's
 * quality (as the circulation and the tribulation guard already do); the server keeps the session, takes the cost at
 * the start and always gives a piece at the end, at worst at the floor purity. Purity (core/Forging) is baked into the
 * stack: damage and durability for a weapon, qi for gear.
 */
public final class Forge {
	private Forge() {}

	static final String P = ForgeText.P;

	/** A piece on the anvil. */
	static final class Session {
		final ItemStack piece;      // the work: the held item taken from the hand, or a new gear piece
		final String kind;          // reforge, temper, gear
		final int diff, oldPurity;
		final boolean thermal;
		final double[] strikes = new double[Forging.STRIKES];
		int n;
		long last;
		Session(ItemStack piece, String kind, int diff, int oldPurity, boolean thermal) {
			this.piece = piece; this.kind = kind; this.diff = diff; this.oldPurity = oldPurity; this.thermal = thermal;
		}
	}

	static final Map<UUID, Session> ON = new HashMap<>();

	/** The piece on the anvil, kept with the player so a crash cannot lose it (Fable 66, F4); given back on joining. */
	public record Held(ItemStack piece, String kind, int oldPurity) {
		static final com.mojang.serialization.Codec<Held> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			ItemStack.CODEC.fieldOf("piece").forGetter(Held::piece),
			com.mojang.serialization.Codec.STRING.fieldOf("kind").forGetter(Held::kind),
			com.mojang.serialization.Codec.INT.fieldOf("old").forGetter(Held::oldPurity)).apply(i, Held::new));
	}
	public static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Held> ANVIL =
		net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(com.myriadthunder.MyriadThunder.id("forge_anvil"), b -> b.persistent(Held.CODEC));

	/** A session with no input for this long ends by itself, the piece made at what it has. */
	static final long IDLE = 1200;

	public static void init() {
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) finish(p, true); });
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.LEAVE.register(p -> finish(p, false));   // Fable audit S5: server thread, before the save
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			ServerPlayer p = h.player;
			Held held = p.getAttached(ANVIL);
			if (held == null || ON.containsKey(p.getUUID())) return;
			// the game stopped with this piece on the anvil: it is made at what it has
			done(p, new Session(held.piece(), held.kind(), difficulty(held.piece()), held.oldPurity(), false), 0, false);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (ON.isEmpty() || server.getTickCount() % 20 != 0) return;
			for (UUID id : List.copyOf(ON.keySet())) {
				ServerPlayer p = server.getPlayerList().getPlayer(id);
				Session s = ON.get(id);
				if (p == null) { ON.remove(id); continue; }
				if (p.level().getGameTime() - s.last > IDLE) finish(p, false);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			for (UUID id : List.copyOf(ON.keySet())) { ServerPlayer p = server.getPlayerList().getPlayer(id); if (p != null) finish(p, false); }
			ON.clear();
		});
	}

	/* ------------------------------------------------------------------ what a piece is */

	/** The forging difficulty of a piece: a weapon by grade, gear by its material's grade. */
	static int difficulty(ItemStack st) {
		WeaponItem w = Wares.weaponOf(st);
		if (w != null) return new int[]{0, 1, 3}[Math.max(0, Math.min(2, w.grade))];
		return new int[]{0, 0, 2, 3}[Math.max(0, Math.min(3, SpiritGear.grade(st)))];
	}

	static boolean workable(ItemStack st) { return Wares.weaponOf(st) != null || SpiritGear.kind(st) != null; }

	public static int purity(ItemStack st) { ModContent.Forged f = st.get(ModContent.FORGED); return f == null ? (int) Forging.BASE : f.purity(); }

	/** The crystal grade a piece is worked with: a weapon's next grade's crystal, gear by its recipe's. */
	static int crystalOf(ItemStack st) {
		WeaponItem w = Wares.weaponOf(st);
		if (w != null) return w.grade == 0 ? 1 : 3;
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		boolean acc = id.endsWith("_ring") || id.endsWith("_pendant") || id.endsWith("_belt_clasp");
		int g = Math.max(1, SpiritGear.grade(st));
		return acc ? g - 1 : g;
	}

	/**
	 * Bakes purity and sockets into a stack from its prototype: a weapon's attack damage and durability, a gear piece's
	 * qi (the share it held is kept).
	 */
	public static void apply(ItemStack st, int purity, List<Integer> cores) {
		st.set(ModContent.FORGED, new ModContent.Forged(purity, List.copyOf(cores)));
		double f = Forging.factor(purity);
		int coreTiers = 0;
		for (int t : cores) coreTiers += t;
		if (Wares.weaponOf(st) != null) {
			ItemAttributeModifiers base = st.getPrototype().get(DataComponents.ATTRIBUTE_MODIFIERS);
			if (base != null) {
				List<ItemAttributeModifiers.Entry> out = new ArrayList<>();
				for (ItemAttributeModifiers.Entry e : base.modifiers()) {
					if (e.attribute().equals(Attributes.ATTACK_DAMAGE)) {
						AttributeModifier m = e.modifier();
						out.add(new ItemAttributeModifiers.Entry(e.attribute(), new AttributeModifier(m.id(), m.amount() * f + Forging.SOCKET_DAMAGE * coreTiers, m.operation()), e.slot(), e.display()));
					} else out.add(e);
				}
				st.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(out));
			}
			Integer dur = st.getPrototype().get(DataComponents.MAX_DAMAGE);
			if (dur != null) st.set(DataComponents.MAX_DAMAGE, Math.max(1, (int) Math.round(dur * f)));
		} else {
			ModContent.Qi q = st.get(ModContent.QI);
			ModContent.Qi proto = st.getPrototype().get(ModContent.QI);
			double max = (proto != null ? proto.max() : q != null ? q.max() : 0) * f * (1 + Forging.SOCKET_QI * coreTiers);
			if (max > 0) {
				double share = q == null || q.max() <= 0 ? 1 : q.current() / q.max();
				st.set(ModContent.QI, new ModContent.Qi((float) (max * share), (float) max));
			}
		}
	}

	/* ------------------------------------------------------------------ the menu */

	/** Ingots a gear piece takes, by its last word. */
	static final Map<String, Integer> INGOTS = new LinkedHashMap<>();
	static {
		INGOTS.put("spirit_helm", 5); INGOTS.put("spirit_vest", 8); INGOTS.put("spirit_greaves", 7); INGOTS.put("spirit_boots", 4);
		INGOTS.put("ring", 3); INGOTS.put("pendant", 3); INGOTS.put("belt_clasp", 2);
	}

	static Item item(String path) { return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("myriadthunder", path)).orElse(null); }

	static Item ingotOf(String gearId) {
		for (String m : new String[]{"cold_iron", "meteorite_steel", "spirit_steel"}) if (gearId.startsWith(m + "_")) return item(m + "_ingot");
		return gearId.startsWith("jade_") ? item("jade") : null;
	}

	static int ingots(String gearId) {
		for (Map.Entry<String, Integer> e : INGOTS.entrySet()) if (gearId.endsWith("_" + e.getKey())) return e.getValue();
		return 0;
	}

	public static void open(ServerPlayer p, BlockPos at) {
		com.myriadthunder.core.Codex.note(com.myriadthunder.ServerLogic.get(p), "forge", com.myriadthunder.core.Codex.SEEN);   // 2.5.0.0
		if (ON.containsKey(p.getUUID())) { SectLife.note(p, Lang.k(P + "title"), Lang.k(P + "busy")); return; }
		ServerLevel lv = p.level();
		boolean thermal = com.myriadthunder.world.Formations.near(lv, at, "thermal") > 0;
		ItemStack held = p.getMainHandItem();
		SectLife.Talk t = new SectLife.Talk(Lang.k(P + "title"), null);
		if (thermal) t.say(Lang.k(P + "thermal"));
		if (!workable(held)) t.say(Lang.k(P + "hold"));
		else {
			t.say(Lang.k(P + "held", held.getHoverName().getString(), purity(held) + "%"));
			WeaponItem w = Wares.weaponOf(held);
			if (w != null) {
				if (w.grade >= 2) t.say(Lang.k(P + "reforge.max"));
				else {
					Item need = Wares.CRYSTAL_ITEM[crystalOf(held)];
					t.opt(Lang.k(P + "reforge", Data.WEAPON_GRADES[w.grade + 1], Forging.REFORGE_CRYSTALS, Data.VEIN_GRADES[crystalOf(held)]), null,
						SectLife.count(p, need) >= Forging.REFORGE_CRYSTALS, q -> begin(q, "reforge", need, Forging.REFORGE_CRYSTALS, null, thermal));
				}
			}
			Item need = Wares.CRYSTAL_ITEM[Math.max(0, crystalOf(held))];
			t.opt(Lang.k(P + "temper", Forging.TEMPER_CRYSTALS, Data.VEIN_GRADES[Math.max(0, crystalOf(held))]), Lang.k(P + "temper.tip"),
				SectLife.count(p, need) >= Forging.TEMPER_CRYSTALS, q -> begin(q, "temper", need, Forging.TEMPER_CRYSTALS, null, thermal));
			ModContent.Forged f = held.get(ModContent.FORGED);
			int free = f == null ? 0 : Forging.sockets(f.purity()) - f.cores().size();
			int core = bestCore(p);
			if (free > 0 && core > 0) t.opt(Lang.k(P + "socket", core), Lang.k(P + "socket.tip"), true, q -> socket(q, core));
		}
		t.opt(Lang.k(P + "gear"), null, true, q -> gearMenu(q, thermal));
		SectLife.show(p, t);
	}

	static void gearMenu(ServerPlayer p, boolean thermal) {
		SectLife.Talk t = new SectLife.Talk(Lang.k(P + "title"), Lang.k(P + "gear"));
		int shown = 0;
		for (Map.Entry<String, Item> e : V6Wares.GEAR_ITEM.entrySet()) {
			Item ingot = ingotOf(e.getKey());
			int n = ingots(e.getKey());
			ItemStack proto = new ItemStack(e.getValue());
			int cg = crystalOf(proto);
			Item crystal = Wares.CRYSTAL_ITEM[Math.max(0, cg)];
			if (ingot == null || SectLife.count(p, ingot) < n || SectLife.count(p, crystal) < 1) continue;
			shown++;
			t.opt(Lang.k(P + "gear.line", proto.getHoverName().getString(), n, new ItemStack(ingot).getHoverName().getString(), Data.VEIN_GRADES[Math.max(0, cg)]), null, true, q -> {
				// nothing is paid while another piece is on the anvil (Fable 66, F3)
				if (ON.containsKey(q.getUUID()) || SectLife.count(q, ingot) < n || SectLife.count(q, crystal) < 1) return;
				SectLife.pay(q, ingot, n);
				begin(q, "gear", crystal, 1, proto, thermal);
			});
		}
		t.say(Lang.k(P + (shown == 0 ? "gear.none" : "gear.choose")));
		SectLife.show(p, t);
	}

	/** The highest tier of beast core in the bag, or 0. */
	static int bestCore(ServerPlayer p) {
		int best = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (ModContent.ingredientOf(s) == Data.Ingredient.BEAST_CORE) best = Math.max(best, ModContent.tier(s));
		}
		return best;
	}

	public static void socket(ServerPlayer p, int tier) {
		ItemStack held = p.getMainHandItem();
		ModContent.Forged f = held.get(ModContent.FORGED);
		if (f == null || Forging.sockets(f.purity()) <= f.cores().size()) return;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (ModContent.ingredientOf(s) != Data.Ingredient.BEAST_CORE || ModContent.tier(s) != tier) continue;
			s.shrink(1);
			List<Integer> cores = new ArrayList<>(f.cores());
			cores.add(tier);
			apply(held, f.purity(), cores);
			p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 0.8f);
			p.sendOverlayMessage(com.myriadthunder.V6Logic.of(Lang.k(P + "socket.set")));
			return;
		}
	}

	/** Takes the cost and the piece, and opens the forge screen. */
	public static void begin(ServerPlayer p, String kind, Item crystal, int crystals, ItemStack fresh, boolean thermal) {
		if (ON.containsKey(p.getUUID())) return;
		ItemStack piece;
		if (fresh != null) piece = fresh.copy();
		else {
			// the hand may hold something else by now: check it again before anything is paid (Fable 66, F2)
			ItemStack held = p.getMainHandItem();
			if (!workable(held)) return;
			WeaponItem w = Wares.weaponOf(held);
			if (kind.equals("reforge") && (w == null || w.grade >= 2)) return;
			crystal = Wares.CRYSTAL_ITEM[Math.max(0, crystalOf(held))];
			piece = held.copy();
		}
		if (!SectLife.pay(p, crystal, crystals)) return;
		if (fresh == null) p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		int old = purity(piece);
		if (kind.equals("reforge")) {
			// the same piece a grade up: its name, enchantments and set cores go with it (Fable 66, F1)
			WeaponItem w = Wares.weaponOf(piece);
			piece = piece.transmuteCopy(Wares.weapon(w.kind, w.grade + 1).getItem());
			piece.remove(DataComponents.DAMAGE);
			piece.remove(DataComponents.ATTRIBUTE_MODIFIERS);
			piece.remove(DataComponents.MAX_DAMAGE);
		}
		Session s = new Session(piece, kind, difficulty(piece), old, thermal);
		ON.put(p.getUUID(), s);
		p.setAttached(ANVIL, new Held(piece.copy(), kind, old));
		s.last = p.level().getGameTime();
		p.level().playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8f, 0.8f);
		ServerPlayNetworking.send(p, new Net.Event("forge", s.diff, thermal ? 1 : 0, 0));
	}

	/** An input from the forge screen: "strike" or "quench" with its quality (0 to 1), or "cancel". */
	public static void act(ServerPlayer p, String arg, double value) {
		Session s = ON.get(p.getUUID());
		if (s == null) return;
		long now = p.level().getGameTime();
		double q = Math.max(0, Math.min(1, value));
		switch (arg) {
			case "strike" -> {
				if (s.n >= Forging.STRIKES || now - s.last < 6) return;   // one strike at a time
				s.strikes[s.n++] = q;
				s.last = now;
				p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 0.9f + 0.3f * (float) q);
			}
			case "quench" -> { if (s.n >= Forging.STRIKES) done(p, s, q, false); }
			case "cancel" -> finish(p, false);
			default -> {}
		}
	}

	/** Ends a session early: the strikes not made count as nothing, and the piece is made anyway. */
	static void finish(ServerPlayer p, boolean drop) {
		Session s = ON.get(p.getUUID());
		if (s != null) done(p, s, 0, drop);
	}

	static void done(ServerPlayer p, Session s, double quench, boolean drop) {
		com.myriadthunder.core.Codex.note(com.myriadthunder.ServerLogic.get(p), "forge", com.myriadthunder.core.Codex.UNDERSTOOD);   // 2.5.0.0
		ON.remove(p.getUUID());
		p.removeAttached(ANVIL);
		int made = (int) Forging.purity(s.diff, s.strikes, quench);
		ItemStack out = s.piece;
		ModContent.Forged had = out.get(ModContent.FORGED);
		List<Integer> cores = had == null ? List.of() : had.cores();
		int keep = s.kind.equals("temper") ? Math.max(made, s.oldPurity) : made;
		// a set core is never lost: a temper keeps the better purity, and a reforged weapon keeps its cores whatever it makes
		apply(out, keep, cores);
		if (drop) p.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), out));
		else ServerLogic.give(p, out);
		p.level().playSound(null, p.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.2f);
		if (s.kind.equals("temper") && made < s.oldPurity) ServerLogic.say(p, Lang.k(P + "kept", made + "%", s.oldPurity + "%"));
		else ServerLogic.say(p, Lang.k(P + "done", out.getHoverName().getString(), keep + "%"));
	}

	public static boolean active(ServerPlayer p) { return ON.containsKey(p.getUUID()); }
}
