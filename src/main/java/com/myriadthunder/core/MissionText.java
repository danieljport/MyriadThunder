package com.myriadthunder.core;

/**
 * The lines of the mission board and personal tasks (2.4.17). Each kind has board wordings (mis.post.KIND.N, as many
 * as MissionBoard.VARIANTS) and wordings for a master or elder (mis.task.KIND.N, TASK_VARIANTS); a named beast's name
 * is an epithet (mis.beast.epithet.N, EPITHETS) and its kind (mis.beast.type.TYPE).
 *
 * Arguments of the wordings: hunt, cores, pills, tend, feed, guard, garden: the count. herbs: the count, the herb.
 * escort: the town, the way. letter: the sect, the way. beast: the beast's name, the way.
 */
public final class MissionText {
	private MissionText() {}

	public static final int TASK_VARIANTS = 3, EPITHETS = 12;
	public static final String[] BEASTS = {"boar", "ravager", "spider", "bear", "wolf"};

	public static void init() {
		String P = Lang.NS + "mis.";
		Lang.def(P + "peaceful", "No beasts stir in a peaceful world, so your task is set aside. It costs you nothing.");   // 2.4.59
		// the kinds, as the board names them
		Lang.def(P + "kind.hunt", "Hunt demon beasts");
		Lang.def(P + "kind.herbs", "Gather spirit herbs");
		Lang.def(P + "kind.cores", "Collect beast cores");
		Lang.def(P + "kind.pills", "Refine pills");
		Lang.def(P + "kind.tend", "Tend the fields");
		Lang.def(P + "kind.feed", "Feed the beasts");
		Lang.def(P + "kind.escort", "Escort a merchant");
		Lang.def(P + "kind.letter", "Carry a letter");
		Lang.def(P + "kind.beast", "Hunt a named beast");
		Lang.def(P + "kind.guard", "Guard the herb fields");
		Lang.def(P + "kind.garden", "Gather in the beast garden");
		// the board's wordings (variant 0; Haiku writes more)
		Lang.def(P + "post.hunt.0", "Demon beasts prowl the roads below the sect. Defeat %s of them.");
		Lang.def(P + "post.herbs.0", "The alchemy hall is short of herbs. Bring %s %s to the pavilion.");
		Lang.def(P + "post.cores.0", "The forge needs beast cores. Bring %s to the pavilion.");
		Lang.def(P + "post.pills.0", "The sect's stores of pills run low. Brew %s pills of any kind.");
		Lang.def(P + "post.tend.0", "The fields are ripe. Harvest %s crops in the sect's farms and herb gardens.");
		Lang.def(P + "post.feed.0", "The beast keeper is behind. Feed %s of the sect's beasts with spirit herbs or wheat.");
		Lang.def(P + "post.escort.0", "A merchant of the sect sets out for %s with the sect's goods. See them there safely: %s.");
		Lang.def(P + "post.letter.0", "Carry the sect's letter to the %s and hand it to an elder or the gate: %s.");
		Lang.def(P + "post.beast.0", "%s has been seen %s. It has killed travellers. Hunt it down.");
		Lang.def(P + "post.guard.0", "Something raids the herb fields by night. Keep watch in the fields after dusk and drive off %s beasts.");
		Lang.def(P + "post.garden.0", "The beast garden's creatures are due for gathering. Gather from %s of them: right-click with an empty hand.");
		// a master's or elder's wordings
		Lang.def(P + "task.hunt.0", "\"The beasts on the roads grow bold. Kill %s of them for me.\"");
		Lang.def(P + "task.herbs.0", "\"I am brewing something of my own. Bring me %s %s.\"");
		Lang.def(P + "task.cores.0", "\"Bring me %s beast cores. Do not ask what for.\"");
		Lang.def(P + "task.pills.0", "\"Show me your furnace work: brew %s pills.\"");
		Lang.def(P + "task.tend.0", "\"The fields want hands. Harvest %s crops, and mind the rows.\"");
		Lang.def(P + "task.feed.0", "\"The beasts have been neglected. Feed %s of them.\"");
		Lang.def(P + "task.escort.0", "\"A merchant I trust leaves for %s. Go with them: %s.\"");
		Lang.def(P + "task.letter.0", "\"Take this letter to the %s, into an elder's hands: %s.\"");
		Lang.def(P + "task.beast.0", "\"%s roams %s. Bring it down, and I will know what you are worth.\"");
		Lang.def(P + "task.guard.0", "\"Something eats our herbs by night. Watch the fields after dusk and drive off %s beasts.\"");
		Lang.def(P + "task.garden.0", "\"Gather from %s of the beast garden's creatures for me.\"");
		// named beasts
		Lang.def(P + "beast.epithet.0", "Scar-Tusk");
		Lang.def(P + "beast.epithet.1", "Ironhide");
		Lang.def(P + "beast.epithet.2", "Ghost-Eye");
		Lang.def(P + "beast.epithet.3", "Old Bloodmaw");
		// Haiku's wordings (handoff 47), with ten lines made to match what the game does
		Lang.def(P + "beast.epithet.10", "Cloud-Born");
		Lang.def(P + "beast.epithet.11", "Silver-Backed");
		Lang.def(P + "beast.epithet.4", "Thunder-Marked");
		Lang.def(P + "beast.epithet.5", "Frost-Touched");
		Lang.def(P + "beast.epithet.6", "Jade-Eyed");
		Lang.def(P + "beast.epithet.7", "Night-Walking");
		Lang.def(P + "beast.epithet.8", "Crimson");
		Lang.def(P + "beast.epithet.9", "Lone");
		Lang.def(P + "post.beast.1", "%s has been seen %s. Hunt it down before it strikes again.");
		Lang.def(P + "post.beast.2", "A rogue %s roams %s and has turned on the travellers. Bring it down.");
		Lang.def(P + "post.beast.3", "Word from the road: %s prowls %s. Put it down.");
		Lang.def(P + "post.cores.1", "The forge is hungry for power. Deliver %s beast cores to the pavilion by day's end.");
		Lang.def(P + "post.cores.2", "The smiths ask for %s beast cores. Bring them in and collect the pay at the pavilion.");
		Lang.def(P + "post.cores.3", "%s beast cores wanted for the sect's wards. Hand them to the pavilion keeper.");
		Lang.def(P + "post.escort.1", "A merchant of the sect sets out for %s with its goods. The town lies %s: see them there safely.");
		Lang.def(P + "post.escort.2", "Escort duty: the sect's goods travel to %s. The way lies %s, and raiders may wait on the road.");
		Lang.def(P + "post.escort.3", "A caravan of the sect leaves for %s. Keep it safe along the road, which runs %s.");
		Lang.def(P + "post.feed.1", "The beasts in the pens are hungry. Feed %s of them with spirit herbs or wheat.");
		Lang.def(P + "post.feed.2", "Feed %s of the sect's beasts with herbs or wheat, one at a time, before the keeper returns.");
		Lang.def(P + "post.feed.3", "The beast pens need tending: feed %s animals with spirit herbs or wheat before the day is out.");
		Lang.def(P + "post.garden.1", "The beast garden's creatures are ready for gathering. Take from %s of them: right-click with an empty hand.");
		Lang.def(P + "post.garden.2", "Wool, feathers and hides are due from the beast garden. Gather from %s of its creatures: right-click with an empty hand.");
		Lang.def(P + "post.garden.3", "The stores want wool, feathers and hides. Gather from %s of the beast garden's creatures: right-click them with an empty hand.");
		Lang.def(P + "post.guard.1", "Something raids the herb fields by night. Keep watch after dusk and drive off %s beasts.");
		Lang.def(P + "post.guard.2", "The herb fields are being eaten at night. Watch them after dusk and drive off %s beasts.");
		Lang.def(P + "post.guard.3", "Night thieves are at the herb fields. Stand watch after dusk and send %s beasts running.");
		Lang.def(P + "post.herbs.1", "The pills need fresh stock. Gather and bring %s %s to the pavilion.");
		Lang.def(P + "post.herbs.2", "A small errand for the herb wardens: %s %s, picked from the wild and handed to the pavilion.");
		Lang.def(P + "post.herbs.3", "Wanted: %s %s for the drying racks. Bring them to the pavilion before the bell.");
		Lang.def(P + "post.hunt.1", "Demon beasts have come down from the hills. Defeat %s of them before the day is out.");
		Lang.def(P + "post.hunt.2", "A bounty for the roads: slay %s demon beasts before the day is out.");
		Lang.def(P + "post.hunt.3", "Beasts harry the travellers below the gate. Cull %s of them and report to the pavilion.");
		Lang.def(P + "post.letter.1", "Carry the sect's letter to the %s and hand it to an elder or the gate. Their hall lies %s.");
		Lang.def(P + "post.letter.2", "A sealed letter for the %s. Deliver it to an elder or the gate; they are %s.");
		Lang.def(P + "post.letter.3", "Take the sect's letter to the %s, %s, and put it in an elder's hands or at their gate.");
		Lang.def(P + "post.pills.1", "The infirmary is out of stock. Brew %s pills of any kind.");
		Lang.def(P + "post.pills.2", "A test of the furnace: brew %s pills of any grade.");
		Lang.def(P + "post.pills.3", "The sect's shelves are bare of pills. Brew %s before the day ends.");
		Lang.def(P + "post.tend.1", "The fields are waiting. Harvest %s ripe crops in the sect's farms and herb gardens.");
		Lang.def(P + "post.tend.2", "Harvest time: %s ripe crops from the farms and herb gardens. Right-click each one.");
		Lang.def(P + "post.tend.3", "Gather %s ripe crops from the sect's gardens before the day is out.");
		Lang.def(P + "task.beast.1", "\"%s has been seen %s. Bring it down, and come back to me.\"");
		Lang.def(P + "task.beast.2", "\"%s is terrorising the caravans %s. Put an end to it.\"");
		Lang.def(P + "task.cores.1", "\"Bring me %s beast cores by the evening bell. The smiths will not wait.\"");
		Lang.def(P + "task.cores.2", "\"%s beast cores, unbroken. That is all I ask today.\"");
		Lang.def(P + "task.escort.1", "\"A merchant I trust leaves for %s with the goods. Walk beside them: the road lies %s.\"");
		Lang.def(P + "task.escort.2", "\"The goods must reach %s whole. Go with the caravan, and keep to the road, %s.\"");
		Lang.def(P + "task.feed.1", "\"The pens have gone quiet, which is never good. Feed %s of the beasts yourself.\"");
		Lang.def(P + "task.feed.2", "\"The beast keeper has a fever. Feed %s of the sect's beasts today.\"");
		Lang.def(P + "task.garden.1", "\"The beast garden has wool and feathers for the stores. Gather from %s of its creatures for me.\"");
		Lang.def(P + "task.garden.2", "\"Hides are short this month. Take from %s of the beast garden's creatures.\"");
		Lang.def(P + "task.guard.1", "\"Our herbs are being nibbled at night. Stand guard after dusk and send %s beasts packing.\"");
		Lang.def(P + "task.guard.2", "\"Night raiders again. Keep watch in the fields after dusk and drive off %s of them.\"");
		Lang.def(P + "task.herbs.1", "\"I need %s %s for a draught. Bring them to me before the bell.\"");
		Lang.def(P + "task.herbs.2", "\"Fetch me %s %s from the wild. Do not bring the withered ones.\"");
		Lang.def(P + "task.hunt.1", "\"Demon beasts are too bold on the hill paths. Kill %s of them and come back to me.\"");
		Lang.def(P + "task.hunt.2", "\"You have the legs for it. Put down %s demon beasts on the roads, and I will remember it.\"");
		Lang.def(P + "task.letter.1", "\"Carry this to the %s, into an elder's own hands: they are %s.\"");
		Lang.def(P + "task.letter.2", "\"A letter for the %s. Put it in an elder's hand or at their gate, %s.\"");
		Lang.def(P + "task.pills.1", "\"Prove your hands at the furnace. Make %s pills, and I will judge them myself.\"");
		Lang.def(P + "task.pills.2", "\"A good alchemist's first duty is to the sect's stores. Brew %s pills for them.\"");
		Lang.def(P + "task.tend.1", "\"The fields want hands. Harvest %s ripe crops, and tread lightly among the rows.\"");
		Lang.def(P + "task.tend.2", "\"The gardens are ripe and the keepers are out. Bring in %s crops for me.\"");
		Lang.def(P + "beast.type.boar", "Boar");
		Lang.def(P + "beast.type.ravager", "Mountain Ox");
		Lang.def(P + "beast.type.spider", "Silk Demon");
		Lang.def(P + "beast.type.bear", "Snow Bear");
		Lang.def(P + "beast.type.wolf", "Grey Wolf");
		Lang.def(P + "beast.name", "%s %s");
		// the board
		Lang.def(P + "board", "Mission board");
		Lang.def(P + "board.sub", "Contribution %s. Postings change at dawn.");
		Lang.def(P + "board.pick", "Take one posting at a time. A posting not done in time costs half its pay.");
		Lang.def(P + "board.none", "Every posting today has been taken. New ones go up at dawn.");
		Lang.def(P + "board.opt", "%s (+%s)");
		Lang.def(P + "board.tip", "%s For %s. %s.");
		Lang.def(P + "board.band.0", "any disciple");
		Lang.def(P + "board.band.1", "inner disciples and above");
		Lang.def(P + "board.band.2", "core disciples and above");
		Lang.def(P + "note.pay", "%s contribution");
		Lang.def(P + "note.band.1", "Inner disciples");
		Lang.def(P + "note.band.2", "Core disciples");
		Lang.def(P + "board.rank", "Posted for %s.");
		Lang.def(P + "board.days.1", "Due by the end of today");
		Lang.def(P + "board.days.2", "Due by the end of tomorrow");
		Lang.def(P + "board.held", "You hold: %s. %s");
		Lang.def(P + "board.have", "Done: %s of %s.");
		Lang.def(P + "board.due.today", "Due by the end of today.");
		Lang.def(P + "board.due.days", "Due in %s days.");
		Lang.def(P + "board.handin", "Hand in");
		Lang.def(P + "board.handin.tip", "What is asked for is taken from your bag.");
		Lang.def(P + "board.giveup", "Give the posting up");
		Lang.def(P + "board.giveup.tip", "Giving up costs what failing costs: %s contribution.");
		Lang.def(P + "board.notyet", "Not done yet: %s of %s.");
		Lang.def(P + "board.paid", "Mission complete. Contribution +%s.");
		Lang.def(P + "board.personal", "Your task is %s's, not the board's: report to them.");
		Lang.def(P + "board.taken", "Someone took that posting first.");
		// time and failure
		Lang.def(P + "failed", "Your mission has failed: %s. Contribution -%s.");
		Lang.def(P + "late", "The time for your mission is past.");
		Lang.def(P + "failed.favour", "%s is disappointed in you.");
		Lang.def(P + "given.up", "You give the mission up. Contribution -%s.");
		Lang.def(P + "due.soon", "Your mission is due by the end of today: %s.");
		Lang.def(P + "done", "The work is done. Hand the mission in at the board.");
		Lang.def(P + "done.personal", "The work is done. Report to %s.");
		// escort
		Lang.def(P + "escort.merchant", "Merchant %s");
		Lang.def(P + "escort.start", "%s falls in behind you with the sect's goods. Lead them to %s: %s.");
		Lang.def(P + "escort.again", "%s catches up with you.");
		Lang.def(P + "escort.ambush", "Raiders of the %s fall on the merchant!");
		Lang.def(P + "escort.hurt", "The merchant is hurt: %s%% of their strength left.");
		Lang.def(P + "escort.arrived", "%s reaches %s with the goods safe. Hand the mission in.");
		Lang.def(P + "escort.dead", "The merchant has fallen, and the sect's goods with them.");
		Lang.def(P + "escort.way", "%s: %s.");
		// letter
		Lang.def(P + "letter.name", "Letter to the %s");
		Lang.def(P + "letter.lore", "Sealed with the mark of the %s. To be handed to an elder or the gate.");
		Lang.def(P + "letter.give", "Hand over the letter");
		Lang.def(P + "letter.given", "\"A letter from the %s. It will be read.\" The letter is delivered.");
		Lang.def(P + "letter.lost", "You no longer carry the letter.");
		Lang.def(P + "letter.carry", "You are given a sealed letter for the %s.");
		// named beast
		Lang.def(P + "beast.near", "You sense %s near: it is close.");
		Lang.def(P + "beast.slain", "%s is dead. Hand the mission in.");
		Lang.def(P + "beast.way", "%s was last seen %s.");
		// guard
		Lang.def(P + "guard.wait", "Nothing comes while the sun is up. Keep watch in the fields after dusk.");
		Lang.def(P + "guard.come", "Beasts creep out of the dark towards the herb fields!");
		Lang.def(P + "guard.progress", "%s of %s driven off");
		// garden
		Lang.def(P + "garden.gather", "You gather from the %s.");
		Lang.def(P + "garden.again", "This one has just been gathered from. Try another, or come back in a minute.");
		Lang.def(P + "garden.progress", "%s of %s gathered");
		// personal tasks and chains
		Lang.def(P + "ask", "Ask for a task");
		Lang.def(P + "ask.tip", "A task from %s: pays %s contribution and favour.");
		Lang.def(P + "ask.chain.tip", "%s has a run of %s tasks for you: each pays %s contribution and favour, and the last more.");
		Lang.def(P + "ask.busy", "Finish the mission you hold first.");
		Lang.def(P + "ask.today", "\"Nothing more today. Come back tomorrow.\"");
		Lang.def(P + "ask.rank", "\"You are too new here for my errands. Try the board.\"");
		Lang.def(P + "report", "Report the task done");
		Lang.def(P + "report.notyet", "\"Not done yet: %s of %s.\"");
		Lang.def(P + "report.paid", "\"Well done.\" Contribution +%s, favour +%s.");
		Lang.def(P + "chain.next", "\"That is one. There is more.\" Task %s of %s:");
		Lang.def(P + "chain.end", "\"You have done all I asked.\" Contribution +%s, favour +%s, and %s qi crystals.");
		Lang.def(P + "chain.title", "Task %s of %s from %s");
		Lang.def(P + "favour", "Favour with you: %s.");
		Lang.def(P + "giveup.personal", "Give the task up");
		Lang.def(P + "task.title", "Task from %s");
	}
}
