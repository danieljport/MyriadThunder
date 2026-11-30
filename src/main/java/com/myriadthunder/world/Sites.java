package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Qi;
import com.myriadthunder.core.Roster;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Where the sects, cities, camps and families stand in a world, and the work of raising them. Everything is
 * sited once, when a world first starts, from the world's seed; the building itself is done chunk by chunk as
 * chunks load, a few each tick, so nothing is built that nobody will ever see.
 */
public final class Sites {
	private Sites() {}

	static final LongLinkedOpenHashSet PENDING = new LongLinkedOpenHashSet();
	static final Map<String, Blueprint> PLANS = new LinkedHashMap<>(8, 0.75f, true);
	static final Map<String, CompletableFuture<Blueprint>> DRAWING = new HashMap<>();
	static final Set<String> FAILED = new HashSet<>();
	static final List<Work> ACTIVE = new ArrayList<>();
	public static final String TAG = "myriadthunder_site";

	/** The plan generation new sites are sited for. 0 is Myriad Thunder 2.0.0; from 2 on a sect stands on a plot; from 3 (2.4.8) buildings follow their court, roofs are sealed and gates meet the walls; from 4 (2.4.10) a token hall stands in the outer court and towns have sect offices; from 5 (2.4.12) the main hall has lecterns and cushions and the banner poles have festival posts; from 6 (2.4.14) towns have tournament grounds; from 7 (2.4.15) the herb gardens grow spirit herbs, the beast pens have troughs and straw and the vein rooms have a vein heart; from 9 (2.4.20) a lecture pavilion stands in the outer court (lectures and lessons are held there), the outer disciples sleep in barracks of bunks, the inner disciples in quarters of walled rooms, and the main hall seats each rank for the sect leader's teachings; from 10 (2.4.21) a stream runs through an outer court between two ponds, under bridges where it crosses the ways, its banks in the sect's water style; from 11 (2.4.28) the main gate hangs a pair of colossal gate leaves (open) and the arched ways into halls have pairs of tall or grand doors (open); from 12 (2.4.38) eight sects (Stories.DUNGEON) have a dungeon under the grand hall (SectDungeon); from 13 (2.4.45) a post stands between each pair of large doors; from 14 (2.4.49) the service buildings stand by the one rule of the layout sheet (scripture pavilion and promotion trial in the inner court, craft halls in the core, the vault behind the leader); from 15 (2.4.50) Profound Frost hangs soul lanterns (Fable 78: brighter light melts its lake); towns from 16 (TownWards.GEN), 17 (HOUSES), 18 (FULL), 19 (FIXES, the Anping fixes), 20 (ESTATES) and 21 (TownWards.CHARTER, 2.5.1.7): the Charter Courts, House Xuan's wing in the palace, the link streets in the palace ward. A family site at 21 does not mean a new world (old worlds stamp late families with PLAN_V): the new-world test for households is WorldData.seatsV. */
	public static final int PLAN_V = 21;
	/** Plans kept ready in memory, and the budgets of the building work (see handoff/0-f-design.md). */
	static final int PLANS_KEPT = 6, CHUNKS_PER_TICK = 3;
	static final long CHUNK_NANOS = 4_000_000L, TICK_NANOS = 8_000_000L;
	static final int SLICE_WRITES = 6000;

	private static final ExecutorService DRAUGHTSMAN = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Myriad Thunder plans");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		return t;
	});

	/** A chunk being built: one job for each site that touches it. */
	static final class Work {
		final long key;
		final int cx, cz;
		final LevelChunk chunk;
		final List<WorldData.Site> sites = new ArrayList<>();
		final List<Blueprint.Job> jobs = new ArrayList<>();
		int at;
		Work(long key, LevelChunk chunk) { this.key = key; this.cx = ChunkPos.getX(key); this.cz = ChunkPos.getZ(key); this.chunk = chunk; }
	}

	public static void init() {
		BlueprintProf.init();
		OldWorldRun.init();   // 2.5.1.7 (design D-M5): MT_OLDWORLD=record|check only
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (level.dimension() != Level.OVERWORLD) return;
			WorldData d = WorldData.peek();
			if (d == null || !d.placed) return;
			ChunkPos cp = chunk.getPos();
			if (needs(d, level, cp.x(), cp.z())) PENDING.add(cp.pack());
			if (!MEND.isEmpty()) mendLoaded(d, level, chunk);
			village(d, level, chunk);
		});
		// a chunk kept in memory out of reach comes back with no second CHUNK_LOAD, only this (Fable, F1): queue it as on a load
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, was, now) -> {
			if (level.dimension() != Level.OVERWORLD || was.isOrAfter(net.minecraft.server.level.FullChunkStatus.FULL) || !now.isOrAfter(net.minecraft.server.level.FullChunkStatus.FULL)) return;
			WorldData d = WorldData.peek();
			if (d == null || !d.placed) return;
			ChunkPos cp = chunk.getPos();
			if (needs(d, level, cp.x(), cp.z())) PENDING.add(cp.pack());
		});
		// a chunk that goes away half built is simply built again when it comes back: laying is safe to repeat
		ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
			if (level.dimension() != Level.OVERWORLD || ACTIVE.isEmpty()) return;
			long k = chunk.getPos().pack();
			ACTIVE.removeIf(w -> w.key == k);
		});
		// nothing wild is born inside a sect or a town: the halls are dim, and the people are not to be ambushed at home
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof net.minecraft.world.entity.monster.Monster) || entity instanceof com.myriadthunder.creature.MasterBeast || entity.tickCount > 0 || entity.entityTags().contains(Missions.TAG) || entity.entityTags().contains(SectEventRun.TAG)) return;   // 2.4.17: a mission's beasts may come
			WorldData d = WorldData.peek();
			if (d == null || level.dimension() != Level.OVERWORLD) return;
			WorldData.Site s = d.siteAt(entity.getBlockX(), entity.getBlockZ());
			if (s != null && !s.kind.equals("camp")) discardLater(entity);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (DISCARD.isEmpty()) return;
			List<net.minecraft.world.entity.Entity> now = new java.util.ArrayList<>(DISCARD);
			DISCARD.clear();
			for (net.minecraft.world.entity.Entity e : now) if (!e.isRemoved()) e.discard();
		});
	}

	/**
	 * 2.4.50: entities put away as they load, at the end of the tick: the load event comes while the game walks the
	 * entities of a chunk section, and a discard there broke that walk (a ConcurrentModificationException in
	 * PersistentEntitySectionManager.updateChunkStatus, found on the bench when a section's entities loaded after its chunk).
	 */
	static final List<net.minecraft.world.entity.Entity> DISCARD = new java.util.ArrayList<>();
	public static void discardLater(net.minecraft.world.entity.Entity e) { DISCARD.add(e); }

	static boolean needs(WorldData d, ServerLevel lv, int cx, int cz) {
		long k = ChunkPos.pack(cx, cz);
		for (WorldData.Site s : d.at(cx, cz)) if (s.parent == null && ready(s) && (!s.isBuilt(k) || s.isSealing(k)) && !FAILED.contains(s.id)) return true;
		if (!d.veinSet.contains(k)) {
			int cell = Data.VEIN_CELL;
			for (Qi.Vein v : Qi.cell(d.seed, Math.floorDiv(cx << 4, cell), Math.floorDiv(cz << 4, cell))) if (v.x() >> 4 == cx && v.z() >> 4 == cz) return true;
		}
		return false;
	}

	/* ------------------------------------------------------------------ plans */

	/** Draw a site's plan. A plan is a pure function of its site: it never reads the world, so any thread may draw it. */
	static Blueprint draw(WorldData.Site s) {
		long t0 = System.nanoTime();
		Blueprint b;
		Blueprint.GEN.set(s.planV);
		Blueprint.SECT.set("sect".equals(s.kind) ? s.sect : null);
		try { b = s.kind.equals("sect") ? (plotted(s) ? BlueprintSect.build(s) : SectPlan.build(s)) : s.kind.equals("demo") ? BlueprintDemo.build(s) : s.kind.equals("peak") ? PeakPlan.build(s) : TownPlan.build(s); }
		finally { Blueprint.GEN.remove(); Blueprint.SECT.remove(); }
		if (!plotted(s) && (SectAudit.ON || SectAudit.ASKED.remove(s.id))) SectAudit.log(SectAudit.audit(s, null, b));
		b.finish();
		if (System.getenv("MT_DUMP") != null && java.util.Arrays.asList(System.getenv("MT_DUMP").split(",")).contains(s.id)) b.dumpTo(java.nio.file.Path.of("dump-" + s.id + ".txt"));
		if (BlueprintProf.ON) BlueprintProf.took("plan", t0);
		return b;
	}

	/**
	 * TEST (2.4.38): the hash of a site's plan drawn as if it had been sited for plan generation v, from a copy of the
	 * site, so that the live site and its plans are not touched. Returns {hash, cells}.
	 */
	public static long[] proof(WorldData.Site s, int v) {
		WorldData.Site c = new WorldData.Site();
		try { for (java.lang.reflect.Field fl : WorldData.Site.class.getFields()) if (!java.lang.reflect.Modifier.isStatic(fl.getModifiers()) && !java.lang.reflect.Modifier.isFinal(fl.getModifiers())) fl.set(c, fl.get(s)); }
		catch (IllegalAccessException e) { throw new IllegalStateException(e); }
		c.planV = v;
		Blueprint b = draw(c);
		return new long[]{b.hash(), b.cells()};
	}

	/** {@link Blueprint#groundHash} of a site drawn at plan generation v (2.5.1.4, the old-world proof for the ground the plan shapes). */
	public static long groundProof(WorldData.Site s, int v) {
		WorldData.Site c = new WorldData.Site();
		try { for (java.lang.reflect.Field fl : WorldData.Site.class.getFields()) if (!java.lang.reflect.Modifier.isStatic(fl.getModifiers()) && !java.lang.reflect.Modifier.isFinal(fl.getModifiers())) fl.set(c, fl.get(s)); }
		catch (IllegalAccessException e) { throw new IllegalStateException(e); }
		c.planV = v;
		return draw(c).groundHash();
	}

	private static void keep(String id, Blueprint b) {
		PLANS.put(id, b);
		if (PLANS.size() > PLANS_KEPT) PLANS.remove(PLANS.keySet().iterator().next());
	}

	/** A site's plan, drawn here and now if it is not at hand. For siting and for anything that cannot wait. */
	public static Blueprint plan(WorldData.Site s) {
		Blueprint b = PLANS.get(s.id);
		if (b != null) return b;
		CompletableFuture<Blueprint> f = DRAWING.remove(s.id);
		b = f != null ? f.join() : draw(s);
		keep(s.id, b);
		return b;
	}

	/** A site's plan if it is at hand; if not, it is set to be drawn off the server thread and null comes back. */
	public static Blueprint planSoon(WorldData.Site s) {
		Blueprint b = PLANS.get(s.id);
		if (b != null) return b;
		if (FAILED.contains(s.id)) return null;   // 2.5.1.8 (review M1): a failed plan waits its minute (upkeep lifts it) instead of being redrawn at once
		CompletableFuture<Blueprint> f = DRAWING.get(s.id);
		if (f == null) {
			DRAWING.put(s.id, CompletableFuture.supplyAsync(() -> draw(s), DRAUGHTSMAN));
			return null;
		}
		if (!f.isDone()) return null;
		DRAWING.remove(s.id);
		try { b = f.join(); }
		catch (Exception e) {
			// a plan that cannot be drawn must never stop the server: leave the site unbuilt for this session and say so
			fail(s, String.valueOf(e.getCause() != null ? e.getCause() : e));
			MyriadThunder.LOGGER.error("Could not draw the plan of {}; it is left unbuilt for a minute, then tried again", s.id, e);
			return null;
		}
		keep(s.id, b);
		return b;
	}

	public static void clear() { TRIES.clear(); RETRY_AT.clear(); FAILED_AT.clear(); FAILED_WHY.clear(); sweepTick = 0; PENDING.clear(); PLANS.clear(); ACTIVE.clear(); DRAWING.clear(); FAILED.clear(); SURVEYS.clear(); RAISING.clear(); MEND.clear(); caughtUp = false; FIRST = null; StartTown.clear(); Director.clear(); }
	public static int pending() { return PENDING.size() + ACTIVE.size(); }
	static void forget(WorldData.Site s) { PLANS.remove(s.id); DRAWING.remove(s.id); }

	/* ------------------------------------------------------------------ each tick */

	public static void tick(MinecraftServer server) {
		ServerLevel lv = server.overworld();
		WorldData d = WorldData.get(server);
		if (!d.placed) {
			long t0 = System.nanoTime();
			place(server, d);
			if (BlueprintProf.ON) BlueprintProf.took("siting", t0);
			MyriadThunder.LOGGER.info("Myriad Thunder sited {} places in {} ms", d.sites.size(), (System.nanoTime() - t0) / 1_000_000L);
			return;
		}
		if (!caughtUp) {
			caughtUp = true;
			long t0 = System.nanoTime();
			int n = d.sites.size();
			catchUp(server, d);
			if (d.sites.size() != n || !RAISING.isEmpty()) MyriadThunder.LOGGER.info("Myriad Thunder sited {} more places in {} ms; {} sects are being surveyed and drawn", d.sites.size() - n, (System.nanoTime() - t0) / 1_000_000L, RAISING.size());
		}
		if (!RAISING.isEmpty()) BlueprintProf.part("sites.raise", () -> raise(server, d));
		if (DEMO && !demoDone) { demoDone = true; demo(server, d); }
		BlueprintProf.part("sites.director", () -> Director.tick(server, d));
		if (BlueprintProf.ON && BlueprintProf.bench(server, d)) return;
		BlueprintProf.part("sites.upkeep", () -> upkeep(server, d, lv));
		if (PENDING.isEmpty() && ACTIVE.isEmpty()) return;
		// a server that is already behind gets a smaller share, except for what a player is standing near (O2)
		boolean behind = server.getCurrentSmoothedTickTime() > 45;
		List<net.minecraft.server.level.ServerPlayer> players = lv.players();
		boolean seen = false;
		if (behind) {
			for (Work w : ACTIVE) if (near(players, w.key)) { seen = true; break; }
			if (!seen) for (LongIterator it = PENDING.iterator(); it.hasNext() && !seen; ) seen = near(players, it.nextLong());
		}
		long until = System.nanoTime() + (behind ? (seen ? 2 * TICK_NANOS : TICK_NANOS / 4) : TICK_NANOS);
		int steps = behind && !seen ? 1 : CHUNKS_PER_TICK, looked = 0;
		while (steps > 0 && System.nanoTime() < until) {
			Work w = ACTIVE.isEmpty() ? null : ACTIVE.get(0);
			if (w == null) {
				if (PENDING.isEmpty() || looked++ > 8) break;
				w = begin(d, lv, server);
				if (w == null) continue;
				ACTIVE.add(w);
			}
			long c0 = System.nanoTime();
			boolean done;
			try { done = step(d, lv, w, new Blueprint.Budget(Math.min(CHUNK_NANOS, Math.max(500_000L, until - c0)), SLICE_WRITES)); }
			catch (Exception e) {
				done = true;
				failed(w, e);
			}
			if (BlueprintProf.ON) { BlueprintProf.took("chunk", c0); BlueprintProf.PART.merge("sites.build", System.nanoTime() - c0, Long::sum); }
			if (done) ACTIVE.remove(w);
			else if (ACTIVE.size() > 1) { ACTIVE.remove(w); ACTIVE.add(w); }
			steps--;
		}
	}

	/* ------------------------------------------------------------------ chunks that fail, wait or stay sealed (O2 to O4) */

	/** How near a player a chunk must be to be built first and at full pace when the server is behind (O2). */
	static final int NEAR = 96;
	/** A chunk whose build throws is tried again so many times, so far apart (O3). */
	static final int RETRIES = 3;
	static final long RETRY_MS = 2000, FAILED_MS = 60_000, SWEEP_TICKS = 6000;
	static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap TRIES = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
	static final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap RETRY_AT = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
	static final Map<String, Long> FAILED_AT = new HashMap<>();
	static final Map<String, String> FAILED_WHY = new HashMap<>();
	static long sweepTick;

	/** A chunk's build threw: try it again in 2 s, up to 3 times, then say where once and leave it to its next load. */
	static void failed(Work w, Exception e) {
		int n = TRIES.addTo(w.key, 1) + 1;
		if (n == 1) MyriadThunder.LOGGER.error("Could not build chunk {}, {}; trying again", w.cx, w.cz, e);
		if (n <= RETRIES) RETRY_AT.put(w.key, System.currentTimeMillis() + RETRY_MS);
		else { MyriadThunder.LOGGER.error("Gave up on chunk {}, {} (blocks {}, {}) after {} tries; it is tried again when it next loads", w.cx, w.cz, w.cx << 4, w.cz << 4, n); TRIES.remove(w.key); }
	}

	/** Mark a site's plan as not drawable for a minute (O3); null why: as before. */
	static void fail(WorldData.Site s, String why) { FAILED.add(s.id); FAILED_AT.put(s.id, System.currentTimeMillis()); FAILED_WHY.put(s.id, why); }

	/** Retries that are due, failed plans that have waited a minute, and the sweep of sealed chunks every five minutes. */
	static void upkeep(MinecraftServer server, WorldData d, ServerLevel lv) {
		long now = System.currentTimeMillis();
		if (!RETRY_AT.isEmpty()) for (var it = RETRY_AT.long2LongEntrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			if (e.getLongValue() > now) continue;
			// read the key first: fastutil spoils a removed entry (its index becomes -1, and reading it throws)
			long k = e.getLongKey();
			it.remove();
			if (lv.getChunkSource().getChunkNow(ChunkPos.getX(k), ChunkPos.getZ(k)) != null) PENDING.add(k);
		}
		if (!FAILED_AT.isEmpty()) for (var it = FAILED_AT.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			if (now - e.getValue() < FAILED_MS) continue;
			it.remove();
			FAILED.remove(e.getKey());
			WorldData.Site s = d.site(e.getKey());
			MyriadThunder.LOGGER.info("Trying the plan of {} again", e.getKey());
			if (s != null && !ready(s) && !RAISING.contains(s)) RAISING.add(s);
			else if (s != null) enqueue(lv, s);
		}
		// O4: chunks still holding a bulkhead are looked at again, with their unbuilt neighbours that are here now
		if (server.getTickCount() - sweepTick < SWEEP_TICKS) return;
		sweepTick = server.getTickCount();
		for (WorldData.Site s : d.sites) {
			if (s.sealing.isEmpty() || FAILED.contains(s.id)) continue;
			for (long k : new ArrayList<>(s.sealing)) {
				int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
				if (lv.getChunkSource().getChunkNow(cx, cz) == null) continue;
				PENDING.add(k);
				for (int i = 0; i < 4; i++) {
					int nx = cx + (i == 0 ? -1 : i == 1 ? 1 : 0), nz = cz + (i == 2 ? -1 : i == 3 ? 1 : 0);
					if (lv.getChunkSource().getChunkNow(nx, nz) != null && needs(d, lv, nx, nz)) PENDING.add(ChunkPos.pack(nx, nz));
				}
			}
		}
	}

	/** Is any player within NEAR blocks of this chunk's middle? */
	static boolean near(List<net.minecraft.server.level.ServerPlayer> players, long k) {
		double x = (ChunkPos.getX(k) << 4) + 8, z = (ChunkPos.getZ(k) << 4) + 8;
		for (net.minecraft.server.level.ServerPlayer p : players) if ((p.getX() - x) * (p.getX() - x) + (p.getZ() - z) * (p.getZ() - z) <= (double) NEAR * NEAR) return true;
		return false;
	}

	/**
	 * What /myriad sectcheck reports about a site as it stands in the world (O1): chunks of its footprint built,
	 * still holding a bulkhead, waiting, being built, failing; whether its plan failed and why; and the chunks
	 * within 96 blocks of the asking player that are not built.
	 */
	public static List<String> report(ServerLevel lv, WorldData.Site s, net.minecraft.server.level.ServerPlayer p) {
		List<String> out = new ArrayList<>();
		int all = 0, built = 0, loaded = 0, waiting = 0, active = 0, retrying = 0, nearUnbuilt = 0;
		for (int cx = s.x0 >> 4; cx <= s.x1 >> 4; cx++) for (int cz = s.z0 >> 4; cz <= s.z1 >> 4; cz++) {
			long k = ChunkPos.pack(cx, cz);
			all++;
			boolean b = s.isBuilt(k), here = lv.getChunkSource().getChunkNow(cx, cz) != null;
			if (b) built++;
			if (here) loaded++;
			if (PENDING.contains(k)) waiting++;
			for (Work w : ACTIVE) if (w.key == k) active++;
			if (RETRY_AT.containsKey(k) || TRIES.containsKey(k)) retrying++;
			if (!b && here && p != null && near(List.of(p), k)) nearUnbuilt++;
		}
		out.add(s.name + " (" + s.id + ", plan generation " + s.planV + "): " + built + " of " + all + " chunks built, " + s.sealing.size() + " still holding a bulkhead, " + loaded + " loaded now");
		out.add("Queue: " + waiting + " of its chunks waiting, " + active + " being built, " + retrying + " failed and being retried; " + PENDING.size() + " chunks waiting in all");
		if (FAILED.contains(s.id)) out.add("Its plan could not be drawn: " + FAILED_WHY.getOrDefault(s.id, "see the log") + "; tried again " + Math.max(0, (FAILED_MS - (System.currentTimeMillis() - FAILED_AT.getOrDefault(s.id, 0L))) / 1000) + " s from now");
		if (SectDungeon.WHY.containsKey(s.id)) out.add("No dungeon under it: " + SectDungeon.WHY.get(s.id));
		if (!ready(s)) out.add("It has not yet been surveyed and drawn.");
		if (p != null) out.add(nearUnbuilt == 0 ? "Every loaded chunk of it within " + NEAR + " blocks of you is built." : nearUnbuilt + " loaded chunks of it within " + NEAR + " blocks of you are not built yet.");
		return out;
	}

	/** Draw a site's plan again off the server thread and audit it (SectAudit); then call back on the server thread. */
	public static void audit(MinecraftServer server, WorldData.Site s, java.util.function.Consumer<SectAudit.Report> then) {
		SectAudit.ASKED.add(s.id);
		CompletableFuture.supplyAsync(() -> { draw(s); return SectAudit.last(s.id); }, DRAUGHTSMAN)
			.whenComplete((r, e) -> server.execute(() -> { if (e != null) MyriadThunder.LOGGER.error("Could not audit {}", s.id, e); then.accept(r); }));
	}

	/** Take the pending chunk nearest a player and start on it. Null if it turned out to need nothing, or must wait. */
	static Work begin(WorldData d, ServerLevel lv, MinecraftServer server) {
		long k = PENDING.firstLong();
		List<net.minecraft.server.level.ServerPlayer> players = lv.players();
		if (!players.isEmpty() && PENDING.size() > 1) {
			double best = Double.MAX_VALUE;
			for (LongIterator it = PENDING.iterator(); it.hasNext(); ) {
				long q = it.nextLong();
				double x = (ChunkPos.getX(q) << 4) + 8, z = (ChunkPos.getZ(q) << 4) + 8, near = Double.MAX_VALUE;
				for (net.minecraft.server.level.ServerPlayer p : players) near = Math.min(near, (p.getX() - x) * (p.getX() - x) + (p.getZ() - z) * (p.getZ() - z));
				if (near < best) { best = near; k = q; }
			}
		}
		PENDING.remove(k);
		int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
		LevelChunk ch = lv.getChunkSource().getChunkNow(cx, cz);
		if (ch == null) return null;
		Work w = work(d, lv, ch, false);
		if (w == null) { PENDING.add(k); return null; }   // a plan is still being drawn: come back to it
		return w;
	}

	/** Set up the jobs for a chunk. Null if a plan it needs is not ready (now: draw it at once instead of waiting). */
	static Work work(WorldData d, ServerLevel lv, LevelChunk ch, boolean now) {
		int cx = ch.getPos().x(), cz = ch.getPos().z();
		long k = ch.getPos().pack();
		Work w = new Work(k, ch);
		for (WorldData.Site s : d.at(cx, cz)) {
			if (s.parent != null || FAILED.contains(s.id) || !ready(s)) continue;
			boolean built = s.isBuilt(k);
			if (built && !s.isSealing(k)) continue;
			Blueprint b = now ? plan(s) : planSoon(s);
			if (b == null) { if (FAILED.contains(s.id)) continue; return null; }
			w.sites.add(s);
			w.jobs.add(new Blueprint.Job(b, lv, ch, (x, z) -> s.isBuilt(ChunkPos.pack(x, z)), s.isBegun(k), built));
		}
		return w;
	}

	/** Work on a chunk within a budget. True when everything it needs has been done. */
	static boolean step(WorldData d, ServerLevel lv, Work w, Blueprint.Budget bud) {
		while (w.at < w.jobs.size()) {
			Blueprint.Job j = w.jobs.get(w.at);
			WorldData.Site s = w.sites.get(w.at);
			boolean done = j.step(bud);
			if (j.didEase && !s.isBegun(w.key)) { s.markBegun(w.key, true); d.touch(); }
			if (!done) return false;
			boolean first = !s.isBuilt(w.key);
			long e0 = System.nanoTime();
			if (first) for (Blueprint.Extra e : j.b.extras(w.cx, w.cz)) extra(lv, s, e, w.chunk);
			if (BlueprintProf.ON && first && !j.b.extras(w.cx, w.cz).isEmpty()) BlueprintProf.took("extras", e0);
			s.markBuilt(w.key);
			s.markBegun(w.key, false);
			s.markSealing(w.key, j.bulkheads);
			d.touch();
			// a neighbour that was holding a bulkhead against this chunk may now let it go, and a built neighbour has
			// the posts on its edge joined again to what now stands beside them
			if (first) for (int i = 0; i < 4; i++) {
				int dx = i == 0 ? -1 : i == 1 ? 1 : 0, dz = i == 2 ? -1 : i == 3 ? 1 : 0;
				long n = ChunkPos.pack(w.cx + dx, w.cz + dz);
				if (!s.isBuilt(n)) continue;
				LevelChunk nc = lv.getChunkSource().getChunkNow(w.cx + dx, w.cz + dz);
				// a neighbour that is not here now is seen to when it next comes
				if (nc == null) { MEND.merge(n, edge(-dx, -dz), (a, b) -> a | b); continue; }
				if (s.isSealing(n)) PENDING.add(n);
				mended += j.b.mend(lv, nc, -dx, -dz);
			}
			w.at++;
		}
		if (!d.veinSet.contains(w.key)) {
			int cell = Data.VEIN_CELL;
			for (Qi.Vein v : Qi.cell(d.seed, Math.floorDiv(w.cx << 4, cell), Math.floorDiv(w.cz << 4, cell))) if (v.x() >> 4 == w.cx && v.z() >> 4 == w.cz) outcrop(lv, v, w.cx, w.cz);
			d.veinSet.add(w.key);
			d.veinChunks.add(w.key);
			d.touch();
		}
		return true;
	}

	/** Build a loaded chunk to the end, in budgeted slices, recording how long each slice took (the benchmark). */
	static void buildNow(WorldData d, ServerLevel lv, int cx, int cz, BlueprintProf.Series slices) {
		LevelChunk ch = lv.getChunkSource().getChunkNow(cx, cz);
		if (ch == null) return;
		PENDING.remove(ChunkPos.pack(cx, cz));
		Work w = work(d, lv, ch, true);
		for (boolean done = false; !done; ) {
			BlueprintProf.gcSince();
			long t0 = System.nanoTime(), c0 = BlueprintProf.cpu();
			int w0 = 0;
			for (Blueprint.Job j : w.jobs) w0 += j.writes;
			done = step(d, lv, w, new Blueprint.Budget(CHUNK_NANOS, SLICE_WRITES));
			long took = System.nanoTime() - t0, cpu = BlueprintProf.cpu() - c0, gc = BlueprintProf.gcSince();
			slices.add(took);
			BlueprintProf.series("slice cpu").add(cpu);
			int w1 = 0;
			for (Blueprint.Job j : w.jobs) w1 += j.writes;
			BlueprintProf.series("writes").add((w1 - w0) * 1_000_000L);
			if (took > 6_000_000L) BlueprintProf.out("slow slice " + cx + " " + cz + ": " + took / 1000 + " us (" + cpu / 1000 + " us on the thread's own CPU, " + gc + " ms of GC), " + (w1 - w0) + " writes, done " + done + ", extras " + BlueprintProf.series("extras").line());
		}
	}

	/** Look again at every chunk of a site that still holds a bulkhead (the benchmark, after a whole site is built). */
	static int settle(WorldData d, ServerLevel lv, WorldData.Site s) {
		for (Long k : new ArrayList<>(s.sealing)) {
			LevelChunk ch = (LevelChunk) lv.getChunk(ChunkPos.getX(k), ChunkPos.getZ(k), net.minecraft.world.level.chunk.status.ChunkStatus.FULL, true);
			Work w = work(d, lv, ch, true);
			while (!step(d, lv, w, Blueprint.Budget.unlimited())) { }
		}
		return s.sealing.size();
	}

	/** A natural vein shows at the surface as a few stones of its grade, with a richer knot of them below. */
	static void outcrop(ServerLevel lv, Qi.Vein v, int cx, int cz) {
		Random r = Qi.rng(lv.getSeed(), v.x(), v.z(), 9 + v.grade());
		BlockState stone = Wares.VEIN[v.grade()].defaultBlockState();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		int x0 = cx << 4, z0 = cz << 4;
		int vx = Math.max(x0 + 2, Math.min(x0 + 13, v.x())), vz = Math.max(z0 + 2, Math.min(z0 + 13, v.z()));
		int top = lv.getHeight(Heightmap.Types.OCEAN_FLOOR, vx, vz);
		if (d(lv).siteAt(vx, vz) != null) return;
		for (int i = 0; i < 3 + v.grade(); i++) {
			int x = vx + r.nextInt(5) - 2, z = vz + r.nextInt(5) - 2, y = lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
			int h = i == 0 ? 2 + v.grade() / 2 : 1 + r.nextInt(2);
			for (int yy = y - 1; yy < y + h; yy++) lv.setBlock(m.set(x, yy, z), stone, 2 | 16);
		}
		int rad = 2 + v.grade() / 2, yc = Math.max(lv.getMinY() + 8, top - 10 - r.nextInt(8));
		for (int dx = -rad; dx <= rad; dx++) for (int dz = -rad; dz <= rad; dz++) for (int dy = -rad; dy <= rad; dy++) {
			int x = vx + dx, z = vz + dz;
			if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15 || dx * dx + dy * dy + dz * dz > rad * rad + r.nextInt(3)) continue;
			if (lv.getBlockState(m.set(x, yc + dy, z)).isSolidRender()) lv.setBlock(m, stone, 2 | 16);
		}
	}

	static WorldData d(ServerLevel lv) { return WorldData.get(lv.getServer()); }

	/* ------------------------------------------------------------------ where am I in a sect */

	/** A place inside a sect: which sect, and which tier (0 outer, 1 inner, 2 core, 3 the leader's and elders' residences). */
	public record Tier(String sect, int tier, WorldData.Site site) {}

	/** Does this site stand on a plot (a sect that follows the land), not on the 2.0.0 square? */
	public static boolean plotted(WorldData.Site s) { return s != null && s.relief != null && "sect".equals(s.kind); }

	/** A sect sited for a plot, whether or not its land has been surveyed yet. */
	static boolean forPlot(WorldData.Site s) { return s.kind.equals("sect") && s.planV >= 2 && !SQUARE.contains(s.sect); }

	/**
	 * May this site be built and lived in? A sect on a plot is not ready until its land has been surveyed and its
	 * people have their homes, both of which are done off the server thread a little after it is sited. Until then
	 * it has a place and a name, and nothing else: no chunk of it is built, nobody is there, and {@link #tierAt},
	 * {@link #walled} and {@link #gateAt} answer as for open land.
	 */
	public static boolean ready(WorldData.Site s) { return !(forPlot(s) || TownWards.is(s) || s.estate != null) || (s.relief != null && s.homes); }   // 2.5.1.6: an estate waits for its survey too

	/**
	 * The sect and tier at a place, or null outside every sect's walls. Works for both kinds of sect: on a plot the
	 * tier is the plot's; in a 2.0.0 sect it is read from the named zones. Never slow: a plot that is not to hand
	 * (the first question after a restart) is made on another thread, and until it is there, within a second, the
	 * answer is null, and {@link #walled} and {@link #gateAt} answer false.
	 */
	public static Tier tierAt(ServerLevel lv, int x, int y, int z) {
		if (lv.dimension() != Level.OVERWORLD) return null;
		WorldData d = WorldData.peek();
		if (d == null) return null;
		WorldData.Site s = d.siteAt(x, z);
		if (s == null || !(s.kind.equals("sect") || plotted(s)) || !ready(s)) return null;
		if (plotted(s)) {
			BlueprintPlot p = BlueprintSect.plotSoon(s);
			if (p == null) return null;
			int[] l = BlueprintSect.local(s, x, z);
			int t = p.tierAt(l[0], l[1]);
			return t < 0 ? null : new Tier(s.sect, t, s);
		}
		if (!walled(s, x, z)) return null;
		int t = 0;
		for (WorldData.Zone zn : s.zones) {
			if (x < zn.x0 || x > zn.x1 || z < zn.z0 || z > zn.z1) continue;
			String n = zn.name;
			int zt = n.startsWith("peak") || n.startsWith("grand") || n.equals("leader") || n.equals("back") || n.startsWith("seclusion") || n.equals("cemetery") || n.equals("abyss") || n.equals("cliff") ? 3
				: n.equals("core") || n.equals("veinrooms") || n.startsWith("coreyard") ? 2
				: n.equals("inner") || n.equals("innerrooms") || n.equals("alchemy") || n.equals("forge") || n.equals("hall") || n.equals("shrine") || n.equals("vault") ? 1 : 0;
			t = Math.max(t, zt);
		}
		return new Tier(s.sect, t, s);
	}

	/** Inside the sect's walls? */
	public static boolean walled(WorldData.Site s, int x, int z) {
		if (!ready(s)) return false;
		if (plotted(s)) { BlueprintPlot p = BlueprintSect.plotSoon(s); int[] l = BlueprintSect.local(s, x, z); return p != null && p.walled(l[0], l[1]); }
		int lx = x - s.x, lz = z - (s.z - SectPlan.HEART_Z);
		return lx >= SectPlan.WX0 && lx <= SectPlan.WX1 && lz >= SectPlan.WZ0 && lz <= SectPlan.WZ1;
	}

	/** Standing in a gateway (so not thrown back by the wall)? */
	public static boolean gateAt(WorldData.Site s, int x, int z) {
		if (!ready(s)) return false;
		if (plotted(s)) { BlueprintPlot p = BlueprintSect.plotSoon(s); int[] l = BlueprintSect.local(s, x, z); return p != null && p.gateAt(l[0], l[1]); }
		int lx = x - s.x, lz = z - (s.z - SectPlan.HEART_Z);
		return Math.abs(lx) <= SectPlan.GATE_HALF + 1 && lz >= SectPlan.WZ1 - 5 && lz <= SectPlan.WZ1 + 4;
	}

	/* ------------------------------------------------------------------ chests and villagers */

	static void extra(ServerLevel lv, WorldData.Site s, Blueprint.Extra e, LevelChunk ch) {
		BlockPos pos = new BlockPos(e.x(), e.y(), e.z());
		if (e.kind().startsWith("chest:")) {
			// the job's own chunk: asking the level could hold the server thread on a chunk that is not full (Fable, F1)
			if (ch.getBlockEntity(pos) instanceof Container c) {
				// 2.5.1.8: a court chest is stocked for its court (the Pillar's robe), which the capital's plan draws
				WorldData.Site at = e.kind().equals("chest:charter") ? CharterCourts.courtAt(WorldData.get(lv.getServer()), pos) : null;
				fill(c, e.kind().substring(6), new Random(s.seed ^ pos.asLong()), at != null ? at : s);
			}
		} else if (e.kind().equals("formation")) {
			// O25: a formation core the plan drew counts as one laid by hand
			if (ch.getBlockState(pos).is(com.myriadthunder.Wares.FORMATION)) QiField.formationPlaced(lv, pos);
		} else if (e.kind().startsWith("cloud:")) {
			cloud(lv, e);
		} else if (e.kind().equals("villager")) {
			spawn(lv, EntityTypes.VILLAGER, pos);
		} else if (e.kind().startsWith("beast:")) {
			// the sect's beasts: mounts, a crane and a qilin, all gentle with the sect's own
			int i = e.kind().charAt(6) - '0';
			if (i == 0) { spawn(lv, EntityTypes.HORSE, pos); spawn(lv, EntityTypes.HORSE, pos.east(2)); }
			else {
				Mob m = com.myriadthunder.creature.Creatures.type(i == 1 ? com.myriadthunder.creature.Creatures.Kind.JADEWING_ROC : com.myriadthunder.creature.Creatures.Kind.THUNDER_QILIN).create(lv, EntitySpawnReason.STRUCTURE);
				if (m == null) return;
				m.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
				m.setPersistenceRequired();
				m.addTag(TAG);
				m.addTag(com.myriadthunder.creature.MasterBeast.SECT_TAG);
				net.minecraft.world.entity.ai.attributes.AttributeInstance sc = m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
				if (sc != null) sc.setBaseValue(0.55);
				m.setCustomName(net.minecraft.network.chat.Component.literal(i == 1 ? "Spirit Crane" : "Spirit Qilin"));
				lv.addFreshEntity(m);
			}
		}
	}

	public static final String CLOUD_TAG = "mt_cloud";

	/** One slab of a cloud: a block display, scaled. It has no body, does nothing each tick and is saved with its chunk. */
	static void cloud(ServerLevel lv, Blueprint.Extra e) {
		String[] p = e.kind().split(":");
		float sx = Float.parseFloat(p[1]), sy = Float.parseFloat(p[2]), sz = Float.parseFloat(p[3]);
		net.minecraft.world.entity.Display.BlockDisplay d = EntityTypes.BLOCK_DISPLAY.create(lv, EntitySpawnReason.STRUCTURE);
		if (d == null) return;
		d.setBlockState(BlueprintIslands.cloudState());
		d.setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(-sx / 2, 0, -sz / 2), null, new org.joml.Vector3f(sx, sy, sz), null));
		d.setViewRange(4f);
		d.setWidth(Math.max(sx, sz) * 1.5f);
		d.setHeight(sy * 2);
		d.setShadowRadius(0);
		d.snapTo(e.x() + 0.5, e.y(), e.z() + 0.5, 0, 0);
		d.addTag(CLOUD_TAG);
		lv.addFreshEntity(d);
	}

	static void spawn(ServerLevel lv, EntityType<? extends Mob> type, BlockPos pos) {
		Mob m = type.create(lv, EntitySpawnReason.STRUCTURE);
		if (m == null) return;
		m.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, lv.getRandom().nextFloat() * 360, 0);
		m.setPersistenceRequired();
		m.addTag(TAG);
		lv.addFreshEntity(m);
	}

	static void put(Container c, Random r, ItemStack st) {
		for (int tries = 0; tries < 20; tries++) {
			int slot = r.nextInt(c.getContainerSize());
			if (c.getItem(slot).isEmpty()) { c.setItem(slot, st); return; }
		}
	}

	static void fill(Container c, String kind, Random r, WorldData.Site s) {
		switch (kind) {
			case "treasury" -> {
				put(c, r, new ItemStack(Items.EMERALD, 12 + r.nextInt(20)));
				put(c, r, new ItemStack(Items.GOLD_INGOT, 8 + r.nextInt(16)));
				put(c, r, new ItemStack(Items.DIAMOND, 2 + r.nextInt(4)));
				put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[0], 6 + r.nextInt(10)));
				put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[1], 2 + r.nextInt(5)));
				if (r.nextInt(3) == 0) put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[2], 1 + r.nextInt(2)));
				put(c, r, ModContent.ingredient(Data.Ingredient.HERB_RARE, 1 + r.nextInt(3), 3 + r.nextInt(5)));
				put(c, r, ModContent.ingredient(Data.Ingredient.BEAST_CORE, 1 + r.nextInt(3), 2 + r.nextInt(3)));
				if (r.nextInt(2) == 0) put(c, r, new ItemStack(Wares.MAT_ITEM[1]));
			}
			case "armoury" -> {
				Data.WeaponKind[] ks = Data.WeaponKind.values();
				put(c, r, Wares.weapon(ks[r.nextInt(ks.length)], 0));
				put(c, r, Wares.weapon(ks[r.nextInt(ks.length)], r.nextInt(4) == 0 ? 1 : 0));
				put(c, r, new ItemStack(Items.IRON_INGOT, 6 + r.nextInt(12)));
				put(c, r, new ItemStack(r.nextBoolean() ? Items.IRON_CHESTPLATE : Items.IRON_HELMET));
				put(c, r, new ItemStack(Items.ARROW, 16 + r.nextInt(32)));
			}
			case "leader" -> {
				put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[3], 2 + r.nextInt(3)));
				put(c, r, Wares.weapon(Data.WeaponKind.values()[r.nextInt(4)], 2));
				put(c, r, new ItemStack(Wares.MAT_ITEM[2]));
			}
			case "family" -> {
				int g = Math.max(0, Math.min(3, s.grade));
				put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[0], 3 + r.nextInt(6)));
				if (g > 0) put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[Math.min(2, g)], 1 + r.nextInt(3)));
				put(c, r, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 1 + r.nextInt(2 + g), 4 + r.nextInt(6)));
				put(c, r, new ItemStack(Items.EMERALD, 3 + r.nextInt(8)));
				if (r.nextInt(3) == 0) put(c, r, Wares.weapon(Data.WeaponKind.values()[r.nextInt(4)], 0));
			}
			case "hermit", "inheritance" -> Hermitage.fill(c, kind, r, s);   // 2.4.34
			case "charter" -> CharterCourts.stock(c, r, s);                    // 2.5.1.7: a Charter Court's chest (its Pillar's disciples only)
			case "camp" -> {
				put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[0], 2 + r.nextInt(4)));
				put(c, r, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 1 + r.nextInt(3), 3 + r.nextInt(5)));
				put(c, r, ModContent.ingredient(Data.Ingredient.BEAST_CORE, 1 + r.nextInt(2), 1 + r.nextInt(3)));
				put(c, r, new ItemStack(Items.COOKED_BEEF, 4 + r.nextInt(6)));
			}
			default -> {
				put(c, r, new ItemStack(Items.BREAD, 4 + r.nextInt(6)));
				put(c, r, new ItemStack(Items.COOKED_CHICKEN, 2 + r.nextInt(5)));
				put(c, r, new ItemStack(Items.EMERALD, 1 + r.nextInt(4)));
			}
		}
	}

	/* ------------------------------------------------------------------ villages: none, one or two families */

	static void village(WorldData d, ServerLevel lv, LevelChunk chunk) {
		Map<Structure, StructureStart> starts = chunk.getAllStarts();
		if (starts.isEmpty()) return;
		long k = chunk.getPos().pack();
		if (d.villageSet.contains(k)) return;
		for (Map.Entry<Structure, StructureStart> e : starts.entrySet()) {
			if (!e.getValue().isValid() || !lv.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(e.getKey()).is(StructureTags.VILLAGE)) continue;
			d.villageSet.add(k);
			d.villages.add(k);
			d.touch();
			BoundingBox box = e.getValue().getBoundingBox();
			Random r = Qi.rng(d.seed, box.minX(), box.minZ(), 4401);
			double x = r.nextDouble();
			int n = x < 0.55 ? 0 : x < 0.88 ? 1 : 2;
			for (int i = 0; i < n; i++) {
				int fx = i == 0 ? box.maxX() + 16 : box.minX() - 16, fz = (box.minZ() + box.maxZ()) / 2 + r.nextInt(17) - 8;
				if (d.siteAt(fx, fz) != null || Estates.near(d, fx, fz, 24)) continue;   // 2.5.1.6: no village family at an estate's wall
				int y = lv.getChunkSource().getGenerator().getBaseHeight(fx, fz, Heightmap.Types.OCEAN_FLOOR_WG, lv, lv.getChunkSource().randomState());
				if (y <= lv.getSeaLevel()) continue;
				WorldData.Site f = family(d, "v" + Long.toHexString(k) + "_" + i, fx, y, fz, r.nextLong(), null);
				f.x0 = fx - 10 - Blueprint.MARGIN; f.x1 = fx + 10 + Blueprint.MARGIN; f.z0 = fz - 10 - Blueprint.MARGIN; f.z1 = fz + 11 + Blueprint.MARGIN;
				d.add(f);
				assign(f, plan(f), "family0");
				enqueue(lv, f);
			}
			return;
		}
	}

	static WorldData.Site family(WorldData d, String id, int x, int y, int z, long seed, String parent) {
		WorldData.Site f = new WorldData.Site();
		f.planV = PLAN_V;
		f.id = "family_" + id; f.kind = "family"; f.x = x; f.y = y; f.z = z; f.seed = seed; f.parent = parent;
		// 2.5.1.1: a world sited with named houses gives its procedural families only surnames no house holds
		// 2.5.1.7: a world of the family trees (seatsV 4, never a site's planV: D-G2) gives them a per-world tree
		f.roster = d.seatsV >= HouseSeats.TREES ? com.myriadthunder.core.NamelessTree.of(seed, com.myriadthunder.core.Families.reserved(), d.seatsV >= HouseSeats.AGES)
			: d.seatsV >= 1 ? Roster.family(seed, com.myriadthunder.core.Families.reserved()) : Roster.family(seed);
		f.family = f.roster.get(0).name.split(" ")[0];
		f.name = "The " + f.family + " family";
		f.grade = Math.max(0, f.roster.get(0).r - 1);
		f.grade = Math.min(3, f.grade);
		return f;
	}

	/** 2.5.1.1: a named house or branch at its seat in a town: a family site like any other, with its house's name, people and tier. */
	static WorldData.Site house(WorldData d, String id, int x, int y, int z, String seat, long seed, String parent) { return house(d, id, x, y, z, seat, seed, parent, false); }

	/** full: the household at the data's size (2.5.1.2, a town of plan generation 18). */
	static WorldData.Site house(WorldData d, String id, int x, int y, int z, String seat, long seed, String parent, boolean full) {
		return house(d, id, x, y, z, seat, seed, parent, full, d.seatsV >= HouseSeats.TREES);
	}

	/** trees: the household from the family trees (2.5.1.7, a world of seatsV 4; never a site's planV, D-G2); else Roster.house as before. */
	static WorldData.Site house(WorldData d, String id, int x, int y, int z, String seat, long seed, String parent, boolean full, boolean trees) {
		WorldData.Site f = new WorldData.Site();
		f.planV = PLAN_V;
		f.id = "family_" + id; f.kind = "family"; f.x = x; f.y = y; f.z = z; f.seed = seed; f.parent = parent;
		com.myriadthunder.core.Families.House h = com.myriadthunder.core.Families.houseOf(seat);
		f.house = h.id;
		f.branch = com.myriadthunder.core.Families.branch(seat) != null ? seat : null;
		f.tier = com.myriadthunder.core.Families.tier(seat);
		f.roster = trees ? com.myriadthunder.core.TreeRoster.house(seat, seed) : Roster.house(seat, seed, full);
		f.family = com.myriadthunder.core.Families.surname(h.id);
		f.name = com.myriadthunder.core.Families.seatName(seat);
		f.grade = Math.min(3, Math.max(0, f.roster.get(0).r - 1));
		return f;
	}

	/** Build whatever of this site lies in chunks that are already loaded; the rest follows as they load. */
	static void enqueue(ServerLevel lv, WorldData.Site s) {
		for (int cx = s.x0 >> 4; cx <= s.x1 >> 4; cx++) for (int cz = s.z0 >> 4; cz <= s.z1 >> 4; cz++)
			if (lv.getChunkSource().getChunkNow(cx, cz) != null) PENDING.add(ChunkPos.pack(cx, cz));
	}

	/* ------------------------------------------------------------------ siting the world */

	record Probe(int x, int y, int z, double score) {}

	/** How flat and dry the land is under a square of this half-width: lower is better. */
	static Probe probe(ServerLevel lv, int x, int z, int half) {
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		int[] hs = new int[16];
		int i = 0, wet = 0, sea = lv.getSeaLevel();
		for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) {
			int h = gen.getBaseHeight(x - half + a * (2 * half / 3), z - half + b * (2 * half / 3), Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
			if (h <= sea) wet++;
			hs[i++] = h;
		}
		Arrays.sort(hs);
		int y = Math.max(sea + 2, hs[9]);
		return new Probe(x, y, z, (hs[15] - hs[0]) + wet * 12 + Math.max(0, y - 110) * 2);
	}

	static Probe find(ServerLevel lv, WorldData d, Random r, int cx, int cz, double rmin, double rmax, int half, int clear, int tries) {
		return find(lv, d, r, cx, cz, rmin, rmax, half, clear, tries, false);
	}

	/** 2.4.22: whether a place is veinless land (desert or badlands), from the biome source; safe off the server thread (Fable, 51). */
	static boolean veinless(ServerLevel lv, int x, int z) {
		var b = lv.uncachedBiomeResolver().getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), net.minecraft.core.QuartPos.fromBlock(lv.getSeaLevel()), net.minecraft.core.QuartPos.fromBlock(z));
		return b.is(net.minecraft.world.level.biome.Biomes.DESERT) || b.is(net.minecraft.tags.BiomeTags.IS_BADLANDS);
	}

	static Probe find(ServerLevel lv, WorldData d, Random r, int cx, int cz, double rmin, double rmax, int half, int clear, int tries, boolean veined) {
		Probe best = null;
		for (int t = 0; t < tries; t++) {
			double a = r.nextDouble() * Math.PI * 2, rad = rmin + r.nextDouble() * (rmax - rmin);
			int x = cx + (int) (Math.cos(a) * rad), z = cz + (int) (Math.sin(a) * rad);
			boolean near = false;
			for (WorldData.Site s : d.sites) if (s.parent == null && Math.abs(s.x - x) < clear + (s.x1 - s.x0) / 2 && Math.abs(s.z - z) < clear + (s.z1 - s.z0) / 2) { near = true; break; }
			if (near) continue;
			if (SectCourts.barred(lv, x, z, half)) continue;   // 2.4.46
			if (saved(lv, x, z, half + Blueprint.MARGIN)) { passedOver++; continue; }
			if (veined && veinless(lv, x, z)) continue;
			Probe p = probe(lv, x, z, half);
			if (best == null || p.score < best.score) best = p;
			if (best.score <= 6) break;
		}
		return best;
	}

	static final boolean DEMO = System.getenv("MT_DEMO") != null;
	static boolean demoDone;

	/**
	 * MT_DEMO: site the toolkit's two showcases (see {@link BlueprintDemo}), one on land near spawn and one on the
	 * bed of the nearest deep sea. A development aid: it is never done in a world started without the flag.
	 */
	static void demo(MinecraftServer server, WorldData d) {
		ServerLevel lv = server.overworld();
		BlockPos spawn = lv.getRespawnData().pos();
		Random r = new Random(d.seed ^ 0xDE30L);
		if (d.site("demo") == null) {
			anywhere = true;   // the demonstration is a developer's: it stands near spawn whatever is saved there
			Probe p = find(lv, d, r, spawn.getX(), spawn.getZ(), 150, 450, BlueprintDemo.HALF, 140, 24);
			anywhere = false;
			if (p != null) demoSite(lv, d, "demo", 0, p.x, p.y, p.z, BlueprintDemo.HALF, r.nextLong());
		}
		if (d.site("demo_sea") == null) {
			ChunkGenerator gen = lv.getChunkSource().getGenerator();
			RandomState rs = lv.getChunkSource().randomState();
			int sea = lv.getSeaLevel();
			search:
			for (int rad = 200; rad <= 9000; rad += 200) for (int k = 0; k < 12; k++) {
				double a = k * Math.PI / 6 + rad * 0.37;
				int x = spawn.getX() + (int) (Math.cos(a) * rad), z = spawn.getZ() + (int) (Math.sin(a) * rad), top = Integer.MIN_VALUE;
				boolean deep = true;
				for (int i = -1; i <= 1 && deep; i++) for (int j = -1; j <= 1 && deep; j++) {
					int h = gen.getBaseHeight(x + i * 36, z + j * 36, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
					top = Math.max(top, h);
					deep = h <= sea - 27;
				}
				if (!deep || d.siteAt(x, z) != null) continue;
				demoSite(lv, d, "demo_sea", 1, x, top + 1, z, BlueprintDemo.SEA_HALF, r.nextLong());
				break search;
			}
		}
		if (d.site("demo_sect") == null) {
			// a sect on a plot, on land with some rise and fall to it (not the flattest to be found: it is there to show the plot following the land)
			int half = BlueprintSect.half(new BlueprintPlot.Spec());
			int[] best = null;
			double bs = Double.MAX_VALUE;
			for (int t = 0; t < 30; t++) {
				double a = r.nextDouble() * Math.PI * 2, rad = 900 + r.nextDouble() * 900;
				int x = spawn.getX() + (int) (Math.cos(a) * rad), z = spawn.getZ() + (int) (Math.sin(a) * rad);
				boolean near = false;
				for (WorldData.Site o : d.sites) if (o.parent == null && Math.abs(o.x - x) < half + 200 + (o.x1 - o.x0) / 2 && Math.abs(o.z - z) < half + 200 + (o.z1 - o.z0) / 2) { near = true; break; }
				if (near) continue;
				int[] g = BlueprintSect.glance(lv, x, z, half);   // {rise, wet samples, level}
				double score = Math.abs(g[0] - 24) + g[1] * 6;
				if (score < bs) { bs = score; best = new int[]{x, g[2], z}; }
			}
			if (best != null) {
				WorldData.Site s = new WorldData.Site();
				s.planV = PLAN_V;
				s.id = "demo_sect"; s.kind = "demo"; s.name = "The toolkit's showcase sect"; s.size = 2;
				s.x = best[0]; s.y = best[1]; s.z = best[2]; s.seed = r.nextLong();
				s.x0 = s.x - half - Blueprint.MARGIN; s.x1 = s.x + half + Blueprint.MARGIN; s.z0 = s.z - half - Blueprint.MARGIN; s.z1 = s.z + half + Blueprint.MARGIN;
				BlueprintSect.survey(lv, s);
				d.add(s);
				enqueue(lv, s);
			}
		}
		for (String id : new String[]{"demo", "demo_sea", "demo_sect"}) {
			WorldData.Site s = d.site(id);
			MyriadThunder.LOGGER.info("Myriad Thunder showcase {}: {}", id, s == null ? "no place found" : "at " + s.x + " " + s.y + " " + s.z);
		}
	}

	static void demoSite(ServerLevel lv, WorldData d, String id, int size, int x, int y, int z, int half, long seed) {
		WorldData.Site s = new WorldData.Site();
		s.planV = PLAN_V;
		s.id = id; s.kind = "demo"; s.name = "The toolkit's showcase"; s.size = size;
		s.x = x; s.y = y; s.z = z; s.seed = seed;
		s.x0 = x - half - Blueprint.MARGIN; s.x1 = x + half + Blueprint.MARGIN; s.z0 = z - half - Blueprint.MARGIN; s.z1 = z + half + Blueprint.MARGIN;
		d.add(s);
		enqueue(lv, s);
	}

	/** Every sect a world is to have: the ten of 2.0.0 and, once they are in the data, the nine that came after. */
	static final Data.Sect[] SECTS = sects();

	private static Data.Sect[] sects() {
		// Data.ALL_SECTS comes with 2.4: read by name so that this file builds and runs with or without it
		try { return (Data.Sect[]) Data.class.getField("ALL_SECTS").get(null); }
		catch (ReflectiveOperationException | ClassCastException e) { return Data.SECTS; }
	}

	/** Sects that keep the 2.0.0 square whatever the world (the brief: the legacy Tiger-Crane Dojo keeps its plan). */
	static final Set<String> SQUARE = Set.of("tigercrane");
	/** Sects with no home at all, only a great camp where they gather (the brief: the Wandering Wind Brotherhood). */
	static final Set<String> HOMELESS = Set.of("wind");
	/** A great camp is a camp of size 1, on a footprint this wide each way, for a plan that draws tents, a fire and horses over it. */
	public static final int GREAT_CAMP_HALF = 40;

	/* ------------------------------------------------------------------ land that is already there */

	/** For each region file looked at while siting: which of its 1,024 chunks are saved. Forgotten when the siting is done. */
	private static final Map<Long, long[]> SAVED = new HashMap<>();
	private static final long[] NOTHING = new long[16];
	/** How often a place was passed over because some of it was already saved (for the log and the tests). */
	static int passedOver;
	/** Posts on the edge of a built chunk that were joined again to the chunk built beside them (since the server started). */
	static int mended;
	/** Built chunks that were away when a chunk beside them was built, and which of their edges to look over when they come back: 1 west, 2 east, 4 north, 8 south. Not kept across a restart. */
	static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap MEND = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();

	private static int edge(int dx, int dz) { return dx < 0 ? 1 : dx > 0 ? 2 : dz < 0 ? 4 : 8; }

	/** A built chunk comes back whose neighbour was built while it was away: join its edge posts to what now stands beside them. */
	static void mendLoaded(WorldData d, ServerLevel lv, LevelChunk ch) {
		long k = ch.getPos().pack();
		int edges = MEND.get(k);
		if (edges == 0) return;
		for (WorldData.Site s : d.at(ch.getPos().x(), ch.getPos().z())) {
			if (s.parent != null || !s.isBuilt(k) || FAILED.contains(s.id)) continue;
			Blueprint b = planSoon(s);
			if (b == null) return;   // the plan is being drawn: the next time this chunk comes
			for (int e = 1; e <= 8; e <<= 1) if ((edges & e) != 0) mended += b.mend(lv, ch, e == 1 ? -1 : e == 2 ? 1 : 0, e == 4 ? -1 : e == 8 ? 1 : 0);
		}
		MEND.remove(k);
	}
	private static boolean anywhere;

	/**
	 * Has any chunk under a square of this half-width been saved in the world's files? Land that is saved has been
	 * seen, or lies close to land that has, and may carry what a player built: nothing is sited there, and no sect
	 * is moved there. Read from the head of each region file (a chunk has a place in it once it is saved), which
	 * costs one small read a region and nothing after. A new world has no such land.
	 */
	static boolean saved(ServerLevel lv, int x, int z, int half) {
		if (anywhere) return false;
		for (int cx = (x - half) >> 4; cx <= (x + half) >> 4; cx++)
			for (int cz = (z - half) >> 4; cz <= (z + half) >> 4; cz++) {
				long[] bits = SAVED.get(ChunkPos.pack(cx >> 5, cz >> 5));
				if (bits == null) SAVED.put(ChunkPos.pack(cx >> 5, cz >> 5), bits = region(lv, cx >> 5, cz >> 5));
				int i = (cx & 31) | (cz & 31) << 5;
				if ((bits[i >> 6] >>> (i & 63) & 1) != 0) return true;
			}
		return false;
	}

	private static long[] region(ServerLevel lv, int rx, int rz) {
		java.nio.file.Path f = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(lv.dimension(), lv.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)).resolve("region").resolve("r." + rx + "." + rz + ".mca");
		if (!java.nio.file.Files.isRegularFile(f)) return NOTHING;
		try (java.nio.channels.FileChannel c = java.nio.channels.FileChannel.open(f, java.nio.file.StandardOpenOption.READ)) {
			java.nio.ByteBuffer head = java.nio.ByteBuffer.allocate(4096);
			while (head.hasRemaining() && c.read(head, head.position()) > 0) { }
			if (head.hasRemaining()) return NOTHING;   // a file with no whole head holds no chunk
			head.flip();
			long[] bits = new long[16];
			for (int i = 0; i < 1024; i++) if (head.getInt() != 0) bits[i >> 6] |= 1L << (i & 63);
			return bits;
		} catch (java.io.IOException e) {
			// a file that cannot be read is taken as full: better to pass a place over than to build on what cannot be seen
			MyriadThunder.LOGGER.warn("Myriad Thunder could not read {}; no site is put on its land", f, e);
			long[] bits = new long[16];
			Arrays.fill(bits, -1L);
			return bits;
		}
	}

	/* ------------------------------------------------------------------ sects on plots */

	/** Sects sited for a plot that are not {@link #ready} yet, and the surveys under way for them. */
	static final List<WorldData.Site> RAISING = new ArrayList<>();
	static final Map<String, CompletableFuture<int[]>> SURVEYS = new HashMap<>();
	static boolean caughtUp;
	/**
	 * 2.5.1.5: the town a new character begins in (new worlds only: {@link StartTown#prioritise} sets it when the world is first
	 * sited). Plans are drawn one at a time, in the order they are first asked for, so until this town's plan is drawn no other
	 * place's plan is asked for: the town is ready in a few seconds, not after every sect. The hold ends when the plan is drawn,
	 * when it fails, or at FIRST_BY (game time) whatever happens, so it can never keep a world waiting. It changes the order the
	 * plans are drawn in and nothing else: each plan is a function of its own site.
	 */
	static WorldData.Site FIRST;
	static long FIRST_BY;
	/** How long, in ticks of game time, the start town may hold the other plans back. */
	static final int FIRST_HOLD = 20 * 90;
	/** MT_KEEP_OLD_SECTS: an old world's sects stay on their squares even where nobody has seen them (the 2.0.0 comparison needs this). */
	static final boolean KEEP_OLD = System.getenv("MT_KEEP_OLD_SECTS") != null;
	/** Room kept clear between a plot and its neighbours. */
	static final int PLOT_CLEAR = 200;

	static void square(WorldData.Site s, int half) {
		s.x0 = s.x - half - Blueprint.MARGIN; s.x1 = s.x + half + Blueprint.MARGIN; s.z0 = s.z - half - Blueprint.MARGIN; s.z1 = s.z + half + Blueprint.MARGIN;
	}

	/** Is a square of this half-width at this place clear of every other site, with room to spare? */
	static boolean clear(WorldData d, WorldData.Site but, int x, int z, int half, int room) {
		for (WorldData.Site o : d.sites) {
			if (o == but || o.parent != null) continue;
			if (Math.abs((o.x0 + o.x1) / 2 - x) < half + room + (o.x1 - o.x0) / 2 && Math.abs((o.z0 + o.z1) / 2 - z) < half + room + (o.z1 - o.z0) / 2) return false;
		}
		return true;
	}

	/**
	 * Land for a plot: dry, neither a plain nor a cliff, not on a mountain top. A handful of places are looked at
	 * with 16 heights each and the best two with 49, which keeps the siting of nineteen sects to a few seconds.
	 * Returns {x, level, z}, or null if every place tried was taken.
	 */
	/**
	 * 2.4.25: the land a sect's element asks for (Daniel, 2026-11-19; new worlds only, †): wind and lightning on mountains,
	 * ice high and cold, earth in a crater or a valley ringed by mountains, water beside a lake, wood in a valley. Fire takes
	 * any land (a volcano may stand in its grounds, see Landforms).
	 */
	enum Lie { ANY, HIGH, BOWL, LAKE, VALLEY }

	static Lie lie(Data.Sect S) {
		switch (S.id()) {
			case "verdant": return Lie.LAKE;                           // a spring sect beside its water (†)
			case "tigercrane", "bagua", "taijisword": return Lie.ANY;
			default: break;
		}
		if (S.el() == null) return Lie.ANY;
		return switch (S.el()) {
			case WIND, LIGHTNING, ICE -> Lie.HIGH;
			case EARTH -> Lie.BOWL;
			case WATER -> Lie.LAKE;
			case WOOD -> Lie.VALLEY;
			default -> Lie.ANY;
		};
	}

	/** How far land falls short of what the element asks, from the plot's glance g and a ring of eight heights round it: lower is better. */
	static double lieScore(ServerLevel lv, Lie lie, int x, int z, int half, int[] g, int of) {
		if (lie == Lie.ANY) return 0;
		if (lie == Lie.HIGH) return Math.max(0, 115 - g[2]) * 0.4 - Math.max(0, g[2] - 105) * 2;   // the plain plot score's mountain-top penalty is lifted
		var gen = lv.getChunkSource().getGenerator(); var rs = lv.getChunkSource().randomState();
		int[] ring = new int[8];
		int wet = 0, out = lie == Lie.LAKE ? half / 2 + 8 : half + 24;  // a lake sect looks closer in: its water may lie inside the outer wall's ring
		for (int k = 0; k < 8; k++) {
			double a = Math.PI / 4 * k;
			int rx = x + (int) (Math.cos(a) * out), rz = z + (int) (Math.sin(a) * out);
			int floor = gen.getBaseHeight(rx, rz, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
			ring[k] = floor;
			if (lie == Lie.LAKE && gen.getBaseHeight(rx, rz, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, lv, rs) - floor >= 2) wet++;
		}
		Arrays.sort(ring);
		int rim = ring[4] - g[2];                                       // how far the land round it stands over the plot
		return switch (lie) {
			case BOWL -> Math.max(0, 24 - rim) * 0.5;
			case VALLEY -> Math.max(0, 12 - rim) * 0.5;
			case LAKE -> Math.max(0, 2 - wet) * 8 + Math.max(0, wet - 5) * 4 - g[1] * 30.0 / of;   // water on two to five sides, not an island; its own wet ground costs half
			default -> 0;
		};
	}

	static int[] findPlot(ServerLevel lv, WorldData d, Random r, int cx, int cz, double rmin, double rmax, int half) { return findPlot(lv, d, r, cx, cz, rmin, rmax, half, Lie.ANY); }

	static int[] findPlot(ServerLevel lv, WorldData d, Random r, int cx, int cz, double rmin, double rmax, int half, Lie lie) {
		// a sect whose element asks for a kind of land looks at more places (such land is a fifth of the world or less)
		int many = lie == Lie.ANY ? 14 : 40, tries = lie == Lie.ANY ? 40 : 110;
		int[][] cand = new int[many][];
		double[] score = new double[many];
		int n = 0;
		for (int t = 0; t < tries && n < cand.length; t++) {
			// after many places taken the ring is widened, so that a crowded world still finds room
			double a = r.nextDouble() * Math.PI * 2, rad = rmin + r.nextDouble() * (rmax - rmin) * (t < tries * 7 / 10 ? 1 : 1.5);
			int x = cx + (int) (Math.cos(a) * rad), z = cz + (int) (Math.sin(a) * rad);
			if (!clear(d, null, x, z, half, PLOT_CLEAR)) continue;
			if (SectCourts.barred(lv, x, z, half)) continue;   // 2.4.46: not in a sect's lands nor on a wild volcano
			if (saved(lv, x, z, half + Blueprint.MARGIN)) { passedOver++; continue; }
			if (veinless(lv, x, z)) continue;                              // 2.4.22: a sect stands on a vein, never in desert or badlands
			int[] g0 = BlueprintSect.glance(lv, x, z, half, 4);
			score[n] = plotScore(g0, 16) + lieScore(lv, lie, x, z, half, g0, 16);
			cand[n++] = new int[]{x, 0, z};
			if (score[n - 1] <= 2) break;
		}
		if (SectAudit.ON && lie != Lie.ANY) MyriadThunder.LOGGER.info("[audit] siting looked at {} places for {} land", n, lie);
		if (n == 0) return null;
		int[] best = null;
		double bs = Double.MAX_VALUE;
		for (int k = 0; k < 2; k++) {
			int i = -1;
			for (int j = 0; j < n; j++) if (cand[j] != null && (i < 0 || score[j] < score[i])) i = j;
			if (i < 0) break;
			int[] g = BlueprintSect.glance(lv, cand[i][0], cand[i][2], half, 7);
			double sc = plotScore(g, 49) + lieScore(lv, lie, cand[i][0], cand[i][2], half, g, 49);
			if (sc < bs) { bs = sc; best = new int[]{cand[i][0], g[2], cand[i][2]}; }
			cand[i] = null;
			if (sc <= 4) break;
		}
		return best;
	}

	/** How well land suits a plot, from a glance {rise, wet, level} of so many heights: lower is better. */
	static double plotScore(int[] g, int of) {
		return Math.max(0, g[0] - 30) + Math.max(0, 6 - g[0]) * 0.5 + g[1] * 60.0 / of + Math.max(0, g[2] - 105) * 2;
	}

	/** Site one sect on a plot. Its land is surveyed and its people housed a little later, off the server thread (see {@link #raise}). */
	static WorldData.Site siteSect(ServerLevel lv, WorldData d, Data.Sect S, int sx, int sz) {
		// a sect's place depends on the world and the sect alone, so a sect added to an old world lands where a new world of that seed would look first
		Random r = new Random(d.seed ^ 0x517E5L ^ S.id().hashCode() * 0x9E3779B97F4A7C15L);
		double lo, hi;
		if (S.hidden()) { lo = 10500; hi = 23500; }
		else if (S.id().equals("thunder")) { lo = 900; hi = 1600; }
		else if (S.id().equals("ironmountain")) { lo = 1600; hi = 4000; }
		else { lo = 2500; hi = 9000; }
		// 2.4.47: in a world with every sect's lands, each sect (the homeless one's great camp too) stands at their heart
		com.myriadthunder.core.SectLand.Land land = SectCourts.landOf(lv, S.id());
		if (HOMELESS.contains(S.id())) return land != null ? greatCampAt(lv, d, S, r, land) : greatCamp(lv, d, S, r, sx, sz, lo, hi);
		WorldData.Site s = new WorldData.Site();
		s.planV = PLAN_V;
		s.id = "sect_" + S.id(); s.kind = "sect"; s.sect = S.id(); s.name = S.name();
		s.seed = r.nextLong();
		s.grade = S.hidden() ? 4 : 3;
		s.body = S.body();
		s.phase = S.body() || S.el() == null ? null : S.el().phase.name();
		if (SQUARE.contains(S.id())) {
			// the 2.0.0 sect: a flat square, drawn and peopled at once (2.4.47: at the heart of its lands, where it has them)
			Probe p = land != null ? atHeart(land) : find(lv, d, r, sx, sz, lo, hi, 90, 400, 24, true);
			if (p == null) { MyriadThunder.LOGGER.warn("No place found for {}; it will be looked for again when the world is next started", s.name); return null; }
			s.x = p.x; s.y = p.y; s.z = p.z;
			if (land != null) { s.lands = SectCourts.seed(lv); s.landsV = SectCourts.version(lv); MyriadThunder.LOGGER.info("Sited {} at the heart of its lands ({}, {})", s.name, s.x, s.z); }
			s.x0 = p.x + SectPlan.FX0 - Blueprint.MARGIN; s.x1 = p.x + SectPlan.FX1 + Blueprint.MARGIN;
			s.z0 = p.z - SectPlan.HEART_Z + SectPlan.FZ0 - Blueprint.MARGIN; s.z1 = p.z - SectPlan.HEART_Z + SectPlan.FZ1 + Blueprint.MARGIN;
			s.roster = Roster.sect(S, s.seed);
			s.roster.get(0).since = -r.nextInt(80);
			d.add(s);
			assign(s, plan(s), null);
			return s;
		}
		// 2.4.46: a fire or water sect in a world with the sect lands stands at the heart of its own (2.4.47: every sect)
		if (land != null) {
			s.lands = SectCourts.seed(lv); s.landsV = SectCourts.version(lv);
			s.x = (int) Math.round(land.x()); s.z = (int) Math.round(land.z());
			s.y = level(land, s.x, s.z);
			square(s, BlueprintSect.half(BlueprintSect.spec(s)));
			s.roster = Roster.sect(S, s.seed);
			s.roster.get(0).since = -r.nextInt(80);
			d.add(s);
			RAISING.add(s);
			MyriadThunder.LOGGER.info("Sited {} at the heart of its lands ({}, {})", s.name, s.x, s.z);
			return s;
		}
		int half = BlueprintSect.half(BlueprintSect.spec(s));
		int[] at = findPlot(lv, d, r, sx, sz, lo, hi, half, Landforms.newLand(lv.getChunkSource().getGenerator()) ? lie(S) : Lie.ANY);
		if (at == null) { MyriadThunder.LOGGER.warn("No place found for {}; it will be looked for again when the world is next started", s.name); return null; }
		s.x = at[0]; s.y = at[1]; s.z = at[2];
		if (SectAudit.ON) { Lie lie = Landforms.newLand(lv.getChunkSource().getGenerator()) ? lie(S) : Lie.ANY; int[] g = BlueprintSect.glance(lv, at[0], at[2], half, 7); MyriadThunder.LOGGER.info("[audit] siting {}: {} land, level {}, rise {}, shortfall {}", s.id, lie, g[2], g[0], String.format(java.util.Locale.ROOT, "%.1f", lieScore(lv, lie, at[0], at[2], half, g, 49))); }
		square(s, half);
		s.roster = Roster.sect(S, s.seed);
		s.roster.get(0).since = -r.nextInt(80);
		d.add(s);
		RAISING.add(s);
		return s;
	}

	/** 2.4.47: the heart of a sect's lands, as a place found (the lands' own height there). */
	static Probe atHeart(com.myriadthunder.core.SectLand.Land land) {
		int x = (int) Math.round(land.x()), z = (int) Math.round(land.z());
		return new Probe(x, level(land, x, z), z, 0);
	}

	/** 2.4.47 (Fable 77 C): a site's level at the heart of its lands, the median of the land's heights over 300 by 300 round it, not one point of a swelling plain. */
	static int level(com.myriadthunder.core.SectLand.Land land, int x, int z) {
		double[] hs = new double[121];
		int k = 0;
		for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) hs[k++] = com.myriadthunder.core.SectLand.at(List.of(land), x + i * 30, z + j * 30)[0];
		java.util.Arrays.sort(hs);
		return (int) Math.round(hs[60]);
	}

	/** 2.4.47: the great camp of a homeless sect at the heart of its lands. */
	static WorldData.Site greatCampAt(ServerLevel lv, WorldData d, Data.Sect S, Random r, com.myriadthunder.core.SectLand.Land land) {
		Probe p = atHeart(land);
		int n = 0;
		for (WorldData.Site o : d.sites) if (o.kind.equals("camp")) n++;
		WorldData.Site s = new WorldData.Site();
		s.planV = PLAN_V;
		s.id = "camp_" + n; s.kind = "camp"; s.sect = S.id(); s.name = "The great camp of the " + S.name(); s.size = 1;
		s.x = p.x; s.y = p.y; s.z = p.z; s.seed = r.nextLong();
		square(s, GREAT_CAMP_HALF);
		s.roster = Roster.camp(S, s.seed);
		d.add(s);
		assign(s, plan(s), "camp");
		MyriadThunder.LOGGER.info("Sited the great camp of {} at the heart of its lands ({}, {})", S.name(), s.x, s.z);
		return s;
	}

	/** The home of a sect: its sect site, or for a sect without one its great camp. Null if the world has neither yet. */
	public static WorldData.Site homeOf(WorldData d, String sect) {
		if (!HOMELESS.contains(sect)) return d.sectSite(sect);
		for (WorldData.Site o : d.sites) if (o.kind.equals("camp") && o.size == 1 && sect.equals(o.sect)) return o;
		return null;
	}

	/** A sect with no home gathers at one great camp on open, level land: a camp like any other to the rest of the mod, of size 1 and with more room. */
	static WorldData.Site greatCamp(ServerLevel lv, WorldData d, Data.Sect S, Random r, int sx, int sz, double lo, double hi) {
		Probe p = find(lv, d, r, sx, sz, lo, hi, GREAT_CAMP_HALF, 300, 24);
		if (p == null) { MyriadThunder.LOGGER.warn("No place found for the great camp of {}; it will be looked for again when the world is next started", S.name()); return null; }
		int n = 0;
		for (WorldData.Site o : d.sites) if (o.kind.equals("camp")) n++;
		WorldData.Site s = new WorldData.Site();
		s.planV = PLAN_V;
		s.id = "camp_" + n; s.kind = "camp"; s.sect = S.id(); s.name = "The great camp of the " + S.name(); s.size = 1;
		s.x = p.x; s.y = p.y; s.z = p.z; s.seed = r.nextLong();
		square(s, GREAT_CAMP_HALF);
		s.roster = Roster.camp(S, s.seed);
		d.add(s);
		assign(s, plan(s), "camp");
		return s;
	}

	/**
	 * The Peak of Gathered Heavens (plan generation 8, 2.4.16): one per world, a lone mountain with the grand
	 * tournament's ring on its top, sited from the seed far from every sect, town and camp. Not looked for when the world
	 * already has one; if no place is found it is looked for again when the world is next started.
	 */
	static WorldData.Site peak(ServerLevel lv, WorldData d, Random r, int sx, int sz) {
		WorldData.Site old = d.site("peak");
		if (old != null) return old;
		Probe p = find(lv, d, r, sx, sz, 1800, 9000, PeakPlan.HALF, 400, 40);
		if (p == null) { MyriadThunder.LOGGER.warn("No place found for the Peak of Gathered Heavens; it will be looked for again when the world is next started"); return null; }
		WorldData.Site s = new WorldData.Site();
		s.planV = PLAN_V;
		s.id = "peak"; s.kind = "peak"; s.name = PeakPlan.NAME; s.size = 0;
		s.x = p.x; s.y = p.y; s.z = p.z; s.seed = r.nextLong();
		square(s, PeakPlan.HALF);
		s.roster = Roster.peak(s.seed);
		d.add(s);
		assign(s, plan(s), null);
		d.touch();
		return s;
	}

	/** A sect's camps in the wild: three for an open sect, two for a hidden one. The very first camp of a world stands near spawn. */
	static void camps(ServerLevel lv, WorldData d, Data.Sect S, Random r, int sx, int sz) {
		int n = 0;
		for (WorldData.Site o : d.sites) if (o.kind.equals("camp")) n++;
		for (int i = 0; i < (S.hidden() ? 2 : 3); i++) {
			boolean first = n == 0;
			int ax = first ? sx : sx + r.nextInt(16000) - 8000, az = first ? sz : sz + r.nextInt(16000) - 8000;
			Probe p = find(lv, d, r, ax, az, first ? 250 : 0, first ? 500 : 1500, 14, 200, 8);
			if (p == null) continue;
			WorldData.Site s = new WorldData.Site();
			s.planV = PLAN_V;
			s.id = "camp_" + n++; s.kind = "camp"; s.sect = S.id(); s.name = "A camp of the " + S.name();
			s.x = p.x; s.y = p.y; s.z = p.z; s.seed = r.nextLong();
			s.x0 = p.x - 14 - Blueprint.MARGIN; s.x1 = p.x + 14 + Blueprint.MARGIN; s.z0 = p.z - 14 - Blueprint.MARGIN; s.z1 = p.z + 14 + Blueprint.MARGIN;
			s.roster = Roster.camp(S, s.seed);
			d.add(s);
			assign(s, plan(s), "camp");
		}
	}

	/**
	 * Once when a world starts: bring a world sited by an older version up to this one, and pick up where a
	 * raising left off. Nothing that stands is touched. A sect the world does not have yet is sited on a plot
	 * with its camps; a 2.0.0 sect of which no chunk has ever been built, so that nobody has seen it, is moved to a
	 * plot at the same heart if there is room for one there.
	 */
	static void catchUp(MinecraftServer server, WorldData d) {
		ServerLevel lv = server.overworld();
		BlockPos spawn = lv.getRespawnData().pos();
		int moved = 0, stayed = 0;
		for (WorldData.Site s : d.sites) {
			if (!s.kind.equals("sect") || s.planV >= 2 || SQUARE.contains(s.sect) || KEEP_OLD || !s.built.isEmpty() || !s.begun.isEmpty() || s.leaderPlayer != null) continue;
			int half = BlueprintSect.half(BlueprintSect.spec(s));
			if (!clear(d, s, s.x, s.z, half, 64)) continue;
			// a plot is wider than the square it replaces: it is not laid over land that is already saved
			if (saved(lv, s.x, s.z, half + Blueprint.MARGIN)) { stayed++; continue; }
			if (Residence.claimed(d, s)) { stayed++; continue; } // a player holds a bed there (2.4.10)
			forget(s);
			s.planV = PLAN_V;
			s.relief = null; s.reliefN = 0;
			s.homes = false;
			square(s, half);
			moved++;
		}
		if (moved > 0) { d.moved(); MyriadThunder.LOGGER.info("Myriad Thunder moved {} sects nobody has seen yet onto plots", moved); }
		if (stayed > 0) MyriadThunder.LOGGER.info("Myriad Thunder left {} sects on their squares: land a plot would cover is already saved", stayed);
		for (Data.Sect S : SECTS) {
			if (homeOf(d, S.id()) != null) continue;
			WorldData.Site home = siteSect(lv, d, S, spawn.getX(), spawn.getZ());
			if (home == null) continue;
			enqueue(lv, home);
			camps(lv, d, S, new Random(d.seed ^ 0xCA3175L ^ S.id().hashCode() * 0x9E3779B97F4A7C15L), spawn.getX(), spawn.getZ());
			for (WorldData.Site o : d.sites) if (o.kind.equals("camp") && S.id().equals(o.sect)) enqueue(lv, o);
		}
		// 2.4.16: a world sited before the Peak of Gathered Heavens is given one, once (land already saved is passed over)
		if (d.site("peak") == null) {
			WorldData.Site pk = peak(lv, d, new Random(d.seed ^ 0x9EA4L), spawn.getX(), spawn.getZ());
			if (pk != null) { enqueue(lv, pk); MyriadThunder.LOGGER.info("Myriad Thunder sited the Peak of Gathered Heavens in a world that had none"); }
		}
		// 2.4.34: hermitages and inheritance graves, once, on land nobody has saved
		if (!d.roadside) Hermitage.site(lv, d);
		for (WorldData.Site s : d.sites) if (!ready(s) && !RAISING.contains(s)) RAISING.add(s);
		// the nearest to a player, or to spawn, first
		RAISING.sort(java.util.Comparator.comparingDouble(s -> {
			double best = s.dist(spawn.getX(), spawn.getZ());
			for (net.minecraft.server.level.ServerPlayer p : lv.players()) best = Math.min(best, s.dist(p.getX(), p.getZ()));
			return best;
		}));
		SAVED.clear();
	}

	/**
	 * Carry the sects that are not ready one step on: a survey handed to another thread, its heights taken in, the
	 * plan drawn on another thread, and then, here on the server thread, the people given their homes and the
	 * chunks that are already loaded set to be built. Costs nothing while there is nothing to raise.
	 */
	static void raise(MinecraftServer server, WorldData d) {
		ServerLevel lv = server.overworld();
		// 2.5.1.5: the start town's land is surveyed before any other's (the survey thread takes them in the order they are asked
		// for, and the sites are asked for nearest first, which is the start town only by luck)
		if (FIRST != null && !FIRST.homes && FIRST.relief == null && !SURVEYS.containsKey(FIRST.id) && !FAILED.contains(FIRST.id) && RAISING.contains(FIRST))
			SURVEYS.put(FIRST.id, TownWards.surveySoon(lv, FIRST));
		for (java.util.Iterator<WorldData.Site> it = RAISING.iterator(); it.hasNext(); ) {
			WorldData.Site s = it.next();
			if (FAILED.contains(s.id)) { it.remove(); continue; }
			if (s.relief == null) {
				CompletableFuture<int[]> f = SURVEYS.get(s.id);
				if (f == null) { SURVEYS.put(s.id, TownWards.is(s) ? TownWards.surveySoon(lv, s) : BlueprintSect.surveySoon(lv, s)); continue; }
				if (!f.isDone()) continue;
				SURVEYS.remove(s.id);
				try { if (TownWards.is(s)) TownWards.surveyed(s, f.join()); else BlueprintSect.surveyed(s, f.join()); d.touch(); }
				catch (Exception e) {
					fail(s, "the survey failed: " + e);
					MyriadThunder.LOGGER.error("Could not survey the land of {}; it is left unbuilt for a minute, then tried again", s.id, e);
				}
				continue;
			}
			if (!s.homes) {
				// 2.5.1.5: the start town's plan is the first one asked for (see FIRST); the others wait for it
				if (FIRST != null && s != FIRST && !FIRST.homes && !FAILED.contains(FIRST.id) && lv.getGameTime() < FIRST_BY) continue;
				Blueprint b = planSoon(s);
				if (b == null) continue;
				for (Roster.Member m : s.roster) m.hasPost = false;
				s.zones.clear();
				if (TownWards.is(s)) townRaised(d, s, b);
				else assign(s, b, null);
				d.touch();
				enqueue(lv, s);
			}
			it.remove();
		}
	}

	/** Make a sect on a plot ready here and now (the benchmark and the tests: seconds on the calling thread). */
	static void raiseNow(MinecraftServer server, WorldData d, WorldData.Site s) {
		if (ready(s)) return;
		ServerLevel lv = server.overworld();
		if (s.relief == null) { SURVEYS.remove(s.id); if (TownWards.is(s)) TownWards.survey(lv, s); else BlueprintSect.survey(lv, s); }
		if (!s.homes) {
			for (Roster.Member m : s.roster) m.hasPost = false;
			s.zones.clear();
			if (TownWards.is(s)) townRaised(d, s, plan(s));
			else assign(s, plan(s), null);
			enqueue(lv, s);
		}
		RAISING.remove(s);
		d.touch();
	}

	static final String[] TOWNS = {"Qinghe", "Yunlai", "Baishui", "Luofeng", "Anping", "Tongshan", "Linjiang", "Heyang", "Songlin", "Jinsha", "Wutong", "Changle", "Pingyao", "Fuling", "Danyang", "Xishui"};

	static void place(MinecraftServer server, WorldData d) {
		ServerLevel lv = server.overworld();
		BlockPos spawn = lv.getRespawnData().pos();
		int sx = spawn.getX(), sz = spawn.getZ();
		Random r = new Random(d.seed ^ 0x517E5L);
		// sects: the open ones within 10,000 blocks, the hidden ones out to 24,000, each on a plot of its own
		for (Data.Sect S : SECTS) siteSect(lv, d, S, sx, sz);
		Hamlets.site(lv, d);   // 2.4.48: the villages on the sects' outskirts (worlds with every sect's lands; their own random)
		// the capital, cities and towns
		int towns = 0;
		boolean wards = PLAN_V >= TownWards.GEN;   // 2.4.53: towns at the layout sheet's size, on their surveyed land
		for (int i = 0; i < 13; i++) {
			boolean capital = i == 0;
			int size = i == 0 ? 3 : i <= 3 ? 2 : wards && i >= 5 && (i & 1) == 1 ? 0 : 1;
			double lo = capital ? 2200 : i == 4 ? 450 : i <= 8 ? 1200 : 10500, hi = capital ? 5500 : i == 4 ? 800 : i <= 8 ? 9500 : 22000;
			WorldData.Site s = new WorldData.Site();
			s.planV = PLAN_V;
			s.kind = capital ? "capital" : "city"; s.size = size;
			int H = wards ? TownWards.probe(TownWards.kind(s))[2] : TownPlan.half(s);
			Probe p = find(lv, d, r, sx, sz, lo, hi, H, 300, wards && capital ? 48 : 24);
			if (p == null && wards) p = find(lv, d, r, sx, sz, lo, hi * 1.6, H, 200, 48);
			if (p == null) continue;
			String nm = TOWNS[towns++ % TOWNS.length];
			s.id = "town_" + i; s.name = capital ? "Tianjing, the imperial capital" : nm + (size >= 2 ? " City" : " Town");
			s.x = p.x; s.y = p.y; s.z = p.z; s.seed = r.nextLong();
			s.x0 = p.x - H - Blueprint.MARGIN; s.x1 = p.x + H + Blueprint.MARGIN; s.z0 = p.z - H - Blueprint.MARGIN; s.z1 = p.z + H + Blueprint.MARGIN;
			s.families = capital ? 6 + r.nextInt(4) : size >= 2 ? 3 + r.nextInt(7) : 1 + r.nextInt(3);
			if (wards) {
				// the land is surveyed and the plan drawn off the server thread; the people and families come with the plan
				int[] c = TownWards.probe(TownWards.kind(s));
				s.x = p.x - c[0]; s.z = p.z - c[1];
				TownWards.box(s);
				d.add(s);
				RAISING.add(s);
				continue;
			}
			d.add(s);
			Blueprint b = plan(s);
			townsfolk(s, b, r);
			assign(s, b, null);
			for (int k = 0; k < s.families; k++) {
				WorldData.Zone zn = null;
				for (WorldData.Zone q : b.zones) if (q.name.equals("family" + k)) zn = q;
				if (zn == null) break;
				WorldData.Site f = family(d, s.id + "_" + k, zn.cx(), s.y, zn.cz(), r.nextLong(), s.id);
				f.x0 = zn.x0; f.x1 = zn.x1; f.z0 = zn.z0; f.z1 = zn.z1;
				d.add(f);
				assign(f, b, "family" + k);
			}
		}
		// camps in the wild: three for an open sect, two for a hidden one
		for (Data.Sect S : SECTS) camps(lv, d, S, r, sx, sz);
		peak(lv, d, r, sx, sz);   // 2.4.16: the Peak of Gathered Heavens, drawn last so that no earlier siting changes
		Hermitage.site(lv, d);    // 2.4.34: hermitages and graves, after everything else (its own random)
		HouseSeats.site(lv, d);   // 2.5.1.1: the sects' market towns and the named houses' town seats, last of all (their own random)
		Estates.site(lv, d);      // 2.5.1.6: the great and major houses' estates beside their towns (new worlds only; their own randoms)
		StartTown.prioritise(server, d);   // 2.5.1.5: the town a new character begins in has its plan drawn before any other is asked for (the order changes no result)
		d.placed = true;
		d.touch();
		SAVED.clear();
		for (WorldData.Site s : d.sites) if (s.parent == null) enqueue(lv, s);
	}

	/** 2.4.53: a town of the layout sheet once its plan is drawn: its people, their homes and posts, and its families' homes as places of their own. */
	static void townRaised(WorldData d, WorldData.Site s, Blueprint b) {
		Random r = new Random(s.seed ^ 0x7055F01CL);
		if (s.roster.isEmpty()) {
			townsfolk(s, b, r);
			if (s.planV >= TownWards.CHARTER && "capital".equals(s.kind)) com.myriadthunder.core.TreeRoster.crown(s);   // 2.5.1.7: the Emperor is xuan:9 (once; no draws, D-X3)
		}
		assign(s, b, null);
		if (s.planV >= TownWards.HOUSES) {
			// 2.5.1.1: every zone draws its seed whether or not it is filled, so one missing zone moves no other family; a
			// named seat gets its house's people, the rest a procedural family
			for (int k = 0; k < s.families; k++) {
				long seed = r.nextLong();
				String id = s.id + "_" + k;
				if (d.site("family_" + id) != null) continue;
				WorldData.Zone zn = null;
				for (WorldData.Zone q : b.zones) if (q.name.equals("family" + k)) zn = q;
				if (zn == null) { MyriadThunder.LOGGER.warn("{} has no family zone {} of {}", s.name, k, s.families); continue; }
				String seat = s.seats != null && k < s.seats.size() ? s.seats.get(k) : "";
				WorldData.Site f = seat.isEmpty() || com.myriadthunder.core.Families.houseOf(seat) == null
					? family(d, id, zn.cx(), zn.y0, zn.cz(), seed, s.id) : house(d, id, zn.cx(), zn.y0, zn.cz(), seat, seed, s.id, s.planV >= TownWards.FULL);
				f.x0 = zn.x0; f.x1 = zn.x1; f.z0 = zn.z0; f.z1 = zn.z1;
				d.add(f);
				assign(f, b, "family" + k);
			}
			// 2.5.1.7: the Charter Courts and House Xuan's wing, child sites of a generation 21 capital (each skips a site that exists)
			if (s.planV >= TownWards.CHARTER && "capital".equals(s.kind)) { CharterCourts.raise(d, s, b); PalaceWing.raise(d, s, b); }
			return;
		}
		for (int k = 0; k < s.families; k++) {
			if (d.site(s.id + "_" + k) != null) continue;
			WorldData.Zone zn = null;
			for (WorldData.Zone q : b.zones) if (q.name.equals("family" + k)) zn = q;
			if (zn == null) break;
			WorldData.Site f = family(d, s.id + "_" + k, zn.cx(), zn.y0, zn.cz(), r.nextLong(), s.id);
			f.x0 = zn.x0; f.x1 = zn.x1; f.z0 = zn.z0; f.z1 = zn.z1;
			d.add(f);
			assign(f, b, "family" + k);
		}
	}

	/** A town's own people: gate guards, stallholders, innkeepers, and in the capital the emperor and his guard. */
	static void townsfolk(WorldData.Site s, Blueprint b, Random r) {
		String[] roles = {"guard", "merchant", "innkeeper", "palaceguard", "captain", "emperor", "tourney_judge"};
		for (String role : roles) {
			List<int[]> at = b.posts.get(role);
			if (at == null) continue;
			for (int i = 0; i < at.size(); i++) {
				Roster.Member m = new Roster.Member();
				m.id = s.roster.size();
				m.female = !role.contains("guard") && !role.equals("captain") && !role.equals("emperor") && r.nextInt(100) < 45;
				m.name = Roster.name(r, m.female);
				m.role = role;
				// the palace guard: Qi Refining and Foundation, under a Core Formation captain
				m.r = switch (role) { case "captain" -> 3; case "palaceguard" -> 1 + (r.nextInt(3) == 0 ? 1 : 0); case "guard" -> r.nextInt(2); default -> 0; };
				m.j = r.nextInt(Data.REALMS[m.r].n());
				m.ms = switch (role) { case "captain" -> 12; case "palaceguard" -> 6 + r.nextInt(4); case "guard" -> 3 + r.nextInt(4); default -> 0; };
				s.roster.add(m);
			}
		}
	}

	/** Outer bunks no one of the roster is given, for players' residence tokens. */
	static final int KEEP_BUNKS = 8;

	/** Give everyone in a site a home, and those who keep a post their post. only: use this one list of places for all. */
	static void assign(WorldData.Site s, Blueprint b, String only) {
		Map<String, Integer> used = new java.util.HashMap<>();
		int[] byRank = new int[8];
		for (Roster.Member m : s.roster) {
			String key;
			if (only != null) key = only;
			else if (s.kind.equals("sect")) key = switch (m.rank) {
				case Data.RANK_LEADER -> "leaderhome"; case Data.RANK_ANCESTOR -> "ancestor"; case Data.RANK_GRAND -> "grand"; case Data.RANK_ELDER -> "elder";
				case Data.RANK_CORE -> "core"; case Data.RANK_INNER -> "inner"; default -> "outer";
			};
			else key = m.role;
			List<int[]> at = b.posts.get(key);
			if (at == null || at.isEmpty()) { m.hx = s.x; m.hy = s.y; m.hz = s.z; continue; }
			int i = used.merge(key, 1, Integer::sum) - 1;
			if (i >= at.size() && key.equals("grand")) { at = b.posts.get("ancestor"); i = at.size() - 1; }
			// 2.4.10: the last outer bunks are kept for players (Residence), so the roster shares the rest
			if (key.equals("outer") && only == null && s.kind.equals("sect") && at.size() > 2 * KEEP_BUNKS) at = at.subList(0, at.size() - KEEP_BUNKS);
			int[] p = at.get(i % at.size());
			m.hx = p[0] + (i >= at.size() ? 1 : 0); m.hy = p[1]; m.hz = p[2];
			if (!s.kind.equals("sect") || only != null) continue;
			int k = byRank[m.rank]++;
			String post = switch (m.rank) {
				case Data.RANK_LEADER -> "leader";
				case Data.RANK_GRAND -> k == 0 ? "vault" : k == 1 ? "hall" : null;
				case Data.RANK_ELDER -> k == 0 ? "library" : k == 1 ? "alchemy" : k == 2 ? "forge" : k == 3 ? "arena" : k == 4 ? "trial" : k == 5 ? "beastkeeper" : null;
				case Data.RANK_INNER -> k == 0 ? "examiner" : k == 1 ? "mission" : k == 2 ? "shrine" : k == 3 ? "herbs" : k == 4 ? "trial" : k == 5 ? "beastkeeper" : k == 6 ? "field" : null;
				case Data.RANK_OUTER -> k < 4 ? "gate" : null;
				default -> null;
			};
			if (post == null) continue;
			List<int[]> pl = b.posts.get(post);
			if (pl == null) continue;
			int pi = post.equals("gate") ? k : 0;
			if ((post.equals("trial") || post.equals("beastkeeper")) && m.rank == Data.RANK_INNER && byRank[Data.RANK_ELDER] > (post.equals("trial") ? 4 : 5)) continue;
			int[] q = pl.get(Math.min(pi, pl.size() - 1));
			m.px = q[0]; m.py = q[1]; m.pz = q[2]; m.hasPost = true;
			if (m.role == null || m.role.isEmpty() || m.rank != Data.RANK_LEADER) m.role = post;
		}
		if (only == null) {
			if (s.zones.isEmpty()) s.zones.addAll(b.zones);
		} else if (s.kind.equals("family") || s.kind.equals("camp")) {
			for (WorldData.Zone zn : b.zones) if (zn.name.equals(only)) s.zones.add(zn);
		}
		s.homes = true;
	}
}
