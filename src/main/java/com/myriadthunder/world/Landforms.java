package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluids;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;

/**
 * 2.4.23: the mountain land of new worlds (Daniel 2026-11-18: new worlds only, ranges, valleys and landforms as one
 * release). The land itself is data (tools/mountains.py writes the noise settings myriadthunder:overworld and the
 * "normal" world preset); a world made before keeps minecraft:overworld in its level.dat and so its land. The
 * landform features ask {@link #newLand} and do nothing in an old world, so its new chunks match its old ones.
 */
public final class Landforms {
	private Landforms() {}

	public static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, MyriadThunder.id("overworld"));

	/** Whether a generator makes the 2.4.23 land (a world made from 2.4.23 on). */
	public static boolean newLand(ChunkGenerator g) {
		return g instanceof NoiseBasedChunkGenerator n && (n.generatorSettings().is(SETTINGS) || n.generatorSettings().is(SETTINGS2) || n.generatorSettings().is(SETTINGS3) || n.generatorSettings().is(SETTINGS4));
	}

	/** 2.4.46: the land of worlds made from 2.4.46 on, with the sect lands (tools/sectlands.py, {@link SectLandFunction}). */
	public static final ResourceKey<NoiseGeneratorSettings> SETTINGS2 = ResourceKey.create(Registries.NOISE_SETTINGS, MyriadThunder.id("overworld2"));

	/** 2.4.47: the land of worlds made from 2.4.47 on, with every sect's lands (tools/sectlands.py). */
	public static final ResourceKey<NoiseGeneratorSettings> SETTINGS3 = ResourceKey.create(Registries.NOISE_SETTINGS, MyriadThunder.id("overworld3"));

	/** 2.4.50: the land of worlds made from 2.4.50 on, lands generation 3 (the heavy forms of batch B; generation 2 is frozen with 2.4.49). */
	public static final ResourceKey<NoiseGeneratorSettings> SETTINGS4 = ResourceKey.create(Registries.NOISE_SETTINGS, MyriadThunder.id("overworld4"));

	/** Whether a generator lays the sect lands (a world made from 2.4.46 on). */
	public static boolean sectLands(ChunkGenerator g) { return landsV(g) > 0; }

	/** The generation of a world's sect lands: 0 none, 1 the fire and water sects' (2.4.46), 2 every sect's (2.4.47 to 2.4.49), 3 batch B's forms (2.4.50). */
	public static int landsV(ChunkGenerator g) {
		if (!(g instanceof NoiseBasedChunkGenerator n)) return 0;
		return n.generatorSettings().is(SETTINGS4) ? 3 : n.generatorSettings().is(SETTINGS3) ? 2 : n.generatorSettings().is(SETTINGS2) ? 1 : 0;
	}

	/** The audit: the shape of the land round the world's middle, from the generator (no chunk made). */
	public static void survey(ServerLevel lv) {
		var gen = lv.getChunkSource().getGenerator(); var rs = lv.getChunkSource().randomState();
		int n = 0, sea = 0, hi = 0, peak = 0, steep = 0; long sum = 0;
		int[] row = new int[64], last = null;
		for (int j = 0; j < 64; j++) {
			for (int i = 0; i < 64; i++) {
				int h = gen.getBaseHeight(-2048 + i * 64, -2048 + j * 64, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
				row[i] = h; n++; sum += h;
				if (h < lv.getSeaLevel()) sea++;
				if (h >= 110) hi++;
				if (h >= 160) peak++;
				if (i > 0 && Math.abs(h - row[i - 1]) >= 24 || last != null && Math.abs(h - last[i]) >= 24) steep++;
			}
			last = row.clone();
		}
		MyriadThunder.LOGGER.info("[audit] land ({}): mean {} , under the sea {}%, 110 up {}%, 160 up {}%, steep steps {}%", newLand(gen) ? "2.4.23 mountains" : "the game's", sum / n, sea * 100 / n, hi * 100 / n, peak * 100 / n, steep * 100 / n);
	}

	/* ------------------------------------------------------------------ the landforms (features, new worlds only) */

	/** One landform: kind is volcano, landslide or waterfall (worldgen/feature/*.json, type myriadthunder:landform). */
	public record Landform(String kind) implements Feature {
		public static final MapCodec<Landform> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("kind").forGetter(Landform::kind)).apply(i, Landform::new));
		@Override public MapCodec<Landform> codec() { return CODEC; }
		@Override public boolean place(WorldGenLevel lv, ChunkGenerator gen, RandomSource r, BlockPos at) {
			if (!newLand(gen)) return false;
			boolean done = switch (kind) {
				case "volcano" -> !sectLands(gen) && volcano(lv, r, at);   // 2.4.46: in a world with the sect lands, the volcanoes are the clusters
				case "landslide" -> landslide(lv, r, at);
				case "waterfall" -> waterfall(lv, r, at);
				case "sect_land" -> sectLands(gen) && SectLandDress.dress(lv, r, at);
				case "sect_dry" -> sectLands(gen) && landsV(gen) >= 3 && SectLandDress.dry(lv, at);
				default -> false;
			};
			if (done && SectAudit.ON) { MADE.merge(kind, 1, Integer::sum); if (kind.equals("volcano")) VOLCANOES.add(at.asLong()); }
			return done;
		}
	}

	/** The sites' boxes {x0, z0, x1, z1}, copied for the generation threads (a volcano is not made inside one); refreshed by {@link #refresh}. */
	static volatile int[][] SITE_BOXES = new int[0][];

	/** A sect whose grounds hold no volcano: all but the fire sects (Daniel, 2026-11-19: only where it suits the sect). */
	static boolean barred(WorldData.Site s) {
		if (!"sect".equals(s.kind) || s.sect == null) return false;
		var S = com.myriadthunder.core.Data.sect(s.sect);
		return S == null || S.el() != com.myriadthunder.core.Data.Element.FIRE;
	}

	/** Copy the sect sites' boxes for the generation threads (server thread, every five seconds). */
	public static void refresh(WorldData d) {
		int n = 0;
		for (WorldData.Site s : d.sites) if (barred(s)) n++;
		if (n == SITE_BOXES.length) return;
		int[][] b = new int[n][];
		int i = 0;
		for (WorldData.Site s : d.sites) if (barred(s) && i < n) b[i++] = new int[]{s.x0, s.z0, s.x1, s.z1};
		SITE_BOXES = b;
	}

	/** The audit's tally of landforms made, and where the volcanoes stand. */
	static final java.util.Map<String, Integer> MADE = new java.util.concurrent.ConcurrentHashMap<>();
	static final java.util.Set<Long> VOLCANOES = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/**
	 * The audit (MT_LANDFORMS=n): make the n by n chunks round the world's middle, then count the landforms made and
	 * any running lava round the volcanoes' craters (it should be 0).
	 */
	public static void sample(ServerLevel lv, int n) {
		long t0 = System.nanoTime();
		for (int cz = -n / 2; cz < n / 2; cz++) for (int cx = -n / 2; cx < n / 2; cx++) lv.getChunk(cx, cz);
		int running = 0, still = 0;
		for (long v : VOLCANOES) {
			BlockPos c = BlockPos.of(v);
			int top = lv.getHeight(Heightmap.Types.WORLD_SURFACE, c.getX(), c.getZ());
			for (int dz = -16; dz <= 16; dz++) for (int dx = -16; dx <= 16; dx++) for (int y = top - 30; y <= top + 2; y++) {
				var f = lv.getFluidState(new BlockPos(c.getX() + dx, y, c.getZ() + dz));
				if (!f.is(Fluids.LAVA)) continue;
				if (f.isSource()) still++; else running++;
			}
		}
		MyriadThunder.LOGGER.info("[audit] landforms in {} chunks ({} s): {}; volcano lava {} still, {} running; volcanoes at {}", n * n, (System.nanoTime() - t0) / 1_000_000_000, MADE, still, running,
			VOLCANOES.stream().limit(5).map(v -> BlockPos.of(v).toShortString()).toList());
	}

	/** Register the feature type and add the three landforms to the overworld's land (each does nothing in an old world). */
	public static void init() {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, MyriadThunder.id("landform"), Landform.CODEC);
		var land = BiomeSelectors.foundInOverworld().and(BiomeSelectors.tag(net.minecraft.tags.BiomeTags.IS_OCEAN).negate()).and(BiomeSelectors.tag(net.minecraft.tags.BiomeTags.IS_RIVER).negate());
		BiomeModifications.addFeature(land, GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("volcano"));
		BiomeModifications.addFeature(land, GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("landslide"));
		BiomeModifications.addFeature(land, GenerationStep.Decoration.FLUID_SPRINGS, placed("waterfall"));
		// 2.4.46: the sect lands' dress, every chunk, after the others in its step (Fable 74: an index that moves changes old worlds' decoration)
		BiomeModifications.addFeature(land, GenerationStep.Decoration.LOCAL_MODIFICATIONS, placed("sect_land"));
		// 2.4.50: the game's springs taken out of the rock round the courts (lands generation 3), last in their step. (Fable 79 A:
		// a step's features are sorted by id, not by these calls; "zz_" sorts it after waterfall, so no index moves in any world)
		BiomeModifications.addFeature(land, GenerationStep.Decoration.FLUID_SPRINGS, placed("zz_sect_dry"));
	}

	private static ResourceKey<PlacedFeature> placed(String id) { return ResourceKey.create(Registries.PLACED_FEATURE, MyriadThunder.id(id)); }

	/**
	 * 2.4.50: whether a column lies within reach of a sect's courts in lands generation 3 or later, where no waterfall is
	 * set: one in Poison's valley walls poured down into its cells. (Earlier generations keep theirs, so their worlds
	 * stay as they were.)
	 */
	static boolean courts(java.util.List<com.myriadthunder.core.SectLand.Land> lands, int x, int z) {
		for (com.myriadthunder.core.SectLand.Land l : lands)
			if (l.gen() >= 3 && l.kind() != com.myriadthunder.core.SectLand.Kind.WILD && Math.hypot(x - l.x(), z - l.z()) < com.myriadthunder.core.SectForms.COURTS + 90) return true;
		return false;
	}

	private static int ground(WorldGenLevel lv, int x, int z) { return lv.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z); }

	private static boolean soft(BlockState s) { return s.isAir() || s.canBeReplaced() || s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.tags.BlockTags.LOGS); }

	/**
	 * A volcano: a cone of basalt, blackstone and tuff 10 to 14 blocks round and 12 to 22 high on the land, a crater
	 * at its top holding a still pool of lava inside a rim (it has nowhere to run), magma about the crater. Rare.
	 */
	static boolean volcano(WorldGenLevel lv, RandomSource r, BlockPos at) {
		for (int[] b : SITE_BOXES) if (at.getX() >= b[0] - 16 && at.getX() <= b[2] + 16 && at.getZ() >= b[1] - 16 && at.getZ() <= b[3] + 16) return false;   // none in a sect's grounds but a fire sect's (Fable 57; Daniel)
		int R = 10 + r.nextInt(5), H = 12 + r.nextInt(11), c = 3, base = ground(lv, at.getX(), at.getZ());
		if (base <= lv.getSeaLevel() + 1) return false;
		// only on fairly even land, so the cone sits on the ground all round
		for (int a = 0; a < 8; a++) { double t = a * Math.PI / 4; if (Math.abs(ground(lv, at.getX() + (int) (Math.cos(t) * R), at.getZ() + (int) (Math.sin(t) * R)) - base) > 6) return false; }
		int peak = base + H;
		BlockState[] rock = {Blocks.BASALT.defaultBlockState(), Blocks.BLACKSTONE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.BASALT.defaultBlockState(), Blocks.SMOOTH_BASALT.defaultBlockState()};
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dz = -R; dz <= R; dz++) for (int dx = -R; dx <= R; dx++) {
			double d0 = Math.sqrt(dx * dx + dz * dz), d = d0 < c + 2 ? d0 : d0 + r.nextFloat() * 0.6;   // the crater and its rim are round, the foot ragged
			if (d > R) continue;
			int x = at.getX() + dx, z = at.getZ() + dz, g = ground(lv, x, z);
			int top = d < c ? peak - 3 : (int) Math.round(base + H * Math.pow(1 - d / R, 1.3));
			if (d >= c && d < c + 1.6) top = Math.max(top, peak - 1);   // the rim, wide enough that every lava block meets it
			for (int y = Math.min(g, top) - 2; y <= top; y++) {
				p.set(x, y, z);
				BlockState st = d < c + 2.5 && y >= top - 1 && r.nextFloat() < 0.35 ? Blocks.MAGMA_BLOCK.defaultBlockState() : rock[r.nextInt(rock.length)];
				lv.setBlock(p, st, 2);
			}
			// clear what grew where the cone now is, and above it
			for (int y = top + 1; y <= top + 12; y++) { p.set(x, y, z); if (!lv.getBlockState(p).isAir() && soft(lv.getBlockState(p))) lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2); }
			if (d < c) { p.set(x, peak - 2, z); lv.setBlock(p, Blocks.LAVA.defaultBlockState(), 2); }
		}
		return true;
	}

	/**
	 * An old landslide: below a steep slope, a fan of scree (gravel, cobble, andesite, coarse earth) laid on the ground
	 * down the fall line, widening as it goes, with a few boulders. Only where the land drops six blocks in eight.
	 */
	static boolean landslide(WorldGenLevel lv, RandomSource r, BlockPos at) {
		int h0 = ground(lv, at.getX(), at.getZ()), best = 0; double bx = 0, bz = 0;
		for (int a = 0; a < 8; a++) {
			double t = a * Math.PI / 4; int dx = (int) Math.round(Math.cos(t) * 8), dz = (int) Math.round(Math.sin(t) * 8);
			int drop = h0 - ground(lv, at.getX() + dx, at.getZ() + dz);
			if (drop > best) { best = drop; bx = Math.cos(t); bz = Math.sin(t); }
		}
		if (best < 6 || h0 <= lv.getSeaLevel()) return false;
		BlockState[] scree = {Blocks.GRAVEL.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState()};
		int len = 10 + r.nextInt(6);
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int k = 0; k <= len; k++) {
			double w = 1 + k * 0.3;
			for (double o = -w; o <= w; o += 1) {
				if (r.nextFloat() < 0.15 * Math.abs(o) / w) continue;   // a ragged edge
				int x = at.getX() + (int) Math.round(bx * k - bz * o), z = at.getZ() + (int) Math.round(bz * k + bx * o);
				if (Math.abs(x - at.getX()) > 15 || Math.abs(z - at.getZ()) > 15) continue;   // inside the chunks a feature may write
				int g = ground(lv, x, z);
				p.set(x, g - 1, z);
				if (!lv.getBlockState(p).isSolidRender()) continue;   // gravel only on firm ground
				lv.setBlock(p, scree[r.nextInt(scree.length)], 2);
				p.set(x, g, z);
				if (lv.getBlockState(p).canBeReplaced() && !lv.getBlockState(p).isAir() && lv.getFluidState(p).isEmpty()) lv.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
				if (k > len / 3 && r.nextFloat() < 0.04 && Math.abs(x - at.getX()) <= 14 && Math.abs(z - at.getZ()) <= 14) boulder(lv, r, x, g, z);   // Fable 57: a boulder's reach stays in the 3 by 3
			}
		}
		return true;
	}

	private static void boulder(WorldGenLevel lv, RandomSource r, int x, int y, int z) {
		BlockState[] st = {Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState()};
		int rad = 1 + r.nextInt(2);
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int dy = -1; dy <= rad; dy++) for (int dz = -rad; dz <= rad; dz++) for (int dx = -rad; dx <= rad; dx++)
			if (dx * dx + dy * dy + dz * dz <= rad * rad + 1) { p.set(x + dx, y + dy, z + dz); if (soft(lv.getBlockState(p)) && lv.getFluidState(p).isEmpty()) lv.setBlock(p, st[r.nextInt(st.length)], 2); }
	}

	/**
	 * A waterfall: a spring set into the face of a cliff (a drop of eight or more), two blocks under its lip, walled on
	 * every side but the open face, so the water pours out and down the cliff as the game's own springs do.
	 */
	static boolean waterfall(WorldGenLevel lv, RandomSource r, BlockPos at) {
		int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		java.util.List<com.myriadthunder.core.SectLand.Land> lands = landsV(lv.getLevel().getChunkSource().getGenerator()) >= 3 ? SectLandFunction.lands(lv.getLevel()) : java.util.List.of();
		for (int t = 0; t < 24; t++) {
			int x = at.getX() + r.nextInt(16) - 8, z = at.getZ() + r.nextInt(16) - 8, h = ground(lv, x, z);
			if (h <= lv.getSeaLevel() + 4) continue;
			if (courts(lands, x, z)) continue;
			for (int[] d : dirs) {
				int fx = x + d[0], fz = z + d[1];
				if (ground(lv, fx, fz) > h - 8) continue;
				int y = h - 3;
				BlockPos spring = new BlockPos(x, y, z), face = new BlockPos(fx, y, fz);
				if (!lv.getBlockState(face).isAir()) continue;
				BlockState over = lv.getBlockState(spring.above());
				// Fable 57: gravel or sand over the spring falls into it once the water moves, and plugs it
				boolean closed = lv.getBlockState(spring.below()).isSolidRender() && over.isSolidRender() && !(over.getBlock() instanceof net.minecraft.world.level.block.Fallable);
				for (int[] e : dirs) if (e != d && !lv.getBlockState(p.set(x + e[0], y, z + e[1])).isSolidRender()) closed = false;
				if (!closed) continue;
				lv.setBlock(spring, Blocks.WATER.defaultBlockState(), 2);
				lv.scheduleTick(spring, Fluids.WATER, 0);
				return true;
			}
		}
		return false;
	}
}
