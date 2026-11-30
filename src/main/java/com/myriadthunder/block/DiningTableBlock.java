package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A dining table. The look follows the hall property: 0 outer hall (plain wood), 1 inner hall (jade inlay), 2 core hall (red lacquer),
 * 3 leader and elder residences (black lacquer banquet table). This class carries no behaviour: right-click use belongs to the rules thread.
 */
public class DiningTableBlock extends Block {
	public static final IntegerProperty HALL = IntegerProperty.create("hall", 0, 3);
	private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 11, 0, 16, 15, 16), Block.box(1, 0, 1, 3, 11, 3), Block.box(13, 0, 1, 15, 11, 3),
		Block.box(1, 0, 13, 3, 11, 15), Block.box(13, 0, 13, 15, 11, 15));

	public DiningTableBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(HALL, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HALL); }

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}
}
