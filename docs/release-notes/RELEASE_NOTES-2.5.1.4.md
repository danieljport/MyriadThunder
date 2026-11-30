# Myriad Thunder 2.5.1.4 release notes (the Anping Town playtest fixes)

2026-11-27. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

**2.5.1.4 was not published as a build of its own.** Its changes are folded into 2.5.1.6 (the families build), which is the jar to install; these are the notes of the Anping Town fixes as they went in, kept here for the record.

This is the Anping Town playtest fix. You sent nine screenshots of a walk through Anping Town (made with 2.5.1.1); I read them as a bug report. This build fixes what they showed: terrain cut into sheer walls and raw earth round the town, blocks floating by the roofs, the town's name shown a quarter of a mile away, the HUD hint line spilling out of its box, and the Town hall, which was one empty barn. Items marked † are my proposals and wait for your approval.

## How it reaches you

Install the build that carries it (2.5.1.6): delete the older `myriad-thunder-*.jar` from your `mods` folder first (two copies of the mod stop the game, duplicate mod id), unzip the new `myriad-thunder-<version>-jar.zip` into `mods`, and keep Fabric API there as before. Full steps are in `SETUP.md`.

Your saves load as they were. **The town changes are for new worlds only**: towns in a world made before this build stay exactly as they were (checked, see the gate). The HUD fix applies everywhere. To see the new Town hall and the gentler banks, start a new world.

## What was wrong, and what is done

### The Town hall was one empty room (new worlds)

You asked why the large hall was so empty and said a town hall needs offices, an envoys' office, a financier, the town lord's office, a reception room, meeting halls and rooms. You were right. The Town hall was one shell 77 blocks long with a single lectern and a lantern in it. No pass ever furnished the inside; the only thing that ran was the general furnishing quota, which put a shelf or a chest against the walls until the building had one "thing" for every twelve floor cells. The hall was built as a building, never as a set of rooms.

Now it is a house of rooms, as a yamen is (a ward town's Town hall; the shell is the same, six rows deeper):

- **Reception hall** at the door: a red runner, two clerks' counters with a clerk's seat behind each, benches for those who wait, notice boards by the door and a brazier either side.
- **Great hall** behind it, where the town meets: a dais with steps, the lord's seat, benches in two blocks, banners along the back and lanterns hung from beams across the roof.
- **The Town Lord's Office** behind the great hall: bookshelves, a desk with the lord's chair and two for callers, a map table and a sitting corner.
- **Two wings, six rooms each**, off a corridor either side of the great hall. West: the Hall of Records, the Financier's Office, the Treasury (a barred vault with a gap in its bars), the Clerks' Hall, the West Meeting Hall and the Petitions Office. East: the Envoys' Office (the banners of the sects whose envoys come), the Guest Rooms (four beds), the Magistrate's Office, the Watch Office (a weapon rack and beds), the East Meeting Hall and the Works Office.
- Every room is its own zone, so the HUD names where you stand ("Town hall: the Financier's Office"). Two guards stand at the door and two on the dais. Every room can be walked to from the door (checked by a walk through the plan: 17 rooms, 0 not reached).

† The rooms, their names and what each holds are my proposal. If you would rather have other offices (a granary clerk, a tax office, a hostel keeper), say so.

### Terrain cut into sheer walls and raw earth (new worlds)

The cause was the bank. A town levels its ground, and the land round it is eased back to its own height over a bank 20 blocks long, whatever the height to climb. A town on a hillside that has to fall 20 blocks therefore ends in a wall of earth and stone about one block across for every block of height. Where the sea reached the bank, the cut also carved air through the water and left a pit with walls of water round it. In fixed places the bank was also cut off at the plan's edge. Now:

- **A bank is as long as the cut needs**: about 2.2 blocks across for each block it climbs or falls, at least 20 and at most 56 †.
- **Where two banks meet** (a gate road and the town wall, say) a column takes the one that bends it most, so a short bank never ends beside a long one that has not finished.
- **A bank never ends in a cliff at the plan's edge**: it is shortened to finish there, and carried on 8 blocks into the margin.
- **No cut into water**: a bank that falls below the sea ends there as a beach (frozen water included); a bank that rises from under water is built up there, so no column is left beside a raised one.
- **Fields keep clear of the whole bank**, not the first 20 blocks, so a field is never left as a ledge in a slope.
- Finer steps: the bank's height is kept in 64ths of its length, not 16ths, so a long gentle slope is not stepped.

Measured on Anping Town (seed "myriad thunder"), the same town drawn as 2.5.1.3 draws it and as this build draws it:

| | 2.5.1.3 | 2.5.1.4 |
|---|---|---|
| Steep faces (3 or more blocks between neighbouring columns where the town changed the ground) | 3,485 | 2,494 |
| Raw dirt and stone faces in the 24 worst 16 by 16 areas | 690 | 532 |
| The worst area (a raw cut by the lake, south-west) | 219 raw faces | gone (the worst now has 31, a garden terrace inside the town) |
| Blocks floating free (see below) | 593 | 150 |
| Town-made drops of 4 or more beyond the land's own | 843 | 831 |

The last line barely moves: most of what is left is inside the town. On a slope each row of lots is levelled at its own street's height, so neighbouring rows can differ by up to six blocks, with a garden terrace and a bank of earth between. That is how the town is laid out, not a scar at its edge, and I left it. † If you want those banks held up with stone-brick retaining walls, say so and I will add them.

### Blocks floating by the roofs (new worlds)

The turned-up corner of a hip roof's eave put its slab one block off the corner block, touching it only at an edge, so it read as floating. It now sits on its block. In Anping Town the blocks floating free fell from 593 to 150. Of those 150, 109 are logs in tree crowns and 24 are slabs on the curved eaves of a few roofs (a slab that touches its neighbour only at an edge counts as floating); I left them.

### "Anping Town" shown far outside the town (new worlds)

The town's label covered the whole 510 by 500 block survey box, so the HUD named the town a quarter of a mile out in the fields and hills. It is now held to the walls and the streets just outside them (24 blocks beyond the walled ground) †. A small town is held to its palisade.

### The HUD hint line spilling out of its box (all worlds)

The panel was a fixed width and its text ran past it. It is now as wide as its widest line (the place name, the realm line, the buffs), the advice wraps to three lines, and nothing is wider than the screen leaves room for. Both the full HUD and the compact HUD.

### The black player model

That is your own skin, so nothing was changed.

## The build numbers

| Build | What |
|---|---|
| 2.5.1.4 | The Anping Town playtest fixes (this file; folded into 2.5.1.6) |
| 2.5.1.5 | The UI build's fixes |
| 2.5.1.6 | The families build, estates first, with the Anping Town fixes in it |

## Gate

- `./gradlew build coretest`: 18,065 checks, 0 failed.
- Old worlds unchanged: the plan 16, 17 and 18 town fingerprints (cells) and a new fingerprint of the ground the plan shapes (levelled heights, eased columns, zones) are all 0 changed against the published 2.5.1.3 tree; the new changes are gated on plan generation 19. The old-world land files (13, 16, 18 and 18 files) are byte for byte as before.
- Town hall walk: 1,485 cells walked from the door, 0 of 17 rooms not reached; client test `townhall` passed (a picture in each room).
- Client tours of Anping Town (the terrain, floating blocks, label reach, pictures) and of the Town hall rooms.
- Review: five independent reviewers (old-world safety, hall, terrain, HUD, label) with a skeptic for each finding; every real finding was fixed.
- **Plan audit (`MT_AUDIT`) not run on this drop**: the test server in this tree stopped at the Minecraft EULA. The 2.5.1.6 gate runs it, and it covers the plan 19 town code.
- Pacing not run, no progression change.

## For you to look at

Start a new world with seed "myriad thunder" and walk to Anping Town: its south gate, the Town hall, and the hills and the lake to the west. Tell me if any bank still looks like a scar.
