package com.myriadthunder.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.Net;
import com.myriadthunder.core.Abilities;
import com.myriadthunder.core.Abilities.Ability;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.View;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v6 on the client: the six ability keys, the ability bar with cooldown sweeps and the qi reserve, the Taiji gauge,
 * the statuses on the creature under the crosshair, and the flash of a phase combo. The client only ever says
 * "slot n was pressed"; everything else comes from the server.
 */
public final class V6Client {
	private V6Client() {}

	static final KeyMapping[] KEYS = new KeyMapping[Abilities.MAX_SLOTS];
	static final int[] DEFAULTS = {InputConstants.KEY_Z, InputConstants.KEY_R, InputConstants.KEY_H, InputConstants.KEY_Y, InputConstants.KEY_N, InputConstants.KEY_U};
	/** The point strike key: J by default (free in vanilla 26.3). */
	static KeyMapping STRIKE;
	static int strikeLeft, strikeTotal;

	/* the last state line from the server */
	static final int[] cdLeft = new int[Abilities.MAX_SLOTS], cdTotal = new int[Abilities.MAX_SLOTS];
	static long stateAt;
	static int target = -1;
	static final List<String[]> targetStatus = new ArrayList<>();
	static double reserve = 1;
	static int combo = -1;
	static long comboAt;

	static void init() {
		for (int i = 0; i < KEYS.length; i++)
			KEYS[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.ability_" + (i + 1), InputConstants.Type.KEYBOARD, DEFAULTS[i], MyriadThunderClient.CATEGORY));
		STRIKE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.myriadthunder.point_strike", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, MyriadThunderClient.CATEGORY));
		ClientPlayNetworking.registerGlobalReceiver(Net.V6State.TYPE, (payload, ctx) -> onState(payload.line()));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) return;
			for (int i = 0; i < KEYS.length; i++) while (KEYS[i].consumeClick()) cast(mc, i);
			while (STRIKE.consumeClick()) strike(mc);
		});
		HudElementRegistry.addLast(MyriadThunder.id("abilities"), V6Client::draw);
	}

	static void cast(Minecraft mc, int slot) {
		View v = ClientState.view;
		if (v == null || v.c == null || !v.c.created) return;
		int t = mc.crosshairPickEntity == null ? -1 : mc.crosshairPickEntity.getId();
		if (ClientPlayNetworking.canSend(Net.V6Cast.TYPE)) ClientPlayNetworking.send(new Net.V6Cast(slot, t));
	}

	/** The point strike key: the region aimed in the Martial tab; the server checks it is open. */
	static void strike(Minecraft mc) {
		View v = ClientState.view;
		if (v == null || v.c == null || !v.c.created) return;
		int t = mc.crosshairPickEntity == null ? -1 : mc.crosshairPickEntity.getId();
		if (ClientPlayNetworking.canSend(Net.PointStrike.TYPE)) ClientPlayNetworking.send(new Net.PointStrike(t, v.c.strikeRegion));
	}

	static void onEvent(Net.Event e) {
		if (e.kind().equals("v6_combo")) { combo = e.a(); comboAt = System.currentTimeMillis(); }
	}

	/** "cds|target|statuses|reserve|strike": cds and strike are "left/total" in tenths of a second. */
	static void onState(String line) {
		try {
			String[] parts = line.split("\\|", -1);
			String[] cds = parts[0].split(",");
			for (int i = 0; i < cdLeft.length; i++) {
				String s = i < cds.length ? cds[i] : "0";
				int k = s.indexOf('/');
				cdLeft[i] = Integer.parseInt(k < 0 ? s : s.substring(0, k));
				if (k >= 0) cdTotal[i] = Integer.parseInt(s.substring(k + 1)); else if (cdLeft[i] == 0) cdTotal[i] = 0;
			}
			stateAt = System.currentTimeMillis();
			target = Integer.parseInt(parts[1]);
			targetStatus.clear();
			if (!parts[2].isEmpty()) for (String s : parts[2].split(",")) targetStatus.add(s.split(":"));
			reserve = Integer.parseInt(parts[3]) / 1000.0;
			if (parts.length > 4 && !parts[4].isEmpty()) {
				int k = parts[4].indexOf('/');
				strikeLeft = Integer.parseInt(k < 0 ? parts[4] : parts[4].substring(0, k));
				strikeTotal = k < 0 ? 0 : Integer.parseInt(parts[4].substring(k + 1));
			} else strikeLeft = 0;
		} catch (RuntimeException ignored) {}
	}

	/** Seconds left on a slot's cooldown, counting down between updates. */
	static double left(int i) { return Math.max(0, cdLeft[i] / 10.0 - (System.currentTimeMillis() - stateAt) / 1000.0); }

	/* ------------------------------------------------------------------ text */

	/**
	 * A lang key in the player's language, falling back to the English the rules define. 2.5.1.7 (D-T2): a person's key
	 * (myriadthunder.person.*, client-only text) that neither the language nor the rules know gives its first argument, the
	 * old line the server sends with it, so a missing key never shows raw.
	 */
	public static String t(String key, Object... args) {
		Language l = Language.getInstance();
		if (l.has(key)) return Lang.fmt(l.getOrDefault(key), args);
		if (key.startsWith(PERSON) && !Lang.has(key)) return args.length > 0 && args[0] != null ? String.valueOf(args[0]) : "";
		return Lang.fmt(Lang.en(key), args);
	}

	static final String PERSON = Lang.NS + "person.";

	/** An encoded rules string (or plain text) in the player's language. */
	public static String of(String s) {
		if (s == null || !Lang.encoded(s)) return s;
		String[] parts = Lang.parts(s);
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) args[i - 1] = of(parts[i]);
		return t(parts[0], args);
	}

	static String name(Ability a) { return t(a.key()); }

	/* ------------------------------------------------------------------ icons */

	static final Map<String, Identifier> ICONS = new HashMap<>();

	static boolean exists(Identifier id) { return Minecraft.getInstance().getResourceManager().getResource(id).isPresent(); }

	static Identifier tex(String path) { return MyriadThunder.id("textures/gui/" + path + ".png"); }

	/** The icon of an ability: its own, else its kind and element, else null (a coloured tile is drawn). */
	static Identifier icon(Ability a, List<Data.Element> root) {
		String el = Abilities.elementOf(a, root);
		String key = a.id() + ":" + el;
		if (ICONS.containsKey(key)) return ICONS.get(key);
		Identifier id = tex("ability/" + a.id());
		if (!exists(id)) {
			String k = a.kind().id();
			if (el.equals("taiji")) id = tex("ability/taiji_" + k);
			else if (el.equals("none")) id = root.isEmpty() ? null : tex("ability/" + k + "_" + root.get(0).id());
			else id = tex("ability/" + k + "_" + el);
			if (id != null && !exists(id)) id = null;
		}
		ICONS.put(key, id);
		return id;
	}

	static int color(Ability a, List<Data.Element> root) {
		String el = Abilities.elementOf(a, root);
		Data.Element e = Data.Element.byName(el);
		return 0xFF000000 | (e != null ? e.color : el.equals("taiji") ? 0xf0f0f0 : 0xc9b98a);
	}

	static Identifier statusIcon(String id) {
		String f = id.equals("frozen") ? "frost" : id.equals("stunned") ? "paralyse" : id;
		return ICONS.computeIfAbsent("status:" + f, k -> { Identifier i = tex("status/" + f); return exists(i) ? i : null; });
	}

	/* ------------------------------------------------------------------ the HUD */

	static final int SLOT = 20, GAP = 2;

	public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.hud.isHidden()) return;   // F1 hides the HUD (2.5.0.0)
		View v = ClientState.view;
		if (v == null || v.c == null || !v.c.created) return;
		Cultivator c = v.c;
		Font f = mc.font;
		int W = g.guiWidth(), H = g.guiHeight();
		int n = Math.max(1, Math.min(Abilities.MAX_SLOTS, v.abilSlots));
		boolean across = W >= 470;
		int bx = across ? W - n * (SLOT + GAP) - 6 : W - SLOT - 6;
		int by = across ? H - SLOT - 12 : H / 2 - n * (SLOT + GAP) / 2;
		List<Data.Element> root = c.rootEls();
		long now = System.currentTimeMillis();
		boolean flash = combo >= 0 && now - comboAt < 1200;
		for (int i = 0; i < n; i++) {
			int x = across ? bx + i * (SLOT + GAP) : bx, y = across ? by : by + i * (SLOT + GAP);
			String id = c.abil.slots != null && i < c.abil.slots.size() ? c.abil.slots.get(i) : null;
			Ability a = Abilities.get(id);
			g.fill(x, y, x + SLOT, y + SLOT, 0xA0000000);
			g.outline(x, y, SLOT, SLOT, flash ? 0xFFF2C76B : 0xFF4A4038);
			if (a != null) {
				Identifier ic = icon(a, root);
				if (ic != null) g.blit(RenderPipelines.GUI_TEXTURED, ic, x + 2, y + 2, 0, 0, 16, 16, 32, 32, 32, 32);
				else { g.fill(x + 2, y + 2, x + 18, y + 18, color(a, root)); g.centeredText(f, a.han().substring(0, 1), x + SLOT / 2, y + 6, 0xFF000000); }
				double left = left(i), total = Math.max(0.1, cdTotal[i] / 10.0);
				if (left > 0) {
					int h = (int) Math.round(16 * Math.min(1, left / total));
					g.fill(x + 2, y + 18 - h, x + 18, y + 18, 0xB0000000);
					g.centeredText(f, left >= 10 ? String.valueOf((int) Math.ceil(left)) : String.format("%.1f", left), x + SLOT / 2, y + 6, 0xFFFFFFFF);
				} else if (reserve + 1e-6 < a.kind().cost()) g.fill(x + 2, y + 2, x + 18, y + 18, 0x703050C0);
			}
			String key = KEYS[i].getTranslatedKeyMessage().getString();
			if (key.length() > 3) key = key.substring(0, 3);
			if (across) g.centeredText(f, key, x + SLOT / 2, y + SLOT + 2, 0xFFB0B0B0);
			else g.text(f, key, x - f.width(key) - 3, y + 6, 0xFFB0B0B0);
		}
		// the qi reserve and the Taiji balance, just above (or beside) the bar
		int barW = across ? n * (SLOT + GAP) - GAP : 60;
		int rx = across ? bx : bx + SLOT - barW, ry = across ? by - 5 : by - 8;
		g.fill(rx, ry, rx + barW, ry + 3, 0xFF2A2A35);
		g.fill(rx, ry, rx + (int) Math.round(barW * Math.max(0, Math.min(1, reserve))), ry + 3, 0xFF6CD3FF);
		int ty = ry - 6;
		// 2.5.0.0: the Taiji balance only where it matters (a Taiji law, a lean, or the full HUD)
		boolean taijiShown = com.myriadthunder.client.ui.UiSettings.hudFull || c.taiji != 0 || c.laws.containsKey("yin") || c.laws.containsKey("yang");
		if (taijiShown) {
			int half = barW / 2;
			g.fill(rx, ty, rx + half, ty + 3, 0xFF34407A);
			g.fill(rx + half, ty, rx + barW, ty + 3, 0xFFB08A38);
			int band = Data.taijiBand(c.taiji);
			Data.TaijiBand tb = Data.TAIJI_BANDS[2];
			int cx0 = rx + (int) Math.round(barW * (tb.min() + 100) / 200.0), cx1 = rx + (int) Math.round(barW * (tb.max() + 100) / 200.0);
			g.fill(cx0, ty, cx1 + 1, ty + 3, band == 2 ? 0xFFF0F0F0 : 0xFF707078);
			int mx = rx + (int) Math.round(barW * (Math.max(-100, Math.min(100, c.taiji)) + 100) / 200.0);
			g.fill(mx - 1, ty - 2, mx + 1, ty + 5, 0xFFFFFFFF);
			String tl = t(Lang.NS + "hud.taiji", (c.taiji > 0 ? "+" : "") + Math.round(c.taiji));
			g.text(f, tl, rx + barW - f.width(tl), ty - 10, 0xFFD8D0C0);
		}
		// the point strike: the aimed region and its cooldown, above the Taiji line
		if (c.strikeRegion >= 0 && c.strikeRegion < com.myriadthunder.core.Points.REGIONS.length) {
			var R = com.myriadthunder.core.Points.REGIONS[c.strikeRegion];
			double sl = Math.max(0, strikeLeft / 10.0 - (now - stateAt) / 1000.0);
			String key = STRIKE.getTranslatedKeyMessage().getString();
			String sline = t(Lang.NS + "points.key", key + " " + t(R.key())) + (sl > 0 ? String.format(" %.1f", sl) : "");
			g.text(f, sline, rx + barW - f.width(sline), taijiShown ? ty - 20 : ty - 8, sl > 0 ? 0xFF908878 : 0xFFE8C060);
		}
		// the combo that just went off
		if (flash) {
			Abilities.Combo k = Abilities.COMBOS.get(Math.max(0, Math.min(Abilities.COMBOS.size() - 1, combo)));
			Identifier ic = ICONS.computeIfAbsent("combo:" + k.id(), z -> { Identifier i = tex("ability/combo_" + k.id()); return exists(i) ? i : null; });
			int y = H / 2 - 64;
			if (ic != null) g.blit(RenderPipelines.GUI_TEXTURED, ic, W / 2 - 16, y, 0, 0, 32, 32, 32, 32, 32, 32);
			g.centeredText(f, t(k.key()), W / 2, y + 35, 0xFFF2C76B);
		}
		// the statuses on the creature under the crosshair
		if (target >= 0 && !targetStatus.isEmpty() && now - stateAt < 1500) {
			int count = targetStatus.size();
			int x = W / 2 - count * 9, y = H / 2 + 10;
			for (String[] s : targetStatus) {
				Identifier ic = statusIcon(s[0]);
				if (ic != null) g.blit(RenderPipelines.GUI_TEXTURED, ic, x, y, 0, 0, 16, 16, 16, 16);
				else g.fill(x + 2, y + 2, x + 14, y + 14, 0xFFC0C0C0);
				if (s.length > 1 && !s[1].equals("1") && !s[0].equals("frozen") && !s[0].equals("stunned")) g.text(f, s[1], x + 11, y + 9, 0xFFFFFFFF);
				x += 18;
			}
		}
	}
}
