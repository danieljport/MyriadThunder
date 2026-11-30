package com.myriadthunder.test;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Stories;
import com.myriadthunder.world.Sites;
import com.myriadthunder.world.Storylines;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The first wave of story arts (2.4.39, MT_TEST=arts): the endings teach them (a relic only by the dark way), and each
 * works and costs: Unchained Tribulation strikes where you stood and will not answer without the Storm Core; Ten-Thousand
 * Blades Return cracks the blade in hand; Soul Devour heals on a kill and a soul follows, which comes at night; Magma Heart
 * gives half a step for five years and then waits three days.
 */
final class ArtsTour {
	private ArtsTour() {}

	static void say(String f, Object... a) { System.out.println("[arts] " + String.format(java.util.Locale.ROOT, f, a)); }

	static WorldData.Site home(MinecraftServer s, String sect) { return Sites.homeOf(WorldData.get(s), sect); }

	/** Put an art in slot 0 with a full reserve and nothing waiting, and cast it at a target (-1 for none). */
	static void cast(ServerPlayer p, String id, int target) {
		Cultivator c = ServerLogic.get(p);
		while (c.abil.slots.size() < 6) c.abil.slots.add(null);
		c.abil.slots.set(0, id);
		c.abil.reserve = 1;
		V6Logic.ps(p).ready.clear();
		V6Logic.ps(p).lastCastTick = -1;   // one cast a tick: the test casts more often
		V6Logic.cast(p, 0, target);
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "weather clear", "difficulty easy"}) server.runCommand(c);
			ClientTests.check(server.waitFor(s -> WorldData.get(s).placed, 2400) >= 0, "the world was sited");
			ClientTests.onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.r = 4; ServerLogic.applyStats(p, c); });
			ctx.waitTicks(20);

			// 1. the endings teach: Thunder's relic only by the dark way; Sword's lost art by the light; Soul's forbidden art by the dark
			String taught = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.stories.put("chained_storm", Stories.HEARD | Stories.WAY);
				Storylines.resolve(p, home(s, "thunder"), Stories.BY_SECT.get("thunder"), false);
				boolean lightGave = c.abil.known.contains("story_thunder");
				c.stories.put("chained_storm", Stories.HEARD | Stories.WAY);
				Storylines.resolve(p, home(s, "thunder"), Stories.BY_SECT.get("thunder"), true);
				int cores = 0;
				for (ItemStack it : p.getInventory()) if ("story_thunder".equals(it.get(V6Wares.ABILITY))) cores++;
				Storylines.resolve(p, home(s, "sword"), Stories.BY_SECT.get("sword"), false);
				Storylines.resolve(p, home(s, "soul"), Stories.BY_SECT.get("soul"), true);
				Storylines.resolve(p, home(s, "furnace"), Stories.BY_SECT.get("furnace"), false);
				return "thunder light " + lightGave + ", dark " + c.abil.known.contains("story_thunder") + " cores " + cores + "; sword " + c.abil.known.contains("story_sword")
					+ "; soul " + c.abil.known.contains("story_soul") + "; furnace " + c.abil.known.contains("story_furnace");
			});
			say("taught: %s", taught);
			ClientTests.check(taught.equals("thunder light false, dark true cores 1; sword true; soul true; furnace true"), "each ending teaches its art the right way");
			ctx.setScreen(() -> null);

			// 2. Unchained Tribulation: heaven answers where you stood
			float[] hp = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setHealth(p.getMaxHealth());
				float before = p.getHealth();
				cast(p, "story_thunder", -1);
				return new float[]{before, p.getMaxHealth()};
			});
			ctx.waitTicks(Stories.BOLT_DELAY + 10);
			float afterBolt = server.computeOnServer(s -> ClientTests.player(s).getHealth());
			say("the bolt: health %.1f to %.1f of %.1f", hp[0], afterBolt, hp[1]);
			ClientTests.check(afterBolt < hp[0] - hp[1] * 0.1f, "heaven answers where you stood");
			String noCore = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				for (ItemStack it : p.getInventory()) if ("story_thunder".equals(it.get(V6Wares.ABILITY))) it.setCount(0);
				Cultivator c = ServerLogic.get(p);
				cast(p, "story_thunder", -1);
				return "reserve " + c.abil.reserve;
			});
			say("without the core: %s", noCore);
			ClientTests.check(noCore.equals("reserve 1.0"), "without the Storm Core the art will not answer");

			// 3. Ten-Thousand Blades Return: the blade cracks
			int[] dmg = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
				cast(p, "story_sword", -1);
				ItemStack h = p.getMainHandItem();
				return new int[]{h.getDamageValue(), h.getMaxDamage()};
			});
			say("the blade: %d of %d", dmg[0], dmg[1]);
			ClientTests.check(dmg[0] >= (int) Math.ceil(dmg[1] * Stories.CRACK), "the blade in hand cracks");

			// 4. Soul Devour: a kill heals, and a soul follows (on a glass floor in the sky, nothing in the way)
			server.runCommand("fill -4 199 -4 4 199 8 glass");
			server.runCommand("tp @p 0.5 200 0.5 0 0");
			ctx.waitTicks(20);
			String soul = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Zombie z = EntityTypes.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
				p.setYRot(0); p.setXRot(0); p.setYHeadRot(0);   // facing south, level
				z.snapTo(p.getX(), p.getY(), p.getZ() + 2.5, 180, 0);
				p.level().addFreshEntity(z);
				z.setHealth(1);
				p.setHealth(p.getMaxHealth() * 0.4f);
				float before = p.getHealth();
				cast(p, "story_soul", z.getId());
				return (z.isAlive() ? "alive (" + z.getHealth() + ", sight " + p.hasLineOfSight(z) + ")" : "dead") + ", healed " + (p.getHealth() > before + p.getMaxHealth() * 0.2f) + ", haunt " + ServerLogic.get(p).haunt;
			});
			say("the soul: %s", soul);
			ClientTests.check(soul.equals("dead, healed true, haunt 1"), "Soul Devour heals on a kill and a soul follows");
			server.runCommand("time set 18000");
			ClientTests.check(server.waitFor(s -> ClientTests.player(s).hasEffect(MobEffects.DARKNESS), 1400) >= 0, "the soul comes at night");
			server.runCommand("time set noon");

			// 5. Magma Heart: half a step for five years, then three days' wait
			String magma = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.qi = 0;
				if (!c.path().qi()) return "a martial path: " + c.path();
				double need = Rules.need(c), life = c.lifePills;
				cast(p, "story_furnace", -1);
				String first = Math.round(c.qi / need * 100) + "% of a step, " + Math.round(life - c.lifePills) + " years";
				c.qi = 0;
				cast(p, "story_furnace", -1);
				return first + "; again " + Math.round(c.qi / need * 100) + "%";
			});
			say("magma heart: %s", magma);
			ClientTests.check(magma.equals("50% of a step, 5 years; again 0%"), "Magma Heart gives half a step for five years, once in three days");

			// 6. wave 2 (2.4.40): the endings teach (two lost by the light, two forbidden by the dark)
			String taught2 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				StringBuilder b = new StringBuilder();
				for (String[] e : new String[][]{{"bagua", "light"}, {"ironmountain", "light"}, {"cauldron", "dark"}, {"evergreen", "dark"}}) {
					WorldData.Site h = home(s, e[0]);
					if (h == null) { b.append(e[0]).append(" no site; "); continue; }
					Storylines.resolve(p, h, Stories.BY_SECT.get(e[0]), e[1].equals("dark"));
					b.append(e[0]).append(' ').append(c.abil.known.contains("story_" + e[0])).append("; ");
				}
				return b.toString();
			});
			say("taught (wave 2): %s", taught2);
			ClientTests.check(taught2.equals("bagua true; ironmountain true; cauldron true; evergreen true; "), "wave 2 endings teach their arts");
			ctx.setScreen(() -> null);
			// Fate Reversal: health from five seconds ago, and ill luck after
			ClientTests.onPlayer(server, p -> p.setHealth(p.getMaxHealth()));
			ctx.waitTicks(140);
			String fate = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				p.setHealth(p.getMaxHealth() * 0.3f);
				cast(p, "story_bagua", -1);
				return Math.round(p.getHealth() / p.getMaxHealth() * 100) + "% health, unlucky " + p.hasEffect(MobEffects.UNLUCK);
			});
			say("fate reversal: %s", fate);
			ClientTests.check(fate.startsWith("100% health, unlucky true"), "Fate Reversal undoes the last five seconds of harm, and luck sinks");
			// Mountain-Swallowing Body: slow as a mountain
			boolean slow = server.computeOnServer(s -> { ServerPlayer p = ClientTests.player(s); cast(p, "story_ironmountain", -1); return p.hasEffect(MobEffects.SLOWNESS); });
			ClientTests.check(slow, "the mountain is slow");
			// Root-Harvest: a quarter step for three years, once a day
			String root = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				c.qi = 0;
				double need = Rules.need(c), life = c.lifePills;
				cast(p, "story_cauldron", -1);
				String first = Math.round(c.qi / need * 100) + "% of a step, " + Math.round(life - c.lifePills) + " years";
				c.qi = 0;
				cast(p, "story_cauldron", -1);
				return first + "; again " + Math.round(c.qi / need * 100) + "%";
			});
			say("root-harvest: %s", root);
			ClientTests.check(root.equals("25% of a step, 3 years; again 0%"), "Root-Harvest gives a quarter step for three years, once a day");
			// Heartwood Graft: a grain of wood, and fire finds it
			String wood = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				cast(p, "story_evergreen", -1);
				return "wood " + ServerLogic.get(p).wood;
			});
			ctx.waitTicks(320);   // the graft's own healing runs out first
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); Cultivator c = ServerLogic.get(p); c.root.removeIf(e -> Data.Element.byName(e) == Data.Element.FIRE); if (c.root.isEmpty()) c.root.add(Data.Element.WOOD.name()); });   // a fire root does not burn at all
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(10); p.getFoodData().setSaturation(0); p.removeEffect(MobEffects.REGENERATION); p.removeEffect(MobEffects.FIRE_RESISTANCE); p.igniteForSeconds(4); });   // no natural healing to hide the burn
			ctx.waitTicks(45);
			float burnt = server.computeOnServer(s -> ClientTests.player(s).getHealth() / ClientTests.player(s).getMaxHealth());
			say("heartwood: %s, health %.2f after two seconds on fire", wood, burnt);
			ClientTests.check(wood.equals("wood 1") && burnt < 0.99f, "Heartwood Graft leaves a grain of wood, and fire finds it");
			ctx.setScreen(() -> null);

			// 7. wave 3 (2.4.41): two lost by the light, a forbidden art and a relic by the dark
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.clearFire(); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); });
			String taught3 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				StringBuilder b = new StringBuilder();
				for (String[] e : new String[][]{{"frost", "light"}, {"verdant", "light"}, {"bloodmoon", "dark"}, {"poison", "dark"}}) {
					WorldData.Site h = home(s, e[0]);
					if (h == null) { b.append(e[0]).append(" no site; "); continue; }
					Storylines.resolve(p, h, Stories.BY_SECT.get(e[0]), e[1].equals("dark"));
					b.append(e[0]).append(' ').append(c.abil.known.contains("story_" + e[0])).append("; ");
				}
				int vessels = 0;
				for (ItemStack it : p.getInventory()) if ("story_poison".equals(it.get(V6Wares.ABILITY))) vessels++;
				return b.append("vessels ").append(vessels).toString();
			});
			say("taught (wave 3): %s", taught3);
			ClientTests.check(taught3.equals("frost true; verdant true; bloodmoon true; poison true; vessels 1"), "wave 3 endings teach their arts");
			ctx.setScreen(() -> null);
			// Absolute Zero Heart: the foe freezes, and you feel nothing after
			String zero = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				net.minecraft.world.entity.monster.zombie.Husk z = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
				p.setYRot(0); p.setXRot(0); p.setYHeadRot(0);
				z.snapTo(p.getX(), p.getY(), p.getZ() + 6, 180, 0);
				p.level().addFreshEntity(z);
				z.setNoAi(true);
				z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(2000);
				z.setHealth(2000);
				cast(p, "story_frost", z.getId());
				com.myriadthunder.world.SectLife.Talk t = new com.myriadthunder.world.SectLife.Talk("someone", null);
				t.opt("Ask", null, true, q -> {});
				if (com.myriadthunder.world.StoryArts.numb(p, c)) com.myriadthunder.world.StoryArts.numbTalk(t);
				boolean held = z.hasEffect(MobEffects.SLOWNESS);
				say("husk alive %s, health %.0f", z.isAlive(), z.getHealth());
				z.discard();
				return "held " + held + ", numb " + com.myriadthunder.world.StoryArts.numb(p, c) + ", answer " + t.opts.get(0).active();
			});
			say("absolute zero: %s", zero);
			ClientTests.check(zero.equals("held true, numb true, answer false"), "Absolute Zero Heart freezes its foe, and words will not come after");
			// Spring's Embrace: health comes back, and an art is forgotten for a while
			String spring = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				p.setHealth(p.getMaxHealth() * 0.2f);
				cast(p, "story_verdant", -1);
				String forgot = c.forgot;
				boolean refused = forgot != null && com.myriadthunder.world.StoryArts.whyNot(p, c, com.myriadthunder.core.Abilities.get(forgot)) != null;
				c.forgot = null;   // the next casts must not meet a forgotten art
				return Math.round(p.getHealth() / p.getMaxHealth() * 100) + "% health, forgot " + (forgot != null) + ", refused " + refused;
			});
			say("spring's embrace: %s", spring);
			ClientTests.check(spring.equals("80% health, forgot true, refused true"), "Spring's Embrace heals and takes an art for a while");
			// Crimson Eclipse: a blood debt, and blows that drink
			String eclipse = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				float max = p.getMaxHealth();
				cast(p, "story_bloodmoon", -1);
				float debtMax = p.getMaxHealth();
				net.minecraft.world.entity.monster.zombie.Husk z = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
				z.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
				p.level().addFreshEntity(z);
				z.setNoAi(true);
				p.setHealth(debtMax * 0.5f);
				float before = p.getHealth();
				z.hurtServer(p.level(), p.level().damageSources().playerAttack(p), 10);
				float after = p.getHealth();
				z.discard();
				return "debt " + c.debt + ", max " + Math.round(debtMax / max * 100) + "%, drank " + (after > before);
			});
			say("crimson eclipse: %s", eclipse);
			ClientTests.check(eclipse.equals("debt 1, max 95%, drank true"), "Crimson Eclipse costs a blood debt and its blows drink");
			// King Gu Pact: foes near you sicken, and so do you
			int gu = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				net.minecraft.world.entity.monster.zombie.Husk z = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
				z.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
				p.level().addFreshEntity(z);
				z.setNoAi(true);
				cast(p, "story_poison", -1);
				return z.getId();
			});
			ctx.waitTicks(80);
			String guSeen = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				net.minecraft.world.entity.Entity e = p.level().getEntity(gu);
				boolean sick = e instanceof net.minecraft.world.entity.LivingEntity l && l.getHealth() < l.getMaxHealth();
				if (e != null) e.discard();
				return "foe sick " + sick + ", you poisoned " + p.hasEffect(MobEffects.POISON);
			});
			say("king gu: %s", guSeen);
			ClientTests.check(guSeen.equals("foe sick true, you poisoned true"), "King Gu Pact poisons foes near you, and you");
			ctx.setScreen(() -> null);

			// 8. wave 4 (2.4.42): four lost arts, taught by the light
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); });
			String taught4 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				StringBuilder b = new StringBuilder();
				for (String e : new String[]{"tigercrane", "wind", "taijisword", "starpalace"}) {
					WorldData.Site h = home(s, e);
					if (h == null) { b.append(e).append(" no site; "); continue; }
					Storylines.resolve(p, h, Stories.BY_SECT.get(e), false);
					b.append(e).append(' ').append(c.abil.known.contains("story_" + e)).append("; ");
				}
				return b.toString();
			});
			say("taught (wave 4): %s", taught4);
			ClientTests.check(taught4.equals("tigercrane true; wind true; taijisword true; starpalace true; "), "wave 4 endings teach their arts");
			ctx.setScreen(() -> null);
			// Tiger-Crane Unity and Wuji Extreme: the balance thrown towards and to its extreme
			String taiji = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				net.minecraft.world.entity.monster.zombie.Husk z = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
				p.setYRot(0); p.setXRot(0); p.setYHeadRot(0);
				z.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
				p.level().addFreshEntity(z);
				z.setNoAi(true);
				z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100000);
				z.setHealth(100000);
				c.taiji = 10;
				cast(p, "story_tigercrane", z.getId());
				long unity = Math.round(c.taiji);
				c.taiji = -5;
				cast(p, "story_taijisword", z.getId());
				long wuji = Math.round(c.taiji);
				boolean hurt = z.getHealth() < 100000;
				z.discard();
				return "unity " + unity + ", wuji " + wuji + ", hurt " + hurt;
			});
			say("taiji arts: %s", taiji);
			ClientTests.check(taiji.equals("unity 40, wuji -100, hurt true"), "Tiger-Crane Unity pushes the balance on, Wuji Extreme to its extreme");
			// Rootless Wind: swift, and no bed holds you
			String wind = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				cast(p, "story_wind", -1);
				return "rootless " + com.myriadthunder.world.StoryArts.rootless(p);
			});
			say("rootless wind: %s", wind);
			ClientTests.check(wind.equals("rootless true"), "Rootless Wind holds no bed");
			// Star Devouring: everything ready at once, and night falls on you
			String star = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				V6Logic.ps(p).ready.put("story_soul", p.level().getGameTime() + 2000);
				c.abil.slots.set(1, "story_soul");
				c.abil.reserve = 1;
				V6Logic.ps(p).lastCastTick = -1;
				c.abil.slots.set(0, "story_starpalace");
				V6Logic.ps(p).ready.remove("story_starpalace");
				V6Logic.cast(p, 0, -1);
				boolean ready = V6Logic.ps(p).ready.getOrDefault("story_soul", 0L) <= p.level().getGameTime();
				return "reserve " + c.abil.reserve + ", ready " + ready + ", dark " + p.hasEffect(MobEffects.DARKNESS);
			});
			say("star devouring: %s", star);
			ClientTests.check(star.equals("reserve 1.0, ready true, dark true"), "Star Devouring readies everything, and night falls on you");
			ctx.setScreen(() -> null);

			// 9. wave 5 (2.4.43): two lost arts by the light, the Dragon King's relic by the dark
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); });
			String taught5 = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				StringBuilder b = new StringBuilder();
				for (String[] e : new String[][]{{"vajra", "light"}, {"phoenix", "light"}, {"dragon", "dark"}}) {
					WorldData.Site h = home(s, e[0]);
					if (h == null) { b.append(e[0]).append(" no site; "); continue; }
					Storylines.resolve(p, h, Stories.BY_SECT.get(e[0]), e[1].equals("dark"));
					b.append(e[0]).append(' ').append(c.abil.known.contains("story_" + e[0])).append("; ");
				}
				int relics = 0;
				for (ItemStack it : p.getInventory()) if ("story_dragon".equals(it.get(V6Wares.ABILITY))) relics++;
				return b.append("relics ").append(relics).toString();
			});
			say("taught (wave 5): %s", taught5);
			ClientTests.check(taught5.equals("vajra true; phoenix true; dragon true; relics 1"), "wave 5 endings teach their arts");
			ctx.setScreen(() -> null);
			// Nirvana Rebirth: a death while the flame burns is not the end, but it scars
			String rebirth = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				Cultivator c = ServerLogic.get(p);
				float max = p.getMaxHealth();
				double life = c.lifePills;
				cast(p, "story_phoenix", -1);
				p.hurtServer(p.level(), p.level().damageSources().genericKill(), 100000);
				return "alive " + p.isAlive() + ", health " + Math.round(p.getHealth() / p.getMaxHealth() * 100) + "%, scars " + c.scars + ", max " + Math.round(p.getMaxHealth() / max * 100) + "%, years " + Math.round(life - c.lifePills);
			});
			say("nirvana rebirth: %s", rebirth);
			ClientTests.check(rebirth.equals("alive true, health 50%, scars 1, max 97%, years 5"), "Nirvana Rebirth raises you once, for years and a scar");
			// Dragon's Wrath: foes struck, and madness after
			String dragon = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				net.minecraft.world.entity.monster.zombie.Husk z = EntityTypes.HUSK.create(p.level(), EntitySpawnReason.COMMAND);
				z.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
				p.level().addFreshEntity(z);
				z.setNoAi(true);
				z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100000);
				z.setHealth(100000);
				cast(p, "story_dragon", -1);
				boolean hurt = z.getHealth() < 100000;
				z.discard();
				return "hurt " + hurt + ", mad " + p.hasEffect(MobEffects.NAUSEA);
			});
			say("dragon's wrath: %s", dragon);
			ClientTests.check(dragon.equals("hurt true, mad true"), "Dragon's Wrath strikes all around, and madness follows");
			// Wrathful Vajra Form: the golden body, then the collapse
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); p.removeAllEffects(); cast(p, "story_vajra", -1); });
			ctx.waitTicks(15 * 20 + 10);
			String vajra = server.computeOnServer(s -> {
				ServerPlayer p = ClientTests.player(s);
				net.minecraft.world.effect.MobEffectInstance e = p.getEffect(MobEffects.SLOWNESS);
				return "collapsed " + (e != null && e.getAmplifier() == 2) + ", weak " + p.hasEffect(MobEffects.WEAKNESS);
			});
			say("vajra form: %s", vajra);
			ClientTests.check(vajra.equals("collapsed true, weak true"), "Wrathful Vajra Form collapses when it ends");
			ctx.setScreen(() -> null);
			say("PASS");
		}
	}
}
