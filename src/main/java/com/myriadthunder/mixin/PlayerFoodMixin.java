package com.myriadthunder.mixin;

import com.myriadthunder.Cultivation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Food by realm (2.4.12, Daniel): a cultivator's body needs less food as it rises, and none from Nascent Soul. One
 * argument is scaled at the head of Player.causeFoodExhaustion, which every source of hunger passes through; nothing
 * is cancelled or redirected.
 */
@Mixin(Player.class)
public abstract class PlayerFoodMixin {
	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float myriadthunder$hunger(float amount) {
		return Cultivation.hunger((Player) (Object) this, amount);
	}
}
