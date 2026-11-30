package com.myriadthunder.client.fx;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;

/** One sprite particle with a motion mode. The sprites are drawn glowing and are shown full bright, so they read as light. */
public class ElementParticle extends SingleQuadParticle {
	public enum Mode {
		/** drifts upward and thins out: auras */
		AURA,
		/** stays where it is, grows and thins out: impacts and combo bursts */
		BURST,
		/** turns on the spot while it lasts: the Taiji swirl, sea swirl and soul halo */
		SPIN,
		/** jitters: qi deviation */
		JITTER
	}

	private final SpriteSet sprites;
	private final Mode mode;
	private final float size;

	public ElementParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites, Mode mode, float size, int life) {
		super(level, x, y, z, xa, ya, za, sprites.first());
		this.sprites = sprites;
		this.mode = mode;
		this.size = size;
		this.lifetime = life + random.nextInt(Math.max(1, life / 4));
		this.hasPhysics = false;
		this.quadSize = size;
		this.friction = 0.92f;
		this.gravity = 0f;
		this.xd = xa; this.yd = ya; this.zd = za;
		if (mode == Mode.AURA) { this.yd = 0.015 + random.nextDouble() * 0.015; this.xd = (random.nextDouble() - 0.5) * 0.01; this.zd = (random.nextDouble() - 0.5) * 0.01; }
		if (mode == Mode.BURST) { this.xd *= 0.2; this.yd *= 0.2; this.zd *= 0.2; }
		this.roll = this.oRoll = mode == Mode.SPIN ? 0f : (random.nextFloat() - 0.5f) * 0.6f;
		setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		if (removed) return;
		setSpriteFromAge(sprites);
		float t = (float) age / (float) lifetime;
		this.oRoll = this.roll;
		switch (mode) {
			case SPIN -> this.roll += 0.12f;
			case JITTER -> { this.xd += (random.nextDouble() - 0.5) * 0.02; this.zd += (random.nextDouble() - 0.5) * 0.02; this.roll += (random.nextFloat() - 0.5f) * 0.2f; }
			default -> {}
		}
		// fade in over the first fifth, out over the last half
		setAlpha(t < 0.2f ? t / 0.2f : t > 0.5f ? Math.max(0f, 1f - (t - 0.5f) / 0.5f) : 1f);
	}

	@Override
	public float getQuadSize(float partial) {
		float t = Math.min(1f, ((float) age + partial) / (float) lifetime);
		return switch (mode) {
			case BURST -> size * (0.5f + 0.9f * t);
			case AURA -> size * (0.8f + 0.4f * (float) Math.sin(t * Math.PI));
			default -> size;
		};
	}

	@Override
	public Layer getLayer() { return Layer.TRANSLUCENT; }

	@Override
	protected int getLightCoords(float partial) { return 15728880; }
}
