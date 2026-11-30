package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.ImperialSupport;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 2.5.1.7: Imperial Support in the world: whose side a body is on, the wards, the scaling of a blow, and what withdraws it
 * (release design w517/design.md, section 3.3 item 2, D-I3 to D-I9). OWNER: WP-I.
 *
 * Player side only (D-I4): the factor applies when a player strikes an unorthodox body (any blow whose source entity is the
 * player, so casts, arrows and flying swords count) or an unorthodox body strikes a player. NPC against NPC is untouched,
 * DamagePipeline.involved is not widened, and nothing here draws a random number. Old and new worlds are the same: nothing
 * is read from or written to a plan, and the only state is the holder's Cultivator.status keys (ImperialSupport.KEY and
 * WITHDRAWN, seconds left, faded by Rules.tickOwn like any timed effect; across a logout the seconds wait, D-I7).
 */
public final class ImperialGlue {
	private ImperialGlue() {}

	/** The last call's amount in and out, and how many calls acted (DamageTour reads them, D-I9). */
	public static volatile float lastIn, lastOut;
	public static volatile long calls;

	/** The fade as one boxed value, so a blow makes nothing on the way. */
	private static final Double FADE = ImperialSupport.FADE_SEC;

	/**
	 * The sect a body fights for when it is unorthodox (D-I3), else null: a rival raider or spy by its own sect, else a member
	 * of a sect or camp site of an unorthodox sect. Family, estate, hamlet and town sites never count, nor do the other bodies
	 * that stand for no site (sparring partners, puppets, visitors, escorts).
	 */
	public static String sideOf(Npc n) {
		if (n == null) return null;
		if (n.rival != null) return ImperialSupport.unorthodox(n.rival) ? n.rival : null;
		if (n.temp) return null;
		WorldData.Site s = People.siteOf(n);
		if (s == null || !("sect".equals(s.kind) || "camp".equals(s.kind))) return null;
		return ImperialSupport.unorthodox(s.sect) ? s.sect : null;
	}

	/**
	 * Whether a column stands in an imperial ward (D-I5): its site resolved to its root is a town, city or capital, and the column
	 * is inside that town's "town" zone (the walls plus 24 from plan 19) when the zone exists, else inside its footprint.
	 */
	public static boolean ward(WorldData d, int x, int z) {
		if (d == null) return false;
		WorldData.Site s = SectLife.root(d, d.siteAt(x, z));
		if (!Travel.town(s)) return false;
		WorldData.Zone t = s.zone("town");
		return t == null ? s.covers(x, z) : x >= t.x0 && x <= t.x1 && z >= t.z0 && z <= t.z1;
	}

	/** A blow's amount with the support applied (D-I4); the amount unchanged when it does not apply. Hooked in CombatHooks. */
	public static float scale(LivingEntity target, DamageSource src, float amount) {
		lastIn = amount;
		lastOut = amount;
		if (amount <= 0) return amount;
		Entity by = src.getEntity();
		ServerPlayer p;
		Npc n;
		boolean dealt;
		if (by instanceof ServerPlayer sp && target instanceof Npc tn) { p = sp; n = tn; dealt = true; }
		else if (target instanceof ServerPlayer sp && by instanceof Npc bn) { p = sp; n = bn; dealt = false; }
		else return amount;
		String side = sideOf(n);
		if (side == null) return amount;
		Cultivator c = ServerLogic.get(p);
		if (c == null || !c.created || ImperialSupport.strength(c.sect, courtRank(c)) <= 0) return amount;
		boolean inWard = ward(WorldData.peek(), p.getBlockX(), p.getBlockZ());
		boolean yielded = dealt && n.fleeing;           // a rival that runs has yielded: no support on a blow at it
		if (yielded && inWard) withdraw(c, true);       // and striking it inside a ward withdraws the support for the fight
		boolean withdrawn = c.status.containsKey(ImperialSupport.WITHDRAWN);
		// one instance, never stacking: each blow either way sets the 15 seconds anew
		c.status.put(withdrawn ? ImperialSupport.WITHDRAWN : ImperialSupport.KEY, FADE);
		double f = ImperialSupport.factor(c.sect, courtRank(c), side, inWard, withdrawn, outOfCharter(c), yielded, dealt);
		float out = (float) (amount * f);
		calls++;
		lastOut = out;
		return out;
	}

	/** A recorded law offence (SectLaw.offend, after its guard) withdraws the support for the rest of the fight (D-I6). */
	public static void offended(ServerPlayer p) {
		if (p == null) return;
		withdraw(ServerLogic.get(p), false);
	}

	/**
	 * A member killed by a player (People.died): a bystander inside a ward withdraws the support (D-I6). site is the root of
	 * the member's site, so a family inside a town counts as the town. An unorthodox sect's envoy in the Hall of Sects is no
	 * bystander.
	 */
	public static void killed(ServerPlayer p, WorldData.Site site, Roster.Member m) {
		if (p == null || m == null || !Travel.town(site)) return;
		if (m.role != null && m.role.startsWith(Travel.ENVOY) && ImperialSupport.unorthodox(m.role.substring(Travel.ENVOY.length()))) return;
		withdraw(ServerLogic.get(p), false);
	}

	/** During a fight (the support on, or already withdrawn), the support is withdrawn until 15 seconds pass with no blow. */
	static void withdraw(Cultivator c, boolean inFight) {
		if (c == null || c.status == null) return;
		boolean on = c.status.remove(ImperialSupport.KEY) != null;
		if (on || inFight || c.status.containsKey(ImperialSupport.WITHDRAWN)) c.status.put(ImperialSupport.WITHDRAWN, FADE);
	}

	/** No Retainer of the Court state exists in 2.5.1.7 (D-I2): always 0. */
	static int courtRank(Cultivator c) { return 0; }

	/** No Charter standing flag exists in 2.5.1.7 (D-I2): always in good standing. */
	static boolean outOfCharter(Cultivator c) { return false; }
}
