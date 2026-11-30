# Myriad Thunder 2.4.45 release notes

2026-11-19. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. **2.4.45 is a polish release on top of 2.4.44: the great gates, faster travel and the dining halls.** Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.45-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.45.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.44 saves load as they were (save version 4). The carriages, the arrays and the new dining tables work in every world. The posts drawn between gate doors and the chamber under the capital's market come with new worlds (plan generation 13); in an older world a post is set between a pair of large doors the first time they are opened.

## What is new

**The great gates and large doors.** A pair of large doors no longer leaves a one-block gap: a stone post now stands between them, in the stone of the wall beside them. The leaves swing as a whole, turning on their hinges in five steps, instead of building one column at a time from the wall to the middle. This holds for every pair of large doors: the main gates, the hall doors and the doors you place yourself.

**Carriages.** Any innkeeper will hire you a carriage to a town, city or the capital you have already found. The fare is 2 emeralds and 1 more for every 250 blocks of road, at most 40.† The carriage sets you down in the destination's market square.

**Teleport arrays, only in the capital.** Each sect keeps an envoy in the capital, standing by its array.
- **The orthodox sects** (Azure Thunder, Crimson Furnace, Myriad Sword, Profound Frost, Verdant Spring, Iron Mountain) have their envoys in the Hall of Sects. The envoy's array sets you down at the sect's gate, once you have found that gate yourself. It costs 2 lowest qi crystals and 1 more for every 1,000 blocks,† and it is free to the sect's own disciples.
- **The unorthodox sects** (Blood Moon, Ten-Thousand Poison, Soul-Reaping, Wandering Wind) keep theirs hidden in a chamber under the market. A drain grate in the market's south-west corner opens onto a ladder, which leads down to a sewer and on into the chamber. The orthodox envoys drop a hint once you know an unorthodox sect. In a capital drawn before this release, the unorthodox envoys keep their alcoves in the hall and take you through quietly.
- **The way back:** a sect's gate keeper sends you back to that sect's envoy in the capital, once you have been to the capital.
- **The hidden sects** keep no array.

**Dining halls.** A table now offers three choices:
- **A plain bowl of rice and greens:** free, at any time. It fills your hunger and gives no boost.
- **The hall's meal:** as before, free once the last has settled (every 20 minutes). It gives +10% to +50% cultivation for 20 minutes, by hall.
- **Three finer meals, bought with contribution:** spirit rice and pickled lotus, beast broth with qi herbs, and a steward's banquet of spirit fish. Each adds +5%, +10% or +15% on top of the hall's meal for 20 minutes. They cost 1, 2 and 4 sect bouts' worth of contribution at your realm.† A finer meal may be eaten while you are still full, as long as it is better than the meal still at work.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,417 checks, 0 failed (the plain bowl, the finer meals and their prices, the carriage and array fares) |
| Client test `travel` | pass: the capital (plan generation 13) has 6 envoys in the Hall of Sects and 4 in the chamber under the market, with the grate, the floor and the air of the chamber in place; a carriage from the capital's inn sets you down in the nearest town; the envoy's array sets you down at Azure Thunder's gate, and its gate keeper sends you back to the envoy; at a dining table the plain bowl fills you, the hall's meal is then refused while full, and a finer meal is taken and paid for |
| Client tests `bigdoors`, `walk`, `story` | pass (the post between doors, and the half-open leaves standing at a slant; the sect's people still walk their routes past the new posts) |
| Plan audit | pass: 17 plans, no faults; 136 large door leaves in 34 sects, none broken |
| Pacing | mean end 38.2 h Dual, 45.0 h Cultivator, 43.9 h Martial (the bot buys the first finer meal at a meal it goes to when it holds twenty times its price). Within the 38 to 46 h baseline. A player who keeps a finer meal going without a break reaches the end about 2 hours sooner (36.0 h Dual, measured with the first finer meal bought at every visit). |
| Fable audit | not asked: no mixins or rendering changed, and the world generation change is a chamber written as the dungeons are (Fable's rule F1) |

## Proposals awaiting your approval (†)

- The carriage fares, the array prices and the free arrays for a sect's own, and the hidden sects keeping no array.
- The finer meals' boosts and prices.
- From 2.4.44: the locks for each story, the pieces' names, the deeds, and a lock not answered being put before you again after 20 seconds.
- From 2.4.43 and 2.4.40: every story art's numbers, and the ending numbers.
- From 2.4.37: the trials' numbers, the rules' ladder, and a hint in one talk in 12.

## Not yet done

- 2.4.46: volcanoes in clusters (about 16 by 16 chunks, some inert) with the fire sects built up them, and the water sects around great lakes, each sect's lands about 1,000 to 1,200 blocks in radius, ringed by rough land like mountains, with fertile fields.

## What 2.4.44 added (for reference)

**The ways in have locks (Opus).** Knowing the way (all three clues) is no longer enough. At the place where the way opens (the grand hall over a dungeon, or the place the story ends) the way first asks a **deed**, or puts a **riddle** in front of you on a screen. Once you have opened it, it stays open to you. The Wanderer's Journal shows what the way asks as soon as you know it.

- **Riddles (13 stories).** Press the pieces in the right order. The journal's inscription gives the first piece and which piece comes right after which, in a shuffled list, so the order has to be worked out. A wrong piece sends you back to the start. Each world draws its own answers from its seed, so every player of a world meets the same lock.
  - Soul-Reaping: the lanterns on the rotating shelf. Myriad Sword: the archive's shelves (the hidden plate). Eight Trigrams: four of the eight trigram levers. Heavenly Cauldron: the order of the brew. Evergreen: the turns of the root maze. Blood Moon: the volunteers' marks on the altar door. Poison Valley: the jars. Tiger-Crane: the two founders' marks. Wandering Wind: the camp's old route markers. Taiji Sword: the tiles of the yin-yang floor. Primordial Star: the mirrors. Vajra Body: the notes of the chant.
  - Iron Mountain's is a **weighing scale**: lay stones (1, 2, 3, 5, 8 and 13) on it until it balances at the inscription's weight; too much tips it back.
- **Deeds (7 stories).** Azure Thunder: hold a lightning rod there in the rain, and the storm answers it. Crimson Furnace: come protected from fire (Fire Resistance; a fire root needs nothing). Profound Frost: bring packed or blue ice in your hand for the ice bridge. Verdant Spring and Abyssal Dragon: come able to breathe under water (Water Breathing or Conduit Power). Phoenix Nirvana: carry a lit torch through the burned hall. Poison Valley also wants a poison potion in your pack to wake its jars.
- († the lock for each story, the pieces' names, the deeds, and a lock not answered being put before you again after 20 seconds.)
