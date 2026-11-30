package com.myriadthunder.core;

/** The v6 interface text that is not part of a data table: element rules, combos, kinds, screen and HUD labels. */
public final class V6Text {
	private V6Text() {}

	public static final String P = Lang.NS;

	static void init() {
		// the unique rule a root of each element carries
		rule("edge", "Edge", "Every 5th hit is a guaranteed critical.");
		rule("growth", "Growth", "+2% damage for every 5 seconds of a fight, up to +40%.");
		rule("tide", "Tide", "Stores 20% of the damage you take and releases it with your next ability.");
		rule("overheat", "Overheat", "You know Overheat: spend 10% of your health for +50% damage for 6 seconds.");
		rule("bulwark", "Bulwark", "15% of your defence is added to your attack.");
		rule("affinity", "Tribulation affinity", "Tribulation lightning deals 10% less to you.");
		rule("slipstream", "Slipstream", "Each dodge adds 5% movement speed for 5 seconds (up to 5 times).");
		rule("shatter", "Shatter", "A frozen foe takes 60% more from your next hit.");
		for (Abilities.Combo k : Abilities.COMBOS) Lang.def(k.key(), k.name());
		for (Abilities.Kind k : Abilities.Kind.values()) Lang.def(P + "kind." + k.id(), switch (k) {
			case STRIKE -> "Strike"; case AREA -> "Area"; case WARD -> "Ward"; case BUFF -> "Buff"; case MOVEMENT -> "Movement"; case ULTIMATE -> "Ultimate"; });
		for (Methods.Grade g : Methods.GRADES) Lang.def(P + "grade." + g.name().toLowerCase(), g.name());
		Lang.def(P + "element.taiji", "Taiji");
		Lang.def(P + "element.none", "Neutral");
		Lang.def(P + "status.frozen", "Frozen");
		Lang.def(P + "status.stunned", "Stunned");

		// paths a body allows
		Lang.def(P + "path.only.martial", "Martial Artist path");
		Lang.def(P + "path.only.qi", "Cultivator or Dual path");
		Lang.def(P + "path.only.dual", "Dual path");
		Lang.def(P + "path.only.any", "any path");

		// the Methods tab
		Lang.def(P + "tab.methods", "Methods");
		Lang.def(P + "methods.main", "Main method");
		Lang.def(P + "methods.main.none", "No main method. Choose one below.");
		Lang.def(P + "methods.aux", "Supporting arts");
		Lang.def(P + "methods.aux.slot", "Support %s");
		Lang.def(P + "methods.aux.empty", "Empty");
		Lang.def(P + "methods.known", "Methods you know");
		Lang.def(P + "methods.layer", "Layer %s of 9");
		Lang.def(P + "methods.layer.next", "next layer in %s of practice");
		Lang.def(P + "methods.layer.slow", "(half speed: %s)");
		Lang.def(P + "methods.slow.grade", "its grade is above your realm");
		Lang.def(P + "methods.slow.pole", "your balance leans away from it");
		Lang.def(P + "methods.qi", "+%s cultivation as main method");
		Lang.def(P + "methods.drift", "Taiji drift %s per layer");
		Lang.def(P + "methods.drift.centre", "Drifts %s toward the centre per layer");
		Lang.def(P + "methods.grants", "Layers 3, 6 and 9: %s");
		Lang.def(P + "methods.capstone", "Capstone: %s");
		Lang.def(P + "methods.reversed", "Reversed Meridians: cultivation x0.5 for %s.");
		Lang.def(P + "methods.fragments", "Fragments: %s");
		Lang.def(P + "methods.fragment", "%s: %s of 3 fragments");
		Lang.def(P + "methods.set_main", "Main");
		Lang.def(P + "methods.set_main.tip", "Practise it as your main method. Switching reverses your meridians: cultivation x0.5 for 20 minutes. Layers are kept.");
		Lang.def(P + "methods.set_aux", "Support");
		Lang.def(P + "methods.set_aux.tip", "Practise it as a supporting art: its passives and abilities, layers at half speed.");
		Lang.def(P + "methods.clear", "Clear");
		Lang.def(P + "methods.comprehend", "Comprehend");
		Lang.def(P + "methods.comprehend.tip", "Spend %s insight to raise this method one grade (once per method).");
		Lang.def(P + "methods.req", "Needs: %s");
		Lang.def(P + "methods.grade", "%s grade");

		// abilities
		Lang.def(P + "abilities", "Abilities");
		Lang.def(P + "abilities.slots", "Ability slots (%s open). Click an ability, then a slot.");
		Lang.def(P + "abilities.slot", "%s");
		Lang.def(P + "abilities.slot.empty", "Slot %s: empty");
		Lang.def(P + "abilities.slot.locked", "Slot %s: opens at %s");
		Lang.def(P + "abilities.mastery", "Mastery %s");
		Lang.def(P + "abilities.cd", "%s s cooldown");
		Lang.def(P + "abilities.cost", "%s%% of your reserve");
		Lang.def(P + "abilities.pick", "Pick");
		Lang.def(P + "abilities.picked", "Picked: %s. Now click a slot.");
		Lang.def(P + "abilities.unslot", "Remove");
		Lang.def(P + "abilities.known", "Abilities you know");
		Lang.def(P + "abilities.put", "Here");
		Lang.def(P + "abilities.unpick", "Cancel");
		Lang.def(P + "abilities.line", "%s (%s, %s). %s");
		Lang.def(P + "abilities.reserve", "Qi reserve");
		Lang.def(P + "abilities.combos", "Phase combos: cast a phase, then within 3 seconds the phase it generates, for +40% damage and both statuses. Wood into Fire, Fire into Earth, Earth into Metal, Metal into Water, Water into Wood.");
		Lang.def(P + "abilities.keys", "Cast with the ability keys (Z, R, H, Y, N and U by default; change them in Controls).");
		Lang.def(P + "abilities.elrule", "Your root's element rules:");
		Lang.def(P + "realm.core", "Core Formation");
		Lang.def(P + "realm.soul", "Nascent Soul");

		// casting
		Lang.def(P + "cast.cooldown", "%s returns in %s s.");
		Lang.def(P + "cast.reserve", "Not enough qi in reserve.");
		Lang.def(P + "cast.notarget", "No foe in reach.");
		Lang.def(P + "cast.empty", "No ability in that slot.");
		Lang.def(P + "cast.disabled", "You cannot act right now.");
		Lang.def(P + "cast.combo", "%s!");
		Lang.def(P + "cast.mastery", "%s rises to mastery %s.");
		Lang.def(P + "cast.learned", "You learn %s.");
		Lang.def(P + "cast.layer", "%s reaches layer %s.");
		Lang.def(P + "cast.method", "You take in the %s.");
		Lang.def(P + "cast.fragment", "A fragment of the %s (%s of 3).");
		Lang.def(P + "cast.tide", "Tide released");
		Lang.def(P + "cast.edge", "Edge");
		Lang.def(P + "cast.shatter", "Shatter");
		Lang.def(P + "cast.frozen", "Frozen");
		Lang.def(P + "cast.staggered", "Interrupted");

		// HUD
		Lang.def(P + "hud.taiji", "Taiji %s");

		// items (behaviour the Opus side gives to the Sonnet side's items)
		Lang.def(P + "item.method_scroll.use", "Right-click to take in the method.");
		Lang.def(P + "item.ability_scroll.use", "Right-click to learn the ability.");
		Lang.def(P + "item.method_fragment.use", "Right-click to add it to your fragments. Three complete a method.");
		Lang.def(P + "item.blood_essence_pill.use", "Right-click: double your damage for 60 seconds, at a cost of 5 years of lifespan.");
		Lang.def(P + "item.unknown_method", "The writing on it has faded.");
		Lang.def(P + "item.blood_essence.done", "Blood Essence burns in your veins: damage doubled for 60 seconds. Five years of your life are spent.");
		Lang.def(Lang.NS + "alch.blood.thin", "The Blood Essence comes out %s grade, too thin to hold, and seeps away. It holds only at High grade or finer.");
		Lang.def(Lang.NS + "jump.blood_drop", "Among its remains: a Blood Essence Pill.");

		// commands
		Lang.def(P + "cmd.method", "Learned %s and set it as your main method.");
		Lang.def(P + "cmd.ability", "Learned %s.");
		Lang.def(P + "cmd.unknown", "No such id: %s");
	}

	private static void rule(String id, String name, String text) {
		Lang.def(P + "rule." + id, name);
		Lang.def(P + "rule." + id + ".text", text);
	}
}
