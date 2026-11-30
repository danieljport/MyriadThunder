package com.myriadthunder.core;

/** The lines of the tournaments and sieges (2.4.16): the sect, town and grand tournaments, the peak, the blessing and the wars that reach a gate. */
public final class TourneyText {
	private TourneyText() {}

	/** How many hints of the peak there are (peak.hint.0 and on). */
	public static final int HINTS = 20;

	public static void init() {
		String P = Lang.NS;
		Lang.def(P + "grand.waiver", "\"The champion of the grand tournament? The whole world watched you fight. You need no test of ours.\"");
		Lang.def(P + "grand.waiver.opt", "Join as an outer disciple, without the test");
		Lang.def(P + "grand.waiver.offer", "\"The champion of the grand tournament! You have shown the sect great promise. Ask, and you stand as %s: no trial, nothing more asked.\"");
		Lang.def(P + "grand.waiver.used", "The elders watched you win the grand tournament: a mark of promise.");
		Lang.def(P + "grand.waiver.won", "Every sect watched you win. Whichever you choose to join will take you without its entry test.");
		Lang.def(P + "grand.waiver.promote", "Your sect's elders watched you win. Ask an elder, and you are raised one rank as a mark of promise: no trial, nothing more asked.");
		Lang.def(P + "grand.waiver.top", "Your sect's elders watched you win, and honour you for it.");
		Lang.def(P + "tourney.champion", "\"The sect's champion! Nothing is left to fight for today.\"");
		Lang.def(P + "tourney.today", "The sect holds its tournament today. Ask an elder to enter: three bouts in the arena against the best of your rank, and a vault token for the champion.");
		Lang.def(P + "town.today", "The town tournament is held today at %s. Enter with the judge by the ring: three bouts against the other sects.");
		Lang.def(P + "town.tomorrow", "Tomorrow the town tournament is held at %s.");
		Lang.def(P + "town.wait", "\"The town tournament comes every five days. The next is in %s days.\"");
		Lang.def(P + "peak.found", "Above you, on the summit, is a ring of white stone with empty stands: the %s, where the grand tournament is fought every fifteen days.");
		Lang.def(P + "peak.invited", "The judge hands you a sealed invitation: the grand tournament is fought every fifteen days on the %s, %s.");
		Lang.def(P + "peak.judge", "\"I keep the lists of the grand tournament. Whoever finds this peak may fight on it.\"");
		Lang.def(P + "peak.onlooker", "\"Every fifteen days the strongest of the sects climb up here. Few others ever find the way.\"");
		Lang.def(P + "peak.today", "The grand tournament is fought today on the %s, %s. Speak to the judge by the ring.");
		Lang.def(P + "peak.today.unknown", "The grand tournament is fought today on a peak few have found. Win a town tournament for an invitation, or listen to what people say.");
		Lang.def(P + "peak.tomorrow", "Tomorrow the grand tournament is fought on the %s, %s.");
		Lang.def(P + "rel.siege.ours", "The %s have beaten us in the field %s times: this war will come to our own gate. Hold it, or the spirit vein will pay.");
		Lang.def(P + "rel.siege.theirs", "We have the upper hand over the %s: this time our raiders march on their own gate.");
		Lang.def(P + "rel.upper.ours", "We have the upper hand over the %s now. The next war between us will march on their gate.");
		Lang.def(P + "rel.upper.theirs", "The %s have the upper hand over us now. The next war between us will come to our own gate.");
		Lang.def(P + "res.blessed", "%s has won the tournament for the sect! Heaven smiles on our spirit vein: its qi runs %s%% stronger for %s days.");
		Lang.def(P + "res.blessed.line", "A champion's blessing: +%s%% qi for %s more days");
		Lang.def(P + "tourney.won", "Champion of the sect tournament");
		Lang.def(P + "tourney.won.sub", "Contribution +%s and a vault token");
		Lang.def(P + "town.won", "Champion of the town tournament");
		Lang.def(P + "town.won.sub", "Contribution +%s, qi crystals and an invitation");
		Lang.def(P + "grand.round.g0", "first bout");
		Lang.def(P + "grand.round.g1", "second bout");
		Lang.def(P + "grand.round.g2", "third bout");
		Lang.def(P + "grand.round.g3", "quarter-final");
		Lang.def(P + "grand.round.g4", "semi-final");
		Lang.def(P + "grand.round.g5", "final");
		Lang.def(P + "wind.south", "south");
		Lang.def(P + "wind.southwest", "south-west");
		Lang.def(P + "wind.west", "west");
		Lang.def(P + "wind.northwest", "north-west");
		Lang.def(P + "wind.north", "north");
		Lang.def(P + "wind.northeast", "north-east");
		Lang.def(P + "wind.east", "east");
		Lang.def(P + "wind.southeast", "south-east");
		Lang.def(P + "peak.way.exact", "%s, about %s blocks away");
		Lang.def(P + "peak.way.near", "not far to the %s");
		Lang.def(P + "peak.way.mid", "some way to the %s");
		Lang.def(P + "peak.way.far", "far to the %s");
		Lang.def(P + "peak.hint.0", "\"They say the strongest of the sects meet on a peak %s every fifteen days. I have never seen it myself.\"");
		Lang.def(P + "peak.hint.1", "\"Grandfather says there is a ring of white stone on a mountain %s, with judges sitting in it.\"");
		Lang.def(P + "peak.hint.2", "\"Gate report: every fifteen days a line of sect disciples goes up a summit %s. None of them say where they went.\"");
		Lang.def(P + "peak.hint.3", "\"One day I will fight on the summit %s, where the judges call the names of the strongest.\"");
		Lang.def(P + "peak.hint.4", "\"I fought on a peak %s, many years ago. Only those who find the way may fight there.\"");
		Lang.def(P + "peak.hint.5", "\"Half my customers vanish every fifteen days, off to a mountain %s. Bad for trade.\"");
		Lang.def(P + "peak.hint.6", "\"Did you hear? The grand tournament is fought every fifteen days on a peak %s, and nobody tells the same road.\"");
		Lang.def(P + "peak.hint.7", "\"Strangers ask me the road to the white stands. They sit on a peak %s, and I have never walked it.\"");
		Lang.def(P + "peak.hint.8", "\"If you find the white ring on a summit %s, you can see the judges' flags from far away.\"");
		Lang.def(P + "peak.hint.9", "\"Win the town tournament and the judge may hand you an invitation to the peak %s. I mean to earn one.\"");
		Lang.def(P + "peak.hint.10", "\"The stone ring is white, and the stands are empty but for the judges. A peak %s, I think.\"");
		Lang.def(P + "peak.hint.11", "\"Scarcely a soul in this town has seen the peak %s. Those who find it are the only ones who fight there.\"");
		Lang.def(P + "peak.hint.12", "\"My neighbour's son says a ring of white stone sits on a peak %s, and every fifteen days it fills.\"");
		Lang.def(P + "peak.hint.13", "\"Report from the south gate: torches on a summit %s, every fifteen days, and no one comes back talking.\"");
		Lang.def(P + "peak.hint.14", "\"The sects' best fight on a peak %s, and only those who find it may fight there. I aim to find it.\"");
		Lang.def(P + "peak.hint.15", "\"I have heard the crowd roar from a mountain %s. Only those who find it may fight there, they say.\"");
		Lang.def(P + "peak.hint.16", "\"Mum says the judges on the white stand never take sides, and the peak is %s!\"");
		Lang.def(P + "peak.hint.17", "\"Every fifteen days my stall empties: the sects march off to a peak %s, and nobody here knows the road.\"");
		Lang.def(P + "peak.hint.18", "\"The judges sit on a peak %s, and ask no one's sect.\"");
		Lang.def(P + "peak.hint.19", "\"There is a ring of white stone on a peak %s, and the stands rise steep around it. Few find it.\"");
	}
}
