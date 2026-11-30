# Myriad Thunder 2.5.1.3 release notes

2026-11-25. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the second families build: the eleven established houses that live in towns now have walled compounds of their own and their full households, every family home can wear any of the 19 sects' looks, and the four faults of the Fable siting audit are fixed. It also holds the screens and Codex of 2.5.1.2. Items marked † are my proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.3-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.3.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **This release only changes new worlds**: towns, families and roads in a world made before 2.5.1.3 stay exactly as they were (checked, see the gate). To see the compounds, start a new world.

## The build numbers moved by one

The screens and Codex build took 2.5.1.2, so the families builds I listed for you are now one number higher:

| Build | What |
|---|---|
| 2.5.1.3 (this one) | Established houses at full size, all 19 looks on family homes, the Fable siting fixes |
| 2.5.1.4 | Estates of the six great and twelve major houses, the 14 estate branches and the six established houses that live outside towns |
| 2.5.1.5 | The six Charter Courts in the capital |
| 2.5.1.6 | The 41 hamlet branches and the hearth families in villages |
| 2.5.1.7 | Families remember you: standing with each house |
| 2.5.1.8 | Signs over the gates and the families' quests |
| 2.5.1.9 | The hidden quests |
| 2.5.1.10 | Joining a family (with the pacing bot) |

## What was wrong

The design gives an established house (tier 3) a 56 by 56 compound and 10 to 16 people. In 2.5.1.1 the eleven that live in towns had an ordinary family home with nine beds and five to nine people, like a nameless family, and the branches had five to nine people too, not the five or eight of the data. Family homes could only wear the looks of nine sects. The Fable audit of the market towns (audit 81) found four faults: roads crossed the hidden sects' lands, a few market towns stood nearer another sect's lands than their own, one stood nearly half in water, and siting paid for every try.

## What 2.5.1.3 adds (new worlds)

- **A compound for each established house.** Each town now keeps ground for walled compounds of 56 by 56 blocks: two in a small town, four in a town or a city, none in the capital (no established house lives there) †. The eleven houses take them: Hu, Fu, Du, Kong, Bao, Rong, Sheng, Ding, Tan, Yin and Yang. A house takes the slot that suits its trade †: the Fu Antidote House by the water and the market, the Bao Masons by a gate at the edge of town, the Kong Teaching House somewhere quiet, and so on. The Hu compound stands with its gate facing the Tiger-Crane Dojo's office across the street ("a small square house next to the Tiger-Crane Dojo"). Yin and Yang take the two slots of Liangyi Town, gates on one street, Yin's roof dark and Yang's white. In a small town the compound takes the inn's ground, and the inn moves to free ground in the town; where both slots are taken, the shrine moves too. A town never takes more established houses than it has slots, so a house goes on to the next town with room.
- **Inside a compound †.** An outer wall with a gate (the house's banners on the posts, a place for the sign over the gate that comes in 2.5.1.8), a spirit screen behind the gate, a main hall with a dais and the head's chair, a rear ancestral hall with the altar and the beds of the head's family, two side wings of bedrooms, a kitchen and a store, and a court with a well, two cherry trees and lamps. The halls wear the look of the sect the house is friendliest with, roofs and all. Every compound has one feature from its lore †:
  - Hu, the Old Square: a chequered practice square with benches (they teach only the old square courtesies).
  - Fu, the dispensary front: counter windows in the front wall, drying frames and a clerk's desk (a pharmacy street).
  - Du, the nine jars: a jar shed and a tasting counter (The Ninth Jar).
  - Kong, the first-year yard: nine mats for the first nine breathing exercises, a lectern, a bookshelf and five desks for First Year's class of five.
  - Bao, the stone yard: worked stone and an arch with its keystone missing (The Missing Keystone).
  - Rong, the lantern court: 24 lanterns, one of them unlit (The Unlit Register).
  - Sheng, the tea pond: a pond, a pavilion and a back door in the rear wall (The Back Door).
  - Ding, the shuttered house: a plank gate with a wicket door, no banners, and a made bed waiting in the rear hall for the one who went away (The Willing One).
  - Tan, the print shed and a star chart laid in blue with eight lights (The Missing Star).
  - Yin and Yang, the halves of one disc, a ring, and the plate by the gate (The Plate).
- **The full household.** An established house has the number of people its data gives it, 10 to 16 (144 across the eleven): the named head, heir and steward, the office holder the data names, and kin with the house's surname to make up the number. Every one of them has a bed in the compound and a place: the head in the main hall, the close family in the rear hall, the kin in the wings. A branch now has the five or eight people of its data, not five to nine.
- **Every sect's look on family homes.** A family wears the look of the sect it is friendliest with, now for all 19 sects (before, nine). The Lei notary below Azure Thunder Peak, for one, now wears Azure Thunder's look.
- **The Fable siting fixes (audit 81).** Roads no longer cross a hidden sect's lands (they end at its market town), and keep a little farther from every other place. A market town is never raised, and an old town never claimed, nearer another sect's lands than its own. A market town is never raised where a third or more of its ground is under water †. Siting stops at the first good enough site and reads nine heights a try instead of sixteen, so seating the named houses takes about 1.5 seconds instead of 1.8.

## Where the eleven houses live (seed "myriad thunder")

The same 27 towns as 2.5.1.1, 60 named houses and branches, 0 left without a home, 112 family homes in all.

| Town | Kind | Market town of | In a compound |
|---|---|---|---|
| Wutong Town | town |  | Fu Antidote House |
| Changle Town | small town |  | Du Ninefold Wine House |
| Pingyao Town | town |  | Kong Teaching House |
| Caishi Town | town | Iron Mountain Fist Hall | Bao Masons |
| Hehu Town | town | Tiger-Crane Dojo | Hu Family of the Old Square |
| Yuehu Town | small town | Blood Moon Cult | Sheng Red Tea House |
| Jiuding Town | small town | Heavenly Cauldron Pavilion | Ding Household |
| Yinlu Town | small town | Soul-Reaping Hall | Rong Last Lantern House |
| Guanxing Town | small town | Primordial Star Palace | Tan Almanac House |
| Liangyi Town | small town | Taiji Sword Palace | Yin House; Yang House |

## Gate and checks

Drop o-2.5.1.3a, `tools/release.sh` with the plan audit: **PASS**.

| Check | Result |
|---|---|
| Build and core tests | 18,065 checks, 0 failed (new: the eleven established houses, households of 10 to 16, the Hu and Tiger-Crane pair, palettes) |
| Old towns draw as before | `./gradlew townprints`: 11 town prints from 2.4.61 and 15 from 2.5.1.1, 0 changed |
| New compounds | nine test towns of every kind: each compound inside its town, its gate reached from the town gates, one post and one bed for each person, Yin and Yang on one street (67, 230 and 505 blocks apart); no town has more cut-off lots than before |
| Old worlds' land files | 13, 16, 18 and 18 files unchanged |
| Plan audit, fresh world | 93 plans (all 27 towns among them): 0 wall gaps, roof gaps, blocked doors, dark cells or other faults |
| Large doors | 140 leaves in 34 sects, none broken |
| Roads | 38 roads, 0 given up, 0 walls |
| Benches (building in a world) | the Tiger-Crane, Taiji, Soul-Reaping, Iron Mountain and Heavenly Cauldron market towns, six compounds among them: no fault in or near any compound. Apart from the known flake of mobs trampling farmland (two blocks in one, three in another), one fault that is not new: in Jiuding Town the pond outside the palisade lies beside a spring of the land's own, which spills over its rim (25 blocks redrawn, 7 of water moved). Ponds are drawn as they have been since 2.4.53; I will fix that rim in 2.5.1.4, which goes to a Fable audit anyway |
| Pacing | not run, no progression change |
| Review | four independent reviewers (old worlds, the compound drawing, placement, siting and roads), each finding checked by skeptics: one confirmed and fixed: a road the new hidden-land rule could leave unbuilt now keeps the ground by a town gate open where the town stands close to those lands, and if no way is left it tries the old margin round other places and then the 2.5.1.1 way, rather than give up. A second reviewer checked that fix, found two ways it could let a road cut into the lands, and those are fixed too. One finding refuted |

## Needs your approval (†)

1. **Compound slots per town** (small town 2, town 4, city 4, capital none) and which slot each house takes by its trade; in a small town the inn, and where both slots are taken the shrine, move.
2. **The compound's layout** (halls, wings, court) and the one feature per house from its lore.
3. **The office holder lives at home**, and the head's chair is in the main hall.
4. **Yin's dark roof and Yang's white roof**, both on the Taiji Sword Palace's look.
5. **The halls take the roof style of the sect** a house is friendliest with.
6. **The Ding gate**: planks and a wicket door, with no banners and no sign.
7. **The siting numbers** from the Fable fixes: a market town site is good enough at a score of 12 or less, and a third of its ground under water rules it out.
8. Still open from 2.5.1.1: the most family homes per kind (4, 8, 14, 16) and the nameless families beside them, where each of the 60 seats goes, banner colours. Still open as a card: whether some sects' towns grow or shrink with each world.

The market town names (2.5.1.1) and every item of the 2.4.61 notes are approved, so their marks are gone.

## Not yet done

The builds 2.5.1.4 to 2.5.1.10 in the table above.
