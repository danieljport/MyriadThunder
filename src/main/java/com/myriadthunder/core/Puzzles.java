package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * 2.4.44: the puzzles of the ways in. Knowing the way (all three clues) takes you to the place; there the way still
 * has to be opened. Some ways ask a deed (a lightning rod held in the rain, a lit torch, protection from fire, ice that
 * will not melt, breath under water, a poison flask); some a riddle worked on a screen at the place: an ORDER (levers,
 * lanterns, notes, mirrors pressed in the right order) or a SUM (stones on a scale). The riddle's answer is drawn from
 * the world's seed and the story, so every player of a world meets the same lock, and the Wanderer's Journal keeps
 * the inscription that solves it. Pure: no world, no player.
 */
public final class Puzzles {
	private Puzzles() {}

	public enum Kind { NONE, ORDER, SUM }
	public enum Deed { NONE, STORM_ROD, TORCH, FIRE_WARD, ICE, BREATH, POISON }

	/** A way's lock: its riddle (pool size, how many pressed), and the deed it asks first. */
	public record Lock(Kind kind, int pool, int len, Deed deed) {}

	static Lock order(int pool, int len) { return new Lock(Kind.ORDER, pool, len, Deed.NONE); }
	static Lock order(int pool, int len, Deed d) { return new Lock(Kind.ORDER, pool, len, d); }
	static Lock deed(Deed d) { return new Lock(Kind.NONE, 0, 0, d); }

	/** The stones on Iron Mountain's scale weigh these (and the riddle names a sum of LEN of them). */
	public static final int[] STONES = {1, 2, 3, 5, 8, 13};
	public static final int SUM_LEN = 3;

	public static final Map<String, Lock> BY_SECT = Map.ofEntries(
		Map.entry("soul", order(5, 4)),                     // the rotating shelf: lanterns turned in order
		Map.entry("sword", order(5, 3)),                    // the hidden plate: the archive's shelves pressed in order
		Map.entry("thunder", deed(Deed.STORM_ROD)),         // a storm's strike through copper
		Map.entry("furnace", deed(Deed.FIRE_WARD)),         // the lava-tube shaft
		Map.entry("bagua", order(8, 4)),                    // the trigram levers
		Map.entry("ironmountain", new Lock(Kind.SUM, STONES.length, SUM_LEN, Deed.NONE)),   // the weighing scale
		Map.entry("cauldron", order(5, 4)),                 // the potion order at the brewing stand
		Map.entry("evergreen", order(5, 4)),                // the root maze
		Map.entry("frost", deed(Deed.ICE)),                 // the ice bridge under the lake
		Map.entry("verdant", deed(Deed.BREATH)),            // the tunnel under the spring pool
		Map.entry("bloodmoon", order(5, 3)),                // the volunteers' marks on the altar door
		Map.entry("poison", order(5, 4, Deed.POISON)),      // the jars, woken with poison
		Map.entry("tigercrane", order(4, 4)),               // the two half-keys on two paths
		Map.entry("wind", order(5, 4)),                     // the camp's old route markers
		Map.entry("taijisword", order(5, 4)),               // the mirrored yin-yang floor
		Map.entry("starpalace", order(5, 4)),               // mirrors and light
		Map.entry("vajra", order(5, 4)),                    // the chant's tune
		Map.entry("phoenix", deed(Deed.TORCH)),             // the lit trail through the burned hall
		Map.entry("dragon", deed(Deed.BREATH)));            // the underwater river tunnel

	public static Lock of(String sect) { return sect == null ? null : BY_SECT.get(sect); }

	/** The answer: for ORDER the pool's items in the order pressed; for SUM the stones that make the sum (any stones with that sum will do). */
	public static int[] answer(long worldSeed, String story, Lock l) {
		if (l == null || l.kind() == Kind.NONE) return new int[0];
		SplittableRandom r = new SplittableRandom(worldSeed * 31 + story.hashCode());
		int[] idx = new int[l.pool()];
		for (int i = 0; i < idx.length; i++) idx[i] = i;
		for (int i = idx.length - 1; i > 0; i--) { int j = r.nextInt(i + 1); int t = idx[i]; idx[i] = idx[j]; idx[j] = t; }
		int[] a = new int[l.len()];
		System.arraycopy(idx, 0, a, 0, l.len());
		if (l.kind() == Kind.SUM) java.util.Arrays.sort(a);
		return a;
	}

	public static int target(int[] answer) { int t = 0; for (int i : answer) t += STONES[i]; return t; }

	/**
	 * The inscription for an ORDER: one line naming the first, and for each other its place right after another,
	 * shuffled so the chain has to be worked out. Each entry is {-1, first} or {before, after}.
	 */
	public static List<int[]> riddle(long worldSeed, String story, int[] answer) {
		List<int[]> out = new ArrayList<>();
		out.add(new int[]{-1, answer[0]});
		for (int i = 1; i < answer.length; i++) out.add(new int[]{answer[i - 1], answer[i]});
		SplittableRandom r = new SplittableRandom(worldSeed ^ story.hashCode() * 7919L);
		for (int i = out.size() - 1; i > 0; i--) { int j = r.nextInt(i + 1); int[] t = out.get(i); out.set(i, out.get(j)); out.set(j, t); }
		return out;
	}

	/** The result of pressing item i with these already pressed: 1 solved, 0 go on, -1 wrong (begin again). */
	public static int press(Lock l, int[] answer, List<Integer> pressed, int i) {
		if (l.kind() == Kind.ORDER) {
			if (answer[pressed.size()] != i) return -1;
			pressed.add(i);
			return pressed.size() == answer.length ? 1 : 0;
		}
		if (l.kind() == Kind.SUM) {
			pressed.add(i);
			int sum = 0;
			for (int k : pressed) sum += STONES[k];
			int t = target(answer);
			return sum == t ? 1 : sum > t ? -1 : 0;
		}
		return 1;
	}

	public static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		check.accept(BY_SECT.size() == 19 && BY_SECT.keySet().equals(Stories.BY_SECT.keySet()), "every story's way has its lock");
		boolean same = true, solves = true, chain = true;
		for (Map.Entry<String, Lock> e : BY_SECT.entrySet()) {
			Lock l = e.getValue();
			String id = Stories.BY_SECT.get(e.getKey()).id();
			int[] a = answer(42, id, l), b = answer(42, id, l);
			same &= java.util.Arrays.equals(a, b);
			if (l.kind() == Kind.NONE) continue;
			List<Integer> pressed = new ArrayList<>();
			int res = 0;
			for (int i : a) res = press(l, a, pressed, i);
			solves &= res == 1;
			if (l.kind() == Kind.ORDER) {
				// the shuffled inscription rebuilds the one order
				List<int[]> rd = riddle(42, id, a);
				int cur = -1;
				for (int[] x : rd) if (x[0] == -1) cur = x[1];
				List<Integer> built = new ArrayList<>(List.of(cur));
				for (int n = 1; n < a.length; n++) for (int[] x : rd) if (x[0] == built.get(built.size() - 1)) { built.add(x[1]); break; }
				int[] bb = built.stream().mapToInt(Integer::intValue).toArray();
				chain &= java.util.Arrays.equals(bb, a) && rd.size() == a.length;
			}
		}
		check.accept(same, "a way's lock is the same each time it is drawn");
		check.accept(solves, "the right answer opens every lock");
		check.accept(chain, "every inscription rebuilds its one order");
		check.accept(BY_SECT.entrySet().stream().allMatch(e -> e.getValue().kind() == Kind.NONE || Lang.has(item(e.getKey(), e.getValue().pool() - 1)) && !Lang.has(item(e.getKey(), e.getValue().pool()))), "every lock's pieces have their names");
		Lock bagua = BY_SECT.get("bagua");
		int[] a = answer(7, "stolen_destiny", bagua);
		int wrong = (a[0] + 1) % bagua.pool();
		check.accept(press(bagua, a, new ArrayList<>(), wrong) == -1, "a wrong lever sends the order back to the start");
		Lock scale = BY_SECT.get("ironmountain");
		int[] s = answer(7, "forgotten_foundation", scale);
		check.accept(press(scale, s, new ArrayList<>(List.of(5, 5)), 5) == -1 && target(s) >= 6 && target(s) <= 26, "too much on the scale tips it");
	}

	static final String P = Lang.NS + "story.pz.";

	/** The name of a lock's item i. */
	public static String item(String sect, int i) { return P + sect + "." + i; }

	static void names(String sect, String... n) { for (int i = 0; i < n.length; i++) Lang.def(item(sect, i), n[i]); }

	static void text() {
		Lang.def(P + "title", "The way in");
		Lang.def(P + "journal", "The way in asks this:");
		Lang.def(P + "first", "%s is first.");
		Lang.def(P + "after", "%s comes right after %s.");
		Lang.def(P + "order", "Press them in the right order. The inscription:");
		Lang.def(P + "sofar", "So far: %s");
		Lang.def(P + "nothing", "nothing yet");
		Lang.def(P + "scale", "The scale balances at %s. Lay stones on it until it does.");
		Lang.def(P + "weigh", "On the scale: %s of %s");
		Lang.def(P + "wrong", "The mechanism grinds back. Begin again.");
		Lang.def(P + "solved", "Something gives way. The way in is open.");
		Lang.def(P + "deed.storm_rod", "The seal answers only a storm: stand here in the rain holding a lightning rod.");
		Lang.def(P + "deed.torch", "The trail runs through the dark of the burned hall: carry a lit torch in your hand.");
		Lang.def(P + "deed.fire_ward", "Heat breathes up from below: come back protected from fire.");
		Lang.def(P + "deed.ice", "The way is a bridge of ice: bring ice that will not melt (packed or blue ice) in your hand.");
		Lang.def(P + "deed.breath", "The way runs under water: come able to breathe there.");
		Lang.def(P + "deed.poison", "The jars sleep: wake them with a poison potion in your pack.");
		Lang.def(P + "deed.done", "The way answers what you brought.");
		names("soul", "the cracked lantern", "the green lantern", "the cold lantern", "the ancestor's lantern", "the unlit lantern");
		names("sword", "the shelf of ledgers", "the shelf of oaths", "the shelf of maps", "the shelf of verdicts", "the shelf of talismans");
		names("bagua", "Qian, Heaven", "Kun, Earth", "Zhen, Thunder", "Xun, Wind", "Kan, Water", "Li, Fire", "Gen, Mountain", "Dui, Lake");
		names("ironmountain", "the pebble (1)", "the fist stone (2)", "the anvil stone (3)", "the ox stone (5)", "the gate stone (8)", "the titan's stone (13)");
		names("cauldron", "nether wart", "glowstone dust", "redstone", "a ghast tear", "a fermented spider eye");
		names("evergreen", "the left root", "the right root", "the deep root", "the twisted root", "the pale root");
		names("bloodmoon", "the first volunteer's mark", "the elder sister's mark", "the village boy's mark", "the blind one's mark", "the last volunteer's mark");
		names("poison", "the jar of scorpions", "the jar of centipedes", "the jar of toads", "the jar of snakes", "the jar of spiders");
		names("tigercrane", "the tiger's claw", "the crane's feather", "the tiger's stripe", "the crane's foot");
		names("wind", "the split pine", "the cairn", "the dry well", "the broken wheel", "the leaning post");
		names("taijisword", "the black tile", "the white tile", "the black eye", "the white eye", "the seam between them");
		names("starpalace", "the north mirror", "the east mirror", "the south mirror", "the west mirror", "the zenith mirror");
		names("vajra", "gong", "shang", "jue", "zhi", "yu");
	}
}
