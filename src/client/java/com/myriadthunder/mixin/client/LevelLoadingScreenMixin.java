package com.myriadthunder.mixin.client;

import com.myriadthunder.client.loading.LoadingArt;
import com.myriadthunder.client.loading.ThunderBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The world loading screen: the thunder peak, the title, and a bar in place of the chunk map.
 * Loads through a Nether or End portal keep the game's own backgrounds.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
	@Shadow private LevelLoadTracker loadTracker;
	@Shadow private float smoothedProgress;
	@Shadow private long lastNarration;
	@Shadow private LevelLoadingScreen.Reason reason;
	@Shadow @Final private static Component DOWNLOADING_TERRAIN_TEXT;

	protected LevelLoadingScreenMixin(Component title) { super(title); }

	private boolean myriadthunder$ours() {
		return this.reason == LevelLoadingScreen.Reason.OTHER && LoadingArt.config().world && LoadingArt.usable();
	}

	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void myriadthunder$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!this.myriadthunder$ours()) return;
		ThunderBackdrop.full(graphics, 1f, false);
		ci.cancel();
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void myriadthunder$bar(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!this.myriadthunder$ours()) return;
		// the narrator still hears the progress, as in the game's own screen
		long now = Util.getMillis();
		if (now - this.lastNarration > 2000L) {
			this.lastNarration = now;
			this.triggerImmediateNarration(true);
		}
		ThunderBackdrop.bar(graphics, this.font, this.loadTracker.hasProgress() ? this.smoothedProgress : -1f, DOWNLOADING_TERRAIN_TEXT, LoadingArt.config().tips, 1f);
		ci.cancel();
	}
}
