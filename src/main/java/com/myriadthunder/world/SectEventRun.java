package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.MissionBoard;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.SectEvents;
import com.myriadthunder.core.Sects;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * 2.4.57 Sect events in the world (rules in {@link SectEvents}). An event begins in a sect when one of its own players
 * is in its grounds in the event's hours, and runs while one is there: with none for a minute it passes by, and its
 * bodies go. Nothing here is saved: the beasts carry a tag, and any that load without a running event are put away;
 * the spy and the visitor are never saved at all. Missing an event costs nothing.
 */
public final class SectEventRun {
	private SectEventRun() {}

	static final String P = Lang.NS + "event.";
	/** The tide's beasts: spared by the rule that nothing wild is born in a sect, and put away if found with no event. */
	public static final String TAG = "mt_event";
	static final Set<UUID> KEPT = new HashSet<>();
	static final Map<String, Run> RUNS = new HashMap<>();

	public static final class Run {
		final String site;
		final long day;
		public final SectEvents.Kind kind;
		final long endTick;
		public int wave, fails;
		long nextWave;
		public final List<Mob> beasts = new ArrayList<>();
		public Npc npc;
		String other;
		public boolean over, held, caught;
		int absent;
		final Set<UUID> fought = new HashSet<>(), asked = new HashSet<>();
		Run(String site, long day, SectEvents.Kind kind, long endTick) { this.site = site; this.day = day; this.kind = kind; this.endTick = endTick; }
	}

	public static void init() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> { if (e.entityTags().contains(TAG) && !KEPT.contains(e.getUUID())) Sites.discardLater(e); });
	}

	public static void clear() { RUNS.clear(); KEPT.clear(); }

	/** The event running in a site now (for the test and the command), or null. */
	public static Run running(String site) { return RUNS.get(site); }

	static String sectName(String id) { return Lang.k(Lang.NS + "sect." + id); }

	/* ------------------------------------------------------------------ each second */

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 9) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		ServerLevel lv = server.overworld();
		long clock = lv.getOverworldClockTime(), day = Schedule.day(clock), now = lv.getGameTime();
		Map<String, List<ServerPlayer>> here = present(server, lv, d);
		for (Iterator<Run> it = RUNS.values().iterator(); it.hasNext(); ) {
			Run r = it.next();
			WorldData.Site s = d.site(r.site);
			if (s == null) { putAway(r); it.remove(); continue; }
			if (r.over) { if (r.day != day && now > r.endTick) it.remove(); continue; }
			List<ServerPlayer> ps = here.getOrDefault(r.site, List.of());
			r.absent = ps.isEmpty() ? r.absent + 1 : 0;
			if (r.absent >= SectEvents.ABSENT_SECONDS || now >= r.endTick) { pass(r, s, ps); continue; }
			try { step(lv, d, s, r, ps, now); }
			catch (RuntimeException ex) { com.myriadthunder.MyriadThunder.LOGGER.warn("[events] {} in {} failed; it is put away", r.kind, r.site, ex); putAway(r); r.over = true; }
		}
		long tod = Math.floorMod(clock, 24000L);
		for (Map.Entry<String, List<ServerPlayer>> e : here.entrySet()) {
			if (RUNS.containsKey(e.getKey())) continue;
			WorldData.Site s = d.site(e.getKey());
			SectEvents.Kind k = SectEvents.of(s.seed, day, SectSpies.opponent(d, s.sect) != null);
			if (!SectEvents.opens(k, tod)) continue;
			if (k == SectEvents.Kind.TIDE && lv.getDifficulty() == Difficulty.PEACEFUL) { RUNS.put(s.id, quiet(s, day, k, now + SectEvents.until(k) - tod)); continue; }   // on peaceful the beasts keep away
			begin(lv, d, s, day, k, now + SectEvents.until(k) - tod, e.getValue());
		}
	}

	static Run quiet(WorldData.Site s, long day, SectEvents.Kind k, long end) { Run r = new Run(s.id, day, k, end); r.over = true; return r; }

	/** The sect's own players in its grounds, by site. */
	static Map<String, List<ServerPlayer>> present(MinecraftServer server, ServerLevel lv, WorldData d) {
		Map<String, List<ServerPlayer>> here = new HashMap<>();
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level() != lv || p.isSpectator() || !p.isAlive()) continue;
			Cultivator c = ServerLogic.get(p);
			if (!c.created || c.sect == null) continue;
			WorldData.Site s = SectLife.root(d, d.siteAt(p.getBlockX(), p.getBlockZ()));
			if (s == null || !"sect".equals(s.kind) || !c.sect.equals(s.sect)) continue;
			here.computeIfAbsent(s.id, k -> new ArrayList<>()).add(p);
		}
		return here;
	}

	/** An operator's /myriad event: begin one now in the sect the player stands in (any event running there is put away). */
	public static String force(ServerPlayer p, SectEvents.Kind k) {
		WorldData d = WorldData.peek();
		ServerLevel lv = p.level().getServer().overworld();
		WorldData.Site s = d == null || p.level() != lv ? null : SectLife.root(d, d.siteAt(p.getBlockX(), p.getBlockZ()));
		if (s == null || !"sect".equals(s.kind)) return "Stand in a sect's grounds first.";
		if (k == SectEvents.Kind.SPY && SectSpies.opponent(d, s.sect) == null) return "The " + s.name + " has no rival or enemy to send a spy.";
		Run old = RUNS.remove(s.id);
		if (old != null) putAway(old);
		List<ServerPlayer> ps = present(lv.getServer(), lv, d).getOrDefault(s.id, List.of(p));
		begin(lv, d, s, Schedule.day(lv.getOverworldClockTime()), k, lv.getGameTime() + SectEvents.until(k) - SectEvents.from(k), ps.isEmpty() ? List.of(p) : ps);
		return null;
	}

	static void begin(ServerLevel lv, WorldData d, WorldData.Site s, long day, SectEvents.Kind k, long end, List<ServerPlayer> ps) {
		Run r = new Run(s.id, day, k, end);
		RUNS.put(s.id, r);
		switch (k) {
			case TIDE -> {
				r.nextWave = lv.getGameTime();
				lv.playSound(null, ps.get(0).getX(), ps.get(0).getY(), ps.get(0).getZ(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2f, 0.8f);
				tell(ps, Lang.k(P + "tide.begin", s.name, WorldData.direction(ps.get(0).getX(), ps.get(0).getZ(), gate(s)[0], gate(s)[2])), ChatFormatting.GOLD);
			}
			case SPY -> { r.other = SectSpies.opponent(d, s.sect); if (r.other == null) r.over = true; else appear(lv, s, r, ps); }
			case VISITOR -> { r.other = guest(d, s, day); if (r.other == null) r.over = true; else appear(lv, s, r, ps); }
			default -> r.over = true;
		}
	}

	/**
	 * The spy or the visitor steps into the grounds: at their place (the library, the plaza) if its land is loaded, else
	 * within sight of a player inside the wall. Tried again each second while nowhere will do, for half a minute.
	 */
	static void appear(ServerLevel lv, WorldData.Site s, Run r, List<ServerPlayer> ps) {
		WorldData.Zone z = r.kind == SectEvents.Kind.SPY ? spyZone(s) : s.zone("plaza");
		int[] at = z == null ? null : zoneSpot(lv, z);
		boolean there = at != null;
		if (at == null) for (ServerPlayer p : ps) if ((at = near(lv, s, p, r.kind == SectEvents.Kind.SPY ? 18 : 6)) != null) break;
		if (at != null) r.npc = r.kind == SectEvents.Kind.SPY ? spy(lv, s, r.other, at) : visitor(lv, s, r.other, at, r.day);
		if (r.npc == null) {
			if (++r.fails >= 30) { r.over = true; com.myriadthunder.MyriadThunder.LOGGER.info("[events] the {} found no place to appear in {} (zone {}, loaded {})", r.kind, s.id, z == null ? "none" : z.name, at != null); }
			return;
		}
		String where = there && z.label != null ? z.label.toLowerCase(java.util.Locale.ROOT) : null;
		if (r.kind == SectEvents.Kind.SPY) tell(ps, Lang.k(P + "spy.begin", where == null ? Lang.k(P + "spy.halls") : where), ChatFormatting.GOLD);
		else tell(ps, Lang.k(P + "visit.begin", r.npc.getCustomName().getString(), sectName(r.other), where == null ? s.name : where), ChatFormatting.GOLD);
	}

	/** Footing at a zone's middle, if its chunk is loaded now. */
	static int[] zoneSpot(ServerLevel lv, WorldData.Zone z) {
		if (lv.getChunkSource().getChunkNow(z.cx() >> 4, z.cz() >> 4) == null) return null;
		return Travel.footing(lv, z.cx(), z.y0 + 1, z.cz());
	}

	/** Footing about r blocks from a player, inside the sect's wall (or in its grounds if it has none), on loaded land. */
	static int[] near(ServerLevel lv, WorldData.Site s, ServerPlayer p, int r) {
		boolean anyWall = Sites.walled(s, s.x, s.z);
		for (int rr : new int[]{r, Math.max(4, r / 2), r + r / 2, 4}) for (int k = 0; k < 12; k++) {
			double a = k * Math.PI / 6 + rr;
			int x = (int) Math.floor(p.getX() + Math.cos(a) * rr), z = (int) Math.floor(p.getZ() + Math.sin(a) * rr);
			if (lv.getChunkSource().getChunkNow(x >> 4, z >> 4) == null || x < s.x0 || x > s.x1 || z < s.z0 || z > s.z1 || (anyWall && !Sites.walled(s, x, z))) continue;
			int[] f = Travel.footing(lv, x, p.getBlockY(), z);
			if (Math.abs(f[1] - p.getBlockY()) <= 12) return f;
		}
		return null;
	}

	static void step(ServerLevel lv, WorldData d, WorldData.Site s, Run r, List<ServerPlayer> ps, long now) {
		switch (r.kind) {
			case TIDE -> tide(lv, d, s, r, ps, now);
			case SPY -> {
				Npc n = r.npc;
				if (n == null && !r.caught) { appear(lv, s, r, ps); return; }
				if (n == null || n.isRemoved() || !n.isAlive()) {
					if (!r.caught) tell(ps, Lang.k(P + (n != null && n.lurking ? "spy.unfound" : "spy.escaped"), sectName(r.other)), ChatFormatting.GRAY);
					r.over = true;
					return;
				}
				if (!n.lurking) return;
				for (ServerPlayer p : ps) {
					if (p.distanceToSqr(n) > SectEvents.SPOT * SectEvents.SPOT || !n.hasLineOfSight(p) || p.isCreative()) continue;
					n.lurking = false;
					n.setCustomName(V6Logic.tx(Lang.NS + "sig.rival.name", Lang.k(Lang.NS + "sect." + r.other)).withStyle(ChatFormatting.RED));
					n.setTarget(p);
					tell(ps, Lang.k(P + "spy.seen", p.getName().getString(), sectName(r.other)), ChatFormatting.RED);
					break;
				}
			}
			case VISITOR -> {
				if (r.npc == null) { appear(lv, s, r, ps); return; }
				if (r.npc.isRemoved()) { r.over = true; return; }
				if (r.npc.getTarget() != null) r.npc.setTarget(null);   // a guest does not brawl
			}
			default -> r.over = true;
		}
	}

	/** The event's time is up, or no one was there: its bodies go. */
	static void pass(Run r, WorldData.Site s, List<ServerPlayer> ps) {
		switch (r.kind) {
			case TIDE -> { if (!r.beasts.isEmpty()) tell(ps, Lang.k(P + "tide.ebbs"), ChatFormatting.GRAY); }
			case SPY -> { if (r.npc != null && r.npc.isAlive() && !r.caught) tell(ps, Lang.k(P + "spy.unfound", sectName(r.other)), ChatFormatting.GRAY); }
			case VISITOR -> { if (r.npc != null && r.npc.isAlive()) tell(ps, Lang.k(P + "visit.leaves", r.npc.getCustomName().getString()), ChatFormatting.GRAY); }
			default -> {}
		}
		putAway(r);
		r.over = true;
	}

	static void putAway(Run r) {
		for (Mob b : r.beasts) { KEPT.remove(b.getUUID()); b.discard(); }
		r.beasts.clear();
		if (r.npc != null && !r.npc.isRemoved()) r.npc.discard();
	}

	static void tell(List<ServerPlayer> ps, String line, ChatFormatting f) {
		for (ServerPlayer p : ps) p.sendSystemMessage(Component.literal(Lang.plain(line)).withStyle(f));
	}

	/* ------------------------------------------------------------------ the beast tide */

	static int[] gate(WorldData.Site s) { return Travel.gate(s); }

	static void tide(ServerLevel lv, WorldData d, WorldData.Site s, Run r, List<ServerPlayer> ps, long now) {
		r.beasts.removeIf(b -> { if (b.isAlive() && !b.isRemoved()) return false; KEPT.remove(b.getUUID()); return true; });
		int[] g = gate(s);
		for (Mob b : r.beasts) {
			LivingEntity t = b.getTarget();
			if (t != null && t.isAlive() && t.distanceToSqr(b) < 48 * 48) continue;
			ServerPlayer best = null;
			for (ServerPlayer p : ps) if (!p.isCreative() && p.distanceToSqr(b) < 48 * 48 && (best == null || p.distanceToSqr(b) < best.distanceToSqr(b))) best = p;
			if (best != null) b.setTarget(best);
			else if (b.getNavigation().isDone()) b.getNavigation().moveTo(g[0] + 0.5, g[1], g[2] + 0.5, 1.0);
		}
		if (r.beasts.isEmpty() && r.wave >= SectEvents.WAVES) {
			r.held = true;
			r.over = true;
			for (ServerPlayer p : ps) {
				if (!r.fought.contains(p.getUUID())) { ServerLogic.say(p, Lang.k(P + "tide.held.seen")); continue; }
				Cultivator c = ServerLogic.get(p);
				double v = SectEvents.merit(SectEvents.HELD_BOUTS, Rules.derive(c).tau);
				Rules.addMerit(c, v);
				ServerLogic.say(p, Lang.k(P + "tide.held", Math.round(v * Sects.meritMult(c))));
			}
			return;
		}
		if (r.wave >= SectEvents.WAVES || (!r.beasts.isEmpty() && now < r.nextWave)) return;
		int came = wave(lv, d, s, r, ps, g);
		if (came == 0) {
			if (++r.fails >= 30) { tell(ps, Lang.k(P + "tide.aside"), ChatFormatting.GRAY); r.over = true; }
			return;
		}
		r.fails = 0;
		r.wave++;
		r.nextWave = now + SectEvents.WAVE_GAP * 20L;
		tell(ps, Lang.k(r.wave == SectEvents.WAVES ? P + "tide.last" : P + "tide.wave", r.wave, SectEvents.WAVES), ChatFormatting.RED);
	}

	/** Wave r.wave, on open ground beyond the gate (outside the wall), each beast at the nearest of the sect's players. */
	static int wave(ServerLevel lv, WorldData d, WorldData.Site s, Run r, List<ServerPlayer> ps, int[] g) {
		double ax = g[0] - s.x, az = g[2] - s.z, len = Math.hypot(ax, az);
		double ox = len < 1 ? 0 : ax / len * 14, oz = len < 1 ? 0 : az / len * 14;
		int band = 0;
		for (ServerPlayer p : ps) band = Math.max(band, MissionBoard.band(ServerLogic.get(p).rank));
		int n = SectEvents.waveSize(r.wave), came = 0;
		long seed = s.seed * 31 + r.day * 7 + r.wave;
		for (int i = 0; i < n; i++) {
			int[] at = null;
			for (int t = 0; t < 4 && at == null; t++) at = Director.ground(lv, d, g[0] + ox, g[2] + oz, g[1], 0, 10, seed + i * 101, t, s);
			if (at == null) continue;
			boolean leader = r.wave == SectEvents.WAVES - 1 && i == 0;
			EntityType<? extends Mob> type = leader || i % 2 == 0 ? EntityTypes.HOGLIN : EntityTypes.SPIDER;
			Mob b = type.create(lv, EntitySpawnReason.EVENT);
			if (b == null) continue;
			b.addTag(TAG);
			if (b instanceof net.minecraft.world.entity.monster.hoglin.Hoglin h) h.setImmuneToZombification(true);
			var hp = b.getAttribute(Attributes.MAX_HEALTH);
			if (hp != null) hp.setBaseValue(Math.max(30, hp.getBaseValue()) * SectEvents.beastHealth(band, leader));
			var dmg = b.getAttribute(Attributes.ATTACK_DAMAGE);
			if (dmg != null) dmg.setBaseValue(dmg.getBaseValue() * SectEvents.beastBite(band));
			b.setHealth(b.getMaxHealth());
			if (leader) { b.setCustomName(Component.literal(Lang.plain(Lang.k(P + "tide.leader"))).withStyle(ChatFormatting.GOLD)); b.setCustomNameVisible(true); }
			b.snapTo(at[0] + 0.5, at[1], at[2] + 0.5, lv.getRandom().nextFloat() * 360, 0);
			KEPT.add(b.getUUID());
			if (!lv.addFreshEntity(b)) { KEPT.remove(b.getUUID()); continue; }
			ServerPlayer near = null;
			for (ServerPlayer p : ps) if (!p.isCreative() && (near == null || p.distanceToSqr(b) < near.distanceToSqr(b))) near = p;
			if (near != null && near.distanceToSqr(b) < 48 * 48) b.setTarget(near);
			else b.getNavigation().moveTo(g[0] + 0.5, g[1], g[2] + 0.5, 1.0);
			r.beasts.add(b);
			came++;
		}
		return came;
	}

	/** A player felled something: one of a tide's beasts pays its bit of contribution to a disciple of the sect. */
	public static void onKill(ServerPlayer p, LivingEntity e) {
		if (!e.entityTags().contains(TAG)) return;
		KEPT.remove(e.getUUID());
		for (Run r : RUNS.values()) {
			if (!r.beasts.remove(e)) continue;
			Cultivator c = ServerLogic.get(p);
			WorldData.Site s = WorldData.peek() == null ? null : WorldData.peek().site(r.site);
			if (s == null || !s.sect.equals(c.sect)) return;
			r.fought.add(p.getUUID());
			double v = SectEvents.merit(SectEvents.BEAST_BOUTS, Rules.derive(c).tau);
			Rules.addMerit(c, v);
			SectLife.bar(p, Lang.plain(Lang.k(P + "tide.felled", Math.round(v * Sects.meritMult(c)), r.beasts.size())), ChatFormatting.GREEN);
			return;
		}
	}

	/* ------------------------------------------------------------------ the spy */

	static WorldData.Zone spyZone(WorldData.Site s) {
		for (String z : new String[]{"library0", "library", "vault", "treasury"}) { WorldData.Zone q = s.zone(z); if (q != null) return q; }
		return null;
	}

	static Npc spy(ServerLevel lv, WorldData.Site s, String from, int[] at) {
		Npc n = Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
		if (n == null) return null;
		Random rnd = new Random(s.seed * 17 + lv.getGameTime());
		n.temp = true;
		n.rival = from; n.against = s.sect; n.war = false;
		n.lurking = true;
		n.tau = Sects.rivalTau(Math.max(1, strongestDisciple(s)), rnd.nextDouble());
		n.lifeEnd = lv.getGameTime() + (SectEvents.SPY_TO - SectEvents.SPY_FROM);
		n.setSkin(from + "_rival_" + (rnd.nextBoolean() ? "f" : "m"));
		n.setCustomName(Component.literal(Lang.plain(Lang.k(P + "spy.name"))).withStyle(ChatFormatting.DARK_GRAY));
		n.snapTo(at[0] + 0.5, at[1], at[2] + 0.5, rnd.nextFloat() * 360, 0);
		n.setHomeTo(new net.minecraft.core.BlockPos(at[0], at[1], at[2]), 8);
		return lv.addFreshEntity(n) ? n : null;
	}

	/** The spy is as strong as the sect's inner disciples. */
	static double strongestDisciple(WorldData.Site s) {
		double t = 0;
		for (Roster.Member m : s.roster) if (!m.dead && m.rank <= Data.RANK_INNER) t = Math.max(t, m.tau());
		return t;
	}

	/** A spy of an event has fallen (Rivals.died): the sect pays for them, beyond the usual for a rival. */
	public static void spyDied(Npc n, DamageSource src) {
		for (Run r : RUNS.values()) {
			if (r.npc != n) continue;
			r.caught = true;
			r.over = true;
			WorldData d = WorldData.peek();
			WorldData.Site s = d == null ? null : d.site(r.site);
			if (s != null) SectRelations.move(s.sect, r.other, Relations.SPY);
			if (!(src.getEntity() instanceof ServerPlayer p) || s == null) return;
			Cultivator c = ServerLogic.get(p);
			if (!s.sect.equals(c.sect)) return;
			double v = SectEvents.merit(SectEvents.SPY_BOUTS, Rules.derive(c).tau);
			Rules.addMerit(c, v);
			ServerLogic.say(p, Lang.k(P + "spy.caught", sectName(r.other), Math.round(v * Sects.meritMult(c))));
			return;
		}
	}

	/* ------------------------------------------------------------------ the visiting elder */

	/** A sect on good or neutral terms with this one, by the day; null if none. */
	static String guest(WorldData d, WorldData.Site s, long day) {
		List<String> ok = new ArrayList<>();
		for (String o : SectRelations.sects(d)) {
			if (o.equals(s.sect) || Data.sect(o) == null) continue;
			Relations.Band b = SectRelations.band(s.sect, o);
			if (b == Relations.Band.ALLIED || b == Relations.Band.FRIENDLY || b == Relations.Band.NEUTRAL) ok.add(o);
		}
		if (ok.isEmpty()) return null;
		return ok.get(new Random(s.seed * 7919 + day).nextInt(ok.size()));
	}

	static Npc visitor(ServerLevel lv, WorldData.Site s, String from, int[] at, long day) {
		Npc n = Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
		if (n == null) return null;
		Random rnd = new Random(s.seed * 31 + day);
		boolean female = rnd.nextBoolean();
		n.temp = true;
		n.visitor = from;
		n.setPermanentlyInvulnerable(true);
		n.setSkin(from + "_elder_" + (female ? "f" : "m"));
		n.setCustomName(Component.literal(Lang.plain(Lang.k(P + "visit.name", Roster.name(rnd, female)))).withStyle(ChatFormatting.AQUA));
		n.setCustomNameVisible(true);
		n.snapTo(at[0] + 0.5, at[1], at[2] + 0.5, rnd.nextFloat() * 360, 0);
		n.setHomeTo(new net.minecraft.core.BlockPos(at[0], at[1], at[2]), 3);
		return lv.addFreshEntity(n) ? n : null;
	}

	/** Speaking to the visiting elder: once in their stay, a word of guidance (a lecture's quickening of insight). */
	public static void visitorTalk(ServerPlayer p, Npc n) {
		Run r = null;
		for (Run q : RUNS.values()) if (q.npc == n) r = q;
		Cultivator c = ServerLogic.get(p);
		if (r == null || !c.created) return;
		final Run run = r;
		SectLife.Talk t = new SectLife.Talk(n.getCustomName().getString(), Lang.plain(Lang.k(P + "visit.sub", sectName(n.visitor))));
		t.say(Lang.k(P + "visit.hello", sectName(n.visitor)));
		boolean done = run.asked.contains(p.getUUID());
		t.opt(Lang.k(P + "visit.ask"), Lang.k(done ? P + "visit.ask.done" : P + "visit.ask.tip"), !done, q -> guidance(q, run, n.visitor));
		SectLife.show(p, t);
	}

	/** The word of guidance: faster insight for as long as a lecture's, and a little standing with the guest's sect. */
	public static void guidance(ServerPlayer p, Run r, String from) {
		if (!r.asked.add(p.getUUID())) return;
		Cultivator c = ServerLogic.get(p);
		c.lectureLeft = Math.max(c.lectureLeft, Data.LECTURE_SEC);
		c.rep.merge(from, 2.0, Double::sum);
		p.level().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.5, p.getZ(), 30, 0.5, 0.6, 0.5, 0.4);
		ServerLogic.say(p, Lang.k(P + "visit.word", Math.round(Data.LECTURE_SEC / 60)));
	}
}
