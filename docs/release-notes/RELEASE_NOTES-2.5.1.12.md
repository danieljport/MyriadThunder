# Myriad Thunder 2.5.1.12 release notes

2026-11-30. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This jar holds three builds of the 2.5.0 visuals. **2.5.1.10** draws every item at 32 px, **2.5.1.11** is the effects framework, which draws qi on your own computer from one small message, and **2.5.1.12** gives each of the 110 techniques a picture of its own from the pixel art strips. Nothing in the land, the numbers of a fight or progression changes. Items marked † are my choices; following your ruling of 2026-11-29 they stand as approved unless you say otherwise. None of them touches lore or pacing.

**The two lore proposals of 2.5.1.9** (the yin and yang wording at the Eight Trigrams registrar, and the 150 stories of fallen disciples) still wait for you. They are in `previous/RELEASE_NOTES-2.5.1.9.md`.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.12-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.12.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were, and **everything in this jar reaches older worlds too**.

## How to see it in game

1. **The 32 px items.** Open your inventory or the creative tabs: every item picture is drawn at twice the old size. Pills of the same kind look different at Low, Mid, High and Peak (a plain rim for Low up to a gold rim for Peak), and a small gem in the bottom right corner shows the pill's region tier.
2. **The effects settings.** Press K and open **Options**: **Qi effects** (full, light or off) and **Foundation ring** (while releasing qi, always or hidden; it has nothing to show until the aura comes in 2.5.1.13).
3. **The attack graphics.** Press K, learn and slot a technique, and cast it on a creature (Z, X, C and the other ability keys). Try the same technique at Qi Gathering, Core Formation and Heavenly Being: each tier makes it markedly larger. From half mastery a ring of runes turns at your feet as you cast.

There are pictures of the item pages in `screenshots-2.5.1.12/` (from the items tour).

## 2.5.1.10: every item at 32 px

- **Every item picture is now 32 px.** 214 item pictures are drawn at twice the old size: the weapons and spirit armour of every tier, rings, pendants and belt clasps, talismans, scrolls and fragments, qi crystals and vein hearts, herbs and cores, the Wanderer's Journal, the jade slip, letters, festival and war banners, doors and every pill. The sect robes' icons came at 32 px with 2.5.1.9.
- **Pills show their grade in the picture.** A Low, Mid, High and Peak pill of the same kind now look different, instead of the same pill with a tinted mark. The three pills that carry no grade (Blood Essence, Bloodline Awakening and Body Tempering) keep one picture, drawn at Mid.
- **The tier pip.** The pill's region tier used to tint the whole pill, which would spoil the new pictures. A small gem in the bottom right corner now carries the region colour instead, on every graded pill, every martial pill and the four herbs and cores, whose art now keeps its own colours †.
- **Martial pills by realm, grade by pip.** Each of the fourteen martial pills has its own picture by martial realm; their grade shows as a second small gem in the bottom left corner (grey, green, blue, gold) †.
- **New pictures where none had come yet**, drawn in the style of the cut art rather than waiting for the art prompts †: the cotton, silk and jade silk robes, the cold iron, spirit steel, meteorite steel and gold essence copper ingots, raw cold iron, jade, jade silk, silk cloth, cotton seeds, the eighteen sect banners, and the residence token (three ranks of case and sixteen turns of its needle).
- **Not used:** the sixth method scroll picture (the mod has five grades) and the Tiger Crane and Iron Mountain seal sheets are kept in the art folder †.
- **The old layered pictures are gone** (the 16 px pill body, the 24 pill marks, the core light, the herb sparkle and the master core frame), and the generators that drew them stop. The Python generators can no longer write over a 32 px picture.

## 2.5.1.11: the effects framework

Every picture of qi in a fight is now drawn by your own game from one small message the server sends when it happens, instead of the server sending clouds of particles. That lets techniques be large, animated and in their own art, and it costs the server and the network almost nothing.

- **Qi effects setting** (full by default †). Light draws at most 20 effects, the near ones only (64 blocks), and leaves out the small extra parts; off draws none. The fight is the same whichever you choose. The setting is kept on your computer, not in the world.
- **Foundation ring setting**: while releasing qi, always or hidden (while releasing qi by default, your ruling of 23 November).
- **A budget.** The effects measure their own cost each frame. Over 2 ms of a frame on average † they first stop blending between frames, then drop the small parts and half of what they draw, and come back once the frame is well under. Caps on full: 64 effects, 8,000 quads, 160 blocks †.
- **Size is the realm.** One staircase sets the size of every technique: a jump at each tier and 12 % more for each step inside a tier. An ultimate is 5 blocks across at the start, 13 at Core Formation, 32 at Heavenly Being, 80 at Star Shattering and 109 at the top, as in the design you approved (v12).
- **Fog and water.** The effects fade into fog as light does, rather than painting the fog colour.

## 2.5.1.12: attack graphics

Every technique now has a picture of its own, drawn from the pixel art strips (your choice of pixel art only), by the design's rules: the colour is the element, the shape is the kind of technique, the size is your realm, and the detail is your mastery.

- **All 110 techniques.** Strikes fly from the hand or fall on the target and burst there; areas rain, whirl, mist or ring the ground round you; wards close round the body; buffs glow on the body and the ground; movement leaves its start, trail and landing; ultimates gather over the target, fall and strike, leaving a mark on the ground. The 19 story arts without art of their own borrow the nearest element's †.
- **Mastery shows.** From half mastery a ring of runes turns at your feet as you cast; yang techniques turn it sunwise and yin ones against the sun. An ultimate always has it from Core Formation.
- **The realm shows.** From Heavenly Being a strike or area brings a faint phantom of the technique over the target, and from Star Shattering a ring of law opens round where it lands.
- **Chains, combos and statuses.** Chain Lightning hops from target to target; the five element combos show their own art; Frozen and Paralysed show on the one held; a point strike lights the region struck.
- **Only the picture changed.** Hit areas, damage and timing are as before, so a high realm's ultimate looks far wider than it hits †. Buffs that last still send their small particles each second.

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 24,603 checks, 0 failed (2.5.1.9: 23,966). New: every item texture is 32 px and every item has its model and lang key; the effects data and the size staircase |
| Old towns, estates and worlds (town prints) | pass: every older set draws as before, 0 changed, including the 2.5.1.3 and 2.5.1.6 worlds, the 2.5.1.6 households and the plan 21 capital and estates |
| Old worlds' land files | pass: the 13, 16, 18 and 18 files of earlier worlds unchanged |
| Client tests | pass: `items32` (328 registered items, none without a definition, model or lang key; 439 stacks on 13 inventory pages), `effects` (a real cast reaches the client; 330 of 330 effects made for the 110 techniques at three sizes, none missing; thirty at once 0.32 ms a frame; light keeps its cap; off draws nothing; far effects culled), `skins` and `looks` (the 2.5.1.9 skins and family looks unchanged with the new render pipeline beside them) |
| Generators | pass: a full run of the Python generators with the 32 px art held back changes none of the 191 drawn files |
| Pacing | not run: no progression change |

## The Fable audit

Fable audited the effects framework (the new render pipeline, network message and draw path) before it was handed in. **No crash or hard fault.** Five findings, all fixed in the drop:
1. In fog, the black of a light strip was painted with the fog colour. The effects now have their own shader that fades the added light by the fog.
2. If the game ever refused the effects' render type, the fallback would have drawn the black; it now falls back to a type that adds light.
3. The cost guard now also times the writing of the vertices, the larger half of the cost.
4. The effects no longer sort their quads on the CPU, which added light does not need.
5. Effects are cleared when you change dimension or respawn, so none plays on at the old place.

Also from its questions: an effect name over 96 characters is refused before it is sent, and a resource reload resets the effect data. 2.5.1.10 changed only pictures, models and Python, so it needed no audit.

## Costs (measured)

- **Effects:** thirty at once take 0.32 ms of a frame (budget 2 ms), 1,321 quads; on light the cap of 20 holds; off draws nothing; an effect 400 blocks away is culled.
- **Network:** one small message for each cast, chain hop, combo, status and point strike, sent only to players within 160 blocks who have the mod.
- **Shaders:** the effects' pipeline is built on first use, which can cause one short hitch the first time a technique is drawn.

## Known and left for later

- **The sky tint of an ultimate and the flash of its calligraphy** (design v12) are left for later †.
- **Held weapons and armour** still use the old 3D models; models that show grade and element (plan 09 stage C) would be new art, a separate build if you want it.
- The vein heart item shows only its fourth picture, as before; the other four are drawn but unused.

## Proposals for you (†)

1. The tier pip on pills, herbs and cores, and the grade pip on martial pills, with the herb and core art keeping its own colours.
2. The pictures drawn in house where no art had come (3 robes, 9 materials, 18 sect banners, the residence token).
3. Qi effects full by default; the 2 ms budget; caps of 64 effects, 8,000 quads and 160 blocks.
4. The 19 story arts borrow the nearest element's art.
5. A high realm's ultimate looks wider than it hits.
6. The sky tint and calligraphy flash of ultimates left for later.

## Next

2.5.1.13 (the cultivation aura), 2.5.1.14 (attack movement) and 2.5.1.15 (pill effects) are handed in and come together as the next jar.
