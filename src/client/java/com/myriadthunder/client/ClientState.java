package com.myriadthunder.client;

import com.google.gson.Gson;
import com.myriadthunder.Net;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.View;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import java.util.Random;

/** What the client knows: the last view from the server, and the timing of the minigames. */
public final class ClientState {
	private ClientState() {}

	static final Gson GSON = new Gson();
	static final Random RNG = new Random();

	public static View view;

	/* circulation: a light sweeps along a bar; press as it crosses the gold mark */
	static double mark = 0.5;
	static long sweepStart = System.currentTimeMillis();
	static String circFlash; static long circFlashAt;

	/* tribulation */
	static int tribN, tribI = -1;
	static double tribVit = 1;
	static long warnAt = -1; static double warnSec = 2.5; static boolean pressed;
	static long hitAt = -1; static int hitQuality = -1;
	static long endAt = -1; static boolean endOk;

	static void onView(String json) {
		View v;
		try { v = GSON.fromJson(json, View.class); } catch (Exception e) { return; }
		if (v == null) return;
		if (!v.full && view != null) {
			v.recipes = view.recipes; v.laws = view.laws; v.sects = view.sects; v.canons = view.canons; v.places = view.places;
		}
		View old = view;
		view = v;
		Chips.onView(old, v);
		if (v.full && Minecraft.getInstance().gui.screen() instanceof CultivationScreen s) s.refresh();
	}

	static void onTalk(String json) {
		Minecraft mc = Minecraft.getInstance();
		if (json == null || json.isEmpty()) { if (mc.gui.screen() instanceof TalkScreen || mc.gui.screen() instanceof BoardScreen) mc.gui.setScreen(null); return; }
		View.TalkV t;
		try { t = GSON.fromJson(json, View.TalkV.class); } catch (Exception e) { return; }
		if (t != null) mc.gui.setScreen("board".equals(t.style) ? new BoardScreen(t) : new TalkScreen(t));
	}

	static void onEvent(Net.Event e) {
		Minecraft mc = Minecraft.getInstance();
		switch (e.kind()) {
			case "v6_combo", "v6_cast" -> V6Client.onEvent(e);
			case "open" -> mc.gui.setScreen(new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			case "forge" -> mc.gui.setScreen(new ForgeScreen(Math.max(0, Math.min(3, e.a())), e.b() == 1));   // 2.4.30
			case "trib" -> { tribN = e.a(); tribI = -1; tribVit = 1; endAt = -1; warnAt = -1; hitAt = -1; }
			case "warn" -> { tribI = e.a(); warnAt = System.currentTimeMillis(); warnSec = e.b() / 20.0; pressed = false; }
			case "hit" -> { hitAt = System.currentTimeMillis(); hitQuality = e.b(); tribVit = e.c(); warnAt = -1; }
			case "end" -> { endAt = System.currentTimeMillis(); endOk = e.a() == 1; tribVit = e.c(); warnAt = -1; tribN = 0; }
			case "duel_ready" -> {
				if (mc.player != null) mc.player.sendOverlayMessage(Component.literal(e.a() >= 15 ? "The final duel waits: open K, Martial tab." : "Your heart demon waits: open K, Martial tab.").withStyle(ChatFormatting.DARK_PURPLE));
			}
			default -> {
				if (e.kind().startsWith("open_")) {
					CultivationScreen.Tab t = CultivationScreen.Tab.byId(e.kind().substring(5));
					mc.gui.setScreen(new CultivationScreen(t == null ? CultivationScreen.Tab.CULTIVATE : t));
				}
			}
		}
	}

	static boolean inTribulation() { return tribN > 0; }

	/** Where the circulation light is, 0 to 1 along the bar: there and back once per period. */
	static double sweep() {
		double t = ((System.currentTimeMillis() - sweepStart) / 1000.0) % Data.CIRC_PERIOD / (Data.CIRC_PERIOD / 2);
		return t <= 1 ? t : 2 - t;
	}

	static void circulate() {
		if (view == null || view.c == null || !view.c.created) return;
		double d = Math.abs(sweep() - mark);
		send("circulate", "", d);
		circFlash = d <= Data.ZONE_PERFECT ? "Perfect" : d <= Data.ZONE_GOOD ? "Good" : "Weak";
		circFlashAt = System.currentTimeMillis();
		mark = 0.15 + 0.7 * RNG.nextDouble();
	}

	static void guard() {
		if (warnAt < 0 || pressed) { send("guard", "", -1); return; }
		pressed = true;
		double elapsed = (System.currentTimeMillis() - warnAt) / 1000.0;
		send("guard", "", Math.abs(1 - elapsed / warnSec));
	}

	public static void send(String action, String arg, double value) {
		if (ClientPlayNetworking.canSend(Net.Action.TYPE)) ClientPlayNetworking.send(new Net.Action(action, arg == null ? "" : arg, value));
	}
}
