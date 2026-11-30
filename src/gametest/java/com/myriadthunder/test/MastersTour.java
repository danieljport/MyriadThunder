package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.ScripturePavilion;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Masters and the scripture pavilion (2.4.13, feature 3; MT_TEST=masters). At Thunder: a shelf of the ground floor
 * lists its scriptures; a copy runs while the disciple stays on the floor and gives a jade slip sealed to the sect;
 * the slip is read with a right-click; leaving the floor spoils a copy; a slip above one's rank teaches nothing; an
 * elder sets a test, takes the disciple when it is passed, and after leaving them no elder takes one for seven days.
 */
final class MastersTour {
	private MastersTour() {}

	static void say(String f, Object... a) { System.out.println("[masters] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site thunder(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static WorldData.Zone zone(MinecraftServer s, String name) { for (WorldData.Zone z : thunder(s).zones) if (z.name.equals(name)) return z; return null; }

	static String libraries(MinecraftServer s) {
		StringBuilder sb = new StringBuilder();
		for (WorldData.Zone z : thunder(s).zones) if (z.name.startsWith("library")) sb.append(z.name).append(' ').append(z.minRank).append("; ");
		return sb.toString();
	}

	static String blocks(MinecraftServer s, String name) {
		WorldData.Zone z = zone(s, name);
		java.util.Map<String, Integer> m = new java.util.TreeMap<>();
		for (BlockPos q : BlockPos.betweenClosed(z.x0, z.y0, z.z0, z.x1, z.y1, z.z1)) m.merge(s.overworld().getBlockState(q).getBlock().toString(), 1, Integer::sum);
		return z.x0 + "," + z.y0 + "," + z.z0 + " to " + z.x1 + "," + z.y1 + "," + z.z1 + " player " + ClientTests.player(s).blockPosition().toShortString() + " " + m;
	}

	/** A scripture shelf inside a library zone. */
	static int[] shelf(MinecraftServer s, String name) {
		WorldData.Zone z = zone(s, name);
		if (z == null) return null;
		for (BlockPos q : BlockPos.betweenClosed(z.x0, z.y0, z.z0, z.x1, z.y1, z.z1)) if (s.overworld().getBlockState(q).is(net.minecraft.world.level.block.Blocks.BOOKSHELF)) return new int[]{q.getX(), q.getY(), q.getZ()};
		return null;
	}

	/** Use the shelf and pick the scripture of this name; true when it was offered and active. */
	static boolean copy(ServerPlayer p, int[] at, String name) {
		// as a right-click on the bookcase does
		net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(new BlockPos(at[0], at[1], at[2])), net.minecraft.core.Direction.UP, new BlockPos(at[0], at[1], at[2]), false);
		ClientTests.check(com.myriadthunder.SectUse.useBlock(p, p.level(), InteractionHand.MAIN_HAND, hit) == InteractionResult.SUCCESS, "the bookcase answers as a shelf");
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return false;
		for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).contains(name)) {
			if (!t.opts.get(i).active()) { say("%s refused: %s", name, Lang.plain(t.opts.get(i).tip())); return false; }
			SectLife.answer(p, i);
			return true;
		}
		return false;
	}

	static int slips(ServerPlayer p) {
		int n = 0;
		for (ItemStack st : p.getInventory()) if (ModContent.slipOf(st) != null) n++;
		return n;
	}

	static boolean use(ServerPlayer p, ItemStack st) {
		p.setItemInHand(InteractionHand.MAIN_HAND, st);
		p.gameMode.useItem(p, p.level(), st, InteractionHand.MAIN_HAND);
		return p.getMainHandItem().isEmpty();
	}

	/** A living elder of Thunder in the world near the player. */
	static Npc elder(MinecraftServer s) {
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n && thunder(s).id.equals(n.site) && n.isAlive()) {
			for (Roster.Member m : thunder(s).roster) if (m.id == n.member && m.rank == Data.RANK_ELDER && !m.dead) return n;
		}
		return null;
	}

	static String census(MinecraftServer s) {
		java.util.Map<String, Integer> m = new java.util.TreeMap<>();
		for (Entity e : s.overworld().getAllEntities()) if (e instanceof Npc n) {
			int r = -1;
			for (Roster.Member q : thunder(s).roster) if (q.id == n.member) r = q.rank;
			m.merge(n.site + ":" + r + ":" + n.act, 1, Integer::sum);
		}
		WorldData.Site t = thunder(s);
		StringBuilder sb = new StringBuilder();
		for (Roster.Member q : t.roster) if (!q.dead && q.rank == Data.RANK_ELDER) {
			var pl = com.myriadthunder.world.SectRoutine.place(t, q, new BlockPos(q.hx, q.hy, q.hz), q.hasPost ? new BlockPos(q.px, q.py, q.pz) : null, 2, s.overworld().getOverworldClockTime());
			int ax = pl == null ? q.hx : pl.at().getX(), az = pl == null ? q.hz : pl.at().getZ();
			sb.append(" elder ").append(q.id).append(" home ").append(q.hx).append(',').append(q.hy).append(',').append(q.hz).append(" at ").append(pl == null ? "-" : pl.at().toShortString() + " " + pl.act())
				.append(" built ").append(t.isBuilt(net.minecraft.world.level.ChunkPos.pack(ax >> 4, az >> 4)));
		}
		return m + " player " + ClientTests.player(s).blockPosition().toShortString() + " site " + t.x0 + "," + t.z0 + " to " + t.x1 + "," + t.z1 + " homes " + t.homes + sb;
	}

	/** The master offer in an elder's talk: [active, tip]. */
	static String[] offer(ServerPlayer p, Npc n) {
		SectLife.talk(p, n);
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return null;
		String label = Lang.plain(Lang.k(Lang.NS + "master.offer"));
		for (SectLife.Talk.Opt o : t.opts) if (Lang.plain(o.label()).equals(label)) return new String[]{String.valueOf(o.active()), o.tip() == null ? "" : Lang.plain(o.tip())};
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
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode creative @p"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_INNER; c.merit = 1e6; });
			int[] at = server.computeOnServer(s -> { WorldData.Site t = thunder(s); return new int[]{t.x, t.y, t.z}; });
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(thunder(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> thunder(s).staffed == 2, 2400) >= 0, "the site was staffed");

			// the ground floor: copy a scripture, staying on the floor
			String libs = server.computeOnServer(MastersTour::libraries);
			say("library zones: %s", libs);
			int[] mid = server.computeOnServer(s -> { WorldData.Zone z = zone(s, "library0"); return z == null ? null : new int[]{z.cx(), z.y0 + 1, z.cz()}; });
			ClientTests.check(mid != null, "Thunder's library has a ground floor");
			server.runCommand("tp @p " + mid[0] + " " + mid[1] + " " + mid[2]);
			try { server.waitFor(s -> shelf(s, "library0") != null, 1200); } catch (AssertionError e) { String why = server.computeOnServer(s -> blocks(s, "library0")); say("no shelf: %s", why); }
			int[] sh = server.computeOnServer(s -> shelf(s, "library0"));
			ClientTests.check(sh != null, "the ground floor of the library has a shelf");
			String yName = Data.canon("y_earth").name();
			double m0 = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).merit);
			ClientTests.check(ClientTests.fromPlayer(server, p -> copy(p, sh, yName)), "the shelf offers " + yName);
			ClientTests.check(ClientTests.fromPlayer(server, p -> "y_earth".equals(ScripturePavilion.copying(p))), "the copy has begun");
			ctx.setScreen(() -> null);
			ctx.takeScreenshot("masters-pavilion");
			server.runCommand("gamerule advance_time true");
			ctx.waitTicks(com.myriadthunder.core.Pavilion.copySec(0) * 20 + 60);
			int n = ClientTests.fromPlayer(server, MastersTour::slips);
			double m1 = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).merit);
			say("after the copy: %d slips, contribution %.0f to %.0f", n, m0, m1);
			ClientTests.check(n == 1 && Math.abs(m0 - m1 - Data.canon("y_earth").cost()) < 1e-6, "the copy gives one slip and costs its contribution");
			boolean read = ClientTests.fromPlayer(server, p -> {
				ItemStack st = null;
				for (ItemStack q : p.getInventory()) if (ModContent.slipOf(q) != null) { st = q.copy(); q.setCount(0); break; }
				return use(p, st) && ServerLogic.get(p).methods.known.containsKey(Methods.ofCanon("y_earth"));
			});
			ClientTests.check(read, "a right-click reads the slip and teaches the method");

			// leaving the floor spoils a copy
			String hName = Data.canon("y_heaven").name();
			ClientTests.check(ClientTests.fromPlayer(server, p -> copy(p, sh, hName)), "the shelf offers " + hName);
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			ctx.waitTicks(60);
			ClientTests.check(ClientTests.fromPlayer(server, p -> ScripturePavilion.copying(p) == null && slips(p) == 0), "leaving the floor ends the copy with no slip");

			// a slip above one's rank teaches nothing and is kept
			boolean kept = ClientTests.fromPlayer(server, p -> {
				String eid = Methods.ofCanon("e_earth");
				boolean used = use(p, ModContent.jadeSlip(eid, "thunder", Data.RANK_CORE));
				return !used && !ServerLogic.get(p).methods.known.containsKey(eid);
			});
			ClientTests.check(kept, "an inner disciple cannot learn from a core disciple's slip");
			boolean sealed = ClientTests.fromPlayer(server, p -> !use(p, ModContent.jadeSlip(Methods.ofCanon("m_heaven"), "sword", Data.RANK_INNER)));
			ClientTests.check(sealed, "a slip of another sect cannot be learnt");
			ClientTests.onPlayer(server, p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));

			// an elder: a test, then the bond, then the wait after leaving
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			// where an elder is at noon (the sect's day puts them at their post or at a lesson, not at home)
			int[] home = server.computeOnServer(s -> {
				WorldData.Site t = thunder(s);
				for (Roster.Member m : t.roster) if (!m.dead && m.rank == Data.RANK_ELDER) {
					var pl = com.myriadthunder.world.SectRoutine.place(t, m, new BlockPos(m.hx, m.hy, m.hz), m.hasPost ? new BlockPos(m.px, m.py, m.pz) : null, 2, s.overworld().getOverworldClockTime());
					return pl == null ? new int[]{m.hx, m.hy, m.hz} : new int[]{pl.at().getX(), pl.at().getY(), pl.at().getZ()};
				}
				return null;
			});
			ClientTests.check(home != null, "Thunder has an elder");
			server.runCommand("tp @p " + home[0] + " " + (home[1] + 1) + " " + home[2]);
			try { server.waitFor(s -> elder(s) != null, 3000); } catch (AssertionError e) { String why = server.computeOnServer(MastersTour::census); say("no elder: %s", why); }
			ClientTests.check(server.computeOnServer(s -> elder(s) != null), "an elder is about");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.merit = 0; });
			String[] o = server.computeOnServer(s -> offer(ClientTests.player(s), elder(s)));
			say("the elder's offer, untested: %s", o == null ? "none" : String.join(" / ", o));
			ClientTests.check(o != null, "the elder offers to take a personal disciple");
			// pass every kind of test at once, then take the bond
			ClientTests.onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				c.merit = 1e6; c.pagoda = 9; c.laws.put("fire", 3);
				for (int i = 0; i < 12 && Math.floor(com.myriadthunder.core.Rules.derive(c).tau) < 2; i++) c.r++;
			});
			o = server.computeOnServer(s -> offer(ClientTests.player(s), elder(s)));
			say("the elder's offer, tested: %s", o == null ? "none" : String.join(" / ", o));
			ClientTests.check(o != null && o[0].equals("true"), "with the test passed the offer is open");
			boolean bound = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				SectLife.Talk t = ServerLogic.live(p).talk;
				String label = Lang.plain(Lang.k(Lang.NS + "master.offer"));
				for (int i = 0; i < t.opts.size(); i++) if (Lang.plain(t.opts.get(i).label()).equals(label)) { SectLife.answer(p, i); break; }
				Cultivator c = ServerLogic.get(p);
				return c.master != null && WorldData.get(s).disciples.getOrDefault(c.master, java.util.List.of()).contains(p.getUUID().toString());
			});
			ClientTests.check(bound, "the elder takes the disciple, and the world keeps the bond");
			ClientTests.onPlayer(server, p -> ServerLogic.action(p, new com.myriadthunder.Net.Action("master_leave", "", 0)));
			ctx.waitTicks(5);
			o = server.computeOnServer(s -> offer(ClientTests.player(s), elder(s)));
			say("after leaving: %s", o == null ? "none" : String.join(" / ", o));
			ClientTests.check(o != null && o[0].equals("false") && ClientTests.fromPlayer(server, p -> ServerLogic.get(p).master == null), "after leaving, no elder takes one at once");
			long freeDay = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).masterFreeDay);
			server.runCommand("time set " + (24000L * (freeDay + 1) + 6000));
			ctx.waitTicks(20);
			o = server.computeOnServer(s -> offer(ClientTests.player(s), elder(s)));
			say("seven days on: %s", o == null ? "none" : String.join(" / ", o));
			ClientTests.check(o != null && o[0].equals("true"), "seven days on, the elder would take them again");
			say("all master and pavilion checks passed");
		}
	}
}
