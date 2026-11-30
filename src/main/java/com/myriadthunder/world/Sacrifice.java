package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.PillItem;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.Wares;
import com.myriadthunder.WeaponItem;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.ForgeText;
import com.myriadthunder.core.FormationRules;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.MasterBeast;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;

/**
 * 2.4.30 Formations II: the sacrifice array. Values are minutes of the offerer's own meditation (core/FormationRules),
 * capped a day. A demonic array turns them into qi (or martial training) at once; an orthodox one into regeneration and
 * luck for that long, clear skies for a great offering, and merit for the offerer's sect.
 */
final class Sacrifice {
	private Sacrifice() {}

	static final String F = ForgeText.F;

	/** What one of this item is worth, in minutes; 0 for an item with no qi. */
	static double itemValue(ItemStack s) {
		if (s.isEmpty()) return 0;
		for (int g = 0; g < Wares.CRYSTAL_ITEM.length; g++) if (Wares.CRYSTAL_ITEM[g] != null && s.is(Wares.CRYSTAL_ITEM[g])) return FormationRules.crystal(g);
		Data.Ingredient in = ModContent.ingredientOf(s);
		if (in != null) return switch (in) {
			case HERB_COMMON -> FormationRules.herb(ModContent.tier(s), false);
			case HERB_RARE -> FormationRules.herb(ModContent.tier(s), true);
			case BEAST_CORE -> FormationRules.beastCore(ModContent.tier(s));
			case MASTER_CORE -> FormationRules.beastCore(ModContent.tier(s) + 6);
		};
		if (s.getItem() instanceof PillItem) return FormationRules.pill(ModContent.tier(s));
		WeaponItem w = Wares.weaponOf(s);
		if (w != null) return FormationRules.weapon(w.grade);
		ModContent.Qi q = s.get(ModContent.QI);
		return q == null ? 0 : FormationRules.qiItem(q.current());
	}

	/** What a slain creature is worth to its slayer, in minutes. */
	static double creatureValue(LivingEntity e, ServerPlayer killer) {
		double great = FormationRules.great(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
		if (great >= 0) return great;
		if (e instanceof MasterBeast) return FormationRules.master(e.getMaxHealth());
		if (e instanceof Npc n && n.cultivator()) {
			Cultivator c = ServerLogic.get(killer);
			WorldData.Site s = People.siteOf(n);
			boolean member = s != null && s.sect != null && s.sect.equals(c.sect);
			return FormationRules.cultivator(n.tau, Rules.derive(c).tau, member);
		}
		if (e instanceof Enemy) return FormationRules.hostile(e.getMaxHealth());
		if (e instanceof Animal) return FormationRules.animal();
		return FormationRules.animal();
	}

	/** Offers the held stack, one at a time, until it is gone or the day is sated. */
	static void offerHeld(ServerPlayer p, Formations.Array a) {
		ItemStack s = p.getMainHandItem();
		double each = itemValue(s);
		if (each <= 0) return;
		Cultivator c = ServerLogic.get(p);
		day(p, c);
		// the held stack is one offering: only as many as the day still takes are used
		double left = FormationRules.DAY_CAP - c.sacDrawn;
		if (left <= 0) { p.sendOverlayMessage(V6Logic.of(Lang.k(F + "offered.capped"))); return; }
		int k = (int) Math.min(s.getCount(), Math.max(1, Math.ceil(left / (each * Math.pow(FormationRules.REPEAT, c.sacCount)))));
		s.shrink(k);
		reward(p, a, each * k);
	}

	static void day(ServerPlayer p, Cultivator c) {
		long day = p.level().getOverworldClockTime() / 24000;
		if (c.sacDay != day) { c.sacDay = day; c.sacCount = 0; c.sacDrawn = 0; }
	}

	/** Turns an offering of these minutes into what the array's way gives. */
	static void reward(ServerPlayer p, Formations.Array a, double minutes) {
		Cultivator c = ServerLogic.get(p);
		day(p, c);
		double v = FormationRules.today(minutes, c.sacCount, c.sacDrawn);
		ServerLevel lv = p.level();
		if (v <= 0) { p.sendOverlayMessage(V6Logic.of(Lang.k(F + "offered.capped"))); return; }
		c.sacCount++;
		c.sacDrawn += v;
		String mins = String.format(java.util.Locale.ROOT, "%.1f", v);
		if (a.demonic) {
			Rules.D d = Rules.derive(c);
			if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) c.qi += v * 60 * Rules.qiRate(c, d, true, true);
			else if (c.path().martial() && !c.ascended) c.mxp += v * 60 * Rules.mRate(c, d, true, true);
			lv.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.05);
			ServerLogic.say(p, Lang.k(F + "offered.qi", mins));
		} else {
			int ticks = (int) Math.min(12000, v * 1200);
			p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 0));
			p.addEffect(new MobEffectInstance(MobEffects.LUCK, ticks, 0));
			if (v >= 5 && lv.isRaining()) { var w = lv.getWeatherData(); w.setClearWeatherTime(12000); w.setRainTime(0); w.setRaining(false); w.setThundering(false); w.setDirty(); }
			double merit = 0;
			if (c.sect != null) { merit = Math.round(3 * v * Math.pow(1.9, Math.max(1, Math.floor(Rules.derive(c).tau)))); Rules.addMerit(c, merit); }
			lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.05);
			ServerLogic.say(p, Lang.k(F + "offered.boon", mins, Math.round(merit)));
		}
	}
}
