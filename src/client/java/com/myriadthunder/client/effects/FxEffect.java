package com.myriadthunder.client.effects;

import java.util.ArrayList;
import java.util.List;

/**
 * 2.5.1.11 (F5): one effect: a list of sprites and, for effects that need code each frame (the auras), a hook. It knows
 * roughly where it is and how big it is, so the engine can leave out what the camera cannot see, and how much it matters
 * (your own effects and big ones first when the frame is full).
 */
public class FxEffect {
	/** Code drawn each frame besides the sprites (auras, rings). t: seconds since the effect began. Return false when done. */
	public interface Hook { boolean draw(FxDraw d, FxEffect e, float t, float partial); }

	public final List<FxSprite> sprites = new ArrayList<>();
	public Hook hook;
	/** The centre and radius used for culling, in world blocks; follow: the place is taken from this each frame. */
	public FxPos centre;
	public float radius = 4;
	/** 0 background, 1 others' effects, 2 your own, 3 never dropped by the cap (your aura). */
	public int priority = 1;
	/** Who it belongs to (entity id), or -1. One effect per owner and key replaces the last (auras). */
	public int owner = -1;
	public String key;
	double start;
	float end = -1;

	public FxEffect add(FxSprite s) { if (s != null && s.strip != null) sprites.add(s); return this; }

	/** The last moment any sprite plays, unless a hook keeps it alive. */
	public float length() {
		if (end >= 0) return end;
		float e = 0;
		for (FxSprite s : sprites) e = Math.max(e, s.end());
		return e;
	}

	/** Seconds since it began. */
	public float age() { return (float) (FxEngine.now() - start); }
}
