package com.myriadthunder.core;

/** The lines of the 2.4.12 cultivation fixes (Daniel, 2026-11-13). Defined here so langdump carries them. */
public final class CultText {
	private CultText() {}

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "epiphany.start", "Sudden enlightenment! For one minute your cultivation runs ten times as fast.");
		Lang.def(P + "epiphany.line", "Sudden enlightenment: cultivation x10, %s s left");
		Lang.def(P + "herb.eaten", "You eat the herb: %s seconds' worth of cultivation.");
	}
}
