package com.myriadthunder.client;

import com.myriadthunder.client.ui.UiSettings;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.0.0: the notices. A short line at the top of the screen when something new reaches the Codex, or a section of the K
 * screen appears. They are found by comparing the cultivator of the last view with the one that has just come, so the
 * server sends nothing extra; the first view after joining only sets the baseline, and a screen of the mod being open
 * silences them (it marks what is new itself). Several new entries at once make one line.
 */
public final class Chips {
	private Chips() {}

	public record Chip(String text, long at) {}

	static final List<Chip> CHIPS = new ArrayList<>();
	static final long LIFE = 6500, FADE = 1000;
	static final int MAX = 3;

	static void reset() { CHIPS.clear(); }

	/** A steady clock: a change of the system time must not strand a notice. */
	static long clock() { return System.nanoTime() / 1_000_000L; }

	static void add(String text) {
		long now = clock();
		CHIPS.add(new Chip(text, now));
		while (CHIPS.size() > MAX) CHIPS.remove(0);
	}

	/** Compares two views; old is null for the first view of a connection. */
	static void onView(View old, View now) {
		if (old == null || old.c == null || now == null || now.c == null || !now.c.created || !UiSettings.notices) return;
		if (Minecraft.getInstance().gui.screen() instanceof CultivationScreen) return;
		if (now.c.codex == null) return;
		List<String> fresh = new ArrayList<>(), grown = new ArrayList<>(), tabs = new ArrayList<>();
		for (String id : now.c.codex.keySet()) {
			int was = Codex.state(old.c, id), is = Codex.state(now.c, id);
			if (is <= was) continue;
			if (id.startsWith("ui.tab.")) {
				if (was == 0 && !UiSettings.showAll) {   // with every section listed already, none is new
					CultivationScreen.Tab t = CultivationScreen.Tab.byId(id.substring(7));
					if (t != null) tabs.add(CultivationScreen.tabLabel(t, now.c));
				}
				continue;
			}
			if (id.startsWith("ui.")) continue;
			Codex.Entry e = Codex.get(id);
			if (e == null) continue;
			(was == 0 ? fresh : grown).add(V6Client.t(e.titleKey));
		}
		// at most three lines from one view: the sections in one, the new entries in one or two, or else the grown ones
		if (tabs.size() == 1) add(CultivationScreen.ui("chip.tab", CodexPage.screenName(), tabs.get(0)));
		else if (tabs.size() > 1) add(CultivationScreen.ui("chip.tabs", CodexPage.screenName(), String.join(", ", tabs)));
		String key = CodexPage.keyName(MyriadThunderClient.CODEX);
		boolean nokey = CodexPage.unbound(MyriadThunderClient.CODEX);
		if (fresh.size() > 2) add(nokey ? CultivationScreen.ui("chip.many.nokey", String.valueOf(fresh.size()), CodexPage.screenName()) : CultivationScreen.ui("chip.many", String.valueOf(fresh.size()), key));
		else for (String s : fresh) add(CultivationScreen.ui("chip.new", s));
		if (fresh.isEmpty()) {
			if (grown.size() > 2) add(nokey ? CultivationScreen.ui("chip.grown.many.nokey", String.valueOf(grown.size()), CodexPage.screenName()) : CultivationScreen.ui("chip.grown.many", String.valueOf(grown.size()), key));
			else for (String s : grown) add(CultivationScreen.ui("chip.grown", s));
		}
	}

	/** Draws the notices under the HUD panel (its bottom edge is given), where nothing of the HUD can run into them. */
	static void draw(GuiGraphicsExtractor g, Font f, int panelBottom) {
		if (CHIPS.isEmpty()) return;
		long now = clock();
		CHIPS.removeIf(c -> now - c.at() > LIFE);
		int W = g.guiWidth();
		int left = 6, room = W - left - 6, y = panelBottom + 6;
		for (Chip c : CHIPS) {
			long age = now - c.at();
			double a = age > LIFE - FADE ? Math.max(0, (LIFE - age) / (double) FADE) : Math.min(1, age / 250.0);
			int alpha = (int) Math.round(a * 255);
			if (alpha < 12) continue;
			String text = CultivationHud.clip(f, c.text(), Math.max(40, room - 10));
			int w = f.width(text), x = left + 2;   // its box lines up with the panel's
			g.fill(x - 5, y - 3, x + w + 5, y + 11, ((alpha * 0x90 / 255) << 24));
			g.text(f, text, x, y, (alpha << 24) | 0xF2C76B);
			y += 16;
		}
	}
}
