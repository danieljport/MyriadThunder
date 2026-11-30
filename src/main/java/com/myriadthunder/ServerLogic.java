package com.myriadthunder;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import com.myriadthunder.core.Codex;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Disclosure;
import com.myriadthunder.core.Hooks;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Physiques;
import com.myriadthunder.core.Data.Attr;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Data.Path;
import com.myriadthunder.core.Data.PillKind;
import com.myriadthunder.core.Lang;
import com.myriadthunder.core.Rules;
import com.myriadthunder.core.View;
import com.myriadthunder.world.QiField;
import com.myriadthunder.world.SectLife;
import com.myriadthunder.world.WorldData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Runs the rules for every player on the server, and turns them into Minecraft. */
public final class ServerLogic {
	private ServerLogic() {}

	static final Gson GSON = new Gson();

	public static final AttachmentType<Cultivator> CULTIVATOR = AttachmentRegistry.create(MyriadThunder.id("cultivator"), b -> b
		.persistent(Codec.STRING.xmap(ServerLogic::fromJson, ServerLogic::toJson))
		.copyOnDeath()
		.initializer(Cultivator::new));

	/** What the player's aura shows to everyone near ("<element>,<rarity>", either part may be empty; "" for none). Not saved. */
	public static final AttachmentType<String> AURA = AttachmentRegistry.create(MyriadThunder.id("aura"), b -> b
		.syncWith(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.all()));

	/** The aura: the first element of the root while meditating or in a burst; Rare and Legendary bodies show their rarity while meditating. */
	static void aura(ServerPlayer p, Cultivator c, Live L) {
		String v = "";
		if (c.created) {
			boolean med = L.still >= 40, burst = Rules.burst(c) > 1;
			if (med || burst) {
				List<Data.Element> root = c.rootEls();
				String el = root.isEmpty() ? "" : root.get(0).name().toLowerCase();
				Physiques.Phys b = c.physDormant ? null : Physiques.get(c.phys);
				String rar = med && b != null && (b.rarity() == Physiques.Rarity.RARE || b.rarity() == Physiques.Rarity.LEGENDARY) ? b.rarity().id() : "";
				v = el + "," + rar;
			}
		}
		String old = p.getAttached(AURA);
		if (v.isEmpty()) { if (old != null) p.removeAttached(AURA); }
		else if (!v.equals(old)) p.setAttached(AURA, v);
	}

	static Cultivator fromJson(String s) {
		try {
			return com.myriadthunder.core.Saves.fromJson(s);
		} catch (Exception e) {
			// 2.5.1.8 (review M2): keep the unreadable text and write it back unchanged, so nothing is lost by saving
			MyriadThunder.LOGGER.error("Could not read a cultivator; starting a new one and keeping the old text untouched", e);
			Cultivator c = new Cultivator();
			c.unread = s;
			return c;
		}
	}

	static String toJson(Cultivator c) { return c.unread != null ? c.unread : GSON.toJson(c); }

	/** Later save versions migrate in core (Saves), so a cultivator always carries over. */
	static Cultivator migrate(Cultivator c) { return com.myriadthunder.core.Saves.migrate(c); }

	public static Cultivator get(ServerPlayer p) {
		Cultivator c = p.getAttachedOrCreate(CULTIVATOR);
		if (c.root.isEmpty()) { c.root = Rules.rollRoot(new Random()); com.myriadthunder.core.Entry.begin(c); }   // 2.4.54: fixed, and unknown until measured
		if (!c.created && c.phys == null) com.myriadthunder.core.Physiques.rollAtCreation(c, RNG);
		return c;
	}

	/** Per-player state that is not saved. */
	public static final class Live {
		long fullSentAt = -1;   // 2.5.1.8 (review M5): the tick of the last full view
		boolean fullOwed;
		int peaceRest;   // 2.4.61: seconds towards the masters' rest on peaceful
		public int startWait;   // 2.5.1.5: ticks a new character has waited for their town this visit (StartTown)
		public String startTown;   // 2.5.1.5: the town this life begins in (rolled once the world is sited), kept for the rest of the visit
		public int startRoll;   // the roll that picks the place in it: fountain or town hall, and which side
		int still, soak, tick;   // soak: ticks kept still, crouched or not (2.4.26: a bath needs no crouch)
		double lastX, lastZ;
		boolean screenOpen, grantedFlight;
		long lastSave;
		int manifestCount;
		long lastStandUsed;
		public QiField.Sample qi;
		boolean wasFlying;
		public SectLife.Talk talk;
		public double okX, okY, okZ;     // the last place the player was allowed to be
		public boolean okSet;
		public String lastZone;
		public String waryAt;   // 2.4.27: the sect whose guards last eyed the demonic path
		public long lastGreet, lastBout;
		public boolean wasWalled;
		public int escort;   // 2.4.55: half seconds a guard has been showing the player out
		public int bounces;  // 2.4.55 (Fable 80): push-backs running to the same allowed spot
		public long dutyToldDay = -1;   // 2.4.56: the day the player was last told their duty
		public String lastSite;
		public String lastHouse;   // 2.5.1.1: the named house's compound the player last stood in, inside a town
		public String trespass;   // 2.4.36: the forbidden place last entered and seen
		public net.minecraft.world.Container theftBox;   // 2.4.36: a chest opened where it is not yours, and what it held
		public net.minecraft.world.inventory.AbstractContainerMenu theftMenu;
		public int theftCount;
		public long climaxAt = -10000;   // 2.4.38: the last confrontation of a story begun
		public long strikeAt = -1000;   // 2.4.36: the last strike on a fellow disciple put on the record
		public int palace;
		/** The court the player stands in (-1 none), of which sect, and when they were last in each (O13). */
		public int court = -1;
		public String courtSite;
		public final long[] courtAt = new long[4];
	}

	static final Map<UUID, Live> LIVE = new HashMap<>();
	static final Random RNG = new Random();

	public static Live live(ServerPlayer p) { return LIVE.computeIfAbsent(p.getUUID(), u -> new Live()); }

	/* ------------------------------------------------------------------ the environment the rules see */

	public static Rules.Env env(ServerPlayer p) {
		Live L = live(p);
		return new Rules.Env() {
			public Random rng() { return RNG; }
			public void msg(String text) { say(p, text); }
			public boolean meditating() { return L.still >= 40; }
			public int takeMartialPill(int m) {
				for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
					ItemStack s = p.getInventory().getItem(i);
					if (s.is(ModContent.PILLS.get(PillKind.MARTIAL)) && s.get(ModContent.MREALM) != null && s.get(ModContent.MREALM) == m) {
						int g = ModContent.grade(s);
						s.shrink(1);
						return g;
					}
				}
				return -1;
			}
			public void pillDone(Data.Recipe r, int grade) {
				give(p, ModContent.pill(r, grade));
				say(p, "The furnace opens: " + r.name() + " (" + Data.GRADE_NAMES[r.tier()] + ", " + Data.GRADES[grade].name() + ").");
				p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8f, 1.2f);
			}
			public void brewFailed(Data.Recipe r) { say(p, "The " + r.name() + " cracks in the furnace. The herbs are lost."); }
			public void onRealm(int r) { celebrate(p, Data.REALMS[Math.min(11, r)].name(), Data.REALMS[Math.min(11, r)].blurb()); }
			public void onMartialRealm(int m) {
				if (m >= 15) celebrate(p, "Ascension", "You broke the heavens with the flesh.");
				else celebrate(p, Data.MARTIAL[m].name(), Data.MARTIAL[m].perk() == null ? "Your body crosses a new threshold." : Data.MARTIAL[m].perk());
			}
			public void onStep() { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.4f); }
			public void onOldAge() { oldAge(p); }
			public void onDuelReady(int m) { ServerPlayNetworking.send(p, new Net.Event("duel_ready", m, 0, 0)); }
			public double qiField() { return L.qi == null ? 1 : L.qi.field * (L.still >= 40 ? L.qi.mat : 1); }
			@Override public boolean depleted() { return L.qi != null && L.qi.depleted; }
			public double bodyField() { return L.qi == null ? 1 : L.qi.body; }
			public boolean bathing() { return L.soak >= 40 && L.qi != null && (L.qi.nearBath || L.qi.greatBath); }
			public double bathBoost() { return L.qi != null && L.qi.greatBath ? Data.GREAT_BATH : 1; }
			public boolean flying() { return airborne(p); }
			public boolean swordFlight() { return Wares.isFlyingSword(p.getMainHandItem()) || Wares.isFlyingSword(p.getOffhandItem()); }
			public void onFlightSpent() {
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
				p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
				p.sendOverlayMessage(Component.literal(get(p).path().qi() ? "Your Qi is spent: you sink back to the ground." : "Your strength is spent: you sink back to the ground.").withStyle(ChatFormatting.RED));
			}
			public void onLayer(com.myriadthunder.core.Methods.Method m, int layer) {
				p.sendSystemMessage(V6Logic.tx(Lang.NS + "cast.layer", Component.translatableWithFallback(m.key(), m.name()), String.valueOf(layer)).withStyle(ChatFormatting.GOLD));
			}
			public void onAbility(com.myriadthunder.core.Abilities.Ability ab) {
				p.sendSystemMessage(V6Logic.tx(Lang.NS + "cast.learned", Component.translatableWithFallback(ab.key(), ab.name())).withStyle(ChatFormatting.GOLD));
			}
			public void onMastery(com.myriadthunder.core.Abilities.Ability ab, int lvl) {
				p.sendOverlayMessage(V6Logic.tx(Lang.NS + "cast.mastery", Component.translatableWithFallback(ab.key(), ab.name()), String.valueOf(lvl)).withStyle(ChatFormatting.AQUA));
			}
			public void onGarden(int herbs) {
				for (int i = 0; i < herbs; i++) give(p, ModContent.ingredient(RNG.nextInt(4) == 0 ? Ingredient.HERB_RARE : Ingredient.HERB_COMMON, pickTier(get(p)), 1));
				say(p, Lang.k(Lang.NS + "sig.garden", herbs));
			}

			public void onTreasure(String sect) {
				var item = com.myriadthunder.V6Wares.TREASURE.get(sect);
				if (item == null) return;
				net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(item);
				st.set(com.myriadthunder.V6Wares.SECT, sect);
				give(p, st);
			}

			public void onRank(int rank) {
				Data.Sect S = Data.sect(get(p).sect);
				celebrate(p, Data.RANKS[rank].name(), S == null ? "" : "You rise in " + S.name() + ".");
			}
		};
	}

	/** In the air by the cultivator's own power (not creative or spectator flight). */
	static boolean airborne(ServerPlayer p) {
		return p.getAbilities().flying && !p.isCreative() && !p.isSpectator();
	}

	public static void say(ServerPlayer p, String text) {
		p.sendSystemMessage(V6Logic.of(text).withStyle(ChatFormatting.GOLD));
	}

	public static void celebrate(ServerPlayer p, String title, String sub) {
		ServerPlayNetworking.send(p, new Net.Event("realm", 0, 0, 0));
		say(p, "✧ " + title + ". " + sub);
		ServerLevel lv = p.level();
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 0.8f);
		lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.3f);
		lv.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.4);
	}

	public static void give(ServerPlayer p, ItemStack s) {
		if (!p.getInventory().add(s)) p.drop(s, false, Prediction.SERVER_ONLY);
	}

	static void oldAge(ServerPlayer p) {
		Cultivator c = get(p);
		say(p, "Your years run out. " + (c.name.isEmpty() ? "You" : c.name) + " closes their eyes, and a new life begins. Your past lives leave an imprint.");
		c.chronicle.add("Life " + c.lives + ": ended at the age of " + Math.round(c.age) + ", in " + Data.REALMS[Math.min(11, c.r)].name() + ".");
		Cultivator n = Rules.rebirth(c, RNG);
		n.lastSeen = System.currentTimeMillis();
		p.setAttached(CULTIVATOR, n);
		com.myriadthunder.world.StartTown.newLife(p, n);   // 2.5.1.5: a new life begins in a town picked by chance
		ServerPlayNetworking.send(p, new Net.Event("open", 0, 0, 0));
	}

	/* ------------------------------------------------------------------ ticking */

	public static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Live L = live(p);
			L.tick++;
			// meditation: crouch and keep still on the ground
			double dx = p.getX() - L.lastX, dz = p.getZ() - L.lastZ;
			L.lastX = p.getX(); L.lastZ = p.getZ();
			boolean seated = p.getVehicle() instanceof com.myriadthunder.creature.Seat;
			if (seated || (p.isShiftKeyDown() && p.onGround() && dx * dx + dz * dz < 1e-4)) L.still++; else L.still = 0;
			if (seated || ((p.onGround() || p.isInWater()) && dx * dx + dz * dz < 1e-4)) L.soak++; else L.soak = 0;
			if (L.still == 40) p.level().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.2, p.getZ(), 20, 0.5, 0.6, 0.5, 0.5);
			Gates.tick(p);
			Cultivator c = get(p);
			if (L.tick % 20 == 11) com.myriadthunder.world.StartTown.tick(p, c);
			if (L.tick % 20 == 0 && c.created) {
				if (L.tick % 1200 == 0) SectLife.checkMaster(p, c);
				// 2.4.61 polish (†): on peaceful the masters also rest with time, one foe's worth every PEACE_REST seconds of play,
				// so a cultivator who meets no beasts is never held at the altar (and so at the next breakthrough pill)
				if (c.killsSinceWin < Data.MASTER_HEAL_KILLS && p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && ++L.peaceRest >= Data.PEACE_REST) { L.peaceRest = 0; c.killsSinceWin++; }
				aura(p, c, L);
				L.qi = QiField.sample(p, c, L.qi);
				if (p.getVehicle() instanceof com.myriadthunder.creature.Seat seat && seat.matGrade() >= 0) L.qi.mat = Data.MAT_MULT[seat.matGrade()];
				Rules.tick(c, 1.0, env(p));
				c = get(p); // a new life may have begun
				applyStats(p, c);
				SpiritGear.second(p, c, L.still >= 40);   // 2.4.29: worn gear, charging while meditating
				com.myriadthunder.world.StoryArts.second(p, c, L.tick);   // 2.4.39: the dead who follow a soul devourer
				if (c.epiphanyLeft > 0) p.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.4, 0.6, 0.4, 0.05);
				if (L.still >= 40 && L.tick % 40 == 0) p.level().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 3, 0.4, 0.5, 0.4, 0.01);
				if (System.currentTimeMillis() - L.lastSave > 60000) { c.lastSeen = System.currentTimeMillis(); L.lastSave = System.currentTimeMillis(); }
			}
			if (L.tick % 10 == 0) sendView(p, L.screenOpen && L.tick % 40 == 0);
		}
		com.myriadthunder.world.FlyingSwords.tick(server);
		SectLife.tick(server);
		com.myriadthunder.world.RankTrials.tick(server);   // 2.4.35: promotion trials
		com.myriadthunder.world.StoryArts.tick(server);   // 2.4.39: the bolts heaven owes
		com.myriadthunder.world.Storylines.tick(server);   // 2.4.39: hatches shut when nobody who knows the way is near (Fable 72)
	}

	/** 2.5.1.8 (review L14): say what time away actually gave. An ordinary body gathers no Qi while away; methods are still practised. */
	static String awayGain(Cultivator c, int k0, int s0, double qi0, double mx0) {
		if (c.path().qi() && c.stepK() > k0) return "advanced " + (c.stepK() - k0) + " step(s)";
		if (c.ms > s0) return "rose " + (c.ms - s0) + " martial stage(s)";
		if (c.path().qi() && c.qi > qi0 + 1e-6) return "gathered Qi";
		if (c.mxp > mx0 + 1e-6) return "kept training";
		return "practised your methods, though your body gathered no Qi";
	}

	public static void onJoin(ServerPlayer p) {
		if (p.getAttached(CULTIVATOR) != null && get(p).unread != null)   // 2.5.1.8 (review M2)
			say(p, "Your cultivation could not be read, so it is kept untouched on disk and you begin afresh here. Report this with your log.");
		Cultivator c = get(p);
		Live L = live(p);
		L.lastX = p.getX(); L.lastZ = p.getZ();
		if (c.lastSeen > 0) DamagePipeline.away(c, (System.currentTimeMillis() - c.lastSeen) / 1000.0);   // a burst does not wait for its owner
		if (c.created && c.lastSeen > 0) {
			double sec = (System.currentTimeMillis() - c.lastSeen) / 1000.0;
			if (sec > 60) {
				double qi0 = c.qi, mx0 = c.mxp;
				int k0 = c.stepK(), s0 = c.ms;
				double used = Rules.offline(c, sec, env(p));
				say(p, String.format("While you were away (%s, counted at a quarter of your base speed) you %s.", dur(used),
					awayGain(c, k0, s0, qi0, mx0)));
			}
		}
		c.lastSeen = System.currentTimeMillis();
		com.myriadthunder.world.StartTown.join(p, c);   // 2.5.1.5: a new character begins in a town
		if (!c.created) ServerPlayNetworking.send(p, new Net.Event("open", 0, 0, 0));
		// flight granted before a restart is still ours to take back
		if (!p.isCreative() && !p.isSpectator() && p.getAbilities().mayfly) L.grantedFlight = true;
		applyStats(p, c);
		sendView(p, true);
	}

	public static void onLeave(ServerPlayer p) {
		Cultivator c = get(p);
		c.lastSeen = System.currentTimeMillis();
		Gates.abort(p);
		LIVE.remove(p.getUUID());
		V6Logic.forget(p);
	}

	static String dur(double sec) {
		int m = (int) Math.round(sec / 60);
		return m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min";
	}

	/* ------------------------------------------------------------------ stats into Minecraft */

	static final Identifier MOD_ATK = MyriadThunder.id("power_attack"), MOD_HP = MyriadThunder.id("power_health"), MOD_ARM = MyriadThunder.id("power_armor"),
		MOD_TGH = MyriadThunder.id("power_toughness"), MOD_SPD = MyriadThunder.id("power_speed"), MOD_ASPD = MyriadThunder.id("power_attack_speed"),
		MOD_KB = MyriadThunder.id("power_knockback"), MOD_FALL = MyriadThunder.id("power_fall"), MOD_INJ = MyriadThunder.id("injury"), MOD_DEBT = MyriadThunder.id("blood_debt");

	public static void applyStats(ServerPlayer p, Cultivator c) {
		if (!c.created) return;
		Rules.D d = Rules.derive(c);
		set(p, Attributes.ATTACK_DAMAGE, MOD_ATK, d.mcAttack, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.MAX_HEALTH, MOD_HP, Math.round(d.mcHealth), AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.ARMOR, MOD_ARM, d.mcArmor, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.ARMOR_TOUGHNESS, MOD_TGH, d.mcToughness, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.MOVEMENT_SPEED, MOD_SPD, d.mcMove, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.ATTACK_SPEED, MOD_ASPD, d.mcAttackSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		set(p, Attributes.KNOCKBACK_RESISTANCE, MOD_KB, d.mcKnockback, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.FALL_DAMAGE_MULTIPLIER, MOD_FALL, d.noFall ? -1 : 0, AttributeModifier.Operation.ADD_VALUE);
		set(p, Attributes.MOVEMENT_SPEED, MOD_INJ, c.injuryLeft > 0 ? -0.15 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		set(p, Attributes.MAX_HEALTH, MOD_DEBT, -com.myriadthunder.world.StoryArts.debtShare(c) - com.myriadthunder.world.StoryArts.scarShare(c), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);   // 2.4.41: blood debt; 2.4.43: rebirth scars
		if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
		// health regeneration from your root and Laws
		if (d.regen > 0 && p.getHealth() < p.getMaxHealth()) p.heal((float) (p.getMaxHealth() * d.regen * 0.5));
		// flight: the body grows light late in Qi Building, and each second in the air burns Qi
		Live L = live(p);
		if (!p.isCreative() && !p.isSpectator()) {
			var ab = p.getAbilities();
			boolean can = d.flightOpen && (d.flightFree || (ab.flying ? fuel(c) > 0 : Rules.canFly(c, d))) && c.chained <= 0;
			boolean sword = Wares.isFlyingSword(p.getMainHandItem()) || Wares.isFlyingSword(p.getOffhandItem());
			// 2.4.27: a wind root flies faster, more with each realm (†: a fifth, and a twentieth a realm from Qi Building)
			double wind = c.rootEls().contains(Data.Element.WIND) ? 1.2 + 0.05 * Math.max(0, Math.floor(d.tau) - 2) : 1;
			float speed = (float) (d.flightSpeed * (sword ? Data.SWORD_FLIGHT_SPEED : 1) * wind);
			if (can) {
				boolean changed = !ab.mayfly || Math.abs(ab.getFlyingSpeed() - speed) > 1e-4;
				ab.mayfly = true;
				ab.setFlyingSpeed(speed);
				L.grantedFlight = true;
				if (changed) p.onUpdateAbilities();
				if (d.flight && !c.flightTold) {
					c.flightTold = true;
					say(p, c.path().qi() ? "With a golden core your body is light enough to ride the wind. Double-tap jump to fly. Every second in the air burns Qi; a flying sword in your hand carries you faster for less."
						: "Your body is light enough to tread the air. Double-tap jump to fly. Every second in the air burns your strength.");
				}
				if (d.flightFree && !c.flightFreeTold) {   // 2.4.58
					c.flightFreeTold = true;
					say(p, Lang.dk(Lang.NS + "flight.free", "Your soul has grown so light that the air bears you of itself. Flying costs you nothing now."));
				}
			} else if (L.grantedFlight && ab.mayfly) {
				boolean was = ab.flying;
				ab.mayfly = false;
				ab.flying = false;
				ab.setFlyingSpeed(0.05f);
				L.grantedFlight = false;
				p.onUpdateAbilities();
				if (was) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
			}
		}
	}

	/** What flight burns: Qi, or training on the martial path. */
	static double fuel(Cultivator c) {
		if (c.path().qi() && c.r < Data.TRUE_IMMORTAL) return c.qi;
		if (c.path().martial() && !c.ascended) return c.mxp;
		return 1;
	}

	static void set(ServerPlayer p, Holder<Attribute> attr, Identifier id, double v, AttributeModifier.Operation op) {
		AttributeInstance inst = p.getAttribute(attr);
		if (inst == null) return;
		if (Math.abs(v) < 1e-6) { inst.removeModifier(id); return; }
		AttributeModifier cur = inst.getModifier(id);
		if (cur != null && Math.abs(cur.amount() - v) < 1e-4) return;
		inst.addOrReplacePermanentModifier(new AttributeModifier(id, v, op));
	}

	/* ------------------------------------------------------------------ the view the client draws */

	/** 2.5.1.8 (review M5): the chronicle entries a view carries (the newest); the whole chronicle stays in the save. */
	public static final int VIEW_CHRONICLE = 200;

	public static void sendView(ServerPlayer p, boolean full) {
		// 2.5.1.8 (review M5): at most one full send a tick per player; a second asked in the same tick rides the next regular send
		Live L = live(p);
		long now = p.level().getServer() == null ? 0 : p.level().getServer().getTickCount();
		if (full) {
			if (L.fullSentAt == now) { L.fullOwed = true; return; }
			L.fullSentAt = now;
		} else if (L.fullOwed) { full = true; L.fullSentAt = now; }
		L.fullOwed = false;
		View v = view(p, full);
		List<String> all = v.c.chronicle;
		if (all != null && all.size() > VIEW_CHRONICLE) v.c.chronicle = new java.util.ArrayList<>(all.subList(all.size() - VIEW_CHRONICLE, all.size()));
		try { ServerPlayNetworking.send(p, new Net.View(GSON.toJson(v))); }
		finally { v.c.chronicle = all; }
	}

	public static void openScreen(ServerPlayer p, String tab) {
		Disclosure.reveal(get(p), tab);   // 2.5.0.0: a section the game opens itself is met from then on
		live(p).screenOpen = true;
		sendView(p, true);
		ServerPlayNetworking.send(p, new Net.Event("open_" + tab, 0, 0, 0));
	}

	/** Whether the player is bathing now, and the bath's boost where they soak (the tests). */
	public static double[] bath(ServerPlayer p) { View v = view(p, false); return new double[]{v.bathing ? 1 : 0, get(p).bathBoost, live(p).soak}; }

	static View view(ServerPlayer p, boolean full) {
		Cultivator c = get(p);
		Rules.D d = Rules.derive(c);
		View v = new View();
		v.c = c;
		v.full = full;
		v.treeYears = com.myriadthunder.world.WorldData.get(p.level().getServer()).treeYears(p.level().getServer());
		Path path = c.path();
		v.need = path.qi() && c.r < Data.TRUE_IMMORTAL ? Rules.need(c) : 0;   // 2.5.1.13 (folded into 2.5.1.9): a True Immortal needs no more qi (infinity broke the view and the server)
		v.mNeed = path.martial() ? Rules.mNeed(c) : 0;
		boolean med = live(p).still >= 40;
		v.meditating = med;
		Live L = live(p);
		QiField.Sample q = L.qi;
		double qf = q == null ? 1 : q.field * (med ? q.mat : 1), bf = q == null ? 1 : q.body;
		boolean bath = L.soak >= 40 && q != null && (q.nearBath || q.greatBath);
		c.bathBoost = q != null && q.greatBath ? Data.GREAT_BATH : 1;
		// what is gathered now: nothing unless cultivating, but for the bodies that gather by themselves (2.4.12)
		v.qiRate = med ? Rules.qiRate(c, d, true, true, qf) : Rules.qiRate(c, d, true, true, qf) * Rules.selfShare(d);
		v.mRate = med || bath ? Rules.mRate(c, d, true, med, bf, bath) : Rules.mRate(c, d, true, true, bf, false) * Rules.selfShare(d);
		v.field = q == null ? 1 : q.field;
		v.bodyField = bf;
		v.matMult = q == null ? 1 : q.mat;
		v.fieldPhase = q == null || q.top == null ? null : q.top.name();
		v.veinText = q == null ? null : q.vein;
		v.depleted = q != null && q.depleted;
		v.zone = q == null ? null : q.zone;
		v.nearBath = q != null && (q.nearBath || q.greatBath);
		v.bathing = bath && c.bathLeft > 0;
		v.flying = airborne(p);
		v.flightOpen = d.flightOpen;
		v.streakOpen = com.myriadthunder.core.LightStreak.open(d.tau);
		v.streakSpeed = com.myriadthunder.core.LightStreak.speed(d.tau);
		v.streakCost = com.myriadthunder.core.LightStreak.costPerBlock(d.tau) * 100;
		v.streaking = com.myriadthunder.world.Streak.active(p);
		v.flightCost = d.flightCost * (Wares.isFlyingSword(p.getMainHandItem()) || Wares.isFlyingSword(p.getOffhandItem()) ? Data.SWORD_FLIGHT_COST : 1);
		v.insRate = Rules.insRate(c, d, true);
		v.found = path.qi() ? Rules.stepFoundation(c) : 0;
		v.mTemper = path.martial() ? Rules.stageTemper(c) : 0;
		v.lifespan = Double.isInfinite(d.lifespan) ? -1 : d.lifespan;
		v.power = d.power;
		v.mcAttack = d.mcAttack; v.mcHealth = d.mcHealth; v.mcArmor = d.mcArmor; v.mcMove = d.mcMove;
		v.crit = d.crit; v.cdmg = d.cdmg; v.dodge = d.dodge; v.dr = d.dr; v.lr = d.lr; v.spd = d.spd; v.pen = d.pen; v.ls = d.ls; v.regen = d.regen; v.loot = d.loot;
		v.resonance = d.resonance;
		v.qiMult = d.qiMult; v.mxpMult = d.mxpMult; v.insMult = d.insMult;
		v.phase = d.phase == null ? "" : d.phase.name();
		v.taijiBand = Data.TAIJI_BANDS[d.taijiBand].name();
		v.realm = Data.REALMS[Math.min(11, c.r)].name();
		v.step = c.r >= 11 ? "Ascended" : Data.REALMS[c.r].steps()[Math.min(c.j, Data.REALMS[c.r].n() - 1)];
		v.martial = Rules.martialName(c.ms);
		v.rootGrade = Data.rootGrade(c.root.size());
		v.core = c.core >= 0 ? Data.CORES[c.core].name() : null;
		v.soul = c.soul >= 0 ? Rules.soulName(c, false) : null;
		v.sea = c.sea >= 0 ? Data.CORES[c.sea].martial() : null;
		v.msoul = c.msoul >= 0 ? Rules.soulName(c, true) : null;
		int fg = Data.foundGrade(c.fp), tg = Data.foundGrade(c.tq);
		v.foundGrade = fg >= 0 ? Data.FOUND_GRADES[fg].name() : null;
		v.temperGrade = tg >= 0 ? Data.FOUND_GRADES[tg].name().replace("Foundation", "Body") : null;
		v.breakWhy = Rules.canBreakthrough(c);
		v.canBreak = v.breakWhy == null;
		v.atLast = Rules.atLastStep(c);
		v.lawsOpen = d.lawsOpen;
		v.flight = d.flight;
		v.gate = Gates.gateName(p);
		v.gateVit = Gates.gateVitality(p);
		v.circMax = Data.CIRC_MAX + (Data.foundGrade(Math.max(c.fp, c.tq)) >= 0 ? 1 : 0);
		v.furnaceSlots = d.furnaceSlots;
		v.regions = c.regions;
		Data.Sect S = Data.sect(c.sect);
		v.sectName = S == null ? null : S.name();
		v.rankName = S == null ? null : Data.RANKS[c.rank].name();
		v.canonName = Data.canon(c.canon).name();
		v.nearFurnace = nearFurnace(p);
		v.tokens = c.tokens;
		v.tau = d.tau; v.reserveMax = d.reserveMax; v.abilSlots = d.abilSlots; v.auxSlots = com.myriadthunder.core.Methods.auxSlots(c);
		v.rules = new java.util.ArrayList<>(d.rules);
		SectLife.fillView(p, c, d, v, full);
		v.hint = hint(c, d, v);
		v.hintWait = v.hint != null && hintWaits(c, v);
		if (c.created) {
			// 2.5.0.0: the Codex and the sections of the K screen, found from the state (see core/CodexData and Disclosure)
			v.gearFound = scanGear(p, c);
			Codex.observe(c, v);
			Disclosure.observe(c, v);
		}
		if (!full) return v;
		Map<String, Integer> bag = bagCounts(p);
		for (Data.Recipe R : Data.RECIPES.values()) {
			if (!Rules.recipeOpen(c, R)) continue;
			if (R.kind() == PillKind.MARTIAL && !path.martial()) continue;
			if (R.kind() == PillKind.BREAKTHROUGH && !path.qi()) continue;
			if (R.kind() == PillKind.ESSENCE && !path.martial()) continue;
			View.RecipeV rv = new View.RecipeV();
			rv.id = R.id(); rv.name = R.name(); rv.desc = R.desc(); rv.tier = R.tier();
			rv.chance = Rules.brewChance(c, d, R);
			rv.time = Rules.brewTime(c, d, R);
			StringBuilder sb = new StringBuilder();
			boolean have = true;
			for (Data.Input in : R.inputs()) {
				int n = bag.getOrDefault(in.kind().name() + "_" + in.tier(), 0);
				if (n < in.count()) have = false;
				if (sb.length() > 0) sb.append(", ");
				sb.append(in.count()).append(" ").append(Data.ingredientName(in.kind(), in.tier())).append(" (").append(n).append(")");
			}
			rv.inputs = sb.toString();
			rv.have = have ? 1 : 0;
			v.recipes.add(rv);
		}
		for (Data.Law LW : Data.LAWS.values()) {
			if (LW.martial() ? !path.martial() : !path.qi()) continue;
			View.LawV lv = new View.LawV();
			lv.id = LW.id(); lv.name = LW.name(); lv.han = LW.han(); lv.tri = LW.tri(); lv.desc = LW.desc(); lv.tier = LW.tier(); lv.martial = LW.martial();
			lv.stars = c.laws.getOrDefault(LW.id(), 0);
			lv.fx = LW.fx().describe(Rules.lawMult(Math.max(1, lv.stars)));
			lv.cost = lv.stars >= Data.MAX_STARS ? 0 : Rules.lawCost(c, d, LW, lv.stars + 1);
			lv.why = Rules.canLearn(c, d, LW.id());
			v.laws.add(lv);
		}
		for (Data.Canon C : Data.CANONS) {
			View.CanonV cv = new View.CanonV();
			cv.id = C.id(); cv.name = C.name(); cv.grade = C.grade(); cv.qi = C.qi(); cv.cost = C.cost(); cv.floor = C.rank();
			cv.side = C.side().describe(1);
			cv.owned = c.canons.contains(C.id());
			cv.active = C.id().equals(c.canon);
			cv.sold = S != null && Data.canonSold(C, S);
			if (!cv.owned) {
				if (!cv.sold) continue;
				cv.why = Rules.canBuyCanon(c, C);
				if (cv.why == null) cv.why = com.myriadthunder.core.Pavilion.screenWhy(C);
			}
			v.canons.add(cv);
		}
		return v;
	}


	/** 2.5.0.0: is spiritual gear, a storage item or a robe in the bag, worn or held? Also meets the Codex entry on storage. */
	static boolean scanGear(ServerPlayer p, Cultivator c) {
		boolean any = false, storage = false;
		net.minecraft.world.entity.player.Inventory inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			if (ModContent.isRobe(s) || s.get(ModContent.GEAR) != null || s.get(ModContent.QI) != null) any = true;
			if (SpiritStorage.isStorage(s)) storage = true;
		}
		if (!any) for (ItemStack s : SpiritGear.worn(p)) if (!s.isEmpty()) { any = true; break; }
		if (storage) Codex.note(c, "storage", Codex.SEEN);
		return any || storage;
	}

	/** One line of advice, like the game's Next steps. */
	/** 2.5.0.0: does the advice name something that waits on the player (the lines above the idle filler in hint())? */
	static boolean hintWaits(Cultivator c, View v) {
		if (!c.created || v.gate != null) return false;
		if (c.freePts > 0 || c.duelPending > 0 || c.ascendReady || c.waitingPill) return true;
		if (c.path().qi() && (v.canBreak || (c.r >= 1 && c.r <= 10 && v.atLast))) return true;
		return c.sect != null && (v.missionDone || (v.promoteWhy == null && v.nextRank != null));
	}

	static String hint(Cultivator c, Rules.D d, View v) {
		if (!c.created) return "Choose your path and begin.";
		if (v.gate != null) return null;
		if (c.freePts > 0) return "Spend " + c.freePts + " attribute points (Body tab).";
		if (c.duelPending > 0 || c.ascendReady) return "Your heart demon waits: face it from the Martial tab.";
		if (c.path().qi() && v.canBreak) {
			if (c.r == 0) return "Break through to Qi Refining (Cultivate tab).";
			if (v.found < 0.999) return "Keep cultivating past the goal to fill your solidity before the breakthrough.";
			return "Hold a " + Data.BT_PILL[c.r] + " and break through (right-click the pill).";
		}
		if (c.path().qi() && c.r >= 1 && c.r <= 10 && v.atLast) return "Defeat the " + Data.REGIONS[c.r].master().name() + " at an altar for its core, then brew the " + Data.BT_PILL[c.r] + ".";
		if (c.waitingPill) return "Brew your martial pill to enter the next martial realm.";
		if (c.circ >= 1) return "Press G as the light crosses the gold mark: a Perfect press gives 30 seconds of cultivation at once.";
		if (c.breathCd <= 0) return "Breath of Heaven is ready (B).";
		if (c.sect != null && v.missionDone) return "Hand in your mission at your sect's mission pavilion.";
		if (c.sect != null && v.promoteWhy == null && v.nextRank != null) return "You may ask an elder of your sect for the rank of " + v.nextRank + ".";
		if (c.sect == null && (Math.floor(d.tau) >= 1 || c.martialRealm() >= 1)) return "Find a sect and pass its test (Sect tab shows the way).";
		if (c.qiPillLeft <= 0 && c.playSec > 420) return "Brew Qi Gathering Pills at a Pill Furnace.";
		if (v.field < 1.15 && c.playSec > 900) return "Qi is thin here. Look for a qi vein, or sit on a cultivation mat.";
		return "Crouch still or sit on a mat to cultivate: qi gathers only while you do.";
	}

	/* ------------------------------------------------------------------ the bag */

	public static Map<String, Integer> bagCounts(ServerPlayer p) {
		Map<String, Integer> m = new HashMap<>();
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			Ingredient k = ModContent.ingredientOf(s);
			if (k != null) m.merge(k.name() + "_" + ModContent.tier(s), s.getCount(), Integer::sum);
		}
		return m;
	}

	static boolean take(ServerPlayer p, Ingredient kind, int tier, int count) {
		for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (ModContent.ingredientOf(s) == kind && ModContent.tier(s) == tier) {
				int n = Math.min(count, s.getCount());
				s.shrink(n);
				count -= n;
			}
		}
		return count == 0;
	}

	static boolean nearFurnace(ServerPlayer p) {
		BlockPos at = p.blockPosition();
		for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -3, -5), at.offset(5, 3, 5))) if (alchemyFurnace(p.level(), q)) return true;
		return false;
	}

	/**
	 * A furnace to brew at: a Pill Furnace anywhere, or (2.4.61 polish) one of the furnaces of a sect's alchemy pavilion,
	 * which are blast furnaces in the drawn halls and were free to disciples in name only.
	 */
	public static boolean alchemyFurnace(net.minecraft.world.level.Level lv, BlockPos q) {
		net.minecraft.world.level.block.state.BlockState st = lv.getBlockState(q);
		if (st.is(ModContent.PILL_FURNACE)) return true;
		if (!st.is(net.minecraft.world.level.block.Blocks.BLAST_FURNACE) || lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
		com.myriadthunder.world.WorldData d = com.myriadthunder.world.WorldData.peek();
		com.myriadthunder.world.WorldData.Site s = d == null ? null : d.siteAt(q.getX(), q.getZ());
		if (s == null || !"sect".equals(s.kind)) return false;
		for (int dy = 0; dy <= 1; dy++) {
			com.myriadthunder.world.WorldData.Zone z = s.zoneAt(q.getX(), q.getY() + dy, q.getZ());
			if (z != null && z.name.startsWith("alchemy")) return true;
		}
		return false;
	}

	/* ------------------------------------------------------------------ actions from the client */

	public static void action(ServerPlayer p, Net.Action a) {
		Cultivator c = get(p);
		Rules.Env env = env(p);
		String why = null;
		switch (a.action()) {
			case "screen" -> live(p).screenOpen = a.value() > 0;
			case "view" -> {}
			// 2.5.0.0: the Codex and the sections of the K screen
			case "codex_read" -> Codex.read(c, a.arg());
			case "ui_seen" -> Disclosure.seen(c, a.arg());
			case "codex_note" -> {
				int bar = a.arg().indexOf('|');
				if (bar > 0 && !Codex.setLine(c, a.arg().substring(0, bar), a.arg().substring(bar + 1)))
					why = Lang.dk(com.myriadthunder.core.UiText.P + "codex.note.refused", "You keep up to 64 notes. Clear one to write another.");
			}
			case "reroll" -> {
				if (c.created) why = "Your root is set for this life.";
				else if (c.entry != com.myriadthunder.core.Entry.OLD) why = Lang.dk(Lang.NS + "entry.noreroll", "Your root and body are fixed at birth. A measuring stone will read them.");
				else if (c.rerolls <= 0) why = "No rerolls left.";
				else { c.root = Rules.rollRoot(RNG); com.myriadthunder.core.Physiques.roll(c, null, RNG); c.rerolls--; }
			}
			case "create" -> {
				Path path = Path.byName(a.arg());
				if (c.created) why = "You have already begun.";
				else if (path == null) why = "Choose a path.";
				else if ((why = Rules.pathFits(c, path)) != null) {}
				else {
					Rules.create(c, path, p.getName().getString());
					c.lastSeen = System.currentTimeMillis();
					if (com.myriadthunder.core.Entry.unread(c)) say(p, com.myriadthunder.world.StartTown.inTown(p)
						? Lang.dk(Lang.NS + "entry.begin.town", "You begin on the %s path. Your spirit root is not yet known: the recruiter of any sect office in this town will measure it. Press K for your cultivation, G to circulate, B for Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only while you do.", path.label)
						: Lang.dk(Lang.NS + "entry.begin", "You begin on the %s path. Your spirit root is not yet known: a sect's liaison hut in the villages, a sect office in a town, or a sect's examiner will measure it. Press K for your cultivation, G to circulate, B for Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only while you do.", path.label));
					else say(p, "You begin on the " + path.label + " path with a " + Data.rootGrade(c.root.size()) + " of " + Rules.rootText(c) + ". Press K for your cultivation, G to circulate, B for Breath of Heaven. Crouch still or sit on a mat to cultivate: qi gathers only while you do.");
				}
			}
			case "commit" -> why = commit(p, c, a.arg());
			case "advance" -> why = Rules.advance(c, env);
			case "breakthrough" -> why = Gates.breakthrough(p);
			case "circulate" -> {
				if (Gates.gateName(p) != null) { Gates.guard(p, -1); break; }
				int q = Rules.circulate(c, a.value(), env);
				if (q < 0) why = "No circulation charge ready.";
				else {
					String[] names = {"Perfect", "Good", "Weak"};
					p.sendOverlayMessage(Component.literal(names[q] + " " + (c.path() == Path.MARTIAL ? "tempering strike" : "circulation")).withStyle(q == 0 ? ChatFormatting.GOLD : q == 1 ? ChatFormatting.AQUA : ChatFormatting.GRAY));
					if (q == 0) p.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 12, 0.3, 0.5, 0.3, 0.05);
				}
			}
			case "breath" -> {
				if (c.breathCd > 0) why = "Breath of Heaven returns in " + (int) Math.ceil(c.breathCd) + " s.";
				else { c.breathLeft = Rules.BREATH_LEN; c.breathCd = Rules.BREATH_CD; p.sendOverlayMessage(Component.literal("Breath of Heaven: x3 for 30 seconds").withStyle(ChatFormatting.AQUA)); }
			}
			case "guard" -> Gates.guard(p, a.value());
			case "skip" -> Gates.skip(p);
			case "gear" -> { if (c.created) Codex.note(c, "gear", Codex.UNDERSTOOD); SpiritGear.open(p); }          // 2.4.29: the equipment page
			case "storage" -> { SpiritStorage.open(p, 0); if (SpiritStorage.places(p, 0) > 0) Codex.note(c, "storage", Codex.UNDERSTOOD); }   // 2.4.32: spiritual storage
			case "streak" -> com.myriadthunder.world.Streak.act(p, a.arg());     // 2.4.29: Light Streak
			case "forge" -> com.myriadthunder.world.Forge.act(p, a.arg(), a.value());   // 2.4.30: the forge screen
			case "duel" -> why = Gates.startDuel(p);
			case "spend" -> {
				try { why = Rules.spend(c, Attr.valueOf(a.arg()), (int) Math.max(1, a.value())); } catch (IllegalArgumentException e) { why = "Unknown attribute."; }
			}
			case "learn" -> why = Rules.learn(c, a.arg());
			case "divine_skip" -> { if ("bagua".equals(c.sect) && com.myriadthunder.world.Director.skip(p)) say(p, Lang.k(Lang.NS + "sig.divine.skipped")); }
			case "master_leave" -> { if (c.master != null) { say(p, com.myriadthunder.core.Lang.k(com.myriadthunder.core.Lang.NS + "master.left", c.masterName)); com.myriadthunder.world.SectMasters.release(p); com.myriadthunder.core.Halls.leave(c); } }
			case "leave" -> { if (c.sect != null) { com.myriadthunder.world.SectMasters.release(p); SectLife.left(p, c); Rules.leave(c); say(p, "You leave your sect. What you have learned stays with you."); } }
			case "canon" -> {
				Data.Canon C = Data.canon(a.arg());
				if (!c.canons.contains(C.id()) && !c.methods.known.containsKey(com.myriadthunder.core.Methods.ofCanon(C.id()))) why = com.myriadthunder.core.Pavilion.screenWhy(C);
				else why = Rules.buyCanon(c, a.arg());
			}
			case "talk" -> SectLife.answer(p, (int) a.value());
			case "mission_drop" -> { if (c.mission != null && c.mission.day >= 0) com.myriadthunder.world.Missions.drop(p); else if (c.mission != null) { c.mission = null; say(p, "You give up the mission."); } }
			case "brew" -> why = brew(p, c, a.arg(), (int) Math.max(1, a.value()));
			case "toggle" -> {
				if (a.arg().equals("auto")) c.autoAdvance = !c.autoAdvance;
				if (a.arg().equals("flawless")) c.onlyFlawless = !c.onlyFlawless;
			}
			case "refine" -> why = Rules.refineRoot(c, a.arg());
			case "v6_main" -> why = c.created ? com.myriadthunder.core.Methods.setMain(c, a.arg()) : null;
			case "v6_aux" -> why = c.created ? com.myriadthunder.core.Methods.setAux(c, (int) a.value(), a.arg()) : null;
			case "v6_slot" -> why = c.created ? Rules.slotAbility(c, Rules.derive(c), (int) a.value(), a.arg()) : null;
			case "v6_aim" -> {
				int i = (int) a.value();
				if (!c.created) break;
				if (i < 0) c.strikeRegion = -1;
				else if (!com.myriadthunder.core.Points.full(c, i)) why = com.myriadthunder.core.Lang.dk(com.myriadthunder.core.Lang.NS + "why.points.aim", "Open all nine points of a region to strike there.");
				else c.strikeRegion = i;
			}
			case "v6_comprehend" -> why = c.created ? com.myriadthunder.core.Methods.comprehend(c, Rules.derive(c).tau, a.arg()) : null;
			case "rebirth" -> {
				if (!c.ascended) why = "Only an ascended cultivator may choose a new life.";
				else {
					Cultivator n = Rules.rebirth(c, RNG);
					n.lastSeen = System.currentTimeMillis();
					p.setAttached(CULTIVATOR, n);
					com.myriadthunder.world.StartTown.newLife(p, n);   // 2.5.1.5: a new life begins in a town picked by chance
					ServerPlayNetworking.send(p, new Net.Event("open", 0, 0, 0));
				}
			}
			default -> why = "Unknown action.";
		}
		if (why != null && !a.action().equals("screen")) p.sendOverlayMessage(V6Logic.of(why).withStyle(ChatFormatting.RED));
		applyStats(p, get(p));
		sendView(p, true);
	}

	/** A Dual cultivator commits to one path: the body must allow it. Returns why not, or null. */
	static String commit(ServerPlayer p, Cultivator c, String arg) {
		Path path = Path.byName(arg);
		if (!c.created) return "Begin your cultivation first.";
		if (c.path() != Path.DUAL || path == null || path == Path.DUAL) return "Only a Dual cultivator can commit to one path.";
		if (path == Path.CULTIVATOR && c.r >= 3) return "You can commit to the cultivation path until Core Formation.";
		if (path == Path.MARTIAL && c.martialRealm() >= Data.MART_GOLDEN) return "You can commit to the martial path until Entering Heavens Beyond the Path.";
		String why = Rules.pathFits(c, path);
		if (why != null) return why;
		c.path = path.name();
		say(p, "You commit to the " + path.label + " path for this life.");
		return null;
	}

	/** mt_v6_path_commit */
	public static void pathCommit(ServerPlayer p, String path) {
		Cultivator c = get(p);
		String why = commit(p, c, path);
		if (why != null) p.sendOverlayMessage(V6Logic.of(why).withStyle(ChatFormatting.RED));
		applyStats(p, c);
		sendView(p, true);
	}

	/** mt_v6_point_open: the next point of a region, if the click was for that point (two quick clicks open one point). */
	public static void pointOpen(ServerPlayer p, int region, int point) {
		Cultivator c = get(p);
		if (!c.created || region < 0 || region >= com.myriadthunder.core.Points.REGIONS.length) return;
		if (point != c.points[region]) { sendView(p, true); return; }
		String why = com.myriadthunder.core.Points.openNext(c, region);
		if (why != null) p.sendOverlayMessage(V6Logic.of(why).withStyle(ChatFormatting.RED));
		else {
			var r = com.myriadthunder.core.Points.REGIONS[region];
			String P = com.myriadthunder.core.Lang.NS + "points.";
			p.sendOverlayMessage(V6Logic.tx(P + "opened", Component.translatableWithFallback(r.key(), r.name())).withStyle(ChatFormatting.GOLD));
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.6f + 0.1f * c.points[region]);
			if (com.myriadthunder.core.Points.full(c, region)) {
				p.sendSystemMessage(V6Logic.tx(P + "sealed", Component.translatableWithFallback(r.key(), r.name()), Component.translatableWithFallback(r.key() + ".seal", r.sealText())).withStyle(ChatFormatting.GOLD));
				if (c.strikeRegion < 0) c.strikeRegion = region;
				if (com.myriadthunder.core.Points.vitalOpen(c) >= com.myriadthunder.core.Points.VITAL * com.myriadthunder.core.Points.REGIONS.length)
					p.sendSystemMessage(V6Logic.tx(P + "unity.done").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		}
		applyStats(p, c);
		sendView(p, true);
	}

	/** mt_v6_physique_roll: the banked free roll of a v5 cultivator. */
	public static void physiqueRoll(ServerPlayer p) {
		Cultivator c = get(p);
		if (!c.created) return;
		String msg = com.myriadthunder.core.Physiques.freeRoll(c, RNG);
		p.sendSystemMessage(V6Logic.of(msg).withStyle(ChatFormatting.LIGHT_PURPLE));
		applyStats(p, c);
		sendView(p, true);
	}

	static String brew(ServerPlayer p, Cultivator c, String id, int times) {
		Data.Recipe R = Data.RECIPES.get(id);
		if (R == null) return "Unknown recipe.";
		if (!Rules.recipeOpen(c, R)) return "That region's recipes are not open to you yet.";
		if (!nearFurnace(p)) return "Stand by a Pill Furnace, or a furnace of your sect's alchemy pavilion, to brew.";
		String last = null;
		for (int n = 0; n < times; n++) {
			Map<String, Integer> bag = bagCounts(p);
			for (Data.Input in : R.inputs()) if (bag.getOrDefault(in.kind().name() + "_" + in.tier(), 0) < in.count()) return n > 0 ? null : "Missing " + Data.ingredientName(in.kind(), in.tier()) + ".";
			last = Rules.startBrew(c, R);
			if (last != null) return n > 0 ? null : last;
			// 2.4.30: a thermal array by the furnace: the brew finishes sooner
			if (com.myriadthunder.world.Formations.near(p.level(), p.blockPosition(), "thermal") > 0) { var b = c.furnace.get(c.furnace.size() - 1); b.left *= 1 - com.myriadthunder.core.FormationRules.THERMAL_BREW; }
			for (Data.Input in : R.inputs()) take(p, in.kind(), in.tier(), in.count());
		}
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.9f);
		return null;
	}

	/* ------------------------------------------------------------------ pills */

	public static void usePillItem(ServerPlayer p, ItemStack stack, PillItem item) {
		Cultivator c = get(p);
		if (!c.created) { say(p, "Begin your cultivation first (press K)."); return; }
		int tier = ModContent.tier(stack), grade = ModContent.grade(stack);
		if (item.kind == PillKind.BREAKTHROUGH) {
			String why = Gates.breakthrough(p);
			if (why != null) p.sendOverlayMessage(Component.literal(why).withStyle(ChatFormatting.RED));
			else Motion.pill(p, item.kind, grade);   // 2.5.1.15
			return;
		}
		if (item.kind == PillKind.MARTIAL) {
			Integer m = stack.get(ModContent.MREALM);
			say(p, "The " + (m == null ? "martial pill" : Data.MART_PILL[m]) + " is swallowed by itself when your martial experience is full at the gate of " + (m == null ? "its realm" : Data.MARTIAL[m].name()) + ". Keep it in your bag.");
			return;
		}
		Attr attr = null;
		String a = stack.get(ModContent.ATTR);
		if (a != null) try { attr = Attr.valueOf(a); } catch (IllegalArgumentException ignored) {}
		String[] why = new String[1];
		String msg = Rules.usePill(c, item.kind, tier, grade, attr, why);
		if (msg == null) { p.sendOverlayMessage(Component.literal(why[0] == null ? "Nothing happens." : why[0]).withStyle(ChatFormatting.RED)); return; }
		Motion.pill(p, item.kind, grade);   // 2.5.1.15
		stack.shrink(1);
		p.sendOverlayMessage(Component.literal(msg).withStyle(ChatFormatting.GREEN));
		p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.6f, 1.4f);
		applyStats(p, c);
	}

	/* ------------------------------------------------------------------ the world gives */

	/** Spirit herbs from plants and leaves. */
	public static void onBlockBroken(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		Cultivator c = get(p);
		if (!c.created || p.isCreative()) return;
		double common, rare;
		if (state.is(BlockTags.FLOWERS)) { common = 0.40; rare = 0.10; }
		else if (state.is(BlockTags.LEAVES)) { common = 0.05; rare = 0.015; }
		else if (state.is(BlockTags.CROPS)) { common = 0.15; rare = 0.04; }
		else if (state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.SAPLINGS)) { common = 0.25; rare = 0.04; }
		else return;
		Rules.D d = Rules.derive(c);
		double loot = d.loot;
		if (RNG.nextDouble() < common * loot) Block.popResource(level, pos, ModContent.ingredient(Ingredient.HERB_COMMON, pickTier(c), 1));
		if (RNG.nextDouble() < rare * loot) Block.popResource(level, pos, ModContent.ingredient(Ingredient.HERB_RARE, pickTier(c), 1));
	}

	/** Beast cores and herbs from the foes you defeat, and martial experience. */
	public static void onKill(ServerPlayer p, LivingEntity killed) {
		Cultivator c = get(p);
		if (!c.created) return;
		com.myriadthunder.world.Missions.onKill(p, killed);   // 2.4.17: a named beast, or the night's beasts in the fields
		com.myriadthunder.world.SectEventRun.onKill(p, killed);   // 2.4.57: a beast of the tide
		Rules.D d = Rules.derive(c);
		double gap = killed instanceof com.myriadthunder.creature.Npc n && n.cultivator() ? Math.max(-4, Math.min(4, n.tau - d.tau)) : 0;
		fireKill(p, killed, false, gap);
		if (gap >= 1) c.killsAbove++; // the Blood Moon Cult counts these
		boolean hostile = killed instanceof net.minecraft.world.entity.monster.Enemy;
		if (!hostile && !(killed instanceof Player)) {
			// beasts that are not hostile give a little martial experience and no cores
			if (c.path().martial() && killed.getMaxHealth() >= 8) Rules.onKill(c, d, killed.getMaxHealth() * 0.3, env(p));
			// 2.4.59 (softlock hunt): on peaceful no hostile creature lives, so the altar's masters count any beast you fell
			// toward their rest, or no master core (and no breakthrough pill) could be had after the first
			else if (killed.getMaxHealth() >= 8 && p.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && c.killsSinceWin < Data.MASTER_HEAL_KILLS) c.killsSinceWin++;
			return;
		}
		Rules.onKill(c, d, killed.getMaxHealth(), env(p));
		ServerLevel lv = p.level();
		double loot = d.loot;
		if (RNG.nextDouble() < 0.40 * loot) Block.popResource(lv, killed.blockPosition(), ModContent.ingredient(Ingredient.BEAST_CORE, pickTier(c), 1));
		if (RNG.nextDouble() < 0.15 * loot) Block.popResource(lv, killed.blockPosition(), ModContent.ingredient(Ingredient.HERB_COMMON, pickTier(c), 1));
		if (RNG.nextDouble() < 0.08 * loot) Block.popResource(lv, killed.blockPosition(), ModContent.ingredient(Ingredient.HERB_RARE, pickTier(c), 1));
	}

	/**
	 * Tell the listeners (the Encounter Director) that a player defeated a creature. gap: the creature's realm minus the
	 * player's. Altar masters pass 0, because the altar rolls its own Heaven-Defying encounter (Jump.win).
	 */
	public static void fireKill(ServerPlayer p, LivingEntity killed, boolean master, double gap) {
		Cultivator c = get(p);
		String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType()).toString();
		Hooks.fire(new Hooks.KillEvent(p.getUUID(), type, master, Math.max(1, Math.min(10, c.regions)), gap,
			p.level().dimension().identifier().toString(), killed.getX(), killed.getY(), killed.getZ()));
	}

	/** Herbs and cores come from your highest open region most of the time, otherwise from one below. */
	static int pickTier(Cultivator c) {
		int top = Math.max(1, Math.min(10, c.regions));
		if (top == 1 || RNG.nextDouble() < 0.7) return top;
		return 1 + RNG.nextInt(top - 1);
	}

	public static boolean isMaster(LivingEntity e) { return Gates.sessionOfMob(e) != null; }

	public static List<ServerPlayer> players(MinecraftServer s) { return s.getPlayerList().getPlayers(); }
}
