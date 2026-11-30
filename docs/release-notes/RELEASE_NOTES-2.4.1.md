# Myriad Thunder 2.4.1 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.1 of the v6 plan: **the sect layouts, and real sects on plots**. It includes everything in 2.1.0 to 2.3.0. The signature methods, building textures, skin looks, mechanics, Blood Essence rework and recipe book come in 2.4.2 to 2.4.7.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.1-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.1.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.3.0 saves load as they were (save version 4).

## What is new

- **Real sects stand on plots.** A new world sites every sect on an irregular, levelled plot with footpaths, a wall and gates, and draws it with that sect's own layout. With 2.3.0's data that is nine sects; the Tiger-Crane Dojo keeps its 2.0.0 square. The siting, the survey and the drawing run off the server thread (a new world sites everything in 5 to 8 s, and the plots finish 10 to 18 s after that), so the game does not stall.
- **Eighteen sect layouts** (`world/SectLayouts`), one for each sect of the v6 plan, so that you can tell sects apart from a distance: a palette, a roof style, a plaza paved with the sect's emblem, a landmark in the plaza, a crown on the leader's peak, and banner poles on the halls. Thunder: deep slate with gold lightning and rods; Furnace: red brick and a chimney tower; Sword: white stone and a giant sword; Frost: ice and snow; Verdant: moss and timber; Iron Mountain: a stone fort; Blood Moon: crimson and black; Poison: violet and green; Soul: grey and cyan; Vajra: gold on red; Cauldron: copper and prismarine; Bagua: white and black with an eight-sided plaza; Evergreen: pine and bamboo; Star Palace: deep blue with a star; Taiji Sword: a ring and a sword; Phoenix: orange and a fire bird; Dragon: green and gold with a coil. The nine that the 2.3.0 data has are in the world now; the other nine are drawn as soon as 2.4.2's data sites them.
- **The Wandering Wind's great camp.** The Wind Brotherhood has no sect home. Its great camp (84 by 84 blocks) has a round felt hall, seven yurts, a fire plaza with log seats, horse pens with hay, a wind mast with pennants, carts, and a tall banner pole at each corner. It appears with the nine new sects in 2.4.2.
- **Worlds already played.** A 2.0.0 sect that nobody has seen moves to a plot at the same heart. A sect with a chunk built, or with a player as its leader, stays as it is. Nothing is sited on or moved onto land that is already saved in the world files, so nothing a player built is covered.
- **Halls that do not fit** a tier get a stand-in or a place beside a palace before they are put a tier lower.
- **Cloud block.** A soft white block that you walk through, used by the sect builders (and available in the creative tab).
- **Fixes in the engine.** Fence, wall and pane joins at chunk edges are mended when the next chunk is built. A natural loot chest that a build replaces is removed without drawing its loot (this took 120 to 180 ms in one chunk of Thunder).

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.0 h, Cultivator 45.9 h, Martial 41.0 h, first gate 1.0 to 1.1 h (unchanged from 2.3.0) |
| `./gradlew build coretest` | clean, 1100 checks, 0 failed |
| `./gradlew physcheck` | passes |
| Same output as 2.0.0 (`MT_KEEP_OLD_SECTS=1`, Fable's bench) | 977 chunks identical |
| Second draw of a plot sect | 0 blocks changed (Thunder, Cauldron, Frost, Star Palace on the bench) |
| Layout tours (one sect at a time, six pictures each) | all eighteen draw with no "No room", missing post or registry error |
| Client game test (`MT_TEST=gates`) | passes, 36 screenshots |
| Asset tour (`MT_TEST=assets`) | passes, 11 screenshots (cloud block added) |
| World walk-through (`MT_TEST=world`) | passes: a real sect on its plot, gate to vault, examiner and the camp |

## Known gaps

- Only nine sects are sited until 2.4.2 brings the data of the other nine; the great camp and the nine new layouts show up then.
- The Tiger-Crane Dojo is the 2.0.0 square.
- A 2.0.0 sect that stays on its square in an old world keeps the 2.0.0 plan.
- Rarely a hall lands a tier lower than its rank (the log names each). Springs are not sealed where they meet a bank. About one build slice in two thousand takes 20 to 40 ms; the cause is not found.
- Sect buildings still use vanilla blocks; the sect's own building blocks are the 2.4.3 art.
- Treasures and the four stations are still placeholder art.
- The G key (Circulate) clashes with vanilla 26.3 Quick Actions. It is unchanged; rebind if it bothers you.

## Decisions taken on Daniel's behalf

- Nothing is sited on, or moved onto, land already saved in the world's files. An unvisited sect whose wider plot would touch saved land stays on its square. (Fable)
- A plot keeps 200 blocks clear of every other site; a moved sect needs 64. A sect that finds no room is looked for again at each start of the world. (Fable)

## Proposals (†) for you to approve

- † The layout look of each of the eighteen sects, as listed above (palettes, roof styles, plaza emblems, landmarks), and the camp's design.
- † Real sects on plots: only for sects nobody has seen; larger sects on bigger plots (about 180,000 blocks).
