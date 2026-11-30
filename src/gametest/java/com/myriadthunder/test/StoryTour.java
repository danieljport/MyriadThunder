package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Stories;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.Journal;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The storyline engine (2.4.37, MT_TEST=story): in the Azure Thunder Peak, talk until a hint slips; the field gives
 * its clue by standing there, the smith and the shrine keeper (or whoever this sect has instead) tell theirs; with
 * the last, the way in is known; the Wanderer's Journal keeps the page.
 */
final class StoryTour {
	private StoryTour() {}

	static void say(String f, Object... a) { System.out.println("[story] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static int bits(MinecraftServer s) { return ServerLogic.get(ClientTests.player(s)).stories.getOrDefault("chained_storm", 0); }

	/** A member with this role (or an ordinary disciple for ""), made to stand next to the player. */
	static Npc member(MinecraftServer s, String role) {
		ServerPlayer p = ClientTests.player(s);
		for (Roster.Member m : home(s).roster) if (!m.dead && m.role.equals(role) && m.rank < Data.RANK_LEADER) {
			Npc n = People.summon(s.overworld(), home(s), m, p.blockPosition().north(2));
			if (n != null) n.snapTo(p.getX(), p.getY(), p.getZ() - 2, 0, 0);
			return n;
		}
		return null;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_CORE; c.r = 4; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> home(s).staffed == 2, 2400) >= 0, "the site was staffed");
			ctx.waitTicks(100);

			// 1. talk until a hint slips (1 in 12)
			int talks = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Npc n = member(s, "");
				for (int i = 1; i <= 200; i++) { SectLife.talk(p, n); if (Stories.heard(bits(s))) return i; }
				return -1;
			});
			say("a hint after %d talk(s)", talks);
			ClientTests.check(talks > 0, "a hint slips out in talk");
			ctx.setScreen(() -> null);

			// 2. the clue of a place: stand in it
			String[] zone = server.computeOnServer(s -> {
				Stories.Clue cl = Stories.BY_SECT.get("thunder").clues()[0];
				WorldData.Zone z = home(s).zone(cl.where());
				if (z == null) z = home(s).zone("hall");
				return new String[]{z.name, String.valueOf(z.cx()), String.valueOf(z.y0 + 1), String.valueOf(z.cz())};
			});
			say("the place clue is in the %s", zone[0]);
			server.runCommand("tp @p " + zone[1] + " " + zone[2] + " " + zone[3]);
			ctx.waitTicks(40);
			ClientTests.check(Stories.found(server.computeOnServer(StoryTour::bits), 0), "standing in the " + zone[0] + " finds its clue");

			// 3. the clues people tell
			String told = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				StringBuilder b = new StringBuilder();
				for (String role : new String[]{"forge", "shrine", "library", "examiner"}) {
					Npc n = member(s, role);
					if (n == null) continue;
					SectLife.talk(p, n);
					b.append(role).append(' ').append(Integer.toBinaryString(bits(s))).append("; ");
				}
				return b.toString();
			});
			say("told: %s", told);
			int b = server.computeOnServer(StoryTour::bits);
			ClientTests.check(Stories.all(Stories.BY_SECT.get("thunder"), b) && (b & Stories.WAY) != 0, "every clue found, the way in known");
			ctx.setScreen(() -> null);

			// 4. the journal's page
			String page = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Journal.open(p);
				SectLife.Talk t = ServerLogic.live(p).talk;
				for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).startsWith("Stories")) { SectLife.answer(p, i); break; }
				t = ServerLogic.live(p).talk;
				if (!t.opts.isEmpty()) SectLife.answer(p, 0);
				t = ServerLogic.live(p).talk;
				return Lang.plain(t.title) + ": " + t.lines.size() + " lines";
			});
			say("the page: %s", page);
			ClientTests.check(page.startsWith("The Chained Storm") && page.contains("7 lines"), "the journal keeps the story's page");
			ctx.waitTicks(10);
			ctx.takeScreenshot("story-page");
			ctx.setScreen(() -> null);

			// 5. the way in (2.4.44): first a riddle (the trigram levers, worked on its screen) ...
			String levers = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				Stories.Story bg = Stories.BY_SECT.get("bagua");
				WorldData.Site h = Sites.homeOf(WorldData.get(s), "bagua");
				if (h == null) return "no site";
				c.stories.put(bg.id(), Stories.HEARD | Stories.WAY);
				com.myriadthunder.world.StoryPuzzles.show(p, h, bg);
				return "shown";
			});
			ctx.waitTicks(20);
			ctx.takeScreenshot("story-levers");
			levers = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				Stories.Story bg = Stories.BY_SECT.get("bagua");
				int[] a = com.myriadthunder.world.StoryPuzzles.answer(p, bg);
				SectLife.Talk t = ServerLogic.live(p).talk;
				int lines = t.lines.size();
				SectLife.answer(p, (a[0] + 1) % 8);   // a wrong lever: back to the start
				boolean back = (c.stories.get(bg.id()) & Stories.SOLVED) == 0;
				for (int i : a) SectLife.answer(p, i);
				return "lines " + lines + ", wrong kept shut " + back + ", solved " + ((c.stories.get(bg.id()) & Stories.SOLVED) != 0);
			});
			say("the trigram levers: %s", levers);
			ClientTests.check(levers.equals("lines 6, wrong kept shut true, solved true"), "the levers open only in the inscription's order");
			ctx.setScreen(() -> null);

			// ... and a deed: the Thunder seal answers only a lightning rod held in the rain
			server.runCommand("time set 18000");
			server.runCommand("tp @p " + zone[1] + " " + zone[2] + " " + zone[3]);
			ctx.waitTicks(40);
			String dry = server.computeOnServer(s -> { String g = com.myriadthunder.Gates.gateName(ClientTests.player(s)); return g == null ? "-" : g; });
			ClientTests.check(dry.equals("-") && (server.computeOnServer(StoryTour::bits) & Stories.SOLVED) == 0, "no storm, no copper: the seal stays shut");
			server.runCommand("weather rain");
			server.runOnServer(s -> ClientTests.player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LIGHTNING_ROD.asList().get(0))));
			ctx.waitTicks(40);

			// 6. the ending: the field at night, the keeper of the secret, the choice
			String foe = server.computeOnServer(s -> { String g = com.myriadthunder.Gates.gateName(ClientTests.player(s)); return g == null ? "-" : g; });
			say("the confrontation: %s", foe);
			ClientTests.check(!foe.equals("-"), "the story's ending begins in the field at night");
			ctx.waitTicks(20);
			ctx.takeScreenshot("story-climax");
			server.runOnServer(s -> com.myriadthunder.Gates.settle(ClientTests.player(s), true));
			ctx.waitTicks(10);
			String chose = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				SectLife.Talk t = ServerLogic.live(p).talk;
				String opts = t == null ? "-" : Lang.plain(t.opts.get(0).label()) + " / " + Lang.plain(t.opts.get(1).label());
				double rep0 = ServerLogic.get(p).rep.getOrDefault("thunder", 0.0);
				SectLife.answer(p, 0);
				return opts + " | rep " + Math.round(ServerLogic.get(p).rep.getOrDefault("thunder", 0.0) - rep0) + " | world " + home(s).story;
			});
			say("the choice: %s", chose);
			int fin = server.computeOnServer(StoryTour::bits);
			ClientTests.check((fin & Stories.DONE) != 0 && (fin & Stories.DARK) == 0 && chose.endsWith("world 1") && chose.contains("rep 25"), "brought into the light: the story ends, standing rises, the world remembers");
			ctx.setScreen(() -> null);
			say("PASS");
		}
	}
}
