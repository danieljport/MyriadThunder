package com.myriadthunder.world;

import com.myriadthunder.core.Data;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintPlot.Lot;
import com.myriadthunder.world.BlueprintPlot.Piece;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.Map;

/**
 * A look inside the stock pieces without starting the game (Sonnet, 2.4.8). Draws every piece of a sect on its own
 * little blueprint and reports, for each: how many non-structural blocks stand inside it (plan 2.8: at least one in
 * twelve interior cells), whether its inside is a mirror image about the entrance axis (O51), whether the way in is
 * clear (O51c), and prints a map of the floor level. Run: ./gradlew probe -Psect=thunder -Ppiece=hall
 */
public final class PieceProbe {
	private PieceProbe() {}

	/** What one piece draws (frame coordinates). */
	static BlueprintRoofs.Style roofs;
	record Box(String id, int w, int d, int in, int h, boolean enclosed) {}

	public static void main(String[] args) throws Exception {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// outside the game the registries are frozen: open the ones the mod's blocks need, then register the mod's content as the game does
		for (var r : BuiltInRegistries.REGISTRY) {
			if (!(r instanceof net.minecraft.core.MappedRegistry<?> reg)) continue;
			var fr = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen"); fr.setAccessible(true); fr.setBoolean(reg, false);
			if (reg == BuiltInRegistries.BLOCK || reg == BuiltInRegistries.ITEM) { var ih = net.minecraft.core.MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders"); ih.setAccessible(true); ih.set(reg, new java.util.IdentityHashMap<>()); }
		}
		var fr0 = net.minecraft.core.MappedRegistry.class.getDeclaredField("frozen"); fr0.setAccessible(true); fr0.setBoolean(BuiltInRegistries.REGISTRY, false);
		Data.init();
		com.myriadthunder.ModContent.init();
		bindTags();
		if (args.length > 0 && args[0].equals("courts")) { System.exit(courts(args.length > 1 ? Long.parseLong(args[1]) : 12345, args.length > 2 ? args[2] : ".")); return; }
		if (args.length > 0 && args[0].equals("towns")) { int bad = TownPrints.run() + TownPrints.run17() + TownPrints.run18() + TownPrints.run2513() + TownPrints.runGround() + TownPrints.houses() + TownPrints.compounds() + TownPrints.plain() + TownPrints.fortunes() + TownPrints.loneNow() + OldWorldPrints.run() + EstatePrints.run() + RosterPrints.run() + CharterChecks.run() + Prints21.run();   /* 2.5.1.7: WP-C and WP-R */ System.exit(bad == 0 ? 0 : 1); return; }   // 2.5.1.1: old town plans unchanged
		if (args.length > 0 && args[0].equals("townhall")) { System.exit(TownHallProbe.run(args.length > 1 ? args[1] : ".")); return; }   // 2.5.1.4: the Town hall's rooms
		if (args.length > 0 && args[0].equals("estate")) { System.exit(estates(args.length > 1 ? args[1] : "murong", args.length > 2 && !args[2].equals("map") ? args[2] : null) == 0 ? 0 : 1); return; }   // 2.5.1.6
		if (args.length > 0 && args[0].equals("peak")) { System.exit(peak(args.length > 1 && args[1].equals("map")) == 0 ? 0 : 1); return; }
		String sect = args.length > 0 ? args[0] : "thunder";
		String only = args.length > 1 ? args[1] : null;
		boolean map = args.length > 2;
		WorldData.Site site = new WorldData.Site();
		site.sect = sect; site.id = "probe"; site.seed = 12345;
		Palette pal = BlueprintSect.layout(site).palette(site);
		List<Piece> pieces = new ArrayList<>();
		BlueprintSect.Extras collect = new BlueprintSect.Extras() { @Override public Piece swap(Piece stock) { pieces.add(stock); return null; } };
		Blueprint host = Blueprint.wild(0, 0, 0, -120, -120, 120, 120, 1);
		Frame hf = Frame.of(host, pal);
		BlueprintPlot.Spec probeSpec = new BlueprintPlot.Spec();
		probeSpec.v = 8;                       // the pieces of plan generation 3 (the 2.4.7 pieces are what a generation 2 plan draws)
		BlueprintPlot plot = BlueprintPlot.of(site.seed, probeSpec, (x, z) -> 0);
		BlueprintSect.layout(site).compose(plot, hf, site);   // sets the sect's roof style on the host blueprint
		roofs = host.roofs;
		BlueprintSect.compose(plot, hf, false, true, collect);
		pieces.add(BlueprintPieces.pavilion("pavilion", SectPieces.pavilion(BlueprintPieces.NOTHING)));
		pieces.add(BlueprintPieces.hall("teahouse", 13, 11, 4, false, SectPieces.teahouse(BlueprintPieces.NOTHING, 13, 11)));
		pieces.add(SectPieces.dorm("outerdorm", 19, "outer", BlueprintPieces.NOTHING));
		int bad = 0;
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (Piece p : pieces) {
			if (!seen.add(p.id() + p.w() + "x" + p.d())) continue;
			if (only != null && !p.id().equals(only)) continue;
			bad += report(p, pal, map);
			bad += style(p, pal);
		}
		System.out.println(bad == 0 ? "PROBE OK" : "PROBE: " + bad + " problems");
		System.exit(bad == 0 ? 0 : 1);
	}


	/** The Peak of Gathered Heavens (2.4.16): its posts and zones, and that the stair reaches the ring from the grass at the foot. */
	/**
	 * 2.4.46: draw the courts of every fire and water sect of a world seed without the game (./gradlew probe -Psect=courts -Ppiece=SEED):
	 * the posts missing, the pieces that found no room in their tier (in the log), and a map of each plot (courts-SECT.png in the folder given).
	 */
	static int courts(long seed, String dir) throws Exception {
		int bad = 0;
		for (com.myriadthunder.core.SectLand.Land l : com.myriadthunder.core.SectLand.lands(seed)) {
			if (l.sect() == null) continue;
			Data.Sect S = Data.sect(l.sect());
			WorldData.Site s = new WorldData.Site();
			s.id = "sect_" + l.sect(); s.kind = "sect"; s.sect = l.sect(); s.name = S.name(); s.seed = seed ^ l.sect().hashCode();
			s.grade = S.hidden() ? 4 : 3; s.body = S.body(); s.phase = S.body() || S.el() == null ? null : S.el().phase.name();
			s.planV = Sites.PLAN_V; s.lands = seed;
			s.x = (int) Math.round(l.x()); s.z = (int) Math.round(l.z());
			Sites.square(s, BlueprintSect.half(BlueprintSect.spec(s)));
			BlueprintSect.surveyed(s, SectCourts.survey(s, l, BlueprintSect.half(s)));
			long t0 = System.nanoTime();
			Blueprint b = BlueprintSect.build(s);
			BlueprintPlot plot = BlueprintSect.plot(s);
			List<String> missing = BlueprintSect.missing(b);
			int[] secs = new int[4];
			for (BlueprintPlot.Sector q : plot.sectors) secs[q.tier]++;
			System.out.printf(java.util.Locale.ROOT, "courts %s (%s): level %d, %d ms, sectors %s, lots %d, gates %d, missing %s%n", l.sect(), l.kind(), s.y, (System.nanoTime() - t0) / 1_000_000,
				java.util.Arrays.toString(secs), plot.lots.size(), plot.gates.size(), missing);
			System.out.println("  leaks " + plot.leaks().size() + "; " + plot.describe());
			if (!missing.isEmpty()) bad++;
			if (System.getenv("MT_COURTS_DEBUG") != null) {
				BlueprintPlot fp = BlueprintSect.fresh(s);
				for (int[] wd : new int[][]{{27, 21}, {21, 17}, {15, 19}, {11, 11}}) {
					BlueprintPlot.Piece dummy = new BlueprintPlot.Piece() { public String id() { return "dummy"; } public int w() { return wd[0]; } public int d() { return wd[1]; } public void draw(Frame f, BlueprintPlot.Lot lot) {} };
					BlueprintPlot tp = BlueprintSect.fresh(s);
					System.out.println("  try " + wd[0] + "x" + wd[1] + ": leader " + (tp.place(dummy, BlueprintPlot.HIGH, BlueprintPlot.LEADER) != null) + ", peak " + (tp.place(dummy, BlueprintPlot.HIGH, BlueprintPlot.PEAK) != null) + ", any " + (tp.place(dummy, BlueprintPlot.HIGH, BlueprintPlot.ANY) != null));
				}
				for (BlueprintPlot.Sector q : fp.sectors) {
					if (q.tier == 0) continue;
					int reach = 0, blk = 0, dk = 0;
					for (int z = q.z0; z <= q.z1; z++) for (int x = q.x0; x <= q.x1; x++) { int i = fp.idx(x, z); if (fp.sec[i] != q.id) continue; if (fp.pd[i] != Short.MAX_VALUE) reach++; if (fp.blocked[i]) blk++; if (fp.deck != null && fp.deck[i]) dk++; }
					System.out.printf(java.util.Locale.ROOT, "  sector %d tier %d%s%s area %d level %d room %d reached %d blocked %d deck %d at %d %d%n", q.id, q.tier, q.peak ? " P" : "", q.leader ? " L" : "", q.area, q.level, fp.room(q), reach, blk, dk, q.x, q.z);
				}
			}
			javax.imageio.ImageIO.write(plot.map(), "png", new java.io.File(dir, "courts-" + l.sect() + ".png"));
		}
		return bad;
	}

	/**
	 * 2.5.1.6: family estates drawn without the game (./gradlew probe -Psect=estate -Ppiece=murong; -Ppiece=murong:1,pei:0
	 * for several, each with its gate side; a third word gives every one the same gate side). Each is drawn on a synthetic
	 * site on rolling land, as the town prints are, and checked: posts under every role key at least the spec's counts and no
	 * overflow dorm; every post on a cell of its own, 2 from any other, free to stand on, beside a bed of its own, with no
	 * hazard within 5; a bed for everyone; the zone and the sign hook; at least one quest hook; the plan audit (SectAudit with
	 * EstateAudit) at 0 on every key; the road's end (Estates.roadEnd) on the drawn gate's axis at the ground's edge; and the
	 * same plan drawn twice. Prints each plan's cells and drawing time.
	 */
	static int estates(String which, String gateArg) {
		int bad = 0;
		for (String w : which.split(",")) {
			if (w.isEmpty()) continue;
			String[] p = w.split(":");
			int gate = p.length > 1 ? Integer.parseInt(p[1]) : gateArg != null ? Integer.parseInt(gateArg) : 0;
			// 2.5.1.7: a third word, kit (every call of the kit) or trees (the tree household at generation 21, seat:gate:trees)
			String how = p.length > 2 ? p[2] : "";
			if (!how.isEmpty() && !how.equals("kit") && !how.equals("trees")) throw new IllegalArgumentException("estate probe: the third word is kit or trees, not " + how);
			bad += how.equals("trees") ? estate(estateSite(p[0], gate, 0xE57A7E00L ^ (p[0].hashCode() * 7919L), ROLLING, Sites.PLAN_V, true), false, null) : estate(p[0], gate, how.equals("kit"));
		}
		System.out.println(bad == 0 ? "ESTATES OK" : "ESTATES: " + bad + " problems");
		return bad;
	}

	/** The town prints' rolling land, by survey cell (i, j). */
	static final java.util.function.IntBinaryOperator ROLLING = (i, j) -> 70 + (int) Math.round(6 * Math.sin(i * 0.31) + 4 * Math.cos(j * 0.23) + 3 * Math.sin((i + j) * 0.11));

	/** A seat's estate on a synthetic site: at the origin, level 70, on the town prints' rolling land over its survey grid. */
	static WorldData.Site estateSite(String seat, int gate) { return estateSite(seat, gate, 0xE57A7E00L ^ (seat.hashCode() * 7919L), ROLLING); }

	/**
	 * As {@link #estateSite(String, int)}, with the site's seed and the land's height at each survey cell (i, j) given (the estate prints, EstatePrints).
	 * Generation 20, as PRINTS20 draws it (D-M2): never Sites.PLAN_V, so a PLAN_V bump cannot move an estate print.
	 */
	static WorldData.Site estateSite(String seat, int gate, long seed, java.util.function.IntBinaryOperator land) {
		return estateSite(seat, gate, seed, land, TownWards.ESTATES, false);
	}

	/**
	 * 2.5.1.7 (D-M2): an estate site at an explicit plan generation, with the 2.5.1.6 household (trees false: EstateRoster and
	 * the old Estates.spec) or the tree household (trees true: TreeRoster.estate and its titles, through WP-H's
	 * Estates.spec(seat, roster, titles, seed, gate, worldSeed, sea, anchorId), D-H4). No default for either.
	 */
	static WorldData.Site estateSite(String seat, int gate, long seed, java.util.function.IntBinaryOperator land, int planV, boolean trees) {
		WorldData.Site s = new WorldData.Site();
		s.kind = "family"; s.id = "family_estate_" + seat; s.planV = planV;
		s.seed = seed;
		s.x = 0; s.y = 70; s.z = 0;
		if (trees) {
			List<com.myriadthunder.core.Roster.Member> ro = com.myriadthunder.core.TreeRoster.estate(seat, s.seed);
			if (ro == null) throw new IllegalStateException("estate " + seat + ": no tree household yet (TreeRoster is WP-H's stub)");
			s.estate = treeSpec(seat, ro, com.myriadthunder.core.TreeRoster.titles(ro), s.seed, gate);
			s.roster = ro;
		} else {
			s.estate = Estates.spec(seat, s.seed, gate, 77, 63, "print");
			s.roster = com.myriadthunder.core.EstateRoster.estate(seat, s.seed);
		}
		s.name = com.myriadthunder.core.Families.seatName(seat);
		s.family = com.myriadthunder.core.Families.surname(s.estate.house);
		s.house = s.estate.house; s.branch = s.estate.mark; s.tier = s.estate.tier;
		Sites.square(s, s.estate.ground);
		int n = 2 * s.estate.ground / BlueprintSect.STEP + 1;
		int[] h = new int[n * n];
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) h[i + j * n] = land.applyAsInt(i, j);
		BlueprintSect.surveyed(s, h);
		return s;
	}

	/**
	 * The tree path's spec, Estates.spec(seat, roster, titles, seed, gate, 77, 63, "print"). WP-H adds that overload to
	 * Estates (D-H4); it is found by name and arity here so this file needs no edit when WP-H lands, and a probe run before
	 * then fails loudly.
	 */
	static EstateSpec treeSpec(String seat, List<com.myriadthunder.core.Roster.Member> ro, List<String> titles, long seed, int gate) {
		for (java.lang.reflect.Method mt : Estates.class.getDeclaredMethods()) {
			if (!mt.getName().equals("spec") || mt.getParameterCount() != 8 || mt.getParameterTypes()[1] != List.class) continue;
			try { return (EstateSpec) mt.invoke(null, seat, ro, titles, seed, gate, 77L, 63, "print"); }
			catch (ReflectiveOperationException ex) { throw new IllegalStateException("estate " + seat + ": Estates.spec with a roster failed", ex); }
		}
		throw new IllegalStateException("estate " + seat + ": Estates.spec(seat, roster, titles, ...) is not there yet (WP-H, D-H4)");
	}

	/** A plan's fingerprint: its cells, its posts, its zones and its levelled ground. */
	static long estateDigest(Blueprint b, int G) {
		long h = b.hash();
		for (Map.Entry<String, List<int[]>> en : new TreeMap<>(b.posts).entrySet()) for (int[] p : en.getValue()) h = h * 31 + ((en.getKey().hashCode() * 31L + p[0]) * 31L + p[1]) * 31L + p[2];
		for (WorldData.Zone z : b.zones) h = h * 31 + (z.name + "|" + z.label + "|" + z.x0 + "," + z.y0 + "," + z.z0 + "," + z.x1 + "," + z.y1 + "," + z.z1).hashCode();
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) h = h * 31 + (b.levelled(x, z) ? b.gh(x, z) : -999);
		return h;
	}

	/** Every call of the kit once, for its own sake (the "kit" form of the estate probe): not any archetype's drawing. */
	static Blueprint exercise(WorldData.Site s) {
		EstateKit k = new EstateKit(s);
		EstateKit.Bands n = k.bands;
		int N = k.N, ax = k.axis, t = n.t, u0 = t, u1 = N - 1 - t;
		k.flat(u0, n.back0, u1, n.back1, 0);
		k.flat(u0, n.rear0, u1, n.rear1, 0);
		k.flat(u0, n.mid0, u1, n.mid1, 0);
		k.flat(u0, n.gate0, u1, n.gate1, 0);
		int sv = n.mid0 + 2, su = n.centre0 + 2;
		k.flat(su, sv, su + n.sig - 1, sv + n.sig - 1, 3);
		k.levelGround();
		k.wall(true, true);
		k.gate(N > 60 ? EstateKit.GATE_GREAT : EstateKit.GATE_OPEN, k.roofed("red"));
		k.wardens();
		if (N > 60) {
			// an office hall on the middle band's right, its roof green, a desk for each office holder; a paved court; a basin bridged on the axis
			int hu0 = n.right0 + 3, hv0 = n.mid0 + 4, hu1 = hu0 + 14, hv1 = hv0 + 10;
			k.hall(hu0, hv0, hu1, hv1, 6, net.minecraft.core.Direction.SOUTH, false, 1, k.roofed("green"));
			for (int i = 0; i < k.e.offices; i++) k.desk("office", hu0 + 3 + 3 * i, hv0 + 3, net.minecraft.core.Direction.NORTH);
			k.court(ax - 6, n.mid0 + 2, ax + 6, n.mid0 + 12, EstateKit.COURT);
			k.water(ax - 8, n.mid1 - 12, ax + 8, n.mid1 - 8, true);
		}
		k.signature(su, sv, () -> k.at(su + n.sig / 2, sv + n.sig / 2).with(Palette.of(k.roofed("white"))).pagoda(0, 0, 0, 3, 4));
		k.place("test", "The probe's test place", ax - 4, n.gate0, ax + 4, n.gate0 + 4);
		k.chest(ax + 3, k.y(ax + 3, n.gate0 + 2), n.gate0 + 2);
		k.beasts(ax - 3, n.gate0 + 2);
		k.lamp(ax + 5, n.mid0 + 14);
		k.hook("ledge", ax, k.y(ax, n.mid0 + 14), n.mid0 + 14);
		k.quarters(EstateKit.BOTH);
		k.close();
		return k.b;
	}

	/** MT_ESTATE_MAP: a picture of an estate's plan from above, four pixels a block, shaded by height. */
	static void estateMap(Blueprint b, int G, String file) {
		int W = 2 * G + 1, S = 4;
		java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W * S, W * S, java.awt.image.BufferedImage.TYPE_INT_RGB);
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			int base = b.levelled(x, z) ? b.gh(x, z) : 0, hy = base, rgb = 0x6f8f4f;
			BlockState hit = null;
			for (int y = base + 40; y >= base - 6 && hit == null; y--) { BlockState st = b.get(x, y, z); if (st != null && !st.isAir()) { hit = st; hy = y; } }
			if (hit == null && b.levelled(x, z)) { hit = b.top(x, z); hy = base - 1; }
			if (hit != null) rgb = hit.getBlock().defaultMapColor().col;
			double sh = Math.max(0.55, Math.min(1.3, 1 + hy * 0.03));
			int rr = Math.min(255, (int) (((rgb >> 16) & 255) * sh)), gg = Math.min(255, (int) (((rgb >> 8) & 255) * sh)), bb = Math.min(255, (int) ((rgb & 255) * sh));
			for (int dy = 0; dy < S; dy++) for (int dx = 0; dx < S; dx++) im.setRGB((x + G) * S + dx, (z + G) * S + dy, (rr << 16) | (gg << 8) | bb);
		}
		try { javax.imageio.ImageIO.write(im, "png", new java.io.File(file)); } catch (java.io.IOException ex) { System.out.println("no map: " + ex); }
	}

	/**
	 * 2.5.1.6 (P7): where the estate's road begins (Estates.roadEnd) against the gate the kit drew (EstateKit.GATE_KEY, in the
	 * kit's turned frame): on the middle of the opening, outside it, at the edge of the ground with the approach levelled all
	 * the way out to it, and pointing away from the estate. Null when it does, else the fault.
	 */
	static String roadEnd(WorldData.Site s, Blueprint b) {
		EstateSpec e = s.estate;
		int[] g = b.placed.get(EstateKit.GATE_KEY);
		if (g == null) return "road end: no gate recorded on the plan";
		int N = e.side - 1, axis = N / 2, q = Math.floorMod(e.gate, 4), G = e.ground;
		int[] o = EstateKit.origin(e.side, q);
		Frame f = Frame.of(b, Palette.natural()).at(o[0], 0, o[1]).turned(q);
		net.minecraft.core.Direction out = f.dir(net.minecraft.core.Direction.SOUTH);
		int ox = out.getStepX(), oz = out.getStepZ(), c = g[3], deep = g[2];
		// the opening's middle, in the plan, and the road's end there too
		int mx = f.bx(axis, c), mz = f.bz(axis, c);
		int[] r = Estates.roadEnd(s);
		int rx = r[0] - b.ox, rz = r[1] - b.oz;
		String at = "road end " + rx + "," + rz + " way " + r[2] + "," + r[3] + " for the gate at " + mx + "," + mz + " way " + ox + "," + oz;
		if (r[2] != ox || r[3] != oz) return at + ": it does not point away from the estate";
		int along = (rx - mx) * ox + (rz - mz) * oz, across = (rx - mx) * oz - (rz - mz) * ox;
		if (across != 0) return at + ": " + across + " off the middle of the opening";
		if (along <= deep) return at + ": not outside the opening";
		if (Math.max(Math.abs(rx), Math.abs(rz)) != G || Math.abs(rx * ox + rz * oz) != G) return at + ": not at the edge of the ground (" + G + ")";
		for (int k = deep + 1; k <= along; k++) if (!b.levelled(mx + ox * k, mz + oz * k)) return at + ": the approach stops " + k + " out";
		return null;
	}

	static int estate(String seat, int gate, boolean kit) { return estate(estateSite(seat, gate), kit, null); }

	/**
	 * The estate checks on a site made by {@link #estateSite}: 0 when they pass, else 1. drawn, when given, is handed the plan
	 * as first drawn and finished (the estate prints, EstatePrints, take their fingerprints from it).
	 */
	static int estate(WorldData.Site s, boolean kit, java.util.function.Consumer<Blueprint> drawn) {
		String seat = s.estate.seat;
		int gate = s.estate.gate;
		EstateSpec e = s.estate;
		Blueprint b;
		SectAudit.Report rep;
		long t0 = System.nanoTime(), t1;
		Blueprint.GEN.set(s.planV);
		try { b = kit ? exercise(s) : TownPlan.build(s); t1 = System.nanoTime(); rep = SectAudit.audit(s, null, b); b.finish(); }
		finally { Blueprint.GEN.remove(); }
		long ms = (t1 - t0) / 1_000_000;
		if (drawn != null) drawn.accept(b);
		List<String> fails = new ArrayList<>();
		String[] roles = {e.headRole, "heir", "steward", "office", "warden", "kin"};
		int[] need = {1, e.heirs, e.stewards, e.offices, e.wardens, e.kin};
		int people = 0, postN = 0;
		for (int i = 0; i < roles.length; i++) {
			people += need[i];
			int have = b.posts.getOrDefault(roles[i], List.of()).size();
			if (have < need[i]) fails.add(roles[i] + " has " + have + " posts for " + need[i]);
		}
		if (people != s.roster.size()) fails.add("the spec counts " + people + " people, the roster " + s.roster.size());
		for (BlueprintStyle.Building bd : b.buildings) if ("estate overflow".equals(bd.id)) fails.add("an overflow dorm at " + bd.ax + ", " + bd.az);
		// every post a person is given (quest hooks aside), in plan coordinates
		List<int[]> ps = new ArrayList<>();
		List<String> pr = new ArrayList<>();
		int hooks = 0;
		for (Map.Entry<String, List<int[]>> en : new TreeMap<>(b.posts).entrySet()) {
			if (en.getKey().startsWith("q:")) { hooks += en.getValue().size(); continue; }
			for (int[] p : en.getValue()) { ps.add(new int[]{p[0] - b.ox, p[1] - b.oy, p[2] - b.oz}); pr.add(en.getKey()); }
		}
		postN = ps.size();
		if (hooks < 1) fails.add("no quest hook");
		int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
		for (int[] p : ps) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); }
		if (ps.isEmpty()) { lo = 0; hi = 0; }
		int G = e.ground;
		List<int[]> heads = new ArrayList<>();
		for (int x = -G; x <= G; x++) for (int z = -G; z <= G; z++) for (int y = lo - 3; y <= hi + 12; y++) {
			BlockState st = b.get(x, y, z);
			if (st != null && st.getBlock() instanceof net.minecraft.world.level.block.BedBlock && st.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) heads.add(new int[]{x, y, z});
		}
		// a stone fort's hospital ward keeps ten beds that are no one's (Hou, EstateMartial.stoneFort)
		int ward = "stone_fort".equals(e.archetype) ? 10 : 0;
		if (heads.size() < s.roster.size() + ward) fails.add(heads.size() + " beds for " + s.roster.size() + " people" + (ward > 0 ? " and the ward's " + ward : ""));
		// closed water: no water cell on the ground's edge or beside a column the plan does not level (2.5.1.6, design 8.2)
		int[] wet = new int[2];
		int[] wetAt = new int[3];
		b.each((wx, wy, wz, v) -> {
			if (b.states.get((v & Blueprint.IDX) - 1).getFluidState().isEmpty()) return;
			int x = wx - b.ox, z = wz - b.oz;
			boolean open = Math.max(Math.abs(x), Math.abs(z)) >= G;
			for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (!b.levelled(x + d[0], z + d[1])) open = true;
			wet[0]++;
			if (open && wet[1]++ == 0) { wetAt[0] = x; wetAt[1] = wy - b.oy; wetAt[2] = z; }
		});
		if (wet[1] > 0) fails.add(wet[1] + " of " + wet[0] + " water cells open to the ground's edge or unlevelled land, the first at " + wetAt[0] + "," + wetAt[1] + "," + wetAt[2]);
		// nothing drawn dry that the world would wet: a step, rail or post that can hold water, drawn without it, beside the
		// plan's still water on two sides is filled by the game, and a second draw then differs (2.5.1.6 bench: the steps)
		int[] dry = new int[2];
		int[] dryAt = new int[3];
		String[] dryWhat = {""};
		b.each((wx, wy, wz, v) -> {
			BlockState st = b.states.get((v & Blueprint.IDX) - 1);
			if (!st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) return;
			dry[0]++;
			if (st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) return;
			int x = wx - b.ox, y = wy - b.oy, z = wz - b.oz, n = 0;
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				BlockState nb = b.get(x + d[0], y, z + d[1]);
				if (nb != null && nb.getFluidState().getType() == net.minecraft.world.level.material.Fluids.WATER) n++;
			}
			if (n >= 2 && dry[1]++ == 0) { dryAt[0] = x; dryAt[1] = y; dryAt[2] = z; dryWhat[0] = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath(); }
		});
		if (dry[1] > 0) fails.add(dry[1] + " of " + dry[0] + " cells that can hold water drawn dry beside water on two sides, the first at " + dryAt[0] + "," + dryAt[1] + "," + dryAt[2] + ", " + dryWhat[0]);
		java.util.Set<Block> hazards = java.util.Set.of(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE, Blocks.MAGMA_BLOCK, Blocks.CACTUS, Blocks.SWEET_BERRY_BUSH, Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.LAVA, Blocks.WITHER_ROSE, Blocks.POINTED_DRIPSTONE);
		boolean[] used = new boolean[heads.size()];
		for (int i = 0; i < ps.size(); i++) {
			int[] p = ps.get(i);
			for (int j = 0; j < i; j++) {
				int[] o = ps.get(j);
				if (Math.abs(o[1] - p[1]) < 3 && Math.max(Math.abs(o[0] - p[0]), Math.abs(o[2] - p[2])) < 2) fails.add(pr.get(i) + " post at " + p[0] + "," + p[1] + "," + p[2] + " within 2 of " + pr.get(j) + "'s");
			}
			BlockState at = b.get(p[0], p[1], p[2]), up = b.get(p[0], p[1] + 1, p[2]), under = b.get(p[0], p[1] - 1, p[2]);
			boolean firm = under != null ? !under.isAir() && !under.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() : b.levelled(p[0], p[2]) && b.gh(p[0], p[2]) == p[1];
			if ((at != null && !at.isAir()) || (up != null && !up.isAir()) || !firm) fails.add(pr.get(i) + " post at " + p[0] + "," + p[1] + "," + p[2] + " cannot be stood on (" + at + ", " + up + ", " + under + ")");
			boolean desk = false;
			for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { BlockState n = b.get(p[0] + d[0], p[1], p[2] + d[1]); if (n != null && n.is(Blocks.LECTERN)) desk = true; }
			if (!(desk && pr.get(i).equals("office")) && !pr.get(i).equals("warden")) {   // a warden stands at the gate, the bed in the lodge
				int found = -1, best = Integer.MAX_VALUE;
				for (int j = 0; j < heads.size(); j++) {
					int[] hd = heads.get(j);
					int dd = Math.abs(hd[0] - p[0]) + Math.abs(hd[2] - p[2]);
					if (!used[j] && hd[1] == p[1] && Math.max(Math.abs(hd[0] - p[0]), Math.abs(hd[2] - p[2])) <= 3 && dd < best) { best = dd; found = j; }
				}
				if (found < 0) fails.add(pr.get(i) + " post at " + p[0] + "," + p[1] + "," + p[2] + " has no bed of its own beside it"); else used[found] = true;
			}
			for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) for (int dy = -5; dy <= 5; dy++) {
				BlockState st = b.get(p[0] + dx, p[1] + dy, p[2] + dz);
				if (st != null && hazards.contains(st.getBlock())) fails.add(pr.get(i) + " post at " + p[0] + "," + p[1] + "," + p[2] + " has " + st.getBlock() + " within 5");
			}
		}
		if (e.side >= 140 && b.cells() > 2_000_000) fails.add(b.cells() + " cells, over 2,000,000");
		boolean zone = false;
		for (WorldData.Zone z : b.zones) if (z.name.equals("estate")) zone = true;
		if (!zone) fails.add("no estate zone");
		int signs = 0;
		for (List<Blueprint.Extra> l : b.extras.values()) for (Blueprint.Extra x : l) if (x.kind().startsWith("sign:")) signs++;
		if (signs != ("closed".equals(e.openness) ? 0 : 1)) fails.add(signs + " sign hooks for a " + e.openness + " estate");
		if (rep.total() != 0) { fails.add("audit: " + rep.summary()); fails.addAll(rep.lines); }
		String road = roadEnd(s, b);
		if (road != null) fails.add(road);
		long d1 = estateDigest(b, G), d2;
		if (kit) { Blueprint.GEN.set(s.planV); try { d2 = estateDigest(exercise(s).finish(), G); } finally { Blueprint.GEN.remove(); } }
		else d2 = estateDigest(Sites.draw(s), G);
		if (System.getenv("MT_ESTATE_MAP") != null) estateMap(b, G, System.getenv("MT_ESTATE_MAP") + "/estate-" + seat + "-" + gate + (kit ? "-kit" : "") + ".png");
		if (System.getenv("MT_ESTATE_DEBUG") != null) {
			// the levelled ground along the axis, from the back to the forecourt, and the stairs and parapets drawn
			EstateKit k = new EstateKit(s);
			StringBuilder sb = new StringBuilder("  axis:");
			int stairs = 0, walls = 0, last = Integer.MIN_VALUE;
			for (int v = 0; v < k.N + 6; v++) { int[] pp = k.plan(k.axis, v); int g = b.levelled(pp[0], pp[1]) ? b.gh(pp[0], pp[1]) : -99; if (g != last) { sb.append(' ').append(v).append('=').append(g); last = g; } }
			for (int x = -G; x <= G; x++) for (int z = -G; z <= G; z++) if (b.levelled(x, z)) {
				BlockState st = b.get(x, b.gh(x, z), z);
				if (st != null && st.is(Blocks.STONE_BRICK_STAIRS)) stairs++;
				if (st != null && st == k.wallPal.wall() && k.inside(x, z) == null) walls++;
			}
			System.out.println(sb + "; stair blocks on the ground " + stairs + ", wall blocks standing on it " + walls);
		}
		if (d1 != d2) fails.add("a second draw differs");
		System.out.printf(java.util.Locale.ROOT, "estate %s gate %d: side %d, %d people, %d cells, plan %d ms, %d beds, %d posts, %d hooks, %d buildings, audit %d, same twice %s: %s%n",
			seat, gate, e.side, s.roster.size(), b.cells(), ms, heads.size(), postN, hooks, b.buildings.size(), rep.total(), d1 == d2 ? "yes" : "no", fails.isEmpty() ? "OK" : "FAIL");
		for (int i = 0; i < Math.min(30, fails.size()); i++) System.out.println("  " + fails.get(i));
		return fails.isEmpty() ? 0 : 1;
	}

	static int peak(boolean map) {
		WorldData.Site site = new WorldData.Site();
		site.id = "peak"; site.kind = "peak"; site.seed = 12345; site.planV = 8;
		Blueprint.GEN.set(8);
		Blueprint b = PeakPlan.build(site);
		int bad = 0;
		int T = PeakPlan.TOP;
		for (String role : new String[]{"peak_judge", "peak_fighter", "peak_seat"}) {
			int n = b.posts.getOrDefault(role, List.of()).size();
			int want = role.equals("peak_judge") ? 1 : role.equals("peak_fighter") ? 2 : 30;
			System.out.println(role + ": " + n);
			if (n != want) { System.out.println("  wanted " + want); bad++; }
		}
		for (WorldData.Zone z : b.zones) System.out.println("zone " + z.name + " x " + z.x0 + ".." + z.x1 + " y " + z.y0 + ".." + z.y1 + " z " + z.z0 + ".." + z.z1);
		// every post stands on something and has two free blocks above it
		for (var e : b.posts.entrySet()) for (int[] q : e.getValue()) {
			BlockState here = b.get(q[0], q[1], q[2]), up = b.get(q[0], q[1] + 1, q[2]);
			BlockState under = b.get(q[0], q[1] - 1, q[2]);
			boolean seat = e.getKey().equals("peak_seat");
			if (!seat && here != null && !here.isAir()) { System.out.println("  a " + e.getKey() + " post is inside " + here.getBlock()); bad++; }
			if (!seat && up != null && !up.isAir()) { System.out.println("  a " + e.getKey() + " post has no head room"); bad++; }
			boolean ground = under != null && !under.isAir() || b.gh(q[0], q[2]) >= q[1];
			if (!seat && !ground) { System.out.println("  a " + e.getKey() + " post at " + q[0] + "," + q[1] + "," + q[2] + " stands on nothing"); bad++; }
		}
		// walk: from the grass round the foot to the middle of the ring
		int H = PeakPlan.HALF;
		int[][] sh = new int[2 * H + 1][2 * H + 1];
		boolean[][] wall = new boolean[2 * H + 1][2 * H + 1];
		for (int z = -H; z <= H; z++) for (int x = -H; x <= H; x++) {
			int h = b.gh(x, z);
			boolean block = false;
			for (int y = T + 4; y >= 0; y--) {
				BlockState s = b.get(x, y, z);
				if (s == null || s.isAir()) continue;
				if (s.getBlock() instanceof net.minecraft.world.level.block.FenceBlock || s.getBlock() instanceof net.minecraft.world.level.block.WallBlock) { block = true; h = Math.max(h, y + 1); break; }
				if (s.getBlock() instanceof net.minecraft.world.level.block.FenceGateBlock) { h = Math.max(h, y); break; }
				if (s.getBlock() instanceof net.minecraft.world.level.block.SlabBlock || s.getBlock() instanceof net.minecraft.world.level.block.StairBlock || s.getBlock() instanceof net.minecraft.world.level.block.LanternBlock) continue;
				h = Math.max(h, y + 1); break;
			}
			sh[z + H][x + H] = h; wall[z + H][x + H] = block;
		}
		boolean[][] seen = new boolean[2 * H + 1][2 * H + 1];
		java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
		for (int z = -H; z <= H; z++) for (int x = -H; x <= H; x++) {
			double d = Math.sqrt(x * x + z * z);
			if (d >= H - 2.5 && d <= H - 1.5 && sh[z + H][x + H] == 0 && !wall[z + H][x + H]) { seen[z + H][x + H] = true; q.add(new int[]{x, z}); }
		}
		while (!q.isEmpty()) {
			int[] c = q.poll();
			for (int[] dd : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int nx = c[0] + dd[0], nz = c[1] + dd[1];
				if (nx < -H || nx > H || nz < -H || nz > H || seen[nz + H][nx + H] || wall[nz + H][nx + H]) continue;
				int dh = sh[nz + H][nx + H] - sh[c[1] + H][c[0] + H];
				if (dh > 1 || dh < -3) continue;
				seen[nz + H][nx + H] = true; q.add(new int[]{nx, nz});
			}
		}
		int reached = 0;
		for (int[] spot : new int[][]{{0, 0}, {0, 15}, {-4, 0}, {4, 0}, {0, -15}, {0, -11}}) {
			boolean ok = seen[spot[1] + H][spot[0] + H];
			System.out.println("reached (" + spot[0] + ", " + spot[1] + ") from the foot: " + ok + " at height " + sh[spot[1] + H][spot[0] + H]);
			if (!ok) bad++; else reached++;
		}
		if (map) {
			for (int z = -24; z <= 24; z++) {
				StringBuilder sb = new StringBuilder();
				for (int x = -24; x <= 24; x++) {
					BlockState s = null;
					for (int y = T + 14; y >= T - 2 && (s == null || s.isAir()); y--) s = b.get(x, y, z);
					sb.append(s == null || s.isAir() ? (seen[z + H][x + H] ? '.' : ' ') : s.getBlock() instanceof net.minecraft.world.level.block.StairBlock ? 's' : s.getBlock() instanceof net.minecraft.world.level.block.FenceBlock || s.getBlock() instanceof net.minecraft.world.level.block.WallBlock ? '#' : s.getBlock() instanceof net.minecraft.world.level.block.LanternBlock ? 'l' : 'x');
				}
				System.out.println(sb);
			}
			System.out.println("heights along x = 0 (z -44 to 44, step 4):");
			StringBuilder hs = new StringBuilder();
			for (int z = -H; z <= H; z += 4) hs.append(sh[z + H][H]).append(' ');
			System.out.println(hs);
		}
		System.out.println(bad == 0 ? "PEAK OK" : "PEAK: " + bad + " problems");
		return bad;
	}

	/** Outside the game no tags are loaded: bind the few the engine asks of blocks (logs, leaves, dirt, what fluids wash away) from block names. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void bindTags() throws Exception {
		var reg = (net.minecraft.core.MappedRegistry) BuiltInRegistries.BLOCK;
		java.util.Map<net.minecraft.tags.TagKey, java.util.List> m = new java.util.HashMap<>();
		java.util.function.BiConsumer<net.minecraft.tags.TagKey, String> add = (tag, suffix) -> {
			java.util.List l = new ArrayList();
			for (Object h : reg.listElements().toList()) { var ref = (net.minecraft.core.Holder.Reference) h; String n = ref.key().identifier().getPath(); for (String x : suffix.split(",")) if (n.endsWith(x)) { l.add(ref); break; } }
			m.put(tag, l);
		};
		add.accept(net.minecraft.tags.BlockTags.LOGS, "_log,_stem,_wood,_hyphae");
		add.accept(net.minecraft.tags.BlockTags.LEAVES, "_leaves");
		add.accept(net.minecraft.tags.BlockTags.DIRT, "dirt,grass_block,podzol,mycelium");
		add.accept(net.minecraft.tags.BlockTags.WASHED_AWAY_BY_FLUIDS, "_torch,_carpet,_flower,grass,fern");
		// bind each block's own holder to the tags it is in (every holder must be bound, even to none)
		java.lang.reflect.Method bind = null;
		for (var meth : net.minecraft.core.Holder.Reference.class.getDeclaredMethods()) if (meth.getName().equals("bindTags") && meth.getParameterCount() == 1) bind = meth;
		if (bind == null) throw new IllegalStateException("no bindTags on Holder.Reference");
		bind.setAccessible(true);
		java.util.Map<Object, java.util.List> per = new java.util.IdentityHashMap<>();
		for (var e : m.entrySet()) for (Object h : e.getValue()) per.computeIfAbsent(h, k -> new ArrayList()).add(e.getKey());
		for (Object h : reg.listElements().toList()) bind.invoke(h, per.getOrDefault(h, new ArrayList()));
	}

	private static boolean structural(BlockState s) {
		return s.isAir() || s.is(Blocks.BARRIER);
	}

	static int report(Piece p, Palette pal, boolean map) {
		Blueprint b = Blueprint.wild(0, 0, 0, -p.w(), -p.d() - 8, p.w(), 8, 7);
		b.roofs = roofs;
		Frame f = Frame.of(b, pal);
		Lot lot = new Lot();
		lot.index = 0;
		p.draw(f, lot);
		int top = 0;
		for (int y = 0; y < 40; y++) for (int z = -p.d(); z <= 0; z++) for (int x = -p.w() / 2; x <= p.w() / 2; x++) { BlockState s = b.get(x, y, z); if (s != null && !s.isAir()) top = y; }
		// the interior: the cells inside the hall walls on the ground floor (the walls are a wall block or a pillar on the plinth row)
		int mism = 0, items = 0, cells = 0, blocked = 0;
		int x1 = 0, z0 = 0, z1 = 0;
		String id = p.id();
		int in = id.equals("hall") || id.equals("leader") || id.equals("veinrooms") ? 3 : 2;
		boolean enclosed = id.matches("mission|shrine|vault|alchemy|forge|innerrooms\\d|dining\\d|outerdorm\\d?|coreyard\\d|grand\\d|seclusion\\d|teahouse|hall|leader|veinrooms|peak\\d");
		x1 = (p.w() - 1) / 2 - in - 1; z0 = -p.d() + in + 1; z1 = -in - 2;
		if (id.startsWith("peak")) { x1 = p.w() / 2 - 4; z0 = -p.d() + 4; z1 = -(p.d() - 3) + (p.d() >= 25 ? 11 : 7) - 1; }
		Map<String, Integer> kinds = new TreeMap<>();
		if (enclosed) {
			int hmax = Math.min(top, 5);
			for (int z = z0; z <= z1; z++) for (int x = -x1; x <= x1; x++) {
				cells++;
				for (int y = 1; y <= hmax; y++) {
					BlockState s = b.get(x, y, z), m = b.get(-x, y, z);
					if (s != null && !s.isAir()) {
						Block bl = s.getBlock();
						boolean lamp = bl == Blocks.LANTERN || bl == Blocks.SOUL_LANTERN;
						boolean lightPlace = lamp && s.hasProperty(net.minecraft.world.level.block.LanternBlock.HANGING) && s.getValue(net.minecraft.world.level.block.LanternBlock.HANGING);
						if (!lightPlace) { items++; kinds.merge(BuiltInRegistries.BLOCK.getKey(bl).getPath(), 1, Integer::sum); }
					}
					Block a = s == null ? Blocks.AIR : s.getBlock(), c = m == null ? Blocks.AIR : m.getBlock();
					if (a != c && !(a instanceof net.minecraft.world.level.block.BedBlock) && !(c instanceof net.minecraft.world.level.block.BedBlock)) mism++;
				}
			}
			// the way in: x -1 to 1, the three cells in front of the door inside, floor level and 2 high
			for (int z = z1; z >= z1 - 2; z--) for (int x = -1; x <= 1; x++) for (int y = 1; y <= 2; y++) { BlockState s = b.get(x, y, z); if (s != null && !s.isAir() && !s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() && s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).max(net.minecraft.core.Direction.Axis.Y) > 0.1) blocked++; }
		}
		boolean ok = !enclosed || (items * 12 >= cells && mism == 0 && blocked == 0);
		System.out.printf("%-12s %2dx%-2d  %s cells %3d items %3d (%.1f per 12) mirror mismatches %3d blocked %d%s%n", p.id(), p.w(), p.d(), enclosed ? "in " : "open", cells, items, cells == 0 ? 0 : 12.0 * items / cells, mism, blocked, ok ? "" : "   <-- CHECK");
		if (!kinds.isEmpty() && map) System.out.println("   " + kinds);
		if (map) {
			for (int y : p.id().startsWith("pavilion") ? new int[]{1, 3, 4, 5, 6, 7, 8, 9} : new int[]{1, 2, 3}) {
				System.out.println("   y=" + y);
				for (int z = -p.d(); z <= 0; z++) {
					StringBuilder sb = new StringBuilder("   ");
					for (int x = -p.w() / 2; x <= p.w() / 2; x++) sb.append(glyph(b.get(x, y, z)));
					System.out.println(sb);
				}
			}
		}
		return ok ? 0 : 1;
	}

	/** The piece as plan generation 3 draws it in each court (flat, vaulted, with storeys and balconies), audited by the engine's own checks (SectAudit). */
	static int style(Piece p, Palette pal) {
		int bad = 0;
		for (int tier = 0; tier <= 3; tier++) {
			BlueprintStyle.Look lk = BlueprintStyle.of(3, tier, p.id());
			if (lk == null) continue;
			Blueprint b = Blueprint.wild(0, 0, 0, -p.w() - 8, -p.d() - 14, p.w() + 8, 14, 7);
			b.roofs = roofs; b.v = 3; b.look = lk; b.drawing = p.id();
			Frame f = Frame.of(b, pal);
			Lot lot = new Lot();
			lot.index = 0;
			try { p.draw(f, lot); } catch (RuntimeException e) { System.out.println("  " + p.id() + " in tier " + tier + ": " + e); if (bad == 0) e.printStackTrace(System.out); bad++; continue; }
			SectAudit.Report r = new SectAudit.Report(p.id() + "@" + tier);
			for (BlueprintStyle.Building bd : b.buildings) { bd.tier = tier; SectAudit.building(r, b, bd); }
			if (r.buildings == 0) continue;
			int faults = r.total();
			if (faults > 0) System.out.println("   tier " + tier + " " + p.id() + ": " + lk.storeys() + " storeys, " + r.summary().replaceAll("^[^:]*: ", "").replaceAll(", [a-z ]* 0", "") + "   <-- CHECK");
			else if (lk.storeys() > 1) System.out.println("   tier " + tier + " " + p.id() + ": " + lk.storeys() + " storeys, audit clean");
			for (String l : r.lines) System.out.println("      " + l);
			if (faults > 0) bad++;
		}
		return bad;
	}

	private static boolean isOpen(Blueprint b, int x, int y, int z) { BlockState s = b.get(x, y, z); return s == null || s.isAir() || !s.isSolidRender(); }

	private static char glyph(BlockState s) {
		if (s == null || s.isAir()) return '.';
		Block b = s.getBlock();
		String n = BuiltInRegistries.BLOCK.getKey(b).getPath();
		if (n.contains("bed")) return 'B';
		if (n.contains("chest")) return 'c';
		if (n.contains("barrel")) return 'b';
		if (n.contains("bookshelf")) return 'S';
		if (n.contains("lectern")) return 'L';
		if (n.contains("lantern")) return 'l';
		if (n.contains("stairs")) return '<';
		if (n.contains("slab")) return '_';
		if (n.contains("fence") || n.contains("bars")) return '#';
		if (n.contains("furnace") || n.contains("smoker")) return 'F';
		if (n.contains("mat") || n.contains("carpet") || n.contains("bath")) return 'm';
		if (n.contains("banner")) return 'P';
		if (n.contains("door")) return 'D';
		if (n.contains("pillar") || n.contains("log") || n.contains("stem") || n.contains("bamboo_block")) return '|';
		if (s.isSolidRender()) return '█';
		return '*';
	}
}
