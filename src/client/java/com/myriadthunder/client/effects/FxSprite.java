package com.myriadthunder.client.effects;

/**
 * 2.5.1.11 (F5): one strip played once inside an effect: where (a place, or a flight from one place to another), when (a
 * start and a life in seconds from the effect's start), how big, how it faces (the camera, upright, flat on the ground,
 * or a band round a point), which frames, and how it fades. Effects are lists of these, so they need no code per frame.
 */
public final class FxSprite {
	public static final int BILL = 0, UPRIGHT = 1, FLAT = 2, RING = 3;

	public FxStrips.Strip strip;
	public int mode = BILL;
	public float t0, life = 1;
	public FxPos from, to;
	/** Seconds to fly from 'from' to 'to' (0: stays at 'from'); ease 0 linear, 1 smooth, 2 accelerating. */
	public float travel;
	public int ease;
	/** Raised by this many blocks (after the anchor). */
	public float dy;
	/** Size in blocks at the start and the end of its life; sizeY stretches a flat quad (ovals drawn back to circles). */
	public float size = 1, size1 = -1, sizeY = 1;
	/** Stand the lit box's bottom ('b'), centre ('c') or top ('t') at the place, or centre the square there ('n'). */
	public char anchor = 'n';
	public float yaw, spin, tilt, roll;
	/** Frames: loops above 0 plays the strip that many times; otherwise frame0 to frame1 over its life. */
	public float frame0 = 0, frame1 = -1, loops;
	public float fadeIn = 0.06f, fadeOut = 0.25f, alpha = 1;
	public int rgb = 0xFFFFFF;
	/** Ring: inner radius as a fraction of the outer (size is the outer diameter), segments and repeats of the frame. */
	public float inner = 0.8f;
	public int segs = 48, repeats = 8;
	/** Dropped first when the frame is over budget (phantoms, smears, second rows). */
	public boolean minor;
	public boolean flipU;
	/** Pinned: a sprite that follows a creature stays where the creature was when it began (trails along a path). */
	public boolean pin;
	boolean pinned;

	public static FxSprite of(String strip) { FxSprite s = new FxSprite(); s.strip = FxStrips.get(strip); return s; }

	public FxSprite at(FxPos p) { from = p; return this; }
	public FxSprite fly(FxPos a, FxPos b, float secs, int ease) { from = a; to = b; travel = secs; this.ease = ease; return this; }
	public FxSprite time(float t0, float life) { this.t0 = t0; this.life = life; return this; }
	public FxSprite size(float s) { size = s; return this; }
	public FxSprite grow(float s0, float s1) { size = s0; size1 = s1; return this; }
	public FxSprite mode(int m) { mode = m; return this; }
	public FxSprite stand(char a) { anchor = a; return this; }
	public FxSprite fade(float in, float out) { fadeIn = in; fadeOut = out; return this; }
	public FxSprite alpha(float a) { alpha = a; return this; }
	public FxSprite tint(int rgb) { this.rgb = rgb; return this; }
	public FxSprite loops(float n) { loops = n; return this; }
	public FxSprite frames(float a, float b) { frame0 = a; frame1 = b; return this; }
	public FxSprite up(float dy) { this.dy = dy; return this; }
	public FxSprite turn(float yaw, float spin) { this.yaw = yaw; this.spin = spin; return this; }
	public FxSprite tilt(float t) { tilt = t; return this; }
	public FxSprite minor() { minor = true; return this; }
	public FxSprite pin() { pin = true; return this; }

	float end() { return t0 + life; }
}
