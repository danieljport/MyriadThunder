package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Lessons at the training ground (sect plan 2.13, O34 to O38): three a day, at sunrise, midday and sunset, each lasting
 * one or two minutes. The trainer's rank is rolled with Daniel's odds (inner disciple 40%, core 30%, elder 20%, grand
 * elder or leader 10%) once for each rank of receiver, over the ranks above it, and a disciple of the sect standing on
 * the training ground cultivates faster by the trainer's boost (1.1, 1.2, 1.3, 1.5) while the lesson lasts.
 */
public final class SectLessons {
	private SectLessons() {}

	static final String P = Lang.NS;
	/** The moments a lesson begins (clock ticks): sunrise, midday, sunset. */
	static final long[] AT = {0, 6000, 12000};
	/** Trainer ranks, their boost and their odds (Daniel's numbers). The last group is a grand elder or the sect leader. */
	static final int[] RANKS = {Data.RANK_INNER, Data.RANK_CORE, Data.RANK_ELDER, Data.RANK_GRAND};
	static final double[] BOOST = {1.1, 1.2, 1.3, 1.5}, ODDS = {0.40, 0.30, 0.20, 0.10};
	/** How many of the roster sit in rows before the trainer (O38). */
	static final int PUPILS = 10;

	/** A lesson under way at a sect: when it ends, and its trainer for each rank of receiver (rolled when first needed). */
	static final class Session {
		long ends;
		final Random r;
		final Map<Integer, Roster.Member> trainer = new HashMap<>();
		final Map<Integer, Double> boost = new HashMap<>();
		final List<Npc> staged = new ArrayList<>();
		Session(long ends, long seed) { this.ends = ends; this.r = new Random(seed); }
	}

	static final Map<String, Session> NOW = new HashMap<>();
	static long lastClock = -1;

	public static void clear() { for (Session s : NOW.values()) unstage(s); NOW.clear(); lastClock = -1; }

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 9) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		ServerLevel lv = server.overworld();
		long clock = lv.getOverworldClockTime() % 24000L, now = lv.getGameTime();
		boolean begin = false;
		if (lastClock >= 0) for (long t : AT) if (crossed(lastClock, clock, t)) begin = true;
		lastClock = clock;
		// end what has run its time
		NOW.entrySet().removeIf(e -> { if (e.getValue().ends > now) return false; unstage(e.getValue()); return true; });
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (c.sect == null || p.level() != lv) { stop(c); continue; }
			WorldData.Site s = Sites.homeOf(d, c.sect);
			if (s == null || !s.kind.equals("sect")) { stop(c); continue; }
			if (begin && !NOW.containsKey(s.id) && near(s, p)) start(lv, s, now);
			Session se = NOW.get(s.id);
			if (se == null || !onGround(s, p)) { stop(c); continue; }
			Roster.Member t = trainerFor(s, se, c.rank);
			if (t == null) { stop(c); continue; }
			boolean fresh = c.lessonLeft <= 0;
			c.lessonLeft = (se.ends - now) / 20.0;
			c.lessonMult = com.myriadthunder.core.Halls.masterLesson(c, se.boost.get(c.rank));
			c.lessonBy = People.title(s, t);
			if (fresh) ServerLogic.say(p, Lang.dk(P + "lesson.start", "%s takes the lesson: cultivation x%s for %s s while you stay on the training ground.", c.lessonBy, c.lessonMult, Math.round(c.lessonLeft)));
		}
	}

	/** Did the clock pass t between two readings a second apart (the clock wraps at 24000)? */
	static boolean crossed(long a, long b, long t) {
		if (a == b) return false;
		return a < b ? a < t && t <= b : a < t || t <= b;
	}

	static boolean near(WorldData.Site s, ServerPlayer p) {
		return p.getX() >= s.x0 - 64 && p.getX() <= s.x1 + 64 && p.getZ() >= s.z0 - 64 && p.getZ() <= s.z1 + 64;
	}

	static void stop(Cultivator c) { if (c.lessonLeft > 0) { c.lessonLeft = 0; c.lessonMult = 1; c.lessonBy = null; } }

	/** The training ground: the meditation field (a qi sect) or the arena (a body sect), and any teaching area. */
	static boolean onGround(WorldData.Site s, ServerPlayer p) {
		Data.Sect S = Data.sect(s.sect);
		String main = S != null && S.body() ? "arena" : "field";
		int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
		boolean v9 = SectDays.v9(s);                                       // 2.4.20: lessons are held in the lecture pavilion
		for (WorldData.Zone zn : SectGuide.zones(s)) if ((!v9 && zn.name.equals(main) || zn.name.startsWith("lesson_")) && zn.inside(x, y, z)) return true;
		return false;
	}

	static void start(ServerLevel lv, WorldData.Site s, long now) {
		long seed = s.seed ^ (now / 24000L) * 31 ^ lv.getOverworldClockTime() / 6000;
		Random r = new Random(seed);
		int secs = r.nextBoolean() ? 60 : 120;
		Session se = new Session(now + secs * 20L, seed);
		NOW.put(s.id, se);
		stage(lv, s, se);
	}

	/**
	 * The trainer for receivers of a rank: the trainer must outrank the receiver, so the odds are renormalised over the
	 * trainer ranks above it; a rank the sect has no one alive in is rolled again among those it has.
	 */
	static Roster.Member trainerFor(WorldData.Site s, Session se, int rank) {
		if (se.trainer.containsKey(rank)) return se.trainer.get(rank);
		List<Integer> ok = new ArrayList<>();
		for (int i = 0; i < RANKS.length; i++) if (RANKS[i] > rank && best(s, i) != null) ok.add(i);
		Roster.Member m = null;
		if (!ok.isEmpty()) {
			double sum = 0;
			for (int i : ok) sum += ODDS[i];
			double roll = se.r.nextDouble() * sum;
			int pick = ok.getLast();
			for (int i : ok) { roll -= ODDS[i]; if (roll < 0) { pick = i; break; } }
			m = best(s, pick);
			se.boost.put(rank, BOOST[pick]);
		}
		se.trainer.put(rank, m);
		return m;
	}

	/** The strongest living member of a trainer group (the last group: a grand elder, else the leader). */
	static Roster.Member best(WorldData.Site s, int group) {
		Roster.Member b = null;
		for (Roster.Member m : s.roster) {
			if (m.dead) continue;
			boolean in = group < 3 ? m.rank == RANKS[group] : m.rank == Data.RANK_GRAND;
			if (in && (b == null || m.tau() > b.tau())) b = m;
		}
		if (b == null && group == 3) for (Roster.Member m : s.roster) if (!m.dead && m.rank == Data.RANK_LEADER) return m;
		return b;
	}

	/* ------------------------------------------------------------------ O38 staging: the trainer on the dais, pupils in rows */

	static void stage(ServerLevel lv, WorldData.Site s, Session se) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return;
		List<int[]> dais = b.posts.get("trainer"), rows = b.posts.get("pupil");
		if (dais == null || dais.isEmpty()) return;
		Roster.Member t = trainerFor(s, se, Data.RANK_OUTER);
		Npc tn = t == null ? null : People.LIVE.get(People.key(s.id, t.id));
		if (tn != null) { tn.stage = new BlockPos(dais.get(0)[0], dais.get(0)[1], dais.get(0)[2]); se.staged.add(tn); }
		if (rows == null) return;
		int k = 0;
		for (Roster.Member m : s.roster) {
			if (k >= Math.min(PUPILS, rows.size())) break;
			if (m.dead || m.hasPost || m.rank > Data.RANK_INNER) continue;
			Npc n = People.LIVE.get(People.key(s.id, m.id));
			if (n == null) continue;
			int[] q = rows.get(k++);
			n.stage = new BlockPos(q[0], q[1], q[2]);
			se.staged.add(n);
		}
	}

	static void unstage(Session se) { for (Npc n : se.staged) n.stage = null; se.staged.clear(); }
}
