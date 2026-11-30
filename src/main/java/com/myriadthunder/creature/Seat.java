package com.myriadthunder.creature;

import com.myriadthunder.Wares;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** An invisible seat on a cultivation mat. It exists only while someone sits on it. */
public class Seat extends Entity {
	int empty;
	/** 2.4.18: a sect member's seat on a lecture cushion, kept whatever the block under it. */
	boolean free;

	public Seat(EntityType<?> type, Level level) { super(type, level); this.noPhysics = true; }

	/** Sit the player on the mat at pos. Returns false when the mat is taken or the player cannot sit. */
	public static boolean sit(ServerPlayer p, BlockPos pos) { return trySit(p, pos) == null; }

	/** As sit, but says why not (for logs and tests). */
	public static String trySit(ServerPlayer p, BlockPos pos) {
		if (p.isPassenger()) return "already riding";
		if (p.isShiftKeyDown()) return "sneaking";
		ServerLevel lv = p.level();
		Vec3 at = new Vec3(pos.getX() + 0.5, pos.getY() + 1 / 16.0, pos.getZ() + 0.5);
		if (!lv.getEntitiesOfClass(Seat.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) return "the mat is taken";
		if (p.distanceToSqr(at) > 9) return "too far";
		Seat s = new Seat(Creatures.SEAT, lv);
		s.setPos(at.x, at.y, at.z);
		s.setYRot(p.getYRot());
		if (!lv.addFreshEntity(s)) return "the seat could not be placed";
		if (!p.startRiding(s, true, true)) { s.discard(); return "could not mount"; }
		p.sendOverlayMessage(com.myriadthunder.V6Logic.of(com.myriadthunder.core.Lang.k(com.myriadthunder.core.Lang.NS + "sit.on")).withStyle(net.minecraft.ChatFormatting.AQUA));
		return null;
	}

	/** 2.4.18: seat a sect member on the cushion at pos (their own for the lecture). False when taken or not placed. */
	public static boolean sit(net.minecraft.world.entity.Mob n, ServerLevel lv, BlockPos pos) {
		if (n.isPassenger()) return true;
		if (!lv.getEntitiesOfClass(Seat.class, new net.minecraft.world.phys.AABB(pos)).isEmpty()) return false;
		Seat s = new Seat(Creatures.SEAT, lv);
		s.free = true;
		s.setPos(pos.getX() + 0.5, pos.getY() + 1 / 16.0, pos.getZ() + 0.5);
		s.setYRot(n.getYRot());
		if (!lv.addFreshEntity(s)) return false;
		n.getNavigation().stop();
		if (!n.startRiding(s, true, false)) { s.discard(); return false; }
		return true;
	}

	/** The mat grade under this seat, or -1. */
	public int matGrade() { return Wares.matGrade(level().getBlockState(blockPosition())); }

	@Override public void tick() {
		super.tick();
		if (level().isClientSide()) return;
		if (getPassengers().isEmpty()) { if (++empty > 2) discard(); }
		else empty = 0;
		if (!free && matGrade() < 0) { ejectPassengers(); discard(); }
	}

	@Override public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
		return new Vec3(getX(), blockPosition().getY() + 1 / 16.0, getZ());
	}

	@Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
	@Override protected void readAdditionalSaveData(ValueInput in) {}
	@Override protected void addAdditionalSaveData(ValueOutput out) {}
	@Override public boolean hurtServer(ServerLevel lv, DamageSource src, float amount) { return false; }
	@Override public boolean isIgnoringBlockTriggers() { return true; }
	@Override protected boolean canAddPassenger(Entity e) { return getPassengers().isEmpty(); }
	@Override public boolean shouldBeSaved() { return false; }
}
