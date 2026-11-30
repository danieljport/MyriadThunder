package com.myriadthunder;

import com.myriadthunder.core.Combat;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The rules of a fight, folded into Minecraft's own damage. */
public final class CombatHooks {
	private CombatHooks() {}

	/** Called at the start of every hurt on the server: returns the damage to use instead. */
	public static float scale(LivingEntity target, ServerLevel level, DamageSource src, float amount) {
		if (amount <= 0) return amount;
		Entity attacker = src.getEntity();
		// a gate foe striking its challenger hits as hard as its rules say
		if (attacker instanceof LivingEntity a && Gates.sessionOfMob(a) instanceof Gates.Fight f && target == f.p) amount = f.outgoing(amount);
		// a gate foe taking a blow
		if (Gates.sessionOfMob(target) instanceof Gates.Fight f) amount = f.incoming(amount);
		// cultivators who are not players: the gap between realms decides most of a fight (about 2.5 times per realm,
		// split between blows and health, as in the jumpcheck arena), and realm pressure on the side below
		if (attacker instanceof com.myriadthunder.creature.Npc n && n.cultivator() && target instanceof ServerPlayer p) {
			Cultivator c = ServerLogic.get(p);
			double gap = c.created ? Math.max(-4, Math.min(4, n.tau - DamagePipeline.derived(p, c).tau)) : Math.min(4, n.tau);
			amount = (float) (p.getMaxHealth() * 0.11 * Math.pow(1.6, gap));
			if (gap < 0) amount *= (float) (1 - Combat.pressure(-gap)); // a cultivator below the player is pressed by their realm
		}
		if (target instanceof com.myriadthunder.creature.Npc n && n.cultivator() && attacker instanceof ServerPlayer p) {
			Cultivator c = ServerLogic.get(p);
			double gap = c.created ? Math.max(-4, Math.min(4, n.tau - DamagePipeline.derived(p, c).tau)) : Math.min(4, n.tau);
			double atk = Math.max(2, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
			amount = (float) (amount / atk * (n.getMaxHealth() / 7.0) / Math.pow(1.6, gap));
			if (c.created) amount *= (float) (1 - Combat.pressure(gap, DamagePipeline.derived(p, c).pressRes)); // realm pressure (the gulf at two realms)
			com.myriadthunder.world.SectLife.offence(p, n);
		}
		amount = com.myriadthunder.world.ImperialGlue.scale(target, src, amount);   // 2.5.1.7: Imperial Support (a player and an unorthodox body only)
		amount = Traits.lightning(target, attacker, amount);   // 2.4.27: a lightning root against the undead and spirits
		// the cultivator's defences against anything that strikes them
		if (target instanceof ServerPlayer p && attacker instanceof LivingEntity && attacker != p) {
			Cultivator c = ServerLogic.get(p);
			if (c.created) {
				Rules.D d = DamagePipeline.derived(p, c);
				amount *= (float) ((1 - d.dr) * (1 - d.eatk));
			}
			amount = SpiritGear.turn(p, amount);   // 2.4.29: spiritual armour and a charged robe
		}
		// the cultivator's own blow
		if (attacker instanceof ServerPlayer p && target != p && src.getDirectEntity() == p && !V6Logic.applying) {
			Cultivator c = ServerLogic.get(p);
			if (c.created) {
				Rules.D d = DamagePipeline.derived(p, c);
				ServerLogic.Live L = ServerLogic.live(p);
				L.manifestCount++;
				amount *= (float) (1 + 0.5 * d.pen);
				if (d.manifest && L.manifestCount % 4 == 0) {
					amount *= 2.5f;
					level.sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 24, 0.4, 0.5, 0.4, 0.3);
					p.sendOverlayMessage(Component.literal("Manifestation").withStyle(ChatFormatting.GOLD));
				}
				if (d.ls > 0) p.heal((float) (amount * d.ls * 0.5));
				if (Traits.demonic(c)) p.heal(amount * Traits.LIFESTEAL);   // 2.4.27: the demonic path drinks from its blows
				if (d.burn > 0) target.igniteForSeconds(3);
				if (ServerLogic.RNG.nextDouble() < d.stun) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 6), p);
				else if (ServerLogic.RNG.nextDouble() < d.freeze) {
					target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3), p);
					level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1, target.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
				}
			}
		}
		return V6Logic.onHurt(target, level, src, amount);
	}

	/** Dodge: a cultivator may slip a blow from a living foe entirely. */
	public static boolean allowDamage(LivingEntity target, DamageSource src, float amount) {
		if (!V6Logic.allow(target, src)) return false;
		if (target instanceof ServerPlayer tp && !Traits.allow(tp, src)) return false;   // 2.4.27: a fire root does not burn
		if (!(target instanceof ServerPlayer p) || !(src.getEntity() instanceof LivingEntity a) || a == p) return true;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return true;
		double dodge = DamagePipeline.derived(p, c).dodge;
		if (dodge > 0 && ServerLogic.RNG.nextDouble() < dodge) {
			p.sendOverlayMessage(Component.literal("Dodged").withStyle(ChatFormatting.AQUA));
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 0.6f, 1.5f);
			V6Logic.dodged(p);
			return false;
		}
		return true;
	}

	/** Gates take over a death, and Seated Liberation survives one lethal blow every five minutes. */
	public static boolean allowDeath(LivingEntity target, DamageSource src, float amount) {
		if (!(target instanceof ServerPlayer p)) return true;
		if (Gates.playerWouldDie(p)) return false;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return true;
		Rules.D d = Rules.derive(c);
		ServerLogic.Live L = ServerLogic.live(p);
		long now = p.level().getGameTime();
		// sect mechanics (release 2.4.5): Unbroken once a fight, Rebirth Flame once a life
		V6Logic.PS s = V6Logic.ps(p);
		if (d.rules.contains("mech_vajra") && s.unbrokenFight != s.fightStart) {
			s.unbrokenFight = s.fightStart;
			p.setHealth(1);
			p.sendOverlayMessage(V6Logic.tx(com.myriadthunder.core.Lang.NS + "sig.vajra.unbroken").withStyle(ChatFormatting.GOLD));
			return false;
		}
		if (com.myriadthunder.core.Sects.rebirthInBattle(c)) {
			p.setHealth(p.getMaxHealth());
			p.sendOverlayMessage(V6Logic.tx(com.myriadthunder.core.Lang.NS + "sig.phoenix.battle").withStyle(ChatFormatting.GOLD));
			p.level().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1, 0.6, 0.1);
			return false;
		}
		if (com.myriadthunder.world.StoryArts.reborn(p, c)) return false;   // 2.4.43: Nirvana Rebirth
		if (d.lastStand && now - L.lastStandUsed > 20 * 300) {
			L.lastStandUsed = now;
			p.setHealth(p.getMaxHealth() * 0.15f);
			p.sendOverlayMessage(Component.literal("Seated Liberation: you refuse to fall").withStyle(ChatFormatting.GOLD));
			p.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 1, 0.5, 0.3);
			return false;
		}
		return true;
	}
}
