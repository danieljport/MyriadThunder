package com.myriadthunder.client;

import com.myriadthunder.client.CultivationScreen.Row;
import com.myriadthunder.client.ui.UiSettings;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.View;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.myriadthunder.client.CultivationScreen.*;

/**
 * 2.5.0.0: the Codex page (the list by category, one entry opened, the player's own line on it) and the options page.
 * The entry being read, and the line being typed, are kept here and not on the screen, because the screen is rebuilt every
 * two seconds while it is open and the typing must survive that.
 */
final class CodexPage {
	private CodexPage() {}

	/** The entry open for reading (an id, or Codex.JOURNAL for the free page), or null for the list. */
	static String picked;
	/** The line being typed, or null when the box shows the saved one. */
	static String draft;
	static EditBox box;
	static boolean focusWas;
	static int cursorWas;

	static String ui(String key, Object... args) { return CultivationScreen.ui(key, args); }

	/** Opens an entry for reading (or the list, with null), and tells the server so its new mark goes. */
	static void show(String id) {
		View v = ClientState.view;
		if (id != null && v != null && v.c != null && Codex.unread(v.c, id)) ClientState.send("codex_read", id, 0);
		if (!Objects.equals(id, picked)) { picked = id; draft = null; box = null; focusWas = false; FamilyTree.close(); }
	}

	/** The screen has closed: nothing of the page is kept. */
	static void close() { picked = null; draft = null; box = null; focusWas = false; FamilyTree.close(); }

	/** Leaving the page for another section: the entry open is forgotten, the typing with it. */
	static void leave(CultivationScreen s) {
		stash();
		if (s.tab != Tab.CODEX) { picked = null; draft = null; focusWas = false; }
	}

	/** The entry on the page grew while it was being read: it is read at once, so its new mark does not stay. */
	static void readOpen(Cultivator c) {
		if (c != null && picked != null && !Codex.JOURNAL.equals(picked) && Codex.unread(c, picked)) { ClientState.send("codex_read", picked, 0); Codex.read(c, picked); }
	}

	/** Does the note box have the keys now? */
	static boolean typing() { return box != null && box.isFocused(); }

	/** Before a rebuild: keep what is typed, and whether the box had the keys. */
	static void stash() {
		if (box != null) {
			draft = box.getValue();
			focusWas = box.isFocused();
			cursorWas = box.getCursorPosition();
			box = null;
		}
	}

	static boolean shown(Cultivator c, Codex.Entry e) { return Codex.state(c, e.id) > 0 || UiSettings.showAll; }

	/* ===================================================================== the Codex */

	static void build(CultivationScreen s, View v, Cultivator c) {
		if (picked != null && (Codex.JOURNAL.equals(picked) || (Codex.get(picked) != null && shown(c, Codex.get(picked))))) detail(s, c);
		else { picked = null; list(s, c); }
	}

	static void list(CultivationScreen s, Cultivator c) {
		s.head(ui("codex.head") + ". " + ui("codex.found", Codex.found(c)));
		s.line(ui("codex.intro"), DIM);
		String jl = Codex.line(c, Codex.JOURNAL);
		s.row(jl.isEmpty() ? ui("codex.journal.empty") : ui("codex.journal.head") + ": " + jl, jl.isEmpty() ? DIM : TEXT,
			btn(ui("codex.journal.open"), 56, () -> open(s, Codex.JOURNAL), true, null));
		boolean first = true;
		for (Codex.Cat cat : Codex.cats()) {
			List<Codex.Entry> es = new ArrayList<>();
			int fresh = 0;
			for (Codex.Entry e : Codex.entries()) if (e.cat.equals(cat.id()) && shown(c, e)) { es.add(e); if (Codex.unread(c, e.id)) fresh++; }
			if (es.isEmpty()) continue;
			es.sort(java.util.Comparator.comparingInt(e -> e.order));
			boolean open = first || (fresh > 0 && fresh <= 3);   // a few new ones stand open; a crowd stays folded under its dot
			first = false;
			s.fold("codex.cat." + cat.id(), V6Client.t(cat.titleKey()) + " (" + es.size() + ")" + (fresh > 0 ? " ●" : ""), open, () -> {
				for (Codex.Entry e : es) {
					boolean unread = Codex.unread(c, e.id);
					int st = Codex.state(c, e.id);
					String label = (unread ? "● " : "") + V6Client.t(e.titleKey) + (st > 0 ? "  (" + ui("codex.state." + st) + ")" : "");
					s.row(label, unread ? GOLD : st > 0 ? TEXT : DIM, btn(ui("codex.read"), 50, () -> open(s, e.id), true, null));
				}
			});
		}
	}

	/** Reads an entry (or goes back to the list with null). */
	static void open(CultivationScreen s, String id) {
		show(id);
		s.scroll = 0;
		s.rebuildWidgets();
	}

	static void detail(CultivationScreen s, Cultivator c) {
		String id = picked;
		boolean journal = Codex.JOURNAL.equals(id);
		Codex.Entry e = journal ? null : Codex.get(id);
		int state = journal ? 0 : Codex.state(c, id);
		readOpen(c);
		String title = journal ? ui("codex.journal.head") : V6Client.t(e.titleKey) + (state > 0 ? "  (" + ui("codex.state." + state) + ")" : "");
		s.rows.add(new Row(title, HEAD, List.of(btn(ui("codex.back"), 110, () -> open(s, null), true, null)), true));
		if (journal) s.line(ui("codex.journal.hint"), DIM);
		else {
			if (state == 0) s.line(ui("codex.unfound"), DIM);
			int shown = state == 0 ? Codex.MAX_STATE : state;
			for (int st : e.states()) if (st <= shown) s.line(V6Client.t(e.text(st)));
			if (state >= Codex.MET && id.startsWith("family.")) FamilyTree.rows(s, c, id.substring("family.".length()));   // 2.5.1.7: the family tree (D-T6)
		}
		if (journal || state > 0) noteBox(s, c, id);
	}

	/** The box for the player's own line, and its Save button, on one row. */
	static void noteBox(CultivationScreen s, Cultivator c, String id) {
		String saved = Codex.line(c, id);
		if (draft != null && draft.equals(saved)) draft = null;
		s.head(ui("codex.note.head"));
		Row r = new Row("", 0, List.of(), false, null, 20, (g, x, y, w, mx, my) -> {});
		s.rows.add(r);
		s.widgetRows.put(r, (x, y, w) -> {
			int bw = w - 60;
			EditBox b = new EditBox(Minecraft.getInstance().font, x, y, bw, 18, Component.literal(ui("codex.note.head")));
			b.setMaxLength(Codex.NOTE_MAX);
			b.setHint(Component.literal(ui("codex.note.hint")));
			b.setValue(draft != null ? draft : saved);
			b.setResponder(t -> draft = t);
			s.put(b);
			box = b;
			if (focusWas) { s.setFocused(b); b.setFocused(true); b.setCursorPosition(Math.min(cursorWas, b.getValue().length())); b.setHighlightPos(b.getCursorPosition()); }
			Button save = Button.builder(Component.literal(ui("codex.note.save")), z -> save(id)).bounds(x + bw + 4, y - 1, 56, 20).build();
			s.put(save);
		});
	}

	static void save(String id) {
		String t = Codex.clean(draft != null ? draft : "");
		if (box != null) t = Codex.clean(box.getValue());
		int room = 256 - id.length() - 1;
		if (t.length() > room) { t = t.substring(0, room); if (!t.isEmpty() && Character.isHighSurrogate(t.charAt(t.length() - 1))) t = t.substring(0, t.length() - 1); }
		draft = t;
		ClientState.send("codex_note", id + "|" + t, 0);
	}

	/* ===================================================================== the options */

	static void options(CultivationScreen s, View v, Cultivator c) {
		s.head(ui("options.head"));
		s.row(ui("options.hud", ui(UiSettings.hudFull ? "options.hud.full" : "options.hud.compact")),
			btn(ui("options.hud.btn"), 56, () -> { UiSettings.hudFull = !UiSettings.hudFull; UiSettings.save(); s.rebuildWidgets(); }, true, ui("options.hud.tip")));
		s.row(ui("options.showall", ui(UiSettings.showAll ? "options.on" : "options.off")),
			btn(ui("options.toggle"), 56, () -> { UiSettings.showAll = !UiSettings.showAll; UiSettings.save(); s.rebuildWidgets(); }, true, ui("options.showall.tip")));
		s.row(ui("options.notices", ui(UiSettings.notices ? "options.on" : "options.off")),
			btn(ui("options.toggle"), 56, () -> { UiSettings.notices = !UiSettings.notices; UiSettings.save(); s.rebuildWidgets(); }, true, ui("options.notices.tip")));
		// 2.5.1.11: the effects setting and the foundation ring (com.myriadthunder.client.effects.FxSettings)
		s.row(ui("options.fx", ui("options.fx." + com.myriadthunder.client.effects.FxSettings.level().name().toLowerCase(java.util.Locale.ROOT))),
			btn(ui("options.fx.btn"), 56, () -> { com.myriadthunder.client.effects.FxSettings.nextLevel(); s.rebuildWidgets(); }, true, ui("options.fx.tip")));
		s.row(ui("options.ring", ui("options.ring." + com.myriadthunder.client.effects.FxSettings.ring().name().toLowerCase(java.util.Locale.ROOT))),
			btn(ui("options.fx.btn"), 56, () -> { com.myriadthunder.client.effects.FxSettings.nextRing(); s.rebuildWidgets(); }, true, ui("options.ring.tip")));
		s.fold("options.keys", ui("options.controls.head"), true, () -> {
			for (KeyMapping k : new KeyMapping[]{MyriadThunderClient.SCREEN, MyriadThunderClient.CODEX, MyriadThunderClient.CIRCULATE, MyriadThunderClient.GUARD, MyriadThunderClient.BREATH, MyriadThunderClient.STORAGE})
				if (k != null && !k.isUnbound()) s.line(keyName(k) + "  " + Component.translatable(k.getName()).getString());
			StringBuilder sb = new StringBuilder();
			for (KeyMapping k : V6Client.KEYS) if (k != null) sb.append(keyName(k)).append(' ');
			s.line(sb.toString().trim() + "  " + ui("options.controls.abilities"));
			s.line(ui("options.controls.where") + (unbound(MyriadThunderClient.CODEX) ? " " + ui("options.controls.nokey") : ""), DIM);
		});
		s.fold("options.about", ui("options.about.head"), false, () -> s.line(ui("options.about.text"), DIM));
	}

	/** Is this key unbound? Its name would read "Not bound" in a sentence, so the sentences that name a key have a variant for that. */
	static boolean unbound(KeyMapping k) { return k == null || k.isUnbound(); }

	/** How the notices name the cultivation screen: by its key ("K screen"), or plainly when that key is unbound. */
	static String screenName() { KeyMapping k = MyriadThunderClient.SCREEN; return unbound(k) ? ui("screen.plain") : keyName(k) + " screen"; }

	private static final java.util.Map<KeyMapping, String> NAMES = new java.util.IdentityHashMap<>();
	private static long namesAt;

	/** The name of the key a mapping is bound to, as the player sees it (kept for a second: the HUD asks every frame, and a rebinding shows within a second). */
	static String keyName(KeyMapping k) {
		if (k == null) return "";
		long now = System.nanoTime() / 1_000_000L;
		if (now - namesAt > 1000 || now < namesAt) { NAMES.clear(); namesAt = now; }
		String n = NAMES.get(k);
		if (n == null) { n = k.getTranslatedKeyMessage().getString(); NAMES.put(k, n); }
		return n;
	}
}
