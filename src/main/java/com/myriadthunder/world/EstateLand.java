package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.List;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.EstateLearned.clear;
import static com.myriadthunder.world.EstateLearned.desks;
import static com.myriadthunder.world.EstateLearned.hall;
import static com.myriadthunder.world.EstateLearned.headChest;
import static com.myriadthunder.world.EstateLearned.lamp;
import static com.myriadthunder.world.EstateLearned.local;
import static com.myriadthunder.world.EstateLearned.open;
import static com.myriadthunder.world.EstateLearned.put;
import static com.myriadthunder.world.EstateLearned.retop;

/**
 * 2.5.1.6: the estates drawn as the ranch (design section 5.4.16, with the lore's forms and quest hooks, lore 5.3.17):
 * Meng's pens at 90, and at 56 the steading (Mu), the orchard (Lan) and the orchard house (Shou), by seat. Horses are the
 * kit's "beast:0" extras only; nothing here draws water. Each form declares its flats, levels the ground once, has the kit
 * draw the wall ring, the gate and the wardens' lodge, draws its own pieces, and leaves the beds and posts of everyone
 * it has not housed to the kit's quarters.
 */
final class EstateLand {
	private EstateLand() {}

	static void ranch(EstateKit k) {
		if (k.N > 60) pens(k);
		else switch (k.e.seat == null ? "" : k.e.seat) {
			case "lan" -> orchard(k);
			case "shou" -> orchardHouse(k);
			default -> steading(k);
		}
	}

	/* ================================================================== Meng, 90: the pens */

	/**
	 * The pasture wall across the back band; the drovers' hall (the kit's rear hall) and the dorm halls on the left; the
	 * oldest pen at the back right, a closed barn with a shut door and no window; four stone pens on the right of the
	 * middle band; the stable street of stalls on the left; the drove road up the axis.
	 */
	private static void pens(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		EstateLearned.twoFlats(k);
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		// the oldest pen (signature), back right
		int b0 = hi - 23, b1 = b0 + 20, bv0 = n.back0 + 3, bv1 = bv0 + 20;
		k.signature(hi - n.sig + 1, n.back0, () -> barn(k, b0, bv0, b1, bv1));
		int bm = (b0 + b1) / 2;
		k.place("oldest_pen", "The oldest pen", b0, bv0, b1, bv1);
		k.hook("first_calf", bm, k.y(bm, bv1 + 2), bv1 + 2);
		// the pasture across the rest of the back band, walled, horses in it
		int p1 = b0 - 6;
		ring(k, lo + 2, n.back0 + 1, p1, n.back1 - 1, st(Blocks.MOSSY_COBBLESTONE_WALL), Direction.SOUTH, ax - 14);
		k.beasts(lo + 12, n.back0 + 5);
		put(k, lo + 4, k.y(lo + 4, n.back0 + 3), n.back0 + 3, st(Blocks.HAY_BLOCK));
		put(k, p1 - 2, k.y(p1 - 2, n.back0 + 3), n.back0 + 3, st(Blocks.HAY_BLOCK));
		// the stone pens, two by two, lanes between; horses in two
		int[][] pens = {{ax + 6, n.mid0 + 2}, {ax + 24, n.mid0 + 2}, {ax + 6, n.mid0 + 16}, {ax + 24, n.mid0 + 16}};
		for (int i = 0; i < pens.length; i++) {
			int u0 = pens[i][0], v0 = pens[i][1], u1 = u0 + 14, v1 = v0 + 10;
			ring(k, u0, v0, u1, v1, st(Blocks.COBBLESTONE_WALL), i % 2 == 0 ? Direction.EAST : Direction.WEST, (v0 + v1) / 2);
			put(k, u0 + 2, k.y(u0 + 2, v0 + 2), v0 + 2, st(Blocks.HAY_BLOCK));
			put(k, u1 - 2, k.y(u1 - 2, v0 + 2), v0 + 2, st(Blocks.CAULDRON));
			if (i == 0 || i == 3) k.beasts((u0 + u1) / 2, (v0 + v1) / 2);
		}
		// the office holders: the Master of the Pens before the pens, the Bonding-Master before the oldest pen
		desks(k, new int[][]{{ax + 16, n.mid0 - 1}}, Direction.SOUTH, 0);
		desks(k, new int[][]{{b1 - 4, bv1 + 5}}, Direction.NORTH, 1);
		// the stable street (left): stalls along both sides of a packed lane, horses in some
		int s0 = lo + 2, s1 = s0 + 36, sv = n.mid1 - 7;
		retop(k, s0 - 1, sv - 1, ax - 3, sv + 1, st(Blocks.PACKED_MUD));
		stalls(k, s0, s1, sv - 5, sv - 2, Direction.SOUTH);
		stalls(k, s0, s1, sv + 5, sv + 2, Direction.NORTH);
		// the drove road up the axis
		k.court(ax - 3, n.rear1 - 6, ax + 3, n.mid1, EstateKit.YARD);
		for (int v : new int[]{n.mid0 + 4, n.mid0 + 20, n.gate0 + 4}) { lamp(k, ax - 5, v); lamp(k, ax + 5, v); }
		k.quarters(EstateKit.LEFT);
		headChest(k);
	}

	/** The oldest pen: a barn of old stone with no window, a shut door in the middle of its front, a roof, lit inside and nothing else. */
	private static void barn(EstateKit k, int u0, int v0, int u1, int v1) {
		int mu = (u0 + u1) / 2, y = k.y(mu, (v0 + v1) / 2), H = 8;
		Pal p = new Pal(k.pal.rs(), k.pal.rslab(), k.pal.rfull(), Blueprint.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y), st(Blocks.COBBLESTONE),
			st(Blocks.MOSSY_COBBLESTONE), st(Blocks.PACKED_MUD), st(Blocks.DARK_OAK_PLANKS), Blocks.SPRUCE_FENCE, k.pal.accent());
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			boolean edge = u == u0 || u == u1 || v == v0 || v == v1;
			if (!edge) continue;
			int a = v == v0 || v == v1 ? u - u0 : v - v0;
			boolean pillar = a % 5 == 0;
			put(k, u, y, v, p.base());
			for (int yy = y + 1; yy < y + H; yy++) put(k, u, yy, v, pillar ? p.pillar() : ((u * 7 + v * 3 + yy) % 5 == 0 ? st(Blocks.MOSSY_COBBLESTONE) : p.wall()));
			put(k, u, y + H, v, pillar ? p.pillar() : p.beam());
		}
		// a floor at the base course, level with the door, so nobody steps down inside and the lanterns are lit
		for (int v = v0 + 1; v < v1; v++) for (int u = u0 + 1; u < u1; u++) put(k, u, y, v, p.floor());
		// the way in, shut: planks across a three-wide opening, a door in the middle
		for (int o = -1; o <= 1; o++) for (int yy = y + 1; yy <= y + 3; yy++) put(k, mu + o, yy, v1, st(Blocks.SPRUCE_PLANKS));
		BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		put(k, mu, y + 1, v1, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		put(k, mu, y + 2, v1, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		int[] a = k.plan(u0, v0), b = k.plan(u1, v1);
		int x0 = Math.min(a[0], b[0]), x1 = Math.max(a[0], b[0]), z0 = Math.min(a[1], b[1]), z1 = Math.max(a[1], b[1]);
		k.b.roof(x0 - 2, z0 - 2, x1 + 2, z1 + 2, y + H + 1, p, -1);
		BlueprintStyle.seal(k.b, x0, z0, x1, z1, y + H, p, true);
		BlueprintLight.fill(Frame.of(k.b, Palette.of(p)), x0 + 1, y + 1, z0 + 1, x1 - 1, y + H, z1 - 1, BlueprintLight.Mode.LANTERNS);
	}

	/** A row of open stalls from u0 to u1: the back wall on row back, the open front on row front facing the lane, a slab roof over it. */
	private static void stalls(EstateKit k, int u0, int u1, int back, int front, Direction open) {
		int step = front > back ? 1 : -1, y = k.y(u0, back);
		BlockState wall = st(Blocks.SPRUCE_PLANKS), base = st(Blocks.COBBLESTONE), fence = st(Blocks.SPRUCE_FENCE), post = Blueprint.axis(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y), roof = st(k.pal.rslab());
		int stall = 0;
		for (int u = u0; u <= u1; u++) {
			boolean div = (u - u0) % 3 == 0, end = u == u0 || u == u1;
			put(k, u, y, back, base);
			for (int yy = y + 1; yy <= y + 3; yy++) put(k, u, yy, back, wall);
			for (int v = back + step; v != front + step; v += step) {
				if (end) { for (int yy = y; yy <= y + 3; yy++) put(k, u, yy, v, v == front ? post : wall); continue; }
				if (div) { if (v == front) for (int yy = y; yy <= y + 3; yy++) put(k, u, yy, v, post); else put(k, u, y, v, fence); }
			}
			for (int v = back; v != front + 2 * step; v += step) put(k, u, y + 4, v, roof);
			if (div && !end && ((u - u0) / 3) % 2 == 1) put(k, u, y + 3, front + step, Blueprint.hanging(Blocks.LANTERN));
			if (!div && (u - u0) % 3 == 1) {
				put(k, u, y, back + step, st(Blocks.HAY_BLOCK));
				put(k, u + 1, y, back + step, st(Blocks.CAULDRON));
				if (stall++ % 4 == 1) k.beasts(u, back + 2 * step);
			}
		}
	}

	/** A ring of wall (or fence) one high round a rectangle at the ground's own height, a fence gate in the side gateSide at along. */
	private static void ring(EstateKit k, int u0, int v0, int u1, int v1, BlockState wall, Direction gateSide, int at) {
		BlockState gate = Furnish.facing(Blocks.SPRUCE_FENCE_GATE, gateSide.getAxis() == Direction.Axis.Z ? Direction.NORTH : Direction.EAST);
		for (int v = v0; v <= v1; v++) for (int u = u0; u <= u1; u++) {
			if (u != u0 && u != u1 && v != v0 && v != v1) continue;
			if (!open(k, u, v)) continue;
			boolean g = switch (gateSide) { case NORTH -> v == v0 && u == at; case SOUTH -> v == v1 && u == at; case WEST -> u == u0 && v == at; default -> u == u1 && v == at; };
			put(k, u, k.y(u, v), v, g ? gate : wall);
		}
	}

	/* ================================================================== Mu, 56: the steading */

	/**
	 * Seven farmsteads round a shared threshing yard of packed mud, a bed in each, the head's hall (the kit's rear hall)
	 * holding the rest; a stone granary; a bell at the gate; fields in the gate band with a cart at one's edge; the back
	 * band raised four as the highest terrace. Closed: no banner, no sign, the gate shut but for its wicket.
	 */
	private static void steading(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		int h0 = landAt(k, lo, n.rear0, hi, n.mid1);
		k.flat(lo, n.rear0, hi, n.mid1, 0);
		k.flat(lo, n.back0, hi, n.back1, h0 + 4 - landAt(k, lo, n.back0, hi, n.back1));
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		// the threshing yard and the farmsteads round it: four on the west, three on the east, the granary north of those
		int y0 = ax - 10, y1 = ax + 10, yv0 = n.mid0 + 2, yv1 = n.mid1 - 2;
		k.court(y0 - 1, yv0, y1 + 1, yv1, EstateKit.YARD);
		List<String> beds = new ArrayList<>();
		for (int i = 0; i < k.e.kin; i++) beds.add(k.roles[EstateKit.KIN]);
		for (int i = 0; i < k.e.wardens; i++) beds.add(k.roles[EstateKit.WARDEN]);
		int wu = y0 - 8, eu = y1 + 4;   // eight rows apart, so that no farmstead's eaves reach another's walls
		int[][] steads = {{wu, n.rear0 + 3, 1}, {eu, yv0 - 1, 0}, {wu, n.rear0 + 11, 1}, {eu, yv0 + 7, 0}, {wu, n.rear0 + 19, 1}, {eu, yv0 + 15, 0}, {wu, n.rear0 + 27, 1}};
		for (int[] f : steads) {
			Direction door = f[2] == 1 ? Direction.EAST : Direction.WEST;
			hall(k, "farmstead", f[0], f[1], f[0] + 4, f[1] + 4, 4, door, false, 1, null);
			if (!beds.isEmpty()) steadBed(k, beds.remove(0), f[0], f[1], door);
		}
		// the stone granary
		int g0 = eu - 1, gv0 = n.rear0 + 5;
		hall(k, "granary", g0, gv0, g0 + 6, gv0 + 6, 4, Direction.WEST, false, 1, stone(k.pal));
		int gy = k.floorY(g0 + 3, gv0 + 3);
		for (int v = gv0 + 1; v <= gv0 + 5; v++) { put(k, g0 + 5, gy, v, st(Blocks.HAY_BLOCK)); if (v != gv0 + 3) put(k, g0 + 5, gy + 1, v, st(Blocks.HAY_BLOCK)); }
		put(k, g0 + 3, gy, gv0 + 1, st(Blocks.BARREL)); put(k, g0 + 3, gy, gv0 + 5, st(Blocks.BARREL));
		// the highest terrace, its stairs up at either end
		k.stair(lo + 5, n.rear0, Direction.NORTH, 3);
		k.stair(hi - 5, n.rear0, Direction.NORTH, 3);
		k.place("high_terrace", "The highest terrace", lo, n.back0, hi, n.back1);
		k.hook("monks", ax, k.y(ax, n.back0 + 2), n.back0 + 2);
		// the fields in the gate band, wheat, a laden cart at the west one's edge
		field(k, lo + 2, n.gate0 + 1, ax - 9, n.gate1 - 2, Blocks.WHEAT);
		field(k, ax + 9, n.gate0 + 1, hi - 2, n.gate1 - 2, Blocks.WHEAT);
		cart(k, ax - 7, n.gate0 + 1);
		k.hook("late_sheaf", ax - 6, k.y(ax - 6, n.gate0 + 7), n.gate0 + 7);
		// a bell at the gate
		int bu = ax - 4, bv = k.N - n.t - 4, by = k.y(bu, bv);
		put(k, bu, by, bv, st(Blocks.STONE_BRICKS)); put(k, bu, by + 1, bv, st(Blocks.STONE_BRICK_WALL)); put(k, bu, by + 2, bv, st(Blocks.BELL));
		lamp(k, y0, yv0 - 1); lamp(k, y1, yv0 - 1); lamp(k, y0, yv1 + 1); lamp(k, y1, yv1 + 1);
		k.quarters(EstateKit.BOTH);
		headChest(k);
	}

	/** A farmstead's one bed and its post, the post in the middle of its three by three room, clear of the door. */
	private static void steadBed(EstateKit k, String role, int u0, int v0, Direction door) {
		switch (door) {
			case EAST -> k.chamber(role, u0 + 1, v0 + 1, Direction.SOUTH);
			case WEST -> k.chamber(role, u0 + 3, v0 + 3, Direction.NORTH);
			case SOUTH -> k.chamber(role, u0 + 3, v0 + 1, Direction.WEST);
			default -> k.chamber(role, u0 + 1, v0 + 3, Direction.EAST);
		}
	}

	/** A field of farmland with a crop on it, a row in three left as a walk, the crop at several ages. */
	private static void field(EstateKit k, int u0, int v0, int u1, int v1, Block crop) {
		BlockState farm = st(Blocks.FARMLAND).setValue(FarmlandBlock.MOISTURE, 7);
		for (int v = v0; v <= v1; v++) {
			if ((v - v0) % 3 == 2) continue;
			for (int u = u0; u <= u1; u++) {
				if (!clear(k, u, v, 2)) continue;
				k.F.retop(u, v, farm);
				BlockState c = st(crop);
				if (c.hasProperty(CropBlock.AGE)) c = c.setValue(CropBlock.AGE, Math.floorMod(u * 5 + v * 3, 6) + 2);
				put(k, u, k.y(u, v), v, c);
			}
		}
	}

	/** A laden cart three wide and five long from (u, v): log wheels, a plank bed, sheaves of hay. */
	private static void cart(EstateKit k, int u, int v) {
		int y = k.y(u + 1, v + 2);
		BlockState wheel = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		for (int dv : new int[]{1, 3}) { put(k, u, y, v + dv, wheel); put(k, u + 2, y, v + dv, wheel); }
		k.F.fill(u, y + 1, v, u + 2, y + 1, v + 4, st(Blocks.SPRUCE_PLANKS));
		put(k, u + 1, y, v + 5, st(Blocks.SPRUCE_FENCE));
		for (int dv = 1; dv <= 3; dv++) put(k, u + 1, y + 2, v + dv, st(Blocks.HAY_BLOCK));
	}

	/* ================================================================== Lan, 56: the orchard */

	/**
	 * Three terraces of low plants (wheat, carrots, potatoes) stepping up to the house at the top (the kit's rear hall);
	 * beehives along the top terrace; the barren cutting, a leafless tree in a stone ring, and the seedling beds on the
	 * left; a drying shed for roots and the seed store under its tiled roof in the gate band. Open: no water.
	 */
	private static void orchard(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		int t1 = n.mid0 + 4, t2 = t1 + 6, t3 = t2 + 7;   // the terraces' first rows
		int h0 = landAt(k, lo, n.back0, hi, t1 - 1);
		k.flat(lo, n.back0, hi, t1 - 1, 0);
		int[][] ts = {{t1, t2 - 1, 1}, {t2, t3 - 1, 2}, {t3, n.mid1, 4}, {n.gate0, n.gate1, 5}};
		for (int[] t : ts) k.flat(lo, t[0], hi, t[1], h0 - t[2] - landAt(k, lo, t[0], hi, t[1]));
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		// the signature: the barren cutting, a leafless cherry trunk in a ring of stone, on the left of the middle terrace
		int cu = lo + 6, cv = t2 + 3;
		k.signature(lo, t1 + 3, () -> {
			int y = k.y(cu, cv);
			for (int dv = -2; dv <= 2; dv++) for (int du = -2; du <= 2; du++) {
				int d2 = du * du + dv * dv;
				if (d2 >= 4 && d2 <= 5 && open(k, cu + du, cv + dv)) put(k, cu + du, y, cv + dv, st(Blocks.STONE_BRICKS));
			}
			for (int yy = y; yy <= y + 4; yy++) put(k, cu, yy, cv, st(Blocks.CHERRY_LOG));
			put(k, cu - 1, y + 3, cv, Blueprint.axis(Blocks.CHERRY_LOG, Direction.Axis.X));
			put(k, cu + 1, y + 4, cv, Blueprint.axis(Blocks.CHERRY_LOG, Direction.Axis.X));
			put(k, cu, y + 4, cv - 1, Blueprint.axis(Blocks.CHERRY_LOG, Direction.Axis.Z));
			put(k, cu, y + 5, cv, st(Blocks.CHERRY_LOG));
			k.place("cutting", "The barren cutting", cu - 2, cv - 2, cu + 2, cv + 2);
			k.hook("cutting", cu + 3, y, cv);
		});
		// the seedling beds below it
		field(k, lo + 2, t3 + 1, lo + 10, n.mid1 - 1, Blocks.WHEAT);
		for (int v = t3 + 1; v <= n.mid1 - 1; v++) for (int u = lo + 2; u <= lo + 10; u++) {
			int[] p = k.plan(u, v);
			BlockState c = k.b.get(p[0], k.y(u, v), p[1]);
			if (c != null && c.is(Blocks.WHEAT)) put(k, u, k.y(u, v), v, c.setValue(CropBlock.AGE, Math.floorMod(u + v, 2)));
		}
		k.hook("frost", lo + 12, k.y(lo + 12, t3 + 2), t3 + 2);
		// the terraces of low plants, beehives along the top one's back row
		Block[] crop = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES};
		for (int i = 0; i < 3; i++) {
			int a = ts[i][0] + 1, b = ts[i][1] - 1, west = i == 0 ? lo + 11 : lo + 13, east = i == 0 ? hi - 11 : hi - 2;
			field(k, west, a, ax - 3, b, crop[i]);
			field(k, ax + 3, a, east, b, crop[i]);
		}
		for (int u : new int[]{ax - 12, ax - 8, ax + 8, ax + 12}) put(k, u, k.y(u, t1), t1, Furnish.facing(Blocks.BEEHIVE, Direction.SOUTH));
		// the drying shed for roots (gate band, left): posts, a slab roof, roots hung under it, barrels and hay
		int d0 = lo + 2, d1 = d0 + 6, dv0 = n.gate0 + 2, dv1 = dv0 + 4, dy = k.y(d0 + 3, dv0 + 2);
		for (int v = dv0; v <= dv1; v++) for (int u = d0; u <= d1; u++) {
			boolean corner = (u == d0 || u == d1) && (v == dv0 || v == dv1);
			if (corner) for (int yy = dy; yy <= dy + 2; yy++) put(k, u, yy, v, st(Blocks.SPRUCE_FENCE));
			put(k, u, dy + 3, v, st(k.pal.rslab()));
		}
		for (int u = d0 + 1; u <= d1 - 1; u++) if (u != d0 + 3) put(k, u, dy + 2, dv0 + 2, st(Blocks.HANGING_ROOTS));
		put(k, d0 + 3, dy + 2, dv0 + 2, Blueprint.hanging(Blocks.LANTERN));
		put(k, d0 + 1, dy, dv0 + 1, st(Blocks.BARREL)); put(k, d1 - 1, dy, dv0 + 1, st(Blocks.BARREL)); put(k, d0 + 1, dy, dv1 - 1, st(Blocks.HAY_BLOCK));
		// the seed store (gate band, right), the Orchard-Steward at its desk
		int s0 = hi - 10, s1 = s0 + 6, sv0 = n.gate0 + 1, sv1 = sv0 + 6;
		hall(k, "seed store", s0, sv0, s1, sv1, 4, Direction.WEST, false, 1, null);
		int sy = k.floorY(s0 + 3, sv0 + 3);
		desks(k, new int[][]{{s0 + 3, sv0 + 3}}, Direction.EAST, 0);
		for (int v : new int[]{sv0 + 1, sv1 - 1}) for (int u = s0 + 2; u <= s1 - 1; u++) put(k, u, sy, v, st(Blocks.BARREL));
		k.quarters(EstateKit.BOTH);
		headChest(k);
	}

	/* ================================================================== Shou, 56: the orchard house */

	/**
	 * A lane of cherry trees from the gate to the house (the kit's rear hall) under its low veranda; the tonic room on the
	 * left; the cool inner chamber with the urn, and the sitting room in sight of it across a small court, on the right;
	 * orchard rows in the gate band. Closed: no banner, no sign.
	 */
	private static void orchardHouse(EstateKit k) {
		EstateKit.Bands n = k.bands;
		int ax = k.axis, lo = n.t, hi = k.N - 1 - n.t;
		k.flat(lo, n.back0, hi, n.mid1, 0);
		k.flat(lo, n.gate0, hi, n.gate1, 0);
		k.levelGround();
		k.wall(false, false);
		k.gate(EstateKit.GATE_OPEN);
		k.wardens();
		// the cherry lane
		for (int v = n.mid0 + 3; v <= n.mid1 - 3; v += 4) for (int u : new int[]{ax - 4, ax + 4}) if (clear(k, u, v, 6)) k.F.tree(u, k.y(u, v), v, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		// the signature: the urn in its cool inner chamber, the sitting room facing it, their ways in open to each other
		int c0 = hi - 9, c1 = c0 + 6, i0 = c0 - 9, i1 = i0 + 6, cv0 = n.mid0 + 10, cv1 = cv0 + 6, cm = (cv0 + cv1) / 2;
		k.signature(i0 - 1, n.mid0 + 7, () -> {
			hall(k, "urn chamber", c0, cv0, c1, cv1, 5, Direction.WEST, false, 1, null);
			hall(k, "sitting room", i0, cv0, i1, cv1, 5, Direction.EAST, false, 1, null);
			int y = k.floorY(c0 + 3, cm);
			for (int yy = y; yy <= y + 1; yy++) { put(k, c0, yy, cm, Blueprint.AIR); put(k, i1, yy, cm, Blueprint.AIR); }
			for (int v = cv0 + 1; v <= cv1 - 1; v++) for (int u = c0 + 1; u <= c1 - 1; u++) put(k, u, y - 1, v, st(Blocks.SMOOTH_STONE));
			put(k, c1 - 2, y, cm, st(Blocks.CHISELED_STONE_BRICKS));
			put(k, c1 - 2, y + 1, cm, st(Blocks.DECORATED_POT));
			k.place("urn", "The urn", c0, cv0, c1, cv1);
			k.hook("urn", c0 + 2, y, cm);
			for (int v = cm - 1; v <= cm + 1; v++) put(k, i0 + 2, y, v, Blueprint.stair(Blocks.OAK_STAIRS, Direction.WEST));
			k.place("stone_hour", "The sitting room", i0, cv0, i1, cv1);
			k.hook("stone_hour", i0 + 3, y, cm);
		});
		// the tonic room (left): brewing stands and herb barrels
		int t0 = lo + 7, t1 = t0 + 8, tv0 = cv0, tv1 = cv1;
		hall(k, "tonic room", t0, tv0, t1, tv1, 5, Direction.EAST, false, 1, null);
		int ty = k.floorY(t0 + 3, cm);
		put(k, t0 + 2, ty, tv0 + 1, st(Blocks.BREWING_STAND)); put(k, t0 + 5, ty, tv0 + 1, st(Blocks.BREWING_STAND));
		for (int u = t0 + 1; u <= t0 + 6; u++) if (u != t0 + 2 && u != t0 + 5) put(k, u, ty, tv1 - 1, st(Blocks.BARREL));
		put(k, t0 + 1, ty + 1, tv1 - 1, st(Blocks.FLOWER_POT));
		// orchard rows in the gate band, right of the forecourt
		for (int v = n.gate0 + 2; v <= n.gate1 - 2; v += 4) for (int u = ax + 10; u <= hi - 2; u += 4) if (clear(k, u, v, 6)) k.F.tree(u, k.y(u, v), v, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 4);
		k.quarters(EstateKit.BOTH);
		veranda(k);
		headChest(k);
	}

	/** A low veranda along the head's hall's front: fence posts three out, a slab roof under the eaves, open before the door. */
	private static void veranda(EstateKit k) {
		BlueprintStyle.Building bd = k.headHall;
		if (bd == null) return;
		int[] r = local(k, bd);
		if (k.F.dir(Direction.SOUTH) != bd.door) return;
		int y = bd.y, mu = (r[0] + r[2]) / 2, v1 = r[3];
		for (int u = r[0]; u <= r[2]; u++) for (int v = v1 + 1; v <= v1 + 3; v++) put(k, u, y + 4, v, st(k.pal.rslab()));
		for (int u : new int[]{r[0], mu - 4, mu + 4, r[2]}) for (int yy = y; yy <= y + 3; yy++) put(k, u, yy, v1 + 3, st(k.pal.fence()));
	}

	/* ================================================================== helpers */

	/** The house's look with walls of stone brick on a cobbled foot (the granary). */
	private static Pal stone(Pal p) {
		return new Pal(p.rs(), p.rslab(), p.rfull(), st(Blocks.POLISHED_ANDESITE), st(Blocks.STONE_BRICKS), st(Blocks.COBBLESTONE), p.floor(), p.beam(), p.fence(), p.accent());
	}

	/**
	 * The height the kit's ground gives a flat over this rectangle before its lift (the smoothed land at its middle,
	 * rounded), so that a drawer can ask for one flat a set height over another. Reads the site's survey only, as the
	 * kit's levelling does.
	 */
	static int landAt(EstateKit k, int u0, int v0, int u1, int v1) {
		if (!landed(k)) k.ground.land();
		int[] m = k.plan((u0 + u1) / 2, (v0 + v1) / 2);
		return k.ground.in(m[0], m[1]) ? Math.round(k.ground.fr[k.ground.idx(m[0], m[1])]) : 0;
	}

	private static boolean landed(EstateKit k) {
		for (float f : k.ground.fr) if (f != 0) return true;
		return false;
	}
}
