# Myriad Thunder 2.4.8 release notes

2026-11-12 (rebuilt the same day: this build replaces the first 2.4.8 jar, see "Fixed"). Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.8 of the v6 plan: **sects you can read**. Phases 1 and 2 of the approved sect plan (`sect-design-claude.md`): taller, furnished buildings with upper floors and balconies, bigger gates, spirit arrays, court markers, and banners that tell you which court you are in. Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.8-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.8.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.7 saves load as they were (save version 4). **Sects that are already built keep the shape they were built with**: the new drawing is used only for sects that have not been built yet (plan generation 3). To see it in an old world, start a new world, or visit a sect that no one has come near yet.

## What is new

**Buildings** (Opus engine, Sonnet furnishing)
- **Upper floors and balconies.** The vein rooms have three floors (shelves, practice mats and crystals, a study), the leader's hall three (audience, library, bedchamber), the core courtyards, dining halls and elder peaks two. A stair on the back wall climbs each floor; the elder peaks and the leader's hall have side balconies. Every floor is lit and furnished (beds, desks, shelves, cushions) and the audit finds no dark cell, unreached floor or blocked door.
- **Walls, gates, roofs.** Outer buildings have flat roofs, inner and higher ones vaulted roofs with arches; every roof is sealed to its walls (no gaps), walls are mirror symmetric (grounds may differ), and every way in has a clear 3 by 3 approach.
- **Clean stairs.** The main way and the ways through gates climb in flights of one stair a block, paved clean, one block a tread.
- **Two new sect blocks each.** Every sect now has paving stairs and a paving slab beside its other six blocks (8 per sect, 144 in all, were 108), with crafting and stonecutter recipes; `RECIPE_BOOK.md` is regenerated (240 crafting and stonecutting recipes, 162 alchemy recipes).
- † **The main gate is 25 wide**, not the 21 of the plan: an 11 wide opening between two 7 by 7 towers, 14 high, so the towers read as towers. Gates between courts are 15 wide, arched, with 4 wide towers 10 high.
- **A two-storey tower over the core gate** (the gate from the inner court to the core): a room over the passage with fence windows front and back, under one roof.
- † **The leader's back gate.** A 3 wide arched opening in the leader's court wall, paved, with posts either side and a clear 3 by 3 landing inside and out. The plan says "towards the abyss, behind the court", but the court is always at the back of the plot and the abyss almost never behind it, so it is built in the court wall nearest the abyss. It is drawn only where the court has a straight stretch of wall with level ground either side, so it depends on the land: in the test worlds 7 of the 18 sects had one.
- **A road outside the main gate** with an apron and kerb, so the gate no longer opens into a hillside.

**Reading the sect**
- **Court banners (S4, S10).** Banners carry the colour of the court: grey for the outer court, blue for the inner, gold for the core, red for the residences, and the pennant grows longer with the court. The plain banner of 2.4.3 is still what the item places.
- **Banner lines (S9).** Poles with the sect's banner stand about every 12 blocks along the main way and the footpaths, on alternate sides; wall banners hang at the corners and about every 36 blocks of the walls; a pair of poles stands at the door of every dormitory and dining hall; every gate carries a banner on each tower. † The main gate's towers carry a **great banner** (silver trim, two blocks long). One sect has about 210 path poles, 170 wall banners, 34 gate banners and 50 door poles.
- **Court markers (S3).** A stele at each side of every gate, showing the court's crest and ribbon colour, facing those who come up to the gate. They are placed by the build; builders find the four steles in the creative tab.
- **The trail (S1).** The main way is inlaid down its middle in the stone of the sect's emblem (about 1,000 blocks of trail in a sect), so the road to the Trial Court reads from far away.
- **Spirit arrays (S7, S8).** Arrays in the courts: a ring and spokes in the court's colour, a formation core, six crystals, four corner pillars with end rods (lightning rods for Thunder). A guardian array stands beside the main way in each court. † **Wall pylons** (a pillar capped with a qi crystal) stand about every 48 blocks of the outer wall; they hold no qi.
- **Station blocks in halls.** † The stations in the halls are now placed in their rooms; the ancestral tablet gives its 10 percent blessing for 10 minutes with a 20 minute cooldown.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1511 checks, 0 failed; pacing unchanged (Dual 39.1 h, Cultivator 45.8 h, Martial 39.5 h); probe OK for all 18 sect palettes |
| Server audit of the plans | every sect on a plot: wall gaps 0, roof gaps 0, under-furnished 0, doors blocked 0, asymmetric 0, dark cells 0, floors unreached 0, wall openings 0, floors without balcony 0, wrong style 0, bare ground at gates 0 (35 sects). Tiger-Crane's 2.0.0 square and the old toolkit towns and camps keep their old numbers (under-furnished, asymmetric): they are not drawn by the new engine |
| Old worlds | Thunder and Sword of a 2.4.7 world, drawn by 2.4.7 and by this build as generation 2 plans, compared cell by cell: the only difference is the printed form of the banner's new default property (`tier=4`), the same block. The first 2.4.8 build differed by about 48,000 cells (see Fixed) |
| Client tests | gates, assets and world pass; the sect tour pictures (interiors, upper floors, gates, arrays, banner lines) are in `screenshots/` |
| Banner lines | at least 150 banners per full plot (about 470 counted); each pole at least 12 blocks from the next |

## Fixed

- **Sects of old worlds are drawn exactly as before.** The first 2.4.8 build used the new buildings, the new roofs and stairs, the court banners and the guardian arrays for every sect, including sects that an old world had already begun; their plans moved by about 48,000 cells each at Thunder and Sword, so a half-built sect could have shown seams where new chunks met old ones. A sect an old world has begun (plan generation 2) is now drawn by the 2.4.7 code only: the old pieces and furnishing, the plain banner, stone brick stairs, the old pavilion roof, no arrays, no lines. If you opened a world with the first 2.4.8 build, chunks that were not built yet go back to the old drawing; chunks already built stay as they are.

- Stairs of a new-style sect are given the shape their neighbours would give them (builds write without shape updates), so corner stairs no longer show a straight shape.
- A light-engine task list could be taken by the wrong thread when two threads built at once ("Index out of bounds" on a worker thread in `ThreadedLevelLightEngine`). The batch is now handed over under a lock and only to the thread that closed it.

## Known gaps

- The leader's back gate is drawn in 7 of 18 sects; the rest have no straight stretch of court wall with level ground either side.
- Sword's second draw still changes about 10 blocks (land fill under a column and a lantern), the same class as 2.4.6; no new structure.
- Pylons carry no qi and are not in the formation list; arrays at training grounds, plazas and landmark courts, the fork markers, and the farm, market and sect office pieces come in 2.4.9 and 2.4.10.
- On a server that hitches while sects are drawn, add `-XX:+UseZGC` to the Java flags (see `SETUP.md`).
