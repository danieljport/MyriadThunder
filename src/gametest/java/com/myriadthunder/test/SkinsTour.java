package com.myriadthunder.test;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.client.creature.NpcExtras;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.FallenDisciples;
import com.myriadthunder.world.People;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 2.5.1.9 (MT_TEST=skins): the drawn sect skins and their 3D pieces.
 * - every skin name People.skin can give a sect member (19 sects: disciple, inner, core by sex with four variants and the fallen
 *   look; the four drawn leaders and elders) has its texture, and every drawn disciple and leader its pieces (NpcExtras), baked
 *   in a bound of time;
 * - the drawn figures go to the first leader, grand elder and elders of their sex in roster order, and nobody else;
 * - a gallery of Thunder, Eight Trigrams (yang men, yin women) and Frost on a stone floor high in the sky, from the front and
 *   from behind: screenshots skins-0-front, skins-1-back, skins-2-close.
 */
final class SkinsTour {
	private SkinsTour() {}

	static void say(String f, Object... a) { System.out.println("[skins] " + String.format(Locale.ROOT, f, a)); }

	static List<String> names() {
		List<String> out = new ArrayList<>();
		for (String sect : People.FAMILY_ROBES) {
			for (String rk : new String[]{"disciple", "inner", "core"}) for (String g : new String[]{"m", "f"}) {
				for (String v : new String[]{"", "_1", "_2", "_3", "_fallen"}) out.add(sect + "_" + rk + "_" + g + v);
			}
			for (String d : new String[]{"leader", "second", "elder_1", "elder_2"}) out.add(sect + "_" + d + "_drawn");
		}
		for (com.myriadthunder.core.FamilyTrees.Person p : com.myriadthunder.core.FamilyTrees.people()) if (p.a()) out.add("fam_" + p.i().replace(':', '_'));   // 2.5.1.16: the trees' people
		return out;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();

			// the textures and the pieces
			List<String> names = names();
			String res = ctx.computeOnClient(mc -> {
				int missing = 0, pieces = 0, noPieces = 0, empty = 0;
				StringBuilder miss = new StringBuilder();
				long t0 = System.nanoTime();
				for (String n : names) {
					if (mc.getResourceManager().getResource(MyriadThunder.id("textures/entity/npc/" + n + ".png")).isEmpty()) { missing++; if (miss.length() < 300) miss.append(n).append(' '); }
					NpcExtras.Entry e = NpcExtras.of(n);
					if (e != null) { pieces++; if (e.model() == null) empty++; if (mc.getResourceManager().getResource(e.texture()).isEmpty()) { missing++; miss.append(e.texture()).append(' '); } }
					else noPieces++;
				}
				long ns = System.nanoTime() - t0;
				return missing + " " + pieces + " " + noPieces + " " + ns + " " + empty + " |" + miss;
			});
			String[] r = res.substring(0, res.indexOf(" |")).split(" ");
			int missing = Integer.parseInt(r[0]), pieces = Integer.parseInt(r[1]), noPieces = Integer.parseInt(r[2]);
			double ms = Long.parseLong(r[3]) / 1e6; int empty = Integer.parseInt(r[4]);
			say("%d skin names: %d missing textures, %d with a pieces file (%d of them with no cubes, so nothing drawn), %d without, baked in %.1f ms (%.3f ms each)%s", names.size(), missing, pieces, empty, noPieces, ms, ms / names.size(), res.substring(res.indexOf(" |") + 2));
			ClientTests.check(missing == 0, missing + " skin textures or piece textures missing: " + res.substring(res.indexOf(" |") + 2));
			ClientTests.check(empty <= 30, empty + " pieces files with no cubes (at most 30)");
			ClientTests.check(noPieces >= 2 && noPieces <= 45, noPieces + " skins without pieces (2 drawn elders by design, and family people whose look has no piece)");
			ClientTests.check(ms / names.size() < 5.0, String.format(Locale.ROOT, "pieces baked in %.3f ms each (at most 5)", ms / names.size()));

			// who wears the drawn figures, and the fallen look
			String who = server.computeOnServer(s -> {
				WorldData.Site site = new WorldData.Site();
				site.kind = "sect"; site.sect = "thunder"; site.id = "skins_test"; site.seed = 7L;
				int[][] spec = {{Data.RANK_LEADER, 0}, {Data.RANK_GRAND, 0}, {Data.RANK_GRAND, 1}, {Data.RANK_ELDER, 0}, {Data.RANK_ELDER, 1}, {Data.RANK_ELDER, 0}, {Data.RANK_ELDER, 1}};
				for (int i = 0; i < spec.length; i++) { Roster.Member m = new Roster.Member(); m.id = i; m.rank = spec[i][0]; m.female = spec[i][1] == 1; m.name = "Test " + i; site.roster.add(m); }
				for (int i = 0; i < 400; i++) { Roster.Member m = new Roster.Member(); m.id = 100 + i; m.rank = Data.RANK_OUTER; m.female = i % 2 == 1; m.name = "Outer " + i; site.roster.add(m); }
				StringBuilder sb = new StringBuilder();
				int fallen = 0, fallenSkin = 0;
				for (Roster.Member m : site.roster) {
					String k = LooksTour.skin(site, m);
					if (m.id < 100) sb.append(k).append(' ');
					if (FallenDisciples.is(site, m)) { fallen++; if (k.endsWith("_fallen")) fallenSkin++; }
				}
				return sb.toString().trim() + "|" + fallen + "|" + fallenSkin;
			});
			String[] wr = who.split("\\|");
			say("a Thunder roster: %s; %s of 400 outer disciples fallen, %s in the fallen look", wr[0], wr[1], wr[2]);
			String[] k = wr[0].split(" ");
			ClientTests.check(k[0].equals("thunder_leader_drawn") && k[1].startsWith("thunder_elder_") && k[2].equals("thunder_second_drawn") && k[3].equals("thunder_elder_1_drawn")
				&& k[4].equals("thunder_elder_2_drawn") && !k[5].endsWith("_drawn") && !k[6].endsWith("_drawn"), "the drawn figures go to the first of their rank and sex: " + wr[0]);
			ClientTests.check(wr[1].equals(wr[2]) && Integer.parseInt(wr[1]) >= 8 && Integer.parseInt(wr[1]) <= 32, "fallen disciples wear the fallen look, about one in twenty: " + wr[1] + " " + wr[2]);

			// the gallery
			int X = 0, Y = 250, Z = 0;
			server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:smooth_stone", X - 12, Y - 1, Z - 8, X + 12, Y - 1, Z + 15));
			server.runCommand("time set noon");
			String[][] rows = {
				{"thunder_leader_drawn", "thunder_second_drawn", "thunder_elder_1_drawn", "thunder_elder_2_drawn", "thunder_core_m", "thunder_inner_f", "thunder_disciple_m_2", "thunder_disciple_f_fallen"},
				{"bagua_leader_drawn", "bagua_second_drawn", "bagua_core_m", "bagua_core_f", "bagua_inner_m_1", "bagua_inner_f_1", "bagua_disciple_m", "bagua_disciple_f_3"},
				{"frost_leader_drawn", "frost_second_drawn", "frost_elder_1_drawn", "frost_elder_2_drawn", "frost_core_f", "frost_inner_m", "frost_disciple_f_1", "frost_disciple_m_fallen"},
				// 2.5.1.16: people of the trees in their own drawn skins: House Xuan (the Emperor, his partner, the heir) and House Murong
				{"fam_xuan_9", "fam_xuan_10", "fam_xuan_11", "fam_murong_6", "fam_murong_7", "fam_murong_8", "fam_murong_64", "fam_murong_72"}};
			int n = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				int c = 0;
				for (int row = 0; row < rows.length; row++) for (int col = 0; col < rows[row].length; col++) {
					Npc b = Creatures.NPC.create(lv, EntitySpawnReason.COMMAND);
					if (b == null) continue;
					b.setNoAi(true); b.temp = true;
					b.setSkin(rows[row][col]);
					float yaw = row == 3 ? 0f : 180f;   // the family row faces the camera behind
						b.snapTo(X + 0.5 + (col - 3.5) * 1.3, Y, Z + 3.5 + row * 2.2, yaw, 0); b.setYBodyRot(yaw); b.setYHeadRot(yaw);
					if (lv.addFreshEntity(b)) c++;
				}
				return c;
			});
			ClientTests.check(n == 32, n + " of 32 gallery bodies");
			TownEdgeTour.shot(ctx, server, "skins-0-front", X + 0.5, Y + 2.6, Z - 4.5, 0, 14, 60);
			TownEdgeTour.shot(ctx, server, "skins-1-back", X + 0.5, Y + 2.6, Z + 16.5, 180, 14, 30);
			TownEdgeTour.shot(ctx, server, "skins-3-family", X + 0.5, Y + 2.0, Z + 15.0, 180, 10, 30);
			TownEdgeTour.shot(ctx, server, "skins-2-close", X - 2.4, Y + 1.7, Z + 0.6, 0, 8, 30);
			int drawnWithPieces = ctx.computeOnClient(mc -> {
				int c = 0;
				for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) if (e instanceof Npc q && NpcExtras.of(q.skin()) != null && NpcExtras.of(q.skin()).model() != null) c++;
				return c;
			});
			say("gallery: %d bodies, %d with 3D pieces on the client", n, drawnWithPieces);
			ClientTests.check(drawnWithPieces >= 27, drawnWithPieces + " gallery bodies with pieces (at least 27)");
			server.runCommand("gamemode creative @p");
			if (!fails.isEmpty()) throw new AssertionError("[skins] " + fails);
			say("done");
		}
	}
}
