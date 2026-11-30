# Myriad Thunder 2.5.1.7 release notes

2026-11-28. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the fourth families build. The families now come from the family trees: every person in an estate, a named house's compound and the palace is the person of the trees, with their own title, talk line and look, and the Codex gains a page and a tree for each house. Tianjing gains the six Charter Courts on the Avenue of Seats and House Xuan's Inner Court in the palace. Disciples of the six Pillars fight with Imperial Support against the unorthodox sects. Mu and Ren have a trail towards their friend sect's lands, and Wen Yin is now a woman. This build also holds the random start for every life (o-2.5.1.5b), so one jar brings both. Items marked † are my proposals and wait for your approval.

**Every † item of 2.5.1.6 was approved by you on 2026-11-27**, so those marks are gone.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.7-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.7.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **Most of this build comes only in new worlds**: the trees' households, the courts, the Inner Court and the trails need a world made with 2.5.1.7. Imperial Support, the new faces and the Codex family pages also reach older worlds (see "What older worlds get"). To see everything, start a new world.

## How to see it in game

Start a new world. The seed "myriad thunder" is the one the checks used, so the places below are where they will be for you on that seed. `/myriad locate` (operators) lists where every town and estate stands.

1. **Households from the family trees.** Walk into any estate (for example House Murong's, west of Luofeng City) or a named house's compound in a town, and talk to people. Each named person says a line of their own, and office holders wear their title over their name, such as "Tea servant" or "Keeper of the Rod". Members of a nameless family in a town or village say a line that suits their place in the family (head, partner, heir, elder, young, child).
2. **Every family member with their own look.** Look round the same household: each person has their own face, hair, eyes, brows, marks, beard, robe cut, shade, trim, accessory and mark of rank, under their house's robe, and stands a little taller or shorter than their neighbour. A named person looks exactly as their physical description in the Codex says.
3. **The Codex family pages and tree.** After talking to a family member, press K, open the Codex and choose **Families**. The house's page opens with its paragraph and **The family tree**: one generation at a time, with numbered buttons. People you have met show name, age, realm and title; their parents, partners and children you have not met show as "?". Click a person to read their paragraph and "In appearance". Once you have met half of the house's main seat, the page's last line opens.
4. **The six Charter Courts on the Avenue of Seats.** In Tianjing, walk to the cross avenue between the middle ward's side gates; the HUD names it **The Avenue of Seats**. Six walled courts stand on its north side, gates facing the avenue: from the middle outwards, east and west in turn, the Oath Court (Azure Thunder Peak), the Court of Arms (Myriad Sword Pavilion), the Dispensary Court (Crimson Furnace Valley), the Spring House (Verdant Spring Sect), the Quiet Court (Profound Frost Palace) and the Bearers' Yard (Iron Mountain Fist Hall). Each has an envoy before its hall and two guards inside its gate. The envoy greets you by your standing with that Pillar, and tells you the capital's rumours and the Pillar's news. A disciple of that Pillar may sleep in the hall (it becomes the spawn) and open its chest; anyone else is told "This bed is kept for disciples of the Azure Thunder Peak."
5. **Xuan's Inner Court.** In the palace, east of the main way between the terraces and the ministries, stands a walled court with its gate on the west side and three halls: House Xuan's household, 119 people, of whom at most 30 are at home on a day. The Emperor on the throne is now the Emperor of the trees, at Integration. The Inner Court is forbidden ground like the rest of the palace.
6. **Imperial Support.** Join one of the six Pillars (the six sects above). Fight a disciple of an unorthodox sect (Blood Moon Cult, Ten-Thousand Poison Valley, Soul-Reaping Hall, Wandering Wind Brotherhood), for example a Blood Moon raider. The HUD's buffs line shows **Imperial Support 15s**: your blows land 10 % harder (15 % inside a walled town, city or the capital) and theirs land 5 % softer, for 15 seconds from the last blow. Break the law, kill a bystander in a town or strike a foe who is fleeing there, and the support is withdrawn for the rest of the fight.
7. **The Mu and Ren trails.** From the gate of the Mu Harvest Hands' estate (north of the Vajra Body Monastery's lands) a trail of beaten earth, one or two blocks wide, runs to the edge of the monastery's lands. Ren's trail (from the Ren Ash Town Family's estate towards the Phoenix Nirvana Sect) stops at deep water on this seed, about 217 blocks short.
8. **Wen Yin is now a woman.** The head of House Wen is the matriarch Wen Yin (west of Yunlai City on this seed, in the walled lane quarters).

There are pictures of the courts, the Inner Court, a household's looks and the Codex tree in `screenshots-2.5.1.7/`, with a map of the generation 21 palace and middle ward (`capital21-middle-ward-and-palace.png`; a pixel a block, the Inner Court is the yellow frame of three halls on the palace's east side).

## What 2.5.1.7 adds (new worlds)

### Households from the trees

- **The people of the trees.** In a new world 1,674 people of the trees take their places: 1,084 in the 38 estates, 470 in the 60 named houses' compounds in towns and cities, 119 in the Inner Court, and the Emperor. Names, sexes, realms, ages and titles come from the trees. Each household has exactly the number of people its data gives, so the estates and compounds are drawn as before.
- **Titles.** 74 titles from the trees ("Tea servant", "Keeper of the Rod" and so on) stand over the office holders' names. Heads, heirs and stewards keep their tags.
- **A talk line each.** All 2,077 living people of the trees have a line of their own (written for them, at most 140 characters †). Nameless families draw from 48 lines by role.
- **Nameless families are families.** A nameless family in a new world's town or village is a small tree of its own: 4 to 8 living people, a head, often a partner, their children, and sometimes an eldest child's partner and children (your ask). The rules are in the list below †.
- **The trees agree with the families data.** 59 of the 120 named officers took the realm the families data gives them, and five were made older to reach their realm's youngest age †. Their paragraphs were re-touched to match.
- **Six people live away.** Six named officers married out of their house in the trees, so they live away from the seat †: the heirs of Xuan of the Eastern Palace, Xuan of the Jade Seal, the Shangguan Mint-House and the Wen Shop of the Third Moon, House Lei's office holder Lei Xin and House Gong's steward Gong Xue. Their beds go to one more of the house's kin, so the estates are drawn as before.

### Looks

Every family member has a look of their own: skin, hair colour and style, face, eyes, eye colour, brows, a mark, facial hair, build (shown by the drape of the robe), height, robe cut, shade, trim, an accessory and a mark of rank. The robe stays the house's: the friend sect's outer robe with no emblem, the head in the inner uniform, as you ruled in 2.5.1.6. Within a household any two people differ in at least two strong features (such as face, hair style, hair colour or skin), and nobody the game draws shares all of those with anyone else. Named people look as their physical description says; everyone else draws a look by the same rules, and a death, a succession or a new family nearby never changes anyone's face. Height runs from 0.96 to 1.04 of a player's, and children are 0.86; it is drawn only, so doors, beds and seats are as before †.

### The Codex family pages

One page per house, 44 in all, under **Families** in the Codex. The page opens when you talk to anyone of the house; its last line when you have met half of the house's main seat †. The tree fills in as you meet people. Branches are folds inside their house's page. The line of past heads shows once you have met the head †. With "Every section" on, unmet pages show, but their people stay "?" †.

### The Charter Courts and the Inner Court (Tianjing)

- **Six courts** of 48 by 29 blocks on the north side of the Avenue of Seats, each a walled court with one hall, two beds, a counter and a chest (8 bread, 4 cooked mutton, 16 torches †), an envoy at Nascent Soul and two guards at Qi Refining or Qi Building †.
- **The Inner Court** in the palace's east band: a walled court, gate on the west, three halls with 40 beds, House Xuan's 119 people in Thunder robes †, at most 30 at home on a day (the 14 officers always) †.
- **The Emperor** is the trees' Emperor, at Integration, aged 200 †. Who may walk the palace is still set by the palace guards, not by him, so the palace is as open to you as before.
- **Two short streets** on the palace's flanks join lots that could not be reached from the town gates (260 such lots fall to 20), and the fourth row of ministries, which overlapped the treasury and the armoury, is not drawn †.

### Imperial Support (all worlds)

A disciple of one of the six Pillars, at any rank, deals 10 % more and takes 5 % less in a fight with an unorthodox sect's disciple or rival, 15 % more inside a walled town, city or the capital. It lasts 15 seconds from the last blow either way, never stacks, and shows on the HUD's buffs line with the seconds left †. It is withdrawn for the rest of the fight if you commit an offence the sect law records, kill a bystander inside a town, or strike a fleeing foe there, and a blow on a fleeing foe never has it. It is for players only: fights between the game's own people, and between players, are as before †. It reaches old worlds too.

### The Mu and Ren trails

Mu and Ren stand just outside their friend sect's hidden lands with no road (your 2.5.1.6 ruling). Each now has a trail of beaten earth, one or two blocks wide, from its gate to the edge of those lands: no paving, no bridges, nothing built. It fords water one block deep and stops at deeper water; on sand, stone, snow or ice it fades. A trail is not a road: the great roads are drawn exactly as before †.

### Wen Yin

The head of House Wen is now a woman, the matriarch Wen Yin, in the families data and in new worlds (your ask). A world made with 2.5.1.6 keeps its patriarch.

## What older worlds get, and what they do not

**They get:**
- **Imperial Support**, exactly as in a new world.
- **New faces** for family members, under the same robes, stable across restarts and deaths †. Nothing about this is saved; one switch takes it away if you prefer.
- **The Codex family pages**, filling in only for named people the game can match to the trees by name and sex. In a 2.5.1.6 world Wen Yin is a patriarch, so she stays "?", and that world's Emperor (a random name) is not the trees' Emperor, so House Xuan's page stays closed.
- **The fixes** in "Fixed along the way" below.

**They do not get:** the trees' households (titles, talk lines, ages), the Charter Courts and the Avenue of Seats, the Inner Court, the trees' Emperor, the palace streets, the nameless families' trees or the trails. No name tag or talk line of an older world changes: family members say the same words as before. Nothing an older world has drawn moves (checked, see the gate).

## A random start for every life (o-2.5.1.5b)

This was a patch on 2.5.1.6 that answered your comments on the 2.5.1.5 notes; it is in this jar.

- **Every life begins in a town picked by chance.** A new character, and each new life (old age, or an ascended cultivator's choice), is set down in a town or city that keeps sect offices, never the capital, drawn at random from all of the world's. Each life draws again.
- **In front of a fountain or the town hall,** seven blocks out and facing it, chosen by chance. That place becomes the spawn until you have a bed. The world's own spawn does not move, so no site moves.
- **The first life of a new world begins in a town, not a city,** because a city's land takes about 45 seconds to survey and a town's about 10. Every later life may begin in a city.
- **Who is moved:** a first life of at most five minutes' play, with no sect and no bed, within 300 blocks of the spawn, in the overworld; a new life with at most five minutes' play and no sect, bed or no bed, in the overworld. If the place is not built within five minutes of waiting, you stay where you are.
- **A fix on the way:** the chosen town's land is now surveyed before any other's, so the first start takes about 8 seconds, not up to a minute.
- **Its own gate:** 21,765 checks, all prints unchanged, client tests `start`, `travel` and `ui` pass. They pass again in this build's gate.

All four items were approved by you on 2026-11-27, so they carry no marks.

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 23,811 checks, 0 failed (2.5.1.6: 21,765) |
| Old towns and estates (town prints) | pass: every older set draws as before, 0 changed: 11 prints, plan 17 (15), plan 18 (15 and 22), the plan 18 ground (11), compounds and plain looks 0 failures, the lone family as at plan 19, the 38 estates and four towns of plan 20 (96 values) |
| Old households (roster prints) | pass: the 2.5.1.6 households, with every name tag, 5 prints, 0 changed |
| A 2.5.1.3 world and a 2.5.1.6 world | pass: 245 and 287 plans draw as they did, 0 changed; the 2.5.1.6 world has no 2.5.1.7 field, and the saved fields of worlds, places, people and players are the same 7 sets |
| A 2.5.1.6 world run on the new jar | pass: all 5,203 people the same (title, robe, everything saved), roads the same (68 roads, 195,872 blocks, 417 bridges), the world file's fields the same, player files byte for byte the same |
| Old worlds' land files | pass: the 13, 16, 18 and 18 files of earlier worlds unchanged |
| The new capital and estates (plan 21 prints) | pass: 20 values taken and unchanged on two reruns; the small town, town and city at 21 draw exactly as at 20; 31 of the 38 estates draw exactly as in 2.5.1.6 with the trees' households, and the 7 whose households changed (Wen, the four married-out heirs' seats, Lei, Gong) pass every estate check |
| The courts and the Inner Court | pass, 0 failures: each court 1 envoy post, 2 guard posts, 2 beds, 1 chest, its gate reached; the Inner Court 119 posts and 40 beds, all reached; the plan audit 0 faults on the courts' and Inner Court's 9 buildings; the generation 20 capital unchanged |
| Estate drawings | pass: the 7 changed estates at all four gate sides (28 drawings), a bed and a post for each person; the old estates' path unchanged; the town hall at 21, 0 rooms unreached |
| Sect plan audit | pass: 131 plans, every fault 0 |
| Estate siting | pass: 38 of 38 sited, none skipped, in 684 and 710 ms (two runs); the great houses and Xuan lines by a full town or larger 10 of 10 |
| Roads | pass: 30 of 30 estate roads laid; 68 great roads, the same as 2.5.1.6 on the same seed |
| Trails | pass: 2 wanted, 1 laid, 1 stopped at water, 0 given up, 1,021 blocks, 0 against walls, 0 inside a site or on a sect's lands, 5.7 to 5.9 s. On four more seeds every trail was laid or stopped at water, none given up |
| Language files | pass: the new text went in, no person's name changed between British and American English, and the 901 people pictures of 2.5.1.6 are byte for byte the same |
| Bench of the capital | pass: built in 9.7 s against 10.0 s in 2.5.1.6 on the same machine (2.7 % faster; the rule is at most 10 % slower †). Water, fluids, plants and walls all 0. The second-draw proof is not 0 (19 blocks on the capital, 1 on the Eastern Palace), but 2.5.1.6 gives 23 and 1 with the same causes (see Known) |
| Pacing | pass: hours to the end 37.9 (dual), 44.9 (cultivator), 43.4 (martial), first gate about 1 hour, unchanged. The balance bot has no camp-fight mode, so that check was not run † |
| Client tests | pass: `start`, `travel`, `ui`, `estatepeople` (Murong, and Xuan of the Eastern Palace), `charter`, `familycodex`, `looks`, `trails`, `roads`, `damage`, `law`, `relations`, `director`, `assets`, `gates`; after the audit's fixes `trails`, `looks`, `roads`, `forge`, `gear` again. Two needed a second run, explained below |

Some numbers from the client tests:
- **estatepeople:** the Murong household is 70 of 70 people of the trees, 30 at home (the cap), 24 in sight, every one with their tree title.
- **charter:** 6 envoys and 12 guards at their posts in the right robes and titles; a Sword disciple refused the Thunder bed and chest, a Thunder disciple sleeps there; the Inner Court 30 of 119 at home; nobody turned out of the palace.
- **familycodex:** three people met, the tree shows 3 met, 5 past heads and 12 "?", and a click picks the head.
- **looks:** 41 households, 1,340 people, none without a look, no two too alike, the same after a restart, a death, a succession and a new family.
- **damage:** every Imperial Support figure (1.10, 0.95, 1.15, 1.00 where it must not act), the 15 second fade and the HUD line.

Two runs needed a second go, with nothing in the game changed:
- **looks:** the time to make one face was measured by the wall clock while the software graphics shared the machine, and read 256 µs against a 200 µs bound once. The audit asked for it to be measured in the thread's own time, as our rules say; it now reads 51 µs.
- **damage:** the new Blood Moon raider check looked for the raider within 12 blocks up or down, but on the steep land by the spawn the raider can stand 14 to 20 blocks above or below. The check now finds the raider by who it is, not by height.

## The Fable audit

Fable audited the patch before packaging. **No must-fix finding**; five should-fix findings, all five fixed:

1. **Trail reach.** At 600 blocks the trail could be given up in some worlds when an estate stands near a corner of its friend sect's square. The reach is now 1,050 blocks †. On five seeds (ten trails) the farthest edge was 515 blocks away, so 600 would have done there too; 1,050 covers the worst case of the siting.
2. **A trail on its own estate's ground.** A trail that bends back round its own estate could have beaten a path across a corner of the estate. It now lays nothing there after the stretch out of its gate.
3. **A broken looks file.** If a resource pack broke the looks' part pictures, the game would have tried to load them again on every frame. It now tries once a connection.
4. **The looks timing** (above): measured in the thread's own time.
5. **Leaving the server** (older than this build): the code that runs when a player leaves (ending a bout, the forge, Light Streak) ran on the network thread and could clash with the game's tick. It now runs on the game's own thread, before the player is saved.

The audit also answered the questions it was given: no older world's roads can change or gain a trail; every capital change is behind the new generation; the look textures are made and freed on the right thread; the estates' old path is unchanged; no new field is written into an older world's save except your Codex meetings. After the fixes the build, town prints, audit, old world run and the touched client tests were run again: all pass, the same figures as above, with 23,811 checks.

## Fixed along the way

- **Memory made on every blow.** Since 2.4.27 to 2.4.29, every blow a player took made a little memory to be thrown away (Lightning roots and spiritual gear checked a list each time). It is fixed for all worlds, with no change in play.
- **Two stale client tests corrected.** The damage test expected the wrong number when the rolled spirit root held Lightning (the undead's blow is halved on a Lightning root since 2.4.27). The relations test looked for the neutral player being turned back before the guard had finished showing them out (the escort of 2.4.55). Neither was a fault in the game.
- **Leaving the server** (audit item 5 above).

## Costs (measured)

- **People.** 1,674 people of the trees in a new world (estates 1,084, town compounds 470, the Inner Court 119, the Emperor).
- **World file.** On the seed "myriad thunder", the world file after the audit run is 2.06 MB against 1.98 MB in 2.5.1.6: 80 KB more (4 %), with the courts and trails included.
- **Language files.** The British and American files grow from 338 KB to 2.5 MB each: the 2,584 paragraphs, the 2,584 physical descriptions, the 2,077 talk lines and the role lines. The client keeps them in memory (not measured; a few MB).
- **The jar** grows from 13.2 MB to 14.5 MB.
- **The trees data** (573 KB) is read once when the game starts, not while a world is made.
- **Estate siting:** 684 to 710 ms (2.5.1.6: 727 ms). **The capital:** 9.7 s to build, 2.7 % less than 2.5.1.6.
- **Trail search:** once in a world's life, on the road workers: 1.6 s for Mu and 4.2 s for Ren; at most five searches of 1,000 cells for each estate.
- **Looks:** 374 nanoseconds a body a frame; 51 µs to make a new face (thread time), at most two a tick; the part pictures load once in 83 ms. Each face takes 16 KB of video memory, and at most 512 are kept (8 MB).
- **Codex tree:** 0.047 ms a draw.
- **Server tick:** no extra cost could be measured inside a full estate or on the Avenue of Seats.

## Known and left for later

- **The second-draw proof on the bench** is 19 blocks on the capital and 1 on the Eastern Palace: the diorite wall joint of 2.5.1.6's notes, one stone-brick column at the capital's moat, one lava block, and fields that dried or were trampled during the run. 2.5.1.6 gives 23 and 1 with the same causes, so it is older than this build; it waits for its own fix with a Fable audit.
- **Ren's trail stops at water** about 217 blocks short of Phoenix's lands on the seed "myriad thunder".
- **The Codex tree** shows one generation at a time; links across generations show as text under the picked person.
- **Imperial Support's tooltip text** exists but the HUD has no hover to show it yet.
- **A court's refusal** can show twice when you use a chest (once for each hand), and applies to creative players too.
- **The estates** stand where 2.5.1.6 put them; nothing in this build moves them.

## Proposals for you (†)

**The capital**
1. Older worlds get no Charter Courts. The six courts come only with a new world (a court outside an older capital's walls would not be in the capital, would have no road, and could change that world's roads).
2. Which Pillar stands in which court (Thunder and Sword nearest the middle, then Furnace and Verdant, then Frost and Iron Mountain, east before west); the name "The Avenue of Seats"; the envoy at Nascent Soul and the guards at Qi Refining or Qi Building.
3. Each court's two beds and chest are for that Pillar's disciples only, with the refusal line ("This bed is kept for disciples of the Azure Thunder Peak."); the chest holds 8 bread, 4 cooked mutton and 16 torches. Letters to the courts wait for 2.5.1.8.
4. The two short streets on the palace's flanks and the fourth row of ministries left out, in new capitals only.
5. The Inner Court: one court named "The Inner Court" in the palace's east band, 40 beds, Thunder robes (imperial yellow is a question for 2.5.1.8), at most 30 of the 119 at home on a day with the 14 officers always home; the Emperor at Integration and aged 200 in new worlds, with the palace guards (not the Emperor) setting who may walk the palace.

**The households**
6. The six married-out officers live away from their seats (the heirs of Xuan of the Eastern Palace, Xuan of the Jade Seal, the Shangguan Mint-House and the Wen Shop of the Third Moon; Lei Xin of House Lei; Gong Xue of House Gong). If you prefer them at home, it is one rule in the trees' generator.
7. The trees take the families data's realms for the 120 named officers (59 moved) and raise ages to the realm's youngest where needed (five people). The trees' rules: the youngest age at each realm (8, 14, 18, 30, 50, 80, 120 and 180 from Qi Gathering up), a head at least 48, a child at least 18 years younger than the younger parent, a living partner 80 % of the time.
8. Ages do not yet advance with the world's time. The trees are lore, not world data: a later revision may only add people and links, never move or remove one.
9. Talk lines of at most 140 characters; a house's last Codex line at half its main seat met; past heads shown once the head is met; unmet people stay "?" with "Every section" on. In older worlds the pages fill only for named people who match by name and sex, so an older world's Wen Yin and Emperor stay unknown.

**Looks**
10. Families only (sects, townsfolk, envoys and guards keep their skins); older worlds' families get new faces under the same robes (one switch if you prefer not); after a resource reload (F3+T) the part pictures stay as they were until you reconnect; at most 512 faces kept and two made a tick; build shown by the drape of the robe, not by a wider body.

**Imperial Support**
11. The numbers (10 % more dealt, 15 % inside a walled town, city or the capital, 5 % less taken, 15 seconds); players only in this build (no NPC holders, no player against player); the ward is the walled town; the seconds resume after a logout; sparring partners, puppets, visitors and escorts never count as foes; a disciple of an unorthodox sect never holds it; offences, kills and blows on the fleeing withdraw it only during a fight. The balance bot's camp-fight check was not run because no such mode exists.

**The trails**
12. The trail runs from the estate's gate to the edge of its friend sect's lands (the design's great road proved 4.8 and 8.3 km away on this seed); reach 1,050 blocks (600 at the gate, raised after the audit), a search of 1,000 cells, 3 tries round water the search missed; it fords water one block deep and stops at deeper water, as Ren's does about 217 blocks short. It ends one block outside a hidden sect's lands and its last stretch points at the lands' middle, so a player who follows it learns where those lands lie.

**The machinery**
13. A new world is marked as a 2.5.1.7 world by its household generation 4; the capital may build at most 10 % slower than in the build before; the client's bounds are 2 µs a body, 200 µs of thread time a new face and 1 ms a tree draw (measured 374 ns, 51 µs and 0.047 ms).

**Lore**
14. A question, no code: the trees keep the imperial heir Xuan Chuan in the palace, while the note of Xuan of the Eastern Palace says he lives at the Eastern Palace.
15. Dugu Ling (360, Core Formation, a realm whose life is 220 years) and Yin Kai (100, Qi Refining, life 100 years) are alive past their realm's lifespan in the trees.

**New rules from the build**
16. A nameless family's role lines by age: under 16 speaks as a child, under 40 as the young, older as an elder.
17. The looks' part list: 6 skins; 5 hair colours plus silver, grey, white and each colour streaked with grey; 10 women's and 9 men's hair styles plus 4 for children; 5 faces; 6 eye shapes; 5 eye colours; 5 brows; 8 marks; 6 kinds of facial hair; 6 builds plus small; 5 heights plus child; 6 robe cuts plus the inner uniform; 3 shades; 5 trims; 10 accessories for each sex; 6 marks of rank. The age a person looks: 18 + 62 times their age divided by their realm's lifespan, never above their true age. Heights 0.96, 0.98, 1.00, 1.02 and 1.04 of a player's, and 0.86 for a child.
18. The review page of the trees counts years from Tianjing's founding (year 400); this is not in the game.
19. Smaller choices: a disciple of a hidden or old sect is greeted at a court as one with no sect (such a sect shows no colours at a Pillar's gate); the court guard's line and the talk option "Ask about the sects nearby" are my wording.

## Next

2.5.1.8 brings the 41 hamlet branches and the hearth families in villages (they are already in the trees and the Codex), the letters to the courts, and the imperial yellow question.
