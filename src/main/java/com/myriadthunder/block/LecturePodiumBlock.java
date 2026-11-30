package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The lecture podium (2.4.20): a raised lectern the speaker stands behind, facing the way the speaker faces. Decorative. */
public class LecturePodiumBlock extends HorizontalDirectionalBlock {
	private static final VoxelShape SHAPE = Shapes.or(Shapes.box(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 3 / 16.0, 15 / 16.0), Shapes.box(5 / 16.0, 3 / 16.0, 5 / 16.0, 11 / 16.0, 12 / 16.0, 11 / 16.0),
		Shapes.box(2 / 16.0, 12 / 16.0, 2 / 16.0, 14 / 16.0, 1.0, 14 / 16.0));

	public LecturePodiumBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) { return SHAPE; }
}
