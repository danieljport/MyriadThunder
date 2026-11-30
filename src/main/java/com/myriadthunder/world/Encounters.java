package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Abilities;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.EncounterRules;
import com.myriadthunder.core.EncounterRules.Gift;
import com.myriadthunder.core.EncounterRules.Outcome;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Hooks.EncounterKind;
import com.myriadthunder.core.Jump;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.world.DirectorCore.Marker;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Release 2.4.32: opening an encounter. The Encounter Director has stood the things in the world since 2.3.0 and a
 * player could click them, but nothing answered: the resolver the Director asks ({@link Hooks#encounters}) was never
 * set and no one listened for the click. This is both.
 *
 * Right-click the thing itself. A cave abode, an elder's seat and a jade slip give what {@link EncounterRules} says;
 * a Heaven-Defying place gives its gift; an inheritance trial and a Body Trial are a fight first. When it is opened the
 * marker leaves the Director's list and what stood there goes down to a spent ruin ({@link Director#claim}), which
 * stays and cannot be claimed again (Daniel, 2026-11-19). A sect war's standard only says what to do: its raiders are
 * the encounter.
 */
public final class Encounters {
	private Encounters() {}

	private static final String P = Lang.NS + "encounter.";

	public static void init() {
		Hooks.encounters = new Hooks.EncounterResolver() {
			@Override public Hooks.EncounterTicket request(Hooks.EncounterRequest r) {
				return new Hooks.EncounterTicket(true, "enc-" + Long.toHexString(r.seed()) + "-" + r.kind().id(), null);
			}
		};
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register(Encounters::useEntity);
	}

	/** Nothing is kept between worlds: a trial under way belongs to the fight (Gates), which clears itself. */
	public static void clear() {}

	/** A right-click on an entity: if it is part of an encounter (or of its ruin) this answers; otherwise the click passes. */
	public static InteractionResult useEntity(Player player, Level level, InteractionHand hand, Entity e, EntityHitResult hit) {
		if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
		boolean spent = Director.spent(e);
		if (!spent && Director.markerId(e) == null) return InteractionResult.PASS;
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;   // one answer a click, not two
		if (spent) { ServerLogic.say(p, Lang.k(P + "spent")); return InteractionResult.SUCCESS; }
		open(p, e);
		return InteractionResult.SUCCESS;
	}

	static void open(ServerPlayer p, Entity e) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ServerLogic.say(p, Lang.k(P + "begin")); return; }
		Marker m = Director.marker(p, e);
		if (m == null) { ServerLogic.say(p, Lang.k(Director.markerId(e) == null ? P + "faded" : P + "other")); return; }
		open(p, c, m);
	}

	/** Open a marker for its player. The click calls this; so do the tests. */
	public static void open(ServerPlayer p, Cultivator c, Marker m) {
		EncounterKind kind = m.kind();
		String why = EncounterRules.whyNot(c, kind);
		if (why != null) { ServerLogic.say(p, why); return; }
		Outcome o = EncounterRules.plan(c, kind, m.seed, m.tier);
		switch (o.gift()) {
			case NONE -> ServerLogic.say(p, Lang.k(P + "war", sectName(m.sect)));
			case TRIAL -> trial(p, c, m, kind);
			case DEFY -> { give(p, c, m, Jump.heavenDefying(c, new java.util.Random(m.seed >>> 1)), kind); }
			default -> give(p, c, m, apply(p, c, o), kind);
		}
	}

	/* ------------------------------------------------------------------ the gift */

	/** Hand over what an outcome holds. Returns the line to say. */
	static String apply(ServerPlayer p, Cultivator c, Outcome o) {
		switch (o.gift()) {
			case METHOD: {
				Methods.Method m = Methods.get(o.id());
				if (m != null && Methods.learn(c, m.id())) return Lang.k(P + "gift.method", Lang.k(m.key()));
				return Lang.k(P + "gift.none");
			}
			case METHOD_SCROLL: {
				Methods.Method m = Methods.get(o.id());
				if (m == null) return Lang.k(P + "gift.none");
				ServerLogic.give(p, V6Wares.methodScroll(o.grade(), m.id()));
				return Lang.k(P + "gift.method_scroll", Lang.k(m.key()));
			}
			case ABILITY_SCROLL: {
				Abilities.Ability a = Abilities.get(o.id());
				if (a == null) return Lang.k(P + "gift.none");
				ServerLogic.give(p, V6Wares.abilityScroll(o.grade(), a.id()));
				return Lang.k(P + "gift.ability_scroll", Lang.k(a.key()));
			}
			case CRYSTALS: {
				int g = Math.max(0, Math.min(Wares.CRYSTAL_ITEM.length - 1, o.grade()));
				ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[g], o.count()));
				return Lang.k(P + "gift.crystals", o.count());
			}
			default:
				return Lang.k(P + "gift.none");
		}
	}

	/** Say what was found, write it in the chronicle, show it, and let the scene go down to its ruin. */
	static void give(ServerPlayer p, Cultivator c, Marker m, String line, EncounterKind kind) {
		ServerLogic.say(p, line);
		c.chronicle.add(Lang.say(P + "chronicle", "Life %s: came upon %s, at %s.", c.lives, Lang.plain(Lang.k(Lang.NS + "encounter." + kind.id())), Rules.hours(c)));
		finish(p, m);
	}

	/** The marker is answered: effects, a new view for the client, and the ruin. */
	static void finish(ServerPlayer p, Marker m) {
		ServerLevel lv = p.level();
		Director.claim(p, m.id);
		lv.sendParticles(ParticleTypes.ENCHANT, m.x + 0.5, m.y + 1.2, m.z + 0.5, 60, 0.7, 0.8, 0.7, 0.5);
		lv.playSound(null, m.x + 0.5, m.y + 1, m.z + 0.5, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.1f);
		ServerLogic.sendView(p, true);
	}

	/* ------------------------------------------------------------------ the fights */

	/** An inheritance trial or a Body Trial: a bout beside the thing. A win pays; a loss closes it for good. */
	static void trial(ServerPlayer p, Cultivator c, Marker m, EncounterKind kind) {
		boolean body = kind == EncounterKind.BODY_TRIAL;
		Vec3 at = new Vec3(m.x + 0.5, m.y, m.z + 0.5).add(2.5, 0, 0);
		String w = Gates.spar(p, "myriadthunder:cultivator", "puppet", Lang.plain(Lang.k(P + (body ? "puppet" : "guardian"))), EncounterRules.TRIAL_GAP, EncounterRules.TRIAL_SECONDS, at,
			() -> {
				Cultivator now = ServerLogic.get(p);
				if (body) ServerLogic.say(p, Sects.trialWon(now));
				else {
					ServerLogic.say(p, Lang.k(P + "trial.won"));
					ServerLogic.say(p, apply(p, now, EncounterRules.prize(now, m.seed, m.tier)));
				}
				now.chronicle.add(Lang.say(P + "chronicle", "Life %s: came upon %s, at %s.", now.lives, Lang.plain(Lang.k(Lang.NS + "encounter." + kind.id())), Rules.hours(now)));
				finish(p, m);
			},
			() -> {
				if (body) ServerLogic.get(p).trialCd = Sects.TRIAL_CD;
				ServerLogic.say(p, Lang.k(P + "trial.lost"));
				finish(p, m);
			});
		if (w != null) { ServerLogic.say(p, w); return; }
		ServerLogic.say(p, Lang.k(P + "trial.start", EncounterRules.TRIAL_SECONDS));
	}

	private static String sectName(String id) {
		if (id != null) for (Data.Sect s : Data.SECTS) if (s.id().equals(id)) return s.name();
		return "a rival sect";
	}
}
