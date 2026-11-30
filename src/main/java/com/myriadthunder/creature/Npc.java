package com.myriadthunder.creature;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import com.myriadthunder.world.Schedule;
import com.myriadthunder.world.SectRoutine;
import com.myriadthunder.world.People;
import com.myriadthunder.world.Rivals;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.Walk;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A cultivator who is not a player: a sect's disciples and elders, a family's members, a town's guards and
 * traders. Who they are lives in the world's roster; this body only plays them while someone is near, and is
 * never saved with the world.
 */
public class Npc extends PathfinderMob {
	private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(Npc.class, EntityDataSerializers.STRING);
	/** 2.5.1.7: the look code (world/Looks, core/LookCode) the client composes over the skin; 0 = none. Never saved (bodies are not). */
	private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Npc.class, EntityDataSerializers.INT);

	public String site = "";
	public int member = -1;
	public double tau;
	public boolean temp;                 // a sparring partner, puppet or phantom: no roster entry behind it
	public BlockPos home, post;
	public int homeR = 6, postR = 2;
	/** Where a lesson has placed them for its length (SectLessons), or null. */
	public BlockPos stage;
	private int anchorAge = 999;
	/** A rival disciple (2.4.5): its sect, the sect it was sent against, whether it came in a sect war. No roster entry. */
	public String rival, against;
	public boolean war, fleeing;
	public boolean lurking;              // 2.4.57: a spy not yet found, who sets on no one
	public String visitor;               // 2.4.57: a visiting elder, of this sect
	public long lifeEnd, fledAt;
	public java.util.UUID escort;        // 2.4.17: a merchant escorted on a mission, by the player escorting them
	private Boolean fightsUndead;

	public Npc(EntityType<? extends Npc> type, Level level) {
		super(type, level);
		this.xpReward = 0;
		this.getNavigation().setCanFloat(true);
		this.getNavigation().setCanOpenDoors(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SKIN, "townsman_0_m");
		builder.define(LOOK, 0);
	}

	public void setSkin(String s) { entityData.set(SKIN, s); }
	public String skin() { return entityData.get(SKIN); }
	public void setLook(int code) { entityData.set(LOOK, code); }
	public int look() { return entityData.get(LOOK); }

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
		this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.004f));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0f));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (t, lv) -> rival != null && !fleeing && !lurking && Rivals.foe(this, t)));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, (t, lv) -> !fleeing && t.typeHolder().is(EntityTypeTags.UNDEAD) && fightsUndead()));
	}

	/** Whether this body stands on the cultivation ladder (a roster member or a rival disciple), so realms decide its fights. */
	public boolean cultivator() { return !temp || rival != null; }

	/** Sects, camps and guards will not suffer the walking dead: they go after any undead in sight. */
	boolean fightsUndead() {
		if (rival != null) return true;
		if (temp) return false;
		if (fightsUndead == null) {
			var s = People.siteOf(this);
			var m = People.memberOf(this);
			if (s == null || m == null) return false;
			fightsUndead = SectLife.fights(s, m, 0);
		}
		return fightsUndead;
	}

	/** Keep to the post by day and home by night; if dragged far off, step back through the air. */
	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (rival != null) { Rivals.step(this, level); return; }
		if (escort != null) { com.myriadthunder.world.Missions.merchantStep(this, level); return; }
		if (temp || home == null || ++anchorAge < 100) return;
		anchorAge = random.nextInt(20);
		long t = level.getOverworldClockTime() % 24000L;
		boolean day = t < 12500;
		// 2.4.12: a sect member keeps the sect's day (SectRoutine); a lesson's place comes first; others keep post and home
		SectRoutine.Place pl = stage == null ? SectRoutine.place(People.siteOf(this), People.memberOf(this), home, post, postR, level.getOverworldClockTime()) : null;
		BlockPos a = stage != null ? stage : pl != null ? pl.at() : day && post != null ? post : home;
		int ar = stage != null ? 1 : pl != null ? pl.r() : day && post != null ? postR : homeR;
		setHomeTo(a, ar);
		act = pl == null ? null : pl.act();
		boolean bed = act == Schedule.Act.SLEEP && getTarget() == null && a.distSqr(blockPosition()) <= 9;
		// 2.4.18: a listener at their own cushion sits on it for the lecture, and stands when it ends or a fight comes
		boolean sit = act == Schedule.Act.LECTURE && pl != null && pl.r() == 1 && getTarget() == null && a.distSqr(blockPosition()) <= 2;
		if (sit && !isPassenger()) Seat.sit(this, level, a);
		else if (!sit && getVehicle() instanceof Seat) stopRiding();
		if (bed && !isSleeping()) lieDown(level, a);
		else if (!bed && isSleeping()) stopSleeping();
		// 2.4.18: a far place is walked to in legs along the sect's paths, not snapped to (Walk)
		if (getTarget() == null && !isSleeping() && a.distSqr(blockPosition()) > Walk.FAR * Walk.FAR && level.isLoaded(a)) {
			if (walk == null) { walk = new Walk.State(); Walk.range(this); }
			if (Walk.mustSnap(this, level, walk)) {
				Walk.snapped(this, a, isInWall() ? "in a block" : "stuck");
				snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5, getYRot(), 0);
				walk = null;
			} else {
				BlockPos leg = Walk.leg(this, level, a, walk);
				// the leg is the restriction's middle, wide enough that the hop-at-a-time goal stays quiet, and the pathfinder walks to it
				setHomeTo(leg, Walk.LEG + 6);
				if (getNavigation().isDone() || !leg.equals(walk.aim)) { walk.aim = leg; getNavigation().moveTo(leg.getX() + 0.5, leg.getY(), leg.getZ() + 0.5, 0.9); }
				anchorAge = 80;   // look again in a second while on the way
			}
		} else {
			walk = null;
			// 2.4.24: the last stretch, inside FAR but outside its place: walked to, not left to the wander goal (which can stall on a step)
			if (getTarget() == null && !isSleeping() && !isPassenger() && a.distSqr(blockPosition()) > (ar + 3) * (ar + 3) && level.isLoaded(a) && getNavigation().isDone())
				getNavigation().moveTo(a.getX() + 0.5, a.getY(), a.getZ() + 0.5, 0.9);
		}
	}

	/** The way a walking member is on (2.4.18), or null when at its place. */
	private Walk.State walk;

	/** What the sect's day has them doing (null outside a sect, or while staged). Read by talk. */
	public Schedule.Act act;

	/**
	 * Lie down on their own bed for the night: the sleeping pose and place only. The bed is not marked occupied and
	 * nothing is written to the world, so a plan's second draw and a player's own bed rules never see it.
	 */
	void lieDown(ServerLevel level, BlockPos home) {
		if (level.getChunkSource().getChunkNow(home.getX() >> 4, home.getZ() >> 4) == null) return;
		// the home post is the bed, or the cell beside or above it
		BlockPos at = null;
		BlockState st = null;
		for (BlockPos q : BlockPos.betweenClosed(home.offset(-1, -1, -1), home.offset(1, 1, 1))) {
			BlockState w = level.getBlockState(q);
			if (w.is(BlockTags.BEDS) && w.hasProperty(BlockStateProperties.BED_PART) && (at == null || q.equals(home))) { at = q.immutable(); st = w; }
		}
		if (at == null) return;
		if (st.getValue(BlockStateProperties.BED_PART) == BedPart.FOOT) {
			at = at.relative(st.getValue(BlockStateProperties.HORIZONTAL_FACING));
			if (!level.getBlockState(at).is(BlockTags.BEDS)) return;
		}
		getNavigation().stop();
		setSleepingPos(at);
		setPose(Pose.SLEEPING);
		snapTo(at.getX() + 0.5, at.getY() + 0.6875, at.getZ() + 0.5, getYRot(), 0);
		setDeltaMovement(Vec3.ZERO);
	}

	@Override
	protected boolean isImmobile() { return super.isImmobile() || isSleeping(); }

	@Override
	public void tick() {
		super.tick();
		// asleep, aiStep skips the AI (isImmobile), so the day is checked from here, or a sleeper never rises (Fable, handoff 23)
		if (isSleeping() && level() instanceof ServerLevel sl) customServerAiStep(sl);
		if (!level().isClientSide() && !temp && tickCount % 40 == 7 && !People.known(this)) discard();
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		if (player instanceof ServerPlayer sp && visitor != null) com.myriadthunder.world.SectEventRun.visitorTalk(sp, this);   // 2.4.57
		else if (player instanceof ServerPlayer sp && !temp && getTarget() != sp) SectLife.talk(sp, this);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (!level().isClientSide() && escort != null) com.myriadthunder.world.Missions.merchantDied(this, source);
		else if (!level().isClientSide() && rival != null) Rivals.died(this, source);
		else if (!level().isClientSide() && !temp) People.died(this, source);
	}

	@Override public boolean shouldBeSaved() { return false; }
	@Override public boolean removeWhenFarAway(double distSqr) { return false; }
	@Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
	@Override protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
