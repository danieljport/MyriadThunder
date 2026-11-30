package com.myriadthunder.client.motion;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/** Lays a {@link MotionSample} over a humanoid model vanilla has just posed. Armour, robes and held items follow, since they read the same parts. */
public final class MotionApply {
	private MotionApply() {}

	/** Model units per block. Forward is minus z in model space. */
	static final float UNIT = 16f;

	public static void apply(HumanoidModel<?> model, HumanoidRenderState s, MotionSample m) {
		float w = m.weight;
		if (w <= 0) return;
		ModelPart[] parts = {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
		float bodyX0 = model.body.xRot;
		boolean bodyPosed = false;
		for (int p = 0; p < Pose.N; p++) {
			int src = m.mirror ? mirror(p) : p;
			float x = m.rot[src * 3], y = m.rot[src * 3 + 1], z = m.rot[src * 3 + 2];
			if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z)) continue;
			if (m.mirror) { y = -y; z = -z; }
			ModelPart part = parts[p];
			if (p == Pose.HEAD) { part.xRot += x * w; part.yRot += y * w; part.zRot += z * w; continue; }
			part.xRot = Mth.lerp(w, part.xRot, x);
			part.yRot = Mth.lerp(w, part.yRot, y);
			part.zRot = Mth.lerp(w, part.zRot, z);
			if (p == 0) bodyPosed = true;
		}
		if (bodyPosed) {
			// the shoulders ride the twist of the torso, as in vanilla's swing; the hips stay under a torso that bends at the neck
			float by = model.body.yRot, sc = s.ageScale;
			model.rightArm.z = Mth.sin(by) * 5f * sc;
			model.rightArm.x = -Mth.cos(by) * 5f * sc;
			model.leftArm.z = -Mth.sin(by) * 5f * sc;
			model.leftArm.x = Mth.cos(by) * 5f * sc;
			float dz = 12f * (Mth.sin(model.body.xRot) - Mth.sin(bodyX0)), dy = 12f * (Mth.cos(model.body.xRot) - Mth.cos(bodyX0));
			model.rightLeg.z += dz; model.leftLeg.z += dz;
			model.rightLeg.y += dy; model.leftLeg.y += dy;
		}
		float fz = -m.forward * UNIT * w, fy = -m.up * UNIT * w;
		if (fz != 0 || fy != 0) for (ModelPart part : parts) { part.z += fz; part.y += fy; }
	}

	static int mirror(int p) {
		return switch (p) { case 2 -> 3; case 3 -> 2; case 4 -> 5; case 5 -> 4; default -> p; };
	}
}
