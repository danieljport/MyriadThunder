package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The spirit herb (2.4.15): a crop with four ages, 0 a low rosette to 3 ripe, grown in the herb gardens of the sects. It grows by itself like any crop on
 * wet farmland and drops nothing when broken: the sect's resource ledger is its produce (Opus's SectResources reads and cuts back the ripe ones).
 */
public class SpiritHerbBlock extends CropBlock {
	public static final int MAX_AGE = 3;
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	private static final VoxelShape[] SHAPES = {Block.column(14.0, 0.0, 3.0), Block.column(14.0, 0.0, 7.0), Block.column(14.0, 0.0, 11.0), Block.column(14.0, 0.0, 14.0)};

	public SpiritHerbBlock(Properties p) { super(p); }

	@Override
	protected IntegerProperty getAgeProperty() { return AGE; }

	@Override
	public int getMaxAge() { return MAX_AGE; }

	@Override
	protected ItemLike getBaseSeedId() { return Items.WHEAT_SEEDS; }

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) { return ItemStack.EMPTY; }

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE); }

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES[getAge(state)]; }
}
