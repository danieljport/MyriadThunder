package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;

import static com.myriadthunder.core.SectLand.HOLE;
import static com.myriadthunder.core.SectLand.OUT;
import static com.myriadthunder.core.SectLand.PLAIN_H;
import static com.myriadthunder.core.SectLand.noise;
import static com.myriadthunder.core.SectLand.smooth;

/**
 * 2.4.49: the simple forms of the approved layout sheet, for the plain sects' lands of generation 2 (new worlds only).
 * Each is a landform round the heart and, where the sect is drawn on a plot, the courts on it: tiers and the middles of
 * their sectors, in the plot's frame (x east, z south, the main gate to the south; the heart of the lands at 0, 0).
 * The sheet's design places are scaled to the plot (about 285 out, as the volcano and lake sects).
 *  - Azure Thunder: a bare peak, the courts climbing its southern ridge in a straight line to the leader on the summit.
 *  - Myriad Sword: a mesa cut level in four square steps, rank by height, the leader in the middle of the top step.
 *  - Verdant Spring: a wooded ravine, the courts along its floor rising north to the leader at its head.
 *  - Wandering Wind: a windswept plateau with seven roads out from the great camp (not a plot).
 *  - Tiger-Crane: the 2.0 square in the saddle between two peaks, the Founders' Trail up the western one (not a plot).
 *  - Iron Mountain: a quarry pit, its haul road winding down round the wall to the floor where the core trains.
 *  - Profound Frost: a high cirque, a frozen lake in it crossed by a causeway to the leader's hall under the headwall.
 */
public final class SectForms {
	private SectForms() {}

	public enum Form {
		NONE, PEAK, MESA, RAVINE, PLATEAU, SADDLE, PIT, CIRQUE,
		/** Lands generation 3 (2.4.50): Soul-Reaping's stepped tomb over its catacombs. */
		MOUND,
		/** Lands generation 3 (2.4.50): Ten-Thousand Poison's misty valley, cells cut into its walls. */
		VALLEY,
		/** Lands generation 3 (2.4.50): Evergreen's hidden bowl in a ring of mountains, a winding road in through a pass. */
		BOWL,
		/** Lands generation 3 (2.4.51): the Star Palace's bare ridge, day-sleep cells in its south slope, twelve peaks behind. */
		RIDGE,
		/** Lands generation 3 (2.4.51): Vajra's hidden crater, the mandala's corners cut into its rim as cells. */
		CRATER,
		/** Lands generation 3 (2.4.51): the Eight Trigrams' basin ringed by eight hills, its courts octagons. */
		OCTAGON,
		/** Lands generation 3 (2.4.51): Taiji Sword's round tableland, its courts halved by an S. */
		TABLELAND,
		/** Lands generation 3 (2.4.52): Blood Moon's lake in a cavern, under a dome of rock with a skylight over the leader's island. */
		CAVERN,
		/** Lands generation 3 (2.4.52): the Abyssal Dragon's lake under a sea cliff to the north, its halls cut into the cliff. */
		GROTTO,
		/** Lands generation 3 (2.4.52): a fire sect's volcano (Heavenly Cauldron's, Phoenix Nirvana's), lodgings cut into its north flank; the land is generation 2's. */
		FLANK;
		/** Whether the sect is drawn on a plot whose courts the form gives (the camp and the square are drawn as they always were). */
		public boolean plot() { return this != NONE && this != PLATEAU && this != SADDLE; }
	}

	public static Form of(String sect) {
		return switch (sect == null ? "" : sect) {
			case "thunder" -> Form.PEAK;
			case "sword" -> Form.MESA;
			case "verdant" -> Form.RAVINE;
			case "wind" -> Form.PLATEAU;
			case "tigercrane" -> Form.SADDLE;
			case "ironmountain" -> Form.PIT;
			case "frost" -> Form.CIRQUE;
			default -> Form.NONE;
		};
	}

	/**
	 * The form of a land: generation 2's seven (frozen with 2.4.49, so a world made then keeps them), and from generation 3
	 * on the heavy forms of batch B as well.
	 */
	public static Form form(SectLand.Land l) {
		Form f = of(l.sect());
		if (f != Form.NONE || l.gen() < 3) return f;
		return switch (l.sect() == null ? "" : l.sect()) {
			case "soul" -> Form.MOUND;
			case "poison" -> Form.VALLEY;
			case "evergreen" -> Form.BOWL;
			case "starpalace" -> Form.RIDGE;
			case "vajra" -> Form.CRATER;
			case "bagua" -> Form.OCTAGON;
			case "taijisword" -> Form.TABLELAND;
			case "bloodmoon" -> Form.CAVERN;
			case "dragon" -> Form.GROTTO;
			case "cauldron", "phoenix" -> Form.FLANK;
			default -> Form.NONE;
		};
	}

	/** How far out a form's courts reach (the plot's room, as COURT_R). */
	public static final double COURTS = 285;

	/* ------------------------------------------------------------------ the land */

	/** † Thunder's summit (z), its height over the plain, and how far south its ridge runs. */
	static final double T_SUMMIT = -215, T_H = 125, T_FOOT = 345;
	/** † Sword's square steps (the Chebyshev distance of each from the middle), the cliff's height and each step's. */
	static final double[] M_STEPS = {285, 210, 140, 75};
	static final double M_CLIFF = 18, M_STEP = 12;
	/** † Verdant's ravine: its depth under the plain at the mouth, how much its floor rises to the head, the hills' height. */
	static final double R_DEPTH = 6, R_RISE = 16, R_HILLS = 30;
	/** † Wind's plateau: its height and how far it runs. */
	static final double W_H = 22, W_R = 380;
	/** † Tiger-Crane's two peaks: how far east and west, their height and their reach. */
	static final double S_X = 330, S_H = 95, S_R = 210;
	/** † Iron Mountain's pit: its floor and rim radii and its depth, cut into a mountain of P_MASS over the plain (so its floor stays over the sea). */
	static final double P_FLOOR = 70, P_RIM = 150, P_DEPTH = 42, P_MASS = 48;
	/** † Frost's cirque: the plateau's height, its reach, the headwall's height, the lake's middle (z), radius and depth. */
	static final double C_H = 62, C_R = 330, C_WALL = 55, C_LAKE_Z = -10, C_LAKE = 95, C_BED = 8;

	/** The height of a column of a formed land, dx dz from its heart, given the plain's own height there. */
	public static double height(SectLand.Land l, double dx, double dz, double plain) {
		double r = Math.hypot(dx, dz);
		return switch (form(l)) {
			case PEAK -> {
				double p = dz >= T_SUMMIT ? Math.pow(smooth((T_FOOT - dz) / (T_FOOT - T_SUMMIT)), 1.15) : 1 - smooth((T_SUMMIT - dz) / 170);
				double c = 1 - smooth((Math.abs(dx) - 70 - 40 * smooth((dz - T_SUMMIT) / 400)) / 190);
				yield plain + T_H * p * c * (1 + 0.05 * noise(l.seed() + 300, dx / 40, dz / 40));
			}
			case MESA -> {
				double c = Math.max(Math.abs(dx), Math.abs(dz)), s = M_CLIFF;
				for (int i = 1; i < M_STEPS.length; i++) s += M_STEP * smooth((M_STEPS[i] - c) / 4 + 0.5);
				double e = smooth((c - M_STEPS[0]) / 15);
				yield (PLAIN_H + s) * (1 - e) + plain * e;
			}
			case RAVINE -> {
				double hw = ravineHalf(l, dz);
				double floor = PLAIN_H - R_DEPTH + R_RISE * smooth((110 - dz) / 395);
				double hills = PLAIN_H + R_HILLS * (1 - smooth((r - 480) / 260));
				double in = (1 - smooth((Math.abs(dx) - hw + 8) / 45)) * (1 - smooth((-dz - 290) / 45));
				yield Math.max(SectLand.SEA + 3, hills + (floor - hills) * in + 0.6 * (plain - PLAIN_H));   // (never under the sea: the game would flood it)
			}
			case PLATEAU -> plain + W_H * (1 - smooth((r - W_R) / 220));
			case SADDLE -> {
				double h = plain;
				for (int s = -1; s <= 1; s += 2) h += S_H * Math.pow(1 - smooth(Math.hypot(dx - s * S_X, dz + 20) / S_R), 1.3) * (1 + 0.06 * noise(l.seed() + 330 + s, dx / 35, dz / 35));
				yield h;
			}
			case PIT -> {
				double top = PLAIN_H + P_MASS;
				double ring = top - P_DEPTH * spiral(Math.atan2(dz, dx));
				double h = top - P_DEPTH;
				h += (ring - h) * smooth((r - P_FLOOR) / 10);
				h += (top - h) * smooth((r - P_RIM) / 12);
				h += (plain - h) * smooth((r - 300) / 200);   // the mountain's shoulders, down to the plain
				yield h;
			}
			case CIRQUE -> {
				double g = plain + C_H * (1 - smooth((r - C_R) / 170));
				g += C_WALL * smooth((-dz - 130) / 120) * (1 - smooth((Math.abs(dx) - 230) / 90)) * (1 - smooth((r - 520) / 200));
				double d = lakeD(dx, dz), R = lakeR(l, dx, dz);
				g = Math.max(g, PLAIN_H + C_H - 40 * smooth((d - R - 20) / 40));   // the shore stands over the water's top, so the lake is held all round
				yield g + (PLAIN_H + C_H - C_BED - g) * (1 - smooth((d - R) / 6));
			}
			case MOUND -> {
				// a broad bald rise to the necropolis's level, and on it the stepped tomb, terrace on terrace
				double base = plain + U_RISE * (1 - smooth((r - 430) / 220));
				double q = U_TOMB * (1 - smooth((r - U_TOP) / (U_FOOT - U_TOP))) / U_STEP, f = q - Math.floor(q);
				yield base + U_STEP * (Math.floor(q) + smooth((f - 0.7) / 0.3));
			}
			case VALLEY -> {
				// a flat floor between walls 48 high, closed by a headwall to the north, open to the fen at the mouth
				double u = valleyIn(l, dx, dz);
				double h = PLAIN_H + V_FLOOR + V_WALL * smooth(u / 22) * (1 + 0.08 * noise(l.seed() + 410, dx / 40, dz / 40));
				double e = Math.max(smooth((u - 170) / 230), smooth((dz - 320) / 150));
				yield h * (1 - e) + plain * e;
			}
			case BOWL -> {
				// a dish round the old tree, a ring of mountains, and the pass the road winds through
				double rr = r / (1 + 0.05 * SectLand.ang(l.seed() + 430, Math.atan2(dz, dx), 4));
				double h = PLAIN_H + B_FLOOR + B_DISH * smooth((rr - 80) / 220);
				h += B_RIM * smooth((rr - B_FOOT) / (B_CREST - B_FOOT)) * (1 + 0.08 * noise(l.seed() + 450, dx / 45, dz / 45));
				double e = smooth((rr - B_CREST - 40) / 320);
				h = h * (1 - e) + plain * e;
				double d = bowlRoad(l, dx, dz);
				if (d < 30) {
					double pass = PLAIN_H + B_FLOOR + B_DISH + B_PASS * (1 - smooth(Math.abs(r - B_CREST) / 140));
					h += (Math.min(h, pass) - h) * (1 - smooth((d - 5) / 18));
				}
				yield h;
			}
			case RIDGE -> {
				double h = plain + G_H * ridgeAlong(dx) * (dz >= 0 ? 1 - smooth((dz - G_HALF) / G_FALL) : 1 - smooth((-dz - G_HALF) / 120));
				for (int k = 0; k < 12; k++) h += G_PEAK * Math.pow(1 - smooth(Math.hypot(dx - (-330 + 60 * k), dz - G_PEAKS_Z) / 30), 1.2);
				yield h;
			}
			case CRATER -> {
				double h = PLAIN_H + K_FLOOR + K_RIM * smooth((r - K_FOOT) / (K_CREST - K_FOOT)) * (1 + 0.06 * noise(l.seed() + 470, dx / 40, dz / 40));
				double e = smooth((r - K_CREST - 30) / 300);
				h = h * (1 - e) + plain * e;
				if (dz > 0 && Math.abs(dx) < 30) {   // the pass the road comes in by, from the south
					double pass = PLAIN_H + K_FLOOR + K_PASS * (1 - smooth(Math.abs(r - K_CREST) / 120));
					h += (Math.min(h, pass) - h) * (1 - smooth((Math.abs(dx) - 6) / 14));
				}
				yield h;
			}
			case OCTAGON -> {
				double hills = O_RING * (1 - smooth(Math.abs(r - O_R) / 70));
				for (int k = 0; k < 8; k++) {
					double a = (k + 0.5) * Math.PI / 4;
					hills = Math.max(hills, O_HILL * (1 - smooth(Math.hypot(dx - Math.cos(a) * O_R, dz - Math.sin(a) * O_R) / 80)) * (1 + 0.06 * noise(l.seed() + 480 + k, dx / 30, dz / 30)));
				}
				double h = PLAIN_H + O_FLOOR + hills, e = smooth((r - O_R - 90) / 250);
				yield h * (1 - e) + plain * e;
			}
			case TABLELAND -> plain + T_TABLE * (1 - smooth((r - T_R) / 25));
			case CAVERN -> {
				// the dome of rock over the dry ground; the lake's water is left open under it (the plan roofs it), and the skylight and the pass
				double k = caveRock(l, dx, dz);
				yield k <= 0 || plain < SectLand.SEA + N_WET ? plain : plain + (Math.max(plain, caveTop(l, dx, dz)) - plain) * k;
			}
			case GROTTO -> {
				double k = grottoRock(l, dx, dz);
				yield k <= 0 || plain < SectLand.SEA + N_WET ? plain : plain + (Math.max(plain, SectLand.SEA + D_TOP + 3 * noise(l.seed() + 495, dx / 40, dz / 40)) - plain) * k;
			}
			case NONE, FLANK -> plain;
		};
	}

	/** † The Star Palace's ridge (generation 3): its height, the crest's half-width, its fall to the south, its length; the twelve peaks' height and their line (z). */
	static final double G_H = 50, G_HALF = 30, G_FALL = 95, G_LEN = 330, G_PEAK = 45, G_PEAKS_Z = -105;
	static double ridgeAlong(double dx) { return 1 - smooth((Math.abs(dx) - G_LEN) / 160); }
	/** The floor of the Star Palace's day-sleep cells, cut level into the south slope (where the slope is 80 out from the crest's line). */
	static double ridgeCells(double dx) { return PLAIN_H + G_H * ridgeAlong(dx) * (1 - smooth((80 - G_HALF) / G_FALL)); }
	/** † Vajra's crater (generation 3): its floor over the plain, the rim's height, the rim's foot and crest, the pass's rise. */
	static final double K_FLOOR = 4, K_RIM = 65, K_FOOT = 300, K_CREST = 350, K_PASS = 10;
	/** † The Eight Trigrams' basin (generation 3): its floor, the ring of hills (radius, the ridge between, each hill's height). */
	static final double O_FLOOR = 3, O_R = 380, O_RING = 22, O_HILL = 55;
	/** † Taiji Sword's tableland (generation 3): its height and radius, and the S's swing either side. */
	static final double T_TABLE = 20, T_R = 330, T_S = 55;
	/** How far a column lies from Taiji Sword's S (the line between its halves), signed: south positive. */
	static double taiji(double dx, double dz) { return dz - T_S * Math.sin(dx * Math.PI / 260); }

	/** † Poison's valley (generation 3): its floor over the plain, its walls' height, its half-width, the headwall (z) and how deep its cells run into the walls. */
	static final double V_FLOOR = 2, V_WALL = 48, V_HALF = 135, V_HEAD = 250, V_CELL = 45;

	/** The valley's half-width at dz: narrower at its head, opening out past the mouth. */
	static double valleyHalf(SectLand.Land l, double dz) {
		double b = V_HALF - 35 * smooth((-dz - 120) / 100);
		if (dz > 250) b *= 1 + 0.5 * smooth((dz - 250) / 100);
		return b * (1 + 0.05 * noise(l.seed() + 400, dz / 70, 0));
	}

	/** How far a column lies into the valley's walls (under 0 on its floor). */
	static double valleyIn(SectLand.Land l, double dx, double dz) { return Math.max(Math.abs(dx) - valleyHalf(l, dz), -dz - V_HEAD); }

	/** † Evergreen's bowl (generation 3): the floor over the plain, the dish's rise to the rim, the rim's height, its foot and crest, the pass's rise. */
	static final double B_FLOOR = 3, B_DISH = 8, B_RIM = 70, B_FOOT = 300, B_CREST = 380, B_PASS = 14;
	/** † The bowl's rings (residences, core, inner; the outer beyond). */
	static final double B_HIGH = 95, B_CORE = 150, B_INNER = 215;

	/** The angle of Evergreen's road where it is r out (it turns as it climbs to the pass, never straight). */
	static double bowlRoad(SectLand.Land l, double r) { return Math.PI / 2 + 0.8 * (r - 290) / 400 + 0.06 * noise(l.seed() + 420, r / 90, 0); }

	/** How far a column lies from Evergreen's road (the road runs from the bowl's courts out past the rim), or MAX_VALUE. */
	static double bowlRoad(SectLand.Land l, double dx, double dz) {
		double r = Math.hypot(dx, dz);
		if (r < COURTS || r > 760) return Double.MAX_VALUE;
		double a = Math.atan2(dz, dx) - bowlRoad(l, r);
		a = Math.IEEEremainder(a, Math.PI * 2);
		return r * Math.abs(a);
	}

	/** † Soul-Reaping (generation 3): the rise of its plain, the tomb's height, its flat top's and foot's radii, each terrace's height. */
	static final double U_RISE = 30, U_TOMB = 40, U_TOP = 110, U_FOOT = 215, U_STEP = 5;
	/** † The catacombs' rings (residences, core, inner; the outer court beyond, on the surface) and each level's depth under the surface plain. */
	static final double U_HIGH = 75, U_CORE = 130, U_INNER = 190, U_DEPTH = 10;

	/**
	 * The floor of a column of a sunken court, under the land (2.4.50: Soul-Reaping's catacombs, deeper by rank), or NaN
	 * where the court lies open on the surface. dx dz from the heart.
	 */
	public static double sunk(SectLand.Land l, double dx, double dz) {
		Form f = form(l);
		if (f == Form.CAVERN || f == Form.GROTTO) {
			// the dry ground of the courts under the rock: its own height (the lake's land); Blood Moon's water is roofed by the plan (lid)
			if ((f == Form.CAVERN ? caveRock(l, dx, dz) : grottoRock(l, dx, dz)) < N_COVER) return Double.NaN;
			int t = SectLand.court(l, dx, dz);
			if (t < 0 || t > 3) return Double.NaN;
			double lh = lakeLand(l, dx, dz);
			return lh < SectLand.SEA + N_WET ? Double.NaN : lh;
		}
		if (f != Form.MOUND && f != Form.VALLEY && f != Form.RIDGE && f != Form.CRATER) return Double.NaN;
		int t = court(l, dx, dz);
		if (t < 0 || t > 3) return Double.NaN;
		return switch (f) {
			case VALLEY -> t >= 1 && valleyIn(l, dx, dz) > 0 ? PLAIN_H + V_FLOOR : Double.NaN;   // Poison's cells, level with the floor
			case RIDGE -> t == 2 && dz >= G_HALF && Math.abs(dx) >= 120 ? ridgeCells(dx) : Double.NaN;   // the day-sleep cells
			case CRATER -> Math.hypot(dx, dz) > K_FOOT + 2 ? PLAIN_H + K_FLOOR : Double.NaN;   // the mandala's corners, in the rim
			default -> t >= 1 ? PLAIN_H + U_RISE - U_DEPTH * t : Double.NaN;
		};
	}

	/** † Blood Moon's cavern (generation 3): the rock's top over the sea, how far out it stands whole and over what it falls to the plain, the roof's least thickness; the skylight's margin round the leader's island; the pass's half-width and how far into the courts it reaches; the land (over the sea) that the rock covers, and the share of it that makes a roof. */
	static final double N_TOP = 44, N_REACH = 315, N_FALL = 80, N_ROOF = 6, N_SKY = 10, N_PASS = 16, N_PASS_IN = 40, N_WET = 1.5, N_COVER = 0.4;

	/** † The Abyssal Dragon's cliff (generation 3): its top over the sea; it stands this far back from the lake, over this arc of the north (half, radians), out to this far past the courts. */
	static final double D_TOP = 40, D_BACK = 45, D_ARC = 0.85, D_OUT = 40;
	/** † The lodgings in a fire sect's volcano (generation 3): the band of its rim and core where they are cut into the flank (from the heart; clear of the caldera's lava), over this arc of the north (half, radians). */
	static final double F_IN = 66, F_OUT = 130, F_ARC = 0.8;

	/**
	 * 2.4.52: whether a column lies where a fire sect's lodgings are cut into its volcano's north flank (Heavenly Cauldron,
	 * Phoenix Nirvana, generation 3): the plan leaves the mountain's rock over the buildings there, close on their roofs.
	 */
	public static boolean flank(SectLand.Land l, double dx, double dz) {
		if (form(l) != Form.FLANK) return false;
		double d = Math.hypot(dx, dz), a = Math.abs(Math.IEEEremainder(Math.atan2(dz, dx) + Math.PI / 2, Math.PI * 2));
		return d >= F_IN && d <= F_OUT && a <= F_ARC;
	}

	/** How much of the Dragon's cliff stands over a column (0 to 1). */
	static double grottoRock(SectLand.Land l, double dx, double dz) {
		double r = Math.hypot(dx, dz), th = Math.atan2(dz, dx), a = Math.abs(Math.IEEEremainder(th + Math.PI / 2, Math.PI * 2));
		double R = l.lake() * (1 + 0.18 * SectLand.ang(l.seed() + 2, th, 8));   // (the lake's shore, as SectLand.lake)
		return (1 - smooth((a - D_ARC) / 0.2)) * smooth((r - R - D_BACK) / 12) * (1 - smooth((r - COURTS - D_OUT) / 60));
	}

	/** The top of Blood Moon's dome of rock. */
	static double caveTop(SectLand.Land l, double dx, double dz) { return SectLand.SEA + N_TOP + 3 * noise(l.seed() + 490, dx / 50, dz / 50); }

	/** How much of the cavern's rock stands over a column (0 to 1): all of it over the courts, falling away outside them, none in the skylight or in the pass from the south. */
	static double caveRock(SectLand.Land l, double dx, double dz) {
		double r = Math.hypot(dx, dz), th = Math.atan2(dz, dx);
		if (r < SectLand.isleR(l, th) + N_SKY) return 0;
		double k = 1 - smooth((r - N_REACH * (1 + 0.04 * SectLand.ang(l.seed() + 491, th, 6))) / N_FALL);
		if (dz > COURTS - N_PASS_IN - 10) k *= 1 - smooth((dz - COURTS + N_PASS_IN + 10) / 10) * (1 - smooth((Math.abs(dx) - N_PASS) / 8));
		return k;
	}

	/** The lake's own land at a column of Blood Moon's (what lies under the dome). */
	static double lakeLand(SectLand.Land l, double dx, double dz) { return SectLand.lake(l, l.x() + dx, l.z() + dz, Math.hypot(dx, dz), Math.atan2(dz, dx)); }

	/**
	 * 2.4.52: the height (world) up to which the plan cuts a column of Blood Moon's courts under the rock: high over the
	 * shore by the water (a hall of rock over the lake), lower out to the walls; NaN in any other column.
	 */
	public static double vault(SectLand.Land l, double dx, double dz) {
		if (form(l) != Form.CAVERN) return Double.NaN;
		double f = sunk(l, dx, dz);
		if (Double.isNaN(f)) return Double.NaN;
		double under = caveTop(l, dx, dz) - N_ROOF - 2 * Math.abs(noise(l.seed() + 492, dx / 9, dz / 9)), low = f + 12;
		return Math.min(under, low + Math.max(0, under - low) * (1 - smooth((Math.hypot(dx, dz) - l.lake() - 50) / 100)));
	}

	/**
	 * 2.4.52: the plan's roof over Blood Moon's lake, {underside, top} (world), or null: over the water and its banks
	 * under the dome, not in the skylight or the pass. The top meets the dome's.
	 */
	public static double[] lid(SectLand.Land l, double dx, double dz) {
		if (form(l) != Form.CAVERN || caveRock(l, dx, dz) < N_COVER || lakeLand(l, dx, dz) >= SectLand.SEA + N_WET) return null;
		double top = caveTop(l, dx, dz);
		return new double[]{top - N_ROOF - 2 * Math.abs(noise(l.seed() + 492, dx / 9, dz / 9)), top};
	}

	/** Whether a column of a sect's courts lies under the land, roofed by its rock. */
	public static boolean covered(SectLand.Land l, double dx, double dz) { return !Double.isNaN(sunk(l, dx, dz)); }

	/** The ravine's half-width at dz: wider to the south, narrowing to a mouth beyond the courts. */
	static double ravineHalf(SectLand.Land l, double dz) {
		double base = 125 + 25 * smooth((dz + 285) / 570);
		if (dz > 285) base *= 1 - 0.7 * smooth((dz - 285) / 60);
		return base * (1 + 0.06 * noise(l.seed() + 320, dz / 70, 0));
	}

	/** The haul road's share of the pit's depth by angle: down from the rim (0, east) round to the floor, then back up the wall where it began. */
	static double spiral(double th) {
		double u = ((th % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2) / (Math.PI * 2);
		return u < 0.94 ? u / 0.94 : 1 - (u - 0.94) / 0.06;
	}

	static double lakeD(double dx, double dz) { return Math.hypot(dx, dz - C_LAKE_Z); }
	static double lakeR(SectLand.Land l, double dx, double dz) { return C_LAKE * (1 + 0.06 * SectLand.ang(l.seed() + 340, Math.atan2(dz - C_LAKE_Z, dx), 5)); }

	/** How far a column lies outside the edge of Frost's lake (under 0 within it), or MAX_VALUE in any other land. */
	public static double lakeEdge(SectLand.Land l, double x, double z) {
		if (form(l) != Form.CIRQUE) return Double.MAX_VALUE;
		double dx = x - l.x(), dz = z - l.z();
		return lakeD(dx, dz) - lakeR(l, dx, dz);
	}

	/** Whether a column is Frost's lake (its water's top is lakeTop). */
	public static boolean lake(SectLand.Land l, double x, double z) {
		if (form(l) != Form.CIRQUE) return false;
		double dx = x - l.x(), dz = z - l.z();
		return lakeD(dx, dz) < lakeR(l, dx, dz);
	}

	/** The top of Frost's lake (ice), a block under the plateau's ground. */
	public static int lakeTop(SectLand.Land l) { return (int) Math.round(PLAIN_H + C_H) - 1; }

	/** The lowest a plan may set a column's ground (a block over the lake's ice within 6 of it), or MIN_VALUE. */
	public static int floor(SectLand.Land l, double x, double z) {
		if (form(l) != Form.CIRQUE) return Integer.MIN_VALUE;
		double dx = x - l.x(), dz = z - l.z();
		return lakeD(dx, dz) < lakeR(l, dx, dz) + 6 ? lakeTop(l) + 1 : Integer.MIN_VALUE;
	}

	/* ------------------------------------------------------------------ roads and trails the land is dressed with */

	/** † Wind's roads: seven of them, from the camp out to the foot of the lands' edge. */
	public static final int ROADS = 7;

	/** The angle of each of Wind's roads. */
	public static double road(SectLand.Land l, int k) { return k * Math.PI * 2 / ROADS + 0.6 * (SectLand.hash(l.seed() + 350, 0, 0) + 1); }

	/** The angle of Wind's road k where it is r out from the heart (each winds a little). */
	public static double road(SectLand.Land l, int k, double r) { return road(l, k) + 0.05 * noise(l.seed() + 360 + k, r / 120, 0); }

	/** The Founders' Trail: from the north end of Tiger-Crane's square up the western peak (dx, dz pairs). */
	static final double[] TRAIL = {0, -172, -90, -200, -165, -150, -225, -112, -280, -62, -330, -20};

	/** Whether a column is a road or trail of its sect's form: 1 a road (Wind's), 2 the Founders' Trail, 0 neither. */
	public static int path(SectLand.Land l, double x, double z) {
		Form f = form(l);
		double dx = x - l.x(), dz = z - l.z();
		if (f == Form.PLATEAU) {
			double r = Math.hypot(dx, dz);
			if (r < 52 || r > SectLand.ring(l, Math.atan2(dz, dx)) - 150) return 0;
			for (int k = 0; k < ROADS; k++) {
				double a = road(l, k, r);
				if (Math.abs(-dx * Math.sin(a) + dz * Math.cos(a)) < 1.6 && dx * Math.cos(a) + dz * Math.sin(a) > 0) return 1;
			}
			return 0;
		}
		if (f == Form.CRATER || f == Form.RIDGE) {   // Vajra's straight road in by its pass; the Star Palace's meridian, north and south
			double r = Math.hypot(dx, dz);
			return Math.abs(dx) < 1.6 && (dz > 0 || f == Form.RIDGE) && r > COURTS + 10 && r < SectLand.ring(l, Math.atan2(dz, dx)) - 150 ? 1 : 0;
		}
		if (f == Form.BOWL) return bowlRoad(l, dx, dz) < 1.6 && Math.hypot(dx, dz) < SectLand.ring(l, Math.atan2(dz, dx)) - 150 ? 1 : 0;
		if (f == Form.SADDLE) {
			for (int i = 0; i + 3 < TRAIL.length; i += 2) if (seg(dx, dz, TRAIL[i], TRAIL[i + 1], TRAIL[i + 2], TRAIL[i + 3]) < 1.3) return 2;
		}
		return 0;
	}

	static double seg(double px, double pz, double ax, double az, double bx, double bz) {
		double vx = bx - ax, vz = bz - az, t = Math.max(0, Math.min(1, ((px - ax) * vx + (pz - az) * vz) / (vx * vx + vz * vz)));
		return Math.hypot(px - ax - t * vx, pz - az - t * vz);
	}

	/* ------------------------------------------------------------------ the courts */

	/** The tier of a column of a formed sect's courts (0 outer to 3 the residences), or HOLE or OUT; codes as SectLand.court. */
	public static int court(SectLand.Land l, double dx, double dz) {
		double r = Math.hypot(dx, dz);
		switch (form(l)) {
			case PEAK -> {
				// a straight band up the ridge, each tier narrower and higher than the one below it
				if (dz > 290 || dz < -275) return OUT;
				double w = (dz > 120 ? 250 : dz > -10 ? 190 : dz > -130 ? 140 : 110) * (1 + 0.025 * noise(l.seed() + 310, dz / 60, 0));
				if (Math.abs(dx) > w) return OUT;
				return dz > 120 ? 0 : dz > -10 ? 1 : dz > -130 ? 2 : 3;
			}
			case MESA -> {
				double c = Math.max(Math.abs(dx), Math.abs(dz));
				return c > M_STEPS[0] - 3 ? OUT : c > M_STEPS[1] ? 0 : c > M_STEPS[2] ? 1 : c > M_STEPS[3] ? 2 : 3;
			}
			case RAVINE -> {
				if (dz > 285 || dz < -285 || Math.abs(dx) > ravineHalf(l, dz) - 6) return OUT;
				return dz > 110 ? 0 : dz > -70 ? 1 : dz > -180 ? 2 : 3;
			}
			case PIT -> {
				if (r > COURTS * (1 + 0.04 * SectLand.ang(l.seed() + 370, Math.atan2(dz, dx), 5))) return OUT;
				// the floor is the core; on the north rim the residences, nested in a wedge of the core (the wall below them, cut
				// down to the floor) and one of the inner sect, so that every way to the leader passes each court in turn
				double na = Math.toDegrees(Math.atan2(Math.abs(dx), -dz));
				if (r < P_FLOOR - 4) return 2;
				if (na < 32 && r >= P_RIM) return 3;
				if (na < 42) return 2;
				return r < P_RIM || na < 52 ? 1 : 0;
			}
			case CIRQUE -> {
				if (r > COURTS * (1 + 0.03 * SectLand.ang(l.seed() + 380, Math.atan2(dz, dx), 5))) return OUT;
				if (lakeD(dx, dz) < lakeR(l, dx, dz)) return Math.abs(dx) <= SectLand.SPAN ? 1 : HOLE;   // the causeway over the ice
				if (dz > 95) return 0;
				if (dz > -120) return 1;
				return Math.abs(dx) < 100 && dz < -140 && dz > -245 ? 3 : 2;   // the residences inside a band of the core
			}
			case MOUND -> {
				if (r > COURTS * (1 + 0.03 * SectLand.ang(l.seed() + 390, Math.atan2(dz, dx), 5))) return OUT;
				return r < U_HIGH ? 3 : r < U_CORE ? 2 : r < U_INNER ? 1 : 0;
			}
			case VALLEY -> {
				// on the floor the courts run up the valley; the core's cells in both walls, the residences' in the headwall
				if (dz > 285 || dz < -285) return OUT;
				double u = valleyIn(l, dx, dz);
				if (u > V_CELL) return OUT;
				if (u > -6) {
					if (dz < -235) return Math.abs(dx) < 95 ? 3 : 2;
					return dz < 60 ? 2 : OUT;
				}
				return dz < -205 ? 3 : dz < -100 ? 2 : dz < 150 ? 1 : 0;
			}
			case BOWL -> {
				if (r > COURTS * (1 + 0.04 * SectLand.ang(l.seed() + 440, Math.atan2(dz, dx), 5))) return OUT;
				return r < B_HIGH ? 3 : r < B_CORE ? 2 : r < B_INNER ? 1 : 0;
			}
			case RIDGE -> {
				// the residences along the crest; the core either side of it (its cells in the south slope); the inner and outer down the south
				if (r > COURTS * (1 + 0.03 * SectLand.ang(l.seed() + 490, Math.atan2(dz, dx), 5))) return OUT;
				if (Math.abs(dz) < G_HALF) return 3;
				if (dz < 0) return dz > -75 ? 2 : OUT;
				return dz < 80 ? 2 : dz < 150 ? 1 : 0;
			}
			case CRATER -> {
				// the mandala: squares round the stupa
				double c = Math.max(Math.abs(dx), Math.abs(dz));
				return c > 280 ? OUT : c < 80 ? 3 : c < 140 ? 2 : c < 210 ? 1 : 0;
			}
			case OCTAGON -> {
				double o = Math.max(Math.max(Math.abs(dx), Math.abs(dz)), (Math.abs(dx) + Math.abs(dz)) / Math.sqrt(2));
				return o > 280 ? OUT : o < 75 ? 3 : o < 140 ? 2 : o < 210 ? 1 : 0;
			}
			case TABLELAND -> {
				// two halves, north and south of the S, each its outer, inner and core towards the S; the residences along it
				if (r > COURTS * (1 + 0.03 * SectLand.ang(l.seed() + 500, Math.atan2(dz, dx), 5))) return OUT;
				double a = Math.abs(taiji(dx, dz));
				return a < 55 ? (Math.abs(dx) < 155 ? 3 : 2) : a < 115 ? 2 : a < 185 ? 1 : 0;   // the S's two tails are the core's, so the way in crosses each court once
			}
			default -> { return OUT; }
		}
	}

	/** Where the sectors of a formed sect's courts are centred: {x, z, tier, role} with role 1 the leader, 2 an elder's peak. */
	public static List<double[]> seeds(SectLand.Land l) {
		List<double[]> o = new ArrayList<>();
		switch (form(l)) {
			case PEAK -> {
				// the spine (the Judgment Stair runs through a sector of every tier on the ridge's line)
				add(o, 0, 0, 255, 0, 180); add(o, 0, -125, 255, 125, 255, -125, 180, 125, 180, -210, 215, 210, 215);
				add(o, 1, 0, 85, 0, 25, -100, 85, 100, 85, -100, 25, 100, 25);
				add(o, 2, 0, -70, -80, -40, 80, -40, -80, -100, 80, -100);
				o.add(new double[]{0, -215, 3, 1});
				peaks(o, -75, -160, 75, -160, -75, -245, 75, -245, 0, -265);
				add(o, 3, -40, -150, 40, -150);
			}
			case MESA -> {
				double a = 248;
				add(o, 0, -a, -a, a, -a, -a, a, a, a, -150, a, 0, a, 150, a, -150, -a, 0, -a, 150, -a, -a, -110, -a, 110, a, -110, a, 110);
				double b = 175;
				add(o, 1, -b, -b, b, -b, -b, b, b, b, 0, b, 0, -b, -b, 0, b, 0);
				double c = 108;
				add(o, 2, 0, c, 0, -c, -c, 0, c, 0, -c, -c, c, -c, -c, c, c, c);
				o.add(new double[]{0, 0, 3, 1});
				peaks(o, -50, -50, 50, -50, -50, 50, 50, 50, 0, -60);
			}
			case RAVINE -> {
				add(o, 0, -60, 250, 60, 250, -60, 170, 60, 170, 0, 210);
				add(o, 1, -60, 70, 60, 70, -60, -20, 60, -20, 0, 25);
				add(o, 2, 0, -125, -80, -100, 80, -100, -80, -155, 80, -155);
				o.add(new double[]{15, -240, 3, 1});
				peaks(o, -90, -200, 90, -200, -95, -262, 95, -262, -40, -272);
				add(o, 3, 0, -196);
			}
			case PIT -> {
				add(o, 2, 0, 0, -40, 15, 40, 15, 0, -42, 0, -110, -120, -160, 120, -160);
				for (int k = 0; k < 8; k++) { double a = (k + 0.5) * Math.PI / 4; o.add(new double[]{Math.cos(a) * 110, Math.sin(a) * 110, k == 5 || k == 6 ? 2 : 1, 0}); }
				add(o, 1, -161, -150, 161, -150);
				for (int k = 0; k < 12; k++) {
					double a = k * Math.PI / 6, x = Math.cos(a) * 215, z = Math.sin(a) * 215;
					if (z < 0 && Math.toDegrees(Math.atan2(Math.abs(x), -z)) < 52) continue;
					o.add(new double[]{x, z, 0, 0});
				}
				o.add(new double[]{0, -225, 3, 1});
				peaks(o, -85, -175, 85, -175, -75, -250, 75, -250, 0, -262);
				add(o, 3, 0, -165);
			}
			case CIRQUE -> {
				add(o, 0, 0, 240, -110, 215, 110, 215, -200, 150, 200, 150, 0, 150);
				add(o, 1, 0, C_LAKE_Z, -150, 60, 150, 60, -150, -70, 150, -70, -230, 0, 230, 0);
				add(o, 2, -200, -170, 200, -170, -130, -230, 130, -230, 0, -260, 0, -130);
				o.add(new double[]{0, -175, 3, 1});
				peaks(o, -70, -160, 70, -160, -75, -215, 75, -215, 0, -228);
				add(o, 3, 0, -200);
			}
			case MOUND -> {
				o.add(new double[]{0, 0, 3, 1});
				for (int k = 0; k < SectLand.PEAKS; k++) { double a = Math.PI / 2 + (k + 0.5) * Math.PI * 2 / SectLand.PEAKS; o.add(new double[]{Math.cos(a) * 52, Math.sin(a) * 52, 3, 2}); }
				ring(o, 2, 103, 8, 0.5);
				ring(o, 1, 160, 10, 0);
				ring(o, 0, 215, 12, 0.5);
				ring(o, 0, 262, 16, 0);
			}
			case VALLEY -> {
				add(o, 0, -70, 250, 70, 250, 0, 200, -95, 185, 95, 185);
				add(o, 1, 0, 100, -85, 100, 85, 100, -85, 10, 85, 10, 0, 20, -60, -65, 60, -65);
				add(o, 2, 0, -150, -65, -150, 65, -150);
				for (double dz : new double[]{-180, -110, -40, 30}) { double x = valleyHalf(l, dz) + 22; add(o, 2, -x, dz, x, dz); }
				o.add(new double[]{0, -222, 3, 1});
				peaks(o, -62, -268, 62, -268, 0, -272, -72, -222, 72, -222);
			}
			case BOWL -> {
				o.add(new double[]{0, 0, 3, 1});
				for (int k = 0; k < SectLand.PEAKS; k++) { double a = Math.PI / 2 + (k + 0.5) * Math.PI * 2 / SectLand.PEAKS; o.add(new double[]{Math.cos(a) * 62, Math.sin(a) * 62, 3, 2}); }
				ring(o, 2, 122, 8, 0.5);
				ring(o, 1, 183, 10, 0);
				ring(o, 0, 252, 14, 0.5);
			}
			case RIDGE -> {
				o.add(new double[]{0, 0, 3, 1});
				peaks(o, -170, 0, -85, 0, 85, 0, 170, 0, 250, 0);
				add(o, 2, 0, 55, -65, 55, 65, 55, -165, 55, 165, 55, -235, 52, 235, 52, 0, -50, -100, -50, 100, -50, -200, -50, 200, -50);
				for (int x = -240; x <= 240; x += 80) add(o, 1, x, 115);
				add(o, 0, -180, 200, -90, 200, 0, 200, 90, 200, 180, 200, -100, 260, 0, 260, 100, 260);
			}
			case CRATER -> {
				o.add(new double[]{0, -45, 3, 1});
				peaks(o, -50, -50, 50, -50, -50, 40, 50, 40, 0, 55);
				add(o, 2, 110, 0, -110, 0, 0, 110, 0, -110, 110, 110, -110, 110, 110, -110, -110, -110);
				square(o, 1, 175, 2);
				square(o, 0, 245, 3);
			}
			case OCTAGON -> {
				o.add(new double[]{0, 0, 3, 1});
				for (int k = 0; k < SectLand.PEAKS; k++) { double a = Math.PI / 2 + (k + 0.5) * Math.PI * 2 / SectLand.PEAKS; o.add(new double[]{Math.cos(a) * 50, Math.sin(a) * 50, 3, 2}); }
				ring(o, 2, 108, 8, 0.5);
				ring(o, 1, 178, 16, 0);
				ring(o, 0, 247, 16, 0);
			}
			case TABLELAND -> {
				o.add(new double[]{0, 18, 3, 1});   // on the south side of the S, where the way in from the gate meets the residences
				for (double x : new double[]{-130, -65, 65, 130}) o.add(new double[]{x, T_S * Math.sin(x * Math.PI / 260) + (x < 0 ? 20 : -20), 3, 2});
				o.add(new double[]{0, -32, 3, 2});
				for (int s = -1; s <= 1; s += 2) {
					for (double x : new double[]{-200, -100, 0, 100, 200}) add(o, 2, x, T_S * Math.sin(x * Math.PI / 260) + s * 85);
					add(o, 2, s * 215, T_S * Math.sin(s * 215 * Math.PI / 260));
					for (double x : new double[]{-180, -90, 0, 90, 180}) add(o, 1, x, T_S * Math.sin(x * Math.PI / 260) + s * 150);
					add(o, 0, 0, s * 240, s * -90, s * 250, s * 90, s * 240, s * -170, s * 200);
				}
			}
			default -> { }
		}
		return o;
	}

	private static void ring(List<double[]> o, int tier, double r, int n, double off) {
		for (int k = 0; k < n; k++) { double a = (k + off) * Math.PI * 2 / n; o.add(new double[]{Math.cos(a) * r, Math.sin(a) * r, tier, 0}); }
	}
	/** Seeds round a square of half-side c: n between the corners on each side, and the corners. */
	private static void square(List<double[]> o, int tier, double c, int n) {
		for (int i = -n; i <= n; i++) {
			double v = c * i / n;
			add(o, tier, v, c, v, -c);
			if (i != -n && i != n) add(o, tier, c, v, -c, v);
		}
	}
	private static void add(List<double[]> o, int tier, double... xz) { for (int i = 0; i + 1 < xz.length; i += 2) o.add(new double[]{xz[i], xz[i + 1], tier, 0}); }
	private static void peaks(List<double[]> o, double... xz) { for (int i = 0; i + 1 < xz.length; i += 2) o.add(new double[]{xz[i], xz[i + 1], 3, 2}); }

	/* ------------------------------------------------------------------ checks */

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		for (String sect : new String[]{"thunder", "sword", "verdant", "ironmountain", "frost"}) {
			SectLand.Land l = new SectLand.Land(SectLand.Kind.PLAIN, sect, 0, 0, 0, 1234 + sect.hashCode(), List.of(), SectLand.edgeOf(sect));
			int[] n = new int[4];
			int holes = 0;
			for (int z = -300; z <= 300; z += 3) for (int x = -300; x <= 300; x += 3) { int t = court(l, x, z); if (t >= 0) n[t & 3]++; else if (t == HOLE) holes++; }
			List<double[]> sd = seeds(l);
			int wrong = 0, leaders = 0, peaks = 0;
			for (double[] s : sd) {
				int t = court(l, s[0], s[1]);
				if (t < 0 || (t & 3) != (int) s[2]) wrong++;
				if (s[3] == 1) leaders++;
				if (s[3] == 2) peaks++;
			}
			check.accept(n[0] > 2000 && n[1] > 1000 && n[2] > 600 && n[3] > 600, sect + "'s courts have every tier (" + n[0] + " " + n[1] + " " + n[2] + " " + n[3] + ")");
			check.accept(wrong == 0 && leaders == 1 && peaks == SectLand.PEAKS, sect + "'s sectors start in their own tiers, one leader and " + SectLand.PEAKS + " elders' peaks (" + wrong + " wrong)");
			// the courts climb: the residences stand higher than the outer court (the pit the other way: its core is its floor)
			double out = 0, high = 0; int no = 0, nh = 0;
			for (int z = -300; z <= 300; z += 6) for (int x = -300; x <= 300; x += 6) {
				int t = court(l, x, z);
				if (t < 0) continue;
				double h = height(l, x, z, PLAIN_H);
				if ((t & 3) == 0) { out += h; no++; }
				if ((t & 3) == 3) { high += h; nh++; }
			}
			check.accept(high / nh > out / no + (sect.equals("ironmountain") || sect.equals("verdant") ? -1 : 15), sect + "'s residences stand above its outer court (" + Math.round(high / nh) + " over " + Math.round(out / no) + ")");
		}
		SectLand.Land frost = new SectLand.Land(SectLand.Kind.PLAIN, "frost", 0, 0, 0, 77, List.of(), SectLand.Edge.HIGH);
		check.accept(lake(frost, 0, C_LAKE_Z) && height(frost, 0, C_LAKE_Z, PLAIN_H) < lakeTop(frost) - 4 && height(frost, 0, 200, PLAIN_H) > lakeTop(frost) && court(frost, 0, C_LAKE_Z) == 1 && court(frost, 40, C_LAKE_Z) == HOLE,
			"Frost's lake lies in its cirque under its ice, crossed by the causeway");
		SectLand.Land pit = new SectLand.Land(SectLand.Kind.PLAIN, "ironmountain", 0, 0, 0, 5, List.of(), SectLand.Edge.HILLS);
		check.accept(height(pit, 0, 0, PLAIN_H) < PLAIN_H + P_MASS - 40 && height(pit, 0, 0, PLAIN_H) > SectLand.SEA + 5 && height(pit, 110, 1, PLAIN_H) > height(pit, 0, 110, PLAIN_H) && height(pit, 0, 110, PLAIN_H) > height(pit, -110, 0, PLAIN_H), "Iron Mountain's haul road winds down round its pit");
		SectLand.Land wind = new SectLand.Land(SectLand.Kind.PLAIN, "wind", 0, 0, 0, 9, List.of(), SectLand.Edge.NONE), tiger = new SectLand.Land(SectLand.Kind.PLAIN, "tigercrane", 0, 0, 0, 11, List.of(), SectLand.Edge.HILLS);
		int roads = 0;
		for (int k = 0; k < ROADS; k++) { double a = road(wind, k, 400); if (path(wind, Math.cos(a) * 400, Math.sin(a) * 400) == 1) roads++; }
		check.accept(roads == ROADS && path(tiger, -225, -112) == 2 && path(tiger, 0, 0) == 0, "Wind's seven roads and the Founders' Trail");
		// generation 3 (2.4.50): Soul-Reaping's catacombs, deeper by rank, under its tomb; generation 2 keeps its plain
		SectLand.Land soul = new SectLand.Land(SectLand.Kind.PLAIN, "soul", 0, 0, 0, 13, List.of(), SectLand.Edge.NONE, 3), soul2 = soul.gen(2);
		int[] m = new int[4]; int wrongU = 0, leadU = 0, peaksU = 0;
		for (int z = -300; z <= 300; z += 3) for (int x = -300; x <= 300; x += 3) { int t = court(soul, x, z); if (t >= 0) m[t & 3]++; }
		for (double[] sd : seeds(soul)) { int t = court(soul, sd[0], sd[1]); if (t < 0 || (t & 3) != (int) sd[2]) wrongU++; if (sd[3] == 1) leadU++; if (sd[3] == 2) peaksU++; }
		check.accept(form(soul) == Form.MOUND && form(soul2) == Form.NONE && form(new SectLand.Land(SectLand.Kind.PLAIN, "thunder", 0, 0, 0, 13, List.of(), SectLand.Edge.NONE, 3)) == Form.PEAK,
			"Soul-Reaping's tomb comes with lands generation 3 only; the seven forms stay");
		check.accept(m[0] > 2000 && m[1] > 1000 && m[2] > 600 && m[3] > 400 && wrongU == 0 && leadU == 1 && peaksU == SectLand.PEAKS, "Soul-Reaping's catacombs have every court, each sector in its own (" + m[0] + " " + m[1] + " " + m[2] + " " + m[3] + ", " + wrongU + " wrong)");
		check.accept(!covered(soul, 0, 250) && sunk(soul, 160, 0) > sunk(soul, 100, 0) && sunk(soul, 100, 0) > sunk(soul, 0, 0) && sunk(soul, 0, 0) > SectLand.SEA + 3,
			"the catacombs lie deeper by rank, the outer court on the surface, the deepest over the sea");
		check.accept(height(soul, 0, 0, PLAIN_H) > sunk(soul, 0, 0) + 45 && height(soul, 100, 0, PLAIN_H) > sunk(soul, 100, 0) + 40 && height(soul, 150, 0, PLAIN_H) > sunk(soul, 150, 0) + 25,
			"the tomb stands well over every level of the catacombs");
		// generation 3: Poison's valley with cells in its walls, Evergreen's bowl with its road through the pass
		for (String sect : new String[]{"poison", "evergreen", "starpalace", "vajra", "bagua", "taijisword"}) {
			SectLand.Land g3 = new SectLand.Land(SectLand.Kind.PLAIN, sect, 0, 0, 0, 17 + sect.length(), List.of(), SectLand.edgeOf(sect), 3);
			int[] c = new int[4]; int wrongG = 0, leadG = 0, peaksG = 0;
			for (int z = -300; z <= 300; z += 3) for (int x = -300; x <= 300; x += 3) { int t = court(g3, x, z); if (t >= 0) c[t & 3]++; }
			for (double[] sd : seeds(g3)) { int t = court(g3, sd[0], sd[1]); if (t < 0 || (t & 3) != (int) sd[2]) wrongG++; if (sd[3] == 1) leadG++; if (sd[3] == 2) peaksG++; }
			check.accept(form(g3.gen(2)) == Form.NONE && c[0] > 2000 && c[1] > 1000 && c[2] > 600 && c[3] > 400 && wrongG == 0 && leadG == 1 && peaksG == SectLand.PEAKS,
				sect + "'s form (generation 3 only) has every court, each sector in its own (" + c[0] + " " + c[1] + " " + c[2] + " " + c[3] + ", " + wrongG + " wrong)");
		}
		SectLand.Land poison = new SectLand.Land(SectLand.Kind.PLAIN, "poison", 0, 0, 0, 21, List.of(), SectLand.Edge.NONE, 3);
		double cellX = valleyHalf(poison, -40) + 22;
		check.accept(!covered(poison, 0, 0) && covered(poison, cellX, -40) && covered(poison, -cellX, -40) && court(poison, cellX, -40) == 2 && covered(poison, 0, -265) && court(poison, 0, -265) == 3
			&& height(poison, cellX, -40, PLAIN_H) > sunk(poison, cellX, -40) + 30 && sunk(poison, cellX, -40) > SectLand.SEA + 3 && Math.abs(height(poison, 0, 0, PLAIN_H) - sunk(poison, cellX, -40)) < 1,
			"Poison's core lies in cells in both walls, its residences in the headwall, level with the valley floor");
		SectLand.Land ever = new SectLand.Land(SectLand.Kind.PLAIN, "evergreen", 0, 0, 0, 23, List.of(), SectLand.Edge.NONE, 3);
		double a = bowlRoad(ever, B_CREST), rc = height(ever, Math.cos(a) * B_CREST, Math.sin(a) * B_CREST, PLAIN_H);
		double rim = height(ever, Math.cos(a + 0.6) * B_CREST, Math.sin(a + 0.6) * B_CREST, PLAIN_H);
		check.accept(rim > PLAIN_H + 55 && rc < PLAIN_H + B_FLOOR + B_DISH + B_PASS + 2 && path(ever, Math.cos(a) * B_CREST, Math.sin(a) * B_CREST) == 1 && height(ever, 0, 0, PLAIN_H) < PLAIN_H + 6,
			"Evergreen's bowl lies in a ring of mountains 55 or more high, its road through a pass (" + Math.round(rim) + ", pass " + Math.round(rc) + ")");
		SectLand.Land star = new SectLand.Land(SectLand.Kind.PLAIN, "starpalace", 0, 0, 0, 25, List.of(), SectLand.Edge.NONE, 3);
		check.accept(covered(star, 200, 50) && !covered(star, 0, 50) && court(star, 200, 50) == 2 && height(star, 0, 0, PLAIN_H) > PLAIN_H + G_H - 2 && height(star, 200, 45, PLAIN_H) > sunk(star, 200, 45) + 14
			&& path(star, 0.5, -400) == 1 && path(star, 0.5, 400) == 1, "the Star Palace's ridge, its day-sleep cells in the south slope and its meridian");
		SectLand.Land vajra = new SectLand.Land(SectLand.Kind.PLAIN, "vajra", 0, 0, 0, 27, List.of(), SectLand.Edge.NONE, 3);
		check.accept(covered(vajra, 260, 260) && court(vajra, 260, 260) == 0 && !covered(vajra, 0, 270) && height(vajra, 260, 260, PLAIN_H) > sunk(vajra, 260, 260) + 50
			&& height(vajra, 300, 200, PLAIN_H) > PLAIN_H + 60 && height(vajra, 0, K_CREST, PLAIN_H) < PLAIN_H + K_FLOOR + K_PASS + 2 && path(vajra, 0.5, 450) == 1,
			"Vajra's mandala in its crater, the corners cut into the rim, a pass in from the south");
		SectLand.Land bagua = new SectLand.Land(SectLand.Kind.PLAIN, "bagua", 0, 0, 0, 29, List.of(), SectLand.Edge.NONE, 3);
		int hillsUp = 0;
		for (int k = 0; k < 8; k++) { double ah = (k + 0.5) * Math.PI / 4; if (height(bagua, Math.cos(ah) * O_R, Math.sin(ah) * O_R, PLAIN_H) > PLAIN_H + 50) hillsUp++; }
		check.accept(hillsUp == 8 && height(bagua, 0, O_R, PLAIN_H) < PLAIN_H + O_FLOOR + O_RING + 3 && court(bagua, 270, 0) == 0 && court(bagua, 200, 200) == OUT,
			"the Eight Trigrams' octagon in a ring of eight hills, open between them");
		SectLand.Land taiji = new SectLand.Land(SectLand.Kind.PLAIN, "taijisword", 0, 0, 0, 31, List.of(), SectLand.Edge.NONE, 3);
		int asym = 0;
		for (int z = -240; z <= 240; z += 20) for (int x = -240; x <= 240; x += 20) if (Math.hypot(x, z) < 260 && court(taiji, x, z) != court(taiji, -x, -z)) asym++;
		check.accept(asym == 0 && court(taiji, 0, 260) == 0 && court(taiji, 0, -260) == 0 && court(taiji, 0, 0) == 3 && height(taiji, 0, 0, PLAIN_H) > PLAIN_H + T_TABLE - 1,
			"Taiji Sword's tableland, its halves point for point alike (" + asym + " differ)");
		check.accept(height(tiger, -330, -20, PLAIN_H) > PLAIN_H + 80 && Math.abs(height(tiger, 0, 0, PLAIN_H) - PLAIN_H) < 3, "Tiger-Crane's square lies in a saddle between two peaks");
		// 2.4.52: Blood Moon's cavern
		SectLand.Land blood = new SectLand.Land(SectLand.Kind.WATER, "bloodmoon", 0, 0, SectLand.LAKE_R, 33, List.of(), SectLand.Edge.CHANCE, 3), blood2 = blood.gen(2);
		int lids = 0, dry = 0, roofed = 0, raisedWet = 0, thin = 0;
		for (int z = -280; z <= 280; z += 8) for (int x = -280; x <= 280; x += 8) {
			double r = Math.hypot(x, z), lh = lakeLand(blood, x, z), H = SectLand.at(List.of(blood), x, z)[0];
			if (r > 270 || z > 230 && Math.abs(x) < 30) continue;
			if (lh < SectLand.SEA + N_WET && Math.abs(H - lh) > 0.01) raisedWet++;
			if (lid(blood, x, z) != null) lids++;
			if (covered(blood, x, z)) { roofed++; if (H < vault(blood, x, z) + N_ROOF - 0.01 || vault(blood, x, z) < sunk(blood, x, z) + 11) thin++; }
			else if (lh >= SectLand.SEA + N_WET && r > SectLand.isleR(blood, Math.atan2(z, x)) + N_SKY + 2 && SectLand.court(blood, x, z) >= 0) dry++;
		}
		check.accept(form(blood) == Form.CAVERN && form(blood2) == Form.NONE && !covered(blood, 0, 0) && lid(blood, 0, 0) == null && lids > 300 && roofed > 2000 && dry == 0 && raisedWet == 0 && thin == 0
			&& !covered(blood, 0, 275) && SectLand.at(List.of(blood), 0, 300)[0] < lakeLand(blood, 0, 300) + 2 && SectLand.at(List.of(blood), 300, 0)[0] > SectLand.SEA + N_TOP - 5
			&& Math.abs(SectLand.at(List.of(blood2), 300, 0)[0] - lakeLand(blood2, 300, 0)) < 0.01,
			"Blood Moon's lake in a cavern: rock over every dry court (" + dry + " open, " + thin + " thin), the plan's roof over the water (" + lids + "), a skylight, the pass from the south");
		SectLand.Land dragon = new SectLand.Land(SectLand.Kind.WATER, "dragon", 0, 0, SectLand.LAKE_R, 35, List.of(), SectLand.Edge.CHANCE, 3);
		int grot = 0, south = 0, wetUp = 0;
		for (int z = -280; z <= 280; z += 8) for (int x = -280; x <= 280; x += 8) {
			if (covered(dragon, x, z)) { if (z > 0) south++; else grot++; }
			double lh = lakeLand(dragon, x, z);
			if (lh < SectLand.SEA + N_WET && Math.abs(SectLand.at(List.of(dragon), x, z)[0] - lh) > 0.01) wetUp++;
		}
		check.accept(form(dragon) == Form.GROTTO && form(dragon.gen(2)) == Form.NONE && covered(dragon, 0, -230) && !covered(dragon, 0, -100) && south == 0 && wetUp == 0 && grot > 300
			&& SectLand.at(List.of(dragon), 0, -230)[0] > sunk(dragon, 0, -230) + 25,
			"The Dragon's halls cut into its sea cliff to the north (" + grot + " samples), none in the south, the water open");
		// (2.4.52) the island of the ring that faces the gate, so that the way in crosses no elder's island; the grand elders' at the back
		boolean facing = false, back = false;
		for (double[] c : SectLand.isles(dragon)) {
			double ia = Math.atan2(c[1] - dragon.z(), c[0] - dragon.x());
			if (c[3] < SectLand.RING_ISLES && Math.abs(ia - Math.PI / 2) < 0.25) facing = true;
			if (c[3] >= SectLand.RING_ISLES && Math.abs(ia - Math.PI / 2) < 0.3) facing = false;
			if (c[3] == SectLand.GRAND_ISLE) back = Math.sin(ia) < -0.6;
		}
		check.accept(facing && back && SectLand.isles(dragon.gen(2)) != SectLand.isles(dragon), "Generation 3's lakes: an island of the ring faces the gate, no elder's island before it; the grand elders' island at the back");
		for (String id : new String[]{"cauldron", "phoenix"}) {
			SectLand.Land fire = new SectLand.Land(SectLand.Kind.FIRE, id, 0, 0, 0, 37 + id.length(), SectLand.cluster(37 + id.length(), 0, 0, true), SectLand.Edge.CHANCE, 3);
			SectLand.Volcano v = fire.volcanoes().get(0);
			int cells = 0, wrong = 0;
			for (int z = -140; z <= 140; z += 2) for (int x = -140; x <= 140; x += 2) {
				if (!flank(fire, x, z)) continue;
				cells++;
				if (z > -40 || !Double.isNaN(sunk(fire, x, z)) || SectLand.inBowl(v, v.x() + x, v.z() + z, 5)) wrong++;
			}
			check.accept(form(fire) == Form.FLANK && form(fire.gen(2)) == Form.NONE && !flank(fire.gen(2), 0, -100) && cells > 800 && wrong == 0,
				"The " + id + " lodgings in its volcano's north flank, clear of the caldera (" + cells + " samples, " + wrong + " wrong)");
		}
	}
}
