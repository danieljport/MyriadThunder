package com.myriadthunder.world;

import com.myriadthunder.core.SectForms;
import com.myriadthunder.core.SectLand;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * 2.4.46: the courts of the fire and water sects in a world with the sect lands (Daniel 2026-11-19). The sect stands
 * at the heart of its lands, and its plot is given by {@link SectLand#court} instead of drawn: on a volcano the outer
 * sect at the foot, the inner on the lower slope, the core on the upper, the elders on the rim's peaks and the leader
 * on the dais in the caldera (a causeway over the lava); round a lake the outer sect on the land, the inner on the
 * shore and on piers over the shallows, the core on the ring of islands, the elders on the small islands and the
 * leader on the central island, bridges between. A site is shaped when it carries its world's lands seed
 * ({@code WorldData.Site.lands}); no site of an older world does, so their plans do not change.
 */
public final class SectCourts {
	private SectCourts() {}

	/** The land a shaped site stands at the heart of, or null for every other site. */
	public static SectLand.Land land(WorldData.Site s) {
		if (s == null || s.lands == 0 || s.sect == null) return null;
		for (SectLand.Land l : SectLandFunction.lands(s.lands, s.landsV)) if (s.sect.equals(l.sect())) return l;
		return null;
	}

	/** A sect's land in a world with the sect lands, or null (another world, or a sect without one). */
	public static SectLand.Land landOf(ServerLevel lv, String sect) {
		if (!Landforms.sectLands(lv.getChunkSource().getGenerator())) return null;
		for (SectLand.Land l : SectLandFunction.lands(lv)) if (sect.equals(l.sect())) return l;
		return null;
	}

	/** The generation of a world's lands (what a site keeps with the seed). */
	public static int version(ServerLevel lv) { return Landforms.landsV(lv.getChunkSource().getGenerator()); }

	/** Whether a site's courts are given by its land (a fire or water sect's), not drawn. */
	public static boolean shaped(WorldData.Site s) { SectLand.Land l = land(s); return l != null && l.shaped(); }

	/** The lands seed of a world (what a shaped site keeps). */
	public static long seed(ServerLevel lv) {
		return SectLandFunction.seedOf(lv.getChunkSource().randomState().getOrCreateRandomFactory(SectLandFunction.ID));
	}

	/** † The plot's spec for given courts: 300 blocks round (the plot's own frame), steps as steep as the volcano needs, decks over the lake. */
	public static void shape(BlueprintPlot.Spec sp, WorldData.Site s, SectLand.Land l) {
		sp.area = 172_000;          // BlueprintSect.half gives 316: room for COURT_R and the outline's roughness
		sp.stretch = 1.0;
		sp.peaks = SectLand.PEAKS;
		SectForms.Form fm = SectForms.form(l);
		if (fm.ordinal() >= SectForms.Form.MOUND.ordinal() && l.kind() == SectLand.Kind.PLAIN) { sp.lift = new int[]{0, 0, 0, 0}; sp.peakLift = 0; }   // 2.4.50: the levels are the land's own (the forms of lands generation 3)
		if (l.kind() == SectLand.Kind.FIRE) sp.maxStep = 24;
		else if (l.kind() == SectLand.Kind.PLAIN) sp.maxStep = switch (SectForms.form(l)) {   // 2.4.49 † how steep each form's terraces may step
			case PEAK, PIT, CIRQUE, RIDGE -> 24;
			case MESA -> 13;
			default -> 12;
		};
		else { sp.floor = SectLand.SEA + 1 - s.y; sp.crags = false; sp.peakLift = 4; }
		List<double[]> seeds = SectLand.courtSeeds(l);
		sp.shape = new BlueprintPlot.Shape() {
			@Override public int zone(int x, int z) { return SectLand.court(l, x, z); }
			@Override public List<double[]> seeds() { return seeds; }
			@Override public boolean covered(int x, int z) { return SectForms.covered(l, x, z); }
			@Override public int floor(int x, int z) {
				int f = l.kind() == SectLand.Kind.PLAIN ? SectForms.floor(l, l.x() + x, l.z() + z) : SectLand.lavaFloor(l, l.x() + x, l.z() + z);
				return f == Integer.MIN_VALUE ? f : f - s.y;
			}
		};
	}

	/** The land's height under a place of a shaped site's plot, over the site's level. */
	public static int height(WorldData.Site s, SectLand.Land l, int x, int z) {
		double sunk = SectForms.sunk(l, x, z);   // 2.4.50: a sunken court's floor, under the land
		return (int) Math.round(Double.isNaN(sunk) ? SectLand.at(List.of(l), l.x() + x, l.z() + z)[0] : sunk) - s.y;
	}

	/** 2.4.50: the land's own surface over a place of a shaped site's plot (over a sunken court, the rock that roofs it), over the site's level. */
	public static int surface(WorldData.Site s, SectLand.Land l, int x, int z) {
		return (int) Math.round(SectLand.at(List.of(l), l.x() + x, l.z() + z)[0]) - s.y;
	}

	/** A shaped site's survey: the lands' own heights (Fable 74 P2: no generator asked), every STEP blocks, never under the sea. */
	public static int[] survey(WorldData.Site s, SectLand.Land l, int half) {
		int n = 2 * half / BlueprintSect.STEP + 1;
		int[] h = new int[n * n];
		for (int j = 0; j < n; j++) for (int i = 0; i < n; i++)
			h[i + j * n] = Math.max(SectLand.SEA + 1, (int) Math.round(SectLand.at(List.of(l), s.x - half + i * BlueprintSect.STEP, s.z - half + j * BlueprintSect.STEP)[0]));
		return h;
	}

	/** Whether a square of land of this half-width comes into a sect's lands or onto a wild volcano (no other place is sited there). */
	public static boolean barred(ServerLevel lv, int x, int z, int half) {
		if (!Landforms.sectLands(lv.getChunkSource().getGenerator())) return false;
		for (SectLand.Land l : SectLandFunction.lands(lv)) {
			if (l.kind() != SectLand.Kind.WILD) { if (Math.hypot(x - l.x(), z - l.z()) < l.reach() + half) return true; continue; }
			for (SectLand.Volcano v : l.volcanoes()) if (Math.hypot(x - v.x(), z - v.z()) < v.r() + 60 + half * 1.42) return true;
		}
		return false;
	}
}
