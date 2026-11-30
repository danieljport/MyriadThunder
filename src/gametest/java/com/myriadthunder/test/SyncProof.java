package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * What reaches the moved player's own client in 26.3 (Fable's audit of 2.4.3, now a regression test; MT_TEST=sync,
 * and part of the gates run). It moves the player by each of the two velocity flags, casts a real dash, and puts the
 * player back by each of the two teleports: syncVelocity, the dash and connection.teleport must reach the client.
 */
final class SyncProof {
	private SyncProof() {}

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
			int x0 = ClientTests.fromPlayer(server, p -> p.getBlockX()), z0 = ClientTests.fromPlayer(server, p -> p.getBlockZ());
			server.runCommand("fill " + (x0 - 24) + " 250 " + (z0 - 8) + " " + (x0 + 24) + " 250 " + (z0 + 8) + " stone");
			String home = "tp @p " + (x0 + 0.5) + " 251 " + (z0 + 0.5) + " -90 0";   // facing east (+x)
			Runnable back = () -> { server.runCommand(home); ctx.waitTicks(30); };
			back.run();
			ctx.waitTicks(60);

			// A and B: the two flags
			for (boolean self : new boolean[]{false, true}) {
				Vec3 from = ctx.computeOnClient(mc -> mc.player.position());
				ClientTests.onPlayer(server, p -> { p.setDeltaMovement(0.9, 0.42, 0); if (self) p.syncVelocity = true; else p.needsSync = true; });
				ctx.waitTicks(20);
				Vec3 to = ctx.computeOnClient(mc -> mc.player.position());
				say("setDeltaMovement(0.9, 0.42, 0) with %s: the player's own client moved %.2f blocks in 20 ticks", self ? "syncVelocity" : "needsSync", to.subtract(from).horizontalDistance());
				if (self) ClientTests.check(to.subtract(from).horizontalDistance() > 3, "syncVelocity moves the player's own client");
				back.run();
			}

			// C: the real dash, as this build has it
			ClientTests.onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				Rules.learnAbility(c, "abil_flash_step", null);
				String why = Rules.slotAbility(c, Rules.derive(c), 0, "abil_flash_step");
				ClientTests.check(why == null, "slot 0 takes the dash: " + why);
				c.abil.reserve = 1;
			});
			ctx.waitTicks(5);
			Vec3 from = ctx.computeOnClient(mc -> mc.player.position());
			ClientTests.onPlayer(server, p -> V6Logic.cast(p, 0, -1));
			ctx.waitTicks(20);
			Vec3 to = ctx.computeOnClient(mc -> mc.player.position());
			boolean spent = ClientTests.fromPlayer(server, p -> ServerLogic.get(p).abil.reserve < 1);
			say("Flashing Edge Step (dash 6 blocks), cast %s: the player's own client moved %.2f blocks in 20 ticks", spent ? "and paid for" : "REFUSED", to.subtract(from).horizontalDistance());
			ClientTests.check(spent && to.subtract(from).horizontalDistance() > 3, "a dash moves the player who cast it");
			back.run();

			// D and E: the two teleports, with the player in motion
			for (boolean absolute : new boolean[]{false, true}) {
				ClientTests.onPlayer(server, p -> { p.setDeltaMovement(0.9, 0.42, 0); p.syncVelocity = true; });
				ctx.waitTicks(3);
				double before = ctx.computeOnClient(mc -> mc.player.getDeltaMovement().horizontalDistance());
				ClientTests.onPlayer(server, p -> {
					if (absolute) p.connection.teleport(x0 + 0.5, 251, z0 + 0.5, p.getYRot(), p.getXRot());
					else p.teleportTo(x0 + 0.5, 251, z0 + 0.5);
					p.setDeltaMovement(Vec3.ZERO);
				});
				ctx.waitTicks(2);
				double after = ctx.computeOnClient(mc -> mc.player.getDeltaMovement().horizontalDistance());
				ctx.waitTicks(20);
				Vec3 end = ctx.computeOnClient(mc -> mc.player.position());
				say("%s then setDeltaMovement(ZERO): the client's speed went from %.3f to %.3f blocks a tick, and the player ended %.2f blocks from where it was put",
					absolute ? "connection.teleport(x, y, z, yRot, xRot)" : "teleportTo(x, y, z)", before, after, Math.hypot(end.x - (x0 + 0.5), end.z - (z0 + 0.5)));
				if (absolute) ClientTests.check(after < 0.05, "connection.teleport stops a moving player");
				back.run();
			}
		}
	}

	private static void say(String f, Object... a) { System.out.println("[sync] " + String.format(Locale.ROOT, f, a)); }
}
