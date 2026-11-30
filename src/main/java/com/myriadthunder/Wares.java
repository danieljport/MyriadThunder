package com.myriadthunder;

import com.myriadthunder.block.BathBlock;
import com.myriadthunder.block.FormationBlock;
import com.myriadthunder.block.ShapedBlock;
import com.myriadthunder.block.StationBlock;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.WeaponKind;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** What a cultivator shapes the world with: qi crystals, vein stone, mats, formations, the herbal bath, sect furnishings and weapons. */
public final class Wares {
	private Wares() {}

	public static final String[] GRADE_IDS = {"lowest", "low", "medium", "high", "supreme", "immortal"};
	public static final String[] MAT_IDS = {"reed_mat", "silk_mat", "jade_mat"};
	public static final String[] STATIONS = {"ancestral_tablet", "mission_board", "sect_vault", "trial_stele", "sword_grave", "seal_stone", "scripture_shelf", "spirit_forge"};

	public static final Block[] CRYSTAL = new Block[6], VEIN = new Block[6], MAT = new Block[3];
	public static final Item[] CRYSTAL_ITEM = new Item[6], VEIN_ITEM = new Item[6], MAT_ITEM = new Item[3];
	public static Block FORMATION, BATH;
	public static Item FORMATION_ITEM, BATH_ITEM;
	public static final Map<String, Block> STATION = new LinkedHashMap<>();
	public static final Map<String, Item> STATION_ITEM = new LinkedHashMap<>();
	public static final Item[][] WEAPON = new Item[WeaponKind.values().length][3];
	public static final ToolMaterial[] MATERIAL = {
		new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, Data.WEAPON_DURABILITY[0], 6.0f, (float) Data.WEAPON_BONUS[0], 16, ItemTags.IRON_TOOL_MATERIALS),
		new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, Data.WEAPON_DURABILITY[1], 8.0f, (float) Data.WEAPON_BONUS[1], 18, ItemTags.DIAMOND_TOOL_MATERIALS),
		new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, Data.WEAPON_DURABILITY[2], 9.0f, (float) Data.WEAPON_BONUS[2], 22, ItemTags.GOLD_TOOL_MATERIALS),
	};

	private static final Map<Block, Integer> CRYSTAL_GRADE = new IdentityHashMap<>(), MAT_GRADE = new IdentityHashMap<>(), VEIN_GRADE = new IdentityHashMap<>();
	static final List<Item> ALL = new ArrayList<>();

	static void init() {
		for (int g = 0; g < 6; g++) {
			final int gg = g;
			CRYSTAL[g] = block("qi_crystal_" + GRADE_IDS[g], p -> new ShapedBlock(p, Block.column(10, 0, 13)),
				BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(1.0f).sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 5 + 2 * gg).noOcclusion());
			CRYSTAL_ITEM[g] = blockItem("qi_crystal_" + GRADE_IDS[g], CRYSTAL[g], g >= 4 ? Rarity.EPIC : g >= 3 ? Rarity.RARE : g >= 2 ? Rarity.UNCOMMON : Rarity.COMMON);
			CRYSTAL_GRADE.put(CRYSTAL[g], g);
			VEIN[g] = block("spirit_vein_" + GRADE_IDS[g], Block::new,
				BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f + g, 6.0f + 2 * g).sound(SoundType.AMETHYST).lightLevel(s -> 4 + 2 * gg).requiresCorrectToolForDrops());
			VEIN_ITEM[g] = blockItem("spirit_vein_" + GRADE_IDS[g], VEIN[g], Rarity.COMMON);
			VEIN_GRADE.put(VEIN[g], g);
		}
		for (int m = 0; m < 3; m++) {
			MAT[m] = block(MAT_IDS[m], p -> new ShapedBlock(p, Block.column(16, 0, 1)),
				BlockBehaviour.Properties.of().mapColor(m == 2 ? MapColor.EMERALD : MapColor.WOOL).strength(m == 2 ? 1.5f : 0.2f).sound(m == 2 ? SoundType.STONE : SoundType.WOOL).noOcclusion());
			MAT_ITEM[m] = blockItem(MAT_IDS[m], MAT[m], m == 2 ? Rarity.RARE : m == 1 ? Rarity.UNCOMMON : Rarity.COMMON);
			MAT_GRADE.put(MAT[m], m);
		}
		FORMATION = block("formation_core", FormationBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2.5f).sound(SoundType.STONE).lightLevel(s -> 10).noOcclusion());
		FORMATION_ITEM = blockItem("formation_core", FORMATION, Rarity.UNCOMMON);
		BATH = block("herbal_bath", BathBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD).noOcclusion());
		BATH_ITEM = blockItem("herbal_bath", BATH, Rarity.COMMON);
		for (String k : STATIONS) {
			VoxelShape shape = switch (k) {
				case "ancestral_tablet" -> Block.column(12, 0, 16);
				case "sword_grave" -> Block.column(10, 0, 16);
				case "trial_stele" -> Block.column(14, 0, 16);
				default -> null;
			};
			boolean light = k.equals("seal_stone") || k.equals("spirit_forge") || k.equals("ancestral_tablet");
			// sect furnishings cannot be carried off by hand: they are as hard as the halls they stand in
			Block b = block(k, p -> new StationBlock(p, k, shape), BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(30f, 1200f).sound(SoundType.STONE).lightLevel(s -> light ? 9 : 0).noOcclusion());
			STATION.put(k, b);
			STATION_ITEM.put(k, blockItem(k, b, Rarity.UNCOMMON));
		}
		for (WeaponKind k : WeaponKind.values()) for (int g = 0; g < 3; g++) {
			final int gg = g;
			Rarity rar = g == 2 ? Rarity.EPIC : g == 1 ? Rarity.RARE : Rarity.UNCOMMON;
			WEAPON[k.ordinal()][g] = item(Data.WEAPON_GRADE_IDS[g] + "_" + k.id, p -> {
				ToolMaterial mat = MATERIAL[gg];
				Item.Properties q = k == WeaponKind.SPEAR
					? p.spear(mat, 0.95f, 0.95f + 0.1f * gg, 0.6f - 0.05f * gg, 2.5f, 11.0f, 6.75f, 5.1f, 11.25f, 4.6f)
					: p.sword(mat, (float) k.damage, (float) k.speed);
				return new WeaponItem(q.rarity(rar), k, gg);
			});
		}
		V6Wares.init();
	}

	public static int crystalGrade(BlockState s) { Integer g = CRYSTAL_GRADE.get(s.getBlock()); return g == null ? -1 : g; }
	public static int matGrade(BlockState s) { Integer g = MAT_GRADE.get(s.getBlock()); return g == null ? -1 : g; }
	public static int veinGrade(BlockState s) { Integer g = VEIN_GRADE.get(s.getBlock()); return g == null ? -1 : g; }
	public static boolean isStation(BlockState s) { return s.getBlock() instanceof StationBlock; }
	public static ItemStack weapon(WeaponKind k, int grade) { return new ItemStack(WEAPON[k.ordinal()][Math.max(0, Math.min(2, grade))]); }
	public static WeaponItem weaponOf(ItemStack s) { return s.getItem() instanceof WeaponItem w ? w : null; }
	public static boolean isFlyingSword(ItemStack s) { WeaponItem w = weaponOf(s); return w != null && w.kind == WeaponKind.FLYING_SWORD; }

	private static Item item(String name, Function<Item.Properties, Item> f) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		Item it = Registry.register(BuiltInRegistries.ITEM, key, f.apply(new Item.Properties().setId(key)));
		ALL.add(it);
		return it;
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MyriadThunder.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, f.apply(props.setId(key)));
	}

	private static Item blockItem(String name, Block b, Rarity rarity) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		Item it = Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(b, new Item.Properties().setId(key).useBlockDescriptionPrefix().rarity(rarity)));
		ALL.add(it);
		return it;
	}
}
