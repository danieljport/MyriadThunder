package com.myriadthunder.world;

import com.google.gson.Gson;
import com.myriadthunder.Gates;
import com.myriadthunder.ModContent;
import com.myriadthunder.Net;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.WeaponItem;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Halls;
import com.myriadthunder.core.FamilyText;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Sects;
import com.myriadthunder.core.TraitText;
import com.myriadthunder.core.TitleText;
import com.myriadthunder.Traits;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.View;
import com.myriadthunder.creature.Npc;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Life among the sects, families and towns: what people say when spoken to, how a sect is joined and climbed,
 * its missions, library, vault, shrine, trial pagoda and array, and how a place answers a trespasser.
 */
public final class SectLife {
	private SectLife() {}

	static final Gson GSON = new Gson();
	static final String BODY = "myriadthunder:cultivator";

	/** A conversation: what is said, and what can be answered. The answers run on the server. */
	public static final class Talk {
		public String title, sub;
		public String style;                                            // 2.4.17: "board"
		public java.util.Map<Integer, Integer> notes = new java.util.HashMap<>();   // 2.4.17: the answers pinned as notes, by their band
		public List<String> lines = new ArrayList<>();
		public List<Opt> opts = new ArrayList<>();
		public record Opt(String label, String tip, boolean active, Consumer<ServerPlayer> run) {}
		public Talk(String title, String sub) { this.title = title; this.sub = sub; }
		public Talk say(String s) { lines.add(s); return this; }
		public Talk opt(String label, String tip, boolean active, Consumer<ServerPlayer> run) { opts.add(new Opt(label, tip, active, run)); return this; }
	}

	public static void show(ServerPlayer p, Talk t) {
		t.opt("Farewell", null, true, q -> {});
		ServerLogic.live(p).talk = t;
		View.TalkV v = new View.TalkV();
		v.title = t.title; v.sub = t.sub; v.lines = t.lines; v.style = t.style;
		for (int i = 0; i < t.opts.size(); i++) { Talk.Opt o = t.opts.get(i); View.OptV ov = new View.OptV(); ov.label = o.label(); ov.tip = o.tip(); ov.active = o.active(); ov.note = t.notes.getOrDefault(i, -1); v.opts.add(ov); }
		ServerPlayNetworking.send(p, new Net.Talk(GSON.toJson(v)));
	}

	static void note(ServerPlayer p, String title, String... lines) {
		Talk t = new Talk(title, null);
		for (String s : lines) if (s != null) t.say(s);
		show(p, t);
	}

	public static void answer(ServerPlayer p, int idx) {
		ServerLogic.Live L = ServerLogic.live(p);
		Talk t = L.talk;
		if (t == null || idx < 0 || idx >= t.opts.size() || !t.opts.get(idx).active()) return;
		L.talk = null;
		t.opts.get(idx).run().accept(p);
		if (L.talk == null) ServerPlayNetworking.send(p, new Net.Talk(""));
		ServerLogic.sendView(p, true);
	}

	/* ------------------------------------------------------------------ small helpers */

	/** 2.4.11: who may build in a sect follows SectBuild (rank, own room or house, structure). */
	static final boolean SECT_BUILD = true;

	static WorldData data(ServerPlayer p) { return WorldData.get(p.level().getServer()); }

	static WorldData.Site root(WorldData d, WorldData.Site s) { return s == null || s.parent == null ? s : d.site(s.parent); }

	static int count(ServerPlayer p, Item it) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(it)) n += s.getCount(); }
		return n;
	}

	static boolean pay(ServerPlayer p, Item it, int n) {
		if (count(p, it) < n) return false;
		for (int i = 0; i < p.getInventory().getContainerSize() && n > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.is(it)) continue;
			int k = Math.min(n, s.getCount());
			s.shrink(k); n -= k;
		}
		return true;
	}

	/** Take up to max of an ingredient of any tier from the bag; returns how many were taken. */
	static int takeAny(ServerPlayer p, Data.Ingredient kind, int max) {
		int got = 0;
		for (int i = 0; i < p.getInventory().getContainerSize() && got < max; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (ModContent.ingredientOf(s) != kind) continue;
			int k = Math.min(max - got, s.getCount());
			s.shrink(k); got += k;
		}
		return got;
	}

	static boolean takePill(ServerPlayer p) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (ModContent.recipeOf(s) != null) { s.shrink(1); return true; }
		}
		return false;
	}

	static double strongest(WorldData.Site s) {
		Roster.Member m = Roster.strongest(s.roster);
		return m == null ? 0 : m.tau();
	}

	/**
	 * 2.5.1.7 (D-X3): the strongest living member who is not a tree person (pid == null), for the palace's trespass
	 * threshold, so the realm 7 Emperor of a generation 21 capital does not close the palace. In an old world no member
	 * has a pid, so this equals strongest(s).
	 */
	static double guardStrongest(WorldData.Site s) {
		Roster.Member best = null;
		for (Roster.Member m : s.roster) if (!m.dead && m.pid == null && (best == null || m.tau() > best.tau())) best = m;
		return best == null ? 0 : best.tau();
	}

	static Vec3 spot(WorldData.Site s, String zone, ServerPlayer p) {
		WorldData.Zone z = s.zone(zone);
		return z == null ? p.position() : new Vec3(z.cx() + 0.5, z.y0 + 1, z.cz() + 0.5);
	}

	static String plural(int rank) { return Data.RANKS[rank].name().toLowerCase() + "s"; }

	/* ------------------------------------------------------------------ speaking to someone */

	public static void talk(ServerPlayer p, Npc n) {
		WorldData.Site s = People.siteOf(n);
		Roster.Member m = People.memberOf(n);
		if (s == null || m == null) return;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ServerLogic.say(p, "Choose your path first (press K)."); return; }
		Rules.D d = Rules.derive(c);
		Data.Sect S = s.sect == null ? null : Data.sect(s.sect);
		Talk t = new Talk(People.title(s, m), m.realmText(S != null && S.body()));
		switch (s.kind) {
			case "sect" -> { doing = n.act; sectTalk(p, c, d, s, m, S, t); doing = null; FallenDisciples.talk(s, m, t); Storylines.talk(p, c, s, m, t); }   // 2.5.1.9: how the fallen fell   // 2.4.37: hints and clues
			case "camp" -> campTalk(p, c, d, s, m, S, t);
			case "family" -> familyTalk(p, c, d, s, m, t);
			case "charter" -> CharterCourts.talk(p, c, d, s, m, t);          // 2.5.1.7: the Charter Courts
			case "peak" -> GrandTournament.peakTalk(p, c, s, m, t);
			case "hermitage" -> Hermitage.hermitTalk(p, c, d, s, m, t);       // 2.4.34
			case "inheritance" -> Hermitage.remnantTalk(p, c, d, s, m, t);   // 2.4.34
			case "hamlet" -> Hamlets.talk(p, c, d, s, m, t);                 // 2.4.48
			default -> townTalk(p, c, d, s, m, t);
		}
		Travel.talk(p, c, s, m, t);   // 2.4.45: carriages from the inns, the sects' arrays in the capital and back
		if (s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital") || s.kind.equals("family")) Hermitage.hint(p, c, s, t);   // 2.4.34
		if (!s.kind.equals("camp") && !s.kind.equals("peak") && !s.kind.equals("inheritance")) GrandTournament.hint(p, c, s, m, t);   // 2.4.16: now and then, word of the peak
		if (StoryArts.numb(p, c)) StoryArts.numbTalk(t);   // 2.4.41: Absolute Zero Heart
		show(p, t);
	}

	/** What the person spoken to is doing by the sect's day (2.4.12), for the talk; null when not known. */
	static Schedule.Act doing;

	/** A word on what they are about, by the sect's day (2.4.12). */
	static String doingLine(Schedule.Act a) {
		if (a == null) return null;
		return switch (a) {
			case MEAL -> Lang.dk(Lang.NS + "day.meal", "They look up from their bowl.");
			case LESSON -> Lang.dk(Lang.NS + "day.lesson", "\"The lesson has begun. Find a place and listen.\"");
			case MEDITATE -> Lang.dk(Lang.NS + "day.meditate", "They open their eyes slowly, still half in meditation.");
			case SPAR -> Lang.dk(Lang.NS + "day.spar", "They lower their guard, breathing hard from the sparring.");
			case READ -> Lang.dk(Lang.NS + "day.read", "They mark their place in the scripture before answering.");
			case LECTURE -> Lang.dk(Lang.NS + "day.lecture", "\"Hush. The elder is lecturing.\"");
			case FESTIVAL -> Lang.dk(Lang.NS + "day.festival", "\"A good day for the sect, is it not?\"");
			case SLEEP -> Lang.dk(Lang.NS + "day.sleep", "They stir, and blink at you. \"It is the middle of the night.\"");
			case WATCH -> Lang.dk(Lang.NS + "day.watch", "\"On watch. Nothing comes past this gate tonight that I have not seen.\"");
			default -> null;
		};
	}

	/** The sect tournament (2.4.16): every ten days, three bouts against the best living members of your own rank, weakest first. Win all three and the vault gives a token. */
	public static final int SECT_BOUTS = 3;

	public static void tournament(ServerPlayer p, Cultivator c, WorldData.Site s, Talk t) {
		long day = Schedule.day(p.level().getServer().overworld().getOverworldClockTime());
		if (!Schedule.sectTourney(day) || c.rank > Data.RANK_CORE) return;
		List<Roster.Member> field = new ArrayList<>();
		for (Roster.Member o : s.roster) if (!o.dead && o.rank == c.rank && !o.hasPost) field.add(o);
		if (field.isEmpty()) return;
		field.sort((a, b) -> Double.compare(b.tau(), a.tau()));
		int bouts = Math.min(SECT_BOUTS, field.size());
		if (c.tourneyDay != day) { c.tourneyDay = day; c.sectWins = 0; c.sectOut = false; }
		if (c.sectOut || c.sectWins >= bouts) {
			t.say(c.sectOut ? Lang.dk(Lang.NS + "tourney.done", "You have fought in today's tournament.") : Lang.dk(Lang.NS + "tourney.champion", "\"The sect's champion! Nothing is left to fight for today.\""));
			return;
		}
		int n = c.sectWins;
		Roster.Member foe = field.get(bouts - 1 - n);   // the third best first, the best last
		t.opt(Lang.dk(Lang.NS + "tourney.opt", "Enter the sect tournament: bout %s of %s", n + 1, bouts), Lang.dk(Lang.NS + "tourney.tip", "A bout against %s. Lose, and you are out for today.", People.title(s, foe)), true, q -> {
			Cultivator qc = ServerLogic.get(q);
			if (qc.tourneyDay != day || qc.sectWins != n || qc.sectOut) return;
			duel(q, s, foe, 180, () -> {
				Cultivator wc = ServerLogic.get(q);
				wc.sectWins = n + 1;
				double r = Math.round(Data.TOURNEY_PRIZE * Math.pow(1.9, Math.max(1, Math.floor(Rules.derive(wc).tau))));
				Rules.addMerit(wc, r);
				if (wc.sectWins >= bouts) {
					wc.tokens++;
					ServerLogic.celebrate(q, Lang.plain(Lang.k(Lang.NS + "tourney.won")), Lang.plain(Lang.k(Lang.NS + "tourney.won.sub", Math.round(r))));
				} else ServerLogic.say(q, Lang.dk(Lang.NS + "tourney.win", "You win your bout in the sect tournament. The vault pays %s contribution. Speak to an elder for the next.", Math.round(r)));
			}, () -> { ServerLogic.get(q).sectOut = true; ServerLogic.say(q, Lang.dk(Lang.NS + "tourney.lose", "You are beaten. The sect applauds the bout all the same.")); });
		});
	}

	static boolean coreRealm(Cultivator c, Rules.D d, Data.Sect S) {
		return Rules.meetsRealm(c, d, S, Data.RANK_CORE);
	}

	static void sectTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Data.Sect S, Talk t) {
		boolean member = S.id().equals(c.sect);
		if (!member && S.hidden() && !Rules.sectVisible(c, d, S)) { t.say("..."); return; }
		if (!c.known.contains(S.id())) c.known.add(S.id());
		if (!member && c.rep.getOrDefault(S.id(), 0.0) <= -50) { t.say("You have this sect's blood on your hands. Leave, while you still can."); return; }
		// 2.4.10: the market's merchants sell to anyone the sect lets in; the registrar keeps the residence tokens
		if ("merchant".equals(m.role)) { SectTrade.market(p, c, s, m, t); return; }
		if ("registrar".equals(m.role)) { Residence.talk(p, c, s, m, t); return; }
		if (!member) {
			Missions.deliver(p, c, s, m, t);   // 2.4.17: a letter for this sect
			if (m.role.equals("examiner") || m.rank >= Data.RANK_ELDER) {
				examine(p, c, d, s, S, t);
			} else if (m.role.equals("gate") && c.sect == null) {
				// 2.4.55: the gate is shut to a stranger whose root is unread; the gate guard reads it
				if (com.myriadthunder.core.Entry.unread(c)) { t.say(Lang.dk(Lang.NS + "access.gate.guard", "\"The gate opens to those whose root has been read. Give me your wrist.\"")); EntryFlow.offerMeasure(t, c, S, "hand"); }
				SectGuide.offer(t, c, s, false);
			}
			else t.say(c.sect != null ? "A guest from another sect. Keep to the outer courtyard: the array closes the rest to you." : "If you mean to join, speak to the examiner by the proving ring in the outer courtyard.");
			return;
		}
		// one of the sect's own
		int nx = Rules.nextRank(c);
		String dl = m.role.isEmpty() || "farmer".equals(m.role) ? doingLine(doing) : null;
		if (dl != null) t.say(dl);
		SectSpies.question(p, c, s, m, t);
		switch (m.role) {
			case "mission" -> {
				t.say("Missions are posted on the boards behind me. Contribution is paid when you hand one in.");
				t.opt("See the missions", null, true, q -> missions(q));
				// where the sect has no token hall (an older plan), the mission steward keeps the residence tokens
				boolean registrar = false;
				for (Roster.Member o : s.roster) if (!o.dead && "registrar".equals(o.role)) { registrar = true; break; }
				if (!registrar) Residence.offer(p, c, s, t);
			}
			case "library" -> t.say("Each floor of the pavilion holds what one rank may read: the ground floor for outer disciples, the top for grand elders. Use the scripture shelves.");
			case "vault" -> {
				t.say("The vault opens to the sect leader, and to anyone who lays down a token. You hold " + c.tokens + ".");
				t.say("A core disciple is given one on taking the rank (more for contribution beyond what was asked), an elder one every ten years.");
				if (c.rank == Data.RANK_GRAND || c.rank == Data.RANK_ANCESTOR) t.opt("Exchange " + Math.round(Data.TOKEN_PRICE) + " contribution for a token", null, c.merit >= Data.TOKEN_PRICE, q -> { String why = Rules.buyToken(ServerLogic.get(q)); ServerLogic.say(q, why == null ? "A vault token is yours." : why); });
			}
			case "alchemy" -> t.say("The furnaces are free to any disciple. Bring your own herbs; the sect's gardens are not for picking.");
			case "forge" -> t.say("Hold a spirit weapon and bring qi crystals to the spirit forge below: Low crystals for Mystic Steel, High crystals for Heaven Gold.");
			case "shrine" -> t.say("Bow before the soul plaques and the ancestors lend you clarity for a while. Once a day is respectful; more is begging.");
			case "trial" -> t.say("The pagoda tests heart and blade against phantoms. Touch the stele inside. Each floor you clear is remembered" + (c.pagoda > 0 ? ": you stand at floor " + c.pagoda + "." : "."));
			case "beastkeeper" -> t.say("The beasts know the sect's robes. They will not touch you; they are less patient with strangers.");
			case "farmer" -> t.say(Lang.dk(Lang.NS + "farm.say", "\"The fields feed the sect. Mind the rows, and keep off the soil.\""));
			case "gate" -> { t.say("Welcome back, " + Data.RANKS[c.rank].name().toLowerCase() + "."); SectGuide.offer(t, c, s, true); }
			case "leader" -> t.say("The sect leader inclines their head." + (c.rank >= Data.RANK_ELDER ? " \"The sect leans on you.\"" : " \"Cultivate well.\""));
			default -> t.say(m.rank > c.rank ? "\"Junior. Do not waste the morning.\"" : m.rank == c.rank ? "\"Fellow disciple. Have you eaten?\"" : "\"Senior!\" They bow.");
		}
		promotion(p, c, d, s, m, t);
		// 2.4.61 polish: the Iron Mountain's Body Trials are stood in the arena, asked of the trial keeper or an elder (no
		// trial pillar is raised in the drawn grounds; a pillar set up by a disciple still serves)
		if ("ironmountain".equals(S.id()) && ("trial".equals(m.role) || m.rank >= Data.RANK_ELDER)) {
			String no = com.myriadthunder.core.Sects.whyNotTrial(c);
			t.opt(Lang.dk(Lang.NS + "sig.trial.opt", "Stand a Body Trial in the arena"), no != null ? no : Lang.dk(Lang.NS + "sig.trial.tip", "Break a trial puppet of your own strength within 60 seconds. A win raises your physique's purity."), no == null,
				q -> com.myriadthunder.SectUse.trial(q, BlockPos.containing(spot(s, "arena", q)).below()));
		}
		if (m.rank == Data.RANK_LEADER && c.rank == Data.RANK_GRAND) {
			Data.Rank R = Data.RANKS[Data.RANK_LEADER];
			boolean ok = c.meritEarned >= R.merit() && Rules.meetsRealm(c, d, S, Data.RANK_LEADER);
			t.opt("Challenge for the leader's seat", ok ? "Win in the arena and the leader withdraws as an ancestor." : "Needs " + Math.round(R.merit()) + " contribution earned and " + Rules.realmNeed(c, S, Data.RANK_LEADER) + ".", ok, q -> seat(q, s, m));
		}
		if (m.rank >= Data.RANK_ELDER) SectLaw.talk(p, c, s, t);   // 2.4.36: the sect's rules and your record
		if (m.rank >= Data.RANK_ELDER) tournament(p, c, s, t);
		if (m.rank >= Data.RANK_ELDER) masterTalk(p, c, d, s, m, S, t);
		if (m.rank >= Data.RANK_ELDER) Missions.personal(p, c, d, s, m, t);   // 2.4.17: a task from a master or elder
		if (m.rank <= c.rank + 1 && !m.role.equals("gate")) t.opt("Ask for a bout in the arena", "A friendly duel. Winning earns a little contribution.", true, q -> bout(q, s, m));
	}

	/** An elder's (or the great camp captain's) word on the next rank: the way to ask for it, or why not yet. */
	static void promotion(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Talk t) {
		int nx = Rules.nextRank(c);
		if (m.rank >= Data.RANK_ELDER && nx >= 0 && Rules.waived(c)) {
			t.say(Lang.dk(Lang.NS + "grand.waiver.offer", "\"The champion of the grand tournament! You have shown the sect great promise. Ask, and you stand as %s: no trial, nothing more asked.\"", Data.RANKS[nx].name()));
			t.opt("Ask to be made " + Data.RANKS[nx].name(), null, true, q -> promote(q, s, m));
		} else if (m.rank >= Data.RANK_ELDER && nx >= 0) {
			String why = Rules.canPromote(c, d);
			if (why == null) why = RankTrials.why(p, c);   // 2.4.35: a failed trial waits three days
			com.myriadthunder.core.Trials.Kind tk = com.myriadthunder.core.Trials.kind(nx);
			t.say(why == null ? (tk != null ? Lang.k(Lang.NS + "trial.elder.say", Data.RANKS[nx].name(), com.myriadthunder.core.Trials.kindText(tk)) : "You have earned the rank of " + Data.RANKS[nx].name() + ". Ask, and it is yours.") : "Promotion is asked for, never given unasked. " + why);
			t.opt("Ask to be made " + Data.RANKS[nx].name(), why, why == null, q -> promote(q, s, m));
		}
	}

	/** The examiner's words to one who is not of the sect: its perks, then the way in (or why not). The great camp's captain says them too. */
	static void examine(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Data.Sect S, Talk t) {
		String why = Rules.canJoin(c, d, S);
		t.say("This is the " + S.name() + " " + S.han() + ". " + String.join(". ", S.perks()) + ".");
		if (c.sect == null && com.myriadthunder.core.Entry.unread(c)) EntryFlow.examiner(p, c, d, s, S, t);   // 2.4.54: measured first
		else if (why != null && c.sect != null && com.myriadthunder.core.Sects.whyNotDefect(c, S) == null) {
			t.say(Lang.dk(Lang.NS + "sig.defect.offer", "A disciple of our rival, at our gate? Come over, and we take you with a Betrayal mark. Half of what your old sect owed you comes with you; they will hunt you after."));
			t.opt(Lang.dk(Lang.NS + "sig.defect.opt", "Defect, with a Betrayal mark"), null, true, q -> {
				String w = Rules.defect(ServerLogic.get(q), S.id(), ServerLogic.env(q));
				if (w != null) note(q, S.name(), w); else ServerLogic.celebrate(q, "Joined the " + S.name(), Data.RANKS[ServerLogic.get(q).rank].name());
			});
		} else if (why != null) t.say(why);
		else if (coreRealm(c, d, S)) {
			t.say("With a cultivation like yours there is no need for the test. The sect would take you straight in as a core disciple.");
			t.opt("Join as a core disciple", null, true, q -> join(q, S));
		} else if (c.grandWaiver && c.sect == null) {
			// 2.4.16 (Daniel): an unaffiliated champion of the grand tournament needs no test, once
			t.say(Lang.dk(Lang.NS + "grand.waiver", "\"The champion of the grand tournament? The whole world watched you fight. You need no test of ours.\""));
			t.opt(Lang.dk(Lang.NS + "grand.waiver.opt", "Join as an outer disciple, without the test"), null, true, q -> { ServerLogic.get(q).grandWaiver = false; join(q, S); });
		} else if (!EntryFlow.examiner(p, c, d, s, S, t)) {   // 2.4.54: the route by the reading
			t.say("To be taken as an outer disciple: " + Rules.testText(S));
			t.opt("Take the test", null, true, q -> test(q, s, S));
		}
	}

	/** Personal masters: an elder takes you as a personal disciple, or speaks to you as theirs. */
	static void masterTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Data.Sect S, Talk t) {
		String P = Lang.NS;
		if (Halls.isMaster(c, S.id(), m.id)) {
			t.say(Lang.k(P + "master.greet", (int) Math.floor(c.favour)));
			// the stipend (2.4.13, †): every ten days, collected in person
			long today = Schedule.day(p.level().getServer().overworld().getOverworldClockTime());
			if (c.stipendDay < 0) c.stipendDay = today + Halls.STIPEND_EVERY;
			if (today >= c.stipendDay) {
				double st = Halls.stipend(d.tau);
				Rules.addMerit(c, st);
				c.stipendDay = today + Halls.STIPEND_EVERY;
				t.say(Lang.dk(P + "master.stipend", "\"Your stipend.\" Contribution +%s.", Math.round(st)));
			} else t.say(Lang.dk(P + "master.stipend.next", "Your next stipend falls due in %s days.", c.stipendDay - today));
			t.opt(Lang.k(P + "master.leave"), null, true, q -> {
				Cultivator cc = ServerLogic.get(q);
				ServerLogic.say(q, Lang.k(P + "master.left", cc.masterName));
				SectMasters.release(q);
				Halls.leave(cc);
			});
			return;
		}
		if (c.master != null) return;
		Halls.Kind k = Halls.kindOf(S.id(), m.id);
		double more = m.rank >= Data.RANK_LEADER ? Halls.LEADER_MORE : m.rank >= Data.RANK_GRAND ? Halls.GRAND_MORE : 1;
		String fx = switch (k) {
			case QI -> Lang.k(P + "master.fx.qi", Math.round(k.qi * more * 100));
			case BODY -> Lang.k(P + "master.fx.mxp", Math.round(k.mxp * more * 100));
			case DAO -> Lang.k(P + "master.fx.ins", Math.round(k.ins * more * 100));
			case METHOD -> Lang.k(P + "master.fx.method", Math.round(k.qi * more * 100), Lang.k(Methods.get(Halls.methodOf(S.id(), m.id)).key()));
		};
		long today = Schedule.day(p.level().getServer().overworld().getOverworldClockTime());
		String mid = Halls.masterId(S.id(), m.id);
		String why = Halls.whyNotAccept(c, S.id(), m.rank, m.tau(), d.tau, today);
		// 2.4.13: three disciples at most (†), and the elder's own test
		if (why == null && SectMasters.count(p.level().getServer(), mid) >= Halls.MAX_DISCIPLES) why = Lang.dk(P + "master.why.full", "\"I have three personal disciples already. Ask another elder.\"");
		String test = why == null ? Halls.test(c, d, k, m.rank) : null;
		if (test != null) t.say(test);
		boolean gift = k == Halls.Kind.METHOD;
		String tip = why != null ? why : test != null ? test : gift ? Lang.dk(P + "master.offer.gift", "This elder %s: %s. They ask a gift of %s contribution.", Lang.k(k.key()), fx, Math.round(Halls.gift(d.tau))) : Lang.k(P + "master.offer.tip", Lang.k(k.key()), fx);
		t.opt(Lang.k(P + "master.offer"), tip, why == null && test == null, q -> {
			Cultivator cc = ServerLogic.get(q);
			Rules.D dd = Rules.derive(cc);
			String no = Halls.test(cc, dd, k, m.rank);
			if (no == null) no = Halls.accept(cc, S.id(), m.id, m.name, m.rank, m.tau(), dd.tau);
			if (no != null) { note(q, People.title(s, m), no); return; }
			if (gift) cc.merit -= Halls.gift(dd.tau);
			cc.stipendDay = Schedule.day(q.level().getServer().overworld().getOverworldClockTime()) + Halls.STIPEND_EVERY;
			SectMasters.bind(q, mid);
			ServerLogic.celebrate(q, Lang.plain(Lang.k(P + "master.accepted", People.title(s, m))), Lang.plain(Lang.k(k.key())));
		});
	}

	/** Once a minute: a master who has died, or a disciple who has left the sect, ends the bond. */
	public static void checkMaster(ServerPlayer p, Cultivator c) {
		SectMasters.check(p, c);
		if (c.master == null) return;
		WorldData wd = WorldData.peek();
		if (wd == null || !wd.placed) return;
		int hash = c.master.lastIndexOf('#');
		String sect = hash < 0 ? null : c.master.substring(0, hash);
		WorldData.Site home = sect == null ? null : Sites.homeOf(wd, sect);
		Roster.Member m = null;
		if (home != null) {
			int id;
			try { id = Integer.parseInt(c.master.substring(hash + 1)); } catch (NumberFormatException e) { id = -1; }
			for (Roster.Member r : home.roster) if (r.id == id) { m = r; break; }
		}
		if (m == null || m.dead || !sect.equals(c.sect) || m.rank < Data.RANK_ELDER) {
			ServerLogic.say(p, Lang.k(Lang.NS + "master.lost", c.masterName == null ? "" : c.masterName));
			Halls.leave(c);
		}
	}

	static void join(ServerPlayer p, Data.Sect S) {
		Cultivator c = ServerLogic.get(p);
		long ban = SectLaw.banLeft(p, c, S.id());   // 2.4.36: the expelled wait out their ban
		if (ban > 0) { note(p, S.name(), Lang.plain(Lang.k(Lang.NS + "law.banned", ban))); return; }
		String why = Rules.join(c, S.id());
		if (why != null) { note(p, S.name(), why); return; }
		ServerLogic.celebrate(p, "Joined the " + S.name(), Data.RANKS[c.rank].name());
		ServerLogic.say(p, "You are now " + (c.rank == Data.RANK_CORE ? "a core disciple" : "an outer disciple") + " of the " + S.name() + ". Missions, the library and the meditation field are open to you.");
	}

	static void test(ServerPlayer p, WorldData.Site s, Data.Sect S) {
		Cultivator c = ServerLogic.get(p);
		Rules.D d = Rules.derive(c);
		switch (S.test()) {
			case "combat" -> {
				String why = Gates.spar(p, BODY, "puppet", "Training Puppet", -0.6, 90, null, () -> join(p, S), () -> { com.myriadthunder.core.Entry.failed(ServerLogic.get(p), p.level().getGameTime()); ServerLogic.say(p, "The puppet still stands. Train, and come back."); });
				if (why != null) note(p, S.name(), why); else ServerLogic.say(p, "The examiner sets a training puppet against you. Break it within 90 seconds.");
			}
			case "alchemy" -> {
				if (c.alchLvl >= 3 || takePill(p)) join(p, S);
				else note(p, S.name(), "The examiner waits. Show an alchemy level of 3, or bring a pill you brewed yourself.");
			}
			default -> {
				boolean ok = S.body() ? c.martialRealm() >= 1 : Math.floor(d.tau) >= 1;
				if (ok) join(p, S); else note(p, S.name(), "The examiner shakes their head. " + Rules.testText(S));
			}
		}
	}

	static void duel(ServerPlayer p, WorldData.Site s, Roster.Member foe, int seconds, Runnable win, Runnable lose) {
		Rules.D d = Rules.derive(ServerLogic.get(p));
		Vec3 at = spot(s, "arena", p);
		p.connection.teleport(at.x - 4, at.y, at.z, p.getYRot(), p.getXRot());
		String why = Gates.spar(p, BODY, People.skin(s, foe), People.title(s, foe), foe.tau() - d.tau, seconds, at.add(4, 0, 0), win, lose);
		if (why != null) note(p, "Arena", why);
	}

	public static void promote(ServerPlayer p, WorldData.Site s, Roster.Member elder) {
		Cultivator c = ServerLogic.get(p);
		if (Rules.waived(c)) {
			// 2.4.16 (Daniel): the grand champion is raised as a mark of promise, nothing asked
			Rules.promoteWaived(c, ServerLogic.env(p));
			ServerLogic.celebrate(p, Data.RANKS[c.rank].name(), Lang.plain(Lang.dk(Lang.NS + "grand.waiver.used", "The elders watched you win the grand tournament: a mark of promise.")));
			return;
		}
		String why = Rules.canPromote(c, Rules.derive(c));
		if (why != null) { note(p, "Promotion", why); return; }
		RankTrials.begin(p, s);   // 2.4.35: each rank is won by its own trial
	}

	static void seat(ServerPlayer p, WorldData.Site s, Roster.Member leader) {
		ServerLogic.say(p, "You challenge " + People.title(s, leader) + " for the seat. The whole sect comes to watch.");
		duel(p, s, leader, 180, () -> {
			WorldData d = data(p);
			leader.rank = Data.RANK_ANCESTOR; leader.role = "ancestor"; leader.hasPost = false;
			People.refresh(s, leader);
			Rules.setRank(ServerLogic.get(p), Data.RANK_LEADER, ServerLogic.env(p));
			s.leaderPlayer = p.getUUID().toString();
			d.touch();
		}, () -> ServerLogic.say(p, "The leader lowers their hand. \"Not yet.\""));
	}

	static void bout(ServerPlayer p, WorldData.Site s, Roster.Member m) {
		duel(p, s, m, 120, () -> {
			Cultivator c = ServerLogic.get(p);
			ServerLogic.Live L = ServerLogic.live(p);
			long now = p.level().getGameTime();
			if (now - L.lastBout > 20 * 300) {
				L.lastBout = now;
				double r = Math.round(3 * Math.pow(1.9, Math.max(1, Math.floor(Rules.derive(c).tau))));
				Rules.addMerit(c, r);
				ServerLogic.say(p, "A clean win. Contribution +" + Math.round(r) + ".");
			} else ServerLogic.say(p, "A clean win.");
		}, () -> ServerLogic.say(p, "You yield. No shame in it."));
	}

	/* ---- missions ---- */

	public static void missions(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		if (c.mission == null || c.mission.day >= 0) { Missions.board(p); return; }   // 2.4.17: the board; a war, spy or vein mission is shown below
		Rules.D d = Rules.derive(c);
		Talk t = new Talk("Mission pavilion", "Contribution " + Math.round(c.merit));
		if (c.sect == null) { t.say("Missions are given to the sect's own disciples."); show(p, t); return; }
		if (c.mission != null) {
			Data.MissionKind k = Data.mission(c.mission.kind);
			t.say("You hold: " + k.name() + ". " + k.text() + " (" + c.mission.have + " of " + c.mission.need + ")");
			boolean bag = k.id().equals("herbs") || k.id().equals("cores");
			t.opt("Hand in", bag ? "What is asked for is taken from your bag." : null, true, q -> {
				Cultivator cc = ServerLogic.get(q);
				if (cc.mission == null) return;
				if (bag && !Rules.missionDone(cc)) Rules.missionProgress(cc, cc.mission.kind, takeAny(q, k.id().equals("herbs") ? Data.Ingredient.HERB_COMMON : Data.Ingredient.BEAST_CORE, cc.mission.need - cc.mission.have));
				double r = Rules.finishMission(cc);
				if (r < 0) note(q, "Mission pavilion", "Not done yet: " + cc.mission.have + " of " + cc.mission.need + ".");
				else { ServerLogic.say(q, "Mission complete. Contribution +" + Math.round(r) + "."); missions(q); }
			});
			t.opt("Give the mission up", null, true, q -> { ServerLogic.get(q).mission = null; missions(q); });
		} else {
			t.say("Choose a mission. One at a time.");
			for (Data.MissionKind k : Data.MISSIONS) t.opt(k.name() + " (+" + Math.round(Rules.missionReward(d, k)) + ")", k.text(), true, q -> { String why = Rules.takeMission(ServerLogic.get(q), k.id()); if (why != null) note(q, "Mission pavilion", why); else missions(q); });
			SectSpies.offer(p, c, d, t);
			SectResources.offer(p, c, d, t);
		}
		show(p, t);
	}

	/* ---- camps, families, towns ---- */

	static boolean hostile(Cultivator c, Data.Sect S) {
		if (S.id().equals(c.sect)) return false;
		if (c.sect != null && S.id().equals(SectRelations.foe(c.sect))) return true;   // 2.4.14: at war
		return (S.rival() != null && S.rival().equals(c.sect)) || c.rep.getOrDefault(S.id(), 0.0) <= -20;
	}

	static void campTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Data.Sect S, Talk t) {
		boolean member = S.id().equals(c.sect), seen = !S.hidden() || Rules.sectVisible(c, d, S);
		if (hostile(c, S)) { t.say("\"You dare walk into our camp?\""); return; }
		if (!member && !seen) { t.say("..."); return; }
		WorldData.Site home = Sites.homeOf(data(p), S.id());
		// 2.4.59 polish: a homeless sect (the Wandering Wind) takes and raises its disciples at its great camp, by its captain
		boolean great = home == s && m.role.equals("captain");
		if (member) {
			t.say("\"A fellow disciple, out here? Sit by the fire.\"");
			t.opt("Rest by the fire", "Restores your health.", true, q -> { q.heal(q.getMaxHealth()); q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0)); });
			if (m.role.equals("captain")) t.opt("Report on your mission", null, true, q -> missions(q));
			if (great) promotion(p, c, d, s, m, t);
			return;
		}
		t.say("\"We travel on the business of the " + S.name() + ". Keep your hands where I can see them.\"");
		if (great) examine(p, c, d, s, S, t);
		if (m.role.equals("captain") && home != null && home != s) t.opt("Ask where their sect lies", null, true, q -> {
			Cultivator cc = ServerLogic.get(q);
			if (!cc.known.contains(S.id())) cc.known.add(S.id());
			if (home.kind.equals("camp")) note(q, People.title(s, m), Lang.k(Lang.NS + "entry.camp.where", WorldData.direction(q.getX(), q.getZ(), home.x, home.z)));
			else note(q, People.title(s, m), "\"The " + S.name() + " stands " + WorldData.direction(q.getX(), q.getZ(), home.x, home.z) + ". The examiner sees newcomers in the outer courtyard.\"");
		});
		t.opt("Trade 3 emeralds for a bundle of herbs", null, count(p, Items.EMERALD) >= 3, q -> { if (pay(q, Items.EMERALD, 3)) ServerLogic.give(q, ModContent.ingredient(Data.Ingredient.HERB_COMMON, Math.max(1, Math.min(10, ServerLogic.get(q).regions)), 4)); });
	}

	static void familyTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Talk t) {
		Roster.Member head = Roster.leader(s.roster);
		double rep = c.rep.getOrDefault(s.id, 0.0);
		if (rep <= -30) { t.say(Lang.k(TitleText.SAY + "murderer", s.family)); return; }
		// 2.5.1.7: the old role lines, keyed word for word (TitleText); a tree person (m.pid set) speaks their own line instead
		String roleLine = m.rank == Data.RANK_LEADER ? null : switch (m.role) {
			case "heir" -> Lang.k(TitleText.SAY + "heir");
			case "steward" -> Lang.k(TitleText.SAY + "steward", s.family, head != null && head.female ? "matriarch" : "patriarch");
			default -> Lang.k(TitleText.SAY + "kin", s.family);
		};
		boolean spoke = TreePeople.greet(p, c, s, m, t, roleLine);   // the head's own line comes before the seat line
		if (m.rank != Data.RANK_LEADER) {
			if (!spoke) t.say(roleLine);
			return;
		}
		if (s.house != null && s.branch != null) t.say(Lang.k(FamilyText.P + "seat.branch", Lang.k(FamilyText.branchIn(s.branch)), Lang.k(FamilyText.houseIn(s.house))));   // 2.5.1.1
		else if (s.house != null) t.say(Lang.k(FamilyText.P + "seat.house", Lang.k(FamilyText.houseIn(s.house))));
		else t.say("\"You stand in the house of the " + s.family + " family. I am its " + m.role + ".\"");
		t.opt("Buy 4 Lowest qi crystals for 12 emeralds", null, count(p, Items.EMERALD) >= 12, q -> { if (pay(q, Items.EMERALD, 12)) ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[0], 4)); });
		t.opt("Ask about the sects nearby", null, true, q -> rumour(q, People.title(s, m)));
		t.opt("Ask for pointers", "A bout with the head of the family. The first win is rewarded.", true, q -> {
			Rules.D dd = Rules.derive(ServerLogic.get(q));
			String why = Gates.spar(q, BODY, People.skin(s, m), Looks.code(s, m), People.title(s, m), m.tau() - dd.tau, 120, null, () -> {
				Cultivator cc = ServerLogic.get(q);
				if (cc.rep.getOrDefault(s.id, 0.0) < 5) {
					cc.rep.merge(s.id, 5.0, Double::sum);
					ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[Math.max(0, Math.min(3, m.r - 1))], 2));
					ServerLogic.say(q, "\"Well fought. Take these, and the friendship of the " + s.family + " family.\"");
				} else ServerLogic.say(q, "\"Well fought, as ever.\"");
			}, () -> ServerLogic.say(q, "\"Come back when your foundation is firmer.\""));
			if (why != null) note(q, People.title(s, m), why);
		});
	}

	/** Word of a sect the player has not found yet. */
	static void rumour(ServerPlayer p, String who) {
		Cultivator c = ServerLogic.get(p);
		Rules.D d = Rules.derive(c);
		WorldData wd = data(p);
		WorldData.Site best = null;
		for (WorldData.Site s : wd.sites) {
			if (!s.kind.equals("sect") || c.known.contains(s.sect)) continue;
			Data.Sect S = Data.sect(s.sect);
			if (S.hidden() && !Rules.sectVisible(c, d, S)) continue;
			if (best == null || s.dist(p.getX(), p.getZ()) < best.dist(p.getX(), p.getZ())) best = s;
		}
		if (best == null) { note(p, who, "\"You know as much as I do.\""); return; }
		c.known.add(best.sect);
		Data.Sect S = Data.sect(best.sect);
		note(p, who, "\"They say the " + S.name() + " takes disciples. It lies " + WorldData.direction(p.getX(), p.getZ(), best.x, best.z) + ".\"", (S.body() ? "A body cultivation sect. " : "A qi cultivation sect. ") + Rules.testText(S));
	}

	record Ware(ItemStack stack, int price) {}

	static List<Ware> wares(Roster.Member m, Cultivator c) {
		int tier = Math.max(1, Math.min(10, c.regions));
		return switch (m.id % 4) {
			case 0 -> List.of(new Ware(ModContent.ingredient(Data.Ingredient.HERB_COMMON, tier, 4), 3), new Ware(ModContent.ingredient(Data.Ingredient.HERB_RARE, tier, 2), 6), new Ware(ModContent.ingredient(Data.Ingredient.BEAST_CORE, tier, 1), 5));
			case 1 -> List.of(new Ware(new ItemStack(Wares.CRYSTAL_ITEM[0], 2), 6), new Ware(new ItemStack(Wares.CRYSTAL_ITEM[1], 1), 24), new Ware(new ItemStack(Wares.MAT_ITEM[0]), 8), new Ware(new ItemStack(Wares.FORMATION_ITEM), 40));
			case 2 -> List.of(new Ware(Wares.weapon(Data.WeaponKind.SWORD, 0), 20), new Ware(Wares.weapon(Data.WeaponKind.SABRE, 0), 20), new Ware(Wares.weapon(Data.WeaponKind.SPEAR, 0), 20), new Ware(Wares.weapon(Data.WeaponKind.FLYING_SWORD, 0), 36));
			default -> List.of(new Ware(new ItemStack(ModContent.PILL_FURNACE_ITEM), 16), new Ware(new ItemStack(Wares.BATH_ITEM), 16), new Ware(new ItemStack(Wares.MAT_ITEM[1]), 30), new Ware(new ItemStack(Items.BREAD, 6), 1));
		};
	}

	/** 2.4.60 (the rogue's road, †): a town's scripture seller, for cultivators of no sect: the general canons for renown. */
	static void scriptures(ServerPlayer p, WorldData.Site s, Roster.Member m) {
		Cultivator c = ServerLogic.get(p);
		Rules.D d = Rules.derive(c);
		Talk t = new Talk(People.title(s, m), Lang.k(Lang.NS + "rogue.seller.renown", Math.round(c.renown)));
		t.say(Lang.k(Lang.NS + "rogue.seller"));
		for (Data.Canon C : Data.CANONS) {
			if (C.sect() != null || c.canons.contains(C.id()) || C.rank() > com.myriadthunder.core.Roadside.sectlessOpens(d.tau) + 1) continue;
			String why = Rules.canBuyCanonRogue(c, d, C);
			t.opt(Lang.k(Lang.NS + "rogue.seller.buy", C.name(), Math.round(Rules.rogueCanonPrice(C))), why, why == null, q -> {
				String w = Rules.buyCanonRogue(ServerLogic.get(q), C.id());
				if (w != null) note(q, People.title(s, m), w);
				else ServerLogic.say(q, Lang.k(Lang.NS + "rogue.seller.bought", C.name()));
			});
		}
		show(p, t);
	}

	static void townTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, Talk t) {
		switch (m.role) {
			case "merchant" -> {
				t.say("\"Look all you like. Prices are in emeralds.\"");
				for (Ware w : wares(m, c)) t.opt(w.stack.getCount() + " x " + w.stack.getHoverName().getString() + ": " + w.price + " emeralds", null, count(p, Items.EMERALD) >= w.price, q -> {
					if (pay(q, Items.EMERALD, w.price)) ServerLogic.give(q, w.stack.copy());
					talkAgain(q, s, m);
				});
				// 2.4.60 (the rogue's road): every town merchant keeps copies of the common canons for wanderers
				if (c.created && c.sect == null) t.opt(Lang.k(Lang.NS + "rogue.seller.opt"), Lang.k(Lang.NS + "rogue.seller.tip"), true, q -> scriptures(q, s, m));
				t.opt("Sell the herbs and beast cores you carry", "One emerald for every four tiers of herb, more for rare herbs and cores.", true, q -> {
					double worth = 0;
					for (int i = 0; i < q.getInventory().getContainerSize(); i++) {
						ItemStack st = q.getInventory().getItem(i);
						Data.Ingredient k = ModContent.ingredientOf(st);
						if (k == null || k == Data.Ingredient.MASTER_CORE) continue;
						worth += st.getCount() * ModContent.tier(st) * (k == Data.Ingredient.HERB_COMMON ? 0.25 : k == Data.Ingredient.HERB_RARE ? 0.75 : 1.0);
						st.setCount(0);
					}
					int em = (int) Math.floor(worth);
					if (em > 0) ServerLogic.give(q, new ItemStack(Items.EMERALD, Math.min(em, 640)));
					ServerLogic.say(q, em > 0 ? "Sold for " + em + " emeralds." : "You carry nothing the merchant wants.");
				});
			}
			case "innkeeper" -> {
				t.say("\"Welcome, traveller. A bed, a meal, or the talk of the road?\"");
				t.opt("A hot meal: 1 emerald", null, count(p, Items.EMERALD) >= 1, q -> { if (pay(q, Items.EMERALD, 1)) { q.getFoodData().eat(20, 1.0f); q.heal(8); } });
				t.opt("A room for the night: 3 emeralds", "Restores your health and leaves you well rested.", count(p, Items.EMERALD) >= 3, q -> {
					if (!pay(q, Items.EMERALD, 3)) return;
					q.heal(q.getMaxHealth()); q.getFoodData().eat(20, 1.0f);
					q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 0));
					ServerLogic.say(q, "You sleep soundly for once.");
				});
				t.opt("Ask for the talk of the road", null, true, q -> rumour(q, People.title(s, m)));
			}
			case "recruiter" -> EntryFlow.recruiter(p, c, s, m, t);   // 2.4.54: a sect office's recruiter
			case "guard" -> { t.say("\"" + s.name + ". Keep the peace and nobody will trouble you. The market is in the middle; inns are marked by their lanterns.\""); GrandTournament.talk(p, c, s, m, t); }
			case "tourney_judge" -> { t.say(Lang.dk(Lang.NS + "grand.judge", "\"I keep the grand tournament's lists.\"")); GrandTournament.talk(p, c, s, m, t); }
			case "palaceguard", "captain" -> t.say("\"The palace is closed to commoners. Turn around.\"");
			case "emperor" -> { if (!TreePeople.greet(p, c, s, m, t, null)) t.say(d.tau >= 4 ? "\"An immortal honours our court. Ask, and the empire will listen.\"" : "The emperor does not look at you."); }   // 2.5.1.7: at generation 21 he is xuan:9
			default -> t.say("\"Good day.\"");
		}
	}

	static void talkAgain(ServerPlayer p, WorldData.Site s, Roster.Member m) {
		Npc n = People.bodyOf(s, m);
		if (n != null) talk(p, n);
	}

	/* ------------------------------------------------------------------ the stations of a sect */

	public static void station(ServerPlayer p, BlockPos pos, String kind) {
		WorldData wd = data(p);
		WorldData.Site s = wd.siteAt(pos.getX(), pos.getZ());
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return;
		Rules.D d = Rules.derive(c);
		if (kind.equals("spirit_forge")) { Forge.open(p, pos); return; }   // 2.4.30: the forge screen (the old instant reforge is in its menu)
		if (s == null || !s.kind.equals("sect")) { note(p, "A cold stone", "It answers only within the sect that raised it."); return; }
		Data.Sect S = Data.sect(s.sect);
		if (!S.id().equals(c.sect)) { note(p, S.name(), "This is for the sect's own disciples."); return; }
		switch (kind) {
			case "mission_board" -> missions(p);
			case "scripture_shelf" -> ScripturePavilion.shelf(p, s, pos);
			case "ancestral_tablet" -> {
				String why = Rules.respects(c);
				boolean rite = why == null && SectDays.today(p.level()) == Schedule.Festival.ANCESTOR;
				if (rite) c.blessLeft *= Data.RITE_BLESS;
				List<String> ls = new ArrayList<>();
				if (rite) ls.add(Lang.dk(Lang.NS + "festival.rite", "On the day of the Ancestor Rite the ancestors are near: the clarity lasts twice as long."));
				ls.add(why == null ? "You bow three times before the soul plaques. The life lamps steady, and your mind with them: cultivation is quicker for the next " + Math.round(Data.BLESS_LEN / 60) + " minutes." : why);
				if (s.deceased.isEmpty()) ls.add("No plaque here is newer than a generation.");
				else ls.add("The newest plaques: " + String.join(", ", s.deceased.subList(Math.max(0, s.deceased.size() - 5), s.deceased.size())) + ".");
				note(p, "Ancestral shrine", ls.toArray(new String[0]));
			}
			case "sect_vault" -> vault(p, s);
			case "trial_stele" -> {
				int floor = c.pagoda + 1;
				Talk t = new Talk("Trial pagoda", "Floors cleared: " + c.pagoda);
				t.say("A phantom waits on floor " + floor + ". Each floor is harder than the last. Losing costs nothing but pride.");
				t.opt("Enter floor " + floor, null, true, q -> {
					String why = Gates.spar(q, BODY, "phantom", "Phantom of floor " + floor, Math.min(3, -1.2 + 0.4 * (floor - 1)), 120, null, () -> {
						Cultivator cc = ServerLogic.get(q);
						Rules.D dd = Rules.derive(cc);
						cc.pagoda = floor;
						double merit = Math.round(4 * Math.pow(1.9, Math.max(1, Math.floor(dd.tau))) * (1 + 0.15 * floor));
						Rules.addMerit(cc, merit);
						cc.insight += Rules.insRate(cc, dd, true) * 300;
						ServerLogic.celebrate(q, "Floor " + floor + " cleared", "Contribution +" + Math.round(merit));
					}, () -> ServerLogic.say(q, "The phantom fades, unbeaten. The stele remembers nothing."));
					if (why != null) note(q, "Trial pagoda", why);
				});
				show(p, t);
			}
			case "sword_grave" -> {
				if (c.inherited) note(p, "The sword cemetery", "The blades know you already. One of them chose you.");
				else if (c.pagoda < 3) note(p, "The sword cemetery", "Sword intent hangs in the air like cold iron, but no blade stirs. They answer only a heart that has been tested: clear three floors of the trial pagoda.");
				else {
					c.inherited = true;
					Data.WeaponKind k = S.id().equals("sword") ? Data.WeaponKind.FLYING_SWORD : Data.WeaponKind.values()[p.getRandom().nextInt(4)];
					ServerLogic.give(p, Wares.weapon(k, 2));
					ServerLogic.celebrate(p, "A blade answers you", "Heaven Gold " + k.label);
					ServerLogic.say(p, "You sit among the graves until one blade hums. Its master is long dead; its edge is not. It is yours now.");
				}
			}
			case "seal_stone" -> seal(p, s, c, d);
			default -> {}
		}
	}

	static WorldData.Stock stock(String kind, int a, int b, int count) { return new WorldData.Stock(kind, "", a, b, count, 0); }

	static ItemStack stackOf(WorldData.Stock k) {
		return switch (k.kind) {
			case "weapon" -> Wares.weapon(Data.WeaponKind.values()[k.a], k.b);
			case "crystal" -> new ItemStack(Wares.CRYSTAL_ITEM[k.a], k.b);
			case "mat" -> new ItemStack(Wares.MAT_ITEM[k.a]);
			default -> new ItemStack(Wares.FORMATION_ITEM, 2);
		};
	}

	public static void vault(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		Data.Sect S = Data.sect(s.sect);
		if (s.vault.isEmpty() && !s.vaultMade) {
			int g = S.hidden() ? 4 : 3, w = Math.floorMod(s.seed, 4);
			s.vault.add(stock("weapon", S.id().equals("sword") ? Data.WeaponKind.FLYING_SWORD.ordinal() : w, 2, 2));
			s.vault.add(stock("weapon", (w + 1) % 4, 2, 1));
			s.vault.add(stock("crystal", g, 8, 4));
			s.vault.add(stock("crystal", Math.min(5, g + 1), 2, S.hidden() ? 3 : 1));
			s.vault.add(stock("mat", 2, 0, 3));
			s.vault.add(stock("formation", 0, 0, 3));
			s.vaultMade = true;
			data(p).touch();
		}
		boolean leader = c.rank == Data.RANK_LEADER;
		Talk t = new Talk("Sect vault", leader ? "It opens to the sect leader" : "Vault tokens: " + c.tokens);
		t.say(leader ? "The strongest things the sect owns are kept here. As its leader you may take what you need." : "The strongest things the sect owns are kept here. Each thing taken costs one token.");
		for (WorldData.Stock k : s.vault) {
			ItemStack st = stackOf(k);
			t.opt(st.getCount() + " x " + st.getHoverName().getString() + " (" + k.count + " left)", null, leader || c.tokens > 0, q -> {
				Cultivator cc = ServerLogic.get(q);
				if (k.count <= 0 || (cc.rank != Data.RANK_LEADER && cc.tokens <= 0)) return;
				if (cc.rank != Data.RANK_LEADER) cc.tokens--;
				k.count--;
				if (k.count <= 0) s.vault.remove(k);
				data(q).touch();
				ServerLogic.give(q, stackOf(k));
				vault(q, s);
			});
		}
		if (s.vault.isEmpty()) t.say("The shelves are bare.");
		SectTrade.goods(p, s, t);
		show(p, t);
	}

	static void forge(ServerPlayer p) {
		ItemStack held = p.getMainHandItem();
		WeaponItem w = Wares.weaponOf(held);
		if (w == null) { note(p, "Spirit forge", "Hold a spirit weapon in your hand: a sword, sabre, spear or flying sword."); return; }
		if (w.grade >= 2) { note(p, "Spirit forge", "Heaven Gold cannot be bettered by any forge under heaven."); return; }
		Item need = Wares.CRYSTAL_ITEM[w.grade == 0 ? 1 : 3];
		Talk t = new Talk("Spirit forge", Data.WEAPON_GRADES[w.grade] + " " + w.kind.label);
		t.say("The forge can fold qi crystals into the blade.");
		t.opt("Reforge into " + Data.WEAPON_GRADES[w.grade + 1] + " (8 " + Data.VEIN_GRADES[w.grade == 0 ? 1 : 3] + " qi crystals)", null, count(p, need) >= 8, q -> {
			WeaponItem ww = Wares.weaponOf(q.getMainHandItem());
			if (ww == null || ww.grade != w.grade || !pay(q, need, 8)) return;
			q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Wares.weapon(ww.kind, ww.grade + 1));
			q.level().playSound(null, q.blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.8f);
			ServerLogic.say(q, "The blade drinks the crystals. " + Data.WEAPON_GRADES[ww.grade + 1] + ".");
		});
		show(p, t);
	}

	static void seal(ServerPlayer p, WorldData.Site s, Cultivator c, Rules.D d) {
		Talk t = new Talk("The sealed abyss", s.sealBroken ? "The seal is broken" : "The chains hold");
		if (s.sealBroken) { t.say("The chains hang slack. Whatever was kept here is gone."); show(p, t); return; }
		t.say("Formation chains run down into the dark. Something below pulls against them, patiently, as it has for a thousand years.");
		Item cr = Wares.CRYSTAL_ITEM[1];
		t.opt("Reinforce the seal (5 Low qi crystals)", "The sect rewards those who tend the seal.", count(p, cr) >= 5, q -> {
			if (!pay(q, cr, 5)) return;
			Cultivator cc = ServerLogic.get(q);
			double r = Math.round(10 * Math.pow(1.9, Math.max(1, Math.floor(Rules.derive(cc).tau))));
			Rules.addMerit(cc, r);
			s.sealAt = WorldData.year(q.level().getServer());
			data(q).touch();
			ServerLogic.say(q, "The chains brighten. Contribution +" + Math.round(r) + ".");
		});
		t.opt("Break the seal", "What is below will come up. Only the sect leader may decide this.", c.rank == Data.RANK_LEADER, q -> {
			String why = Gates.spar(q, "myriadthunder:abyssal_devil_lord", "", "The Sealed Demon King", 1.5, 240, null, () -> {
				s.sealBroken = true;
				data(q).touch();
				ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[5], 3));
				ServerLogic.celebrate(q, "The demon king is slain", "The abyss is quiet");
			}, () -> ServerLogic.say(q, "The chains snap shut again. The thing below laughs."));
			if (why != null) note(q, "The sealed abyss", why);
		});
		show(p, t);
	}

	/* ------------------------------------------------------------------ the array, zones and trespass */

	public static void tick(MinecraftServer server) {
		WorldData wd = WorldData.peek();
		if (wd == null || !wd.placed) return;
		int tc = server.getTickCount();
		if (tc % 10 == 4) for (ServerPlayer p : ServerLogic.players(server)) if (People.overworld(p) && !p.isSpectator()) watch(p, wd);
		if (tc % 1200 == 77) terms(server, wd);
		SectGuide.tick(server);
	}

	static void bar(ServerPlayer p, String s, ChatFormatting f) { p.sendOverlayMessage(Component.literal(s).withStyle(f)); }

	static void watch(ServerPlayer p, WorldData wd) {
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { mortal(p, wd, c); return; }
		ServerLogic.Live L = ServerLogic.live(p);
		BlockPos bp = p.blockPosition();
		WorldData.Site at = wd.siteAt(bp.getX(), bp.getZ()), s = root(wd, at);
		if (s == null) { L.okX = p.getX(); L.okY = p.getY(); L.okZ = p.getZ(); L.okSet = true; L.wasWalled = false; L.lastSite = null; L.palace = 0; SectGuide.away(L); return; }
		Rules.D d = Rules.derive(c);
		if (!s.id.equals(L.lastSite)) {
			L.lastSite = s.id;
			Data.Sect S = s.sect == null ? null : Data.sect(s.sect);
			boolean seen = S == null || !S.hidden() || Rules.sectVisible(c, d, S) || S.id().equals(c.sect);
			bar(p, seen ? s.name : "A silent place", ChatFormatting.GOLD);
			if (S != null && seen && s.kind.equals("sect") && !c.known.contains(S.id())) c.known.add(S.id());
			if (S != null && s.kind.equals("sect")) { long ban = SectLaw.banLeft(p, c, S.id()); if (ban > 0) ServerLogic.say(p, Lang.k(Lang.NS + "law.banned", ban)); }
			Journal.found(c, s);
		}
		// 2.5.1.1: a named house's compound inside a town greets the player by name (the town itself has already)
		if (at != null && at != s && at.house != null) {
			if (!at.id.equals(L.lastHouse)) { L.lastHouse = at.id; bar(p, at.name, ChatFormatting.YELLOW); }
		} else L.lastHouse = null;
		if (s.kind.equals("sect")) {
			Data.Sect S0 = s.sect == null ? null : Data.sect(s.sect);
			SectGuide.court(p, L, s, S0 == null || !S0.hidden() || Rules.sectVisible(c, d, S0) || S0.id().equals(c.sect));
		}
		String stop = null;
		boolean walled = false;
		if (s.kind.equals("sect")) {
			Data.Sect S = Data.sect(s.sect);
			boolean member = S.id().equals(c.sect);
			// one code path for 2.0.0 sects and plot sects (Fable's Sites answers both)
			walled = Sites.walled(s, bp.getX(), bp.getZ());
			WorldData.Zone zn = s.zoneAt(bp.getX(), bp.getY(), bp.getZ());
			int need = zn == null ? -1 : zn.minRank;
			boolean over = d.tau >= strongest(s) + 1 || p.isCreative() || p.isSpectator();
			WorldData.Zone cliff = s.zone("cliff");
			if (member && c.chained > 0 && cliff != null) {
				if (zn != cliff) { p.connection.teleport(cliff.cx() + 0.5, cliff.y0 + 1, cliff.cz() + 0.5, p.getYRot(), p.getXRot()); bar(p, "You are chained to the punishment cliff for " + (int) Math.ceil(c.chained) + " s", ChatFormatting.RED); }
				return;
			}
			if (!over) {
				if (!member) {
					// 2.4.14: an allied sect's members may walk the outer court and its market, and so may a spy in its robe
					boolean ally = SectRelations.allied(S.id(), c.sect) || SectSpies.watch(p, c, s, zn);
					// 2.4.27: an orthodox sect's guards eye the demonic path
					boolean wary = Traits.demonic(c) && Sects.kind(S.id()) == Sects.Kind.OPEN && !ally;
					if (wary && !s.id.equals(L.waryAt)) { L.waryAt = s.id; bar(p, Lang.plain(Lang.k(TraitText.P + "wary.enter", S.name())), ChatFormatting.DARK_RED); }
				}
				// 2.4.55: the one rule (Access.mayPass), then the wall, which is crossed only at a gate
				if (!L.okSet) L.wasWalled = walled;   // the first look after a login: where they are is where they were (Fable 80)
				stop = Access.mayPass(p, c, d, s, zn, walled);
				if (stop == null && !member && walled && !L.wasWalled && !Sites.gateAt(s, bp.getX(), bp.getZ())) stop = "The sect's array throws you back from the wall. Enter by a gate.";
			}
			if (member) SectResources.watch(p, c, s, zn);   // 2.4.15: mending the vein
			if (member) SectDuty.watch(p, c, s, zn);   // 2.4.56: the duty roster
			else EntryFlow.watch(p, c, s, zn, false);   // 2.4.54: the menial work of a poor reading
			Storylines.place(p, c, s, zn);   // 2.4.37: a clue in the right place
			if (member && stop == null) {
				// 2.4.36: a member strong enough to walk past the array still breaks the rule if seen; chests not theirs
				boolean fb;
				if (zn != null && zn.name.startsWith("court")) { Roster.Member owner = courtOwner(s, zn); fb = owner != null && !Halls.mayEnterCourt(c, S.id(), owner.id, false); }
				else fb = need > c.rank && !SectResources.mayEnter(c, zn);
				SectLaw.watch(p, c, s, zn, fb && over);
			}
			if (zn == cliff && cliff != null && p.level().getGameTime() % 200 < 10) {
				// the wind on the cliff scours the flesh and steadies the heart
				if (p.getHealth() > 6) p.hurtServer((ServerLevel) p.level(), p.damageSources().freeze(), 2);
				c.cliffWill = Math.min(1000, c.cliffWill + 1);
				c.insight += Rules.insRate(c, d, true) * 40;
				bar(p, "The wind cuts. You endure. (Insight grows)", ChatFormatting.AQUA);
			}
			if (!member && (hostile(c, S) || s.anger > 0) && !S.id().equals(SectSpies.disguised(p))) rouse(p, s, Data.RANK_INNER, 24);
		} else if (s.kind.equals("camp")) {
			Data.Sect S = Data.sect(s.sect);
			if (!S.id().equals(c.sect)) EntryFlow.watch(p, c, s, s.zoneAt(bp.getX(), bp.getY(), bp.getZ()), false);   // 2.4.59: a poor reading's work, at the great camp
			if (hostile(c, S) && d.tau < strongest(s) + 2) { if (L.palace++ == 0) bar(p, "The camp of the " + S.name() + " draws steel!", ChatFormatting.RED); rouse(p, s, 0, 24); }
		} else if (s.kind.equals("capital")) {
			WorldData.Zone zn = s.zoneAt(bp.getX(), bp.getY(), bp.getZ());
			boolean inPalace = zn != null && (zn.name.equals("palace") || zn.name.equals("treasury") || zn.name.equals("armoury") || zn.name.equals("palacewing0"));   // 2.5.1.7: House Xuan's wing (D-X6)
			if (inPalace && d.tau < guardStrongest(s) + 1) {
				if (L.palace == 0) bar(p, "Halt! The palace is forbidden ground. Leave at once.", ChatFormatting.RED);
				if (++L.palace > 10) rouse(p, s, 0, 40);
			} else L.palace = 0;
		}
		keep(p, L, c, d, s, stop, walled);
	}

	/**
	 * 2.4.59 polish: one who has never begun (a vanilla player) is a stranger to a sect like any other, kept out by the
	 * same one rule and shown out the same way; before, the grounds ignored them, so they could climb the wall and, being
	 * where they might not be, open every door to the treasury.
	 */
	static void mortal(ServerPlayer p, WorldData wd, Cultivator c) {
		ServerLogic.Live L = ServerLogic.live(p);
		BlockPos bp = p.blockPosition();
		WorldData.Site s = root(wd, wd.siteAt(bp.getX(), bp.getZ()));
		if (s == null || !s.kind.equals("sect") || p.isCreative() || p.isSpectator()) { L.okX = p.getX(); L.okY = p.getY(); L.okZ = p.getZ(); L.okSet = true; L.wasWalled = false; return; }
		Rules.D d = Rules.derive(c);
		boolean walled = Sites.walled(s, bp.getX(), bp.getZ());
		if (!L.okSet) L.wasWalled = walled;
		String stop = Access.mayPass(p, c, d, s, s.zoneAt(bp.getX(), bp.getY(), bp.getZ()), walled);
		if (stop == null && walled && !L.wasWalled && !Sites.gateAt(s, bp.getX(), bp.getZ())) stop = "x";
		if (stop != null) stop = Lang.plain(Lang.k(Lang.NS + "access.mortal", Data.sect(s.sect).name()));
		keep(p, L, c, d, s, stop, walled);
	}

	/** Turned back, shown out, or the place kept as one they may stand in. */
	static void keep(ServerPlayer p, ServerLogic.Live L, Cultivator c, Rules.D d, WorldData.Site s, String stop, boolean walled) {
		// 2.4.55: turned back only onto a place just behind them that is still open to them; never pushed back into a
		// place they may no longer be (demoted, a token spent, a world loaded inside, a carriage set down): shown out instead.
		// Fable 80 A: ok is kept only with footing (the air over a closed court is allowed, and a fall from it would bounce
		// for ever), three push-backs running to the same ok go to the escort, and every push-back clears the fall.
		boolean back = stop != null && L.okSet && L.bounces < 3 && p.distanceToSqr(L.okX, L.okY, L.okZ) < 12 * 12
			&& Access.mayPassAt(p, c, d, s, (int) Math.floor(L.okX), (int) Math.floor(L.okY), (int) Math.floor(L.okZ)) == null;
		if (back) {
			p.connection.teleport(L.okX, L.okY, L.okZ, p.getYRot(), p.getXRot());
			p.setDeltaMovement(Vec3.ZERO);
			p.resetFallDistance();
			bar(p, stop, ChatFormatting.LIGHT_PURPLE);
			L.bounces++;
			L.escort = 0;
		} else if (stop != null && !p.isPassenger()) Access.escort(p, L, s, stop);
		else if (stop == null) {
			L.escort = 0;
			if (p.onGround() || p.isInWater() || p.onClimbable() || p.isPassenger()) {
				if (L.okSet && p.distanceToSqr(L.okX, L.okY, L.okZ) > 0.25) L.bounces = 0;
				L.okX = p.getX(); L.okY = p.getY(); L.okZ = p.getZ(); L.okSet = true; L.wasWalled = walled;
			}
		}
	}

	/** The elder whose home stands in this reception court, or null. */
	static Roster.Member courtOwner(WorldData.Site s, WorldData.Zone zn) {
		for (Roster.Member m : s.roster) if (!m.dead && m.rank >= Data.RANK_ELDER && zn.inside(m.hx, Math.max(zn.y0, Math.min(zn.y1, m.hy)), m.hz)) return m;
		return null;
	}

	/** The people of a place turn on someone. minRank: only those at or above this sect rank join in (0: everyone armed). */
	/** Who takes up arms: sect members of at least minRank, everyone in a camp, and guards and captains elsewhere. */
	public static boolean fights(WorldData.Site s, Roster.Member m, int minRank) {
		return s.kind.equals("sect") ? m.rank >= minRank : s.kind.equals("camp") || m.role.contains("guard") || m.role.equals("captain");
	}

	static void rouse(ServerPlayer p, WorldData.Site s, int minRank, double range) {
		for (Roster.Member m : s.roster) {
			if (m.dead || !fights(s, m, minRank)) continue;
			Npc n = People.bodyOf(s, m);
			if (n != null && n.getTarget() == null && n.distanceToSqr(p) < range * range) n.setTarget(p);
		}
	}

	/** A sect's beasts leave its own people alone, and strangers too unless they have made an enemy of the sect. */
	public static boolean beastMayTarget(LivingEntity beast, LivingEntity target) {
		if (!(target instanceof ServerPlayer p)) return false;
		WorldData wd = WorldData.peek();
		if (wd == null) return false;
		WorldData.Site s = wd.siteAt(beast.blockPosition().getX(), beast.blockPosition().getZ());
		if (s == null || s.sect == null) return false;
		Cultivator c = ServerLogic.get(p);
		return !s.sect.equals(c.sect) && c.rep.getOrDefault(s.sect, 0.0) <= -20;
	}

	/** A member struck one of their own: the punishment cliff. */
	public static void offence(ServerPlayer p, Npc n) {
		WorldData.Site s = People.siteOf(n);
		Cultivator c = ServerLogic.get(p);
		if (s == null || !s.kind.equals("sect") || !s.sect.equals(c.sect) || c.chained > 0 || c.rank >= Data.RANK_ELDER) return;
		// 2.4.36: one fight, one offence on the record (the ladder in core/Discipline)
		ServerLogic.Live L = ServerLogic.live(p);
		long now = p.level().getGameTime();
		if (now - L.strikeAt < 400) return;
		L.strikeAt = now;
		SectLaw.offend(p, s, com.myriadthunder.core.Discipline.Offence.STRIKE, null);
	}

	public static boolean mayBreak(ServerPlayer p, BlockPos pos) {
		if (SECT_BUILD) return SectBuild.mayBreak(p, pos);
		WorldData wd = WorldData.peek();
		if (wd == null || !People.overworld(p) || p.isCreative()) return true;
		WorldData.Site s = root(wd, wd.siteAt(pos.getX(), pos.getZ()));
		if (s == null || !s.kind.equals("sect")) return true;
		Cultivator c = ServerLogic.get(p);
		if (s.sect.equals(c.sect) && c.rank >= Data.RANK_ELDER) return true;
		if (c.created && Rules.derive(c).tau >= strongest(s) + 1) return true;
		bar(p, s.sect.equals(c.sect) ? "Only an elder may alter the sect's grounds." : "The sect's formation guards its stones.", ChatFormatting.LIGHT_PURPLE);
		return false;
	}

	/** A sect leader serves a hundred years, then withdraws as an ancestor; a player who has stepped down or left frees the seat. */
	static void terms(MinecraftServer server, WorldData wd) {
		double year = WorldData.year(server);
		for (WorldData.Site s : wd.sites) {
			if (!s.kind.equals("sect")) continue;
			if (s.anger > 0) s.anger = Math.max(0, s.anger - 60);
			if (s.leaderPlayer != null) {
				ServerPlayer lp = null;
				try { lp = server.getPlayerList().getPlayer(java.util.UUID.fromString(s.leaderPlayer)); } catch (IllegalArgumentException ignored) {}
				if (lp == null) continue;
				Cultivator c = ServerLogic.get(lp);
				if (!s.sect.equals(c.sect) || c.rank != Data.RANK_LEADER) People.succession(server, wd, s, "The seat of the " + s.name + " stands empty.");
				continue;
			}
			Roster.Member lead = Roster.leader(s.roster);
			if (lead == null) { People.succession(server, wd, s, "The seat of the " + s.name + " stands empty."); continue; }
			if (year - lead.since >= Data.LEADER_TERM) {
				lead.rank = Data.RANK_ANCESTOR; lead.role = "ancestor"; lead.hasPost = false;
				People.refresh(s, lead);
				People.succession(server, wd, s, lead.name + " has led the " + s.name + " for a hundred years and withdraws as an ancestor.");
			}
		}
	}

	public static void left(ServerPlayer p, Cultivator c) {}

	/** The library is wherever the scripture shelves of your own sect stand. */
	public static boolean inLibrary(ServerPlayer p, Cultivator c) {
		if (c.sect == null || !People.overworld(p)) return false;
		WorldData wd = data(p);
		BlockPos bp = p.blockPosition();
		WorldData.Site s = wd.siteAt(bp.getX(), bp.getZ());
		if (s == null || !s.kind.equals("sect") || !s.sect.equals(c.sect)) return false;
		WorldData.Zone zn = s.zoneAt(bp.getX(), bp.getY(), bp.getZ());
		return zn != null && zn.name.startsWith("library");
	}

	/* ------------------------------------------------------------------ what the screens show */

	public static void fillView(ServerPlayer p, Cultivator c, Rules.D d, View v, boolean full) {
		WorldData wd = WorldData.peek();
		if (wd == null || !wd.placed) return;
		boolean over = People.overworld(p);
		Data.Sect mine = Data.sect(c.sect);
		if (mine != null) {
			int nx = Rules.nextRank(c);
			v.nextRank = nx < 0 ? null : Data.RANKS[nx].name();
			v.promoteWhy = Rules.canPromote(c, d);
			v.promoteDuel = Rules.promotionDuel(c);
			if (c.mission != null) {
				Data.MissionKind k = Data.mission(c.mission.kind);
				v.missionText = k == null ? Missions.line(p, c) : k.name() + ": " + c.mission.have + " of " + c.mission.need + ". " + k.text();
				v.missionDone = Rules.missionDone(c);
			}
			WorldData.Site home = Sites.homeOf(wd, c.sect);
			if (home != null && over) { v.sectWhere = WorldData.direction(p.getX(), p.getZ(), home.x, home.z); v.inSect = home.covers(p.getBlockX(), p.getBlockZ()); }
			v.inLibrary = inLibrary(p, c);
			v.relations = SectRelations.lines(c.sect);
			v.resources = SectResources.lines(c.sect);
			if ("bagua".equals(c.sect)) { // Divination: the next encounter before it comes
				DirectorCore.Marker next = Director.pending(p);
				v.divination = next == null ? Lang.k(Lang.NS + "sig.divine.none") : Lang.k(Lang.NS + "sig.divine.next", Lang.k(Lang.NS + "encounter." + next.kind.toLowerCase()));
			}
		}
		if (!full) return;
		for (Data.Sect S : Data.ALL_SECTS) {
			View.SectV sv = new View.SectV();
			com.myriadthunder.core.Sects.Sig sig = com.myriadthunder.core.Sects.of(S.id());
			if (sig != null) {
				String mk = com.myriadthunder.core.Sects.mechKey(S.id());
				sv.mech = Lang.k(Lang.NS + "sig.mech.line", Lang.k(mk), Lang.k(mk + ".text"));
				sv.sig = Lang.k(Lang.NS + "sig.about", Lang.k(Lang.NS + "method.sig_" + S.id()), Lang.k(Lang.NS + "ability.sig_" + S.id()), Lang.k(sig.treasureKey()));
				sv.entry = com.myriadthunder.core.Sects.entryWhy(c, S);
			}
			sv.id = S.id(); sv.name = S.name(); sv.han = S.han();
			sv.perks = String.join(". ", S.perks());
			sv.visible = Rules.sectVisible(c, d, S);
			sv.joined = S.id().equals(c.sect);
			sv.why = S.why();
			com.myriadthunder.core.Sects.Kind kd = com.myriadthunder.core.Sects.kind(S.id());
			sv.known = sv.joined || c.known.contains(S.id()) || kd != com.myriadthunder.core.Sects.Kind.LEGACY; // the eighteen are common knowledge; the legacy dojo once met
			sv.kind = kd.id() + " " + (S.body() ? "body cultivation sect" : "qi cultivation sect");
			sv.test = Rules.testText(S);
			WorldData.Site site = Sites.homeOf(wd, S.id());
			if (site != null && sv.known && sv.visible && over) sv.where = WorldData.direction(p.getX(), p.getZ(), site.x, site.z);
			v.sects.add(sv);
		}
		if (over) {
			WorldData.Site cap = wd.nearest("capital", p.getX(), p.getZ()), city = wd.nearest("city", p.getX(), p.getZ());
			if (city != null) v.places.add(city.name + ": " + WorldData.direction(p.getX(), p.getZ(), city.x, city.z));
			if (cap != null) v.places.add(cap.name + ": " + WorldData.direction(p.getX(), p.getZ(), cap.x, cap.z));
		}
	}
}
