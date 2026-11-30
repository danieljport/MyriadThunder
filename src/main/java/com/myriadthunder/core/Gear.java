package com.myriadthunder.core;

import java.util.List;

/**
 * 2.4.29 (plan 3A, 3C, 8A): spiritual gear, in one table so the balance bot and the game agree. A piece works while its
 * qi lasts: armour turns part of each blow and spends qi doing it, a ring quickens the ability reserve, a pendant shortens
 * what ails you, a belt clasp adds health. At no qi a piece gives nothing (never less than nothing) until it is charged
 * again, by meditating with it worn or in the charging slot. Gear touches only combat, never the qi you gather, so the
 * pacing is unchanged by design. Every number is †.
 */
public final class Gear {
	private Gear() {}

	/**
	 * The slots of the equipment page, in order. The two rings share a kind. Then the charging slot (any item with qi)
	 * and, from 2.4.31, the look: a sect robe whose look is drawn in place of the worn robe's (it gives nothing else).
	 */
	public static final String[] SLOTS = {"head", "body", "legs", "feet", "ring", "ring", "pendant", "belt", "soul", "charge", "look", "storage"};
	public static final int N = SLOTS.length, CHARGE = 9, LOOK = 10, STORAGE = 11;

	/**
	 * 2.4.32: spiritual storage. The things stored are kept with the cultivator, not in the pouch or ring (so the inner
	 * world of 2.5 can take them over); the storage item worn in its slot sets how many places are open. A martial body
	 * carries a few places of its own. Storage only moves items, so it has no balance effect.
	 */
	public static final java.util.Map<String, Integer> STORAGE_ITEMS = java.util.Map.of("qiankun_pouch", 27, "spatial_ring", 54, "sumeru_ring", 108);
	/** The places a martial artist carries without any storage item (†). */
	public static final int MARTIAL_PLACES = 9;
	/** Places shown at once, and the most there can be. */
	public static final int PAGE = 54, MAX_PLACES = 108 + MARTIAL_PLACES;

	/** Open places: the worn storage item's (0 if none) and the martial body's. */
	public static int places(int itemPlaces, boolean martial) { return Math.min(MAX_PLACES, Math.max(0, itemPlaces) + (martial ? MARTIAL_PLACES : 0)); }

	/** Pages of PAGE places that the open places fill (at least one). */
	public static int pages(int places) { return Math.max(1, (places + PAGE - 1) / PAGE); }

	/** By grade (1 cold iron, 2 meteorite steel or jade, 3 spirit steel): the share of a blow one armour piece turns. */
	public static final double[] ARMOUR = {0, 0.03, 0.05, 0.08};
	/** A sect robe in the chest slot with qi in it, by cloth grade (1 cotton, 2 silk, 3 jade silk): the share of a blow it turns. */
	public static final double[] ROBE = {0, 0.02, 0.04, 0.06};
	/** A ring: how much faster the ability reserve fills (two rings add). */
	public static final double[] RING = {0, 0.10, 0.20, 0.35};
	/** A pendant: how much shorter a harmful effect lasts on you. */
	public static final double[] PENDANT = {0, 0.10, 0.20, 0.30};
	/** A belt clasp: extra health points (two to a heart). */
	public static final double[] BELT = {0, 2, 4, 6};

	/** Qi a piece spends: armour and robe for each blow it turns, a ring each second the reserve is filling, a pendant each effect it shortens. */
	public static final double HIT_QI = 1, RING_QI = 0.1, PENDANT_QI = 2;
	/** While meditating: the share of its whole qi an item in the charging slot gains a second (two minutes to fill), and a worn piece (a quarter as fast). */
	public static final double CHARGE_RATE = 1 / 120.0, WORN_RATE = CHARGE_RATE / 4;
	/** The ability reserve (0 to 1) charging an item costs a second. */
	public static final double CHARGE_RESERVE = 0.01;

	/** A worn piece as the rules see it: its slot kind, grade and whether it has qi left. */
	public record Piece(String kind, int grade, boolean charged) {}

	/** What the worn pieces give together. */
	public record Bonus(double armour, double regen, double ease, double health) {
		public static final Bonus NONE = new Bonus(0, 0, 0, 0);
	}

	public static Bonus sum(List<Piece> worn) {
		double turned = 1, regen = 0, ease = 0, health = 0;
		for (Piece p : worn) {
			if (!p.charged() || p.grade() < 1) continue;
			int g = Math.min(3, p.grade());
			switch (p.kind()) {
				case "head", "body", "legs", "feet" -> turned *= 1 - ARMOUR[g];
				case "robe" -> turned *= 1 - ROBE[g];
				case "ring" -> regen += RING[g];
				case "pendant" -> ease = Math.max(ease, PENDANT[g]);
				case "belt" -> health = Math.max(health, BELT[g]);
				default -> {}
			}
		}
		return new Bonus(1 - turned, regen, ease, health);
	}

	/** Whether an item of this slot kind may go in slot i. */
	public static boolean fits(int i, String kind, boolean hasQi) {
		if (i == CHARGE) return hasQi;
		if (i == LOOK) return "robe".equals(kind);
		return kind != null && kind.equals(SLOTS[i]);
	}

	static void selfTest(java.util.function.BiConsumer<Boolean, String> check) {
		Bonus full = sum(List.of(new Piece("head", 3, true), new Piece("body", 3, true), new Piece("legs", 3, true), new Piece("feet", 3, true), new Piece("robe", 3, true)));
		check.accept(full.armour() > 0.30 && full.armour() < 0.40, "a full spirit steel set and a jade silk robe turn about a third of a blow");
		check.accept(sum(List.of(new Piece("head", 3, false))).armour() == 0, "armour with no qi turns nothing");
		check.accept(Math.abs(sum(List.of(new Piece("ring", 1, true), new Piece("ring", 3, true))).regen() - 0.45) < 1e-9, "two rings add");
		check.accept(places(108, true) == 117 && places(0, false) == 0 && places(27, true) == 36 && pages(117) == 3 && pages(54) == 1 && pages(0) == 1, "storage places and pages");
		check.accept(fits(STORAGE, "storage", false) && !fits(STORAGE, "ring", true), "the storage slot takes a storage item");
		check.accept(fits(CHARGE, null, true) && !fits(CHARGE, "head", false) && fits(4, "ring", true) && fits(5, "ring", true) && !fits(0, "ring", true), "slots take their own kind");
	}
}
