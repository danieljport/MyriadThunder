package com.myriadthunder.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 2.5.1.6: the household of a family estate (the estates design, section 6.1), drawn once at siting and saved with the
 * site: exactly the data's members_target people, in a fixed order (the head; the heir; the steward and the office
 * holders of a house; the wardens; the kin). Names are dealt from a wider pool without repeats, so no two people of one
 * household share a name. Roster.house is not touched: towns raised after load in older worlds still call it.
 */
public final class EstateRoster {
	private EstateRoster() {}

	/**
	 * 2.5.1.7 (D-H11): heads' sexes as generation 20 read them. The families data now makes Wen Yin a woman; this v1 path
	 * keeps the patriarch 2.5.1.6 drew, so EstatePrints.PRINTS20, RosterPrints.ROSTERS2516 and every saved 2.5.1.6 estate
	 * stay as they were. Read by estate() and EstateChecks only; the tree households (TreeRoster) read the data.
	 */
	public static final Map<String, Boolean> V1_SEX = Map.of("wen", Boolean.FALSE);

	/** Whether the head of an estate seat is a woman on the generation 20 path: V1_SEX first, else the data. */
	public static boolean v1Female(String seat) {
		Boolean pinned = V1_SEX.get(seat);
		if (pinned != null) return pinned;
		Families.Branch br = Families.branch(seat);
		return (br != null ? br.head : Families.houseOf(seat).head).female;
	}

	/** † Forty more given names of each kind, for estates only (72 men's and 68 women's names with Roster's own). */
	static final String[] MORE_M = {"Anjun", "Baoshan", "Bowen", "Chengyu", "Dahai", "Dexin", "Fengyi", "Guangming", "Haoran", "Heng",
		"Jiahao", "Jingyu", "Junjie", "Kang", "Liang", "Minghao", "Mingyuan", "Peng", "Qiming", "Renjie",
		"Shaoqing", "Shengli", "Shaohua", "Songtao", "Tianyou", "Wenbo", "Wenhao", "Xiang", "Xiaobo", "Xingyu",
		"Yanbin", "Yaozu", "Yong", "Yuhang", "Zemin", "Zhaolin", "Zhihao", "Zhiyuan", "Zhuo", "Zixin"};
	static final String[] MORE_F = {"Ailing", "Baozhu", "Chunhua", "Cuilan", "Danni", "Fei", "Guiying", "Hanxue", "Huiling", "Jiayi",
		"Jinghua", "Juan", "Lihua", "Lingyun", "Meilin", "Mingyue", "Mudan", "Nuan", "Peiyu", "Qianyu",
		"Ruolan", "Shiyu", "Shuang", "Suyin", "Tingting", "Wanru", "Xiaoyu", "Xiaoqing", "Xinyi", "Xiumei",
		"Yanling", "Yingying", "Yiran", "Youlan", "Yunxi", "Yuxuan", "Zhenzhen", "Zhilan", "Ziyi", "Zhuoran"};

	/** The given names of each kind an estate deals from. */
	public static List<String> pool(boolean female) {
		List<String> out = new ArrayList<>();
		Collections.addAll(out, female ? Roster.GIVEN_F : Roster.GIVEN_M);
		Collections.addAll(out, female ? MORE_F : MORE_M);
		return out;
	}

	/** How many wardens an estate keeps (†13): 4 at tier 5, 2 at tier 4, 1 at a guarded or closed tier 3, none at an open tier 3. */
	public static int wardens(String seat) {
		int tier = Families.tier(seat);
		return tier >= 5 ? 4 : tier == 4 ? 2 : "open".equals(Families.houseOf(seat).openness) ? 0 : 1;
	}

	/** The named people under the head, in roster order: the heir, then (a house only) the steward and the office holders. */
	static List<Families.Person> named(String seat) {
		Families.House hs = Families.houseOf(seat);
		Families.Branch br = Families.branch(seat);
		List<Families.Person> out = new ArrayList<>();
		if (br != null) {
			if (br.heir != null) {
				Families.Person p = new Families.Person();
				p.name = br.heir.name; p.female = br.heir.female; p.role = "heir";
				p.realm = Math.max(0, Math.min(10, br.head.realm)) - 1;   // the data gives a branch heir no realm: one under the head, as Roster.house
				out.add(p);
			}
			return out;
		}
		for (String role : new String[]{"heir", "steward", "office"})
			for (Families.Person p : hs.roster_seed) if (role.equals(p.role)) out.add(p);
		return out;
	}

	/** The office titles by member id from 0, "" for anyone who holds no office; empty when the estate has no office holder. */
	public static List<String> titles(String seat) {
		List<Families.Person> ps = named(seat);
		List<String> out = new ArrayList<>();
		boolean any = false;
		for (Families.Person p : ps) any |= "office".equals(p.role);
		if (!any) return out;
		out.add("");   // the head
		for (Families.Person p : ps) out.add("office".equals(p.role) && p.title != null ? p.title : "");
		return out;
	}

	/** The whole household of an estate, the same for the same seat and seed. */
	public static List<Roster.Member> estate(String seat, long seed) {
		Families.House hs = Families.houseOf(seat);
		Families.Branch br = Families.branch(seat);
		String surname = Families.surname(hs.id);
		Families.Person head = br != null ? br.head : hs.head;
		Random r = new Random(seed ^ 0xE57A7EL);
		List<Roster.Member> out = new ArrayList<>();
		int hr = Math.max(0, Math.min(10, head.realm));
		Roster.Member h = Roster.named(out, r, Data.RANK_LEADER, hr, head.name, v1Female(seat));
		h.j = Data.REALMS[hr].n() - 1 - r.nextInt(Math.min(3, Data.REALMS[hr].n()));
		h.role = h.female ? "matriarch" : "patriarch";
		// the named people keep their data realms, never above the head's
		for (Families.Person p : named(seat)) {
			int pr = Math.max(0, Math.min(hr, p.realm));
			Roster.Member m = Roster.named(out, r, 0, pr, p.name, p.female);
			if (m.r == hr) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.role = p.role;
		}
		int target = br != null ? br.members_target : hs.members_target;
		int w = wardens(seat);
		Set<String> taken = new HashSet<>(Roster.named(hs));
		for (Roster.Member m : out) taken.add(m.name);
		List<String> men = pool(false), women = pool(true);
		Collections.shuffle(men, r);
		Collections.shuffle(women, r);
		int floor = Math.max(0, hr - 4);
		for (int i = 0; out.size() < target; i++) {
			Roster.Member m = new Roster.Member();
			m.id = out.size();
			m.female = r.nextInt(100) < 42;
			// †12: two to four realms under the head, most two or three
			int drop = Math.min(hr - floor, 2 + (int) Math.floor(Math.abs(r.nextGaussian()) * 1.2));
			m.r = Math.max(0, hr - drop);
			m.j = r.nextInt(Data.REALMS[m.r].n());
			m.ms = Math.max(0, Math.min(Data.M_STAGE_N - 1, Roster.stage(r, 0, Math.max(0, m.r))));
			if (m.r == hr) m.j = Math.min(m.j, Math.max(0, h.j - 1));
			m.name = deal(m, surname, m.female ? women : men, m.female ? men : women, taken);
			m.role = i < w ? "warden" : "kin";
			out.add(m);
		}
		return out;
	}

	/** The next given name of the member's kind whose full name nobody holds; the other kind's when that runs out (it cannot at today's sizes). */
	static String deal(Roster.Member m, String surname, List<String> own, List<String> other, Set<String> taken) {
		for (int pass = 0; pass < 2; pass++) {
			List<String> deck = pass == 0 ? own : other;
			while (!deck.isEmpty()) {
				String given = deck.remove(0);
				if (given.equalsIgnoreCase(surname)) continue;   // no "Xuan Xuan"
				String full = surname + " " + given;
				if (taken.add(full)) { if (pass == 1) m.female = !m.female; return full; }
			}
		}
		String full = surname + " " + (m.female ? Roster.GIVEN_F[0] : Roster.GIVEN_M[0]) + " the Younger";
		for (int k = 2; !taken.add(full); k++) full = surname + " " + (m.female ? Roster.GIVEN_F[0] : Roster.GIVEN_M[0]) + " " + k;
		return full;
	}
}
