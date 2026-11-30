package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Roster;
import net.minecraft.server.MinecraftServer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.1.7 (design D-M5): the old-world run. With MT_OLDWORLD=record or MT_OLDWORLD=check on a dedicated server with
 * nobody on it, once the world is placed, nothing is left raising for 600 ticks and the roads are to hand, it writes
 * oldworld-people.txt into the run folder (the roads line first, then one line a member of every site: site id, member
 * id, People.title, People.skin, the member's JSON, tab separated), saves everything and halts the server. record
 * runs on the untouched tree and the file is kept beside the fixture world; check compares the new file with the one
 * named by MT_OLDWORLD_WANT (default oldworld-people.want.txt in the run folder) and prints
 * "[oldworld] people N same, roads same|differ" (the keys are compared by tools/release.sh). Nothing here runs in play.
 */
public final class OldWorldRun {
	private OldWorldRun() {}

	static final String MODE = System.getenv("MT_OLDWORLD");
	/** Ticks with nothing raising before the people are read. */
	static final int IDLE = 600;
	/** The longest the run waits for the roads, in ticks (an old world with no roads never gets them). */
	static final int ROADS_WAIT = 20 * 600;

	static int idle, waited;
	static boolean done;

	/** Called once from Sites.init; does nothing unless MT_OLDWORLD is set. */
	static void init() {
		if (MODE == null) return;
		if (!MODE.equals("record") && !MODE.equals("check")) { MyriadThunder.LOGGER.error("[oldworld] MT_OLDWORLD must be record or check, not {}", MODE); return; }
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(OldWorldRun::tick);
	}

	static void tick(MinecraftServer server) {
		if (done || !server.isDedicatedServer()) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed || !Sites.caughtUp) return;
		if (!Sites.RAISING.isEmpty()) { idle = 0; return; }
		if (++idle < IDLE) return;
		if (!Roads.ready() && ++waited < ROADS_WAIT) return;
		done = true;
		List<String> lines = people(d);
		Path out = Path.of("oldworld-people.txt");
		try { Files.write(out, lines, StandardCharsets.UTF_8); }
		catch (Exception e) { MyriadThunder.LOGGER.error("[oldworld] FAIL cannot write {}", out.toAbsolutePath(), e); }
		MyriadThunder.LOGGER.info("[oldworld] {}: {} members of {} sites written to {}", MODE, lines.size() - 1, d.sites.size(), out.toAbsolutePath());
		if (MODE.equals("check")) check(lines);
		server.saveEverything(false, true, true);
		server.halt(false);
	}

	/** The roads line ("roads none" when the plan never came), then every site's every member. */
	static List<String> people(WorldData d) {
		List<String> out = new ArrayList<>();
		Roads.Plan p = Roads.PLAN;
		out.add(p == null ? "roads none" : String.format("roads %s %d roads, %d blocks, %d bridges (%d blocks, the longest %d)", d.roads == null ? "none saved" : "read back", p.roads.size(), p.blocks, p.bridges, p.bridgeBlocks, p.longest));
		for (WorldData.Site s : d.sites) {
			if (s.roster == null) continue;
			for (Roster.Member m : s.roster) {
				String title, skin;
				try { title = People.title(s, m); } catch (RuntimeException e) { title = "error " + e; }
				try { skin = People.skin(s, m); } catch (RuntimeException e) { skin = "error " + e; }
				out.add(s.id + "\t" + m.id + "\t" + title + "\t" + skin + "\t" + WorldData.GSON.toJson(m));
			}
		}
		return out;
	}

	/** Compare with the recorded file: the roads line, then each member by its site and member id. */
	static void check(List<String> now) {
		Path wantFile = Path.of(System.getenv("MT_OLDWORLD_WANT") != null ? System.getenv("MT_OLDWORLD_WANT") : "oldworld-people.want.txt");
		List<String> want;
		try { want = Files.readAllLines(wantFile, StandardCharsets.UTF_8); }
		catch (Exception e) { MyriadThunder.LOGGER.error("[oldworld] FAIL cannot read {}", wantFile.toAbsolutePath(), e); return; }
		boolean roads = !want.isEmpty() && !now.isEmpty() && want.get(0).equals(now.get(0));
		Map<String, String> w = byKey(want), n = byKey(now);
		int same = 0, differ = 0;
		for (Map.Entry<String, String> e : w.entrySet()) {
			String got = n.get(e.getKey());
			if (e.getValue().equals(got)) { same++; continue; }
			if (differ++ < 10) MyriadThunder.LOGGER.info("[oldworld] differ {}: was {} now {}", e.getKey(), e.getValue(), got);
		}
		for (String k : n.keySet()) if (!w.containsKey(k)) { if (differ++ < 10) MyriadThunder.LOGGER.info("[oldworld] differ {}: new member {}", k, n.get(k)); }
		if (!roads) MyriadThunder.LOGGER.info("[oldworld] roads were {} now {}", want.isEmpty() ? null : want.get(0), now.isEmpty() ? null : now.get(0));
		if (differ > 0) MyriadThunder.LOGGER.info("[oldworld] FAIL people {} differ", differ);
		MyriadThunder.LOGGER.info("[oldworld] people {} same, roads {}", same, roads ? "same" : "differ");
	}

	static Map<String, String> byKey(List<String> lines) {
		Map<String, String> out = new LinkedHashMap<>();
		for (int i = 1; i < lines.size(); i++) {
			String l = lines.get(i);
			int a = l.indexOf('\t'), b = a < 0 ? -1 : l.indexOf('\t', a + 1);
			if (b < 0) continue;
			out.put(l.substring(0, b), l.substring(b + 1));
		}
		return out;
	}
}
