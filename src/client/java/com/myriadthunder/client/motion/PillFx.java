package com.myriadthunder.client.motion;

import com.myriadthunder.client.effects.FxApi;
import com.myriadthunder.client.effects.FxEffect;
import com.myriadthunder.client.effects.FxPos;
import com.myriadthunder.client.effects.FxSprite;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.Map;

/**
 * 2.5.1.15 pill effects on the effects framework (F5): the frames of the pill's grade play over the body in the colour of
 * its kind, so a Breakthrough Pill (white gold, a ring at the feet) never looks like a Blood Essence Pill (crimson, a haze).
 * Grade is the shape (low motes, mid swirl, high ring, peak burst) and the size; body pills (essence, martial, blood
 * essence, tempering, bloodline) add the tempering row's heat lines. Motes of the kind's colour rise round the body, four a
 * grade. Made on the client from the server's one message, through F5, so the effects setting, the caps, the culling and
 * the frame budget all apply; a new pill on the same body replaces the last.
 */
public final class PillFx {
	private PillFx() {}

	/** Kind to colour (rgb). Proposal †. */
	static final Map<String, Integer> COLOUR = Map.ofEntries(
		Map.entry("breakthrough", 0xFFF2C0), Map.entry("qi", 0x7FE8D8), Map.entry("enlightenment", 0xC9A8FF), Map.entry("ward", 0x8EC8FF),
		Map.entry("essence", 0xE0A060), Map.entry("longevity", 0x9FE89A), Map.entry("harmony", 0xF0F0F0), Map.entry("attribute", 0xFFD27F),
		Map.entry("martial", 0xFF7A50), Map.entry("blood_essence", 0xE0303A), Map.entry("tempering", 0xD8B4FF), Map.entry("bloodline", 0xFF9A3C));
	static final String[] ROWS = {"low", "mid", "high", "peak"};
	static final float LIFE = 1.3f;

	static boolean body(String kind) {
		return switch (kind) { case "essence", "martial", "blood_essence", "tempering", "bloodline" -> true; default -> false; };
	}

	/** "pill:kind:grade" for entity e. */
	static void play(Entity e, String key) {
		if (!FxApi.on()) return;
		FxEffect fx = make(e, key);
		if (fx != null) FxApi.play(fx);
	}

	public static FxEffect make(Entity e, String key) {
		String[] k = key.split(":");
		if (e == null || k.length < 3) return null;
		String kind = k[1];
		int grade;
		try { grade = Math.max(1, Math.min(4, Integer.parseInt(k[2]))); } catch (NumberFormatException x) { grade = 1; }
		int rgb = COLOUR.getOrDefault(kind, 0xFFFFFF);
		float size = 1.6f + 0.4f * grade;   // 2 to 3.2 blocks across
		FxEffect fx = new FxEffect();
		fx.owner = e.getId();
		fx.key = "pill";
		fx.priority = e == Minecraft.getInstance().player ? 2 : 1;
		fx.centre = FxPos.on(e, 0.5f, 0, 0, 0);
		fx.radius = size;
		String row = "pill_" + ROWS[grade - 1];
		if (body(kind)) {
			fx.add(FxSprite.of("pill_tempering").at(FxPos.on(e, 0.5f, 0, 0, 0)).time(0, LIFE).size(size * 1.1f).frames(0, 5).tint(rgb).fade(0.05f, 0.3f));
			fx.add(FxSprite.of(row).at(FxPos.on(e, 0.45f, 0, 0, 0)).time(0.1f, LIFE).size(size * 0.75f).frames(1, 5).tint(rgb).fade(0.05f, 0.3f));
		} else fx.add(FxSprite.of(row).at(FxPos.on(e, 0.5f, 0, 0, 0)).time(0, LIFE).size(size).frames(1, 5).tint(rgb).fade(0.05f, 0.3f));
		// the kind's own mark: a ring for breakthrough, the Taiji for harmony, a haze for blood essence
		switch (kind) {
			case "breakthrough" -> fx.add(FxSprite.of("breakthrough_ring").at(FxPos.on(e, 0.02f, 0, 0, 0)).mode(FxSprite.FLAT).time(0.15f, 1.0f).grow(1.2f, 1.2f + 0.6f * grade).tint(rgb).fade(0.05f, 0.4f));
			case "harmony" -> fx.add(FxSprite.of("taiji_buff_circle").at(FxPos.on(e, 0.02f, 0, 0, 0)).mode(FxSprite.FLAT).time(0, LIFE).size(1.4f + 0.3f * grade).turn(0, 90).fade(0.1f, 0.4f));
			case "blood_essence" -> fx.add(FxSprite.of("blood_haze").at(FxPos.on(e, 0.5f, 0, 0, 0)).time(0.05f, LIFE).size(size * 0.9f).fade(0.1f, 0.4f).minor());
			default -> {}
		}
		int n = 4 * grade;
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n, r = 0.7 + 0.1 * grade;
			float t0 = 0.04f * i;
			fx.add(FxSprite.of("ascension_mote").fly(FxPos.on(e, 0.1f, Math.cos(a) * r, 0, Math.sin(a) * r), FxPos.on(e, 0.95f, Math.cos(a) * r * 0.3, 0, Math.sin(a) * r * 0.3), 0.9f, 1)
				.time(t0, 0.9f).size(0.3f + 0.05f * grade).tint(rgb).fade(0.1f, 0.4f).minor());
		}
		return fx;
	}
}
