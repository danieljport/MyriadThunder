package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The vein heart (2.4.15): a crystal cluster on a stone base in the middle of a sect's vein rooms (or tempering hall). Its state `health`, 0 dull to 3 bright,
 * shows how well the vein is; the engine sets it from the sect's ledger near players. Brighter at higher health: light 4, 8, 11 and 14.
 * 2.4.16: `blessed` (a tournament champion's sect) shows the crystals gold and bright whatever the health, light 15.
 */
public class VeinHeartBlock extends Block {
	public static final IntegerProperty HEALTH = IntegerProperty.create("health", 0, 3);
	public static final BooleanProperty BLESSED = BooleanProperty.create("blessed");
	public static final int[] LIGHT = {4, 8, 11, 14};

	/** The light a state gives: by health, or full when blessed. */
	public static int light(BlockState st) { return st.getValue(BLESSED) ? 15 : LIGHT[st.getValue(HEALTH)]; }
	private static final VoxelShape SHAPE = Shapes.or(Shapes.box(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 4 / 16.0, 15 / 16.0), Shapes.box(3 / 16.0, 4 / 16.0, 3 / 16.0, 13 / 16.0, 15 / 16.0, 13 / 16.0));

	public VeinHeartBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(HEALTH, 3).setValue(BLESSED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HEALTH, BLESSED); }

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }
}
