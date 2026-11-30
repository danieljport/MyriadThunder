package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Logic;
import com.myriadthunder.Wares;
import com.myriadthunder.Gates;
import com.myriadthunder.ModContent;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Roadside;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.myriadthunder.world.Blueprint.st;

/**
 * 2.4.34 (plan 6a): hermitages and inheritance sites. A hermitage is a hut, a well, a garden and a drying rack in the
 * countryside with one hermit; an inheritance site is a forgotten master's grave whose lingering will speaks once to each
 * cultivator. Both are sited once per world, on land nobody has saved yet, between Roadside.NEAR and FAR blocks from a
 * town or a sect, clear of the great roads. The rules are in core/Roadside.
 */
public final class Hermitage {
	private Hermitage() {}

	static final String P = Lang.NS + "roadside.";
	static final int HALF = 10, GRAVE = 7;

	/* ------------------------------------------------------------------ siting */

	/** Site the hermitages and graves of a world once (a new world after its peak; an old world on its next start). */
	static void site(ServerLevel lv, WorldData d) {
		if (d.roadside) return;
		Random r = new Random(d.seed ^ 0x4E5317A6EL);
		List<WorldData.Site> anchors = new ArrayList<>();
		for (WorldData.Site s : d.sites) if (s.parent == null && (s.kind.equals("sect") || s.kind.equals("town") || s.kind.equals("city") || s.kind.equals("capital"))) anchors.add(s);
		if (anchors.isEmpty()) return;   // not sited yet: tried again with the world's siting
		d.roadside = true;
		d.touch();
		int made = 0, graves = 0;
		for (int i = 0; i < Roadside.HERMITAGES + Roadside.INHERITANCES; i++) {
			boolean grave = i >= Roadside.HERMITAGES;
			WorldData.Site a = anchors.get(r.nextInt(anchors.size()));
			int edge = Math.max(a.x1 - a.x0, a.z1 - a.z0) / 2;
			int half = grave ? GRAVE : HALF;
			Sites.Probe p = null;
			for (int t = 0; t < 3 && p == null; t++) {
				Sites.Probe q = Sites.find(lv, d, r, a.x, a.z, edge + Roadside.NEAR, edge + Roadside.FAR, half, 40, 12);
				if (q != null && q.score() < 12 && !onRoad(d, q.x(), q.z(), (int) ((half + Blueprint.MARGIN) * 1.5 + 4))) p = q;
			}
			if (p == null) continue;
			WorldData.Site s = new WorldData.Site();
			s.planV = Sites.PLAN_V;
			s.seed = r.nextLong();
			s.x = p.x(); s.y = p.y(); s.z = p.z();
			s.x0 = p.x() - half - Blueprint.MARGIN; s.x1 = p.x() + half + Blueprint.MARGIN; s.z0 = p.z() - half - Blueprint.MARGIN; s.z1 = p.z() + half + Blueprint.MARGIN;
			if (grave) {
				s.id = "grave_" + graves++; s.kind = "inheritance";
				s.size = 1 + r.nextInt(6);   // the tier of the lost methods it holds a fragment of
				s.roster = remnant(s.seed);
				s.name = "The grave of " + s.roster.get(0).name;
			} else {
				boolean martial = i % 2 == 1;
				s.id = "hermitage_" + made++; s.kind = "hermitage";
				s.size = martial ? 10 : 1 + r.nextInt(2) + (r.nextBoolean() ? 0 : 20);   // qi: lo rank 1 or 2, +20 for the Heaven road; martial: 10
				s.roster = hermit(s.seed, martial);
				s.name = (martial ? "The hut of the wandering master " : "The hermitage of ") + s.roster.get(0).name;
			}
			d.add(s);
			Sites.assign(s, Sites.plan(s), null);
			Sites.enqueue(lv, s);
		}
		MyriadThunder.LOGGER.info("Myriad Thunder sited {} hermitages and {} inheritance graves", made, graves);
	}

	/** Whether a great road passes within reach of (x, z). */
	static boolean onRoad(WorldData d, int x, int z, int reach) {
		if (d.roads == null) return false;
		for (int[] b : d.roads) for (int i = 0; i + 3 < b.length; i += 2) {
			double ax = b[i], az = b[i + 1], bx = b[i + 2], bz = b[i + 3];
			double vx = bx - ax, vz = bz - az, len = vx * vx + vz * vz;
			double t = len <= 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / len));
			if (Math.hypot(ax + vx * t - x, az + vz * t - z) < reach) return true;
		}
		return false;
	}

	static boolean martial(WorldData.Site s) { return s.size == 10; }
	static boolean earth(WorldData.Site s) { return s.size < 20; }
	static int lo(WorldData.Site s) { return s.size % 20; }

	static List<Roster.Member> hermit(long seed, boolean martial) {
		List<Roster.Member> out = new ArrayList<>();
		Random r = new Random(seed ^ 0x4E53L);
		Roster.Member m = Roster.make(out, r, Data.RANK_ELDER, martial ? 2 : 5, martial ? Roster.stage(r, 5, 6) : Roster.stage(r, 0, 2), null);
		m.role = martial ? "martial_hermit" : "hermit";
		return out;
	}

	static List<Roster.Member> remnant(long seed) {
		List<Roster.Member> out = new ArrayList<>();
		Random r = new Random(seed ^ 0x6EA7EL);
		Roster.Member m = Roster.make(out, r, Data.RANK_ELDER, 6, Roster.stage(r, 0, 3), null);
		m.role = "remnant";
		return out;
	}

	/* ------------------------------------------------------------------ plans */

	static Blueprint plan(WorldData.Site s) {
		return s.kind.equals("inheritance") ? grave(s) : hut(s);
	}

	static Blueprint hut(WorldData.Site s) {
		Blueprint b = new Blueprint(s.x, s.y, s.z, -HALF, -HALF, HALF, HALF, st(Blocks.GRASS_BLOCK), s.seed);
		Pal p = SectPlan.pal(martial(s) ? "vajra" : "evergreen");
		b.hall(-4, -6, 4, 0, 0, 4, p, Direction.SOUTH, 1, false);
		b.bed(-3, 1, -5, Direction.SOUTH, p.accent());
		b.set(0, 1, -4, st(Wares.MAT[martial(s) ? 0 : 1]));
		b.set(3, 1, -5, st(Blocks.CHEST)); b.extra(3, 1, -5, "chest:hermit");
		b.set(2, 1, -5, st(Blocks.LECTERN));
		b.set(-3, 1, -1, st(Blocks.BARREL));
		// the well
		for (int x = 5; x <= 7; x++) for (int z = 3; z <= 5; z++) b.set(x, 0, z, st(x == 6 && z == 4 ? Blocks.WATER : Blocks.COBBLESTONE));
		b.set(6, -1, 4, st(Blocks.WATER));
		b.set(5, 1, 3, st(Blocks.SPRUCE_FENCE)); b.set(7, 1, 5, st(Blocks.SPRUCE_FENCE));
		b.set(5, 2, 3, st(Blocks.SPRUCE_SLAB)); b.set(7, 2, 5, st(Blocks.SPRUCE_SLAB));
		// the garden
		b.pave(-8, 3, -4, 7, st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7));
		Random r = b.rand;
		for (int x = -8; x <= -4; x++) for (int z = 3; z <= 7; z++)
			b.set(x, 0, z, st(r.nextInt(3) == 0 ? Blocks.WHEAT : r.nextBoolean() ? Blocks.CARROTS : Blocks.POTATOES).setValue(CropBlock.AGE, Math.min(3, 1 + r.nextInt(3))));
		b.set(-6, -1, 5, st(Blocks.WATER));
		b.set(-6, 0, 5, st(Blocks.AIR));
		// the drying rack
		for (int x = 2; x <= 6; x += 2) { b.set(x, 0, 8, st(Blocks.SPRUCE_FENCE)); b.set(x, 1, 8, st(Blocks.SPRUCE_FENCE)); }
		for (int x = 2; x <= 6; x++) b.set(x, 2, 8, st(Blocks.SPRUCE_SLAB));
		b.set(3, 0, 8, st(Blocks.HAY_BLOCK)); b.set(5, 0, 8, st(Blocks.DRIED_KELP_BLOCK));
		b.tree(-7, 0, -7, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 6);
		b.tree(8, 0, -6, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, 5);
		if (martial(s)) { b.set(-1, 0, 4, st(Blocks.SPRUCE_FENCE)); b.set(-1, 1, 4, st(Blocks.TARGET)); }
		b.zone("hermitage", s.name, -HALF, 0, -HALF, HALF, 12, HALF, -1, 0.1, 0);
		b.post(martial(s) ? "martial_hermit" : "hermit", 1, 0, 2);
		return b.finish();
	}

	static Blueprint grave(WorldData.Site s) {
		Blueprint b = new Blueprint(s.x, s.y, s.z, -GRAVE, -GRAVE, GRAVE, GRAVE, st(Blocks.GRASS_BLOCK), s.seed);
		Random r = b.rand;
		// a low mound of earth and moss
		for (int x = -4; x <= 4; x++) for (int z = -5; z <= 1; z++) {
			double e = (x * x) / 16.0 + ((z + 2) * (z + 2)) / 9.0;
			if (e > 1) continue;
			b.set(x, 0, z, st(r.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COARSE_DIRT));
			if (e < 0.45) b.set(x, 1, z, st(r.nextBoolean() ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE));
		}
		// the stele, the offering and the cache
		b.fill(0, 0, 2, 0, 2, 2, st(Blocks.STONE_BRICKS));
		b.set(0, 3, 2, st(Blocks.CHISELED_STONE_BRICKS));
		b.set(0, 0, 3, st(Blocks.CHEST)); b.extra(0, 0, 3, "chest:inheritance");
		b.set(-1, 0, 3, st(Blocks.CANDLE)); b.set(1, 0, 3, st(Blocks.CANDLE));
		for (int sx = -3; sx <= 3; sx += 6) { b.set(sx, 0, 4, st(Blocks.STONE_BRICK_WALL)); b.set(sx, 1, 4, st(Blocks.LANTERN)); }
		b.pave(-1, 4, 1, 6, st(Blocks.GRAVEL));
		b.tree(-6, 0, -5, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, 5);
		b.zone("inheritance", s.name, -GRAVE, 0, -GRAVE, GRAVE, 10, GRAVE, -1, 0.1, 0);
		b.post("remnant", 2, 0, 4);
		return b.finish();
	}

	/** What a hermit's chest and a grave's cache hold. */
	static void fill(Container c, String kind, Random r, WorldData.Site s) {
		if (kind.equals("inheritance")) {
			int g = Math.max(1, Math.min(3, (s == null ? 1 : s.size + 1) / 2));
			Sites.put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[g], 2 + r.nextInt(4)));
			Sites.put(c, r, ModContent.ingredient(Data.Ingredient.HERB_RARE, Math.max(1, s == null ? 1 : s.size), 2 + r.nextInt(3)));
			Sites.put(c, r, ModContent.ingredient(Data.Ingredient.BEAST_CORE, Math.max(1, s == null ? 1 : s.size), 1 + r.nextInt(3)));
			if (r.nextInt(2) == 0) Sites.put(c, r, Wares.weapon(Data.WeaponKind.values()[r.nextInt(4)], 1));
		} else {
			Sites.put(c, r, new ItemStack(Items.BREAD, 3 + r.nextInt(4)));
			Sites.put(c, r, ModContent.ingredient(Data.Ingredient.HERB_COMMON, 1 + r.nextInt(3), 3 + r.nextInt(5)));
			Sites.put(c, r, new ItemStack(Wares.CRYSTAL_ITEM[0], 1 + r.nextInt(3)));
		}
	}

	/* ------------------------------------------------------------------ talk */

	static String teaches(WorldData.Site s, Cultivator c, Rules.D d) {
		if (martial(s)) return Roadside.martialFor(c.methods.known.keySet(), d.tau, id -> Methods.GRADES[Methods.get(id).grade()].tau());
		String m = Roadside.canonFor(Roadside.canons(earth(s), lo(s)), Roadside.hermitOpens(c.sect, c.rank, d.tau));
		return m == null || c.methods.known.containsKey(m) || Methods.get(m) == null || Methods.whyNotLearn(c, Methods.get(m)) != null ? null : m;
	}

	static long today(ServerPlayer p) { return Schedule.day(p.level().getServer().overworld().getOverworldClockTime()); }

	static void hermitTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		boolean mart = martial(s);
		t.say(Lang.k(P + (mart ? "martial.intro" : "intro")));
		if (s.id.equals(c.hermit)) {
			String id = teaches(s, c, d);
			if (id == null) t.say(Lang.k(P + "nothing"));
			else if (waiting(c, p, id)) t.say(Lang.k(P + (Roadside.days(id) > 1 ? "later" : "tomorrow")));
			else t.opt(Lang.k(P + "lesson", Methods.get(id).name()), null, true, q -> lesson(q, s));
			t.opt(Lang.k(P + "leave"), null, true, q -> { ServerLogic.get(q).hermit = null; ServerLogic.say(q, Lang.k(P + "left")); });
			return;
		}
		if (c.hermit != null) { t.say(Lang.k(P + "other")); return; }
		if (mart ? c.path() == Data.Path.CULTIVATOR : c.path() == Data.Path.MARTIAL) { t.say(Lang.k(P + (mart ? "notqi" : "notmartial"))); return; }
		if (d.tau < Roadside.ASK_TAU) { t.say(Lang.k(P + "young")); return; }
		if (teaches(s, c, d) == null) { t.say(Lang.k(P + "nothing")); return; }   // 2.4.59: never taken in with nothing to learn
		t.opt(Lang.k(P + "ask"), Lang.k(P + "ask.tip"), true, q -> {
			String why = Gates.spar(q, SectLife.BODY, People.skin(s, m), People.title(s, m), Roadside.TEST_GAP, 120, null, () -> {
				Cultivator cc = ServerLogic.get(q);
				cc.hermit = s.id;
				ServerLogic.say(q, Lang.k(P + "accepted"));
			}, () -> ServerLogic.say(q, Lang.k(P + "refused")));
			if (why != null) SectLife.note(q, People.title(s, m), why);
		});
	}

	/** Whether the last lesson was too recent for the next in this method (a day, or three for the Heaven canon). */
	static boolean waiting(Cultivator c, ServerPlayer p, String id) { return c.hermitDay >= 0 && today(p) - c.hermitDay < Roadside.days(id); }

	/** Today's lesson: one fragment of what the hermit teaches you now. */
	public static void lesson(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		if (!s.id.equals(c.hermit)) return;
		String id = teaches(s, c, Rules.derive(c));
		if (id == null || waiting(c, p, id)) return;
		c.hermitDay = today(p);
		boolean done = Methods.addFragment(c, id);
		String name = Methods.get(id).name();
		if (done) ServerLogic.say(p, Lang.k(P + "learned", name));
		else ServerLogic.say(p, Lang.k(P + "fragment", name, c.methods.frags.getOrDefault(id, 0), Methods.FRAGMENTS));
	}

	static void remnantTalk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		t.say(Lang.k(P + "remnant.intro"));
		if (c.graves.contains(s.id)) { t.say(Lang.k(P + "remnant.done")); return; }
		t.opt(Lang.k(P + "remnant.kneel"), null, true, q -> inherit(q, s));
	}

	/** Once for each cultivator: a fragment of a lost method and half an hour's insight. */
	public static void inherit(ServerPlayer p, WorldData.Site s) {
		Cultivator c = ServerLogic.get(p);
		if (c.graves.contains(s.id)) return;
		c.graves.add(s.id);
		Rules.D d = Rules.derive(c);
		double ins = Data.insightBase(d.tau) * Roadside.INHERIT_INSIGHT_S;
		c.insight += ins;
		String id = null;
		for (int k = 0; k < 10 && id == null; k++) id = Methods.fragmentFor(c, Math.max(1, Math.min(10, s.size + k)), new Random(s.seed ^ p.getUUID().getLeastSignificantBits()));
		if (id != null) {
			boolean done = Methods.addFragment(c, id);
			ServerLogic.say(p, Lang.k(P + (done ? "remnant.learned" : "remnant.fragment"), Methods.get(id).name(), Math.round(ins)));
		} else ServerLogic.say(p, Lang.k(P + "remnant.insight", Math.round(ins)));
	}

	/** Now and then a townsperson speaks of the nearest hermitage you have not found. */
	static void hint(ServerPlayer p, Cultivator c, WorldData.Site at, SectLife.Talk t) {
		if (p.getRandom().nextInt(6) != 0) return;
		WorldData d = SectLife.data(p);
		WorldData.Site best = null;
		double bd = Double.MAX_VALUE;
		for (WorldData.Site s : d.sites) {
			if (!s.kind.equals("hermitage") || c.places.contains(s.id)) continue;
			double dd = Math.hypot(s.x - p.getX(), s.z - p.getZ());
			if (dd < bd) { bd = dd; best = s; }
		}
		if (best == null || bd > 3000) return;
		t.say(Lang.k(P + (martial(best) ? "hint.martial" : "hint"), WorldData.direction(p.getX(), p.getZ(), best.x, best.z), Math.round(bd / 50) * 50));
	}
}
