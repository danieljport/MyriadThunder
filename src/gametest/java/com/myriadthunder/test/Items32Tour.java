package com.myriadthunder.test;

import com.myriadthunder.ModContent;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Data;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The 32 px items (2.5.1.10; MT_TEST=items32). Against the live registry: every registered myriadthunder item has an
 * item definition, a model that is not the missing model, and a lang key. Then the survival inventory is filled 36 at a
 * time with every item, plus the stacks whose picture depends on data (pills by grade and tier, martial pills by realm,
 * herbs and cores by tier, scrolls and talismans by grade), and each page is shot. tools/items32_check.py checks the
 * files (32 px, no retired layers, the art installed byte for byte).
 */
final class Items32Tour {
	private Items32Tour() {}

	static void say(String f, Object... a) { System.out.println("[items32] " + String.format(java.util.Locale.ROOT, f, a)); }

	/** Every registered item of the mod, then the data-driven variants. Built on the server thread. */
	static List<ItemStack> stacks() {
		List<ItemStack> out = new ArrayList<>();
		for (Item it : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(it);
			if ("myriadthunder".equals(id.getNamespace())) out.add(new ItemStack(it));
		}
		// pills: each kind at tier 3 in the four grades, then Qi Gathering across the ten tiers at Peak
		for (Data.PillKind k : Data.PillKind.values()) {
			if (k == Data.PillKind.MARTIAL || k == Data.PillKind.BLOOD_ESSENCE) continue;
			Data.Recipe r = Data.RECIPES.values().stream().filter(x -> x.kind() == k).findFirst().orElse(null);
			if (r == null) continue;
			for (int g = 0; g < Data.GRADES.length; g++) out.add(ModContent.pill(r, g));
		}
		Data.RECIPES.values().stream().filter(x -> x.kind() == Data.PillKind.QI).forEach(r -> out.add(ModContent.pill(r, Data.GRADES.length - 1)));
		Data.RECIPES.values().stream().filter(x -> x.kind() == Data.PillKind.MARTIAL).forEach(r -> out.add(ModContent.pill(r, 2)));
		for (Data.Ingredient k : Data.Ingredient.values()) for (int t = 1; t <= 10; t++) out.add(ModContent.ingredient(k, t, 1));
		for (String s : new String[]{"ability_scroll", "method_scroll", "sect_talisman"}) {
			Item it = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("myriadthunder", s));
			for (int g = 0; g < 5; g++) { ItemStack st = new ItemStack(it); st.set(ModContent.GRADE, g); out.add(st); }
		}
		return out;
	}

	static void run(ClientGameTestContext ctx) {
		// 1. the registry lint, on the client (models and lang are client side)
		int[] n = ctx.computeOnClient(mc -> {
			int items = 0, bad = 0;
			for (Item it : BuiltInRegistries.ITEM) {
				Identifier id = BuiltInRegistries.ITEM.getKey(it);
				if (!"myriadthunder".equals(id.getNamespace())) continue;
				items++;
				boolean def = mc.getResourceManager().getResource(Identifier.fromNamespaceAndPath("myriadthunder", "items/" + id.getPath() + ".json")).isPresent();
				boolean model = !(mc.getModelManager().getItemModel(id) instanceof MissingItemModel);
				boolean lang = Language.getInstance().has(it.getDescriptionId());
				if (!def || !model || !lang) { bad++; say("FAIL %s: definition %s, model %s, lang %s", id, def, model, lang); }
			}
			return new int[]{items, bad};
		});
		say("%d registered items, %d without a definition, model or lang key", n[0], n[1]);
		ClientTests.check(n[1] == 0, n[1] + " items lack a definition, model or lang key");

		// 2. every item in the inventory, a page at a time
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "gamemode survival @p"}) server.runCommand(c);
			int total = server.computeOnServer(s -> stacks().size());
			int pages = (total + 35) / 36;
			say("%d stacks on %d pages", total, pages);
			for (int page = 0; page < pages; page++) {
				final int from = page * 36;
				ClientTests.onPlayer(server, p -> {
					List<ItemStack> all = stacks();
					p.getInventory().clearContent();
					for (int i = 0; i < 36 && from + i < all.size(); i++) p.getInventory().setItem(i, all.get(from + i));
				});
				ctx.waitTicks(5);
				ctx.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
				ctx.waitTicks(10);
				ctx.takeScreenshot(String.format(java.util.Locale.ROOT, "items32-page-%02d", page + 1));
				ctx.setScreen(() -> null);
			}
			ClientTests.onPlayer(server, p -> p.getInventory().clearContent());
		}
	}
}
