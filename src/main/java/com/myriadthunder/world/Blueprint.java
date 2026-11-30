package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A place the mod builds, drawn in memory before any of it touches the world: the ground it levels, every block
 * of its halls and walls, the parts it is divided into, and where its people stand. It is worked out afresh from
 * the site's seed whenever it is needed, and laid into the world one chunk at a time as chunks load.
 *
 * Coordinates are local: +x east, +z south, y 0 the first air above the levelled ground.
 *
 * Version 2 of the toolkit (Myriad Thunder 2.1) keeps every call the 2.0.0 plans make and draws them block for
 * block as before. What changed underneath: blocks are held in flat arrays a chunk section at a time instead of
 * hash maps; a chunk is laid by a {@link Job} that works in slices under a {@link Budget}, so a heavy chunk is
 * spread over several ticks; a plan never reads the world, so it can be drawn on another thread; and a cell can
 * carry a flag (soft, anchor, dry) that the job honours. The larger shapes (terrain, spires, islands, domes,
 * trees, falls, roofs, scatter, lighting) live in the Blueprint* classes beside this one and draw through a
 * {@link BlueprintKit.Frame}.
 */
public final class Blueprint {
	public static final short NONE = Short.MIN_VALUE;
	/** Ground that keeps the land's own height: only its surface block is changed. */
	public static final short DRAPE = Short.MIN_VALUE + 1;
	public static final int MARGIN = 8;
	static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/** What a cell holds: a block (index + 1 into the plan's list of states) and three flags. Zero: untouched. */
	static final int IDX = 0x1FFF;
	/** Soft: laid only where the world has nothing firm (mist, cloud, vines, plantings). */
	static final int SOFT = 0x2000;
	/** Anchor: carried on downwards until it meets firm ground (piers, stilts, roots). */
	static final int ANCHOR = 0x4000;
	/** Dry: a cell that must never touch water while its neighbours are still unbuilt (the inside of a dome). */
	static final int DRY = 0x8000;
	static final int SEC_MIN = -4, SEC_N = 24;
	/** A plan larger than this is cut short and reported: no plan may stall or exhaust the server. */
	public static final int MAX_CELLS = 12_000_000;

	/** The look of a place: roof tiles, pillars, walls. */
	public record Pal(Block rs, Block rslab, Block rfull, BlockState pillar, BlockState wall, BlockState base, BlockState floor, BlockState beam, Block fence, DyeColor accent) {}

	/** Something that is not a block: a chest to fill, a villager to settle. World coordinates. */
	public record Extra(int x, int y, int z, String kind) {}

	/** What lies under a levelled surface, down to firm ground: bands of rock, say, for a cliff. */
	public interface Strata {
		/** depth: 1 just under the surface block, growing downwards. */
		BlockState at(int wx, int wy, int wz, int depth);
	}

	/** One chunk's share of the blocks. */
	static final class Col {
		final short[][] secs = new short[SEC_N][];
		final short[] uni = new short[SEC_N];     // a section that is one value throughout (set by finish)
		int cells;
		boolean dry;
	}

	public final int ox, oy, oz;            // the world position of local (0, 0, 0)
	public final int fx0, fz0, fx1, fz1;    // the footprint (local)
	final int x0, z0, w, d;
	final short[] gh;
	final byte[] top;
	final byte[] under;                     // which strata lie under a column (0: earth and stone, as in 2.0.0)
	short[] ceil;                           // 2.4.50: under the land, the height (local) up to which a levelled column is cut; the rock above stays (null or NONE: to the sky)
	short[] easeH;                          // skirts inside the footprint: the height eased from, and how far (in 16ths)
	byte[] easeF;
	final List<BlockState> pal = new ArrayList<>();
	final List<Strata> strata = new ArrayList<>();
	final int cx0, cz0, cw, cd;
	final Col[] cols;
	final List<BlockState> states = new ArrayList<>();
	private final Reference2IntOpenHashMap<BlockState> stateIdx = new Reference2IntOpenHashMap<>();
	private BlockState lastState;
	private int lastIdx;
	private final LongArrayList flagged = new LongArrayList();   // soft and anchor cells, looked at again by finish
	final Long2ObjectOpenHashMap<List<Extra>> extras = new Long2ObjectOpenHashMap<>();
	public final List<WorldData.Zone> zones = new ArrayList<>();
	public final Map<String, List<int[]>> posts = new HashMap<>();
	public final Random rand;
	public final long seed;
	/** Set to draw every roof (halls, gates, pagodas) with curved eaves. Null: the 2.0.0 roof. */
	public BlueprintRoofs.Style roofs;
	/** The plan generation (the site's planV). From 3 (2.4.8) on: sealed roofs, buildings by court, clear ways in. */
	public int v;
	/** 2.4.53: turn the land's own fluid beside levelled columns to stone (ward towns only; see Chunk.kerb). */
	public boolean kerb;
	/** The look of the piece being drawn ({@link BlueprintStyle#of}); null: the plain hall. */
	public BlueprintStyle.Look look;
	/** The id of the piece being drawn, for the audit. */
	public String drawing;
	/** Every building drawn by {@link #hall} (generation 3 and up), for the audit. */
	public final List<BlueprintStyle.Building> buildings = new ArrayList<>();
	/** Where each piece of a plot was drawn (first lot of an id), world coordinates: middle x, ground y, middle z, front corner x, z, a view of that corner x, z, a view of the way in x, z. */
	public final java.util.Map<String, int[]> placed = new java.util.LinkedHashMap<>();
	/** Ground kept clear in front of ways in: column (x, z) to the heights kept, packed low and high. */
	it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap clear;
	/** Things that were not drawn because they stood in front of a way in. */
	public int kept;
	int cells;
	boolean frozen, over;
	boolean[] solid, logged, connects, floods; // per state, filled in by finish
	/** Small things that stand on whatever ground a column turns out to have, by column index (see {@link #plant}). */
	it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<BlockState[]> plants;
	/** How many gaps in dry places finish had to close. A plan that draws its dry places properly has none. */
	public int plugged;
	int maxChunkCells;

	/** The generation of the plan being drawn on this thread (set by Sites.draw round a site's plan). */
	static final ThreadLocal<Integer> GEN = ThreadLocal.withInitial(() -> 0);
	/** The sect whose plan is being drawn on this thread, or null (set by Sites.draw; its large doors' style, 2.4.28). */
	static final ThreadLocal<String> SECT = new ThreadLocal<>();
	/** The sect this plan is for, or null. */
	public final String sect;

	public Blueprint(int ox, int oy, int oz, int fx0, int fz0, int fx1, int fz1, BlockState ground, long seed) {
		this.v = GEN.get();
		this.sect = SECT.get();
		this.ox = ox; this.oy = oy; this.oz = oz;
		this.fx0 = fx0; this.fz0 = fz0; this.fx1 = fx1; this.fz1 = fz1;
		this.x0 = fx0 - MARGIN; this.z0 = fz0 - MARGIN;
		this.w = fx1 - fx0 + 1 + 2 * MARGIN; this.d = fz1 - fz0 + 1 + 2 * MARGIN;
		this.gh = new short[w * d];
		this.top = new byte[w * d];
		this.under = new byte[w * d];
		java.util.Arrays.fill(gh, NONE);
		this.seed = seed;
		this.rand = new Random(seed);
		this.cx0 = (ox + x0) >> 4; this.cz0 = (oz + z0) >> 4;
		this.cw = ((ox + x0 + w - 1) >> 4) - cx0 + 1; this.cd = ((oz + z0 + d - 1) >> 4) - cz0 + 1;
		this.cols = new Col[cw * cd];
		stateIdx.defaultReturnValue(-1);
		if (ground != null) ground(fx0, fz0, fx1, fz1, 0, ground);
	}

	/** A blueprint that levels nothing to begin with: the land is left as it is until something is drawn on it. */
	public static Blueprint wild(int ox, int oy, int oz, int fx0, int fz0, int fx1, int fz1, long seed) {
		return new Blueprint(ox, oy, oz, fx0, fz0, fx1, fz1, null, seed);
	}

	/* ------------------------------------------------------------------ the ground */

	boolean in(int x, int z) { return x >= fx0 && x <= fx1 && z >= fz0 && z <= fz1; }
	int idx(int x, int z) { return (x - x0) + (z - z0) * w; }

	byte palIdx(BlockState s) {
		int i = pal.indexOf(s);
		if (i < 0) {
			if (pal.size() >= 127) throw new IllegalStateException("A blueprint may use at most 127 kinds of ground surface");
			pal.add(s); i = pal.size() - 1;
		}
		return (byte) i;
	}

	/** Level a rectangle at a height and give it a surface. */
	public void ground(int ax, int az, int bx, int bz, int h, BlockState t) {
		byte p = palIdx(t);
		for (int z = Math.max(az, fz0); z <= Math.min(bz, fz1); z++) for (int x = Math.max(ax, fx0); x <= Math.min(bx, fx1); x++) {
			int i = idx(x, z);
			gh[i] = (short) h; top[i] = p;
		}
	}

	/** Only the surface, keeping whatever height is there. */
	public void pave(int ax, int az, int bx, int bz, BlockState t) {
		byte p = palIdx(t);
		for (int z = Math.max(az, fz0); z <= Math.min(bz, fz1); z++) for (int x = Math.max(ax, fx0); x <= Math.min(bx, fx1); x++) top[idx(x, z)] = p;
	}

	public int gh(int x, int z) {
		if (!in(x, z)) return 0;
		short g = gh[idx(x, z)];
		return g == NONE || g == DRAPE ? 0 : g;
	}

	/** True where the plan levels the ground (not where it leaves or only drapes the land). */
	public boolean levelled(int x, int z) {
		if (!in(x, z)) return false;
		short g = gh[idx(x, z)];
		return g != NONE && g != DRAPE;
	}

	/** Leave the land as it is over a rectangle (undo any levelling drawn so far). */
	public void leave(int ax, int az, int bx, int bz) {
		for (int z = Math.max(az, fz0); z <= Math.min(bz, fz1); z++) for (int x = Math.max(ax, fx0); x <= Math.min(bx, fx1); x++) gh[idx(x, z)] = NONE;
	}

	/** Keep the land's own height but change its surface block (a path over a meadow). */
	public void drape(int x, int z, BlockState t) {
		if (!in(x, z)) return;
		int i = idx(x, z);
		if (gh[i] == NONE || gh[i] == DRAPE) { gh[i] = DRAPE; top[i] = palIdx(t); }
		else top[i] = palIdx(t);
	}

	/** The surface block of a column the plan levels or drapes, or null where the land is left as it is. */
	public BlockState top(int x, int z) {
		if (!in(x, z)) return null;
		int i = idx(x, z);
		return gh[i] == NONE ? null : pal.get(top[i]);
	}

	/**
	 * Stand something small on the ground of a column, whatever height that turns out to be: a flower, a lantern on
	 * a post, a sapling of logs and leaves. On levelled ground it stands on the surface; on land the plan leaves or
	 * drapes it stands on the first firm block. It is laid only if the cells are free, and never on water. The
	 * blocks must not be firm ground themselves (stone, earth), or a second draw would stand them on the first.
	 */
	public void plant(int x, int z, BlockState... stack) {
		if (!in(x, z) || stack.length == 0) return;
		for (BlockState s : stack) if (firm(s)) throw new IllegalArgumentException("A planting must not be firm ground: " + s);
		if (plants == null) plants = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
		plants.put(idx(x, z), stack);
	}

	/** Level one column at a height, with a surface and, if wanted, strata under it (0: earth and stone). */
	public void column(int x, int z, int h, BlockState t, int strataId) {
		if (!in(x, z)) return;
		int i = idx(x, z);
		gh[i] = (short) h; top[i] = palIdx(t); under[i] = (byte) strataId;
	}

	/** 2.4.50: a column under the land (a sunken sect's courts): cut it only up to this height (local), and leave the rock above as its roof. */
	public void ceiling(int x, int z, int h) {
		if (!in(x, z)) return;
		if (ceil == null) { ceil = new short[w * d]; java.util.Arrays.fill(ceil, NONE); }
		ceil[idx(x, z)] = (short) h;
	}

	/** The height (local) a column is cut up to under the land, or NONE where it is open to the sky. */
	public int ceilingAt(int x, int z) { return ceil == null || !in(x, z) ? NONE : ceil[idx(x, z)]; }

	/** Change the surface block of a column already levelled by {@link #column}, keeping its height and strata (a trail inlaid in a way). */
	public void retop(int x, int z, BlockState t) {
		if (!in(x, z)) return;
		int i = idx(x, z);
		if (!levelled(x, z)) return;
		top[i] = palIdx(t);
	}

	/** Register strata for {@link #column}; returns the id to pass. */
	public int strata(Strata s) {
		int i = strata.indexOf(s);
		if (i < 0) {
			if (strata.size() >= 126) throw new IllegalStateException("A blueprint may use at most 126 kinds of strata");
			strata.add(s); i = strata.size() - 1;
		}
		return i + 1;
	}

	/** How many steps an eased column's fraction is kept in: 16, and from plan generation 19 (2.5.1.4) 64, so that a long gentle slope is not stepped. */
	int easeSteps() { return v >= TownWards.FIXES ? 64 : 16; }

	/** Ease a column that the plan leaves alone towards a levelled height: frac 0 is the height itself, 1 the land. */
	public void ease(int x, int z, int h, double frac) {
		if (!in(x, z)) return;
		int i = idx(x, z);
		if (gh[i] != NONE) return;
		if (easeH == null) { easeH = new short[w * d]; easeF = new byte[w * d]; }
		int q = easeSteps(), f = Math.max(1, Math.min(q - 1, (int) Math.round(frac * q)));
		if (easeF[i] == 0 || f < easeF[i]) { easeH[i] = (short) h; easeF[i] = (byte) f; }
	}

	/** A hill: rounded, a little rough, bare rock near the top. It only ever raises the ground. */
	public void mound(int cx, int cz, double rx, double rz, int h, BlockState soil, BlockState rock) {
		byte ps = palIdx(soil), pr = palIdx(rock);
		for (int z = (int) (cz - rz); z <= cz + rz; z++) for (int x = (int) (cx - rx); x <= cx + rx; x++) {
			if (!in(x, z)) continue;
			double dx = (x - cx) / rx, dz = (z - cz) / rz, f = 1 - dx * dx - dz * dz;
			if (f <= 0) continue;
			double rough = 0.8 * Math.sin(x * 0.37 + z * 0.11) + 0.8 * Math.cos(z * 0.29 - x * 0.13);
			int hh = (int) Math.round(h * Math.sqrt(f) * (0.55 + 0.45 * f) + rough * Math.min(1, f * 4));
			int i = idx(x, z);
			if (hh > gh[i]) { gh[i] = (short) hh; top[i] = hh > h * 0.62 ? pr : ps; }
		}
	}

	/* ------------------------------------------------------------------ blocks */

	private int stateIdx(BlockState s) {
		if (s == lastState) return lastIdx;
		int i = stateIdx.getInt(s);
		if (i < 0) {
			if (states.size() >= IDX - 1) throw new IllegalStateException("A blueprint may use at most " + (IDX - 1) + " block states");
			states.add(s); i = states.size() - 1;
			stateIdx.put(s, i);
		}
		lastState = s; lastIdx = i;
		return i;
	}

	Col col(int ccx, int ccz) {
		int i = (ccx - cx0) + (ccz - cz0) * cw;
		Col c = cols[i];
		if (c == null) c = cols[i] = new Col();
		return c;
	}

	Col colAt(int ccx, int ccz) {
		int ax = ccx - cx0, az = ccz - cz0;
		return ax < 0 || az < 0 || ax >= cw || az >= cd ? null : cols[ax + az * cw];
	}

	/**
	 * Put back what the game unpicked along one edge of a built chunk. A fence, wall, pane or stair on the edge of a
	 * chunk is laid joined to what the plan puts beside it in the next chunk. While that chunk is still land the game
	 * may look at the post again (water runs, a leaf falls, snow settles beside it) and unpick the join, and nothing
	 * joins it again when the next chunk is built. So when a chunk is built, the edge of each built neighbour that
	 * faces it is looked over: a post that is still the plan's block but no longer in the plan's shape is put back.
	 * Sixteen columns, and only cells the plan drew. (dx, dz) is where the chunk just built lies from this one.
	 * Returns how many were put back.
	 */
	int mend(ServerLevel lv, LevelChunk ch, int dx, int dz) {
		Col col = colAt(ch.getPos().x(), ch.getPos().z());
		if (col == null) return 0;
		int n = 0, bx = ch.getPos().x() << 4, bz = ch.getPos().z() << 4;
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int si = 0; si < SEC_N; si++) {
			short[] sec = col.secs[si];
			if (sec == null) continue;   // a section all of one block holds no posts
			for (int ly = 0; ly < 16; ly++) {
				int wy = ((si + SEC_MIN) << 4) | ly;
				if (wy < lv.getMinY() || wy > lv.getMaxY()) continue;
				for (int k = 0; k < 16; k++) {
					int lx = dx < 0 ? 0 : dx > 0 ? 15 : k, lz = dz < 0 ? 0 : dz > 0 ? 15 : k;
					int v = sec[(ly << 8) | (lz << 4) | lx] & 0xFFFF;
					if (v == 0) continue;
					BlockState s = states.get((v & IDX) - 1);
					Block bl = s.getBlock();
					if (!(bl instanceof CrossCollisionBlock || bl instanceof WallBlock || bl instanceof StairBlock || bl instanceof FenceGateBlock)) continue;
					if (SectBuild.claimedAt(bx + lx, wy, bz + lz)) continue;   // a player's own room or house (2.4.11) is theirs
					BlockState w = ch.getBlockState(m.set(bx + lx, wy, bz + lz));
					if (w == s || w.getBlock() != bl) continue;
					// whether it stands in water is the world's to say
					if (s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, w.getValue(BlockStateProperties.WATERLOGGED));
					if (w == s || ch.setBlockState(m, s, FLAGS) == null) continue;
					lv.getChunkSource().blockChanged(m);
					n++;
				}
			}
		}
		return n;
	}

	/** The raw cell at a world position (0: untouched). */
	int cellW(int wx, int wy, int wz) {
		Col c = colAt(wx >> 4, wz >> 4);
		int si = (wy >> 4) - SEC_MIN;
		if (c == null || si < 0 || si >= SEC_N) return 0;
		short[] sec = c.secs[si];
		return (sec == null ? c.uni[si] : sec[((wy & 15) << 8) | ((wz & 15) << 4) | (wx & 15)]) & 0xFFFF;
	}

	void put(int x, int y, int z, BlockState s, int flags) {
		if (x < x0 || z < z0 || x >= x0 + w || z >= z0 + d) return;
		if (clear != null && cleared(x, y, z) && BlueprintStyle.obstructs(s)) { kept++; return; }
		int wx = ox + x, wy = oy + y, wz = oz + z, si = (wy >> 4) - SEC_MIN;
		if (si < 0 || si >= SEC_N || over) return;
		if (frozen) throw new IllegalStateException("This blueprint is finished and can no longer be drawn on");
		Col c = col(wx >> 4, wz >> 4);
		short[] sec = c.secs[si];
		if (sec == null) sec = c.secs[si] = new short[4096];
		int i = ((wy & 15) << 8) | ((wz & 15) << 4) | (wx & 15);
		if (v >= 3 && sec[i] != 0 && s.is(BlockTags.LEAVES)) {
			// a canopy never eats the roof, wall or plinth it leans over (O51a)
			BlockState o = states.get((sec[i] & IDX) - 1);
			if (!o.isAir() && !o.canBeReplaced() && !o.is(BlockTags.LEAVES)) return;
		}
		if (sec[i] == 0) {
			c.cells++;
			if (++cells > MAX_CELLS) { over = true; MyriadThunder.LOGGER.error("A blueprint at {}, {} grew past {} blocks and was cut short", ox, oz, MAX_CELLS); return; }
		}
		// once dry, always dry: whatever is built in a dry place afterwards is part of it
		flags |= sec[i] & DRY;
		sec[i] = (short) ((stateIdx(s) + 1) | flags);
		if ((flags & DRY) != 0) c.dry = true;
		if ((flags & (SOFT | ANCHOR)) != 0) flagged.add(BlockPos.asLong(wx, wy, wz));
	}

	public void set(int x, int y, int z, BlockState s) { put(x, y, z, s, 0); }

	private static long colKey(int x, int z) { return ((long) x << 32) | (z & 0xFFFFFFFFL); }

	/** Is this cell in the ground kept clear before a way in? */
	public boolean cleared(int x, int y, int z) {
		if (clear == null) return false;
		long v = clear.getOrDefault(colKey(x, z), Long.MIN_VALUE);
		return v != Long.MIN_VALUE && y >= (int) (v >> 32) && y <= (int) v;
	}

	/**
	 * Keep a column clear from y0 to y1 of fences, rails, walls, leaves, trunks, crops and furniture: what is
	 * there now is taken out, and what is drawn there later is left out (see {@link BlueprintStyle#obstructs}).
	 */
	public void keepClear(int x, int z, int y0, int y1) {
		if (clear == null) clear = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
		long k = colKey(x, z), v = clear.getOrDefault(k, Long.MIN_VALUE);
		if (v != Long.MIN_VALUE) { y0 = Math.min(y0, (int) (v >> 32)); y1 = Math.max(y1, (int) v); }
		for (int y = y0; y <= y1; y++) { BlockState s = get(x, y, z); if (s != null && BlueprintStyle.obstructs(s)) { put(x, y, z, AIR, 0); kept++; } }
		clear.put(k, ((long) y0 << 32) | (y1 & 0xFFFFFFFFL));
	}

	/** Set a block only where nothing is planned yet, and lay it only where the world has nothing firm. */
	public void soft(int x, int y, int z, BlockState s) {
		if (cellW(ox + x, oy + y, oz + z) == 0) put(x, y, z, s, SOFT);
	}

	/** Set a block and carry it on downwards until it stands on something: a pier, a stilt, a root. */
	public void anchor(int x, int y, int z, BlockState s) { put(x, y, z, s, ANCHOR); }

	/**
	 * Set a block in a place that must stay dry (see {@link BlueprintDome}): usually air. The cell stays dry from
	 * then on, whatever is set in it later, so halls and furniture can be drawn inside a dome in the ordinary way.
	 */
	public void dry(int x, int y, int z, BlockState s) { put(x, y, z, s, DRY); }

	/** Is this cell part of a dry place? */
	public boolean isDry(int x, int y, int z) { return (cellW(ox + x, oy + y, oz + z) & DRY) != 0; }

	/** What the plan holds here: a block, air it has cut, or null where it has drawn nothing. */
	public BlockState get(int x, int y, int z) {
		if (x < x0 || z < z0 || x >= x0 + w || z >= z0 + d) return null;
		int v = cellW(ox + x, oy + y, oz + z);
		return v == 0 ? null : states.get((v & IDX) - 1);
	}

	/** The same as set. (A cell that has been marked dry stays dry whatever is set in it.) */
	public void build(int x, int y, int z, BlockState s) { put(x, y, z, s, 0); }

	/** The highest planned block at or below yMax in a column that is not air, or Integer.MIN_VALUE. */
	public int topY(int x, int z, int yMax, int yMin) {
		for (int y = yMax; y >= yMin; y--) { BlockState s = get(x, y, z); if (s != null && !s.isAir()) return y; }
		return Integer.MIN_VALUE;
	}

	public int cells() { return cells; }

	public void fill(int ax, int ay, int az, int bx, int by, int bz, BlockState s) {
		for (int x = Math.min(ax, bx); x <= Math.max(ax, bx); x++) for (int z = Math.min(az, bz); z <= Math.max(az, bz); z++)
			for (int y = Math.min(ay, by); y <= Math.max(ay, by); y++) set(x, y, z, s);
	}

	public void air(int ax, int ay, int az, int bx, int by, int bz) { fill(ax, ay, az, bx, by, bz, AIR); }

	public void extra(int x, int y, int z, String kind) {
		extras.computeIfAbsent(ChunkPos.pack((ox + x) >> 4, (oz + z) >> 4), k -> new ArrayList<>()).add(new Extra(ox + x, oy + y, oz + z, kind));
	}

	/** A place someone stands (world coordinates are kept). */
	public void post(String role, int x, int y, int z) {
		posts.computeIfAbsent(role, k -> new ArrayList<>()).add(new int[]{ox + x, oy + y, oz + z});
	}

	public WorldData.Zone zone(String name, String label, int ax, int ay, int az, int bx, int by, int bz, int minRank, double qi, double body) {
		WorldData.Zone zn = new WorldData.Zone();
		zn.name = name; zn.label = label;
		zn.x0 = ox + Math.min(ax, bx); zn.x1 = ox + Math.max(ax, bx);
		zn.z0 = oz + Math.min(az, bz); zn.z1 = oz + Math.max(az, bz);
		zn.y0 = oy + Math.min(ay, by); zn.y1 = oy + Math.max(ay, by);
		zn.minRank = minRank; zn.qi = qi; zn.body = body;
		zones.add(zn);
		return zn;
	}

	/* ------------------------------------------------------------------ block states */

	public static BlockState st(Block b) { return b.defaultBlockState(); }
	public static BlockState stair(Block b, Direction f) { return b.defaultBlockState().setValue(StairBlock.FACING, f); }
	public static BlockState stair(Block b, Direction f, StairsShape sh) { return stair(b, f).setValue(StairBlock.SHAPE, sh); }
	public static BlockState stairTop(Block b, Direction f) { return stair(b, f).setValue(StairBlock.HALF, Half.TOP); }
	public static BlockState slabTop(Block b) { return b.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP); }
	public static BlockState axis(Block b, Direction.Axis a) { return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }
	public static BlockState hanging(Block lantern) { return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true); }
	public static BlockState leaves(Block b) { return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }

	/* ------------------------------------------------------------------ parts of buildings */

	/** A tiled hip roof over a rectangle (the eave line), rising one block a ring. rings below zero: all the way to the ridge. */
	public void roof(int ax, int az, int bx, int bz, int y, Pal p, int rings) {
		if (roofs != null) { BlueprintRoofs.eaves(this, ax, az, bx, bz, y, p, rings, roofs); return; }
		for (int i = 0; rings < 0 || i < rings; i++) {
			int a0 = ax + i, a1 = bx - i, b0 = az + i, b1 = bz - i, yy = y + i;
			if (a1 < a0 || b1 < b0) break;
			if (a1 == a0 || b1 == b0) { fill(a0, yy, b0, a1, yy, b1, st(p.rslab)); break; }
			for (int x = a0 + 1; x < a1; x++) { set(x, yy, b0, stair(p.rs, Direction.SOUTH)); set(x, yy, b1, stair(p.rs, Direction.NORTH)); }
			for (int z = b0 + 1; z < b1; z++) { set(a0, yy, z, stair(p.rs, Direction.EAST)); set(a1, yy, z, stair(p.rs, Direction.WEST)); }
			set(a0, yy, b0, stair(p.rs, Direction.SOUTH, StairsShape.OUTER_LEFT));
			set(a1, yy, b0, stair(p.rs, Direction.SOUTH, StairsShape.OUTER_RIGHT));
			set(a0, yy, b1, stair(p.rs, Direction.NORTH, StairsShape.OUTER_RIGHT));
			set(a1, yy, b1, stair(p.rs, Direction.NORTH, StairsShape.OUTER_LEFT));
		}
		// the corners of the eaves turn up
		for (int sx = 0; sx < 2; sx++) for (int sz = 0; sz < 2; sz++) {
			int cx = sx == 0 ? ax : bx, cz = sz == 0 ? az : bz;
			set(cx, y, cz, st(p.rfull));
			// 2.5.1.4 (plan generation 19): the turned-up corner sits on its block; it used to hang a block off it, touching only at an edge, and read as a floating slab
			if (v >= TownWards.FIXES) set(cx, y + 1, cz, st(p.rslab));
			else set(cx + (sx == 0 ? -1 : 1), y + 1, cz + (sz == 0 ? -1 : 1), st(p.rslab));
		}
	}

	/** Is this cell on the edge of the rectangle, and how far along it? -1 if not on the edge. */
	static int along(int x, int z, int ax, int az, int bx, int bz) {
		if (z == az || z == bz) return x - ax;
		if (x == ax || x == bx) return z - az;
		return -1;
	}

	/**
	 * A hall on a stone plinth: pillars every fourth block, lattice windows, a beam, and a tiled roof with deep eaves.
	 * door: the side the doorway is on. doorW: 1 for a wooden door, more for an open doorway. grand: a second, lower eave.
	 */
	public void hall(int ax, int az, int bx, int bz, int y, int h, Pal p, Direction door, int doorW, boolean grand) {
		if (v >= 3) { BlueprintStyle.hall(this, ax, az, bx, bz, y, h, p, door, doorW, grand); return; }
		fill(ax - 1, y, az - 1, bx + 1, y, bz + 1, p.base);
		fill(ax + 1, y, az + 1, bx - 1, y, bz - 1, p.floor);
		for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
			int a = along(x, z, ax, az, bx, bz);
			if (a < 0) continue;
			boolean corner = (x == ax || x == bx) && (z == az || z == bz);
			int len = (z == az || z == bz) ? bx - ax : bz - az;
			boolean pillar = corner || a % 4 == 0 || a == len;
			boolean window = !pillar && a % 4 == 2;
			for (int yy = y + 1; yy <= y + h; yy++)
				set(x, yy, z, pillar ? p.pillar : yy == y + h ? p.beam : window && yy >= y + 2 && yy <= Math.min(y + 3, y + h - 1) ? st(p.fence) : p.wall);
		}
		doorway(ax, az, bx, bz, y, p, door, doorW);
		if (grand) roof(ax - 2, az - 2, bx + 2, bz + 2, y + 4, p, 2);
		int ov = grand ? 3 : 2;
		roof(ax - ov, az - ov, bx + ov, bz + ov, y + h + 1, p, -1);
	}

	/** Cut a doorway in the middle of one side of a hall, with a step up to it and a lantern at each side. */
	public void doorway(int ax, int az, int bx, int bz, int y, Pal p, Direction side, int doorW) {
		int mx = (ax + bx) / 2, mz = (az + bz) / 2, half = doorW / 2;
		for (int o = -half; o <= half; o++) {
			if (doorW % 2 == 0 && o == half) break;
			int x = side.getAxis() == Direction.Axis.Z ? mx + o : (side == Direction.WEST ? ax : bx);
			int z = side.getAxis() == Direction.Axis.Z ? (side == Direction.NORTH ? az : bz) : mz + o;
			int hh = doorW > 1 ? 3 : 2;
			for (int yy = y + 1; yy <= y + hh; yy++) set(x, yy, z, AIR);
			if (doorW == 1) door(x, y + 1, z, side);
			set(x + 2 * side.getStepX(), y, z + 2 * side.getStepZ(), stair(Blocks.STONE_BRICK_STAIRS, side.getOpposite()));
		}
		for (int s = -1; s <= 1; s += 2) {
			int o = s * (half + 1);
			int x = side.getAxis() == Direction.Axis.Z ? mx + o : (side == Direction.WEST ? ax - 1 : bx + 1);
			int z = side.getAxis() == Direction.Axis.Z ? (side == Direction.NORTH ? az - 1 : bz + 1) : mz + o;
			set(x, y + 3, z, hanging(Blocks.LANTERN));
			set(x, y + 4, z, st(Blocks.IRON_CHAIN));
		}
	}

	/**
	 * A leaf of a large door (2.4.28), every part: its hinge foot at (x, y, z), running {@code run} from the hinge
	 * when shut and swinging {@code swing} as it opens (the parts of an open leaf stand that way from the hinge).
	 */
	public void leaf(net.minecraft.world.level.block.Block door, int x, int y, int z, Direction run, Direction swing, boolean open) {
		if (!(door instanceof com.myriadthunder.block.LargeDoorBlock d)) return;
		var hg = swing.getCounterClockWise() == run.getOpposite() ? net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT : net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT;
		BlockState like = d.defaultBlockState().setValue(com.myriadthunder.block.LargeDoorBlock.FACING, swing).setValue(com.myriadthunder.block.LargeDoorBlock.HINGE, hg);
		var parts = d.leaf(new net.minecraft.core.BlockPos(x, y, z), like, open);
		parts.forEach((q, st) -> set(q.getX(), q.getY(), q.getZ(), st));
		doorLeaves.add(parts);
	}

	/** The large door leaves drawn, part by part (the audit checks nothing drawn later broke one). */
	public final List<java.util.Map<net.minecraft.core.BlockPos, BlockState>> doorLeaves = new ArrayList<>();

	/** How many large door leaves have a part drawn over since. */
	public int brokenLeaves() {
		int n = 0;
		for (var parts : doorLeaves) for (var e : parts.entrySet()) if (get(e.getKey().getX(), e.getKey().getY(), e.getKey().getZ()) != e.getValue()) { n++; break; }
		return n;
	}

	/**
	 * A pair of leaves in a way {@code 2 * w + 1} wide about (x, z) across {@code across}, a block apart in the
	 * middle, hinged at the sides, swung open {@code in}. From plan generation 13 (2.4.45, Daniel) a post of
	 * {@code post} stands in that middle column, as high as the leaves, so the shut pair leaves no gap.
	 */
	public void leaves(net.minecraft.world.level.block.Block door, int w, int x, int y, int z, Direction across, Direction in, BlockState post) {
		leaf(door, x - across.getStepX() * w, y, z - across.getStepZ() * w, across, in, true);
		leaf(door, x + across.getStepX() * w, y, z + across.getStepZ() * w, across.getOpposite(), in, true);
		if (v >= 13 && post != null && door instanceof com.myriadthunder.block.LargeDoorBlock d) for (int py = 0; py < d.h; py++) set(x, y + py, z, post);
	}

	/** The style of a sect's large doors: red lacquer for the orthodox, dark oak for the unorthodox, spruce for the body sects, cherry for wood and water. */
	public static String doorStyle(String sect) {
		var S = sect == null ? null : com.myriadthunder.core.Data.sect(sect);
		if (S == null) return "dark_oak";
		if (com.myriadthunder.core.Sects.kind(sect) == com.myriadthunder.core.Sects.Kind.UNORTHODOX) return "dark_oak";
		if (S.body()) return "spruce";
		if (S.el() == com.myriadthunder.core.Data.Element.WOOD || S.el() == com.myriadthunder.core.Data.Element.WATER) return "cherry";
		return "red_lacquer";
	}

	/** A wooden door facing out of the given side. */
	public void door(int x, int y, int z, Direction side) {
		BlockState dr = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, side.getOpposite());
		set(x, y, z, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		set(x, y + 1, z, dr.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** A bed with its head at (x, z) and its foot one block towards foot. */
	public void bed(int x, int y, int z, Direction foot, DyeColor col) {
		BlockState b = Blocks.BED.pick(col).defaultBlockState().setValue(BedBlock.FACING, foot.getOpposite());
		set(x, y, z, b.setValue(BedBlock.PART, BedPart.HEAD));
		set(x + foot.getStepX(), y, z + foot.getStepZ(), b.setValue(BedBlock.PART, BedPart.FOOT));
	}

	/**
	 * A wall along the edge of a rectangle (a line, if the rectangle is one block thick): a stone foot, a plastered
	 * face, and a tiled cap.
	 */
	public void wall(int ax, int az, int bx, int bz, int y, int h, Pal p) {
		for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) {
			if (x != ax && x != bx && z != az && z != bz) continue;
			int g = gh(x, z);
			for (int yy = Math.min(g, y); yy < y + h; yy++) set(x, yy, z, yy <= y ? p.base : p.wall);
			set(x, y + h, z, st(p.rfull));
			set(x, y + h + 1, z, st(p.rslab));
		}
	}

	/** A gatehouse through a wall. alongX: the wall runs east to west, so the way through runs north to south. */
	public void gate(int x, int z, int y, int half, boolean alongX, Pal p) {
		for (int o = -half - 2; o <= half + 2; o++) for (int t = -1; t <= 1; t++) {
			int gx = alongX ? x + o : x + t, gz = alongX ? z + t : z + o;
			boolean post = Math.abs(o) > half;
			for (int yy = y; yy <= y + 7; yy++) set(gx, yy, gz, post ? (yy == y ? p.base : p.pillar) : yy >= y + 6 ? p.beam : AIR);
		}
		int a = half + 4;
		if (alongX) roof(x - a, z - 3, x + a, z + 3, y + 8, p, -1); else roof(x - 3, z - a, x + 3, z + a, y + 8, p, -1);
		if (v >= 3) {
			int o = half + 2;
			if (alongX) BlueprintStyle.seal(this, x - o, z - 1, x + o, z + 1, y + 7, p, false); else BlueprintStyle.seal(this, x - 1, z - o, x + 1, z + o, y + 7, p, false);
		}
		for (int s = -1; s <= 1; s += 2) for (int t = -2; t <= 2; t += 4) {
			int lx = alongX ? x + s * half : x + t, lz = alongX ? z + t : z + s * half;
			set(lx, y + 6, lz, hanging(Blocks.LANTERN));
			set(lx, y + 7, lz, st(Blocks.IRON_CHAIN));
		}
	}

	/**
	 * A gatehouse of plan generation 3 (O9): an opening between two towers, standing square on a wall that runs
	 * through its middle. The sect's main gate (world): an 11 wide opening, towers 7 by 7 and 14 high, 7 deep, 25
	 * wide in all, under the curved roof. A gate between courts: a 7 wide opening, towers 4 wide and 10 high, 5
	 * deep, 15 wide, its opening arched. Everything rests on stone carried down to firm ground (the plot's columns
	 * under a gate are laid that way, O42), and every roof is sealed to its walls.
	 */
	public void greatGate(int x, int z, int y, boolean alongX, Pal p, boolean world, boolean arched) { greatGate(x, z, y, alongX, p, world, arched, 1); }

	/**
	 * As above; storeys 2 is the core gate's gate tower (plan 2.17): a room over the way, the towers a storey higher,
	 * and one roof over the whole gatehouse.
	 */
	public void greatGate(int x, int z, int y, boolean alongX, Pal p, boolean world, boolean arched, int storeys) {
		boolean tower = storeys > 1;
		int open = world ? 5 : 3, tw = world ? 7 : 4, deep = world ? 3 : 2, th = (world ? 14 : 10) + (tower ? 5 : 0), half = open + tw, beam = world ? y + 9 : y + 7;
		java.util.function.IntBinaryOperator X = (o, t) -> alongX ? x + o : x + t, Z = (o, t) -> alongX ? z + t : z + o;
		Direction plus = alongX ? Direction.EAST : Direction.SOUTH;
		// the way through, under a beam of two rows
		for (int o = -open; o <= open; o++) for (int t = -deep; t <= deep; t++) {
			for (int yy = y; yy < beam; yy++) set(X.applyAsInt(o, t), yy, Z.applyAsInt(o, t), AIR);
			for (int yy = beam; yy <= beam + 1; yy++) set(X.applyAsInt(o, t), yy, Z.applyAsInt(o, t), p.beam);
			if (arched && Math.abs(o) >= open - 1) {
				int at = Math.abs(o) == open ? beam - 2 : beam - 1;
				set(X.applyAsInt(o, t), at, Z.applyAsInt(o, t), stairTop(p.rs, o > 0 ? plus : plus.getOpposite()));
				if (Math.abs(o) == open) set(X.applyAsInt(o, t), beam - 1, Z.applyAsInt(o, t), p.beam);
			}
		}
		if (!tower) {
			roof(Math.min(X.applyAsInt(-open, -deep - 2), X.applyAsInt(open, deep + 2)), Math.min(Z.applyAsInt(-open, -deep - 2), Z.applyAsInt(open, deep + 2)),
				Math.max(X.applyAsInt(-open, -deep - 2), X.applyAsInt(open, deep + 2)), Math.max(Z.applyAsInt(-open, -deep - 2), Z.applyAsInt(open, deep + 2)), beam + 2, p, -1);
			BlueprintStyle.seal(this, Math.min(X.applyAsInt(-open, -deep), X.applyAsInt(open, deep)), Math.min(Z.applyAsInt(-open, -deep), Z.applyAsInt(open, deep)),
				Math.max(X.applyAsInt(-open, -deep), X.applyAsInt(open, deep)), Math.max(Z.applyAsInt(-open, -deep), Z.applyAsInt(open, deep)), beam + 1, p, false);
		} else {
			// the room over the way: a floor on the beam, front and back walls with lattice windows in pairs about the middle
			for (int o = -open; o <= open; o++) for (int t = -deep; t <= deep; t++) {
				int px = X.applyAsInt(o, t), pz = Z.applyAsInt(o, t);
				if (Math.abs(t) < deep) set(px, beam + 1, pz, p.floor);
				for (int yy = beam + 2; yy < y + th; yy++) {
					BlockState st;
					if (yy == y + th - 1) st = p.beam;
					else if (Math.abs(t) < deep) st = AIR;
					else if (o % 2 == 0 && Math.abs(o) < open && yy >= beam + 3 && yy <= beam + 4) st = st(p.fence);
					else st = p.wall;
					set(px, yy, pz, st);
				}
			}
		}
		for (int s = -1; s <= 1; s += 2) for (int t = -deep + 1; t <= deep - 1; t += 2 * deep - 2) {
			set(X.applyAsInt(s * (open - 1), t), beam - 1, Z.applyAsInt(s * (open - 1), t), hanging(Blocks.LANTERN));
		}
		// the towers
		for (int s = -1; s <= 1; s += 2) {
			int o0 = s * (open + 1), o1 = s * half, mo = s * (open + 1 + tw / 2);
			for (int o = Math.min(o0, o1); o <= Math.max(o0, o1); o++) for (int t = -deep; t <= deep; t++) {
				boolean shell = o == o0 || o == o1 || Math.abs(t) == deep, corner = (o == o0 || o == o1) && Math.abs(t) == deep;
				int px = X.applyAsInt(o, t), pz = Z.applyAsInt(o, t);
				for (int yy = y; yy < y + th; yy++) {
					BlockState st;
					if (yy == y + th - 1) st = p.beam;
					else if (!shell) st = (yy - y) % 5 == 4 ? p.floor : AIR;
					else if (corner) st = p.pillar;
					else if ((yy - y) % 5 == 4) st = p.beam;
					else if (Math.abs(t) == deep && o == mo && ((yy - y) % 5 == 2 || (yy - y) % 5 == 3) && yy > y + 4) st = st(p.fence);
					else st = yy == y ? p.base : p.wall;
					set(px, yy, pz, st);
				}
			}
			int ax = Math.min(X.applyAsInt(o0, -deep), X.applyAsInt(o1, deep)), az = Math.min(Z.applyAsInt(o0, -deep), Z.applyAsInt(o1, deep));
			int bx = Math.max(X.applyAsInt(o0, -deep), X.applyAsInt(o1, deep)), bz = Math.max(Z.applyAsInt(o0, -deep), Z.applyAsInt(o1, deep));
			if (tower) continue;
			roof(ax - 2, az - 2, bx + 2, bz + 2, y + th, p, -1);
			BlueprintStyle.seal(this, ax, az, bx, bz, y + th - 1, p, false);
		}
		if (tower) {
			// one roof over towers and room, sealed to their walls
			int ax = Math.min(X.applyAsInt(-half, -deep), X.applyAsInt(half, deep)), az = Math.min(Z.applyAsInt(-half, -deep), Z.applyAsInt(half, deep));
			int bx = Math.max(X.applyAsInt(-half, -deep), X.applyAsInt(half, deep)), bz = Math.max(Z.applyAsInt(-half, -deep), Z.applyAsInt(half, deep));
			roof(ax - 2, az - 2, bx + 2, bz + 2, y + th, p, -1);
			BlueprintStyle.seal(this, ax, az, bx, bz, y + th - 1, p, false);
		}
	}

	/** A tiered tower with an eave at every floor. Floors are five blocks apart; a ladder runs up the west wall. */
	public void pagoda(int cx, int cz, int y, int floors, int r, Pal p) {
		int rr = r, prev = r;
		for (int f = 0; f < floors; f++) {
			rr = Math.max(2, r - f);
			int yb = y + f * 5;
			fill(cx - prev, yb, cz - prev, cx + prev, yb, cz + prev, f == 0 ? p.base : p.floor);
			for (int x = cx - rr; x <= cx + rr; x++) for (int z = cz - rr; z <= cz + rr; z++) {
				if (Math.abs(x - cx) != rr && Math.abs(z - cz) != rr) continue;
				boolean corner = Math.abs(x - cx) == rr && Math.abs(z - cz) == rr;
				boolean window = !corner && (x == cx || z == cz || (rr >= 5 && (Math.abs(x - cx) == rr - 2 || Math.abs(z - cz) == rr - 2)));
				for (int yy = yb + 1; yy <= yb + 4; yy++) set(x, yy, z, corner ? p.pillar : yy == yb + 4 ? p.beam : window && yy == yb + 2 ? st(p.fence) : p.wall);
			}
			if (f < floors - 1) roof(cx - rr - 2, cz - rr - 2, cx + rr + 2, cz + rr + 2, yb + 4, p, 2);
			prev = rr;
		}
		int ty = y + floors * 5 - 1;
		roof(cx - rr - 2, cz - rr - 2, cx + rr + 2, cz + rr + 2, ty, p, -1);
		fill(cx - rr, ty + 1, cz - rr, cx + rr, ty + 1, cz + rr, p.beam);
		if (v >= 3) for (int f = 0; f < floors; f++) { int r2 = Math.max(2, r - f); BlueprintStyle.seal(this, cx - r2, cz - r2, cx + r2, cz + r2, y + f * 5 + 4, p, true); }
		for (int i = 1; i <= 3; i++) set(cx, ty + rr + 2 + i, cz, st(i == 3 ? Blocks.END_ROD : Blocks.GOLD_BLOCK));
		// the way in and the way up
		for (int yy = y + 1; yy <= y + 2; yy++) set(cx, yy, cz + r, AIR);
		set(cx, y, cz + r + 1, stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
		BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
		int lx = cx - Math.max(2, r - floors + 1) + 1;
		for (int yy = y + 1; yy <= y + (floors - 1) * 5 + 1; yy++) set(lx, yy, cz - 1, ladder);
		for (int f = 1; f < floors; f++) set(lx, y + f * 5, cz - 1, ladder);
		for (int f = 0; f < floors; f++) fill(lx - 1, y + f * 5 + 1, cz - 1, lx - 1, y + f * 5 + 4, cz - 1, p.wall);
	}

	/** A lantern on a post. */
	public void lamp(int x, int y, int z, Pal p) {
		if (cleared(x, y + 1, z)) { kept++; return; }
		set(x, y, z, p.base);
		set(x, y + 1, z, st(p.fence));
		set(x, y + 2, z, st(p.fence));
		set(x, y + 3, z, st(Blocks.LANTERN));
	}

	public void tree(int x, int y, int z, Block log, Block leaf, int h) {
		if (cleared(x, y, z)) { kept++; return; }
		for (int yy = y; yy < y + h; yy++) set(x, yy, z, st(log));
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy >= 0 ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
				if (Math.abs(dx) == r && Math.abs(dz) == r && (r == 2 || dy == 1)) continue;
				if (dx == 0 && dz == 0 && dy < 1) continue;
				set(x + dx, y + h + dy, z + dz, leaves(leaf));
			}
		}
	}

	/* ------------------------------------------------------------------ finishing */

	static boolean joins(BlockState nb, BlockState self) {
		if (nb == null || nb.isAir()) return false;
		Block b = nb.getBlock();
		if (b == self.getBlock() || b instanceof FenceGateBlock) return true;
		if (self.getBlock() instanceof WallBlock && b instanceof WallBlock) return true;
		return nb.isSolidRender() && !(b instanceof LeavesBlock);
	}

	/** Visit every drawn cell: (world x, y, z, raw cell). */
	interface CellVisitor { void at(int wx, int wy, int wz, int v); }

	/** DEBUG (comparison of plan generations, MT_DUMP): every drawn cell as text. */
	public void dumpTo(java.nio.file.Path p) {
		StringBuilder sb = new StringBuilder();
		each((x, y, z, v) -> sb.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(states.get((v & IDX) - 1)).append(' ').append(v & ~IDX).append('\n'));
		try { java.nio.file.Files.writeString(p, sb); } catch (Exception e) { throw new RuntimeException(e); }
	}

	/** A hash of every drawn cell (block, flags and place), for proving two draws are the same (2.4.38, as audit 55 did with MT_DUMP). */
	public long hash() {
		long[] h = {1125899906842597L, 0};
		each((x, y, z, v) -> {
			long k = ((((long) x * 31 + y) * 31 + z) * 31 + states.get((v & IDX) - 1).toString().hashCode()) * 31 + (v & ~IDX);
			h[0] = h[0] * 1_000_003L ^ k; h[1]++;
		});
		return h[0] ^ (h[1] << 40);
	}

	/** A hash of what the plan does to the ground round it (levelled heights, eased columns, zones), which {@link #hash()} does not see: the old-world proof for plan 19. */
	public long groundHash() {
		long h = 1125899906842597L;
		if (gh != null) for (int i = 0; i < gh.length; i++) h = h * 1_000_003L ^ gh[i];
		if (easeF != null) for (int i = 0; i < easeF.length; i++) h = h * 1_000_003L ^ (easeF[i] * 65537L + easeH[i]);
		for (WorldData.Zone z : zones) h = h * 1_000_003L ^ (z.name + "|" + z.label + "|" + z.x0 + "," + z.y0 + "," + z.z0 + "," + z.x1 + "," + z.y1 + "," + z.z1 + "|" + z.minRank + "|" + z.qi + "|" + z.body).hashCode();
		return h;
	}

	void each(CellVisitor f) {
		for (int ci = 0; ci < cols.length; ci++) {
			Col c = cols[ci];
			if (c == null) continue;
			int bx = (cx0 + ci % cw) << 4, bz = (cz0 + ci / cw) << 4;
			for (int si = 0; si < SEC_N; si++) {
				short[] sec = c.secs[si];
				if (sec == null) continue;
				int by = (si + SEC_MIN) << 4;
				for (int i = 0; i < 4096; i++) if (sec[i] != 0) f.at(bx + (i & 15), by + (i >> 8), bz + ((i >> 4) & 15), sec[i] & 0xFFFF);
			}
		}
	}

	private void poke(int wx, int wy, int wz, int v) {
		Col c = col(wx >> 4, wz >> 4);
		int si = (wy >> 4) - SEC_MIN;
		if (si < 0 || si >= SEC_N) return;
		short[] sec = c.secs[si];
		if (sec == null) sec = c.secs[si] = new short[4096];
		int i = ((wy & 15) << 8) | ((wz & 15) << 4) | (wx & 15);
		if (sec[i] == 0) { c.cells++; cells++; }
		sec[i] = (short) v;
	}

	/**
	 * Call once, when the drawing is done. Joins fences, panes and walls to their neighbours, settles soft and
	 * anchored cells where the plan itself knows the ground, packs the plan down, and closes it to further drawing.
	 */
	/**
	 * Generation 3: give every planned stair the shape the game would give it from its planned neighbours (straight,
	 * inner or outer corner), as vanilla StairBlock does. A build writes without shape updates, so a stair beside
	 * another drawn later kept "straight" in the plan while the world came to hold the corner: a second draw then
	 * changed it (showcase sect, 2.4.8).
	 */
	/**
	 * Generation 3 (O25): every formation core the plan draws is registered with the world when its chunk is built,
	 * whether or not the block's own placing hook runs; an extra "formation" at each core does it (Sites.extra).
	 */
	private void formations() {
		Block core = com.myriadthunder.Wares.FORMATION;
		if (core == null) return;
		each((x, y, z, c) -> { if (states.get((c & IDX) - 1).is(core)) extras.computeIfAbsent(ChunkPos.pack(x >> 4, z >> 4), k -> new ArrayList<>()).add(new Extra(x, y, z, "formation")); });
	}

	private void shapeStairs() {
		LongArrayList at = new LongArrayList();
		each((x, y, z, c) -> { if (states.get((c & IDX) - 1).getBlock() instanceof StairBlock) at.add(BlockPos.asLong(x, y, z)); });
		for (int n = 0; n < at.size(); n++) {
			long k = at.getLong(n);
			int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k), c = cellW(x, y, z);
			BlockState st = states.get((c & IDX) - 1);
			net.minecraft.world.level.block.state.properties.StairsShape shape = stairShape(st, x, y, z);
			if (shape == st.getValue(StairBlock.SHAPE)) continue;
			poke(x, y, z, (stateIdx(st.setValue(StairBlock.SHAPE, shape)) + 1) | (c & ~IDX));
		}
	}

	private BlockState planned(int x, int y, int z) { int c = cellW(x, y, z); return c == 0 ? null : states.get((c & IDX) - 1); }

	private static boolean stairs(BlockState s) { return s != null && s.getBlock() instanceof StairBlock; }

	private net.minecraft.world.level.block.state.properties.StairsShape stairShape(BlockState st, int x, int y, int z) {
		Direction dir = st.getValue(StairBlock.FACING);
		Half half = st.getValue(StairBlock.HALF);
		BlockState front = planned(x + dir.getStepX(), y, z + dir.getStepZ());
		if (stairs(front) && front.getValue(StairBlock.HALF) == half) {
			Direction f = front.getValue(StairBlock.FACING);
			if (f.getAxis() != dir.getAxis() && canTake(st, x, y, z, f.getOpposite()))
				return f == dir.getCounterClockWise() ? net.minecraft.world.level.block.state.properties.StairsShape.OUTER_LEFT : net.minecraft.world.level.block.state.properties.StairsShape.OUTER_RIGHT;
		}
		BlockState back = planned(x - dir.getStepX(), y, z - dir.getStepZ());
		if (stairs(back) && back.getValue(StairBlock.HALF) == half) {
			Direction b = back.getValue(StairBlock.FACING);
			if (b.getAxis() != dir.getAxis() && canTake(st, x, y, z, b))
				return b == dir.getCounterClockWise() ? net.minecraft.world.level.block.state.properties.StairsShape.INNER_LEFT : net.minecraft.world.level.block.state.properties.StairsShape.INNER_RIGHT;
		}
		return net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT;
	}

	private boolean canTake(BlockState st, int x, int y, int z, Direction face) {
		BlockState n = planned(x + face.getStepX(), y, z + face.getStepZ());
		return !stairs(n) || n.getValue(StairBlock.FACING) != st.getValue(StairBlock.FACING) || n.getValue(StairBlock.HALF) != st.getValue(StairBlock.HALF);
	}

	public Blueprint finish() {
		if (frozen) return this;
		// soft and anchored cells over ground the plan levels: the plan knows what is under them, so settle it now
		for (int n = 0; n < flagged.size(); n++) {
			long k = flagged.getLong(n);
			int wx = BlockPos.getX(k), wy = BlockPos.getY(k), wz = BlockPos.getZ(k), v = cellW(wx, wy, wz);
			if ((v & (SOFT | ANCHOR)) == 0 || !levelled(wx - ox, wz - oz)) continue;
			int g = oy + gh[idx(wx - ox, wz - oz)];
			if (wy < g) continue;
			if ((v & ANCHOR) != 0) for (int y = wy - 1; y >= g && cellW(wx, y, wz) == 0; y--) poke(wx, y, wz, v & ~(SOFT | ANCHOR));
			poke(wx, wy, wz, v & ~(SOFT | ANCHOR));
		}
		flagged.clear();
		seal();
		if (v >= 3) shapeStairs();
		if (v >= 3) formations();
		int ns = states.size();
		solid = new boolean[ns]; logged = new boolean[ns]; connects = new boolean[ns];
		boolean any = false;
		for (int i = 0; i < ns; i++) {
			BlockState st = states.get(i);
			solid[i] = st.isSolidRender();
			logged[i] = st.hasProperty(BlockStateProperties.WATERLOGGED) && !st.getValue(BlockStateProperties.WATERLOGGED);
			connects[i] = st.getBlock() instanceof CrossCollisionBlock || st.getBlock() instanceof WallBlock;
			any |= connects[i];
		}
		if (any) {
			LongArrayList at = new LongArrayList();
			List<BlockState> to = new ArrayList<>();
			each((wx, wy, wz, v) -> {
				int si = (v & IDX) - 1;
				if (!connects[si]) return;
				BlockState s = states.get(si);
				int x = wx - ox, y = wy - oy, z = wz - oz;
				boolean n = joins(get(x, y, z - 1), s), so = joins(get(x, y, z + 1), s), ea = joins(get(x + 1, y, z), s), we = joins(get(x - 1, y, z), s);
				BlockState r;
				if (s.getBlock() instanceof CrossCollisionBlock) r = s.setValue(CrossCollisionBlock.NORTH, n).setValue(CrossCollisionBlock.SOUTH, so).setValue(CrossCollisionBlock.EAST, ea).setValue(CrossCollisionBlock.WEST, we);
				else {
					boolean straight = (n && so && !ea && !we) || (ea && we && !n && !so);
					r = s.setValue(WallBlock.NORTH, n ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.SOUTH, so ? WallSide.LOW : WallSide.NONE)
						.setValue(WallBlock.EAST, ea ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.WEST, we ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.UP, !straight);
				}
				if (r != s) { at.add(BlockPos.asLong(wx, wy, wz)); to.add(r); }
			});
			for (int i = 0; i < at.size(); i++) {
				long k = at.getLong(i);
				int wx = BlockPos.getX(k), wy = BlockPos.getY(k), wz = BlockPos.getZ(k);
				poke(wx, wy, wz, (cellW(wx, wy, wz) & ~IDX) | (stateIdx(to.get(i)) + 1));
			}
			if (states.size() != ns) {
				ns = states.size();
				solid = java.util.Arrays.copyOf(solid, ns); logged = java.util.Arrays.copyOf(logged, ns); connects = java.util.Arrays.copyOf(connects, ns);
				for (int i = 0; i < ns; i++) {
					BlockState st = states.get(i);
					solid[i] = st.isSolidRender();
					logged[i] = st.hasProperty(BlockStateProperties.WATERLOGGED) && !st.getValue(BlockStateProperties.WATERLOGGED);
				}
			}
		}
		ns = states.size();
		floods = new boolean[ns];
		for (int i = 0; i < ns; i++) floods[i] = floods(states.get(i));
		// pack: a section that is one value throughout needs no array
		for (Col c : cols) {
			if (c == null) continue;
			maxChunkCells = Math.max(maxChunkCells, c.cells);
			for (int si = 0; si < SEC_N; si++) {
				short[] sec = c.secs[si];
				if (sec == null) continue;
				short v = sec[0];
				boolean same = true;
				for (int i = 1; i < 4096 && same; i++) same = sec[i] == v;
				if (same) { c.uni[si] = v; c.secs[si] = null; }
			}
		}
		frozen = true;
		return this;
	}

	/** Can water or lava get into a cell that holds this? The rule the game itself flows by. */
	static boolean floods(BlockState s) {
		return s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer || s.is(BlockTags.WASHED_AWAY_BY_FLUIDS) || s.isAir() || !s.getFluidState().isEmpty();
	}

	/**
	 * The no-flood guarantee, plan side: an open cell of a dry place may have beside it and above it only more of
	 * the dry place, or something water cannot enter. Wherever the drawing left a gap, it is closed with glass
	 * here, so no plan, however it was drawn, can let the sea into a dry place.
	 */
	private void seal() {
		boolean any = false;
		for (Col c : cols) if (c != null && c.dry) { any = true; break; }
		if (!any) return;
		LongArrayList gaps = new LongArrayList();
		final int[][] side = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};
		for (int ci = 0; ci < cols.length; ci++) {
			Col c = cols[ci];
			if (c == null || !c.dry) continue;
			int bx = (cx0 + ci % cw) << 4, bz = (cz0 + ci / cw) << 4;
			for (int si = 0; si < SEC_N; si++) {
				short[] sec = c.secs[si];
				if (sec == null) continue;
				int by = (si + SEC_MIN) << 4;
				for (int i = 0; i < 4096; i++) {
					int v = sec[i] & 0xFFFF;
					if ((v & DRY) == 0 || !floods(states.get((v & IDX) - 1))) continue;
					int wx = bx + (i & 15), wy = by + (i >> 8), wz = bz + ((i >> 4) & 15);
					for (int[] sd : side) {
						int n = cellW(wx + sd[0], wy + sd[1], wz + sd[2]);
						if ((n & DRY) != 0 || (n != 0 && !floods(states.get((n & IDX) - 1)))) continue;
						int lx = wx + sd[0] - ox, lz = wz + sd[2] - oz, s2 = ((wy + sd[1]) >> 4) - SEC_MIN;
						// close the gap in the cell beyond; if that lies outside the plan, close this cell instead
						if (lx < x0 || lz < z0 || lx >= x0 + w || lz >= z0 + d || s2 < 0 || s2 >= SEC_N) gaps.add(BlockPos.asLong(wx, wy, wz));
						else gaps.add(BlockPos.asLong(wx + sd[0], wy + sd[1], wz + sd[2]));
					}
				}
			}
		}
		if (gaps.isEmpty()) return;
		int glass = stateIdx(BULKHEAD) + 1;
		for (int n = 0; n < gaps.size(); n++) {
			long k = gaps.getLong(n);
			int wx = BlockPos.getX(k), wy = BlockPos.getY(k), wz = BlockPos.getZ(k), v = cellW(wx, wy, wz);
			if ((v & IDX) == glass) continue;
			poke(wx, wy, wz, glass | (v & DRY));
			plugged++;
		}
		MyriadThunder.LOGGER.warn("A blueprint at {}, {} left {} gaps in a dry place; they were closed with glass", ox, oz, plugged);
	}

	public String describe() {
		int chunks = 0, secs = 0;
		for (Col c : cols) {
			if (c == null || c.cells == 0) continue;
			chunks++;
			for (short[] sec : c.secs) if (sec != null) secs++;
		}
		return cells + " blocks in " + chunks + " chunks (" + states.size() + " states, about " + (secs * 8 + w * d * 4 / 1024) + " KB, heaviest chunk " + maxChunkCells + ")";
	}

	public boolean touches(int cx, int cz) {
		int ax = ox + x0, az = oz + z0;
		return (cx << 4) + 15 >= ax && (cx << 4) < ax + w && (cz << 4) + 15 >= az && (cz << 4) < az + d;
	}

	static boolean firm(BlockState s) {
		return s.isSolidRender() && !s.is(BlockTags.LOGS) && !s.is(BlockTags.LEAVES);
	}

	public List<Extra> extras(int cx, int cz) {
		List<Extra> ex = extras.get(ChunkPos.pack(cx, cz));
		return ex == null ? List.of() : ex;
	}

	/* ------------------------------------------------------------------ laying */

	/** How much one slice of work may do: a deadline, and a cap on blocks changed. */
	public static final class Budget {
		public long deadline;
		public int writes;
		public Budget(long nanos, int writes) { this.deadline = nanos == Long.MAX_VALUE ? nanos : System.nanoTime() + nanos; this.writes = writes; }
		public static Budget unlimited() { return new Budget(Long.MAX_VALUE, Integer.MAX_VALUE); }
		boolean spent() { return writes <= 0 || (deadline != Long.MAX_VALUE && System.nanoTime() >= deadline); }
	}

	/**
	 * The light engine, when it can take a slice of changed blocks as one task (see ThreadedLevelLightEngineMixin).
	 * Between begin and end every block whose light changes is noted instead of queued one at a time.
	 */
	public interface LightBatch {
		void myriadthunder$begin();
		int myriadthunder$noted();
		/** Hand over what was noted. False if it had to fall back to one at a time. */
		boolean myriadthunder$end();
	}

	/** Set false if batching is found not to work with the light engine in use. */
	static boolean lightBatching = true;

	/** Tells a job whether the chunk next door (by chunk coordinates) has been built. */
	public interface Built { boolean at(int cx, int cz); }

	/** For tests: log this many of the next blocks a job changes. */
	static int trace;
	static final BlockState BULKHEAD = Blocks.GLASS.defaultBlockState();
	static final int FLAGS = 2 | 16;

	/**
	 * Lays one chunk's share of a blueprint into the world. Call {@link #step} with a budget until it returns
	 * true. Laying is safe to repeat: a block already in place is not touched, levelling converges, and the one
	 * rule that reads the land as it finds it (easing the rim) is skipped when the caller says it was done before.
	 *
	 * Order: the rim and skirts, in one go; then the levelled columns; then the drawn blocks from the top layer
	 * down, stopping only between layers. Top down matters under water: the layer below a dry layer is still
	 * water, which cannot rise, and the sides of a dry place that face an unbuilt chunk are held by a bulkhead of
	 * glass until that chunk is built (see {@link #bulkheads}).
	 */
	public static final class Job {
		final Blueprint b;
		final ServerLevel lv;
		final LevelChunk ch;
		final LevelChunkSection[] sections;
		final int cx, cz, minY, maxY, secOff;
		final Col col;
		final Built built;
		final boolean eased, sealOnly;
		final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		final int[] surf = new int[256];
		int phase, cursor, si = SEC_N - 1, layer = 15;
		/** Blocks changed so far. */
		public int writes;
		/** Unopened chests of the land's own that were taken away with their lot undrawn (since the server started). */
		public static int unopened;
		/** Plants the plan stood where they cannot live (on paving, planks, a slab): found gone on a redraw (Fable). */
		public static int unrooted;
		boolean lightChanged;
		/** True if a bulkhead was left: the chunk must be looked at again when its neighbours are built. */
		public boolean bulkheads;
		/** True if the rim or a skirt was eased by this job (the caller records it, so it is not eased twice). */
		public boolean didEase;

		/**
		 * @param eased    the rim of this chunk was eased by an earlier, unfinished job
		 * @param sealOnly only look again at the sides of dry places (the chunk is built, its bulkheads may now go)
		 */
		public Job(Blueprint b, ServerLevel lv, LevelChunk ch, Built built, boolean eased, boolean sealOnly) {
			if (!b.frozen) b.finish();
			this.b = b; this.lv = lv; this.ch = ch; this.built = built; this.eased = eased; this.sealOnly = sealOnly;
			this.cx = ch.getPos().x(); this.cz = ch.getPos().z();
			this.sections = ch.getSections();
			this.minY = lv.getMinY(); this.maxY = lv.getMaxY();
			this.secOff = lv.getMinSectionY();
			this.col = b.colAt(cx, cz);
			if (sealOnly) phase = 2;
		}

		/** Has the weather made this of what the plan laid? Ice over the plan's water, a layer of snow in the plan's air, snowy ground. */
		static boolean weathered(BlockState world, BlockState plan) {
			Block w = world.getBlock();
			if (w == Blocks.ICE) return plan.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
			if (w == Blocks.SNOW) return plan.isAir();
			if (w == Blocks.FARMLAND) return plan.is(Blocks.FARMLAND);   // the game wets and dries farmland by itself (Fable, handoff 16)
			// a door, gate or trapdoor someone opened, a bed someone sleeps in, a button or plate pressed: in use, not changed
			if (w == plan.getBlock() && sameBut(world, plan)) return true;
			// a festival's banner or lantern, hung in place of the plan's for the day (SectDays.decorate takes it down after)
			if ((w == com.myriadthunder.V6Wares.FESTIVAL_BANNER || w == com.myriadthunder.V6Wares.FESTIVAL_LANTERN || SectDays.decor(w)) && !plan.isAir()) return true;
			// a cauldron under the sky that the rain has filled
			if (w == Blocks.WATER_CAULDRON && plan.is(Blocks.CAULDRON)) return true;
			return w == plan.getBlock() && w instanceof net.minecraft.world.level.block.SnowyBlock;
		}

		/** The two states differ only in what use changes: open, occupied, powered, triggered, lit, a composter's fill (Fable). */
		static boolean sameBut(BlockState a, BlockState b) {
			for (net.minecraft.world.level.block.state.properties.Property<?> p : a.getProperties()) {
				if (p == net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN || p == net.minecraft.world.level.block.state.properties.BlockStateProperties.OCCUPIED
					|| p == net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED || p == net.minecraft.world.level.block.state.properties.BlockStateProperties.TRIGGERED
					|| p == net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT || p == net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL_COMPOSTER
					|| (a.getBlock() == com.myriadthunder.V6Wares.SPIRIT_HERB && p == com.myriadthunder.block.SpiritHerbBlock.AGE)                    // a herb grows and is cut back (2.4.15)
					|| (a.getBlock() == com.myriadthunder.V6Wares.VEIN_HEART && (p == com.myriadthunder.block.VeinHeartBlock.HEALTH || p == com.myriadthunder.block.VeinHeartBlock.BLESSED))) continue;   // the vein's health and blessing are set from the ledger
				if (!a.getValue(p).equals(b.getValue(p))) return false;
			}
			return true;
		}

		BlockState world(int wx, int wy, int wz) {
			return sections[(wy >> 4) - secOff].getBlockState(wx & 15, wy & 15, wz & 15);
		}

		/** Wake flowing water or lava across a chunk's edge (never a source): with nothing feeding it, it drains. */
		void drain(int x, int y, int z) {
			LevelChunk n = lv.getChunkSource().getChunkNow(x >> 4, z >> 4);
			if (n == null) return;
			net.minecraft.world.level.material.FluidState f = n.getFluidState(x, y, z);
			if (!f.isEmpty() && !f.isSource()) lv.scheduleTick(new BlockPos(x, y, z), f.getType(), 1);
		}

		/** The same block grown older on random ticks and nothing else (sugar cane and cactus are not bonemealable in 26.3; Fable 56). */
		private static boolean aged(BlockState w, BlockState s) {
			for (var p : s.getProperties()) {
				if (p.getName().equals("age")) continue;
				if (!w.getValue(p).equals(s.getValue(p))) return false;
			}
			return s.getProperties().stream().anyMatch(p -> p.getName().equals("age"));
		}

		boolean put(int wx, int wy, int wz, BlockState s) {
			if (wy < minY || wy > maxY) return false;
			BlockState w = world(wx, wy, wz);
			if (w == s) return false;
			// on a second draw: air of any kind is air (the land leaves cave air over its surface here and there), and
			// a plant that has grown since it was set is left as it has grown, and so are leaves whose distance to a log the game has recounted
			if (eased && ((s == AIR && w.isAir()) || (w.getBlock() == s.getBlock() && (s.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock || s.getBlock() instanceof net.minecraft.world.level.block.LeavesBlock || aged(w, s))))) return false;
			// nor is the weather undone: water that has frozen over, snow that has settled, ground that has snow on it
			if (eased && weathered(w, s)) return false;
			// a flower or fern gone since: eaten, trampled or picked (left as it is), or stood where it cannot live, which
			// popped at the first change beside it (not put back either, as it would only pop again, but counted: a plan fault)
			if (eased && w.isAir() && s.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock && !(s.getBlock() instanceof net.minecraft.world.level.block.CropBlock)) {
				if (!s.canSurvive(lv, m.set(wx, wy, wz))) unrooted++;
				return false;
			}
			m.set(wx, wy, wz);
			// a chest of the land's own that nobody has opened (a buried treasure, a mineshaft's) is taken away with its
			// lot undrawn: the chunk would otherwise draw the lot to spill it, and a treasure map among it is drawn from
			// the land's noise on the server thread, a tenth of a second and more. A chest that has been opened, or a
			// player's, has no lot left to draw and spills what it holds, as the game has it.
			if (w.hasBlockEntity() && ch.getBlockEntity(m) instanceof net.minecraft.world.RandomizableContainer rc && rc.getLootTable() != null) { rc.setLootTable(null); unopened++; }
			// a fluid is laid asleep: it is drawn as it would come to rest, and must not start flowing into chunks not yet built
			BlockState old = ch.setBlockState(m, s, s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock ? FLAGS | Block.UPDATE_SKIP_ON_PLACE : FLAGS);
			if (old == null) return false;
			writes++;
			if (trace > 0) {
				trace--;
				MyriadThunder.LOGGER.info("[trace] {} {} {}: {} -> {} (phase {}); beside it west {}, east {}, north {}, south {}; the plan there {} {} {} {}", wx, wy, wz, old, s, phase,
					lv.getBlockState(new BlockPos(wx - 1, wy, wz)), lv.getBlockState(new BlockPos(wx + 1, wy, wz)), lv.getBlockState(new BlockPos(wx, wy, wz - 1)), lv.getBlockState(new BlockPos(wx, wy, wz + 1)),
					b.cellW(wx - 1, wy, wz) & IDX, b.cellW(wx + 1, wy, wz) & IDX, b.cellW(wx, wy, wz - 1) & IDX, b.cellW(wx, wy, wz + 1) & IDX);
			}
			if (!lightChanged && net.minecraft.world.level.lighting.LightEngine.hasDifferentLightProperties(old, s)) lightChanged = true;
			// a fluid taken away at the chunk's edge: water across the edge that flowed from it is told, so it can drain
			// (built with flags 2 | 16, no neighbour hears of it otherwise; Fable, handoff 20)
			if (!old.getFluidState().isEmpty() && s.getFluidState().isEmpty()) {
				int ex = wx & 15, ez = wz & 15;
				if (ex == 0) drain(wx - 1, wy, wz);
				if (ex == 15) drain(wx + 1, wy, wz);
				if (ez == 0) drain(wx, wy, wz - 1);
				if (ez == 15) drain(wx, wy, wz + 1);
			}
			// what Level.setBlock does after the chunk has taken the block, less the search for every creature's path
			lv.getChunkSource().blockChanged(m);
			lv.getPathTypeCache().invalidate(m);
			if ((!old.isAir() && PoiTypes.hasPoi(old)) || (!s.isAir() && PoiTypes.hasPoi(s))) lv.updatePOIOnBlockStateChange(m, old, s);
			return true;
		}

		int planned(int wx, int wy, int wz) {
			int i = (wy >> 4) - SEC_MIN;
			if (col == null || i < 0 || i >= SEC_N) return 0;
			short[] sec = col.secs[i];
			return (sec == null ? col.uni[i] : sec[((wy & 15) << 8) | ((wz & 15) << 4) | (wx & 15)]) & 0xFFFF;
		}

		/** Do some of the work. Returns true when the chunk is done. */
		public boolean step(Budget bud) {
			LightBatch batch = lightBatching && lv.getChunkSource().getLightEngine() instanceof LightBatch l ? l : null;
			if (batch == null) return work(bud);
			batch.myriadthunder$begin();
			int w0 = writes;
			try { return work(bud); }
			finally {
				// if blocks changed and the engine noted none of them, it is not taking batches: stop asking
				int noted = batch.myriadthunder$noted();
				if (!batch.myriadthunder$end() || (noted == 0 && writes - w0 > 64 && lightChanged)) {
					lightBatching = false;
					MyriadThunder.LOGGER.warn("Myriad Thunder: the light engine does not take batches here; blocks are lit one at a time");
				}
			}
		}

		private boolean work(Budget bud) {
			int before = writes;
			try {
				if (phase == 0) {
					while (cursor < 256) {
						rimColumn(cursor++);
						if ((cursor & 7) == 0) { bud.writes -= writes - before; before = writes; if (bud.spent()) return false; }
					}
					phase = 1; cursor = 0;
				}
				if (phase == 1) {
					while (cursor < 256) {
						ground(cursor++);
						if ((cursor & 7) == 0) { bud.writes -= writes - before; before = writes; if (bud.spent()) return false; }
					}
					phase = 2;
				}
				if (phase == 2) {
					if (col != null) while (si >= 0) {
						short[] sec = col.secs[si];
						int uni = col.uni[si] & 0xFFFF;
						if (sec == null && uni == 0) { si--; layer = 15; continue; }
						layer(sec, uni, si, layer);
						if (--layer < 0) { si--; layer = 15; }
						bud.writes -= writes - before; before = writes;
						if (bud.spent() && si >= 0) return false;
					}
					phase = 3;
					if (!sealOnly) unmark();
				}
				return true;
			} finally {
				bud.writes -= writes - before;
			}
		}

		/**
		 * The land marks some of its cells (a mushroom, a plant) to be fitted to their neighbours when the chunk first
		 * ticks. Where the plan has laid its own block that pass would join a fence or wall to whatever stands beside it,
		 * against the plan, and wake a fluid the plan laid asleep: so the plan's cells come off the list (Fable, handoff 44).
		 */
		void unmark() {
			it.unimi.dsi.fastutil.shorts.ShortList[] marks = ch.getPostProcessing();
			boolean any = false;
			for (int i = 0; i < marks.length; i++) {
				it.unimi.dsi.fastutil.shorts.ShortList l = marks[i];
				if (l == null || l.isEmpty()) continue;
				int sy = ch.getSectionYFromSectionIndex(i);
				for (it.unimi.dsi.fastutil.shorts.ShortIterator it = l.iterator(); it.hasNext();) {
					BlockPos p = net.minecraft.world.level.chunk.ProtoChunk.unpackOffsetCoordinates(it.nextShort(), sy, ch.getPos());
					if (planned(p.getX(), p.getY(), p.getZ()) != 0) { it.remove(); any = true; }
				}
			}
			if (any) ch.markUnsaved();
		}

		/** Whether any block of the column from y0 to y1 holds water (a frozen or lily-covered sheet has none at its top, so the surface block alone will not do). */
		private boolean wet(int x, int y0, int y1, int z) {
			for (int y = y0; y <= y1; y++) if (!world(x, y, z).getFluidState().isEmpty()) return true;
			return false;
		}

		/** The surface as the job found it, and the columns whose height depends on the land: the rim and the skirts. */
		void rim() { for (int c = 0; c < 256; c++) rimColumn(c); }

		/** 2.5.1.8 (review M6): one column of the rim, so the rim phase can stop for the budget and resume, column by column, in the same order. */
		void rimColumn(int c) {
			int floor = minY + 1;
			{
				int wx = (cx << 4) + (c >> 4), wz = (cz << 4) + (c & 15);
				int lx = wx - b.ox, lz = wz - b.oz;
				int sf = ch.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) + 1;
				surf[((wx & 15) << 4) | (wz & 15)] = sf;
				if (eased || lx < b.x0 || lz < b.z0 || lx >= b.x0 + b.w || lz >= b.z0 + b.d) return;
				double frac;
				int base;
				if (b.in(lx, lz)) {
					int i = b.idx(lx, lz);
					if (b.easeF == null || b.easeF[i] == 0 || b.gh[i] != NONE) return;
					frac = b.easeF[i] / (double) b.easeSteps(); base = b.oy + b.easeH[i];
				} else {
					// the rim: ease the levelled ground back into the land around it
					int nx = Math.max(b.fx0, Math.min(b.fx1, lx)), nz = Math.max(b.fz0, Math.min(b.fz1, lz));
					int e = Math.max(Math.abs(lx - nx), Math.abs(lz - nz));
					int ni = b.idx(nx, nz);
					short g = b.gh[ni];
					if ((g == NONE || g == DRAPE) && b.v >= TownWards.FIXES && b.easeF != null && b.easeF[ni] != 0) {
						// 2.5.1.4 (plan generation 19): a bank that reaches the plan's edge goes on over the margin, to the land's height at its far side
						double fe = b.easeF[ni] / (double) b.easeSteps();
						frac = fe + (1 - fe) * e / (double) MARGIN; base = b.oy + b.easeH[ni];
					} else {
						if (g == NONE || g == DRAPE) return;
						frac = e / (MARGIN + 1.0); base = b.oy + g;
					}
				}
				int gy = sf - 1;
				while (gy > floor && gy > sf - 70 && !firm(world(wx, gy, wz))) gy--;
				BlockState ts = world(wx, gy, wz);
				int land = gy + 1;
				int t = (int) Math.round(base + (land - base) * frac);
				// 2.5.1.4 (plan generation 19): never cut into water. An eased bank that falls below the sea's surface ends there, as a beach; it
				// used to carve air through the water down to its own height and leave a pit with walls of water round it
				if (b.v >= TownWards.FIXES && t < sf && wet(wx, gy + 1, sf - 1, wz)) {
					if (t <= land) return;
					// a bank that rises from under the water is built up there, and the water over it stays (a column left at the land's height beside a raised one is a cliff)
					for (int y = land; y < t - 1; y++) put(wx, y, wz, Blocks.DIRT.defaultBlockState());
					put(wx, t - 1, wz, ts);
					didEase = true;
					return;
				}
				for (int y = t; y < sf; y++) put(wx, y, wz, AIR);
				for (int y = land; y < t - 1; y++) put(wx, y, wz, Blocks.DIRT.defaultBlockState());
				if (t != land) put(wx, t - 1, wz, ts);
				didEase = true;
			}
		}

		/** One levelled column: clear what stands above, found it on firm ground, lay its surface. */
		void ground(int c) {
			int wx = (cx << 4) + (c >> 4), wz = (cz << 4) + (c & 15), lx = wx - b.ox, lz = wz - b.oz;
			if (!b.in(lx, lz)) return;
			int i = b.idx(lx, lz);
			short g = b.gh[i];
			BlockState[] plant = b.plants == null ? null : b.plants.get(i);
			if (g == NONE && plant == null) return;
			int sf = surf[c], floor = minY + 1;
			if (g == NONE || g == DRAPE) {
				// the land's own ground: the first firm block that the plan did not put there
				int gy = Math.min(sf - 1, maxY);
				BlockState drape = g == DRAPE ? b.pal.get(b.top[i]) : null;
				while (gy > floor && gy > sf - 70 && (planned(wx, gy, wz) != 0 || !(firm(world(wx, gy, wz)) || world(wx, gy, wz) == drape))) gy--;
				if (gy <= floor || planned(wx, gy, wz) != 0) return;
				// 2.4.53 (kerb plans): a path is not laid under a trunk or a stone the land stands on it (it turns to earth there)
				if (drape != null && b.kerb && drape.is(Blocks.DIRT_PATH) && world(wx, gy + 1, wz).isSolid()) return;
				if (drape != null) put(wx, gy, wz, drape);
				if (plant != null && firm(world(wx, gy, wz))) plant(wx, gy + 1, wz, plant);
				return;
			}
			BlockState ts = b.pal.get(b.top[i]);
			int t = b.oy + g;
			int lim = b.ceil == null || b.ceil[i] == NONE ? sf : Math.min(sf, b.oy + b.ceil[i]);   // 2.4.50: under the land, only up to the roof
			for (int y = t; y < lim; y++) if (planned(wx, y, wz) == 0 && !(plant != null && y - t < plant.length && world(wx, y, wz) == plant[y - t])) put(wx, y, wz, AIR);
			if (b.kerb) kerb(wx, wz, t - 1, lim + 1);
			Strata st = b.under[i] == 0 ? null : b.strata.get(b.under[i] - 1);
			boolean soil = ts.is(Blocks.GRASS_BLOCK) || ts.is(Blocks.COARSE_DIRT) || ts.is(Blocks.PODZOL);
			for (int y = t - 2; y > Math.max(floor, t - (st == null ? 60 : 100)); y--) {
				// a planned cell is judged by what the plan sets there, not by what stands there now: firm earth the layer
				// phase will turn to leaves must not stop the first draw where the second walks on (Fable, handoff 14)
				// (plans of generation 4 on; older plans keep the old order, so old worlds are drawn as before)
				int pv = planned(wx, y, wz);
				if (b.v >= 4) {
					if (pv != 0) { if (firm(b.states.get((pv & IDX) - 1))) break; continue; }
					// sand or gravel over water falls away after the draw: only land that cannot fall ends the fill (Fable, handoff 16)
					BlockState lw = world(wx, y, wz);
					if (firm(lw) && !(lw.getBlock() instanceof net.minecraft.world.level.block.Fallable)) break;
				} else {
					if (firm(world(wx, y, wz))) break;
					if (pv != 0) continue;
				}
				put(wx, y, wz, st != null ? st.at(wx, y, wz, t - 1 - y) : (soil && y >= t - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState());
			}
			// (on a second draw, turf that the game has turned to earth, under something solid or under water, is left as earth)
			// (2.4.53, kerb plans: turf and earth the game turns one into the other, as grass spreads or dies under what stands on it, are left as they are)
			if (planned(wx, t - 1, wz) == 0 && !(eased && ts.is(Blocks.GRASS_BLOCK) && world(wx, t - 1, wz).is(Blocks.DIRT))
				&& !(b.kerb && (ts.is(Blocks.GRASS_BLOCK) || ts.is(Blocks.DIRT)) && (world(wx, t - 1, wz).is(Blocks.GRASS_BLOCK) || world(wx, t - 1, wz).is(Blocks.DIRT)))) put(wx, t - 1, wz, ts);
			if (plant != null) plant(wx, t, wz, plant);
		}

		/**
		 * 2.4.53 (a plan with kerb set: the ward towns): the land's own water or lava beside a levelled column, from its
		 * ground up, is turned to stone, so a pond or a lava pool the plan cannot see does not run into a field or a street
		 * it has cut beside it. Only within this chunk (the chunk's own sections are all that is read here).
		 */
		void kerb(int wx, int wz, int y0, int y1) {
			for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = wx + o[0], nz = wz + o[1];
				if ((nx >> 4) != cx || (nz >> 4) != cz) continue;
				int lx = nx - b.ox, lz = nz - b.oz;
				if (b.in(lx, lz)) { short g = b.gh[b.idx(lx, lz)]; if (g != NONE && g != DRAPE) continue; }
				for (int y = Math.max(y0, minY + 1); y <= Math.min(y1, maxY); y++) {
					if (planned(nx, y, nz) != 0) continue;
					if (!world(nx, y, nz).getFluidState().isEmpty()) put(nx, y, nz, Blocks.STONE.defaultBlockState());
				}
			}
		}

		/** Stand a planting on its ground, if every cell it needs is free (or already holds it). */
		void plant(int wx, int y, int wz, BlockState[] st) {
			if (y + st.length - 1 > maxY) return;
			for (int k = 0; k < st.length; k++) {
				if (planned(wx, y + k, wz) != 0) return;
				BlockState w = world(wx, y + k, wz);
				if (k == 0 && w != st[0] && !st[0].canSurvive(lv, m.set(wx, y, wz))) return;
				if (w != st[k] && !(w.isAir() || (w.canBeReplaced() && w.getFluidState().isEmpty()))) return;
			}
			for (int k = 0; k < st.length; k++) put(wx, y + k, wz, st[k]);
		}

		/** One layer of drawn blocks. */
		void layer(short[] sec, int uni, int si, int ly) {
			int wy = ((si + SEC_MIN) << 4) | ly;
			if (wy < minY || wy > maxY) return;
			int bx = cx << 4, bz = cz << 4;
			for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) {
				int v = sec == null ? uni : sec[(ly << 8) | (lz << 4) | lx] & 0xFFFF;
				if (v == 0) continue;
				int wx = bx + lx, wz = bz + lz, id = (v & IDX) - 1;
				BlockState s = b.states.get(id);
				if ((v & DRY) != 0) {
					boolean edge = lx == 0 || lx == 15 || lz == 0 || lz == 15;
					if (edge && b.floods[id] && open(wx, wy, wz, lx, lz)) { s = BULKHEAD; bulkheads = true; }
					else if (sealOnly && !edge) continue;
				} else {
					if (sealOnly) continue;
					if ((v & SOFT) != 0) {
						BlockState w = world(wx, wy, wz);
						if (firm(w) || !w.getFluidState().isEmpty() || (!w.isAir() && !w.canBeReplaced() && !w.is(BlockTags.LEAVES))) continue;
					}
					// a block that can hold water, set into standing water the plan does not drain, keeps the water
					if (b.logged[id] && world(wx, wy, wz).getFluidState().isSourceOfType(Fluids.WATER) && !b.levelled(wx - b.ox, wz - b.oz)) s = s.setValue(BlockStateProperties.WATERLOGGED, true);
				}
				put(wx, wy, wz, s);
				if ((v & ANCHOR) != 0) {
					for (int y = wy - 1; y > wy - 64 && y > minY; y--) {
						if (planned(wx, y, wz) != 0 || firm(world(wx, y, wz))) break;
						put(wx, y, wz, s);
					}
				}
			}
		}

		/**
		 * Does this dry cell on the chunk's edge face a chunk that is not built yet? Whatever the plan holds for the
		 * cell beyond (more of the dry place, or its shell), the world may still have water there.
		 */
		boolean open(int wx, int wy, int wz, int lx, int lz) {
			if (lx == 0 && b.cellW(wx - 1, wy, wz) != 0 && !built.at(cx - 1, cz)) return true;
			if (lx == 15 && b.cellW(wx + 1, wy, wz) != 0 && !built.at(cx + 1, cz)) return true;
			if (lz == 0 && b.cellW(wx, wy, wz - 1) != 0 && !built.at(cx, cz - 1)) return true;
			return lz == 15 && b.cellW(wx, wy, wz + 1) != 0 && !built.at(cx, cz + 1);
		}
	}
}
