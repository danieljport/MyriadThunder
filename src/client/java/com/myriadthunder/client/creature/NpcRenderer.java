package com.myriadthunder.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.creature.Npc;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Sect members, family members and townsfolk: a player's shape in the robes of where they belong. */
public final class NpcRenderer extends MobRenderer<Npc, NpcState, NpcRenderer.Body> {
	private final Body wide, slim;
	private static final Map<String, Identifier> SKINS = new HashMap<>();
	private static final Map<String, Boolean> SLIM = new HashMap<>();   // Fable audit L4: no regex each frame

	/** Forget the skins' textures and arms (leaving a world). */
	public static void clear() { SKINS.clear(); SLIM.clear(); }

	public static final class Body extends HumanoidModel<NpcState> {
		Body(ModelPart root) { super(root, RenderTypes::entityTranslucent); }
	}

	public NpcRenderer(EntityRendererProvider.Context ctx) {
		super(ctx, new Body(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5f);
		this.wide = this.model;
		this.slim = new Body(ctx.bakeLayer(ModelLayers.PLAYER_SLIM));
		this.addLayer(new ItemInHandLayer<>(this));
		this.addLayer(new NpcExtras.Layer(this));   // 2.5.1.9: the drawn skins' 3D pieces
	}

	@Override
	public NpcState createRenderState() { return new NpcState(); }

	@Override
	public void extractRenderState(Npc entity, NpcState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		HumanoidMobRenderer.extractHumanoidRenderState(entity, state, partialTicks, this.itemModelResolver);
		state.id = entity.getId();
		String skin = entity.skin();
		state.texture = SKINS.computeIfAbsent(skin, NpcRenderer::texture);
		state.extras = NpcExtras.of(skin);   // 2.5.1.9: the drawn skins say their own arms (all wide)
		state.slim = SLIM.computeIfAbsent(skin, k -> { NpcExtras.Entry e = NpcExtras.of(k); return e != null ? e.slim() : k.matches(".*_f(_[1-9])?"); });
		state.ghost = skin.equals("phantom");
		// 2.5.1.7: a family member's own look over the robe, and their height (D-L1, D-L6, D-L7: never a phantom or a puppet, whose code stays 0)
		state.look = entity.look();
		state.height = 1f;
		if (state.look != 0 && !state.ghost) NpcLooks.apply(state, skin, state.look);
	}

	/** A skin's texture; a rival disciple without its own darker trim yet wears its sect's disciple robes. */
	static Identifier texture(String s) {
		Identifier id = MyriadThunder.id("textures/entity/npc/" + s + ".png");
		int r = s.indexOf("_rival_");
		if (r > 0 && net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(id).isEmpty())
			id = MyriadThunder.id("textures/entity/npc/" + s.substring(0, r) + "_disciple_" + s.substring(r + 7) + ".png");
		return id;
	}

	@Override
	public Identifier getTextureLocation(NpcState state) { return state.texture; }

	@Override
	protected int getModelTint(NpcState state) { return state.ghost ? 0xA0FFFFFF : 0xFFFFFFFF; }

	@Override
	public void submit(NpcState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		this.model = state.slim ? slim : wide;
		super.submit(state, poseStack, collector, camera);
	}
}
