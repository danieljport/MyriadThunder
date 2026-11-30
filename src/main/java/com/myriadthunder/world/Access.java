package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Traits;
import com.myriadthunder.block.LargeDoorBlock;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Entry;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import com.myriadthunder.core.TraitText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * 2.4.55 Closed doors and guards: the one rule for who may be where in a sect, and everything that keeps it from ever
 * trapping anyone (Daniel: "unlock mechanic needs to be good enough as bugs are most likely here").
 * <ul>
 * <li>{@link #mayPass} decides from rank, path, alliance, tokens and the reading, each time, with nothing stored. The
 * array in SectLife.watch, the doors and the unstuck command all ask it.</li>
 * <li>It fails open: any fault is an answer of "pass", logged once.</li>
 * <li>Per player: a shared door that is open does not let anyone through who may not pass; the array turns them back.</li>
 * <li>Never trapped: the way out is always open. A player somewhere they may no longer be (demoted, a token spent, a
 * world loaded inside) is never pushed back into it; a guard shows them out, and after {@link #ESCORT_SECONDS} the
 * failsafe moves them to the nearest open place. No harm is ever done through this rule.</li>
 * <li>Creative, spectators, a dedicated server's operators and the strong (one realm over the sect's strongest) are never stopped, and an
 * operator can open everything at once ({@code /myriad doors open}).</li>
 * </ul>
 */
public final class Access {
	private Access() {}

	static final String P = Lang.NS + "access.";
	/** † How long a guard walks someone out before the failsafe moves them, in seconds. */
	public static final int ESCORT_SECONDS = 10;
	/** † How far the failsafe looks for an open place, in blocks. */
	static final int SEARCH = 192;

	/** Every door and array open (an operator's emergency; not saved, so a restart closes them again). */
	public static boolean ALL_OPEN;
	private static final Set<String> LOGGED = new HashSet<>();

	public static void clear() { ALL_OPEN = false; LOGGED.clear(); }

	static void log(String what, Throwable t) {
		if (LOGGED.add(what)) MyriadThunder.LOGGER.warn("[access] {} failed, so it stays open: {}", what, String.valueOf(t));
	}

	/** Never stopped by any door or array: creative, spectators, operators, the emergency, the strong. */
	public static boolean exempt(ServerPlayer p, Rules.D d, WorldData.Site s) {
		if (ALL_OPEN || p.isCreative() || p.isSpectator()) return true;
		// an operator of a dedicated server; not the host of a world with cheats on, who has creative and /myriad doors open
		if (p.level().getServer().isDedicatedServer() && net.minecraft.commands.Commands.LEVEL_GAMEMASTERS.check(p.permissions())) return true;
		return d.tau >= SectLife.strongest(s) + 1;
	}

	/**
	 * The one rule: may this player be in zone zn (null: open ground) of sect s, inside its wall or not? Null if they may;
	 * otherwise the words that turn them back. Fails open.
	 */
	public static String mayPass(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, WorldData.Zone zn, boolean walled) {
		try {
			if (s == null || !"sect".equals(s.kind) || s.sect == null) return null;
			Data.Sect S = Data.sect(s.sect);
			if (S == null || exempt(p, d, s)) return null;
			int need = zn == null ? -1 : zn.minRank;
			if (!S.id().equals(c.sect)) {
				// 2.4.14: allies and a spy in the sect's robe may walk the outer court and its market
				boolean ally = SectRelations.allied(S.id(), c.sect) || S.id().equals(SectSpies.disguised(p));
				// 2.4.27: an orthodox sect's guards keep the demonic path out of its outer court
				if (Traits.demonic(c) && Sects.kind(S.id()) == Sects.Kind.OPEN && !ally && need == 0) return Lang.plain(Lang.k(TraitText.P + "wary", S.name()));
				if (need >= 0 && !(ally && need == 0)) return Lang.plain(Lang.k(P + "closed", zn.label));
				// 2.4.55: the main gate is shut to a stranger whose root has not been read (the gate guard reads it)
				// (Fable 80 C: only while a living gate guard is posted outside the wall to read it, or nobody could ever be read)
				if (walled && c.sect == null && Entry.unread(c) && guardOutside(s)) return Lang.plain(Lang.k(P + "gate.unread", S.name()));
				return null;
			}
			if (zn != null && zn.name.startsWith("court")) {
				// an elder's reception court: their personal disciples, elders, and the summoned
				Roster.Member owner = SectLife.courtOwner(s, zn);
				return owner != null && !com.myriadthunder.core.Halls.mayEnterCourt(c, S.id(), owner.id, false) ? Lang.plain(Lang.k(Lang.NS + "master.court")) : null;
			}
			if (need > c.rank && !SectResources.mayEnter(c, zn)) return Lang.plain(Lang.k(P + "rank", zn.label, SectLife.plural(need)));
			return null;
		} catch (RuntimeException e) {
			log("mayPass", e);
			return null;
		}
	}

	/** A living gate guard with a post outside the wall (who can read a root there)? */
	public static boolean guardOutside(WorldData.Site s) {
		for (Roster.Member m : s.roster) if (!m.dead && "gate".equals(m.role) && m.hasPost && !Sites.walled(s, m.px, m.pz)) return true;
		return false;
	}

	/**
	 * May this player stand anywhere up this column (Fable 80 B): the rule passes for every zone whose footprint holds
	 * it, at any height, so a roof over a closed hall or the mound over a covered court is not open ground; and for one
	 * who is not a member, outside the wall. Fails open.
	 */
	public static boolean columnOpen(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, int x, int z) {
		try {
			boolean walled = Sites.walled(s, x, z);
			if (walled && !s.sect.equals(c.sect) && !exempt(p, d, s)) return false;
			if (mayPass(p, c, d, s, null, walled) != null) return false;
			for (WorldData.Zone zn : s.zones) {
				if (x < zn.x0 || x > zn.x1 || z < zn.z0 || z > zn.z1) continue;
				if (mayPass(p, c, d, s, zn, walled) != null) return false;
			}
			return true;
		} catch (RuntimeException e) {
			log("columnOpen", e);
			return true;
		}
	}

	/** The rule at a point of sect s. */
	public static String mayPassAt(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, int x, int y, int z) {
		try {
			return mayPass(p, c, d, s, s.zoneAt(x, y, z), Sites.walled(s, x, z));
		} catch (RuntimeException e) {
			log("mayPassAt", e);
			return null;
		}
	}

	/* ------------------------------------------------------------------ doors */

	static boolean door(BlockState st) {
		return st.getBlock() instanceof DoorBlock || st.getBlock() instanceof FenceGateBlock || st.getBlock() instanceof LargeDoorBlock;
	}

	/**
	 * A shut door in a sect opens for those who may pass to its far side, and always for anyone who may not be where they
	 * stand (the way out). Closing is never refused. Fails open.
	 */
	public static InteractionResult useDoor(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
		if (level.isClientSide() || !(player instanceof ServerPlayer p) || level != p.level().getServer().overworld()) return InteractionResult.PASS;
		try {
			BlockPos pos = hit.getBlockPos();
			BlockState st = level.getBlockState(pos);
			if (!door(st) || !st.hasProperty(BlockStateProperties.OPEN) || st.getValue(BlockStateProperties.OPEN)) return InteractionResult.PASS;
			String why = doorWhy(p, pos, st);
			if (why == null) return InteractionResult.PASS;
			SectLife.bar(p, why, ChatFormatting.LIGHT_PURPLE);
			return InteractionResult.FAIL;
		} catch (RuntimeException e) {
			log("door", e);
			return InteractionResult.PASS;
		}
	}

	/** Why this player may not open this shut door, or null. */
	static String doorWhy(ServerPlayer p, BlockPos pos, BlockState st) {
		WorldData wd = WorldData.peek();
		if (wd == null) return null;
		WorldData.Site s = SectLife.root(wd, wd.siteAt(pos.getX(), pos.getZ()));
		if (s == null || !"sect".equals(s.kind)) return null;
		Cultivator c = ServerLogic.get(p);
		Rules.D d = Rules.derive(c);
		if (exempt(p, d, s)) return null;
		// the way out: anyone who may not be where they stand may open any door
		if (mayPassAt(p, c, d, s, p.getBlockX(), p.getBlockY(), p.getBlockZ()) != null) return null;
		Direction f = st.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? st.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
		String worst = null;
		// both sides of the door, a step and two steps off: whichever side the player does not stand on is where it leads
		for (Direction side : new Direction[]{f, f.getOpposite()}) {
			BlockPos q = pos.relative(side, 2);
			boolean far = p.position().distanceToSqr(Vec3.atCenterOf(q)) >= p.position().distanceToSqr(Vec3.atCenterOf(pos.relative(side.getOpposite(), 2)));
			if (!far) continue;
			for (int k = 1; k <= 2; k++) {
				BlockPos r = pos.relative(side, k);
				String why = mayPassAt(p, c, d, s, r.getX(), pos.getY(), r.getZ());
				if (why != null) worst = why;
			}
		}
		return worst;
	}

	/* ------------------------------------------------------------------ never trapped */

	/**
	 * The player is somewhere the rule does not allow, and there is no allowed place just behind them to step back to:
	 * a guard shows them the way out, and after {@link #ESCORT_SECONDS} the failsafe moves them. Called every half second.
	 */
	static void escort(ServerPlayer p, ServerLogic.Live L, WorldData.Site s, String why) {
		int n = ++L.escort;
		if (n == 1 || n % 4 == 0) SectLife.bar(p, Lang.plain(Lang.k(P + "escort", why, Math.max(0, ESCORT_SECONDS - n / 2))), ChatFormatting.YELLOW);
		if (n >= ESCORT_SECONDS * 2) {
			L.escort = 0;
			if (!moveOut(p, s)) SectLife.bar(p, Lang.plain(Lang.k(P + "nowhere")), ChatFormatting.YELLOW);
		}
	}

	/** Move the player to the nearest open place outside the sect's rule (or outside the sect). True if moved. */
	static boolean moveOut(ServerPlayer p, WorldData.Site s) {
		try {
			Cultivator c = ServerLogic.get(p);
			Rules.D d = Rules.derive(c);
			BlockPos at = openSpot(p, c, d, s);
			if (at == null) return false;
			p.stopRiding();
			p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), p.getXRot());
			p.setDeltaMovement(Vec3.ZERO);
			p.resetFallDistance();
			ServerLogic.Live L = ServerLogic.live(p);
			L.okX = at.getX() + 0.5; L.okY = at.getY(); L.okZ = at.getZ() + 0.5; L.okSet = true; L.wasWalled = Sites.walled(s, at.getX(), at.getZ());
			ServerLogic.say(p, Lang.k(P + "moved"));
			return true;
		} catch (RuntimeException e) {
			log("moveOut", e);
			return false;
		}
	}

	/**
	 * The nearest place where the rule lets this player stand: rings outward from them, on the surface of loaded ground,
	 * not in water or lava; past the sect's edge if nothing nearer. Null if nothing loaded is found.
	 */
	static BlockPos openSpot(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s) {
		BlockPos q = openSpot(p, c, d, s, p.getBlockX(), p.getBlockZ(), SEARCH);
		if (q != null) return q;
		// 2.4.59 polish: deep in a great sect closed to them (one who has never begun, an unread stranger) the nearest open
		// ground can lie beyond the search; then the guard walks them to the main gate, and the land there is loaded first
		int[] g = Travel.gate(s);
		ServerLevel lv = p.level();
		for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) lv.getChunk((g[0] >> 4) + dx, (g[2] >> 4) + dz);
		return openSpot(p, c, d, s, g[0], g[2], 30);
	}

	static BlockPos openSpot(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, int px, int pz, int search) {
		ServerLevel lv = p.level();
		for (int r = 3; r <= search; r += 3) {
			int steps = Math.max(8, r);
			for (int i = 0; i < steps; i++) {
				double a = 2 * Math.PI * i / steps;
				int x = px + (int) Math.round(r * Math.cos(a)), z = pz + (int) Math.round(r * Math.sin(a));
				if (lv.getChunkSource().getChunkNow(x >> 4, z >> 4) == null || !columnOpen(p, c, d, s, x, z)) continue;
				int[] f = Travel.footing(lv, x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
				if ((f[0] != x || f[2] != z) && (lv.getChunkSource().getChunkNow(f[0] >> 4, f[2] >> 4) == null || !columnOpen(p, c, d, s, f[0], f[2]))) continue;
				BlockPos q = new BlockPos(f[0], f[1], f[2]);
				BlockState floor = lv.getBlockState(q.below());
				if (!floor.isFaceSturdy(lv, q.below(), Direction.UP) || floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || floor.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock) continue;
				if (!lv.getFluidState(q.below()).isEmpty() || !lv.getFluidState(q).isEmpty() || !lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() || !lv.getBlockState(q.above()).getCollisionShape(lv, q.above()).isEmpty()) continue;
				return q;
			}
		}
		return null;
	}

	/** {@code /myriad unstuck}: anyone, anywhere. Moves the player out if the rule does not allow where they stand. */
	public static String unstuck(ServerPlayer p) {
		WorldData wd = WorldData.peek();
		WorldData.Site s = wd == null ? null : SectLife.root(wd, wd.siteAt(p.getBlockX(), p.getBlockZ()));
		Cultivator c = ServerLogic.get(p);
		if (s == null || mayPassAt(p, c, Rules.derive(c), s, p.getBlockX(), p.getBlockY(), p.getBlockZ()) == null) return Lang.plain(Lang.k(P + "free"));
		return moveOut(p, s) ? null : Lang.plain(Lang.k(P + "nowhere"));
	}
}
