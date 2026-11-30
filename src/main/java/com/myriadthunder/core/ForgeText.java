package com.myriadthunder.core;

/** 2.4.30: the text of the forge and of Formations II. */
public final class ForgeText {
	private ForgeText() {}

	public static final String P = Lang.NS + "forge.", F = Lang.NS + "formation2.";

	static void init() {
		Lang.def(P + "title", "Spirit forge");
		Lang.def(P + "hold", "Hold a spirit weapon or a piece of spiritual gear to work it, or forge new gear from metal.");
		Lang.def(P + "held", "In your hand: %s, purity %s.");
		Lang.def(P + "reforge", "Reforge into %s (%s %s qi crystals)");
		Lang.def(P + "reforge.max", "Heaven Gold cannot be bettered by any forge under heaven.");
		Lang.def(P + "temper", "Temper it again (%s %s qi crystals)");
		Lang.def(P + "temper.tip", "The better of the old purity and the new is kept.");
		Lang.def(P + "socket", "Set a tier %s beast core in a free socket");
		Lang.def(P + "socket.tip", "Each tier of core adds a little: damage on a weapon, qi on gear. A core once set stays.");
		Lang.def(P + "socket.set", "The core sinks into the metal.");
		Lang.def(P + "gear", "Forge spiritual gear");
		Lang.def(P + "gear.line", "%s (%s %s, one %s qi crystal)");
		Lang.def(P + "gear.none", "You have not the metal for any piece. Each needs its ingots (or jade) and one qi crystal.");
		Lang.def(P + "gear.choose", "Which piece? The forge works it at once.");
		Lang.def(P + "busy", "The forge is already at work.");
		Lang.def(P + "thermal", "A thermal array keeps this forge hot: the heat falls slower and its band is wider.");
		Lang.def(P + "done", "Forged: %s, purity %s.");
		Lang.def(P + "kept", "The new purity (%s) is no better; the piece keeps its %s.");
		Lang.def(P + "tooltip", "Purity %s, sockets %s of %s filled");
		Lang.def(P + "screen.heat", "Heat");
		Lang.def(P + "screen.hammer", "Hammer");
		Lang.def(P + "screen.bellows", "Bellows (B)");
		Lang.def(P + "screen.strike", "Strike (Space)");
		Lang.def(P + "screen.quench", "Quench (Space)");
		Lang.def(P + "screen.help", "Pump the bellows to keep the heat in the gold band. Strike as the mark crosses the gold. Last, quench at a cherry red.");
		Lang.def(P + "screen.strikes", "Strike %s of %s");
		Lang.def(P + "screen.quenching", "Quench as the glow turns cherry red");

		Lang.def(F + "type.thermal", "Thermal array");
		Lang.def(F + "type.tribulation", "Tribulation array");
		Lang.def(F + "type.sacrifice", "Sacrifice array");
		Lang.def(F + "does.thermal", "It keeps a spirit forge or a pill furnace within its reach hot: the forge holds its heat, and brews finish a quarter sooner.");
		Lang.def(F + "does.tribulation", "It takes %s of each heavenly bolt that falls within its reach. Lean on it more than %s tribulations in a row and your foundation pays.");
		Lang.def(F + "does.sacrifice.orthodox", "Orthodox: offerings become boons (regeneration and luck, clear skies for great ones) and merit for your sect.");
		Lang.def(F + "does.sacrifice.demonic", "Demonic: offerings become qi at once, as minutes of your own meditation.");
		Lang.def(F + "does.sacrifice.how", "Offer what you hold, or slay a creature within its reach. Today you have drawn %s of %s minutes.");
		Lang.def(F + "opt.offer", "Offer what you hold");
		Lang.def(F + "opt.offer.none", "Hold something with qi: a crystal, herb, pill, beast core, spirit weapon or gear.");
		Lang.def(F + "opt.way", "Way: %s (change)");
		Lang.def(F + "way.orthodox", "orthodox");
		Lang.def(F + "way.demonic", "demonic");
		Lang.def(F + "opt.focus", "Focus: %s (change)");
		Lang.def(F + "focus.-1", "spread wide (reach +4, strength -25%)");
		Lang.def(F + "focus.0", "even");
		Lang.def(F + "focus.1", "drawn in (reach -4, strength +25%)");
		Lang.def(F + "nested", "%s other cores within reach strengthen it.");
		Lang.def(F + "offered", "The array takes the offering: %s minutes.");
		Lang.def(F + "offered.qi", "The array takes the offering: %s minutes of meditation flow into you.");
		Lang.def(F + "offered.boon", "The array takes the offering: %s minutes of boons, and %s merit to your sect.");
		Lang.def(F + "offered.capped", "The array is sated for today.");
		Lang.def(F + "trib.held", "The tribulation array takes %s of each bolt.");
		Lang.def(F + "trib.paid", "You leaned on the array once too often: your foundation weakens.");
	}
}
