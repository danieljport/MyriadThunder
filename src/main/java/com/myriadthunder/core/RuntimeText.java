package com.myriadthunder.core;

/**
 * Lines that the rules define only where they are spoken (Lang.dk), gathered here so that they reach the lang file
 * (2.4.16). A client joined to a dedicated server never runs the server's code, so without these it would show the
 * bare keys. Each text must stay exactly as at its Lang.dk, or Lang refuses the second definition.
 */
public final class RuntimeText {
	private RuntimeText() {}

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "hall.why.full", "You are still full. Come back in %s min.");
		Lang.def(P + "hall.why.rank", "This table is laid for the %s and above.");
		Lang.def(P + "hall.why.sect", "The stewards serve only the sect's own disciples.");
		Lang.def(P + "jump.why.peak", "Only from the Peak of your realm may you challenge the master above it.");
		Lang.def(P + "jump.why.top", "No region lies above yours.");
		Lang.def(P + "master.cannot", "Your master would teach you the %s, but it is not for you: %s");
		Lang.def(P + "master.line", "Master: %s (%s). Favour %s.");
		Lang.def(P + "master.taught", "Your master hands down the %s. Practise it from the Methods tab.");
		Lang.def(P + "master.why.elder", "Only elders take personal disciples.");
		Lang.def(P + "master.why.has", "You already have a master. Leave them first.");
		Lang.def(P + "master.why.rank", "Only a %s or above may be taken as a personal disciple here.");
		Lang.def(P + "master.why.sect", "Elders take personal disciples only from their own sect.");
		Lang.def(P + "master.why.weak", "\"There is nothing more I can teach you.\"");
		Lang.def(P + "physique.roll.dormant", "Something stirs in your blood, then sleeps again: an Unknown body.");
		Lang.def(P + "physique.roll.kept", "Your blood stirs (%s) but settles back. You keep your %s.");
		Lang.def(P + "physique.roll.new", "Your blood answers: %s.");
		Lang.def(P + "sig.defect.norival", "Only the sworn rival of your sect would take a deserter.");
		Lang.def(P + "sig.defect.offer", "A disciple of our rival, at our gate? Come over, and we take you with a Betrayal mark. Half of what your old sect owed you comes with you; they will hunt you after.");
		Lang.def(P + "sig.defect.opt", "Defect, with a Betrayal mark");
		Lang.def(P + "sig.entry.bloodmoon", "The cult takes those who have slain %s foes above their own realm (you have %s).");
		Lang.def(P + "sig.entry.phoenix", "The phoenix answers only a Fire-only root or the Nine Yang Body.");
		Lang.def(P + "sig.entry.poison", "The valley takes alchemists of level %s.");
		Lang.def(P + "sig.entry.soul", "The hall takes those whose balance has sunk to %s or below (Yin).");
		Lang.def(P + "sig.entry.taijisword", "The palace opens to one who has held the Taiji balance for three hours unbroken (%s minutes so far).");
		Lang.def(P + "sig.entry.wind", "The brotherhood takes those who have belonged to no sect for two hours (%s minutes so far).");
		Lang.def(P + "sig.trial.opt", "Stand a Body Trial in the arena");
		Lang.def(P + "sig.trial.tip", "Break a trial puppet of your own strength within 60 seconds. A win raises your physique's purity.");
		Lang.def(P + "sig.trial.member", "Only disciples of the Iron Mountain Fist Hall stand the Body Trials.");
		Lang.def(P + "sig.trial.wait", "Your body still aches from the last trial: %s minutes more.");
		Lang.def(P + "why.ability.known", "You already know it.");
		Lang.def(P + "why.ability.notknown", "You do not know that ability.");
		Lang.def(P + "why.ability.slot", "That slot is not open yet.");
		Lang.def(P + "why.ability.taiji", "Only the Taiji state can learn a Taiji ability.");
		Lang.def(P + "why.ability.unknown", "No such ability.");
		Lang.def(P + "why.method.comprehend_realm", "Comprehension opens at Heavenly Being.");
		Lang.def(P + "why.method.comprehended", "You have already raised this method once.");
		Lang.def(P + "why.method.core", "A martial method refuses anyone who has formed a golden core.");
		Lang.def(P + "why.method.insight", "Needs %s insight.");
		Lang.def(P + "why.method.ismain", "That is your main method.");
		Lang.def(P + "why.method.known", "You already know it.");
		Lang.def(P + "why.method.martial", "A martial method. The cultivation path cannot practise it.");
		Lang.def(P + "why.method.nineyang", "Your Nine Yang Body refuses a Yin method.");
		Lang.def(P + "why.method.nineyin", "Your Nine Yin Meridians refuse a Yang method.");
		Lang.def(P + "why.method.qi", "A method of the Qi path. The martial path cannot practise it.");
		Lang.def(P + "why.method.root", "Needs a %s root.");
		Lang.def(P + "why.method.sect", "Only members of %s may practise it.");
		Lang.def(P + "why.method.slot", "That supporting slot is not open yet.");
		Lang.def(P + "why.method.taiji", "Only the Taiji state can take in this method.");
		Lang.def(P + "why.method.top", "It cannot rise higher.");
		Lang.def(P + "why.method.unknown", "You do not know that method.");
		Lang.def(P + "why.points.cap", "Your Heavenly Dao Body goes no further on the martial path.");
		Lang.def(P + "why.points.full", "Every point of this region is open.");
		Lang.def(P + "why.points.mxp", "Needs %s martial experience.");
		Lang.def(P + "why.points.path", "Only the martial path opens pressure points.");
		Lang.def(P + "why.points.realm", "This region opens at %s.");
		Lang.def(P + "why.points.unknown", "No such region.");
		Lang.def(P + "why.talisman.body", "Your body refuses talismans.");
		Lang.def(P + "why.talisman.sect", "This talisman answers only to disciples of %s.");
	}
}
