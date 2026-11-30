package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Relations;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Relations between sects in the world (2.4.14): once a day the standing drifts, finished wars end in a truce with
 * tribute, and enemies may go to war. Members hear of their own sect's wars and truces. The Director's skirmishes
 * follow the wars (Director.wars), and allies may walk each other's outer courts (SectLife.watch).
 */
public final class SectRelations {
	private SectRelations() {}

	static final String P = Lang.NS;

	/** A member of one sect felling a disciple of another (†): their standing falls by one. */
	public static final double DEED = -1;

	static String sect(String id) { return Lang.k(P + "sect." + id); }

	/** The sects that stand in this world. */
	static List<String> sects(WorldData d) {
		List<String> l = new ArrayList<>();
		for (WorldData.Site s : d.sites) if (s.kind.equals("sect") && s.sect != null && !l.contains(s.sect)) l.add(s.sect);
		java.util.Collections.sort(l);
		return l;
	}

	public static double standing(String a, String b) { WorldData d = WorldData.peek(); return d == null ? Relations.start(a, b) : Relations.get(d.relations, a, b); }

	public static Relations.Band band(String a, String b) { return Relations.band(standing(a, b)); }

	/** The sect this one is at war with now, or null. */
	public static String foe(String sect) {
		WorldData d = WorldData.peek();
		Relations.War w = d == null ? null : Relations.warOf(d.sectWars, sect);
		return w == null ? null : w.foe(sect);
	}

	public static boolean allied(String a, String b) { return a != null && b != null && !a.equals(b) && band(a, b) == Relations.Band.ALLIED; }

	public static void fell(String sect, String against) {
		WorldData d = WorldData.peek();
		if (d == null || sect == null) return;
		Relations.fell(d.sectWars, sect, against);
		d.touch();
	}

	public static void deed(String by, String against) {
		WorldData d = WorldData.peek();
		if (d == null || by == null || against == null || by.equals(against) || Data.sect(by) == null || Data.sect(against) == null) return;
		Relations.add(d.relations, by, against, DEED);
		d.touch();
	}

	public static void move(String a, String b, double by) {
		WorldData d = WorldData.peek();
		if (d == null || a == null || b == null || a.equals(b)) return;
		Relations.add(d.relations, a, b, by);
		d.touch();
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 7) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		long day = Schedule.day(server.overworld().getOverworldClockTime());
		if (d.relDay < 0) { d.relDay = day; d.touch(); return; }
		// at most a few days at once (a long sleep, a time command): the world keeps up without a storm of news
		int n = 0;
		while (d.relDay < day && n++ < 5) daily(server, d, ++d.relDay);
		if (d.relDay < day) d.relDay = day;
		d.touch();
		// the news, once a day for each member at home: a war under way, a spy in the sect
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (c.sect == null || TOLD.getOrDefault(p.getUUID(), -1L) == day) continue;
			WorldData.Site s = Sites.homeOf(d, c.sect);
			if (s == null || !s.kind.equals("sect") || !SectLessons.near(s, p)) continue;
			TOLD.put(p.getUUID(), day);
			String f = foe(c.sect);
			if (f != null) ServerLogic.say(p, Lang.dk(P + "rel.war.news", "The sect is at war with the %s. The mission board wants fighters.", sect(f)));
			String r = SectSpies.rumour(d, s);
			if (r != null) ServerLogic.say(p, r);
		}
	}

	static final java.util.Map<java.util.UUID, Long> TOLD = new java.util.HashMap<>();

	static void daily(MinecraftServer server, WorldData d, long day) {
		Relations.drift(d.relations);
		if (d.warWins == null) d.warWins = new java.util.HashMap<>();
		if (d.warLast == null) d.warLast = new java.util.HashMap<>();
		Relations.fade(d.warWins, d.warLast, day);
		SectResources.daily(d, day);   // 2.4.15: the sects produce, before any truce
		SectSpies.daily(d, day);
		for (Relations.War w : Relations.truces(d.relations, d.sectWars, day)) truce(server, d, w);
		for (Relations.War w : Relations.declare(d.relations, d.sectWars, sects(d), d.seed, day)) {
			w.siege = Relations.siegeOf(d.warWins, w.a, w.b);
			for (ServerPlayer p : ServerLogic.players(server)) {
				Cultivator c = ServerLogic.get(p);
				if (!w.has(String.valueOf(c.sect))) continue;
				ServerLogic.say(p, Lang.dk(P + "rel.war", "War! The %s and the %s are at war for %s days. Their raiders will come for the sect's camps, and the mission board wants fighters.", sect(c.sect), sect(w.foe(c.sect)), w.to - w.from));
				siegeNews(p, c, w);
			}
		}
	}

	/** A truce: the loser's vault pays the winner (†: two of its crystal lines' stock, and the winner gains a line of tribute). */
	/** Declare a war now (tests and operators): the pair is set to enemies if it is not, and the members are told. */
	public static void declare(MinecraftServer server, String a, String b, int days) {
		WorldData d = WorldData.peek();
		if (d == null || a.equals(b) || Relations.warOf(d.sectWars, a) != null || Relations.warOf(d.sectWars, b) != null) return;
		long day = Schedule.day(server.overworld().getOverworldClockTime());
		if (Relations.get(d.relations, a, b) > Relations.ENEMY) Relations.set(d.relations, a, b, Relations.ENEMY);
		d.sectWars.add(new Relations.War(a.compareTo(b) <= 0 ? a : b, a.compareTo(b) <= 0 ? b : a, day, day + days));
		d.touch();
	}

	/** A siege: the besieged hear that the war comes to their gate, the besiegers that they march on the enemy's. */
	static void siegeNews(ServerPlayer p, Cultivator c, Relations.War w) {
		if (w.siege == null) return;
		if (w.siege.equals(c.sect)) ServerLogic.say(p, Lang.dk(P + "rel.siege.ours", "The %s have beaten us in the field %s times: this war will come to our own gate. Hold it, or the spirit vein will pay.", sect(w.foe(c.sect)), Relations.SIEGE_WINS));
		else ServerLogic.say(p, Lang.dk(P + "rel.siege.theirs", "We have the upper hand over the %s: this time our raiders march on their own gate.", sect(w.siege)));
	}

	/** Declare a siege now (tests and operators): the besieger is given the wins it needs first. */
	public static void declareSiege(MinecraftServer server, String by, String besieged, int days) {
		WorldData d = WorldData.peek();
		if (d == null) return;
		d.warWins.put(Relations.winKey(by, besieged), Relations.SIEGE_WINS);
		declare(server, by, besieged, days);
		Relations.War w = Relations.warOf(d.sectWars, by);
		if (w != null && w.has(besieged)) w.siege = besieged;
	}

	/** A truce made today or yesterday: the truce banners fly. */
	public static boolean truceSince(String sect, long day) {
		WorldData d = WorldData.peek();
		Long t = d == null || d.truces == null ? null : d.truces.get(sect);
		return t != null && day - t <= 1;
	}

	static void truce(MinecraftServer server, WorldData d, Relations.War w) {
		// the war's skirmishes under way end with it: the Director clears them on its next pass (Fable, handoff 33)
		String tag = "war-" + Integer.toHexString(DirectorCore.pair(w.a, w.b).hashCode()) + "-";
		for (DirectorCore.Marker m : d.wars) if (m.id != null && m.id.startsWith(tag)) m.expires = 0;
		if (d.warDay != null) d.warDay.remove(DirectorCore.pair(w.a, w.b));
		if (d.siegeDay != null) d.siegeDay.remove(DirectorCore.pair(w.a, w.b));
		for (DirectorCore.Marker m : d.wars) if (m.id != null && m.id.startsWith("siege-" + Integer.toHexString(DirectorCore.pair(w.a, w.b).hashCode()) + "-")) m.expires = 0;
		// 2.4.16: the war is tallied towards a siege, and the pair's quiet starts again
		if (d.warWins == null) d.warWins = new java.util.HashMap<>();
		if (d.warLast == null) d.warLast = new java.util.HashMap<>();
		Relations.tally(d.warWins, w);
		d.warLast.put(DirectorCore.pair(w.a, w.b), w.to);
		if (d.truces == null) d.truces = new java.util.HashMap<>();
		d.truces.put(w.a, w.to); d.truces.put(w.b, w.to);
		String lost = w.loser(), won = lost == null ? null : w.foe(lost);
		if (lost != null) {
			WorldData.Site L = Sites.homeOf(d, lost), W = Sites.homeOf(d, won);
			if (L != null) { int take = 2; for (WorldData.Stock k : L.vault) while (take > 0 && k.kind.equals("crystal") && k.count > 0) { k.count--; take--; } L.vault.removeIf(k -> k.count <= 0); }
			if (W != null) W.vault.add(new WorldData.Stock("crystal", "", 3, 8, 2, 0));
		}
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (!w.has(String.valueOf(c.sect))) continue;
			String foe = w.foe(c.sect);
			ServerLogic.say(p, lost == null ? Lang.dk(P + "rel.truce.draw", "A truce with the %s. Neither side gave way, and no tribute is paid.", sect(foe))
				: lost.equals(c.sect) ? Lang.dk(P + "rel.truce.lost", "A truce with the %s. Our sect lost more disciples, and the vault pays them tribute.", sect(foe))
				: Lang.dk(P + "rel.truce.won", "A truce with the %s. They lost more disciples, and their tribute fills our vault.", sect(foe)));
			String sg = Relations.siegeOf(d.warWins, w.a, w.b);
			if (sg != null) ServerLogic.say(p, sg.equals(c.sect) ? Lang.dk(P + "rel.upper.theirs", "The %s have the upper hand over us now. The next war between us will come to our own gate.", sect(foe))
				: Lang.dk(P + "rel.upper.ours", "We have the upper hand over the %s now. The next war between us will march on their gate.", sect(foe)));
		}
	}

	/** One line on a sect's standing with another, for the guide and the Sect screen. */
	public static String line(String a, String b) {
		Relations.Band k = band(a, b);
		String f = foe(a);
		if (b.equals(f)) return Lang.dk(P + "rel.line.war", "%s: at war", sect(b));
		return Lang.dk(P + "rel.line", "%s: %s (%s)", sect(b), Lang.k(k.key()), Math.round(standing(a, b)));
	}

	/** The standing of a sect with every other sect of the world that is not neutral to it, war first. */
	public static List<String> lines(String sect) {
		List<String> l = new ArrayList<>();
		WorldData d = WorldData.peek();
		if (d == null || sect == null) return l;
		String f = foe(sect);
		if (f != null) l.add(line(sect, f));
		for (String o : sects(d)) if (!o.equals(sect) && !o.equals(f) && band(sect, o) != Relations.Band.NEUTRAL) l.add(line(sect, o));
		return l;
	}

	public static void clear() { TOLD.clear(); }
}
