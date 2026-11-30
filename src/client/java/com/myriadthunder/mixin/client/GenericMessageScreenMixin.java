package com.myriadthunder.mixin.client;

import com.myriadthunder.client.loading.LoadingArt;
import com.myriadthunder.client.loading.ThunderBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The short messages either side of a world load ("Reading world data", "Saving world") stand on the loading picture too. */
@Mixin(GenericMessageScreen.class)
public abstract class GenericMessageScreenMixin {
	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void myriadthunder$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!LoadingArt.config().world || !LoadingArt.usable()) return;
		// the message box stands where the cultivator sits, so the figure steps aside
		ThunderBackdrop.full(graphics, 1f, false, false);
		ci.cancel();
	}
}
