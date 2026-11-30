package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Resources;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Director;
import com.myriadthunder.world.DirectorCore;
import com.myriadthunder.world.QiField;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.SectRelations;
import com.myriadthunder.world.SectResources;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A sect's resources (2.4.15, feature 6; MT_TEST=resources). What every sect has to produce with; a day's output into
 * the ledger and the goods shelf selling from it; tending a ripe crop, feeding a beast; a raid that gets through
 * strikes the vein and the vein rooms' qi falls; the mend mission opens the vein rooms and makes the vein whole.
 */
final class ResourcesTour {
	private ResourcesTour() {}

	static void say(String f, Object... a) { System.out.println("[resources] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static String[] opts(ServerPlayer p) {
		SectLife.Talk t = ServerLogic.live(p).talk;
		if (t == null) return new String[0];
		String[] o = new String[t.opts.size()];
		for (int i = 0; i < o.length; i++) o[i] = Lang.plain(t.opts.get(i).label());
		return o;
	}

	static IntegerProperty age(BlockState st) {
		for (Property<?> pr : st.getProperties()) if (pr instanceof IntegerProperty ip && pr.getName().equals("age")) return ip;
		return null;
	}

	/** A ripe crop in one of the sect's farms or herb gardens, near the player: {x, y, z}, or null. */
	static int[] ripe(MinecraftServer s) {
		ServerLevel lv = s.overworld();
		for (WorldData.Zone z : home(s).zones) {
			if (!z.name.startsWith("farm_") && !z.name.equals("herbs")) continue;
			for (int x = z.x0; x <= z.x1; x++) for (int zz = z.z0; zz <= z.z1; zz++) for (int y = z.y0; y <= z.y1; y++) {
				BlockPos pos = new BlockPos(x, y, zz);
				if (!lv.hasChunk(x >> 4, zz >> 4)) continue;
				BlockState st = lv.getBlockState(pos);
				IntegerProperty a = age(st);
				if (a != null && st.getValue(a) == a.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(-1)) return new int[]{x, y, zz};
			}
		}
		return null;
	}

	static int[] farm(MinecraftServer s) {
		for (WorldData.Zone z : home(s).zones) if (z.name.startsWith("farm_") || z.name.equals("herbs")) return new int[]{z.cx(), z.y0 + 3, z.cz()};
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
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:slow_falling 3000 0 true", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.merit = 1e5; });

			// what every sect has to produce with (the REF sizes in Resources come from here)
			server.runOnServer(s -> {
				for (WorldData.Site h : WorldData.get(s).sites) {
					if (!h.kind.equals("sect") || h.sect == null || h.parent != null) continue;
					Resources.Means m = SectResources.means(h);
					double[] o = Resources.output(m, Resources.Season.SPRING, 1);
					say("means %s: field %.0f garden %.0f grade %d body %s farmers %d/%d herb keepers %d beast keepers %d -> a day %.2f %.2f %.2f %.2f %.2f",
						h.sect, m.field, m.garden, m.grade, h.body, m.farmers, m.farmerPosts, m.herbKeepers, m.beastKeepers, o[0], o[1], o[2], o[3], o[4]);
				}
			});

			// a day's output, and the shelf sells from the stores
			long day = server.computeOnServer(s -> Schedule.day(s.overworld().getOverworldClockTime()));
			double before = server.computeOnServer(s -> SectResources.ledger(home(s)).stock[Resources.HERBS]);
			server.runOnServer(s -> SectResources.daily(WorldData.get(s), day + 1));
			double after = server.computeOnServer(s -> SectResources.ledger(home(s)).stock[Resources.HERBS]);
			say("herbs in store: %.2f, after a day %.2f", before, after);
			ClientTests.check(after > before, "a day's herbs go into the stores");
			String shelf = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); SectLife.vault(p, home(s)); return String.join(" / ", opts(p)); });
			say("the vault: %s", shelf);
			ClientTests.check(shelf.contains("in store"), "the goods shelf sells from the stores");
			String screen = server.computeOnServer(s -> String.join(" / ", SectResources.lines("thunder").stream().map(Lang::plain).toList()));
			say("the Sect screen: %s", screen);
			ClientTests.check(screen.contains("Spirit herbs") || screen.contains("Tempering") || screen.contains("Spirit vein"), "the Sect screen lists the stores");

			// tend the fields: a ripe crop in a farm, right-clicked on the mission
			int[] f = server.computeOnServer(ResourcesTour::farm);
			ClientTests.check(f != null, "Thunder has a farm or herb garden");
			server.runCommand("tp @p " + f[0] + " " + f[1] + " " + f[2]);
			ctx.waitTicks(200);
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.mission = null; Rules.takeMission(c, "tend"); });
			int[] crop = server.computeOnServer(ResourcesTour::ripe);
			say("a ripe crop: %s", crop == null ? "none" : crop[0] + " " + crop[1] + " " + crop[2]);
			ClientTests.check(crop != null, "a ripe crop stands in the fields");
			String tended = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				BlockPos pos = new BlockPos(crop[0], crop[1], crop[2]);
				double h0 = SectResources.ledger(home(s)).stock[Resources.HERBS];
				InteractionResult r = SectResources.useBlock(p, s.overworld(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
				BlockState st = s.overworld().getBlockState(pos);
				return r + " age " + st.getValue(age(st)) + " progress " + ServerLogic.get(p).mission.have + " herbs +" + (SectResources.ledger(home(s)).stock[Resources.HERBS] - h0);
			});
			say("tended: %s", tended);
			ClientTests.check(tended.contains("age 0") && tended.contains("progress 1"), "a ripe crop is cut back and counts for the mission");

			// feed the beasts: one of the sect's own, wheat in hand
			int[] pen = server.computeOnServer(s -> {
				WorldData.Zone z = home(s).zone("pens");
				if (z != null) return new int[]{z.cx(), z.y0 + 3, z.cz()};
				for (Roster.Member m : home(s).roster) if ("beastkeeper".equals(m.role) && m.hasPost) return new int[]{m.px, m.py + 2, m.pz};
				return null;
			});
			ClientTests.check(pen != null, "Thunder has beast pens");
			server.runCommand("tp @p " + pen[0] + " " + pen[1] + " " + pen[2]);
			ctx.waitTicks(200);
			String fed = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.mission = null; Rules.takeMission(c, "feed");
				Entity beast = null;
				WorldData.Site h = home(s);
				int n = 0;
				for (Entity e : s.overworld().getAllEntities()) if (e.entityTags().contains(Sites.TAG) && !(e instanceof com.myriadthunder.creature.Npc) && h.covers(e.getBlockX(), e.getBlockZ())) { n++; if (beast == null || e.distanceTo(p) < beast.distanceTo(p)) beast = e; }
				say("the sect's beasts loaded: %d, the nearest %s", n, beast == null ? "-" : beast.getName().getString() + " at " + beast.blockPosition().toShortString() + ", keeper at " + pen[0] + " " + pen[2]);
				if (beast == null) return "no beast";
				p.teleportTo(beast.getX(), beast.getY(), beast.getZ());
				p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WHEAT, 4));
				InteractionResult r = SectResources.useEntity(p, s.overworld(), InteractionHand.MAIN_HAND, beast, null);
				return beast.getName().getString() + " " + r + " progress " + c.mission.have + " wheat left " + p.getMainHandItem().getCount();
			});
			say("fed: %s", fed);
			ClientTests.check(fed.contains("progress 1") && fed.contains("wheat left 3"), "a sect beast is fed and counts for the mission");

			// 2.4.16: only a siege reaches the vein. Frost has won twice in the field, so this war comes to Thunder's gate
			server.runOnServer(s -> SectRelations.declareSiege(s, "frost", "thunder", 3));
			String hex = Integer.toHexString(DirectorCore.pair("frost", "thunder").hashCode());
			int[] rooms = server.computeOnServer(s -> { WorldData.Zone z = home(s).zone("veinrooms"); return z == null ? null : new int[]{z.cx(), z.y0 + 1, z.cz()}; });
			ClientTests.check(rooms != null, "Thunder has vein rooms");
			server.runCommand("gamemode creative @p");
			server.runCommand("tp @p " + rooms[0] + " " + rooms[1] + " " + rooms[2]);
			ctx.waitTicks(120);
			double whole = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return QiField.sample(p, ServerLogic.get(p), null).field; });
			// a member comes home by the main gate (the test's view is short, so stand where the raiders will gather)
			int[] gate = server.computeOnServer(s -> Director.mainGate(home(s)));
			ClientTests.check(gate != null, "Thunder has a way out");
			server.runCommand("tp @p " + gate[0] + " " + (rooms[1] + 30) + " " + gate[1]);
			ctx.waitTicks(200);
			String siege = server.computeOnServer(Director::siegeNow);
			say("the siege at the gate: %s", siege);
			ClientTests.check(siege != null && siege.startsWith("siege-" + hex + "-"), "a member near the sect brings the siege to its gate");
			// the raiders of the test's siege go, so that its end does not strike the vein again
			server.runOnServer(s -> WorldData.get(s).wars.removeIf(m -> m.id.equals(siege)));
			server.runCommand("kill @e[tag=" + Director.WAR_TAG + "]");
			double border = server.computeOnServer(s -> { double h = SectResources.ledger(home(s)).health; SectResources.raidThrough(s, WorldData.get(s), "frost", "war-" + hex + "-0"); return SectResources.ledger(home(s)).health - h; });
			ClientTests.check(border == 0, "a raid on a camp no longer strikes the vein");
			server.runCommand("tp @p " + rooms[0] + " " + rooms[1] + " " + rooms[2]);
			ctx.waitTicks(100);
			double hurt = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				SectResources.raidThrough(s, d, "frost", "siege-" + hex + "-0");
				SectResources.raidThrough(s, d, "frost", "siege-" + hex + "-1");
				return SectResources.ledger(home(s)).health;
			});
			double weak = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return QiField.sample(p, ServerLogic.get(p), null).field; });
			say("vein after two raids %.2f; vein rooms field %.3f whole, %.3f struck", hurt, whole, weak);
			ClientTests.check(Math.abs(hurt - (1 - 2 * Resources.RAID_HIT)) < 1e-6 && weak < whole, "a raid strikes the vein and the vein rooms give less qi");
			double other = server.computeOnServer(s -> { WorldData d = WorldData.get(s); double h = SectResources.ledger(home(s)).health; SectResources.raidThrough(s, d, "frost", "siege-0-0"); SectResources.raidThrough(s, d, "thunder", "siege-" + hex + "-2"); return SectResources.ledger(home(s)).health - h; });
			ClientTests.check(other == 0, "a skirmish of another feud, or the besieged's own, does not strike the vein");
			ctx.waitTicks(120);
			String heart = server.computeOnServer(s -> {
				WorldData.Zone z = home(s).zone("veinrooms");
				for (int x = z.x0; x <= z.x1; x++) for (int zz = z.z0; zz <= z.z1; zz++) for (int y = z.y0 - 1; y <= z.y1; y++) {
					BlockState st = s.overworld().getBlockState(new BlockPos(x, y, zz));
					if (st.is(com.myriadthunder.V6Wares.VEIN_HEART)) return "health " + st.getValue(com.myriadthunder.block.VeinHeartBlock.HEALTH) + " at " + x + " " + y + " " + zz;
				}
				return "none";
			});
			say("the vein heart: %s", heart);
			ClientTests.check(heart.startsWith("health 2"), "the vein heart dims with the vein");

			// mend the vein: the board offers it, the mission opens the rooms to an outer disciple, and the vein is whole again
			String board = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); ServerLogic.get(p).mission = null; SectLife.missions(p); return String.join(" / ", opts(p)); });
			say("the board: %s", board);
			ClientTests.check(board.contains("Mend the spirit vein"), "the board offers to mend the vein (2.4.17: the fields and beasts are posted among the day's postings)");
			server.runCommand("gamemode survival @p");
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); Rules.takeMission(c, "mend"); c.mission.have = c.mission.need - 2; });
			server.runCommand("tp @p " + rooms[0] + " " + rooms[1] + " " + rooms[2]);
			ctx.waitTicks(100);
			String mended = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); Cultivator c = ServerLogic.get(p); WorldData.Zone z = home(s).zone("veinrooms"); return "inside " + z.inside(p.getBlockX(), p.getBlockY(), p.getBlockZ()) + " done " + Rules.missionDone(c) + " health " + SectResources.ledger(home(s)).health; });
			say("mending: %s", mended);
			ClientTests.check(mended.contains("inside true") && mended.contains("done true") && mended.contains("health " + (1 - 2 * Resources.RAID_HIT + Resources.MEND)), "the mend mission opens the vein rooms and mends the vein");

			// 2.4.16: a champion's blessing makes the vein give more qi; a smaller one does not replace it
			double plain = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return QiField.sample(p, ServerLogic.get(p), null).field; });
			server.runOnServer(s -> SectResources.bless(s, "thunder", Resources.GRAND_BLESS, Resources.GRAND_BLESS_DAYS, "A test"));
			server.runOnServer(s -> SectResources.bless(s, "thunder", Resources.TOWN_BLESS, Resources.TOWN_BLESS_DAYS, "A test"));
			double blessed = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return QiField.sample(p, ServerLogic.get(p), null).field; });
			String line = server.computeOnServer(s -> String.join(" / ", SectResources.lines("thunder").stream().map(Lang::plain).toList()));
			say("the vein rooms field %.3f, blessed %.3f; %s", plain, blessed, line);
			ClientTests.check(blessed > plain && line.contains("+20%"), "a grand champion's blessing raises the vein's qi, and the town's does not replace it");
			server.runCommand("gamemode creative @p");
			say("all resources checks passed");
		}
	}
}
