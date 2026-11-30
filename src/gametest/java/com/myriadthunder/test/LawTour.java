package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Discipline;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLaw;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * Rules and punishment (2.4.36, MT_TEST=law): a chest emptied in another's room, seen, is theft and a fine; a fellow
 * disciple struck twice in one fight is one offence (the cliff); a third offence costs an inner disciple the rank; an
 * elder reads you the rules and hears an atonement; killing a fellow disciple casts you out, and the sect stays closed.
 */
final class LawTour {
	private LawTour() {}

	static void say(String f, Object... a) { System.out.println("[law] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static Cultivator c(MinecraftServer s) { return ServerLogic.get(ClientTests.player(s)); }

	/** An ordinary disciple of the sect, made to stand at the place. */
	static Npc disciple(MinecraftServer s, BlockPos at, int nth) {
		int k = 0;
		for (Roster.Member m : home(s).roster) if (!m.dead && m.rank < Data.RANK_ELDER && m.role.isEmpty() && k++ == nth) {
			Npc n = People.summon(s.overworld(), home(s), m, at);
			if (n != null) { n.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0); n.getNavigation().stop(); }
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
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.merit = 5000; c.meritEarned = 5000; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> home(s).staffed == 2, 2400) >= 0, "the site was staffed");
			// open ground in the outer court, where an outer disciple may stand
			int[] at = server.computeOnServer(s -> {
				for (WorldData.Zone z : home(s).zones) if (z.minRank == 0 && z.x1 - z.x0 >= 10 && z.z1 - z.z0 >= 10) return new int[]{z.cx(), z.y0 + 1, z.cz()};
				return new int[]{home(s).x, home(s).y, home(s).z};
			});
			server.runCommand("tp @p " + at[0] + " " + at[1] + " " + at[2]);
			ctx.waitTicks(100);

			// 1. theft: a chest in a room someone else claimed, emptied while a disciple watches
			String theft = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				ServerLevel lv = s.overworld();
				BlockPos me = p.blockPosition(), box = me.east(), eye = me.west(3);
				lv.setBlockAndUpdate(box, Blocks.CHEST.defaultBlockState());
				lv.setBlockAndUpdate(eye, Blocks.AIR.defaultBlockState());
				lv.setBlockAndUpdate(eye.above(), Blocks.AIR.defaultBlockState());
				ChestBlockEntity be = (ChestBlockEntity) lv.getBlockEntity(box);
				be.setItem(0, new ItemStack(Items.GOLD_INGOT, 5));
				WorldData.Claim cl = new WorldData.Claim();
				cl.owner = "someone-else"; cl.site = home(s).id; cl.key = "test";
				cl.box.add(new int[]{me.getX() - 4, me.getY() - 2, me.getZ() - 4, me.getX() + 4, me.getY() + 4, me.getZ() + 4});
				WorldData.get(s).claims.add(cl);
				Npc n = disciple(s, eye, 0);
				p.openMenu(be);
				return (n == null ? "no witness" : n.getCustomName().getString()) + ", sees " + (n != null && n.hasLineOfSight(p));
			});
			say("theft: %s", theft);
			ctx.waitTicks(20);
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); ((ChestBlockEntity) s.overworld().getBlockEntity(p.blockPosition().east())).removeItem(0, 5); p.closeContainer(); });
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			double merit1 = server.computeOnServer(s -> c(s).merit);
			int off1 = server.computeOnServer(s -> c(s).offences);
			say("after the theft: %d offence(s), contribution %.0f", off1, merit1);
			ClientTests.check(off1 == 1 && merit1 == 5000 - Discipline.fine(Data.RANK_OUTER), "a chest emptied in another's room, seen, is theft and a fine");

			// 2. two blows in one fight are one offence: the cliff
			server.runOnServer(s -> { Npc n = disciple(s, ClientTests.player(s).blockPosition().north(2), 1); SectLife.offence(ClientTests.player(s), n); SectLife.offence(ClientTests.player(s), n); });
			ctx.waitTicks(5);
			int off2 = server.computeOnServer(s -> c(s).offences);
			double chained = server.computeOnServer(s -> c(s).chained);
			say("after the fight: %d offence(s), chained %.0f s", off2, chained);
			ClientTests.check(off2 == 2 && chained >= Discipline.CLIFF_S - 1, "one fight is one offence, and the second sends you to the cliff");
			server.runOnServer(s -> { c(s).chained = 0; c(s).rank = Data.RANK_INNER; ServerLogic.live(ClientTests.player(s)).strikeAt = -10000; });
			server.runCommand("tp @p " + at[0] + " " + at[1] + " " + at[2]);
			ctx.waitTicks(10);

			// 3. a third offence costs the rank
			server.runOnServer(s -> SectLife.offence(ClientTests.player(s), disciple(s, ClientTests.player(s).blockPosition().north(2), 1)));
			ctx.waitTicks(5);
			ClientTests.check(server.computeOnServer(s -> c(s).rank) == Data.RANK_OUTER && server.computeOnServer(s -> c(s).offences) == 3, "a third offence costs an inner disciple the rank");

			// 4. an elder reads the rules and hears an atonement
			String read = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				SectLaw.rules(p, home(s));
				SectLife.Talk t = ServerLogic.live(p).talk;
				StringBuilder b = new StringBuilder();
				for (String l : t.lines) b.append(Lang.plain(l)).append(" | ");
				for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).startsWith("Atone")) { SectLife.answer(p, i); break; }
				return b.toString();
			});
			say("the rules: %s", read);
			ctx.waitTicks(10);
			ctx.takeScreenshot("law-rules");
			ctx.setScreen(() -> null);
			ClientTests.check(read.contains("3 offence") && server.computeOnServer(s -> c(s).offences) == 2, "the rules show the record, and an atonement strikes one offence");

			// 5. killing a fellow disciple casts you out; the sect stays closed
			server.runOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Npc n = disciple(s, p.blockPosition().north(2), 2);
				n.setHealth(1);
				n.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1000);
			});
			ctx.waitTicks(10);
			String after = server.computeOnServer(s -> { Cultivator c = c(s); return c.sect + " rank " + c.rank + " banned " + c.banned + " rep " + c.rep.get("thunder"); });
			say("after the killing: %s", after);
			ClientTests.check(server.computeOnServer(s -> c(s).sect == null && c(s).banned.containsKey("thunder")), "a killing casts you out");
			ClientTests.check(server.computeOnServer(s -> SectLaw.banLeft(ClientTests.player(s), c(s), "thunder")) == Discipline.BAN_DAYS, "the ban runs thirty days");
			say("PASS");
		}
	}
}
