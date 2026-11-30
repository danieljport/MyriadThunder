package com.myriadthunder;

import com.myriadthunder.core.Data.PillKind;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

/**
 * 2.5.1.14 attack movement and 2.5.1.15 pill effects, the server's half: when a body casts, throws a talisman, sends a
 * flying sword, strikes a pressure point or swallows a pill, every client that can see it (and the body's own) is told
 * once, after the rules have run. The client poses the body and plays the effect from that one message; the server never
 * waits for it and nothing here changes a blow. Melee swings need no message: vanilla already sends each swing, and the
 * client poses it by the weapon in hand.
 */
public final class Motion {
	private Motion() {}

	/** Server to client: entity {@code id} starts the move {@code key} ("ability:palm", "talisman", "pill:qi:2", ...) at {@code power} 0 to 1. */
	public record Play(int id, String key, float power) implements CustomPacketPayload {
		public static final Type<Play> TYPE = new Type<>(MyriadThunder.id("mt_motion"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Play> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Play::id, ByteBufCodecs.stringUtf8(64), Play::key, ByteBufCodecs.FLOAT, Play::power, Play::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Play.TYPE, Play.CODEC);
	}

	/** Tell everyone who sees {@code e}, and {@code e} itself if a player, that it starts {@code key}. */
	public static void send(Entity e, String key, double power) {
		if (e == null || e.level().isClientSide() || key.length() > 64) return;
		Play msg = new Play(e.getId(), key, (float) Math.max(0, Math.min(1, power)));
		for (ServerPlayer sp : PlayerLookup.tracking(e)) if (sp != e && ServerPlayNetworking.canSend(sp, Play.TYPE)) ServerPlayNetworking.send(sp, msg);
		if (e instanceof ServerPlayer self && ServerPlayNetworking.canSend(self, Play.TYPE)) ServerPlayNetworking.send(self, msg);
	}

	/** An ability was cast at mastery 1 to 10. */
	public static void cast(Entity e, String abilityId, int mastery) { send(e, "ability:" + abilityId, mastery / 10.0); }

	/** A pill of {@code kind} and grade 1 to 4 was swallowed. */
	public static void pill(Entity e, PillKind kind, int grade) { pill(e, kind.name().toLowerCase(Locale.ROOT), grade); }

	/** A pill by id (also the pills that are not {@link PillItem}s: "blood_essence", "tempering", "bloodline"). */
	public static void pill(Entity e, String kind, int grade) { send(e, "pill:" + kind + ":" + Math.max(1, Math.min(4, grade)), grade / 4.0); }
}
