package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Relations;
import com.myriadthunder.core.Resources;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A sect's resources in the world (2.4.15): once a day each sect's spirit vein, herb fields and beast garden produce
 * into its ledger (Resources), which the vault's goods shelf sells from (SectTrade). In a war, a skirmish whose raiders
 * are not all felled gets through: half a day's herbs are trampled and the vein is struck. Disciples may tend the
 * fields, feed the beasts and mend the vein as missions.
 */
public final class SectResources {
	private SectResources() {}

	static final String P = Lang.NS;

	static String sect(String id) { return Lang.k(P + "sect." + id); }

	/** The ledger of a sect's site, made the first time it is asked for. */
	public static Resources.Ledger ledger(WorldData.Site s) {
		if (s.res == null) s.res = Resources.fresh();
		Resources.fix(s.res);
		return s.res;
	}

	static long area(WorldData.Zone z) { return (long) (z.x1 - z.x0 + 1) * (z.z1 - z.z0 + 1); }

	static boolean fieldZone(WorldData.Zone z) { return z.name.startsWith("farm_") || z.name.equals("herbs"); }

	/** What a sect has to produce with, from its zones and its roster. */
	public static Resources.Means means(WorldData.Site s) {
		Resources.Means m = new Resources.Means();
		m.grade = s.grade;
		if (!s.homes || s.zones.isEmpty()) {
			// a sect no one has been near: its plan is not drawn up yet, so it counts as a usual one
			m.field = Resources.REF_FIELD; m.garden = Resources.REF_GARDEN; m.herbKeepers = 1; m.beastKeepers = 1;
			return m;
		}
		for (WorldData.Zone z : s.zones) {
			if (z.name.startsWith("farm_")) m.field += area(z);
			else if (z.name.equals("herbs")) m.garden += area(z);
		}
		m.grade = s.grade;
		for (Roster.Member r : s.roster) {
			if ("farmer".equals(r.role)) { m.farmerPosts++; if (!r.dead) m.farmers++; }
			else if ("herbs".equals(r.role) && !r.dead) m.herbKeepers++;
			else if ("beastkeeper".equals(r.role) && !r.dead) m.beastKeepers++;
		}
		return m;
	}

	static boolean home(WorldData.Site s) { return s.kind.equals("sect") && s.sect != null && s.parent == null; }

	/** A new day (SectRelations.daily, before the truces): raids are counted, then every sect produces. */
	public static void daily(WorldData d, long day) {
		for (WorldData.Site s : d.sites) {
			if (!home(s)) continue;
			Resources.Ledger l = ledger(s);
			if (l.day >= day) continue;
			Resources.day(l, means(s), day);
		}
	}

	/**
	 * A siege raid at the gate has run its five minutes (Director.wars) with raiders still standing, or with nobody left
	 * there to fight them: they get through to the besieged sect's fields and vein. Raids on the camps never reach it (2.4.16).
	 */
	public static void raidThrough(MinecraftServer server, WorldData d, String raiders, String markerId) {
		Relations.War w = Relations.warOf(d.sectWars, raiders);
		if (w == null || markerId == null || !markerId.startsWith("siege-" + Integer.toHexString(DirectorCore.pair(w.a, w.b).hashCode()) + "-") || w.siege == null || !raiders.equals(w.foe(w.siege))) return;   // 2.4.16: only a siege at the gate reaches the vein
		String victim = w.foe(raiders);
		WorldData.Site s = Sites.homeOf(d, victim);
		if (s == null || !home(s)) return;
		long day = Schedule.day(server.overworld().getOverworldClockTime());
		Resources.Ledger l = ledger(s);
		Resources.raid(l, day, raiders);
		d.touch();
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (!victim.equals(ServerLogic.get(p).sect)) continue;
			ServerLogic.say(p, Lang.dk(P + "res.raided", "Raiders of the %s were not driven from our gate: they got through to our fields and struck the spirit vein (%s%% whole). Hold the gate, and mend the vein.", sect(raiders), Math.round(l.health * 100)));
		}
	}

	/* ------------------------------------------------------------------ the shelf */

	/** Whole units of a goods line on the shelf, or -1 if the line is not produced. */
	public static int units(WorldData.Site s, String key) {
		int i = Resources.index(key);
		return i < 0 ? -1 : Resources.units(ledger(s), i);
	}

	static boolean take(WorldData.Site s, String key) {
		int i = Resources.index(key);
		return i >= 0 && Resources.take(ledger(s), i);
	}

	/** The stores, as the steward tells them, and for the Cultivation screen. */
	public static List<String> lines(String sect) {
		List<String> out = new ArrayList<>();
		WorldData d = WorldData.peek();
		WorldData.Site s = d == null || sect == null ? null : Sites.homeOf(d, sect);
		if (s == null || !home(s)) return out;
		Resources.Ledger l = ledger(s);
		long day = l.day < 0 ? 0 : l.day;
		out.add(Lang.dk(P + "res.season.line", "Season: %s", Lang.k(Resources.season(day + 1).key())));
		if (s.grade >= 0) out.add(Lang.dk(s.body ? P + "res.ground.line" : P + "res.vein.line", s.body ? "Tempering ground: %s%% whole" : "Spirit vein: %s%% whole", Math.round(l.health * 100)));
		double b = Resources.blessing(l, day);
		if (s.grade >= 0 && b > 0) out.add(Lang.dk(P + "res.blessed.line", "A champion's blessing: +%s%% qi for %s more days", Math.round(b * 100), l.blessUntil - day + 1));
		for (int i = 0; i < Resources.KEYS.length; i++) {
			if (i >= Resources.LOW && s.grade < 0) continue;
			out.add(Lang.dk(P + "res.line", "%s: %s in store (+%s a day)", Lang.k(P + "res.key." + Resources.KEYS[i]), Resources.units(l, i), String.format(java.util.Locale.ROOT, "%.1f", l.last[i])));
		}
		return out;
	}

	/* ------------------------------------------------------------------ missions */

	/** Work for the sect's producers on the board. */
	public static void offer(ServerPlayer p, Cultivator c, Rules.D d, SectLife.Talk t) {
		WorldData wd = WorldData.peek();
		if (wd == null || c.sect == null || c.mission != null) return;
		WorldData.Site s = Sites.homeOf(wd, c.sect);
		if (s == null || !home(s)) return;
		// 2.4.17: tending and feeding are posted on the board now
		if (s.grade >= 0 && ledger(s).health < 1 - 1e-9) opt(t, d, Data.MEND_MISSION);
	}

	static void opt(SectLife.Talk t, Rules.D d, Data.MissionKind k) {
		t.opt(Lang.dk(P + "res.mission." + k.id(), switch (k.id()) { case "tend" -> "Tend the fields (+%s)"; case "feed" -> "Feed the beasts (+%s)"; default -> "Mend the spirit vein (+%s)"; }, Math.round(Rules.missionReward(d, k))),
			Lang.dk(P + "res.mission." + k.id() + ".tip", switch (k.id()) {
				case "tend" -> "Harvest %s ripe crops in the sect's farms and herb gardens: right-click them. Each one fills the stores.";
				case "feed" -> "Feed %s of the sect's beasts with spirit herbs or wheat: right-click them with it in hand.";
				default -> "Sit in the vein rooms for %s seconds and pour your qi into the vein. The mission opens the rooms to you.";
			}, k.need()), true, q -> {
				String why = Rules.takeMission(ServerLogic.get(q), k.id());
				if (why != null) ServerLogic.say(q, why);
				SectLife.missions(q);
			});
	}

	static boolean holds(Cultivator c, String kind) { return c.mission != null && kind.equals(c.mission.kind) && c.mission.have < c.mission.need; }

	/** The player's own sect's site that holds this place, or null. */
	static WorldData.Site own(Cultivator c, BlockPos pos) {
		WorldData wd = WorldData.peek();
		if (wd == null || c.sect == null) return null;
		WorldData.Site s = SectLife.root(wd, wd.siteAt(pos.getX(), pos.getZ()));
		return s != null && home(s) && c.sect.equals(s.sect) ? s : null;
	}

	/** Right-click a ripe crop in a farm or herb garden on the tend mission: it is cut back and the stores fill. */
	public static InteractionResult useBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || level.isClientSide()) return InteractionResult.PASS;
		Cultivator c = ServerLogic.get(p);
		if (!holds(c, "tend")) return InteractionResult.PASS;
		BlockPos pos = hit.getBlockPos();
		BlockState st = level.getBlockState(pos);
		IntegerProperty age = age(st);
		if (age == null) return InteractionResult.PASS;
		WorldData.Site s = own(c, pos);
		if (s == null) return InteractionResult.PASS;
		WorldData.Zone z = s.zoneAt(pos.getX(), pos.getY(), pos.getZ());
		if (z == null || !fieldZone(z)) return InteractionResult.PASS;
		int max = age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
		if (st.getValue(age) < max) { SectLife.bar(p, Lang.plain(Lang.dk(P + "res.unripe", "Not ripe yet.")), ChatFormatting.GRAY); return InteractionResult.SUCCESS; }
		level.setBlock(pos, st.setValue(age, 0), Block.UPDATE_ALL);
		((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0);
		level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1, 1);
		Resources.crop(ledger(s));
		WorldData.peek().touch();
		Rules.missionProgress(c, "tend", 1);
		progress(p, c);
		return InteractionResult.SUCCESS;
	}

	/** A crop's age, if it has one. */
	static IntegerProperty age(BlockState st) {
		for (Property<?> pr : st.getProperties()) if (pr instanceof IntegerProperty ip && pr.getName().equals("age")) return ip;
		return null;
	}

	static final Map<UUID, Long> FED = new HashMap<>();
	/** A beast fed is not hungry again for a minute. */
	static final long FED_TICKS = 1200;

	public static void clear() { FED.clear(); }

	/** Right-click one of the sect's beasts with spirit herbs or wheat on the feed mission. */
	public static InteractionResult useEntity(Player player, Level level, InteractionHand hand, Entity e, EntityHitResult hit) {
		if (!(player instanceof ServerPlayer p) || level.isClientSide()) return InteractionResult.PASS;
		Cultivator c = ServerLogic.get(p);
		if (!holds(c, "feed") || !e.entityTags().contains(Sites.TAG)) return InteractionResult.PASS;
		WorldData.Site s = own(c, e.blockPosition());
		if (s == null) return InteractionResult.PASS;
		ItemStack held = p.getItemInHand(hand);
		if (!food(held)) { SectLife.bar(p, Lang.plain(Lang.dk(P + "res.nofood", "The beast sniffs your empty hand. Bring spirit herbs or wheat.")), ChatFormatting.GRAY); return InteractionResult.SUCCESS; }
		long now = level.getGameTime();
		Long last = FED.get(e.getUUID());
		if (last != null && now - last < FED_TICKS) { SectLife.bar(p, Lang.plain(Lang.dk(P + "res.full", "This one has eaten. Try another.")), ChatFormatting.GRAY); return InteractionResult.SUCCESS; }
		FED.put(e.getUUID(), now);
		held.shrink(1);
		((ServerLevel) level).sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 3, 0.3, 0.2, 0.3, 0);
		level.playSound(null, e.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1, 1);
		Resources.beast(ledger(s));
		WorldData.peek().touch();
		Rules.missionProgress(c, "feed", 1);
		progress(p, c);
		return InteractionResult.SUCCESS;
	}

	static boolean food(ItemStack st) {
		if (st.isEmpty()) return false;
		if (st.is(Items.WHEAT) || st.is(Items.HAY_BLOCK)) return true;
		Data.Ingredient g = ModContent.ingredientOf(st);
		return g == Data.Ingredient.HERB_COMMON || g == Data.Ingredient.HERB_RARE;
	}

	static void progress(ServerPlayer p, Cultivator c) {
		if (c.mission == null) return;
		if (Rules.missionDone(c)) ServerLogic.say(p, Lang.dk(P + "res.done", "The work is done. Hand the mission in at the pavilion."));
		else SectLife.bar(p, Lang.plain(Lang.dk(P + "res.progress", "%s of %s", c.mission.have, c.mission.need)), ChatFormatting.GREEN);
	}

	/** May a member enter this zone above their rank? Only the vein rooms, on the mend mission. */
	static boolean mayEnter(Cultivator c, WorldData.Zone z) { return z != null && z.name.equals("veinrooms") && holds(c, "mend"); }

	/** In their own sect's grounds (SectLife.watch, every half second): in the vein rooms on the mend mission, a second's work. */
	static void watch(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone z) {
		if (z == null || !z.name.equals("veinrooms") || !holds(c, "mend") || p.level().getGameTime() % 20 >= 10) return;
		Rules.missionProgress(c, "mend", 1);
		((ServerLevel) p.level()).sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 4, 0.4, 0.4, 0.4, 0.5);
		if (Rules.missionDone(c)) {
			Resources.Ledger l = ledger(s);
			Resources.mend(l);
			WorldData.peek().touch();
			ServerLogic.say(p, Lang.dk(P + "res.mended", "The vein drinks your qi and runs stronger (%s%% whole). Hand the mission in at the pavilion.", Math.round(l.health * 100)));
		} else if (c.mission.have % 10 == 0) SectLife.bar(p, Lang.plain(Lang.dk(P + "res.mending", "You pour qi into the vein: %s of %s seconds", c.mission.have, c.mission.need)), ChatFormatting.AQUA);
	}

	/* ------------------------------------------------------------------ density and the vein heart */

	/** How much of its qi a site's own vein gives now (QiField): all of it, unless a sect's vein is damaged. */
	public static double veinFactor(WorldData.Site s) {
		if (s.res == null || !home(s)) return 1;
		return Resources.veinFactor(s.res.health) * (1 + Resources.blessing(s.res, s.res.day));
	}

	/** 2.4.16: a tournament champion's sect has its vein blessed. Every member hears of it. */
	public static void bless(MinecraftServer server, String sect, double by, int days, String champion) {
		WorldData d = WorldData.peek();
		WorldData.Site s = d == null || sect == null ? null : Sites.homeOf(d, sect);
		if (s == null || !home(s)) return;
		Resources.Ledger l = ledger(s);
		long day = Schedule.day(server.overworld().getOverworldClockTime());
		if (!Resources.bless(l, by, days, day)) return;
		d.touch();
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (!sect.equals(ServerLogic.get(p).sect)) continue;
			ServerLogic.say(p, Lang.dk(P + "res.blessed", "%s has won the tournament for the sect! Heaven smiles on our spirit vein: its qi runs %s%% stronger for %s days.", champion, Math.round(by * 100), days));
		}
	}

	static final Identifier HEART = Identifier.fromNamespaceAndPath("myriadthunder", "vein_heart");

	/** Every five seconds: the vein heart of a sect near a player shows the vein's health (Sonnet's block, state `health` 0 to 3) and, while a champion's blessing holds, burns gold (`blessed`, 2.4.16). */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 41) return;
		WorldData d = WorldData.peek();
		if (d == null || !d.placed) return;
		Block heart = BuiltInRegistries.BLOCK.getValue(HEART);
		if (heart == null || heart == net.minecraft.world.level.block.Blocks.AIR) return;
		ServerLevel lv = server.overworld();
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level() != lv) continue;
			WorldData.Site s = SectLife.root(d, d.siteAt(p.getBlockX(), p.getBlockZ()));
			if (s == null || !home(s)) continue;
			Blueprint b = Sites.planSoon(s);
			List<int[]> at = b == null ? null : b.posts.get("vein_heart");
			if (at == null) continue;
			int want = (int) Math.round(ledger(s).health * 3);
			boolean blessed = Resources.blessing(ledger(s), Schedule.day(lv.getOverworldClockTime())) > 0;   // 2.4.16: a champion's blessing burns gold
			for (int[] q : at) {
				BlockPos pos = new BlockPos(q[0], q[1], q[2]);
				if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 96 * 96 || !lv.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) continue;
				BlockState st = lv.getBlockState(pos);
				if (!st.is(heart)) continue;
				BlockState to = st;
				IntegerProperty h = health(st);
				if (h != null && h.getPossibleValues().contains(want)) to = to.setValue(h, want);
				if (to.hasProperty(com.myriadthunder.block.VeinHeartBlock.BLESSED)) to = to.setValue(com.myriadthunder.block.VeinHeartBlock.BLESSED, blessed);
				if (to != st) lv.setBlock(pos, to, Block.UPDATE_ALL);
			}
		}
	}

	static IntegerProperty health(BlockState st) {
		for (Property<?> pr : st.getProperties()) if (pr instanceof IntegerProperty ip && pr.getName().equals("health")) return ip;
		return null;
	}
}
