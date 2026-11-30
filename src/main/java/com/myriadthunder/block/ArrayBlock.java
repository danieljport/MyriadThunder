package com.myriadthunder.block;

import com.myriadthunder.world.Formations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 2.4.25: the core of a player-built formation (barrier, attack, healing, sealing; the type is the block's id). Crystals
 * set about it wake it, a ring of array inlay makes it a full array. Its state (owner, who it lets in, its token) is kept
 * with the world (WorldData.arrays, {@link Formations}), not in a block entity.
 */
public class ArrayBlock extends Block {
	public ArrayBlock(Properties p) { super(p); }

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final LivingEntity placer, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level instanceof ServerLevel sl) Formations.placed(sl, pos, state, placer instanceof ServerPlayer p ? p : null);
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		Formations.removed(level, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) Formations.open(sp, sl, pos);
		return InteractionResult.SUCCESS;
	}
}
