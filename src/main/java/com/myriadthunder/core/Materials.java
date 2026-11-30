package com.myriadthunder.core;

/**
 * 2.4.19 (plan 8B): the qi a spiritual item can hold, by its material, in one table so the balance bot and the game
 * agree. Vanilla metals hold a token amount; the spiritual metals scale up to about fifty times the best of them; robes
 * hold by cloth tier. The items themselves are Sonnet's (ids below); the `myriadthunder:qi` component carries the
 * current and the maximum, and the maximum comes from here. Used from 2.4.26 (gear) and 2.4.27 (the forge). All †.
 */
public final class Materials {
	private Materials() {}

	/** A material: its id (as in the items' ids), its grade (0 mortal to 4), and the qi a full item of it holds. */
	public record Material(String id, int grade, double qi, boolean cloth) {}

	public static final Material
		IRON = new Material("iron", 0, 4, false),
		GOLD = new Material("gold", 0, 6, false),
		DIAMOND = new Material("diamond", 0, 8, false),
		NETHERITE = new Material("netherite", 0, 10, false),
		COLD_IRON = new Material("cold_iron", 1, 60, false),
		GOLD_ESSENCE_COPPER = new Material("gold_essence_copper", 2, 120, false),
		METEORITE_STEEL = new Material("meteorite_steel", 2, 180, false),
		JADE = new Material("jade", 2, 150, false),
		SPIRIT_STEEL = new Material("spirit_steel", 3, 500, false),
		COTTON = new Material("cotton", 1, 30, true),
		SILK = new Material("silk", 2, 90, true),
		JADE_SILK = new Material("jade_silk", 3, 300, true);

	public static final Material[] ALL = {IRON, GOLD, DIAMOND, NETHERITE, COLD_IRON, GOLD_ESSENCE_COPPER, METEORITE_STEEL, JADE, SPIRIT_STEEL, COTTON, SILK, JADE_SILK};

	/** The material of an item by its path (no namespace): a vanilla tool or armour piece, or one of the mod's. Null for none. */
	public static Material of(String path) {
		if (path == null) return null;
		switch (path) {
			case "cotton_robe" -> { return COTTON; }
			case "silk_robe" -> { return SILK; }
			case "jade_silk_robe" -> { return JADE_SILK; }
			default -> {}
		}
		Material best = null;
		for (Material m : ALL) if ((path.startsWith(m.id() + "_") || path.equals(m.id())) && (best == null || m.id().length() > best.id().length())) best = m;
		if (best == null && path.startsWith("golden_")) best = GOLD;
		return best;
	}

	/** The qi an item of this path holds when full (0 for one with no material). */
	public static double qiMax(String path) { Material m = of(path); return m == null ? 0 : m.qi(); }

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(SPIRIT_STEEL.qi() >= 45 * DIAMOND.qi() && SPIRIT_STEEL.qi() <= 55 * NETHERITE.qi(), "spirit-steel holds about fifty times a vanilla metal");
		check.accept(COLD_IRON.qi() > NETHERITE.qi() && METEORITE_STEEL.qi() > COLD_IRON.qi() && SPIRIT_STEEL.qi() > METEORITE_STEEL.qi(), "the spiritual metals rise in order");
		check.accept(COTTON.qi() < SILK.qi() && SILK.qi() < JADE_SILK.qi(), "the cloths rise in order");
		check.accept(of("iron_sword") == IRON && of("golden_helmet") == GOLD && of("netherite_chestplate") == NETHERITE, "vanilla gear has its metal");
		check.accept(of("cold_iron_ingot") == COLD_IRON && of("spirit_steel_ingot") == SPIRIT_STEEL && of("gold_essence_copper_ingot") == GOLD_ESSENCE_COPPER, "the mod's metals are found by their ids");
		check.accept(of("jade_silk_robe") == JADE_SILK && of("jade_tiles") == JADE && of("stick") == null, "robes by cloth, jade by name, a stick by nothing");
	}
}
