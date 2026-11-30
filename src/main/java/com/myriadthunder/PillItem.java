package com.myriadthunder;

import com.myriadthunder.core.Data.PillKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A pill: right-click to swallow it. A breakthrough pill starts your breakthrough. */
public class PillItem extends Item {
	public final PillKind kind;

	public PillItem(Item.Properties p, PillKind kind) {
		super(p);
		this.kind = kind;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (level.isClientSide()) return InteractionResult.SUCCESS;
		ItemStack stack = player.getItemInHand(hand);
		if (player instanceof ServerPlayer sp) ServerLogic.usePillItem(sp, stack, this);
		return InteractionResult.SUCCESS;
	}
}
