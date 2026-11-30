package com.myriadthunder;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.LinkedHashMap;
import java.util.Map;

/** Particle types of v6: an aura and an impact per element, five combo bursts, the Taiji swirl and the qi, sea and soul effects. Textures and json come from tools/v6. */
public final class V6Particles {
	private V6Particles() {}

	public static final String[] ELEMENTS = {"metal", "wood", "water", "fire", "earth", "lightning", "wind", "ice"};
	public static final String[] COMBOS = {"wildfire", "magma", "ironmountain", "mercury", "springrain"};
	/** id (without the myriadthunder: prefix) to type, in registration order. */
	public static final Map<String, SimpleParticleType> TYPES = new LinkedHashMap<>();

	static void init() {
		for (String e : ELEMENTS) { add("fx_" + e + "_aura"); add("fx_" + e + "_impact"); }
		for (String c : COMBOS) add("fx_combo_" + c);
		add("fx_taiji");
		add("fx_qi_deviation");
		add("fx_sea_swirl");
		add("fx_soul_halo");
	}

	private static void add(String id) {
		TYPES.put(id, Registry.register(BuiltInRegistries.PARTICLE_TYPE, MyriadThunder.id(id), FabricParticleTypes.simple()));
	}

	public static SimpleParticleType get(String id) { return TYPES.get(id); }
}
