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

/** A cloth banner hung flat against a wall: a thin panel facing away from the wall it hangs on. Decorative, no behaviour. */
public class WallBannerBlock extends HorizontalDirectionalBlock {
	/** The court it hangs in: 0 outer (short pennant, grey trim), 1 inner (blue), 2 core (gold), 3 residences (long, red); 4 the plain banner (the only one before 2.4.8, and what the item places); 5 the great banner on the towers of a sect's main gate (silver trim, two blocks long). */
	public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 5);
	private static final VoxelShape NORTH = Block.box(2, 0, 15, 14, 16, 16), SOUTH = Block.box(2, 0, 0, 14, 16, 1),
		WEST = Block.box(15, 0, 2, 16, 16, 14), EAST = Block.box(0, 0, 2, 1, 16, 14);

	public WallBannerBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TIER, 4));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, TIER); }

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Direction face = ctx.getClickedFace();
		// hung on the side of a wall it faces away from the wall; on a floor or ceiling it faces the player
		Direction facing = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(FACING)) { case SOUTH -> SOUTH; case WEST -> WEST; case EAST -> EAST; default -> NORTH; };
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.empty();
	}
}
