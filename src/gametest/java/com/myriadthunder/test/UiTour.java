package com.myriadthunder.test;

import com.myriadthunder.Net;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.client.UiProbe;
import com.myriadthunder.client.ui.UiSettings;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Disclosure;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.0.0 (MT_TEST=ui): the simpler screens and the Codex in a real client. A new life starts with three sections, the
 * notices say so once, the Codex page lists what was found and opens an entry, a typed line survives the screen's
 * refresh and is kept by the server, the options change the HUD and the list of sections, and a section appears when its
 * subject does. Screenshots at a desktop size and a phone size.
 */
final class UiTour {
	private UiTour() {}

	static void say(String f, Object... a) { System.out.println("[ui] " + String.format(java.util.Locale.ROOT, f, a)); }

	/** The window is 854 by 480, so GUI scale 1, 2 and 3 are screens of 854 by 480, 427 by 240 and 284 by 160 GUI pixels: wide, usual and narrow. */
	static final int[] SCALES = {1, 2, 3};

	static void scale(ClientGameTestContext ctx, int n) {
		ctx.runOnClient(mc -> { mc.options.guiScale().set(n); mc.resizeGui(); });
		ctx.waitTicks(3);
	}

	/** A small window: 360 by 240 is a screen of 360 by 240 GUI pixels at scale 1, narrower than the side list wants, so the sections go along the top. */
	static void window(ClientGameTestContext ctx, int w, int h) {
		ctx.runOnClient(mc -> { mc.options.guiScale().set(1); mc.getWindow().setWindowed(w, h); });
		ctx.waitTicks(8);
		ctx.runOnClient(mc -> mc.resizeGui());
		ctx.waitTicks(4);
	}

	static void shot(ClientGameTestContext ctx, String name) {
		for (int n : SCALES) { scale(ctx, n); ctx.takeScreenshot(TestScreenshotOptions.of(name + "-s" + n)); }
		scale(ctx, 2);
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			List<String> fails = new ArrayList<>();
			UiSettings.hudFull = false; UiSettings.showAll = false; UiSettings.notices = true;
			scale(ctx, 2);

			// 1. before the first life: the creation page, and the way to the Codex
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(20);
			shot(ctx, "ui-01-create");
			ctx.setScreen(() -> null);

			// 2. the first life: one notice, three sections
			ServerPlayer[] pp = new ServerPlayer[1];
			server.runOnServer(s -> { ServerPlayer p = ClientTests.player(s); pp[0] = p; Cultivator c0 = ServerLogic.get(p); c0.phys = "ordinary"; c0.physDormant = false; c0.root = new ArrayList<>(List.of("WOOD")); ServerLogic.action(p, new Net.Action("create", "CULTIVATOR", 0)); });   // a Cultivator needs a body that allows it; the root is pinned too (a lightning or fire root knows a third ability at once, and Methods is met then)
			ctx.waitTicks(30);
			List<String> chips = ctx.computeOnClient(mc -> UiProbe.chips());
			say("notices after the first life: %s", chips);
			if (chips.isEmpty()) fails.add("a new life should bring a notice that the Codex has entries");
			ctx.takeScreenshot("ui-02-hud-chip");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(25);
			List<String> tabs = ctx.computeOnClient(mc -> UiProbe.tabs());
			say("sections at the start: %s", tabs);
			if (!tabs.equals(List.of("cultivate", "codex", "options"))) fails.add("a new life lists Cultivate, Codex and Options only, got " + tabs);
			shot(ctx, "ui-03-cultivate");

			// 3. the Codex: the list, an entry, a typed line that survives the refresh and is kept
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CODEX));
			ctx.waitTicks(25);
			shot(ctx, "ui-04-codex");
			ctx.setScreen(() -> CultivationScreen.codex("qi"));
			ctx.waitTicks(25);
			if (!"qi".equals(ctx.computeOnClient(mc -> UiProbe.pickedEntry()))) fails.add("the Codex opened on the qi entry");
			shot(ctx, "ui-05-entry");
			boolean typed = ctx.computeOnClient(mc -> UiProbe.type("sit still first"));
			if (!typed) fails.add("the entry page has a note box");
			ctx.waitTicks(2);
			ctx.runOnClient(mc -> UiProbe.refresh());   // while the box has the keys the page is left as it is
			ctx.waitTicks(2);
			String kept = ctx.computeOnClient(mc -> UiProbe.boxValue());
			boolean focus = ctx.computeOnClient(mc -> UiProbe.boxFocused());
			say("after a refresh the box shows '%s', focused %s", kept, focus);
			if (!"sit still first".equals(kept)) fails.add("the typed line survives the refresh, got " + kept);
			if (!focus) fails.add("the note box keeps the keys through a refresh");
			ctx.runOnClient(mc -> UiProbe.rebuild());   // a wheel notch or a resize does rebuild the page
			ctx.waitTicks(2);
			kept = ctx.computeOnClient(mc -> UiProbe.boxValue());
			focus = ctx.computeOnClient(mc -> UiProbe.boxFocused());
			say("after a rebuild the box shows '%s', focused %s", kept, focus);
			if (!"sit still first".equals(kept)) fails.add("the typed line survives a rebuild, got " + kept);
			if (!focus) fails.add("the note box keeps the keys through a rebuild");
			ctx.runOnClient(mc -> UiProbe.saveNote());
			ctx.waitTicks(20);
			String line = server.computeOnServer(s -> Codex.line(ServerLogic.get(ClientTests.player(s)), "qi"));
			if (!"sit still first".equals(line)) fails.add("the server kept the line, got '" + line + "'");
			boolean read = server.computeOnServer(s -> !Codex.unread(ServerLogic.get(ClientTests.player(s)), "qi"));
			if (!read) fails.add("opening an entry clears its new mark");
			// an entry that grows while its page is open is read at once (qi rises to Understood when a step is sealed)
			boolean raised = server.computeOnServer(s -> Codex.note(ServerLogic.get(ClientTests.player(s)), "qi", 4));
			ctx.waitTicks(30);
			boolean read2 = server.computeOnServer(s -> !Codex.unread(ServerLogic.get(ClientTests.player(s)), "qi"));
			say("qi raised while open: %s, read again: %s", raised, read2);
			if (!raised) fails.add("the qi entry should still be below Understood in a new life");
			if (!read2) fails.add("an entry that grows while its page is open is marked read");
			shot(ctx, "ui-06-entry-note");

			// a small window: the sections go along the top, the Codex page and the note box still fit
			window(ctx, 360, 240);
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(10);
			ctx.takeScreenshot("ui-13-narrow-cultivate");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CODEX));
			ctx.waitTicks(10);
			ctx.takeScreenshot("ui-13-narrow-codex");
			ctx.setScreen(() -> CultivationScreen.codex("qi"));
			ctx.waitTicks(10);
			ctx.takeScreenshot("ui-13-narrow-entry");
			ctx.setScreen(() -> null);
			ctx.waitTicks(6);
			ctx.takeScreenshot("ui-13-narrow-hud");
			window(ctx, 854, 480);
			scale(ctx, 2);

			// 4. the options: the full HUD, every section
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.OPTIONS));
			ctx.waitTicks(20);
			shot(ctx, "ui-07-options");
			UiSettings.showAll = true;
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.CULTIVATE));
			ctx.waitTicks(20);
			List<String> all = ctx.computeOnClient(mc -> UiProbe.tabs());
			say("every section on: %s", all);
			if (all.size() < 9) fails.add("with every section on the list has them all, got " + all);
			shot(ctx, "ui-08-showall");
			UiSettings.showAll = false;
			ctx.setScreen(() -> null);
			UiSettings.hudFull = true;
			ctx.waitTicks(6);
			ctx.takeScreenshot("ui-09-hud-full");
			UiSettings.hudFull = false;

			// 5. a section appears when its subject does
			server.runOnServer(s -> { Cultivator c = ServerLogic.get(ClientTests.player(s)); c.freePts = 3; c.playSec = 500; });
			ctx.waitTicks(30);
			boolean body = server.computeOnServer(s -> Disclosure.shown(ServerLogic.get(ClientTests.player(s)), "body") && Disclosure.shown(ServerLogic.get(ClientTests.player(s)), "alchemy"));
			if (!body) fails.add("points to spend open Body and the pill hint opens Alchemy");
			List<String> chips2 = ctx.computeOnClient(mc -> UiProbe.chips());
			say("notices after the points: %s", chips2);
			if (chips2.stream().noneMatch(t -> t.contains("Body") && t.contains("Alchemy"))) fails.add("two new sections make one notice that names both, got " + chips2);
			if (chips2.size() > 3) fails.add("no more than " + 3 + " notices at once, got " + chips2.size());
			ctx.takeScreenshot("ui-10-hud-newtab");
			ctx.setScreen(() -> new CultivationScreen(CultivationScreen.Tab.BODY));
			ctx.waitTicks(25);
			tabs = ctx.computeOnClient(mc -> UiProbe.tabs());
			if (!tabs.contains("body") || !tabs.contains("alchemy")) fails.add("the list grows with the new sections, got " + tabs);
			shot(ctx, "ui-11-body");
			ctx.setScreen(() -> null);

			// 6. F1 hides the HUD
			ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
			ctx.waitTicks(4);
			ctx.takeScreenshot("ui-12-hud-hidden");
			ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

			ctx.runOnClient(mc -> { mc.options.guiScale().set(0); mc.resizeGui(); });
			if (!fails.isEmpty()) throw new AssertionError("ui tour: " + String.join("; ", fails));
			say("ok");
		}
	}
}
