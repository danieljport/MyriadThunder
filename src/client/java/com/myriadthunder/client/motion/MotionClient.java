package com.myriadthunder.client.motion;

import com.myriadthunder.Motion;
import com.myriadthunder.WeaponItem;
import com.myriadthunder.creature.Npc;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * 2.5.1.14 attack movement, the client's half. Two sources of a pose:
 * <ul>
 * <li>a move the server announced (cast, talisman, flying sword, pressure point, pill): played over its own length in ticks;</li>
 * <li>a melee swing, which vanilla already shows to everyone: the pose of the weapon in hand, timed by the swing itself,
 * the next pose of the weapon's list on each new swing.</li>
 * </ul>
 * Each frame the render state of a humanoid gets a {@link MotionSample} (or none), and the model applies it after vanilla
 * has posed the body. Looks only: nothing here reaches the server or a blow. The first-person arm never calls setupAnim, so
 * it stays vanilla.
 */
public final class MotionClient implements ClientModInitializer {
	public static final RenderStateDataKey<MotionSample> KEY = RenderStateDataKey.create(() -> "myriadthunder:motion");

	static final class Active {
		final Pose pose; final long start; final float power;
		Active(Pose pose, long start, float power) { this.pose = pose; this.start = start; this.power = power; }
	}

	/** Entity id to the announced move it is playing. */
	static final Map<Integer, Active> ACTIVE = new HashMap<>();
	/** Which pose of a body's melee list comes next: swings counted, and the swing last seen. */
	static final class Swings { int count; Object last; }
	/** Entity id to its swing count. A new swing is a new SwingDescription (vanilla makes one each time a swing starts), so
	 * counting by identity is tick state, not render calls: the inventory preview's second extraction counts nothing. */
	static final Map<Integer, Swings> SWINGS = new HashMap<>();

	/** For the client tour only: bodies held still in a pose at a time (MT_TEST=motion makes its contact sheet with this). */
	public static volatile String holdPose;
	public static volatile float holdT;
	public static volatile int holdA = Integer.MIN_VALUE, holdB = Integer.MIN_VALUE;

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(Motion.Play.TYPE, (msg, ctx) -> play(msg.id(), msg.key(), msg.power()));
		ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> clear());
		ClientTickEvents.END_CLIENT_TICK.register(MotionClient::tick);
	}

	/** For the client tour: is entity {@code id} playing an announced move. */
	public static boolean playing(int id) { return ACTIVE.containsKey(id); }

	/** For the client tour: has entity {@code id} been posed by a melee swing. */
	public static boolean swung(int id) { return SWINGS.containsKey(id); }

	static void clear() { ACTIVE.clear(); SWINGS.clear(); PoseBook.invalidate(); }

	/** Forget moves that ended and bodies that left. */
	static void tick(Minecraft mc) {
		ClientLevel lv = mc.level;
		if (lv == null) { if (!ACTIVE.isEmpty() || !SWINGS.isEmpty()) clear(); return; }
		long now = lv.getGameTime();
		if (now % 40 != 0) return;
		ACTIVE.entrySet().removeIf(e -> now - e.getValue().start > e.getValue().pose.ticks + 2 || lv.getEntity(e.getKey()) == null);
		SWINGS.keySet().removeIf(id -> lv.getEntity(id) == null);
	}

	/** The server said entity {@code id} starts {@code key}. */
	public static void play(int id, String key, float power) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel lv = mc.level;
		if (lv == null) return;
		Entity e = lv.getEntity(id);
		Pose p = PoseBook.get().forKey(key);
		if (p != null) ACTIVE.put(id, new Active(p, lv.getGameTime(), power));
		if (key.startsWith("pill:") && e != null) PillFx.play(e, key);
	}

	/** Called while a humanoid's render state is extracted: the pose for this frame, or null for vanilla. */
	public static MotionSample sample(LivingEntity e, HumanoidRenderState state, float partial) {
		ClientLevel lv = Minecraft.getInstance().level;
		// read the entity, not the state: the humanoid fields of the state (gliding, swimming) are filled after this hook
		if (lv == null || e.isSleeping() || e.isPassenger() || e.isFallFlying() || e.getSwimAmount(partial) > 0.01f || e.isAutoSpinAttack() || e.isDeadOrDying()) return null;
		if (holdPose != null && (e.getId() == holdA || e.getId() == holdB)) { Pose h = PoseBook.get().pose(holdPose); return h == null ? null : fill(h, holdT, e, 1f, false); }
		Active a = ACTIVE.isEmpty() ? null : ACTIVE.get(e.getId());
		if (a != null) {
			float t = (lv.getGameTime() - a.start + partial) / a.pose.ticks;
			if (t >= 1 || t < 0) ACTIVE.remove(e.getId());
			else return fill(a.pose, t, e, 0.7f + 0.3f * a.power, false);
		}
		float swing = e.getSwingAnimation(partial);
		LivingEntity.SwingDescription sd = e.getCurrentSwing();
		if (swing <= 0 || sd == null) return null;
		Pose[] list = PoseBook.get().melee(meleeKind(e, e.getItemInHand(sd.hand())));
		if (list == null) return null;
		Swings s = SWINGS.computeIfAbsent(e.getId(), k -> new Swings());
		if (s.last != sd) { if (s.last != null) s.count++; s.last = sd; }
		return fill(list[Math.floorMod(s.count, list.length)], swing, e, 1f, sd.hand() == InteractionHand.OFF_HAND);
	}

	/** Which melee list a swing with this stack uses, or null for vanilla's own swing (tools, spears' stab, mobs). */
	static String meleeKind(LivingEntity e, ItemStack st) {
		// only our people and players: a zombie's or skeleton's model poses its own arms after ours, so it keeps vanilla
		if (!(e instanceof Player) && !(e instanceof Npc)) return null;
		if (st.getItem() instanceof WeaponItem w) return w.kind.id;
		if (st.is(ItemTags.SWORDS)) return "sword";
		if (st.is(ItemTags.AXES)) return "sabre";
		if (!st.isEmpty()) return null;
		if (e instanceof Npc n) return PoseBook.get().npcStyle(sectOf(n.skin()));
		return e instanceof Player ? "unarmed" : null;
	}

	/** A sect member's skin starts with the sect's id ("thunder_disciple_m_2"); townsfolk and the rest have none. */
	static String sectOf(String skin) {
		int u = skin == null ? -1 : skin.indexOf('_');
		return u <= 0 ? "" : skin.substring(0, u);
	}

	static MotionSample fill(Pose p, float t, LivingEntity e, float lungeScale, boolean offHand) {
		MotionSample m = new MotionSample();
		p.sample(t, m.rot);
		m.weight = p.weight(t);
		float[] l = new float[2];
		p.lunge(t, l);
		m.forward = l[0] * lungeScale;
		m.up = l[1] * lungeScale;
		// the pose is drawn for a right-handed blow: mirror it when the blow comes from the left arm
		HumanoidArm arm = offHand ? e.getMainArm().getOpposite() : e.getMainArm();
		m.mirror = arm == HumanoidArm.LEFT;
		return m;
	}
}
