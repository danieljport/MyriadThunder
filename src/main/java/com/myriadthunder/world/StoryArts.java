package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Abilities.Ability;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Discipline;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Stories;
import com.myriadthunder.core.Stories.Story;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The arts the stories teach (2.4.39 on), at work: what each does beyond its blow, its price, and the hunt that
 * follows a forbidden art used where its sect's people see. The numbers are in {@link Stories}; the abilities in
 * {@link Stories#arts}. Wave 1: Soul Devour (forbidden; the dead follow you), Ten-Thousand Blades Return (your
 * blade cracks), Unchained Tribulation (the Storm Core, a relic; heaven answers where you stood), Magma Heart
 * (half a step for five years of life, once in three days).
 */
public final class StoryArts {
	private StoryArts() {}

	static final String P = Lang.NS + "story.art.";

	/** The story whose art this is, or null. */
	static Story of(Ability a) {
		if (a == null || !a.id().startsWith("story_")) return null;
		return Stories.BY_SECT.get(a.id().substring(6));
	}

	/** The relic that carries a relic story's art. */
	public static ItemStack relic(Story st) {
		ItemStack s = new ItemStack(switch (st.sect()) { case "thunder" -> Items.HEART_OF_THE_SEA; case "poison" -> Items.DECORATED_POT; default -> Items.NETHER_STAR; });
		s.set(V6Wares.ABILITY, Stories.art(st));
		s.set(DataComponents.CUSTOM_NAME, Component.literal(Lang.plain(Lang.k(P + "relic." + st.sect()))).withStyle(ChatFormatting.LIGHT_PURPLE));
		return s;
	}

	static boolean holds(ServerPlayer p, String art) {
		for (ItemStack s : p.getInventory()) if (!s.isEmpty() && !s.is(V6Wares.ABILITY_SCROLL) && art.equals(s.get(V6Wares.ABILITY))) return true;
		return false;
	}

	/** Why this story art cannot be cast now, or null. Asked before its cost is paid. */
	public static String whyNot(ServerPlayer p, Cultivator c, Ability a) {
		long now = p.level().getGameTime();
		if (a.id().equals(c.forgot) && now < c.forgotUntil) return Lang.k(P + "spring.forgot", Lang.plain(Lang.k(a.key())), (c.forgotUntil - now + 19) / 20);
		Story st = of(a);
		if (st == null) return null;
		if (st.reward() == Stories.Reward.RELIC && !holds(p, a.id())) return Lang.k(P + "relic.gone", Lang.plain(Lang.k(P + "relic." + st.sect())));
		if (a.id().equals("story_furnace") || a.id().equals("story_cauldron")) {
			if (c.r >= Data.TRUE_IMMORTAL) return Lang.k(P + "magma.done");
			Long last = c.artDay.get(a.id());
			long today = RankTrials.today(p);
			boolean magma = a.id().equals("story_furnace");
			int days = magma ? Stories.MAGMA_DAYS : Stories.ROOT_DAYS;
			if (last != null && today - last < days) return magma ? Lang.k(P + "magma.wait", days - (today - last)) : Lang.k(P + "root.wait");
		}
		return null;
	}

	/** After a story art was cast: what it does beyond the blow, and its price. t: the single target, or null. */
	public static void after(ServerPlayer p, Cultivator c, Ability a, LivingEntity t) {
		Story st = of(a);
		if (st == null) return;
		ServerLevel lv = p.level();
		switch (a.id()) {
			case "story_soul" -> {
				if (t != null && !t.isAlive()) {
					p.heal((float) (p.getMaxHealth() * Stories.DEVOUR_HEAL));
					lv.sendParticles(ParticleTypes.SOUL, t.getX(), t.getY() + 1, t.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
					if (c.haunt == 0) c.hauntDay = RankTrials.today(p);
					c.haunt = Math.min(Stories.HAUNT_MAX, c.haunt + 1);
					p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "soul.taken", c.haunt))).withStyle(ChatFormatting.DARK_PURPLE));
				}
			}
			case "story_sword" -> {
				ItemStack h = p.getMainHandItem();
				if (h.isDamageableItem()) {
					h.hurtAndBreak(Math.max(1, (int) Math.ceil(h.getMaxDamage() * Stories.CRACK)), p, InteractionHand.MAIN_HAND);
					p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "sword.crack"))).withStyle(ChatFormatting.GRAY));
				}
			}
			case "story_thunder" -> {
				BOLTS.add(new Bolt(p, lv, p.position(), lv.getGameTime() + Stories.BOLT_DELAY));
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 0.1, p.getZ(), 30, Stories.BOLT_RADIUS * 0.5, 0.05, Stories.BOLT_RADIUS * 0.5, 0.02);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "thunder.answer"))).withStyle(ChatFormatting.YELLOW));
			}
			case "story_furnace" -> {
				burn(p, c, a, Stories.MAGMA_STEP, Stories.MAGMA_YEARS);
				lv.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 16, 0.4, 0.6, 0.4, 0.1);
				lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.6f);
				ServerLogic.say(p, Lang.k(P + "magma.burn", Math.round(Stories.MAGMA_STEP * 100), Math.round(Stories.MAGMA_YEARS)));
			}
			case "story_cauldron" -> {
				burn(p, c, a, Stories.ROOT_STEP, Stories.ROOT_YEARS);
				lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12, 0.4, 0.6, 0.4, 0.1);
				lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8f, 0.8f);
				ServerLogic.say(p, Lang.k(P + "root.burn", Math.round(Stories.ROOT_STEP * 100), Math.round(Stories.ROOT_YEARS)));
			}
			case "story_bagua" -> {
				float[] h = HEALTH.get(p.getUUID());
				float back = h == null ? 0 : h[(int) ((tickOf(p) / 20 + 1) % h.length)];   // the oldest of the last six seconds
				if (back > p.getHealth()) p.setHealth(Math.min(p.getMaxHealth(), back));
				List<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> bad = new ArrayList<>();
				for (MobEffectInstance e : p.getActiveEffects()) if (e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) bad.add(e.getEffect());
				bad.forEach(p::removeEffect);
				p.clearFire();
				p.addEffect(new MobEffectInstance(MobEffects.UNLUCK, Stories.FATE_UNLUCK_S * 20, 1, false, true), p);
				lv.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
				ServerLogic.say(p, Lang.k(P + "fate.back"));
				ServerLogic.say(p, Lang.k(P + "fate.luck"));
			}
			case "story_ironmountain" -> {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, (int) Math.round(a.param("dur", 12) * 20), Stories.MOUNTAIN_SLOW, false, true), p);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "mountain.slow"))).withStyle(ChatFormatting.GOLD));
			}
			case "story_evergreen" -> {
				if (c.wood == 0) c.woodDay = RankTrials.today(p);
				c.wood = Math.min(Stories.WOOD_MAX, c.wood + 1);
				lv.sendParticles(ParticleTypes.COMPOSTER, p.getX(), p.getY() + 1, p.getZ(), 16, 0.4, 0.6, 0.4, 0.05);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "wood.grain", c.wood))).withStyle(ChatFormatting.GREEN));
			}
			case "story_frost" -> {
				c.numbUntil = lv.getGameTime() + Stories.ZERO_NUMB_S * 20L;
				if (c.sect != null) c.rep.merge(c.sect, -Stories.ZERO_REP, Double::sum);
				lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.6, p.getZ(), 20, 0.3, 0.3, 0.3, 0.01);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "zero.numb"))).withStyle(ChatFormatting.AQUA));
			}
			case "story_verdant" -> {
				p.heal((float) (p.getMaxHealth() * Stories.SPRING_HEAL));
				for (ServerPlayer o : lv.getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(Stories.SPRING_RADIUS), o -> o != p && o.isAlive()))
					o.heal((float) (o.getMaxHealth() * Stories.SPRING_ALLY));
				lv.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 40, Stories.SPRING_RADIUS * 0.3, 0.4, Stories.SPRING_RADIUS * 0.3, 0.1);
				lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMBIENT_UNDERWATER_EXIT, SoundSource.PLAYERS, 0.9f, 1.2f);
				String lost = forget(c, lv.getGameTime());
				if (lost != null) ServerLogic.say(p, Lang.k(P + "spring.heal", Lang.plain(Lang.k(com.myriadthunder.core.Abilities.get(lost).key()))));
			}
			case "story_bloodmoon" -> {
				ECLIPSE.put(p.getUUID(), lv.getGameTime() + Math.round(a.param("dur", 15) * 20));
				if (c.debt == 0) c.debtDay = RankTrials.today(p);
				c.debt = Math.min(Stories.DEBT_MAX, c.debt + 1);
				ServerLogic.applyStats(p, c);
				lv.sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1, p.getZ(), 16, 0.4, 0.6, 0.4, 0.1);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "eclipse.debt", c.debt))).withStyle(ChatFormatting.DARK_RED));
				orthodox(p, c, st);
			}
			case "story_poison" -> {
				p.addEffect(new MobEffectInstance(MobEffects.POISON, Stories.GU_POISON_S * 20, 0, false, true), p);
				lv.sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + 1, p.getZ(), 20, 0.5, 0.6, 0.5, 0.05);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "gu.feed"))).withStyle(ChatFormatting.DARK_GREEN));
			}
			case "story_tigercrane" -> {
				double lean = c.taiji != 0 ? Math.signum(c.taiji) : (ThreadLocalRandom.current().nextBoolean() ? 1 : -1);
				c.taiji = Math.max(-100, Math.min(100, c.taiji + lean * Stories.TAIJI_PUSH));
				ServerLogic.say(p, Lang.k(P + "taiji.push", String.format("%+d", Math.round(c.taiji)), Data.TAIJI_BANDS[Data.taijiBand(c.taiji)].name()));
				deviate(p, c, Stories.UNITY_DEVIATE);
				ServerLogic.applyStats(p, c);
			}
			case "story_taijisword" -> {
				double lean = c.taiji != 0 ? Math.signum(c.taiji) : (ThreadLocalRandom.current().nextBoolean() ? 1 : -1);
				c.taiji = 100 * lean;
				ServerLogic.say(p, Lang.k(P + "taiji.push", String.format("%+d", Math.round(c.taiji)), Data.TAIJI_BANDS[Data.taijiBand(c.taiji)].name()));
				deviate(p, c, Stories.WUJI_DEVIATE);
				ServerLogic.applyStats(p, c);
			}
			case "story_wind" -> {
				ROOTLESS.put(p.getUUID(), lv.getGameTime() + Math.round(a.param("dur", 300) * 20));
				lv.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.2, p.getZ(), 20, 0.6, 0.1, 0.6, 0.05);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "wind.rootless"))).withStyle(ChatFormatting.WHITE));
			}
			case "story_starpalace" -> {
				c.abil.reserve = 1;
				com.myriadthunder.V6Logic.ps(p).ready.keySet().removeIf(k -> !k.equals(a.id()));
				p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Stories.STAR_DARK_S * 20, 0, false, true), p);
				lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2, p.getZ(), 30, 0.5, 1.5, 0.5, 0.05);
				ServerLogic.say(p, Lang.k(P + "star.eat"));
				ServerLogic.say(p, Lang.k(P + "star.night"));
			}
			case "story_vajra" -> {
				COLLAPSES.add(new Collapse(p, lv, lv.getGameTime() + Math.round(a.param("dur", 15) * 20)));
				lv.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.1);
			}
			case "story_phoenix" -> {
				KINDLED.put(p.getUUID(), lv.getGameTime() + Stories.KINDLE_S * 20L);
				lv.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.05);
				ServerLogic.say(p, Lang.k(P + "phoenix.kindle"));
			}
			case "story_dragon" -> {
				int t2 = Stories.MADNESS_S * 20;
				p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, t2, 0, false, true), p);
				p.addEffect(new MobEffectInstance(MobEffects.HUNGER, t2, 2, false, true), p);
				lv.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, p.getX(), p.getY() + 0.5, p.getZ(), 40, 2.0, 0.5, 2.0, 0.2);
				p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "dragon.madness"))).withStyle(ChatFormatting.DARK_AQUA));
			}
			default -> {}
		}
		if (st.reward() == Stories.Reward.FORBIDDEN) hunt(p, c, st);
	}

	/** The spring takes one of your other arts for a while: the slotted ones first. Returns its id, or null. */
	static String forget(Cultivator c, long now) {
		List<String> pool = new ArrayList<>();
		for (String id : c.abil.slots) if (id != null && !id.equals("story_verdant") && c.abil.known.contains(id) && !pool.contains(id)) pool.add(id);
		if (pool.isEmpty()) for (String id : c.abil.known) if (!id.equals("story_verdant")) pool.add(id);
		if (pool.isEmpty()) return null;
		c.forgot = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
		c.forgotUntil = now + Stories.FORGET_S * 20L;
		return c.forgot;
	}

	/** An extreme balance may turn to qi deviation (Still Mind keeps the Frost Palace's own from it). */
	static void deviate(ServerPlayer p, Cultivator c, double chance) {
		int b = Data.taijiBand(c.taiji);
		if (b != 0 && b != 4 || com.myriadthunder.core.Sects.stillMind(c) || ThreadLocalRandom.current().nextDouble() >= chance) return;
		c.injuryLeft = Math.max(c.injuryLeft, Stories.DEVIATE_S);
		ServerLogic.say(p, Lang.k(P + "taiji.deviate"));
	}

	/** Rootless Wind: until when no bed holds this player. */
	static final java.util.Map<java.util.UUID, Long> ROOTLESS = new java.util.HashMap<>();
	public static boolean rootless(net.minecraft.world.entity.player.Player p) {
		if (ROOTLESS.isEmpty()) return false;
		Long until = ROOTLESS.get(p.getUUID());
		if (until == null) return false;
		if (until > p.level().getGameTime()) return true;
		ROOTLESS.remove(p.getUUID());
		return false;
	}

	/** Nirvana Rebirth: until when the flame waits for this player's death. */
	static final java.util.Map<java.util.UUID, Long> KINDLED = new java.util.HashMap<>();

	/** Asked as a player would die: true if the phoenix flame takes them up again (and the price is paid). */
	public static boolean reborn(ServerPlayer p, Cultivator c) {
		if (KINDLED.isEmpty()) return false;
		Long until = KINDLED.remove(p.getUUID());
		if (until == null || until <= p.level().getGameTime()) return false;
		c.lifePills -= Stories.REBIRTH_YEARS;
		if (c.scars == 0) c.scarDay = RankTrials.today(p);
		c.scars = Math.min(Stories.SCAR_MAX, c.scars + 1);
		ServerLogic.applyStats(p, c);
		p.setHealth((float) (p.getMaxHealth() * Stories.REBIRTH_HP));
		p.clearFire();
		p.level().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1, 0.6, 0.1);
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1f, 0.5f);
		ServerLogic.say(p, Lang.k(P + "phoenix.rise", Math.round(Stories.REBIRTH_YEARS), c.scars));
		return true;
	}

	/** Max health lost to rebirth scars, as a share. */
	public static double scarShare(Cultivator c) { return Stories.SCAR_HP * c.scars; }

	/** Feeling nothing (Absolute Zero Heart): the person's words reach you, but no answer comes. */
	public static boolean numb(ServerPlayer p, Cultivator c) { return c.numbUntil > p.level().getGameTime(); }

	/** A talk while numb: a cold line, and every answer out of reach. */
	public static void numbTalk(SectLife.Talk t) {
		t.say(Lang.plain(Lang.k(P + "zero.talk")));
		String tip = Lang.plain(Lang.k(P + "zero.opt"));
		t.opts.replaceAll(o -> new SectLife.Talk.Opt(o.label(), tip, false, o.run()));
	}

	/** Under the red moon: a share of each blow you deal comes back as health. */
	static final java.util.Map<java.util.UUID, Long> ECLIPSE = new java.util.HashMap<>();
	public static void drink(ServerPlayer p, float amount) {
		if (ECLIPSE.isEmpty()) return;
		Long until = ECLIPSE.get(p.getUUID());
		if (until == null) return;
		if (until <= p.level().getGameTime()) { ECLIPSE.remove(p.getUUID()); return; }
		p.heal((float) (amount * Stories.ECLIPSE_STEAL));
	}

	/** Max health lost to blood debt, as a share (applied with the other stats). */
	public static double debtShare(Cultivator c) { return Stories.DEBT_HP * c.debt; }

	/** Crimson Eclipse seen by an orthodox sect's people: they hunt you too. */
	static void orthodox(ServerPlayer p, Cultivator c, Story st) {
		WorldData d = SectLife.data(p);
		long until = RankTrials.today(p) + Stories.HUNT_DAYS;
		double r = Stories.ORTHODOX_SEEN;
		for (WorldData.Site s : d.sites) {
			if (!"sect".equals(s.kind) || s.sect == null || s.sect.equals(st.sect()) || com.myriadthunder.core.Sects.kind(s.sect) != com.myriadthunder.core.Sects.Kind.OPEN) continue;
			if (Math.abs(s.x - p.getX()) > r || Math.abs(s.z - p.getZ()) > r) continue;
			if (SectLaw.witness(p, s) == null) continue;
			if (s.sect.equals(c.sect)) { SectLaw.offend(p, s, Discipline.Offence.FORBIDDEN, null); continue; }
			if (c.banned.getOrDefault(s.sect, 0L) >= until) continue;
			c.banned.put(s.sect, until);
			ServerLogic.say(p, Lang.k(P + "hunted", Data.sect(s.sect).name(), Stories.HUNT_DAYS));
		}
	}

	/** Burn life for cultivation: a share of the step (both steps on the dual path), years off the lifespan, the day kept. */
	static void burn(ServerPlayer p, Cultivator c, Ability a, double step, double years) {
		if (c.path().martial()) c.mxp += Rules.mNeed(c) * step;   // the dual path burns for both
		if (c.path().qi()) c.qi += Rules.need(c) * step;
		c.lifePills -= years;
		c.artDay.put(a.id(), RankTrials.today(p));
		ServerLogic.applyStats(p, c);
	}

	/** Health over the last six seconds, for those who know Fate Reversal (a ring, one a second). */
	static final java.util.Map<java.util.UUID, float[]> HEALTH = new java.util.HashMap<>();
	static long tickOf(ServerPlayer p) { return p.level().getGameTime(); }

	/** A forbidden art used where its own sect's people see: an offence for a member, a hunt for anyone else. */
	static void hunt(ServerPlayer p, Cultivator c, Story st) {
		WorldData d = SectLife.data(p);
		WorldData.Site home = Sites.homeOf(d, st.sect());
		if (home == null) return;
		Npc seen = SectLaw.witness(p, home);
		if (seen == null) return;
		if (st.sect().equals(c.sect)) { SectLaw.offend(p, home, Discipline.Offence.FORBIDDEN, seen); return; }
		long until = RankTrials.today(p) + Stories.HUNT_DAYS;
		if (c.banned.getOrDefault(st.sect(), 0L) >= until) return;
		c.banned.put(st.sect(), until);
		ServerLogic.say(p, Lang.k(P + "hunted", Data.sect(st.sect()).name(), Stories.HUNT_DAYS));
	}

	/* ------------------------------------------------------------------ over time */

	record Bolt(ServerPlayer p, ServerLevel lv, Vec3 at, long when) {}
	static final List<Bolt> BOLTS = new ArrayList<>();
	/** Wrathful Vajra Form: when the golden body falls in. */
	record Collapse(ServerPlayer p, ServerLevel lv, long when) {}
	static final List<Collapse> COLLAPSES = new ArrayList<>();

	/** Every tick: the bolts heaven owes. */
	public static void tick(MinecraftServer server) {
		for (Iterator<Collapse> it = COLLAPSES.iterator(); it.hasNext();) {
			Collapse k = it.next();
			if (k.lv.getGameTime() < k.when) continue;
			it.remove();
			if (!k.p.isAlive()) continue;
			int t = Stories.COLLAPSE_S * 20;
			k.p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, t, 2, false, true), k.p);
			k.p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 1, false, true), k.p);
			k.p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, t, 1, false, true), k.p);
			k.p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "vajra.collapse"))).withStyle(ChatFormatting.GOLD));
		}
		if (BOLTS.isEmpty()) return;
		for (Iterator<Bolt> it = BOLTS.iterator(); it.hasNext();) {
			Bolt b = it.next();
			if (b.lv.getGameTime() < b.when) continue;
			it.remove();
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(b.lv, EntitySpawnReason.TRIGGERED);
			if (bolt != null) { bolt.setVisualOnly(true); bolt.snapTo(b.at.x, b.at.y, b.at.z); b.lv.addFreshEntity(bolt); }
			if (b.p.isAlive() && b.p.level() == b.lv && b.p.position().distanceToSqr(b.at) <= Stories.BOLT_RADIUS * Stories.BOLT_RADIUS)
				b.p.hurtServer(b.lv, b.lv.damageSources().lightningBolt(), (float) (b.p.getMaxHealth() * Stories.BOLT_HIT));
		}
	}

	/** Every second for a player: the dead who follow, at night. */
	public static void second(ServerPlayer p, Cultivator c, long tick) {
		if (c.abil.known.contains("story_bagua")) HEALTH.computeIfAbsent(p.getUUID(), u -> new float[Stories.FATE_BACK + 1])[(int) ((tickOf(p) / 20) % (Stories.FATE_BACK + 1))] = p.getHealth();
		if (c.wood > 0) {
			long today = RankTrials.today(p);
			if (today > c.woodDay) { c.wood = (int) Math.max(0, c.wood - (today - c.woodDay)); c.woodDay = today; if (c.wood == 0) ServerLogic.say(p, Lang.k(P + "wood.free")); }
			if (c.wood > 0 && p.isOnFire()) {
				// taken from health directly: as a blow it would fall inside the fire's own hurt time and be lost
				p.setHealth(Math.max(1, p.getHealth() - (float) (p.getMaxHealth() * Stories.WOOD_BURN * c.wood)));
				if (tick % 100 == 0) p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "wood.burn"))).withStyle(ChatFormatting.RED));
			}
		}
		if (c.forgot != null && tickOf(p) >= c.forgotUntil) {
			Ability f = com.myriadthunder.core.Abilities.get(c.forgot);
			c.forgot = null;
			if (f != null) ServerLogic.say(p, Lang.k(P + "spring.back", Lang.plain(Lang.k(f.key()))));
		}
		if (c.debt > 0) {
			long today = RankTrials.today(p);
			if (today > c.debtDay) {
				c.debt = (int) Math.max(0, c.debt - (today - c.debtDay)); c.debtDay = today;
				ServerLogic.applyStats(p, c);
				if (c.debt == 0) ServerLogic.say(p, Lang.k(P + "eclipse.free"));
			}
		}
		if (c.scars > 0) {
			long today = RankTrials.today(p);
			if (today - c.scarDay >= Stories.SCAR_DAYS) {
				c.scars--; c.scarDay = today;
				ServerLogic.applyStats(p, c);
				ServerLogic.say(p, Lang.k(P + "phoenix.fade"));
			}
		}
		if (c.haunt <= 0) return;
		long today = RankTrials.today(p);
		if (today > c.hauntDay) { c.haunt = (int) Math.max(0, c.haunt - (today - c.hauntDay)); c.hauntDay = today; if (c.haunt == 0) { ServerLogic.say(p, Lang.k(P + "soul.free")); return; } }
		if (!Storylines.night(p) || tick % (Stories.HAUNT_EVERY * 20L) != 0) return;
		p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, false), p);
		if (c.haunt >= 5) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, false), p);
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.AMBIENT, 1f, 0.5f);
		p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "soul.visit", c.haunt))).withStyle(ChatFormatting.DARK_PURPLE));
	}

	/** Teach a story's art at its ending (if it is written) and hand over its relic. Returns false if it has none yet. */
	static boolean teach(ServerPlayer p, Cultivator c, Story st, boolean dark) {
		Ability a = com.myriadthunder.core.Abilities.get(Stories.art(st));
		if (a == null) return false;
		if (!Stories.teaches(st, dark)) { ServerLogic.say(p, Lang.k(P + "refused", Lang.plain(Lang.k(a.key())))); return true; }
		if (st.reward() == Stories.Reward.RELIC) { ServerLogic.give(p, relic(st)); ServerLogic.say(p, Lang.k(P + "relic.given", Lang.plain(Lang.k(P + "relic." + st.sect())))); }
		if (Rules.learnAbility(c, a.id(), ServerLogic.env(p))) ServerLogic.say(p, Lang.k(P + "learned", Lang.plain(Lang.k(a.key())), Lang.plain(Lang.k(P + "kind." + st.reward().name().toLowerCase()))));
		return true;
	}
}
