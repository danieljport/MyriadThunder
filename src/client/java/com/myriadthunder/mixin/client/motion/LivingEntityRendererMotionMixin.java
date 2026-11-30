package com.myriadthunder.mixin.client.motion;

import com.myriadthunder.client.motion.MotionClient;
import com.myriadthunder.client.motion.MotionSample;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 2.5.1.14: when a humanoid's render state is filled, put this frame's attack pose on it (Fabric render state data). Why a
 * mixin: the state carries no entity id and Fabric has no extraction event for entities. The state is new every frame, so a
 * body with no pose gets no data. Read only; nothing is cancelled.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMotionMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("RETURN"))
	private void myriadthunder$motion(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
		if (!(state instanceof HumanoidRenderState h)) return;
		// set only a pose: setData(key, null) would still make Fabric's map, and the state is new each frame, so unset is null
		MotionSample m = MotionClient.sample(entity, h, partialTicks);
		if (m != null) h.setData(MotionClient.KEY, m);
	}
}
