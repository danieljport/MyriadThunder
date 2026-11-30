package com.myriadthunder.client.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A creature model built from a spec in assets/myriadthunder/creatures (written by tools/creatures).
 * Each part may carry simple animation channels: walk cycles, idle sways, spins, the head turn,
 * the attack lunge and bobbing.
 */
public final class SpecModel extends EntityModel<BeastState> {
	/** The parsed spec: parts in parent-first order. */
	public record Spec(String id, int texW, int texH, float scale, float hover, float shadow, List<PartSpec> parts) {}
	public record PartSpec(String name, String parent, float[] pos, float[] rot, List<float[]> cubes, List<Anim> anims) {}
	public record Anim(int type, int axis, float amp, float freq, float phase, float k) {}

	static final int WALK = 0, IDLE = 1, SPIN = 2, ATTACK = 3, HEAD = 4, BOB = 5, WALKBOB = 6;
	private static final Map<String, Spec> CACHE = new HashMap<>();

	public static Spec spec(String id) {
		return CACHE.computeIfAbsent(id, SpecModel::load);
	}

	private static Spec load(String id) {
		String path = "/assets/myriadthunder/creatures/" + id + ".json";
		try (InputStream in = SpecModel.class.getResourceAsStream(path)) {
			if (in == null) throw new IllegalStateException("missing " + path);
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			JsonArray tex = o.getAsJsonArray("tex");
			List<PartSpec> parts = new ArrayList<>();
			for (JsonElement pe : o.getAsJsonArray("parts")) {
				JsonObject p = pe.getAsJsonObject();
				List<float[]> cubes = new ArrayList<>();
				for (JsonElement ce : p.getAsJsonArray("cubes")) {
					JsonObject c = ce.getAsJsonObject();
					float[] uv = floats(c.getAsJsonArray("uv")), org = floats(c.getAsJsonArray("o")), size = floats(c.getAsJsonArray("s"));
					float g = c.has("g") ? c.get("g").getAsFloat() : 0;
					cubes.add(new float[]{uv[0], uv[1], org[0], org[1], org[2], size[0], size[1], size[2], g});
				}
				List<Anim> anims = new ArrayList<>();
				if (p.has("anim")) for (JsonElement ae : p.getAsJsonArray("anim")) {
					JsonObject a = ae.getAsJsonObject();
					int type = switch (a.get("t").getAsString()) {
						case "walk" -> WALK; case "idle" -> IDLE; case "spin" -> SPIN; case "attack" -> ATTACK;
						case "head" -> HEAD; case "bob" -> BOB; case "walkbob" -> WALKBOB; default -> -1;
					};
					if (type < 0) continue;
					anims.add(new Anim(type, a.has("ax") ? a.get("ax").getAsInt() : 0, a.has("amp") ? a.get("amp").getAsFloat() : 0,
						a.has("f") ? a.get("f").getAsFloat() : 0.6662f, a.has("ph") ? a.get("ph").getAsFloat() : 0, a.has("k") ? a.get("k").getAsFloat() : 1));
				}
				parts.add(new PartSpec(p.get("name").getAsString(), p.get("parent").getAsString(), floats(p.getAsJsonArray("pos")), floats(p.getAsJsonArray("rot")), cubes, anims));
			}
			return new Spec(id, tex.get(0).getAsInt(), tex.get(1).getAsInt(), o.get("scale").getAsFloat(), o.get("hover").getAsFloat(), o.get("shadow").getAsFloat(), parts);
		} catch (Exception e) {
			throw new IllegalStateException("Could not read creature model " + path, e);
		}
	}

	private static float[] floats(JsonArray a) {
		float[] f = new float[a.size()];
		for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
		return f;
	}

	public static LayerDefinition createBodyLayer(String id) {
		Spec spec = spec(id);
		MeshDefinition mesh = new MeshDefinition();
		Map<String, PartDefinition> defs = new HashMap<>();
		defs.put("root", mesh.getRoot());
		for (PartSpec p : spec.parts()) {
			CubeListBuilder b = CubeListBuilder.create();
			for (float[] c : p.cubes()) {
				b.texOffs((int) c[0], (int) c[1]).addBox(c[2], c[3], c[4], c[5], c[6], c[7], new CubeDeformation(c[8]));
			}
			PartDefinition parent = defs.get(p.parent());
			defs.put(p.name(), parent.addOrReplaceChild(p.name(), b,
				PartPose.offsetAndRotation(p.pos()[0], p.pos()[1], p.pos()[2], p.rot()[0], p.rot()[1], p.rot()[2])));
		}
		return LayerDefinition.create(mesh, spec.texW(), spec.texH());
	}

	private record Bone(ModelPart part, Anim[] anims) {}
	private final Bone[] bones;
	private final float hover;

	public SpecModel(ModelPart root, String id) {
		super(root);
		Spec spec = spec(id);
		this.hover = spec.hover();
		Map<String, ModelPart> parts = new HashMap<>();
		parts.put("root", root);
		List<Bone> list = new ArrayList<>();
		for (PartSpec p : spec.parts()) {
			ModelPart part = parts.get(p.parent()).getChild(p.name());
			parts.put(p.name(), part);
			if (!p.anims().isEmpty()) list.add(new Bone(part, p.anims().toArray(new Anim[0])));
		}
		this.bones = list.toArray(new Bone[0]);
	}

	@Override
	public void setupAnim(BeastState s) {
		super.setupAnim(s);
		root().y -= hover;
		float age = s.ageInTicks, walk = s.walkAnimationPos, speed = Math.min(1f, s.walkAnimationSpeed);
		float yaw = s.yRot * Mth.DEG_TO_RAD, pitch = s.xRot * Mth.DEG_TO_RAD;
		float lunge = Mth.sin(s.attack * Mth.PI);
		for (Bone b : bones) {
			ModelPart p = b.part();
			for (Anim a : b.anims()) {
				switch (a.type()) {
					case WALK -> rot(p, a.axis(), Mth.cos(walk * a.freq() + a.phase()) * a.amp() * speed);
					case IDLE -> rot(p, a.axis(), Mth.sin(age * a.freq() + a.phase()) * a.amp());
					case SPIN -> rot(p, a.axis(), age * a.freq());
					case ATTACK -> rot(p, a.axis(), lunge * a.amp());
					case HEAD -> { p.yRot += yaw * a.k(); p.xRot += pitch * a.k(); }
					case BOB -> move(p, a.axis(), Mth.sin(age * a.freq() + a.phase()) * a.amp());
					case WALKBOB -> move(p, a.axis(), Math.abs(Mth.cos(walk * a.freq() + a.phase())) * a.amp() * speed);
					default -> {}
				}
			}
		}
	}

	private static void rot(ModelPart p, int axis, float v) {
		if (axis == 0) p.xRot += v; else if (axis == 1) p.yRot += v; else p.zRot += v;
	}

	private static void move(ModelPart p, int axis, float v) {
		if (axis == 0) p.x += v; else if (axis == 1) p.y += v; else p.z += v;
	}
}
