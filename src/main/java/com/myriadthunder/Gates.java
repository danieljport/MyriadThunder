package com.myriadthunder;

import com.myriadthunder.core.Combat;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Jump;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Data.PillKind;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Tune;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The moments that need timing or a fight: heavenly tribulations, Heart-Demon Duels and region masters.
 * One gate at a time for each player. Nobody dies in a gate: falling to zero is a failed gate, not a death.
 */
public final class Gates {
	private Gates() {}

	/** Ticks from the warning to the strike, and how long after it a guard still counts (for lag). */
	static final int WARN = 50, GAP = 30, LATE = 3;

	abstract static sealed class Session permits Trib, Fight, Storm {
		final ServerPlayer p;
		int age;
		Session(ServerPlayer p) { this.p = p; }
		abstract String name();
		abstract void tick();
		abstract void abort();
	}

	static final Map<UUID, Session> BY_PLAYER = new HashMap<>();
	static final Map<UUID, Session> BY_MOB = new HashMap<>();

	/** Whether a blow on t now falls inside its wait between blows, where Minecraft refuses any that is no heavier. */
	static boolean waiting(net.minecraft.world.entity.LivingEntity t) { return t.damageCooldownTime > 10; }

	/** Whether the player is in a tribulation, duel, bout or master fight. */
	public static boolean busy(ServerPlayer p) { return of(p) != null; }

	static Session of(ServerPlayer p) {
		Session s = BY_PLAYER.get(p.getUUID());
		return s != null && s.p == p ? s : null;
	}

	public static String gateName(ServerPlayer p) {
		if (p == null) return null;
		Session s = of(p);
		return s == null ? null : s.name();
	}

	public static double gateVitality(ServerPlayer p) {
		if (p == null) return -1;
		return of(p) instanceof Trib t ? Math.max(0, t.hp / t.tr.vitality) : -1;
	}

	/** Tests: settle the player's bout at once, won or lost. False if there is no bout. */
	public static boolean settle(ServerPlayer p, boolean won) {
		if (!(of(p) instanceof Fight f)) return false;
		if (won) f.win(); else f.lose("The bout is called.");
		return true;
	}

	public static Session sessionOfMob(LivingEntity e) { return e == null ? null : BY_MOB.get(e.getUUID()); }

	public static void tick(ServerPlayer p) {
		Session s = of(p);
		if (s == null) return;
		s.age++;
		s.tick();
	}

	public static void abort(ServerPlayer p) {
		Session s = BY_PLAYER.get(p.getUUID());
		if (s != null) s.abort();
	}

	static void end(Session s) {
		BY_PLAYER.remove(s.p.getUUID(), s);
		BY_MOB.values().removeIf(v -> v == s);
		ServerLogic.applyStats(s.p, ServerLogic.get(s.p));
		ServerLogic.sendView(s.p, true);
	}

	static void event(ServerPlayer p, String kind, int a, int b, double c) { ServerPlayNetworking.send(p, new Net.Event(kind, a, b, c)); }

	static void bar(ServerPlayer p, String text, ChatFormatting f) { p.sendOverlayMessage(Component.literal(text).withStyle(f)); }

	/* ===================================================================== heavenly tribulation */

	/** Starts the major breakthrough: null if it began, else the reason it cannot. */
	public static String breakthrough(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return "Begin your cultivation first (press K).";
		if (of(p) != null) return "Finish what is in front of you first.";
		String why = Rules.canBreakthrough(c);
		if (why != null) return why;
		Rules.Env env = ServerLogic.env(p);
		if (c.r == 0) {
			Rules.breakthroughSuccess(c, 1, env);
			return null;
		}
		int grade = takeBreakthroughPill(p, c.r);
		if (grade < 0) return "You need a " + Data.BT_PILL[c.r] + " (tier " + Data.GRADE_NAMES[c.r] + ") in your bag. Brew it at a Pill Furnace.";
		if (c.r == 1) {
			double ch = Rules.breakthroughChance(c, grade);
			if (ServerLogic.RNG.nextDouble() < ch) Rules.breakthroughSuccess(c, grade, env);
			else Rules.breakthroughFail(c, env);
			return null;
		}
		Trib t = new Trib(p, Rules.tribulation(c, Rules.derive(c), grade), grade);
		// 2.4.30: a tribulation array within reach takes a share of each bolt; leaning on it too often costs foundation
		double held = com.myriadthunder.world.Formations.near(p.level(), p.blockPosition(), "tribulation");
		if (held > 0) {
			t.arrayShare = com.myriadthunder.core.FormationRules.tribShare(held);
			c.tribAided++;
			ServerLogic.say(p, com.myriadthunder.core.Lang.k(com.myriadthunder.core.ForgeText.F + "trib.held", Math.round(100 * t.arrayShare) + "%"));
			if (c.tribAided > com.myriadthunder.core.FormationRules.TRIB_FREE) {
				c.fp = Math.max(0, c.fp - com.myriadthunder.core.FormationRules.TRIB_FP);
				ServerLogic.say(p, com.myriadthunder.core.Lang.k(com.myriadthunder.core.ForgeText.F + "trib.paid"));
			}
		} else c.tribAided = 0;
		BY_PLAYER.put(p.getUUID(), t);
		t.start();
		return null;
	}

	/** Takes the best breakthrough pill of this tier from the bag; returns its grade, or -1. */
	static int takeBreakthroughPill(ServerPlayer p, int tier) {
		int best = -1, slot = -1;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(ModContent.PILLS.get(PillKind.BREAKTHROUGH)) && ModContent.tier(s) == tier && ModContent.grade(s) > best) { best = ModContent.grade(s); slot = i; }
		}
		if (slot < 0) return -1;
		p.getInventory().getItem(slot).shrink(1);
		return best;
	}

	/** A guard key press. dist is the client's own reading of how far the ring was from closing (0 is perfect), or -1. */
	public static void guard(ServerPlayer p, double dist) {
		if (of(p) instanceof Trib t) t.guard(dist);
	}

	public static void skip(ServerPlayer p) {
		if (of(p) instanceof Trib t) t.settle();
	}

	static final class Trib extends Session {
		final Rules.Trib tr;
		final int grade;
		double hp, arrayShare;
		int i = 0, land = -1, guard = -1;

		Trib(ServerPlayer p, Rules.Trib tr, int grade) { super(p); this.tr = tr; this.grade = grade; this.hp = tr.vitality; }

		String name() { return "Heavenly Tribulation"; }

		void start() {
			ServerLogic.say(p, "The sky darkens. " + tr.n + " bolts of heavenly lightning gather above you. Press the guard key (V or G) as each ring closes on the mark.");
			event(p, "trib", tr.n, grade, tr.vitality);
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2f, 0.6f);
			land = age + GAP + WARN;
			warn();
		}

		void warn() {
			guard = -1;
			event(p, "warn", i, WARN, tr.strike[i] / tr.vitality);
		}

		void guard(double dist) {
			if (guard >= 0 || land < 0) return;
			int early = land - age;
			if (early > WARN || early < -LATE) return; // no strike is coming yet
			double d = dist >= 0 && dist <= 1 ? dist : Math.abs(early) / (double) WARN;
			guard = d <= Data.ZONE_PERFECT ? 0 : d <= Data.ZONE_GOOD ? 1 : 2;
			String[] names = {"Perfect guard", "Good guard", "Late guard"};
			bar(p, names[guard], guard == 0 ? ChatFormatting.GOLD : guard == 1 ? ChatFormatting.AQUA : ChatFormatting.GRAY);
		}

		void tick() {
			if (land < 0) return;
			if (age == land - WARN) warn();
			if (age >= land + LATE) strike(guard < 0 ? 2 : guard, true);
		}

		void strike(int g, boolean visual) {
			double dmg = Rules.strikeDamage(tr, i, g, ServerLogic.RNG) * (1 - arrayShare);
			hp -= dmg;
			if (visual) {
				ServerLevel lv = p.level();
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(lv, EntitySpawnReason.TRIGGERED);
				if (bolt != null) {
					bolt.setVisualOnly(true);
					bolt.snapTo(p.getX(), p.getY(), p.getZ());
					lv.addFreshEntity(bolt);
				}
				if (g == 0) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.2);
			}
			event(p, "hit", i, g, Math.max(0, hp / tr.vitality));
			i++;
			if (hp <= 0 || i >= tr.n) { finish(); return; }
			land = age + GAP + WARN;
		}

		/** Skip: every strike left lands as if met with a good guard. */
		void settle() {
			while (land >= 0 && hp > 0 && i < tr.n) strike(1, false);
		}

		void abort() { settle(); }

		void finish() {
			land = -1;
			Cultivator c = ServerLogic.get(p);
			boolean ok = hp > 0;
			event(p, "end", ok ? 1 : 0, 0, Math.max(0, hp / tr.vitality));
			end(this);
			if (ok) Rules.breakthroughSuccess(c, grade, ServerLogic.env(p));
			else Rules.breakthroughFail(c, ServerLogic.env(p));
			ServerLogic.applyStats(p, c);
			ServerLogic.sendView(p, true);
		}
	}

	/* ===================================================================== Heart-Demon Duel */

	public static String startDuel(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (!c.path().martial()) return "Only a martial artist faces heart demons.";
		if (c.duelPending <= 0 && !c.ascendReady) return "No heart demon waits for you.";
		if (of(p) != null) return "Finish what is in front of you first.";
		Rules.D d = Rules.derive(c);
		double[] mirror = Rules.duelMirror(c, d);
		int m = c.ascendReady ? 15 : c.duelPending;
		// the demon wears your own shape, and grows with the realm it guards
		String body = "myriadthunder:heart_demon";
		double scale = m >= 15 ? 1.5 : m >= 11 ? 1.25 : 1.1;
		double health = p.getMaxHealth() * mirror[0];
		// a mirror hits like you do, softened by your wards and past defeats
		double hit = p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.7 * mirror[1] / 0.07;
		Mob mob = spawn(p, body, scale, health, Component.literal("Heart Demon of " + (c.name.isEmpty() ? p.getName().getString() : c.name)).withStyle(ChatFormatting.DARK_PURPLE), p.position(), 4);
		if (mob == null) return "The demon cannot take shape here. Try open ground.";
		if (mob instanceof com.myriadthunder.creature.HeartDemon hd) hd.setOwner(p);
		mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(m >= 11 ? Items.NETHERITE_SWORD : Items.IRON_AXE));
		mob.setDropChance(EquipmentSlot.MAINHAND, 0);
		Duel s = new Duel(p, mob, m, hit, Math.max(1, health / 1024.0));
		BY_PLAYER.put(p.getUUID(), s);
		BY_MOB.put(mob.getUUID(), s);
		s.boss.addPlayer(p);
		ServerLogic.say(p, m >= 15 ? "The final demon steps out of you: everything you are, turned against you. Win, and you ascend." : "Your heart demon steps out of your shadow. Defeat it within 90 seconds to enter " + Data.MARTIAL[m].name() + ".");
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6f, 1.4f);
		return null;
	}

	abstract static sealed class Fight extends Session permits Duel, Master, Spar {
		final Mob mob;
		final double hit, div;
		final ServerBossEvent boss;
		final int limit;
		int hits;
		double press;      // realm pressure on the player's blows against this foe
		boolean gulf;      // two realms or more above: statuses take no hold
		Fight(ServerPlayer p, Mob mob, double hit, double div, int limitSec, BossEvent.BossBarColor col) {
			super(p);
			this.mob = mob; this.hit = hit; this.div = div; this.limit = limitSec * 20;
			boss = new ServerBossEvent(UUID.randomUUID(), mob.getCustomName() == null ? Component.literal("Foe") : mob.getCustomName(), col, BossEvent.BossBarOverlay.NOTCHED_10);
		}
		String name() { return mob.getCustomName() == null ? "A fight" : mob.getCustomName().getString(); }
		void tick() {
			if (mob.isRemoved() && !mob.isDeadOrDying()) { cleanup(); end(this); ServerLogic.say(p, "Your foe has gone."); return; }
			if (!mob.isAlive()) return; // AFTER_DEATH settles the win
			mob.setTarget(p);
			boss.setProgress((float) Math.max(0, Math.min(1, mob.getHealth() / mob.getMaxHealth())));
			int left = (limit - age) / 20;
			if (age % 20 == 0) boss.setName(Component.literal(name() + "  " + left + " s"));
			if (age >= limit) { lose("Time runs out."); return; }
			if (p.distanceToSqr(mob) > 48 * 48 || p.level() != mob.level()) { lose("You fled the fight."); return; }
			fightTick();
		}
		void fightTick() {}
		void cleanup() {
			boss.removeAllPlayers();
			if (!mob.isRemoved()) mob.discard();
		}
		void abort() { cleanup(); end(this); }
		void win() { cleanup(); end(this); onWin(); }
		void lose(String why) {
			cleanup();
			end(this);
			p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.25f));
			ServerLogic.say(p, why);
			onLose();
		}
		abstract void onWin();
		abstract void onLose();
		/** The damage this foe deals per blow, before the player's armour. */
		float outgoing(float vanilla) { if (!waiting(p)) hits++; return (float) hit; }
		/** The damage this foe takes from the player's blow. */
		float incoming(float amount) { return (float) (amount / div * (1 - press)); }
	}

	static final class Duel extends Fight {
		final int m;
		Duel(ServerPlayer p, Mob mob, int m, double hit, double div) {
			super(p, mob, hit, div, 90, BossEvent.BossBarColor.PURPLE);
			this.m = m;
		}
		void onWin() {
			Cultivator c = ServerLogic.get(p);
			Rules.duelWin(c, ServerLogic.env(p));
			ServerLogic.celebrate(p, "Heart demon defeated", "Your will is your own.");
		}
		void onLose() { Rules.duelLose(ServerLogic.get(p), ServerLogic.env(p)); }
	}

	/**
	 * A formal bout against a cultivator, a puppet or a phantom: a sect's test, a duel for rank, a floor of the trial
	 * pagoda. gap: how many realms the foe stands above the player (below, if negative).
	 */
	public static String spar(ServerPlayer p, String body, String skin, String name, double gap, int seconds, Vec3 at, Runnable onWin, Runnable onLose) {
		return spar(p, body, skin, 0, name, gap, seconds, at, onWin, onLose);
	}

	/** 2.5.1.7: the same bout with the foe's look code (world/Looks.code; 0 = none), so a family member spars in their own face (D-L6). */
	public static String spar(ServerPlayer p, String body, String skin, int look, String name, double gap, int seconds, Vec3 at, Runnable onWin, Runnable onLose) {
		if (of(p) != null) return "Finish what is in front of you first.";
		double k = Math.pow(1.6, Math.max(-4, Math.min(4, gap)));
		double atk = Math.max(2, p.getAttributeValue(Attributes.ATTACK_DAMAGE));
		double health = Math.max(12, Math.min(1000, 7 * atk * k));
		Mob mob = spawn(p, body, 1.0, health, Component.literal(name).withStyle(ChatFormatting.YELLOW), at == null ? p.position() : at, 4);
		if (mob == null) return "There is no room here for a bout.";
		if (mob instanceof com.myriadthunder.creature.Npc n) { n.temp = true; n.setSkin(skin); if (look != 0) n.setLook(look); }
		Spar s = new Spar(p, mob, p.getMaxHealth() * 0.11 * k, seconds, onWin, onLose);
		Cultivator c = ServerLogic.get(p);
		if (c.created) { s.press = Combat.pressure(gap, Rules.derive(c).pressRes); s.gulf = Combat.gulf(gap); }
		BY_PLAYER.put(p.getUUID(), s);
		BY_MOB.put(mob.getUUID(), s);
		s.boss.addPlayer(p);
		return null;
	}

	static final class Spar extends Fight {
		final Runnable w, l;
		Spar(ServerPlayer p, Mob mob, double hit, int seconds, Runnable w, Runnable l) {
			super(p, mob, hit, 1, seconds, BossEvent.BossBarColor.YELLOW);
			this.w = w; this.l = l;
		}
		void onWin() { if (w != null) w.run(); }
		void onLose() { if (l != null) l.run(); }
	}

	/* ===================================================================== 2.4.35: the trial by lightning */

	/**
	 * Core to elder: stand Trials.STORM_SECONDS under heavenly lightning on the arena. Sparks mark where each bolt will
	 * fall; step out of the mark. From half time a second bolt falls beside the first. Nobody dies: at Trials.STORM_FAIL
	 * of your health the trial is lost.
	 */
	public static String storm(ServerPlayer p, Vec3 centre, Runnable onWin, Runnable onLose) {
		if (of(p) != null) return "Finish what is in front of you first.";
		Storm s = new Storm(p, centre, onWin, onLose);
		BY_PLAYER.put(p.getUUID(), s);
		s.boss.addPlayer(p);
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 2f, 0.6f);
		return null;
	}

	static final class Storm extends Session {
		final Vec3 centre;
		final Runnable w, l;
		final ServerBossEvent boss;
		final int limit = com.myriadthunder.core.Trials.STORM_SECONDS * 20;
		Vec3[] marks;
		int land = -1;
		Storm(ServerPlayer p, Vec3 centre, Runnable w, Runnable l) {
			super(p);
			this.centre = centre; this.w = w; this.l = l;
			boss = new ServerBossEvent(UUID.randomUUID(), V6Logic.of(com.myriadthunder.core.Lang.k(com.myriadthunder.core.Lang.NS + "trial.storm.name")), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
		}
		String name() { return com.myriadthunder.core.Lang.plain(com.myriadthunder.core.Lang.k(com.myriadthunder.core.Lang.NS + "trial.storm.name")); }
		void tick() {
			ServerLevel lv = p.level();
			if (!p.isAlive() || p.distanceToSqr(centre) > com.myriadthunder.core.Trials.STORM_LEAVE * com.myriadthunder.core.Trials.STORM_LEAVE) { lose("trial.storm.left"); return; }
			boss.setProgress((float) Math.max(0, 1 - age / (double) limit));
			if (age >= limit) { finish(true); return; }
			if (land < 0 && age % com.myriadthunder.core.Trials.STORM_EVERY == 10 && age + com.myriadthunder.core.Trials.STORM_WARN < limit) {
				var r = p.getRandom();
				Vec3 a = new Vec3(p.getX() + (r.nextDouble() - 0.5) * 2, p.getY(), p.getZ() + (r.nextDouble() - 0.5) * 2);
				if (age * 2 >= limit) {
					double ang = r.nextDouble() * Math.PI * 2;
					marks = new Vec3[]{a, new Vec3(a.x + Math.cos(ang) * 4.5, a.y, a.z + Math.sin(ang) * 4.5)};
				} else marks = new Vec3[]{a};
				land = age + com.myriadthunder.core.Trials.STORM_WARN;
			}
			if (land >= 0 && age < land && age % 3 == 0) {
				double rr = com.myriadthunder.core.Trials.STORM_RADIUS;
				for (Vec3 m : marks) for (int k = 0; k < 12; k++) {
					double ang = k * Math.PI / 6 + age * 0.1;
					lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, m.x + Math.cos(ang) * rr, m.y + 0.15, m.z + Math.sin(ang) * rr, 1, 0, 0, 0, 0);
				}
			}
			if (land >= 0 && age >= land) {
				land = -1;
				boolean hit = false;
				for (Vec3 m : marks) {
					LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(lv, EntitySpawnReason.TRIGGERED);
					if (bolt != null) { bolt.setVisualOnly(true); bolt.snapTo(m.x, m.y, m.z); lv.addFreshEntity(bolt); }
					hit |= com.myriadthunder.core.Trials.struck(p.getX(), p.getZ(), m.x, m.z);
				}
				if (hit) {
					double share = com.myriadthunder.core.Trials.afterStrike(p.getHealth() / p.getMaxHealth());
					p.setHealth((float) Math.max(1, share * p.getMaxHealth()));
					lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_HURT_ON_FIRE, SoundSource.PLAYERS, 1f, 1f);
					lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.2);
					if (share <= com.myriadthunder.core.Trials.STORM_FAIL) { lose("trial.storm.fell"); return; }
				}
			}
			if (age % 20 == 0) boss.setName(Component.literal(name() + "  " + Math.max(0, (limit - age) / 20) + " s"));
		}
		void lose(String key) {
			ServerLogic.say(p, com.myriadthunder.core.Lang.k(com.myriadthunder.core.Lang.NS + key));
			finish(false);
		}
		void finish(boolean won) {
			boss.removeAllPlayers();
			end(this);
			if (!won) p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.25f));
			if (won) { if (w != null) w.run(); } else if (l != null) l.run();
		}
		void abort() { boss.removeAllPlayers(); end(this); }
	}

	/** Tests: end the lightning trial at once, won or lost. */
	public static boolean settleStorm(ServerPlayer p, boolean won) {
		if (!(of(p) instanceof Storm s)) return false;
		s.finish(won);
		return true;
	}

	/* ===================================================================== region masters */

	/** Right-click on the altar: the choice of master, with the honest odds of the one above when you stand at your Peak. */
	public static void altar(ServerPlayer p, BlockPos altar) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ServerLogic.say(p, "Begin your cultivation first (press K)."); return; }
		Rules.D d = Rules.derive(c);
		String J = Lang.NS + "jump.";
		int tier = Jump.tier(c, d);
		com.myriadthunder.world.SectLife.Talk t = new com.myriadthunder.world.SectLife.Talk(Lang.k(J + "title"), Lang.plain(Lang.k(J + "sub", (c.path().qi() && d.tau == d.tauC ? Data.REALMS[Math.min(c.r, 11)].name() : Rules.martialName(c.ms)))));
		t.opt(Lang.k(J + "here", Data.REGIONS[tier].name()), null, true, q -> challengeMaster(q, altar, 0));
		if (tier > 1) t.opt(Lang.k(J + "below", Data.REGIONS[tier - 1].name()), null, true, q -> challengeMaster(q, altar, -1));
		String why = Jump.whyNot(c, d);
		if (why == null) {
			int up = (int) Math.floor(d.tau) + 1;
			double[] o = Jump.odds(c);
			t.say(Lang.k(J + "odds", Math.round(100 * o[0]), Math.round(100 * o[1]), Math.round(100 * Combat.pressure(1, d.pressRes))));
			t.say(Lang.k(J + "pays"));
			t.opt(Lang.k(J + "above", Data.REGIONS[up].name()), null, true, q -> challengeMaster(q, altar, 1));
		} else t.say(why);
		com.myriadthunder.world.SectLife.show(p, t);
	}

	public static void challengeMaster(ServerPlayer p, BlockPos altar, boolean lower) { challengeMaster(p, altar, lower ? -1 : 0); }

	/** shift: -1 the master below, 0 your own region's, +1 the master a realm above (from the Peak only). */
	public static void challengeMaster(ServerPlayer p, BlockPos altar, int shift) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ServerLogic.say(p, "Begin your cultivation first (press K)."); return; }
		if (of(p) != null) { bar(p, "Finish what is in front of you first.", ChatFormatting.RED); return; }
		Rules.D d = Rules.derive(c);
		int tier = Jump.tier(c, d);
		if (shift < 0 && tier > 1) tier--;
		boolean above = false;
		if (shift > 0) {
			String why = Jump.whyNot(c, d);
			if (why != null) { ServerLogic.say(p, why); return; }
			tier = (int) Math.floor(d.tau) + 1;
			above = true;
		}
		if (c.killsSinceWin < Data.MASTER_HEAL_KILLS) {
			ServerLogic.say(p, "The altar is quiet. The masters gather their strength: defeat " + (Data.MASTER_HEAL_KILLS - c.killsSinceWin) + " more foes first." + (p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL ? " In these peaceful lands they also rest with time: about " + Math.max(1, (Data.MASTER_HEAL_KILLS - c.killsSinceWin) * Data.PEACE_REST / 60) + " minutes." : ""));
			return;
		}
		Data.Region R = Data.REGIONS[tier];
		Data.Master M = R.master();
		Tune t = Tune.get();
		int losses = Math.min(Data.MASTER_WEAKEN_MAX, c.masterLosses[tier]);
		double weak = 1 - Data.MASTER_WEAKEN * losses;
		// fixed for its tier: a typical cultivator who has just reached it needs about thirty full blows
		double kExp = Rules.expectedK(tier, 0);
		double atkExp = Math.max(0, Math.log(kExp) / Math.log(2));
		double hpExp = Math.max(0, 2.5 * Math.log(kExp) / Math.log(2));
		double health = (atkExp + 6) * 1.2 * 30 * t.masterK * weak;
		double hit = (20 + hpExp) * 0.12 * t.masterK * weak;
		Vec3 at = Vec3.atBottomCenterOf(altar.above());
		Mob mob = spawn(p, M.body(), M.scale(), Math.min(1024, health), Component.literal(M.name()).withStyle(ChatFormatting.GOLD), at, 3);
		if (mob == null) { ServerLogic.say(p, "The master cannot take shape here. Clear the space around the altar."); return; }
		Master s = new Master(p, mob, tier, M, hit, Math.max(1, health / 1024.0));
		s.above = above;
		s.press = Combat.pressure(tier - d.tau, d.pressRes);
		s.gulf = Combat.gulf(tier - d.tau);
		if (s.press > 0.005) bar(p, V6Logic.of(Lang.k(Lang.NS + "jump.pressure", Math.round(100 * s.press))).getString(), ChatFormatting.LIGHT_PURPLE);
		BY_PLAYER.put(p.getUUID(), s);
		BY_MOB.put(mob.getUUID(), s);
		s.boss.addPlayer(p);
		StringBuilder ab = new StringBuilder();
		for (String a : M.abilities()) { if (ab.length() > 0) ab.append("; "); ab.append(Data.ABILITY_TEXT.getOrDefault(a, a)); }
		ServerLogic.say(p, "The " + M.name() + " of " + R.name() + " answers your challenge (" + M.el().label + ": " + ab + "). Defeat it within " + Data.BOSS_TIME + " seconds."
			+ (losses > 0 ? " It still bears the wounds of your last " + losses + " attempt(s)." : ""));
		p.level().playSound(null, at.x, at.y, at.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.7f, 1.3f);
	}

	static final class Master extends Fight {
		final int tier;
		final Data.Master M;
		boolean above;
		Master(ServerPlayer p, Mob mob, int tier, Data.Master M, double hit, double div) {
			super(p, mob, hit, div, Data.BOSS_TIME, BossEvent.BossBarColor.YELLOW);
			this.tier = tier; this.M = M;
		}
		boolean has(String a) { for (String s : M.abilities()) if (s.equals(a)) return true; return false; }

		@Override void fightTick() {
			ServerLevel lv = p.level();
			if (has("regen") && age % 20 == 0) mob.heal(mob.getMaxHealth() * 0.01f);
			if (has("thunder") && age % 120 == 60) {
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(lv, EntitySpawnReason.TRIGGERED);
				if (bolt != null) { bolt.setVisualOnly(true); bolt.snapTo(p.getX(), p.getY(), p.getZ()); lv.addFreshEntity(bolt); }
				Rules.D d = Rules.derive(ServerLogic.get(p));
				p.hurtServer(lv, lv.damageSources().lightningBolt(), (float) (hit * 0.6 * (1 - d.lr)));
			}
			if (has("shield") && age < 160 && age % 10 == 0) lv.sendParticles(ParticleTypes.ENCHANTED_HIT, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 6, 0.6, 0.6, 0.6, 0.1);
		}

		@Override float outgoing(float vanilla) {
			double h = hit;
			// inside the player's wait between blows this one is refused: no count, no proc (Fable's finding)
			if (waiting(p)) return (float) (h * (has("void") ? 1.3 : 1));
			hits++;
			if (has("enrage") && mob.getHealth() < mob.getMaxHealth() * 0.5f) h *= 1.5;
			if (has("double") && hits % 3 == 0) h *= 2;
			if (has("void")) h *= 1.3;
			if (has("burn")) p.igniteForSeconds(3);
			if (has("stun") && ServerLogic.RNG.nextDouble() < 0.2) {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 4));
				p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1));
				bar(p, "Stunned!", ChatFormatting.YELLOW);
			}
			if (has("drain")) mob.heal((float) (h * 0.5));
			return (float) h;
		}

		@Override float incoming(float amount) {
			double a = amount / div;
			if (has("shield") && age < 160) a *= 0.6;
			Rules.D d = DamagePipeline.derived(p, ServerLogic.get(p));
			a *= Data.phaseMult(d.phase, M.el().phase);
			a *= 1 - press; // realm pressure: a master above you takes your blows lightly
			return (float) a;
		}

		void onWin() {
			Cultivator c = ServerLogic.get(p);
			c.masterWins[tier]++;
			c.masterLosses[tier] = 0;
			c.killsSinceWin = 0;
			Rules.addMerit(c, 20 * Math.pow(1.9, tier));
			int n = above ? Jump.DROPS : 1;
			ServerLogic.give(p, ModContent.ingredient(Ingredient.MASTER_CORE, tier, n));
			ServerLogic.give(p, ModContent.ingredient(Ingredient.BEAST_CORE, tier, 2 * n));
			ServerLogic.give(p, ModContent.ingredient(Ingredient.HERB_RARE, tier, 2 * n));
			for (int i = 0; i < n; i++) V6Logic.masterFragment(p, tier);
			if (ServerLogic.RNG.nextDouble() < Data.BLOOD_MASTER_DROP * n) { ServerLogic.give(p, new net.minecraft.world.item.ItemStack(V6Wares.BLOOD_ESSENCE_PILL)); ServerLogic.say(p, Lang.k(Lang.NS + "jump.blood_drop")); }
			ServerLogic.celebrate(p, M.name() + " defeated", "You take its " + Data.REGIONS[tier].bossCore() + ".");
			ServerLogic.fireKill(p, mob, true, 0); // gap 0: the altar rolls its own Heaven-Defying encounter (Jump.win)
			if (above) {
				c.killsAbove++;
				ServerLogic.say(p, Lang.k(Lang.NS + "jump.won"));
				for (String m : Jump.win(c, tier, ServerLogic.RNG)) ServerLogic.say(p, m);
				c.regions = Math.max(c.regions, tier);
			}
		}

		void onLose() {
			Cultivator c = ServerLogic.get(p);
			c.masterLosses[tier]++;
			ServerLogic.say(p, "The " + M.name() + " withdraws. Its wounds stay: each attempt leaves it " + Math.round(Data.MASTER_WEAKEN * 100) + "% weaker.");
		}
	}

	/* ===================================================================== shared */

	static Mob spawn(ServerPlayer p, String body, double scale, double health, Component name, Vec3 near, double dist) {
		ServerLevel lv = p.level();
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(body)).orElse(null);
		if (type == null) return null;
		Entity e = type.create(lv, EntitySpawnReason.TRIGGERED);
		if (!(e instanceof Mob mob)) { if (e != null) e.discard(); return null; }
		if (mob instanceof Slime slime) slime.setSize(4, false);
		Vec3 look = p.getLookAngle().multiply(1, 0, 1);
		if (look.lengthSqr() < 1e-4) look = new Vec3(1, 0, 0);
		Vec3 at = near.equals(p.position()) ? near.add(look.normalize().scale(dist)) : near;
		mob.snapTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
		setBase(mob, Attributes.SCALE, scale);
		setBase(mob, Attributes.MAX_HEALTH, health);
		setBase(mob, Attributes.FOLLOW_RANGE, 64);
		setBase(mob, Attributes.KNOCKBACK_RESISTANCE, 0.6);
		mob.setHealth((float) health);
		mob.setCustomName(name);
		mob.setCustomNameVisible(true);
		mob.setGlowingTag(true);
		mob.setPersistenceRequired();
		mob.setTarget(p);
		mob.addTag(com.myriadthunder.creature.MasterBeast.GATE_TAG);
		if (!lv.addFreshEntity(mob)) return null;
		lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 1, at.z, 40, 0.6, 1.0, 0.6, 0.05);
		return mob;
	}

	static void setBase(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) {
		AttributeInstance inst = e.getAttribute(a);
		if (inst != null) inst.setBaseValue(v);
	}

	/* ===================================================================== hooks from combat */

	/** The session mob died: whoever struck last, the gate is won. */
	public static void mobDied(LivingEntity e) {
		Session s = BY_MOB.get(e.getUUID());
		if (s instanceof Fight f) f.win();
	}

	/** A player in a gate would die: the gate is lost instead. Returns true if the death was taken over. */
	/** A status may not take hold of this creature: a gate foe across the gulf. */
	public static boolean gulfOf(LivingEntity e) { return sessionOfMob(e) instanceof Fight f && f.gulf; }

	/** Realm pressure on a player's blows against this gate foe (0 when it is none). */
	public static double pressOf(LivingEntity e) { return sessionOfMob(e) instanceof Fight f ? f.press : 0; }

	public static boolean playerWouldDie(ServerPlayer p) {
		Session s = of(p);
		if (s instanceof Fight f) { p.setHealth(1); f.lose("You fall to one knee. The fight is lost, but you live."); return true; }
		if (s instanceof Trib) { p.setHealth(1); return true; }
		return false;
	}
}
