package com.myriadthunder;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** 2.5.1.14 and 2.5.1.15: which move a used v6 item shows (before the stack shrinks). Scrolls and fragments show none. */
final class MotionUse {
	private MotionUse() {}

	static void item(ServerPlayer p, ItemStack stack) {
		int g = ModContent.grade(stack);
		if (stack.is(V6Wares.SECT_TALISMAN)) Motion.send(p, "talisman", Math.max(0, Math.min(4, g)) / 4.0);
		else if (stack.is(V6Wares.BLOOD_ESSENCE_PILL)) Motion.pill(p, "blood_essence", g);
		else if (stack.is(V6Wares.BODY_TEMPERING_PILL)) Motion.pill(p, "tempering", g);
		else if (stack.is(V6Wares.BLOODLINE_AWAKENING_PILL)) Motion.pill(p, "bloodline", g);
	}
}
