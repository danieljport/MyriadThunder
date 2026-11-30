package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.client.creature.NpcLooks;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.LookCode;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.EstateHousehold;
import com.myriadthunder.world.Looks;
import com.myriadthunder.world.People;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 2.5.1.7: family looks in a new world (MT_TEST=looks, MT_SEED). OWNER: WP-L (design w517 section 4.2, WP-L Tests).
 *
 * <p>Server: every family group of the world (Murong's estate, the capital with its seats and the wing when the world has one, the
 * towns) has the present bit in every code, no head key shared by two people unless both are of the trees (whose looks are the
 * data's), and every pair with a per-world person differs in two strong features; every code is the same after the cache is
 * dropped (a restart), a forced succession, a death and a new family site appended to a town.
 * <p>Client: a 30-person household spawned in view has all its composites within 5 s (screenshot looks-0-household); with 300
 * distinct looks in view, NpcLooks.lookNanos a body under 2 microseconds and a composite under 200 microseconds of the render thread's CPU time (†);
 * the LRU evicts and releases; a disconnect releases every texture (back to 0). The 901 NPC PNGs are byte identical to 2.5.1.6
 * (the sha256 list below). No frame-time claim: client tests run under LIBGL_ALWAYS_SOFTWARE.
 */
final class LooksTour {
	private LooksTour() {}

	static void say(String f, Object... a) { System.out.println("[looks] " + String.format(Locale.ROOT, f, a)); }

	static String skin(WorldData.Site s, Roster.Member m) {
		try {
			Method k = People.class.getDeclaredMethod("skin", WorldData.Site.class, Roster.Member.class);
			k.setAccessible(true);
			return (String) k.invoke(null, s, m);
		} catch (ReflectiveOperationException e) { throw new AssertionError("People.skin: " + e); }
	}

	static WorldData.Site root(WorldData d, WorldData.Site s) {
		if (s.parent == null) return s;
		WorldData.Site r = d.site(s.parent);
		return r == null ? s : r;
	}

	/** Every family group's codes, by root id then "site#member". */
	static Map<String, Map<String, Integer>> codes(WorldData d) {
		Map<String, Map<String, Integer>> out = new LinkedHashMap<>();
		for (WorldData.Site s : d.sites) {
			if (!"family".equals(s.kind)) continue;
			Map<String, Integer> g = out.computeIfAbsent(root(d, s).id, k -> new LinkedHashMap<>());
			for (Roster.Member m : s.roster) g.put(s.id + "#" + m.id, Looks.code(s, m));
		}
		return out;
	}

	/** The faults of every group: no code, shared head keys, pairs under two strong differences (pairs of tree people aside). */
	static String faults(WorldData d, Map<String, Map<String, Integer>> all) {
		int none = 0, shared = 0, close = 0, treePairs = 0, people = 0;
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<String, Map<String, Integer>> g : all.entrySet()) {
			List<Integer> cs = new ArrayList<>(g.getValue().values());
			people += cs.size();
			for (int i = 0; i < cs.size(); i++) {
				int a = cs.get(i);
				if (a == 0 || (a & LookCode.PRESENT) == 0) { none++; continue; }
				for (int k = 0; k < i; k++) {
					int b = cs.get(k);
					if (LookCode.tree(a) && LookCode.tree(b)) { if (LookCode.headKey(a) == LookCode.headKey(b)) treePairs++; continue; }
					if (LookCode.headKey(a) == LookCode.headKey(b)) { shared++; if (sb.length() < 400) sb.append(" ").append(g.getKey()).append(" shares a head key;"); }
					if (LookCode.strongDiff(LookCode.decode(a), LookCode.decode(b)) < 2) { close++; if (sb.length() < 400) sb.append(" ").append(g.getKey()).append(" has a pair under two;"); }
				}
			}
		}
		return String.format(Locale.ROOT, "%d groups, %d people: %d without a look, %d shared head keys, %d pairs under two strong differences (%d tree pairs share a head key, the data's)%s",
			all.size(), people, none, shared, close, treePairs, sb);
	}

	static int count(String faults, String what) {
		String s = faults.substring(0, faults.indexOf(what)).trim();
		return Integer.parseInt(s.substring(s.lastIndexOf(' ') + 1));
	}

	static void run(ClientGameTestContext ctx) {
		String seed = TownEdgeTour.env("MT_SEED", "myriad thunder");
		pngs();
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed(seed)).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true", "gamemode spectator @p"}) server.runCommand(c);
			ctx.runOnClient(mc -> mc.options.renderDistance().set(4));
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ctx.waitTicks(100);
			// the capital and the two towns nearest the player raised now (their family sites come with the town's plan), as the bench does
			String raised = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				var p = ClientTests.player(s);
				List<WorldData.Site> towns = new ArrayList<>();
				WorldData.Site cap = null;
				for (WorldData.Site t : d.sites) { if ("capital".equals(t.kind)) cap = t; if ("city".equals(t.kind) || "town".equals(t.kind)) towns.add(t); }
				towns.sort(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x - p.getX(), t.z - p.getZ())));
				List<WorldData.Site> go = new ArrayList<>();
				if (cap != null) go.add(cap);
				go.addAll(towns.subList(0, Math.min(2, towns.size())));
				StringBuilder sb = new StringBuilder();
				try {
					Method rn = com.myriadthunder.world.Sites.class.getDeclaredMethod("raiseNow", net.minecraft.server.MinecraftServer.class, WorldData.class, WorldData.Site.class);
					rn.setAccessible(true);
					for (WorldData.Site t : go) {
						long t0 = System.nanoTime();
						rn.invoke(null, s, d, t);
						int fams = 0;
						for (WorldData.Site f : d.sites) if ("family".equals(f.kind) && t.id.equals(f.parent)) fams++;
						sb.append(String.format(Locale.ROOT, "%s (%s) %d family sites in %d ms; ", t.name, t.kind, fams, (System.nanoTime() - t0) / 1_000_000));
					}
				} catch (ReflectiveOperationException e) { throw new AssertionError("Sites.raiseNow: " + e); }
				return sb.toString();
			});
			say("raised: %s", raised);

			// ---------------------------------------------------------------- server: the groups
			String report = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				Looks.clear();
				Map<String, Map<String, Integer>> a = codes(d);
				StringBuilder sb = new StringBuilder();
				int estates = 0, capital = 0, towns = 0, wing = 0, pids = 0, held = 0;
				for (String r : a.keySet()) {
					WorldData.Site t = d.site(r);
					if (t.estate != null) estates++;
					if ("capital".equals(t.kind)) { capital = a.get(r).size(); held = Looks.reserved(d, t).size(); }
					if ("town".equals(t.kind) || "city".equals(t.kind)) towns++;
				}
				for (WorldData.Site t : d.sites) {
					if ("family_capital_xuan".equals(t.id)) wing = t.roster.size();
					if ("family".equals(t.kind)) for (Roster.Member m : t.roster) if (m.pid != null) pids++;
				}
				sb.append(String.format(Locale.ROOT, "seatsV %d; %d estates, the capital's group %d people (the wing %d, %d tree people reserved up front), %d town groups, %d tree people; ", d.seatsV, estates, capital, wing, held, towns, pids));
				sb.append(faults(d, a));
				return sb.toString();
			});
			say("groups: %s", report);
			ClientTests.check(report.contains("estates") && !report.contains(" 0 estates") && !report.contains("group 0 people") && !report.contains(" 0 town groups"), "the world has estates, the capital's families and town families");
			ClientTests.check(count(report, "without a look") == 0, "every family member has a look");
			ClientTests.check(count(report, "shared head keys") == 0, "no two people of a group share a head key");
			ClientTests.check(count(report, "pairs under two") == 0, "every pair of a group differs in two strong features");

			// restart, succession, death, a new family site: no code moves
			String stable = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				Map<String, Map<String, Integer>> before = codes(d);
				StringBuilder sb = new StringBuilder();
				Looks.clear();
				sb.append(before.equals(codes(d)) ? "restart same" : "restart MOVED");
				// a forced succession at Murong's estate (else the first estate): the head dies, the successor takes the seat
				WorldData.Site est = d.site("family_estate_murong");
				if (est == null) for (WorldData.Site t : d.sites) if (t.estate != null) { est = t; break; }
				Roster.Member head = null;
				for (Roster.Member m : est.roster) if (!m.dead && m.rank >= Data.RANK_LEADER) head = m;
				head.dead = true;
				Roster.Member next = EstateHousehold.successor(est.roster);
				next.rank = Data.RANK_LEADER; next.role = next.female ? "matriarch" : "patriarch";
				boolean same = before.equals(codes(d));
				Looks.clear();
				sb.append(same && before.equals(codes(d)) ? ", succession at " + est.id + " same (" + next.name + " heads it)" : ", succession MOVED");
				// a death in a town family
				WorldData.Site town = null, fam = null;
				for (WorldData.Site t : d.sites) if ("family".equals(t.kind) && t.parent != null && d.site(t.parent) != null && ("town".equals(d.site(t.parent).kind) || "city".equals(d.site(t.parent).kind)) && t.roster.size() > 2) { fam = t; town = d.site(t.parent); break; }
				fam.roster.get(fam.roster.size() - 1).dead = true;
				same = before.equals(codes(d));
				Looks.clear();
				sb.append(same && before.equals(codes(d)) ? ", death in " + fam.id + " same" : ", death MOVED");
				// a family site appended to that town
				WorldData.Site f = new WorldData.Site();
				f.id = "family_lookstour"; f.kind = "family"; f.parent = town.id; f.seed = 0x10C5L; f.x = town.x; f.z = town.z; f.x0 = town.x; f.x1 = town.x; f.z0 = town.z; f.z1 = town.z;
				f.roster = Roster.family(0x10C5L);
				d.add(f);
				Map<String, Map<String, Integer>> after = codes(d);
				Map<String, Integer> tg = new LinkedHashMap<>(after.get(town.id));
				tg.keySet().removeIf(k -> k.startsWith("family_lookstour#"));
				after.put(town.id, tg);
				same = before.equals(after);
				Map<String, Map<String, Integer>> withNew = codes(d);
				Looks.clear();
				same &= withNew.equals(codes(d));
				sb.append(same ? ", a family site appended to " + town.name + " same (" + f.roster.size() + " newcomers)" : ", appended site MOVED");
				Map<String, Map<String, Integer>> one = new LinkedHashMap<>();
				one.put(town.id, withNew.get(town.id));
				sb.append("; that town now: ").append(faults(d, one));
				d.sites.remove(f); d.moved();
				Looks.clear();
				return sb.toString();
			});
			say("stability: %s", stable);
			ClientTests.check(!stable.contains("MOVED"), "a code moved: " + stable);
			ClientTests.check(stable.contains("0 shared head keys, 0 pairs under two"), "the appended site keeps the rule");

			// ---------------------------------------------------------------- client: a household in view
			ctx.runOnClient(mc -> { NpcLooks.clear(); NpcLooks.cap = 512; });
			int[] at = server.computeOnServer(s -> { var p = ClientTests.player(s); return new int[]{(int) Math.floor(p.getX()), (int) Math.floor(p.getZ())}; });
			int X = at[0], Y = 250, Z = at[1];
			server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", X - 14, Y - 1, Z - 6, X + 14, Y - 1, Z + 30));
			String[] spawned = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Site est = d.site("family_estate_murong");
				if (est == null || est.roster.size() < 30) for (WorldData.Site t : d.sites) if ("family".equals(t.kind) && t.roster.size() >= 30) { est = t; break; }
				ServerLevel lv = s.overworld();
				Set<String> distinct = new HashSet<>();
				int n = 0, drawn = 0;
				for (Roster.Member m : est.roster) {
					if (n >= 30) break;
					Npc b = Creatures.NPC.create(lv, EntitySpawnReason.COMMAND);
					if (b == null) continue;
					b.setNoAi(true); b.temp = true;
					String sk = skin(est, m); int code = Looks.code(est, m);
					b.setSkin(sk); b.setLook(code);
					if (sk.startsWith("fam_")) drawn++;   // 2.5.1.16: a person of the trees wears their drawn skin; nothing is composed
					else distinct.add(sk + "#" + code);
					int row = n / 10, col = n % 10;
					b.snapTo(X + 0.5 + (col - 4.5) * 1.1, Y, Z + 3.5 + row * 1.6, 180, 0); b.setYBodyRot(180f); b.setYHeadRot(180f);
					lv.addFreshEntity(b);
					n++;
				}
				return new String[]{est.id, Integer.toString(n), Integer.toString(distinct.size()), Integer.toString(drawn)};
			});
			int want = Integer.parseInt(spawned[2]);
			say("household of %s: %s bodies, %s in their drawn skins, %d composed looks", spawned[0], spawned[1], spawned[3], want);
			ClientTests.check("family_estate_murong".equals(spawned[0]) ? Integer.parseInt(spawned[3]) == 30 : true, "the trees' household wears its drawn skins (2.5.1.16)");
			ClientTests.check(Integer.parseInt(spawned[1]) == 30, "30 bodies of one household");
			server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 0 12", X + 0.5, Y + 2.2, Z - 2.5));
			long t0 = System.nanoTime();
			int got = 0;
			for (int i = 0; i < 100 && got < want; i++) { ctx.waitTicks(1); got = ctx.computeOnClient(mc -> NpcLooks.live()); }
			double secs = (System.nanoTime() - t0) / 1e9;
			long fails = ctx.computeOnClient(mc -> NpcLooks.failures);
			say("household: %d of %d composites in %.1f s (%d failed), masks loaded in %d ms", got, want, secs, fails, ctx.computeOnClient(mc -> NpcLooks.loadNanos / 1_000_000));
			ClientTests.check(got >= want && fails == 0, got + " of " + want + " composites within 5 s, " + fails + " failed");
			ctx.waitTicks(40);   // the bodies reach the client; with no composites to wait for, nothing above waited
			ClientTests.check(ctx.computeOnClient(mc -> { int c = 0; for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) if (e instanceof Npc q && q.skin().startsWith("fam_") && mc.getResourceManager().getResource(com.myriadthunder.MyriadThunder.id("textures/entity/npc/" + q.skin() + ".png")).isPresent()) c++; return c; }) == Integer.parseInt(spawned[3]),
				"every drawn skin in view has its picture");
			server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 0 10", X + 0.5, Y + 1.9, Z - 2.0));
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(20);
			ctx.takeScreenshot("looks-0-household");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			preview(ctx, server, spawned[0]);
			server.runCommand("kill @e[type=myriadthunder:cultivator]");
			ctx.waitTicks(5);

			// ---------------------------------------------------------------- client: 300 distinct looks
			server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", X - 12, Y + 39, Z - 12, X + 12, Y + 39, Z + 12));
			int many = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				List<LookCode.Person> people = new ArrayList<>();
				for (int i = 0; i < 300; i++) people.add(new LookCode.Person(0, null, i, LookCode.fnv("lookstour#" + i), i % 2 == 1, 1 + i % 6));
				int[] codes = LookCode.assign(people);
				// twenty of them people of the trees (Murong's), so the pack's looks are composed on the client too
				LookCode.Table tb = LookCode.table();
				for (int i = 0, k = 0; tb != null && i < tb.pids.length && k < 20; i++) if (tb.pids[i].startsWith("murong:")) { codes[k * 15] = LookCode.tree(tb.pids[i]); k++; }
				String[] skins = {"thunder_family_kin_", "sword_family_kin_", "frost_family_head_", "verdant_family_kin_", "family_1_"};
				for (int i = 0; i < 300; i++) {
					Npc b = Creatures.NPC.create(lv, EntitySpawnReason.COMMAND);
					if (b == null) continue;
					b.setNoAi(true); b.temp = true;
					b.setSkin(skins[i % skins.length] + (i % 2 == 1 ? "f" : "m")); b.setLook(codes[i]);
					b.snapTo(X + 0.5 + (i % 20) - 9.5, Y + 40, Z + 0.5 + (i / 20) - 7, 180, 0);
					lv.addFreshEntity(b);
				}
				return 300;
			});
			server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 0 90", X + 0.5, Y + 58.0, Z + 0.5));
			int[] live = {0};
			for (int i = 0; i < 400 && live[0] < many; i++) { ctx.waitTicks(1); live[0] = ctx.computeOnClient(mc -> NpcLooks.live()); }
			say("300 looks (20 of the trees): %d composites, %d failed", live[0], ctx.computeOnClient(mc -> NpcLooks.failures));
			ClientTests.check(ctx.computeOnClient(mc -> NpcLooks.failures) == 0, "every look composed");
			ClientTests.check(live[0] >= many, live[0] + " of " + many + " composites");
			long[] a0 = ctx.computeOnClient(mc -> new long[]{NpcLooks.lookNanos, NpcLooks.looks});
			ctx.waitTicks(100);
			long[] a1 = ctx.computeOnClient(mc -> new long[]{NpcLooks.lookNanos, NpcLooks.looks, NpcLooks.composeNanos, NpcLooks.composes, NpcLooks.composeCpuNanos});
			// Fable audit S4: the bound is on the render thread's CPU time (ThreadMXBean), which software GL on the other cores cannot
			// stretch; the wall-clock figure is still reported
			double perBody = (a1[0] - a0[0]) / (double) Math.max(1, a1[1] - a0[1]), perCompose = a1[4] / (double) Math.max(1, a1[3]), perComposeWall = a1[2] / (double) Math.max(1, a1[3]);
			long[] u = ctx.computeOnClient(mc -> new long[]{NpcLooks.uploadNanos, NpcLooks.uploads, NpcLooks.baseNanos, NpcLooks.bases});
			say("lookNanos %.0f ns a body over %d bodies drawn; composeNanos %.0f ns CPU (%.0f ns wall) a composite over %d composites; upload %.0f ns over %d (software GL); robe PNGs %.0f ns over %d",
				perBody, a1[1] - a0[1], perCompose, perComposeWall, a1[3], u[0] / (double) Math.max(1, u[1]), u[1], u[2] / (double) Math.max(1, u[3]), u[3]);
			ClientTests.check(a1[1] - a0[1] > 3000, "the bodies were drawn (" + (a1[1] - a0[1]) + " looks)");
			ClientTests.check(perBody < 2000, String.format(Locale.ROOT, "%.0f ns a body, not under 2 microseconds", perBody));
			ClientTests.check(perCompose < 200_000, String.format(Locale.ROOT, "%.0f ns of CPU a composite, not under 200 microseconds", perCompose));
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(2);
			ctx.takeScreenshot("looks-1-three-hundred");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());

			// the LRU: a cap of 100 under 300 looks in view evicts and releases
			long[] e0 = ctx.computeOnClient(mc -> { NpcLooks.cap = 100; return new long[]{NpcLooks.evicted, NpcLooks.released}; });
			ctx.waitTicks(60);
			long[] e1 = ctx.computeOnClient(mc -> new long[]{NpcLooks.evicted, NpcLooks.released, NpcLooks.live(), NpcLooks.cached()});
			say("LRU of 100: %d evicted, %d released, %d live, %d cached", e1[0] - e0[0], e1[1] - e0[1], e1[2], e1[3]);
			ClientTests.check(e1[0] - e0[0] >= 200 && e1[1] - e0[1] >= 200 && e1[2] <= 100 && e1[3] <= 100, "the LRU keeps 100 and releases the rest");
			ctx.runOnClient(mc -> NpcLooks.cap = 512);
			server.runCommand("kill @e[type=myriadthunder:cultivator]");
		}
		// the world is closed: a disconnect releases every composite (on the render thread, a few frames on)
		for (int i = 0; i < 100 && ctx.computeOnClient(mc -> NpcLooks.live()) > 0; i++) ctx.waitTicks(1);
		long[] end = ctx.computeOnClient(mc -> new long[]{NpcLooks.live(), NpcLooks.cached(), NpcLooks.uploads, NpcLooks.released});
		say("after the disconnect: %d live, %d cached; %d uploaded, %d released", end[0], end[1], end[2], end[3]);
		ClientTests.check(end[0] == 0 && end[1] == 0 && end[2] == end[3], "a disconnect releases every look texture");
		say("PASS");
	}

	/** A sheet of the household's composites (run/looks-preview.png), for a reviewer's eye. */
	static void preview(ClientGameTestContext ctx, TestServerContext server, String site) {
		List<Object[]> l = server.computeOnServer(s -> {
			WorldData d = WorldData.get(s);
			WorldData.Site t = d.site(site);
			List<Object[]> o = new ArrayList<>();
			for (Roster.Member m : t.roster) o.add(new Object[]{skin(t, m), Looks.code(t, m)});
			return o;
		});
		ctx.runOnClient(mc -> {
			try {
				int n = Math.min(l.size(), 32), cols = 8, rows = (n + cols - 1) / cols;
				java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(cols * 64, rows * 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
				for (int i = 0; i < n; i++) {
					String sk = (String) l.get(i)[0];
					int[] px = NpcLooks.preview(com.myriadthunder.MyriadThunder.id("textures/entity/npc/" + sk + ".png"), (Integer) l.get(i)[1], sk.matches(".*_f(_[1-9])?"));
					if (px == null) continue;
					im.setRGB((i % cols) * 64, (i / cols) * 64, 64, 64, px, 0, 64);
				}
				javax.imageio.ImageIO.write(im, "png", Path.of("looks-preview.png").toFile());
				say("preview of %d composites written to run/looks-preview.png", n);
			} catch (Exception e) { say("no preview: %s", e); }
		});
	}

	/**
	 * The shipped NPC PNGs of 2.5.1.6 are byte identical, except the disciple tiers (<sect>_<disciple|inner|core>_<m|f>[_1-3]) that
	 * 2.5.1.9 redrew on purpose (456); the only files added beside them are 2.5.1.9's _fallen (114) and _drawn (76) skins.
	 */
	static final java.util.regex.Pattern REDRAWN = java.util.regex.Pattern.compile("[a-z]+_(disciple|inner|core)_[mf](_[1-3])?\\.png");
	static final java.util.regex.Pattern ADDED = java.util.regex.Pattern.compile("([a-z]+_.*_(fallen|drawn)|fam_[a-z0-9_]+)\\.png");   // 2.5.1.16: and the trees' drawn skins

	static void pngs() {
		Path dir = Path.of("..", "src/main/resources/assets/myriadthunder/textures/entity/npc");
		int bad = 0, n = 0, redrawn = 0;
		StringBuilder sb = new StringBuilder();
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			for (String line : SHA) {
				String name = line.substring(0, line.indexOf(' ')), want = line.substring(line.indexOf(' ') + 1);
				if (REDRAWN.matcher(name).matches()) { redrawn++; continue; }
				try (InputStream in = LooksTour.class.getResourceAsStream("/assets/myriadthunder/textures/entity/npc/" + name)) {
					if (in == null) { bad++; sb.append(' ').append(name).append(" missing"); continue; }
					String got = java.util.HexFormat.of().formatHex(md.digest(in.readAllBytes()));
					if (!got.equals(want)) { bad++; if (sb.length() < 300) sb.append(' ').append(name).append(" changed"); }
				}
				n++;
			}
			java.util.Set<String> known = new java.util.HashSet<>();
			for (String line : SHA) known.add(line.substring(0, line.indexOf(' ')));
			long files = 0, added = 0, stray = 0;
			if (Files.isDirectory(dir)) try (var st = Files.list(dir)) {
				for (Path f : (Iterable<Path>) st.filter(q -> q.toString().endsWith(".png"))::iterator) {
					String name = f.getFileName().toString();
					files++;
					if (known.contains(name)) continue;
					if (ADDED.matcher(name).matches()) added++;
					else { stray++; if (sb.length() < 300) sb.append(' ').append(name).append(" added"); }
				}
			}
			say("the NPC PNGs: %d of %d kept byte identical to 2.5.1.6, %d disciple tiers redrawn in 2.5.1.9, %d fallen and drawn skins added, %d other files added, %d files in the folder%s",
				n - bad, n, redrawn, added, stray, files, sb);
			ClientTests.check(bad == 0 && n == 445 && redrawn == 456 && SHA.length == 901 && stray == 0 && (files == 0 || added >= 190 + 2000),
				"the 445 NPC PNGs not redrawn in 2.5.1.9 are byte identical to 2.5.1.6, and only the fallen, drawn and family skins were added");
		} catch (java.io.IOException | java.security.NoSuchAlgorithmException e) {
			throw new AssertionError("could not hash the NPC PNGs: " + e);
		}
	}

	/** sha256 of every NPC PNG of 2.5.1.6 (sha256sum of src/main/resources/assets/myriadthunder/textures/entity/npc/*.png). */
	static final String[] SHA = {
		"bagua_core_f.png 6fb48439a6605f2ae71c280de30843922c872021a42837b97a3cd4115b42ba67", "bagua_core_f_1.png a1eea8abbe7e96865ef12d81887ea6946d3ddae403675a35d9137455202005ab", "bagua_core_f_2.png d0703b8214a865c76e750724a0594284499a2345425e1c753aadce6e976792dd", "bagua_core_f_3.png 6dcc49603d7cdb173ce97ff0e5385557f7e28c4626e95bcd633953800dc0faad",
		"bagua_core_m.png cc4684dfedea762e5070b90cd2e015621d542b0422bab528e473916b49de5588", "bagua_core_m_1.png 4f18fca99cc13f1111d1e7beb674c1e998a09e64a752887dfc4b009a8a5ce793", "bagua_core_m_2.png f216f77185cf237bc22bf146c408849d9b33bc7acdd3b0499c09631e07913337", "bagua_core_m_3.png 3925ecbe72f79c29d1e859e3fa2118ef84e59f40fba6faddbad9812870ed5fe8",
		"bagua_disciple_f.png ee3bb6ba28c2a3085160168e7880491c9f649ea08a219335dd113e11a75a6a6a", "bagua_disciple_f_1.png 66e0ae230cb9dfcc8a6de5cfd80011f526cdf678aeadfc518ae317a868a48f05", "bagua_disciple_f_2.png 52e668b5eef47c3b00b46770ebed36e20c27ffe7d0010af15d08cffc831fd8a6", "bagua_disciple_f_3.png 19bc572b9de15d2225a8379e325f3c489bdf84f1cb1abbda74f4d4e03e5dd069",
		"bagua_disciple_m.png bcbf52447ff6f4e1dcacee8a8be6ac1fbc799abe6b3ea4556fe51a4c8870039e", "bagua_disciple_m_1.png 36acb3fe44b71baeea03a1eb8ac164239d38f760559f3427f0313aebdef6d495", "bagua_disciple_m_2.png 520804472b125d1f5a215f9ac38111972f4dd662086578b450d7eea74fc28386", "bagua_disciple_m_3.png 5c6461c084f7a9b256df53b3863b42e5cb7839ae9e11cc8e575488147bdc169f",
		"bagua_elder_f.png e15a7c8b01bebf76832e2d03623b4c7ed5dc011f4f09a88fc132de62aba16f01", "bagua_elder_f_1.png c222df6d8456d3325c03c11f1f0093bbbf6f3c69cc297a930ea332694ee8beae", "bagua_elder_f_2.png 1085eda0bf43940ce472dc14b1c8f61d602c7e24148860f869dd13630d14159c", "bagua_elder_f_3.png 5b01f60df4629cc7e7adc1a30f8e6e96c27142b6b11dd9549035e33b59dc2307",
		"bagua_elder_m.png caebb3ca7a024748495cbbfb8d5db7a61dd5ec18208dd3acf9a8c46c6cf910cc", "bagua_elder_m_1.png 6185151f75d79e9d09cd3105dac0aa34a06816a8da4fe454dad2e19a390ce055", "bagua_elder_m_2.png 43fe4437d125b0fb833b6bd9063bcaa3601bc7d7b6f8bfca73c0d4ac410c22c6", "bagua_elder_m_3.png bc9739b3f0383a5e884849b45645c3b63b75bb0cdbe20f370aac295dd74dd3f1",
		"bagua_family_head_f.png 4b7c3b14882f81ce9a18211d76d085a83d8bbe0dbcc395e8031ea4564c02c554", "bagua_family_head_m.png 365f42541423896d1a515c56516e2b64fa01474b913078a7ed73df69db3cc307", "bagua_family_kin_f.png 59915ef765084ee590c2c90300b6d3d3929ee0345316ea328313de459b80e464", "bagua_family_kin_f_1.png b4f50eab9e4c9cc94fb44e95dfbdca640c1b003a5114f1bea36f7e92a075fbbc",
		"bagua_family_kin_f_2.png 3daee6832e721f103bbbd4b5165c501205d25d095f3ce97becaf1efe8b906a88", "bagua_family_kin_f_3.png 5544ee851f012ee03702ef774ada4e3504e4b4a2e191877dfbb03890076f9aeb", "bagua_family_kin_m.png 0e9c1ab55f25bc70a26e5e0abfbe92692903adc3c36a1139111d9332a141a4bd", "bagua_family_kin_m_1.png 9e1f2a6cd293a039cc768092e09d7530e4cc3794c443dfabab1afd5d88d1cf66",
		"bagua_family_kin_m_2.png 48e6fbcfaf699d3e0aa6907a64f562207a736beb3589918345b0a3f3deb459d1", "bagua_family_kin_m_3.png e7d4b461523e668b6275e5de8bebaa640dd362761d69fc1564a168ebf75e15b4", "bagua_inner_f.png cecf474260fe383b02fc7e9e33964372f24c0b2219e2278c8aa4df714ac47270", "bagua_inner_f_1.png a1a9ecfd3f3838443158ae069a6c47ac9da3e3fbdf0a6b4f7f2fa3204dee4e1b",
		"bagua_inner_f_2.png 42e6a886326d86e935aba77d9c88f1c5add98c8bc3d2a53714fc46412986c81d", "bagua_inner_f_3.png e4291c4ac815658c98102540e4c189c94d2f462d84978d5e1cc2c3aa5e7c84c3", "bagua_inner_m.png 22671fe371757787ae99efe73dea86cac1893d914b127eac671799a65b8c7797", "bagua_inner_m_1.png 73b0adcec40bb92ec005630feec536ec12e34082fd8252ea381fa35fc684cfdc",
		"bagua_inner_m_2.png 6ed5f382cbdc3edf2ac5378fe71dd46646b20cab5fba574fbbd15f8189c24768", "bagua_inner_m_3.png 9cb38b5b4f845e570d24ebb13c4f2b7bef5abf0e43f4e818f9d8625bbe370c50", "bagua_leader_f.png f00eeb1c5a6f0333ccd4f06040907a073122d0be3f38108dc494b4c4cd2150f9", "bagua_leader_m.png 3e6bfc248fef6023af825979306368ecc2a1468d7116e209706739f69a9621eb",
		"bagua_rival_f.png 3ab8a0cc3f11948b0a98e3df759ef771a672c9ab0c467a7287cb9c4e75a0dd00", "bagua_rival_m.png 8a9af41ec5b20fae86a6849664a276da98ba3145ccfe64194039fa5feb5a00c3", "bloodmoon_core_f.png bd4755ad7ab357b41b607a84231783ee4f43d0b1e0455be0afc46b843d78c5e6", "bloodmoon_core_f_1.png 26a31379f272adfbbd709e516bcd0afe8eba060e85db60aad0afc607ab95d947",
		"bloodmoon_core_f_2.png a3696879babdad778f1013321321911d92b196dc269fd81c42892878ce6e951b", "bloodmoon_core_f_3.png 84619ff608f9d4956e3409228ba391121368c0be486d31ee5614b2836bfc42c6", "bloodmoon_core_m.png 934c8d72387559f0030db25858fe26d096653b827d48d26d3d579b97de6bf530", "bloodmoon_core_m_1.png ecf8acdab2544166d125811562503cb6a467c4398cb7150f7187820b357333e4",
		"bloodmoon_core_m_2.png 3c24fe61556909f56043b9d8a33b86fc956b857081b7de4c53024c6ef2a48c9f", "bloodmoon_core_m_3.png d9d69deacdde53418866d66b26687412882a633efb09f882e43e887dc267503c", "bloodmoon_disciple_f.png 4477c5e1f7be900c9b81af6a1deff1f36faca3b53add5fe49aa243d8afb8d023", "bloodmoon_disciple_f_1.png 4aa9a09742efc858686b4c766faac38feea0799800ecb86669a05258aa0d5597",
		"bloodmoon_disciple_f_2.png 8e20dffb53843f8c0f10d6092f71c5e8cbb6f96f2e2a191a3b79d5eceb25623d", "bloodmoon_disciple_f_3.png e98314442f13cf71ee91744c3aef4d966b18b1e5d2615c5f40028022892d6bf2", "bloodmoon_disciple_m.png a3e9da731ccded1ab883bb5a6b6fba3a4e72d535fddb4d319103e1ff66c5a4c8", "bloodmoon_disciple_m_1.png ce8de6e8504f4fb34b3d5a0e671e5c9545d1688eb7faf76c345449224b422345",
		"bloodmoon_disciple_m_2.png 3a6c4bde45853f8d05c12fefe52253a506a68ace5232a520129b074357e53230", "bloodmoon_disciple_m_3.png 500c8a72d255bf666e145b88ee18c9789756d14df64e8b009a1ab1a4f1bb282c", "bloodmoon_elder_f.png a26e6388518b667f9411147cd38936a4a6adffc7f80bbd64ac7ea77f46201be1", "bloodmoon_elder_f_1.png 5a154579235ae1e700bf959c92770bba993c0b8275e90dd9067b9e6c492c7447",
		"bloodmoon_elder_f_2.png 92b665ed4abbcd8432cebc16001ce18fbe48678566ea8b5b7803dd5922f0c48a", "bloodmoon_elder_f_3.png da9552d1cb299674ef728dd2a2632c12678e62a15718bda442a6241a90108e4e", "bloodmoon_elder_m.png bf28da000b1b5f4c17e06468096355a9e71193afcf71047c65add931c1f51e48", "bloodmoon_elder_m_1.png e46ff0b41880b9ed6d45e438ae700ba8ae9d2af1e6e9eecb964832c9b28dbaa7",
		"bloodmoon_elder_m_2.png 0b36e6c073c4f04920782498595165cad8315b04fb6c48db3264f761b9b17cd0", "bloodmoon_elder_m_3.png 8877f6f906e62a711123120f07ce9dc90317fe93cb44d9062f5cbcb0a6feb81b", "bloodmoon_family_head_f.png 275238a211abf191d64dc8cf7052b436f73d786939cc30b3f8d08792caf911c7", "bloodmoon_family_head_m.png 242adfeaac8ea331394763aa0c7a22ecb28ad1f06813296384a7f9af7b47c508",
		"bloodmoon_family_kin_f.png 2931a4a467f95ab4fbcbd24fa848f56c5d01f2519ed4e46ea5102a9a7138fd91", "bloodmoon_family_kin_f_1.png 0e983a64e105e2f37dc71b14258bd97ec37645541f36ac7acd4f0cff10e452d2", "bloodmoon_family_kin_f_2.png 405f864489347e75c5508b2fdbdeb55f7c4c5f005c314dac19008be0cb33a137", "bloodmoon_family_kin_f_3.png e9a75e63bac155a89c15aba49709b2897e4ebf58bb30aeeff350130169b2a261",
		"bloodmoon_family_kin_m.png 8a5815a0dfbeb0f321731fdbab00468d0a35107b775b3c05142549290ebb97b2", "bloodmoon_family_kin_m_1.png aea28022a8b5eadba0240993596614a10a9061557c1d009945d62fa9e161ecb3", "bloodmoon_family_kin_m_2.png 484b9567dd8675be62256fb5bfb9d49663ecd145ab9ed378bf3c3ed1a8700b24", "bloodmoon_family_kin_m_3.png 6dbb8f2490efff5f027e4d2037eafaf7ee6ee3feaf23292dc7731fddcd003c54",
		"bloodmoon_inner_f.png bfd33879ec725dd63dce511e7b518cc7f232d135298b88a66f27c79d04cc8e03", "bloodmoon_inner_f_1.png b41906170c5b79816ffa404f3ab3b7d06a134d5963133ff73ba302fd27c92054", "bloodmoon_inner_f_2.png 85292a0f7acd0e5b852b2e8445a20ea1681c02ccf0f9d10946c926945be4310c", "bloodmoon_inner_f_3.png 1906ab8707e13f846a81ef1796b0f7bcc8f6d3deb084998c09b9a8f774af3efc",
		"bloodmoon_inner_m.png 3c0e2bf172a66ae0d196a8de42581693aa734b51e718a3dc035c31266eb991c7", "bloodmoon_inner_m_1.png b23882d3bb47da73e067b1d30f3f1fb2021bef7003a3c9bb6497ce533496d3cf", "bloodmoon_inner_m_2.png 260e5e2d0cc46322e20ee1f62cd1a2e00beac6b68a495c6d444744c4f7b2a07c", "bloodmoon_inner_m_3.png fa7facb95d682fd7682d2059f246c7db6ecbfe843a5e14b7576518d4f004a5a9",
		"bloodmoon_leader_f.png 289b3fb3d631cdf9ca74a3c67d951d29d12c6308c040dcf382b49bfa7beec871", "bloodmoon_leader_m.png 54a3c1477153d6e8fd806221858dab6be795593871670f4049f0d08d89a33877", "bloodmoon_rival_f.png c905cf7d659f7eff3b290bfb6fd902db8d8475222c92b281a3a0df61f263e87c", "bloodmoon_rival_m.png 617af9fcfd1d61ce582e41c84e71d3d1accc1bd1b504bf6c56b20e7aae6215e8",
		"cauldron_core_f.png aa739a8a5e2752f21e8c238d1483e5254d5ff9ee8ac7e4a10ca10d458dda0301", "cauldron_core_f_1.png f647d592c7bbf7348c4eb8221f0d2e7801017ff76b5ebf66adc95fc7cccc8afa", "cauldron_core_f_2.png 0d1c55cba04e206f0870d4ec7534b6034954cc3bddd1480fcd8529af1c9a6a86", "cauldron_core_f_3.png 2d9c48dd2a35d9df83cad01c4d91cc48ac8635d62f811394c1c348b748ecc5c5",
		"cauldron_core_m.png 10eeeb7d0eba3098c75b39655fbe79aa98b8c18fb1c58d48bb85060427570ac1", "cauldron_core_m_1.png 29775d58f6dfbebd7aeb104143f971f80789684d2fc4955127b41f3e748c6079", "cauldron_core_m_2.png 2a5bfdffa778dbd2f6bdd553af2fac0c1cc275402d35544087bd4feabdb0481a", "cauldron_core_m_3.png 13871ca744c54c9bce347049d3a9632157c05813bf640bea6d00b086e5c5366a",
		"cauldron_disciple_f.png 66fb3ee323493ca485967e2729a1116fb38bb697b35e48b10f639de0316a9cfc", "cauldron_disciple_f_1.png add2279a142a146695ef494af5ec9d4fb976d60300100d1bff8d126a4a293399", "cauldron_disciple_f_2.png 995237bab6ee4f12e8eaf7fdb19108cf3cfeadd10dd72cf4900512f1b44e459d", "cauldron_disciple_f_3.png 7d8f869ea5647a1c078d7a3f8a21eb17cd568a5e25c9b50c9ce29e4e560b2217",
		"cauldron_disciple_m.png 0d869fc64f0b68c0f97d0e7ae90ee0e2ed0c09d4a9b39ced699e4d512d1b1819", "cauldron_disciple_m_1.png 46ab0d5eb7d337ff65ada165fe0af4b5e5b401a706b28fb98df8f44223ffaccf", "cauldron_disciple_m_2.png 9dd0947172c1dd153b76c4f75cac7c72c79cde9720529111b5e363769916e142", "cauldron_disciple_m_3.png 0049dbb7aa8871e2e04e9791110bd2d70895257bc78fa0dd9764a4fe118fe01a",
		"cauldron_elder_f.png 5cd24867d868cd4e3fedc5d6441f7e77fe74fd92499bb270ca70123268311c8e", "cauldron_elder_f_1.png 3b4287ae12cd9cf8b82259beaff54eb740b6514d0475308b9efd710f92f69cd5", "cauldron_elder_f_2.png 30f1cc9b989a2620ba29f4e1c926e3a832fdfd5e00af44657c70e23040882571", "cauldron_elder_f_3.png 5128cb68e32c339d3252425645332701e624d97ae2a80875aef0c9734f116b11",
		"cauldron_elder_m.png 525484d07076d3aa2c648200fc1df3a9cc046dccddc23560fccf3a3ccf2d4227", "cauldron_elder_m_1.png fb103fb966170381fd9269cff559c8382725791668f82e0d9469e8a0ba2f4e15", "cauldron_elder_m_2.png 950ad166843759f503eb19e4f7236269ce8cfcb8aa09acb1e1fb1c3cfd0e60fd", "cauldron_elder_m_3.png 1c195532c94cf8475492b90c8c3db1504a4d97a81ee6e271f75a65ba7c17e850",
		"cauldron_family_head_f.png 388713b9e6361a867431980bd05d53ae4d5d64c86c43c7983a4746c1709a2c43", "cauldron_family_head_m.png b9f2e4df04f44167499b98a410fba3bbc346de8641783ccb5db069af46f8e4e2", "cauldron_family_kin_f.png 7a4cdd99c9320ae89957b45a466c1841b748be58975bff797f1a66c1775848b3", "cauldron_family_kin_f_1.png 0ec910c118230ed6354fe3f042abc3ce80f1ab65dd016feb80386af3a811e1b6",
		"cauldron_family_kin_f_2.png 8f3d6799269b67e96059e6747464157828ea6f65d904b25f6e21826045a9a1b7", "cauldron_family_kin_f_3.png ef0edd5f8806708a0a0bd9e428ec0c04ef46a50ebf9b8c4b58faa65080d51906", "cauldron_family_kin_m.png 1bd6e82753866a43b9fe0d178c9c99a1e5372a5cf47ba6ff0b06428a228f4c65", "cauldron_family_kin_m_1.png a7f28257883f8f8e230572bda007d7931650c311bf8317043dac73cc176d3aa0",
		"cauldron_family_kin_m_2.png 4b12be3aa45595b8cd9527da56fc974b4d493e728cda2edf1720915d5b91871c", "cauldron_family_kin_m_3.png 6c23a2d451997ce9b0dcef0453f082176a5473034b51884428ca6532dae05b09", "cauldron_inner_f.png 6dc7ac20f70b09002e77a0ec9acc7b284109c3c67af5bd4a3da9d6c7b9921eb1", "cauldron_inner_f_1.png 35383fee4f5180b892cb038ff7701f3ae58a7ef448e525cdf6d83ba6df5f267d",
		"cauldron_inner_f_2.png 58037b061104d21ce423257d45fccc64396def4b21f9a5ae606164b1b6fdc13c", "cauldron_inner_f_3.png b6b489a25b30d9e95997b7e9734fde7dde53ac3206cca648cb9ef4827cf62aec", "cauldron_inner_m.png 3c10d09ca9778a810736e4ede2ebee24fb67a8d50154fe1ffd6e9dfca8ef7ba4", "cauldron_inner_m_1.png 04e49a8d6ecea36a3aa5bcd947a46e5a6c0b9ce9f18b3ef0755f7bed4236884b",
		"cauldron_inner_m_2.png d9d52da15df15e382c034868eaec0590c68f4c2a676f8b91b0930eb938b35021", "cauldron_inner_m_3.png 71878c6692863451d93ae1aeedb036eb072c8317a8b677d6d89765c3760553d0", "cauldron_leader_f.png a0b917e638957226e8905e511839445ed1fca4f0a8e9ae77b9941375d7069d3d", "cauldron_leader_m.png f69acde00be7f29cbf61cecfec2892652a25898952e45aa87b6ce8fa32e906f9",
		"cauldron_rival_f.png 91d3f6eba4367d06afa6341d45aacbdaf09a5f0e7dd504e072b667e81820bd5a", "cauldron_rival_m.png 901807c6e44f2cfad51ac643615cd26739d36fc91426c1a4e364d1106595463f", "dragon_core_f.png f7850b38cfe0bbc1cbdc9ca6ef0b1794965250a86ae7a4b3d7449ee8edb97599", "dragon_core_f_1.png 4feac486d1d0a4021394af2b8c2c99682c8e84b2af96487366062f2632ac9f7a",
		"dragon_core_f_2.png 0bc0ce288ff5be76ef5abcaad841913fd7bb097222622f2aaf17aab3a13b673f", "dragon_core_f_3.png ee99ce05f2ddab34c8d2fdd3d4e8aa88f39dabbb850c55a29ce60f305f0a664e", "dragon_core_m.png 7ab4a3d9ad1ae35ba9decf62bee5efbc1c35337c83fca8034e5c63b402df9883", "dragon_core_m_1.png a03bbb045b09b9a240129e8eb52a5db6e452f366194be7e9b8ff2fd46f133c6c",
		"dragon_core_m_2.png 7a16573bc1fbad6b601f3bc415f888072775e2b87954c5c7e9e2b7502c2a5d4f", "dragon_core_m_3.png 7d34a468a066b298afda0bb587710b2641c4ea232ff5ccce249c3ebedd9408ba", "dragon_disciple_f.png 2f694590a0f0dd04d9099a1359a5d5edfd855a191ec80a57a40786977650582e", "dragon_disciple_f_1.png 0d143bc818583cfbf9dece68adee69c243d8ed39bef6bd248788d9937740a5c9",
		"dragon_disciple_f_2.png ac659ab049f53b6221302abb2f74cbfdc7b8a2ddffd9774afeb7d890f85b4430", "dragon_disciple_f_3.png 0fba4f4569077c5a96a9910f149ca207bedadfe5f304bcba94a21d3b812ccd47", "dragon_disciple_m.png d3456e2a08f39feccfe570b5f6827b5085c4ba9ca70afa2abf69164c85e7effc", "dragon_disciple_m_1.png 8e1d1c250096b93307d49af0aae702b308f00dbf5390598a91cb25e846de1633",
		"dragon_disciple_m_2.png 7efefafae0b1d12f8972bed1195ce703a725aa25be756ca32885357ad5e88ccf", "dragon_disciple_m_3.png 3517b04cd387a47243de6b18befe33c12bc8d74356856cafcb248a11c62e672c", "dragon_elder_f.png 75df7391e88999b8f8239ef68dbf4b571baf9175559cae3cb8355ae8f990582c", "dragon_elder_f_1.png 51c7caba2e7ae0c3ceb71a5bf8e759713e9420628d4b2f2f64b7d267c23a6e72",
		"dragon_elder_f_2.png 5670f3935fb7209927c57f3cb8fb8d639256585a877441736b4f9f2ade3574f1", "dragon_elder_f_3.png 6036d68de9b759b9af057c06101fd78f91ae162663bca6d37d57b437ddfea1eb", "dragon_elder_m.png 9239b2d66399b82a5978c31f92c9f6704cad98e067804d116e921abf5a8d1654", "dragon_elder_m_1.png 17cab8553d209cc12727d4b512687d2d7ba18c962004e254df79dfaeb13e8765",
		"dragon_elder_m_2.png 669c08aff80d147d61af2f6040e81110dca2b76122d96ca0ede2214435c58c8d", "dragon_elder_m_3.png ba53f1c28b0c1560e17d05d1498fcc71968055f11864520e07e5fc48d95dd2e0", "dragon_family_head_f.png fbbef1cdfebbf3f5596ee9a8675db49b13586212073e3c27e9f57fbbfb61f010", "dragon_family_head_m.png 624e657c62cd99ec913834be0d297c21326272363c96142da2dd1a63612790cd",
		"dragon_family_kin_f.png 290b072df36a203e557179c9c68c0e1b43d8507edc4d19214cc6050ff428c9fa", "dragon_family_kin_f_1.png c0fd26685d7521eca8a3970a4a74d57e4c1dd8ee3f521507cc24875435989e4a", "dragon_family_kin_f_2.png 37880a9cd0be032eaefe948302521bf39eb7fcdc90f331def72a61345d810d50", "dragon_family_kin_f_3.png e359857844b8f1074c3eb6371f9dcb5862d8725ebdd018a4661a0d328127d324",
		"dragon_family_kin_m.png 97aa035bfa418b3fec165cd5bee6a1693edb7cc2bcdfefbd10633d037252bd85", "dragon_family_kin_m_1.png 345eb8f7d95dc03b603362ab77bb0b26a8b6ff67951eff03601dca99529640d3", "dragon_family_kin_m_2.png cf20a82be227d5e798cca91c3eac0a22b90860989bfec2035f2930035e7f22cc", "dragon_family_kin_m_3.png acb3691c6c455c57839296c7103f55464ebf6ebb1059915b86950c812473cc17",
		"dragon_inner_f.png 6429018ce00fd32f7e7e528a9f2af80df7ddc40f3377c47de652c8f3b0b4c878", "dragon_inner_f_1.png 797b92fa373c408d1e94ccd4eebed81fc63fa9e674af92ffa37546c2f7150ea2", "dragon_inner_f_2.png b90960abf4f6ffa12b2f9a69b672850f701d0aef653918e1505207ed3a27249d", "dragon_inner_f_3.png 0cef68820b7258289a68cca433f577d76db494f5098d2fce2e36a9232f08dd41",
		"dragon_inner_m.png 07b70926123d34076a0de5eb40521c7e354a4b95eb73e448dacbc8a0563ea6bf", "dragon_inner_m_1.png 397112057870cdd1faea046abac818d2b1d55fe5c9ef6657bc901064cfe29527", "dragon_inner_m_2.png cf8236279d232cc1205982a109d84b5631a390cff4a476562788c2ab90fca367", "dragon_inner_m_3.png ac8d09b04d82e2a0b63f1adda0938c72ff58c96f06719cc90bcb094d03fe2316",
		"dragon_leader_f.png ce4f3c0899a0f7d183b528be10f1a372557d69da1b4f889964e47f7267386bae", "dragon_leader_m.png c39bfdc017d28b70893850c7f0ed9729b51e56bcaf7bafce34a6621600de4c7c", "dragon_rival_f.png 80550e40b46a7f830d771f2ac277a09f9469c10e3deebeb0964eaf010d0da2a5", "dragon_rival_m.png 25730f87e50bab3fdb8fa8faee31a6d8fb661421952aff636fa68bf82155a951",
		"emperor_m.png 3c30f8a443ce02169b3405d440832f68344fc0154ec42219e03e82d01b970b2c", "evergreen_core_f.png 9e5c502b43e98f387f879bcb3906f05ded4cf9aeec199cce9866e0c9d1e1553f", "evergreen_core_f_1.png c08862345ccf4f55d24b5dbedcac78a3f45909a0b88368bb4f1c11f1732cf216", "evergreen_core_f_2.png 9b22605408e38627c7a7f6fc5d0c52eafab79c0a14f2cf0c0472b598b87dd887",
		"evergreen_core_f_3.png 2a2b84831cc87ff686b372c7151b784b4bbdc5f75cb16905b1c41fb7418c3e22", "evergreen_core_m.png c826fd2362f1b4b655055c561abd0a5e434b608f0375dc04077a1962189fbeac", "evergreen_core_m_1.png ce083211860be6186f47d9d74961276515317dfa899ed138edb9ae6d98d50377", "evergreen_core_m_2.png 2144241cc4baaa627c2aae56258a53d8c3df8b0fddfeb5762f92fd7da9fc182d",
		"evergreen_core_m_3.png b792535faa033a04af194b67999b927e50a285cbfd2449131e1b838ddc874a7b", "evergreen_disciple_f.png abe0a46f125cff118f8c5d42a4457ecbf8d68e4f1133764fe6b6dd1d4499474a", "evergreen_disciple_f_1.png a32987bcb986aad258ab62e2815d99c8d1d55128ffed05ae750d6f67fdd7dfb3", "evergreen_disciple_f_2.png 128fb68eea69c47988e7f0d5cfc16e6fb0bf5f9568b55e707137b540eb4da258",
		"evergreen_disciple_f_3.png 56b78420a44c69c45fa1d7e4c16a27d765eaa0c27cfd85a8024641f0cedfbb92", "evergreen_disciple_m.png ceb859208969a6a5e7ecd4eb0646fce7a7d5cd46a2bbe8064836a5bc2697389b", "evergreen_disciple_m_1.png 289c2a5683f7cd4266d651e6eed605351b9566a79b1544a19781ee93dce63d4c", "evergreen_disciple_m_2.png 18dc2f026cbe6d1c10bac4dc31013eb0fafe6fd179b9f04d80b6897ffcc6f64f",
		"evergreen_disciple_m_3.png db1796ac59faaa07f7bd140d872b9a226add08ca4df754b424d4b91272a15998", "evergreen_elder_f.png 10f074ab4beb4da10d6eeb25daaae47963745b66a7d9d915bade8433e71a788f", "evergreen_elder_f_1.png 50b58917afbaa6c4577bf5eba896e0ef8c3acb25c221283fd7f7343e2178c1b1", "evergreen_elder_f_2.png 0ff98ad46c7d14708dbf01db91df792dbe2c941f31a1ecbf869bdaf248f48ed4",
		"evergreen_elder_f_3.png e329f361a8839d10789f0b18fa6fae748339845cd0f80d24e792222f2ffa29c9", "evergreen_elder_m.png 03dce3e91af88b86f0af264c52296837d82f7937d816a00edda39a480cba254a", "evergreen_elder_m_1.png bba179ee06914f340ea26d89fcb1334c22946598f885a0b3b1f35736bf5c3d03", "evergreen_elder_m_2.png e681af771a5a668dc78ce5416c8adb5ea2f83ae90b6c3acd686a3b8f5525af8f",
		"evergreen_elder_m_3.png c8dcee1c1b22e188a6d532f7a71d3762378239cfa41763b4ec574edb3c65ae3e", "evergreen_family_head_f.png 416cfde36caa523e06d134c33bcd9cac5958ce5b6b55f7d2029f36c61384aac3", "evergreen_family_head_m.png 7af0ddb2d62882f1c7d884d31c8dcbada6468c66254f9548c261ac07ae837779", "evergreen_family_kin_f.png b93833452c8579666069b910d46ddf175574216fd4c007f4e750f572c33fd35b",
		"evergreen_family_kin_f_1.png 813f7b79772c7708d2053c85c76a4b76a6c72326475a5cb33fab995f951d1c7f", "evergreen_family_kin_f_2.png 3a8c8ca548538f99079f0f3d2b068639add4caa8f894ba3ebcd6115835915f2f", "evergreen_family_kin_f_3.png a327f187593717bcbc4d3a95b1a1c7b102860af39bf34833ec449331809e7d28", "evergreen_family_kin_m.png 49b2d2073b1d1852437cd540b0f1ee8f51793c99de0a41180fe2b294693770f7",
		"evergreen_family_kin_m_1.png 02ca4a989c2cbb322ca7cc4e2abac2a7492d8d213699d9bbb3322cd46d2bc2f0", "evergreen_family_kin_m_2.png d9bce666f6b7e225e975f793390366c4a493c25f71045997eae7c99c29a6b3b2", "evergreen_family_kin_m_3.png c123ca32fc65af06e7a955c526cd3e6222402bbbcdbaea6e1df67b068c2bb9ae", "evergreen_inner_f.png c7249f6625b7b73a1a96558187574d1882cc2242caf7c1777dc776183aea5e2d",
		"evergreen_inner_f_1.png 85eeb10b526c59916eb0470ac3f346d58848e1e7d3af414a828995eae1de59b0", "evergreen_inner_f_2.png 497092ff084fe63d440c5142d6194a0e38d2d760541e002f1f5440e3d7b55bcb", "evergreen_inner_f_3.png 98a522512847ebf726985e5cdf6c57714a65714d0145283594ac5ac0e7d8116c", "evergreen_inner_m.png 57fc561fd621aad251fde550e7407604f8839c48426e0d4d4de1ec84a2b2749e",
		"evergreen_inner_m_1.png f8be7c66ad72d3f0293e9d015f54eda4695877528dfe9dd3345052eee1750e5d", "evergreen_inner_m_2.png 22839251857b68c039f7c136a2e59314f4727d891b14e62dd454344b5eb750f6", "evergreen_inner_m_3.png 610caf156595f235149a140269c885a5d2cc6334b9bc46b498fd4a9ab4308a79", "evergreen_leader_f.png 7a0547ccf7bbb45d1e40d97577a6fc014f9589b1499c0333f7611c2411071d6d",
		"evergreen_leader_m.png 8e9fa81e7a9922cb8d09797a879ddfcb14b4d8043ea9979fda9f821924369a97", "evergreen_rival_f.png a402a8cb657a4acad71831bb91b05996068338c78fbf2a26a9a4cd724cafb985", "evergreen_rival_m.png 7cd9565fa14754a5c1e993ddb98231cace6cf26d5c4379a45a38703e881118bf", "family_0_f.png fd3fc93f66f6ad4a2fcda09e4f3a9aed391f7dcf59b121c271f738def1157f09",
		"family_0_m.png 14c08acc58aba76d7dcbc0cdb6251980f9ee0647ea3e14c61175d26ad235ec04", "family_1_f.png 257542fa7073e22a2bc3e001e1ca615c605e707ae239dfc9e6816f418e8428f2", "family_1_m.png ccff641caef2e02d16abf247dea1db8e2d60334767ba25e953eb9dde7e3d4efa", "family_2_f.png fa22ce6fe77d9e3f4d545676340cbc15e2cd7d7111e20b9f48b712e5174d15d7",
		"family_2_m.png 53d31bf30261f9e8e39378006f64cbbf483ab8fbe468ab99833db3a0fe613eff", "frost_core_f.png 073d374386f4fd2cda626ed73923a9854b1051a282f9b94d80fdb29eb410bfca", "frost_core_f_1.png 1ce3317f1e96b34315e5b9f949c3f49407f483e69dadda5e11249949830abbbf", "frost_core_f_2.png ee3225e70201f244f3988ca2216704f7d7144810c69e1c546957425362839b84",
		"frost_core_f_3.png ef881e09e5e0e53f808e7f6e9e424c18b68f217de74388028ab4e4893fdf517c", "frost_core_m.png d16ccc013c59a68035c5b3238c1e40064ac7e2e20183a0a9facdd4351d585b57", "frost_core_m_1.png fefc7981fe8c1e6f4cae966a822037415a0ca0f9a2790596eb696612ada419de", "frost_core_m_2.png 99ee6b87884659b9e28a12893e1cb45176e00946511756431f06c0aade524d37",
		"frost_core_m_3.png d8b728491bcfc667610990de6e329d20abcaaed7bc9aeb2628ad81c58b478b77", "frost_disciple_f.png 6ddd2f2467275cd895722d33bfcf56132cd51101a36d8fc4adaaee295976a0f7", "frost_disciple_f_1.png 5fa39d0b61c79f6c9e0c555716cada6368fcb5415d262bd3a72340736afb2f99", "frost_disciple_f_2.png d18e9966d189e3242e772073c74694c3f8dcd195d56fb95f188bafcb116fb3da",
		"frost_disciple_f_3.png d4513e014730ff31f2a688c200f872fe9102f64db35bef9eea4d12cf83577f8b", "frost_disciple_m.png c2dc69e4995fa3479474a085ada5202e392ff6b5b8fe296f289f696e61486221", "frost_disciple_m_1.png 35656dd1dc0ddfa0efba8791d00735e824636f9e72cf860fba18cee4bd5f82b3", "frost_disciple_m_2.png 15165337ecd5bda4aa38a38f80ee43b6cd8e2bf6ea0a5366587812a7868f8df6",
		"frost_disciple_m_3.png eabb422ed93cfd6472971df660d92199e87047df9f2980dd5b6a7b1ffe4a5438", "frost_elder_f.png 639328089236032b40934378a9fc1f282d5b8f514c1490d429879eb232c2f2da", "frost_elder_f_1.png 00b26162f99adb8983b93e04cfa4189f62ef809f9b6f5afa17c3785a904f03c4", "frost_elder_f_2.png 535c97550223c7df1ee8becf0abdd25889a81b658b3125d008ed1003988cc426",
		"frost_elder_f_3.png c4923966982a21fefece067465da33c101569efb6b84b0b8067ea071a5a7b1ad", "frost_elder_m.png 40ed4b7ed314993010d773cd981910f8fc12acf12ee974fddc22b729cc26ffd9", "frost_elder_m_1.png 2c892b1c8fa11233dfe4a4535e8a5e54b35b804ecfe761b3190ccd220fdf0e73", "frost_elder_m_2.png 2044b83e087e3c0505e87d4160c01d37aed76bac315f266fc1376c39742d3f0a",
		"frost_elder_m_3.png 0aebec9f4585638156682af50403129e9bceeb7908c4843a872387d0eecf53f4", "frost_family_head_f.png a849e8ca667fdb999156c211b940f4c90cde533e628109d66ffcecca96fe12e2", "frost_family_head_m.png 9c21022a7fe9105da53970aa6c5491980d33e3acd2ad9bb55468848c83f57514", "frost_family_kin_f.png 34444c630da5a0db69dd02cf4df5e984618f3489ae5a87e980d27af2f6e97919",
		"frost_family_kin_f_1.png 64a805285e56d5d01d153193d4c54b42e41b29f01997112f99ab28ce18164ad5", "frost_family_kin_f_2.png 34d5dc9e7bedaf2fc591bc07b7b8f4508124f12db1723f5a79466362e635b0e1", "frost_family_kin_f_3.png c17e3a43e510fa222070758a31b4bb50c511d92e68483f23c1e14a61c001ea95", "frost_family_kin_m.png c7702f9f1fab591f494028e049664ec8d4525d20c8d34666f4962ddb883b2eb8",
		"frost_family_kin_m_1.png ae90856f577dae3bdd14bd3fd60b4523923741fc749ef0aaa861767ffb532d24", "frost_family_kin_m_2.png 3800ef5b2f8240e8299fed349c360aa25b609a34f89564658e582a319e4e3456", "frost_family_kin_m_3.png 3f4422f662b4b937991e608f512dce93ff7f2e542d3afa2da2dae902b695c177", "frost_inner_f.png 5615c4f511462588ca19db626ec45abe6e3eac8724fb9fbafce270b2952c6a7a",
		"frost_inner_f_1.png 0d6037f81af4d779e1381f60ce28edfa907a83773e45a7c89c8cd58ca5532e0b", "frost_inner_f_2.png 88c727505a9a3fb595deccc861d16fb730e4ddfed567c76bc266602814617cbd", "frost_inner_f_3.png 47860e702a884dfe15d2ce0d3fa1ebc9fc8f5bc0ebf721444fc8707b43c4f96b", "frost_inner_m.png 05b5f508dbe3cf110acee8c2708ad237f290f734fdeff0c5251845b58371ddfe",
		"frost_inner_m_1.png 36ce84d4c8abdbca742d0d456022dd90b6159e04166bef17078b3b1923abcfcd", "frost_inner_m_2.png f144fb885e95ae0090027ceb8afd0baf35a9e4dda1b359774a1d08ad8e48a7cc", "frost_inner_m_3.png 462712084cd61e2bf5ab3a0849456ce9b5da2f47c3fa97d1264737f6b294f0c8", "frost_leader_f.png 20973ea1ef1fec569f1b05233022cb420f400b42e40dc39534f0f534a1a19638",
		"frost_leader_m.png fae539cd73a5972034512b52e4d74a6405b742a5d8c0591afb17ee958d62d174", "frost_rival_f.png c5204d1c13b2e0417098c64c02ac1c551ec4ab834a6cf8a9c70c26ff3377e764", "frost_rival_m.png 5825bc00741f6040994af021aa7c54a94c26f9b8f5e648865d2c5b4d05d65dc4", "furnace_core_f.png 9eea5a0699817d8bed59d325b5af3e4660987cbbc5b0aaffd8780c7964d67e1a",
		"furnace_core_f_1.png 095624dd54a1c3bd2c9cfd205b93e4466a8a2a6e30a9b09d867bb688a4d3ee5f", "furnace_core_f_2.png 6e3508a2724a0405d43f9a1e12f8d14360a542b3e13b0cf03a9537d4a5009438", "furnace_core_f_3.png b839ac631ef1ae6c4300da1cf61f2409b6b4e0dc21f03a2e8c6f4e04d27a8b09", "furnace_core_m.png 2d5ec92daf26b08a934f7b4c412721b8257c810e30c486146f02448898bec5d8",
		"furnace_core_m_1.png 8444c88c8220a2ffb2b9cb1df5a39689876d3186635655308238c7d9404335f9", "furnace_core_m_2.png a0324c20999f14f25d0d3b0e396e7417d1cde586ba64d3d7edb5ffe4fb6966a2", "furnace_core_m_3.png dbb6a0ac4de7022e1ee3cd70ecce9d003c3466add71aa0ca64eb1bfdfa504169", "furnace_disciple_f.png f2dc3f1f96deb48367b2de4603615e970ef2dabf49c5e32f86c04b017b5ecf30",
		"furnace_disciple_f_1.png fdd0c33fc4908dee1f9a21efa488a29ef17232c38f70bb1038f79b5dfb2694df", "furnace_disciple_f_2.png 7f804c7024e38e411ee5a22a069ad1111a2b6d00378cd4c8ad93695dcce3dc3d", "furnace_disciple_f_3.png 7d0eaffb28eae177d8d6adc3621265158d39c701816672c48d7190ef013ccc0f", "furnace_disciple_m.png ad7a2a4f26cd2c3800abe1d6d991f1fed6e34c727a2b4d284b205b56e773efa7",
		"furnace_disciple_m_1.png 4f52badf409b48a69608ef7a53df4cec2758260bb82da7cfa7e733cb6bb94c68", "furnace_disciple_m_2.png 37cc8b12da89e1ae09dcff3cb5b8e00377859a4c0b21a9b25f59fa06e4556243", "furnace_disciple_m_3.png 64892f01c416698dc2da3f03c4afd5c974f91584d0e42ecb86d8442d373f1434", "furnace_elder_f.png bd90bf7128ce9d807d45b64f44edbc6b9199462cf468c90e9d988b58ddc6e5ca",
		"furnace_elder_f_1.png f751bd836110e3b8b0afc6603481f74901e30e25c0fb6bbd30f1306f6eef02a0", "furnace_elder_f_2.png 63ecdbeb7c7183320d34a3478aa5eed58b1a538cf372bebdff87b1c6c00c71f8", "furnace_elder_f_3.png 5dd5a678fd8bfb1339fb9a18b86f0807f9c49602f2bf3431ab36a048822d979a", "furnace_elder_m.png e74888d25560eb939d5e578b8728d9b22f5ca0e1a9592634965acc680eb9fba2",
		"furnace_elder_m_1.png ff54dce7f63200a1bb1f269fbe51815ebea5fb7760836adc936a8df3b464843c", "furnace_elder_m_2.png bb47e5ad73a1599e741659dac11ba503c25852d99fcda5caad3c7e79a2256bf2", "furnace_elder_m_3.png 4f83ac470f7d7819fe19f7a116f3cf5fb610401cc11a7d4506f39853c325fa9a", "furnace_family_head_f.png c6b1af7bf5375bccc3a7adbd67e4dbcb4dd89fab73495cd41c56dea7b3ef6dc3",
		"furnace_family_head_m.png 93934b1c9ab128c83a3550e28c997feb5ef30955dd25a72c49672c997511b499", "furnace_family_kin_f.png 289a0fb5ce226e69b01c24de76e7435168ce3d5dd087d34fc76d7af01878d9a9", "furnace_family_kin_f_1.png 02fd830451e998afac9fee1fc4b1cd0d953892f2187546d4e1f5b5606db6f886", "furnace_family_kin_f_2.png 740f1f019508741c776ffab0196182bbf6c89bba7633fe2037679a00541bfaf8",
		"furnace_family_kin_f_3.png e6eee055493bd561aa80c7d1200e44576c58102ac49c5911b3f45775238d15d4", "furnace_family_kin_m.png c898fb7057d706dde07f3aeb5b017e70839314aa20f787c135d098bc94012f76", "furnace_family_kin_m_1.png 7d2a0b213c1b6f064d1a4d8b5977366f671e3f863e8f53c958e4bc42c5d04592", "furnace_family_kin_m_2.png e646edbcade1d364760902580fdf68d9d16b3e67cd6a9ae61fed57d853657920",
		"furnace_family_kin_m_3.png 3b146cb83825ef94281fb2136c2bf78063cc169ee2e633a252154e3cd16d5b12", "furnace_inner_f.png d41994ab96265208d07f60d3f7d2542aba129bf199fc0c4bdb840027c4a24796", "furnace_inner_f_1.png 7526dbb8027b645ebad8595caee946d9781334e797e6fbd8d501b29cc34b6426", "furnace_inner_f_2.png eddfbd8628fc30621da5659be791e55b0010188aa7ed9635b2db2593ac137e8d",
		"furnace_inner_f_3.png e5bb26c52148d738138e2683c7b9762bb751bd6cb01e9e25af64b58f883a0e2e", "furnace_inner_m.png d1784f5a7ad95e2c551181fcdc134ba1511a07df41a66553e51e4f330d05722e", "furnace_inner_m_1.png 877a478a3981ce05b6e96333a92615837674bf68be8891dd66e074d8141e9a6c", "furnace_inner_m_2.png eb2b02b0c3e71582c6740f48da2dc118636e2725ab49d69589630cc724ebc3f6",
		"furnace_inner_m_3.png 58b688decbdefa3fc8bd311a95d0e9466d0239b436c1b660c2c959cf42c1c8c0", "furnace_leader_f.png b40feef25df2eb7280045ba5dfacf31ed819b57a1880b56943346d9685cc8ddd", "furnace_leader_m.png 59bff325839945195370e8d1505c99eaa410baf5e4161f76ed0588129425b20b", "furnace_rival_f.png 847a37600a7794e1d8aa845cbc5b7d24466441c5d5ead7208807d2e12beb3ee5",
		"furnace_rival_m.png 1b43698caa36a17a69042196ae5093046a362e6337dd8f3349eb0fcaef45bd63", "guard_m.png b13674eadf3b335ff46f1159fbd442cef5baf9445bbf8f1a94dc85af6b0664c6", "hermit_f.png 606421b74bab433e3c692575e847f56cc84098a8d9cf6cb588f257272a710664", "hermit_m.png 78a393d2e774af022750110363f0c49e03f9a32c7cca3aad54f269eb2ef52351",
		"imperial_guard_m.png 45b0c5634a12be7c77f3d2a9bd614549132162ad06f7f5b2e4807c917f777589", "innkeeper_f.png cad0a05cfd4380b9b4d64f9f2e7d9a5308dbb8a07a2bd7973a9946e5906f5de0", "innkeeper_m.png a95eae35fb8a02d4c0efa5f4490959e57e5adb97dc9db714a97f97299effff70", "ironmountain_core_f.png bb8834ee45acc09213baccb13ab8448c08807b05c4419cea7937ac733ef32c85",
		"ironmountain_core_f_1.png e5a247098303b2e559a8924633029cb098a5c291c1981af360f7d4dfab47d750", "ironmountain_core_f_2.png 01b2961c2264e3cb1f682ccb712f2d996995ef0fbb1753654149d11eb1182a15", "ironmountain_core_f_3.png 1c26efedf2768009bc2d34b53134935a2d7529d6f778ae49ca80aa1aa692672f", "ironmountain_core_m.png b7a6fc789375970d689a15607be43ba575913e41c12e70b748781a05365c4da6",
		"ironmountain_core_m_1.png 60c34cae82787a5fdc986b3130d402c13be423d8a9456a4d34221cfd2fdf3846", "ironmountain_core_m_2.png 4bc143f7ea1669df0e3e15dc295ae8e357f6eb64fad119330f5ebba4242496f2", "ironmountain_core_m_3.png 369abb6c2d5ef2c7339223129143ee74cbaf24d6f00c4788754cb544434f29b9", "ironmountain_disciple_f.png e376c41d05e2acbe6a39661db32e26f87dfe772ce0a5f9cfd9bc78373b90a4fe",
		"ironmountain_disciple_f_1.png 5b289bada36fbede75725dcd20cc8af5260f03fd8962f664e1cf2bfb24f72adb", "ironmountain_disciple_f_2.png 5fe2ff5fca7368ff5698604a8aa146d1569a56e90e0de86da07df9c29aaebb52", "ironmountain_disciple_f_3.png 6b75c75b4b1e07e7a5a3d44dc1cf3393089fbc1b410e33268e5a4b90de6878e7", "ironmountain_disciple_m.png 672eab74808b03987c3089c9a36ab5ac05a042aa90eddc0f4d42e12c128775e5",
		"ironmountain_disciple_m_1.png ba061c5313afc1a785abd185f9c3da7e0e42fb29ce27e76e91b327da928c12f3", "ironmountain_disciple_m_2.png cc2342aa8091b7e97ddf700395eb373d7d4c52bdabfa16d70ad29e6d74c23610", "ironmountain_disciple_m_3.png cb1f73c5ca4b94c1c093bfe45dbe7cc6f2a99fd4bdc71c84dd46b46b7f088a94", "ironmountain_elder_f.png ecbbf0c7d93c358dc5e96bc9d499c80a2584cce6e17cde5af3a831cd7855c10e",
		"ironmountain_elder_f_1.png 66a69c3d453260603770a0cc42951aa83f82c6da021957bd7716d180b7b68e58", "ironmountain_elder_f_2.png c650d65dbc90d8f846e3dd4da382794da21b17a4d4a83e1ed7a2f1a0bc1355e5", "ironmountain_elder_f_3.png 7b72b6dec2b6017ef4b559466d9580d1d5890c729edc2a5a146754e2a4b3cf8f", "ironmountain_elder_m.png 85eefca87025ec92593bdb7a23455c45bb437b838785b70e7fd4c5b86c7878df",
		"ironmountain_elder_m_1.png ca28a54d805f3b9695f5058e25f596a87766546ba9639ab893fada7c0131a5f7", "ironmountain_elder_m_2.png 0f834bc9752f0a7b336183ce6e72eb2ca001bca2ee8c8178de38af195e312bdd", "ironmountain_elder_m_3.png 95362981814a34779281dd1705e3173baee1bcdd12e4773e1e49ccd73252bedc", "ironmountain_family_head_f.png dd35667bea47edd26e91c12e5e25fbf38b3daaa33a0ce938d404dc2e2d5b5fdf",
		"ironmountain_family_head_m.png 6fb9c751d2a25926c2859c4ba9ffa9e4e37b5e08eb5adc9d6b3116761d6ca5af", "ironmountain_family_kin_f.png 8d10978895f05fc68beb4fa968852a3dac6e963de044c036c2dc6991bb22461b", "ironmountain_family_kin_f_1.png baad6840255f759594f3151002f99a2d8630951abab3dd0d260c8c6e89e57cc8", "ironmountain_family_kin_f_2.png 76d1530af67a4bd88aa03226b9c6b011e4060c279c3d15ad67d825811b285bfa",
		"ironmountain_family_kin_f_3.png d3b57d604c32c637b4a0db1c908594843110da3409053ad85e12db6f522a31fe", "ironmountain_family_kin_m.png 09f975ad44ec59994191eb4047f5a23dc8883332567da424dd5eff78ef6853fc", "ironmountain_family_kin_m_1.png 7668bceaec5c1d7aaa9f0f90caa5c31fc4df6f02e12b64faf9dc8eb1ba201506", "ironmountain_family_kin_m_2.png 88100f73524eb913d61566180bf91e46f29fe8c525ab52d2174443ae3e0cf635",
		"ironmountain_family_kin_m_3.png ab428e6fc317c46ac30bcd68ed226cf71dd35c8e4c97920f95accd9369874f72", "ironmountain_inner_f.png d369f297ba7232d5466b633b76fbbd8ef6a80e65df364a9bbc9fd91512968eb9", "ironmountain_inner_f_1.png 1cb04858c2ab133315805fd323c5bfb7a34d71a29600b3b6fb1120fa30811899", "ironmountain_inner_f_2.png b18ea471f0bceaaee41199867f7c79b159b44ae3059d645357a1d5085174d170",
		"ironmountain_inner_f_3.png d86df8beb66b68d052b71b5023735d2462d06d7f3d2b982c44d1ab9b280d3d77", "ironmountain_inner_m.png a3212ac95fd8e77880151460ce76869fd32e3e502142fbcb06abef14feab5011", "ironmountain_inner_m_1.png 44cccc835959722cd28b1f39f994814c99b54e2c3d0f23f5f90a6ff3401d0b71", "ironmountain_inner_m_2.png f1f08176741a78e489a4a7084b540a2891bd8d0eff34af8ba3b019ca741696f6",
		"ironmountain_inner_m_3.png 2003a3743f2f0ff2126ed5efc9db350217963542ab7b6e06fb92e92cfe076ef5", "ironmountain_leader_f.png 4bd10991487166e1acbe5227c3eb08a751e85b5cfa6e3254a6b7e01ff076c993", "ironmountain_leader_m.png 5603cbdccacdc39b35cd0407dca266bf005f780ea8b554743fa74e8d7d9481f1", "ironmountain_rival_f.png 3a1468c57c3adadf36f39bf257cdf6ad56bb09a342df98d1f6f4f2f89d225239",
		"ironmountain_rival_m.png 417f7ad71ead66e80a2d225f5600e708bab410c077a72a23d8b0709812e63f6c", "judge_f.png 79dd52ab9508995b01b52c7b0e986e8250ef29d40746c24ab44100f78cfc33ae", "judge_m.png f442bfb09b1fc951731c7c3917446eabaa329550825f72c87cec6794082f75e9", "martial_hermit_f.png 8517ea8cedf30e3bd7455b684665c499134a06e63772c229f83760ef1cd5a163",
		"martial_hermit_m.png 9f179b5296ce5e8370a765d08a89bd16c328fc7d54c89a1072a9ecc5789f1147", "merchant_f.png f539ef9363f24d7712d2918058667fc1c90eaab9876642ef94d9867698774539", "merchant_m.png 3064d9a4f66ffa16f4c14479a2d617280cb47961b82944bea237397c2596944d", "phantom.png 3418a4060c3c69e1fe395b27b583698642beedc725d9600d9bcc689da4fd0ccb",
		"phoenix_core_f.png 60c81485cb89d3506003f8260c1b4bd6421fbede0f3e17183af199fb4c3cee18", "phoenix_core_f_1.png c37cf07397354442b09586e7e6627b35d9723e3d26dc4c25a1edc6c913252153", "phoenix_core_f_2.png 4f14cda30894e4a61fb3a59c0efbe595f96cf4ab336a4fc157107b10557d4880", "phoenix_core_f_3.png 46d0f56955cf25f2654ac230cc53efd2ce5ccf1601dd5c4ce2982a4012043f82",
		"phoenix_core_m.png ec60348d23684046671b263a24442026f9940497663bf0a86b35256d4d97b7ca", "phoenix_core_m_1.png de6700729bd20cdbfec022443cd8d6265ce165e09bc14ebebb6d46977c3ce2df", "phoenix_core_m_2.png 53ecd4062180d7aac4cc7b990132ebe99e6c56d46cf0f429fb1ad0e19ea28a45", "phoenix_core_m_3.png b5835f583720290cde39ee8545d8b0b546a99a3ab803fc40751690ea02932932",
		"phoenix_disciple_f.png dac104f68a51cb0d1e713da57715fb6533d5f7fd41cbe1b3859d783e5ddf7041", "phoenix_disciple_f_1.png 1ad147f6fd1f80121981b32e152f4b52b22b4d6946d81670c5e83afdd92c05fc", "phoenix_disciple_f_2.png ebfcac0602ee1dbeae4183042f60dec913800c4b1ae509c3b989689d97c449a7", "phoenix_disciple_f_3.png 8f03ec998711c7e0efc125729648e93b016aa296f666bbd2981d03ef8589087f",
		"phoenix_disciple_m.png a87c1dc15c078219bf35045a041fbf398a2e55ad6a9f9d6398a9aaeaec1fe499", "phoenix_disciple_m_1.png 10654aad70aedd4118fe64d65a8447e69b65053859aab5c08693245449f77394", "phoenix_disciple_m_2.png 66769cd0fea88af2d967357f9a97ba00275a9fd3a332ba566ec32a564ffcdb32", "phoenix_disciple_m_3.png 3cc4aae82f623224d5fd8540bae8160e20bd4260b98b3f4ff56b80a413d3d290",
		"phoenix_elder_f.png c12a6d7f086f489af40d74ee27cf1261ad93018ee6b6ea6b473c23120875594b", "phoenix_elder_f_1.png fcdf2613f8d7eb02a798c561a2bd945bc87f170ac7888e45935478ab966845d3", "phoenix_elder_f_2.png 93455f708cd15c99a35f7d6654c0afaa3609b9e8a9c10ca9ed974cc1b8fa3c53", "phoenix_elder_f_3.png aff1f24f80640e3a5daca87c29a1d784c0266acfbe9c9e7630f9b90fe5e9a653",
		"phoenix_elder_m.png fb795cb249e07d7234ff8504551a4d08a716f8acc18af9f4575162d21d0b8387", "phoenix_elder_m_1.png 4d4a7ee3f1ee73215a104c8cc2ad295f512f755c91c75665fd793da06051aeec", "phoenix_elder_m_2.png 7facf8458f3510613c629a2e68ee27c01d089caee800945eb889ae866a470ca4", "phoenix_elder_m_3.png 2e2c7f4afbe7fa969d8807c86f557e497552e4fbc406d711e298ed3ec29b06d0",
		"phoenix_family_head_f.png c9ffecab6cdb7c122c7e0b68ffe28903cedb8a187692e0b1fb52d7b4b04b4d28", "phoenix_family_head_m.png 9a848449a770b39ba1c9ef21470d08b32046fe7b7602bce5841d857dc5ce690d", "phoenix_family_kin_f.png a068ba61b375f62692d09bfdf199152f878cd9f8d43b8c29bfd7a53573400001", "phoenix_family_kin_f_1.png 0f9266300f36777bee51848f1e6f03f7d0edc8b8f1af71aa00050792bbeaa9a2",
		"phoenix_family_kin_f_2.png 42ec4c9b6cf42015190ec6a8fb1ece2060c267576ce7666099b31501562cc5e4", "phoenix_family_kin_f_3.png 83da0df1063e6a89d3bf6bdfab1a928d7f42692b1e63d2c9859e9f1daeae0020", "phoenix_family_kin_m.png 8eaf5fcb65db6ee494b2cf72e94431853b415137977b94c926abe6c12c0f0512", "phoenix_family_kin_m_1.png 2cce1fa8f20c59ef539b330a85dda61aa68a80327157d934069f7b1b64e3ca67",
		"phoenix_family_kin_m_2.png b8e3a976f78371621bd64e8b3b9e2e02c3f439373fdadf4039fa444e1792b7b5", "phoenix_family_kin_m_3.png 7d71118e41a90c77f14c96a1fad090e74062833414d5ef8ffcb2a7fa09b708dd", "phoenix_inner_f.png eab8ad3b56a0f36887ca7f58b88a523f419ee406c9a0d35788aecb2c3dbd95b2", "phoenix_inner_f_1.png 06498be87728d0e25ae6f9e768968f5840866c132904088b10d1f30f161d5eb8",
		"phoenix_inner_f_2.png b57f39d69fa4f996ddfe081b2f24b485b6dafa29ca3b45961bb0a2f0c1ff3ee9", "phoenix_inner_f_3.png 01fffc6c418207f72b5611144d644d2f6bdec5dc0e0634071a57a5adfc713d77", "phoenix_inner_m.png 3a9507077209266c2fd0dccfba7212c7a58cf01565ec0ab8d160b90e1177ff43", "phoenix_inner_m_1.png ad36c2afafc85207217da211eb46b02b6781ebcd073b6c2532f89777cb5eadca",
		"phoenix_inner_m_2.png abecc35ee9ee329ac51d22b5a5011583571032b144914c82f2f3b7bc37eb16be", "phoenix_inner_m_3.png 34e6b6d03daab5eaf6c3d8411139d4410234f629134232ee50771ea702d5df98", "phoenix_leader_f.png 32623db3807f2215ec71396c4b7c0ad6cec83902a029a692c4b9b5fa75fbca7a", "phoenix_leader_m.png f7517cb17fbe77b842fc43941cac3a789850dd1a8a4bf608293d657f5aa950ef",
		"phoenix_rival_f.png 46d4899bbb070c1b00710bada7dace32e31e2c302ba97b5b886fc7de5ea4bcbd", "phoenix_rival_m.png 292a51132bc7d76a3e9e339f866e2d71489b9847ee1141c8816d1542109c0705", "poison_core_f.png f4eb31b0c682a9c56e0d97e42141f391942cf01599e01896ade628b212af5e38", "poison_core_f_1.png 1afbb68bcdfe894f41111e1cffef91f30ba248153f20dcfbad77f89460e54a1d",
		"poison_core_f_2.png beead390fc500d92f1180ed2b0253a7dbc58916e9652574853e1f4188f902603", "poison_core_f_3.png c4af7937c45d40904cdc6cc0246a4bbe42e766dc88b5056af350759d7bd548ef", "poison_core_m.png 23187734fb272ca990b097a14a0b2bb303625b9d88cd175a5a757241a6008374", "poison_core_m_1.png 557941bcf9bb4eb41833490c2545629572501ab0447b63aaff62544584bdef70",
		"poison_core_m_2.png f8201a0b364fc9123499f0089d393eb11b0204f671fdbcf45d5031829f483210", "poison_core_m_3.png 7b68a1c54a5493a46218c2499dc108c55cb5bd3d5bfdbf14982627877c2c4797", "poison_disciple_f.png ff9c6b5d1f74831c6b34f88f89041a0ce55e174a1767fb51704195f46c2de96c", "poison_disciple_f_1.png 226bbcdc3ba52ba8201d4efea2c22ec7471b185dbe6079fd2dfbfb4cbc4c5413",
		"poison_disciple_f_2.png 915da7f7e8ce30b9011c2491b34773e4a581bfa1ab27d04882d310c5a9087896", "poison_disciple_f_3.png 9470c89b757c1b623808039aa0fea0c4364e35328b63bcd3326730d3d056e81d", "poison_disciple_m.png 557fc5d97a31cd1b0e882950e9ef50a7373757f834d1d0636e6c139a91191eb0", "poison_disciple_m_1.png 09119db497771ab830b76af628015a46e15bfe60a9fea40b1ea46b79c50df6bd",
		"poison_disciple_m_2.png 5395296dfd4afaffe1d7c681afb6ad673b5d5ac85801addceb8c72b617e67eaa", "poison_disciple_m_3.png a9049877e50552e9d790dae4d0354bf8e1574170e30d44edda70e5ef15a63ac7", "poison_elder_f.png 4a94ffe4186af3b665e7b5ab182ddfe869725616d850e69791c84a9f2351494b", "poison_elder_f_1.png 527686ec22244bf76ecfcd85137e8f61f8a1eeb38537ba7bb3a46b32f876d55e",
		"poison_elder_f_2.png 9c6ca3498b6458bc2ff8f1f8e5ba4b19c024d9cb777107d55cd3e8f624d540d6", "poison_elder_f_3.png b1d4ff18b22c0e44e926cad5fa5007316ab40777dcf2585342d91c7e69e3199d", "poison_elder_m.png e8b813ef6a74d72d5c3834f194585d15260e79346ff1d8711507df22543ed8cb", "poison_elder_m_1.png 3c724264f8bded09c582654b27f483eda03badc058c87bd6b7db8d04ee77f217",
		"poison_elder_m_2.png 434f3ac8ceb7e85c99794eea775ec00648e1b3ab9940a49c0571cf84924febef", "poison_elder_m_3.png 4bcec4d52501ba073396109fe0fc3049e8ff62d7c70e406845fdbeb00724371e", "poison_family_head_f.png 332d7cab4b415f77f97bbc367594fdd205882e8451b513e3ea8e9a885c6382dd", "poison_family_head_m.png 1d206eeb488ee16026b0877f08d8122b70d6db6a2e991b18e0fbff4ec78c0ded",
		"poison_family_kin_f.png 7aa9335357ca48ed78862cf777ede73ba654b74d9bce1a83637c26da82103d8c", "poison_family_kin_f_1.png 1672f72e01313c48c7f6ff58e5a6439afbab26e3d5eefc6a1798a3871145d004", "poison_family_kin_f_2.png ef9dd61eca2dc7331a7657b44f123b463cfcfcd3c9c560dd6ec874772b738591", "poison_family_kin_f_3.png 94207dbd0fb47c7da1171ee70279144970764ded57f1f3a5dfbaa5918fd6ae69",
		"poison_family_kin_m.png bb58121c2e3cd8da95209b3d60c3af629a5be83ab7cbde604a2f066e7cb931f3", "poison_family_kin_m_1.png dfa8521b16695eb458f53474c0a60dab743a028116603ae30982fc8e729bf4ac", "poison_family_kin_m_2.png af230ca92d3fd8eee3944e5cad68a30ed41e4aeb7adfc9c10b7f36aeacb2f263", "poison_family_kin_m_3.png 90248b6ae59571dfae1668d84d8f42177c14f085034c6f5445f5ef427aa878c1",
		"poison_inner_f.png c802b6d67a96e75f30decbccdeefb3169f314a903fae14f728fd4808aa6abbc9", "poison_inner_f_1.png f80fc873d182ad29138a7a1fac5457c4b7ba078805d9569a32f0fe1fc8a3ed7b", "poison_inner_f_2.png 883cb4c184b14d7138cb63e82797a38b959b157a51ef6151ef0e5ba5fddd99cd", "poison_inner_f_3.png 6facb7713c1fd748d3f965c7d2f21409496c2dfeb57b97b932285e29f6a9bffc",
		"poison_inner_m.png 909a42ae04a4a7f5667ebe795caa87fdbfa9b4242898f9c4fa22fe9cb9ff31e3", "poison_inner_m_1.png a77f76ecd89465f38b190ae8793409064d6e6ea0bc9ebd2cb468e9d4f93dfafe", "poison_inner_m_2.png f6429c14a7ba82c189a23145ffdfcb20e83df4a37ff2f75966899f2f148b633a", "poison_inner_m_3.png 5033e442b683e799b6638bb652e7fb9512dcddc193018149c1098f0802e3baf5",
		"poison_leader_f.png 58c2a305926010b095da0d82f75139f137bb3ff588583073583f4917ed818929", "poison_leader_m.png 6ff31bcd02b15aad1ccb961be76e103bf9aca3c5e671d59252948ea3f1aa2a13", "poison_rival_f.png 7176bc267d14f1baa6c0fd5e8ed82385d5af68de620da9466ac9f5160ef2dbde", "poison_rival_m.png 4801c1ee5361a4d17ef6517c585298d99df6241d3c8585a79b3aa645c5786d5f",
		"puppet.png 7df53ee4fee1ebb3a7284513d5487d21e621f99d485eeb78b3b2eea2a527adda", "remnant_f.png af5d65833568473a0791305d52f5868f7798b71d00768c0cd1c51e44faa4e69a", "remnant_m.png e238b95993225fa33dd6ec2a5f81124b3e30a9c4fe8a13ba592aaeec477a2803", "soul_core_f.png dc2f13b2d992c435fdc3b8eaf232d55f9c44dd80dfd07bcad07a80a6a357bec6",
		"soul_core_f_1.png dc96b09e6deb03a31388064c4d8020baf2659139341e1d344dc0de71a5b883d8", "soul_core_f_2.png 744370d1a5f46dc7565037891699c743b80275e4a6ad51d8553987265412b9e5", "soul_core_f_3.png 861a33b28e565e9af7f16eb2df5debdacf320fc5feb9b71de2917bf98e34c8dc", "soul_core_m.png ab5f3233d716ab7b7737655417756dc7a5e1c8092c1b3905a2176703a2cc030d",
		"soul_core_m_1.png 37c5c0d8f12e5bbef9b5cee9a54ad1149b4a70285637c62e455791d89a31eaac", "soul_core_m_2.png 20340d74d84e147a117df0dff9a3d84d87eab005bd3efd117dae4813a26895a2", "soul_core_m_3.png 56dcf4cb266888fe4363109b9c0bcc93e5e3f3a651c1d0f8e1a95574a38657b0", "soul_disciple_f.png 3c62fa93f6127335d9304c01b75cc0f8ec718fd8a5567132e79d130c42c9ca85",
		"soul_disciple_f_1.png 6be2d9eb34b865699adc498744641d7496e2e700cb8d212564820685cf4387e7", "soul_disciple_f_2.png 2d578c2947a558b9761206f844671f9d53bc47f5c4041f8bd96a11dcac3d004c", "soul_disciple_f_3.png 2ac0addff1a2ab65dd507656b720f2f5f54465aefa9a707777d9e1fc9114f4b5", "soul_disciple_m.png 134bf1077784d1b725b85b5539e40064880dc1b95f1731fcbbb255ba07fa063c",
		"soul_disciple_m_1.png 035be268a21c5e3d2b524e48f2057c1e664ac00e2a08621751c6ee2c9d716eb9", "soul_disciple_m_2.png 949740d1c603f8081893a8d52c712618ec29ae34c3e3c0ca8ec0f71b2b17a0f7", "soul_disciple_m_3.png 1af1aa0fb1b7eec0a4d7fc5a288ce95ef7bee12e0c4d237be6c625867f60a3b5", "soul_elder_f.png 0ee3eda4ddee254c9d423937714c2809a74640b8d2a8aea2c7caa712b894428e",
		"soul_elder_f_1.png 845e768239f45b7fdf0581efdafa2b5b11205fdbef784b46ac236f43c43479fa", "soul_elder_f_2.png 1cae8d7715903d7fe0b105ebd6f7278e05428ec8f20dde4e0577a164118163c9", "soul_elder_f_3.png d05f6fe113a9db1543aa1c7546fb0ea5e14882552275732ad711d2ef3e715dc3", "soul_elder_m.png 34683348a0a248dc8eaf49b420df52678eb9040e551c89c56e2664264989abd1",
		"soul_elder_m_1.png f9034e5ea464c79235251694eff5b2621a06a081106a673dacd83d0d03d67814", "soul_elder_m_2.png 5e4424cfd8882adfaad937714fd1b7af358e0dd68608d3354fe0e22b73f02f8c", "soul_elder_m_3.png 9a1b6cf0c5f93501c77b5283e7e185b20332f8cf034c3b099119a97ee95533f9", "soul_family_head_f.png c982e18d26bc0efa3ebdba8b99d3874a146f052a203c1d44dae5924d1b53af4b",
		"soul_family_head_m.png fc0e028d93784d96b0508fd362c8c8bc6ef915502a1e0bcbf79f597a750c4c31", "soul_family_kin_f.png eb4f69c684453a0160ad22d30467711a2499a910ad38e32dc2f452f7ac3704cd", "soul_family_kin_f_1.png b34deb6e6ad5fb319ca0ddd36a13e3521c2e32ffeb429ae8f85d695ed881c9cb", "soul_family_kin_f_2.png cb121cc5af6b7d4cc307da4504eae72a239afca439769bc2e6de8e18949eeb2b",
		"soul_family_kin_f_3.png db018f631a0b8d327caf48f8d12289b99a83926642be5ad7134fc37076dda6d4", "soul_family_kin_m.png 6d3e184f36c8bf1cd25453b40713eb33860b4f0855cd06370b8a16446dda2e40", "soul_family_kin_m_1.png e87d53944086f04ddd3ad33debdfbd1caaf79d5380727bb7d50c6809200c684a", "soul_family_kin_m_2.png 9722fd999ca2bfe2270010f1b415f00a18e69afcae63e24db15ae3b2d55e81a3",
		"soul_family_kin_m_3.png 7bf89a9faaa719d8e5afead23388487b7f3da5a2f5f180aa81dda72354f85292", "soul_inner_f.png 254a70938cc2f040a42d91e6eb4aed567e9eeb8368a06b71246b479ba612de9a", "soul_inner_f_1.png 883f5cb9507aee999a6cd5287732101e1cf620093be3dfa10229026023b7a8a0", "soul_inner_f_2.png ac26402d69964b210cb0ad2ffb48859be08f931e9021e983661962e2ea963a84",
		"soul_inner_f_3.png 3f35225a26d9cb7aaa4d62a086a5ae9322f219a928714cdcfd67373684b256ef", "soul_inner_m.png 6788ad2d308d73f698f40109059f087f0187dfbcada7b33659d3dc29fa730906", "soul_inner_m_1.png 00451c343714e2a1df07ee6cf053842efdce297b2b5d26a6b5f4ee36cd127a11", "soul_inner_m_2.png 303ce5c675c511a48930a271b2ad2b631b15d2f633eeb7aed9fae24402c7dfd3",
		"soul_inner_m_3.png e41cb8b5370dda8d5d9c5d011d0bab9efda3ed068f133c854ae25e703b7199cd", "soul_leader_f.png f78b58ec40fa22743b8bde02600ed3dbd04bcd593985faae9996ffa859b9abbc", "soul_leader_m.png a66d7cea2154d7e163ee434dedd16457df5910fd590d4cf0d737b41c2f38142c", "soul_rival_f.png e60759d60303c9167ac96ae932b9a46ec3115d514f089f64a375fb44791d1ef8",
		"soul_rival_m.png fedec947ebaea2885bc105c90154869ea28f01eef6c3ef092eb522e9d61dd501", "starpalace_core_f.png 66fa93c5e9a42e2a6750edb6e2a5741993392a086656a93d93e8ce6088d2a582", "starpalace_core_f_1.png edf1ff9cb825d8abca30393bebc434d1a0fd8e32874095269827773a3e191fa2", "starpalace_core_f_2.png a3b29edd44ee49c59e9da046583e3537ce64d02f93c7b2096a29aa047b03f0e7",
		"starpalace_core_f_3.png 112d9f55107e44d3b732de8ad516de934da38c89c39c9097f421aa9532c225a2", "starpalace_core_m.png bb0d0b706dda2d2c4113b9b1856a687bedf631cdd16c7f61018bb019347d6f08", "starpalace_core_m_1.png 4bfc7a9881f74b3f66ee167a316109e4b19a79ce4f282cf7cc50968d1d4bfe83", "starpalace_core_m_2.png ce7c0b9fe53b339a36d6516947d4452e63060427cf528fde4023a13d1164738e",
		"starpalace_core_m_3.png 3e548cf8f4d75a2563fd038341e09dd5c49658b77b9d882f83468719b6e95605", "starpalace_disciple_f.png d042d6058cd81805434604bdb2ddd64e228be375e7765bcee94e24c9b0b88d20", "starpalace_disciple_f_1.png 140764ef018a9cf0fe5e95ba08a21e0d638ef11386a8c65716dc187c637708e7", "starpalace_disciple_f_2.png eac6f8def1594bed10791b5c25079caedbcff853bdfe49782ac01fb0d1a87aa7",
		"starpalace_disciple_f_3.png 305e86a8c7261477525eb80f7ecd0ee379797df3a7de75455c59a3b9a15fe13c", "starpalace_disciple_m.png 96fd1001fe350e6129c5b5db66b4078c05b62520094617dc6867380d82592369", "starpalace_disciple_m_1.png 2ce7c05d8026cf71d5f02579ba9b46da9324933333b3d787d21a3b53092dc1e4", "starpalace_disciple_m_2.png 3f36fab9b993ea49ed090e98d10c7002fb1271fec6f797f8a1f54abed037b56b",
		"starpalace_disciple_m_3.png e8c8aa39d20e42e0c1787733dde092f75c118e8118daa3ebeba6bcfccdd939a2", "starpalace_elder_f.png ac96c8d409ed0346e282a3b7eb0ba26eb1e6ed5e038d805a82f18da4256f910b", "starpalace_elder_f_1.png 395fff7eb1b30449c4cd16a39ec9a27800cea27ac113e92506371792cd6c5fb6", "starpalace_elder_f_2.png 4e6b852921a242786a3db03b68e45e1da422ee0537cafd89b5e6a689cb1a932c",
		"starpalace_elder_f_3.png 5646aea87f1c6075a8e1ab83561c658b14def27b80843e31803104c1a0c0f76c", "starpalace_elder_m.png 7c38564aceb2598ec2400f93eb9976fcd746b480299a012c2bb841b70b15b18d", "starpalace_elder_m_1.png dc6dac9d9359b9206eaf8687d448cc934b6ad03e25ce6f90aa4d0ecf3fd7ecc8", "starpalace_elder_m_2.png 9422950b4218394820ed8d3ece97178a57770983ad20d437757c5d7d48082d74",
		"starpalace_elder_m_3.png 095f7bddf0c06541d87b56ea3baf413a874ea7d95c0707619e91e055be3e5333", "starpalace_family_head_f.png bc96b1562e7dad1db4dddb862d73f9a0fd205b3102b9365b0d81191884e1214d", "starpalace_family_head_m.png 725a1c32c443ce3712bf8053f6e7ea4f3289cb9e76ed4dddaeaa20135c1be70f", "starpalace_family_kin_f.png 4481088fba013d37c2b1e8fb8e001e25068dbd72a486f0c4afd03f7c6b64f214",
		"starpalace_family_kin_f_1.png 9bee6a63857741f9cac8fc2e0a92314d74a3e7183f5232914db069f79882b201", "starpalace_family_kin_f_2.png bc1475cc2c89675dfc253a07f9199bb7065c4f1689f1ee18b517a2591ab29c04", "starpalace_family_kin_f_3.png 762a1ee29a829b246f877da8bdd9737da083e1d00a92675db53c202b9215dd95", "starpalace_family_kin_m.png b75284e09b9c0d50ca097d8696c5f28b87cf3ebf5008a533bb715aec0b727bce",
		"starpalace_family_kin_m_1.png 978b397d2423423672ddb56c4ead782fae22649294fad17bb076d143f0ce26b4", "starpalace_family_kin_m_2.png 9bd6e56dd60e37befdcbaea30f984780263f2cb5f36643d875122b4e468e0ec9", "starpalace_family_kin_m_3.png 34a442be330688b1fc5a3e12e68716e1929a1558f5d951214c3fbb4531039b1d", "starpalace_inner_f.png 4933381aeec51a111dae841d3e78d325e8260ccd5b3d290a6030e487d46940e8",
		"starpalace_inner_f_1.png aa09b36e28aca1efb81bf0f3ad531bcdd9d9aca4398f899c359cf30e1377aac4", "starpalace_inner_f_2.png 343074005729d02874ae3bcc746f9512691772f2a5063c90610396a0a5c14f85", "starpalace_inner_f_3.png 9352eaa089da0018d20641360d7c20b65d122bf6d8a76675eebfe6a72c922880", "starpalace_inner_m.png 500f29cc363f90da7f7db86bf3807245ee84bf8a21603fa83d95ba46042a929d",
		"starpalace_inner_m_1.png 4d8dd24b392a52eb08d3d36c5f103d7d81fd0b07bd3610e4a979c5507d41dd16", "starpalace_inner_m_2.png a6418be7f391bb5ff876a9b78d1f9748102b131c35280bef44b5f1c1b6ee41d1", "starpalace_inner_m_3.png 2e76ea6f013e8ae432891c618d8d950bf383e956115aceaeec6610304161e6d6", "starpalace_leader_f.png 164587886da2c10b9ce817ec54f71a7ae4dafec6a7023c322eab9f1d72f03bc1",
		"starpalace_leader_m.png 04a65f5e33d937f6a858c236bad60da947541110b8da0a2f644e8fac8e7bf142", "starpalace_rival_f.png 83aaec7ebe515afa0d4c120ea2348527a7da48e81b254d6f2177ef6b367018b1", "starpalace_rival_m.png 5fc66d9b42f152aa227094cdb332aec8e2bd94a9ca018b5f5a7cea4aa7301090", "sword_core_f.png 128d6341f0a38741dfeeef0c169ee6e7f6a161714645b865460fa6e25c17e1dd",
		"sword_core_f_1.png a520ebc7721995c00a48f33aed6fc5a1fc56a12b19d112ec8d783cb7e202f5b8", "sword_core_f_2.png 61fe226ed977832316deaaebeef1b2bfc3fb20685aca261766aa1cf35a532978", "sword_core_f_3.png 29c0c1ac7cc741a521e554c0fa1b779be5d2ef88101e2b5a60decc6e95b2fdca", "sword_core_m.png 446567dfa421f1f109a8cb5cf2c09bc9a01117f2645217db36a473f2cbf9aa5e",
		"sword_core_m_1.png 9ea079eb895826c0714f3f6c0162874db8adcf03c9ec1cf7a1cdef01a10551db", "sword_core_m_2.png 3a6502b0b4db6607aa152c412166dffa01641252ca817cc06a7ab47ab03c63f5", "sword_core_m_3.png 86f979505122a02b644908d9b6a2dcbaf1eeaf5c4bea8e6323278348326b6b56", "sword_disciple_f.png 29ec7eabd5d5fcf09f617ca79aaf6e5ec22b0233ae28804a940904c01827b998",
		"sword_disciple_f_1.png cbf4bea23aed4458f9a9e8ac982ce060154ca299b4a9c63d249adf114b9a94a3", "sword_disciple_f_2.png 580a391f94225e4ede6d90474189edd2f757d0f7487a57be9eccad4a2c2b1f9b", "sword_disciple_f_3.png 97d9587792e5ae7b7a306953eb5ac0a66b121b5474f7a34b0914289281adb601", "sword_disciple_m.png 269e25768b954ac5d842022147159a05bc641bd762e39750d2ee320a2b607f6f",
		"sword_disciple_m_1.png 9a779575ce9831ad18c5a8d1b8d3ed6be3c71be5b214149118fa44e29960fadb", "sword_disciple_m_2.png 1e4b639076703e48425238e5eda46e163597653a0c7e302f5a374df8391cf4b5", "sword_disciple_m_3.png 9a99110df9d3e935bc5f386f182bb7caf8a2ba19ef66c8926050902986263c3e", "sword_elder_f.png 7a685652aea22ce218494c1483a34f83916f1a4f91e20a94726fb0f0f4e98439",
		"sword_elder_f_1.png 8f7ca55930bd87d08c6d4b6aaaa60190765ba5e4348c1deb053fa4afa28e42bc", "sword_elder_f_2.png 9e90ef1b878e4382c9fe495f50e4eae5c1805e00692761fdab7ff2a0b0b13ec5", "sword_elder_f_3.png c89c2e00cb1a42e7e1b96279ca2f069307c2f7c55c72822aaf736d4372027ee1", "sword_elder_m.png 57380f32f573ae79eeb9c32eb8f33881f8f8b9e043c2367ccd0e802ef8431475",
		"sword_elder_m_1.png 0891213b7f200a7104fc7ffedc0ae894f2ab1a79d6d840fc22c2b8f018d9bf1d", "sword_elder_m_2.png 0448326fc8fca3304ed5bbb3e7f191741a180d695112838fc924625a66bb5501", "sword_elder_m_3.png 97e69b1b5f77b3996fb01126bc8c9828373e7f089d95bdc90d39fc931fbf4bea", "sword_family_head_f.png 2349b0ec0a5b23042ed008c45b0a9f157ccfeb1f2fc9c7f3c724b6d91b0b2235",
		"sword_family_head_m.png 56200c4a0c349a71602d8a1ac8e4f6f72a5de38a35bf43e784f455df62635e12", "sword_family_kin_f.png 5dbf236ab48e059b8b94c1df433c896388648518594727e6d3c5d2868a81004d", "sword_family_kin_f_1.png 64dbc4e7ae9fb174b4533902d3998d932ecaf4d8270a68708dbf176d500dfd88", "sword_family_kin_f_2.png 7eb55b28b9358be0f3afc60ccce69e6963304f1eebd9f30bfa37581e92b16b0f",
		"sword_family_kin_f_3.png 4f0bdca48c691d6c0eb51bbcdd89362465c359ae19da0171f4673f7d6d15a795", "sword_family_kin_m.png 75ecb3308d35892cffbd53ac3ae670e30458e1db96265d0091532ab457607ad2", "sword_family_kin_m_1.png 643a385125d1e4ad40d77f6411620f3c4e8d7441a36cf952b03c39857cc82fcd", "sword_family_kin_m_2.png d1b59b140d5d7e5ef86d60dc10900aac4611cde6074dc6c76f59f13a5d226996",
		"sword_family_kin_m_3.png c7fa26dbce689136f079031ec811d4d53e8d645c4b865dfb3dcdc030d82709f9", "sword_inner_f.png dbe55b391e6f7afad115c8aad925440fd260142888ef75442228d5e7995684aa", "sword_inner_f_1.png 1c9d4b9e10fc8e71a9da1c03d2075141a2395c7c4b4adf9d98f977a398135083", "sword_inner_f_2.png fa890dfc825be50f8fc849eaec089b58dbc368cb015dce73e4b556c893718a4f",
		"sword_inner_f_3.png 3167d15b47da0b0dc2535927021b882cefeae013ad0e50e8e1565475268a95d5", "sword_inner_m.png 2cbf3dfabcc10bea31cd1a2227ed739bfc6b591e418add43325773ae4f1f5fe7", "sword_inner_m_1.png f38bc3198116ff6f3c8b1e862255cc6814f00cb1a2fe1267a0c567282b98b263", "sword_inner_m_2.png 8fd06c4d2d7048032aafe0c32023f5db392c4abd8dbd0e0b3fb83c944ba0cf5c",
		"sword_inner_m_3.png 169a17c9bc4384cb0226b7708ff898d2cb1b4d03dd83a4555f830c5539035d5e", "sword_leader_f.png 7ed6fb81b7201801fdca1bb40fb8d46f63a0bbfb89214bf2a3c5f2061bd58e6e", "sword_leader_m.png 5605cdeca56244ba342692df112d2d459bf5bad671894c5816f5043e631f3067", "sword_rival_f.png 32c95d5d13b8925759bafcd4606d28ab36cb8a7053e2a8c2cd81626b48eee8d7",
		"sword_rival_m.png 879ebdff2ac14e8b0a0a195bd6a67aa7a1d98a4dac096a2b1132f268b35fcdfc", "taijisword_core_f.png ea1851bdf331838070db9cf78ad0e24e95e0e69e04239a21797b3ad80b878c4a", "taijisword_core_f_1.png 306cdbe8ca2841a75549c82861de88a2aa02240d2fd36fb079e213bc15493d85", "taijisword_core_f_2.png a85bc8a66f598902b89f86a98cfe23d23f1cdca0af76297b9eeef548de49abfd",
		"taijisword_core_f_3.png 58899ee95628ff625a3e7aa7415519326aea99cc65e26a3b35c69636f87698f7", "taijisword_core_m.png edfaf9498b0512fd8250516718f4e5766f254705832d37ee820af49b5d0df546", "taijisword_core_m_1.png ca3550a0763af1dd811d16b90864751ce0c9c1069fc34c70983ad657eee55bc8", "taijisword_core_m_2.png 08cc57c9c1d053922b9e95b4611b152dc0f8b4f5de314a89bab986cbade2402f",
		"taijisword_core_m_3.png 7c66a0e70443a8909fd44d92998ba8f13dc8cf042ab2ffa02a846866abaa5d48", "taijisword_disciple_f.png 3a75e3fa3b6f406c4000fed2c09496ab438de145ab87aca26f5a2f6dc1ff6b9c", "taijisword_disciple_f_1.png 85f6e8ace9fb8152338dff560887e98e15a392c045840c233a5b10960de11eb8", "taijisword_disciple_f_2.png 4bd06f5a73dae281b7b583116b1a7874c1866b08c789b438f9ecb487058d1237",
		"taijisword_disciple_f_3.png 5ea23748a322719c7890b513c295618df5db3db99733a7a851bdc36a0d4562b9", "taijisword_disciple_m.png cc6762f0549fea30d72a53ab9e69a1f84f526124bbe9460f81c325b3bba18b84", "taijisword_disciple_m_1.png bc341001bc09f8cf4fe5ac98286f792d096ff25ea2bb782b4023f49fb46e597f", "taijisword_disciple_m_2.png dd79a63a14d50f17375c740f8e86512f5788cbffb62ad14eb7a7575ba4ef7ba6",
		"taijisword_disciple_m_3.png 898a1928023a14be8405ecb22ad7750a0fafdf1b3d9178bba5828f58618a4c17", "taijisword_elder_f.png 01f7098876c1ffff1a154c049256a62240de47101d660e29e9a2fde2e4a17dc6", "taijisword_elder_f_1.png 91a35a0ef9a9dc5173f2f3ed336f927844ac57c0f0ff61e123fac2994a80d807", "taijisword_elder_f_2.png 2a9fee0eb16f2904184ed0baef25f2c516b52351060263fe9515e3ed0ed30d02",
		"taijisword_elder_f_3.png 055f9672c6d66d5f164768731aa90db36d997ff38cb78d8b458aafa51a4286f3", "taijisword_elder_m.png b87561153d8e80823467579689df8d85071a13be663eea64ab22f19181ef2ff9", "taijisword_elder_m_1.png ac344b7ef876e79f5ed15882e7ec2e9713a2b63f7f624e5cfc2d2f4af93882b5", "taijisword_elder_m_2.png c020e2c73bc50c049a5fe04df22d23b6a1094f406eb1e9c06df7b4f0bc168c10",
		"taijisword_elder_m_3.png 15f90460a1be1ea6042c664ed5d20984c00ef6adf8e527ee5e435181d37eaccf", "taijisword_family_head_f.png f671ea03aa038a137fa864ef93ddc8b6559ece7c56d64986927cacc982353fbc", "taijisword_family_head_m.png cafd55a8c04150d53d60b46ac22981be368766fd135f0c62a0a4a99c7d81377a", "taijisword_family_kin_f.png 3cf3677a69dc72046e1add3b0c6de9ffe71828b5912654ee75f302a42fc16392",
		"taijisword_family_kin_f_1.png db76ec6b71c98e62ae510276fc421c9b25f00c4a3c642f7cacf6255fe1190898", "taijisword_family_kin_f_2.png ebaff28c2ab5adf08bcf617c13dc933f939767a984659c2fca16863c7e9c4b44", "taijisword_family_kin_f_3.png 3d5c5dd74f5b866fa25236b481124c021b56eb269a2300f5acf9a3e1fa962a2f", "taijisword_family_kin_m.png 44889517980051bc1868914729655d006bcee70d11a52ce8d13e23c92b2bb035",
		"taijisword_family_kin_m_1.png 7e74858444ef63bef5f008de641d0551605b04de9bdb2dc12aab98ec3a053d2d", "taijisword_family_kin_m_2.png 218b5429bd10038d31cbff12ad4e68e23ae23bbe349bd7ff273ee490540dd093", "taijisword_family_kin_m_3.png 5b6412c5d18d781868e6d92124256ef30ce5dd5d0192ac7e74e377ae24810002", "taijisword_inner_f.png 1e6f905fd01ce5570af4af0f278c6fe96db0f5e6b37d23b6a64e8dd900e9a33a",
		"taijisword_inner_f_1.png f56b989bcefb781481bbb2f42b6d6290fa0c362054efe301d4c5cbaf3dc46d11", "taijisword_inner_f_2.png 7deff54cf16b08053c160fecf90daca81b17e1dc2d44fc422a7ec6e1dfeeda2d", "taijisword_inner_f_3.png 82bf4813fddea81e9d18afd4606ab47f4647a20743af4f7300c41fa6f0340476", "taijisword_inner_m.png 36be0e8d53150a3214cb925e8939012c9d47402bf18c1b2cf9d73590f8b8400b",
		"taijisword_inner_m_1.png ad50c2b31a9db1335aacfe52cfb278f395c566a693c600e240aca803d4cba588", "taijisword_inner_m_2.png e254bc1c7b8a31b947289f00301608ac1e49b7704dd93417dcdae4312d925935", "taijisword_inner_m_3.png c7085acd8d748ec961c7c5ea09f33905a4e3fa44d6bea861922ca37cd1fc0759", "taijisword_leader_f.png cc748cf81e3ee3b606afa7fdce8849cffa2d0c56de38cbd0d015b42f3c8ea94e",
		"taijisword_leader_m.png 14cc704be26db75907858611578aa5d3976cd8e700cf9fc6c4ed0abd8d4feea9", "taijisword_rival_f.png 0b281c39a0796a43d6fa850d4cd9323445087b24bba6edca64fa4021ce66433a", "taijisword_rival_m.png f7bf1357c91eb6ada303f7171e90e82d15f28f6a150fe83741737200d9a14337", "thunder_core_f.png 3dac8c44de64875056aa2753551c08efe0c5d91505de2e71ea95682dcaeed92e",
		"thunder_core_f_1.png f207667d652ced595d00443ddc27df70e2112211eae00cc21021054018767375", "thunder_core_f_2.png 2e645037b14e643f2184c0295ccadf02f9c9ff8f6807bc4c1b8c9dd82dbbaed1", "thunder_core_f_3.png f9ac6e66bca69944738ffd5a6bb065ab1dcfd547cfc58864efaa63a11a2e1c5c", "thunder_core_m.png 6a2f7b72be1e3e3f64b759d1f756dde15219df1c530405f822b7f03a914b7435",
		"thunder_core_m_1.png a269aa5b3d828de237b37243451f4efc0d7b181f51dc4312192d8605af70ed19", "thunder_core_m_2.png a02ab3492bde04e24529c62d03f19f7fefb36a885a789cdf83df047cae383671", "thunder_core_m_3.png 54947e6779d4d8e5a9bb348a239386dd792d4527e13ab0351bfe1d2a5d42f30e", "thunder_disciple_f.png 28a2dd7225ce6114188e36d3c6bbb49f768884419220cdc2e3a4c87afd1e3f50",
		"thunder_disciple_f_1.png 001447939906b7a08cbbe02ec0224ef6390ba4c9888fa3128eb4c113b164c19a", "thunder_disciple_f_2.png 58049f073e99ea14b8181bcb7ea6a90b9986a5a0ae6941cb4cac70fc8555471a", "thunder_disciple_f_3.png aa8933b0a11aad86954cd924f0e3e04409f49b0527983bede526378a30db1e41", "thunder_disciple_m.png c830cb7a2f7941722b22742276aec0c7df6307e212a8d5f3985d199ed149044a",
		"thunder_disciple_m_1.png 126b9c3441964e7750c8279fb4f627bf23ec6bb47c1531fe3cdde9ac8f12c722", "thunder_disciple_m_2.png cd85cf2631eba1f056032de73ac32c7bcde2eba262d9529585fc0f8bec76a1c0", "thunder_disciple_m_3.png 0ff3b6f1d64111032d284ca80f656bd3f88185c9dc1f8fa0a2141ee138b178eb", "thunder_elder_f.png e35a9f0fba72133e8259acd496b013fb39c58acd48853c64d95e40314e1ac3f9",
		"thunder_elder_f_1.png 2ddd8a4252d34adc57c3b1d57d8b2da94c5bdb13bbbbc4998ea5173a69c35146", "thunder_elder_f_2.png ceef986fb826516399c24688700458ff7ba013627dd8a5fba40115078497aa53", "thunder_elder_f_3.png fb35ed3d8ed40cb2e129f524889b17596295b5de9f9ede6cc10eee1a77a7a395", "thunder_elder_m.png 514940716013ba84122ebe99e014e73e644146dd2c09aebbaf8d42da0ff7caec",
		"thunder_elder_m_1.png d6e711f0286265af0b2ee3c15e6f5ed5524f337122634e9b7c4e82ca95501ec7", "thunder_elder_m_2.png 88822cde571b20dfcb2dd1916977c74db1dae1699c93c3847880bec9e1252d67", "thunder_elder_m_3.png 1700cda6d12548f542d86a0145138ccf8d9574adf6850595a3e4fa75c63458ab", "thunder_family_head_f.png 640f1723b22ad2a7e2d7719e65f4caed0e1754bb1fd28db4960e864004979e7b",
		"thunder_family_head_m.png 1014795b8aa94161bb021b3dfd208c2f69525a1c64d4b7d94b58073417b10f9c", "thunder_family_kin_f.png b61d322567d6f535833dc26f61e40102da248f788b6bedb84d496c23a235d65a", "thunder_family_kin_f_1.png 622b0b7f97818a0a0c2270199ed4a944d36faab2f644a187e4f59f71fc499fdf", "thunder_family_kin_f_2.png 84a8763661e53345579026f629448458019ffe5350d3a0f18d6985b981b4467b",
		"thunder_family_kin_f_3.png 0cc723d9b71e6c90c2d780d160e701d176a299805e5abad3bad3d71448129e8d", "thunder_family_kin_m.png a96a19d7ae4cf1ce35305506b4997ae1ac7fdc89cfffba26a43805ba4904578a", "thunder_family_kin_m_1.png b790e1a50be923c56cd818df8700a4a851527f23b8adc46c18b05b914df215b6", "thunder_family_kin_m_2.png 5101731421f667e2c67a705d58ad99b61a62495795d7bac2b14d4b757b3d991a",
		"thunder_family_kin_m_3.png 3a4842467399c2caa2db2c0e280e196bb3fa0531e8bc2eb86316e7e153ee8f37", "thunder_inner_f.png 33619ff9c8bccc4a959f80b7b8f9be1be9a24d90a31fa99ca0c2c19985b7ae4f", "thunder_inner_f_1.png 85d036357a8b39c81f4c43cb8afbb3ac9d859d1e5ff16c6181f5f34530163be4", "thunder_inner_f_2.png e8cbec8906f676ab9c55afd47f62d71307caa7180c05b5abff35f8aaa836da30",
		"thunder_inner_f_3.png c6087316a97f2ff1cecfb86c556253df14e4f63e8532ae63baf02fd9c35f2ca4", "thunder_inner_m.png 3991b556d38976410edc4be99cd88f5461440b7d735448a01b2ef4b91e42fe66", "thunder_inner_m_1.png 2c40e7cecf2a75e7cbf152bb8401f9058379d608b619eb62d3d4c255bb39002e", "thunder_inner_m_2.png e4420f1f5dbe8f793ed9333c0d6ff6a4f8492842f47fa211e34fb0f1b9558555",
		"thunder_inner_m_3.png dfd473222f8ee61df522dbd15169487d16209dbde9fd537adb3a50600fd13fe3", "thunder_leader_f.png 53e89b4ddcfaa67914e8348172f1ceea4b936f2f13b0e57bd0b8801bbf2b4e72", "thunder_leader_m.png cef1c7e95ec7a802cfde971458266e7cd51f629a66e3537cb3db896a8e49a5e4", "thunder_rival_f.png d8e95799f6a8935f8024ed46727b99dc2c1d7c6872db273a519205b270569954",
		"thunder_rival_m.png fdc4f99f3de095721509d2659c6911fc70b2e8e775cf84ea3c18cad1220299d0", "tigercrane_core_f.png 868c3003fcc616deb7c5b306d6396a58898d6ef44e2a7971c06dc8b4e4c97a03", "tigercrane_core_f_1.png 07229cbee526ee35b6f1de9f2c5a17bf9f6572556e87aecf5b58d7c9b6aa58b7", "tigercrane_core_f_2.png a7af83f8c22d88d2cfd0ad055de533eb25ec76c9e5e3940ea733991f04d9ec24",
		"tigercrane_core_f_3.png b2e776b6ea9169ff35e3b849e3c813699bc0d8c4f717a38cec9a100d563c63ee", "tigercrane_core_m.png 247f8b909a62f428d9be2679fa76f3a7a03dcfb78d480ff7ccc57956eb10591e", "tigercrane_core_m_1.png c909a2beba478292248c66176d75b18e625c3ecd8be758615a87e537b285d7e0", "tigercrane_core_m_2.png b747a98e4167252db7251ab57747977821d8b9563837602e50a200d0ef6961c8",
		"tigercrane_core_m_3.png 6c82f97a79450191a0e975ce895577bed35648cb6eed10670d81ed80b2c08be6", "tigercrane_disciple_f.png eacc6ec7efc034df3544fb6d852e0c2934479b5f328a8252c21c3816b9ebe101", "tigercrane_disciple_f_1.png c2aa8254d514fad87b2924b463e61b7c74e2de59614ca75a459abb50b6290105", "tigercrane_disciple_f_2.png b6b8a4c31621276301f3f62236da4e8764bd3f01af7e32ed807d3a7b2fcf7a3d",
		"tigercrane_disciple_f_3.png 46b9f25c7026d85da207665e2b414b0e173aeef91a5892a7a9e12392d8d2b14a", "tigercrane_disciple_m.png 99f9e56454c06dec7e33296773231a0d47f92a875929ca4c49e3e07aa2dc9791", "tigercrane_disciple_m_1.png eb03f5595454ea7134d0e8fecfacdb20385f5c72315d7b0f334aae69f1c43873", "tigercrane_disciple_m_2.png d93f32f5635ca286d670274ecca2f5ca2f23cd92d29dbb002c4474e28f87155f",
		"tigercrane_disciple_m_3.png 1129976f3989e1f7dc22d76a7aad71ea3681e8c839522e4882c22a5208fe1000", "tigercrane_elder_f.png dc9093b7882ec9bf6ee4208d8eecae74f5a89ba6134071b0ad43b38a15bceb24", "tigercrane_elder_f_1.png 0b7b81379c703101a154380c2747d8e6eb82de6771cb4cc73e8eeec4a7fabe6a", "tigercrane_elder_f_2.png 414c64e4a69aebc688d519d71d908374d5c2d25db38cba503244a77a8d74f964",
		"tigercrane_elder_f_3.png 7d40056ae64b1de888cb62ede81ccdfa83d6abb5b7f0942976102db8a4f17c5d", "tigercrane_elder_m.png 462aeacd98e6cc8946983bcb1a1eacd1528c19d782d659e10e159428177280ac", "tigercrane_elder_m_1.png 9d7700a7f7dbef8051607d3ec02191f316688cdfefb2a581c47ae4a19d216766", "tigercrane_elder_m_2.png 96db31e29895c733929ed72dd70f325718b9b0c9396d2595f4fffa677e09fdc5",
		"tigercrane_elder_m_3.png 8bf40cc58dc6897a45d19ca762d4633efe4ebdba1716428227b2363253c11963", "tigercrane_family_head_f.png 7b4598f768e69de24424baeedc3309f780d7240d84999ede30f7c0658a61e37e", "tigercrane_family_head_m.png 44cb24f074bb09da4506998ea9d66ce55ad4dd7ba4b71e2d0aa40650cf027518", "tigercrane_family_kin_f.png ba209fd79575eeb5d48c7124fb40b1d19f51498109f322db2c7138332d72079b",
		"tigercrane_family_kin_f_1.png c093d65096ebe4d43a8c2753adeb6ca2126f0c0a883f88a036ae15f3784edcc5", "tigercrane_family_kin_f_2.png 982ed7bea3049bd958469a6a49a38eaeafbb4f8e6d2e804f1f2326f741594292", "tigercrane_family_kin_f_3.png 5633d58ac8e595d87c6e8c0dadcec8f659f6bb8c6ffed39bf38c9f8d789b3878", "tigercrane_family_kin_m.png ca4a90276d3f47bc865e47650802b4baf31b66f7eac0dba7397b1ae7b1772333",
		"tigercrane_family_kin_m_1.png dddbdfd5e4e3a625b0918e222a14a568944b6d3141d3b21277ea9cbbc6fcfeec", "tigercrane_family_kin_m_2.png 450ff25cc69814638a10cdb082fec0e3f611f23b39ad0505eb4b20fe71905dbb", "tigercrane_family_kin_m_3.png b608d138250fd48e9888cedd9cc98c06d0b42c50712c84aac599baa502b4196f", "tigercrane_inner_f.png cca21cd5a7dcaefe114ecaa67851a0c2de615188b00fef62fa2c7c208ea8121d",
		"tigercrane_inner_f_1.png 6b7dc0938b3148f44e21bf940f12c936444e79e742aae6ec69e602ae5c501a75", "tigercrane_inner_f_2.png ff42c87659588d9c472c8ed9ad206efac2c608272c4637a6cbdf9752670eabe1", "tigercrane_inner_f_3.png 8f52e753da81ab9f810628a1c9f4bd908ffa810fb15da2559fa3eb7525dfd6ee", "tigercrane_inner_m.png 03ce116fc5bd5870ab22a83cd34b6790a965d361a8ca4c40d6870d2261139a19",
		"tigercrane_inner_m_1.png f1ab30bcf22c87687ba16057eba70ebfb17ac070ca329581a1f2045cd92f9f86", "tigercrane_inner_m_2.png e69e8390a8d6a387873eeeb62869e743af148b49150fb31c5d470a16f04afc17", "tigercrane_inner_m_3.png 91eaf6977720efa1369b70180119aaeda0e16a5949b9786bd640b4df9af014d4", "tigercrane_leader_f.png 0f7a5032d8cd08162cae586d39bd0da7299b2c572f6b6ffb145614451712e1bb",
		"tigercrane_leader_m.png 33ee8134c359b549db86601a7a19b0d0afb4531eac43b02f8b50344ad957bdc9", "townsman_0_f.png 7298e88600e4023094386bbef254c5ae2b27b984ac9dfd09284d31329374c3d8", "townsman_0_m.png 45119e41748605f7aaa25e12d0fba2bf3c6ec550cac3ad38420e74f69c06975e", "townsman_1_f.png 3cf080dc89fba542ab200cc9c6f80a744648b672ef465dca0f5517bfc9ca5883",
		"townsman_1_m.png 17876add93f3369b84d4a047e9f4007e96ef2aa7fa20c016b4e080a636530ea2", "townsman_2_f.png e1f29400e91f0c0dc9b6c40640906c50cabcbfd312f624bc639a09aad0971c59", "townsman_2_m.png 06dd1d6915894c129b4cb1ab063632b4863bc641c905c7c2be40635e2f5625a6", "vajra_core_f.png 2e0382f425d442e2a7e5145af3455f42d47b9f72c87b97a2aedc6099aabcbe4f",
		"vajra_core_f_1.png 5d64e56f6c3dc2d5b4fdaa1c0274dd66e461ba4d17d844d68c568203356f3834", "vajra_core_f_2.png 320d9545c9018b2c8056412028eaf6f89c001cf97e27c5909d80171f88351d03", "vajra_core_f_3.png a7b90f01f459bde27e34cb0fe6df989c09ba30e2a80ad8bbaf59a382608a6602", "vajra_core_m.png 4bd71e9faeb54a72aa2080d368512dbf3febc7a45ecc80e3c44ee9cc2ded5630",
		"vajra_core_m_1.png 4cb19dcc1d9fa3b572d248d38bfe4ee357848d7f3a79afbb8a24c15ba0f81d08", "vajra_core_m_2.png 688a31800702462fe3faeab8b758c5366b34370f881ce35abc02b722466b44cb", "vajra_core_m_3.png 1e833b9cc0dd04f48f5e8c9e8c2e9f705a2b0fdc702e653f125626aac26ce4f7", "vajra_disciple_f.png d109f5519229600a171c07e8b50723d8d51a36a3bc484158865a6755d214ea3a",
		"vajra_disciple_f_1.png 7bf9943433f9c17adf6dfb112902dbea9ed28ce5fbbc1714f2bbf71a2ea47f32", "vajra_disciple_f_2.png 872bc638048ae18d704e0493453c2e24d76358ae339e96fecb4a24f48436b883", "vajra_disciple_f_3.png 85f8b5bae3c54b319ae8bcfa13c4767a6b281a3744952ac731fca0cc07783ea9", "vajra_disciple_m.png ee8c77a62feddc20e3978008d17c33429745a04d315ac448a6f2afb1aee79ab7",
		"vajra_disciple_m_1.png 26e5209902957748965f22e8375a5af8ed2e494c2b59e7a43df346ada44e6497", "vajra_disciple_m_2.png cf464475f0ce6ec0075d1f296e5b7ca362f67e500eced0a942e7979dcff649f2", "vajra_disciple_m_3.png 14e1dacc5edcc246c1313523f276ec37ae43d0a18d739e3150f98d692b6bf109", "vajra_elder_f.png e3bea50ef2237f89f90813b6a4a8f1422f1c7b9c4f6c7430efe8212866c310c1",
		"vajra_elder_f_1.png 5d1df210283d931511a1ea4b3501f25bfa66b090abec57b12fca96b6eb4f34f1", "vajra_elder_f_2.png 0bf9b97cde683ac655011cd317894fc047126ef527bfdcf6a5bb684d3a7a0212", "vajra_elder_f_3.png 68d01fd592a8aaac3758977dd819e65f4b6f256035cf1e8769929c3c2ebca2aa", "vajra_elder_m.png ab1a6084c5bde22ae827a8b7376f090972804b1bf362e6eee8b1216fa08dd5cc",
		"vajra_elder_m_1.png bebc2bee0c05a3af8dc07157f89499d58c0ddae7f3cef8531be38d012a5d28b4", "vajra_elder_m_2.png 8faba19fead4e47dd636f79d68e538ed83b175d46f16026b6891804bbceea4d4", "vajra_elder_m_3.png b58c758a67901ecb923e18eebf6eece8f9fc9d64d9d6b832b503c93ff3fa098d", "vajra_family_head_f.png ac67718fd41cd6a6cd549789d3132787e48a996d6cb4eb9a3072c1746437b422",
		"vajra_family_head_m.png 267fa87245cb33101d5ef2491c94590adc03f7d2da9f51dede2aa9a990043d82", "vajra_family_kin_f.png 1ababdac8cff82c7f181128ad510a640b744e8cd658e053c2a3d01a6630f01c5", "vajra_family_kin_f_1.png 39d0c82ea9eacc3f29f3d5874e5eeaeeb9cf0e846daffeacb4713b4982b363c0", "vajra_family_kin_f_2.png 6fb116645e6bb41fcca2662f58ac8207838b50cb220356c0f69e8689d1270d75",
		"vajra_family_kin_f_3.png c852d7b1e0ae9a3a6a1c9c180c5d30bd2a376e2ea126d7c0628e372397fe7309", "vajra_family_kin_m.png 4b4a57c1d410c51318a315b9e8650a21890e33fd3e8a0deb4c47c35885a29f3c", "vajra_family_kin_m_1.png 9732f252e10b6c193941e7aefdb5514db445fbc40a3524b9e57d192cae872ab2", "vajra_family_kin_m_2.png 73a01d6fcd94657d90084413844b28de523df198c5dd39b4ae9e088ba1578306",
		"vajra_family_kin_m_3.png caaf7529a40b031c9d5f7946cbc9b91b5eb6ba05da3528d4476d86f32b46b0c3", "vajra_inner_f.png 741936ec9cce821bb6c2e7caf62f3177280b94710556847d6b3556f178f35db8", "vajra_inner_f_1.png 1613a91c4d7f69137bfdf8cee62050beb7ac290c7455d42eac9bb8fafed57cad", "vajra_inner_f_2.png 6b6df9a08961218a60667ff86f9d2c2be3a859c613b58959804e4a7861a574a6",
		"vajra_inner_f_3.png dffd484f8e575332386f17d09df639850ed10e545b838fff4aab9cee9e0246a0", "vajra_inner_m.png 307e3055a13e844c487ca90706a697f68d92c9c9d0e6385f6bdc99c893b3b1d7", "vajra_inner_m_1.png 7776ca3071faa34976dd50af8164fa13ef9d5c5f08e99795d58d80bde7eab0c4", "vajra_inner_m_2.png 2f49dcaf6b16fa0f7dd152214100920a9c687e731da6374afd0c5809fe2f5898",
		"vajra_inner_m_3.png 8bebf365c22ecd36d54248620aa23754629c58dda79734523bdffbb1e62adadd", "vajra_leader_f.png 5e3eaea1d82a284287d89ff8a56048fae9beef6adcf8e6eb3c52ad9a426e87fa", "vajra_leader_m.png fa23603d6ecd339d38ac4ea83ec14eb6cc909a80c5eafac57db44061c1de6933", "vajra_rival_f.png 9bdc8fb659cf1616567dd2ab7554273b8b30875ab9bac9a04ed5f7213ded4cfa",
		"vajra_rival_m.png df143f26b56750c6445ba750cbd8ff5d12026d8b1b620913c5466cead2193d17", "verdant_core_f.png 87bfbbd056c3a11e403eff30fc07784872fd5fde2b16c26acd82814a8d583c2a", "verdant_core_f_1.png da8db89c7e77950324419c1b32428ce1ce47b1104e8602f615773ae02e043cc9", "verdant_core_f_2.png 7de3cff58764724b6c902c5af5633a3d3d3dbb1de2119985f2b463dc9f8b6a30",
		"verdant_core_f_3.png 93fcf6a29e23ce68e2fa322723b124d68a483ea05295a586b066364b03418a93", "verdant_core_m.png d8fffeff2674c2e9794ba0ae3867f486fc6a18593ada965d66c477ffbc2d00c1", "verdant_core_m_1.png b029fc61b1b075c28ca352fe08e685a7c728c6b1ccd11a303df28c89e0723f95", "verdant_core_m_2.png eb7aa9159370bb8f50762e129d45bef22066495a69e62fd4194c4bf270c9a984",
		"verdant_core_m_3.png c7cc160606d61061936561e87e16a848cd7d5444a6721dfeb0325190fd66f58a", "verdant_disciple_f.png 4c28b41d2facc95eb048bc024e24a233634bd57b93514a0d16e51c88828ef8af", "verdant_disciple_f_1.png 53dba95169708c4b4d57bd8ff16348e8e397dc0f5fbfdeca1fe625a049c2c4d7", "verdant_disciple_f_2.png 1861f4a7c365cffa873835186333bbe1b212fecf5faafb56537e5263b7c0b76f",
		"verdant_disciple_f_3.png 0c93d66afd815732acd40b50ed5a1c015c0a4b8cfbc274eefd2f5426afec4133", "verdant_disciple_m.png 5b3bf1fe06cfa3fbe2151f4ebe30750e8538c5e050971f87fe6bb5aa0b2f2187", "verdant_disciple_m_1.png 23bb10c4371202578b0f6d65c618efedabc303ab422e33006e109570b6b9f93c", "verdant_disciple_m_2.png 29145a35111ed9735e21244a672aace673e4d42a4bfc2f79e15ea6c20e19e8d2",
		"verdant_disciple_m_3.png c06384c3e79e9fb2b8c7ed096205bbbbd55dc2e8ed6b49d9a77622aabd32a8c5", "verdant_elder_f.png 7900deb0b9f81ce5a24bb630f5b6a2d5d1dbf42e18a0c2f4c5953870d7e0bd58", "verdant_elder_f_1.png e05a3539ea6c996ccb7b4c1b9f7c82664d1aadb7548964880ac849a5cc0f5426", "verdant_elder_f_2.png 8812b818527b619e732b5f559dff003360b52e41c99df7b1ea41783b5be107a7",
		"verdant_elder_f_3.png 1dcb9df146b143f86a5c4fa95c3947a74ab1b3357869990ec556fd666d52edb0", "verdant_elder_m.png 3522d3792a4e083175fc3a08c7572df3a6ba183f1abe48a15e77b0df412dbf1f", "verdant_elder_m_1.png 6aa4b363638c9a84c6b652c72da636405e53f5410edc944a2765eaef7c466425", "verdant_elder_m_2.png 9f362a5354c59eb1f0ff319d26989f1a5ce81e33446cd3cf88a2a8d8e26bea0e",
		"verdant_elder_m_3.png bd8b8d9dd6220af8c9d5af18a7a7617078c500e5d879366d125dd01502f15d74", "verdant_family_head_f.png 1d69f482f502b5b7423336eb7e55c9df17af190467b11931544cfc980a41c507", "verdant_family_head_m.png c8ea64fd56660b1db1cbd3caa3670585fd75745ec0c080d21a2496d72796a6a1", "verdant_family_kin_f.png c290023b5b435cfdbf19df81517289ee0c3cfb6f284cea4df2dd6104b7e1067d",
		"verdant_family_kin_f_1.png 84181534b23e78686a31a229f547cf285543473396debe4286a310d9dff43611", "verdant_family_kin_f_2.png a60d2d1441ad6daf9c26a1f8beaae360c3cb20c2026d80d0d3e1ee549f3c6528", "verdant_family_kin_f_3.png f82b8d65fc43f78d0536f7b4031384b45ca59aa8d1337b12fbe8430610c37c90", "verdant_family_kin_m.png f86786f6d437bd552ff8398db326015d8d3deef56333a4374dc9c3d08d4dd7d2",
		"verdant_family_kin_m_1.png e9cf97a46a58ff86441acabd764a07096388136f9d6061523c0d3cb795633ac1", "verdant_family_kin_m_2.png c5e039d8180adc32f9c1fa9c69846f46eff02aad8268c4302047e77675348bb7", "verdant_family_kin_m_3.png f1079ed21b66b0be839807dc8b0909501d54809e6fcfaf5cf6907b021f413677", "verdant_inner_f.png e65bd2201ee61122cb536c8abdd03727782a672d1f8cd756f7dbdb01cfc6ff4b",
		"verdant_inner_f_1.png 6d86c82f9ac53b185291dcdb0fb8818a4c84291bbafde776124809d58d425534", "verdant_inner_f_2.png 67a3a17a23df3e50e0bc55335f884f2b93bbd15af0614cfb4aad89b597daff2d", "verdant_inner_f_3.png 5ab886e395122cf86f09864568eef19820faeec477792b9f08dfbbb7df1025e4", "verdant_inner_m.png d119f4e32737cfa8df092167d521309f10b47e7039a7baa22c6e1a3b55f50a15",
		"verdant_inner_m_1.png 1a620ee0b31672bd2c7348c0fd434825611755f49b0a1f52aa0432892ff4c6e3", "verdant_inner_m_2.png b72e8f49aefdb5ff9ae7fb5721a08164092cbb5606efdcdb8325bf117e18fbb1", "verdant_inner_m_3.png 53d60ebf8a904d271b5652f3344e5f4918a86e1f9cb50fffd91886870bd91645", "verdant_leader_f.png 28e4b8fe586c4c678dcefc1768daa07a8d8b6d5ed57b519e2feb554ea71af819",
		"verdant_leader_m.png 8495f2cd072897c073c95c1a94e1982fe0d40de7455620263735e460e7ca3d03", "verdant_rival_f.png 1488dc50495b963fae43f3c99840ee3476ac1ee9b9f9863d7ef995f100a7e064", "verdant_rival_m.png c2ca96166d229d6611a81d3b547319a49d81526776c2c4aee1407f89c90ecd6e", "wind_core_f.png d63169a74bdb62040aeeba083d53af52977e8da541b3ed478a0d70d99efa3cd5",
		"wind_core_f_1.png a0dd2241885758162b5486c4ed684d8073456aea0f220d54706aa0ba62a79547", "wind_core_f_2.png 2b740ae360655da5f87678aabe6c18a4333217ce28d96b7d66f7452676a63642", "wind_core_f_3.png 2f9137bf1c2980ce968dde13d4da4fbe8320a62bb376ef3d033fc5ce4d6de06e", "wind_core_m.png 33cd96e8a3c5e8f0e4a702ebe1e20ca4aac82b1ccbbe567e833e8a5661032a52",
		"wind_core_m_1.png 8c3210b63f6b5996fbb2d06fe275ce3912f45ab195544c6020c008700cdf194b", "wind_core_m_2.png c5f39984dd5feb6e5f99b01d993fc880ffca831bfcec3d5da2b06f6a3724093c", "wind_core_m_3.png 8854c12404d949a2fb6fa9f6b27115c90727b9349467adc2970537047a99eb94", "wind_disciple_f.png 7e57638e4f576cfb828be6e512306216f40bb836b0611c39e01bd186c5c40270",
		"wind_disciple_f_1.png a2cc8c3c66ab86a2db9e2271b9f7cb6b4783ce2d720b2f66c77ae928384623c1", "wind_disciple_f_2.png 766c84b467583a593fb7262201ac4f073c47d3b65e7c89506856d8bb0855feb2", "wind_disciple_f_3.png b5f7eecabda76b9b5d6fd7ab9da4ac86589712b2ba5e79b4752542414f669a3e", "wind_disciple_m.png f6e35ce4dde524ebd0c4d4786e0ab1689beb2d5e97d560abf06fd72cdf0f097e",
		"wind_disciple_m_1.png 505319367f48525c6032803b1fec9cf1185a9617fb0c8a88df1db7eb922b2a16", "wind_disciple_m_2.png 4494dc94ca3cdc1748d38193225f450db9523d43de3676d8c7d75b6f4141a2ea", "wind_disciple_m_3.png f48b76ad6735d5be913300451a231ada32e617b3663e57b10aecd1ecbe82bd4c", "wind_elder_f.png 9b9f69ccf5278c51e0f0af227a69d25de570e347f96cde5482a5b3afa45beb92",
		"wind_elder_f_1.png 11bab623f0d574dafc5fb467c8bb05b93fc6698bc4370fe7781367cf17c16ad6", "wind_elder_f_2.png 4a73af8b278afa29e702003e7d6df3fef08fd69a4ddecdbf28e3321aa975e7f6", "wind_elder_f_3.png 2571f6501e84a523537ecbbb03725421c377200748e975b5141f50068e725c6e", "wind_elder_m.png 7855336b15e48cfd51a77811675f27149f3dd9bc7824427ded36375d58f16939",
		"wind_elder_m_1.png dba087f761f24aa0c8d5e1123f70e9d38f3bcec48f9d43b3aca73f5fca34a36e", "wind_elder_m_2.png 8b17055f4067455312c4d5fff4f198cbd56c1597c390fcb70a57ae92128d95f9", "wind_elder_m_3.png 622b65bc7fde1a3ab6f9cf41648d37f233dd580f635fc459da5c1e6a4ee68fe8", "wind_family_head_f.png 37d14493b7dcdb5fd76172896738d37132dd53e40f1e5fb65ee443b47a684b42",
		"wind_family_head_m.png eba47cd932f783edfec18615bcfbe94e603aeeafcf3ed6958d53a33804269a20", "wind_family_kin_f.png 1896167cd0797a6159ebf0543d94d1c7e9276a790403ca3b928aa900fbbf7e0a", "wind_family_kin_f_1.png af2df91d8de8004a784a8a8a6ff6378909f83b53920c225eee74f472fdd5390a", "wind_family_kin_f_2.png 7bf6c8922dabf575afdec955389c271fa7d2c50bffd1ab125bed6fd5650e6e92",
		"wind_family_kin_f_3.png 1ab322614cd4ba8c3aa74489bfa8aae64d3b4e51374511035292d0affff5bf15", "wind_family_kin_m.png 4acdfca10bf871f4791f2bb5ea10908eea2003887738b034948269be92b26b3e", "wind_family_kin_m_1.png fd8654da6488303e7c72fe494d30efe8699a2aca34bbbb3620f6f56de4e1fba3", "wind_family_kin_m_2.png 4f1f89df724a01fb7b993e255606d92a021770b08d3d5943c8e4e611cec8b311",
		"wind_family_kin_m_3.png 4f502906a752f8575b089055c0076c85362011d72ab5b8daf03d0c8c0e9e15c1", "wind_inner_f.png c20ead1324fce8cb4f17bfe867d4c0131ad987a7f9b59f12fa27c0694565dbfd", "wind_inner_f_1.png deb7d1142c44872132c7c2e83daa4cb345cff03e8afef4c52f26da47fc37ef00", "wind_inner_f_2.png 1c4d4cbe489a03e312d46a77385ec7175dd4b3115d7af7059f0d30c4e0ae7c3d",
		"wind_inner_f_3.png 1ba9e293a1587a137e28cf133061d1e88070dabe12f3d1fa615375127f9ff4a7", "wind_inner_m.png 685cec34bb7a47d70668c8fda1f1664698680059083944e3cca769bd254ce9fa", "wind_inner_m_1.png 2c25f4c29138333972eddbb0fde1d738dced000a9994ebedc8b9cd859c02c9c4", "wind_inner_m_2.png 305ac835733dce83c3f0c54a387eb166b17ef8fce794174ebbe6a473d5c4f7d0",
		"wind_inner_m_3.png d9198d94fd6f3d4afd5e15ade8840303320b0f19fcd885e7685d93b0a4fa2581", "wind_leader_f.png 21041949f96f4e1f6237375d6873cce5f05c6c7b4815a26d750e807fbfc97844", "wind_leader_m.png 5baf39621468d3bc92bd91ed51de9b3f46de7ef711ea3e9880e552a912c0ed48", "wind_rival_f.png 7c619499e56be815533417e97ef4ae17e74d405bd4a910c093b595e8c188fab8",
		"wind_rival_m.png 30287b2368ebe3ebcafb1e68a65be8a6bcc63a1d917d987c8f21cbc653b4d33e",
	};
}
