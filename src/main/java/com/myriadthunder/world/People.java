package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Creatures;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The people of the world's sites, brought into the game while a player is near and put away again when
 * nobody is. Who they are, and whether they still live, is in the roster; the bodies come and go.
 */
public final class People {
	private People() {}

	static final Map<String, Npc> LIVE = new HashMap<>();
	static final int NEAR = 56, FAR = 96;

	static String key(String site, int member) { return site + "#" + member; }

	public static boolean known(Npc n) { return LIVE.get(key(n.site, n.member)) == n; }

	public static void clear() { LIVE.clear(); }

	public static WorldData.Site siteOf(Npc n) {
		WorldData d = WorldData.peek();
		return d == null ? null : d.site(n.site);
	}

	public static Roster.Member memberOf(Npc n) {
		WorldData.Site s = siteOf(n);
		return s == null ? null : s.member(n.member);
	}

	public static Npc bodyOf(WorldData.Site s, Roster.Member m) {
		Npc n = LIVE.get(key(s.id, m.id));
		return n != null && n.isAlive() ? n : null;
	}

	/** "Elder Li Wei", "Guard Zhao Gang", "Matriarch Su Lan". */
	public static String title(WorldData.Site s, Roster.Member m) {
		if (s.kind.equals("charter")) { String t = CharterCourts.title(s, m); if (t != null) return t; }   // 2.5.1.7: the Charter Courts' envoys and guards
		if (s.kind.equals("sect") || s.kind.equals("camp")) {
			return switch (m.rank) {
				case Data.RANK_LEADER -> "Sect Leader " + m.name; case Data.RANK_ANCESTOR -> "Ancestor " + m.name; case Data.RANK_GRAND -> "Grand Elder " + m.name;
				case Data.RANK_ELDER -> "Elder " + m.name; case Data.RANK_CORE -> "Core Disciple " + m.name; case Data.RANK_INNER -> "Inner Disciple " + m.name;
				default -> m.name;
			};
		}
		{ String t = TreePeople.title(s, m); if (t != null) return t; }   // 2.5.1.7: a tree person's title (non-null only when m.pid is set, D-T3)
		if (s.estate != null) { String t = EstateHousehold.title(s, m); if (t != null) return t; }   // 2.5.1.6: an estate's officers and wardens (†14)
		return switch (m.role) {
			case "guard" -> "Guard " + m.name; case "palaceguard" -> "Imperial Guard " + m.name; case "captain" -> "Guard Captain " + m.name; case "emperor" -> "The Emperor";
			case "merchant" -> "Merchant " + m.name; case "innkeeper" -> "Innkeeper " + m.name; case "patriarch" -> "Patriarch " + m.name; case "matriarch" -> "Matriarch " + m.name;
			case "tourney_judge", "peak_judge" -> "Judge " + m.name;   // 2.4.16
			case "hermit" -> "Hermit " + m.name; case "martial_hermit" -> "Wandering Master " + m.name; case "remnant" -> "Lingering Will of " + m.name;   // 2.4.34
			case "headman" -> "Village Elder " + m.name; case "healer" -> "Healer " + m.name; case "liaison" -> "Liaison " + m.name; case "watcher" -> "Watcher " + m.name; case "host" -> "Host " + m.name;   // 2.4.48
			default -> m.role.startsWith(Travel.ENVOY) ? "Envoy " + m.name : m.name;   // 2.4.45
		};
	}

	/** The uniform of a rank: outer, inner and core disciples, elders (and grand elders), leaders (and ancestors) each have their own. */
	static String rankLook(int rank) {
		return rank >= Data.RANK_LEADER ? "leader" : rank >= Data.RANK_ELDER ? "elder" : rank == Data.RANK_CORE ? "core" : rank == Data.RANK_INNER ? "inner" : "disciple";
	}

	/** Looks per rank and sex within a sect (tools/v6/people.py VARIANTS): the base one and three more, so a hall of disciples is not a row of twins. Leaders keep the one look that names them. */
	static final int LOOKS = 4;

	/** The suffix of a member's texture: "" for the base look, "_1" to "_3" for the others, picked by id and so the same on every load. */
	static String variant(Roster.Member m) {
		if (m.rank >= Data.RANK_LEADER) return "";
		int v = Math.floorMod(m.id * 7 + m.rank * 3 + (m.female ? 1 : 0), LOOKS);
		return v == 0 ? "" : "_" + v;
	}

	/** The sect whose colours a named family wears (its seat's friendliest sect), or null for a nameless family or one with no such sect. */
	static String familySect(WorldData.Site s) {
		return s.house == null ? null : robes(s.branch != null ? s.branch : s.house);
	}

	/** The sect whose colours a seat's family wears, or null (coretest checks every seat's robes exist). */
	public static String robes(String seat) {
		if (seat == null || com.myriadthunder.core.Families.houseOf(seat) == null) return null;
		String sect = com.myriadthunder.core.Families.friend(seat);
		return sect != null && FAMILY_ROBES.contains(sect) ? sect : null;
	}

	/**
	 * 2.5.1.8 (ruling 6, Daniel 2026-11-29): someone of the trees who married into another house wears either the new family's
	 * robes or the robes of the house they were born into (a person id's house is the house of their birth), a choice fixed by the
	 * person id. Null for the new family's (or for anyone born into this house, or not of the trees).
	 */
	static String bornRobes(WorldData.Site s, Roster.Member m) {
		if (m.pid == null || s.house == null || m.rank >= Data.RANK_LEADER) return null;
		int k = m.pid.indexOf(':');
		String born = k > 0 ? m.pid.substring(0, k) : null;
		if (born == null || born.equals(s.house) || (com.myriadthunder.core.LookCode.fnv(m.pid + "#robes") & 1) == 0) return null;
		return robes(born);
	}

	/** 2.5.1.9: the sects whose drawn leader is a woman, and whose drawn second (a grand elder) is a man (npc_catalogue.json). */
	static final java.util.Set<String> LEADER_F = java.util.Set.of("frost", "verdant", "bloodmoon", "wind", "starpalace", "phoenix"),
		SECOND_M = java.util.Set.of("frost", "verdant", "bloodmoon", "wind", "vajra", "starpalace", "phoenix");

	/**
	 * 2.5.1.9 (plan 06): the hand-drawn figure of a sect member, or null. Each of the 19 sects has four: its leader, a second
	 * (the first grand elder), and two elders (the first man and the first woman of elder rank). A figure goes to the first
	 * living member of its rank and sex in roster order, so a sect whose leader is not of the drawn figure's sex keeps the
	 * generated leader († the same figures in every world would need the rosters' sexes fixed to the drawings).
	 */
	static String drawn(WorldData.Site s, Roster.Member m) {
		if (s.sect == null || !FAMILY_ROBES.contains(s.sect) || m.pid != null) return null;
		String slot; boolean f;
		if (m.rank == Data.RANK_LEADER) { slot = "leader"; f = LEADER_F.contains(s.sect); }
		else if (m.rank == Data.RANK_GRAND) { slot = "second"; f = !SECOND_M.contains(s.sect); }
		else if (m.rank == Data.RANK_ELDER) { f = m.female; slot = f ? "elder_2" : "elder_1"; }
		else return null;
		if (m.female != f) return null;
		for (Roster.Member q : s.roster) {
			if (q.dead || q.rank != m.rank || q.female != f || q.pid != null) continue;
			return q == m ? s.sect + "_" + slot + "_drawn" : null;   // the first of this rank and sex wears it
		}
		return null;
	}

	/** The sects with family robes (tools/resources.py, people.SECT_LIST): every sect of the game. */
	public static final java.util.Set<String> FAMILY_ROBES = java.util.Set.of("thunder", "furnace", "sword", "ironmountain", "tigercrane", "vajra", "cauldron", "bagua", "evergreen",
		"starpalace", "bloodmoon", "poison", "soul", "wind", "frost", "verdant", "taijisword", "phoenix", "dragon");

	static String skin(WorldData.Site s, Roster.Member m) {
		String g = m.female ? "f" : "m";
		if (s.kind.equals("charter")) { String k = CharterCourts.skin(s, m); if (k != null) return k; }   // 2.5.1.7
		// 2.5.1.16: a person of the family trees wears their own drawn skin everywhere but in a sect, where the sect's robes rule
		if (m.pid != null && !s.kind.equals("sect") && !s.kind.equals("camp")) { String k = FamilySkins.of(m.pid); if (k != null) return k; }
		if (s.kind.equals("sect")) {
			String drawn = drawn(s, m);   // 2.5.1.9: the hand-drawn leaders and elders
			if (drawn != null) return drawn;
			if (FallenDisciples.is(s, m)) return s.sect + "_" + rankLook(m.rank) + "_" + g + "_fallen";   // 2.5.1.9: fallen to the lowest echelon
		}
		if (s.kind.equals("sect") || s.kind.equals("camp")) return s.sect + "_" + rankLook(m.rank) + "_" + g + variant(m);
		if (s.kind.equals("family")) {
			// 2.5.1.6 (Daniel 2026-11-25): a named family dresses in the colours of the sect it is friendliest with, with no crest and
			// no sect marks: the kin in the outer robe's colours, the head in the inner robe. A nameless family keeps its own clothes.
			String fs = familySect(s);
			String old = bornRobes(s, m);
			if (old != null) fs = old;
			if (fs != null) return m.rank >= Data.RANK_LEADER ? fs + "_family_head_" + g : fs + "_family_kin_" + g + variant(m);
			return "family_" + Math.floorMod(s.seed, 3) + "_" + g;
		}
		return switch (m.role) {
			case "guard" -> "guard_m"; case "palaceguard", "captain" -> "imperial_guard_m"; case "emperor" -> "emperor_m";
			case "merchant" -> "merchant_" + g; case "innkeeper" -> "innkeeper_" + g;
			case "tourney_judge", "peak_judge" -> "judge_" + g;   // 2.4.16 (Sonnet)
			case "hermit" -> "hermit_" + g; case "martial_hermit" -> "martial_hermit_" + g; case "remnant" -> "remnant_" + g;   // 2.4.34 (Sonnet)
			case "liaison", "watcher" -> s.sect != null ? s.sect + "_disciple_" + g + variant(m) : "townsman_" + (m.id % 3) + "_" + g;   // 2.4.48: the sect's own, in outer robes
			case "host" -> "innkeeper_" + g;
			default -> m.role.startsWith(Travel.ENVOY) ? m.role.substring(Travel.ENVOY.length()) + "_inner_" + g : "townsman_" + (m.id % 3) + "_" + g;   // 2.4.45: an envoy wears the sect's inner robes
		};
	}

	static boolean daytime(ServerLevel lv) { return lv.getOverworldClockTime() % 24000L < 12500; }

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 3) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		ServerLevel lv = server.overworld();
		boolean day = daytime(lv);
		long today = lv.getOverworldClockTime() / 24000L;
		int spawned = 0;
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level() != lv || p.isSpectator()) continue;
			double px = p.getX(), pz = p.getZ();
			for (WorldData.Site s : d.sites) {
				if (px < s.x0 - NEAR || px > s.x1 + NEAR || pz < s.z0 - NEAR || pz > s.z1 + NEAR || !s.homes) continue;
				WorldData.Site root = s.parent == null ? s : d.site(s.parent);
				if (root == null) continue;
				if (s.staffed < SectStaff.ROUND && (s.kind.equals("sect") || s.kind.equals("capital") || TownWards.is(s))) SectStaff.ensure(d, s);   // 2.4.45: the capital's envoys
				for (Roster.Member m : s.roster) {
					if (m.dead || spawned >= 10) continue;
					if ((s.estate != null && !EstateHousehold.present(s, m, today)) || !PalaceWing.present(s, m, today)) continue;   // 2.5.1.6: the estate's rota (O1); 2.5.1.7: the wing's (D-X5)
					int ax = day && m.hasPost ? m.px : m.hx, ay = day && m.hasPost ? m.py : m.hy, az = day && m.hasPost ? m.pz : m.hz;
					// 2.4.12: a sect member appears where the sect's day has them now
					SectRoutine.Place pl = SectRoutine.place(s, m, new BlockPos(m.hx, m.hy, m.hz), m.hasPost ? new BlockPos(m.px, m.py, m.pz) : null, 2, lv.getOverworldClockTime());
					if (pl != null) { ax = pl.at().getX(); ay = pl.at().getY(); az = pl.at().getZ(); }
					double dx = ax - px, dz = az - pz;
					if (dx * dx + dz * dz > NEAR * NEAR) continue;
					String k = key(s.id, m.id);
					Npc old = LIVE.get(k);
					if (old != null && old.isAlive() && !old.isRemoved()) continue;
					if (!root.isBuilt(ChunkPos.pack(ax >> 4, az >> 4)) || !lv.isLoaded(new BlockPos(ax, ay, az))) continue;
					Npc n = body(lv, s, m, ax, ay, az, pl != null ? pl.r() : -1, day);
					if (n == null) continue;
					if (lv.addFreshEntity(n)) { LIVE.put(k, n); spawned++; }
				}
				if (spawned < 10 && PalaceWing.EAST.equals(s.branch) && s.estate != null && PalaceWing.east(today) && visit(lv, d, s, root, px, pz, day)) spawned++;
			}
		}
		for (Iterator<Map.Entry<String, Npc>> it = LIVE.entrySet().iterator(); it.hasNext(); ) {
			Npc n = it.next().getValue();
			if (n.isRemoved() || !n.isAlive()) { it.remove(); continue; }
			boolean seen = false;
			for (ServerPlayer p : ServerLogic.players(server)) if (p.level() == n.level() && p.distanceToSqr(n) < FAR * FAR) { seen = true; break; }
			if (!seen) { n.discard(); it.remove(); }
		}
	}

	/**
	 * 2.5.1.8 (ruling 14): on his days at the Eastern Palace, the imperial heir Xuan Chuan (a member of the palace wing, so one body
	 * under the wing's key, never two) stands by the head of the Eastern Palace's estate. True when a body was made.
	 */
	static boolean visit(ServerLevel lv, WorldData d, WorldData.Site s, WorldData.Site root, double px, double pz, boolean day) {
		WorldData.Site wing = d.site(PalaceWing.ID);
		if (wing == null || s.roster.isEmpty()) return false;
		Roster.Member heir = null;
		for (Roster.Member m : wing.roster) if (PalaceWing.HEIR_EAST.equals(m.pid)) heir = m;
		Roster.Member host = s.roster.get(0);
		if (heir == null || heir.dead) return false;
		String k = key(wing.id, heir.id);
		Npc old = LIVE.get(k);
		if (old != null && old.isAlive() && !old.isRemoved()) return false;
		int ax = (day && host.hasPost ? host.px : host.hx) + 2, ay = day && host.hasPost ? host.py : host.hy, az = day && host.hasPost ? host.pz : host.hz;
		double dx = ax - px, dz = az - pz;
		if (dx * dx + dz * dz > NEAR * NEAR) return false;
		if (!root.isBuilt(ChunkPos.pack(ax >> 4, az >> 4)) || !lv.isLoaded(new BlockPos(ax, ay, az))) return false;
		Npc n = body(lv, wing, heir, ax, ay, az, 4, day);
		if (n == null) return false;
		n.home = new BlockPos(ax, ay, az); n.post = null;   // he keeps to the Eastern Palace while he is there
		if (!lv.addFreshEntity(n)) return false;
		LIVE.put(k, n);
		return true;
	}

	/** A member's body, made at (ax, ay, az) and kept to radius r there (or to post or home when r is -1), not yet added. */
	static Npc body(ServerLevel lv, WorldData.Site s, Roster.Member m, int ax, int ay, int az, int r, boolean day) {
		Npc n = Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
		if (n == null) return null;
		n.site = s.id; n.member = m.id; n.tau = m.tau();
		n.home = new BlockPos(m.hx, m.hy, m.hz);
		n.post = m.hasPost ? new BlockPos(m.px, m.py, m.pz) : null;
		boolean still = m.role.equals("merchant") || m.role.equals("registrar") || m.role.equals("innkeeper") || m.role.equals("healer") || m.role.equals("liaison") || m.role.equals("watcher") || m.role.equals("host") || m.role.equals("emperor") || m.role.contains("guard") || m.role.equals("gate") || m.role.equals("tourney_judge") || m.role.equals("peak_judge") || m.role.startsWith(Travel.ENVOY)
			|| (s.estate != null && m.role.equals("warden"))   // 2.5.1.6: an estate's wardens keep to the gate
			|| m.role.startsWith("envoy_");   // 2.5.1.7: a Charter Court's envoy
		n.homeR = still ? 2 : m.rank == Data.RANK_OUTER && s.kind.equals("sect") ? 10 : 5;
		n.setSkin(skin(s, m));
		n.setLook(Looks.code(s, m));   // 2.5.1.7: family looks (0 = none)
		n.setCustomName(Component.literal(title(s, m)));
		n.snapTo(ax + 0.5, ay, az + 0.5, lv.getRandom().nextFloat() * 360, 0);
		n.setHomeTo(new BlockPos(ax, ay, az), r >= 0 ? r : day && m.hasPost ? n.postR : n.homeR);
		ItemStack held = held(s, m);
		if (!held.isEmpty()) { n.setItemSlot(EquipmentSlot.MAINHAND, held); n.setDropChance(EquipmentSlot.MAINHAND, 0); }
		return n;
	}

	/** 2.4.35: a member called to a place (an onlooker at a trial): their body, made there if it is not about. */
	public static Npc summon(ServerLevel lv, WorldData.Site s, Roster.Member m, BlockPos at) {
		Npc old = LIVE.get(key(s.id, m.id));
		if (old != null && old.isAlive() && !old.isRemoved()) return old;
		if (!lv.isLoaded(at)) return null;
		Npc n = body(lv, s, m, at.getX(), at.getY(), at.getZ(), 1, daytime(lv));
		if (n == null || !lv.addFreshEntity(n)) return null;
		LIVE.put(key(s.id, m.id), n);
		return n;
	}

	static ItemStack held(WorldData.Site s, Roster.Member m) {
		if (m.role.contains("guard") || m.role.equals("captain")) return new ItemStack(m.role.equals("guard") ? Items.IRON_SWORD : Items.IRON_SPEAR);
		if (s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital")) return ItemStack.EMPTY;
		boolean armed = m.rank >= Data.RANK_ELDER || m.role.equals("gate") || s.kind.equals("camp") || (s.kind.equals("family") && m.rank == Data.RANK_LEADER)
			|| (s.estate != null && m.role.equals("warden"));   // 2.5.1.6: an estate's wardens (†13)
		if (!armed) return ItemStack.EMPTY;
		Data.Sect S = s.sect == null ? null : Data.sect(s.sect);
		if (S != null && S.body()) return ItemStack.EMPTY;
		Data.WeaponKind k = "sword".equals(s.sect) ? Data.WeaponKind.SWORD : Data.WeaponKind.values()[(m.id + (int) Math.floorMod(s.seed, 4)) % 3];
		return Wares.weapon(k, m.rank >= Data.RANK_GRAND ? 2 : m.rank >= Data.RANK_ELDER ? 1 : 0);
	}

	/** Someone in the roster has died: the rolls are amended, and a fallen leader's seat is filled. */
	public static void died(Npc n, DamageSource src) {
		LIVE.remove(key(n.site, n.member), n);
		WorldData d = WorldData.peek();
		WorldData.Site s = siteOf(n);
		Roster.Member m = memberOf(n);
		if (d == null || s == null || m == null || m.dead) return;
		MinecraftServer server = n.level().getServer();
		m.dead = true;
		d.touch();
		String who = title(s, m);
		boolean sect = s.kind.equals("sect");
		if (sect && m.rank >= Data.RANK_ELDER) s.deceased.add(who);
		if (src.getEntity() instanceof ServerPlayer p) {
			Cultivator c = ServerLogic.get(p);
			String id = sect || s.kind.equals("camp") || s.kind.equals("charter") ? s.sect : s.kind.equals("family") ? s.id : "empire";   // 2.5.1.7: a Charter Court answers to its Pillar
			if (Hamlets.is(s)) Hamlets.killed(c, s);   // 2.4.48: the village turns cold, and half of it reaches its sect
			else c.rep.merge(id, m.rank >= Data.RANK_ELDER ? -100.0 : -30.0, Double::sum);
			s.anger = 600;
			if (id.equals(c.sect) && sect) SectLaw.offend(p, s, com.myriadthunder.core.Discipline.Offence.KILL, null);   // 2.4.36: the ladder (orthodox: cast out)
			int g = Math.max(0, Math.min(4, (int) Math.floor(m.tau()) - 1));
			if (m.tau() >= 1) n.spawnAtLocation((ServerLevel) n.level(), new ItemStack(Wares.CRYSTAL_ITEM[g], 1 + n.getRandom().nextInt(3)));
			WorldData.Site root = s.parent == null ? s : d.site(s.parent);
			ImperialGlue.killed(p, root == null ? s : root, m);   // 2.5.1.7: a bystander killed in a ward withdraws Imperial Support
		}
		if (sect && m.rank == Data.RANK_LEADER) succession(server, d, s, who + " has fallen.");
		if (s.kind.equals("family") && m.rank == Data.RANK_LEADER) {
			Roster.Member next = s.estate != null ? EstateHousehold.successor(s.roster) : Roster.strongest(s.roster);   // 2.5.1.6: heir, steward, strongest (†15)
			if (next != null) { next.rank = Data.RANK_LEADER; next.role = next.female ? "matriarch" : "patriarch"; refresh(s, next); }
		}
	}

	/** Fill an empty seat: a player who is the sect's strongest grand elder takes it, else the strongest grand elder or elder. */
	public static void succession(MinecraftServer server, WorldData d, WorldData.Site s, String why) {
		double year = WorldData.year(server);
		Roster.Member best = null;
		for (int rank = Data.RANK_GRAND; rank >= Data.RANK_ELDER && best == null; rank--)
			for (Roster.Member m : s.roster) if (!m.dead && m.rank == rank && (best == null || m.tau() > best.tau())) best = m;
		ServerPlayer heir = null;
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (!s.sect.equals(c.sect) || c.rank != Data.RANK_GRAND) continue;
			double t = Rules.derive(c).tau;
			if ((best == null || best.rank < Data.RANK_GRAND || t >= best.tau()) && (heir == null || t > Rules.derive(ServerLogic.get(heir)).tau)) heir = p;
		}
		String news;
		if (heir != null) {
			Rules.setRank(ServerLogic.get(heir), Data.RANK_LEADER, ServerLogic.env(heir));
			s.leaderPlayer = heir.getUUID().toString();
			news = why + " " + heir.getName().getString() + " takes the seat of the " + s.name + ".";
		} else {
			s.leaderPlayer = null;
			Roster.Member next = Roster.succeed(s.roster, year);
			if (next == null) news = why + " The " + s.name + " has no one left to lead it.";
			else { news = why + " " + next.name + " takes the seat of the " + s.name + "."; refresh(s, next); }
		}
		d.touch();
		for (ServerPlayer p : ServerLogic.players(server)) {
			Cultivator c = ServerLogic.get(p);
			if (s.sect.equals(c.sect) || s.dist(p.getX(), p.getZ()) < 400) p.sendSystemMessage(Component.literal(news).withStyle(ChatFormatting.GOLD));
		}
	}

	/** Someone's rank changed: let their body be made again with the new name and robes. */
	public static void refresh(WorldData.Site s, Roster.Member m) {
		Npc n = LIVE.remove(key(s.id, m.id));
		if (n != null) n.discard();
	}

	public static boolean overworld(ServerPlayer p) { return p.level().dimension() == Level.OVERWORLD; }
}
