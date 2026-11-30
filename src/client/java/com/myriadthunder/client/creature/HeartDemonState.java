package com.myriadthunder.client.creature;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

/**
 * What the heart demon needs to be drawn: the skin it borrows and its arm shape. It is deliberately not an
 * AvatarRenderState, because the game sends every AvatarRenderState to the player renderer.
 */
public final class HeartDemonState extends HumanoidRenderState {
	public Identifier texture = DefaultPlayerSkin.getDefaultSkin().body().texturePath();
	public boolean slim;
}
