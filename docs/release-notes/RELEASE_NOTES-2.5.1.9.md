# Myriad Thunder 2.5.1.9 release notes

2026-11-30. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This jar holds two builds. **2.5.1.8** closes the families work of 2.5.1.7: your rulings on its proposals, new ages from simulated play, cultivators who look young until late, ages that move with your clock, and the first batch of the code review. **2.5.1.9** is the first of the 2.5.0 visuals: every sect's disciples, leaders and elders now wear the hand-drawn skins with 3D pieces, the robes you wear are the same drawn robes, Eight Trigrams Hall disciples choose yin or yang, and some disciples have fallen to chores. Items marked † are my choices; following your ruling of 2026-11-29 they stand as approved unless you say otherwise, except where they touch lore or pacing, which I name.

**Your rulings on the 19 † items of 2.5.1.7 (2026-11-29)** are applied below, so those marks are gone.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.9-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.9.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **Everything in this jar reaches older worlds too**, except the envoys at elder level, the court chests and the new youngest ages of nameless families, which come with a new world (see "What older worlds get").

## How to see it in game

1. **The drawn sect skins.** Walk into any sect. Outer, inner and core disciples wear their sect's hand-drawn robe for their rank and sex, each a little different: the shade moves from person to person, some robes are worn (faded elbows, dirt at the hem, a patch, frayed ends), and some are worn in the person's own way (off a shoulder, knotted at the waist, sleeves rucked up, a loose sash, cloth wraps, an over-robe or a travelling cloak). Hair buns, topknots, crowns, hats, hairpins, beards and scabbards stand out from the body in 3D and move with it.
2. **The drawn leaders and elders.** In the sect's main hall, the leader, the first grand elder and two elders are the 76 hand-drawn figures of Group A.
3. **Your own robe.** Join a sect, or ask the registrar for your robe: the robe you wear is the drawn robe of your rank.
4. **Yin or yang.** Join the Eight Trigrams Hall and talk to the registrar: "Wear the yang robe" (white) or "Wear the yin robe" (black). The registrar swaps your robe; it changes nothing but the look. The Hall's men wear yang and its women yin.
5. **Fallen disciples.** During lessons, training or a lecture, look in the beast pens, the outer kitchens or the outer field: about one disciple in twenty works there in a badly kept robe. Talk to one and they tell you how they fell.
6. **Ages that move.** Press K, open the Codex, choose **Families** and open a house you have met. Each person's age is a year older for each year of world time since your world first ran this jar (two years an hour of play, as you age).
7. **Looks by age.** In any estate, cultivators look young until late in their lifespan, while heads of houses and ancestors look their age.
8. **Xuan Chuan and the Inner Court** (a world made with 2.5.1.7 or this jar). In Tianjing's palace, 95 of House Xuan's 119 are at home on a day. The heir Xuan Chuan is either in the Inner Court or at the Eastern Palace estate, standing by the branch head, never both.
9. **The court chests** (new worlds). A Pillar disciple who opens their court's chest finds their Pillar's outer robe, 2 to 5 of the lowest qi crystals and 3 to 8 emeralds.

There are pictures of Thunder, Eight Trigrams and Frost's figures from the front, from behind and close in `screenshots-2.5.1.9/`.

## What 2.5.1.8 adds

### Ages from simulated play
- **New youngest ages by house tier.** The youngest age at each realm now comes from 1,440 simulated players: a tier 6 house's best (one root and a legendary body) reaches Core Formation at 23 and Integration at 79; each lower tier is slower, down to tier 1 at 43 and 171. The rows are in the trees' generator and in the game's checks.
- **Outliers by chance.** About 3 in 100 people are prodigies, much younger than their realm's usual age, and about 5 in 100 are late bloomers, much older. Nobody is guaranteed one, so most houses have none. The trees now hold 8 prodigies and 63 late bloomers. No person, name or link moved.
- **Cultivators look young until late.** The age a person looks is 18 + 62 times the cube of their share of their realm's lifespan, never above their true age. Heads of houses, past heads and ancestors look their age instead (30 + 50 times their share). 884 physical descriptions and 77 paragraphs were retouched to match, and the 151 heads' again.
- **Ages move with your clock.** The family tree page adds a year to every person of the trees for each year of world time since the world first ran 2.5.1.8. Looks do not change with it, and nobody dies of it yet: a shown age stops a year short of the realm's lifespan. The function that would let tree lines shrink exists but is not used.
- **Nameless families** in new worlds' towns are drawn with the new youngest ages too (households generation 5). Their heads follow the same looks rule as everyone else, so that a succession never changes a face.

### Your rulings on 2.5.1.7
- **Older worlds from before 2.5** need no protection (ruling 1). Nothing was removed in this build.
- **Envoys at elder level** (ruling 2). A Charter Court's envoy now stands where its Pillar's own elders do: Nascent Soul, or Spirit Severing one time in four.
- **Court chests** (ruling 3) also hold the Pillar's outer robe, 2 to 5 of the lowest qi crystals and 3 to 8 emeralds, the measure of a family chest, so progression does not move.
- **House Xuan at home** (ruling 5). Xuan's attendants count among the household, and 95 of the 119 (four in five) are at home each day, up from 30.
- **Married-out officers' robes** (ruling 6). Someone of the trees who married into another house wears either their new family's robes or their birth house's, a choice fixed for each person. 20 living people of the trees live in another house's household.
- **Xuan Chuan** (ruling 14) spends each day either in the Inner Court or at the Eastern Palace estate, by chance, never both.
- **The torn lore.** 32 people's paragraphs gained a closing sentence from the torn lore.

### The code review's first batch
- **Statuses after reopening a world (H1).** Bleeding, burning and the like no longer carry over wrongly when you leave a world and open it again in the same session.
- **A damaged world file (H2).** If the mod's world file cannot be read, the game uses the last good copy (a `.bak` kept at every save, written safely to disk first). With no good copy it sets the damaged file aside and never builds sects over what stands.
- **A damaged character (M2).** If your character's data cannot be read it is kept untouched rather than replaced, and you are told once when you join.
- **A True Immortal on the qi path (fixed for all worlds).** In 2.5.1.7 a character who reached True Immortal on the qi path made the server fail to send its view every tick (the qi still needed was infinite). The view now shows no qi needed past True Immortal. Found by the aura thread (2.5.1.13) and brought forward into this jar.
- **Smaller fixes.** A site whose plan failed is no longer asked for again (M1); the server sends at most one full view a tick to a player and only the newest 200 lines of your chronicle (M5); the ground under a large plan is laid in slices instead of in one long tick (M6); spies are caught on a steady clock (M8); the message on your return now says what you gained while away, in order (L14).

## What 2.5.1.9 adds (the drawn sect robes and skins, 2.5.0 item 7)

### One robe set for players and disciples
- **Drawn robes.** The robe you wear (outer, inner, core) is now the drawn robe the disciples wear, made from the drawn Section B skins, for all 19 sects: 57 worn robes and their 32 px pictures.
- **Drawn disciples.** Every outer, inner and core disciple of every sect wears the drawn skin of their sect, rank and sex, in four looks each, with wear more often the lower the rank †, and ways of wearing the robe as above. The old script-made uniforms are gone.
- **3D pieces.** Hair buns, topknots, crowns, hats, hairpins, ribbons, long hair, beards and scabbards stand out from the skin in 3D on sect people and move with the head, body and arms. A piece that would float over an opened robe or under a hood is left off.
- **The drawn leaders and elders.** The 76 hand-drawn figures of Group A are in the game: each sect's leader, its second (the first grand elder) and two elders. A figure goes to the first member of its rank and sex, so a sect whose leader is not of the drawn figure's sex keeps a generated leader †. The other elders keep their generated looks for now.
- **Eight Trigrams Hall, yin or yang.** Men of the Hall wear the yang robe (white) and women the yin robe (black). As a disciple of the Hall you choose at the registrar, and the registrar swaps your robe (look only, no numbers). The wording of the choice and its descriptions is mine † (lore: please read it, it is short).

### Fallen disciples
- About one disciple in twenty † has fallen to the lowest echelon of their rank. They wear their sect's robe, badly kept, eat with the outer disciples, and spend lessons, training and lectures at chores in the outer yards (the beast pens, the kitchens, else the outer field) instead of the training grounds and inner courts.
- Talk to one and they tell you how they fell: 150 different stories †, so no two in a world repeat while they last (lore: these are new small stories, written for this build).
- The people of the trees and anyone with an office never fall.

## What older worlds get, and what they do not

- **Every older world gets:** the drawn skins, robes and 3D pieces on every sect member (sect members of an older world change robe, as the old uniforms are gone); the yin or yang choice; fallen disciples; ages that move (counted from the first load on this jar, which writes one new field, `agesFrom`, into the world file); the looks rule for cultivators' ages; the code review fixes.
- **A world made with 2.5.1.7 also gets** the married-out officers' robes, the Xuan rota of 95 and Xuan Chuan's days. Worlds older than that have no courts, Inner Court or tree households.
- **Only new worlds get** the envoys at elder level (an envoy's realm is fixed when the court is first peopled), the court chests' new stock (a chest is filled when the capital is drawn) and the new youngest ages for nameless families (generation 5, new towns only).
- No town, estate, court or road of an older world is drawn again.

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 23,966 checks, 0 failed (2.5.1.7: 23,811). New: the tree ages, Xuan Chuan's days, fallen disciples |
| Old towns and estates (town prints) | pass: every older set draws as before, 0 changed: 11 prints, plan 17 (15), plan 18 (15 and 22), the plan 18 ground (11), compounds and plain looks 0 failures, the lone family, the 38 estates and four towns of plan 20 (96 values), the courts 0 failures |
| The 2.5.1.7 capital and estates (plan 21 prints) | pass, 20 prints, 0 changed. Prints 16 to 18 (the trees' rosters) were pinned again for the new ages; the land is the same |
| A 2.5.1.3 world and a 2.5.1.6 world | pass: 245 and 287 plans draw as they did, 0 changed; the saved fields' 7 sets the same |
| Old households (roster prints) | pass: the 2.5.1.6 households with every name tag, 5 prints, 0 changed |
| A 2.5.1.6 world run on the new jar | 5,058 of 5,203 people the same in everything; the other 145 differ only in their robe, as intended (59 sect leaders, grand elders and elders now wear a drawn figure, 86 disciples are fallen); roads the same; one new field in the world file (`agesFrom`) and the new `.bak` copy beside it |
| Old worlds' land files | pass: the 13, 16, 18 and 18 files of earlier worlds unchanged |
| Client tests | pass: `charter` (6 envoys, 12 guards, the Inner Court 80 bodies about and 95 of 119 at home, Xuan Chuan in one place), `looks` (every family member with a look, none too alike, the same after a restart, a death and a succession; the 445 people pictures not redrawn are byte for byte as in 2.5.1.6), `familycodex`, `estatepeople` (Murong, households generation 5), and the new `skins` |
| Skins (`MT_TEST=skins`) | all 646 skin names a sect member can be given have their pictures; 644 have a pieces file (22 empty), baked in 98 ms; the drawn figures go to the first leader, grand elder and elders of their sex; 19 of 400 outer disciples fell, all 19 in the fallen look; 22 of the 24 gallery bodies show 3D pieces |
| Pacing | not run: no progression change (the court chests hold what a family chest holds) |

## The Fable audit

Fable audited the 3D pieces layer (the riskiest new code: a new render layer drawn for every sect person). **No must-fix finding.** The posing, the tilt maths, the pivots and the render calls are right, every picture's size matches its file, and the cost is one extra small model a body a frame. Fixed from it:
1. Slim arms hang where the game hangs them (no drawn skin is slim today, so nothing showed it).
2. The pieces are forgotten when you leave a world, so a changed resource pack is read again.
3. A pieces file with no cubes (22 of them) draws nothing instead of an empty model.
4. An invisible glowing person keeps the pieces in their outline, as the game's own slime does.
5. The pieces draw in the body's own pass, so they show through a half-seen ghost as the body does.
6. Whether a skin has slim arms is looked up once, not every frame.

One finding was a question for me: every drawn skin uses the wide body, including the women's. That is as painted (Sonnet checked the pixels of every drawn skin; all have 4 px arms).

## Costs (measured)

- **Pieces:** all 646 skin names a sect member can be given read and baked in 98 ms in all (0.15 ms each), once, on first sight. One small extra model a body a frame.
- **Server tick:** the capital with 80 of House Xuan about: 5.4 to 5.9 ms of CPU a tick, the same as with 5 to 10 people about.
- **The jar** grows from 14.5 MB to 15.4 MB (1,054 new files and 631 replaced, 3.3 MB more before packing).

## Known and left for later

- **Elders past the four drawn figures** keep their generated looks; composed looks for them come later.
- **Family skins** (House Xuan in red, gold and black) and the beards engine come after the 2.5.0 visuals.
- **Tree lines do not shrink yet**: a person of the trees who would outlive their realm's span stops a year short of it.

## Proposals for you (†)

1. **Wear by rank**: worn robes are more common the lower the rank.
2. **A drawn figure of the wrong sex**: a sect whose leader is not of the drawn figure's sex keeps its generated leader.
3. **Lore: the yin and yang wording** at the Eight Trigrams registrar: "The Hall teaches that neither is higher. You may change your robe, not your path." Yang: "White. The bright, outward and rising. Worn by those who walk in the open: warmth, motion, the daylight half of the taiji." Yin: "Black. The still, inward and deep. Worn by those who keep close: patience, shadow, the night half of the taiji."
4. **One disciple in twenty fallen**, at chores in the outer yards.
5. **Lore: the 150 stories of the fallen**, for example "I drew a talisman upside down in front of the hall, and the whole yard laughed for a month."

## Next

2.5.1.10 (every item at 32 px), 2.5.1.11 (the effects framework) and 2.5.1.12 (attack graphics) are built in other threads and come together as the next jar, then 2.5.1.13 to 2.5.1.15 (aura, attack movement, pill effects).
