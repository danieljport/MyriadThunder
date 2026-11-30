package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Rules;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a blow travels from Minecraft to the rules of a fight and back. The rules themselves are in
 * {@link CombatHooks#scale} and {@link V6Logic#onHurt}; this class decides when they are asked, and sees that
 * they are asked once and cheaply. The mixin on LivingEntity calls {@link #enter}, {@link #begin},
 * {@link #scale} and {@link #leave}.
 *
 * What it keeps:
 * 1. Once. A blow is worked out after every refusal (see the mixin), so a refused blow costs nothing and a mod
 *    that refuses a blow to deal it again has it worked out once. A blow struck again on the same target with
 *    the same source while the first is still in flight (another mod dealing it anew from inside) is let
 *    through as it is.
 * 2. Only where the rules have a say. Damage in which no player, gate foe or creature under a status has a
 *    part is passed through untouched ({@link #BYPASS}).
 * 3. Nothing made on the way. The blows in flight are kept in frames that are made once; what the rules derive
 *    from a cultivator is worked out once a tick, not several times a blow ({@link #derived}).
 *
 * It also keeps the time of burst consumables honest across a logout ({@link #away}), lets a follow-up blow
 * land inside the wait between blows ({@link #ready}) and spreads the running down of statuses over the ticks
 * of a second ({@link #statuses}).
 */
public final class DamagePipeline {
	private DamagePipeline() {}

	/** MT_PIPE=off: the rules are not asked at all, and every blow is Minecraft's own. For telling a fault of ours from another mod's. */
	public static final boolean OFF = "off".equals(System.getenv("MT_PIPE"));
	/** Pass damage through untouched when the rules have no say in it. MT_PIPE=all asks the rules about every blow, as 2.0.0 did. */
	public static boolean BYPASS = !"all".equals(System.getenv("MT_PIPE"));

	/* ------------------------------------------------------------------ blows in flight */

	private static final class Frame { LivingEntity target; DamageSource source; boolean scaled; }

	/** A blow inside a blow inside a blow: reflection, chains and the like. Sixteen deep is far past anything real; a deeper blow is still worked out, but is not remembered. */
	private static final Frame[] FRAMES = new Frame[16];
	static { for (int i = 0; i < FRAMES.length; i++) FRAMES[i] = new Frame(); }
	private static int depth;

	/** Counts since the server started: blows the rules worked out, passed through untouched, struck again in flight, dropped inside the wait, and frames tidied away after a blow that did not end where blows end. */
	public static long blows, passed, repeats, dropped, mended;
	/** What the rules made of the last blow they worked out (for tests). */
	public static float lastIn, lastOut;

	private static void clear(Frame f) { f.target = null; f.source = null; f.scaled = false; }

	/**
	 * A blow on this target has passed every refusal and is about to be weighed. From here hurtServer has two ends,
	 * and {@link #leave} is at both. Do not count from the head of hurtServer: a blow refused by a mod's ALLOW_DAMAGE,
	 * a dodge among them, leaves the method by a way no injection of ours sees, and the count creeps up.
	 */
	public static void enter(LivingEntity target) {
		int d = depth++;
		if (d < FRAMES.length) { Frame f = FRAMES[d]; f.target = target; f.source = null; f.scaled = false; }
	}

	/**
	 * The blow on this target ends. If the frame on top is not this target's, blows inside this one were ended early
	 * by another mod's cancelling injection: their frames are tidied away with it.
	 */
	public static void leave(LivingEntity target) {
		int d = depth - 1;
		if (d < 0) return;
		if (d < FRAMES.length && FRAMES[d].target != target) {
			int i = d - 1;
			while (i >= 0 && FRAMES[i].target != target) i--;
			if (i < 0) return;
			for (; d > i; d--) { clear(FRAMES[d]); mended++; }
		}
		if (d < FRAMES.length) clear(FRAMES[d]);
		depth = d;
	}

	/** How many blows are in flight (for tests: none, between blows). */
	public static int inFlight() { return depth; }

	/** Whether the rules are to be asked about this blow at all. Call it after {@link #enter}. */
	public static boolean begin(LivingEntity target, DamageSource source, float amount) {
		if (OFF || !(amount > 0)) return false;
		for (int i = Math.min(depth - 1, FRAMES.length) - 1; i >= 0; i--) {
			Frame o = FRAMES[i];
			if (o.scaled && o.target == target && o.source == source) { repeats++; return false; }
		}
		if (BYPASS && !involved(target, source.getEntity())) { passed++; return false; }
		return true;
	}

	/** Whether the rules have any say in a blow: a player on either side, a gate foe struck, a creature under a status striking, or someone listening for blows. */
	static boolean involved(LivingEntity target, Entity by) {
		if (target instanceof ServerPlayer || by instanceof ServerPlayer) return true;
		if (!Hooks.DAMAGE.isEmpty()) return true;
		if (Gates.sessionOfMob(target) != null) return true;
		return by instanceof LivingEntity a && !V6Logic.MOBS.isEmpty() && V6Logic.MOBS.containsKey(a);
	}

	/** Ask the rules. */
	public static float scale(LivingEntity target, ServerLevel level, DamageSource source, float amount) {
		int d = depth - 1;
		if (d >= 0 && d < FRAMES.length) { Frame f = FRAMES[d]; f.source = source; f.scaled = true; }
		blows++;
		float out = CombatHooks.scale(target, level, source, amount);
		lastIn = amount; lastOut = out;
		return out;
	}

	/** A blow dropped before the rules, inside the wait between blows: Minecraft refuses a blow of nothing. */
	public static float drop() { dropped++; return 0; }

	/**
	 * Let the next blow on this creature land in full although it was struck a moment ago: for casts, damage over
	 * time, reflection and chains. In 26.3 the wait between blows is damageCooldownTime; setInvulnerableTime, which
	 * did this in older versions, is now another thing and does not.
	 */
	public static void ready(LivingEntity t) { t.damageCooldownTime = 0; }

	/* ------------------------------------------------------------------ what the rules derive, once a tick */

	private static final class Slot { Cultivator c; int tick = -1; Rules.D d; double burst; }
	private static final Map<ServerPlayer, Slot> DERIVED = new WeakHashMap<>();
	/** How often {@link Rules#derive} was run for a blow, and how often it was spared. */
	public static long derives, spared;

	private static Slot slot(ServerPlayer p, Cultivator c) {
		Slot s = DERIVED.get(p);
		if (s == null) DERIVED.put(p, s = new Slot());
		int now = p.level().getServer().getTickCount();
		if (s.c != c || s.tick != now) {
			s.c = c; s.tick = now;
			s.d = Rules.derive(c);
			s.burst = Rules.burst(c);
			derives++;
		} else spared++;
		return s;
	}

	/**
	 * What the rules derive from a cultivator, for the blows of this tick. It is worked out once a tick for each
	 * player and no more: a change to the cultivator shows in the next tick's blows, a twentieth of a second on.
	 * Use it on the path of a blow only; everything else calls {@link Rules#derive} as before.
	 */
	public static Rules.D derived(ServerPlayer p, Cultivator c) { return slot(p, c).d; }

	/** {@link Rules#burst} for the blows of this tick. */
	public static double burst(ServerPlayer p, Cultivator c) { return slot(p, c).burst; }

	/** Forget what was derived, so that the next blow sees the cultivator as it is now (for tests and for code that changes a cultivator and strikes in one breath). */
	public static void fresh() { for (Slot s : DERIVED.values()) s.tick = -1; }

	/* ------------------------------------------------------------------ bursts across a logout */

	/** A timed effect that is a burst consumable: Blood Essence and sect talismans. */
	public static boolean isBurst(String key) { return key.equals("blood_essence") || key.startsWith("talisman_"); }

	/**
	 * A player comes back after sec seconds away: their burst consumables have run down by as much, so that a burst
	 * cannot be put by for later by logging out. Other timed effects (a meal) wait for the player as before.
	 */
	public static void away(Cultivator c, double sec) {
		if (sec <= 0 || c.status == null || c.status.isEmpty()) return;
		for (Iterator<Map.Entry<String, Double>> it = c.status.entrySet().iterator(); it.hasNext();) {
			Map.Entry<String, Double> e = it.next();
			if (!isBurst(e.getKey())) continue;
			double left = e.getValue() - sec;
			if (left <= 0) it.remove(); else e.setValue(left);
		}
	}

	/* ------------------------------------------------------------------ statuses, a few creatures a tick */

	/** Creatures whose statuses run down in one tick, at most. With no more than twenty times this many under a status, each is seen to once a second. */
	public static int STATUS_CAP = 16;
	private static final ArrayList<LivingEntity> ROUND = new ArrayList<>();
	private static int at, each = 1;
	private static long began = Long.MIN_VALUE / 2;
	/** The most creatures seen to in one tick, and how many in all (for tests). */
	public static int statusMost;
	public static long statusSeen;

	/**
	 * Run down the statuses of creatures: a round goes through every creature under a status once, a few a tick,
	 * and a new round begins a second after the last began or when it ends, whichever is later. Each creature is
	 * told how long it has been since it was last seen to, so a status lasts as long as it says however many
	 * creatures carry one. 2.3.0 saw to all of them in one tick, once a second.
	 */
	static void statuses(MinecraftServer server, long now) {
		if (now < began) statusReset();   // 2.5.1.8 (review H1): a new server's tick count starts at 0 again
		if (at >= ROUND.size()) {
			if (now - began < 20 || V6Logic.MOBS.isEmpty()) return;
			ROUND.clear();
			ROUND.addAll(V6Logic.MOBS.keySet());
			at = 0;
			began = now;
			each = Math.max(1, Math.min(STATUS_CAP, (ROUND.size() + 19) / 20));
		}
		int n = 0;
		while (at < ROUND.size() && n < each) {
			LivingEntity t = ROUND.get(at++);
			V6Logic.MobSt ms = V6Logic.MOBS.get(t);
			if (ms == null) continue;
			double dt = ms.last == 0 ? 1 : Math.min(30, (now - ms.last) / 20.0);
			ms.last = now;
			if (V6Logic.creature(server, t, ms, dt)) V6Logic.MOBS.remove(t);
			n++;
		}
		statusSeen += n;
		if (n > statusMost) statusMost = n;
		if (at >= ROUND.size()) { ROUND.clear(); at = 0; }
	}

	/* ------------------------------------------------------------------ for tests */

	/** A player's blow counters: {blows counted towards Manifestation, blows counted towards Edge}. */
	public static int[] counts(ServerPlayer p) { return new int[]{ServerLogic.live(p).manifestCount, V6Logic.ps(p).hits}; }

	/** How many creatures are under a status. */
	public static int underStatus() { return V6Logic.MOBS.size(); }

	/** Seconds left of a status on a creature, or -1 if it carries none of that name. */
	public static double statusLeft(LivingEntity t, String id) {
		V6Logic.MobSt ms = V6Logic.MOBS.get(t);
		com.myriadthunder.core.Status.Inst x = ms == null ? null : ms.st.on.get(id);
		return x == null ? -1 : x.left;
	}

	/** One tick of running statuses down, at a time of the caller's choosing (the server calls it with its own tick count). */
	public static void statusTick(MinecraftServer server, long now) { statuses(server, now); }

	/** Start the rounds afresh, as when the server starts. */
	public static void statusReset() { ROUND.clear(); at = 0; began = Long.MIN_VALUE / 2; statusMost = 0; }

	/** Once a tick, from {@link V6Logic#tick}. */
	static void tick(MinecraftServer server) {
		if (depth != 0) {   // no blow outlives a tick: if one ended in an exception, the count starts clean
			for (int i = Math.min(depth, FRAMES.length) - 1; i >= 0; i--) clear(FRAMES[i]);
			mended += depth;
			depth = 0;
		}
		statuses(server, server.getTickCount());
	}
}
