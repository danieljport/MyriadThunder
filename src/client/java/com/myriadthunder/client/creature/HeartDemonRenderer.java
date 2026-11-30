package com.myriadthunder.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.creature.HeartDemon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.UUID;

/** The heart demon wears the face of the cultivator it mirrors: their own skin, darkened, with burning eyes. */
public final class HeartDemonRenderer extends MobRenderer<HeartDemon, HeartDemonState, HeartDemonRenderer.Body> {
	private static final RenderType GLOW = RenderTypes.eyes(MyriadThunder.id("textures/entity/heart_demon_glow.png"));
	/** A shadow of the player: the skin seen through dark violet. */
	static final int SHADOW = 0xFF5E4E70;
	private final Body wide, slim;

	/** The player's body (with the outer skin layer, which hangs off each limb), animated like any humanoid. */
	public static final class Body extends HumanoidModel<HeartDemonState> {
		Body(ModelPart root) { super(root, RenderTypes::entityTranslucent); }
	}

	public HeartDemonRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new Body(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f);
		this.wide = this.model;
		this.slim = new Body(ctx.bakeLayer(ModelLayers.PLAYER_SLIM));
		this.addLayer(new ItemInHandLayer<>(this));
		this.addLayer(new EyesLayer<>(this) {
			@Override public RenderType renderType() { return GLOW; }
		});
	}

	static PlayerSkin skinOf(UUID id) {
		if (id == null) return DefaultPlayerSkin.getDefaultSkin();
		ClientPacketListener conn = Minecraft.getInstance().getConnection();
		PlayerInfo info = conn == null ? null : conn.getPlayerInfo(id);
		return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
	}

	@Override
	public HeartDemonState createRenderState() { return new HeartDemonState(); }

	@Override
	public void extractRenderState(HeartDemon entity, HeartDemonState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
		PlayerSkin skin = skinOf(entity.ownerId());
		state.texture = skin.body().texturePath();
		state.slim = skin.model() == PlayerModelType.SLIM;
	}

	@Override
	public Identifier getTextureLocation(HeartDemonState state) { return state.texture; }

	@Override
	protected int getModelTint(HeartDemonState state) { return SHADOW; }

	@Override
	public void submit(HeartDemonState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		this.model = state.slim ? slim : wide;
		super.submit(state, poseStack, collector, camera);
	}
}
