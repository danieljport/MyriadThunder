package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.SectText;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Finding one's way in a sect (sect plan phase 2): the court's title on crossing into it (O13), the gate guard who
 * lights the way to a place (O6), and the slow ring of light over a formation that is working (O26).
 */
public final class SectGuide {
	private SectGuide() {}

	static final String P = Lang.NS;
	/** How long a court's title waits before it is shown again: five minutes outside that court. */
	static final long AGAIN = 5 * 60 * 20;
	/** How long the lights of a way last (O6): forty seconds. */
	static final long TRAIL = 40 * 20;
	/** How near a formation must be to show its ring (O26). */
	static final int RING_REACH = 24;

	/** A lit way: points {x, y, z} from the start to the place, and the game time it fades. */
	record Trail(List<double[]> pts, long until) {}

	static final Map<UUID, Trail> TRAILS = new HashMap<>();

	public static void tick(MinecraftServer server) {
		int tc = server.getTickCount();
		if (tc % 10 == 6 && !TRAILS.isEmpty()) trails(server);
		if (tc % 20 == 11) rings(server);
	}

	/* ------------------------------------------------------------------ O13 the court's title */

	/**
	 * Called with the watch (every half second) while a player is on a sect's site: on crossing into a court, its
	 * name as a title and the sect's as the subtitle, unless the player was in that court of this sect within the
	 * last five minutes. A hidden sect the player cannot see stays silent.
	 */
	static void court(ServerPlayer p, ServerLogic.Live L, WorldData.Site s, boolean seen) {
		BlockPos bp = p.blockPosition();
		Sites.Tier t = Sites.tierAt(p.level(), bp.getX(), bp.getY(), bp.getZ());
		int tier = t == null || !t.site().id.equals(s.id) ? -1 : Math.max(0, Math.min(3, t.tier()));
		long now = p.level().getGameTime();
		if (!s.id.equals(L.courtSite)) { L.courtSite = s.id; java.util.Arrays.fill(L.courtAt, Long.MIN_VALUE / 2); L.court = -1; }
		if (tier != L.court && tier >= 0 && seen && now - L.courtAt[tier] > AGAIN) title(p, s, tier);
		L.court = tier;
		if (tier >= 0) L.courtAt[tier] = now;
	}

	/** Leaving every site: the next court entered is a new crossing. */
	static void away(ServerLogic.Live L) { L.court = -1; }

	static void title(ServerPlayer p, WorldData.Site s, int tier) {
		Component sub = s.sect != null ? Component.translatable(P + "sect." + s.sect) : Component.literal(s.name);
		p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 15));
		p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(SectText.court(tier))));
	}

	/** The label of the court at a place in a sect (O14), encoded for the client, or null outside every court. */
	static String courtLabel(ServerLevel lv, BlockPos pos) {
		Sites.Tier t = Sites.tierAt(lv, pos.getX(), pos.getY(), pos.getZ());
		return t == null ? null : Lang.k(SectText.court(t.tier()));
	}

	/* ------------------------------------------------------------------ O6 the guide */

	/** A gate guard's offers: the trial to a visitor who may join, every place to the sect's own. */
	static void offer(SectLife.Talk t, Cultivator c, WorldData.Site s, boolean member) {
		if (!member) {
			t.say(Lang.k(P + "guide.visitor"));
			t.opt(Lang.k(P + "guide.ask.trial"), null, true, q -> lead(q, s, "trial"));
			return;
		}
		t.say(Lang.k(P + "guide.member"));
		places(t, c, s, null);
	}

	/** The places a member may be shown: those the sect has, and whose court their rank may enter. */
	static void places(SectLife.Talk t, Cultivator c, WorldData.Site s, ServerPlayer p) {
		for (String place : SectText.PLACES) {
			if (place.equals("dorm") && c.rank > Data.RANK_CORE) continue;
			if (!place.equals("dorm") && !place.equals("trial") && !place.equals("tokenhall") && !place.equals("dining") && placeZone(s, place) == null) continue;
			WorldData.Zone z = placeZone(s, place);
			if (z != null && z.minRank > c.rank) continue;
			t.opt(Lang.k(P + "guide.ask." + place), null, true, q -> lead(q, s, place));
		}
	}

	/** 2.4.18: the residence token, shift and use: the guard's places, and what each rank asks. */
	public static void tokenMenu(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		SectLife.Talk t = new SectLife.Talk(s.name, null);
		t.say(Lang.k(P + "guide.token"));
		places(t, c, s, p);
		t.opt(Lang.k(P + "guide.ask.ranks"), null, true, q -> ranks(q, s));
		SectLife.show(p, t);
	}

	static void ranks(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		Data.Sect S = Data.sect(s.sect);
		List<String> out = new ArrayList<>();
		out.add(Lang.k(P + "guide.ranks"));
		for (int r = Data.RANK_INNER; r <= Data.RANK_GRAND; r++) {
			Data.Rank R = Data.RANKS[r];
			out.add(Lang.k(P + "guide.rank", R.name(), S == null ? "" : com.myriadthunder.core.Rules.realmNeed(c, S, r), Math.round(R.merit())));
		}
		if (c.sect != null && c.sect.equals(s.sect)) out.add(Lang.k(P + "guide.rank.you", Data.RANKS[Math.max(0, Math.min(Data.RANKS.length - 1, c.rank))].name(), Math.round(c.meritEarned)));
		SectLife.note(p, s.name, out.toArray(new String[0]));
	}

	/** The zone a place names, where the place is a zone of the sect's plan. */
	static WorldData.Zone placeZone(WorldData.Site s, String place) {
		return switch (place) {
			case "hall", "alchemy", "veinrooms" -> zone(s, place);
			case "docks" -> SectDock.zone(s);
			case "lecture" -> first(zone(s, "pavilion"), zone(s, "lecture"));
			case "library" -> zone(s, "library0");
			case "vault", "mission" -> zone(s, place);
			default -> null;
		};
	}

	static WorldData.Zone first(WorldData.Zone a, WorldData.Zone b) { return a != null ? a : b; }

	/** Light the way from the player to a place of the sect, and say where it lies. */
	static void lead(ServerPlayer p, WorldData.Site s, String place) {
		double[] to = target(s, place, ServerLogic.get(p), p);
		List<double[]> pts = light(p, s, place);
		if (pts == null) { SectLife.note(p, s.name, Lang.k(P + "guide.none")); return; }
		double len = 0;
		for (int i = 1; i < pts.size(); i++) len += Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[2] - pts.get(i - 1)[2]);
		long shown = Math.max(10, Math.round(len / 10) * 10);
		String dir = WorldData.direction(p.getX(), p.getZ(), to[0], to[1]);
		SectLife.note(p, s.name, Lang.k(P + "guide.answer", Lang.k(P + "guide.place." + place), dir, shown));
	}

	/** Light the way from the player to a place of the sect for forty seconds; the lit points, or null if the place is not known. */
	public static List<double[]> light(ServerPlayer p, WorldData.Site s, String place) {
		double[] to = target(s, place, ServerLogic.get(p), p);
		if (to == null) return null;
		List<double[]> pts = way(p.level(), s, p.getX(), p.getZ(), to);
		TRAILS.put(p.getUUID(), new Trail(pts, p.level().getGameTime() + TRAIL));
		return pts;
	}

	/** Where a place of the sect is: {x, z} in the world, or null. */
	static double[] target(WorldData.Site s, String place, Cultivator c, ServerPlayer p) {
		switch (place) {
			case "trial" -> {
				WorldData.Zone z = zone(s, "trialcourt");
				if (z != null) return centre(z);
				for (Roster.Member m : s.roster) if (!m.dead && "examiner".equals(m.role) && m.hasPost) return new double[]{m.px + 0.5, m.pz + 0.5};
				return centre(zone(s, "ring"));
			}
			case "library" -> { return centre(zone(s, "library0")); }
			case "vault", "mission", "hall", "alchemy", "veinrooms", "docks", "lecture" -> { return centre(placeZone(s, place)); }
			case "dining" -> {
				WorldData.Zone best = null;
				double bd = Double.MAX_VALUE;
				for (WorldData.Zone z : zones(s)) {
					if (!z.name.startsWith("dining") || z.minRank > c.rank) continue;
					double d = Math.hypot(z.cx() - p.getX(), z.cz() - p.getZ());
					if (d < bd) { bd = d; best = z; }
				}
				return centre(best);
			}
			case "tokenhall" -> {
				WorldData.Zone z = zone(s, "tokenhall");
				if (z != null) return centre(z);
				for (Roster.Member m : s.roster) if (!m.dead && "registrar".equals(m.role) && m.hasPost) return new double[]{m.px + 0.5, m.pz + 0.5};
				return centre(zone(s, "mission"));
			}
			case "dorm" -> {
				// a player's own bed, once the registrar has given them one (2.4.10)
				WorldData wd = WorldData.peek();
				WorldData.Claim cl = wd == null || p == null ? null : Residence.of(wd, p.getUUID());
				if (cl != null && cl.site.equals(s.id)) return new double[]{cl.bx + 0.5, cl.bz + 0.5};
				double[] best = null;
				double bd = Double.MAX_VALUE;
				for (Roster.Member m : s.roster) {
					if (m.dead || m.rank != c.rank) continue;
					double d = Math.hypot(m.hx - p.getX(), m.hz - p.getZ());
					if (d < bd) { bd = d; best = new double[]{m.hx + 0.5, m.hz + 0.5}; }
				}
				return best;
			}
			default -> { return null; }
		}
	}

	/** The site's zones, or its plan's where the site has none of its own (a sect with nobody in it, such as the showcase). */
	static List<WorldData.Zone> zones(WorldData.Site s) {
		if (!s.zones.isEmpty()) return s.zones;
		Blueprint b = Sites.planSoon(s);
		return b == null ? s.zones : b.zones;
	}

	static WorldData.Zone zone(WorldData.Site s, String name) { for (WorldData.Zone z : zones(s)) if (z.name.equals(name)) return z; return null; }

	/** A zone as a place to go: its middle, and its box (world x0, z0, x1, z1) so the way can end at its door. */
	static double[] centre(WorldData.Zone z) { return z == null ? null : new double[]{z.cx() + 0.5, z.cz() + 0.5, z.x0, z.z0, z.x1, z.z1}; }

	/**
	 * The lit way from (fx, fz) to (tx, tz): along the plot's paths where the sect has a plot and they join the two,
	 * else straight. A point every two blocks, at the height of the ground there.
	 */
	static List<double[]> way(ServerLevel lv, WorldData.Site s, double fx, double fz, double[] to) {
		double tx = to[0], tz = to[1];
		List<double[]> out = new ArrayList<>();
		BlueprintPlot plot = Sites.plotted(s) ? BlueprintSect.plotSoon(s) : null;
		List<int[]> cells = null;
		if (plot != null) {
			int[] a = BlueprintSect.local(s, (int) Math.floor(fx), (int) Math.floor(fz));
			int[] b0 = BlueprintSect.local(s, (int) Math.floor(to.length > 2 ? to[2] : tx), (int) Math.floor(to.length > 2 ? to[3] : tz));
			int[] b1 = BlueprintSect.local(s, (int) Math.floor(to.length > 2 ? to[4] : tx), (int) Math.floor(to.length > 2 ? to[5] : tz));
			cells = plot.route(a[0], a[1], b0[0], b0[1], b1[0], b1[1]);
		}
		if (cells != null) {
			for (int i = 0; i < cells.size(); i += 2) {
				int[] c = cells.get(i), w = BlueprintSect.world(s, c[0], c[1]);
				out.add(new double[]{w[0] + 0.5, ground(lv, w[0], w[1], s.y + plot.heightAt(c[0], c[1])), w[1] + 0.5});
			}
			// the last steps from the way to the door
			int[] last = cells.get(cells.size() - 1), w = BlueprintSect.world(s, last[0], last[1]);
			straight(lv, out, w[0] + 0.5, w[1] + 0.5, tx, tz);
		} else straight(lv, out, fx, fz, tx, tz);
		return out;
	}

	private static void straight(ServerLevel lv, List<double[]> out, double fx, double fz, double tx, double tz) {
		double d = Math.hypot(tx - fx, tz - fz);
		int n = Math.max(1, (int) Math.round(d / 2));
		for (int i = 1; i <= n; i++) {
			double x = fx + (tx - fx) * i / n, z = fz + (tz - fz) * i / n;
			out.add(new double[]{x, ground(lv, (int) Math.floor(x), (int) Math.floor(z), Integer.MIN_VALUE), z});
		}
	}

	/**
	 * The height to light a column at: the top of the ground, or the plot's ground (world y; MIN_VALUE: none) where
	 * a roof (a gatehouse) stands over the way or the chunk is not here.
	 */
	private static double ground(ServerLevel lv, int x, int z, int level) {
		int top = lv.getChunkSource().getChunkNow(x >> 4, z >> 4) != null ? lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : level;
		if (top == Integer.MIN_VALUE) top = lv.getSeaLevel();
		int y = level == Integer.MIN_VALUE || Math.abs(top - level) <= 3 ? top : level;
		return y + 0.4;
	}

	private static void trails(MinecraftServer server) {
		var it = TRAILS.entrySet().iterator();
		while (it.hasNext()) {
			var e = it.next();
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			Trail t = e.getValue();
			if (p == null || p.level().dimension() != Level.OVERWORLD || p.level().getGameTime() > t.until() || t.pts().isEmpty()) { it.remove(); continue; }
			List<double[]> pts = t.pts();
			// from the point nearest the player, the next forty (eighty blocks)
			int near = 0;
			double nd = Double.MAX_VALUE;
			for (int i = 0; i < pts.size(); i++) {
				double[] q = pts.get(i);
				double d = (q[0] - p.getX()) * (q[0] - p.getX()) + (q[2] - p.getZ()) * (q[2] - p.getZ());
				if (d < nd) { nd = d; near = i; }
			}
			double[] end = pts.get(pts.size() - 1);
			if (Math.hypot(end[0] - p.getX(), end[2] - p.getZ()) < 3) { it.remove(); continue; }
			ServerLevel lv = p.level();
			for (int i = near; i < Math.min(pts.size(), near + 40); i++) {
				double[] q = pts.get(i);
				lv.sendParticles(p, ParticleTypes.END_ROD, true, true, q[0], q[1], q[2], 1, 0.05, 0.05, 0.05, 0);
			}
		}
	}

	/**
	 * The audit's walk (O5, O6, O13): from the road outside the main gate, how far on foot to the trial court (must
	 * be within 60), and which courts the way to the leader's courtyard crosses (must be the four in order).
	 */
	static String check(WorldData.Site s, BlueprintPlot plot, Blueprint b) {
		BlueprintPlot.Gate g = plot.gates.get(0);
		int sx = g.x(), sz = g.z() + g.deep() + 3;
		StringBuilder out = new StringBuilder();
		WorldData.Zone tc = null, lead = null;
		for (WorldData.Zone z : b.zones) { if (z.name.equals("trialcourt")) tc = z; if (z.name.equals("leader")) lead = z; }
		if (tc == null) out.append("no trial court");
		else {
			int[] t0 = BlueprintSect.local(s, tc.x0, tc.z0), t1 = BlueprintSect.local(s, tc.x1, tc.z1);
			List<int[]> r = plot.route(sx, sz, t0[0], t0[1], t1[0], t1[1]);
			out.append(r == null ? "no way on foot to the trial court" : "trial court " + r.size() + " blocks on foot from the main gate (must be 60 or less)");
		}
		if (lead == null) return out.append("; no leader's courtyard").toString();
		int[] t0 = BlueprintSect.local(s, lead.x0, lead.z0), t1 = BlueprintSect.local(s, lead.x1, lead.z1);
		List<int[]> r = plot.route(sx, sz, t0[0], t0[1], t1[0], t1[1]);
		if (r == null) return out.append("; no way on foot to the leader's courtyard").toString();
		List<Integer> seen = new ArrayList<>();
		for (int[] c : r) { int k = plot.tierAt(c[0], c[1]); if (k >= 0 && (seen.isEmpty() || seen.get(seen.size() - 1) != k)) seen.add(k); }
		return out.append("; the way to the leader's courtyard (").append(r.size()).append(" blocks) crosses the courts ").append(seen).append(" (must be [0, 1, 2, 3])").toString();
	}

	/* ------------------------------------------------------------------ O26 the formations' rings */

	private static void rings(MinecraftServer server) {
		WorldData d = WorldData.peek();
		if (d == null || d.formations.isEmpty()) return;
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level().dimension() != Level.OVERWORLD || p.isSpectator()) continue;
			ServerLevel lv = p.level();
			double phase = (lv.getGameTime() % 1200) / 1200.0 * Math.PI * 2;
			for (Long f : d.formations) {
				BlockPos c = BlockPos.of(f);
				if (Math.abs(c.getX() - p.getX()) > RING_REACH || Math.abs(c.getZ() - p.getZ()) > RING_REACH || Math.abs(c.getY() - p.getY()) > 12) continue;
				if (QiField.formation(lv, c)[0] <= 0) continue;
				for (int k = 0; k < 12; k++) {
					double a = phase + k * Math.PI / 6;
					lv.sendParticles(p, ParticleTypes.GLOW, false, false, c.getX() + 0.5 + 3.2 * Math.cos(a), c.getY() + 0.3, c.getZ() + 0.5 + 3.2 * Math.sin(a), 1, 0, 0, 0, 0);
				}
			}
		}
	}
}
