# Myriad Thunder 2.4.6 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.6 of the v6 plan: **the Blood Essence rework**, with a fix for movement abilities found in the audit of 2.4.3. It includes 2.4.1 to 2.4.5 and everything before them.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.6-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.6.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.5 saves load as they were (save version 4).

## What is new

- **Blood Essence lasts 60 seconds** (it was 30), still doubling your damage for 5 years of lifespan.
- **Two ways to get one.** An **alchemy recipe** from the second region up (2 rare herbs and 3 beast cores of the region's tier, 150 seconds). The essence holds only at High grade or finer: a Low or Mid result is lost with a message. Every brew gives the same Blood Essence Pill item, so they stack. And **region masters drop one** 12% of the time on a win (three times that chance one realm up, where the drops are tripled). Pill Refinement does not take Blood Essence.
- **Movement abilities work again.** Dash, lift and pull did not move the player at all since 2.3.0 (the game's 26.3 never sent the new motion to the player's own client). They do now: a dash moves about 5 blocks in a real client test (it was 0).
- **Ability cooldowns no longer carry over between worlds.** In single player, opening a second world could refuse casts because the old world's clock was kept; it is cleared when a world closes.
- **The sect barrier, the punishment cliff and the start of a bout** now stop a moving player (they used to push without stopping them).
- **Ten newer creatures have a Five Phases element** instead of a random one: parched and sulfur cube Fire; nautilus, zombie nautilus and happy ghast Water; camel husk and giant Earth; copper golem and skeleton horse Metal; zombie horse Wood.
- **Under the hood.** The mixin configs target Java 25, entity renderers and attachments use the game's own (non-deprecated) calls, so the build has no deprecation warning. `SyncProof` is now a regression test run with the gates test (and alone with `MT_TEST=sync`).

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.1 h, Cultivator 45.8 h, Martial 39.5 h, first gate 1.00 to 1.14 h (unchanged) |
| `./gradlew build coretest` | clean, 1511 checks, 0 failed, no deprecation warning |
| `./gradlew physcheck` | passes |
| Jump arena | unchanged: mean 53% built, 0% unbuilt, 0% two up. Arena fights end within 1 to 2 seconds, so the opening burst decides them and a 30 or 60 s pill counts the same; the weak realm moves with the sample (Core Formation 19% on the pacing roots, 48% on another set), so it is sampling noise rather than a fault at one realm |
| Client game test (`MT_TEST=gates`) | passes, including the new movement check (a dash moves the player) |
| Asset tour (`MT_TEST=assets`) | passes |

## Known gaps

- The Blood Essence recipe shows in the alchemy list under the existing pill item and icon; nothing new was drawn.
- Treasures and the four stations are still placeholder art.
- Movement abilities were broken in 2.3.0 to 2.4.5: the next playthrough should be re-balanced for them if they feel strong.

## Proposals (†) for you to approve

- † The Blood Essence recipe (tier 2 up, 2 rare herbs and 3 beast cores, High grade or finer only) and the 12% master drop.
- † The phases of the ten newer creatures, as listed above.
