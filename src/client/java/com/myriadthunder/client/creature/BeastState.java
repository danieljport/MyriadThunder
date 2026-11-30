package com.myriadthunder.client.creature;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What a master's model needs each frame. */
public class BeastState extends LivingEntityRenderState {
	/** Progress of the current blow, 0 to 1. */
	public float attack;
}
