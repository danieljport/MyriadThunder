package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.client.FamilyTree;
import com.myriadthunder.client.V6Client;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.FamilyMet;
import com.myriadthunder.core.FamilyTrees;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.EstateHousehold;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.TreePeople;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.1.7 (MT_TEST=familycodex, MT_SEED): the Codex family pages in a new world (design section 4.2, WP-K tests). The Murong
 * estate is drawn and its household brought in; the player talks to its head and two of its kin (SectLife.talk, as a right
 * click does). Asserts: each says their own talk line (a myriadthunder.person key, sent with the old role line as its
 * fallback, which the client never shows raw); c.met holds exactly those 3 bits; the page family.murong is MET and not yet
 * understood; the tree has 3 met people, "?" for their kin and the line of past heads (the head is met); a click on the head
 * picks them and shows their paragraph (when the client's language has it: the lang flow); FamilyTree's mean draw is under
 * 1 ms †. Screenshot familycodex-0-murong (and -1 with the head picked).
 */
final class FamilyCodexTour {
	private FamilyCodexTour() {}

	static void say(String f, Object... a) { System.out.println("[familycodex] " + String.format(java.util.Locale.ROOT, f, a)); }

	static void run(ClientGameTestContext ctx) {
		String seed = TownEdgeTour.env("MT_SEED", "myriad thunder"), want = "family_estate_murong";
		List<String> fails = new ArrayList<>();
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
			int[] box = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				return t == null || t.estate == null ? null : new int[]{t.x0, t.z0, t.x1, t.z1, t.x, t.y, t.z, WorldData.get(s).seatsV};
			});
			ClientTests.check(box != null, "no Murong estate in this world");
			ClientTests.check(box[7] == com.myriadthunder.world.HouseSeats.AGES, "a new world is seatsV " + com.myriadthunder.world.HouseSeats.AGES + ", not " + box[7]);   // 2.5.1.8: 5
			// draw the estate whole, as EstatePeopleTour does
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
				if (round % 5 == 0) say("waiting for the estate: %d of %d chunks built", Math.max(0, built), all);
			}
			ClientTests.check(built == all, "the estate was built (" + built + " of " + all + " chunks)");
			// stand over the head's post, where the officers are
			int[] at = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				Roster.Member h = Roster.leader(t.roster);
				return h.hasPost ? new int[]{h.px, h.py, h.pz} : new int[]{h.hx, h.hy, h.hz};
			});
			EstatePeopleTour.hover(server, at[0] + 0.5, at[1] + 20, at[2] + 0.5);
			ctx.waitTicks(400);
			// talk to the head and two kin with bodies
			String talked = server.computeOnServer(s -> {
				WorldData.Site t = WorldData.get(s).site(want);
				ServerPlayer p = ClientTests.player(s);
				long day = s.overworld().getOverworldClockTime() / 24000L;
				List<Roster.Member> who = new ArrayList<>();
				Roster.Member h = Roster.leader(t.roster);
				if (People.bodyOf(t, h) != null) who.add(h);
				for (Roster.Member m : t.roster) if (who.size() < 3 && "kin".equals(m.role) && !m.dead && EstateHousehold.present(t, m, day) && People.bodyOf(t, m) != null) who.add(m);
				StringBuilder sb = new StringBuilder();
				for (Roster.Member m : who) {
					Npc n = People.bodyOf(t, m);
					p.teleportTo(n.getX() + 1.5, n.getY(), n.getZ());
					SectLife.talk(p, n);
					SectLife.Talk tk = ServerLogic.live(p).talk;
					String first = tk == null || tk.lines.isEmpty() ? "" : tk.lines.get(0);
					String key = Lang.encoded(first) ? Lang.parts(first)[0] : first;
					sb.append(m.pid).append('\t').append(key).append('\t').append(first.replace('\t', ' ').replace('\n', ' ')).append('\n');
				}
				return sb.toString();
			});
			List<String[]> spoke = new ArrayList<>();
			for (String l : talked.split("\n")) if (!l.isBlank()) spoke.add(l.split("\t", 3));
			say("talked to %d: %s", spoke.size(), talked.replace("\n", "; ").replace("\u0001", "^").replace("\u0002", "|"));
			ClientTests.check(spoke.size() == 3, "the head and two kin have bodies to talk to (" + spoke.size() + ")");
			for (String[] r : spoke) {
				if (!TreePeople.lineKey(r[0]).equals(r[1])) fails.add(r[0] + " opened with " + r[1] + ", not their own line " + TreePeople.lineKey(r[0]));
				String shown = ctx.computeOnClient(mc -> V6Client.of(r[2]));
				boolean langHas = ctx.computeOnClient(mc -> Language.getInstance().has(r[1]));
				say("  %s on the client: %s (the language %s the key)", r[0], shown, langHas ? "has" : "lacks");
				if (shown == null || shown.startsWith(Lang.NS)) fails.add(r[0] + "'s line shows raw on the client: " + shown);
			}
			ctx.waitTicks(30);   // a view or two for the client
			String state = server.computeOnServer(s -> {
				Cultivator c = ServerLogic.get(ClientTests.player(s));
				return FamilyMet.count(c, "murong") + " " + Codex.state(c, "family.murong") + " " + (c.met == null ? 0 : c.met.size());
			});
			String[] st = state.split(" ");
			say("server: %s Murong people met, page state %s, %s houses in met", st[0], st[1], st[2]);
			if (!"3".equals(st[0])) fails.add("c.met has " + st[0] + " Murong bits, not 3");
			if (!String.valueOf(Codex.MET).equals(st[1])) fails.add("family.murong is at state " + st[1] + ", not MET");
			if (!"1".equals(st[2])) fails.add("c.met holds " + st[2] + " houses, not 1");
			// the page
			ctx.setScreen(() -> CultivationScreen.codex("family.murong"));
			ctx.waitTicks(30);
			int[] census = ctx.computeOnClient(mc -> FamilyTree.census("murong"));
			say("the tree: %d met, %d past heads, %d unmet kin (\"?\")", census[0], census[1], census[2]);
			if (census[0] != 3) fails.add("the tree shows " + census[0] + " met people, not 3");
			if (census[2] < 1) fails.add("the tree shows no \"?\" for the kin of those met");
			if (census[1] < 1) fails.add("the head is met but no past head is shown");
			// the tree stands under the house's paragraph: the wheel brings it into view, as a player would scroll
			String head0 = spoke.isEmpty() ? "" : spoke.get(0)[0];
			int notches = 0;
			for (; notches < 40 && !ctx.computeOnClient(mc -> FamilyTree.drawn(head0)); notches++) {
				ctx.runOnClient(mc -> { if (mc.gui.screen() != null) mc.gui.screen().mouseScrolled(200, 120, 0, -1); });
				ctx.waitTicks(2);
			}
			for (int k = 0; k < 3; k++) { ctx.runOnClient(mc -> { if (mc.gui.screen() != null) mc.gui.screen().mouseScrolled(200, 120, 0, -1); }); ctx.waitTicks(2); }
			say("the tree came into view after %d wheel notches", notches);
			ctx.runOnClient(mc -> { FamilyTree.drawNanos = 0; FamilyTree.draws = 0; });
			ctx.waitTicks(60);
			long[] timing = ctx.computeOnClient(mc -> new long[]{FamilyTree.drawNanos, FamilyTree.draws});
			double ms = timing[1] == 0 ? -1 : timing[0] / 1e6 / timing[1];
			say("FamilyTree: %d draws, %.4f ms each", timing[1], ms);
			if (timing[1] == 0) fails.add("the tree was never drawn");
			else if (ms >= 1.0) fails.add(String.format(java.util.Locale.ROOT, "a tree draw takes %.3f ms (under 1 ms wanted)", ms));
			ctx.takeScreenshot("familycodex-0-murong");
			String head = spoke.isEmpty() ? null : spoke.get(0)[0];
			boolean clicked = head != null && ctx.computeOnClient(mc -> FamilyTree.click(head));
			ctx.waitTicks(5);
			String picked = ctx.computeOnClient(mc -> FamilyTree.picked());
			String text = ctx.computeOnClient(mc -> FamilyTree.shownText);
			boolean langDesc = head != null && ctx.computeOnClient(mc -> Language.getInstance().has(TreePeople.descKey(head)));
			say("a click on %s: clicked %s, picked %s, paragraph %s", head, clicked, picked, text == null ? "(none)" : text.length() > 80 ? text.substring(0, 80) + "..." : text);
			if (!clicked || head == null || !head.equals(picked)) fails.add("a click on the head's node picks them (" + picked + ")");
			if (langDesc && (text == null || text.isEmpty())) fails.add("the picked head's paragraph is not shown");
			if (!langDesc) say("the client's language has no person text (the lang flow was not run in this tree): the paragraph is checked by key only");
			ctx.takeScreenshot("familycodex-1-picked");
			ctx.setScreen(() -> null);
			say("people of the trees: %d", FamilyTrees.people().size());
		}
		say("%d failures%s", fails.size(), fails.isEmpty() ? "" : ": " + String.join("; ", fails));
		ClientTests.check(fails.isEmpty(), "familycodex: " + String.join("; ", fails));
	}
}
