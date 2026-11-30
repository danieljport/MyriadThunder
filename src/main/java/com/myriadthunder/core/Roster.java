package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Who lives in a sect, a family or a camp: names, ranks and realms. Pure Java, so the rules about
 * who may be how strong are in one place and can be checked without the game running.
 */
public final class Roster {
	private Roster() {}

	/** One person. rank: a sect rank (Data.RANK_*), or for families 5 for the head and 0 for the rest. */
	public static final class Member {
		public int id;
		public String name;
		public int rank;
		public int r, j;          // cultivation realm and step
		public int ms;            // martial stage (realm * 3 + stage)
		public String role = "";  // the post they keep: gate, examiner, mission, library, vault, alchemy, forge, beast, shrine, arena, promote, trial...
		public boolean female;
		public boolean dead;
		public String uuid;       // the entity that plays them while their home is loaded
		public int hx, hy, hz;    // home
		public double since;      // the world year they took their rank
		public int px, py, pz;    // the post they keep by day
		public boolean hasPost;
		// 2.5.1.7 (D-G3): nullable, no initialiser, never normalised, so no old save gains a key.
		public String pid;        // the person's id in the family trees ("murong:12"); set only for tree people (seatsV 4 worlds) and the Emperor at generation 21
		public String title;      // a title slug from the trees (myriadthunder.title.<slug>), or null
		public Integer age;       // years, for tree and per-world tree people; null in every older save
		public String rel;        // relations inside the site for per-world tree people ("f=0,m=1", "p=2"); named people's come from the trees

		/** Where they stand: realm plus progress, on whichever ladder is higher. */
		public double tau() {
			double q = r >= 11 ? 11 : r + (double) j / Data.REALMS[r].n();
			double m = Tune.get().mTau[Math.min(ms, Data.M_STAGE_N)];
			return Math.max(q, m);
		}
		public int martial() { return Math.min(Data.M_MAX, ms / 3); }
		public String realmText(boolean body) {
			return body ? Rules.martialName(ms) : Data.REALMS[Math.min(11, r)].name() + (r < 11 ? ", " + Data.REALMS[r].steps()[Math.min(j, Data.REALMS[r].n() - 1)] : "");
		}
	}

	static final String[] SURNAMES = {"Li", "Wang", "Zhang", "Liu", "Chen", "Yang", "Zhao", "Huang", "Zhou", "Wu", "Xu", "Sun", "Ma", "Zhu", "Hu", "Guo", "Lin", "He", "Gao", "Luo",
		"Xiao", "Ye", "Su", "Han", "Tang", "Feng", "Bai", "Mo", "Yun", "Shen", "Qin", "Jiang", "Lu", "Fang", "Shi", "Duan", "Murong", "Ouyang", "Shangguan", "Dugu"};
	static final String[] GIVEN_M = {"Wei", "Jun", "Ming", "Feng", "Long", "Hai", "Shan", "Chen", "Tian", "Bo", "Kai", "Tao", "Lei", "Yi", "Hao", "Zhen", "Yuan", "Qiang", "Gang", "Rui",
		"Chang", "Zhong", "Ping", "Hong", "Xuan", "Jian", "Wuji", "Qingshan", "Tianhe", "Yunfei", "Zihan", "Changfeng"};
	static final String[] GIVEN_F = {"Fang", "Hua", "Lan", "Xue", "Yan", "Yu", "Qing", "Ling", "Xin", "Yue", "Jing", "An", "Ning", "Mei", "Rou", "Shu", "Wan", "Zhi", "Lian", "Yao",
		"Ruoxi", "Qingyi", "Xiyue", "Yuning", "Zixuan", "Hanyan", "Biyao", "Lingsu"};

	public static String name(Random r, boolean female) {
		String[] g = female ? GIVEN_F : GIVEN_M;
		return SURNAMES[r.nextInt(SURNAMES.length)] + " " + g[r.nextInt(g.length)];
	}

	static int between(Random r, int lo, int hi) { return hi <= lo ? lo : lo + r.nextInt(hi - lo + 1); }

	public static Member make(List<Member> into, Random r, int rank, int qr, int ms, String surname) {
		Member m = new Member();
		m.id = into.size();
		m.female = r.nextInt(100) < 42;
		m.name = surname == null ? name(r, m.female) : surname + " " + (m.female ? GIVEN_F : GIVEN_M)[r.nextInt((m.female ? GIVEN_F : GIVEN_M).length)];
		m.rank = rank;
		m.r = Math.max(0, Math.min(10, qr));
		m.j = r.nextInt(Data.REALMS[m.r].n());
		m.ms = Math.max(0, Math.min(Data.M_STAGE_N - 1, ms));
		into.add(m);
		return m;
	}

	public static int stage(Random r, int lo, int hi) { return between(r, lo, hi) * 3 + r.nextInt(3); }

	/** How many of each rank a sect keeps: outer, inner and core disciples at 100 to 10 to 1. */
	public static final int OUTER = 100, INNER = 10, CORE = 1;

	/**
	 * A sect's people. Qi sects: the leader is at least Nascent Soul (far more often a Heavenly Being, or level with
	 * the grand elders), grand elders and ancestors at least Heavenly Beings, elders at least Nascent Soul, core
	 * disciples no higher than the lowest elder, inner disciples no higher than Core Formation, and no elder's
	 * body beyond Five Energies Converging at the Origin. Body sects: the leader between Five Energies and Entering
	 * Heavens, elders and core disciples between Peak Master and Five Energies, inner disciples First-Rate to Peak,
	 * outer disciples untrained to First-Rate, ancestors rare, and no elder's Qi beyond the peak of Qi Building.
	 * Hidden sects stand a step or two above the rest.
	 */
	public static List<Member> sect(Data.Sect s, long seed) {
		Random r = new Random(seed ^ 0x5EC7L);
		List<Member> out = new ArrayList<>();
		boolean hid = s.hidden();
		if (s.body()) {
			int lead = hid ? between(r, 7, 8) : between(r, 6, 8);
			make(out, r, Data.RANK_LEADER, between(r, 0, 2), lead * 3 + r.nextInt(3), null).role = "leader";
			if (r.nextInt(100) < (hid ? 35 : 15)) make(out, r, Data.RANK_ANCESTOR, between(r, 0, 2), Math.min(8, lead) * 3 + 2, null).role = "ancestor";
			make(out, r, Data.RANK_GRAND, between(r, 0, 2), Math.min(lead, 6) * 3 + 2, null);
			int elders = hid ? 6 : 4;
			for (int i = 0; i < elders; i++) make(out, r, Data.RANK_ELDER, between(r, 0, 2), stage(r, hid ? 5 : 4, 6), null);
			for (int i = 0; i < CORE + (hid ? 1 : 0); i++) make(out, r, Data.RANK_CORE, between(r, 0, 1), stage(r, 4, hid ? 6 : 5), null);
			for (int i = 0; i < INNER; i++) make(out, r, Data.RANK_INNER, between(r, 0, 1), stage(r, 3, 4), null);
			for (int i = 0; i < OUTER; i++) make(out, r, Data.RANK_OUTER, r.nextInt(4) == 0 ? 1 : 0, stage(r, 0, 3), null);
			return out;
		}
		int elders = hid ? 6 : 4, grands = hid ? 3 : 2;
		int[] er = new int[elders];
		int lowElder = 99;
		for (int i = 0; i < elders; i++) { er[i] = hid ? between(r, 5, 6) : (r.nextInt(4) == 0 ? 5 : 4); lowElder = Math.min(lowElder, er[i]); }
		int[] gr = new int[grands];
		int topGrand = 0;
		for (int i = 0; i < grands; i++) { gr[i] = hid ? between(r, 6, 7) : (r.nextInt(10) < 3 ? 6 : 5); topGrand = Math.max(topGrand, gr[i]); }
		// the leader: nearly always level with or above the grand elders; now and then only a Nascent Soul
		int lead = !hid && r.nextInt(10) == 0 ? 4 : topGrand + (r.nextInt(10) < 4 ? 1 : 0);
		make(out, r, Data.RANK_LEADER, lead, stage(r, 0, 6), null).role = "leader";
		int ancestors = hid ? between(r, 1, 2) : r.nextInt(2);
		for (int i = 0; i < ancestors; i++) make(out, r, Data.RANK_ANCESTOR, Math.max(5, lead) + r.nextInt(2), stage(r, 0, 6), null).role = "ancestor";
		for (int i = 0; i < grands; i++) make(out, r, Data.RANK_GRAND, gr[i], stage(r, 0, 6), null);
		for (int i = 0; i < elders; i++) make(out, r, Data.RANK_ELDER, er[i], stage(r, 0, 6), null);
		for (int i = 0; i < CORE + (hid ? 1 : 0); i++) make(out, r, Data.RANK_CORE, r.nextInt(5) < 2 ? lowElder : Math.max(3, lowElder - 1), stage(r, 0, 3), null);
		for (int i = 0; i < INNER; i++) make(out, r, Data.RANK_INNER, r.nextInt(20) < 7 ? 3 : 2, stage(r, 0, 2), null);
		for (int i = 0; i < OUTER; i++) { int x = r.nextInt(20); make(out, r, Data.RANK_OUTER, x < 3 ? 0 : x < 15 ? 1 : 2, stage(r, 0, 1), null); }
		return out;
	}

	/** How likely a family head is to stand in each realm: each realm up is far rarer than the last. */
	public static final double[] HEAD_ODDS = {0, 0.50, 0.28, 0.13, 0.06, 0.022, 0.006, 0.002};

	/**
	 * A cultivator family: the patriarch or matriarch is the strongest, and nobody in it stands more than four realms
	 * below them (or below the lowest realm there is).
	 */
	public static List<Member> family(long seed) {
		Random r = new Random(seed ^ 0xFA111L);
		List<Member> out = new ArrayList<>();
		double x = r.nextDouble();
		int head = 1;
		for (int g = 1; g < HEAD_ODDS.length; g++) { if (x < HEAD_ODDS[g]) { head = g; break; } x -= HEAD_ODDS[g]; }
		String surname = SURNAMES[r.nextInt(SURNAMES.length)];
		Member h = make(out, r, Data.RANK_LEADER, head, stage(r, 0, Math.min(6, head + 1)), surname);
		h.j = Data.REALMS[head].n() - 1 - r.nextInt(3);
		h.role = h.female ? "matriarch" : "patriarch";
		int n = between(r, 4, 8), floor = Math.max(0, head - 4);
		for (int i = 0; i < n; i++) {
			// most of the family stands two or three realms under its head
			int drop = Math.min(head - floor, 1 + (int) Math.floor(Math.abs(r.nextGaussian()) * 1.4));
			if (i == 0 && head >= 2) drop = 1; // an heir
			Member m = make(out, r, 0, head - drop, stage(r, 0, Math.max(0, head - drop)), surname);
			if (m.r == head) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.role = i == 0 ? "heir" : i == 1 ? "steward" : "kin";
		}
		return out;
	}

	/**
	 * 2.5.1.1: a procedural family of a world sited with named houses. The same rule as {@link #family(long)}, but the
	 * surname is drawn from those no named house holds (the families data's naming rule). family(long) itself is left
	 * exactly as it was, so the families of older worlds come out the same.
	 */
	public static List<Member> family(long seed, List<String> reserved) {
		List<String> pool = new ArrayList<>();
		for (String n : SURNAMES) if (!reserved.contains(n)) pool.add(n);
		if (pool.isEmpty()) pool.add(SURNAMES[0]);
		Random r = new Random(seed ^ 0xFA112L);
		List<Member> out = new ArrayList<>();
		double x = r.nextDouble();
		int head = 1;
		for (int g = 1; g < HEAD_ODDS.length; g++) { if (x < HEAD_ODDS[g]) { head = g; break; } x -= HEAD_ODDS[g]; }
		String surname = pool.get(r.nextInt(pool.size()));
		Member h = make(out, r, Data.RANK_LEADER, head, stage(r, 0, Math.min(6, head + 1)), surname);
		h.j = Data.REALMS[head].n() - 1 - r.nextInt(3);
		h.role = h.female ? "matriarch" : "patriarch";
		kin(out, r, h, head, between(r, 4, 8), surname);
		return out;
	}

	/** The kin under a family's head: an heir one realm down, a steward, the rest two or three realms under. */
	static void kin(List<Member> out, Random r, Member h, int head, int n, String surname) {
		int floor = Math.max(0, head - 4);
		for (int i = 0; i < n; i++) {
			int drop = Math.min(head - floor, 1 + (int) Math.floor(Math.abs(r.nextGaussian()) * 1.4));
			if (i == 0 && head >= 2) drop = 1;
			Member m = make(out, r, 0, head - drop, stage(r, 0, Math.max(0, head - drop)), surname);
			if (m.r == head) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.role = i == 0 ? "heir" : i == 1 ? "steward" : "kin";
		}
	}

	/**
	 * 2.5.1.1: the people of a named house or branch at one of its seats. The head (and a branch's heir, a house's heir and
	 * steward) are the named persons of the families data, the same in every world; the rest are kin drawn from the seed
	 * with the house's surname, by the same rule as any family. As many people as a procedural family (five to nine), so
	 * a town of named houses costs no more to keep than one of procedural families.
	 */
	public static List<Member> house(String seat, long seed) { return house(seat, seed, false); }

	/**
	 * full (2.5.1.2, plan generation 18): the household at the size the families data gives it (members_target: ten to sixteen
	 * for an established house, five or eight for a branch), as the design's tier table asks; without it, five to nine people
	 * like any family (2.5.1.1).
	 */
	public static List<Member> house(String seat, long seed, boolean full) {
		Families.House hs = Families.houseOf(seat);
		Families.Branch br = Families.branch(seat);
		String surname = Families.surname(hs.id);
		Families.Person head = br != null ? br.head : hs.head;
		Random r = new Random(seed ^ 0x40B5EL);
		List<Member> out = new ArrayList<>();
		int hr = Math.max(0, Math.min(10, head.realm));
		Member h = named(out, r, Data.RANK_LEADER, hr, head.name, head.female);
		h.j = Data.REALMS[hr].n() - 1 - r.nextInt(Math.min(3, Data.REALMS[hr].n()));
		h.role = h.female ? "matriarch" : "patriarch";
		List<Families.Person> seeds = new ArrayList<>();
		if (br != null && br.heir != null) { Families.Person p = new Families.Person(); p.name = br.heir.name; p.female = br.heir.female; p.role = "heir"; p.realm = hr - 1; seeds.add(p); }
		// at full size (2.5.1.2) the house's own people of the data's roster all live at home, its office holder too
		if (br == null) for (Families.Person p : hs.roster_seed) if ("heir".equals(p.role) || "steward".equals(p.role) || full && "office".equals(p.role)) seeds.add(p);
		for (Families.Person p : seeds) {
			int pr = Math.max(0, Math.min(hr, p.realm));
			Member m = named(out, r, 0, pr, p.name, p.female);
			if (m.r == hr) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.role = p.role;
		}
		int target = Families.branch(seat) != null ? Families.branch(seat).members_target : Families.houseOf(seat).members_target;
		int n = full && target > 0 ? Math.max(0, target - 1 - seeds.size()) : between(r, 4, 8) - seeds.size();
		int floor = Math.max(0, hr - 4);
		java.util.Set<String> kept = named(hs);
		for (int i = 0; i < n; i++) {
			int drop = Math.min(hr - floor, 1 + (int) Math.floor(Math.abs(r.nextGaussian()) * 1.4));
			Member m = make(out, r, 0, hr - drop, stage(r, 0, Math.max(0, hr - drop)), surname);
			// no two of a seat's people share a name, and no kin takes the name of any named person of the house (another
			// branch's head or heir, or one of the house's own people), so a player never meets two Ning Longs of one house
			for (int t = 0; t < 12 && (taken(out, m) || kept.contains(m.name)); t++) m.name = surname + " " + (m.female ? GIVEN_F : GIVEN_M)[r.nextInt((m.female ? GIVEN_F : GIVEN_M).length)];
			if (taken(out, m) || kept.contains(m.name)) m.name = m.name + " the Younger";
			if (m.r == hr) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.role = out.size() == 2 && seeds.isEmpty() ? "heir" : "kin";
		}
		return out;
	}

	/** Every named person of a house: its head and people, and each branch's head and heir. */
	static java.util.Set<String> named(Families.House hs) {
		java.util.Set<String> out = new java.util.HashSet<>();
		if (hs.head != null) out.add(hs.head.name);
		for (Families.Person p : hs.roster_seed) out.add(p.name);
		for (Families.Branch b : Families.branches().values()) {
			if (!hs.id.equals(b.parent)) continue;
			if (b.head != null) out.add(b.head.name);
			if (b.heir != null) out.add(b.heir.name);
		}
		return out;
	}

	static boolean taken(List<Member> in, Member m) {
		for (Member o : in) if (o != m && o.name.equals(m.name)) return true;
		return false;
	}

	static Member named(List<Member> into, Random r, int rank, int realm, String name, boolean female) {
		Member m = make(into, r, rank, realm, stage(r, 0, Math.min(6, realm + 1)), null);
		m.name = name;
		m.female = female;
		return m;
	}

	/** A sect camp out in the wild: an elder leading a handful of disciples. */
	public static List<Member> camp(Data.Sect s, long seed) {
		Random r = new Random(seed ^ 0xCA4BL);
		List<Member> out = new ArrayList<>();
		if (s.body()) make(out, r, Data.RANK_ELDER, between(r, 0, 2), stage(r, 4, 5), null).role = "captain";
		else make(out, r, Data.RANK_ELDER, 4, stage(r, 0, 4), null).role = "captain";
		for (int i = 0; i < 2; i++) make(out, r, Data.RANK_INNER, s.body() ? 0 : between(r, 2, 3), s.body() ? stage(r, 3, 4) : stage(r, 0, 2), null);
		for (int i = 0; i < between(r, 3, 5); i++) make(out, r, Data.RANK_OUTER, s.body() ? 0 : between(r, 1, 2), s.body() ? stage(r, 1, 3) : stage(r, 0, 1), null);
		return out;
	}

	/** The Peak of Gathered Heavens (2.4.16): the judge of the grand tournament and the onlookers who sit in its stands. */
	public static List<Member> peak(long seed) {
		Random r = new Random(seed ^ 0x9EA4B1L);
		List<Member> out = new ArrayList<>();
		make(out, r, Data.RANK_ELDER, 5, stage(r, 0, 4), null).role = "peak_judge";
		for (int i = 0; i < 30; i++) make(out, r, Data.RANK_OUTER, between(r, 0, 3), stage(r, 0, 2), null).role = "peak_seat";   // one for each seat
		return out;
	}

	public static Member strongest(List<Member> roster) {
		Member best = null;
		for (Member m : roster) if (!m.dead && (best == null || m.tau() > best.tau())) best = m;
		return best;
	}

	public static Member leader(List<Member> roster) {
		for (Member m : roster) if (!m.dead && m.rank == Data.RANK_LEADER) return m;
		return null;
	}

	/**
	 * The seat is empty (the leader died, or stepped down after a hundred years): the strongest grand elder takes it,
	 * or failing that the strongest elder. Returns the new leader, or null if nobody is left to lead.
	 */
	public static Member succeed(List<Member> roster, double year) {
		Member best = null;
		for (int rank = Data.RANK_GRAND; rank >= Data.RANK_ELDER && best == null; rank--)
			for (Member m : roster) if (!m.dead && m.rank == rank && (best == null || m.tau() > best.tau())) best = m;
		if (best == null) return null;
		best.rank = Data.RANK_LEADER;
		best.role = "leader";
		best.since = year;
		return best;
	}

	/** null if the roster keeps every rule about who may be how strong, else the first rule it breaks (used by the self-check). */
	public static String check(Data.Sect s, List<Member> roster) {
		int lowElder = 99, cores = 0, inners = 0, outers = 0;
		for (Member m : roster) if (m.rank == Data.RANK_ELDER) lowElder = Math.min(lowElder, m.r);
		for (Member m : roster) {
			int mr = m.martial();
			if (s.body()) {
				if (m.rank == Data.RANK_LEADER && (mr < 6 || mr > 8)) return "body leader out of range";
				if ((m.rank == Data.RANK_ELDER || m.rank == Data.RANK_CORE) && (mr < 4 || mr > 6)) return "body elder or core disciple out of range";
				if (m.rank == Data.RANK_INNER && (mr < 3 || mr > 4)) return "body inner disciple out of range";
				if (m.rank == Data.RANK_OUTER && mr > 3) return "body outer disciple too strong";
				if (m.rank >= Data.RANK_ELDER && m.r > 2) return "body elder's Qi beyond Qi Building";
			} else {
				if (m.rank == Data.RANK_LEADER && m.r < 4) return "leader below Nascent Soul";
				if ((m.rank == Data.RANK_GRAND || m.rank == Data.RANK_ANCESTOR) && m.r < 5) return "grand elder or ancestor below Heavenly Being";
				if (m.rank == Data.RANK_ELDER && m.r < 4) return "elder below Nascent Soul";
				if (m.rank == Data.RANK_CORE && m.r > lowElder) return "core disciple above the lowest elder";
				if (m.rank == Data.RANK_INNER && m.r > 3) return "inner disciple above Core Formation";
				if (m.rank >= Data.RANK_ELDER && mr > 6) return "elder's body beyond Five Energies";
			}
			if (m.rank == Data.RANK_CORE) cores++;
			if (m.rank == Data.RANK_INNER) inners++;
			if (m.rank == Data.RANK_OUTER) outers++;
		}
		if (outers != 10 * inners || inners < 5 * cores) return "disciples not near 100 to 10 to 1";
		return null;
	}
}
