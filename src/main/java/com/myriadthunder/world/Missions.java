package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.MissionBoard;
import com.myriadthunder.core.MissionText;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The sect's mission board and the tasks of masters and elders (2.4.17), in the world: the board's postings, the new
 * kinds (an escorted merchant, a letter, a named beast, the night's watch over the fields, gathering in the beast
 * garden), time limits and their cost, and the chains of personal tasks. The rules are core/MissionBoard.
 */
public final class Missions {
	private Missions() {}

	static final String P = Lang.NS + "mis.";
	/** The merchant, the named beast and the night's beasts: spared by the rule that nothing wild is born in a sect, and put away if found without their mission. */
	public static final String TAG = "mt_mission";
	/** A town further than this from the sect is not traded with on foot. */
	static final int TOWN_REACH = 1600;
	/** A named beast keeps to ground this far beyond its sect's grounds. */
	static final int BEAST_NEAR = 60, BEAST_FAR = 260;
	/** The beast stands once the holder comes this near its ground. */
	static final int BEAST_SENSE = 56;
	/** The night: from dusk (12,500) to dawn. */
	static final long DUSK = 12500, DAWN = 23500;
	/** The merchant's strength (†: a sturdy caravan master). */
	static final double MERCHANT_HP = 120;
	/** How many raiders waylay the merchant (†). */
	static final int AMBUSH = 4;

	static final boolean LOG = System.getenv("MT_MISSIONS_LOG") != null;
	static final Map<UUID, Npc> MERCHANTS = new HashMap<>();
	static final Map<UUID, Mob> BEASTS = new HashMap<>();
	static final Map<UUID, List<Mob>> NIGHT = new HashMap<>();
	/** When each of the garden's beasts was last gathered from: once a minute each, as feeding (a small garden still fills a task). */
	static final Map<UUID, Long> GATHERED = new HashMap<>();
	static final long GATHER_AGAIN = 1200;
	/** Every body the missions keep: anything tagged that is not among them is put away when it loads. */
	static final Set<UUID> KEPT = new HashSet<>();

	public static void init() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> { if (stray(e)) Sites.discardLater(e); });   // 2.4.50: not in the middle of the load
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register(Missions::useEntity);
	}

	public static void clear() { HP.clear(); MERCHANTS.clear(); BEASTS.clear(); NIGHT.clear(); GATHERED.clear(); KEPT.clear(); }

	static long today(ServerLevel lv) { return Schedule.day(lv.getServer().overworld().getOverworldClockTime()); }

	/* ------------------------------------------------------------------ what a sect can post */

	static MissionBoard.Means means(WorldData d, WorldData.Site home) {
		boolean fields = false, pens = false;
		for (WorldData.Zone z : home.zones) { if (SectResources.fieldZone(z)) fields = true; if (z.name.equals("pens")) pens = true; }
		return new MissionBoard.Means(fields, pens, letterTo(d, home.sect) != null, townFor(d, home) != null, !peaceful);
	}

	/** The sect a letter goes to: the nearest ally, else the nearest friend, else the nearest sect that is not hostile. */
	static WorldData.Site letterTo(WorldData d, String sect) {
		WorldData.Site home = Sites.homeOf(d, sect);
		if (home == null) return null;
		for (Relations.Band want : new Relations.Band[]{Relations.Band.ALLIED, Relations.Band.FRIENDLY, Relations.Band.NEUTRAL}) {
			WorldData.Site best = null;
			for (Data.Sect S : Data.SECTS) {
				if (S.id().equals(sect) || S.hidden() || SectRelations.band(sect, S.id()) != want || S.id().equals(SectRelations.foe(sect))) continue;
				WorldData.Site s = Sites.homeOf(d, S.id());
				if (s != null && (best == null || home.dist(s.x, s.z) < home.dist(best.x, best.z))) best = s;
			}
			if (best != null) return best;
		}
		return null;
	}

	/** The town a sect's merchants trade with: the nearest town, city or capital in reach. */
	static WorldData.Site townFor(WorldData d, WorldData.Site home) {
		WorldData.Site best = null;
		for (WorldData.Site s : d.sites) {
			if (s.parent != null || !(s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital"))) continue;
			double far = home.dist(s.x, s.z);
			if (far <= TOWN_REACH && (best == null || far < home.dist(best.x, best.z))) best = s;
		}
		return best;
	}

	/* ------------------------------------------------------------------ the board */

	static String key(String sect, long day) { return sect + "@" + day; }

	static boolean taken(WorldData d, String sect, long day, int no) {
		List<Integer> l = d.boardTaken.get(key(sect, day));
		return l != null && l.contains(no);
	}

	/** The postings of a sect today. */
	public static List<MissionBoard.Posting> today(WorldData d, WorldData.Site home, long day) {
		return MissionBoard.board(d.seed, home.sect, day, means(d, home));
	}

	/** The words of a posting or task for its kind (arguments by MissionText). */
	static String words(String head, MissionBoard.Kind k, int text, int need, Cultivator c, String place, String name, int x, int z, double fromX, double fromZ, int variants) {
		String way = WorldData.direction(fromX, fromZ, x, z);
		String key = P + head + "." + k.id() + "." + Math.floorMod(text, Math.max(1, variants));
		return switch (k.id()) {
			case "herbs" -> Lang.k(key, need, Data.ingredientName(Data.Ingredient.HERB_COMMON, Math.max(1, Math.min(10, c.regions))));
			case "escort", "letter" -> Lang.k(key, place, way);
			case "beast" -> Lang.k(key, name, way);
			default -> Lang.k(key, need);
		};
	}

	/** The mission board: the posting held, or today's postings. */
	public static void board(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		Rules.D d = Rules.derive(c);
		WorldData wd = WorldData.get(p.level().getServer());
		SectLife.Talk t = new SectLife.Talk(Lang.k(P + "board"), Lang.k(P + "board.sub", Math.round(c.merit)));
		if (c.sect == null) { t.say("Missions are given to the sect's own disciples."); SectLife.show(p, t); return; }
		WorldData.Site home = Sites.homeOf(wd, c.sect);
		if (c.mission != null) { held(p, c, t); SectLife.show(p, t); return; }
		t.style = "board";
		long day = today(p.level());
		t.say(Lang.k(P + "board.pick"));
		int shown = 0;
		if (home != null) for (MissionBoard.Posting post : today(wd, home, day)) {
			if (taken(wd, c.sect, day, post.no())) continue;
			Target g = target(wd, home, post.kind(), post.text());
			if (g == null) continue;
			shown++;
			double pay = post.pay(d.tau);
			String body = words("post", post.kind(), post.text(), post.need(), c, g.place, g.name, g.x, g.z, p.getX(), p.getZ(), MissionBoard.VARIANTS);
			boolean ok = c.rank >= post.minRank();
			String tip = Lang.k(P + "board.tip", body, Lang.k(P + "board.band." + post.band()), Lang.k(P + "board.days." + Math.min(2, post.kind().days())));
			t.notes.put(t.opts.size(), post.band());
			t.opt(Lang.k(P + "board.opt", Lang.k(P + "kind." + post.kind().id()), Math.round(pay)), tip, ok, q -> take(q, post, day));
		}
		if (shown == 0) t.say(Lang.k(P + "board.none"));
		SectSpies.offer(p, c, d, t);
		SectResources.offer(p, c, d, t);
		SectLife.show(p, t);
	}

	/** What the board says of the posting held. */
	static void held(ServerPlayer p, Cultivator c, SectLife.Talk t) {
		Cultivator.Mission m = c.mission;
		MissionBoard.Kind k = MissionBoard.kind(m.kind);
		if (k == null || m.day < 0) return;   // a war, spy or vein mission, or one taken before 2.4.17: SectLife.missions shows it
		t.say(Lang.k(P + "board.held", Lang.k(P + "kind." + k.id()), describe(p, c, m, k)));
		t.say(Lang.k(P + "board.have", m.have, m.need));
		long left = m.due - today(p.level());
		if (m.due >= 0) t.say(left <= 0 ? Lang.k(P + "board.due.today") : Lang.k(P + "board.due.days", left + 1));
		if (m.giver != null) { t.say(Lang.k(P + "board.personal", m.giverName)); return; }
		boolean bag = k == MissionBoard.HERBS || k == MissionBoard.CORES;
		t.opt(Lang.k(P + "board.handin"), bag ? Lang.k(P + "board.handin.tip") : null, true, q -> {
			Cultivator cc = ServerLogic.get(q);
			if (cc.mission == null) return;
			double r = handIn(q, cc);
			if (r < 0) SectLife.note(q, Lang.k(P + "board"), Lang.k(P + "board.notyet", cc.mission.have, cc.mission.need));
			else { ServerLogic.say(q, Lang.plain(Lang.k(P + "board.paid", Math.round(r)))); board(q); }
		});
		t.opt(Lang.k(P + "board.giveup"), Lang.k(P + "board.giveup.tip", Math.round(MissionBoard.failCost(m.reward, c.merit))), true, q -> { giveUp(q, ServerLogic.get(q)); board(q); });
	}

	/** The mission's words as held, with the way from where the player stands. */
	static String describe(ServerPlayer p, Cultivator c, Cultivator.Mission m, MissionBoard.Kind k) {
		String place = m.place == null ? "" : placeName(m.place);
		return words(m.giver == null ? "post" : "task", k, m.text, m.need, c, place, m.name, m.x, m.z, p.getX(), p.getZ(), m.giver == null ? MissionBoard.VARIANTS : MissionText.TASK_VARIANTS);
	}

	static String placeName(String siteId) {
		WorldData d = WorldData.peek();
		WorldData.Site s = d == null ? null : d.site(siteId);
		if (s == null) return siteId;
		return s.sect != null && s.kind.equals("sect") ? Lang.k(Lang.NS + "sect." + s.sect) : s.name;
	}

	/** Where a task leads: the place's site, a name and a point. */
	record Target(String place, String placeId, String name, int x, int z) {}

	/** Where a kind leads from a sect's home, picked by its text roll; null if it cannot be posted today. */
	static Target target(WorldData d, WorldData.Site home, MissionBoard.Kind k, int text) {
		switch (k.id()) {
			case "escort" -> {
				WorldData.Site town = townFor(d, home);
				return town == null ? null : new Target(town.name, town.id, null, town.x, town.z);
			}
			case "letter" -> {
				WorldData.Site to = letterTo(d, home.sect);
				return to == null ? null : new Target(Lang.k(Lang.NS + "sect." + to.sect), to.id, null, to.x, to.z);
			}
			case "beast" -> {
				Random r = new Random(home.seed * 31 + text * 7919L + home.id.hashCode());
				double half = Math.max(home.x1 - home.x0, home.z1 - home.z0) / 2.0;
				double a = r.nextDouble() * Math.PI * 2, far = half + BEAST_NEAR + r.nextInt(BEAST_FAR - BEAST_NEAR);
				int x = (int) Math.round(home.x + Math.cos(a) * far), z = (int) Math.round(home.z + Math.sin(a) * far);
				String type = MissionText.BEASTS[Math.floorMod(text, MissionText.BEASTS.length)];
				String name = Lang.k(P + "beast.name", Lang.k(P + "beast.epithet." + Math.floorMod(text / MissionText.BEASTS.length, MissionText.EPITHETS)), Lang.k(P + "beast.type." + type));
				return new Target(null, type, name, x, z);
			}
			default -> { return new Target(null, null, null, home.x, home.z); }
		}
	}

	/** Take a posting from the board. */
	static void take(ServerPlayer p, MissionBoard.Posting post, long day) {
		Cultivator c = ServerLogic.get(p);
		WorldData wd = WorldData.get(p.level().getServer());
		if (c.mission != null) { SectLife.note(p, Lang.k(P + "board"), Lang.k(P + "ask.busy")); return; }
		if (taken(wd, c.sect, day, post.no())) { SectLife.note(p, Lang.k(P + "board"), Lang.k(P + "board.taken")); return; }
		WorldData.Site home = Sites.homeOf(wd, c.sect);
		if (home == null) return;
		Target g = target(wd, home, post.kind(), post.text());
		if (g == null) return;
		Cultivator.Mission m = start(c, post.kind(), post.band(), post.need(), post.pay(Rules.derive(c).tau), post.text(), day, g);
		m.posting = post.no();
		wd.boardTaken.computeIfAbsent(key(c.sect, day), x -> new ArrayList<>()).add(post.no());
		wd.boardTaken.keySet().removeIf(kk -> { int at = kk.lastIndexOf('@'); try { return Long.parseLong(kk.substring(at + 1)) < day - 1; } catch (NumberFormatException e) { return true; } });
		wd.touch();
		begin(p, c, m);
		board(p);
	}

	static Cultivator.Mission start(Cultivator c, MissionBoard.Kind k, int band, int need, double pay, int text, long day, Target g) {
		Cultivator.Mission m = new Cultivator.Mission();
		m.kind = k.id(); m.sect = c.sect; m.tier = Math.max(1, Math.min(10, c.regions));
		m.band = band; m.need = need; m.reward = pay; m.text = text;
		m.day = day; m.due = MissionBoard.due(k, day);
		m.place = g.placeId; m.name = g.name; m.x = g.x; m.z = g.z;
		if (k == MissionBoard.BEAST) m.place = g.placeId;   // the beast's kind
		c.mission = m;
		return m;
	}

	/** What starts with a task: the letter in hand, the merchant at your side. */
	static void begin(ServerPlayer p, Cultivator c, Cultivator.Mission m) {
		switch (m.kind) {
			case "letter" -> {
				ServerLogic.give(p, letter(c.sect, m.place));
				ServerLogic.say(p, Lang.plain(Lang.k(P + "letter.carry", placeName(m.place))));
			}
			case "escort" -> merchant(p, c, m, true);
			case "beast" -> ServerLogic.say(p, Lang.plain(Lang.k(P + "beast.way", m.name, WorldData.direction(p.getX(), p.getZ(), m.x, m.z))));
			case "guard" -> { if (!night(p.level())) ServerLogic.say(p, Lang.plain(Lang.k(P + "guard.wait"))); }
			default -> {}
		}
	}

	/** Hand a finished posting in: what is asked is taken from the bag. The contribution paid, or -1. */
	static double handIn(ServerPlayer p, Cultivator c) {
		Cultivator.Mission m = c.mission;
		if (m == null) return -1;
		boolean bag = m.kind.equals("herbs") || m.kind.equals("cores");
		if (bag && !Rules.missionDone(c)) Rules.missionProgress(c, m.kind, SectLife.takeAny(p, m.kind.equals("herbs") ? Data.Ingredient.HERB_COMMON : Data.Ingredient.BEAST_CORE, m.need - m.have));
		double r = Rules.finishMission(c);
		if (r >= 0) putAway(p.getUUID());
		return r;
	}

	/** Fail or give up: half the pay in contribution, favour with a giver, the chain broken. */
	static double lose(ServerPlayer p, Cultivator c) {
		Cultivator.Mission m = c.mission;
		if (m == null) return 0;
		double cost = m.day < 0 ? 0 : MissionBoard.failCost(m.reward, c.merit);
		c.merit -= cost;
		if (m.giver != null) {
			if (m.giver.equals(c.master)) c.favour = Math.max(0, c.favour - MissionBoard.FAVOUR_FAIL);
			else c.elderFavour.merge(m.giver, -MissionBoard.FAVOUR_FAIL, (a, b) -> Math.max(0, a + b));
		}
		if ("letter".equals(m.kind)) takeLetter(p);
		c.mission = null;
		putAway(p.getUUID());
		return cost;
	}

	/** The Sect tab's line for a 2.4.17 mission, in plain words. */
	public static String line(ServerPlayer p, Cultivator c) {
		Cultivator.Mission m = c.mission;
		MissionBoard.Kind k = MissionBoard.kind(m.kind);
		if (k == null) return m.kind;
		String due = m.due < 0 ? "" : " " + Lang.plain(m.due - today(p.level()) <= 0 ? Lang.k(P + "board.due.today") : Lang.k(P + "board.due.days", m.due - today(p.level()) + 1));
		return Lang.plain(Lang.k(P + "kind." + k.id())) + ": " + m.have + " of " + m.need + ". " + Lang.plain(describe(p, c, m, k)) + due;
	}

	/** Give up from the Sect tab: it costs what failing costs. */
	public static void drop(ServerPlayer p) { giveUp(p, ServerLogic.get(p)); }

	static void giveUp(ServerPlayer p, Cultivator c) {
		double cost = lose(p, c);
		ServerLogic.say(p, Lang.plain(Lang.k(P + "given.up", Math.round(cost))));
	}

	static void fail(ServerPlayer p, Cultivator c, String why) {
		String what = c.mission == null ? "" : Lang.plain(Lang.k(P + "kind." + c.mission.kind));
		String giver = c.mission == null ? null : c.mission.giverName;
		if (why != null) ServerLogic.say(p, Lang.plain(why));
		double cost = lose(p, c);
		p.sendSystemMessage(Component.literal(Lang.plain(Lang.k(P + "failed", what, Math.round(cost)))).withStyle(ChatFormatting.RED));
		if (giver != null) ServerLogic.say(p, Lang.plain(Lang.k(P + "failed.favour", giver)));
	}

	/** Take away whatever bodies a player's mission had standing. */
	static void putAway(UUID u) {
		Npc n = MERCHANTS.remove(u);
		if (n != null) { KEPT.remove(n.getUUID()); n.discard(); }
		Mob b = BEASTS.remove(u);
		if (b != null) { KEPT.remove(b.getUUID()); b.discard(); }
		List<Mob> ns = NIGHT.remove(u);
		if (ns != null) for (Mob x : ns) { KEPT.remove(x.getUUID()); x.discard(); }
	}

	/* ------------------------------------------------------------------ each second */

	/** 2.4.59: the world is on peaceful, so the board posts no task that needs hostile beasts (kept each second). */
	static volatile boolean peaceful;

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 13) return;
		peaceful = server.overworld().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
		WorldData wd = WorldData.peek();
		if (wd == null || !wd.placed) return;
		ServerLevel lv = server.overworld();
		long day = today(lv);
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			Cultivator.Mission m = c.mission;
			if (!c.created || m == null || m.day < 0) continue;
			// 2.4.59 (softlock hunt): a task that needs beasts, held when the world is set to peaceful, is set aside without blame
			MissionBoard.Kind hk = MissionBoard.kind(m.kind);
			if (peaceful && hk != null && MissionBoard.hunting(hk) && m.have < m.need) {
				putAway(p.getUUID());
				c.mission = null;
				ServerLogic.say(p, Lang.dk(P + "peaceful", "No beasts stir in a peaceful world, so your task is set aside. It costs you nothing."));
				continue;
			}
			if (m.due >= 0 && day > m.due && m.have < m.need) { fail(p, c, Lang.k(P + "late")); continue; }
			if (p.level() != lv || p.isSpectator()) continue;
			switch (m.kind) {
				case "escort" -> escort(p, c, m, lv, wd);
				case "beast" -> beast(p, c, m, lv, wd);
				case "guard" -> guard(p, c, m, lv, wd);
				default -> {}
			}
		}
		// bodies whose player left
		MERCHANTS.entrySet().removeIf(e -> { if (server.getPlayerList().getPlayer(e.getKey()) == null || !e.getValue().isAlive()) { if (e.getValue().isAlive()) e.getValue().discard(); return true; } return false; });
		BEASTS.entrySet().removeIf(e -> { if (server.getPlayerList().getPlayer(e.getKey()) == null) { e.getValue().discard(); return true; } return !e.getValue().isAlive(); });
		NIGHT.entrySet().removeIf(e -> { if (server.getPlayerList().getPlayer(e.getKey()) == null) { for (Mob x : e.getValue()) x.discard(); return true; } return false; });
	}

	static boolean night(Level lv) { long t = lv.getOverworldClockTime() % 24000L; return t >= DUSK && t < DAWN; }

	/* ------------------------------------------------------------------ escort a merchant */

	/** The merchant falls in beside the player (again, after a parting). */
	static Npc merchant(ServerPlayer p, Cultivator c, Cultivator.Mission m, boolean first) {
		ServerLevel lv = (ServerLevel) p.level();
		Npc n = Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
		if (n == null) return null;
		n.temp = true;
		n.escort = p.getUUID();
		n.addTag(TAG);
		if (m.name == null) m.name = Roster.name(new Random(m.day * 131 + m.text), m.text % 2 == 0);
		n.setSkin("merchant_" + (m.text % 2 == 0 ? "f" : "m"));
		n.setCustomName(Component.literal(Lang.plain(Lang.k(P + "escort.merchant", m.name))));
		var hp = n.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) hp.setBaseValue(MERCHANT_HP);
		n.setHealth((float) MERCHANT_HP);
		int[] at = beside(lv, p);
		if (at == null) { n.discard(); return null; }
		n.snapTo(at[0] + 0.5, at[1], at[2] + 0.5, p.getYRot(), 0);
		KEPT.add(n.getUUID());
		if (!lv.addFreshEntity(n)) { KEPT.remove(n.getUUID()); return null; }
		MERCHANTS.put(p.getUUID(), n);
		if (first) ServerLogic.say(p, Lang.plain(Lang.k(P + "escort.start", n.getCustomName().getString(), placeName(m.place), WorldData.direction(p.getX(), p.getZ(), m.x, m.z))));
		else SectLife.bar(p, Lang.plain(Lang.k(P + "escort.again", n.getCustomName().getString())), ChatFormatting.GRAY);
		return n;
	}

	/** Ground beside a player who stands or walks on it (not one flying high): {x, y, z}, or null. */
	static int[] beside(ServerLevel lv, ServerPlayer p) {
		int x = p.getBlockX() + 1, z = p.getBlockZ() + 1;
		if (lv.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return null;
		int y = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (p.getY() - y > 6 || y - p.getY() > 6) return null;
		return new int[]{x, y, z};
	}

	static void escort(ServerPlayer p, Cultivator c, Cultivator.Mission m, ServerLevel lv, WorldData wd) {
		if (m.have >= m.need) return;
		Npc n = MERCHANTS.get(p.getUUID());
		// left far behind (its land asleep, so it cannot follow): it catches up, with the strength it had
		if (n != null && n.isAlive() && n.distanceToSqr(p) > 48 * 48 && beside(lv, p) != null) {
			float hp = n.getHealth();
			MERCHANTS.remove(p.getUUID()); KEPT.remove(n.getUUID()); HP.remove(n.getUUID()); n.discard();
			n = merchant(p, c, m, false);
			if (n != null) n.setHealth(hp);
		}
		if (n == null || !n.isAlive()) n = merchant(p, c, m, false);
		if (n == null) return;
		WorldData.Site town = wd.site(m.place);
		if (town == null) return;
		if (n.getX() >= town.x0 && n.getX() <= town.x1 && n.getZ() >= town.z0 && n.getZ() <= town.z1) {
			m.have = m.need;
			ServerLogic.say(p, Lang.plain(Lang.k(P + "escort.arrived", n.getCustomName().getString(), town.name)));
			putAway(p.getUUID());
			return;
		}
		// the ambush: once, on the road, past a third of the way and not yet in sight of the town
		WorldData.Site home = Sites.homeOf(wd, c.sect);
		if (!m.met && home != null) {
			double total = home.dist(town.x, town.z), left = town.dist(n.getX(), n.getZ());
			if (left < total * 0.67 && left > 96 && wd.siteAt(n.getBlockX(), n.getBlockZ()) == null) ambush(p, c, m, n, lv, wd);
		}
	}

	/** Raiders of a hostile sect fall on the merchant. */
	static void ambush(ServerPlayer p, Cultivator c, Cultivator.Mission m, Npc n, ServerLevel lv, WorldData wd) {
		String by = bandits(c.sect, m.day + m.text);
		if (by == null) { m.met = true; return; }
		double dx = m.x - n.getX(), dz = m.z - n.getZ(), len = Math.max(1, Math.hypot(dx, dz));
		int[] at = Director.ground(lv, wd, n.getX() + dx / len * 18, n.getZ() + dz / len * 18, n.getBlockY(), 0, 10, wd.seed ^ m.day ^ m.text, 0);
		if (at == null) at = Director.ground(lv, wd, n.getX(), n.getZ(), n.getBlockY(), 8, 20, wd.seed ^ m.day ^ m.text, 1);
		if (at == null) return;
		m.met = true;
		int came = Rivals.spawn(lv, p, by, c.sect, AMBUSH, Rules.derive(c).tau, at[0] + 0.5, at[2] + 0.5, false);
		if (came == 0) return;
		int i = 0;
		for (Npc r : lv.getEntitiesOfClass(Npc.class, n.getBoundingBox().inflate(40), x -> by.equals(x.rival)))
			if (i++ % 2 == 0) r.setTarget(n);   // half go for the merchant, the rest for the escort
		p.sendSystemMessage(Component.literal(Lang.plain(Lang.k(P + "escort.ambush", Lang.k(Lang.NS + "sect." + by)))).withStyle(ChatFormatting.RED));
	}

	/** Who waylays a sect's merchant: the sect it is at war with, else its rival, else the sect it stands worst with. */
	static String bandits(String sect, long roll) {
		String foe = SectRelations.foe(sect);
		if (foe != null) return foe;
		Data.Sect S = Data.sect(sect);
		if (S != null && S.rival() != null && Data.sect(S.rival()) != null) return S.rival();
		String worst = null;
		Relations.Band wb = null;
		for (Data.Sect o : Data.SECTS) {
			if (o.id().equals(sect) || o.hidden()) continue;
			Relations.Band b = SectRelations.band(sect, o.id());
			if (b == Relations.Band.ALLIED || b == Relations.Band.FRIENDLY) continue;
			if (worst == null || b.ordinal() > wb.ordinal() || b == wb && Math.floorMod(o.id().hashCode() + roll, 3) == 0) { worst = o.id(); wb = b; }
		}
		return worst;
	}

	/** Each AI step of the merchant: keep beside the one escorting them, and catch up if left behind. */
	public static void merchantStep(Npc n, ServerLevel lv) {
		ServerPlayer p = lv.getServer().getPlayerList().getPlayer(n.escort);
		if (p == null || p.level() != lv || MERCHANTS.get(n.escort) != n) { n.discard(); return; }
		Float was = HP.put(n.getUUID(), n.getHealth());
		if (was != null && n.getHealth() < was - 0.5f) merchantHurt(n);
		double d2 = n.distanceToSqr(p);
		if (d2 > 32 * 32 && n.getTarget() == null) {
			int[] g = beside(lv, p);
			if (g != null) n.snapTo(g[0] + 0.5, g[1], g[2] + 0.5, n.getYRot(), 0);
			return;
		}
		if (n.getTarget() != null && n.getTarget().isAlive() && n.distanceToSqr(n.getTarget()) < 12 * 12) return;   // they fight back
		n.setTarget(null);
		if (d2 > 9) { if (n.getNavigation().isDone() || n.tickCount % 10 == 0) n.getNavigation().moveTo(p, 1.15); }
		else n.getNavigation().stop();
		if (n.tickCount % 200 == 0 && n.getHealth() < n.getMaxHealth()) { n.heal(4); HP.put(n.getUUID(), n.getHealth()); }
	}

	static final Map<UUID, Float> HP = new HashMap<>();

	/** The merchant has fallen: the escort fails. */
	public static void merchantDied(Npc n, DamageSource src) {
		if (!(n.level() instanceof ServerLevel lv)) return;
		ServerPlayer p = lv.getServer().getPlayerList().getPlayer(n.escort);
		KEPT.remove(n.getUUID());
		if (p == null || MERCHANTS.get(n.escort) != n) return;
		MERCHANTS.remove(n.escort);
		Cultivator c = ServerLogic.get(p);
		if (c.mission != null && "escort".equals(c.mission.kind)) fail(p, c, Lang.k(P + "escort.dead"));
	}

	/** The merchant was struck: the escort hears of it. */
	static void merchantHurt(Npc n) {
		if (!(n.level() instanceof ServerLevel lv)) return;
		ServerPlayer p = lv.getServer().getPlayerList().getPlayer(n.escort);
		if (p != null) SectLife.bar(p, Lang.plain(Lang.k(P + "escort.hurt", Math.round(100 * n.getHealth() / n.getMaxHealth()))), ChatFormatting.RED);
	}

	/* ------------------------------------------------------------------ a named beast */

	static EntityType<? extends Mob> beastType(String type) {
		return switch (type) {
			case "ravager" -> EntityTypes.RAVAGER;
			case "spider" -> EntityTypes.SPIDER;
			case "bear" -> EntityTypes.POLAR_BEAR;
			case "wolf" -> EntityTypes.WOLF;
			default -> EntityTypes.HOGLIN;
		};
	}

	static void beast(ServerPlayer p, Cultivator c, Cultivator.Mission m, ServerLevel lv, WorldData wd) {
		if (m.have >= m.need) return;
		Mob b = BEASTS.get(p.getUUID());
		double far = Math.hypot(p.getX() - m.x, p.getZ() - m.z);
		if (b != null && b.isAlive()) {
			if (b.getTarget() == null && b.distanceToSqr(p) < 24 * 24 && !p.isCreative()) b.setTarget(p);
			return;
		}
		if (far > BEAST_SENSE) return;
		// its ground, or near it: dry land with room to stand (grass and flowers are no bar)
		int[] at = null;
		for (int t = 0; t < 48 && at == null; t++) {
			double a = t * 2.4, r = t * 2;
			at = land(lv, wd, (int) Math.floor(m.x + Math.cos(a) * r), (int) Math.floor(m.z + Math.sin(a) * r), p.getBlockY());
		}
		// a lake or a cliff where it was seen: it comes to the hunter's own shore
		for (int t = 4; t < 24 && at == null; t++) {
			double a = t * 2.4, r = 6 + t;
			at = land(lv, wd, (int) Math.floor(p.getX() + Math.cos(a) * r), (int) Math.floor(p.getZ() + Math.sin(a) * r), p.getBlockY());
		}
		if (LOG) com.myriadthunder.MyriadThunder.LOGGER.info("[missions] beast {} at {} {}: player {} away, ground {}", m.place, m.x, m.z, Math.round(far), at == null ? "none" : at[0] + " " + at[1] + " " + at[2]);
		if (at == null) return;
		b = beastType(m.place).create(lv, EntitySpawnReason.EVENT);
		if (b == null) return;
		b.addTag(TAG);
		b.setCustomName(Component.literal(Lang.plain(m.name)).withStyle(ChatFormatting.GOLD));
		b.setCustomNameVisible(true);
		if (b instanceof net.minecraft.world.entity.monster.hoglin.Hoglin h) h.setImmuneToZombification(true);
		double mult = 3 + m.band;
		var hp = b.getAttribute(Attributes.MAX_HEALTH);
		if (hp != null) hp.setBaseValue(Math.max(30, hp.getBaseValue()) * mult);   // a wolf is as hard to kill as an ox
		var dmg = b.getAttribute(Attributes.ATTACK_DAMAGE);
		if (dmg != null) dmg.setBaseValue(dmg.getBaseValue() * (1.5 + 0.25 * m.band));
		b.setHealth(b.getMaxHealth());
		b.snapTo(at[0] + 0.5, at[1], at[2] + 0.5, lv.getRandom().nextFloat() * 360, 0);
		KEPT.add(b.getUUID());
		if (!lv.addFreshEntity(b)) { KEPT.remove(b.getUUID()); if (LOG) com.myriadthunder.MyriadThunder.LOGGER.info("[missions] the beast was not added"); return; }
		BEASTS.put(p.getUUID(), b);
		ServerLogic.say(p, Lang.plain(Lang.k(P + "beast.near", m.name)));
	}

	/** Dry land at (x, z) with room for a beast, in a chunk that is full now and in no site: {x, y, z}, or null. */
	static int[] land(ServerLevel lv, WorldData d, int x, int z, int py) {
		net.minecraft.world.level.chunk.LevelChunk ch = lv.getChunkSource().getChunkNow(x >> 4, z >> 4);
		if (ch == null || d.siteAt(x, z) != null) return null;
		int y = ch.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
		if (Math.abs(y - py) > 40) return null;
		BlockPos under = new BlockPos(x, y - 1, z);
		var st = ch.getBlockState(under);
		if (!st.getFluidState().isEmpty() || !st.isFaceSturdy(lv, under, net.minecraft.core.Direction.UP)) return null;
		for (int h = 0; h < 2; h++) {
			BlockPos q = new BlockPos(x, y + h, z);
			var a = ch.getBlockState(q);
			if (!a.getFluidState().isEmpty() || !a.getCollisionShape(lv, q).isEmpty()) return null;
		}
		return new int[]{x, y, z};
	}

	/* ------------------------------------------------------------------ the night's watch */

	static void guard(ServerPlayer p, Cultivator c, Cultivator.Mission m, ServerLevel lv, WorldData wd) {
		if (m.have >= m.need) return;
		List<Mob> live = NIGHT.get(p.getUUID());
		if (live != null) live.removeIf(x -> !x.isAlive());
		if (live != null && !live.isEmpty()) { for (Mob x : live) if (x.getTarget() == null && x.distanceToSqr(p) < 32 * 32) x.setTarget(p); return; }
		if (!night(lv)) return;
		WorldData.Site s = SectLife.root(wd, wd.siteAt(p.getBlockX(), p.getBlockZ()));
		if (s == null || !c.sect.equals(s.sect)) return;
		WorldData.Zone z = s.zoneAt(p.getBlockX(), p.getBlockY(), p.getBlockZ());
		if (z == null || !SectResources.fieldZone(z)) return;
		// a wave of three from the edge of the field, until the count is driven off
		List<Mob> wave = new ArrayList<>();
		int left = Math.min(3, m.need - m.have);
		for (int i = 0; i < left; i++) {
			double a = lv.getRandom().nextDouble() * Math.PI * 2;
			int bx = (int) Math.floor(p.getX() + Math.cos(a) * 12), bz = (int) Math.floor(p.getZ() + Math.sin(a) * 12);
			if (lv.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null) continue;
			int by = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
			Mob x = (i % 2 == 0 ? EntityTypes.HOGLIN : EntityTypes.SPIDER).create(lv, EntitySpawnReason.EVENT);
			if (x == null) continue;
			x.addTag(TAG);
			if (x instanceof net.minecraft.world.entity.monster.hoglin.Hoglin h) h.setImmuneToZombification(true);
			x.snapTo(bx + 0.5, by, bz + 0.5, lv.getRandom().nextFloat() * 360, 0);
			KEPT.add(x.getUUID());
			if (!lv.addFreshEntity(x)) { KEPT.remove(x.getUUID()); continue; }
			x.setTarget(p);
			wave.add(x);
		}
		if (wave.isEmpty()) return;
		NIGHT.put(p.getUUID(), wave);
		if (!m.met) { m.met = true; ServerLogic.say(p, Lang.plain(Lang.k(P + "guard.come"))); }
	}

	/** A player felled something: the named beast, or one of the night's beasts. */
	public static void onKill(ServerPlayer p, LivingEntity e) {
		if (!e.entityTags().contains(TAG)) return;
		Cultivator c = ServerLogic.get(p);
		Cultivator.Mission m = c.mission;
		KEPT.remove(e.getUUID());
		if (m == null) return;
		if ("beast".equals(m.kind) && BEASTS.get(p.getUUID()) == e) {
			BEASTS.remove(p.getUUID());
			m.have = m.need;
			ServerLogic.say(p, Lang.plain(Lang.k(P + "beast.slain", m.name)));
		} else if ("guard".equals(m.kind)) {
			List<Mob> live = NIGHT.get(p.getUUID());
			if (live == null || !live.remove(e)) return;
			Rules.missionProgress(c, "guard", 1);
			if (Rules.missionDone(c)) { putAway(p.getUUID()); ServerLogic.say(p, Lang.plain(m.giver == null ? Lang.k(P + "done") : Lang.k(P + "done.personal", m.giverName))); }
			else SectLife.bar(p, Lang.plain(Lang.k(P + "guard.progress", m.have, m.need)), ChatFormatting.GREEN);
		}
	}

	/** A body loading into the world with the mission tag that no mission keeps (a server restart, a chunk saved with it) is put away. */
	public static boolean stray(Entity e) { return e.entityTags().contains(TAG) && !KEPT.contains(e.getUUID()); }

	/* ------------------------------------------------------------------ the beast garden */

	/** Right-click one of the sect's beasts on the garden task (with anything but its food in hand). */
	public static InteractionResult useEntity(Player player, Level level, InteractionHand hand, Entity e, EntityHitResult hit) {
		if (!(player instanceof ServerPlayer p) || level.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
		Cultivator c = ServerLogic.get(p);
		if (c.mission == null || !"garden".equals(c.mission.kind) || c.mission.have >= c.mission.need || !e.entityTags().contains(Sites.TAG)) return InteractionResult.PASS;
		if (SectResources.food(p.getItemInHand(hand))) return InteractionResult.PASS;   // feeding is the feed mission's
		if (SectResources.own(c, e.blockPosition()) == null) return InteractionResult.PASS;
		long now = level.getGameTime();
		Long last = GATHERED.get(e.getUUID());
		if (last != null && now - last < GATHER_AGAIN) { SectLife.bar(p, Lang.plain(Lang.k(P + "garden.again")), ChatFormatting.GRAY); return InteractionResult.SUCCESS; }
		GATHERED.put(e.getUUID(), now);
		ItemStack got = produce(e);
		if (!got.isEmpty()) ServerLogic.give(p, got);
		((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 4, 0.3, 0.2, 0.3, 0);
		level.playSound(null, e.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.8f, 1.2f);
		Rules.missionProgress(c, "garden", 1);
		if (Rules.missionDone(c)) ServerLogic.say(p, Lang.plain(c.mission.giver == null ? Lang.k(P + "done") : Lang.k(P + "done.personal", c.mission.giverName)));
		else SectLife.bar(p, Lang.plain(Lang.k(P + "garden.progress", c.mission.have, c.mission.need)), ChatFormatting.GREEN);
		return InteractionResult.SUCCESS;
	}

	/** What a beast of the garden gives: its wool, feathers, an egg, or hide. */
	static ItemStack produce(Entity e) {
		String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return switch (id) {
			case "sheep" -> new ItemStack(Items.WOOL.white());
			case "chicken" -> new ItemStack(Items.FEATHER, 2);
			case "cow", "mooshroom", "goat" -> new ItemStack(Items.LEATHER);
			case "pig" -> new ItemStack(Items.BROWN_MUSHROOM);
			case "rabbit" -> new ItemStack(Items.RABBIT_HIDE);
			case "bee" -> new ItemStack(Items.HONEYCOMB);
			default -> new ItemStack(Items.STRING);
		};
	}

	/* ------------------------------------------------------------------ the letter */

	/** The sealed letter: who it is from and for, in its data. */
	public static ItemStack letter(String from, String toSite) {
		ItemStack s = new ItemStack(com.myriadthunder.V6Wares.SEALED_LETTER != null ? com.myriadthunder.V6Wares.SEALED_LETTER : Items.PAPER);
		String toName = placeName(toSite);
		s.set(DataComponents.ITEM_NAME, V6Logic.tx(P + "letter.name", toName));
		s.set(DataComponents.LORE, new ItemLore(List.of(V6Logic.tx(P + "letter.lore", Lang.k(Lang.NS + "sect." + from)).withStyle(ChatFormatting.GRAY))));
		net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
		t.putString("mt_letter", toSite);
		s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return s;
	}

	static boolean isLetter(ItemStack s, String toSite) {
		CustomData d = s.get(DataComponents.CUSTOM_DATA);
		if (d == null) return false;
		return toSite.equals(d.copyTag().getStringOr("mt_letter", ""));
	}

	static boolean takeLetter(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (c.mission == null || c.mission.place == null) return false;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (isLetter(s, c.mission.place)) { s.shrink(1); return true; }
		}
		return false;
	}

	/** At another sect, to an elder, the gate or the registrar: hand over the letter. */
	public static void deliver(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		Cultivator.Mission ms = c.mission;
		if (ms == null || !"letter".equals(ms.kind) || ms.have >= ms.need || !s.id.equals(ms.place)) return;
		if (!(m.rank >= Data.RANK_ELDER || "gate".equals(m.role) || "registrar".equals(m.role) || "examiner".equals(m.role))) return;
		t.opt(Lang.k(P + "letter.give"), null, true, q -> {
			Cultivator cc = ServerLogic.get(q);
			if (cc.mission == null || !"letter".equals(cc.mission.kind)) return;
			if (!takeLetter(q)) { SectLife.note(q, People.title(s, m), Lang.k(P + "letter.lost")); return; }
			cc.mission.have = cc.mission.need;
			SectRelations.deed(s.sect, cc.sect);   // a courtesy kept: the sects think a little better of each other
			SectLife.note(q, People.title(s, m), Lang.k(P + "letter.given", Lang.k(Lang.NS + "sect." + cc.sect)), cc.mission.giver == null ? Lang.k(P + "done") : Lang.k(P + "done.personal", cc.mission.giverName));
		});
	}

	/* ------------------------------------------------------------------ personal tasks and chains */

	/** An elder of the player's own sect (their master or any other): a task, or the report of one. */
	public static void personal(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		if (m.rank < Data.RANK_ELDER || !s.sect.equals(c.sect)) return;
		String giver = Halls.masterId(s.sect, m.id);
		boolean master = giver.equals(c.master);
		double favour = master ? c.favour : c.elderFavour.getOrDefault(giver, 0.0);
		Cultivator.Mission held = c.mission;
		if (held != null && giver.equals(held.giver)) {
			MissionBoard.Kind k = MissionBoard.kind(held.kind);
			if (held.chain > 0) t.say(Lang.k(P + "chain.title", held.step + 1, held.chain, held.giverName));
			if (k != null) t.say(describe(p, c, held, k));
			t.say(Lang.k(P + "board.have", held.have, held.need));
			t.opt(Lang.k(P + "report"), null, true, q -> report(q, s, m));
			t.opt(Lang.k(P + "giveup.personal"), Lang.k(P + "board.giveup.tip", Math.round(MissionBoard.failCost(held.reward, c.merit))), true, q -> { giveUp(q, ServerLogic.get(q)); SectLife.talkAgain(q, s, m); });
			return;
		}
		if (favour > 0) t.say(Lang.k(P + "favour", (int) Math.floor(favour)));
		if (c.rank < Data.RANK_INNER && !master) return;   // an outer disciple runs errands for their own master only
		long day = today(p.level());
		Long asked = c.askedDay.get(giver);
		boolean chain = master || favour >= MissionBoard.CHAIN_FAVOUR;
		int band = MissionBoard.band(c.rank);
		WorldData wd = WorldData.get(p.level().getServer());
		WorldData.Site home = Sites.homeOf(wd, c.sect);
		if (home == null) return;
		List<MissionBoard.Kind> ks = MissionBoard.chain(wd.seed, giver, day, means(wd, home), chain ? MissionBoard.CHAIN_STEPS : 1);
		if (ks.isEmpty()) return;
		double pay = MissionBoard.personalPay(ks.get(0), band, d.tau);
		String why = held != null ? Lang.k(P + "ask.busy") : asked != null && asked >= day ? Lang.k(P + "ask.today") : null;
		String tip = why != null ? why : chain ? Lang.k(P + "ask.chain.tip", People.title(s, m), ks.size(), Math.round(pay)) : Lang.k(P + "ask.tip", People.title(s, m), Math.round(pay));
		t.opt(Lang.k(P + "ask"), tip, why == null, q -> ask(q, s, m, ks, 0));
	}

	/** The master or elder gives step `step` of their run of tasks. */
	static void ask(ServerPlayer p, WorldData.Site s, Roster.Member m, List<MissionBoard.Kind> ks, int step) {
		Cultivator c = ServerLogic.get(p);
		if (c.mission != null) { SectLife.note(p, People.title(s, m), Lang.k(P + "ask.busy")); return; }
		WorldData wd = WorldData.get(p.level().getServer());
		WorldData.Site home = Sites.homeOf(wd, c.sect);
		if (home == null) return;
		long day = today(p.level());
		MissionBoard.Kind k = ks.get(step);
		int band = MissionBoard.band(c.rank), text = (int) Math.floorMod(day * 7 + step * 13 + m.id, 64);
		Target g = target(wd, home, k, text);
		if (g == null) return;
		String giver = Halls.masterId(s.sect, m.id);
		Cultivator.Mission ms = start(c, k, band, MissionBoard.need(k, band), MissionBoard.personalPay(k, band, Rules.derive(c).tau), text, day, g);
		ms.giver = giver; ms.giverName = People.title(s, m);
		ms.chain = ks.size() > 1 ? ks.size() : 0; ms.step = step;
		// the rest of the chain is kept in the kind list's ids, so it survives a save
		if (ms.chain > 0) { StringBuilder sb = new StringBuilder(); for (MissionBoard.Kind x : ks) sb.append(sb.length() > 0 ? "," : "").append(x.id()); c.askedDay.put(giver, day); chains(c).put(giver, sb.toString()); }
		else c.askedDay.put(giver, day);
		begin(p, c, ms);
		SectLife.Talk t = new SectLife.Talk(People.title(s, m), Lang.k(P + "task.title", People.title(s, m)));
		if (ms.chain > 0) t.say(Lang.k(P + "chain.title", step + 1, ms.chain, ms.giverName));
		t.say(describe(p, c, ms, k));
		SectLife.show(p, t);
	}

	/** The runs of tasks under way, by giver: the kinds in order (kept in the cultivator's askedDay map's sibling). */
	static Map<String, String> chains(Cultivator c) {
		if (c.chains == null) c.chains = new HashMap<>();
		return c.chains;
	}

	/** Report a personal task done to the one who gave it. */
	static void report(ServerPlayer p, WorldData.Site s, Roster.Member m) {
		Cultivator c = ServerLogic.get(p);
		Cultivator.Mission ms = c.mission;
		String giver = Halls.masterId(s.sect, m.id);
		if (ms == null || !giver.equals(ms.giver)) return;
		boolean bag = ms.kind.equals("herbs") || ms.kind.equals("cores");
		if (bag && !Rules.missionDone(c)) Rules.missionProgress(c, ms.kind, SectLife.takeAny(p, ms.kind.equals("herbs") ? Data.Ingredient.HERB_COMMON : Data.Ingredient.BEAST_CORE, ms.need - ms.have));
		if (!Rules.missionDone(c)) { SectLife.note(p, People.title(s, m), Lang.k(P + "report.notyet", ms.have, ms.need)); return; }
		int step = ms.step, chain = ms.chain;
		double pay = ms.reward;
		Rules.addMerit(c, pay);
		c.rep.merge(c.sect, 1.0, Double::sum);
		boolean master = giver.equals(c.master);
		double fav = MissionBoard.FAVOUR_TASK;
		boolean last = chain == 0 || step + 1 >= chain;
		if (chain > 0 && last) fav += MissionBoard.FAVOUR_CHAIN;
		if (master) { String taught = Halls.addFavour(c, fav); if (taught != null) ServerLogic.say(p, Lang.plain(taught)); }
		else c.elderFavour.merge(giver, fav, Double::sum);
		c.mission = null;
		putAway(p.getUUID());
		SectLife.Talk t = new SectLife.Talk(People.title(s, m), null);
		if (chain > 0 && last) {
			int g = MissionBoard.crystalGrade(Rules.derive(c).tau);
			ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[g], MissionBoard.CHAIN_CRYSTALS));
			t.say(Lang.k(P + "chain.end", Math.round(pay), Math.round(fav), MissionBoard.CHAIN_CRYSTALS));
			chains(c).remove(giver);
			SectLife.show(p, t);
			return;
		}
		t.say(Lang.k(P + "report.paid", Math.round(pay), Math.round(fav)));
		if (chain > 0) {
			List<MissionBoard.Kind> ks = new ArrayList<>();
			String run = chains(c).get(giver);
			if (run != null) for (String id : run.split(",")) { MissionBoard.Kind k = MissionBoard.kind(id); if (k != null) ks.add(k); }
			if (ks.size() == chain) {
				SectLife.show(p, t);
				ask(p, s, m, ks, step + 1);
				ServerLogic.say(p, Lang.plain(Lang.k(P + "chain.next", step + 2, chain)));
				return;
			}
		}
		SectLife.show(p, t);
	}

	/* ------------------------------------------------------------------ tests */

	/** Test hooks: the merchant, the named beast and the night's beasts of a player, as they stand now. */
	public static Npc merchantOf(ServerPlayer p) { return MERCHANTS.get(p.getUUID()); }
	public static Mob beastOf(ServerPlayer p) { return BEASTS.get(p.getUUID()); }
	public static List<Mob> nightOf(ServerPlayer p) { return NIGHT.getOrDefault(p.getUUID(), List.of()); }
	public static void takeForTest(ServerPlayer p, MissionBoard.Posting post) { take(p, post, today(p.level())); }
	public static void reportForTest(ServerPlayer p, WorldData.Site s, Roster.Member m) { report(p, s, m); }
	public static double handInForTest(ServerPlayer p) { return handIn(p, ServerLogic.get(p)); }
	public static WorldData.Site townForTest(WorldData d, WorldData.Site home) { return townFor(d, home); }
	public static WorldData.Site letterToForTest(WorldData d, String sect) { return letterTo(d, sect); }
	public static void askForTest(ServerPlayer p, WorldData.Site s, Roster.Member m) {
		Cultivator c = ServerLogic.get(p);
		WorldData wd = WorldData.get(p.level().getServer());
		String giver = Halls.masterId(s.sect, m.id);
		double favour = giver.equals(c.master) ? c.favour : c.elderFavour.getOrDefault(giver, 0.0);
		boolean chain = giver.equals(c.master) || favour >= MissionBoard.CHAIN_FAVOUR;
		ask(p, s, m, MissionBoard.chain(wd.seed, giver, today(p.level()), means(wd, Sites.homeOf(wd, c.sect)), chain ? MissionBoard.CHAIN_STEPS : 1), 0);
	}
}
