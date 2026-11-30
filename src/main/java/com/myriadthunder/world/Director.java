package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Hooks.EncounterKind;
import com.myriadthunder.core.Qi;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.DirectorCore.Context;
import com.myriadthunder.world.DirectorCore.Marker;
import com.myriadthunder.world.DirectorCore.State;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Encounter Director in the world: it looks at each player once every 20 seconds (never every tick), asks
 * {@link DirectorCore} whether something is to be found, finds ground for it 30 to 120 blocks off, stands the
 * thing itself there (a sealed cave mouth, an elder's last seat, a stele) and tells the encounter resolver.
 * Nothing marks the place from afar: the player is told which way it lies and how far, once when it appears and
 * once more on coming within 40 blocks, and must find it. It also raises the skirmishes between rival sects.
 *
 * What it remembers is in the world's save ({@link WorldData#director}), by player: the roll counter, the pity
 * counter, the live markers and the heat of the places the player has been.
 *
 * For the other threads: {@link #marker} tells which marker a clicked entity belongs to, {@link #done} takes an
 * answered marker away, {@link #force} raises one for an operator command, {@link #skip} drops the one waiting
 * (the Divination mechanic), and {@link #ROAM} holds the sects whose members meet twice as much.
 */
public final class Director {
	private Director() {}

	/** On every entity of a marker; a second tag, TAG + ":" + id, says which. */
	public static final String TAG = "mt_marker";
	/** On what is left of a claimed encounter (a spent ruin, 2.4.32); a second tag, SPENT + ":" + id, says which. It is no longer a marker: nothing can be claimed from it. */
	public static final String SPENT = "mt_spent";
	/** The rival spawner tags what it spawns for a skirmish with this, so that the Director can clear the field when the time is up. */
	public static final String WAR_TAG = "mt_war";
	/** Sect ids whose members meet twice as many encounters (the Roam mechanic). Filled by the sect data when those sects exist. */
	public static final Set<String> ROAM = ConcurrentHashMap.newKeySet();
	/** How long a skirmish lasts: five minutes. */
	public static final int WAR_LIFE = 6000;
	static final boolean OFF = System.getenv("MT_NO_DIRECTOR") != null;
	static final boolean LOG = System.getenv("MT_DIRECTOR_LOG") != null;

	private static boolean hooked;
	private static MinecraftServer serverNow;
	private static long looks, lookNanos, worstNanos;

	static long pid(UUID u) { return u.getMostSignificantBits() ^ u.getLeastSignificantBits(); }

	static State state(WorldData d, ServerPlayer p) { return d.director.computeIfAbsent(p.getStringUUID(), k -> new State()); }

	/** Called every tick from {@link Sites#tick}. It does two comparisons a player a tick; the work is in {@link #look} and, every two seconds, {@link #near}. */
	static void tick(MinecraftServer server, WorldData d) {
		if (OFF) return;
		serverNow = server;
		if (!hooked) {
			hooked = true;
			Hooks.KILL.add(Director::onKill);
		}
		long now = server.overworld().getGameTime();
		for (ServerPlayer p : ServerLogic.players(server)) {
			long at = now + pid(p.getUUID());
			if (Math.floorMod(at, NEAR_EVERY) == 0) near(d, p);
			if (Math.floorMod(at, DirectorCore.EVERY) != 0) continue;
			long t0 = System.nanoTime();
			try { look(server, d, p, now); }
			catch (RuntimeException e) { MyriadThunder.LOGGER.error("The Encounter Director could not look at {}", p.getScoreboardName(), e); }
			long took = System.nanoTime() - t0;
			looks++; lookNanos += took; worstNanos = Math.max(worstNanos, took);
		}
		if (now % DirectorCore.EVERY == 0) {
			try { wars(server, d, now); }
			catch (RuntimeException e) { MyriadThunder.LOGGER.error("The Encounter Director could not see to the sect wars", e); }
		}
	}

	/** Ticks between two checks of whether a player has come near something sensed: two seconds. */
	static final int NEAR_EVERY = 40;
	/** Within this many blocks the player is told once more where it lies. */
	static final int NEAR = 40;

	/** A player who has come near something they sensed is told once more which way it lies, now that the way is short. */
	static void near(WorldData d, ServerPlayer p) {
		State st = d.director.get(p.getStringUUID());
		if (st == null || st.live.isEmpty() || p.level().dimension() != Level.OVERWORLD) return;
		for (Marker m : st.live) {
			if (!m.placed || m.told > 0) continue;
			double dx = m.x + 0.5 - p.getX(), dz = m.z + 0.5 - p.getZ();
			if (dx * dx + dz * dz > NEAR * NEAR) continue;
			m.told = 1;
			d.touch();
			ServerLogic.say(p, "What you sensed is close: " + paces(p, new int[]{m.x, m.y, m.z}) + ".");
		}
	}

	/** What the looks have cost so far: {how many, mean microseconds, worst microseconds}. */
	public static double[] cost() { return new double[]{looks, looks == 0 ? 0 : lookNanos / 1000.0 / looks, worstNanos / 1000.0}; }

	private static void onKill(Hooks.KillEvent e) {
		MinecraftServer server = serverNow;
		WorldData d = WorldData.peek();
		if (server == null || d == null || e.player() == null) return;
		State st = d.director.get(e.player().toString());
		if (st == null) return;
		DirectorCore.kill(st, DirectorCore.cell(e.x(), e.z()), server.overworld().getGameTime(), e.gap(), d.seed, pid(e.player()));
		d.touch();
	}

	/* ------------------------------------------------------------------ one look at one player */

	static void look(MinecraftServer server, WorldData d, ServerPlayer p, long now) {
		State st = d.director.get(p.getStringUUID());
		if (st != null) {
			for (Marker m : DirectorCore.expire(st, now)) { withdraw(server, m); d.touch(); }
			if ((now / DirectorCore.EVERY) % 9 == 0) sweep(d, p);
		}
		if (p.isSpectator() || !p.isAlive() || p.level().dimension() != Level.OVERWORLD) return;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		if (st == null) st = state(d, p);
		long before = st.counter;
		Marker m = DirectorCore.look(st, context(p, c, d), d.seed, pid(p.getUUID()), now);
		if (st.counter != before) d.touch();
		if (m != null) stand(server, d, p, st, m, now);
	}

	static Context context(ServerPlayer p, Cultivator c, WorldData d) {
		double x = p.getX(), z = p.getZ(), qi = 0;
		for (Qi.Vein v : Qi.near(d.seed, x, z)) qi = Math.max(qi, v.at(x, z));
		WorldData.Site here = d.siteAt(p.getBlockX(), p.getBlockZ());
		boolean hall = false;
		for (WorldData.Site s : d.sites) if ("ironmountain".equals(s.sect) && s.kind.equals("sect") && s.dist(x, z) < 600) { hall = true; break; }
		int tier = Math.max(1, Math.min(Math.min(10, Math.max(1, c.regions)), (int) Math.floor(Rules.derive(c).tau)));
		return new Context(c.r, tier, c.path().martial(), c.sect, c.rank, DirectorCore.cell(x, z), Math.min(1, qi), hall, c.sect != null && ROAM.contains(c.sect), here != null);
	}

	/** Find ground for a marker, stand the thing itself there and tell the resolver. False if no ground was found this time. */
	private static boolean stand(MinecraftServer server, WorldData d, ServerPlayer p, State st, Marker m, long now) {
		ServerLevel lv = p.level();
		int[] at = ground(lv, d, p.getX(), p.getZ(), p.getBlockY(), 30, 120, m.seed, m.tries);
		if (at == null) { m.tries++; d.touch(); return false; }
		String dim = lv.dimension().identifier().toString();
		DirectorCore.placed(st, m, now, dim, at[0], at[1], at[2]);
		d.touch();
		Hooks.EncounterResolver res = Hooks.encounters;
		if (res != null) {
			Hooks.EncounterTicket t = res.request(new Hooks.EncounterRequest(p.getUUID(), m.kind(), m.seed, m.tier, m.sect, dim, at[0] + 0.5, at[1], at[2] + 0.5));
			if (t == null || !t.accepted()) {
				DirectorCore.done(st, m.id);
				if (LOG) MyriadThunder.LOGGER.info("[director] {} refused for {}: {}", m.kind, p.getScoreboardName(), t == null ? "no answer" : t.reason());
				return true;
			}
			m.ticket = t.id();
		}
		prop(lv, m);
		ServerLogic.say(p, "You sense something " + paces(p, at) + ".");
		if (LOG) MyriadThunder.LOGGER.info("[director] {} for {} at {} {} {} (tier {}, {})", m.kind, p.getScoreboardName(), at[0], at[1], at[2], m.tier, DirectorCore.carries(m.seed) ? "carries a method or scroll" : "plain");
		return true;
	}

	private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

	static String paces(ServerPlayer p, int[] at) {
		double dx = at[0] + 0.5 - p.getX(), dz = at[2] + 0.5 - p.getZ();
		int far = (int) Math.round(Math.sqrt(dx * dx + dz * dz) / 10) * 10;
		// yaw 0 is south (+z), 90 west (-x)
		int w = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);
		return "to the " + WINDS[w] + ", about " + far + " paces off";
	}

	/**
	 * Ground to stand something on, lo to hi blocks from a place: solid, dry, two clear blocks over it, in a chunk
	 * that is loaded, not within 8 blocks of a sect, town or camp, not far above or below, and (for the first two
	 * tries) level with the columns beside it. At most eight
	 * places are tried. Null if none will do; a later try (tries + 1) looks at eight others.
	 */
	static int[] ground(ServerLevel lv, WorldData d, double px, double pz, int py, int lo, int hi, long seed, int tries) { return ground(lv, d, px, pz, py, lo, hi, seed, tries, null); }

	/** As above; with own, the ground may be that sect's open land (outside its walls) but no other site's (2.4.16 sieges). */
	static int[] ground(ServerLevel lv, WorldData d, double px, double pz, int py, int lo, int hi, long seed, int tries, WorldData.Site own) {
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int k = 0; k < 8; k++) {
			double a = DirectorCore.rnd(seed, tries, k, 21) * Math.PI * 2, r = lo + DirectorCore.rnd(seed, tries, k, 22) * (hi - lo);
			int x = (int) Math.floor(px + Math.cos(a) * r), z = (int) Math.floor(pz + Math.sin(a) * r);
			// only a chunk that is full now: hasChunk is true before that, and reading such a chunk holds the server thread (Fable F1, handoff 44)
			LevelChunk ch = lv.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (ch == null || (own == null ? inSite(d, x, z, 8) : !open(d, own, x, z))) continue;
			int y = ch.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
			if (Math.abs(y - py) > 40) continue;
			BlockState under = ch.getBlockState(q.set(x, y - 1, z));
			// a sect's own land is paved with slabs and grown with grass: there, any sturdy floor and room to stand will do
			if (own != null ? !under.isFaceSturdy(lv, q, Direction.UP) : !under.isSolidRender()) continue;
			if (!under.getFluidState().isEmpty()) continue;
			BlockState a1 = ch.getBlockState(q.set(x, y, z)), a2 = ch.getBlockState(q.set(x, y + 1, z));
			if (own != null ? !(free(lv, ch, q.set(x, y, z)) && free(lv, ch, q.set(x, y + 1, z))) : !a1.isAir() || !a2.isAir()) continue;
			if (tries < (own == null ? 2 : 1) && !level(lv, q, x, y, z)) continue;   // what stands there is three blocks wide: level ground first, any ground after two tries
			return new int[]{x, y, z};
		}
		return null;
	}

	/** Whether the four columns beside this one stand at the same height. */
	private static boolean level(ServerLevel lv, BlockPos.MutableBlockPos q, int x, int y, int z) {
		for (int i = 0; i < 4; i++) {
			int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), nz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
			LevelChunk ch = lv.getChunkSource().getChunkNow(nx >> 4, nz >> 4);
			if (ch == null) return false;
			if (!ch.getBlockState(q.set(nx, y - 1, nz)).isSolidRender() || ch.getBlockState(q.set(nx, y, nz)).isSolidRender()) return false;
		}
		return true;
	}

	/** Room to stand: nothing solid and no water. */
	private static boolean free(ServerLevel lv, LevelChunk ch, BlockPos q) {
		BlockState s = ch.getBlockState(q);
		return s.getCollisionShape(lv, q).isEmpty() && s.getFluidState().isEmpty();
	}

	/** Open land of a sect: outside its walls, and no other site (nor one of its own buildings beyond the wall) there. */
	static boolean open(WorldData d, WorldData.Site own, int x, int z) {
		if (Sites.walled(own, x, z)) return false;
		WorldData.Site at = d.siteAt(x, z);
		return at == null || at == own;
	}

	static boolean inSite(WorldData d, int x, int z, int margin) {
		for (int ox = -margin; ox <= margin; ox += margin) for (int oz = -margin; oz <= margin; oz += margin) if (d.siteAt(x + ox, z + oz) != null) return true;
		return false;
	}

	/* ------------------------------------------------------------------ the thing itself */

	/** One piece of what stands at an encounter: a block drawn at a size of its own. x and z are its middle and y its foot, from the marker. */
	private record Part(BlockState s, float x, float y, float z, float w, float h, float d, boolean lit) {}

	private static Part part(Block b, double x, double y, double z, double w, double h, double d) { return part(b.defaultBlockState(), x, y, z, w, h, d); }
	private static Part part(BlockState s, double x, double y, double z, double w, double h, double d) { return new Part(s, (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, false); }
	private static Part lit(Block b, double x, double y, double z, double w, double h, double d) { return new Part(b.defaultBlockState(), (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, true); }

	/**
	 * What stands at each kind of encounter until it has art of its own (wave 5): a few blocks drawn small, as
	 * entities, so that nothing in the world is changed and all of it goes when the encounter does.
	 */
	private static Part[] parts(EncounterKind k) {
		return switch (k) {
			// a cave mouth in a mound, sealed with a slab that bears a talisman
			case CAVE_ABODE -> new Part[]{
				part(Blocks.STONE, 0, 0, -0.9, 3.4, 2.7, 1.6), part(Blocks.MOSS_BLOCK, 0, 2.7, -0.9, 3.0, 0.35, 1.3),
				part(Blocks.MOSSY_COBBLESTONE, -1.15, 0, 0.1, 0.9, 2.3, 0.9), part(Blocks.COBBLESTONE, 1.15, 0, 0.1, 0.9, 2.3, 0.9),
				part(Blocks.COBBLED_DEEPSLATE, 0, 2.3, 0.1, 3.3, 0.7, 1.0), part(Blocks.POLISHED_DEEPSLATE, 0, 0, 0, 1.4, 2.3, 0.35),
				lit(Blocks.SEA_LANTERN, 0, 1.2, 0.2, 0.35, 0.5, 0.06)};
			// an elder's last seat: a mat, a staff, a lantern, three candles burning down
			case ELDER_LEGACY -> new Part[]{
				part(com.myriadthunder.Wares.MAT[0], 0, 0, 0, 1.3, 1, 1.3), part(Blocks.STRIPPED_SPRUCE_LOG, 0.8, 0, -0.35, 0.14, 1.9, 0.14),
				part(Blocks.LANTERN, -0.8, 0, -0.4, 1, 1, 1),
				part(Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true), 0.55, 0, 0.6, 1, 1, 1)};
			// a beast's den: a trodden nest, old bones, and a jade slip on a stone
			case JADE_SLIP -> new Part[]{
				part(Blocks.PODZOL, 0, 0, 0, 2.4, 0.1, 2.4), part(Blocks.BONE_BLOCK, 0.7, 0.1, 0.5, 0.9, 0.2, 0.2), part(Blocks.BONE_BLOCK, -0.7, 0.1, -0.7, 0.2, 0.2, 0.8),
				part(Blocks.MOSSY_COBBLESTONE, -0.2, 0, 0.1, 0.9, 0.55, 0.8), lit(Blocks.EMERALD_BLOCK, -0.2, 0.55, 0.1, 0.42, 0.07, 0.16)};
			// a stele on a plinth between two lamps
			case INHERITANCE_TRIAL -> new Part[]{
				part(Blocks.SMOOTH_STONE, 0, 0, 0, 1.8, 0.3, 1.2), part(Blocks.CHISELED_STONE_BRICKS, 0, 0.3, 0, 1.0, 2.4, 0.45), part(Blocks.STONE_BRICKS, 0, 2.7, 0, 1.3, 0.3, 0.7),
				part(Blocks.SOUL_LANTERN, -1.3, 0, 0.3, 1, 1, 1), part(Blocks.SOUL_LANTERN, 1.3, 0, 0.3, 1, 1, 1)};
			// where heaven struck: scorched ground, shards, a thread of light
			case HEAVEN_DEFYING -> new Part[]{
				part(Blocks.BLACKSTONE, 0, 0, 0, 2.6, 0.1, 2.6), part(Blocks.CRYING_OBSIDIAN, 0, 0, 0, 0.6, 1.5, 0.6), part(Blocks.OBSIDIAN, 0.6, 0, -0.4, 0.4, 0.8, 0.4),
				part(Blocks.OBSIDIAN, -0.5, 0, 0.5, 0.35, 0.55, 0.35), lit(Blocks.END_ROD, 0, 1.5, 0, 1, 1, 1)};
			// raiders: their standard and a drum
			case SECT_WAR -> new Part[]{
				part(Blocks.DARK_OAK_LOG, 0, 0, 0, 0.16, 3.2, 0.16), part(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED), 0.62, 2.3, 0, 1.1, 0.8, 0.07), part(Blocks.BARREL, -0.7, 0, 0.3, 0.8, 0.8, 0.8)};
			// the Iron Mountain's trial ground: stakes of iron in sand, and a weight to lift
			case BODY_TRIAL -> new Part[]{
				part(Blocks.SMOOTH_SANDSTONE, 0, 0, 0, 2.6, 0.1, 2.6), part(Blocks.IRON_BLOCK, -0.8, 0, -0.5, 0.3, 1.5, 0.3), part(Blocks.IRON_BLOCK, 0.1, 0, 0.7, 0.3, 1.1, 0.3),
				part(Blocks.IRON_BLOCK, 0.8, 0, -0.4, 0.3, 1.8, 0.3), part(Blocks.POLISHED_ANDESITE, -0.1, 0.1, -0.1, 0.7, 0.5, 0.7)};
		};
	}

	private static Block glow(EncounterKind k) {
		return switch (k) {
			case CAVE_ABODE -> Blocks.SEA_LANTERN;
			case ELDER_LEGACY -> Blocks.OCHRE_FROGLIGHT;
			case JADE_SLIP -> Blocks.VERDANT_FROGLIGHT;
			case INHERITANCE_TRIAL -> Blocks.PEARLESCENT_FROGLIGHT;
			case HEAVEN_DEFYING -> Blocks.GLOWSTONE;
			case SECT_WAR -> Blocks.REDSTONE_LAMP;
			case BODY_TRIAL -> Blocks.SHROOMLIGHT;
		};
	}

	/** From how far the shimmer over an encounter is seen: a quarter of a display entity's 64 blocks. */
	static final float SHIMMER_RANGE = 0.25f;

	private static void show(ServerLevel lv, Marker m, Part q, float yaw, float range) { show(lv, m, q, yaw, range, TAG); }

	private static void show(ServerLevel lv, Marker m, Part q, float yaw, float range, String tag) {
		Display.BlockDisplay d = EntityTypes.BLOCK_DISPLAY.create(lv, EntitySpawnReason.STRUCTURE);
		if (d == null) return;
		d.setBlockState(q.s);
		d.setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(q.x - q.w / 2, q.y, q.z - q.d / 2), null, new org.joml.Vector3f(q.w, q.h, q.d), null));
		if (q.lit) d.setBrightnessOverride(Brightness.FULL_BRIGHT);
		d.setViewRange(range);
		d.setWidth(4); d.setHeight(4); d.setShadowRadius(0);
		d.snapTo(m.x + 0.5, m.y, m.z + 0.5, yaw, 0);
		d.addTag(tag); d.addTag(tag + ":" + m.id);
		lv.addFreshEntity(d);
	}

	/**
	 * Stand the thing itself at a marker: no pillar and nothing seen from afar. The pieces are seen as any small
	 * thing is; two motes of light over it are seen only from about 16 blocks. With them goes something to click.
	 * None of the entities ticks.
	 */
	static void prop(ServerLevel lv, Marker m) {
		EncounterKind k = m.kind();
		float yaw = yaw(m), top = 0, wide = 1;
		for (Part q : parts(k)) {
			show(lv, m, q, yaw, 1f);
			top = Math.max(top, q.y + q.h);
			wide = Math.max(wide, 2 * Math.max(Math.abs(q.x) + q.w / 2, Math.abs(q.z) + q.d / 2));
		}
		show(lv, m, lit(glow(k), 0.25, top + 0.55, 0.1, 0.14, 0.14, 0.14), yaw, SHIMMER_RANGE);
		show(lv, m, lit(glow(k), -0.2, top + 0.95, -0.15, 0.09, 0.09, 0.09), yaw, SHIMMER_RANGE);
		Interaction i = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.STRUCTURE);
		if (i != null) {
			i.setWidth(Math.min(3.4f, wide)); i.setHeight(Math.min(3f, Math.max(1.2f, top))); i.setResponse(true);
			i.snapTo(m.x + 0.5, m.y, m.z + 0.5, 0, 0);
			i.addTag(TAG); i.addTag(TAG + ":" + m.id);
			lv.addFreshEntity(i);
		}
	}

	/**
	 * What is left of each kind once it has been claimed (Daniel, 2026-11-19: a built scene stays as a spent ruin and
	 * cannot be claimed again). The same ground and the same frame, with the light gone: the seal broken, the candles
	 * out, the stele cracked, the jade slip taken. A sect war's standard is never claimed, so it has none.
	 */
	private static Part[] ruins(EncounterKind k) {
		return switch (k) {
			case CAVE_ABODE -> new Part[]{
				part(Blocks.STONE, 0, 0, -0.9, 3.4, 2.7, 1.6), part(Blocks.MOSS_BLOCK, 0, 2.7, -0.9, 3.0, 0.35, 1.3),
				part(Blocks.MOSSY_COBBLESTONE, -1.15, 0, 0.1, 0.9, 2.3, 0.9), part(Blocks.COBBLESTONE, 1.15, 0, 0.1, 0.9, 2.3, 0.9),
				part(Blocks.COBBLED_DEEPSLATE, 0, 2.3, 0.1, 3.3, 0.7, 1.0),
				// the seal lies broken in the mouth
				part(Blocks.CRACKED_DEEPSLATE_BRICKS, -0.35, 0, 0.25, 0.7, 0.6, 0.4), part(Blocks.CRACKED_DEEPSLATE_BRICKS, 0.3, 0, 0.45, 0.5, 0.3, 0.5)};
			case ELDER_LEGACY -> new Part[]{
				part(com.myriadthunder.Wares.MAT[0], 0, 0, 0, 1.3, 1, 1.3), part(Blocks.STRIPPED_SPRUCE_LOG, 0.8, 0, -0.35, 0.14, 0.7, 0.14),
				part(Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, false), 0.55, 0, 0.6, 1, 1, 1)};
			case JADE_SLIP -> new Part[]{
				part(Blocks.PODZOL, 0, 0, 0, 2.4, 0.1, 2.4), part(Blocks.BONE_BLOCK, 0.7, 0.1, 0.5, 0.9, 0.2, 0.2), part(Blocks.BONE_BLOCK, -0.7, 0.1, -0.7, 0.2, 0.2, 0.8),
				part(Blocks.MOSSY_COBBLESTONE, -0.2, 0, 0.1, 0.9, 0.55, 0.8)};
			case INHERITANCE_TRIAL -> new Part[]{
				part(Blocks.SMOOTH_STONE, 0, 0, 0, 1.8, 0.3, 1.2), part(Blocks.CRACKED_STONE_BRICKS, 0, 0.3, 0, 1.0, 1.6, 0.45), part(Blocks.CRACKED_STONE_BRICKS, 0.5, 0.3, 0.5, 0.5, 0.35, 0.4),
				part(Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, false), -1.3, 0, 0.3, 1, 1, 1),
				part(Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, false), 1.3, 0, 0.3, 1, 1, 1)};
			case HEAVEN_DEFYING -> new Part[]{
				part(Blocks.BLACKSTONE, 0, 0, 0, 2.6, 0.1, 2.6), part(Blocks.OBSIDIAN, 0, 0, 0, 0.6, 0.7, 0.6), part(Blocks.OBSIDIAN, 0.6, 0, -0.4, 0.4, 0.8, 0.4),
				part(Blocks.OBSIDIAN, -0.5, 0, 0.5, 0.35, 0.55, 0.35)};
			case BODY_TRIAL -> new Part[]{
				part(Blocks.SMOOTH_SANDSTONE, 0, 0, 0, 2.6, 0.1, 2.6), part(Blocks.IRON_BLOCK, -0.8, 0, -0.5, 0.3, 1.5, 0.3), part(Blocks.IRON_BLOCK, 0.8, 0, -0.4, 0.3, 1.8, 0.3),
				part(Blocks.POLISHED_ANDESITE, -0.1, 0.1, -0.1, 0.7, 0.5, 0.7)};
			case SECT_WAR -> new Part[0];
		};
	}

	/** How many entities stand for the ruin of a kind (its pieces and a click box that only says it is spent). */
	static int ruinEntities(EncounterKind k) { return ruins(k).length == 0 ? 0 : ruins(k).length + 1; }

	/** Stand the ruin of a claimed marker where it was. Its entities carry {@link #SPENT}, not {@link #TAG}. */
	static void ruin(ServerLevel lv, Marker m) {
		Part[] ps = ruins(m.kind());
		if (ps.length == 0) return;
		float yaw = yaw(m), top = 0, wide = 1;
		for (Part q : ps) {
			show(lv, m, q, yaw, 1f, SPENT);
			top = Math.max(top, q.y + q.h);
			wide = Math.max(wide, 2 * Math.max(Math.abs(q.x) + q.w / 2, Math.abs(q.z) + q.d / 2));
		}
		Interaction i = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.STRUCTURE);
		if (i != null) {
			i.setWidth(Math.min(3.4f, wide)); i.setHeight(Math.min(3f, Math.max(1.2f, top))); i.setResponse(true);
			i.snapTo(m.x + 0.5, m.y, m.z + 0.5, 0, 0);
			i.addTag(SPENT); i.addTag(SPENT + ":" + m.id);
			lv.addFreshEntity(i);
		}
	}

	/** Whether this entity is part of a claimed, spent encounter. */
	public static boolean spent(Entity e) { return e.entityTags().contains(SPENT); }

	/**
	 * The player claimed a marker: it leaves the list, the place in the cap is free, and what stood there goes down to
	 * its ruin, which stays for good and can never be claimed again. Use {@link #done} to take a marker away with
	 * nothing left (a skipped encounter, a test).
	 */
	public static boolean claim(ServerPlayer p, String idOrTicket) {
		WorldData d = WorldData.get(p.level().getServer());
		State st = d.director.get(p.getStringUUID());
		Marker m = st == null ? null : DirectorCore.done(st, idOrTicket);
		if (m == null) return false;
		ServerLevel lv = p.level().getServer().overworld();
		if (m.placed && lv.hasChunk(m.x >> 4, m.z >> 4)) { unstand(lv, m); ruin(lv, m); }
		d.touch();
		return true;
	}

	/** Which way the thing at a marker faces, in Minecraft's degrees (0 is south): one of eight ways, by its seed. */
	public static float yaw(Marker m) { return Math.floorMod(m.seed >>> 9, 8) * 45f; }

	/** How many entities stand for a marker of this kind. */
	static int entities(EncounterKind k) { return parts(k).length + 3; }

	/** The id of the marker an entity belongs to, or null if it is not a marker's. */
	public static String markerId(Entity e) {
		if (!e.entityTags().contains(TAG)) return null;
		for (String t : e.entityTags()) if (t.startsWith(TAG + ":")) return t.substring(TAG.length() + 1);
		return null;
	}

	/** The marker a clicked entity stands for, if it is this player's and still live. */
	public static Marker marker(ServerPlayer p, Entity e) {
		String id = markerId(e);
		WorldData d = WorldData.peek();
		State st = id == null || d == null ? null : d.director.get(p.getStringUUID());
		if (st != null) for (Marker m : st.live) if (m.id.equals(id)) return m;
		return null;
	}

	private static void unstand(ServerLevel lv, Marker m) {
		for (Entity e : lv.getEntities((Entity) null, new AABB(m.x - 2, m.y - 2, m.z - 2, m.x + 3, m.y + 16, m.z + 3), x -> m.id.equals(markerId(x)))) e.discard();
	}

	private static void withdraw(MinecraftServer server, Marker m) {
		Hooks.EncounterResolver res = Hooks.encounters;
		if (res != null && m.ticket != null) res.cancel(m.ticket);
		ServerLevel lv = server.overworld();
		if (m.placed && lv.hasChunk(m.x >> 4, m.z >> 4)) unstand(lv, m);
		if (LOG) MyriadThunder.LOGGER.info("[director] {} {} withdrawn", m.kind, m.id);
	}

	/** Entities near a player that no longer stand for anything (their marker ran out while their chunk was away) are taken down. */
	private static void sweep(WorldData d, ServerPlayer p) {
		ServerLevel lv = p.level();
		if (lv.dimension() != Level.OVERWORLD) return;
		Set<String> live = new HashSet<>();
		for (State s : d.director.values()) for (Marker m : s.live) live.add(m.id);
		for (Marker m : d.wars) live.add(m.id);
		for (Entity e : lv.getEntities((Entity) null, p.getBoundingBox().inflate(140, 80, 140), x -> x.entityTags().contains(TAG))) {
			String id = markerId(e);
			if (id == null || !live.contains(id)) e.discard();
		}
	}

	/* ------------------------------------------------------------------ for the encounter resolver and commands */

	/** The player answered a marker (by its id or its ticket), or it is to be taken away: what stood there goes and the place in the cap is free. */
	public static boolean done(ServerPlayer p, String idOrTicket) {
		WorldData d = WorldData.get(p.level().getServer());
		State st = d.director.get(p.getStringUUID());
		Marker m = st == null ? null : DirectorCore.done(st, idOrTicket);
		if (m == null) return false;
		ServerLevel lv = p.level().getServer().overworld();
		if (m.placed && lv.hasChunk(m.x >> 4, m.z >> 4)) unstand(lv, m);
		d.touch();
		return true;
	}

	/**
	 * Raise an encounter of a kind for a player now, for an operator command and for tests. It is outside the
	 * pacing: no roll is spent and the cap is not counted, but it is a live marker like any other. Null if no
	 * ground was found near the player.
	 */
	public static Marker force(ServerPlayer p, EncounterKind kind, boolean carries) {
		MinecraftServer server = p.level().getServer();
		WorldData d = WorldData.get(server);
		State st = state(d, p);
		long now = server.overworld().getGameTime();
		Cultivator c = ServerLogic.get(p);
		Marker m = new Marker();
		m.kind = kind.name();
		m.tier = context(p, c, d).tier();
		m.sect = kind == EncounterKind.BODY_TRIAL ? "ironmountain" : kind == EncounterKind.SECT_WAR && c.sect != null ? rival(c.sect) : null;
		m.seed = (DirectorCore.mix(d.seed, pid(p.getUUID()), now * 16 + kind.ordinal(), 31 + st.live.size()) & ~1L) | (carries ? 1 : 0);
		m.id = Long.toHexString(pid(p.getUUID())) + "-f" + now + "-" + kind.ordinal() + "-" + st.live.size();
		for (int t = 0; t < 4; t++) { m.tries = t; if (stand(server, d, p, st, m, now)) return m.placed && st.live.contains(m) ? m : null; }
		return null;
	}

	/** What is waiting to be placed for a player (rolled, no ground yet), or null. The Divination mechanic shows it. */
	public static Marker pending(ServerPlayer p) {
		WorldData d = WorldData.peek();
		State st = d == null ? null : d.director.get(p.getStringUUID());
		return st == null ? null : st.pending;
	}

	/** Drop what is waiting to be placed (the Divination mechanic's "skip"). The roll stays spent. */
	public static boolean skip(ServerPlayer p) {
		WorldData d = WorldData.peek();
		State st = d == null ? null : d.director.get(p.getStringUUID());
		if (st == null || st.pending == null) return false;
		st.pending = null;
		d.touch();
		return true;
	}

	/** One line about a player's standing with the Director, for a debug command. */
	public static String describe(ServerPlayer p) {
		WorldData d = WorldData.get(p.level().getServer());
		State st = d.director.get(p.getStringUUID());
		if (st == null) return "The Director has not looked at you yet.";
		long now = p.level().getServer().overworld().getGameTime();
		Cultivator c = ServerLogic.get(p);
		Context ctx = context(p, c, d);
		return String.format(java.util.Locale.ROOT, "rolls %d, events %d (%d carried a method or scroll, %d since the last), live %d, waiting %s, heat here %.2f, chance a look %.4f",
			st.counter, st.events, st.carried, st.pity, st.live.size(), st.pending == null ? "none" : st.pending.kind, DirectorCore.heat(st, ctx.cell(), now), DirectorCore.hazard(st, ctx, now));
	}

	/* ------------------------------------------------------------------ sect wars */

	static String rival(String sect) {
		for (Data.Sect s : Data.SECTS) if (s.id().equals(sect)) return s.rival();
		return null;
	}

	/**
	 * Skirmishes between rival sects. Each feud has a time its next skirmish falls due, kept in the world's save.
	 * When it is due and a player is within 300 blocks of a camp of either sect, the other sect's disciples come:
	 * a marker for that player, a request to the rival spawner, five minutes, and then the field is cleared.
	 */
	static void wars(MinecraftServer server, WorldData d, long now) {
		ServerLevel lv = server.overworld();
		// the end of a skirmish: whatever was spawned for it goes
		for (java.util.Iterator<Marker> it = d.wars.iterator(); it.hasNext();) {
			Marker w = it.next();
			if (w.expires > now) continue;
			boolean loaded = lv.hasChunk(w.x >> 4, w.z >> 4);
			if (w.judged == 0 && w.expires > 0) {
				// 2.4.15: raiders still standing at the end, or nobody left there to fight them, get through to the sect
				w.judged = 1;
				d.touch();
				int left = loaded ? lv.getEntities((Entity) null, new AABB(w.x - 96, w.y - 48, w.z - 96, w.x + 96, w.y + 48, w.z + 96), x -> x.isAlive() && x.entityTags().contains(WAR_TAG)).size() : 1;
				if (left > 0) SectResources.raidThrough(server, d, w.sect, w.id);
			}
			if (!loaded) { if (now - w.expires > DirectorCore.DAY) { it.remove(); d.touch(); } continue; }   // cleared when someone next comes by
			for (Entity e : lv.getEntities((Entity) null, new AABB(w.x - 96, w.y - 48, w.z - 96, w.x + 96, w.y + 48, w.z + 96), x -> x.entityTags().contains(WAR_TAG))) e.discard();
			unstand(lv, w);
			it.remove();
			d.touch();
		}
		long clock = lv.getOverworldClockTime(), today = Schedule.day(clock), tod = Math.floorMod(clock, 24000L);
		List<ServerPlayer> players = new ArrayList<>();
		for (ServerPlayer p : ServerLogic.players(server)) if (p.level() == lv && p.isAlive() && !p.isSpectator() && ServerLogic.get(p).created) players.add(p);
		Set<String> seen = new HashSet<>();
		// the feuds: every sworn rival pair, and (2.4.14) every pair at war, whose skirmishes come at least daily
		List<String[]> feuds = new ArrayList<>();
		for (Data.Sect S : Data.SECTS) if (S.rival() != null) feuds.add(new String[]{S.id(), S.rival()});
		Set<String> atWar = new HashSet<>();
		for (com.myriadthunder.core.Relations.War war : d.sectWars) { feuds.add(new String[]{war.a, war.b}); atWar.add(DirectorCore.pair(war.a, war.b)); }
		for (String[] F : feuds) {
			String sa = F[0], sb = F[1];
			String pair = DirectorCore.pair(sa, sb);
			if (!seen.add(pair)) continue;
			long[] sk = d.skirmish.get(pair);
			if (sk == null) { sk = new long[]{0, DirectorCore.nextSkirmish(d.seed, pair, 0, now)}; d.skirmish.put(pair, sk); d.touch(); }
			boolean war = atWar.contains(pair);
			if (players.isEmpty()) continue;
			if (war) {
				// 2.4.14b (Fable, handoff 33): a pair at war fights once in each clock day of the war, from the day it was
				// declared, at a seeded hour; the clock, not game ticks, since a night's sleep moves only the clock
				Long last = d.warDay == null ? null : d.warDay.get(pair);
				long hour = 1000 + (long) (DirectorCore.rnd(d.seed, pair.hashCode(), today, 15) * 10500);   // before the first hour a player may sleep (Fable)
				if ((last != null && last >= today) || tod < hour) continue;
			} else if (now < sk[1]) continue;
			raise:
			for (WorldData.Site camp : d.sites) {
				if (!camp.kind.equals("camp") || camp.sect == null || !(camp.sect.equals(sa) || camp.sect.equals(sb))) continue;
				if (busy(d, camp, now)) continue;
				for (ServerPlayer p : players) {
					if (camp.dist(p.getX(), p.getZ()) > 300) continue;
					if (liveNear(d, p.getX(), p.getZ(), 400, now, "siege-")) continue;   // a siege at their gate is enough for one player
					Cultivator c = ServerLogic.get(p);
					boolean member = c.sect != null && (c.sect.equals(sa) || c.sect.equals(sb));
					String raiders = camp.sect.equals(sa) ? sb : sa;
					// an outsider sees one feud's skirmish in two; a member of either sect sees them all, and the next comes a day sooner
					if (member || DirectorCore.rnd(d.seed, pair.hashCode(), sk[0], 13) < 0.5) skirmish(server, d, lv, p, c, camp, raiders, pair, sk[0], now);
					sk[0]++;
					sk[1] = DirectorCore.nextSkirmish(d.seed, pair, sk[0], now) - (member ? DirectorCore.DAY : 0);
					if (war) { if (d.warDay == null) d.warDay = new java.util.HashMap<>(); d.warDay.put(pair, today); }
					QUIET.put(camp.id, now + 2L * WAR_LIFE);
					d.touch();
					break raise;
				}
			}
		}
		if (!players.isEmpty()) sieges(server, d, lv, players, now, today, tod);
	}

	/**
	 * 2.4.16: a siege comes to the besieged sect's own gate once in each clock day of the war, at a seeded hour, when
	 * one of its members is within 300 blocks of the sect. The raiders gather outside the sect's main gate.
	 */
	static void sieges(MinecraftServer server, WorldData d, ServerLevel lv, List<ServerPlayer> players, long now, long today, long tod) {
		for (com.myriadthunder.core.Relations.War war : d.sectWars) {
			if (war.siege == null) continue;
			String pair = DirectorCore.pair(war.a, war.b);
			Long last = d.siegeDay == null ? null : d.siegeDay.get(pair);
			long hour = 1000 + (long) (DirectorCore.rnd(d.seed, pair.hashCode(), today, 16) * 10500);
			if ((last != null && last >= today) || tod < hour) continue;
			WorldData.Site home = Sites.homeOf(d, war.siege);
			if (home == null) continue;
			Long q = QUIET.get("siege:" + home.id);
			if (q != null && now < q) continue;
			String raiders = war.foe(war.siege);
			for (ServerPlayer p : players) {
				Cultivator c = ServerLogic.get(p);
				if (!war.siege.equals(c.sect) || home.dist(p.getX(), p.getZ()) > 300 + Math.max(home.x1 - home.x0, home.z1 - home.z0) / 2) continue;
				// one raid on a player at a time: not while a camp's skirmish is under way near them (Fable, handoff 44)
				if (liveNear(d, p.getX(), p.getZ(), 400, now, null)) continue;
				int[] g = mainGate(home);
				if (g == null) break;
				// out from the gate, past the sect's own land (its fields and plots reach beyond the wall)
				double ox = g[0] - g[2], oz = g[1] - g[3], len = Math.max(1, Math.sqrt(ox * ox + oz * oz));
				int cx = g[0], cz = g[1];
				for (int r = 16; r <= 160; r += 4) {
					cx = g[0] + (int) Math.round(ox / len * r); cz = g[1] + (int) Math.round(oz / len * r);
					if (open(d, home, cx, cz)) break;
				}
				// the day is spent only when the raiders came; until then the next look tries again (the ground may not be loaded yet)
				if (raise(server, d, lv, p, c, cx, cz, home.y, 0, 16, raiders, war.siege, "siege-", pair, today, now, "Disciples of the %s are storming the gate %s!", home)) {
					if (d.siegeDay == null) d.siegeDay = new java.util.HashMap<>();
					d.siegeDay.put(pair, today);
					QUIET.put("siege:" + home.id, now + 2L * WAR_LIFE);
					d.touch();
				} else if (LOG) MyriadThunder.LOGGER.info("[director] siege {}: no ground near {} {} (gate {} {})", pair, cx, cz, g[0], g[1]);
				break;
			}
		}
	}

	/** Tests: bring today's siege now, whatever the hour, and return the id of the marker raised (or null). */
	public static String siegeNow(MinecraftServer server) {
		WorldData d = WorldData.get(server);
		ServerLevel lv = server.overworld();
		if (d.siegeDay != null) d.siegeDay.clear();
		QUIET.keySet().removeIf(k -> k.startsWith("siege:"));
		int before = d.wars.size();
		List<ServerPlayer> players = new ArrayList<>(ServerLogic.players(server));
		long clock = lv.getOverworldClockTime();
		sieges(server, d, lv, players, lv.getGameTime(), Schedule.day(clock), 24000);
		return d.wars.size() > before ? d.wars.get(d.wars.size() - 1).id : null;
	}

	/** The gate that leads out of a sect, and the sect's middle: {gate x, gate z, middle x, middle z}, or null while its plot is not at hand. Kept per site (Fable, handoff 44: never scan). */
	public static int[] mainGate(WorldData.Site s) {
		String key = s.id + ":" + s.seed;
		int[] g = GATES.get(key);
		if (g != null) return g;
		if (!Sites.ready(s)) return null;
		if (Sites.plotted(s)) {
			BlueprintPlot p = BlueprintSect.plotSoon(s);
			if (p == null) return null;
			for (BlueprintPlot.Gate gt : p.gates) if (gt.from() < 0) { int[] w = BlueprintSect.world(s, gt.x(), gt.z()); g = new int[]{w[0], w[1], s.x, s.z}; break; }
		} else g = new int[]{s.x, s.z - SectPlan.HEART_Z + SectPlan.WZ1, s.x, s.z};   // the first plans: the one gate, south of the heart
		if (g != null) GATES.put(key, g);
		return g;
	}

	static final Map<String, int[]> GATES = new ConcurrentHashMap<>();

	/** A skirmish under way within r blocks (of one kind, if prefix is given). */
	static boolean liveNear(WorldData d, double x, double z, double r, long now, String prefix) {
		for (Marker m : d.wars) if (now < m.expires && (prefix == null || m.id.startsWith(prefix)) && (m.x - x) * (m.x - x) + (m.z - z) * (m.z - z) <= r * r) return true;
		return false;
	}

	/** Camps that have just had a skirmish: no other raid there until the first's five minutes and five more have passed (Fable, handoff 33). */
	static final Map<String, Long> QUIET = new ConcurrentHashMap<>();

	/** Is a raid under way at this camp, or only just over? */
	static boolean busy(WorldData d, WorldData.Site camp, long now) {
		Long q = QUIET.get(camp.id);
		if (q != null && now < q) return true;
		for (Marker m : d.wars) if (now < m.expires + WAR_LIFE && Math.abs(m.x - camp.x) <= 96 && Math.abs(m.z - camp.z) <= 96) return true;
		return false;
	}

	private static void skirmish(MinecraftServer server, WorldData d, ServerLevel lv, ServerPlayer p, Cultivator c, WorldData.Site camp, String raiders, String pair, long n, long now) {
		raise(server, d, lv, p, c, camp.x, camp.z, camp.y, 40, 90, raiders, camp.sect, "war-", pair, n, now, "Disciples of the %s are raiding the camp %s.", null);
	}

	/** Raise a skirmish: a marker, raiders of one sect sent against another, five minutes. Its id is the prefix, the pair and n. */
	private static boolean raise(MinecraftServer server, WorldData d, ServerLevel lv, ServerPlayer p, Cultivator c, int cx, int cz, int cy, int lo, int hi, String raiders, String against, String prefix, String pair, long n, long now, String line, WorldData.Site own) {
		long seed = DirectorCore.mix(d.seed, pair.hashCode(), n, prefix.equals("war-") ? 14 : 17);
		int[] at = null;
		for (int t = 0; t < 3 && at == null; t++) at = ground(lv, d, cx, cz, cy, lo, hi, seed, t, own);
		if (at == null) return false;
		Context ctx = context(p, c, d);
		Marker w = new Marker();
		w.kind = EncounterKind.SECT_WAR.name();
		w.sect = raiders; w.tier = ctx.tier(); w.seed = seed & ~1L;
		w.id = prefix + Integer.toHexString(pair.hashCode()) + "-" + n;
		w.placed = true; w.dim = lv.dimension().identifier().toString();
		w.x = at[0]; w.y = at[1]; w.z = at[2]; w.expires = now + WAR_LIFE;
		d.wars.add(w);
		d.touch();
		int count = DirectorCore.skirmishSize(d.seed, pair, n, ctx.tier()), came = 0;
		Hooks.RivalSpawner sp = Hooks.rivals;
		if (sp != null) came = sp.spawn(new Hooks.RivalSpawnRequest(p.getUUID(), raiders, against, count, Rules.derive(c).tau, w.dim, at[0] + 0.5, at[1], at[2] + 0.5));
		Hooks.EncounterResolver res = Hooks.encounters;
		if (res != null) {
			Hooks.EncounterTicket t = res.request(new Hooks.EncounterRequest(p.getUUID(), EncounterKind.SECT_WAR, w.seed, w.tier, raiders, w.dim, at[0] + 0.5, at[1], at[2] + 0.5));
			if (t != null && t.accepted()) w.ticket = t.id();
		}
		prop(lv, w);
		String name = raiders;
		for (Data.Sect s : Data.SECTS) if (s.id().equals(raiders)) name = s.name();
		ServerLogic.say(p, String.format(java.util.Locale.ROOT, line, name, paces(p, at)));
		if (LOG) MyriadThunder.LOGGER.info("[director] {}{} no. {}: {} raid {} at {} {} {}, {} asked for, {} came", prefix, pair, n, raiders, against, at[0], at[1], at[2], count, came);
		return true;
	}

	/* ------------------------------------------------------------------ a test in the world */

	private static int standing(ServerLevel lv, ServerPlayer p) {
		return lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x.entityTags().contains(TAG)).size();
	}

	/**
	 * Try the Director on a player in a real world (the client test calls it; MT_TEST=director): every kind is
	 * raised, answered or left to run out, and eleven hours of looks are played against a state of their own, so
	 * that the player's own standing is as it was afterwards. Returns what happened, a line each; a line that
	 * starts with FAIL is a promise broken.
	 */
	public static List<String> selfTest(ServerPlayer p) {
		List<String> out = new ArrayList<>();
		MinecraftServer server = p.level().getServer();
		ServerLevel lv = server.overworld();
		WorldData d = WorldData.get(server);
		long now = lv.getGameTime();
		State own = d.director.remove(p.getStringUUID());
		try {
			// 1. every kind stands at a place of its own; one is answered, the rest run out
			State st = state(d, p);
			int stood = 0, want = 0;
			Marker firstM = null;
			for (EncounterKind k : EncounterKind.values()) {
				if (k == EncounterKind.SECT_WAR) continue;
				Marker m = force(p, k, k == EncounterKind.ELDER_LEGACY);
				if (m != null) { stood++; want += entities(k); if (firstM == null) firstM = m; }
			}
			out.add((stood == 6 ? "ok" : "FAIL") + ": " + stood + " of 6 kinds found ground and stand as markers");
			int ents = standing(lv, p);
			out.add((ents == want ? "ok" : "FAIL") + ": " + ents + " entities stand for " + stood + " encounters (" + want + " expected: the pieces of each, two motes and a click box)");
			int close = 0, told = 0;
			for (Marker m : st.live) if (Math.hypot(m.x + 0.5 - p.getX(), m.z + 0.5 - p.getZ()) <= NEAR) close++;
			near(d, p); near(d, p);
			for (Marker m : st.live) told += m.told;
			out.add((told == close ? "ok" : "FAIL") + ": " + close + " of them lie within " + NEAR + " blocks, and the player was told so of " + told + ", once each");
			if (firstM != null) {
				boolean ok = done(p, firstM.id) && standing(lv, p) == want - entities(firstM.kind());
				out.add((ok ? "ok" : "FAIL") + ": an answered encounter is taken away with all that stood there");
			}
			// 1b. the click (2.4.32): right-clicking the click box opens an encounter, pays, and leaves a spent ruin that cannot be claimed again
			out.addAll(clickTest(lv, p, st));
			look(server, d, p, now + DirectorCore.LIFE + 1);
			int left = standing(lv, p);
			out.add((left <= 10 && st.live.size() <= 1 ? "ok" : "FAIL") + ": after ten minutes the markers have run out (" + st.live.size() + " live, " + left + " entities; the look itself may raise one)");
			for (Marker m : new ArrayList<>(st.live)) done(p, m.id);
			st.pending = null;
			// 2. eleven hours of looks at this player, here, with nothing answered
			d.director.put(p.getStringUUID(), st = new State());
			long t0 = System.nanoTime(), base = now + 10L * DirectorCore.LIFE;
			int n = 2000, most = 0, worstAt = 0;
			long[] took = new long[n];
			boolean worstStood = false;
			for (int i = 0; i < n; i++) {
				long a = System.nanoTime();
				int ev = st.events;
				look(server, d, p, base + (long) i * DirectorCore.EVERY);
				took[i] = System.nanoTime() - a;
				if (took[i] > took[worstAt]) { worstAt = i; worstStood = st.events != ev; }
				most = Math.max(most, st.live.size());
			}
			double mean = (System.nanoTime() - t0) / 1000.0 / n, worst = took[worstAt] / 1000.0;
			java.util.Arrays.sort(took);
			out.add(String.format(java.util.Locale.ROOT, "%s: %d looks (11 hours standing still): mean %.1f us, 99 in 100 under %.1f us, worst %.1f us (look %d, %s); %d events, %d carried a method or scroll, most markers at once %d",
				mean < 500 && most <= DirectorCore.MAX_LIVE ? "ok" : "FAIL", n, mean, took[n * 99 / 100] / 1000.0, worst, worstAt, worstStood ? "which stood a marker" : "no marker stood", st.events, st.carried, most));
			for (Marker m : new ArrayList<>(st.live)) done(p, m.id);
			sweep(d, p);
			int after = standing(lv, p);
			out.add((after == 0 ? "ok" : "FAIL") + ": " + after + " marker entities left when all is cleared");
			// 3. a skirmish at the nearest camp, if the player stands within 300 blocks of one
			WorldData.Site camp = null;
			for (WorldData.Site s : d.sites) if (s.kind.equals("camp") && s.sect != null && rival(s.sect) != null && s.dist(p.getX(), p.getZ()) < 300) camp = s;
			if (camp == null) out.add("skipped: no camp of a sect with a rival within 300 blocks, so no skirmish was tried");
			else {
				String pair = DirectorCore.pair(camp.sect, rival(camp.sect));
				long[] keep = d.skirmish.get(pair);
				int tries = 0;
				// an outsider sees one skirmish in two: take the feud forward until one is raised
				QUIET.remove(camp.id);
				while (d.wars.isEmpty() && tries++ < 12) { d.skirmish.put(pair, new long[]{keep == null ? tries : keep[0] + tries, now}); wars(server, d, now); }
				boolean raised = !d.wars.isEmpty();
				out.add((raised ? "ok" : "FAIL") + ": a skirmish of " + pair + " was raised at " + camp.id + (raised ? " (" + d.wars.get(0).sect + " raiding, at " + d.wars.get(0).x + " " + d.wars.get(0).y + " " + d.wars.get(0).z + ")" : ""));
				long next = d.skirmish.get(pair)[1];
				out.add((next >= now + DirectorCore.DAY ? "ok" : "FAIL") + ": the next falls due " + (next - now) / (double) DirectorCore.DAY + " days on");
				wars(server, d, now + WAR_LIFE + 1);
				out.add((d.wars.isEmpty() && standing(lv, p) == 0 ? "ok" : "FAIL") + ": after five minutes the field is cleared");
				if (keep == null) d.skirmish.remove(pair); else d.skirmish.put(pair, keep);
			}
		} finally {
			if (own == null) d.director.remove(p.getStringUUID()); else d.director.put(p.getStringUUID(), own);
			d.touch();
		}
		return out;
	}

	private static int spentStanding(ServerLevel lv, ServerPlayer p) {
		return lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x.entityTags().contains(SPENT)).size();
	}

	private static Interaction clickBox(ServerLevel lv, ServerPlayer p, String tag) {
		for (Entity e : lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x.entityTags().contains(tag))) if (e instanceof Interaction i) return i;
		return null;
	}

	private static int crystals(ServerPlayer p) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			for (net.minecraft.world.item.Item it : com.myriadthunder.Wares.CRYSTAL_ITEM) if (s.is(it)) n += s.getCount();
		}
		return n;
	}

	/**
	 * The player right-clicks the click box of a plain cave abode (no method with it, so it pays crystals). It must
	 * answer, pay, free the marker, leave the ruin of the right size, and say "spent" to a second click without paying again.
	 */
	private static List<String> clickTest(ServerLevel lv, ServerPlayer p, State st) {
		List<String> out = new ArrayList<>();
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { out.add("skipped: the player has not begun, so no click was tried"); return out; }
		Marker cave = force(p, EncounterKind.CAVE_ABODE, false);
		if (cave == null) { out.add("skipped: no ground for a cave abode, so no click was tried"); return out; }
		Interaction box = clickBox(lv, p, TAG + ":" + cave.id);
		if (box == null) { out.add("FAIL: a marker stands with no click box"); return out; }
		boolean resolver = Hooks.encounters != null;
		out.add((resolver ? "ok" : "FAIL") + ": the encounter resolver is set (Hooks.encounters)");
		int before = crystals(p), standing = standing(lv, p), liveBefore = st.live.size();
		net.minecraft.world.InteractionResult r = Encounters.useEntity(p, lv, net.minecraft.world.InteractionHand.MAIN_HAND, box, null);
		boolean answered = r == net.minecraft.world.InteractionResult.SUCCESS;
		int paid = crystals(p) - before;
		out.add((answered && paid >= 2 ? "ok" : "FAIL") + ": a right-click on a plain cave abode answered and paid " + paid + " qi crystals");
		boolean freed = st.live.size() == liveBefore - 1 && DirectorCore.done(st, cave.id) == null;
		out.add((freed ? "ok" : "FAIL") + ": the claimed marker left the list, so its place in the cap is free");
		int spent = spentStanding(lv, p);
		out.add((spent == ruinEntities(EncounterKind.CAVE_ABODE) && standing(lv, p) == standing - entities(EncounterKind.CAVE_ABODE) ? "ok" : "FAIL")
			+ ": what stood there went down to a spent ruin of " + spent + " entities (" + ruinEntities(EncounterKind.CAVE_ABODE) + " expected) and is no longer a marker");
		Interaction ruinBox = clickBox(lv, p, SPENT + ":" + cave.id);
		int again = crystals(p);
		net.minecraft.world.InteractionResult r2 = ruinBox == null ? null : Encounters.useEntity(p, lv, net.minecraft.world.InteractionHand.MAIN_HAND, ruinBox, null);
		out.add((r2 == net.minecraft.world.InteractionResult.SUCCESS && crystals(p) == again ? "ok" : "FAIL") + ": a second click on the ruin answers and pays nothing");
		// every other kind that pays at once, with something carried: opened and claimed in the same way
		for (EncounterKind k : new EncounterKind[]{EncounterKind.ELDER_LEGACY, EncounterKind.JADE_SLIP, EncounterKind.HEAVEN_DEFYING}) {
			Marker m = force(p, k, true);
			Interaction b = m == null ? null : clickBox(lv, p, TAG + ":" + m.id);
			if (b == null) { out.add("skipped: no ground for a " + k.id() + ", so no click was tried"); continue; }
			Encounters.useEntity(p, lv, net.minecraft.world.InteractionHand.MAIN_HAND, b, null);
			boolean gone = DirectorCore.done(st, m.id) == null && clickBox(lv, p, TAG + ":" + m.id) == null && clickBox(lv, p, SPENT + ":" + m.id) != null;
			out.add((gone ? "ok" : "FAIL") + ": a right-click on " + k.id() + " opened it and left a spent ruin");
		}
		// the two trials start a bout and stay until it is won or lost; a sect war's standard only speaks
		for (EncounterKind k : new EncounterKind[]{EncounterKind.INHERITANCE_TRIAL, EncounterKind.BODY_TRIAL}) {
			Marker m = force(p, k, false);
			Interaction b = m == null ? null : clickBox(lv, p, TAG + ":" + m.id);
			if (b == null) { out.add("skipped: no ground for a " + k.id() + ", so no click was tried"); continue; }
			int mobs = lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x instanceof net.minecraft.world.entity.Mob mb && mb.getCustomName() != null).size();
			Encounters.useEntity(p, lv, net.minecraft.world.InteractionHand.MAIN_HAND, b, null);
			int now = lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x instanceof net.minecraft.world.entity.Mob mb && mb.getCustomName() != null).size();
			boolean stays = clickBox(lv, p, TAG + ":" + m.id) != null;
			// a Body Trial is for Iron Mountain disciples: anyone else is told so and the thing stays
			boolean bout = now > mobs;
			out.add(((k == EncounterKind.BODY_TRIAL ? stays : bout && stays) ? "ok" : "FAIL") + ": a right-click on " + k.id() + (bout ? " raised a guardian and the place stays until the bout ends" : " was refused or waits, and the place stays"));
			com.myriadthunder.Gates.abort(p);
			for (Entity e : lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x instanceof net.minecraft.world.entity.Mob mb && mb.getCustomName() != null && mb.entityTags().isEmpty() && "Stele Guardian".equals(mb.getCustomName().getString()))) e.discard();
			done(p, m.id);
		}
		for (Entity e : lv.getEntities((Entity) null, p.getBoundingBox().inflate(160, 100, 160), x -> x.entityTags().contains(SPENT))) e.discard();
		return out;
	}

	/** Forget what is not kept in the save (when the server stops). */
	static void clear() { QUIET.clear(); serverNow = null; looks = 0; lookNanos = 0; worstNanos = 0; }
}
