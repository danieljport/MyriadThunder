package com.myriadthunder.test;

import com.myriadthunder.V6Wares;
import com.myriadthunder.block.LargeDoorBlock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 2.4.28 (MT_TEST=bigdoors): the large doors' behaviour. A grand leaf placed by hand stands up whole; a second set
 * against its tip takes the other hinge and makes a double door; one click opens both leaves (and closes them); a
 * block in the swing stops it; breaking any part takes the whole leaf and drops it once. A colossal pair swings
 * slowly, column by column, and ends fully open. A tall door stands three high.
 */
final class LargeDoorsTour {
	private LargeDoorsTour() {}

	static void say(String f, Object... a) { System.out.println("[bigdoors] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 200;

	/** Place a door item as a player looking north would, clicking the top of the floor block under {@code at}. */
	static boolean place(ServerPlayer p, String id, BlockPos at) {
		Item it = V6Wares.LARGE_DOOR_ITEM.get(id);
		p.setYRot(180);
		p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(it));
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false);
		return ((BlockItem) it).place(new BlockPlaceContext(new UseOnContext(p, InteractionHand.MAIN_HAND, hit))).consumesAction();
	}

	/** How many blocks of this door stand in the box. */
	static int count(ServerLevel lv, Block b, BlockPos a, BlockPos z) {
		int n = 0;
		for (BlockPos q : BlockPos.betweenClosed(a, z)) if (lv.getBlockState(q).is(b)) n++;
		return n;
	}

	static boolean all(ServerLevel lv, Block b, boolean open, int x0, int x1, int y0, int y1, int z0, int z1) {
		for (BlockPos q : BlockPos.betweenClosed(new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1))) {
			BlockState s = lv.getBlockState(q);
			if (!s.is(b) || s.getValue(LargeDoorBlock.OPEN) != open) return false;
		}
		return true;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			ctx.setScreen(() -> null);
			java.util.List<String> fails = new java.util.ArrayList<>();
			Block grand = V6Wares.LARGE_DOOR.get("grand_door_cherry"), gate = V6Wares.LARGE_DOOR.get("colossal_gate_bronze"), tall = V6Wares.LARGE_DOOR.get("tall_door_spruce");
			String r1 = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				ServerPlayer p = ClientTests.player(s);
				for (int x = -10; x <= 40; x++) for (int z = -15; z <= 10; z++) { lv.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState(), 2); for (int y = Y; y <= Y + 9; y++) lv.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2); }
				p.teleportTo(0.5, Y, 8.5);
				p.setGameMode(GameType.CREATIVE);
				StringBuilder f = new StringBuilder();
				// a grand leaf, then its mate against its tip
				if (!place(p, "grand_door_cherry", new BlockPos(0, Y, 0))) f.append("the first grand leaf was not placed; ");
				int n1 = count(lv, grand, new BlockPos(-3, Y, -3), new BlockPos(6, Y + 5, 3));
				if (!place(p, "grand_door_cherry", new BlockPos(2, Y, 0))) f.append("the second grand leaf was not placed; ");
				BlockState mate = lv.getBlockState(new BlockPos(3, Y, 0));
				int n2 = count(lv, grand, new BlockPos(-3, Y, -3), new BlockPos(6, Y + 5, 3));
				say("grand: %d parts after one leaf, %d after two; the mate's hinge foot %s", n1, n2, mate);
				if (n1 != 8 || n2 != 16) f.append("a grand leaf is eight parts; ");
				if (!all(lv, grand, false, 0, 3, Y, Y + 3, 0, 0)) f.append("the double door does not fill x 0 to 3, four high; ");
				if (!mate.is(grand) || mate.getValue(LargeDoorBlock.HINGE) == lv.getBlockState(new BlockPos(0, Y, 0)).getValue(LargeDoorBlock.HINGE)) f.append("the second leaf did not take the other hinge; ");
				// open both by clicking the left leaf
				LargeDoorBlock d = (LargeDoorBlock) grand;
				BlockPos click = new BlockPos(1, Y + 2, 0);
				if (!d.toggle(lv, click, lv.getBlockState(click))) f.append("the double door would not open; ");
				boolean open = all(lv, grand, true, 0, 0, Y, Y + 3, -1, 0) && all(lv, grand, true, 3, 3, Y, Y + 3, -1, 0)
					&& lv.getBlockState(new BlockPos(1, Y, 0)).isAir() && lv.getBlockState(new BlockPos(2, Y + 3, 0)).isAir();
				say("grand opened: leaves swung back along the walls %s", open);
				if (!open) f.append("open, each leaf stands two deep from its hinge and the doorway is clear; ");
				// close from the right leaf
				click = new BlockPos(3, Y + 1, -1);
				if (!d.toggle(lv, click, lv.getBlockState(click))) f.append("the double door would not close; ");
				if (!all(lv, grand, false, 0, 3, Y, Y + 3, 0, 0) || count(lv, grand, new BlockPos(-3, Y, -3), new BlockPos(6, Y + 5, -1)) != 0) f.append("closing put the leaves back; ");
				// a block where the leaf swings stops it
				lv.setBlock(new BlockPos(0, Y + 1, -1), Blocks.STONE.defaultBlockState(), 3);
				click = new BlockPos(0, Y, 0);
				boolean moved = d.toggle(lv, click, lv.getBlockState(click));
				say("with a stone in the swing, it moved: %s", moved);
				if (moved || !all(lv, grand, false, 0, 3, Y, Y + 3, 0, 0)) f.append("a block in the swing stops the door; ");
				lv.setBlock(new BlockPos(0, Y + 1, -1), Blocks.AIR.defaultBlockState(), 3);
				// breaking: a part high on the left leaf (survival) and the right leaf's hinge foot
				p.setGameMode(GameType.SURVIVAL);
				p.gameMode.destroyBlock(new BlockPos(1, Y + 2, 0));
				int left = count(lv, grand, new BlockPos(0, Y, 0), new BlockPos(1, Y + 3, 0)), right = count(lv, grand, new BlockPos(2, Y, 0), new BlockPos(3, Y + 3, 0));
				p.gameMode.destroyBlock(new BlockPos(3, Y, 0));
				int rightAfter = count(lv, grand, new BlockPos(2, Y, 0), new BlockPos(3, Y + 3, 0));
				Item gi = V6Wares.LARGE_DOOR_ITEM.get("grand_door_cherry");
				int drops = lv.getEntitiesOfClass(ItemEntity.class, new AABB(-5, Y - 2, -5, 8, Y + 8, 5), e -> e.getItem().is(gi)).stream().mapToInt(e -> e.getItem().getCount()).sum();
				say("broken: left leaf %d parts left, right leaf %d then %d; %d leaves dropped", left, right, rightAfter, drops);
				if (left != 0 || right != 8 || rightAfter != 0) f.append("breaking a part takes its whole leaf and only it; ");
				if (drops != 2) f.append("each leaf drops once (" + drops + " dropped); ");
				p.setGameMode(GameType.CREATIVE);
				// a tall door
				if (!place(p, "tall_door_spruce", new BlockPos(30, Y, 0))) f.append("the tall door was not placed; ");
				int tn = count(lv, tall, new BlockPos(28, Y, -2), new BlockPos(32, Y + 4, 2));
				LargeDoorBlock td = (LargeDoorBlock) tall;
				td.toggle(lv, new BlockPos(30, Y + 2, 0), lv.getBlockState(new BlockPos(30, Y + 2, 0)));
				boolean topen = all(lv, tall, true, 30, 30, Y, Y + 2, 0, 0);
				say("tall: %d parts, opens in place %s", tn, topen);
				if (tn != 3 || !topen) f.append("a tall door is three high and opens on its hinge; ");
				// a colossal pair, with a block's gap between the tips (the main gate's middle)
				if (!place(p, "colossal_gate_bronze", new BlockPos(10, Y, 0))) f.append("the first gate leaf was not placed; ");
				// the second leaf is placed against nothing (a gap of one): set it by hand as the plans do
				for (BlockPos q : BlockPos.betweenClosed(new BlockPos(15, Y, -6), new BlockPos(22, Y + 8, 2))) lv.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
				LargeDoorBlock g = (LargeDoorBlock) gate;
				BlockState rightLeaf = gate.defaultBlockState().setValue(LargeDoorBlock.FACING, Direction.NORTH).setValue(LargeDoorBlock.HINGE, net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT);
				g.leaf(new BlockPos(20, Y, 0), rightLeaf, false).forEach((q, st) -> lv.setBlock(q, st, 2));
				int gn = count(lv, gate, new BlockPos(8, Y, -1), new BlockPos(22, Y + 7, 1));
				say("colossal: %d parts in the pair, gap at x 15 %s", gn, lv.getBlockState(new BlockPos(15, Y, 0)).isAir());
				if (gn != 70 || !all(lv, gate, false, 10, 14, Y, Y + 6, 0, 0) || !all(lv, gate, false, 16, 20, Y, Y + 6, 0, 0)) f.append("a colossal pair is two leaves of five by seven; ");
				if (!g.toggle(lv, new BlockPos(12, Y + 3, 0), lv.getBlockState(new BlockPos(12, Y + 3, 0)))) f.append("the gate would not open; ");
				if (!LargeDoorBlock.swinging()) f.append("the gate swings slowly; ");
				// 2.4.45: a pair a block apart gets a post in the middle, as high as the leaves (Daniel)
				boolean post = true;
				for (int y = Y; y < Y + 7; y++) post &= lv.getBlockState(new BlockPos(15, y, 0)).is(Blocks.STONE_BRICKS);
				say("the post between the leaves: %s", post);
				if (!post) f.append("a post stands between the gate's leaves; ");
				return f.toString();
			});
			if (!r1.isEmpty()) fails.add(r1);
			ctx.waitTicks(22);
			String mid = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				// 2.4.45: the leaf turns whole on its hinge (it used to build itself a column at a time from the wall in)
				int slant = count(lv, gate, new BlockPos(11, Y, -4), new BlockPos(14, Y, -1)) + count(lv, gate, new BlockPos(16, Y, -4), new BlockPos(19, Y, -1));
				int across = count(lv, gate, new BlockPos(11, Y, 0), new BlockPos(14, Y, 0)) + count(lv, gate, new BlockPos(16, Y, 0), new BlockPos(19, Y, 0));
				say("half way: %d foot parts at a slant, %d still across the opening, swinging %s", slant, across, LargeDoorBlock.swinging());
				return slant >= 4 && across == 0 && LargeDoorBlock.swinging() ? "" : "half way through, the gate stands at a slant; ";
			});
			if (!mid.isEmpty()) fails.add(mid);
			ctx.waitTicks(60);
			String end = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				boolean open = !LargeDoorBlock.swinging() && all(lv, gate, true, 10, 10, Y, Y + 6, -4, 0) && all(lv, gate, true, 20, 20, Y, Y + 6, -4, 0)
					&& count(lv, gate, new BlockPos(11, Y, 0), new BlockPos(19, Y + 6, 0)) == 0;
				say("colossal fully open: %s", open);
				if (!open) return "the gate ends fully open, the opening clear; ";
				LargeDoorBlock g = (LargeDoorBlock) gate;
				g.toggle(lv, new BlockPos(20, Y + 2, -3), lv.getBlockState(new BlockPos(20, Y + 2, -3)));
				return "";
			});
			if (!end.isEmpty()) fails.add(end);
			ctx.waitTicks(70);
			String shut = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				boolean ok = !LargeDoorBlock.swinging() && all(lv, gate, false, 10, 14, Y, Y + 6, 0, 0) && all(lv, gate, false, 16, 20, Y, Y + 6, 0, 0);
				say("colossal closed again: %s", ok);
				return ok ? "" : "the gate closes again; ";
			});
			if (!shut.isEmpty()) fails.add(shut);
			server.runCommand("tp @p 15 " + (Y + 2) + " 10 180 10");
			ctx.waitTicks(40);
			ctx.takeScreenshot("bigdoors-gate-closed");
			if (!fails.isEmpty()) throw new AssertionError("[bigdoors] " + fails);
			say("PASS");
		}
	}
}
