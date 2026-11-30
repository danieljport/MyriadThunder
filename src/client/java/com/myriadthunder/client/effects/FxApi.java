package com.myriadthunder.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 2.5.1.11 (F5): the framework's public face for other features (attack graphics, the aura, attack movement, pill effects,
 * qi sense). A feature registers a factory for its own id prefix; the server sends {@code FxNet.send(...)} with an id such as
 * {@code pill:breakthrough}; every client near enough turns that into an effect with the factory and plays it through the
 * engine, which applies the effects setting, the caps, culling and the frame budget. A factory builds an {@link FxEffect}
 * from {@link FxSprite}s (and a hook if it needs code each frame) and never draws by itself.
 */
public final class FxApi {
	private FxApi() {}

	/** What the server said, with the creatures looked up on this client (either may be null). */
	public record Event(String id, String prefix, String rest, Entity src, Entity dst, Vec3 at, double tau, double f, int arg, long seed) {}

	@FunctionalInterface
	public interface Factory { FxEffect make(Event e); }

	private static final Map<String, Factory> FACTORIES = new LinkedHashMap<>();

	/** Register the factory for ids "prefix:..." (one per prefix; a second registration replaces the first). */
	public static synchronized void register(String prefix, Factory f) { FACTORIES.put(prefix, f); }

	/** Play an effect made on this client (no message needed, for example an aura or a menu preview). */
	public static void play(FxEffect e) { FxEngine.play(e); }

	/** Whether effects are drawn at all, and at full detail. Features read the setting here and add none of their own. */
	public static boolean on() { return FxSettings.on(); }
	public static boolean full() { return FxSettings.full(); }
	public static FxSettings.Ring ringSetting() { return FxSettings.ring(); }

	/** Turn a message into an effect and play it. Unknown ids are ignored. */
	/** Messages that reached this client (the client tour reads it). */
	public static int received;

	public static void dispatch(String id, int src, int dst, double x, double y, double z, double tau, double f, int arg) {
		received++;
		if (!FxSettings.on()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		int c = id.indexOf(':');
		String prefix = c < 0 ? id : id.substring(0, c), rest = c < 0 ? "" : id.substring(c + 1);
		Factory fa;
		synchronized (FxApi.class) { fa = FACTORIES.get(prefix); }
		if (fa == null) return;
		Entity s = src < 0 ? null : mc.level.getEntity(src), d = dst < 0 ? null : mc.level.getEntity(dst);
		long seed = mc.level.getGameTime() * 31L + src * 17L + dst;
		FxEffect e;
		try { e = fa.make(new Event(id, prefix, rest, s, d, new Vec3(x, y, z), tau, f, arg, seed)); }
		catch (RuntimeException ex) { FxEngine.hookErrors++; FxEngine.lastError = id + ": " + ex; com.myriadthunder.MyriadThunder.LOGGER.warn("effects: {} failed: {}", id, ex.toString()); return; }
		if (e == null) return;
		if (mc.player != null && s == mc.player && e.priority < 2) e.priority = 2;
		if (e.centre == null) e.centre = FxPos.at(x, y, z);
		FxEngine.play(e);
	}
}
