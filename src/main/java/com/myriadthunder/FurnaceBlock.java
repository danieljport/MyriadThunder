package com.myriadthunder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Pill Furnace: use it to open Alchemy. Brewing needs one within reach. */
public class FurnaceBlock extends Block {
	public FurnaceBlock(Properties p) { super(p); }

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp) ServerLogic.openScreen(sp, "alchemy");
		return InteractionResult.SUCCESS;
	}
}
