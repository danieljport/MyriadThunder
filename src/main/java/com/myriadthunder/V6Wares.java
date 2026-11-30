package com.myriadthunder;

import com.mojang.serialization.Codec;
import com.myriadthunder.block.DiningTableBlock;
import com.myriadthunder.block.ShapedBlock;
import com.myriadthunder.block.WallBannerBlock;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Version 6 registrations (wave 0, Sonnet thread). Everything here is inert: an item or block that exists, has a name
 * and a look. Behaviour is attached by the Opus thread (rules, right-click use, screens) and the Fable thread (siting).
 * Ids follow section 1.8 of the brief and never change once released.
 */
public final class V6Wares {
	private V6Wares() {}

	/** The eighteen sects of v6, then the legacy sect. The browser id "fist" is "ironmountain" here. */
	public static final String[] SECTS = {"thunder", "furnace", "sword", "frost", "verdant", "ironmountain", "bloodmoon", "poison", "soul", "wind",
		"vajra", "cauldron", "bagua", "evergreen", "starpalace", "taijisword", "phoenix", "dragon"};
	/** Scroll grades, 0 to 4. Talisman rarities share the same numbers: common, uncommon, rare, epic, legendary. */
	public static final String[] GRADE_IDS = {"mortal", "yellow", "mystic", "earth", "heaven"};

	/* data carried on stacks. myriadthunder:grade already exists (ModContent.GRADE): pills use it 1-based, scrolls and talismans 0 to 4 */
	public static final DataComponentType<String> METHOD = string("method");
	public static final DataComponentType<String> ABILITY = string("ability");
	public static final DataComponentType<String> SECT = string("sect");

	public static Item BLOOD_ESSENCE_PILL, BLOODLINE_AWAKENING_PILL, BODY_TEMPERING_PILL;
	public static Item ABILITY_SCROLL, METHOD_SCROLL, METHOD_FRAGMENT, SECT_TALISMAN, RESIDENCE_TOKEN, ROBE, JADE_SLIP, INVITATION, SEALED_LETTER, WANDERERS_JOURNAL,
		JADE, RAW_COLD_IRON, COLD_IRON_INGOT, METEORITE_STEEL_INGOT, GOLD_ESSENCE_COPPER_INGOT, SPIRIT_STEEL_INGOT, COTTON, SILK_CLOTH, JADE_SILK, COTTON_SEEDS, COTTON_ROBE, SILK_ROBE, JADE_SILK_ROBE;
	public static final Map<String, Item> TREASURE = new LinkedHashMap<>();
	public static final Map<String, Block> BANNER = new LinkedHashMap<>();
	public static final Map<String, Item> BANNER_ITEM = new LinkedHashMap<>();
	public static Block PRESSURE_DUMMY, BODY_TRIAL_PILLAR, TREASURE_PEDESTAL, AUCTION_BLOCK;
	public static Item PRESSURE_DUMMY_ITEM, BODY_TRIAL_PILLAR_ITEM, TREASURE_PEDESTAL_ITEM, AUCTION_BLOCK_ITEM;
	/** Hall tables: block state hall 0 to 3 (outer, inner, core, leader and elder residences). One block, one item, four looks. */
	public static Block DINING_TABLE, CLOUD_BLOCK, COURT_MARKER, NOTICE_BOARD, FESTIVAL_LANTERN, FESTIVAL_BANNER, WAR_BANNER, TRUCE_BANNER, SPIRIT_HERB, VEIN_HEART,
		JADE_ORE, DEEPSLATE_JADE_ORE, COLD_IRON_ORE, DEEPSLATE_COLD_IRON_ORE, JADE_TILES, JADE_PILLAR, JADE_FORMATION_CORE, COTTON_BUSH, LECTURE_PODIUM, INCENSE_BURNER,
		BARRIER_ARRAY, ATTACK_ARRAY, HEALING_ARRAY, SEALING_ARRAY, THERMAL_ARRAY, TRIBULATION_ARRAY, SACRIFICE_ARRAY, HERB_INFUSER;
	public static Item DINING_TABLE_ITEM, CLOUD_BLOCK_ITEM, COURT_MARKER_ITEM, NOTICE_BOARD_ITEM, FESTIVAL_LANTERN_ITEM, FESTIVAL_BANNER_ITEM, WAR_BANNER_ITEM, TRUCE_BANNER_ITEM, VEIN_HEART_ITEM,
		JADE_ORE_ITEM, DEEPSLATE_JADE_ORE_ITEM, COLD_IRON_ORE_ITEM, DEEPSLATE_COLD_IRON_ORE_ITEM, JADE_TILES_ITEM, JADE_PILLAR_ITEM, JADE_FORMATION_CORE_ITEM, LECTURE_PODIUM_ITEM, INCENSE_BURNER_ITEM,
		BARRIER_ARRAY_ITEM, ATTACK_ARRAY_ITEM, HEALING_ARRAY_ITEM, SEALING_ARRAY_ITEM, THERMAL_ARRAY_ITEM, TRIBULATION_ARRAY_ITEM, SACRIFICE_ARRAY_ITEM,
		BARRIER_TALISMAN, ATTACK_TALISMAN, HEALING_TALISMAN, SEALING_TALISMAN, FORMATION_TOKEN, HERB_INFUSER_ITEM;
	/** What the sects are built of (decorative): per sect id a roof tile with stairs and slab, plaster for walls, a lacquered pillar and paving. */
	public static final java.util.Map<String, Block> TILE = new java.util.LinkedHashMap<>(), TILE_STAIRS = new java.util.LinkedHashMap<>(), TILE_SLAB = new java.util.LinkedHashMap<>(),
		PLASTER = new java.util.LinkedHashMap<>(), PILLAR = new java.util.LinkedHashMap<>(), PAVING = new java.util.LinkedHashMap<>(),
		PAVE_STAIRS = new java.util.LinkedHashMap<>(), PAVE_SLAB = new java.util.LinkedHashMap<>();

	private static DataComponentType<String> string(String name) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id(name),
			DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
	}

	static void init() {
		BLOOD_ESSENCE_PILL = item("blood_essence_pill", p -> new Item(p.stacksTo(64).rarity(Rarity.EPIC)));
		BLOODLINE_AWAKENING_PILL = item("bloodline_awakening_pill", p -> new Item(p.stacksTo(64).rarity(Rarity.EPIC)));
		BODY_TEMPERING_PILL = item("body_tempering_pill", p -> new Item(p.stacksTo(64).rarity(Rarity.RARE)));
		ABILITY_SCROLL = item("ability_scroll", p -> new Item(p.stacksTo(16)));
		METHOD_SCROLL = item("method_scroll", p -> new Item(p.stacksTo(16)));
		METHOD_FRAGMENT = item("method_fragment", p -> new Item(p.stacksTo(64).rarity(Rarity.UNCOMMON)));
		SECT_TALISMAN = item("sect_talisman", p -> new Item(p.stacksTo(16)));
		RESIDENCE_TOKEN = item("residence_token", p -> new Item(p.stacksTo(1)));
		ROBE = item("robe", p -> new Item(p.stacksTo(1)));
		JADE_SLIP = item("jade_slip", p -> new JadeSlipItem(p.stacksTo(1)));
		INVITATION = item("invitation", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));   // 2.4.16: the winner of a town tournament is sent one; the peak and its direction are written on it by the game
		SEALED_LETTER = item("sealed_letter", p -> new Item(p.stacksTo(16)));   // 2.4.17: the letter of a mission to another sect; its name, lore and target are written by the game
		WANDERERS_JOURNAL = item("wanderers_journal", p -> new Item(p.stacksTo(1)));   // 2.4.18: the places a wanderer has been; Opus finds it by id and handles the right click
		for (String s : SECTS) TREASURE.put(s, item("sect_treasure_" + s, p -> new Item(p.stacksTo(1).rarity(Rarity.EPIC))));

		for (String s : SECTS) {
			Block b = block("sect_banner_" + s, WallBannerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.4f).sound(SoundType.WOOL).noOcclusion().noCollision());
			BANNER.put(s, b);
			BANNER_ITEM.put(s, blockItem("sect_banner_" + s, b, Rarity.COMMON));
		}
		PRESSURE_DUMMY = block("pressure_dummy", p -> new ShapedBlock(p, Block.column(12, 0, 16)),
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).noOcclusion());
		BODY_TRIAL_PILLAR = block("body_trial_pillar", p -> new ShapedBlock(p, Block.column(14, 0, 16)),
			BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(30f, 1200f).sound(SoundType.STONE).noOcclusion());
		TREASURE_PEDESTAL = block("treasure_pedestal", p -> new ShapedBlock(p, Block.column(14, 0, 14)),
			BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(30f, 1200f).sound(SoundType.STONE).lightLevel(s -> 6).noOcclusion());
		AUCTION_BLOCK = block("auction_block", p -> new ShapedBlock(p, Shapes.block()),
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0f).sound(SoundType.WOOD).noOcclusion());
		PRESSURE_DUMMY_ITEM = blockItem("pressure_dummy", PRESSURE_DUMMY, Rarity.COMMON);
		BODY_TRIAL_PILLAR_ITEM = blockItem("body_trial_pillar", BODY_TRIAL_PILLAR, Rarity.UNCOMMON);
		TREASURE_PEDESTAL_ITEM = blockItem("treasure_pedestal", TREASURE_PEDESTAL, Rarity.UNCOMMON);
		AUCTION_BLOCK_ITEM = blockItem("auction_block", AUCTION_BLOCK, Rarity.UNCOMMON);

		DINING_TABLE = block("dining_table", DiningTableBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).noOcclusion());
		DINING_TABLE_ITEM = blockItem("dining_table", DINING_TABLE, Rarity.COMMON);

		// soft white cloud the sect builder lays where it needs cloud as a block: nothing to bump into, light passes
		CLOUD_BLOCK = block("cloud_block", TransparentBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2f).sound(SoundType.WOOL).noOcclusion().noCollision());
		CLOUD_BLOCK_ITEM = blockItem("cloud_block", CLOUD_BLOCK, Rarity.COMMON);

		// the stele that names a court (S3), tier 0 to 3
		COURT_MARKER = block("court_marker", com.myriadthunder.block.CourtMarkerBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 8f).sound(SoundType.STONE).noOcclusion());
		COURT_MARKER_ITEM = blockItem("court_marker", COURT_MARKER, Rarity.COMMON);

		// the notice board (S2) of the sect offices and the sect itself
		NOTICE_BOARD = block("notice_board", com.myriadthunder.block.NoticeBoardBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f).sound(SoundType.WOOD).noOcclusion());
		NOTICE_BOARD_ITEM = blockItem("notice_board", NOTICE_BOARD, Rarity.COMMON);
		FESTIVAL_LANTERN = block("festival_lantern", p -> new ShapedBlock(p, Block.box(3, 0, 3, 13, 16, 13)),
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.3f).sound(SoundType.WOOL).lightLevel(st -> 13).noOcclusion());
		FESTIVAL_LANTERN_ITEM = blockItem("festival_lantern", FESTIVAL_LANTERN, Rarity.COMMON);
		FESTIVAL_BANNER = block("festival_banner", WallBannerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.4f).sound(SoundType.WOOL).noOcclusion().noCollision());
		FESTIVAL_BANNER_ITEM = blockItem("festival_banner", FESTIVAL_BANNER, Rarity.COMMON);
		WAR_BANNER = block("war_banner", WallBannerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.4f).sound(SoundType.WOOL).noOcclusion().noCollision());
		WAR_BANNER_ITEM = blockItem("war_banner", WAR_BANNER, Rarity.COMMON);
		TRUCE_BANNER = block("truce_banner", WallBannerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4f).sound(SoundType.WOOL).noOcclusion().noCollision());
		TRUCE_BANNER_ITEM = blockItem("truce_banner", TRUCE_BANNER, Rarity.COMMON);

		// the spirit herb crop and the vein heart (2.4.15)
		SPIRIT_HERB = block("spirit_herb", com.myriadthunder.block.SpiritHerbBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
		VEIN_HEART = block("vein_heart", com.myriadthunder.block.VeinHeartBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(50f, 1200f).sound(SoundType.AMETHYST).noOcclusion().lightLevel(com.myriadthunder.block.VeinHeartBlock::light));
		VEIN_HEART_ITEM = blockItem("vein_heart", VEIN_HEART, Rarity.RARE);

		materials();

		sectBuild();

		V6Particles.init();
		tabs();
		com.myriadthunder.world.SectLayouts.register();   // each sect's own look on the plot (needs the banner blocks above)
	}

	private static void sectBuild() {
		for (String id : SECTS) {
			BlockBehaviour.Properties stone = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE);
			Block tile = block(id + "_tile", Block::new, stone);
			TILE.put(id, tile);
			TILE_STAIRS.put(id, block(id + "_tile_stairs", p -> new net.minecraft.world.level.block.StairBlock(tile.defaultBlockState(), p),
				BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE)));
			TILE_SLAB.put(id, block(id + "_tile_slab", net.minecraft.world.level.block.SlabBlock::new,
				BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE)));
			PLASTER.put(id, block(id + "_plaster", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1.0f, 4f).sound(SoundType.STONE)));
			PILLAR.put(id, block(id + "_pillar", net.minecraft.world.level.block.RotatedPillarBlock::new,
				BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0f, 6f).sound(SoundType.WOOD)));
			PAVING.put(id, block(id + "_paving", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE)));
			Block pave = PAVING.get(id);
			PAVE_STAIRS.put(id, block(id + "_paving_stairs", p -> new net.minecraft.world.level.block.StairBlock(pave.defaultBlockState(), p),
				BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE)));
			PAVE_SLAB.put(id, block(id + "_paving_slab", net.minecraft.world.level.block.SlabBlock::new,
				BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5f, 6f).sound(SoundType.STONE)));
			for (Block b : new Block[] {tile, TILE_STAIRS.get(id), TILE_SLAB.get(id), PLASTER.get(id), PILLAR.get(id), PAVING.get(id), PAVE_STAIRS.get(id), PAVE_SLAB.get(id)})
				blockItem(BuiltInRegistries.BLOCK.getKey(b).getPath(), b, Rarity.COMMON);
		}
	}

	/* stacks: the one place that knows how a scroll, a fragment or a talisman is built */

	private static final Rarity[] GRADE_RARITY = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.EPIC};

	/** An ability scroll of grade 0 (mortal) to 4 (heaven). abilityId may be null for a blank scroll. */
	public static ItemStack abilityScroll(int grade, String abilityId) { return grade(new ItemStack(ABILITY_SCROLL), grade, ABILITY, abilityId); }
	public static ItemStack methodScroll(int grade, String methodId) { return grade(new ItemStack(METHOD_SCROLL), grade, METHOD, methodId); }
	/** A talisman of rarity 0 (common) to 4 (legendary), bound to a sect id, or null. */
	public static ItemStack talisman(int rarity, String sectId) { return grade(new ItemStack(SECT_TALISMAN), rarity, SECT, sectId); }
	public static ItemStack fragment(String methodId, int count) {
		ItemStack s = new ItemStack(METHOD_FRAGMENT, count);
		if (methodId != null) s.set(METHOD, methodId);
		return s;
	}

	/** A dining table item of hall 0 to 3: it places the block with that hall state and carries the hall's name. */
	public static ItemStack diningTable(int hall) {
		hall = Math.max(0, Math.min(3, hall));
		ItemStack s = new ItemStack(DINING_TABLE_ITEM);
		s.set(DataComponents.BLOCK_STATE, net.minecraft.world.item.component.BlockItemStateProperties.EMPTY.with(DiningTableBlock.HALL, hall));
		s.set(DataComponents.ITEM_NAME, Component.translatable("block.myriadthunder.dining_table.hall_" + hall));
		return s;
	}

	/** A court marker item of tier 0 to 3: it places the block with that tier and carries the court's name. */
	public static ItemStack courtMarker(int tier) {
		tier = Math.max(0, Math.min(3, tier));
		ItemStack s = new ItemStack(COURT_MARKER_ITEM);
		s.set(DataComponents.BLOCK_STATE, net.minecraft.world.item.component.BlockItemStateProperties.EMPTY.with(com.myriadthunder.block.CourtMarkerBlock.TIER, tier));
		s.set(DataComponents.ITEM_NAME, Component.translatable("block.myriadthunder.court_marker.tier_" + tier));
		return s;
	}

	static Rarity gradeRarity(int g) { return GRADE_RARITY[Math.max(0, Math.min(4, g))]; }

	private static ItemStack grade(ItemStack s, int g, DataComponentType<String> idType, String id) {
		g = Math.max(0, Math.min(4, g));
		s.set(ModContent.GRADE, g);
		s.set(DataComponents.RARITY, GRADE_RARITY[g]);
		if (id != null) s.set(idType, id);
		return s;
	}

	static void addMainTabItems(net.minecraft.world.item.CreativeModeTab.Output out) {
		out.accept(new ItemStack(BLOOD_ESSENCE_PILL));
		out.accept(new ItemStack(BLOODLINE_AWAKENING_PILL));
		out.accept(new ItemStack(BODY_TEMPERING_PILL));
	}


	/** 2.4.19 and 2.4.20: jade, cold iron and the metals, cotton and cloth, three robes, the cotton bush, and the lecture podium and incense burner. */
	private static void materials() {
		var stone = BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.STONE);
		var deep = BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE);
		JADE_ORE = block("jade_ore", p -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1, 5), p), stone);
		DEEPSLATE_JADE_ORE = block("deepslate_jade_ore", p -> new net.minecraft.world.level.block.DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1, 5), p),
			BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
		COLD_IRON_ORE = block("cold_iron_ore", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.STONE));
		DEEPSLATE_COLD_IRON_ORE = block("deepslate_cold_iron_ore", Block::new, deep);
		JADE_TILES = block("jade_tiles", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(1.5f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE));
		JADE_PILLAR = block("jade_pillar", net.minecraft.world.level.block.RotatedPillarBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(1.5f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE));
		JADE_FORMATION_CORE = block("jade_formation_core", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 7));
		COTTON_BUSH = block("cotton_bush", com.myriadthunder.block.CottonBushBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
		LECTURE_PODIUM = block("lecture_podium", com.myriadthunder.block.LecturePodiumBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(SoundType.WOOD).noOcclusion());
		INCENSE_BURNER = block("incense_burner", com.myriadthunder.block.IncenseBurnerBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.5f, 3.0f).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 4));
		JADE_ORE_ITEM = blockItem("jade_ore", JADE_ORE, Rarity.UNCOMMON);
		DEEPSLATE_JADE_ORE_ITEM = blockItem("deepslate_jade_ore", DEEPSLATE_JADE_ORE, Rarity.UNCOMMON);
		COLD_IRON_ORE_ITEM = blockItem("cold_iron_ore", COLD_IRON_ORE, Rarity.UNCOMMON);
		DEEPSLATE_COLD_IRON_ORE_ITEM = blockItem("deepslate_cold_iron_ore", DEEPSLATE_COLD_IRON_ORE, Rarity.UNCOMMON);
		JADE_TILES_ITEM = blockItem("jade_tiles", JADE_TILES, Rarity.COMMON);
		JADE_PILLAR_ITEM = blockItem("jade_pillar", JADE_PILLAR, Rarity.COMMON);
		JADE_FORMATION_CORE_ITEM = blockItem("jade_formation_core", JADE_FORMATION_CORE, Rarity.UNCOMMON);
		LECTURE_PODIUM_ITEM = blockItem("lecture_podium", LECTURE_PODIUM, Rarity.COMMON);
		INCENSE_BURNER_ITEM = blockItem("incense_burner", INCENSE_BURNER, Rarity.COMMON);
		formations();
		largeDoors();

		JADE = item("jade", p -> new Item(p.stacksTo(64).rarity(Rarity.UNCOMMON)));
		RAW_COLD_IRON = item("raw_cold_iron", p -> new Item(p.stacksTo(64)));
		COLD_IRON_INGOT = item("cold_iron_ingot", p -> new Item(p.stacksTo(64)));
		METEORITE_STEEL_INGOT = item("meteorite_steel_ingot", p -> new Item(p.stacksTo(64).rarity(Rarity.RARE)));
		GOLD_ESSENCE_COPPER_INGOT = item("gold_essence_copper_ingot", p -> new Item(p.stacksTo(64).rarity(Rarity.UNCOMMON)));
		SPIRIT_STEEL_INGOT = item("spirit_steel_ingot", p -> new Item(p.stacksTo(64).rarity(Rarity.RARE)));
		COTTON = item("cotton", p -> new Item(p.stacksTo(64)));
		SILK_CLOTH = item("silk_cloth", p -> new Item(p.stacksTo(64)));
		JADE_SILK = item("jade_silk", p -> new Item(p.stacksTo(64).rarity(Rarity.UNCOMMON)));
		ResourceKey<Item> seedKey = ResourceKey.create(Registries.ITEM, MyriadThunder.id("cotton_seeds"));
		COTTON_SEEDS = Registry.register(BuiltInRegistries.ITEM, seedKey, new BlockItem(COTTON_BUSH, new Item.Properties().setId(seedKey).useItemDescriptionPrefix()));
		Wares.ALL.add(COTTON_SEEDS);
		// three robes in the chest slot: the armour of leather, chain and iron; they carry no sect
		COTTON_ROBE = robe("cotton_robe", 3, 80, Rarity.COMMON, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER);
		SILK_ROBE = robe("silk_robe", 5, 240, Rarity.UNCOMMON, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_CHAIN);
		JADE_SILK_ROBE = robe("jade_silk_robe", 6, 240, Rarity.RARE, net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON);
	}

	private static Item robe(String name, int armour, int durability, Rarity rarity, net.minecraft.core.Holder<net.minecraft.sounds.SoundEvent> sound) {
		ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> asset = ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, MyriadThunder.id(name));
		return item(name, p -> new Item(p.stacksTo(1).durability(durability).rarity(rarity)
			.attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder().add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
				new net.minecraft.world.entity.ai.attributes.AttributeModifier(MyriadThunder.id("armor." + name), armour, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE),
				net.minecraft.world.entity.EquipmentSlotGroup.CHEST).build())
			.component(net.minecraft.core.component.DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.CHEST)
				.setEquipSound(sound).setAsset(asset).build())));
	}

	/** 2.4.25 Formations I: the four array cores (one factory for all four, so the block class can be swapped in one place), four paper talismans and the formation token. */
	private static final Function<BlockBehaviour.Properties, Block> ARRAY_CORE = com.myriadthunder.block.ArrayBlock::new;

	private static Block arrayCore(String id, int light) {
		return block(id, ARRAY_CORE, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).noOcclusion().lightLevel(s -> light));
	}

	/** 2.4.28: the large doors, one block per door (a block's states are the parts of one leaf), three block classes by size, one factory line each. */
	private static final Function<BlockBehaviour.Properties, Block> TALL_DOOR = com.myriadthunder.block.LargeDoorBlock.Tall::new,
		GRAND_DOOR = com.myriadthunder.block.LargeDoorBlock.Grand::new, COLOSSAL_GATE = com.myriadthunder.block.LargeDoorBlock.Colossal::new;
	/** door id (tall_door_spruce, grand_door_cherry, colossal_gate_bronze ...) to its block and its item */
	public static final java.util.Map<String, Block> LARGE_DOOR = new java.util.LinkedHashMap<>();
	public static final java.util.Map<String, Item> LARGE_DOOR_ITEM = new java.util.LinkedHashMap<>();

	private static void largeDoors() {
		String[] wood = {"dark_oak", "spruce", "cherry", "red_lacquer"};
		for (String st : wood) {
			MapColor col = switch (st) { case "dark_oak" -> MapColor.COLOR_BROWN; case "spruce" -> MapColor.PODZOL; case "cherry" -> MapColor.TERRACOTTA_WHITE; default -> MapColor.CRIMSON_STEM; };
			for (String kind : new String[]{"tall", "grand"}) {
				String id = kind + "_door_" + st;
				Block b = block(id, kind.equals("tall") ? TALL_DOOR : GRAND_DOOR, BlockBehaviour.Properties.of().mapColor(col).strength(3.0f).sound(SoundType.WOOD).noOcclusion().ignitedByLava().pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
				LARGE_DOOR.put(id, b); LARGE_DOOR_ITEM.put(id, blockItem(id, b, Rarity.COMMON));
			}
		}
		for (String g : new String[]{"red_lacquer", "bronze", "stone"}) {
			String id = "colossal_gate_" + g;
			Block b = block(id, COLOSSAL_GATE, BlockBehaviour.Properties.of().mapColor(g.equals("red_lacquer") ? MapColor.CRIMSON_STEM : g.equals("bronze") ? MapColor.WARPED_STEM : MapColor.STONE)
				.strength(-1.0f, 3600000.0f).sound(g.equals("stone") ? SoundType.STONE : SoundType.COPPER).noOcclusion().noLootTable());
			LARGE_DOOR.put(id, b); LARGE_DOOR_ITEM.put(id, blockItem(id, b, Rarity.EPIC));
		}
	}

	/** 2.4.26: the herb infuser of the great bath: one factory line for its block class. */
	private static final Function<BlockBehaviour.Properties, Block> INFUSER = com.myriadthunder.block.InfuserBlock::new;

	/** 2.4.29: spiritual gear by id (helm, vest, greaves, boots, ring, pendant, belt clasp): one item each, with the qi component full and the gear slot kind. */
	public static final java.util.Map<String, Item> GEAR_ITEM = new java.util.LinkedHashMap<>();

	private static void gear() {
		String[][] armour = {{"cold_iron", "400", "UNCOMMON"}, {"meteorite_steel", "900", "RARE"}, {"spirit_steel", "2000", "EPIC"}};
		String[][] pieces = {{"helm", "head"}, {"vest", "body"}, {"legs", "legs"}, {"boots", "feet"}};
		for (String[] m : armour) for (String[] pc : pieces) {
			String id = m[0] + "_spirit_" + (pc[0].equals("legs") ? "greaves" : pc[0]);
			gearItem(id, pc[1], Integer.parseInt(m[1]), Rarity.valueOf(m[2]));
		}
		String[][] acc = {{"cold_iron", "400", "UNCOMMON"}, {"jade", "900", "RARE"}, {"spirit_steel", "2000", "EPIC"}};
		String[][] kinds = {{"ring", "ring"}, {"pendant", "pendant"}, {"belt_clasp", "belt"}};
		for (String[] m : acc) for (String[] k : kinds) gearItem(m[0] + "_" + k[0], k[1], Integer.parseInt(m[1]), Rarity.valueOf(m[2]));
	}

	private static void gearItem(String id, String kind, int durability, Rarity rarity) {
		float qi = (float) com.myriadthunder.core.Materials.qiMax(id);
		GEAR_ITEM.put(id, item(id, p -> new Item(p.stacksTo(1).durability(durability).rarity(rarity)
			.component(ModContent.QI, new ModContent.Qi(qi, qi)).component(ModContent.GEAR, kind))));
	}

	/** 2.4.32: the storage items (qiankun pouch, spatial ring, sumeru ring); worn in the storage slot, right-click opens the storage. */
	public static final java.util.Map<String, Item> STORAGE_ITEM = new java.util.LinkedHashMap<>();

	private static void storage() {
		String[][] all = {{"qiankun_pouch", "UNCOMMON"}, {"spatial_ring", "RARE"}, {"sumeru_ring", "EPIC"}};
		for (String[] a : all) STORAGE_ITEM.put(a[0], item(a[0], p -> new com.myriadthunder.SpiritStorage.StorageItem(p.stacksTo(1).rarity(Rarity.valueOf(a[1]))
			.component(ModContent.GEAR, "storage"))));
	}

	private static void formations() {
		gear();
		storage();
		HERB_INFUSER = block("herb_infuser", INFUSER, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0f, 3.0f).requiresCorrectToolForDrops().sound(SoundType.COPPER).noOcclusion().lightLevel(s -> 7));
		HERB_INFUSER_ITEM = blockItem("herb_infuser", HERB_INFUSER, Rarity.COMMON);
		BARRIER_ARRAY = arrayCore("barrier_array", 6);
		ATTACK_ARRAY = arrayCore("attack_array", 6);
		HEALING_ARRAY = arrayCore("healing_array", 6);
		SEALING_ARRAY = arrayCore("sealing_array", 4);
		THERMAL_ARRAY = arrayCore("thermal_array", 8);
		TRIBULATION_ARRAY = arrayCore("tribulation_array", 6);
		SACRIFICE_ARRAY = arrayCore("sacrifice_array", 4);
		BARRIER_ARRAY_ITEM = blockItem("barrier_array", BARRIER_ARRAY, Rarity.UNCOMMON);
		ATTACK_ARRAY_ITEM = blockItem("attack_array", ATTACK_ARRAY, Rarity.UNCOMMON);
		HEALING_ARRAY_ITEM = blockItem("healing_array", HEALING_ARRAY, Rarity.UNCOMMON);
		SEALING_ARRAY_ITEM = blockItem("sealing_array", SEALING_ARRAY, Rarity.UNCOMMON);
		THERMAL_ARRAY_ITEM = blockItem("thermal_array", THERMAL_ARRAY, Rarity.UNCOMMON);
		TRIBULATION_ARRAY_ITEM = blockItem("tribulation_array", TRIBULATION_ARRAY, Rarity.UNCOMMON);
		SACRIFICE_ARRAY_ITEM = blockItem("sacrifice_array", SACRIFICE_ARRAY, Rarity.UNCOMMON);
		BARRIER_TALISMAN = item("barrier_talisman", p -> new Item(p.stacksTo(16)));
		ATTACK_TALISMAN = item("attack_talisman", p -> new Item(p.stacksTo(16)));
		HEALING_TALISMAN = item("healing_talisman", p -> new Item(p.stacksTo(16)));
		SEALING_TALISMAN = item("sealing_talisman", p -> new Item(p.stacksTo(16)));
		FORMATION_TOKEN = item("formation_token", p -> new Item(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
	}

	private static void tabs() {
		tab("scrolls", ABILITY_SCROLL, out -> {
			for (int g = 0; g < 5; g++) out.accept(abilityScroll(g, null));
			for (int g = 0; g < 5; g++) out.accept(methodScroll(g, null));
			out.accept(fragment(null, 1));
			out.accept(new ItemStack(JADE_SLIP));
			out.accept(new ItemStack(INVITATION));
			out.accept(new ItemStack(SEALED_LETTER));
			out.accept(new ItemStack(WANDERERS_JOURNAL));
			for (int g = 0; g < 5; g++) out.accept(talisman(g, null));
			for (int r = 0; r < 3; r++) { ItemStack t = new ItemStack(RESIDENCE_TOKEN); t.set(ModContent.RESIDENCE_RANK, r); out.accept(t); }   // blank tokens, needle spinning
		});
		tab("materials", JADE, out -> {
			for (Item i : new Item[]{JADE, RAW_COLD_IRON, COLD_IRON_INGOT, METEORITE_STEEL_INGOT, GOLD_ESSENCE_COPPER_INGOT, SPIRIT_STEEL_INGOT, COTTON, SILK_CLOTH, JADE_SILK, COTTON_SEEDS, COTTON_ROBE, SILK_ROBE, JADE_SILK_ROBE, JADE_ORE_ITEM, DEEPSLATE_JADE_ORE_ITEM, COLD_IRON_ORE_ITEM, DEEPSLATE_COLD_IRON_ORE_ITEM, JADE_TILES_ITEM, JADE_PILLAR_ITEM, JADE_FORMATION_CORE_ITEM}) out.accept(new ItemStack(i));
		});
		tab("formations", BARRIER_ARRAY_ITEM, out -> {
			for (Item i : new Item[]{BARRIER_ARRAY_ITEM, ATTACK_ARRAY_ITEM, HEALING_ARRAY_ITEM, SEALING_ARRAY_ITEM, THERMAL_ARRAY_ITEM, TRIBULATION_ARRAY_ITEM, SACRIFICE_ARRAY_ITEM, BARRIER_TALISMAN, ATTACK_TALISMAN, HEALING_TALISMAN, SEALING_TALISMAN, FORMATION_TOKEN}) out.accept(new ItemStack(i));
		});
		tab("spirit_gear", GEAR_ITEM.get("spirit_steel_spirit_helm"), out -> { for (Item i : GEAR_ITEM.values()) out.accept(new ItemStack(i)); for (Item i : STORAGE_ITEM.values()) out.accept(new ItemStack(i)); });
		tab("uniforms", ROBE, out -> { for (com.myriadthunder.core.Data.Sect sc : com.myriadthunder.core.Data.ALL_SECTS) for (int r = 0; r < 3; r++) out.accept(ModContent.robe(sc.id(), r)); });
		tab("treasures", TREASURE.get("sword"), out -> {
			for (Item t : TREASURE.values()) out.accept(new ItemStack(t));
			out.accept(new ItemStack(TREASURE_PEDESTAL_ITEM));
		});
		tab("sect_building", TILE.get("thunder").asItem(), out -> {
			for (String id : SECTS) for (java.util.Map<String, Block> m : java.util.List.of(TILE, TILE_STAIRS, TILE_SLAB, PLASTER, PILLAR, PAVING, PAVE_STAIRS, PAVE_SLAB)) out.accept(new ItemStack(m.get(id).asItem()));
			for (Item d : LARGE_DOOR_ITEM.values()) out.accept(new ItemStack(d));
		});
		tab("banners", BANNER_ITEM.get("thunder"), out -> { for (Item b : BANNER_ITEM.values()) out.accept(new ItemStack(b)); });
		tab("stations", PRESSURE_DUMMY_ITEM, out -> {
			for (Item s : Wares.STATION_ITEM.values()) out.accept(new ItemStack(s));
			out.accept(new ItemStack(PRESSURE_DUMMY_ITEM));
			out.accept(new ItemStack(BODY_TRIAL_PILLAR_ITEM));
			out.accept(new ItemStack(TREASURE_PEDESTAL_ITEM));
			out.accept(new ItemStack(AUCTION_BLOCK_ITEM));
			for (int h = 0; h < 4; h++) out.accept(diningTable(h));
			out.accept(new ItemStack(CLOUD_BLOCK_ITEM));
			for (int t = 0; t < 4; t++) out.accept(courtMarker(t));
			out.accept(new ItemStack(NOTICE_BOARD_ITEM));
			out.accept(new ItemStack(LECTURE_PODIUM_ITEM)); out.accept(new ItemStack(INCENSE_BURNER_ITEM)); out.accept(new ItemStack(HERB_INFUSER_ITEM));
			out.accept(new ItemStack(FESTIVAL_LANTERN_ITEM)); out.accept(new ItemStack(FESTIVAL_BANNER_ITEM)); out.accept(new ItemStack(WAR_BANNER_ITEM)); out.accept(new ItemStack(TRUCE_BANNER_ITEM)); out.accept(new ItemStack(VEIN_HEART_ITEM));
		});
	}

	private static void tab(String id, Item icon, java.util.function.Consumer<net.minecraft.world.item.CreativeModeTab.Output> items) {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MyriadThunder.id(id), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.myriadthunder." + id))
			.icon(() -> new ItemStack(icon))
			.displayItems((params, out) -> items.accept(out))
			.build());
	}

	private static Item item(String name, Function<Item.Properties, Item> f) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		Item it = Registry.register(BuiltInRegistries.ITEM, key, f.apply(new Item.Properties().setId(key)));
		Wares.ALL.add(it);
		return it;
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MyriadThunder.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, f.apply(props.setId(key)));
	}

	private static Item blockItem(String name, Block b, Rarity rarity) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		Item it = Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(b, new Item.Properties().setId(key).useBlockDescriptionPrefix().rarity(rarity)));
		Wares.ALL.add(it);
		return it;
	}
}
