# Myriad Thunder

A xianxia cultivation mod for Minecraft Java Edition (Fabric). Gather qi, temper your foundation, brew pills, survive heavenly tribulations, fight the region masters and face your heart demon, from Mortal to True Immortal, inside an ordinary Minecraft world. It began as a browser game and was converted to a mod in November 2026.

**Current version: 2.5.1.16.** Minecraft 26.3, Fabric Loader 0.20.1 or newer, Fabric API 0.165.2+26.3, Java 25 to build.

What is in it: cultivation realms on a cultivator path and a pure martial path (both viable alone), methods and techniques with their own attack graphics, physiques and pressure points, pills, forging, formations, spiritual gear, and a generated world of 19 sects, towns, a capital, outskirt villages, family estates and roads, all with people who live in them (daily duties, a law, a mission board, tournaments, wars, a family tree for every household).

## Install the mod (to play)

Download the jar from [Releases](../../releases), delete any older `myriad-thunder-*.jar` from your `mods` folder (two copies stop the game), and put the jar in `mods` next to Fabric API. Full steps for single player and servers are in [docs/SETUP.md](docs/SETUP.md).

## Build from source

You need JDK 25. Gradle downloads itself, Minecraft and Fabric on the first run (a few minutes).

```
./gradlew build                 # the jar appears in build/libs/myriad-thunder-<version>.jar
./gradlew coretest              # rules self test (24,000+ checks) and the saved-world fixtures
./gradlew townprints            # proves old worlds still draw their towns as before
./gradlew pacing                # the balance bot: hours to the first gate and to the end on every path
./gradlew langdump              # every game text key in British English (fails on dashes)
./gradlew runClient             # start Minecraft with the mod
```

The in-game test plays the mod in a real client and saves screenshots to `build/run/clientGameTest/screenshots`. On a headless Linux machine:

```
LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 xvfb-run -a ./gradlew runClientGameTest -PclientTests
```

Pick one test with `MT_TEST=<name>` (for example `world`, `gates`, `assets`, `townhall`). Needs `libegl1 libegl-mesa0 libgl1-mesa-dri libglx-mesa0 libgbm1 libopengl0` on Debian or Ubuntu. The complete task list is in [docs/SETUP.md](docs/SETUP.md) section 6.

**Balance rule.** Never hand-edit the numbers in `src/main/resources/myriadthunder_tune.json`. Change the rules in `core/Rules.java` or `core/Data.java`, then run `./gradlew calibrate` and `./gradlew pacing`. The pacing targets are about 1 hour of play to the first gate and 38 to 46 hours to True Immortal on every path.

## Layout

| Path | What is there |
| --- | --- |
| `src/main/java/com/myriadthunder/core` | The rules in plain Java (ported from the browser game). The balance bot uses the same code. |
| `src/main/java/com/myriadthunder` | The Minecraft side: items, blocks, player data, tribulations, duels, masters, combat. |
| `src/main/java/com/myriadthunder/world` | The world: qi, sect, town and estate plans, sites, people. |
| `src/client`, `src/gametest` | The HUD, screens, effects, and the in-game tests. |
| `src/main/resources` | Textures, models, lang files, recipes and the calibrated tune. |
| `tools/` | Python and shell generators for textures, lang files and data. Edit the generator, never the generated file. `tools/release.sh` is the release script (it writes to paths of the maintainers' own build machine). |
| `fixtures/` | Saved-world fixtures used by `coretest` and `townprints`. |
| `docs/` | `SETUP.md` (install, server, build, every feature), `RECIPE_BOOK.md`, and release notes for every version. |

## Version history

Every version has its own notes in [docs/release-notes](docs/release-notes). Releases are tagged `vX.Y.Z`.

| Version | Date | What it added |
| --- | --- | --- |
| 2.5.1.16 | 2026-11-30 | A drawn skin for every person of the family trees, beards and adornments on the sect disciples, an arrow to the knee |
| 2.5.1.15 | 2026-11-30 | The cultivation aura (2.5.1.13), whole-body attack movement (2.5.1.14), pill effects (2.5.1.15) |
| 2.5.1.12 | 2026-11-30 | Effects framework (qi drawn on the client), a picture for each of the 110 techniques, every item at 32 px (2.5.1.10 to 2.5.1.12) |
| 2.5.1.9 | 2026-11-30 | Families wrap-up (2.5.1.8), sect disciples' and leaders' skins and robes (2.5.1.9) |
| 2.5.1.7 | 2026-11-28 | Households from the family trees, individual looks, the Codex, Charter Courts |
| 2.5.1.6 | 2026-11-27 | Walled family estates (includes Anping Town fixes 2.5.1.4 and the town start 2.5.1.5) |
| 2.5.1.3 | 2026-11-25 | Family compounds in towns, every family home can wear any sect's look |
| 2.5.1.2 | 2026-11-25 | Simpler screens that grow with you, the Codex |
| 2.5.1.1 | 2026-11-24 | Family homes in every town, sect market towns |
| 2.4.x | 2026-11-11 to 11-21 | Sect plans and lands, roads, gear, forge and formations, trials, law, dungeons, wars, tournaments, polish pass (2.4.1 to 2.4.61) |
| 2.3.0 | 2026-11-11 | Realm jumping, sect life and uniforms |
| 2.2.0 | 2026-11-11 | Physiques, pressure points, martial pills |
| 2.1.0 | 2026-11-10 | Methods, abilities, elements |
| 2.0.0 | 2026-11-10 | The world layer: qi, sects, towns, the capital |
| 1.x | 2026-11-08 to 11-10 | The conversion from the browser game, region masters |

## Notes for contributors

- Game text goes through `Lang` and the lang flow (see `docs/SETUP.md`); British English, no em dashes anywhere.
- Never commit game or tool outputs (`build/`, `run/`, `.gradle/`), Minecraft files, release bundles or secrets; `.gitignore` covers them.
- Branch, commit, PR, tag and release flow: [docs/REPO.md](docs/REPO.md). Work on a branch and open a pull request. CI builds the mod and runs the self test on every push.

## Licence and credits

All rights reserved, see [LICENSE](LICENSE). The textures were drawn for this mod. Minecraft is a trademark of Mojang AB; this project contains no Minecraft files and is not affiliated with Mojang or Microsoft. It depends on Fabric Loader, Fabric API and Fabric Loom, which are separate projects with their own licences.
