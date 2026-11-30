# Myriad Thunder 2.4.10 release notes

2026-11-13. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.10 of the v6 plan: **a bed of your own**. The residence token and the token hall, the sect office in towns, the Hall of Sects in the capital, the notice board, a sect market that takes qi crystals, and the sect vault's goods shelf. Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.10-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.10.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.9 saves load as they were (save version 4). **Sects and towns that are already built keep the shape they were built with**: the token hall, offices and Hall of Sects are drawn only for sites that have not been built yet (plan generation 4).

## What is new

**Residence token (Daniel's idea, approved 2026-11-13)**
- On joining a sect you can have a **residence token** from the sect: it names your bed, its needle always points to it (it spins if the bed was given up), and holding it sets your respawn point there. Three ranks, three looks: a wooden tag with an indigo cord (outer, a bunk in the outer dormitory), a jade tablet (inner, a bed in the inner dormitory), a gold-bound jade seal (core). One bed has one owner, and a copied token claims nothing.
- A promotion does not swap the token by itself. It marks the old token out of date, and you exchange it at the registrar. Until then the old bed and token stand. Leaving the sect takes the token and clears the respawn point.
- Art: 3 bases and 16 needle frames (`tools/v6/residence.py`), see `screenshots/residence-token-and-notice-board.png`.

**Token hall**
- A new outer-court piece (21 by 17, one storey), the lot after the trial court and before the market: a long counter with the registrar behind it, a wall of chiseled bookshelves for the token racks, a ledger lectern, benches, the sect's banner and lanterns. Zone `tokenhall`, open to disciples of any rank. Pictures: `sect-thunder-yard-tokenhall*.png` and `sect-thunder-in-tokenhall.png`.

**Sect office (S2)**
- Every city has two or three sect offices (15 by 13, one storey, in the sect's colours: a front hall with a counter, a recruiter and a clerk, a sand pad, a lamp and a notice board). The clerk is where a recruit gets their first token once the engine side wires the clerk's talk (`Residence.offer` is ready for it, see Known gaps). The sects are drawn from the city's seed, so a plan never changes between draws. Pictures: `52c-sect-office*.png`.

**Hall of Sects (the capital)**
- A long hall (51 by 14) on the capital's avenue, in place of three lots, with one alcove for each of the sects that are not hidden: the banner, a counter, shelves and a recruiter's post, 13 in all in two rows. Pictures: `57-hall-of-sects*.png`, `58-*`, `59-*`.

**Notice board**
- New block `myriadthunder:notice_board` (a post with a board and pinned notices; in the "stations" tab, axe-mineable). Right-click: the sect's board shows six notices in turn (recruiting, a rumour of a trial, the market's hours, a warning against trespass, a lost token, the road to the sect), one for each day and board. There is one at each office.

**Sect market and vault (Opus)**
- The sect market prices in **qi crystals** (1 Lowest = 3 emeralds, 1 Low = 8 Lowest; any grade pays, with change). Herbs and beast cores sell at a third of the town rate. Town merchants stay on emeralds. The prices are a first pass and not balance-tested.
- The sect vault has a goods shelf: everyday goods for contribution only; sect treasures still need a vault token.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1579 checks, 0 failed; pacing unchanged (Dual 39.1 h, Cultivator 45.8 h) |
| Server audit of the plans | 20 plans: wall gaps 0, roof gaps 0, doors blocked 0, dark cells 0, floors unreached 0, wall openings 0; every plotted sect shows under-furnished 0 and asymmetric 0, with the token hall in each; the toolkit demos show the same faults as in 2.4.9 (6 under-furnished, 1 asymmetric) |
| Old worlds | Thunder and Sword of a 2.4.7 world, drawn as generation 2 plans, compared cell by cell: 22 cells differ, all the printed `tier=4` of the banner's default property, as in 2.4.8 and 2.4.9 |
| Client tests | gates, assets, world and residence pass (the residence test checks that no bed is given twice, the exchange on promotion, the respawn point and the crystal change) |

## Proposals (†)

- † **Plan generation 4.** New sects and towns are drawn with the token hall, offices and Hall of Sects. A sect sited by the 2.4.8 build but not yet built is not told apart from a 2.4.9 one, so it gets the 2.4.9 and 2.4.10 additions when it is first drawn.
- † **Offices are drawn from the city's seed** (two in a city, three in a large one), not from the sects nearest to it. A nearer-sects rule can replace it (`TownOffices.OFFICES`).
- † **The registrar exchanges tokens at the token hall; the clerk at an office gives only the first one.**
- † **Inner dormitories have no walls between their four beds**, so an inner disciple's "room" is the bed and the block round it. Real rooms would need a partition of the dormitory in a later plan generation.
- **Replaces the 2.4.9 note** "a dormitory is found by the homes of the sect's disciples of the player's rank": the token names your bed.

## What 2.4.9 added (for reference)

**Farms (S11)**
- A farm is a yard of paddies in rows with a water channel every fifth row, wheat and carrots at mixed ages, a paved walk down the middle, a scarecrow (fence, hay, pumpkin) and two lamps. Two farms of 27 by 21 stand in the outer court, and the two small plots (`smallfarm`, `smallfarm2`) are farms too, with a well on one side and a tool shed on the other (barrels, a composter, a chest of tools). The shed and well sit on one side only: grounds may differ (rule S22).
- Two posts of the farmer stand on each farm walk, and each farm is a zone `farm_<n>`, open to guests.

**Training ground and arena (S13)**
- The training ground (body sects) and the meditation field (qi sects) have a trainer's dais three deep and nine wide with a stair and two lanterns, and seven mats a row in five rows, each row marked by a line of the sect's floor stone. The arena has the same teaching dais at its far end, inside the rail, with two rows of marks on the sand.
- Posts: one trainer on the dais, fourteen pupils on the first two rows of mats (five on the arena marks).

**Market (S14)**
- The market (27 by 21, outer court, first on the main way) has four stalls a side facing a paved aisle, a well in the middle and banner poles at the front corners. Each stall has four fence posts, a cloth roof in the sect's colour and white, a counter, a chest and barrel of stock, and a lantern; the merchant stands behind the counter. Open to guests.
- One market only, in the outer court. Daniel (2026-11-13): markets are for outer and inner disciples, so only the outer court has one; from core disciple up the sect relies on markets outside and the sect vault. The first 2.4.9 build also had an inner-court bazaar; it is gone.

**Trial court and guidance (Opus, phase 2)**
- **Trial court (O5).** A new outer-court piece, the first lot after the main gate, ahead of the market: the proving ring with the examiner at its mouth, and an examination hall with lecterns, mats, a cauldron, brewing stands and bookshelves. It is as large as the walk from the gate allows (33 by 25 down to 19 by 15; the two smallest have no hall, with the lectern and furnace in the open). It replaces the plain 21 by 17 ring yard in new sects. Zones: Trial court, Proving ring, Examination hall.
- **The gate guard lights the way (O6).** A visitor with no sect can ask the guard "Where is the trial?"; a member is offered trial, library, vault, mission pavilion, dining hall and "my dormitory". The guard names the direction and the walk in steps, and end rod particles light the path for 40 seconds, for the asker only.
- **Court titles (O13, O14).** Crossing into a court shows its title ("Inner Court") with the sect's name under it, again only after 5 minutes away from that court. Inside a sect, where no piece zone applies, the zone line under the qi density on the HUD falls back to the court's name.
- **Formations (O25, O26).** Every formation core in a plan registers its formation when its chunk is built, and a working formation shows a slow ring of glow particles to players within 24 blocks.

## Known gaps

- Recruiter and clerk at the offices, and the recruiters in the Hall of Sects alcoves, are posts until the engine thread gives them talk (`handoff/13-s-to-o.md`). The registrar at the token hall already speaks.
- Core disciples' own houses with the building rule, and the rank uniforms, are 2.4.11.
- The farm ring (S12) waits for the engine's `ringCells()`; arrays at training grounds and plazas are not yet in.
- The 2.4.8 gaps stand: the leader's back gate is drawn in 7 of 18 sects; Sword's second draw changes about 10 blocks; pylons carry no qi.
