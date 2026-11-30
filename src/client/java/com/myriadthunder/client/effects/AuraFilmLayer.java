package com.myriadthunder.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.myriadthunder.AuraSync;
import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.fx.AuraSpec;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;

import java.util.List;
import java.util.function.Function;

/**
 * 2.5.1.13: the films of the aura that lie on the skin (graphics design v10, "Gang Qi films hug the skin"): the martial
 * path's blood haze (Peak Master), its Gang Qi (Three Flowers to Ultimate Pinnacle), the crystal of a Manifestation and the
 * calm outline beyond it; on the cultivator's path, the world on the skin at Integration and the day and night of a
 * Quasi-Immortal. A dual cultivator wears one film: the world replaces the Gang Qi (one aura).
 *
 * A film model of its own, the player mesh inflated by 1.15 px so it lies over robes and armour (as the charged creeper's
 * armour model does), posed like the body at draw and drawn with the vanilla energy swirl (it adds light). Concealed
 * (idle) shows none, a fight half; the effects setting off, past the effects distance or with the camera in a fluid
 * (fog would brighten it, Fable audit 3) none; nor on your own body in first person.
 */
public final class AuraFilmLayer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
	static final Identifier HAZE = MyriadThunder.id("textures/entity/aura/film_haze.png"), GANG = MyriadThunder.id("textures/entity/aura/film_gang.png"),
		CRYSTAL = MyriadThunder.id("textures/entity/aura/film_crystal.png"), WORLD = MyriadThunder.id("textures/entity/aura/film_world.png");
	/** The swirl adds light and ignores alpha: a film at full strength is this bright (the old element swirl used 0x50). */
	static final float STRENGTH = 0.42f;

	/** Films drawn in the last frame (the client tour reads it). */
	public static int drawn;

	/** The inflated film model for a state (wide or slim arms). */
	private final Function<S, ? extends Model<? super S>> film;

	public AuraFilmLayer(RenderLayerParent<S, M> parent, Function<S, ? extends Model<? super S>> film) { super(parent); this.film = film; }

	/** Which film a spec wears, or null, and its colour. */
	public record Film(Identifier tex, int rgb, float speed) {}

	public static Film filmOf(AuraSpec a, double dayTime) {
		if (a == null || a.state == AuraSpec.IDLE) return null;
		if (a.cult()) {
			if (a.r == 7) return new Film(WORLD, 0x9ad0a0, 0.004f);                       // Integration: heaven and earth on the skin
			if (a.r == 10) {                                                               // Quasi-Immortal: its day and its night
				float day = (float) (0.5 + 0.5 * Math.cos((dayTime / 24000.0 - 0.25) * Math.PI * 2));
				return new Film(WORLD, FxData.mix(0x5a6ad8, 0xffd890, day), 0.003f);
			}
		}
		if (!a.martial()) return null;
		int m = a.mRealm();
		if (m == 4) return new Film(HAZE, 0xc83228, 0.01f);                              // Peak Master: the red haze closes over the body
		if (m == 5) return new Film(GANG, 0xff9a5a, 0.008f);                             // Three Flowers: Gang Qi first shows, warm
		if (m == 6 || m == 7) return new Film(GANG, 0xf2c76b, 0.008f);                   // Five Energies, Ultimate Pinnacle: gold Gang Qi
		if (m >= 8 && m <= 10) return new Film(CRYSTAL, 0xfff2c4, 0.005f);               // Entering and Treading Heavens: crystal
		if (m >= 11) return new Film(HAZE, 0xf0f0f8, 0.003f);                            // beyond: a calm white outline
		return null;
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector out, int light, S s, float yRot, float xRot) {
		if (s.isInvisible || !FxSettings.on()) return;
		double maxD = FxSettings.maxDistance();
		if (s.distanceToCameraSq > maxD * maxD) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer.mainCamera().getFluidInCamera() != FogType.NONE) return;
		Entity e = entityOf(s);
		if (e == null) return;
		if (e == mc.getCameraEntity() && mc.options.getCameraType() == CameraType.FIRST_PERSON) return;
		AuraSpec a = AuraSpec.decode(e.getAttached(AuraSync.AURA_V));
		Film f = filmOf(a, mc.level == null ? 6000 : mc.level.getOverworldClockTime());
		if (f == null) return;
		float k = (a.state == AuraSpec.FIGHTING ? 0.5f : 1) * STRENGTH;
		int c = 0xFF000000 | (int) (((f.rgb >> 16) & 255) * k) << 16 | (int) (((f.rgb >> 8) & 255) * k) << 8 | (int) ((f.rgb & 255) * k);
		float t = s.ageInTicks;
		out.order(2).submitModel(film.apply(s), s, pose, RenderTypes.energySwirl(f.tex, t * f.speed % 1.0f, t * f.speed * 2.5f % 1.0f), light, OverlayTexture.NO_OVERLAY, c, null, s.outlineColor);
		drawn++;
	}

	/**
	 * The body a render state was made from. A player's state carries its id; a sect member's does not, so it is the aura
	 * body of AuraClient's list standing where the state says (both come from the same partial tick). An id on NpcState
	 * would be cheaper (Fable audit 2); NpcRenderer belongs to the integrator, so that is offered, not done.
	 */
	static Entity entityOf(LivingEntityRenderState s) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		if (s instanceof AvatarRenderState av) return mc.level.getEntity(av.id);
		if (s instanceof com.myriadthunder.client.creature.NpcState ns && ns.id != 0) return mc.level.getEntity(ns.id);   // 2.5.1.13 (integration): a sect member's state carries its id too
		List<Entity> list = com.myriadthunder.client.AuraClient.tracked();
		if (list.isEmpty()) return null;
		// as EntityRenderer.extractRenderState places it: between xOld and x at the frame's partial tick
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Entity best = null;
		double bd = 0.01;
		for (int i = 0; i < list.size(); i++) {
			Entity e = list.get(i);
			if (e.isRemoved() || e.getType() != s.entityType) continue;
			double dx = e.xOld + (e.getX() - e.xOld) * partial - s.x, dy = e.yOld + (e.getY() - e.yOld) * partial - s.y, dz = e.zOld + (e.getZ() - e.zOld) * partial - s.z;
			double d = dx * dx + dy * dy + dz * dz;
			if (d < bd) { bd = d; best = e; }
		}
		return best;
	}
}
