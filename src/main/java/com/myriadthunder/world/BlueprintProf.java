package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Timers and a headless benchmark for the world layer, both off unless asked for.
 *
 * MT_PROF=1 times every server tick, the mod's own tick handlers and each chunk the mod builds, and logs a line
 * every ten seconds. MT_BENCH=sect_thunder,town_0 (site ids, or "demo") runs on a dedicated server with nobody
 * on it: it builds each named site chunk by chunk, times it, hashes what was built, writes prof-bench.json into
 * the run folder and stops the server. Nothing here runs in normal play.
 */
public final class BlueprintProf {
	private BlueprintProf() {}

	public static final boolean ON = System.getenv("MT_PROF") != null || System.getenv("MT_BENCH") != null;
	static final String BENCH = System.getenv("MT_BENCH");

	/** A bag of timings in nanoseconds. */
	public static final class Series {
		final LongArrayList ns = new LongArrayList();
		public void add(long n) { ns.add(n); }
		public int n() { return ns.size(); }
		public double mean() { long s = 0; for (int i = 0; i < ns.size(); i++) s += ns.getLong(i); return ns.isEmpty() ? 0 : s / 1e6 / ns.size(); }
		public double sum() { long s = 0; for (int i = 0; i < ns.size(); i++) s += ns.getLong(i); return s / 1e6; }
		public double max() { long m = 0; for (int i = 0; i < ns.size(); i++) m = Math.max(m, ns.getLong(i)); return m / 1e6; }
		public double pct(double p) {
			if (ns.isEmpty()) return 0;
			long[] a = ns.toLongArray();
			Arrays.sort(a);
			return a[(int) Math.min(a.length - 1, Math.floor(p * a.length))] / 1e6;
		}
		public String line() { return String.format("n %d mean %.3f p95 %.3f max %.3f ms", n(), mean(), pct(0.95), max()); }
		public void clear() { ns.clear(); }
	}

	/** The server thread's own CPU time in nanoseconds (no GC pause, no time spent waiting): what our code really costs. */
	public static long cpu() { return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime(); }
	private static long gcSeen = -1;
	/** Milliseconds the collectors have run since the last call (a slow slice with GC in it is not ours). */
	public static long gcSince() {
		long t = 0;
		for (var g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) t += Math.max(0, g.getCollectionTime());
		long d = gcSeen < 0 ? 0 : t - gcSeen;
		gcSeen = t;
		return d;
	}

	static final Map<String, Series> ALL = new LinkedHashMap<>();
	public static Series series(String name) { return ALL.computeIfAbsent(name, k -> new Series()); }
	/** Record how long something took. Call only when ON. */
	public static void took(String name, long startNanos) { series(name).add(System.nanoTime() - startNanos); }

	/* ------------------------------------------------------------------ every tick */

	static long tickStart, handlersStart, tickCpu, handlersCpu;
	static final Map<String, Long> PART = new LinkedHashMap<>();

	/** Run one of the mod's tick handlers, noting its CPU time this tick when the timers are on. */
	public static void part(String name, Runnable r) {
		if (!ON) { r.run(); return; }
		long c0 = cpu();
		r.run();
		PART.merge(name, cpu() - c0, Long::sum);
	}
	static int ticks;

	/**
	 * Called once from Sites.init. Each tick is timed twice: on the wall clock, and on the server thread's own CPU
	 * time, which leaves out GC pauses and the time the thread waits for the cores (the test client draws in
	 * software on the same cores, so only the CPU time judges the mod).
	 */
	static void init() {
		if (!ON) return;
		Identifier first = MyriadThunder.id("prof_first"), last = MyriadThunder.id("prof_last");
		ServerTickEvents.START_SERVER_TICK.register(server -> { tickStart = System.nanoTime(); tickCpu = cpu(); });
		ServerTickEvents.END_SERVER_TICK.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		ServerTickEvents.END_SERVER_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, last);
		ServerTickEvents.END_SERVER_TICK.register(first, server -> { handlersStart = System.nanoTime(); handlersCpu = cpu(); });
		ServerTickEvents.END_SERVER_TICK.register(last, server -> {
			long now = System.nanoTime(), c = cpu();
			series("tick").add(now - tickStart);
			series("handlers").add(now - handlersStart);
			series("tick cpu").add(c - tickCpu);
			series("handlers cpu").add(c - handlersCpu);
			if (c - handlersCpu > 20_000_000L && BENCH == null) {
				StringBuilder sb = new StringBuilder();
				for (var e : PART.entrySet()) sb.append(' ').append(e.getKey()).append(' ').append(String.format("%.1f", e.getValue() / 1e6));
				MyriadThunder.LOGGER.info("[prof] long tick: mod handlers {} ms of CPU:{}", String.format("%.1f", (c - handlersCpu) / 1e6), sb);
			}
			PART.clear();
			if (++ticks % 200 == 0 && BENCH == null) {
				MyriadThunder.LOGGER.info("[prof] tick {} | tick cpu {} | mod handlers cpu {} | chunk build {} | people {} | pending {} | gc {} ms", series("tick").line(), series("tick cpu").line(), series("handlers cpu").line(), series("chunk").line(), People.LIVE.size(), Sites.pending(), gcSince());
				for (String k : new String[]{"tick", "handlers", "tick cpu", "handlers cpu", "chunk"}) series(k).clear();
			}
		});
	}

	/* ------------------------------------------------------------------ the benchmark */

	static int stage, siteIdx, chunkIdx;
	static List<String> ids;
	static List<long[]> todo;
	static final StringBuilder JSON = new StringBuilder();
	static long hash;
	static int changed;

	static final StringBuilder CHUNKS = new StringBuilder();
	static final String DUMP = System.getenv("MT_DUMP");
	static final boolean PREGEN = System.getenv("MT_PREGEN") != null;

	/** Every block of a chunk that is not air, as text, to compare two builds. */
	static void dump(LevelChunk ch) {
		StringBuilder sb = new StringBuilder();
		LevelChunkSection[] secs = ch.getSections();
		int x0 = ch.getPos().x() << 4, z0 = ch.getPos().z() << 4, minSec = ch.getLevel().getMinSectionY();
		for (int i = 0; i < secs.length; i++) {
			LevelChunkSection s = secs[i];
			if (s == null || s.hasOnlyAir()) continue;
			for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
				net.minecraft.world.level.block.state.BlockState st = s.getBlockState(x, y, z);
				if (!st.isAir()) sb.append(x0 + x).append(' ').append(((i + minSec) << 4) + y).append(' ').append(z0 + z).append(' ').append(st).append('\n');
			}
		}
		try { Files.writeString(Path.of("prof-dump.txt"), sb.toString(), StandardCharsets.UTF_8); } catch (Exception e) { MyriadThunder.LOGGER.error("prof", e); }
	}

	/* A poor man's sampling profiler: MT_SAMPLE=1 looks at the server thread every millisecond while a chunk is built. */
	static final boolean SAMPLE = System.getenv("MT_SAMPLE") != null;
	/** How many frames of a sample are kept: MT_SAMPLE=deep keeps 40, to see who called into the game. */
	static final int DEPTH = "deep".equals(System.getenv("MT_SAMPLE")) ? 40 : 5;
	static final Map<String, Integer> HOT = new java.util.concurrent.ConcurrentHashMap<>();
	static volatile Thread watched;
	static volatile boolean sampling;

	static void sample(boolean on) {
		if (!SAMPLE) return;
		if (watched == null) {
			watched = Thread.currentThread();
			Thread t = new Thread(() -> {
				while (true) {
					try { Thread.sleep(1); } catch (InterruptedException e) { return; }
					if (!sampling) continue;
					StackTraceElement[] st = watched.getStackTrace();
					StringBuilder sb = new StringBuilder();
					int n = 0;
					for (StackTraceElement e : st) {
						if (e.getClassName().startsWith("com.myriadthunder.world.BlueprintProf")) break;
						if (n++ < DEPTH) sb.append(e.getClassName().substring(e.getClassName().lastIndexOf('.') + 1)).append('.').append(e.getMethodName()).append(" < ");
					}
					HOT.merge(sb.toString(), 1, Integer::sum);
				}
			}, "Myriad Thunder sampler");
			t.setDaemon(true);
			t.start();
		}
		sampling = on;
	}

	static void hot() {
		if (!SAMPLE) return;
		List<Map.Entry<String, Integer>> l = new ArrayList<>(HOT.entrySet());
		l.sort((a, b) -> b.getValue() - a.getValue());
		int all = 0;
		for (Map.Entry<String, Integer> e : l) all += e.getValue();
		for (int i = 0; i < Math.min(40, l.size()); i++) out(String.format("hot %4.1f%% %s", 100.0 * l.get(i).getValue() / all, l.get(i).getKey()));
		HOT.clear();
	}

	static void out(String s) { MyriadThunder.LOGGER.info("[prof] {}", s); }

	/** Every block of a chunk from a height up, folded into one number. */
	static long hash(LevelChunk ch, int yMin) {
		long h = 1469598103934665603L;
		LevelChunkSection[] secs = ch.getSections();
		int minSec = ch.getLevel().getMinSectionY();
		for (int i = 0; i < secs.length; i++) {
			LevelChunkSection s = secs[i];
			if (s == null || s.hasOnlyAir() || ((i + minSec) << 4) + 15 < yMin) continue;
			h = (h ^ i) * 1099511628211L;
			for (int y = 0; y < 16; y++) {
				if (((i + minSec) << 4) + y < yMin) continue;
				for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) h = (h ^ Block.getId(s.getBlockState(x, y, z))) * 1099511628211L;
			}
		}
		return h;
	}

	/* The guarantees, proved on a showcase: a second draw changes nothing; no fluid moves; dry places stay dry. */
	static int proofStage, proofWait, halfStage, settleWait;
	static long raising;
	static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap fluids;

	static it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap fluids(ServerLevel lv, WorldData.Site s, boolean wake) {
		it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap m = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
		net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
		for (long[] c : todo) {
			LevelChunk ch = (LevelChunk) lv.getChunk((int) c[0], (int) c[1], ChunkStatus.FULL, true);
			LevelChunkSection[] secs = ch.getSections();
			int x0 = ch.getPos().x() << 4, z0 = ch.getPos().z() << 4, minSec = lv.getMinSectionY();
			for (int i = 0; i < secs.length; i++) {
				LevelChunkSection sec = secs[i];
				if (sec == null || sec.hasOnlyAir() || ((i + minSec) << 4) + 15 < s.y - 24) continue;
				for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
					net.minecraft.world.level.block.state.BlockState st = sec.getBlockState(x, y, z);
					if (st.getFluidState().isEmpty()) continue;
					p.set(x0 + x, ((i + minSec) << 4) + y, z0 + z);
					m.put(p.asLong(), Block.getId(st));
					// wake it: if it has anywhere to go, it will go
					if (wake) lv.scheduleTick(p.immutable(), st.getFluidState().getType(), 1 + (m.size() & 7));
				}
			}
		}
		return m;
	}

	/** Runs over many ticks. Returns true when it is finished. */
	static boolean proof(WorldData d, ServerLevel lv, WorldData.Site s) {
		Blueprint b = Sites.plan(s);
		// let the built chunks tick a while first, as they would in play (a stream left without its source drains; Fable, handoff 20)
		if (proofStage == 0 && settleWait < 300) {
			if (settleWait == 0) for (long[] c : todo) lv.setChunkForced((int) c[0], (int) c[1], true);
			settleWait++;
			return false;
		}
		if (proofStage == 0) {
			out(s.id + " proof: " + s.sealing.size() + " chunks held a bulkhead while their neighbours were unbuilt");
			Sites.settle(d, lv, s);
			// 1. a second draw of every chunk, as the game would do it after a restart, must change nothing
			int writes = 0;
			Blueprint.Job.unrooted = 0;
			Blueprint.trace = 30;
			for (long[] c : todo) {
				LevelChunk ch = (LevelChunk) lv.getChunk((int) c[0], (int) c[1], ChunkStatus.FULL, true);
				Blueprint.Job j = new Blueprint.Job(b, lv, ch, (x, z) -> true, true, false);
				while (!j.step(Blueprint.Budget.unlimited())) { }
				writes += j.writes;
			}
			Blueprint.trace = 0;
			out(s.id + " proof: second draw changed " + writes + " blocks (must be 0)");
			out(s.id + " proof: " + Blueprint.Job.unrooted + " planned plants gone where they cannot live (must be 0)");
			if (Sites.plotted(s)) out(s.id + " proof: " + SectAudit.gatesInWorld(lv, s, b) + " natural blocks stand in the ways through its gates (must be 0)");
			JSON.append(String.format("    \"%s proof\": {\"redrawWrites\": %d, \"plugged\": %d, ", s.id, writes, b.plugged));
			for (long[] c : todo) lv.setChunkForced((int) c[0], (int) c[1], true);
			proofStage = 1; proofWait = 10;
			return false;
		}
		if (proofStage == 1) {
			if (--proofWait > 0) return false;
			fluids = fluids(lv, s, true);
			out(s.id + " proof: woke " + fluids.size() + " blocks of water and lava");
			proofStage = 2; proofWait = 300;
			return false;
		}
		if (--proofWait > 0) return false;
		// 2. no fluid has moved, appeared or gone
		it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap now = fluids(lv, s, false);
		int moved = 0, wild = 0;
		it.unimi.dsi.fastutil.longs.LongOpenHashSet diff = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
		for (it.unimi.dsi.fastutil.longs.Long2IntMap.Entry e : now.long2IntEntrySet()) if (fluids.get(e.getLongKey()) != e.getIntValue()) diff.add(e.getLongKey());
		for (it.unimi.dsi.fastutil.longs.Long2IntMap.Entry e : fluids.long2IntEntrySet()) if (!now.containsKey(e.getLongKey())) diff.add(e.getLongKey());
		StringBuilder fl = new StringBuilder();
		int frozen = 0;
		for (long k : diff) {
			// water that has frozen over is the weather's doing, and is left as it is on a second draw
			if (lv.getBlockState(net.minecraft.core.BlockPos.of(k)).is(net.minecraft.world.level.block.Blocks.ICE)) { frozen++; continue; }
			// the plan answers for a fluid it drew, and for anything beside one: that would be its fluid getting out
			int x = net.minecraft.core.BlockPos.getX(k), y = net.minecraft.core.BlockPos.getY(k), z = net.minecraft.core.BlockPos.getZ(k);
			boolean mine = false;
			for (int[] o : new int[][]{{0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, 1, 0}}) {
				int v = b.cellW(x + o[0], y + o[1], z + o[2]);
				if (v != 0 && ((v & Blueprint.DRY) != 0 || !b.states.get((v & Blueprint.IDX) - 1).getFluidState().isEmpty())) mine = true;
			}
			if (mine) { if (moved++ < 8) out("  drawn fluid changed at " + x + " " + y + " " + z + ": " + lv.getBlockState(net.minecraft.core.BlockPos.of(k))); }
			else wild++;
			fl.append(mine ? "drawn " : "wild ").append(x - s.x).append(' ').append(y - s.y).append(' ').append(z - s.z).append(' ').append(b.cellW(x, y, z) != 0).append(' ').append(lv.getBlockState(net.minecraft.core.BlockPos.of(k))).append('\n');
		}
		try { Files.writeString(Path.of("prof-fluid-" + s.id + ".txt"), fl.toString(), StandardCharsets.UTF_8); } catch (Exception e) { MyriadThunder.LOGGER.error("prof", e); }
		out(s.id + " proof: " + wild + " blocks of the land's own water or lava moved when woken (caves and springs; not the plan's)" + (frozen > 0 ? "; " + frozen + " blocks of water froze over" : ""));
		// 3. every dry cell is dry, and every block the plan drew outright is still what it drew
		int[] n = new int[4];
		net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
		b.each((wx, wy, wz, v) -> {
			net.minecraft.world.level.block.state.BlockState w = lv.getBlockState(p.set(wx, wy, wz)), want = b.states.get((v & Blueprint.IDX) - 1);
			if ((v & Blueprint.DRY) != 0) { n[0]++; if (!w.getFluidState().isEmpty() && want.getFluidState().isEmpty()) { if (n[1]++ < 5) out("  wet at " + p.toShortString() + ": " + w); } }
			if ((v & Blueprint.SOFT) != 0) return;
			n[2]++;
			// (turf under a floor turns to earth in time: that is the game, not a fault)
			boolean earth = (want.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || want.is(net.minecraft.world.level.block.Blocks.DIRT)) && (w.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || w.is(net.minecraft.world.level.block.Blocks.DIRT));
			if (w.getBlock() != want.getBlock() && !earth && !Blueprint.Job.weathered(w, want)) { if (n[3]++ < 8) out("  at " + p.toShortString() + " drew " + want + ", found " + w); }
		});
		out(s.id + " proof: " + moved + " fluid blocks changed after 300 ticks awake (must be 0); " + n[1] + " of " + n[0] + " dry cells wet (must be 0); " + n[3] + " of " + n[2] + " drawn blocks differ; gaps closed by finish " + b.plugged + "; bulkheads left " + s.sealing.size());
		JSON.append(String.format("\"fluidMoved\": %d, \"dryCells\": %d, \"wet\": %d, \"drawn\": %d, \"differ\": %d},\n", moved, n[0], n[1], n[2], n[3]));
		for (long[] c : todo) lv.setChunkForced((int) c[0], (int) c[1], false);
		proofStage = 0; halfStage = 0; settleWait = 0;
		return true;
	}

	/** Called from Sites.tick when a benchmark was asked for. Returns true while it wants the tick to itself. */
	static boolean bench(MinecraftServer server, WorldData d) {
		if (BENCH == null || stage < 0) return false;
		ServerLevel lv = server.overworld();
		if (stage == 0) {
			// sects on plots are surveyed and drawn off the server thread when a world starts: let that finish, and say how long it took
			if (!Sites.RAISING.isEmpty()) { if (raising == 0) raising = System.nanoTime(); return true; }
			if (raising != 0) out("sects on plots were surveyed, drawn and their people housed within " + (System.nanoTime() - raising) / 1_000_000 + " ms of the first tick, off the server thread");
			if (SectAudit.ON) {
				// MT_AUDIT: every sect, the showcase and every town drawn once in memory and audited, before the bench
				Map<String, Integer> sum = new java.util.LinkedHashMap<>();
				int n = 0;
				StringBuilder js = new StringBuilder("{\n");
				for (WorldData.Site s : d.sites) {
					if (s.parent != null || !(Sites.plotted(s) || s.kind.equals("town") || TownWards.is(s) || s.kind.equals("demo") || s.kind.equals("hamlet") || s.estate != null)) continue;   // 2.4.48: villages too; 2.4.53: towns; 2.5.1.6: the family estates
					// MT_AUDIT_V=2: draw the plans as an older generation would, to show the audit does find faults
					int keepV = s.planV;
					if (SectAudit.AS_V > 0) s.planV = SectAudit.AS_V;
					try { Sites.forget(s); Sites.plan(s); } finally { s.planV = keepV; }
					SectAudit.Report r = SectAudit.last(s.id);
					if (r == null) continue;
					n++;
					r.faults.forEach((k, v) -> { if (!((s.kind.equals("hamlet") || TownWards.is(s)) && k.equals("asymmetric"))) sum.merge(k, v, Integer::sum); });   // a village or a town is not one building on an axis   // 2.4.48: a village is not laid out on an axis   // 2.5.1.6: an estate is, so its "asymmetric" counts
					js.append(String.format("  \"%s\": {\"buildings\": %d, \"flat\": %d, \"vault\": %d, \"multi\": %d", s.id, r.buildings, r.flat, r.vault, r.multi));
					r.faults.forEach((k, v) -> js.append(", \"").append(k).append("\": ").append(v));
					js.append("},\n");
				}
				js.append("  \"all\": ").append(sum.toString().replace("=", ": ")).append("\n}\n");
				try { Files.writeString(Path.of("prof-audit.json"), js.toString(), StandardCharsets.UTF_8); } catch (Exception e) { MyriadThunder.LOGGER.error("prof", e); }
				out("audit of " + n + " plans: " + sum);
			}
			ids = new ArrayList<>(Arrays.asList(BENCH.split(",")));
			JSON.append("{\n  \"sited\": ").append(d.sites.size()).append(",\n  \"sitingMs\": ").append(String.format("%.0f", series("siting").sum())).append(",\n  \"sites\": {\n");
			out("siting took " + String.format("%.0f", series("siting").sum()) + " ms for " + d.sites.size() + " places");
			stage = 1;
			return true;
		}
		if (siteIdx >= ids.size()) {
			if (SectAudit.ON && Roads.pending(server)) return true;   // 2.4.26: the audit waits for the roads' line
			JSON.append("  }\n}\n");
			try { Files.writeString(Path.of("prof-bench.json"), JSON.toString(), StandardCharsets.UTF_8); Files.writeString(Path.of("prof-chunks.txt"), CHUNKS.toString(), StandardCharsets.UTF_8); } catch (Exception e) { MyriadThunder.LOGGER.error("prof", e); }
			out("unopened chests of the land taken away with their lot undrawn: " + Blueprint.Job.unopened + "; posts on chunk edges joined again: " + Sites.mended);
			out("done");
			stage = -1;
			server.halt(false);
			return true;
		}
		WorldData.Site s = d.site(ids.get(siteIdx));
		if (s == null) { out("no such site " + ids.get(siteIdx)); siteIdx++; return true; }
		if (!Sites.ready(s)) {
			long t0 = System.nanoTime();
			Sites.raiseNow(server, d, s);
			out(s.id + " surveyed, drawn and its people housed in " + (System.nanoTime() - t0) / 1_000_000 + " ms (in play this is done off the server thread)");
		}
		boolean proven = s.kind.equals("demo") || s.kind.equals("peak") || Sites.plotted(s) || TownWards.is(s) || s.estate != null;   // 2.5.1.6: every estate benched takes the fluid proofs
		if (stage == 1) {
			// how long the plan takes to draw in memory, cold and warm
			Series plan = series("plan:" + s.id);
			for (int i = 0; i < 5; i++) {
				Sites.forget(s);
				long t0 = System.nanoTime();
				Blueprint b = Sites.plan(s);
				plan.add(System.nanoTime() - t0);
				if (i == 4) out(s.id + " plan " + plan.line() + " | " + b.describe());
			}
			todo = new ArrayList<>();
			for (int cx = s.x0 >> 4; cx <= s.x1 >> 4; cx++) for (int cz = s.z0 >> 4; cz <= s.z1 >> 4; cz++) todo.add(new long[]{cx, cz});
			chunkIdx = 0; hash = 0; changed = 0;
			series("build:" + s.id).clear(); series("slice:" + s.id).clear();
			stage = 2;
			return true;
		}
		// a showcase is stopped half built, and every fluid round it woken: what is built must already be safe
		if (proven && !PREGEN && halfStage < 3 && chunkIdx >= todo.size() / 2) {
			if (halfStage == 0) { for (long[] c : todo) lv.setChunkForced((int) c[0], (int) c[1], true); halfStage = 1; proofWait = 10; return true; }
			if (--proofWait > 0) return true;
			if (halfStage == 1) { fluids(lv, s, true); halfStage = 2; proofWait = 200; return true; }
			Blueprint b = Sites.plan(s);
			int[] n = new int[2];
			net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
			b.each((wx, wy, wz, v) -> {
				if ((v & Blueprint.DRY) == 0 || !s.isBuilt(net.minecraft.world.level.ChunkPos.pack(wx >> 4, wz >> 4))) return;
				n[0]++;
				if (!lv.getFluidState(p.set(wx, wy, wz)).isEmpty() && b.states.get((v & Blueprint.IDX) - 1).getFluidState().isEmpty()) n[1]++;
			});
			out(s.id + " proof, half built (" + chunkIdx + " of " + todo.size() + " chunks, " + s.sealing.size() + " holding bulkheads), all fluid woken for 200 ticks: " + n[1] + " of " + n[0] + " dry cells wet (must be 0)");
			JSON.append(String.format("    \"%s half built\": {\"dryCells\": %d, \"wet\": %d, \"bulkheadChunks\": %d},\n", s.id, n[0], n[1], s.sealing.size()));
			for (long[] c : todo) lv.setChunkForced((int) c[0], (int) c[1], false);
			halfStage = 3;
		}
		// build a few chunks a tick, each as soon as it is made, and hash it at once (nothing has ticked in it yet)
		Series build = series("build:" + s.id);
		for (int n = 0; n < 4 && chunkIdx < todo.size(); n++, chunkIdx++) {
			int cx = (int) todo.get(chunkIdx)[0], cz = (int) todo.get(chunkIdx)[1];
			LevelChunk ch = (LevelChunk) lv.getChunk(cx, cz, ChunkStatus.FULL, true);
			if (PREGEN) continue;   // only make the land, so two builds can be compared on the very same world
			long t0 = System.nanoTime();
			sample(true);
			Sites.buildNow(d, lv, cx, cz, series("slice:" + s.id));
			sample(false);
			build.add(System.nanoTime() - t0);
			long h = hash(ch, s.y - 6);   // deep caves are not made the same way twice (sulfur pools), so the hash stays near the site
			hash = hash * 31 + h;
			CHUNKS.append(s.id).append(' ').append(cx).append(' ').append(cz).append(' ').append(Long.toHexString(h)).append('\n');
			if (DUMP != null && DUMP.equals(cx + "," + cz)) dump(ch);
		}
		// an old world's comparison (MT_KEEP_OLD_SECTS) needs the plan dumps only: its proof would wake a whole lake (Sonnet, 2.4.12)
		if (chunkIdx >= todo.size() && proven && !PREGEN && !Sites.KEEP_OLD) {
			if (!proof(d, lv, s)) return true;
		}
		if (chunkIdx >= todo.size()) {
			Sites.settle(d, lv, s);
			hot();
			Series plan = series("plan:" + s.id), slice = series("slice:" + s.id);
			out(s.id + " chunks " + build.line() + " | slices " + slice.line() + " | hash " + Long.toHexString(hash));
			JSON.append(String.format("    \"%s\": {\"planMs\": %.2f, \"planMaxMs\": %.2f, \"chunks\": %d, \"chunkMeanMs\": %.3f, \"chunkP95Ms\": %.3f, \"chunkMaxMs\": %.3f, \"totalMs\": %.0f, \"sliceMaxMs\": %.3f, \"hash\": \"%s\"}%s\n",
				s.id, plan.pct(0.5), plan.max(), build.n(), build.mean(), build.pct(0.95), build.max(), build.sum(), slice.max(), Long.toHexString(hash), siteIdx == ids.size() - 1 ? "" : ","));
			siteIdx++;
			stage = 1;
		}
		return true;
	}
}
