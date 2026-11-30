package com.myriadthunder.block;

import com.myriadthunder.world.Stations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A place in a sect that does something when you use it: the mission board, the vault, a soul plaque, a sword grave... */
public class StationBlock extends Block {
	public final String kind;
	private final VoxelShape shape;

	public StationBlock(Properties p, String kind, VoxelShape shape) {
		super(p);
		this.kind = kind;
		this.shape = shape == null ? Shapes.block() : shape;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return shape;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp) Stations.use(sp, pos, kind);
		return InteractionResult.SUCCESS;
	}
}
