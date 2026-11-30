package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Halls;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Who is whose personal disciple (2.4.13), kept with the world so an elder's three places (Halls.MAX_DISCIPLES) hold
 * while their disciples are away. A disciple's own record (Cultivator.master) is the truth: a list entry whose player is
 * here and no longer bound to that master is dropped whenever it is looked at.
 */
public final class SectMasters {
	private SectMasters() {}

	static List<String> of(WorldData d, String master) {
		if (d.disciples == null) d.disciples = new java.util.HashMap<>();
		return d.disciples.computeIfAbsent(master, k -> new ArrayList<>());
	}

	/** How many personal disciples this master has now. */
	public static int count(MinecraftServer server, String master) {
		WorldData d = WorldData.peek();
		if (d == null) return 0;
		List<String> l = of(d, master);
		l.removeIf(u -> {
			ServerPlayer p = server.getPlayerList().getPlayer(java.util.UUID.fromString(u));
			return p != null && !master.equals(ServerLogic.get(p).master);
		});
		return l.size();
	}

	public static void bind(ServerPlayer p, String master) {
		WorldData d = WorldData.peek();
		if (d == null) return;
		release(p);
		of(d, master).add(p.getUUID().toString());
		d.touch();
	}

	/** Take this player off every master's list. Call it before Halls.leave, which reads today's day. */
	public static void release(ServerPlayer p) {
		Halls.TODAY = Schedule.day(p.level().getServer().overworld().getOverworldClockTime());   // for the wait that leaving starts
		WorldData d = WorldData.peek();
		if (d == null) return;
		String u = p.getUUID().toString();
		if (d.disciples == null) return;
		boolean any = false;
		for (List<String> l : d.disciples.values()) any |= l.remove(u);
		if (any) d.touch();
	}

	/** Once a minute for each player: the lists follow the player's own record. */
	public static void check(ServerPlayer p, Cultivator c) {
		Halls.TODAY = Schedule.day(p.level().getServer().overworld().getOverworldClockTime());
		WorldData d = WorldData.peek();
		if (d == null) return;
		String u = p.getUUID().toString();
		boolean any = false;
		if (d.disciples != null) for (var e : d.disciples.entrySet()) if (!e.getKey().equals(c.master)) any |= e.getValue().remove(u);
		if (c.master != null && !of(d, c.master).contains(u)) { of(d, c.master).add(u); any = true; }
		if (any) d.touch();
	}
}
