# Myriad Thunder 2.4.52 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. **This batch (2.4.50 to 2.4.52) builds the heavy sects of the layout sheet: seven new landforms, three sects under the rock, and cave lodgings for the fire and water sects.** Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.52-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.52.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **Everything in this batch comes with new worlds only.** A world made with 2.4.49 or before keeps its land, its sects and their buildings exactly as they were: its land files are checked byte for byte at every release, and its lands' fingerprint at every build.

## What is new

### 2.4.50: the sunken sects

- **Soul-Reaping** is a stepped tomb on a bald rise, 40 blocks of terraces. Its courts lie in catacombs under the tomb, deeper by rank: the outer court on the surface, then the inner, core and residences each a level further down.†
- **Ten-Thousand Poison** lies on the floor of a valley between walls 48 high.† The core disciples' cells are cut into both walls and the residences into the headwall, level with the floor.
- **Evergreen** lies in a hidden bowl in a ring of mountains 70 high.† A winding road comes in through a pass, never straight. The elders live in tree hollows, great hollow dark oaks in the inner court's groves, each with a mat, a chest, a bookshelf and a lantern.
- **The courts under the land.** The plan cuts each room only a little above what is built in it, and leaves the land's own rock above as its roof. Every cave, spring and aquifer round the rooms is turned to stone first, so no water reaches them, and soul lanterns light the floors.

### 2.4.51: the ordered sects

- **The Star Palace** stands along a bare ridge 50 high, the residences on the crest. The core disciples' day-sleep cells are cut into the south slope, and twelve peaks stand behind.†
- **Vajra** fills a hidden crater, rim 65 high,† its courts square as a mandala. The mandala's corners run into the rim as cells, and a straight pass leads in from the south.
- **The Eight Trigrams** lies in a basin ringed by eight hills, open at the four cardinal points, its courts octagons.†
- **Taiji Sword** stands on a round tableland 20 high,† its courts halved by an S, the leader at its middle.

### 2.4.52: Blood Moon's cavern and the cave lodgings

- **Blood Moon** is a lake in a cavern. A dome of rock 44 above the sea† covers its courts and its lake. Over the shore the rock is cut out into a hall, up to about 35 high by the water and lower out to the walls. Over the water the sect has built its own roof of stone, turf on top, with shroomlight set in the underside. A round skylight opens over the leader's island, so the moon shines on the leader alone. The way in is a gorge from the south through the rock to the main gate. Lanterns light the floors every 8 blocks.†
- **The Abyssal Dragon's lake** lies under a sea cliff 40 above the sea to the north.† The northern halls of its inner and outer courts are cut into the cliff.
- **Heavenly Cauldron and Phoenix Nirvana** have cave lodgings in their volcano's north flank. Where a court steps up 9 or more, a small room is cut into the step, walled in dark volcanic brick, with a door, two windows, a sitting mat, a chest and lanterns. There are up to 8 for each sect,† at least 14 apart; the bench sects got 5 and 4. The rooms are open to core disciples and above.† Crimson Furnace has none, as the sheet says.
- **The lake sects' islands are turned** (new worlds): an island of the core's ring now faces the main gate, so the way in no longer crosses an elder's island first. The grand elders' island lies at the back. In one bench world the Dragon's way had gone through the grand elders' island.

### Fixes from Fable's audit (79)

- **No change to old worlds' waterfalls.** Fabric orders a step's added features by name, not by the order they are added. The new spring-drying feature had moved the waterfall feature's place by one, so new chunks of every world would have drawn their waterfalls differently. It is renamed so that it sorts last, and nothing moves.
- **No pitch-dark floors under the rock.** Soul lanterns (light 10) now stand every 6 blocks, not every 10, and a lantern whose grid point falls on a path or beside a building moves to the nearest bare ground.
- **Formations** that push an intruder out now set them down near their own height. Under a roof of rock they had been put on the land above.
- **A crash** (two threads walking the same list of entities) when the server unloaded chunks while a stray was being removed: strays are now removed at the end of the tick.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,558 checks, 0 failed. New checks cover the ten forms (every court present, each court's sectors in their own court, the rock over every covered court and none over the water, Blood Moon's skylight and pass, the Dragon's cliff only to the north, the volcano lodgings clear of the caldera, the lake islands turned), and that the published lands of generations 1, 2 and now 3 keep their fingerprints |
| Old worlds | pass: the land files of every published generation are unchanged (13 of 2.4.23 to 2.4.45, 16 of 2.4.46, 18 of 2.4.47 to 2.4.49). This batch's 18 are now frozen too |
| Plan audit | pass: 66 plans, 0 faults (walls, roofs, furnishing, doors, symmetry, light, floors, styles, gates) |
| Client test `lands` | pass: every sect at the heart of its lands, the spawn outside every land, the villages sited with their people |
| Bench (all ten new sects built in full) | pass: 0 fluid moves after 300 ticks awake, 0 dry cells wet, 0 natural blocks in the ways through the gates, every way to a leader crosses the outer, inner, core and residence courts in turn. A second draw changes 0 blocks for Evergreen, Star Palace, Taiji Sword, Blood Moon, Dragon, Cauldron and Phoenix; Soul 4, Eight Trigrams 4 and Vajra 4 (trampled farmland and crops, the known flake) and Poison 1 (a jungle vine). Rooms under the rock: Soul 104,143 columns, Blood Moon 222,368, Dragon 62,231, Poison 31,539, Vajra 29,632, Star Palace 9,802 |
| Fable audit (79) | no fault that holds the batch. Its three points are fixed (above). Springs: the test catches every spring 26.3 places; no later feature puts fluid in the rock. Roofs: no falling block over any room, no fluid in any ceiling, rooms 4 to 12 high under 9 to 62 of rock. Cost fine: 41 to 43 ms a chunk at the hearts against 35 outside |
| Pacing | not run, no progression change |

## Proposals awaiting your approval (†)

- The ten forms' sizes, as above. Soul's tomb is 40 high on a rise of 30, and its catacombs go 10 deeper a level. Poison's walls are 48. Evergreen's rim is 70. The Star Palace's ridge is 50 with peaks of 45. Vajra's rim is 65. The Eight Trigrams' hills are 55. Taiji's tableland is 20. Blood Moon's dome is 44 over the sea. The Dragon's cliff is 40.
- The lanterns under the rock: soul lanterns every 6, and lanterns (brighter) every 8 in Blood Moon's hall.
- The cave lodgings: up to 8 for each volcano sect, core disciples and above.
- From earlier batches, still open: the sects' edges and climates, the villages' numbers and standing link, batch A's form sizes, 2.4.46's volcano clusters and lake.

## Not yet done

- Some smaller set pieces from the sheet wait for a later build: the Star Palace's meridian road (a dirt path for now), the Eight Trigrams' record caves, Taiji Sword's S-stream and second gate, Vajra's stupa, and Poison's mist and glowing wall caves.
- **The Light Streak and the rock.** Started inside a court under the rock, the Streak rises through the roof; aimed at a covered court, it lands on the land above, and you walk in by the gate.
- Qi under the rock counts as underground (a little more earth and metal qi).
- Jungle vines can creep into Poison's cleared rooms over time (a second draw finds one now and then).
- The game's own villages and structures still appear inside the sects' lands, as their biomes bring them.
