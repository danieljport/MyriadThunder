package com.myriadthunder.test;

import com.myriadthunder.DamagePipeline;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Traits;
import com.myriadthunder.V6Logic;
import com.myriadthunder.client.CultivationScreen;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Discipline;
import com.myriadthunder.core.ImperialSupport;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import com.myriadthunder.creature.Npc;
import com.myriadthunder.world.ImperialGlue;
import com.myriadthunder.world.Rivals;
import com.myriadthunder.world.SectLaw;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The damage pipeline in a real world. Run with MT_TEST=damage. It times a blow of each kind (time and memory a
 * blow), and checks that known blows give known damage. 2.5.1.7: Imperial Support (check 13 and the fade after it), each
 * measured on one call of ImperialGlue.scale (its own lastIn and lastOut, design D-I9).
 */
final class DamageTour {
	private DamageTour() {}

	static void run(ClientGameTestContext ctx) {
		WorldTour.ctx = ctx;
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			WorldTour.world = w;
			WorldTour.server = w.getServer();
			ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
			ctx.waitTicks(40);
			ctx.waitForScreen(CultivationScreen.class);
			ctx.clickScreenButton("Begin");
			ctx.waitTicks(20);
			ctx.setScreen(() -> null);
			for (String c : new String[]{"time set noon", "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "difficulty normal", "gamemode survival @p"}) WorldTour.server.runCommand(c);
			ctx.waitTicks(100);
			List<String> lines = WorldTour.server.computeOnServer(DamageTour::checks);
			boolean ok = true;
			for (String l : lines) { System.out.println("[damage] " + l); if (l.startsWith("FAIL")) ok = false; }
			ctx.waitTicks(40);
			for (String l : imperialFade(ctx)) { System.out.println("[damage] " + l); if (l.startsWith("FAIL")) ok = false; }
			for (String l : WorldTour.server.computeOnServer(DamageTour::bench)) System.out.println("[damage] " + l);
			ClientTests.check(ok, "the damage pipeline keeps its promises");
		}
	}

	/* The reissue test: stands for a mod that refuses a blow in ALLOW_DAMAGE and deals it again itself. */
	private static LivingEntity reissueFor, refuseFor;
	private static boolean reissuing, hooked;

	private static void hook() {
		if (hooked) return;
		hooked = true;
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) -> {
			if (target == refuseFor) return false;
			if (target != reissueFor || reissuing) return true;
			reissuing = true;
			try { target.hurtServer((ServerLevel) target.level(), source, amount); } finally { reissuing = false; }
			return false;
		});
	}

	private static String line(boolean ok, String what) { return (ok ? "ok: " : "FAIL: ") + what; }

	private static boolean near(double a, double b) { return Math.abs(a - b) <= 1e-3 * Math.max(1, Math.abs(b)); }

	private static float full(LivingEntity t) { t.setHealth(t.getMaxHealth()); t.damageCooldownTime = 0; return t.getHealth() + t.getAbsorptionAmount(); }

	private static float lost(LivingEntity t, float from) { return from - t.getHealth() - t.getAbsorptionAmount(); }

	/** Known blows give known damage, each worked out once. A line that starts with FAIL is a promise broken. */
	static List<String> checks(MinecraftServer s) {
		List<String> out = new ArrayList<>();
		hook();
		ServerPlayer p = s.getPlayerList().getPlayers().get(0);
		ServerLevel lv = p.level();
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		Cultivator c = ServerLogic.get(p);
		var husk = mob(lv, EntityTypes.HUSK, p, 2);
		var pig = mob(lv, EntityTypes.PIG, p, -2);
		var golem = mob(lv, EntityTypes.IRON_GOLEM, p, 4);
		var mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
		try {
			// 1. a blow in which the rules have no say is Minecraft's own
			long blows = DamagePipeline.blows, passed = DamagePipeline.passed;
			float h = full(pig);
			pig.hurtServer(lv, lv.damageSources().mobAttack(husk), 4);
			out.add(line(lost(pig, h) == 4f && DamagePipeline.blows == blows && DamagePipeline.passed == passed + 1,
				"a creature's blow of 4 on a creature takes " + lost(pig, h) + " health and is passed through untouched"));

			// 2. a creature's blow on the player: the cultivator's defences, once
			DamagePipeline.fresh();
			Rules.D d = Rules.derive(c);
			// the root is rolled at Begin: a Lightning root takes half from the undead (Traits.lightning, 2.4.27), and the husk is undead
			double undead = Traits.spirit(husk) && c.hasRoot(Data.Element.LIGHTNING) ? 0.5 : 1;
			double want = 3 * undead * (1 - d.dr) * (1 - d.eatk);
			blows = DamagePipeline.blows;
			for (int i = 0; i < 60 && DamagePipeline.blows == blows; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); }   // a dodge refuses the blow: strike again
			out.add(line(DamagePipeline.blows == blows + 1 && DamagePipeline.lastIn == 3f && near(DamagePipeline.lastOut, want),
				String.format(Locale.ROOT, "a creature's blow of 3 on the player becomes %.4f (3 x %.1f x (1 - %.4f) x (1 - %.4f) = %.4f), worked out once", DamagePipeline.lastOut, undead, d.dr, d.eatk, want)));

			// 2b. whatever root was rolled, a Lightning root takes half of the undead's blow (Traits.lightning, 2.4.27)
			List<String> rolled = new ArrayList<>(c.root);
			try {
				c.root.clear();
				c.root.add("LIGHTNING");
				DamagePipeline.fresh();
				Rules.D dl = Rules.derive(c);
				double half = 3 * 0.5 * (1 - dl.dr) * (1 - dl.eatk);
				blows = DamagePipeline.blows;
				for (int i = 0; i < 60 && DamagePipeline.blows == blows; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); }
				out.add(line(DamagePipeline.blows == blows + 1 && near(DamagePipeline.lastOut, half),
					String.format(Locale.ROOT, "with a Lightning root the husk's blow of 3 becomes %.4f (3 x 0.5 x (1 - %.4f) x (1 - %.4f) = %.4f)", DamagePipeline.lastOut, dl.dr, dl.eatk, half)));
			} finally {
				c.root.clear();
				c.root.addAll(rolled);
				DamagePipeline.fresh();
			}

			// 3. a mod that refuses the blow and deals it again: still once
			blows = DamagePipeline.blows;
			reissueFor = p;
			try { for (int i = 0; i < 60 && DamagePipeline.blows == blows; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); } } finally { reissueFor = null; }
			out.add(line(DamagePipeline.blows == blows + 1 && near(DamagePipeline.lastOut, want),
				String.format(Locale.ROOT, "refused by another mod and dealt again by it, the same blow becomes %.4f, worked out %d time(s)", DamagePipeline.lastOut, DamagePipeline.blows - blows)));

			// 4. the same blow struck again from inside itself is let through as it is
			DamageSource src = lv.damageSources().mobAttack(husk);
			long repeats = DamagePipeline.repeats;
			blows = DamagePipeline.blows;
			full(p);
			DamagePipeline.enter(p);
			boolean asked = DamagePipeline.begin(p, src, 3);
			float once = asked ? DamagePipeline.scale(p, lv, src, 3) : -1;
			p.hurtServer(lv, src, once);          // another mod's hook inside the blow deals it anew
			DamagePipeline.leave(p);
			out.add(line(asked && DamagePipeline.repeats == repeats + 1 && DamagePipeline.blows == blows + 1 && near(once, want),
				"a blow dealt anew from inside itself is not worked out a second time (" + (DamagePipeline.blows - blows) + " working out, " + (DamagePipeline.repeats - repeats) + " let through)"));

			// 5. a blow that is refused outright is not worked out at all
			blows = DamagePipeline.blows; passed = DamagePipeline.passed;
			int[] n0 = DamagePipeline.counts(p);
			husk.setInvulnerableTime(1000);   // in 26.3 this is what makes a creature invulnerable for a time
			husk.hurtServer(lv, lv.damageSources().playerAttack(p), 6);
			husk.setInvulnerableTime(0);
			int[] n1 = DamagePipeline.counts(p);
			out.add(line(DamagePipeline.blows == blows && DamagePipeline.passed == passed && n1[0] == n0[0] && n1[1] == n0[1],
				"the player's blow on an invulnerable creature is not worked out and is not counted towards Manifestation or Edge"));

			// 5b. blows refused by another mod, many in one tick, leave nothing behind them
			refuseFor = p;
			try { for (int i = 0; i < 40; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); } } finally { refuseFor = null; }
			int left = DamagePipeline.inFlight();
			blows = DamagePipeline.blows;
			for (int i = 0; i < 60 && DamagePipeline.blows == blows; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); }
			out.add(line(left == 0 && DamagePipeline.inFlight() == 0 && DamagePipeline.blows == blows + 1 && near(DamagePipeline.lastOut, want),
				String.format(Locale.ROOT, "after 40 blows refused by another mod in one tick, %d blow(s) are held to be in flight and the next blow becomes %.4f", left, DamagePipeline.lastOut)));

			// 6. the player's own blows inside the wait between blows
			h = full(golem);
			long dropped = DamagePipeline.dropped;
			n0 = DamagePipeline.counts(p);
			golem.hurtServer(lv, lv.damageSources().playerAttack(p), 6);
			float first = lost(golem, h), firstOut = DamagePipeline.lastOut;
			n1 = DamagePipeline.counts(p);
			golem.hurtServer(lv, lv.damageSources().playerAttack(p), 6);
			golem.hurtServer(lv, lv.damageSources().playerAttack(p), 2);
			int[] n2 = DamagePipeline.counts(p);
			out.add(line(first > 0 && near(first, firstOut) && n1[0] == n0[0] + 1 && n1[1] == n0[1] + 1 && lost(golem, h) == first && DamagePipeline.dropped == dropped + 2 && n2[0] == n1[0] && n2[1] == n1[1],
				String.format(Locale.ROOT, "the player's blow of 6 takes %.3f; two blows no heavier inside the wait take nothing and count for nothing (%d dropped)", first, DamagePipeline.dropped - dropped)));
			golem.hurtServer(lv, lv.damageSources().playerAttack(p), 9);
			int[] n3 = DamagePipeline.counts(p);
			out.add(line(near(lost(golem, h), DamagePipeline.lastOut) && DamagePipeline.lastIn == 9f && n3[0] == n2[0] + 1,
				String.format(Locale.ROOT, "a heavier blow of 9 inside the wait lands what it adds: %.3f in all, as one blow of 9 would", lost(golem, h))));

			// 7. a follow-up blow (a cast, damage over time) lands in full inside the wait
			h = full(golem);
			golem.hurtServer(lv, lv.damageSources().playerAttack(p), 6);
			float after = lost(golem, h);
			golem.hurtServer(lv, lv.damageSources().magic(), 5);
			float waited = lost(golem, h) - after;
			golem.setInvulnerableTime(0);
			golem.hurtServer(lv, lv.damageSources().magic(), 5);
			float old = lost(golem, h) - after;
			DamagePipeline.ready(golem);
			golem.hurtServer(lv, lv.damageSources().magic(), 5);
			float ready = lost(golem, h) - after;
			out.add(line(waited == 0 && old == 0 && ready == 5f,
				"a follow-up of 5 inside the wait takes " + waited + " as it is, " + old + " after setInvulnerableTime(0) (the call 2.3.0 made), and " + ready + " after DamagePipeline.ready"));

			// 8. what the rules derive is worked out once a tick, however many blows
			DamagePipeline.fresh();
			long derives = DamagePipeline.derives;
			for (int i = 0; i < 20; i++) { full(p); p.hurtServer(lv, lv.damageSources().mobAttack(husk), 3); }
			for (int i = 0; i < 20; i++) { full(golem); golem.hurtServer(lv, lv.damageSources().playerAttack(p), 6); }
			out.add(line(DamagePipeline.derives == derives + 1, "40 blows in one tick derive the cultivator " + (DamagePipeline.derives - derives) + " time(s)"));

			// 9. nothing is made on the way
			DamageSource wild = lv.damageSources().mobAttack(husk), mine = lv.damageSources().playerAttack(p);
			for (int i = 0; i < 20_000; i++) { DamagePipeline.enter(pig); DamagePipeline.begin(pig, wild, 4); DamagePipeline.leave(pig); }
			long b0 = mx.getCurrentThreadAllocatedBytes();
			int reps = 200_000;
			for (int i = 0; i < reps; i++) { DamagePipeline.enter(pig); DamagePipeline.begin(pig, wild, 4); DamagePipeline.leave(pig); }
			double bypass = (mx.getCurrentThreadAllocatedBytes() - b0) / (double) reps;
			// The root is rolled at Begin, and some roots act on the player's own blow by sending something: Metal's Edge a
			// message every fifth hit, Ice's freeze an effect and snow on 3 blows in 100. That is the blow's effect, not the
			// hook's plumbing, and it put the player's blow at 55 to 65 bytes by roll. So the promise is kept on a fixed Earth
			// root (its rules act in derive only), and the rolled root is measured too: a creature's blow on the player makes
			// nothing whatever the root, and the player's own blow on it is shown only.
			double[] onPlayerRolled = hook(mx, p, lv, wild, 3), onCreatureRolled = hook(mx, golem, lv, mine, 6);
			double[] onPlayer, onCreature;
			List<String> rolled9 = new ArrayList<>(c.root);
			try {
				c.root.clear();
				c.root.add("EARTH");
				DamagePipeline.fresh();
				onPlayer = hook(mx, p, lv, wild, 3);
				onCreature = hook(mx, golem, lv, mine, 6);
			} finally {
				c.root.clear();
				c.root.addAll(rolled9);
				DamagePipeline.fresh();
			}
			out.add(line(bypass < 1 && onPlayer[1] < 64 && onCreature[1] < 64 && onPlayerRolled[1] < 64, String.format(Locale.ROOT,
				"memory made by the hook a blow: %.2f bytes passed through; on an Earth root %.1f bytes a creature on the player (%.2f us), %.1f bytes the player on a creature (%.2f us); on the rolled root %s %.1f and %.1f bytes",
				bypass, onPlayer[1], onPlayer[0], onCreature[1], onCreature[0], rolled9, onPlayerRolled[1], onCreatureRolled[1])));

			// 10. a burst does not wait for a player who logs out; a meal does
			c.status.put("blood_essence", 30.0); c.status.put("talisman_2", 30.0); c.status.put("test_meal", 600.0);
			DamagePipeline.away(c, 12);
			boolean part = near(c.status.get("blood_essence"), 18) && near(c.status.get("talisman_2"), 18) && c.status.get("test_meal") == 600.0;
			DamagePipeline.away(c, 40);
			boolean gone = !c.status.containsKey("blood_essence") && !c.status.containsKey("talisman_2") && c.status.get("test_meal") == 600.0;
			c.status.remove("test_meal");
			out.add(line(part && gone, "12 seconds away take 12 seconds off a burst of 30, 40 more end it, and a meal of 600 seconds is as it was"));

			// 11. statuses run down a few creatures a tick
			List<Mob> herd = new ArrayList<>();
			for (int i = 0; i < 400; i++) { var m = mob(lv, EntityTypes.HUSK, p, 6 + (i % 20) * 0.5); m.setPos(m.getX(), m.getY(), m.getZ() + 4 + i / 20 * 0.5); herd.add(m); }
			for (Mob m : herd) V6Logic.status(p, m, "burn", 1, false, 1);
			int under = DamagePipeline.underStatus();
			double left0 = DamagePipeline.statusLeft(herd.get(0), "burn");
			DamagePipeline.statusReset();
			long base = s.getTickCount() + 100_000L, seen0 = DamagePipeline.statusSeen;
			int ticksToAll = -1;
			for (int i = 0; i < 60; i++) {
				DamagePipeline.statusTick(s, base + i);
				if (ticksToAll < 0 && DamagePipeline.statusSeen - seen0 >= under) ticksToAll = i + 1;
			}
			double worst = 0, sum = 0;
			int alive = 0;
			for (Mob m : herd) {
				double l = DamagePipeline.statusLeft(m, "burn");
				if (l < 0) continue;
				alive++;
				double ran = left0 - l;
				sum += ran;
				worst = Math.max(worst, Math.abs(ran - 3.0));
			}
			out.add(line(under >= 400 && DamagePipeline.statusMost <= DamagePipeline.STATUS_CAP && ticksToAll == 25 && alive > 300 && worst <= 1.3, String.format(Locale.ROOT,
				"%d creatures under Burn: at most %d seen to in a tick (cap %d), all of them within %d ticks; after 3 seconds each status has run down %.2f seconds on average (furthest from 3: %.2f)",
				under, DamagePipeline.statusMost, DamagePipeline.STATUS_CAP, ticksToAll, alive == 0 ? 0 : sum / alive, worst)));
			for (Mob m : herd) m.discard();
			DamagePipeline.statusReset();

			// 13. Imperial Support (2.5.1.7)
			imperial(out, s, p, lv, c);

			// 12. nothing is left switched on
			out.add(line(!V6Logic.applying, "no follow-up blow is left marked as under way"));
			out.add(String.format(Locale.ROOT, "the cultivator at the checks: root %s, penetration %.4f, damage reduction %.4f", c.root, d.pen, d.dr));
		} finally {
			husk.discard(); pig.discard(); golem.discard();
			full(p);
			p.teleportTo(px, py, pz);
			p.setDeltaMovement(0, 0, 0);
		}
		return out;
	}

	/** The ratio of the last ImperialGlue.scale call. */
	private static double ratio() { return ImperialGlue.lastIn == 0 ? 0 : ImperialGlue.lastOut / (double) ImperialGlue.lastIn; }

	/** One direct call of the hook and its ratio. */
	private static double call(LivingEntity target, DamageSource src) { ImperialGlue.scale(target, src, 10f); return ratio(); }

	private static boolean town(WorldData.Site x) { return x.parent == null && (x.kind.equals("town") || x.kind.equals("city") || x.kind.equals("capital")); }

	/**
	 * 13. Imperial Support: a Pillar's disciple against the unorthodox sects, measured on one call each (D-I9). The player is made
	 * a Sword disciple for the check and put back as they were. Leaves the support on (15 seconds) for imperialFade.
	 */
	private static void imperial(List<String> out, MinecraftServer s, ServerPlayer p, ServerLevel lv, Cultivator c) {
		WorldData d = WorldData.get(s);
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		String sect0 = c.sect;
		int rank0 = c.rank, offences0 = c.offences;
		long offenceDay0 = c.offenceDay;
		double merit0 = c.merit, chained0 = c.chained;
		java.util.Map<String, Double> status0 = new java.util.HashMap<>(c.status);
		List<Npc> made = new ArrayList<>();
		var cow = mob(lv, EntityTypes.COW, p, -3);
		try {
			c.status.remove(ImperialSupport.KEY); c.status.remove(ImperialSupport.WITHDRAWN);
			c.sect = "sword"; c.rank = 0;
			// a column outside every ward, and one inside a town's town zone
			int[] outside = null, inside = null;
			for (int k = 0; k < 64 && outside == null; k++) { int x = (int) px + k * 1500, z = (int) pz - k * 700; if (!ImperialGlue.ward(d, x, z)) outside = new int[]{x, z}; }
			String townName = "none";
			for (WorldData.Site x : d.sites) {
				if (!town(x)) continue;
				WorldData.Zone t = x.zone("town");
				int ix = t == null ? x.x : (t.x0 + t.x1) / 2, iz = t == null ? x.z : (t.z0 + t.z1) / 2;
				if (ImperialGlue.ward(d, ix, iz)) { inside = new int[]{ix, iz}; townName = x.id + (t == null ? " (footprint)" : " (town zone)"); break; }
			}
			out.add(line(outside != null && inside != null, "a column outside every ward and one inside " + townName));
			if (outside == null || inside == null) return;

			// the raider: a Blood Moon disciple sent against the Sword. Rivals.spawn stands it on the ground of a column at most 3
			// blocks from (px, pz) on each axis; on the steep land by the world's spawn that ground can lie more than 12 blocks above
			// or below the player (WP-R 2.5.1.7: 8 to 28 of 121 spawn spots), so the raider is the one new Blood Moon rival at any
			// height, held to Rivals.spawn's own 7 x 7 columns. Its height does not matter below: the ward is read at the player.
			java.util.Set<Npc> before = new java.util.HashSet<>(lv.getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(64), x -> "bloodmoon".equals(x.rival)));
			int came = Rivals.spawn(lv, p, "bloodmoon", "sword", 1, Rules.derive(c).tau, px, pz, false);
			Npc raider = null;
			int fresh = 0;
			for (Npc n : lv.getEntitiesOfClass(Npc.class, p.getBoundingBox().inflate(64), x -> "bloodmoon".equals(x.rival) && !before.contains(x))) { raider = n; made.add(n); fresh++; }
			boolean columns = raider != null && Math.abs(raider.getBlockX() - (int) Math.floor(px)) <= 3 && Math.abs(raider.getBlockZ() - (int) Math.floor(pz)) <= 3;
			out.add(line(came == 1 && fresh == 1 && columns && "bloodmoon".equals(ImperialGlue.sideOf(raider)), String.format(Locale.ROOT,
				"a Blood Moon raider stands within 3 columns of the player (%d came, %d new, %.0f blocks above or below) and fights for bloodmoon", came, fresh, raider == null ? 0 : raider.getY() - py)));
			if (raider == null) return;
			raider.setNoAi(true);
			raider.setTarget(null);
			p.setPos(outside[0] + 0.5, py, outside[1] + 0.5);

			double dealt = call(raider, lv.damageSources().playerAttack(p));
			out.add(line(near(dealt, ImperialSupport.DEALT), String.format(Locale.ROOT, "a Sword disciple's blow on a Blood Moon raider outside a town: x%.4f (want 1.10)", dealt)));
			boolean on = Double.valueOf(ImperialSupport.FADE_SEC).equals(c.status.get(ImperialSupport.KEY));
			out.add(line(on && !c.status.containsKey(ImperialSupport.WITHDRAWN), "the first blow puts Imperial Support on for 15 seconds (" + c.status.get(ImperialSupport.KEY) + ")"));
			double taken = call(p, lv.damageSources().mobAttack(raider));
			out.add(line(near(taken, ImperialSupport.TAKEN), String.format(Locale.ROOT, "the raider's blow on the player: x%.4f (want 0.95)", taken)));
			c.status.put(ImperialSupport.KEY, 3.0);
			call(raider, lv.damageSources().playerAttack(p));
			call(raider, lv.damageSources().playerAttack(p));
			out.add(line(Double.valueOf(ImperialSupport.FADE_SEC).equals(c.status.get(ImperialSupport.KEY)) && near(ratio(), ImperialSupport.DEALT),
				String.format(Locale.ROOT, "two more blows set the 15 seconds anew and never stack: %.1f seconds, x%.4f", c.status.get(ImperialSupport.KEY), ratio())));
			DamagePipeline.away(c, 12);
			out.add(line(Double.valueOf(ImperialSupport.FADE_SEC).equals(c.status.get(ImperialSupport.KEY)), "across a logout the support's seconds wait for the player (it is not a burst)"));

			p.setPos(inside[0] + 0.5, py, inside[1] + 0.5);
			double ward = call(raider, lv.damageSources().playerAttack(p)), wardTaken = call(p, lv.damageSources().mobAttack(raider));
			out.add(line(near(ward, ImperialSupport.DEALT_WARD) && near(wardTaken, ImperialSupport.TAKEN),
				String.format(Locale.ROOT, "the same blows inside %s: dealt x%.4f (want 1.15), taken x%.4f (want 0.95)", townName, ward, wardTaken)));
			p.setPos(outside[0] + 0.5, py, outside[1] + 0.5);

			// who holds it, and against whom
			c.sect = "tigercrane";
			double dojo = call(raider, lv.damageSources().playerAttack(p)), dojoTaken = call(p, lv.damageSources().mobAttack(raider));
			c.sect = "soul";
			double unorth = call(raider, lv.damageSources().playerAttack(p));
			c.sect = null;
			double none = call(raider, lv.damageSources().playerAttack(p));
			c.sect = "sword";
			out.add(line(near(dojo, 1) && near(dojoTaken, 1) && near(unorth, 1) && near(none, 1),
				String.format(Locale.ROOT, "a Tiger-Crane disciple x%.4f and x%.4f, a Soul-Reaping disciple x%.4f, a player with no sect x%.4f: all 1.00", dojo, dojoTaken, unorth, none)));
			WorldData.Site hidden = null, unorthSite = null;
			for (WorldData.Site x : d.sites) {
				if (!x.kind.equals("sect") && !x.kind.equals("camp")) continue;
				if (hidden == null && "bagua".equals(x.sect)) hidden = x;
				if (unorthSite == null && ImperialSupport.unorthodox(x.sect)) unorthSite = x;
			}
			Npc bagua = com.myriadthunder.creature.Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
			String how;
			if (hidden != null) { bagua.site = hidden.id; bagua.member = 0; how = "a member of " + hidden.id; }
			else { bagua.temp = true; bagua.rival = "bagua"; how = "a Bagua raider (no Bagua site in this world)"; }
			double hid = call(bagua, lv.damageSources().playerAttack(p));
			out.add(line(near(hid, 1) && ImperialGlue.sideOf(bagua) == null, String.format(Locale.ROOT, "%s (a hidden sect): x%.4f", how, hid)));
			if (unorthSite != null) {
				Npc member = com.myriadthunder.creature.Creatures.NPC.create(lv, EntitySpawnReason.EVENT);
				member.site = unorthSite.id; member.member = 0;
				double um = call(member, lv.damageSources().playerAttack(p));
				out.add(line(near(um, ImperialSupport.DEALT) && unorthSite.sect.equals(ImperialGlue.sideOf(member)),
					String.format(Locale.ROOT, "a member of %s (%s, unorthodox): x%.4f", unorthSite.id, unorthSite.sect, um)));
			} else out.add(line(false, "no unorthodox sect or camp site in this world"));
			double beast = call(cow, lv.damageSources().playerAttack(p)), beastTaken = call(p, lv.damageSources().mobAttack(cow));
			out.add(line(near(beast, 1) && near(beastTaken, 1), String.format(Locale.ROOT, "a cow: x%.4f and x%.4f", beast, beastTaken)));
			// a raider that runs has yielded: no support on a blow at it; outside a ward that is all
			c.status.remove(ImperialSupport.WITHDRAWN);
			raider.fleeing = true;
			double yielded = call(raider, lv.damageSources().playerAttack(p));
			boolean keptOutside = c.status.containsKey(ImperialSupport.KEY) && !c.status.containsKey(ImperialSupport.WITHDRAWN);
			p.setPos(inside[0] + 0.5, py, inside[1] + 0.5);
			double yieldedWard = call(raider, lv.damageSources().playerAttack(p));
			boolean withdrawnWard = !c.status.containsKey(ImperialSupport.KEY) && c.status.containsKey(ImperialSupport.WITHDRAWN);
			raider.fleeing = false;
			double after = call(raider, lv.damageSources().playerAttack(p));
			p.setPos(outside[0] + 0.5, py, outside[1] + 0.5);
			out.add(line(near(yielded, 1) && keptOutside && near(yieldedWard, 1) && withdrawnWard && near(after, 1),
				String.format(Locale.ROOT, "a yielded raider: x%.4f outside a ward (support kept), x%.4f inside one (support withdrawn), and x%.4f on the next blow", yielded, yieldedWard, after)));

			// a law offence mid-fight: recorded ones withdraw the support, others do not
			c.status.remove(ImperialSupport.WITHDRAWN);
			call(raider, lv.damageSources().playerAttack(p));
			WorldData.Site other = new WorldData.Site(); other.id = "test_frost"; other.kind = "sect"; other.sect = "frost"; other.name = "test";
			WorldData.Site own = new WorldData.Site(); own.id = "test_sword"; own.kind = "sect"; own.sect = "sword"; own.name = "test";
			SectLaw.offend(p, other, Discipline.Offence.STRIKE, null);
			boolean stillOn = c.status.containsKey(ImperialSupport.KEY) && c.offences == offences0;
			double stillRatio = call(raider, lv.damageSources().playerAttack(p));
			SectLaw.offend(p, own, Discipline.Offence.STRIKE, null);
			boolean recorded = c.offences > offences0;
			boolean withdrawn = !c.status.containsKey(ImperialSupport.KEY) && c.status.containsKey(ImperialSupport.WITHDRAWN);
			double gone = call(raider, lv.damageSources().playerAttack(p)), goneTaken = call(p, lv.damageSources().mobAttack(raider));
			out.add(line(stillOn && near(stillRatio, ImperialSupport.DEALT) && recorded && withdrawn && near(gone, 1) && near(goneTaken, 1),
				String.format(Locale.ROOT, "an offence against another sect's site is not recorded and the support stays (x%.4f); a recorded offence against the Sword withdraws it (x%.4f, x%.4f)", stillRatio, gone, goneTaken)));
			c.offences = offences0; c.offenceDay = offenceDay0; c.merit = merit0; c.chained = chained0; c.rank = 0;

			// a bystander killed in a ward withdraws it; a sect's member does not
			c.status.remove(ImperialSupport.WITHDRAWN);
			call(raider, lv.damageSources().playerAttack(p));
			Roster.Member m = new Roster.Member(); m.name = "test"; m.role = "townsman";
			WorldData.Site town = d.siteAt(inside[0], inside[1]);
			while (town != null && town.parent != null) town = d.site(town.parent);
			ImperialGlue.killed(p, own, m);
			boolean notBystander = c.status.containsKey(ImperialSupport.KEY);
			Roster.Member envoy = new Roster.Member(); envoy.name = "test"; envoy.role = "recruiter_bloodmoon";
			ImperialGlue.killed(p, town, envoy);
			boolean notEnvoy = c.status.containsKey(ImperialSupport.KEY);
			ImperialGlue.killed(p, town, m);
			boolean bystander = !c.status.containsKey(ImperialSupport.KEY) && c.status.containsKey(ImperialSupport.WITHDRAWN);
			out.add(line(notBystander && notEnvoy && bystander, "killing a townsman of " + (town == null ? "?" : town.id) + " withdraws the support; a sect's member or a Blood Moon envoy does not"));
			c.status.remove(ImperialSupport.WITHDRAWN);

			// one real blow reaches the hook through the pipeline
			long calls = ImperialGlue.calls;
			h0(raider);
			raider.hurtServer(lv, lv.damageSources().playerAttack(p), 1);
			out.add(line(ImperialGlue.calls == calls + 1 && near(ratio(), ImperialSupport.DEALT), String.format(Locale.ROOT,
				"a real blow on the raider reaches the hook once (%d call(s), x%.4f)", ImperialGlue.calls - calls, ratio())));
			// a creature on a creature is still Minecraft's own (check 1), and the hook is not reached
			calls = ImperialGlue.calls;
			long passed = DamagePipeline.passed;
			cow.hurtServer(lv, lv.damageSources().mobAttack(raider), 1);
			out.add(line(ImperialGlue.calls == calls && DamagePipeline.passed == passed + 1, "the raider's blow on a cow passes the pipeline untouched"));

			// leave the support on for the fade
			c.status.remove(ImperialSupport.WITHDRAWN);
			call(raider, lv.damageSources().playerAttack(p));
		} finally {
			for (Npc n : made) n.discard();
			cow.discard();
			c.sect = sect0; c.rank = rank0; c.offences = offences0; c.offenceDay = offenceDay0; c.merit = merit0; c.chained = chained0;
			Double on = c.status.get(ImperialSupport.KEY);
			c.status.clear(); c.status.putAll(status0);
			if (on != null) c.status.put(ImperialSupport.KEY, on);
			p.setPos(px, py, pz);
		}
	}

	private static void h0(LivingEntity t) { t.setHealth(t.getMaxHealth()); t.damageCooldownTime = 0; }

	/** 13b. The support fades 15 seconds after the last blow, and the HUD shows it while it lasts. */
	private static List<String> imperialFade(ClientGameTestContext ctx) {
		List<String> out = new ArrayList<>();
		Double at0 = WorldTour.server.computeOnServer(s -> ServerLogic.get(s.getPlayerList().getPlayers().get(0)).status.get(ImperialSupport.KEY));
		String hud = ctx.computeOnClient(mc -> com.myriadthunder.client.ClientState.view == null ? null : com.myriadthunder.client.CultivationHud.imperial(com.myriadthunder.client.ClientState.view.c));
		out.add(line(at0 != null && at0 >= 11 && hud != null && hud.startsWith("Imperial Support "), "two seconds after the last blow the support is on (" + at0 + " seconds) and the HUD reads \"" + hud + "\""));
		ctx.waitTicks(200);
		Double at10 = WorldTour.server.computeOnServer(s -> ServerLogic.get(s.getPlayerList().getPlayers().get(0)).status.get(ImperialSupport.KEY));
		ctx.waitTicks(120);
		Double at16 = WorldTour.server.computeOnServer(s -> ServerLogic.get(s.getPlayerList().getPlayers().get(0)).status.get(ImperialSupport.KEY));
		ctx.waitTicks(20);
		String hudGone = ctx.computeOnClient(mc -> com.myriadthunder.client.ClientState.view == null ? "no view" : com.myriadthunder.client.CultivationHud.imperial(com.myriadthunder.client.ClientState.view.c));
		out.add(line(at10 != null && at10 > 0 && at10 < 7 && at16 == null && hudGone == null,
			"with no more blows it has " + at10 + " seconds left after 12 seconds and is gone after 18 (" + at16 + "), and the HUD line with it"));
		return out;
	}

	/** The hook alone, with no Minecraft round it: {microseconds, bytes} a blow. */
	private static double[] hook(com.sun.management.ThreadMXBean mx, LivingEntity target, ServerLevel lv, DamageSource src, float amount) {
		for (int i = 0; i < 5_000; i++) { DamagePipeline.enter(target); if (DamagePipeline.begin(target, src, amount)) DamagePipeline.scale(target, lv, src, amount); DamagePipeline.leave(target); }
		int reps = 20_000;
		long b0 = mx.getCurrentThreadAllocatedBytes(), t0 = System.nanoTime();
		for (int i = 0; i < reps; i++) { DamagePipeline.enter(target); if (DamagePipeline.begin(target, src, amount)) DamagePipeline.scale(target, lv, src, amount); DamagePipeline.leave(target); }
		long t1 = System.nanoTime(), b1 = mx.getCurrentThreadAllocatedBytes();
		return new double[]{(t1 - t0) / 1000.0 / reps, (b1 - b0) / (double) reps};
	}

	static <T extends Mob> T mob(ServerLevel lv, EntityType<T> type, ServerPlayer p, double dx) {
		T m = type.create(lv, EntitySpawnReason.COMMAND);
		m.setPos(p.getX() + dx, p.getY(), p.getZ() + 2);
		m.setNoAi(true);
		lv.addFreshEntity(m);
		return m;
	}

	/** One kind of blow, many times over: {microseconds a blow, bytes a blow, health lost a blow}. */
	static double[] time(ServerLevel lv, LivingEntity target, DamageSource src, float amount, int n) {
		var mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
		long nanos = 0, bytes = 0;
		double took = 0;
		for (int i = -500; i < n; i++) {
			target.setHealth(target.getMaxHealth());
			target.damageCooldownTime = 0;   // the wait between two blows, so that every blow lands
			float h0 = target.getHealth() + target.getAbsorptionAmount();
			long b0 = mx.getCurrentThreadAllocatedBytes(), t0 = System.nanoTime();
			target.hurtServer(lv, src, amount);
			long t1 = System.nanoTime(), b1 = mx.getCurrentThreadAllocatedBytes();
			if (i >= 0) { nanos += t1 - t0; bytes += b1 - b0; took += h0 - target.getHealth() - target.getAbsorptionAmount(); }
		}
		target.setHealth(target.getMaxHealth());
		return new double[]{nanos / 1000.0 / n, bytes / (double) n, took / n};
	}

	static String line(String what, double[] r) {
		return String.format(Locale.ROOT, "bench %-28s %7.2f us  %7.0f bytes  %.3f health a blow", what, r[0], r[1], r[2]);
	}

	static List<String> bench(MinecraftServer s) {
		List<String> out = new ArrayList<>();
		ServerPlayer p = s.getPlayerList().getPlayers().get(0);
		ServerLevel lv = p.level();
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		var husk = mob(lv, EntityTypes.HUSK, p, 2);
		var pig = mob(lv, EntityTypes.PIG, p, -2);
		var golem = mob(lv, EntityTypes.IRON_GOLEM, p, 4);
		int n = 4000;
		for (int round = 0; round < 2; round++) {
			double[] a = time(lv, pig, lv.damageSources().mobAttack(husk), 4, n);
			double[] b = time(lv, golem, lv.damageSources().playerAttack(p), 6, n);
			double[] c = time(lv, p, lv.damageSources().mobAttack(husk), 3, n);
			double[] d = time(lv, p, lv.damageSources().magic(), 3, n);
			double[] e = time(lv, pig, lv.damageSources().magic(), 3, n);
			if (round == 1) {
				out.add(line("creature on creature", a));
				out.add(line("player on creature", b));
				out.add(line("creature on player", c));
				out.add(line("magic on player", d));
				out.add(line("magic on creature", e));
				out.add(String.format(Locale.ROOT, "in all %d blows worked out, %d passed through, %d dropped, %d let through, %d frames tidied away, %d in flight",
					DamagePipeline.blows, DamagePipeline.passed, DamagePipeline.dropped, DamagePipeline.repeats, DamagePipeline.mended, DamagePipeline.inFlight()));
			}
		}
		husk.discard(); pig.discard(); golem.discard();
		p.teleportTo(px, py, pz);
		p.setDeltaMovement(0, 0, 0);
		return out;
	}
}
