package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Methods;
import com.myriadthunder.core.Pavilion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The scripture pavilion in the world (2.4.13): a shelf lists its floor's methods (Pavilion), copying runs while the
 * disciple stays on that floor, and the slip is read with a right-click. Copies under way are not saved: a copy cut
 * short by leaving costs nothing, so a logout costs nothing either.
 */
public final class ScripturePavilion {
	private ScripturePavilion() {}

	static final String P = Lang.NS;

	/** A copy under way: the method, where it is being copied (site and zone), and the seconds left. */
	static final class Copy {
		final String canon, site, zone;
		int left;
		Copy(String canon, String site, String zone, int left) { this.canon = canon; this.site = site; this.zone = zone; this.left = left; }
	}

	static final Map<UUID, Copy> NOW = new HashMap<>();

	public static void clear() { NOW.clear(); }

	/** The method being copied by this player, or null. */
	public static String copying(ServerPlayer p) { Copy c = NOW.get(p.getUUID()); return c == null ? null : c.canon; }

	/** The jade slip's right-click (Sonnet's JadeSlipItem) reads through here. */
	public static void init() { com.myriadthunder.JadeSlipItem.READER = ScripturePavilion::read; }

	/** The floor's rank of a library zone: "library2" keeps the core disciples' scriptures; a bare "library" (older plans) keeps all, -1. */
	static int floorOf(WorldData.Zone zn) {
		String n = zn.name.substring("library".length());
		try { return n.isEmpty() ? -1 : Pavilion.floorRank(Integer.parseInt(n)); } catch (NumberFormatException e) { return -1; }
	}

	/** The library zone at a place of a sect, or null. */
	static WorldData.Zone libraryAt(WorldData.Site s, BlockPos pos) {
		WorldData.Zone zn = s.zoneAt(pos.getX(), pos.getY(), pos.getZ());
		if (zn == null) zn = s.zoneAt(pos.getX(), pos.getY() + 1, pos.getZ());
		return zn != null && zn.name.startsWith("library") ? zn : null;
	}

	/** A bookcase or lectern is used: when it stands on a floor of a sect's library, it is that floor's shelf. */
	public static boolean shelfAt(ServerPlayer p, BlockPos pos) {
		if (!People.overworld(p)) return false;
		WorldData d = WorldData.peek();
		WorldData.Site s = d == null ? null : d.siteAt(pos.getX(), pos.getZ());
		if (s == null || !"sect".equals(s.kind) || libraryAt(s, pos) == null) return false;
		SectLife.station(p, pos, "scripture_shelf");
		return true;
	}

	/** A shelf is used: the floor's catalogue, each with what copying it costs and why it cannot be copied yet. */
	public static void shelf(ServerPlayer p, WorldData.Site s, BlockPos pos) {
		Cultivator c = ServerLogic.get(p);
		WorldData.Zone zn = libraryAt(s, pos);
		if (zn == null) zn = libraryAt(s, p.blockPosition());
		String zone = zn == null ? "library" : zn.name;
		int rank = zn == null ? -1 : floorOf(zn);
		List<Data.Canon> l = new java.util.ArrayList<>();
		if (rank >= 0) l.addAll(Pavilion.shelf(c.sect, rank));
		else for (int r = 0; r <= Math.min(Data.RANK_GRAND, c.rank); r++) l.addAll(Pavilion.shelf(c.sect, r));
		String title = zn == null ? Lang.dk(P + "pavilion.title", "Library pavilion") : zn.label;
		SectLife.Talk t = new SectLife.Talk(title, rank >= 0 ? Lang.dk(P + "pavilion.floor", "%s: the scriptures kept for %s.", Data.sect(c.sect).name(), Lang.k(P + "pavilion.rank." + rank)) : null);
		Copy cur = NOW.get(p.getUUID());
		if (cur != null) t.say(Lang.dk(P + "pavilion.copy.left", "Copying the %s: %s s left.", Data.canon(cur.canon).name(), cur.left));
		if (l.isEmpty()) t.say(Lang.dk(P + "pavilion.empty", "The shelves of this floor hold nothing for your sect."));
		else t.say(Lang.dk(P + "pavilion.shelf", "Pick a scripture to copy to a jade slip. Stay on this floor while you copy; the contribution is paid when the slip is done."));
		for (Data.Canon C : l) {
			String why = Pavilion.whyNotCopy(c, C);
			if (why == null && cur != null) why = Lang.dk(P + "pavilion.copy.busy", "You are copying the %s already.", Data.canon(cur.canon).name());
			String label = Lang.dk(P + "pavilion.copy", "Copy the %s: %s contribution, %s min", C.name(), Math.round(C.cost()), Pavilion.copySec(C.rank()) / 60);
			t.opt(label, why == null ? C.note() : why, why == null, q -> start(q, s, zone, C));
		}
		SectLife.show(p, t);
	}

	static void start(ServerPlayer p, WorldData.Site s, String zone, Data.Canon C) {
		Cultivator c = ServerLogic.get(p);
		String why = Pavilion.whyNotCopy(c, C);
		if (why == null && NOW.containsKey(p.getUUID())) why = Lang.dk(P + "pavilion.copy.busy", "You are copying the %s already.", Data.canon(NOW.get(p.getUUID()).canon).name());
		if (why != null) { ServerLogic.say(p, why); return; }
		int sec = Pavilion.copySec(C.rank());
		NOW.put(p.getUUID(), new Copy(C.id(), s.id, zone, sec));
		ServerLogic.say(p, Lang.dk(P + "pavilion.copy.start", "You lay out a blank slip and begin to copy the %s. Stay on this floor for %s min.", C.name(), sec / 60));
	}

	/** Once a second: every copy under way runs on while its copier stays on the floor. */
	public static void tick(MinecraftServer server) {
		if (NOW.isEmpty() || server.getTickCount() % 20 != 13) return;
		WorldData d = WorldData.peek();
		NOW.entrySet().removeIf(e -> {
			ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
			if (p == null || d == null) return true;
			Copy cp = e.getValue();
			WorldData.Site s = d.site(cp.site);
			WorldData.Zone zn = s == null || p.level() != server.overworld() ? null : s.zoneAt(p.getBlockX(), p.getBlockY(), p.getBlockZ());
			if (zn == null || !zn.name.equals(cp.zone)) {
				ServerLogic.say(p, Lang.dk(P + "pavilion.copy.lost", "You leave the floor, and the half-copied slip crumbles. Nothing is paid."));
				return true;
			}
			if (--cp.left > 0) return false;
			done(p, cp);
			return true;
		});
	}

	static void done(ServerPlayer p, Copy cp) {
		Cultivator c = ServerLogic.get(p);
		Data.Canon C = Data.canon(cp.canon);
		String why = Pavilion.whyNotCopy(c, C);
		if (why != null) { ServerLogic.say(p, why); return; }
		c.merit -= C.cost();
		ServerLogic.give(p, ModContent.jadeSlip(Methods.ofCanon(C.id()), c.sect, C.rank()));
		ServerLogic.say(p, Lang.dk(P + "pavilion.copy.done", "The slip is done: the %s, sealed to your sect. Contribution -%s. Right-click it to read it.", C.name(), Math.round(C.cost())));
	}

	/** A slip is read: true when it is used up (learnt), false when it refuses (the reason is told). */
	public static boolean read(ServerPlayer p, ItemStack st) {
		ModContent.Technique t = ModContent.slipOf(st);
		if (t == null) return false;
		Cultivator c = ServerLogic.get(p);
		if (!c.created) return false;
		String why = Pavilion.whyNotRead(c, t.method(), t.sect(), t.minRank());
		if (why != null) { ServerLogic.say(p, why); return false; }
		Pavilion.read(c, t.method());
		Methods.Method m = Methods.get(t.method());
		ServerLogic.say(p, Lang.dk(P + "pavilion.read", "You read the slip, and the %s settles into you. The slip's light goes out.", m.name()));
		return true;
	}
}
