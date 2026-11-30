package com.myriadthunder.core;

/**
 * 2.5.0.0: the words of the new screen chrome, the Codex page, the options page, the notices and the compact HUD, for
 * langdump. The words of the Codex entries themselves are in CodexText (generated from tools/ui/codex_text.py).
 */
public final class UiText {
	private UiText() {}

	public static final String P = Lang.NS + "ui.";

	private static void d(String key, String en) { Lang.def(P + key, en); }

	public static void init() {
		// the sections of the K screen
		d("tab.cultivate", "Cultivate");
		d("tab.codex", "Codex");
		d("tab.options", "Options");
		d("fold.hide", "Hide");
		d("fold.show", "Show");
		d("next", "Next:");
		d("sect.more", "More about your sect");

		// the first minutes
		d("welcome.line", "The Codex has its first entries for you. Read them when you wish.");
		d("welcome.btn", "Open");
		d("create.codex", "The Codex, a notebook the game keeps for you, joins this screen once you begin. Everything you meet is written there.");
		d("create.controls.head", "Controls");
		d("create.controls.text", "%s opens this screen, and the Codex is one of its sections. %s circulates (press as the light crosses the gold mark). %s guards against lightning. %s is Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only then. Right-click a herb to eat it.");

		// the Codex page
		d("codex.head", "Codex");
		d("codex.intro", "Your notebook. The game writes an entry when you meet something new, and adds to it as you come to understand it. A new or grown entry is marked with a dot.");
		d("codex.found", "%s entries found.");
		d("codex.cat", "%s (%s)");
		d("codex.read", "Read");
		d("codex.back", "Back to the list");
		d("codex.state.1", "Heard of");
		d("codex.state.2", "Seen");
		d("codex.state.3", "Met");
		d("codex.state.4", "Understood");
		d("codex.unfound", "Not found yet. Its page is shown here because every section is switched on in the options.");
		d("codex.note.head", "Your note");
		d("codex.note.hint", "A line of your own, up to 200 characters");
		d("codex.note.save", "Save");
		d("codex.note.refused", "You keep up to 64 notes. Clear one to write another.");
		d("codex.journal.head", "Journal page");
		d("codex.journal.hint", "Anything you want to remember, up to 200 characters");
		d("codex.journal.open", "Write");
		d("codex.journal.empty", "Your free page is empty.");
		d("codex.new.mark", "new");

		// the options page
		d("options.head", "Options");
		d("options.hud", "HUD detail: %s");
		d("options.hud.compact", "compact");
		d("options.hud.full", "full");
		d("options.hud.tip", "Compact shows only what matters now: the qi bar, buffs when you have them, and the circulation bar while a charge is ready. Full shows everything, always.");
		d("options.hud.btn", "Change");
		d("options.showall", "Every section of this screen: %s");
		d("options.showall.tip", "Sections appear as you meet their subject. Turn this on to list them all now. Nothing is hidden by the game, only the screen that shows it.");
		d("options.notices", "Notices: %s");
		d("options.notices.tip", "A short line near the top of the screen when something new reaches your Codex.");
		d("options.on", "on");
		d("options.off", "off");
		d("options.toggle", "Change");
		d("options.controls.head", "Keys");
		d("options.controls.abilities", "Your ability slots");
		d("options.controls.where", "Change a key under Options, Controls, Key Binds.");
		d("options.controls.nokey", "The Codex has no key until you set one there, for a shortcut.");
		d("options.about.head", "About the screens");
		d("options.about.text", "A section of this screen appears the first time its subject comes up: the Body when you have points to spend, the Sect when you first hear of one, and so on. A section never goes away once it has appeared, except that the Martial section is not listed once you commit to the Cultivator path. The numbers and rules behind a section are the same whether it is shown or not.");

		// the notices
		d("chip.new", "New in your Codex: %s");
		d("chip.grown", "Your Codex has grown: %s");
		d("chip.many", "%s new Codex entries. Press %s to read them.");
		d("chip.tab", "A new section in the %s: %s");
		d("chip.tabs", "New sections in the %s: %s");
		d("screen.plain", "cultivation screen");
		d("chip.many.nokey", "%s new Codex entries. Read them in the Codex section of the %s.");
		d("chip.grown.many.nokey", "%s Codex entries have grown. Read them in the Codex section of the %s.");
		d("chip.grown.many", "%s Codex entries have grown. Press %s to read them.");
	}
}
