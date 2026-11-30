package com.myriadthunder.world;

import com.myriadthunder.core.SectForms;
import com.myriadthunder.core.SectLand;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * 2.4.46: the dress of the sect lands, a chunk at a time (the landform kind "sect_land", added after the others in its
 * step, so old worlds' chunks keep their decoration): the volcanoes' rock and ash, the lava lakes of the active
 * calderas (round the dais in a sect's), and the fertile fields' grass and flowers, reeds along the water. Writes only
 * inside its own chunk; every choice is a pure function of the column, so the seams between chunks agree.
 */
public final class SectLandDress {
	private SectLandDress() {}

	static final BlockState[] PEAK = {Blocks.BASALT.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState(), Blocks.TUFF.defaultBlockState()};
	static final BlockState[] SLOPE = {Blocks.TUFF.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
	static final BlockState[] FLOWERS = {Blocks.POPPY.defaultBlockState(), Blocks.DANDELION.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};

	public static boolean dress(WorldGenLevel lv, RandomSource r, BlockPos at) {
		List<SectLand.Land> lands = SectLandFunction.lands(lv.getLevel());
		int x0 = at.getX() & ~15, z0 = at.getZ() & ~15;
		SectLand.Land l = SectLand.landAt(lands, x0 + 8, z0 + 8);
		if (l == null) l = SectLand.landAt(lands, x0, z0);
		if (l == null) return false;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		// 2.4.49: Wind's roads and the Founders' Trail run through the fields, so a chunk they cross is never one field
		SectForms.Form form = l.kind() != SectLand.Kind.WILD ? SectForms.form(l) : SectForms.Form.NONE;   // (a fire or water land's: 2.4.52's, generation 3)
		boolean paths = false;
		if (form == SectForms.Form.PLATEAU || form == SectForms.Form.SADDLE || form == SectForms.Form.BOWL || form == SectForms.Form.CRATER || form == SectForms.Form.RIDGE)
			for (int dz = 0; dz < 16 && !paths; dz++) for (int dx = 0; dx < 16 && !paths; dx++) paths = SectForms.path(l, x0 + dx + 0.5, z0 + dz + 0.5) > 0;
		if (!paths && farm(lv, p, lands, l, x0, z0)) return true;
		boolean any = false;
		double[] crypt = form == SectForms.Form.MOUND || form == SectForms.Form.VALLEY || form == SectForms.Form.RIDGE || form == SectForms.Form.CRATER || form.ordinal() >= SectForms.Form.CAVERN.ordinal() ? crypt(l, x0, z0) : null;
		for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
			int x = x0 + dx, z = z0 + dz;
			int g = lv.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
			if (g < lv.getMinY()) continue;
			if (crypt != null) any |= seal(lv, p, crypt, dx, dz, x, z, g);
			SectLand.Volcano v = near(l, x, z);
			if (form == SectForms.Form.CIRQUE && SectForms.lakeEdge(l, x + 0.5, z + 0.5) < 14) any |= frost(lv, p, l, x, z, g);
			else if (paths && SectForms.path(l, x + 0.5, z + 0.5) > 0) any |= path(lv, p, x, z, g);
			else if (v != null) any |= volcano(lv, p, v, x, z, g);
			else if (l.kind() != SectLand.Kind.WILD && SectLand.fertile(lands, x, z)) any |= field(lv, p, l, x, z, g);
		}
		return any;
	}

	/** † The fields round a sect, outside its walls and short of the mountains: a share of the chunks there, in patches. */
	public static final double FIELDS = 0.8;
	static final net.minecraft.world.level.block.CropBlock[] CROPS = {(net.minecraft.world.level.block.CropBlock) Blocks.WHEAT, (net.minecraft.world.level.block.CropBlock) Blocks.WHEAT,
		(net.minecraft.world.level.block.CropBlock) Blocks.CARROTS, (net.minecraft.world.level.block.CropBlock) Blocks.POTATOES, (net.minecraft.world.level.block.CropBlock) Blocks.BEETROOTS};

	/**
	 * A sect's field, a chunk at a time: where its fields lie and the land is nearly level, the chunk is one field at the
	 * median height, a footpath along its west and north edges (so fields side by side are parted by paths), two
	 * irrigation channels down it, and one crop at every stage of growth. Returns false where the chunk is not a field.
	 */
	static boolean farm(WorldGenLevel lv, BlockPos.MutableBlockPos p, List<SectLand.Land> lands, SectLand.Land l, int x0, int z0) {
		if (l.kind() == SectLand.Kind.WILD || !SectLand.fields(l, x0 + 8, z0 + 8)) return false;
		long cs = l.seed() ^ ((long) (x0 >> 4) * 0x9E3779B97F4A7C15L) ^ ((long) (z0 >> 4) * 0xC2B2AE3D27D4EB4FL);
		if ((SectLand.hash(cs, 1, 1) + 1) / 2 > FIELDS || SectLand.noise(l.seed() + 77, x0 / 96.0, z0 / 96.0) < -0.45) return false;
		int[] hs = new int[9];
		int k = 0;
		for (int a = 0; a <= 15; a += 7) for (int b = 0; b <= 15; b += 7) {
			int x = x0 + Math.min(15, a), z = z0 + Math.min(15, b);
			hs[k++] = ground(lv, x, z);
			p.set(x, hs[k - 1] + 1, z);
			if (!lv.getFluidState(p).isEmpty()) return false;   // a river or a pond: no field
		}
		java.util.Arrays.sort(hs);
		if (hs[8] - hs[0] > 9 || hs[4] <= SectLand.SEA) return false;
		int L = hs[4];
		net.minecraft.world.level.block.CropBlock crop = CROPS[(int) ((SectLand.hash(cs, 2, 2) + 1) / 2 * CROPS.length) % CROPS.length];
		BlockState dirt = Blocks.DIRT.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
		BlockState wet = Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7);
		for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
			// the live surface for what stands on the land (trees), the terrain's for the earth under (Fable 75: _WG is frozen after terrain)
			int x = x0 + dx, z = z0 + dz, g = ground(lv, x, z), s = lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
			for (int y = Math.max(L + 1, lv.getMinY()); y <= Math.max(s, L + 1) + 1; y++) { p.set(x, y, z); if (!lv.getBlockState(p).isAir()) lv.setBlock(p, air, 2); }
			for (int y = g + 1; y < L; y++) { p.set(x, y, z); lv.setBlock(p, dirt, 2); }
			p.set(x, L - 1, z); if (!lv.getBlockState(p).isSolidRender()) lv.setBlock(p, dirt, 2);
			p.set(x, L, z);
			if (dx == 0 || dz == 0) { lv.setBlock(p, Blocks.DIRT_PATH.defaultBlockState(), 2); continue; }
			if ((dx == 4 || dx == 12) && dz < 15) { lv.setBlock(p, Blocks.WATER.defaultBlockState(), 2); continue; }
			lv.setBlock(p, wet, 2);
			int age = (int) ((SectLand.hash(cs, x, z) + 1) / 2 * (crop.getMaxAge() + 1));
			p.set(x, L + 1, z); lv.setBlock(p, crop.getStateForAge(Math.min(crop.getMaxAge(), age)), 2);
		}
		return true;
	}

	/** The volcano whose cone a column lies on, or null. */
	static SectLand.Volcano near(SectLand.Land l, double x, double z) {
		for (SectLand.Volcano v : l.volcanoes()) if (Math.hypot(x - v.x(), z - v.z()) < v.r() * 1.08) return v;
		return null;
	}

	/** A pure choice in [0, 1) for a column. */
	static double pick(long seed, int x, int z, int salt) { return (SectLand.hash(seed + salt, x, z) + 1) / 2; }

	/** Rock for the lava's kerb and bed. */
	static final BlockState KERB = Blocks.BASALT.defaultBlockState();

	/** The ground as the terrain left it (Fable 75: the _WG maps are frozen after terrain, so every chunk reads the same). */
	static int ground(WorldGenLevel lv, int x, int z) { return lv.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1; }

	/** Whether a column holds lava: an active volcano's bowl, where the terrain lies under the lava's top. A pure choice: any chunk asks it of any column. */
	static boolean lava(WorldGenLevel lv, SectLand.Volcano v, int x, int z) {
		return !v.inert() && SectLand.inBowl(v, x + 0.5, z + 0.5, 0) && ground(lv, x, z) < SectLand.lavaTop(v);
	}

	/** What lava would flow into, and what fire takes (Fable 75 A, D). */
	static boolean open(BlockState s) { return !s.isSolid() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES); }
	static boolean burns(BlockState s) { return !s.isAir() && (s.ignitedByLava() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.canBeReplaced() && s.getFluidState().isEmpty()); }

	/**
	 * A volcano's column: bare rock high up, ash and tuff with patches of earth lower down, lava in an active caldera.
	 * The lava lies by the land (Fable 75 A): in every column of the bowl whose ground is under its top, on a bed of rock,
	 * and every column beside lava is rock up to its top wherever lava could flow; nothing that burns stands near it.
	 */
	static boolean volcano(WorldGenLevel lv, BlockPos.MutableBlockPos p, SectLand.Volcano v, int x, int z, int g0) {
		double d = Math.hypot(x - v.x(), z - v.z()), f = d / v.r();
		int top = SectLand.lavaTop(v);
		boolean mine = lava(lv, v, x, z), near = !v.inert() && SectLand.inBowl(v, x + 0.5, z + 0.5, 6);
		// the land's own springs and pockets in the cone go to rock: a sect's plan cuts into the cone, and what they
		// held would run out over its courts (the bench's second draw found a lava spring in the rim). Round the lava
		// every cave and overhang under the ground goes to rock too (Fable 76: the ground is only a column's top)
		for (int y = Math.max(lv.getMinY(), g0 - 48); y <= g0; y++) {
			p.set(x, y, z);
			BlockState b = lv.getBlockState(p);
			net.minecraft.world.level.material.FluidState fl = b.getFluidState();
			boolean fill = near ? open(b) : !fl.isEmpty() && !(fl.is(net.minecraft.tags.FluidTags.WATER) && y <= SectLand.SEA + 8);
			if (fill) lv.setBlock(p, KERB, 2);
		}
		if (mine) {
			int g = ground(lv, x, z);
			for (int y = g - 2; y <= g; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) lv.setBlock(p, KERB, 2); }   // a carved floor
			for (int y = g + 1; y <= top; y++) { p.set(x, y, z); lv.setBlock(p, Blocks.LAVA.defaultBlockState(), 2); }
			for (int y = top + 1; y < top + 24; y++) { p.set(x, y, z); BlockState s = lv.getBlockState(p); if (s.isAir()) break; if (burns(s)) lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
			return true;
		}
		boolean any = false;
		if (!v.inert() && SectLand.inBowl(v, x + 0.5, z + 0.5, 6)) {
			// the kerb: lava beside, so rock wherever it could flow in, from the lowest lava's floor up to its top
			int low = Integer.MAX_VALUE;
			for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (lava(lv, v, x + o[0], z + o[1])) low = Math.min(low, ground(lv, x + o[0], z + o[1]) + 1);
			for (int y = low; y <= top && low != Integer.MAX_VALUE; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) { lv.setBlock(p, KERB, 2); any = true; } }
			// and nothing that burns stands within reach of it
			int hi = lv.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			for (int y = Math.max(g0 + 1, top - 4); y <= hi; y++) { p.set(x, y, z); if (burns(lv.getBlockState(p))) { lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2); any = true; } }
		}
		int g = lv.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
		p.set(x, g, z);
		BlockState here = lv.getBlockState(p);
		// (26.3's #dirt holds no grass block: name it, so the ground round the lava is capped with rock and nothing grows there later, Fable 76 D)
		if (!here.is(BlockTags.DIRT) && !here.is(Blocks.GRASS_BLOCK) && !here.is(Blocks.STONE) && !here.is(Blocks.GRAVEL) && !here.is(Blocks.SAND)) return any;
		double u = pick(v.seed(), x, z, 1);
		BlockState put;
		if (SectLand.inBowl(v, x + 0.5, z + 0.5, 6)) put = !v.inert() && u < 0.12 ? Blocks.MAGMA_BLOCK.defaultBlockState() : PEAK[(int) (pick(v.seed(), x, z, 2) * PEAK.length)];
		else if (f < 0.55) put = PEAK[(int) (pick(v.seed(), x, z, 2) * PEAK.length)];
		else if (f < 0.85) put = u < (f - 0.55) / 0.3 * 0.7 ? null : SLOPE[(int) (pick(v.seed(), x, z, 2) * SLOPE.length)];
		else put = u < 0.12 ? Blocks.COARSE_DIRT.defaultBlockState() : null;
		if (put != null) {
			for (int k = 0; k < 3; k++) {
				p.set(x, g - k, z);
				BlockState s = lv.getBlockState(p);
				if (!s.is(BlockTags.DIRT) && !s.is(Blocks.GRASS_BLOCK) && !s.is(Blocks.STONE) && !s.is(Blocks.GRAVEL) && !s.is(Blocks.SAND)) break;
				lv.setBlock(p, k == 0 ? put : put.is(Blocks.MAGMA_BLOCK) || put.is(Blocks.COARSE_DIRT) ? Blocks.BASALT.defaultBlockState() : put, 2);
			}
			// what grew on the rock goes
			p.set(x, g + 1, z);
			BlockState above = lv.getBlockState(p);
			if (!above.isAir() && above.canBeReplaced() && above.getFluidState().isEmpty()) lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
		}
		return true;
	}

	/** Whether a column of Frost's cirque holds the lake: within its edge (and a little past, where the land still lies under the water's top). Pure, like lava(). */
	static boolean pool(WorldGenLevel lv, SectLand.Land l, int x, int z) {
		return SectForms.lakeEdge(l, x + 0.5, z + 0.5) < 8 && ground(lv, x, z) < SectForms.lakeTop(l);
	}

	/**
	 * 2.4.49: a column of Frost's lake and its shore. The water lies by the land as the lava does (Fable 75 A): in every
	 * column of the lake whose ground is under its top, on a bed of stone, every cave under it stone, and stone wherever
	 * it could run out. Its top freezes by the game's own frost (the step after this one), the cirque being snowy.
	 */
	static boolean frost(WorldGenLevel lv, BlockPos.MutableBlockPos p, SectLand.Land l, int x, int z, int g0) {
		int top = SectForms.lakeTop(l);
		BlockState rock = Blocks.STONE.defaultBlockState();
		for (int y = Math.max(lv.getMinY(), g0 - 24); y < g0; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) lv.setBlock(p, rock, 2); }
		if (pool(lv, l, x, z)) {
			int g = ground(lv, x, z);
			for (int y = g - 2; y <= g; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) lv.setBlock(p, rock, 2); }
			for (int y = g + 1; y <= top; y++) { p.set(x, y, z); lv.setBlock(p, Blocks.WATER.defaultBlockState(), 2); }
			for (int y = top + 1; y < top + 12; y++) { p.set(x, y, z); BlockState s = lv.getBlockState(p); if (s.isAir()) break; if (s.canBeReplaced() || s.is(BlockTags.LEAVES)) lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
			return true;
		}
		// the kerb: water beside, so stone wherever it could run in, from the lowest water's floor up to its top
		int low = Integer.MAX_VALUE;
		for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (pool(lv, l, x + o[0], z + o[1])) low = Math.min(low, ground(lv, x + o[0], z + o[1]) + 1);
		boolean any = false;
		for (int y = low; y <= top && low != Integer.MAX_VALUE; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) { lv.setBlock(p, y == top ? Blocks.SNOW_BLOCK.defaultBlockState() : rock, 2); any = true; } }
		return any;
	}

	/** 2.4.50: how far round a sunken court its rock is sealed. */
	static final int SEAL = 4;

	/**
	 * 2.4.50: the floors of the sunken courts over a chunk and SEAL round it ((16 + 2 SEAL) squared, NaN where open), or
	 * null where none lies near.
	 */
	static double[] crypt(SectLand.Land l, int x0, int z0) {
		int n = 16 + 2 * SEAL;
		double[] f = new double[n * n];
		boolean any = false;
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
			double dx = x0 - SEAL + i + 0.5 - l.x(), dz = z0 - SEAL + j + 0.5 - l.z();
			// (2.4.52: under a fire sect's lodgings in its flank, the rock from the plain's level)
			double v = SectForms.form(l) == SectForms.Form.FLANK ? (SectForms.flank(l, dx, dz) ? SectLand.FIRE_PLAIN : Double.NaN) : SectForms.sunk(l, dx, dz);
			f[j * n + i] = v;
			any |= !Double.isNaN(v);
		}
		return any ? f : null;
	}

	/**
	 * 2.4.50: the rock round the sunken courts, as the lake's (Fable 75 A): over a sunken court and within SEAL of one,
	 * every cave and all water from 24 below its floor up to the ground is stone, so no spring or aquifer of the land
	 * can run into the courts.
	 */
	static boolean seal(WorldGenLevel lv, BlockPos.MutableBlockPos p, double[] f, int dx, int dz, int x, int z, int g) {
		int n = 16 + 2 * SEAL;
		double low = Double.NaN;
		for (int j = -SEAL; j <= SEAL; j++) for (int i = -SEAL; i <= SEAL; i++) {
			double v = f[(dz + SEAL + j) * n + dx + SEAL + i];
			if (!Double.isNaN(v) && !(v >= low)) low = v;
		}
		if (Double.isNaN(low)) return false;
		BlockState rock = Blocks.STONE.defaultBlockState();
		// over a court's floor too: the plan clears its own room and roofs it, and a cave left in the roof would let the
		// game's springs (a later step) pour into the court
		int y0 = Math.max(lv.getMinY(), (int) Math.floor(low) - 24);
		boolean any = false;
		for (int y = y0; y < g; y++) { p.set(x, y, z); if (open(lv.getBlockState(p))) { lv.setBlock(p, rock, 2); any = true; } }
		return any;
	}

	/** 2.4.50: how far out from a sect's heart its springs are dried (the courts, and a margin for the walls over them). */
	static final double DRY = SectForms.COURTS + 90;

	/**
	 * 2.4.50 (lands generation 3): the game's springs (a source set in the rock, open on one side), placed in the step
	 * before this one, are stone again round a sect's courts: one in Poison's valley wall poured down into its cells, and
	 * the plan's second draw found the water in them. Lava of the land's own (a lava lake's) is stone there too. Only
	 * the plain sects' lands: Frost's lake is its own and is left.
	 */
	public static boolean dry(WorldGenLevel lv, BlockPos at) {
		List<SectLand.Land> lands = SectLandFunction.lands(lv.getLevel());
		int x0 = at.getX() & ~15, z0 = at.getZ() & ~15;
		SectLand.Land l = SectLand.landAt(lands, x0 + 8, z0 + 8);
		if (l == null || l.gen() < 3 || l.kind() == SectLand.Kind.WILD || l.kind() != SectLand.Kind.PLAIN && SectForms.form(l).ordinal() < SectForms.Form.CAVERN.ordinal() || Math.hypot(x0 + 8 - l.x(), z0 + 8 - l.z()) > DRY + 12) return false;   // (2.4.52: the fire and water sects' too, which have caves; a lake's water lies under SEA + 1)
		boolean fire = l.kind() == SectLand.Kind.FIRE;   // (a fire sect's lava is its own)
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
		BlockState rock = Blocks.STONE.defaultBlockState();
		boolean any = false;
		for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
			int x = x0 + dx, z = z0 + dz;
			if (Math.hypot(x - l.x(), z - l.z()) > DRY || SectForms.lakeEdge(l, x + 0.5, z + 0.5) < 14) continue;
			int top = lv.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
			for (int y = SectLand.SEA + 1; y <= top; y++) {
				p.set(x, y, z);
				BlockState s = lv.getBlockState(p);
				if (s.getFluidState().isEmpty()) continue;
				if (s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA)) { if (!fire) { lv.setBlock(p, rock, 2); any = true; } continue; }   // a lava lake's: the plan cut into one on Vajra's floor
				if (!s.getFluidState().isSource()) continue;
				int solid = 0;
				for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
					BlockState n = lv.getBlockState(q.setWithOffset(p, d));
					if (!n.isAir() && n.getFluidState().isEmpty()) solid++;
				}
				if (solid >= 4) { lv.setBlock(p, rock, 2); any = true; }
			}
		}
		return any;
	}

	/** 2.4.49: a column of Wind's roads or the Founders' Trail: a beaten path where the ground is earth, nothing growing on it. */
	static boolean path(WorldGenLevel lv, BlockPos.MutableBlockPos p, int x, int z, int g) {
		p.set(x, g, z);
		BlockState s = lv.getBlockState(p);
		if (!s.is(Blocks.GRASS_BLOCK) && !s.is(Blocks.DIRT) && !s.is(Blocks.COARSE_DIRT) && !s.is(Blocks.PODZOL) && !s.is(Blocks.ROOTED_DIRT)) return false;
		p.set(x, g + 1, z);
		BlockState above = lv.getBlockState(p);
		if (!above.isAir()) { if (!above.canBeReplaced() || !above.getFluidState().isEmpty()) return false; lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
		p.set(x, g, z);
		lv.setBlock(p, Blocks.DIRT_PATH.defaultBlockState(), 2);
		return true;
	}

	/** † A fertile field's column: thick grass, flowers, reeds where it meets the water. */
	static boolean field(WorldGenLevel lv, BlockPos.MutableBlockPos p, SectLand.Land l, int x, int z, int g) {
		p.set(x, g, z);
		if (!lv.getBlockState(p).is(Blocks.GRASS_BLOCK)) return false;
		p.set(x, g + 1, z);
		if (!lv.getBlockState(p).isAir()) return false;
		double u = pick(l.seed(), x, z, 3);
		if (l.kind() == SectLand.Kind.WATER && u < 0.25 && wet(lv, x, g, z)) {
			int n = 1 + (int) (pick(l.seed(), x, z, 4) * 3);
			for (int k = 1; k <= n; k++) { p.set(x, g + k, z); lv.setBlock(p, Blocks.SUGAR_CANE.defaultBlockState(), 2); }
			return true;
		}
		if (u < 0.012) { lv.setBlock(p, FLOWERS[(int) (pick(l.seed(), x, z, 5) * FLOWERS.length)], 2); return true; }
		if (u < 0.10) { lv.setBlock(p, Blocks.SHORT_GRASS.defaultBlockState(), 2); return true; }
		return false;
	}

	/** Water beside a column, at its ground (reeds grow there): looked for only within the chunk's own columns and their neighbours' heights. */
	static boolean wet(WorldGenLevel lv, int x, int g, int z) {
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			q.set(x + o[0], g, z + o[1]);
			if (lv.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER)) return true;
		}
		return false;
	}
}
