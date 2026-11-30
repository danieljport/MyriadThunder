package com.myriadthunder.core;

/** 2.4.57 The lines of the sect events (world/SectEventRun), defined here so langdump writes them. */
public final class EventText {
	private EventText() {}

	public static void init() {
		String P = Lang.NS + "event.";
		Lang.def(P + "tide.begin", "The bell at the gate is ringing! A tide of beasts is coming down on the %s from the %s. Disciples, to the gate.");
		Lang.def(P + "tide.wave", "Wave %s of %s is at the gate.");
		Lang.def(P + "tide.last", "The last wave (%s of %s), and something great leads it.");
		Lang.def(P + "tide.leader", "Leader of the Tide");
		Lang.def(P + "tide.felled", "A beast of the tide falls: %s contribution. %s of this wave left.");
		Lang.def(P + "tide.held", "The tide is turned back from the gate. The sect pays %s contribution to those who stood there.");
		Lang.def(P + "tide.held.seen", "The tide is turned back from the gate.");
		Lang.def(P + "tide.ebbs", "The tide ebbs away into the dark, and the beasts that were left go with it.");
		Lang.def(P + "tide.aside", "The beasts turn aside before they reach the gate.");
		Lang.def(P + "spy.begin", "Word runs through the sect: a figure in dark robes was seen by the %s. Whoever finds them first, take them.");
		Lang.def(P + "spy.halls", "halls");
		Lang.def(P + "spy.name", "A figure in dark robes");
		Lang.def(P + "spy.seen", "%s has found the spy: a disciple of the %s! They draw.");
		Lang.def(P + "spy.caught", "The spy of the %s is taken. The sect pays %s contribution, and has harsh words for their sect.");
		Lang.def(P + "spy.escaped", "The spy of the %s is over the wall and gone.");
		Lang.def(P + "spy.unfound", "No one found the spy. Whatever they came for, they leave with it, and the %s will never say.");
		Lang.def(P + "visit.name", "Elder %s");
		Lang.def(P + "visit.sub", "A visiting elder of the %s");
		Lang.def(P + "visit.begin", "%s of the %s has come to visit, and waits in the %s. They may spare a disciple a word of guidance.");
		Lang.def(P + "visit.hello", "\"Your sect keeps a fine house. The %s sends its greetings. Ask, if there is something on your path that troubles you.\"");
		Lang.def(P + "visit.ask", "Ask for a word of guidance");
		Lang.def(P + "visit.ask.tip", "Insight comes faster for a while, as after a whole lecture, and their sect will think a little better of you.");
		Lang.def(P + "visit.ask.done", "They have already given you their word. Go and use it.");
		Lang.def(P + "visit.word", "The elder speaks a few plain words, and something you had been circling for months falls into place. Insight comes faster for %s minutes.");
		Lang.def(P + "visit.leaves", "%s takes their leave of the sect.");
	}
}
