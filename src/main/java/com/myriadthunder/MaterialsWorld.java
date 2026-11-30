package com.myriadthunder;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * The world side of 2.4.19: the two ores are added to every overworld biome (the features themselves are data: worldgen/configured_feature and
 * placed_feature), and cotton seeds turn up from grass at a low rate. New chunks only: nothing already generated changes.
 */
public final class MaterialsWorld {
	private MaterialsWorld() {}

	static final float GRASS_SEED_CHANCE = 0.03f;

	public static void init() {
		for (String f : new String[]{"jade_ore", "cold_iron_ore"}) {
			ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, MyriadThunder.id(f));
			BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES, key);
		}
		LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
			String path = key.identifier().toString();
			if (path.equals("minecraft:blocks/short_grass") || path.equals("minecraft:blocks/tall_grass"))
				builder.pool(LootPool.lootPool().add(LootItem.lootTableItem(V6Wares.COTTON_SEEDS)).when(LootItemRandomChanceCondition.randomChance(GRASS_SEED_CHANCE)).build());
		});
	}
}
