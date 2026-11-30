# Myriad Thunder 2.3.0 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.3.0 of the v6 plan (framework phase 4: realm jumping), with sect life and sect uniforms. It includes everything in 2.1.0 and 2.2.0.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.3.0-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.3.0.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0, 2.1.0 and 2.2.0 saves load as they were (save version 4).

## What is new

- **Realm pressure and the gulf.** A foe above your realm presses you 15% for each realm of difference (up to 60%); at two realms above the gulf is 90% and statuses take no hold. Resistance comes from Will, Will-Aura (5% a level, up to four), the Laws of Sovereignty and Boundaries (5% each) and the Thunder-Tempered and Heavenly Dao bodies (10%), capped at 30%. A foe above you also shrugs off your statuses as often as it presses you.
- **Challenge above your realm.** Right-click the altar to choose: your master, the one below, or (at your Peak) the one above, with honest odds from the same arithmetic as the balance arena. A win above gives triple spoils, +1 Will-Aura, a chronicle entry and a 1 in 10 chance of a Heaven-Defying encounter. Sneak still calls the one below.
- **Burst items.** Blood Essence is now x2 damage only (it also halved damage taken by mistake). Sect talismans work on right-click: x1.25 plus 0.15 a rarity step for 30 s, only for their own sect, refused by the Innate Sword Body.
- **Sitting.** Right-click a cultivation mat to sit; it counts as meditating at the mat's grade. Sneak to stand.
- **Dining halls.** Dining tables (a new block with four halls) give a meal of +10, +20, +35 or +50% cultivation and training for 20 minutes, then 20 minutes until the next. Only the sect's own disciples, and only halls up to their rank.
- **Personal masters.** Ask an elder, grand elder or the leader to take you as a personal disciple (the master must stand a realm above). Four kinds of teaching: qi +15%, body +15% martial experience, Dao +15% insight, or a method (+8% both, and a master-source method taught at favour 12). Grand elders x1.33, the leader x1.66. Favour: 1 per 10 minutes as a disciple, 2 per mission. The Sect tab shows your master and your meal.
- **Sect uniforms.** Every rank of every sect has its own look (outer, inner, core, elder, leader, men and women, 19 sects) so sects and ranks are easy to tell apart.
- **Sect plots** (the base for the bigger sects of 2.4.0): irregular, levelled sectors with footpaths, walls and gates. The showcase sect uses them; real sects move to plots in 2.4.0. Existing worlds keep their sects as they are.
- **Art for the Challenge, the odds bar, the Heaven-Defying banner, the chronicle icon, the pressure haze, the Blood Essence aura and the talisman burst particle** is drawn and in the jar (see Known gaps for which are wired).
- **Loot fix.** In 2.1.0 and 2.2.0 none of the v6 loot tables loaded (jade slip dens, sealed cave abodes, inheritance trials, dying elders, the v6 block drops). They load now, with the 26.3 loot format.
- **Aura overlays and Intent roundels** (drawn in 2.2.0) are attached: auras on players while meditating or in a burst; roundels on the Intents tab.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.0 h, Cultivator 45.9 h, Martial 41.0 h, first gate 1.0 to 1.1 h |
| Realm jumping arena | built 46% mean (34 to 66% by realm), unbuilt 0%, two realms up 0%; tribulations 85 to 92% first try (target 90%), duels 87% |
| `./gradlew physcheck` | passes |
| `./gradlew build coretest` | clean, 1100 checks, 0 failed, the 2.0.0 save fixtures load and migrate |
| Client game test (`MT_TEST=gates`) | passes, 36 screenshots (seated aura, meal, altar odds, master above) |
| Asset tour (`MT_TEST=assets`) | passes, 10 screenshots (items, blocks, banners, dining tables, uniforms, particles); no missing model, texture or particle warning; no registry loading error |
| Resource generation | rerun gives no file differences (two different hash seeds checked); the jar matches the generated resources |
| `MT_TEST=world` | not rerun: structures did not change for real sects |

Jar size 3.10 MB (2.2.0 was 2.52 MB).

## Known gaps

- The seven wave 3 art pieces are drawn but not all shown yet: the Challenge icon, odds bar, Heaven-Defying banner, chronicle icon, pressure haze, Blood Essence aura and talisman burst particle wait for the code to use them (paths in `tools/derive/ASSETS.md`). The altar choice is text until then.
- Sects in a real world are still the 2.0.0 sects: plots and the sect layouts come with 2.4.0.
- Treasures, banners and the four stations are still placeholder art (2.4.0 and 2.5.0).
- Sect skins of Frost, Furnace, Iron Mountain and Star Palace differ slightly from the s-wave2b files because the skin generator was made deterministic (it used a random seed per run).
- The G key (Circulate) clashes with vanilla 26.3 Quick Actions. It is unchanged; rebind if it bothers you.

## Decisions taken on Daniel's behalf

- Beast gap 2.5 per realm (the design said about 3): **approved by Daniel**.
- Blood Essence as x2 damage only: **approved by Daniel**. Its duration will double and it gains a survival source in the next wave.
- The generator was made deterministic, which changes four sects' skins slightly.

## Proposals: approved

Daniel approved all the proposals on 2026-11-11 ("happy with all the proposed ideas"): everything listed in the 2.1.0, 2.2.0 and 2.3.0 notes, that is the starter, element, martial and Taiji methods, the 65 abilities, qi reserve, slot counts, combo window and bonus, ability keys, glyph variants and scroll look, physique numbers, pressure point numbers, Intent effects, pill names and mechanics, the meal strengths and timings, master kinds and numbers, realm pressure and resistance numbers, talisman strengths, duel softening, the 90% tribulation target and the art choices. They are now decided, not open. The numbers stay easy to retune in the tune file and `core` constants if play shows a problem.
