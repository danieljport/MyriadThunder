package com.myriadthunder.client.fx;

import com.myriadthunder.V6Particles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.Map;

/** Client side of the v6 registrations (second client entrypoint, so the Opus thread's client class stays untouched). */
public final class V6ClientInit implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		for (Map.Entry<String, SimpleParticleType> e : V6Particles.TYPES.entrySet()) {
			String id = e.getKey();
			ElementParticle.Mode mode = id.endsWith("_aura") ? ElementParticle.Mode.AURA
				: id.equals("fx_taiji") || id.equals("fx_sea_swirl") || id.equals("fx_soul_halo") ? ElementParticle.Mode.SPIN
				: id.equals("fx_qi_deviation") ? ElementParticle.Mode.JITTER : ElementParticle.Mode.BURST;
			boolean big = id.startsWith("fx_combo_") || mode == ElementParticle.Mode.SPIN;
			float size = big ? 0.45f : mode == ElementParticle.Mode.AURA ? 0.14f : 0.3f;
			int life = mode == ElementParticle.Mode.AURA ? 28 : mode == ElementParticle.Mode.SPIN ? 40 : 14;
			ParticleProviderRegistry.getInstance().register(e.getValue(),
				(ParticleProviderRegistry.PendingParticleProvider<SimpleParticleType>) sprites ->
					(opts, level, x, y, z, xa, ya, za, random) -> new ElementParticle(level, x, y, z, xa, ya, za, sprites, mode, size, life));
		}
	}
}
