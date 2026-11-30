package com.myriadthunder.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.SectLand;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 2.4.46: the sect lands in the world generator (Fable 74). A leaf of x and z only ({@code domainAxes} 5, rule T1), so
 * the compiler samples it once a column; the noise settings {@code myriadthunder:overworld2} mix it with the game's own
 * land in JSON by {@code lerp}: the weight w, the offset (H - 128) / 128 and the factor (rule W1). The lands come from
 * the world's seed through {@link #seedOf} (rule S1): the server reads the same with {@link #lands(net.minecraft.server.level.ServerLevel)}.
 */
public record SectLandFunction(String what, int v) implements DensityFunction {
	public static final Identifier ID = MyriadThunder.id("sect_land");
	public static final MapCodec<SectLandFunction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("what").forGetter(SectLandFunction::what),
		Codec.INT.optionalFieldOf("v", 1).forGetter(SectLandFunction::v)).apply(i, SectLandFunction::new));

	/** The lands of each world seed and generation, made once. */
	static final Map<String, List<SectLand.Land>> LANDS = new ConcurrentHashMap<>();

	public static void init() { Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, ID, CODEC); }

	public static List<SectLand.Land> lands(long seed) { return lands(seed, 1); }

	/** The lands of a seed and generation (2.4.47: 2 has every sect's; a world keeps the generation it was made with). */
	public static List<SectLand.Land> lands(long seed, int v) { return LANDS.computeIfAbsent(seed + "/" + Math.max(1, v), k -> SectLand.lands(seed, Math.max(1, v))); }

	/** The lands' seed from a world's positional random for {@link #ID}: the generator's and the server's are the same factory. */
	public static long seedOf(net.minecraft.world.level.levelgen.PositionalRandomFactory f) { return f.at(0, 0, 0).nextLong(); }

	/** The lands of a level's world (the server side of rule S1). */
	public static List<SectLand.Land> lands(net.minecraft.server.level.ServerLevel lv) {
		return lands(seedOf(lv.getChunkSource().randomState().getOrCreateRandomFactory(ID)), Landforms.landsV(lv.getChunkSource().getGenerator()));
	}

	@Override public DensitySampler compileSampler(CompileContext ctx) {
		List<SectLand.Land> l = lands(seedOf(ctx.createRandom(ID).forkPositional()), v);
		return new Sampler(what, l);
	}

	@Override public DensityFunction rewriteChildren(DfRewriteRule rule) { return this; }

	@Override public Interval range() {
		return switch (what) {
			case "weight" -> Interval.of(0, 1);
			case "factor" -> Interval.of(4, (float) SectLand.FACTOR_FLAT);
			case "temperature", "vegetation" -> Interval.of(-1, 1);
			default -> Interval.of(-1.5f, 1.5f);   // the offset of heights -64 to 320
		};
	}

	@Override public int domainAxes() { return 5; }

	@Override public MapCodec<? extends DensityFunction> codec() { return CODEC; }

	/** One sampler serves every generation thread: nothing in it changes. */
	record Sampler(String what, List<SectLand.Land> lands) implements DensitySampler {
		@Override public void sampleVolume(SamplerContext ctx, DensityBuffer buf, DensityVolume v) {
			for (int z = 0; z < v.sizeZ(); z++) {
				int bz = v.blockZ(z);
				for (int x = 0; x < v.sizeX(); x++) buf.setRange(v.indexUnchecked(x, 0, z), v.sizeY(), sampleValue(ctx, v.blockX(x), 0, bz));
			}
		}

		@Override public float sampleValue(SamplerContext ctx, int x, int y, int z) {
			return switch (what) {
				case "weight" -> (float) SectLand.at(lands, x, z)[1];
				case "factor" -> (float) SectLand.factor(lands, x, z);
				case "temperature", "vegetation" -> {
					SectLand.Land l = SectLand.landAt(lands, x, z);
					yield (float) SectLand.climate(l == null ? null : l.sect())[what.equals("temperature") ? 0 : 1];
				}
				default -> { double[] a = SectLand.at(lands, x, z); yield a[1] <= 0 ? 0f : (float) ((a[0] - 128) / 128); }
			};
		}
	}
}
