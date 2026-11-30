package com.myriadthunder.test;

import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.FamilyTrees;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.TitleText;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.BlueprintProf;
import com.myriadthunder.world.EstateHousehold;
import com.myriadthunder.world.People;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.TreePeople;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * (MT_TEST=estatepeople, MT_SEED, MT_ESTATE) 2.5.1.6, the estates design, section 8.5: a new world, the Murong estate drawn whole,
 * then the player stands in it for 20 seconds at noon and its household is counted. Asserts: the rota keeps at most 30 at home
 * (override O1, which replaced the design's 36, so the design's "30 to 40 bodies" reads "at most 30"); every body is of a member
 * at home today and every member at home whose post is near enough has a body (People's spawn rule), at least 20; no two bodies
 * within 0.6 blocks; none below its post less 2; none dead. The server thread's CPU a tick is logged standing outside and inside;
 * with MT_PROF set, inside must be under 2 ms more. 2.5.1.7 (WP-H): the world is one of the family trees (seatsV 4), every member
 * is the tree person of its seat, and every body shows its tree title (MT_ESTATE=xuan_b1 for an heir-less tree estate).
 */
final class EstatePeopleTour {
	private EstatePeopleTour() {}

	/** 2.5.1.7: the pid a member of an estate should hold: the person of that seat's tree household with its name and sex, or null. */
	static String treePid(WorldData.Site t, Roster.Member m) {
		for (FamilyTrees.Person p : FamilyTrees.household(t.estate.seat)) if (p.n().equals(m.name) && p.f() == m.female) return p.i();
		return null;
	}

	static void say(String f, Object... a) { System.out.println("[estatepeople] " + String.format(java.util.Locale.ROOT, f, a)); }

	/** People bring a body in when its place is this near the player, across (People.NEAR). */
	static final int NEAR = 56;

	/** The server thread's CPU time a tick over n ticks, in ms. */
	static double cpuPerTick(ClientGameTestContext ctx, TestServerContext server, int n) {
		long[] a = server.computeOnServer(s -> new long[]{BlueprintProf.cpu(), s.getTickCount()});
		ctx.waitTicks(n);
		long[] b = server.computeOnServer(s -> new long[]{BlueprintProf.cpu(), s.getTickCount()});
		return (b[0] - a[0]) / 1e6 / Math.max(1, b[1] - a[1]);
	}

	/** Hold the player still in the air at (x, y, z), in creative (People pass a spectator by). */
	static void hover(TestServerContext server, double x, double y, double z) {
		server.runCommand("gamemode creative @p");
		server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %.1f %.1f", x, y, z));
		ClientTests.onPlayer(server, p -> { p.getAbilities().flying = true; p.onUpdateAbilities(); p.setDeltaMovement(0, 0, 0); });
	}

	static void run(ClientGameTestContext ctx) {
		String seed = TownEdgeTour.env("MT_SEED", "myriad thunder"), want = "family_estate_" + TownEdgeTour.env("MT_ESTATE", "murong");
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
			String estates = server.computeOnServer(s -> {
				StringBuilder sb = new StringBuilder();
				for (WorldData.Site o : WorldData.get(s).sites) if (o.estate != null) sb.append(o.id.substring("family_estate_".length())).append(' ');
				return sb.toString();
			});
			say("estates of seed '%s': %s", seed, estates);
			int[] box = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				return t == null || t.estate == null ? null : new int[]{t.x0, t.z0, t.x1, t.z1, t.x, t.y, t.z, t.estate.gate, t.estate.side, t.roster.size(), t.planV, t.estate.tier};
			});
			ClientTests.check(box != null, "no estate " + want + " in this world (" + estates + ")");
			say("%s: box %d %d to %d %d, middle %d %d %d, gate %d, side %d, %d people, plan %d", want, box[0], box[1], box[2], box[3], box[4], box[5], box[6], box[7], box[8], box[9], box[10]);
			// draw the whole estate: every chunk of its box held loaded, then wait until it is planned, housed and built
			server.runCommand(String.format("tp @p %d %d %d", box[4], box[5] + 60, box[6]));
			int cx0 = box[0] >> 4, cx1 = box[2] >> 4, cz0 = box[1] >> 4, cz1 = box[3] >> 4;
			server.runOnServer(s -> { ServerLevel lv = s.overworld(); for (int cz = cz0; cz <= cz1; cz++) for (int cx = cx0; cx <= cx1; cx++) { lv.setChunkForced(cx, cz, true); lv.getChunk(cx, cz); } });
			int all = (cx1 - cx0 + 1) * (cz1 - cz0 + 1), built = 0;
			for (int round = 0, quiet = 0; round < 300 && quiet < 3; round++) {
				ctx.waitTicks(40);
				built = server.computeOnServer(s -> {
					WorldData.Site t = WorldData.get(s).site(want);
					if (!Sites.ready(t)) return -1;
					int n = 0;
					for (int cz = cz0; cz <= cz1; cz++) for (int cx = cx0; cx <= cx1; cx++) if (t.isBuilt(ChunkPos.pack(cx, cz))) n++;
					return n;
				});
				quiet = built == all && server.computeOnServer(s -> Sites.pending()) == 0 ? quiet + 1 : 0;
				if (round % 5 == 0) say("waiting for the estate: %s, %d of %d chunks built, %d draws pending", built < 0 ? "not yet planned" : "planned", Math.max(0, built), all, server.computeOnServer(s -> Sites.pending()));
			}
			ClientTests.check(built == all, "the estate was built (" + built + " of " + all + " chunks)");
			// standing outside: 200 blocks beyond the estate's back wall (its gate faces its town), so none of its people come
			int q = box[7];
			int[] back = {q == 1 ? 1 : q == 3 ? -1 : 0, q == 0 ? -1 : q == 2 ? 1 : 0};
			double ox = box[4] + back[0] * (box[8] / 2.0 + 200), oz = box[6] + back[1] * (box[8] / 2.0 + 200);
			hover(server, ox, box[5] + 40, oz);
			ctx.waitTicks(400);   // the land round the player made and settled before the count
			long gone = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Npc.class, new AABB(box[0] - 8, -64, box[1] - 8, box[2] + 8, 320, box[3] + 8), n -> n.site.equals(want)).size()).longValue();
			double outside = cpuPerTick(ctx, server, 200);
			say("outside at %.0f %.0f: %d of its bodies about, server thread %.3f ms of CPU a tick", ox, oz, gone, outside);
			// the household at home today, and where each is at noon: its post (People.tick: by day, at the post)
			List<int[]> spots = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				long day = s.overworld().getOverworldClockTime() / 24000L;
				List<int[]> l = new ArrayList<>();
				for (Roster.Member m : t.roster) if (!m.dead && EstateHousehold.present(t, m, day)) l.add(m.hasPost ? new int[]{m.px, m.py, m.pz, m.id} : new int[]{m.hx, m.hy, m.hz, m.id});
				return l;
			});
			int cap = EstateHousehold.cap(box[11]);
			say("%d of %d at home today (the rota's cap %d)", spots.size(), box[9], cap);
			ClientTests.check(spots.size() == Math.min(box[9], cap), spots.size() + " at home, not " + Math.min(box[9], cap));
			// stand where the most of them are near enough to come
			int[] best = spots.get(0);
			int bestN = -1;
			for (int[] c : spots) {
				int n = 0;
				for (int[] o : spots) if ((long) (o[0] - c[0]) * (o[0] - c[0]) + (long) (o[2] - c[2]) * (o[2] - c[2]) <= (long) (NEAR - 2) * (NEAR - 2)) n++;
				if (n > bestN) { bestN = n; best = c; }
			}
			double px = best[0] + 0.5, pz = best[2] + 0.5;
			hover(server, px, best[1] + 24, pz);
			ctx.waitTicks(400);   // 20 seconds
			double inside = cpuPerTick(ctx, server, 200);
			int near = 0;
			for (int[] o : spots) if ((o[0] - px) * (o[0] - px) + (o[2] - pz) * (o[2] - pz) <= NEAR * NEAR) near++;
			final double fx = px, fz = pz;
			String report = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				long day = s.overworld().getOverworldClockTime() / 24000L;
				List<Npc> bodies = s.overworld().getEntitiesOfClass(Npc.class, new AABB(t.x0 - 64, -64, t.z0 - 64, t.x1 + 64, 320, t.z1 + 64), n -> n.site.equals(want) && People.known(n));
				int absent = 0, dead = 0, close = 0, low = 0;
				StringBuilder sb = new StringBuilder();
				for (int i = 0; i < bodies.size(); i++) {
					Npc n = bodies.get(i);
					Roster.Member m = t.member(n.member);
					if (m == null || !EstateHousehold.present(t, m, day)) { absent++; sb.append("; ").append(n.getName().getString()).append(" is not at home today"); }
					if (!n.isAlive() || m != null && m.dead) { dead++; sb.append("; ").append(n.getName().getString()).append(" is dead"); }
					BlockPos ref = n.post != null ? n.post : n.home;
					if (ref != null && n.getY() < ref.getY() - 2) { low++; sb.append(String.format(java.util.Locale.ROOT, "; %s at y %.1f, its post at %d", n.getName().getString(), n.getY(), ref.getY())); }
					for (int j = 0; j < i; j++) if (n.distanceTo(bodies.get(j)) < 0.6) { close++; sb.append(String.format(java.util.Locale.ROOT, "; %s and %s %.2f apart", n.getName().getString(), bodies.get(j).getName().getString(), n.distanceTo(bodies.get(j)))); }
				}
				for (Roster.Member m : t.roster) if (m.dead) { dead++; sb.append("; ").append(m.name).append(" died"); }
				ServerPlayer p = ClientTests.player(s);
				return bodies.size() + " " + absent + " " + dead + " " + close + " " + low + " " + (int) Math.floor(Math.hypot(p.getX() - fx, p.getZ() - fz)) + " |" + sb;
			});
			String[] r = report.substring(0, report.indexOf(" |")).split(" ");
			int bodies = Integer.parseInt(r[0]), absent = Integer.parseInt(r[1]), dead = Integer.parseInt(r[2]), close = Integer.parseInt(r[3]), low = Integer.parseInt(r[4]), drift = Integer.parseInt(r[5]);
			say("inside at %.0f %.0f: %d bodies (%d at home within %d blocks); %d not at home today, %d dead, %d pairs within 0.6, %d below their post less 2; the player drifted %d%s",
				px, pz, bodies, near, NEAR, absent, dead, close, low, drift, report.substring(report.indexOf(" |") + 2));
			say("server thread %.3f ms of CPU a tick inside, %.3f outside: %+.3f ms", inside, outside, inside - outside);
			// 2.5.1.7 (WP-H): a new world is a world of the family trees (seatsV 4), so the estate holds its tree household, and
			// every body wears its tree title: the server's name tag, TreePeople's tag when it gives one, and the English of the
			// member's title slug (TitleText) wherever there is one
			String trees = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Site t = d.site(want);
				int pids = 0, shown = 0, titled = 0, wrong = 0;
				for (Roster.Member m : t.roster) if (m.pid != null && m.pid.equals(treePid(t, m))) pids++;
				StringBuilder sb = new StringBuilder();
				for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, new AABB(t.x0 - 64, -64, t.z0 - 64, t.x1 + 64, 320, t.z1 + 64), n -> n.site.equals(want) && People.known(n))) {
					Roster.Member m = t.member(n.member);
					if (m == null) continue;
					shown++;
					String tag = n.getName().getString(), server0 = People.title(t, m), tree = TreePeople.title(t, m);
					String en = m.title == null ? null : TitleText.en(m.title);
					if (en != null && !en.isEmpty()) titled++;
					boolean ok = m.pid != null && tag.equals(server0) && tag.contains(m.name) && (tree == null || tag.equals(tree)) && (en == null || en.isEmpty() || tag.contains(en));
					if (!ok) { wrong++; if (sb.length() < 400) sb.append("; ").append(tag).append(" (").append(m.pid).append(", ").append(m.title).append(", wants ").append(tree != null ? tree : server0).append(')'); }
				}
				return d.seatsV + " " + pids + " " + t.roster.size() + " " + shown + " " + titled + " " + wrong + " |" + sb;
			});
			String[] tr = trees.substring(0, trees.indexOf(" |")).split(" ");
			int seatsV = Integer.parseInt(tr[0]), pids = Integer.parseInt(tr[1]), size = Integer.parseInt(tr[2]), shown = Integer.parseInt(tr[3]), titled = Integer.parseInt(tr[4]), wrongTags = Integer.parseInt(tr[5]);
			say("trees: seatsV %d, %d of %d members are tree people of %s; %d bodies shown, %d with a title text, %d without their tree title%s", seatsV, pids, size, want, shown, titled, wrongTags, trees.substring(trees.indexOf(" |") + 2));
			TownEdgeTour.shot(ctx, server, "estatepeople-0-household", px, best[1] + 28, pz, 90 * box[7], 70, 40);
			ClientTests.check(seatsV == com.myriadthunder.world.HouseSeats.AGES, "a new world has seatsV " + seatsV + ", not " + com.myriadthunder.world.HouseSeats.AGES);   // 2.5.1.8: 5
			ClientTests.check(pids == size, pids + " of " + size + " members are the tree people of their seat");
			ClientTests.check(wrongTags == 0 && shown > 0, wrongTags + " bodies of " + shown + " without their tree title");
			ClientTests.check(bodies <= cap, bodies + " bodies, more than the rota's " + cap + " at home");
			ClientTests.check(bodies >= near && bodies >= 20, bodies + " bodies, not the " + near + " at home within reach (at least 20)");
			ClientTests.check(absent == 0, absent + " bodies of members not at home today");
			ClientTests.check(dead == 0, dead + " dead");
			ClientTests.check(close == 0, close + " pairs of bodies within 0.6 blocks");
			ClientTests.check(low == 0, low + " bodies below their post less 2");
			if (System.getenv("MT_PROF") != null) ClientTests.check(inside - outside < 2.0, String.format(java.util.Locale.ROOT, "the tick costs %.2f ms more inside the estate", inside - outside));
		}
	}
}
