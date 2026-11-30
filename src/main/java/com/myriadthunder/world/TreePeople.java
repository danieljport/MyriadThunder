package com.myriadthunder.world;

import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.EstateSeats;
import com.myriadthunder.core.Families;
import com.myriadthunder.core.FamilyMet;
import com.myriadthunder.core.FamilyText;
import com.myriadthunder.core.FamilyTrees;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.TitleText;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * 2.5.1.7: tree people in the world: whose pid a member is, their title, and their own talk line.
 *
 * OWNER: WP-K (release design w517/design.md, section 3.5 item 3, D-T2, D-T3, D-T7).
 *
 * The rules that keep old worlds as they were: a title or a talk line comes only from a member's own pid (m.pid, written at
 * siting in a seatsV 4 world and on the Emperor at generation 21), so no old world's tag or talk changes. In an old world a
 * member resolves to a tree person by name and sex within its own family (pidOf), and that is used only for the meeting bits
 * and the Codex states. A per-world tree person (a nameless family of a seatsV 4 world: age and rel set by NamelessTree, no pid)
 * says a line of the role bank (myriadthunder.person.anon.line.&lt;role&gt;.&lt;k&gt;); old worlds' members never carry age or rel.
 * The lines are client-only lang keys (tools/v6/lang_extra/99-people-keys.json); each is sent with the old role line as its
 * first argument, which the client shows when it does not know the key (V6Client.t).
 */
public final class TreePeople {
	private TreePeople() {}

	public static final String P = Lang.NS + "person.";
	/** The role bank's roles and lines per role (D-T2). */
	static final String[] ROLES = {"head", "partner", "heir", "elder", "young", "child"};
	static final int BANK = 8;
	/** † Below this age a per-world person speaks as a child, below YOUNG as the young. */
	static final int CHILD = 16, YOUNG = 40;

	/** The lang key of a pid's own talk line (myriadthunder.person.murong.6.line). */
	public static String lineKey(String pid) { return P + FamilyTrees.houseOf(pid) + "." + FamilyTrees.index(pid) + ".line"; }
	/** The lang key of a pid's paragraph. */
	public static String descKey(String pid) { return P + FamilyTrees.houseOf(pid) + "." + FamilyTrees.index(pid) + ".desc"; }
	/** The lang key of a pid's physical description (WP-D's 98-people-looks-keys.json). */
	public static String looksKey(String pid) { return P + FamilyTrees.houseOf(pid) + "." + FamilyTrees.index(pid) + ".looks"; }
	/** The lang key of a branch's (or a nameless example's) paragraph on its fold. */
	public static String treeTextKey(String familyId) { return Lang.NS + "tree." + familyId + ".text"; }
	/** The Codex page of a house. */
	public static String page(String house) { return "family." + house; }

	/** m.pid, else (old worlds) FamilyTrees.fixedByName within the member's family; null when unresolved. Used only for met bits and the Codex. */
	public static String pidOf(WorldData.Site s, Roster.Member m) {
		if (m == null) return null;
		if (m.pid != null) return m.pid;
		if (s == null || !"family".equals(s.kind) || m.name == null) return null;
		String family = s.branch != null ? s.branch : s.house;
		return family == null ? null : FamilyTrees.fixedByName(family, m.name, m.female);
	}

	/** A tree person's name tag; non-null only when m.pid != null, so no old world's tag changes. Hooked in People.title. */
	public static String title(WorldData.Site s, Roster.Member m) {
		if (m == null || m.pid == null || m.title == null) return null;
		String en = TitleText.en(m.title);
		return en == null ? null : Lang.t(TitleText.FMT, en, m.name);
	}

	/**
	 * Says a tree person's own line (Lang.k(lineKey, roleLine)) and returns true when m.pid != null; in every case where pidOf
	 * resolves it records the meeting and the Codex state. Returns false (the old role line follows) when m.pid == null, except
	 * for a per-world tree person of a seatsV 4 world, who says a role-bank line instead.
	 * roleLine is the line the member would say otherwise (null for a head or the Emperor). Hooked in SectLife.familyTalk and townTalk.
	 */
	public static boolean greet(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t, String roleLine) {
		if (c == null || s == null || m == null || t == null) return false;
		String pid = pidOf(s, m);
		if (pid != null) meet(c, pid);
		String fallback = roleLine == null ? "" : roleLine;
		if (m.pid != null) { t.say(Lang.k(lineKey(m.pid), fallback)); return true; }
		if (perWorld(s, m)) { t.say(bankLine(s, m, fallback)); return true; }
		return false;
	}

	/** Records a meeting: the person's bit, the house's page at MET, and UNDERSTOOD at half its main seat met (†). True when the person is new. */
	public static boolean meet(Cultivator c, String pid) {
		FamilyTrees.Person who = FamilyTrees.person(pid);
		if (c == null || who == null) return false;
		boolean fresh = FamilyMet.meet(c, pid);
		FamilyTrees.Family f = FamilyTrees.family(who.h());
		String house = f == null ? null : f.house();
		if (house == null || Codex.get(page(house)) == null) return fresh;
		Codex.note(c, page(house), Codex.MET);
		if (understood(c, house)) Codex.note(c, page(house), Codex.UNDERSTOOD);
		return fresh;
	}

	/** At least half of the people at the house's main seat (its own household in the trees) met (†, D-T4). */
	public static boolean understood(Cultivator c, String house) {
		List<FamilyTrees.Person> hh = FamilyTrees.household(house);
		if (hh.isEmpty()) return false;
		int met = 0;
		for (FamilyTrees.Person x : hh) if (FamilyMet.met(c, x.i())) met++;
		return 2 * met >= hh.size();
	}

	/** A per-world tree person: a nameless family's member of a seatsV 4 world (NamelessTree writes age and rel; no old world has either). */
	static boolean perWorld(WorldData.Site s, Roster.Member m) {
		return m.pid == null && m.age != null && m.rel != null && "family".equals(s.kind) && s.house == null;
	}

	/** The rel keys of a per-world member: f, m, p to member ids. */
	static Map<String, Integer> rel(Roster.Member m) {
		Map<String, Integer> out = new LinkedHashMap<>();
		if (m.rel == null) return out;
		for (String part : m.rel.split(",")) {
			int k = part.indexOf('=');
			if (k <= 0) continue;
			try { out.putIfAbsent(part.substring(0, k).trim(), Integer.parseInt(part.substring(k + 1).trim())); } catch (NumberFormatException ignored) {}
		}
		return out;
	}

	static Roster.Member byId(WorldData.Site s, Integer id) {
		if (id == null || s.roster == null) return null;
		for (Roster.Member o : s.roster) if (o.id == id) return o;
		return null;
	}

	/** The role-bank role of a per-world person. */
	static String bankRole(WorldData.Site s, Roster.Member m) {
		if (m.rank == Data.RANK_LEADER) return "head";
		Roster.Member head = Roster.leader(s.roster);
		Integer partner = rel(m).get("p");
		if (head != null && partner != null && partner == head.id) return "partner";
		if ("heir".equals(m.role)) return "heir";
		int age = m.age == null ? 30 : m.age;
		return age < CHILD ? "child" : age < YOUNG ? "young" : "elder";
	}

	/** The kin a per-world person names (%2$s): the head's partner or heir, a partner's head, a child's parent, an elder's head. */
	static String kinName(WorldData.Site s, Roster.Member m, String role) {
		Roster.Member head = Roster.leader(s.roster);
		Map<String, Integer> r = rel(m);
		List<Roster.Member> want = new ArrayList<>();
		switch (role) {
			case "head" -> {
				want.add(byId(s, r.get("p")));
				if (s.roster != null) for (Roster.Member o : s.roster) if ("heir".equals(o.role)) want.add(o);
			}
			case "partner", "elder" -> { want.add(head); if (s.roster != null) for (Roster.Member o : s.roster) if ("heir".equals(o.role)) want.add(o); }
			default -> { want.add(byId(s, r.get("m"))); want.add(byId(s, r.get("f"))); want.add(head); }
		}
		if (s.roster != null) want.addAll(s.roster);
		for (Roster.Member o : want) if (o != null && o != m && !o.dead && o.name != null) return o.name;
		return head != null && head.name != null ? head.name : "";
	}

	static String surname(WorldData.Site s) {
		if (s.family != null) return s.family;
		Roster.Member head = Roster.leader(s.roster);
		return head == null || head.name == null ? "" : head.name.split(" ")[0];
	}

	/** A per-world person's line of the role bank: fixed by the site and member id, so the same person always says the same. */
	static String bankLine(WorldData.Site s, Roster.Member m, String fallback) {
		String role = bankRole(s, m);
		int k = Math.floorMod((s.id == null ? 0 : s.id.hashCode()) * 31 + m.id, BANK);
		return Lang.k(P + "anon.line." + role + "." + k, fallback, kinName(s, m, role), surname(s));
	}

	/* ------------------------------------------------------------------ the self test (gradlew coretest) */

	/** Run from coretest: the rules on synthetic sites, and the coverage of the text files. */
	public static void selfTest(BiConsumer<Boolean, String> check) {
		rules(check);
		text(check);
	}

	static WorldData.Site site(String kind, String house, String branch) {
		WorldData.Site s = new WorldData.Site();
		s.id = "test_" + kind + "_" + (branch != null ? branch : house);
		s.kind = kind;
		s.house = house;
		s.branch = branch;
		s.roster = new ArrayList<>();
		return s;
	}

	static Roster.Member member(int id, String name, boolean female, String role, int rank) {
		Roster.Member m = new Roster.Member();
		m.id = id; m.name = name; m.female = female; m.role = role; m.rank = rank;
		return m;
	}

	static void rules(BiConsumer<Boolean, String> check) {
		FamilyTrees.Person zhan = FamilyTrees.person(FamilyTrees.family("murong").head());
		WorldData.Site mu = site("family", "murong", null);
		Roster.Member head = member(0, zhan.n(), zhan.f(), zhan.f() ? "matriarch" : "patriarch", Data.RANK_LEADER);
		mu.roster.add(head);
		// titles: only from a pid
		Roster.Member cook = member(1, "Murong Test", false, "kin", 0);
		cook.title = "cook";
		check.accept(title(mu, cook) == null, "TreePeople: no tree title without a pid, even with a title slug (old worlds keep their tags)");
		cook.pid = "murong:99";
		check.accept("Cook Murong Test".equals(title(mu, cook)), "TreePeople: a pid member with a slug is tagged '<Title> <Name>' (" + title(mu, cook) + ")");
		cook.title = null;
		check.accept(title(mu, cook) == null, "TreePeople: a pid member without a slug keeps the old tag (title null)");
		cook.title = "no_such_slug";
		check.accept(title(mu, cook) == null, "TreePeople: an unknown slug gives no tag");
		check.accept(title(mu, null) == null && pidOf(mu, null) == null, "TreePeople: no member, no title or pid");
		Roster.Member pidded = member(2, "Anyone", false, "kin", 0);
		pidded.pid = "murong:7";
		check.accept("murong:7".equals(pidOf(mu, pidded)), "TreePeople: pidOf is the member's own pid when set");
		// old worlds: by name and sex within the member's one family
		check.accept(zhan.i().equals(pidOf(mu, head)), "TreePeople: an old world's head resolves by name and sex (" + zhan.n() + " = " + pidOf(mu, head) + ")");
		check.accept(pidOf(mu, member(3, zhan.n(), !zhan.f(), "kin", 0)) == null, "TreePeople: the other sex does not resolve");
		check.accept(pidOf(site("family", "ouyang", null), head) == null, "TreePeople: another family's name does not resolve");
		check.accept(pidOf(site("town", "murong", null), head) == null, "TreePeople: only family sites resolve by name");
		FamilyTrees.Person qw = null;
		for (FamilyTrees.Person x : FamilyTrees.members("qiao_b4")) if ("Qiao Wei".equals(x.n()) && x.a()) qw = x;
		Roster.Member qiao = member(0, "Qiao Wei", qw != null && qw.f(), "patriarch", Data.RANK_LEADER);
		check.accept(qw != null && qw.i().equals(pidOf(site("family", "qiao", "qiao_b4"), qiao)), "TreePeople: Qiao Wei resolves within qiao_b4 (" + (qw == null ? null : qw.i()) + ")");
		check.accept(pidOf(site("family", "qiao", null), qiao) == null, "TreePeople: the dead Qiao Wei of the main house is never resolved");
		FamilyTrees.Person yin = FamilyTrees.person(FamilyTrees.family("wen").head());
		check.accept(yin != null && "Wen Yin".equals(yin.n()) && yin.f(), "TreePeople: the trees' Wen Yin is a woman");
		check.accept(pidOf(site("family", "wen", null), member(0, "Wen Yin", false, "patriarch", Data.RANK_LEADER)) == null, "TreePeople: a 2.5.1.6 world's Wen Yin (a patriarch) is not resolved");
		check.accept(yin.i().equals(pidOf(site("family", "wen", null), member(0, "Wen Yin", true, "matriarch", Data.RANK_LEADER))), "TreePeople: a matriarch Wen Yin is");
		WorldData.Site cap = site("capital", null, null);
		Roster.Member emp = member(5, "Li Wei", false, "emperor", 0);
		cap.roster.add(emp);
		check.accept(pidOf(cap, emp) == null && pidOf(cap, member(5, "The Emperor", false, "emperor", 0)) == null, "TreePeople: an old world's Emperor is not resolved");
		check.accept(title(cap, emp) == null, "TreePeople: an old world's Emperor keeps his tag");
		// greet: old world, a match records the meeting and says nothing of its own
		Cultivator c = new Cultivator();
		SectLife.Talk t = new SectLife.Talk("x", "y");
		boolean spoke = greet(null, c, mu, head, t, null);
		check.accept(!spoke && t.lines.isEmpty() && FamilyMet.met(c, zhan.i()) && Codex.state(c, page("murong")) == Codex.MET, "TreePeople: an old world's named head is met (page MET) and speaks the old lines");
		Cultivator c2 = new Cultivator();
		t = new SectLife.Talk("x", "y");
		Roster.Member stranger = member(4, "Murong Nobody", false, "kin", 0);
		spoke = greet(null, c2, mu, stranger, t, "old line");
		check.accept(!spoke && t.lines.isEmpty() && c2.met == null && Codex.state(c2, page("murong")) == 0, "TreePeople: an unmatched old-world member records nothing (met stays null)");
		Cultivator c3 = new Cultivator();
		t = new SectLife.Talk("x", "y");
		Roster.Member old = member(4, "Old Kin", false, "kin", 0);
		old.age = 30;   // age alone (no rel) is not a per-world person
		spoke = greet(null, c3, site("family", null, null), old, t, "old line");
		check.accept(!spoke && t.lines.isEmpty() && c3.met == null, "TreePeople: a nameless family's member without rel speaks the old line");
		// greet: a tree person says their own line with the old one as its fallback
		t = new SectLife.Talk("x", "y");
		spoke = greet(null, c, mu, pidded, t, "\u0001" + TitleText.SAY + "kin\u0002Murong");
		String[] parts = t.lines.isEmpty() ? new String[0] : Lang.parts(t.lines.get(0));
		check.accept(spoke && t.lines.size() == 1 && parts.length == 2 && "myriadthunder.person.murong.7.line".equals(parts[0]) && parts[1].startsWith("\u0001" + TitleText.SAY + "kin"),
			"TreePeople: a tree person says Lang.k(their line, the old role line) (" + String.join("|", parts) + ")");
		check.accept(FamilyMet.met(c, "murong:7") && FamilyMet.count(c, "murong") == 2, "TreePeople: a tree person is met");
		Roster.Member emperor = member(5, "The Emperor", false, "emperor", 0);
		emperor.pid = "xuan:9";
		t = new SectLife.Talk("x", "y");
		check.accept(greet(null, c, cap, emperor, t, null) && t.lines.size() == 1 && Lang.parts(t.lines.get(0))[0].equals("myriadthunder.person.xuan.9.line")
			&& Codex.state(c, page("xuan")) == Codex.MET, "TreePeople: the crowned Emperor says his own line and opens House Xuan's page");
		// understood: half the main seat
		Cultivator u = new Cultivator();
		List<FamilyTrees.Person> hh = FamilyTrees.household("murong");
		for (int i = 0; i < hh.size(); i++) {
			meet(u, hh.get(i).i());
			boolean half = 2 * (i + 1) >= hh.size();
			if (half != (Codex.state(u, page("murong")) == Codex.UNDERSTOOD)) { check.accept(false, "TreePeople: Murong is understood exactly at half its seat met (" + (i + 1) + " of " + hh.size() + ")"); break; }
			if (half) { check.accept(true, "TreePeople: Murong is understood at " + (i + 1) + " of " + hh.size() + " met"); break; }
		}
		// a branch member opens the house's page
		Cultivator b = new Cultivator();
		FamilyTrees.Person bh = FamilyTrees.person(FamilyTrees.family("murong_b1").head());
		meet(b, bh.i());
		check.accept(Codex.state(b, page("murong")) == Codex.MET, "TreePeople: meeting a branch's head opens the house's page");
		// a per-world person of a seatsV 4 world: a role-bank line, never a met bit
		WorldData.Site nf = site("family", null, null);
		nf.family = "Tang";
		Roster.Member nh = member(0, "Tang Bo", false, "patriarch", Data.RANK_LEADER);
		nh.age = 60; nh.rel = "p=1";
		Roster.Member np = member(1, "Lu Mei", true, "kin", 0);
		np.age = 58; np.rel = "p=0";
		Roster.Member nc = member(2, "Tang Xiao", false, "heir", 0);
		nc.age = 30; nc.rel = "f=0,m=1";
		Roster.Member nk = member(3, "Tang Lin", true, "kin", 0);
		nk.age = 12; nk.rel = "f=0,m=1";
		nf.roster.addAll(List.of(nh, np, nc, nk));
		String[][] want = {{"head", "Lu Mei"}, {"partner", "Tang Bo"}, {"heir", "Lu Mei"}, {"child", "Lu Mei"}};
		Cultivator w = new Cultivator();
		boolean bankOk = true;
		StringBuilder got = new StringBuilder();
		for (int i = 0; i < 4; i++) {
			Roster.Member x = nf.roster.get(i);
			t = new SectLife.Talk("x", "y");
			boolean sp = greet(null, w, nf, x, t, i == 0 ? null : "old");
			String[] pp = t.lines.isEmpty() ? new String[0] : Lang.parts(t.lines.get(0));
			got.append(String.join("|", pp)).append("; ");
			bankOk &= sp && pp.length == 4 && pp[0].startsWith(P + "anon.line." + want[i][0] + ".") && pp[2].equals(want[i][1]) && pp[3].equals("Tang") && pp[1].equals(i == 0 ? "" : "old");
		}
		check.accept(bankOk && w.met == null, "TreePeople: a per-world person says a role-bank line with the old line, a kin's name and the surname, and is not met (" + got + ")");
		t = new SectLife.Talk("x", "y");
		greet(null, w, nf, nk, t, "old");
		String again = t.lines.get(0);
		t = new SectLife.Talk("x", "y");
		greet(null, w, nf, nk, t, "old");
		check.accept(again.equals(t.lines.get(0)), "TreePeople: a per-world person always says the same line");
	}

	/** The lang_extra files, read from the source tree (coretest runs at the tree's root). */
	static Map<String, String> langFile(String name) {
		Path p = Paths.get("tools", "v6", "lang_extra", name);
		if (!Files.isRegularFile(p)) return null;
		try {
			com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
			Map<String, String> out = new LinkedHashMap<>();
			for (String k : o.keySet()) out.put(k, o.get(k).getAsString());
			return out;
		} catch (java.io.IOException | RuntimeException e) { return null; }
	}

	/** A value with no em or en dash and no single % (only %%, %s and %n$s). */
	static boolean clean(String v) {
		if (v.indexOf('—') >= 0 || v.indexOf('–') >= 0) return false;
		String s = v.replaceAll("%(\\d+\\$)?s", "").replace("%%", "");
		return s.indexOf('%') < 0;
	}

	static void text(BiConsumer<Boolean, String> check) {
		Map<String, String> lang = langFile("99-people-keys.json"), looks = langFile("98-people-looks-keys.json");
		check.accept(lang != null, "TreePeople: tools/v6/lang_extra/99-people-keys.json is there and reads");
		check.accept(looks != null, "TreePeople: tools/v6/lang_extra/98-people-looks-keys.json is there and reads");
		if (lang == null || looks == null) return;
		// the living people placed in a seatsV 4 world: the 38 estates, the 60 town seats, the wing and the Emperor
		Set<String> placed = new LinkedHashSet<>();
		for (String seat : EstateSeats.ORDER) for (FamilyTrees.Person x : FamilyTrees.household(seat)) placed.add(x.i());
		for (String seat : Families.SEATS.keySet()) for (FamilyTrees.Person x : FamilyTrees.household(seat)) placed.add(x.i());
		for (FamilyTrees.Person x : FamilyTrees.household("xuan")) placed.add(x.i());
		int noLine = 0, noDesc = 0, noLooks = 0, living = 0, deadLine = 0;
		String first = null;
		for (String pid : placed) if (!lang.containsKey(lineKey(pid)) || !lang.containsKey(descKey(pid))) { noLine++; if (first == null) first = pid; }
		check.accept(placed.size() == 1674 && noLine == 0, "TreePeople: every one of the " + placed.size() + " placed tree people (1,084 estates, 470 town seats, 119 in the wing and the Emperor) has a paragraph and a talk line (" + noLine + " without, first " + first + ")");
		for (FamilyTrees.Person x : FamilyTrees.people()) {
			if (!lang.containsKey(descKey(x.i()))) noDesc++;
			if (!looks.containsKey(looksKey(x.i()))) noLooks++;
			if (x.a()) { living++; if (!lang.containsKey(lineKey(x.i()))) noLine++; }
			else if (lang.containsKey(lineKey(x.i()))) deadLine++;
		}
		check.accept(noDesc == 0 && noLooks == 0, "TreePeople: every person of the trees has a paragraph and a physical description (" + noDesc + ", " + noLooks + " without)");
		check.accept(living == 2077 && noLine == 0 && deadLine == 0, "TreePeople: all 2,077 living people have a talk line and the dead none (" + living + " living, " + noLine + " without, " + deadLine + " dead with one)");
		int bank = 0;
		for (String r : ROLES) for (int k = 0; k < BANK; k++) if (lang.containsKey(P + "anon.line." + r + "." + k)) bank++;
		check.accept(bank == ROLES.length * BANK, "TreePeople: the role bank has " + ROLES.length * BANK + " lines (" + bank + ")");
		int fam = 0, famWithout = 0;
		for (FamilyTrees.Family f : FamilyTrees.families()) {
			fam++;
			boolean has = lang.containsKey(treeTextKey(f.id())) || Lang.has(Codex.P + "family." + f.id() + ".s3");
			if (!has) famWithout++;
		}
		check.accept(fam == 151 && famWithout == 0, "TreePeople: every family has a tree text or a Codex s3 (" + famWithout + " of " + fam + " without)");
		int pages = 0;
		for (String h : Families.houses().keySet()) {
			Codex.Entry e = Codex.get(page(h));
			if (e != null && e.titleKey.equals(FamilyText.houseKey(h)) && Lang.has(e.text(Codex.MET)) && Lang.has(e.text(Codex.UNDERSTOOD)) && "families".equals(e.cat)) pages++;
		}
		check.accept(pages == 44 && Families.houses().size() == 44, "TreePeople: 44 house pages in the families category, each with s3 and s4 (" + pages + ")");
		Set<String> slugs = new LinkedHashSet<>();
		for (FamilyTrees.Person x : FamilyTrees.people()) if (x.t() != null) slugs.add(x.t());
		int undefined = 0;
		for (String sl : slugs) if (!Lang.has(TitleText.P + sl) || TitleText.en(sl) == null || !TitleText.en(sl).equals(Lang.en(TitleText.P + sl))) undefined++;
		check.accept(slugs.size() == 74 && undefined == 0 && TitleText.slugs().size() == 74, "TreePeople: all 74 title slugs are defined (" + undefined + " of " + slugs.size() + " not)");
		check.accept("%1$s %2$s".equals(Lang.en(TitleText.FMT)), "TreePeople: the tag format is title then name");
		check.accept("\"I will lead this family one day. Until then I train.\"".equals(Lang.en(TitleText.SAY + "heir"))
			&& "\"If you have business with the %1$s family, take it to the %2$s.\"".equals(Lang.en(TitleText.SAY + "steward"))
			&& "\"The %1$s family has kept this house for generations.\"".equals(Lang.en(TitleText.SAY + "kin"))
			&& "\"Murderer. The %1$s family will remember.\"".equals(Lang.en(TitleText.SAY + "murderer")), "TreePeople: the four old family role lines are word for word");
		int dirty = 0, longLines = 0, outside = 0;
		String dirtyKey = null;
		for (Map.Entry<String, String> e : lang.entrySet()) {
			if (!e.getKey().startsWith(Lang.NS)) outside++;
			if (!clean(e.getValue())) { dirty++; if (dirtyKey == null) dirtyKey = e.getKey(); }
			if (e.getKey().endsWith(".line") && e.getValue().length() > 142) longLines++;   // 140 and the quotes
		}
		for (Map.Entry<String, String> e : Lang.all().entrySet()) if ((e.getKey().startsWith(Codex.P + "family.") || e.getKey().startsWith(Codex.P + "tree.") || e.getKey().startsWith(TitleText.P)) && !clean(e.getValue())) { dirty++; if (dirtyKey == null) dirtyKey = e.getKey(); }
		check.accept(dirty == 0 && outside == 0, "TreePeople: no person, family, title or tree text has an em or en dash or a single % (" + dirty + ", first " + dirtyKey + ")");
		check.accept(longLines == 0, "TreePeople: every talk line is at most 140 characters (" + longLines + " longer)");
		check.accept(lang.size() == 2584 + 2077 + 48 + 107, "TreePeople: 99-people-keys.json holds exactly the paragraphs, lines, bank and family texts (" + lang.size() + ")");
		check.accept(!Lang.has(lineKey("murong:6")) && !Lang.has(descKey("murong:6")), "TreePeople: paragraphs and lines are client-only (not in Lang.EN, D-T1)");
		System.out.println("  family text: " + lang.size() + " keys in 99-people-keys.json, " + placed.size() + " placed tree people all with a line and a paragraph, "
			+ slugs.size() + " titles, " + pages + " house pages, " + bank + " role-bank lines");
	}
}
