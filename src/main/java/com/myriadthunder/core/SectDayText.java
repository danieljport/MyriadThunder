package com.myriadthunder.core;

/** The lines of life in the sect (2.4.12, feature 7): lectures, festivals, the tournament and what people are doing. */
public final class SectDayText {
	private SectDayText() {}

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "lecture.start", "%s begins the lecture. Stay in the hall to the end to take it in.");
		Lang.def(P + "lecture.topic", "The topic: %s.");
		Lang.def(P + "lecture.topic.q0", "the three breaths of the lower dantian");
		Lang.def(P + "lecture.topic.q1", "circulating qi through the Small Heavenly Orbit");
		Lang.def(P + "lecture.topic.q2", "the twelve primary meridians and their rivers");
		Lang.def(P + "lecture.topic.q3", "why the mind must rest before qi moves");
		Lang.def(P + "lecture.topic.q4", "sinking the qi down to the dantian");
		Lang.def(P + "lecture.topic.q5", "the five elements and their cycles");
		Lang.def(P + "lecture.topic.q6", "the generating cycle of the five elements");
		Lang.def(P + "lecture.topic.q7", "the destructive cycle of the five elements");
		Lang.def(P + "lecture.topic.q8", "reading the qi of heaven and earth");
		Lang.def(P + "lecture.topic.q9", "the stillness of the lake and its depths");
		Lang.def(P + "lecture.topic.q10", "how insight deepens with each breakthrough");
		Lang.def(P + "lecture.topic.q11", "comprehension of the Dao in ordinary things");
		Lang.def(P + "lecture.topic.q12", "the Taiji balance of yin and yang");
		Lang.def(P + "lecture.topic.q13", "guarding the heart against demons");
		Lang.def(P + "lecture.topic.q14", "bearing the heavenly tribulation with a calm mind");
		Lang.def(P + "lecture.topic.q15", "refining herbs into pills at the furnace");
		Lang.def(P + "lecture.topic.q16", "the grades of pills and their dangers");
		Lang.def(P + "lecture.topic.q17", "laying out a formation to hold qi");
		Lang.def(P + "lecture.topic.q18", "the sealing array at the sect's core");
		Lang.def(P + "lecture.topic.q19", "how a sudden enlightenment comes about");
		Lang.def(P + "lecture.topic.b0", "bones that harden under training");
		Lang.def(P + "lecture.topic.b1", "tendons that stretch and spring back");
		Lang.def(P + "lecture.topic.b2", "stances that root the feet to the earth");
		Lang.def(P + "lecture.topic.b3", "blood qi and the rhythm of the heart");
		Lang.def(P + "lecture.topic.b4", "enduring the long hours of the drill");
		Lang.def(P + "lecture.topic.b5", "pain as a teacher of the body");
		Lang.def(P + "lecture.topic.b6", "the iron body and its three layers");
		Lang.def(P + "lecture.topic.b7", "holding the breath under a stone's weight");
		Lang.def(P + "lecture.topic.b8", "the strikes of the fist and the palm");
		Lang.def(P + "lecture.topic.b9", "the turning of the hips in a blow");
		Lang.def(P + "lecture.topic.b10", "lifting stones to strengthen the back");
		Lang.def(P + "lecture.topic.b11", "the sparring ring and what it teaches");
		Lang.def(P + "lecture.topic.b12", "the spear and its long reach");
		Lang.def(P + "lecture.topic.b13", "footwork that carries a fighter through a crowd");
		Lang.def(P + "lecture.topic.b14", "the heart's rhythm in a long fight");
		Lang.def(P + "lecture.topic.b15", "clearing the blood after a hard bout");
		Lang.def(P + "lecture.topic.b16", "the healing of wounds in the body");
		Lang.def(P + "lecture.topic.b17", "the vajra stance that cannot be moved");
		Lang.def(P + "lecture.topic.b18", "the hundred blows of the iron fist");
		Lang.def(P + "lecture.topic.b19", "sweat and stillness on the training ground");
		Lang.def(P + "lecture.notice", "A notice on the board: %s lectures in the main hall tomorrow evening.");
		Lang.def(P + "lecture.today", "A notice on the board: %s lectures in the main hall this evening.");
		Lang.def(P + "lecture.done", "The lecture ends. What %s said stays with you: insight and comprehension come %s times as fast for %s minutes.");
		Lang.def(P + "lecture.method", "Between the lines you grasp the whole of the %s.");
		Lang.def(P + "lecture.fragment", "Between the lines you catch a fragment of the %s.");
		Lang.def(P + "lecture.line", "Lecture: insight x%s, %s s left");
		Lang.def(P + "festival.founding", "Founding Day! The dining halls lay a feast that lasts twice as long, and the market takes a quarter off its prices.");
		Lang.def(P + "festival.ancestor", "The Ancestor Rite. A bow at the ancestral tablets today gives twice the clarity, and the sect gathers at the shrine at mid-morning.");
		Lang.def(P + "festival.tournament", "Tournament Day. Ask an elder to enter the sect's tournament: three bouts in the arena against the best of your rank, and a vault token for the champion.");
		Lang.def(P + "festival.rite", "On the day of the Ancestor Rite the ancestors are near: the clarity lasts twice as long.");
		Lang.def(P + "market.founding", "\"Founding Day! A quarter off everything on the stall.\"");
		Lang.def(P + "tourney.opt", "Enter the sect tournament: bout %s of %s");
		Lang.def(P + "tourney.done", "You have fought in today's tournament.");
		Lang.def(P + "tourney.tip", "A bout against %s. Lose, and you are out for today.");
		Lang.def(P + "tourney.win", "You win your bout in the sect tournament. The vault pays %s contribution. Speak to an elder for the next.");
		Lang.def(P + "tourney.lose", "You are beaten. The sect applauds the bout all the same.");
		Lang.def(P + "day.meal", "They look up from their bowl.");
		Lang.def(P + "day.lesson", "\"The lesson has begun. Find a place and listen.\"");
		Lang.def(P + "day.meditate", "They open their eyes slowly, still half in meditation.");
		Lang.def(P + "day.spar", "They lower their guard, breathing hard from the sparring.");
		Lang.def(P + "day.read", "They mark their place in the scripture before answering.");
		Lang.def(P + "day.lecture", "\"Hush. The elder is lecturing.\"");
		Lang.def(P + "day.festival", "\"A good day for the sect, is it not?\"");
		Lang.def(P + "day.sleep", "They stir, and blink at you. \"It is the middle of the night.\"");
		Lang.def(P + "day.watch", "\"On watch. Nothing comes past this gate tonight that I have not seen.\"");
		// 2.4.56: the duty roster (world/SectDuty)
		Lang.def(P + "duty.chores", "Today's duty: the morning chores, after breakfast, in the fields, the pens or the dining hall.");
		Lang.def(P + "duty.watch", "Today's duty: the night watch, at a gate from dusk for the first two hours of the night.");
		Lang.def(P + "duty.none", "No duty today: the day is your own once the lessons and meals are kept.");
		Lang.def(P + "duty.go.chores", "The morning chores: go to the fields, the pens or the dining hall.");
		Lang.def(P + "duty.go.watch", "The night watch: go to one of the gates.");
		Lang.def(P + "duty.bar", "Duty: %s s of %s");
		Lang.def(P + "duty.done", "Your duty is done for today: %s contribution.");
	}
}
