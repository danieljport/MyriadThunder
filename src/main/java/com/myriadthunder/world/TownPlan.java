package com.myriadthunder.world;

import com.myriadthunder.Wares;
import com.myriadthunder.world.Blueprint.Pal;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.Blueprint.stair;

/**
 * Walled towns and cities, the imperial capital, cultivator family compounds and sect camps.
 *
 * A town is a square inside a wall with a gate on each side, two avenues that cross at a market square, and
 * lots between them: houses, taller shop-houses, inns and the walled compounds of cultivator families. The
 * capital is the largest of them, and the whole north of it is the emperor's palace.
 */
public final class TownPlan {
	private TownPlan() {}

	static final int LOT = 16, PITCH = 18;

	public static int half(WorldData.Site s) { return s.kind.equals("capital") ? 100 : s.size >= 2 ? 72 : 48; }

	static BlockState terracotta(DyeColor c) { return Blocks.DYED_TERRACOTTA.pick(c).defaultBlockState(); }
	static BlockState concrete(DyeColor c) { return Blocks.CONCRETE.pick(c).defaultBlockState(); }

	static final Pal[] HOUSES = {
		new Pal(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES, st(Blocks.STRIPPED_SPRUCE_LOG), null, st(Blocks.STONE_BRICKS), st(Blocks.SPRUCE_PLANKS), st(Blocks.SPRUCE_PLANKS), Blocks.SPRUCE_FENCE, DyeColor.RED),
		new Pal(Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS, st(Blocks.STRIPPED_OAK_LOG), null, st(Blocks.COBBLESTONE), st(Blocks.OAK_PLANKS), st(Blocks.OAK_PLANKS), Blocks.OAK_FENCE, DyeColor.BROWN),
		new Pal(Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE, st(Blocks.STRIPPED_DARK_OAK_LOG), null, st(Blocks.STONE_BRICKS), st(Blocks.DARK_OAK_PLANKS), st(Blocks.DARK_OAK_PLANKS), Blocks.DARK_OAK_FENCE, DyeColor.GREEN),
	};
	static Pal house(int i) {
		Pal h = HOUSES[i % HOUSES.length];
		return new Pal(h.rs(), h.rslab(), h.rfull(), h.pillar(), i % 2 == 0 ? terracotta(DyeColor.WHITE) : st(Blocks.SMOOTH_SANDSTONE), h.base(), h.floor(), h.beam(), h.fence(), h.accent());
	}
	static Pal cityWall() {
		return new Pal(Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICKS, st(Blocks.STRIPPED_SPRUCE_LOG), st(Blocks.STONE_BRICKS), st(Blocks.COBBLED_DEEPSLATE), st(Blocks.STONE_BRICKS), st(Blocks.SPRUCE_PLANKS), Blocks.SPRUCE_FENCE, DyeColor.RED);
	}
	static Pal palace() {
		return new Pal(Blocks.CONCRETE_STAIRS.pick(DyeColor.YELLOW), Blocks.CONCRETE_SLAB.pick(DyeColor.YELLOW), Blocks.CONCRETE.pick(DyeColor.YELLOW), st(Blocks.STRIPPED_MANGROVE_LOG), concrete(DyeColor.RED), st(Blocks.SMOOTH_QUARTZ), st(Blocks.POLISHED_ANDESITE), st(Blocks.MANGROVE_PLANKS), Blocks.MANGROVE_FENCE, DyeColor.YELLOW);
	}

	static final Block[] JOBS = {Blocks.COMPOSTER, Blocks.SMITHING_TABLE, Blocks.LOOM, Blocks.LECTERN, Blocks.BARREL, Blocks.CARTOGRAPHY_TABLE, Blocks.FLETCHING_TABLE, Blocks.STONECUTTER, Blocks.BREWING_STAND, Blocks.BLAST_FURNACE, Blocks.SMOKER, Blocks.CAULDRON, Blocks.GRINDSTONE};

	public static Blueprint build(WorldData.Site site) {
		return switch (site.kind) {
			case "camp" -> camp(site);
			case "family" -> site.estate != null ? EstatePlan.build(site) : lone(site);   // 2.5.1.6: an estate draws on its kit; every other family as before
			case "hermitage", "inheritance" -> Hermitage.plan(site);   // 2.4.34
			case "hamlet" -> Hamlets.plan(site);                         // 2.4.48
			case "charter" -> CharterCourts.plan(site);                  // 2.5.1.7 (D-C8): a court is its capital's child; a stray top-level one draws nothing, never a walled town
			default -> TownWards.is(site) ? TownWards.build(site) : town(site);   // 2.4.53: the layout sheet's towns
		};
	}

	/* ------------------------------------------------------------------ towns, cities, the capital */

	static Blueprint town(WorldData.Site site) {
		boolean capital = site.kind.equals("capital");
		int H = half(site);
		Blueprint b = new Blueprint(site.x, site.y, site.z, -H, -H, H, H, st(Blocks.GRASS_BLOCK), site.seed);
		Random r = b.rand;
		Pal w = cityWall();
		BlockState road = st(Blocks.STONE_BRICKS), lane = st(Blocks.GRAVEL), square = st(Blocks.POLISHED_ANDESITE);
		b.zone("town", site.name, -H, -20, -H, H, 100, H, -1, 0, 0);
		// walls, gates, avenues
		int W = H - 3;
		b.wall(-W, -W, W, W, 0, 7, w);
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) { b.fill(sx * W - 1, 0, sz * W - 1, sx * W + 1, 9, sz * W + 1, w.base()); b.roof(sx * W - 3, sz * W - 3, sx * W + 3, sz * W + 3, 10, w, -1); if (b.v >= 3) BlueprintStyle.seal(b, sx * W - 1, sz * W - 1, sx * W + 1, sz * W + 1, 9, w, true); }
		b.pave(-3, -H, 3, H, road);
		b.pave(-H, -3, H, 3, road);
		b.gate(0, W, 0, 3, true, w);
		if (!capital) b.gate(0, -W, 0, 3, true, w);
		b.gate(W, 0, 0, 3, false, w);
		b.gate(-W, 0, 0, 3, false, w);
		b.post("guard", -5, 0, W + 3); b.post("guard", 5, 0, W + 3);
		b.post("guard", W + 3, 0, -5); b.post("guard", -W - 3, 0, 5);
		if (!capital) b.post("guard", 5, 0, -W - 3);
		for (int t = 12; t < W - 4; t += 12) for (int s = -1; s <= 1; s += 2) { b.lamp(4, 0, s * t, w); b.lamp(-4, 0, s * t, w); b.lamp(s * t, 0, 4, w); b.lamp(s * t, 0, -4, w); }
		// the market square
		int M = capital ? 18 : site.size >= 2 ? 14 : 10;
		b.pave(-M, -M, M, M, square);
		b.set(0, 0, 0, st(Blocks.STONE_BRICKS)); b.set(0, 1, 0, st(Blocks.STONE_BRICK_WALL)); b.set(0, 2, 0, st(Blocks.BELL));
		int stalls = 0;
		DyeColor[] awn = {DyeColor.RED, DyeColor.YELLOW, DyeColor.BLUE, DyeColor.GREEN, DyeColor.ORANGE, DyeColor.PURPLE, DyeColor.WHITE, DyeColor.CYAN};
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int k = 0; k < (M >= 14 ? 2 : 1) + (capital ? 1 : 0); k++) {
			int cx = sx * (6 + k * 5), cz = sz * (M - 3);
			stall(b, cx, cz, awn[stalls % awn.length], sz < 0 ? Direction.SOUTH : Direction.NORTH, w);
			b.post("merchant", cx, 0, cz);
			stalls++;
		}
		b.zone("market", "Market square", -M, 0, -M, M, 12, M, -1, 0, 0);
		// the palace takes the north of the capital
		if (capital) palace(b, r);
		// lots
		List<int[]> lots = new ArrayList<>();
		int n = (H - 8) / PITCH;
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
			int ax = sx > 0 ? 6 + i * PITCH : -(6 + i * PITCH + LOT - 1), az = sz > 0 ? 6 + j * PITCH : -(6 + j * PITCH + LOT - 1);
			if (ax <= M && ax + LOT - 1 >= -M && az <= M && az + LOT - 1 >= -M) continue;
			if (capital && az <= -28 && ax <= 44 && ax + LOT - 1 >= -44) continue;
			lots.add(new int[]{ax, az});
			b.pave(ax - 1, az - 1, ax + LOT, az - 1, lane); b.pave(ax - 1, az + LOT, ax + LOT, az + LOT, lane);
			b.pave(ax - 1, az - 1, ax - 1, az + LOT, lane); b.pave(ax + LOT, az - 1, ax + LOT, az + LOT, lane);
		}
		boolean v4 = site.planV >= 4;           // plan generation 4 (2.4.10): sect offices in towns, the Hall of Sects in the capital
		if (v4 && capital) {
			List<String> hs = Travel.hall(site, TownOffices.hall(site));   // 2.4.45: from plan generation 13 the unorthodox sects' envoys stand below the market
			if (!hs.isEmpty()) {
				lots.removeIf(l -> l[1] == 6 && (l[0] == 24 || l[0] == 42 || l[0] == 60));       // the three lots east of the market on the avenue
				BlueprintRoofs.Style was = b.roofs;
				SectYards.hallOfSects(hs).draw(SectLayouts.frameFor(b, "sword", site).at(50, 0, 5).turned(2), null);
				SectLayouts.done(b, was);
			}
		}
		if (capital && site.planV >= Travel.GEN) {     // 2.4.45: the chamber under the market, the unorthodox sects' arrays
			List<String> below = new ArrayList<>(TownOffices.hall(site));
			below.removeAll(Travel.hall(site, below));
			Travel.undercity(b, below);
		}
		int[] ground = null;                    // plan generation 6 (2.4.14): the tournament grounds on the lot nearest the market square
		if (site.planV >= 6 && (capital || site.size >= 1)) {
			for (int[] l : lots) if (ground == null || Math.abs(l[0] + 8) + Math.abs(l[1] + 8) < Math.abs(ground[0] + 8) + Math.abs(ground[1] + 8)
				|| (Math.abs(l[0] + 8) + Math.abs(l[1] + 8) == Math.abs(ground[0] + 8) + Math.abs(ground[1] + 8) && (l[0] < ground[0] || (l[0] == ground[0] && l[1] < ground[1])))) ground = l;
			if (ground != null) {
				lots.remove(ground);
				int ax = ground[0], az = ground[1];
				tourney(b, site, ax, az, Math.abs(az) < Math.abs(ax) ? (az < 0 ? Direction.SOUTH : Direction.NORTH) : (ax < 0 ? Direction.EAST : Direction.WEST));
			}
		}
		List<String> offs = v4 && !capital ? TownOffices.offices(site) : List.of();
		int oi = 0;
		Collections.shuffle(lots, r);
		int fam = Math.min(site.families, lots.size() / 3), inns = capital ? 3 : site.size >= 2 ? 2 : 1, k = 0, housesN = 0;
		for (int[] lot : lots) {
			int ax = lot[0], az = lot[1];
			Direction face = Math.abs(az) < Math.abs(ax) ? (az < 0 ? Direction.SOUTH : Direction.NORTH) : (ax < 0 ? Direction.EAST : Direction.WEST);
			if (k < fam) {
				family(b, ax + 8, az + 8, 0, SectPlan.pal(new String[]{"thunder", "sword", "cauldron", "bagua", "furnace"}[k % 5]), "family" + k, Direction.SOUTH);
			} else if (k < fam + inns) {
				inn(b, ax, az, house(k), face, k - fam);
			} else if (oi < offs.size()) {
				office(b, site, offs.get(oi++), ax, az, face);
			} else if (r.nextInt(4) == 0) {
				// a shop-house: two or three storeys
				b.pave(ax, az, ax + LOT - 1, az + LOT - 1, square);
				int fl = 2 + r.nextInt(capital ? 3 : 2);
				b.pagoda(ax + 8, az + 7, 0, fl, 5, house(k));
				b.set(ax + 6, 1, az + 5, st(JOBS[r.nextInt(JOBS.length)]));
				b.bed(ax + 10, 6, az + 4, Direction.SOUTH, DyeColor.WHITE);
				b.bed(ax + 8, 6, az + 4, Direction.SOUTH, DyeColor.WHITE);
				b.set(ax + 10, 1, az + 9, st(Blocks.BARREL));
				b.extra(ax + 8, 1, az + 8, "villager");
				b.extra(ax + 9, 1, az + 8, "villager");
			} else {
				house(b, ax, az, house(k), face, r, housesN++ % 2 == 0 || !capital ? 2 : 1);
			}
			k++;
		}
		return b.finish();
	}

	/** A sect's office on a lot (plan generation 4), its door to the avenue: the sect's own palette and roofs, drawn by the same piece code as the sect's. */
	static void office(Blueprint b, WorldData.Site site, String sect, int ax, int az, Direction face) {
		BlueprintRoofs.Style was = b.roofs;
		BlueprintKit.Frame f = SectLayouts.frameFor(b, sect, site);
		f = switch (face) {
			case NORTH -> f.at(ax + 8, 0, az - 1).turned(2);        // the door faces north, the building lies to the south of it
			case EAST -> f.at(ax + 16, 0, az + 8).turned(3);
			case WEST -> f.at(ax - 1, 0, az + 8).turned(1);
			default -> f.at(ax + 8, 0, az + 16);
		};
		SectYards.office(sect).draw(f, null);
		SectLayouts.done(b, was);
	}

	/** The tournament grounds on a lot (plan generation 6), the front to the avenue, drawn as an office is. */
	static void tourney(Blueprint b, WorldData.Site site, int ax, int az, Direction face) {
		BlueprintRoofs.Style was = b.roofs;
		BlueprintKit.Frame f = SectLayouts.frameFor(b, "sword", site);
		f = switch (face) {
			case NORTH -> f.at(ax + 8, 0, az - 1).turned(2);
			case EAST -> f.at(ax + 16, 0, az + 8).turned(3);
			case WEST -> f.at(ax - 1, 0, az + 8).turned(1);
			default -> f.at(ax + 8, 0, az + 16);
		};
		SectYards.tourney().draw(f, null);
		SectLayouts.done(b, was);
	}

	static void stall(Blueprint b, int cx, int cz, DyeColor col, Direction front, Pal p) { stall(b, cx, cz, 0, col, front, p); }

	/** 2.4.53: a stall standing at a height (a terraced town). */
	static void stall(Blueprint b, int cx, int cz, int y, DyeColor col, Direction front, Pal p) {
		for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) b.fill(cx + sx * 2, y, cz + sz, cx + sx * 2, y + 2, cz + sz, st(p.fence()));
		b.fill(cx - 2, y + 3, cz - 1, cx + 2, y + 3, cz + 1, Blocks.WOOL.pick(col).defaultBlockState());
		b.fill(cx - 3, y + 3, cz + front.getStepZ() * 2, cx + 3, y + 3, cz + front.getStepZ() * 2, Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState());
		for (int x = cx - 1; x <= cx + 1; x++) b.set(x, y, cz + front.getStepZ(), st(x == cx ? Blocks.BARREL : Blocks.SPRUCE_SLAB).trySetValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
		b.set(cx + 1, y, cz - front.getStepZ(), st(Blocks.CHEST));
	}

	static void house(Blueprint b, int ax, int az, Pal p, Direction face, Random r, int people) { house(b, ax, az, 0, p, face, r, people); }

	/** 2.4.53: a house on a lot levelled at a height (a terraced town). */
	static void house(Blueprint b, int ax, int az, int y, Pal p, Direction face, Random r, int people) {
		int w = 9 + 2 * r.nextInt(2), d = 7 + 2 * r.nextInt(2);
		int x0 = ax + (LOT - w) / 2, z0 = az + (LOT - d) / 2;
		if (face == Direction.SOUTH) z0 = az + LOT - d - 3; else if (face == Direction.NORTH) z0 = az + 3;
		else if (face == Direction.EAST) x0 = ax + LOT - w - 3; else x0 = ax + 3;
		b.hall(x0, z0, x0 + w - 1, z0 + d - 1, y, 4, p, face, 1, false);
		boolean ns = face.getAxis() == Direction.Axis.Z;
		int bx = face == Direction.EAST ? x0 + 1 : x0 + w - 2, bz = face == Direction.SOUTH ? z0 + 1 : z0 + d - 2;
		if (ns) { b.bed(x0 + 1, y + 1, bz, face, p.accent()); b.bed(x0 + w - 2, y + 1, bz, face, p.accent()); }
		else { b.bed(bx, y + 1, z0 + 1, face, p.accent()); b.bed(bx, y + 1, z0 + d - 2, face, p.accent()); }
		int mx = x0 + w / 2, mz = z0 + d / 2;
		b.set(ns ? mx : bx, y + 1, ns ? bz : mz, st(JOBS[r.nextInt(JOBS.length)]));
		b.set(ns ? x0 + 1 : mx - 2 * face.getStepX(), y + 1, ns ? mz - 2 * face.getStepZ() + (face == Direction.SOUTH ? 0 : 0) : z0 + 1, st(Blocks.BARREL));
		b.set(mx, y + 4, mz, Blueprint.hanging(Blocks.LANTERN));
		for (int i = 0; i < people; i++) b.extra(mx + i - (ns ? 0 : face.getStepX()), y + 1, mz - (ns ? face.getStepZ() : 0), "villager");
		// a kitchen garden in what is left of the lot
		int gx = ns ? ax + 1 : (face == Direction.EAST ? ax + 1 : ax + LOT - 4), gz = ns ? (face == Direction.SOUTH ? az + 1 : az + LOT - 4) : az + 1;
		int gw = ns ? LOT - 3 : 2, gd = ns ? 2 : LOT - 3;
		if (r.nextInt(3) > 0) {
			b.pave(gx, gz, gx + gw, gz + gd, st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7));
			for (int x = gx; x <= gx + gw; x++) for (int z = gz; z <= gz + gd; z++) {
				if ((ns ? x - gx : z - gz) % 5 == 2) { b.ground(x, z, x, z, y - 1, st(Blocks.DIRT)); b.set(x, y - 1, z, st(Blocks.WATER)); }
				else b.set(x, y, z, st(r.nextBoolean() ? Blocks.WHEAT : Blocks.CARROTS).setValue(CropBlock.AGE, 2 + r.nextInt(6)));
			}
		} else b.tree(gx + 1, y, gz + 1, Blocks.OAK_LOG, Blocks.OAK_LEAVES, 5);
	}

	static void inn(Blueprint b, int ax, int az, Pal p, Direction face, int n) { inn(b, ax, az, 0, p, face, n); }

	/** 2.4.53: an inn on a lot levelled at a height. */
	static void inn(Blueprint b, int ax, int az, int y, Pal p, Direction face, int n) {
		b.pave(ax, az, ax + LOT - 1, az + LOT - 1, st(Blocks.POLISHED_ANDESITE));
		int x0 = ax + 1, z0 = az + 2, x1 = ax + LOT - 2, z1 = az + LOT - 3;
		b.hall(x0, z0, x1, z1, y, 9, p, face, 3, true);
		// an upper floor of rooms, reached by a stair
		b.fill(x0 + 1, y + 5, z0 + 1, x1 - 1, y + 5, z1 - 1, p.floor());
		for (int i = 0; i < 4; i++) { b.set(x0 + 1 + i, y + 1 + i, z0 + 1, stair(Blocks.SPRUCE_STAIRS, Direction.EAST)); b.air(x0 + 1 + i, y + 2 + i, z0 + 1, x0 + 5, y + 7, z0 + 1); }
		for (int x = x0 + 3; x <= x1 - 2; x += 3) {
			b.bed(x, y + 6, z1 - 1, Direction.NORTH, DyeColor.RED);
			if (x + 1 < x1) b.fill(x + 1, y + 6, z1 - 3, x + 1, y + 8, z1 - 1, p.wall());
		}
		// the common room
		for (int x = x0 + 2; x <= x1 - 2; x += 4) for (int z = z0 + 4; z <= z1 - 3; z += 4) {
			b.set(x, y + 1, z, st(p.fence())); b.set(x, y + 2, z, Blocks.CARPET.pick(DyeColor.BROWN).defaultBlockState());
			b.set(x + 1, y + 1, z, stair(Blocks.SPRUCE_STAIRS, Direction.WEST)); b.set(x - 1, y + 1, z, stair(Blocks.SPRUCE_STAIRS, Direction.EAST));
		}
		b.fill(x1 - 3, y + 1, z0 + 2, x1 - 1, y + 1, z0 + 2, st(Blocks.BARREL));
		b.set(x1 - 1, y + 1, z0 + 1, st(Blocks.SMOKER)); b.set(x1 - 2, y + 1, z0 + 1, st(Blocks.CHEST)); b.extra(x1 - 2, y + 1, z0 + 1, "chest:inn");
		b.set((x0 + x1) / 2, y + 9, (z0 + z1) / 2, Blueprint.hanging(Blocks.LANTERN));
		b.post("innkeeper", x1 - 2, y + 1, z0 + 3);
		b.zone("inn" + n, "Inn", x0, y, z0, x1, y + 12, z1, -1, 0, 0);
	}

	/** A cultivator family's compound: a walled yard, a main house, mats and crystals according to its standing. */
	static void family(Blueprint b, int cx, int cz, int y, Pal p, String tag, Direction gate) {
		b.wall(cx - 8, cz - 8, cx + 7, cz + 7, y, 3, p);
		b.air(cx - 1, y, cz + 7, cx, y + 5, cz + 7);
		b.fill(cx - 2, y, cz + 7, cx - 2, y + 4, cz + 7, p.pillar()); b.fill(cx + 1, y, cz + 7, cx + 1, y + 4, cz + 7, p.pillar());
		b.fill(cx - 2, y + 5, cz + 7, cx + 1, y + 5, cz + 7, st(p.rfull()));
		b.set(cx - 2, y + 3, cz + 8, st(Blocks.LANTERN).trySetValue(net.minecraft.world.level.block.LanternBlock.HANGING, false));
		b.pave(cx - 7, cz - 7, cx + 6, cz + 6, st(Blocks.SMOOTH_STONE));
		b.hall(cx - 6, cz - 6, cx + 5, cz - 1, y, 5, p, Direction.SOUTH, 2, false);
		b.bed(cx - 5, y + 1, cz - 5, Direction.SOUTH, p.accent()); b.bed(cx + 4, y + 1, cz - 5, Direction.SOUTH, p.accent());
		b.set(cx - 1, y + 1, cz - 4, st(Wares.MAT[1])); b.set(cx + 1, y + 1, cz - 4, st(Wares.MAT[0]));
		b.set(cx - 3, y + 1, cz - 5, st(Wares.CRYSTAL[1])); b.set(cx + 2, y + 1, cz - 5, st(Wares.CRYSTAL[0]));
		b.set(cx, y + 1, cz - 5, st(Blocks.CHEST)); b.extra(cx, y + 1, cz - 5, "chest:family");
		b.set(cx - 5, y, cz + 3, st(Wares.MAT[0])); b.set(cx - 5, y, cz + 5, st(Wares.MAT[0]));
		b.set(cx + 4, y, cz + 3, st(p.fence())); b.set(cx + 4, y + 1, cz + 3, st(Blocks.TARGET));
		b.tree(cx + 4, y, cz + 5, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		b.zone(tag, "A cultivator family's home", cx - 8, y, cz - 8, cx + 7, y + 14, cz + 7, -1, 0.1, 0);
		int[][] at = {{-1, 2}, {1, 4}, {-3, 4}, {3, 1}, {-4, 1}, {0, 5}, {2, 3}, {-2, 3}, {-1, 0}};
		for (int[] a : at) b.post(tag, cx + a[0], y, cz + a[1]);
	}

	/**
	 * 2.5.1.1: a family's compound in a town of plan generation 17. The same yard and house as {@link #family}, which older
	 * towns keep drawing unchanged, with three changes: the gate's lanterns stand on its lintel rather than in the air
	 * beside it, a named house hangs its banners at the gate and over the hearth in its own colour, and the yard is
	 * labelled with the house's or branch's name. label null: a procedural family.
	 */
	static void house(Blueprint b, int cx, int cz, int y, Pal p, String tag, String label, net.minecraft.world.item.DyeColor dye) {
		b.wall(cx - 8, cz - 8, cx + 7, cz + 7, y, 3, p);
		b.air(cx - 1, y, cz + 7, cx, y + 5, cz + 7);
		b.fill(cx - 2, y, cz + 7, cx - 2, y + 4, cz + 7, p.pillar()); b.fill(cx + 1, y, cz + 7, cx + 1, y + 4, cz + 7, p.pillar());
		b.fill(cx - 2, y + 5, cz + 7, cx + 1, y + 5, cz + 7, st(p.rfull()));
		BlockState lamp = st(Blocks.LANTERN).trySetValue(net.minecraft.world.level.block.LanternBlock.HANGING, false);
		b.set(cx - 2, y + 6, cz + 7, lamp); b.set(cx + 1, y + 6, cz + 7, lamp);
		if (label != null && dye != null) {
			BlockState flag = Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH);
			b.set(cx - 2, y + 3, cz + 8, flag); b.set(cx + 1, y + 3, cz + 8, flag);
		}
		b.pave(cx - 7, cz - 7, cx + 6, cz + 6, st(Blocks.SMOOTH_STONE));
		b.hall(cx - 6, cz - 6, cx + 5, cz - 1, y, 5, p, Direction.SOUTH, 2, false);
		b.bed(cx - 5, y + 1, cz - 5, Direction.SOUTH, p.accent()); b.bed(cx + 4, y + 1, cz - 5, Direction.SOUTH, p.accent());
		b.set(cx - 1, y + 1, cz - 4, st(Wares.MAT[1])); b.set(cx + 1, y + 1, cz - 4, st(Wares.MAT[0]));
		b.set(cx - 3, y + 1, cz - 5, st(Wares.CRYSTAL[1])); b.set(cx + 2, y + 1, cz - 5, st(Wares.CRYSTAL[0]));
		b.set(cx, y + 1, cz - 5, st(Blocks.CHEST)); b.extra(cx, y + 1, cz - 5, "chest:family");
		if (label != null && dye != null) b.set(cx, y + 3, cz - 5, Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH));
		b.set(cx - 5, y, cz + 3, st(Wares.MAT[0])); b.set(cx - 5, y, cz + 5, st(Wares.MAT[0]));
		b.set(cx + 4, y, cz + 3, st(p.fence())); b.set(cx + 4, y + 1, cz + 3, st(Blocks.TARGET));
		b.tree(cx + 4, y, cz + 5, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		b.zone(tag, label != null ? label : "A cultivator family's home", cx - 8, y, cz - 8, cx + 7, y + 14, cz + 7, -1, 0.1, 0);
		int[][] at = {{-1, 2}, {1, 4}, {-3, 4}, {3, 1}, {-4, 1}, {0, 5}, {2, 3}, {-2, 3}, {-1, 0}};
		for (int[] a : at) b.post(tag, cx + a[0], y, cz + a[1]);
	}

	/** 2.5.1.6: the banners a named house hangs in {@link #house} (two at the gate, one over the hearth), for a nameless family's home. */
	static void flags(Blueprint b, int cx, int cz, int y, net.minecraft.world.item.DyeColor dye) {
		BlockState flag = Furnish.facing(Blocks.WALL_BANNER.pick(dye), Direction.SOUTH);
		b.set(cx - 2, y + 3, cz + 8, flag); b.set(cx + 1, y + 3, cz + 8, flag);
		b.set(cx, y + 3, cz - 5, flag);
	}

	/* ------------------------------------------------------------------ the emperor's palace */

	static void palace(Blueprint b, Random r) {
		Pal p = palace();
		BlockState court = st(Blocks.SMOOTH_STONE);
		b.wall(-42, -96, 42, -30, 0, 8, p);
		b.gate(0, -30, 0, 3, true, p);
		b.pave(-41, -95, 41, -31, court);
		b.pave(-3, -95, 3, -31, st(Blocks.POLISHED_ANDESITE));
		for (int z = -36; z >= -52; z -= 8) { b.lamp(-6, 0, z, p); b.lamp(6, 0, z, p); }
		// the throne hall, on a terrace
		b.ground(-24, -82, 24, -56, 2, st(Blocks.SMOOTH_QUARTZ));
		for (int x = -4; x <= 4; x++) { b.ground(x, -55, x, -55, 1, st(Blocks.SMOOTH_QUARTZ)); b.ground(x, -54, x, -54, 0, st(Blocks.SMOOTH_QUARTZ)); b.set(x, 1, -55, st(Blocks.SMOOTH_QUARTZ_SLAB)); b.set(x, 0, -54, st(Blocks.SMOOTH_QUARTZ_SLAB)); }
		b.hall(-18, -78, 18, -60, 2, 9, p, Direction.SOUTH, 3, true);
		for (int x = -12; x <= 12; x += 24) for (int z = -74; z <= -64; z += 5) b.fill(x, 3, z, x, 10, z, p.pillar());
		b.fill(-3, 3, -77, 3, 3, -74, st(Blocks.GOLD_BLOCK));
		b.set(0, 4, -77, stair(Blocks.QUARTZ_STAIRS, Direction.NORTH));
		b.set(-1, 4, -77, st(Blocks.GOLD_BLOCK)); b.set(1, 4, -77, st(Blocks.GOLD_BLOCK));
		for (int z = -73; z <= -61; z++) b.set(0, 3, z, Blocks.CARPET.pick(DyeColor.RED).defaultBlockState());
		b.post("emperor", 0, 4, -75);
		for (int z = -72; z <= -64; z += 4) { b.post("palaceguard", -4, 3, z); b.post("palaceguard", 4, 3, z); }
		b.post("captain", 2, 3, -70);
		// the treasury and the armoury
		Pal strong = new Pal(p.rs(), p.rslab(), p.rfull(), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.DEEPSLATE_BRICKS), st(Blocks.POLISHED_DEEPSLATE), st(Blocks.DEEPSLATE_BRICKS), Blocks.IRON_BARS, DyeColor.YELLOW);
		for (int s = -1; s <= 1; s += 2) {
			int x0 = s < 0 ? -38 : 28;
			b.hall(x0, -52, x0 + 10, -40, 0, 5, strong, s < 0 ? Direction.EAST : Direction.WEST, 1, false);
			for (int z = -50; z <= -42; z += 2) {
				int cx = s < 0 ? x0 + 1 : x0 + 9;
				b.set(cx, 1, z, st(Blocks.CHEST)); b.extra(cx, 1, z, s < 0 ? "chest:treasury" : "chest:armoury");
			}
			b.set(x0 + 5, 1, -51, st(Blocks.GOLD_BLOCK)); b.set(x0 + 5, 2, -51, st(Wares.CRYSTAL[2]));
			b.post("palaceguard", s < 0 ? x0 + 13 : x0 - 3, 0, -48); b.post("palaceguard", s < 0 ? x0 + 13 : x0 - 3, 0, -44);
			b.zone(s < 0 ? "treasury" : "armoury", s < 0 ? "Imperial treasury" : "Imperial armoury", x0, 0, -52, x0 + 10, 10, -40, -1, 0, 0);
		}
		// the inner court: gardens and the emperor's rooms
		b.hall(-10, -94, 10, -86, 0, 5, p, Direction.SOUTH, 1, false);
		b.bed(-9, 1, -93, Direction.SOUTH, DyeColor.YELLOW);
		b.set(8, 1, -93, st(Blocks.CHEST)); b.extra(8, 1, -93, "chest:treasury");
		b.set(0, 1, -92, st(Wares.MAT[1]));
		for (int s = -1; s <= 1; s += 2) {
			b.tree(s * 30, 0, -88, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
			b.tree(s * 34, 0, -66, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
			for (int x = 26; x <= 38; x++) for (int z = -80; z <= -72; z++) { b.ground(s * x, z, s * x, z, -1, st(Blocks.CLAY)); b.set(s * x, -1, z, st(Blocks.WATER)); }
			b.post("palaceguard", s * 5, 0, -27); b.post("palaceguard", s * 5, 0, -34);
			b.post("palaceguard", s * 20, 0, -44); b.post("palaceguard", s * 14, 0, -88);
		}
		b.zone("palace", "The emperor's palace", -42, -4, -96, 42, 40, -30, -1, 0, 0);
	}

	/* ------------------------------------------------------------------ a family beside a village, and camps */

	static Blueprint lone(WorldData.Site site) {
		Blueprint b = new Blueprint(site.x, site.y, site.z, -10, -10, 10, 11, st(Blocks.GRASS_BLOCK), site.seed);
		family(b, 0, 0, 0, SectPlan.pal(new String[]{"thunder", "sword", "cauldron", "bagua", "furnace"}[(int) Math.floorMod(site.seed, 5)]), "family0", Direction.SOUTH);
		return b.finish();
	}

	static Blueprint camp(WorldData.Site site) {
		if (site.size == 1 && "wind".equals(site.sect)) return NomadCamp.draw(site);   // the Wandering Wind's great camp (it has no sect home)
		Blueprint b = new Blueprint(site.x, site.y, site.z, -14, -14, 14, 14, st(Blocks.GRASS_BLOCK), site.seed);
		Pal p = SectPlan.pal(site.sect);
		BlockState cloth = Blocks.WOOL.pick(p.accent()).defaultBlockState(), white = Blocks.WOOL.pick(DyeColor.WHITE).defaultBlockState();
		b.pave(-3, -3, 3, 3, st(Blocks.COARSE_DIRT));
		b.set(0, 0, 0, st(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true));
		int[][] tents = {{-9, -8}, {9, -8}, {-9, 8}, {9, 8}};
		for (int t = 0; t < tents.length; t++) {
			int cx = tents[t][0], cz = tents[t][1];
			for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
				int h = 2 - Math.abs(dx);
				b.set(cx + dx, h, cz + dz, (dx + dz) % 2 == 0 ? cloth : white);
				if (dz == -2 && h > 0) b.fill(cx + dx, 0, cz + dz, cx + dx, h - 1, cz + dz, white);
			}
			b.bed(cx, 0, cz - 1, Direction.SOUTH, p.accent());
			b.post("camp", cx, 0, cz + 4);
			b.post("camp", cx + (cx < 0 ? 3 : -3), 0, cz + (cz < 0 ? 5 : -5));
		}
		b.fill(0, 0, -9, 0, 4, -9, st(p.fence()));
		b.fill(1, 3, -9, 2, 4, -9, cloth);
		b.set(3, 0, -6, st(Blocks.CHEST)); b.extra(3, 0, -6, "chest:camp");
		b.set(-3, 0, -6, st(Blocks.BARREL));
		b.set(5, 0, 0, st(Wares.MAT[0])); b.set(-5, 0, 0, st(Wares.MAT[0]));
		b.post("camp", 2, 0, 3);
		b.zone("camp", Data_name(site), -14, -4, -14, 14, 20, 14, -1, 0, 0);
		return b.finish();
	}

	static String Data_name(WorldData.Site site) { return site.name; }
}
