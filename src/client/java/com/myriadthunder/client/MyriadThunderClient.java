package com.myriadthunder.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.myriadthunder.ModContent;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Net;
import com.myriadthunder.core.Data;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import com.myriadthunder.client.creature.BeastRenderer;
import com.myriadthunder.client.creature.HeartDemonRenderer;
import com.myriadthunder.client.creature.SpecModel;
import com.myriadthunder.creature.Creatures;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Keys, the HUD, the screens and tooltips. */
public final class MyriadThunderClient implements ClientModInitializer {
	static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(MyriadThunder.id("keys"));
	static KeyMapping SCREEN, CODEX, CIRCULATE, GUARD, BREATH, STORAGE;

	@Override
	public void onInitializeClient() {
		SCREEN = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.screen", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, CATEGORY));
		CODEX = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.codex", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));   // 2.5.0.0: no default, the Codex is a section of the K screen
		CIRCULATE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.circulate", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, CATEGORY));
		GUARD = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.guard", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY));
		BREATH = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.breath", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY));
		STORAGE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.storage", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY));   // 2.4.32

		Data.init();
		com.myriadthunder.client.ui.UiSettings.load();
		ClientPlayNetworking.registerGlobalReceiver(Net.View.TYPE, (payload, ctx) -> ClientState.onView(payload.json()));
		ClientPlayNetworking.registerGlobalReceiver(Net.Talk.TYPE, (payload, ctx) -> ClientState.onTalk(payload.json()));
		ClientPlayNetworking.registerGlobalReceiver(Net.Event.TYPE, (payload, ctx) -> ClientState.onEvent(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { ClientState.view = null; ClientState.tribN = 0; Chips.reset(); com.myriadthunder.client.creature.NpcLooks.clear(); com.myriadthunder.client.creature.NpcExtras.clear(); com.myriadthunder.client.creature.NpcRenderer.clear(); });   // 2.5.1.7: family looks released

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			com.myriadthunder.client.creature.NpcLooks.tick();   // 2.5.1.7: at most two looks composed between two ticks
			if (mc.player == null) return;
			while (SCREEN.consumeClick()) mc.gui.setScreen(new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			while (CODEX.consumeClick()) mc.gui.setScreen(CultivationScreen.codex(null));
			while (CIRCULATE.consumeClick()) { if (ClientState.inTribulation()) ClientState.guard(); else ClientState.circulate(); }
			while (GUARD.consumeClick()) ClientState.guard();
			while (BREATH.consumeClick()) ClientState.send("breath", "", 0);
			while (STORAGE.consumeClick()) ClientState.send("storage", "", 0);
		});

		HudElementRegistry.addLast(MyriadThunder.id("cultivation"), CultivationHud::draw);
		V6Client.init();
		com.myriadthunder.client.effects.FxClient.init();   // 2.5.1.11: the effects framework (F5)

		// the region masters in their own bodies, and the heart demon in yours
		for (Creatures.Kind k : Creatures.Kind.values()) {
			ModelLayerLocation layer = new ModelLayerLocation(MyriadThunder.id(k.id), "main");
			ModelLayerRegistry.registerModelLayer(layer, () -> SpecModel.createBodyLayer(k.id));
			net.minecraft.client.renderer.entity.EntityRenderers.register(Creatures.type(k), ctx -> new BeastRenderer(ctx, k, layer));
		}
		net.minecraft.client.renderer.entity.EntityRenderers.register(Creatures.HEART_DEMON, HeartDemonRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(Creatures.NPC, com.myriadthunder.client.creature.NpcRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(Creatures.SEAT, net.minecraft.client.renderer.entity.NoopRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> ar) helper.register(new AuraLayer(ar));
		});

		// 2.4.29: the equipment page, and a blue qi bar on every item that holds qi, one row above the durability bar
		GearScreen.register();
		StorageScreen.register();
		// 2.4.31: the sect robe drawn full length (its leggings layer over the legs), in the look of the look slot when set
		net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer.register(RobeRenderer::new, com.myriadthunder.V6Wares.ROBE);
		net.fabricmc.fabric.api.client.rendering.v1.ExtractItemDecorationsCallback.EVENT.register((g, font, stack, x, y) -> {
			ModContent.Qi q = stack.get(ModContent.QI);
			if (q == null || q.max() <= 0) return;
			int w = Math.round(13 * Math.max(0, Math.min(1, q.current() / q.max())));
			g.fill(net.minecraft.client.renderer.RenderPipelines.GUI, x + 2, y + 11, x + 15, y + 13, 0xFF000000);
			g.fill(net.minecraft.client.renderer.RenderPipelines.GUI, x + 2, y + 11, x + 2 + w, y + 12, q.current() > 0 ? 0xFF4FB8FF : 0xFF3A3A48);
		});

		ItemTooltipCallback.EVENT.register((stack, ctx, flag, lines) -> {
			ModContent.Forged fo = stack.get(ModContent.FORGED);
			if (fo != null) lines.add(Component.literal(V6Client.t(com.myriadthunder.core.ForgeText.P + "tooltip", fo.purity() + "%", fo.cores().size(), com.myriadthunder.core.Forging.sockets(fo.purity()))).withStyle(ChatFormatting.GOLD));
			ModContent.Qi qi = stack.get(ModContent.QI);
			if (qi != null) {
				lines.add(Component.literal(V6Client.t(com.myriadthunder.core.GearText.P + "qi", Math.round(qi.current()), Math.round(qi.max()))).withStyle(ChatFormatting.AQUA));
				if (qi.current() <= 0) lines.add(Component.literal(V6Client.t(com.myriadthunder.core.GearText.P + "empty")).withStyle(ChatFormatting.DARK_GRAY));
			}
			ModContent.Technique slip = ModContent.slipOf(stack);
			if (slip != null) {
				Data.Sect sc = slip.sect().isEmpty() ? null : Data.sect(slip.sect());
				lines.add(sc != null ? Component.literal(sc.name()).withStyle(ChatFormatting.GRAY) : Component.translatable("myriadthunder.slip.any").withStyle(ChatFormatting.GRAY));
				lines.add(Component.translatable("myriadthunder.slip.rank", Data.RANKS[Math.max(0, Math.min(slip.minRank(), Data.RANKS.length - 1))].name()).withStyle(ChatFormatting.GRAY));
				return;
			}
			Data.Recipe r = ModContent.recipeOf(stack);
			if (r != null) {
				lines.add(Component.literal(r.desc()).withStyle(ChatFormatting.GRAY));
				int g = ModContent.grade(stack);
				lines.add(Component.literal(Data.GRADES[g].name() + " grade: x" + Data.GRADES[g].m() + " potency").withStyle(ChatFormatting.DARK_AQUA));
				if (r.kind() == Data.PillKind.BREAKTHROUGH) lines.add(Component.literal("Right-click to break through when your Qi is full.").withStyle(ChatFormatting.GOLD));
				else if (r.kind() != Data.PillKind.MARTIAL) lines.add(Component.literal("Right-click to swallow.").withStyle(ChatFormatting.GOLD));
				return;
			}
			if (ModContent.ingredientOf(stack) != null) {
				int t = ModContent.tier(stack);
				lines.add(Component.literal("From " + Data.REGIONS[Math.max(1, Math.min(10, t))].name() + " (tier " + Data.GRADE_NAMES[t] + "). Brew it at a Pill Furnace.").withStyle(ChatFormatting.GRAY));
			}
		});
	}
}
