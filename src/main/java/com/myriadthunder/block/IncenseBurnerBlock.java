package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The incense burner (2.4.20): a small bronze burner on three feet, light 4, with a thread of smoke rising from the lid. Decorative. */
public class IncenseBurnerBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 11, 14);

	public IncenseBurnerBlock(Properties p) { super(p); }

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) { return SHAPE; }

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
		if (r.nextInt(4) != 0) return;
		level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.1, pos.getY() + 0.75, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.1, 0.0, 0.03, 0.0);
	}
}
