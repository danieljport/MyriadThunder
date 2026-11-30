package com.myriadthunder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/**
 * A cultivator's aura over the player model (Sonnet's S2 overlays): the leading element of the root while meditating
 * or in a burst, and the rarity of a Rare or Legendary body while meditating. What to show is synced by the server
 * (ServerLogic.AURA) to everyone nearby.
 */
public final class AuraLayer extends EnergySwirlLayer<AvatarRenderState, PlayerModel> {
	private Identifier tex;
	private static final java.util.Map<String, Identifier> FOUND = new java.util.HashMap<>();

	public AuraLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

	static String auraOf(AvatarRenderState s) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		Entity e = mc.level.getEntity(s.id);
		return e == null ? null : e.getAttached(ServerLogic.AURA);
	}

	static boolean newAura(AvatarRenderState s) {
		Minecraft mc = Minecraft.getInstance();
		Entity e = mc.level == null ? null : mc.level.getEntity(s.id);
		return e != null && e.getAttached(com.myriadthunder.AuraSync.AURA_V) != null;
	}

	@Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
		String a = auraOf(s);
		if (a == null || a.isEmpty() || s.isInvisible) return;
		String[] parts = a.split(",", -1);
		// 2.5.1.13: a body with the new aura (AuraSync) wears that instead of the old element swirl; the rarity stays
		if (!parts[0].isEmpty() && !newAura(s)) draw(pose, out, light, s, "textures/entity/aura/" + parts[0] + ".png", ELEMENT);
		if (parts.length > 1 && !parts[1].isEmpty()) draw(pose, out, light, s, "textures/entity/aura/rarity_" + parts[1] + ".png", RARITY);
	}

	/** The swirl adds light and ignores alpha, so the soft aura sheets are drawn dimmer than vanilla's mid grey. */
	static final int ELEMENT = 0xFF505050, RARITY = 0xFF404040;

	private void draw(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState s, String path, int colour) {
		Identifier id = FOUND.computeIfAbsent(path, k -> { Identifier i = MyriadThunder.id(k); return V6Client.exists(i) ? i : null; });
		if (id == null) return;
		tex = id;
		float t = s.ageInTicks;
		out.order(1).submitModel(model(), s, pose, RenderTypes.energySwirl(id, xOffset(t) % 1.0f, t * 0.01f % 1.0f), light, OverlayTexture.NO_OVERLAY, colour, null, s.outlineColor);
	}

	@Override protected boolean isPowered(AvatarRenderState s) { return tex != null; }
	@Override protected float xOffset(float t) { return t * 0.004f; }
	@Override protected Identifier getTextureLocation() { return tex; }
	@Override protected PlayerModel model() { return getParentModel(); }
}
