# Myriad Thunder 2.4.49 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. **This batch (2.4.47 to 2.4.49) gives every sect lands of its own, villages on its outskirts, and the first seven sects their full-size forms from the approved layout sheet.** Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.49-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.49.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **Everything in this batch comes with new worlds only.** A world made with 2.4.46 or before keeps its land, its sects and their buildings exactly as they were: its land files are checked byte for byte at every release.

## What is new

### 2.4.47: every sect's lands

All 19 sects now stand at the heart of lands of their own, about 900 to 1,100 blocks out, as the fire and water sects did in 2.4.46. Wandering Wind's great camp and Tiger-Crane's square stand at the heart of theirs too.

- **Each sect has its own edge**, from the layout sheet:† mountains (Azure Thunder, Vajra, Evergreen), a high glacier ridge (Profound Frost), cliffs (Myriad Sword), hills (Verdant Spring, Iron Mountain, Tiger-Crane), a valley (Ten-Thousand Poison), a river round the whole land (Eight Trigrams, Taiji Sword), badlands (Primordial Star), or no edge at all, open steppe and plain (Soul-Reaping, Wandering Wind).
- **Each has its own climate**,† so the game's own plants and animals fit: snow round Profound Frost, desert round the Star Palace, jungle round Verdant Spring and the Poison Valley, dark forest round Evergreen, savanna for Wind's steppe, bare plains round Soul-Reaping, green plains elsewhere.
- **The sect's level ground.** The sect's site is levelled from the middle of its ground, not one point, and Tiger-Crane's square and Wind's camp lie flat.
- **You never start inside a sect's lands.** The world's spawn is always found outside them.

### 2.4.48: villages on the outskirts

Every sect now has villages of its own out in its fields, 430 to 760 blocks from its heart: three round an open sect, two round the others,† and seven for Wandering Wind (one on each of its roads).† Each has a village elder, and the rest follows the sect's character:

- **Open villages** (Azure Thunder, Myriad Sword, Verdant Spring, Iron Mountain, Tiger-Crane, Vajra, Crimson Furnace, Phoenix Nirvana): an inn, a healer, the sect's liaison hut, and a green with a well, a shrine flying the sect's banner and a notice board.
- **Wary villages** (Profound Frost, Wandering Wind, Eight Trigrams, Evergreen, Primordial Star, Taiji Sword, Abyssal Dragon): a fence round them and a guest house with a host.
- **Shuttered villages** (Ten-Thousand Poison, Soul-Reaping, Blood Moon, Heavenly Cauldron): a walled courtyard, a lodge outside the wall with a watcher, a tithe box and a silence stone.
- **Each sect leaves its mark**: a copper lightning rod in Azure Thunder's villages, a drill ground in Myriad Sword's, lanterns and a wall of names in Soul-Reaping's, a stream through Taiji Sword's, and so on.
- **The standing link.** A village's opinion of you carries half over to its sect.† Paying the inn or the healer raises it by 1 (up to 15);† killing a villager lowers it by 30.† At -20 the village will not serve you, and at -50 you are its enemy.
- Every villager has their own words, by role, and each sect's villagers speak of it in their own way.

### 2.4.49: the first seven sects at full size

Seven sects are built into a landform of their own, as drawn on the layout sheet:†

- **Azure Thunder** climbs a bare peak 125 blocks high. The courts run in a straight line up its southern ridge (the Judgment Stair), each court narrower and higher than the one below, to the sect leader's hall on the summit.
- **Myriad Sword** stands on a mesa cut level in four square steps, an 18-block cliff and then 12 blocks a step: the outer court on the lowest, the leader in the middle of the highest. Rank is height.
- **Verdant Spring** lies in a wooded ravine. Its courts climb the ravine floor northwards to the leader at its head, between hills 30 high, and the ravine narrows to a mouth to the south.
- **Wandering Wind** keeps its great camp, now on a windswept plateau 22 high, with seven dirt roads running out from it to the edge of its lands.
- **Tiger-Crane** keeps its square, now lying in a saddle between two peaks 95 high, with the Founders' Trail climbing the western one.
- **Iron Mountain** is a quarry pit cut 42 deep into its own mountain. Its haul road winds down round the pit wall to the floor, where the core disciples train. The residences stand on the north rim above the pit.
- **Profound Frost** stands high in a glacial cirque, 62 above the plain with a headwall behind. A frozen lake fills the cirque's floor, crossed by an ice causeway to the inner court, and the leader's hall stands under the headwall.

Crops still have room in Frost's fields. Wind and Tiger-Crane stay drawn as they were; the other five are laid out by their landform, as the volcano and lake sects are.

**The service buildings follow the sheet's one rule** in every new sect:

- the scripture pavilion and the promotion trial in the inner court, the trial at the way in;
- the forge and the alchemy hall in the core, or in the inner court where the core has no room;
- the sect vault behind the leader and the elders.

Crimson Furnace, whose core is a narrow ring on the volcano, had no spirit vein rooms. Its new sects now have them, in the inner court where the core is full.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,534 checks, 0 failed. New checks cover the seven forms (every court present, each court's sectors in their own court, residences above the outer court), Frost's lake under its ice and its causeway, the pit's winding road, Wind's seven roads, the Founders' Trail and the saddle, and the villages' rules |
| Old worlds | pass: the 13 land files of 2.4.23 to 2.4.45 worlds and the 16 of 2.4.46 worlds are unchanged |
| Plan audit | pass: 67 plans, 0 faults (walls, roofs, furnishing, doors, symmetry, light, floors, styles, gates). Every way to a sect leader crosses the outer, inner and core courts in turn |
| Client test `lands` | pass: every sect at the heart of its lands and nothing else in them; the spawn outside every land; 50 of 51 villages sited (one of Wind's found no level ground on its road), each with its people; an Azure Thunder village visited, with its copper rod, its well, its innkeeper, healer and liaison |
| Bench (Thunder, Sword, Verdant, Iron Mountain, Frost and Furnace built in full) | pass: 0 fluid moves after 300 ticks awake, 0 dry cells wet, 0 natural blocks in the ways through the gates; Frost's lake froze over as it woke. A second draw changes 0 blocks for Sword, Verdant, Iron Mountain and Frost; Thunder 1 (a fence's side beside natural earth) and Furnace 6 (trampled farmland and crops, the known flake) |
| Fable audit (77, 78) | 77 (every sect's lands): sound; its four points (the spawn, three climates, the level of the heart, river stripes) are fixed. 78 (the forms and Frost's lake): no fault. Over 400 chunks round Frost's lake every column is ice, 0 water flowing or open, still 0 with all the ice turned to water and woken for 600 ticks; no step over 8 between neighbouring columns near any heart; cost fine |
| Pacing | not run, no progression change |

## Proposals awaiting your approval (†)

- The sects' edges and climates as listed above.
- The villages: three round an open sect and two round the others (seven for Wind); the standing link carrying half; +1 a purchase up to 15; -30 for a killing.
- The seven forms' sizes: Thunder's peak 125 high; Sword's steps (an 18 cliff, then 12 a step); Verdant's ravine and hills 30 high; Wind's plateau 22 high; Tiger-Crane's peaks 95 high; the pit 42 deep in a mountain 48 high; Frost 62 up with a headwall of 55 and a lake 190 across.
- From 2.4.46: the volcano clusters, the lake's size and promontories, the mountain ring shares, the field share and +50% crop growth.

## Not yet done

- Ice melts under bright light: a lantern within 4 blocks of Frost's lake would keep a hole of open water. Frost's lights on the causeway will be soul lanterns (dimmer) in the next build.

- The game's own villages and structures (igloos, desert temples, jungle temples) still appear inside the sects' lands, as their biomes bring them.
- Gates barred at dusk and guarded doors come in 2.4.55; being measured at the liaison hut and the carriage to the testing ground come in 2.4.54.
- The other twelve sects' forms come in batch B (2.4.50 to 2.4.52): Soul-Reaping's mausoleum, the Poison Valley, Evergreen's bowl, the Star Palace's ridge, Vajra's crater, the Eight Trigrams' octagon, Taiji Sword's twin halves and Blood Moon's cavern lake.
