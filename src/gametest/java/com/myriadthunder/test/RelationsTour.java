package com.myriadthunder.test;

import com.myriadthunder.Gates;
import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Resources;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.Access;
import com.myriadthunder.world.GrandTournament;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.SectRelations;
import com.myriadthunder.world.SectResources;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Relations between sects (2.4.14, feature 4; MT_TEST=relations). Standing in the Sect screen; an ally may walk
 * another sect's outer court and a neutral may not; a war gives war missions; a spy hiding in the sect is unmasked
 * by questioning; a spy mission in the enemy's robe reaches their library; the grand tournament takes entries at a
 * town on its day.
 */
final class RelationsTour {
	private RelationsTour() {}

	static void say(String f, Object... a) { System.out.println("[relations] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s, String sect) { return Sites.homeOf(WorldData.get(s), sect); }

	/** A zone of a sect that its outer disciples may enter (minRank 0): {x, y, z}. */
	static int[] outer(MinecraftServer s, String sect) {
		for (WorldData.Zone z : home(s, sect).zones) if (z.minRank == 0 && z.x1 - z.x0 >= 6 && z.z1 - z.z0 >= 6) return new int[]{z.cx(), z.y0 + 1, z.cz()};
		return null;
	}

	static boolean inZone(MinecraftServer s, String sect, int[] at) {
		ServerPlayer p = ClientTests.player(s);
		WorldData.Zone z = home(s, sect).zoneAt(at[0], at[1], at[2]);
		return z != null && z.inside(p.getBlockX(), p.getBlockY(), p.getBlockZ());
	}

	/** What the one rule (Access.mayPassAt) says to the player at a place of a sect: null if they may be there, else its words. */
	static String refusal(MinecraftServer s, String sect, int[] at) {
		ServerPlayer p = ClientTests.player(s);
		Cultivator c = ServerLogic.get(p);
		return Access.mayPassAt(p, c, Rules.derive(c), home(s, sect), at[0], at[1], at[2]);
	}

	static String[] opts(ServerPlayer p) {
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return new String[0];
		String[] o = new String[t.opts.size()];
		for (int i = 0; i < o.length; i++) o[i] = Lang.plain(t.opts.get(i).label());
		return o;
	}

	static boolean pick(ServerPlayer p, String starts) {
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return false;
		for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).startsWith(starts)) { SectLife.answer(p, i); return true; }
		return false;
	}

	static Npc npc(MinecraftServer s, WorldData.Site site, java.util.function.Predicate<Roster.Member> f) {
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n && site.id.equals(n.site) && n.isAlive())
			for (Roster.Member m : site.roster) if (m.id == n.member && f.test(m)) return n;
		return null;
	}

	/** A gate of a sect's wall, nearest the place: {x, z}. */
	static int[] gate(MinecraftServer s, String sect, int[] near) {
		WorldData.Site h = home(s, sect);
		int[] best = null;
		long bd = Long.MAX_VALUE;
		for (int x = h.x0; x <= h.x1; x += 2) for (int z = h.z0; z <= h.z1; z += 2) {
			if (!Sites.gateAt(h, x, z) || !Sites.walled(h, x, z)) continue;
			long d = (long) (x - near[0]) * (x - near[0]) + (long) (z - near[2]) * (z - near[2]);
			if (d < bd) { bd = d; best = new int[]{x, z}; }
		}
		return best;
	}

	/** Come in as a player would: from outside, through a gate, then to the place. */
	/** The judge or a gate guard of the town, standing within 12 blocks of the player. */
	static Npc keeper(MinecraftServer s, String site) {
		ServerPlayer p = ClientTests.player(s);
		WorldData.Site t = WorldData.get(s).site(site);
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n && t.id.equals(n.site) && n.distanceTo(p) < 12)
			for (Roster.Member m : t.roster) if (m.id == n.member && ("tourney_judge".equals(m.role) || "guard".equals(m.role))) return n;
		return null;
	}

	/** The judge of the peak, within 12 blocks of the player. */
	static Npc peakJudge(MinecraftServer s) {
		ServerPlayer p = ClientTests.player(s);
		WorldData.Site t = GrandTournament.peak(WorldData.get(s));
		if (t == null) return null;
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n && t.id.equals(n.site) && n.distanceTo(p) < 12)
			for (Roster.Member m : t.roster) if (m.id == n.member && "peak_judge".equals(m.role)) return n;
		return null;
	}

	static void walkInto(ClientGameTestContext ctx, TestServerContext server, String sect, int[] at) {
		int[] c = server.computeOnServer(s -> { WorldData.Site h = home(s, sect); return new int[]{h.x0 - 40, h.y + 20, h.z0 - 40}; });
		server.runCommand("tp @p " + c[0] + " " + c[1] + " " + c[2]);
		ctx.waitTicks(30);
		int[] g = server.computeOnServer(s -> gate(s, sect, at));
		if (g != null) { server.runCommand("tp @p " + g[0] + " " + (at[1] + 2) + " " + g[1]); ctx.waitTicks(30); }
		else say("no gate found for %s", sect);
		server.runCommand("tp @p " + at[0] + " " + at[1] + " " + at[2]);
		ctx.waitTicks(40);
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:slow_falling 3000 0 true", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_INNER; c.merit = 1e5; });

			// standing in the Sect screen: Thunder's sworn rival shows
			String lines = server.computeOnServer(s -> String.join(" / ", SectRelations.lines("thunder").stream().map(Lang::plain).toList()));
			say("Thunder's standing: %s", lines);
			ClientTests.check(lines.contains(Lang.plain(Lang.k(Lang.NS + "sect.frost"))), "the Sect screen lists the sworn rival");

			// an outer court: closed to a neutral sect's disciple, open to an ally's. Since 2.4.55 (Access; Fable 80 A) one found
			// where they may not be with no allowed spot within 12 blocks behind them (here the gate, about 20 blocks from the
			// court) is not pushed back but shown out by a guard, and moved after Access.ESCORT_SECONDS. walkInto teleports from
			// the gate to the court, so the check waits out the escort for the neutral, and asks the ally to stay as long.
			server.runCommand("gamemode survival @p");
			try { server.waitFor(s -> outer(s, "sword") != null, 1200); } catch (AssertionError e) { say("the Sword plan was slow"); }
			int[] court = server.computeOnServer(s -> outer(s, "sword"));
			ClientTests.check(court != null, "the Sword sect has an outer court");
			int escortWait = 20 * (Access.ESCORT_SECONDS + 3);
			server.runOnServer(s -> Relations.set(WorldData.get(s).relations, "thunder", "sword", 0));
			walkInto(ctx, server, "sword", court);
			String refused = server.computeOnServer(s -> refusal(s, "sword", court));
			int escort = server.computeOnServer(s -> ServerLogic.live(ClientTests.player(s)).escort);
			boolean atOnce = !server.computeOnServer(s -> inZone(s, "sword", court));
			ctx.waitTicks(escortWait);
			boolean shut = refused != null && (atOnce || escort > 0) && !server.computeOnServer(s -> inZone(s, "sword", court));
			server.runOnServer(s -> Relations.set(WorldData.get(s).relations, "thunder", "sword", 80));
			walkInto(ctx, server, "sword", court);
			ctx.waitTicks(escortWait);
			boolean open = server.computeOnServer(s -> inZone(s, "sword", court) && refusal(s, "sword", court) == null && ServerLogic.live(ClientTests.player(s)).escort == 0);
			say("the Sword outer court: the neutral refused (%s), %s, out after %d ticks %s; the ally let in and still there after as long %s",
				refused, atOnce ? "turned back at once" : "shown out by a guard (" + escort + " half seconds)", escortWait, shut, open);
			ClientTests.check(shut && open, "an ally may walk the outer court, a neutral may not");
			server.runCommand("gamemode creative @p");

			// a war: Thunder against Frost, and the war missions
			server.runOnServer(s -> SectRelations.declare(s, "thunder", "frost", 3));
			ClientTests.check(server.computeOnServer(s -> "frost".equals(SectRelations.foe("thunder"))), "the war is declared");
			ClientTests.onPlayer(server, SectLife::missions);
			String[] board = ClientTests.fromPlayer(server, RelationsTour::opts);
			say("the board: %s", String.join(" / ", board));
			ClientTests.check(ClientTests.fromPlayer(server, p -> pick(p, "Fight in the war")), "the board offers a war mission");
			boolean done = ClientTests.fromPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				for (int i = 0; i < 5; i++) com.myriadthunder.world.SectSpies.felled(c, "frost");
				return c.mission != null && "frost".equals(c.mission.target) && com.myriadthunder.core.Rules.missionDone(c);
			});
			ClientTests.check(done, "raiders of the enemy count for the war mission");
			ClientTests.onPlayer(server, p -> ServerLogic.get(p).mission = null);

			// a spy in Thunder: questioning the right disciple unmasks them
			// where an outer disciple is now (the sect's day puts them at a lesson, a meal, ...)
			// plan generation 9: the people are at the lecture pavilion at lecture time, within reach of the site's centre
			int[] at = server.computeOnServer(s -> {
				WorldData.Site t = home(s, "thunder");
				for (WorldData.Zone z : t.zones) if (z.name.equals("lecture")) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return new int[]{t.x, t.y, t.z};
			});
			long t0 = server.computeOnServer(s -> s.overworld().getOverworldClockTime());
			server.runCommand("time set " + (24000L * 31 + com.myriadthunder.world.Schedule.LECTURE_AT - 300));
			server.runCommand("gamerule advance_time true");
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 1) + " " + at[2]);
			ClientTests.check(server.waitFor(s -> npc(s, home(s, "thunder"), m -> m.rank <= Data.RANK_INNER && m.role.isEmpty()) != null, 3000) >= 0, "a Thunder disciple is about");
			server.runCommand("gamerule advance_time false");
			String spied = server.computeOnServer(s -> {
				WorldData.Site t = home(s, "thunder");
				Npc n = npc(s, t, m -> m.rank <= Data.RANK_INNER && m.role.isEmpty());
				WorldData.get(s).spies.put(t.id, "frost#" + n.member);
				ServerPlayer p = ClientTests.player(s);
				p.teleportTo(n.getX() + 2, n.getY(), n.getZ());
				SectLife.talk(p, n);
				String o = String.join(" / ", opts(p));
				return pick(p, Lang.plain(Lang.k(Lang.NS + "rel.spy.ask"))) ? o : null;
			});
			say("the spy's talk: %s", spied);
			ClientTests.check(spied != null, "a disciple may be questioned on a spy day");
			ctx.waitTicks(10);
			boolean unmasked = server.computeOnServer(s -> {
				if (WorldData.get(s).spies.containsKey(home(s, "thunder").id)) return false;
				String name = Lang.plain(Lang.k(Lang.NS + "rel.spy.name", Lang.k(Lang.NS + "sect.frost")));
				for (Entity e : s.overworld().getAllEntities()) if (e.getCustomName() != null && e.getCustomName().getString().equals(name)) return true;
				return false;
			});
			ClientTests.check(unmasked, "the spy is unmasked and fights");
			server.runCommand("kill @e[type=!minecraft:player,distance=..20]");
			server.runCommand("time set " + t0); // back to the day of the war; the jump to day 31 ended it, so it is declared again
			server.runOnServer(s -> SectRelations.declare(s, "thunder", "frost", 3));
			ctx.waitTicks(20);

			// in the war Thunder's poles fly war banners
			int[] pole = server.computeOnServer(s -> {
				com.myriadthunder.world.Blueprint b = Sites.plan(home(s, "thunder"));
				java.util.List<int[]> l = b == null ? null : b.posts.get("festival_banner");
				return l == null || l.isEmpty() ? null : l.get(l.size() / 2);
			});
			ClientTests.check(pole != null, "Thunder's poles have banner posts");
			server.runCommand("tp @p " + (pole[0] + 3) + " " + (pole[1] - 5) + " " + (pole[2] + 3));
			ctx.waitTicks(260);
			int flags = server.computeOnServer(s -> {
				int n = 0;
				net.minecraft.core.BlockPos c = ClientTests.player(s).blockPosition();
				for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(c.offset(-64, -20, -64), c.offset(64, 30, 64))) if (s.overworld().getBlockState(q).is(com.myriadthunder.V6Wares.WAR_BANNER)) n++;
				return n;
			});
			say("war banners near Thunder's poles: %d", flags);
			ClientTests.check(flags > 0, "war banners fly in a war");
			ctx.setScreen(() -> null);
			server.runCommand("tp @p " + (pole[0] + 6) + " " + (pole[1] - 4) + " " + (pole[2] + 6) + " facing " + pole[0] + " " + pole[1] + " " + pole[2]);
			ctx.waitTicks(60);
			ctx.takeScreenshot("relations-war-banners");

			// a spy mission: Frost's robe, into Frost's library at night
			ClientTests.onPlayer(server, SectLife::missions);
			ClientTests.check(ClientTests.fromPlayer(server, p -> pick(p, "Spy on the")), "the board offers a spy mission");
			boolean robe = ClientTests.fromPlayer(server, p -> {
				for (ItemStack st : p.getInventory()) if ("frost".equals(ModContent.disguiseOf(st))) { p.setItemSlot(EquipmentSlot.CHEST, st.copy()); st.setCount(0); return true; }
				return false;
			});
			ClientTests.check(robe, "the steward hands over a Frost robe, and it is worn");
			server.runCommand("time set 18000");
			server.runCommand("gamemode survival @p");
			int[] lib = server.computeOnServer(s -> { for (WorldData.Zone z : home(s, "frost").zones) if (z.name.equals("library0")) return new int[]{z.cx(), z.y0 + 1, z.cz()}; return null; });
			ClientTests.check(lib != null, "Frost has a library");
			walkInto(ctx, server, "frost", lib);
			int have = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).mission == null ? -1 : ServerLogic.get(p).mission.have);
			say("the spy mission after reaching Frost's library: %d", have);
			ClientTests.check(have == 1, "the spy mission is done at the enemy's library");
			server.runCommand("gamemode creative @p");

			// the grand tournament, at a town on its day
			long day = server.computeOnServer(s -> Schedule.day(s.overworld().getOverworldClockTime()));
			long tday = day + Math.floorMod(GrandTournament.ON - day, GrandTournament.EVERY);
			server.runCommand("time set " + (24000L * tday + 6000));
			String[] town = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				ServerPlayer p = ClientTests.player(s);
				WorldData.Site best = null;
				for (WorldData.Site t : d.sites) if (t.parent == null && GrandTournament.hosts(d, t) && (best == null || t.dist(p.getX(), p.getZ()) < best.dist(p.getX(), p.getZ()))) best = t;
				return best == null ? null : new String[]{best.id, best.name, String.valueOf(best.x), String.valueOf(best.y), String.valueOf(best.z)};
			});
			ClientTests.check(town != null, "a town holds the tournament");
			say("the tournament town: %s (grounds %s)", town[1], server.computeOnServer(q -> { for (WorldData.Zone z : WorldData.get(q).site(town[0]).zones) if (z.name.equals("tourney")) return true; return false; }));
			server.runCommand("tp @p " + town[2] + " " + (Integer.parseInt(town[3]) + 20) + " " + town[4]);
			// the judge of the grounds (plan generation 6), else a gate guard
			int[] post = server.computeOnServer(s -> {
				int[] g = null;
				// a town's people live at their posts: the home is the post
				for (Roster.Member m : WorldData.get(s).site(town[0]).roster) if (!m.dead) {
					if ("tourney_judge".equals(m.role)) return new int[]{m.hx, m.hy, m.hz, 1};
					if (g == null && "guard".equals(m.role)) g = new int[]{m.hx, m.hy, m.hz, 0};
				}
				return g;
			});
			ClientTests.check(post != null, "the town has a judge or a guard at a post");
			say("entry with the %s at %d %d %d", post[3] == 1 ? "judge" : "guard", post[0], post[1], post[2]);
			server.runCommand("tp @p " + post[0] + " " + (post[1] + 1) + " " + (post[2] + 2));
			ClientTests.check(server.waitFor(s -> keeper(s, town[0]) != null, 3000) >= 0, "the keeper of the lists is at the post");
			String entry = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Npc n = keeper(s, town[0]);
				SectLife.talk(p, n);
				String o = String.join(" / ", opts(p));
				return o;
			});
			say("the keeper's talk on the grand day: %s", entry);
			boolean peak = server.computeOnServer(s -> GrandTournament.peak(WorldData.get(s)) != null);
			// 2.4.16: with a peak sited, the grand tournament is fought there and the town keeps only its own
			ClientTests.check(peak ? !entry.contains("Fight your") : entry.contains("Fight your first bout"), peak ? "the town holds no grand tournament once the peak stands" : "a world without its peak holds the grand tournament in a town");

			// 2.4.16: the town tournament, every five days: three bouts, and the champion's sect is blessed
			long town5 = tday + 1 + Math.floorMod(GrandTournament.TOWN_ON - (tday + 1), GrandTournament.TOWN_EVERY);
			server.runCommand("time set " + (24000L * town5 + 6000));
			ctx.waitTicks(20);
			String[] rounds = {"quarter-final", "semi-final", "final"};
			for (int i = 0; i < 3; i++) {
				String r = rounds[i];
				boolean began = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); SectLife.talk(p, keeper(s, town[0])); return pick(p, "Fight your " + r); });
				ClientTests.check(began, "the town tournament's " + r + " begins");
				ctx.waitTicks(10);
				server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
				server.runCommand("tp @p " + post[0] + " " + (post[1] + 1) + " " + (post[2] + 2));
				ctx.waitTicks(20);
			}
			String townWon = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); return "wins " + c.grandWins + " blessing " + Resources.blessing(SectResources.ledger(Sites.homeOf(WorldData.get(s), "thunder")), Schedule.day(s.overworld().getOverworldClockTime())) + " knows the peak " + c.peakKnown; });
			say("the town champion: %s", townWon);
			ClientTests.check(townWon.startsWith("wins 3 blessing " + Resources.TOWN_BLESS), "the town champion's sect is blessed");
			ClientTests.check(!peak || townWon.endsWith("true"), "the town champion is invited to the peak");

			// 2.4.16: the grand champion (in the town, or on the peak once it stands): the larger blessing, and a rank as a mark of promise
			// 2.4.16: the peak: found by coming near it, its judge on the summit, the invitation the town's judge gave
			String letter = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
					net.minecraft.world.item.ItemStack st = p.getInventory().getItem(i);
					if (st.getItem().builtInRegistryHolder().key().identifier().getPath().equals("invitation")) {
						var lore = st.get(net.minecraft.core.component.DataComponents.LORE);
						return lore == null ? "no lore" : lore.lines().stream().map(x -> x.getString()).reduce((x, y) -> x + " / " + y).orElse("");
					}
				}
				return null;
			});
			say("the invitation: %s", letter);
			if (peak) ClientTests.check(letter != null && letter.contains("blocks away"), "the town champion is handed a sealed invitation naming the way");
			int[] judge = peak ? server.computeOnServer(s -> {
				WorldData.Site pk = GrandTournament.peak(WorldData.get(s));
				for (Roster.Member m : pk.roster) if ("peak_judge".equals(m.role)) return new int[]{m.hx, m.hy, m.hz, pk.x, pk.y, pk.z};
				return null;
			}) : null;
			if (peak) {
				ClientTests.check(judge != null, "the peak has its judge");
				say("the peak at %d %d %d, its judge at %d %d %d", judge[3], judge[4], judge[5], judge[0], judge[1], judge[2]);
				server.runOnServer(s -> ServerLogic.get(ClientTests.player(s)).peakKnown = false);
				server.runCommand("tp @p " + (judge[3] + 100) + " " + (judge[4] + 80) + " " + judge[5]);
				ctx.waitTicks(220);
				ClientTests.check(ClientTests.fromPlayer(server, p -> ServerLogic.get(p).peakKnown), "a player who comes within 64 blocks of the mountain knows the peak");
				server.runCommand("tp @p " + judge[0] + " " + (judge[1] + 1) + " " + (judge[2] + 2));
				ClientTests.check(server.waitFor(s -> peakJudge(s) != null, 3000) >= 0, "the judge stands on the summit");
			}
			long g15 = tday + GrandTournament.EVERY;
			server.runCommand("time set " + (24000L * g15 + 6000));
			ctx.waitTicks(20);
			for (int i = 0; i < GrandTournament.BOUTS; i++) {
				String began = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); SectLife.talk(p, peak ? peakJudge(s) : keeper(s, town[0])); String o = String.join(" / ", opts(p)); return pick(p, "Fight your") ? o : "no: " + o; });
				if (i == 0) say("the grand tournament's judge: %s", began);
				ClientTests.check(!began.startsWith("no"), "grand bout " + (i + 1) + " begins");
				ctx.waitTicks(10);
				server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
				if (peak) server.runCommand("tp @p " + judge[0] + " " + (judge[1] + 1) + " " + (judge[2] + 2));
				else server.runCommand("tp @p " + post[0] + " " + (post[1] + 1) + " " + (post[2] + 2));
				ctx.waitTicks(20);
			}
			String grand = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); return "wins " + c.grandWins + " waiver " + c.grandWaiver + " blessing " + Resources.blessing(SectResources.ledger(Sites.homeOf(WorldData.get(s), "thunder")), Schedule.day(s.overworld().getOverworldClockTime())); });
			say("the grand champion: %s", grand);
			ClientTests.check(grand.equals("wins " + GrandTournament.BOUTS + " waiver true blessing " + Resources.GRAND_BLESS), "the grand champion's sect has the larger blessing, and the champion a waiver");
			String raised = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); Cultivator c = ServerLogic.get(p); int r0 = c.rank; SectLife.promote(p, Sites.homeOf(WorldData.get(s), "thunder"), null); return r0 + " to " + c.rank + " waiver " + c.grandWaiver; });
			say("the mark of promise: %s", raised);
			ClientTests.check(raised.equals(Data.RANK_INNER + " to " + Data.RANK_CORE + " waiver false"), "the grand champion is raised one rank, nothing asked, once");
			String top = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.grandWaiver = true; boolean wv = com.myriadthunder.core.Rules.waived(c); c.grandWaiver = false; return String.valueOf(wv); });
			ClientTests.check(top.equals("false"), "a core disciple is never raised to elder by the waiver");

			// 2.4.16: the sect tournament, every ten days: three bouts against the sect's own, a vault token for the champion
			server.runCommand("gamemode creative @p");
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.rank = Data.RANK_INNER; });
			int[] arena = server.computeOnServer(s -> { WorldData.Zone z = home(s, "thunder").zone("arena"); return z == null ? null : new int[]{z.cx(), z.y0 + 2, z.cz()}; });
			ClientTests.check(arena != null, "Thunder has an arena");
			server.runCommand("tp @p " + arena[0] + " " + arena[1] + " " + arena[2]);
			ctx.waitTicks(200);
			long sday = town5 + 1 + Math.floorMod(Schedule.SECT_TOURNEY_ON - (town5 + 1), Schedule.SECT_TOURNEY_EVERY);
			server.runCommand("time set " + (24000L * sday + 6000));
			ctx.waitTicks(20);
			int tokens = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).tokens);
			for (int i = 0; i < 3; i++) {
				int n = i + 1;
				String began = server.computeOnServer(s -> {
					ServerPlayer p = ClientTests.player(s);
					SectLife.Talk t = new SectLife.Talk("Elder", "");
					SectLife.tournament(p, ServerLogic.get(p), home(s, "thunder"), t);
					SectLife.show(p, t);
					String o = String.join(" / ", opts(p));
					return pick(p, "Enter the sect tournament: bout " + n) ? o : "no: " + o;
				});
				say("the sect tournament: %s", began);
				ClientTests.check(!began.startsWith("no"), "bout " + n + " of the sect tournament begins");
				ctx.waitTicks(10);
				server.runOnServer(s -> Gates.settle(ClientTests.player(s), true));
				ctx.waitTicks(10);
			}
			String sect = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); return c.sectWins + " tokens +" + (c.tokens - tokens); });
			say("the sect champion: %s", sect);
			ClientTests.check(sect.equals("3 tokens +1"), "the sect's champion wins three bouts and a vault token");
			say("all relations checks passed");
		}
	}
}
