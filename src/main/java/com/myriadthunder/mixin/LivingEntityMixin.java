package com.myriadthunder.mixin;

import com.myriadthunder.DamagePipeline;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Where the rules of a fight meet Minecraft's own damage (see {@link DamagePipeline}).
 *
 * The amount is changed at one place in hurtServer: after everything that can refuse a blow outright (an
 * invulnerable or dead target, fire resistance, and every mod's ALLOW_DAMAGE, our own dodge among them) and
 * before Minecraft's shield, the wait between blows and armour. A blow that is refused is never worked out, and
 * a mod that refuses a blow and deals it again with another amount has it worked out once. 2.0.0 changed the
 * amount at the head of the method, before any of that.
 *
 * Nothing here cancels, redirects or overwrites: one variable is changed, and one plain injection at the two ends
 * of the method that follow marks the blow as over. Nothing is injected before the refusals, so a blow that
 * another mod cancels there (Fabric's ALLOW_DAMAGE leaves the method by a way no later injection sees) is never
 * counted as in flight.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@Shadow public int damageCooldownTime;

	/** The last blow that was let through to the rules: its amount before them, and who dealt it. */
	@Unique private float myriadthunder$lastIn;
	@Unique private int myriadthunder$lastBy;

	@ModifyVariable(method = "hurtServer", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;noActionTime:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER), argsOnly = true)
	private float myriadthunder$scale(float amount, ServerLevel level, DamageSource source) {
		LivingEntity self = (LivingEntity) (Object) this;
		DamagePipeline.enter(self);
		if (!DamagePipeline.begin(self, source, amount)) return amount;
		Entity by = source.getEntity();
		// Inside the wait between two blows Minecraft lands a blow only if it is heavier than the last. A blow of the
		// same player that is no heavier would be refused a few lines on, after the rules had already counted it
		// towards Manifestation and Edge and paid its lifesteal: it is dropped here instead, before the rules.
		if (damageCooldownTime > 10 && amount <= myriadthunder$lastIn && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
			if (by instanceof ServerPlayer && by.getId() == myriadthunder$lastBy) return DamagePipeline.drop();
		} else {
			myriadthunder$lastIn = amount;
			myriadthunder$lastBy = by == null ? 0 : by.getId();
		}
		return DamagePipeline.scale(self, level, source, amount);
	}

	/** Both ends of hurtServer that lie after the point above, and only those: every blow that is entered is left. */
	@Inject(method = "hurtServer", slice = @Slice(from = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;noActionTime:I", opcode = Opcodes.PUTFIELD)), at = @At("RETURN"))
	private void myriadthunder$leave(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		DamagePipeline.leave((LivingEntity) (Object) this);
	}
}
