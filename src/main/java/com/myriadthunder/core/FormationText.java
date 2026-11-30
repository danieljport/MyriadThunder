package com.myriadthunder.core;

/** 2.4.25: the text of player-built formations (array cores and paper talismans). */
public final class FormationText {
	private FormationText() {}

	public static final String P = Lang.NS + "formation.";

	static void init() {
		for (String t : new String[]{"barrier", "attack", "healing", "sealing"}) Lang.def(P + "type." + t, switch (t) {
			case "barrier" -> "Barrier Formation";
			case "attack" -> "Killing Formation";
			case "healing" -> "Healing Formation";
			default -> "Sealing Formation";
		});
		Lang.def(P + "tier.1", "a sleeping core");
		Lang.def(P + "tier.2", "a single-core formation");
		Lang.def(P + "tier.3", "a full array, ringed with inlay");
		Lang.def(P + "sleeps", "It sleeps. Set %s to %s qi crystals within three blocks of the core (%s so far). Ring it with array inlay at five blocks for a full array.");
		Lang.def(P + "reach", "%s, set by %s. It reaches %s blocks, with a strength of %s.");
		Lang.def(P + "does.barrier", "No one passes it but its owner, the people it lets in, anyone carrying its token%s. Creatures that mean harm are thrown out.");
		Lang.def(P + "does.sect", " and members of %s");
		Lang.def(P + "does.attack", "It strikes every creature that means harm within its reach, every two seconds.");
		Lang.def(P + "does.healing", "Within its reach wounds close, and poison and withering are drawn out.");
		Lang.def(P + "does.sealing", "A creature caught within its reach cannot leave it, and moves as if through mud.");
		Lang.def(P + "allowed", "Let in: %s.");
		Lang.def(P + "nobody", "It lets no one else in.");
		Lang.def(P + "opt.near", "Let in the people near you");
		Lang.def(P + "opt.near.tip", "Everyone within eight blocks of you is let in.");
		Lang.def(P + "opt.sect", "Let my sect pass: %s");
		Lang.def(P + "opt.on", "yes");
		Lang.def(P + "opt.off", "no");
		Lang.def(P + "opt.token", "Bind a formation token");
		Lang.def(P + "opt.token.tip", "A blank formation token in your pack is bound to this barrier: whoever carries it passes.");
		Lang.def(P + "opt.turn", "Turn the barrier");
		Lang.def(P + "opt.turn.tip", "Every token bound before no longer opens it.");
		Lang.def(P + "opt.strike", "Strike %s off");
		Lang.def(P + "token.name", "Formation token: %s");
		Lang.def(P + "token.none", "You carry no blank formation token.");
		Lang.def(P + "token.bound", "The token is bound to the barrier.");
		Lang.def(P + "turned", "The barrier turns: the old tokens are dead.");
		Lang.def(P + "kept.out", "A barrier formation turns you back.");
		Lang.def(P + "only.owner", "Only %s can set this formation's ways.");
		Lang.def(P + "talisman.barrier", "The talisman burns away and a ward closes round you.");
		Lang.def(P + "talisman.attack", "The talisman flies and strikes.");
		Lang.def(P + "talisman.attack.none", "Nothing that means harm is in sight.");
		Lang.def(P + "talisman.healing", "The talisman burns away and your wounds close.");
		Lang.def(P + "talisman.sealing", "The talisman binds the creature where it stands.");
		Lang.def(P + "talisman.sealing.none", "No creature is in reach to seal.");
	}
}
