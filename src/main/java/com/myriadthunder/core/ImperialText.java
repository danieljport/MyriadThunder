package com.myriadthunder.core;

/**
 * 2.5.1.7: the words of Imperial Support (myriadthunder.status.imperial_support and .tip), by Lang.def
 * (release design w517/design.md, section 3.3 item 6, D-I8). OWNER: WP-I. The text is Haiku's
 * (handoff haiku-2517-courts.json). The HUD shows the name with the seconds left (CultivationHud.buffs).
 */
public final class ImperialText {
	private ImperialText() {}

	public static final String NAME = Lang.NS + "status.imperial_support", TIP = NAME + ".tip";

	/** Defines the keys; called from Data.init. */
	public static void init() {
		Lang.def(NAME, "Imperial Support");
		Lang.def(TIP, "Against an unorthodox foe, a Pillar disciple deals more and takes less, more so inside an imperial town's walls, until a crime withdraws it.");
	}
}
