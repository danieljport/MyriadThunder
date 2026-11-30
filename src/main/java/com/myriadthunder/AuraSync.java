package com.myriadthunder;

import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.fx.AuraSpec;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.People;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 2.5.1.13: the cultivation aura's state, synced to everyone near. Once a second the server writes each player's and each
 * nearby sect member's aura (core/fx/AuraSpec) into a synced attachment, which changes only when the state, the realm or
 * the Laws change. The client draws it (client/effects/AuraFx). Pictures only: nothing here changes a rule.
 *
 * A player releases their aura with the release key (a toggle the client sends; it shows the full aura to all and adds no
 * pressure of its own: realm pressure works as before †).
 */
public final class AuraSync {
	private AuraSync() {}

	public static final AttachmentType<String> AURA_V = AttachmentRegistry.create(MyriadThunder.id("aura_v"), b -> b
		.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));

	/** Client to server: release the aura, or draw it back in. */
	public record Release(boolean on) implements CustomPacketPayload {
		public static final Type<Release> TYPE = new Type<>(MyriadThunder.id("mt_aura_release"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Release> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Release::on, Release::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	static final Set<UUID> RELEASED = new HashSet<>();
	static final Map<UUID, double[]> STILL = new HashMap<>();   // x, z, ticks still
	static final Map<UUID, Integer> REALM = new HashMap<>();    // realm * 100 + martial realm, for the breakthrough picture

	/** Sect members within this many blocks of a player carry their aura (a body further off is drawn without it). */
	public static final double NPC_REACH = 48;
	/** Seconds after a blow given or taken that one counts as fighting. */
	static final int FIGHT_TICKS = 100;

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Release.TYPE, Release.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Release.TYPE, (m, ctx) -> {
			ServerPlayer p = ctx.player();
			if (m.on()) RELEASED.add(p.getUUID()); else RELEASED.remove(p.getUUID());
			update(p);
		});
		ServerTickEvents.END_SERVER_TICK.register(AuraSync::tick);
		// a single player world closed and another opened in the same game starts clean (Fable audit 4)
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> { RELEASED.clear(); STILL.clear(); REALM.clear(); });
	}

	public static boolean released(ServerPlayer p) { return RELEASED.contains(p.getUUID()); }

	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			// stillness is counted every tick; the aura is written once a second, staggered by player
			double[] st = STILL.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getZ(), 0});
			if (Math.abs(p.getX() - st[0]) + Math.abs(p.getZ() - st[1]) > 0.05) { st[0] = p.getX(); st[1] = p.getZ(); st[2] = 0; } else st[2]++;
			if ((s.getTickCount() + p.getId()) % 20 != 0) continue;
			update(p);
			npcs(p);
		}
		if (s.getTickCount() % 1200 == 0) {   // forget players who left
			Set<UUID> on = new HashSet<>();
			for (ServerPlayer p : s.getPlayerList().getPlayers()) on.add(p.getUUID());
			STILL.keySet().retainAll(on); RELEASED.retainAll(on); REALM.keySet().retainAll(on);
		}
	}

	static boolean fighting(LivingEntity e) {
		int t = e.tickCount;
		return e.getLastHurtByMob() != null && t - e.getLastHurtByMobTimestamp() < FIGHT_TICKS
			|| e.getLastHurtMob() != null && t - e.getLastHurtMobTimestamp() < FIGHT_TICKS;
	}

	/** Sitting on a mat or a seat to cultivate; a horse or a boat is not (Fable audit 6). */
	static boolean seated(LivingEntity e) {
		return e.getVehicle() != null && e.getVehicle().getType() == com.myriadthunder.creature.Creatures.SEAT;
	}

	public static void update(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created || p.isSpectator()) { if (p.getAttached(AURA_V) != null) p.removeAttached(AURA_V); return; }
		double[] st = STILL.get(p.getUUID());
		int state = RELEASED.contains(p.getUUID()) ? AuraSpec.RELEASED : fighting(p) ? AuraSpec.FIGHTING
			: (st != null && st[2] >= 40 || seated(p)) ? AuraSpec.CULTIVATING : AuraSpec.IDLE;
		Rules.D d = Rules.derive(c);
		AuraSpec a = AuraSpec.of(c, d, state);
		set(p, a.encode());
		// a breakthrough: the old form gathers and the new grows out of it (graphics design, "Breakthrough")
		int realm = c.r * 100 + c.ms / 3;
		Integer was = REALM.put(p.getUUID(), realm);
		if (was != null && realm > was) FxNet.send(p.level(), "breakthrough:" + (c.r > was / 100 ? "cult" : "martial"), p, null, null, d.tau, 1, c.r > was / 100 ? c.r : c.ms / 3);
	}

	static void npcs(ServerPlayer p) {
		ServerLevel lv = p.level();
		for (Npc n : lv.getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(NPC_REACH))) {
			if (!n.cultivator() || n.tau <= 0 && People.memberOf(n) == null) continue;
			Roster.Member m = People.memberOf(n);
			int r, j, ms;
			double tau;
			if (m != null) { r = m.r; j = m.j; ms = m.ms; tau = n.tau > 0 ? n.tau : r; }
			else {   // a rival or a passer-by has only a size: a cultivator at the step below it
				r = (int) Math.min(11, Math.floor(n.tau)); j = r >= 11 ? 0 : (int) Math.floor((n.tau - r) * Data.REALMS[r].n()); ms = 0;
				tau = r >= 11 ? 11 : r + (double) j / Data.REALMS[r].n();
			}
			int state = n.getTarget() != null || fighting(n) ? AuraSpec.FIGHTING : seated(n) ? AuraSpec.CULTIVATING : AuraSpec.IDLE;
			set(n, AuraSpec.ofMember(r, j, ms, tau, elementOf(n), state).encode());
		}
	}

	/** A sect member's aura takes the sect's element; family and town people the vein's of their site, or none. */
	static String elementOf(Npc n) {
		String sect = n.rival != null ? n.rival : null;
		WorldData.Site s = People.siteOf(n);
		if (sect == null && s != null) sect = s.sect;
		Data.Sect ds = sect == null ? null : Data.sect(sect);
		if (ds != null && ds.el() != null) return ds.el().name().toLowerCase(Locale.ROOT);
		if (s != null && s.phase != null && !s.phase.isEmpty()) return s.phase.toLowerCase(Locale.ROOT);
		return null;
	}

	static void set(LivingEntity e, String v) {
		if (!v.equals(e.getAttached(AURA_V))) e.setAttached(AURA_V, v);
	}

	/** For tests: release or settle a player's aura as the key would. */
	public static void release(ServerPlayer p, boolean on) {
		if (on) RELEASED.add(p.getUUID()); else RELEASED.remove(p.getUUID());
		update(p);
	}

	/** For tests: as if the player had just moved (standing still two seconds counts as cultivating, as meditation does). */
	public static void stir(ServerPlayer p) {
		STILL.remove(p.getUUID());
		update(p);
	}

	/** Where a player's aura is centred, for tests. */
	public static Vec3 centre(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.55, 0); }
}
