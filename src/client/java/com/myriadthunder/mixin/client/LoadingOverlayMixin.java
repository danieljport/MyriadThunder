package com.myriadthunder.mixin.client;

import com.myriadthunder.client.loading.LoadingArt;
import com.myriadthunder.client.loading.ThunderBackdrop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The start-up and resource reload overlay, drawn as the loading animation instead of the logo on a flat colour.
 * The timing is the game's own (LoadingOverlay.extractRenderState in 26.3): what fades, when the screen underneath
 * shows through, and when the overlay removes itself.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private ReloadInstance reload;
	@Shadow @Final private boolean fadeIn;
	@Shadow private float currentProgress;
	@Shadow private long fadeOutStart;
	@Shadow private long fadeInStart;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void myriadthunder$overlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!LoadingArt.config().startup || !LoadingArt.usable()) return;
		ci.cancel();
		long now = Util.getMillis();
		if (this.fadeIn && this.fadeInStart == -1L) this.fadeInStart = now;
		float fadeOutAnim = this.fadeOutStart > -1L ? (float) (now - this.fadeOutStart) / 1000.0F : -1.0F;
		float fadeInAnim = this.fadeInStart > -1L ? (float) (now - this.fadeInStart) / 500.0F : -1.0F;
		Screen screen = this.minecraft.gui.screen();
		float alpha;
		boolean extras = false;
		if (fadeOutAnim >= 1.0F) {
			if (screen != null) screen.extractRenderStateWithTooltipAndSubtitles(graphics, 0, 0, a);
			else this.minecraft.gui.hud.extractDeferredSubtitles();
			alpha = 1.0F - Mth.clamp(fadeOutAnim - 1.0F, 0.0F, 1.0F);
			graphics.nextStratum();
			// over the title screen the scene is already there: only the title and the figure fade away
			extras = screen instanceof TitleScreen && ThunderBackdrop.plainJustDrawn();
		} else if (this.fadeIn) {
			if (screen != null && fadeInAnim < 1.0F) screen.extractRenderStateWithTooltipAndSubtitles(graphics, mouseX, mouseY, a);
			else this.minecraft.gui.hud.extractDeferredSubtitles();
			alpha = (float) Mth.clamp(fadeInAnim, 0.15, 1.0);
			graphics.nextStratum();
		} else {
			this.minecraft.gameRenderer.gameRenderState().guiRenderState.clearColorOverride.set(0.0F, 0.0F, 0.0F, 1.0F);
			alpha = 1.0F;
		}
		ThunderBackdrop.full(graphics, alpha, extras);
		float actualProgress = this.reload.getActualProgress();
		this.currentProgress = Mth.clamp(this.currentProgress * 0.95F + actualProgress * 0.050000012F, 0.0F, 1.0F);
		if (fadeOutAnim < 1.0F) ThunderBackdrop.bar(graphics, null, this.currentProgress, null, false, (1.0F - Mth.clamp(fadeOutAnim, 0.0F, 1.0F)) * alpha);
		if (fadeOutAnim >= 2.0F) this.minecraft.gui.setOverlay(null);
	}
}
