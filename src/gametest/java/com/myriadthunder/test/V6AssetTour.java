package com.myriadthunder.test;

import com.myriadthunder.V6Particles;
import com.myriadthunder.V6Wares;
import com.myriadthunder.client.CultivationScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Asset check for the v6 registrations (Sonnet thread). Runs only with MT_TEST=assets: it shows every new item, block, banner
 * and particle once, so a missing model, texture or particle definition shows up in the log and in the screenshots.
 */
public final class V6AssetTour implements FabricClientGameTest {
	static TestServerContext server;
	static ClientGameTestContext ctx;

	/** Run a command at the player, in coordinates relative to the player's feet. */
	static void at(String cmd) { server.runCommand("execute as @p at @s run " + cmd); }

	static String display(String item, String comps, double x, double y, double z) {
		return String.format(Locale.ROOT, "summon item_display ~%.2f ~%.2f ~%.2f {billboard:\"center\",item:{id:\"%s\",count:1%s},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]}}",
			x, y, z, item, comps.isEmpty() ? "" : ",components:{" + comps + "}");
	}

	@Override
	public void runTest(ClientGameTestContext c) {
		if (!"assets".equals(System.getenv("MT_TEST"))) return;
		if (System.getenv("MT_DEMO") != null && "layout".equals(System.getenv("MT_TOUR"))) { LayoutTour.run(c); return; }   // one sect's layout on the showcase plot
		if (System.getenv("MT_DEMO") != null && "interiors".equals(System.getenv("MT_TOUR"))) { LayoutTour.runInteriors(c); return; }   // inside the stock buildings of one sect
		if ("camp".equals(System.getenv("MT_TOUR"))) { LayoutTour.runCamp(c); return; }   // the Wandering Wind's great camp
		if ("recipes".equals(System.getenv("MT_TOUR"))) { RecipeCheck.run(c); return; }   // craft every sect building block
		ctx = c;
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("weather clear");
			server.runCommand("gamemode creative @p");
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
			ctx.waitTicks(80);
			at("fill ~-8 ~-1 ~-4 ~8 ~-1 ~16 minecraft:smooth_stone");
			at("fill ~-8 ~ ~14 ~8 ~6 ~14 minecraft:stone_bricks");
			ctx.waitTicks(20);

			// items, two rows of eleven, seven blocks away: scrolls, talismans, fragment, pills, treasures
			List<String> row = new ArrayList<>();
			for (int g = 0; g < 5; g++) row.add(display("myriadthunder:ability_scroll", "\"myriadthunder:grade\":" + g, 0, 0, 0));
			for (int g = 0; g < 5; g++) row.add(display("myriadthunder:method_scroll", "\"myriadthunder:grade\":" + g, 0, 0, 0));
			row.add(display("myriadthunder:method_fragment", "", 0, 0, 0));
			for (int g = 0; g < 5; g++) row.add(display("myriadthunder:sect_talisman", "\"myriadthunder:grade\":" + g, 0, 0, 0));
			for (String p : new String[] {"blood_essence_pill", "bloodline_awakening_pill", "body_tempering_pill"}) row.add(display("myriadthunder:" + p, "", 0, 0, 0));
			for (String s : V6Wares.SECTS) row.add(display("myriadthunder:sect_treasure_" + s, "", 0, 0, 0));
			for (int i = 0; i < row.size(); i++) {
				int r = i / 11, col = i % 11;
				String cmd = row.get(i).replaceFirst("~0\\.00 ~0\\.00 ~0\\.00", String.format(Locale.ROOT, "~%.2f ~%.2f ~7.00", col - 5.0, 3.2 - 1.1 * r));
				at(cmd);
			}
			ctx.waitTicks(40);
			ctx.takeScreenshot("v6-items");
			server.runCommand("kill @e[type=minecraft:item_display]");

			// wave 2: the martial pills of all fourteen realms (picked by martial_realm, body tinted by tier and ring by grade), and the harmony pill
			List<String> pills = new ArrayList<>();
			int[] body = {0x9aa7b0, 0x7fd0c0, 0x6fb4ff, 0xb48cff, 0xffc861, 0xff7a9c, 0xff7a55};
			int[] ring = {0xb9bbd6, 0x7fd8b0, 0x6cb8ff, 0xf2c76b};
			for (int m = 1; m <= 14; m++)
				pills.add(display("myriadthunder:martial_pill", "\"myriadthunder:martial_realm\":" + m + ",\"minecraft:custom_model_data\":{colors:[" + body[m % body.length] + "," + ring[m % ring.length] + "]}", 0, 0, 0));
			pills.add(display("myriadthunder:harmony_pill", "\"minecraft:custom_model_data\":{colors:[" + body[2] + "," + ring[3] + "]}", 0, 0, 0));
			for (int i = 0; i < pills.size(); i++) {
				int r = i / 8, col = i % 8;
				at(pills.get(i).replaceFirst("~0\\.00 ~0\\.00 ~0\\.00", String.format(Locale.ROOT, "~%.2f ~%.2f ~7.00", col - 1.5, 3.2 - 1.2 * r)));
			}
			ctx.waitTicks(40);
			ctx.takeScreenshot("v6-martial-pills");
			server.runCommand("kill @e[type=minecraft:item_display]");

			// blocks: the four stations and the banners on the wall
			at("setblock ~-3 ~ ~5 myriadthunder:pressure_dummy");
			at("setblock ~-1 ~ ~5 myriadthunder:body_trial_pillar");
			at("setblock ~1 ~ ~5 myriadthunder:treasure_pedestal");
			at("setblock ~3 ~ ~5 myriadthunder:auction_block");
			for (int i = 0; i < V6Wares.SECTS.length; i++) {
				int x = (i % 9) - 4, y = 3 + 2 * (i / 9);
				at(String.format(Locale.ROOT, "setblock ~%d ~%d ~13 myriadthunder:sect_banner_%s[facing=north]", x, y - 1, V6Wares.SECTS[i]));
			}
			server.runCommand("time set noon");
			ctx.waitTicks(80);
			ctx.takeScreenshot("v6-blocks");
			ctx.runOnClient(mc -> { });
			server.runCommand("tp @p 0.5 -60 9.5 0 5");
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-banners");
			// dining tables: hall 0 to 3 in a row, outer to leader
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			for (int x = -3; x <= 3; x += 2) at("setblock ~" + x + " ~ ~5 minecraft:air");
			for (int h = 0; h < 4; h++) at(String.format(Locale.ROOT, "setblock ~%d ~ ~8 myriadthunder:dining_table[hall=%d]", h * 2 - 3, h));
			server.runCommand("tp @p 0.5 -59.2 5.6 0 30");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-dining-tables");
			// chest loot: every roll of the dying elder table is a method scroll with a grade, so the 26.3 modifier key is read
			server.runOnServer(srv -> {
				var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, com.myriadthunder.MyriadThunder.id("chests/dying_elder"));
				var table = srv.reloadableRegistries().getLootTable(key);
				var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(srv.overworld())
					.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
					.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
				for (int i = 0; i < 20; i++)
					for (var st : table.getRandomItems(params))
						if (!st.is(V6Wares.METHOD_SCROLL) || st.get(com.myriadthunder.ModContent.GRADE) == null) throw new AssertionError("dying_elder roll is " + st + " " + st.getComponentsPatch());
			});
			// the loot table drops the table of the same hall, with its name; the stack builder agrees
			for (int h = 0; h < 4; h++) {
				at(String.format(Locale.ROOT, "loot replace entity @s hotbar.%d mine %d -60 8 mainhand", h, h * 2 - 3));
				final int hh = h;
				server.runOnServer(srv -> {
					net.minecraft.world.item.ItemStack st = srv.getPlayerList().getPlayers().get(0).getInventory().getItem(hh);
					net.minecraft.world.item.ItemStack ref = V6Wares.diningTable(hh);
					if (st.isEmpty() || !st.is(V6Wares.DINING_TABLE_ITEM)
						|| !net.minecraft.world.item.ItemStack.isSameItemSameComponents(st, ref))
						throw new AssertionError("dining table loot for hall " + hh + " is " + st.getComponents() + ", expected " + ref.getComponents());
				});
			}
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			for (int h = 0; h < 4; h++) at(String.format(Locale.ROOT, "setblock ~%d ~ ~8 minecraft:air", h * 2 - 3));
			// cloud blocks: a puff in front of the banner wall (soft white, you walk through it)
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-4 ~16 ~14 ~4 ~17 ~17 myriadthunder:cloud_block");
			at("fill ~-2 ~18 ~14 ~2 ~18 ~17 myriadthunder:cloud_block");
			at("fill ~1 ~15 ~10 ~3 ~15 ~12 myriadthunder:cloud_block");
			server.runCommand("tp @p 0.5 -60 3.5 0 -30");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(40);
			ctx.takeScreenshot("v6-cloud-block");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-4 ~15 ~10 ~4 ~18 ~17 minecraft:air");

			// what the sects are built of: a column per sect, paving, plaster, pillar, roof tile, stairs, slab from the ground up
			String[] kinds = {"paving", "plaster", "pillar", "tile", "tile_stairs[facing=south]", "tile_slab[type=bottom]", "paving_stairs[facing=south]", "paving_slab[type=bottom]"};
			for (int i = 0; i < V6Wares.SECTS.length; i++)
				for (int k = 0; k < kinds.length; k++)
					at(String.format(Locale.ROOT, "setblock ~%d ~%d ~12 myriadthunder:%s_%s", i - 9, k, V6Wares.SECTS[i], kinds[k]));
			server.runCommand("tp @p 0.5 -58 -2 0 5");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-sect-building");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-10 ~ ~12 ~10 ~6 ~12 minecraft:air");

			// sect uniforms: five sects a shot, one row each, the five ranks (outer, inner, core, elder, leader) across, seen from above and behind
			String[] sects = {"thunder", "furnace", "sword", "ironmountain", "tigercrane", "vajra", "cauldron", "bagua", "evergreen", "starpalace",
				"bloodmoon", "poison", "soul", "wind", "frost", "verdant", "taijisword", "phoenix", "dragon"};
			String[] ranks = {"disciple", "inner", "core", "elder", "leader"};
			server.runCommand("gamemode spectator @p");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			for (int shot = 0; shot * 5 < sects.length; shot++) {
				final int first = shot * 5;
				server.runOnServer(srv -> {
					net.minecraft.server.level.ServerLevel lv = srv.overworld();
					for (int r = 0; r < 5 && first + r < sects.length; r++)
						for (int t = 0; t < ranks.length; t++) {
							com.myriadthunder.creature.Npc n = com.myriadthunder.creature.Creatures.NPC.create(lv, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
							if (n == null) continue;
							n.setNoAi(true); n.temp = true;
							n.setSkin(sects[first + r] + "_" + ranks[t] + "_" + ((first + r + t) % 2 == 0 ? "m" : "f"));
							n.snapTo(0.5 + (t - 2) * 1.5, -60, 3.0 + r * 1.5, 180, 0); n.setYBodyRot(180f); n.setYHeadRot(180f);
							lv.addFreshEntity(n);
						}
				});
				server.runCommand("tp @p 0.5 -55.2 -0.5 0 42");
				ctx.waitTicks(60);
				ctx.takeScreenshot("v6-uniforms-" + (shot + 1));
				server.runCommand("kill @e[type=myriadthunder:cultivator]");
				ctx.waitTicks(5);
			}
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			// the robes (2.4.11): three sects, outer, inner and core, worn by stands
			String[] robeSects = {"thunder", "sword", "frost", "bloodmoon", "verdant"};
			server.runCommand("gamemode spectator @p");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runOnServer(srv -> {
				net.minecraft.server.level.ServerLevel lv = srv.overworld();
				for (int r = 0; r < robeSects.length; r++) for (int k = 0; k < 3; k++) {
					net.minecraft.world.entity.decoration.ArmorStand st = new net.minecraft.world.entity.decoration.ArmorStand(lv, 0.5 + (k - 1) * 1.6, -60, 3.0 + r * 1.6);
					st.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, com.myriadthunder.ModContent.robe(robeSects[r], k));
					st.setYRot(180);
					lv.addFreshEntity(st);
				}
			});
			server.runCommand("tp @p 0.5 -55.2 -0.5 0 42");
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-robes");
			server.runCommand("kill @e[type=minecraft:armor_stand]");
			ctx.waitTicks(5);
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("gamemode creative @p");
			server.runCommand("tp @p 0.5 -60 0.5 0 0");

			// festival decor (2.4.12): lanterns hung from a beam and banners on the wall behind
			at("fill ~-7 ~ ~12 ~7 ~5 ~12 minecraft:stone_bricks");
			at("fill ~-7 ~4 ~11 ~7 ~4 ~11 minecraft:dark_oak_planks");
			for (int i = -6; i <= 6; i += 2) at("setblock ~" + i + " ~3 ~11 myriadthunder:festival_lantern");
			for (int i = -5; i <= 5; i += 5) at("setblock ~" + i + " ~3 ~11 myriadthunder:" + (i < 0 ? "war_banner" : i > 0 ? "truce_banner" : "festival_banner") + "[facing=north]");   // war, festival and truce (2.4.14)
			server.runCommand("tp @p 0.5 -58 2 0 6");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-festival-decor");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-7 ~ ~11 ~7 ~5 ~12 minecraft:air");

			// the spirit herb in its four ages and the vein heart in its four states (2.4.15)
			at("fill ~-7 ~ ~12 ~7 ~5 ~12 minecraft:stone_bricks");
			at("fill ~-7 ~-1 ~7 ~7 ~-1 ~9 minecraft:farmland[moisture=7]");
			at("fill ~-7 ~-1 ~6 ~7 ~-1 ~6 minecraft:water");
			for (int a = 0; a < 4; a++) for (int k = 0; k < 3; k++) at("setblock ~" + (-6 + a * 2 + k % 2 * 8) + " ~ ~" + (7 + k % 3) + " myriadthunder:spirit_herb[age=" + a + "]");
			for (int h = 0; h < 4; h++) at("setblock ~" + (-3 + h * 2) + " ~ ~10 myriadthunder:vein_heart[health=" + h + "]");
			server.runCommand("tp @p 0.5 -58 2 0 14");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-herb-and-heart");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-7 ~-1 ~6 ~7 ~5 ~12 minecraft:air");

			// materials and cloth (2.4.19): the items in two rows, then the blocks, the cotton bush in its four ages, the podium and the incense burner
			List<String> mats = new ArrayList<>();
			for (String m : new String[] {"jade", "raw_cold_iron", "cold_iron_ingot", "meteorite_steel_ingot", "gold_essence_copper_ingot", "spirit_steel_ingot", "cotton", "silk_cloth", "jade_silk", "cotton_seeds", "cotton_robe", "silk_robe", "jade_silk_robe", "wanderers_journal", "sealed_letter", "invitation"})
				mats.add(display("myriadthunder:" + m, "", 0, 0, 0));
			for (int i = 0; i < mats.size(); i++) at(mats.get(i).replaceFirst("~0\\.00 ~0\\.00 ~0\\.00", String.format(Locale.ROOT, "~%.2f ~%.2f ~7.00", (i % 8) - 3.5, 3.0 - 1.2 * (i / 8))));
			at("fill ~-6 ~-1 ~8 ~6 ~6 ~8 minecraft:smooth_stone");
			server.runCommand("tp @p 0.5 -58 2 0 4");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(40);
			ctx.takeScreenshot("v6-materials-items");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			at("fill ~-6 ~-1 ~8 ~6 ~6 ~8 minecraft:air");
			server.runCommand("kill @e[type=minecraft:item_display]");
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-7 ~ ~12 ~7 ~5 ~12 minecraft:stone_bricks");
			at("fill ~-7 ~-1 ~7 ~7 ~-1 ~9 minecraft:farmland[moisture=7]");
			at("fill ~-7 ~-1 ~6 ~7 ~-1 ~6 minecraft:water");
			String[] cube = {"jade_ore", "deepslate_jade_ore", "cold_iron_ore", "deepslate_cold_iron_ore", "jade_tiles", "jade_pillar", "jade_formation_core"};
			for (int i = 0; i < cube.length; i++) at("setblock ~" + (-6 + i * 2) + " ~ ~11 myriadthunder:" + cube[i]);
			for (int a2 = 0; a2 < 4; a2++) for (int k = 0; k < 3; k++) at("setblock ~" + (-6 + a2 * 2) + " ~ ~" + (7 + k) + " myriadthunder:cotton_bush[age=" + a2 + "]");
			at("setblock ~3 ~ ~8 myriadthunder:lecture_podium[facing=south]");
			at("setblock ~5 ~ ~8 myriadthunder:incense_burner");
			at("setblock ~5 ~ ~9 myriadthunder:jade_pillar[axis=y]"); at("setblock ~5 ~1 ~9 myriadthunder:jade_pillar[axis=y]");
			server.runCommand("tp @p 0.5 -58 2 0 14");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			ctx.waitTicks(60);
			ctx.takeScreenshot("v6-materials-blocks");
			ctx.runOnClient(mc -> mc.gui.hud.toggle());
			server.runCommand("tp @p 0.5 -60 0.5 0 0");
			at("fill ~-7 ~-1 ~6 ~7 ~5 ~12 minecraft:air");

			// every particle once, a few rounds so the sprites are alive in the shot
			int n = V6Particles.TYPES.size();
			for (int round = 0; round < 6; round++) {
				int i = 0;
				for (String id : V6Particles.TYPES.keySet()) {
					double x = (i % 7) - 3.0, y = 2.8 - 0.9 * (i / 7);
					at(String.format(Locale.ROOT, "particle myriadthunder:%s ~%.1f ~%.1f ~4 0 0 0 0 3 force", id, x, y));
					i++;
				}
				ctx.waitTicks(4);
			}
			ctx.takeScreenshot("v6-particles");
			System.out.println("[assets] particles shown: " + n);
		}
	}
}
