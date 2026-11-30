package com.myriadthunder.world;

import com.myriadthunder.ServerLogic;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Puzzles;
import com.myriadthunder.core.Puzzles.Deed;
import com.myriadthunder.core.Puzzles.Kind;
import com.myriadthunder.core.Puzzles.Lock;
import com.myriadthunder.core.Stories;
import com.myriadthunder.core.Stories.Story;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 2.4.44: the puzzles of the ways in, at the place (the locks themselves are in core/Puzzles). With the way known,
 * the place where it opens (the grand hall over a dungeon, or where the story ends) first asks its deed, then puts
 * its riddle on a screen. Solved once, it stays open to that player (Stories.SOLVED).
 */
public final class StoryPuzzles {
	private StoryPuzzles() {}

	static final String P = Lang.NS + "story.pz.";
	/** Ticks before a lock not yet answered is put before the player again. */
	static final int AGAIN = 400;

	static final Map<UUID, List<Integer>> PRESSED = new HashMap<>();
	static final Map<UUID, Long> SHOWN = new HashMap<>();

	/** The zone where the way opens: the hall over a dungeon, or where the story ends; null when it cannot here. */
	static String at(WorldData.Site s, Story st) {
		if (Stories.dungeon(st)) return s.zone("hatch") != null ? "hall" : null;
		return Storylines.endsAt(s, st);
	}

	static long seed(ServerPlayer p) { return p.level().getServer().overworld().getSeed(); }

	public static int[] answer(ServerPlayer p, Story st) { return Puzzles.answer(seed(p), st.id(), Puzzles.of(st.sect())); }

	/** At the place with the way known: true when the way is open (now or before); otherwise its deed or riddle is put before the player. */
	static boolean open(ServerPlayer p, Cultivator c, WorldData.Site s, Story st) {
		int bits = c.stories.getOrDefault(st.id(), 0);
		if ((bits & Stories.SOLVED) != 0) return true;
		Lock l = Puzzles.of(st.sect());
		if (l == null) { solve(p, c, st, false); return true; }
		long now = p.level().getGameTime();
		boolean due = now - SHOWN.getOrDefault(p.getUUID(), -100000L) >= AGAIN;
		if (!deedDone(p, c, l.deed())) {
			if (due) { SHOWN.put(p.getUUID(), now); ServerLogic.say(p, Lang.k(P + "deed." + l.deed().name().toLowerCase())); }
			return false;
		}
		if (l.deed() == Deed.STORM_ROD) strike(p);
		if (l.kind() == Kind.NONE) { solve(p, c, st, true); return true; }
		if (due && ServerLogic.live(p).talk == null) { SHOWN.put(p.getUUID(), now); show(p, s, st); }
		return false;
	}

	/** Has the player done what the way asks? */
	static boolean deedDone(ServerPlayer p, Cultivator c, Deed d) {
		return switch (d) {
			case NONE -> true;
			case STORM_ROD -> p.level().isRaining() && Items.LIGHTNING_ROD.asList().stream().anyMatch(it -> holds(p, it));   // any rod, weathered or waxed
			case TORCH -> holds(p, Items.TORCH) || holds(p, Items.SOUL_TORCH);
			case FIRE_WARD -> p.hasEffect(MobEffects.FIRE_RESISTANCE) || c.rootEls().contains(Data.Element.FIRE);
			case ICE -> holds(p, Items.PACKED_ICE) || holds(p, Items.BLUE_ICE);
			case BREATH -> p.hasEffect(MobEffects.WATER_BREATHING) || p.hasEffect(MobEffects.CONDUIT_POWER);
			case POISON -> poisonInPack(p);
		};
	}

	static boolean holds(ServerPlayer p, net.minecraft.world.item.Item it) { return p.getMainHandItem().is(it) || p.getOffhandItem().is(it); }

	static boolean poisonInPack(ServerPlayer p) {
		for (ItemStack s : p.getInventory()) {
			PotionContents pc = s.isEmpty() ? null : s.get(DataComponents.POTION_CONTENTS);
			if (pc == null) continue;
			for (MobEffectInstance e : pc.getAllEffects()) if (e.getEffect().equals(MobEffects.POISON)) return true;
		}
		return false;
	}

	/** The storm answers the copper: a bolt that only looks. */
	static void strike(ServerPlayer p) {
		ServerLevel lv = p.level();
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(lv, EntitySpawnReason.TRIGGERED);
		if (bolt != null) { bolt.setVisualOnly(true); bolt.snapTo(p.getX(), p.getY(), p.getZ()); lv.addFreshEntity(bolt); }
	}

	static void solve(ServerPlayer p, Cultivator c, Story st, boolean say) {
		c.stories.put(st.id(), c.stories.getOrDefault(st.id(), 0) | Stories.SOLVED);
		PRESSED.remove(p.getUUID());
		if (say) ServerLogic.say(p, Lang.k(P + "solved"));
	}

	/** The riddle's screen. */
	public static void show(ServerPlayer p, WorldData.Site s, Story st) {
		Lock l = Puzzles.of(st.sect());
		if (l == null || l.kind() == Kind.NONE) return;
		int[] a = answer(p, st);
		List<Integer> pressed = PRESSED.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
		SectLife.Talk t = new SectLife.Talk(Lang.plain(Lang.k(Stories.key(st, "title"))), Lang.plain(Lang.k(P + "title")));
		inscription(t, p, st, l, a);
		List<String> names = new ArrayList<>();
		for (int i : pressed) names.add(Lang.plain(Lang.k(Puzzles.item(st.sect(), i))));
		String so = names.isEmpty() ? Lang.plain(Lang.k(P + "nothing")) : String.join(", ", names);
		if (l.kind() == Kind.SUM) {
			int sum = 0;
			for (int i : pressed) sum += Puzzles.STONES[i];
			t.say(Lang.k(P + "weigh", sum, Puzzles.target(a)));
		} else t.say(Lang.k(P + "sofar", so));
		for (int i = 0; i < l.pool(); i++) {
			int k = i;
			t.opt(Lang.plain(Lang.k(Puzzles.item(st.sect(), i))), null, true, q -> press(q, s, st, k));
		}
		SectLife.show(p, t);
	}

	/** The lines that solve it: the scale's sum, or the shuffled inscription of the order. */
	static void inscription(SectLife.Talk t, ServerPlayer p, Story st, Lock l, int[] a) {
		if (l.kind() == Kind.SUM) { t.say(Lang.k(P + "scale", Puzzles.target(a))); return; }
		t.say(Lang.k(P + "order"));
		for (int[] x : Puzzles.riddle(seed(p), st.id(), a)) {
			String after = Lang.plain(Lang.k(Puzzles.item(st.sect(), x[1])));
			t.say(x[0] < 0 ? Lang.k(P + "first", after) : Lang.k(P + "after", after, Lang.plain(Lang.k(Puzzles.item(st.sect(), x[0])))));
		}
	}

	static void press(ServerPlayer p, WorldData.Site s, Story st, int i) {
		Lock l = Puzzles.of(st.sect());
		List<Integer> pressed = PRESSED.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
		int r = Puzzles.press(l, answer(p, st), pressed, i);
		if (r == 1) {
			solve(p, ServerLogic.get(p), st, false);
			SectLife.note(p, Lang.plain(Lang.k(Stories.key(st, "title"))), Lang.k(P + "solved"));
			SHOWN.remove(p.getUUID());
			return;
		}
		if (r < 0) { pressed.clear(); ServerLogic.say(p, Lang.k(P + "wrong")); }
		show(p, s, st);
	}

	/** On the journal's page, with the way known and not yet opened: what it asks. */
	static void journal(SectLife.Talk t, ServerPlayer p, Story st) {
		Lock l = Puzzles.of(st.sect());
		if (l == null) return;
		t.say(Lang.k(P + "journal"));
		if (l.deed() != Deed.NONE) t.say(Lang.k(P + "deed." + l.deed().name().toLowerCase()));
		if (l.kind() != Kind.NONE) inscription(t, p, st, l, answer(p, st));
	}
}
