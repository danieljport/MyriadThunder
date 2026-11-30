package com.myriadthunder.core;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The seams the Fable work package builds on (brief section 1.6, rule 4). Plain Java, no Minecraft types: positions
 * are doubles and dimensions are id strings. The Opus side fires the events and implements the request handlers; the
 * Encounter Director (F2) and the damage pipeline mixin (F3) listen and request.
 *
 * Threading: everything here is called on the server thread. Listeners must not block and must not throw (an exception
 * is caught and logged by the caller, and the listener stays registered).
 */
public final class Hooks {
	private Hooks() {}

	/* ------------------------------------------------------------------ events the server fires */

	/**
	 * A blow landed (after every rule, before Minecraft's armour). attacker or target may be null when not a living
	 * creature. ability: the ability id when it came from a cast, else null. phase: the attacker's phase name or null.
	 * gap: the target's realm minus the attacker's (players and NPCs; 0 for wild creatures). amount: final damage.
	 */
	public record DamageEvent(UUID attacker, UUID target, boolean attackerIsPlayer, boolean targetIsPlayer, String targetType,
			String ability, String phase, String combo, double gap, double amount, String dimension, double x, double y, double z) {}

	/** A player defeated a creature. tier: the player's region tier; gap: the creature's realm minus the player's (0 when unknown). */
	public record KillEvent(UUID player, String targetType, boolean master, int tier, double gap, String dimension, double x, double y, double z) {}

	public interface DamageListener { void onDamage(DamageEvent e); }
	public interface KillListener { void onKill(KillEvent e); }

	public static final List<DamageListener> DAMAGE = new CopyOnWriteArrayList<>();
	public static final List<KillListener> KILL = new CopyOnWriteArrayList<>();

	/* ------------------------------------------------------------------ requests the Director makes */

	/** The seven encounter kinds of contents section 11 (ids are fixed: lang keys and saves use them). */
	public enum EncounterKind { CAVE_ABODE, ELDER_LEGACY, JADE_SLIP, INHERITANCE_TRIAL, HEAVEN_DEFYING, SECT_WAR, BODY_TRIAL;
		public String id() { return name().toLowerCase(); }
	}

	/**
	 * Start an encounter for a player at a place. seed: makes the rewards repeatable for the same marker. tier: the
	 * region tier it belongs to. sect: for sect wars and Body Trials, the sect involved (else null).
	 */
	public record EncounterRequest(UUID player, EncounterKind kind, long seed, int tier, String sect, String dimension, double x, double y, double z) {}

	/** What the resolver says: accepted (the player sees the dialogue), or refused with a reason for the Director's log. */
	public record EncounterTicket(boolean accepted, String id, String reason) {}

	public interface EncounterResolver {
		EncounterTicket request(EncounterRequest r);
		/** Called by the Director when a marker expires or its chunk unloads before the player acts on it. */
		default void cancel(String ticketId) {}
	}

	/** Spawn rival disciples of a sect near a player (sect wars, contested regions). tau: their strength on the cultivation ladder. */
	public record RivalSpawnRequest(UUID player, String sect, String againstSect, int count, double tau, String dimension, double x, double y, double z) {}

	public interface RivalSpawner { int spawn(RivalSpawnRequest r); }

	/** Set by the Opus side at start-up (wave 5 and wave 4). Null until then: the Director must check. */
	public static volatile EncounterResolver encounters;
	public static volatile RivalSpawner rivals;

	/* ------------------------------------------------------------------ firing */

	public static void fire(DamageEvent e) {
		for (DamageListener l : DAMAGE) {
			try { l.onDamage(e); } catch (RuntimeException ex) { log(ex); }
		}
	}

	public static void fire(KillEvent e) {
		for (KillListener l : KILL) {
			try { l.onKill(e); } catch (RuntimeException ex) { log(ex); }
		}
	}

	/** Where listener errors go (the mod sets a logger; the bot prints). */
	public static volatile java.util.function.Consumer<RuntimeException> errors = Throwable::printStackTrace;
	static void log(RuntimeException ex) { errors.accept(ex); }
}
