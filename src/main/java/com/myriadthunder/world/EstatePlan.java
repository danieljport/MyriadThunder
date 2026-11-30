package com.myriadthunder.world;

/**
 * 2.5.1.6: a family estate's plan (design section 5.1). TownPlan.build sends a family site that has an estate here; every
 * other family site draws as before. The kit is made from the site and its frozen spec alone, the archetype's drawer draws
 * on it, and the kit closes it; Sites.draw audits and finishes the plan.
 */
final class EstatePlan {
	private EstatePlan() {}

	static Blueprint build(WorldData.Site s) {
		EstateKit k = new EstateKit(s);            // reads s and s.estate only; Blueprint.wild over the ground square; b.kerb = true
		switch (k.e.archetype) {                   // the spec's archetype as drawn (section 2), never the data's
			case "court" -> EstateCourt.court(k);
			case "gatehouse" -> EstateMartial.gatehouse(k);   case "fortress" -> EstateMartial.fortress(k);
			case "stone_fort" -> EstateMartial.stoneFort(k);  case "mountain_stronghold" -> EstateMartial.stronghold(k);
			case "counting_house" -> EstateTrade.countingHouse(k); case "gaming_hall" -> EstateTrade.gamingHall(k);
			case "warren" -> EstateTrade.warren(k);           case "medicine_market" -> EstateTrade.medicineMarket(k);
			case "harbour" -> EstateWater.harbour(k);         case "foundry" -> EstateWater.foundry(k);
			case "courthouse" -> EstateLearned.courthouse(k); case "theatre" -> EstateLearned.theatre(k);
			case "library" -> EstateLearned.library(k);       case "observatory" -> EstateLearned.observatory(k);
			case "ranch" -> EstateLand.ranch(k);
			default -> throw new IllegalStateException("no drawer for " + k.e.archetype);   // the site fails for 60 s and is logged
		}
		k.close();                                 // household check, furnishing, light, zones, sign hook, kerbs
		return k.b;                                // Sites.draw finishes and audits it
	}
}
