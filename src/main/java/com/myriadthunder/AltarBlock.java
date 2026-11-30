package com.myriadthunder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The Heaven-Challenging Altar: use it to choose a master to call (your region's, the one below, or from your Peak the one above). Sneak to call the one below at once. */
public class AltarBlock extends Block {
	public AltarBlock(Properties p) { super(p); }

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp) { if (sp.isShiftKeyDown()) Gates.challengeMaster(sp, pos, true); else Gates.altar(sp, pos); }
		return InteractionResult.SUCCESS;
	}
}
