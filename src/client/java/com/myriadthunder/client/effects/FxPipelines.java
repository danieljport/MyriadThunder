package com.myriadthunder.client.effects;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.myriadthunder.MyriadThunder;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * 2.5.1.11 (F5): how the strips are drawn. Light strips (RGB on black) add their colour to the scene, like vanilla's energy
 * swirl and lightning, test depth but never write it, and ignore the light level; strips with real transparency (decals,
 * cores, souls) use vanilla's translucent emissive entity type. Both carry order-independent transparency pipelines, which
 * 26.3 requires of a translucent type when that mode is on.
 */
public final class FxPipelines {
	private FxPipelines() {}

	private static final RenderPipeline.Snippet ADD_SNIPPET = RenderPipeline.builder()
		.withBindGroupLayout(BindGroupLayouts.GLOBALS)
		.withBindGroupLayout(BindGroupLayouts.PROJECTION)
		.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
		.withBindGroupLayout(BindGroupLayouts.FOG)
		.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
		.withVertexShader("core/entity")
		.withFragmentShader(MyriadThunder.id("core/fx_add"))   // core/entity with fog that fades added light out
		.withShaderDefine("EMISSIVE")
		.withShaderDefine("NO_OVERLAY")
		.withShaderDefine("NO_CARDINAL_LIGHTING")
		.withCull(false)
		.withVertexBinding(0, DefaultVertexFormat.ENTITY)
		.withPrimitiveTopology(PrimitiveTopology.QUADS)
		.buildSnippet();

	public static final RenderPipeline ADD = RenderPipeline.builder(ADD_SNIPPET)
		.withLocation(MyriadThunder.id("pipeline/fx_add"))
		.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
		.withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
		.build();

	public static final OitPipelineSet OIT_ADD = OitPipelineSet.builder("myriadthunder_fx_add", RenderPipeline.builder(ADD_SNIPPET).withShaderDefine("OIT_ADDITIVE")).build();

	private static final Map<Identifier, RenderType> ADD_TYPES = new HashMap<>();

	/** RenderType.create is package private in 26.3; it is reached once by reflection (no mixin). Should that ever fail,
	 *  the light strips fall back to vanilla's energy swirl type (also added, though it writes depth), and the game goes on (Fable audit B). */
	private static java.lang.reflect.Method CREATE;
	private static boolean createTried;

	static synchronized RenderType create(String name, RenderSetup setup) {
		if (!createTried) {
			createTried = true;
			try {
				CREATE = RenderType.class.getDeclaredMethod("create", String.class, RenderSetup.class);
				CREATE.setAccessible(true);
			} catch (Exception e) { MyriadThunder.LOGGER.warn("effects: no additive render type ({}); using the energy swirl type", e.toString()); }
		}
		if (CREATE == null) return null;
		try { return (RenderType) CREATE.invoke(null, name, setup); } catch (Exception e) { return null; }
	}

	public static RenderType add(Identifier tex) {
		return ADD_TYPES.computeIfAbsent(tex, t -> {
			RenderType r = create("myriadthunder_fx_add", RenderSetup.builder(ADD).setOitPipelines(OIT_ADD).withTexture("Sampler0", t).createRenderSetup());   // added light needs no sorting (Fable audit D)
			return r != null ? r : RenderTypes.energySwirl(t, 0, 0);
		});
	}

	public static RenderType blend(Identifier tex) { return RenderTypes.entityTranslucentEmissive(tex); }

	public static RenderType of(FxStrips.Strip s) { return s.add() ? add(s.tex()) : blend(s.tex()); }
}
