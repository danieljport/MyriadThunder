package com.myriadthunder.client.motion;

/** What the model needs for one frame: rotations of the posed parts (NaN where vanilla stays), the envelope, the lunge, and whether to mirror. Lives on the render state. */
public final class MotionSample {
	public final float[] rot = new float[Pose.N * 3];
	public float weight, forward, up;
	public boolean mirror;
}
