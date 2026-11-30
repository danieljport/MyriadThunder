package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Data;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;

import java.util.Random;

/**
 * 2.4.20 (plan 7A): sect building loot. An empty chest or barrel in a sect's alchemy pavilion, library, forging hall or armoury is
 * stocked the first time anyone opens it, once (WorldData.lootFilled), and never again on a redraw. It writes no blocks, so built
 * sects have it as well as new ones. Low value on purpose: mortal herbs, low pills, blank slips, plain metal; it counts in the
 * exploration budget, and the chests of a court above one's rank are the sect's (theft once the rules exist, 2.4.33).
 */
public final class SectLoot {
	private SectLoot() {}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || level.dimension() != Level.OVERWORLD) return InteractionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			var st = level.getBlockState(pos);
			if (!(st.getBlock() instanceof ChestBlock) && !(st.getBlock() instanceof BarrelBlock)) return InteractionResult.PASS;
			open((ServerLevel) level, pos);
			return InteractionResult.PASS;
		});
	}

	/** The fill kind of a zone, or null where nothing is stocked. */
	static String kind(String zone) {
		if (zone == null) return null;
		if (zone.equals("alchemy")) return "alchemy";
		if (zone.startsWith("library")) return "scripture";
		if (zone.equals("forge")) return "forge";
		if (zone.startsWith("armoury")) return "armoury";
		return null;
	}

	static void open(ServerLevel lv, BlockPos pos) {
		WorldData d = WorldData.peek();
		if (d == null || d.lootFilled.contains(pos.asLong())) return;
		for (WorldData.Site s : d.at(pos.getX() >> 4, pos.getZ() >> 4)) {
			if (!"sect".equals(s.kind)) continue;
			WorldData.Zone zn = null;
			for (WorldData.Zone z : SectGuide.zones(s)) if (z.inside(pos.getX(), pos.getY(), pos.getZ()) && (zn == null || z.volume() < zn.volume())) zn = z;
			String k = kind(zn == null ? null : zn.name);
			if (k == null) continue;
			if (!(lv.getBlockEntity(pos) instanceof Container c) || !c.isEmpty()) return;
			// only a chest or barrel the plan put there, not one a builder placed (Fable, 55)
			Blueprint b = Sites.planSoon(s);
			BlockState planned = b == null ? null : b.get(pos.getX() - b.ox, pos.getY() - b.oy, pos.getZ() - b.oz);
			if (planned == null || !(planned.is(net.minecraft.world.level.block.Blocks.CHEST) || planned.is(net.minecraft.world.level.block.Blocks.BARREL) || planned.is(net.minecraft.world.level.block.Blocks.TRAPPED_CHEST))) return;
			d.lootFilled.add(pos.asLong());
			d.touch();
			fill(c, k, new Random(s.seed ^ pos.asLong() * 31));
			return;
		}
	}

	static void fill(Container c, String kind, Random r) {
		switch (kind) {
			case "alchemy" -> {
				Sites.put(c, r, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 1, 4 + r.nextInt(6)));
				Sites.put(c, r, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 1, 2 + r.nextInt(4)));
				Sites.put(c, r, ModContent.ingredient(Data.Ingredient.BEAST_CORE, 1, 1 + r.nextInt(2)));
				Sites.put(c, r, new ItemStack(Items.GLASS_BOTTLE, 3 + r.nextInt(6)));
				if (r.nextBoolean() && !Data.RECIPES.isEmpty()) Sites.put(c, r, ModContent.pill(Data.RECIPES.values().iterator().next(), 0));
			}
			case "scripture" -> {
				Sites.put(c, r, new ItemStack(com.myriadthunder.V6Wares.JADE_SLIP, 1));
				if (r.nextBoolean()) Sites.put(c, r, new ItemStack(com.myriadthunder.V6Wares.JADE_SLIP, 1));
				Sites.put(c, r, new ItemStack(Items.PAPER, 4 + r.nextInt(8)));
				Sites.put(c, r, new ItemStack(Items.INK_SAC, 1 + r.nextInt(3)));
			}
			case "forge" -> {
				Sites.put(c, r, new ItemStack(Items.RAW_IRON, 4 + r.nextInt(8)));
				Sites.put(c, r, new ItemStack(Items.COAL, 6 + r.nextInt(10)));
				Sites.put(c, r, new ItemStack(Items.IRON_INGOT, 2 + r.nextInt(4)));
				Item cold = byId("raw_cold_iron"), jade = byId("jade");
				if (cold != null && r.nextInt(3) == 0) Sites.put(c, r, new ItemStack(cold, 1 + r.nextInt(2)));
				if (jade != null && r.nextInt(4) == 0) Sites.put(c, r, new ItemStack(jade, 1));
			}
			default -> {
				Data.WeaponKind[] ks = Data.WeaponKind.values();
				Sites.put(c, r, Wares.weapon(ks[r.nextInt(ks.length)], 0));
				Sites.put(c, r, new ItemStack(Items.ARROW, 8 + r.nextInt(16)));
				Sites.put(c, r, new ItemStack(Items.IRON_INGOT, 2 + r.nextInt(4)));
			}
		}
	}

	static Item byId(String id) { return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("myriadthunder", id)).orElse(null); }
}
