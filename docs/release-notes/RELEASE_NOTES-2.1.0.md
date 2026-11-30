# Myriad Thunder 2.1.0 release notes

2026-11-10. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. This is release 2.1.0 of the v6 plan (framework phase 2: methods, abilities and elements, with their art).

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.1.0-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.1.0.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 saves and worlds load as they were (save version 3 migrates on first load; three 2.0.0 fixtures are tested). Canons become methods, the four old skills become abilities.

## What is new

- **Methods tab (K)**: one main method and supporting arts, mastery bars, layer rules and requirements, ability slots. 62 methods in five grades.
- **73 abilities** on a six-slot bar (keys Z, R, H, Y, N, U), cooldown sweeps, a qi reserve for casting, Taiji gauge, status icons on the creature you look at, combo flashes. Slots open 4, 5, 6 with realm.
- **Eight elements with rules**, nine statuses, five Five Phases combos, Taiji drift from methods.
- **Items**: ability scrolls, method scrolls, method fragments (region masters drop one), sect talismans, Blood Essence, Bloodline Awakening and Body Tempering pills (the last two stay inert until 2.2.0), 18 sect treasures and banners, four stations. Scrolls and fragments use their grade look.
- **Art**: about 200 icons, 25 particle types, item and block textures, all drawn in code (`tools/v6`) with colours sampled from the concept art. No concept art is in the jar. `tools/derive/ASSETS.md` logs every texture; nothing in 2.1.0 scope is `todo`. Treasures, banners and stations are marked `placeholder` and get real art in 2.2.0 to 2.5.0.
- **Language**: 1066 keys in `en_gb` and `en_us`, identical key sets, no dashes.
- **Ops commands**: `/myriad method <id>`, `/myriad ability <id>`.
- **Ability keys** are Z, R, H, Y, N, U. The brief suggested X and C, but vanilla 26.3 binds those to hotbar toolbars.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 38.1 h, Cultivator 43.0 h, Martial 40.2 h, first gate about 1.0 h |
| `./gradlew build coretest` | clean, 750 checks, 0 failed |
| 2.0.0 save fixtures (dual 12 h, cultivator 30 h, martial 9 h) | load, migrate to v3, every v5 system intact |
| Client game test (`MT_TEST=gates`) | passes, 28 screenshots, including the real Z key cast and the Methods tab |
| Asset tour (`MT_TEST=assets`) | passes, items, blocks, banners and all 25 particles show; no missing model, texture or particle warnings |
| Resource generation | rerun produces no file differences (deterministic) |
| `MT_TEST=world` | not rerun: this release changes no structures |

Jar size 2.31 MB (2.0.0 was 1.43 MB).

## Known gaps

- Bloodline Awakening and Body Tempering pills do nothing until 2.2.0 (physiques).
- No creature casts abilities or applies statuses to players yet; players carry no statuses.
- The four loot tables (jade slip den, sealed cave abode, inheritance trial, dying elder) exist but nothing rolls them before 2.5.0.
- Sea swirl and soul halo particles are first passes.
- The browser-game arena check (jumpcheck) is far off target until phase 4 flattens the beast gap; only the pacing gate applies to 2.1.0.
- The G key (Circulate) clashes with vanilla 26.3 Quick Actions. It is left as it was since 2.0.0; rebind if it bothers you.

## Decisions taken on Daniel's behalf

- Ability keys Z, R, H, Y, N, U (see above).
- A qi reserve (100 plus 25 per realm, 6% a second back, doubled while meditating) pays for casts, so casting never costs cultivation progress and pacing holds.
- Mob statuses live in memory for seconds and are not saved.
- `sect.ironmountain` now reads Iron Mountain Fist Hall in code and language.

## Proposals awaiting approval

Content that the design file did not name, or that I filled in, is flagged in the data and listed here by group. Say yes, no or change to any group and it is applied in the next release. None of it carries a dagger in game text.

- **Starter methods**: all 8 starters, plus Mortal Body.
- **Element methods**: the 16 element methods held in fragments by the region masters.
- **Martial methods**: 4. **Taiji methods**: 2.
- **Abilities**: 65 of the 73, that is every new ability except Overheat, Sun Palm, Scorching Aura and Great Sun Descends, which come from the framework.
- **Mechanics**: the qi reserve, ability slot counts (4, 5, 6), combo window of 3 seconds and combo bonus of 40%, ability keys.
- **Asset choices**: the glyph variants (a, b, c) of ability icons, grade pips (shape and colour per grade), and the bamboo-slip look of method scrolls.
