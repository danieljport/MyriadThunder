package com.myriadthunder.client.ui;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 2.5.0.0: the player's own choices about the screens, kept in config/myriadthunder-ui.json (on the client, so they follow
 * the player and not the world). Reading or writing the file may fail (a read-only folder, a damaged file): the defaults
 * are used and the game goes on.
 */
public final class UiSettings {
	private UiSettings() {}

	/** The HUD in full: every line at all times. Off (the default) is the compact HUD that shows what matters now. */
	public static boolean hudFull;
	/** List every section of the K screen from the start, and every Codex entry. */
	public static boolean showAll;
	/** The short notices when something new reaches the Codex. */
	public static boolean notices = true;

	static final class Data { boolean hudFull, showAll, notices = true; }

	static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("myriadthunder-ui.json"); }

	public static void load() {
		try {
			Path f = file();
			if (!Files.exists(f)) return;
			Data d = new Gson().fromJson(Files.readString(f, StandardCharsets.UTF_8), Data.class);
			if (d == null) return;
			hudFull = d.hudFull; showAll = d.showAll; notices = d.notices;
		} catch (Exception ignored) {}
	}

	public static void save() {
		try {
			Data d = new Data();
			d.hudFull = hudFull; d.showAll = showAll; d.notices = notices;
			Files.writeString(file(), new Gson().toJson(d), StandardCharsets.UTF_8);
		} catch (Exception ignored) {}
	}
}
