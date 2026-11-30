package com.myriadthunder.block;

import com.myriadthunder.V6Wares;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The cotton bush (2.4.19): a crop of four ages, a sprout to a bush with open white bolls. Planted with cotton seeds; ripe, it gives string (2 to 4) and seeds. */
public class CottonBushBlock extends CropBlock {
	public static final int MAX_AGE = 3;
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	private static final VoxelShape[] SHAPES = {Block.column(14.0, 0.0, 4.0), Block.column(14.0, 0.0, 8.0), Block.column(14.0, 0.0, 12.0), Block.column(14.0, 0.0, 15.0)};

	public CottonBushBlock(Properties p) { super(p); }

	@Override
	protected IntegerProperty getAgeProperty() { return AGE; }

	@Override
	public int getMaxAge() { return MAX_AGE; }

	@Override
	protected ItemLike getBaseSeedId() { return V6Wares.COTTON_SEEDS; }

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) { return new ItemStack(V6Wares.COTTON_SEEDS); }

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE); }

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES[getAge(state)]; }
}
