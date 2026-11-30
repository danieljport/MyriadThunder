package com.myriadthunder.world;

import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntBinaryOperator;

/**
 * 2.5.1.6: the prints of plan generation 20 (PRINTS20, the estates design, section 8.2), so that a later build cannot move
 * what 2.5.1.6 worlds draw. Called from the towns line of PieceProbe (./gradlew townprints).
 *
 * Each print is {digest, cells}, the digest covering the plan's cells, its ground (levelled heights and eased columns) and
 * zones (Blueprint.groundHash) and its posts. In order:
 * - the 38 estates at gate 0, in EstateSeats.ORDER, each on a synthetic site at the origin with seed 0xE57A7E00 + i * 7919
 *   on the town prints' rolling land over its survey grid, its spec from Estates.spec(seat, seed, gate, 77, 63, "print");
 * - six turns and lands: Murong at gates 1, 2 and 3, Dugu on land three times as steep, Ouyang with a corner of its ground
 *   under the sea, Gong at the sea's level;
 * - the four kinds of town at plan 20 with every seat filled (TownPrints.fullSeats), banners by the 2.5.1.6 rule.
 *
 * Every estate drawn is also put through the estate probe's checks (PieceProbe.estate: posts, beds, hazards, the wall, the
 * audit, closed water, the road's end, the same plan twice): the 38 seats at gates 0 to 3 and the three other lands. A failed
 * check fails the gate as a changed print does.
 */
final class EstatePrints {
	private EstatePrints() {}

	/** The world seed and sea level the prints are taken with (PieceProbe.estateSite takes the same, 77 and 63, for the estates' specs). */
	static final long WORLD = 77;
	static final int SEA = 63;

	/** Taken from the 2.5.1.6 tree on 2026-11-27 (after the merge of 2.5.1.4 and 2.5.1.5, and the review fixes): 38 estates, 6 turns and lands, 4 towns. */
	static final long[] PRINTS20 = {
		// the 38 estates at gate 0, in EstateSeats.ORDER
		916428042483942884L, 29625L, -4495624558859071297L, 28199L, 381042666939182492L, 26614L, 3545004860853320321L, 17333L,
		-684623307005058402L, 21990L, -1965445189763063555L, 31160L, 7200137840404394582L, 27762L, 5021613893562683140L, 28590L,
		3077611103700854637L, 30424L, -2637101465150965834L, 29264L, -2578859712499988407L, 14610L, 5857733238313831581L, 15941L,
		3527764972425465719L, 18276L, 6150642224986968949L, 14499L, 4252649368234775820L, 11827L, 6872822717151959828L, 12722L,
		8147950131731683224L, 18763L, 5742416631258233987L, 13232L, 1756797851077949288L, 15633L, -7670643566148050240L, 14494L,
		3877410394107448097L, 12445L, -37135364521088736L, 17648L, -6084648130724122638L, 13781L, -4148479607415667820L, 12645L,
		-3420439185709793171L, 13787L, -1499538143753387249L, 13240L, 6679450710813332358L, 14912L, 2857199010645902947L, 14322L,
		311332293541737943L, 12833L, 2227526093725448156L, 12840L, 8939901762563597267L, 16161L, -4247980049875965174L, 16186L,
		-519468816693709170L, 6537L, 1186565174135917372L, 4769L, -4769271580017668447L, 4750L, -9131023938928500240L, 5249L,
		3342150225782432621L, 4995L, -8311697732607361810L, 6148L,
		// Murong at gates 1, 2 and 3; Dugu on steep land; Ouyang with a corner under the sea; Gong at the sea's level
		4732817422625623271L, 26787L, -7760119629433693689L, 26624L, -8788994864487126289L, 26814L, 1593823368727308588L, 17556L, -1580907318588485711L, 28202L, -6577191893178844027L, 4786L,
		// the small town, the town, the city and the capital at plan 20, every seat filled
		-2514246949234910494L, 39998L, -1421759302697664728L, 150670L, 8745577527941285960L, 650836L, 2706080462098346839L, 1932521L};

	/** The rolling land three times as steep (Dugu). */
	static final IntBinaryOperator STEEP = (i, j) -> 70 + (int) Math.round(3 * (6 * Math.sin(i * 0.31) + 4 * Math.cos(j * 0.23) + 3 * Math.sin((i + j) * 0.11)));

	/** The rolling land falling into the sea at the corner of the survey's first cell (a survey reads the sea as its level plus one). */
	static IntBinaryOperator seaCorner(int n) {
		return (i, j) -> Math.max(SEA + 1, PieceProbe.ROLLING.applyAsInt(i, j) - 4 * Math.max(0, n / 2 - i - j));
	}

	/** Land at the sea's level: a third of the rolling land's rise and fall about the sea's level plus one, never under it. */
	static final IntBinaryOperator SEA_LEVEL = (i, j) -> Math.max(SEA + 1, SEA + 1 + (int) Math.round((PieceProbe.ROLLING.applyAsInt(i, j) - 70) / 3.0));

	static long seed(int i) { return 0xE57A7E00L + i * 7919L; }

	/** The survey grid's side for a seat (BlueprintSect.surveySoon over the ground half). */
	static int grid(String seat) { return 2 * EstateSeats.seat(seat).ground() / BlueprintSect.STEP + 1; }

	/** A print's digest: the cells, then the ground and zones, then every post under its key. */
	static long digest(Blueprint b) {
		long h = b.hash() * 1_000_003L ^ b.groundHash();
		for (Map.Entry<String, List<int[]>> en : new TreeMap<>(b.posts).entrySet())
			for (int[] p : en.getValue()) h = h * 1_000_003L ^ (en.getKey() + "|" + p[0] + "," + p[1] + "," + p[2]).hashCode();
		return h;
	}

	/** A town of kind k at plan 20, every seat filled as TownPrints.run18 fills them, its banners as a 2.5.1.6 world deals them. */
	static WorldData.Site town20(int k) {
		WorldData.Site s = TownPrints.town(k);
		s.planV = TownWards.ESTATES;
		s.seats = new ArrayList<>(TownPrints.fullSeats(k));
		s.looks = new ArrayList<>();
		for (String seat : s.seats) s.looks.add(seat.isEmpty() ? "" : Families.palette(seat) + ":" + com.myriadthunder.core.Banners.of(seat, WORLD));
		s.families = s.seats.size();
		return s;
	}

	/** Draw an estate on a site of the probe's (PieceProbe.estateSite, whose spec is Estates.spec(seat, seed, gate, 77, 63, "print")), check it, and add its print to into when that is not null. Returns 1 when a check fails, else 0. */
	static int estate(String seat, int i, int gate, IntBinaryOperator land, String what, List<Long> into) {
		WorldData.Site s = PieceProbe.estateSite(seat, gate, seed(i), land);
		long[] p = new long[2];
		int bad = PieceProbe.estate(s, false, b -> { p[0] = digest(b); p[1] = b.cells(); });
		if (bad > 0) System.out.println("townprints: FAIL estate " + seat + " gate " + gate + " (" + what + "): its checks failed (the lines above)");
		if (into != null) { into.add(p[0]); into.add(p[1]); }
		return bad;
	}

	/** Draw and check everything, and compare with PRINTS20 (or print them when PRINTS20 is empty). Returns the number of failures. */
	static int run() {
		List<Long> got = new ArrayList<>(), turns = new ArrayList<>();
		int failed = 0;
		List<String> order = EstateSeats.ORDER;
		// 1. the 38 estates, every seat checked at each gate side; the print taken at gate 0, and Murong's turns at gates 1 to 3
		for (int i = 0; i < order.size(); i++) for (int gate = 0; gate < 4; gate++)
			failed += estate(order.get(i), i, gate, PieceProbe.ROLLING, "rolling land", gate == 0 ? got : order.get(i).equals("murong") ? turns : null);
		// 2. the turns and the other lands
		got.addAll(turns);
		int du = order.indexOf("dugu"), ou = order.indexOf("ouyang"), go = order.indexOf("gong");
		failed += estate("dugu", du, 0, STEEP, "steep land", got);
		failed += estate("ouyang", ou, 0, seaCorner(grid("ouyang")), "a corner under the sea", got);
		failed += estate("gong", go, 0, SEA_LEVEL, "at the sea's level", got);
		// 3. the towns at plan 20
		for (int k = 0; k <= TownWards.CAPITAL; k++) { Blueprint b = Sites.draw(town20(k)); got.add(digest(b)); got.add((long) b.cells()); }
		StringBuilder sb = new StringBuilder();
		for (long g : got) sb.append(g).append("L, ");
		System.out.println("townprints: plan 20 {" + sb + "}");
		int changed = 0;
		if (PRINTS20.length == 0) System.out.println("townprints: no plan 20 prints kept yet");
		else {
			String[] names = new String[got.size() / 2];
			for (int i = 0; i < order.size(); i++) names[i] = order.get(i);
			int at = order.size();
			for (String t : new String[]{"murong gate 1", "murong gate 2", "murong gate 3", "dugu on steep land", "ouyang with a corner under the sea", "gong at the sea's level"}) names[at++] = t;
			for (String t : new String[]{"small town", "town", "city", "capital"}) names[at++] = t + " at plan 20";
			for (int i = 0; i < Math.max(got.size(), PRINTS20.length); i++) {
				Long g = i < got.size() ? got.get(i) : null;
				if (g != null && i < PRINTS20.length && g == PRINTS20[i]) continue;
				changed++;
				System.out.println("townprints: FAIL plan 20 print " + i + " (" + (i / 2 < names.length ? names[i / 2] : "?") + (i % 2 == 0 ? "" : ", cells") + ") " + g + " (was " + (i < PRINTS20.length ? PRINTS20[i] : null) + ")");
			}
		}
		System.out.println("townprints: estates (plan 20), " + got.size() + " prints, " + changed + " changed, " + failed + " checks failed");
		return changed + failed;
	}
}
