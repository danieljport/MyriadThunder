package com.myriadthunder;

import com.myriadthunder.core.Abilities;
import com.myriadthunder.core.Abilities.Ability;
import com.myriadthunder.core.Abilities.Kind;
import com.myriadthunder.core.Combat;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Phase;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Physiques;
import com.myriadthunder.core.Points;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.core.Status;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * v6 in the world (contents sections 2 to 4): casting abilities from the six ability keys, statuses on creatures, the
 * element rules, wards and buffs, and the items that teach methods and abilities. Every cast arrives as a slot number
 * and a hint of the target; the server checks the slot, the cooldown, the reserve, the reach and the line of sight
 * and picks the target itself if the hint does not hold, so a modified client cannot do more than press a key.
 */
public final class V6Logic {
	private V6Logic() {}

	/* ------------------------------------------------------------------ per-player combat state (not saved) */

	public static final class PS {
		public final Map<String, Long> ready = new HashMap<>();   // ability id: the game time it is ready again
		Phase lastPhase; boolean lastTaiji; String lastStatus; long lastCast = -10000;
		public long lastCastTick = -1;
		double tide; int hits, swordIntent; long fightStart = -10000, lastFight = -10000, unbrokenFight = -1;
		int slip; long slipUntil;
		double dmg, dr, reflect, crit, dodge, regen, hot, spd, move;
		long dmgUntil, drUntil, reflectUntil, critUntil, dodgeUntil, regenUntil, hotUntil, spdUntil, moveUntil, wardUntil, steadyUntil, thornsUntil, onhitUntil, auraUntil;
		String thorns, onhit, aura; double auraRadius; double auraPower;
		int dashTicks; double dashMult; String dashStatus; Ability dashAbility; final Set<Integer> dashHit = new HashSet<>();
		boolean mods;
		String lastState = "";
		long strikeReady; int chain; long chainAt; int incoming;
	}

	static final Map<UUID, PS> STATE = new HashMap<>();
	public static PS ps(ServerPlayer p) { return STATE.computeIfAbsent(p.getUUID(), u -> new PS()); }
	public static void forget(ServerPlayer p) { STATE.remove(p.getUUID()); }
	/** A world closes: cooldowns and casts belong to its clock, not the next world's. */
	public static void clear() { STATE.clear(); }

	/** Statuses on creatures, kept beside them (gone with them). */
	static final class MobSt { final Status.Set st = new Status.Set(); UUID by; long seen; /** The tick its statuses last ran down (DamagePipeline.statuses). */ long last; }
	static final Map<LivingEntity, MobSt> MOBS = new WeakHashMap<>();

	/** Damage dealt by a cast or a status: CombatHooks leaves the 2.0.0 rules of an ordinary blow out of it. */
	public static boolean applying;
	/** Damage over time: no hit multipliers either. */
	static boolean ticking;

	/** The ability whose blow is landing, while {@link #applying}. */
	static Ability lastAbility;

	/** The Martial Intents and body rules in the world (contents sections 6 and 8, all proposals). */
	static final double INTENT_SWORD_COST = 0.20, INTENT_BLADE = 0.40, INTENT_FIST = 0.02, INTENT_FIST_CAP = 0.30, INTENT_PALM = 0.10, INTENT_SPEAR = 3.0, INTENT_BODY = 0.10, BEASTDEF = 0.15;

	static final Identifier WARD = MyriadThunder.id("v6_ward"), STEADY = MyriadThunder.id("v6_steady"), ASPD = MyriadThunder.id("v6_attack_speed"), MSPD = MyriadThunder.id("v6_move");

	/* ------------------------------------------------------------------ text */

	/** A lang key with its English text as the fallback. */
	public static MutableComponent tx(String key, Object... args) {
		Object[] a = new Object[args.length];
		for (int i = 0; i < args.length; i++) a[i] = args[i] instanceof String s && Lang.encoded(s) ? of(s) : args[i];
		return Component.translatableWithFallback(key, Lang.en(key), a);
	}

	/** An encoded rules string (or a plain one) as a component. */
	public static MutableComponent of(String s) {
		if (s == null) return Component.empty();
		if (!Lang.encoded(s)) return Component.literal(s);
		String[] parts = Lang.parts(s);
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) args[i - 1] = Lang.encoded(parts[i]) ? of(parts[i]) : parts[i];
		return Component.translatableWithFallback(parts[0], Lang.en(parts[0]), args);
	}

	static MutableComponent name(Ability a) { return Component.translatableWithFallback(a.key(), a.name()); }

	static void bar(ServerPlayer p, MutableComponent c, ChatFormatting f) { p.sendOverlayMessage(c.withStyle(f)); }

	/* ------------------------------------------------------------------ casting */

	/** The ability key for slot (0 to 5) was pressed; targetId is the creature under the crosshair, or -1. */
	public static void cast(ServerPlayer p, int slot, int targetId) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created || !p.isAlive() || p.isSpectator()) return;
		ServerLevel lv = p.level();
		long now = lv.getGameTime();
		PS s = ps(p);
		if (s.lastCastTick == now) return; // one cast per tick
		Rules.D d = Rules.derive(c);
		String P = Lang.NS;
		if (slot < 0 || slot >= d.abilSlots) { bar(p, of(Lang.k(P + "why.ability.slot")), ChatFormatting.RED); return; }
		String id = slot < c.abil.slots.size() ? c.abil.slots.get(slot) : null;
		Ability a = Abilities.get(id);
		if (a == null || !c.abil.known.contains(id)) { bar(p, tx(P + "cast.empty"), ChatFormatting.GRAY); return; }
		String artWhy = com.myriadthunder.world.StoryArts.whyNot(p, c, a);   // 2.4.39: a story's art may ask more
		if (artWhy != null) { bar(p, of(artWhy), ChatFormatting.RED); return; }
		long ready = s.ready.getOrDefault(id, 0L);
		double costNow = a.kind().cost() * (d.rules.contains("intent_sword") && a.id().contains("sword") ? 1 - INTENT_SWORD_COST : 1);
		boolean storm = (ready > now || c.abil.reserve + 1e-9 < costNow) && Sects.useStorm(c, id); // Storm Charge: a free Thunder Wrath
		if (storm) { bar(p, tx(P + "sig.storm.used"), ChatFormatting.YELLOW); ready = 0; }
		if (ready > now) { bar(p, tx(P + "cast.cooldown", name(a), String.format("%.1f", (ready - now) / 20.0)), ChatFormatting.GRAY); return; }
		double cost = a.kind().cost() * (d.rules.contains("intent_sword") && a.id().contains("sword") ? 1 - INTENT_SWORD_COST : 1);
		if (storm) cost = 0;
		if (c.abil.reserve + 1e-9 < cost) { bar(p, tx(P + "cast.reserve"), ChatFormatting.AQUA); return; }

		// the target: single-target kinds need one, the rest use it if there is one
		double range = a.param("range", a.kind() == Kind.STRIKE || a.kind() == Kind.ULTIMATE ? 5 : 0);
		boolean needsTarget = (a.kind() == Kind.STRIKE || a.kind() == Kind.ULTIMATE && a.param("radius", 0) <= 0) && a.param("pierce", 0) <= 0;
		LivingEntity t = pick(p, targetId, Math.max(range, a.param("radius", 0) > 0 && a.param("range", 0) > 0 ? range : 5));
		if (needsTarget && t == null) { bar(p, tx(P + "cast.notarget"), ChatFormatting.GRAY); return; }

		int mastery = c.abil.mastery.getOrDefault(id, 1);
		List<Data.Element> root = c.rootEls();
		Phase tp = t == null ? null : phaseOf(t);
		Combat.Cast cc = Combat.cast(a, root, tp, mastery, s.lastPhase, s.lastTaiji, s.lastStatus, (now - s.lastCast) / 20.0, d.rules.contains("allphase"));
		// a region master already weighs the cultivator's phase against its own on every blow
		if (t != null && Gates.sessionOfMob(t) instanceof Gates.Master) cc.mult /= cc.phaseMult;
		cc.mult *= Sects.starfall(c, a); // Starfall: the strongest slotted ability strikes again at half power

		c.abil.reserve = Math.max(0, c.abil.reserve - cost);
		double cd = Abilities.cooldown(a, mastery);
		if (!storm) s.ready.put(id, now + Math.round(cd * 20));
		s.lastCastTick = now;
		Motion.cast(p, id, mastery);   // 2.5.1.14: the body's move, seen by all

		double atk = Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)) * (1 + 0.5 * d.pen);
		double tide = 0;
		if (cc.mult > 0 && s.tide > 0) { tide = s.tide; s.tide = 0; bar(p, tx(P + "cast.tide"), ChatFormatting.AQUA); }
		String el = Abilities.elementOf(a, root);
		// 2.5.1.11: the picture is drawn by each client from one message (FxNet); the old particles are gone
		Vec3 fxAt = a.kind() == Kind.AREA ? (a.param("range", 0) > 0 && t != null ? t.position() : p.position()) : t != null ? t.position() : p.position();
		FxNet.send(lv, "ability:" + a.id(), p, t, fxAt, d.tau, com.myriadthunder.core.fx.FxReach.mastery(mastery, Abilities.MAX_MASTERY), com.myriadthunder.core.fx.FxReach.pal(el));

		switch (a.kind()) {
			case STRIKE, ULTIMATE -> {
				if (a.param("pierce", 0) > 0) {
					for (LivingEntity x : line(p, a.param("range", 16))) hit(p, s, d, x, atk, cc, a, tide, root);
				} else if (a.param("radius", 0) > 0) {
					for (LivingEntity x : around(p, p.position(), a.param("radius", 4))) hit(p, s, d, x, atk, cc, a, tide, root);
				} else {
					hit(p, s, d, t, atk, cc, a, tide, root);
					int chain = (int) a.param("chain", 0);
					LivingEntity from = t;
					Set<LivingEntity> done = new HashSet<>(List.of(t));
					for (int i = 0; i < chain; i++) {
						LivingEntity next = null; double best = 36;
						for (LivingEntity x : around(p, from.position(), 6)) if (!done.contains(x) && x.distanceToSqr(from) < best) { best = x.distanceToSqr(from); next = x; }
						if (next == null) break;
						Combat.Cast weaker = copy(cc, cc.mult * 0.7);
						hit(p, s, d, next, atk, weaker, a, 0, root);
						FxNet.send(lv, "chain:" + a.id(), from, next, next.position(), d.tau, com.myriadthunder.core.fx.FxReach.mastery(mastery, Abilities.MAX_MASTERY), i + 1);   // 2.5.1.11
						done.add(next); from = next;
					}
					if (a.param("pull", 0) > 0 && t.isAlive()) pull(t, p.position(), 0.9);
				}
			}
			case AREA -> {
				Vec3 at = a.param("range", 0) > 0 && t != null ? t.position() : p.position();
				double r = a.param("radius", 4);
				for (LivingEntity x : around(p, at, r)) {
					hit(p, s, d, x, atk, cc, a, tide, root);
					if (a.param("pull", 0) > 0) pull(x, at, 0.6);
					if (a.param("lift", 0) > 0) { x.setDeltaMovement(x.getDeltaMovement().add(0, 0.9, 0)); x.syncVelocity = true; }
					if (a.param("weaken", 0) > 0) x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1), p);
					tide = 0;
				}
			}
			case MOVEMENT -> {
				Vec3 look = p.getLookAngle();
				double dist = a.param("dist", 6);
				Vec3 flat = new Vec3(look.x, 0, look.z);
				if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
				flat = flat.normalize().scale(dist / 5.5);
				p.setDeltaMovement(flat.x, Math.max(0.3, look.y * dist / 8), flat.z);
				p.syncVelocity = true;
				p.resetFallDistance();
				if (a.param("glide", 0) > 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false), p);
				if (cc.mult > 0) { s.dashTicks = 14; s.dashMult = cc.mult; s.dashStatus = cc.status; s.dashAbility = a; s.dashHit.clear(); }
			}
			case WARD, BUFF -> {}
		}
		com.myriadthunder.world.StoryArts.after(p, c, a, t);   // 2.4.39: a story art's work and price
		buffs(p, s, d, a, cc);
		if (cc.combo != null) {
			bar(p, tx(P + "cast.combo", Component.translatableWithFallback(cc.combo.key(), cc.combo.name())), ChatFormatting.GOLD);
			FxNet.send(lv, "combo:" + cc.combo.id(), p, t == null ? p : t, null, d.tau, 1, 0);   // 2.5.1.11
			ServerPlayNetworking.send(p, new Net.Event("v6_combo", Abilities.COMBOS.indexOf(cc.combo), 0, 0));
		}
		s.lastPhase = cc.phase; s.lastTaiji = a.taiji(); s.lastStatus = cc.status; s.lastCast = now;
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), sound(a), SoundSource.PLAYERS, 0.7f, 1.0f + 0.1f * (float) ServerLogic.RNG.nextGaussian());
		int before = c.abil.mastery.getOrDefault(id, 1);
		Rules.castUsed(c, id, ServerLogic.env(p));
		if (c.abil.mastery.getOrDefault(id, 1) > before) ServerLogic.applyStats(p, c);
		ServerPlayNetworking.send(p, new Net.Event("v6_cast", slot, 0, cd));
		sendState(p, true);
	}

	static Combat.Cast copy(Combat.Cast cc, double mult) {
		Combat.Cast n = new Combat.Cast();
		n.a = cc.a; n.phase = cc.phase; n.mult = mult; n.phaseMult = cc.phaseMult; n.status = cc.status; n.stacks = cc.stacks; n.longer = cc.longer;
		return n;
	}

	static net.minecraft.sounds.SoundEvent sound(Ability a) {
		return switch (a.kind()) {
			case WARD -> SoundEvents.AMETHYST_BLOCK_RESONATE;
			case BUFF -> SoundEvents.BEACON_POWER_SELECT;
			case MOVEMENT -> SoundEvents.BREEZE_JUMP;
			case ULTIMATE -> SoundEvents.LIGHTNING_BOLT_THUNDER;
			default -> SoundEvents.PLAYER_ATTACK_SWEEP;
		};
	}

	/** One target struck by a cast. */
	static void hit(ServerPlayer p, PS s, Rules.D d, LivingEntity t, double atk, Combat.Cast cc, Ability a, double tide, List<Data.Element> root) {
		if (t == null || !t.isAlive()) return;
		ServerLevel lv = p.level();
		MobSt ms = MOBS.get(t);
		double m = cc.mult;
		if (a.param("frozen", 0) > 0 && ms != null && ms.st.frozen > 0) m *= a.param("frozen", 1);
		double dmg = atk * m + tide;
		if (ServerLogic.RNG.nextDouble() < d.crit + (s.critUntil > lv.getGameTime() ? s.crit : 0)) dmg *= d.cdmg;
		if (dmg > 0) {
			applying = true; lastAbility = a;
			try {
				DamagePipeline.ready(t);
				t.hurtServer(lv, lv.damageSources().playerAttack(p), (float) dmg);
			} finally { applying = false; lastAbility = null; }
		}
		if (a.param("heal", 0) > 0 && a.kind() != Kind.BUFF) p.heal((float) (p.getMaxHealth() * a.param("heal", 0)));
		if (cc.status != null) status(p, t, cc.status, Math.max(1, cc.stacks), cc.longer, atk);
		if (cc.comboStatus != null) status(p, t, cc.comboStatus, 1, cc.longer, atk);
	}

	/** Put a status on a creature (players are not given statuses in this release). */
	public static void status(ServerPlayer by, LivingEntity t, String id, int n, boolean longer, double power) {
		if (t instanceof Player || !t.isAlive() || Status.get(id) == null) return;
		// realm pressure: a foe above you shrugs off statuses as often as it presses you, and across the gulf always
		double press = Gates.pressOf(t);
		if (t instanceof com.myriadthunder.creature.Npc npc && !npc.temp) {
			Cultivator bc = ServerLogic.get(by);
			double gap = npc.tau - DamagePipeline.derived(by, bc).tau;
			if (Combat.gulf(gap)) press = 1;
			else press = Math.max(press, Combat.pressure(gap, DamagePipeline.derived(by, bc).pressRes));
		}
		if (Gates.gulfOf(t) || press >= 1 || (press > 0 && ServerLogic.RNG.nextDouble() < press)) return;
		MobSt ms = MOBS.computeIfAbsent(t, k -> new MobSt());
		ms.by = by.getUUID();
		ms.st.tune(DamagePipeline.derived(by, ServerLogic.get(by)).rules);
		Status.Event ev = ms.st.apply(id, n, longer, power, ServerLogic.RNG);
		ServerLevel lv = by.level();
		switch (ev) {
			case FROZEN -> {
				bar(by, tx(Lang.NS + "cast.frozen"), ChatFormatting.AQUA);
				FxNet.send(lv, "status:frozen", by, t, null, 0, 1, 0);   // 2.5.1.11
				lv.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.8f, 0.7f);
			}
			case PARALYSED -> FxNet.send(lv, "status:paralysed", by, t, null, 0, 1, 0);   // 2.5.1.11
			default -> {}
		}
		mirror(t, ms.st);
	}

	/** What the statuses mean to a creature that only knows potion effects: slow it while it is held. */
	static void mirror(LivingEntity t, Status.Set st) {
		if (st.disabled()) {
			int ticks = (int) Math.ceil(Math.max(st.frozen, st.stunned) * 20);
			t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, false, false));
		} else if (st.speedMult() < 1) {
			t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 25, 0, false, false));
		}
	}

	/* ------------------------------------------------------------------ wards and buffs */

	static void buffs(ServerPlayer p, PS s, Rules.D d, Ability a, Combat.Cast cc) {
		long now = p.level().getGameTime();
		long until = now + Math.round(a.param("dur", 6) * 20);
		if (a.param("hpcost", 0) > 0) p.setHealth(Math.max(1, p.getHealth() - (float) (p.getMaxHealth() * a.param("hpcost", 0))));
		if (a.param("absorb", 0) > 0) {
			float amt = (float) (p.getMaxHealth() * a.param("absorb", 0));
			ServerLogic.set(p, Attributes.MAX_ABSORPTION, WARD, amt, AttributeModifier.Operation.ADD_VALUE);
			p.setAbsorptionAmount(Math.max(p.getAbsorptionAmount(), amt));
			s.wardUntil = until;
		}
		if (a.param("dr", 0) > 0) { s.dr = Math.max(s.drUntil > now ? s.dr : 0, a.param("dr", 0)); s.drUntil = until; }
		if (a.param("reflect", 0) > 0) { s.reflect = a.param("reflect", 0); s.reflectUntil = until; }
		if (a.param("thorns", 0) > 0) { s.thorns = cc.status; s.thornsUntil = until; }
		if (a.param("dodge", 0) > 0) { s.dodge = a.param("dodge", 0); s.dodgeUntil = until; }
		if (a.param("regen", 0) > 0) { s.regen = a.param("regen", 0); s.regenUntil = until; }
		if (a.param("crit", 0) > 0) { s.crit = a.param("crit", 0); s.critUntil = until; }
		if (a.param("dmg", 0) > 0) { s.dmg = Math.max(s.dmgUntil > now ? s.dmg : 0, a.param("dmg", 0)); s.dmgUntil = until; }
		if (a.param("onhit", 0) > 0) { s.onhit = cc.status; s.onhitUntil = until; }
		if (a.param("steady", 0) > 0) { s.steadyUntil = until; ServerLogic.set(p, Attributes.KNOCKBACK_RESISTANCE, STEADY, 1, AttributeModifier.Operation.ADD_VALUE); }
		if (a.param("spd", 0) > 0) { s.spd = a.param("spd", 0); s.spdUntil = until; ServerLogic.set(p, Attributes.ATTACK_SPEED, ASPD, s.spd, AttributeModifier.Operation.ADD_MULTIPLIED_BASE); }
		if (a.param("move", 0) > 0) { s.move = a.param("move", 0); s.moveUntil = until; }
		if (a.kind() == Kind.BUFF && a.param("heal", 0) > 0) {
			if (a.param("dmg", 0) > 0) p.heal((float) (p.getMaxHealth() * a.param("heal", 0)));
			else { s.hot = a.param("heal", 0) / Math.max(1, a.param("dur", 5)); s.hotUntil = until; }
		}
		if (a.param("cleanse", 0) > 0) {
			List<Holder<net.minecraft.world.effect.MobEffect>> bad = new ArrayList<>();
			for (MobEffectInstance e : p.getActiveEffects()) if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) bad.add(e.getEffect());
			bad.forEach(p::removeEffect);
			p.clearFire();
		}
		if (a.kind() == Kind.BUFF && cc.status != null && a.param("radius", 0) > 0) {
			s.aura = cc.status; s.auraRadius = a.param("radius", 4); s.auraUntil = until;
			s.auraPower = Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE));
		}
		if (a.param("reveal", 0) > 0) {
			for (LivingEntity x : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(a.param("reveal", 24)), x -> x != p && x instanceof Enemy))
				x.addEffect(new MobEffectInstance(MobEffects.GLOWING, (int) (a.param("dur", 15) * 20), 0, false, false), p);
		}
		if (s.slipUntil > now || s.moveUntil > now) moveMod(p, s, now);
		s.mods = true;
	}

	static void moveMod(ServerPlayer p, PS s, long now) {
		double v = (s.moveUntil > now ? s.move : 0) + (s.slipUntil > now ? 0.05 * s.slip : 0);
		ServerLogic.set(p, Attributes.MOVEMENT_SPEED, MSPD, v, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
	}

	/* ------------------------------------------------------------------ ticking */

	public static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PS s = STATE.get(p.getUUID());
			if (s == null) continue;
			long now = p.level().getGameTime();
			if (s.dashTicks > 0) {
				s.dashTicks--;
				Cultivator c = ServerLogic.get(p);
				Rules.D d = DamagePipeline.derived(p, c);
				double atk = Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)) * (1 + 0.5 * d.pen);
				for (LivingEntity x : around(p, p.position(), 1.8)) {
					if (!s.dashHit.add(x.getId())) continue;
					Combat.Cast cc = new Combat.Cast();
					cc.a = s.dashAbility; cc.mult = s.dashMult; cc.status = s.dashStatus; cc.stacks = 1;
					hit(p, s, d, x, atk, cc, s.dashAbility, 0, c.rootEls());
				}
			}
			if (s.mods && now % 5 == 0) expire(p, s, now);
			if (now % 5 == 0) sendState(p, false);
		}
		DamagePipeline.tick(server);   // statuses of creatures run down a few creatures a tick
		if (server.getTickCount() % 20 == 0) second(server);
	}

	static void expire(ServerPlayer p, PS s, long now) {
		boolean any = false;
		if (s.wardUntil > 0 && s.wardUntil <= now) {
			s.wardUntil = 0;
			ServerLogic.set(p, Attributes.MAX_ABSORPTION, WARD, 0, AttributeModifier.Operation.ADD_VALUE);
			p.setAbsorptionAmount(Math.min(p.getAbsorptionAmount(), p.getMaxAbsorption()));
		} else if (s.wardUntil > now) any = true;
		if (s.steadyUntil > 0 && s.steadyUntil <= now) { s.steadyUntil = 0; ServerLogic.set(p, Attributes.KNOCKBACK_RESISTANCE, STEADY, 0, AttributeModifier.Operation.ADD_VALUE); } else if (s.steadyUntil > now) any = true;
		if (s.spdUntil > 0 && s.spdUntil <= now) { s.spdUntil = 0; ServerLogic.set(p, Attributes.ATTACK_SPEED, ASPD, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE); } else if (s.spdUntil > now) any = true;
		if (s.moveUntil > 0 && s.moveUntil <= now || s.slipUntil > 0 && s.slipUntil <= now) {
			if (s.moveUntil <= now) s.moveUntil = 0;
			if (s.slipUntil <= now) { s.slipUntil = 0; s.slip = 0; }
			moveMod(p, s, now);
		}
		if (s.moveUntil > now || s.slipUntil > now) any = true;
		for (long u : new long[]{s.dmgUntil, s.drUntil, s.reflectUntil, s.critUntil, s.dodgeUntil, s.regenUntil, s.hotUntil, s.thornsUntil, s.onhitUntil, s.auraUntil}) if (u > now) any = true;
		s.mods = any;
	}

	/**
	 * One creature's statuses run down by dt seconds: damage over time, drain, and the look of it. True when it
	 * carries none any more or is gone. Called by {@link DamagePipeline#statuses}, a few creatures a tick.
	 */
	static boolean creature(MinecraftServer server, LivingEntity t, MobSt ms, double dt) {
		if (t.isRemoved() || !t.isAlive()) return true;
		double dot = ms.st.tick(dt);
		ServerPlayer by = ms.by == null ? null : server.getPlayerList().getPlayer(ms.by);
		if (dot > 0 && t.level() instanceof ServerLevel lv) {
			applying = true; ticking = true;
			try {
				DamagePipeline.ready(t);
				DamageSource src = by != null && by.level() == lv ? lv.damageSources().indirectMagic(by, by) : lv.damageSources().magic();
				t.hurtServer(lv, src, (float) dot);
			} finally { applying = false; ticking = false; }
		}
		if (ms.st.lastDrain > 0 && t.level() instanceof ServerLevel lv) {
			applying = true; ticking = true;
			try {
				DamagePipeline.ready(t);
				t.hurtServer(lv, by != null && by.level() == lv ? lv.damageSources().indirectMagic(by, by) : lv.damageSources().magic(), (float) (t.getMaxHealth() * ms.st.lastDrain));
			} finally { applying = false; ticking = false; }
		}
		if (!ms.st.seal.isEmpty() && t.level() instanceof ServerLevel lv)
			lv.sendParticles(new DustParticleOptions(0xe8c060, 0.8f), t.getX(), t.getY() + t.getBbHeight() * 0.8, t.getZ(), 3, t.getBbWidth() * 0.3, 0.2, t.getBbWidth() * 0.3, 0.01);
		if (t.level() instanceof ServerLevel lv) for (String id : ms.st.on.keySet()) {
			Status.Def d = Status.get(id);
			ParticleOptions o = d.el() == null ? new DustParticleOptions(0x5fbf3a, 1.0f) : particle("fx_" + d.el().id() + "_aura");
			if (o != null) lv.sendParticles(o, t.getX(), t.getY() + t.getBbHeight() * 0.7, t.getZ(), 2, t.getBbWidth() * 0.4, t.getBbHeight() * 0.3, t.getBbWidth() * 0.4, 0.01);
		}
		if (ms.st.isEmpty()) return true;
		mirror(t, ms.st);
		return false;
	}

	/** Once a second, for players: auras and heals over time. */
	static void second(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PS s = STATE.get(p.getUUID());
			if (s == null) continue;
			long now = p.level().getGameTime();
			if (s.regenUntil > now) p.heal((float) (p.getMaxHealth() * s.regen));
			if (s.hotUntil > now) p.heal((float) (p.getMaxHealth() * s.hot));
			if (s.auraUntil > now) {
				for (LivingEntity x : around(p, p.position(), s.auraRadius)) status(p, x, s.aura, 1, false, s.auraPower);
				ParticleOptions o = particle("fx_fire_aura");
				if (o != null) p.level().sendParticles(o, p.getX(), p.getY() + 0.5, p.getZ(), 8, s.auraRadius * 0.5, 0.3, s.auraRadius * 0.5, 0.01);
			}
		}
	}

	/* ------------------------------------------------------------------ the rules of a blow (called by CombatHooks) */

	/** A blow is about to land: the v6 multipliers. Returns the damage to use. */
	public static float onHurt(LivingEntity target, ServerLevel level, DamageSource src, float amount) {
		if (ticking || amount <= 0) return amount;
		Entity atk = src.getEntity();
		long now = level.getGameTime();
		// a creature held by Entangle or Chill strikes slower: its blows weigh less
		if (atk instanceof LivingEntity a && !(a instanceof Player) && MOBS.get(a) instanceof MobSt ms) amount *= (float) (ms.st.speedMult() * ms.st.outMult());
		// the cultivator's blow, by hand or by cast
		if (atk instanceof ServerPlayer p && target != p) {
			Cultivator c = ServerLogic.get(p);
			if (c.created) {
				PS s = ps(p);
				Rules.D d = DamagePipeline.derived(p, c);
				double m = 1;
				if (now - s.lastFight > 200) s.fightStart = now;
				s.lastFight = now;
				s.hits++;
				if (d.rules.contains("edge") && s.hits % 5 == 0) { m *= d.cdmg; bar(p, tx(Lang.NS + "cast.edge"), ChatFormatting.YELLOW); }
				if (d.rules.contains("growth")) m *= 1 + Math.min(0.40, 0.02 * Math.floor((now - s.fightStart) / 100.0));
				if (s.dmgUntil > now) m *= 1 + s.dmg;
				m *= DamagePipeline.burst(p, c); // Blood Essence Pill or a sect talisman
				MobSt ms = MOBS.get(target);
				if (ms != null) {
					m *= 1 + 0.025 * ms.st.stacks("sunder");
					boolean shatter = d.rules.contains("shatter") && ms.st.shatterReady && ms.st.frozen > 0;
					m *= ms.st.hitMult(d.rules.contains("shatter"));
					if (shatter) bar(p, tx(Lang.NS + "cast.shatter"), ChatFormatting.AQUA);
				}
				amount *= (float) m;
				com.myriadthunder.world.StoryArts.drink(p, amount);   // 2.4.41: Crimson Eclipse
				double pa = Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE));
				if (s.onhitUntil > now && s.onhit != null) status(p, target, s.onhit, 1, false, pa);
				// sect mechanics on the cultivator's blow (release 2.4.5)
				if (d.rules.contains("mech_poison")) status(p, target, "poison", 1, false, pa);
				if (d.rules.contains("mech_soul")) {
					float soul = amount * (float) Sects.SOUL_STRIKE; // straight to health, past every shield
					if (target.getHealth() > soul + 1) { target.setHealth(target.getHealth() - soul); amount -= soul; }
				}
				if (d.rules.contains("mech_sword") && !applying && ++s.swordIntent >= Sects.SWORD_INTENT) {
					s.swordIntent = 0;
					bar(p, tx(Lang.NS + "sig.sword.rain"), ChatFormatting.WHITE);
					applying = true;
					try {
						for (LivingEntity x : around(p, target.position(), 4)) {
							DamagePipeline.ready(x);
							x.hurtServer(level, level.damageSources().playerAttack(p), (float) (3 * pa * m));
						}
					} finally { applying = false; }
					level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 2, target.getZ(), 40, 2, 1, 2, 0.4);
				}
			}
		}
		// a blow on the cultivator
		if (target instanceof ServerPlayer p && atk instanceof LivingEntity a && a != p) {
			Cultivator c = ServerLogic.get(p);
			if (c.created) {
				PS s = ps(p);
				Rules.D d = DamagePipeline.derived(p, c);
				if (s.drUntil > now) amount *= (float) (1 - s.dr);
				if (d.rules.contains("tide")) s.tide = Math.min(p.getMaxHealth(), s.tide + 0.2 * amount);
				if (s.reflectUntil > now && !applying) {
					applying = true;
					try { DamagePipeline.ready(a); a.hurtServer(level, level.damageSources().thorns(p), amount * (float) s.reflect); } finally { applying = false; }
				}
				if (s.thornsUntil > now && s.thorns != null) status(p, a, s.thorns, 1, false, Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)));
				if (d.rules.contains("mech_taijisword") && !applying) { // Reversal: a fifth turns back on the attacker
					applying = true;
					try { DamagePipeline.ready(a); a.hurtServer(level, level.damageSources().thorns(p), amount * (float) Sects.REVERSAL); } finally { applying = false; }
				}
				if (now - s.lastFight > 200) s.fightStart = now; // a fight begins with whoever strikes first (Growth counts from there)
				s.lastFight = now;
			}
		}
		if (!Hooks.DAMAGE.isEmpty()) {
			LivingEntity a = atk instanceof LivingEntity l ? l : null;
			Hooks.fire(new Hooks.DamageEvent(a == null ? null : a.getUUID(), target.getUUID(), a instanceof Player, target instanceof Player,
				BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString(), null, null, null, 0, amount,
				level.dimension().identifier().toString(), target.getX(), target.getY(), target.getZ()));
		}
		return amount;
	}

	/** May this blow land at all? A frozen or stunned creature cannot strike, a staggered one loses its next blow, and the cultivator's ward may slip it. */
	public static boolean allow(LivingEntity target, DamageSource src) {
		Entity atk = src.getEntity();
		if (atk instanceof LivingEntity a && !(a instanceof Player) && src.getDirectEntity() == a && MOBS.get(a) instanceof MobSt ms) {
			if (ms.st.disabled()) return false;
			if (ms.st.misses(ServerLogic.RNG)) {
				if (a.level() instanceof ServerLevel lv) lv.sendParticles(ParticleTypes.SMOKE, a.getX(), a.getY() + a.getBbHeight(), a.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
				return false;
			}
			if (ms.st.consumeStagger()) {
				if (a.level() instanceof ServerLevel lv) lv.sendParticles(ParticleTypes.CRIT, a.getX(), a.getY() + a.getBbHeight(), a.getZ(), 8, 0.3, 0.2, 0.3, 0.1);
				if (target instanceof ServerPlayer p) bar(p, tx(Lang.NS + "cast.staggered"), ChatFormatting.YELLOW);
				return false;
			}
		}
		if (target instanceof ServerPlayer p && atk instanceof LivingEntity a && a != p) {
			PS s = STATE.get(p.getUUID());
			long now = p.level().getGameTime();
			if (s != null && s.dodgeUntil > now && ServerLogic.RNG.nextDouble() < s.dodge) { dodged(p); return false; }
		}
		return true;
	}

	/** The cultivator slipped a blow: Slipstream quickens them. */
	public static void dodged(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created || !DamagePipeline.derived(p, c).rules.contains("slipstream")) return;
		PS s = ps(p);
		long now = p.level().getGameTime();
		s.slip = Math.min(5, (s.slipUntil > now ? s.slip : 0) + 1);
		s.slipUntil = now + (DamagePipeline.derived(p, c).rules.contains("slip8") ? 160 : 100);
		s.mods = true;
		moveMod(p, s, now);
	}

	/** Blade Intent: the blow carries on into the nearest other foe. */
	static void cleave(ServerPlayer p, ServerLevel lv, LivingEntity first, float dmg) {
		LivingEntity next = null; double best = 9;
		for (LivingEntity x : around(p, first.position(), 3)) {
			if (x == first) continue;
			double d2 = x.distanceToSqr(first);
			if (d2 < best) { best = d2; next = x; }
		}
		if (next == null || dmg <= 0) return;
		applying = true;
		try { DamagePipeline.ready(next); next.hurtServer(lv, lv.damageSources().playerAttack(p), dmg); } finally { applying = false; }
		lv.sendParticles(ParticleTypes.SWEEP_ATTACK, next.getX(), next.getY() + next.getBbHeight() * 0.5, next.getZ(), 1, 0, 0, 0, 0);
	}

	/* ------------------------------------------------------------------ point strikes (contents section 8) */

	/**
	 * The point strike key: a touch to the region aimed at, on the creature in front or on a pressure dummy. The server
	 * checks that the region is fully open, the cooldown, the reserve and the reach; the client only names a region.
	 */
	public static void strike(ServerPlayer p, int targetId, int region) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created || !p.isAlive() || p.isSpectator()) return;
		String P = Lang.NS;
		if (region < 0 || region >= Points.REGIONS.length) region = c.strikeRegion;
		if (region < 0) { bar(p, tx(P + "points.none"), ChatFormatting.GRAY); return; }
		Rules.D d = Rules.derive(c);
		Points.Region r = Points.REGIONS[region];
		if (!d.rules.contains("strike_" + r.id())) { bar(p, of(Lang.k(P + "why.points.aim")), ChatFormatting.RED); return; }
		ServerLevel lv = p.level();
		long now = lv.getGameTime();
		PS s = ps(p);
		if (s.strikeReady > now) { bar(p, tx(P + "points.cooldown", String.format("%.1f", (s.strikeReady - now) / 20.0)), ChatFormatting.GRAY); return; }
		if (c.abil.reserve + 1e-9 < Points.STRIKE_COST) { bar(p, tx(P + "cast.reserve"), ChatFormatting.AQUA); return; }
		Component region_ = Component.translatableWithFallback(r.key(), r.name()), what = Component.translatableWithFallback(r.key() + ".strike", r.strikeText());
		LivingEntity t = pick(p, targetId, Points.REACH);
		if (t == null) {
			// a pressure dummy takes the strike and shows what it would do
			HitResult hr = p.pick(Points.REACH, 0, false);
			if (hr instanceof BlockHitResult bh && hr.getType() == HitResult.Type.BLOCK && lv.getBlockState(bh.getBlockPos()).is(V6Wares.PRESSURE_DUMMY)) {
				s.strikeReady = now + Math.round(Points.STRIKE_CD * 20 / 2);
				Motion.send(p, "point_strike", 1);   // 2.5.1.14
				Vec3 at = Vec3.atCenterOf(bh.getBlockPos());
				FxNet.send(lv, "point:" + r.id(), p, null, at, d.tau, 1, region);   // 2.5.1.11
				lv.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.9f, 1.3f);
				bar(p, tx(P + "points.dummy", tx(P + "points.struck", region_, what)), ChatFormatting.GOLD);
				return;
			}
			bar(p, tx(P + "cast.notarget"), ChatFormatting.GRAY);
			return;
		}
		s.strikeReady = now + Math.round(Points.STRIKE_CD * 20);
		Motion.send(p, "point_strike", 1);   // 2.5.1.14
		c.abil.reserve = Math.max(0, c.abil.reserve - Points.STRIKE_COST);
		double atk = Math.max(1, p.getAttributeValue(Attributes.ATTACK_DAMAGE)) * (1 + 0.5 * d.pen);
		applying = true;
		try { DamagePipeline.ready(t); t.hurtServer(lv, lv.damageSources().playerAttack(p), (float) (atk * Points.STRIKE_MULT)); } finally { applying = false; }
		if (t.isAlive()) {
			MobSt ms = MOBS.computeIfAbsent(t, k -> new MobSt());
			ms.by = p.getUUID();
			boolean boss = Gates.sessionOfMob(t) instanceof Gates.Master || boss(t);
			ms.st.strike(r.strike(), r.strikeSec(), boss);
			mirror(t, ms.st);
		}
		FxNet.send(lv, "point:" + r.id(), p, t, null, d.tau, 1, region);   // 2.5.1.11
		lv.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9f, 1.4f);
		bar(p, tx(P + "points.struck", region_, what), ChatFormatting.GOLD);
		sendState(p, true);
	}

	/** A boss of the vanilla world: a stun holds it for half a second only. */
	static boolean boss(LivingEntity t) {
		var ty = t.getType();
		return ty == net.minecraft.world.entity.EntityTypes.WITHER || ty == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON
			|| ty == net.minecraft.world.entity.EntityTypes.WARDEN || ty == net.minecraft.world.entity.EntityTypes.ELDER_GUARDIAN;
	}

	/* ------------------------------------------------------------------ targets */

	/** The creature the cultivator aims at: the client's hint if it holds, else the best in front within reach. */
	static LivingEntity pick(ServerPlayer p, int hint, double range) {
		ServerLevel lv = p.level();
		if (hint >= 0 && lv.getEntity(hint) instanceof LivingEntity le && aimable(p, le, range)) return le;
		LivingEntity best = null; double bestDot = 0.9;
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		for (LivingEntity x : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range + 1), x -> aimable(p, x, range))) {
			Vec3 to = x.position().add(0, x.getBbHeight() * 0.5, 0).subtract(eye).normalize();
			double dot = to.dot(look);
			if (dot > bestDot) { bestDot = dot; best = x; }
		}
		return best;
	}

	static boolean aimable(ServerPlayer p, LivingEntity x, double range) {
		if (x == p || !x.isAlive() || x instanceof Player || x.isInvulnerable()) return false;
		if (x.distanceTo(p) > range + x.getBbWidth() + 1.0) return false;
		Vec3 to = x.position().add(0, x.getBbHeight() * 0.5, 0).subtract(p.getEyePosition());
		if (to.lengthSqr() > 4 && to.normalize().dot(p.getLookAngle()) < 0.5) return false;
		return p.hasLineOfSight(x);
	}

	/** Foes around a point: hostile creatures, creatures fighting the cultivator, and gate foes. Never players, pets or townsfolk. */
	static List<LivingEntity> around(ServerPlayer p, Vec3 at, double r) {
		AABB box = new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r);
		return p.level().getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive() && foe(p, x) && x.position().distanceToSqr(at) <= r * r + 1);
	}

	static boolean foe(ServerPlayer p, LivingEntity x) {
		if (x instanceof Player || x.isInvulnerable()) return false;
		if (Gates.sessionOfMob(x) != null) return true;
		if (x instanceof com.myriadthunder.creature.Npc) return false;
		if (x instanceof Enemy) return true;
		return x instanceof Mob m && m.getTarget() == p;
	}

	/** Foes in a line from the eyes, for lances that pierce. */
	static List<LivingEntity> line(ServerPlayer p, double range) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		List<LivingEntity> out = new ArrayList<>();
		for (LivingEntity x : around(p, eye.add(look.scale(range / 2)), range / 2 + 1)) {
			Vec3 c = x.position().add(0, x.getBbHeight() * 0.5, 0).subtract(eye);
			double along = c.dot(look);
			if (along < 0 || along > range) continue;
			if (c.subtract(look.scale(along)).length() <= 1.2 + x.getBbWidth() * 0.5 && p.hasLineOfSight(x)) out.add(x);
		}
		ServerLevel lv = p.level();
		for (double k = 1; k < range; k += 0.8) lv.sendParticles(ParticleTypes.SWEEP_ATTACK, eye.x + look.x * k, eye.y + look.y * k - 0.2, eye.z + look.z * k, 1, 0, 0, 0, 0);
		return out;
	}

	static void pull(LivingEntity x, Vec3 to, double strength) {
		Vec3 d = to.subtract(x.position());
		if (d.lengthSqr() < 1) return;
		d = d.normalize().scale(strength);
		x.setDeltaMovement(d.x, 0.25, d.z);
		x.syncVelocity = true;
	}

	/** The phase of a creature: a region master's own, else by its kind. */
	public static Phase phaseOf(LivingEntity t) {
		if (Gates.sessionOfMob(t) instanceof Gates.Master m) return m.M.el().phase;
		return Combat.phaseOfMob(BuiltInRegistries.ENTITY_TYPE.getKey(t.getType()).toString());
	}

	/* ------------------------------------------------------------------ particles */

	static ParticleOptions particle(String id) { return V6Particles.get(id); }

	/* ------------------------------------------------------------------ the HUD's share */

	/**
	 * Cooldowns, reserve and the statuses on the creature the cultivator looks at, as one short line:
	 * "cds|target id|target statuses". cds: tenths of a second left for each slot.
	 */
	static void sendState(ServerPlayer p, boolean force) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		PS s = ps(p);
		long now = p.level().getGameTime();
		StringBuilder cds = new StringBuilder();
		for (int i = 0; i < Abilities.MAX_SLOTS; i++) {
			String id = i < c.abil.slots.size() ? c.abil.slots.get(i) : null;
			long left = id == null ? 0 : Math.max(0, s.ready.getOrDefault(id, 0L) - now);
			if (i > 0) cds.append(',');
			cds.append(left / 2);
			if (id != null && left > 0) cds.append('/').append(Math.round(Abilities.cooldown(Abilities.get(id), c.abil.mastery.getOrDefault(id, 1)) * 10));
		}
		LivingEntity t = looked(p);
		MobSt ms = t == null ? null : MOBS.get(t);
		String st = ms == null ? "" : ms.st.pack();
		long sl = Math.max(0, s.strikeReady - now);
		String line = cds + "|" + (t == null ? -1 : t.getId()) + "|" + st + "|" + Math.round(c.abil.reserve * 1000) + "|" + (sl / 2) + (sl > 0 ? "/" + Math.round(Points.STRIKE_CD * 10) : "");
		if (!force && line.equals(s.lastState)) return;
		s.lastState = line;
		ServerPlayNetworking.send(p, new Net.V6State(line));
	}

	/** The statused creature under the cultivator's gaze, if any. */
	static LivingEntity looked(ServerPlayer p) {
		if (MOBS.isEmpty()) return null;
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		LivingEntity best = null; double bestDot = 0.97;
		for (LivingEntity x : MOBS.keySet()) {
			if (x.level() != p.level() || !x.isAlive() || x.distanceToSqr(p) > 24 * 24) continue;
			Vec3 to = x.position().add(0, x.getBbHeight() * 0.5, 0).subtract(eye).normalize();
			double dot = to.dot(look);
			if (dot > bestDot) { bestDot = dot; best = x; }
		}
		return best;
	}

	/** The sect a treasure item belongs to, or null if the stack is no sect treasure. */
	public static String treasureOf(ItemStack stack) {
		for (var e : V6Wares.TREASURE.entrySet()) if (stack.is(e.getValue())) return e.getKey();
		return null;
	}

	/* ------------------------------------------------------------------ items: scrolls, fragments and the Blood Essence Pill */

	public static InteractionResult useItem(Player player, Level level, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.isEmpty()) return InteractionResult.PASS;
		String treasure = treasureOf(stack);
		if (treasure != null) {
			if (!level.isClientSide() && player instanceof ServerPlayer p) ServerLogic.say(p, Sects.tip(ServerLogic.get(p), treasure));
			return InteractionResult.SUCCESS;
		}
		boolean ours = stack.is(V6Wares.METHOD_SCROLL) || stack.is(V6Wares.ABILITY_SCROLL) || stack.is(V6Wares.METHOD_FRAGMENT) || stack.is(V6Wares.BLOOD_ESSENCE_PILL)
			|| stack.is(V6Wares.BODY_TEMPERING_PILL) || stack.is(V6Wares.BLOODLINE_AWAKENING_PILL) || stack.is(V6Wares.SECT_TALISMAN);
		if (!ours) return InteractionResult.PASS;
		if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
		Cultivator c = ServerLogic.get(p);
		String P = Lang.NS;
		if (!c.created) { ServerLogic.say(p, "Begin your cultivation first (press K)."); return InteractionResult.FAIL; }
		String why = null;
		if (stack.is(V6Wares.METHOD_SCROLL)) {
			String id = stack.get(V6Wares.METHOD);
			if (id == null) id = randomMethod(c, ModContent.grade(stack));
			Methods.Method m = Methods.get(id);
			if (m == null) why = Lang.k(P + "item.unknown_method");
			else if ((why = Methods.whyNotLearn(c, m)) == null) {
				Methods.learn(c, id);
				String not = Methods.whyNot(c, m);
				p.sendSystemMessage(tx(P + "cast.method", Component.translatableWithFallback(m.key(), m.name())).withStyle(ChatFormatting.GOLD));
				if (not != null) p.sendSystemMessage(of(not).withStyle(ChatFormatting.GRAY));
			}
		} else if (stack.is(V6Wares.ABILITY_SCROLL)) {
			String id = stack.get(V6Wares.ABILITY);
			if (id == null) id = randomAbility(c);
			Ability a = Abilities.get(id);
			if (a == null) why = Lang.k(P + "item.unknown_method");
			else if ((why = Rules.whyNotAbility(c, a)) == null) Rules.learnAbility(c, id, ServerLogic.env(p));
		} else if (stack.is(V6Wares.METHOD_FRAGMENT)) {
			String id = stack.get(V6Wares.METHOD);
			Methods.Method m = Methods.get(id);
			if (m == null) why = Lang.k(P + "item.unknown_method");
			else if (c.methods.known.containsKey(id)) why = Lang.k(P + "why.method.known");
			else {
				boolean done = Methods.addFragment(c, id);
				if (done) p.sendSystemMessage(tx(P + "cast.method", Component.translatableWithFallback(m.key(), m.name())).withStyle(ChatFormatting.GOLD));
				else bar(p, tx(P + "cast.fragment", Component.translatableWithFallback(m.key(), m.name()), String.valueOf(c.methods.frags.getOrDefault(id, 0))), ChatFormatting.GOLD);
			}
		} else if (stack.is(V6Wares.BLOOD_ESSENCE_PILL)) {
			Rules.bloodEssence(c);
			bar(p, tx(P + "item.blood_essence.done"), ChatFormatting.DARK_RED);
			p.level().sendParticles(new DustParticleOptions(0xb01818, 1.4f), p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.7, 0.4, 0.02);
		}
		else if (stack.is(V6Wares.SECT_TALISMAN)) {
			int g = Math.max(0, Math.min(4, ModContent.grade(stack)));
			why = Rules.talisman(c, g, stack.get(V6Wares.SECT));
			if (why == null) {
				bar(p, tx(P + "item.talisman.done", String.valueOf(Math.round((Rules.talismanMult(g) - 1) * 100)), String.valueOf((int) Rules.TALISMAN_SEC)), ChatFormatting.GOLD);
				p.level().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.6);
			}
		}
		else if (stack.is(V6Wares.BLOODLINE_AWAKENING_PILL)) {
			Physiques.Phys body = Physiques.get(c.phys);
			if (!c.physDormant || body == null) why = Lang.k(P + "why.physique.awake");
			else {
				Physiques.awaken(c);
				body = Physiques.get(c.phys);
				p.sendSystemMessage(tx(P + "physique.awake", Component.translatableWithFallback(body.key(), body.name())).withStyle(ChatFormatting.LIGHT_PURPLE));
				p.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.2);
			}
		} else if (stack.is(V6Wares.BODY_TEMPERING_PILL)) {
			int g = Math.max(1, ModContent.grade(stack));
			if (Physiques.get(c.phys) == null || c.physDormant) why = Lang.k(P + "why.physique.temper.dormant");
			else if (Physiques.purity(c) >= Physiques.MAX_PURITY) why = Lang.k(P + "why.physique.temper.max");
			else {
				boolean up = Physiques.addPurity(c, Physiques.TEMPER_PILL + Physiques.TEMPER_GRADE * (g - 1));
				bar(p, up ? tx(P + "physique.purity", String.valueOf(Physiques.purity(c))) : tx(P + "item.temper.done"), ChatFormatting.LIGHT_PURPLE);
				p.level().sendParticles(new DustParticleOptions(0xd8b4ff, 1.2f), p.getX(), p.getY() + 1, p.getZ(), 24, 0.4, 0.7, 0.4, 0.02);
			}
		}
		if (why != null) { bar(p, of(why), ChatFormatting.RED); return InteractionResult.FAIL; }
		MotionUse.item(p, stack);   // 2.5.1.14 and 2.5.1.15: a talisman thrown, a pill swallowed
		if (!p.isCreative()) stack.shrink(1);
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.0f);
		ServerLogic.applyStats(p, c);
		ServerLogic.sendView(p, true);
		return InteractionResult.SUCCESS;
	}

	/** A scroll with no method written on it: one of its grade this cultivator can practise and does not know. */
	static String randomMethod(Cultivator c, int grade) {
		List<String> open = new ArrayList<>();
		for (Methods.Method m : Methods.all()) if (m.grade() == grade && m.reqSect() == null && !c.methods.known.containsKey(m.id()) && Methods.whyNot(c, m) == null && !m.taiji()) open.add(m.id());
		return open.isEmpty() ? null : open.get(ServerLogic.RNG.nextInt(open.size()));
	}

	static String randomAbility(Cultivator c) {
		List<String> open = new ArrayList<>();
		List<Data.Element> root = c.rootEls();
		for (Ability a : Abilities.ALL.values()) {
			if (c.abil.known.contains(a.id()) || a.taiji() || a.id().startsWith("story_")) continue;   // a story's art is taught only by its story
			if (a.martial() ? !c.path().martial() : a.el() != null && !root.contains(a.el())) continue;
			open.add(a.id());
		}
		return open.isEmpty() ? null : open.get(ServerLogic.RNG.nextInt(open.size()));
	}

	/** Region masters leave a fragment of one of their methods. */
	public static void masterFragment(ServerPlayer p, int tier) {
		Cultivator c = ServerLogic.get(p);
		String id = Methods.fragmentFor(c, tier, ServerLogic.RNG);
		if (id != null) ServerLogic.give(p, V6Wares.fragment(id, 1));
	}

	static double attr(LivingEntity e, Holder<Attribute> a) { return e.getAttributes().hasAttribute(a) ? e.getAttributeValue(a) : 0; }
}
