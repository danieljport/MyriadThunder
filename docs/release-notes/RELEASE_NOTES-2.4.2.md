# Myriad Thunder 2.4.2 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.2 of the v6 plan: **signature methods and sect treasures**, with the data of all nineteen sects. It includes 2.4.1 (sects on plots and the sect layouts) and everything before it.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.2-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.2.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.1 saves load as they were (save version 4).

## What is new

- **The nineteen sects are in the data.** The nine new sects (Frost Palace, Verdant Valley, Blood Moon Cult, Poison Valley, Soul-Reaping Hall, Wandering Wind Brotherhood, Taiji Sword Palace, Phoenix Nirvana Sect, Dragon-Blood Sect) now exist beside the ten of 2.0.0. With 2.4.1's siting they are placed in new worlds with their own layouts, and the Wind Brotherhood has its great camp. Worlds already played get the missing sects and camps sited where no one has been (nothing is built over saved land).
- **Signature methods.** Every sect has one (`sig_<sect>`), free on joining (an older save gets its sect's on the next tick). Only members may practise it. After you leave you keep your layers and may still practise it, but it stops at layer 6. Layers 3 and 9 grant existing abilities of the sect's element.
- **Signature abilities.** Each sect's signature method grants an ability at layer 6 (eighteen in all), built from the existing cast kinds and statuses. They have their own icons.
- **Sect treasures.** At Core Disciple (or on joining straight in as one) you earn your sect's treasure: the `sect_treasure_<id>` item is handed over, and its effect lives on you, not in the item. It is awake only while you belong to that sect and dormant otherwise, so a lost item loses nothing. Right-click it to see whether it is awake, dormant or not yours. The Sect tab shows your signature method's layer, your treasure, and any dormant treasures.
- **Art.** Eighteen signature ability icons (16 and 32 px). The HUD falls back to the kind and element icon where one is missing.
- **Kills fire a hook** (for the next releases): an altar win with gap 0, a sect NPC with its realm gap.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.0 h, Cultivator 45.8 h, Martial 39.5 h, first gate 1.00 to 1.14 h |
| `./gradlew build coretest` | clean, 1350 checks, 0 failed (includes the Encounter Director simulation) |
| `./gradlew physcheck` | passes |
| Jump arena | 52% mean built (19% at Core Formation to 71%), 0% unbuilt, 0% two up |
| Client game test (`MT_TEST=gates`) | passes, with the signature and treasure screenshots |
| Asset tour (`MT_TEST=assets`) | passes |
| Great camp view (`MT_TOUR=camp`) | see the screenshots `camp-1` to `camp-5` |

## Known gaps

- Element affinity, the unorthodox entry conditions and the sect mechanics come with 2.4.5; until then anyone can join the new sects' open rules as the data allows.
- A refused blow still counting in `Gates.Fight.outgoing`, and effects running at weighing rather than landing, are for 2.4.5.
- The sect-building blocks (2.4.3), the new skin looks (2.4.4) and the rival skins (2.4.5) are not in this release.
- Treasures and the four stations are still placeholder art.

## Proposals (†) for you to approve

- † Signature method grades: Yellow for open sects, Mystic for unorthodox ones, Earth for hidden ones; their passives and capstones.
- † All eighteen signature abilities and all eighteen treasure effects (the Sword Embryo adds 2% attack a realm, up to +24%).
- † The perks and colours of the nine new sects.
- † Treasures live on the cultivator, not in the item: a lost item loses nothing.
