# Myriad Thunder 2.4.46 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. **2.4.46 gives the fire sects their volcanoes and the water sects their lakes, each at the heart of lands about 1,000 blocks in radius, with fertile fields.** Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.46-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.46.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.45 saves load as they were (save version 4). **Everything in this release comes with new worlds only.** A world made before keeps its land, its volcanoes and its sects exactly as they were: its land files are checked byte for byte at every release.

## What is new

**Volcanoes come in clusters.** The small scattered cones are gone from new worlds. Volcanoes now stand in clusters of 2 to 4, close together, with thousands of blocks between clusters.†
- Each volcano is 180 to 280 blocks across (the fire sects' own are 256, about 16 by 16 chunks), with a ragged rim and a caldera at the top.
- About a third are inert: an empty caldera with no lava.† The others hold a lava lake in their caldera.
- Their slopes are bare basalt, blackstone and tuff high up, ash and patches of earth lower down.
- Where two cones meet, the land runs smoothly from one to the other.

**The fire sects live on their volcano** (Crimson Furnace, Heavenly Cauldron, Phoenix Nirvana). Each stands on a volcano of its own, built up the slope by rank:
- the outer sect at the foot;
- the inner sect on the lower slope;
- the core sect on the upper slope;
- the elders on five small peaks round the rim;
- the sect leader's hall on a dais in the caldera.

Half the sects' volcanoes are quiet. In the other half, the dais stands in a lava lake, reached by a causeway.† The lava is held by a kerb of rock, and nothing that burns grows beside it. Up to three more volcanoes stand out in each fire sect's lands.

**The water sects live on their lake** (Blood Moon, Abyssal Dragon). Each lake is about 12 chunks across (196 blocks, give or take 12).† The sect is the volcano turned inside out:
- the outer sect on the land round the lake;
- the inner sect on the shore and on piers and platforms over the shallows;
- the core sect on a ring of six islands;
- the elders on five large promontories round the lake, with one more for the grand elders;†
- the sect leader's hall on the central island.

Bridges join the islands. Four rivers run from the lake out through the fields towards the hills.

**The sects' lands.** Round each of these five sects lie its own lands:
- the walled courts within about 285 blocks;
- fields beyond them;
- an edge about 900 to 1,100 blocks out, uneven and never a circle.

About a third of the lands are ringed by rough mountains, two fifths are ringed in part, and the rest open straight onto the world.† Three passes cross each ring, where the roads come in. No town, city or other sect is built inside these lands.

**Fertile fields.** The volcanic soil and the lake's water make these lands the best farmland in the world:
- Ready-made fields fill about four in five of the level chunks in the field belt.† Each field is a chunk of wet farmland with two irrigation channels, a path round it, and one crop (wheat, carrots, potatoes or beetroots) at every stage of growth.
- Grass, flowers and reeds grow thick by the water.
- Crops in these lands grow half as fast again (+50%) as elsewhere.†

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,432 checks, 0 failed. New checks cover the lands, the volcano and its dais over the lava, the courts by rank, the islands and the lake's depth, the mountain ring in whole, in part and none, and no cliff where two cones meet |
| Old worlds | pass: the 13 land files of worlds made with 2.4.23 to 2.4.45 are unchanged; the new land is a second set of files used by new worlds only |
| Client test `lands` | pass: every fire and water sect stands at the heart of its lands, with nothing else sited inside them. Volcano: rim 174 (planned 167), dais 152, lava at 11 of 15 points of the open caldera. Lake: water at 12 of 12 points between the islands, the central island dry at 78. Fields: 7 of 24 chunks sampled 480 blocks out |
| Bench (Crimson Furnace, Blood Moon built in full) | pass: a second draw changes 0 blocks, 0 fluid moves after 300 ticks awake, 0 natural blocks in the ways through the gates, plan audit 0 faults |
| Fable audit (75, 76) | the first audit found the caldera lava leaking at its edge and through caves, and a cliff where two wild cones met. Both are fixed: with the land made and the lava woken for 900 ticks, 0 lava cells have an open side and 0 flow; the land runs on without a step between cones. Fable cleared it for publishing |
| Pacing | not run, no progression change |

## Proposals awaiting your approval (†)

- The volcano clusters (2 to 4 to a cluster, about a third inert) and the sects' volcanoes (half with lava).
- The lake's size (196 blocks across, a little over your 10 chunks so that the islands fit), and the elders on promontories instead of small islands.
- The share of lands with a full mountain ring, a partial ring, or none.
- The field share and the +50% crop growth.
- From 2.4.45: the carriage fares, the array prices, and the finer meals' boosts and prices.
- From 2.4.44, 2.4.43, 2.4.40 and 2.4.37: as listed in those notes.

## Not yet done

- **Small villages on the outskirts.** For now, the game's own villages appear in these lands as they would anywhere. I propose a later release of hamlets that belong to the sect:† farmers, tenant families and suppliers, living on the fields and dealing with the outer disciples. Orthodox sects' hamlets would be orderly and protected; unorthodox sects' would be fearful, tithed and watched.
- Only the fire and water sects have grown to this size. Say if you want every sect's lands this large.
