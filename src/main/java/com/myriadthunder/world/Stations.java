package com.myriadthunder.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** What happens when a sect's furnishings are used. */
public final class Stations {
	private Stations() {}

	public static void use(ServerPlayer p, BlockPos pos, String kind) {
		SectLife.station(p, pos, kind);
	}
}
