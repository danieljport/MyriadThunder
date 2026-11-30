package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.MissionBoard;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.Missions;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * The mission board (2.4.17, MT_TEST=missions): the day's postings; a letter carried to another sect; a merchant
 * escorted to a town through an ambush; a named beast hunted; the herb fields watched by night; gathering in the
 * beast garden; a posting let run out; a master's run of three tasks and an elder's single task.
 */
final class MissionsTour {
	private MissionsTour() {}

	static void say(String f, Object... a) { System.out.println("[missions] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static String opts(ServerPlayer p) {
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return "";
		List<String> o = new ArrayList<>();
		for (SectLife.Talk.Opt x : t.opts) o.add(Lang.plain(x.label()) + (x.active() ? "" : " [closed]"));
		return String.join(" / ", o);
	}

	static Cultivator.Mission m(MinecraftServer s) { return ServerLogic.get(ClientTests.player(s)).mission; }

	/** Stand the player on the ground at (x, z), waiting for the land to load. */
	static void go(ClientGameTestContext ctx, TestServerContext server, int x, int z) {
		server.runCommand("tp @p " + x + " 200 " + z);
		ctx.waitTicks(120);
		int y = server.computeOnServer(s -> s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
		server.runCommand("tp @p " + x + " " + y + " " + z);
		ctx.waitTicks(40);
	}

	/** The player fells a living thing, as a blow of theirs would. */
	static void fell(ServerPlayer p, Mob e) {
		ServerLevel lv = (ServerLevel) p.level();
		e.setHealth(1);
		e.hurtServer(lv, p.damageSources().playerAttack(p), 1000);
	}

	static MissionBoard.Posting post(int no, MissionBoard.Kind k, int text) { return new MissionBoard.Posting(no, k, 0, MissionBoard.need(k, 0), text); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:slow_falling 3000 0 true", "effect give @p minecraft:resistance 3000 4 true", "effect give @p minecraft:regeneration 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.merit = 10000; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).z});
			go(ctx, server, mid[0], mid[1]);

			// the day's board
			String board = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); SectLife.missions(p); return opts(p); });
			say("the board: %s", board);
			int posted = server.computeOnServer(s -> ServerLogic.live(ClientTests.player(s)).talk.notes.size());
			ClientTests.check(posted >= MissionBoard.POSTS_MIN - 2 && posted <= MissionBoard.POSTS_MAX, "the board shows the day's postings (" + posted + ")");
			ctx.waitTicks(10);
			ctx.takeScreenshot("missions-board");
			String means = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Site town = Missions.townForTest(d, home(s)), to = Missions.letterToForTest(d, "thunder");
				return "town " + (town == null ? "-" : town.name + " " + Math.round(home(s).dist(town.x, town.z))) + ", letter to " + (to == null ? "-" : to.sect + " " + Math.round(home(s).dist(to.x, to.z)));
			});
			say("Thunder trades with %s", means);
			ctx.setScreen(() -> null);
			// a posting taken is gone from the board for the day
			String took = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				List<MissionBoard.Posting> ps = Missions.today(WorldData.get(s), home(s), Schedule.day(s.overworld().getOverworldClockTime()));
				MissionBoard.Posting first = null;
				for (MissionBoard.Posting x : ps) if (x.band() == 0 && x.kind() != MissionBoard.ESCORT && x.kind() != MissionBoard.LETTER) { first = x; break; }
				if (first == null) return "none";
				Missions.takeForTest(p, first);
				String held = Lang.plain(Missions.line(p, ServerLogic.get(p)));
				Missions.drop(p);
				SectLife.missions(p);
				return first.kind().id() + " | " + held + " | merit " + Math.round(ServerLogic.get(p).merit) + " | " + opts(p);
			});
			say("took and gave up: %s", took);
			ClientTests.check(!took.equals("none") && Long.parseLong(took.split("merit ")[1].split(" ")[0]) < 10000, "giving a posting up costs contribution");

			// 1. a letter to another sect
			String letter = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				ServerLogic.get(p).mission = null;
				Missions.takeForTest(p, post(101, MissionBoard.LETTER, 3));
				Cultivator.Mission ms = m(s);
				return ms == null ? "none" : ms.place + " " + ms.x + " " + ms.z;
			});
			say("letter: %s", letter);
			ClientTests.check(!letter.equals("none"), "a letter is taken");
			String toId = letter.split(" ")[0];
			int lx = Integer.parseInt(letter.split(" ")[1]), lz = Integer.parseInt(letter.split(" ")[2]);
			go(ctx, server, lx, lz);
			String given = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				WorldData.Site to = WorldData.get(s).site(toId);
				Roster.Member elder = null;
				for (Roster.Member r : to.roster) if (!r.dead && r.rank >= Data.RANK_ELDER) { elder = r; break; }
				if (elder == null) return "no elder";
				SectLife.Talk t = new SectLife.Talk("x", null);
				Missions.deliver(p, c, to, elder, t);
				if (t.opts.isEmpty()) return "no option";
				t.opts.get(0).run().accept(p);
				int letters = 0;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(net.minecraft.world.item.Items.PAPER)) letters++;
				double before = c.merit, r = Missions.handInForTest(p);
				return "done " + (c.mission == null) + " paid " + Math.round(r) + " letters left " + letters + " merit +" + Math.round(c.merit - before);
			});
			say("letter delivered: %s", given);
			ClientTests.check(given.startsWith("done true") && given.contains("letters left 0") && !given.contains("paid -"), "the letter is handed to an elder of the other sect and the posting pays");

			// 2. a merchant to the town, through an ambush
			go(ctx, server, mid[0], mid[1]);
			String esc = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Missions.takeForTest(p, post(102, MissionBoard.ESCORT, 4));
				Cultivator.Mission ms = m(s);
				Npc n = Missions.merchantOf(p);
				return ms == null ? "none" : ms.place + " " + ms.x + " " + ms.z + " merchant " + (n == null ? "-" : n.getName().getString() + " " + Math.round(n.getMaxHealth()));
			});
			say("escort: %s", esc);
			ClientTests.check(esc.contains("merchant Merchant"), "the merchant falls in beside the player");
			int tx = Integer.parseInt(esc.split(" ")[1]), tz = Integer.parseInt(esc.split(" ")[2]);
			server.runCommand("gamemode creative @p");
			go(ctx, server, (mid[0] + tx) / 2, (mid[1] + tz) / 2);
			ctx.waitTicks(60);
			String amb = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Npc n = Missions.merchantOf(p);
				int raiders = 0;
				for (Npc r : s.overworld().getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(60), x -> x.rival != null)) raiders++;
				return "met " + m(s).met + " raiders " + raiders + " merchant " + (n == null ? "-" : Math.round(n.getHealth()) + " at " + Math.round(n.distanceTo(p)));
			});
			say("on the road: %s", amb);
			ClientTests.check(amb.contains("met true") && !amb.contains("raiders 0"), "raiders fall on the merchant on the road");
			ctx.waitTicks(100);
			String hold = server.computeOnServer(s -> { Npc n = Missions.merchantOf(ClientTests.player(s)); return n == null ? "gone, mission " + (m(s) == null ? "failed" : "held") : Math.round(n.getHealth()) + " of " + Math.round(n.getMaxHealth()); });
			say("the merchant after five seconds of the ambush: %s", hold);
			server.runOnServer(s -> { for (Npc r : s.overworld().getEntitiesOfClass(Npc.class, ClientTests.player(s).getBoundingBox().inflate(80), x -> x.rival != null)) r.discard(); });
			if (server.computeOnServer(s -> m(s) == null)) {
				say("the merchant fell in the ambush; taking the escort again to see it through");
				server.runOnServer(s -> Missions.takeForTest(ClientTests.player(s), post(103, MissionBoard.ESCORT, 4)));
				server.runOnServer(s -> m(s).met = true);
			}
			go(ctx, server, tx, tz);
			ctx.waitTicks(60);
			String arrived = server.computeOnServer(s -> { Cultivator.Mission ms = m(s); return ms == null ? "none" : ms.have + " of " + ms.need + " merchant " + (Missions.merchantOf(ClientTests.player(s)) == null ? "gone" : "here"); });
			say("at the town: %s", arrived);
			ClientTests.check(arrived.startsWith("1 of 1") && arrived.contains("gone"), "the merchant reaches the town and the escort is done");
			server.runOnServer(s -> Missions.handInForTest(ClientTests.player(s)));
			server.runCommand("gamemode survival @p");

			// 3. a named beast
			go(ctx, server, mid[0], mid[1]);
			int[] bp = server.computeOnServer(s -> { Missions.takeForTest(ClientTests.player(s), post(104, MissionBoard.BEAST, 9)); Cultivator.Mission ms = m(s); return new int[]{ms.x, ms.z}; });
			say("the beast: %s at %d %d (%s)", server.computeOnServer(s -> Lang.plain(m(s).name)), bp[0], bp[1], server.computeOnServer(s -> m(s).place));
			go(ctx, server, bp[0] + 20, bp[1]);
			ctx.waitTicks(60);
			String beast = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Mob b = Missions.beastOf(p);
				if (b == null) { Cultivator.Mission ms = m(s); int y = s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ms.x, ms.z); return "none; player at " + p.blockPosition().toShortString() + ", its ground " + s.overworld().getBlockState(new net.minecraft.core.BlockPos(ms.x, y - 1, ms.z)); }
				String what = b.getName().getString() + " " + Math.round(b.getMaxHealth()) + " hp";
				fell(p, b);
				return what + ", after the blow: " + m(s).have + " of " + m(s).need;
			});
			say("the beast: %s", beast);
			ClientTests.check(beast.endsWith("1 of 1"), "the named beast stands near its ground, and felling it does the mission");
			server.runOnServer(s -> Missions.handInForTest(ClientTests.player(s)));

			// 4. the herb fields by night
			int[] farm = server.computeOnServer(s -> { for (WorldData.Zone z : home(s).zones) if (z.name.startsWith("farm_") || z.name.equals("herbs")) return new int[]{z.cx(), z.cz()}; return null; });
			ClientTests.check(farm != null, "Thunder has fields");
			go(ctx, server, farm[0], farm[1]);
			server.runOnServer(s -> Missions.takeForTest(ClientTests.player(s), post(105, MissionBoard.GUARD, 0)));
			ctx.waitTicks(40);
			ClientTests.check(server.computeOnServer(s -> Missions.nightOf(ClientTests.player(s)).isEmpty()), "nothing comes by day");
			server.runCommand("time set 14000");
			int waves = 0;
			for (int i = 0; i < 6 && server.computeOnServer(s -> m(s) != null && m(s).have < m(s).need); i++) {
				ctx.waitTicks(40);
				int n = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); List<Mob> l = new ArrayList<>(Missions.nightOf(p)); for (Mob x : l) fell(p, x); return l.size(); });
				if (n > 0) waves++;
				say("night watch: %d beasts felled, %s", n, server.computeOnServer(s -> m(s).have + " of " + m(s).need));
			}
			ClientTests.check(waves >= 2 && server.computeOnServer(s -> m(s).have >= m(s).need), "beasts come to the fields by night in waves, and driving them off does the watch");
			server.runOnServer(s -> Missions.handInForTest(ClientTests.player(s)));
			server.runCommand("time set noon");

			// 5. the beast garden
			int[] pen = server.computeOnServer(s -> { WorldData.Zone z = home(s).zone("pens"); return z == null ? null : new int[]{z.cx(), z.cz()}; });
			ClientTests.check(pen != null, "Thunder has a beast garden");
			go(ctx, server, pen[0], pen[1]);
			ctx.waitTicks(60);
			String gathered = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Missions.takeForTest(p, post(106, MissionBoard.GARDEN, 0));
				p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
				int tries = 0, again = 0;
				List<Entity> bs = new ArrayList<>();
				for (Entity e : s.overworld().getAllEntities()) if (e.entityTags().contains(Sites.TAG) && !(e instanceof Npc) && home(s).covers(e.getBlockX(), e.getBlockZ())) bs.add(e);
				for (Entity e : bs) {
					if (m(s) == null || m(s).have >= m(s).need) break;
					Missions.useEntity(p, s.overworld(), InteractionHand.MAIN_HAND, e, null);
					tries++;
				}
				if (!bs.isEmpty()) { int h = m(s).have; Missions.useEntity(p, s.overworld(), InteractionHand.MAIN_HAND, bs.get(0), null); again = m(s).have - h; }
				return bs.size() + " beasts, " + tries + " gathered from, " + m(s).have + " of " + m(s).need + ", twice from one +" + again;
			});
			say("the garden: %s", gathered);
			int nb = Integer.parseInt(gathered.split(" ")[0]);
			ClientTests.check(nb > 0 && gathered.contains(Math.min(5, nb) + " of 5") && gathered.endsWith("+0"), "the garden's beasts are gathered from, each once a minute");
			server.runOnServer(s -> { m(s).have = m(s).need; Missions.handInForTest(ClientTests.player(s)); });

			// 6. a posting let run out costs half its pay
			String late = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				Missions.takeForTest(p, post(107, MissionBoard.HUNT, 0));
				double pay = c.mission.reward, before = c.merit;
				c.mission.due = c.mission.day - 1;
				return pay + " " + before;
			});
			ctx.waitTicks(40);
			String after = server.computeOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); return (c.mission == null) + " " + c.merit; });
			say("run out: pay and merit %s, then gone and merit %s", late, after);
			double pay = Double.parseDouble(late.split(" ")[0]), m0 = Double.parseDouble(late.split(" ")[1]), m1 = Double.parseDouble(after.split(" ")[1]);
			ClientTests.check(after.startsWith("true") && Math.abs(m0 - m1 - Math.round(pay * MissionBoard.FAIL_COST)) < 1e-6, "a posting not done in time is lost, and costs half its pay");

			// 7. a master's run of three tasks
			go(ctx, server, mid[0], mid[1]);
			String chain = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				WorldData.Site h = home(s);
				Roster.Member elder = null;
				for (Roster.Member r : h.roster) if (!r.dead && r.rank == Data.RANK_ELDER) { elder = r; break; }
				c.master = "thunder#" + elder.id; c.masterName = "Elder " + elder.name; c.masterKind = "qi"; c.favour = 0;
				SectLife.Talk t = new SectLife.Talk("x", null);
				Missions.personal(p, c, com.myriadthunder.core.Rules.derive(c), h, elder, t);
				String offer = t.opts.isEmpty() ? "no offer" : Lang.plain(t.opts.get(0).label()) + ": " + Lang.plain(t.opts.get(0).tip());
				double merit0 = c.merit;
				int crystals0 = 0;
				Missions.askForTest(p, h, elder);
				List<String> steps = new ArrayList<>();
				for (int i = 0; i < 3 && c.mission != null; i++) {
					steps.add(c.mission.kind + " " + (c.mission.step + 1) + "/" + c.mission.chain);
					c.mission.have = c.mission.need;
					Missions.reportForTest(p, h, elder);
				}
				int crystals = 0;
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) for (net.minecraft.world.item.Item it : com.myriadthunder.Wares.CRYSTAL_ITEM) if (p.getInventory().getItem(i).is(it)) crystals += p.getInventory().getItem(i).getCount();
				return offer + " | " + String.join(", ", steps) + " | favour " + c.favour + " | merit +" + Math.round(c.merit - m0) + " | crystals " + (crystals - crystals0) + " | holds " + (c.mission == null ? "nothing" : c.mission.kind);
			});
			say("the master's tasks: %s", chain);
			ClientTests.check(chain.contains("1/3") && chain.contains("3/3") && chain.contains("favour " + (3 * MissionBoard.FAVOUR_TASK + MissionBoard.FAVOUR_CHAIN)) && chain.endsWith("holds nothing"), "a master gives three tasks in a run, with favour for each and more at the end");

			// 8. an elder's single task, once a day, for an inner disciple
			String elderTask = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				WorldData.Site h = home(s);
				c.rank = Data.RANK_INNER;
				Roster.Member other = null;
				for (Roster.Member r : h.roster) if (!r.dead && r.rank == Data.RANK_ELDER && !("thunder#" + r.id).equals(c.master)) { other = r; break; }
				SectLife.Talk t = new SectLife.Talk("x", null);
				Missions.personal(p, c, com.myriadthunder.core.Rules.derive(c), h, other, t);
				String first = t.opts.isEmpty() ? "none" : Lang.plain(t.opts.get(0).tip());
				Missions.askForTest(p, h, other);
				String k = c.mission == null ? "-" : c.mission.kind + " chain " + c.mission.chain;
				c.mission.have = c.mission.need;
				Missions.reportForTest(p, h, other);
				SectLife.Talk t2 = new SectLife.Talk("x", null);
				Missions.personal(p, c, com.myriadthunder.core.Rules.derive(c), h, other, t2);
				String again = t2.opts.isEmpty() ? "none" : (t2.opts.get(0).active() ? "open" : "closed: " + Lang.plain(t2.opts.get(0).tip()));
				return first + " | " + k + " | favour " + c.elderFavour.get("thunder#" + other.id) + " | again " + again;
			});
			say("an elder's task: %s", elderTask);
			ClientTests.check(elderTask.contains("chain 0") && elderTask.contains("favour " + MissionBoard.FAVOUR_TASK) && elderTask.contains("again closed"), "an elder gives an inner disciple one task a day, for favour with them");
			say("all missions checks passed");
		}
	}
}
