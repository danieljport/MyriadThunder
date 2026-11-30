package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.Banners;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.EstateRoster;
import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.SectLand;
import com.myriadthunder.core.TreeRoster;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 2.5.1.6: the family estates (the estates design, section 3). Once, when a new world is sited, the 38 great and major
 * houses and branches of {@link EstateSeats} are each given a walled estate of their own beside their town's ground: a
 * top-level "family" site whose {@code estate} field holds its frozen spec. That field is the one marker: every behaviour
 * of this build tests it, and an older world never has it. The siting is deterministic: each seat has its own random and
 * draws all its tries up front, the land probes run on a small pool of workers and the pick is the lowest score, ties to
 * the lowest try, so the result never depends on thread timing (MT_AUDIT replays it on the server thread to prove so).
 */
public final class Estates {
	private Estates() {}

	/** What the last siting did, for the log and the bench. */
	public static String last = "";

	/** Room kept between an estate's box and any other site's (Sites.clear). */
	static final int ROOM = 64;

	private static ExecutorService PROBES;
	static int workers() { return Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() - 1)); }
	static synchronized ExecutorService pool() {
		if (PROBES == null) PROBES = Executors.newFixedThreadPool(workers(), r -> {
			Thread t = new Thread(r, "Myriad Thunder estates");
			t.setDaemon(true);
			t.setPriority(Thread.NORM_PRIORITY - 1);
			return t;
		});
		return PROBES;
	}

	/** Is this site a family estate? */
	public static boolean is(WorldData.Site s) { return s != null && s.estate != null; }

	/** Does any estate's box, grown by pad, hold this place? (False in every world sited before 2.5.1.6.) */
	public static boolean near(WorldData d, int x, int z, int pad) {
		for (WorldData.Site s : d.sites) if (s.estate != null && x >= s.x0 - pad && x <= s.x1 + pad && z >= s.z0 - pad && z <= s.z1 + pad) return true;
		return false;
	}

	/**
	 * Where an estate's road begins: {x, z, dx, dz}, the point where its gate axis meets the edge of its ground, and the way
	 * out. The walled span runs from s.x - side / 2 for side - 1 cells, so its middle (and the gate axis) is s.x - 1 (s.z - 1);
	 * the kit turns the frame about that middle.
	 */
	public static int[] roadEnd(WorldData.Site s) {
		EstateSpec e = s.estate;
		int G = e.ground;
		return switch (e.gate) {
			case 0 -> new int[]{s.x - 1, s.z + G, 0, 1};
			case 1 -> new int[]{s.x - G, s.z - 1, -1, 0};
			case 2 -> new int[]{s.x - 1, s.z - G, 0, -1};
			default -> new int[]{s.x + G, s.z - 1, 1, 0};
		};
	}

	/**
	 * An estate's spec, a pure function of its seat, its site seed (for the roster's role counts), its gate, the world seed
	 * (for the banner), the sea level and the anchor's id ("" for a sect's land). anchorSect is left null; the siting sets it.
	 * The 2.5.1.6 household (EstateRoster) and its titles: byte for byte the spec 2.5.1.6 made (coretest compares every field
	 * with a dump of it taken before 2.5.1.7, TreeChecks).
	 */
	public static EstateSpec spec(String seat, long seed, int gate, long worldSeed, int sea, String anchorId) {
		if (EstateSeats.seat(seat) == null) throw new IllegalArgumentException("no estate for " + seat);
		return spec(seat, EstateRoster.estate(seat, seed), EstateRoster.titles(seat), seed, gate, worldSeed, sea, anchorId);
	}

	/**
	 * 2.5.1.7 (D-H4): an estate's spec counted from a given household and titles: the roster the site keeps (a tree household
	 * in a world of seatsV 4, TreeRoster.estate) and the office titles by member id (TreeRoster.titles), so the roster and the
	 * spec can never come from different builders. seed is the site seed the roster was drawn from (kept for the signature;
	 * nothing here draws). PieceProbe finds this overload by its eight parameters.
	 */
	public static EstateSpec spec(String seat, List<Roster.Member> ro, List<String> t, long seed, int gate, long worldSeed, int sea, String anchorId) {
		EstateSeats.Seat st = EstateSeats.seat(seat);
		if (st == null) throw new IllegalArgumentException("no estate for " + seat);
		Families.House h = Families.houseOf(seat);
		EstateSpec e = new EstateSpec();
		e.seat = seat;
		e.house = h.id;
		e.archetype = st.drawn();
		e.mark = Families.branch(seat) != null ? seat : null;
		e.openness = h.openness;
		e.palette = Families.palette(seat);
		e.dye = Banners.of(seat, worldSeed);
		e.anchor = anchorId;
		e.tier = st.tier();
		e.side = st.side();
		e.ground = st.ground();
		e.gate = gate;
		e.sea = sea;
		e.headRole = ro.get(0).role;
		for (Roster.Member m : ro) switch (m.role) {
			case "heir" -> e.heirs++;
			case "steward" -> e.stewards++;
			case "office" -> e.offices++;
			case "warden" -> e.wardens++;
			case "kin" -> e.kin++;
			default -> { }
		}
		e.titles = t.isEmpty() ? null : t;
		e.rise = st.rise();
		e.water = st.water();
		e.road = st.road() && anchorId != null && !anchorId.isEmpty();
		return e;
	}

	/* ------------------------------------------------------------------ siting */

	/** What an anchor rule found: the site (null for a sect's land), its box, id, name, sect, and its town kind (-1 for land). */
	record Anchor(String rule, WorldData.Site site, int[] box, String id, String name, String sect, boolean capital, int kind) {}
	/** A try that passed the cheap rejections. */
	record Try(int index, int x, int z, int side, int gap) {}
	/** A probe's answer: the level, the rise and fall, how many of the nine heights stand at the sea, and a river or lake at the middle. */
	record Land(int y, int range, int wet, boolean lake) {}
	/** One ring as it was probed, kept for the replay: its tries, and the pick (-1: nothing stood). */
	record Ring(String seat, EstateSeats.Seat st, List<Try> tries, int pick, int score) {}

	/** The rejection causes, in the audit line's order. */
	static final String[] CAUSES = {"clear", "barred", "corridor", "saved", "doorstep", "lake", "steep", "wet", "failed"};

	/** Site every estate of a new world, once, after the towns and their seats (Sites.place). Never in an older world. */
	public static void site(ServerLevel lv, WorldData d) {
		if (d.placed || d.seatsV < 3) return;
		for (WorldData.Site o : d.sites) if (o.estate != null) return;
		new Pass(lv, d).run();
	}

	static final class Pass {
		final ServerLevel lv;
		final WorldData d;
		final ChunkGenerator gen;
		final RandomState rs;
		final int sea;
		final BlockPos spawn;
		final WorldData.Site cap;
		final List<WorldData.Site> towns = new ArrayList<>();
		final List<int[]> gates = new ArrayList<>();
		final Map<String, Integer> held = new HashMap<>(), rimHeld = new HashMap<>();
		final Map<String, String> anchorOf = new HashMap<>();
		final int[] rej = new int[CAUSES.length];
		final List<Ring> rings = new ArrayList<>();
		final List<WorldData.Site> made = new ArrayList<>();
		int probes, sited, skipped, fallbacks, greatFull, greatAll;

		Pass(ServerLevel lv, WorldData d) {
			this.lv = lv;
			this.d = d;
			this.gen = lv.getChunkSource().getGenerator();
			this.rs = lv.getChunkSource().randomState();
			this.sea = lv.getSeaLevel();
			this.spawn = lv.getRespawnData().pos();
			WorldData.Site c = null;
			for (WorldData.Site o : d.sites) {
				if (o.parent != null) continue;
				if ("capital".equals(o.kind) && c == null) c = o;
				if ("city".equals(o.kind)) towns.add(o);
				// every town gate's corridor is kept clear for the great roads, not only the anchor's
				if (TownWards.is(o)) for (int[] g : TownWards.GATES[TownWards.kind(o)]) gates.add(new int[]{o.x + g[0], o.z + g[1], g[2], g[3]});
			}
			this.cap = c;
			towns.sort(Comparator.comparing(o -> o.id));
		}

		void run() {
			long t0 = System.nanoTime();
			for (String seat : EstateSeats.ORDER) one(seat);
			long ms = (System.nanoTime() - t0) / 1_000_000L;
			int workers = workers();
			last = String.format("%d estates (%d by their first town, %d by a fallback, %d skipped) in %d ms: %d probes on %d workers",
				sited, sited - fallbacks, fallbacks, skipped, ms, probes, workers);
			MyriadThunder.LOGGER.info("Myriad Thunder sited {}", last);
			if (!SectAudit.ON) return;
			// MT_AUDIT: replay every ring on the server thread alone, and look for any box that meets another or lies on lands
			boolean same = true;
			for (Ring g : rings) {
				int[] p = pick(g.st(), g.tries(), false);
				if (p[0] != g.pick() || p[1] != g.score()) { same = false; MyriadThunder.LOGGER.warn("[audit] estates: {} picks try {} (score {}) on one worker, not {} (score {})", g.seat(), p[0], p[1], g.pick(), g.score()); }
			}
			int overlap = 0, onLands = 0;
			for (int i = 0; i < made.size(); i++) {
				WorldData.Site s = made.get(i);
				for (WorldData.Site o : d.sites) {
					if (o == s || o.parent != null || (o.estate != null && made.indexOf(o) < i)) continue;   // a pair of estates counts once
					if (s.x0 <= o.x1 && o.x0 <= s.x1 && s.z0 <= o.z1 && o.z0 <= s.z1) { overlap++; MyriadThunder.LOGGER.warn("[audit] estates: {} meets {}", s.id, o.id); }
				}
				if (SectCourts.barred(lv, s.x, s.z, (int) (s.estate.ground * 1.42))) { onLands++; MyriadThunder.LOGGER.warn("[audit] estates: {} lies on a sect's lands", s.id); }
			}
			StringBuilder why = new StringBuilder();
			for (int i = 0; i < CAUSES.length; i++) why.append(i == 0 ? "" : ", ").append(rej[i]).append(' ').append(CAUSES[i]);
			MyriadThunder.LOGGER.info("[audit] estates: {} sited, {} skipped, {} fallbacks, {} ms, {} probes, {} workers; rejected {}; great houses by a full town or larger {} of {}; one worker same: {}; boxes meeting {}, on lands {}",
				sited, skipped, fallbacks, ms, probes, workers, why, greatFull, greatAll, same ? "yes" : "no", overlap, onLands);
		}

		void one(String seat) {
			EstateSeats.Seat st = EstateSeats.seat(seat);
			if (st.great()) greatAll++;
			java.util.Random r = new java.util.Random(d.seed ^ 0xE57A7E5L ^ seat.hashCode() * 0x9E3779B97F4A7C15L);
			long seed = r.nextLong();
			double[][] u = EstateSeats.draws(r);
			Anchor used = null;
			Try got = null;
			int score = 0, y = 0, usedAt = -1;
			String firstWhy = null, firstId = null;
			for (int ai = 0; ai < st.chain().size() && got == null; ai++) {
				String rule = st.chain().get(ai);
				Anchor a = anchor(st, rule);
				if (a == null) { if (ai == 0) firstWhy = "No " + describe(rule); continue; }
				if (ai == 0) { firstWhy = "No room by " + a.name(); firstId = a.id(); }
				int wish = wish(st, a, rule, ai == 0);
				for (int ring = 0; ring < 2 && got == null; ring++) {
					List<Try> tries = new ArrayList<>();
					for (int t = ring * EstateSeats.TRIES; t < (ring + 1) * EstateSeats.TRIES; t++) {
						int side = EstateSeats.side(t, u[t][0], wish, a.capital());
						int gap = EstateSeats.gap(t, u[t][1]);
						int[] pt = EstateSeats.point(a.box(), st.box(), side, gap, u[t][2]);
						int why = reject(st, a, pt[0], pt[1]);
						if (why >= 0) { rej[why]++; continue; }
						tries.add(new Try(t, pt[0], pt[1], side, gap));
					}
					int[] p = pick(st, tries, true);
					rings.add(new Ring(seat, st, tries, p[0], p[1]));
					if (p[0] < 0) continue;
					for (Try t : tries) if (t.index() == p[0]) got = t;
					score = p[1];
					y = p[2];
					used = a;
					usedAt = ai;
				}
			}
			if (got == null) {
				skipped++;
				MyriadThunder.LOGGER.warn("No place for {}'s estate by any town of its chain; it is not sited", seat);
				return;
			}
			// a later rule that names the same town (a market town that is also the nearest) is no fallback: only the side moved
			if (usedAt > 0 && (firstId == null || !firstId.equals(used.id()))) { fallbacks++; MyriadThunder.LOGGER.warn("{} for {}'s estate; it stands by {} instead", firstWhy, seat, used.name()); }
			else if (usedAt > 0) MyriadThunder.LOGGER.info("No room by {} on the side {}'s estate wished for; it stands on another", used.name(), seat);
			if (st.great() && used.kind() >= TownWards.TOWN) greatFull++;
			String code = EstateSeats.code(used.rule());
			Families.House h = Families.houseOf(seat);
			WorldData.Site s = new WorldData.Site();
			s.planV = Sites.PLAN_V;
			s.kind = "family";
			s.parent = null;
			s.id = "family_estate_" + seat;
			s.seed = seed;
			s.house = h.id;
			s.branch = Families.branch(seat) != null ? seat : null;
			s.tier = Families.tier(seat);
			s.name = Families.seatName(seat);
			s.family = Families.surname(h.id);
			// 2.5.1.7 (D-H4): a world of the family trees (seatsV 4, never a site's planV: D-G2) takes the tree household; one
			// roster and one titles list make both the spec and the site's people
			boolean trees = d.seatsV >= HouseSeats.TREES;
			List<Roster.Member> ro = trees ? TreeRoster.estate(seat, seed) : EstateRoster.estate(seat, seed);
			s.estate = spec(seat, ro, trees ? TreeRoster.titles(ro) : EstateRoster.titles(seat), seed, EstateSeats.gate(got.side()), d.seed, sea, used.id());
			s.estate.anchorSect = "MT".equals(code) || "SECT".equals(code) ? used.sect() : null;
			s.roster = ro;
			s.grade = Math.min(3, Math.max(0, s.roster.get(0).r - 1));
			s.x = got.x(); s.y = y; s.z = got.z();
			Sites.square(s, st.ground());
			d.add(s);
			Sites.RAISING.add(s);
			made.add(s);
			sited++;
			if (!used.id().isEmpty()) {
				held.merge(used.id(), 1, Integer::sum);
				if (code.startsWith("RIM")) rimHeld.merge(used.id(), 1, Integer::sum);
			}
			anchorOf.put(seat, used.id());
			MyriadThunder.LOGGER.info("Sited {} ({}, {} {}) by {}, {} side, {} beyond its ground, score {}, gate {}", s.name, seat, st.drawn(), st.side(), used.name(),
				EstateSeats.SIDES[got.side()], got.gap(), score, EstateSeats.SIDES[s.estate.gate]);
		}

		/** The first rejection a place meets, cheapest first (an index into CAUSES), or -1. All on the server thread. */
		int reject(EstateSeats.Seat st, Anchor a, int x, int z) {
			int B = st.box();
			if (!Sites.clear(d, null, x, z, B, ROOM)) return 0;
			if (SectCourts.barred(lv, x, z, (int) (st.ground() * 1.42))) return 1;
			for (int[] g : gates) if (EstateSeats.corridorHit(g[0], g[1], g[2], g[3], x, z, B)) return 2;
			if (Sites.saved(lv, x, z, B)) return 3;
			if ("MT".equals(EstateSeats.code(a.rule())) && a.sect() != null && HouseSeats.doorstep(lv, a.sect(), x, z) > 0) return 4;
			return -1;
		}

		/**
		 * Probe every try (on the workers, or here when pooled is false) and pick the lowest score, ties to the lowest try.
		 * Returns {try index or -1, score, level}. Hard rejections are tallied only on the pooled pass.
		 */
		int[] pick(EstateSeats.Seat st, List<Try> tries, boolean pooled) {
			int G = st.ground();
			List<Land> lands = new ArrayList<>();
			if (pooled) {
				List<Callable<Land>> jobs = new ArrayList<>();
				for (Try t : tries) jobs.add(() -> probe(gen, rs, lv, sea, t.x(), t.z(), G));
				List<Future<Land>> fs;
				try { fs = jobs.isEmpty() ? List.of() : pool().invokeAll(jobs); }
				catch (InterruptedException e) { Thread.currentThread().interrupt(); fs = List.of(); }
				for (int i = 0; i < tries.size(); i++) {
					Land l = null;
					try { if (i < fs.size()) l = fs.get(i).get(); }
					catch (Exception e) { MyriadThunder.LOGGER.warn("An estate probe at ({}, {}) failed; the try is passed over", tries.get(i).x(), tries.get(i).z(), e); }
					lands.add(l);
				}
				probes += tries.size();
			} else for (Try t : tries) {
				Land l = null;
				try { l = probe(gen, rs, lv, sea, t.x(), t.z(), G); } catch (Exception e) { MyriadThunder.LOGGER.warn("An estate probe at ({}, {}) failed on the replay", t.x(), t.z(), e); }
				lands.add(l);
			}
			int best = -1, bs = Integer.MAX_VALUE, by = 0;
			for (int i = 0; i < tries.size(); i++) {
				Land l = lands.get(i);
				if (l == null) { if (pooled) rej[8]++; continue; }
				int why = l.lake() ? 5 : l.range() > 64 ? 6 : l.wet() >= (st.water() ? 4 : 3) ? 7 : -1;
				if (why >= 0) { if (pooled) rej[why]++; continue; }
				int sc = EstateSeats.score(st, l.y(), l.range(), l.wet(), l.lake());
				int idx = tries.get(i).index();
				if (sc < bs || (sc == bs && idx < best)) { bs = sc; best = idx; by = l.y(); }
			}
			return new int[]{best, best < 0 ? 0 : bs, by};
		}

		/** The side wished for on the first ring: a CAP rule's own side, else the seat's facing wish on its first anchor only; -1 for none. */
		int wish(EstateSeats.Seat st, Anchor a, String rule, boolean first) {
			String code = EstateSeats.code(rule);
			String[] args = EstateSeats.args(rule);
			if ("CAP".equals(code) && args.length > 0) return switch (args[0]) { case "S" -> 0; case "W" -> 1; case "E" -> 3; default -> -1; };
			if (!first || st.wish() == null) return -1;
			if (st.wish().equals("cap")) {
				if (cap == null || a.site() == cap) return -1;
				return EstateSeats.facing(a.box(), (cap.x0 + cap.x1) / 2.0, (cap.z0 + cap.z1) / 2.0);
			}
			if (st.wish().startsWith("land")) {
				String sect = st.wish().startsWith("land:") ? st.wish().substring(5) : a.sect();
				double[] at = landMiddle(sect);
				return at == null ? -1 : EstateSeats.facing(a.box(), at[0], at[1]);
			}
			return -1;
		}

		/** The middle of a sect's lands, or of its home where the world has no lands; null if it has neither. */
		double[] landMiddle(String sect) {
			if (sect == null) return null;
			SectLand.Land l = SectCourts.landOf(lv, sect);
			if (l != null) return new double[]{l.x(), l.z()};
			WorldData.Site home = Sites.homeOf(d, sect);
			return home == null ? null : new double[]{home.x, home.z};
		}

		/* ---------------------------------------------------------------- the anchor rules (section 2's codes) */

		Anchor anchor(EstateSeats.Seat st, String rule) {
			String code = EstateSeats.code(rule);
			String[] a = EstateSeats.args(rule);
			boolean great = st.great();
			switch (code) {
				case "CAP": return cap == null ? null : town(rule, cap, null);
				case "CITY-LOW": return town(rule, best(cities(), Comparator.comparingInt((WorldData.Site o) -> o.y)), null);
				case "CITY-NEAR-CAP": {
					if (cap == null) return null;
					List<WorldData.Site> cs = cities();
					String skip = arg(a, "skip");
					if (skip != null) { List<WorldData.Site> rest = without(cs, anchorOf.get(skip)); if (!rest.isEmpty()) cs = rest; }
					double cx = (cap.x0 + cap.x1) / 2.0, cz = (cap.z0 + cap.z1) / 2.0;
					return town(rule, best(cs, Comparator.comparingDouble(o -> dist(o, cx, cz))), null);
				}
				case "CITY-FEW": return town(rule, best(cities(), Comparator.comparingInt(o -> held.getOrDefault(o.id, 0))), null);
				case "CITY-SOUTH": {
					if (cap == null) return null;
					int cz = (cap.z0 + cap.z1) / 2;
					List<WorldData.Site> south = new ArrayList<>();
					for (WorldData.Site o : cities()) if ((o.z0 + o.z1) / 2 > cz) south.add(o);
					return town(rule, best(south, Comparator.comparingInt((WorldData.Site o) -> -(o.z0 + o.z1) / 2)), null);
				}
				case "CITY-NEAR": {
					WorldData.Site home = Sites.homeOf(d, a[0]);
					if (home == null) return null;
					List<WorldData.Site> cs = cities();
					String not = arg(a, "not");
					if (not != null) cs = without(cs, anchorOf.get(not));
					int within = a.length > 1 && a[1].matches("\\d+") ? Integer.parseInt(a[1]) : Integer.MAX_VALUE;
					List<WorldData.Site> in = new ArrayList<>();
					for (WorldData.Site o : cs) if (dist(o, home.x, home.z) <= within) in.add(o);
					return town(rule, best(in, Comparator.comparingDouble(o -> dist(o, home.x, home.z))), null);
				}
				case "MT": {
					for (WorldData.Site o : towns) if (a[0].equals(o.near) && (!great || TownWards.kind(o) >= TownWards.TOWN)) return town(rule, o, a[0]);
					return null;
				}
				case "NEAR": {
					WorldData.Site home = Sites.homeOf(d, a[0]);
					if (home == null) return null;
					return town(rule, best(full(towns, great), Comparator.comparingDouble(o -> dist(o, home.x, home.z))), null);
				}
				case "RIM": return rim(rule, full(towns, great), 0, Double.MAX_VALUE, Comparator.comparingDouble(o -> Math.abs(dist(o, spawn.getX(), spawn.getZ()) - 8000)));
				case "RIM-HIGH": return rim(rule, full(towns, true), 5000, 11000, Comparator.comparingInt((WorldData.Site o) -> -o.y));
				case "RIM-EAST": {
					int cx = cap == null ? spawn.getX() : (cap.x0 + cap.x1) / 2;
					return rim(rule, full(towns, great), 5000, 11000, Comparator.comparingInt((WorldData.Site o) -> -((o.x0 + o.x1) / 2 - cx)));
				}
				case "HIGH": return town(rule, best(full(towns, true), Comparator.comparingInt((WorldData.Site o) -> -o.y)), null);
				case "SECT": {
					String sect = a[0];
					SectLand.Land l = SectCourts.landOf(lv, sect);
					WorldData.Site home = Sites.homeOf(d, sect);
					int[] c = l != null ? new int[]{(int) l.x(), (int) l.z(), (int) l.reach() + 60} : home != null ? HouseSeats.centre(lv, home, sect) : null;
					if (c == null) return null;
					Data.Sect S = Data.sect(sect);
					return new Anchor(rule, null, new int[]{c[0] - c[2], c[1] - c[2], c[0] + c[2], c[1] + c[2]}, "", "the lands of " + (S == null ? sect : S.name()), sect, false, -1);
				}
				case "BIG": return town(rule, best(full(towns, true), Comparator.comparingDouble(o -> dist(o, spawn.getX(), spawn.getZ()))), null);
				default: return null;
			}
		}

		/** The rim rules: towns within lo to hi of spawn, preferring one that holds no rim estate yet, the best by the order given. */
		Anchor rim(String rule, List<WorldData.Site> from, double lo, double hi, Comparator<WorldData.Site> by) {
			List<WorldData.Site> in = new ArrayList<>(), free = new ArrayList<>();
			for (WorldData.Site o : from) {
				double r = dist(o, spawn.getX(), spawn.getZ());
				if (r < lo || r > hi) continue;
				in.add(o);
				if (rimHeld.getOrDefault(o.id, 0) == 0) free.add(o);
			}
			return town(rule, best(free.isEmpty() ? in : free, by), null);
		}

		List<WorldData.Site> cities() {
			List<WorldData.Site> out = new ArrayList<>();
			for (WorldData.Site o : towns) if (TownWards.kind(o) == TownWards.CITY) out.add(o);
			return out;
		}

		static List<WorldData.Site> full(List<WorldData.Site> from, boolean only) {
			if (!only) return from;
			List<WorldData.Site> out = new ArrayList<>();
			for (WorldData.Site o : from) if (TownWards.kind(o) >= TownWards.TOWN) out.add(o);
			return out;
		}

		static List<WorldData.Site> without(List<WorldData.Site> from, String id) {
			if (id == null || id.isEmpty()) return from;
			List<WorldData.Site> out = new ArrayList<>();
			for (WorldData.Site o : from) if (!o.id.equals(id)) out.add(o);
			return out;
		}

		static String arg(String[] a, String key) {
			for (String s : a) if (s.startsWith(key + "=")) return s.substring(key.length() + 1);
			return null;
		}

		/** The least by the order given, ties to the lowest id (the list is in id order); null for none. */
		static WorldData.Site best(List<WorldData.Site> from, Comparator<WorldData.Site> by) {
			WorldData.Site b = null;
			for (WorldData.Site o : from) if (b == null || by.compare(o, b) < 0) b = o;
			return b;
		}

		static double dist(WorldData.Site o, double x, double z) { return Math.hypot((o.x0 + o.x1) / 2.0 - x, (o.z0 + o.z1) / 2.0 - z); }

		static Anchor town(String rule, WorldData.Site o, String sect) {
			if (o == null) return null;
			boolean capital = "capital".equals(o.kind);
			String name = o.name == null ? o.id : o.name.split(",")[0];
			return new Anchor(rule, o, new int[]{o.x0, o.z0, o.x1, o.z1}, o.id, name, sect, capital, TownWards.kind(o));
		}

		String describe(String rule) {
			String[] a = EstateSeats.args(rule);
			String sect = a.length > 0 && Data.sect(a[0]) != null ? Data.sect(a[0]).name() : a.length > 0 ? a[0] : "";
			return switch (EstateSeats.code(rule)) {
				case "CAP" -> "capital";
				case "CITY-LOW" -> "city on low land";
				case "CITY-NEAR-CAP" -> "city near the capital";
				case "CITY-FEW" -> "city";
				case "CITY-SOUTH" -> "city south of the capital";
				case "CITY-NEAR" -> "city near " + sect;
				case "MT" -> "market town of " + sect;
				case "NEAR" -> "town near " + sect;
				case "RIM", "RIM-EAST" -> "town of the rim";
				case "RIM-HIGH", "HIGH" -> "high full town";
				case "SECT" -> "land of " + sect;
				default -> "full town";
			};
		}
	}

	/**
	 * The land under an estate's ground (half G about x, z) from the world generator alone, safe on any thread: nine
	 * OCEAN_FLOOR_WG heights at the corners, edges and middle, and WORLD_SURFACE_WG at the middle to see a river or lake.
	 */
	static Land probe(ChunkGenerator gen, RandomState rs, LevelHeightAccessor at, int sea, int x, int z, int G) {
		int[] hs = new int[9];
		int i = 0, wet = 0, mid = 0;
		for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
			int h = gen.getBaseHeight(x + a * G, z + b * G, Heightmap.Types.OCEAN_FLOOR_WG, at, rs);
			if (h <= sea) wet++;
			if (a == 0 && b == 0) mid = h;
			hs[i++] = h;
		}
		int surface = gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, at, rs);
		Arrays.sort(hs);
		return new Land(Math.max(sea + 2, hs[4]), hs[8] - hs[0], wet, surface - mid >= 2);
	}
}
