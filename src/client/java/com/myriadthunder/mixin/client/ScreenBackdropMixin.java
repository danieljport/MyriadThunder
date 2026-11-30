package com.myriadthunder.mixin.client;

import com.myriadthunder.client.loading.LoadingArt;
import com.myriadthunder.client.loading.ThunderBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The thunder peak in place of the turning panorama, behind the title screen and every menu that shows it. */
@Mixin(Screen.class)
public abstract class ScreenBackdropMixin {
	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void myriadthunder$panorama(GuiGraphicsExtractor graphics, float a, CallbackInfo ci) {
		if (LoadingArt.config().menus && ThunderBackdrop.plain(graphics)) ci.cancel();
	}
}
