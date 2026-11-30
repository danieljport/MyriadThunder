package com.myriadthunder.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.MasterBeast;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/** Draws a region master from its generated model, texture and glow layer. */
public final class BeastRenderer extends MobRenderer<MasterBeast, BeastState, SpecModel> {
	private final Identifier texture;
	private final float scale;
	private final boolean bright;

	public BeastRenderer(EntityRendererProvider.Context ctx, Creatures.Kind kind, ModelLayerLocation layer) {
		super(ctx, new SpecModel(ctx.bakeLayer(layer), kind.id), SpecModel.spec(kind.id).shadow() * SpecModel.spec(kind.id).scale());
		SpecModel.Spec spec = SpecModel.spec(kind.id);
		this.texture = MyriadThunder.id("textures/entity/" + kind.id + ".png");
		this.scale = spec.scale();
		this.bright = kind == Creatures.Kind.FLAMECROWN_LION || kind == Creatures.Kind.STORM_PHOENIX || kind == Creatures.Kind.WILL_OF_HEAVEN;
		RenderType glow = RenderTypes.eyes(MyriadThunder.id("textures/entity/" + kind.id + "_glow.png"));
		this.addLayer(new EyesLayer<>(this) {
			@Override public RenderType renderType() { return glow; }
		});
	}

	@Override
	public BeastState createRenderState() { return new BeastState(); }

	@Override
	public void extractRenderState(MasterBeast entity, BeastState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.attack = entity.getSwingAnimation(partialTicks);
	}

	@Override
	public Identifier getTextureLocation(BeastState state) { return texture; }

	@Override
	protected void scale(BeastState state, PoseStack poseStack) { poseStack.scale(scale, scale, scale); }

	@Override
	protected int getBlockLightLevel(MasterBeast entity, BlockPos pos) { return bright ? 15 : super.getBlockLightLevel(entity, pos); }

	@Override
	protected AABB getBoundingBoxForCulling(MasterBeast entity, float partialTicks) {
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(2.5);
	}
}
