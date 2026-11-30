package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Phase;
import com.myriadthunder.core.Qi;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The qi where a player stands: the land, the veins under it, and what cultivators have set down. */
public final class QiField {
	private QiField() {}

	/** What one look at a place finds. */
	public static final class Sample {
		public double[] dens = Qi.plain();
		public double field = 1, body = 1, mat = 1;
		public Phase top;
		public String vein, zone;
		public boolean nearBath;
		public boolean greatBath;   // 2.4.26: standing in the pool of a great bath (InfuserBlock)
		/** 2.4.22: veinless land (desert, badlands) outside every site: no natural vein reaches here, the reserve does not refill, hunger is a mortal's. */
		public boolean depleted;
		public WorldData.Site site;
		public WorldData.Zone at;
		/** 2.4.24: the share of its sect's qi the network brings this court (1 outside a sect), and whether the court's floor lifted the qi here. */
		public double deliver = 1;
		public boolean floored;
		double crystals;       // kept between looks: the crystals near the player
		int crystalAge = 999;
	}

	public static Sample sample(ServerPlayer p, Cultivator c, Sample last) {
		ServerLevel lv = p.level();
		BlockPos pos = p.blockPosition();
		Sample s = place(lv, pos, p.getX(), p.getZ(), true);
		finish(lv, pos, s, c.rootEls(), last);
		return s;
	}

	/**
	 * The land, the veins, the sects and the formations at a place (no player: crystals, mats and baths are the player's
	 * look, in {@link #finish}). network false: as before 2.4.24 (flat zone qi, no floors, no network), for the audit's comparison.
	 */
	public static Sample place(ServerLevel lv, BlockPos pos, double x, double z, boolean network) {
		Sample s = new Sample();
		Qi.Land land = lv.isLoaded(pos) ? land(lv, pos) : new Qi.Land();     // the audit asks of land not loaded: plain land there
		Qi.addLand(s.dens, land);
		if (lv.dimension() == Level.OVERWORLD) {
			WorldData data = WorldData.get(lv.getServer());
			Qi.Vein best = null;
			double bestS = 0;
			boolean veinless = veinless(land);
			if (!veinless) for (Qi.Vein v : Qi.near(data.seed, x, z)) {
				if (veinless(lv, v)) continue;                              // 2.4.22: a vein whose heart lies in veinless land is not there
				double a = v.at(x, z);
				Qi.addVein(s.dens, v, x, z);
				if (a > bestS) { bestS = a; best = v; }
			}
			double[] ambient = s.dens.clone();                                  // 2.4.24: the land's own, which a court's floor multiplies
			WorldData.Site in = data.siteAt(pos.getX(), pos.getZ());
			Sites.Tier tier = network && in != null ? Sites.tierAt(lv, pos.getX(), pos.getY(), pos.getZ()) : null;
			double deliver = tier != null ? SectNetwork.deliver(lv, tier.site(), tier.tier()) : 1;
			for (WorldData.Site site : data.sites) {
				if (site.grade < 0 || Math.abs(site.x - x) > 200 || Math.abs(site.z - z) > 200) continue;
				Qi.Vein v = veinOf(site);
				double a = v.at(x, z);
				double f = SectResources.veinFactor(site);   // 2.4.15: a sect's damaged vein gives less
				if (tier != null && site == tier.site()) f *= deliver;   // 2.4.24: inside its walls, as much as its network brings this court
				if (f >= 1) Qi.addVein(s.dens, v, x, z);
				else { double[] t = new double[s.dens.length]; Qi.addVein(t, v, x, z); for (int i = 0; i < t.length; i++) s.dens[i] += t[i] * f; a *= f; }
				if (a > bestS) { bestS = a; best = v; }
			}
			if (best != null) s.vein = best.body() ? "A tempering ground" : Data.VEIN_GRADES[best.grade()] + " " + (best.phase() == null ? "" : cap(best.phase().name()) + " ") + "qi vein";
			s.site = in;
			s.depleted = veinless && s.site == null;
			if (s.site != null) {
				s.at = s.site.zoneAt(pos.getX(), pos.getY(), pos.getZ());
				if (s.at != null) {
					s.zone = s.at.label;
					double vf = s.at.name.equals("veinrooms") ? SectResources.veinFactor(SectLife.root(data, s.site)) : 1;
					if (s.at.qi > 0) Qi.addPlain(s.dens, s.at.qi * vf * deliver);
					if (s.at.body > 0) s.dens[5] += s.at.body * vf;
				}
				// 2.4.24: never below the court's floor, which multiplies the land's own density and rises towards the heart
				if (tier != null) {
					double fl = SectNetwork.floor(tier.site(), tier.tier(), s.at, x, z, deliver);
					for (int i = 0; i < 5; i++) if (s.dens[i] < ambient[i] * fl) { s.dens[i] = ambient[i] * fl; s.floored = true; }
					s.deliver = deliver;
				}
				// between the pieces of a sect: the court you stand in (O14)
				if (s.zone == null) s.zone = SectGuide.courtLabel(lv, pos);
			}
			// formations players (or sects) have laid
			for (Long f : data.formations) {
				BlockPos fp = BlockPos.of(f);
				double dx = fp.getX() + 0.5 - x, dz = fp.getZ() + 0.5 - z, d2 = dx * dx + dz * dz;
				if (d2 >= Data.FORMATION_RADIUS * Data.FORMATION_RADIUS || Math.abs(fp.getY() - pos.getY()) > 12) continue;
				double str = formationStrength(lv, fp);
				double fall = 1 - Math.sqrt(d2) / Data.FORMATION_RADIUS;
				if (str > 0) Qi.addPlain(s.dens, str * fall * fall);
			}
		}
		return s;
	}

	/** The player's own look: crystals set down nearby, a mat under them, a bath beside them, and the field for their roots. */
	static void finish(ServerLevel lv, BlockPos pos, Sample s, List<Data.Element> root, Sample last) {
		// crystals set down nearby: looked for every other second
		if (last != null && last.crystalAge < 2) { s.crystals = last.crystals; s.crystalAge = last.crystalAge + 1; }
		else { s.crystals = crystalsNear(lv, pos); s.crystalAge = 0; }
		if (s.crystals > 0) Qi.addPlain(s.dens, s.crystals);
		s.field = Qi.field(s.dens, root);
		s.body = Qi.bodyField(s.dens, root);
		s.top = Qi.strongest(s.dens);
		// a mat under you, a bath beside you
		int m = Wares.matGrade(lv.getBlockState(pos));
		if (m < 0) m = Wares.matGrade(lv.getBlockState(pos.below()));
		if (m >= 0) s.mat = Data.MAT_MULT[m];
		for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 0, 1))) if (lv.getBlockState(q).is(Wares.BATH)) { s.nearBath = true; break; }
		s.greatBath = com.myriadthunder.block.InfuserBlock.inPool(lv, pos);
	}

	/** 2.4.22: the veinless lands (Daniel's set: desert and every badlands; the Nether and the End keep their own rules). */
	static boolean veinless(Qi.Land l) { return l.desert; }

	/** Whether a vein's heart lies in veinless land: looked up once per vein (the biome source, as siting reads it) and kept. */
	static boolean veinless(ServerLevel lv, Qi.Vein v) {
		long k = BlockPos.asLong(v.x(), 0, v.z());
		Boolean b = VEINLESS.get(k);
		if (b == null) {
			b = Sites.veinless(lv, v.x(), v.z());   // the same lookup as siting, off the chunk (Fable, 55)
			if (VEINLESS.size() > 4096) VEINLESS.clear();
			VEINLESS.put(k, b);
		}
		return b;
	}
	static final java.util.Map<Long, Boolean> VEINLESS = new java.util.HashMap<>();
	public static void clearVeinless() { VEINLESS.clear(); }

	static String cap(String s) { return s.charAt(0) + s.substring(1).toLowerCase(); }

	public static Qi.Vein veinOf(WorldData.Site site) {
		Phase ph = null;
		if (site.phase != null) try { ph = Phase.valueOf(site.phase); } catch (IllegalArgumentException ignored) {}
		return new Qi.Vein(site.x, site.z, site.grade, ph, site.body);
	}

	static Qi.Land land(ServerLevel lv, BlockPos pos) {
		Qi.Land l = new Qi.Land();
		Holder<Biome> b = lv.getBiome(pos);
		l.nether = b.is(BiomeTags.IS_NETHER);
		l.jungle = b.is(BiomeTags.IS_JUNGLE);
		l.forest = b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || b.is(Biomes.CHERRY_GROVE) || b.is(Biomes.MANGROVE_SWAMP);
		l.glacier = b.is(Biomes.ICE_SPIKES) || b.is(Biomes.FROZEN_PEAKS) || b.is(Biomes.JAGGED_PEAKS) || b.is(Biomes.SNOWY_SLOPES) || b.is(Biomes.GROVE) || b.is(Biomes.SNOWY_PLAINS)
			|| b.is(Biomes.SNOWY_TAIGA) || b.is(Biomes.FROZEN_RIVER) || b.is(Biomes.FROZEN_OCEAN) || b.is(Biomes.DEEP_FROZEN_OCEAN) || b.is(Biomes.SNOWY_BEACH);
		l.desert = b.is(Biomes.DESERT) || b.is(BiomeTags.IS_BADLANDS);
		l.plains = b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS) || b.is(Biomes.MEADOW) || b.is(BiomeTags.IS_SAVANNA);
		if (lv.dimension() == Level.OVERWORLD) {
			boolean cave = b.is(Biomes.DRIPSTONE_CAVES) || b.is(Biomes.LUSH_CAVES) || b.is(Biomes.DEEP_DARK) || b.is(Biomes.SULFUR_CAVES);
			l.underground = cave || (!lv.canSeeSky(pos.above()) && pos.getY() < lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 6);
			l.village = lv.isCloseToVillage(pos, 2);
		}
		return l;
	}

	/** Qi from the crystals within reach: the strongest in full, each after it for less. */
	static double crystalsNear(ServerLevel lv, BlockPos at) {
		int R = Data.CRYSTAL_RADIUS;
		double[] found = new double[16];
		int n = 0;
		BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
		for (int dy = -4; dy <= 4; dy++) for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
			q.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
			BlockState st = lv.getBlockState(q);
			if (st.isAir()) continue;
			int g = Wares.crystalGrade(st), vg = g < 0 ? Wares.veinGrade(st) : -1;
			if (g < 0 && vg < 0) continue;
			double d = Math.sqrt(dx * dx + dz * dz + dy * dy);
			// vein stone, natural or laid by hand, gives more than a loose crystal of its grade
			double v = (g >= 0 ? Data.CRYSTAL_QI[g] : Data.CRYSTAL_QI[vg] * Data.VEIN_STONE) * Math.max(0, 1 - d / (R + 1.0));
			if (v <= 0) continue;
			if (n < found.length) found[n++] = v;
			else { int lo = 0; for (int i = 1; i < n; i++) if (found[i] < found[lo]) lo = i; if (v > found[lo]) found[lo] = v; }
		}
		if (n == 0) return 0;
		Arrays.sort(found, 0, n);
		double[] desc = new double[n];
		for (int i = 0; i < n; i++) desc[i] = found[n - 1 - i];
		return Qi.stack(desc, Math.min(n, 8));
	}

	/* ------------------------------------------------------------------ formations */

	private static final Map<Long, double[]> FORMATION_CACHE = new HashMap<>(); // pos -> {strength, game time, crystals}

	public static void formationPlaced(ServerLevel lv, BlockPos pos) {
		if (lv.dimension() != Level.OVERWORLD) return;
		WorldData d = WorldData.get(lv.getServer());
		long k = pos.asLong();
		if (!d.formations.contains(k)) { d.formations.add(k); d.touch(); }
		FORMATION_CACHE.remove(k);
	}

	public static void formationRemoved(ServerLevel lv, BlockPos pos) {
		if (lv.dimension() != Level.OVERWORLD) return;
		WorldData d = WorldData.get(lv.getServer());
		if (d.formations.remove((Long) pos.asLong())) d.touch();
		FORMATION_CACHE.remove(pos.asLong());
	}

	static double[] formation(ServerLevel lv, BlockPos core) {
		long k = core.asLong(), now = lv.getGameTime();
		double[] c = FORMATION_CACHE.get(k);
		if (c != null && now - c[1] < 100) return c;
		double[] out = {0, now, 0};
		if (lv.isLoaded(core) && lv.getBlockState(core).is(Wares.FORMATION)) {
			double[] found = new double[Data.FORMATION_MAX];
			int n = 0, all = 0;
			for (BlockPos q : BlockPos.betweenClosed(core.offset(-3, -1, -3), core.offset(3, 1, 3))) {
				int g = Wares.crystalGrade(lv.getBlockState(q));
				if (g < 0) continue;
				all++;
				double v = Data.CRYSTAL_QI[g];
				if (n < found.length) found[n++] = v;
				else { int lo = 0; for (int i = 1; i < n; i++) if (found[i] < found[lo]) lo = i; if (v > found[lo]) found[lo] = v; }
			}
			out[2] = all;
			if (n >= Data.FORMATION_MIN) {
				Arrays.sort(found, 0, n);
				double[] desc = new double[n];
				for (int i = 0; i < n; i++) desc[i] = found[n - 1 - i];
				out[0] = Data.FORMATION_MULT * Qi.stack(desc, n);
			}
		}
		FORMATION_CACHE.put(k, out);
		return out;
	}

	static double formationStrength(ServerLevel lv, BlockPos core) { return formation(lv, core)[0]; }

	public static void describeFormation(ServerPlayer p, ServerLevel lv, BlockPos core) {
		formationPlaced(lv, core);
		double[] f = formation(lv, core);
		String text = f[0] > 0
			? String.format("Qi Gathering Formation: %d crystals, qi density +%.2f at the core, fading over %d blocks.", (int) f[2], f[0], Data.FORMATION_RADIUS)
			: "The formation sleeps. Set " + Data.FORMATION_MIN + " to " + Data.FORMATION_MAX + " qi crystals within three blocks of the core (" + (int) f[2] + " so far).";
		p.sendOverlayMessage(Component.literal(text).withStyle(f[0] > 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
		ServerLogic.sendView(p, false);
	}
}
