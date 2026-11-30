# Myriad Thunder 2.2.0 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.2.0 of the v6 plan (framework phase 3: physiques and the pure martial path, with their art). It includes everything in 2.1.0 (methods, abilities and elements).

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.2.0-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.2.0.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 and 2.1.0 saves load as they were (save version 4 migrates on first load). A pre-v6 character gets the Ordinary Body and one free roll for a better body.

## What is new

- **24 physiques** in four rarities (Common 60%, Uncommon 28%, Rare 10%, Legendary 2%), rolled with the spirit root; the Reroll button rolls both. Past lives lift Rare and Legendary odds. One Rare or Legendary roll in five is dormant (an Unknown body) until Qi Building or Second-Rate, a Bloodline Awakening Pill, or an encounter. Purity 1 to 5 (+25% good effects per level) from Body Tempering Pills and martial breakthroughs. Every body rule is enforced (Nine Yang, Nine Yin, Severed Meridians, Heavenly Dao, Vajra Body, Twin Path).
- **108 pressure points** in 12 regions, one region per martial realm. The Martial tab shows the figure; click a region to choose it. Seal bonuses per region, Hundred Points Unity for all 36 vital points, and **point strikes on the J key** (creatures and the pressure dummy).
- **Martial pills** start at Third-Rate (Blood-Stirring, Sinew-Forging, Marrow-Cleansing) and every realm to Limitless has its own pill with its own mark. The Bloodline Awakening and Body Tempering pills now work.
- **Seven Martial Intents** take effect in the world.
- **Art**: 25 physique icons (16 and 32 px), the pressure figure and its 12 region masks, six Inner Force Sea and six Martial Soul icons, seven Intent roundels, 12 player aura overlays (8 elements, 4 rarities; not attached to the player yet), 14 martial pill marks and a redrawn Harmony Pill mark. All drawn in code (`tools/v6`), colours sampled from the concept art, no concept art in the jar. `tools/derive/ASSETS.md` has no `todo` in the 2.2.0 scope.
- **New key**: J, pressure point strike (free in vanilla 26.3). The six ability keys and K, G, V, B stay as in 2.1.0.
- **New build tasks**: `./gradlew physcheck`.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 38.5 h, Cultivator 44.3 h, Martial 41.2 h, first gate about 1.0 h |
| `./gradlew physcheck` | passes: every Legendary within 20% of the Ordinary Body (Twin Path +12%), Severed and Vajra within 10% of the martial mean (+1%) |
| `./gradlew build coretest` | clean, 1023 checks, 0 failed, three 2.0.0 save fixtures load and migrate |
| Client game test (`MT_TEST=gates`) | passes, 32 screenshots including the Body tab physique, the point strike, the pressure dummy and the pressure figure |
| Asset tour (`MT_TEST=assets`) | passes, new screenshot of the martial pills; no missing model, texture or particle warnings |
| Resource generation | rerun produces no file differences (deterministic); the jar matches the generated resources |
| `MT_TEST=world` | not rerun: this release changes no structures |

Jar size 2.52 MB (2.1.0 was 2.31 MB).

## Known gaps

- Body Trials and encounter awakening wait for wave 5 (encounters). Until then a dormant body wakes at Qi Building or Second-Rate, or with a Bloodline Awakening Pill.
- Player aura overlays exist as textures but are not attached to the player yet.
- Intent roundels are drawn but no screen shows them yet (the Intents tab is text).
- No creature casts abilities or applies statuses to players yet; the four loot tables are still unrolled until 2.5.0.
- Treasures, banners and the four stations are still placeholder art (real art in 2.4.0 and 2.5.0).
- The G key (Circulate) clashes with vanilla 26.3 Quick Actions. It is unchanged; rebind if it bothers you.
- The pressure figure and the point markers drawn by the screen both show the vital points, so the figure looks busy at its small size.

## Decisions taken on Daniel's behalf

- Severed Meridians and Vajra Body get +20% martial experience (the design said x2.5 and x2), because the balance gate allows them only 10% off the martial mean.
- The typical player has the Ordinary Body (+10% experience), so rarer bodies end about 8 to 12% later but fight harder. Nine Yang and Nine Yin follow the matching ladder of canons.
- The twelfth region (crown) opens at Shattering the Void: twelve regions need twelve realms.
- Point strike key J.
- The pre-v6 character is set to the Ordinary Body plus one free roll; a lesser roll is ignored.

## Proposals awaiting approval

Everything below was filled in by us where the design file gave no number or name. Say yes, no or change to any group and it is applied in the next release. From 2.1.0 and still open: starter methods, element methods, martial and Taiji methods, 65 abilities, qi reserve, slot counts, combo window and bonus, ability keys, glyph variants and the bamboo-slip scroll look.

- **Physique numbers**: every effect, drawback, rule and purity value marked as a proposal in the physique table, including dormancy (1 in 5 Rare or Legendary rolls) and the past-life odds.
- **Pressure points**: the point table, costs (a minor point is 5% of the opening stage's experience, a vital one three times), seal bonuses, strike effects and cooldown (6 seconds, 10% of the reserve) and reach (4.5 blocks).
- **Intent effects** in the world.
- **Pill names and mechanics**: Blood-Stirring, Sinew-Forging and Marrow-Cleansing Pills, Twin Path at 50% cost and 65% rate, the purity values.
- **Art choices**: icon motifs for the 24 physiques and the Unknown body, the Intent roundel look, the parchment pressure figure, the aura overlay patterns.
