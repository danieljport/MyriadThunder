# Myriad Thunder 2.4.13 release notes

2026-11-14. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.13 of the v6 plan: **masters and the scripture pavilion** (feature 3 of Daniel's list). It is built on 2.4.12 (life in the sect). Items marked † are proposals that go beyond the plan or change it; they are in this release but wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.13-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.13.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.12 saves load as they were (save version 4). Nothing in this release redraws a built sect or town; the pavilion works in every sect, built before or after.

## What is new

**Masters (Opus)**
- **Masters set a test.** An elder sets a test by the kind of master; a grand elder or the leader asks more. A qi master wants a realm (Qi Building from an elder), a body master a trial pagoda floor (3 from an elder), a Dao master stars of the Laws (1 from an elder), a method master a gift of contribution (10 bouts' worth †), paid on acceptance.
- Each elder takes at most 3 personal disciples. The world keeps the list, so the places hold while disciples are offline. After leaving a master, no elder will take you for seven days.
- **Personal disciples** draw a stipend of contribution every ten days from their master (5 bouts' worth †; speak to your master to collect it), and at any lesson take at least their master's boost: x1.3 for an elder, x1.5 for a grand elder or the leader.

**The scripture pavilion (Opus)**
- Right-click a bookcase, or an empty lectern, on a floor of your sect's library to see the scriptures kept for that rank. (An old plan with a bare `library` zone shows every floor up to your rank.)
- Copy one to a jade slip: it takes reading time on that floor, 1 minute on the ground floor and 1 minute more for each floor up †, and costs the scripture's contribution when the slip is done. Leaving the floor spoils the copy at no cost.
- The core disciples' floor and above also need your master's leave (a master with favour 6 or more †). Elders and above need none.
- A slip is sealed to its sect and rank: anyone else is told why and keeps the slip. Right-click it to learn the method; it becomes your main method, as buying a canon did. The Sect screen no longer sells canons; it says where to copy them.

**The jade slip (Sonnet)**
- New item `myriadthunder:jade_slip` (a pale green jade tablet, slanted, carved with script and tied with a red tassel), with the data component `myriadthunder:technique` (method, sect, minimum rank, copies). Its name is "Jade slip: <method>"; the tooltip gives the sect (or "Any sect") and "For <rank> and above". A blank slip is in the creative tab "Scrolls". No recipe: slips come only from the shelves.

**Fixed**
- Lines with arguments inside arguments (a master's offer tooltip, for one) were garbled; nested arguments are now bracketed and decoded properly.
- The old-world test no longer hangs on the Sword proof: the proof is skipped when `MT_KEEP_OLD_SECTS` is set.

## Gate and checks

| Check | Result |
| --- | --- |
| `./gradlew build coretest pacing physcheck probe` | clean; coretest 1,754 checks, 0 failed (new: masters, pavilion, nested lines); pacing Dual 39.6 h, Cultivator 45.2 h, Martial 43.1 h, as in 2.4.12 |
| Second draw, all 19 sites | 0 blocks changed everywhere; 0 planned plants gone where they cannot live (Opus's whole-gate file) |
| Server audit of the plans | 19 plans: wall gaps 0, roof gaps 0, doors blocked 0, dark cells 0, floors unreached 0, wall openings 0, wrong style 0; asymmetric 0; under-furnished 5, all in the toolkit demos |
| Old worlds | Thunder and Sword of a 2.4.7 world compared cell by cell: 22 cells differ, all the printed `tier=4` of the banner's default property, as before |
| Client tests | gates, assets, world, residence, build, life and the new masters test pass (masters: copy at a ground floor bookcase, slip given, contribution paid; right-click reads it; leaving the floor spoils a copy; a core slip refuses an inner disciple and another sect's slip refuses everyone else; an elder's test, the bond and the world's list, then the seven-day wait after leaving) |

The old-world run still ends at its time limit (it exits 124) after the dumps are written; the comparison above is taken from the dumps.

## Proposals (†)

- † **Master test sizes and stipend:** 10 bouts' worth of contribution for a method master's gift, 5 for the ten-day stipend; the pagoda floor, stars and realm asked as above.
- † **Reading time** of 1 minute on the ground floor and 1 more per floor up, and **favour 6** for the master's leave.
- † **At most three personal disciples per elder**, and the seven-day wait after leaving.

## Known gaps

- A reading desk or dais on each library floor would suit the pavilion; the bookcases and lecterns serve as shelves for now (a later plan generation).
- The clerk and recruiter at the town offices and the recruiters in the Hall of Sects have posts but no talk yet; the first token is given at the token hall.
- The farm ring (S12), arrays at training grounds and plazas are not yet in.

## What 2.4.12 added (for reference)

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

