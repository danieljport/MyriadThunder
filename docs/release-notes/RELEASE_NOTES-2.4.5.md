# Myriad Thunder 2.4.5 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.5 of the v6 plan: **mechanics, rivals and entry tests, and sects hostile to the undead**. It includes 2.4.1 to 2.4.4 and everything before them.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.5-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.5.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.4 saves load as they were (save version 4).

## What is new

- **Entry conditions** (checked when you ask to join): Blood Moon Cult, 300 kills above your realm; Poison Valley, alchemy 8; Soul-Reaping Hall, Taiji -60 or below; Wandering Wind, two hours without a sect; Taiji Sword Palace, three hours held in balance; Phoenix Nirvana, a Fire-only root or the Nine Yang body. Hidden sects stay unseen on the Sect tab until the condition is met.
- **Element affinity** (+15% on a matching element, -10% opposed), the **unorthodox chill** (open sects pay 80% contribution once you have joined an unorthodox one), and **Betrayal marks** (defect straight to your sect's rival, keep half your contribution, the old sect becomes an enemy; the examiner offers it to rival members).
- **The eighteen sect mechanics**, one rule each: Storm Charge, Pill Fire, Sword Intent, Still Mind, Spirit Garden, Body Trials (the trial pillar), Blood Debt, Poison, Soul Strikes, Roam, Unbroken, Pill Refinement, Divination (with a Skip button), Long Life, Starfall, Reversal, Rebirth Flame, Dragon Blood. The Sect tab shows each sect's mechanic, signature and entry condition, and your own counters.
- **Rivals.** Rival disciples are NPC bodies, never saved and never on a roster. Patrols of 2 to 4 find a member out on shared ground, weighed every 5 minutes at 30%, at most once in 20 minutes. The Director's sect wars send raiders through the same rule. They hunt members of the sect they came against, run at a quarter of their health and leave after 6 minutes (10 in a war). Felling one pays a member of the sect it came against, or of its rival.
- **Rival skins.** Thirty-six new skins (18 sects x men and women): the sect's disciple coat, darker, with a crimson accent, so a patrol is known by its colours. Until now a rival wore the plain disciple robes.
- **Sects fight the undead.** Sect and camp members, guards and rival disciples target any undead mob in sight.
- **Fixes.** Growth's fight start is set when the fight starts, not on your first blow; a gate foe's blow that falls inside your invulnerable wait no longer counts or procs. The Wandering Wind's home is its great camp (sect life and the rival patrols look for it there).
- **Under the hood.** The balance bot weighs all nineteen sects with an open-sect gate; the client registers entity renderers with the game's own registry (Fabric's call is deprecated), as the audit suggested.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.1 h, Cultivator 45.8 h, Martial 39.5 h, first gate 1.00 to 1.14 h |
| `./gradlew build coretest` | clean, 1504 checks, 0 failed |
| `./gradlew physcheck` | passes |
| `sectcheck` (Opus) | open sects -9% to +5%, unorthodox +6% to +13% (Wind slowest, no sect tasks), hidden -8% to +4% |
| Client game test (`MT_TEST=gates`) | passes, with checks for raiders, merit, fleeing and the undead; screenshots `08f` (rival disciples) and `08g` (sect mechanics) |
| Asset tour (`MT_TEST=assets`) | passes |
| Crafting check (`MT_TOUR=recipes`) | 144 of 144 sect block recipes work in a real world |
| Great camp view (`MT_TOUR=camp`) | the camp is drawn and sited as the Wind's home |
| Jump arena | unchanged from 2.4.2 |

## Known gaps

- The Wandering Wind has no sect tasks, so it is the slowest unorthodox path (+13%).
- The rival skins are one look per sex per sect; they do not use the four looks of 2.4.4.
- A sect-war camp prop for raids is not drawn (the Director's `prop` stands something).
- Treasures and the four stations are still placeholder art.

## Proposals (†) for you to approve

- † Still Mind counts time away at 35%, not 40% (at 40% the Frost Palace finished 11% faster than the open mean).
- † Rival numbers: patrol odds and spacing, 2 to 4 per patrol, flee at 25%, lifetimes of 6 and 10 minutes, merit (2 x 1.9^realm, x1.5 in a war), +3 reputation for helping a raided sect.
- † Sects, camps and guards attack the undead on sight.
- † Mechanics: Sword Intent rain at 10 stacks (3x attack within 4 blocks), Reversal 20%, Soul Strikes 10%, Starfall 50%, Blood Debt 0.01% a kill up to 50%, Spirit Garden every 20 minutes, Body Trial once an hour, Pill Fire every 5th brew, Pill Refinement 3 to 1.
- † The rival skin look (darker coat, crimson accent).
