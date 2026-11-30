package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Trials;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * 2.4.35: the promotion trials in the sect's arena (rules and numbers in core/Trials). Sect members nearby come to
 * watch: they are staged on a ring round the arena for as long as the trial lasts, then go back to their day.
 */
public final class RankTrials {
	private RankTrials() {}

	static final String P = Lang.NS + "trial.";

	/** Onlookers staged for a player's trial. */
	record Watch(ServerPlayer p, List<Npc> staged) {}
	/** Something to run later in a trial (the next pagoda phantom). */
	record Later(ServerPlayer p, long at, Runnable run) {}

	static final List<Watch> WATCH = new ArrayList<>();
	static final List<Later> LATER = new ArrayList<>();

	public static long today(ServerPlayer p) { return Schedule.day(p.level().getServer().overworld().getOverworldClockTime()); }

	/** null if the trial for the next rank may be taken today, else why not. */
	public static String why(ServerPlayer p, Cultivator c) {
		return Trials.kind(Rules.nextRank(c)) == null ? null : Trials.waitText(c.trialFail, today(p));
	}

	/** The elder has heard the request and the rank's needs are met: the trial for it begins. */
	public static void begin(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		int nx = Rules.nextRank(c);
		Trials.Kind k = Trials.kind(nx);
		if (k == null) { pass(p); return; }
		String why = why(p, c);
		if (why == null && Gates.busy(p)) why = "Finish what is in front of you first.";
		if (why != null) { SectLife.note(p, "Promotion", why); return; }
		String R = Data.RANKS[nx].name();
		Vec3 at = SectLife.spot(s, "arena", p);
		switch (k) {
			case PAGODA -> {
				ServerLogic.say(p, Lang.k(P + "pagoda.ask", R));
				p.connection.teleport(at.x - 4, at.y, at.z, p.getYRot(), p.getXRot());
				if (phantom(p, at, 0)) gather(p, s, at);
			}
			case DUEL -> {
				Roster.Member foe = null;
				for (Roster.Member m : s.roster) if (!m.dead && m.rank == nx && (foe == null || m.tau() < foe.tau())) foe = m;
				if (foe == null) { pass(p); return; }
				ServerLogic.say(p, Lang.k(P + "duel.ask", R, People.title(s, foe)));
				SectLife.duel(p, s, foe, 150, () -> pass(p), () -> fail(p));
				if (Gates.busy(p)) gather(p, s, at);
			}
			case STORM -> {
				ServerLogic.say(p, Lang.k(P + "storm.ask", R, Trials.STORM_SECONDS));
				p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
				String w = Gates.storm(p, at, () -> pass(p), () -> fail(p));
				if (w != null) SectLife.note(p, "Promotion", w); else gather(p, s, at);
			}
			case LEADER -> {
				Roster.Member lead = null;
				for (Roster.Member m : s.roster) if (!m.dead && m.rank == Data.RANK_LEADER) lead = m;
				if (lead == null) { pass(p); return; }
				ServerLogic.say(p, Lang.k(P + "leader.ask"));
				p.connection.teleport(at.x - 4, at.y, at.z, p.getYRot(), p.getXRot());
				String w = Gates.spar(p, SectLife.BODY, People.skin(s, lead), People.title(s, lead), Trials.LEADER_GAP, Trials.LEADER_SECONDS, at.add(4, 0, 0), () -> pass(p), () -> fail(p));
				if (w != null) SectLife.note(p, "Promotion", w); else gather(p, s, at);
			}
		}
	}

	/** One phantom of the pagoda run; the next follows a breath after a win. False if it could not begin. */
	static boolean phantom(ServerPlayer p, Vec3 at, int i) {
		String name = Lang.plain(Lang.k(P + "pagoda.floor", i + 1));
		String w = Gates.spar(p, SectLife.BODY, "phantom", name, Trials.PAGODA_GAPS[i], Trials.PAGODA_SECONDS, at.add(4, 0, 0), () -> {
			if (i + 1 >= Trials.PAGODA_GAPS.length) { pass(p); return; }
			ServerLogic.say(p, Lang.k(P + "pagoda.next", i + 2));
			LATER.add(new Later(p, p.level().getGameTime() + Trials.PAGODA_BREATH, () -> phantom(p, at, i + 1)));
		}, () -> fail(p));
		if (w != null) SectLife.note(p, "Promotion", w);
		return w == null;
	}

	static void pass(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		String why = Rules.promote(c, ServerLogic.env(p));
		if (why != null) { SectLife.note(p, "Promotion", why); return; }
		ServerLogic.celebrate(p, Data.RANKS[c.rank].name(), Lang.plain(Lang.k(P + "passed")));
	}

	static void fail(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		c.trialFail = today(p);
		ServerLogic.say(p, Lang.k(P + "failed", Trials.RETRY_DAYS));
	}

	/**
	 * Disciples of the sect come to watch, on a ring round the arena: those already about walk there, and the rest
	 * arrive (a body is made for them at their place on the ring). Disciples with a post (gate, examiner) keep it.
	 */
	static void gather(ServerPlayer p, WorldData.Site s, Vec3 at) {
		ServerLevel lv = p.level();
		List<Roster.Member> ms = new ArrayList<>();
		for (Roster.Member m : s.roster) if (!m.dead && m.rank < Data.RANK_ELDER && m.role.isEmpty()) ms.add(m);
		if (ms.isEmpty()) return;
		// those already about first, then the nearest homes
		ms.sort(Comparator.comparingDouble(m -> {
			Npc n = People.bodyOf(s, m);
			return n != null && n.isAlive() ? n.distanceToSqr(at) - 1e9 : (m.hx - at.x) * (m.hx - at.x) + (m.hz - at.z) * (m.hz - at.z);
		}));
		List<Npc> staged = new ArrayList<>();
		int k = Math.min(Trials.ONLOOKERS, ms.size());
		for (int i = 0; i < k; i++) {
			double a = 2 * Math.PI * i / k + 0.3;
			BlockPos ring = BlockPos.containing(at.x + Math.cos(a) * Trials.RING, at.y, at.z + Math.sin(a) * Trials.RING);
			Npc n = People.summon(lv, s, ms.get(i), ring);
			if (n == null || n.temp || n.rival != null || n.escort != null || n.stage != null) continue;
			n.stage = ring;
			staged.add(n);
		}
		if (staged.isEmpty()) return;
		WATCH.add(new Watch(p, staged));
		ServerLogic.say(p, Lang.k(P + "onlookers"));
	}

	public static void tick(MinecraftServer server) {
		if (LATER.isEmpty() && WATCH.isEmpty()) return;
		long now = server.overworld().getGameTime();
		List<Later> due = new ArrayList<>();
		for (Iterator<Later> it = LATER.iterator(); it.hasNext(); ) {
			Later l = it.next();
			if (l.p().isRemoved()) { it.remove(); continue; }
			if (l.p().level().getGameTime() >= l.at()) { it.remove(); due.add(l); }
		}
		for (Later l : due) l.run().run();
		if (now % 20 != 0) return;
		for (Iterator<Watch> it = WATCH.iterator(); it.hasNext(); ) {
			Watch w = it.next();
			boolean pending = false;
			for (Later l : LATER) pending |= l.p() == w.p();
			if (!w.p().isRemoved() && (Gates.busy(w.p()) || pending)) continue;
			for (Npc n : w.staged()) n.stage = null;
			it.remove();
		}
	}

	/** Tests: how many onlookers stand staged for this player. */
	public static int onlookers(ServerPlayer p) {
		int n = 0;
		for (Watch w : WATCH) if (w.p() == p) n += w.staged().size();
		return n;
	}
}
