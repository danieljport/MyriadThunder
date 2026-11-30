package com.myriadthunder.block;

import com.myriadthunder.world.QiField;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The core of a Qi Gathering Formation. Set qi crystals around it (four to eight, within three blocks) and it
 * gathers their strength over a far wider reach than the crystals have alone.
 */
public class FormationBlock extends ShapedBlock {
	public FormationBlock(Properties p) { super(p, column(16, 0, 3)); }

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level instanceof ServerLevel sl && !oldState.is(this)) QiField.formationPlaced(sl, pos);
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
		QiField.formationRemoved(level, pos);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) QiField.describeFormation(sp, sl, pos);
		return InteractionResult.SUCCESS;
	}
}
