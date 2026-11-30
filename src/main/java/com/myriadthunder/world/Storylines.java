package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Stories;
import com.myriadthunder.core.Stories.Story;
import com.myriadthunder.core.Stories.Where;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * 2.4.37: the hidden storylines in play (the stories and their clues are in core/Stories). Hints slip out in talk,
 * clues are told by the right person or found in the right place, and the Wanderer's Journal keeps a page for each.
 */
public final class Storylines {
	private Storylines() {}

	static final String P = Lang.NS + "story.";

	static boolean night(ServerPlayer p) { return p.level().getServer().overworld().getOverworldClockTime() % 24000L >= 13000; }

	/** Talking with a member of a sect: now and then a hint; the right person tells a clue. */
	static void talk(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		Story st = Stories.of(s.sect);
		if (st == null) return;
		int bits = c.stories.getOrDefault(st.id(), 0);
		if (!Stories.heard(bits)) {
			if (m.rank >= Data.RANK_LEADER || p.getRandom().nextInt(Stories.HINT_ODDS) != 0) return;
			t.say(Lang.k(Stories.key(st, "hint." + (1 + p.getRandom().nextInt(3)))));
			t.say(Lang.k(P + "noted"));
			c.stories.put(st.id(), bits | Stories.HEARD);
			return;
		}
		int i = Stories.clueAt(st, bits, Where.TALK, m.role, night(p), cl -> where(s, cl));
		if (i >= 0) t.say(found(p, c, st, i));
	}

	/** Every half second in a sect: standing in the right place finds a clue. */
	static void place(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone zn) {
		if (zn == null) return;
		// a hatch left open (the server stopped with it open): shut, unless someone who knows the way is here to keep it
		if (zn.name.equals("hall") && !OPEN_HATCHES.containsKey(s.id) && s.zone("hatch") != null) {
			net.minecraft.server.level.ServerLevel lv = (net.minecraft.server.level.ServerLevel) p.level();
			if (knowerNear(lv, s)) OPEN_HATCHES.put(s.id, s); else shut(lv, s);
		}
		Story st = Stories.of(s.sect);
		if (st == null) return;
		int bits = c.stories.getOrDefault(st.id(), 0);
		int i = Stories.clueAt(st, bits, Where.PLACE, zn.name, night(p), cl -> where(s, cl));
		if (i < 0) { ending(p, c, s, st, zn, bits); return; }
		String line = found(p, c, st, i);
		p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(Stories.key(st, "title")))).withStyle(ChatFormatting.LIGHT_PURPLE));
		ServerLogic.say(p, line);
	}

	/** Where this sect gives the clue: its own person or place, or, in a sect without one (an older plan), the library keeper or the main hall. */
	static String where(WorldData.Site s, Stories.Clue cl) {
		if (cl.kind() == Where.PLACE) {
			if (s.zone(cl.where()) != null) return cl.where();
			return s.zone("hall") != null ? "hall" : "field";
		}
		for (Roster.Member m : s.roster) if (!m.dead && cl.where().equals(m.role)) return cl.where();
		for (Roster.Member m : s.roster) if (!m.dead && "library".equals(m.role)) return "library";
		return "examiner";
	}

	/** Record clue i and say it; with the last clue, the way in is known. */
	static String found(ServerPlayer p, Cultivator c, Story st, int i) {
		int bits = Stories.find(c.stories.getOrDefault(st.id(), 0), i);
		String line = Lang.k(P + "clue", Lang.plain(Lang.k(Stories.key(st, "clue." + (i + 1)))), Stories.count(st, bits), st.clues().length);
		if (Stories.all(st, bits) && (bits & Stories.WAY) == 0) {
			bits |= Stories.WAY;
			ServerLogic.say(p, Lang.k(P + "way", Lang.plain(Lang.k(Stories.key(st, "way")))));
		}
		c.stories.put(st.id(), bits);
		return line;
	}

	/* ------------------------------------------------------------------ the ending (2.4.38) */

	/** Where this sect's story ends, or null when it cannot end here (a dungeon story in a sect drawn before dungeons). */
	static String endsAt(WorldData.Site s, Story st) {
		Stories.Clue cl = Stories.climax(st);
		if (Stories.dungeon(st)) return s.zone(cl.where()) != null ? cl.where() : null;
		return where(s, cl);
	}

	/** In the place the story ends, with the way known: a dungeon's guard first, then the confrontation. */
	static void ending(ServerPlayer p, Cultivator c, WorldData.Site s, Story st, WorldData.Zone zn, int bits) {
		if ((bits & Stories.WAY) == 0 || (bits & Stories.DONE) != 0 || com.myriadthunder.Gates.busy(p)) return;
		// 2.4.44: the way is opened at its place (the hall over a dungeon, or where the story ends) by its deed or riddle
		if ((bits & Stories.SOLVED) == 0) {
			if (!zn.name.equals(StoryPuzzles.at(s, st)) || !StoryPuzzles.open(p, c, s, st)) return;
			bits = c.stories.getOrDefault(st.id(), 0);
		}
		ServerLogic.Live L = ServerLogic.live(p);
		long now = p.level().getGameTime();
		if (now - L.climaxAt < Stories.RETRY) return;
		Stories.Clue cl = Stories.climax(st);
		if (Stories.dungeon(st) && zn.name.equals("hall") && open(p, s)) { ServerLogic.say(p, Lang.k(P + "hatch")); return; }
		if (Stories.dungeon(st) && zn.name.equals("guards") && (bits & Stories.GUARDS) == 0) {
			L.climaxAt = now;
			ServerLogic.say(p, Lang.k(P + "guard.intro"));
			String w = com.myriadthunder.Gates.spar(p, SectLife.BODY, "phantom", Lang.plain(Lang.k(P + "guard")), Stories.GUARD_GAP, Stories.GUARD_SECONDS, null, () -> {
				Cultivator cc = ServerLogic.get(p);
				cc.stories.put(st.id(), cc.stories.getOrDefault(st.id(), 0) | Stories.GUARDS);
				ServerLogic.live(p).climaxAt = -10000;   // the sanctum need not wait the retry
				ServerLogic.say(p, Lang.k(P + "guard.won"));
			}, () -> ServerLogic.say(p, Lang.k(P + "lost")));
			if (w != null) SectLife.note(p, Lang.plain(Lang.k(Stories.key(st, "title"))), w);
			return;
		}
		String at = endsAt(s, st);
		if (at == null || !zn.name.equals(at) || (cl.night() && !night(p))) return;
		if (Stories.dungeon(st) && (bits & Stories.GUARDS) == 0) { L.climaxAt = now; p.sendOverlayMessage(Component.literal(Lang.plain(Lang.k(P + "guard.first"))).withStyle(ChatFormatting.RED)); return; }
		L.climaxAt = now;
		String foe = Lang.has(Stories.key(st, "foe")) ? Lang.plain(Lang.k(Stories.key(st, "foe"))) : Lang.plain(Lang.k(P + "foe"));
		ServerLogic.say(p, Lang.k(P + "climax", foe));
		String w = com.myriadthunder.Gates.spar(p, SectLife.BODY, "phantom", foe, Stories.FOE_GAP, Stories.FOE_SECONDS, null, () -> choice(p, s, st), () -> ServerLogic.say(p, Lang.k(P + "lost")));
		if (w != null) SectLife.note(p, Lang.plain(Lang.k(Stories.key(st, "title"))), w);
	}

	/** Open the hatch in the hall's floor (a sect drawn with a dungeon), once: true if it was shut. */

	static boolean open(ServerPlayer p, WorldData.Site s) {
		WorldData.Zone h = s.zone("hatch");
		if (h != null) OPEN_HATCHES.put(s.id, s);
		if (h == null) return false;
		net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(h.x0, h.y0, h.z0);
		net.minecraft.server.level.ServerLevel lv = (net.minecraft.server.level.ServerLevel) p.level();
		if (!lv.isLoaded(at)) return false;
		net.minecraft.world.level.block.state.BlockState b = lv.getBlockState(at);
		if (!(b.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) || b.getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN)) return false;
		lv.setBlock(at, b.setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true), 3);
		lv.playSound(null, at, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.7f);
		return true;
	}

	/*
	 * The hatch stays open only while someone who knows the way is in the hall or below it: the pathfinder takes every
	 * trapdoor, open or shut, for floor, so an open hatch would drop the sect's own people down the shaft (Fable 72, H2).
	 */
	static final java.util.Map<String, WorldData.Site> OPEN_HATCHES = new java.util.HashMap<>();
	static final int HATCH_REACH = 70;

	/** Is someone who knows this sect's way in the hall or below it? */
	static boolean knowerNear(net.minecraft.server.level.ServerLevel lv, WorldData.Site s) {
		Story st = Stories.of(s.sect);
		WorldData.Zone h = s.zone("hatch"), g = s.zone("guards"), hall = s.zone("hall");
		if (st == null || h == null || g == null || hall == null) return false;
		for (ServerPlayer q : lv.players()) {
			if ((ServerLogic.get(q).stories.getOrDefault(st.id(), 0) & Stories.WAY) == 0) continue;
			double dx = q.getX() - h.x0, dz = q.getZ() - h.z0;
			if (dx * dx + dz * dz <= HATCH_REACH * HATCH_REACH && q.getY() >= g.y0 - 3 && q.getY() <= hall.y1) return true;
		}
		return false;
	}

	/** Shut a hatch (if it is open). False while its chunk is not loaded (it is tried again). */
	static boolean shut(net.minecraft.server.level.ServerLevel lv, WorldData.Site s) {
		WorldData.Zone h = s.zone("hatch");
		if (h == null) return true;
		net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(h.x0, h.y0, h.z0);
		if (!lv.isLoaded(at)) return false;
		net.minecraft.world.level.block.state.BlockState b = lv.getBlockState(at);
		if (!(b.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock) || !b.getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN)) return true;
		lv.setBlock(at, b.setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, false), 3);
		lv.playSound(null, at, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.7f);
		return true;
	}

	/** Every second: shut the hatches nobody who knows the way is near. */
	public static void tick(net.minecraft.server.MinecraftServer server) {
		if (OPEN_HATCHES.isEmpty() || server.getTickCount() % 20 != 0) return;
		net.minecraft.server.level.ServerLevel lv = server.overworld();
		for (java.util.Iterator<WorldData.Site> it = OPEN_HATCHES.values().iterator(); it.hasNext();) {
			WorldData.Site s = it.next();
			if (knowerNear(lv, s)) continue;
			if (shut(lv, s)) it.remove();
		}
	}

	/** The confrontation won: the choice. */
	static void choice(ServerPlayer p, WorldData.Site s, Story st) {
		SectLife.Talk t = new SectLife.Talk(Lang.plain(Lang.k(Stories.key(st, "title"))), Lang.plain(Lang.k(P + "choice.title")));
		t.say(Lang.k(Lang.has(Stories.key(st, "choice.say")) ? Stories.key(st, "choice.say") : P + "choice.say"));
		t.opt(Lang.k(Lang.has(Stories.key(st, "choice.light")) ? Stories.key(st, "choice.light") : P + "choice.light"), null, true, q -> resolve(q, s, st, false));
		t.opt(Lang.k(Lang.has(Stories.key(st, "choice.dark")) ? Stories.key(st, "choice.dark") : P + "choice.dark"), null, true, q -> resolve(q, s, st, true));
		ServerLogic.live(p).talk = null;
		SectLife.show(p, t);
	}

	/** The story ended, the light way or the dark: the reward, the standing, and the world's memory of the first ending. */
	public static void resolve(ServerPlayer p, WorldData.Site s, Story st, boolean dark) {
		Cultivator c = ServerLogic.get(p);
		int bits = c.stories.getOrDefault(st.id(), 0);
		if ((bits & Stories.DONE) != 0) return;
		c.stories.put(st.id(), bits | Stories.DONE | (dark ? Stories.DARK : 0));
		if (s.story == 0) { s.story = dark ? 2 : 1; SectLife.data(p).touch(); }
		else ServerLogic.say(p, Lang.k(P + "end.other"));
		String own = Stories.key(st, dark ? "end.dark" : "end.light");
		if (Lang.has(own)) ServerLogic.say(p, Lang.k(own));
		if (dark) { if (!Lang.has(own)) ServerLogic.say(p, Lang.k(P + "end.dark")); }
		else {
			c.rep.merge(st.sect(), Stories.LIGHT_REP, Double::sum);
			ServerLogic.say(p, Lang.has(own) ? Lang.k(P + "end.standing", Data.sect(st.sect()).name(), Math.round(Stories.LIGHT_REP)) : Lang.k(P + "end.light", Math.round(Stories.LIGHT_REP)));
		}
		if (dark) c.rep.merge(st.sect(), Stories.DARK_REP, Double::sum);
		com.myriadthunder.core.Rules.D d = com.myriadthunder.core.Rules.derive(c);
		int g = Math.max(0, Math.min(4, (int) Math.floor(d.tau) - 1));
		ServerLogic.give(p, new net.minecraft.world.item.ItemStack(com.myriadthunder.Wares.CRYSTAL_ITEM[g], Stories.CACHE_CRYSTALS));
		c.insight += com.myriadthunder.core.Data.insightBase(d.tau) * Stories.ENDING_INSIGHT_S;
		ServerLogic.say(p, Lang.k(P + "end.cache", Stories.CACHE_CRYSTALS));
		if (!StoryArts.teach(p, c, st, dark)) ServerLogic.say(p, Lang.k(P + "end.art"));
		c.chronicle.add("Life " + c.lives + ": ended " + Lang.plain(Lang.k(Stories.key(st, "title"))) + (dark ? ", and kept the secret." : ", and brought it into the light."));
		ServerLogic.celebrate(p, Lang.plain(Lang.k(Stories.key(st, "title"))), Lang.plain(Lang.k(P + (dark ? "page.done.dark" : "page.done.light"))));
	}

	/* ------------------------------------------------------------------ the journal's pages */

	/** The journal's option for the stories begun, if any. */
	static void journal(ServerPlayer p, Cultivator c, SectLife.Talk t) {
		int n = 0;
		for (Story st : Stories.BY_SECT.values()) if (Stories.of(st.sect()) != null && Stories.heard(c.stories.getOrDefault(st.id(), 0))) n++;
		if (n > 0) t.opt(Lang.k(P + "journal", n), null, true, Storylines::pages);
	}

	static void pages(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		SectLife.Talk t = new SectLife.Talk(Lang.plain(Lang.k(P + "journal.title")), null);
		for (Story st : Stories.BY_SECT.values()) {
			int bits = c.stories.getOrDefault(st.id(), 0);
			if (Stories.of(st.sect()) == null || !Stories.heard(bits)) continue;
			t.opt(Lang.k(P + "page.sub", Lang.plain(Lang.k(Stories.key(st, "title"))), Stories.count(st, bits), st.clues().length), null, true, q -> page(q, st));
		}
		SectLife.show(p, t);
	}

	static void page(ServerPlayer p, Story st) {
		Cultivator c = ServerLogic.get(p);
		int bits = c.stories.getOrDefault(st.id(), 0);
		SectLife.Talk t = new SectLife.Talk(Lang.plain(Lang.k(Stories.key(st, "title"))), Lang.plain(Lang.k(Lang.NS + "sect." + st.sect())));
		for (int i = 0; i < st.clues().length; i++) if (Stories.found(bits, i)) t.say(Lang.k(Stories.key(st, "clue." + (i + 1))));
		if (Stories.count(st, bits) == 0) t.say(Lang.k(P + "page.none"));
		if ((bits & Stories.DONE) != 0) t.say(Lang.k(P + ((bits & Stories.DARK) != 0 ? "page.done.dark" : "page.done.light")));
		else if ((bits & Stories.WAY) != 0) {
			t.say(Lang.k(Stories.key(st, "way")));
			if ((bits & Stories.SOLVED) == 0) StoryPuzzles.journal(t, p, st);   // 2.4.44
			WorldData.Site home = Sites.homeOf(SectLife.data(p), st.sect());
			String at = home == null ? null : endsAt(home, st);
			if (at == null) t.say(Lang.k(P + "page.deep"));
			else { WorldData.Zone z = home.zone(at); t.say(Lang.k(P + "page.where", z == null ? at : z.label, Stories.climax(st).night() ? Lang.plain(Lang.k(P + "page.night")) : "")); }
		}
		t.opt(Lang.k(P + "back"), null, true, Storylines::pages);
		SectLife.show(p, t);
	}
}
