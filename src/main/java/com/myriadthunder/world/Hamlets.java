package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.V6Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.SectLand;
import com.myriadthunder.core.VillageText;
import com.myriadthunder.core.Villages;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static com.myriadthunder.world.Blueprint.st;

/**
 * The villages on a sect's outskirts (2.4.48, new worlds with every sect's lands only): two or three to a sect, out
 * in its fields, open, wary or shuttered by the sect's alignment (core/Villages), each with the mark of its own sect.
 * An open village has an inn, a healer and the sect's liaison hut; a wary one a guest house; a shuttered one a walled
 * courtyard and a lodge outside the wall where a watcher keeps strangers. What a village thinks of you carries to its sect.
 */
public final class Hamlets {
	private Hamlets() {}

	/** The half-width of a village: a square of three lots by three, with lanes between †. A shuttered one is larger, for its wall and the lodge outside it. */
	static final int HALF = 30, SHUT_HALF = 34;
	/** How far out in its lands a village stands †: beyond the courts, in the fields. */
	static final double NEAR = 430, FAR = 760;
	/** The lots: three by three, 16 across, with lanes 2 wide between (TownPlan.LOT). */
	static final int[] LOTS = {-26, -8, 10};
	static final int LOT = TownPlan.LOT;
	static final String[] NAMES = {"Shangqiao", "Dongpo", "Xiaohe", "Lijia", "Taoyuan", "Shiqiao", "Huangtu", "Qingshi", "Maocun", "Liushu", "Zhuxi", "Banpo",
		"Gaotian", "Nanshan", "Yanggu", "Heishi", "Baicao", "Hongyan", "Lianhua", "Wangjia", "Shuikou", "Fengshu", "Cuiping", "Jinniu", "Laohu", "Songbai",
		"Meixi", "Yunxi", "Chashan", "Daogu", "Hejia", "Zhaocun", "Tianwan", "Xiling", "Beigou", "Luotian", "Sanjia", "Qiaotou", "Liangting", "Yaowan",
		"Shanjiao", "Huaxi", "Changgou", "Ganquan", "Wuli"};
	static final String[] ROLES = {"headman", "innkeeper", "healer", "liaison", "host", "watcher", "merchant"};

	public static boolean is(WorldData.Site s) { return s != null && "hamlet".equals(s.kind); }

	static Villages.Style style(WorldData.Site s) { return Villages.Style.values()[Math.max(0, Math.min(2, s.size))]; }

	public static int half(WorldData.Site s) { return style(s) == Villages.Style.SHUT ? SHUT_HALF : HALF; }

	/* ------------------------------------------------------------------ siting */

	/** Site every sect's villages in its own lands (a new world's first start, after the sects). Its own random, so nothing sited after it moves. */
	static void site(ServerLevel lv, WorldData d) {
		if (SectCourts.version(lv) < 2) return;
		List<SectLand.Land> ls = SectLandFunction.lands(lv);
		long lands = SectCourts.seed(lv);
		int v = SectCourts.version(lv);
		ChunkGenerator gen = lv.getChunkSource().getGenerator();
		RandomState rs = lv.getChunkSource().randomState();
		Set<String> names = new HashSet<>();
		int made = 0, wanted = 0;
		for (SectLand.Land l : ls) {
			if (l.sect() == null || Sites.homeOf(d, l.sect()) == null) continue;
			Data.Sect S = Data.sect(l.sect());
			Villages.Style style = Villages.style(l.sect());
			int n = Villages.count(l.sect()), H = style == Villages.Style.SHUT ? SHUT_HALF : HALF;
			Random r = new Random(d.seed ^ 0x4A41E7L ^ l.seed());
			double a0 = r.nextDouble() * Math.PI * 2;
			boolean roads = com.myriadthunder.core.SectForms.form(l) == com.myriadthunder.core.SectForms.Form.PLATEAU;
			for (int i = 0; i < n; i++) {
				wanted++;
				int[] at = null;
				for (int t = 0; t < 24 && at == null; t++) {
					double a = a0 + i * Math.PI * 2 / n + (r.nextDouble() - 0.5) * (t < 8 ? 0.7 : 2.0), rad = NEAR + r.nextDouble() * (FAR - NEAR);
					if (roads) a = com.myriadthunder.core.SectForms.road(l, i, rad);   // 2.4.49: Wind's villages stand on its roads
					at = fits(lv, d, ls, gen, rs, (int) Math.round(l.x() + Math.cos(a) * rad), (int) Math.round(l.z() + Math.sin(a) * rad), H);
				}
				if (at == null) { MyriadThunder.LOGGER.warn("No place found for a village of the {}", S.name()); continue; }
				WorldData.Site s = new WorldData.Site();
				s.planV = Sites.PLAN_V;
				s.id = "hamlet_" + l.sect() + "_" + i; s.kind = "hamlet"; s.sect = l.sect(); s.size = style.ordinal();
				String nm;
				do nm = NAMES[r.nextInt(NAMES.length)]; while (!names.add(nm) && names.size() < NAMES.length);
				s.name = nm + " Village";
				s.x = at[0]; s.y = at[1]; s.z = at[2]; s.seed = r.nextLong();
				s.lands = lands; s.landsV = v;
				s.x0 = s.x - H - Blueprint.MARGIN; s.x1 = s.x + H + Blueprint.MARGIN; s.z0 = s.z - H - Blueprint.MARGIN; s.z1 = s.z + H + Blueprint.MARGIN;
				d.add(s);
				Blueprint b = Sites.plan(s);
				folk(s, b, r);
				Sites.assign(s, b, null);
				made++;
			}
		}
		MyriadThunder.LOGGER.info("Sited {} of {} villages on the sects' outskirts", made, wanted);
	}

	/** Whether a village fits here: dry, nearly level planned land, nothing else on it, and the land as made level too. The place and its height, or null. */
	static int[] fits(ServerLevel lv, WorldData d, List<SectLand.Land> ls, ChunkGenerator gen, RandomState rs, int x, int z, int H) {
		double lo = 1e9, hi = -1e9;
		for (int dx = -H; dx <= H; dx += 5) for (int dz = -H; dz <= H; dz += 5) {
			double h = SectLand.at(ls, x + dx, z + dz)[0];
			lo = Math.min(lo, h); hi = Math.max(hi, h);
		}
		if (lo < SectLand.SEA + 2 || hi - lo > 6) return null;
		int pad = H + Blueprint.MARGIN + 24;
		for (WorldData.Site o : d.sites) if (o.x1 >= x - pad && o.x0 <= x + pad && o.z1 >= z - pad && o.z0 <= z + pad) return null;
		int[] hs = new int[25];
		int k = 0;
		for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) hs[k++] = gen.getBaseHeight(x + i * H / 2, z + j * H / 2, Heightmap.Types.OCEAN_FLOOR_WG, lv, rs);
		java.util.Arrays.sort(hs);
		if (hs[0] <= SectLand.SEA || hs[24] - hs[0] > 8) return null;
		return new int[]{x, hs[12], z};
	}

	/** The village's own people, one at each post: the headman, and by kind the innkeeper, healer, liaison, host or watcher. */
	static void folk(WorldData.Site s, Blueprint b, Random r) {
		for (String role : ROLES) {
			List<int[]> at = b.posts.get(role);
			if (at == null) continue;
			for (int i = 0; i < at.size(); i++) {
				Roster.Member m = new Roster.Member();
				m.id = s.roster.size();
				m.female = !role.equals("watcher") && r.nextInt(100) < 45;
				m.name = Roster.name(r, m.female);
				m.role = role;
				m.r = role.equals("watcher") ? 1 + r.nextInt(2) : role.equals("liaison") ? r.nextInt(2) : 0;   // the sect's own: Qi Refining or Foundation
				m.j = r.nextInt(Data.REALMS[m.r].n());
				s.roster.add(m);
			}
		}
	}

	/* ------------------------------------------------------------------ the plan */

	static Pal pal(String sect, int k, boolean west) {
		Pal h = TownPlan.house(k);
		return switch (sect) {
			case "frost" -> new Pal(Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICKS, st(Blocks.STRIPPED_SPRUCE_LOG), st(Blocks.COBBLESTONE), st(Blocks.STONE_BRICKS), st(Blocks.SPRUCE_PLANKS), st(Blocks.SPRUCE_PLANKS), Blocks.SPRUCE_FENCE, DyeColor.WHITE);
			case "ironmountain" -> new Pal(Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB, Blocks.MUD_BRICKS, st(Blocks.DARK_OAK_LOG), st(Blocks.PACKED_MUD), st(Blocks.COBBLESTONE), st(Blocks.DARK_OAK_PLANKS), st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.BROWN);
			case "furnace" -> new Pal(Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS, st(Blocks.STRIPPED_MANGROVE_LOG), st(Blocks.BRICKS), st(Blocks.STONE_BRICKS), st(Blocks.MANGROVE_PLANKS), st(Blocks.MANGROVE_PLANKS), Blocks.MANGROVE_FENCE, DyeColor.ORANGE);
			case "soul", "bloodmoon" -> new Pal(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, st(Blocks.STRIPPED_DARK_OAK_LOG), h.wall(), st(Blocks.COBBLED_DEEPSLATE), st(Blocks.DARK_OAK_PLANKS), st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.GRAY);
			case "taijisword" -> west
				? new Pal(Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB, Blocks.QUARTZ_BLOCK, st(Blocks.STRIPPED_BIRCH_LOG), st(Blocks.CALCITE), st(Blocks.STONE_BRICKS), st(Blocks.BIRCH_PLANKS), st(Blocks.BIRCH_PLANKS), Blocks.BIRCH_FENCE, DyeColor.WHITE)
				: new Pal(Blocks.POLISHED_BLACKSTONE_STAIRS, Blocks.POLISHED_BLACKSTONE_SLAB, Blocks.POLISHED_BLACKSTONE, st(Blocks.STRIPPED_DARK_OAK_LOG), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.COBBLED_DEEPSLATE), st(Blocks.DARK_OAK_PLANKS), st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.BLACK);
			default -> h;
		};
	}

	/** Which way a lot's house faces: towards the middle of the village. */
	static Direction face(int i, int j) { return j == 0 ? Direction.SOUTH : j == 2 ? Direction.NORTH : i == 0 ? Direction.EAST : Direction.WEST; }

	/** What stands on each lot (i west to east, j north to south): "inn", "healer", "liaison", "host", "headman", "house", "green", "lodge", "field", "" (left for a sect's own piece). */
	static String[][] lots(String sect, Villages.Style st, boolean hidden) {
		String[][] l = lots(st, hidden);
		if (sect.equals("sword") || sect.equals("ironmountain")) l[1][2] = "";   // the drill ground, the waste heaps
		if (sect.equals("phoenix")) l[2][2] = "";                                   // the burned house
		return l;
	}

	static String[][] lots(Villages.Style st, boolean hidden) {
		return switch (st) {
			case OPEN -> new String[][]{{"headman", "healer", "house"}, {"inn", "green", "house"}, {"house", hidden ? "house" : "liaison", "house"}};
			case WARY -> new String[][]{{"headman", "house", "house"}, {"", "road", ""}, {hidden ? "house" : "liaison", "house", "host"}};
			case SHUT -> new String[][]{{"headman", "house", "field"}, {"house", "court", "lodge"}, {"house", "house", "house"}};
		};
	}

	public static Blueprint plan(WorldData.Site s) {
		Villages.Style style = style(s);
		int H = half(s);
		String sect = s.sect == null ? "" : s.sect;
		Data.Sect S = Data.sect(sect);
		boolean hidden = S != null && S.hidden();
		Blueprint b = new Blueprint(s.x, s.y, s.z, -H, -H, H, H, st(Blocks.GRASS_BLOCK), s.seed);
		Random r = b.rand;
		b.zone("village", s.name, -H, -12, -H, H, 40, H, -1, 0, 0);
		BlockState lane = st(Blocks.COARSE_DIRT), square = st(sect.equals("tigercrane") ? Blocks.SAND : Blocks.PACKED_MUD);
		// the lanes between the lots, out to every side
		for (int c : new int[]{-10, 8}) { b.pave(c, -H, c + 1, H, lane); b.pave(-H, c, H, c + 1, lane); }
		String[][] lot = lots(sect, style, hidden);
		int k = 0;
		for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
			int ax = LOTS[i], az = LOTS[j], cx = ax + LOT / 2, cz = az + LOT / 2;
			Direction face = face(i, j);
			Pal p = pal(sect, k++, i == 0 || (i == 1 && j == 0));
			switch (lot[i][j]) {
				case "inn" -> TownPlan.inn(b, ax, az, p, face, 0);
				case "healer" -> { TownPlan.house(b, ax, az, p, face, r, 0); b.post("healer", cx, 1, cz); }
				case "headman" -> { TownPlan.house(b, ax, az, p, face, r, 1); b.post("headman", cx, 1, cz); }
				case "host" -> { TownPlan.house(b, ax, az, p, face, r, 0); b.post("host", cx, 1, cz); }
				case "liaison" -> liaison(b, sect, ax, az, p, face);
				case "house" -> house(b, sect, ax, az, p, face, r);
				case "green" -> green(b, sect, style, square);
				case "road" -> { b.pave(-2, -H, 1, H, lane); shrine(b, sect, false, 3, -3); }
				case "court" -> { b.pave(ax, az, ax + LOT - 1, az + LOT - 1, square); well(b, 0, 0); }
				case "lodge" -> lodge(b, sect, ax, az, p);
				case "field" -> field(b, sect, ax, az, r);
				default -> { }
			}
		}
		if (style == Villages.Style.WARY) fence(b, sect, H);
		if (style == Villages.Style.SHUT) wall(b, sect, H);
		twist(b, s, sect, style, r, H);
		return b.finish();
	}

	/** An ordinary house, or the sect's own kind of one. */
	static void house(Blueprint b, String sect, int ax, int az, Pal p, Direction face, Random r) {
		switch (sect) {
			case "wind" -> tent(b, ax + LOT / 2, az + LOT / 2, r);
			default -> TownPlan.house(b, ax, az, p, face, r, 1 + r.nextInt(2));
		}
	}

	/** The square: a well under a little roof, the sect's shrine with its banner, and the notice board of its orders. */
	static void green(Blueprint b, String sect, Villages.Style style, BlockState square) {
		b.pave(-8, -8, 7, 7, square);
		if (!sect.equals("tigercrane")) well(b, 0, 0);
		shrine(b, sect, style == Villages.Style.OPEN && !sect.equals("bloodmoon"), 0, -6);
		b.set(4, 0, -6, st(Blocks.SPRUCE_FENCE)); b.set(6, 0, -6, st(Blocks.SPRUCE_FENCE));
		b.fill(4, 1, -6, 6, 2, -6, st(Blocks.SPRUCE_PLANKS));
		b.set(5, 3, -6, st(Blocks.SPRUCE_SLAB));
	}

	static void well(Blueprint b, int x, int z) {
		b.ground(x, z, x, z, -1, st(Blocks.STONE_BRICKS));
		b.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, st(Blocks.STONE_BRICKS));
		b.air(x, 0, z, x, 0, z);
		b.set(x, -1, z, st(Blocks.WATER));
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) b.fill(x + sx, 1, z + sz, x + sx, 2, z + sz, st(Blocks.SPRUCE_FENCE));
		b.fill(x - 1, 3, z - 1, x + 1, 3, z + 1, st(Blocks.SPRUCE_SLAB));
	}

	/** A little shrine: a step, an altar and a lantern, and on an open village's square the sect's banner on a pole. */
	static void shrine(Blueprint b, String sect, boolean banner, int x, int z) {
		b.fill(x - 1, 0, z - 1, x + 1, 0, z, st(Blocks.STONE_BRICK_SLAB));
		b.set(x, 1, z - 1, st(Blocks.CHISELED_STONE_BRICKS));
		b.set(x, 2, z - 1, st(Blocks.LANTERN));
		if (!banner) return;
		b.fill(x + 2, 0, z - 1, x + 2, 5, z - 1, st(Blocks.SPRUCE_LOG));
		b.fill(x + 2, 6, z - 1, x + 3, 6, z - 1, st(Blocks.SPRUCE_PLANKS));
		Block bn = V6Wares.BANNER.get(sect);
		if (bn == null) return;
		BlockState bs = bn.defaultBlockState();
		if (bs.hasProperty(HorizontalDirectionalBlock.FACING)) bs = bs.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
		b.set(x + 3, 5, z - 1, bs);
	}

	/** The liaison hut: a small house with a lectern, where the sect's liaison disciple keeps its word (and, from 2.4.54, the measuring). */
	static void liaison(Blueprint b, String sect, int ax, int az, Pal p, Direction face) {
		int x0 = ax + 4, z0 = az + 4, x1 = ax + 11, z1 = az + 10;
		b.hall(x0, z0, x1, z1, 0, 4, pal(sect, 3, true), face, 1, false);
		b.set(x0 + 1, 1, z0 + 1, st(Blocks.LECTERN));
		b.set(x1 - 1, 1, z0 + 1, st(Blocks.BARREL));
		b.set((x0 + x1) / 2, 4, (z0 + z1) / 2, Blueprint.hanging(Blocks.LANTERN));
		b.post("liaison", (x0 + x1) / 2, 1, (z0 + z1) / 2);
		b.zone("liaison", "Liaison hut", x0, 0, z0, x1, 6, z1, -1, 0, 0);
		shrine(b, sect, true, ax + 2, az + 2);
	}

	/** A shuttered village's lodge for outsiders, outside its wall, where the watcher keeps them; a tithe box and a silence stone at the gate. */
	static void lodge(Blueprint b, String sect, int ax, int az, Pal p) {
		int x0 = ax + 2, z0 = az + 3, x1 = ax + 13, z1 = az + 12;
		b.hall(x0, z0, x1, z1, 0, 4, p, Direction.NORTH, 1, false);
		b.bed(x1 - 1, 1, z0 + 1, Direction.NORTH, DyeColor.GRAY);
		b.bed(x1 - 1, 1, z1 - 2, Direction.SOUTH, DyeColor.GRAY);
		if (sect.equals("cauldron")) b.set(x1 - 1, 1, (z0 + z1) / 2, st(Blocks.BREWING_STAND));   // the dispensary, one day a month
		// a table and stools, a stove, the strangers' bags
		int tx = x0 + 3, tz = (z0 + z1) / 2;
		b.set(tx, 1, tz, st(p.fence())); b.set(tx, 2, tz, Blocks.CARPET.pick(DyeColor.BROWN).defaultBlockState());
		b.set(tx + 1, 1, tz, Blueprint.stair(Blocks.SPRUCE_STAIRS, Direction.WEST)); b.set(tx - 1, 1, tz, Blueprint.stair(Blocks.SPRUCE_STAIRS, Direction.EAST));
		b.set(x0 + 1, 1, z0 + 1, st(Blocks.SMOKER)); b.set(x0 + 2, 1, z0 + 1, st(Blocks.BARREL)); b.set(x0 + 1, 1, z1 - 1, st(Blocks.BARREL)); b.set(x0 + 2, 1, z1 - 1, st(Blocks.CHEST));
		b.set(tx, 4, tz, Blueprint.hanging(Blocks.LANTERN));
		b.post("watcher", (x0 + x1) / 2, 1, (z0 + z1) / 2);
		b.zone("lodge", "Lodge", x0, 0, z0, x1, 6, z1, -1, 0, 0);
	}

	/** A field plot: farmland, a channel and a crop. */
	static void field(Blueprint b, String sect, int ax, int az, Random r) {
		BlockState farm = st(Blocks.FARMLAND).setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7);
		Block crop = sect.equals("poison") ? null : new Block[]{Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS}[r.nextInt(4)];
		for (int x = ax + 1; x <= ax + LOT - 2; x++) for (int z = az + 1; z <= az + LOT - 2; z++) {
			if (crop == null) {   // the Valley's villages: fenced herb patches
				boolean edge = x == ax + 1 || x == ax + LOT - 2 || z == az + 1 || z == az + LOT - 2;
				if (edge && !(z == az + LOT - 2 && x == ax + LOT / 2)) b.set(x, 0, z, st(Blocks.OAK_FENCE));
				else if (!edge) b.set(x, 0, z, st(r.nextInt(3) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS));
				continue;
			}
			if ((x - ax) % 5 == 3) { b.ground(x, z, x, z, -1, st(Blocks.DIRT)); b.set(x, -1, z, st(Blocks.WATER)); }
			else { b.pave(x, z, x, z, farm); b.set(x, 0, z, st(crop).trySetValue(net.minecraft.world.level.block.CropBlock.AGE, r.nextInt(8))); }
		}
	}

	/** A wary village's low fence, a gate in it to the north and the south (barred at dusk from 2.4.55). */
	static void fence(Blueprint b, String sect, int H) {
		if (sect.equals("evergreen")) return;   // orchard villages have no fences
		int e = H - 1;
		Block f = sect.equals("frost") || sect.equals("wind") ? Blocks.SPRUCE_FENCE : Blocks.OAK_FENCE;
		for (int t = -e; t <= e; t++) {
			boolean gate = t >= -2 && t <= 1;
			if (!gate) { b.set(t, 0, -e, st(f)); b.set(t, 0, e, st(f)); }
			if (!(t >= -10 && t <= -9) && !(t >= 8 && t <= 9)) { b.set(-e, 0, t, st(f)); b.set(e, 0, t, st(f)); }
		}
	}

	/** A shuttered village's wall round its courtyard (the three northern rows), one gate to the south, and a watch post beside it. */
	static void wall(Blueprint b, String sect, int H) {
		Pal w = TownPlan.house(1);
		Pal wl = new Pal(w.rs(), w.rslab(), w.rfull(), w.pillar(), st(sect.equals("soul") || sect.equals("bloodmoon") ? Blocks.COBBLED_DEEPSLATE : Blocks.COBBLESTONE), w.base(), w.floor(), w.beam(), w.fence(), w.accent());
		int e = H - 6, s = 9;
		for (int x = -e; x <= e; x++) { b.fill(x, 0, -e, x, 2, -e, wl.wall()); if (x < -1 || x > 0) b.fill(x, 0, s, x, 2, s, wl.wall()); }
		for (int z = -e; z <= s; z++) { b.fill(-e, 0, z, -e, 2, z, wl.wall()); b.fill(e, 0, z, e, 2, z, wl.wall()); }
		b.set(-2, 3, s, st(Blocks.LANTERN)); b.set(1, 3, s, st(Blocks.LANTERN));
		// the watch post inside the gate
		b.fill(3, 0, s - 3, 3, 4, s - 3, st(Blocks.SPRUCE_LOG)); b.fill(5, 0, s - 3, 5, 4, s - 3, st(Blocks.SPRUCE_LOG));
		b.fill(3, 0, s - 1, 3, 4, s - 1, st(Blocks.SPRUCE_LOG)); b.fill(5, 0, s - 1, 5, 4, s - 1, st(Blocks.SPRUCE_LOG));
		b.fill(3, 5, s - 3, 5, 5, s - 1, st(Blocks.SPRUCE_PLANKS));
		// the tithe box and the silence stone outside it
		b.set(-3, 0, s + 1, st(Blocks.CHEST));
		b.set(3, 0, s + 1, st(Blocks.COBBLESTONE_WALL)); b.set(3, 1, s + 1, st(Blocks.POLISHED_ANDESITE));
	}

	/** A tent of wool on a frame, and a cart beside it (the Wandering Wind's stops). */
	static void tent(Blueprint b, int cx, int cz, Random r) {
		BlockState wool = Blocks.WOOL.pick(r.nextBoolean() ? DyeColor.WHITE : DyeColor.BROWN).defaultBlockState();
		for (int k = 0; k < 3; k++) b.fill(cx - 3 + k, k, cz - 3 + k, cx + 3 - k, k, cz + 3 - k, wool);
		b.air(cx - 2, 0, cz - 2, cx + 2, 1, cz + 2);
		b.air(cx, 0, cz + 3, cx, 1, cz + 3);
		b.bed(cx - 1, 0, cz - 1, Direction.SOUTH, DyeColor.BROWN);
		b.set(cx + 1, 0, cz - 1, st(Blocks.BARREL));
		b.extra(cx, 0, cz + 1, "villager");
		b.fill(cx + 5, 0, cz - 1, cx + 5, 0, cz + 1, st(Blocks.SPRUCE_SLAB));
		b.set(cx + 5, 1, cz, st(Blocks.BARREL)); b.set(cx + 5, 1, cz + 1, st(Blocks.CHEST));
	}

	/** Each sect's mark on its villages (the Outskirts line of its card in the layout sheet). */
	static void twist(Blueprint b, WorldData.Site s, String sect, Villages.Style style, Random r, int H) {
		switch (sect) {
			case "thunder" -> {   // the copper rod and the notice board of the Peak's verdicts
				b.fill(-6, 0, -6, -6, 10, -6, st(Blocks.STONE_BRICK_WALL));
				b.set(-6, 11, -6, st(Blocks.LIGHTNING_ROD.waxed().pick(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED)));
			}
			case "sword" -> {     // the drill ground on the southern lot: hay and targets in a row
				b.pave(-8, 10, 7, 25, st(Blocks.PACKED_MUD));
				for (int x = -6; x <= 6; x += 4) { b.set(x, 0, 23, st(Blocks.HAY_BLOCK)); b.set(x, 1, 23, st(Blocks.TARGET)); }
			}
			case "verdant", "evergreen" -> {   // herb gardens at the doors, or an orchard round the houses
				for (int t = -H + 2; t <= H - 2; t += 3) for (int[] at : new int[][]{{t, -H + 1}, {t, H - 1}, {-H + 1, t}, {H - 1, t}}) {
					if (Math.abs(at[0] + 0.5) < 3 || Math.abs(at[1] + 0.5) < 3) continue;
					if (sect.equals("evergreen")) { if (r.nextInt(3) == 0) b.tree(at[0], 0, at[1], Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, 6 + r.nextInt(3)); }
					else b.set(at[0], 0, at[1], st(new Block[]{Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.OXEYE_DAISY}[r.nextInt(5)]));
				}
				if (sect.equals("evergreen")) for (int x : new int[]{-5, 4}) for (int z : new int[]{-22, -14, 14, 22}) b.tree(x, 0, z, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 5);
			}
			case "ironmountain" -> {   // waste heaps from the quarry by the southern lot
				for (int[] hp : new int[][]{{-4, 18}, {4, 20}}) for (int k = 0; k < 3; k++) b.fill(hp[0] - 2 + k, k, hp[1] - 2 + k, hp[0] + 2 - k, k, hp[1] + 2 - k, st(k == 2 ? Blocks.GRAVEL : Blocks.COBBLESTONE));
			}
			case "tigercrane" -> {     // the dojo yard on the square, a low fence round the sand
				for (int t = -8; t <= 7; t++) { if (Math.abs(t + 0.5) > 2) { b.set(t, 0, -8, st(Blocks.BAMBOO_FENCE)); b.set(t, 0, 7, st(Blocks.BAMBOO_FENCE)); } if (Math.abs(t + 0.5) > 2) { b.set(-8, 0, t, st(Blocks.BAMBOO_FENCE)); b.set(7, 0, t, st(Blocks.BAMBOO_FENCE)); } }
			}
			case "poison" -> {   // jars of antidote by the gate
				b.set(-6, 0, 10, st(Blocks.DECORATED_POT)); b.set(5, 0, 10, st(Blocks.DECORATED_POT));
			}
			case "soul" -> {     // a lantern on every door, and the names of the dead on a wall in the courtyard
				for (int[] l : new int[][]{{-11, -11}, {-8, -11}, {7, -11}, {10, -11}, {-11, 7}, {10, 7}}) b.set(l[0], 0, l[1], st(Blocks.SOUL_LANTERN));
				b.fill(-4, 0, -6, 4, 2, -6, st(Blocks.POLISHED_BLACKSTONE_BRICKS));
				b.set(0, 3, -6, st(Blocks.SOUL_LANTERN));
			}
			case "wind" -> {   // the merchants' inn on the road
				TownPlan.inn(b, LOTS[1], LOTS[0], pal(sect, 2, false), Direction.SOUTH, 0);
			}
			case "vajra" -> {  // saffron cloth on the washing lines
				for (int z : new int[]{-28, 27}) {
					b.fill(-6, 0, z, -6, 2, z, st(Blocks.OAK_FENCE)); b.fill(6, 0, z, 6, 2, z, st(Blocks.OAK_FENCE));
					b.fill(-5, 3, z, 5, 3, z, st(Blocks.OAK_FENCE));
					for (int x = -4; x <= 4; x += 2) b.set(x, 2, z, Blocks.WOOL.pick(DyeColor.ORANGE).defaultBlockState());
				}
			}
			case "bagua" -> {  // the record house on the road's north end, its shelves of ledgers
				b.hall(-6, -26, 5, -18, 0, 4, pal(sect, 4, true), Direction.SOUTH, 1, false);
				b.fill(-5, 1, -25, 4, 2, -25, st(Blocks.BOOKSHELF));
				b.set(0, 1, -21, st(Blocks.LECTERN));
			}
			case "starpalace" -> {   // the night market on the road
				DyeColor[] awn = {DyeColor.BLUE, DyeColor.PURPLE, DyeColor.BLACK, DyeColor.CYAN};
				for (int k = 0; k < 4; k++) {
					int cx = k % 2 == 0 ? -5 : 5, cz = k < 2 ? -20 : 18;
					TownPlan.stall(b, cx, cz, awn[k], k < 2 ? Direction.SOUTH : Direction.NORTH, TownPlan.house(k));
					if (k % 2 == 0) b.post("merchant", cx, 0, cz);
				}
			}
			case "taijisword" -> {   // the stream between the white houses and the dark, bridged on the lanes
				for (int z = -H + 3; z <= H - 3; z++) {
					boolean bridge = (z >= -10 && z <= -9) || (z >= 8 && z <= 9) || (z >= -1 && z <= 0);
					b.ground(-1, z, 0, z, -1, st(Blocks.GRAVEL));
					if (bridge) { b.set(-1, -1, z, st(Blocks.WATER)); b.set(0, -1, z, st(Blocks.WATER)); b.set(-1, 0, z, st(Blocks.SPRUCE_SLAB)); b.set(0, 0, z, st(Blocks.SPRUCE_SLAB)); }
					else { b.set(-1, -1, z, st(Blocks.WATER)); b.set(0, -1, z, st(Blocks.WATER)); }
				}
			}
			case "furnace" -> {   // the public furnace and its chimney, and herb-drying racks
				b.fill(4, 0, 2, 6, 0, 4, st(Blocks.BRICKS));
				b.set(5, 1, 2, st(Blocks.BLAST_FURNACE));
				b.fill(5, 1, 4, 5, 5, 4, st(Blocks.BRICKS));
				for (int x = -6; x <= -3; x++) { b.set(x, 0, 4, st(Blocks.MANGROVE_FENCE)); b.set(x, 1, 4, st(Blocks.HAY_BLOCK)); }
			}
			case "phoenix" -> {   // a burned house kept standing on purpose (the south-east lot is left for it)
				int ax = LOTS[2] + 3, az = LOTS[2] + 4;
				b.pave(LOTS[2], LOTS[2], LOTS[2] + LOT - 1, LOTS[2] + LOT - 1, st(Blocks.COARSE_DIRT));
				for (int x = ax; x <= ax + 9; x++) for (int z = az; z <= az + 7; z++) {
					if (x != ax && x != ax + 9 && z != az && z != az + 7) continue;
					int h = r.nextInt(3);
					if (h > 0) b.fill(x, 0, z, x, h - 1, z, st(r.nextBoolean() ? Blocks.BLACKSTONE : Blocks.BASALT));
				}
			}
			case "bloodmoon" -> {   // a faint red mark on some doors
				for (int[] l : new int[][]{{-11, -11}, {10, 7}, {-11, 7}}) b.set(l[0], 0, l[1], Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
			}
			case "dragon" -> {   // the tide gauge, and sea-green nets drying on the road
				b.fill(4, 0, 18, 4, 6, 18, st(Blocks.STONE_BRICKS));
				for (int y = 1; y <= 6; y += 2) b.set(4, y, 18, st(Blocks.PRISMARINE_BRICKS));
				for (int x = -6; x <= -2; x++) { b.set(x, 0, -20, st(Blocks.OAK_FENCE)); b.set(x, 1, -20, Blocks.CARPET.pick(DyeColor.GREEN).defaultBlockState()); }
			}
			default -> { }
		}
	}

	/* ------------------------------------------------------------------ talking */

	static String k(String key, Object... args) { return Lang.k(VillageText.P + key, args); }

	/** A village's people: the headman, and the innkeeper, healer, liaison, host or watcher. */
	static void talk(ServerPlayer p, Cultivator c, Rules.D d, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		Villages.Style style = style(s);
		Data.Sect S = s.sect == null ? null : Data.sect(s.sect);
		boolean own = s.sect != null && s.sect.equals(c.sect), serves = own || Villages.serves(c, s.id, s.sect);
		switch (m.role) {
			case "headman" -> {
				double o = Villages.opinion(c, s.id);
				t.say(!serves ? k("greet.cold") : Villages.band(o) >= 4 ? k("greet.warm") : k("greet." + style.name().toLowerCase(java.util.Locale.ROOT)));
				if (s.sect != null) t.opt(k("opt.lore"), null, true, q -> SectLife.note(q, s.name, k("lore." + s.sect)));
				t.opt(k("opt.mind"), null, true, q -> SectLife.note(q, s.name, k("mind." + Villages.band(Villages.opinion(ServerLogic.get(q), s.id))), S == null ? "" : k("mind.link", S.name())));
			}
			case "innkeeper" -> {
				if (!serves) { t.say(k("refuse")); return; }
				t.say(k("inn.hello"));
				t.opt(k("inn.meal"), null, SectLife.count(p, Items.EMERALD) >= 1, q -> { if (SectLife.pay(q, Items.EMERALD, 1)) { q.getFoodData().eat(20, 1.0f); q.heal(8); served(q, s); } });
				t.opt(k("inn.room"), k("inn.room.tip"), SectLife.count(p, Items.EMERALD) >= 3, q -> {
					if (!SectLife.pay(q, Items.EMERALD, 3)) return;
					q.heal(q.getMaxHealth()); q.getFoodData().eat(20, 1.0f);
					q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 0));
					ServerLogic.say(q, k("inn.slept"));
					served(q, s);
				});
				if (style == Villages.Style.OPEN) t.opt(k("inn.news"), null, true, q -> SectLife.rumour(q, People.title(s, m)));   // an open village tells the sect's news
			}
			case "healer" -> {
				if (!serves) { t.say(k("refuse")); return; }
				t.say(k("healer.hello"));
				t.opt(k("healer.heal"), k("healer.heal.tip"), SectLife.count(p, Items.EMERALD) >= 2, q -> {
					if (!SectLife.pay(q, Items.EMERALD, 2)) return;
					q.heal(q.getMaxHealth());
					for (var e : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.SLOWNESS, MobEffects.NAUSEA, MobEffects.HUNGER, MobEffects.MINING_FATIGUE)) q.removeEffect(e);
					ServerLogic.say(q, k("healer.done"));
					served(q, s);
				});
			}
			case "liaison" -> {
				WorldData.Site home = S == null ? null : Sites.homeOf(SectLife.data(p), S.id());
				if (own) { t.say(k("liaison.own")); return; }
				if (home == null) { t.say(k("refuse")); return; }
				t.say(k("liaison.hello", S.name(), WorldData.direction(p.getX(), p.getZ(), home.x, home.z), Math.round(home.dist(p.getX(), p.getZ()) / 50.0) * 50));
				if (!c.known.contains(S.id())) c.known.add(S.id());
				EntryFlow.offerMeasure(t, c, S, "stone");   // 2.4.54: the measuring stone, and the sect's carriage
				EntryFlow.offerCarriage(t, p, c, S);
			}
			case "watcher" -> {
				t.say(own ? k("watcher.own") : serves ? k("watcher.out") : k("refuse"));
				if (!own && serves && c.sect == null) EntryFlow.offerMeasure(t, c, S, "bowl");   // 2.4.54: a bowl of water
			}
			case "host" -> {
				if (!serves) { t.say(k("refuse")); return; }
				t.say(k("host.hello"));
				long day = p.level().getOverworldClockTime() / 24000L;
				String key = "host:" + s.id;
				boolean fed = c.askedDay.getOrDefault(key, -1L) == day;
				t.opt(k("host.meal"), fed ? k("host.again") : null, !fed, q -> {
					Cultivator cc = ServerLogic.get(q);
					if (cc.askedDay.getOrDefault(key, -1L) == day) return;
					cc.askedDay.put(key, day);
					ServerLogic.give(q, new ItemStack(Items.BREAD, 2));
					ServerLogic.say(q, k("host.fed"));
				});
			}
			default -> SectLife.townTalk(p, c, d, s, m, t);
		}
	}

	/** A paid service in a village: it warms to you a little, and so does its sect. */
	static void served(ServerPlayer q, WorldData.Site s) {
		Villages.traded(ServerLogic.get(q), s.id, s.sect);
	}

	/** One of a village's people has been killed by a player: the village turns cold, and its sect hears of it. */
	static void killed(Cultivator c, WorldData.Site s) {
		Villages.change(c, s.id, s.sect, Villages.KILL);
		s.anger = 600;
	}
}
