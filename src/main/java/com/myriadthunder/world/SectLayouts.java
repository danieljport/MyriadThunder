package com.myriadthunder.world;

import com.myriadthunder.V6Wares;
import com.myriadthunder.world.BlueprintKit.Frame;
import com.myriadthunder.world.BlueprintKit.Mat;
import com.myriadthunder.world.BlueprintKit.Palette;
import com.myriadthunder.world.BlueprintKit.Role;
import com.myriadthunder.world.BlueprintKit.Shape;
import com.myriadthunder.world.BlueprintPlot.Lot;
import com.myriadthunder.world.BlueprintPlot.Piece;
import com.myriadthunder.world.BlueprintRoofs.Style;
import com.myriadthunder.world.BlueprintShapes.Profile;
import com.myriadthunder.world.BlueprintShapes.Skin;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static com.myriadthunder.world.Blueprint.st;
import static com.myriadthunder.world.BlueprintPlot.ANY;
import static com.myriadthunder.world.BlueprintPlot.HIGH;
import static com.myriadthunder.world.BlueprintPlot.INNER;
import static com.myriadthunder.world.BlueprintPlot.LEADER;
import static com.myriadthunder.world.BlueprintPlot.OUTER;
import static com.myriadthunder.world.BlueprintPlot.SPINE;

/**
 * The look of each sect on its plot (Sonnet thread, wave 3). Every sect gets, on top of the stock layout of
 * {@link BlueprintSect}: its own materials and roof, the shape of its plot, a plaza in the outer sect with its
 * emblem laid in the paving (seen from above), a landmark in the inner sect, banner poles at the doors of its
 * main halls, and a few small things of its own among the fillers. All pieces keep the stock ids, posts and zones;
 * the new ones are named {@code plaza}, {@code landmark} and {@code crown}.
 *
 * Everything here is a pure function of the site and the frame (no reading of the world, no clock, no chance but
 * {@link BlueprintKit#rnd}).
 */
public final class SectLayouts {
	private SectLayouts() {}

	/** The sects with a layout, in the order of Data.SECTS. */
	public static final String[] IDS = {"thunder", "furnace", "sword", "frost", "verdant", "ironmountain", "bloodmoon", "poison", "soul", "wind",
		"vajra", "cauldron", "bagua", "evergreen", "starpalace", "taijisword", "phoenix", "dragon"};

	/** What differs from the stock sect. */
	/**
	 * A frame on blueprint b for a building of this sect that stands outside its plot (the sect office of a town, 2.4.10): the sect's own
	 * palette, and its roof style set on b for the time of the drawing (call {@link #done} after).
	 */
	static Frame frameFor(Blueprint b, String sect, WorldData.Site town) {
		WorldData.Site fake = new WorldData.Site();
		fake.sect = sect; fake.id = "office_" + sect; fake.kind = "sect"; fake.seed = town.seed; fake.planV = town.planV;
		b.roofs = roofs(sect);
		return Frame.of(b, BlueprintSect.layout(fake).palette(fake));
	}

	/** A sect's roof style (its curve and finial), or the plain style for a sect without a look. */
	static Style roofs(String sect) {
		Look l = sect == null ? null : LOOKS.get(sect);
		return l == null ? new Style() : l.roofs;
	}

	static void done(Blueprint b, BlueprintRoofs.Style was) { b.roofs = was; }

	private static final class Look {
		final String id;
		Consumer<Palette> palette = p -> {};
		Style roofs = new Style();
		Consumer<BlueprintPlot.Spec> spec = sp -> {};
		/** The floor of the plaza and its two inlays (null: unused). */
		Mat base, a, b;
		Look(String id) { this.id = id; }
	}

	private static final Map<String, Look> LOOKS = new LinkedHashMap<>();

	private static Mat m(Block b) { return Mat.of(b); }
	/** A waxed copper block of a weathering state, so that it stays as it is drawn. */
	private static Block wax(net.minecraft.world.level.block.WeatheringCopperCollection<Block> c, WeatherState w) { return c.waxed().pick(w); }
	private static final WeatherState OXI = WeatherState.OXIDIZED, WEA = WeatherState.WEATHERED, EXP = WeatherState.EXPOSED, NEW = WeatherState.UNAFFECTED;
	private static BlockState concrete(DyeColor c) { return Blocks.CONCRETE.pick(c).defaultBlockState(); }
	private static Mat cm(DyeColor c) { return Mat.of(Blocks.CONCRETE.pick(c)); }
	private static BlockState terr(DyeColor c) { return Blocks.DYED_TERRACOTTA.pick(c).defaultBlockState(); }

	private static Look look(String id, Block base, Mat a, Mat b) {
		Look l = new Look(id);
		l.base = m(base); l.a = a; l.b = b;
		LOOKS.put(id, l);
		return l;
	}

	static {
		/* ---- the materials, roofs and plots ---- */
		look("thunder", Blocks.DEEPSLATE_TILES, cm(DyeColor.YELLOW), null).roofs = new Style().sweep(0).upturn(2).steep(2).finial(st(wax(Blocks.LIGHTNING_ROD, NEW)));
		LOOKS.get("thunder").palette = p -> p.with(Role.ROOF, wax(Blocks.CUT_COPPER_STAIRS, OXI)).with(Role.ROOF_SLAB, wax(Blocks.CUT_COPPER_SLAB, OXI))
			.with(Role.ROOF_FULL, wax(Blocks.CUT_COPPER, OXI)).with(Role.WALL, Blocks.SMOOTH_QUARTZ).with(Role.BASE, Blocks.DEEPSLATE_BRICKS).with(Role.FLOOR, Blocks.POLISHED_DEEPSLATE)
			.with(Role.LANTERN, Blocks.SOUL_LANTERN);
		LOOKS.get("thunder").spec = sp -> { sp.peaks = 6; sp.peakLift = 12; sp.stretch = 1.3; };

		look("furnace", Blocks.RED_NETHER_BRICKS, m(Blocks.MAGMA_BLOCK), cm(DyeColor.ORANGE)).roofs = new Style().sweep(2).upturn(5).finial(st(Blocks.NETHER_BRICK_FENCE));
		LOOKS.get("furnace").spec = sp -> { sp.peaks = 4; sp.stretch = 1.15; sp.wall = 5; };

		look("sword", Blocks.SMOOTH_STONE, m(Blocks.IRON_BLOCK), cm(DyeColor.LIGHT_BLUE)).roofs = new Style().sweep(0).upturn(1).finial(st(Blocks.END_ROD));
		LOOKS.get("sword").spec = sp -> { sp.peaks = 6; sp.peakLift = 14; sp.stretch = 1.5; };

		look("frost", Blocks.SNOW_BLOCK, m(Blocks.PACKED_ICE), m(Blocks.BLUE_ICE)).roofs = new Style().sweep(2).upturn(4).steep(1).finial(st(Blocks.END_ROD));
		LOOKS.get("frost").palette = p -> p.with(Role.ROOF, Blocks.QUARTZ_STAIRS).with(Role.ROOF_SLAB, Blocks.QUARTZ_SLAB).with(Role.ROOF_FULL, Blocks.QUARTZ_BLOCK)
			.with(Role.WALL, terr(DyeColor.LIGHT_BLUE)).with(Role.BASE, Blocks.SMOOTH_STONE).with(Role.FLOOR, Blocks.POLISHED_DIORITE).with(Role.PILLAR, Blocks.STRIPPED_BIRCH_LOG)
			.with(Role.BEAM, Blocks.BIRCH_PLANKS).with(Role.LANTERN, Blocks.SOUL_LANTERN);
		LOOKS.get("frost").spec = sp -> { sp.peaks = 5; sp.stretch = 1.2; sp.lift = new int[]{0, 4, 8, 12}; sp.peakLift = 12; };

		look("verdant", Blocks.MOSS_BLOCK, cm(DyeColor.LIME), cm(DyeColor.PINK)).roofs = new Style().sweep(2).upturn(3).finial(null);
		LOOKS.get("verdant").palette = p -> p.with(Role.ROOF, wax(Blocks.CUT_COPPER_STAIRS, WEA)).with(Role.ROOF_SLAB, wax(Blocks.CUT_COPPER_SLAB, WEA))
			.with(Role.ROOF_FULL, wax(Blocks.CUT_COPPER, WEA)).with(Role.PILLAR, Blocks.STRIPPED_BAMBOO_BLOCK).with(Role.BEAM, Blocks.BAMBOO_PLANKS).with(Role.RAIL, Blocks.BAMBOO_FENCE)
			.with(Role.WINDOW, Blocks.BAMBOO_FENCE).with(Role.LOG, Blocks.OAK_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
		LOOKS.get("verdant").spec = sp -> { sp.peaks = 4; sp.peakLift = 7; sp.stretch = 1.1; sp.wall = 2; sp.sector = new int[]{3000, 2800, 1 << 30, 2400}; };

		look("ironmountain", Blocks.COBBLED_DEEPSLATE, m(Blocks.POLISHED_BLACKSTONE), m(Blocks.RAW_IRON_BLOCK)).roofs = new Style().sweep(0).upturn(0).steep(1).ridge(true);
		LOOKS.get("ironmountain").spec = sp -> { sp.peaks = 4; sp.stretch = 1.0; sp.wall = 6; sp.lift = new int[]{0, 4, 8, 10}; sp.sector = new int[]{5200, 4400, 1 << 30, 3200}; };

		look("bloodmoon", Blocks.BLACKSTONE, m(Blocks.NETHER_WART_BLOCK), m(Blocks.CRYING_OBSIDIAN)).roofs = new Style().sweep(2).upturn(6).steep(2).finial(st(Blocks.SOUL_LANTERN));
		LOOKS.get("bloodmoon").palette = p -> p.with(Role.ROOF, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS).with(Role.ROOF_SLAB, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB)
			.with(Role.ROOF_FULL, Blocks.POLISHED_BLACKSTONE_BRICKS).with(Role.PILLAR, Blocks.STRIPPED_CRIMSON_STEM).with(Role.WALL, terr(DyeColor.RED)).with(Role.BASE, Blocks.BLACKSTONE)
			.with(Role.BEAM, Blocks.CRIMSON_PLANKS).with(Role.RAIL, Blocks.CRIMSON_FENCE).with(Role.WINDOW, Blocks.CRIMSON_FENCE).with(Role.LANTERN, Blocks.SOUL_LANTERN);
		LOOKS.get("bloodmoon").spec = sp -> { sp.peaks = 5; sp.stretch = 1.3; sp.wall = 5; };

		look("poison", Blocks.PACKED_MUD, cm(DyeColor.GREEN), cm(DyeColor.PURPLE)).roofs = new Style().sweep(2).upturn(3).finial(null);
		LOOKS.get("poison").palette = p -> p.with(Role.ROOF, Blocks.MUD_BRICK_STAIRS).with(Role.ROOF_SLAB, Blocks.MUD_BRICK_SLAB).with(Role.ROOF_FULL, Blocks.MUD_BRICKS)
			.with(Role.PILLAR, Blocks.STRIPPED_MANGROVE_LOG).with(Role.WALL, Blocks.PACKED_MUD).with(Role.BASE, Blocks.MUD_BRICKS).with(Role.BEAM, Blocks.MANGROVE_PLANKS)
			.with(Role.RAIL, Blocks.MANGROVE_FENCE).with(Role.WINDOW, Blocks.MANGROVE_FENCE).with(Role.LOG, Blocks.MANGROVE_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.MANGROVE_LEAVES));
		LOOKS.get("poison").spec = sp -> { sp.peaks = 4; sp.stretch = 1.1; sp.wall = 3; };

		look("soul", Blocks.DEEPSLATE_BRICKS, m(Blocks.SOUL_SOIL), cm(DyeColor.LIGHT_BLUE)).roofs = new Style().sweep(0).upturn(2).steep(3).finial(st(Blocks.SOUL_LANTERN));
		LOOKS.get("soul").palette = p -> p.with(Role.WALL, terr(DyeColor.GRAY)).with(Role.FLOOR, Blocks.POLISHED_DEEPSLATE).with(Role.LANTERN, Blocks.SOUL_LANTERN);
		LOOKS.get("soul").spec = sp -> { sp.peaks = 5; sp.stretch = 1.4; sp.wall = 5; };

		look("wind", Blocks.CALCITE, cm(DyeColor.LIGHT_BLUE), cm(DyeColor.WHITE)).roofs = new Style().sweep(4).upturn(7).finial(null);
		LOOKS.get("wind").palette = p -> p.with(Role.ROOF, wax(Blocks.CUT_COPPER_STAIRS, EXP)).with(Role.ROOF_SLAB, wax(Blocks.CUT_COPPER_SLAB, EXP))
			.with(Role.ROOF_FULL, wax(Blocks.CUT_COPPER, EXP)).with(Role.PILLAR, Blocks.STRIPPED_BAMBOO_BLOCK).with(Role.BEAM, Blocks.BAMBOO_PLANKS).with(Role.RAIL, Blocks.BAMBOO_FENCE)
			.with(Role.WINDOW, Blocks.BAMBOO_FENCE).with(Role.LOG, Blocks.BIRCH_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.BIRCH_LEAVES));
		LOOKS.get("wind").spec = sp -> { sp.peaks = 6; sp.stretch = 1.6; sp.wall = 2; };

		look("vajra", Blocks.SMOOTH_SANDSTONE, cm(DyeColor.ORANGE), cm(DyeColor.WHITE)).roofs = new Style().sweep(2).upturn(2).steep(1).finial(st(Blocks.GOLD_BLOCK));
		LOOKS.get("vajra").spec = sp -> { sp.peaks = 4; sp.stretch = 1.0; sp.wall = 6; };

		look("cauldron", Blocks.PRISMARINE_BRICKS, m(wax(Blocks.COPPER_BLOCK, NEW)), cm(DyeColor.CYAN)).roofs = new Style().sweep(2).upturn(4).finial(st(wax(Blocks.COPPER_BLOCK, NEW)));
		LOOKS.get("cauldron").spec = sp -> { sp.peaks = 5; sp.stretch = 1.2; };

		look("bagua", Blocks.SMOOTH_STONE, cm(DyeColor.BLACK), cm(DyeColor.WHITE)).roofs = new Style().kind(BlueprintRoofs.Kind.PYRAMID).sweep(2).upturn(3).finial(st(Blocks.END_ROD));
		LOOKS.get("bagua").spec = sp -> { sp.peaks = 6; sp.stretch = 1.0; };

		look("evergreen", Blocks.MOSSY_STONE_BRICKS, cm(DyeColor.PINK), cm(DyeColor.LIME)).roofs = new Style().sweep(2).upturn(4).finial(null);
		LOOKS.get("evergreen").palette = p -> p.with(Role.LOG, Blocks.CHERRY_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.CHERRY_LEAVES));
		LOOKS.get("evergreen").spec = sp -> { sp.peaks = 4; sp.stretch = 1.1; sp.wall = 2; };

		look("starpalace", Blocks.OBSIDIAN, m(Blocks.GOLD_BLOCK), cm(DyeColor.PURPLE)).roofs = new Style().sweep(0).upturn(3).steep(3).finial(st(Blocks.END_ROD));
		LOOKS.get("starpalace").spec = sp -> { sp.peaks = 6; sp.peakLift = 14; sp.stretch = 1.25; };

		look("taijisword", Blocks.POLISHED_ANDESITE, cm(DyeColor.BLACK), cm(DyeColor.WHITE)).roofs = new Style().sweep(2).upturn(3).finial(st(Blocks.END_ROD));
		LOOKS.get("taijisword").palette = p -> p.with(Role.ROOF, Blocks.QUARTZ_STAIRS).with(Role.ROOF_SLAB, Blocks.QUARTZ_SLAB).with(Role.ROOF_FULL, Blocks.SMOOTH_QUARTZ)
			.with(Role.WALL, concrete(DyeColor.BLACK)).with(Role.PILLAR, Blocks.STRIPPED_BIRCH_LOG).with(Role.BEAM, Blocks.BIRCH_PLANKS);
		LOOKS.get("taijisword").spec = sp -> { sp.peaks = 6; sp.stretch = 1.0; };

		look("phoenix", Blocks.SMOOTH_RED_SANDSTONE, cm(DyeColor.ORANGE), cm(DyeColor.YELLOW)).roofs = new Style().sweep(2).upturn(6).steep(1).finial(st(Blocks.GOLD_BLOCK));
		LOOKS.get("phoenix").palette = p -> p.with(Role.ROOF, Blocks.RED_SANDSTONE_STAIRS).with(Role.ROOF_SLAB, Blocks.RED_SANDSTONE_SLAB).with(Role.ROOF_FULL, Blocks.CUT_RED_SANDSTONE)
			.with(Role.PILLAR, Blocks.STRIPPED_ACACIA_LOG).with(Role.WALL, terr(DyeColor.ORANGE)).with(Role.BEAM, Blocks.ACACIA_PLANKS).with(Role.RAIL, Blocks.ACACIA_FENCE).with(Role.WINDOW, Blocks.ACACIA_FENCE);
		LOOKS.get("phoenix").spec = sp -> { sp.peaks = 5; sp.stretch = 1.35; };

		look("dragon", Blocks.PRISMARINE_BRICKS, m(Blocks.DARK_PRISMARINE), cm(DyeColor.CYAN)).roofs = new Style().sweep(4).upturn(7).steep(1).finial(st(Blocks.SEA_LANTERN));
		LOOKS.get("dragon").palette = p -> p.with(Role.ROOF, Blocks.PRISMARINE_STAIRS).with(Role.ROOF_SLAB, Blocks.PRISMARINE_SLAB).with(Role.ROOF_FULL, Blocks.PRISMARINE)
			.with(Role.WALL, terr(DyeColor.CYAN)).with(Role.PILLAR, Blocks.STRIPPED_WARPED_STEM).with(Role.BASE, Blocks.DARK_PRISMARINE).with(Role.BEAM, Blocks.WARPED_PLANKS);
		LOOKS.get("dragon").spec = sp -> { sp.peaks = 6; sp.stretch = 1.5; };
	}

	/** The sect's own building blocks (roof tile with stairs and slab, plaster, pillar, paving) in place of what the stock palette gave. */
	private static void built(String id, Palette p, boolean v3) {
		Block tile = V6Wares.TILE.get(id);
		if (tile == null) return;
		p.with(Role.ROOF, V6Wares.TILE_STAIRS.get(id)).with(Role.ROOF_SLAB, V6Wares.TILE_SLAB.get(id)).with(Role.ROOF_FULL, tile)
			.with(Role.WALL, V6Wares.PLASTER.get(id)).with(Role.PILLAR, V6Wares.PILLAR.get(id)).with(Role.FLOOR, V6Wares.PAVING.get(id));
		// generation 3 (2.4.8): clean paving stairs for steps and stairs; a generation 2 plan keeps the stock stone brick stairs it was drawn with
		if (v3) p.with(Role.STAIR, V6Wares.PAVE_STAIRS.get(id)).with(Role.STEP, V6Wares.PAVE_STAIRS.get(id)).with(Role.STAIR_SLAB, V6Wares.PAVE_SLAB.get(id));
	}

	/** Register every layout (call once, when the mod starts). */
	public static void register() {
		for (Look l : LOOKS.values()) { Block pv = V6Wares.PAVING.get(l.id); if (pv != null) l.base = m(pv); }   // plaza and landmark floors in the sect's own paving
		for (String id : IDS) BlueprintSect.register(id, new SectLayout(LOOKS.get(id)));
	}

	/** One sect's layout: the stock composition, dressed. */
	private static final class SectLayout implements BlueprintSect.Layout {
		final Look look;
		SectLayout(Look look) { this.look = look; }

		@Override public BlueprintPlot.Spec spec(WorldData.Site s) {
			BlueprintPlot.Spec sp = new BlueprintPlot.Spec();
			look.spec.accept(sp);
			return sp;
		}

		@Override public Palette palette(WorldData.Site s) {
			Palette p = BlueprintSect.stockPalette(s);
			Blueprint.Pal was = p.pal;
			look.palette.accept(p);
			// plan generation 15 (2.4.50, Fable 78): Frost's lights are soul lanterns, under the light that melts ice
			if (s.planV >= 15 && "frost".equals(look.id)) p.with(Role.LANTERN, Blocks.SOUL_LANTERN);
			built(look.id, p, s.planV >= 3);
			// the halls, gates and walls are drawn from the 2.0.0 look, so build it again from the roles that changed
			p.pal = null;
			Blueprint.Pal np = p.pal();
			p.pal = was == null ? np : new Blueprint.Pal(np.rs(), np.rslab(), np.rfull(), np.pillar(), np.wall(), np.base(), np.floor(), np.beam(), np.fence(), was.accent());
			return p;
		}

		@Override public void compose(BlueprintPlot plot, Frame f, WorldData.Site s) {
			f.b.roofs = look.roofs;
			BlueprintSect.compose(plot, f, s.body, s.grade >= 4, new BlueprintSect.Extras() {
				@Override public Piece swap(Piece stock) { return dress(look, stock); }
				@Override public void place(BlueprintPlot pl, Frame fr) { signature(look, pl, fr); }
				@Override public List<Piece> byPeaks(BlueprintPlot pl) {
					if (pl.spec.v < 15 || !"evergreen".equals(look.id)) return List.of();
					List<Piece> o = new ArrayList<>();
					for (int i = 0; i < pl.spec.peaks; i++) o.add(hollow(i));
					return o;
				}
			});
		}
	}

	/**
	 * 2.4.50 (plan generation 15): an Evergreen elder's tree hollow, an old dark oak by the elder's peak with a room in
	 * the foot of its trunk: a mat to sit on, a chest, a shelf and a lantern, and a way in from the front.
	 */
	static Piece hollow(int n) {
		int w = 19, d = 19, cz = -10, trunk = 14;
		return BlueprintPieces.of("hollow" + n, w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, Mat.mix(Blocks.MOSS_BLOCK, 3, Blocks.PODZOL, 2, Blocks.ROOTED_DIRT, 1).patches(3), 0);
			Frame oak = f.with(f.pal.copy().with(Role.LOG, Blocks.DARK_OAK_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.DARK_OAK_LEAVES)));
			// the old oak, drawn within its lot (a giant tree's boughs would reach over its neighbours' roofs)
			Skin log = Skin.of(Role.LOG), leaf = Skin.of(Role.LEAF);
			BlueprintShapes.solid(trunk, 3).profile(p -> (1 + 0.9 * Math.exp(-p * 7)) * (1 - 0.4 * p)).rough(0.6).skin(log).anchored().draw(oak, 0, 0, cz);
			for (int i = 0; i < 6; i++) {
				double a = i * Math.PI / 3 + 0.4, len = 5.5 + 1.2 * BlueprintKit.rnd(f.seed, i, 7, n);
				BlueprintShapes.line(oak, Math.cos(a) * 2.4, 3.5, cz + Math.sin(a) * 2.4, Math.cos(a) * len, 0, cz + Math.sin(a) * len, 1.3, 0.7, log, true);
			}
			for (int i = 0; i < 4; i++) {
				double a = i * Math.PI / 2 + 0.8;
				int tx = (int) Math.round(Math.cos(a) * 4.5), tz = cz + (int) Math.round(Math.sin(a) * 4.5);
				BlueprintShapes.line(oak, 0, trunk * 0.7, cz, tx, trunk + 1, tz, 1.1, 0.8, log, false);
				BlueprintShapes.blob(oak.salt(i + 1), tx, trunk + 2, tz, 3.8, 2.6, 3.8, 0.28, leaf, false);
			}
			BlueprintShapes.blob(oak.salt(99), 0, trunk + 3, cz, 6.5, 4.2, 6.5, 0.25, leaf, false);
			// the hollow (the trunk is about 4 across at its foot, so its wall stays 2 thick), and the way in from the front
			for (int y = 1; y <= 4; y++) for (int z = -2; z <= 2; z++) for (int x = -2; x <= 2; x++)
				if (x * x + z * z <= (y == 4 ? 2 : 5)) f.set(x, y, cz + z, AIR);
			for (int z = cz + 3; z <= -1; z++) for (int y = 1; y <= 3; y++) for (int x = -1; x <= 1; x++) if (y < 3 || x == 0) f.set(x, y, z, AIR);
			for (int z = -2; z <= 2; z++) for (int x = -2; x <= 2; x++) if (x * x + z * z <= 5) f.set(x, 0, cz + z, b(Blocks.MOSS_BLOCK));
			f.set(0, 1, cz, BlueprintPieces.mat(2));
			f.set(-2, 1, cz - 1, b(Blocks.CHEST).setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
			f.set(2, 1, cz - 1, b(Blocks.BOOKSHELF));
			f.set(0, 4, cz, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
			f.zone("hollow" + n, "An elder's tree hollow", -3, 0, cz - 3, 3, 5, -1, com.myriadthunder.core.Data.RANK_ELDER, 0.9, 0);
		});
	}
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	/* ---------------------------------------------------------------- dressing the stock halls */

	private static final java.util.Set<String> POLED = java.util.Set.of("hall", "shrine", "vault", "mission", "alchemy", "forge", "leader", "library", "trial");

	/** The stock piece with banner poles at its door; the id, posts and zones are the stock piece's own. */
	private static Piece dress(Look look, Piece stock) {
		if (!POLED.contains(stock.id()) || stock.w() < 15) return stock;
		return new Piece() {
			public String id() { return stock.id(); }
			public int w() { return stock.w(); }
			public int d() { return stock.d(); }
			public void draw(Frame f, Lot lot) {
				stock.draw(f, lot);
				int x = stock.w() / 2 - 2;
				bannerPole(f, look.id, -x, -1, 1, tier(lot));
				bannerPole(f, look.id, x, -1, -1, tier(lot));
			}
		};
	}

	/** The stone of a sect's emblem inlay for the trail along its main way (S1): the first inlay, or the second where the first would burn a walker (magma). */
	static Mat inlay(String id) {
		Look l = LOOKS.get(id);
		if (l == null) return null;
		Mat a = l.a;
		return a != null && a.first().is(Blocks.MAGMA_BLOCK) && l.b != null ? l.b : a;
	}

	/** The court a lot stands in (0 outer to 3 residences), or 4 for the plain banner when the plot does not say (S4, S10). */
	private static int tier(Lot lot) { return lot == null || lot.sector == null ? 4 : Math.max(0, Math.min(3, lot.sector.tier)); }

	/** A pole with an arm at its head and the sect's banner hung from the arm. dir: +1 the arm runs to +x, -1 to -x. */
	static void bannerPole(Frame f, String sect, int x, int z, int dir) { bannerPole(f, sect, x, z, dir, 4); }

	/**
	 * The same with the banner of a court (plan S4, S10): the trim in the court's colour (outer grey, inner blue, core gold, residences red)
	 * and a pennant that grows longer with the court; tier 4 is the plain banner of 2.4.7.
	 */
	static void bannerPole(Frame f, String sect, int x, int z, int dir, int tier) {
		if (f.b.v < 3) tier = 4;                              // a generation 2 plan keeps the plain banner of 2.4.7
		for (int y = 0; y <= 7; y++) f.set(x, y, z, Role.PILLAR);
		f.set(x, 8, z, Role.BEAM);
		f.set(x + dir, 8, z, Role.BEAM);
		f.set(x + dir * 2, 8, z, Role.BEAM);
		Block banner = V6Wares.BANNER.get(sect);
		if (banner != null) {
			BlockState bs = banner.defaultBlockState();
			if (bs.hasProperty(HorizontalDirectionalBlock.FACING)) bs = bs.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
			if (bs.hasProperty(com.myriadthunder.block.WallBannerBlock.TIER)) bs = bs.setValue(com.myriadthunder.block.WallBannerBlock.TIER, tier);
			f.set(x + dir, 7, z, bs);
		}
		f.set(x + dir * 2, 7, z, Blueprint.hanging(Blocks.LANTERN));
		f.set(x, 8, z, Role.BEAM);
		if (f.b.v >= 5) { f.post("festival_banner", x + dir, 7, z); f.post("festival_lantern", x + dir * 2, 7, z); }   // where a festival hangs its own (2.4.12)
	}

	/* ---------------------------------------------------------------- signature pieces */

	private static void signature(Look look, BlueprintPlot plot, Frame f) {
		hold(plot, plaza(look), OUTER, SPINE, OUTER, ANY, INNER, ANY);
		hold(plot, landmark(look), INNER, SPINE, INNER, ANY, OUTER, SPINE, OUTER, ANY, BlueprintPlot.CORE, ANY);
		hold(plot, crown(look), HIGH, LEADER, HIGH, ANY, BlueprintPlot.CORE, ANY, INNER, ANY, OUTER, ANY);
	}

	/** Tries each (tier, want) pair in order and takes the first lot that fits. */
	private static void hold(BlueprintPlot plot, Piece p, int... tw) {
		Lot l = null;
		for (int i = 0; l == null && i + 1 < tw.length; i += 2) l = plot.place(p, tw[i], tw[i + 1]);
		if (l == null) com.myriadthunder.MyriadThunder.LOGGER.warn("No room on the plot for {} ({} x {})", p.id(), p.w(), p.d());
	}

	/** Which part of the plaza's emblem a paving stone belongs to: 0 the floor, 1 the first inlay, 2 the second. */
	private static int mark(String id, double u, double v) {
		double r = Math.hypot(u, v), th = Math.atan2(v, u);
		switch (id) {
			case "thunder": {                                           // a bolt down the middle, with a fork
				double t = (v + 10) % 8; double zig = (t < 4 ? t : 8 - t) - 2;
				if (v >= -10 && v <= 10 && Math.abs(u - zig * 1.5) <= 1.1) return 1;
				if (v > 0 && v < 9 && Math.abs(u - (4 + (v - 0) * 0.5)) <= 0.8) return 1;
				return 0;
			}
			case "furnace": {                                           // a flame, outlined, with a small flame inside
				double t = (v + 10) / 20.0;
				if (t < 0 || t > 1) return 0;
				double half = 8 * Math.sqrt(t) * Math.pow(1 - t, 0.55);
				if (Math.abs(u) <= half && Math.abs(u) >= half - 1.7) return 1;
				double in = 4 * Math.sqrt(Math.max(0, (t - 0.4) / 0.6)) * Math.pow(1 - t, 0.55);
				if (t > 0.45 && Math.abs(u) <= in) return 2;
				return 0;
			}
			case "sword": {                                             // a long blade, a guard, a grip
				if (v >= -10 && v <= 4 && Math.abs(u) <= (v < -7 ? 0.5 : 1.2)) return 1;
				if (v >= 4.5 && v <= 5.8 && Math.abs(u) <= 5.5) return 2;
				if (v > 5.8 && v <= 9 && Math.abs(u) <= 0.6) return 2;
				return 0;
			}
			case "frost": {                                             // a six-armed snowflake
				for (int k = 0; k < 3; k++) {
					double a = k * Math.PI / 3, dist = Math.abs(-u * Math.sin(a) + v * Math.cos(a));
					if (dist <= 0.75 && r <= 10) return 1;
					double along = u * Math.cos(a) + v * Math.sin(a);
					if (Math.abs(Math.abs(along) - 6.5) <= 1 && dist <= 3.2 && dist >= 1.2) return 2;
				}
				return 0;
			}
			case "verdant": {                                           // a leaf with a rib and veins
				double e = (u / 5.0) * (u / 5.0) + (v / 10.0) * (v / 10.0);
				if (e <= 1 && e >= 0.62) return 1;
				if (e < 0.62 && (Math.abs(u) <= 0.5 || (Math.abs(Math.abs(u) - (v + 10) * 0.28) <= 0.5 && v > -6))) return 2;
				return 0;
			}
			case "ironmountain": {                                      // nested peaks
				double q = (v - Math.abs(u) * 0.8) % 5; if (q < 0) q += 5;
				if (Math.abs(u) <= 10 && v >= -10 && v <= 10 && q < 1.4) return ((int) Math.floor((v - Math.abs(u) * 0.8) / 5)) % 2 == 0 ? 1 : 2;
				return 0;
			}
			case "bloodmoon": {                                         // a crescent moon with a drop of blood
				if (r <= 9.5 && Math.hypot(u - 3.5, v + 1) > 7.5) return 1;
				if (Math.hypot(u + 6.5, v - 6.5) <= 1.5) return 2;
				return 0;
			}
			case "poison": {                                            // three bubbles of venom
				double[][] c = {{-4, -1, 3.4}, {4, -4, 2.8}, {2.5, 5, 3.2}};
				for (double[] b : c) { double d = Math.hypot(u - b[0], v - b[1]); if (d <= b[2] && d >= b[2] - 1.2) return 1; if (d < b[2] - 2.1) return 2; }
				return 0;
			}
			case "soul": {                                              // ripples round a point
				if (r <= 1.3) return 2;
				for (int k = 1; k <= 3; k++) if (Math.abs(r - k * 3.1) <= 0.7) return 1;
				return 0;
			}
			case "wind": {                                              // a spiral
				double turn = ((th + Math.PI) / (2 * Math.PI)) * 3.2;
				double q = (r - turn) % 3.2; if (q < 0) q += 3.2;
				return r <= 10 && q < 1.2 ? 1 : 0;
			}
			case "vajra": {                                             // the wheel of the law
				if (r >= 7.5 && r <= 9) return 1;
				if (r <= 2.3) return 1;
				for (int k = 0; k < 8; k++) {
					double a = k * Math.PI / 4, dist = Math.abs(-u * Math.sin(a) + v * Math.cos(a)), along = u * Math.cos(a) + v * Math.sin(a);
					if (along > 2 && along < 7.5 && dist <= 0.6) return 2;
				}
				return 0;
			}
			case "cauldron": {                                          // a ring on three legs
				if (r >= 6.5 && r <= 8) return 1;
				for (int k = 0; k < 3; k++) { double a = k * Math.PI * 2 / 3 + Math.PI / 2; if (Math.hypot(u - Math.cos(a) * 9, v - Math.sin(a) * 9) <= 1.8) return 2; }
				if (r <= 3) return 2;
				return 0;
			}
			case "bagua": {                                             // an octagon, and the eight trigrams round it
				double o = Math.max(Math.max(Math.abs(u), Math.abs(v)), (Math.abs(u) + Math.abs(v)) * 0.7071);
				if (o >= 7.5 && o <= 8.7) return 1;
				for (int k = 0; k < 8; k++) {
					double a = k * Math.PI / 4, along = u * Math.cos(a) + v * Math.sin(a), side = -u * Math.sin(a) + v * Math.cos(a);
					if (along >= 10 && along <= 12 && Math.abs(side) <= 1.5) return 2;
				}
				return r <= 2.2 ? 2 : 0;
			}
			case "evergreen": {                                         // a peach: a round fruit, a stalk and a leaf
				if (Math.abs(r - 5.5) <= 0.8 && v > -7) return 1;
				if (u >= -0.5 && u <= 0.5 && v >= -10 && v <= -5.5) return 2;
				if (Math.hypot(u - 3, v + 8) <= 2.2 && u >= 1) return 2;
				return 0;
			}
			case "starpalace": {                                        // a five-pointed star
				double R = 9.5;
				for (int k = 0; k < 5; k++) {
					double a0 = -Math.PI / 2 + k * 2 * Math.PI / 5, a1 = -Math.PI / 2 + ((k + 2) % 5) * 2 * Math.PI / 5;
					if (segment(u, v, Math.cos(a0) * R, Math.sin(a0) * R, Math.cos(a1) * R, Math.sin(a1) * R) <= 0.75) return 1;
				}
				return r <= 2 ? 2 : 0;
			}
			case "taijisword": {                                        // yin and yang
				if (r > 9.5) return 0;
				if (r > 8.6) return 1;
				if (Math.hypot(u, v + 4.75) <= 1.4) return 2;
				if (Math.hypot(u, v - 4.75) <= 1.4) return 1;
				if (Math.hypot(u, v + 4.75) < 4.75) return 2;
				if (Math.hypot(u, v - 4.75) < 4.75) return 1;
				return u > 0 ? 2 : 1;
			}
			case "phoenix": {                                           // a bird with its wings spread
				if (r <= 2.2) return 1;
				for (int k = 0; k < 6; k++) {
					double ang = (k < 3 ? 1 : -1) * (35 + (k % 3) * 22) * Math.PI / 180;
					double dx = Math.sin(ang), dz = -Math.cos(ang);       // up and out
					double along = u * dx + v * dz, side = Math.abs(-u * dz + v * dx);
					if (along > 2 && along < 11 && side <= 0.7 + 0.05 * along) return k % 2 == 0 ? 1 : 2;
				}
				if (Math.abs(u) <= 0.8 && v > 2 && v < 10) return 2;
				return 0;
			}
			case "dragon": {                                            // a serpent
				double path = 5 * Math.sin((v + 10) * Math.PI / 10);
				double width = 0.8 + (10 - v) / 20.0 * 1.0;
				if (v >= -10 && v <= 10 && Math.abs(u - path) <= width) return (int) Math.floor((v + 10) / 2) % 2 == 0 ? 1 : 2;
				return 0;
			}
			default: return 0;
		}
	}

	private static double segment(double px, double pz, double ax, double az, double bx, double bz) {
		double dx = bx - ax, dz = bz - az, t = Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)));
		return Math.hypot(px - (ax + dx * t), pz - (az + dz * t));
	}

	/** A square of paving with the sect's emblem laid in it, a banner pole at each front corner, and a place to sit. */
	private static Piece plaza(Look look) {
		int w = 27, d = 27;
		return BlueprintPieces.of("plaza", w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, look.base.patches(3), 0);
			for (int z = -d + 2; z <= -3; z++) for (int x = -w / 2 + 2; x <= w - w / 2 - 3; x++) {
				int k = mark(look.id, x, z + d / 2.0 - 0.5);
				if (k == 0) continue;
				Mat m = k == 1 ? look.a : look.b != null ? look.b : look.a;
				f.column(x, z, 0, f.pick(m, x, -1, z), 0);
			}
			for (int sx = -1; sx <= 1; sx += 2) { f.lamp(sx * (w / 2 - 1), 0, -1); f.lamp(sx * (w / 2 - 1), 0, -d + 1); }
			bannerPole(f, look.id, -(w / 2 - 3), -2, 1, tier(lot));
			bannerPole(f, look.id, w / 2 - 3, -2, -1, tier(lot));
			f.zone("plaza", "The " + display(look.id) + " plaza", -w / 2, 0, -d, w - w / 2 - 1, 12, -1, -1, 0, 0);
		});
	}

	private static String display(String id) {
		return switch (id) {
			case "ironmountain" -> "Iron Mountain"; case "starpalace" -> "Star Palace"; case "taijisword" -> "Taiji Sword";
			case "bloodmoon" -> "Blood Moon"; default -> Character.toUpperCase(id.charAt(0)) + id.substring(1);
		};
	}

	/** The landmark: something tall in the inner sect that is seen across the plot. Centred 13 blocks in from the front. */
	private static Piece landmark(Look look) {
		int w = 27, d = 27;
		return BlueprintPieces.of("landmark", w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, look.base.patches(3), 0);
			f.lamp(-w / 2 + 1, 0, -1); f.lamp(w - w / 2 - 2, 0, -1);
			f.post("landmark", 0, 0, -1);
			drawLandmark(look, f, -13);
			f.zone("landmark", landmarkName(look.id), -w / 2, 0, -d, w - w / 2 - 1, 30, -1, -1, 0, 0);
		});
	}

	private static String landmarkName(String id) {
		return switch (id) {
			case "thunder" -> "The lightning court"; case "furnace" -> "The great furnace"; case "sword" -> "The sword forest"; case "frost" -> "The ice spires";
			case "verdant" -> "The spring tree"; case "ironmountain" -> "The mountain stone"; case "bloodmoon" -> "The blood moon gate"; case "poison" -> "The venom grove";
			case "soul" -> "The soul bell"; case "wind" -> "The wind mast"; case "vajra" -> "The stupa"; case "cauldron" -> "The heavenly cauldron";
			case "bagua" -> "The trigram court"; case "evergreen" -> "The peach tree of ten thousand years"; case "starpalace" -> "The armillary";
			case "taijisword" -> "The twin swords"; case "phoenix" -> "The phoenix pyre"; default -> "The dragon coil";
		};
	}

	private static BlockState b(Block x) { return st(x); }
	private static Skin sk(Block x) { return Skin.of(st(x)); }

	private static void drawLandmark(Look look, Frame f, int cz) {
		switch (look.id) {
			case "thunder" -> {
				for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
					int x = sx * 8, z = cz + sz * 8;
					f.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, b(Blocks.DEEPSLATE_TILES));
					for (int y = 1; y <= 9; y++) f.set(x, y, z, b(wax(Blocks.COPPER_BLOCK, OXI)));
					for (int y = 10; y <= 14; y++) f.set(x, y, z, b(wax(Blocks.LIGHTNING_ROD, NEW)));
				}
				f.fill(-2, 0, cz - 2, 2, 0, cz + 2, b(Blocks.DEEPSLATE_TILES));
				for (int y = 1; y <= 12; y++) f.set(0, y, cz, b(wax(Blocks.COPPER_BLOCK, OXI)));
				for (int y = 13; y <= 26; y++) f.set(0, y, cz, b(wax(Blocks.LIGHTNING_ROD, NEW)));
				for (int y = 4; y <= 12; y += 4) { f.set(1, y, cz, b(Blocks.SEA_LANTERN)); f.set(-1, y, cz, b(Blocks.SEA_LANTERN)); }
				for (int a = 0; a < 4; a++) {   // gold bands round the mast
					int dx = a < 2 ? (a == 0 ? 1 : -1) : 0, dz = a >= 2 ? (a == 2 ? 1 : -1) : 0;
					f.set(dx, 8, cz + dz, concrete(DyeColor.YELLOW));
				}
			}
			case "furnace" -> {
				BlueprintShapes.cauldron(f, 0, 0, cz + 2, 6, Skin.gradient(sk(Blocks.RED_NETHER_BRICKS), sk(Blocks.NETHER_BRICKS), sk(Blocks.RED_NETHER_BRICKS)), b(Blocks.MAGMA_BLOCK));
				for (int y = 0; y <= 19; y++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
					f.set(dx, y, cz - 9 + dz, y > 17 ? b(Blocks.NETHER_BRICKS) : b(Blocks.RED_NETHER_BRICKS));
				f.set(0, 20, cz - 9, b(Blocks.CAMPFIRE));
			}
			case "sword" -> {
				for (int i = -3; i <= 3; i++) {
					int len = 12 + (3 - Math.abs(i)) * 4, wid = Math.abs(i) <= 1 ? 2 : 1;
					BlueprintShapes.sword(f.salt(i * 17L + 3), i * 3 + (i == 0 ? 0 : (i > 0 ? 1 : -1)), 0, cz + Math.abs(i) * 2 - 3, len, wid, i * 0.012,
						sk(Blocks.IRON_BLOCK), sk(Blocks.SMOOTH_QUARTZ), sk(Blocks.DARK_OAK_PLANKS), sk(Blocks.DIAMOND_BLOCK));
				}
			}
			case "frost" -> {
				Skin ice = Skin.veined(Skin.gradient(sk(Blocks.BLUE_ICE), sk(Blocks.PACKED_ICE), Skin.of(Mat.mix(Blocks.PACKED_ICE, 2, Blocks.SNOW_BLOCK, 1))), Skin.of(Role.GLOW), 0.1);
				BlueprintShapes.crystal(f, 0, 0, cz, 24, 4.2, 0.05, 0.03, ice);
				BlueprintShapes.crystal(f, -7, 0, cz + 3, 15, 3, -0.18, 0.1, ice);
				BlueprintShapes.crystal(f, 7, 0, cz + 4, 17, 3.2, 0.2, -0.1, ice);
				BlueprintShapes.crystal(f, -4, 0, cz - 7, 12, 2.5, 0.1, -0.2, ice);
				BlueprintShapes.crystal(f, 5, 0, cz - 7, 10, 2.2, -0.15, -0.15, ice);
				for (int a = 0; a < 14; a++) {
					double an = a * Math.PI * 2 / 14; int x = (int) Math.round(Math.cos(an) * 10), z = cz + (int) Math.round(Math.sin(an) * 10);
					f.set(x, 0, z, b(Blocks.SNOW_BLOCK));
				}
			}
			case "verdant" -> {
				BlueprintTrees.giant(f, 0, 0, cz, 26, 3);
				for (int a = 0; a < 12; a++) {
					double an = a * Math.PI * 2 / 12; int x = (int) Math.round(Math.cos(an) * 9), z = cz + (int) Math.round(Math.sin(an) * 9);
					f.set(x, 0, z, b(a % 2 == 0 ? Blocks.FLOWERING_AZALEA : Blocks.MOSS_BLOCK));
				}
			}
			case "ironmountain" -> {
				BlueprintShapes.solid(15, 8.5).profile(Profile.taper(0.8)).rough(1.0).skin(Skin.banded(Role.ROCK, Role.ROCK_BAND, 4)).anchored().draw(f, 0, 0, cz);
				for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
					int x = sx * 10, z = cz + sz * 10;
					f.fill(x - 1, 0, z - 1, x + 1, 2, z + 1, b(Blocks.RAW_IRON_BLOCK));
					f.fill(x - 1, 3, z - 1, x + 1, 3, z + 1, b(Blocks.IRON_BLOCK));
				}
			}
			case "bloodmoon" -> {
				for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) if (dx * dx + dz * dz <= 100 && dx * dx + dz * dz >= 16) f.set(dx, 0, cz + dz, b(Blocks.RED_NETHER_BRICKS));
				for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (dx * dx + dz * dz <= 16) f.set(dx, 0, cz + dz, b(Blocks.NETHER_WART_BLOCK));
				BlueprintShapes.ring(f, 0, 10, cz - 1, 8, 1.4, Direction.Axis.Z, Skin.veined(sk(Blocks.OBSIDIAN), sk(Blocks.CRYING_OBSIDIAN), 0.4));
				BlueprintShapes.ball(f, 0, 14, cz - 1, 2.2, sk(Blocks.RED_NETHER_BRICKS));
			}
			case "poison" -> {
				Skin stem = sk(Blocks.MUSHROOM_STEM);
				BlueprintShapes.mushroom(f, -6, 0, cz - 2, 14, 7, stem, Skin.veined(sk(Blocks.WARPED_WART_BLOCK), sk(Blocks.SHROOMLIGHT), 0.12));
				BlueprintShapes.mushroom(f, 7, 0, cz - 5, 10, 5, stem, Skin.of(concrete(DyeColor.PURPLE)));
				BlueprintShapes.mushroom(f, 4, 0, cz + 6, 8, 4, stem, Skin.of(concrete(DyeColor.GREEN)));
				BlueprintTerrain.basin(f, Shape.ellipse(-4, cz + 6, 5, 4).rough(f.seed, 1, 4), 0, 2, st(Blocks.WATER));
			}
			case "soul" -> {
				BlueprintShapes.bell(f, 0, 0, cz, 11, 4.5, Skin.gradient(sk(Blocks.DEEPSLATE_BRICKS), sk(Blocks.DEEPSLATE_TILES), sk(Blocks.POLISHED_DEEPSLATE)));
				for (int a = 0; a < 8; a++) {
					double an = a * Math.PI / 4; int x = (int) Math.round(Math.cos(an) * 10), z = cz + (int) Math.round(Math.sin(an) * 10);
					for (int y = 0; y < 3; y++) f.set(x, y, z, b(Blocks.DEEPSLATE_BRICK_WALL));
					f.set(x, 3, z, b(Blocks.SOUL_LANTERN));
				}
			}
			case "wind" -> {
				for (int y = 0; y <= 22; y++) f.set(0, y, cz, y < 3 ? b(Blocks.STRIPPED_BAMBOO_BLOCK) : b(Blocks.BAMBOO_FENCE));
				for (int i = 0; i < 4; i++) {
					int y = 21 - i * 4, len = 7 - i;
					for (int x = 1; x <= len; x++) { f.set(x, y, cz, b(Blocks.BAMBOO_FENCE)); for (int dy = 1; dy <= 2; dy++) f.set(x, y - dy, cz, Blocks.WOOL.pick(i % 2 == 0 ? DyeColor.LIGHT_BLUE : DyeColor.WHITE).defaultBlockState()); }
					for (int x = -1; x >= -len; x--) { f.set(x, y, cz, b(Blocks.BAMBOO_FENCE)); for (int dy = 1; dy <= 2; dy++) f.set(x, y - dy, cz, Blocks.WOOL.pick(i % 2 == 0 ? DyeColor.WHITE : DyeColor.LIGHT_BLUE).defaultBlockState()); }
				}
				f.set(0, 23, cz, b(Blocks.END_ROD));
			}
			case "vajra" -> {
				for (int t = 0; t < 3; t++) f.fill(-9 + t * 2, t * 2, cz - 9 + t * 2, 9 - t * 2, t * 2 + 1, cz + 9 - t * 2, t % 2 == 0 ? b(Blocks.SMOOTH_SANDSTONE) : concrete(DyeColor.WHITE));
				BlueprintShapes.ball(f, 0, 6, cz, 5.5, Skin.of(concrete(DyeColor.WHITE)));
				BlueprintShapes.solid(10, 2.2).profile(Profile.taper(0.6)).skin(sk(Blocks.GOLD_BLOCK)).draw(f, 0, 16, cz);
				for (int a = 0; a < 8; a++) {
					double an = a * Math.PI / 4; int x = (int) Math.round(Math.cos(an) * 11), z = cz + (int) Math.round(Math.sin(an) * 11);
					for (int y = 0; y < 4; y++) f.set(x, y, z, concrete(y == 3 ? DyeColor.ORANGE : DyeColor.WHITE));
				}
			}
			case "cauldron" -> {
				BlueprintShapes.cauldron(f, 0, 0, cz, 6.5, Skin.gradient(sk(wax(Blocks.COPPER_BLOCK, NEW)), sk(wax(Blocks.COPPER_BLOCK, EXP)), sk(Blocks.GOLD_BLOCK)), b(Blocks.SHROOMLIGHT));
				for (int a = 0; a < 4; a++) {
					double an = a * Math.PI / 2 + Math.PI / 4; int x = (int) Math.round(Math.cos(an) * 11), z = cz + (int) Math.round(Math.sin(an) * 11);
					f.fill(x - 1, 0, z - 1, x + 1, 1, z + 1, b(Blocks.PRISMARINE_BRICKS));
					f.set(x, 2, z, b(Blocks.SOUL_CAMPFIRE));
				}
			}
			case "bagua" -> {
				for (int a = 0; a < 8; a++) {
					double an = a * Math.PI / 4; int x = (int) Math.round(Math.cos(an) * 10), z = cz + (int) Math.round(Math.sin(an) * 10);
					for (int y = 0; y < 7; y++) f.set(x, y, z, Role.PILLAR);
					f.set(x, 7, z, concrete(a % 2 == 0 ? DyeColor.BLACK : DyeColor.WHITE));
					f.set(x, 8, z, b(Blocks.LANTERN));
				}
				BlueprintShapes.spire(f, 0, 0, cz, 16, 3, sk(Blocks.OBSIDIAN));
				BlueprintShapes.ring(f, 0, 6, cz, 4, 0.9, Direction.Axis.Y, concreteSkin(DyeColor.WHITE));
			}
			case "evergreen" -> {
				Frame peach = f.with(f.pal.copy().with(Role.LOG, Blocks.CHERRY_LOG).with(Role.LEAF, Blueprint.leaves(Blocks.CHERRY_LEAVES)));
				BlueprintTrees.giant(peach, 0, 0, cz, 28, 3);
				BlueprintTerrain.basin(f, Shape.ellipse(0, cz + 9, 7, 3.5).rough(f.seed, 1, 4), 0, 2, st(Blocks.WATER));
			}
			case "starpalace" -> {
				BlueprintShapes.solid(11, 2.2).skin(sk(Blocks.PURPUR_PILLAR)).anchored().draw(f, 0, 0, cz);
				BlueprintShapes.ball(f, 0, 11, cz, 2.2, sk(Blocks.SEA_LANTERN));
				BlueprintShapes.ring(f, 0, 14, cz, 7, 0.9, Direction.Axis.X, sk(Blocks.GOLD_BLOCK));
				BlueprintShapes.ring(f, 0, 14, cz, 7, 0.9, Direction.Axis.Z, sk(Blocks.PURPUR_BLOCK));
				BlueprintShapes.ring(f, 0, 14, cz, 9, 0.9, Direction.Axis.Y, concreteSkin(DyeColor.PURPLE));
			}
			case "taijisword" -> {
				BlueprintShapes.sword(f, -6, 0, cz, 26, 2, -0.04, concreteSkin(DyeColor.BLACK), sk(Blocks.POLISHED_BLACKSTONE), sk(Blocks.POLISHED_BLACKSTONE), sk(Blocks.GOLD_BLOCK));
				BlueprintShapes.sword(f.salt(5), 6, 0, cz, 26, 2, 0.04, concreteSkin(DyeColor.WHITE), sk(Blocks.QUARTZ_BLOCK), sk(Blocks.QUARTZ_BLOCK), sk(Blocks.GOLD_BLOCK));
				BlueprintShapes.ring(f, 0, 9, cz - 2, 6, 1.1, Direction.Axis.Z, Skin.of(Role.BASE));
			}
			case "phoenix" -> {
				BlueprintShapes.solid(9, 2.4).profile(Profile.taper(0.8)).skin(sk(Blocks.RED_SANDSTONE)).anchored().draw(f, 0, 0, cz);
				Skin fire = Skin.gradient(concreteSkin(DyeColor.RED), concreteSkin(DyeColor.ORANGE), concreteSkin(DyeColor.YELLOW));
				BlueprintShapes.ball(f, 0, 9, cz, 2.6, concreteSkin(DyeColor.RED));
				BlueprintShapes.ball(f, 0, 12, cz - 3, 1.5, concreteSkin(DyeColor.ORANGE));
				BlueprintShapes.line(f, 0, 14, cz - 5, 0, 13, cz - 7, 0.9, 0.4, concreteSkin(DyeColor.YELLOW), false);
				for (int s = -1; s <= 1; s += 2) {
					BlueprintShapes.line(f, s * 2, 12, cz, s * 12, 19, cz - 2, 1.7, 0.5, fire, false);
					BlueprintShapes.line(f, s * 2, 11, cz + 1, s * 11, 14, cz + 3, 1.3, 0.4, fire, false);
				}
				BlueprintShapes.line(f, 0, 9, cz + 2, 0, 8, cz + 12, 1.5, 0.4, fire, false);
				BlueprintShapes.line(f, 0, 9, cz + 2, 4, 12, cz + 11, 1.2, 0.3, fire, false);
				BlueprintShapes.line(f, 0, 9, cz + 2, -4, 12, cz + 11, 1.2, 0.3, fire, false);
			}
			default -> {   // dragon
				BlueprintShapes.solid(16, 1.8).skin(sk(Blocks.PRISMARINE_BRICKS)).anchored().draw(f, 0, 0, cz);
				BlueprintShapes.ball(f, 0, 16, cz, 1.6, sk(Blocks.SEA_LANTERN));
				Skin scales = Skin.gradient(sk(Blocks.DARK_PRISMARINE), sk(Blocks.PRISMARINE_BRICKS), sk(Blocks.DARK_PRISMARINE));
				double px = 0, py = 0.5, pz = cz;
				for (int i = 1; i <= 16; i++) {
					double t = i / 16.0, an = t * Math.PI * 4, rad = 6.5 - t * 1.5;
					double nx = Math.cos(an) * rad, nz = cz + Math.sin(an) * rad, ny = 1 + t * 15;
					BlueprintShapes.line(f, i == 1 ? nx : px, i == 1 ? ny : py, i == 1 ? nz : pz, nx, ny, nz, 1.9 - t * 0.7, 1.9 - (t + 1 / 16.0) * 0.7, scales, false);
					px = nx; py = ny; pz = nz;
				}
				BlueprintShapes.ball(f, (int) px, (int) py + 1, (int) pz, 2.4, scales);
				BlueprintShapes.line(f, px - 1, py + 4, pz, px - 3, py + 7, pz - 2, 0.7, 0.3, sk(Blocks.GOLD_BLOCK), false);
				BlueprintShapes.line(f, px + 1, py + 4, pz, px + 3, py + 7, pz - 2, 0.7, 0.3, sk(Blocks.GOLD_BLOCK), false);
			}
		}
	}

	private static Skin concreteSkin(DyeColor c) { return Skin.of(concrete(c)); }

	/** The crown: one more thing to see in the leader's court, a smaller echo of the landmark. 21 by 21. */
	private static Piece crown(Look look) {
		int w = 21, d = 21;
		return BlueprintPieces.of("crown", w, d, (f, lot) -> {
			BlueprintPieces.pave(f, w, d, look.base.patches(3), 0);
			f.lamp(-w / 2 + 1, 0, -1); f.lamp(w - w / 2 - 2, 0, -1);
			// the emblem small, in the paving
			for (int z = -d + 2; z <= -3; z++) for (int x = -w / 2 + 2; x <= w - w / 2 - 3; x++) {
				int k = mark(look.id, (x) * 27.0 / 21.0 * 1.0, (z + d / 2.0 - 0.5) * 27.0 / 21.0);
				if (k == 0) continue;
				f.column(x, z, 0, f.pick(k == 1 ? look.a : look.b != null ? look.b : look.a, x, -1, z), 0);
			}
			bannerPole(f, look.id, -(w / 2 - 2), -2, 1, tier(lot));
			bannerPole(f, look.id, w / 2 - 2, -2, -1, tier(lot));
			f.zone("crown", "The leader's emblem court", -w / 2, 0, -d, w - w / 2 - 1, 12, -1, -1, 0, 0);
		});
	}
}
