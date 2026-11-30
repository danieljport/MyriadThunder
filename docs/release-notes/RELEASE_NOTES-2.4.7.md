# Myriad Thunder 2.4.7 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.7 of the v6 plan: **the recipe book so far**. The game is the same as 2.4.6; this release adds the file `RECIPE_BOOK.md` and a build task that writes its data.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.7-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.7.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.6 saves load as they were (save version 4).

## What is new

- **`RECIPE_BOOK.md`** (next to this file): every recipe in the mod so far, in Markdown. Section 1: crafting and stonecutting (the stations, qi crystals and vein stones, spirit iron weapons, and the 108 sect building blocks with their stairs and slabs). Section 2: alchemy, with the ingredients of each region (tier, herbs, beast and master cores), the four pill grades, and all 162 pill recipes (ingredients, brew time, base success chance, effect), including the Blood Essence Pill, plus the help of Pill Fire and Pill Refinement. Section 3: what is earned rather than crafted.
- **Generated from the game's data**, so it stays accurate: `./gradlew recipedump` writes `build/recipes.json` from the alchemy tables, and `python3 tools/recipe_book.py <root> RECIPE_BOOK.md` joins it with the crafting recipes and the English lang file.
- The game version is 2.4.7 and nothing else in the jar changed.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest` | clean, 1511 checks, 0 failed |
| Game code and data | identical to 2.4.6, so its pacing, client tests and the crafting check (144 of 144 sect block recipes) stand |
| Recipe book | 168 crafting and stonecutting recipes and 162 alchemy recipes written, counts match the data |

## Known gaps

- The book is a file, not an in-game item.
- Sect treasures, signature methods and scrolls are earned, not crafted, so they are not in it.
