package com.myriadthunder.mixin.client.motion;

import com.myriadthunder.client.motion.MotionApply;
import com.myriadthunder.client.motion.MotionClient;
import com.myriadthunder.client.motion.MotionSample;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2.5.1.14: lay the attack pose over a humanoid after vanilla posed it. Why a mixin: Fabric has no model-posing event, and
 * the player's renderer is vanilla's own. RETURN of setupAnim(HumanoidRenderState) runs for the player model, NPCs, the
 * heart demon and every armour or robe model a layer poses from the same state, so all of them move together. The first
 * person arm is drawn without setupAnim and is not touched. Nothing is cancelled; a state with no sample is left alone.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMotionMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))
	private void myriadthunder$motion(HumanoidRenderState state, CallbackInfo ci) {
		MotionSample m = state.getData(MotionClient.KEY);
		if (m != null) MotionApply.apply((HumanoidModel<?>) (Object) this, state, m);
	}
}
