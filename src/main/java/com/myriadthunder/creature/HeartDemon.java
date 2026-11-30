package com.myriadthunder.creature;

import com.myriadthunder.Gates;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
import java.util.UUID;

/** The heart demon: a dark mirror of the cultivator who faces it, wearing their own face. */
public class HeartDemon extends Monster {
	private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> OWNER =
		SynchedEntityData.defineId(HeartDemon.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
	private int orphanTicks;

	public HeartDemon(EntityType<? extends HeartDemon> type, Level level) {
		super(type, level);
		this.xpReward = 0;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(OWNER, Optional.empty());
	}

	public void setOwner(LivingEntity owner) {
		entityData.set(OWNER, Optional.ofNullable(EntityReference.of(owner)));
	}

	/** The player this demon mirrors, or null. */
	public UUID ownerId() {
		return entityData.get(OWNER).map(EntityReference::getUUID).orElse(null);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		UUID id = ownerId();
		if (id != null) output.store("Mirror", UUIDUtil.CODEC, id);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		input.read("Mirror", UUIDUtil.CODEC).ifPresent(id -> entityData.set(OWNER, Optional.of(EntityReference.of(id))));
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0f));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() && isAlive() && random.nextFloat() < 0.3f) {
			// black ink bleeding off its edges, as in the game's heart-demon art (outside the body, so the face stays clear)
			double a = random.nextDouble() * Math.PI * 2, r = getBbWidth() * (0.6 + random.nextDouble() * 0.3);
			level().addParticle(random.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SQUID_INK,
				getX() + Math.cos(a) * r, getY() + random.nextDouble() * getBbHeight() * 0.9, getZ() + Math.sin(a) * r, 0, 0.01, 0);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && entityTags().contains(MasterBeast.GATE_TAG) && !isDeadOrDying()) {
			if (Gates.sessionOfMob(this) == null) {
				if (++orphanTicks > 40) {
					if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 40, 0.4, 0.8, 0.4, 0.05);
					discard();
				}
			} else orphanTicks = 0;
		}
	}

	@Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_HEARTBEAT; }
	@Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
	@Override protected SoundEvent getDeathSound() { return SoundEvents.SOUL_ESCAPE.value(); }
	@Override public float getVoicePitch() { return 0.6f + random.nextFloat() * 0.1f; }
	@Override public int getAmbientSoundInterval() { return 60; }
	@Override public boolean removeWhenFarAway(double distSqr) { return false; }
}
