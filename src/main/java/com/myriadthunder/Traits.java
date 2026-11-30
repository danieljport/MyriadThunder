package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Element;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.core.TraitText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * 2.4.27 (Daniel 2026-11-19, as he wrote them): what a cultivator's root and path give the body, and what the high
 * realms free it from. Realm is the floor of tau (0 Qi Gathering, 1 Qi Refining, 2 Qi Building, 3 Core Formation,
 * 4 Nascent Soul). The numbers marked † are Opus's.
 * <ul>
 * <li>Breath for everyone: a breath lasts Data.BREATH times as long (none needed from Nascent Soul; a water root is a level ahead).</li>
 * <li>Fire: fire does not burn; from Core Formation lava does not either (†).</li>
 * <li>Ice: water freezes underfoot; foes nearby are slowed by the realms between you (†); powder snow does not chill.</li>
 * <li>Earth: less knockback and faster digging, growing with realm (†).</li>
 * <li>Wind: a slow fall (crouch to drop); faster flight, growing with realm (in ServerLogic, †).</li>
 * <li>Lightning: twice the damage dealt to, and half the damage taken from, the undead and spirits; Lightning Step known from the start (†).</li>
 * <li>Wood: heals in sunlight; crops nearby grow faster (†).</li>
 * <li>Martial path: knockback resistance (†); the extra slots come with spiritual storage (2.4.31).</li>
 * <li>Demonic path (a member of an unorthodox sect, †): night vision and lifesteal; orthodox sects' guards keep you out of their outer courts.</li>
 * <li>High realms: no hunger from Core Formation (Data.HUNGER), no need of sleep from Nascent Soul (no phantoms).</li>
 * </ul>
 */
public final class Traits {
	private Traits() {}

	static final Identifier KB_EARTH = MyriadThunder.id("trait_earth_knockback"), KB_MARTIAL = MyriadThunder.id("trait_martial_knockback"), DIG = MyriadThunder.id("trait_earth_dig"), DIG_REALM = MyriadThunder.id("realm_dig");

	/** Per player: the fraction of a breath given back, carried between ticks. */
	static final java.util.Map<java.util.UUID, double[]> BREATH = new java.util.HashMap<>();

	public static void clear() { BREATH.clear(); }

	/** The share of a blow the demonic path heals by (†). */
	public static final float LIFESTEAL = 0.08f;

	static int realm(Rules.D d) { return (int) Math.floor(Math.max(0, d.tau)); }

	public static void tick(MinecraftServer server) {
		int tc = server.getTickCount();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (p.isSpectator() || !p.isAlive()) continue;
			Cultivator c = ServerLogic.get(p);
			if (c == null || !c.created) continue;
			Rules.D d = DamagePipeline.derived(p, c);
			List<Element> els = c.rootEls();
			int r = realm(d);
			breathe(p, Rules.breath(d, els.contains(Element.WATER)));
			if (els.contains(Element.FIRE) && p.getRemainingFireTicks() > 0 && (r >= 3 || !p.isInLava())) p.clearFire();
			if (els.contains(Element.ICE)) { if (p.getTicksFrozen() > 0) p.setTicksFrozen(0); if (tc % 2 == 0) freeze(p, r); }
			if (els.contains(Element.WIND)) fall(p);
			if (tc % 20 != (p.getId() & 15)) continue;
			// once a second
			ServerLevel lv = (ServerLevel) p.level();
			modifier(p, Attributes.KNOCKBACK_RESISTANCE, KB_EARTH, els.contains(Element.EARTH) ? Math.min(0.6, 0.1 + 0.06 * r) : 0, AttributeModifier.Operation.ADD_VALUE);
			modifier(p, Attributes.BLOCK_BREAK_SPEED, DIG, els.contains(Element.EARTH) ? Math.min(1.0, 0.1 * (r + 1)) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			// 2.4.33: every body digs faster as it rises (an attribute, so the client agrees)
			modifier(p, Attributes.BLOCK_BREAK_SPEED, DIG_REALM, com.myriadthunder.core.Mining.bonus(d.tau), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
			modifier(p, Attributes.KNOCKBACK_RESISTANCE, KB_MARTIAL, c.path() == Data.Path.MARTIAL ? 0.3 : 0, AttributeModifier.Operation.ADD_VALUE);
			if (els.contains(Element.ICE)) slow(p, lv, r);
			if (els.contains(Element.WOOD)) grow(p, lv, r, tc);
			if (els.contains(Element.LIGHTNING) && !c.abil.known.contains("abil_lightning_step")) {
				c.abil.known.add("abil_lightning_step");
				p.sendSystemMessage(V6Logic.of(Lang.k(TraitText.P + "blink")).withStyle(ChatFormatting.LIGHT_PURPLE));
			}
			if (demonic(c) && !p.hasEffect(MobEffects.NIGHT_VISION) || demonic(c) && p.getEffect(MobEffects.NIGHT_VISION).getDuration() < 240)
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
			if (r >= 4) p.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
		}
	}

	/** Under water, a breath lasts k times as long: the air the game takes is given back (1 - 1/k) of the time. */
	static void breathe(ServerPlayer p, double k) {
		int max = p.getMaxAirSupply();
		if (p.getAirSupply() >= max || k <= 1) { if (k <= 1) BREATH.remove(p.getUUID()); return; }
		if (Double.isInfinite(k)) { p.setAirSupply(max); return; }
		if (!p.isUnderWater()) return;   // the game refills it above water
		double[] acc = BREATH.computeIfAbsent(p.getUUID(), u -> new double[1]);
		acc[0] += 1 - 1 / k;
		if (acc[0] >= 1) { acc[0] -= 1; p.setAirSupply(Math.min(max, p.getAirSupply() + 1)); }
	}

	/** An ice root walks on water: still water underfoot freezes as frost walking does, wider with realm (†). */
	static void freeze(ServerPlayer p, int r) {
		if (!p.onGround() || p.isInWater() || p.isPassenger()) return;
		ServerLevel lv = (ServerLevel) p.level();
		BlockPos at = p.blockPosition().below();
		int rad = Math.min(5, 2 + r / 2);
		for (BlockPos q : BlockPos.betweenClosed(at.offset(-rad, 0, -rad), at.offset(rad, 0, rad))) {
			if (q.distSqr(at) > rad * rad + 1) continue;
			var f = lv.getFluidState(q);
			if (!f.is(Fluids.WATER) || !f.isSource() || !lv.getBlockState(q).is(Blocks.WATER) || !lv.getBlockState(q.above()).isAir()) continue;
			BlockPos k = q.immutable();
			lv.setBlockAndUpdate(k, Blocks.FROSTED_ICE.defaultBlockState());
			lv.scheduleTick(k, Blocks.FROSTED_ICE, 60 + p.getRandom().nextInt(61));
		}
	}

	/** An ice root slows the foes about them, more for each realm between (†: one level per realm above, up to three). */
	static void slow(ServerPlayer p, ServerLevel lv, int r) {
		double reach = 6 + r;
		for (Mob m : lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(reach), e -> e instanceof Enemy && e.isAlive())) {
			int gap = r - tier(m);
			if (gap <= 0) continue;
			m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, Math.min(3, gap - 1), true, true), p);
		}
	}

	/** A creature's realm: a cultivator's own, a beast master's by its region, else none. */
	static int tier(LivingEntity e) {
		if (e instanceof com.myriadthunder.creature.Npc n && n.cultivator()) return (int) Math.floor(Math.max(0, n.tau));
		if (e instanceof com.myriadthunder.creature.MasterBeast) return 5;
		return 0;
	}

	/** A wind root falls slowly (crouch to drop as a stone). */
	static void fall(ServerPlayer p) {
		if (p.onGround() || p.isInWater() || p.isShiftKeyDown() || p.getAbilities().flying || p.isFallFlying() || p.getDeltaMovement().y > -0.45) return;
		if (!p.hasEffect(MobEffects.SLOW_FALLING) || p.getEffect(MobEffects.SLOW_FALLING).getDuration() < 5)
			p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, true, false, false));
	}

	/** A wood root heals in sunlight, and the crops about it grow faster (†: a quarter of a heart a second, and a twentieth more a realm; three random ticks a second within four blocks, more with realm). */
	static void grow(ServerPlayer p, ServerLevel lv, int r, int tc) {
		if (lv.isBrightOutside() && lv.canSeeSky(p.blockPosition().above()) && p.getHealth() < p.getMaxHealth()) p.heal(0.5f + 0.1f * r);
		BlockPos at = p.blockPosition();
		var rnd = p.getRandom();
		for (int k = 0; k < 3 + r / 2; k++) {
			BlockPos q = at.offset(rnd.nextInt(9) - 4, rnd.nextInt(3) - 1, rnd.nextInt(9) - 4);
			BlockState s = lv.getBlockState(q);
			if (s.is(BlockTags.CROPS) && s.isRandomlyTicking()) s.randomTick(lv, q, rnd);
		}
	}

	private static void modifier(ServerPlayer p, Holder<Attribute> a, Identifier id, double amount, AttributeModifier.Operation op) {
		AttributeInstance ai = p.getAttribute(a);
		if (ai == null) return;
		AttributeModifier have = ai.getModifier(id);
		if (amount <= 0) { if (have != null) ai.removeModifier(id); return; }
		if (have == null || Math.abs(have.amount() - amount) > 1e-9) ai.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
	}

	/** The demonic path (†): a member of an unorthodox sect. */
	public static boolean demonic(Cultivator c) { return c.sect != null && Sects.kind(c.sect) == Sects.Kind.UNORTHODOX; }

	/** The undead and the spirits a lightning root strikes twice as hard (†: the undead, vexes and the heart demon). */
	public static boolean spirit(Entity e) {
		return e.typeHolder().is(EntityTypeTags.UNDEAD) || e.getType() == net.minecraft.world.entity.EntityTypes.VEX || e instanceof com.myriadthunder.creature.HeartDemon;
	}

	/** Fire does not burn a fire root; lava does not either from Core Formation. False refuses the blow. */
	public static boolean allow(ServerPlayer p, DamageSource src) {
		if (!src.is(DamageTypeTags.IS_FIRE)) return true;
		Cultivator c = ServerLogic.get(p);
		if (c == null || !c.created || !c.hasRoot(Element.FIRE)) return true;
		return src.is(DamageTypes.LAVA) && realm(DamagePipeline.derived(p, c)) < 3;
	}

	/** A blow between a player and the undead or spirits, for a lightning root: twice as hard dealt, half as hard taken. */
	public static float lightning(LivingEntity target, Entity attacker, float amount) {
		// 2.5.1.7: hasRoot, not rootEls(), which built a list on every blow from the undead (DamageTour check 9)
		if (attacker instanceof ServerPlayer p && spirit(target) && ServerLogic.get(p).created && ServerLogic.get(p).hasRoot(Element.LIGHTNING)) return amount * 2;
		if (target instanceof ServerPlayer p && attacker != null && spirit(attacker) && ServerLogic.get(p).created && ServerLogic.get(p).hasRoot(Element.LIGHTNING)) return amount * 0.5f;
		return amount;
	}
}
