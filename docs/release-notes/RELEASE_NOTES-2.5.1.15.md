# Myriad Thunder 2.5.1.15 release notes

2026-11-30. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This jar holds the last three builds of the 2.5.0 visuals. **2.5.1.13** shows your cultivation round your body as an aura, **2.5.1.14** makes every fighter strike with their whole body and gives each technique a movement of its own, and **2.5.1.15** shows a pill when it is swallowed. They are pictures and movement only: no rule, number or piece of land changes. Items marked † are my choices; following your ruling of 2026-11-29 they stand as approved unless you say otherwise. One of them may touch lore (which sects fight with fists), and I name it below.

**The two lore proposals of 2.5.1.9** (the yin and yang wording at the Eight Trigrams registrar, and the 150 stories of fallen disciples) still wait for you, in `previous/RELEASE_NOTES-2.5.1.9.md`.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.15-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.15.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were, and **everything in this jar reaches older worlds too**.

## How to see it in game

1. **Your aura.** Walk about: only a faint haze of your element shows. Press **M** to release your aura: the full form of your realm shows, with dark pressure waves rolling along the ground. Press M again to draw it back in. Stand still for two seconds (meditation) and the full aura shows with qi drawn in.
2. **An elder's aura.** Walk into a sect at a time of meditation and watch the elders and disciples sit to cultivate: an elder's aura is plainly bigger than a disciple's.
3. **A breakthrough.** Break through to the next realm: the old form gathers into your heart and the new one bursts out with a flash and two rings along the ground.
4. **Movement.** Fight with a sword: it cuts in three strokes in turn. Unarmed, an Iron Mountain disciple throws fists and a Verdant disciple pushes palms. Cast any technique and watch the body: palms push, fists drive, seals press down, a raised arm calls the sky.
5. **Pills.** Swallow a pill: the hand comes to the mouth, and a light in the pill's colour rises round you. Its size and shape follow the grade (a few motes for Low up to a burst for Peak).

There are contact sheets of the aura forms, the poses and the pill effects in `screenshots-2.5.1.15/`.

## 2.5.1.13: the cultivation aura

Your cultivation now shows round your body, as in the aura design you approved (v10, 23 November): one form for each realm, each grown out of the last, in the colour of your root, larger with each realm. Others near you see it too, and sect members carry theirs.

- **Concealed until released** (your ruling of 19 November). Walking about, only a faint haze of your element shows. Press **M** † to release it to everyone near. Releasing adds no pressure of its own; realm pressure works as before †.
- **Cultivating shows it.** While you meditate the full aura shows with qi drawn in from round you, more of it each realm †.
- **Fighting dims it.** For five seconds after a blow given or taken the aura shows at half strength, with nothing drawn in.
- **The forms.** Qi Gathering draws motes into a glow at the dantian; Qi Refining circles them as an orbit with a star for each step; Core Formation shows the core breathing; Nascent Soul the soul above the crown; Heavenly Being the four seasons as a halo; Four Axis the bearings of light; Integration heaven and earth as a coin over the head and the world on your skin; Star Shattering a crown of stars; the Vessel a rune arch behind you; Quasi-Immortal a sun and moon round you with day and night on the skin; True Immortal the old body shed like a husk.
- **The martial path** shows on the body itself: steam at the breath, a red haze that closes over the skin at Peak Master, Gang Qi as a film on the skin from Three Flowers (gold from Five Energies), a crystal skin and the Manifestation behind you at Entering Heavens, a calm white outline beyond. A dual cultivator has one aura with both forms round one heartbeat.
- **The foundation ring** at your waist follows the setting from 2.5.1.11 (K, Options): while releasing qi (the default), always, or hidden. The Laws you hold are marked on it as trigrams at their bearings. "Always" shows it wherever the aura shows, not while concealed †.
- **First person** you see only the pressure rings on the ground, so nothing comes between you and the world.
- **Sect members** within 48 blocks of a player carry an aura by their realm and their sect's element †. The roster holds no foundation or core for them, so theirs is a fair one for the realm †. They are concealed too, until they fight or sit to cultivate.
- **Qi effects off** (K, Options) hides every aura, films included.
- The old element swirl that showed on the body while meditating is replaced by the new aura; the rare body glow stays †.

## 2.5.1.14: attack movement

- **Every fighter moves like one.** Players and the people of the world now strike with their whole body. A sword cuts in three strokes in turn, a sabre chops in two, a spear thrusts in two, fists jab, cross and uppercut, and palms push. The pose follows the weapon in hand and is timed by the swing you already see, so it never runs ahead of the blow.
- **Unarmed people fight in their sect's way †** (may touch lore). Iron Mountain, Tiger Crane, Vajra, Blood Moon and Dragon disciples throw fists; every other sect strikes with open palms; townsfolk and family members use palms too. Your own character, unarmed, mixes a jab, a cross and a palm †.
- **Every technique has its own movement.** All 110 techniques, sect signature arts and story arts included, have a pose: palm pushes, spiral palms, heavy and rapid fists, sword qi cuts, thrown lances, seals pressed down, a two finger point, a raised arm calling the sky, stomps, sweeps, a roar, crossed and rooted wards, gathering and mudra buffs, a dash and a glide, and four ultimates. A technique at higher mastery lunges a little further.
- **Talismans, flying swords, pressure points and pills.** Throwing a talisman flicks it from two fingers, sending a flying sword points the sword seal, a pressure point strike is a quick two finger jab, and swallowing a pill brings the hand to the mouth with the head tipped back.
- **Seen by everyone.** Other players see your movement and you see theirs. It is only the look of the body: no blow lands sooner or later because of it.
- **Left handed fighters** strike with the left arm, and a blow from the off hand mirrors the pose.
- **What stays as it was.** Your own arm in first person keeps the vanilla swing †. Monsters keep their own swing, as do bodies that are gliding, swimming, sleeping, riding or falling dead. Mining keeps the vanilla swing; a sword or axe used to break a block still swings its weapon pose †.
- **Some techniques share a pose with the nearest movement †** (for example Golden Bell crosses the arms, Vine Lash uses the wide sword qi cut, Great Flood uses the heaven ultimate). Each can have its own pose later.

## 2.5.1.15: pill effects

- **Every pill shows itself when swallowed.** A light rises round the body that took it, in the colour of the pill's kind †: white gold for Breakthrough, jade for Qi, violet for Enlightenment, pale blue for Ward, amber for Essence, green for Longevity, white for Harmony, gold for Attribute, ember for Martial, crimson for Blood Essence, lilac for Body Tempering and orange for Bloodline Awakening.
- **Grade by shape and size.** A Low pill gives a few motes, a Mid pill a swirl, a High pill a ring and a Peak pill a burst, each a little larger than the last.
- **Each kind has its mark.** A Breakthrough Pill spreads a ring at the feet, a Harmony Pill turns a taiji circle beneath you, a Blood Essence Pill leaves a red haze, and the body pills add lines of heat over the body.
- **Seen by everyone near you,** on players and on the people of the world alike. A new pill on the same body replaces the last effect rather than piling up.
- **Follows the effects setting.** With effects off you see none of it; the swallowing movement still plays, as it is movement, not an effect †.

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 25,861 checks, 0 failed (2.5.1.12: 24,603). New: the aura's forms and states, every pose and every technique's movement |
| Old towns, estates and worlds (town prints) | pass: every older set draws as before, 0 changed, including the 2.5.1.3 and 2.5.1.6 worlds, the 2.5.1.6 households and the plan 21 capital and estates |
| Old worlds' land files | pass: the 13, 16, 18 and 18 files of earlier worlds unchanged |
| Client tests | pass: `aura` (your aura reaches your client; concealed and released; twelve realms, each never smaller than the last; breakthroughs; sect members by realm; off hides all), `motion` (every pose held at wind up and hit on two bodies, every technique resolves, server moves reach the client, an NPC's sword swing is posed and a zombie's is not, every pill kind at its grades, ten pills a second capped), `damage` (blows land as before), `effects`, `skins` and `looks` (the drawn skins, 3D pieces and family looks unchanged with the aura film and the poses on the same bodies) |
| Pacing | not run: no progression change |

## The Fable audits

- **The aura (2.5.1.13).** No crash. Seven findings, all seven acted on: the skin film is now its own slightly larger model, so it lies over robes and armour instead of under them; it is not drawn in fog, under water or past the effects' reach; the aura's state is cleared when a world closes, so a new world never starts released or with a false breakthrough; first person shows no haze; only a cultivation seat counts as cultivating, not a horse or a boat; sect members' auras are drawn only within 48 blocks, so none keeps a stale state; and, when I joined it to the sect skins, a sect member's aura is found by the body's own id rather than a search by position.
- **Attack movement (2.5.1.14).** Both mixin points are right on 26.3, every humanoid body reaches them, the threading is safe, layers follow the pose and first person is untouched. Fixed from it: gliding, swimming, riptide and dying are read from the body; monsters keep vanilla; swings are counted from the game's own swing record, so the inventory picture cannot race it; the off hand mirrors; a length check on the pose key.
- **Pill effects (2.5.1.15)** use only the effects framework's public calls (no mixin, no render code of their own), which the 2.5.1.11 audit covers.

## Costs (measured)

- **Aura:** 23 auras at once take 0.42 ms of a frame; a concealed aura is 1 quad and a released one 111.
- **Pills:** ten pills a second on each of two bodies leaves 2 effects alive (cap 64), 0.02 ms a frame.
- **Network:** the aura's state is sent only when it changes (released, fighting, cultivating, idle), only to players who see the body and have the mod.

## Known and left for later

- **Sect members' foundations and cores** are not in their rosters, so their aura shows a fair one for their realm.
- **The sky tint of an ultimate and its calligraphy flash** are still left for later (2.5.1.12).
- **With a server without the mod**, M does nothing and says nothing.

## Proposals for you (†)

1. **M** releases and draws back the aura; releasing adds no pressure of its own.
2. Meditation shows the full aura with qi drawn in; "Always" for the foundation ring means wherever the aura shows.
3. Sect members' auras within 48 blocks, by realm and sect element, with a fair foundation and core; the old meditation swirl retired, the rare body glow kept.
4. **May touch lore:** unarmed Iron Mountain, Tiger Crane, Vajra, Blood Moon and Dragon disciples fight with fists, every other sect with palms; your own character mixes jab, cross and palm.
5. Your own first person arm and mining keep the vanilla swing; some techniques share a pose for now.
6. The pill colours by kind; the swallowing movement plays even with effects off.

## Next

The 2.5.0 visuals are complete with this jar. Next come the family skins (House Xuan in red, gold and black), the beards and adornment engine, and then the families line.
