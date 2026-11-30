package com.myriadthunder.client.effects;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 2.5.1.11 (F5): the player's effects setting, kept on the client in config/myriadthunder-fx.json. Off draws nothing at
 * all; Low draws fewer, nearer and simpler effects for weaker machines; Full (the default †) draws everything. The
 * foundation ring of the aura has its own setting (Daniel 2026-11-23): only while releasing qi (the default), always, or
 * never. Other drops read these; they never add a setting of their own.
 */
public final class FxSettings {
	private FxSettings() {}

	public enum Level { OFF, LOW, FULL }
	public enum Ring { RELEASE, ALWAYS, OFF }

	static Level level = Level.FULL;
	static Ring ring = Ring.RELEASE;

	public static Level level() { return level; }
	public static Ring ring() { return ring; }
	public static boolean on() { return level != Level.OFF; }
	public static boolean full() { return level == Level.FULL; }

	public static void level(Level l) { level = l == null ? Level.FULL : l; save(); }
	public static void ring(Ring r) { ring = r == null ? Ring.RELEASE : r; save(); }
	public static Level nextLevel() { level(Level.values()[(level.ordinal() + 1) % 3]); return level; }
	public static Ring nextRing() { ring(Ring.values()[(ring.ordinal() + 1) % 3]); return ring; }

	/** Effects playing at once (the oldest low-priority one goes first when full). */
	public static int maxEffects() { return level == Level.FULL ? 64 : 20; }
	/** Quads drawn in one frame, across every effect and aura. */
	public static int maxQuads() { return level == Level.FULL ? 8000 : 2000; }
	/** An effect further than this from the camera (plus its own size) is not drawn. */
	public static double maxDistance() { return level == Level.FULL ? 160 : 64; }
	/** Frame time the effects may add, in milliseconds, before the guard simplifies them (proposal †, Daniel sets it). */
	public static double budgetMs() { return 2.0; }

	static final class Data { String level = "FULL", ring = "RELEASE"; }

	static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("myriadthunder-fx.json"); }

	public static void load() {
		try {
			Path f = file();
			if (!Files.exists(f)) return;
			Data d = new Gson().fromJson(Files.readString(f, StandardCharsets.UTF_8), Data.class);
			if (d == null) return;
			try { level = Level.valueOf(d.level); } catch (Exception ignored) {}
			try { ring = Ring.valueOf(d.ring); } catch (Exception ignored) {}
		} catch (Exception ignored) {}
	}

	static void save() {
		try {
			Data d = new Data();
			d.level = level.name(); d.ring = ring.name();
			Files.writeString(file(), new Gson().toJson(d), StandardCharsets.UTF_8);
		} catch (Exception ignored) {}
	}
}
