# Myriad Thunder 2.4.4 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.4 of the v6 plan: **NPC skin variance within a sect**, with the recipes for the 2.4.3 sect blocks. It includes 2.4.1 to 2.4.3 and everything before them.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.4-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.4.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.3 saves load as they were (save version 4).

## What is new

- **Four looks for each rank of each sect.** Outer disciple, inner disciple, core disciple and elder, men and women, in all nineteen sects: the original look and three more. A look differs in skin tone, hair colour or depth (sects with a signature hair keep its hue; white-haired elders stay white) and a little more or less colour in the robe. The uniform, crest, motif and trim of the sect and rank are the same in every look, so rank and sect are still read at a glance.
- **A member keeps their look.** It is chosen from their id, rank and sex, so the same person looks the same on every load and in every save. Sect leaders keep their one look.
- **Skin generation.** 456 new skin textures (19 sects x 4 ranks x 2 sexes x 3 looks), generated deterministically; a rerun gives no file differences. The slim-arm model test for women's skins now accepts the look suffix.

- **Recipes for the sect building blocks** (from the Haiku thread, changed by me after the in-game check). Roof tile, plaster, pillar and paving of every sect are cut at a **stonecutter**: bricks give the roof tiles, smooth sandstone the plaster, any log the pillar, stone bricks the paving, and the stonecutter lists all eighteen sects' blocks to pick from. Roof tile stairs (4 from 6 tiles) and slabs (6 from 3 tiles in a row) are crafted from the sect's own tiles, or cut from a tile at the stonecutter (1 stair, 2 slabs). The first version used the same crafting grid for every sect, which in the game gave everyone only the Bagua block (the game takes the first recipe that matches), so I moved the four base blocks to the stonecutter.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.0 h, Cultivator 45.8 h, Martial 39.5 h (unchanged) |
| `./gradlew build coretest` | clean, 1350 checks, 0 failed |
| `./gradlew physcheck` | passes |
| Client game test (`MT_TEST=gates`) | passes |
| Asset tour (`MT_TEST=assets`) | passes, no missing texture or model warning |
| Crafting check (`MT_TEST=assets MT_TOUR=recipes`) | every one of the 144 sect block recipes (18 sects x 8) crafted or cut in a real world with real items: 144 of 144 give the right block and count; no recipe fails to load |
| Variant sheet | `v6-skin-looks-1.png` and `-2.png` show every look of three sects each |

## Known gaps

- A sect member already standing in a world may keep the old single look until they are respawned (I did not test an upgrade of an existing save for this).
- The differences are subtle on purpose: tone, hair and robe depth only; faces and hair cuts are the same in every look. A stronger variation (hair cuts, face marks) would be a later step.
- The recipe materials are the same for every sect (sect-specific costs are a change in `tools/v6/sectrecipes.py`).
- Rival disciples (2.4.5) and the other skins (towns, families) are unchanged.

## Proposals (†) for you to approve

- † Four looks per rank and sex within a sect, chosen by member id; leaders keep one look.
- † Sect blocks at the stonecutter from plain vanilla blocks (bricks, smooth sandstone, any log, stone bricks), stairs and slabs crafted from the sect's tiles.
