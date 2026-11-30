package com.myriadthunder.world;

import com.myriadthunder.ModContent;
import com.myriadthunder.ServerLogic;
import com.myriadthunder.Wares;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Roster;
import com.myriadthunder.core.Rules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * A sect's own trade (2.4.10): the outer court's market, priced in qi crystals, and the vault's shelf of goods for
 * contribution beside its treasures, which still ask a vault token each.
 */
public final class SectTrade {
	private SectTrade() {}

	static final String P = Lang.NS;
	/** What one crystal of each grade is worth in Lowest crystals: eight to one up the grades. */
	static final int[] WORTH = {1, 8, 64};

	/* ------------------------------------------------------------------ paying in crystals */

	/** The player's crystals that pay at a stall (Lowest, Low and Medium), in Lowest crystals. */
	public static int purse(ServerPlayer p) {
		int n = 0;
		for (int g = 0; g < WORTH.length; g++) n += SectLife.count(p, Wares.CRYSTAL_ITEM[g]) * WORTH[g];
		return n;
	}

	/**
	 * Pay n Lowest crystals' worth: the smallest crystals first, then one larger crystal at a time, with the change
	 * given back in Low and Lowest crystals. False (and nothing taken) if the purse is short.
	 */
	public static boolean pay(ServerPlayer p, int n) {
		if (n <= 0) return true;
		if (purse(p) < n) return false;
		int left = n;
		for (int g = 0; g < WORTH.length && left > 0; g++) {
			int have = SectLife.count(p, Wares.CRYSTAL_ITEM[g]);
			int take = g == 0 ? Math.min(have, left) : Math.min(have, (left + WORTH[g] - 1) / WORTH[g]);
			SectLife.pay(p, Wares.CRYSTAL_ITEM[g], take);
			left -= take * WORTH[g];
		}
		if (left < 0) {
			int change = -left;
			if (change >= 8) ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[1], change / 8));
			if (change % 8 > 0) ServerLogic.give(p, new ItemStack(Wares.CRYSTAL_ITEM[0], change % 8));
		}
		return true;
	}

	/* ------------------------------------------------------------------ the market (stalls by the merchant's post) */

	record Ware(ItemStack stack, int price) {}

	/** A stall's goods by its index (handoff 12): herbs, mats and arrays, weapons, furnace and food. Prices in Lowest crystals. */
	static List<Ware> stall(int stall, Cultivator c) {
		int tier = Math.max(1, Math.min(10, c.regions));
		return switch (Math.floorMod(stall, 4)) {
			case 0 -> List.of(new Ware(ModContent.ingredient(Data.Ingredient.HERB_COMMON, tier, 4), 1), new Ware(ModContent.ingredient(Data.Ingredient.HERB_RARE, tier, 2), 2),
				new Ware(ModContent.ingredient(Data.Ingredient.BEAST_CORE, tier, 1), 2));
			case 1 -> List.of(new Ware(new ItemStack(Wares.MAT_ITEM[0]), 3), new Ware(new ItemStack(Wares.FORMATION_ITEM), 14), new Ware(new ItemStack(Wares.BATH_ITEM), 6));
			case 2 -> List.of(new Ware(Wares.weapon(Data.WeaponKind.SWORD, 0), 7), new Ware(Wares.weapon(Data.WeaponKind.SABRE, 0), 7), new Ware(Wares.weapon(Data.WeaponKind.SPEAR, 0), 7),
				new Ware(Wares.weapon(Data.WeaponKind.FLYING_SWORD, 0), 12));
			default -> List.of(new Ware(new ItemStack(ModContent.PILL_FURNACE_ITEM), 5), new Ware(new ItemStack(Wares.MAT_ITEM[1]), 10), new Ware(new ItemStack(Items.BREAD, 6), 1));
		};
	}

	/** What the stall pays for a herb or core, in Lowest crystals: the town's emerald worth over three. */
	static double sellWorth(ItemStack st) {
		Data.Ingredient k = ModContent.ingredientOf(st);
		if (k == null || k == Data.Ingredient.MASTER_CORE) return 0;
		return ModContent.tier(st) * (k == Data.Ingredient.HERB_COMMON ? 0.25 : k == Data.Ingredient.HERB_RARE ? 0.75 : 1.0) / 3.0;
	}

	/** A sect merchant's talk: anyone the sect lets into its outer court may buy. */
	static void market(ServerPlayer p, Cultivator c, WorldData.Site s, Roster.Member m, SectLife.Talk t) {
		t.say(Lang.dk(P + "market.greet", "\"The sect's market. Prices are in qi crystals; low-grade and medium-grade crystals are taken too, and change is given.\""));
		int purse = purse(p);
		t.say(Lang.dk(P + "market.purse", "Your purse is worth %s lowest-grade qi crystals.", purse));
		if (SectDays.today(p.level()) == Schedule.Festival.FOUNDING) t.say(Lang.dk(P + "market.founding", "\"Founding Day! A quarter off everything on the stall.\""));
		for (Ware w0 : stall(stallOf(s, m), c)) {
			Ware w = new Ware(w0.stack(), SectDays.price(p.level(), w0.price()));
			t.opt(Lang.dk(P + "market.buy", "%s x %s: %s qi crystals", w.stack.getCount(), w.stack.getHoverName().getString(), w.price), null, purse >= w.price, q -> {
				if (pay(q, w.price)) ServerLogic.give(q, w.stack.copy());
				SectLife.talkAgain(q, s, m);
			});
		}
		t.opt(Lang.dk(P + "market.sell", "Sell the herbs and beast cores you carry"), Lang.dk(P + "market.sell.tip", "Higher-tier herbs fetch more, and rare herbs and beast cores more still."), true, q -> {
			double worth = 0;
			for (int i = 0; i < q.getInventory().getContainerSize(); i++) {
				ItemStack st = q.getInventory().getItem(i);
				double v = sellWorth(st);
				if (v <= 0) continue;
				worth += st.getCount() * v;
			}
			int pay = (int) Math.round(worth);
			if (pay <= 0) { ServerLogic.say(q, Lang.dk(P + "market.sell.none", "You carry nothing the merchant wants, or too little to be worth a crystal.")); return; }
			for (int i = 0; i < q.getInventory().getContainerSize(); i++) { ItemStack st = q.getInventory().getItem(i); if (sellWorth(st) > 0) st.setCount(0); }
			pay = Math.min(pay, 4096);
			if (pay >= 8) ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[1], pay / 8));
			if (pay % 8 > 0) ServerLogic.give(q, new ItemStack(Wares.CRYSTAL_ITEM[0], pay % 8));
			ServerLogic.say(q, Lang.dk(P + "market.sold", "Sold for %s lowest-grade qi crystals' worth.", pay));
		});
	}

	/** Which stall a merchant keeps: the index of their post among the site's merchant posts (their order in the roster). */
	static int stallOf(WorldData.Site s, Roster.Member m) {
		int i = 0;
		for (Roster.Member o : s.roster) { if (o == m) return i; if ("merchant".equals(o.role)) i++; }
		return m.id;
	}

	/* ------------------------------------------------------------------ the vault's goods for contribution */

	/** One line of the vault's goods: base price in contribution (times 1.9 to the realm), and how many a week. */
	record Good(String key, String en, int base, int week) {}

	static final Good[] GOODS = {
		new Good("herbs", "8 spirit herbs", 10, 8),
		new Good("rareherbs", "4 rare spirit herbs", 25, 6),
		new Good("cores", "2 beast cores", 25, 6),
		new Good("lowcrystals", "8 low-grade qi crystals", 40, 4),
		new Good("medcrystals", "2 medium-grade qi crystals", 60, 3),
		new Good("lowmat", "a spirit silk cultivation mat", 60, 2),
		new Good("bath", "an herbal bath", 30, 2),
		new Good("formations", "2 formation cores", 80, 2),
		new Good("weapon", "a Mystic Steel weapon", 200, 1),
	};

	/** A week of game days: the goods shelf is filled again each one. */
	static final long WEEK = 7L * 24000L;

	static ItemStack good(int i, WorldData.Site s, Cultivator c) {
		int tier = Math.max(1, Math.min(10, c.regions));
		return switch (GOODS[i].key) {
			case "herbs" -> ModContent.ingredient(Data.Ingredient.HERB_COMMON, tier, 8);
			case "rareherbs" -> ModContent.ingredient(Data.Ingredient.HERB_RARE, tier, 4);
			case "cores" -> ModContent.ingredient(Data.Ingredient.BEAST_CORE, tier, 2);
			case "lowcrystals" -> new ItemStack(Wares.CRYSTAL_ITEM[1], 8);
			case "medcrystals" -> new ItemStack(Wares.CRYSTAL_ITEM[2], 2);
			case "lowmat" -> new ItemStack(Wares.MAT_ITEM[1]);
			case "bath" -> new ItemStack(Wares.BATH_ITEM);
			case "formations" -> new ItemStack(Wares.FORMATION_ITEM, 2);
			default -> Wares.weapon("sword".equals(s.sect) ? Data.WeaponKind.FLYING_SWORD : Data.WeaponKind.values()[(int) Math.floorMod(s.seed, 4)], 1);
		};
	}

	/** A good's price for this cultivator: its base, times 1.9 to the realm, as all contribution is earned. */
	static int price(int i, Cultivator c) {
		double tau = Math.max(1, Math.floor(Rules.derive(c).tau));
		return (int) Math.round(GOODS[i].base * Math.pow(1.9, tau));
	}

	/** Fill the shelf again if a new week has begun. */
	static void restock(WorldData.Site s, long gameTime) {
		int week = (int) (gameTime / WEEK);
		if (s.goods != null && s.goods.length == GOODS.length && s.goodsWeek == week) return;
		s.goods = new int[GOODS.length];
		for (int i = 0; i < GOODS.length; i++) s.goods[i] = GOODS[i].week;
		s.goodsWeek = week;
	}

	/** The goods shelf, added to the vault's talk: contribution only, no token. */
	static void goods(ServerPlayer p, WorldData.Site s, SectLife.Talk t) {
		Cultivator c = ServerLogic.get(p);
		if (!s.sect.equals(c.sect)) return;
		restock(s, p.level().getGameTime());
		t.say(Lang.dk(P + "vault.goods", "The goods shelf asks only contribution: no token. It is filled again each week. You hold %s contribution.", Math.round(c.merit)));
		// 2.4.15: herbs, beast cores and crystals come from what the sect has made (SectResources), the rest each week
		t.say(Lang.dk(P + "res.shelf", "Herbs, beast cores and crystals are what the sect's fields, beasts and vein have made: the more they make, the fuller the shelf."));
		for (int i = 0; i < GOODS.length; i++) {
			int k = i, cost = price(i, c), made = SectResources.units(s, GOODS[i].key), left = made >= 0 ? made : s.goods[i];
			String label = Lang.dk(P + "vault.goods." + GOODS[i].key, GOODS[i].en);
			t.opt(made >= 0 ? Lang.dk(P + "res.goods.line", "%s: %s contribution (%s in store)", label, cost, left) : Lang.dk(P + "vault.goods.line", "%s: %s contribution (%s left this week)", label, cost, left), null, left > 0 && c.merit >= cost, q -> {
				Cultivator cc = ServerLogic.get(q);
				restock(s, q.level().getGameTime());
				int now = price(k, cc);
				boolean fromStore = SectResources.units(s, GOODS[k].key) >= 0;
				if ((fromStore ? SectResources.units(s, GOODS[k].key) : s.goods[k]) <= 0 || cc.merit < now) return;
				if (fromStore ? !SectResources.take(s, GOODS[k].key) : s.goods[k]-- <= 0) return;
				cc.merit -= now;
				SectLife.data(q).touch();
				ServerLogic.give(q, good(k, s, cc));
				SectLife.vault(q, s);
			});
		}
	}
}
