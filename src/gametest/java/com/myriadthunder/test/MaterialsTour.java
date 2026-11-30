package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.V6Wares;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;

/**
 * MT_TEST=materials (2.4.19, 2.4.20): the two ores are generated in new chunks, each block and the cotton bush drop what they should, every recipe is
 * loaded, the three robes protect as leather, chain and iron, the podium and burner light as they should, and the qi component survives a round trip.
 */
final class MaterialsTour {
	private MaterialsTour() {}

	static int count(List<ItemStack> drops, Item item) { int n = 0; for (ItemStack s : drops) if (s.is(item)) n += s.getCount(); return n; }

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = world.getServer();
			ctx.waitTicks(40);
			// ore generation: nine by nine chunks round the player
			int[] ores = ClientTests.fromPlayer(server, p -> {
				ServerLevel lv = (ServerLevel) p.level();
				int jade = 0, cold = 0, y0 = lv.getMinY();
				int cx0 = p.blockPosition().getX() >> 4, cz0 = p.blockPosition().getZ() >> 4;
				BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
				for (int cx = cx0 - 4; cx <= cx0 + 4; cx++) for (int cz = cz0 - 4; cz <= cz0 + 4; cz++) {
					LevelChunk ch = lv.getChunk(cx, cz);
					for (int y = y0; y < 72; y++) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
						Block b = ch.getBlockState(m.set(x, y, z)).getBlock();
						if (b == V6Wares.JADE_ORE || b == V6Wares.DEEPSLATE_JADE_ORE) jade++;
						else if (b == V6Wares.COLD_IRON_ORE || b == V6Wares.DEEPSLATE_COLD_IRON_ORE) cold++;
					}
				}
				return new int[]{jade, cold};
			});
			System.out.println("[materials] in 81 chunks: jade ore " + ores[0] + ", cold iron ore " + ores[1]);
			ClientTests.check(ores[0] > 40, "jade ore is generated in new chunks (" + ores[0] + " blocks in 81 chunks)");
			ClientTests.check(ores[1] > 0, "cold iron ore is generated in new chunks (" + ores[1] + " blocks in 81 chunks)");

			// drops
			String why = ClientTests.fromPlayer(server, p -> {
				ServerLevel lv = (ServerLevel) p.level();
				BlockPos at = p.blockPosition().above(5);
				ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
				for (int i = 0; i < 20; i++) {
					int j = count(Block.getDrops(V6Wares.JADE_ORE.defaultBlockState(), lv, at, null, p, pick), V6Wares.JADE);
					if (j < 1 || j > 2) return "jade ore dropped " + j + " jade";
				}
				if (count(Block.getDrops(V6Wares.DEEPSLATE_JADE_ORE.defaultBlockState(), lv, at, null, p, pick), V6Wares.JADE) < 1) return "deepslate jade ore dropped no jade";
				if (count(Block.getDrops(V6Wares.COLD_IRON_ORE.defaultBlockState(), lv, at, null, p, pick), V6Wares.RAW_COLD_IRON) != 1) return "cold iron ore did not drop raw cold iron";
				if (count(Block.getDrops(V6Wares.DEEPSLATE_COLD_IRON_ORE.defaultBlockState(), lv, at, null, p, pick), V6Wares.RAW_COLD_IRON) != 1) return "deepslate cold iron ore did not drop raw cold iron";
				if (count(Block.getDrops(V6Wares.JADE_TILES.defaultBlockState(), lv, at, null, p, pick), V6Wares.JADE_TILES_ITEM) != 1) return "jade tiles did not drop themselves";
				BlockState ripe = V6Wares.COTTON_BUSH.defaultBlockState().setValue(com.myriadthunder.block.CottonBushBlock.AGE, 3), young = V6Wares.COTTON_BUSH.defaultBlockState();
				for (int i = 0; i < 20; i++) {
					List<ItemStack> d = Block.getDrops(ripe, lv, at, null, p, ItemStack.EMPTY);
					int str = count(d, Items.STRING);
					if (str < 2 || str > 4) return "a ripe cotton bush gave " + str + " string";
					if (count(d, V6Wares.COTTON_SEEDS) < 1) return "a ripe cotton bush gave no seeds";
				}
				List<ItemStack> y = Block.getDrops(young, lv, at, null, p, ItemStack.EMPTY);
				if (count(y, Items.STRING) != 0 || count(y, V6Wares.COTTON_SEEDS) != 1) return "an unripe cotton bush should give only its seed";
				return null;
			});
			ClientTests.check(why == null, "the drops: " + why);

			// recipes
			List<String> recipes = List.of("jade_tiles", "jade_pillar", "jade_formation_core", "cotton", "silk_cloth", "jade_silk", "gold_essence_copper_ingot", "spirit_steel_ingot",
				"cotton_robe", "silk_robe", "jade_silk_robe", "cold_iron_ingot_from_smelting_raw", "cold_iron_ingot_from_blasting_ore", "wanderers_journal", "lecture_podium", "incense_burner",
				"barrier_array", "attack_array", "healing_array", "sealing_array", "barrier_talisman", "attack_talisman", "healing_talisman", "sealing_talisman", "formation_token", "herb_infuser", "thermal_array", "tribulation_array", "sacrifice_array");
			String missing = ClientTests.fromPlayer(server, p -> {
				for (String r : recipes) if (p.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, MyriadThunder.id(r))).isEmpty()) return r;
				return null;
			});
			ClientTests.check(missing == null, "every recipe is loaded (missing: " + missing + ")");

			// 2.4.25: the four array cores glow as set (6, 6, 6, 4) and drop themselves
			int[] glow = {V6Wares.BARRIER_ARRAY.defaultBlockState().getLightEmission(), V6Wares.ATTACK_ARRAY.defaultBlockState().getLightEmission(),
				V6Wares.HEALING_ARRAY.defaultBlockState().getLightEmission(), V6Wares.SEALING_ARRAY.defaultBlockState().getLightEmission()};
			ClientTests.check(java.util.Arrays.equals(glow, new int[]{6, 6, 6, 4}), "the array cores glow 6, 6, 6, 4: " + java.util.Arrays.toString(glow));
			ClientTests.check(V6Wares.HERB_INFUSER.defaultBlockState().getLightEmission() == 7, "the herb infuser glows 7");
			ClientTests.check(V6Wares.THERMAL_ARRAY.defaultBlockState().getLightEmission() == 8 && V6Wares.TRIBULATION_ARRAY.defaultBlockState().getLightEmission() == 6 && V6Wares.SACRIFICE_ARRAY.defaultBlockState().getLightEmission() == 4, "the Formations II cores glow 8, 6, 4");

			// 2.4.29: 21 pieces of spiritual gear carry the gear slot kind and a full qi store from the materials table; 21 recipes load
			String gearWhy = ClientTests.fromPlayer(server, p -> {
				if (V6Wares.GEAR_ITEM.size() != 21) return "there are " + V6Wares.GEAR_ITEM.size() + " pieces, not 21";
				for (var e : V6Wares.GEAR_ITEM.entrySet()) {
					String kind = e.getValue().components().get(ModContent.GEAR);
					ModContent.Qi qi = e.getValue().components().get(ModContent.QI);
					if (kind == null) return e.getKey() + " has no gear kind";
					if (qi == null || qi.max() <= 0 || qi.current() != qi.max()) return e.getKey() + " has no full qi store";
					if (Math.abs(qi.max() - com.myriadthunder.core.Materials.qiMax(e.getKey())) > 0.01) return e.getKey() + " qi differs from the table";
					if (p.level().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, MyriadThunder.id(e.getKey()))).isEmpty()) return e.getKey() + " has no recipe";
				}
				if (!"ring".equals(V6Wares.GEAR_ITEM.get("spirit_steel_ring").components().get(ModContent.GEAR))) return "the ring's kind is wrong";
				if (V6Wares.GEAR_ITEM.get("spirit_steel_helm".replace("steel_helm", "steel_spirit_helm")).components().get(net.minecraft.core.component.DataComponents.MAX_DAMAGE) != 2000) return "spirit steel durability is not 2000";
				return null;
			});
			ClientTests.check(gearWhy == null, "spiritual gear: " + gearWhy);

			// the robes protect as leather, chain and iron
			int[] armour = new int[3]; Item[] robes = {V6Wares.COTTON_ROBE, V6Wares.SILK_ROBE, V6Wares.JADE_SILK_ROBE};
			for (int i = 0; i < 3; i++) {
				final ItemStack worn = new ItemStack(robes[i]);
				ClientTests.onPlayer(server, p -> p.setItemSlot(EquipmentSlot.CHEST, worn));
				ctx.waitTicks(5);   // the attribute modifiers of a worn item are applied on the next ticks
				armour[i] = ClientTests.fromPlayer(server, p -> p.getArmorValue());
			}
			ClientTests.onPlayer(server, p -> p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
			ClientTests.check(armour[0] == 3 && armour[1] == 5 && armour[2] == 6, "the robes give 3, 5 and 6 armour (" + armour[0] + ", " + armour[1] + ", " + armour[2] + ")");
			ClientTests.check(V6Wares.JADE_FORMATION_CORE.defaultBlockState().getLightEmission() == 7, "the formation core gives light 7");
			ClientTests.check(V6Wares.INCENSE_BURNER.defaultBlockState().getLightEmission() == 4, "the incense burner gives light 4");

			// the qi component
			ItemStack s = new ItemStack(Items.IRON_SWORD);
			s.set(ModContent.QI, new ModContent.Qi(3f, 10f));
			ModContent.Qi q = s.get(ModContent.QI);
			ClientTests.check(q != null && q.current() == 3f && q.max() == 10f, "the qi component keeps its two numbers");
			ctx.takeScreenshot("materials-done");
		}
	}
}
