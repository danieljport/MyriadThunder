# Myriad Thunder 2.5.1.5 release notes

2026-11-27. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This build applies your answers on the screens and Codex (2.5.1.2) and moves the start of a new life into a town. It sits on 2.5.1.4, the build with the fixes from your playtest of Anping Town, so it holds those unchanged. The families estates become 2.5.1.6. Items marked † are my proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.5-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.5.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were, and no world already made changes. Only a character who has not yet begun is affected, and a character who has already begun is never moved. A new world comes out as before, with the same land, sites and plans: the one difference is that the town a new character begins in has its plan drawn first.

## What was wrong

You told me that tabs should be found as you meet the requirements to see them, and that your root and physique should be shown when you are measured. A new character began at the world's spawn, which is open country (the towns stand 450 blocks or more away), so the nearest place to be measured was a walk away, and the Body section waited for points to spend, not for the measuring. And the Codex had a second key (I) to remember when K already opens the screen it lives in.

## What 2.5.1.5 changes

- **A new character begins in a town.** When you join with no life begun, the game sets you down in the market square of the nearest town that keeps sect offices (a town or a city, never the capital) †. In a new world that town's plan is drawn before any other place's, so you were set down about nine seconds after joining in my test (seven of them the world being sited), with the creation screen open meanwhile. If you press Begin first, you begin at once as a player does and are set down when the square is ready. You stand eight blocks south of the fountain, clear of the stalls, a message says that sect offices stand in the town, and you wake there if you fall before you have a bed (a sect bed replaces it) †. A sect office's recruiter in the same town measures your spirit root and body. It happens once for each character, so a new life later does not move you †.
- **Only a new character is moved.** That is a first life of at most five minutes' play, with no sect and no bed, within 300 blocks of the world's spawn, in the overworld and not riding †. If you settle before the town is ready (you sleep in a bed, join a sect, or walk away), you stay where you are and nothing is tried again. On a mount you are set down once you get off, and a character who dies meanwhile is set down after the respawn. If the town is not built within five minutes of waiting you stay where you are †.
- **The world's spawn and every site stay where they were.** A world made before the ward towns of 2.4.53 has no such town, so a new character there begins at the spawn as before.
- **Your root and body show when you are measured.** The Body section of the K screen appears the moment a recruiter, a measuring stone, a watcher or an examiner reads you, even while the body is still asleep, and a notice says a new section has appeared. Before it came with points to spend.
- **K is the only default key.** The Codex is a section of the K screen. Its key stays in the list under Options, Controls, Key Binds, Myriad Thunder, with no key set, so you can give it one. The text that named I now names K, the creation page, the Options page and the notices say "Codex section of the K screen" while the key is unset.
- **Your answers on the screens, kept.** The compact HUD stays the default, and the notices stay on (up to three lines under the HUD, 6.5 seconds each, off in the options). Tabs are found as you meet their requirements, as you asked.

## Gate

- Build and core test: pass, 18070 checks, 0 failed (it includes new checks that a character who has not been measured has not met the Body section, that being measured shows it, and that a life begun before the entry flow has met it).
- Client tests (MT_TEST): `start`, `ui`, `gates`, `access`, `travel` and `townhall` all pass on the merged tree (`townhall` is the Anping Town tour of 2.5.1.4).
- New: `MT_TEST=start` makes a new world, waits on the creation screen, and checks that who is new is marked and that a later life, a sect member, an old life and one with a bed are not; that a character who is dead when the check comes round is still waiting; that the character who begins at once is set down within 25 seconds inside the market square of the town the world picks, on its paving, with a forced respawn point where they stand, once only, far from the world's spawn; then that a begun character is unmeasured and has not met the Body section (the K screen does not list it), that being measured with the body still asleep lists it, and that the Codex key has no default. Seed "myriad thunder": Anping Town, set down at -123 71 597 in a market square 140 blocks wide, 9.4 seconds after the creation screen opened, the world's spawn at -16 64.
- Old worlds' land files: unchanged, all four lists match (13, 16, 18 and 18 files).
- Review: two rounds. The first (four reviewers, every finding checked by two skeptics) confirmed 16 faults in the first version, all fixed. The second, on the final code, was cut short by the weekly usage limit after two of its five reviewers; their two findings were real and I checked both myself against the logs and code before fixing them: the start town's plan was queued behind every sect's, so the move came about 41 seconds after joining, not 16 as I first wrote (now drawn first, 9.4 seconds, and the tour fails if it takes over 25 seconds); and a character who died while waiting lost the move for good (now paused, with a check that I confirmed fails without the fix). I went through the other three areas of that round myself (the texts and key bindings, the Body rule and the tour, and these notes against the code) and found no fault. One check in the older `ui` tour was a coin flip on the random spirit root (a lightning root knows a third ability at once, which lists Methods); the tour now pins the root
- Plan audit not run: the test server stops at the Minecraft EULA, which waits on you (the same open item as 2.5.1.4). This build changes only the order in which one town's plan is drawn in a new world, not any plan.
- Pacing not run, no progression change.

## Needs your approval (†)

1. **Where a new character begins.** The nearest town or city that keeps sect offices, never the capital; eight blocks south of the fountain in its market square; that square is where they wake if they fall before they have a bed.
2. **Who is moved.** A first life of at most five minutes' play, with no sect and no bed, within 300 blocks of the spawn, in the overworld.
3. **The wait.** The character is set down as soon as the square is built, and stays where they are if it is not built within five minutes of waiting.
4. **Not moving a later life.** A new life (old age, ascension) begins where you stand, not in the town.

The families items of 2.5.1.3 are unchanged in this build. Your answers on them (the Ding gate approved, banner colours similar to a sect's but not the same and bolder by tier, family homes' sect looks without emblems, towns varying a little by world, the seven major houses always in a full town or small city) are with the families thread and go into the families builds. The market town names (2.5.1.1) and every item of the 2.4.61 notes are approved, so their marks are gone.

## Not yet done

The families builds of the 2.5.1.3 table, now numbered 2.5.1.6 to 2.5.1.12.
