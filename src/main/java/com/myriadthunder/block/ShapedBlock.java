package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block with a fixed shape that is not a full cube: crystals, mats, tablets and the like. */
public class ShapedBlock extends Block {
	private final VoxelShape shape;

	public ShapedBlock(Properties p, VoxelShape shape) {
		super(p);
		this.shape = shape;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return shape;
	}
}
