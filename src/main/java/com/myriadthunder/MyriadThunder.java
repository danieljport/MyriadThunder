package com.myriadthunder;

import com.myriadthunder.core.Tune;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Myriad Thunder: the cultivation game, played in Minecraft. */
public final class MyriadThunder implements ModInitializer {
	public static final String MOD_ID = "myriadthunder";
	public static final Logger LOGGER = LoggerFactory.getLogger("Myriad Thunder");

	public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

	@Override
	public void onInitialize() {
		com.myriadthunder.core.Data.init();
		Tune t = Tune.get();
		LOGGER.info("Myriad Thunder: pacing table {}", t.calibrated == null ? "defaults" : "calibrated " + t.calibrated);
		ModContent.init();
		MaterialsWorld.init();
		com.myriadthunder.world.SectLandFunction.init();   // 2.4.46: the sect lands in new worlds (before the noise settings are read)
		com.myriadthunder.world.Landforms.init(); com.myriadthunder.world.Formations.init(); // 2.4.23: volcanoes, landslides and waterfalls in new worlds
		com.myriadthunder.creature.Creatures.init();
		Net.register();
		FxNet.register();   // 2.5.1.11: the effects message
		AuraSync.register();   // 2.5.1.13: the cultivation aura, synced to everyone near
		// make sure the attachment class is loaded before any world reads it
		LOGGER.debug("Cultivator data: {}", ServerLogic.CULTIVATOR.identifier());

		ServerPlayNetworking.registerGlobalReceiver(Net.Action.TYPE, (payload, ctx) -> ServerLogic.action(ctx.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(Net.V6Cast.TYPE, (payload, ctx) -> V6Logic.cast(ctx.player(), payload.slot(), payload.target()));
		ServerPlayNetworking.registerGlobalReceiver(Net.PointStrike.TYPE, (payload, ctx) -> V6Logic.strike(ctx.player(), payload.target(), payload.region()));
		ServerPlayNetworking.registerGlobalReceiver(Net.PointOpen.TYPE, (payload, ctx) -> ServerLogic.pointOpen(ctx.player(), payload.region(), payload.point()));
		ServerPlayNetworking.registerGlobalReceiver(Net.PhysiqueRoll.TYPE, (payload, ctx) -> ServerLogic.physiqueRoll(ctx.player()));
		ServerPlayNetworking.registerGlobalReceiver(Net.PathCommit.TYPE, (payload, ctx) -> ServerLogic.pathCommit(ctx.player(), payload.path()));
		ServerTickEvents.END_SERVER_TICK.register(ServerLogic::tick);
		ServerTickEvents.END_SERVER_TICK.register(V6Logic::tick);
		ServerTickEvents.END_SERVER_TICK.register(Traits::tick);   // 2.4.27: elemental and path traits, breath by realm
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register(V6Logic::useItem);
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(com.myriadthunder.world.Access::useDoor); // 2.4.55: shut doors, the one rule
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(com.myriadthunder.world.SectBuild::useBlock); // 2.4.11: who may build in a sect
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(SectUse::useBlock);
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register(com.myriadthunder.world.SectResources::useEntity); // 2.4.15: feeding the sect's beasts
		com.myriadthunder.world.Sites.init();
		com.myriadthunder.world.Director.ROAM.add("wind"); // Roam: the Wandering Wind meets twice as many encounters
		com.myriadthunder.world.Rivals.init(); // rival patrols and sect-war raiders (2.4.5)
		com.myriadthunder.world.SectEventRun.init(); // 2.4.57: sect events
		com.myriadthunder.world.Encounters.init(); // opening an encounter: the resolver and the click (2.4.32)
		com.myriadthunder.world.Journal.init(); // the Wanderer's Journal (2.4.18)
		Motion.init(); // 2.5.1.14: attack movement and pill effects, the message to clients
		SpiritGear.init(); // the equipment page: worn gear drops on death (2.4.29)
		SpiritStorage.init(); // spiritual storage kept with the player (2.4.32)
		com.myriadthunder.world.Streak.init();
		com.myriadthunder.world.Forge.init();      // the forge: a session ends with a piece on death, leaving or stopping (2.4.30)
		com.myriadthunder.world.Formations.initII(); // Formations II: sacrifice by slaying within a sacrifice array (2.4.30) // Light Streak: from Nascent Soul, cross the land as light (2.4.29)
		com.myriadthunder.world.SectLoot.init(); // sect chests stocked on first opening (2.4.20)
		com.myriadthunder.world.Missions.init(); // the mission board's merchants, beasts and the beast garden (2.4.17)
		com.myriadthunder.world.Residence.init(); // residence tokens and bed claims (2.4.10)
		com.myriadthunder.world.ScripturePavilion.init(); // jade slips (2.4.13)
		Cultivation.init(); // herbs eaten from the hand (2.4.12)
		ServerTickEvents.END_SERVER_TICK.register(server -> { com.myriadthunder.world.Sites.tick(server); com.myriadthunder.world.People.tick(server); com.myriadthunder.world.Rivals.tick(server); com.myriadthunder.world.Residence.tick(server); com.myriadthunder.world.SectLessons.tick(server); com.myriadthunder.world.SectDays.tick(server); com.myriadthunder.world.ScripturePavilion.tick(server); com.myriadthunder.world.SectRelations.tick(server); com.myriadthunder.world.GrandTournament.tick(server); com.myriadthunder.world.SectResources.tick(server); com.myriadthunder.world.Missions.tick(server); com.myriadthunder.world.SectEventRun.tick(server); com.myriadthunder.world.Journal.tick(server); com.myriadthunder.world.SectDock.tick(server); com.myriadthunder.world.Formations.tick(server); com.myriadthunder.world.Roads.tick(server); com.myriadthunder.block.LargeDoorBlock.tick(server); com.myriadthunder.world.Fertile.tick(server); });
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> !(player instanceof ServerPlayer p) || com.myriadthunder.world.SectLife.mayBreak(p, pos));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerLogic.onJoin(handler.player));
		// Fable audit S5: on the server thread before the player is saved (PlayerList.remove), not on DISCONNECT, which Fabric fires
		// on the network thread while the tick may be iterating the maps onLeave changes
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.LEAVE.register(ServerLogic::onLeave);

		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((level, killer, killed, source) -> {
			if (killer instanceof ServerPlayer p && !ServerLogic.isMaster(killed)) ServerLogic.onKill(p, killed);
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> { if (ServerLogic.isMaster(entity)) Gates.mobDied(entity); });
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(CombatHooks::allowDamage);
		ServerLivingEntityEvents.ALLOW_DEATH.register(CombatHooks::allowDeath);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (player instanceof ServerPlayer p && level instanceof ServerLevel sl) ServerLogic.onBlockBroken(p, sl, pos, state);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, ctx, selection) -> Commands.register(dispatcher));
		ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> com.myriadthunder.world.WorldData.save(server, false));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> { DamagePipeline.statusReset(); com.myriadthunder.world.FlyingSwords.clear(); com.myriadthunder.world.Sites.clear(); com.myriadthunder.world.People.clear(); com.myriadthunder.world.Rivals.clear(); com.myriadthunder.world.Encounters.clear(); com.myriadthunder.world.Residence.clear(); com.myriadthunder.world.SectLessons.clear(); com.myriadthunder.world.SectRoutine.clear(); com.myriadthunder.world.SectDays.clear(); com.myriadthunder.world.ScripturePavilion.clear(); com.myriadthunder.world.SectRelations.clear(); com.myriadthunder.world.GrandTournament.clear(); com.myriadthunder.world.SectResources.clear(); com.myriadthunder.world.Missions.clear(); com.myriadthunder.world.Walk.clear(); com.myriadthunder.world.QiField.clearVeinless(); com.myriadthunder.world.SectNetwork.clear(); com.myriadthunder.world.Formations.clear(); com.myriadthunder.world.Roads.clear(); com.myriadthunder.Traits.clear(); com.myriadthunder.block.LargeDoorBlock.clear(); com.myriadthunder.world.Access.clear(); com.myriadthunder.world.SectEventRun.clear(); com.myriadthunder.world.SectBuild.clear(); com.myriadthunder.V6Logic.clear(); com.myriadthunder.world.WorldData.unload(server); });
	}
}
