package com.myriadthunder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.SpiritGear;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * 2.4.31 (plan 3B): the sect robe, drawn by a Fabric armour renderer instead of the game's armour layer. The upper
 * robe is its `humanoid` layer as before; the skirt is the same asset's `humanoid_leggings` layer on the leggings
 * model, drawn whenever no leggings show (worn leggings keep their own look; a robe has no legs layer of its own until
 * Sonnet's skirts are in, and then draws nothing there). A player's look slot (SpiritGear.LOOK) swaps the asset.
 */
public final class RobeRenderer implements ArmorRenderer {
	final ArmorModelSet<HumanoidModel<HumanoidRenderState>> models;
	final EquipmentLayerRenderer equipment;

	public RobeRenderer(EntityRendererProvider.Context ctx) {
		models = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, ctx.getModelSet(), HumanoidModel::new);
		equipment = ctx.getEquipmentRenderer();
	}

	@Override
	public void render(PoseStack pose, SubmitNodeCollector out, ItemStack stack, HumanoidRenderState s, EquipmentSlot slot, int light, HumanoidModel<HumanoidRenderState> parent) {
		if (slot != EquipmentSlot.CHEST) return;
		ResourceKey<EquipmentAsset> asset = asset(stack, s);
		if (asset == null) return;
		equipment.renderLayers(EquipmentClientInfo.LayerType.HUMANOID, asset, models.chest(), s, stack, pose, out, light, s.outlineColor);
		boolean legs = !s.legsEquipment.isEmpty() && HumanoidArmorLayer.shouldRender(s.legsEquipment, EquipmentSlot.LEGS);
		if (!legs) equipment.renderLayers(EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS, asset, models.legs(), s, stack, pose, out, light, s.outlineColor);
	}

	/** The robe's own asset, or the look slot's for a player who set one. */
	static ResourceKey<EquipmentAsset> asset(ItemStack stack, HumanoidRenderState s) {
		if (s instanceof AvatarRenderState a) {
			Minecraft mc = Minecraft.getInstance();
			Entity e = mc.level == null ? null : mc.level.getEntity(a.id);
			String look = e == null ? null : e.getAttached(SpiritGear.LOOK);
			if (look != null && !look.isEmpty()) return ResourceKey.create(EquipmentAssets.ROOT_ID, MyriadThunder.id("robe_" + look));
		}
		var eq = stack.get(DataComponents.EQUIPPABLE);
		return eq == null ? null : eq.assetId().orElse(null);
	}
}
