package com.myriadthunder.client;

import com.myriadthunder.client.ui.UiSettings;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Disclosure;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Physiques;
import com.myriadthunder.core.Points;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.View;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

import static com.myriadthunder.client.CultivationHud.num;

/** The cultivation screen (K): one tab for each part of the game. */
public final class CultivationScreen extends net.minecraft.client.gui.screens.Screen {

	public enum Tab {
		CULTIVATE("cultivate", "Cultivate"), CODEX("codex", "Codex"), METHODS("methods", "Methods"), BODY("body", "Body"), MARTIAL("martial", "Martial"), LAWS("laws", "Laws"),
		ALCHEMY("alchemy", "Alchemy"), SECT("sect", "Sect"), GEAR("gear", "Gear"), CHRONICLE("chronicle", "Chronicle"), OPTIONS("options", "Options");
		final String id, label;
		Tab(String id, String label) { this.id = id; this.label = label; }
		static Tab byId(String id) { for (Tab t : values()) if (t.id.equals(id)) return t; return null; }
	}

	static final int GOLD = 0xFFF2C76B, TEXT = 0xFFE8E8E8, DIM = 0xFFA0A0A8, HEAD = 0xFFFFE3A0, GOOD = 0xFF8FE08F, BAD = 0xFFFF8080, QI = 0xFF6CD3FF, MART = 0xFFFF9A6C;

	record Btn(String label, int width, Runnable action, boolean active, String tip) {}
	/** Something drawn in place of text: the pressure point figure. x, y: its corner; w: the row's width. */
	interface Draw { void draw(GuiGraphicsExtractor g, int x, int y, int w, int mouseX, int mouseY); }
	/** icon: drawn 16 px left of the text (null for none); draw and height: a picture row. */
	record Row(String text, int color, List<Btn> btns, boolean heading, Identifier icon, int height, Draw draw) {
		Row(String text, int color, List<Btn> btns, boolean heading) { this(text, color, btns, heading, null, 0, null); }
	}
	/** A spot on a picture that answers a click. */
	record Hot(int x, int y, int w, int h, Runnable action) {}
	final List<Hot> hots = new ArrayList<>();

	/** The pages, one for each tab (2.4.29, a plain list: the data of a page is built apart from its layout). */
	interface Page { void build(View v, Cultivator c); }
	final java.util.Map<Tab, Page> pages = new java.util.EnumMap<>(Tab.class);
	{
		pages.put(Tab.CULTIVATE, this::cultivate);
		pages.put(Tab.CODEX, (v, c) -> CodexPage.build(this, v, c));
		pages.put(Tab.OPTIONS, (v, c) -> CodexPage.options(this, v, c));
		pages.put(Tab.METHODS, this::methods);
		pages.put(Tab.BODY, this::body);
		pages.put(Tab.MARTIAL, this::martial);
		pages.put(Tab.LAWS, this::laws);
		pages.put(Tab.ALCHEMY, this::alchemy);
		pages.put(Tab.SECT, this::sect);
		pages.put(Tab.GEAR, this::gear);
		pages.put(Tab.CHRONICLE, this::chronicle);
	}

	Tab tab;
	int scroll;
	final List<Row> rows = new ArrayList<>();
	final List<Placed> placed = new ArrayList<>();
	record Placed(List<FormattedCharSequence> lines, int color, int x, int y, Identifier icon, Draw draw, int w) {}
	int panelX, panelY, panelW, panelH, contentTop, contentBottom, totalHeight, tabRows = 1;
	/** 2.5.0.0: the content column (right of the side list when the panel is wide enough). */
	int contentX, contentW;
	static final int NAV_W = 82;
	/** Rows that stand for a widget (an edit box): made when the row is on screen. */
	interface WidgetMaker { void make(int x, int y, int w); }
	final java.util.IdentityHashMap<Row, WidgetMaker> widgetRows = new java.util.IdentityHashMap<>();
	/** The folds the player has opened or closed (kept while the game runs). */
	static final java.util.Map<String, Boolean> FOLDS = new java.util.HashMap<>();
	/** The labels of the tab buttons, for the unread marks. */
	final List<Tab> shownTabs = new ArrayList<>();

	public CultivationScreen(Tab tab) {
		super(Component.literal("Myriad Thunder"));
		this.tab = tab;
	}

	/** An entry to open the Codex on when the screen starts (consumed once). */
	String openEntry;

	/** Opens the screen on the Codex: on an entry (the notice, an item), or on the list with null. */
	public static CultivationScreen codex(String entry) {
		CultivationScreen s = new CultivationScreen(Tab.CODEX);
		s.openEntry = entry;
		return s;
	}

	@Override protected void init() {
		ClientState.send("screen", "", 1);
		if (tab == Tab.CODEX && openEntry != null) CodexPage.show(openEntry);
		openEntry = null;
		build();
		seenTab();
	}

	@Override public void removed() { CodexPage.close(); ClientState.send("screen", "", 0); }

	@Override public boolean isPauseScreen() { return false; }

	/** The server's full view has come: build the page again, unless a line is being typed (that would end its selection and any input method composition). */
	void refresh() {
		if (!CodexPage.typing()) { rebuildWidgets(); return; }
		View v = ClientState.view;
		if (v != null) CodexPage.readOpen(v.c);   // the page is left alone, but what grew under the reader's eyes is still read
	}

	@Override protected void rebuildWidgets() { CodexPage.stash(); clearWidgets(); build(); }

	/** A widget made while the page is laid out (the Codex note box). */
	<T extends net.minecraft.client.gui.components.AbstractWidget> T put(T w) { return addRenderableWidget(w); }

	/** Tell the server the player has opened the section, so its new mark goes. */
	void seenTab() {
		View v = ClientState.view;
		if (v != null && v.c != null && Disclosure.isNew(v.c, tab.id)) ClientState.send("ui_seen", tab.id, 0);
	}

	/** Is this section listed? A section the screen was opened on is always listed. */
	boolean listed(Tab t, Cultivator c) {
		if (!c.created) return t == Tab.CULTIVATE || t == Tab.CODEX || t == Tab.OPTIONS;
		if (t == Tab.MARTIAL && "CULTIVATOR".equals(c.path)) return false;
		if (t == Tab.CULTIVATE || t == Tab.CODEX || t == Tab.OPTIONS || t == tab) return true;
		return UiSettings.showAll || Disclosure.shown(c, t.id);
	}

	static String tabLabel(Tab t, Cultivator c) {
		return t == Tab.LAWS && "MARTIAL".equals(c.path) ? "Intents" : t == Tab.METHODS ? V6Client.t(com.myriadthunder.core.Lang.NS + "tab.methods")
			: t == Tab.GEAR ? V6Client.t(com.myriadthunder.core.GearText.P + "tab") : t == Tab.CODEX || t == Tab.OPTIONS || t == Tab.CULTIVATE ? ui("tab." + t.id) : t.label;
	}

	void build() {
		panelW = Math.min(width - 16, 440);
		panelH = height - 16;
		panelX = (width - panelW) / 2;
		panelY = 8;
		View v = ClientState.view;
		Cultivator c = v == null ? null : v.c;
		shownTabs.clear();
		widgetRows.clear();
		boolean side = panelW >= 360;
		contentX = panelX + 10;
		contentW = panelW - 20;
		tabRows = 0;
		// before a path is chosen the creation page stands alone, until there is a Codex to read (a life that ended keeps its entries)
		// or the Codex key opened the screen on the Codex or the options, which get a way back
		boolean pre = c != null && !c.created;
		if (pre && tab != Tab.CODEX && tab != Tab.OPTIONS) tab = Tab.CULTIVATE;
		if (c != null && (c.created || tab != Tab.CULTIVATE || Codex.found(c) > 0)) {
			if (tab == Tab.MARTIAL && "CULTIVATOR".equals(c.path)) tab = Tab.CULTIVATE;
			for (Tab t : Tab.values()) if (listed(t, c)) shownTabs.add(t);
			if (side) {
				// a list down the left, one button for each section met, the options last
				int th = Math.max(14, Math.min(20, (panelH - 12) / Math.max(1, shownTabs.size())));
				for (int i = 0; i < shownTabs.size(); i++) addTabButton(shownTabs.get(i), c, panelX + 4, panelY + 6 + i * (th + 2), NAV_W - 4, th - 2);
				contentX = panelX + NAV_W + 6;
				contentW = panelW - NAV_W - 14;
				contentTop = panelY + 8;
			} else {
				// narrow: the tabs along the top, in two rows when a name will not fit
				int per = (panelW - 8) / shownTabs.size() >= 48 ? shownTabs.size() : (shownTabs.size() + 1) / 2;
				int tw = (panelW - 8) / per;
				tabRows = (shownTabs.size() + per - 1) / per;
				for (int i = 0; i < shownTabs.size(); i++) addTabButton(shownTabs.get(i), c, panelX + 4 + (i % per) * tw, panelY + 4 + (i / per) * 20, tw - 2, 18);
				contentTop = panelY + 8 + 20 * tabRows;
			}
		} else contentTop = panelY + 8;
		contentBottom = panelY + panelH - 6;
		rows.clear();
		if (v == null || c == null) rows.add(new Row("Waiting for the server...", DIM, List.of(), false));
		else if (!c.created && tab == Tab.CULTIVATE) creation(v, c);
		else pages.get(tab).build(v, c);
		layout();
	}

	void addTabButton(Tab t, Cultivator c, int x, int y, int w, int h) {
		boolean fresh = t == Tab.CODEX ? Codex.unreadCount(c) > 0 : Disclosure.isNew(c, t.id);
		Component label = Component.literal(tabLabel(t, c));
		if (fresh) label = label.copy().append(Component.literal(" ●").withStyle(net.minecraft.ChatFormatting.GOLD));
		Button b = Button.builder(label, x0 -> { tab = t; scroll = 0; CodexPage.leave(this); rebuildWidgets(); seenTab(); }).bounds(x, y, w, h).build();
		b.active = t != tab;
		addRenderableWidget(b);
	}

	/** Set while the page is only being measured: no widget is made. */
	private boolean dry;

	/** Measures the page, keeps the scroll within it (a fold closed or a row gone can shorten the page), then places it. */
	void layout() {
		dry = true;
		layoutPass();
		dry = false;
		scroll = Math.max(0, Math.min(scroll, totalHeight - (contentBottom - contentTop)));
		layoutPass();
	}

	/** Places rows and their buttons, skipping what is scrolled out of view. */
	private void layoutPass() {
		placed.clear();
		hots.clear();
		int x = contentX, w = contentW;
		int y = contentTop - scroll;
		for (Row r : rows) {
			if (r.draw() != null) {
				int h = r.height() + 3;
				// a picture may stand half out of view: it is clipped to the panel when drawn
				if (y + h > contentTop && y < contentBottom) {
					WidgetMaker wm = widgetRows.get(r);
					if (wm != null) { if (!dry && y >= contentTop && y + r.height() <= contentBottom) wm.make(x, y, w); }
					else placed.add(new Placed(List.of(), 0, x, y, null, r.draw(), w));
				}
				y += h;
				continue;
			}
			int bw = 0;
			for (Btn b : r.btns()) bw += b.width() + 2;
			int ix = r.icon() == null ? 0 : 20;
			int textW = Math.max(60, w - bw - 4 - ix);
			List<FormattedCharSequence> lines = font.split(Component.literal(r.text()), textW);
			int h = Math.max(r.btns().isEmpty() && r.icon() == null ? 0 : r.icon() != null ? 18 : 20, lines.size() * 10) + (r.heading() ? 6 : 3);
			if (r.heading()) y += 4;
			boolean visible = y >= contentTop && y + h <= contentBottom + 2;
			if (visible) {
				placed.add(new Placed(lines, r.color(), x + ix, y + (r.btns().isEmpty() ? 0 : Math.max(0, (20 - lines.size() * 10) / 2)), r.icon(), null, w));
				int bx = x + w - bw + 2;
				for (Btn b : r.btns()) {
					Button btn = Button.builder(Component.literal(b.label()), z -> b.action().run()).bounds(bx, y, b.width(), 20).build();
					btn.active = b.active();
					if (b.tip() != null) btn.setTooltip(Tooltip.create(Component.literal(b.tip())));
					if (!dry) addRenderableWidget(btn);
					bx += b.width() + 2;
				}
			}
			y += h;
		}
		totalHeight = y + scroll - contentTop;
	}

	@Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (e.button() == 0 && e.y() >= contentTop && e.y() < contentBottom) for (Hot h : hots) {
			if (e.x() >= h.x() && e.x() < h.x() + h.w() && e.y() >= h.y() && e.y() < h.y() + h.h()) { h.action().run(); return true; }
		}
		return super.mouseClicked(e, dbl);
	}

	@Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		int max = Math.max(0, totalHeight - (contentBottom - contentTop));
		int ns = (int) Math.max(0, Math.min(max, scroll - sy * 24));
		if (ns != scroll) { scroll = ns; rebuildWidgets(); }
		return true;
	}

	@Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xE0101018);
		g.outline(panelX, panelY, panelW, panelH, 0xFF6A5A30);
		if (contentX > panelX + 20) g.fill(contentX - 4, panelY + 4, contentX - 3, panelY + panelH - 4, 0xFF3A3220);   // the rule between the list and the page
		hots.clear();
		for (Placed p : placed) {
			if (p.draw() != null) {
				g.enableScissor(panelX, contentTop, panelX + panelW, contentBottom);
				p.draw().draw(g, p.x(), p.y(), p.w(), mouseX, mouseY);
				g.disableScissor();
				continue;
			}
			int y = p.y();
			if (p.icon() != null) {
				// physique icons are 16 px; the sea and soul icons are drawn from 32 px art
				int src = p.icon().getPath().contains("/sea/") || p.icon().getPath().contains("/msoul/") || p.icon().getPath().contains("/intent/") ? 32 : 16;
				g.blit(RenderPipelines.GUI_TEXTURED, p.icon(), p.x() - 20, y, 0, 0, 16, 16, src, src, src, src);
			}
			for (FormattedCharSequence line : p.lines()) { g.text(font, line, p.x(), y, p.color()); y += 10; }
		}
		int max = Math.max(0, totalHeight - (contentBottom - contentTop));
		if (max > 0) {
			int track = contentBottom - contentTop;
			int knob = Math.max(12, track * track / Math.max(1, totalHeight));
			int ky = contentTop + (int) ((track - knob) * (scroll / (double) max));
			g.fill(panelX + panelW - 5, ky, panelX + panelW - 3, ky + knob, 0xFF6A5A30);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	/** The text of the screens and the Codex, by key (core/UiText). */
	static String ui(String key, Object... args) { return V6Client.t(com.myriadthunder.core.UiText.P + key, args); }

	/** A heading with a hide or show button: what is under it is built only while it is open. */
	void fold(String id, String title, boolean open, Runnable body) {
		boolean o = FOLDS.getOrDefault(id, open);
		rows.add(new Row(title, HEAD, List.of(btn(o ? ui("fold.hide") : ui("fold.show"), 44, () -> { FOLDS.put(id, !o); rebuildWidgets(); }, true, null)), true));
		if (o) body.run();
	}

	/** A bar with its words drawn over it (one row of the page). */
	void bar(String text, double frac, int colour, int spare) {
		rows.add(new Row("", 0, List.of(), false, null, 11, (g, x, y, w, mx, my) -> {
			g.fill(x, y, x + w, y + 11, 0xFF1C1C26);
			double f = Math.max(0, Math.min(1, frac));
			g.fill(x, y, x + (int) Math.round(w * f), y + 11, colour);
			if (frac > 1) g.fill(x, y, x + (int) Math.round(w * Math.min(1, (frac - 1) / Data.FOUND_CAP)), y + 3, spare);
			g.outline(x, y, w, 11, 0xFF3A3A48);
			g.text(font, text, x + 3, y + 2, 0xFFFFFFFF);
		}));
	}

	/* ===================================================================== helpers */

	void head(String s) { rows.add(new Row(s, HEAD, List.of(), true)); }
	void line(String s) { rows.add(new Row(s, TEXT, List.of(), false)); }
	void line(String s, int col) { rows.add(new Row(s, col, List.of(), false)); }
	void row(String s, Btn... b) { rows.add(new Row(s, TEXT, List.of(b), false)); }
	void row(String s, int col, Btn... b) { rows.add(new Row(s, col, List.of(b), false)); }
	static Btn btn(String label, int w, Runnable r, boolean active, String tip) { return new Btn(label, w, r, active, tip); }
	static Runnable act(String a, String arg, double v) { return () -> ClientState.send(a, arg, v); }
	static String pct(double v) { return Math.round(v * 100) + "%"; }
	static String time(double sec) {
		int s = (int) Math.ceil(sec);
		return s >= 3600 ? (s / 3600) + " h " + (s % 3600 / 60) + " min" : s >= 60 ? (s / 60) + " min " + (s % 60) + " s" : s + " s";
	}

	/* ===================================================================== tabs */

	void creation(View v, Cultivator c) {
		head("A new life begins");
		if (com.myriadthunder.core.Entry.unread(c)) {
			// 2.4.54: root and body are fixed at birth, and read later by a measuring stone
			line(V6Client.of(com.myriadthunder.core.Lang.dk(com.myriadthunder.core.Lang.NS + "entry.unknown", "Your spirit root and your body are fixed at birth, and not yet known to you. A sect's liaison hut in the villages, a sect office in a town, or a sect's examiner will measure them.")));
		} else {
			line("Your spirit root: " + Data.rootGrade(c.root.size()) + " of " + Rules.rootText(c) + ". Fewer elements cultivate faster; more elements give more special effects.");
			physique(c, true);
			double[] o = Physiques.odds(c.lives);
			row("Rerolls left: " + c.rerolls, btn("Reroll root and body", 120, act("reroll", "", 0), c.rerolls > 0, tr("physique.odds", pct(o[0]), pct(o[1]), pct(o[2]), String.format("%.1f%%", o[3] * 100))));
		}
		head("Choose your path");
		for (Data.Path p : Data.Path.values()) {
			String why = Rules.pathFits(c, p);
			row(p.label + ". " + p.desc, why == null ? TEXT : DIM, btn("Begin", 60, act("create", p.name(), 0), why == null,
				why != null ? V6Client.of(why) : "Begin on the " + p.label + " path. A Dual cultivator can commit to one path later."));
		}
		if (!com.myriadthunder.core.Entry.unread(c)) fold("create.elements", "Your root's elements", false, () -> {
			for (Data.Element e : c.rootEls()) line("  " + e.label + " " + e.han + ": " + e.specialText, DIM);
		});
		if (Codex.found(c) == 0) line(ui("create.codex"), DIM);   // a life that ended keeps its entries, and its Codex section is listed already
		fold("create.controls", ui("create.controls.head"), false, () -> line(ui("create.controls.text", CodexPage.keyName(MyriadThunderClient.SCREEN),
			CodexPage.keyName(MyriadThunderClient.CIRCULATE), CodexPage.keyName(MyriadThunderClient.GUARD), CodexPage.keyName(MyriadThunderClient.BREATH)), DIM));
	}

	void cultivate(View v, Cultivator c) {
		Data.Path path = c.path();
		if (Codex.unread(c, "welcome")) row(ui("welcome.line"), GOLD, btn(ui("welcome.btn"), 70, () -> { CodexPage.show("welcome"); tab = Tab.CODEX; scroll = 0; rebuildWidgets(); seenTab(); }, true, null));
		head(path.label + " path. " + (com.myriadthunder.core.Entry.unread(c) ? V6Client.of(com.myriadthunder.core.Lang.dk(com.myriadthunder.core.Lang.NS + "entry.root.unread", "Root not yet measured")) : Data.rootGrade(c.root.size()) + " of " + Rules.rootText(c)));
		if (v.gate != null) {
			head("Now: " + v.gate);
			if (v.gateVit >= 0) row("Vitality " + pct(v.gateVit) + ". Press V or G as each ring closes on the gold mark.", btn("Skip", 60, act("skip", "", 0), true, "Settle every strike left as a good guard."));
		}
		if (path.qi()) {
			head(v.realm + (c.r < Data.TRUE_IMMORTAL ? ", " + v.step : ""));
			if (c.r < Data.TRUE_IMMORTAL) {
				bar("Qi " + num(c.qi) + " / " + num(v.need) + "   +" + num(v.qiRate) + "/s", c.qi / Math.max(1e-9, v.need), 0xFF2F8DB8, 0xFFB8ECFF);
				line("Gather past the goal to make the step solid, up to +" + pct(Data.FOUND_CAP) + ". Solidity " + pct(v.found) + ". Foundation " + String.format("%.1f", c.fp) + " over " + c.sealed + " steps" + (v.foundGrade != null ? ": " + v.foundGrade : "") + ".", DIM);
				if (v.atLast) {
					String why = v.canBreak ? (c.r == 0 ? "Ready." : c.r == 1 ? "Ready: the " + Data.BT_PILL[1] + " decides it on a chance roll." : "Ready: hold a " + Data.BT_PILL[c.r] + " and face " + Data.TRIB_N[Math.min(10, c.r)] + " bolts.") : v.breakWhy;
					row("Major breakthrough. " + why, v.canBreak ? GOOD : DIM, btn("Break through", 100, act("breakthrough", "", 0), v.canBreak && v.gate == null, v.breakWhy));
				} else {
					row("Next step when your Qi is full" + (c.onlyFlawless ? " and the step is flawless" : "") + ".", btn("Advance", 70, act("advance", "", 0), c.qi >= v.need, null));
				}
			}
			if (v.core != null) line("Core: " + v.core + (v.soul != null ? ". Soul: " + v.soul : "") + ".", GOLD);
		}
		if (path.martial()) {
			head(v.martial);
			bar("Training " + num(c.mxp) + " / " + num(v.mNeed) + "   +" + num(v.mRate) + "/s", c.mxp / Math.max(1e-9, v.mNeed), 0xFFB8603A, 0xFFFFC2A8);
			line("Defeating foes trains you too.", DIM);
			if (c.duelPending > 0 || c.ascendReady) row("Your heart demon waits.", BAD, btn("Face it", 70, act("duel", "", 0), v.gate == null, null));
			if (c.waitingPill) line("Brew your martial pill to enter the next realm (Alchemy tab).", BAD);
		}
		if (v.hint != null) line(ui("next") + " " + v.hint, GOLD);
		fold("cult.tech", "Techniques", (c.r == 0 && c.ms < 3) || v.streakOpen, () -> {
			row("Circulation charges " + (int) Math.floor(c.circ) + " / " + v.circMax + ". Press G in the world as the light crosses the gold mark.");
			row(c.breathLeft > 0 ? "Breath of Heaven: x3 for " + time(c.breathLeft) : c.breathCd > 0 ? "Breath of Heaven returns in " + time(c.breathCd) : "Breath of Heaven is ready: x3 for 30 s.",
				btn("Breathe (B)", 80, act("breath", "", 0), c.breathCd <= 0, null));
			row("Advance by itself when Qi is full: " + (c.autoAdvance ? "on" : "off"), btn(c.autoAdvance ? "Turn off" : "Turn on", 70, act("toggle", "auto", 0), true, null));
			row("Only advance when the step is flawless: " + (c.onlyFlawless ? "on" : "off"), btn(c.onlyFlawless ? "Turn off" : "Turn on", 70, act("toggle", "flawless", 0), true, "When on, a step waits until circulation has tempered it fully."));
			lightStreak(v, c);
			line("Meditate: crouch and keep still for x" + (int) Rules.MEDITATE + "." + (v.meditating ? " You are meditating." : ""), v.meditating ? GOOD : DIM);
		});
		fold("cult.life", "Life", path == Data.Path.DUAL && c.r < 3 && c.martialRealm() < Data.MART_GOLDEN, () -> {   // the Dual choice stands open while it can still be made
			line(String.format("Age %.0f of %s. Played %s.", c.age, v.lifespan < 0 ? "eternity" : String.valueOf(Math.round(v.lifespan)), time(c.playSec)));
			if (path == Data.Path.DUAL) {
				String wc = Rules.pathFits(c, Data.Path.CULTIVATOR), wm = Rules.pathFits(c, Data.Path.MARTIAL);
				row("Commit to one path for +30% power.", btn("Cultivator", 70, commit("CULTIVATOR"), c.r < 3 && wc == null, wc != null ? V6Client.of(wc) : "Possible until Core Formation."),
					btn("Martial", 60, commit("MARTIAL"), c.martialRealm() < Data.MART_GOLDEN && wm == null, wm != null ? V6Client.of(wm) : "Possible until Entering Heavens Beyond the Path."));
			}
		});
	}

	/** 2.4.29: Light Streak, from Nascent Soul: a place from the journal, or coordinates. */
	void lightStreak(View v, Cultivator c) {
		String S = com.myriadthunder.core.GearText.S;
		if (!v.streakOpen) { if (c.r >= 3 || c.martialRealm() >= 3) line(V6Client.t(S + "locked"), DIM); return; }
		if (v.streaking) { row(V6Client.t(S + "head"), QI, btn(V6Client.t(S + "why.cancel"), 80, act("streak", "stop", 0), true, null)); return; }
		row(V6Client.t(S + "head") + ". " + V6Client.t(S + "intro", Math.round(v.streakSpeed), num(v.streakCost)), QI,
			btn(V6Client.t(S + "places"), 90, act("streak", "places", 0), true, null),
			btn(V6Client.t(S + "coords"), 80, () -> minecraft.gui.setScreen(new StreakScreen(this)), true, null));
	}

	/** 2.4.29: the gear page: what spiritual gear is, and the way to the equipment page. */
	void gear(View v, Cultivator c) {
		String P = com.myriadthunder.core.GearText.P;
		head(V6Client.t(P + "title"));
		line(V6Client.t(P + "intro"));
		row("", btn(V6Client.t(P + "open"), 160, act("gear", "", 0), true, null));
		head(V6Client.t("myriadthunder.storage.title"));
		line(V6Client.t("myriadthunder.storage.intro"));
		row("", btn(V6Client.t("myriadthunder.storage.open"), 160, act("storage", "", 0), true, null));
		if (v.streakOpen || c.r >= 3 || c.martialRealm() >= 3) {
			head(V6Client.t(com.myriadthunder.core.GearText.S + "head"));
			lightStreak(v, c);
		}
	}

	void body(View v, Cultivator c) {
		physique(c, false);
		head("Attributes. Free points: " + c.freePts);
		for (Data.Attr a : Data.Attr.values())
			row(a.label + " " + a.han + "  " + c.attr(a) + ". " + a.desc,
				btn("+1", 26, act("spend", a.name(), 1), c.freePts >= 1, null), btn("+10", 30, act("spend", a.name(), 10), c.freePts >= 10, null));
		line(String.format("Power %s. Attack +%.1f, health +%.0f, armour +%.1f, speed +%s.", num(v.power), v.mcAttack, v.mcHealth, v.mcArmor, pct(v.mcMove)));
		if (v.flight) line(v.flightCost <= 0 ? "You can fly: double-tap jump. Flight costs you nothing now, and is swifter with each realm." : "You can fly: double-tap jump. Flight burns " + num(v.flightCost) + " Qi a second, and is swifter with each realm.", GOOD);
		fold("body.world", "In the world", false, () -> {
			line(String.format("Critical chance %s, critical damage %s, dodge %s, damage taken -%s, lightning resistance %s.", pct(v.crit), pct(v.cdmg), pct(v.dodge), pct(v.dr), pct(v.lr)));
			line(V6Client.t("myriadthunder.mining.line", String.format(java.util.Locale.ROOT, "%.2f", 1 + com.myriadthunder.core.Mining.bonus(v.tau))));
			line(String.format("Armour penetration %s, life steal %s, regeneration %s per second, loot x%.2f.", pct(v.pen), pct(v.ls), pct(v.regen), v.loot));
			if (!v.phase.isEmpty()) line("Phase: " + v.phase.charAt(0) + v.phase.substring(1).toLowerCase() + ". Root resonance x" + String.format("%.2f", v.resonance) + ". Taiji: " + v.taijiBand + String.format(" (%+d).", Math.round(c.taiji)));
		});
		fold("body.root", "Spirit root", false, () -> {
			for (Data.Element e : c.rootEls())
				row(e.label + " " + e.han + ": " + e.specialText, btn("Refine away", 80, act("refine", e.name(), 0), c.root.size() > 1, "Possible at Five Energies Converging at the Origin, or with the Dao of Changes."));
		});
	}

	void martial(View v, Cultivator c) {
		head(v.martial);
		line("Training " + num(c.mxp) + " / " + num(v.mNeed) + ", " + num(v.mRate) + " per second.", MART);
		line("Stage tempering " + pct(v.mTemper) + ". Body " + String.format("%.1f", c.tq) + (v.temperGrade != null ? ": " + v.temperGrade : "") + ".");
		if (c.duelPending > 0 || c.ascendReady) {
			row(c.ascendReady ? "The final duel: break the heavens with the flesh." : "Heart-Demon Duel at the gate of " + Data.MARTIAL[c.duelPending].name() + ". Defeat your mirror within 90 seconds. Thunder Ward Pills and past defeats weaken it.",
				BAD, btn("Face it", 70, act("duel", "", 0), v.gate == null, null));
		}
		if (c.waitingPill) line("Waiting for your " + Data.MART_PILL[Math.min(Data.M_MAX, (c.ms + 1) / 3)] + ". Brew it at a Pill Furnace.", BAD);
		points(c);
		if (v.sea != null) rows.add(new Row(tr("sea.line", v.sea, String.valueOf(c.sea + 1)), GOLD, List.of(), false, icon("sea/sea_0" + (c.sea + 1)), 0, null));
		else line(tr("sea.none"), DIM);
		if (v.msoul != null) rows.add(new Row(tr("msoul.line", v.msoul, String.valueOf(c.msoul + 1)), GOLD, List.of(), false, icon("msoul/msoul_0" + (c.msoul + 1)), 0, null));
		else if (v.sea != null) line(tr("msoul.none"), DIM);
		fold("martial.ladder", "The ladder", false, () -> {
			int m = c.martialRealm();
			for (int i = 1; i <= Data.M_MAX; i++) {
				Data.Martial M = Data.MARTIAL[i];
				line((i <= m ? "Reached. " : "") + M.name() + " " + M.han() + (M.perk() != null ? ": " + M.perk() : "") + (Data.DUEL_GATE[i] ? " (heart demon)" : ""), i <= m ? GOOD : DIM);
			}
		});
	}

	void laws(View v, Cultivator c) {
		boolean mart = "MARTIAL".equals(c.path);
		head((mart ? "Intents" : "Laws") + ". Insight " + num(c.insight) + (v.lawsOpen ? ", " + num(v.insRate) + " per second" : ""));
		if (!v.lawsOpen) line(mart ? "Intents open at Entering Heavens Beyond the Path." : "Laws open at Nascent Soul, or at Core Formation with a strong foundation.", DIM);
		for (View.LawV L : v.laws) {
			String stars = "*".repeat(L.stars) + "-".repeat(Math.max(0, Data.MAX_STARS - L.stars));
			String intent = L.id.startsWith("i_") ? " " + tr("intent." + (L.id.equals("i_spear") ? "spearfx" : L.id.equals("i_taiji") ? "taijifx" : L.id.substring(2))) + "." : "";
			String text = L.name + " " + L.han + " [" + stars + "]  " + L.desc + " " + L.fx + intent + (L.stars < Data.MAX_STARS ? " Next: " + num(L.cost) + " insight." : "");
			Btn b = btn(L.stars == 0 ? "Learn" : "Deepen", 56, act("learn", L.id, 0), L.why == null, L.why);
			Identifier ic = L.id.startsWith("i_") ? icon("intent/" + L.id.substring(2)) : null;
			if (ic != null) rows.add(new Row(text, L.stars > 0 ? GOLD : TEXT, List.of(b), false, ic, 0, null));
			else row(text, L.stars > 0 ? GOLD : TEXT, b);
		}
	}

	void alchemy(View v, Cultivator c) {
		head("Alchemy level " + c.alchLvl + " (" + num(c.alchXp) + " / " + num(Rules.alchNeed(c.alchLvl)) + "). Furnace " + c.furnace.size() + " / " + v.furnaceSlots);
		if (!v.nearFurnace) line("Stand within five blocks of a Pill Furnace to brew. Craft one from four copper ingots, a furnace and three cobblestone.", BAD);
		for (Cultivator.Brew b : c.furnace) {
			Data.Recipe R = Data.RECIPES.get(b.recipe);
			line("  " + (R == null ? b.recipe : R.name() + " " + Data.GRADE_NAMES[R.tier()]) + ": " + time(b.left) + " left", QI);
		}
		head("Recipes (tier opens with each region)");
		for (View.RecipeV r : v.recipes) {
			String text = r.name + " " + Data.GRADE_NAMES[r.tier] + ". " + r.desc + " Needs " + r.inputs + ". Success " + pct(r.chance) + ", " + time(r.time) + ".";
			boolean ok = r.have == 1 && v.nearFurnace;
			row(text, r.have == 1 ? TEXT : DIM, btn("Brew", 40, act("brew", r.id, 1), ok, null), btn("x5", 26, act("brew", r.id, 5), ok, null));
		}
	}

	void sect(View v, Cultivator c) {
		String NS = com.myriadthunder.core.Lang.NS;
		if (v.sectName != null) {
			head(v.sectName + ". Rank: " + v.rankName + ". Contribution " + num(c.merit) + (v.tokens > 0 ? ". Vault tokens " + v.tokens : ""));
			row(v.inSect ? "You are within the sect's grounds." : "Your sect lies " + (v.sectWhere == null ? "in the overworld" : v.sectWhere) + ".", btn("Leave", 50, act("leave", "", 0), true, "Your methods stay with you. The sect will not forget."));
			if (v.nextRank != null) line(v.promoteWhy == null ? "You may ask an elder for the rank of " + v.nextRank + (v.promoteDuel ? ". It is fought for in the arena." : ".") : "Next rank: " + v.nextRank + ". " + v.promoteWhy, v.promoteWhy == null ? GOOD : DIM);
			else if (v.promoteWhy != null) line(v.promoteWhy, DIM);
			if (v.missionText != null) row("Mission. " + v.missionText + (v.missionDone ? " Hand it in at the mission pavilion." : ""), v.missionDone ? GOOD : TEXT, btn("Give up", 56, act("mission_drop", "", 0), true, null));
			else line("You hold no mission. The mission pavilion in the outer courtyard posts them.", DIM);
			String sl = com.myriadthunder.core.Sects.line(c);
			if (sl != null) line(V6Client.of(sl), GOLD);
			if (c.mealLeft > 0) line(V6Client.t(NS + "hall.line", Math.round((c.mealMult - 1) * 100), (int) Math.ceil(c.mealLeft / 60)), GOOD);
			if (c.lessonLeft > 0) line(V6Client.t(NS + "lesson.line", c.lessonBy == null ? "" : c.lessonBy, c.lessonMult, (int) Math.ceil(c.lessonLeft)), GOOD);
			if (c.epiphanyLeft > 0) line(V6Client.t(NS + "epiphany.line", (int) Math.ceil(c.epiphanyLeft)), GOOD);
			if (c.lectureLeft > 0) line(V6Client.t(NS + "lecture.line", com.myriadthunder.core.Data.LECTURE_MULT, (int) Math.ceil(c.lectureLeft)), GOOD);
			fold("sect.more", ui("sect.more"), false, () -> {
				if (com.myriadthunder.core.Sects.of(c.sect) != null) {
					String mk = com.myriadthunder.core.Sects.mechKey(c.sect);
					String extra = c.stormCharges > 0 ? " " + V6Client.t(NS + "sig.mech.held", c.stormCharges) : c.bloodDebt > 0 ? " " + V6Client.t(NS + "sig.mech.debt", pct(c.bloodDebt)) : "";
					line(V6Client.t(NS + "sig.mech.line", V6Client.t(mk), V6Client.t(mk + ".text")) + extra, TEXT);
				}
				if (v.divination != null) row(V6Client.of(v.divination), QI, btn(V6Client.t(NS + "sig.divine.skip"), 64, act("divine_skip", "", 0), true, null));
				if (v.relations != null && !v.relations.isEmpty()) { line(V6Client.t(NS + "rel.head"), TEXT); for (String l : v.relations) line(V6Client.of(l), DIM); }
				if (v.resources != null && !v.resources.isEmpty()) { line(V6Client.t(NS + "res.head"), TEXT); for (String l : v.resources) line(V6Client.of(l), DIM); }
				String ml = com.myriadthunder.core.Halls.line(c);
				if (ml != null) row(V6Client.of(ml), GOLD, btn(V6Client.t(NS + "master.leave.btn"), 44, act("master_leave", "", 0), true, V6Client.t(NS + "master.leave")));
				else line(V6Client.t(NS + "master.hint"), DIM);
				if (c.lectureLeft <= 0) line(V6Client.t(NS + "hall.hint"), DIM);
				line("Promotion is never automatic: earn contribution, reach the realm, then ask an elder in person.", DIM);
			});
		} else {
			head("You belong to no sect");
			line("Sects stand in the world. Travel to one and speak to the examiner in its outer courtyard. Innkeepers and camps know where others lie.", DIM);
		}
		java.util.List<String> sleep = com.myriadthunder.core.Sects.dormant(c);
		if (!sleep.isEmpty()) line(V6Client.t(NS + "sig.dormant", String.join(", ", sleep.stream().map(t -> V6Client.t(com.myriadthunder.core.Sects.of(t).treasureKey())).toList())), DIM);
		fold("sect.known", "Sects you know of", c.sect == null, () -> {
			for (View.SectV s : v.sects) {
				if (!s.known) continue;
				if (!s.visible) { line("A hidden sect. " + (s.why == null ? "" : s.why), DIM); continue; }
				line(s.name + " " + s.han + " (" + s.kind + ")" + (s.joined ? ", your sect" : "") + ". " + s.perks + "." + (s.where == null ? "" : " It lies " + s.where + ".") + (s.joined ? "" : " To join: " + (s.entry != null ? V6Client.of(s.entry) : s.test)), s.joined ? GOLD : TEXT);
				if (s.mech != null) line("  " + V6Client.of(s.mech), DIM);
				if (s.sig != null) line("  " + V6Client.of(s.sig), DIM);
			}
		});
		if (!v.places.isEmpty()) fold("sect.towns", "Towns", false, () -> { for (String s : v.places) line(s); });
		fold("sect.canons", "Methods. Active: " + v.canonName, false, () -> {
			if (v.sectName != null && !v.inLibrary) line("New methods are read at the scripture shelves of your sect's library pavilion. Higher floors open with rank.", DIM);
			for (View.CanonV k : v.canons) {
				String label = k.active ? "Active" : k.owned ? "Use" : "Read";
				String why = k.why != null ? k.why : !k.owned && !v.inLibrary ? "Read it in the library pavilion." : null;
				row(k.name + " (" + k.grade + "). Qi +" + pct(k.qi) + (k.side.isEmpty() ? "" : ", " + k.side) + (k.owned ? "" : ". " + num(k.cost) + " contribution."), k.active ? GOLD : TEXT,
					btn(label, 50, act("canon", k.id, 0), !k.active && why == null, why));
			}
		});
	}

	/* ===================================================================== physique and pressure points (v6 wave 2) */

	static Runnable commit(String path) {
		return () -> { if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(com.myriadthunder.Net.PathCommit.TYPE))
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.myriadthunder.Net.PathCommit(path)); };
	}

	/** A GUI texture if the pack has it (Sonnet's S2 art), else null. */
	static Identifier icon(String path) { Identifier i = V6Client.tex(path); return V6Client.exists(i) ? i : null; }

	static String purityPips(int p) {
		StringBuilder sb = new StringBuilder();
		for (int i = 1; i <= Physiques.MAX_PURITY; i++) sb.append(i <= p ? '\u25C6' : '\u25C7');
		return sb.toString();
	}

	/** The body: name in its rarity's colour, purity pips, gift, drawback, the path it allows; or the Unknown body. */
	void physique(Cultivator c, boolean creating) {
		Physiques.Phys p = Physiques.get(c.phys);
		if (!creating) head(tr("physique.title"));
		if (com.myriadthunder.core.Entry.unread(c)) { line(V6Client.of(com.myriadthunder.core.Lang.dk(com.myriadthunder.core.Lang.NS + "entry.body.unread", "Not yet measured.")), DIM); return; }   // 2.4.54
		if (p == null) { line(tr("physique.unknown"), DIM); return; }
		if (c.physDormant) {
			rows.add(new Row(creating ? tr("physique.reveal", tr("physique.unknown")) + ". " + tr("physique.unknown.text") : tr("physique.unknown"), 0xFFB090E0, List.of(), false, icon("physique/unknown"), 0, null));
			if (!creating) line(tr("physique.unknown.text"), DIM);
			return;
		}
		int col = 0xFF000000 | p.rarity().color;
		String name = V6Client.t(p.key()) + " " + p.han() + " (" + tr("rarity." + p.rarity().id()) + ")" + (p.proposal() ? " \u2020" : "");
		if (creating) {
			// one line at creation, so the paths stay on the first screen
			String draw = !p.draw().map().isEmpty() || !"None".equals(p.drawText()) ? " " + tr("physique.drawback.line", V6Client.t(p.drawKey())) : "";
			rows.add(new Row(tr("physique.reveal", name) + ". " + V6Client.t(p.effectKey()) + "." + draw, col, List.of(), false, icon("physique/" + p.id()), 0, null));
			return;
		}
		rows.add(new Row(name + "  " + purityPips(Physiques.purity(c)), col, List.of(), false, icon("physique/" + p.id()), 0, null));
		line(tr("physique.effect.line", V6Client.t(p.effectKey())), GOOD);
		if (!p.draw().map().isEmpty() || !"None".equals(p.drawText())) line(tr("physique.drawback.line", V6Client.t(p.drawKey())), BAD);
		Data.Path only = Physiques.locked(p);
		if (only != null || "qi".equals(p.path())) line(tr("physique.path.line", tr("path.only." + p.path())), DIM);
		if (!creating) {
			line(tr("physique.purity.line", String.valueOf(Physiques.purity(c))) + ". " + tr("physique.purity.how"), DIM);
			if (c.physFree > 0) row(tr("physique.roll.tip"), GOLD, btn(tr("physique.roll"), 70, () -> {
				if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(com.myriadthunder.Net.PhysiqueRoll.TYPE))
					net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(com.myriadthunder.Net.PhysiqueRoll.INSTANCE);
			}, true, null));
		}
	}

	/** The region chosen on the figure. */
	static int region = -1;
	/** Where each region sits on the 64 x 128 figure (centre of its marker). */
	static final int[][] SPOT = {{25, 121}, {26, 96}, {32, 70}, {9, 66}, {13, 47}, {20, 29}, {32, 58}, {44, 46}, {32, 38}, {32, 23}, {32, 12}, {32, 3}};
	static final int FIG_W = 64, FIG_H = 128;

	void points(Cultivator c) {
		head(tr("points.title") + ". " + tr("points.unity.progress", String.valueOf(Points.vitalOpen(c))));
		if (!c.path().martial()) return;
		if (region < 0 || region >= Points.REGIONS.length) region = c.strikeRegion >= 0 ? c.strikeRegion : 0;
		rows.add(new Row("", 0, List.of(), false, null, FIG_H + 4, (g, x, y, w, mx, my) -> figure(g, c, x, y, w, mx, my)));
		Points.Region r = Points.REGIONS[region];
		int n = c.points == null ? 0 : c.points[region];
		boolean open = Points.open(c, region);
		String rn = V6Client.t(r.key());
		if (!open) line(tr("points.locked", rn, V6Client.t(Lang.NS + "martial." + r.opens())), DIM);
		else {
			String why = Points.whyNot(c, region);
			row(tr("points.region", rn + " " + r.han(), String.valueOf(n)), n >= Points.PER ? GOLD : TEXT,
				btn(tr("points.open"), 50, () -> {
					if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(com.myriadthunder.Net.PointOpen.TYPE))
						net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.myriadthunder.Net.PointOpen(region, n));
				}, why == null, why != null ? V6Client.of(why) : tr("points.open.tip", num(Points.cost(c, region)))),
				btn(c.strikeRegion == region ? tr("points.aimed") : tr("points.aim"), 50, act("v6_aim", "", region), n >= Points.PER && c.strikeRegion != region, tr("points.aim.tip")));
			if (n < Points.PER) line(tr("points.next", n < Points.MINOR ? tr("points.minor.word") : V6Client.t(r.key() + ".vital") + " (" + tr("points.vital.mark") + ")", num(Points.cost(c, region))), DIM);
		}
		line(tr("points.minor.line", V6Client.t(r.key() + ".minor")), TEXT);
		line(tr("points.seal.preview", V6Client.t(r.key() + ".seal")), n >= Points.PER ? GOOD : DIM);
		line(tr("points.strike.preview", V6Client.t(r.key() + ".strike")), n >= Points.PER ? GOOD : DIM);
		line(tr("points.unity"), Points.vitalOpen(c) >= Points.VITAL * Points.REGIONS.length ? 0xFFD8B4FF : DIM);
		line(tr("points.intro"), DIM);
		head(tr("sea.title"));
	}

	/** The figure: Sonnet's body diagram and region masks when the pack has them, else a plain drawn outline. */
	void figure(GuiGraphicsExtractor g, Cultivator c, int x0, int y, int w, int mx, int my) {
		int x = x0 + 4;
		g.fill(x - 2, y - 2, x + FIG_W + 2, y + FIG_H + 2, 0xFF2A2418);
		Identifier body = icon("points/body");
		if (body != null) g.blit(RenderPipelines.GUI_TEXTURED, body, x, y, 0, 0, FIG_W, FIG_H, 128, 256, 128, 256);
		else {
			int L = 0xFF7A6A48;
			g.fill(x + 26, y + 1, x + 38, y + 18, L);            // head
			g.fill(x + 30, y + 18, x + 34, y + 24, L);           // neck
			g.fill(x + 19, y + 24, x + 45, y + 68, L);           // torso
			g.fill(x + 8, y + 26, x + 18, y + 60, L);            // arms
			g.fill(x + 46, y + 26, x + 56, y + 60, L);
			g.fill(x + 5, y + 60, x + 15, y + 70, L);            // hands
			g.fill(x + 49, y + 60, x + 59, y + 70, L);
			g.fill(x + 21, y + 68, x + 31, y + 116, L);          // legs
			g.fill(x + 33, y + 68, x + 43, y + 116, L);
			g.fill(x + 19, y + 116, x + 31, y + 124, L);         // feet
			g.fill(x + 33, y + 116, x + 45, y + 124, L);
		}
		for (int i = 0; i < Points.REGIONS.length; i++) {
			int n = c.points == null ? 0 : c.points[i];
			boolean open = Points.open(c, i);
			int col = !open ? 0xFF3A3A40 : n >= Points.PER ? 0xFFF2C76B : n > 0 ? 0xFFB08A38 : 0xFF6A6A78;
			Identifier mask = icon(String.format("points/pp_region_%02d", i + 1));
			if (mask != null && n > 0) g.blit(RenderPipelines.GUI_TEXTURED, mask, x, y, 0, 0, FIG_W, FIG_H, 128, 256, 128, 256, (n >= Points.PER ? 0xC0000000 : 0x70000000) | (col & 0xFFFFFF));
			int sx = x + SPOT[i][0], sy = y + SPOT[i][1];
			g.fill(sx - 3, sy - 3, sx + 3, sy + 3, col);
			if (i == region) g.outline(sx - 5, sy - 5, 10, 10, 0xFFFFFFFF);
			int vital = Math.max(0, Math.min(Points.VITAL, n - Points.MINOR));
			for (int k = 0; k < vital; k++) g.fill(sx + 4 + k * 3, sy - 1, sx + 6 + k * 3, sy + 1, 0xFFE03030);
			final int ii = i;
			hots.add(new Hot(sx - 6, sy - 6, 12, 12, () -> { region = ii; rebuildWidgets(); }));
		}
		// a legend beside the figure: every region, its count and its state
		int lx = x + FIG_W + 12, ly = y;
		for (int i = 0; i < Points.REGIONS.length; i++) {
			Points.Region r = Points.REGIONS[i];
			int n = c.points == null ? 0 : c.points[i];
			boolean open = Points.open(c, i);
			String s = (c.strikeRegion == i ? "\u25B8 " : "  ") + V6Client.t(r.key()) + " " + r.han() + "  " + (open ? n + "/9" : "-");
			int col = i == region ? 0xFFFFFFFF : !open ? 0xFF606068 : n >= Points.PER ? GOLD : TEXT;
			g.text(font, s, lx, ly, col);
			final int ii = i;
			hots.add(new Hot(lx, ly - 1, Math.max(80, font.width(s)), 10, () -> { region = ii; rebuildWidgets(); }));
			ly += 10;
		}
	}

	/* ===================================================================== methods and abilities (v6) */

	/** The ability picked in the list, waiting for a slot. */
	static String picked;

	static String tr(String key, Object... args) { return V6Client.t(com.myriadthunder.core.Lang.NS + key, args); }

	static String pips(int layer) {
		StringBuilder sb = new StringBuilder();
		for (int i = 1; i <= com.myriadthunder.core.Methods.LAYERS; i++) sb.append(i <= layer ? '\u25C6' : '\u25C7');
		return sb.toString();
	}

	static int gradeColour(int g) { return 0xFF000000 | com.myriadthunder.core.Methods.GRADES[Math.max(0, Math.min(com.myriadthunder.core.Methods.GRADES.length - 1, g))].color(); }

	static String gradeName(int g) { return tr("grade." + com.myriadthunder.core.Methods.GRADES[g].name().toLowerCase()); }

	void methods(View v, Cultivator c) {
		com.myriadthunder.core.Cultivator.Meth mt = c.methods;
		if (mt == null || c.abil == null) { line("...", DIM); return; }
		java.util.List<Data.Element> root = c.rootEls();
		// the main method
		head(tr("methods.main"));
		com.myriadthunder.core.Methods.Method main = com.myriadthunder.core.Methods.get(mt.main);
		if (main == null) line(tr("methods.main.none"), DIM);
		else methodRows(v, c, main, true);
		if (mt.revLeft > 0) line(tr("methods.reversed", time(mt.revLeft)), BAD);
		// supporting arts
		head(tr("methods.aux"));
		for (int i = 0; i < v.auxSlots; i++) {
			String id = i < mt.aux.size() ? mt.aux.get(i) : null;
			com.myriadthunder.core.Methods.Method m = com.myriadthunder.core.Methods.get(id);
			final int slot = i;
			if (m == null) line(tr("methods.aux.slot", i + 1) + ": " + tr("methods.aux.empty"), DIM);
			else {
				int L = com.myriadthunder.core.Methods.layer(c, id);
				row(tr("methods.aux.slot", i + 1) + ": " + V6Client.t(m.key()) + "  " + pips(L), gradeColour(com.myriadthunder.core.Methods.grade(c, m)),
					btn(tr("methods.clear"), 44, act("v6_aux", "", slot), true, null));
			}
		}
		// ability slots
		head(tr("abilities.slots", v.abilSlots));
		if (picked != null && com.myriadthunder.core.Abilities.get(picked) != null)
			row(tr("abilities.picked", V6Client.t(com.myriadthunder.core.Abilities.get(picked).key())), GOLD, btn(tr("abilities.unpick"), 50, () -> { picked = null; rebuildWidgets(); }, true, null));
		for (int i = 0; i < com.myriadthunder.core.Abilities.MAX_SLOTS; i++) {
			final int slot = i;
			String key = V6Client.KEYS[i] == null ? String.valueOf(i + 1) : V6Client.KEYS[i].getTranslatedKeyMessage().getString();
			if (i >= v.abilSlots) { line(tr("abilities.slot.locked", key, tr(i == 4 ? "realm.core" : "realm.soul")), DIM); continue; }
			String id = i < c.abil.slots.size() ? c.abil.slots.get(i) : null;
			com.myriadthunder.core.Abilities.Ability a = com.myriadthunder.core.Abilities.get(id);
			List<Btn> bs = new ArrayList<>();
			if (picked != null) bs.add(btn(tr("abilities.put"), 40, () -> { ClientState.send("v6_slot", picked, slot); picked = null; }, true, null));
			if (a != null) bs.add(btn(tr("abilities.unslot"), 50, act("v6_slot", "", slot), true, null));
			String text = a == null ? tr("abilities.slot.empty", key) : "[" + key + "] " + abilityLine(c, a, root);
			rows.add(new Row(text, a == null ? DIM : V6Client.color(a, root), bs, false));
		}
		line(tr("abilities.keys"), DIM);
		// abilities known
		fold("meth.abil", tr("abilities.known"), true, () -> {
		for (String id : c.abil.known) {
			com.myriadthunder.core.Abilities.Ability a = com.myriadthunder.core.Abilities.get(id);
			if (a == null) continue;
			int lvl = c.abil.mastery.getOrDefault(id, 1);
			int used = c.abil.uses.getOrDefault(id, 0), need = com.myriadthunder.core.Abilities.usesFor(lvl);
			String bar = lvl >= com.myriadthunder.core.Abilities.MAX_MASTERY ? "" : "  " + masteryBar(used, need) + " " + used + "/" + need;
			String tip = V6Client.t(a.textKey()) + "\n" + tr("abilities.cd", String.format("%.1f", com.myriadthunder.core.Abilities.cooldown(a, lvl))) + ". " + tr("abilities.cost", Math.round(a.kind().cost() * 100));
			boolean slotted = c.abil.slots.contains(id);
			row(abilityLine(c, a, root) + bar, slotted ? V6Client.color(a, root) : TEXT,
				btn(tr("abilities.pick"), 40, () -> { picked = id; rebuildWidgets(); }, !id.equals(picked), tip));
		}
		});
		// methods known
		fold("meth.known", tr("methods.known"), true, () -> {
		for (String id : mt.known.keySet()) {
			com.myriadthunder.core.Methods.Method m = com.myriadthunder.core.Methods.get(id);
			if (m == null || id.equals(mt.main)) continue;
			methodRows(v, c, m, false);
		}
		});
		if (mt.frags != null && !mt.frags.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			for (var e : mt.frags.entrySet()) {
				com.myriadthunder.core.Methods.Method m = com.myriadthunder.core.Methods.get(e.getKey());
				if (m == null) continue;
				if (sb.length() > 0) sb.append("; ");
				sb.append(tr("methods.fragment", V6Client.t(m.key()), e.getValue()));
			}
			line(tr("methods.fragments", sb), DIM);
		}
		// element rules and combos
		fold("meth.rules", tr("abilities.elrule"), false, () -> {
			for (Data.Element e : root) line(tr("rule." + e.rule) + ": " + tr("rule." + e.rule + ".text"), 0xFF000000 | e.color);
			line(tr("abilities.combos"), DIM);
		});
	}

	static String masteryBar(int used, int need) {
		int n = 10, f = (int) Math.round(n * Math.min(1.0, used / (double) Math.max(1, need)));
		return "\u2590" + "\u2588".repeat(f) + "\u2591".repeat(n - f) + "\u258C";
	}

	static String abilityLine(Cultivator c, com.myriadthunder.core.Abilities.Ability a, java.util.List<Data.Element> root) {
		int lvl = c.abil.mastery.getOrDefault(a.id(), 1);
		String el = com.myriadthunder.core.Abilities.elementOf(a, root);
		return tr("abilities.line", V6Client.t(a.key()), tr("kind." + a.kind().id()), tr("element." + el), tr("abilities.mastery", lvl))
			+ " " + tr("abilities.cd", String.format("%.1f", com.myriadthunder.core.Abilities.cooldown(a, lvl)));
	}

	void methodRows(View v, Cultivator c, com.myriadthunder.core.Methods.Method m, boolean isMain) {
		int g = com.myriadthunder.core.Methods.grade(c, m);
		int L = com.myriadthunder.core.Methods.layer(c, m.id());
		String why = com.myriadthunder.core.Methods.whyNot(c, m);
		String title = V6Client.t(m.key()) + " " + m.han() + " (" + tr("methods.grade", gradeName(g)) + ")  " + pips(L);
		List<Btn> bs = new ArrayList<>();
		if (!isMain) {
			String req = why == null ? V6Client.t(com.myriadthunder.core.Lang.NS + "methods.set_main.tip") : V6Client.of(why);
			bs.add(btn(tr("methods.set_main"), 40, act("v6_main", m.id(), 0), why == null, req));
			int free = 0;
			while (free < v.auxSlots && free < c.methods.aux.size() && c.methods.aux.get(free) != null) free++;
			if (free >= v.auxSlots) free = v.auxSlots - 1;
			boolean inAux = c.methods.aux.contains(m.id());
			bs.add(btn(tr("methods.set_aux"), 50, act("v6_aux", m.id(), free), why == null && !inAux, why == null ? V6Client.t(com.myriadthunder.core.Lang.NS + "methods.set_aux.tip") : V6Client.of(why)));
		}
		com.myriadthunder.core.Cultivator.Known k = c.methods.known.get(m.id());
		if (v.tau >= 5 && k != null && !k.up && m.grade() < com.myriadthunder.core.Methods.GRADES.length - 1)
			bs.add(btn(tr("methods.comprehend"), 70, act("v6_comprehend", m.id(), 0), c.insight >= com.myriadthunder.core.Methods.comprehendCost(m),
				tr("methods.comprehend.tip", num(com.myriadthunder.core.Methods.comprehendCost(m)))));
		rows.add(new Row(title, why == null ? gradeColour(g) : DIM, bs, false));
		if (why != null) { line("  " + tr("methods.req", V6Client.of(why)), BAD); return; }
		boolean active = isMain || c.methods.aux.contains(m.id());
		if (L < com.myriadthunder.core.Methods.LAYERS && k != null && active) {
			double rate = com.myriadthunder.core.Methods.layerRate(c, m, v.tau, isMain);
			double left = Math.max(0, com.myriadthunder.core.Methods.layerNeed(c, m) - k.xp) / Math.max(1e-6, rate);
			String slow = "";
			if (rate < (isMain ? 1 : com.myriadthunder.core.Methods.AUX_RATE) - 1e-9) {
				boolean gradeSlow = com.myriadthunder.core.Methods.GRADES[g].tau() > Math.floor(v.tau);
				slow = " " + tr("methods.layer.slow", tr(gradeSlow ? "methods.slow.grade" : "methods.slow.pole"));
			}
			line("  " + tr("methods.layer", L) + ", " + tr("methods.layer.next", time(left)) + slow, DIM);
		} else line("  " + tr("methods.layer", L), DIM);
		if (isMain && m.qi() > 0) line("  " + tr("methods.qi", pct(m.qi() * (0.55 + 0.05 * L) * (k != null && k.up ? com.myriadthunder.core.Methods.UP_MULT : 1))), DIM);
		String side = m.side().describe(L / (double) com.myriadthunder.core.Methods.LAYERS);
		if (!side.isEmpty()) line("  " + side, DIM);
		if (m.drift() != 0) line("  " + (m.centre() ? tr("methods.drift.centre", num(m.drift())) : tr("methods.drift", (m.drift() > 0 ? "+" : "") + num(m.drift()))), DIM);
		StringBuilder gr = new StringBuilder();
		for (String a : m.grants()) {
			com.myriadthunder.core.Abilities.Ability ab = com.myriadthunder.core.Abilities.get(a);
			if (ab == null) continue;
			if (gr.length() > 0) gr.append(", ");
			gr.append(V6Client.t(ab.key()));
		}
		if (gr.length() > 0) line("  " + tr("methods.grants", gr), DIM);
		if (m.capText() != null) line("  " + tr("methods.capstone", V6Client.t(m.capKey())), L >= com.myriadthunder.core.Methods.LAYERS ? GOOD : DIM);
	}

	void chronicle(View v, Cultivator c) {
		head("Life " + c.lives + ". " + c.kills + " foes defeated, " + c.brewed + " pills brewed.");
		line("Played " + time(c.playSec) + ", plus " + time(c.offlineSec) + " counted while away.");
		line("Regions open: " + c.regions + " of 10. Masters defeated: " + java.util.Arrays.stream(c.masterWins).sum() + ".");
		for (int t = 1; t <= Math.min(10, c.regions); t++) {
			Data.Region R = Data.REGIONS[t];
			line("  " + Data.GRADE_NAMES[t] + ". " + R.name() + ": " + R.master().name() + (c.masterWins[t] > 0 ? " (defeated " + c.masterWins[t] + ")" : ""), c.masterWins[t] > 0 ? GOOD : DIM);
		}
		fold("chron.log", "Chronicle", true, () -> { for (int i = c.chronicle.size() - 1; i >= 0; i--) line(c.chronicle.get(i), DIM); });
		if (c.ascended) row("You have ascended. A new life keeps an imprint of this one.", GOLD, btn("New life", 70, act("rebirth", "", 0), true, null));
	}
}
