package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.core.CharterText;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.Sects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2.5.1.7: the Charter Courts on the Avenue of Seats (design 3.1, D-C1 to D-C8): six child sites (kind "charter", sect the
 * Pillar, parent the capital, id "charter_<sect>") of a generation 21 capital, each with an envoy and two court guards;
 * their titles, robes and talk; who may use a court's bed and chest (Residence); the chest's stock; and the defensive plan of
 * a stray top-level charter site, which is never drawn as a walled town.
 *
 * New worlds only: raise returns at once unless the capital is at plan generation 21 (TownWards.CHARTER, stamped once when
 * the world was made). Old worlds get no courts (D-C8). The rosters draw from their own random, never the one townRaised
 * hands the families, so every family seed keeps its generation 20 value.
 */
public final class CharterCourts {
	private CharterCourts() {}

	/** Each court's roster random (D-C5): new Random(capital seed ^ SALT ^ slot). */
	static final long SALT = 0xC4A27E5L;
	/** The envoy's realm (D-C5; 2.5.1.8: or one higher, one time in four, as a Pillar's elders), and the guards' (1 or 2). A body sect's people stand at the same realms of the martial ladder. */
	static final int ENVOY_REALM = 4;

	/** The court's slot (TownWards.CHARTER_SLOTS) of a Pillar, or -1. */
	public static int slot(String sect) {
		for (int i = 0; i < TownWards.PILLARS.length; i++) if (TownWards.PILLARS[i].equals(sect)) return i;
		return -1;
	}

	public static String id(String sect) { return "charter_" + sect; }

	/** The six courts as child sites of a capital at planV >= TownWards.CHARTER; skips a court that exists, so a re-raise writes nothing. Called from Sites.townRaised. */
	public static void raise(WorldData d, WorldData.Site capital, Blueprint b) {
		if (capital == null || capital.planV < TownWards.CHARTER || !"capital".equals(capital.kind)) return;
		for (int i = 0; i < TownWards.PILLARS.length; i++) {
			String sect = TownWards.PILLARS[i];
			if (d.site(id(sect)) != null) continue;
			WorldData.Zone zn = null;
			for (WorldData.Zone q : b.zones) if (q.name.equals("charter" + i)) zn = q;
			if (zn == null) { MyriadThunder.LOGGER.warn("{} has no Charter Court zone charter{}", capital.name, i); continue; }
			WorldData.Site f = new WorldData.Site();
			f.planV = Sites.PLAN_V;
			f.id = id(sect); f.kind = "charter"; f.sect = sect; f.name = TownWards.COURTS[i]; f.parent = capital.id;
			f.seed = capital.seed ^ SALT ^ i;
			f.x = zn.cx(); f.y = zn.y0; f.z = zn.cz();
			f.x0 = zn.x0; f.x1 = zn.x1; f.z0 = zn.z0; f.z1 = zn.z1;
			f.zones.add(zn);
			f.roster = roster(capital.seed, i);
			d.add(f);
			Sites.assign(f, b, null);
		}
	}

	/** A court's people: its envoy (an elder, realm 4) and two court guards (outer disciples, realm 1 or 2), named from surnames no house holds. */
	static List<Roster.Member> roster(long capitalSeed, int i) {
		String sect = TownWards.PILLARS[i];
		Random r = new Random(capitalSeed ^ SALT ^ i);
		List<String> reserved = com.myriadthunder.core.Families.reserved();
		Data.Sect S = Data.sect(sect);
		boolean body = S != null && S.body();
		List<Roster.Member> out = new ArrayList<>(3);
		for (int k = 0; k < 3; k++) {
			boolean envoy = k == 0;
			Roster.Member m = new Roster.Member();
			m.id = k;
			m.female = r.nextInt(100) < 42;
			String name = Roster.name(r, m.female);
			for (int t = 0; t < 64 && reserved.contains(name.split(" ")[0]); t++) name = Roster.name(r, m.female);
			m.name = name;
			m.rank = envoy ? Data.RANK_ELDER : Data.RANK_OUTER;
			// 2.5.1.8 (ruling 2): the envoy stands where the Pillar's own elders do: Nascent Soul, one in four Spirit Severing.
			// Its own roll, so the names and the guards drawn after it are the same as before.
			int realm = envoy ? (new Random(capitalSeed ^ SALT ^ i ^ 0xE1DE5L).nextInt(4) == 0 ? ENVOY_REALM + 1 : ENVOY_REALM) : 1 + r.nextInt(2);
			if (body) { m.r = r.nextInt(envoy ? 3 : 2); m.ms = Math.min(Data.M_STAGE_N - 1, realm * 3 + r.nextInt(3)); }
			else { m.r = realm; m.ms = Roster.stage(r, 0, envoy ? 2 : 1); }
			m.j = r.nextInt(Data.REALMS[m.r].n());
			m.role = (envoy ? "envoy_" : "charter_guard_") + sect;
			out.add(m);
		}
		return out;
	}

	static boolean envoy(Roster.Member m) { return m.role != null && m.role.startsWith("envoy_"); }
	static boolean guard(Roster.Member m) { return m.role != null && m.role.startsWith("charter_guard_"); }

	/** An envoy's or guard's name tag ("Envoy %1$s", "Court Guard %1$s"), or null to fall back to People.title. */
	public static String title(WorldData.Site s, Roster.Member m) {
		if (envoy(m)) return Lang.t(CharterText.ENVOY, m.name);
		if (guard(m)) return Lang.t(CharterText.GUARD, m.name);
		return null;
	}

	/** An envoy's or guard's texture (the Pillar's elder's and outer disciple's robes, which every sect has), or null to fall back to People.skin. */
	public static String skin(WorldData.Site s, Roster.Member m) {
		if (s.sect == null || !(envoy(m) || guard(m))) return null;
		String g = m.female ? "f" : "m";
		return s.sect + (envoy(m) ? "_elder_" : "_disciple_") + g + People.variant(m);
	}

	/** How the envoy greets a player (CharterText.KINDS): the Pillar's own disciple, another Pillar's, an unorthodox sect's, or anyone else. */
	static String visitor(Cultivator c, String sect) {
		if (c.sect == null) return "unsected";
		if (c.sect.equals(sect)) return "own";
		if (slot(c.sect) >= 0) return "pillar";
		if (Sects.kind(c.sect) == Sects.Kind.UNORTHODOX) return "unorthodox";
		return "unsected";   // a hidden or legacy sect shows no colours at a Pillar's gate
	}

	/** Talk with a court's envoy or guard (D-C7): a greeting by the player's standing, a day's news of the Pillar, the rest line for its own, and the capital's rumours. */
	public static void talk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		int i = slot(s.sect);
		Data.Sect S = Data.sect(s.sect);
		if (i < 0 || S == null) { t.say("\"Good day.\""); return; }
		if (guard(m)) { t.say(Lang.k(CharterText.GUARD_SAY, TownWards.COURTS[i], S.name())); return; }
		String kind = visitor(c, s.sect);
		t.say(Lang.k(CharterText.greet(s.sect, kind)));
		long day = ((ServerLevel) p.level()).getServer().overworld().getOverworldClockTime() / 24000L;
		t.say(Lang.k(CharterText.news(s.sect, (int) Math.floorMod(day + i, (long) CharterText.NEWS))));
		if (kind.equals("own")) t.say(Lang.k(CharterText.REST));
		t.opt(Lang.k(CharterText.RUMOUR), null, true, q -> SectLife.rumour(q, People.title(s, m)));
	}

	/** The court whose ground holds this block (its zone), or null. */
	public static WorldData.Site courtAt(WorldData d, BlockPos pos) {
		if (d == null) return null;
		for (WorldData.Site s : d.at(pos.getX() >> 4, pos.getZ() >> 4)) {
			if (!"charter".equals(s.kind) || !s.covers(pos.getX(), pos.getZ())) continue;
			for (WorldData.Zone zn : s.zones) if (zn.inside(pos.getX(), pos.getY(), pos.getZ())) return s;
		}
		return null;
	}

	/**
	 * D-C6: null when this player may use a bed or chest here (it is in no court, or the player is a disciple of the court's
	 * Pillar), else the refusal ("This bed is kept for disciples of the Azure Thunder Peak."), as plain English for the bar.
	 */
	public static String refusal(Player player, BlockPos pos, boolean bed) {
		if (!(player instanceof ServerPlayer p)) return null;
		WorldData.Site s = courtAt(WorldData.peek(), pos);
		if (s == null) return null;
		Cultivator c = com.myriadthunder.ServerLogic.get(p);
		if (c != null && s.sect.equals(c.sect)) return null;
		Data.Sect S = Data.sect(s.sect);
		return Lang.t(bed ? CharterText.BED : CharterText.CHEST, S == null ? s.sect : S.name());
	}

	/**
	 * The court chest's stock (D-C6): 8 bread, 4 cooked mutton, 16 torches; 2.5.1.8 (ruling 3): with the Pillar's outer robe,
	 * 2 to 5 of the lowest qi crystals and 3 to 8 emeralds, a family chest's measure, so nothing moves progression. Called from
	 * Sites.fill for the chest kind "charter".
	 */
	public static void stock(Container c, Random r, WorldData.Site s) {
		Sites.put(c, r, new ItemStack(Items.BREAD, 8));
		Sites.put(c, r, new ItemStack(Items.COOKED_MUTTON, 4));
		Sites.put(c, r, new ItemStack(Items.TORCH, 16));
		if (s != null && "charter".equals(s.kind) && s.sect != null) Sites.put(c, r, com.myriadthunder.ModContent.robe(s.sect, 0));
		Sites.put(c, r, new ItemStack(com.myriadthunder.Wares.CRYSTAL_ITEM[0], 2 + r.nextInt(4)));
		Sites.put(c, r, new ItemStack(Items.EMERALD, 3 + r.nextInt(6)));
	}

	/** A top-level charter site is never drawn as a walled town (D-C8): an empty plan and a warning. Hooked in TownPlan.build. */
	public static Blueprint plan(WorldData.Site site) {
		MyriadThunder.LOGGER.warn("{} is a Charter Court standing alone: a court is drawn by its capital, so it is drawn as nothing (D-C8)", site.id);
		return Blueprint.wild(site.x, site.y, site.z, 0, 0, 0, 0, site.seed);
	}
}
