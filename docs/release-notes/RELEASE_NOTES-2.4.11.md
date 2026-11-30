# Myriad Thunder 2.4.11 release notes

2026-11-13. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.11 of the v6 plan: **uniforms, rules for building, lessons, and cultivation by hand**. It is built on 2.4.10 (residence token, token hall, sect offices). Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.11-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.11.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.10 saves load as they were (save version 4). Built sects and towns keep their shape; nothing in this release redraws them.

## What is new

**Uniforms**
- The registrar gives a **sect robe** with your residence token: a pale robe with bare forearms for an outer disciple, a lighter robe with the sect's trim and cuffs for an inner disciple, and a dark coat with a mantle and the sect's emblem on the back for a core disciple. 19 sects by 3 ranks, drawn from the same palettes as the sect's disciples. It is worn in the chest slot and gives no protection.
- A promotion swaps it at the token exchange (elders and above wear the core robe), leaving the sect takes it back, and a robe of another sect is taken when a token is issued. Creative tab "Sect Uniforms". Picture: `v6-robes.png`.

**Building in a sect (Daniel's rule)**
- Below elder: you cannot build or break anywhere in your sect, except an inner disciple in their own room and a core disciple in their own house. An elder may build anywhere except a building's structure (walls, roofs, floors, frames, doors, windows); only a grand elder, the sect leader or an ancestor may change structure. Furniture and blocks a player placed are never structure. A stranger is stopped by the sect array as before. Creative mode is not checked.
- A disciple's changes inside their own room or house are never undone when the chunk is drawn again.

**Lessons**
- Three lessons a day at the training ground (sunrise, midday, sunset): the trainer is rolled from the ranks above the pupil (inner 40%, core 30%, elder 20%, grand elder or leader 10%), ten disciples sit as pupils, and standing on the field or arena gives cultivation x1.1, x1.2, x1.3 or x1.5. The cultivation screen shows a lesson line.
- An outer disciple works at each farm.

**Cultivation by hand (Daniel's fixes, Opus)**
- **Qi gathers only while you crouch still or sit on a mat.** The rate is about five times what it was, so pacing holds: about 1 hour to the first gate, Dual 39.6 h, Cultivator 45.2 h and Martial Artist 43.1 h to the end.
- **Some bodies cultivate by themselves**, at a share of the meditating rate: Spirit-Sensing Body 25%; Heavenly Dao Body, Primordial Chaos Body and Vajra Body 50%. Time away gives nothing, except for these bodies and Frost's Still Mind.
- **Channelling (G):** a Perfect press gives 30 seconds of cultivation at once, a Good one 10 seconds, anything else nothing.
- **Foundation:** the step is made solid by gathering past the goal, up to +30%. Tempering no longer counts.
- **Hunger by realm:** full hunger as a mortal, 75% in Qi Refining, 50% in Qi Building, 25% in Core Formation, none from Nascent Soul.
- **Sudden enlightenment:** while cultivating, a 0.1% chance every 10 seconds of cultivation x10 for one minute.
- **Herbs:** right-click to eat one, for 5 seconds of cultivation (15 for a rare herb), less when the herb's tier is below your realm, with a 10 second wait between herbs.

**Fixed**
- Sleeping in, or setting your respawn on, a bed another disciple holds is refused.
- Falling blocks (sand, gravel) no longer end the ground fill of a new sect, which could leave its second draw changing blocks (Bloodmoon 31 and Soul about 20 are now 0). New plans only.
- Farmland of any moisture is left alone by the plan's second draw.
- Small: chunk reads in the guide and the residence code no longer force a load; a refused placement no longer leaves a ghost stack in the hand.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1604 checks, 0 failed; pacing Dual 39.6 h, Cultivator 45.2 h, Martial 43.1 h, first gates 1.01, 1.01 and 0.92 h |
| Server audit of the plans | 20 plans: wall gaps 0, roof gaps 0, doors blocked 0, dark cells 0, floors unreached 0; plotted sects under-furnished 0 and asymmetric 0 (the toolkit demos show the same faults as in 2.4.9) |
| Old worlds | Thunder and Sword of a 2.4.7 world compared cell by cell: 22 cells differ, all the printed `tier=4` of the banner's default property, as in 2.4.8 to 2.4.10 |
| Client tests | gates, assets, world, residence and build pass (build: an outer disciple builds nowhere, an inner one only in their own room, an elder digs paths but not a wall, a grand elder anything; 28 farmers and 8 merchants; a lesson starts at sunrise and its boost ends when the player leaves the field) |

## Proposals (†)

- † **Elders and above wear the core robe.** There are no robes of their own for elder, grand elder or leader yet.
- † **The inner room** is the bed and one block round it (3 by 3 by 5), because the inner dormitory has no walls between beds; real rooms need a new plan generation.
- † **Cultivation numbers** (the 0.1% enlightenment, the herb values, the hunger steps) are Daniel's; the balance bot cultivates half the time.

## Known gaps

- Taiji Sword's second draw changes 26 blocks in the test bench: a few blocks of the land's own spring water beside one wall, left running when a neighbouring chunk was drawn. Fixed in the next drop.
- The clerk and recruiter at the town offices and the recruiters in the Hall of Sects have posts but no talk yet; the first token is given at the token hall.
- Core houses with the building rule work on the spare core courtyards that the plan already has; they are not yet named in the plan.
- Not yet in: the farm ring (S12), arrays at training grounds and plazas, an NPC daily routine (2.4.12).
- The 2.4.8 gaps stand: the leader's back gate is drawn in 7 of 18 sects; pylons carry no qi.

## What 2.4.10 added (for reference)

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

