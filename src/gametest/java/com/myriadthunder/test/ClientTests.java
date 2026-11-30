package com.myriadthunder.test;

import com.myriadthunder.Gates;
import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Creatures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Consumer;
import java.util.function.Function;

/** Plays through the mod in a real client: creation, the HUD, every tab, a tribulation, a master and a heart demon. */
public final class ClientTests implements FabricClientGameTest {
	static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

	static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

	static void onPlayer(TestServerContext server, Consumer<ServerPlayer> f) { server.runOnServer(s -> f.accept(player(s))); }
	static <T> T fromPlayer(TestServerContext server, Function<ServerPlayer, T> f) { return server.computeOnServer(s -> f.apply(player(s))); }

	@Override
	public void runTest(ClientGameTestContext ctx) {
		String only = System.getenv("MT_TEST");
		com.myriadthunder.world.StartTown.enabled = "start".equals(only);   // 2.5.1.5: the other tours script their scenes by the spawn
		if ("assets".equals(only)) return; // V6AssetTour runs on its own
		if ("items32".equals(only)) { Items32Tour.run(ctx); return; } // every item at 32 px, the registry lint and inventory pages (2.5.1.10)
		if ("loading".equals(only)) { LoadingTour.run(ctx); return; } // the loading animation (2.4.13.1)
		if ("start".equals(only)) { StartTour.run(ctx); return; } // a new character begins in a town (2.5.1.5)
		if ("townhall".equals(only)) { TownHallTour.run(ctx); return; } // the Town hall of plan generation 19, room by room (2.5.1.4)
		if ("estatepeople".equals(only)) { EstatePeopleTour.run(ctx); return; } // the Murong estate's household at home (2.5.1.6)
		if ("charter".equals(only)) { CharterTour.run(ctx); return; } // the Charter Courts and House Xuan's wing (2.5.1.7, WP-C)
		if ("trails".equals(only)) { TrailsTour.run(ctx); return; } // the Mu and Ren estate trails (2.5.1.7, WP-T)
		if ("looks".equals(only)) { LooksTour.run(ctx); return; } // family looks (2.5.1.7, WP-L)
		if ("familycodex".equals(only)) { FamilyCodexTour.run(ctx); return; } // the Codex family pages and trees (2.5.1.7, WP-K)
		if ("townedge".equals(only)) { TownEdgeTour.run(ctx); return; } // town edges: scars, floating blocks, the label (playtest 2026-11-25)
		if ("effects".equals(only)) { EffectsTour.run(ctx); return; } // the effects framework and attack graphics (2.5.1.11, 2.5.1.12)
		if ("aura".equals(only)) { AuraTour.run(ctx); return; } // the cultivation aura (2.5.1.13)
		if ("ui".equals(only)) { UiTour.run(ctx); return; } // the simpler screens and the Codex (2.5.0.0)
		if ("missions".equals(only)) { MissionsTour.run(ctx); return; } // the mission board (2.4.17)
		if ("materials".equals(only)) { MaterialsTour.run(ctx); return; } // jade, cold iron, cloth, robes (2.4.19)
		if ("formations".equals(only)) { FormationsTour.run(ctx); return; } // player-built formations and talismans (2.4.25)
		if ("roads".equals(only)) { RoadsTour.run(ctx); return; } // the great roads and their bridges (2.4.26)
		if ("storage".equals(only)) { StorageTour.run(ctx); return; } // spiritual storage (2.4.32)
		if ("mining".equals(only)) { MiningTour.run(ctx); return; } // realm-scaled digging (2.4.33)
		if ("roadside".equals(only)) { RoadsideTour.run(ctx); return; } // hermitages and graves (2.4.34)
		if ("trials".equals(only)) { TrialTour.run(ctx); return; } // promotion trials (2.4.35)
		if ("law".equals(only)) { LawTour.run(ctx); return; } // rules and punishment (2.4.36)
		if ("access".equals(only)) { AccessTour.run(ctx); return; } // closed doors and guards, the gate of the entry flow (2.4.55, 2.4.54)
		if ("duty".equals(only)) { DutyTour.run(ctx); return; } // the duty roster and the night watch (2.4.56)
		if ("events".equals(only)) { EventsTour.run(ctx); return; } // sect events: tide, spy, visitor (2.4.57)
		if ("run".equals(only)) { RunTour.run(ctx); return; } // the polish pass: a run-through of each sect (2.4.59)
		if ("story".equals(only)) { StoryTour.run(ctx); return; } // the storyline engine (2.4.37)
		if ("dungeon".equals(only)) { DungeonTour.run(ctx); return; } // the dungeons under the sects (2.4.38)
		if ("arts".equals(only)) { ArtsTour.run(ctx); return; } // the first wave of story arts (2.4.39)
		if ("motion".equals(only)) { MotionTour.run(ctx); return; } // attack movement and pill effects (2.5.1.14, 2.5.1.15)
		if ("robe".equals(only)) { RobeTour.run(ctx); return; } // the full-length robe and the look slot (2.4.31)
		if ("skins".equals(only)) { SkinsTour.run(ctx); return; } // 2.5.1.9: the drawn sect skins and their 3D pieces
		if ("forge".equals(only)) { ForgeTour.run(ctx); return; } // the forge and Formations II (2.4.30)
		if ("gear".equals(only)) { GearTour.run(ctx); return; } // spiritual gear, the equipment page and Light Streak (2.4.29)
		if ("lands".equals(only)) { LandsTour.run(ctx); return; } // the sect lands in a new world (2.4.46)
		if ("travel".equals(only)) { TravelTour.run(ctx); return; } // carriages, the capital's arrays and the chamber under the market, the dining tables (2.4.45)
		if ("bigdoors".equals(only)) { LargeDoorsTour.run(ctx); return; } // large doors: placing, pairing, opening, breaking, the colossal swing (2.4.28)
		if ("doors".equals(only)) { DoorsTour.run(ctx); return; } // large doors, every part closed and open (2.4.28)
		if ("bath".equals(only)) { BathTour.run(ctx); return; } // herbal baths with no crouch, and the great bath (2.4.26)
		if ("traits".equals(only)) { TraitsTour.run(ctx); return; } // elemental and path traits, breath by realm (2.4.27)
		if ("walk".equals(only)) { WalkTour.run(ctx); return; } // walking in legs, lecture seats, the token's guide and the journal (2.4.18)
		if ("martial".equals(only)) { MartialTour.run(ctx); return; } // the martial pills below Peak Master brew and open their gates (2.4.16b)
		if ("demo".equals(only)) { DemoTour.run(ctx); return; } // the toolkit's showcases (needs MT_DEMO=1 as well)
		if ("director".equals(only)) { DirectorTour.run(ctx); return; } // the Encounter Director in a real world
		if ("damage".equals(only)) { DamageTour.run(ctx); return; } // the damage pipeline: cost and known blows
		if ("sync".equals(only)) { SyncProof.run(ctx); return; } // what reaches the moved player's own client
		if ("resources".equals(only)) { ResourcesTour.run(ctx); return; } // the sect's resources (2.4.15)
		if ("relations".equals(only)) { RelationsTour.run(ctx); return; } // relations between sects (2.4.14)
		if ("masters".equals(only)) { MastersTour.run(ctx); return; } // masters and the scripture pavilion (2.4.13)
		if ("life".equals(only)) { SectLifeTour.run(ctx); return; } // the sect's day, lectures, festivals (2.4.12)
		if ("build".equals(only)) { SectBuildTour.run(ctx); return; } // who may build in a sect, lessons, farmers (2.4.11)
		if ("residence".equals(only)) { ResidenceTour.run(ctx); return; } // residence tokens, bed claims and the crystal market (2.4.10)
		if (!"world".equals(only)) { gates(ctx); SyncProof.run(ctx); }
		if (!"gates".equals(only)) WorldTour.run(ctx);
	}

	void v6(ClientGameTestContext ctx, TestServerContext server) {
		onPlayer(server, p -> {
			Cultivator c = ServerLogic.get(p);
			check(c.v == Cultivator.SAVE_VERSION && c.methods.main != null, "a new cultivator starts with a main method");
			String[] ids = {"palm", "abil_frost_lotus", "abil_thunder_spear", "abil_iron_skin"};
			for (String id : ids) Rules.learnAbility(c, id, null);
			for (int i = 0; i < ids.length; i++) check(Rules.slotAbility(c, Rules.derive(c), i, ids[i]) == null, "slot " + i + " takes " + ids[i]);
			c.abil.reserve = 1;
			p.setYRot(0); p.setXRot(10);
			net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
			net.minecraft.world.entity.Mob m = net.minecraft.world.entity.EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			check(m != null, "a husk to fight");
			m.snapTo(at.x, p.getY(), at.z, 180, 0);
			m.setNoAi(true);
			m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
			m.setHealth(1000);
			p.level().addFreshEntity(m);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.position().add(0, 1, 0));
		});
		ctx.waitTicks(10);
		// slot 1 (Z): Palm Strike, from the real key
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_Z);
		ctx.waitTicks(5);
		check(fromPlayer(server, p -> ServerLogic.get(p).abil.reserve < 1), "the ability key cast Palm Strike and spent reserve");
		// the other slots, as the key handler sends them
		for (int slot = 1; slot < 4; slot++) {
			final int s = slot;
			onPlayer(server, p -> { ServerLogic.get(p).abil.reserve = 1; com.myriadthunder.V6Logic.cast(p, s, -1); });
			ctx.waitTicks(3);
		}
		check(fromPlayer(server, p -> {
			for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) if (e instanceof net.minecraft.world.entity.monster.zombie.Husk h) return h.getHealth() < 1000;
			return false;
		}), "the husk took damage from the casts");
		check(fromPlayer(server, p -> p.getAbsorptionAmount() > 0), "Iron Skin gave a ward");
		ctx.waitTicks(10);
		ctx.takeScreenshot("06a-v6-abilities");
		// a method scroll read from the hand
		onPlayer(server, p -> {
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.myriadthunder.V6Wares.methodScroll(1, "meth_golden_crow_sword"));
			com.myriadthunder.V6Logic.useItem(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND);
			check(ServerLogic.get(p).methods.known.containsKey("meth_golden_crow_sword"), "the scroll taught its method");
			ServerLogic.get(p).abil.reserve = 1;
		});
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.METHODS));
		ctx.waitTicks(25);
		ctx.takeScreenshot("06b-v6-methods");
		ctx.setScreen(() -> null);
		onPlayer(server, p -> { for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) if (!(e instanceof ServerPlayer)) e.discard(); });
		ctx.waitTicks(5);
	}

	void wave3(ClientGameTestContext ctx, TestServerContext server) {
		// sit on a Jade mat: it counts as meditating, the mat's grade counts, and the aura shows
		BlockPos mat = fromPlayer(server, p -> {
			BlockPos at = p.blockPosition().relative(p.getDirection(), 2);
			p.level().setBlockAndUpdate(at, com.myriadthunder.Wares.MAT[2].defaultBlockState());
			Cultivator c = ServerLogic.get(p);
			c.root.clear(); c.root.add("FIRE");
			c.phys = "nineyang"; c.physDormant = false;
			p.setShiftKeyDown(false);
			String why = com.myriadthunder.creature.Seat.trySit(p, at);
			check(why == null, "sat down on the mat (" + why + ", at " + at + ", player " + p.blockPosition() + ")");
			check(p.getVehicle() instanceof com.myriadthunder.creature.Seat, "riding the seat");
			return at;
		});
		ctx.waitTicks(70);
		check(fromPlayer(server, p -> ServerLogic.env(p).meditating()), "sitting counts as meditating");
		check(fromPlayer(server, p -> ServerLogic.live(p).qi != null && Math.abs(ServerLogic.live(p).qi.mat - Data.MAT_MULT[2]) < 1e-9), "the jade mat's grade counts while seated");
		check(fromPlayer(server, p -> "fire,rare".equals(p.getAttached(ServerLogic.AURA))), "the aura is synced: fire, and a Rare body");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		ctx.waitTicks(10);
		ctx.takeScreenshot("08a-v6-seated-aura");
		ctx.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		onPlayer(server, p -> p.stopRiding());
		ctx.waitTicks(10);
		check(fromPlayer(server, p -> p.level().getEntitiesOfClass(com.myriadthunder.creature.Seat.class, p.getBoundingBox().inflate(8)).isEmpty()), "the empty seat is gone");
		onPlayer(server, p -> p.level().setBlockAndUpdate(mat, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
		// a dining table: right-click is taken, and outside a sect's grounds the stewards refuse
		onPlayer(server, p -> {
			BlockPos at = p.blockPosition().relative(p.getDirection(), 2);
			p.level().setBlockAndUpdate(at, com.myriadthunder.V6Wares.DINING_TABLE.defaultBlockState().setValue(com.myriadthunder.block.DiningTableBlock.HALL, 1));
			net.minecraft.world.level.block.state.BlockState st = p.level().getBlockState(at);
			check(com.myriadthunder.Dining.isTable(st) && com.myriadthunder.Dining.hallOf(st) == 1, "an inner hall table");
			Cultivator c = ServerLogic.get(p);
			if (c.sect != null) Rules.leave(c);
			com.myriadthunder.Dining.eat(p, at, st);
			check(c.mealLeft == 0, "no meal outside a sect's grounds");
			Rules.join(c, "thunder");
			c.rank = Data.RANK_INNER;
			check(com.myriadthunder.core.Halls.eat(c, "thunder", 1) == null && c.mealMult == com.myriadthunder.core.Halls.MEAL_MULT[1], "an inner disciple eats in the inner hall");
			int id = 0;
			while (com.myriadthunder.core.Halls.kindOf("thunder", id) != com.myriadthunder.core.Halls.Kind.QI) id++;
			check(com.myriadthunder.core.Halls.accept(c, "thunder", id, "Lin Feng", Data.RANK_ELDER, 99, 0) == null, "taken as a personal disciple");
			p.level().setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			ServerLogic.sendView(p, true);
		});
		ctx.runOnClient(mc -> com.myriadthunder.client.UiProbe.openFold("sect.more"));   // the master and mechanics lines sit under a fold since 2.5.1.2
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.SECT));
		ctx.waitTicks(25);
		ctx.takeScreenshot("08b-v6-sect-master-meal");
		ctx.setScreen(() -> null);
		ctx.waitTicks(5);
		// 2.4.2: the signature method came with joining; the treasure comes at Core Disciple
		onPlayer(server, p -> {
			Cultivator c = ServerLogic.get(p);
			check(c.methods.known.containsKey("sig_thunder"), "the signature method is given on joining");
			c.rank = Data.RANK_CORE;
		});
		ctx.waitTicks(50);
		onPlayer(server, p -> {
			Cultivator c = ServerLogic.get(p);
			check(c.treasures.contains("thunder"), "the Thunder-Calling Banner is earned at Core Disciple");
			boolean held = false;
			for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(com.myriadthunder.V6Wares.TREASURE.get("thunder"))) held = true;
			check(held, "the treasure item is handed over");
			com.myriadthunder.core.Methods.grow(c, "sig_thunder", 1e9, ServerLogic.env(p));
			check(c.abil.known.contains("sig_thunder"), "Heaven's Judgement Bolt at layer 6");
			ServerLogic.sendView(p, true);
		});
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.SECT));
		ctx.waitTicks(25);
		ctx.takeScreenshot("08e-v6-sect-signature-treasure");
		ctx.setScreen(() -> null);
		ctx.waitTicks(5);
		// 2.4.5: rival disciples of the Profound Frost Palace come for an Azure Thunder disciple, run when beaten, pay when felled
		final net.minecraft.world.level.GameType[] mode = new net.minecraft.world.level.GameType[1];
		onPlayer(server, p -> {
			mode[0] = p.gameMode.getGameModeForPlayer();
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			p.setYRot(0); p.setXRot(5);
			net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(6));
			int came = com.myriadthunder.world.Rivals.spawn(p.level(), p, "frost", "thunder", 2, Rules.derive(ServerLogic.get(p)).tau, at.x, at.z, true);
			check(came == 2, "two Frost Palace raiders came (" + came + ")");
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("08f-v6-rival-disciples");
		onPlayer(server, p -> {
			var rs = p.level().getEntitiesOfClass(com.myriadthunder.creature.Npc.class, p.getBoundingBox().inflate(24), n -> "frost".equals(n.rival));
			check(rs.size() == 2, "two raiders stand");
			check(rs.stream().anyMatch(n -> n.getTarget() == p), "they set on a disciple of their rival");
			check(rs.stream().allMatch(n -> n.entityTags().contains(com.myriadthunder.world.Director.WAR_TAG)), "sect-war raiders carry the war tag");
			p.setHealth(p.getMaxHealth());
			com.myriadthunder.creature.Npc beaten = rs.get(0), felled = rs.get(1);
			beaten.setHealth(beaten.getMaxHealth() * 0.2f);
			Cultivator c = ServerLogic.get(p);
			double before = c.meritEarned;
			felled.hurtServer(p.level(), p.damageSources().playerAttack(p), 1e6f);
			check(!felled.isAlive(), "a raider falls");
			check(c.meritEarned > before, "felling a raider pays contribution (" + Math.round(c.meritEarned - before) + ")");
		});
		ctx.waitTicks(5);
		onPlayer(server, p -> {
			var rs = p.level().getEntitiesOfClass(com.myriadthunder.creature.Npc.class, p.getBoundingBox().inflate(32), n -> "frost".equals(n.rival) && n.isAlive());
			check(rs.size() <= 1 && rs.stream().allMatch(n -> n.fleeing && n.getTarget() == null), "the beaten raider breaks and runs");
			rs.forEach(net.minecraft.world.entity.Entity::discard);
			// a raider of a war that is not the player's leaves them alone, and goes for the undead instead
			net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
			com.myriadthunder.world.Rivals.spawn(p.level(), p, "poison", "furnace", 1, 1, at.x, at.z, false);
			net.minecraft.world.entity.monster.zombie.Zombie z = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			z.snapTo(at.x + 3, p.getY(), at.z, 0, 0);
			z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
			p.level().addFreshEntity(z);
		});
		ctx.waitTicks(40);
		onPlayer(server, p -> {
			var rs = p.level().getEntitiesOfClass(com.myriadthunder.creature.Npc.class, p.getBoundingBox().inflate(24), n -> "poison".equals(n.rival));
			check(rs.size() == 1, "one Poison Valley disciple");
			check(rs.get(0).getTarget() != p, "a war between others is not the player's");
			check(rs.get(0).getTarget() instanceof net.minecraft.world.entity.monster.zombie.Zombie, "sect disciples go for the undead");
			rs.forEach(net.minecraft.world.entity.Entity::discard);
			p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, p.getBoundingBox().inflate(32)).forEach(net.minecraft.world.entity.Entity::discard);
			p.setGameMode(mode[0]);
			p.setHealth(p.getMaxHealth());
			Cultivator c = ServerLogic.get(p);
			c.stormKills = 7; c.stormCharges = 2;
			// 2.4.6: a brewed Blood Essence comes out as the one Blood Essence Pill, and lasts a minute
			check(com.myriadthunder.ModContent.pill(Data.RECIPES.get("blood_2"), 2).is(com.myriadthunder.V6Wares.BLOOD_ESSENCE_PILL), "a brewed Blood Essence is the Blood Essence Pill");
			check(Rules.bloodEssence(c) == null && c.status.get("blood_essence") == 60, "Blood Essence lasts 60 seconds");
			c.status.remove("blood_essence");
			ServerLogic.sendView(p, true);
		});
		ctx.runOnClient(mc -> com.myriadthunder.client.UiProbe.openFold("sect.more"));
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.SECT));
		ctx.waitTicks(25);
		ctx.takeScreenshot("08g-v6-sect-mechanics");
		ctx.setScreen(() -> null);
		ctx.waitTicks(5);
		onPlayer(server, p -> { ServerLogic.get(p).rank = Data.RANK_INNER; });
		// the altar at the Peak: honest odds, then the master above
		BlockPos altar = fromPlayer(server, p -> {
			Cultivator c = ServerLogic.get(p);
			c.r = 2; c.j = Data.REALMS[2].n() - 1; c.killsSinceWin = 99; c.willAura = 0; c.jumps = 0;
			BlockPos at = p.blockPosition().offset(4, 0, 0);
			p.level().setBlockAndUpdate(at, ModContent.MASTER_ALTAR.defaultBlockState());
			check(com.myriadthunder.core.Jump.whyNot(c, Rules.derive(c)) == null, "at the Peak");
			Gates.altar(p, at);
			return at;
		});
		ctx.waitTicks(20);
		check(ctx.computeOnClient(mc -> mc.gui.screen() instanceof com.myriadthunder.client.TalkScreen), "the altar shows its choices");
		ctx.takeScreenshot("08c-v6-altar-odds");
		onPlayer(server, p -> {
			int tier = com.myriadthunder.core.Jump.tier(ServerLogic.get(p), Rules.derive(ServerLogic.get(p)));
			com.myriadthunder.world.SectLife.answer(p, tier > 1 ? 2 : 1);
			check(Gates.gateName(p) != null, "the master above answered");
		});
		ctx.waitTicks(30);
		ctx.takeScreenshot("08d-v6-master-above");
		onPlayer(server, p -> {
			for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16))) if (ServerLogic.isMaster(e)) e.hurtServer(p.level(), p.damageSources().playerAttack(p), 100000f);
		});
		ctx.waitTicks(20);
		check(fromPlayer(server, p -> ServerLogic.get(p).willAura == 1 && ServerLogic.get(p).jumps == 1), "a win above: one level of Will-Aura");
		// a sect talisman
		onPlayer(server, p -> {
			p.level().setBlockAndUpdate(altar, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.myriadthunder.V6Wares.talisman(3, "thunder"));
			com.myriadthunder.V6Logic.useItem(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND);
			check(Rules.burst(ServerLogic.get(p)) > 1.5, "the talisman's burst");
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
		});
		ctx.setScreen(() -> null);
		ctx.waitTicks(5);
	}

	void wave2(ClientGameTestContext ctx, TestServerContext server) {
		onPlayer(server, p -> {
			Cultivator c = ServerLogic.get(p);
			c.phys = "ironbone"; c.physDormant = false; c.physPurity = 4.5; c.physFree = 1;
			c.mxp = 1e12;
			check(c.martialRealm() >= 1, "a martial realm to open the Feet");
			for (int i = 0; i < com.myriadthunder.core.Points.PER; i++) ServerLogic.pointOpen(p, 0, i);
			check(com.myriadthunder.core.Points.full(c, 0), "nine points of the Feet opened through the packet handler");
			ServerLogic.pointOpen(p, 1, 3);
			check(c.points[1] == 0, "a stale point index is ignored");
			check(c.strikeRegion == 0, "the first full region is aimed");
			check(Rules.derive(c).rules.contains("strike_feet"), "the Feet strike is open");
			// the body pills
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.myriadthunder.V6Wares.BODY_TEMPERING_PILL));
			int before = com.myriadthunder.core.Physiques.purity(c);
			com.myriadthunder.V6Logic.useItem(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND);
			check(com.myriadthunder.core.Physiques.purity(c) > before, "a Body Tempering Pill raised purity");
			c.physDormant = true;
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.myriadthunder.V6Wares.BLOODLINE_AWAKENING_PILL));
			com.myriadthunder.V6Logic.useItem(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND);
			check(!c.physDormant, "a Bloodline Awakening Pill woke the body");
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
			// a foe for the point strike
			c.abil.reserve = 1;
			p.setYRot(0); p.setXRot(10);
			net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.5));
			net.minecraft.world.entity.Mob m = net.minecraft.world.entity.EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			m.snapTo(at.x, p.getY(), at.z, 180, 0);
			m.setNoAi(true);
			m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
			m.setHealth(1000);
			p.level().addFreshEntity(m);
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.position().add(0, 1, 0));
			ServerLogic.applyStats(p, c);
			ServerLogic.sendView(p, true);
		});
		ctx.waitTicks(10);
		ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_J);
		ctx.waitTicks(5);
		check(fromPlayer(server, p -> {
			for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) if (e instanceof net.minecraft.world.entity.monster.zombie.Husk h) return h.getHealth() < 1000;
			return false;
		}), "the J key landed a point strike");
		check(fromPlayer(server, p -> ServerLogic.get(p).abil.reserve < 1), "the point strike spent reserve");
		ctx.waitTicks(5);
		ctx.takeScreenshot("06c-v6-point-strike");
		// the pressure dummy takes a strike (after the cooldown)
		onPlayer(server, p -> {
			for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) if (!(e instanceof ServerPlayer)) e.discard();
			BlockPos d = p.blockPosition().relative(p.getDirection(), 2);
			p.level().setBlockAndUpdate(d, com.myriadthunder.V6Wares.PRESSURE_DUMMY.defaultBlockState());
			p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, net.minecraft.world.phys.Vec3.atCenterOf(d));
		});
		ctx.waitTicks(130);
		onPlayer(server, p -> com.myriadthunder.V6Logic.strike(p, -1, 0));
		ctx.waitTicks(5);
		ctx.takeScreenshot("06d-v6-dummy");
		onPlayer(server, p -> p.level().setBlockAndUpdate(p.blockPosition().relative(p.getDirection(), 2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()));
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.BODY));
		ctx.waitTicks(25);
		ctx.takeScreenshot("06e-v6-body");
		ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.MARTIAL));
		ctx.waitTicks(25);
		ctx.getInput().scroll(-2);
		ctx.waitTicks(5);
		ctx.takeScreenshot("06f-v6-points");
		ctx.setScreen(() -> null);
		ctx.waitTicks(5);
	}

	void gates(ClientGameTestContext ctx) {
		try (TestSingleplayerContext world = ctx.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			ctx.waitTicks(40);
			// a new cultivator: the creation screen opens by itself
			ctx.waitForScreen(CultivationScreen.class);
			check(fromPlayer(server, p -> com.myriadthunder.core.Physiques.get(ServerLogic.get(p).phys) != null), "a body was rolled beside the root");
			// a known body, so the first path (Dual) is open whatever was rolled
			onPlayer(server, p -> { Cultivator c = ServerLogic.get(p); c.phys = "ordinary"; c.physDormant = false; ServerLogic.sendView(p, true); });
			ctx.waitTicks(10);
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(10);
			ctx.takeScreenshot("01-creation");
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			check(fromPlayer(server, p -> ServerLogic.get(p).created), "the cultivator began");
			ctx.setScreen(() -> null);
			server.runCommand("time set noon");
			ctx.waitTicks(60);
			ctx.takeScreenshot("02-hud");

			// circulation key
			ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_G);
			ctx.waitTicks(10);
			check(fromPlayer(server, p -> ServerLogic.get(p).circ < Data.CIRC_MAX), "a circulation charge was spent");

			// Qi Refining to Qi Building with a chance roll, then a full tribulation at Foundation
			onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				c.r = 2; c.j = Data.REALMS[2].n() - 1; c.temper = 1; c.qi = Rules.need(c) * 1.3; c.freePts = 20;
				ServerLogic.give(p, ModContent.pill(Data.RECIPES.get("bt_2"), 3));
				ServerLogic.give(p, ModContent.pill(Data.RECIPES.get("qi_2"), 1));
				ServerLogic.give(p, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 2, 12));
				check(Gates.breakthrough(p) == null, "the tribulation began");
			});
			ctx.waitTicks(70);
			ctx.takeScreenshot("03-tribulation");
			ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
			int done = server.waitFor(s -> Gates.gateName(player(s)) == null, 1200);
			check(done >= 0, "the tribulation ended");
			int r = fromPlayer(server, p -> ServerLogic.get(p).r);
			ctx.waitTicks(20);
			ctx.takeScreenshot("04-after-tribulation-r" + r);

			// a region master at the altar
			onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				c.killsSinceWin = 99;
				BlockPos at = p.blockPosition().offset(4, 0, 0);
				p.level().setBlockAndUpdate(at, ModContent.MASTER_ALTAR.defaultBlockState());
				Gates.challengeMaster(p, at, false);
				check(Gates.gateName(p) != null, "a master answered");
			});
			ctx.waitTicks(40);
			ctx.takeScreenshot("05-master");
			onPlayer(server, p -> {
				for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16))) if (ServerLogic.isMaster(e)) e.hurtServer(p.level(), p.damageSources().playerAttack(p), 100000f);
			});
			ctx.waitTicks(20);
			check(fromPlayer(server, p -> Gates.gateName(p) == null && java.util.Arrays.stream(ServerLogic.get(p).masterWins).sum() == 1), "the master was defeated and counted");
			check(fromPlayer(server, p -> ServerLogic.bagCounts(p).keySet().stream().anyMatch(k -> k.startsWith("MASTER_CORE"))), "the master core was given");

			// a Heart-Demon Duel on the martial ladder (the Dual path trains both)
			onPlayer(server, p -> {
				Cultivator c = ServerLogic.get(p);
				c.ms = 11; c.mxp = 0; c.duelPending = 4;
				check(Gates.startDuel(p) == null, "the heart demon appeared");
			});
			ctx.waitTicks(40);
			ctx.takeScreenshot("06-heart-demon");
			onPlayer(server, p -> {
				for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16))) if (ServerLogic.isMaster(e)) e.hurtServer(p.level(), p.damageSources().playerAttack(p), 100000f);
			});
			ctx.waitTicks(20);
			check(fromPlayer(server, p -> ServerLogic.get(p).ms == 12 && ServerLogic.get(p).duelPending == 0), "winning the duel entered the realm");

			// v6: abilities from the keys, statuses on a foe, a scroll, the Methods tab
			v6(ctx, server);
			// v6 wave 2: physiques, pressure points, point strikes, the dummy and the body pills
			wave2(ctx, server);
			// v6 wave 3: sitting on a mat, dining halls, a personal master, the altar's challenge above, talismans
			wave3(ctx, server);

			// every tab of the screen
			for (CultivationScreen.Tab t : CultivationScreen.Tab.values()) {
				ctx.setScreen(() -> new CultivationScreen(t));
				ctx.waitTicks(25);
				ctx.takeScreenshot("07-tab-" + t.name().toLowerCase());
			}
			ctx.setScreen(() -> null);
			ctx.waitTicks(5);
			check(fromPlayer(server, p -> ServerLogic.get(p).playSec > 5), "time was counted");

			// every region master in its own body, by day and one by night, with the HUD hidden (F1)
			server.runCommand("time set noon");
			ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			BlockPos base = fromPlayer(server, p -> p.blockPosition());
			int i = 0;
			for (Creatures.Kind k : Creatures.Kind.values()) {
				int x = base.getX() + 40 * (i++ % 5) - 80, z = base.getZ() + 30 * (i / 5) + 20, y = base.getY();
				double dist = k.height > 3.0f || k.width > 2.2f ? 11 : 9;
				server.runCommand("tp @p " + (x + 0.5) + " " + y + " " + (z + 0.5) + " 0 -6");
				server.runCommand("summon " + k.entityId() + " " + (x + 0.5) + " " + y + " " + (z + 0.5 + dist) + " {NoAI:1b,Rotation:[145f,0f],PersistenceRequired:1b}");
				ctx.waitTicks(45);
				check(fromPlayer(server, p -> !p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(20), e -> e.getType() == Creatures.type(k)).isEmpty()), k.id + " was summoned");
				ctx.takeScreenshot("08-" + k.id);
				if (k == Creatures.Kind.FOUR_AXIS_TITAN) {
					server.runCommand("time set midnight");
					ctx.waitTicks(30);
					ctx.takeScreenshot("09-" + k.id + "-night");
					server.runCommand("time set noon");
				}
				server.runCommand("kill @e[type=" + k.entityId() + "]");
			}

			// the heart demon wearing the tester's own face
			BlockPos at = base.offset(0, 0, -40);
			server.runCommand("tp @p " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5) + " 0 4");
			server.runCommand("summon myriadthunder:heart_demon " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 4.5) + " {NoAI:1b,Rotation:[150f,0f],PersistenceRequired:1b}");
			ctx.waitTicks(5);
			onPlayer(server, p -> {
				for (com.myriadthunder.creature.HeartDemon hd : p.level().getEntitiesOfClass(com.myriadthunder.creature.HeartDemon.class, p.getBoundingBox().inflate(10), e -> true)) hd.setOwner(p);
			});
			ctx.waitTicks(40);
			check(fromPlayer(server, p -> p.level().getEntitiesOfClass(com.myriadthunder.creature.HeartDemon.class, p.getBoundingBox().inflate(10), e -> p.getUUID().equals(e.ownerId())).size() == 1), "the heart demon mirrors the tester");
			ctx.takeScreenshot("08-heart_demon");
			server.runCommand("kill @e[type=myriadthunder:heart_demon]");
			ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
		}
	}
}
