package com.myriadthunder;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.function.BiPredicate;

/**
 * The jade slip (2.4.13). Right-click, on the server, calls READER with the player and the stack: it returns true when the slip is used up
 * (the stack is then shrunk by one) and false when it refuses (it sends its own message). The default refuses quietly; the scripture pavilion
 * sets it to ScripturePavilion::read at start-up. A slip with no technique does nothing.
 */
public class JadeSlipItem extends Item {
	public static volatile BiPredicate<ServerPlayer, ItemStack> READER = (p, s) -> false;

	public JadeSlipItem(Item.Properties p) { super(p); }

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp && ModContent.slipOf(stack) != null && READER.test(sp, stack)) stack.shrink(1);
		return InteractionResult.SUCCESS;
	}
}
