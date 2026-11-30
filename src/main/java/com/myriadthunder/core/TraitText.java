package com.myriadthunder.core;

/** 2.4.27: the text of elemental and path traits. */
public final class TraitText {
	private TraitText() {}

	public static final String P = Lang.NS + "trait.";

	static void init() {
		Lang.def(P + "blink", "Your lightning root knows Lightning Step: set it in an ability slot to blink across ten blocks.");
		Lang.def(P + "wary", "The guards of %s watch you warily: the demonic path is not welcome in their outer court.");
		Lang.def(Lang.NS + "flight.free", "Your soul has grown so light that the air bears you of itself. Flying costs you nothing now.");
		Lang.def(P + "wary.enter", "The guards of %s turn to watch you. They know the demonic path when they see it.");
	}
}
