package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.CharterText;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.CharterCourts;
import com.myriadthunder.world.PalaceWing;
import com.myriadthunder.world.People;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.TownWards;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * (MT_TEST=charter, MT_SEED) 2.5.1.7, design 4.2 WP-C: a new world's capital at plan generation 21. Its court band (the six
 * Charter Courts on the Avenue of Seats) and House Xuan's wing are drawn whole; then:
 * - six envoys and twelve court guards stand at their posts, each in its Pillar's robes (CharterCourts.skin) under its title;
 * - the Thunder envoy, spoken to by a Thunder disciple, gives the rest line (CharterText.REST, by key), and by an unsected player
 *   the unsected greeting and no rest line;
 * - the Thunder court's bed: a Sword disciple is refused and the respawn point does not move; a Thunder disciple's is set there;
 *   the court's chest likewise (refused, no menu; opened);
 * - the wing: at most PalaceWing.HOME + 4 bodies and at least 10 within reach, all of members at home today by the rota;
 * - a realm 4 player stands in the palace's court without the "forbidden ground" bar (the realm 7 Emperor is not counted, D-X3);
 * - the server thread's CPU a tick inside the court band less outside, under 2 ms with MT_PROF set;
 * - screenshots charter-0-avenue, charter-1-court, charter-2-wing.
 */
final class CharterTour {
	private CharterTour() {}

	static void say(String f, Object... a) { System.out.println("[charter] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site capital(WorldData d) {
		for (WorldData.Site s : d.sites) if ("capital".equals(s.kind)) return s;
		return null;
	}

	/** Force every chunk of these boxes {x0, z0, x1, z1} and wait until the capital has built them all. */
	static void build(ClientGameTestContext ctx, TestServerContext server, String what, List<int[]> boxes) {
		List<long[]> chunks = new ArrayList<>();
		for (int[] b : boxes) for (int cz = b[1] >> 4; cz <= b[3] >> 4; cz++) for (int cx = b[0] >> 4; cx <= b[2] >> 4; cx++) chunks.add(new long[]{cx, cz});
		server.runOnServer(s -> { ServerLevel lv = s.overworld(); for (long[] c : chunks) { lv.setChunkForced((int) c[0], (int) c[1], true); lv.getChunk((int) c[0], (int) c[1]); } });
		int all = chunks.size(), built = 0;
		for (int round = 0, quiet = 0; round < 400 && quiet < 3; round++) {
			ctx.waitTicks(40);
			built = server.computeOnServer(s -> {
				WorldData.Site cap = capital(WorldData.get(s));
				if (cap == null || !Sites.ready(cap)) return -1;
				int n = 0;
				for (long[] c : chunks) if (cap.isBuilt(ChunkPos.pack((int) c[0], (int) c[1]))) n++;
				return n;
			});
			quiet = built == all && server.computeOnServer(s -> Sites.pending()) == 0 ? quiet + 1 : 0;
			if (round % 5 == 0) say("waiting for %s: %s, %d of %d chunks built, %d draws pending", what, built < 0 ? "the capital not yet planned" : "planned", Math.max(0, built), all, server.computeOnServer(s -> Sites.pending()));
		}
		ClientTests.check(built == all, what + " was built (" + built + " of " + all + " chunks)");
	}

	/** Hold the player still in the air at (x, y, z), in creative (People pass a spectator by). */
	static void hover(TestServerContext server, double x, double y, double z) { EstatePeopleTour.hover(server, x, y, z); }

	static void setSect(TestServerContext server, String sect) { ClientTests.onPlayer(server, p -> ServerLogic.get(p).sect = sect); }

	/** Use a block with an empty hand, as a click does (Fabric's UseBlockCallback, then the block's own use). */
	static String use(ServerPlayer p, BlockPos pos) {
		ServerLevel lv = (ServerLevel) p.level();
		var r = p.gameMode.useItemOn(p, lv, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		return String.valueOf(r);
	}

	static void run(ClientGameTestContext ctx) {
		String seed = TownEdgeTour.env("MT_SEED", "myriad thunder");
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
			// the capital, its courts and the wing as sited
			int[] cap = server.computeOnServer(s -> { WorldData.Site c = capital(WorldData.get(s)); return c == null ? null : new int[]{c.x, c.y, c.z, c.planV}; });
			ClientTests.check(cap != null, "the world has a capital");
			say("the capital at %d %d %d, plan %d", cap[0], cap[1], cap[2], cap[3]);
			ClientTests.check(cap[3] == TownWards.CHARTER, "the capital of a new world is at plan " + cap[3] + ", not " + TownWards.CHARTER);
			// the court band and the wing (the plan's own coordinates from the heart), and a lane of the palace's court to stand in
			List<int[]> band = List.of(new int[]{cap[0] - 175, cap[2] - 365, cap[0] + 175, cap[2] - 312});
			List<int[]> wingBox = List.of(new int[]{cap[0] + 80, cap[2] - 965, cap[0] + 175, cap[2] - 800});
			List<int[]> court = List.of(new int[]{cap[0] + 40, cap[2] - 735, cap[0] + 80, cap[2] - 700});
			build(ctx, server, "the court band", band);
			// the courts' sites and people
			String sites = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				StringBuilder sb = new StringBuilder();
				int n = 0;
				for (String sect : TownWards.PILLARS) {
					WorldData.Site f = d.site(CharterCourts.id(sect));
					if (f == null) { sb.append(" no ").append(sect); continue; }
					n++;
					sb.append(String.format(java.util.Locale.ROOT, " %s \"%s\" %d..%d,%d..%d people %d;", f.id, f.name, f.x0, f.x1, f.z0, f.z1, f.roster.size()));
				}
				WorldData.Site wg = d.site(PalaceWing.ID);
				sb.append(wg == null ? " no wing" : String.format(java.util.Locale.ROOT, " %s \"%s\" %d people", wg.id, wg.name, wg.roster.size()));
				return n + " |" + sb;
			});
			say("courts:%s", sites.substring(sites.indexOf('|') + 1));
			ClientTests.check(sites.startsWith("6 ") && !sites.contains("no wing"), "the capital has six courts and the wing:" + sites);
			// outside: far off, so no body of the band is about
			hover(server, cap[0] + 1200, cap[1] + 60, cap[2] + 900);
			ctx.waitTicks(300);
			double outside = EstatePeopleTour.cpuPerTick(ctx, server, 200);
			// over the avenue, between the inner courts (People spawns within NEAR = 56, so this holds the two inner courts' people)
			hover(server, cap[0] + 0.5, cap[1] + 30, cap[2] - 330.5);
			ctx.waitTicks(400);
			double inside = EstatePeopleTour.cpuPerTick(ctx, server, 200);
			say("server thread %.3f ms of CPU a tick over the band, %.3f outside: %+.3f ms", inside, outside, inside - outside);
			// the band court by court: the courts stand 54 blocks apart, so each is visited in turn and its own three counted
			int envoys = 0, guards = 0, far = 0, wrong = 0;
			for (String sect : TownWards.PILLARS) {
				int[] box = server.computeOnServer(s -> { WorldData.Site f = WorldData.get(s).site(CharterCourts.id(sect)); return new int[] {f.x0, f.z0, f.x1, f.z1}; });
				hover(server, (box[0] + box[2]) / 2.0 + 0.5, cap[1] + 20, (box[1] + box[3]) / 2.0 + 0.5);
				String people = "";
				for (int t = 0; t < 15; t++) {
					ctx.waitTicks(40);
					people = server.computeOnServer(s -> {
						WorldData.Site f = WorldData.get(s).site(CharterCourts.id(sect));
						int bodies = 0, ev = 0, gd = 0, fr = 0, wr = 0;
						StringBuilder sb = new StringBuilder();
						for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, new AABB(f.x0 - 16, -64, f.z0 - 16, f.x1 + 16, 320, f.z1 + 16), n -> n.site.equals(f.id) && People.known(n))) {
							Roster.Member m = f.member(n.member);
							if (m == null) continue;
							bodies++;
							if (m.role.startsWith("envoy_")) ev++; else if (m.role.startsWith("charter_guard_")) gd++;
							double dist = Math.sqrt(n.distanceToSqr(m.hx + 0.5, m.hy, m.hz + 0.5));
							if (dist > 3) { fr++; sb.append(String.format(java.util.Locale.ROOT, "; %s %.1f from the post", n.getName().getString(), dist)); }
							String tag = n.getName().getString(), title = People.title(f, m), skin = CharterCourts.skin(f, m);
							if (!tag.equals(title) || !Objects.equals(n.skin(), skin) || !skin.startsWith(sect + "_")) { wr++; sb.append("; ").append(tag).append(" in ").append(n.skin()).append(" (wants ").append(title).append(", ").append(skin).append(')'); }
						}
						return bodies + " " + ev + " " + gd + " " + fr + " " + wr + " |" + sb;
					});
					if (people.startsWith("3 ")) break;
				}
				String[] pr = people.substring(0, people.indexOf(" |")).split(" ");
				int ev = Integer.parseInt(pr[1]), gd = Integer.parseInt(pr[2]), fr = Integer.parseInt(pr[3]), wr = Integer.parseInt(pr[4]);
				envoys += ev; guards += gd; far += fr; wrong += wr;
				say("court %s: %s bodies, %d envoy, %d guards, %d away from their posts, %d in the wrong robes or titles%s", sect, pr[0], ev, gd, fr, wr, people.substring(people.indexOf(" |") + 2));
			}
			say("the band: %d envoys, %d guards, %d away from their posts, %d in the wrong robes or titles", envoys, guards, far, wrong);
			ClientTests.check(envoys == 6 && guards == 12, envoys + " envoys and " + guards + " guards, not 6 and 12");
			ClientTests.check(far == 0, far + " of the courts' people away from their posts");
			ClientTests.check(wrong == 0, wrong + " of the courts' people in the wrong robes or titles");
			if (System.getenv("MT_PROF") != null) ClientTests.check(inside - outside < 2.0, String.format(java.util.Locale.ROOT, "the tick costs %.2f ms more over the court band", inside - outside));
			TownEdgeTour.shot(ctx, server, "charter-0-avenue", cap[0] + 0.5, cap[1] + 14, cap[2] - 300.5, 180, 25, 60);
			// talk: the Thunder envoy to a Thunder disciple (the rest line), then to an unsected player (no rest line)
			hover(server, cap[0] + 35.5, cap[1] + 6, cap[2] - 340.5);
			ctx.waitTicks(200);   // the last court visited is the far west one, so the Thunder court's people are made again
			String rest = Lang.k(CharterText.REST), greetOwn = Lang.k(CharterText.greet("thunder", "own")), greetNone = Lang.k(CharterText.greet("thunder", "unsected"));
			String[] talk = new String[2];
			for (int k = 0; k < 2; k++) {
				String sect = k == 0 ? "thunder" : null;
				setSect(server, sect);
				talk[k] = server.computeOnServer(s -> {
					WorldData.Site f = WorldData.get(s).site(CharterCourts.id("thunder"));
					ServerPlayer p = ClientTests.player(s);
					Npc envoy = null;
					for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, new AABB(f.x0 - 16, -64, f.z0 - 16, f.x1 + 16, 320, f.z1 + 16), n -> n.site.equals(f.id) && People.known(n)))
						if (f.member(n.member) != null && f.member(n.member).role.startsWith("envoy_")) envoy = n;
					if (envoy == null) return "no envoy";
					ServerLogic.live(p).talk = null;
					SectLife.talk(p, envoy);
					SectLife.Talk t = ServerLogic.live(p).talk;
					return t == null ? "no talk" : String.join("\n", t.lines);
				});
				say("the Thunder envoy to %s: %s", sect == null ? "an unsected player" : "a Thunder disciple", Lang.plain(talk[k].split("\n")[0]));
			}
			ClientTests.check(talk[0].contains(greetOwn) && talk[0].contains(rest), "the Thunder envoy gives a Thunder disciple no rest line: " + talk[0]);
			ClientTests.check(talk[1].contains(greetNone) && !talk[1].contains(rest), "the Thunder envoy gives an unsected player the rest line, or the wrong greeting: " + talk[1]);
			// the bed and the chest of the Thunder court, at night (so a bed is a bed), in survival
			int[] bc = server.computeOnServer(s -> {
				WorldData.Site f = WorldData.get(s).site(CharterCourts.id("thunder"));
				WorldData.Zone zn = f.zones.get(0);
				int[] out = {0, 0, 0, 0, 0, 0, 0};
				for (int x = f.x0; x <= f.x1; x++) for (int z = f.z0; z <= f.z1; z++) for (int y = zn.y0; y <= zn.y0 + 6; y++) {
					BlockState st = s.overworld().getBlockState(new BlockPos(x, y, z));
					if (out[6] == 0 && st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD) { out[0] = x; out[1] = y; out[2] = z; out[6] = 1; }
					if (out[5] == 0 && st.is(Blocks.CHEST)) { out[3] = x; out[4] = y; out[5] = z; }
				}
				return out[6] == 1 && out[5] != 0 ? out : null;
			});
			ClientTests.check(bc != null, "the Thunder court has no bed or no chest in the world");
			BlockPos bed = new BlockPos(bc[0], bc[1], bc[2]), chest = new BlockPos(bc[3], bc[4], bc[5]);
			server.runCommand("time set midnight");
			server.runCommand("gamemode survival @p");
			server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %d %.1f", bc[0] + 0.5, bc[1], bc[2] + 2.5));
			ctx.waitTicks(10);
			String[] bedRes = new String[4];
			for (int k = 0; k < 2; k++) {
				String sect = k == 0 ? "sword" : "thunder";
				setSect(server, sect);
				bedRes[k] = server.computeOnServer(s -> {
					ServerPlayer p = ClientTests.player(s);
					p.teleportTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 2.5);
					var before = p.getRespawnConfig();
					String r = use(p, bed);
					var after = p.getRespawnConfig();
					boolean moved = !Objects.equals(before, after);
					boolean there = after != null && after.toString().contains(String.valueOf(bed.getX())) && after.toString().contains(String.valueOf(bed.getZ()));
					boolean slept = p.isSleeping();
					if (slept) p.stopSleepInBed(true, true);
					return (moved ? "moved" : "kept") + " " + (there ? "there" : "elsewhere") + " " + (slept ? "slept" : "awake") + " " + r + " " + after;
				});
				bedRes[k + 2] = server.computeOnServer(s -> {
					ServerPlayer p = ClientTests.player(s);
					p.teleportTo(chest.getX() + 0.5, chest.getY(), chest.getZ() + 1.5);
					String r = use(p, chest);
					boolean open = p.containerMenu != p.inventoryMenu;
					if (open) p.closeContainer();
					return (open ? "opened" : "shut") + " " + r;
				});
				say("as a %s disciple: the bed %s; the chest %s", sect, bedRes[k], bedRes[k + 2]);
			}
			ClientTests.check(bedRes[0].startsWith("kept ") && !bedRes[0].contains(" slept "), "a Sword disciple's respawn moved to the Thunder court's bed, or they slept: " + bedRes[0]);
			ClientTests.check(bedRes[1].startsWith("moved there"), "a Thunder disciple's respawn was not set at the Thunder court's bed: " + bedRes[1]);
			ClientTests.check(bedRes[2].startsWith("shut"), "a Sword disciple opened the Thunder court's chest: " + bedRes[2]);
			ClientTests.check(bedRes[3].startsWith("opened"), "a Thunder disciple could not open the Thunder court's chest: " + bedRes[3]);
			server.runCommand("time set noon");
			TownEdgeTour.shot(ctx, server, "charter-1-court", cap[0] + 35.5, cap[1] + 16, cap[2] - 310.5, 180, 28, 60);
			// the wing
			build(ctx, server, "the wing", wingBox);
			hover(server, cap[0] + 104.5, cap[1] + 24, cap[2] - 883.5);
			ctx.waitTicks(400);
			String wing = server.computeOnServer(s -> {
				WorldData.Site f = WorldData.get(s).site(PalaceWing.ID);
				long day = s.overworld().getOverworldClockTime() / 24000L;
				int bodies = 0, away = 0, home = 0;
				for (Roster.Member m : f.roster) if (!m.dead && PalaceWing.present(f, m, day)) home++;
				for (Npc n : s.overworld().getEntitiesOfClass(Npc.class, new AABB(f.x0 - 64, -64, f.z0 - 64, f.x1 + 64, 320, f.z1 + 64), n -> n.site.equals(f.id) && People.known(n))) {
					bodies++;
					Roster.Member m = f.member(n.member);
					if (m == null || !PalaceWing.present(f, m, day)) away++;
				}
				return bodies + " " + away + " " + home + " " + f.roster.size();
			});
			String[] wr = wing.split(" ");
			int wb = Integer.parseInt(wr[0]), wAway = Integer.parseInt(wr[1]);
			say("the wing: %d bodies, %d of members not at home today; %s of %s at home by the rota", wb, wAway, wr[2], wr[3]);
			ClientTests.check(wb <= PalaceWing.HOME + 4 && wb >= 10, wb + " bodies in the wing (at most " + (PalaceWing.HOME + 4) + ", at least 10)");
			ClientTests.check(wAway == 0, wAway + " of the wing's bodies are of members not at home today");
			TownEdgeTour.shot(ctx, server, "charter-2-wing", cap[0] + 116.5, cap[1] + 52, cap[2] - 846.5, 180, 38, 200);
			// a realm 4 player in the palace's court: the threshold counts the guards, not the realm 7 Emperor
			build(ctx, server, "the palace's court", court);
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.r = 4; c.j = Data.REALMS[4].n() - 1; c.sect = null; ServerLogic.live(p).palace = 0; });
			String walk = server.computeOnServer(s -> {
				WorldData.Site c = capital(WorldData.get(s));
				double withPid = 0, without = 0;
				Roster.Member emperor = null;
				for (Roster.Member m : c.roster) {
					if (m.dead) continue;
					withPid = Math.max(withPid, m.tau());
					if (m.pid == null) without = Math.max(without, m.tau());
					if ("emperor".equals(m.role)) emperor = m;
				}
				WorldData.Zone pz = c.zone("palace");
				double tau = Rules.derive(ServerLogic.get(ClientTests.player(s))).tau;
				return String.format(java.util.Locale.ROOT, "%.3f %.3f %.3f %d %s %s", tau, without, withPid, pz.y0 + 4, emperor == null ? "none" : emperor.pid, emperor == null ? "" : emperor.name);
			});
			String[] wk = walk.split(" ");
			double tau = Double.parseDouble(wk[0]), guardsTop = Double.parseDouble(wk[1]), all = Double.parseDouble(wk[2]);
			int py = Integer.parseInt(wk[3]);
			say("palace: the player's tau %.3f; the strongest guard %.3f, with the Emperor (%s) %.3f", tau, guardsTop, wk[4], all);
			ClientTests.check("xuan:9".equals(wk[4]), "the Emperor of a new world is not xuan:9 (" + wk[4] + ")");
			server.runCommand("gamemode survival @p");
			server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.1f %d %.1f", cap[0] + 60.5, py, cap[2] - 719.5));
			ctx.waitTicks(80);
			int[] bar = ClientTests.fromPlayer(server, p -> new int[]{ServerLogic.live(p).palace, (int) p.getX(), (int) p.getZ()});
			say("after 4 s in the palace's court at %d %d: the trespass count %d", bar[1], bar[2], bar[0]);
			ClientTests.check(tau >= guardsTop + 1 ? bar[0] == 0 : true, "a realm 4 player in the palace's court was told it is forbidden ground (" + bar[0] + ")");
			ClientTests.check(tau >= guardsTop + 1, String.format(java.util.Locale.ROOT, "a realm 4 player (tau %.2f) is under the palace's threshold %.2f", tau, guardsTop + 1));
			ClientTests.check(tau < all + 1, String.format(java.util.Locale.ROOT, "the Emperor counted would not have closed the palace (tau %.2f, with him %.2f): the check proves nothing", tau, all + 1));
		}
	}
}
