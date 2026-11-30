package com.myriadthunder.creature;

import com.myriadthunder.MyriadThunder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The region masters and the heart demon as Minecraft creatures. Their models and textures are
 * generated from the game's art by tools/creatures (see assets/myriadthunder/creatures).
 */
public final class Creatures {
	private Creatures() {}

	/** One region master. Sizes are the hitbox in blocks; the model itself may reach further. */
	public enum Kind {
		CRIMSON_SERPENT("crimson_serpent", 1, 1.8f, 3.0f, 0.27, false,
			SoundEvents.CAT_HISS_BABY.value(), SoundEvents.ZOGLIN_HURT, SoundEvents.ZOGLIN_DEATH, 0.55f),
		JADEWING_ROC("jadewing_roc", 2, 1.6f, 2.6f, 0.32, false,
			SoundEvents.PHANTOM_AMBIENT, SoundEvents.PHANTOM_HURT, SoundEvents.PHANTOM_DEATH, 0.7f),
		FLAMECROWN_LION("flamecrown_lion", 3, 1.9f, 2.2f, 0.33, true,
			SoundEvents.RAVAGER_AMBIENT, SoundEvents.RAVAGER_HURT, SoundEvents.RAVAGER_DEATH, 1.1f),
		THUNDER_QILIN("thunder_qilin", 4, 1.6f, 2.8f, 0.34, false,
			SoundEvents.HORSE_ANGRY, SoundEvents.HORSE_HURT, SoundEvents.HORSE_DEATH, 0.6f),
		GLACIER_KUN("glacier_kun", 5, 2.4f, 2.6f, 0.27, false,
			SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, SoundEvents.ELDER_GUARDIAN_HURT_LAND, SoundEvents.ELDER_GUARDIAN_DEATH_LAND, 0.8f),
		FOUR_AXIS_TITAN("four_axis_titan", 6, 2.2f, 3.2f, 0.25, false,
			SoundEvents.WARDEN_AMBIENT, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH, 0.7f),
		STORM_PHOENIX("storm_phoenix", 7, 1.6f, 2.8f, 0.32, true,
			SoundEvents.BLAZE_AMBIENT, SoundEvents.BLAZE_HURT, SoundEvents.BLAZE_DEATH, 1.3f),
		STAR_DEVOURING_TOAD("star_devouring_toad", 8, 3.0f, 2.2f, 0.27, false,
			SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH, 0.45f),
		ABYSSAL_DEVIL_LORD("abyssal_devil_lord", 9, 1.4f, 3.6f, 0.30, true,
			SoundEvents.WITHER_SKELETON_AMBIENT, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_DEATH, 0.6f),
		WILL_OF_HEAVEN("will_of_heaven", 10, 1.6f, 3.6f, 0.27, true,
			SoundEvents.BEACON_AMBIENT, SoundEvents.EVOKER_HURT, SoundEvents.BEACON_DEACTIVATE, 0.8f);

		public final String id;
		public final int tier;
		public final float width, height;
		public final double speed;
		public final boolean fireImmune;
		public final SoundEvent ambient, hurt, death;
		public final float pitch;

		Kind(String id, int tier, float width, float height, double speed, boolean fireImmune, SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {
			this.id = id; this.tier = tier; this.width = width; this.height = height; this.speed = speed; this.fireImmune = fireImmune;
			this.ambient = ambient; this.hurt = hurt; this.death = death; this.pitch = pitch;
		}

		public String entityId() { return MyriadThunder.MOD_ID + ":" + id; }

		/** Ambient particles around the creature, spawned on the client. */
		public ParticleOptions particle(int pick) {
			return switch (this) {
				case CRIMSON_SERPENT -> pick == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.CRIMSON_SPORE;
				case JADEWING_ROC -> pick == 0 ? ParticleTypes.SMALL_GUST : new DustParticleOptions(0x7fe0b8, 1.2f);
				case FLAMECROWN_LION -> pick == 0 ? ParticleTypes.FLAME : ParticleTypes.LAVA;
				case THUNDER_QILIN -> pick == 0 ? ParticleTypes.ELECTRIC_SPARK : new DustParticleOptions(0xa493ff, 1.0f);
				case GLACIER_KUN -> pick == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.WHITE_ASH;
				case FOUR_AXIS_TITAN -> pick == 0 ? ParticleTypes.ENCHANT : new DustParticleOptions(0xffd06b, 1.3f);
				case STORM_PHOENIX -> pick == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.FLAME;
				case STAR_DEVOURING_TOAD -> pick == 0 ? ParticleTypes.PORTAL : ParticleTypes.END_ROD;
				case ABYSSAL_DEVIL_LORD -> pick == 0 ? new DustParticleOptions(0xdc1a20, 1.6f) : ParticleTypes.LARGE_SMOKE;
				case WILL_OF_HEAVEN -> pick == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK;
			};
		}
	}

	private static final Map<Kind, EntityType<MasterBeast>> TYPES = new EnumMap<>(Kind.class);
	private static final Map<EntityType<?>, Kind> KINDS = new IdentityHashMap<>();
	public static EntityType<HeartDemon> HEART_DEMON;
	public static EntityType<Npc> NPC;
	public static EntityType<Seat> SEAT;

	public static EntityType<MasterBeast> type(Kind k) { return TYPES.get(k); }
	public static Kind kindOf(EntityType<?> t) { return KINDS.get(t); }

	public static void init() {
		for (Kind k : Kind.values()) {
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, MyriadThunder.id(k.id));
			EntityType.Builder<MasterBeast> b = EntityType.Builder.<MasterBeast>of(MasterBeast::new, MobCategory.MONSTER)
				.sized(k.width, k.height).clientTrackingRange(10).noLootTable();
			if (k.fireImmune) b = b.fireImmune();
			EntityType<MasterBeast> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, b.build(key));
			TYPES.put(k, type);
			KINDS.put(type, k);
			FabricDefaultAttributeRegistry.register(type, attributes(k));
		}
		npc();
		ResourceKey<EntityType<?>> seat = ResourceKey.create(Registries.ENTITY_TYPE, MyriadThunder.id("seat"));
		SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, seat,
			EntityType.Builder.<Seat>of(Seat::new, MobCategory.MISC).sized(0.4f, 0.1f).noSummon().clientTrackingRange(8).noLootTable().build(seat));
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, MyriadThunder.id("heart_demon"));
		HEART_DEMON = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
			EntityType.Builder.<HeartDemon>of(HeartDemon::new, MobCategory.MONSTER).sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10).noLootTable().build(key));
		FabricDefaultAttributeRegistry.register(HEART_DEMON, Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.MOVEMENT_SPEED, 0.32)
			.add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.4));
	}

	static void npc() {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, MyriadThunder.id("cultivator"));
		NPC = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
			EntityType.Builder.<Npc>of(Npc::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).vehicleAttachment(net.minecraft.world.entity.Avatar.DEFAULT_VEHICLE_ATTACHMENT).clientTrackingRange(8).noLootTable().build(key));
		FabricDefaultAttributeRegistry.register(NPC, net.minecraft.world.entity.PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 100).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.3));
	}

	/** Base numbers for a creature met outside a gate (for example from /summon); gates set their own. */
	static AttributeSupplier.Builder attributes(Kind k) {
		return Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 120 + 40 * k.tier)
			.add(Attributes.ATTACK_DAMAGE, 6 + 2 * k.tier)
			.add(Attributes.ARMOR, 4 + k.tier)
			.add(Attributes.MOVEMENT_SPEED, k.speed)
			.add(Attributes.FOLLOW_RANGE, 40)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
			.add(Attributes.STEP_HEIGHT, 1.25);
	}
}
