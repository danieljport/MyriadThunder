package com.myriadthunder.block;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * The herbal bath: what a cultivation mat is to Qi, this is to the body. Steep spirit herbs in it (use a herb on
 * the tub), then keep still in or beside it: your martial training is multiplied while the bath lasts.
 */
public class BathBlock extends ShapedBlock {
	public BathBlock(Properties p) {
		super(p, Shapes.join(Shapes.block(), box(2, 4, 2, 14, 16, 14), BooleanOp.ONLY_FIRST));
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit) {
		Ingredient kind = ModContent.ingredientOf(stack);
		if (kind != Ingredient.HERB_COMMON && kind != Ingredient.HERB_RARE) return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
		Cultivator c = ServerLogic.get(sp);
		if (!c.created) { ServerLogic.say(sp, "Begin your cultivation first (press K)."); return InteractionResult.SUCCESS; }
		String why = Rules.chargeBath(c, kind == Ingredient.HERB_RARE, ModContent.tier(stack));
		if (why != null) { sp.sendOverlayMessage(Component.literal(why).withStyle(ChatFormatting.RED)); return InteractionResult.SUCCESS; }
		stack.shrink(1);
		sp.sendOverlayMessage(Component.literal(String.format("The bath steeps: body training x%.2f for %d min of soaking. Keep still in it.", c.bathMult, (int) Math.ceil(c.bathLeft / 60))).withStyle(ChatFormatting.GREEN));
		level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.8f);
		if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.01);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp) {
			Cultivator c = ServerLogic.get(sp);
			sp.sendOverlayMessage(Component.literal(c.bathLeft > 0 ? String.format("Herbal bath: x%.2f, %d min of soaking left. Keep still in it to train.", c.bathMult, (int) Math.ceil(c.bathLeft / 60))
				: "The water is plain. Steep spirit herbs in it: use a herb on the tub.").withStyle(ChatFormatting.AQUA));
		}
		return InteractionResult.SUCCESS;
	}
}
