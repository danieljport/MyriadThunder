package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.FormationText;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Qi;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.4.25 Formations I (plan 6C): player-built formations of tiers 1 to 3 and four types.
 *
 * Tier 1, paper talismans: used once from the hand (barrier ward, a thrown strike, healing, a seal on one creature).
 * Tier 2, a single core: an array core (Sonnet's blocks, {@link com.myriadthunder.block.ArrayBlock}) wakes with four to
 * eight qi crystals within three blocks, as the Qi Gathering core does, and reaches {@link #REACH}[0] blocks.
 * Tier 3, a full array: the same core ringed with array inlay at five blocks (the ring the sects' spirit arrays have)
 * reaches {@link #REACH}[1] and is half as strong again.
 *
 * Types: barrier (owner, who it lets in, its sect, a formation token; everyone else and hostile creatures are put
 * back out of it), attack (strikes hostile creatures; damage goes through hurtServer, so the damage pipeline and
 * realms decide it), healing (heals and draws out poison and withering), sealing (a creature caught inside cannot leave).
 *
 * The state is kept with the world (WorldData.arrays), found by the core's position; the work runs once a second for
 * cores in loaded land with a player within 64 blocks.
 */
public final class Formations {
	private Formations() {}

	static final String P = FormationText.P;
	public static final String[] TYPES = {"barrier", "attack", "healing", "sealing", "thermal", "tribulation", "sacrifice"};
	/** Reach of a single core and of a full array (†). */
	static final int[] REACH = {8, 16};
	/** A full array is this much stronger than its crystals alone (†). */
	static final double RING = 1.5;

	/** One player-built core, kept with the world. */
	public static final class Array {
		public long pos;
		public String type, owner, ownerName, sect;
		public boolean sectPass;
		public int serial;                                 // the barrier's turn: tokens bound under another serial no longer open it
		public List<String> allow = new ArrayList<>(), allowNames = new ArrayList<>();
		public boolean demonic;                            // 2.4.30: a sacrifice array's way
		public int focus;                                  // 2.4.30 micro-formation: -1 spread, 0 even, 1 drawn in
	}

	/* ------------------------------------------------------------------ the cores */

	/** The type of a block that is one of the array cores, or null. */
	public static String typeOf(BlockState s) {
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
		for (String t : TYPES) if (id.equals("myriadthunder:" + t + "_array")) return t;
		return null;
	}

	static Array find(WorldData d, long pos) { for (Array a : d.arrays) if (a.pos == pos) return a; return null; }

	public static void placed(ServerLevel lv, BlockPos pos, BlockState s, ServerPlayer by) {
		String type = typeOf(s);
		WorldData d = WorldData.get(lv.getServer());
		if (type == null || d == null) return;
		Array a = find(d, pos.asLong());
		if (a == null) { a = new Array(); a.pos = pos.asLong(); d.arrays.add(a); }
		a.type = type;
		if (by != null) {
			a.owner = by.getUUID().toString(); a.ownerName = by.getName().getString();
			Cultivator c = ServerLogic.get(by);
			a.sect = c == null ? null : c.sect;
			com.myriadthunder.core.Codex.note(c, "formations", com.myriadthunder.core.Codex.UNDERSTOOD);   // 2.5.0.0: you set one yourself
		}
		d.touch();
	}

	public static void removed(ServerLevel lv, BlockPos pos) {
		WorldData d = WorldData.get(lv.getServer());
		if (d != null && d.arrays.removeIf(a -> a.pos == pos.asLong())) d.touch();
		SEALED.remove(pos.asLong());
	}

	/** What a core can do now: {tier (1 asleep, 2 single, 3 full array), reach, strength, crystals}. */
	public static double[] state(ServerLevel lv, BlockPos core) {
		double[] found = new double[Data.FORMATION_MAX];
		int n = 0, all = 0;
		for (BlockPos q : BlockPos.betweenClosed(core.offset(-3, -1, -3), core.offset(3, 1, 3))) {
			int g = Wares.crystalGrade(lv.getBlockState(q));
			if (g < 0) continue;
			all++;
			double v = Data.CRYSTAL_QI[g];
			if (n < found.length) found[n++] = v;
			else { int lo = 0; for (int i = 1; i < n; i++) if (found[i] < found[lo]) lo = i; if (v > found[lo]) found[lo] = v; }
		}
		if (n < Data.FORMATION_MIN) return new double[]{1, 0, 0, all};
		Arrays.sort(found, 0, n);
		double[] desc = new double[n];
		for (int i = 0; i < n; i++) desc[i] = found[n - 1 - i];
		double str = Data.FORMATION_MULT * Qi.stack(desc, n);
		boolean ring = ringed(lv, core);
		return new double[]{ring ? 3 : 2, REACH[ring ? 1 : 0], ring ? str * RING : str, all};
	}

	/**
	 * 2.4.30: what a core can do with its micro-formation (focus) and the other awake cores near it (arrays of arrays):
	 * {tier, reach, strength, crystals, others}.
	 */
	public static double[] power(ServerLevel lv, WorldData d, Array a, BlockPos core) {
		double[] st = state(lv, core);
		if (st[0] < 2) return new double[]{st[0], 0, 0, st[3], 0};
		int others = 0;
		for (Array b : d.arrays) {
			if (b == a || others >= com.myriadthunder.core.FormationRules.NEST_MAX) continue;
			BlockPos q = BlockPos.of(b.pos);
			if (q.distSqr(core) > REACH[1] * REACH[1] || lv.getChunkSource().getChunkNow(q.getX() >> 4, q.getZ() >> 4) == null) continue;
			if (typeOf(lv.getBlockState(q)) != null && state(lv, q)[0] >= 2) others++;
		}
		double str = com.myriadthunder.core.FormationRules.focusStrength(com.myriadthunder.core.FormationRules.nested(st[2], others), a.focus);
		return new double[]{st[0], com.myriadthunder.core.FormationRules.focusReach((int) st[1], a.focus), str, st[3], others};
	}

	/** The awake array of this type whose reach covers the place, with the most strength, and its power; or null. */
	public static Object[] nearArray(ServerLevel lv, BlockPos at, String type) {
		WorldData d = WorldData.get(lv.getServer());
		if (d == null || d.arrays.isEmpty() || lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return null;
		Object[] best = null;
		int far = REACH[1] + com.myriadthunder.core.FormationRules.FOCUS_REACH;
		for (Array a : d.arrays) {
			if (!type.equals(a.type)) continue;
			BlockPos c = BlockPos.of(a.pos);
			if (Math.abs(c.getX() - at.getX()) > far || Math.abs(c.getZ() - at.getZ()) > far || lv.getChunkSource().getChunkNow(c.getX() >> 4, c.getZ() >> 4) == null) continue;
			if (!type.equals(typeOf(lv.getBlockState(c)))) continue;
			double[] pw = power(lv, d, a, c);
			double dx = at.getX() - c.getX(), dz = at.getZ() - c.getZ();
			if (pw[0] < 2 || dx * dx + dz * dz > pw[1] * pw[1] || Math.abs(at.getY() - c.getY()) > Math.max(6, pw[1] / 2)) continue;
			if (best == null || pw[2] > ((double[]) best[1])[2]) best = new Object[]{a, pw};
		}
		return best;
	}

	/** The strength of the best awake array of this type covering the place, or 0. */
	public static double near(ServerLevel lv, BlockPos at, String type) {
		Object[] n = nearArray(lv, at, type);
		return n == null ? 0 : ((double[]) n[1])[2];
	}

	/** Array inlay at five blocks round the core, a block under it, at 10 of 12 points or more. */
	static boolean ringed(ServerLevel lv, BlockPos core) {
		int hit = 0;
		for (int k = 0; k < 12; k++) {
			double a = Math.toRadians(k * 30);
			BlockPos q = core.offset((int) Math.round(Math.cos(a) * 5), -1, (int) Math.round(Math.sin(a) * 5));
			if (SectPieces.isInlay(lv.getBlockState(q).getBlock())) hit++;
		}
		return hit >= 10;
	}

	/* ------------------------------------------------------------------ who a barrier lets in */

	public static boolean lets(Array a, ServerPlayer p) {
		if (p.isCreative() || p.isSpectator()) return true;
		String id = p.getUUID().toString();
		if (id.equals(a.owner) || a.allow.contains(id)) return true;
		if (a.sectPass && a.sect != null) { Cultivator c = ServerLogic.get(p); if (c != null && a.sect.equals(c.sect)) return true; }
		String key = tokenKey(a);
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (key.equals(tokenOf(p.getInventory().getItem(i)))) return true;
		return false;
	}

	/** Who may offer at a sacrifice array: its owner, those it lets in, or its sect. */
	static boolean mayUse(Array a, ServerPlayer p) {
		if (a.owner == null || a.owner.equals(p.getUUID().toString()) || a.allow.contains(p.getUUID().toString())) return true;
		Cultivator c = ServerLogic.get(p);
		return a.sect != null && c != null && a.sect.equals(c.sect);
	}

	/** 2.4.30: a creature slain within a sacrifice array's reach is an offering. */
	public static void initII() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (e instanceof Player || !(src.getEntity() instanceof ServerPlayer killer) || !(e.level() instanceof ServerLevel lv)) return;
			Object[] n = nearArray(lv, e.blockPosition(), "sacrifice");
			if (n == null || !mayUse((Array) n[0], killer)) return;
			double v = Sacrifice.creatureValue(e, killer);
			if (v > 0) Sacrifice.reward(killer, (Array) n[0], v);
		});
	}

	static String tokenKey(Array a) { return a.pos + "#" + a.serial; }

	public static String tokenOf(ItemStack s) {
		if (s.isEmpty()) return null;
		CustomData d = s.get(DataComponents.CUSTOM_DATA);
		return d == null ? null : d.copyTag().getStringOr("mt_barrier", null);
	}

	/* ------------------------------------------------------------------ the menu */

	public static void open(ServerPlayer p, ServerLevel lv, BlockPos pos) {
		WorldData d = WorldData.get(lv.getServer());
		String type = typeOf(lv.getBlockState(pos));
		if (d == null || type == null) return;
		Array a = find(d, pos.asLong());
		if (a == null) { placed(lv, pos, lv.getBlockState(pos), null); a = find(d, pos.asLong()); }
		double[] st = power(lv, d, a, pos);
		com.myriadthunder.core.Codex.note(ServerLogic.get(p), "formations", com.myriadthunder.core.Codex.SEEN);   // 2.5.0.0
		String owner = a.ownerName == null ? "no one" : a.ownerName;
		SectLife.Talk t = new SectLife.Talk(Lang.k(P + "type." + type), Lang.k(P + "tier." + (int) st[0]));
		if (st[0] < 2) t.say(Lang.k(P + "sleeps", Data.FORMATION_MIN, Data.FORMATION_MAX, (int) st[3]));
		else t.say(Lang.k(P + "reach", Lang.k(P + "type." + type), owner, (int) st[1], String.format(java.util.Locale.ROOT, "%.2f", st[2])));
		String F2 = com.myriadthunder.core.ForgeText.F;
		switch (type) {
			case "barrier" -> t.say(Lang.k(P + "does.barrier", a.sectPass && a.sect != null ? Lang.k(P + "does.sect", Data.sect(a.sect).name()) : ""));
			case "thermal" -> t.say(Lang.k(F2 + "does.thermal"));
			case "tribulation" -> t.say(Lang.k(F2 + "does.tribulation", Math.round(100 * com.myriadthunder.core.FormationRules.tribShare(st[2])) + "%", com.myriadthunder.core.FormationRules.TRIB_FREE));
			case "sacrifice" -> {
				t.say(Lang.k(F2 + (a.demonic ? "does.sacrifice.demonic" : "does.sacrifice.orthodox")));
				Cultivator me = ServerLogic.get(p);
				long day = lv.getOverworldClockTime() / 24000;
				t.say(Lang.k(F2 + "does.sacrifice.how", String.format(java.util.Locale.ROOT, "%.1f", me.sacDay == day ? me.sacDrawn : 0), (int) com.myriadthunder.core.FormationRules.DAY_CAP));
			}
			default -> t.say(Lang.k(P + "does." + type));
		}
		if (st[4] > 0) t.say(Lang.k(F2 + "nested", (int) st[4]));
		boolean mine = a.owner == null || a.owner.equals(p.getUUID().toString());
		if (type.equals("sacrifice") && st[0] >= 2 && mayUse(a, p)) {
			final Array fa = a;
			t.opt(Lang.k(F2 + "opt.offer"), Lang.k(F2 + "opt.offer.none"), Sacrifice.itemValue(p.getMainHandItem()) > 0, q -> { Sacrifice.offerHeld(q, fa); open(q, lv, pos); });
		}
		if (mine && a.owner != null) {
			final Array fa = a;
			if (type.equals("sacrifice")) t.opt(Lang.k(F2 + "opt.way", Lang.k(F2 + "way." + (a.demonic ? "demonic" : "orthodox"))), null, true, q -> { fa.demonic = !fa.demonic; d.touch(); open(q, lv, pos); });
			t.opt(Lang.k(F2 + "opt.focus", Lang.k(F2 + "focus." + a.focus)), null, true, q -> { fa.focus = fa.focus >= 1 ? -1 : fa.focus + 1; d.touch(); open(q, lv, pos); });
		}
		if (type.equals("barrier")) {
			t.say(a.allowNames.isEmpty() ? Lang.k(P + "nobody") : Lang.k(P + "allowed", String.join(", ", a.allowNames)));
			if (!mine) t.say(Lang.k(P + "only.owner", owner));
			else {
				final Array fa = a;
				if (a.owner == null) { a.owner = p.getUUID().toString(); a.ownerName = p.getName().getString(); Cultivator c = ServerLogic.get(p); a.sect = c == null ? null : c.sect; d.touch(); }
				t.opt(Lang.k(P + "opt.near"), Lang.k(P + "opt.near.tip"), true, q -> { letNear(lv, fa, q); open(q, lv, pos); });
				if (a.sect != null) t.opt(Lang.k(P + "opt.sect", Lang.k(P + (a.sectPass ? "opt.on" : "opt.off"))), null, true, q -> { fa.sectPass = !fa.sectPass; d.touch(); open(q, lv, pos); });
				t.opt(Lang.k(P + "opt.token"), Lang.k(P + "opt.token.tip"), true, q -> { bindToken(q, fa); open(q, lv, pos); });
				t.opt(Lang.k(P + "opt.turn"), Lang.k(P + "opt.turn.tip"), true, q -> { fa.serial++; d.touch(); q.sendOverlayMessage(Component.translatable(P + "turned")); open(q, lv, pos); });
				for (int i = 0; i < Math.min(6, a.allowNames.size()); i++) {
					final int k = i;
					t.opt(Lang.k(P + "opt.strike", a.allowNames.get(i)), null, true, q -> { if (k < fa.allow.size()) { fa.allow.remove(k); fa.allowNames.remove(k); d.touch(); } open(q, lv, pos); });
				}
			}
		}
		SectLife.show(p, t);
	}

	static void letNear(ServerLevel lv, Array a, ServerPlayer by) {
		for (ServerPlayer q : lv.players()) {
			if (q == by || q.distanceToSqr(by) > 64) continue;
			String id = q.getUUID().toString();
			if (id.equals(a.owner) || a.allow.contains(id)) continue;
			a.allow.add(id); a.allowNames.add(q.getName().getString());
		}
		WorldData d = WorldData.peek(); if (d != null) d.touch();
	}

	static void bindToken(ServerPlayer p, Array a) {
		Item token = item("formation_token");
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (token == null || !s.is(token) || tokenOf(s) != null) continue;
			net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
			tag.putString("mt_barrier", tokenKey(a));
			s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			BlockPos at = BlockPos.of(a.pos);
			s.set(DataComponents.ITEM_NAME, Component.translatable(P + "token.name", at.getX() + " " + at.getY() + " " + at.getZ()));
			p.sendOverlayMessage(Component.translatable(P + "token.bound"));
			return;
		}
		p.sendOverlayMessage(Component.translatable(P + "token.none"));
	}

	/* ------------------------------------------------------------------ the work, once a second */

	/** Creatures a sealing formation holds: core -> the ids caught inside it. */
	static final Map<Long, java.util.Set<UUID>> SEALED = new HashMap<>();
	static final Map<UUID, Long> TOLD = new HashMap<>();

	public static void clear() { SEALED.clear(); TOLD.clear(); }

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 11) return;
		WorldData d = WorldData.peek();
		if (d == null || d.arrays.isEmpty()) return;
		ServerLevel lv = server.overworld();
		for (Array a : List.copyOf(d.arrays)) {
			BlockPos c = BlockPos.of(a.pos);
			if (lv.getChunkSource().getChunkNow(c.getX() >> 4, c.getZ() >> 4) == null) continue;
			if (lv.getNearestPlayer(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 64, false) == null) continue;
			if (typeOf(lv.getBlockState(c)) == null) { d.arrays.remove(a); d.touch(); continue; }
			double[] st = power(lv, d, a, c);
			if (st[0] < 2) continue;
			work(lv, a, c, (int) st[1], st[2], server.getTickCount());
		}
	}

	static void work(ServerLevel lv, Array a, BlockPos c, int r, double str, int now) {
		Vec3 mid = Vec3.atCenterOf(c);
		AABB box = new AABB(c).inflate(r + 2, Math.max(6, r / 2), r + 2);
		switch (a.type) {
			case "barrier" -> {
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box)) {
					double dx = e.getX() - mid.x, dz = e.getZ() - mid.z, dd = Math.sqrt(dx * dx + dz * dz);
					if (dd >= r) continue;
					boolean out = e instanceof ServerPlayer p ? !lets(a, p) : e instanceof Enemy;
					if (!out) continue;
					double k = (r + 1.5) / Math.max(0.5, dd);
					double nx = mid.x + dx * k, nz = mid.z + dz * k;
					// (Fable 79: footing near its own height, so that under a roof of rock, a sunken court's, it is not set on the land above)
					int[] at = Travel.footing(lv, (int) Math.floor(nx), e.getBlockY(), (int) Math.floor(nz));
					e.teleportTo(at[0] + nx - Math.floor(nx), at[1], at[2] + nz - Math.floor(nz));   // set down on the ground outside, never left in the air
					e.resetFallDistance();
					lv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), 6, 0.3, 0.5, 0.3, 0.01);
					if (e instanceof ServerPlayer p && now - TOLD.getOrDefault(p.getUUID(), -1000L) > 100) { TOLD.put(p.getUUID(), (long) now); p.sendOverlayMessage(Component.translatable(P + "kept.out")); }
				}
			}
			case "attack" -> {
				if (now % 40 != 11) return;
				float dmg = (float) (2 + 3 * str);
				Player owner = a.owner == null ? null : lv.getPlayerByUUID(UUID.fromString(a.owner));
				for (Mob m : lv.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.distanceToSqr(mid) < r * r)) {
					m.hurtServer(lv, owner != null ? lv.damageSources().indirectMagic(owner, owner) : lv.damageSources().magic(), dmg);
					lv.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + m.getBbHeight() / 2, m.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
				}
			}
			case "healing" -> {
				if (now % 40 != 11) return;
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof Enemy) && e.distanceToSqr(mid) < r * r)) {
					if (e.getHealth() < e.getMaxHealth()) { e.heal((float) (0.5 + str)); lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 1, e.getZ(), 3, 0.3, 0.4, 0.3, 0); }
					e.removeEffect(MobEffects.POISON);
					e.removeEffect(MobEffects.WITHER);
				}
			}
			case "sealing" -> {
				var held = SEALED.computeIfAbsent(a.pos, k -> new java.util.HashSet<>());
				for (Mob m : lv.getEntitiesOfClass(Mob.class, box)) {
					double dx = m.getX() - mid.x, dz = m.getZ() - mid.z, dd = Math.sqrt(dx * dx + dz * dz);
					if (dd < r - 1) held.add(m.getUUID());
					if (!held.contains(m.getUUID())) continue;
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 3, true, false));
					if (dd >= r - 1) {                           // at the edge: drawn back in
						double k = (r - 2.5) / Math.max(0.5, dd);
						m.teleportTo(mid.x + dx * k, m.getY(), mid.z + dz * k);
						lv.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.5, 0.3, 0.1);
					}
				}
			}
			default -> {}
		}
	}

	/* ------------------------------------------------------------------ paper talismans (tier 1) */

	static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(Identifier.parse("myriadthunder:" + id)).orElse(null); }

	static String talisman(ItemStack s) {
		if (s.isEmpty()) return null;
		String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
		for (String t : TYPES) if (id.equals("myriadthunder:" + t + "_talisman")) return t;
		return null;
	}

	public static void init() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack st = player.getItemInHand(hand);
			String t = talisman(st);
			if (t == null) return InteractionResult.PASS;
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return InteractionResult.SUCCESS;
			if (use(p, lv, t)) { if (!p.isCreative()) st.shrink(1); p.getCooldowns().addCooldown(st, 20); }
			return InteractionResult.SUCCESS;
		});
	}

	/** A talisman used: true when it took effect (and is spent). */
	public static boolean use(ServerPlayer p, ServerLevel lv, String type) {
		switch (type) {
			case "barrier" -> {
				p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1));
				p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 0));
				lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.6, 0.8, 0.6, 0.02);
				p.sendOverlayMessage(Component.translatable(P + "talisman.barrier"));
				return true;
			}
			case "healing" -> {
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
				p.removeEffect(MobEffects.POISON);
				p.removeEffect(MobEffects.WITHER);
				lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12, 0.5, 0.6, 0.5, 0);
				p.sendOverlayMessage(Component.translatable(P + "talisman.healing"));
				return true;
			}
			case "attack", "sealing" -> {
				LivingEntity e = aimed(p, lv, type.equals("attack") ? 12 : 8, type.equals("attack"));
				if (e == null) { p.sendOverlayMessage(Component.translatable(P + "talisman." + type + ".none")); return false; }
				if (type.equals("attack")) {
					e.hurtServer(lv, lv.damageSources().indirectMagic(p, p), 8);
					lv.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 16, 0.3, 0.3, 0.3, 0.2);
				} else {
					e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 6));
					e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
					lv.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1, e.getZ(), 20, 0.4, 0.6, 0.4, 0.2);
				}
				p.sendOverlayMessage(Component.translatable(P + "talisman." + type));
				return true;
			}
			default -> { return false; }
		}
	}

	/** The creature most nearly in the player's line of sight within reach (hostile only for a strike). */
	static LivingEntity aimed(ServerPlayer p, ServerLevel lv, double reach, boolean hostileOnly) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		LivingEntity best = null;
		double bestDot = 0.9;
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), e -> e != p && e.isAlive() && !(e instanceof Player))) {
			if (hostileOnly && !(e instanceof Enemy)) continue;
			Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
			double len = to.length();
			if (len > reach || len < 0.1) continue;
			double dot = to.normalize().dot(look);
			if (dot > bestDot && p.hasLineOfSight(e)) { bestDot = dot; best = e; }
		}
		return best;
	}
}
