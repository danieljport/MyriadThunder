package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.TourneyText;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Resources;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Tournaments between the sects. The town tournament (2.4.14, every five days from 2.4.16) is held at each town with
 * tournament grounds: a sect disciple enters at the judge, or with the gate guards in a town drawn before the grounds,
 * and fights three bouts against disciples of other sects. The grand tournament (2.4.16) is held every fifteen days on
 * the hidden peak, six bouts against the strongest of every sect, open to anyone who has found the peak: by winning a
 * town tournament (an invitation), by a hint in passing talk, or by walking near it. A world with no peak keeps the
 * grand tournament in its towns. Each win pays contribution and raises the sect's standing with the sect beaten; a
 * champion's sect has its vein blessed (Resources), and an unaffiliated grand champion may skip one sect's entry test.
 */
public final class GrandTournament {
	private GrandTournament() {}

	static final String P = Lang.NS;

	/** The grand tournament: every fifteen days, on day 7 of each fifteen, so never on a sect festival; six bouts, each harder. */
	public static final int EVERY = 15, ON = 7, BOUTS = 6;
	public static final double[] GAP = {0, 0.2, 0.4, 0.6, 0.8, 1.0};
	/** The town tournament: every five days, on day 4 of each five, so never on the grand tournament's day; three bouts. */
	public static final int TOWN_EVERY = 5, TOWN_ON = 4, TOWN_BOUTS = 3;
	public static final double[] TOWN_GAP = {0, 0.3, 0.6};
	/** Contribution for a win, in bouts' worth. */
	public static final double WIN_BOUTS = 2;
	/** Word of the peak: one talk in ten; it is found for good by coming within 64 blocks. */
	public static final double HINT = 0.1;
	public static final int FIND = 64;

	public static boolean day(long day) { return Math.floorMod(day, EVERY) == ON; }
	public static boolean townDay(long day) { return Math.floorMod(day, TOWN_EVERY) == TOWN_ON; }

	static boolean town(WorldData.Site s) { return s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital"); }

	static boolean grounds(WorldData.Site s) { for (WorldData.Zone z : s.zones) if (z.name.equals("tourney")) return true; return false; }

	/** Where a town tournament may be held: towns with grounds, or (in a world drawn before them) every town. */
	public static boolean hosts(WorldData d, WorldData.Site s) {
		if (!town(s)) return false;
		if (grounds(s)) return true;
		for (WorldData.Site o : d.sites) if (town(o) && grounds(o)) return false;
		return true;
	}

	/** The world's peak, or null (a world drawn before 2.4.16 whose peak has not been sited). */
	public static WorldData.Site peak(WorldData d) {
		if (d == null) return null;
		for (WorldData.Site s : d.sites) if (s.kind.equals("peak")) return s;
		return null;
	}

	/** The nearest town that holds the town tournament, or null. */
	static WorldData.Site nearest(WorldData d, ServerPlayer p) {
		WorldData.Site best = null;
		for (WorldData.Site s : d.sites) if (s.parent == null && hosts(d, s) && (best == null || s.dist(p.getX(), p.getZ()) < best.dist(p.getX(), p.getZ()))) best = s;
		return best;
	}

	private static final String[] WINDS = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};

	/** The way from the player to a place: exact (to the nearest hundred paces) or rough. */
	static String way(ServerPlayer p, int x, int z, boolean exact) {
		double dx = x + 0.5 - p.getX(), dz = z + 0.5 - p.getZ(), dist = Math.sqrt(dx * dx + dz * dz);
		int w = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8);   // yaw 0 is south (+z), 90 west (-x)
		String wind = Lang.k(P + "wind." + WINDS[w].replace("-", ""));
		if (exact) return Lang.k(P + "peak.way.exact", wind, Math.max(100, Math.round(dist / 100) * 100));
		return Lang.k(dist < 600 ? P + "peak.way.near" : dist < 2000 ? P + "peak.way.mid" : P + "peak.way.far", wind);
	}

	static final Map<UUID, Long> TOLD = new HashMap<>();

	public static void clear() { TOLD.clear(); }

	static long today(MinecraftServer server) { return Schedule.day(server.overworld().getOverworldClockTime()); }

	/** Every five seconds: a player near the peak finds it; the notices, the day before and on the day, once each. */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 23) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		long day = today(server);
		WorldData.Site pk = peak(d);
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (!c.created) continue;
			if (pk != null && !c.peakKnown && p.level() == server.overworld() && pk.dist(p.getX(), p.getZ()) <= PeakPlan.HALF + FIND) {   // within 64 blocks of the mountain's foot
				c.peakKnown = true;
				ServerLogic.say(p, Lang.dk(P + "peak.found", "Above you, on the summit, is a ring of white stone with empty stands: the %s, where the grand tournament is fought every fifteen days.", pk.name));
			}
			if (TOLD.getOrDefault(p.getUUID(), -1L) == day) continue;
			String note = notice(d, p, c, pk, day);
			if (note == null) continue;
			TOLD.put(p.getUUID(), day);
			ServerLogic.say(p, note);
		}
	}

	static String notice(WorldData d, ServerPlayer p, Cultivator c, WorldData.Site pk, long day) {
		boolean today = day(day), tomorrow = day(day + 1);
		if (today || tomorrow) {
			if (pk == null) {
				if (c.sect == null) return null;
				WorldData.Site t = nearest(d, p);
				return t == null ? null : today ? Lang.dk(P + "grand.today", "The grand tournament is held today at %s. The sects send their disciples: enter with the judge by the ring.", t.name)
					: Lang.dk(P + "grand.tomorrow", "Tomorrow the grand tournament is held at %s. Every sect sends disciples; you may enter.", t.name);
			}
			if (c.peakKnown) return today ? Lang.dk(P + "peak.today", "The grand tournament is fought today on the %s, %s. Speak to the judge by the ring.", pk.name, way(p, pk.x, pk.z, true))
				: Lang.dk(P + "peak.tomorrow", "Tomorrow the grand tournament is fought on the %s, %s.", pk.name, way(p, pk.x, pk.z, true));
			return c.sect == null ? null : today ? Lang.dk(P + "peak.today.unknown", "The grand tournament is fought today on a peak few have found. Win a town tournament for an invitation, or listen to what people say.")
				: null;
		}
		boolean town = townDay(day), townNext = townDay(day + 1);
		if ((town || townNext) && c.sect != null) {
			WorldData.Site t = nearest(d, p);
			if (t == null) return null;
			return town ? Lang.dk(P + "town.today", "The town tournament is held today at %s. Enter with the judge by the ring: three bouts against the other sects.", t.name)
				: Lang.dk(P + "town.tomorrow", "Tomorrow the town tournament is held at %s.", t.name);
		}
		return null;
	}

	/** The sect a bout's opponent comes from: another sect of the world, the same for the player all day. */
	static String foeSect(WorldData d, Cultivator c, UUID u, long day, int bout) {
		List<String> l = new java.util.ArrayList<>(SectRelations.sects(d));
		if (c.sect != null) l.remove(c.sect);
		if (l.isEmpty()) return null;
		return l.get(new Random(u.getMostSignificantBits() ^ day * 31 + bout * 7919L).nextInt(l.size()));
	}

	/** One kind of tournament: how many bouts, how hard, where the fighters stand, its name and what the champion takes. */
	enum Kind {
		TOWN(TOWN_BOUTS, TOWN_GAP, "tourney_fighter"), GRAND(BOUTS, GAP, "peak_fighter"), GRAND_IN_TOWN(BOUTS, GAP, "tourney_fighter");
		final int bouts; final double[] gap; final String post;
		Kind(int b, double[] g, String p) { bouts = b; gap = g; post = p; }
		boolean grand() { return this != TOWN; }
		String round(int n) { return Lang.k(P + (bouts == 3 ? "grand.round." + n : "grand.round.g" + n)); }
	}

	/** At a judge or a gate guard of a town that hosts the town tournament: enter on its day, or fight the next bout. */
	public static void talk(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		WorldData d = WorldData.peek();
		long day = today(p.level().getServer());
		if (d == null || !hosts(d, s)) return;
		boolean judge = "tourney_judge".equals(m.role);
		if (townDay(day)) { bouts(p, c, s, t, Kind.TOWN, day); return; }
		if (day(day) && peak(d) == null) { bouts(p, c, s, t, Kind.GRAND_IN_TOWN, day); return; }
		if (judge) t.say(Lang.dk(P + "town.wait", "\"The town tournament comes every five days. The next is in %s days.\"", Math.floorMod(TOWN_ON - day, TOWN_EVERY)));
	}

	/** On the peak: the judge keeps the grand tournament's lists. */
	public static void peakTalk(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		long day = today(p.level().getServer());
		c.peakKnown = true;
		if (!"peak_judge".equals(m.role)) { t.say(Lang.dk(P + "peak.onlooker", "\"Every fifteen days the strongest of the sects climb up here. Few others ever find the way.\"")); return; }
		t.say(Lang.dk(P + "peak.judge", "\"I keep the lists of the grand tournament. Whoever finds this peak may fight on it.\""));
		if (!day(day)) { t.say(Lang.dk(P + "grand.wait", "\"The grand tournament comes every fifteen days. The next is in %s days.\"", Math.floorMod(ON - day, EVERY))); return; }
		bouts(p, c, s, t, Kind.GRAND, day);
	}

	static void bouts(ServerPlayer p, Cultivator c, WorldData.Site s, SectLife.Talk t, Kind k, long day) {
		WorldData d = WorldData.peek();
		if (c.sect == null && !k.grand()) { t.say(Lang.dk(P + "grand.nosect", "\"The town tournament is for the sects' disciples. Join a sect, and come back.\"")); return; }
		if (c.grandDay != day) { c.grandDay = day; c.grandWins = 0; c.grandOut = false; }
		if (c.grandOut || c.grandWins >= k.bouts) { t.say(c.grandOut ? Lang.dk(P + "grand.out", "\"You are out of this tournament. Come back next time.\"") : Lang.dk(P + "grand.champion", "\"The champion! Nothing is left to fight for today.\"")); return; }
		String from = foeSect(d, c, p.getUUID(), day, c.grandWins);
		if (from == null) return;
		int n = c.grandWins;
		t.opt(Lang.dk(P + "grand.fight", "Fight your %s against a disciple of the %s", k.round(n), Lang.k(P + "sect." + from)),
			Lang.dk(P + "grand.fight.tip", "Each win pays contribution and raises your sect's standing with theirs. Lose, and you are out."), true, q -> bout(q, s, from, n, day, k));
	}

	static void bout(ServerPlayer q, WorldData.Site s, String from, int n, long day, Kind k) {
		Cultivator c = ServerLogic.get(q);
		if (c.grandDay != day || c.grandWins != n || c.grandOut) return;
		Vec3 at = null;
		Blueprint b = Sites.planSoon(s);
		List<int[]> f = b == null ? null : b.posts.get(k.post);
		if (f != null && !f.isEmpty()) at = new Vec3(f.get(0)[0] + 0.5, f.get(0)[1], f.get(0)[2] + 0.5);
		String name = Lang.plain(Lang.k(P + "grand.foe", Lang.k(P + "sect." + from)));
		// the opponent looks like one of that sect's own disciples: of the player's rank in a town, its strongest on the peak
		WorldData.Site home = Sites.homeOf(WorldData.peek(), from);
		String skin = "puppet";
		int want = k.grand() ? Data.RANK_CORE : Math.min(c.rank, Data.RANK_CORE);
		if (home != null) for (Roster.Member o : home.roster) if (!o.dead && o.rank == want) { skin = People.skin(home, o); break; }
		String why = Gates.spar(q, SectLife.BODY, skin, name, k.gap[Math.min(n, k.gap.length - 1)], 150, at, () -> {
			Cultivator wc = ServerLogic.get(q);
			wc.grandWins = n + 1;
			double v = wc.sect == null ? 0 : Math.round(Halls.meritScale(Rules.derive(wc).tau) * WIN_BOUTS);
			if (v > 0) Rules.addMerit(wc, v);
			SectRelations.move(wc.sect, from, Relations.TOURNEY_WIN);
			if (wc.grandWins >= k.bouts) champion(q, wc, k, v);
			else ServerLogic.say(q, Lang.dk(P + "grand.win", "You win your %s. Contribution +%s. Speak to the judge for the next bout.", k.round(n), Math.round(v)));
		}, () -> {
			ServerLogic.get(q).grandOut = true;
			ServerLogic.say(q, Lang.dk(P + "grand.lose", "You are beaten in your %s. The crowd applauds; there is always the next tournament.", k.round(n)));
		});
		if (why != null) ServerLogic.say(q, why);
	}

	static final Identifier INVITATION = Identifier.fromNamespaceAndPath("myriadthunder", "invitation");

	/** The champion's prize: crystals (and on the peak a treasure), the sect's vein blessed, and the way onward. */
	static void champion(ServerPlayer q, Cultivator c, Kind k, double v) {
		MinecraftServer server = q.level().getServer();
		int g = Math.max(1, Math.min(5, (int) Math.floor(Rules.derive(c).tau)));
		String who = q.getName().getString();
		if (k.grand()) {
			ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[g], 8));
			ServerLogic.give(q, Wares.weapon(Data.WeaponKind.values()[q.getRandom().nextInt(Data.WeaponKind.values().length)], 2));
			ServerLogic.celebrate(q, Lang.plain(Lang.k(P + "grand.won")), Lang.plain(Lang.k(P + "grand.won.sub", Math.round(v))));
			if (c.sect != null) SectResources.bless(server, c.sect, Resources.GRAND_BLESS, Resources.GRAND_BLESS_DAYS, who);
			if (c.sect == null || c.rank < Data.RANK_CORE) c.grandWaiver = true;
			ServerLogic.say(q, c.sect == null ? Lang.dk(P + "grand.waiver.won", "Every sect watched you win. Whichever you choose to join will take you without its entry test.")
				: (c.rank < Data.RANK_CORE ? Lang.dk(P + "grand.waiver.promote", "Your sect's elders watched you win. Ask an elder, and you are raised one rank as a mark of promise: no trial, nothing more asked.") : Lang.dk(P + "grand.waiver.top", "Your sect's elders watched you win, and honour you for it.")));
			return;
		}
		ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[g], 4));
		ServerLogic.celebrate(q, Lang.plain(Lang.k(P + "town.won")), Lang.plain(Lang.k(P + "town.won.sub", Math.round(v))));
		SectResources.bless(server, c.sect, Resources.TOWN_BLESS, Resources.TOWN_BLESS_DAYS, who);
		WorldData.Site pk = peak(WorldData.peek());
		if (pk == null) return;
		Item inv = BuiltInRegistries.ITEM.getValue(INVITATION);
		if (inv != null && inv != Items.AIR) {
			// the letter names the peak and the way to it from the town where it was won
			ItemStack letter = new ItemStack(inv);
			letter.set(DataComponents.LORE, new ItemLore(List.of(
				Component.literal(pk.name).withStyle(ChatFormatting.GOLD),
				Component.literal(Lang.plain(way(q, pk.x, pk.z, true))).withStyle(ChatFormatting.GRAY))));
			ServerLogic.give(q, letter);
		}
		c.peakKnown = true;
		ServerLogic.say(q, Lang.dk(P + "peak.invited", "The judge hands you a sealed invitation: the grand tournament is fought every fifteen days on the %s, %s.", pk.name, way(q, pk.x, pk.z, true)));
	}

	/** Now and then, in passing talk, word of the peak: rough from most people, near exact from an elder. */
	public static void hint(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		if (c.peakKnown || p.getRandom().nextDouble() >= HINT) return;
		WorldData.Site pk = peak(WorldData.peek());
		if (pk == null) return;
		boolean exact = s.kind.equals("sect") && m.rank >= Data.RANK_ELDER;
		t.say(Lang.k(P + "peak.hint." + p.getRandom().nextInt(TourneyText.HINTS), way(p, pk.x, pk.z, exact)));
	}
}
