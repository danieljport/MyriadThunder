package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Data;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 2.5.1.2: the building palette a named family's home wears for any of the nineteen sects: the materials of the sect's own
 * look (SectLayouts), as its office in a town wears them. Plan generation 17 (2.5.1.1) could draw only the nine sects
 * SectPlan.pal knows; its towns keep that rule. The look is taken at a fixed plan generation, so a later change to a sect's
 * look under a newer generation never reaches a family home already drawn.
 */
final class FamilyLooks {
	private FamilyLooks() {}

	/** The plan generation the sects' looks are read at for family homes. */
	static final int LOOK_V = 18;
	private static final Map<String, Pal> CACHE = new ConcurrentHashMap<>();

	/** The palette of a sect's look, or the plain town palette ("" or an unknown id). */
	static Pal pal(String sect) {
		if (sect == null || sect.isEmpty() || Data.sect(sect) == null) return SectPlan.pal("");
		return CACHE.computeIfAbsent(sect, id -> {
			WorldData.Site fake = new WorldData.Site();
			fake.sect = id; fake.id = "family_look_" + id; fake.kind = "sect"; fake.seed = 0; fake.planV = LOOK_V;
			return BlueprintSect.layout(fake).palette(fake).pal();
		});
	}

	/**
	 * 2.5.1.6 (plan generation 20, Daniel 2026-11-25: "remove any emblems on it, but keep the colour scheme"): the five sect
	 * blocks that carry a sect's mark, each with the plain block of its colour a family home wears instead. Thunder's tiles
	 * (lightning) go to deepslate tiles, Blood Moon's (the crescent) to red nether bricks, and the Taiji Sword (yin and yang),
	 * Bagua (trigrams) and Star Palace (stars) pavings to polished andesite, smooth stone and blue terracotta. Stairs and
	 * slabs follow their block.
	 */
	static final String[][] MARKED = {{"thunder", "tile"}, {"bloodmoon", "tile"}, {"taijisword", "paving"}, {"bagua", "paving"}, {"starpalace", "paving"}};
	private static volatile Map<Block, Block> plainOf;

	/** Each marked block (with its stairs and slab) and the plain block that stands for it. */
	static Map<Block, Block> plainOf() {
		Map<Block, Block> m = plainOf;
		if (m != null) return m;
		m = new java.util.HashMap<>();
		Block[][] to = {
			{Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB},
			{Blocks.RED_NETHER_BRICKS, Blocks.RED_NETHER_BRICK_STAIRS, Blocks.RED_NETHER_BRICK_SLAB},
			{Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB},
			{Blocks.SMOOTH_STONE, Blocks.STONE_STAIRS, Blocks.SMOOTH_STONE_SLAB},
			{Blocks.DYED_TERRACOTTA.pick(net.minecraft.world.item.DyeColor.BLUE), Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB}};
		for (int i = 0; i < MARKED.length; i++) {
			String id = MARKED[i][0];
			boolean tile = MARKED[i][1].equals("tile");
			Block full = (tile ? V6Wares.TILE : V6Wares.PAVING).get(id), stair = (tile ? V6Wares.TILE_STAIRS : V6Wares.PAVE_STAIRS).get(id), slab = (tile ? V6Wares.TILE_SLAB : V6Wares.PAVE_SLAB).get(id);
			if (full != null) m.put(full, to[i][0]);
			if (stair != null) m.put(stair, to[i][1]);
			if (slab != null) m.put(slab, to[i][2]);
		}
		return plainOf = m;
	}

	/** A block in its plain form: the plain block for a marked one, else itself. */
	static Block plain(Block b) { return plainOf().getOrDefault(b, b); }

	private static BlockState plain(BlockState s) {
		Block to = plainOf().get(s.getBlock());
		return to == null ? s : to.defaultBlockState();
	}

	/** A family home's palette with no sect's mark on it: every marked block swapped for its plain one, the rest as it was. */
	static Pal plain(Pal p) {
		return new Pal(plain(p.rs()), plain(p.rslab()), plain(p.rfull()), plain(p.pillar()), plain(p.wall()), plain(p.base()), plain(p.floor()), plain(p.beam()), plain(p.fence()), p.accent());
	}
}
