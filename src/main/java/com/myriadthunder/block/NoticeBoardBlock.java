package com.myriadthunder.block;

import com.myriadthunder.world.WorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A notice board (plan S2): two posts and a board with sheets pinned to it, seen from the front. Right-click it to read the day's notice:
 * one of six (myriadthunder.notice.1 to .6), the same all day for a given board, naming the nearest sect where the text asks for one.
 */
public class NoticeBoardBlock extends HorizontalDirectionalBlock {
	private static final VoxelShape NS = Shapes.or(Shapes.box(1 / 16.0, 0, 7 / 16.0, 3 / 16.0, 28 / 16.0, 9 / 16.0), Shapes.box(13 / 16.0, 0, 7 / 16.0, 15 / 16.0, 28 / 16.0, 9 / 16.0), Shapes.box(3 / 16.0, 11 / 16.0, 7 / 16.0, 13 / 16.0, 26 / 16.0, 9 / 16.0));
	private static final VoxelShape EW = Shapes.or(Shapes.box(7 / 16.0, 0, 1 / 16.0, 9 / 16.0, 28 / 16.0, 3 / 16.0), Shapes.box(7 / 16.0, 0, 13 / 16.0, 9 / 16.0, 28 / 16.0, 15 / 16.0), Shapes.box(7 / 16.0, 11 / 16.0, 3 / 16.0, 9 / 16.0, 26 / 16.0, 13 / 16.0));

	public NoticeBoardBlock(Properties p) {
		super(p);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(FACING).getAxis() == Direction.Axis.X ? EW : NS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level.isClientSide() || !(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
		String sect = "";
		WorldData d = WorldData.get(sl.getServer());
		WorldData.Site near = d == null ? null : d.nearest("sect", pos.getX(), pos.getZ());
		if (near != null) { var S = com.myriadthunder.core.Data.sect(near.sect); sect = S == null ? near.name : S.name(); }
		int n = 1 + Math.floorMod((int) (pos.asLong() * 31 + sl.getGameTime() / 24000L), 6);
		sp.sendSystemMessage(Component.translatable("myriadthunder.notice.title").withStyle(ChatFormatting.GOLD));
		sp.sendSystemMessage(Component.translatable("myriadthunder.notice." + n, sect).withStyle(ChatFormatting.GRAY));
		return InteractionResult.SUCCESS;
	}
}
