# Myriad Thunder 2.4.55 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. This batch (2.4.53 to 2.4.55) has three parts:

- **Towns, cities and the capital** are built at the layout sheet's full size.
- **The way into a sect** begins with having your root read.
- **Sect doors and guards** follow one rule, and that rule never traps anyone.

Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.55-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.55.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were.

- **The towns are for new worlds only.** A world made before 2.4.55 keeps its towns exactly as they were.
- **The way in applies to any life begun from now on, in any world.** A character you already play keeps the old way in: their root is known, and their rerolls stand.
- **The doors' rule applies in every world.** It decides exactly what the sect's array decided before, plus the shut gate described below.

## What is new

### 2.4.53: towns, cities and the capital at full size (new worlds)

- **Every town is now built on the land it stands on**, in wards along a street plan, instead of a flat square:
  - small towns are about 220 by 180, with a palisade and four gates;
  - large towns are about 300 by 310, inside one wall;
  - the three cities are about 600 by 670, with an outer and an inner wall, two markets and a governor's hall;
  - the capital is about 880 by 1,240: three walls nested on one axis (the outer ward, the middle ward and the palace precinct), with a canal, docks, suburbs, hamlets and manors in its fields.†
- **Lots and fields.** Each lot is levelled at its street. Fields are level, with a ditch of water so the farmland stays wet. The town's halls are furnished along their walls.
- **No floods in town.** Where a lot is levelled beside the land's own water or lava, that fluid is turned to stone, and river banks are solid down to the bed.
- The roads now end at the town gate that faces them.
- Pictures of the four kinds are in `sect-layouts/towns-2.4.53/`.

### 2.4.54: the way into a sect (new lives)

- **Your spirit root and your body are fixed when a life begins.** There are no rerolls. You do not know them until they are measured. Places that can measure you:
  - the measuring stone in a sect's liaison hut (in the villages of its lands);
  - a bowl of water, from the watcher of a shuttered village;
  - the recruiter of a sect office in a town (new worlds);
  - an envoy in the capital;
  - the guard at a sect's gate;
  - the sect's examiner.

  Until you are measured, the cultivation screen says "not yet measured" where your root and body would be.
- **The reading is graded for each sect**:
  - poor, fair, good or exceptional, from the number of elements in your root;
  - one grade up for a rare body (and a legendary body always reads exceptional);
  - one up if your root holds the sect's element, and one down if it clashes with it;
  - for a body cultivation sect, a rare body counts once more.†
- **What the grade means:**
  - **Poor.** The examiner sets menial work first: three tasks of about three minutes each in the outer court (carrying water, sweeping the courts, sorting herbs).† Then you take the assessment.
  - **Fair or good.** You take the assessment as before.
  - **Exceptional.** There is no assessment. The sect takes you as an inner disciple, and the elder of your path with the fewest disciples takes you as their own. If no elder has room, you are still an inner disciple, and you ask for a master later.
- **Fail the combat assessment** and you train for ten minutes before you try again.† It is a wait, never a lockout.
- **The sect's carriage.** Once you are measured, the liaison hut and the town recruiter offer it to the sect's gate, free.†
- The Ordinary Body's extra reroll stays only for characters you already play. For new lives the body gives +10% to all experience instead.

### 2.4.55: closed doors and guards

- **One rule decides who may be where in a sect**, from your rank, your path, alliances, tokens and your reading. The sect's array, its doors and the new commands all ask that same rule, and it is worked out fresh every time, so it cannot go stale.
  - **The courts** are as before. Outsiders keep to the outer court. Members go up to their rank. An elder's court admits elders, their own disciples and the summoned.
  - **The main gate is now shut to a stranger whose root has not been read.** The gate guard reads it there and then. If a sect has no living gate guard outside its wall, the gate does not hold anyone back, so nobody is ever left with no one to read them.
- **Shut doors in a sect** (doors, fence gates, the large doors) open only for those who may pass to the far side. They always open for someone on the way out, and closing a door is never refused. A door left open by another player still lets nobody through who may not pass.
- **Never trapped.** If you are somewhere you may no longer be (demoted inside, a token spent, a world loaded inside a closed court, a fall into one), you are never pushed back into it. A guard shows you the way out. If you are still inside after 10 seconds,† you are set down on the nearest open ground: firm footing, outside any closed place, and not on a roof over one. Nothing in this rule ever hurts you, and a fall it interrupts is forgotten.
- **Two commands:**
  - `/myriad unstuck` is for anyone. If the rule does not allow you where you stand, it moves you out at once.
  - `/myriad doors open` (operators) opens every sect door and array to everyone until the server restarts or `/myriad doors shut`.
- **Who is never stopped:** creative and spectator players, an operator of a dedicated server, and anyone a realm above the sect's strongest. The host of a single player world with cheats on is not exempt: use creative or `/myriad doors open`.†
- If the rule ever fails, it fails open: the door or court lets you through, and the server log gets one line.

### Fixes from Fable's audit (80)

Fable read the doors and the way in against the 26.3 sources and found three faults. All three are fixed and tested:

- **A bounce in mid-air.** A member who fell into a court above their rank from above it (off a peak or a roof, or out of a Light Streak) was sent back to the last spot in the air over it, again and again, and the fall built up. Now:
  - a spot to turn back to is kept only where you stand;
  - three turn-backs in a row to the same spot hand you to the guard;
  - every turn-back clears the fall.
- **Set down on a roof.** The failsafe could set someone on a hall's roof ringed by the closed court. It now takes only ground whose whole column is open to you, and it uses firm footing, never a campfire or magma.
- **A sect that could read nobody.** With both gate guards dead, a sect could never read a new character's root. The shut gate now needs a living guard outside the wall.
- **Smaller points:**
  - the first moment after you log in no longer counts as climbing the wall;
  - the carriage sets you down at a guard posted outside the wall.

Fable also confirmed:

- a refused door leaves no ghost door on your screen;
- the operator test is the right one;
- the rule agrees with the sect law and the trials.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,616 checks, 0 failed. New checks cover the readings (a five-element root reads poor, one element of the sect's own reads exceptional, a legendary body always exceptional), the menial work and the retake wait |
| Old worlds | pass: the land files of every published generation are unchanged (13, 16, 18 and 18) |
| Plan audit | pass: 79 plans, 0 faults; 140 large door leaves in 34 sects, none broken |
| Client test `access` (new) | pass. It covers: the rule against every kind of player and every zone of Azure Thunder, inside the wall and out (2,512 cases, 0 wrong); a fault fails open; the emergency and creative; stepping in is turned back; demoted inside is shown out and then moved to open ground; found inside with no way back is moved; `/myriad unstuck`; a fall into a closed court from the air above ends on open ground with no bouncing; a shut door refused from outside, opening for an inner disciple and on the way out, closing always; the gate shut to an unread root, open once read, and open when no guard is left |
| Client test `lands` | pass. The volcano's rim is now read from the land itself, since the fire sects' terraces are cut into the rim and built on |
| Town bench | pass. Every town kind drawn in full: 0 fluid moves, 0 dry cells wet, plan audit 0 in all 13 towns. A second draw changes only trampled farmland and crops (the known flake) and one path where a leaf decayed. The capital's plan takes 0.9 s and 1.9 million blocks |
| Pacing (the way in changes progression) | dual 38.1 h, cultivator 44.1 h, martial 43.6 h (before: 38.2, 45.0, 43.9). The bot is measured on the way in, does the menial work on a poor reading, and joins as inner on an exceptional one. First gate about 1.0 h |
| Fable audit (80) | three faults, all fixed above |

## Proposals awaiting your approval (†)

- The town sizes, as above.
- The readings: the grades, and the bonuses for body, element and body sect.
- Menial work: three tasks of three minutes. The retake wait: ten minutes.
- The free carriage from the liaison hut and the town recruiter.
- The guard's escort: 10 seconds before the failsafe moves you.
- Operators exempt on dedicated servers only.
- From earlier batches, still open: the ten forms' sizes and lanterns, the cave lodgings, the sects' edges and climates, the villages, batch A's form sizes, and 2.4.46's volcano clusters and lake.

## Not yet done

- **The guards themselves do not walk you out.** The guard's words show on your screen, and the failsafe moves you. Guards who lead you by the hand, a gate barred at night or under attack, and the capital's ward gates come later.
- **Changing your root later** waits on the quest pill of a later build.
- Story traps, sneaking in and breaking in wait, as you said.
