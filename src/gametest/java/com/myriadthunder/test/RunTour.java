package com.myriadthunder.test;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Entry;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.SectEvents;
import com.myriadthunder.creature.MasterBeast;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.Access;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectEventRun;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The polish pass (2.4.59, MT_TEST=run): a run-through as a new disciple of each sect, played by the talk menus as a
 * player would play them, on one world. MT_RUN names the sects to run (a comma list), or "all" (the default).
 * <p>
 * Each run: a new life on a path that suits the sect (and differs between sects); the sect's entry condition read and
 * then met; the gate guard and the examiner by their menus, the route by the reading, the test won; then, as a
 * member, every person in the grounds spoken to (checking each line and option for missing text or a fault), every
 * zone visited (an allowed one must keep you, a closed one must show you out, never trap you), the spy and the visitor
 * called, and promotion asked of an elder. Anything odd is written as a finding; the run does not stop for one.
 * The report goes to build/run-report.md.
 */
final class RunTour {
	private RunTour() {}

	static final List<String> REPORT = new ArrayList<>(), FINDINGS = new ArrayList<>();
	static String now = "";

	static void say(String f, Object... a) {
		String s = String.format(Locale.ROOT, f, a);
		System.out.println("[run] " + s);
		REPORT.add("- " + s);
	}

	static void finding(String f, Object... a) {
		String s = now + ": " + String.format(Locale.ROOT, f, a);
		System.out.println("[run] FINDING " + s);
		FINDINGS.add(s);
		REPORT.add("- **Finding:** " + String.format(Locale.ROOT, f, a));
	}

	static ServerPlayer pl(MinecraftServer s) { return ClientTests.player(s); }

	static WorldData.Site home(MinecraftServer s, String sect) { return Sites.homeOf(WorldData.get(s), sect); }

	/* ------------------------------------------------------------------ driving the talk menus */

	/** Speak to the person of this role (or this rank and up) in the grounds: the talk shown, or null if no one is there. */
	static SectLife.Talk talkTo(MinecraftServer s, String sect, String role, int minRank) {
		ServerPlayer p = pl(s);
		Npc n = npc(s, sect, role, minRank);
		if (n == null) return null;
		ServerLogic.live(p).talk = null;
		SectLife.talk(p, n);
		return ServerLogic.live(p).talk;
	}

	static Npc npc(MinecraftServer s, String sect, String role, int minRank) {
		WorldData.Site h = home(s, sect);
		ServerPlayer p = pl(s);
		Npc best = null;
		for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(96), x -> x.isAlive() && !x.temp)) {
			WorldData.Site ns = People.siteOf(n);
			Roster.Member m = People.memberOf(n);
			if (ns == null || m == null || !ns.id.equals(h.id) && !h.id.equals(ns.parent)) continue;
			if (role != null ? !role.equals(m.role) : m.rank < minRank) continue;
			if (best == null || n.distanceToSqr(p) < best.distanceToSqr(p)) best = n;
		}
		return best;
	}

	/** The words of a talk, decoded. */
	static List<String> words(SectLife.Talk t) {
		List<String> out = new ArrayList<>();
		if (t == null) return out;
		out.add(Lang.plain(t.title));
		if (t.sub != null) out.add(Lang.plain(t.sub));
		for (String l : t.lines) out.add(Lang.plain(l));
		for (SectLife.Talk.Opt o : t.opts) { out.add(Lang.plain(o.label())); if (o.tip() != null) out.add(Lang.plain(o.tip())); }
		return out;
	}

	/** Missing text shows as a raw key or a format left unfilled. */
	static String bad(SectLife.Talk t) {
		for (String w : words(t)) {
			if (w == null) return "a null line";
			if (w.contains(Lang.NS)) return "raw key in \"" + w + "\"";
			if (w.contains("%s") || w.contains("%d")) return "unfilled format in \"" + w + "\"";
			if (w.matches("(?s).*\\bnull\\b.*")) return "\"null\" in \"" + w + "\"";
		}
		return null;
	}

	/** Choose the first active option whose label holds one of these words; returns its label, or null. */
	static String choose(MinecraftServer s, SectLife.Talk t, String... want) {
		if (t == null) return null;
		for (String w : want) for (int i = 0; i < t.opts.size(); i++) {
			SectLife.Talk.Opt o = t.opts.get(i);
			if (o.active() && Lang.plain(o.label()).toLowerCase(Locale.ROOT).contains(w.toLowerCase(Locale.ROOT))) {
				ServerLogic.live(pl(s)).talk = t;
				SectLife.answer(pl(s), i);
				return Lang.plain(o.label());
			}
		}
		return null;
	}

	static String labels(SectLife.Talk t) {
		if (t == null) return "(no one)";
		List<String> l = new ArrayList<>();
		for (SectLife.Talk.Opt o : t.opts) l.add(Lang.plain(o.label()) + (o.active() ? "" : " (shut)"));
		return String.join(" / ", l);
	}

	/* ------------------------------------------------------------------ moving about */

	static int[] footing(ServerLevel lv, int x, int y, int z) {
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
			if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
			for (int dy : new int[]{0, 1, -1, 2, -2, 3}) {
				q.set(x + dx, y + dy - 1, z + dz);
				if (!lv.getBlockState(q).isFaceSturdy(lv, q, Direction.UP)) continue;
				if (!clear(lv, q.set(x + dx, y + dy, z + dz)) || !clear(lv, q.set(x + dx, y + dy + 1, z + dz))) continue;
				return new int[]{x + dx, y + dy, z + dz};
			}
		}
		return new int[]{x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z};
	}

	static boolean clear(ServerLevel lv, BlockPos q) {
		BlockState st = lv.getBlockState(q);
		return st.getCollisionShape(lv, q).isEmpty() && st.getFluidState().isEmpty();
	}

	/** Go to (x, y, z), waiting for the land to load and the player to be there. */
	static void go(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		server.runCommand("tp @p " + x + " " + (y + 1) + " " + z);
		ctx.waitTicks(30);
		int[] at = server.computeOnServer(s -> footing(s.overworld(), x, y, z));
		server.runOnServer(s -> { ServerPlayer p = pl(s); p.connection.teleport(at[0] + 0.5, at[1], at[2] + 0.5, p.getYRot(), p.getXRot()); p.resetFallDistance(); });
		ctx.waitTicks(20);
	}

	static int[] post(MinecraftServer s, String sect, String role, boolean outside) {
		WorldData.Site h = home(s, sect);
		for (Roster.Member m : h.roster) if (!m.dead && role.equals(m.role) && m.hasPost && (!outside || !Sites.walled(h, m.px, m.pz))) return new int[]{m.px, m.py, m.pz};
		for (Roster.Member m : h.roster) if (!m.dead && role.equals(m.role) && m.hasPost) return new int[]{m.px, m.py, m.pz};
		return null;
	}

	/** Wait (up to t ticks) for something; false if it never came. */
	static boolean waitFor(ClientGameTestContext ctx, TestServerContext server, java.util.function.Predicate<MinecraftServer> ok, int t) {
		for (int i = 0; i < t; i += 10) {
			if (server.computeOnServer(ok::test)) return true;
			ctx.waitTicks(10);
		}
		return server.computeOnServer(ok::test);
	}

	/** Win the fight the player is in (a spar, a puppet, a trial duel): its foe falls to the player's hand. */
	static boolean winFight(ClientGameTestContext ctx, TestServerContext server) {
		ctx.waitTicks(20);
		boolean hit = server.computeOnServer(s -> {
			ServerPlayer p = pl(s);
			for (Mob m : s.overworld().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), x -> x.entityTags().contains(MasterBeast.GATE_TAG) && x.isAlive())) {
				m.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e7f);
				return true;
			}
			return false;
		});
		ctx.waitTicks(20);
		return hit;
	}

	/* ------------------------------------------------------------------ the runs */

	static void run(ClientGameTestContext ctx) {
		String want = System.getenv().getOrDefault("MT_RUN", "all");
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			boolean calm = "1".equals(System.getenv("MT_PEACEFUL"));
			for (String cmd : new String[]{"gamerule advance_time false", "time set 1000", "weather clear", calm ? "difficulty peaceful" : "difficulty normal", "gamerule keep_inventory true", "effect give @p minecraft:resistance 99999 4 true", "effect give @p minecraft:saturation 99999 0 true"}) server.runCommand(cmd);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			List<String> sects = server.computeOnServer(s -> {
				List<String> l = new ArrayList<>();
				for (Data.Sect S : Data.ALL_SECTS) if (home(s, S.id()) != null && ("all".equals(want) || List.of(want.split(",")).contains(S.id()))) l.add(S.id());
				return l;
			});
			say("sects to run: %s", String.join(", ", sects));
			Map<String, String> result = new LinkedHashMap<>();
			int i = 0;
			for (String id : sects) {
				now = id;
				REPORT.add("");
				REPORT.add("## " + id);
				int before = FINDINGS.size();
				try { sect(ctx, server, id, i++); }
				catch (Throwable e) { finding("the run stopped: %s", e); }
				finally { server.runOnServer(s -> Gates.abort(pl(s))); }
				result.put(id, (FINDINGS.size() - before) + " findings");
			}
			for (String o : new String[]{"vanilla", "rogue", "reclusive"}) {
				if (!"all".equals(want) && !List.of(want.split(",")).contains(o)) continue;
				now = o + (calm ? " (peaceful)" : "");
				REPORT.add("");
				REPORT.add("## " + now);
				int before = FINDINGS.size();
				try {
					switch (o) {
						case "vanilla" -> vanilla(ctx, server);
						case "rogue" -> rogue(ctx, server);
						default -> reclusive(ctx, server);
					}
				} catch (Throwable e) { finding("the run stopped: %s", e); }
				finally { server.runOnServer(s -> Gates.abort(pl(s))); }
				result.put(now, (FINDINGS.size() - before) + " findings");
			}
			REPORT.add(0, "# Polish pass: " + (calm ? "peaceful " : "") + "runs\n\n" + result.size() + " sects run, " + FINDINGS.size() + " findings.\n\n" + result);
			try { Files.write(Path.of("run-report.md"), REPORT); System.out.println("[run] report written to " + Path.of("run-report.md").toAbsolutePath()); }
			catch (Exception e) { System.out.println("[run] could not write the report: " + e); }
			say("DONE: %d findings", FINDINGS.size());
			for (String f : FINDINGS) System.out.println("[run] * " + f);
		}
	}

	/** The path for a sect's run: what it takes, and otherwise turn and turn about, so runs differ. */
	static String path(Data.Sect S, int i) {
		if (S.body()) return "MARTIAL";
		if ("sword".equals(S.id())) return i % 2 == 0 ? "MARTIAL" : "DUAL";
		return i % 2 == 0 ? "CULTIVATOR" : "DUAL";
	}

	static void sect(ClientGameTestContext ctx, TestServerContext server, String id, int i) {
		Data.Sect S = Data.sect(id);
		String path = path(S, i);
		// a new life, on the path, cultivated as far as the sect's door asks (no further)
		String setup = (String) server.<String, RuntimeException>computeOnServer(s -> {
			ServerPlayer p = pl(s);
			Gates.abort(p);
			p.getInventory().clearContent();   // a new life starts with an empty bag (slips of the last sect would be sealed to it)
			p.setAttached(ServerLogic.CULTIVATOR, new Cultivator());
			Cultivator c = ServerLogic.get(p);
			Rules.create(c, Data.Path.byName(path), p.getName().getString());
			if (c.path().qi()) c.r = Math.max(1, S.needR());
			if (c.path().martial()) c.ms = Math.max(3, S.needM() * 3);
			if (S.needAlch() > 0) c.alchLvl = Math.max(c.alchLvl, S.needAlch());
			return "path " + path + ", realm " + c.r + ", martial stage " + c.ms + ", entry " + c.entry;
		});
		say("a new life: %s", setup);
		WorldData.Site[] h = new WorldData.Site[1];
		h[0] = server.computeOnServer(s -> home(s, id));
		say("%s (%s), at %d %d %d, form %s", S.name(), S.test(), h[0].x, h[0].y, h[0].z, h[0].kind);

		// the gate, and the land built round it
		go(ctx, server, h[0].x, h[0].y + 40, h[0].z);
		boolean camp = "camp".equals(h[0].kind);   // the Wandering Wind's home is a great camp, not a walled sect
		if (!waitFor(ctx, server, s -> camp ? !home(s, id).zones.isEmpty() : home(s, id).staffed == 2 && com.myriadthunder.world.SectBuild.sample(home(s, id), 0) != null && !home(s, id).zones.isEmpty(), 20 * 150)) {
			String st = (String) server.<String, RuntimeException>computeOnServer(s -> "staffed " + home(s, id).staffed + ", zones " + home(s, id).zones.size() + ", sampled " + (com.myriadthunder.world.SectBuild.sample(home(s, id), 0) != null));
			finding("the sect was not drawn and staffed in 150 s (%s)", st);
			return;
		}
		int[] gate = camp ? null : server.computeOnServer(s -> post(s, id, "gate", true));
		if (gate == null && !camp) { finding("no gate guard keeps a post"); gate = new int[]{h[0].x, h[0].y, h[0].z}; }
		if (!camp) {
			go(ctx, server, gate[0], gate[1], gate[2] + 2);
			waitFor(ctx, server, s -> npc(s, id, "gate", 0) != null, 200);
		}

		// the entry condition as the game states it, then met as a player would meet it
		String why = (String) server.<String, RuntimeException>computeOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); String w = Rules.canJoin(c, Rules.derive(c), S); return w == null ? "" : Lang.plain(w); });
		if (!why.isEmpty()) {
			say("entry condition stated: %s", why);
			if (why.contains(Lang.NS) || why.contains("%")) finding("the entry condition's words are broken: %s", why);
			server.runOnServer(s -> {
				Cultivator c = ServerLogic.get(pl(s));
				switch (id) {
					case "bloodmoon" -> c.killsAbove = com.myriadthunder.core.Sects.BLOOD_KILLS;
					case "poison" -> c.alchLvl = Math.max(c.alchLvl, com.myriadthunder.core.Sects.POISON_ALCH);
					case "soul" -> c.taiji = com.myriadthunder.core.Sects.SOUL_TAIJI - 1;
					case "wind" -> c.noSectSec = com.myriadthunder.core.Sects.WIND_SEC + 1;
					case "taijisword" -> c.taijiHeldSec = com.myriadthunder.core.Sects.TAIJI_SEC + 1;
					case "phoenix" -> c.root = new ArrayList<>(List.of(Data.Element.FIRE.name()));
					default -> {}
				}
			});
			String still = (String) server.<String, RuntimeException>computeOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); String w = Rules.canJoin(c, Rules.derive(c), S); return w == null ? "" : Lang.plain(w); });
			if (!still.isEmpty()) { finding("the entry condition is met and still refused: %s", still); return; }
		}

		// the gate guard reads an unread root
		SectLife.Talk t = camp ? null : server.computeOnServer(s -> talkTo(s, id, "gate", 0));
		if (camp) say("a camp: no gate, the captain reads the root and takes disciples");
		else if (t == null) { finding("no gate guard to speak to by the gate"); }
		else {
			String b = bad(t);
			if (b != null) finding("the gate guard's talk: %s", b);
			say("gate guard: %s", labels(t));
			String took = server.computeOnServer(s -> choose(s, talkTo(s, id, "gate", 0), "measured"));
			boolean read = server.computeOnServer(s -> !Entry.unread(ServerLogic.get(pl(s))));
			if (took == null || !read) finding("the gate guard did not read an unread root (chose %s)", took);
		}
		String exRole = camp ? "captain" : "examiner";
		// the examiner, by the reading
		int[] ex = camp ? new int[]{h[0].x, h[0].y, h[0].z} : server.computeOnServer(s -> post(s, id, exRole, false));
		if (ex == null) { finding("no examiner keeps a post"); return; }
		go(ctx, server, ex[0], ex[1], ex[2] + 2);
		if (!waitFor(ctx, server, s -> npc(s, id, exRole, 0) != null, 300)) { finding("the examiner is not at their post"); return; }
		boolean stuckAtGate = server.computeOnServer(s -> {
			ServerPlayer p = pl(s);
			return Access.mayPassAt(p, ServerLogic.get(p), Rules.derive(ServerLogic.get(p)), home(s, id), p.getBlockX(), p.getBlockY(), p.getBlockZ()) != null;
		});
		if (stuckAtGate) finding("a read stranger may not stand by the examiner");
		for (int round = 0; round < 4; round++) {
			SectLife.Talk e = server.computeOnServer(s -> talkTo(s, id, exRole, 0));
			if (e == null) { finding("the examiner will not talk"); return; }
			String b = bad(e);
			if (b != null) finding("the examiner's talk: %s", b);
			say("examiner: %s", labels(e));
			String took = server.computeOnServer(s -> choose(s, talkTo(s, id, exRole, 0), "inner disciple", "core disciple", "menial", "take the test", "without the test", "measured"));
			say("chose: %s", took);
			if (took == null) break;
			if (took.toLowerCase(Locale.ROOT).contains("menial")) {
				server.runOnServer(s -> ServerLogic.get(pl(s)).choreSecs = Entry.CHORES * Entry.CHORE_SECONDS);   // the three tasks, done
				continue;
			}
			if (took.toLowerCase(Locale.ROOT).contains("test")) {
				if ("combat".equals(S.test())) { if (!winFight(ctx, server)) finding("the combat test set no foe to fight"); }
				else if ("alchemy".equals(S.test())) {
					server.runOnServer(s -> ServerLogic.get(pl(s)).alchLvl = Math.max(3, ServerLogic.get(pl(s)).alchLvl));
					server.computeOnServer(s -> choose(s, talkTo(s, id, exRole, 0), "take the test"));
				}
			}
			ctx.waitTicks(10);
			if (server.computeOnServer(s -> id.equals(ServerLogic.get(pl(s)).sect))) break;
		}
		String reading = server.computeOnServer(s -> Entry.unread(ServerLogic.get(pl(s))) ? "unread" : Entry.GRADES[Entry.reading(ServerLogic.get(pl(s)), S)]);
		say("the reading for %s: %s", S.name(), reading);
		String joined = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); return c.sect == null ? "" : Data.RANKS[c.rank].name(); });
		if (joined.isEmpty()) { finding("could not join by the examiner's menus"); return; }
		say("joined as %s", joined);

		member(ctx, server, id);
	}

	/** A sect's zones: an allowed one keeps you there, a closed one shows you out (never trapped). */
	static void zones(ClientGameTestContext ctx, TestServerContext server, String id) {
		List<int[]> zones = server.computeOnServer(s -> {
			List<int[]> l = new ArrayList<>();
			for (WorldData.Zone z : home(s, id).zones) l.add(new int[]{z.cx(), z.y0, z.cz(), z.minRank});
			return l;
		});
		int tried = 0, kept = 0, shown = 0;
		for (int k = 0; k < zones.size() && tried < 14; k += Math.max(1, zones.size() / 14)) {
			int[] z = zones.get(k);
			tried++;
			go(ctx, server, z[0], z[1] + 1, z[2]);
			String at = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerPlayer p = pl(s);
				Cultivator c = ServerLogic.get(p);
				WorldData.Zone zn = home(s, id).zoneAt(p.getBlockX(), p.getBlockY(), p.getBlockZ());
				String r = Access.mayPassAt(p, c, Rules.derive(c), home(s, id), p.getBlockX(), p.getBlockY(), p.getBlockZ());
				return (zn == null ? "-" : zn.name) + "|" + (r == null ? "" : Lang.plain(r)) + "|" + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
			});
			String[] a = at.split("\\|", 3);
			if (a[1].isEmpty()) {
				ctx.waitTicks(30);
				boolean still = server.computeOnServer(s -> { ServerPlayer p = pl(s); return Math.abs(p.getBlockX() - Integer.parseInt(a[2].split(" ")[0])) <= 2 && Math.abs(p.getBlockZ() - Integer.parseInt(a[2].split(" ")[2])) <= 2; });
				if (still) kept++; else finding("an allowed place (%s at %s) pushed the player away", a[0], a[2]);
			} else {
				boolean out = waitFor(ctx, server, s -> {
					ServerPlayer p = pl(s);
					Cultivator c = ServerLogic.get(p);
					return Access.mayPassAt(p, c, Rules.derive(c), home(s, id), p.getBlockX(), p.getBlockY(), p.getBlockZ()) == null;
				}, 20 * (com.myriadthunder.world.Access.ESCORT_SECONDS + 8));
				if (out) shown++; else finding("trapped in a closed place (%s at %s): %s", a[0], a[2], a[1]);
			}
		}
		say("zones tried %d: %d kept the player, %d showed a stranger to the place out", tried, kept, shown);

	}

	/** As a member: everyone spoken to, every zone tried, the spy and the visitor, promotion asked. */
	static void member(ClientGameTestContext ctx, TestServerContext server, String id) {
		// everyone loaded near the heart, by the talk menus
		int[] heart = server.computeOnServer(s -> new int[]{home(s, id).x, home(s, id).y, home(s, id).z});
		String sweep = (String) server.<String, RuntimeException>computeOnServer(s -> {
			ServerPlayer p = pl(s);
			int n = 0, opts = 0;
			StringBuilder bads = new StringBuilder();
			for (Npc x : s.overworld().getEntitiesOfClass(Npc.class, new AABB(p.blockPosition()).inflate(160), y -> y.isAlive() && !y.temp)) {
				WorldData.Site ns = People.siteOf(x);
				if (ns == null) continue;
				try {
					ServerLogic.live(p).talk = null;
					SectLife.talk(p, x);
					SectLife.Talk t = ServerLogic.live(p).talk;
					n++;
					if (t == null) continue;
					opts += t.opts.size();
					String b = bad(t);
					if (b != null && bads.length() < 600) bads.append(People.memberOf(x) == null ? "?" : People.memberOf(x).role).append(": ").append(b).append("; ");
				} catch (RuntimeException e) { bads.append("fault speaking to a ").append(People.memberOf(x) == null ? "?" : People.memberOf(x).role).append(": ").append(e).append("; "); }
			}
			ServerLogic.live(p).talk = null;
			return n + "|" + opts + "|" + bads;
		});
		String[] sw = sweep.split("\\|", 3);
		say("spoke to %s people (%s options)", sw[0], sw[1]);
		if (sw.length > 2 && !sw[2].isEmpty()) finding("talk: %s", sw[2]);

		zones(ctx, server, id);

		// the spy and the visitor appear in this sect's own land
		go(ctx, server, heart[0], heart[1] + 1, heart[2]);
		for (SectEvents.Kind k : new SectEvents.Kind[]{SectEvents.Kind.SPY, SectEvents.Kind.VISITOR}) {
			String why = (String) server.<String, RuntimeException>computeOnServer(s -> { String w = SectEventRun.force(pl(s), k); return w == null ? "" : w; });
			if (!why.isEmpty()) { say("%s: %s", k, why); continue; }
			boolean came = waitFor(ctx, server, s -> SectEventRun.running(home(s, id).id) != null && SectEventRun.running(home(s, id).id).npc != null, 20 * 8);
			if (!came) {
				String st = (String) server.<String, RuntimeException>computeOnServer(s -> { SectEventRun.Run r = SectEventRun.running(home(s, id).id); return r == null ? "no run" : "over " + r.over + ", fails " + r.fails; });
				finding("the %s never appeared (%s)", k.name().toLowerCase(Locale.ROOT), st);
			}
			else say("%s appeared", k.name().toLowerCase(Locale.ROOT));
		}

		// 2.4.61: the sect's own features, as a new disciple finds them
		if (!"0".equals(System.getenv("MT_FEATURES"))) features(ctx, server, id);
		server.runOnServer(s -> Gates.abort(pl(s)));

		// the climb: each rank asked of an elder and won by its trial, to the leader's seat
		if ("0".equals(System.getenv("MT_CLIMB"))) return;
		climb(ctx, server, id);
		// the sect treasure, earned at Core Disciple
		com.myriadthunder.core.Sects.Sig sig = com.myriadthunder.core.Sects.of(id);
		if (sig != null) {
			boolean has = server.computeOnServer(s -> ServerLogic.get(pl(s)).treasures.contains(id) && com.myriadthunder.core.Sects.activeTreasure(ServerLogic.get(pl(s))) != null);
			if (!has) finding("the sect treasure (%s) was not earned at the top", sig.treasure());
			else say("the sect treasure %s is held and awake", sig.treasure());
		}
		// as one of the sect's highest, every place but a leader's own should keep them
		zones(ctx, server, id);
	}

	/** Rank by rank, as if the disciple had cultivated on to each: asked of an elder, won by its trial, up to the leader's seat. */
	static void climb(ClientGameTestContext ctx, TestServerContext server, String id) {
		for (int step = 0; step < 6; step++) {
			String need = (String) server.<String, RuntimeException>computeOnServer(s -> {
				Cultivator c = ServerLogic.get(pl(s));
				c.merit += 1e6; c.meritEarned += 1e6;
				int nx = Rules.nextRank(c);
				if (nx < 0 || nx > Data.RANK_GRAND) return "";
				Data.Rank R = Data.RANKS[nx];
				if (c.path().qi()) c.r = Math.max(c.r, R.minR());
				if (c.path().martial()) c.ms = Math.max(c.ms, R.minM() * 3);
				return R.name();
			});
			if (need.isEmpty()) break;
			int[] el = server.computeOnServer(s -> {
				Cultivator c = ServerLogic.get(pl(s));
				for (Roster.Member m : home(s, id).roster) if (!m.dead && m.rank >= Data.RANK_ELDER && m.rank < Data.RANK_LEADER && m.hasPost && m.rank > c.rank) return new int[]{m.px, m.py, m.pz};
				for (Roster.Member m : home(s, id).roster) if (!m.dead && m.rank >= Data.RANK_ELDER && m.hasPost) return new int[]{m.px, m.py, m.pz};
				return "camp".equals(home(s, id).kind) ? new int[]{home(s, id).x, home(s, id).y, home(s, id).z} : null;   // the camp's captain walks about
			});
			if (el == null) { finding("no elder keeps a post"); return; }
			go(ctx, server, el[0], el[1], el[2] + 2);
			waitFor(ctx, server, s -> npc(s, id, null, Data.RANK_ELDER) != null, 300);
			SectLife.Talk t = server.computeOnServer(s -> talkTo(s, id, null, Data.RANK_ELDER));
			if (t == null) { finding("no elder to speak to at their post"); return; }
			String b = bad(t);
			if (b != null) finding("the elder's talk: %s", b);
			String took = server.computeOnServer(s -> choose(s, talkTo(s, id, null, Data.RANK_ELDER), "ask to be made"));
			if (took == null) {
				String tip = "(no option)";
				for (SectLife.Talk.Opt o : t.opts) if (Lang.plain(o.label()).startsWith("Ask to be made")) tip = o.tip() == null ? "(no reason given)" : Lang.plain(o.tip());
				finding("promotion to %s is shut with the realm and contribution met: %s (menu: %s)", need, tip, labels(t));
				return;
			}
			ctx.waitTicks(20);
			String gate = server.computeOnServer(s -> { String g = Gates.gateName(pl(s)); return g == null ? "" : g; });
			String kind = gate;
			if (gate.toLowerCase(Locale.ROOT).contains("lightning") || gate.toLowerCase(Locale.ROOT).contains("storm")) {
				// the storm: step aside from each spark, as a player would, a few blocks about where it began
				double[] o = server.computeOnServer(s -> new double[]{pl(s).getX(), pl(s).getY(), pl(s).getZ()});
				for (int k = 0; k < com.myriadthunder.core.Trials.STORM_SECONDS + 15 && server.computeOnServer(s -> Gates.gateName(pl(s)) != null); k++) {
					final int kk = k;
					server.runOnServer(s -> {
						ServerPlayer p = pl(s);
						double a = kk * 2.4;
						int[] f = footing(s.overworld(), (int) Math.floor(o[0] + 3 * Math.cos(a)), (int) Math.floor(o[1]), (int) Math.floor(o[2] + 3 * Math.sin(a)));
						p.connection.teleport(f[0] + 0.5, f[1], f[2] + 0.5, p.getYRot(), p.getXRot());
						p.resetFallDistance();
					});
					ctx.waitTicks(20);
				}
			} else {
				for (int f = 0; f < 6 && !gate.isEmpty() && winFight(ctx, server); f++) {
					ctx.waitTicks(60);
					gate = server.computeOnServer(s -> { String g = Gates.gateName(pl(s)); return g == null ? "" : g; });
				}
			}
			ctx.waitTicks(20);
			String rank = server.computeOnServer(s -> Data.RANKS[ServerLogic.get(pl(s)).rank].name());
			say("asked to be made %s: %s; now %s", need, kind.isEmpty() ? "no trial" : kind, rank);
			server.runOnServer(s -> Gates.abort(pl(s)));
			if (!rank.equals(need)) { finding("asked for %s and won the trial (%s), still %s", need, kind.isEmpty() ? "none" : kind, rank); return; }
		}
		// the leader's seat
		String lead = server.computeOnServer(s -> {
			for (Roster.Member m : home(s, id).roster) if (!m.dead && m.rank == Data.RANK_LEADER && m.hasPost) return m.px + " " + m.py + " " + m.pz;
			return "";
		});
		if (lead.isEmpty()) { say("no sect leader keeps a post (a camp or a sect without a seat)"); return; }
		String[] q = lead.split(" ");
		server.runOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); Data.Rank R = Data.RANKS[Data.RANK_LEADER]; c.meritEarned += R.merit(); if (c.path().qi()) c.r = Math.max(c.r, R.minR()); if (c.path().martial()) c.ms = Math.max(c.ms, R.minM() * 3); });
		go(ctx, server, Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]) + 2);
		waitFor(ctx, server, s -> npc(s, id, "leader", 0) != null, 300);
		String took = server.computeOnServer(s -> choose(s, talkTo(s, id, "leader", 0), "challenge for the leader"));
		if (took == null) {
			String menu = server.computeOnServer(s -> labels(talkTo(s, id, "leader", 0)));
			finding("a grand elder may not challenge for the seat: %s", menu);
			return;
		}
		for (int f = 0; f < 3 && winFight(ctx, server); f++) ctx.waitTicks(40);
		ctx.waitTicks(20);
		String rank = server.computeOnServer(s -> Data.RANKS[ServerLogic.get(pl(s)).rank].name());
		say("challenged for the seat: now %s", rank);
		if (!rank.equals(Data.RANKS[Data.RANK_LEADER].name())) finding("won the challenge for the seat and is still %s", rank);
		server.runOnServer(s -> Gates.abort(pl(s)));
	}

	/* ------------------------------------------------------------------ the sect's own features (2.4.61) */

	/** Every station block in the sect's buildings (zones of a building's size), by kind; also its pill furnaces and trial pillars. */
	static Map<String, int[]> stations(MinecraftServer s, String id) {
		Map<String, int[]> out = new LinkedHashMap<>();
		ServerLevel lv = s.overworld();
		Map<net.minecraft.world.level.block.Block, String> want = new java.util.HashMap<>();
		for (Map.Entry<String, net.minecraft.world.level.block.Block> e : com.myriadthunder.Wares.STATION.entrySet()) want.put(e.getValue(), e.getKey());
		want.put(com.myriadthunder.ModContent.PILL_FURNACE, "pill_furnace");
		want.put(com.myriadthunder.V6Wares.BODY_TRIAL_PILLAR, "trial_pillar");
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (WorldData.Zone z : home(s, id).zones) {
			if (z.volume() > 400_000) continue;
			for (int x = z.x0; x <= z.x1; x++) for (int zz = z.z0; zz <= z.z1; zz++) for (int y = z.y0; y <= z.y1; y++) {
				String k = want.get(lv.getBlockState(q.set(x, y, zz)).getBlock());
				if (k != null) out.putIfAbsent(k, new int[]{x, y, zz});
				// a library floor's shelf: the first bookcase on each floor
				BlockState bs = lv.getBlockState(q);
				if (z.name.startsWith("library") && (bs.is(net.minecraft.world.level.block.Blocks.BOOKSHELF) || bs.is(net.minecraft.world.level.block.Blocks.LECTERN) && !bs.getValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK))) out.putIfAbsent("shelf:" + z.name, new int[]{x, y, zz});
				if (z.name.startsWith("alchemy") && com.myriadthunder.ServerLogic.alchemyFurnace(lv, q)) out.putIfAbsent("alchemy_furnace", new int[]{x, y, zz});
				String yard = com.myriadthunder.SectUse.yardStation(q, bs);
				if (yard != null) out.putIfAbsent(yard.equals("sword_grave") ? "cemetery_blade" : "abyss_lantern", new int[]{x, y, zz});
			}
		}
		return out;
	}

	/** Stand beside a block and use it as a station. */
	static SectLife.Talk useStation(MinecraftServer s, int[] at, String kind) {
		ServerPlayer p = pl(s);
		ServerLogic.live(p).talk = null;
		SectLife.station(p, new BlockPos(at[0], at[1], at[2]), kind);
		return ServerLogic.live(p).talk;
	}

	static String label(String key) { return Lang.plain(Lang.k(Lang.NS + key)); }

	/** As a new disciple: the signature method, every station, the mission board, a master and their errand, the library, the day's duty, the sect's mechanic. */
	static void features(ClientGameTestContext ctx, TestServerContext server, String id) {
		boolean calm = "1".equals(System.getenv("MT_PEACEFUL"));
		boolean camp = server.computeOnServer(s -> "camp".equals(home(s, id).kind));
		com.myriadthunder.core.Sects.Sig sig = com.myriadthunder.core.Sects.of(id);
		if (sig != null) {
			boolean held = server.computeOnServer(s -> ServerLogic.get(pl(s)).methods.known.containsKey(sig.methodId()));
			if (!held) finding("the signature method (%s) was not given on joining", sig.method());
			else say("the signature method %s was given", sig.method());
		}
		server.runOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); c.merit += 5000; c.meritEarned += 5000; });

		// the stations, found where the sect's buildings stand (each building's land drawn first: a chunk is drawn once it is loaded near a player)
		List<int[]> unbuilt = server.computeOnServer(s -> {
			List<int[]> l = new ArrayList<>();
			java.util.Set<Long> seen = new java.util.HashSet<>();
			for (WorldData.Zone z : home(s, id).zones) {
				if (z.volume() > 400_000) continue;
				long k = net.minecraft.world.level.ChunkPos.pack(z.cx() >> 4, z.cz() >> 4);
				if (!home(s, id).isBuilt(k) && seen.add(k)) l.add(new int[]{z.cx(), z.y0, z.cz()});
			}
			return l;
		});
		for (int[] u : unbuilt) {
			go(ctx, server, u[0], u[1], u[2]);
			waitFor(ctx, server, s -> home(s, id).isBuilt(net.minecraft.world.level.ChunkPos.pack(u[0] >> 4, u[2] >> 4)), 20 * 20);
		}
		if (!unbuilt.isEmpty()) ctx.waitTicks(100);
		Map<String, int[]> st = server.computeOnServer(s -> stations(s, id));
		say("stations: %s", String.join(", ", st.keySet()));
		if (!camp && !st.containsKey("mission_board")) say("no mission board: the mission steward posts the missions");

		// the mission board: every posting taken and given up, then one handed in
		int[] board = st.get("mission_board");
		if (board != null) go(ctx, server, board[0], board[1], board[2] + 1);
		else {
			int[] mp = camp ? null : server.computeOnServer(s -> post(s, id, "mission", false));
			if (mp != null) go(ctx, server, mp[0], mp[1], mp[2] + 2);
		}
		java.util.function.Function<MinecraftServer, SectLife.Talk> openBoard = s -> {
			if (board != null) return useStation(s, board, "mission_board");
			ServerPlayer p = pl(s);
			ServerLogic.live(p).talk = null;
			SectLife.missions(p);
			return ServerLogic.live(p).talk;
		};
		SectLife.Talk bt = server.computeOnServer(openBoard::apply);
		if (bt == null) finding("the mission board showed nothing");
		else {
			String b = bad(bt);
			if (b != null) finding("the mission board: %s", b);
			say("board: %s", labels(bt));
			// each posting in turn (the board drops a posting once taken today, so each pass takes the first not yet tried)
			java.util.Set<String> tried = new java.util.HashSet<>();
			for (int pass = 0; pass < 10; pass++) {
				String held = (String) server.<String, RuntimeException>computeOnServer(s -> {
					ServerPlayer p = pl(s);
					SectLife.Talk t = openBoard.apply(s);
					int ii = -1;
					for (int i = 0; t != null && i < t.opts.size(); i++) {
						if (!t.opts.get(i).active() || t.notes.get(i) == null) continue;   // the postings carry their band as a note
						if (tried.add(Lang.plain(t.opts.get(i).label()))) { ii = i; break; }
					}
					if (ii < 0) return "";
					ServerLogic.live(p).talk = t;
					SectLife.answer(p, ii);
					Cultivator c = ServerLogic.get(p);
					if (c.mission == null) return "taking " + Lang.plain(t.opts.get(ii).label()) + " gave no mission";
					SectLife.Talk h = openBoard.apply(s);
					String bb = bad(h);
					String kind = c.mission.kind;
					String gave = choose(s, h, label("mis.board.giveup"), "give the mission up");
					if (gave == null) return "taken " + kind + " but no way to give it up: " + labels(h);
					if (c.mission != null) return "gave up " + kind + " and still hold it";
					return bb == null ? "ok " + kind : kind + ": " + bb;
				});
				if (held.isEmpty()) break;
				if (!held.startsWith("ok")) finding("a posting: %s", held);
				else say("posting %s taken and given up", held.substring(3));
				ctx.waitTicks(10);
				server.runOnServer(s -> com.myriadthunder.world.Missions.clear());
			}
			// one handed in, done
			String paid = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerPlayer p = pl(s);
				SectLife.Talk t = openBoard.apply(s);
				for (int i = 0; t != null && i < t.opts.size(); i++) if (t.opts.get(i).active() && t.notes.get(i) != null) {
					ServerLogic.live(p).talk = t;
					SectLife.answer(p, i);
					Cultivator c = ServerLogic.get(p);
					if (c.mission == null) return "no mission";
					c.mission.have = c.mission.need;
					double before = c.merit;
					String k = c.mission.kind;
					String took = choose(s, openBoard.apply(s), label("mis.board.handin"));
					if (took == null) return "no hand-in option for " + k;
					return c.mission == null && c.merit > before ? "ok " + k + " +" + Math.round(c.merit - before) : "handed in " + k + ": still held " + (c.mission != null) + ", paid " + Math.round(c.merit - before);
				}
				return "none open";
			});
			if (paid.startsWith("ok")) say("a mission handed in: %s", paid.substring(3));
			else if (!paid.equals("none open")) finding("handing in: %s", paid);
			server.runOnServer(s -> com.myriadthunder.world.Missions.clear());
		}

		// the stations a disciple may use
		for (String k0 : new String[]{"ancestral_tablet", "trial_stele", "sect_vault", "sword_grave", "seal_stone", "cemetery_blade", "abyss_lantern"}) {
			int[] at = st.get(k0);
			boolean yard = k0.equals("cemetery_blade") || k0.equals("abyss_lantern");
			String k = k0.equals("cemetery_blade") ? "sword_grave" : k0.equals("abyss_lantern") ? "seal_stone" : k0;
			if (at == null) continue;
			go(ctx, server, at[0], at[1], at[2] + 1);
			if (k.equals("sect_vault")) server.runOnServer(s -> ServerLogic.get(pl(s)).tokens = Math.max(1, ServerLogic.get(pl(s)).tokens));
			if (k.equals("sword_grave")) server.runOnServer(s -> ServerLogic.get(pl(s)).pagoda = Math.max(3, ServerLogic.get(pl(s)).pagoda));
			String r = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerPlayer p = pl(s);
				Cultivator c = ServerLogic.get(p);
				int inv = p.getInventory().getContainerSize();
				int items = 0;
				for (int i = 0; i < inv; i++) items += p.getInventory().getItem(i).getCount();
				SectLife.Talk t;
				try {
					if (yard) {
						ServerLogic.live(p).talk = null;
						BlockPos bp = new BlockPos(at[0], at[1], at[2]);
						com.myriadthunder.SectUse.useBlock(p, s.overworld(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(bp), Direction.UP, bp, false));
						t = ServerLogic.live(p).talk;
					} else t = useStation(s, at, k);
				} catch (RuntimeException e) { return "fault: " + e; }
				String b = bad(t);
				if (b != null) return b;
				switch (k) {
					case "ancestral_tablet" -> { return c.blessLeft > 0 ? "ok blessed" : "no blessing"; }
					case "sect_vault" -> {
						if (t == null) return "no vault talk";
						int tok = c.tokens;
						String took = choose(s, t, " x ");
						if (took == null) return "nothing to take: " + labels(t);
						int after = 0;
						for (int i = 0; i < inv; i++) after += p.getInventory().getItem(i).getCount();
						return c.tokens == tok - 1 && after > items ? "ok took " + took : "took " + took + ": tokens " + tok + " to " + c.tokens + ", items " + items + " to " + after;
					}
					case "sword_grave" -> { return c.inherited ? "ok a blade" : "no blade at pagoda 3"; }
					case "trial_stele" -> { return t != null && choose(s, t, "enter floor") != null ? "ok entered" : "no floor to enter: " + labels(t); }
					case "seal_stone" -> { return t != null && t.title != null ? "ok the seal: " + labels(t) : "the seal showed nothing"; }
					default -> { return "ok used"; }
				}
			});
			if (k.equals("trial_stele") && r.startsWith("ok")) {
				winFight(ctx, server);
				int fl = server.computeOnServer(s -> ServerLogic.get(pl(s)).pagoda);
				if (fl < 1) finding("the trial pagoda's first floor won and not remembered");
				server.runOnServer(s -> Gates.abort(pl(s)));
			}
			if (r.startsWith("ok")) say("%s: %s", k0, r.substring(3));
			else finding("%s: %s", k0, r);
		}

		// a master: the first elder who will take a disciple (a master takes core disciples, so the rank is lent for this)
		int rank0 = server.computeOnServer(s -> ServerLogic.get(pl(s)).rank);
		server.runOnServer(s -> ServerLogic.get(pl(s)).rank = Math.max(Data.RANK_CORE, ServerLogic.get(pl(s)).rank));
		String mres = (String) server.<String, RuntimeException>computeOnServer(s -> {
			StringBuilder why = new StringBuilder();
			for (Roster.Member m : home(s, id).roster) {
				if (m.dead || m.rank < Data.RANK_ELDER || m.rank >= Data.RANK_LEADER || !m.hasPost) continue;
				Npc n = People.bodyOf(home(s, id), m);
				if (n == null) continue;
				SectLife.Talk t = talkWith(s, n);
				String b = bad(t);
				if (b != null) return "bad " + b;
				for (SectLife.Talk.Opt o : t.opts) if (Lang.plain(o.label()).equals(label("master.offer")) && !o.active() && why.length() < 300) why.append(o.tip() == null ? "?" : Lang.plain(o.tip())).append("; ");
				if (choose(s, t, label("master.offer")) != null && ServerLogic.get(pl(s)).master != null) return "ok " + People.title(home(s, id), m);
			}
			return "none would: " + why;
		});
		if (mres.startsWith("ok")) say("taken as the personal disciple of %s", mres.substring(3));
		else if (mres.startsWith("bad")) finding("an elder's talk: %s", mres.substring(4));
		else say("no master took a new disciple: %s", mres);

		// the master's errand
		if (mres.startsWith("ok")) {
			String er = (String) server.<String, RuntimeException>computeOnServer(s -> {
				Cultivator c = ServerLogic.get(pl(s));
				int hash = c.master.lastIndexOf('#');
				int mid = Integer.parseInt(c.master.substring(hash + 1));
				Roster.Member m = null;
				for (Roster.Member r : home(s, id).roster) if (r.id == mid) m = r;
				Npc n = m == null ? null : People.bodyOf(home(s, id), m);
				if (n == null) return "the master has no body";
				SectLife.Talk t = talkWith(s, n);
				if (choose(s, t, label("mis.ask")) == null) return "no errand offered: " + labels(t);
				if (c.mission == null) return "asked for a task and was given none";
				String k = c.mission.kind;
				SectLife.Talk h = talkWith(s, n);
				String b = bad(h);
				if (b != null) return k + ": " + b;
				if (choose(s, h, label("mis.giveup.personal")) == null || c.mission != null) return "could not give up the errand " + k + ": " + labels(h);
				return "ok " + k;
			});
			if (er.startsWith("ok")) say("the master's errand: %s, given up", er.substring(3));
			else finding("the master's errand: %s", er);
			server.runOnServer(s -> com.myriadthunder.world.Missions.clear());
			server.runOnServer(s -> { com.myriadthunder.world.SectMasters.release(pl(s)); com.myriadthunder.core.Halls.leave(ServerLogic.get(pl(s))); });
		}
		server.runOnServer(s -> ServerLogic.get(pl(s)).rank = rank0);

		// the library: the floor of one's own rank, a canon copied and read
		String floor = server.computeOnServer(s -> {
			for (WorldData.Zone z : home(s, id).zones) if (z.name.startsWith("library") && (z.minRank <= ServerLogic.get(pl(s)).rank)) return z.name;
			return "";
		});
		int[] shelf = floor.isEmpty() ? null : st.get("shelf:" + floor);
		if (camp) say("no library: a camp");
		else if (shelf == null) {
			int[] lz = server.computeOnServer(s -> { WorldData.Zone z = home(s, id).zone("library0"); return z == null ? null : new int[]{z.cx(), z.y0, z.cz()}; });
			if (lz != null) { go(ctx, server, lz[0], lz[1], lz[2]); ctx.waitTicks(400); }
			String near = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				StringBuilder b = new StringBuilder();
				for (WorldData.Zone z : home(s, id).zones) {
					if (!z.name.startsWith("library")) continue;
					int n = 0, nx = 0, ny = 0, nz = 0;
					for (int x = z.x0 - 12; x <= z.x1 + 12; x++) for (int zz = z.z0 - 12; zz <= z.z1 + 12; zz++) for (int y = z.y0 - 6; y <= z.y1 + 6; y++)
						if (lv.getBlockState(new BlockPos(x, y, zz)).is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) { n++; nx = x; ny = y; nz = zz; }
					b.append(z.name).append(" box ").append(z.x0).append(",").append(z.y0).append(",").append(z.z0).append(" to ").append(z.x1).append(",").append(z.y1).append(",").append(z.z1)
						.append(": ").append(n).append(" bookcases near, last at ").append(nx).append(",").append(ny).append(",").append(nz).append("; ");
				}
				WorldData.Zone z0 = home(s, id).zone("library0");
				if (z0 != null) {
					Map<String, Integer> hist = new java.util.TreeMap<>();
					for (int x = z0.x0; x <= z0.x1; x++) for (int zz = z0.z0; zz <= z0.z1; zz++) for (int y = z0.y0; y <= z0.y1; y++) hist.merge(lv.getBlockState(new BlockPos(x, y, zz)).getBlock().getDescriptionId().replace("block.minecraft.", ""), 1, Integer::sum);
					b.append("library0 holds ").append(hist).append("; ");
				}
				if (z0 != null) {
					int best = Integer.MAX_VALUE; String at = "none";
					for (int x = z0.x0 - 64; x <= z0.x1 + 64; x++) for (int zz = z0.z0 - 64; zz <= z0.z1 + 64; zz++) for (int y = z0.y0 - 50; y <= z0.y0 + 30; y++) {
						if (!lv.getBlockState(new BlockPos(x, y, zz)).is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) continue;
						int dd = Math.abs(x - z0.cx()) + Math.abs(zz - z0.cz()) + Math.abs(y - z0.y0);
						if (dd < best) { best = dd; WorldData.Zone in = home(s, id).zoneAt(x, y, zz); if (in == null) in = home(s, id).zoneAt(x, y + 1, zz); at = x + "," + y + "," + zz + " in " + (in == null ? "no zone" : in.name); }
					}
					b.append("nearest bookcase ").append(at).append("; ");
				}
				com.myriadthunder.world.Blueprint bp = com.myriadthunder.world.Sites.planSoon(home(s, id));
				if (bp != null && z0 != null) {
					int pl = 0;
					for (int x = z0.x0; x <= z0.x1; x++) for (int zz = z0.z0; zz <= z0.z1; zz++) for (int y = z0.y0 - 2; y <= z0.y1; y++) {
						BlockState ps = bp.get(x - bp.ox, y - bp.oy, zz - bp.oz);
						if (ps != null && ps.is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) pl++;
					}
					b.append("plan bookcases in library0 ").append(pl).append("; plan v ").append(bp.v).append("; ");
					for (com.myriadthunder.world.BlueprintStyle.Building bd : bp.buildings) if (bd.id.contains("library")) b.append("building ").append(bd.id).append(" at ").append(bp.ox + bd.ax).append(",").append(bp.oy + bd.y).append(",").append(bp.oz + bd.az).append(" to ").append(bp.ox + bd.bx).append(",").append(bp.oz + bd.bz).append("; ");
				}
				if (z0 != null) {
					long k = net.minecraft.world.level.ChunkPos.pack(z0.cx() >> 4, z0.cz() >> 4);
					b.append("library chunk built ").append(home(s, id).isBuilt(k)).append(", loaded ").append(lv.getChunkSource().getChunkNow(z0.cx() >> 4, z0.cz() >> 4) != null).append("; ");
					b.append(String.join(" | ", com.myriadthunder.world.Sites.report(lv, home(s, id), pl(s)))).append("; ");
				}
				int[] lp = post(s, id, "library", false);
				return b + (lp == null ? "no librarian post" : "librarian at " + lp[0] + "," + lp[1] + "," + lp[2]);
			});
			finding("no shelf found on a library floor open to an outer disciple (%s): %s", floor.isEmpty() ? "no library zone" : floor, near);
		}
		else {
			go(ctx, server, shelf[0], shelf[1], shelf[2] + 1);
			String lib = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerPlayer p = pl(s);
				ServerLogic.live(p).talk = null;
				com.myriadthunder.world.ScripturePavilion.shelfAt(p, new BlockPos(shelf[0], shelf[1], shelf[2]));
				SectLife.Talk t = ServerLogic.live(p).talk;
				if (t == null) return "the shelf showed nothing";
				String b = bad(t);
				if (b != null) return b;
				String took = choose(s, t, "copy the");
				return took == null ? "nothing to copy: " + labels(t) : "ok " + took;
			});
			if (!lib.startsWith("ok")) finding("the library: %s", lib);
			else {
				say("library: %s", lib.substring(3));
				boolean slip = waitFor(ctx, server, s -> com.myriadthunder.world.ScripturePavilion.copying(pl(s)) == null, 20 * 200);
				String read = (String) server.<String, RuntimeException>computeOnServer(s -> {
					ServerPlayer p = pl(s);
					for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
						net.minecraft.world.item.ItemStack it = p.getInventory().getItem(i);
						if (com.myriadthunder.ModContent.slipOf(it) == null) continue;
						int known = ServerLogic.get(p).methods.known.size();
						boolean used = com.myriadthunder.world.ScripturePavilion.read(p, it);
						return used && ServerLogic.get(p).methods.known.size() > known ? "ok" : "the slip would not be read";
					}
					return "no slip after copying";
				});
				if (!slip || !read.equals("ok")) finding("the library copy: %s", slip ? read : "still copying after 200 s");
				else say("the slip was copied and read");
			}
		}

		// the day's duty: the chores or the night watch, done in its place
		if (!camp) {
			String plan = (String) server.<String, RuntimeException>computeOnServer(s -> {
				ServerPlayer p = pl(s);
				long day = com.myriadthunder.world.Schedule.day(s.overworld().getOverworldClockTime());
				for (long d = day; d < day + 3; d++) {
					com.myriadthunder.core.Duties.Duty du = com.myriadthunder.core.Duties.of(d, p.getUUID().hashCode(), ServerLogic.get(p).rank);
					if (du != com.myriadthunder.core.Duties.Duty.NONE) return d + " " + du.name();
				}
				return "";
			});
			boolean low = server.computeOnServer(s -> ServerLogic.get(pl(s)).rank < Data.RANK_CORE);
			if (plan.isEmpty()) { if (low) finding("no duty for a disciple below core in three days"); else say("no duty: a core disciple keeps none"); }
			else {
				long d = Long.parseLong(plan.split(" ")[0]);
				boolean chores = plan.endsWith("CHORES");
				server.runCommand("time set " + (d * 24000 + (chores ? com.myriadthunder.core.Duties.CHORES_FROM : com.myriadthunder.core.Duties.WATCH_FROM) + 200));
				int[] at = server.computeOnServer(s -> {
					if (chores) for (WorldData.Zone z : home(s, id).zones) if (z.name.startsWith("dining") || z.name.startsWith("pens")) return new int[]{z.cx(), z.y0, z.cz()};
					return post(s, id, chores ? "farmer" : "gate", false);
				});
				if (at == null) finding("no place for the %s", chores ? "chores" : "night watch");
				else {
					go(ctx, server, at[0], at[1], at[2] + (chores ? 0 : 2));
					server.runOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); c.dutyDay = d; c.dutySecs = com.myriadthunder.core.Duties.NEED_SECONDS - 4; c.dutyDone = false; });
					boolean done = waitFor(ctx, server, s -> com.myriadthunder.core.Duties.done(ServerLogic.get(pl(s)), d), 20 * 12);
					if (!done) finding("the %s were not counted in their place", chores ? "chores" : "night watch");
					else say("the %s were done and paid", chores ? "chores" : "night watch");
				}
				server.runCommand("time set " + (d * 24000 + 1000));
			}
		}

		// the sect's own mechanic, where it is used in play
		mechanic(ctx, server, id, st, calm);
	}

	static void mechanic(ClientGameTestContext ctx, TestServerContext server, String id, Map<String, int[]> st, boolean calm) {
		switch (id) {
			case "thunder", "bloodmoon" -> {
				if (calm) return;
				int[] heart = server.computeOnServer(s -> new int[]{pl(s).getBlockX(), pl(s).getBlockY(), pl(s).getBlockZ()});
				String r = (String) server.<String, RuntimeException>computeOnServer(s -> {
					ServerPlayer p = pl(s);
					Cultivator c = ServerLogic.get(p);
					double debt = c.bloodDebt;
					int charges = c.stormCharges;
					for (int i = 0; i < com.myriadthunder.core.Sects.STORM_KILLS; i++) {
						net.minecraft.world.entity.monster.zombie.Zombie z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
						if (z == null) return "no zombie";
						z.setPos(heart[0] + 2.5, heart[1], heart[2] + 0.5);
						s.overworld().addFreshEntity(z);
						z.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e6f);
					}
					return "thunder".equals(id) ? (c.stormCharges > charges ? "ok charges " + c.stormCharges : "no storm charge after " + com.myriadthunder.core.Sects.STORM_KILLS + " kills (" + c.stormKills + " counted)")
						: (c.bloodDebt > debt ? "ok debt " + c.bloodDebt : "no blood debt after kills");
				});
				if (r.startsWith("ok")) say("mechanic: %s", r.substring(3)); else finding("the sect's mechanic: %s", r);
			}
			case "verdant" -> {
				int herbs0 = server.computeOnServer(s -> { ServerLogic.get(pl(s)).gardenSec = com.myriadthunder.core.Sects.GARDEN_SEC - 2; return 0; });
				boolean grew = waitFor(ctx, server, s -> ServerLogic.get(pl(s)).gardenSec < com.myriadthunder.core.Sects.GARDEN_SEC - 2, 20 * 6);
				if (grew) say("mechanic: the spirit garden grew a herb"); else finding("the spirit garden grew nothing in 20 minutes");
			}
			case "cauldron" -> {
				int[] f = st.get("pill_furnace") != null ? st.get("pill_furnace") : st.get("alchemy_furnace");
				if (f == null) { finding("Pill Refinement needs a pill furnace, and none stands in the grounds"); return; }
				go(ctx, server, f[0], f[1], f[2] + 1);
				String r = (String) server.<String, RuntimeException>computeOnServer(s -> {
					ServerPlayer p = pl(s);
					Data.Recipe rc = Data.RECIPES.values().iterator().next();
					p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.myriadthunder.ModContent.pill(rc, 0).copyWithCount(3));
					p.setShiftKeyDown(true);
					com.myriadthunder.SectUse.useBlock(p, s.overworld(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(new BlockPos(f[0], f[1], f[2])), Direction.UP, new BlockPos(f[0], f[1], f[2]), false));
					p.setShiftKeyDown(false);
					for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (com.myriadthunder.ModContent.grade(p.getInventory().getItem(i)) == 1) return "ok a finer pill";
					return "three pills in hand, refined to nothing";
				});
				if (r.startsWith("ok")) say("mechanic: %s", r.substring(3)); else finding("Pill Refinement: %s", r);
			}
			case "ironmountain" -> {
				int[] el = server.computeOnServer(s -> {
					for (Roster.Member m : home(s, id).roster) if (!m.dead && m.hasPost && ("trial".equals(m.role) || m.rank >= Data.RANK_ELDER && m.rank < Data.RANK_LEADER)) return new int[]{m.px, m.py, m.pz};
					return null;
				});
				if (el == null) { finding("Body Trials: no trial keeper or elder keeps a post"); return; }
				go(ctx, server, el[0], el[1], el[2] + 2);
				waitFor(ctx, server, s -> npc(s, id, "trial", 0) != null || npc(s, id, null, Data.RANK_ELDER) != null, 300);
				String took = server.computeOnServer(s -> {
					Npc n = npc(s, id, "trial", 0);
					if (n == null) n = npc(s, id, null, Data.RANK_ELDER);
					return n == null ? null : choose(s, talkWith(s, n), label("sig.trial.opt"));
				});
				if (took == null) { finding("Body Trials: no one offers the trial"); return; }
				winFight(ctx, server);
				boolean won = server.computeOnServer(s -> ServerLogic.get(pl(s)).trialCd > 0);
				server.runOnServer(s -> Gates.abort(pl(s)));
				if (won) say("mechanic: a Body Trial stood and won in the arena"); else finding("Body Trials: the trial was won and not counted");
			}
			default -> {}
		}
	}

	/* ------------------------------------------------------------------ outside any sect */

	static boolean townKind(WorldData.Site x) { return x.kind.equals("town") || x.kind.equals("city") || x.kind.equals("capital"); }

	/** The nearest top-level site of this sort to the player. */
	static WorldData.Site nearest(MinecraftServer s, java.util.function.Predicate<WorldData.Site> f) {
		ServerPlayer p = pl(s);
		WorldData.Site best = null;
		double bd = 0;
		for (WorldData.Site x : WorldData.get(s).sites) {
			if (x.parent != null || !f.test(x)) continue;
			double dd = (x.x - p.getX()) * (x.x - p.getX()) + (x.z - p.getZ()) * (x.z - p.getZ());
			if (best == null || dd < bd) { best = x; bd = dd; }
		}
		return best;
	}

	/** The nearest loaded person of this site (or its parts) in this role (any role if null). */
	static Npc personOf(MinecraftServer s, String siteId, String role) {
		ServerPlayer p = pl(s);
		Npc best = null;
		for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(160), x -> x.isAlive() && !x.temp)) {
			WorldData.Site ns = People.siteOf(n);
			Roster.Member m = People.memberOf(n);
			if (ns == null || m == null || !ns.id.equals(siteId) && !siteId.equals(ns.parent)) continue;
			if (role != null && !role.equals(m.role)) continue;
			if (best == null || n.distanceToSqr(p) < best.distanceToSqr(p)) best = n;
		}
		return best;
	}

	static SectLife.Talk talkWith(MinecraftServer s, Npc n) {
		ServerPlayer p = pl(s);
		if (n == null) return null;
		ServerLogic.live(p).talk = null;
		SectLife.talk(p, n);
		return ServerLogic.live(p).talk;
	}

	/** Everyone of this site loaded about the player, spoken to: a finding for broken words or a fault. Returns how many. */
	static int sweep(MinecraftServer s, String siteId, String label) {
		ServerPlayer p = pl(s);
		int n = 0, opts = 0;
		StringBuilder bads = new StringBuilder();
		for (Npc x : s.overworld().getEntitiesOfClass(Npc.class, new AABB(p.blockPosition()).inflate(160), y -> y.isAlive() && !y.temp)) {
			WorldData.Site ns = People.siteOf(x);
			if (ns == null || siteId != null && !ns.id.equals(siteId) && !siteId.equals(ns.parent)) continue;
			String role = People.memberOf(x) == null ? "?" : People.memberOf(x).role;
			try {
				SectLife.Talk t = talkWith(s, x);
				n++;
				if (t == null) continue;
				opts += t.opts.size();
				String b = bad(t);
				if (b != null && bads.length() < 600) bads.append(role).append(": ").append(b).append("; ");
			} catch (RuntimeException e) { bads.append("fault speaking to a ").append(role).append(": ").append(e).append("; "); }
		}
		ServerLogic.live(p).talk = null;
		say("%s: spoke to %d people (%d options)", label, n, opts);
		if (bads.length() > 0) finding("%s talk: %s", label, bads);
		return n;
	}

	/** Go to a site and wait for its people to stand about. */
	static boolean visit(ClientGameTestContext ctx, TestServerContext server, WorldData.Site x) {
		go(ctx, server, x.x, x.y + 1, x.z);
		return waitFor(ctx, server, s -> personOf(s, x.id, null) != null, 20 * 60);
	}

	static String guarded(MinecraftServer s, String what, Runnable r) {
		try { r.run(); return null; }
		catch (RuntimeException e) { finding("%s: a fault: %s", what, e); return e.toString(); }
	}

	/** A player who never begins: the mod must keep out of the way, never trap them, never fault. */
	static void vanilla(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> { ServerPlayer p = pl(s); Gates.abort(p); p.setAttached(ServerLogic.CULTIVATOR, new Cultivator()); });
		say("a new world's player who never presses Begin");
		String bt = server.computeOnServer(s -> { String w = Gates.breakthrough(pl(s)); return w == null ? "(began)" : w; });
		say("asked to break through: %s", bt);
		if ("(began)".equals(bt)) finding("a player who never began could break through");
		WorldData.Site town = server.computeOnServer(s -> nearest(s, RunTour::townKind));
		if (town == null) finding("no town in the world");
		else {
			say("town: %s (%s)", town.name, town.kind);
			if (!visit(ctx, server, town)) finding("no one stands about in %s", town.name);
			server.runOnServer(s -> sweep(s, town.id, "the town"));
			String said = server.computeOnServer(s -> { Npc n = personOf(s, town.id, null); SectLife.Talk t = talkWith(s, n); return t == null ? "(no menu)" : labels(t); });
			say("a townsperson's menu to a mortal: %s", said);
		}
		// a sect's grounds: a stranger is shown out of what is closed, never kept
		String sect = server.computeOnServer(s -> { WorldData.Site x = nearest(s, y -> y.kind.equals("sect")); return x == null ? "" : x.sect; });
		if (!sect.isEmpty()) {
			say("sect: %s", Data.sect(sect).name());
			now = "vanilla";
			int[] heart = server.computeOnServer(s -> new int[]{home(s, sect).x, home(s, sect).y, home(s, sect).z});
			go(ctx, server, heart[0], heart[1] + 1, heart[2]);
			waitFor(ctx, server, s -> personOf(s, home(s, sect).id, null) != null, 20 * 60);
			server.runOnServer(s -> sweep(s, home(s, sect).id, "the sect"));
			zones(ctx, server, sect);
		}
		// fighting and being hurt as a mortal
		server.runOnServer(s -> guarded(s, "a mortal's kill", () -> {
			ServerPlayer p = pl(s);
			net.minecraft.world.entity.monster.zombie.Zombie z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			if (z == null) return;
			z.setPos(p.getX() + 2, p.getY(), p.getZ());
			s.overworld().addFreshEntity(z);
			p.hurtServer(s.overworld(), p.damageSources().mobAttack(z), 2f);
			z.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e7f);
		}));
		ctx.waitTicks(100);
		String after = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(pl(s)); return c.created ? "begun" : "still mortal, health " + Math.round(pl(s).getHealth()); });
		say("after a fight: %s", after);
		if (after.equals("begun")) finding("the mod began a cultivation unasked");
	}

	/** A rogue cultivator: begun, measured in a town, never joining. Breaks through, roams, meets the roadside. */
	static void rogue(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = pl(s);
			Gates.abort(p);
			p.setAttached(ServerLogic.CULTIVATOR, new Cultivator());
			Rules.create(ServerLogic.get(p), Data.Path.DUAL, p.getName().getString());
		});
		say("a new life on the Dual path, no sect");
		WorldData.Site town = server.computeOnServer(s -> nearest(s, RunTour::townKind));
		if (town != null) {
			say("town: %s (%s)", town.name, town.kind);
			visit(ctx, server, town);
			server.runOnServer(s -> sweep(s, town.id, "the town"));
			// measured where a town measures (a sect office, an envoy), by whoever offers it
			String took = server.computeOnServer(s -> {
				for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, pl(s).getBoundingBox().inflate(160), x -> x.isAlive() && !x.temp)) {
					WorldData.Site ns = People.siteOf(n);
					if (ns == null || !ns.id.equals(town.id) && !town.id.equals(ns.parent)) continue;
					String c = choose(s, talkWith(s, n), "measured");
					if (c != null) return People.memberOf(n).role + ": " + c;
				}
				return null;
			});
			boolean read = server.computeOnServer(s -> !Entry.unread(ServerLogic.get(pl(s))));
			say("measured in town: %s, root %s", took, read ? "read" : "unread");
			if (!read) {
				// 2.4.61 polish: walk to each sect office, as a player reading the signs would, and ask its recruiter
				List<int[]> offs = server.computeOnServer(s -> {
					List<int[]> o = new java.util.ArrayList<>();
					for (WorldData.Zone z : town.zones) if (z.name.startsWith("office_")) o.add(new int[]{(z.x0 + z.x1) / 2, z.y0, (z.z0 + z.z1) / 2});
					return o;
				});
				int recs = server.computeOnServer(s -> { int n = 0; for (Roster.Member m : town.roster) if ("recruiter".equals(m.role) && !m.dead) n++; return n; });
				StringBuilder diag = new StringBuilder();
				for (int[] o : offs) {
					go(ctx, server, o[0], o[1] + 1, o[2]);
					boolean seen = waitFor(ctx, server, s -> personOf(s, town.id, "recruiter") != null, 20 * 30);
					String r = server.computeOnServer(s -> {
						Npc n = personOf(s, town.id, "recruiter");
						if (n == null) return "no recruiter loaded";
						SectLife.Talk t = talkWith(s, n);
						String c = choose(s, t, "measured");
						return c != null ? "ok " + c : "menu " + (t == null ? "(none)" : labels(t)) + " at " + Math.round(Math.sqrt(n.distanceToSqr(pl(s))));
					});
					diag.append(String.format("office at %d %d: %s; ", o[0], o[2], r));
					if (r.startsWith("ok")) break;
				}
				say("town plan: %s", (Object) server.<String, RuntimeException>computeOnServer(s -> {
					com.myriadthunder.world.Blueprint b = com.myriadthunder.world.Sites.planSoon(town);
					StringBuilder o = new StringBuilder("zones " + town.zones.size() + ", size " + town.size + ", offices meant " + com.myriadthunder.world.TownOffices.offices(town) + ", posts " + (b == null ? "(no plan)" : String.valueOf(b.posts.get("recruiter") == null ? 0 : b.posts.get("recruiter").size())) + ":");
					for (WorldData.Zone z : town.zones) if (z.name.startsWith("office") || z.name.startsWith("tourney")) o.append(' ').append(z.name);
					return o.toString();
				}));
				read = server.computeOnServer(s -> !Entry.unread(ServerLogic.get(pl(s))));
				say("at the sect offices (%d offices, %d recruiters on the roll): %s root %s", offs.size(), recs, diag, read ? "read" : "unread");
				if (!read) finding("no one in %s (%s) would measure a root: %d offices, %d recruiters: %s", town.name, town.kind, offs.size(), recs, diag);
			}
		} else finding("no town in the world");
		// the first two breakthroughs, as a rogue (the second with a pill bought or brewed)
		for (int r = 0; r < 2; r++) {
			final int rr = r;
			String res = server.computeOnServer(s -> {
				ServerPlayer p = pl(s);
				Cultivator c = ServerLogic.get(p);
				c.r = rr; c.j = Data.REALMS[rr].n() - 1; c.qi = Rules.need(c);
				if (rr >= 1) {
					Data.Recipe pill = null;
					for (Data.Recipe x : Data.RECIPES.values()) if (x.kind() == Data.PillKind.BREAKTHROUGH && x.tier() == rr) pill = x;
					if (pill != null) p.getInventory().add(com.myriadthunder.ModContent.pill(pill, 3));
				}
				String w = Gates.breakthrough(p);
				return (w == null ? "began" : w) + "; realm now " + Data.REALMS[c.r].name();
			});
			say("breakthrough from %s: %s", Data.REALMS[r].name(), res);
			if (!res.startsWith("began")) finding("a rogue could not break through from %s: %s", Data.REALMS[r].name(), res);
			ctx.waitTicks(20);
		}
		// 2.4.60: the town's scripture seller, for renown
		if (town != null) {
			go(ctx, server, town.x, town.y + 1, town.z);
			waitFor(ctx, server, s -> personOf(s, town.id, null) != null, 20 * 30);
			String sold = server.computeOnServer(s -> {
				ServerLogic.get(pl(s)).renown += 1e6;
				for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, pl(s).getBoundingBox().inflate(160), x -> x.isAlive() && !x.temp)) {
					WorldData.Site ns = People.siteOf(n);
					Roster.Member m = People.memberOf(n);
					if (ns == null || m == null || !"merchant".equals(m.role) || !ns.id.equals(town.id) && !town.id.equals(ns.parent)) continue;
					if (choose(s, talkWith(s, n), "ask after scriptures") == null) return "the seller offers no scriptures: " + labels(talkWith(s, n));
					SectLife.Talk t = ServerLogic.live(pl(s)).talk;
					String b = bad(t);
					if (b != null) return "the seller's list: " + b;
					String menu = labels(t);
					String took = choose(s, t, "canon");
					return menu + " | took " + took + " | canons " + ServerLogic.get(pl(s)).canons;
				}
				return "no scripture seller about";
			});
			say("scripture seller: %s", sold);
			if (!sold.contains("| took ") || sold.contains("took null")) finding("the town's scripture seller: %s", sold);
		}
		// the masters' rest: ten kills since the last win, which on peaceful must come from beasts that live there
		int[] kills = server.computeOnServer(s -> {
			ServerPlayer p = pl(s);
			Cultivator c = ServerLogic.get(p);
			int before = c.killsSinceWin;
			for (int i = 0; i < 12; i++) {
				net.minecraft.world.entity.animal.cow.Cow cow = net.minecraft.world.entity.EntityTypes.COW.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				if (cow == null) continue;
				cow.setPos(p.getX() + 2, p.getY(), p.getZ());
				s.overworld().addFreshEntity(cow);
				cow.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e7f);
			}
			return new int[]{before, c.killsSinceWin};
		});
		say("kills toward the masters' rest from 12 cows: %d to %d", kills[0], kills[1]);
		boolean calm = server.computeOnServer(s -> s.overworld().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL);
		if (calm && kills[1] - kills[0] < 10) finding("on peaceful, beasts do not count toward the masters' rest (%d)", kills[1] - kills[0]);
		// sectless time counts toward the Wandering Wind
		double before = server.computeOnServer(s -> ServerLogic.get(pl(s)).noSectSec);
		ctx.waitTicks(200);
		double gained = server.computeOnServer(s -> ServerLogic.get(pl(s)).noSectSec) - before;
		say("sectless seconds counted in 10 s: %.1f", gained);
		if (gained < 5) finding("sectless time is not counted toward the Wandering Wind (%.1f s in 10 s)", gained);
		// the roadside: a grave and a hermit
		for (String kind : new String[]{"inheritance", "hermitage"}) {
			WorldData.Site x = server.computeOnServer(s -> nearest(s, y -> y.kind.equals(kind)));
			if (x == null) { finding("no %s in the world", kind); continue; }
			if (!visit(ctx, server, x)) { finding("no one at the %s %s", kind, x.name); continue; }
			String said = server.computeOnServer(s -> {
				SectLife.Talk t = talkWith(s, personOf(s, x.id, null));
				String b = bad(t);
				if (b != null) finding("the %s's talk: %s", kind, b);
				String took = kind.equals("inheritance") ? choose(s, t, "kneel") : null;
				return labels(t) + (took == null ? "" : " (took: " + took + ")");
			});
			say("%s %s: %s", kind, x.name, said);
		}
		// the Wandering Wind's captain, now the time is served
		WorldData.Site camp = server.computeOnServer(s -> home(s, "wind"));
		if (camp != null) {
			server.runOnServer(s -> ServerLogic.get(pl(s)).noSectSec = com.myriadthunder.core.Sects.WIND_SEC + 1);
			go(ctx, server, camp.x, camp.y + 1, camp.z);
			if (!waitFor(ctx, server, s -> personOf(s, camp.id, "captain") != null, 20 * 60)) finding("the great camp's captain is not about");
			else {
				String said = server.computeOnServer(s -> labels(talkWith(s, personOf(s, camp.id, "captain"))));
				say("the great camp's captain: %s", said);
				if (!said.toLowerCase(Locale.ROOT).contains("test") && !said.toLowerCase(Locale.ROOT).contains("join") && !said.toLowerCase(Locale.ROOT).contains("menial")) finding("the Wandering Wind offers no way in: %s", said);
			}
		}
	}

	/** A reclusive cultivator: no sect, a hermit's disciple, a lesson a day. */
	static void reclusive(ClientGameTestContext ctx, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = pl(s);
			Gates.abort(p);
			p.setAttached(ServerLogic.CULTIVATOR, new Cultivator());
			Cultivator c = ServerLogic.get(p);
			Rules.create(c, Data.Path.CULTIVATOR, p.getName().getString());
			c.r = 2;   // Qi Building: what a hermit asks
		});
		WorldData.Site x = server.computeOnServer(s -> nearest(s, y -> y.kind.equals("hermitage") && y.roster.stream().anyMatch(m -> "hermit".equals(m.role))));
		if (x == null) { finding("no qi hermit in the world"); return; }
		say("a new life on the Cultivator path at %s; hermitage: %s", server.computeOnServer(s -> Data.REALMS[ServerLogic.get(pl(s)).r].name() + ", tau " + String.format(Locale.ROOT, "%.2f", Rules.derive(ServerLogic.get(pl(s))).tau)), x.name);
		if (!visit(ctx, server, x)) { finding("no hermit at %s", x.name); return; }
		String first = server.computeOnServer(s -> labels(talkWith(s, personOf(s, x.id, "hermit"))));
		say("hermit: %s", first);
		String took = server.computeOnServer(s -> choose(s, talkWith(s, personOf(s, x.id, "hermit")), "become their disciple"));
		if (took == null) { finding("the hermit offers no way to become a disciple: %s", first); return; }
		if (!winFight(ctx, server)) finding("the hermit's bout set no foe");
		ctx.waitTicks(40);
		boolean taken = server.computeOnServer(s -> x.id.equals(ServerLogic.get(pl(s)).hermit));
		say("taken as the hermit's disciple: %s", taken);
		if (!taken) { finding("won the hermit's bout and was not taken in"); return; }
		for (int day = 0; day < 3; day++) {
			String menu = server.computeOnServer(s -> labels(talkWith(s, personOf(s, x.id, "hermit"))));
			String l = server.computeOnServer(s -> choose(s, talkWith(s, personOf(s, x.id, "hermit")), "today's lesson"));
			String frags = server.computeOnServer(s -> ServerLogic.get(pl(s)).methods.frags.toString() + " known " + ServerLogic.get(pl(s)).methods.known.keySet());
			say("day %d: %s; took %s; %s", day + 1, menu, l, frags);
			if (day == 0 && l == null) finding("the hermit gave no first lesson: %s", menu);
			String again = server.computeOnServer(s -> labels(talkWith(s, personOf(s, x.id, "hermit"))));
			if (again.contains("today's lesson") && !again.contains("(shut)")) finding("a second lesson offered the same day: %s", again);
			server.runCommand("time add 24000");
			ctx.waitTicks(20);
		}
		String left = server.computeOnServer(s -> { choose(s, talkWith(s, personOf(s, x.id, "hermit")), "leave this master"); return String.valueOf(ServerLogic.get(pl(s)).hermit); });
		say("left the hermit: hermit now %s", left);
		if (!"null".equals(left)) finding("could not leave the hermit");
	}
}
