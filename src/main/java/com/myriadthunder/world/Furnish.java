package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.Wares;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Role;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static com.myriadthunder.world.Blueprint.st;

/**
 * The fixtures that furnish a sect's buildings (Sonnet, 2.4.8): tables, seats, shelves, lecterns, braziers, altars,
 * counters, forges and so on, drawn in the frame of a piece and in the sect's own materials (its beam wood, its
 * lantern, its accent colour), so that every sect uses the same things in its own look.
 *
 * Everything is in the piece's frame (x across, z towards the path, y 1 is the first block above the floor) and
 * passes through {@link Frame#set}, so a piece that is turned to face its path turns its furniture with it.
 * Directions are therefore the piece's own: SOUTH is towards the door.
 *
 * Symmetry (plan O51, S22): the inside of a building is drawn through a {@link Room}, whose {@link Room#put}
 * draws a fixture and its mirror image about the entrance axis, so that the main furnishing is symmetrical by
 * construction. One-sided things (a bed against one wall) are the exception, and are named as such.
 */
public final class Furnish {
	private Furnish() {}

	/** The wood of a sect: its stair, slab, fence, trapdoor and plate, taken from the plank of its beam role. */
	public record Wood(Block planks, Block stairs, Block slab, Block fence, Block trapdoor, Block plate) {}

	private static final Map<String, Wood> WOODS = new ConcurrentHashMap<>();

	private static Optional<Block> block(String path) {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("minecraft", path));
	}

	public static Wood wood(Frame f) {
		Block beam = f.pal.get(Role.BEAM).first().getBlock();
		String path = BuiltInRegistries.BLOCK.getKey(beam).getPath();
		String base = path.endsWith("_planks") && block(path.substring(0, path.length() - 7) + "_stairs").isPresent() ? path.substring(0, path.length() - 7) : "spruce";
		return WOODS.computeIfAbsent(base, b -> new Wood(block(b + "_planks").orElse(Blocks.SPRUCE_PLANKS), block(b + "_stairs").orElse(Blocks.SPRUCE_STAIRS), block(b + "_slab").orElse(Blocks.SPRUCE_SLAB),
			block(b + "_fence").orElse(Blocks.SPRUCE_FENCE), block(b + "_trapdoor").orElse(Blocks.SPRUCE_TRAPDOOR), block(b + "_pressure_plate").orElse(Blocks.SPRUCE_PRESSURE_PLATE)));
	}

	/** A block turned to a direction, whether its property is the horizontal facing or the full one. */
	public static BlockState facing(Block b, Direction d) { return facing(b.defaultBlockState(), d); }

	public static BlockState facing(BlockState s, Direction d) {
		if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return s.setValue(BlockStateProperties.HORIZONTAL_FACING, d);
		if (s.hasProperty(BlockStateProperties.FACING)) return s.setValue(BlockStateProperties.FACING, d);
		return s;
	}

	public static BlockState slab(Block slab, boolean top) { return slab.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM); }

	/** The sect's lantern standing on something (soul lanterns for the sects that burn them). */
	public static BlockState lantern(Frame f) {
		BlockState s = f.pal.get(Role.LANTERN).first();
		return s.hasProperty(LanternBlock.HANGING) ? s.setValue(LanternBlock.HANGING, false) : s;
	}

	public static BlockState hanging(Frame f) {
		BlockState s = f.pal.get(Role.LANTERN).first();
		return s.hasProperty(LanternBlock.HANGING) ? s.setValue(LanternBlock.HANGING, true) : s;
	}

	public static BlockState carpet(Frame f) { return Blocks.CARPET.pick(f.pal.pal().accent()).defaultBlockState(); }

	public static BlockState candles(int n, boolean lit) { return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, n).setValue(CandleBlock.LIT, lit); }

	public static BlockState station(String kind) { return st(Wares.STATION.get(kind)); }

	/** A sect banner hung on a wall, facing away from it (dir is the way the banner faces). Null if the sect has none. */
	public static BlockState banner(String sect, Direction dir) {
		Block b = V6Wares.BANNER.get(sect);
		return b == null ? null : facing(b, dir);
	}

	/* ---------------------------------------------------------------- the room */

	/**
	 * The inside of a building, from its piece size and wall inset (the same numbers as {@link BlueprintPieces#hall}).
	 * x0 to x1 across (always symmetrical about 0), z0 at the back wall to z1 at the door side. The way in (x -1 to 1
	 * at the front) is left alone by the sets in this class.
	 */
	public static final class Room {
		public final Frame f;
		public final int x1, z0, z1;
		public final Wood wood;
		public final String sect;
		/** Height of the floor this room view draws on: 0 the ground floor, 5 k the floor k (plan generation 3 puts floors five apart). */
		public final int dy;

		Room(Frame f, int w, int d, int in, String sect) {
			this.dy = 0;
			this.f = f; this.sect = sect; this.wood = wood(f);
			this.x1 = (w - 1) / 2 - in - 1;
			this.z0 = -d + in + 1;
			this.z1 = -in - 2;
		}

		private Room(Room o, int dy) { this.dy = dy; this.f = o.f; this.sect = o.sect; this.wood = o.wood; this.x1 = o.x1; this.z0 = o.z0; this.z1 = o.z1; }

		public static Room of(Frame f, int w, int d, int in, String sect) { return new Room(f, w, d, in, sect); }

		/** The same room on floor k (0 the ground floor): everything drawn through it stands 5 k higher, in the same interior box. */
		public Room floor(int k) { return new Room(this, 5 * k); }

		/** A fixture here and its mirror image on the other side of the entrance axis (once, at x 0). */
		public void put(int x, int y, int z, BlockState s) {
			f.set(x, y + dy, z, s);
			if (x != 0) f.set(-x, y + dy, z, s.mirror(Mirror.FRONT_BACK));
		}

		public void one(int x, int y, int z, BlockState s) { f.set(x, y + dy, z, s); }

		/** A bed with its head at x, z and its foot toward the way in, on this floor (not mirrored: beds are drawn once per place). */
		public void bed(int x, int y, int z) { f.bed(x, y + dy, z, Direction.SOUTH); }

		/** A post (where somebody stands) on this floor. */
		public void post(String role, int x, int y, int z) { f.post(role, x, y + dy, z); }

		/** A run of fixtures along x from xa to xb (positive, mirrored). */
		public void row(int xa, int xb, int y, int z, BlockState s) { for (int x = xa; x <= xb; x++) put(x, y, z, s); }

		/** A run along z on both sides at x. */
		public void col(int x, int za, int zb, int y, BlockState s) { for (int z = za; z <= zb; z++) put(x, y, z, s); }

		/** A low table: a top slab at one block high. */
		public void table(int x, int y, int z) { put(x, y, z, slab(wood.slab(), true)); }

		/** A seat of the sect's wood, facing (a stair whose back is behind the sitter). */
		public void seat(int x, int y, int z, Direction face) { put(x, y, z, facing(wood.stairs(), face)); }

		/** Bookshelves of a height. */
		public void shelf(int x, int y, int z, int h) { for (int i = 0; i < h; i++) put(x, y + i, z, st(Blocks.BOOKSHELF)); }

		public void lectern(int x, int y, int z, Direction face) { put(x, y, z, facing(Blocks.LECTERN, face)); }

		public void chest(int x, int y, int z, Direction face) { put(x, y, z, facing(Blocks.CHEST, face)); }

		public void barrel(int x, int y, int z, Direction face) { put(x, y, z, facing(Blocks.BARREL, face)); }

		/** A brazier: a stone post with the sect's lantern burning on it. */
		public void brazier(int x, int y, int z) {
			put(x, y, z, f.pal.get(Role.BASE).first());
			put(x, y + 1, z, lantern(f));
		}

		/** A cushion on the floor (a carpet in the sect's accent colour). */
		public void cushion(int x, int y, int z) { put(x, y, z, carpet(f)); }

		/** A banner on the wall at the side or back of the room, facing into it. */
		public void banner(int x, int y, int z, Direction face) {
			BlockState b = Furnish.banner(sect, face);
			if (b != null) put(x, y, z, b);
		}

		/** A tea set on a table: a pot of herbs (flower pot) and a cup of tea (a candle stands in for the steam). */
		public void tea(int x, int y, int z) { put(x, y, z, st(Blocks.POTTED_FERN)); }

		/** A weapon rack against a wall: open trapdoors of the sect's wood over iron bars, three wide. face: the way the rack faces. */
		public void rack(int x, int y, int z, Direction face, int span, boolean alongZ) {
			for (int i = 0; i < span; i++) {
				int xx = alongZ ? x : x + i, zz = alongZ ? z + i : z;
				put(xx, y, zz, st(Blocks.IRON_BARS));
				put(xx, y + 1, zz, wood.trapdoor().defaultBlockState().setValue(TrapDoorBlock.FACING, face).setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.TOP));
			}
		}

		/** A bell standing on something (a ceiling bell would hang from nothing in a hall that is open to its roof). */
		public void bell(int x, int y, int z) { put(x, y, z, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Direction.NORTH)); }

		/** A water trough: a cauldron full of water. */
		public void trough(int x, int y, int z) { put(x, y, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3)); }

		/** A cultivation mat of a grade. */
		public void mat(int x, int y, int z, int grade) { put(x, y, z, BlueprintPieces.mat(grade)); }
	}
}
