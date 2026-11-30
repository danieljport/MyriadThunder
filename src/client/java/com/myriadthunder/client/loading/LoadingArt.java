package com.myriadthunder.client.loading;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The pictures behind the loading animation, and the settings that say where it shows.
 *
 * The art ships as JPEG colour plus a grey PNG for alpha (a 4K layer is about 1 MB that way), outside the game's own
 * texture folders, because it must be on screen before the first resource load has finished. It is decoded on a
 * worker thread with stb, given a short mip chain, and handed to the graphics device on the render thread.
 * Nothing here is reloaded with resource packs.
 */
public final class LoadingArt {
	private LoadingArt() {}

	static final Logger LOG = LoggerFactory.getLogger("myriadthunder/loading");
	private static final String DIR = "/assets/myriadthunder/loading/";

	/** Settings, read once from config/myriadthunder-loading.json (written with these defaults when missing). */
	public static final class Config {
		/** Show the animation while the game starts and while resource packs reload. */
		public boolean startup = true;
		/** Show it while a world loads. */
		public boolean world = true;
		/** Use it behind the title screen and the other menus, in place of the turning panorama. */
		public boolean menus = true;
		/** Show a line of cultivation lore under the bar while a world loads. */
		public boolean tips = true;
		/** "auto" (4K art on screens taller than 1200 pixels, half size otherwise), "full" or "half". */
		public String quality = "auto";
		/** The seated cultivator: "random", "male", "female" or "none". */
		public String figure = "random";
	}

	private static Config config;

	public static Config config() {
		if (config == null) config = readConfig();
		return config;
	}

	private static Config readConfig() {
		Config c = new Config();
		Gson gson = new GsonBuilder().setPrettyPrinting().create();
		try {
			Path p = FabricLoader.getInstance().getConfigDir().resolve("myriadthunder-loading.json");
			if (Files.exists(p)) {
				Config read = gson.fromJson(Files.readString(p), Config.class);
				if (read != null) c = read;
				if (c.quality == null) c.quality = "auto";
				if (c.figure == null) c.figure = "random";
			} else {
				Files.createDirectories(p.getParent());
				Files.writeString(p, gson.toJson(c));
			}
		} catch (Exception e) {
			LOG.warn("Could not read myriadthunder-loading.json, using the defaults", e);
			c = new Config();
		}
		// for tests: MT_LOADING=off, MT_LOADING_QUALITY=full|half, MT_LOADING_FIGURE=male|female|none
		String off = System.getenv("MT_LOADING");
		if ("off".equals(off)) { c.startup = false; c.world = false; c.menus = false; }
		String q = System.getenv("MT_LOADING_QUALITY");
		if (q != null) c.quality = q;
		String f = System.getenv("MT_LOADING_FIGURE");
		if (f != null) c.figure = f;
		return c;
	}

	// ------------------------------------------------------------------ the pictures

	/** name, colour file, alpha file (or null), whether it tiles sideways, whether it is one of the big scene layers */
	private record Source(String name, String colour, String alpha, boolean repeat, boolean big) {}

	private static final Source[] SOURCES = {
		new Source("calm", "bg_calm.jpg", null, false, true),
		new Source("strike", "bg_strike.jpg", null, false, true),
		new Source("fg", "fg.jpg", "fg_a.png", false, true),
		new Source("cultivator_m", "cultivator_m.jpg", "cultivator_m_a.png", false, false),
		new Source("cultivator_f", "cultivator_f.jpg", "cultivator_f_a.png", false, false),
		new Source("fog_a", null, "fog_a.png", true, false),
		new Source("fog_b", null, "fog_b.png", true, false),
		new Source("glow", null, "glow.png", false, false),
		new Source("mote", null, "mote.png", false, false),
		new Source("vignette", null, "vignette.png", false, false),
		new Source("leaf", "leaf.png", null, false, false),
		new Source("bolt_a", "bolt_a.png", null, false, false),
		new Source("bolt_b", "bolt_b.png", null, false, false),
		new Source("title", "title.png", null, false, false),
	};

	public static Identifier id(String name) { return Identifier.fromNamespaceAndPath("myriadthunder", "loading/" + name); }

	/** Decoded pixels waiting for the render thread: RGBA, one buffer per mip level. */
	private static final class Pending {
		final Source src; final List<ByteBuffer> mips = new ArrayList<>(); final List<int[]> sizes = new ArrayList<>();
		Pending(Source src) { this.src = src; }
		void free() { for (ByteBuffer b : mips) MemoryUtil.memFree(b); mips.clear(); }
	}

	private static final class Layer extends AbstractTexture {
		Layer(Pending p) {
			GpuDevice device = RenderSystem.getDevice();
			int[] s0 = p.sizes.getFirst();
			String label = "myriadthunder loading " + p.src.name;
			this.texture = device.createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, s0[0], s0[1], 1, p.mips.size());
			this.textureView = device.createTextureView(this.texture);
			for (int i = 0; i < p.mips.size(); i++) {
				int[] s = p.sizes.get(i);
				device.createCommandEncoder().writeToTexture(this.texture, p.mips.get(i), i, 0, 0, 0, s[0], s[1]);
			}
			AddressMode mode = p.src.repeat ? AddressMode.REPEAT : AddressMode.CLAMP_TO_EDGE;
			this.sampler = RenderSystem.getSamplerCache().getSampler(mode, mode, FilterMode.LINEAR, FilterMode.LINEAR, p.mips.size() > 1);
		}
	}

	private enum State { IDLE, DECODING, DECODED, READY, FAILED }

	private static volatile State state = State.IDLE;
	private static volatile List<Pending> pending;
	private static final Map<String, float[]> ASPECT = new HashMap<>();

	/** False once the art has failed to load: callers then leave the game's own screens alone. */
	public static boolean usable() { return state != State.FAILED; }

	/** For tests and logs: idle, decoding, decoded, ready or failed. */
	public static String stateName() { return state.name().toLowerCase(java.util.Locale.ROOT); }

	/** Width over height of a picture (known once ready). */
	static float aspect(String name) { float[] a = ASPECT.get(name); return a == null ? 1f : a[0]; }

	/**
	 * Call from the render thread before drawing. Starts the decode on first use, uploads when it is done, and says
	 * whether the pictures can be drawn this frame.
	 */
	public static boolean ready() {
		switch (state) {
			case READY: return true;
			case FAILED, DECODING: return false;
			case IDLE: {
				state = State.DECODING;
				final boolean half = half();
				Thread t = new Thread(() -> decodeAll(half), "Myriad Thunder loading art");
				t.setDaemon(true);
				t.setPriority(Thread.NORM_PRIORITY - 1);
				t.start();
				return false;
			}
			case DECODED: {
				List<Pending> list = pending;
				pending = null;
				try {
					long t0 = System.nanoTime();
					for (Pending p : list) {
						Minecraft.getInstance().getTextureManager().register(id(p.src.name), new Layer(p));
						int[] s = p.sizes.getFirst();
						ASPECT.put(p.src.name, new float[] {s[0] / (float) s[1]});
					}
					state = State.READY;
					LOG.info("Loading art ready: {} pictures, largest {}x{}, uploaded in {} ms", list.size(), list.getFirst().sizes.getFirst()[0], list.getFirst().sizes.getFirst()[1], (System.nanoTime() - t0) / 1_000_000);
				} catch (Throwable e) {
					LOG.error("Could not upload the loading art; the game's own loading screens stay", e);
					state = State.FAILED;
				} finally {
					for (Pending p : list) p.free();
				}
				return state == State.READY;
			}
			default: return false;
		}
	}

	private static boolean half() {
		String q = config().quality;
		if ("full".equals(q)) return false;
		if ("half".equals(q)) return true;
		try {
			Monitor m = Minecraft.getInstance().getWindow().findBestMonitor();
			if (m != null) return m.currentMode().getHeight() <= 1200;
		} catch (Throwable ignored) {}
		return false;
	}

	private static void decodeAll(boolean half) {
		List<Pending> out = new ArrayList<>();
		try {
			long t0 = System.nanoTime();
			for (Source s : SOURCES) out.add(decode(s, half));
			LOG.info("Loading art decoded in {} ms ({})", (System.nanoTime() - t0) / 1_000_000, half ? "half size" : "full size");
			pending = out;
			state = State.DECODED;
		} catch (Throwable e) {
			LOG.error("Could not decode the loading art; the game's own loading screens stay", e);
			for (Pending p : out) p.free();
			state = State.FAILED;
		}
	}

	private static ByteBuffer resource(String file) throws Exception {
		try (InputStream in = LoadingArt.class.getResourceAsStream(DIR + file)) {
			if (in == null) throw new IllegalStateException("missing " + DIR + file);
			byte[] bytes = in.readAllBytes();
			ByteBuffer b = MemoryUtil.memAlloc(bytes.length);
			b.put(bytes).flip();
			return b;
		}
	}

	/** Decode one file with stb into a buffer of our own (channels: 4 for colour, 1 for a grey alpha file). */
	private static ByteBuffer stb(String file, int channels, int[] size) throws Exception {
		ByteBuffer raw = resource(file);
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), c = stack.mallocInt(1);
			ByteBuffer px = STBImage.stbi_load_from_memory(raw, w, h, c, channels);
			if (px == null) throw new IllegalStateException(file + ": " + STBImage.stbi_failure_reason());
			try {
				ByteBuffer copy = MemoryUtil.memAlloc(px.remaining());
				MemoryUtil.memCopy(px, copy);
				size[0] = w.get(0); size[1] = h.get(0);
				return copy;
			} finally {
				STBImage.stbi_image_free(px);
			}
		} finally {
			MemoryUtil.memFree(raw);
		}
	}

	private static Pending decode(Source s, boolean half) throws Exception {
		int[] size = new int[2];
		ByteBuffer rgba;
		if (s.colour != null) {
			rgba = stb(s.colour, 4, size);
			if (s.alpha != null) {
				int[] as = new int[2];
				ByteBuffer a = stb(s.alpha, 1, as);
				try {
					if (as[0] != size[0] || as[1] != size[1]) throw new IllegalStateException(s.alpha + " does not match " + s.colour);
					long dst = MemoryUtil.memAddress(rgba) + 3, src = MemoryUtil.memAddress(a);
					for (long i = 0, n = (long) size[0] * size[1]; i < n; i++) MemoryUtil.memPutByte(dst + i * 4, MemoryUtil.memGetByte(src + i));
				} finally {
					MemoryUtil.memFree(a);
				}
			}
		} else {
			// alpha only: white, with the grey file as alpha
			ByteBuffer a = stb(s.alpha, 1, size);
			try {
				rgba = MemoryUtil.memAlloc(size[0] * size[1] * 4);
				long dst = MemoryUtil.memAddress(rgba), src = MemoryUtil.memAddress(a);
				for (long i = 0, n = (long) size[0] * size[1]; i < n; i++) MemoryUtil.memPutInt(dst + i * 4, 0x00FFFFFF | (MemoryUtil.memGetByte(src + i) & 255) << 24);
			} finally {
				MemoryUtil.memFree(a);
			}
		}
		Pending p = new Pending(s);
		int w = size[0], h = size[1];
		if (half && s.big) {
			ByteBuffer small = halve(rgba, w, h);
			MemoryUtil.memFree(rgba);
			rgba = small; w /= 2; h /= 2;
		}
		p.mips.add(rgba); p.sizes.add(new int[] {w, h});
		// a short mip chain keeps the art calm when the window is smaller than the picture
		for (int level = 1; level < 4 && w >= 128 && h >= 128; level++) {
			ByteBuffer next = halve(p.mips.getLast(), w, h);
			w /= 2; h /= 2;
			p.mips.add(next); p.sizes.add(new int[] {w, h});
		}
		return p;
	}

	/** Box filter to half size, weighting colour by alpha so clear pixels do not darken the edges. */
	private static ByteBuffer halve(ByteBuffer src, int w, int h) {
		int nw = w / 2, nh = h / 2;
		ByteBuffer out = MemoryUtil.memAlloc(nw * nh * 4);
		long s = MemoryUtil.memAddress(src), d = MemoryUtil.memAddress(out);
		long row = (long) w * 4;
		for (int y = 0; y < nh; y++) {
			long a0 = s + (long) (y * 2) * row, a1 = a0 + row, o = d + (long) y * nw * 4;
			for (int x = 0; x < nw; x++) {
				int p0 = MemoryUtil.memGetInt(a0 + x * 8L), p1 = MemoryUtil.memGetInt(a0 + x * 8L + 4), p2 = MemoryUtil.memGetInt(a1 + x * 8L), p3 = MemoryUtil.memGetInt(a1 + x * 8L + 4);
				int al0 = p0 >>> 24, al1 = p1 >>> 24, al2 = p2 >>> 24, al3 = p3 >>> 24;
				int as = al0 + al1 + al2 + al3;
				int r, g, b;
				if (as == 0 || as == 1020) {
					r = ((p0 & 255) + (p1 & 255) + (p2 & 255) + (p3 & 255) + 2) >> 2;
					g = ((p0 >> 8 & 255) + (p1 >> 8 & 255) + (p2 >> 8 & 255) + (p3 >> 8 & 255) + 2) >> 2;
					b = ((p0 >> 16 & 255) + (p1 >> 16 & 255) + (p2 >> 16 & 255) + (p3 >> 16 & 255) + 2) >> 2;
				} else {
					r = ((p0 & 255) * al0 + (p1 & 255) * al1 + (p2 & 255) * al2 + (p3 & 255) * al3) / as;
					g = ((p0 >> 8 & 255) * al0 + (p1 >> 8 & 255) * al1 + (p2 >> 8 & 255) * al2 + (p3 >> 8 & 255) * al3) / as;
					b = ((p0 >> 16 & 255) * al0 + (p1 >> 16 & 255) * al1 + (p2 >> 16 & 255) * al2 + (p3 >> 16 & 255) * al3) / as;
				}
				MemoryUtil.memPutInt(o + x * 4L, r | g << 8 | b << 16 | ((as + 2) >> 2) << 24);
			}
		}
		return out;
	}
}
