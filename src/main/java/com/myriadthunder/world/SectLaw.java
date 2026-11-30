package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Discipline;
import com.myriadthunder.core.Discipline.Offence;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;

/**
 * 2.4.36: the sect's rules kept (numbers and ladder in core/Discipline). Offences are seen by the sect's people;
 * theft is a chest emptied in another's room or a court above your rank; trespass is walking there by strength
 * where the array would turn a weaker disciple back; striking and killing a fellow disciple come from the fight hooks.
 */
public final class SectLaw {
	private SectLaw() {}

	static final String P = Lang.NS + "law.";

	/** Someone of the sect, awake and near, with a clear line to the player; or null. */
	public static Npc witness(ServerPlayer p, WorldData.Site s) {
		for (Roster.Member m : s.roster) {
			if (m.dead) continue;
			Npc n = People.bodyOf(s, m);
			if (n == null || !n.isAlive() || n.isSleeping() || n.distanceToSqr(p) > Discipline.WITNESS * Discipline.WITNESS) continue;
			if (n.hasLineOfSight(p)) return n;
		}
		return null;
	}

	/** An offence against the sect s, seen by seenBy (null when the deed speaks for itself). */
	public static void offend(ServerPlayer p, WorldData.Site s, Offence o, Npc seenBy) {
		Cultivator c = ServerLogic.get(p);
		if (s == null || s.sect == null || !s.sect.equals(c.sect) || !Discipline.answers(c.rank, o)) return;
		ImperialGlue.offended(p);   // 2.5.1.7: a recorded offence during a fight withdraws Imperial Support (after the guard: only recorded ones)
		long t = RankTrials.today(p);
		int count = Discipline.standing(c.offences, c.offenceDay, t) + Discipline.weight(o, Sects.kind(c.sect) == Sects.Kind.OPEN);
		c.offences = count;
		c.offenceDay = t;
		String what = Discipline.name(o);
		if (seenBy != null && seenBy.getCustomName() != null) ServerLogic.say(p, Lang.k(P + "seen", seenBy.getCustomName().getString()));
		Discipline.Penalty pen = Discipline.penalty(count);
		if (pen == Discipline.Penalty.DEMOTE && c.rank == Data.RANK_OUTER) pen = Discipline.Penalty.CLIFF;   // nothing lower to fall to
		switch (pen) {
			case FINE -> {
				double f = Discipline.fine(c.rank);
				c.merit = Math.max(0, c.merit - f);
				ServerLogic.say(p, Lang.k(P + "fine", what, Math.round(f)));
			}
			case CLIFF -> {
				c.chained = Math.max(c.chained, Discipline.CLIFF_S);
				ServerLogic.say(p, Lang.k(P + "cliff", what, Discipline.CLIFF_S));
			}
			case DEMOTE -> {
				c.rank -= 1;   // not setRank: a fall is not celebrated
				c.chronicle.add("Life " + c.lives + ": stripped to " + Data.RANKS[c.rank].name() + " for " + what + ".");
				ServerLogic.say(p, Lang.k(P + "demote", what, Data.RANKS[c.rank].name()));
			}
			case EXPEL -> expel(p, c, s, what);
		}
		ServerLogic.applyStats(p, c);
	}

	static void expel(ServerPlayer p, Cultivator c, WorldData.Site s, String what) {
		WorldData d = WorldData.get(p.level().getServer());
		WorldData.Claim cl = Residence.of(d, p.getUUID());
		if (cl != null && s.id.equals(cl.site)) Residence.release(d, cl, p);
		String sect = c.sect;
		Rules.leave(c);
		c.offences = 0;
		c.offenceDay = -1;
		c.chained = 0;
		c.banned.put(sect, RankTrials.today(p) + Discipline.BAN_DAYS);
		c.rep.merge(sect, 0.0, (a, b) -> Math.min(a, -25.0));   // an enemy of the sect while the ban lasts
		ServerLogic.say(p, Lang.k(P + "expel", what, s.name, Discipline.BAN_DAYS));
	}

	/** Days of a ban left, or 0; a ban that has run out is lifted and the enmity it set with it. */
	public static long banLeft(ServerPlayer p, Cultivator c, String sect) {
		Long until = sect == null ? null : c.banned.get(sect);
		if (until == null) return 0;
		long left = until - RankTrials.today(p);
		if (left > 0) return left;
		c.banned.remove(sect);
		c.rep.merge(sect, 0.0, (a, b) -> Math.max(a, -10.0));
		return 0;
	}

	/* ------------------------------------------------------------------ what the sect watches for */

	/** Every half second while a member is in their sect: trespass by strength, and chests emptied where they are not theirs. */
	static void watch(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone zn, boolean forbidden) {
		ServerLogic.Live L = ServerLogic.live(p);
		// trespass: once for each forbidden place entered, if anyone sees
		String here = forbidden && zn != null ? zn.name : null;
		if (here != null && !here.equals(L.trespass)) {
			Npc w = witness(p, s);
			if (w != null) { L.trespass = here; offend(p, s, Offence.TRESPASS, w); }
		} else if (here == null) L.trespass = null;
		// theft: a chest opened in another's room or in a forbidden court, closed with less in it, while someone sees
		if (L.theftBox != null && p.containerMenu != L.theftMenu) {
			int now = count(L.theftBox);
			if (now < L.theftCount) { Npc w = witness(p, s); if (w != null) offend(p, s, Offence.THEFT, w); }
			L.theftBox = null; L.theftMenu = null;
		}
		if (L.theftBox == null && p.containerMenu instanceof ChestMenu cm && (forbidden || othersRoom(p, s, p.blockPosition()))) {
			L.theftMenu = cm;
			L.theftBox = cm.getContainer();
			L.theftCount = count(L.theftBox);
		}
	}

	static int count(Container box) {
		int n = 0;
		for (int i = 0; i < box.getContainerSize(); i++) n += box.getItem(i).getCount();
		return n;
	}

	/** Whether the place lies in a room or house another has claimed. */
	static boolean othersRoom(ServerPlayer p, WorldData.Site s, BlockPos at) {
		WorldData d = WorldData.get(p.level().getServer());
		String me = p.getUUID().toString();
		for (WorldData.Claim cl : d.claims) {
			if (me.equals(cl.owner) || !s.id.equals(cl.site)) continue;
			for (int[] b : cl.box) if (at.getX() >= b[0] && at.getX() <= b[3] && at.getY() >= b[1] && at.getY() <= b[4] && at.getZ() >= b[2] && at.getZ() <= b[5]) return true;
		}
		return false;
	}

	/* ------------------------------------------------------------------ an elder's word on the rules */

	static void talk(ServerPlayer p, Cultivator c, WorldData.Site s, SectLife.Talk t) {
		if (s.sect == null || !s.sect.equals(c.sect)) return;
		t.opt(Lang.k(P + "rules.ask"), null, true, q -> rules(q, s));
	}

	public static void rules(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		int n = Discipline.standing(c.offences, c.offenceDay, RankTrials.today(p));
		SectLife.Talk t = new SectLife.Talk(Lang.plain(Lang.k(P + "rules.title")), s.name);
		for (int i = 1; i <= 3; i++) t.say(Lang.k(P + "rules." + i));
		t.say(Lang.k(P + (Sects.kind(s.sect) == Sects.Kind.OPEN ? "rules.4" : "rules.4u")));
		t.say(Lang.k(P + "rules.ladder"));
		if (n == 0) t.say(Lang.k(P + "record.none"));
		else {
			t.say(Lang.k(P + "record", n, Lang.plain(Lang.k(P + "next." + Discipline.penalty(n + 1).name().toLowerCase()))));
			double cost = Discipline.atonement(c.rank);
			t.opt(Lang.k(P + "atone", Math.round(cost)), null, c.merit >= cost, q -> atone(q, s));
		}
		SectLife.show(p, t);
	}

	static void atone(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		long today = RankTrials.today(p);
		int n = Discipline.standing(c.offences, c.offenceDay, today);
		double cost = Discipline.atonement(c.rank);
		if (n <= 0) return;
		if (c.merit < cost) { ServerLogic.say(p, Lang.k(P + "atone.poor")); return; }
		c.merit -= cost;
		// the record is restated from today, so the quiet days already counted are not counted twice
		c.offences = n - 1;
		c.offenceDay = today;
		ServerLogic.say(p, Lang.k(P + "atone.done"));
	}
}
