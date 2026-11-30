package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A court marker (plan S3): a small stele with the crest and ribbons of a court. tier 0 outer, 1 inner, 2 core, 3 residences;
 * the crest is on the face it looks toward. Decorative; the sect builder stands one at every gate, path fork and sector hub.
 */
public class CourtMarkerBlock extends HorizontalDirectionalBlock {
	public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 3);
	// a stele a block and three quarters tall (28 sixteenths): the shape, like the model, reaches above the block
	private static final VoxelShape SHAPE = Shapes.or(Shapes.box(3 / 16.0, 0, 4 / 16.0, 13 / 16.0, 3 / 16.0, 12 / 16.0), Shapes.box(4 / 16.0, 3 / 16.0, 5 / 16.0, 12 / 16.0, 25 / 16.0, 11 / 16.0), Shapes.box(3 / 16.0, 25 / 16.0, 4 / 16.0, 13 / 16.0, 28 / 16.0, 12 / 16.0));
	private static final VoxelShape SHAPE_EW = Shapes.or(Shapes.box(4 / 16.0, 0, 3 / 16.0, 12 / 16.0, 3 / 16.0, 13 / 16.0), Shapes.box(5 / 16.0, 3 / 16.0, 4 / 16.0, 11 / 16.0, 25 / 16.0, 12 / 16.0), Shapes.box(4 / 16.0, 25 / 16.0, 3 / 16.0, 12 / 16.0, 28 / 16.0, 13 / 16.0));

	public CourtMarkerBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIER, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, TIER); }

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(FACING).getAxis() == Direction.Axis.X ? SHAPE_EW : SHAPE;
	}
}
