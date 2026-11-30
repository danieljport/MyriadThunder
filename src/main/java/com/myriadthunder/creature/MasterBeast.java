package com.myriadthunder.creature;

import com.myriadthunder.Gates;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A region master in its own body: one class, one entity type per master. */
public class MasterBeast extends Monster {
	public static final String GATE_TAG = "myriadthunder_gate";
	private int orphanTicks;

	public MasterBeast(EntityType<? extends MasterBeast> type, Level level) {
		super(type, level);
		this.xpReward = 0;
	}

	public Creatures.Kind kind() {
		Creatures.Kind k = Creatures.kindOf(getType());
		return k == null ? Creatures.Kind.CRIMSON_SERPENT : k;
	}

	/** A beast kept in a sect's pens. */
	public static final String SECT_TAG = "myriadthunder_sectbeast";

	@Override
	public void setTarget(net.minecraft.world.entity.LivingEntity target) {
		if (target != null && !level().isClientSide() && entityTags().contains(SECT_TAG) && !com.myriadthunder.world.SectLife.beastMayTarget(this, target)) target = null;
		super.setTarget(target);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0f));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() && isAlive()) {
			Creatures.Kind k = kind();
			int pick = random.nextInt(3) == 0 ? 1 : 0;
			if (random.nextFloat() < (pick == 0 ? 0.45f : 0.2f)) {
				ParticleOptions p = k.particle(pick);
				double w = getBbWidth() * 0.7;
				double x = getRandomX(w), y = getY() + random.nextDouble() * getBbHeight(), z = getRandomZ(w);
				if (p == ParticleTypes.PORTAL || p == ParticleTypes.ENCHANT) {
					// drawn toward the creature: start them out in the air around it
					level().addParticle(p, getX(), getY() + getBbHeight() * 0.45, getZ(), (random.nextDouble() - 0.5) * 3, random.nextDouble() * 1.5, (random.nextDouble() - 0.5) * 3);
				} else {
					level().addParticle(p, x, y, z, 0, 0.02, 0);
				}
			}
		}
	}

	@Override
	public void tick() {
		super.tick();
		// a master called by a gate leaves when its gate is gone (for example after a restart)
		if (!level().isClientSide() && entityTags().contains(GATE_TAG) && !isDeadOrDying()) {
			if (Gates.sessionOfMob(this) == null) {
				if (++orphanTicks > 40) {
					if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.POOF, getX(), getY() + getBbHeight() / 2, getZ(), 30, getBbWidth() / 2, getBbHeight() / 2, getBbWidth() / 2, 0.02);
					discard();
				}
			} else orphanTicks = 0;
		}
	}

	@Override protected SoundEvent getAmbientSound() { return kind().ambient; }
	@Override protected SoundEvent getHurtSound(DamageSource source) { return kind().hurt; }
	@Override protected SoundEvent getDeathSound() { return kind().death; }
	@Override protected float getSoundVolume() { return 1.6f; }
	@Override public float getVoicePitch() { return kind().pitch * (0.9f + random.nextFloat() * 0.2f); }
	@Override public int getAmbientSoundInterval() { return 160; }

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) { return false; }

	@Override
	public boolean removeWhenFarAway(double distSqr) { return false; }
}
