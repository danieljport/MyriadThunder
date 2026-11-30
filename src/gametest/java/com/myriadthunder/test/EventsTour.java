package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.SectEvents;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.SectEventRun;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/**
 * Sect events (2.4.57, MT_TEST=events), each begun by the operator's command in Azure Thunder:
 * the tide comes in three waves outside the wall, pays for each beast and for holding the gate, and its bodies go when
 * no one is there; the spy lurks and sets on no one until found, then fights, and pays when taken; the visiting elder
 * cannot be hurt, and gives a word of guidance once.
 */
final class EventsTour {
	private EventsTour() {}

	static void say(String f, Object... a) { System.out.println("[events] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static SectEventRun.Run run(MinecraftServer s) { return SectEventRun.running(home(s).id); }

	static String force(TestServerContext server, SectEvents.Kind k) {
		return (String) server.<String, RuntimeException>computeOnServer(s -> { String w = SectEventRun.force(ClientTests.player(s), k); return w == null ? "" : w; });
	}

	/** Fell every live beast of the tide by the player's hand; returns how many. */
	static int fell(TestServerContext server) {
		return server.computeOnServer(s -> {
			ServerPlayer p = ClientTests.player(s);
			SectEventRun.Run r = run(s);
			int n = 0;
			for (Mob b : new java.util.ArrayList<>(r.beasts)) if (b.isAlive()) { b.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e6f); n++; }
			return n;
		});
	}

	static void waitSec(ClientGameTestContext ctx, int s) { ctx.waitTicks(20 * s); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String cmd : new String[]{"gamerule advance_time false", "time set 13000", "weather clear", "difficulty normal", "effect give @p minecraft:resistance 3000 4 true", "effect give @p minecraft:slow_falling 900 0 true"}) server.runCommand(cmd);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.entry = 2; });
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			server.runCommand("tp @p " + mid[0] + " " + (mid[1] + 30) + " " + mid[2]);
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> home(s).staffed == 2 && !home(s).zones.isEmpty(), 2400) >= 0, "the site was staffed");
			int[] gate = server.computeOnServer(s -> {
				for (com.myriadthunder.core.Roster.Member m : home(s).roster) if (!m.dead && "gate".equals(m.role) && m.hasPost && !Sites.walled(home(s), m.px, m.pz)) return new int[]{m.px, m.py, m.pz};
				return null;
			});
			ClientTests.check(gate != null, "a gate guard keeps a post outside the wall");
			server.runCommand("tp @p " + gate[0] + " " + (gate[1] + 1) + " " + gate[2]);
			waitSec(ctx, 4);

			// the tide: three waves outside the wall, a bit of contribution for each beast, more for holding the gate
			String why = force(server, SectEvents.Kind.TIDE);
			ClientTests.check(why.isEmpty(), "the tide begins: " + why);
			double m0 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
			int felled = 0;
			for (int wv = 0; wv < SectEvents.WAVES; wv++) {
				final int want = wv + 1;
				ClientTests.check(server.waitFor(s -> run(s).wave >= want && !run(s).beasts.isEmpty(), 20 * 12) >= 0, "wave " + want + " came");
				String where = server.computeOnServer(s -> {
					SectEventRun.Run r = run(s);
					int out = 0, tagged = 0;
					for (Mob b : r.beasts) { if (!Sites.walled(home(s), b.getBlockX(), b.getBlockZ())) out++; if (b.entityTags().contains(SectEventRun.TAG)) tagged++; }
					return r.beasts.size() + " " + out + " " + tagged;
				});
				say("wave %d: beasts, outside the wall, tagged: %s", want, where);
				String[] q = where.split(" ");
				ClientTests.check(Integer.parseInt(q[0]) == SectEvents.waveSize(wv) && q[0].equals(q[1]) && q[0].equals(q[2]), "wave " + want + " is whole, outside the wall and tagged");
				felled += fell(server);
				ctx.waitTicks(5);
			}
			ClientTests.check(server.waitFor(s -> run(s).over, 20 * 4) >= 0, "the tide is over once the last wave falls");
			double m1 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
			double each = server.computeOnServer(s -> SectEvents.merit(SectEvents.BEAST_BOUTS, com.myriadthunder.core.Rules.derive(ServerLogic.get(ClientTests.player(s))).tau));
			double held = server.computeOnServer(s -> SectEvents.merit(SectEvents.HELD_BOUTS, com.myriadthunder.core.Rules.derive(ServerLogic.get(ClientTests.player(s))).tau));
			boolean wasHeld = server.computeOnServer(s -> run(s).held);
			// every hostile kill also pays the usual hunting contribution (Rules.onKill)
			double hunt = server.computeOnServer(s -> 0.2 * Math.pow(1.9, Math.max(1, Math.floor(com.myriadthunder.core.Rules.derive(ServerLogic.get(ClientTests.player(s))).tau))));
			double mult = server.computeOnServer(s -> com.myriadthunder.core.Sects.meritMult(ServerLogic.get(ClientTests.player(s))));
			say("tide: %d felled, contribution %.1f to %.1f (each %.0f, held %.0f, times %.2f), held %s", felled, m0, m1, each, held, mult, wasHeld);
			ClientTests.check(felled == 12 && wasHeld && Math.abs(m1 - m0 - (felled * (each + hunt) + held) * mult) < 0.5, "the tide pays for each beast and for holding the gate");

			// the tide passes by when no one of the sect is there: its beasts go, and none loads again
			why = force(server, SectEvents.Kind.TIDE);
			ClientTests.check(why.isEmpty() && server.waitFor(s -> !run(s).beasts.isEmpty(), 20 * 10) >= 0, "a second tide comes");
			server.runCommand("tp @p " + (mid[0] + 3000) + " 200 " + mid[2]);
			ClientTests.check(server.waitFor(s -> run(s).over, 20 * (SectEvents.ABSENT_SECONDS + 10)) >= 0, "with no one there the tide passes by");
			int left = server.computeOnServer(s -> { int n = 0; for (var e : s.overworld().getAllEntities()) if (e.entityTags().contains(SectEventRun.TAG) && !e.isRemoved()) n++; return n; });
			say("after the tide passed: %d tagged beasts in the world", left);
			ClientTests.check(left == 0, "a passed tide leaves no beasts behind");

			// the spy: lurks and sets on no one until found, then fights; taken, the sect pays
			server.runCommand("tp @p " + gate[0] + " " + (gate[1] + 1) + " " + gate[2]);
			waitSec(ctx, 4);
			server.runCommand("time set 16000");
			why = force(server, SectEvents.Kind.SPY);
			if (!why.isEmpty()) say("no spy: %s", why);
			else {
				say("spy: %s", (String) server.<String, RuntimeException>computeOnServer(s -> { SectEventRun.Run r = run(s); return "over " + r.over + ", npc " + (r.npc != null) + ", fails " + r.fails; }));
				ClientTests.check(server.waitFor(s -> run(s).npc != null && run(s).npc.isAlive(), 20 * 6) >= 0, "the spy is in the grounds");
				int[] at = server.computeOnServer(s -> new int[]{run(s).npc.getBlockX(), run(s).npc.getBlockY(), run(s).npc.getBlockZ()});
				boolean lurk = server.computeOnServer(s -> run(s).npc.lurking && run(s).npc.getTarget() == null);
				ClientTests.check(lurk, "the spy lurks and sets on no one");
				server.runCommand("tp @p " + at[0] + " " + at[1] + " " + at[2]);
				ClientTests.check(server.waitFor(s -> !run(s).npc.lurking, 20 * 6) >= 0, "the spy is found by a disciple near them");
				double s0 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
				server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); Npc n = run(s).npc; n.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 1.0e6f); });
				ClientTests.check(server.waitFor(s -> run(s).caught && run(s).over, 20 * 4) >= 0, "the spy is taken");
				double s1 = server.computeOnServer(s -> ServerLogic.get(ClientTests.player(s)).merit);
				double bounty = server.computeOnServer(s -> SectEvents.merit(SectEvents.SPY_BOUTS, com.myriadthunder.core.Rules.derive(ServerLogic.get(ClientTests.player(s))).tau));
				say("spy taken: contribution %.0f to %.0f (bounty %.0f)", s0, s1, bounty);
				ClientTests.check(s1 - s0 >= bounty * mult - 0.5, "the sect pays for the spy");
			}

			// the visiting elder: cannot be hurt, and gives a word of guidance once
			server.runCommand("time set 7000");
			why = force(server, SectEvents.Kind.VISITOR);
			ClientTests.check(why.isEmpty(), "a visitor comes: " + why);
			ClientTests.check(server.waitFor(s -> run(s).npc != null && run(s).npc.isAlive(), 20 * 6) >= 0, "the visitor is in the grounds");
			String v = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				SectEventRun.Run r = run(s);
				Npc n = r.npc;
				n.hurtServer(s.overworld(), p.damageSources().playerAttack(p), 50f);
				Cultivator c = ServerLogic.get(p);
				c.lectureLeft = 0;
				SectEventRun.guidance(p, r, n.visitor);
				double first = c.lectureLeft;
				c.lectureLeft = 0;
				SectEventRun.guidance(p, r, n.visitor);
				return n.getHealth() + " " + n.getMaxHealth() + " " + first + " " + c.lectureLeft + " " + n.visitor + " " + n.skin();
			});
			say("visitor: health, max, boost, second boost, sect, skin: %s", v);
			String[] q = v.split(" ");
			ClientTests.check(q[0].equals(q[1]) && Double.parseDouble(q[2]) == Data.LECTURE_SEC && Double.parseDouble(q[3]) == 0, "the visitor cannot be hurt, and guides once");
			// 2.4.58: effortless flight: at Heavenly Being with no qi at all, the player may still fly (the client lands a
			// player standing on the ground, so "flying" itself is not asked; the coretest checks nothing is spent)
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.r = 5; c.qi = 0; });
			ctx.waitTicks(40);
			String fl = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
				return "";
			});
			ctx.waitTicks(60);
			String fly = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); Cultivator c = ServerLogic.get(p); return p.getAbilities().mayfly + " " + p.getAbilities().flying + " " + c.qi + " " + c.flightFreeTold; });
			say("effortless flight: may fly, flying, qi, told: %s", fly);
			ClientTests.check(fly.startsWith("true ") && fly.endsWith(" true"), "from Heavenly Being one may fly with no qi, and is told so");
			say("PASS");
		}
	}
}
