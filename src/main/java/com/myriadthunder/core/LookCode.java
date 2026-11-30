package com.myriadthunder.core;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * 2.5.1.7: the pure look code of a family member (design w517 section 3.6 item 3, D-L1 to D-L3, Addendum B). OWNER: WP-L.
 *
 * <p>A look is the 16 part indices of the trees' vocabulary ({@link #KEYS}, the {@code lookKeys} order of
 * {@code myriadthunder_family_trees.json}; the vocabulary is {@code tools/derive/family_looks.py}'s lists, frozen here and
 * checked against the pack by coretest). Sixteen indices do not fit one int, so the synced code ({@code Npc.LOOK}) is one of two
 * kinds, both with the present bit 30 set, so no assigned code is 0:
 * <ul>
 * <li><b>tree</b> (bit 29): a person of the trees; bits 0 to 15 are the person's place in the pack's people list (pid order). Their
 * look is the pack's, so the code for a pid never changes and the game draws what the physical description says.</li>
 * <li><b>per world</b> (bit 29 clear): bit 28 female, bits 25 to 27 the age band ({@link #ageBand}), bits 0 to 24 a payload drawn
 * from the person's seed; {@link #decode} expands it to the 16 indices with the same part lists and weights as
 * family_looks.py, so per-world people come from the same vocabulary.</li>
 * </ul>
 * Client and server run the same jar, so both decode a code the same way; nothing here is saved.
 *
 * <p>The walk (D-L3, Addendum B.3): a group's people in a fixed order (sites in their saved order, then pid people by pid, then
 * the rest by member id, the dead included). A tree person takes their fixed code; anyone else draws candidates until one has a
 * head key ({@link #headKey}) no one earlier has and differs from everyone earlier in at least two strong features
 * ({@link #STRONG}). So a code depends only on the people before it: a death, a succession or a site appended later moves no face.
 * Two tree people may share a head key (the trees promise two strong differences only within a family seat); the walk never
 * changes their looks. A group's tree people may stand on a site walked after a per-world one (the capital's town families come
 * before the Xuan wing in saved order), so the walk also holds the looks of every tree person who can ever stand in the group,
 * fixed up front from the pack ({@link Walk#reserve}, Looks.reserved): a per-world draw keeps clear of them as of anyone earlier.
 */
public final class LookCode {
	private LookCode() {}

	/** Set in every assigned code, so the all-first-parts look is not 0. */
	public static final int PRESENT = 1 << 30;
	/** A person of the trees: the low 16 bits index the pack's people. */
	public static final int TREE = 1 << 29;
	/** Per world: female. */
	public static final int FEMALE = 1 << 28;
	static final int BAND_SHIFT = 25, PAYLOAD = (1 << 25) - 1;

	/** The part keys, in the pack's lookKeys order (Addendum B.2). */
	public static final String[] KEYS = {"skin", "hair", "style", "face", "eyes", "eye_colour", "brows", "mark", "beard", "build", "height", "cut", "shade", "trim", "accessory", "role_mark"};
	public static final int SKIN = 0, HAIR = 1, STYLE = 2, FACE = 3, EYES = 4, EYE_COLOUR = 5, BROWS = 6, MARK = 7, BEARD = 8, BUILD = 9, HEIGHT = 10,
		CUT = 11, SHADE = 12, TRIM = 13, ACCESSORY = 14, ROLE_MARK = 15, N = 16;

	/** The vocabulary, frozen (family_looks.py; any change is a new trees revision). Coretest checks it equals the pack's lookVocab. */
	public static final String[][] VOCAB = {
		{"porcelain", "fair", "ivory", "wheat", "tan", "bronze"},
		{"black", "blue-black", "dark brown", "chestnut", "auburn", "silver", "grey", "white", "black streaked with grey", "blue-black streaked with grey",
			"dark brown streaked with grey", "chestnut streaked with grey", "auburn streaked with grey"},
		{"high bun", "twin buns", "low knot", "long and loose", "half up with a ribbon", "single braid", "crown braid", "coiled chignon", "side plait", "high ponytail",
			"topknot", "half up and long", "low tail", "cropped short", "crown knot", "braided tail", "swept back and tied", "twin tufts", "short with a fringe", "two braids",
			"small bun", "small topknot", "shaved with a forelock"},
		{"oval", "round", "square", "long", "heart-shaped"},
		{"almond", "round", "narrow", "hooded", "upturned", "deep-set"},
		{"dark brown", "black", "amber", "grey", "hazel"},
		{"straight", "arched", "heavy", "thin", "slanting"},
		{"none", "a mole by the lip", "a mole under one eye", "a scar through one brow", "a scar on the cheek", "freckles", "a beauty mark on the cheek", "a chipped front tooth",
			"a burn scar on one hand"},
		{"clean-shaven", "a thin moustache", "a goatee", "a short beard", "a long beard", "side whiskers"},
		{"slender", "lean", "average", "sturdy", "broad", "stout", "small"},
		{"very short", "short", "average", "tall", "very tall", "child"},
		{"cross-collar wrap", "straight collar", "wide sleeves", "fitted sleeves with bracers", "half-sleeve jacket over a robe", "layered robes", "the inner uniform"},
		{"lighter", "standard", "darker"},
		{"plain hem", "embroidered hem", "cloud-pattern border", "contrasting collar", "double band at the cuffs"},
		{"a jade hairpin", "a silver hairpin", "a wooden hairpin", "a flower hairpin", "a hair ribbon", "jade earrings", "a jade pendant", "a beaded bracelet", "a folding fan",
			"a sash of a deeper colour", "a headband", "prayer beads", "a leather belt pouch", "a jade thumb ring", "a pipe at the belt"},
		{"the inner uniform and a crown of office", "the heir's knotted jade cord", "a ring of keys at the belt", "a badge of office at the breast",
			"lacquered bracers and a short cape", "a plain apron over the robe"},
	};

	/** Features you notice at a glance (family_looks.py STRONG): any two people of a group differ in at least two. */
	public static final int[] STRONG = {HAIR, STYLE, MARK, BEARD, CUT, TRIM, ACCESSORY, SKIN, HEIGHT, BUILD};

	/** Render heights by the height index (Addendum B.1): very short to very tall, then a child. */
	public static final float[] HEIGHTS = {0.96f, 0.98f, 1.00f, 1.02f, 1.04f, 0.86f};

	// the per-sex lists, as masks over the vocabulary built from family_looks.py's names (styles and accessories shared by both sexes appear once in the vocabulary)
	static final int[] STYLE_F = idx(STYLE, "high bun", "twin buns", "low knot", "long and loose", "half up with a ribbon", "single braid", "crown braid", "coiled chignon", "side plait", "high ponytail");
	static final int[] STYLE_M = idx(STYLE, "topknot", "half up and long", "long and loose", "high ponytail", "low tail", "cropped short", "crown knot", "braided tail", "swept back and tied");
	static final int[] STYLE_CHILD_F = idx(STYLE, "twin tufts", "short with a fringe", "two braids", "small bun");
	static final int[] STYLE_CHILD_M = idx(STYLE, "twin tufts", "short with a fringe", "small topknot", "shaved with a forelock");
	static final int[] ACC_F = idx(ACCESSORY, "a jade hairpin", "a silver hairpin", "a wooden hairpin", "a flower hairpin", "a hair ribbon", "jade earrings", "a jade pendant", "a beaded bracelet", "a folding fan", "a sash of a deeper colour");
	static final int[] ACC_M = idx(ACCESSORY, "a jade hairpin", "a wooden hairpin", "a headband", "a jade pendant", "prayer beads", "a folding fan", "a leather belt pouch", "a sash of a deeper colour", "a jade thumb ring", "a pipe at the belt");
	static final Set<Integer> ADULT_ONLY = new HashSet<>(Arrays.stream(idx(ACCESSORY, "a pipe at the belt", "a jade thumb ring", "jade earrings", "a folding fan")).boxed().toList());
	/** Style masks per sex (true where the style is worn by that sex, adult or child), built from the lists above. */
	public static final boolean[] STYLE_OF_F = mask(VOCAB[STYLE].length, STYLE_F, STYLE_CHILD_F), STYLE_OF_M = mask(VOCAB[STYLE].length, STYLE_M, STYLE_CHILD_M);
	public static final boolean[] ACC_OF_F = mask(VOCAB[ACCESSORY].length, ACC_F), ACC_OF_M = mask(VOCAB[ACCESSORY].length, ACC_M);

	static final int[] SKIN_W = {10, 22, 24, 22, 14, 8};
	static final int[] HAIR_W = {40, 20, 25, 10, 5};                 // the five dark bases
	static final int[] EYE_W = {45, 30, 10, 8, 7};
	static final int[] MARK_W = {14, 1, 1, 1, 1, 1, 1, 1, 1};        // family_looks.py: 14 "none" among 22
	static final int[] BUILD_W = {14, 22, 30, 16, 12, 6};
	static final int[] HEIGHT_W = {6, 22, 42, 22, 8};
	static final int[][] BEARD_W = {{60, 16, 8, 8, 2, 6}, {40, 16, 12, 14, 6, 6}, {18, 14, 14, 22, 26, 6}};

	/** Life spans and the youngest age of each realm of the trees (family_looks.py LIFE; D-H8). */
	static final int[] LIFE = {80, 100, 130, 220, 450, 700, 1000, 1500};
	static final int[] MIN_AGE = {8, 14, 18, 30, 50, 80, 120, 180};
	/** Apparent ages where the bands begin: child, young, grown, middle, streaked with grey (56), grey (66), white (74). */
	static final int[] BAND_AT = {14, 30, 45, 56, 66, 74};
	public static final int BANDS = 7;

	private static int[] idx(int key, String... names) {
		int[] r = new int[names.length];
		List<String> v = Arrays.asList(VOCAB[key]);
		for (int i = 0; i < names.length; i++) { r[i] = v.indexOf(names[i]); if (r[i] < 0) throw new IllegalStateException("not in the looks vocabulary: " + names[i]); }
		return r;
	}

	private static boolean[] mask(int n, int[]... lists) {
		boolean[] m = new boolean[n];
		for (int[] l : lists) for (int i : l) m[i] = true;
		return m;
	}

	/* ------------------------------------------------------------------ ages */

	/**
	 * How old someone looks (family_looks.py apparent): cultivation slows the years; never above the true age. 2.5.1.8: curve D
	 * (Daniel 2026-11-29), 18 + 62 x share cubed, share = age / realm life, so cultivators look young until late in their life.
	 */
	public static int apparent(int age, int r) { return apparent(age, r, false); }

	/** As {@link #apparent(int, int)}; leaders and elders (exempt) look their age instead: 30 + 50 x share (style bible, 2026-11-29). */
	public static int apparent(int age, int r, boolean exempt) {
		if (age < 20) return Math.max(0, age);
		int life = LIFE[Math.max(0, Math.min(LIFE.length - 1, r))];
		double share = (double) age / life;
		if (exempt) return (int) Math.min(age, 30 + 50 * Math.min(1.0, share));
		return (int) Math.min(age, 18 + 62 * share * share * share);
	}

	/**
	 * The age band 0 to 6 (child, young, grown, middle, streaked with grey, grey, white) from the age when it is set, else (every
	 * older save) from the realm and the step: the step's share of the realm guesses how far through its life span someone is.
	 */
	public static int ageBand(Integer age, int r, int j) { return ageBand(age, r, j, false); }

	public static int ageBand(Integer age, int r, int j, boolean exempt) {
		int la;
		if (age != null) la = apparent(age, r, exempt);
		else {
			int rr = Math.max(0, Math.min(LIFE.length - 1, r));
			int steps = r >= 0 && r < Data.REALMS.length ? Data.REALMS[r].n() : 1;
			double share = (Math.max(0, Math.min(steps - 1, j)) + 0.5) / Math.max(1, steps);
			int guess = (int) (MIN_AGE[rr] + Math.max(20, MIN_AGE[rr]) * 0.2 + share * 0.6 * (LIFE[rr] - MIN_AGE[rr]));
			la = apparent(Math.max(20, guess), rr, exempt);
		}
		int b = 0;
		while (b < BAND_AT.length && la >= BAND_AT[b]) b++;
		return b;
	}

	/* ------------------------------------------------------------------ codes */

	/** FNV-1a 64 of a string (the candidate stream's seed: the pid, else site id + "#" + member id). */
	public static long fnv(String s) {
		long h = 0xcbf29ce484222325L;
		for (int i = 0; i < s.length(); i++) { h ^= s.charAt(i); h *= 0x100000001b3L; }
		return h;
	}

	static long mix(long z) {
		z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
		z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
		return z ^ (z >>> 31);
	}

	/** The attempt-th candidate code of a person who is not of the trees. */
	public static int candidate(long seed, int attempt, boolean female, int ageBand) {
		int payload = (int) (mix(seed + 0x9E3779B97F4A7C15L * (attempt + 1)) & PAYLOAD);
		return PRESENT | (female ? FEMALE : 0) | (Math.max(0, Math.min(BANDS - 1, ageBand)) << BAND_SHIFT) | payload;
	}

	public static boolean tree(int code) { return (code & PRESENT) != 0 && (code & TREE) != 0; }

	/** The code of a person of the trees, or 0 when the pid is not in the pack. */
	public static int tree(String pid) {
		Table t = table();
		Integer i = t == null ? null : t.index.get(pid);
		return i == null ? 0 : PRESENT | TREE | i;
	}

	/** Whether a code is female (a tree person's sex is the pack's). */
	public static boolean female(int code) {
		if (!tree(code)) return (code & FEMALE) != 0;
		Table t = table();
		int i = code & 0xFFFF;
		return t != null && i < t.female.length && t.female[i];
	}

	/** The 16 part indices of a code (-1 where a part is absent), or null for 0 or a tree code the pack does not hold. A new array. */
	public static int[] decode(int code) {
		int[] L = look(code);
		return L == null ? null : L.clone();
	}

	/** As decode, but a tree person's array is the pack's own: never write to it. */
	static int[] look(int code) {
		if ((code & PRESENT) == 0) return null;
		if (tree(code)) {
			Table t = table();
			int i = code & 0xFFFF;
			return t == null || i >= t.looks.length ? null : t.looks[i];
		}
		boolean f = (code & FEMALE) != 0;
		int band = (code >>> BAND_SHIFT) & 7;
		Random r = new Random(mix(((long) (code & PAYLOAD) << 4) ^ (f ? 1 : 0) ^ ((long) band << 1) ^ 0x10C5L));
		boolean child = band == 0;
		int[] L = new int[N];
		L[SKIN] = pick(r, SKIN_W);
		int base = pick(r, HAIR_W);
		L[HAIR] = band == 6 ? 7 : band == 5 ? 6 : band == 4 ? base + 8 : base;
		L[STYLE] = pickOf(r, child ? (f ? STYLE_CHILD_F : STYLE_CHILD_M) : (f ? STYLE_F : STYLE_M));
		L[FACE] = r.nextInt(VOCAB[FACE].length);
		L[EYES] = r.nextInt(VOCAB[EYES].length);
		L[EYE_COLOUR] = pick(r, EYE_W);
		L[BROWS] = r.nextInt(VOCAB[BROWS].length);
		L[MARK] = child && r.nextInt(10) < 7 ? 0 : pick(r, MARK_W);
		if (child && (L[MARK] == 6 || L[MARK] == 8)) L[MARK] = 5;   // no beauty mark or burn on a child: freckles
		L[BEARD] = f || child ? -1 : pick(r, BEARD_W[band <= 1 ? 0 : band == 2 ? 1 : 2]);
		L[BUILD] = child ? 6 : pick(r, BUILD_W);
		L[HEIGHT] = child ? 5 : pick(r, HEIGHT_W);
		L[CUT] = r.nextInt(6);                    // never the inner uniform: that is a tree head's
		L[SHADE] = r.nextInt(3);
		L[TRIM] = r.nextInt(VOCAB[TRIM].length);
		int[] acc = f ? ACC_F : ACC_M;
		int a;
		do a = acc[r.nextInt(acc.length)]; while (child && ADULT_ONLY.contains(a));
		L[ACCESSORY] = a;
		L[ROLE_MARK] = -1;                        // never a role: a succession must not change a look
		return L;
	}

	private static int pick(Random r, int[] w) {
		int sum = 0;
		for (int x : w) sum += x;
		int k = r.nextInt(sum);
		for (int i = 0; i < w.length; i++) { k -= w[i]; if (k < 0) return i; }
		return w.length - 1;
	}

	private static int pickOf(Random r, int[] list) { return list[r.nextInt(list.length)]; }

	/** The render height of a code (1 for none). */
	public static float height(int code) {
		int[] L = look(code);
		return L == null || L[HEIGHT] < 0 ? 1f : HEIGHTS[L[HEIGHT]];
	}

	/** The head key (sex, face, hair style, hair colour, skin): no two people of a group share it, tree pairs aside. 0 when undecodable. */
	public static int headKey(int code) {
		int[] L = look(code);
		return L == null ? 0 : key(L, female(code));
	}

	static int key(int[] L, boolean female) {
		return 1 << 20 | (female ? 1 << 19 : 0) | L[FACE] << 15 | L[STYLE] << 9 | L[HAIR] << 4 | L[SKIN];
	}

	/** How many strong features two looks differ in. */
	public static int strongDiff(int[] a, int[] b) {
		int d = 0;
		for (int k : STRONG) if (a[k] != b[k]) d++;
		return d;
	}

	/* ------------------------------------------------------------------ the walk */

	/** One person of a group: the site's place in the walk, pid (or null), member id, candidate seed, sex and age band. */
	public record Person(int site, String pid, int member, long seed, boolean female, int band) {}

	/** A member as a person of the walk (never rank or role; the age band from age, else realm and step). */
	public static Person of(int siteOrder, String siteId, Roster.Member m) {
		return new Person(siteOrder, m.pid, m.id, fnv(m.pid != null ? m.pid : siteId + "#" + m.id), m.female, ageBand(m.age, m.r, m.j));   // never by rank: a succession moves no face (the trees' heads look their age by the pack)
	}

	/** The walk's order within a group: by site, then pid people by pid, then the rest by member id. */
	public static final Comparator<Person> ORDER = Comparator.comparingInt(Person::site)
		.thenComparing(p -> p.pid() == null ? 1 : 0)
		.thenComparing(p -> p.pid() == null ? "" : p.pid())
		.thenComparingInt(Person::member);

	/** Draws tried before the head key rule gives way to the two-difference rule alone (never reached by groups of 400). */
	static final int ATTEMPTS = 4096;

	/**
	 * A group's walk so far: add people in the walk's order; each code depends only on the people added before and on the tree
	 * people reserved up front ({@link #reserve}).
	 */
	public static final class Walk {
		final List<int[]> looks = new ArrayList<>();
		final Set<Integer> keys = new HashSet<>();
		/** The looks and head keys of the tree people who may stand in the group at any time, walked or not (fix-looks). */
		final List<int[]> held = new ArrayList<>();
		final Set<Integer> heldKeys = new HashSet<>();
		public int size() { return looks.size(); }

		/**
		 * Holds a tree person's look and head key against every later per-world draw, whether or not their site is walked yet: a
		 * group's tree people are fixed by the pack, so a per-world person drawn before them must keep clear of them too. Called
		 * before the first add, with a set that does not depend on which sites exist (Looks.reserved). A pid with no look is skipped.
		 */
		public void reserve(String pid) {
			int c = pid == null ? 0 : tree(pid);
			if (c == 0) return;
			int[] L = look(c);
			if (L == null) return;
			held.add(L);
			heldKeys.add(key(L, female(c)));
		}

		public int add(Person p) {
			int code = p.pid() != null ? tree(p.pid()) : 0;
			if (code == 0) code = draw(p);
			int[] L = look(code);
			looks.add(L);
			keys.add(key(L, female(code)));
			return code;
		}

		private int draw(Person p) {
			int spare = 0;
			for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
				int c = candidate(p.seed(), attempt, p.female(), p.band());
				int[] L = look(c);
				if (!apart(L)) continue;
				int k = key(L, p.female());
				if (!keys.contains(k) && !heldKeys.contains(k)) return c;
				if (spare == 0) spare = c;
			}
			return spare != 0 ? spare : candidate(p.seed(), 0, p.female(), p.band());
		}

		private boolean apart(int[] L) {
			for (int[] o : looks) if (strongDiff(L, o) < 2) return false;
			for (int[] o : held) if (strongDiff(L, o) < 2) return false;
			return true;
		}
	}

	/** The codes of a group, in the input's order; the input's order does not matter (the walk sorts by {@link #ORDER}). */
	public static int[] assign(List<Person> people) { return assign(people, List.of()); }

	/** As {@link #assign(List)}, with the tree people of {@code reserved} held against every per-world draw ({@link Walk#reserve}). */
	public static int[] assign(List<Person> people, java.util.Collection<String> reserved) {
		Integer[] order = new Integer[people.size()];
		for (int i = 0; i < order.length; i++) order[i] = i;
		Arrays.sort(order, (a, b) -> ORDER.compare(people.get(a), people.get(b)));
		Walk w = new Walk();
		for (String pid : reserved) w.reserve(pid);
		int[] out = new int[people.size()];
		for (Integer i : order) out[i] = w.add(people.get(i));
		return out;
	}

	/* ------------------------------------------------------------------ the pack's looks */

	/** The trees' looks: pid order, sex, the 16 indices and the apparent age; read once from the pack (both sides, same jar). */
	public static final class Table {
		public final String[] pids; public final boolean[] female; public final int[][] looks; public final Integer[] la;
		public final List<String> keys; public final Map<String, List<String>> vocab;
		final Map<String, Integer> index = new HashMap<>();
		public final long nanos;
		Table(List<String> pids, List<Boolean> female, List<int[]> looks, List<Integer> la, List<String> keys, Map<String, List<String>> vocab, long nanos) {
			this.pids = pids.toArray(new String[0]);
			this.female = new boolean[pids.size()];
			for (int i = 0; i < this.female.length; i++) this.female[i] = female.get(i);
			this.looks = looks.toArray(new int[0][]);
			this.la = la.toArray(new Integer[0]);
			this.keys = keys; this.vocab = vocab; this.nanos = nanos;
			for (int i = 0; i < this.pids.length; i++) index.put(this.pids[i], i);
		}
		public int index(String pid) { Integer i = index.get(pid); return i == null ? -1 : i; }
	}

	private static volatile Table TABLE;
	private static volatile boolean failed;

	/** The pack's looks, read on first use (synchronized); null when the pack cannot be read (looks then fall back to per-world draws). */
	public static Table table() {
		Table t = TABLE;
		if (t != null || failed) return t;
		synchronized (LookCode.class) {
			if (TABLE == null && !failed) {
				try { TABLE = read(); }
				catch (Exception e) { failed = true; System.err.println("[looks] could not read the trees' looks: " + e); }
			}
			return TABLE;
		}
	}

	/** True once the pack has been read (the client asks before it composes a tree person). */
	public static boolean ready() { return TABLE != null; }

	private static Table read() throws Exception {
		long t0 = System.nanoTime();
		try (InputStream in = LookCode.class.getResourceAsStream("/myriadthunder_family_trees.json")) {
			if (in == null) throw new IllegalStateException("myriadthunder_family_trees.json is missing from the jar");
			JsonReader r = new JsonReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			List<String> pids = new ArrayList<>(), keys = new ArrayList<>();
			List<Boolean> fem = new ArrayList<>();
			List<int[]> looks = new ArrayList<>();
			List<Integer> las = new ArrayList<>();
			Map<String, List<String>> vocab = new java.util.LinkedHashMap<>();
			r.beginObject();
			while (r.hasNext()) {
				switch (r.nextName()) {
					case "lookKeys" -> { r.beginArray(); while (r.hasNext()) keys.add(r.nextString()); r.endArray(); }
					case "lookVocab" -> {
						r.beginObject();
						while (r.hasNext()) { String k = r.nextName(); List<String> v = new ArrayList<>(); r.beginArray(); while (r.hasNext()) v.add(r.nextString()); r.endArray(); vocab.put(k, v); }
						r.endObject();
					}
					case "people" -> {
						r.beginArray();
						while (r.hasNext()) {
							String pid = null; boolean f = false; int[] look = null; Integer la = null;
							r.beginObject();
							while (r.hasNext()) {
								switch (r.nextName()) {
									case "i" -> pid = r.nextString();
									case "f" -> f = r.nextInt() == 1;
									case "look" -> { int[] l = new int[N]; int k = 0; r.beginArray(); while (r.hasNext()) { int v = r.nextInt(); if (k < N) l[k] = v; k++; } r.endArray(); if (k != N) throw new IllegalStateException(pid + ": a look of " + k + " parts"); look = l; }
									case "la" -> { if (r.peek() == JsonToken.NULL) r.nextNull(); else la = r.nextInt(); }
									default -> r.skipValue();
								}
							}
							r.endObject();
							if (pid == null || look == null) throw new IllegalStateException("a person without a pid or a look");
							pids.add(pid); fem.add(f); looks.add(look); las.add(la);
						}
						r.endArray();
					}
					default -> r.skipValue();
				}
			}
			r.endObject();
			if (pids.size() > 0xFFFF) throw new IllegalStateException(pids.size() + " people do not fit 16 bits");
			return new Table(pids, fem, looks, las, keys, vocab, System.nanoTime() - t0);
		}
	}

	/* ------------------------------------------------------------------ coretest */

	/** Run from coretest. */
	public static void selfTest(BiConsumer<Boolean, String> check) {
		// the vocabulary and the per-sex lists
		Table t = table();
		check.accept(t != null, "looks: the trees' looks are read from the pack");
		if (t != null) {
			check.accept(t.keys.equals(Arrays.asList(KEYS)), "looks: the pack's lookKeys are LookCode.KEYS, in order");
			boolean same = t.vocab.size() == N;
			for (int k = 0; k < N && same; k++) same = Arrays.asList(VOCAB[k]).equals(t.vocab.get(KEYS[k]));
			check.accept(same, "looks: the pack's lookVocab is LookCode.VOCAB, entry for entry");
			int bad = 0, sexBad = 0;
			for (int i = 0; i < t.looks.length; i++) {
				int[] L = t.looks[i];
				for (int k = 0; k < N; k++) if (L[k] < -1 || L[k] >= VOCAB[k].length || (L[k] < 0 && k != BEARD && k != ROLE_MARK)) bad++;
				if (L[STYLE] >= 0 && !(t.female[i] ? STYLE_OF_F : STYLE_OF_M)[L[STYLE]]) sexBad++;
				if (L[ACCESSORY] >= 0 && !(t.female[i] ? ACC_OF_F : ACC_OF_M)[L[ACCESSORY]]) sexBad++;
				if (t.female[i] && L[BEARD] >= 0) sexBad++;
			}
			check.accept(bad == 0, "looks: every look in the pack indexes the vocabulary (" + bad + " bad parts)");
			check.accept(sexBad == 0, "looks: every person of the trees wears a style and an accessory of their sex's list, and no woman a beard (" + sexBad + " not)");
			check.accept(t.pids.length == 2584, "looks: the pack holds 2584 looks (" + t.pids.length + ")");
			int wrong = 0;
			for (int i = 0; i < t.pids.length; i++) {
				int c = tree(t.pids[i]);
				if (!tree(c) || (c & PRESENT) == 0 || !Arrays.equals(decode(c), t.looks[i]) || female(c) != t.female[i]) wrong++;
			}
			check.accept(wrong == 0, "looks: a tree person's code decodes to the pack's look and sex (" + wrong + " not)");
			check.accept(tree("murong:12") != 0 && tree("murong:12") == tree("murong:12") && tree("nobody:1") == 0, "looks: the code for a pid never changes; an unknown pid has none");
			System.out.println("[looks] trees' looks read in " + t.nanos / 1_000_000 + " ms (" + t.pids.length + " people)");
		}
		// the client's masks (tools/v6/looks.py): the same vocabulary, and every file they name is there
		try (InputStream in = LookCode.class.getResourceAsStream("/assets/myriadthunder/textures/entity/npc_parts/looks.json")) {
			check.accept(in != null, "looks: npc_parts/looks.json is in the jar");
			if (in != null) {
				com.google.gson.JsonObject o = com.google.gson.JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				boolean same = true; int missing = 0, files = 0;
				for (int k = 0; k < N; k++) {
					List<String> v = new ArrayList<>();
					o.getAsJsonObject("vocab").getAsJsonArray(KEYS[k]).forEach(e -> v.add(e.getAsString()));
					same &= v.equals(Arrays.asList(VOCAB[k]));
				}
				List<String> slim = new ArrayList<>();
				o.getAsJsonArray("slim").forEach(e -> slim.add(e.getAsString()));
				for (var e : o.getAsJsonObject("files").entrySet()) {
					same &= e.getValue().getAsJsonArray().size() == VOCAB[Arrays.asList(KEYS).indexOf(e.getKey())].length;
					for (var f : e.getValue().getAsJsonArray()) {
						if (f.isJsonNull()) continue;
						for (String name : slim.contains(f.getAsString()) ? List.of(f.getAsString(), f.getAsString() + "_slim") : List.of(f.getAsString())) {
							files++;
							if (LookCode.class.getResource("/assets/myriadthunder/textures/entity/npc_parts/" + name + ".png") == null) missing++;
						}
					}
				}
				float[] h = new float[VOCAB[HEIGHT].length];
				for (int i = 0; i < h.length; i++) h[i] = o.getAsJsonArray("height").get(i).getAsFloat();
				check.accept(same && Arrays.equals(h, HEIGHTS), "looks: the masks' looks.json has the vocabulary and the heights of LookCode");
				check.accept(missing == 0 && files > 0, "looks: every part mask looks.json names is in the jar (" + files + " files, " + missing + " missing)");
			}
		} catch (java.io.IOException e) { check.accept(false, "looks: npc_parts/looks.json: " + e); }
		check.accept(HEIGHTS.length == VOCAB[HEIGHT].length && HEIGHTS[5] == 0.86f && HEIGHTS[0] == 0.96f && HEIGHTS[4] == 1.04f, "looks: the heights are 0.96 to 1.04, a child 0.86");
		// per-world decode keeps to the lists
		Random rnd = new Random(0x10C5);
		int off = 0;
		for (int i = 0; i < 20000; i++) {
			boolean f = rnd.nextBoolean(); int band = rnd.nextInt(BANDS);
			int c = candidate(rnd.nextLong(), rnd.nextInt(5), f, band);
			int[] L = decode(c);
			if ((c & PRESENT) == 0 || tree(c) || female(c) != f || L == null) { off++; continue; }
			for (int k = 0; k < N; k++) if (L[k] >= VOCAB[k].length || (L[k] < 0 && k != BEARD && k != ROLE_MARK)) off++;
			if (!(f ? STYLE_OF_F : STYLE_OF_M)[L[STYLE]] || !(f ? ACC_OF_F : ACC_OF_M)[L[ACCESSORY]]) off++;
			if ((f || band == 0) != (L[BEARD] < 0)) off++;
			if ((band == 0) != (L[HEIGHT] == 5) || (band == 0) != (L[BUILD] == 6)) off++;
			if (L[CUT] == 6 || L[ROLE_MARK] != -1) off++;
			if (band >= 4 && !(L[HAIR] == 6 || L[HAIR] == 7 || L[HAIR] >= 8)) off++;
			if (band == 0 && ADULT_ONLY.contains(L[ACCESSORY])) off++;
			if (!Arrays.equals(L, decode(c))) off++;
		}
		check.accept(off == 0, "looks: per-world codes have the present bit, decode the same each time and keep to their sex's and age's lists (" + off + " not)");
		// ages
		boolean bands = true;
		for (int r = 0; r < Data.REALMS.length; r++) for (int j = 0; j < Data.REALMS[r].n(); j++) { int b = ageBand(null, r, j); bands &= b >= 1 && b < BANDS; }
		check.accept(bands, "looks: the age band is defined from realm and step when the age is null (every older save)");
		check.accept(ageBand(5, 0, 0) == 0 && ageBand(25, 0, 0) == 1 && ageBand(360, 3, 0) == 6 && ageBand(80, 7, 0) == 1 && apparent(360, 3) <= 360 && apparent(30, 7) <= 30,
			"looks: apparent age by curve D, never above the true age; a child is band 0, Dugu Ling at 360 is white");
		check.accept(apparent(110, 3) == 25 && apparent(110, 3, true) == 55 && apparent(220, 3) == 80 && apparent(40, 3, true) == 39,
			"looks: curve D (a Core Formation cultivator at 110 looks 25) and leaders and elders exempt (looks 55)");
		// groups of 1 to 400: no two equal head keys, two strong differences, the present bit; stable; order-free
		for (int n : new int[]{1, 2, 7, 30, 120, 400}) {
			List<Person> g = group(n, 0x5EED + n);
			int[] a = assign(g), b = assign(g);
			List<Person> shuffled = new ArrayList<>(g);
			java.util.Collections.shuffle(shuffled, new Random(n));
			int[] c = assign(shuffled);
			Map<Person, Integer> byP = new HashMap<>();
			for (int i = 0; i < g.size(); i++) byP.put(g.get(i), a[i]);
			boolean orderFree = true;
			for (int i = 0; i < shuffled.size(); i++) orderFree &= byP.get(shuffled.get(i)) == c[i];
			Set<Integer> keys = new HashSet<>();
			boolean present = true; int low = 0;
			for (int i = 0; i < a.length; i++) {
				present &= (a[i] & PRESENT) != 0 && a[i] != 0;
				keys.add(headKey(a[i]));
				for (int k = 0; k < i; k++) if (strongDiff(look(a[i]), look(a[k])) < 2) low++;
			}
			check.accept(keys.size() == n, "looks: a group of " + n + " has no two equal head keys (" + (n - keys.size()) + " shared)");
			check.accept(low == 0 && present, "looks: a group of " + n + " differs pairwise in two strong features, the present bit in every code (" + low + " pairs under two)");
			check.accept(Arrays.equals(a, b) && orderFree, "looks: a group of " + n + " gets the same codes when walked twice and in another input order");
		}
		// members: rank and role do not matter; the dead count; a site appended later moves nothing
		List<Roster.Member> famA = members(12, 0xA), famB = members(9, 0xB);
		int[] before = codes(famA, famB, null);
		for (Roster.Member m : famA) { m.rank = m.id == 1 ? Data.RANK_LEADER : 0; m.role = m.id == 1 ? "patriarch" : "kin"; }
		famA.get(0).rank = 0; famA.get(0).role = "kin";
		check.accept(Arrays.equals(before, codes(famA, famB, null)), "looks: codes do not depend on rank or role (a succession moves no face)");
		famA.get(3).dead = true; famB.get(2).dead = true;
		check.accept(Arrays.equals(before, codes(famA, famB, null)), "looks: marking members dead changes no code");
		int[] more = codes(famA, famB, members(20, 0xC));
		check.accept(Arrays.equals(before, Arrays.copyOf(more, before.length)), "looks: a family site appended to the group changes no earlier code");
		// a group with tree people: they keep the pack's looks, the rest keep clear of them
		if (t != null) {
			List<Person> mixed = new ArrayList<>();
			int k = 0;
			for (int i = 0; i < t.pids.length && k < 60; i++) if (t.pids[i].startsWith("murong:")) { mixed.add(new Person(0, t.pids[i], k, fnv(t.pids[i]), t.female[i], 2)); k++; }
			mixed.addAll(group(80, 0x77).stream().map(p -> new Person(1, null, p.member(), p.seed(), p.female(), p.band())).toList());
			int[] a = assign(mixed);
			int low = 0, shared = 0, keep = 0;
			for (int i = 0; i < a.length; i++) {
				Person p = mixed.get(i);
				if (p.pid() != null) { if (a[i] != tree(p.pid())) keep++; continue; }
				for (int q = 0; q < a.length; q++) {
					if (q == i) continue;
					if (strongDiff(look(a[i]), look(a[q])) < 2) low++;
					if (headKey(a[i]) == headKey(a[q])) shared++;
				}
			}
			check.accept(keep == 0 && low == 0 && shared == 0, "looks: with 60 Murong people first, 80 per-world people differ from all in two strong features and share no head key (" + keep + " moved, " + low + " close, " + shared + " shared)");
			// fix-looks: the tree people on a later site (the wing after the capital's town families), reserved up front
			List<Person> late = new ArrayList<>(), world = new ArrayList<>();
			List<String> pids = new ArrayList<>();
			for (Person p : mixed) if (p.pid() != null) { pids.add(p.pid()); late.add(new Person(1, p.pid(), p.member(), p.seed(), p.female(), p.band())); }
			for (Person p : mixed) if (p.pid() == null) world.add(new Person(0, null, p.member(), p.seed(), p.female(), p.band()));
			List<Person> after = new ArrayList<>(world);
			after.addAll(late);
			int[] held = assign(after, pids);
			low = 0; shared = 0; keep = 0;
			for (int i = 0; i < after.size(); i++) {
				Person p = after.get(i);
				if (p.pid() != null) { if (held[i] != tree(p.pid())) keep++; continue; }
				for (int q = 0; q < after.size(); q++) {
					if (q == i) continue;
					if (strongDiff(look(held[i]), look(held[q])) < 2) low++;
					if (headKey(held[i]) == headKey(held[q])) shared++;
				}
			}
			check.accept(keep == 0 && low == 0 && shared == 0, "looks: 80 per-world people walked before 60 reserved Murong people keep clear of them in two strong features and share no head key (" + keep + " moved, " + low + " close, " + shared + " shared)");
			List<Person> grown = new ArrayList<>(after);
			for (Person p : group(20, 0x99)) grown.add(new Person(2, null, p.member(), p.seed(), p.female(), p.band()));
			int[] appended = assign(grown, pids);
			check.accept(Arrays.equals(held, Arrays.copyOf(appended, held.length)), "looks: with tree people reserved, a site appended later changes no earlier code");
		}
	}

	private static List<Person> group(int n, long seed) {
		Random r = new Random(seed);
		List<Person> g = new ArrayList<>();
		for (int i = 0; i < n; i++) g.add(new Person(i / 10, null, i, fnv("site" + (i / 10) + "#" + i), r.nextBoolean(), 1 + r.nextInt(BANDS - 1)));
		return g;
	}

	private static List<Roster.Member> members(int n, long seed) {
		Random r = new Random(seed);
		List<Roster.Member> l = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			Roster.Member m = new Roster.Member();
			m.id = i; m.female = r.nextBoolean(); m.r = r.nextInt(5); m.j = r.nextInt(Data.REALMS[m.r].n());
			m.rank = i == 0 ? Data.RANK_LEADER : 0; m.role = i == 0 ? "patriarch" : i == 1 ? "heir" : "kin";
			if (i % 3 == 0) m.age = 6 + r.nextInt(90);
			l.add(m);
		}
		return l;
	}

	private static int[] codes(List<Roster.Member> a, List<Roster.Member> b, List<Roster.Member> c) {
		List<Person> g = new ArrayList<>();
		for (Roster.Member m : a) g.add(of(0, "family_a", m));
		for (Roster.Member m : b) g.add(of(1, "family_b", m));
		if (c != null) for (Roster.Member m : c) g.add(of(2, "family_c", m));
		return assign(g);
	}
}
