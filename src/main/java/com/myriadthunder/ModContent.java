package com.myriadthunder;

import com.mojang.serialization.Codec;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Data.PillKind;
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
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Items, blocks, item data and the creative tab. Every texture is original, drawn for this mod. */
public final class ModContent {
	private ModContent() {}

	/* data carried on item stacks */
	public static final DataComponentType<Integer> TIER = component("tier", Codec.INT, true);
	public static final DataComponentType<Integer> GRADE = component("grade", Codec.INT, true);
	public static final DataComponentType<Integer> MREALM = component("martial_realm", Codec.INT, true);
	/** The slot kind a piece of spiritual gear is worn in (2.4.29): head, body, legs, feet, ring, pendant, belt or soul. The equipment menu accepts an item only if this matches. */
	public static final DataComponentType<String> GEAR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("gear"),
		DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
	public static final DataComponentType<String> ATTR = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("attribute"),
		DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	/** The rank a residence token is for (0 outer, 1 inner, 2 core): picks its look. */
	public static final DataComponentType<Integer> RESIDENCE_RANK = component("residence_rank", Codec.INT, true);

	/** Whose bed a residence token points to, and which claim: a token only points, it assigns nothing (Opus's claim list is the authority). */
	public record ResidenceClaim(java.util.UUID owner, int serial) {
		public static final Codec<ResidenceClaim> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			net.minecraft.core.UUIDUtil.CODEC.fieldOf("owner").forGetter(ResidenceClaim::owner),
			Codec.INT.fieldOf("serial").forGetter(ResidenceClaim::serial)).apply(i, ResidenceClaim::new));
		public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, ResidenceClaim> STREAM = net.minecraft.network.codec.StreamCodec.composite(
			net.minecraft.core.UUIDUtil.STREAM_CODEC, ResidenceClaim::owner, ByteBufCodecs.VAR_INT, ResidenceClaim::serial, ResidenceClaim::new);
	}
	public static final DataComponentType<ResidenceClaim> RESIDENCE_CLAIM = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("residence_claim"),
		DataComponentType.<ResidenceClaim>builder().persistent(ResidenceClaim.CODEC).networkSynchronized(ResidenceClaim.STREAM).build());

	/**
	 * What a jade slip holds (2.4.13): a technique to study. method is a method id, sect the sect it belongs to (empty for none),
	 * minRank the lowest rank (0 outer) that may study it, copies how many times it may still be copied. The slip carries data only: studying it is Opus's.
	 */
	public record Technique(String method, String sect, int minRank, int copies) {
		public static final Codec<Technique> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("method").forGetter(Technique::method),
			Codec.STRING.optionalFieldOf("sect", "").forGetter(Technique::sect),
			Codec.INT.optionalFieldOf("minRank", 0).forGetter(Technique::minRank),
			Codec.INT.optionalFieldOf("copies", 0).forGetter(Technique::copies)).apply(i, Technique::new));
		public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Technique> STREAM = net.minecraft.network.codec.StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Technique::method, ByteBufCodecs.STRING_UTF8, Technique::sect,
			ByteBufCodecs.VAR_INT, Technique::minRank, ByteBufCodecs.VAR_INT, Technique::copies, Technique::new);
		public Technique withCopies(int n) { return new Technique(method, sect, minRank, n); }
	}
	public static final DataComponentType<Technique> TECHNIQUE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("technique"),
		DataComponentType.<Technique>builder().persistent(Technique.CODEC).networkSynchronized(Technique.STREAM).build());

	/** A jade slip of a method: sect may be null or empty, minRank is the lowest rank (0 outer) that may study it. A new slip has copies 0. */
	public static ItemStack jadeSlip(String method, String sect, int minRank) {
		return jadeSlip(method, sect, minRank, 0);
	}

	public static ItemStack jadeSlip(String method, String sect, int minRank, int copies) {
		ItemStack s = new ItemStack(V6Wares.JADE_SLIP);
		s.set(TECHNIQUE, new Technique(method == null ? "" : method, sect == null ? "" : sect, Math.max(0, Math.min(Data.RANKS.length - 1, minRank)), Math.max(0, copies)));
		Methods.Method m = Methods.get(method);
		s.set(DataComponents.ITEM_NAME, Component.translatable("myriadthunder.slip.name", m == null ? Component.literal(String.valueOf(method)) : Component.translatableWithFallback(m.key(), m.name())));
		if (m != null) s.set(DataComponents.RARITY, V6Wares.gradeRarity(m.grade()));
		return s;
	}

	/**
	 * An item's qi (2.4.19): how much it holds and the most it can hold. Carried by nothing yet; Opus reads the maximum from core/Materials and uses it from 2.4.26.
	 */
	public record Qi(float current, float max) {
		public static final Codec<Qi> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("current").forGetter(Qi::current),
			Codec.FLOAT.fieldOf("max").forGetter(Qi::max)).apply(i, Qi::new));
		public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Qi> STREAM = net.minecraft.network.codec.StreamCodec.composite(
			ByteBufCodecs.FLOAT, Qi::current, ByteBufCodecs.FLOAT, Qi::max, Qi::new);
	}
	public static final DataComponentType<Qi> QI = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("qi"),
		DataComponentType.<Qi>builder().persistent(Qi.CODEC).networkSynchronized(Qi.STREAM).build());

	/**
	 * 2.4.30: a piece made at the forge: its purity (100 is the grade's base; anything without this counts as 100) and the
	 * tiers of the beast cores set in its sockets. Damage, durability and qi are baked into the stack when it is forged.
	 */
	public record Forged(int purity, List<Integer> cores) {
		public static final Codec<Forged> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("purity").forGetter(Forged::purity),
			Codec.INT.listOf().optionalFieldOf("cores", List.of()).forGetter(Forged::cores)).apply(i, Forged::new));
		public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, Forged> STREAM = net.minecraft.network.codec.StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Forged::purity, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Forged::cores, Forged::new);
	}
	public static final DataComponentType<Forged> FORGED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("forged"),
		DataComponentType.<Forged>builder().persistent(Forged.CODEC).networkSynchronized(Forged.STREAM).build());

	/** The sect a robe pretends to be of (2.4.14, a spy's disguise): a sect id. Worn, it makes the wearer pass for a disciple of that sect. */
	public static final DataComponentType<String> DISGUISE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id("disguise"),
		DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	/** A disguise: the robe of this sect and rank (as {@link #robe}), with the component set and one more line of tooltip. */
	public static ItemStack disguise(String sect, int rank) {
		ItemStack s = robe(sect, rank);
		s.set(DISGUISE, sect == null ? "thunder" : sect);
		Data.Sect S = sect == null ? null : Data.sect(sect);
		s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
			Component.translatable("myriadthunder.disguise.lore", S == null ? "" : S.name()))));
		return s;
	}

	/** The sect a stack is a disguise of, or null for anything else (a plain robe included). */
	public static String disguiseOf(ItemStack s) { return s == null || !s.is(V6Wares.ROBE) ? null : s.get(DISGUISE); }

	/** The technique a slip holds, or null for anything that is not a filled jade slip. */
	public static Technique slipOf(ItemStack s) { return s == null || !s.is(V6Wares.JADE_SLIP) ? null : s.get(TECHNIQUE); }

	private static DataComponentType<Integer> component(String name, Codec<Integer> codec, boolean sync) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MyriadThunder.id(name),
			DataComponentType.<Integer>builder().persistent(codec).networkSynchronized(ByteBufCodecs.VAR_INT).build());
	}

	/**
	 * A residence token (2.4.10): rank 0 outer bunk, 1 inner room, 2 core courtyard. The needle (a lodestone tracker that never needs a lodestone)
	 * points to the bed from the first moment, wherever the player is, and the claim says whose it is.
	 * label: where the bed is, e.g. "Outer dormitory, bunk 14".
	 */
	public static ItemStack residenceToken(String sect, int rank, String label, ResourceKey<net.minecraft.world.level.Level> dim, net.minecraft.core.BlockPos bed,
			java.util.UUID owner, int serial) {
		rank = Math.max(0, Math.min(2, rank));
		ItemStack s = new ItemStack(V6Wares.RESIDENCE_TOKEN);
		s.set(RESIDENCE_RANK, rank);
		s.set(RESIDENCE_CLAIM, new ResidenceClaim(owner, serial));
		s.set(DataComponents.LODESTONE_TRACKER, new net.minecraft.world.item.component.LodestoneTracker(java.util.Optional.of(net.minecraft.core.GlobalPos.of(dim, bed)), false));
		Data.Sect S = sect == null ? null : Data.sect(sect);
		s.set(DataComponents.ITEM_NAME, Component.translatable("myriadthunder.residence.name." + rank, S == null ? "" : S.name()));
		s.set(DataComponents.RARITY, rank == 0 ? Rarity.COMMON : rank == 1 ? Rarity.UNCOMMON : Rarity.RARE);
		s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(java.util.List.of(
			Component.translatable("myriadthunder.residence.lore.where", label),
			Component.translatable("myriadthunder.residence.lore.point"),
			Component.translatable("myriadthunder.residence.lore.use"))));
		return s;
	}

	/**
	 * The uniform of a sect and rank (2.4.11): a robe worn in the chest slot, 0 outer, 1 inner, 2 core. The icon and the worn layer follow the
	 * custom model data string and the equippable asset "robe_<sect>_<rank>". It gives no protection. Issued with the residence token.
	 */
	public static ItemStack robe(String sect, int rank) { return robe(sect, rank, null); }

	/** 2.5.1.9: an Eight Trigrams Hall robe of one side, "yin" or "yang" (robe_bagua_yin_<rank>, robe_bagua_yang_<rank>); null or another sect: the plain robe. */
	public static ItemStack robe(String sect, int rank, String side) {
		rank = Math.max(0, Math.min(2, rank));
		boolean sided = "bagua".equals(sect) && ("yin".equals(side) || "yang".equals(side));
		String key = (sect == null ? "thunder" : sect) + (sided ? "_" + side : "") + "_" + rank;
		ItemStack s = new ItemStack(V6Wares.ROBE);
		s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(key), List.of()));
		s.set(DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.CHEST)
			.setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, net.minecraft.resources.Identifier.fromNamespaceAndPath(MyriadThunder.MOD_ID, "robe_" + key)))
			.setDamageOnHurt(false).build());
		Data.Sect S = sect == null ? null : Data.sect(sect);
		s.set(DataComponents.ITEM_NAME, Component.translatable("myriadthunder.robe.name." + rank, S == null ? "" : S.name()));
		s.set(DataComponents.RARITY, rank == 0 ? Rarity.COMMON : rank == 1 ? Rarity.UNCOMMON : Rarity.RARE);
		s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.translatable("myriadthunder.robe.lore"))));
		// 2.4.29: a robe is issued full of qi, by its cloth (cotton, silk, jade silk for the three ranks)
		float q = robeQi(rank);
		s.set(QI, new Qi(q, q));
		return s;
	}

	/** The qi a robe of this rank holds (core/Materials cloth). */
	public static float robeQi(int rank) {
		return (float) (rank <= 0 ? com.myriadthunder.core.Materials.COTTON : rank == 1 ? com.myriadthunder.core.Materials.SILK : com.myriadthunder.core.Materials.JADE_SILK).qi();
	}

	/** True for a robe of the sect (any rank), so a sweep can find the uniform it issued. */
	public static boolean isRobe(ItemStack s) { return s.is(V6Wares.ROBE); }

	/** 2.4.31: a robe's look key ("sect_rank", as its equipment asset robe_<key>), or null for anything else. */
	public static String robeKey(ItemStack s) {
		if (!isRobe(s)) return null;
		CustomModelData d = s.get(DataComponents.CUSTOM_MODEL_DATA);
		return d == null || d.strings().isEmpty() || d.strings().get(0).isEmpty() ? null : d.strings().get(0);
	}

	/** The rank a robe was made for, read from its model string; -1 for anything else. */
	public static int robeRank(ItemStack s) {
		if (!isRobe(s)) return -1;
		CustomModelData d = s.get(DataComponents.CUSTOM_MODEL_DATA);
		if (d == null || d.strings().isEmpty()) return -1;
		String k = d.strings().get(0);
		return k.isEmpty() ? -1 : Character.digit(k.charAt(k.length() - 1), 10);
	}

	/** The sect a robe was made for, read from its model string; null for anything else. */
	public static String robeSect(ItemStack s) {
		if (!isRobe(s)) return null;
		CustomModelData d = s.get(DataComponents.CUSTOM_MODEL_DATA);
		if (d == null || d.strings().isEmpty()) return null;
		String k = d.strings().get(0);
		int i = k.lastIndexOf('_');
		String sect = i < 0 ? null : k.substring(0, i);
		if (sect != null && (sect.endsWith("_yin") || sect.endsWith("_yang"))) sect = sect.substring(0, sect.lastIndexOf('_'));   // 2.5.1.9
		return sect;
	}

	/** 2.5.1.9: the side of an Eight Trigrams Hall robe, "yin" (the plain robe is the yin one) or "yang"; null for anything else. */
	public static String robeSide(ItemStack s) {
		String k = robeKey(s);
		if (k == null || !k.startsWith("bagua_")) return null;
		return k.startsWith("bagua_yang_") ? "yang" : "yin";
	}

	/** The token of an owner whose bed was given up: no target, so the needle spins, and the tooltip says so. Returns a copy. */
	public static ItemStack withdrawn(ItemStack token) {
		ItemStack s = token.copy();
		s.remove(DataComponents.LODESTONE_TRACKER);
		s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(java.util.List.of(Component.translatable("myriadthunder.residence.lore.withdrawn"))));
		return s;
	}

	/** The token after a promotion, before the exchange: the same bed, with a line saying the token is out of date. Returns a copy. */
	public static ItemStack stale(ItemStack token) {
		ItemStack s = token.copy();
		java.util.List<Component> lines = new java.util.ArrayList<>(s.getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY).lines());
		lines.add(Component.translatable("myriadthunder.residence.lore.stale"));
		s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(lines));
		return s;
	}

	/* items */
	public static final Map<Ingredient, Item> INGREDIENTS = new EnumMap<>(Ingredient.class);
	public static final Map<PillKind, Item> PILLS = new EnumMap<>(PillKind.class);
	public static Block PILL_FURNACE, MASTER_ALTAR;
	public static Item PILL_FURNACE_ITEM, MASTER_ALTAR_ITEM;

	public static void init() {
		INGREDIENTS.put(Ingredient.HERB_COMMON, item("spirit_herb", p -> new Item(p.stacksTo(64))));
		INGREDIENTS.put(Ingredient.HERB_RARE, item("rare_spirit_herb", p -> new Item(p.stacksTo(64).rarity(Rarity.UNCOMMON))));
		INGREDIENTS.put(Ingredient.BEAST_CORE, item("beast_core", p -> new Item(p.stacksTo(64))));
		INGREDIENTS.put(Ingredient.MASTER_CORE, item("master_core", p -> new Item(p.stacksTo(16).rarity(Rarity.EPIC))));
		for (PillKind k : PillKind.values()) {
			String name = switch (k) {
				case BREAKTHROUGH -> "breakthrough_pill";
				case QI -> "qi_gathering_pill";
				case ENLIGHTENMENT -> "enlightenment_pill";
				case WARD -> "thunder_ward_pill";
				case ESSENCE -> "martial_essence_pill";
				case LONGEVITY -> "longevity_pill";
				case HARMONY -> "harmony_pill";
				case ATTRIBUTE -> "attribute_pill";
				case MARTIAL -> "martial_pill";
				case BLOOD_ESSENCE -> null; // the Blood Essence Pill item of V6Wares, mapped below
			};
			if (name == null) continue;
			Rarity rar = (k == PillKind.BREAKTHROUGH || k == PillKind.MARTIAL) ? Rarity.EPIC : k == PillKind.LONGEVITY ? Rarity.RARE : Rarity.COMMON;
			PILLS.put(k, item(name, p -> new PillItem(p.stacksTo(64).rarity(rar), k)));
		}
		PILL_FURNACE = block("pill_furnace", p -> new FurnaceBlock(p), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.5f).sound(SoundType.METAL).lightLevel(s -> 9).noOcclusion());
		MASTER_ALTAR = block("master_altar", p -> new AltarBlock(p), BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(5f).sound(SoundType.STONE).lightLevel(s -> 12).noOcclusion());
		PILL_FURNACE_ITEM = blockItem("pill_furnace", PILL_FURNACE);
		MASTER_ALTAR_ITEM = blockItem("master_altar", MASTER_ALTAR);
		Wares.init();
		PILLS.put(PillKind.BLOOD_ESSENCE, V6Wares.BLOOD_ESSENCE_PILL);

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MyriadThunder.id("main"), FabricCreativeModeTab.builder()
			.title(Component.literal("Myriad Thunder"))
			.icon(() -> pill(Data.RECIPES.get("bt_1"), 3))
			.displayItems((params, out) -> {
				out.accept(new ItemStack(PILL_FURNACE_ITEM));
				out.accept(new ItemStack(MASTER_ALTAR_ITEM));
				for (int t = 1; t <= 10; t++) for (Ingredient i : Ingredient.values()) out.accept(ingredient(i, t, 1));
				for (Data.Recipe r : Data.RECIPES.values()) out.accept(pill(r, 1));
				V6Wares.addMainTabItems(out);
			})
			.build());
	}

	private static Item item(String name, Function<Item.Properties, Item> f) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, f.apply(new Item.Properties().setId(key)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties props) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, MyriadThunder.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, f.apply(props.setId(key)));
	}

	private static Item blockItem(String name, Block b) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MyriadThunder.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(b, new Item.Properties().setId(key).useBlockDescriptionPrefix()));
	}

	/* stacks */

	public static ItemStack ingredient(Ingredient kind, int tier, int count) {
		ItemStack s = new ItemStack(INGREDIENTS.get(kind), count);
		s.set(TIER, tier);
		s.set(DataComponents.ITEM_NAME, Component.literal(Data.ingredientName(kind, tier)));
		Data.Region R = Data.REGIONS[Math.max(1, Math.min(10, tier))];
		s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), List.of(R.color())));
		return s;
	}

	public static ItemStack pill(Data.Recipe r, int grade) {
		if (r.kind() == PillKind.BLOOD_ESSENCE) return new ItemStack(V6Wares.BLOOD_ESSENCE_PILL); // one pill, whatever the brew
		ItemStack s = new ItemStack(PILLS.get(r.kind()));
		s.set(TIER, r.tier());
		s.set(GRADE, grade);
		if (r.attr() != null) s.set(ATTR, r.attr().name());
		if (r.martial() > 0) s.set(MREALM, r.martial());
		String g = Data.GRADES[grade].name();
		s.set(DataComponents.ITEM_NAME, Component.literal(r.name() + " (" + Data.GRADE_NAMES[r.tier()] + ", " + g + ")"));
		int body = Data.REGIONS[Math.max(1, Math.min(10, r.tier()))].color();
		s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), List.of(body, Data.GRADES[grade].color())));
		return s;
	}

	public static int tier(ItemStack s) { Integer t = s.get(TIER); return t == null ? 1 : t; }
	public static int grade(ItemStack s) { Integer g = s.get(GRADE); return g == null ? 1 : g; }

	/** The recipe a pill stack was brewed from, for its tooltip. */
	public static Data.Recipe recipeOf(ItemStack s) {
		for (var e : PILLS.entrySet()) {
			if (!s.is(e.getValue())) continue;
			int t = tier(s);
			String a = s.get(ATTR);
			Integer m = s.get(MREALM);
			String id = switch (e.getKey()) {
				case BREAKTHROUGH -> "bt_" + t;
				case QI -> "qi_" + t;
				case ENLIGHTENMENT -> "enl_" + t;
				case WARD -> "ward_" + t;
				case ESSENCE -> "ess_" + t;
				case LONGEVITY -> "life_" + t;
				case HARMONY -> "harm_" + t;
				case ATTRIBUTE -> "attr_" + (a == null ? "str" : a.toLowerCase()) + "_" + t;
				case MARTIAL -> "mart_" + (m == null ? 4 : m);
				case BLOOD_ESSENCE -> null; // one pill whatever the brew: its own tooltip
			};
			return id == null ? null : Data.RECIPES.get(id);
		}
		return null;
	}

	public static Ingredient ingredientOf(ItemStack s) {
		for (var e : INGREDIENTS.entrySet()) if (s.is(e.getValue())) return e.getKey();
		return null;
	}
}
