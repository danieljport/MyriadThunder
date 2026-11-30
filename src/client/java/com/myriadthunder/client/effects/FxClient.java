package com.myriadthunder.client.effects;

import com.myriadthunder.FxNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/** 2.5.1.11 (F5): the framework's client start (one line in MyriadThunderClient). */
public final class FxClient {
	private FxClient() {}

	public static void init() {
		FxSettings.load();
		ClientPlayNetworking.registerGlobalReceiver(FxNet.Fx.TYPE, (m, ctx) -> FxApi.dispatch(m.id(), m.src(), m.dst(), m.x(), m.y(), m.z(), m.tau(), m.f(), m.arg()));
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { FxEngine.clear(); FxStrips.reset(); });
		// a resource pack that changes the strip lists or the effect data takes hold on F3+T (Fable audit, question 6)
		net.fabricmc.fabric.api.resource.v1.ResourceLoader.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(
			com.myriadthunder.MyriadThunder.id("fx"), (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> { FxStrips.reset(); FxData.reset(); });
		LevelRenderEvents.COLLECT_SUBMITS.register(FxEngine::collect);
		AbilityFx.register();
		com.myriadthunder.client.AuraClient.init();   // 2.5.1.13: the cultivation aura
	}
}
