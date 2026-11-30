package com.myriadthunder.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.myriadthunder.Cultivation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Food by realm, the other half (Fable's audit, 2026-11-13): natural regeneration in FoodData.tick adds its
 * exhaustion directly, past Player.causeFoodExhaustion, so its two calls are scaled here the same way.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V"))
	private float myriadthunder$regenHunger(float amount, @Local(argsOnly = true) ServerPlayer player) {
		return Cultivation.hunger(player, amount);
	}
}
