package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 2.5.0.0, F2: the Codex, the player's own notebook. An entry is a subject of the game (a rule, a place, a kind of person);
 * its state on the player says how well they know it: heard of, seen, met, understood. The state is written on the
 * cultivator (so a lost journal loses nothing and it carries over to the next life), and only ever rises. The text of each state is a
 * lang key, so the entries are plain data: other systems add theirs with {@link #add} (the families do, in FamilyCodex).
 *
 * How an entry is discovered: either a rule, a predicate over the cultivator (and the view, when there is one) that
 * {@link #observe} evaluates every half second on the server, or an explicit {@link #note} call from the code that knows.
 *
 * Text keys: title {@code myriadthunder.codex.<id>.title} (or the entry's own title key), state n {@code <prefix>.s<n>}
 * where the prefix is {@code myriadthunder.codex.<id>} unless the entry says otherwise.
 *
 * The same map holds the screens' own memory under ids that start with "ui." (which tabs have been revealed, see
 * {@link Disclosure}); those are never listed as entries.
 */
public final class Codex {
	private Codex() {}

	public static final int HEARD = 1, SEEN = 2, MET = 3, UNDERSTOOD = 4;
	static final int UNREAD = 0x10, STATE_MASK = 0x0F;
	/** The longest note a player may keep on one entry, and how many entries may carry one. */
	public static final int NOTE_MAX = 200, NOTES_MAX = 64;
	public static final String P = Lang.NS + "codex.";
	public static final String JOURNAL = "_journal";   // the free page: one note that belongs to no entry

	/** True when the subject has been met; v is null where there is no view (the balance bot, tests). */
	public interface Rule { boolean test(Cultivator c, View v); }

	public record Cat(String id, String titleKey, int order) {}

	public static final class Entry {
		public final String id, cat, titleKey, textPrefix;
		public final int order;
		final List<Integer> ruleStates = new ArrayList<>();
		final List<Rule> rules = new ArrayList<>();

		public Entry(String id, String cat, int order, String titleKey, String textPrefix) {
			this.id = id; this.cat = cat; this.order = order; this.titleKey = titleKey; this.textPrefix = textPrefix;
		}

		public Entry(String id, String cat, int order) { this(id, cat, order, P + id + ".title", P + id); }

		/** The entry reaches this state when the rule holds (checked every half second on the server). */
		public Entry rule(int state, Rule r) { ruleStates.add(state); rules.add(r); return this; }

		public String text(int state) { return textPrefix + ".s" + state; }

		/** The states this entry has text for, in order: those some rule or a note may raise it to. */
		public int[] states() {
			boolean[] has = new boolean[MAX_STATE + 1];
			for (int s : ruleStates) has[s] = true;
			for (int s : extra) has[s] = true;
			int n = 0;
			for (boolean b : has) if (b) n++;
			int[] out = new int[n];
			int i = 0;
			for (int s = 1; s <= MAX_STATE; s++) if (has[s]) out[i++] = s;
			return out;
		}

		final List<Integer> extra = new ArrayList<>();

		/** Declares a state that is only ever reached by a {@link #note} call, so its text is expected. */
		public Entry viaNote(int state) { extra.add(state); return this; }
	}

	public static final int MAX_STATE = UNDERSTOOD;

	static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
	static final List<Cat> CATS = new ArrayList<>();
	static boolean inited;

	/** Registers the entries; called once from Data.init, and safe to call again. */
	public static synchronized void init() {
		if (inited) return;
		inited = true;
		CodexData.register();
		FamilyCodex.register();
	}

	public static synchronized Entry add(Entry e) {
		if (ENTRIES.containsKey(e.id)) throw new IllegalStateException("Codex entry " + e.id + " added twice");
		ENTRIES.put(e.id, e);
		return e;
	}

	public static synchronized Cat cat(String id, String titleKey, int order) {
		for (Cat c : CATS) if (c.id.equals(id)) return c;
		Cat c = new Cat(id, titleKey, order);
		CATS.add(c);
		CATS.sort(java.util.Comparator.comparingInt(Cat::order));
		return c;
	}

	public static Collection<Entry> entries() { Data.init(); return java.util.Collections.unmodifiableCollection(ENTRIES.values()); }

	public static List<Cat> cats() { Data.init(); return java.util.Collections.unmodifiableList(CATS); }

	public static Entry get(String id) { Data.init(); return ENTRIES.get(id); }

	/* ------------------------------------------------------------------ the player's state */

	/** 0 for an entry not yet met, else its state 1 to 4. */
	public static int state(Cultivator c, String id) {
		if (c == null || c.codex == null) return 0;
		Integer v = c.codex.get(id);
		return v == null ? 0 : v & STATE_MASK;
	}

	public static boolean unread(Cultivator c, String id) {
		if (c == null || c.codex == null) return false;
		Integer v = c.codex.get(id);
		return v != null && (v & UNREAD) != 0;
	}

	/** Raises an entry to at least this state (never lowers one) and marks it unread. Returns true when something changed. */
	public static boolean note(Cultivator c, String id, int state) {
		if (c == null || id == null || state < HEARD) return false;
		if (c.codex == null) c.codex = new LinkedHashMap<>();
		int s = Math.min(MAX_STATE, state);
		if (state(c, id) >= s) return false;
		c.codex.put(id, s | UNREAD);
		return true;
	}

	/** The player has opened the entry: the new mark goes. */
	public static void read(Cultivator c, String id) {
		if (c == null || c.codex == null) return;
		Integer v = c.codex.get(id);
		if (v != null && (v & UNREAD) != 0) c.codex.put(id, v & STATE_MASK);
	}

	/** Entries (not screens) that are new or have grown since the player looked. */
	public static int unreadCount(Cultivator c) {
		if (c == null || c.codex == null) return 0;
		int n = 0;
		for (Map.Entry<String, Integer> e : c.codex.entrySet()) if ((e.getValue() & UNREAD) != 0 && !e.getKey().startsWith("ui.")) n++;
		return n;
	}

	/** How many registered entries the player has met at all. */
	public static int found(Cultivator c) {
		int n = 0;
		for (Entry e : entries()) if (state(c, e.id) > 0) n++;
		return n;
	}

	/** Evaluates every rule once; returns how many entries rose. Only for a created cultivator. */
	public static int observe(Cultivator c, View v) {
		if (c == null || !c.created) return 0;
		Data.init();
		int raised = 0;
		for (Entry e : ENTRIES.values()) {
			int have = state(c, e.id);
			if (have >= MAX_STATE) continue;
			int best = have;
			for (int i = 0; i < e.rules.size(); i++) {
				int s = e.ruleStates.get(i);
				if (s <= best) continue;
				boolean ok;
				try { ok = e.rules.get(i).test(c, v); } catch (RuntimeException ex) { ok = false; }
				if (ok) best = s;
			}
			if (best > have && note(c, e.id, best)) raised++;
		}
		return raised;
	}

	/* ------------------------------------------------------------------ the player's own lines */

	/** The line the player keeps on an entry (or on {@link #JOURNAL}), or "". */
	public static String line(Cultivator c, String id) {
		if (c == null || c.notes == null) return "";
		String s = c.notes.get(id);
		return s == null ? "" : s;
	}

	/** Cleans a typed line: no control characters, one line, trimmed, at most NOTE_MAX characters. */
	public static String clean(String s) {
		if (s == null) return "";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length() && sb.length() < NOTE_MAX; i++) {
			char ch = s.charAt(i);
			if (ch == '\n' || ch == '\r' || ch == '\t') ch = ' ';
			if (Character.isISOControl(ch) || ch == Lang.MARK || ch == Lang.SEP || ch == Lang.OPEN || ch == Lang.CLOSE) continue;
			sb.append(ch);
		}
		if (sb.length() > 0 && Character.isHighSurrogate(sb.charAt(sb.length() - 1))) sb.setLength(sb.length() - 1);   // never end on half a pair
		return sb.toString().strip();
	}

	/** Keeps (or with an empty line, removes) the player's line on an entry. False if it was refused (too many notes, or no such entry). */
	public static boolean setLine(Cultivator c, String id, String text) {
		if (c == null || id == null || id.isEmpty() || id.length() > 64) return false;
		if (!id.equals(JOURNAL) && (get(id) == null || state(c, id) == 0)) return false;   // only on what you have met
		if (c.notes == null) c.notes = new LinkedHashMap<>();
		String t = clean(text);
		if (t.isEmpty()) { c.notes.remove(id); return true; }
		if (!c.notes.containsKey(id) && c.notes.size() >= NOTES_MAX) return false;
		c.notes.put(id, t);
		return true;
	}

	/* ------------------------------------------------------------------ the screens' own memory */

	public static boolean flag(Cultivator c, String key) { return state(c, "ui." + key) > 0; }

	/** Sets a screen flag (marked unread); true if it was not set. */
	public static boolean setFlag(Cultivator c, String key) { return note(c, "ui." + key, 1); }

	public static boolean flagNew(Cultivator c, String key) { return unread(c, "ui." + key); }

	public static void flagSeen(Cultivator c, String key) { read(c, "ui." + key); }

	/* ------------------------------------------------------------------ the self test (gradlew coretest) */

	/** Registry integrity, rule behaviour and the line limits. Returns the number of checks; throws on the first failure. */
	public static int selfTest() {
		Data.init();
		int n = 0;
		java.util.Set<String> cats = new java.util.HashSet<>();
		for (Cat c : CATS) cats.add(c.id);
		for (Entry e : ENTRIES.values()) {
			n += 4;
			if (!cats.contains(e.cat)) throw new IllegalStateException("Codex entry " + e.id + " has no category " + e.cat);
			if (e.id.startsWith("ui.") || e.id.startsWith("_") || e.id.indexOf('|') >= 0) throw new IllegalStateException("bad Codex id " + e.id);
			if (!Lang.has(e.titleKey)) throw new IllegalStateException("Codex entry " + e.id + " has no title text " + e.titleKey);
			int[] st = e.states();
			if (st.length == 0) throw new IllegalStateException("Codex entry " + e.id + " has no way to be found");
			for (int s : st) { n++; if (!Lang.has(e.text(s))) throw new IllegalStateException("Codex entry " + e.id + " has no text for state " + s + " (" + e.text(s) + ")"); }
		}
		for (Cat c : CATS) { n++; if (!Lang.has(c.titleKey)) throw new IllegalStateException("Codex category " + c.id + " has no title text"); }
		// only ever rises, a note on an unmet entry is refused, lines are cleaned
		Cultivator c = new Cultivator();
		c.created = true;
		n++; if (!note(c, "qi", SEEN) || state(c, "qi") != SEEN || !unread(c, "qi")) throw new IllegalStateException("note raises and marks unread");
		n++; if (note(c, "qi", HEARD) || state(c, "qi") != SEEN) throw new IllegalStateException("a state never falls");
		read(c, "qi");
		n++; if (unread(c, "qi") || state(c, "qi") != SEEN) throw new IllegalStateException("read clears the mark and keeps the state");
		n++; if (setLine(c, "meditation", "x")) throw new IllegalStateException("no line on an entry not yet met");
		note(c, "meditation", SEEN);
		n++; if (!setLine(c, "meditation", "  my\nline\u0001  ") || !"my line".equals(line(c, "meditation"))) throw new IllegalStateException("a typed line is cleaned: '" + line(c, "meditation") + "'");
		n++; if (clean("x".repeat(500)).length() != NOTE_MAX) throw new IllegalStateException("a line is cut at " + NOTE_MAX);
		n++; if (!setLine(c, "meditation", "") || line(c, "meditation").length() != 0) throw new IllegalStateException("an empty line removes it");
		n++; if (!setLine(c, JOURNAL, "free page")) throw new IllegalStateException("the free page takes a line");
		// ui flags are not entries
		n++; if (!setFlag(c, "tab.laws") || !flag(c, "tab.laws") || unreadCount(c) != 1 /* meditation */ ) throw new IllegalStateException("screen flags are kept apart from entries (unread " + unreadCount(c) + ")");
		// a fresh life meets the first-steps entries and nothing about sects
		Cultivator f = new Cultivator();
		f.created = true;
		f.path = "CULTIVATOR";
		observe(f, null);
		n++; if (state(f, "welcome") == 0 || state(f, "controls") == 0 || state(f, "qi") == 0) throw new IllegalStateException("a new life finds the first steps");
		n++; if (state(f, "sects") != 0 || state(f, "alchemy") != 0 || state(f, "laws") != 0) throw new IllegalStateException("a new life has not met sects, alchemy or laws");
		// observe is idempotent and monotone
		int before = f.codex.size();
		n++; if (observe(f, null) != 0 || f.codex.size() != before) throw new IllegalStateException("observe twice changes nothing");
		return n;
	}
}
