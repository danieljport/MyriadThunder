package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.world.WorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import com.myriadthunder.block.DiningTableBlock;

/**
 * The dining halls of a sect's courtyards: right-click a dining table (V6Wares.DINING_TABLE, hall 0 to 3) for a meal.
 */
public final class Dining {
	private Dining() {}

	public static boolean isTable(BlockState st) { return V6Wares.DINING_TABLE != null && st.is(V6Wares.DINING_TABLE); }

	/** The hall tier a table belongs to (0 to 3). */
	public static int hallOf(BlockState st) { return Math.max(0, Math.min(Halls.HALLS - 1, st.getValue(DiningTableBlock.HALL))); }

	/** The sect whose grounds hold this spot, or null. */
	static String sectAt(ServerPlayer p, BlockPos pos) {
		WorldData wd = WorldData.get(p.level().getServer());
		WorldData.Site s = wd.siteAt(pos.getX(), pos.getZ());
		if (s != null && s.parent != null) s = wd.site(s.parent);
		return s != null && "sect".equals(s.kind) ? s.sect : null;
	}

	/** 2.4.45: a table offers a plain bowl (free, any time), the hall's meal (free when the last has settled) and three finer meals for contribution (†). */
	public static void eat(ServerPlayer p, BlockPos pos, BlockState st) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		int hall = hallOf(st);
		String sect = sectAt(p, pos);
		String why = Halls.whyNotSit(c, sect, hall);
		if (why != null) { p.sendOverlayMessage(V6Logic.of(why).withStyle(ChatFormatting.YELLOW)); return; }
		String P = Lang.NS;
		com.myriadthunder.world.SectLife.Talk t = new com.myriadthunder.world.SectLife.Talk(Lang.plain(Lang.k(Halls.hallKey(hall))), null);
		t.say(Lang.plain(Lang.k(P + "hall.menu")));
		if (c.mealLeft > 0) t.say(Lang.plain(Lang.k(P + "hall.line", Math.round((c.mealMult - 1) * 100), (int) Math.ceil(c.mealLeft / 60))));
		t.opt(Lang.plain(Lang.k(P + "hall.plain")), Lang.plain(Lang.k(P + "hall.plain.tip")), true, q -> {
			if (Halls.plain(ServerLogic.get(q), sect, hall) != null) return;
			served(q, pos);
			q.getFoodData().eat(20, 1.0f);
			ServerLogic.say(q, Lang.k(P + "hall.plain.ate"));
		});
		int min = (int) Math.round(Halls.MEAL_LEN / 60);
		String full = Halls.whyNotEat(c, sect, hall);
		t.opt(Lang.plain(Lang.k(P + "hall.meal", Math.round((Halls.MEAL_MULT[hall] - 1) * 100), min)), full != null ? Lang.plain(full) : Lang.plain(Lang.k(P + "hall.meal.tip", (int) Math.round(Halls.MEAL_CD / 60))), full == null, q -> {
			Cultivator cq = ServerLogic.get(q);
			String w = Halls.eat(cq, sect, hall);
			if (w != null) { q.sendOverlayMessage(V6Logic.of(w).withStyle(ChatFormatting.YELLOW)); return; }
			ate(q, pos, cq, hall);
		});
		double tau = com.myriadthunder.core.Rules.derive(c).tau;
		for (int g = 0; g < Halls.FINE_ADD.length; g++) {
			int grade = g;
			double price = Halls.finePrice(g, tau), mult = Halls.fineMult(hall, g);
			boolean can = c.merit >= price && !(c.mealLeft > 0 && c.mealMult >= mult);
			t.opt(Lang.plain(Lang.k(P + "hall.fine." + g, Math.round((mult - 1) * 100), Math.round(price))), Lang.plain(Lang.k(P + "hall.fine.tip", min, Math.round(c.merit))), can, q -> {
				Cultivator cq = ServerLogic.get(q);
				String w = Halls.fine(cq, sect, hall, grade, com.myriadthunder.core.Rules.derive(cq).tau);
				if (w != null) { q.sendOverlayMessage(V6Logic.of(w).withStyle(ChatFormatting.YELLOW)); return; }
				ate(q, pos, cq, hall);
			});
		}
		com.myriadthunder.world.SectLife.show(p, t);
	}

	static void served(ServerPlayer p, BlockPos pos) {
		ServerLevel lv = p.level();
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.8f, 1f);
		lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.02);
	}

	/** A meal with a boost was eaten (the hall's or a finer one). */
	static void ate(ServerPlayer p, BlockPos pos, Cultivator c, int hall) {
		// Founding Day (2.4.12): the feast lasts twice as long
		if (com.myriadthunder.world.SectDays.today(p.level()) == com.myriadthunder.world.Schedule.Festival.FOUNDING) c.mealLeft *= Data.FEAST_LEN;
		served(p, pos);
		p.getFoodData().eat(20, 1.0f);
		ServerLogic.say(p, Lang.k(Lang.NS + "hall.ate", Lang.k(Halls.hallKey(hall)), Math.round((c.mealMult - 1) * 100), Math.round(c.mealLeft / 60)));
		ServerLogic.sendView(p, true);
	}
}
