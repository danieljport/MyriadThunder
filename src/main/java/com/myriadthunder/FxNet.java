package com.myriadthunder;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * 2.5.1.11 (F5): the one small message that tells clients to draw an effect. The server says what happened (which effect,
 * who, at whom, where, at what realm and mastery); each client decides how to draw it, by its own effects setting, and
 * never sends anything back. The rules never wait for an effect.
 *
 * <p>Ids: {@code ability:<id>} a cast, {@code combo:<id>} a combo, {@code status:<id>} a status taking hold,
 * {@code point:<region>} a point strike; other drops add their own prefixes (for example {@code pill:} and
 * {@code attack:}) and register a client factory for them in {@code client.effects.FxApi}.
 */
public final class FxNet {
	private FxNet() {}

	/** Server to client: draw effect id from src (entity id or -1) at dst (entity id or -1) or the point x, y, z. */
	public record Fx(String id, int src, int dst, float x, float y, float z, float tau, float f, int arg) implements CustomPacketPayload {
		public static final Type<Fx> TYPE = new Type<>(MyriadThunder.id("mt_fx"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = new StreamCodec<>() {
			@Override public Fx decode(RegistryFriendlyByteBuf b) {
				return new Fx(ByteBufCodecs.stringUtf8(96).decode(b), b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt());
			}
			@Override public void encode(RegistryFriendlyByteBuf b, Fx m) {
				ByteBufCodecs.stringUtf8(96).encode(b, m.id); b.writeVarInt(m.src); b.writeVarInt(m.dst);
				b.writeFloat(m.x); b.writeFloat(m.y); b.writeFloat(m.z); b.writeFloat(m.tau); b.writeFloat(m.f); b.writeVarInt(m.arg);
			}
		};
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void register() { PayloadTypeRegistry.clientboundPlay().register(Fx.TYPE, Fx.CODEC); }

	/** Players further than this from both ends never hear of the effect (blocks; the biggest ultimate is 109 across). */
	public static final double REACH = 160;

	/**
	 * Tell every player near src or at that an effect plays. src and dst may be null; at is the effect's point (the target's
	 * place, an area's centre). tau is the caster's realm, f the mastery fraction (0 to 1), arg a free number for the effect.
	 */
	public static void send(ServerLevel lv, String id, Entity src, Entity dst, Vec3 at, double tau, double f, int arg) {
		Vec3 p = at != null ? at : dst != null ? dst.position() : src != null ? src.position() : null;
		if (p == null || id == null || id.length() > 96) return;   // the codec takes 96 characters at most (Fable audit)
		Fx m = new Fx(id, src == null ? -1 : src.getId(), dst == null ? -1 : dst.getId(), (float) p.x, (float) p.y, (float) p.z, (float) tau, (float) f, arg);
		double r2 = REACH * REACH;
		for (ServerPlayer pl : lv.players()) {
			if (pl.distanceToSqr(p) > r2 && (src == null || pl.distanceToSqr(src) > r2)) continue;
			if (ServerPlayNetworking.canSend(pl, Fx.TYPE)) ServerPlayNetworking.send(pl, m);
		}
	}
}
