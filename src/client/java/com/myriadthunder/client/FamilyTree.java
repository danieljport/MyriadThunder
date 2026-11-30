package com.myriadthunder.client;

import com.myriadthunder.client.CultivationScreen.Btn;
import com.myriadthunder.client.CultivationScreen.Hot;
import com.myriadthunder.client.CultivationScreen.Row;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.FamilyMet;
import com.myriadthunder.core.FamilyText;
import com.myriadthunder.core.FamilyTrees;
import com.myriadthunder.core.TitleText;
import com.myriadthunder.world.TreePeople;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.myriadthunder.client.CultivationScreen.*;

/**
 * 2.5.1.7: the family tree drawn on a Codex family page (CodexPage.detail, at MET and above), one family (the house, then
 * each of its branches in a fold) per (family, met bits), paged by generation with a row of buttons (the screen has no
 * horizontal scroll). D-T6: a met person shows name, age, realm and title, and a click shows their paragraph and looks
 * beneath the tree; their parents, partners and children within the family show as "?" until met; the line of past heads
 * shows once the family's head is met. Unmet people are never named (UiSettings.showAll shows unmet pages, not people).
 *
 * Cost: the layout (names cut to fit, widths, the order) is made once per (family, met bits, generation, width) and cached;
 * a frame only fills, outlines and writes the nodes inside the visible band, pushes their click spots and draws its own
 * hover box last. drawNanos and draws time the frames for the tour. Lang keys are shown only when Language.has them.
 *
 * OWNER: WP-K (release design w517/design.md, section 3.5 item 5, D-T6, Addendum B item 4).
 */
public final class FamilyTree {
	private FamilyTree() {}

	/** Time spent drawing, and how many draws, for FamilyCodexTour. */
	public static long drawNanos, draws;

	/** The person picked on the page (a pid), or null. Kept here: the screen is rebuilt every two seconds. */
	static String picked;
	/** The generation shown, by family id. */
	static final Map<String, Integer> GEN = new HashMap<>();
	/** Where each node was drawn last frame (gui pixels: x, y, w, h), for the tour's click. */
	static final Map<String, int[]> DRAWN = new HashMap<>();
	/** The paragraph shown under the tree at the last build, for the tour (null when none). */
	public static String shownText;

	static final int NODE_H = 32, GAP = 4, PITCH = NODE_H + GAP, MIN_W = 84;
	static final int FILL = 0xFF1E1E2A, FILL_UNKNOWN = 0xFF15151C, EDGE = 0xFF4A4636, EDGE_MET = 0xFF8A7A4A, EDGE_PICK = GOLD, LINK = 0xFF8A7A4A;
	static final int[] STRIPES = {0xFF6A5A30, 0xFF3A5A6A, 0xFF5A3A5A, 0xFF3A6A4A};

	static String t(String key, Object... args) { return V6Client.t(Codex.P + key, args); }
	static boolean has(String key) { return Language.getInstance().has(key); }

	/** One node: a person shown on the page, its place, and its words cut to fit. */
	record Node(String pid, int x, int y, int w, boolean known, boolean met, int stripe, String l1, String l2, String l3, List<String> tip) {}

	/** One family's page of one generation. */
	static final class Layout {
		String family;
		List<Integer> gens = new ArrayList<>();
		int gen, height;
		final List<Node> nodes = new ArrayList<>();
		/** Partner links: x1, y, x2 relative to the row. */
		final List<int[]> links = new ArrayList<>();
	}

	/** The last layouts, by key (a handful: one per family on the page). */
	static final Map<String, Layout> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<String, Layout> e) { return size() > 24; }
	};

	/** Who of a family is on its tree: the met (named), the past heads once the head is met (named), and the unmet kin of the met ("?"). */
	static final class Census {
		final Set<String> met = new LinkedHashSet<>(), past = new LinkedHashSet<>(), unknown = new LinkedHashSet<>();
		boolean shown(String pid) { return met.contains(pid) || past.contains(pid) || unknown.contains(pid); }
		boolean named(String pid) { return met.contains(pid) || past.contains(pid); }
	}

	static Census census(Cultivator c, String fid) {
		Census k = new Census();
		FamilyTrees.Family f = FamilyTrees.family(fid);
		if (f == null) return k;
		Set<String> mine = new HashSet<>();
		for (FamilyTrees.Person p : FamilyTrees.members(fid)) { mine.add(p.i()); if (FamilyMet.met(c, p.i())) k.met.add(p.i()); }
		if (f.head() != null && k.met.contains(f.head())) for (String pid : f.line()) if (mine.contains(pid) && !k.met.contains(pid)) k.past.add(pid);
		for (String pid : k.met) {
			FamilyTrees.Person p = FamilyTrees.person(pid);
			List<String> kin = new ArrayList<>();
			if (p.fa() != null) kin.add(p.fa());
			if (p.mo() != null) kin.add(p.mo());
			kin.addAll(p.p());
			kin.addAll(p.c());
			for (String q : kin) if (mine.contains(q) && !k.named(q)) k.unknown.add(q);
		}
		return k;
	}

	/** For the tour: {met, past heads, unknown} on a family's tree (every generation), as the page would show them. */
	public static int[] census(String fid) {
		Cultivator c = ClientState.view == null ? null : ClientState.view.c;
		Census k = census(c, fid);
		return new int[]{k.met.size(), k.past.size(), k.unknown.size()};
	}

	/* ------------------------------------------------------------------ the page */

	/** The tree rows of a house's page: the house, then each branch with somebody met in a fold, and the picked person. */
	static void rows(CultivationScreen s, Cultivator c, String house) {
		shownText = null;
		s.head(t("tree.head"));
		List<FamilyTrees.Person> seat = FamilyTrees.household(house);
		int metHere = 0;
		for (FamilyTrees.Person p : seat) if (FamilyMet.met(c, p.i())) metHere++;
		if (!seat.isEmpty()) s.line(t("tree.count", metHere, seat.size()), DIM);
		s.line(t("tree.hint"), DIM);
		family(s, c, house);
		for (FamilyTrees.Family b : FamilyTrees.families()) {
			if (!"branch".equals(b.kind()) || !house.equals(b.house())) continue;
			Census k = census(c, b.id());
			if (k.met.isEmpty()) continue;
			s.fold("tree." + b.id(), t("tree.branch", V6Client.t(FamilyText.branchKey(b.id()))), picked != null && FamilyTrees.person(picked) != null && b.id().equals(FamilyTrees.person(picked).h()), () -> {
				String tk = TreePeople.treeTextKey(b.id());
				if (has(tk)) s.line(V6Client.t(tk), DIM);
				family(s, c, b.id());
			});
		}
	}

	/** One family: its generation buttons, its grid, and the picked person when they are of it. */
	static void family(CultivationScreen s, Cultivator c, String fid) {
		Census k = census(c, fid);
		if (k.met.isEmpty() && k.past.isEmpty()) { s.line(t("tree.none"), DIM); return; }
		Layout L = layout(c, fid, k, s.contentW);
		if (L.gens.size() > 1) {
			List<Btn> bs = new ArrayList<>();
			if (L.gens.size() <= 9) for (int g : L.gens) bs.add(btn(String.valueOf(g), 20, () -> gen(fid, g), g != L.gen, null));
			else {
				int at = L.gens.indexOf(L.gen);
				bs.add(btn("<", 20, () -> gen(fid, L.gens.get(Math.max(0, at - 1))), at > 0, null));
				bs.add(btn(">", 20, () -> gen(fid, L.gens.get(Math.min(L.gens.size() - 1, at + 1))), at < L.gens.size() - 1, null));
			}
			s.rows.add(new Row(t("tree.gen") + " " + L.gen, TEXT, bs, false));
		}
		s.rows.add(new Row("", 0, List.of(), false, null, L.height, (g, x, y, w, mx, my) -> draw(s, g, L, x, y, w, mx, my)));
		if (picked != null && k.named(picked)) person(s, c, picked, k);
	}

	static void gen(String fid, int g) {
		GEN.put(fid, g);
		if (Minecraft.getInstance().gui.screen() instanceof CultivationScreen cs) cs.rebuildWidgets();
	}

	/** Picks a person (or puts them down when picked again) and builds the page again. */
	static void pick(String pid) {
		picked = pid.equals(picked) ? null : pid;
		if (Minecraft.getInstance().gui.screen() instanceof CultivationScreen cs) cs.rebuildWidgets();
	}

	/** The page has closed or moved to another entry. */
	static void close() { picked = null; DRAWN.clear(); }

	/** The picked person's block: name and title, age and realm, kin (named when met), paragraph, looks. */
	static void person(CultivationScreen s, Cultivator c, String pid, Census k) {
		FamilyTrees.Person p = FamilyTrees.person(pid);
		String title = p.t() == null ? null : TitleText.en(p.t());
		if (title != null && has(TitleText.P + p.t())) title = V6Client.t(TitleText.P + p.t());
		s.rows.add(new Row(p.n() + (title != null ? ", " + title : ""), HEAD, List.of(btn(t("tree.close"), 44, () -> pick(pid), true, null)), true));
		s.line(facts(p, k), DIM);
		String fa = p.fa() == null ? null : who(c, p.fa(), k), mo = p.mo() == null ? null : who(c, p.mo(), k);
		if (fa != null) s.line(t("tree.father", fa), DIM);
		if (mo != null) s.line(t("tree.mother", mo), DIM);
		if (!p.p().isEmpty()) s.line(t("tree.partners", list(c, p.p(), k)), DIM);
		if (!p.c().isEmpty()) s.line(t("tree.children", list(c, p.c(), k)), DIM);
		String dk = TreePeople.descKey(pid);
		if (has(dk)) { shownText = V6Client.t(dk); s.line(shownText); }
		String lk = TreePeople.looksKey(pid);
		if (has(lk)) { s.line(t("tree.looks"), HEAD); s.line(V6Client.t(lk)); }
	}

	/** A kin's name when you know them (met, or a past head on the tree), else "?". */
	static String who(Cultivator c, String pid, Census k) {
		FamilyTrees.Person q = FamilyTrees.person(pid);
		return q != null && (FamilyMet.met(c, pid) || k.past.contains(pid)) ? q.n() : t("tree.unknown");
	}

	static String list(Cultivator c, List<String> pids, Census k) {
		StringBuilder sb = new StringBuilder();
		for (String q : pids) { if (sb.length() > 0) sb.append(", "); sb.append(who(c, q, k)); }
		return sb.toString();
	}

	/** "155, Heavenly Being" for the living; "Died, Heavenly Being" for the dead; "Past head" before either for a past head. */
	static String facts(FamilyTrees.Person p, Census k) {
		String realm = Data.REALMS[Math.max(0, Math.min(Data.REALMS.length - 1, p.r()))].name();
		double yrs = ClientState.view == null ? 0 : ClientState.view.treeYears;   // 2.5.1.8: the trees age alongside the player
		String f = p.a() && p.g() != null ? t("tree.alive", com.myriadthunder.core.TreeAges.shown(p.g(), p.r(), yrs), realm) : t("tree.dead", realm);
		return k.past.contains(p.i()) || "past_head".equals(p.o()) ? t("tree.past") + ". " + f : f;
	}

	/* ------------------------------------------------------------------ the layout (once per family, bits, generation, width) */

	static Layout layout(Cultivator c, String fid, Census k, int width) {
		// every house's bits: a person keeps their pid's prefix when they marry into another family
		StringBuilder key = new StringBuilder(fid).append('|').append(width).append('|').append(GEN.getOrDefault(fid, -1)).append('|').append(picked);
		if (c != null && c.met != null) for (Map.Entry<String, String> e : c.met.entrySet()) key.append('|').append(e.getKey()).append('=').append(e.getValue());
		String kk = key.toString();
		Layout L = CACHE.get(kk);
		if (L == null) { L = build(c, fid, k, width); CACHE.put(kk, L); }
		return L;
	}

	static Layout build(Cultivator c, String fid, Census k, int width) {
		Layout L = new Layout();
		L.family = fid;
		FamilyTrees.Family f = FamilyTrees.family(fid);
		List<FamilyTrees.Person> members = FamilyTrees.members(fid);
		Map<String, Integer> at = new HashMap<>();
		for (int i = 0; i < members.size(); i++) at.put(members.get(i).i(), i);
		Map<Integer, List<FamilyTrees.Person>> byGen = new java.util.TreeMap<>();
		for (FamilyTrees.Person p : members) if (k.shown(p.i())) byGen.computeIfAbsent(FamilyTrees.generation(p.i()), g -> new ArrayList<>()).add(p);
		L.gens.addAll(byGen.keySet());
		Integer want = GEN.get(fid);
		if (want == null || !byGen.containsKey(want)) {
			want = null;
			if (picked != null && k.shown(picked) && byGen.containsKey(FamilyTrees.generation(picked))) want = FamilyTrees.generation(picked);
			if (want == null && f.head() != null && k.met.contains(f.head())) want = FamilyTrees.generation(f.head());
			if (want == null) for (String pid : k.met) { want = FamilyTrees.generation(pid); break; }
			if (want == null) want = L.gens.get(0);
		}
		L.gen = want;
		// order: by parents' place in the family (siblings together), then by pid; a partner right after their spouse
		List<FamilyTrees.Person> row = new ArrayList<>(byGen.get(L.gen));
		row.sort(java.util.Comparator.comparingInt((FamilyTrees.Person p) -> parentAt(p, at)).thenComparingInt(p -> at.getOrDefault(p.i(), 0)));
		List<FamilyTrees.Person> order = new ArrayList<>();
		Set<String> placed = new HashSet<>();
		for (FamilyTrees.Person p : row) {
			if (!placed.add(p.i())) continue;
			order.add(p);
			for (String q : p.p()) for (FamilyTrees.Person r : row) if (r.i().equals(q) && placed.add(q)) order.add(r);
		}
		Font font = Minecraft.getInstance().font;
		int cols = Math.max(1, (width + GAP) / (MIN_W + GAP));
		int nw = (width - (cols - 1) * GAP) / cols;
		String lastParents = null;
		int stripe = 0;
		for (int i = 0; i < order.size(); i++) {
			FamilyTrees.Person p = order.get(i);
			int x = (i % cols) * (nw + GAP), y = (i / cols) * PITCH;
			String parents = p.fa() + "/" + p.mo();
			boolean married = i > 0 && order.get(i - 1).p().contains(p.i());
			if (!married) { if (lastParents != null && !lastParents.equals(parents)) stripe++; lastParents = parents; }
			boolean known = k.named(p.i()), met = k.met.contains(p.i());
			String l1, l2, l3;
			List<String> tip = new ArrayList<>();
			if (known) {
				String title = p.t() == null ? null : TitleText.en(p.t());
				if (title != null && has(TitleText.P + p.t())) title = V6Client.t(TitleText.P + p.t());
				if (title == null && "head".equals(p.o())) title = t("tree.head.now");
				l1 = fit(font, p.n(), nw - 7);
				l2 = fit(font, facts(p, k), nw - 7);
				l3 = title == null ? "" : fit(font, title, nw - 7);
				tip.add(p.n());
				tip.add(facts(p, k));
				if (title != null) tip.add(title);
			} else {
				l1 = t("tree.unknown"); l2 = ""; l3 = "";
				tip.add(t("tree.unmet"));
			}
			L.nodes.add(new Node(p.i(), x, y, nw, known, met, stripe % STRIPES.length, l1, l2, l3, tip));
			if (married && i % cols != 0) L.links.add(new int[]{x - GAP, y + NODE_H / 2, x});
		}
		L.height = Math.max(PITCH, ((order.size() + cols - 1) / cols) * PITCH);
		return L;
	}

	/** Where a person's parents stand in the family (the earlier of the two); married-in people (no parents in it) sort last. */
	static int parentAt(FamilyTrees.Person p, Map<String, Integer> at) {
		int a = p.fa() == null ? Integer.MAX_VALUE : at.getOrDefault(p.fa(), Integer.MAX_VALUE);
		int b = p.mo() == null ? Integer.MAX_VALUE : at.getOrDefault(p.mo(), Integer.MAX_VALUE);
		return Math.min(a, b);
	}

	/** Cuts a line to a width with "..." (at layout only, never in a frame). */
	static String fit(Font font, String s, int w) {
		if (s == null || font.width(s) <= w) return s == null ? "" : s;
		String dots = "...";
		int n = s.length();
		while (n > 0 && font.width(s.substring(0, n) + dots) > w) n--;
		return s.substring(0, n).strip() + dots;
	}

	/* ------------------------------------------------------------------ a frame */

	static void draw(CultivationScreen s, GuiGraphicsExtractor g, Layout L, int x, int y, int w, int mx, int my) {
		long t0 = System.nanoTime();
		for (Node n : L.nodes) DRAWN.remove(n.pid());
		Font font = Minecraft.getInstance().font;
		int top = s.contentTop, bottom = s.contentBottom;
		Node hover = null;
		int hx = 0, hy = 0;
		for (int[] l : L.links) {
			int ly = y + l[1];
			if (ly >= top && ly < bottom) g.fill(x + l[0], ly, x + l[2], ly + 1, LINK);
		}
		for (Node n : L.nodes) {
			int nx = x + n.x(), ny = y + n.y();
			if (ny + NODE_H < top || ny > bottom) continue;
			boolean pick = n.pid().equals(picked);
			g.fill(nx, ny, nx + n.w(), ny + NODE_H, n.known() ? FILL : FILL_UNKNOWN);
			g.fill(nx, ny, nx + 2, ny + NODE_H, STRIPES[n.stripe()]);
			g.outline(nx, ny, n.w(), NODE_H, pick ? EDGE_PICK : n.met() ? EDGE_MET : EDGE);
			if (n.known()) {
				g.text(font, n.l1(), nx + 5, ny + 2, pick ? GOLD : TEXT);
				g.text(font, n.l2(), nx + 5, ny + 12, DIM);
				if (!n.l3().isEmpty()) g.text(font, n.l3(), nx + 5, ny + 22, HEAD);
				s.hots.add(new Hot(nx, ny, n.w(), NODE_H, () -> pick(n.pid())));
			} else g.text(font, n.l1(), nx + n.w() / 2 - 2, ny + 12, DIM);
			DRAWN.put(n.pid(), new int[]{nx, ny, n.w(), NODE_H});
			if (mx >= nx && mx < nx + n.w() && my >= ny && my < ny + NODE_H && my >= top && my < bottom) { hover = n; hx = nx; hy = ny; }
		}
		if (hover != null) {
			// the hover box, drawn last, kept inside the row's width
			int bw = 0;
			for (String l : hover.tip()) bw = Math.max(bw, font.width(l));
			bw += 8;
			int bh = hover.tip().size() * 10 + 6;
			int bx = Math.max(x, Math.min(x + w - bw, mx + 8)), by = my + 10 + bh > bottom ? my - bh - 4 : my + 10;
			g.fill(bx, by, bx + bw, by + bh, 0xF0101018);
			g.outline(bx, by, bw, bh, EDGE_MET);
			int ty = by + 4;
			for (String l : hover.tip()) { g.text(font, l, bx + 4, ty, TEXT); ty += 10; }
		}
		drawNanos += System.nanoTime() - t0;
		draws++;
	}

	/** For the tour: clicks a person's node where it was drawn last frame, as the mouse would. False when it was not drawn. */
	public static boolean click(String pid) {
		int[] r = DRAWN.get(pid);
		if (r == null || !(Minecraft.getInstance().gui.screen() instanceof CultivationScreen s)) return false;
		int cx = r[0] + r[2] / 2, cy = r[1] + r[3] / 2;
		for (Hot h : new ArrayList<>(s.hots)) if (cx >= h.x() && cx < h.x() + h.w() && cy >= h.y() && cy < h.y() + h.h()) { h.action().run(); return true; }
		return false;
	}

	/** For the tour: was this person's node drawn in the last frame? */
	public static boolean drawn(String pid) { return DRAWN.containsKey(pid); }

	/** For the tour: the person picked now. */
	public static String picked() { return picked; }
}
