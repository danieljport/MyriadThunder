package com.myriadthunder;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The messages between the game and the server. */
public final class Net {
	private Net() {}

	/** Client to server: a button, a key or a choice. */
	public record Action(String action, String arg, double value) implements CustomPacketPayload {
		public static final Type<Action> TYPE = new Type<>(MyriadThunder.id("action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(256), Action::action, ByteBufCodecs.stringUtf8(256), Action::arg, ByteBufCodecs.DOUBLE, Action::value, Action::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server to client: the cultivator as the screens and HUD show it (JSON). */
	public record View(String json) implements CustomPacketPayload {
		public static final Type<View> TYPE = new Type<>(MyriadThunder.id("view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 20), View::json, View::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server to client: a moment that needs timing, such as a tribulation strike closing in. */
	public record Event(String kind, int a, int b, double c) implements CustomPacketPayload {
		public static final Type<Event> TYPE = new Type<>(MyriadThunder.id("event"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Event> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), Event::kind, ByteBufCodecs.VAR_INT, Event::a, ByteBufCodecs.VAR_INT, Event::b, ByteBufCodecs.DOUBLE, Event::c, Event::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server to client: a conversation to show (JSON), or nothing to close it. */
	public record Talk(String json) implements CustomPacketPayload {
		public static final Type<Talk> TYPE = new Type<>(MyriadThunder.id("talk"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Talk> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1 << 16), Talk::json, Talk::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client to server: an ability key was pressed. slot 0 to 5; target: the creature under the crosshair, or -1 (a hint the server checks). */
	public record V6Cast(int slot, int target) implements CustomPacketPayload {
		public static final Type<V6Cast> TYPE = new Type<>(MyriadThunder.id("mt_v6_cast"));
		public static final StreamCodec<RegistryFriendlyByteBuf, V6Cast> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, V6Cast::slot, ByteBufCodecs.VAR_INT, V6Cast::target, V6Cast::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Server to client: cooldowns, the looked-at creature's statuses and the reserve, for the HUD ("cds|target|statuses|reserve"). */
	public record V6State(String line) implements CustomPacketPayload {
		public static final Type<V6State> TYPE = new Type<>(MyriadThunder.id("mt_v6_state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, V6State> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(1024), V6State::line, V6State::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client to server: open the next pressure point of a region. point: the index the client saw next (a stale click is ignored). */
	public record PointOpen(int region, int point) implements CustomPacketPayload {
		public static final Type<PointOpen> TYPE = new Type<>(MyriadThunder.id("mt_v6_point_open"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PointOpen> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PointOpen::region, ByteBufCodecs.VAR_INT, PointOpen::point, PointOpen::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client to server: a point strike. target: the creature under the crosshair, or -1 (a hint); region: the region aimed at. */
	public record PointStrike(int target, int region) implements CustomPacketPayload {
		public static final Type<PointStrike> TYPE = new Type<>(MyriadThunder.id("mt_v6_point_strike"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PointStrike> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PointStrike::target, ByteBufCodecs.VAR_INT, PointStrike::region, PointStrike::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client to server: spend the free roll of the body a v5 cultivator carries. */
	public record PhysiqueRoll() implements CustomPacketPayload {
		public static final PhysiqueRoll INSTANCE = new PhysiqueRoll();
		public static final Type<PhysiqueRoll> TYPE = new Type<>(MyriadThunder.id("mt_v6_physique_roll"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PhysiqueRoll> CODEC = StreamCodec.unit(INSTANCE);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	/** Client to server: a Dual cultivator commits to one path for this life. */
	public record PathCommit(String path) implements CustomPacketPayload {
		public static final Type<PathCommit> TYPE = new Type<>(MyriadThunder.id("mt_v6_path_commit"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PathCommit> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(32), PathCommit::path, PathCommit::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(PointOpen.TYPE, PointOpen.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PointStrike.TYPE, PointStrike.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PhysiqueRoll.TYPE, PhysiqueRoll.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PathCommit.TYPE, PathCommit.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(V6Cast.TYPE, V6Cast.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(V6State.TYPE, V6State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Talk.TYPE, Talk.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		PayloadTypeRegistry.clientboundPlay().registerLarge(View.TYPE, View.CODEC, 1 << 21);
		PayloadTypeRegistry.clientboundPlay().register(Event.TYPE, Event.CODEC);
	}
}
