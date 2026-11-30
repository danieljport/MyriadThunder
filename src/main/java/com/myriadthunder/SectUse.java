package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Sects;
import com.myriadthunder.creature.Seat;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right-click on sect furniture: sit on a cultivation mat, eat at a dining table, stand a Body Trial at a trial pillar
 * (Iron Mountain), and, sneaking at a Pill Furnace (or a furnace of the sect's alchemy pavilion) with three pills in hand,
 * refine them (Heavenly Cauldron).
 */
public final class SectUse {
	private SectUse() {}

	public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) return InteractionResult.PASS;
		BlockPos pos = hit.getBlockPos();
		BlockState st = level.getBlockState(pos);
		if (player.isShiftKeyDown() && ServerLogic.alchemyFurnace(level, pos) && ModContent.PILLS.containsValue(player.getMainHandItem().getItem()) && !player.getMainHandItem().is(V6Wares.BLOOD_ESSENCE_PILL)) {
			if (player instanceof ServerPlayer sp) refine(sp);
			return InteractionResult.SUCCESS;
		}
		if (player.isShiftKeyDown()) return InteractionResult.PASS;
		if (st.is(V6Wares.BODY_TRIAL_PILLAR)) {
			if (player instanceof ServerPlayer sp) trial(sp, pos);
			return InteractionResult.SUCCESS;
		}
		if (Wares.matGrade(st) >= 0) {
			if (player.isPassenger()) return InteractionResult.PASS;
			if (player instanceof ServerPlayer sp) Seat.sit(sp, pos);
			return InteractionResult.SUCCESS;
		}
		// 2.4.13: a bookcase or an empty lectern on a floor of a sect's library is a shelf of the scripture pavilion
		if ((st.is(net.minecraft.world.level.block.Blocks.BOOKSHELF) || st.is(net.minecraft.world.level.block.Blocks.LECTERN) && !st.getValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK))
			&& player instanceof ServerPlayer sp && com.myriadthunder.world.ScripturePavilion.shelfAt(sp, pos)) return InteractionResult.SUCCESS;
		// 2.4.61 polish: the plotted sects draw the sword cemetery and the sealed abyss without the old station blocks, so their
		// own things answer: a blade of the cemetery (iron), and a lantern or chain of the abyss
		if (player instanceof ServerPlayer sp && com.myriadthunder.world.People.overworld(sp)) {
			String kind = yardStation(pos, st);
			if (kind != null) { com.myriadthunder.world.SectLife.station(sp, pos, kind); return InteractionResult.SUCCESS; }
		}
		if (Dining.isTable(st)) {
			if (player instanceof ServerPlayer sp) Dining.eat(sp, pos, st);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	/** The station a block of a plotted sect's cemetery or abyss stands for, or null. */
	public static String yardStation(BlockPos pos, BlockState st) {
		boolean blade = st.is(net.minecraft.world.level.block.Blocks.IRON_BLOCK), seal = st.is(net.minecraft.world.level.block.Blocks.SOUL_LANTERN) || st.is(net.minecraft.world.level.block.Blocks.IRON_CHAIN);
		if (!blade && !seal) return null;
		com.myriadthunder.world.WorldData d = com.myriadthunder.world.WorldData.peek();
		com.myriadthunder.world.WorldData.Site s = d == null ? null : d.siteAt(pos.getX(), pos.getZ());
		if (s == null || !"sect".equals(s.kind)) return null;
		for (int dy = 0; dy <= 2; dy++) {
			com.myriadthunder.world.WorldData.Zone z = s.zoneAt(pos.getX(), pos.getY() - dy, pos.getZ());
			if (z == null) continue;
			if (blade && z.name.equals("cemetery")) return "sword_grave";
			if (seal && z.name.equals("abyss")) return "seal_stone";
		}
		return null;
	}

	/** Body Trials: a timed fight against a trial puppet of your own strength; a win raises physique purity. */
	public static void trial(ServerPlayer p, BlockPos pillar) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		String why = Sects.whyNotTrial(c);
		if (why != null) { ServerLogic.say(p, why); return; }
		String w = Gates.spar(p, "myriadthunder:cultivator", "puppet", "Trial Puppet", 0, 60, net.minecraft.world.phys.Vec3.atBottomCenterOf(pillar.above()).add(2, 0, 0),
			() -> { ServerLogic.say(p, Sects.trialWon(ServerLogic.get(p))); ServerLogic.sendView(p, true); },
			() -> { ServerLogic.get(p).trialCd = Sects.TRIAL_CD; ServerLogic.say(p, Lang.k(Lang.NS + "sig.trial.lost")); });
		if (w != null) ServerLogic.say(p, w); else ServerLogic.say(p, Lang.k(Lang.NS + "sig.trial.start"));
	}

	/** Pill Refinement: three pills of one kind and grade in hand become one of the next grade. */
	static void refine(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created || !Sects.mayRefine(c)) return;
		ItemStack hand = p.getMainHandItem();
		int g = Math.max(0, Math.min(Data.GRADES.length - 1, ModContent.grade(hand)));
		if (hand.getCount() < Sects.PILL_REFINE || g >= Data.GRADES.length - 1) { ServerLogic.say(p, Lang.k(Lang.NS + "sig.refine.need")); return; }
		ItemStack out = hand.copyWithCount(1);
		out.set(ModContent.GRADE, g + 1);
		Component name = hand.get(DataComponents.ITEM_NAME);
		if (name != null) out.set(DataComponents.ITEM_NAME, Component.literal(name.getString().replace(Data.GRADES[g].name() + ")", Data.GRADES[g + 1].name() + ")")));
		CustomModelData cmd = hand.get(DataComponents.CUSTOM_MODEL_DATA);
		if (cmd != null && cmd.colors().size() > 1) out.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(cmd.floats(), cmd.flags(), cmd.strings(), List.of(cmd.colors().get(0), Data.GRADES[g + 1].color())));
		hand.shrink(Sects.PILL_REFINE);
		ServerLogic.give(p, out);
		ServerLogic.say(p, Lang.k(Lang.NS + "sig.refine.done", Data.GRADES[g + 1].name()));
	}
}
