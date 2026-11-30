# Myriad Thunder 2.4.9 release notes

2026-11-12 (rebuilt the same day: this build replaces the first 2.4.9 jar and adds the engine half of phase 2, see "Trial court and guidance" and "Fixed"). Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.9 of the v6 plan: **sects at work**. Phases 2 to 4 of the approved sect plan (`sect-design-claude.md`): the trial court, guidance and court titles from the engine, and from the furnishing side farms, a training ground with a dais and rows of mats, and a market. Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval. The 2.4.8 † items were approved on 2026-11-12 ("Go for the changes").

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.9-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.9.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.8 saves load as they were (save version 4). **Sects that are already built keep the shape they were built with**: the new yards are drawn only for sects that have not been built yet (plan generation 3).

## What is new

**Farms (S11)**
- A farm is a yard of paddies in rows with a water channel every fifth row, wheat and carrots at mixed ages, a paved walk down the middle, a scarecrow (fence, hay, pumpkin) and two lamps. Two farms of 27 by 21 stand in the outer court, and the two small plots (`smallfarm`, `smallfarm2`) are farms too, with a well on one side and a tool shed on the other (barrels, a composter, a chest of tools). The shed and well sit on one side only: grounds may differ (rule S22).
- Two posts of the farmer stand on each farm walk, and each farm is a zone `farm_<n>`, open to guests.

**Training ground and arena (S13)**
- The training ground (body sects) and the meditation field (qi sects) have a trainer's dais three deep and nine wide with a stair and two lanterns, and seven mats a row in five rows, each row marked by a line of the sect's floor stone. The arena has the same teaching dais at its far end, inside the rail, with two rows of marks on the sand.
- Posts: one trainer on the dais, fourteen pupils on the first two rows of mats (five on the arena marks).

**Market (S14)**
- The market (27 by 21, outer court, first on the main way) has four stalls a side facing a paved aisle, a well in the middle and banner poles at the front corners. Each stall has four fence posts, a cloth roof in the sect's colour and white, a counter, a chest and barrel of stock, and a lantern; the merchant stands behind the counter. Open to guests.
- One market only, in the outer court. Daniel (2026-11-13): markets are for outer and inner disciples, so only the outer court has one; from core disciple up the sect relies on markets outside and the sect vault. The first 2.4.9 build also had an inner-court bazaar; it is gone.

**Trial court and guidance (Opus, phase 2)**
- **Trial court (O5).** A new outer-court piece, the first lot after the main gate, ahead of the market: the proving ring with the examiner at its mouth, and an examination hall with lecterns, mats, a cauldron, brewing stands and bookshelves. It is as large as the walk from the gate allows (33 by 25 down to 19 by 15; the two smallest have no hall, with the lectern and furnace in the open). It replaces the plain 21 by 17 ring yard in new sects. Zones: Trial court, Proving ring, Examination hall.
- **The gate guard lights the way (O6).** A visitor with no sect can ask the guard "Where is the trial?"; a member is offered trial, library, vault, mission pavilion, dining hall and "my dormitory". The guard names the direction and the walk in steps, and end rod particles light the path for 40 seconds, for the asker only.
- **Court titles (O13, O14).** Crossing into a court shows its title ("Inner Court") with the sect's name under it, again only after 5 minutes away from that court. Inside a sect, where no piece zone applies, the zone line under the qi density on the HUD falls back to the court's name.
- **Formations (O25, O26).** Every formation core in a plan registers its formation when its chunk is built, and a working formation shows a slow ring of glow particles to players within 24 blocks.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1531 checks, 0 failed (the 20 new are the lang keys); pacing unchanged (Dual 39.1 h, Cultivator 45.8 h); probe OK for all 18 sect palettes |
| Server audit of the plans | 20 plans: wall gaps 0, roof gaps 0, doors blocked 0, dark cells 0, floors unreached 0, wall openings 0, wrong style 0, bare ground at gates 0; every plotted sect shows under-furnished 0 and asymmetric 0. The only faults are in the old toolkit demos (`demo`: 5 under-furnished, `demo_sea`: 1 and 1 asymmetric), which the new engine does not draw |
| Old worlds | Thunder and Sword of a 2.4.7 world, drawn by 2.4.7 and by this build as generation 2 plans, compared cell by cell: 22 cells differ, all the printed `tier=4` of the banner's default property (the same block), as in 2.4.8 |
| Client tests | gates, assets and world pass; pictures of each yard, far and close, are in `screenshots/` (`sect-thunder-yard-*`; the small trial court is `sect-thunder-small-trialcourt.png` and `sect-thunder-small-examhall.png`), the trial court and the guide's lights are `o-11-trial-court.png` and `o-12-guide-lights.png` |

## Proposals (†)

- **The smaller trial court** (approved by Daniel, 2026-11-13, "so long as the style is in keeping"): near a cramped gate the court is built smaller, down to 19 by 15, so that it stays within 60 blocks of the gate. The two smallest sizes now have a real small examination hall (the same walls, roof, lanterns, lectern, cauldron, brewing stand, mat and shelves as the big one) instead of furniture in the open.
- † In some sects the shortest way on foot from the main gate to the leader's courtyard skips the core court, so the court title changes three times, not four. The plot joins a leftover corner of the inner court to the residences through a side gate, and the shortest way uses it; the main road still runs through all four courts. Which sects it happens in depends on the world, because each plot is drawn on its own land: on the test seed it is Bagua, Sword and Taiji Sword, and in another world it can be others, such as Vajra. A fix (side gates only between neighbouring courts, new sects only) is offered for a later phase.
- † A dormitory is found by the homes of the sect's disciples of the player's rank, since players have no bed of their own in the sect.

- † **A plain pumpkin for the scarecrow's head.** A carved pumpkin looks for a golem pattern when placed, and the build threw an error doing so in a chunk that was not yet full. The plain pumpkin is safe.
- **The market is placed after the trial court on the main way** (approved by Daniel, 2026-11-13: outer court only), so it finds a lot on the spine; the farm yards come before the dormitories.

## Fixed

- **A retry error in the chunk builder.** When a sect chunk failed to build and was retried, the retry loop read a removed entry and threw "Index -1 out of bounds for length 33" every time. The key is now read before the entry is removed. This affects every sect, old or new.

## Known gaps

- The farm ring (S12) waits for the engine's `ringCells()`; the farms are lots for now.
- Farmers, trainers, pupils and merchants are posts only until the behaviour comes in later phases (`handoff/9-s-to-o.md`).
- The 2.4.8 gaps stand: the leader's back gate is drawn in 7 of 18 sects; Sword's second draw changes about 10 blocks; pylons carry no qi.
- Not yet in: the sect office, Hall of Sects and notice board (2.4.10); arrays at training grounds and plazas.
