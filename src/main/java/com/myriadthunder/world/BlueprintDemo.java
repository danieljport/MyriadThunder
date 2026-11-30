package com.myriadthunder.world;

import com.myriadthunder.world.Blueprint.Pal;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintLight.Mode;
import com.myriadthunder.world.BlueprintRoofs.Kind;
import com.myriadthunder.world.BlueprintRoofs.Style;
import com.myriadthunder.world.BlueprintScatter.Density;
import com.myriadthunder.world.BlueprintScatter.Placer;
import com.myriadthunder.world.BlueprintShapes.Skin;
import com.myriadthunder.world.BlueprintTerrain.Edge;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.myriadthunder.world.Blueprint.st;

/**
 * The toolkit's showcase: two places that use every shape once, to look at and to copy from. They are sited only
 * when the game is started with MT_DEMO set (never in a player's world), and the benchmark builds them to prove
 * the guarantees: a second draw changes nothing, no fluid moves, and the dry places stay dry.
 *
 * "demo": on land, 177 blocks square. "demo_sea": a dry dome on the sea bed with a palace hall inside.
 * "demo_sect": a whole sect on a plot that follows the land (see {@link BlueprintSect}).
 */
public final class BlueprintDemo {
	private BlueprintDemo() {}

	public static final int HALF = 88, SEA_HALF = 44;

	static Blueprint build(WorldData.Site s) { return s.size == 2 ? BlueprintSect.build(s) : s.size == 1 ? sea(s) : land(s); }

	static Blueprint land(WorldData.Site s) {
		// (moss, birch and spruce keep one colour in every biome, so the showcase looks the same wherever it lands)
		Blueprint b = new Blueprint(s.x, s.y, s.z, -HALF, -HALF, HALF, HALF, st(Blocks.MOSS_BLOCK), s.seed);
		Pal look = SectPlan.pal("sword");
		Palette pal = Palette.of(look).with(Role.TRIM, Blocks.QUARTZ_SLAB).with(Role.RIDGE, Blocks.GOLD_BLOCK).with(Role.DECK, Blocks.SPRUCE_SLAB)
			.with(Role.TURF, Blocks.MOSS_BLOCK).with(Role.LOG, Blocks.BIRCH_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.BIRCH_LEAVES));
		Frame f = Frame.of(b, pal);
		Style curved = new Style().finial(st(Blocks.END_ROD));

		// 1. terrain: a crag with banded cliffs, a hall cut into its south face, a flight of steps up it, a tower on top
		int rock = BlueprintTerrain.bands(f, 3, 0);
		BlueprintTerrain.plateau(f, Shape.rect(-80, -80, -32, -44).rough(s.seed, 3, 9), 22, Edge.CLIFF, 0, rock);
		BlueprintTerrain.carve(f, -64, 0, -62, -50, 5, -40, true);
		BlueprintLight.fill(f, -64, 0, -62, -50, 5, -40, Mode.LANTERNS);
		BlueprintIslands.stairs(f, -35, 0, -22, Direction.NORTH, 22, 3, true);
		BlueprintRoofs.tower(f, -56, -66, 21, 3, 5, curved);
		// a waterfall off its east face
		int ex = -40;
		while (f.levelled(ex + 1, -62) && f.gh(ex + 1, -62) == 22) ex++;
		BlueprintFalls.fall(f, ex, 21, -62, Direction.EAST, 3, 22, false, 4, Role.ROCK);

		// 2. solids: crystals, a spire, a giant sword, a bell, a cauldron, a mushroom, a moon gate
		Skin ice = Skin.veined(Skin.gradient(Skin.of(st(Blocks.BLUE_ICE)), Skin.of(st(Blocks.PACKED_ICE)), Skin.of(Mat.mix(Blocks.PACKED_ICE, 2, Blocks.SNOW_BLOCK, 1))), Skin.of(Role.GLOW), 0.12);
		BlueprintShapes.crystal(f, 40, 0, -62, 30, 5, 0.12, 0.05, ice);
		BlueprintShapes.crystal(f, 49, 0, -55, 18, 3.5, -0.2, 0.1, ice);
		BlueprintShapes.crystal(f, 33, 0, -53, 14, 3, 0.15, -0.2, ice);
		BlueprintShapes.spire(f, 68, 0, -70, 36, 7, Skin.banded(Role.ROCK, Role.ROCK_BAND, 5));
		BlueprintShapes.sword(f, 12, 0, -62, 44, 4, 0.1, Skin.of(st(Blocks.IRON_BLOCK)), Skin.of(st(Blocks.QUARTZ_BLOCK)), Skin.of(st(Blocks.POLISHED_BLACKSTONE)), Skin.of(st(Blocks.GOLD_BLOCK)));
		f.fill(55, 0, -34, 55, 14, -34, Role.PILLAR);
		f.fill(69, 0, -34, 69, 14, -34, Role.PILLAR);
		f.fill(54, 15, -34, 70, 15, -34, Role.BEAM);
		BlueprintShapes.bell(f, 62, 5, -34, 8, 4, Skin.of(st(Blocks.GOLD_BLOCK)));
		BlueprintShapes.cauldron(f, 34, 0, -30, 5, Skin.of(st(Blocks.POLISHED_DEEPSLATE)), st(Blocks.LAVA));
		BlueprintShapes.mushroom(f, 76, 0, -46, 16, 8, Skin.of(st(Blocks.MUSHROOM_STEM)), Skin.veined(Skin.of(st(Blocks.RED_MUSHROOM_BLOCK)), Skin.of(st(Blocks.SHROOMLIGHT)), 0.15));
		BlueprintShapes.ring(f, 50, 8, -12, 7, 1.3, Direction.Axis.Z, Skin.of(Role.BASE));

		// 3. a floating island with a hall on it, cloud under it, a winding stair up to it and a rope bridge to an islet
		BlueprintIslands.island(f, Shape.ellipse(0, -8, 20, 15).rough(s.seed + 1, 2.5, 8), 44, 14);
		BlueprintRoofs.with(b, new Style().kind(Kind.HIP_GABLE).finial(st(Blocks.END_ROD)), () -> b.hall(-8, -14, 8, -4, 43, 5, look, Direction.SOUTH, 3, true));
		BlueprintLight.fill(f, -8, 44, -14, 8, 49, -4, Mode.LANTERNS);
		BlueprintIslands.cloud(f, -14, 29, -4, 9, 3.5, 7);
		BlueprintIslands.cloud(f, 12, 26, -14, 8, 3, 6);
		BlueprintIslands.cloud(f, 2, 23, 4, 6, 2.5, 6);
		BlueprintIslands.mist(f, Shape.ellipse(0, -8, 30, 24), 18, 0.22);
		BlueprintIslands.spiral(f, 29, 0, -8, 44, 4, Direction.WEST);
		BlueprintIslands.bridge(f, 26, 44, -8, 18, 44, -8, 3, 0, 0, false);
		BlueprintIslands.island(f, Shape.ellipse(4, 34, 8, 7).rough(s.seed + 2, 1.5, 5), 38, 7);
		BlueprintIslands.bridge(f, 0, 44, 5, 3, 38, 29, 3, 2, 6, false);
		b.tree(5, 38, 36, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);

		// 4. a giant tree with a waterfall from a knot in its trunk
		Frame wood = f.with(pal.copy().with(Role.LOG, Blocks.DARK_OAK_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.SPRUCE_LEAVES)).with(Role.VINE, Blueprint.leaves(Blocks.AZALEA_LEAVES)));
		BlueprintTrees.Tree tree = BlueprintTrees.giant(wood, -48, 0, 44, 44, 4);
		BlueprintFalls.fall(wood, tree.springX, tree.springY, tree.springZ, tree.springOut, 1, tree.springY + 1, false, 3, Role.LOG);

		// 5. a lake with a dome in it, dry inside, entered by its moon pool; and a lava fall off a knoll
		BlueprintTerrain.basin(f, Shape.ellipse(46, 46, 28, 22).rough(s.seed + 3, 2, 7), 0, 6, st(Blocks.WATER));
		Frame glass = f.with(pal.copy().with(Role.GLASS, Mat.mix(Blocks.GLASS, 3, Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE), 1).patches(4)).with(Role.FLOOR, Blocks.PRISMARINE_BRICKS).with(Role.BASE, Blocks.DARK_PRISMARINE));
		BlueprintDome.Dome dome = BlueprintDome.dome(glass, 46, -5, 46, 12, 9, true);
		BlueprintDome.moonPool(dome, Direction.WEST);
		glass.fill(45, -5, 45, 47, -5, 47, Role.BASE);
		glass.set(46, -4, 46, st(Blocks.LODESTONE));
		BlueprintLight.fill(glass, 33, -5, 33, 59, 4, 59, Mode.GLOW);
		BlueprintTerrain.plateau(f, Shape.ellipse(72, 4, 7, 6).rough(s.seed + 4, 1.5, 5), 12, Edge.CLIFF, 0, rock);
		int wx = 72;
		while (f.levelled(wx - 1, 4) && f.gh(wx - 1, 4) == 12) wx--;
		BlueprintFalls.fall(f, wx, 11, 4, Direction.WEST, 1, 12, true, 3, Role.ROCK);

		// 6. roofs: each kind on a small hall, and a tower of five tiers
		Kind[] kinds = {Kind.HIP, Kind.GABLE, Kind.HIP_GABLE, Kind.PYRAMID};
		int[][] at = {{-82, -28, -72, -22}, {-64, -28, -54, -22}, {-84, -8, -68, 2}, {-60, -8, -52, 0}};
		for (int i = 0; i < 4; i++) {
			int[] r = at[i];
			BlueprintRoofs.with(b, new Style().kind(kinds[i]).finial(i == 3 ? st(Blocks.END_ROD) : null), () -> b.hall(r[0], r[1], r[2], r[3], 0, 4, look, Direction.SOUTH, 1, false));
			BlueprintLight.fill(f, r[0], 1, r[1], r[2], 4, r[3], Mode.LANTERNS);
		}
		BlueprintRoofs.tower(f, 40, 6, 0, 5, 6, new Style().upturn(4).finial(st(Blocks.END_ROD)));

		// 7. scatter: flowers in patches, lamps, rocks and a grove on the lawn; and, on a strip of land left wild, lamps and ferns
		Shape lawn = Shape.rect(-HALF, -HALF, HALF, 78);
		BlockState fence = st(look.fence());
		BlueprintScatter.scatter(f, lawn, 1, Density.patches(s.seed + 5, 11).times(Density.flat(0.22)), 6, Placer.herb(Mat.mix(Blocks.SHORT_GRASS, 6, Blocks.FERN, 2, Blocks.AZURE_BLUET, 1, Blocks.OXEYE_DAISY, 1, Blocks.CORNFLOWER, 1)));
		BlueprintScatter.scatter(f.salt(1), lawn, 14, Density.flat(0.8), 6, Placer.stack(fence, fence, st(Blocks.LANTERN)));
		BlueprintScatter.scatter(f.salt(2), lawn, 17, Density.flat(0.5), 6, Placer.rock(1.2, 2.4));
		BlueprintScatter.scatter(f.salt(3), Shape.ellipse(-8, 64, 22, 12), 6, Density.within(Shape.ellipse(-8, 64, 22, 12), 6), 6, Placer.tree(4, 6));
		b.leave(-HALF, 80, HALF, HALF);
		Shape wild = Shape.rect(-80, 81, 80, 87);
		for (int x = -80; x <= 80; x++) f.drape(x, 84, st(Blocks.DIRT_PATH));
		BlueprintScatter.scatter(f.salt(4), wild, 9, Density.flat(0.9), 6, Placer.stack(fence, fence, st(Blocks.LANTERN)));
		BlueprintScatter.scatter(f.salt(5), wild, 1, Density.patches(s.seed + 6, 7).times(Density.flat(0.3)), 6, Placer.herb(Mat.mix(Blocks.FERN, 3, Blocks.POPPY, 1)));
		return b;
	}

	static Blueprint sea(WorldData.Site s) {
		Blueprint b = Blueprint.wild(s.x, s.y, s.z, -SEA_HALF, -SEA_HALF, SEA_HALF, SEA_HALF, s.seed);
		Pal look = new Pal(Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE_SLAB, Blocks.DARK_PRISMARINE, st(Blocks.PRISMARINE_BRICKS), st(Blocks.PRISMARINE), st(Blocks.DARK_PRISMARINE), st(Blocks.PRISMARINE_BRICKS), st(Blocks.DARK_PRISMARINE), Blocks.WARPED_FENCE, DyeColor.CYAN);
		Palette pal = Palette.of(look).with(Role.GLASS, Mat.mix(Blocks.GLASS, 4, Blocks.STAINED_GLASS.pick(DyeColor.CYAN), 1).patches(5)).with(Role.RIDGE, Blocks.GOLD_BLOCK).with(Role.TRIM, Blocks.PRISMARINE_BRICK_SLAB);
		Frame f = Frame.of(b, pal);
		BlueprintDome.Dome dome = BlueprintDome.dome(f, 0, 0, 0, 32, 22, true);
		BlueprintDome.moonPool(dome, Direction.SOUTH);
		BlueprintRoofs.with(b, new Style().kind(Kind.HIP_GABLE), () -> b.hall(-9, -12, 9, 0, -1, 6, look, Direction.SOUTH, 3, true));
		BlueprintShapes.crystal(f, -18, 0, 10, 9, 2.2, 0.1, 0, Skin.of(st(Blocks.SEA_LANTERN)));
		BlueprintShapes.crystal(f, 18, 0, 10, 9, 2.2, -0.1, 0, Skin.of(st(Blocks.SEA_LANTERN)));
		BlueprintLight.fill(f, -32, 0, -32, 32, 21, 32, Mode.GLOW);
		return b;
	}
}
