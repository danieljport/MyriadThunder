# Myriad Thunder 2.4.12 release notes

2026-11-13. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.12 of the v6 plan: **life in the sect** (feature 7 of Daniel's list). The sect now keeps a day: lessons, meals, work, sparring, reading, lectures and bed, with three festivals a year. It is built on 2.4.11. Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.12-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.12.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.11 saves load as they were (save version 4). **Sects already built or sited keep what they were built with**: the lecture hall furniture and the festival posts are drawn only for sects sited from now on (plan generation 5); the sect's day and the festivals work in every sect, using the hall as the lecture room where there is no lecture hall.

## What is new

**The sect's day (Opus)**
- Every member of a sect keeps a day: a lesson at dawn (23000 to 2400), breakfast, work in the morning (the post, for those who keep one; core disciples meditate), a lesson at midday, lunch, the afternoon (sparring in the arena, reading in the library or chores, by id; elders work, farmers farm), the sunset lesson, supper, then an evening of free time or the lecture, and bed from 18000 to 23000. Keepers of a stall, counter or gate stay at work, and sentries stand day and night. Each person has up to 20 seconds of their own slack, so a sect does not move in step.
- Each person keeps their own spot in the zone for what they do: the dining hall for their rank, the training field (or the arena in a body sect), the library floor for their rank, the hall, the shrine.
- **Sleeping.** At night a member walks to the bed paired with their home post and lies down (the pose and place only: nothing is written to the world, and the bed is never marked occupied). They wake if hurt, and at dawn.
- An ordinary disciple's first line says what they are doing: eating, reading, sparring, asleep.

**Lectures**
- Every third day at 14600 (not on a festival), for 75 seconds, an elder (rolled by day) lectures in the main hall: a notice the day before and on the morning, one of 40 topics (qi sects and body sects have their own). A disciple who stays the whole time gets insight and comprehension x1.5 for 20 minutes (†), and one time in five a fragment of the lecturer's method (†). The cultivation screen shows "Lecture: insight x1.5" while it lasts.
- **The lecture hall (new sects).** The grand meeting hall has a lectern on each side of the dais (the lecturer stands behind the left one) and three rows of cushions on the entrance floor between the long tables, in pairs each side of a clear aisle. Picture: `sect-thunder-in-lecturehall.png`. In an older sect the lecturer stands at the hall's post and the pupils gather in the hall.

**Festivals** (three on a 30-day year †)
- **Founding Day (day 5):** meals last twice as long, the sect market is 25% off, and the evening is a feast in the dining halls.
- **Ancestor Rite (day 15):** a bow at the ancestral tablets gives clarity for twice as long, and the sect gathers at the shrine mid-morning.
- **Tournament Day (day 25):** any elder offers one bout a day against the best member of your rank, with five times a bout's contribution as the prize; disciples spar in the arena.
- **Festival decor.** New blocks: `myriadthunder:festival_lantern` (a red paper lantern, hangs from the block above, light 13) and `myriadthunder:festival_banner` (a red and gold hanging banner), in the creative tab "stations". On a festival day, within 64 blocks of a player near a sect (every 5 seconds, loaded chunks only), the sect's banner poles show the festival banner and lantern in place of the plain ones; they are put back the next day. This needs the posts that new sects (plan generation 5) draw at their banner poles; sects sited earlier have no decor. Picture: `v6-festival-decor.png`.

**Fixed**
- **Taiji Sword's second draw** no longer changes 26 blocks: when a fluid is taken at a chunk's edge, flowing water or lava across the edge is woken so it drains. The test bench also lets chunks tick 300 ticks before the second draw. The second draw now changes 0 blocks at all 18 sects (and the two toolkit demos).
- A redraw leaves alone a block that differs from the plan only in open, occupied, powered, triggered, lit or a composter's level, a cauldron the rain has filled, a festival banner or lantern, and a flower or fern that is gone (a plant that could not live where it was planned is counted, and the proof checks that count is 0).

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1688 checks, 0 failed; pacing Dual 39.6 h, Cultivator 45.2 h, Martial 43.1 h, as in 2.4.11 |
| Second draw, all 18 sects, demo and demo_sea | 0 blocks changed everywhere; 0 planned plants gone where they cannot live |
| Server audit of the plans | 19 plans: wall gaps 0, roof gaps 0, doors blocked 0, dark cells 0, floors unreached 0, wall openings 0, wrong style 0; asymmetric 0; under-furnished 5, all in the toolkit demos |
| Old worlds | Thunder and Sword of a 2.4.7 world compared cell by cell: 22 cells differ, all the printed `tier=4` of the banner's default property, as in 2.4.8 to 2.4.11 |
| Client tests | gates, assets, world, residence, build and the new life test pass (life: at an evening lecture 72 of 72 people nearby are in the hall and the player who stayed gets x1.5 for 1,200 s; at night 13 people nearby go to bed, 12 lying down in their own beds; at breakfast 63 of 66 are in a dining hall; on Founding Day 24 banners and 24 lanterns go up and none are left the day after) |

## Proposals (†)

- † **Plan generation 5.** New sects get the lecture hall furniture and the festival posts; sects sited by 2.4.10 or 2.4.11 do not (the day, lectures and festivals still work in them).
- † **Lecture rewards:** x1.5 insight and comprehension for 20 minutes after a whole lecture, and a one in five chance of a fragment of the lecturer's method. Every third day in the evening.
- † **Three festivals on a 30-day year** (days 5, 15 and 25) with the effects above, and 5 times a bout's contribution as the Tournament Day prize.
- † **Elders and above wear the core robe** (from 2.4.11).

## Known gaps

- The clerk and recruiter at the town offices and the recruiters in the Hall of Sects have posts but no talk yet; the first token is given at the token hall.
- The farm ring (S12), arrays at training grounds and plazas are not yet in.
- The 2.4.8 gaps stand: the leader's back gate is drawn in 7 of 18 sects; pylons carry no qi.

## What 2.4.11 added (for reference)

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

