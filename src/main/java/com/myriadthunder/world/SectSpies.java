package com.myriadthunder.world;

import com.myriadthunder.Gates;
import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Npc;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Spies (2.4.14): an enemy's spy may pass for one of your sect's own disciples for a day, and a disciple may be sent
 * into an enemy sect in its robe. War missions are given at the same board. A spy is only a mark on a roster member
 * (WorldData.spies), so nothing new walks the world: questioning the right disciple unmasks them.
 */
public final class SectSpies {
	private SectSpies() {}

	static final String P = Lang.NS;

	/** Proposals (†): the chance each day of a spy in a sect that has a rival or an enemy; caught near an elder, about once in 40 s. */
	public static final double SPY_CHANCE = 0.35, CAUGHT_PER_SEC = 1 / 40.0;
	/** A spy unmasked pays this many bouts' worth of contribution (†). */
	public static final double UNMASK_BOUTS = 3;

	static String sect(String id) { return Lang.k(P + "sect." + id); }

	/** The sect a sect most watches: its war's enemy, else the worst of its rivals and enemies, or null. */
	public static String opponent(WorldData d, String sect) {
		String f = SectRelations.foe(sect);
		if (f != null) return f;
		String worst = null;
		double low = Relations.RIVAL;
		for (String o : SectRelations.sects(d)) {
			if (o.equals(sect)) continue;
			double v = Relations.get(d.relations, sect, o);
			if (v <= low) { low = v; worst = o; }
		}
		return worst;
	}

	/* ------------------------------------------------------------------ missions */

	/** War and spy missions on the board, while there is an enemy to fight or watch. */
	public static void offer(ServerPlayer p, Cultivator c, Rules.D d, SectLife.Talk t) {
		WorldData wd = WorldData.peek();
		if (wd == null || c.sect == null || c.mission != null) return;
		String foe = SectRelations.foe(c.sect), opp = opponent(wd, c.sect);
		if (foe != null) {
			Data.MissionKind k = Data.WAR_MISSION;
			t.opt(Lang.dk(P + "rel.mission.war", "Fight in the war against the %s (+%s)", sect(foe), Math.round(Rules.missionReward(d, k))),
				Lang.dk(P + "rel.mission.war.tip", "Defeat %s of their raiders. They come for the sect's camps.", k.need()), true, q -> take(q, k, foe));
		}
		if (opp != null) {
			Data.MissionKind k = Data.SPY_MISSION;
			t.opt(Lang.dk(P + "rel.mission.spy", "Spy on the %s (+%s)", sect(opp), Math.round(Rules.missionReward(d, k))),
				Lang.dk(P + "rel.mission.spy.tip", "Take their robe, walk into their sect, reach the ground floor of their library, and come back. Keep away from their elders: they see through robes."), true, q -> take(q, k, opp));
		}
	}

	static void take(ServerPlayer q, Data.MissionKind k, String target) {
		Cultivator c = ServerLogic.get(q);
		String why = Rules.takeMission(c, k.id());
		if (why != null) { ServerLogic.say(q, why); return; }
		c.mission.target = target;
		if (k == Data.SPY_MISSION) {
			ServerLogic.give(q, ModContent.disguise(target, 0));
			ServerLogic.say(q, Lang.dk(P + "rel.spy.robe", "The steward hands you a robe of the %s. Wear it, and their outer court will take you for one of their own.", sect(target)));
		}
		SectLife.missions(q);
	}

	/** A raider has fallen to this player: a war mission against its sect counts it. */
	public static void felled(Cultivator c, String raiders) {
		if (c.mission != null && "war".equals(c.mission.kind) && raiders != null && raiders.equals(c.mission.target)) Rules.missionProgress(c, "war", 1);
	}

	/* ------------------------------------------------------------------ the disguise */

	/** The sect whose robe the player wears as a disguise, or null. */
	public static String disguised(ServerPlayer p) { return ModContent.disguiseOf(p.getItemBySlot(EquipmentSlot.CHEST)); }

	/**
	 * In another sect's grounds in its robe (SectLife.watch, every half second): its outer court lets the player by; on
	 * a spy mission the library's ground floor is the goal; near an elder the disguise may fail. Returns true when the
	 * disguise holds here (the caller then treats the player as one of the sect's outer disciples).
	 */
	public static boolean watch(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone zn) {
		String as = disguised(p);
		if (as == null || !as.equals(s.sect)) return false;
		if (c.mission != null && "spy".equals(c.mission.kind) && s.sect.equals(c.mission.target) && c.mission.have < c.mission.need && zn != null && zn.name.equals("library0")) {
			Rules.missionProgress(c, "spy", 1);
			ServerLogic.say(p, Lang.dk(P + "rel.spy.done", "You learn the shelves of the %s's library by heart. Now get home and report.", sect(s.sect)));
		}
		// 2.5.1.8 (review M8): once a second on the same clock as the outer gate (tick count % 10 == 4); the game clock drifted from it
		if (p.level().getServer().getTickCount() % 20 == 4 && elderNear(p, s) && p.getRandom().nextDouble() < CAUGHT_PER_SEC) { caught(p, c, s); return false; }
		return true;
	}

	static boolean elderNear(ServerPlayer p, WorldData.Site s) {
		for (Npc n : p.level().getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(8))) {
			if (!s.id.equals(n.site)) continue;
			for (Roster.Member m : s.roster) if (m.id == n.member) { if (m.rank >= Data.RANK_ELDER) return true; break; }
		}
		return false;
	}

	/** Seen through: the robe is torn off, a fine, the standing falls, and the sect turns on the player. */
	static void caught(ServerPlayer p, Cultivator c, WorldData.Site s) {
		p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
		double fine = Math.min(c.merit, Math.round(Halls.meritScale(Rules.derive(c).tau) * UNMASK_BOUTS));
		c.merit -= fine;
		if (c.mission != null && "spy".equals(c.mission.kind)) c.mission = null;
		SectRelations.move(c.sect, s.sect, Relations.SPY);
		ServerLogic.say(p, Lang.dk(P + "rel.spy.caught", "An elder of the %s sees through the robe! It is torn from you, your sect is fined %s contribution, and the two sects think the worse of each other.", sect(s.sect), Math.round(fine)));
		p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "rel.spy.seen"))).withStyle(ChatFormatting.RED));
		s.anger = Math.max(s.anger, 1);
	}

	/* ------------------------------------------------------------------ spies in your own sect */

	/** A new day: in each sect that has someone to fear, now and then one disciple of the outer or inner court is a spy. */
	static void daily(WorldData d, long day) {
		if (d.spies == null) d.spies = new java.util.HashMap<>();
		d.spies.clear();
		for (WorldData.Site s : d.sites) {
			if (!s.kind.equals("sect") || s.sect == null || s.parent != null) continue;
			String opp = opponent(d, s.sect);
			Random r = new Random(s.seed * 131 + day * 0x9E3779B97F4A7C15L);
			if (opp == null || r.nextDouble() >= SPY_CHANCE) continue;
			List<Roster.Member> l = new ArrayList<>();
			for (Roster.Member m : s.roster) if (!m.dead && m.rank <= Data.RANK_INNER && m.role.isEmpty()) l.add(m);
			if (l.isEmpty()) continue;
			Roster.Member m = l.get(r.nextInt(l.size()));
			d.spies.put(s.id, opp + "#" + m.id);
		}
	}

	/** The spy in a site today: {sect, member id}, or null. */
	static String[] spyIn(WorldData d, WorldData.Site s) {
		String v = d == null || d.spies == null ? null : d.spies.get(s.id);
		return v == null ? null : v.split("#");
	}

	/** The word in the sect, once a day for each member nearby: there is a spy among the outer or inner disciples. */
	static String rumour(WorldData d, WorldData.Site s) {
		String[] sp = spyIn(d, s);
		if (sp == null) return null;
		Roster.Member m = member(s, Integer.parseInt(sp[1]));
		return m == null ? null : Lang.dk(P + "rel.spy.rumour", "Word in the sect: someone in our robes has been asking too many questions. The %s keep looking over their shoulders.", Lang.k(P + "pavilion.rank." + m.rank));
	}

	static Roster.Member member(WorldData.Site s, int id) { for (Roster.Member m : s.roster) if (m.id == id) return m; return null; }

	/** Talking to one of your own sect's outer or inner disciples on a day there is a spy: ask them who they are. */
	public static void question(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		WorldData d = WorldData.peek();
		String[] sp = spyIn(d, s);
		if (sp == null || m.rank > Data.RANK_INNER || !m.role.isEmpty() || !s.sect.equals(c.sect)) return;
		boolean spy = Integer.parseInt(sp[1]) == m.id;
		String from = sp[0];
		t.opt(Lang.dk(P + "rel.spy.ask", "Question them"), Lang.dk(P + "rel.spy.ask.tip", "There is a spy in the sect. Ask who taught them, and watch their eyes."), true, q -> {
			if (!spy) { ServerLogic.say(q, Lang.dk(P + "rel.spy.clean", "They answer at once, with names and dates. Whoever the spy is, it is not them.")); return; }
			ServerLogic.say(q, Lang.dk(P + "rel.spy.unmasked", "They hesitate a moment too long, then draw. A spy of the %s!", sect(from)));
			if (d.spies != null) d.spies.remove(s.id);
			String why = Gates.spar(q, SectLife.BODY, People.skin(s, m), Lang.plain(Lang.k(P + "rel.spy.name", Lang.k(P + "sect." + from))), m.tau() - Rules.derive(ServerLogic.get(q)).tau + 0.3, 120, null, () -> {
				Cultivator cc = ServerLogic.get(q);
				double v = Math.round(Halls.meritScale(Rules.derive(cc).tau) * UNMASK_BOUTS);
				Rules.addMerit(cc, v);
				SectRelations.move(s.sect, from, Relations.SPY);
				ServerLogic.say(q, Lang.dk(P + "rel.spy.won", "The spy is taken. The sect pays %s contribution, and has harsh words for the %s.", Math.round(v), sect(from)));
			}, () -> ServerLogic.say(q, Lang.dk(P + "rel.spy.fled", "The spy breaks away and is over the wall before anyone can stop them.")));
			if (why != null) ServerLogic.say(q, why);
		});
	}
}
