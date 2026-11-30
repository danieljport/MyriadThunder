package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.Residence;
import com.myriadthunder.world.SectTrade;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Residence tokens and the crystal market (2.4.10; MT_TEST=residence). Daniel's rule: different tokens can never
 * assign the same bed. A claim held by someone else is never handed out again, a token names one claim and a new
 * token strikes the old, a promotion is exchanged for a bed of the new rank and frees the old, leaving the sect
 * frees the bed, a save with one bed claimed twice keeps only the older claim, and the player wakes at their bed.
 */
final class ResidenceTour {
	private ResidenceTour() {}

	static void say(String f, Object... a) { System.out.println("[residence] " + String.format(java.util.Locale.ROOT, f, a)); }

	static int tokens(ServerPlayer p) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Residence.tokenOf(p.getInventory().getItem(i)) != null) n += p.getInventory().getItem(i).getCount();
		return n;
	}

	/** The robes the player holds, as "sect_rank" strings. */
	static java.util.List<String> robes(ServerPlayer p) {
		java.util.List<String> out = new java.util.ArrayList<>();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (com.myriadthunder.ModContent.isRobe(st)) out.add(com.myriadthunder.ModContent.robeSect(st) + "_" + com.myriadthunder.ModContent.robeRank(st));
		}
		return out;
	}

	static ItemStack token(ServerPlayer p) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Residence.tokenOf(p.getInventory().getItem(i)) != null) return p.getInventory().getItem(i);
		return ItemStack.EMPTY;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode survival @p"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			int[] at = server.computeOnServer(s -> { WorldData.Site t = Sites.homeOf(WorldData.get(s), "thunder"); return new int[]{t.x, t.y, t.z}; });
			server.runCommand("tp @p " + at[0] + " " + (at[1] + 30) + " " + at[2]);
			server.runCommand("effect give @p minecraft:slow_falling 600 0 true");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.sect = "thunder"; c.rank = Data.RANK_OUTER; });
			// the plan, for the beds
			ClientTests.check(server.waitFor(s -> Residence.beds(Sites.homeOf(WorldData.get(s), "thunder")) != null, 2400) >= 0, "the plan of Thunder was drawn");

			// 1. a bed someone else holds is never given out
			BlockPos taken = server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Site t = Sites.homeOf(d, "thunder");
				Map<String, List<Residence.Bed>> beds = Residence.beds(t);
				Residence.Bed b = Residence.pick(d, t, beds, "outer");
				ClientTests.check(b != null && b.head() != null, "a free outer bunk");
				ClientTests.check(Residence.claimFor(d, UUID.randomUUID().toString(), t, "outer", b, 0) != null, "another disciple claims it");
				ClientTests.check(Residence.claimFor(d, UUID.randomUUID().toString(), t, "outer", b, 0) == null, "a second claim on the same bed is refused");
				return b.head();
			});
			ClientTests.onPlayer(server, p -> Residence.issue(p, Sites.homeOf(WorldData.get(p.level().getServer()), "thunder"), false));
			ctx.setScreen(() -> null);
			WorldData.Claim mine = ClientTests.fromPlayer(server, p -> Residence.of(WorldData.get(p.level().getServer()), p.getUUID()));
			ClientTests.check(mine != null && mine.key.equals("outer"), "the registrar gave an outer bunk");
			ClientTests.check(!new BlockPos(mine.bx, mine.by, mine.bz).equals(taken), "not the bunk another disciple holds");
			ClientTests.check(ClientTests.fromPlayer(server, p -> tokens(p) == 1 && Residence.live(token(p), mine)), "one live token");
			ClientTests.check(ClientTests.fromPlayer(server, p -> robes(p).equals(java.util.List.of("thunder_0"))), "and the outer disciple's robe");
			say("outer bunk %d %d %d (index %d); the other disciple's %s", mine.bx, mine.by, mine.bz, mine.index, taken.toShortString());

			// 2. asking twice gives nothing more; a new token strikes the old
			ClientTests.onPlayer(server, p -> Residence.issue(p, Sites.homeOf(WorldData.get(p.level().getServer()), "thunder"), false));
			ClientTests.check(ClientTests.fromPlayer(server, p -> WorldData.get(p.level().getServer()).claims.size()) == 2, "asking again claims nothing more");
			ItemStack copy = ClientTests.fromPlayer(server, p -> token(p).copy());
			ClientTests.onPlayer(server, p -> Residence.reissue(p, Sites.homeOf(WorldData.get(p.level().getServer()), "thunder")));
			ClientTests.check(ClientTests.fromPlayer(server, p -> tokens(p) == 1 && !Residence.live(copy, Residence.of(WorldData.get(p.level().getServer()), p.getUUID()))), "the old token is struck, one new token held");

			// 3. a promotion: the claim is stale until the exchange, which gives an inner room and frees the bunk
			ClientTests.onPlayer(server, p -> { ServerLogic.get(p).rank = Data.RANK_INNER; Residence.sweep(p, WorldData.get(p.level().getServer())); });
			ClientTests.check(ClientTests.fromPlayer(server, p -> Residence.of(WorldData.get(p.level().getServer()), p.getUUID()).key.equals("outer")), "promotion alone keeps the old bunk");
			ClientTests.onPlayer(server, p -> Residence.issue(p, Sites.homeOf(WorldData.get(p.level().getServer()), "thunder"), true));
			ctx.setScreen(() -> null);
			WorldData.Claim inner = ClientTests.fromPlayer(server, p -> Residence.of(WorldData.get(p.level().getServer()), p.getUUID()));
			ClientTests.check(inner != null && inner.key.equals("inner") && !inner.box.isEmpty(), "the exchange gave an inner room with its box");
			ClientTests.check(server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				for (WorldData.Claim c : d.claims) if (c.bx == mine.bx && c.by == mine.by && c.bz == mine.bz) return false;
				return true;
			}), "the old bunk is free again");
			ClientTests.check(ClientTests.fromPlayer(server, p -> tokens(p) == 1 && Residence.live(token(p), inner)), "the old token was taken back, the new one is live");
			ClientTests.check(ClientTests.fromPlayer(server, p -> robes(p).equals(java.util.List.of("thunder_1"))), "the outer robe was exchanged for the inner one");
			int[] box = inner.box.get(0);
			say("inner room bed %d %d %d, room %d..%d %d..%d %d..%d", inner.bx, inner.by, inner.bz, box[0], box[3], box[1], box[4], box[2], box[5]);

			// 4. waking at the bed once it stands
			server.runCommand("tp @p " + inner.bx + " " + (inner.by + 1) + " " + inner.bz);
			int woke = server.waitFor(s -> {
				ServerPlayer p = ClientTests.player(s);
				Residence.sweep(p, WorldData.get(s));
				ServerPlayer.RespawnConfig rc = p.getRespawnConfig();
				return rc != null && rc.respawnData().pos().equals(new BlockPos(inner.bx, inner.by, inner.bz));
			}, 1200);
			ClientTests.check(woke >= 0, "the respawn point is the room's bed once it is built");
			ctx.waitTicks(20);
			ctx.takeScreenshot("residence-room");

			// 4b. lying down in another disciple's bed by day does not move the respawn point onto it
			server.runCommand("tp @p " + taken.getX() + " " + (taken.getY() + 1) + " " + taken.getZ());
			ClientTests.check(server.waitFor(s -> ClientTests.player(s).level().getBlockState(taken).getBlock() instanceof net.minecraft.world.level.block.BedBlock, 1200) >= 0, "the other disciple's bunk is built");
			ClientTests.check(ClientTests.fromPlayer(server, p -> {
				net.minecraft.world.level.block.state.BlockState st = p.level().getBlockState(taken);
				st.useWithoutItem(p.level(), p, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(taken), net.minecraft.core.Direction.UP, taken, false));
				ServerPlayer.RespawnConfig rc = p.getRespawnConfig();
				return !p.isSleeping() && rc != null && rc.respawnData().pos().equals(new BlockPos(inner.bx, inner.by, inner.bz));
			}), "another's bed neither takes the sleeper nor the respawn point");

			// 5. a save holding one bed claimed twice keeps the older claim
			ClientTests.check(server.computeOnServer(s -> {
				WorldData d = WorldData.get(s);
				WorldData.Claim dup = new WorldData.Claim();
				dup.owner = UUID.randomUUID().toString(); dup.site = inner.site; dup.key = "inner"; dup.bx = inner.bx; dup.by = inner.by; dup.bz = inner.bz; dup.serial = d.claimSerial + 5;
				d.claims.add(dup);
				Residence.clear();
				Residence.of(d, ClientTests.player(s).getUUID());   // indexes the claims again, as on load
				Set<Long> beds = new HashSet<>();
				for (WorldData.Claim c : d.claims) if (!beds.add(BlockPos.asLong(c.bx, c.by, c.bz))) return false;
				return !d.claims.contains(dup) && d.claims.size() == 2;
			}), "the later claim on a bed held twice is dropped on load");

			// 6. leaving the sect frees the bed and takes the token
			ClientTests.onPlayer(server, p -> { ServerLogic.get(p).sect = null; Residence.sweep(p, WorldData.get(p.level().getServer())); });
			ClientTests.check(ClientTests.fromPlayer(server, p -> Residence.of(WorldData.get(p.level().getServer()), p.getUUID()) == null && tokens(p) == 0), "leaving frees the bed and takes the token");
			ClientTests.check(ClientTests.fromPlayer(server, p -> robes(p).isEmpty()), "and the robe");
			ClientTests.check(ClientTests.fromPlayer(server, p -> p.getRespawnConfig() == null || !p.getRespawnConfig().respawnData().pos().equals(new BlockPos(inner.bx, inner.by, inner.bz))), "and the respawn point on it is cleared");

			// 7. the market's purse: Lowest first, change in Low and Lowest
			ClientTests.check(ClientTests.fromPlayer(server, p -> {
				p.getInventory().clearContent();
				p.getInventory().add(new ItemStack(Wares.CRYSTAL_ITEM[0], 5));
				p.getInventory().add(new ItemStack(Wares.CRYSTAL_ITEM[1], 2));
				if (SectTrade.purse(p) != 21) return false;
				if (!SectTrade.pay(p, 9) || SectTrade.purse(p) != 12) return false;
				return !SectTrade.pay(p, 13) && SectTrade.purse(p) == 12;
			}), "crystals pay at 8 to 1 with change, and a short purse pays nothing");
			say("all residence and market checks passed");
		}
	}
}
