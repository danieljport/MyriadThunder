package com.myriadthunder.world;

import com.myriadthunder.MyriadThunder;
import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Palette;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.myriadthunder.world.Blueprint.st;

/**
 * 2.5.1.6: the kit every family estate is drawn with (design section 5.3, a frozen contract). A drawer declares its flats,
 * levels the ground once, then draws in the estate's own coordinates: u across from west to east and v from the back (0) to
 * the gate side (N - 1) as if the gate faced south; the kit turns all of it by the spec's gate side, as HouseCompound does.
 *
 * The kit alone draws the outer wall ring, the gate, the approach, the banners and the sign hook, and every bed and home
 * post: a drawer asks for chambers, desks, dorms, the wardens' lodges and the quarters, and close() checks that the whole
 * household has a bed and a post on its own cell under the role keys Sites.assign reads (the head's role, heir, steward,
 * office, warden, kin), adding an overflow dorm (and a warning) where a drawer left too little room.
 *
 * Order: flat (any number), levelGround, then wall before gate; chambers, desks and wardens before quarters, which fills what
 * is left. Calls the frozen contract does not name: hook (graft G1), roofed and the hall and gate taking a look of their own
 * (graft G2), and the surfaces COURT, YARD, SAND and GARDEN for court.
 */
final class EstateKit {
	final WorldData.Site s; final EstateSpec e; final Blueprint b;
	final int N, axis;                 // walled span (139, 89, 55) and its axis (N / 2); local u east, v south, gate at (axis, N - 1)
	final boolean branch;              // e.mark != null
	final Blueprint.Pal pal;           // FamilyLooks.plain(FamilyLooks.pal(e.palette)) with e.dye as accent (as TownWards.lookPal)
	final Blueprint.Pal wallPal;       // pal with stone-brick wall and base; overridden by court, stone_fort, fortress and stronghold
	final DyeColor dye;
	final java.util.Random rnd;        // new Random(s.seed ^ 0xE57A7EL); drawers draw from it in a fixed order only
	final Bands bands;                 // section 5.2 for N

	static final int LEFT = 1, RIGHT = 2, BOTH = 3;
	static final int GATE_OPEN = 0, GATE_GUARDED = 1, GATE_SHUT = 2, GATE_GREAT = 3;
	/** The pavings court() lays: flagstones with an inlay, packed mud, smooth sandstone (sand would fall), grass. */
	static final int COURT = 0, YARD = 1, SAND = 2, GARDEN = 3;
	/** Where the gate drawn is recorded on the plan for EstateAudit: {span half, opening half, depth, centre row}. */
	static final String GATE_KEY = "estate gate";

	/** The layout grid of design section 5.2 for one walled span. All in the kit's local cells. */
	static final class Bands {
		final int t, wallH;                                  // the wall's thickness and height
		final int back0, back1, rear0, rear1, mid0, mid1, gate0, gate1;   // the bands from the back wall to the gate (v)
		final int left0, left1, centre0, centre1, right0, right1;         // the flanks and the axial courts (u)
		final int sig;                                       // the signature slot's side
		final int rearW, rearD, rearH;                       // the rear hall of the quarters
		final int dormW, dormL, dormStep;                    // a dorm hall (across, along), and the rows' pitch
		final int[] dormCols;                                // the first u of each column of dorm halls, west first
		final boolean wings;                                 // a 56: the dorms are wings, beds along the outer wall

		Bands(int N) {
			switch (N) {
				case 139 -> { t = 2; wallH = 7; back0 = 2; back1 = 15; rear0 = 16; rear1 = 51; mid0 = 52; mid1 = 112; gate0 = 113; gate1 = 136;
					left0 = 2; left1 = 31; centre0 = 32; centre1 = 106; right0 = 107; right1 = 136; sig = 44;
					rearW = 25; rearD = 15; rearH = 6; dormW = 9; dormL = 17; dormStep = 22; dormCols = new int[]{5, 19, 111, 125}; wings = false; }
				case 89 -> { t = 2; wallH = 6; back0 = 2; back1 = 11; rear0 = 12; rear1 = 35; mid0 = 36; mid1 = 70; gate0 = 71; gate1 = 86;
					left0 = 2; left1 = 21; centre0 = 22; centre1 = 66; right0 = 67; right1 = 86; sig = 28;
					rearW = 21; rearD = 11; rearH = 6; dormW = 9; dormL = 17; dormStep = 22; dormCols = new int[]{7, 73}; wings = false; }
				case 55 -> { t = 1; wallH = 5; back0 = 1; back1 = 6; rear0 = 7; rear1 = 20; mid0 = 21; mid1 = 43; gate0 = 44; gate1 = 53;
					left0 = 1; left1 = 12; centre0 = 13; centre1 = 41; right0 = 42; right1 = 53; sig = 18;
					rearW = 17; rearD = 9; rearH = 5; dormW = 7; dormL = 15; dormStep = 20; dormCols = new int[]{3, 45}; wings = true; }
				default -> throw new IllegalArgumentException("An estate's walled span is 139, 89 or 55, not " + N);
			}
		}
	}

	/** The role keys in roster order (the head's is the spec's headRole). */
	static final int HEAD = 0, HEIR = 1, STEWARD = 2, OFFICE = 3, WARDEN = 4, KIN = 5;

	/** One role's beds and home posts. Posts a drawer asked for come first; those the quarters gave only fill in after them. */
	static final class Book {
		int beds;
		final List<int[]> primary = new ArrayList<>(), fallback = new ArrayList<>();
		int posts() { return primary.size() + fallback.size(); }
	}

	final int q, ox, oz, side, G;
	final Frame F;
	final EstateGround ground;
	final String[] roles;
	final Map<String, Book> books = new LinkedHashMap<>();
	final List<int[]> posts = new ArrayList<>();      // every home post drawn (plan x, y, z), for spacing and furnishing
	int hooks;
	boolean walled, gated, approached, closed;
	int[] sig;                                        // the signature slot claimed (u0, v0, u1, v1), or null
	int gateKind = -1, gateSpan, gateOpen, gateDeep, signV;
	BlueprintStyle.Building headHall;

	EstateKit(WorldData.Site s) {
		this.s = s;
		this.e = s.estate;
		if (e == null) throw new IllegalStateException(s.id + " is not an estate");
		side = e.side;
		N = side - 1;
		axis = N / 2;
		bands = new Bands(N);
		G = e.ground;
		branch = e.mark != null;
		q = Math.floorMod(e.gate, 4);
		DyeColor d;
		try { d = DyeColor.valueOf((e.dye == null ? "white" : e.dye).toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException ex) { d = DyeColor.WHITE; }
		dye = d;
		pal = look(e, dye);
		wallPal = wallLook(e.archetype, pal);
		rnd = new java.util.Random(s.seed ^ 0xE57A7EL);
		b = Blueprint.wild(s.x, s.y, s.z, -G, -G, G, G, s.seed);
		b.kerb = true;
		b.roofs = SectLayouts.roofs("white".equals(e.palette) ? "taijisword" : e.palette == null ? "" : e.palette);
		int[] o = origin(side, q);
		ox = o[0]; oz = o[1];
		F = Frame.of(b, Palette.of(pal)).at(ox, 0, oz).turned(q);
		ground = new EstateGround(this);
		roles = new String[]{e.headRole == null ? "patriarch" : e.headRole, "heir", "steward", "office", "warden", "kin"};
		for (String r : roles) books.put(r, new Book());
	}

	/** The house's look: its friend sect's palette with the house's dye, every sect mark taken off (TownWards.lookPal's rule). */
	static Pal look(EstateSpec e, DyeColor dye) {
		String id = e.palette == null ? "" : e.palette;
		Pal p = id.equals("white") ? SectPlan.pal(id) : FamilyLooks.pal(id);
		if (id.equals("white")) p = new Pal(Blocks.QUARTZ_STAIRS, Blocks.QUARTZ_SLAB, Blocks.QUARTZ_BLOCK, p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), dye);
		else p = new Pal(p.rs(), p.rslab(), p.rfull(), p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), dye);
		return FamilyLooks.plain(p);
	}

	/** The outer wall's look: stone brick, the court's red plaster, the stronghold's black slate, the fortress's dark foot. */
	static Pal wallLook(String archetype, Pal p) {
		BlockState wall = st(Blocks.STONE_BRICKS), base = st(Blocks.STONE_BRICKS);
		switch (archetype == null ? "" : archetype) {
			case "court" -> wall = Blocks.DYED_TERRACOTTA.pick(DyeColor.RED).defaultBlockState();
			case "mountain_stronghold" -> { wall = st(Blocks.DEEPSLATE_TILES); base = st(Blocks.POLISHED_BLACKSTONE); }
			case "fortress" -> base = st(Blocks.DEEPSLATE_BRICKS);
			default -> {}
		}
		return new Pal(p.rs(), p.rslab(), p.rfull(), p.pillar(), wall, base, p.floor(), p.beam(), p.fence(), p.accent());
	}

	/** The wall's thickness for a walled span. */
	static int thick(int N) { return N < 60 ? 1 : 2; }

	/** The plan corner the kit's frame starts from, so that local (axis, N - 1) lies on the side the gate faces. */
	static int[] origin(int side, int q) {
		int x0 = -side / 2, z0 = -side / 2, x1 = x0 + side - 2, z1 = z0 + side - 2;
		return HouseCompound.origin(x0, z0, x1, z1, q);
	}

	/** A local cell as plan {x, z}. */
	int[] plan(int u, int v) { return new int[]{F.bx(u, v), F.bz(u, v)}; }

	/**
	 * A stone step facing the given way at a local cell. A step that takes a wet cell of the plan (its water, or a step
	 * already laid there from the other side of a basin's corner) keeps it wet: drawn dry, the world wetted it from the
	 * water on two sides, so a second draw and the fluid proof found it changed (2.5.1.6 bench and probe).
	 */
	void step(int u, int y, int v, Direction faces) {
		int[] p = plan(u, v);
		BlockState s = Blueprint.stair(Blocks.STONE_BRICK_STAIRS, faces), was = b.get(p[0], y, p[1]);
		if (was != null && was.getFluidState().getType() == Fluids.WATER) s = s.setValue(BlockStateProperties.WATERLOGGED, true);
		F.set(u, y, v, s);
	}

	/** The household each role needs (from the spec). */
	int need(int role) {
		return switch (role) { case HEAD -> 1; case HEIR -> e.heirs; case STEWARD -> e.stewards; case OFFICE -> e.offices; case WARDEN -> e.wardens; default -> e.kin; };
	}

	Book book(String role) { return books.computeIfAbsent(role, r -> new Book()); }

	/* ------------------------------------------------------------------ ground */

	/** Declare a flat (before levelGround): a rectangle of the inside levelled at its own height plus lift. Returns its index. */
	int flat(int u0, int v0, int u1, int v1, int lift) { return ground.flat(u0, v0, u1, v1, lift); }

	/** Clamp and level the flats, the ring, the forecourt, the approach and the axis stairs; ease the skirt and kerb it. Once. */
	void levelGround() {
		if (ground.flats.isEmpty()) flat(bands.t, bands.t, N - 1 - bands.t, N - 1 - bands.t, 0);
		ground.level();
	}

	/** The levelled height (plan y, the first air) at a local cell; the land's own height outside what is levelled. */
	int y(int u, int v) { int[] p = plan(u, v); return ground.hAt(p[0], p[1]); }

	/** Stairs over a face: (u, v) the first cell on its lower side, up the way to the higher side, width cells wide. */
	void stair(int u, int v, Direction up, int width) {
		if (!ground.levelled) throw new IllegalStateException("Stairs are drawn after the ground is levelled");
		ground.stairs(u, v, up, Math.max(0, width / 2));
	}

	/* ------------------------------------------------------------------ the frame */

	/** The outer wall's height for this estate's archetype. */
	int wallH() {
		return switch (e.archetype == null ? "" : e.archetype) { case "fortress" -> 10; case "court", "stone_fort" -> Math.max(7, bands.wallH); default -> bands.wallH; };
	}

	/** The ring on u, v = 0 and N - 1, following the terraces: a stone foot, the wall, a cap, crenels; towers: solid corner bastions; walk: merlons. */
	void wall(boolean towers, boolean walk) {
		if (!ground.levelled) throw new IllegalStateException("The wall is drawn after the ground is levelled");
		if (walled) throw new IllegalStateException("An estate has one wall ring");
		walled = true;
		int t = bands.t, H = wallH();
		BlockState base = wallPal.base(), wall = wallPal.wall(), cap = st(wallPal.rfull()), cren = walk ? wall : st(wallPal.rslab());
		for (int v = 0; v < N; v++) for (int u = 0; u < N; u++) {
			if (u >= t && u <= N - 1 - t && v >= t && v <= N - 1 - t) continue;
			int g = y(u, v);
			F.set(u, g, v, base);
			for (int yy = g + 1; yy < g + H; yy++) F.set(u, yy, v, wall);
			F.set(u, g + H, v, cap);
			boolean outer = u == 0 || v == 0 || u == N - 1 || v == N - 1;
			if (outer && ((u + v) & 1) == 0) F.set(u, g + H + 1, v, cren);
		}
		if (!towers) return;
		int T = N > 100 ? 5 : N > 60 ? 4 : 3;
		for (int cu = 0; cu < 2; cu++) for (int cv = 0; cv < 2; cv++) {
			int u0 = cu == 0 ? 0 : N - T, v0 = cv == 0 ? 0 : N - T, top = Integer.MIN_VALUE;
			for (int v = v0; v < v0 + T; v++) for (int u = u0; u < u0 + T; u++) top = Math.max(top, y(u, v) + H + 3);
			for (int v = v0; v < v0 + T; v++) for (int u = u0; u < u0 + T; u++) {
				int g = y(u, v);
				F.set(u, g, v, base);
				for (int yy = g + 1; yy < top; yy++) F.set(u, yy, v, wall);
				F.set(u, top, v, cap);
				boolean edge = u == u0 || v == v0 || u == u0 + T - 1 || v == v0 + T - 1;
				if (edge && ((u + v) & 1) == 0) F.set(u, top + 1, v, cren);
			}
		}
	}

	/** The opening at (axis, N - 1); style from openness unless the drawer forces GATE_GREAT (not at 56). */
	void gate(int style) { gate(style, null); }

	/** As gate(style), the gatehouse in a look of its own (graft G2: Tian's red roof). */
	void gate(int style, Pal look) {
		if (!walled) throw new IllegalStateException("The gate is cut after the wall is drawn");
		if (gated) throw new IllegalStateException("An estate has one gate");
		gated = true;
		int t = bands.t, c = N - t, hg = ground.hg;
		int kind = style == GATE_GREAT && N > 60 ? GATE_GREAT : "closed".equals(e.openness) ? GATE_SHUT : "guarded".equals(e.openness) ? GATE_GUARDED : GATE_OPEN;
		gateKind = kind;
		Frame f = look == null ? F : F.with(Palette.of(look));
		if (kind == GATE_GREAT) {
			boolean world = !"court".equals(e.archetype);
			f.greatGate(axis, c, hg, world, true, 2);
			gateOpen = world ? 5 : 3; gateSpan = world ? 12 : 7; gateDeep = world ? 3 : 2;
		} else {
			int half = N < 60 ? 1 : 2;
			f.gate(axis, c, hg, half, true);
			gateOpen = half; gateSpan = half + 2; gateDeep = 1;
			if (kind == GATE_SHUT) {
				// shut but for a wicket: planks across the opening, a door in the middle, no banner and no sign
				f.fill(axis - half, hg, c, axis + half, hg + 5, c, st(Blocks.SPRUCE_PLANKS));
				int[] p = plan(axis, c);
				b.door(p[0], hg, p[1], F.dir(Direction.SOUTH));
			}
		}
		for (int o = -gateOpen; o <= gateOpen; o++) for (int v = c - gateDeep - 3; v <= c + gateDeep + 3; v++) { int[] p = plan(axis + o, v); b.keepClear(p[0], p[1], hg, hg + 2); }
		signV = c + gateDeep + 1;
		int bu = kind == GATE_GREAT ? gateOpen + 1 + (gateSpan - gateOpen) / 2 : gateOpen + 1;
		banner(axis - bu, hg + 3, signV, Direction.SOUTH);
		banner(axis + bu, hg + 3, signV, Direction.SOUTH);
		b.placed.put(GATE_KEY, new int[]{gateSpan, gateOpen, gateDeep, c});
	}

	/** The approach's dressing: half steps where it climbs, and a lamp either side of the forecourt. Its ground is levelled with the rest. */
	void approach() {
		if (approached) return;
		approached = true;
		ground.steps();
		int v = N - 1 + ground.padOut;
		lamp(axis - ground.padHalf + 1, v);
		lamp(axis + ground.padHalf - 1, v);
	}

	/* ------------------------------------------------------------------ buildings */

	/** A hall in the house's look (BlueprintStyle at plan generation 3 and up). The door side must be odd, else it throws. */
	void hall(int u0, int v0, int u1, int v1, int h, Direction door, boolean grand, int floors) { hall(u0, v0, u1, v1, h, door, grand, floors, null); }

	/** As hall, in a look of its own (graft G2: one building's named roof, see roofed). */
	void hall(int u0, int v0, int u1, int v1, int h, Direction door, boolean grand, int floors, Pal look) {
		int a0 = Math.min(u0, u1), a1 = Math.max(u0, u1), c0 = Math.min(v0, v1), c1 = Math.max(v0, v1);
		int len = door.getAxis() == Direction.Axis.Z ? a1 - a0 + 1 : c1 - c0 + 1;
		if (len % 2 == 0) throw new IllegalArgumentException("An estate hall's door side must be odd, not " + len);
		int t = bands.t;
		if (a0 < t || c0 < t || a1 > N - 1 - t || c1 > N - 1 - t) throw new IllegalArgumentException("An estate hall stands inside the wall ring, not at " + a0 + ", " + c0 + " to " + a1 + ", " + c1);
		int y = y((a0 + a1) / 2, (c0 + c1) / 2), doorW = len >= 11 ? 3 : 1;
		// its footprint, its border and the ground before its way in are levelled at its height
		for (int v = c0 - 1; v <= c1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) relevel(u, v, y);
		int mu = (a0 + a1) / 2, mv = (c0 + c1) / 2, w = doorW / 2 + 1;
		for (int d = 2; d <= 4; d++) for (int o = -w; o <= w; o++) switch (door) {
			case NORTH -> relevel(mu + o, c0 - d, y);
			case SOUTH -> relevel(mu + o, c1 + d, y);
			case WEST -> relevel(a0 - d, mv + o, y);
			default -> relevel(a1 + d, mv + o, y);
		}
		BlueprintStyle.Look was = b.look;
		String drew = b.drawing;
		b.look = BlueprintStyle.Look.PLAIN.storeys(Math.max(1, Math.min(N < 60 ? 1 : 2, floors)), false);
		if (b.drawing == null) b.drawing = "estate hall";
		(look == null ? F : F.with(Palette.of(look))).hall(a0, c0, a1, c1, y, h, door, doorW, grand);
		b.look = was;
		b.drawing = drew;
	}

	/** Level a cell of the inside at a height again (a hall's footprint), keeping its surface. Ring, forecourt and stairs are kept. */
	void relevel(int u, int v, int y) {
		int[] p = plan(u, v);
		if (ground.useAt(p[0], p[1]) == EstateGround.INSIDE) ground.relevel(p[0], p[1], y);
	}

	/** The house's look with one building's named roof (graft G2): green, red, deepslate (black), white or yellow (imperial). */
	Pal roofed(String roof) { return roofed(pal, roof); }

	static Pal roofed(Pal p, String roof) {
		Block rs, slab, full;
		switch (roof) {
			case "green" -> { rs = Blocks.CONCRETE_STAIRS.pick(DyeColor.GREEN); slab = Blocks.CONCRETE_SLAB.pick(DyeColor.GREEN); full = Blocks.CONCRETE.pick(DyeColor.GREEN); }
			case "red" -> { rs = Blocks.RED_NETHER_BRICK_STAIRS; slab = Blocks.RED_NETHER_BRICK_SLAB; full = Blocks.RED_NETHER_BRICKS; }
			case "deepslate", "black" -> { rs = Blocks.DEEPSLATE_TILE_STAIRS; slab = Blocks.DEEPSLATE_TILE_SLAB; full = Blocks.DEEPSLATE_TILES; }
			case "white" -> { rs = Blocks.QUARTZ_STAIRS; slab = Blocks.QUARTZ_SLAB; full = Blocks.QUARTZ_BLOCK; }
			case "yellow", "imperial" -> { rs = Blocks.CONCRETE_STAIRS.pick(DyeColor.YELLOW); slab = Blocks.CONCRETE_SLAB.pick(DyeColor.YELLOW); full = Blocks.CONCRETE.pick(DyeColor.YELLOW); }
			default -> throw new IllegalArgumentException("No named roof " + roof);
		}
		return new Pal(rs, slab, full, p.pillar(), p.wall(), p.base(), p.floor(), p.beam(), p.fence(), p.accent());
	}

	/** Is a plan column within m of a building drawn so far? */
	boolean nearBuilding(int x, int z, int m) {
		for (BlueprintStyle.Building bd : b.buildings) if (x >= bd.ax - m && x <= bd.bx + m && z >= bd.az - m && z <= bd.bz + m) return true;
		return false;
	}

	/** The building whose ground floor holds a plan column, or null. */
	BlueprintStyle.Building inside(int x, int z) {
		for (BlueprintStyle.Building bd : b.buildings) if (x > bd.ax && x < bd.bx && z > bd.az && z < bd.bz) return bd;
		return null;
	}

	/** Where someone stands at a local cell: on a building's ground floor, else on the levelled ground. */
	int floorY(int u, int v) {
		int[] p = plan(u, v);
		BlueprintStyle.Building bd = inside(p[0], p[1]);
		return bd != null ? bd.y + 1 : y(u, v);
	}

	/* ------------------------------------------------------------------ people */

	private void post(String role, int u, int y, int v, boolean primary) {
		int[] p = plan(u, v);
		int[] at = {p[0], y, p[1]};
		Book bk = book(role);
		(primary ? bk.primary : bk.fallback).add(at);
		posts.add(at);
	}

	private void bed(String role, int u, int y, int v, Direction foot) {
		F.bed(u, y, v, foot);
		book(role).beds++;
	}

	/** A private bed with its head at (u, v), running towards bed, and its post on the floor beside its foot. */
	void chamber(String role, int u, int v, Direction bed) { chamber(role, u, v, bed, true, true); }

	private void chamber(String role, int u, int v, Direction bed, boolean primary, boolean withPost) {
		int y = floorY(u, v);
		bed(role, u, y, v, bed);
		int fu = u + bed.getStepX(), fv = v + bed.getStepZ();
		Direction by = bed.getCounterClockWise();
		if (withPost) post(role, fu + by.getStepX(), y, fv + by.getStepZ(), primary);
		if (role.equals(roles[HEAD]) && headHall == null) { int[] p = plan(u, v); headHall = inside(p[0], p[1]); }
	}

	/** The post of an office holder at a desk: they stand at (u, v), a lectern before them towards facing. Their bed is in quarters. */
	void desk(String role, int u, int v, Direction facing) {
		int y = floorY(u, v);
		post(role, u, y, v, true);
		F.set(u + facing.getStepX(), y, v + facing.getStepZ(), Furnish.facing(Blocks.LECTERN, facing.getOpposite()));
	}

	/** A dorm hall over the rectangle, its door on the given side, a bed and a post for each of role. */
	void dorm(int u0, int v0, int u1, int v1, Direction door, String role) { dormHall(u0, v0, u1, v1, door, () -> role, true, "estate dorm", u0 < axis); }

	/**
	 * A dorm hall, single storey: beds head to the side walls, feet inward, in rows two apart from the back wall, a post on the
	 * floor beside each foot. Both side walls where the inside is 7 across or more, else the outer wall (west of the axis, the
	 * west wall). next names each bed's role in turn (null: no more). Returns the beds drawn.
	 */
	private int dormHall(int u0, int v0, int u1, int v1, Direction door, Supplier<String> next, boolean primary, String id, boolean low) {
		String drew = b.drawing;
		b.drawing = id;
		hall(u0, v0, u1, v1, 5, door, false, 1);
		b.drawing = drew;
		boolean ns = door.getAxis() == Direction.Axis.Z;
		int a0 = ns ? u0 + 1 : v0 + 1, a1 = ns ? u1 - 1 : v1 - 1;
		int back = switch (door) { case SOUTH -> v0 + 1; case NORTH -> v1 - 1; case EAST -> u0 + 1; default -> u1 - 1; };
		int step = door == Direction.SOUTH || door == Direction.EAST ? 1 : -1;
		int L = ns ? v1 - v0 - 1 : u1 - u0 - 1, Wd = a1 - a0 + 1, rows = (L - 1) / 2, n = 0;
		Direction plus = ns ? Direction.EAST : Direction.SOUTH;
		boolean both = Wd >= 7;
		for (int r = 0; r < rows; r++) {
			int d = back + step * 2 * r;
			for (int sd = 0; sd < 2; sd++) {
				boolean lowSide = sd == 0;
				if (!both && lowSide != low) continue;
				String role = next.get();
				if (role == null) return n;
				int a = lowSide ? a0 : a1;
				Direction foot = lowSide ? plus : plus.getOpposite();
				int hu = ns ? a : d, hv = ns ? d : a;
				int y = floorY(hu, hv);
				bed(role, hu, y, hv, foot);
				int pa = lowSide ? a0 + 2 : a1 - 2;
				post(role, ns ? pa : d, y, ns ? d : pa, primary);
				n++;
			}
		}
		return n;
	}

	/** The wardens' lodges just inside the gate, beside the forecourt: beds and home posts for the spec's wardens. */
	void wardens() {
		Book bk = book(roles[WARDEN]);
		int want = need(WARDEN) - bk.beds;
		if (want <= 0) return;
		// a lodge 9 by 7 (7 by 7 at 56) a block clear of the widest gatehouse's towers, its door onto the forecourt
		int t = bands.t, v1 = N - t - 3, v0 = v1 - 6, len = N < 60 ? 6 : 8, gap = ground.padHalf + 3;
		int[] left = {axis - gap - len, axis - gap}, right = {axis + gap, axis + gap + len};
		int[] n = {want};
		Supplier<String> next = () -> n[0]-- > 0 ? roles[WARDEN] : null;
		for (int side = 0; side < 2 && n[0] > 0; side++) {
			int[] r = side == 0 ? left : right;
			Direction door = side == 0 ? Direction.EAST : Direction.WEST;
			if (!free(r[0], v0, r[1], v1, door, false)) continue;
			dormHall(r[0], v0, r[1], v1, door, next, true, "estate lodge", side == 0);
		}
		watch();
	}

	/**
	 * †13: the wardens keep their beds in the lodges and stand their watch just inside the gate, in pairs either side of the
	 * opening (two rows in from the gate's depth, clear of the strip kept open through it). Where the gate leaves no room for
	 * all of them, they keep their posts beside their lodge beds.
	 */
	private void watch() {
		Book bk = book(roles[WARDEN]);
		if (bk.primary.isEmpty() || gateKind < 0) return;
		int v = N - bands.t - gateDeep - 2;
		List<int[]> at = new ArrayList<>();
		for (int i = 0; at.size() < bk.primary.size() && i < 8; i++) {
			int o = gateOpen + 2 + 2 * (i / 2), u = axis + (i % 2 == 0 ? -o : o);
			int[] p = plan(u, v);
			int y = y(u, v);
			BlockState here = b.get(p[0], y, p[1]), up = b.get(p[0], y + 1, p[1]), under = b.get(p[0], y - 1, p[1]);
			boolean firm = under != null ? !under.isAir() : b.levelled(p[0], p[1]) && b.gh(p[0], p[1]) == y;
			if ((here != null && !here.isAir()) || (up != null && !up.isAir()) || !firm) continue;
			at.add(new int[]{p[0], y, p[1]});
		}
		if (at.size() < bk.primary.size()) return;
		for (int[] old : bk.primary) posts.remove(old);
		bk.primary.clear();
		bk.primary.addAll(at);
		posts.addAll(at);
	}

	/**
	 * The rear hall's chambers for the head, heir, steward and office holders still without a bed, then dorm halls in the
	 * flanks left free for the wardens and kin still without one, from the rear forwards.
	 */
	void quarters(int flanks) {
		List<String> lead = new ArrayList<>();
		for (int r = HEAD; r <= OFFICE; r++) for (int i = book(roles[r]).beds; i < need(r); i++) lead.add(roles[r]);
		if (!lead.isEmpty()) {
			int[] rh = rearSlot();
			if (rh != null) {
				String drew = b.drawing;
				b.drawing = "estate rear hall";
				hall(rh[0], rh[1], rh[2], rh[3], bands.rearH, Direction.SOUTH, N > 60, 1);
				b.drawing = drew;
				for (int u = rh[0] + 1; u + 1 <= rh[2] - 1 && !lead.isEmpty(); u += 3) {
					String role = lead.remove(0);
					Book bk = book(role);
					boolean withPost = !role.equals(roles[OFFICE]) || bk.posts() < need(OFFICE);
					chamber(role, u, rh[1] + 1, Direction.SOUTH, false, withPost);
				}
			}
		}
		List<String> rest = new ArrayList<>(lead);
		for (int r = WARDEN; r <= KIN; r++) for (int i = book(roles[r]).beds; i < need(r); i++) rest.add(roles[r]);
		Supplier<String> next = () -> rest.isEmpty() ? null : rest.remove(0);
		for (int pass = 0; pass < 2 && !rest.isEmpty(); pass++) {
			for (int v0 = bands.rear0 + 2; v0 + bands.dormL - 1 + 4 <= N - 1 - bands.t && !rest.isEmpty(); v0 += bands.dormStep) {
				for (int cu : bands.dormCols) {
					if (rest.isEmpty()) break;
					boolean low = cu < axis;
					if ((flanks & (low ? LEFT : RIGHT)) == 0) continue;
					int u1 = cu + bands.dormW - 1, v1 = v0 + bands.dormL - 1;
					if (!free(cu, v0, u1, v1, Direction.SOUTH, pass == 0)) continue;
					dormHall(cu, v0, u1, v1, Direction.SOUTH, next, false, "estate dorm", low);
				}
			}
		}
	}

	/** Where the rear hall goes: on the axis three rows into the rear band, else the first free place further back or forward. */
	private int[] rearSlot() {
		int hw = bands.rearW / 2;
		for (int pass = 0; pass < 2; pass++) {
			for (int dv : new int[]{3, 1, 5, 7, 9, 11, 13, 15, 17}) {
				int v0 = bands.rear0 + dv, v1 = v0 + bands.rearD - 1;
				if (v1 + 4 > bands.rear1 + 3) continue;
				if (free(axis - hw, v0, axis + hw, v1, Direction.SOUTH, pass == 0)) return new int[]{axis - hw, v0, axis + hw, v1};
			}
		}
		return null;
	}

	/**
	 * Is a rectangle free for a building: all of it, a margin of two and four before its door on open ground inside (no
	 * ring, stairs or drawn water; the forecourt only in the margin), out of the signature slot, nothing drawn there from a
	 * block under the ground to nine over it, and no post on it. level: also all at one height (its footprint, its border and
	 * the ground before its door).
	 */
	boolean free(int u0, int v0, int u1, int v1, Direction door, boolean level) {
		int a0 = u0 - 2, b0 = v0 - 2, a1 = u1 + 2, b1 = v1 + 2;
		switch (door) { case SOUTH -> b1 = v1 + 4; case NORTH -> b0 = v0 - 4; case EAST -> a1 = u1 + 4; default -> a0 = u0 - 4; }
		int y0 = y((u0 + u1) / 2, (v0 + v1) / 2);
		for (int v = b0; v <= b1; v++) for (int u = a0; u <= a1; u++) {
			int[] p = plan(u, v);
			boolean core = u >= u0 - 1 && u <= u1 + 1 && v >= v0 - 1 && v <= v1 + 1;
			byte us = ground.useAt(p[0], p[1]);
			if (us != EstateGround.INSIDE && (core || us != EstateGround.PAD)) return false;
			if (sig != null && u >= sig[0] && u <= sig[2] && v >= sig[1] && v <= sig[3]) return false;
			int yy = y(u, v);
			if (level && core && yy != y0) return false;
			for (int h = yy - 1; h <= yy + 9; h++) if (b.get(p[0], h, p[1]) != null) return false;
		}
		int[] pa = plan(a0, b0), pb = plan(a1, b1);
		int x0 = Math.min(pa[0], pb[0]), x1 = Math.max(pa[0], pb[0]), z0 = Math.min(pa[1], pb[1]), z1 = Math.max(pa[1], pb[1]);
		for (int[] p : posts) if (p[0] >= x0 && p[0] <= x1 && p[2] >= z0 && p[2] <= z1) return false;
		return true;
	}

	/* ------------------------------------------------------------------ the grounds */

	/** Pave a rectangle of the inside: COURT, YARD, SAND or GARDEN. */
	void court(int u0, int v0, int u1, int v1, int surface) {
		BlockState flag = st(Blocks.POLISHED_ANDESITE), inlay = st(Blocks.STONE_BRICKS), mud = st(Blocks.PACKED_MUD), sand = st(Blocks.SMOOTH_SANDSTONE), grass = st(Blocks.GRASS_BLOCK);
		for (int v = Math.min(v0, v1); v <= Math.max(v0, v1); v++) for (int u = Math.min(u0, u1); u <= Math.max(u0, u1); u++) {
			int[] p = plan(u, v);
			byte us = ground.useAt(p[0], p[1]);
			if (us != EstateGround.INSIDE && us != EstateGround.PAD) continue;
			F.retop(u, v, switch (surface) { case YARD -> mud; case SAND -> sand; case GARDEN -> grass; default -> (u + v) % 8 == 0 ? inlay : flag; });
		}
	}

	/**
	 * A closed basin or canal: two deep at the ground's height less two, solid banks down to the bed, a rail on every walked
	 * edge, a step out every eight blocks, and a bridge on the axis. It is kept a block inside the inside, so it never meets
	 * the wall or the land.
	 */
	void water(int u0, int v0, int u1, int v1, boolean bridge) {
		int t = bands.t;
		int a0 = Math.max(t + 1, Math.min(u0, u1)), a1 = Math.min(N - 2 - t, Math.max(u0, u1)), c0 = Math.max(t + 1, Math.min(v0, v1)), c1 = Math.min(N - 2 - t, Math.max(v0, v1));
		if (a0 > a1 || c0 > c1) return;
		int c = y((a0 + a1) / 2, (c0 + c1) / 2);
		for (int v = c0 - 1; v <= c1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) relevel(u, v, c);
		BlockState w = st(Blocks.WATER), deck = st(Blocks.STONE_BRICKS), rail = st(Blocks.STONE_BRICK_WALL), bed = st(Blocks.GRAVEL);
		boolean span = bridge && a0 <= axis && a1 >= axis;
		for (int v = c0; v <= c1; v++) for (int u = a0; u <= a1; u++) {
			int[] p = plan(u, v);
			if (ground.useAt(p[0], p[1]) != EstateGround.INSIDE) continue;
			ground.use[ground.idx(p[0], p[1])] = EstateGround.WATER;
			ground.h[ground.idx(p[0], p[1])] = (short) (c - 3);
			b.column(p[0], p[1], c - 3, bed, ground.mason);
			F.set(u, c - 3, v, w);
			F.set(u, c - 2, v, w);
			if (span && Math.abs(u - axis) <= 2) {
				F.set(u, c - 1, v, deck);
				if (Math.abs(u - axis) == 2) F.set(u, c, v, rail);
			}
		}
		for (int v = c0 - 1; v <= c1 + 1; v++) for (int u = a0 - 1; u <= a1 + 1; u++) {
			if (u >= a0 && u <= a1 && v >= c0 && v <= c1) continue;
			Direction toWater = null;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				int nu = u + d.getStepX(), nv = v + d.getStepZ();
				if (nu >= a0 && nu <= a1 && nv >= c0 && nv <= c1) { toWater = d; break; }
			}
			if (toWater == null) continue;   // a corner of the border
			for (int y = c - 4; y <= c - 2; y++) F.set(u, y, v, deck);
			if (span && Math.abs(u - axis) <= 2) continue;   // the way onto the bridge
			int[] p = plan(u, v);
			if (b.cleared(p[0], c, p[1])) continue;
			if (Math.floorMod(u + v, 8) == 0) step(u + toWater.getStepX(), c - 2, v + toWater.getStepZ(), toWater.getOpposite());
			else F.set(u, c, v, rail);
		}
	}

	/** A wall banner in the house's dye; nothing for a closed house. */
	void banner(int u, int y, int v, Direction d) {
		if ("closed".equals(e.openness)) return;
		F.set(u, y, v, Furnish.facing(Blocks.WALL_BANNER.pick(dye), d));
	}

	/** A lantern on a post, standing on the ground (left out before a way in). */
	void lamp(int u, int v) {
		int[] p = plan(u, v);
		b.lamp(p[0], y(u, v), p[1], wallPal);
	}

	/** A quest hook as a zone: "place:" + id, its label in English, over the rectangle from under its ground to well over it. */
	void place(String id, String label, int u0, int v0, int u1, int v1) {
		int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
		for (int[] c : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}, {(u0 + u1) / 2, (v0 + v1) / 2}}) { int yy = y(c[0], c[1]); lo = Math.min(lo, yy); hi = Math.max(hi, yy); }
		F.zone("place:" + id, label, u0, lo - 4, v0, u1, hi + 16, v1, -1, 0, 0);
	}

	/** A chest the household's goods fill (extra "chest:family"). */
	void chest(int u, int y, int v) {
		F.set(u, y, v, st(Blocks.CHEST));
		F.extra(u, y, v, "chest:family");
	}

	/** Two horses (extra "beast:0"). */
	void beasts(int u, int v) { F.extra(u, y(u, v), v, "beast:0"); }

	/** A frame at (u, y(u, v), v), turned with the estate, for pieces drawn in their own coordinates. */
	BlueprintKit.Frame at(int u, int v) { return F.at(u, y(u, v), v); }

	/** Claim the one signature slot (bands.sig a side) at (u0, v0) and draw it. Throws if called twice. */
	void signature(int u0, int v0, Runnable draw) {
		if (sig != null) throw new IllegalStateException("An estate has one signature slot");
		sig = new int[]{u0, v0, u0 + bands.sig - 1, v0 + bands.sig - 1};
		draw.run();
	}

	/**
	 * Graft G1: a quest place as a plan hook only, a post keyed "q:" + seat + ":" + place at the local cell, y in plan y (as
	 * y(u, v) gives). No zone, no behaviour, nobody assigned: Sites.assign keys posts by role, and no role starts "q:".
	 */
	void hook(String place, int u, int y, int v) {
		F.post("q:" + e.seat + ":" + place, u, y, v);
		hooks++;
	}

	/* ------------------------------------------------------------------ closing */

	/**
	 * EstatePlan calls it; drawers never do. The household check (an overflow dorm, and a warning, for any role still short
	 * of beds), the home posts in roster order, a hook in the head's hall when the drawer named none, the furnishing (a copy of
	 * TownWards.Plan.furnishAll), light over every hall, the parapets, the zone, the sign hook, and earth under what stands on
	 * grass (a copy of TownWards.Plan.turf).
	 */
	void close() {
		if (closed) throw new IllegalStateException("An estate is closed once");
		closed = true;
		if (!ground.levelled) levelGround();
		approach();
		overflow();
		List<String> order = new ArrayList<>(List.of(roles));
		for (String k : books.keySet()) if (!order.contains(k)) order.add(k);
		for (String role : order) {
			Book bk = books.get(role);
			if (bk == null) continue;
			for (int[] p : bk.primary) b.post(role, p[0], p[1], p[2]);
			for (int[] p : bk.fallback) b.post(role, p[0], p[1], p[2]);
		}
		if (hooks == 0) {
			BlueprintStyle.Building bd = headHall;
			if (bd != null) b.post("q:" + e.seat + ":hall", (bd.ax + bd.bx) / 2, bd.y + 1, (bd.az + bd.bz) / 2);
			else { List<int[]> hp = books.get(roles[HEAD]).primary.isEmpty() ? books.get(roles[HEAD]).fallback : books.get(roles[HEAD]).primary; if (!hp.isEmpty()) b.post("q:" + e.seat + ":hall", hp.get(0)[0], hp.get(0)[1], hp.get(0)[2]); }
			hooks++;
		}
		furnishAll();
		Frame lf = Frame.of(b, Palette.of(pal));
		for (BlueprintStyle.Building bd : new ArrayList<>(b.buildings)) {
			// the floor first, then the room over it, so that a light is never set into a bed
			BlueprintLight.fill(lf, bd.ax + 1, bd.y + 1, bd.az + 1, bd.bx - 1, bd.y + 1, bd.bz - 1, BlueprintLight.Mode.LANTERNS);
			BlueprintLight.fill(lf, bd.ax + 1, bd.y + 1, bd.az + 1, bd.bx - 1, bd.floors > 1 ? bd.y + 4 : bd.beam - 1, bd.bz - 1, BlueprintLight.Mode.LANTERNS);
		}
		ground.parapets();
		int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
		for (int v = 0; v < N; v++) for (int u = 0; u < N; u++) { int yy = y(u, v); lo = Math.min(lo, yy); hi = Math.max(hi, yy); }
		int x0 = -side / 2, x1 = x0 + side - 1;
		b.zone("estate", s.name, x0, lo - 8, x0, x1, hi + 40, x1, -1, 0.1, 0);
		if (gated && !"closed".equals(e.openness)) F.extra(axis, ground.hg + 6, signV, "sign:" + e.seat);
		turf();
	}

	/** Any role still short of beds gets an overflow dorm, in the back band first, else anywhere free; a warning names it. */
	private void overflow() {
		List<String> want = new ArrayList<>();
		for (String role : roles) {
			Book bk = books.get(role);
			int r = java.util.Arrays.asList(roles).indexOf(role);
			for (int i = bk.beds; i < need(r); i++) want.add(role);
		}
		if (want.isEmpty()) return;
		MyriadThunder.LOGGER.warn("The household of {} is short of {} beds after its drawer: an overflow dorm holds them", s.id, want.size());
		Supplier<String> next = () -> want.isEmpty() ? null : want.remove(0);
		int t = bands.t;
		// the back band, a hall lying along it with its door to the east; then a coarse search of the whole inside
		for (int u0 = t + 2; u0 + 16 + 4 <= N - 1 - t && !want.isEmpty(); u0 += 20) {
			int v0 = bands.back0 + 1;
			if (free(u0, v0, u0 + 16, v0 + 8, Direction.EAST, false)) dormHall(u0, v0, u0 + 16, v0 + 8, Direction.EAST, next, false, "estate overflow", true);
		}
		for (int v0 = t + 2; v0 + 16 + 4 <= N - 1 - t && !want.isEmpty(); v0 += 4) for (int u0 = t + 2; u0 + 8 + 2 <= N - 1 - t && !want.isEmpty(); u0 += 4) {
			if (free(u0, v0, u0 + 8, v0 + 16, Direction.SOUTH, false)) dormHall(u0, v0, u0 + 8, v0 + 16, Direction.SOUTH, next, false, "estate overflow", true);
		}
		if (!want.isEmpty()) MyriadThunder.LOGGER.error("The household of {} is still short of {} beds: no room for an overflow dorm", s.id, want.size());
	}

	static final int CELLS = SectAudit.CELLS_PER_THING;

	boolean air(int x, int y, int z) { BlockState st = b.get(x, y, z); return st == null || st.isAir(); }

	boolean postAt(int x, int y, int z) {
		for (int[] p : posts) if (p[0] == x && p[2] == z && (p[1] == y || p[1] + 1 == y)) return true;
		return false;
	}

	/** Copied from TownWards.Plan.furnishAll: each hall topped up to (area + 11) / 12 + 2 things a floor, never on a post. */
	void furnishAll() {
		BlockState[][] sets = {
			{st(Blocks.BOOKSHELF), st(Blocks.BOOKSHELF)}, {st(Blocks.BARREL), st(Blocks.BARREL)}, {st(Blocks.CHEST), null},
			{st(Blocks.BOOKSHELF), st(Blocks.BOOKSHELF)}, {st(Blocks.LECTERN), null}, {st(Blocks.BARREL), st(Blocks.LANTERN)}};
		int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		for (BlueprintStyle.Building bd : new ArrayList<>(b.buildings)) {
			int area = (bd.bx - bd.ax - 1) * (bd.bz - bd.az - 1);
			for (int k = 0; k < bd.floors; k++) {
				int yb = bd.y + 5 * k, things = 0;
				for (int x = bd.ax + 1; x < bd.bx; x++) for (int z = bd.az + 1; z < bd.bz; z++) for (int y = yb + 1; y <= yb + 4; y++) {
					BlockState st = b.get(x, y, z);
					if (st != null && !st.isAir() && !st.is(Blocks.SPRUCE_STAIRS)) things++;
				}
				int need = (area + CELLS - 1) / CELLS + 2, n = 0;
				for (int x = bd.ax + 1; x < bd.bx && things < need; x++) for (int z = bd.az + 1; z < bd.bz && things < need; z++) {
					if (!air(x, yb + 1, z) || !air(x, yb + 2, z) || air(x, yb, z) || postAt(x, yb + 1, z)) continue;
					int[] wall = null;
					for (int[] d : dirs) if (!air(x + d[0], yb + 1, z + d[1]) && !air(x + d[0], yb + 2, z + d[1])) { wall = d; break; }
					if (wall == null) continue;
					// no opening in that wall within two blocks either way, and no stair or ladder beside
					boolean near = false;
					for (int t = -2; t <= 2 && !near; t++) {
						int px = x + (wall[1] != 0 ? t : 0), pz = z + (wall[0] != 0 ? t : 0);
						if (air(px + wall[0], yb + 1, pz + wall[1]) || air(px + wall[0], yb + 2, pz + wall[1])) near = true;
						for (int[] d : dirs) {
							BlockState o = b.get(px + d[0], yb + 1, pz + d[1]);
							if (o != null && (o.getBlock() instanceof net.minecraft.world.level.block.StairBlock || o.is(Blocks.LADDER) || o.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) near = true;
						}
					}
					if (near) continue;
					BlockState[] set = sets[Math.floorMod(n++ + bd.ax + bd.az, sets.length)];
					b.set(x, yb + 1, z, set[0]); things++;
					if (set[1] != null) { b.set(x, yb + 2, z, set[1]); things++; }
				}
			}
		}
	}

	/** Copied from TownWards.Plan.turf: grass under anything the plan stands on it is earth from the start. */
	void turf() {
		BlockState dirt = st(Blocks.DIRT);
		for (int z = -G; z <= G; z++) for (int x = -G; x <= G; x++) {
			if (!b.levelled(x, z)) continue;
			BlockState t = b.top(x, z);
			if (t == null || !t.is(Blocks.GRASS_BLOCK)) continue;
			BlockState up = b.get(x, b.gh(x, z), z);
			if (up != null && (up.canOcclude() || !up.getFluidState().isEmpty())) b.pave(x, z, x, z, dirt);
		}
	}
}
