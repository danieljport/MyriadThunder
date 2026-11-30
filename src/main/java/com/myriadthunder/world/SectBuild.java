package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Who may build in a sect (2.4.11, Daniel 2026-11-13): nobody below elder, except an inner disciple inside their own
 * room and a core disciple inside their own house; an elder anywhere but on the buildings' structure; a grand elder,
 * the leader and an ancestor anything. Structure is what the plan drew as a building or the sect's walls (walls,
 * roofs, floors, frames, doors, windows); furniture, and anything a player placed, is not.
 */
public final class SectBuild {
	private SectBuild() {}

	static final String P = Lang.NS;

	/** May this player break the block here? (Everything outside a sect is theirs to break.) */
	public static boolean mayBreak(ServerPlayer p, BlockPos pos) {
		String why = why(p, pos, true);
		if (why == null) return true;
		SectLife.bar(p, Lang.plain(why), ChatFormatting.LIGHT_PURPLE);
		return false;
	}

	/** null if the player may break (or place into) this cell; else what the sect says. */
	public static String why(ServerPlayer p, BlockPos pos, boolean breaking) {
		WorldData wd = WorldData.peek();
		if (wd == null || !People.overworld(p) || p.isCreative()) return null;
		WorldData.Site s = SectLife.root(wd, wd.siteAt(pos.getX(), pos.getZ()));
		if (s == null || !s.kind.equals("sect")) return null;
		Cultivator c = ServerLogic.get(p);
		boolean member = s.sect.equals(c.sect);
		// a cultivator far beyond everyone in the sect is not stopped by its array (as before 2.4.11)
		if (!member && c.created && Rules.derive(c).tau >= SectLife.strongest(s) + 1) return null;
		if (!member) return Lang.dk(P + "build.array", "The sect's formation guards its stones.");
		if (c.rank >= Data.RANK_GRAND) return null;   // grand elder, leader, ancestor
		Boolean structure = structure(s, pos, breaking);
		if (structure == null) return Lang.dk(P + "build.fetching", "The sect's records are being fetched. Try again in a moment.");
		if (structure) return Lang.dk(P + "build.structure", "Only a grand elder or the sect leader may change the sect's buildings.");
		if (c.rank >= Data.RANK_ELDER) return null;
		WorldData.Claim cl = Residence.of(wd, p.getUUID());
		if (c.rank >= Data.RANK_INNER && cl != null && cl.site.equals(s.id) && !Residence.stale(cl, c) && inside(cl, pos)) return null;
		return c.rank >= Data.RANK_INNER ? Lang.dk(P + "build.own", "You may build only inside your own room or house.")
			: Lang.dk(P + "build.rank", "Only an elder may alter the sect's grounds.");
	}

	static boolean inside(WorldData.Claim cl, BlockPos pos) {
		for (int[] b : cl.box) if (pos.getX() >= b[0] && pos.getY() >= b[1] && pos.getZ() >= b[2] && pos.getX() <= b[3] && pos.getY() <= b[4] && pos.getZ() <= b[5]) return true;
		return false;
	}

	/** Is any claimed room or house here? (The engine never writes into one once it is built.) */
	public static boolean claimedAt(int x, int y, int z) {
		WorldData d = WorldData.peek();
		if (d == null || d.claims == null) return false;
		for (WorldData.Claim c : d.claims) for (int[] b : c.box) if (x >= b[0] && y >= b[1] && z >= b[2] && x <= b[3] && y <= b[4] && z <= b[5]) return true;
		return false;
	}

	/* ------------------------------------------------------------------ placing */

	/** Placing a block, pouring a bucket or lighting a fire in a sect: the same rule as breaking, at the cell it lands in. */
	public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
		InteractionResult tend = SectResources.useBlock(player, level, hand, hit);   // 2.4.15: tending the fields
		if (tend != InteractionResult.PASS) return tend;
		ItemStack st = player.getItemInHand(hand);
		boolean builds = st.getItem() instanceof BlockItem || st.getItem() instanceof BucketItem || st.getItem() instanceof FlintAndSteelItem || st.getItem() instanceof FireChargeItem;
		if (!builds) return InteractionResult.PASS;
		BlockState on = level.getBlockState(hit.getBlockPos());
		// a door, a chest, a mat or a table is used, not built on, unless the player sneaks
		if (!player.isShiftKeyDown() && (furniture(on) || on.getBlock() instanceof DoorBlock || on.getBlock() instanceof TrapDoorBlock || on.getBlock() instanceof FenceGateBlock)) return InteractionResult.PASS;
		BlockPos at = on.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
		String why = why(p, at, false);
		if (why == null) return InteractionResult.PASS;
		SectLife.bar(p, Lang.plain(why), ChatFormatting.LIGHT_PURPLE);
		p.containerMenu.sendAllDataToRemote();   // the client had already taken the block from the stack (Fable, handoff 14)
		return InteractionResult.FAIL;
	}

	/* ------------------------------------------------------------------ structure */

	/** A plan's structure: the boxes of its buildings and the columns of its walls, in world coordinates. */
	record Shape(List<int[]> boxes, LongOpenHashSet walls) {}

	private static final Map<String, Shape> SHAPES = new HashMap<>();
	private static final Map<String, Blueprint> SHAPES_OF = new HashMap<>();

	public static void clear() { SHAPES.clear(); SHAPES_OF.clear(); }

	static Shape shape(WorldData.Site s, Blueprint b) {
		if (SHAPES_OF.get(s.id) == b) return SHAPES.get(s.id);
		List<int[]> boxes = new ArrayList<>();
		for (BlueprintStyle.Building bd : b.buildings) {
			int ov = 3;   // the roof's eaves
			boxes.add(new int[]{b.ox + bd.ax - ov, b.oy + bd.y - 1, b.oz + bd.az - ov, b.ox + bd.bx + ov, b.oy + Math.max(bd.top, bd.beam) + 2, b.oz + bd.bz + ov});
		}
		LongOpenHashSet walls = new LongOpenHashSet();
		BlueprintPlot plot = Sites.plotted(s) ? BlueprintSect.plotSoon(s) : null;
		if (plot != null) for (int[] w : plot.wallCells()) {
			int[] q = BlueprintSect.world(s, w[0], w[1]);
			walls.add(BlockPos.asLong(q[0], 0, q[1]));
		}
		Shape sh = new Shape(boxes, walls);
		SHAPES.put(s.id, sh); SHAPES_OF.put(s.id, b);
		return sh;
	}

	/**
	 * Is the cell part of the sect's structure? null while the plan is not at hand. Breaking: the plan's block here is
	 * structure if it is not furniture and stands in a building or a wall (a generation 2 plan, which keeps no list of
	 * its buildings: any planned block that is not furniture, ground or a plant). Placing: only a cell the plan holds
	 * a structural block in (a gap in a wall, a hole in a roof) is refused.
	 */
	public static Boolean structure(WorldData.Site s, BlockPos pos, boolean breaking) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return null;
		BlockState st = b.get(pos.getX() - b.ox, pos.getY() - b.oy, pos.getZ() - b.oz);
		if (st == null || st.isAir() || furniture(st)) return false;
		if (b.v < 3 || b.buildings.isEmpty()) return !ground(st);
		Shape sh = shape(s, b);
		if (sh.walls.contains(BlockPos.asLong(pos.getX(), 0, pos.getZ()))) return true;
		for (int[] x : sh.boxes) if (pos.getX() >= x[0] && pos.getY() >= x[1] && pos.getZ() >= x[2] && pos.getX() <= x[3] && pos.getY() <= x[4] && pos.getZ() <= x[5]) return true;
		return false;
	}

	/**
	 * For the tests: a cell of each kind in a site's plan, or null while the plan is not at hand. 0: structure (a
	 * building's corner post, one block up), 1: open ground (a footpath of the outer court, at its paving).
	 */
	public static BlockPos sample(WorldData.Site s, int kind) {
		Blueprint b = Sites.planSoon(s);
		if (b == null) return null;
		if (kind == 0) {
			for (BlueprintStyle.Building bd : b.buildings) {
				BlockPos q = new BlockPos(b.ox + bd.ax, b.oy + bd.y + 1, b.oz + bd.az);
				if (Boolean.TRUE.equals(structure(s, q, true))) return q;
			}
			return null;
		}
		BlueprintPlot plot = Sites.plotted(s) ? BlueprintSect.plotSoon(s) : null;
		if (plot == null) return null;
		for (int[] c : plot.pathCells(0)) {
			int[] w = BlueprintSect.world(s, c[0], c[1]);
			int y = b.topY(w[0] - b.ox, w[1] - b.oz, 400 - b.oy, -64 - b.oy);
			if (y == Integer.MIN_VALUE) continue;
			BlockPos q = new BlockPos(w[0], b.oy + y, w[1]);
			if (Boolean.FALSE.equals(structure(s, q, true))) return q;
		}
		return null;
	}

	/** Furniture: what a room holds rather than what it is made of. Open to an owner, and to an elder anywhere. */
	public static boolean furniture(BlockState st) {
		Block b = st.getBlock();
		if (b instanceof EntityBlock || b instanceof BedBlock) return true;    // chests, barrels, beds, banners, lecterns, furnaces, brewing stands, signs, campfires, pots
		if (b instanceof CarpetBlock || b instanceof FlowerPotBlock || b instanceof LanternBlock || b instanceof CandleBlock || b instanceof TorchBlock
			|| b instanceof AbstractCauldronBlock || b instanceof AnvilBlock || b instanceof FlowerBlock || b instanceof CraftingTableBlock || b instanceof BellBlock
			|| b instanceof ComposterBlock || b instanceof GrindstoneBlock || b instanceof StonecutterBlock || b instanceof LoomBlock || b instanceof ButtonBlock || b instanceof LeverBlock) return true;
		if (b == Blocks.BOOKSHELF) return true;
		if (Wares.matGrade(st) >= 0 || Wares.crystalGrade(st) >= 0 || b == Wares.BATH || b == Wares.FORMATION || Wares.STATION.containsValue(b)) return true;
		return b instanceof com.myriadthunder.block.WallBannerBlock || b instanceof com.myriadthunder.block.DiningTableBlock || b instanceof com.myriadthunder.block.NoticeBoardBlock || b == V6Wares.FESTIVAL_LANTERN || b == V6Wares.FESTIVAL_BANNER || b == V6Wares.WAR_BANNER || b == V6Wares.TRUCE_BANNER;
	}

	/** Ground and plants: the open land of a generation 2 plan, which an elder may dig and plant. */
	static boolean ground(BlockState st) {
		Block b = st.getBlock();
		return b == Blocks.DIRT || b == Blocks.GRASS_BLOCK || b == Blocks.COARSE_DIRT || b == Blocks.PODZOL || b == Blocks.SAND || b == Blocks.GRAVEL || b == Blocks.STONE
			|| b == Blocks.MUD || b == Blocks.FARMLAND || b == Blocks.DIRT_PATH || b instanceof LeavesBlock || b instanceof BushBlock || b instanceof SaplingBlock;
	}
}
