package com.myriadthunder.block;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.core.BathText;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 2.4.26 (Daniel 2026-11-19): the herb infuser, which makes a great bath of a pool. Set it on the rim of a pool of
 * still water (9 to 100 blocks across, at the level of the water or on the rim a block above it), steep spirit herbs
 * in it, and soak anywhere in the pool: the bath's gain is half as much again as in a tub (Data.GREAT_BATH, †).
 * The herbs charge the bather as the tub does (Cultivator.bathLeft and bathMult); the pool only decides where they
 * work. No block entity: the pool is found again from the water when asked.
 */
public class InfuserBlock extends Block {
	public InfuserBlock(Properties p) { super(p); }

	private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

	@Override
	protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) { return SHAPE; }

	/** A faint green wisp over the herbs. */
	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
		if (r.nextInt(3) != 0) return;
		level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.4 + r.nextDouble() * 0.2, pos.getY() + 0.8, pos.getZ() + 0.4 + r.nextDouble() * 0.2, 0, 0.012, 0);
		if (r.nextInt(4) == 0) level.addParticle(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.85, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit) {
		Ingredient kind = ModContent.ingredientOf(stack);
		if (kind != Ingredient.HERB_COMMON && kind != Ingredient.HERB_RARE) return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
		Cultivator c = ServerLogic.get(sp);
		if (!c.created) { sp.sendOverlayMessage(V6Logic.of(Lang.k(BathText.P + "begin")).withStyle(ChatFormatting.RED)); return InteractionResult.SUCCESS; }
		int n = poolOf(level, pos);
		if (n < Data.POOL_MIN || n > Data.POOL_MAX) { sp.sendOverlayMessage(V6Logic.of(Lang.k(BathText.P + "no_pool", Data.POOL_MIN, Data.POOL_MAX)).withStyle(ChatFormatting.RED)); return InteractionResult.SUCCESS; }
		String why = Rules.chargeBath(c, kind == Ingredient.HERB_RARE, ModContent.tier(stack));
		if (why != null) { sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal(why).withStyle(ChatFormatting.RED)); return InteractionResult.SUCCESS; }
		stack.shrink(1);
		sp.sendOverlayMessage(V6Logic.of(Lang.k(BathText.P + "steeped", String.format(java.util.Locale.ROOT, "%.2f", 1 + (c.bathMult - 1) * Data.GREAT_BATH), (int) Math.ceil(c.bathLeft / 60))).withStyle(ChatFormatting.GREEN));
		level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.8f);
		if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.01);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && player instanceof ServerPlayer sp) {
			Cultivator c = ServerLogic.get(sp);
			int n = poolOf(level, pos);
			String key = n < Data.POOL_MIN || n > Data.POOL_MAX ? "no_pool" : c.bathLeft > 0 ? "state" : "plain";
			sp.sendOverlayMessage(V6Logic.of(key.equals("no_pool") ? Lang.k(BathText.P + key, Data.POOL_MIN, Data.POOL_MAX)
				: Lang.k(BathText.P + key, n, String.format(java.util.Locale.ROOT, "%.2f", 1 + (c.bathMult - 1) * Data.GREAT_BATH), (int) Math.ceil(c.bathLeft / 60))).withStyle(ChatFormatting.AQUA));
		}
		return InteractionResult.SUCCESS;
	}

	private static boolean still(Level lv, BlockPos q) { var f = lv.getFluidState(q); return f.is(Fluids.WATER) && f.isSource(); }

	/** The size of the pool an infuser stands at (its water level or a block below), or 0. Counted to POOL_MAX + 1. */
	public static int poolOf(Level lv, BlockPos at) {
		for (int dy = 0; dy >= -1; dy--) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos q = at.relative(d).above(dy);
			if (still(lv, q)) return fill(lv, q, null);
		}
		return 0;
	}

	/** Whether a place (a bather's feet) is in the pool of a great bath: still water, 9 to 100 across, an infuser on its rim. */
	public static boolean inPool(Level lv, BlockPos feet) {
		if (!still(lv, feet)) return false;
		boolean[] infuser = {false};
		int n = fill(lv, feet, infuser);
		return infuser[0] && n >= Data.POOL_MIN && n <= Data.POOL_MAX;
	}

	/** Still water joined across at one level from a start, counted to POOL_MAX + 1; looks for an infuser on its rim. */
	private static int fill(Level lv, BlockPos start, boolean[] infuser) {
		java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
		java.util.HashSet<Long> seen = new java.util.HashSet<>();
		todo.add(start.immutable()); seen.add(start.asLong());
		while (!todo.isEmpty() && seen.size() <= Data.POOL_MAX) {
			BlockPos p = todo.poll();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos q = p.relative(d);
				if (infuser != null && !infuser[0] && (lv.getBlockState(q).getBlock() instanceof InfuserBlock || lv.getBlockState(q.above()).getBlock() instanceof InfuserBlock)) infuser[0] = true;
				if (seen.contains(q.asLong()) || !still(lv, q)) continue;
				seen.add(q.asLong()); todo.add(q);
			}
		}
		return seen.size();
	}
}
