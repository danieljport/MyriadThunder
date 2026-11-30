package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Sects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.4.45: faster travel (Daniel, 2026-11-19).
 * <ul>
 * <li>Carriages: any innkeeper hires one to the towns, cities and capital you have found, for emeralds by the distance.</li>
 * <li>Sect arrays, only in the capital: an envoy of each sect stands by its array. The orthodox sects' envoys are in the
 * Hall of Sects; the unorthodox sects' in a chamber under the market, reached by a drain grate in its corner (capitals
 * drawn from plan generation 13; in an older capital their envoys keep their alcoves and take you through quietly).
 * The array goes to the sect's gate, and the sect's gate keeper sends you back. The hidden sects keep no array.</li>
 * </ul>
 * Every price here is a proposal (†).
 */
public final class Travel {
	private Travel() {}

	/** The plan generation that draws the chamber under the capital (and leaves the unorthodox sects out of the Hall of Sects). */
	public static final int GEN = 13;
	/** † A carriage: so many emeralds, and one more for every so many blocks of road, at most MAX. */
	static final int CARRIAGE_BASE = 2, CARRIAGE_PER = 250, CARRIAGE_MAX = 40;
	/** † An array: so many of the lowest qi crystals, and one more for every so many blocks; free to the sect's own. */
	static final int ARRAY_BASE = 2, ARRAY_PER = 1000;

	static final String ENVOY = "recruiter_";

	/* ------------------------------------------------------------------ the talk */

	/** What the person spoken to offers by way of travel (after their own talk). */
	static void talk(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		if (m.role == null) return;
		if (m.role.equals("innkeeper")) carriages(p, c, s, t);
		else if (m.role.startsWith(ENVOY) && "capital".equals(s.kind)) envoy(p, c, s, m.role.substring(ENVOY.length()), t);
		else if (m.role.equals("gate") && "sect".equals(s.kind)) back(p, c, s, t);
	}

	static boolean town(WorldData.Site s) { return s != null && s.parent == null && (s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital")); }

	static int dist(WorldData.Site a, WorldData.Site b) { return (int) Math.round(Math.hypot(a.x - b.x, a.z - b.z)); }

	public static int carriagePrice(int dist) { return Math.min(CARRIAGE_MAX, CARRIAGE_BASE + dist / CARRIAGE_PER); }

	public static int arrayPrice(int dist) { return ARRAY_BASE + dist / ARRAY_PER; }

	static String held(ServerPlayer p, Cultivator c) {
		if (c.chained > 0) return "You are bound to the punishment cliff.";
		if (p.isPassenger()) return "Get down first.";
		return null;
	}

	/** The innkeeper's carriages: one line for each town found, nearest first. */
	static void carriages(ServerPlayer p, Cultivator c, WorldData.Site here, SectLife.Talk t) {
		WorldData d = SectLife.data(p);
		List<WorldData.Site> to = new ArrayList<>();
		for (String id : c.places) { WorldData.Site s = d.site(id); if (town(s) && !s.id.equals(here.id)) to.add(s); }
		if (to.isEmpty()) { t.say("\"The carriages run to any town you know the way to. Find one first.\""); return; }
		to.sort(java.util.Comparator.comparingInt(s -> dist(here, s)));
		t.say("\"The yard has a carriage ready, if you have the fare.\"");
		int have = SectLife.count(p, Items.EMERALD);
		for (WorldData.Site s : to.subList(0, Math.min(8, to.size()))) {
			int dd = dist(here, s), fare = carriagePrice(dd);
			t.opt("A carriage to " + s.name + ": " + fare + " emeralds", "About " + (dd / 100) * 100 + " blocks " + WorldData.direction(here.x, here.z, s.x, s.z) + ".", have >= fare, q -> {
				String why = held(q, ServerLogic.get(q));
				if (why != null) { ServerLogic.say(q, why); return; }
				if (!SectLife.pay(q, Items.EMERALD, fare)) return;
				q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
				int[] at = market(s);
				if (go(q, at[0], at[1], at[2])) ServerLogic.say(q, "The carriage sets you down in " + s.name + ".");
			});
		}
	}

	/** Where a carriage stops: the market square, beside the bell. */
	static int[] market(WorldData.Site s) { return new int[]{s.x + 3, s.y, s.z + 3}; }

	/** An envoy in the capital: the sect's array to its gate. */
	static void envoy(ServerPlayer p, Cultivator c, WorldData.Site cap, String sect, SectLife.Talk t) {
		WorldData d = SectLife.data(p);
		Data.Sect S = Data.sect(sect);
		WorldData.Site home = d.sectSite(sect);
		Sects.Kind kind = Sects.kind(sect);
		String name = S == null ? sect : S.name();
		if (kind == Sects.Kind.UNORTHODOX) {
			t.say(cap.planV >= GEN ? "\"Few find their way down here. Fewer are welcome.\"" : "The envoy glances round and lowers their voice. \"Not out here. Step behind the counter.\"");
		} else {
			t.say("\"" + name + " keeps an array here to its gate.\"");
			if (cap.planV >= GEN && anyUnorthodoxKnown(c)) t.say("\"The others? You will not find them in this hall. Try where the city's drains run under the market.\"");
		}
		if (kind != Sects.Kind.OPEN && kind != Sects.Kind.UNORTHODOX || home == null) return;
		boolean own = sect.equals(c.sect);
		if (!own && c.sect == null) EntryFlow.offerMeasure(t, c, S, "hand");   // 2.4.54: an envoy measures too
		if (!own && !c.known.contains(sect)) { t.say("\"Find our gate with your own feet first. The array answers only to those it has seen.\""); return; }
		int[] gate = gate(home);
		if (gate == null) return;
		int price = own ? 0 : arrayPrice(dist(cap, home));
		Item crystal = Wares.CRYSTAL_ITEM[0];
		t.opt(price == 0 ? "Take the array home" : "Take the array to " + name + ": " + price + " lowest qi crystals", own ? "Free to the sect's own." : "It sets you down at the sect's gate.",
			price == 0 || SectLife.count(p, crystal) >= price, q -> {
				String why = held(q, ServerLogic.get(q));
				if (why != null) { ServerLogic.say(q, why); return; }
				if (price > 0 && !SectLife.pay(q, crystal, price)) return;
				flash(q);
				if (go(q, gate[0], gate[1], gate[2])) { flash(q); ServerLogic.say(q, "The array flares, and " + name + "'s gate stands before you."); }
			});
	}

	static boolean anyUnorthodoxKnown(Cultivator c) {
		for (String k : c.known) if (Sects.kind(k) == Sects.Kind.UNORTHODOX) return true;
		return false;
	}

	/** A sect's gate keeper: the array back to the capital (once you have been there). */
	static void back(ServerPlayer p, Cultivator c, WorldData.Site s, SectLife.Talk t) {
		Sects.Kind kind = Sects.kind(s.sect);
		if (kind != Sects.Kind.OPEN && kind != Sects.Kind.UNORTHODOX) return;
		WorldData d = SectLife.data(p);
		WorldData.Site cap = capital(d);
		if (cap == null || !c.places.contains(cap.id)) return;
		int[] at = envoyPost(cap, s.sect);
		if (at == null) { WorldData.Zone h = cap.zone("hallofsects"); at = h == null ? new int[]{cap.x + 3, cap.y, cap.z + 3} : new int[]{h.cx(), h.y0 + 1, h.cz()}; }
		boolean own = s.sect.equals(c.sect);
		int price = own ? 0 : arrayPrice(dist(cap, s));
		Item crystal = Wares.CRYSTAL_ITEM[0];
		int[] to = at;
		t.opt(price == 0 ? "Take the array to the capital" : "Take the array to the capital: " + price + " lowest qi crystals", "It sets you down by the sect's envoy in " + cap.name + ".",
			price == 0 || SectLife.count(p, crystal) >= price, q -> {
				String why = held(q, ServerLogic.get(q));
				if (why != null) { ServerLogic.say(q, why); return; }
				if (price > 0 && !SectLife.pay(q, crystal, price)) return;
				flash(q);
				if (go(q, to[0], to[1], to[2])) { flash(q); ServerLogic.say(q, "The array flares, and you stand in the capital."); }
			});
	}

	static WorldData.Site capital(WorldData d) {
		for (WorldData.Site s : d.sites) if ("capital".equals(s.kind)) return s;
		return null;
	}

	/** The gate keeper's post of a sect, or its heart. */
	static int[] gate(WorldData.Site s) {
		// a living guard posted outside the wall first (Fable 80: with guard 0 dead the first was an inside post)
		for (Roster.Member m : s.roster) if (!m.dead && "gate".equals(m.role) && m.hasPost && !Sites.walled(s, m.px, m.pz)) return new int[]{m.px, m.py, m.pz};
		for (Roster.Member m : s.roster) if (!m.dead && "gate".equals(m.role) && m.hasPost) return new int[]{m.px, m.py, m.pz};
		return new int[]{s.x, s.y, s.z};
	}

	/** Where the sect's envoy stands in the capital, or null. */
	static int[] envoyPost(WorldData.Site cap, String sect) {
		for (Roster.Member m : cap.roster) if ((ENVOY + sect).equals(m.role) && m.hasPost) return new int[]{m.px, m.py, m.pz};
		return null;
	}

	static void flash(ServerPlayer p) {
		ServerLevel lv = p.level();
		lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 1.0, 0.5, 0.05);
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 0.8f);
	}

	/* ------------------------------------------------------------------ setting down */

	/** Put the player down on firm ground near (x, y, z): a cell with two clear above solid footing, nearest first. */
	static boolean go(ServerPlayer p, int x, int y, int z) { return go(p, x, y, z, p.getYRot(), p.getXRot()); }

	/** The same, turned to face a way (2.5.1.5: a new life begins looking at the fountain or the town hall). */
	static boolean go(ServerPlayer p, int x, int y, int z, float yaw, float pitch) {
		ServerLevel lv = p.level();
		if (lv != lv.getServer().overworld()) { ServerLogic.say(p, "That road does not run from here."); return false; }
		int[] at = footing(lv, x, y, z);
		if (p.isSleeping()) p.stopSleeping();
		p.connection.teleport(at[0] + 0.5, at[1], at[2] + 0.5, yaw, pitch);
		p.resetFallDistance();
		return true;
	}

	static int[] footing(ServerLevel lv, int x, int y, int z) {
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int r = 0; r <= 4; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
			if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
			for (int dy : new int[]{0, 1, -1, 2, -2, 3}) {
				int yy = y + dy;
				q.set(x + dx, yy - 1, z + dz);
				if (!lv.getBlockState(q).isFaceSturdy(lv, q, Direction.UP)) continue;
				q.set(x + dx, yy, z + dz);
				if (!clear(lv, q)) continue;
				q.set(x + dx, yy + 1, z + dz);
				if (!clear(lv, q)) continue;
				return new int[]{x + dx, yy, z + dz};
			}
		}
		return new int[]{x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z};
	}

	static boolean clear(ServerLevel lv, BlockPos q) {
		BlockState s = lv.getBlockState(q);
		return s.getCollisionShape(lv, q).isEmpty() && s.getFluidState().isEmpty();
	}

	/* ------------------------------------------------------------------ the chamber under the capital */

	/** The sects whose envoys stand in the Hall of Sects of this capital: from plan generation 13 the unorthodox go below. */
	static List<String> hall(WorldData.Site site, List<String> all) {
		if (site.planV < GEN) return all;
		List<String> out = new ArrayList<>();
		for (String s : all) if (Sects.kind(s) != Sects.Kind.UNORTHODOX) out.add(s);
		return out;
	}

	/**
	 * The chamber under the market (plan generation 13), in the town's axes (y 0 is the street, the paving at -1): a drain
	 * grate (a copper trapdoor) in the market's south-west corner, a ladder down the shaft, a sewer running north beside a
	 * channel of still water and east into a vaulted chamber 21 by 13, where each unorthodox sect's envoy stands behind an
	 * array of chiseled stone round crying obsidian, under the sect's banner. Every room is written whole, shell then air
	 * (the dungeon's rule F1), so caves and water round it change nothing.
	 */
	static void undercity(Blueprint b, List<String> sects) {
		if (sects.isEmpty()) return;
		final int F = -17;                                   // the floor's blocks
		BlockState shell = st(Blocks.STONE_BRICKS), floor = st(Blocks.POLISHED_ANDESITE), mossy = st(Blocks.MOSSY_STONE_BRICKS), ring = st(Blocks.CHISELED_STONE_BRICKS);
		// rooms as {x0, y0, z0, x1, y1, z1} of their air
		int[][] rooms = {
			{-18, F + 1, -1, -16, F + 4, 17},              // the sewer, north from the shaft
			{-18, F + 1, -1, -11, F + 4, 1},               // and east into the chamber
			{-10, F + 1, -6, 10, F + 6, 6},                // the chamber
			{-17, F + 5, 17, -17, -2, 17}};                // the shaft above the sewer
		for (int[] r : rooms) for (int x = r[0] - 1; x <= r[3] + 1; x++) for (int y = r[1] - 1; y <= r[4] + 1; y++) for (int z = r[2] - 1; z <= r[5] + 1; z++) {
			if (y > -2) continue;                          // the street's paving stays
			b.set(x, y, z, (x + y + z & 3) == 0 ? mossy : shell);
		}
		for (int[] r : rooms) for (int x = r[0]; x <= r[3]; x++) for (int y = r[1]; y <= r[4]; y++) for (int z = r[2]; z <= r[5]; z++) b.set(x, y, z, Blueprint.AIR);
		for (int x = -10; x <= 10; x++) for (int z = -6; z <= 6; z++) b.set(x, F, z, floor);
		// the channel: still water in the middle of the sewer's floor, walled in on every side but the top
		for (int z = 2; z <= 15; z++) { b.set(-17, F - 1, z, shell); b.set(-17, F, z, Blocks.WATER.defaultBlockState()); }
		// the ladder on the shaft's south wall, the grate over it
		for (int y = F + 1; y <= -2; y++) b.set(-17, y, 17, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
		b.set(-17, -1, 17, Blocks.COPPER_TRAPDOOR.waxed().pick(WeatheringCopper.WeatherState.OXIDIZED).defaultBlockState()
			.setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.FACING, Direction.NORTH));
		// the arrays: two rows facing each other across the chamber
		int[][] at = {{-6, -3}, {6, -3}, {-6, 3}, {6, 3}, {0, -3}, {0, 3}};
		for (int k = 0; k < sects.size() && k < at.length; k++) {
			int ax = at[k][0], az = at[k][1], side = az < 0 ? -1 : 1;
			for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) b.set(ax + dx, F, az + dz, dx == 0 && dz == 0 ? st(Blocks.CRYING_OBSIDIAN) : ring);
			BlockState banner = Furnish.banner(sects.get(k), side < 0 ? Direction.SOUTH : Direction.NORTH);
			if (banner != null) b.set(ax, F + 4, 6 * side, banner);
			b.set(ax - 2, F + 1, 6 * side, Furnish.candles(3, true));
			b.post(ENVOY + sects.get(k), ax, F + 1, az + 2 * side);
		}
		// lamps: along the sewer, and over the chamber's middle
		BlockState lamp = Blueprint.hanging(Blocks.LANTERN);
		for (int z = 1; z <= 13; z += 4) b.set(-16, F + 4, z, lamp);
		for (int x = -8; x <= 8; x += 4) b.set(x, F + 6, 0, lamp);
		b.zone("undercity", "Beneath the market", -10, F, -6, 10, F + 6, 6, -1, 0, 0);
	}

	static BlockState st(net.minecraft.world.level.block.Block bl) { return bl.defaultBlockState(); }
}
