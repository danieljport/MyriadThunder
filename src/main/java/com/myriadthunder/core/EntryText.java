package com.myriadthunder.core;

/** 2.4.54 The way into a sect: every line of the entry flow (world/EntryFlow, the creation screen), for langdump. */
public final class EntryText {
	private EntryText() {}

	public static void init() {
		Lang.def(Lang.NS + "entry.measure.opt", "Be measured");
		Lang.def(Lang.NS + "entry.measure.tip", "Learn your spirit root and your body. They were fixed at your birth.");
		Lang.def(Lang.NS + "entry.read.again", "\"Your reading, for %s: %s.\"");
		Lang.def(Lang.NS + "entry.bowl", "The watcher sets a bowl of water before you and has you breathe on it. The water stirs, and settles into a pattern.");
		Lang.def(Lang.NS + "entry.hand", "The reader lays two fingers on your wrist and sends a thread of qi through your meridians.");
		Lang.def(Lang.NS + "entry.stone", "You lay your palm on the measuring stone. It warms, and light runs through it.");
		Lang.def(Lang.NS + "entry.found", "A %s.");
		Lang.def(Lang.NS + "entry.title", "The reading");
		Lang.def(Lang.NS + "entry.measured", "Measured");
		Lang.def(Lang.NS + "entry.carriage.opt", "Take the sect's carriage to its testing ground");
		Lang.def(Lang.NS + "entry.carriage.tip", "Free: %s pays for those it may take. It sets you down at its gate.");
		Lang.def(Lang.NS + "entry.carriage.done", "The carriage sets you down at the gate of %s. The examiner waits by the proving ring.");
		Lang.def(Lang.NS + "entry.recruiter.none", "\"The office is shut today.\"");
		Lang.def(Lang.NS + "entry.camp.where", "\"Our great camp lies %s. If you mean to ride with us, ask its captain.\"");
		Lang.def(Lang.NS + "entry.recruiter.own", "\"One of ours. The office's ledger is open to you.\"");
		Lang.def(Lang.NS + "entry.recruiter.hello", "\"%s takes disciples from every town. Let me measure you, and the sect's carriage will take you to its gate.\"");
		Lang.def(Lang.NS + "entry.examiner.unread", "\"Before anything, let me see what heaven gave you.\"");
		Lang.def(Lang.NS + "entry.examiner.wait", "\"Not yet. Train a while, and come back in %s minutes.\"");
		Lang.def(Lang.NS + "entry.examiner.exceptional", "\"A reading like yours comes once in a generation. No assessment: the sect takes you as an inner disciple, and an elder will take you as their own.\"");
		Lang.def(Lang.NS + "entry.examiner.exceptional.opt", "Join as an inner disciple, under an elder");
		Lang.def(Lang.NS + "entry.examiner.working", "\"The work first. You are on %s; %s of three tasks done.\"");
		Lang.def(Lang.NS + "entry.examiner.poor", "\"A poor reading. The sect does not turn the poor away, but they earn their test. Three tasks in the outer court, each about three minutes: carry water, sweep, sort herbs. Then come back to me.\"");
		Lang.def(Lang.NS + "entry.examiner.poor.opt", "Begin the menial work");
		Lang.def(Lang.NS + "entry.chores.begun", "Stay in the outer court and work. The tasks are counted while you are there.");
		Lang.def(Lang.NS + "entry.nomaster", "You are an inner disciple. No elder of your path has room for another disciple just now: ask one again when a place opens.");
		Lang.def(Lang.NS + "entry.inner", "An inner disciple");
		Lang.def(Lang.NS + "entry.master", "Under %s");
		Lang.def(Lang.NS + "entry.chores.done", "The menial work is done. Go back to the examiner for the assessment.");
		Lang.def(Lang.NS + "entry.chores.one", "Task %s of 3 done. Next: %s.");
		Lang.def(Lang.NS + "entry.chores.bar", "Menial work: %s (%s s left of this task)");
		Lang.def(Lang.NS + "entry.noreroll", "Your root and body are fixed at birth. A measuring stone will read them.");
		Lang.def(Lang.NS + "entry.begin", "You begin on the %s path. Your spirit root is not yet known: a sect's liaison hut in the villages, a sect office in a town, or a sect's examiner will measure it. Press K for your cultivation, G to circulate, B for Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only while you do.");
		Lang.def(Lang.NS + "entry.begin.town", "You begin on the %s path. Your spirit root is not yet known: the recruiter of any sect office in this town will measure it. Press K for your cultivation, G to circulate, B for Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only while you do.");
		Lang.def(Lang.NS + "entry.start.arrive", "You find yourself in %s. Sect offices stand in this town, and their recruiters will read your spirit root and your body: ask at any of them.");
		Lang.def(Lang.NS + "entry.unknown", "Your spirit root and your body are fixed at birth, and not yet known to you. A sect's liaison hut in the villages, a sect office in a town, or a sect's examiner will measure them.");
		Lang.def(Lang.NS + "entry.root.unread", "Root not yet measured");
		Lang.def(Lang.NS + "entry.body.unread", "Not yet measured.");
		Lang.def(Lang.NS + "entry.grade.poor", "For %s the reading is poor. They will set you menial work first, and then their assessment.");
		Lang.def(Lang.NS + "entry.grade.fair", "For %s the reading is fair. Their assessment is open to you.");
		Lang.def(Lang.NS + "entry.grade.good", "For %s the reading is good. Their assessment is open to you.");
		Lang.def(Lang.NS + "entry.grade.exceptional", "For %s the reading is exceptional. They would take you as an inner disciple, under an elder, with no assessment.");
	}
}
