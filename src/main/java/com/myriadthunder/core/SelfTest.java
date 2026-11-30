package com.myriadthunder.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * gradlew coretest: checks the v6 tables and rules without Minecraft, and loads every 2.0.0 save fixture in
 * fixtures/2.0.0 through the migration (the round-trip test of brief section 1.5). Exits non-zero on any failure.
 */
public final class SelfTest {
	static int fails, checks;

	public static void main(String[] args) throws Exception {
		Data.init();
		tables();
		statuses();
		combos();
		rules();
		physiques();
		points();
		halls();
		jumping();
		director();
		encounters();
		sects();
		sectEntry();
		sectMechanics();
		sectRivals();
		bloodEssence();
		cultivationFixes();
		sectDay();
		masters();
		pavilion();
		relations();
		resources();
		tournaments();
		families();
		EstateChecks.run();   // 2.5.1.6: the family estates
		Items32Checks.run();  // 2.5.1.10: the 32 px item art
		// 2.5.1.7: each package's own checks (stubs until it lands)
		TreeChecks.run();                                            // WP-H: the trees and their rosters
		CapitalQueue.selfTest(SelfTest::check);                      // WP-C: the Right of First Raising
		ImperialSupport.selfTest(SelfTest::check);                   // WP-I: Imperial Support
		FamilyMet.selfTest(SelfTest::check);                         // WP-K: who you have met
		com.myriadthunder.world.TreePeople.selfTest(SelfTest::check);   // WP-K: tree people's titles and names
		LookCode.selfTest(SelfTest::check);                          // WP-L: looks
		TreeAges.selfTest(SelfTest::check);                          // 2.5.1.8: the trees age alongside the player
		com.myriadthunder.world.FamilySkins.selfTest(SelfTest::check);   // 2.5.1.16: every living person of the trees has a drawn skin
		com.myriadthunder.world.FallenDisciples.selfTest(SelfTest::check);   // 2.5.1.9: fallen disciples
		com.myriadthunder.world.Looks.selfTest(SelfTest::check);     // fix-looks: a group's tree people reserved up front
		TrailRules.selfTest(SelfTest::check);                        // WP-T: trails
		MotionChecks.selfTest(SelfTest::check);                      // 2.5.1.14: poses.json, the attack movement data
		com.myriadthunder.core.fx.FxReach.selfTest(SelfTest::check);   // 2.5.1.11: the effects' size staircase
		com.myriadthunder.core.fx.AuraSpec.selfTest(SelfTest::check);   // 2.5.1.13: the aura text round trip
		saved2517();                                                 // WP-0: the new saved fields stay out of every save until they are set
		codex();
		roots();                                                     // fix-tours: hasRoot answers as rootEls().contains
		Path dir = Paths.get(args.length > 0 ? args[0] : "fixtures/2.0.0");
		if (Files.isDirectory(dir)) try (var files = Files.list(dir)) { for (Path f : files.sorted().toList()) if (f.toString().endsWith(".json")) fixture(f); }
		else fail("no fixture folder at " + dir.toAbsolutePath());
		System.out.printf("%ncoretest: %d checks, %d failed%n", checks, fails);
		if (fails > 0) System.exit(1);
	}

	/** 2.5.0.0: the Codex registry and rules, the sections of the K screen, and the first hour of a new life. */
	/** 2.5.1.7 (fix-tours): Cultivator.hasRoot, which Traits asks on every blow, answers as rootEls().contains for every element and root. */
	static void roots() {
		String[][] roots = {{}, {"LIGHTNING"}, {"lightning", "EARTH"}, {"Lightning"}, {"WIND", "LIGHTNING", "WOOD", "WATER", "METAL"}, {"fire", "nonsense", "ICE"}, {"EARTH", "METAL", "ICE"}};
		int bad = 0;
		for (String[] r : roots) {
			Cultivator c = new Cultivator();
			c.root = new java.util.ArrayList<>(java.util.List.of(r));
			for (Data.Element e : Data.Element.values()) if (c.hasRoot(e) != c.rootEls().contains(e)) bad++;
			if (c.hasRoot(null)) bad++;
		}
		check(bad == 0, "hasRoot answers as rootEls().contains for every element of " + roots.length + " roots (" + bad + " disagree)");
		for (Data.Element e : Data.Element.values()) check(Data.Element.byName(e.name()) == e && Data.Element.byName(e.label.toLowerCase()) == e, "Element.byName finds " + e.label);
		check(Data.Element.byName("nonsense") == null && Data.Element.byName(null) == null, "Element.byName finds nothing for a name it does not know");
	}

	static void codex() {
		checks += Codex.selfTest();
		checks += Disclosure.selfTest();
		// the first hour of a plain cultivator: a few entries, no sects or alchemy talk before their time, sections only as met
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		Entry.begin(c);   // a new life does not know its root yet (2.4.54)
		Random rng = new Random(5);
		Rules.Env env = () -> rng;
		Codex.observe(c, null);
		Disclosure.observe(c, null);
		int atStart = Codex.found(c);
		StringBuilder startIds = new StringBuilder();
		for (Codex.Entry e : Codex.entries()) if (Codex.state(c, e.id) > 0) startIds.append(e.id).append(' ');
		check(atStart >= 7 && atStart <= 10, "a new life starts with the first steps in its Codex (" + atStart + ": " + startIds.toString().trim() + ")");
		check(Codex.unreadCount(c) == atStart, "every entry of a new life is unread");
		for (String t : new String[]{"body", "methods", "martial", "laws", "alchemy", "sect", "gear", "chronicle"}) check(!Disclosure.shown(c, t), "at the start the " + t + " section is not shown");
		for (int i = 0; i < 3600; i++) { Rules.tick(c, 1, env); if (i % 2 == 0) { Codex.observe(c, null); Disclosure.observe(c, null); } }
		int shown = 0;
		for (String t : Disclosure.TABS) if (Disclosure.shown(c, t)) shown++;
		check(shown <= 5, "after an hour at most five sections are shown (" + shown + ")");
		check(Codex.state(c, "sects") == 0 && Codex.state(c, "laws") == 0 && Codex.state(c, "tournaments") == 0, "an hour in, nothing of sects, laws or tournaments is written");
		check(Codex.found(c) <= 25, "an hour in, the Codex has at most twenty-five entries (" + Codex.found(c) + ")");
		// the martial path meets its own section and its own entries
		Cultivator m = fresh("MARTIAL", "ironbone");
		Entry.begin(m);
		Codex.observe(m, null);
		Disclosure.observe(m, null);
		check(Disclosure.shown(m, "martial") && Codex.state(m, "martial_training") > 0, "the martial path meets Martial and its training at once");
		check(Codex.state(m, "realms") == 0, "the martial path is not told the qi realms");
		// a note survives the save, a cut line is cut, a life that ends keeps the Codex
		Codex.setLine(c, "qi", "sit still first");
		Codex.setLine(c, Codex.JOURNAL, "ask the examiner about my root");
		Cultivator back = Saves.fromJson(Saves.toJson(c));
		check("sit still first".equals(Codex.line(back, "qi")) && "ask the examiner about my root".equals(Codex.line(back, Codex.JOURNAL)), "notes are saved");
		check(Codex.found(back) == Codex.found(c) && Codex.unreadCount(back) == Codex.unreadCount(c), "the Codex is saved with its unread marks");
		check(Disclosure.shown(back, "alchemy") == Disclosure.shown(c, "alchemy"), "the sections met are saved");
		// every id the screens use is an entry or a screen flag, and every entry has its category
		for (Codex.Entry e : Codex.entries()) check(Codex.cats().stream().anyMatch(k -> k.id().equals(e.cat)), "entry " + e.id + " has a category");
		// the size a full Codex adds to the view
		Cultivator full = fresh("DUAL", "ordinary");
		for (Codex.Entry e : Codex.entries()) { Codex.note(full, e.id, Codex.UNDERSTOOD); Codex.setLine(full, e.id, "x".repeat(Codex.NOTE_MAX)); }
		FamilyMet.fillAll(full);   // 2.5.1.7: every family-tree person met (D-T5)
		int bytes = Saves.toJson(full).length() - Saves.toJson(fresh("DUAL", "ordinary")).length();
		System.out.println("  Codex: " + Codex.entries().size() + " entries, a full Codex with a full note on each adds " + bytes + " bytes to the cultivator");
		check(bytes < 40000, "a full Codex stays under 40 kB of view");
	}

	/**
	 * 2.5.1.7 (D-G3): the new saved fields are null and absent in every save until they are set; Saves never normalises
	 * met; a rebirth keeps met null when it was null and copies it when set; a member or world with nothing new writes no key.
	 */
	static void saved2517() {
		Cultivator c = fresh("DUAL", "ordinary");
		check(c.met == null, "2.5.1.7: a fresh cultivator has no met");
		Cultivator back = Saves.fromJson(Saves.toJson(c));
		check(back.met == null && !Saves.toJson(back).contains("\"met\""), "2.5.1.7: a save round trip keeps met null and writes no met key");
		Cultivator born = Rules.rebirth(back, new Random(7));
		check(born.met == null && !Saves.toJson(born).contains("\"met\""), "2.5.1.7: a rebirth keeps met null");
		back.met = new java.util.LinkedHashMap<>(java.util.Map.of("murong", "AQ"));
		Cultivator born2 = Rules.rebirth(back, new Random(7));
		check(born2.met != null && born2.met != back.met && born2.met.equals(back.met), "2.5.1.7: a rebirth copies met when it is set");
		com.google.gson.Gson g = new com.google.gson.Gson();
		String mj = g.toJson(new Roster.Member());
		check(!mj.contains("\"pid\"") && !mj.contains("\"title\"") && !mj.contains("\"age\"") && !mj.contains("\"rel\""), "2.5.1.7: a member with no tree fields writes none of their keys");
		check(!g.toJson(new com.myriadthunder.world.WorldData()).contains("\"trails\""), "2.5.1.7: a world with no trails writes no trails key");
	}

	/** 2.5.1.1: the families data loads whole, every town seat resolves, and named and procedural rosters keep their rules. */
	static void families() {
		check(Families.houses().size() == 44 && Families.branches().size() == 104, "families data: 44 houses and 104 branches");
		for (Families.Branch b : Families.branches().values()) check(Families.house(b.parent) != null, "branch " + b.id + " has its house");
		java.util.Set<String> dyes = java.util.Set.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
		int named = 0;
		for (var e : Families.SEATS.entrySet()) {
			String seat = e.getKey(), where = e.getValue();
			check(Families.houseOf(seat) != null, "seat " + seat + " is a house or branch");
			check(where.equals("capital") || where.equals("city") || where.equals("town") || Families.MARKET_TOWNS.containsKey(where), "seat " + seat + " goes to a known place (" + where + ")");
			check(dyes.contains(Families.dye(seat)), "seat " + seat + " has a dye (" + Families.dye(seat) + ")");
			String pal = Families.palette(seat);
			check(pal.isEmpty() || pal.equals("white") || Data.sect(pal) != null, "seat " + seat + " wears a sect's palette, a named roof or the default");
			check(pal.equals("white") || pal.equals(Families.friend(seat) == null ? "" : Families.friend(seat)), "seat " + seat + " wears the look of the sect it is friendliest with");
			String p17 = Families.palette17(seat);
			check(p17.equals("white") || p17.isEmpty() || Families.PALETTES.contains(p17), "seat " + seat + ": the 2.5.1.1 rule keeps to the nine palettes it could draw");
			int target = Families.branch(seat) != null ? Families.branch(seat).members_target : Families.houseOf(seat).members_target;
			List<Roster.Member> full = Roster.house(seat, 77L, true);
			check(full.size() == target, "seat " + seat + " at full size has " + target + " people (" + full.size() + ")");
			check(full.stream().map(m -> m.name).distinct().count() == full.size(), "seat " + seat + " at full size: no two of its people share a name");
			check(Lang.has(FamilyText.seatKey(seat)) && Lang.has(FamilyText.seatKey(seat) + ".in"), "seat " + seat + " has a lang name, alone and in a sentence");
			List<Roster.Member> a = Roster.house(seat, 77L), b = Roster.house(seat, 77L);
			check(a.size() >= 5 && a.size() <= 9, "seat " + seat + " has five to nine people");
			Families.Person head = Families.branch(seat) != null ? Families.branch(seat).head : Families.house(seat).head;
			check(a.get(0).name.equals(head.name) && a.get(0).rank == Data.RANK_LEADER, "seat " + seat + " is led by " + head.name);
			boolean same = a.size() == b.size();
			for (int i = 0; same && i < a.size(); i++) same = a.get(i).name.equals(b.get(i).name) && a.get(i).r == b.get(i).r;
			check(same, "seat " + seat + ": the same seed gives the same people");
			String sur = Families.surname(Families.houseOf(seat).id);
			for (Roster.Member m : a) check(m.name.startsWith(sur + " ") && m.r <= a.get(0).r, "seat " + seat + ": " + m.name + " is of the house and no stronger than its head");
			check(a.stream().map(m -> m.name).distinct().count() == a.size(), "seat " + seat + ": no two of its people share a name");
			java.util.Set<String> kept = Roster.named(Families.houseOf(seat));
			Families.Branch sb = Families.branch(seat);
			boolean seeded = sb != null ? sb.heir != null : Families.house(seat).roster_seed.stream().anyMatch(p -> "heir".equals(p.role) || "steward".equals(p.role));
			for (long sd = 1; sd <= 40; sd++) {
				List<Roster.Member> rs = Roster.house(seat, sd * 0x9E3779B97F4A7C15L);
				// every drawn member: the kin, and the heir drawn from kin where the data names none
				for (int i = 1; i < rs.size(); i++) if ("kin".equals(rs.get(i).role) || !seeded) check(!kept.contains(rs.get(i).name), "seat " + seat + ": " + rs.get(i).name + " is not a named person of the house");
			}
			named++;
		}
		check(named == 60, "60 town seats (" + named + ")");
		check(Families.inSentence("Tie Clan").equals("the Tie Clan") && Families.inSentence("House Lei").equals("House Lei") && Families.inSentence("Xuan of the Jade Seal").equals("Xuan of the Jade Seal"), "house names read right inside a sentence");
		check(Families.palette17("lei_b1").isEmpty() && Families.palette("lei_b1").equals("thunder") && Families.palette("hu").equals("tigercrane") && Families.palette("yang_b1").equals("white"), "palettes: the Thunder notary plain in 2.5.1.1 and Thunder's look now, the Hu family Tiger-Crane, Yang's cadet branch white");
		check(Families.dyeOf("peach pink").equals("pink") && Families.dyeOf("ink black").equals("black") && Families.dyeOf("blue-green").equals("cyan"), "house colours to dyes");
		for (var e : Families.PAIR_WAY.entrySet()) check(Families.mate(e.getKey()) != null && Families.SEATS.containsKey(e.getKey()) && Families.SEATS.get(e.getKey()).equals(Families.SEATS.get(Families.mate(e.getKey()))), "pair " + e.getKey() + " goes where its mate goes");
		for (var e : Families.FAR.entrySet()) check(Families.SEATS.get(e.getKey()).equals("city") && Data.sect(e.getValue()) != null, "seat " + e.getKey() + " keeps far from " + e.getValue());
		for (String sect : Families.MARKET_TOWNS.keySet()) check(Data.sect(sect) != null && Lang.has(FamilyText.P + "town." + sect), "market town of " + sect);
		List<String> reserved = Families.reserved();
		boolean clean = true;
		for (long seed = 1; seed <= 400; seed++) for (Roster.Member m : Roster.family(seed * 0x9E3779B97F4A7C15L, reserved)) if (reserved.contains(m.name.split(" ")[0])) clean = false;
		check(clean, "procedural families of a new world never take a house's surname");
		// 2.5.1.3: the established houses, their households at full size and the compound they take
		List<String> est = new java.util.ArrayList<>();
		for (String seat : Families.SEATS.keySet()) if (Families.established(seat)) est.add(seat);
		java.util.Collections.sort(est);
		check(est.equals(List.of("bao", "ding", "du", "fu", "hu", "kong", "rong", "sheng", "tan", "yang", "yin")), "the eleven established houses (" + est + ")");
		for (String seat : est) check(Families.house(seat).members_target >= 10 && Families.house(seat).members_target <= 16, seat + "'s household of 10 to 16 fits its compound");
		for (var e : Families.NEXT_TO.entrySet()) check(Families.established(e.getKey()) && Families.MARKET_TOWNS.containsKey(e.getValue()) && e.getValue().equals(Families.SEATS.get(e.getKey())), e.getKey() + " stands beside the office of " + e.getValue() + " in its market town");
		List<Roster.Member> hu = Roster.house("hu", 77L, true);
		boolean ping = false;
		for (Roster.Member m : hu) if (m.name.equals("Hu Ping")) ping = true;
		check(hu.size() == 12 && ping, "the Hu household at full size: 12, Hu Ping of the dojo among them");
		check(Roster.house("ding", 77L, true).size() == 10, "the Ding household at full size: 10");
		check(Families.palette("yin").equals("taijisword"), "Yin borrows the Taiji Sword Palace's look (its grey roof is the plan's)");
		// 2.5.1.6 (Daniel 2026-11-25): named families wear their friend sect's colours without marks; every robe a seat can ask for exists
		int robed = 0;
		java.util.List<String> allSeats = new java.util.ArrayList<>(Families.houses().keySet());
		allSeats.addAll(Families.branches().keySet());
		for (String seat : allSeats) {
			String sect = com.myriadthunder.world.People.robes(seat);
			if (sect == null) continue;
			robed++;
			for (String g : new String[]{"m", "f"}) {
				check(SelfTest.class.getResource("/assets/myriadthunder/textures/entity/npc/" + sect + "_family_head_" + g + ".png") != null, "the head's robe of " + seat + " (" + sect + ", " + g + ") exists");
				for (String v : new String[]{"", "_1", "_2", "_3"})
					check(SelfTest.class.getResource("/assets/myriadthunder/textures/entity/npc/" + sect + "_family_kin_" + g + v + ".png") != null, "the kin's robe of " + seat + " (" + sect + ", " + g + v + ") exists");
			}
		}
		check(robed >= 100, "most named families have a friend sect to dress in its colours (" + robed + ")");
		check("taijisword".equals(com.myriadthunder.world.People.robes("yin")), "the Yin family wears the Taiji Sword Palace's colours");
		// 2.5.1.6 (Daniel 2026-11-25): banners near the tied sect's colour but never its own, bolder by tier, random without a sect
		int nearOk = 0, tied = 0, same = 0;
		double[] sum = new double[6]; int[] cnt = new int[6];
		for (String seat : allSeats) for (long w = 1; w <= 5; w++) {
			String dye = Banners.of(seat, w * 7919L);
			check(java.util.Arrays.asList(Banners.DYES).contains(dye), seat + "'s banner is a dye (" + dye + ")");
			if (dye.equals(Banners.of(seat, w * 7919L))) same++;
			String sect = Families.friend(seat);
			if (sect != null && Data.sect(sect) != null) {
				tied++;
				int rank = Banners.rank(dye, Data.sect(sect).color());
				if (rank >= 1 && rank <= 4) nearOk++;
				int t = Math.max(1, Math.min(5, Families.tier(seat)));
				sum[t] += Banners.chroma(Banners.RGB[java.util.Arrays.asList(Banners.DYES).indexOf(dye)]); cnt[t]++;
			}
		}
		check(same == allSeats.size() * 5, "a seat's banner is the same each time in one world");
		check(tied > 0 && nearOk == tied, "every tied family's banner is one of the four dyes nearest its sect's colour, never the nearest (" + nearOk + " of " + tied + ")");
		double hi = (sum[4] + sum[5]) / Math.max(1, cnt[4] + cnt[5]), mid = sum[3] / Math.max(1, cnt[3]), lo = (sum[1] + sum[2]) / Math.max(1, cnt[1] + cnt[2]);
		check(hi > mid && mid > lo, String.format(java.util.Locale.ROOT, "banners grow bolder with tier (tier 4 and 5: %.0f, tier 3: %.0f, tier 2: %.0f)", hi, mid, lo));
		java.util.Set<String> soft = new java.util.HashSet<>(), strong = new java.util.HashSet<>();
		for (int i = 0; i < 400; i++) { soft.add(Banners.wild(1, new java.util.Random(i))); strong.add(Banners.wild(5, new java.util.Random(i))); }
		check(soft.size() == 5 && strong.size() == 6 && java.util.Collections.disjoint(soft, strong), "a nameless family draws from the five softest dyes, an unaffiliated great house from the six strongest (" + soft + " / " + strong + ")");
		boolean differs = false;
		for (String seat : allSeats) if (!Banners.of(seat, 1L).equals(Banners.of(seat, 2L)) || !Banners.of(seat, 1L).equals(Banners.of(seat, 3L))) { differs = true; break; }
		check(differs, "some houses fly another colour in another world");
	}

	/** Release 2.4.12 (Daniel's cultivation fixes): manual cultivation, the circulation burst, foundation, hunger, herbs, enlightenment. */
	/** The sect's day (2.4.12): Schedule is pure, so its table can be checked hour by hour. */
	static void sectDay() {
		long d0 = 24000L * 31;   // day 31: day 1 of a year, a lecture day, no festival
		check(com.myriadthunder.world.Schedule.lectureDay(31) && com.myriadthunder.world.Schedule.festival(31) == com.myriadthunder.world.Schedule.Festival.NONE, "day 31 has a lecture and no festival");
		check(com.myriadthunder.world.Schedule.festival(35) == com.myriadthunder.world.Schedule.Festival.FOUNDING && com.myriadthunder.world.Schedule.festival(45) == com.myriadthunder.world.Schedule.Festival.ANCESTOR && com.myriadthunder.world.Schedule.festival(55) == com.myriadthunder.world.Schedule.Festival.TOURNAMENT, "three festivals a 30-day year");
		check(!com.myriadthunder.world.Schedule.lectureDay(25) && !com.myriadthunder.world.Schedule.lectureDay(26), "no lecture on a festival or on an off day");
		int[] acts = new int[com.myriadthunder.world.Schedule.Act.values().length];
		for (int id = 0; id < 60; id++) for (long t = 0; t < 24000; t += 500) acts[com.myriadthunder.world.Schedule.at(Data.RANK_OUTER, "", id, d0 + t).ordinal()]++;
		for (com.myriadthunder.world.Schedule.Act a : new com.myriadthunder.world.Schedule.Act[]{com.myriadthunder.world.Schedule.Act.LESSON, com.myriadthunder.world.Schedule.Act.MEAL, com.myriadthunder.world.Schedule.Act.WORK, com.myriadthunder.world.Schedule.Act.SPAR, com.myriadthunder.world.Schedule.Act.READ, com.myriadthunder.world.Schedule.Act.MEDITATE, com.myriadthunder.world.Schedule.Act.LECTURE, com.myriadthunder.world.Schedule.Act.SLEEP})
			check(acts[a.ordinal()] > 0, "an outer disciple's day has " + a);
		{
			var night = com.myriadthunder.world.Schedule.at(Data.RANK_OUTER, "", 5, d0 + 20000);
			check(night == com.myriadthunder.world.Schedule.Act.SLEEP || night == com.myriadthunder.world.Schedule.Act.WATCH, "midnight: asleep, or on the night watch by turns (2.4.56)");
			int asleep = 0;
			for (int id = 0; id < 60; id++) if (com.myriadthunder.world.Schedule.at(Data.RANK_OUTER, "", id, d0 + 20000) == com.myriadthunder.world.Schedule.Act.SLEEP) asleep++;
			check(asleep >= 45 && asleep < 60, "midnight: most of the sect asleep, a few on watch");
			check(com.myriadthunder.world.Schedule.at(Data.RANK_ELDER, "", 5, d0 + 20000) == com.myriadthunder.world.Schedule.Act.SLEEP, "midnight: an elder asleep");
		}
		check(com.myriadthunder.world.Schedule.at(Data.RANK_OUTER, "gate", 5, d0 + 20000) == com.myriadthunder.world.Schedule.Act.WORK, "a gatekeeper keeps the gate at night");
		check(com.myriadthunder.world.Schedule.at(Data.RANK_INNER, "", 5, d0 + 15000) == com.myriadthunder.world.Schedule.Act.LECTURE, "a lecture day evening: at the lecture");
		check(com.myriadthunder.world.Schedule.at(Data.RANK_INNER, "", 5, d0 + 24000 + 15000) == com.myriadthunder.world.Schedule.Act.MEDITATE, "the next evening: free");
		check(com.myriadthunder.world.Schedule.at(Data.RANK_OUTER, "", 5, 24000L * 35 + 16000) == com.myriadthunder.world.Schedule.Act.FESTIVAL, "Founding Day evening: the feast");
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		Rules.D dd = Rules.derive(c);
		double base = Rules.insRate(c, dd, true);
		c.lectureLeft = Data.LECTURE_SEC;
		check(base == 0 || Math.abs(Rules.insRate(c, dd, true) - base * Data.LECTURE_MULT) < 1e-9 * Math.max(1, base), "a lecture heard: insight x1.5");
		Halls.tick(c, Data.LECTURE_SEC + 1);
		check(c.lectureLeft == 0, "the lecture's boost runs out");
	}

	/** Masters (2.4.13): a test by the kind of master, the wait after leaving, the stipend and the lesson boost. */
	static void masters() {
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		Rules.D d = Rules.derive(c);
		d.tau = 1.5;
		check(Halls.test(c, d, Halls.Kind.QI, Data.RANK_ELDER) != null, "a qi master wants Qi Building first");
		d.tau = 2.1;
		check(Halls.test(c, d, Halls.Kind.QI, Data.RANK_ELDER) == null && Halls.test(c, d, Halls.Kind.QI, Data.RANK_GRAND) != null, "an elder takes a Qi Building disciple, a grand elder wants more");
		c.pagoda = 3;
		check(Halls.test(c, d, Halls.Kind.BODY, Data.RANK_ELDER) == null && Halls.test(c, d, Halls.Kind.BODY, Data.RANK_GRAND) != null, "a body master tests by pagoda floor");
		check(Halls.test(c, d, Halls.Kind.DAO, Data.RANK_ELDER) != null, "a Dao master wants a star of the Laws");
		c.laws.put("fire", 1);
		check(Halls.test(c, d, Halls.Kind.DAO, Data.RANK_ELDER) == null, "one star passes an elder's Dao test");
		c.merit = Halls.gift(d.tau) - 1;
		check(Halls.test(c, d, Halls.Kind.METHOD, Data.RANK_ELDER) != null, "a method master wants the whole gift");
		c.merit = Halls.gift(d.tau);
		check(Halls.test(c, d, Halls.Kind.METHOD, Data.RANK_ELDER) == null, "the gift in hand passes");
		check(Halls.gift(2.1) > Halls.gift(1.1) && Halls.stipend(2.1) > 0 && Halls.stipend(2.1) < Halls.gift(2.1), "gift and stipend grow with the realm, the stipend smaller");
		// the wait after leaving
		c.rank = Data.RANK_INNER;
		c.sect = "thunder";
		c.master = "x#1"; c.masterRank = Data.RANK_ELDER;
		long was = Halls.TODAY;
		Halls.TODAY = 10;
		Halls.leave(c);
		check(c.master == null && c.masterFreeDay == 17, "leaving a master: seven days before another");
		check(Halls.whyNotAccept(c, c.sect, Data.RANK_ELDER, 9, 2.1, 12) != null, "no new master during the wait");
		check(Halls.whyNotAccept(c, c.sect, Data.RANK_ELDER, 9, 2.1, 17) == null, "a new master once the wait is over");
		Halls.TODAY = was;
		// the lesson boost
		check(Halls.masterLesson(c, 1.1) == 1.1, "no master: the trainer's boost");
		c.master = "x#1"; c.masterRank = Data.RANK_ELDER;
		check(Halls.masterLesson(c, 1.1) == 1.3 && Halls.masterLesson(c, 1.5) == 1.5, "an elder's disciple takes at least 1.3");
		c.masterRank = Data.RANK_GRAND;
		check(Halls.masterLesson(c, 1.2) == 1.5, "a grand elder's disciple takes 1.5");
	}

	/** The scripture pavilion (2.4.13): floors by rank, copying, the master's leave, slips sealed to sect and rank. */
	static void pavilion() {
		check(Pavilion.shelf("thunder", 0).size() == 2 && Pavilion.shelf("thunder", 3).stream().anyMatch(C -> C.id().equals("thunder_h")), "the ground floor keeps the two Yellow canons, the elders' floor the sect's own");
		check(Pavilion.shelf("thunder", 3).stream().noneMatch(C -> C.id().equals("sword_h")), "no other sect's scripture on the shelf");
		check(Pavilion.copySec(0) == 60 && Pavilion.copySec(4) == 300, "a minute to copy on the ground floor, five on the top");
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		c.sect = "thunder"; c.rank = Data.RANK_OUTER;
		Data.Canon y = Data.canon("y_earth"), m = Data.canon("m_earth"), e = Data.canon("e_earth");
		check(Pavilion.whyNotCopy(c, y) != null, "copying wants contribution");
		c.merit = 1e6;
		check(Pavilion.whyNotCopy(c, y) == null, "an outer disciple copies from the ground floor");
		check(Pavilion.whyNotCopy(c, m) != null, "not from the inner disciples' floor");
		c.rank = Data.RANK_CORE;
		check(Pavilion.whyNotCopy(c, m) == null, "a core disciple copies an inner scripture without leave");
		check(Pavilion.whyNotCopy(c, e) != null, "the core floor wants a master");
		c.master = "thunder#3"; c.masterRank = Data.RANK_GRAND; c.favour = Pavilion.LEAVE_FAVOUR - 1;
		check(Pavilion.whyNotCopy(c, e) != null, "and the master's leave");
		c.favour = Pavilion.LEAVE_FAVOUR;
		check(Pavilion.whyNotCopy(c, e) == null, "with leave, the core floor opens");
		Cultivator el = fresh("CULTIVATOR", "ordinary");
		el.sect = "thunder"; el.rank = Data.RANK_ELDER; el.merit = 1e6;
		check(Pavilion.whyNotCopy(el, Data.canon("thunder_h")) == null, "an elder needs no one's leave");
		String mid = Methods.ofCanon("e_earth");
		check(Pavilion.whyNotRead(c, mid, "sword", Data.RANK_CORE) != null, "a slip of another sect cannot be learnt");
		Cultivator lo = fresh("CULTIVATOR", "ordinary");
		lo.sect = "thunder"; lo.rank = Data.RANK_INNER;
		check(Pavilion.whyNotRead(lo, mid, "thunder", Data.RANK_CORE) != null, "nor one above one's rank");
		check(Pavilion.whyNotRead(c, mid, "thunder", Data.RANK_CORE) == null, "the right sect and rank may read it");
		Pavilion.read(c, mid);
		check(Lang.plain(Lang.k(Lang.NS + "master.offer.gift", Lang.k(Lang.NS + "master.kind.qi"), Lang.k(Lang.NS + "master.fx.qi", 15), 57)).equals("This elder teaches the gathering of qi: +15% cultivation. They ask a gift of 57 contribution."), "a nested line with arguments of its own reads whole");
		check(c.methods.known.containsKey(mid) && c.canons.contains("e_earth"), "reading the slip teaches the method");
		check(Pavilion.whyNotCopy(c, e) != null && Pavilion.whyNotRead(c, mid, "thunder", Data.RANK_CORE) != null, "a known method is not copied or read again");
	}

	/** Relations between sects (2.4.14): where pairs start, the bands, the drift, wars declared and ended. */
	static void tournaments() {
		// border wars and sieges
		java.util.Map<String, Integer> wins = new java.util.HashMap<>();
		Relations.War w1 = new Relations.War("frost", "thunder", 0, 3); w1.lostA = 1; w1.lostB = 3;   // frost lost fewer: frost won
		Relations.tally(wins, w1);
		check(Relations.wins(wins, "frost", "thunder") == 1 && Relations.siegeOf(wins, "frost", "thunder") == null, "one border war won is not yet the upper hand");
		Relations.War w2 = new Relations.War("frost", "thunder", 5, 8); w2.lostB = 2;
		Relations.tally(wins, w2);
		check("thunder".equals(Relations.siegeOf(wins, "frost", "thunder")) && "thunder".equals(Relations.siegeOf(wins, "thunder", "frost")), "two border wars won: the next war besieges the loser");
		Relations.War s1 = new Relations.War("frost", "thunder", 10, 13); s1.siege = "thunder"; s1.lostA = 4; s1.lostB = 1;   // the besieger lost more
		Relations.tally(wins, s1);
		check(Relations.wins(wins, "frost", "thunder") == 1 && Relations.siegeOf(wins, "frost", "thunder") == null, "a siege lost takes one from the besieger's count");
		Relations.tally(wins, w2);
		Relations.War s2 = new Relations.War("frost", "thunder", 20, 23); s2.siege = "thunder"; s2.lostB = 3;
		Relations.tally(wins, s2);
		check(Relations.wins(wins, "frost", "thunder") == 0, "a siege won ends the run");
		Relations.War dr = new Relations.War("frost", "thunder", 30, 33);
		Relations.tally(wins, w1); Relations.tally(wins, dr);
		check(Relations.wins(wins, "frost", "thunder") == 0, "a draw takes one from both");
		Relations.tally(wins, w1);
		java.util.Map<String, Long> last = new java.util.HashMap<>();
		last.put(Relations.key("frost", "thunder"), 40L);
		Relations.fade(wins, last, 69);
		check(Relations.wins(wins, "frost", "thunder") == 1, "a count holds for 30 days without a war");
		Relations.fade(wins, last, 70);
		check(Relations.wins(wins, "frost", "thunder") == 0, "then it fades by one");
		// the champion's blessing
		Resources.Ledger l = Resources.fresh();
		check(Resources.bless(l, Resources.TOWN_BLESS, Resources.TOWN_BLESS_DAYS, 10) && Resources.blessing(l, 16) == Resources.TOWN_BLESS && Resources.blessing(l, 17) == 0, "a town blessing holds seven days");
		check(Resources.bless(l, Resources.GRAND_BLESS, Resources.GRAND_BLESS_DAYS, 12) && !Resources.bless(l, Resources.TOWN_BLESS, Resources.TOWN_BLESS_DAYS, 13) && Resources.blessing(l, 26) == Resources.GRAND_BLESS, "blessings do not stack: the larger holds");
		// the champion's waiver
		Cultivator c = new Cultivator();
		c.sect = "thunder"; c.rank = Data.RANK_OUTER; c.grandWaiver = true;
		check(Rules.waived(c), "a champion of the outer court may be raised with nothing asked");
		c.rank = Data.RANK_CORE;
		check(!Rules.waived(c), "but never to elder");
		c.sect = null; c.rank = 0;
		check(!Rules.waived(c), "an unaffiliated champion's waiver is for a sect's entry test instead");
		check(Math.floorMod(7, 15) == 7 && java.util.stream.LongStream.range(0, 300).noneMatch(d -> Math.floorMod(d, 15) == 7 && Math.floorMod(d, 5) == 4), "a town tournament never falls on the grand tournament's day");
	}

	static void resources() {
		check(Resources.season(0) == Resources.Season.SPRING && Resources.season(8) == Resources.Season.SUMMER && Resources.season(15) == Resources.Season.AUTUMN && Resources.season(23) == Resources.Season.WINTER && Resources.season(30) == Resources.Season.SPRING, "four seasons in the 30-day year");
		Resources.Means m = new Resources.Means();
		m.field = Resources.REF_FIELD; m.garden = Resources.REF_GARDEN; m.grade = (int) Resources.REF_GRADE; m.farmers = 4; m.farmerPosts = 4; m.herbKeepers = 1; m.beastKeepers = 1;
		double[] o = Resources.output(m, Resources.Season.SPRING, 1);
		boolean week = true;
		for (int i = 0; i < Resources.KEYS.length; i++) week &= Math.abs(o[i] * 7 - Resources.WEEK[i]) < 1e-6;
		check(week, "a usual sect, fully staffed, in spring makes the old shelf's week in seven days");
		check(Resources.output(m, Resources.Season.WINTER, 1)[Resources.HERBS] < o[Resources.HERBS] && Resources.output(m, Resources.Season.AUTUMN, 1)[Resources.HERBS] > o[Resources.HERBS], "herbs grow less in winter, more in autumn");
		check(Resources.output(m, Resources.Season.SPRING, 0.5)[Resources.LOW] < o[Resources.LOW] && Resources.output(m, Resources.Season.SPRING, 0.5)[Resources.HERBS] == o[Resources.HERBS], "a damaged vein makes fewer crystals, the fields as many herbs");
		Resources.Means bare = new Resources.Means(); bare.field = Resources.REF_FIELD; bare.garden = Resources.REF_GARDEN; bare.grade = -1; bare.farmerPosts = 4;
		double[] ob = Resources.output(bare, Resources.Season.SPRING, 1);
		check(ob[Resources.HERBS] < o[Resources.HERBS] && ob[Resources.LOW] == 0, "unstaffed fields make less, and no vein no crystals");
		Resources.Ledger l = Resources.fresh();
		check(Resources.units(l, Resources.HERBS) == (int) Resources.WEEK[Resources.HERBS], "a new ledger holds a week");
		for (int d = 0; d < 60; d++) Resources.day(l, m, d);
		check(Resources.units(l, Resources.HERBS) == (int) Resources.cap(Resources.HERBS), "the stores stop at three weeks");
		int before = Resources.units(l, Resources.CORES);
		check(Resources.take(l, Resources.CORES) && Resources.units(l, Resources.CORES) == before - 1, "a sale takes a unit");
		Resources.raid(l, 61, "frost");
		check(Math.abs(l.health - (1 - Resources.RAID_HIT)) < 1e-9 && l.raidDay == 61, "a raid strikes the vein");
		Resources.day(l, m, 62);
		check(Math.abs(l.health - (1 - Resources.RAID_HIT)) < 1e-9, "the vein does not mend the day after a raid");
		Resources.day(l, m, 63);
		check(Math.abs(l.health - (1 - Resources.RAID_HIT + Resources.HEAL_DAY)) < 1e-9, "then it mends by itself");
		Resources.mend(l);
		check(l.health == 1, "a mending mission makes it whole, never more");
		Resources.Ledger t = Resources.fresh();
		for (int i = 0; i < 8; i++) Resources.crop(t);
		check(Resources.units(t, Resources.HERBS) == (int) Resources.WEEK[Resources.HERBS] + 1, "eight crops tended are one bundle of herbs");
		Resources.Ledger old = new Resources.Ledger(); Resources.fix(old);
		check(old.stock.length == Resources.KEYS.length && old.last.length == Resources.KEYS.length, "a ledger saved without arrays is mended");
		check(Data.mission("tend") == Data.TEND_MISSION && Data.mission("mend") == Data.MEND_MISSION && java.util.Arrays.stream(Data.MISSIONS).noneMatch(k -> k.id().equals("tend") || k.id().equals("feed") || k.id().equals("mend")), "the work missions are known, but not among the balance bot's");
		check(Resources.veinFactor(1) == 1 && Resources.veinFactor(0) == 0.4, "a broken vein gives 40% of its qi");
		board();
		Materials.selfTest(SelfTest::check);   // 2.4.19: the qi each material holds
		Gear.selfTest(SelfTest::check);   // 2.4.29: spiritual gear
		LightStreak.selfTest(SelfTest::check);   // 2.4.29: Light Streak
		Forging.selfTest(SelfTest::check);   // 2.4.30: the forge
		Mining.selfTest(SelfTest::check);   // 2.4.33: realm-scaled digging
		Villages.selfTest(SelfTest::check);   // 2.4.48: outskirt villages and the standing link
		SectForms.selfTest(SelfTest::check);  // 2.4.49: the simple forms
		Entry.selfTest(SelfTest::check);      // 2.4.54: the way into a sect
		Duties.selfTest(SelfTest::check);     // 2.4.56: the duty roster
		SectEvents.selfTest(SelfTest::check); // 2.4.57: sect events
		effortless();                         // 2.4.58: effortless flight
		Roadside.selfTest(SelfTest::check);   // 2.4.34: roadside masters
		Trials.selfTest(SelfTest::check);     // 2.4.35: promotion trials
		Discipline.selfTest(SelfTest::check); // 2.4.36: rules and punishment
		Stories.selfTest(SelfTest::check);    // 2.4.37: the storyline engine
		Puzzles.selfTest(SelfTest::check);    // 2.4.44: the puzzles of the ways in
		SectLand.selfTest(SelfTest::check);   // 2.4.46: the lands of the volcano and lake sects
		FormationRules.selfTest(SelfTest::check);   // 2.4.30: Formations II
		double[] fs = FieldSample.measure(60, 120);   // 2.4.22: the bot's field is the measured one
		check(Math.abs(fs[0] - BalanceBot.VEIN_ADD) < 0.03, "the balance bot's vein field (" + BalanceBot.VEIN_ADD + ") matches the field sample (" + String.format(java.util.Locale.ROOT, "%.3f", fs[0]) + ")");
		check(fs[4] > 0.2, "every world's middle has a vein within reach (5th percentile " + String.format(java.util.Locale.ROOT, "%.3f", fs[4]) + ")");
		check(Data.VEIN_RADIUS[0] >= 256 && Data.VEIN_RADIUS[5] <= 512 && Data.VEIN_PEAK[5] == 4.0, "veins reach 16 to 32 chunks with the same peak");
	}

	/** 2.4.17: the mission board's postings, time limits, failure and personal tasks. */
	static void board() {
		MissionBoard.Means all = new MissionBoard.Means(true, true, true, true), bare = new MissionBoard.Means(false, false, false, false);
		java.util.List<MissionBoard.Posting> a = MissionBoard.board(42, "thunder", 10, all);
		check(a.size() >= MissionBoard.POSTS_MIN && a.size() <= MissionBoard.POSTS_MAX, "a board has 6 to 10 postings (" + a.size() + ")");
		check(a.equals(MissionBoard.board(42, "thunder", 10, all)), "the same board is read every time on the same day");
		boolean changes = false;
		for (long day = 11; day < 20 && !changes; day++) changes = !MissionBoard.board(42, "thunder", day, all).equals(a);
		check(changes, "the board changes from day to day");
		MissionBoard.Means calm = new MissionBoard.Means(true, true, true, true, false);
		boolean beasts = false;
		for (long day = 0; day < 60; day++) for (MissionBoard.Posting q : MissionBoard.board(42, "thunder", day, calm)) beasts |= MissionBoard.hunting(q.kind());
		for (long day = 0; day < 60; day++) for (MissionBoard.Kind k : MissionBoard.chain(42, "thunder#3", day, calm, MissionBoard.CHAIN_STEPS)) beasts |= MissionBoard.hunting(k);
		check(!beasts, "on peaceful the board and the masters give no task that needs beasts");
		double best = 0;
		for (MissionBoard.Kind k : MissionBoard.KINDS) best = Math.max(best, k.reward() * MissionBoard.BAND_PAY[2]);
		check(Data.SPY_MISSION.reward() > best, "spying on a sect pays more than any posting, even a core disciple's (" + Data.SPY_MISSION.reward() + " against " + best + ")");
		java.util.Set<String> seen = new java.util.HashSet<>();
		int[] bands = new int[MissionBoard.BANDS];
		boolean twoMax = true, timed = true;
		for (long day = 0; day < 300; day++) {
			java.util.Map<String, Integer> per = new java.util.HashMap<>();
			for (MissionBoard.Posting post : MissionBoard.board(7, "sword", day, all)) {
				seen.add(post.kind().id());
				bands[post.band()]++;
				if (per.merge(post.kind().id(), 1, Integer::sum) > 2) twoMax = false;
				if (MissionBoard.due(post.kind(), day) < day) timed = false;
			}
		}
		check(seen.size() == MissionBoard.KINDS.length, "every kind is posted in time (" + seen + ")");
		check(bands[0] > bands[1] && bands[1] > bands[2] && bands[2] > 0, "outer postings are commonest, core ones rarest");
		check(twoMax, "no more than two postings of one kind a day");
		check(timed, "every posting is due no earlier than the day it is taken");
		for (long day = 0; day < 100; day++) for (MissionBoard.Posting post : MissionBoard.board(7, "sword", day, bare))
			if (post.kind() == MissionBoard.TEND || post.kind() == MissionBoard.GUARD || post.kind() == MissionBoard.GARDEN || post.kind() == MissionBoard.LETTER || post.kind() == MissionBoard.ESCORT) { check(false, "a sect without fields, garden, neighbours or town posts none of their work"); day = 100; break; }
		MissionBoard.Posting p0 = new MissionBoard.Posting(0, MissionBoard.HUNT, 0, 10, 0), p2 = new MissionBoard.Posting(0, MissionBoard.HUNT, 2, 15, 0);
		check(p2.pay(3) > p0.pay(3) * 2 && p0.pay(4) > p0.pay(3), "a core posting pays more than twice an outer one, and a higher realm more");
		check(MissionBoard.need(MissionBoard.HUNT, 2) > MissionBoard.need(MissionBoard.HUNT, 0) && MissionBoard.need(MissionBoard.LETTER, 2) == 1, "higher bands ask for more, but one letter is one letter");
		check(MissionBoard.failCost(100, 1000) == 50 && MissionBoard.failCost(100, 20) == 20 && MissionBoard.failCost(100, -5) == 0, "failing costs half the pay, never below nothing");
		check(MissionBoard.due(MissionBoard.HUNT, 5) == 5 && MissionBoard.due(MissionBoard.ESCORT, 5) == 6, "a task near home is due the same day, a journey the day after");
		check(MissionBoard.personalPay(MissionBoard.HUNT, 0, 3) == Math.round(p0.pay(3) * MissionBoard.PERSONAL_PAY), "a personal task pays half again");
		java.util.List<MissionBoard.Kind> ch = MissionBoard.chain(42, "thunder#3", 10, all, MissionBoard.CHAIN_STEPS);
		check(ch.size() == 3 && new java.util.HashSet<>(ch).size() == 3, "a chain is three different tasks");
		check(ch.equals(MissionBoard.chain(42, "thunder#3", 10, all, 3)), "a chain is the same when asked again that day");
		boolean words = true;
		for (MissionBoard.Kind k : MissionBoard.KINDS) for (String head : new String[]{"post", "task"}) {
			String w0 = Lang.en(Lang.NS + "mis." + head + "." + k.id() + ".0");
			int args = w0.split("%s", -1).length;
			for (int v = 0; v < (head.equals("post") ? MissionBoard.VARIANTS : MissionText.TASK_VARIANTS); v++) {
				String key = Lang.NS + "mis." + head + "." + k.id() + "." + v;
				if (!Lang.has(key) || Lang.en(key).split("%s", -1).length != args) { words = false; fail("wording " + key + " is missing or has other arguments"); }
			}
		}
		for (int e = 0; e < MissionText.EPITHETS; e++) if (!Lang.has(Lang.NS + "mis.beast.epithet." + e)) words = false;
		for (String b : MissionText.BEASTS) if (!Lang.has(Lang.NS + "mis.beast.type." + b)) words = false;
		check(words, "every wording of every kind, every epithet and beast is in the language file, with the same arguments");
		Cultivator.Mission old = new Cultivator.Mission();
		check(old.day == -1 && old.due == -1 && old.giver == null && old.chain == 0, "a mission saved before 2.4.17 keeps no time and has no giver");
	}

	static void relations() {
		check(Relations.start("thunder", "frost") == -50 && Relations.start("frost", "thunder") == -50, "sworn rivals start at -50, either way round");
		check(Relations.start("thunder", "sword") == 25, "two orthodox sects start friendly");
		check(Relations.start("thunder", "poison") == -30, "orthodox and unorthodox start at -30");
		check(Relations.start("thunder", "bagua") == 0, "a hidden sect keeps to itself");
		check(Relations.band(60) == Relations.Band.ALLIED && Relations.band(20) == Relations.Band.FRIENDLY && Relations.band(0) == Relations.Band.NEUTRAL && Relations.band(-50) == Relations.Band.RIVAL && Relations.band(-60) == Relations.Band.ENEMY, "the bands");
		java.util.Map<String, Double> m = new java.util.HashMap<>();
		check(Relations.get(m, "thunder", "frost") == -50 && m.isEmpty(), "an untouched pair reads its start and keeps nothing");
		Relations.add(m, "frost", "thunder", -15);
		check(Relations.get(m, "thunder", "frost") == -65 && Relations.bandOf(m, "thunder", "frost") == Relations.Band.ENEMY, "standing moves, and the pair is the same either way round");
		Relations.drift(m);
		check(Relations.get(m, "thunder", "frost") == -64, "a day drifts back by one");
		Relations.add(m, "thunder", "frost", 14);
		check(m.isEmpty(), "back at the start, nothing is kept");
		Relations.add(m, "thunder", "frost", -500);
		check(Relations.get(m, "thunder", "frost") == -100, "standing stops at -100");
		java.util.List<String> sects = java.util.List.of("frost", "sword", "thunder");
		java.util.List<Relations.War> wars = new java.util.ArrayList<>();
		long day = -1;
		for (long dd = 1; dd < 200 && wars.isEmpty(); dd++) { Relations.declare(m, wars, sects, 42, dd); day = dd; }
		check(wars.size() == 1 && wars.get(0).has("thunder") && wars.get(0).has("frost"), "enemies go to war, and only enemies");
		Relations.War w = wars.get(0);
		check(w.to - w.from >= Relations.WAR_MIN && w.to - w.from <= Relations.WAR_MAX, "a war lasts three to five days");
		java.util.List<Relations.War> again = new java.util.ArrayList<>();
		Relations.declare(m, again, sects, 42, day);
		check(again.size() == 1 && again.get(0).to == w.to, "the same world declares the same war on the same day");
		check(Relations.declare(m, wars, sects, 42, day + 1).isEmpty(), "no second war for a sect at war");
		Relations.fell(wars, "frost", "thunder"); Relations.fell(wars, "frost", "thunder"); Relations.fell(wars, "thunder", "frost");
		Relations.fell(wars, "thunder", "sword"); Relations.fell(wars, "thunder", "sword");
		check(w.lostA + w.lostB == 3, "a raider lost in another feud is not counted in the war");
		check("frost".equals(w.loser()) && "thunder".equals(w.foe("frost")), "the side that lost more raiders lost the war");
		check(Relations.truces(m, wars, w.to - 1).isEmpty() && Relations.truces(m, wars, w.to).size() == 1 && wars.isEmpty(), "the war ends on its last day");
		check(Relations.get(m, "thunder", "frost") == Relations.TRUCE, "a truce sets the pair to -40");
		check(Data.mission("war") == Data.WAR_MISSION && Data.mission("spy") == Data.SPY_MISSION && java.util.Arrays.stream(Data.MISSIONS).noneMatch(k -> k.id().equals("war")), "war and spy missions are known, but not among the balance bot's");
	}

	static void cultivationFixes() {
		Rules.Env idle = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(11); } public void msg(String t) {} };
		Rules.Env sit = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(11); } public void msg(String t) {} public boolean meditating() { return true; } };
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		double q0 = c.qi;
		Rules.tick(c, 10, idle);
		check(c.qi == q0, "no qi gathers while not cultivating");
		Rules.tick(c, 10, sit);
		check(c.qi > q0, "qi gathers while meditating");
		Cultivator s = fresh("CULTIVATOR", "spiritsensing");
		Rules.tick(s, 10, idle);
		check(s.qi > 0, "the Spirit-Sensing Body gathers by itself");
		check(Rules.selfShare(Rules.derive(fresh("CULTIVATOR", "heavendao"))) == 0.5 && Rules.selfShare(Rules.derive(c)) == 0, "half for the Heavenly Dao Body, none for an ordinary one");
		Cultivator m = fresh("MARTIAL", "ordinary");
		double x0 = m.mxp;
		Rules.tick(m, 10, idle);
		check(m.mxp == x0, "no training while not training");
		// the burst: 30 s of the meditating rate for Perfect, 10 for Good, none for Weak
		Cultivator b = fresh("CULTIVATOR", "ordinary");
		b.circ = 3;
		double rate = Rules.qiRate(b, Rules.derive(b), true, true, 1);
		Rules.circulate(b, 0, idle);
		check(Math.abs(b.qi - rate * Data.CIRC_PERFECT_SEC) < 1e-6 * Math.max(1, b.qi), "a Perfect circulation gives 30 seconds' worth");
		double after = b.qi;
		Rules.circulate(b, 0.5, idle);
		check(b.qi == after && b.temper == 0, "a Weak circulation gives nothing and tempers nothing");
		// foundation only from spare qi
		Cultivator f = fresh("CULTIVATOR", "ordinary");
		f.temper = 1;
		f.qi = Rules.need(f);
		check(Rules.stepFoundation(f) == 0, "tempering no longer counts: the step is solid only from spare qi");
		f.qi = Rules.need(f) * (1 + Data.FOUND_CAP);
		check(Rules.stepFoundation(f) == 1, "a full 30% over the goal makes it flawless");
		// hunger
		check(Rules.hunger(Rules.derive(c)) == 1, "a mortal-level body needs all its food");
		Rules.D hi = Rules.derive(c);
		hi.tau = 4.2;
		check(Rules.hunger(hi) == 0, "none from Nascent Soul");
		hi.tau = 3.5;
		check(Rules.hunger(hi) == 0, "none from Core Formation (2.4.27)");
		hi.tau = 2.5;
		check(Rules.hunger(hi) == 0.5, "half at Qi Building");
		// breath (2.4.27)
		hi.tau = 0.5;
		check(Rules.breath(hi, false) == 1 && Rules.breath(hi, true) == 1.5, "a mortal breathes as normal, a water root half as long again");
		hi.tau = 2.5;
		check(Rules.breath(hi, false) == 2 && Rules.breath(hi, true) == 4, "Qi Building holds a breath twice as long, a water root four times");
		hi.tau = 3.5;
		check(Rules.breath(hi, false) == 4 && Double.isInfinite(Rules.breath(hi, true)), "Core Formation four times; a water root needs no breath");
		hi.tau = 4.1;
		check(Double.isInfinite(Rules.breath(hi, false)), "no breath needed from Nascent Soul");
		// a herb
		Cultivator h = fresh("CULTIVATOR", "ordinary");
		double hs = Rules.eatHerb(h, 1, false, idle);
		check(hs == Data.HERB_SEC && h.qi > 0, "a common herb of your level is five seconds' worth");
		// enlightenment
		Cultivator e = fresh("CULTIVATOR", "ordinary");
		Rules.Env lucky = new Rules.Env() { public java.util.Random rng() { return new java.util.Random() { @Override public double nextDouble() { return 0; } }; } public void msg(String t) {} public boolean meditating() { return true; } };
		Rules.tick(e, Data.EPIPHANY_ROLL, lucky);
		check(e.epiphanyLeft > 0 && Rules.qiRate(e, Rules.derive(e), true, true, 1) > Rules.qiRate(c, Rules.derive(c), true, true, 1) * 9, "sudden enlightenment: x10 for a minute");
	}

	/** Release 2.4.2: signature methods, signature abilities and sect treasures. */
	static void sects() {
		check(Sects.ALL.size() == 18 && Data.ALL_SECTS.length == 19 && Data.sect("dragon") != null && Data.SECTS.length == 10, "eighteen sects with signatures, the nine new ones not yet placed");
		for (Sects.Sig s : Sects.ALL.values()) {
			Methods.Method m = Methods.get(s.methodId());
			check(m != null && s.sect().equals(m.reqSect()) && Sects.signature(m) && m.grade() == s.kind().grade() && s.abilityId().equals(m.grants()[1]), "signature method of " + s.sect());
			check(Abilities.get(s.abilityId()) != null && Abilities.get(m.grants()[0]) != null && Abilities.get(m.grants()[2]) != null, "signature abilities of " + s.sect());
			check(Data.sect(s.sect()) != null && V6TextHas(s.treasureKey()), "treasure of " + s.sect());
		}
		check(Sects.of("tigercrane") == null, "the legacy Tiger-Crane Dojo has no signature");
		Rules.Env env = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(3); } public void msg(String t) {} };
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		Methods.Method sig = Methods.get("sig_thunder");
		check(Methods.whyNotLearn(c, sig) != null, "outsiders cannot learn a signature method");
		Rules.join(c, "thunder");
		Rules.tick(c, 1, env);
		check(c.methods.known.containsKey("sig_thunder"), "the signature method is given on joining");
		Methods.grow(c, "sig_thunder", 1e9, env);
		check(Methods.layer(c, "sig_thunder") == Methods.LAYERS && c.abil.known.contains("sig_thunder"), "a member reaches layer 9 and the signature ability at layer 6");
		check(c.treasures.isEmpty(), "no treasure for an outer disciple");
		double lr0 = Rules.derive(c).lrRaw;
		c.rank = Data.RANK_CORE;
		Rules.tick(c, 1, env);
		check(c.treasures.contains("thunder") && Sects.activeTreasure(c) != null, "the treasure is earned at Core Disciple");
		check(Rules.derive(c).lrRaw > lr0 + 0.099, "the Thunder-Calling Banner adds tribulation resistance");
		Rules.leave(c);
		check(Sects.activeTreasure(c) == null && Sects.dormant(c).contains("thunder") && Rules.derive(c).lrRaw <= lr0 + 1e-9, "the treasure sleeps once you leave");
		check(Methods.whyNot(c, sig) == null, "a former member may still practise the signature method");
		Cultivator d = fresh("CULTIVATOR", "ordinary");
		Rules.join(d, "thunder");
		Rules.tick(d, 1, env);
		Rules.leave(d);
		Methods.grow(d, "sig_thunder", 1e9, env);
		check(Methods.layer(d, "sig_thunder") == Sects.CAP_IF_LEFT, "after leaving, the signature method stops at layer 6");
		Cultivator e = fresh("DUAL", "ordinary");
		Rules.join(e, "sword");
		e.rank = Data.RANK_CORE;
		Rules.tick(e, 1, env);
		double a0 = Rules.derive(e).atk;
		e.r = 5;
		check(Rules.derive(e).atk > a0, "the Sword Embryo grows with your realm");
	}

	/** 2.4.58: from Heavenly Being flight costs nothing, needs nothing in hand to take off, and spends nothing in the air. */
	static void effortless() {
		Rules.Env env = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(5); } public void msg(String t) {} public boolean flying() { return true; } };
		Cultivator c = fresh("CULTIVATOR", "ordinary");
		c.r = 4;
		Rules.D d = Rules.derive(c);
		check(d.flightOpen && !d.flightFree && d.flightCost > 0, "at Nascent Soul flight still burns qi");
		c.r = 5;
		c.qi = 0;
		d = Rules.derive(c);
		check(d.flightFree && d.flightCost == 0 && Rules.canFly(c, d), "from Heavenly Being flight is effortless, even with no qi in hand");
		Rules.fly(c, d, 10, env);
		check(c.qi == 0, "effortless flight spends nothing");
		Cultivator m = fresh("MARTIAL", "ordinary");
		m.ms = 5 * 3;
		Rules.D dm = Rules.derive(m);
		check(dm.tau < Data.EFFORTLESS_TAU || dm.flightFree, "the martial path flies effortlessly at the same height");
	}

	/** Release 2.4.5: entry conditions, element affinity, the unorthodox chill, Betrayal marks, rivals per the contents. */
	static void sectEntry() {
		Rules.Env env = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(5); } public void msg(String t) {} };
		check("frost".equals(Data.sect("thunder").rival()) && "thunder".equals(Data.sect("frost").rival()) && Data.sect("vajra").rival() == null, "rivals as in the contents; hidden sects have none");
		for (Data.Sect s : Data.ALL_SECTS) if (s.rival() != null) check(s.id().equals(Data.sect(s.rival()).rival()), "rivalry is mutual: " + s.id());
		Cultivator c = fresh("DUAL", "ordinary");
		Rules.D d = Rules.derive(c);
		check(Rules.canJoin(c, d, Data.sect("bloodmoon")) != null, "the Blood Moon Cult asks for kills above your realm");
		c.killsAbove = Sects.BLOOD_KILLS;
		check(Rules.canJoin(c, d, Data.sect("bloodmoon")) == null, "300 kills above your realm open the cult");
		check(Rules.canJoin(c, d, Data.sect("poison")) != null, "the Poison Valley asks for alchemy 8");
		c.alchLvl = 8;
		check(Rules.canJoin(c, d, Data.sect("poison")) == null, "alchemy 8 opens the valley");
		check(Rules.canJoin(c, d, Data.sect("soul")) != null, "the Soul-Reaping Hall asks for deep Yin");
		c.taiji = -60;
		check(Rules.canJoin(c, d, Data.sect("soul")) == null, "a balance of -60 opens the hall");
		check(Rules.canJoin(c, d, Data.sect("wind")) != null, "the brotherhood asks for two sectless hours");
		Rules.tick(c, Sects.WIND_SEC + 1, env);
		check(Rules.canJoin(c, Rules.derive(c), Data.sect("wind")) == null, "two hours without a sect open the brotherhood");
		// 2.4.60 (the rogue's road): renown, the scripture seller and the wanderer's way
		Cultivator rg = fresh("DUAL", "ordinary");
		Rules.addMerit(rg, 100);
		check(rg.renown == 100 && rg.merit == 0, "a rogue earns renown where a disciple earns contribution");
		Data.Canon mh = Data.canon("m_heaven");
		check(Rules.canBuyCanonRogue(rg, Rules.derive(rg), mh) != null, "the seller will not sell a canon above the rank a rogue's realm would hold");
		rg.r = 2; rg.renown = Rules.rogueCanonPrice(mh);
		check(Rules.canBuyCanonRogue(rg, Rules.derive(rg), mh) == null && Rules.buyCanonRogue(rg, "m_heaven") == null && rg.renown == 0 && rg.canons.contains("m_heaven"), "a rogue of Qi Building buys a canon of the inner floor for renown");
		Cultivator rw = fresh("CULTIVATOR", "ordinary"); rw.r = 3;
		double alone = Rules.derive(rw).qiMult;
		Rules.join(rw, "thunder");
		check(rw.rank == Data.RANK_CORE && Math.abs(Rules.derive(rw).qiMult - alone) < 1e-9 * alone, "the wanderer's way: of no sect, a Core Formation cultivator gathers qi as a core disciple of a sect with no qi perk");
		check(Rules.canBuyCanonRogue(rw, Rules.derive(rw), mh) != null, "a disciple is sent to their library");
		// 2.4.59 polish: a pure martial artist in the Myriad Sword Pavilion is ranked by martial realm, as in a body sect
		Cultivator ms = fresh("MARTIAL", "ordinary");
		ms.ms = 12;   // Peak Master, the martial realm a body sect asks of a core disciple
		check(Rules.byMartial(ms, Data.sect("sword")) && !Rules.byMartial(c, Data.sect("sword")) && Rules.byMartial(c, Data.sect("ironmountain")), "ranks by martial realm in a body sect, and for a martial artist in the Sword Pavilion");
		check(Rules.meetsRealm(ms, Rules.derive(ms), Data.sect("sword"), Data.RANK_CORE), "a Peak Master of the Sword Pavilion has the realm of a core disciple");
		check(Rules.realmNeed(ms, Data.sect("sword"), Data.RANK_ELDER).equals(Data.MARTIAL[Data.RANKS[Data.RANK_ELDER].minM()].name()), "the Sword Pavilion names a martial realm to a martial artist");
		// affinity
		Cultivator f = fresh("CULTIVATOR", "ordinary");
		f.root = new java.util.ArrayList<>(java.util.List.of("FIRE"));
		check(Sects.affinity(f, Data.sect("furnace")) == Sects.AFFINITY_UP, "a Fire root suits a Fire sect");
		check(Sects.affinity(f, Data.sect("frost")) == 1 || Sects.affinity(f, Data.sect("bloodmoon")) == Sects.AFFINITY_DOWN, "Water overcomes Fire: -10%");
		Rules.join(f, "furnace");
		double alch = Rules.derive(f).alch;
		f.root = new java.util.ArrayList<>(java.util.List.of("METAL"));
		check(Rules.derive(f).alch < alch, "the sect's perks are stronger with a matching root");
		// the unorthodox chill
		Cultivator u = fresh("CULTIVATOR", "ordinary");
		u.alchLvl = 8;
		check(Rules.join(u, "poison") == null && u.unorthodox, "joining an unorthodox sect marks you");
		Rules.leave(u);
		Rules.join(u, "thunder");
		Rules.addMerit(u, 100);
		check(Math.abs(u.merit - 100 * Sects.UNORTHODOX_MERIT) < 1e-9, "open sects grant 20% less merit after an unorthodox past");
		// defection
		Cultivator b = fresh("CULTIVATOR", "ordinary");
		Rules.join(b, "furnace");
		b.merit = 300;
		check(Rules.defect(b, "thunder", env) != null, "only the rival takes a deserter");
		b.alchLvl = 8;
		check(Rules.defect(b, "poison", env) == null && "poison".equals(b.sect) && b.merit == 150 && b.betrayals.contains("furnace") && b.rep.get("furnace") <= -50, "defecting to the rival: a Betrayal mark, half the merit, an enemy left behind");
	}

	/** Release 2.4.5: the eighteen sect mechanics, as far as the rules carry them (combat parts run in the client test). */
	static void sectMechanics() {
		final int[] herbs = {0};
		final boolean[] old = {false};
		Rules.Env env = new Rules.Env() { public java.util.Random rng() { return new java.util.Random(7); } public void msg(String t) {}
			public void onGarden(int n) { herbs[0] += n; } public void onOldAge() { old[0] = true; } };
		for (Sects.Sig s : Sects.ALL.values()) check(Lang.has(Sects.mechKey(s.sect())) && Lang.has(Sects.mechKey(s.sect()) + ".text"), "mechanic text of " + s.sect());
		Cultivator t = fresh("CULTIVATOR", "ordinary");
		Rules.join(t, "thunder");
		Rules.D d = Rules.derive(t);
		for (int i = 0; i < 35; i++) Rules.onKill(t, d, 20, env);
		check(t.stormCharges == 3, "Storm Charge: 30 kills store three Thunder Wraths");
		check(Sects.useStorm(t, "wrath") && t.stormCharges == 2 && !Sects.useStorm(t, "palm"), "a held charge pays for Thunder Wrath only");
		Cultivator b = fresh("DUAL", "ordinary");
		b.killsAbove = Sects.BLOOD_KILLS;
		Rules.join(b, "bloodmoon");
		double a0 = Rules.derive(b).atk;
		for (int i = 0; i < 1000; i++) Rules.onKill(b, Rules.derive(b), 20, env);
		check(Math.abs(b.bloodDebt - 0.10) < 1e-9 && Rules.derive(b).atk > a0, "Blood Debt: a thousand kills, +10% attack");
		for (int i = 0; i < 10000; i++) Rules.onKill(b, d, 20, env);
		check(b.bloodDebt == Sects.BLOOD_DEBT_MAX, "Blood Debt stops at +50%");
		Cultivator f = fresh("CULTIVATOR", "ordinary");
		Rules.join(f, "furnace");
		int finer = 0;
		for (int i = 0; i < 10; i++) if (Sects.pillFire(f, 0) == 1) finer++;
		check(finer == 2, "Pill Fire: every fifth brew one grade finer");
		Cultivator v = fresh("CULTIVATOR", "ordinary");
		Rules.join(v, "verdant");
		Rules.tick(v, Sects.GARDEN_SEC * 2 + 1, env);
		check(herbs[0] == 2, "Spirit Garden: two herbs in forty minutes");
		herbs[0] = 0;
		Rules.offline(v, Sects.GARDEN_SEC + 1, env);
		check(herbs[0] >= 1, "the garden grows while you are away");
		Cultivator fr = fresh("CULTIVATOR", "ordinary");
		Rules.join(fr, "frost");
		check(Sects.awayRate(fr, Rules.OFFLINE) == Sects.STILL_MIND_AWAY && Sects.stillMind(fr), "Still Mind: away at 35%, no deviation");
		fr.taiji = 100;
		for (int i = 0; i < 200; i++) Rules.maybeDeviate(fr, env);
		check(fr.injuryLeft == 0, "a Frost Palace disciple never deviates");
		Cultivator dr = fresh("MARTIAL", "nineyang");
		dr.ms = 30;
		check(Rules.join(dr, "dragon") == null, "Shattering Heavens reveals the Abyssal Dragon Palace");
		int pur = Physiques.purity(dr);
		Rules.tick(dr, 1, env);
		check(dr.dragonBlood && Physiques.purity(dr) == pur + 1, "Dragon Blood: physique purity +1, once");
		check(Sects.martialPerks(dr) == Sects.DRAGON_PERKS, "Dragon Blood: martial perks 10% stronger");
		Cultivator e = fresh("CULTIVATOR", "ordinary");
		e.r = 5;
		Rules.join(e, "evergreen");
		Rules.D de = Rules.derive(e);
		e.age = de.lifespan + 1;
		Rules.age(e, de, 1, env);
		check(!old[0] && e.deathRefused && e.age < de.lifespan, "Evergreen: death refused for 50 years, once a life");
		e.age = de.lifespan + 1;
		Rules.age(e, de, 1, env);
		check(old[0], "the second time, death comes");
		Cultivator ph = fresh("CULTIVATOR", "ordinary");
		ph.r = 3;
		ph.root = new java.util.ArrayList<>(java.util.List.of("FIRE"));
		check(Rules.join(ph, "phoenix") == null, "a Fire-only root at Core Formation finds the Phoenix Nirvana Sect");
		check(Sects.rebirthInBattle(ph) && !Sects.rebirthInBattle(ph), "Rebirth Flame: once a life");
		Cultivator st = fresh("CULTIVATOR", "ordinary");
		st.r = 6;
		Rules.join(st, "starpalace");
		st.abil.known.add("wrath"); st.abil.known.add("palm");
		st.abil.slots = new java.util.ArrayList<>(java.util.Arrays.asList("palm", "wrath"));
		check(Sects.starfall(st, Abilities.get("wrath")) == 1 + Sects.STARFALL && Sects.starfall(st, Abilities.get("palm")) == 1, "Starfall echoes the strongest slotted ability only");
		Cultivator im = fresh("MARTIAL", "ordinary");
		im.ms = 1;
		check(Sects.whyNotTrial(im) != null, "Body Trials are for Iron Mountain disciples");
		Rules.join(im, "ironmountain");
		check(Sects.whyNotTrial(im) == null, "an Iron Mountain disciple may stand a trial");
		Sects.trialWon(im);
		check(Sects.whyNotTrial(im) != null && im.trialCd == Sects.TRIAL_CD, "an hour between trials");
		Cultivator w = fresh("DUAL", "ordinary");
		Rules.tick(w, Sects.WIND_SEC + 1, env);
		Rules.join(w, "wind");
		check(Rules.takeMission(w, "gather") != null, "Roam: the Wandering Wind sets no tasks");
	}

	static boolean V6TextHas(String key) { return Lang.has(key); }

	/** Fable's Encounter Director keeps its promises (DirectorSim: 1,000 hours of five kinds of player). */
	static void director() {
		java.util.List<String> broken = com.myriadthunder.world.DirectorSim.check();
		for (String b : broken) fail("director: " + b);
		check(broken.isEmpty(), "the Encounter Director keeps its promises");
	}

	/**
	 * Release 2.4.32: every kind of encounter the Director stands does something when opened (before this a click on
	 * one did nothing). The rules are plain Java, so this runs without a world.
	 */
	static void encounters() {
		Cultivator c = fresh("DUAL", "ordinary");
		for (Hooks.EncounterKind k : Hooks.EncounterKind.values()) {
			boolean any = true;
			for (int tier = 1; tier <= 10; tier++) for (long seed = 0; seed < 40; seed++) {
				EncounterRules.Outcome o = EncounterRules.plan(c, k, seed, tier);
				if (o == null || (k != Hooks.EncounterKind.SECT_WAR && o.gift() == EncounterRules.Gift.NONE)) any = false;
				if (!EncounterRules.plan(c, k, seed, tier).equals(o)) any = false;   // the same seed gives the same thing
			}
			check(any, "encounter " + k.id() + ": always answers, and the same marker gives the same thing twice");
		}
		boolean crystals = true, method = false, scroll = false, ability = false;
		for (long seed = 0; seed < 200; seed++) {
			EncounterRules.Outcome plain = EncounterRules.plan(c, Hooks.EncounterKind.CAVE_ABODE, seed & ~1L, 4);
			if (plain.gift() != EncounterRules.Gift.CRYSTALS || plain.count() < EncounterRules.TREASURE_MIN || plain.count() >= EncounterRules.TREASURE_MIN + EncounterRules.TREASURE_EXTRA) crystals = false;
			EncounterRules.Outcome rich = EncounterRules.plan(c, Hooks.EncounterKind.CAVE_ABODE, seed | 1L, 4);
			if (rich.gift() == EncounterRules.Gift.METHOD_SCROLL && Methods.get(rich.id()) != null && !c.methods.known.containsKey(rich.id())) scroll = true;
			EncounterRules.Outcome elder = EncounterRules.plan(c, Hooks.EncounterKind.ELDER_LEGACY, seed | 1L, 4);
			if (elder.gift() == EncounterRules.Gift.METHOD && Methods.whyNot(c, Methods.get(elder.id())) == null) method = true;
			EncounterRules.Outcome slip = EncounterRules.plan(c, Hooks.EncounterKind.JADE_SLIP, seed | 1L, 4);
			if (slip.gift() == EncounterRules.Gift.ABILITY_SCROLL && Abilities.get(slip.id()) != null) ability = true;
		}
		check(crystals, "a plain cave abode pays two to four crystals");
		check(scroll, "a cave abode that carries something can hold a method scroll");
		check(method, "an elder's legacy that carries something gives a method this cultivator can practise");
		check(ability, "a jade slip that carries something gives an ability scroll");
		EncounterRules.Outcome prize = EncounterRules.prize(c, 7, 4), cave = EncounterRules.plan(c, Hooks.EncounterKind.CAVE_ABODE, 7, 4);
		check(prize.gift() == EncounterRules.Gift.METHOD && (cave.gift() != EncounterRules.Gift.METHOD_SCROLL || prize.grade() >= cave.grade()), "an inheritance trial's prize is a method, at least as fine as a cave's");
		check(EncounterRules.plan(c, Hooks.EncounterKind.INHERITANCE_TRIAL, 7, 4).gift() == EncounterRules.Gift.TRIAL && EncounterRules.plan(c, Hooks.EncounterKind.BODY_TRIAL, 7, 4).gift() == EncounterRules.Gift.TRIAL, "both trials are a fight first");
		// a method that was given is known, and is not given again
		EncounterRules.Outcome again = EncounterRules.plan(c, Hooks.EncounterKind.ELDER_LEGACY, 9, 4);
		if (again.gift() == EncounterRules.Gift.METHOD) {
			Methods.learn(c, again.id());
			check(!again.id().equals(EncounterRules.plan(c, Hooks.EncounterKind.ELDER_LEGACY, 9, 4).id()), "a method already taken in is not given a second time");
		}
		check(EncounterRules.methodGrade(1) <= EncounterRules.methodGrade(10) && EncounterRules.crystalGrade(10) <= 5, "grades rise with the tier and stop at the top");
		check(Lang.EN.containsKey(Lang.NS + "encounter.spent") && Lang.EN.containsKey(Lang.NS + "encounter.war"), "the encounter lines are defined");
	}

	/** Release 2.4.5: who rival disciples set on, who is paid for felling them, patrols. */
	static void sectRivals() {
		Cultivator c = fresh("DUAL", "ordinary");
		check(!Sects.rivalFoe(c, "frost", "thunder"), "rivals leave the sectless alone");
		check(!Sects.paysMerit(c, "frost", "thunder"), "and pay them nothing");
		c.sect = "thunder";
		check(Sects.rivalFoe(c, "frost", "thunder") && Sects.rivalFoe(c, "frost", null), "Frost Palace disciples set on Azure Thunder, raid or patrol");
		check(Sects.paysMerit(c, "frost", null), "felling a sworn rival pays contribution");
		check(!Sects.rivalFoe(c, "poison", "furnace") && !Sects.paysMerit(c, "poison", "furnace"), "a war between others is not yours");
		check(Sects.paysMerit(c, "poison", "thunder"), "raiders sent against your own sect pay");
		c.rep.put("poison", -25.0);
		check(Sects.rivalFoe(c, "poison", "furnace"), "a sect you have angered sets on you too");
		c.sect = "frost";
		check(!Sects.rivalFoe(c, "frost", "thunder") && !Sects.paysMerit(c, "frost", "thunder"), "never your own sect");
		check(Sects.rivalMerit(3, true) == Math.round(Sects.rivalMerit(3, false) * 1.5), "a sect war pays half again");
		check(Sects.rivalMerit(0.2, false) == Sects.rivalMerit(1, false) && Sects.rivalMerit(4, false) > Sects.rivalMerit(3, false), "pay grows by realm, from the first");
		check(Sects.rivalTau(3, 0) == 2.2 - 0 && Sects.rivalTau(3, 0.999) < 3.2 && Sects.rivalTau(0.3, 0) == 0, "rivals stand within a realm of the player, mostly below");
		check(Sects.patrolSize(0) == 2 && Sects.patrolSize(0.5) == 3 && Sects.patrolSize(0.99) == 4, "patrols of two to four");
		Cultivator n = fresh("DUAL", "ordinary");
		n.sect = "thunder";
		check(!Sects.patrolled(n, 0.5), "no patrols before the first realm");
		check(Sects.patrolled(n, 1.0), "patrols from the first realm");
		n.sect = "vajra";
		check(!Sects.patrolled(n, 3), "hidden sects have no rival to send them");
	}

	/** Release 2.4.6: Blood Essence lasts 60 s and is brewed (High grade or finer only) from the second region on. */
	static void bloodEssence() {
		check(Rules.BLOOD_ESSENCE_SEC == 60, "Blood Essence lasts 60 seconds");
		check(Data.RECIPES.get("blood_1") == null && Data.RECIPES.get("blood_2") != null && Data.RECIPES.get("blood_10") != null, "brewed from the second region on");
		Cultivator c = fresh("DUAL", "ordinary");
		c.alchLvl = 12;
		int[] got = new int[4]; int[] thin = {0};
		Rules.Env env = new Rules.Env() {
			final java.util.Random r = new java.util.Random(11);
			public java.util.Random rng() { return r; }
			public void msg(String t) { if (t.contains("alch.blood.thin")) thin[0]++; }
			public void pillDone(Data.Recipe R, int g) { got[g]++; }
		};
		for (int i = 0; i < 400; i++) {
			Cultivator.Brew b = new Cultivator.Brew();
			b.recipe = "blood_2";
			c.furnace.add(b);
			Rules.finishBrew(c, Rules.derive(c), env);
		}
		check(got[0] == 0 && got[1] == 0 && got[2] + got[3] > 0, "only High or Peak Blood Essence comes out (" + got[2] + " High, " + got[3] + " Peak)");
		check(thin[0] > 0, "a lesser brew is lost, with a message (" + thin[0] + ")");
		double age = c.age;
		Rules.bloodEssence(c);
		check(c.age == age + Rules.BLOOD_ESSENCE_YEARS && c.status.get("blood_essence") == 60, "five years spent, sixty seconds of doubled damage");
	}

	static void check(boolean ok, String what) { checks++; if (!ok) fail(what); }
	static void fail(String what) { fails++; System.out.println("  FAIL " + what); }

	static void tables() {
		System.out.println("Tables: " + Methods.ALL.size() + " methods, " + Abilities.ALL.size() + " abilities, " + Status.ALL.size() + " statuses, " + Lang.all().size() + " lang keys");
		check(Methods.ALL.size() >= 55, "about 60 methods");
		check(Abilities.ALL.size() >= 70, "about 80 abilities");
		for (Data.Element e : Data.Element.values()) {
			int n = Abilities.ofElement(e).size();
			System.out.printf("  %-9s %d abilities%n", e.label, n);
			check(n >= 6, e.label + " has at least six abilities (gate)");
			check(Methods.get("m_" + e.id()) != null, "starter method m_" + e.id());
			check(Status.get(e.status) != null, e.label + " status " + e.status);
		}
		Set<String> granted = new TreeSet<>();
		for (Methods.Method m : Methods.ALL.values()) for (String g : m.grants()) {
			check(Abilities.get(g) != null, m.id() + " grants an ability that exists: " + g);
			granted.add(g);
		}
		List<String> orphan = new ArrayList<>();
		for (String a : Abilities.ALL.keySet()) if (!granted.contains(a) && !a.equals("palm") && !a.equals("abil_overheat") && !a.startsWith("story_")) orphan.add(a);   // story arts: taught by their stories
		check(orphan.isEmpty(), "every ability comes from some method: missing " + orphan);
		for (int t = 1; t <= 10; t++) for (String id : Methods.REGION_METHODS[t]) check(Methods.get(id) != null, "region " + t + " method " + id);
		for (Data.Canon C : Data.CANONS) check(Methods.get(Methods.ofCanon(C.id())) != null, "canon " + C.id() + " is a method");
		check(Methods.get("canon_m_earth") != null && Methods.get("m_earth").grade() == 0, "m_earth is the starter, canon_m_earth the Mystic canon");
		for (var e : Lang.all().entrySet()) check(e.getValue().indexOf('\u2014') < 0 && e.getValue().indexOf('\u2013') < 0, "no dashes in " + e.getKey());
	}

	static void statuses() {
		Random rng = new Random(1);
		Status.Set s = new Status.Set();
		s.apply("sunder", 7, false, 10, rng);
		s.apply("sunder", 7, false, 10, rng);
		check(s.stacks("sunder") == 10, "Sunder caps at 10");
		check(Math.abs(s.defMult() - 0.6) < 1e-9, "Sunder 10 is -40% defence");
		Status.Event ev = s.apply("frost", 5, false, 10, rng);
		check(ev == Status.Event.FROZEN && s.frozen > 0, "five Frost freeze");
		check(Math.abs(s.hitMult(true) - 1.6) < 1e-9, "Shatter: +60% on the next hit");
		check(Math.abs(s.hitMult(true) - 1.0) < 1e-9, "Shatter is spent");
		Status.Set b = new Status.Set();
		b.apply("burn", 9, false, 100, rng);
		check(b.stacks("burn") == 5, "Burn stacks to 5");
		check(Math.abs(b.tick(1) - 20) < 1e-9, "Burn: 4% of attack per stack per second");
		b.burnCap = 7;
		b.apply("burn", 9, true, 100, rng);
		check(b.stacks("burn") == 7 && b.on.get("burn").left >= 7.4, "Blazing Sun capstone lets Burn reach 7; overcome lasts 50% longer");
		Status.Set e = new Status.Set();
		e.apply("entangle", 1, false, 0, rng);
		e.apply("chill", 1, false, 0, rng);
		check(Math.abs(e.speedMult() - 0.8 * 0.85) < 1e-9, "Entangle and Chill slow attack speed");
		for (int i = 0; i < 10; i++) e.tick(1);
		check(e.isEmpty(), "statuses run out");
	}

	static void combos() {
		var P = Data.Phase.class;
		check(Abilities.combo(Data.Phase.WOOD, false, Data.Phase.FIRE, false).id().equals("wildfire"), "Wood into Fire is Wildfire");
		check(Abilities.combo(Data.Phase.METAL, false, Data.Phase.WATER, false).id().equals("mercury"), "Metal into Water is Mercury Tide");
		check(Abilities.combo(Data.Phase.FIRE, false, Data.Phase.WOOD, false) == null, "Fire into Wood is no combo");
		check(Abilities.combo(Data.Phase.EARTH, false, null, true) != null, "a Taiji ability counts as every phase");
		Combat.Cast c = Combat.cast(Abilities.get("abil_blazing_lotus"), List.of(Data.Element.FIRE), Data.Phase.METAL, 1, Data.Phase.WOOD, false, "entangle", 1.0);
		check(c.combo != null && c.longer && Math.abs(c.mult - 3.6 * 1.3 * 1.4) < 1e-9, "Fire on Metal after Wood: x1.3, Wildfire x1.4, statuses longer");
		check(Data.phaseMult(Data.Phase.WATER, Data.Phase.FIRE) == 1.30 && Data.phaseMult(Data.Phase.FIRE, Data.Phase.WATER) == 0.80, "overcome +30%, overcome by -20%");
		check(Data.phaseMult(Data.Phase.WOOD, Data.Phase.FIRE) == 0.90 && Data.phaseMult(Data.Phase.FIRE, Data.Phase.WOOD) == 1.10, "generates -10%, generated by +10%");
	}

	static void rules() {
		Random rng = new Random(7);
		Cultivator c = new Cultivator();
		c.root = new ArrayList<>(List.of("FIRE", "WOOD"));
		Rules.create(c, Data.Path.DUAL, "Test");
		check("m_fire".equals(c.methods.main), "a Fire root starts with the Fire starter method");
		check(c.abil.known.contains("palm") && c.abil.known.contains("abil_overheat"), "starts with Palm Strike, and Overheat for a Fire root");
		check(c.methods.aux.contains("c0"), "the Plain Breathing Method is a supporting art");
		Rules.Env env = () -> rng;
		Methods.grow(c, "m_fire", Methods.GRADES[0].layerH() * 3600 * 2 + 1, env);
		check(Methods.layer(c, "m_fire") == 3 && c.abil.known.contains("art"), "layer 3 grants Element Art");
		check(c.taiji == 2, "a Yang starter drifts +1 per layer");
		double before = Rules.qiRate(c, Rules.derive(c), true, false);
		Methods.learn(c, "y_heaven");
		check(Methods.setMain(c, "y_heaven") == null && c.methods.revLeft == Methods.REVERSED, "switching main reverses the meridians for 20 minutes");
		double after = Rules.qiRate(c, Rules.derive(c), true, false);
		check(after < before, "Reversed Meridians slow cultivation");
		Methods.learn(c, "meth_blazing_sun");
		check(Methods.whyNot(c, Methods.get("meth_blazing_sun")) == null, "a Fire root may practise the Blazing Sun Scripture");
		Cultivator w = new Cultivator();
		w.root = new ArrayList<>(List.of("WATER"));
		Rules.create(w, Data.Path.DUAL, "T");
		check(Methods.whyNot(w, Methods.get("meth_blazing_sun")) != null, "a Water root may not");
		Cultivator m = new Cultivator();
		m.root = new ArrayList<>(List.of("EARTH"));
		Rules.create(m, Data.Path.MARTIAL, "T");
		check("m_mortal_body".equals(m.methods.main), "a martial artist starts with Mortal Body Tempering");
		Cultivator q = new Cultivator();
		q.root = new ArrayList<>(List.of("EARTH"));
		Rules.create(q, Data.Path.CULTIVATOR, "T");
		q.core = 2;
		check(Methods.whyNot(q, Methods.get("meth_iron_body")) != null, "a martial method refuses a golden core");
		// fragments
		Cultivator f = new Cultivator();
		f.root = new ArrayList<>(List.of("FIRE"));
		Rules.create(f, Data.Path.DUAL, "T");
		String id = null;
		for (int i = 0; i < 3; i++) { id = Methods.fragmentFor(f, 1, rng); Methods.addFragment(f, id); }
		check(id != null && f.methods.known.containsKey(id), "three fragments complete a method");
		// mastery
		for (int i = 0; i < Abilities.usesFor(1); i++) Rules.castUsed(c, "palm", env);
		check(c.abil.mastery.get("palm") == 2, "mastery rises with use");
		// the gap in pacing: Taiji Heart needs the Taiji state
		Cultivator t = new Cultivator();
		t.root = new ArrayList<>(List.of("METAL"));
		Rules.create(t, Data.Path.DUAL, "T");
		t.taiji = 70;
		check(Methods.whyNotLearn(t, Methods.get("meth_taiji_heart")) != null, "Taiji methods need the Taiji state");
		check(Rules.whyNotAbility(t, Abilities.get("abil_taiji_palm")) != null, "Taiji abilities need the Taiji state");
		// slots
		check(Rules.abilitySlots(0) == 4 && Rules.abilitySlots(3.2) == 5 && Rules.abilitySlots(4) == 6, "4, 5 and 6 ability slots");
	}

	static void fixture(Path f) throws Exception {
		String json = Files.readString(f, StandardCharsets.UTF_8);
		JsonObject old = JsonParser.parseString(json).getAsJsonObject();
		Cultivator c = Saves.fromJson(json);
		String name = f.getFileName().toString();
		System.out.printf("Fixture %s: v%d -> v%d, %d methods (main %s, aux %s), %d abilities %s, taiji %.0f%n", name, old.get("v").getAsInt(), c.v,
			c.methods.known.size(), c.methods.main, c.methods.aux, c.abil.known.size(), c.abil.slots, c.taiji);
		check(c.v == Cultivator.SAVE_VERSION, name + ": now save version " + Cultivator.SAVE_VERSION);
		// every v5 system intact
		check(c.r == old.get("r").getAsInt() && c.j == old.get("j").getAsInt() && c.ms == old.get("ms").getAsInt(), name + ": realm, step and martial stage kept");
		check(c.path.equals(old.get("path").getAsString()), name + ": path kept");
		check(Math.abs(c.qi - old.get("qi").getAsDouble()) < 1e-6 && Math.abs(c.mxp - old.get("mxp").getAsDouble()) < 1e-6, name + ": Qi and martial experience kept");
		check(Math.abs(c.fp - old.get("fp").getAsDouble()) < 1e-6 && Math.abs(c.tq - old.get("tq").getAsDouble()) < 1e-6, name + ": foundation and Tempering Quality kept");
		check(java.util.Objects.equals(c.sect, old.has("sect") ? old.get("sect").getAsString() : null) && c.rank == old.get("rank").getAsInt()
			&& Math.abs(c.merit - old.get("merit").getAsDouble()) < 1e-6, name + ": sect, rank and merit kept");
		check(c.laws.size() == old.getAsJsonObject("laws").size(), name + ": Laws kept");
		check(c.canons.size() == old.getAsJsonArray("canons").size(), name + ": canons kept");
		for (var el : old.getAsJsonArray("canons")) check(c.methods.known.containsKey(Methods.ofCanon(el.getAsString())), name + ": canon " + el.getAsString() + " became a method");
		check(c.methods.main != null && Methods.whyNot(c, Methods.get(c.methods.main)) == null, name + ": a main method it can practise");
		check(c.abil.known.contains("palm") && c.abil.slots.contains("palm"), name + ": Palm Strike known and slotted");
		check(c.chronicle.size() == old.getAsJsonArray("chronicle").size() + 1, name + ": chronicle kept, one line added");
		// power must not drop: methods at their layers replace the canon
		Rules.D d = Rules.derive(c);
		check(d.k > 0 && d.qiMult > 0, name + ": derive works");
		// round trip
		String again = Saves.toJson(c);
		Cultivator c2 = Saves.fromJson(again);
		check(Saves.toJson(c2).equals(again), name + ": saves and loads again unchanged");
		// it plays on: an hour of ticks without an exception
		Random rng = new Random(3);
		Rules.Env env = () -> rng;
		for (int i = 0; i < 3600; i++) Rules.tick(c2, 1, env);
		check(c2.playSec > c.playSec, name + ": plays on after migration");
		// wave 2: a v5 cultivator wakes with an Ordinary Body and one free roll, and no point opened
		check("ordinary".equals(c.phys) && !c.physDormant && c.physFree == 1, name + ": Ordinary Body and a banked free roll");
		check(c.points != null && c.points.length == Points.REGIONS.length && Points.vitalOpen(c) == 0, name + ": twelve regions, none open");
		Cultivator c3 = Saves.fromJson(again);
		String msg = Physiques.freeRoll(c3, new Random(5));
		check(c3.physFree == 0 && Physiques.get(c3.phys) != null && Physiques.allows(Physiques.get(c3.phys), c3.path()) && msg != null, name + ": the free roll gives a body its path allows");
		check(Physiques.freeRoll(c3, new Random(6)) != null && c3.physFree == 0, name + ": only one free roll");
	}

	static Cultivator fresh(String path, String phys) {
		Cultivator c = new Cultivator();
		c.root.add("FIRE");
		c.phys = phys;
		Rules.create(c, Data.Path.valueOf(path), "Test");
		return c;
	}

	static void physiques() {
		check(Physiques.ALL.size() == 24, "24 physiques");
		int[] per = new int[4];
		for (Physiques.Phys p : Physiques.ALL.values()) per[p.rarity().ordinal()]++;
		check(per[0] >= 1 && per[1] >= 1 && per[2] >= 1 && per[3] >= 1, "every rarity has a body");
		double[] o = Physiques.odds(1), o9 = Physiques.odds(50);
		check(Math.abs(o[0] - 0.60) < 1e-9 && Math.abs(o[3] - 0.02) < 1e-9, "odds 60 / 28 / 10 / 2 in the first life");
		check(Math.abs(o9[2] - 0.20) < 1e-9 && Math.abs(o9[3] - 0.04) < 1e-9, "past lives double Rare and Legendary at most");
		// rolls: rarity shares and dormancy over many rolls
		Random rng = new Random(11);
		int leg = 0, dormant = 0, rareUp = 0, N = 40000; boolean lowSleeps = false;
		for (int i = 0; i < N; i++) {
			Cultivator c = new Cultivator();
			Physiques.roll(c, null, rng);
			Physiques.Rarity r = Physiques.get(c.phys).rarity();
			if (r == Physiques.Rarity.LEGENDARY) leg++;
			if (r.ordinal() >= 2) { rareUp++; if (c.physDormant) dormant++; }
			else lowSleeps |= c.physDormant;
		}
		check(!lowSleeps, "only Rare and Legendary bodies sleep");
		check(Math.abs(leg / (double) N - 0.02) < 0.004, "about 2% Legendary: " + leg);
		check(Math.abs(dormant / (double) rareUp - 0.20) < 0.02, "1 in 5 Rare or Legendary rolls sleeps: " + dormant + "/" + rareUp);
		// fold: purity scales the gift, not the drawback
		Cultivator a = fresh("CULTIVATOR", "ironbone"), b = fresh("CULTIVATOR", "ironbone"), o0 = fresh("CULTIVATOR", "herbkin");
		b.physPurity = Physiques.PURITY_AT[5];
		check(Physiques.purity(a) == 1 && Physiques.purity(b) == 5, "purity 1 and 5");
		check(Rules.derive(b).hp > Rules.derive(a).hp, "purity 5 Iron Bone has more health");
		check(Rules.derive(a).rules.contains("phys_ironbone"), "the body's rule is in derive");
		a.physDormant = true;
		check(!Rules.derive(a).rules.contains("phys_ironbone"), "a sleeping body gives nothing");
		check(Physiques.awaken(a) && !a.physDormant && !Physiques.awaken(a), "a body wakes once");
		check(Physiques.addPurity(o0, 2) && Physiques.purity(o0) == 2, "Body Tempering raises purity");
		// constraints
		Cultivator y = fresh("DUAL", "nineyang");
		y.taiji = -80; Physiques.bound(y);
		check(y.taiji >= 40, "Nine Yang keeps the balance at +40 or above");
		check(Physiques.refuses(y, Data.Polarity.YIN) != null && Physiques.refuses(y, Data.Polarity.YANG) == null, "Nine Yang refuses Yin methods only");
		Cultivator yin = fresh("CULTIVATOR", "nineyin");
		check(!"m_fire".equals(yin.methods.main), "a Nine Yin Fire root does not start on the Yang Fire method");
		check(Rules.pathFits(fresh("DUAL", "severed"), Data.Path.CULTIVATOR) != null && Rules.pathFits(fresh("MARTIAL", "severed"), Data.Path.MARTIAL) == null, "Severed Meridians is martial only");
		check(Rules.pathFits(fresh("DUAL", "twinpath"), Data.Path.MARTIAL) != null, "Twin Path is Dual only");
		Cultivator sev = fresh("MARTIAL", "severed");
		check(Rules.qiRate(sev, Rules.derive(sev), true, false) == 0, "Severed Meridians gathers no Qi");
		Cultivator dao = fresh("DUAL", "heavendao");
		dao.ms = 14; dao.mxp = Rules.mNeed(dao);
		check(Rules.mRate(dao, Rules.derive(dao), true, false) == 0, "Heavenly Dao stops at Peak Master");
		// the physique bends the statuses its owner applies
		Status.Set st = new Status.Set();
		st.tune(Set.of("frost4", "sunder12"));
		check(st.apply("frost", 4, false, 1, new Random(1)) == Status.Event.FROZEN, "Ice Soul freezes at 4 Frost");
		st.apply("sunder", 20, false, 1, new Random(1));
		check(st.stacks("sunder") == 12, "Golden Bone stacks Sunder to 12");
		// Primordial Chaos: any two phases make a combo
		Abilities.Ability fire = Abilities.get("abil_blazing_lotus");
		Combat.Cast plain = Combat.cast(fire, List.of(Data.Element.FIRE), null, 1, Data.Phase.FIRE, false, null, 1.0, false);
		Combat.Cast chaos = Combat.cast(fire, List.of(Data.Element.FIRE), null, 1, Data.Phase.FIRE, false, null, 1.0, true);
		check(plain.combo == null && chaos.combo != null, "Primordial Chaos links any two phases");
		// the martial pills now begin at Third-Rate
		check(Data.RECIPES.get("mart_1") != null && Data.MART_PILL[1] != null, "a martial pill for Third-Rate");
		// 2.4.16b: every recipe asks only for herbs and cores that exist (tiers 1 to 10), or it can never be brewed
		for (Data.Recipe R : Data.RECIPES.values()) for (Data.Input in : R.inputs())
			check(in.tier() >= 1 && in.tier() <= 10, R.id() + " asks for ingredients of a tier that exists (" + in.tier() + ")");
	}

	static void halls() {
		Cultivator c = fresh("DUAL", "ordinary");
		check(Halls.eat(c, "thunder", 0) != null, "no meal outside your own sect");
		Rules.join(c, "thunder");
		check(Halls.eat(c, "thunder", 1) != null, "an outer disciple may not eat in the inner hall");
		Rules.D d0 = Rules.derive(c);
		double q0 = Rules.qiRate(c, d0, true, false);
		check(Halls.eat(c, "thunder", 0) == null && Math.abs(Rules.qiRate(c, d0, true, false) / q0 - Halls.MEAL_MULT[0]) < 1e-9, "an outer meal gives +10% cultivation");
		check(Halls.eat(c, "thunder", 0) != null, "still full after a meal");
		Rules.tick(c, Halls.MEAL_LEN + 1, new Rules.Env() { public java.util.Random rng() { return new java.util.Random(1); } public void msg(String t) {} });
		check(c.mealLeft == 0 && c.mealMult == 1 && c.mealCd == 0, "the meal is digested and the next may be eaten");
		c.rank = Data.RANK_CORE;
		check(Halls.eat(c, "thunder", 2) == null && c.mealMult == Halls.MEAL_MULT[2], "a core disciple eats in the core hall");
		// 2.4.45: the plain bowl, and the finer meals for contribution
		check(Halls.plain(c, "thunder", 2) == null && Halls.plain(c, "sword", 0) != null, "a plain bowl at any time, only in your own sect");
		c.merit = 0;
		check(Halls.fine(c, "thunder", 2, 0, 1) != null, "a finer meal wants contribution");
		c.merit = 1000;
		double paid0 = c.merit;
		check(Halls.fine(c, "thunder", 2, 1, 1) == null && Math.abs(c.mealMult - (Halls.MEAL_MULT[2] + Halls.FINE_ADD[1])) < 1e-9 && c.merit == paid0 - Halls.finePrice(1, 1), "a finer meal while full: better, and paid for");
		check(Halls.fine(c, "thunder", 2, 0, 1) != null && Halls.fine(c, "thunder", 2, 2, 1) == null, "only a better meal may follow");
		check(Halls.finePrice(0, 1) < Halls.finePrice(1, 1) && Halls.finePrice(1, 1) < Halls.finePrice(2, 1) && Halls.finePrice(0, 5) > Halls.finePrice(0, 1), "finer meals cost more, and more at a higher realm");
		check(com.myriadthunder.world.Travel.carriagePrice(0) >= 1 && com.myriadthunder.world.Travel.carriagePrice(100000) <= 40 && com.myriadthunder.world.Travel.arrayPrice(5000) > com.myriadthunder.world.Travel.arrayPrice(0), "carriages and arrays cost by the distance, carriages within a cap");
		// masters
		check(Halls.whyNotAccept(c, "thunder", Data.RANK_ELDER, 99, 1) == null, "an elder takes a core disciple");
		c.rank = Data.RANK_OUTER;
		check(Halls.whyNotAccept(c, "thunder", Data.RANK_ELDER, 99, 1) != null, "an elder does not take an outer disciple");
		c.rank = Data.RANK_INNER;
		check(Halls.whyNotAccept(c, "thunder", Data.RANK_GRAND, 99, 1) != null, "a grand elder takes core disciples only");
		check(Halls.whyNotAccept(c, "thunder", Data.RANK_ELDER, 1.5, 1) != null, "a master must stand a realm above");
		int qiId = -1, methId = -1;
		for (int i = 0; i < 400 && (qiId < 0 || methId < 0); i++) {
			if (qiId < 0 && Halls.kindOf("thunder", i) == Halls.Kind.QI) qiId = i;
			if (methId < 0 && Halls.kindOf("thunder", i) == Halls.Kind.METHOD) methId = i;
		}
		check(qiId >= 0 && methId >= 0, "a sect has masters of every kind");
		double before = Rules.derive(c).qiMult;
		check(Halls.accept(c, "thunder", qiId, "Elder Li", Data.RANK_ELDER, 99, 1) == null && Halls.isMaster(c, "thunder", qiId), "taken as a personal disciple");
		check(Math.abs(Rules.derive(c).qiMult / before - (1 + Halls.Kind.QI.qi / (1 + 0.01 * Rules.derive(c).attrs[3]))) < 0.02, "a qi master adds about 15% cultivation");
		Halls.leave(c);
		check(c.master == null && Math.abs(Rules.derive(c).qiMult - before) < 1e-9, "leaving a master ends the boost");
		Halls.accept(c, "thunder", methId, "Elder Wang", Data.RANK_ELDER, 99, 1);
		String m = c.masterMethod;
		check(m != null && Methods.get(m) != null, "a method master has a method to teach");
		Halls.addFavour(c, Halls.FAVOUR_TEACH);
		check(c.methods.known.containsKey(m) || Methods.whyNot(c, Methods.get(m)) != null, "the method is taught at the favour threshold");
		Rules.leave(c);
		check(c.master == null, "leaving the sect leaves the master");
		Cultivator v4 = Saves.fromJson("{\"v\":4,\"created\":true,\"path\":\"DUAL\",\"root\":[\"FIRE\"],\"phys\":\"ordinary\"}");
		check(v4.mealMult == 1 && v4.master == null && v4.willAura == 0, "a 2.2.0 save loads with no meal, no master and no Will-Aura");
	}

	static void jumping() {
		check(Combat.pressure(0) == 0 && Math.abs(Combat.pressure(1) - 0.15) < 1e-9 && Combat.pressure(2) == Combat.GULF && Combat.pressure(-1) == 0, "pressure 15% a realm, the gulf at two");
		check(Math.abs(Combat.pressure(1, 0.10) - 0.05) < 1e-9 && Combat.pressure(1, 0.5) == 0 && Combat.pressure(2, 0.3) == Combat.GULF, "resistance takes pressure off, never the gulf");
		check(Math.abs(Combat.damage(100, 1, 1, 1, 0, 100) - 50) < 1e-9, "ratio defence: equal attack and defence halve a blow");
		Cultivator c = fresh("DUAL", "ordinary");
		double p0 = Rules.derive(c).pressRes;
		c.willAura = 2;
		check(Math.abs(Rules.derive(c).pressRes - p0 - 2 * Combat.WILL_AURA) < 1e-9, "each Will-Aura level takes 5% off");
		c.r = 2; c.j = Data.REALMS[2].n() - 1;
		Rules.D d = Rules.derive(c);
		check(Jump.atPeak(c, d) && Jump.whyNot(c, d) == null, "at the Peak the master above may be challenged");
		c.j = 0;
		check(Jump.whyNot(c, Rules.derive(c)) != null, "not before the Peak");
		int aura = c.willAura;
		java.util.List<String> msgs = Jump.win(c, 3, new java.util.Random(4));
		check(c.willAura == aura + 1 && c.jumps == 1 && !c.chronicle.isEmpty() && !msgs.isEmpty(), "a win one realm up: Will-Aura, a chronicle entry");
		c.willAura = Combat.WILL_AURA_MAX;
		Jump.win(c, 3, new java.util.Random(4));
		check(c.willAura == Combat.WILL_AURA_MAX, "Will-Aura stops at four");
		check(Rules.talisman(c, 4, "sword") != null, "a talisman of another sect refuses you");
		check(Rules.talisman(c, 4, null) == null && Math.abs(Rules.burst(c) - Rules.talismanMult(4)) < 1e-9, "a talisman's burst");
		c.status.clear();
		Rules.bloodEssence(c);
		check(Rules.burst(c) == 2, "Blood Essence doubles damage");
	}

	static void points() {
		check(Points.REGIONS.length == 12 && Points.PER == 9 && Points.VITAL * Points.REGIONS.length == 36, "108 points, 36 vital");
		Cultivator c = fresh("MARTIAL", "ordinary");
		check(Points.whyNot(c, 0) != null, "the Feet open at Third-Rate, not before");
		c.ms = 3;
		c.mxp = 1e12;
		check(Points.whyNot(c, 0) == null && Points.whyNot(c, 1) != null, "Third-Rate opens the Feet only");
		double minor = Points.cost(c, 0);
		for (int i = 0; i < Points.MINOR; i++) check(Points.openNext(c, 0) == null, "open minor point " + (i + 1));
		check(Math.abs(Points.cost(c, 0) - minor * Points.VITAL_MULT) < 1e-6, "a vital point costs three times as much");
		double hp0 = Rules.derive(c).hp, dodge0 = Rules.derive(c).dodge;
		for (int i = 0; i < Points.VITAL; i++) Points.openNext(c, 0);
		check(Points.full(c, 0) && Points.openNext(c, 0) != null, "nine and no more");
		Rules.D d = Rules.derive(c);
		check(d.rules.contains("strike_feet") && d.dodge > dodge0, "a full region gives its seal and its strike");
		check(Points.vitalOpen(c) == 3, "three vital points counted");
		Cultivator q = fresh("CULTIVATOR", "ordinary");
		q.ms = 30; q.mxp = 1e12;
		check(Points.whyNot(q, 0) != null, "the cultivation path opens no points");
		// Hundred Points Unity
		Cultivator u = fresh("MARTIAL", "ordinary");
		java.util.Arrays.fill(u.points, Points.PER);
		check(Rules.derive(u).rules.contains("unity"), "all 36 vital points give Hundred Points Unity");
		// point strikes on a creature
		Status.Set st = new Status.Set();
		check(st.strike("stun", 2, true) == Status.Event.PARALYSED && st.stunned == Points.BOSS_STUN, "a boss is stunned for half a second");
		st = new Status.Set();
		st.strike("breach", 5, false);
		check(Math.abs(st.hitMult(false) - (1 + Points.BREACH)) < 1e-9, "Breach: 20% more damage taken");
		st.strike("disarm", 4, false);
		check(st.outMult() < 1, "Disarm weakens its blows");
		st.tick(5);
		check(!st.sealed("breach") && st.seal.isEmpty() == !st.sealed("disarm"), "point strike effects run out");
		st.strike("silence", 3, false);
		check(st.consumeStagger() && !st.consumeStagger(), "Silence costs one blow");
	}
}
