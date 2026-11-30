package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 2.4.18: the Wanderer's Journal (Sonnet's item, found by its id). The places live with the player (Cultivator.known
 * for sects, Cultivator.places for the rest, peakKnown for the grand tournament's peak), so a lost journal loses
 * nothing. Use: the list, nearest first, each with its bearing and distance, and the way lit toward it. In the off
 * hand: a bearing to the nearest recorded place on the action bar.
 */
public final class Journal {
	private Journal() {}

	public static final String P = Lang.NS + "journal.";
	public static final String ID = "myriadthunder:wanderers_journal";
	/** Places listed at most, and how far the lit way reaches toward a far place. */
	public static final int LIST = 12, REACH = 160;

	public static void init() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack st = player.getItemInHand(hand);
			if (!is(st)) return InteractionResult.PASS;
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
			open(p);
			return InteractionResult.SUCCESS;
		});
	}

	public static boolean is(ItemStack st) { return !st.isEmpty() && ID.equals(BuiltInRegistries.ITEM.getKey(st.getItem()).toString()); }

	/** The first token a player is given comes with a journal (once; a lost one is crafted again). */
	public static void first(ServerPlayer p, Cultivator c) {
		if (c.journalGiven) return;
		var item = BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.parse(ID));
		if (item.isEmpty()) return;
		c.journalGiven = true;
		ServerLogic.give(p, new ItemStack(item.get()));
	}

	/** A site entered (SectLife.watch): towns, cities, families and the peak are written in the journal. */
	public static void found(Cultivator c, WorldData.Site s) {
		if (s == null || "sect".equals(s.kind) || "camp".equals(s.kind)) return;
		if (!c.places.contains(s.id)) c.places.add(s.id);
		if ("peak".equals(s.kind)) c.peakKnown = true;
	}

	/** The recorded places, as sites, in the overworld order of the data. A hidden sect appears only once found. */
	public static List<WorldData.Site> places(WorldData d, Cultivator c) {
		List<WorldData.Site> out = new ArrayList<>();
		if (d == null) return out;
		for (WorldData.Site s : d.sites) {
			boolean has = "sect".equals(s.kind) ? s.sect != null && (c.known.contains(s.sect) || s.sect.equals(c.sect))
				: "peak".equals(s.kind) ? c.peakKnown || c.places.contains(s.id)
				: c.places.contains(s.id);
			if (has) out.add(s);
		}
		return out;
	}

	/** A place's name, encoded. */
	static String name(WorldData.Site s) { return s.sect != null && "sect".equals(s.kind) ? Lang.k(Lang.NS + "sect." + s.sect) : s.name; }

	public static void open(ServerPlayer p) {
		Cultivator c = ServerLogic.get(p);
		WorldData d = SectLife.data(p);
		List<WorldData.Site> all = places(d, c);
		all.sort(Comparator.comparingDouble(s -> dist(p, s)));
		SectLife.Talk t = new SectLife.Talk(Lang.k(P + "title"), Lang.k(P + "count", all.size()));
		if (p.level().dimension() != Level.OVERWORLD) t.say(Lang.k(P + "elsewhere"));
		else if (all.isEmpty()) t.say(Lang.k(P + "empty"));
		else t.say(Lang.k(P + "intro"));
		if (p.level().dimension() == Level.OVERWORLD) for (int i = 0; i < Math.min(LIST, all.size()); i++) {
			WorldData.Site s = all.get(i);
			t.opt(Lang.k(P + "line", name(s), Lang.k(P + "kind." + kind(s)), WorldData.direction(p.getX(), p.getZ(), s.x, s.z)), null, true, q -> lead(q, s));
		}
		Storylines.journal(p, c, t);   // 2.4.37: the stories begun
		SectLife.show(p, t);
	}

	static String kind(WorldData.Site s) {
		return switch (s.kind) { case "sect", "town", "city", "family", "peak", "hermitage", "inheritance" -> s.kind; default -> "place"; };
	}

	static double dist(ServerPlayer p, WorldData.Site s) { return Math.hypot(s.x - p.getX(), s.z - p.getZ()); }

	/** Light the way toward a place: the first REACH blocks of the straight line, at the ground. */
	static void lead(ServerPlayer p, WorldData.Site s) {
		ServerLevel lv = p.level();
		double dx = s.x - p.getX(), dz = s.z - p.getZ(), len = Math.hypot(dx, dz);
		List<double[]> pts = new ArrayList<>();
		for (double i = 2; i <= Math.min(REACH, len); i += 2) {
			int x = (int) Math.floor(p.getX() + dx * i / len), z = (int) Math.floor(p.getZ() + dz * i / len);
			int y = lv.getChunkSource().getChunkNow(x >> 4, z >> 4) != null ? lv.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : (int) p.getY();
			pts.add(new double[]{x + 0.5, y + 0.4, z + 0.5});
		}
		SectGuide.TRAILS.put(p.getUUID(), new SectGuide.Trail(pts, lv.getGameTime() + SectGuide.TRAIL));
		SectLife.note(p, Lang.k(P + "title"), Lang.k(P + "answer", name(s), WorldData.direction(p.getX(), p.getZ(), s.x, s.z)));
	}

	/** Every two seconds: a journal in the off hand shows the bearing to the nearest recorded place. */
	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 40 != 0) return;
		for (ServerPlayer p : ServerLogic.players(server)) {
			if (p.level().dimension() != Level.OVERWORLD || !is(p.getItemInHand(InteractionHand.OFF_HAND))) continue;
			Cultivator c = ServerLogic.get(p);
			WorldData.Site best = null;
			double bd = Double.MAX_VALUE;
			for (WorldData.Site s : places(SectLife.data(p), c)) { double dd = dist(p, s); if (dd < bd) { bd = dd; best = s; } }
			if (best == null) continue;
			p.sendOverlayMessage(com.myriadthunder.V6Logic.of(Lang.k(P + "bearing", name(best), WorldData.direction(p.getX(), p.getZ(), best.x, best.z))));
		}
	}
}
