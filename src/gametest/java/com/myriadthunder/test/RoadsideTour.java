package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Roadside;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Hermitage;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.34 (MT_TEST=roadside): hermitages and inheritance graves on a real seed. They are sited between NEAR and FAR of a
 * town or sect and clear of each other; one is built when you come near (its hermit's chest stands); a qi hermit teaches
 * the canon one rank above what you may read, a fragment a day, and a martial hermit the first body method; a grave gives
 * its inheritance once.
 */
final class RoadsideTour {
	private RoadsideTour() {}

	static void say(String f, Object... a) { System.out.println("[roadside] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
			ctx.waitTicks(100);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			int[] at = new int[4];
			String r1 = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				StringBuilder f = new StringBuilder();
				int qi = 0, mart = 0, graves = 0, far = 0;
				WorldData.Site first = null;
				for (WorldData.Site h : d.sites) {
					if (!h.kind.equals("hermitage") && !h.kind.equals("inheritance")) continue;
					if (h.kind.equals("inheritance")) graves++; else if (h.size == 10) mart++; else qi++;
					if (first == null && h.kind.equals("hermitage")) first = h;
					double near = Double.MAX_VALUE;
					for (WorldData.Site a : d.sites) if (a.parent == null && (a.kind.equals("sect") || a.kind.equals("town") || a.kind.equals("city") || a.kind.equals("capital")))
						near = Math.min(near, Math.hypot(a.x - h.x, a.z - h.z) - Math.max(a.x1 - a.x0, a.z1 - a.z0) / 2.0);
					if (near > Roadside.FAR + 40) far++;
					say("%s %s at %d %d %d, %.0f blocks from the nearest edge; %s", h.kind, h.id, h.x, h.y, h.z, near, h.name);
				}
				say("qi hermits %d, martial %d, graves %d, roadside flag %s", qi, mart, graves, d.roadside);
				if (qi + mart < 8 || mart < 3 || qi < 3) f.append("most of the twelve hermitages are sited, both kinds; ");
				if (graves < 2) f.append("inheritance graves are sited; ");
				if (far > 0) f.append("each stands within reach of a town or sect; ");
				if (first != null) { at[0] = first.x; at[1] = first.y; at[2] = first.z; at[3] = 1; }
				return f.toString();
			});
			if (!r1.isEmpty()) fails.add(r1);
			if (at[3] == 1) {
				server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %d %d %d 200 20", at[0] - 6, at[1] + 6, at[2] + 14));
				server.runCommand("time set noon");
				ctx.waitTicks(400);
				try { server.waitFor(s -> Sites.pending() == 0, 2400); } catch (AssertionError e) { say("still building"); }
				ctx.waitTicks(200);
				ctx.takeScreenshot("hermitage");
				boolean chest = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(at[0] + 3, at[1] + 1, at[2] - 5)).is(Blocks.CHEST));
				say("the hermit's chest stands: %s", chest);
				if (!chest) fails.add("a hermitage is built when you come near; ");
			}
			String r2 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setGameMode(GameType.SURVIVAL);
				WorldData d = WorldData.get(s);
				Cultivator c = ServerLogic.get(p);
				if (!c.created) Rules.create(c, Data.Path.DUAL, "Tester");
				c.r = 2; c.j = 0;
				StringBuilder f = new StringBuilder();
				WorldData.Site qh = null, mh = null, gr = null;
				for (WorldData.Site h : d.sites) {
					if (h.kind.equals("hermitage") && h.size != 10 && qh == null) qh = h;
					if (h.kind.equals("hermitage") && h.size == 10 && mh == null) mh = h;
					if (h.kind.equals("inheritance") && gr == null) gr = h;
				}
				if (qh != null) {
					int lo = qh.size % 20;
					c.sect = lo == 1 ? null : "thunder"; c.rank = lo - 1;
					c.hermit = qh.id;
					String want = Roadside.canonFor(Roadside.canons(qh.size < 20, lo), Roadside.opens(c.sect, c.rank));
					for (int i = 0; i < Methods.FRAGMENTS; i++) { c.hermitDay = -1; Hermitage.lesson(p, qh); }
					boolean twice = c.hermitDay >= 0;
					Hermitage.lesson(p, qh);   // the same day: nothing more
					say("qi hermit %s (lo %d): wants %s, learned %s, frags left %s", qh.id, lo, want, c.methods.known.containsKey(want), c.methods.frags);
					if (want == null || !c.methods.known.containsKey(want) || !twice) f.append("a qi hermit teaches the canon a rank above, a fragment a day; ");
				} else f.append("a qi hermit exists; ");
				if (mh != null) {
					c.sect = null; c.rank = 0;
					c.hermit = mh.id;
					for (int i = 0; i < Methods.FRAGMENTS; i++) { c.hermitDay = -1; Hermitage.lesson(p, mh); }
					say("martial hermit %s: iron body learned %s", mh.id, c.methods.known.containsKey("meth_iron_body"));
					if (!c.methods.known.containsKey("meth_iron_body")) f.append("a martial hermit teaches the first body method; ");
				}
				if (gr != null) {
					double ins = c.insight;
					int frags = 0; for (int v : c.methods.frags.values()) frags += v;
					int known = c.methods.known.size();
					Hermitage.inherit(p, gr);
					double ins2 = c.insight;
					int frags2 = 0; for (int v : c.methods.frags.values()) frags2 += v;
					int known2 = c.methods.known.size();
					Hermitage.inherit(p, gr);
					say("grave %s: insight %.0f to %.0f (then %.0f), fragments %d to %d, known %d to %d", gr.id, ins, ins2, c.insight, frags, frags2, known, known2);
					if (ins2 <= ins || (frags2 <= frags && known2 <= known)) f.append("a grave gives a fragment and insight; ");
					if (c.insight != ins2) f.append("a grave gives once; ");
				}
				c.hermit = null;
				return f.toString();
			});
			if (!r2.isEmpty()) fails.add(r2);
			if (!fails.isEmpty()) throw new AssertionError("[roadside] " + fails);
			say("PASS");
		}
	}
}
