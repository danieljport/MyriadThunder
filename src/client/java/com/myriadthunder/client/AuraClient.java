package com.myriadthunder.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.myriadthunder.AuraSync;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.client.creature.NpcState;
import com.myriadthunder.client.creature.NpcRenderer;
import com.myriadthunder.client.effects.AuraFilmLayer;
import com.myriadthunder.client.effects.AuraFx;
import com.myriadthunder.client.effects.FxApi;
import com.myriadthunder.client.effects.FxEngine;
import com.myriadthunder.client.effects.FxSettings;
import com.myriadthunder.core.fx.AuraSpec;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.1.13: the client side of the cultivation aura. Twice a second it starts an aura effect (AuraFx) for each body near
 * enough that carries one and has none yet; the effect ends by itself when the body or its aura goes. The release key
 * releases your aura or draws it back in (the server keeps the state, so a second client sees it). The films on the skin
 * are a render layer on the player and sect member bodies (AuraFilmLayer), registered here.
 */
public final class AuraClient {
	private AuraClient() {}

	public static KeyMapping RELEASE;
	private static final List<Entity> TRACKED = new ArrayList<>();
	private static int clock;
	static final ModelLayerLocation FILM_WIDE = new ModelLayerLocation(MyriadThunder.id("aura_film"), "wide"), FILM_SLIM = new ModelLayerLocation(MyriadThunder.id("aura_film"), "slim");
	/** Over a robe (1 px) and armour, as the charged creeper's 2 px over its 0 px body. */
	static final float FILM_INFLATE = 1.15f;

	/** Sect members are drawn only as near as the server keeps their aura fresh (AuraSync.NPC_REACH; Fable audit 7). */
	public static final double NPC2 = AuraSync.NPC_REACH * AuraSync.NPC_REACH;

	/** The aura bodies found at the last look (render thread; the film layer reads it). */
	public static List<Entity> tracked() { return TRACKED; }

	public static void init() {
		RELEASE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.release", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, MyriadThunderClient.CATEGORY));
		ClientTickEvents.END_CLIENT_TICK.register(AuraClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> TRACKED.clear());
		FxApi.register("breakthrough", AuraFx::breakthrough);
		// the films: the player mesh inflated over robes and armour (Fable audit 1), wide and slim arms
		ModelLayerRegistry.registerModelLayer(FILM_WIDE, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(FILM_INFLATE), false), 64, 64));
		ModelLayerRegistry.registerModelLayer(FILM_SLIM, () -> LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(FILM_INFLATE), true), 64, 64));
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof AvatarRenderer<?> ar) {
				PlayerModel w = new PlayerModel(ctx.bakeLayer(FILM_WIDE), false), sl = new PlayerModel(ctx.bakeLayer(FILM_SLIM), true);
				helper.register(new AuraFilmLayer<>(ar, s -> s.skin.model() == PlayerModelType.SLIM ? sl : w));
			} else if (renderer instanceof NpcRenderer nr) {
				HumanoidModel<NpcState> w = new HumanoidModel<>(ctx.bakeLayer(FILM_WIDE)), sl = new HumanoidModel<>(ctx.bakeLayer(FILM_SLIM));
				helper.register(new AuraFilmLayer<>(nr, s -> s.slim ? sl : w));
			}
		});
	}

	/** Whether your own aura is released, as the server last said. */
	public static boolean released(Minecraft mc) {
		AuraSpec a = mc.player == null ? null : AuraSpec.decode(mc.player.getAttached(AuraSync.AURA_V));
		return a != null && a.state == AuraSpec.RELEASED;
	}

	/** Ask the server to release the aura or draw it in (the key, and the client tour). */
	public static void release(Minecraft mc, boolean on) {
		if (!ClientPlayNetworking.canSend(AuraSync.Release.TYPE)) return;
		ClientPlayNetworking.send(new AuraSync.Release(on));
		if (mc.player != null) mc.player.sendOverlayMessage(Component.translatable(on ? "myriadthunder.ui.aura.released" : "myriadthunder.ui.aura.drawn"));
	}

	static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) { TRACKED.clear(); return; }
		while (RELEASE.consumeClick()) release(mc, !released(mc));
		if (++clock % 10 != 0) return;
		look(mc);
	}

	/** Find the aura bodies near the camera and start an aura for each that has none. */
	public static void look(Minecraft mc) {
		TRACKED.clear();
		if (mc.level == null) return;
		Entity cam = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
		double max = FxSettings.maxDistance(), max2 = max * max;
		boolean on = FxSettings.on();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.getAttached(AuraSync.AURA_V) == null || e.distanceToSqr(cam) > (e instanceof Player ? max2 : NPC2)) continue;
			TRACKED.add(e);
			if (on && FxEngine.find(e.getId(), "aura") == null) FxApi.play(AuraFx.of(e));
		}
	}
}
