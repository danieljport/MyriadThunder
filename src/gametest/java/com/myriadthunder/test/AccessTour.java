package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Entry;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Access;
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
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Closed doors and guards (2.4.55, MT_TEST=access), with the entry flow's gate (2.4.54). The one rule over every rank and
 * zone of a sect; then the ways it must never fail: stepping in is turned back, someone already inside who may no
 * longer be there is shown out and never pushed back in, a shut door opens to those who may pass and to anyone on the
 * way out, closing is never refused, a fault fails open, the operator's emergency opens everything, and /myriad unstuck.
 */
final class AccessTour {
	private AccessTour() {}

	static void say(String f, Object... a) { System.out.println("[access] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s) { return Sites.homeOf(WorldData.get(s), "thunder"); }

	static Cultivator c(MinecraftServer s) { return ServerLogic.get(ClientTests.player(s)); }

	/** Who the player is, for one row of the matrix. */
	enum Who { UNREAD, READ, OLD, GUEST, OUTER, INNER, CORE, ELDER }

	static void become(MinecraftServer s, Who w) {
		Cultivator c = c(s);
		c.entry = w == Who.UNREAD ? Entry.UNREAD : w == Who.OLD ? Entry.OLD : Entry.READ;
		c.sect = switch (w) { case UNREAD, READ, OLD -> null; case GUEST -> "sword"; default -> "thunder"; };
		c.rank = switch (w) { case INNER -> Data.RANK_INNER; case CORE -> Data.RANK_CORE; case ELDER -> Data.RANK_ELDER; default -> Data.RANK_OUTER; };
	}

	/** What the handoff's table says: members by rank, outsiders the outer court only, and the gate shut to an unread root. */
	static boolean expected(Who w, WorldData.Zone zn, boolean walled) {
		int need = zn == null ? -1 : zn.minRank;
		boolean member = w == Who.OUTER || w == Who.INNER || w == Who.CORE || w == Who.ELDER;
		if (member && zn != null && zn.name.startsWith("court")) return w == Who.ELDER || !OWNED.contains(zn.name);   // an elder's court: elders, their own disciples, the summoned (none here); a court no elder lives in is open
		if (w == Who.UNREAD) return need < 0 && !walled;
		if (w == Who.READ || w == Who.OLD) return need < 0;
		if (w == Who.GUEST) return need < 0 || need == 0 && com.myriadthunder.world.SectRelations.allied("thunder", "sword");
		int rank = switch (w) { case INNER -> Data.RANK_INNER; case CORE -> Data.RANK_CORE; case ELDER -> Data.RANK_ELDER; default -> Data.RANK_OUTER; };
		return need <= rank;
	}

	/** The courts an elder lives in (SectLife.courtOwner). */
	static final java.util.Set<String> OWNED = new java.util.HashSet<>();

	/** Standing ground: the surface at a column, or null where it is not clear to stand. */
	static BlockPos ground(ServerLevel lv, int x, int z) {
		int y = lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		BlockPos q = new BlockPos(x, y, z);
		return lv.getBlockState(q).isAir() && lv.getBlockState(q.above()).isAir() && lv.getFluidState(q.below()).isEmpty() ? q : null;
	}

	/**
	 * A threshold: a cell a just outside a zone that an outer disciple may not enter, and a cell b two steps on inside it,
	 * both on clear ground at one height. {ax, ay, az, bx, by, bz, dir}.
	 */
	static int[] threshold(MinecraftServer s) {
		ServerLevel lv = s.overworld();
		WorldData.Site h = home(s);
		for (WorldData.Zone z : h.zones) {
			if (z.minRank < Data.RANK_INNER || z.minRank > Data.RANK_CORE || z.name.startsWith("court")) continue;
			for (int x = z.x0; x <= z.x1; x++) for (int zz = z.z0; zz <= z.z1; zz++) {
				for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
					int bx = x, bz = zz, ax = x + 3 * d.getStepX(), az = zz + 3 * d.getStepZ();
					if (z.inside(ax, z.y0 + 1, az)) continue;
					BlockPos a = ground(lv, ax, az), b = ground(lv, bx, bz);
					if (a == null || b == null || a.getY() != b.getY() || b.getY() < z.y0 || b.getY() > z.y1) continue;
					WorldData.Zone za = h.zoneAt(a.getX(), a.getY(), a.getZ());
					if (za != null && za.minRank > Data.RANK_OUTER || h.zoneAt(b.getX(), b.getY(), b.getZ()) != z) continue;
					return new int[]{a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), d.get3DDataValue()};
				}
			}
		}
		return null;
	}

	static void tp(TestServerContext server, int x, int y, int z) { server.runCommand("tp @p " + x + " " + y + " " + z); }

	/**
	 * Teleport, and wait until the player stands: the rule keeps a spot to turn back to only with footing. The headless
	 * client does not always have the ground there in time and sinks; then the spot is recorded as if they stood on it.
	 */
	static void land(ClientGameTestContext ctx, TestServerContext server, int x, int y, int z) {
		tp(server, x, y, z);
		ctx.waitTicks(5);
		int t = -1;
		for (int k = 0; k < 40 && t < 0; k++) {
			ctx.waitTicks(5);
			if (server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); return p.onGround() && Math.abs(p.getY() - y) < 2.5; })) t = 5 * (k + 1);
		}
		if (t < 0) server.runOnServer(s -> {
			ServerPlayer p = ClientTests.player(s);
			p.connection.teleport(x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
			var L = ServerLogic.live(p);
			L.okX = x + 0.5; L.okY = y; L.okZ = z + 0.5; L.okSet = true; L.bounces = 0; L.escort = 0; L.wasWalled = Sites.walled(home(s), x, z);
		});
		ctx.waitTicks(t < 0 ? 2 : 20);
		say("landed: %s", t < 0 ? "spot recorded by the test" : "stood after " + t + " ticks");
	}

	static boolean allowedHere(MinecraftServer s) {
		ServerPlayer p = ClientTests.player(s);
		Cultivator c = c(s);
		return Access.mayPassAt(p, c, Rules.derive(c), home(s), p.getBlockX(), p.getBlockY(), p.getBlockZ()) == null;
	}

	/** Moved to open ground and not onto a roof over a closed place (Fable 80 B): the whole column is open. */
	static boolean columnHere(MinecraftServer s) {
		ServerPlayer p = ClientTests.player(s);
		Cultivator c = c(s);
		return allowedHere(s) && Access.columnOpen(p, c, Rules.derive(c), home(s), p.getBlockX(), p.getBlockZ());
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String cmd : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "effect give @p minecraft:resistance 3000 4 true"}) server.runCommand(cmd);
			ClientTests.check(server.computeOnServer(s -> Entry.unread(c(s)) && c(s).rerolls == 0), "a new life begins with its root unread and no rerolls");
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			int[] mid = server.computeOnServer(s -> new int[]{home(s).x, home(s).y, home(s).z});
			tp(server, mid[0], mid[1] + 30, mid[2]);
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");
			ClientTests.check(server.waitFor(s -> com.myriadthunder.world.SectBuild.sample(home(s), 0) != null, 2400) >= 0, "the plan of Thunder was drawn");
			ClientTests.check(server.waitFor(s -> !home(s).zones.isEmpty() && Sites.ready(home(s)), 2400) >= 0, "the zones of Thunder are known");

			// 1. the matrix: every rank against every zone, inside the wall and out
			String matrix = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				WorldData.Site h = home(s);
				int rows = 0, bad = 0;
				StringBuilder why = new StringBuilder();
				for (WorldData.Zone z : h.zones) for (com.myriadthunder.core.Roster.Member m : h.roster)
					if (!m.dead && m.rank >= Data.RANK_ELDER && z.inside(m.hx, Math.max(z.y0, Math.min(z.y1, m.hy)), m.hz)) OWNED.add(z.name);
				List<WorldData.Zone> zones = new ArrayList<>(h.zones);
				zones.add(null);
				for (Who who : Who.values()) {
					become(s, who);
					Cultivator c = c(s);
					Rules.D d = Rules.derive(c);
					for (WorldData.Zone z : zones) for (boolean walled : new boolean[]{false, true}) {
						boolean got = Access.mayPass(p, c, d, h, z, walled) == null, want = expected(who, z, walled);
						rows++;
						if (got != want) { bad++; if (why.length() < 400) why.append(who).append(" in ").append(z == null ? "open ground" : z.name + "(" + z.minRank + ")").append(walled ? " walled" : "").append(": ").append(got).append("; "); }
					}
				}
				return rows + " rows, " + bad + " wrong. " + why;
			});
			say("matrix: %s", matrix);
			ClientTests.check(matrix.contains(" 0 wrong"), "the one rule matches the table for every rank and zone");

			// 2. faults fail open; creative and the emergency pass everything
			String open = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				become(s, Who.UNREAD);
				WorldData.Zone inner = null;
				for (WorldData.Zone z : home(s).zones) if (z.minRank >= Data.RANK_INNER && !z.name.startsWith("court")) inner = z;
				Rules.D d = Rules.derive(c(s));
				boolean fault = Access.mayPass(p, null, d, home(s), inner, true) == null;   // no cultivator: a fault
				Access.ALL_OPEN = true;
				boolean emergency = Access.mayPass(p, c(s), d, home(s), inner, true) == null;
				Access.ALL_OPEN = false;
				boolean shut = Access.mayPass(p, c(s), d, home(s), inner, true) != null;
				p.setGameMode(GameType.CREATIVE);
				boolean creative = Access.mayPass(p, c(s), d, home(s), inner, true) == null;
				p.setGameMode(GameType.SURVIVAL);
				return fault + " " + emergency + " " + shut + " " + creative;
			});
			say("fail open, emergency, shut again, creative: %s", open);
			ClientTests.check(open.equals("true true true true"), "a fault fails open; the emergency and creative pass; the rule returns after");

			int[] th = server.computeOnServer(AccessTour::threshold);
			ClientTests.check(th != null, "a threshold into an inner court was found");
			say("threshold: outside %d %d %d, inside %d %d %d", th[0], th[1], th[2], th[3], th[4], th[5]);

			// 3. stepping in is turned back
			server.runOnServer(s -> become(s, Who.OUTER));
			land(ctx, server, th[0], th[1], th[2]);
			tp(server, th[3], th[4], th[5]);
			ctx.waitTicks(30);
			boolean back = server.computeOnServer(AccessTour::allowedHere);
			say("an outer disciple stepping in: %s", back ? "turned back" : "let in");
			ClientTests.check(back, "an outer disciple stepping into the inner court is turned back");

			// 4. already inside and no longer allowed (demoted there): not pushed back in, shown out, then moved
			server.runOnServer(s -> become(s, Who.INNER));
			land(ctx, server, th[3], th[4], th[5]);
			server.runOnServer(s -> become(s, Who.OUTER));
			ctx.waitTicks(40);
			int escort = server.computeOnServer(s -> ServerLogic.live(ClientTests.player(s)).escort);
			Vec3 at1 = server.computeOnServer(s -> ClientTests.player(s).position());
			say("demoted inside: escort %d half seconds, at %.1f %.1f %.1f", escort, at1.x, at1.y, at1.z);
			ClientTests.check(escort > 0, "someone demoted inside is shown out, not frozen in place");
			ctx.waitTicks(20 * (Access.ESCORT_SECONDS + 3));
			boolean out = server.computeOnServer(AccessTour::allowedHere);
			say("after the escort: %s", out ? "out on open ground" : "still inside");
			ClientTests.check(out && server.computeOnServer(AccessTour::columnHere), "the failsafe moves them to open ground after the escort, not onto a roof");

			// 5. a world loaded inside a shut court (nothing known of where they came from): shown out the same way
			server.runOnServer(s -> { become(s, Who.READ); ServerLogic.live(ClientTests.player(s)).okSet = false; });
			tp(server, th[3], th[4], th[5]);
			server.runOnServer(s -> ServerLogic.live(ClientTests.player(s)).okSet = false);
			ctx.waitTicks(20 * (Access.ESCORT_SECONDS + 3));
			ClientTests.check(server.computeOnServer(AccessTour::columnHere), "a stranger found inside with no way back known is moved out");

			// 6. /myriad unstuck, at once (the command, and the rule under it in one step so no tick can turn them back first)
			server.runCommand("execute as @p run myriad unstuck");
			String unstuck = server.computeOnServer(s -> {
				become(s, Who.OUTER);
				ServerPlayer p = ClientTests.player(s);
				p.connection.teleport(th[3] + 0.5, th[4], th[5] + 0.5, 0, 0);
				ServerLogic.live(p).okSet = false;
				boolean inside = !allowedHere(s);
				String why = Access.unstuck(p);
				return inside + " " + (why == null) + " " + columnHere(s);
			});
			say("unstuck: inside, moved, out: %s", unstuck);
			ClientTests.check(unstuck.equals("true true true"), "/myriad unstuck moves a player out at once");

			// 6b. falling into a closed court from the air over it (Fable 80 A): no bounce for ever, no fall stored up
			server.runOnServer(s -> become(s, Who.OUTER));
			land(ctx, server, th[0], th[1], th[2]);
			int top = server.computeOnServer(s -> { WorldData.Zone z = home(s).zoneAt(th[3], th[4], th[5]); return z == null ? th[4] + 12 : z.y1 + 3; });
			server.runCommand("effect clear @p minecraft:slow_falling");
			tp(server, th[3], top, th[5]);
			int maxBounce = 0;
			for (int k = 0; k < 2 * (Access.ESCORT_SECONDS + 5); k++) {
				ctx.waitTicks(10);
				maxBounce = Math.max(maxBounce, server.computeOnServer(s -> ServerLogic.live(ClientTests.player(s)).bounces));
			}
			String fell = server.computeOnServer(s -> columnHere(s) + " " + (ClientTests.player(s).fallDistance < 4) + " " + ClientTests.player(s).onGround());
			say("fell over the court from %d: open column, no fall stored, on the ground: %s (most push-backs running %d)", top, fell, maxBounce);
			ClientTests.check(fell.startsWith("true true") && maxBounce <= 3, "a fall into a closed court ends on open ground without bouncing");
			server.runCommand("effect give @p minecraft:slow_falling 900 0 true");

			// 7. a shut door on the threshold: opens to those who may pass, and to anyone on the way out; closing is never refused
			String doors = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				Direction d = Direction.from3DDataValue(th[6]);
				BlockPos door = new BlockPos(th[3] + d.getStepX(), th[4], th[5] + d.getStepZ());
				lv.setBlockAndUpdate(door, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d));
				lv.setBlockAndUpdate(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
				BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(door), d, door, false);
				StringBuilder b = new StringBuilder();
				// outside, an outer disciple: refused
				become(s, Who.OUTER);
				p.connection.teleport(th[0] + 0.5, th[1], th[2] + 0.5, 0, 0);
				b.append(Access.useDoor(p, lv, InteractionHand.MAIN_HAND, hit) == InteractionResult.FAIL).append(' ');
				// outside, an inner disciple: opens
				become(s, Who.INNER);
				b.append(Access.useDoor(p, lv, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS).append(' ');
				// inside, an outer disciple (the way out): opens
				become(s, Who.OUTER);
				p.connection.teleport(th[3] + 0.5, th[4], th[5] + 0.5, 0, 0);
				b.append(Access.useDoor(p, lv, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS).append(' ');
				// an open door: closing is never refused
				lv.setBlockAndUpdate(door, lv.getBlockState(door).setValue(DoorBlock.OPEN, true));
				p.connection.teleport(th[0] + 0.5, th[1], th[2] + 0.5, 0, 0);
				b.append(Access.useDoor(p, lv, InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS);
				lv.setBlockAndUpdate(door.above(), Blocks.AIR.defaultBlockState());
				lv.setBlockAndUpdate(door, Blocks.AIR.defaultBlockState());
				return b.toString();
			});
			say("door: refused outside, opens for inner, opens on the way out, closes: %s", doors);
			ClientTests.check(doors.equals("true true true true"), "a shut door keeps the one rule and never traps");

			// 8. the gate: an unread stranger is turned back inside the wall; once read, let in
			String gate = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				WorldData.Site h = home(s);
				int[] wp = null;
				for (int x = h.x0; x <= h.x1 && wp == null; x += 4) for (int z = h.z0; z <= h.z1 && wp == null; z += 4) {
					if (!Sites.walled(h, x, z)) continue;
					int y = s.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					WorldData.Zone zn = h.zoneAt(x, y, z);
					if (zn == null || zn.minRank < 0) wp = new int[]{x, y, z};
				}
				if (wp == null) return "no wall";
				become(s, Who.UNREAD);
				Cultivator c = c(s);
				boolean shut = Access.mayPassAt(p, c, Rules.derive(c), h, wp[0], wp[1], wp[2]) != null;
				Entry.measure(c);
				boolean read = Access.mayPassAt(p, c, Rules.derive(c), h, wp[0], wp[1], wp[2]) == null;
				// Fable 80 C: with no living gate guard outside the wall to read a root, the gate does not hold the unread
				c.entry = Entry.UNREAD;
				List<com.myriadthunder.core.Roster.Member> guards = new ArrayList<>();
				for (com.myriadthunder.core.Roster.Member m : h.roster) if (!m.dead && "gate".equals(m.role)) { guards.add(m); m.dead = true; }
				boolean noGuard = Access.mayPassAt(p, c, Rules.derive(c), h, wp[0], wp[1], wp[2]) == null;
				for (com.myriadthunder.core.Roster.Member m : guards) m.dead = false;
				return shut + " " + read + " " + noGuard;
			});
			say("gate: shut to the unread, open once read, open with the guards dead: %s", gate);
			ClientTests.check(gate.equals("true true true") || gate.equals("no wall"), "the gate is shut to an unread root, opens once it is read, and never holds when no guard is left to read it");
			say("PASS");
		}
	}
}
