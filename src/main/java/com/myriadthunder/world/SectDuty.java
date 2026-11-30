package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Duties;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;

/**
 * 2.4.56 Sect daily life, for a player who is a disciple (rules in {@link Duties}): told the day's duty when first in
 * the sect's grounds that day, and credited for each second of it done in its place and slot. The morning chores count
 * in a dining hall, the pens, or near a farmer's post in the fields; the night watch near a gate guard's post.
 */
public final class SectDuty {
	private SectDuty() {}

	static final String P = Lang.NS + "duty.";
	/** † How near a farmer's or a gate guard's post counts as being at the chores or the watch. */
	static final int NEAR = 14;

	static int who(ServerPlayer p) { return p.getUUID().hashCode(); }

	/** Every half second while a member stands in their own sect's grounds (SectLife.watch). */
	static void watch(ServerPlayer p, Cultivator c, WorldData.Site s, WorldData.Zone zn) {
		if (p.level().getGameTime() % 20 >= 10) return;   // once a second
		long clock = p.level().getOverworldClockTime(), day = Schedule.day(clock);
		Duties.Duty d = Duties.of(day, who(p), c.rank);
		ServerLogic.Live L = ServerLogic.live(p);
		if (L.dutyToldDay != day) {
			L.dutyToldDay = day;
			ServerLogic.say(p, Lang.k(P + (d == Duties.Duty.CHORES ? "chores" : d == Duties.Duty.WATCH ? "watch" : "none")));
		}
		if (d == Duties.Duty.NONE || Duties.done(c, day) || !Duties.inSlot(d, clock)) return;
		if (!at(p, s, zn, d)) {
			if (Math.floorMod(clock, 300L) < 20) SectLife.bar(p, Lang.plain(Lang.k(P + "go." + (d == Duties.Duty.CHORES ? "chores" : "watch"))), ChatFormatting.GRAY);
			return;
		}
		if (Duties.work(c, day)) {
			p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 6, 0.4, 0.4, 0.4, 0);
			ServerLogic.say(p, Lang.k(P + "done", Duties.MERIT));
		} else if (c.dutySecs % 10 == 0) SectLife.bar(p, Lang.plain(Lang.k(P + "bar", c.dutySecs, Duties.NEED_SECONDS)), ChatFormatting.GRAY);
	}

	/** In the duty's place? */
	static boolean at(ServerPlayer p, WorldData.Site s, WorldData.Zone zn, Duties.Duty d) {
		if (d == Duties.Duty.CHORES && zn != null && (zn.name.startsWith("dining") || zn.name.startsWith("pens"))) return true;
		String role = d == Duties.Duty.CHORES ? "farmer" : "gate";
		for (Roster.Member m : s.roster) {
			if (m.dead || !m.hasPost || !role.equals(m.role)) continue;
			double dx = m.px - p.getX(), dz = m.pz - p.getZ();
			if (dx * dx + dz * dz <= NEAR * NEAR) return true;
		}
		return false;
	}
}
