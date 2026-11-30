package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The sect's calendar (2.4.12, feature 7): the evening lecture every third day, and the three festivals of a 30-day
 * year (Schedule). A disciple who stays in the hall for the whole lecture comprehends faster for a while, and one time
 * in five takes away a fragment of the lecturer's method; festivals change the meals, the market, the shrine and the
 * arena for the day. The notice of a lecture is posted the day before.
 */
public final class SectDays {
	private SectDays() {}

	static final String P = Lang.NS;

	/** A lecture under way at a sect: its day, lecturer, and how many seconds each listener has been in the hall. */
	static final class Lecture {
		final long day;
		final Roster.Member by;
		Npc staged;
		final Map<UUID, Integer> heard = new HashMap<>();
		Lecture(long day, Roster.Member by) { this.day = day; this.by = by; }
	}

	static final Map<String, Lecture> NOW = new HashMap<>();
	/** The day each player was last told the sect's news (a festival, tomorrow's lecture). */
	static final Map<UUID, Long> TOLD = new HashMap<>();

	public static void clear() { for (Lecture l : NOW.values()) unstage(l); NOW.clear(); TOLD.clear(); }

	/** Today's festival at the overworld clock. */
	public static Schedule.Festival today(ServerLevel lv) { return Schedule.festival(Schedule.day(lv.getServer().overworld().getOverworldClockTime())); }

	/** A market price on the day: a quarter off on Founding Day (†). */
	public static int price(ServerLevel lv, int price) { return today(lv) == Schedule.Festival.FOUNDING ? (int) Math.ceil(price * Data.FOUNDING_PRICE) : price; }

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 11) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		ServerLevel lv = server.overworld();
		long clock = lv.getOverworldClockTime(), day = Schedule.day(clock), t = Math.floorMod(clock, 24000L);
		boolean on = Schedule.lectureDay(day) && t >= Schedule.LECTURE_AT && t < Schedule.LECTURE_AT + Schedule.LECTURE_LEN;
		// a lecture that has run its time: those who heard it all are rewarded
		NOW.entrySet().removeIf(e -> {
			Lecture l = e.getValue();
			if (on && l.day == day) return false;
			finish(server, d.site(e.getKey()), l);
			return true;
		});
		Schedule.Festival fest = Schedule.festival(day);
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level() == lv && server.getTickCount() % 100 == 11) for (WorldData.Site s : d.sites) if ("sect".equals(s.kind) && SectLessons.near(s, p)) decorate(lv, s, p, fest != Schedule.Festival.NONE);
			Cultivator c = ServerLogic.get(p);
			if (c.sect == null || p.level() != lv) continue;
			WorldData.Site s = Sites.homeOf(d, c.sect);
			if (s == null || !s.kind.equals("sect") || !SectLessons.near(s, p)) continue;
			news(p, s, day, t);
			if (!on) continue;
			Lecture l = NOW.get(s.id);
			if (l == null) {
				Roster.Member by = lecturer(s, day);
				if (by == null) continue;
				l = new Lecture(day, by);
				NOW.put(s.id, l);
				stage(lv, s, l);
			}
			if (!inHall(s, p)) continue;
			int was = l.heard.getOrDefault(p.getUUID(), 0);
			if (was == 0) {
				ServerLogic.say(p, Lang.dk(P + "lecture.start", "%s begins the lecture. Stay in the hall to the end to take it in.", People.title(s, l.by)));
				ServerLogic.say(p, Lang.dk(P + "lecture.topic", "The topic: %s.", Lang.k(P + topic(s, day))));
			}
			l.heard.put(p.getUUID(), was + 1);
		}
	}

	/** How far from a player the festival banners and lanterns are hung or taken down. */
	static final int DECOR_R = 64;

	/**
	 * Festival decor (2.4.12, Sonnet's posts of plan generation 5): on a festival day the banner at each pole is swapped
	 * for the festival banner and its lantern for the festival lantern; on any other day they are put back as the plan
	 * has them. Only near a player and in chunks already in memory; the redraw leaves them be (Blueprint.Job.weathered).
	 */
	static void decorate(ServerLevel lv, WorldData.Site s, ServerPlayer p, boolean festival) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return;
		// 2.4.14: in a war the poles fly war banners, and on the day of a truce and the day after, the white truce banner
		net.minecraft.world.level.block.Block war = com.myriadthunder.V6Wares.WAR_BANNER, truce = com.myriadthunder.V6Wares.TRUCE_BANNER;
		long day = Schedule.day(lv.getServer().overworld().getOverworldClockTime());
		net.minecraft.world.level.block.Block flag = war != null && SectRelations.foe(s.sect) != null ? war
			: truce != null && SectRelations.truceSince(s.sect, day) ? truce : festival ? com.myriadthunder.V6Wares.FESTIVAL_BANNER : null;
		hang(lv, b, b.posts.get("festival_banner"), flag, p);
		swap(lv, b, b.posts.get("festival_lantern"), com.myriadthunder.V6Wares.FESTIVAL_LANTERN, p, festival);
	}

	/** Decor hung on a pole for a day (festival, war, truce): the redraw leaves it be. */
	public static boolean decor(net.minecraft.world.level.block.Block w) {
		return w == com.myriadthunder.V6Wares.FESTIVAL_BANNER || w == com.myriadthunder.V6Wares.FESTIVAL_LANTERN || w == com.myriadthunder.V6Wares.WAR_BANNER || w == com.myriadthunder.V6Wares.TRUCE_BANNER;
	}

	/** Each pole shows the flag of the day (null: the plan's own banner). Only a pole that shows the plan's banner or a day's flag is touched. */
	static void hang(ServerLevel lv, Blueprint b, List<int[]> at, net.minecraft.world.level.block.Block flag, ServerPlayer p) {
		if (at == null) return;
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int[] q : at) {
			int dx = q[0] - p.getBlockX(), dz = q[2] - p.getBlockZ();
			int r = flag != null ? DECOR_R : DECOR_R + 32;
			if (dx * dx + dz * dz > r * r) continue;
			net.minecraft.world.level.chunk.LevelChunk ch = lv.getChunkSource().getChunkNow(q[0] >> 4, q[2] >> 4);
			if (ch == null) continue;
			net.minecraft.world.level.block.state.BlockState plan = b.get(q[0] - b.ox, q[1] - b.oy, q[2] - b.oz);
			if (plan == null || plan.isAir()) continue;
			m.set(q[0], q[1], q[2]);
			net.minecraft.world.level.block.state.BlockState w = ch.getBlockState(m);
			if (w != plan && !decor(w.getBlock())) continue;   // someone has changed it: leave it
			net.minecraft.world.level.block.state.BlockState put = plan;
			if (flag != null) {
				put = flag.defaultBlockState();
				var F = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
				if (put.hasProperty(F) && plan.hasProperty(F)) put = put.setValue(F, plan.getValue(F));
			}
			if (w != put) lv.setBlock(m, put, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
	}

	static void swap(ServerLevel lv, Blueprint b, List<int[]> at, net.minecraft.world.level.block.Block deco, ServerPlayer p, boolean festival) {
		if (at == null) return;
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int[] q : at) {
			int dx = q[0] - p.getBlockX(), dz = q[2] - p.getBlockZ();
			int r = festival ? DECOR_R : DECOR_R + 32;   // taken down further out than hung, so none is left at the edge
			if (dx * dx + dz * dz > r * r) continue;
			net.minecraft.world.level.chunk.LevelChunk ch = lv.getChunkSource().getChunkNow(q[0] >> 4, q[2] >> 4);
			if (ch == null) continue;
			net.minecraft.world.level.block.state.BlockState plan = b.get(q[0] - b.ox, q[1] - b.oy, q[2] - b.oz);
			if (plan == null || plan.isAir()) continue;
			m.set(q[0], q[1], q[2]);
			net.minecraft.world.level.block.state.BlockState w = ch.getBlockState(m);
			if (festival && w == plan) {
				net.minecraft.world.level.block.state.BlockState put = deco.defaultBlockState();
				var F = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
				if (put.hasProperty(F) && plan.hasProperty(F)) put = put.setValue(F, plan.getValue(F));
				lv.setBlock(m, put, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
			} else if (!festival && w.is(deco)) lv.setBlock(m, plan, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
		}
	}

	/** The sect's news, once a day for each player: a festival today, and a lecture tomorrow (the notice on the board). */
	static void news(ServerPlayer p, WorldData.Site s, long day, long t) {
		if (TOLD.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) return;
		TOLD.put(p.getUUID(), day);
		switch (Schedule.festival(day)) {
			case FOUNDING -> ServerLogic.say(p, Lang.dk(P + "festival.founding", "Founding Day! The dining halls lay a feast that lasts twice as long, and the market takes a quarter off its prices."));
			case ANCESTOR -> ServerLogic.say(p, Lang.dk(P + "festival.ancestor", "The Ancestor Rite. A bow at the ancestral tablets today gives twice the clarity, and the sect gathers at the shrine at mid-morning."));
			case TOURNAMENT -> ServerLogic.say(p, Lang.dk(P + "festival.tournament", "Tournament Day. Ask an elder to enter the sect's tournament: three bouts in the arena against the best of your rank, and a vault token for the champion."));
			default -> {}
		}
		if (Schedule.sectTourney(day) && Schedule.festival(day) != Schedule.Festival.TOURNAMENT)
			ServerLogic.say(p, Lang.dk(P + "tourney.today", "The sect holds its tournament today. Ask an elder to enter: three bouts in the arena against the best of your rank, and a vault token for the champion."));
		if (Schedule.lectureDay(day + 1)) {
			Roster.Member by = lecturer(s, day + 1);
			if (by != null) ServerLogic.say(p, Lang.dk(P + "lecture.notice", "A notice on the board: %s lectures in the main hall tomorrow evening.", People.title(s, by)));
		} else if (Schedule.lectureDay(day) && t < Schedule.LECTURE_AT) {
			Roster.Member by = lecturer(s, day);
			if (by != null) ServerLogic.say(p, Lang.dk(P + "lecture.today", "A notice on the board: %s lectures in the main hall this evening.", People.title(s, by)));
		}
	}

	/** The day's topic (Haiku's forty): of the body for a body sect, else of qi; the same all day. */
	static String topic(WorldData.Site s, long day) {
		Data.Sect S = Data.sect(s.sect);
		return "lecture.topic." + (S != null && S.body() ? "b" : "q") + Math.floorMod(s.seed * 31 + day * 7, 20);
	}

	/** A sect whose plan is of generation 9 or later (2.4.20: the lecture pavilion, the hall's seats by rank). */
	public static boolean v9(WorldData.Site s) {
		Blueprint b = Sites.planSoon(s);
		return b != null && b.v >= 9;
	}

	/** 2.4.20 (†): every third lecture day, in a sect of generation 9, the sect leader teaches in the main hall instead of an elder in the pavilion. */
	public static boolean leaderDay(WorldData.Site s, long day) {
		return Schedule.lectureDay(day) && Math.floorMod(day, 9) == 7 && v9(s);
	}

	/** The day's lecturer: one of the living elders, the same all day (a grand elder where there are none); the leader on their days. */
	static Roster.Member lecturer(WorldData.Site s, long day) {
		if (leaderDay(s, day)) for (Roster.Member m : s.roster) if (!m.dead && m.rank == Data.RANK_LEADER) return m;
		List<Roster.Member> el = new java.util.ArrayList<>();
		for (Roster.Member m : s.roster) if (!m.dead && m.rank == Data.RANK_ELDER) el.add(m);
		if (el.isEmpty()) for (Roster.Member m : s.roster) if (!m.dead && m.rank == Data.RANK_GRAND) el.add(m);
		if (el.isEmpty()) return null;
		return el.get(new Random(s.seed ^ day * 0x9E3779B97F4A7C15L).nextInt(el.size()));
	}

	/** The lecture hall: any lecture zone, else the main hall. */
	static boolean inHall(WorldData.Site s, ServerPlayer p) {
		int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
		boolean any = false;
		if (!leaderDay(s, Schedule.day(p.level().getOverworldClockTime())))
			for (WorldData.Zone zn : SectGuide.zones(s)) if (zn.name.startsWith("lecture")) { any = true; if (zn.inside(x, y, z)) return true; }
		if (any) return false;
		WorldData.Zone h = SectGuide.zone(s, "hall");
		return h != null && h.inside(x, y, z);
	}

	/** The lecturer stands at the lectern (the lecturer post), else at the hall's own post, while it lasts. */
	static void stage(ServerLevel lv, WorldData.Site s, Lecture l) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return;
		List<int[]> at = b.posts.get(leaderDay(s, l.day) ? "hall_teacher" : "lecturer");   // behind the lectern (plan generation 5); before that, the hall's own post
		if (at == null || at.isEmpty()) at = b.posts.get("hall");
		Npc n = People.LIVE.get(People.key(s.id, l.by.id));
		if (at == null || at.isEmpty() || n == null) return;
		n.stage = new BlockPos(at.get(0)[0], at.get(0)[1], at.get(0)[2]);
		l.staged = n;
	}

	static void unstage(Lecture l) { if (l.staged != null) { l.staged.stage = null; l.staged = null; } }

	/** The end of a lecture: everyone who heard all of it (to within a few seconds) comprehends faster. */
	static void finish(MinecraftServer server, WorldData.Site s, Lecture l) {
		unstage(l);
		if (s == null) return;
		int need = Schedule.LECTURE_LEN / 20 - 5;
		Random r = new Random(s.seed ^ l.day * 31 + 7);
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (l.heard.getOrDefault(p.getUUID(), 0) < need) continue;
			Cultivator c = ServerLogic.get(p);
			if (!s.sect.equals(c.sect)) continue;
			c.lectureLeft = Data.LECTURE_SEC;
			ServerLogic.say(p, Lang.dk(P + "lecture.done", "The lecture ends. What %s said stays with you: insight and comprehension come %s times as fast for %s minutes.", People.title(s, l.by), Data.LECTURE_MULT, Math.round(Data.LECTURE_SEC / 60)));
			if (r.nextDouble() >= Data.LECTURE_FRAG) continue;
			String id = Halls.methodOf(s.sect, l.by.id);
			Methods.Method m = Methods.get(id);
			if (m == null || c.methods.known.containsKey(id)) continue;
			boolean done = Methods.addFragment(c, id);
			ServerLogic.say(p, done
				? Lang.dk(P + "lecture.method", "Between the lines you grasp the whole of the %s.", m.name())
				: Lang.dk(P + "lecture.fragment", "Between the lines you catch a fragment of the %s.", m.name()));
		}
	}
}
