package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Entry;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Physiques;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * 2.4.54 The way into a sect, in the world (rules in {@link Entry}): the measuring at a liaison hut, a shuttered village's
 * watcher, a sect office's recruiter or the capital's envoys; the free carriage to a sect's testing ground; the examiner's
 * route by the reading; and the menial work of a poor reading, done in the sect's outer court.
 */
public final class EntryFlow {
	private EntryFlow() {}

	static final String P = Lang.NS + "entry.";

	/** The words for what the reading found: the root and the body. */
	static String found(Cultivator c) {
		Physiques.Phys ph = Physiques.get(c.phys);
		String body = ph == null ? "an ordinary body" : c.physDormant ? "a body still asleep, its nature hidden" : "a " + ph.name() + " (" + ph.rarity().label + ")";
		return Data.rootGrade(c.root.size()) + " of " + Rules.rootText(c) + ", and " + body;
	}

	/**
	 * Offer the measuring (if the root is not yet known) and say what the reading means for this sect. how: "stone" (a
	 * measuring stone), "bowl" (a bowl of water) or "hand" (the reader's own hand on your wrist).
	 */
	static void offerMeasure(SectLife.Talk t, Cultivator c, Data.Sect S, String how) {
		if (Entry.unread(c)) {
			t.opt(Lang.dk(P + "measure.opt", "Be measured"), Lang.dk(P + "measure.tip", "Learn your spirit root and your body. They were fixed at your birth."), true, q -> measure(q, S, how));
		} else if (S != null && c.entry == Entry.READ && c.sect == null) {
			t.say(Lang.dk(P + "read.again", "\"Your reading, for %s: %s.\"", S.name(), Entry.GRADES[Entry.reading(c, S)]));
		}
	}

	/** Read the root and body, and tell the player what the reading means for this sect. */
	static void measure(ServerPlayer p, Data.Sect S, String how) {
		Cultivator c = ServerLogic.get(p);
		boolean first = Entry.measure(c);
		String lead = switch (how) {
			case "bowl" -> Lang.dk(P + "bowl", "The watcher sets a bowl of water before you and has you breathe on it. The water stirs, and settles into a pattern.");
			case "hand" -> Lang.dk(P + "hand", "The reader lays two fingers on your wrist and sends a thread of qi through your meridians.");
			default -> Lang.dk(P + "stone", "You lay your palm on the measuring stone. It warms, and light runs through it.");
		};
		ServerLevel lv = p.level();
		lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.4, 0.6, 0.4, 0.02);
		String what = Lang.dk(P + "found", "A %s.", found(c));
		if (S != null) {
			int g = Entry.reading(c, S);
			SectLife.note(p, Lang.plain(Lang.dk(P + "title", "The reading")), Lang.plain(lead), Lang.plain(what), Lang.plain(Lang.dk(P + "grade." + Entry.GRADES[g],
				switch (g) {
					case Entry.POOR -> "For %s the reading is poor. They will set you menial work first, and then their assessment.";
					case Entry.FAIR -> "For %s the reading is fair. Their assessment is open to you.";
					case Entry.GOOD -> "For %s the reading is good. Their assessment is open to you.";
					default -> "For %s the reading is exceptional. They would take you as an inner disciple, under an elder, with no assessment.";
				}, S.name())));
		} else SectLife.note(p, Lang.plain(Lang.dk(P + "title", "The reading")), Lang.plain(lead), Lang.plain(what));
		if (first) ServerLogic.celebrate(p, Lang.plain(Lang.dk(P + "measured", "Measured")), Data.rootGrade(c.root.size()));
	}

	/** The free carriage to a sect's testing ground, for one not yet in a sect who has been measured. */
	static void offerCarriage(SectLife.Talk t, ServerPlayer p, Cultivator c, Data.Sect S) {
		if (S == null || c.sect != null || Entry.unread(c) || S.hidden()) return;
		WorldData.Site home = Sites.homeOf(SectLife.data(p), S.id());
		if (home == null) return;
		t.opt(Lang.dk(P + "carriage.opt", "Take the sect's carriage to its testing ground"), Lang.dk(P + "carriage.tip", "Free: %s pays for those it may take. It sets you down at its gate.", S.name()), true, q -> {
			String why = Travel.held(q, ServerLogic.get(q));
			if (why != null) { ServerLogic.say(q, why); return; }
			int[] at = Travel.gate(home);
			q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
			if (Travel.go(q, at[0], at[1], at[2])) {
				Cultivator cc = ServerLogic.get(q);
				if (!cc.known.contains(S.id())) cc.known.add(S.id());
				ServerLogic.say(q, Lang.dk(P + "carriage.done", "The carriage sets you down at the gate of %s. The examiner waits by the proving ring.", S.name()));
			}
		});
	}

	/** The sect whose office a town's recruiter keeps: the office zone the recruiter stands in. */
	static Data.Sect officeOf(WorldData.Site s, Roster.Member m) {
		if (!m.hasPost) return null;
		WorldData.Zone z = s.zoneAt(m.px, m.py, m.pz);
		if (z == null || !z.name.startsWith("office_")) return null;
		return Data.sect(z.name.substring("office_".length()));
	}

	/** A town sect office's recruiter: measuring, and the carriage to the sect. */
	static void recruiter(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		Data.Sect S = officeOf(s, m);
		if (S == null) { t.say(Lang.dk(P + "recruiter.none", "\"The office is shut today.\"")); return; }
		boolean own = S.id().equals(c.sect);
		t.say(own ? Lang.dk(P + "recruiter.own", "\"One of ours. The office's ledger is open to you.\"")
			: Lang.dk(P + "recruiter.hello", "\"%s takes disciples from every town. Let me measure you, and the sect's carriage will take you to its gate.\"", S.name()));
		if (own) return;
		offerMeasure(t, c, S, "hand");
		offerCarriage(t, p, c, S);
	}

	/**
	 * The examiner's route by the reading (2.4.54). Returns true if it has taken over the talk (the old way in is then
	 * not offered): an unread root is measured first; a poor reading sets menial work; an exceptional one joins at once.
	 */
	static boolean examiner(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Data.Sect S, SectLife.Talk t) {
		if (c.entry == Entry.OLD) return false;
		if (Entry.unread(c)) {
			t.say(Lang.dk(P + "examiner.unread", "\"Before anything, let me see what heaven gave you.\""));
			t.opt(Lang.dk(P + "measure.opt", "Be measured"), null, true, q -> measure(q, S, "hand"));
			return true;
		}
		long now = p.level().getGameTime();
		if (!Entry.mayRetake(c, now)) {
			t.say(Lang.dk(P + "examiner.wait", "\"Not yet. Train a while, and come back in %s minutes.\"", Math.max(1, (c.retakeAt - now + 1199) / 1200)));
			return true;
		}
		int g = Entry.reading(c, S);
		if (g == Entry.EXCEPTIONAL) {
			t.say(Lang.dk(P + "examiner.exceptional", "\"A reading like yours comes once in a generation. No assessment: the sect takes you as an inner disciple, and an elder will take you as their own.\""));
			t.opt(Lang.dk(P + "examiner.exceptional.opt", "Join as an inner disciple, under an elder"), null, true, q -> exceptional(q, s, S));
			return true;
		}
		if (g == Entry.POOR && !Entry.choresDone(c, S.id())) {
			if (S.id().equals(c.chores)) {
				t.say(Lang.dk(P + "examiner.working", "\"The work first. You are on %s; %s of three tasks done.\"", Entry.chore(c), c.choreSecs / Entry.CHORE_SECONDS));
			} else {
				t.say(Lang.dk(P + "examiner.poor", "\"A poor reading. The sect does not turn the poor away, but they earn their test. Three tasks in the outer court, each about three minutes: carry water, sweep, sort herbs. Then come back to me.\""));
				t.opt(Lang.dk(P + "examiner.poor.opt", "Begin the menial work"), null, true, q -> {
					Entry.startChores(ServerLogic.get(q), S.id());
					ServerLogic.say(q, Lang.dk(P + "chores.begun", "Stay in the outer court and work. The tasks are counted while you are there."));
				});
			}
			return true;
		}
		return false;
	}

	/** An exceptional reading: joined as an inner disciple, and taken by the elder of your path with the fewest disciples. */
	static void exceptional(ServerPlayer p, WorldData.Site s, Data.Sect S) {
		Cultivator c = ServerLogic.get(p);
		SectLife.join(p, S);
		if (!S.id().equals(c.sect)) return;
		if (c.rank < Data.RANK_INNER) { Rules.setRank(c, Data.RANK_INNER, ServerLogic.env(p)); if (c.tokens < 1) c.tokens = 1; }
		Rules.D d = Rules.derive(c);
		boolean martial = c.path() == Data.Path.MARTIAL;
		Roster.Member best = null;
		int fewest = Integer.MAX_VALUE;
		for (Roster.Member m : s.roster) {
			if (m.dead || m.rank < Data.RANK_ELDER || m.rank >= Data.RANK_LEADER) continue;
			Halls.Kind k = Halls.kindOf(S.id(), m.id);
			if (martial != (k == Halls.Kind.BODY)) continue;
			String mid = Halls.masterId(S.id(), m.id);
			int n = SectMasters.count(p.level().getServer(), mid);
			if (n >= Halls.MAX_DISCIPLES || Halls.whyNotAccept(c, S.id(), m.rank, m.tau(), d.tau) != null) continue;
			if (n < fewest) { fewest = n; best = m; }
		}
		// never a dead end (2.4.55 audit): with no elder free, the rank stands and a master is asked for later
		if (best == null || Halls.accept(c, S.id(), best.id, best.name, best.rank, best.tau(), d.tau) != null) {
			ServerLogic.celebrate(p, Lang.plain(Lang.dk(P + "inner", "An inner disciple")), S.name());
			ServerLogic.say(p, Lang.dk(P + "nomaster", "You are an inner disciple. No elder of your path has room for another disciple just now: ask one again when a place opens."));
			return;
		}
		c.stipendDay = Schedule.day(p.level().getServer().overworld().getOverworldClockTime()) + Halls.STIPEND_EVERY;
		SectMasters.bind(p, Halls.masterId(S.id(), best.id));
		ServerLogic.celebrate(p, Lang.plain(Lang.dk(P + "inner", "An inner disciple")), Lang.plain(Lang.dk(P + "master", "Under %s", People.title(s, best))));
	}

	/** In a sect's grounds, every half second: the menial work counts a second at a time in the outer court. */
	static void watch(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone zn, boolean member) {
		if (member || c.chores == null || !c.chores.equals(s.sect) || p.level().getGameTime() % 20 >= 10) return;
		if (zn != null && zn.minRank >= 0) return;   // the outer court only
		int done = Entry.work(c, s.sect);
		if (done > 0) {
			p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 6, 0.4, 0.4, 0.4, 0);
			ServerLogic.say(p, done >= Entry.CHORES ? Lang.dk(P + "chores.done", "The menial work is done. Go back to the examiner for the assessment.")
				: Lang.dk(P + "chores.one", "Task %s of 3 done. Next: %s.", done, Entry.chore(c)));
		} else if (c.choreSecs < Entry.CHORES * Entry.CHORE_SECONDS && c.choreSecs % 10 == 0) {
			SectLife.bar(p, Lang.plain(Lang.dk(P + "chores.bar", "Menial work: %s (%s s left of this task)", Entry.chore(c), Entry.CHORE_SECONDS - c.choreSecs % Entry.CHORE_SECONDS)), ChatFormatting.GRAY);
		}
	}
}
