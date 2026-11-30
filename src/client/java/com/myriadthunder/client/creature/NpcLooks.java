package com.myriadthunder.client.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.LookCode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * 2.5.1.7: the client's composed family looks (design w517 section 3.6 item 5, D-L1, D-L2, D-L6 to D-L8, Addendum B). OWNER: WP-L.
 *
 * <p>A family member's body carries a look code (Npc.LOOK, LookCode). This class composes the code over the robe PNG the server
 * picked (People.skin): it keeps the robe and its colour, shades it within 5 %, repaints the head and the hat layer in the person's
 * skin tone and lays the part masks of {@code textures/entity/npc_parts} over it (tools/v6/looks.py draws them, one per entry of
 * the trees' vocabulary, so the physical descriptions and the game agree). It never changes the robe's hue and adds no emblem.
 *
 * <p>Cost: one map lookup per body per frame ({@link #lookNanos}); at most {@link #perTick} composites between two client ticks,
 * so never more than two in a frame; the base PNG is drawn while a composite waits. Composites are kept in an LRU of
 * {@link #cap} (512 †, 16 KiB of GPU memory each) and all released on disconnect. Masks and the trees' looks load once on a
 * daemon thread; a resource reload (F3+T) leaves the masks as they were until the next connection † (D-L8).
 * Render thread only, except {@link #load}.
 */
public final class NpcLooks {
	private NpcLooks() {}

	/**
	 * Time and counts for LooksTour: lookNanos and looks are the per-body path (no composing); composeNanos and composes the
	 * composites (the pixels, on the CPU); uploadNanos the GPU uploads (register included); baseNanos the robe PNGs decoded, once
	 * a skin; loadNanos the masks and the trees' looks, once. composeCpuNanos is composeNanos as the render thread's CPU time
	 * (ThreadMXBean), which other threads' load cannot stretch (Fable audit S4: LooksTour bounds this one).
	 */
	public static long lookNanos, looks, composeNanos, composeCpuNanos, composes, uploadNanos, uploads, baseNanos, bases, released, evicted, failures, loadNanos;
	private static final java.lang.management.ThreadMXBean MX = java.lang.management.ManagementFactory.getThreadMXBean();
	/** The LRU's size and the composites allowed between two client ticks. */
	public static int cap = 512, perTick = 2;
	private static int budget = 2;

	private record Look(Identifier id, boolean own) {}

	private static final LinkedHashMap<Long, Look> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<Long, Look> e) {
			if (size() <= cap) return false;
			release(e.getValue());
			evicted++;
			return true;
		}
	};
	private static final Map<String, Integer> SKIN_IDS = new HashMap<>();
	private static final Map<Integer, Float> HEIGHTS = new HashMap<>();
	private static final Map<Identifier, int[]> BASES = new HashMap<>();
	private static int serial;

	private static volatile Parts parts;
	private static volatile boolean loading;
	/** The last load failed (Fable audit S3): not tried again until the next connection (clear), so a bad pack costs one error, not one a frame. */
	private static volatile boolean failed;

	/** Called from the client's tick: the next composites may be made; the LRU kept to its cap; all released once out of a world. */
	public static void tick() {
		budget = perTick;
		if (Minecraft.getInstance().level == null && !CACHE.isEmpty()) { clear(); return; }   // out of the world: nothing to draw a look on
		// the LRU also shrinks when its cap is lowered (removeEldestEntry only runs on a put)
		for (Iterator<Map.Entry<Long, Look>> it = CACHE.entrySet().iterator(); CACHE.size() > cap && it.hasNext(); ) {
			release(it.next().getValue());
			it.remove();
			evicted++;
		}
	}

	/** The composed textures held now (LooksTour: back to 0 after a disconnect). */
	public static int live() {
		int n = 0;
		for (Look e : CACHE.values()) if (e.own) n++;
		return n;
	}

	/** Whether the masks and the trees' looks are loaded. */
	public static boolean ready() { return parts != null; }

	/**
	 * Swap the state's texture for the composed look and scale it by the look's height (render only: no hitbox, door, bed or
	 * seat change). state.texture must already be the base skin's (after NpcRenderer's rival fallback).
	 */
	public static void apply(NpcState state, String skin, int code) {
		long t0 = System.nanoTime();
		long spent = 0;
		Integer sid = SKIN_IDS.get(skin);
		if (sid == null) { sid = SKIN_IDS.size(); SKIN_IDS.put(skin, sid); }
		long key = (long) sid << 32 | (code & 0xFFFFFFFFL);
		Look e = CACHE.get(key);
		boolean drawn = skin.startsWith("fam_");   // 2.5.1.16: a person of the trees wears a drawn skin; only their height applies
		if (drawn) e = null;
		else if (e == null && budget > 0 && ready() && (!LookCode.tree(code) || LookCode.ready())) {
			budget--;
			long c0 = System.nanoTime();
			e = make(state.texture, code, state.slim);
			spent = System.nanoTime() - c0;
			CACHE.put(key, e);
		} else if (e == null && parts == null && !loading && !failed) load();
		if (e != null) state.texture = e.id;
		Float h = HEIGHTS.get(code);
		if (h == null && (!LookCode.tree(code) || LookCode.ready())) {
			h = LookCode.height(code);
			if (HEIGHTS.size() > cap * 4) HEIGHTS.clear();
			HEIGHTS.put(code, h);
		}
		float k = h == null ? 1f : h;
		state.height = k;
		state.scale *= k;
		lookNanos += System.nanoTime() - t0 - spent;
		looks++;
	}

	private static Look make(Identifier base, int code, boolean slim) {
		try {
			int[] px = BASES.get(base);
			if (px == null) {
				long b0 = System.nanoTime();
				px = decode(read(base));
				baseNanos += System.nanoTime() - b0; bases++;
				if (px == null) throw new IllegalStateException("no base skin " + base);
				BASES.put(base, px);
			}
			long c0 = System.nanoTime(), k0 = MX.getCurrentThreadCpuTime();
			int[] out = compose(px, code, slim, parts);
			composeNanos += System.nanoTime() - c0;
			composeCpuNanos += MX.getCurrentThreadCpuTime() - k0;
			if (out == null) { failures++; return new Look(base, false); }
			composes++;
			long u0 = System.nanoTime();
			Identifier id = MyriadThunder.id("look/" + Integer.toString(serial++, 36));
			Minecraft.getInstance().getTextureManager().register(id, new LookTexture("myriadthunder look " + id.getPath(), out));
			uploadNanos += System.nanoTime() - u0;
			uploads++;
			return new Look(id, true);
		} catch (Throwable t) {
			failures++;
			if (failures <= 3) MyriadThunder.LOGGER.warn("[looks] could not compose a look over {}: {}", base, t.toString());
			return new Look(base, false);
		}
	}

	private static void release(Look e) {
		if (!e.own) return;
		Minecraft.getInstance().getTextureManager().release(e.id);
		released++;
	}

	/**
	 * On disconnect: every composite released, the caches emptied (the masks stay). Fabric's DISCONNECT event comes on the network
	 * thread, and a texture may be closed only on the render thread, so from any other thread this is handed to the client.
	 */
	public static void clear() {
		Minecraft mc = Minecraft.getInstance();
		if (!mc.isSameThread()) { mc.execute(NpcLooks::clear); return; }
		for (Look e : CACHE.values()) release(e);
		CACHE.clear();
		BASES.clear();
		HEIGHTS.clear();
		SKIN_IDS.clear();
		failed = false;   // the next connection tries the masks once more
	}

	/** Load the masks, palettes and the trees' looks on a daemon thread (once). */
	public static synchronized void load() {
		if (parts != null || loading || failed) return;
		loading = true;
		Thread t = new Thread(() -> {
			long t0 = System.nanoTime();
			try {
				LookCode.table();
				parts = Parts.read(NpcLooks::read);
				loadNanos = System.nanoTime() - t0;
				MyriadThunder.LOGGER.info("[looks] {} part masks and the trees' looks loaded in {} ms", parts.count, loadNanos / 1_000_000);
			} catch (Throwable e) {
				failed = true;
				MyriadThunder.LOGGER.error("[looks] could not load the part masks; family members keep their robes' faces until the next connection", e);
			} finally {
				loading = false;
			}
		}, "Myriad Thunder looks");
		t.setDaemon(true);
		t.start();
	}

	static byte[] read(Identifier id) {
		try {
			Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(id);
			if (r.isEmpty()) return null;
			try (InputStream in = r.get().open()) { return in.readAllBytes(); }
		} catch (Exception e) {
			return null;
		}
	}

	/** A PNG's pixels as ARGB ints (64 by 64), or null. */
	static int[] decode(byte[] png) {
		if (png == null) return null;
		ByteBuffer raw = MemoryUtil.memAlloc(png.length);
		try (MemoryStack stack = MemoryStack.stackPush()) {
			raw.put(png).flip();
			IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), c = stack.mallocInt(1);
			ByteBuffer px = STBImage.stbi_load_from_memory(raw, w, h, c, 4);
			if (px == null) return null;
			try {
				if (w.get(0) != 64 || h.get(0) != 64) return null;
				int[] out = new int[64 * 64];
				for (int i = 0; i < out.length; i++) {
					int r = px.get(i * 4) & 255, g = px.get(i * 4 + 1) & 255, b = px.get(i * 4 + 2) & 255, a = px.get(i * 4 + 3) & 255;
					out[i] = a << 24 | r << 16 | g << 8 | b;
				}
				return out;
			} finally {
				STBImage.stbi_image_free(px);
			}
		} finally {
			MemoryUtil.memFree(raw);
		}
	}

	/* ------------------------------------------------------------------ the parts and the composer (pure) */

	/** One mask: the pixels it covers and their colours (ARGB). */
	record Mask(int[] at, int[] argb) {
		static Mask of(int[] px) {
			int n = 0;
			for (int p : px) if (p >>> 24 != 0) n++;
			int[] at = new int[n], c = new int[n];
			for (int i = 0, k = 0; i < px.length; i++) if (px[i] >>> 24 != 0) { at[k] = i; c[k++] = px[i]; }
			return new Mask(at, c);
		}
	}

	/** The masks by key and index (null where a part draws nothing), their slim twins, and the palettes of looks.json. */
	static final class Parts {
		final List<String> order = new ArrayList<>();
		final Map<String, String> tint = new HashMap<>();
		final Map<String, Mask[]> wide = new HashMap<>(), slim = new HashMap<>();
		int[] skin, hair, eye; int streak; boolean[] streaked; float[] shade;
		int count;

		static Parts read(Function<Identifier, byte[]> res) {
			byte[] j = res.apply(MyriadThunder.id("textures/entity/npc_parts/looks.json"));
			if (j == null) throw new IllegalStateException("npc_parts/looks.json is missing");
			JsonObject o = JsonParser.parseString(new String(j, StandardCharsets.UTF_8)).getAsJsonObject();
			Parts p = new Parts();
			for (JsonElement e : o.getAsJsonArray("order")) p.order.add(e.getAsString());
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("tint").entrySet()) p.tint.put(e.getKey(), e.getValue().getAsString());
			List<String> slim = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("slim")) slim.add(e.getAsString());
			JsonObject files = o.getAsJsonObject("files");
			for (String key : p.order) {
				JsonArray a = files.getAsJsonArray(key);
				Mask[] w = new Mask[a.size()], s = new Mask[a.size()];
				for (int i = 0; i < a.size(); i++) {
					if (a.get(i).isJsonNull()) continue;
					String f = a.get(i).getAsString();
					w[i] = mask(res, f);
					s[i] = slim.contains(f) ? mask(res, f + "_slim") : w[i];
					p.count += slim.contains(f) ? 2 : 1;
				}
				p.wide.put(key, w); p.slim.put(key, s);
			}
			p.skin = colours(o.getAsJsonArray("skin"));
			p.hair = colours(o.getAsJsonArray("hair"));
			p.eye = colours(o.getAsJsonArray("eye_colour"));
			p.streak = colour(o.getAsJsonArray("streak"));
			p.streaked = new boolean[p.hair.length];
			for (JsonElement e : o.getAsJsonArray("streaked")) p.streaked[e.getAsInt()] = true;
			JsonArray sh = o.getAsJsonArray("shade");
			p.shade = new float[sh.size()];
			for (int i = 0; i < sh.size(); i++) p.shade[i] = sh.get(i).getAsFloat();
			return p;
		}

		private static Mask mask(Function<Identifier, byte[]> res, String f) {
			int[] px = decode(res.apply(MyriadThunder.id("textures/entity/npc_parts/" + f + ".png")));
			if (px == null) throw new IllegalStateException("npc_parts/" + f + ".png is missing or not 64 by 64");
			return Mask.of(px);
		}

		private static int colour(JsonArray a) { return 0xFF000000 | a.get(0).getAsInt() << 16 | a.get(1).getAsInt() << 8 | a.get(2).getAsInt(); }
		private static int[] colours(JsonArray a) {
			int[] r = new int[a.size()];
			for (int i = 0; i < r.length; i++) r[i] = colour(a.get(i).getAsJsonArray());
			return r;
		}
	}

	// the head's six faces on the skin (x, y, w, h) and the box() shading of tools/resources.py: top, bottom, right, front, left, back
	private static final int[][] HEAD = {{8, 0, 8, 8}, {16, 0, 8, 8}, {0, 8, 8, 8}, {8, 8, 8, 8}, {16, 8, 8, 8}, {24, 8, 8, 8}};
	private static final float[] HEAD_K = {1.08f, 0.7f, 0.86f, 1.0f, 0.86f, 0.8f};
	// the arms' boxes on the base layer, where bare forearms and hands show the robe skin's own tone
	private static final int[][] ARMS = {{40, 16, 16, 16}, {32, 48, 16, 16}};

	/**
	 * The composite of a base skin (ARGB, 64 by 64) and a look code, or null when the code cannot be decoded. Pure: no game state.
	 */
	static int[] compose(int[] base, int code, boolean slim, Parts p) {
		int[] L = LookCode.decode(code);
		if (L == null || p == null) return null;
		int[] px = base.clone();
		int tone0 = avg(base, 9 + 13 * 64, 14 + 13 * 64);
		int robe0 = avg(base, 21 + 25 * 64, 26 + 25 * 64), trim0 = avg(base, 20 + 20 * 64, 27 + 20 * 64);
		int tone = p.skin[L[LookCode.SKIN]];
		float sh = p.shade[L[LookCode.SHADE]];
		// the robe: shaded within a few per cent; bare skin on the arms takes the new tone
		for (int y = 16; y < 64; y++) for (int x = 0; x < 64; x++) {
			int i = y * 64 + x, c = px[i];
			if (c >>> 24 == 0) continue;
			float k = inArms(x, y) ? skinLike(c, tone0) : -1;
			px[i] = k > 0 ? scale(tone, k, c >>> 24) : scale(c, sh, c >>> 24);
		}
		// the head repainted in the person's tone (a little grain, as the robes have), the hat layer cleared
		long g = code * 0x9E3779B97F4A7C15L;
		for (int f = 0; f < HEAD.length; f++) {
			int[] r = HEAD[f];
			for (int y = r[1]; y < r[1] + r[3]; y++) for (int x = r[0]; x < r[0] + r[2]; x++) {
				g = g * 6364136223846793005L + 1442695040888963407L;
				float n = 1f + ((int) (g >>> 59) - 16) / 16f * 0.03f;
				px[y * 64 + x] = scale(tone, HEAD_K[f] * n, 255);
			}
		}
		for (int y = 0; y < 16; y++) for (int x = 32; x < 64; x++) px[y * 64 + x] = 0;
		int hair = p.hair[L[LookCode.HAIR]];
		boolean streak = p.streaked[L[LookCode.HAIR]];
		int robe = scale(robe0, sh, 255), trim = scale(trim0, sh, 255);
		for (String key : p.order) {
			int k = index(key, L);
			Mask[] ms = (slim ? p.slim : p.wide).get(key);
			if (k < 0 || ms == null || k >= ms.length || ms[k] == null) continue;
			int tint = switch (p.tint.getOrDefault(key, "robe")) {
				case "skin" -> tone; case "eye" -> p.eye[L[LookCode.EYE_COLOUR]]; case "hair" -> hair; case "trim" -> trim; default -> robe;
			};
			boolean hairy = streak && "hair".equals(p.tint.get(key));
			Mask m = ms[k];
			for (int q = 0; q < m.at.length; q++) {
				int i = m.at[q], c = m.argb[q];
				int r = c >> 16 & 255, gg = c >> 8 & 255, b = c & 255, a = c >>> 24;
				int col;
				if (r == gg && gg == b && r > 0 && r < 255) {
					int t = hairy && ((i % 64) * 3 + (i / 64) * 5) % 7 == 0 ? p.streak : tint;
					col = scale(t, r / 200f, 255);
				} else col = c | 0xFF000000;
				px[i] = over(px[i], col, a);
			}
		}
		return px;
	}

	private static int index(String key, int[] L) {
		for (int k = 0; k < LookCode.KEYS.length; k++) if (LookCode.KEYS[k].equals(key)) return L[k];
		return -1;
	}

	private static boolean inArms(int x, int y) {
		for (int[] r : ARMS) if (x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]) return true;
		return false;
	}

	/** How bright a pixel is against the robe skin's tone when it is that tone (shaded by side and weave), else -1. */
	private static float skinLike(int c, int tone) {
		float kr = (c >> 16 & 255) / (float) Math.max(1, tone >> 16 & 255), kg = (c >> 8 & 255) / (float) Math.max(1, tone >> 8 & 255), kb = (c & 255) / (float) Math.max(1, tone & 255);
		float lo = Math.min(kr, Math.min(kg, kb)), hi = Math.max(kr, Math.max(kg, kb));
		return lo >= 0.72f && hi <= 1.14f && hi - lo <= 0.06f ? (kr + kg + kb) / 3f : -1;
	}

	private static int avg(int[] px, int a, int b) {
		int ca = px[a], cb = px[b];
		return 0xFF000000 | (((ca >> 16 & 255) + (cb >> 16 & 255)) / 2) << 16 | (((ca >> 8 & 255) + (cb >> 8 & 255)) / 2) << 8 | ((ca & 255) + (cb & 255)) / 2;
	}

	private static int scale(int c, float k, int alpha) {
		int f = (int) (k * 256f + 0.5f);
		int r = Math.min(255, ((c >> 16 & 255) * f + 128) >> 8), g = Math.min(255, ((c >> 8 & 255) * f + 128) >> 8), b = Math.min(255, ((c & 255) * f + 128) >> 8);
		return alpha << 24 | r << 16 | g << 8 | b;
	}

	/** Paint col at alpha a over d (straight alpha). */
	private static int over(int d, int col, int a) {
		if (a >= 255) return col | 0xFF000000;
		int da = d >>> 24;
		if (da == 0) return a << 24 | (col & 0xFFFFFF);
		float t = a / 255f;
		int r = Math.round((col >> 16 & 255) * t + (d >> 16 & 255) * (1 - t)), g = Math.round((col >> 8 & 255) * t + (d >> 8 & 255) * (1 - t)), b = Math.round((col & 255) * t + (d & 255) * (1 - t));
		int oa = Math.min(255, Math.round(a + da * (1 - t)));
		return oa << 24 | r << 16 | g << 8 | b;
	}

	/** For LooksTour: compose a code over a base skin without touching the GPU (the pixels of a composite, ARGB). */
	public static int[] preview(Identifier base, int code, boolean slim) {
		Parts p = parts;
		if (p == null) return null;
		int[] px = decode(read(base));
		return px == null ? null : compose(px, code, slim, p);
	}

	/** For LooksTour: the composites cached now, by skin id and code (iteration order: least recently used first). */
	public static int cached() { return CACHE.size(); }

}
