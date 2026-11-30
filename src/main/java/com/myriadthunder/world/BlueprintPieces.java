package com.myriadthunder.world;

import com.myriadthunder.Wares;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintPlot.Lot;
import com.myriadthunder.world.BlueprintPlot.Piece;
import com.myriadthunder.world.BlueprintScatter.Density;
import com.myriadthunder.world.BlueprintScatter.Placer;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import static com.myriadthunder.world.Blueprint.st;

/**
 * Ready-made {@link Piece}s for a {@link BlueprintPlot}: the 2.0.0 halls and pagodas wrapped so that they can
 * stand on any sector facing any way, and the small things that fill a sect out (yards, gardens, ponds, groves,
 * pavilions). They are the worked example of the piece format: copy one to make a sect's own.
 *
 * Every piece draws in a frame whose origin is the middle of its front edge at ground level. It owns x from
 * -w/2 to w - w/2 - 1 and z from -d to -1; the path is at +z. Posts and zones are given through the frame, so
 * they turn with the piece.
 */
public final class BlueprintPieces {
	private BlueprintPieces() {}

	/** What goes in or on a piece once its shell is drawn: mats, people's posts, zones, chests. */
	public interface Fit { void fit(Frame f, Lot lot); }

	static final Fit NOTHING = (f, lot) -> {};
	static final Mat YARD = Mat.mix(Blocks.STONE_BRICKS, 5, Blocks.POLISHED_ANDESITE, 4, Blocks.MOSSY_STONE_BRICKS, 1, Blocks.CRACKED_STONE_BRICKS, 1).patches(4);
	static final Mat SAND = Mat.mix(Blocks.SMOOTH_SANDSTONE, 5, Blocks.SANDSTONE, 2, Blocks.SAND, 2).patches(5);

	private record Simple(String id, int w, int d, Fit body) implements Piece {
		public void draw(Frame f, Lot lot) { body.fit(f, lot); }
	}

	/** A piece of your own: its size and what it draws. */
	public static Piece of(String id, int w, int d, Fit body) { return new Simple(id, w, d, body); }

	/** Pave a piece's ground. The outermost row is left out here and there, so that the paving frays into the grass. */
	public static void pave(Frame f, int w, int d, Mat m, int inset) {
		int x0 = -w / 2 + inset, x1 = w - w / 2 - 1 - inset;
		for (int z = -d + inset; z <= -1; z++) for (int x = x0; x <= x1; x++) {
			boolean edge = x == x0 || x == x1 || z == -d + inset;
			if (edge && BlueprintKit.rnd(f.seed, f.bx(x, z), 5, f.bz(x, z)) < 0.4) continue;
			f.column(x, z, 0, f.pick(m, x, -1, z), 0);
		}
	}

	/**
	 * A hall of the 2.0.0 kind (curved eaves if the plan has a roof style) on a paved apron. The hall's walls stand
	 * 2 in from the piece's edge (3 if grand), its floor is one step up, and its door faces the path. Inside, the
	 * floor to stand on is y = 1, x from -w/2 + in + 1 to w - w/2 - in - 2 and z from -d + in + 1 to -in - 2.
	 */
	public static Piece hall(String id, int w, int d, int h, boolean grand, Fit fit) {
		return new Simple(id, w, d, (f, lot) -> {
			int in = grand ? 3 : 2;
			pave(f, w, d, YARD, 0);
			f.hall(-w / 2 + in, -d + in, w - w / 2 - 1 - in, -in - 1, 0, h, Direction.SOUTH, grand ? 3 : 1, grand);
			BlueprintLight.fill(f, -w / 2 + in + 1, 1, -d + in + 1, w - w / 2 - 2 - in, h - 1, -in - 2, BlueprintLight.Mode.LANTERNS);
			fit.fit(f, lot);
		});
	}

	/** A pagoda of so many floors, its door to the path. r: half its width. Floors are five blocks apart. */
	public static Piece pagoda(String id, int r, int floors, Fit fit) {
		int w = 2 * r + 7;
		return new Simple(id, w, w, (f, lot) -> {
			pave(f, w, w, YARD, 0);
			f.pagoda(0, -r - 4, 0, floors, r);
			fit.fit(f, lot);
		});
	}

	/** An open court: paved or sanded, a lamp at each front corner. */
	public static Piece yard(String id, int w, int d, Mat surface, Fit fit) {
		return new Simple(id, w, d, (f, lot) -> {
			pave(f, w, d, surface, 0);
			f.lamp(-w / 2 + 1, 0, -1); f.lamp(w - w / 2 - 2, 0, -1);
			fit.fit(f, lot);
		});
	}

	/** Rows of mats to meditate on (or, in a body sect, baths), three apart. */
	public static void mats(Frame f, int w, int d, BlockState seat) {
		for (int z = -d + 3; z <= -3; z += 3) for (int x = -w / 2 + 3; x <= w - w / 2 - 4; x += 3) f.set(x, 0, z, seat);
	}

	/** A garden: beds of herbs and flowers between two crossing walks, and a tree. */
	public static Piece garden(String id, int w, int d, Fit fit) {
		Mat herbs = Mat.mix(Blocks.FERN, 3, Blocks.ALLIUM, 1, Blocks.AZURE_BLUET, 1, Blocks.OXEYE_DAISY, 1, Blocks.LILY_OF_THE_VALLEY, 1, Blocks.SHORT_GRASS, 2);
		return new Simple(id, w, d, (f, lot) -> {
			boolean v7 = f.b.v >= 7;               // plan generation 7 (2.4.15): the beds are rows of spirit herbs on wet farmland, a water channel in every fourth row
			net.minecraft.world.level.block.state.BlockState farmland = st(Blocks.FARMLAND).setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7);
			for (int z = -d + 1; z <= -2; z++) for (int x = -w / 2 + 1; x <= w - w / 2 - 2; x++) {
				boolean walk = x == 0 || z == -d / 2;
				if (walk) { f.column(x, z, 0, f.pick(SAND, x, -1, z), 0); continue; }
				if (v7 && !(x <= -w / 2 + 4 && z <= -d + 4)) {         // not under the cherry tree in the corner
					if ((z + d) % 4 == 2) { f.column(x, z, -1, st(Blocks.DIRT), 0); f.set(x, -1, z, st(Blocks.WATER)); continue; }
					f.column(x, z, 0, farmland, 0);
					f.set(x, 0, z, com.myriadthunder.V6Wares.SPIRIT_HERB.defaultBlockState().setValue(com.myriadthunder.block.SpiritHerbBlock.AGE, (int) (BlueprintKit.rnd(f.seed, f.bx(x, z), 8, f.bz(x, z)) * 4)));
					continue;
				}
				if (BlueprintKit.rnd(f.seed, f.bx(x, z), 6, f.bz(x, z)) < 0.55) f.set(x, 0, z, f.pick(herbs, x, 0, z));
			}
			f.tree(-w / 2 + 2, 0, -d + 2, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
			f.lamp(w - w / 2 - 2, 0, -1);
			fit.fit(f, lot);
		});
	}

	/** A pond with a rough bank, lily pads and a lantern beside it. */
	public static Piece pond(String id, int w, int d) {
		return new Simple(id, w, d, (f, lot) -> {
			double cx = (w - 1) / 2.0 - w / 2, cz = -(d + 1) / 2.0;
			Shape s = Shape.ellipse(cx, cz, w / 2.0 - 3, d / 2.0 - 3).rough(f.seed, 1.5, 5);
			BlueprintTerrain.basin(f, s, 0, 3, st(Blocks.WATER));
			for (int z = -d + 3; z <= -4; z++) for (int x = -w / 2 + 3; x <= w - w / 2 - 4; x++)
				if (s.sd(x, z) < -1.5 && BlueprintKit.rnd(f.seed, f.bx(x, z), 7, f.bz(x, z)) < 0.08) f.set(x, 0, z, st(Blocks.LILY_PAD));
			f.lamp(-w / 2 + 1, 0, -1);
		});
	}

	/** A stand of trees with boulders among them. Trees take the frame's LOG and LEAF. */
	public static Piece grove(String id, int w, int d) {
		return new Simple(id, w, d, (f, lot) -> {
			Shape s = Shape.rect(-w / 2 + 2, -d + 2, w - w / 2 - 3, -3);
			BlueprintScatter.scatter(f, s, 6, Density.flat(0.75), 24, Placer.mixed(Placer.pine(6, 9), Placer.shade(4, 6)));
			BlueprintScatter.scatter(f, s, 7, Density.flat(0.3), 24, Placer.rock(0.9, 1.8));
		});
	}

	/**
	 * The roof of the small pavilion (7 by 7): the sect's own roof style, kept to what that size can carry: at most two rings of
	 * slab at the eave and no steep rings, so that the apex is a ridge block with the sect's finial on it and not a tall stack
	 * of blocks (screenshot 05 of the playtest, S18).
	 */
	static BlueprintRoofs.Style pavilionRoof(BlueprintRoofs.Style st) {
		BlueprintRoofs.Style o = new BlueprintRoofs.Style();
		if (st == null) return o;
		o.kind = BlueprintRoofs.Kind.PYRAMID; o.sweep = Math.min(2, st.sweep); o.upturn = Math.min(st.upturn, 4); o.steep = 0; o.ridge = true; o.finial = st.finial;
		return o;
	}

	/** An open pavilion: four pillars under a curved roof, a seat inside. */
	public static Piece pavilion(String id, Fit fit) {
		return new Simple(id, 9, 9, (f, lot) -> {
			pave(f, 9, 9, YARD, 1);
			for (int x = -2; x <= 2; x += 4) for (int z = -7; z <= -3; z += 4) for (int y = 0; y <= 3; y++) f.set(x, y, z, Role.PILLAR);
			BlueprintRoofs.roof(f, -3, -8, 3, -2, 4, f.b.v >= 3 ? pavilionRoof(f.b.roofs) : f.b.roofs != null ? f.b.roofs : new BlueprintRoofs.Style(), -1);
			f.set(0, 3, -5, Blueprint.hanging(Blocks.LANTERN));
			fit.fit(f, lot);
		});
	}

	/** A dormitory: a long hall with beds along the back wall and a chest. posts: how many people live here (under role). */
	public static Piece dorm(String id, int w, String role, int posts, Fit fit) {
		return hall(id, w, 11, 4, false, (f, lot) -> {
			for (int x = -w / 2 + 4; x <= w - w / 2 - 5; x += 3) f.bed(x, 1, -8, Direction.SOUTH);
			f.set(w - w / 2 - 4, 1, -5, st(Blocks.CHEST));
			for (int i = 0; i < posts; i++) f.post(role, -w / 2 + 4 + i * 2, 1, -5);
			fit.fit(f, lot);
		});
	}

	/**
	 * The table of a dining hall: Opus's block myriadthunder:dining_table with its hall property set to the tier
	 * (0 outer to 3 residences). Until that block is registered a plain table stands in.
	 */
	public static BlockState diningTable(int tier) {
		Block b = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("myriadthunder", "dining_table")).orElse(null);
		if (b == null) return st(Blocks.SMOKER);
		BlockState s = b.defaultBlockState();
		Property<?> p = b.getStateDefinition().getProperty("hall");
		return p instanceof IntegerProperty ip && ip.getPossibleValues().contains(tier) ? s.setValue(ip, tier) : s;
	}

	/** A dining hall for a tier: tables down the middle, a cook's post by the back wall. */
	public static Piece dining(int tier) {
		return hall("dining" + tier, 17, 13, 4, false, (f, lot) -> {
			for (int x = -4; x <= 4; x += 4) f.set(x, 1, -7, diningTable(tier));
			for (int x = -4; x <= 4; x += 4) { f.set(x, 1, -5, Blueprint.stairTop(Blocks.SPRUCE_STAIRS, f.dir(Direction.NORTH))); f.set(x, 1, -9, Blueprint.stairTop(Blocks.SPRUCE_STAIRS, f.dir(Direction.SOUTH))); }
			f.set(-5, 1, -10, st(Blocks.BARREL)); f.set(5, 1, -10, st(Blocks.BARREL));
			f.post("cook", 0, 1, -10);
			f.zone("dining" + tier + "_" + lot.index, "Dining hall", -6, 0, -11, 6, 6, -2, tier == BlueprintPlot.HIGH ? com.myriadthunder.core.Data.RANK_ELDER : tier, 0, 0);
		});
	}

	/** A cultivation mat of a grade: 0 reed, 1 silk, 2 jade. */
	public static BlockState mat(int grade) { return st(Wares.MAT[Math.max(0, Math.min(2, grade))]); }
}
