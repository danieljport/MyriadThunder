package com.myriadthunder.client.creature;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

/**
 * 2.5.1.7: one composed look texture on the GPU (design w517 section 3.6 item 5, D-L8). OWNER: WP-L.
 *
 * <p>Copied from LoadingArt.Layer (the route this mod already ships): GpuDevice.createTexture, writeToTexture, one 64 by 64
 * level, clamped, FilterMode.NEAREST (com.mojang.renderpearl.api.textures, checked with javap in 26.3). Render thread only.
 * Freed by TextureManager.release(id), which removes it and closes it (AbstractTexture.close releases the texture and view).
 */
public final class LookTexture extends AbstractTexture {
	public static final int SIZE = 64;

	/** Uploads the pixels (ARGB ints, 64 by 64) at once; call on the render thread. */
	public LookTexture(String label, int[] argb) {
		if (argb.length != SIZE * SIZE) throw new IllegalArgumentException("a look is 64 by 64");
		ByteBuffer buf = MemoryUtil.memAlloc(SIZE * SIZE * 4);
		try {
			for (int i = 0; i < argb.length; i++) {
				int c = argb[i];
				// RGBA bytes in memory, as LoadingArt writes them (r | g << 8 | b << 16 | a << 24, little-endian)
				MemoryUtil.memPutInt(MemoryUtil.memAddress(buf) + i * 4L, (c >> 16 & 255) | (c >> 8 & 255) << 8 | (c & 255) << 16 | (c >>> 24) << 24);
			}
			GpuDevice device = RenderSystem.getDevice();
			this.texture = device.createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, SIZE, SIZE, 1, 1);
			this.textureView = device.createTextureView(this.texture);
			device.createCommandEncoder().writeToTexture(this.texture, buf, 0, 0, 0, 0, SIZE, SIZE);
			this.sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.NEAREST, FilterMode.NEAREST, false);
		} finally {
			MemoryUtil.memFree(buf);
		}
	}
}
