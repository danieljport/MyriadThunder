package com.myriadthunder.core;

/** The lines of relations between sects (2.4.14): standing, wars and truces, spies, the grand tournament. */
public final class RelationsText {
	private RelationsText() {}

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "rel.war.news", "The sect is at war with the %s. The mission board wants fighters.");
		Lang.def(P + "rel.war", "War! The %s and the %s are at war for %s days. Their raiders will come for the sect's camps, and the mission board wants fighters.");
		Lang.def(P + "rel.truce.draw", "A truce with the %s. Neither side gave way, and no tribute is paid.");
		Lang.def(P + "rel.truce.lost", "A truce with the %s. Our sect lost more disciples, and the vault pays them tribute.");
		Lang.def(P + "rel.truce.won", "A truce with the %s. They lost more disciples, and their tribute fills our vault.");
		Lang.def(P + "rel.line.war", "%s: at war");
		Lang.def(P + "rel.line", "%s: %s (%s)");
		Lang.def(P + "rel.mission.war", "Fight in the war against the %s (+%s)");
		Lang.def(P + "rel.mission.war.tip", "Defeat %s of their raiders. They come for the sect's camps.");
		Lang.def(P + "rel.mission.spy", "Spy on the %s (+%s)");
		Lang.def(P + "rel.mission.spy.tip", "Take their robe, walk into their sect, reach the ground floor of their library, and come back. Keep away from their elders: they see through robes.");
		Lang.def(P + "rel.spy.robe", "The steward hands you a robe of the %s. Wear it, and their outer court will take you for one of their own.");
		Lang.def(P + "rel.spy.done", "You learn the shelves of the %s's library by heart. Now get home and report.");
		Lang.def(P + "rel.spy.caught", "An elder of the %s sees through the robe! It is torn from you, your sect is fined %s contribution, and the two sects think the worse of each other.");
		Lang.def(P + "rel.spy.rumour", "Word in the sect: someone in our robes has been asking too many questions. The %s keep looking over their shoulders.");
		Lang.def(P + "rel.spy.ask", "Question them");
		Lang.def(P + "rel.spy.ask.tip", "There is a spy in the sect. Ask who taught them, and watch their eyes.");
		Lang.def(P + "rel.spy.clean", "They answer at once, with names and dates. Whoever the spy is, it is not them.");
		Lang.def(P + "rel.spy.unmasked", "They hesitate a moment too long, then draw. A spy of the %s!");
		Lang.def(P + "rel.spy.won", "The spy is taken. The sect pays %s contribution, and has harsh words for the %s.");
		Lang.def(P + "rel.spy.fled", "The spy breaks away and is over the wall before anyone can stop them.");
		Lang.def(P + "grand.today", "The grand tournament is held today at %s. The sects send their disciples: enter with the judge by the ring.");
		Lang.def(P + "grand.tomorrow", "Tomorrow the grand tournament is held at %s. Every sect sends disciples; you may enter.");
		Lang.def(P + "grand.wait", "\"The grand tournament comes every fifteen days. The next is in %s days.\"");
		Lang.def(P + "grand.nosect", "\"The town tournament is for the sects' disciples. Join a sect, and come back.\"");
		Lang.def(P + "grand.out", "\"You are out of this tournament. Come back next time.\"");
		Lang.def(P + "grand.champion", "\"The champion! Nothing is left to fight for today.\"");
		Lang.def(P + "grand.fight", "Fight your %s against a disciple of the %s");
		Lang.def(P + "grand.fight.tip", "Each win pays contribution and raises your sect's standing with theirs. Lose, and you are out.");
		Lang.def(P + "grand.win", "You win your %s. Contribution +%s. Speak to the judge for the next bout.");
		Lang.def(P + "grand.lose", "You are beaten in your %s. The crowd applauds; there is always the next tournament.");
		Lang.def(P + "grand.judge", "\"I keep the grand tournament's lists.\"");
		Lang.def(P + "rel.spy.seen", "Seen through!");
		Lang.def(P + "rel.spy.name", "Spy of the %s");
		Lang.def(P + "grand.round.0", "quarter-final");
		Lang.def(P + "grand.round.1", "semi-final");
		Lang.def(P + "grand.round.2", "final");
		Lang.def(P + "grand.foe", "Disciple of the %s");
		Lang.def(P + "grand.won", "Champion of the grand tournament");
		Lang.def(P + "grand.won.sub", "Contribution +%s, qi crystals and a treasure");
	}
}
