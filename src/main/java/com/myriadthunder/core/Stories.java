package com.myriadthunder.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 2.4.37 (plan section 7): the hidden storylines' engine. Each sect keeps one story. Talk in the sect long enough and
 * someone lets a hint slip (1 talk in HINT_ODDS); from then on the story has a page in the Wanderer's Journal, and its
 * clues are found by asking the right person or standing in the right place (some only at night). With every clue
 * found, the way in is known. The ways in, the confrontations and the choices come with the dungeons (2.4.38) and the
 * story waves after. A story is live only once its words are written (LIVE).
 */
public final class Stories {
	private Stories() {}

	public enum Reward { LOST, FORBIDDEN, RELIC }
	public enum Where { TALK, PLACE }

	/** A clue: told by a member with this role, or found standing in this zone; some only at night. */
	public record Clue(Where kind, String where, boolean night) {}

	public record Story(String id, String sect, Reward reward, Clue... clues) {}

	static Clue talk(String role) { return new Clue(Where.TALK, role, false); }
	static Clue place(String zone) { return new Clue(Where.PLACE, zone, false); }
	static Clue night(String zone) { return new Clue(Where.PLACE, zone, true); }

	/** One talk in this many lets a hint slip. */
	public static final int HINT_ODDS = 12;
	/** Progress bits on the cultivator: the hint heard, each clue, the way in known. */
	public static final int HEARD = 1, CLUE0 = 2, WAY = 1 << 8;

	public static final Map<String, Story> BY_SECT = new LinkedHashMap<>();
	static void add(Story s) { BY_SECT.put(s.sect(), s); }
	static {
		add(new Story("ancestor_descent", "soul", Reward.FORBIDDEN, night("shrine"), talk("beastkeeper"), place("library")));
		add(new Story("merit_theft", "sword", Reward.LOST, talk("mission"), night("hall"), place("library")));
		add(new Story("chained_storm", "thunder", Reward.RELIC, place("field"), talk("forge"), talk("shrine")));
		add(new Story("unquenched_furnace", "furnace", Reward.LOST, place("alchemy"), night("hall"), talk("vault")));
		add(new Story("stolen_destiny", "bagua", Reward.LOST, place("field"), talk("library"), night("veinrooms")));
		add(new Story("forgotten_foundation", "ironmountain", Reward.LOST, place("library"), talk("beastkeeper"), talk("library")));
		add(new Story("longevity_cost", "cauldron", Reward.FORBIDDEN, talk("mission"), place("alchemy"), night("coreyard")));
		add(new Story("hollow_elders", "evergreen", Reward.FORBIDDEN, talk("shrine"), place("herbs"), night("hall")));
		add(new Story("frozen_court", "frost", Reward.LOST, place("field"), talk("examiner"), night("shrine")));
		add(new Story("spring_beneath", "verdant", Reward.LOST, talk("library"), place("herbs"), night("field")));
		add(new Story("red_moon_covenant", "bloodmoon", Reward.FORBIDDEN, talk("gate"), night("shrine"), place("hall")));
		add(new Story("king_gu", "poison", Reward.RELIC, place("herbs"), talk("alchemy"), night("vault")));
		add(new Story("two_masters", "tigercrane", Reward.LOST, place("arena"), talk("library"), place("hall")));
		add(new Story("road_that_moves", "wind", Reward.LOST, talk("gate"), night("field"), talk("mission")));
		add(new Story("severed_half", "taijisword", Reward.LOST, place("hall"), talk("arena"), night("field")));
		add(new Story("star_held_back", "starpalace", Reward.LOST, night("field"), talk("library"), night("peak")));
		add(new Story("silent_bell", "vajra", Reward.LOST, talk("gate"), place("shrine"), night("hall")));
		add(new Story("burned_generation", "phoenix", Reward.LOST, place("hall"), talk("shrine"), talk("library")));
		add(new Story("drowned_throne", "dragon", Reward.RELIC, night("field"), talk("vault"), place("hall")));
	}

	/**
	 * Where each story ends (2.4.38, Daniel 2026-11-19): eight under the sect in a dungeon (new sects only, PLAN_V 12,
	 * its sanctum), the other eleven in a place the sect already has.
	 */
	public static final java.util.Set<String> DUNGEON = java.util.Set.of("soul", "furnace", "cauldron", "bagua", "ironmountain", "frost", "dragon", "taijisword");
	static final Map<String, Clue> CLIMAX = Map.ofEntries(
		Map.entry("sword", place("library")), Map.entry("thunder", night("field")), Map.entry("tigercrane", place("arena")),
		Map.entry("wind", night("field")), Map.entry("vajra", place("shrine")), Map.entry("evergreen", night("herbs")),
		Map.entry("starpalace", night("peak")), Map.entry("verdant", place("herbs")), Map.entry("bloodmoon", night("shrine")),
		Map.entry("poison", night("vault")), Map.entry("phoenix", place("hall")));
	public static Clue climax(Story s) { return DUNGEON.contains(s.sect()) ? place("sanctum") : CLIMAX.get(s.sect()); }
	public static boolean dungeon(Story s) { return DUNGEON.contains(s.sect()); }

	/** More progress bits: the story ended, ended the dark way, and a dungeon's guards beaten. */
	public static final int DONE = 1 << 9, DARK = 1 << 10, GUARDS = 1 << 11;
	/** 2.4.44: the way in opened (its puzzle solved, its deed done). */
	public static final int SOLVED = 1 << 12;
	/** The confrontation: the foe this many realms above you, for this long; a dungeon's guard a little below. A lost fight may be tried again after RETRY ticks. †*/
	public static final double FOE_GAP = 0.3, GUARD_GAP = -0.2;
	public static final int FOE_SECONDS = 180, GUARD_SECONDS = 120, RETRY = 600;
	/** The ending's reward: crystals of the sect's grade, seconds of insight at your realm, standing. † */
	public static final int CACHE_CRYSTALS = 6;
	public static final double ENDING_INSIGHT_S = 1800, LIGHT_REP = 25, DARK_REP = -10;

	/** The sect's story, or null; null too until its words are written. */
	public static Story of(String sect) {
		Story s = sect == null ? null : BY_SECT.get(sect);
		return s != null && live(s) ? s : null;
	}

	public static boolean live(Story s) { return Lang.has(key(s, "title")) && Lang.has(key(s, "clue." + s.clues().length)); }

	public static String key(Story s, String part) { return P + s.id() + "." + part; }

	public static boolean heard(int bits) { return (bits & HEARD) != 0; }
	public static boolean found(int bits, int i) { return (bits & (CLUE0 << i)) != 0; }
	public static int find(int bits, int i) { return bits | (CLUE0 << i); }
	public static boolean all(Story s, int bits) { for (int i = 0; i < s.clues().length; i++) if (!found(bits, i)) return false; return true; }
	public static int count(Story s, int bits) { int n = 0; for (int i = 0; i < s.clues().length; i++) if (found(bits, i)) n++; return n; }

	/** The clue this person or place gives now, or -1. role or zone null when not applicable. */
	public static int clueAt(Story s, int bits, Where kind, String what, boolean night) { return clueAt(s, bits, kind, what, night, Clue::where); }

	/** As above, where a sect without the clue's person or place gives it elsewhere (where maps a clue to its place in this sect). */
	public static int clueAt(Story s, int bits, Where kind, String what, boolean night, java.util.function.Function<Clue, String> where) {
		if (!heard(bits) || what == null) return -1;
		for (int i = 0; i < s.clues().length; i++) {
			Clue c = s.clues()[i];
			if (!found(bits, i) && c.kind() == kind && what.equals(where.apply(c)) && (!c.night() || night)) return i;
		}
		return -1;
	}

	/* ------------------------------------------------------------------ the arts (2.4.39 on, a wave at a time) */

	public static final double DEVOUR_HEAL = 0.25;          // † Soul Devour: health taken back when it kills
	public static final int HAUNT_MAX = 10;                 // † one haunting soul a use; one fades each day
	public static final int HAUNT_EVERY = 60;               // † seconds between the dead's visits at night
	public static final double CRACK = 0.10;                // † Ten-Thousand Blades Return: the held blade loses this share of its durability a use
	public static final int BOLT_DELAY = 30;                // † Unchained Tribulation: ticks before heaven answers where you stood
	public static final double BOLT_RADIUS = 2.5, BOLT_HIT = 0.20;
	public static final double MAGMA_STEP = 0.5, MAGMA_YEARS = 5;   // † Magma Heart: half a step at once, five years of life
	public static final int MAGMA_DAYS = 3;                 // † once in three days
	public static final int HUNT_DAYS = 3;                  // † a forbidden art seen by its sect's people: hunted (or an offence, for a member)
	public static final int FATE_BACK = 5, FATE_UNLUCK_S = 600;   // † Fate Reversal: five seconds of harm undone; ten minutes of ill luck after
	public static final int MOUNTAIN_SLOW = 1;              // † Mountain-Swallowing Body: Slowness II while it holds
	public static final double ROOT_STEP = 0.25, ROOT_YEARS = 3;  // † Root-Harvest: a quarter step for three years, once a day
	public static final int ROOT_DAYS = 1;
	public static final int WOOD_MAX = 5;                   // † Heartwood Graft: one grain of wood a use, one fades a day
	public static final double WOOD_BURN = 0.02;            // † each second on fire costs 2% of your health for each grain
	public static final int ZERO_NUMB_S = 600;              // † Absolute Zero Heart: ten minutes of feeling nothing (talk options will not come)
	public static final double ZERO_REP = 2;                // † and 2 standing lost with your own sect each use
	public static final double SPRING_HEAL = 0.60, SPRING_ALLY = 0.30;   // † Spring's Embrace: 60% of your health, 30% to those beside you
	public static final int SPRING_RADIUS = 8, FORGET_S = 600;   // † within 8 blocks; one other art forgotten for ten minutes
	public static final double ECLIPSE_STEAL = 0.20;        // † Crimson Eclipse: a fifth of the harm you deal comes back as health
	public static final double DEBT_HP = 0.05;              // † each use a blood debt: 5% less max health, up to five, one fades a day
	public static final int DEBT_MAX = 5, ORTHODOX_SEEN = 256;   // orthodox sects within this many blocks may see it
	public static final int GU_POISON_S = 20;               // † King Gu Pact: the gu feeds on you too, Poison for 20 seconds
	public static final double TAIJI_PUSH = 30;             // † Tiger-Crane Unity: your Taiji balance pushed 30 further the way it leans
	public static final double UNITY_DEVIATE = 0.10, WUJI_DEVIATE = 0.25;   // † chance of qi deviation when the balance ends extreme
	public static final int DEVIATE_S = 600;                // a deviation: injured for ten minutes (as at a breakthrough)
	public static final int STAR_DARK_S = 60;               // † Star Devouring: a minute of night falling on you
	public static final int COLLAPSE_S = 10;                // † Wrathful Vajra Form: ten seconds of collapse when the wrath ends
	public static final int KINDLE_S = 300;                 // † Nirvana Rebirth: the flame waits five minutes for your death
	public static final double REBIRTH_HP = 0.5, REBIRTH_YEARS = 5;   // † reborn at half health, for five years of life
	public static final double SCAR_HP = 0.03;              // † each rebirth a scar: 3% less max health, up to five, one fades in ten days
	public static final int SCAR_MAX = 5, SCAR_DAYS = 10;
	public static final int MADNESS_S = 10;                 // † Dragon's Wrath: ten seconds of dragon-blood madness

	/** The art a story teaches (an ability id), whether or not it is written yet. */
	public static String art(Story s) { return "story_" + s.sect(); }

	/** Taught by this ending? A lost art by either way; a forbidden art or a relic (taken from what the light way frees or seals) only by the dark way. */
	public static boolean teaches(Story s, boolean dark) { return s.reward() == Reward.LOST || dark; }

	/** The arts of the waves written so far. Called from the Abilities table. */
	static void arts() {
		Abilities.Kind S = Abilities.Kind.STRIKE, R = Abilities.Kind.AREA, B = Abilities.Kind.BUFF;
		// wave 1 (2.4.39): Soul-Reaping, Sword, Thunder, Furnace
		Abilities.add("story_soul", "Soul Devour", "噬魂", S, null, "root", Data.Polarity.YIN, 14, 5.5, "sunder", 3, Fx.of("range", 10),
			"Tear the soul from one foe up to 10 blocks away: 550% and 3 Sunder. If it dies you take back a quarter of your health, and its soul follows you.", true, false);
		Abilities.add("story_sword", "Ten-Thousand Blades Return", "萬劍歸宗", R, Data.Element.METAL, "el", Data.Polarity.YANG, 30, 3.4, "sunder", 3, Fx.of("radius", 6),
			"Every blade that ever broke comes back: 340% and 3 Sunder to foes within 6 blocks. The blade in your hand cracks a little each time.", true, false);
		Abilities.add("story_thunder", "Unchained Tribulation", "解縛天劫", R, Data.Element.LIGHTNING, "el", Data.Polarity.YANG, 35, 4.2, "paralyse", 3, Fx.of("radius", 6),
			"Loose the storm in the Storm Core: 420% and three rolls to paralyse foes within 6 blocks. Heaven answers where you stood a moment later.", true, false);
		Abilities.add("story_furnace", "Magma Heart", "熔心", B, Data.Element.FIRE, "el", Data.Polarity.YANG, 60, 0, null, 0, Fx.of(),
			"Burn the furnace in your heart: half a step of cultivation at once, for five years of your life. Once in three days.", true, false);
		// wave 2 (2.4.40): Eight Trigrams, Iron Mountain, Heavenly Cauldron, Evergreen
		Abilities.add("story_bagua", "Fate Reversal", "逆命", Abilities.Kind.WARD, null, "none", Data.Polarity.BALANCED, 90, 0, null, 0, Fx.of("dur", 1),
			"Turn back the last five seconds of harm: your health returns to what it was and your ailments clear. Your luck sinks for ten minutes after.", true, false);
		Abilities.add("story_ironmountain", "Mountain-Swallowing Body", "吞山身", B, Data.Element.EARTH, "el", Data.Polarity.YIN, 40, 0, null, 0, Fx.of("dr", 0.35, "absorb", 0.30, "steady", 1, "dur", 12),
			"Swallow the mountain: damage taken falls by 35%, a ward of 30% of your health, and nothing moves you for 12 seconds. You move as slowly as a mountain too.", true, true);
		Abilities.add("story_cauldron", "Root-Harvest Pill Method", "採根丹法", B, Data.Element.FIRE, "el", Data.Polarity.YANG, 60, 0, null, 0, Fx.of(),
			"Refine a pill from your own root: a quarter step of cultivation at once, for three years of your life. Once a day.", true, false);
		Abilities.add("story_evergreen", "Heartwood Graft", "心木接", B, Data.Element.WOOD, "el", Data.Polarity.YANG, 45, 0, null, 0, Fx.of("regen", 0.04, "dur", 15),
			"Graft the World-Tree's heartwood into your wounds: heal 4% of your health each second for 15 seconds. Each graft leaves you more wood, and fire finds you.", true, false);
		// wave 3 (2.4.41): Profound Frost, Verdant Spring, Blood Moon, Poison Valley
		Abilities.add("story_frost", "Absolute Zero Heart", "絕零心", S, Data.Element.ICE, "el", Data.Polarity.YIN, 20, 4.0, "frost", 5, Fx.of("range", 12),
			"A stare of absolute cold at one foe up to 12 blocks away: 400% and 5 Frost, enough to freeze it. For ten minutes after you feel nothing: words will not come to you, and your sect thinks less of you.", true, false);
		Abilities.add("story_verdant", "Spring's Embrace", "春擁", B, Data.Element.WOOD, "el", Data.Polarity.YANG, 60, 0, null, 0, Fx.of("cleanse", 1),
			"The spring beneath takes you in: 60% of your health at once, 30% to everyone within 8 blocks, and your ailments clear. It takes a memory in return: one of your other arts is forgotten for ten minutes.", true, false);
		Abilities.add("story_bloodmoon", "Crimson Eclipse", "血蝕", B, null, "root", Data.Polarity.YIN, 45, 0, null, 0, Fx.of("dmg", 0.30, "dur", 15),
			"Let the red moon rise in you: 30% more damage for 15 seconds, and a fifth of the harm you deal comes back as health. Each use is a blood debt (5% less health, one fades a day), and orthodox sects that see it hunt you.", true, false);
		Abilities.add("story_poison", "King Gu Pact", "蠱王契", B, Data.Element.WOOD, "el", Data.Polarity.YIN, 40, 0, "poison", 1, Fx.of("radius", 5, "dur", 12),
			"Wake the King Gu in its vessel: for 12 seconds every foe within 5 blocks takes a Poison each second. The gu feeds on you too: you are poisoned for 20 seconds.", true, false);
		// wave 4 (2.4.42): Tiger-Crane, Wandering Wind, Taiji Sword, Primordial Star
		Abilities.add("story_tigercrane", "Tiger-Crane Unity", "虎鶴合一", S, null, "root", Data.Polarity.BALANCED, 25, 6.5, "stagger", 1, Fx.of(),
			"The two halves of the founder's art made one: 650% and Stagger. It throws your balance further the way it leans (30), and an extreme balance may turn to qi deviation.", true, true);
		Abilities.add("story_wind", "Rootless Wind", "無根風", B, Data.Element.WIND, "el", Data.Polarity.YANG, 600, 0, null, 0, Fx.of("dodge", 0.20, "move", 0.25, "dur", 300),
			"Become the road that moves: a fifth of blows miss you and you move a quarter faster for five minutes. While the wind is in you, no bed will hold you: you cannot sleep or set your respawn point.", true, false);
		Abilities.add("story_taijisword", "Wuji Extreme", "無極", S, null, "root", Data.Polarity.BALANCED, 40, 9.0, "sunder", 5, Fx.of("range", 8),
			"The dark twin's art, never balanced: 900% and 5 Sunder at one foe up to 8 blocks away. It throws your balance to its extreme every time, and a quarter of the time to qi deviation.", true, false);
		Abilities.add("story_starpalace", "Star Devouring", "噬星", B, null, "root", Data.Polarity.YANG, 300, 0, null, 0, Fx.of("dmg", 0.25, "dur", 20),
			"Swallow a star's qi: your reserve fills, every other art is ready at once, and you strike 25% harder for 20 seconds. The sky remembers: night falls on you for a minute.", true, false);
		// wave 5 (2.4.43): Vajra Body, Phoenix Nirvana, Abyssal Dragon
		Abilities.add("story_vajra", "Wrathful Vajra Form", "忿怒金剛身", B, Data.Element.EARTH, "el", Data.Polarity.YANG, 60, 0, null, 0, Fx.of("dmg", 0.50, "dr", 0.30, "steady", 1, "dur", 15),
			"The bell's wrath in a golden body: 50% more damage, 30% less taken and nothing moves you for 15 seconds. Then the body collapses: ten seconds slow, weak and heavy-handed.", true, true);
		Abilities.add("story_phoenix", "Nirvana Rebirth", "涅槃重生", Abilities.Kind.WARD, Data.Element.FIRE, "el", Data.Polarity.YANG, 1200, 0, null, 0, Fx.of("dur", 300),
			"Kindle the egg's flame for five minutes: if you die while it burns, you rise again at half health. Each rebirth costs five years of life and leaves a scar (3% less health; one fades in ten days). Once in a day of play.", true, false);
		Abilities.add("story_dragon", "Dragon's Wrath", "龍怒", R, Data.Element.WATER, "el", Data.Polarity.YIN, 35, 7.0, "stagger", 1, Fx.of("radius", 5),
			"The drowned king's wrath through your body: 700% and Stagger to every foe within 5 blocks. His blood is not yours: ten seconds of madness follow, sick and starving.", true, true);
	}

	static final String P = Lang.NS + "story.";

	/** The words of the arts (world/StoryArts). */
	static void artText() {
		String P = Stories.P + "art.";
		Lang.def(P + "learned", "You have learned %s, a %s.");
		Lang.def(P + "kind.lost", "lost art");
		Lang.def(P + "kind.forbidden", "forbidden art: its sect hunts whoever uses it where they can see");
		Lang.def(P + "kind.relic", "relic's art: it answers only while you carry the relic");
		Lang.def(P + "refused", "You turned away from %s. Its secret stays buried.");
		Lang.def(P + "relic.thunder", "Storm Core");
		Lang.def(P + "relic.poison", "King Gu Vessel");
		Lang.def(P + "relic.dragon", "Relic of the Dragon King");
		Lang.def(P + "relic.given", "You take the %s.");
		Lang.def(P + "relic.gone", "Without the %s the art will not answer.");
		Lang.def(P + "soul.taken", "A soul follows you now. (%s)");
		Lang.def(P + "soul.visit", "The souls you took come close in the dark. (%s)");
		Lang.def(P + "soul.free", "The last soul that followed you is gone.");
		Lang.def(P + "sword.crack", "Your blade cracks.");
		Lang.def(P + "thunder.answer", "Heaven has seen. Move!");
		Lang.def(P + "magma.burn", "The furnace in your heart burns: %s%% of a step at once, and %s years of your life.");
		Lang.def(P + "magma.wait", "Your heart has not cooled. Wait %s more days.");
		Lang.def(P + "magma.done", "There is no step left to burn towards.");
		Lang.def(P + "fate.back", "Fate turns back. The last five seconds of harm never happened.");
		Lang.def(P + "fate.luck", "Your luck sinks for a time.");
		Lang.def(P + "mountain.slow", "You are the mountain now: nothing moves you, and you barely move.");
		Lang.def(P + "root.burn", "You swallow a pill made from your own root: %s%% of a step at once, and %s years of your life.");
		Lang.def(P + "root.wait", "Your root has not grown back. Wait until tomorrow.");
		Lang.def(P + "wood.grain", "The heartwood takes. Your skin grains like bark. (%s)");
		Lang.def(P + "wood.burn", "The wood in you catches!");
		Lang.def(P + "wood.free", "The last of the heartwood leaves you.");
		Lang.def(P + "zero.numb", "The cold goes all the way in. For a while you feel nothing at all.");
		Lang.def(P + "zero.talk", "They speak, and you hear the words, but nothing in you answers.");
		Lang.def(P + "zero.opt", "You feel nothing: the words will not come.");
		Lang.def(P + "spring.heal", "The spring takes you in, and takes something back: %s is gone from you for a while.");
		Lang.def(P + "spring.forgot", "You reach for %s and find nothing there. It comes back in %s seconds.");
		Lang.def(P + "spring.back", "%s comes back to you.");
		Lang.def(P + "eclipse.debt", "The red moon rises in you. Blood debt: %s.");
		Lang.def(P + "eclipse.free", "The last of your blood debt is paid.");
		Lang.def(P + "gu.feed", "The King Gu wakes, and feeds on you as well.");
		Lang.def(P + "taiji.push", "The two arts pull you their way: Taiji balance %s (%s).");
		Lang.def(P + "taiji.deviate", "Qi deviation! The balance breaks: you are injured for ten minutes.");
		Lang.def(P + "wind.rootless", "The wind is in you. No bed will hold you until it passes.");
		Lang.def(P + "wind.nobed", "The wind in you will not let you rest here.");
		Lang.def(P + "star.eat", "You swallow a star's qi. Everything in you is ready at once.");
		Lang.def(P + "star.night", "The sky remembers what you took: night falls on you.");
		Lang.def(P + "vajra.collapse", "The wrath is spent, and the body falls in on itself.");
		Lang.def(P + "phoenix.kindle", "The egg's flame burns in you. If you fall in the next five minutes, you will rise.");
		Lang.def(P + "phoenix.rise", "You burn, and rise from the ashes. It cost you %s years, and a scar. (%s)");
		Lang.def(P + "phoenix.fade", "One of your rebirth scars has faded.");
		Lang.def(P + "dragon.madness", "The dragon's blood rages in you!");
		Lang.def(P + "hunted", "The %s saw you use their forbidden art. They will hunt you for %s days.");
	}


	/** The engine's own words, and the stories: Soul-Reaping, Sword, Thunder and Furnace here, the other fifteen in StoryText. */
	static void text() {
		Lang.def(P + "noted", "Something in that stays with you. (A new page in your Wanderer's Journal.)");
		Lang.def(P + "clue", "A clue: %s (%s of %s)");
		Lang.def(P + "way", "You know enough now. %s");
		Lang.def(P + "journal", "Stories (%s)");
		Lang.def(P + "journal.title", "Stories half told");
		Lang.def(P + "page.sub", "%s: %s of %s clues");
		Lang.def(P + "page.none", "Nothing more yet. Ask the right people, and walk the right places, by day and by night.");
		Lang.def(P + "page.wayless", "The way in is not open to anyone yet.");
		Lang.def(P + "back", "Back to the stories");
		Lang.def(P + "climax", "%s steps out of the dark to meet you. \"You should not have come this far.\"");
		Lang.def(P + "foe", "The keeper of the secret");
		Lang.def(P + "guard", "A guardian of the deep");
		Lang.def(P + "guard.intro", "Something stirs in the guards' hall. It will not let you pass.");
		Lang.def(P + "guard.won", "The guardian falls. The way to the sanctum is open.");
		Lang.def(P + "guard.first", "The guards' hall stands between you and the sanctum.");
		Lang.def(P + "hatch", "Iron grinds under the floor of the hall: a hatch stands open, and a ladder goes down into the dark.");
		Lang.def(P + "lost", "You are thrown back. The secret keeps, for now. Come again when you are ready.");
		Lang.def(P + "choice.title", "The end of the story");
		Lang.def(P + "choice.say", "It is over, and the truth is in your hands. What do you do with it?");
		Lang.def(P + "choice.light", "Bring it into the light");
		Lang.def(P + "choice.dark", "Keep it for yourself");
		Lang.def(P + "end.light", "You bring the truth to the sect. Whatever it costs them, they owe you for it. Standing +%s.");
		Lang.def(P + "end.dark", "You keep the secret, and what it guarded. Nobody will thank you; nobody needs to know.");
		Lang.def(P + "end.cache", "You take what was hidden there: %s qi crystals, and the insight of a long night.");
		Lang.def(P + "end.standing", "Your standing with the %s rises by %s.");
		Lang.def(P + "end.art", "The art of this story comes with its wave.");
		Lang.def(P + "end.other", "Someone has already ended this story. The world keeps what they chose.");
		Lang.def(P + "page.done.light", "You ended it, and brought it into the light.");
		Lang.def(P + "page.done.dark", "You ended it, and kept the secret.");
		Lang.def(P + "page.deep", "In this sect the way down was never dug: only sects founded from now on have it.");
		Lang.def(P + "page.where", "It ends in the %s%s.");
		Lang.def(P + "page.night", ", at night");

		def("ancestor_descent", "The Ancestor's Descent",
			"\"The lantern hall was darker last night. Two more lamps out, and nobody will say whose they were.\"",
			"\"Do not walk by the forbidden peak after dusk. The beasts there have eyes like the old ancestor's.\"",
			"\"The elders brought souls to the closed door again. They say it is for the ancestor's seclusion.\"",
			"Soul lanterns missing from the shrine at night: the lamps of disciples who never died.",
			"The beast keeper's beasts come back from the peak wrong, their eyes clouded with something not their own.",
			"A library record of a soul-altar tunnel, struck out in an elder's hand.",
			"The way down is behind a shelf in the lantern hall, under the ancestor's pavilion.");
		def("merit_theft", "The Great Merit Theft",
			"\"Three ambushes this season, and every time the Blood Moon knew our road.\"",
			"\"The Head of the Law Hall has been taking breakthrough pills like rice. Where does the merit come from?\"",
			"\"Someone left the hall at midnight with a talisman case. I did not see who.\"",
			"Intercepted talismans at the mission desk, sealed in Blood Moon wax.",
			"An elder in the main hall at midnight, burning a letter.",
			"A stash room under the Law Hall, named in an archive ledger that should not exist.",
			"A plate hidden in the Law Hall archive opens the stair.");
		def("chained_storm", "The Chained Storm",
			"\"Lightning struck the same stone in the field again. Seven times this month.\"",
			"\"The old elders flinch when it thunders. Thunder elders, flinching!\"",
			"\"The lightning rods on the ridge crack faster every year. The smith cannot keep up.\"",
			"A blackened stone in the meditation field, struck so often it hums.",
			"The smith's cracked lightning rods: copper torn from inside, as if something pulled against them.",
			"The shrine keeper's records of the peak's founding: a storm spirit bound in the rock for the sect's thunder.",
			"Run a storm's strike through copper to the bound stone, and the seal will open.");
		def("unquenched_furnace", "The Unquenched Furnace",
			"\"The great furnace has not gone out in three hundred years. Nobody feeds it.\"",
			"\"My floor cracked again. The valley creaks at night like a ship.\"",
			"\"The vault is full of fire pills, and they will not sell a single one.\"",
			"Furnaces in the alchemy hall that burn with no fuel at all.",
			"Cracks across the main hall floor at night, warm to the touch.",
			"The vault keeper's tally: fire pills hoarded by the thousand, as if for a siege.",
			"A lava-tube shaft behind the furnace hall leads down to the valley's heart.");
		StoryText.text();   // the other fifteen (Haiku, handoff 70)
		artText();
		StoryEndText.text();   // the endings (Haiku, handoff 73)
		Puzzles.text();        // 2.4.44: the ways in
	}

	static void def(String id, String title, String h1, String h2, String h3, String c1, String c2, String c3, String way) {
		String k = P + id + ".";
		Lang.def(k + "title", title);
		Lang.def(k + "hint.1", h1); Lang.def(k + "hint.2", h2); Lang.def(k + "hint.3", h3);
		Lang.def(k + "clue.1", c1); Lang.def(k + "clue.2", c2); Lang.def(k + "clue.3", c3);
		Lang.def(k + "way", way);
	}

	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(BY_SECT.size() == 19 && BY_SECT.values().stream().allMatch(s -> s.clues().length == 3), "nineteen stories of three clues");
		check.accept(BY_SECT.values().stream().filter(s -> s.reward() == Reward.FORBIDDEN).count() == 4 && BY_SECT.values().stream().filter(s -> s.reward() == Reward.RELIC).count() == 3, "4 forbidden arts, 3 relics, 12 lost arts");
		Story t = BY_SECT.get("thunder");
		check.accept(BY_SECT.values().stream().allMatch(s -> of(s.sect()) == s), "all nineteen stories have their words");
		int b = HEARD;
		check.accept(clueAt(t, 0, Where.PLACE, "field", false) == -1 && clueAt(t, b, Where.PLACE, "field", false) == 0 && clueAt(t, b, Where.TALK, "forge", false) == 1, "clues only once a hint is heard");
		Story s = BY_SECT.get("soul");
		check.accept(clueAt(s, b, Where.PLACE, "shrine", false) == -1 && clueAt(s, b, Where.PLACE, "shrine", true) == 0, "a night clue only by night");
		check.accept(climax(BY_SECT.get("soul")).where().equals("sanctum") && climax(t).night() && DUNGEON.size() == 8 && BY_SECT.values().stream().allMatch(x -> climax(x) != null), "every story has its ending, eight in a dungeon");
		for (String w : new String[]{"soul", "sword", "thunder", "furnace", "bagua", "ironmountain", "cauldron", "evergreen", "frost", "verdant", "bloodmoon", "poison", "tigercrane", "wind", "taijisword", "starpalace", "vajra", "phoenix", "dragon"}) check.accept(Abilities.get(art(BY_SECT.get(w))) != null, "the waves so far teach the art of " + w);
		check.accept(!teaches(BY_SECT.get("soul"), false) && teaches(BY_SECT.get("soul"), true) && teaches(BY_SECT.get("sword"), false) && !teaches(BY_SECT.get("thunder"), false) && teaches(BY_SECT.get("thunder"), true), "a lost art by either way, a forbidden art or relic only by the dark");
		check.accept(Discipline.weight(Discipline.Offence.FORBIDDEN, true) == 2 && Discipline.answers(Data.RANK_ELDER, Discipline.Offence.FORBIDDEN), "a forbidden art seen counts double, even for an elder");
		b = find(find(find(b, 0), 1), 2);
		check.accept(all(t, b) && count(t, b) == 3 && clueAt(t, b, Where.PLACE, "field", false) == -1, "every clue found once");
	}
}
