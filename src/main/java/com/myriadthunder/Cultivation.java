package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The cultivation fixes of 2.4.12 that meet Minecraft: herbs eaten from the hand, and food by realm. */
public final class Cultivation {
	private Cultivation() {}

	static final String P = Lang.NS;

	public static void init() {
		// right-click a herb to eat it: a small burst of qi (or training)
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack st = player.getItemInHand(hand);
			Data.Ingredient k = ModContent.ingredientOf(st);
			if (k != Data.Ingredient.HERB_COMMON && k != Data.Ingredient.HERB_RARE) return InteractionResult.PASS;
			if (player.isShiftKeyDown()) return InteractionResult.PASS;   // sneaking keeps the old uses (planting, the furnace)
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
			if (p.getCooldowns().isOnCooldown(st)) return InteractionResult.FAIL;
			Cultivator c = ServerLogic.get(p);
			if (!c.created) return InteractionResult.PASS;
			double secs = Rules.eatHerb(c, ModContent.tier(st), k == Data.Ingredient.HERB_RARE, ServerLogic.env(p));
			st.shrink(1);
			p.getCooldowns().addCooldown(st, Data.HERB_CD);
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
			p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1.2, p.getZ(), 4, 0.3, 0.3, 0.3, 0);
			p.sendOverlayMessage(V6Logic.of(Lang.k(P + "herb.eaten", Math.round(secs))).withStyle(ChatFormatting.GREEN));
			return InteractionResult.SUCCESS;
		});
	}

	/** Exhaustion scaled by the cultivator's realm (the mixin on Player.causeFoodExhaustion). */
	public static float hunger(Player player, float amount) {
		if (!(player instanceof ServerPlayer p) || amount <= 0) return amount;
		Cultivator c = ServerLogic.get(p);
		if (c == null || !c.created) return amount;
		var live = ServerLogic.live(p);
		double k = live.qi != null && live.qi.depleted ? 1 : Rules.hunger(Rules.derive(c));   // 2.4.22: a mortal's hunger in veinless land
		if (k <= 0 && p.getFoodData().getFoodLevel() < 20) p.getFoodData().setFoodLevel(20);
		return (float) (amount * k);
	}
}
