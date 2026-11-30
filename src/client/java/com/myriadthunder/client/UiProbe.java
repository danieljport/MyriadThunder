package com.myriadthunder.client;

import java.util.ArrayList;
import java.util.List;

/** 2.5.0.0: what the client tests (MT_TEST=ui) need to see of the screens: the sections listed, the notices, the note box. Reads only. */
public final class UiProbe {
	private UiProbe() {}

	/** The ids of the sections the open K screen lists, in order; empty when it is not open. */
	public static List<String> tabs() {
		List<String> out = new ArrayList<>();
		if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof CultivationScreen s) for (CultivationScreen.Tab t : s.shownTabs) out.add(t.id);
		return out;
	}

	/** Has the Codex key no default (K is the only key the screens need)? */
	public static boolean codexKeyUnbound() { return CodexPage.unbound(MyriadThunderClient.CODEX); }

	/** The notices on show now. */
	public static List<String> chips() {
		List<String> out = new ArrayList<>();
		for (Chips.Chip c : Chips.CHIPS) out.add(c.text());
		return out;
	}

	/** Types into the note box as a player would (the box must be on screen). Returns false when there is none. */
	public static boolean type(String text) {
		if (CodexPage.box == null) return false;
		CodexPage.box.setFocused(true);
		CodexPage.box.setValue(text);
		return true;
	}

	/** What the box shows now, or null when there is none. */
	public static String boxValue() { return CodexPage.box == null ? null : CodexPage.box.getValue(); }

	public static boolean boxFocused() { return CodexPage.box != null && CodexPage.box.isFocused(); }

	/** The two-second refresh the server's full view brings. */
	public static void refresh() { if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof CultivationScreen s) s.refresh(); }

	/** Opens a fold of the screen (the tours that photograph what sits under one). */
	public static void openFold(String id) { CultivationScreen.FOLDS.put(id, true); }

	/** What a wheel notch or a window resize does to the page: it is built again. */
	public static void rebuild() { if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof CultivationScreen s) s.rebuildWidgets(); }

	/** Presses the Save button of the note box as the player would. */
	public static void saveNote() { if (CodexPage.picked != null) CodexPage.save(CodexPage.picked); }

	public static String pickedEntry() { return CodexPage.picked; }
}
