package com.myriadthunder.core;

/** The text of a sect's ways (sect plan phase 2): the courts' names, the gate guard's directions. */
public final class SectText {
	private SectText() {}

	public static final String P = Lang.NS;
	/** The places a gate guard can show the way to, in the order the talk offers them. */
	public static final String[] PLACES = {"trial", "library", "vault", "mission", "dining", "dorm", "tokenhall", "hall", "lecture", "alchemy", "veinrooms", "docks"};

	/** The lang key of a court's name (0 outer to 3 residences). */
	public static String court(int tier) { return P + "court." + Math.max(0, Math.min(3, tier)); }

	static void init() {
		Lang.def(court(0), "Outer Court");
		Lang.def(court(1), "Inner Court");
		Lang.def(court(2), "Core Court");
		Lang.def(court(3), "Residences");
		Lang.def(P + "guide.ask.trial", "Where is the trial?");
		Lang.def(P + "guide.ask.library", "Where is the library?");
		Lang.def(P + "guide.ask.vault", "Where is the vault?");
		Lang.def(P + "guide.ask.mission", "Where is the mission pavilion?");
		Lang.def(P + "guide.ask.dining", "Where is the dining hall?");
		Lang.def(P + "guide.ask.dorm", "Where is my dormitory?");
		Lang.def(P + "guide.place.trial", "the trial court");
		Lang.def(P + "guide.place.library", "the library pavilion");
		Lang.def(P + "guide.place.vault", "the sect vault");
		Lang.def(P + "guide.place.mission", "the mission pavilion");
		Lang.def(P + "guide.place.dining", "the dining hall");
		Lang.def(P + "guide.place.dorm", "your dormitory");
		Lang.def(P + "hud.depleted", "Qi-depleted land");
		// the Wanderer's Journal (2.4.18, world/Journal)
		String J = Lang.NS + "journal.";
		Lang.def(J + "title", "Wanderer's Journal");
		Lang.def(J + "count", "%s places recorded");
		Lang.def(J + "intro", "The places you have found, nearest first. Choose one and the way toward it is lit.");
		Lang.def(J + "empty", "The pages are blank. Every sect gate, town and hidden place you find is written here.");
		Lang.def(J + "elsewhere", "The journal's places are all in the mortal world.");
		Lang.def(J + "line", "%s (%s): %s");
		Lang.def(J + "answer", "The way toward %s is lit. It lies %s. The lights fade in forty seconds.");
		Lang.def(J + "bearing", "%s: %s");
		Lang.def(J + "kind.sect", "sect");
		Lang.def(J + "kind.town", "town");
		Lang.def(J + "kind.city", "city");
		Lang.def(J + "kind.family", "family");
		Lang.def(J + "kind.peak", "peak");
		Lang.def(J + "kind.place", "place");
		// 2.4.18: more places, asked of the gate guard or the residence token (shift and use)
		Lang.def(P + "guide.ask.hall", "Where is the main hall?");
		Lang.def(P + "guide.ask.lecture", "Where are lectures given?");
		Lang.def(P + "guide.ask.alchemy", "Where is the alchemy pavilion?");
		Lang.def(P + "guide.ask.veinrooms", "Where are the spirit vein rooms?");
		Lang.def(P + "guide.ask.docks", "Where are the docks?");
		Lang.def(P + "guide.place.hall", "the main hall");
		Lang.def(P + "guide.place.lecture", "the lecture hall");
		Lang.def(P + "guide.place.alchemy", "the alchemy pavilion");
		Lang.def(P + "guide.place.veinrooms", "the spirit vein rooms");
		Lang.def(P + "guide.place.docks", "the docks");
		Lang.def(P + "guide.token", "The token warms in your hand. Where would you go?");
		Lang.def(P + "guide.ask.ranks", "What does each rank ask of me?");
		Lang.def(P + "guide.ranks", "No rank is given for contribution alone: when you meet a rank's needs, ask an elder, and from core disciple up win a duel in the arena too.");
		Lang.def(P + "guide.rank", "%s: %s, and %s contribution earned in the sect.");
		Lang.def(P + "guide.rank.you", "Your rank: %s, with %s contribution earned.");
		Lang.def(P + "guide.answer", "\"Follow the lights along the path to %s.\" It lies %s, %s blocks on foot. The lights fade in forty seconds.");
		Lang.def(P + "guide.none", "\"I cannot tell you the way to that from here.\"");
		Lang.def(P + "guide.visitor", "\"The trial is held in the trial court, a few steps inside the gate. Ask, and I will show you the way.\"");
		Lang.def(P + "guide.member", "\"Lost? Ask, and I will light the way.\"");
		// 2.4.11: who may build in a sect (world/SectBuild), lessons (world/SectLessons)
		Lang.def(P + "build.array", "The sect's formation guards its stones.");
		Lang.def(P + "build.fetching", "The sect's records are being fetched. Try again in a moment.");
		Lang.def(P + "build.structure", "Only a grand elder or the sect leader may change the sect's buildings.");
		Lang.def(P + "build.own", "You may build only inside your own room or house.");
		Lang.def(P + "build.rank", "Only an elder may alter the sect's grounds.");
		Lang.def(P + "lesson.start", "%s takes the lesson: cultivation x%s for %s s while you stay on the training ground.");
		Lang.def(P + "farm.say", "\"The fields feed the sect. Mind the rows, and keep off the soil.\"");
		Lang.def(P + "lesson.line", "Lesson from %s: cultivation x%s, %s s left");
		// 2.4.10: the market, the vault's goods, the registrar (world/SectTrade, world/Residence)
		Lang.def(P + "guide.ask.tokenhall", "Where is the token hall?");
		Lang.def(P + "guide.place.tokenhall", "the token hall");
		Lang.def(P + "market.buy", "%s x %s: %s qi crystals");
		Lang.def(P + "market.greet", "\"The sect's market. Prices are in qi crystals; low-grade and medium-grade crystals are taken too, and change is given.\"");
		Lang.def(P + "market.purse", "Your purse is worth %s lowest-grade qi crystals.");
		Lang.def(P + "market.sell", "Sell the herbs and beast cores you carry");
		Lang.def(P + "market.sell.none", "You carry nothing the merchant wants, or too little to be worth a crystal.");
		Lang.def(P + "market.sell.tip", "Higher-tier herbs fetch more, and rare herbs and beast cores more still.");
		Lang.def(P + "market.sold", "Sold for %s lowest-grade qi crystals' worth.");
		Lang.def(P + "registrar.again", "Ask for a new token");
		Lang.def(P + "registrar.again.tip", "The old one, wherever it is, stops pointing.");
		Lang.def(P + "registrar.dead", "This token is struck from the ledger. It points nowhere.");
		Lang.def(P + "registrar.elsewhere", "\"The ledger still shows you in another sect's beds. That will be put right.\"");
		Lang.def(P + "registrar.exchange", "Exchange my token");
		Lang.def(P + "registrar.exchange.tip", "Your rank has risen: a new bed, a new token, and your old bed freed.");
		Lang.def(P + "registrar.far", "Your bed in the %s lies %s.");
		Lang.def(P + "registrar.fetching", "\"The ledger is being fetched. Ask again in a moment.\"");
		Lang.def(P + "registrar.full", "\"Every bed of your rank is held. Ask me again later.\"");
		Lang.def(P + "registrar.full.keep", "\"Every bed of your rank is held. Keep your token; ask me again later.\"");
		Lang.def(P + "registrar.given", "\"Here is your token: %s. Its needle turns to your bed, which lies %s.\"");
		Lang.def(P + "registrar.greet", "\"Every disciple sleeps somewhere. The token says where, and the sect wakes you there if you fall.\"");
		Lang.def(P + "registrar.hint", "The registrar in your sect's token hall has a residence token for you: a bed of your own.");
		Lang.def(P + "registrar.label.core", "Core disciple's courtyard");
		Lang.def(P + "registrar.label.inner", "Inner disciple's room");
		Lang.def(P + "registrar.label.outer", "Outer disciple's bunk");
		Lang.def(P + "registrar.lore", "A residence token. Its needle turns to your bed; use it to be shown the way.");
		Lang.def(P + "registrar.notyours", "This is another disciple's bed.");
		Lang.def(P + "registrar.receive", "Receive my residence token");
		Lang.def(P + "registrar.reissued", "\"A new token. The old one is struck from the ledger.\"");
		Lang.def(P + "registrar.released", "Your residence token is struck from the ledger: you no longer belong to that sect.");
		Lang.def(P + "registrar.respawn", "If you fall, you will wake there.");
		Lang.def(P + "registrar.respawn.later", "Once the building stands, you will wake there if you fall.");
		Lang.def(P + "registrar.title", "Registrar");
		Lang.def(P + "registrar.visit", "Your new rank comes with a new bed. Visit the token hall to exchange your residence token.");
		Lang.def(P + "registrar.visitor", "\"I keep the residence tokens of the sect's own disciples. Join, and come back.\"");
		Lang.def(P + "registrar.way", "Show me the way to my bed");
		Lang.def(P + "registrar.woken", "Your bed in the sect stands now. If you fall, you will wake there.");
		Lang.def(P + "vault.goods", "The goods shelf asks only contribution: no token. It is filled again each week. You hold %s contribution.");
		Lang.def(P + "vault.goods.bath", "an herbal bath");
		Lang.def(P + "vault.goods.cores", "2 beast cores");
		Lang.def(P + "vault.goods.formations", "2 formation cores");
		Lang.def(P + "vault.goods.herbs", "8 spirit herbs");
		Lang.def(P + "vault.goods.line", "%s: %s contribution (%s left this week)");
		Lang.def(P + "vault.goods.lowcrystals", "8 low-grade qi crystals");
		Lang.def(P + "vault.goods.lowmat", "a spirit silk cultivation mat");
		Lang.def(P + "vault.goods.medcrystals", "2 medium-grade qi crystals");
		Lang.def(P + "vault.goods.rareherbs", "4 rare spirit herbs");
		Lang.def(P + "vault.goods.weapon", "a Mystic Steel weapon");
	}
}
