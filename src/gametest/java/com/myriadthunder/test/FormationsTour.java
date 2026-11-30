package com.myriadthunder.test;

import com.myriadthunder.Wares;
import com.myriadthunder.world.Formations;
import com.myriadthunder.world.WorldData;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 2.4.25 (MT_TEST=formations): on a platform high in the air, each array core wakes with crystals, a ring of inlay makes
 * a full array, the barrier keeps a stranger out and lets a token's bearer in, the killing array strikes a husk, the
 * healing array heals the player, the sealing array holds a pig, and the talismans take effect.
 */
final class FormationsTour {
	private FormationsTour() {}

	static void say(String f, Object... a) { System.out.println("[formations] " + String.format(java.util.Locale.ROOT, f, a)); }

	static final int Y = 220;

	static BlockState core(String type) {
		return BuiltInRegistries.BLOCK.getOptional(Identifier.parse("myriadthunder:" + type + "_array")).map(b -> b.defaultBlockState()).orElse(null);
	}

	/** A core at (x, Y + 1, z) with six Low crystals about it; the player stands elsewhere. */
	static BlockPos set(ServerLevel lv, String type, int x, int z) {
		BlockPos c = new BlockPos(x, Y + 1, z);
		lv.setBlock(c, core(type), 3);
		Formations.placed(lv, c, lv.getBlockState(c), null);
		for (int k = 0; k < 6; k++) { double a = Math.toRadians(k * 60 + 30); lv.setBlock(c.offset((int) Math.round(Math.cos(a) * 2.6), 0, (int) Math.round(Math.sin(a) * 2.6)), Wares.CRYSTAL[1].defaultBlockState(), 3); }
		return c;
	}

	static void run(ClientGameTestContext ctx) {
		try (TestSingleplayerContext w = ctx.worldBuilder().setUseConsistentSettings(false).adjustSettings(st -> st.setSeed("myriad thunder")).create()) {
			TestServerContext server = w.getServer();
			ctx.waitTicks(40);
			server.runCommand("gamerule advance_time false");
			server.runCommand("time set noon");
			boolean ok = server.computeOnServer(s -> {
				for (String t : Formations.TYPES) if (core(t) == null) return false;
				ServerLevel lv = s.overworld();
				for (int x = -64; x <= 64; x++) for (int z = -64; z <= 64; z++) lv.setBlock(new BlockPos(x, Y, z), Blocks.STONE.defaultBlockState(), 2);
				ClientTests.player(s).teleportTo(0.5, Y + 1, 0.5);
				return true;
			});
			say("array cores registered: %s", ok);
			ClientTests.check(ok, "the four array cores are registered");
			ctx.waitTicks(40);

			// a barrier owned by someone else: the player is put out, then let in with its token
			BlockPos[] bar = new BlockPos[1];
			String st = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				bar[0] = set(lv, "barrier", 25, 25);
				WorldData d = WorldData.get(s);
				for (var a : d.arrays) if (a.pos == bar[0].asLong()) { a.owner = java.util.UUID.randomUUID().toString(); a.ownerName = "a stranger"; }
				double[] one = Formations.state(lv, bar[0]);
				for (int k = 0; k < 12; k++) { double a = Math.toRadians(k * 30); lv.setBlock(bar[0].offset((int) Math.round(Math.cos(a) * 5), -1, (int) Math.round(Math.sin(a) * 5)), Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY).defaultBlockState(), 3); }
				double[] ring = Formations.state(lv, bar[0]);
				ClientTests.player(s).teleportTo(bar[0].getX() + 3.5, Y + 1, bar[0].getZ() + 0.5);
				return String.format(java.util.Locale.ROOT, "single core tier %d reach %d strength %.2f; ringed tier %d reach %d strength %.2f", (int) one[0], (int) one[1], one[2], (int) ring[0], (int) ring[1], ring[2]);
			});
			say("barrier: %s", st);
			ClientTests.check(st.startsWith("single core tier 2 reach 8") && st.contains("ringed tier 3 reach 16"), "crystals wake a core, and a ring of inlay makes a full array");
			ctx.waitTicks(50);
			double out = server.computeOnServer(s -> Math.hypot(ClientTests.player(s).getX() - bar[0].getX() - 0.5, ClientTests.player(s).getZ() - bar[0].getZ() - 0.5));
			say("a stranger to the barrier ends %.1f blocks from its core", out);
			ClientTests.check(out > 16, "a barrier puts a stranger out");
			double in = server.computeOnServer(s -> {
				var p = ClientTests.player(s);
				ItemStack tok = new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse("myriadthunder:formation_token")).orElseThrow());
				net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
				WorldData d = WorldData.get(s);
				for (var a : d.arrays) if (a.pos == bar[0].asLong()) tag.putString("mt_barrier", a.pos + "#" + a.serial);
				tok.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
				boolean added = p.getInventory().add(tok);
				int held = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Formations.tokenOf(p.getInventory().getItem(i)) != null) held++;
				boolean lets = false; for (var a : d.arrays) if (a.pos == bar[0].asLong()) lets = Formations.lets(a, p);
				say("token added %s, tokens held %d, the barrier lets the bearer %s, key %s", added, held, lets, tag);
				p.teleportTo(bar[0].getX() + 3.5, Y + 1, bar[0].getZ() + 0.5);
				return 0.0;
			});
			ctx.waitTicks(5);
			say("5 ticks after: %.1f", (double) server.computeOnServer(s -> Math.hypot(ClientTests.player(s).getX() - bar[0].getX() - 0.5, ClientTests.player(s).getZ() - bar[0].getZ() - 0.5)));
			ctx.waitTicks(45);
			in = server.computeOnServer(s -> Math.hypot(ClientTests.player(s).getX() - bar[0].getX() - 0.5, ClientTests.player(s).getZ() - bar[0].getZ() - 0.5));
			say("with its token: %.1f blocks from its core", in);
			ClientTests.check(in < 5, "a barrier lets its token's bearer in");

			// killing, healing and sealing arrays
			int[] ids = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				var p = ClientTests.player(s);
				p.getInventory().clearContent();
				BlockPos atk = set(lv, "attack", -25, 25), heal = set(lv, "healing", -25, -25), seal = set(lv, "sealing", 25, -25);
				Mob husk = EntityTypes.HUSK.create(lv, EntitySpawnReason.COMMAND); husk.snapTo(atk.getX() + 4.5, Y + 1, atk.getZ() + 0.5, 0, 0); husk.setPersistenceRequired(); husk.setNoAi(true); lv.addFreshEntity(husk);
				Mob pig = EntityTypes.PIG.create(lv, EntitySpawnReason.COMMAND); pig.snapTo(seal.getX() + 3.5, Y + 1, seal.getZ() + 0.5, 0, 0); pig.setPersistenceRequired(); lv.addFreshEntity(pig);
				p.teleportTo(heal.getX() + 2.5, Y + 1, heal.getZ() + 0.5);
				p.setHealth(8);
				return new int[]{husk.getId(), pig.getId()};
			});
			ctx.waitTicks(100);
			String fx = server.computeOnServer(s -> {
				ServerLevel lv = s.overworld();
				var husk = (Mob) lv.getEntity(ids[0]);
				var pig = (Mob) lv.getEntity(ids[1]);
				pig.teleportTo(25 + 7.5, Y + 1, -25 + 0.5);              // to the sealing array's edge
				return String.format(java.util.Locale.ROOT, "husk %.1f of %.1f, player %.1f", husk == null ? 0 : husk.getHealth(), husk == null ? 0 : husk.getMaxHealth(), ClientTests.player(s).getHealth());
			});
			ctx.waitTicks(40);
			double pigD = server.computeOnServer(s -> { var pig = s.overworld().getEntity(ids[1]); return pig == null ? 99 : Math.hypot(pig.getX() - 25.5, pig.getZ() + 24.5); });
			say("killing and healing: %s; the pig at the sealing array's edge drawn back to %.1f blocks", fx, pigD);
			ClientTests.check(fx.matches("husk ([0-9.]+) of ([0-9.]+).*") && !fx.startsWith("husk 20.0 of 20.0"), "a killing array strikes a hostile creature");
			ClientTests.check(Double.parseDouble(fx.substring(fx.lastIndexOf(' ') + 1)) > 8, "a healing array heals the player");
			ClientTests.check(pigD < 7, "a sealing array holds a creature it caught");

			// talismans: healing and the ward always take effect
			boolean tal = server.computeOnServer(s -> Formations.use(ClientTests.player(s), s.overworld(), "healing") && Formations.use(ClientTests.player(s), s.overworld(), "barrier"));
			say("talismans of healing and warding: %s", tal);
			ClientTests.check(tal, "paper talismans take effect");
			say("done");
		}
	}
}
