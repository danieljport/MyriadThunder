package com.myriadthunder.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 2.4.28 (Daniel 2026-11-19): large doors. A door is made of leaves W wide and H high, each block of a leaf one state of
 * the same block (facing, hinge, open, px from the hinge, py from the bottom), laid out as vanilla's door is: closed,
 * the panel is on the side opposite facing and the leaf runs from its hinge away from the hinge side (hinge left:
 * the side counter-clockwise of facing); open, the leaf is swung about its hinge and runs out along facing, so the
 * parts move to their own blocks. Two leaves with opposite hinges whose closed tips meet (or stand one block apart,
 * as the colossal gates do in an 11 wide gateway) open together.
 *
 * <ul>
 * <li>Tall 1 by 3 and grand 2 by 4: craftable, open at once.</li>
 * <li>Colossal 5 by 7: the sect main gates and sealed places; unbreakable, and they swing slowly, a column at a time,
 * with a grinding sound ({@link #tick}).</li>
 * </ul>
 * A leaf is placed whole from the clicked block (its hinge foot); a leaf placed against the tip of another of its kind
 * takes the opposite hinge, to make a double door. Breaking any part takes the whole leaf and drops it once.
 */
public abstract class LargeDoorBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<DoorHingeSide> HINGE = BlockStateProperties.DOOR_HINGE;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	public final int w, h;
	public final boolean slow;

	protected LargeDoorBlock(Properties p, int w, int h, boolean slow) {
		super(p);
		this.w = w; this.h = h; this.slow = slow;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HINGE, DoorHingeSide.LEFT).setValue(OPEN, false));
	}

	public abstract int px(BlockState s);
	public abstract int py(BlockState s);
	public abstract BlockState part(BlockState s, int px, int py);

	/** A leaf 1 by 3. */
	public static class Tall extends LargeDoorBlock {
		public static final IntegerProperty PY = IntegerProperty.create("py", 0, 2);
		public Tall(Properties p) { super(p, 1, 3, false); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HINGE, OPEN, PY); }
		@Override public int px(BlockState s) { return 0; }
		@Override public int py(BlockState s) { return s.getValue(PY); }
		@Override public BlockState part(BlockState s, int px, int py) { return s.setValue(PY, py); }
	}

	/** A leaf 2 by 4. */
	public static class Grand extends LargeDoorBlock {
		public static final IntegerProperty PX = IntegerProperty.create("px", 0, 1), PY = IntegerProperty.create("py", 0, 3);
		public Grand(Properties p) { super(p, 2, 4, false); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HINGE, OPEN, PX, PY); }
		@Override public int px(BlockState s) { return s.getValue(PX); }
		@Override public int py(BlockState s) { return s.getValue(PY); }
		@Override public BlockState part(BlockState s, int px, int py) { return s.setValue(PX, px).setValue(PY, py); }
	}

	/** A leaf 5 by 7 that swings slowly. */
	public static class Colossal extends LargeDoorBlock {
		public static final IntegerProperty PX = IntegerProperty.create("px", 0, 4), PY = IntegerProperty.create("py", 0, 6);
		public Colossal(Properties p) { super(p, 5, 7, true); }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HINGE, OPEN, PX, PY); }
		@Override public int px(BlockState s) { return s.getValue(PX); }
		@Override public int py(BlockState s) { return s.getValue(PY); }
		@Override public BlockState part(BlockState s, int px, int py) { return s.setValue(PX, px).setValue(PY, py); }
	}

	/* ------------------------------------------------------------------ where the parts stand */

	/** The side the hinge is on. */
	public static Direction hingeSide(Direction facing, DoorHingeSide hinge) { return hinge == DoorHingeSide.LEFT ? facing.getCounterClockWise() : facing.getClockWise(); }

	/** The hinge foot of the leaf a part belongs to. */
	public BlockPos base(BlockPos at, BlockState s) {
		Direction f = s.getValue(FACING), hs = hingeSide(f, s.getValue(HINGE));
		int px = px(s), py = py(s);
		return s.getValue(OPEN) ? at.relative(f, -px).below(py) : at.relative(hs, px).below(py);
	}

	/** Where part (px, py) of a leaf stands, closed or open. */
	public static BlockPos at(BlockPos base, Direction f, DoorHingeSide hinge, boolean open, int px, int py) {
		return open ? base.relative(f, px).above(py) : base.relative(hingeSide(f, hinge), -px).above(py);
	}

	/** Every part of a leaf as a state, by place. */
	public Map<BlockPos, BlockState> leaf(BlockPos base, BlockState like, boolean open) {
		Map<BlockPos, BlockState> m = new java.util.LinkedHashMap<>();
		Direction f = like.getValue(FACING);
		DoorHingeSide hg = like.getValue(HINGE);
		for (int py = 0; py < h; py++) for (int px = 0; px < w; px++) m.put(at(base, f, hg, open, px, py), part(like.setValue(OPEN, open), px, py));
		return m;
	}

	/* ------------------------------------------------------------------ shape, as vanilla's door */

	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
		Direction.NORTH, Block.box(0, 0, 13, 16, 16, 16), Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 3),
		Direction.EAST, Block.box(0, 0, 0, 3, 16, 16), Direction.WEST, Block.box(13, 0, 0, 16, 16, 16));

	@Override
	protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		Direction f = s.getValue(FACING);
		Direction key = s.getValue(OPEN) ? (s.getValue(HINGE) == DoorHingeSide.RIGHT ? f.getCounterClockWise() : f.getClockWise()) : f;
		return SHAPES.get(key);
	}

	@Override
	protected boolean isPathfindable(BlockState s, PathComputationType type) { return type == PathComputationType.LAND && s.getValue(OPEN); }

	@Override
	protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }

	@Override
	protected BlockState mirror(BlockState s, Mirror m) { return m == Mirror.NONE ? s : s.rotate(m.getRotation(s.getValue(FACING))).cycle(HINGE); }

	/* ------------------------------------------------------------------ placing and breaking */

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		Level lv = ctx.getLevel();
		BlockPos at = ctx.getClickedPos();
		Direction f = ctx.getHorizontalDirection();
		if (at.getY() + h - 1 >= lv.getMaxY()) return null;
		// against the tip of a leaf of this kind: the opposite hinge, so the two make a double door
		DoorHingeSide hinge = DoorHingeSide.LEFT;
		int px = 0;
		for (DoorHingeSide other : DoorHingeSide.values()) {
			Direction away = hingeSide(f, other).getOpposite();   // the way the other leaf runs from its hinge
			BlockState n = lv.getBlockState(at.relative(away.getOpposite()));
			if (n.is(this) && n.getValue(FACING) == f && n.getValue(HINGE) == other && !n.getValue(OPEN) && px(n) == w - 1 && py(n) == 0) {
				hinge = other == DoorHingeSide.LEFT ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT;
				px = w - 1;
				break;
			}
		}
		BlockState s = part(defaultBlockState().setValue(FACING, f).setValue(HINGE, hinge).setValue(OPEN, false), px, 0);
		BlockPos base = base(at, s);
		for (BlockPos q : leaf(base, s, false).keySet()) if (!q.equals(at) && !lv.getBlockState(q).canBeReplaced(ctx)) return null;
		return s;
	}

	@Override
	public void setPlacedBy(Level lv, BlockPos at, BlockState s, LivingEntity by, ItemStack stack) {
		if (lv.isClientSide()) return;
		MOVING = true;
		try { leaf(base(at, s), s, false).forEach((q, st) -> { if (!q.equals(at)) lv.setBlock(q, st, 3); }); }
		finally { MOVING = false; }
	}

	/** Parts are being moved or set by this class: their removal takes nothing else with it. */
	static boolean MOVING;

	@Override
	public BlockState playerWillDestroy(Level lv, BlockPos at, BlockState s, Player p) {
		// the leaf drops once, from its hinge foot (the loot table); a part broken elsewhere drops it here
		if (!lv.isClientSide() && !p.isCreative() && (px(s) != 0 || py(s) != 0) && !slow) Block.popResource(lv, at, new ItemStack(this));
		return super.playerWillDestroy(lv, at, s, p);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel lv, BlockPos at, boolean moved) {
		super.affectNeighborsAfterRemoval(s, lv, at, moved);
		if (MOVING) return;
		MOVING = true;
		// both stands, since a colossal leaf half way through its swing has parts of each; only parts of this leaf (same hinge foot)
		BlockPos base = base(at, s);
		SWINGING.remove(base.asLong());
		try {
			for (boolean open : new boolean[]{false, true}) for (BlockPos q : leaf(base, s, open).keySet()) {
				BlockState t = lv.getBlockState(q);
				if (!q.equals(at) && t.is(this) && t.getValue(FACING) == s.getValue(FACING) && t.getValue(HINGE) == s.getValue(HINGE) && base(q, t).equals(base))
					lv.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
			}
		}
		finally { MOVING = false; }
	}

	/* ------------------------------------------------------------------ opening and closing */

	@Override
	protected InteractionResult useWithoutItem(BlockState s, Level lv, BlockPos at, Player p, BlockHitResult hit) {
		if (!(lv instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
		toggle(sl, at, s);
		return InteractionResult.SUCCESS;
	}

	/** Open or close the leaf a part belongs to, and its partner. False when something stands in the way. */
	public boolean toggle(ServerLevel lv, BlockPos at, BlockState s) {
		BlockPos base = base(at, s);
		boolean open = !s.getValue(OPEN);
		List<BlockPos> bases = new ArrayList<>(List.of(base));
		BlockPos mate = partner(lv, base, s);
		if (mate != null) bases.add(mate);
		for (BlockPos b : bases) if (SWINGING.containsKey(b.asLong())) return false;
		// the ground a leaf swings into must be clear
		for (BlockPos b : bases) {
			BlockState bs = lv.getBlockState(b);
			for (BlockPos q : leaf(b, bs, open).keySet()) { BlockState t = lv.getBlockState(q); if (!t.is(this) && !t.canBeReplaced()) return false; }
		}
		post(lv, base, s);   // 2.4.45: a pair a block apart gets its post
		for (BlockPos b : bases) {
			BlockState bs = lv.getBlockState(b);
			if (slow) {
				SWINGING.put(b.asLong(), new Swing(lv, b, bs, open));
				lv.playSound(null, b, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.5f, 0.45f);
			} else {
				move(lv, b, bs, open, -1);
			}
		}
		if (!slow) lv.playSound(null, base, open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, w > 1 ? 0.8f : 0.9f);
		return true;
	}

	/** The hinge foot of the leaf paired with this one (opposite hinge, tips meeting or one block apart), or null. */
	public BlockPos partner(Level lv, BlockPos base, BlockState s) {
		Direction f = s.getValue(FACING), away = hingeSide(f, s.getValue(HINGE)).getOpposite();
		for (int gap = 0; gap <= 1; gap++) {
			BlockPos b = base.relative(away, 2 * w - 1 + gap);
			BlockState o = lv.getBlockState(b);
			if (o.is(this) && o.getValue(FACING) == f && o.getValue(HINGE) != s.getValue(HINGE) && o.getValue(OPEN) == s.getValue(OPEN) && px(o) == 0 && py(o) == 0) return b;
		}
		return null;
	}

	/** Move a leaf's parts to the other state: every column (col -1), or one column. */
	void move(ServerLevel lv, BlockPos base, BlockState like, boolean open, int col) {
		Direction f = like.getValue(FACING);
		DoorHingeSide hg = like.getValue(HINGE);
		MOVING = true;
		try {
			for (int px = 0; px < w; px++) {
				if (col >= 0 && px != col) continue;
				for (int py = 0; py < h; py++) {
					BlockPos from = at(base, f, hg, !open, px, py), to = at(base, f, hg, open, px, py);
					BlockState st = part(like.setValue(OPEN, open), px, py);
					if (!from.equals(to) && lv.getBlockState(from).is(this)) lv.setBlock(from, Blocks.AIR.defaultBlockState(), 3);
					lv.setBlock(to, st, 3);
				}
			}
		} finally { MOVING = false; }
	}

	/* ------------------------------------------------------------------ the colossal gates' slow swing */

	/** Stand the leaf at a slant, angle th from shut (0) to open (pi/2), its hinge column kept where it is. */
	void tilt(Swing sw, double th) {
		ServerLevel lv = sw.lv();
		BlockState like = sw.like();
		Direction f = like.getValue(FACING), run = hingeSide(f, like.getValue(HINGE)).getOpposite();
		MOVING = true;
		try {
			List<BlockPos> was = sw.held().isEmpty() ? new ArrayList<>(leaf(sw.base(), like, !sw.open()).keySet()) : new ArrayList<>(sw.held());
			sw.held().clear();
			for (BlockPos q : was) if (q.getX() != sw.base().getX() || q.getZ() != sw.base().getZ()) if (lv.getBlockState(q).is(this)) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
			for (int px = 1; px < w; px++) {
				BlockPos foot = sw.base().relative(run, (int) Math.round(px * Math.cos(th))).relative(f, (int) Math.round(px * Math.sin(th)));
				if (foot.getX() == sw.base().getX() && foot.getZ() == sw.base().getZ() || sw.held().contains(foot)) continue;
				for (int py = 0; py < h; py++) {
					BlockPos q = foot.above(py);
					if (!lv.getBlockState(q).isAir()) continue;
					lv.setBlock(q, part(like.setValue(OPEN, th >= Math.PI / 4), px, py), 3);
					sw.held().add(q);
				}
			}
		} finally { MOVING = false; }
	}

	/** The leaf comes to rest: its slanted parts taken up, every part where it belongs. */
	void rest(Swing sw) {
		MOVING = true;
		try { for (BlockPos q : sw.held()) if (sw.lv().getBlockState(q).is(this)) sw.lv().setBlock(q, Blocks.AIR.defaultBlockState(), 3); }
		finally { MOVING = false; }
		sw.held().clear();
		move(sw.lv(), sw.base(), sw.like(), sw.open(), -1);
	}

	/* ------------------------------------------------------------------ a post between a pair a block apart (2.4.45) */

	/** The column between this leaf's tip and a partner a block apart. */
	BlockPos middle(BlockPos base, BlockState s) { return base.relative(hingeSide(s.getValue(FACING), s.getValue(HINGE)).getOpposite(), w); }

	/**
	 * The main gates and the hall doors hang their pair a block apart in a way one wider than the pair (Daniel: the
	 * gap shows when they are shut). A post stands in that middle column, as high as the leaves, in the stone of the
	 * wall beside the hinge: drawn with new sects, and set the first time an older pair is opened or shut.
	 */
	void post(ServerLevel lv, BlockPos base, BlockState s) {
		if (!s.is(this)) return;
		BlockPos mate = partner(lv, base, s);
		if (mate == null || mate.distManhattan(base) != 2 * w) return;
		BlockPos m = middle(base, s);
		BlockState stone = postStone(lv, base.relative(hingeSide(s.getValue(FACING), s.getValue(HINGE))));
		for (int py = 0; py < h; py++) if (lv.getBlockState(m.above(py)).isAir()) lv.setBlock(m.above(py), stone, 3);
	}

	/** The wall's own stone beside a hinge, or stone bricks. */
	static BlockState postStone(BlockGetter lv, BlockPos wall) {
		for (int py = 1; py < 4; py++) {
			BlockState t = lv.getBlockState(wall.above(py));
			if (!t.isAir() && t.isCollisionShapeFullBlock(lv, wall.above(py)) && !(t.getBlock() instanceof LargeDoorBlock)) return t;
		}
		return Blocks.STONE_BRICKS.defaultBlockState();
	}


	/**
	 * A colossal leaf on the move (2.4.45, Daniel: it used to build itself a column at a time from the wall to the
	 * middle): the whole leaf turns on its hinge, standing at a slant for {@link #ARC} - 1 frames {@link #STEP} ticks
	 * apart before it comes to rest. held: the cells it stands in while slanted.
	 */
	record Swing(ServerLevel lv, BlockPos base, BlockState like, boolean open, int[] next, List<BlockPos> held) {
		Swing(ServerLevel lv, BlockPos base, BlockState like, boolean open) { this(lv, base, like, open, new int[]{0, 0}, new ArrayList<>()); }
	}

	static final int STEP = 10, ARC = 5;
	static final Map<Long, Swing> SWINGING = new java.util.HashMap<>();

	/** The server stops: every leaf on the move comes to rest first, so no slanted parts are saved. */
	public static void clear() {
		for (Swing sw : SWINGING.values()) if (sw.like().getBlock() instanceof LargeDoorBlock d && sw.lv().isLoaded(sw.base())) d.rest(sw);
		SWINGING.clear();
	}

	/** Whether a leaf is still swinging (the tests). */
	public static boolean swinging() { return !SWINGING.isEmpty(); }

	public static void tick(MinecraftServer server) {
		if (SWINGING.isEmpty()) return;
		for (var it = SWINGING.values().iterator(); it.hasNext(); ) {
			Swing sw = it.next();
			if (++sw.next()[1] % STEP != 1) continue;
			if (!(sw.like().getBlock() instanceof LargeDoorBlock d) || !sw.lv().isLoaded(sw.base()) || !sw.lv().getBlockState(sw.base()).is(d)) { it.remove(); continue; }
			int k = sw.next()[0]++;
			if (k < ARC - 1) {
				double f = (k + 1) / (double) ARC;
				d.tilt(sw, (sw.open() ? f : 1 - f) * Math.PI / 2);
				if (k % 2 == 0) sw.lv().playSound(null, sw.base(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.2f, 0.4f + 0.05f * k);
			} else {
				d.rest(sw);
				it.remove();
				sw.lv().playSound(null, sw.base(), sw.open() ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.5f, 0.5f);
			}
		}
	}
}
