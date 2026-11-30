package com.myriadthunder.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myriadthunder.V6Wares;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * MT_TEST=assets MT_TOUR=recipes: opens a world and crafts every sect building block the way a player would. For each recipe file it lays the pattern into a
 * crafting grid with real items, asks the game's recipe manager what that grid makes, and checks the result and count. A bad vanilla id fails its recipe on load,
 * so a missing recipe shows here too.
 */
final class RecipeCheck {
	private RecipeCheck() {}

	private static final String[] KINDS = {"tile", "tile_stairs", "tile_stairs_from_tile", "tile_slab", "tile_slab_from_tile", "plaster", "pillar", "paving", "paving_stairs", "paving_stairs_from_paving", "paving_slab", "paving_slab_from_paving"};

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			ctx.waitTicks(60);
			List<String> bad = w.getServer().computeOnServer(s -> {
				List<String> out = new ArrayList<>();
				ServerLevel lv = s.overworld();
				int ok = 0;
				for (String sect : V6Wares.SECTS) for (String kind : KINDS) {
					String id = sect + "_" + kind;
					try (var in = RecipeCheck.class.getResourceAsStream("/data/myriadthunder/recipe/" + id + ".json")) {
						if (in == null) { out.add(id + ": no recipe file"); continue; }
						JsonObject j = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
						if (j.get("type").getAsString().equals("minecraft:stonecutting")) {
							String ing = j.get("ingredient").getAsString();
							Item item = ing.startsWith("#") ? Items.OAK_LOG : BuiltInRegistries.ITEM.getValue(Identifier.parse(ing));
							if (item == Items.AIR) { out.add(id + ": unknown item " + ing); continue; }
							var holder = s.getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, Identifier.parse("myriadthunder:" + id)));
							if (holder.isEmpty()) { out.add(id + ": the game did not load this stonecutting recipe"); continue; }
							var rec = (net.minecraft.world.item.crafting.SingleItemRecipe) holder.get().value();
							var in1 = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(item));
							ItemStack made = rec.assemble(in1);
							String want = j.getAsJsonObject("result").get("id").getAsString();
							int count = j.getAsJsonObject("result").get("count").getAsInt();
							String got = BuiltInRegistries.ITEM.getKey(made.getItem()).toString();
							if (!rec.matches(in1, lv)) out.add(id + ": the stonecutter does not take " + ing);
							else if (!got.equals(want) || made.getCount() != count) out.add(id + ": cut " + made.getCount() + " x " + got + ", wanted " + count + " x " + want);
							else ok++;
							continue;
						}
						JsonObject key = j.getAsJsonObject("key");
						var pat = j.getAsJsonArray("pattern");
						int h = pat.size(), wd = 0;
						for (var r : pat) wd = Math.max(wd, r.getAsString().length());
						List<ItemStack> grid = new ArrayList<>();
						for (var r : pat) {
							String row = r.getAsString();
							for (int x = 0; x < wd; x++) {
								char c = x < row.length() ? row.charAt(x) : ' ';
								if (c == ' ') { grid.add(ItemStack.EMPTY); continue; }
								String it = key.get(String.valueOf(c)).getAsString();
								Item item = it.startsWith("#") ? Items.OAK_LOG : BuiltInRegistries.ITEM.getValue(Identifier.parse(it));
								if (item == Items.AIR) { out.add(id + ": unknown item " + it); }
								grid.add(new ItemStack(item));
							}
						}
						CraftingInput input = CraftingInput.of(wd, h, grid);
						var found = s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, lv);
						if (found.isEmpty()) { out.add(id + ": the game does not match its own pattern"); continue; }
						ItemStack made = found.get().value().assemble(input);
						String want = j.getAsJsonObject("result").get("id").getAsString();
						int count = j.getAsJsonObject("result").has("count") ? j.getAsJsonObject("result").get("count").getAsInt() : 1;
						String got = BuiltInRegistries.ITEM.getKey(made.getItem()).toString();
						if (!got.equals(want) || made.getCount() != count) out.add(id + ": made " + made.getCount() + " x " + got + ", wanted " + count + " x " + want);
						else ok++;
					} catch (Exception e) {
						out.add(id + ": " + e);
					}
				}
				System.out.println("[recipes] crafted " + ok + " of " + V6Wares.SECTS.length * KINDS.length);
				return out;
			});
			for (String b : bad) System.out.println("[recipes] FAIL " + b);
			ClientTests.check(bad.isEmpty(), "every sect building block can be crafted (" + bad.size() + " failures, first: " + (bad.isEmpty() ? "-" : bad.get(0)) + ")");
		}
	}
}
