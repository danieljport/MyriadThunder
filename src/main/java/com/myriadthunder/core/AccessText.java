package com.myriadthunder.core;

/** 2.4.55 Closed doors and guards: the words of world/Access, for langdump. */
public final class AccessText {
	private AccessText() {}

	public static void init() {
		String P = Lang.NS + "access.";
		Lang.def(P + "closed", "The sect's array turns you back. %s is closed to outsiders.");
		Lang.def(P + "rank", "%s is for %s and above.");
		Lang.def(P + "gate.unread", "The guards at the gate of %s turn you back: the gate opens to those whose root has been read. The gate guard will read it.");
		Lang.def(P + "gate.guard", "\"The gate opens to those whose root has been read. Give me your wrist.\"");
		Lang.def(P + "mortal", "The guards of %s turn you back: its grounds are for cultivators. Press K to begin your cultivation.");
		Lang.def(P + "escort", "%s A guard shows you the way out (%s s).");
		Lang.def(P + "moved", "The guard sees you out to open ground.");
		Lang.def(P + "nowhere", "No open ground is near enough. Walk out the way you came, or ask an operator for /myriad doors open.");
		Lang.def(P + "free", "Nothing holds you here: every way out is open to you.");
		Lang.def(P + "doors.open", "Every sect door and array is open to everyone until the server restarts, or until /myriad doors shut.");
		Lang.def(P + "doors.shut", "The sects' doors and arrays keep their rule again.");
	}
}
