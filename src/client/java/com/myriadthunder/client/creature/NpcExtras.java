package com.myriadthunder.client.creature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.MyriadThunder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 2.5.1.9: the 3D pieces of the drawn skins (hair buns, crowns, hats, beards, long hair, scabbards) on NPC bodies.
 *
 * Each skin may have assets/myriadthunder/npc_extras/<skin>.json (written by tools/v6/skins25.py from the art kits): the
 * extra texture's name and size, whether the skin has slim arms, and the cubes, each hung from a player part (head, body,
 * rarm, larm, rleg, lleg) in the kit's space (x to the figure's left, y up, z to the front, from the part's pivot).
 *
 * Each JSON is baked once into its own HumanoidModel whose seven parts carry no cubes of their own, only the pieces as
 * children. The layer submits that model with the body's render state, so the renderer's deferred pass poses it with the
 * same HumanoidModel.setupAnim as the body (walking, sitting, the head turn): nothing is copied from the body's parts at
 * submit time, and no model part is shared between NPCs drawn in one frame.
 */
public final class NpcExtras {
	private NpcExtras() {}

	/** One skin's pieces: its baked model (null when the file has no cubes), its texture and whether the skin has slim arms. */
	public record Entry(HumanoidModel<NpcState> model, Identifier texture, boolean slim) {}

	private static final Map<String, Optional<Entry>> CACHE = new HashMap<>();

	/** The pieces of a skin, or null when it has none. Read and baked on first use, then kept. */
	public static Entry of(String skin) {
		if (skin == null || skin.isEmpty()) return null;
		return CACHE.computeIfAbsent(skin, NpcExtras::load).orElse(null);
	}

	/** Forget everything baked (a resource reload). */
	public static void clear() { CACHE.clear(); }

	static Optional<Entry> load(String skin) {
		Identifier id = MyriadThunder.id("npc_extras/" + skin + ".json");
		Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(id);
		if (res.isEmpty()) return Optional.empty();
		try (Reader r = res.get().openAsReader()) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			int w = o.has("w") ? o.get("w").getAsInt() : 64, h = o.has("h") ? o.get("h").getAsInt() : 64;
			boolean slim = o.has("slim") && o.get("slim").getAsBoolean();
			String tex = o.has("tex") ? o.get("tex").getAsString() : skin;
			JsonArray cubes = o.getAsJsonArray("cubes");
			// Fable audit L5: a file with no cubes still says the skin's arms, but nothing is submitted for it
			HumanoidModel<NpcState> model = cubes == null || cubes.isEmpty() ? null
				: new HumanoidModel<>(LayerDefinition.create(mesh(cubes, slim), w, h).bakeRoot(), RenderTypes::entityTranslucent);
			return Optional.of(new Entry(model, MyriadThunder.id("textures/entity/npc/extra/" + tex + ".png"), slim));
		} catch (Exception e) {
			MyriadThunder.LOGGER.warn("Could not read the 3D pieces {}: {}", id, e.toString());
			return Optional.empty();
		}
	}

	/** The seven player parts at their pivots (as PlayerModel's), empty, with each cube of the JSON as a child of its part. */
	static MeshDefinition mesh(JsonArray cubes, boolean slim) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
		head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
		Map<String, PartDefinition> parts = new HashMap<>();
		parts.put("head", head);
		parts.put("body", root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO));
		float ay = 2f;   // Fable audit L1: 26.3 PlayerModel puts slim arms at (±5, 2, 0) too
		parts.put("rarm", root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5f, ay, 0f)));
		parts.put("larm", root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5f, ay, 0f)));
		parts.put("rleg", root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9f, 12f, 0f)));
		parts.put("lleg", root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9f, 12f, 0f)));
		int k = 0;
		if (cubes != null) for (JsonElement el : cubes) {
			JsonObject c = el.getAsJsonObject();
			PartDefinition parent = parts.get(c.get("part").getAsString());
			if (parent == null) continue;
			float[] f = floats(c.getAsJsonArray("from")), s = floats(c.getAsJsonArray("size"));
			int[] uv = {c.getAsJsonArray("uv").get(0).getAsInt(), c.getAsJsonArray("uv").get(1).getAsInt()};
			float inflate = c.has("inflate") ? c.get("inflate").getAsFloat() : 0f;
			CubeDeformation def = new CubeDeformation(inflate);
			String name = "x" + (k++);
			if (c.has("rot")) {
				// a tilted cube: a child at the pivot, turned (Z, Y, X as a model part; y and z flip into model space)
				float[] rot = floats(c.getAsJsonArray("rot"));
				float[] p = c.has("pivot") ? floats(c.getAsJsonArray("pivot")) : new float[]{f[0], f[1], f[2]};
				parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(uv[0], uv[1]).addBox(f[0] - p[0], p[1] - f[1] - s[1], p[2] - f[2] - s[2], s[0], s[1], s[2], def),
					PartPose.offsetAndRotation(p[0], -p[1], -p[2], rot[0] * Mth.DEG_TO_RAD, -rot[1] * Mth.DEG_TO_RAD, -rot[2] * Mth.DEG_TO_RAD));
			} else {
				parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(uv[0], uv[1]).addBox(f[0], -(f[1] + s[1]), -(f[2] + s[2]), s[0], s[1], s[2], def), PartPose.ZERO);
			}
		}
		return mesh;
	}

	static float[] floats(JsonArray a) {
		float[] r = new float[a.size()];
		for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsFloat();
		return r;
	}

	/** The layer: the body's skin's pieces, drawn after the body with the same state, light and overlay. */
	public static final class Layer extends RenderLayer<NpcState, NpcRenderer.Body> {
		public Layer(RenderLayerParent<NpcState, NpcRenderer.Body> parent) { super(parent); }

		@Override
		public void submit(PoseStack pose, SubmitNodeCollector collector, int light, NpcState state, float yRot, float xRot) {
			Entry e = state.extras;
			if (e == null || e.model() == null || state.ghost) return;
			if (state.isInvisible) {
				// Fable audit L6: an invisible glowing body still shows its pieces in the outline (as SlimeOuterLayer)
				if (state.appearsGlowing()) collector.submitModel(e.model(), state, pose, RenderTypes.outline(e.texture()), light,
					LivingEntityRenderer.getOverlayCoords(state, 0f), -1, null, state.outlineColor);
				return;
			}
			// Fable audit L7: same order as the body, so ties fall to submission order and the body still draws first
			collector.submitModel(e.model(), state, pose, RenderTypes.entityTranslucent(e.texture()), light,
				LivingEntityRenderer.getOverlayCoords(state, 0f), -1, null, state.outlineColor);
		}
	}
}
