package com.myriadthunder.world;

import com.mojang.math.Transformation;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.WeaponItem;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Flying swords: use one and it leaves your hand, strikes what you look at, and returns. Each strike burns a little Qi. */
public final class FlyingSwords {
	private FlyingSwords() {}

	static final double SPEED = 1.7, RANGE = 30;

	static final class Strike {
		ServerPlayer owner;
		ServerLevel level;
		Display.ItemDisplay blade;
		Vec3 pos, dir;
		double flown, damage;
		boolean back;
	}

	static final List<Strike> ACTIVE = new ArrayList<>();

	/** Qi (or training, on the martial path) one strike costs: three seconds of plain gathering. */
	public static double cost(Cultivator c) {
		return 3 * (c.path().qi() && c.r < Data.TRUE_IMMORTAL ? Data.qiBase(c.r, c.j) : Rules.mBase(c));
	}

	public static void launch(ServerPlayer p, ItemStack stack, WeaponItem item) {
		if (p.getCooldowns().isOnCooldown(stack)) return;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ServerLogic.say(p, "A flying sword answers only a cultivator. Begin your cultivation first (press K)."); return; }
		double cost = cost(c);
		boolean qi = c.path().qi() && c.r < Data.TRUE_IMMORTAL;
		if (qi ? c.qi < cost : (!c.ascended && c.mxp < cost)) {
			p.sendOverlayMessage(Component.literal("Not enough Qi to send the sword out.").withStyle(ChatFormatting.RED));
			return;
		}
		if (qi) c.qi -= cost; else if (!c.ascended) c.mxp -= cost;
		com.myriadthunder.Motion.send(p, "flying_sword", 1);   // 2.5.1.14
		ServerLevel lv = p.level();
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.TRIGGERED);
		if (d == null) return;
		Strike s = new Strike();
		s.owner = p;
		s.level = lv;
		s.dir = p.getLookAngle().normalize();
		s.pos = p.getEyePosition().add(s.dir.scale(0.8)).add(0, -0.25, 0);
		s.damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE) * (1.0 + 0.15 * item.grade);
		d.setItemStack(stack.copyWithCount(1));
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(1);
		// lay the blade along its flight: the item's art points up and to the right
		float yaw = (float) Math.atan2(-s.dir.x, s.dir.z), pitch = (float) Math.asin(-s.dir.y);
		Quaternionf rot = new Quaternionf().rotateY(-yaw).rotateX(pitch).rotateY((float) Math.PI / 2).rotateZ((float) (-Math.PI / 4 - Math.PI / 2));
		d.setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(1.3f, 1.3f, 1.3f), new Quaternionf()));
		d.snapTo(s.pos.x, s.pos.y, s.pos.z, 0, 0);
		d.addTag("myriadthunder_blade");
		lv.addFreshEntity(d);
		s.blade = d;
		ACTIVE.add(s);
		p.getCooldowns().addCooldown(stack, 24 - 4 * item.grade);
		stack.hurtAndBreak(1, p, p.getUsedItemHand() == null ? net.minecraft.world.InteractionHand.MAIN_HAND : p.getUsedItemHand());
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
	}

	public static void tick(MinecraftServer server) {
		if (ACTIVE.isEmpty()) return;
		for (Iterator<Strike> it = ACTIVE.iterator(); it.hasNext(); ) {
			Strike s = it.next();
			if (s.blade.isRemoved() || s.owner.isRemoved() || s.owner.level() != s.level) { s.blade.discard(); it.remove(); continue; }
			Vec3 from = s.pos, to;
			if (s.back) {
				Vec3 home = s.owner.getEyePosition().add(0, -0.3, 0);
				Vec3 gap = home.subtract(from);
				if (gap.length() < SPEED * 1.2) { s.blade.discard(); it.remove(); continue; }
				to = from.add(gap.normalize().scale(SPEED * 1.2));
			} else {
				to = from.add(s.dir.scale(SPEED));
				BlockHitResult wall = s.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s.owner));
				if (wall.getType() != HitResult.Type.MISS) { to = wall.getLocation(); s.back = true; }
				EntityHitResult hit = ProjectileUtil.getEntityHitResult(s.level, s.owner, from, to, new net.minecraft.world.phys.AABB(from, to).inflate(0.6),
					e -> e instanceof LivingEntity && e.isAlive() && e != s.owner && !e.isSpectator(), 0.3f);
				if (hit != null && hit.getEntity() instanceof LivingEntity target) {
					target.hurtServer(s.level, s.level.damageSources().playerAttack(s.owner), (float) s.damage);
					s.level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 1, 0, 0, 0, 0);
					s.level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 1.3f);
					to = hit.getLocation();
					s.back = true;
				}
				s.flown += SPEED;
				if (s.flown >= RANGE) s.back = true;
			}
			s.pos = to;
			s.blade.snapTo(to.x, to.y, to.z, 0, 0);
			if (s.level.getGameTime() % 2 == 0) s.level.sendParticles(ParticleTypes.END_ROD, to.x, to.y, to.z, 1, 0.02, 0.02, 0.02, 0);
		}
	}

	/** Blades left behind by a stopped server have no strike to carry them: remove them. */
	public static void clear() { for (Strike s : ACTIVE) s.blade.discard(); ACTIVE.clear(); }
}
