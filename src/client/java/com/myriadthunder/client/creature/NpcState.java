package com.myriadthunder.client.creature;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;

/** What a cultivator who is not a player needs to be drawn. Not an AvatarRenderState: the game sends those to the player renderer. */
public final class NpcState extends HumanoidRenderState {
	public Identifier texture = DefaultPlayerSkin.getDefaultSkin().body().texturePath();
	public boolean slim, ghost;
	/** 2.5.1.7: the body's look code (Npc.LOOK, 0 = none) and the render height it gives (1 = none; render only, D-L6). */
	public int look;
	public float height = 1f;
	/** 2.5.1.9: the skin's 3D pieces (NpcExtras), or null. */
	public NpcExtras.Entry extras;
	/** 2.5.1.13: the body's entity id, so the aura film finds it without a search by position (0 before the first extraction). */
	public int id;
}
