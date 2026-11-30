package com.myriadthunder.world;

import com.myriadthunder.core.SectLand;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 2.4.46: crops grow faster in the sects' fertile lands (Daniel 2026-11-19: volcanic soil, the lake's rivers). Once a
 * second, round each player in a world with the sect lands, each loaded chunk within {@link #REACH} gets a few more
 * random ticks on the top block of its columns, given only where that column is fertile. Crops sit on top, so the
 * extra ticks fall where they count: {@link #PICKS} a chunk a second is about {@link #BOOST} more growth.
 */
public final class Fertile {
	private Fertile() {}

	/** † Half again as fast; the chunks round a player that get it; extra picks a chunk a second (256 columns x 20 ticks x 3 x BOOST / 4096). */
	public static final double BOOST = 0.5;
	static final int REACH = 6, PICKS = (int) Math.round(256 * 20 * 3 * BOOST / 4096.0);

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 11) return;
		ServerLevel lv = server.overworld();
		if (!Landforms.sectLands(lv.getChunkSource().getGenerator()) || lv.players().isEmpty()) return;
		List<SectLand.Land> lands = SectLandFunction.lands(lv);
		RandomSource rnd = lv.getRandom();
		Set<Long> done = new HashSet<>();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (ServerPlayer pl : lv.players()) {
			SectLand.Land l = SectLand.landAt(lands, pl.getX(), pl.getZ());
			if (l == null || l.kind() == SectLand.Kind.WILD) continue;
			int pcx = pl.getBlockX() >> 4, pcz = pl.getBlockZ() >> 4;
			for (int cz = pcz - REACH; cz <= pcz + REACH; cz++) for (int cx = pcx - REACH; cx <= pcx + REACH; cx++) {
				if (!done.add(((long) cx << 32) ^ (cz & 0xFFFFFFFFL))) continue;
				LevelChunk c = lv.getChunkSource().getChunkNow(cx, cz);
				if (c == null) continue;
				for (int k = 0; k < PICKS; k++) {
					int x = rnd.nextInt(16), z = rnd.nextInt(16);
					int bx = (cx << 4) + x, bz = (cz << 4) + z;
					p.set(bx, c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), bz);
					BlockState s = c.getBlockState(p);
					if (!s.is(BlockTags.CROPS) || !s.isRandomlyTicking() || !SectLand.fertile(lands, bx, bz)) continue;
					s.randomTick(lv, p.immutable(), rnd);
				}
			}
		}
	}
}
