# Myriad Thunder for Minecraft: setup guide

Myriad Thunder is now a Minecraft Java Edition mod. You gather Qi, temper each step, brew pills, survive heavenly tribulations, fight region masters and face your heart demon, from Mortal to True Immortal, inside a normal Minecraft world.

| | Version |
| --- | --- |
| Minecraft Java Edition | 26.3 (the latest stable release) |
| Mod loader | Fabric Loader 0.20.1 or newer |
| Fabric API | 0.165.2+26.3 or newer for 26.3 |
| Java | 25 (only needed to build the mod or run a server) |
| Mod file | `myriad-thunder-2.5.1.16.jar`, delivered inside `myriad-thunder-2.5.1.16-jar.zip` |

Why Fabric: it supports 26.3 on the day of release, it is light, and Fabric API gives the mod everything it needs (networking, saved player data, HUD and key bindings) without touching other mods.

## 1. Play in single player

You need a copy of Minecraft Java Edition and the official Minecraft Launcher. The launcher brings its own Java, so you do not need to install Java just to play.

1. Start the Minecraft Launcher once and run version 26.3, so the game files are downloaded. Close the game.
2. Download the Fabric installer from https://fabricmc.net/use/installer/ and run it.
   - Windows: run the `.exe`.
   - macOS and Linux: run the `.jar` (double-click it, or `java -jar fabric-installer.jar`).
3. In the installer, choose the **Client** tab, Minecraft version **26.3**, Loader version **0.20.1** (or the newest shown), and click **Install**.
4. Download **Fabric API** for 26.3 from https://modrinth.com/mod/fabric-api (Versions tab, filter by 26.3).
5. Open your `mods` folder (create it if it is missing):
   - Windows: `%APPDATA%\.minecraft\mods`
   - macOS: `~/Library/Application Support/minecraft/mods`
   - Linux: `~/.minecraft/mods`
6. Unzip `myriad-thunder-2.5.1.16-jar.zip`, then put both jars in the `mods` folder: `fabric-api-…jar` and `myriad-thunder-2.5.1.16.jar`. Take any older `myriad-thunder-*.jar` out of `mods` first: two copies stop the game. The game only loads `.jar` files sitting directly in `mods`, not zips or subfolders.
7. In the launcher, pick the **fabric-loader-26.3** installation and press **Play**.

When you join a world, the cultivation screen opens by itself. Choose your path and begin.

## 2. Run a server for friends

The mod must be on the server **and** on every player's game.

1. Install Java 25 on the server machine (see section 6, step 1) and check it with `java -version`.
2. Download the Fabric **server launcher** for Minecraft 26.3 and Loader 0.20.1 from https://fabricmc.net/use/server/ and put it in an empty folder.
3. Start it once: `java -Xmx4G -jar fabric-server-launch.jar nogui` (use the file name you downloaded). It downloads the server and stops at the EULA.
4. Open `eula.txt`, change `eula=false` to `eula=true`.
5. Put `fabric-api-…jar` and `myriad-thunder-2.5.1.16.jar` (unzipped from `myriad-thunder-2.5.1.16-jar.zip`) into the server's `mods` folder.
6. Start the server again with the same command. Players install the mod as in section 1 and connect.
7. If the server hitches while a sect is being drawn, start it with `java -Xmx4G -XX:+UseZGC -jar fabric-server-launch.jar nogui` (the ZGC collector pauses less than the default).

Progress is saved with each player, in the world save, and carries over through death. Operators have a few extra commands (section 7).

## 3. How to play

| Key | What it does |
| --- | --- |
| K | Cultivation screen (Cultivate, Body, Martial, Laws or Intents, Methods, Alchemy, Sect, Chronicle) |
| G | Channel: press as the white light crosses the gold mark. A Perfect press gives 30 seconds of cultivation at once, a Good one 10 seconds. On the martial path it also tempers your stage. During a tribulation it guards. |
| V | Guard against lightning: press as the closing ring meets the gold ring |
| B | Breath of Heaven: x3 cultivation for 30 seconds, every 2 minutes |
| J | Pressure point strike: a touch on the region you chose in the Martial tab, on a creature or a pressure dummy (6 second cooldown) |
| Z, R, H, Y, N, U | Cast the ability in slot 1, 2, 3, 4, 5 or 6 (set the slots in the Methods tab) |
| Crouch and keep still | Cultivate: qi gathers only while you crouch still or sit on a mat (x2 while you sit) |

All keys can be changed in Options, Controls, Key Binds, under Myriad Thunder.

How the browser game maps onto Minecraft:

- **Qi and steps.** Cultivation is by hand: qi gathers only while you crouch still or sit on a mat (about five times as fast as the old always-on flow, so the pacing is the same). Each step needs a full Qi bar. The step is made solid by gathering past the goal, up to 30% more, and that builds your foundation, core and soul. Tempering no longer counts. Some bodies cultivate by themselves at a share of the meditating rate (Spirit-Sensing Body 25%, Heavenly Dao, Primordial Chaos and Vajra Body 50%). Eating a spirit herb (right-click) gives 5 seconds of cultivation, 15 for a rare herb, less when the herb's tier is below your realm, with a 10 second wait between herbs. While cultivating there is a 0.1% chance every 10 seconds of sudden enlightenment: cultivation x10 for a minute. Hunger: full as a mortal, 75% in Qi Refining, 50% in Qi Building, 25% in Core Formation, none from Nascent Soul.
- **Paths.** Dual (both ladders), Cultivator (Qi only, +30% power) or Martial Artist (the martial ladder only, +30% power). A Dual cultivator can commit to one path later.
- **Power.** Your realm, core, soul, attributes and Laws become real Minecraft strength: more attack damage, health, armour, speed and knockback resistance. The scale is gentle at first and godlike at the top. From Core Formation (or its martial equal) you take no fall damage and you can fly (section 5).
- **Herbs and cores.** Spirit herbs drop from flowers, grass, crops, saplings and leaves. Beast cores drop from hostile mobs. Their tier follows the regions you have opened, which open as you rise.
- **Alchemy.** Craft a **Pill Furnace** (four copper ingots around a furnace, three cobblestone below), stand near it and brew from the Alchemy tab. Pills appear in your bag when they finish, even if you walk away.
- **Breakthroughs.** At the last step of a realm, right-click a Breakthrough Pill of that realm's tier. From Foundation onwards the heavens answer with a **tribulation**: real lightning, a ring that closes on a gold mark, and a vitality bar. A perfect guard takes the least damage. You cannot die in a tribulation; a failed one costs the pill, a quarter of your solidity and ten minutes of injury, and teaches you resistance.
- **Region masters.** Craft a **Heaven-Challenging Altar** (two gold ingots, a lapis lazuli, five stone bricks) and right-click it to call your region's master (sneak to call the one below). You have 45 seconds. Each master is its own creature, modelled and painted from the game's bestiary drawings and boss art: the Twin-Headed Crimson Serpent, Jadewing Roc, Flamecrown Lion, Thunder Qilin, Glacier Kun, Four-Axis Titan, Storm Phoenix, Star-Devouring Toad, Abyssal Devil Lord and Will of Heaven. Each has its own element, abilities, sounds and glowing eyes, and drops the master core that breakthrough pills need. Each failed attempt leaves it 7% weaker.
- **Heart-Demon Duels.** On the martial path, the gates of several realms (and the final ascension) send a dark mirror of you: your own skin, in shadow, with burning eyes, bleeding black ink. Fight it within 90 seconds from the Martial tab. Losing does not kill you.
- **Methods and abilities** are new in 2.1.0 (section 4), and **physiques and pressure points** came with 2.2.0 and **realm jumping, sitting, dining halls and personal masters** with 2.3.0, and **sects on plots with their own layouts** with 2.4.1, and **signature methods and sect treasures** with 2.4.2, and **sect building blocks and new banners** with 2.4.3, and **more looks within a sect** with 2.4.4, and **sect mechanics, rivals and entry tests** with 2.4.5, and the **Blood Essence rework** with 2.4.6, and **the recipe book (a file)** with 2.4.7, and **readable sects (upper floors, big gates, banners, arrays)** with 2.4.8, and **residence tokens, sect offices and the notice board** with 2.4.10, and **life in the sect, masters, relations between sects, the loading animation and sect resources** with 2.4.12 to 2.4.22, and **mountain land, the sect qi network, formations and sects sited by element** with 2.4.21 to 2.4.25, and **world roads, the great bath, traits and large doors** with 2.4.26 to 2.4.28, and **spiritual gear, Light Streak, the forge, Formations II and the full robe** with 2.4.29 to 2.4.31, and **spiritual storage, digging by realm and roadside masters** with 2.4.32 to 2.4.34, and **promotion trials, sect rules and the hidden stories** with 2.4.35 to 2.4.37, and **story endings, dungeons and the first eight story arts** with 2.4.38 to 2.4.40, and **the last eleven story arts** with 2.4.41 to 2.4.43, and **the puzzles of the ways in** with 2.4.44, and **carriages, the capital's arrays, finer meals and gates with a post** with 2.4.45, and **volcano and lake sects in lands of their own** with 2.4.49, and **every sect in a landform of its own, sects under the rock and cave lodgings** with 2.4.52, and **towns at full size, the way into a sect and closed doors** with 2.4.55, and **duties, sect events and effortless flight** with 2.4.58, and **the first polish fixes (the Wandering Wind's way in, peaceful play, hermits for the sectless)** with 2.4.59, and **the rogue's road (renown, scriptures in towns, the wanderer's way)** with 2.4.60, and **each sect's own features made to work (alchemy pavilions, Body Trials, the sword cemetery and the abyss) and the peaceful rest** with 2.4.61, and **family homes in every town, the sects' market towns and the first named houses** with 2.5.1.1, and **simpler screens and the Codex** with 2.5.1.2, and **the established houses in compounds of their own** with 2.5.1.3, and **the Anping Town fixes (a Town hall of rooms, gentler banks round towns)** with 2.5.1.4, and **a new character beginning in a town, with K the only key** with 2.5.1.5, and **the great families' walled estates** with 2.5.1.6, and **households from the family trees with their own looks, the Codex family pages, the Charter Courts, the Inner Court, Imperial Support and the Mu and Ren trails** with 2.5.1.7, and **ages from simulated play that move with your clock, and the code review's first fixes** with 2.5.1.8, and **the drawn sect robes and skins with 3D pieces, yin or yang at the Eight Trigrams Hall, and fallen disciples** with 2.5.1.9, and **every item at 32 px, the effects framework and a picture for every technique** with 2.5.1.10 to 2.5.1.12, and **the cultivation aura, attack movement and pill effects** with 2.5.1.13 to 2.5.1.15, and **a drawn skin for every person of the family trees, beards and adornments on the sect disciples, palms for the Vajra monks and an arrow to the knee** with 2.5.1.16 (sections 4b to 4zw). **Laws and Intents, lifespan, rebirth** all work as in the browser game, from the screen. **Sects are now real places** you travel to and join in person (section 5).
- **Time away** gives nothing, except for the bodies that cultivate by themselves and Frost's Still Mind (qi at 10%, from 2.4.61).

Pacing is calibrated to the same targets as the browser game: about **1 hour** of play to the first major gate (Qi Building, or Second-Rate on the martial path) and about **40 hours** to True Immortal on every path (section 6 shows how to check this).

## 4. What version 2.1 adds: methods, abilities and elements

Version 2.1.0 is the first step of the v6 design. Your 2.0.0 saves load as they were: the old canons become methods, the four old skills become abilities, and nothing is lost.

### Methods

A method is a cultivation art with a grade (Mortal, Yellow, Mystic, Earth, Heaven) and nine layers. Open the **Methods** tab (K) to choose one main method and supporting arts, to see each method's mastery, and to read what it needs. There are 62 methods: the starters, the element methods, the martial and Taiji methods and the canons you already know. You learn more from **method scrolls** (read one by right-clicking), from **method fragments** that region masters drop (fragments of one method add up toward learning it), and by comprehension from the Methods tab.

### Abilities, the ability bar and the six keys

There are 73 abilities: eight Metal, seven of each other element, four Taiji, seven martial, three neutral, plus Palm Strike and Element Art. You start with four ability slots, gain a fifth at Core Formation and a sixth at Nascent Soul (or their martial equals). Put abilities on the bar in the Methods tab and cast them with **Z, R, H, Y, N and U**. A cast spends the **qi reserve** shown on the bar (100 plus 25 per realm, back at 6% a second, twice as fast while you meditate), so casting never costs cultivation progress. Cooldowns sweep over each icon. Mastery grows with use from 1 to 10. If the bar is in your way, it moves to the right edge on narrow windows. **Ability scrolls** teach one ability when you right-click them.

### Elements, statuses and combos

The eight elements (Metal, Wood, Water, Fire, Earth, Lightning, Wind, Ice) each have a rule that shapes your fighting. Nine statuses can land on creatures (Sunder, Entangle, Chill, Burn, Stagger, Paralyse, Gale, Frost and Poison), and the icons of the one you are looking at show on the HUD. Cast an ability of one of the Five Phases and, within 3 seconds, one of the phase it generates, and you set off a **combo** for 40% extra damage: Wood then Fire is Wildfire, Fire then Earth is Magma Seal, Earth then Metal is Iron Mountain, Metal then Water is Mercury Tide, Water then Wood is Spring Rain. A flash on screen announces it. Taiji abilities count as every phase. The Taiji gauge on the HUD shows balance between Yin and Yang, and drifts with the methods you use.

### New items

Ability scrolls, method scrolls and method fragments (five grades, each with its own look), sect talismans, the Blood Essence, Bloodline Awakening and Body Tempering pills, sect treasures and banners, and four stations (pressure dummy, body trial pillar, treasure pedestal, auction block). Treasures, banners and stations are still placeholders in this release. Four chest loot tables (jade slip den, sealed cave abode, inheritance trial, dying elder) hold scrolls and fragments, but nothing rolls them until a later release.

### New look

Every method, ability, status, particle and item texture is drawn in code for this mod (`tools/v6`). Their colours are sampled from the concept art, and none of the concept art itself is in the game.

## 4b. What version 2.2 adds: physiques and the pressure points

Version 2.2.0 is the second step of the v6 design. Old saves load as they were: you keep your cultivation, get the **Ordinary Body** and one free roll for a better one (save version 4).

### Physiques

Everyone has a body, with a rarity: Common 60%, Uncommon 28%, Rare 10%, Legendary 2%. It is rolled together with your spirit root. From 2.4.55 a new life cannot reroll them and does not know them until they are measured (section 4zh); a character begun earlier keeps the Reroll button. Past lives push the Rare and Legendary odds up, to at most double. There are 24 physiques (Ordinary, Iron Bone, Spirit Sensing, Herb Kin, Golden Bone, the six element bodies, Nine Yang, Nine Yin, Innate Sword, Thunder Tempered, Asura Blood, Evergreen Life, Heaven Favoured, Severed Meridians, Chaos, Heavenly Dao, Vajra Body and Twin Path). The Body tab shows yours with its icon and a rarity-coloured frame, its effects and its drawback. Some bodies only fit some paths, and Nine Yang, Nine Yin, Severed Meridians, Heavenly Dao, Vajra Body and Twin Path each carry their own rules; the tab says what they are.

About one Rare or Legendary roll in five comes back **dormant**: you see an Unknown body until Qi Building (or Second-Rate on the martial path), a Bloodline Awakening Pill, or an encounter wakes it.

**Purity** runs from 1 to 5 and adds 25% to a body's good effects per level (never to its drawbacks). Body Tempering Pills raise it (one point each, and half a point more for each grade above Low), and so do martial breakthroughs. Higher grades give better pills.

### The pressure points

The martial path now opens 108 pressure points in 12 regions of nine (six minor and three vital): feet, legs, hips, hands, arms, shoulders, abdomen, back, chest, throat, face and crown. One region opens with each martial realm (the twelfth, the crown, at Shattering the Void). The Martial tab draws the figure: click a region, or its name, to choose it. Points open with martial experience, vital ones at three times the cost. A full region gives its seal bonus, and all 36 vital points together give **Hundred Points Unity**. Press **J** to strike the chosen region of a creature, or of a **pressure dummy**: each region has its own effect (a slow, a stagger, a disarm, a numbing, a blind, a stun on a boss and so on) and the reach is a touch, about four and a half blocks.

### Martial pills and Intents

Martial pills now begin at Third-Rate: Blood-Stirring, Sinew-Forging and Marrow-Cleansing are light and quick to brew; every martial realm after that keeps its own pill, up to the Limitless Pill, and each pill has its own mark. The seven Martial Intents (Taiji, Body, Fist, Palm, Blade, Spear and Sword) take effect in the world as well as on the Intents tab.

### New look

Physique icons (16 and 32 px), the pressure figure with its twelve region masks, the six Inner Force Seas and Martial Souls, the seven Intent roundels, the player aura overlays and the martial pill marks are all drawn in code (`tools/v6`) with colours sampled from the concept art. Treasures, banners and the stations are still placeholders.

## 4c. What version 2.3 adds: realm jumping, sect life and sect uniforms

Version 2.3.0 is the third step of the v6 design. Old saves load as they were (save version 4).

### Fighting above your realm

A foe a realm above you now **presses** you: its blows land harder (15% for each realm of difference, up to 60%), and at two realms above the gulf is too wide for a normal fight (90%, and statuses take no hold). You can resist the pressure with Will, Will-Aura (5% a level, up to four levels), the Laws of Sovereignty and Boundaries, and the Thunder-Tempered and Heavenly Dao bodies, up to 30% in all. The same rule works the other way round: a foe above you shrugs off your statuses about as often as it presses you.

The **altar** now opens a choice when you right-click it: your master, the one a realm below, and, when you stand at your Peak, the one above, with honest odds worked out from the same fighting arithmetic as the game's balance tests. Sneak still calls the one below. A win above your realm gives triple spoils, one Will-Aura, a chronicle entry and a one in ten chance of a Heaven-Defying encounter (a method or purity).

**Blood Essence** now only doubles the damage you deal (it also halved the damage you took by mistake). **Sect talismans** work on right-click: damage x1.25 plus 0.15 per rarity step for 30 seconds, only for the sect named on the talisman, and refused by the Innate Sword Body.

### Sitting, dining halls and masters

Right-click any cultivation mat to **sit** on it: sitting counts as meditating, and the mat's grade counts. Sneak to stand. Each sect has **dining halls**: right-click a dining table to eat a meal that raises cultivation and training by 10, 20, 35 or 50% (outer, inner, core, elders' hall) for 20 minutes, and then wait 20 minutes for the next. Only the sect's own disciples may eat, and only in halls up to their rank. **Personal masters**: speak to an elder, grand elder or the leader and ask to become their personal disciple. Elders take inner disciples and up, grand elders and the leader take core disciples, and the master must stand a realm above you. Each elder teaches in one way (qi, body, Dao, or a method); the Sect tab shows your master and your meal.

### Sect uniforms and the sect art

Sect disciples now look like their rank: outer disciples wear pale cloth, inner disciples the sect colour, core disciples a dark coat with trim and a crest on the back, elders a long coat with a mantle, and leaders bright coats with gold trim and a crown, each with their sect's own motif. The aura overlays are attached to players (they glow while you meditate or in a burst), and the intent roundels show on the Intents tab.

## 4d. What version 2.4.1 adds: sects on plots and the sect layouts

Version 2.4.1 is the first step of 2.4 (the eighteen sects). Old saves load as they were.

Each sect of a new world now stands on its own **plot**: an irregular, levelled piece of land with footpaths between its yards, a wall, and gates. Every sect has its own **layout**: roofs, walls and a plaza paved with its emblem, a landmark in the plaza (the Thunder rods, the Sword Sect's giant sword, the Bagua's eight-sided stage and so on), and a crown on the leader's peak. You can tell sects apart from afar. The Tiger-Crane Dojo keeps its old square. The Wandering Wind Brotherhood has no sect home: it keeps a great camp (from 2.4.2).

In a world you have already played, sects nobody has visited move onto plots; sects that have a chunk built or a player as leader stay as they are, and nothing is built over land the world already saved. The first start of a world takes 5 to 8 seconds to site everything, and the plots appear over the next 10 to 20 seconds. The cloud block (creative tab) is a soft cloud that you walk through.

## 4e. What version 2.4.2 adds: signature methods and sect treasures

Version 2.4.2 adds the data of nineteen sects (the nine new ones are placed in new worlds like the old ten, and the Wind Brotherhood has its great camp).

**Signature methods.** Every sect keeps one method of its own. You learn it free when you join (an older save gets it on the next tick) and only members may practise it. If you leave you keep your layers and may still practise it, but not beyond layer 6. At layer 6 it grants the sect's **signature ability**; layers 3 and 9 grant abilities of the sect's element.

**Sect treasures.** When you become a core disciple (or join straight in as one) you are given your sect's treasure. It works through you: awake while you belong to the sect, dormant when you do not, and a lost item loses nothing. Right-click it to see its state. The Sect tab shows your signature method's layer, your treasure, and any dormant treasures.

## 4f. What version 2.4.3 adds: sect building blocks and banners

Version 2.4.3 gives the sects their own building materials and redraws the banners.

**Sect building blocks.** Each of the eighteen sects now has six blocks of its own, in the creative tab "Sect building": a roof **tile** with its **stairs** and **slab**, **plaster** for walls, a lacquered **pillar** (it can be placed on any axis) and **paving**. The sect layouts use them, so a sect's roofs, walls, pillars and plaza floor have their own colours and patterns rather than vanilla blocks. They are decorative (mined with a pickaxe, or an axe for the pillar) and can be used to build your own sect hall.

**Banners.** The sect banners are twice as big (32 by 64 pixels): a cloth with the sect's seal on a gold-ringed disc, a patterned border, a swallow tail and tassels.

## 4g. What version 2.4.4 adds: more looks within a sect and sect block recipes

Version 2.4.4 makes the people of one sect look less alike.

Each rank of each sect (outer, inner, core and elder, men and women) now comes in **four looks** instead of one: another skin tone, another hair colour or depth, and a little more or less colour in the robe, with the sect's uniform, crest and trim unchanged. A member keeps the same look every time you meet them (it comes from their id). Leaders keep the one look that names them.

**Sect block recipes.** Roof tile, plaster, pillar and paving of every sect are made at a stonecutter (bricks, smooth sandstone, any log, stone bricks; pick the sect from the list). Roof tile stairs and slabs are crafted from the sect's own tiles (the vanilla stair and slab shapes) or cut from a tile at the stonecutter.

## 4h. What version 2.4.5 adds: sect mechanics, rivals and entry tests

Version 2.4.5 gives the nine new sects their rules, makes the sects fight each other, and makes sects hostile to the undead.

**Entry conditions.** Hidden and unorthodox sects ask for something before they take you: the Blood Moon Cult wants 300 kills of foes above your realm; Poison Valley, alchemy level 8; the Soul-Reaping Hall, a Taiji balance of -60 or below; the Wandering Wind, two hours without a sect; the Taiji Sword Palace, three hours held in balance; Phoenix Nirvana, a Fire-only root or the Nine Yang body. Hidden sects stay unseen on the Sect tab until you meet their condition.

**Element affinity and the unorthodox chill.** A sect's method does +15% on a matching element and -10% on an opposed one. Once you have joined an unorthodox sect, open sects pay you only 80% contribution.

**Betrayal.** You can defect straight to your sect's rival (the examiner offers it to rival members): you keep half your contribution and your old sect becomes an enemy.

**Sect mechanics.** Each of the eighteen sects has one mechanic of its own: Storm Charge, Pill Fire, Sword Intent, Still Mind, Spirit Garden, Body Trials, Blood Debt, Poison, Soul Strikes, Roam, Unbroken, Pill Refinement (sneak-use a Pill Furnace), Divination (Sect tab), Long Life, Starfall, Reversal, Rebirth Flame, Dragon Blood. The Sect tab lists every sect's mechanic, signature and entry condition, and your own counters.

**Rivals.** Rival disciples (darker coats with a crimson accent) patrol in groups of 2 to 4 where a member of the rival sect is out on shared ground, weighed every 5 minutes at 30% and at most once in 20 minutes. They hunt members of the sect they came against, run at a quarter of their health and leave after 6 minutes (10 in a sect war). Felling one pays a member of the sect it came against, or of its rival; anyone else who fells a war raider gains 3 reputation with the raided sect.

**Undead.** Sect and camp members, guards and rival disciples attack any undead mob in sight.

## 4i. What version 2.4.6 adds: the Blood Essence rework

Version 2.4.6 reworks the Blood Essence Pill.

**Blood Essence now lasts 60 seconds** (it still doubles the damage you deal, for 5 years of lifespan). It has two survival sources: an **alchemy recipe** from the second region up (2 rare herbs and 3 beast cores of the region's tier, 150 seconds; only a High or Peak grade holds, a Low or Mid result is lost with a message), and **region masters drop one** 12% of the time on a win (three times that chance one realm up).

## 4j. What version 2.4.7 added: the recipe book

Version 2.4.7 changed nothing in the game. It added **RECIPE_BOOK.md**, a list of every recipe so far, to the release: the crafting and stonecutter recipes (stations, qi crystals and vein stones, spirit iron weapons, the 108 sect building blocks with their stairs and slabs) and every alchemy recipe (ingredients by region, grades, 162 pills with ingredients, brew times, base success and effects, including Blood Essence). It is generated from the mod's own data (`./gradlew recipedump` then `python3 tools/recipe_book.py <root> RECIPE_BOOK.md`), so it matches the game.

## 4k. What version 2.4.8 adds: sects you can read

New sects (the ones not yet built when you update) are drawn with plan generation 3; built sects keep their shape.

- **Buildings.** Vein rooms, the leader's hall, core courtyards, dining halls and elder peaks have two or three floors with a stair at the back, balconies, lights, beds, desks and shelves on every floor. Roofs are sealed; every way in has a clear 3 by 3 approach.
- **Gates.** The main gate is 25 wide, with two 14 high towers and an 11 wide opening, and a road outside it. Gates between courts are 15 wide and arched. The core gate has a two-storey tower, and the leader's court has a back gate in the sects where the wall allows one.
- **Banners tell the court.** Grey outer court, blue inner, gold core, red residences, longer pennants for higher courts. Poles with banners line the main way and footpaths about every 12 blocks, hang on gate towers (a great silver banner on the main gate), the walls, and the doors of dormitories and dining halls. A stele at each side of every gate shows the court.
- **The trail.** The main way is inlaid down its middle in the stone of the sect's emblem.
- **Spirit arrays and pylons.** Arrays in every court in the court's colour (formation core, six crystals, four corner pillars); wall pylons (a pillar with a crystal, no qi) along the outer wall.

## 4l. What version 2.4.9 adds: sects at work

New sects (the ones not yet built when you update) are drawn with plan generation 3; built sects keep their shape.

- **Farms.** Paddies of wheat and carrots in rows with water channels, a scarecrow, lamps; the small plots add a well and a tool shed.
- **Training ground and arena.** A trainer's dais with a stair, rows of mats marked by lines of the sect's stone, and a teaching area at the arena's far end.
- **Market.** Stalls down both sides of a paved aisle with a well, in the outer court, open to guests.
- **Trial court and guidance.** The first lot after the main gate is a trial court (proving ring and examination hall). Ask the gate guard "Where is the trial?" for a lit path; the HUD shows the court you are in, and a title appears when you cross into one.

## 4m. What version 2.4.10 adds: residence tokens and sect offices

New sects and towns (the ones not yet built when you update) are drawn with plan generation 4; built ones keep their shape.

- **Residence token.** Join a sect, then visit the **token hall** (outer court, after the trial court) and ask the registrar for your token. It names your bed (a bunk, an inner-dormitory bed, a core house later), its needle points to it, and holding it sets your respawn point there. After a promotion the token is out of date: take it back to the registrar to exchange it. Leaving the sect takes it.
- **Sect office.** Each city has two or three offices of sects that recruit there, with a notice board. The Hall of Sects in the capital has an alcove for every sect that is not hidden.
- **Notice board.** It is in the creative tab "stations" (no recipe); right-click to read the day's notice.
- **Market and vault.** The sect market asks for qi crystals (any grade, change in Lowest crystals; 8 Lowest make a Low); the vault's goods shelf takes contribution.

## 4n. What version 2.4.11 adds: uniforms, building rules, lessons and by-hand cultivation

- **Uniform.** The registrar gives a sect robe with your residence token: outer, inner or core (elders and above wear the core robe). It is worn in the chest slot, gives no protection, and is swapped when you exchange your token and taken back when you leave the sect. In the creative tab "Myriad Thunder: Sect Uniforms".
- **Building in a sect.** Below elder you cannot build or break anywhere in your sect, except an inner disciple in their own room and a core disciple in their own house (the core courtyard they claimed). Elders may build anywhere except a building's structure (walls, roofs, floors, frames, doors and windows). Grand elders, sect leaders and ancestors may change anything. Furniture is never structure.
- **Lessons.** Three a day (sunrise, midday, sunset) at the training ground, for 60 or 120 seconds: a trainer (an inner disciple 40%, a core disciple 30%, an elder 20%, a grand elder or the leader 10%) teaches, and standing on the field or arena gives cultivation x1.1, x1.2, x1.3 or x1.5.
- **Farmers.** An outer disciple works at each farm post.
- **Cultivation by hand:** see "Qi and steps" and the key table near the top of this file.

## 4o. What version 2.4.12 adds: life in the sect

New sects (the ones not yet built when you update) are drawn with plan generation 5; built ones keep their shape.

- **The sect's day.** Disciples keep a day: lessons at dawn, midday and sunset, meals, work, sparring or reading in the afternoon, an evening of free time or a lecture, and bed at night. Speak to one to hear what they are doing.
- **Lectures.** Every third day in the evening an elder lectures in the grand meeting hall (new sects have a lectern and cushions for it). Stay the whole lecture for insight x1.5 for 20 minutes, and sometimes a fragment of the lecturer's method.
- **Festivals.** Founding Day (day 5 of 30): meals last twice as long and the sect market is 25% off. Ancestor Rite (day 15): bowing at the tablets gives double clarity. Tournament Day (day 25): an elder offers a bout a day for contribution. On a festival day the banner poles show red festival banners and lanterns.

## 4p. What version 2.4.13 adds: masters and the scripture pavilion

- **Masters.** Ask an elder to take you as a personal disciple (speak to them): a qi master wants a realm, a body master a trial pagoda floor, a Dao master stars of the Laws, a method master a gift of contribution. An elder keeps at most three; after leaving one, no elder takes you for seven days. Your master pays a stipend of contribution every ten days (speak to them to collect) and your lessons give at least their boost (x1.3 an elder, x1.5 a grand elder or the leader).
- **Scripture pavilion.** Right-click a bookcase or an empty lectern on a library floor to list that rank's scriptures, and pick one to copy to a **jade slip**. Stay on the floor while you read (1 minute on the ground floor, 1 more per floor up); leaving spoils the copy. The core floor and above also need your master's leave. Right-click the slip to learn the method. A slip works only for its own sect and rank.
- **Jade slip.** `myriadthunder:jade_slip`, component `myriadthunder:technique`. `/give @s myriadthunder:jade_slip` makes a blank one (it does nothing).

## 4q. What version 2.4.13.1 adds: the loading animation

Version 2.4.13.1 changes nothing in the rules or the world. It gives the game its own loading picture, drawn live at the size of your window (the art is 3840 by 2160, so it stays sharp on a 4K screen).

- **The scene.** The thunder peak at night above a sea of cloud, seen from a stone platform between two pines. Lightning strikes the peak as the screen opens and again every so often, smaller bolts and sheet lightning play in the clouds, mist drifts in three layers, leaves and motes of qi cross the picture, and the view pushes in slowly. A cultivator sits on the platform, breathing gold light, and the title **Myriad Thunder** fades in above.
- **Where it shows.** While a world loads (with the progress bar, the percentage and a line of advice that changes every six seconds), while the game starts and when resource packs reload (bar only), and, without the figure and the title, behind the title screen and the menus in place of the turning panorama. A portal's loading screen is left as it was.
- **Settings.** The first start writes `config/myriadthunder-loading.json` in the game folder. Change it in a text editor and restart the game:

| Setting | Values | Meaning |
| --- | --- | --- |
| `startup` | `true`, `false` | The animation while the game starts and reloads resources (false: the usual logo) |
| `world` | `true`, `false` | The animation while a world loads or saves |
| `menus` | `true`, `false` | The scene behind the title screen and the menus (false: the usual panorama) |
| `tips` | `true`, `false` | The line of advice under the bar |
| `quality` | `auto`, `full`, `half` | `auto` uses the full 4K art on a screen taller than 1200 pixels and half size below that; the full art takes about 160 MB of video memory, half size about 40 MB |
| `figure` | `random`, `male`, `female`, `none` | Who sits on the platform |

The animation is on the client only: a server needs nothing, and a player without it can still join.

## 4r. What version 2.4.14 adds: relations between sects

New towns and cities (the ones not yet built when you update) have tournament grounds (plan generation 6); built ones keep their streets.

- **Standing.** Every pair of sects has a standing from -100 to 100: allied (60 and up), friendly (20), neutral, rival (below -20), enemy (below -60). The Cultivation screen lists your sect's standing with every sect that is not neutral to it, any war first. Sworn rivals start at -50, orthodox against unorthodox at -30, two sects of one kind at +25, hidden sects at 0, and it drifts back toward the start by 1 a day.
- **Allies** may walk each other's outer courts and use the market. Anyone else the array stops at the gate, as before.
- **Wars.** Two enemies may go to war for 3 to 5 days. Members hear of it, the Director's raiders come from the enemy, and war banners (black 戰 on dark red) hang on the sect's festival poles. A war ends in a truce: the side that lost more raiders pays two crystal lines to the winner, and truce banners (blue 和 on white) hang that day and the next. The mission board offers "Fight in the war": defeat 5 of their raiders.
- **Spies.** Now and then a spy of a rival or enemy sect walks your sect in your own robe. Question disciples; a spy draws when unmasked, and catching one pays contribution. A **spy mission** from the board takes you in disguise (a robe of their sect, with the tooltip "Worn, you pass for a disciple of the ...") into their outer court and to their library's ground floor and home; near one of their elders the disguise may fail, which costs a fine and standing.
- **The grand tournament.** Every 15 days (day 7 of each fifteen, never on a festival) at the towns with tournament grounds. Speak to the judge to enter: three bouts against disciples of other sects, each a little harder. A win pays contribution and raises your sect's standing with the sect you beat; the champion takes 8 qi crystals and a treasure weapon.
- **Tournament grounds** (new towns): a fenced ring of sand with stands of two steps on the long sides and a judge's table by the gate, on the lot nearest the market square.
- **New blocks:** `war_banner` and `truce_banner` (creative tab "Stations"), `myriadthunder:disguise` (a component on the robe item).

## 4s. What version 2.4.15 adds: sect resources

New sects (the ones not yet built when you update) have spirit herb fields, a trough and straw in the beast pens and a vein heart in the vein rooms (plan generation 7); built sects keep their gardens, pens and rooms, and the resources below work for every sect.

- **Stores.** Every game day a sect's herb fields and gardens, beast pens and spirit vein add to its stores: spirit herbs, rare herbs, beast cores and crystals. The output depends on how big they are, on the farmers, herb keeper and beast keepers being alive, on the season and on the vein's health. The stores hold three weeks at most; a new sect starts with one week. The Cultivation screen shows the season, the vein's health and each store with its daily output.
- **Seasons.** The 30-day year has spring (8 days), summer (7), autumn (8) and winter (7). Herbs grow at x1.0, x1.2, x1.4 and x0.4.
- **The vault's goods shelf** sells herbs, rare herbs, cores and low and medium crystals from the stores. Mats, baths, formation cores and the weapon keep their weekly stock.
- **The spirit vein** has a health. While it is damaged the vein gives less qi (40% at worst), the vein rooms' bonus falls and fewer crystals are made. It mends 5% a day by itself, but not the day after a raid. The vein heart block in the vein rooms glows dimmer as it weakens.
- **Raids.** In a war, a skirmish that is not driven off in its five minutes strikes the vein (-20%) and tramples half a day's herbs. Every member hears of it.
- **Missions** at the board: Tend the fields (right-click 12 ripe crops), Feed the beasts (feed 5 beasts spirit herbs or wheat) and Mend the spirit vein (sit 60 s in the vein rooms; only while the vein is damaged).
- **New blocks:** `spirit_herb` (a crop, four stages, drops nothing; ripe herbs are cut back by right-click) and `vein_heart` (health 0 to 3, light 4, 8, 11, 14; structure: only the leader and grand elder may break it). Creative tab "Stations" holds the vein heart.
- **Client test:** `MT_TEST=resources` (stores, shelf, tending, feeding, raids, the vein heart dimming, the missions).

## 4t. What version 2.4.16 adds: tournaments and wars

Every world has one **Peak of Gathered Heavens** (plan generation 8). A new world has it from the start; an older world has one sited the first time it is started with 2.4.16, on land that has not been generated yet. The peak is on no map: find it as described below. `/myriad locate` (for operators) lists it with the other places.

- **Tournaments.** The sect tournament every 10 days in the sect's arena (ask an elder): three bouts against the sect's own disciples of your rank, contribution for each win and a vault token for the champion. The town tournament every 5 days at each town with grounds (enter with the judge): three bouts against other sects' disciples, qi crystals, a blessing of +5% on the champion's vein for 7 days, and a sealed invitation to the peak. The grand tournament every 15 days on the peak: six bouts against the strongest disciples of every sect, crystals, a weapon and a blessing of +20% for 15 days.
- **Finding the peak.** Win a town tournament and read the invitation (it names the peak and the way to it), walk within 64 blocks of the mountain, or listen to townsfolk, guards and disciples (one talk in ten drops a hint; an elder is exact). Once you have found it you may fight on it without an invitation. It stands 1,800 to 9,000 blocks from spawn and at least 400 from any other place; a stair winds up it to the ring.
- **The blessing.** A champion's sect draws more of its vein's qi while the blessing lasts; the vein heart burns gold and the Sect screen shows the days left. Blessings do not stack: the larger one holds.
- **Wars.** A sect that wins two border wars (wars at the camps) against the same enemy has the upper hand, and its next war is a siege: once a day the raiders come to the besieged sect's own gate when a member is near. A siege raid that gets through strikes the vein and tramples the herbs; raids on the camps no longer do. The count fades by one every 30 days without a war.
- **A mark of promise.** A grand champion with no sect may join any sect without its entry test, once; one in a sect may ask an elder to be raised one rank (never to elder).
- **New:** item `invitation` (creative tab "Scrolls"); the vein heart's `blessed` state (gold, light 15); NPC skins `judge_m` and `judge_f`.
- **Client test:** `MT_TEST=resources` and `MT_TEST=relations` cover sieges, the blessing, the three tournaments and the peak; `MT_BENCH=peak` runs the second-draw proof on the peak alone.

## 4u. What version 2.4.17 adds: the mission board

Each sect now has a **mission board**, read from any elder's talk or the sect's notice board. No world generation changed, so old worlds load as they were.

- **A new board every day.** 6 to 10 postings each dawn, the same for everyone that day. A posting taken is gone for the day. Some are for any disciple, some for inner disciples and above (pay ×1.5) or core disciples and above (pay ×2.2). Each has a time limit (the end of today, or of tomorrow for a journey); one not done in time, or given up (on the board or with Give up on the Sect tab), costs half its pay.
- **Kinds.** Hunt, herbs, cores, pills, tend the fields and feed the beasts (as before, now posted), and new: **escort a merchant** to the nearest town (raiders of the sect's foe or rival fall on them once on the road), **carry a letter** to an allied, else friendly, else neutral sect and hand it to an elder, the gate guard, the registrar or the examiner there, **hunt a named beast** 60 to 260 blocks beyond the sect's grounds, **guard** the herb fields after dusk (beasts come in waves of three until six are driven off) and **gather in the beast garden** (right-click the sect's creatures, once a minute each).
- **Tasks from masters and elders.** Your master gives a run of three tasks, one after another, each paid and reported to them, the last with favour and qi crystals. Any other elder gives an inner disciple or above one task a day for favour with that elder, and a run of three once that favour reaches 10.
- **The screen.** The postings are pinned as notes on a wooden board (plain for any disciple, a blue ribbon for inner, gold for core); hover a note for its full text.
- **New:** item `sealed_letter` (creative tab "Scrolls"), textures `gui/mission_board` and `gui/mission_note_0` to `_2`.
- **Client test:** `MT_TEST=missions` covers the board, a given-up posting, a letter delivered, an escort through an ambush, a named beast, the night watch, the beast garden, a posting run out and the master's and elders' tasks.
- **Spying** into a rival or enemy sect pays twice as much as before (60 before the realm's scaling), more than any posting.

## 4v. What versions 2.4.18 to 2.4.20 and 2.4.22 add: long walks, materials, the lecture pavilion and wide veins

Version 2.4.21 (rivers) is not in this release. Plan generation 9 changes only the sects of **new worlds** (and sects not yet built); built sects are never changed.

- **Long walks (2.4.18).** People who walk a long way now go in legs and no longer snap across the map; they are put back only when stuck in a wall, below the world, or stuck for 30 seconds where no player sees them. Listeners sit on lecture cushions, one to a cushion.
- **Sect guide.** Shift and right-click with the residence token opens the sect guide: the places by rank and what each rank asks.
- **Wanderer's Journal** (item `wanderers_journal`, tab "Scrolls"; crafted from a book, a compass and string, and given with the first token). It lists the sects, towns, families and the peak you know, lights the way to one, and shows its bearing in the off-hand.
- **Materials (2.4.19).** **Jade** (jade ore and deepslate jade ore, about as rich as redstone, between Y -48 and 48, commonest near Y 0; 1 to 2 jade, more with Fortune) and **cold iron** (cold iron ore and deepslate cold iron ore, rarer than iron, below Y 0; smelt or blast to cold iron ingots) are found in new chunks only. **Meteorite steel ingot** has no source yet. **Gold-essence copper** (copper, gold ingot and a spirit herb) and **spirit steel** (cold iron, meteorite steel and a medium qi crystal) are crafted. Jade makes **jade tiles** (4 from 4 jade), the **jade pillar** and the **jade formation core** (light 7, with a low qi crystal). Each material holds qi for the later item qi bars: vanilla 4 to 10, cold iron 60, jade 150, meteorite steel 180, gold-essence copper 120, spirit steel 500, cotton 30, silk 90, jade silk 300 (†).
- **Cloth.** **Cotton** (9 string), **silk cloth** (4 cotton), **jade silk** (4 silk cloth and 4 jade). The **cotton bush** grows from **cotton seeds** (3% from grass) and gives string and seeds. **Cotton, silk and jade silk robes** (4 cloth each) are chest armour of leather, chain and iron strength (3, 5, 6) and carry no sect.
- **Lecture pavilion and sect quarters (2.4.20, new sects).** A lecture pavilion with a **lecture podium** and **incense burner** (new blocks, tab "Stations") and jade pillars and a formation core; meeting-hall seats in tiers; the sect leader teaches in the hall every third lecture day (†); four barracks of bunk beds for outer disciples; walled inner quarters; jade tile floors round the mats and jade pillars at elder palaces and the leader's hall. The sect chests of the alchemy, library, forge and armoury rooms stock themselves once when first opened (old sects too; no block changes).
- **Wide veins (2.4.22).** Qi veins reach much farther (radius 256 to 512, smooth falloff), and a Low vein lies near spawn. **Qi-depleted land** has no veins, a slower reserve and normal hunger; the HUD shows a red line there. New sects are not sited on it. The same spot gives about 15% less qi per field point than before; the pacing is recalibrated so the hours stay the same.
- **Client tests:** `MT_TEST=walk` and `MT_TEST=materials` (jade and cold iron are generated, the drops, the recipes, the robes' armour, the qi component).
- († Opus's numbers, which wait for your approval.)

## 4w. What versions 2.4.21 and 2.4.23 to 2.4.25 add: streams, mountains, the qi network and formations

The new land, streams, docks and elemental siting come with **new worlds** only; a world made before 2.4.23 keeps the game's own terrain. The qi network and the formations work in every world.

- **Streams and docks (2.4.21, new sects).** A still stream runs through each sect's outer court between two ponds, with bridges where it crosses a path, in the sect's own water style. A sect whose gate faces open water gets a paved road, a spruce dock and two boats; the token's guide shows the way to the docks.
- **Mountains (2.4.23, new worlds).** Mountain ranges and valleys over large areas (about 15% of the land at 110 or higher), with rare volcanoes (a still lava pool in each crater), old landslides of scree and boulders, and waterfalls from cliff springs. Volcanoes stand only in the wild or in a fire sect's grounds.
- **The sect qi network (2.4.24).** The spirit arrays relay the sect vein's qi to its courts; breaking an array's core or taking its crystals cuts the qi of the courts behind it until it is mended. Court qi is never below 1.5 times the land's own in the outer court, 2 times in the inner and core courts and 5 times in the vein rooms, and rises towards the heart. The pacing is recalibrated so the hours stay 38 to 46.
- **Formations I (2.4.25).** Four array cores (tab "Formations"): **Barrier**, **Killing**, **Healing** and **Sealing Array**. Set 4 to 8 qi crystals within three blocks to wake a core (reach 8); ring it with array inlay (light grey, blue, yellow or red concrete) five blocks out and a block lower for a full array (reach 16, half as strong again). Right-click a core for its state; the owner of a barrier lets people in, binds **formation tokens**, lets their sect pass and turns the barrier. Four **paper talismans** do the same once from the hand (a ward, a thrown strike, healing, a seal).
- **Sects sited by element (2.4.25, new worlds).** Wind, lightning and ice sects stand high; earth sects in bowls; wood sects in valleys; water sects by lakes; fire sects may hold a volcano.
- **Client tests:** `MT_TEST=walk` (now also the stream, the qi network and docks) and `MT_TEST=formations`.

## 4x. What versions 2.4.26 to 2.4.28 add: roads, the great bath, traits and large doors

Roads come to worlds with the new land (made with 2.4.23 or later) and never cut through land you have lived in. The large doors in sect halls and gates come with sects not yet built. Everything else works in every world.

- **World roads and bridges (2.4.26).** Three-wide roads join the open sects, the capital and the cities, from gate to gate, with spruce bridges over rivers and lakes. They are laid as you come near. A road never climbs more than a block per block: slabs on single rises, stone steps on steep ones.
- **Baths (2.4.26).** A herbal bath works if you keep still beside it; no crouching. **The great bath:** a pool of still water of 9 to 100 blocks with a **herb infuser** at its waterline or rim, charged with herbs, trains 1.5 times as much (†).
- **Traits (2.4.27).** Your root's elements and your path change your body: fire does not burn a fire root; ice freezes water underfoot and slows foes; earth resists knockback and digs faster; wind falls slowly and flies faster; lightning strikes the undead and spirits twice as hard; wood heals in sunlight and quickens crops; the martial body resists knockback; the demonic path sees in the dark and drinks life, and orthodox guards are wary of it. Breath lasts longer with each realm and is not needed from Nascent Soul; food is not needed from Core Formation, nor sleep from Nascent Soul (†).
- **Large doors (2.4.28).** Tall (1 by 3) and grand (2 by 4) doors in dark oak, spruce, cherry and red lacquer, craftable (tab "Sect building"). Set two side by side for a double door that opens as one. Colossal gate leaves (5 by 7, red lacquer, bronze, stone) cannot be broken and swing open slowly; new sects hang them in their main gates.
- **Client tests:** `MT_TEST=roads`, `bath`, `traits`, `bigdoors` and `doors`.
- († Opus's numbers, which wait for your approval.)

## 4y. What versions 2.4.29 to 2.4.31 add: spiritual gear, Light Streak, the forge and the full robe

Everything here works in every world.

- **The equipment page (2.4.29).** A Gear tab in the cultivation screen (K). Four spiritual armour slots, two rings, a pendant, a belt clasp, a soul artifact slot, a charging slot and a look slot. 21 pieces in cold iron, meteorite steel, spirit steel and jade (tab "Spiritual gear"). Each piece holds qi and works only while it has some: armour turns part of a blow, rings fill your ability reserve faster, pendants shorten harmful effects, belt clasps add hearts. Meditate to charge them. Sect robes hold qi too. A blue bar on an item shows its qi.
- **Light Streak (2.4.29).** From Nascent Soul, choose a Wanderer's Journal place or type coordinates in the Cultivate or Gear tab, and your body crosses the land as light: twice your flight speed at Nascent Soul, eight times at True Immortal, for half the qi. Start under open sky; crouch to stop. 64 to 30,000 blocks, overworld only.
- **The forge (2.4.30).** Use a spirit forge: pump the bellows (B), strike (Space) five times as the mark crosses the gold, then quench. Reforge a weapon up a grade, temper a weapon or piece for purity, forge gear from metal, or set a beast core in a socket. Purity 70 to 120 scales damage, durability or qi; 105 and 115 open sockets.
- **Formations II (2.4.30).** Thermal, tribulation and sacrifice arrays; cores near each other strengthen each other, and a core's focus trades reach for strength.
- **The full robe (2.4.31).** Sect robes hang to the ankle. Put a robe in the look slot to wear its look over the robe you wear; your sect and rank stay those of the worn robe.
- **Client tests:** `MT_TEST=gear`, `forge` and `robe`.

## 4z. What versions 2.4.32 to 2.4.34 add: spiritual storage, digging by realm and roadside masters

- **Spiritual storage (2.4.32, every world).** Wear a qiankun pouch (27 places), spatial ring (54) or sumeru ring (108) in the Gear tab's storage slot, then press O or right-click it. What you store is bound to you, not to the pouch, and stays with you when you die. A martial body carries 9 places of its own.
- **Encounters answer a click (2.4.32, every world).** Right-click a hidden encounter to claim it: crystals, a method, an ability scroll, a jump, or a guardian bout for a finer method. A claimed scene stays as a spent ruin.
- **Digging by realm (2.4.33, every world).** Your body digs faster as it rises: x1.6 at Core Formation, x2 at Nascent Soul, x16 at True Immortal. The Body tab shows your speed.
- **Roadside masters (2.4.34, unvisited land).** Twelve hermitages and three inheritance graves stand 150 to 400 blocks out from towns and sects. From Qi Building, win a hermit's test bout and come back each day for one fragment of a method a rank above your sect rank (the Heaven canon one lesson every third day). A grave gives each cultivator a lost method's fragment and half an hour of insight, once.
- **Client tests:** `MT_TEST=storage`, `mining`, `roadside` and `director`.

## 4za. What versions 2.4.35 to 2.4.37 add: promotion trials, sect rules and the hidden stories

Everything here works in every world.

- **Promotion trials (2.4.35).** Each rank is won in the arena: three pagoda phantoms in a row for inner disciple, a duel for core disciple, a trial by heavenly lightning for elder (step out of the sparks before each bolt falls), the sect leader's own test for grand elder. Disciples gather to watch. A failed trial waits three days (†).
- **Sect rules (2.4.36).** Ask any elder of your sect about the rules. Seen offences (striking a fellow disciple, theft from another's room or a court above your rank, trespass, killing) climb a ladder: a fine, the punishment cliff, the loss of your rank, expulsion and a 30-day ban. Ten quiet days forgive one offence; an elder hears an atonement (†).
- **Hidden stories (2.4.37).** Every sect keeps one. Talk with its people until a hint slips, then find three clues by asking the right person or standing in the right place (some only at night). The Wanderer's Journal keeps a page for each story under "Stories". The ways in open in a later version.
- **Client tests:** `MT_TEST=trials`, `law` and `story`.
- († Opus's numbers, which wait for your approval.)

## 4zb. What versions 2.4.38 to 2.4.40 add: story endings, dungeons and story arts

The endings and the arts work in every world; the dungeons are built only under sects drawn in new land.

- **Story endings (2.4.38).** With all three clues, go where the story ends. A guardian, then the keeper of the secret, then a choice: the light way (standing +25) or the dark way (keep the secret and its power). The first ending in a world is the one it remembers.
- **Dungeons (2.4.38).** In eight new sects (Soul-Reaping, Crimson Furnace, Heavenly Cauldron, Eight Trigrams, Iron Mountain, Profound Frost, Abyssal Dragon, Taiji Sword) stand in the grand hall once you know the way: a hatch opens in the floor and a ladder leads down to the guard hall and the sanctum. It shuts when nobody who knows the way is near.
- **Story arts (2.4.39, 2.4.40).** Each ending teaches its art: a lost art either way, a forbidden art or a relic only by the dark way. A forbidden art seen by its sect's people brings a three-day hunt. Eight are in: Soul Devour, Ten-Thousand Blades Return, Unchained Tribulation (needs the Storm Core), Magma Heart, Fate Reversal, Mountain-Swallowing Body, Root-Harvest Pill Method, Heartwood Graft. Each has its price.
- **Client tests:** `MT_TEST=dungeon`, `story` and `arts`.
- († Opus's numbers, which wait for your approval.)

## 4zc. What versions 2.4.41 to 2.4.43 add: the last eleven story arts

Every story now teaches its art, in every world. Each has a price; the numbers are in the release notes (†).

- **Wave 3 (2.4.41):** Absolute Zero Heart (Profound Frost: freeze a foe, then feel nothing and talk goes cold), Spring's Embrace (Verdant Spring: a great healing that takes one of your arts for ten minutes), Crimson Eclipse (Blood Moon, forbidden: harder blows that drink, a blood debt on your health, and orthodox sects hunt you if they see), King Gu Pact (Poison Valley, needs the King Gu Vessel: poison all around you, and in you).
- **Wave 4 (2.4.42):** Tiger-Crane Unity and Wuji Extreme (huge blows that throw your Taiji balance, with a risk of qi deviation), Rootless Wind (swift and hard to hit, but no bed holds you), Star Devouring (everything ready at once, then night falls on you).
- **Wave 5 (2.4.43):** Wrathful Vajra Form (a golden body, then collapse), Nirvana Rebirth (rise once from death, for years and a scar), Dragon's Wrath (needs the Relic of the Dragon King: a great blow all around, then madness).
- **Client test:** `MT_TEST=arts`.

## 4zd. What version 2.4.44 adds: the ways in, and a guide to the stories

**A short guide to the hidden stories (2.4.37 to 2.4.44).**
1. **Hear a hint.** Talk with a sect's members: now and then someone lets something slip, and the story gets a page in your Wanderer's Journal.
2. **Find the three clues.** Each is told by the right person or found by standing in the right place, some only at night. The journal page keeps what you have found.
3. **Open the way.** With the third clue you know where the way opens (the grand hall over a dungeon, or the place the story ends). It asks a deed (for example a lightning rod held in the rain, or a lit torch through a burned hall) or a riddle on a screen, pieces pressed in order or stones on a scale. The journal shows what it asks; work the order out from the inscription.
4. **Face the keeper.** In a dungeon a guardian waits first. Lose and you may try again after half a minute.
5. **Choose.** The light way raises your standing with the sect; the dark way keeps the secret. Either way you take a cache and a night's insight, and learn the story's art: a lost art either way, a forbidden art or a relic only by the dark way. The first ending in a world is the one it remembers.

- **Client tests:** `MT_TEST=story` (the levers and the storm seal), `dungeon`, `arts`.

## 4ze. What version 2.4.45 adds: carriages, the capital's arrays and finer meals

- **Carriages.** Talk to any innkeeper to hire a carriage to a town, city or the capital you have already found. You pay in emeralds, by the distance (2, plus 1 for every 250 blocks, at most 40).
- **The sects' arrays, in the capital.** Each sect's envoy in the capital takes you to the sect's gate, once you have found that gate (2 lowest qi crystals, plus 1 for every 1,000 blocks; free to the sect's own). The orthodox envoys stand in the Hall of Sects. The unorthodox envoys stand below the market: look for the drain grate in the market's south-west corner. A sect's gate keeper sends you back to the capital. The hidden sects keep no array.
- **Dining tables.** A plain bowl, free at any time, fills you. The hall's meal is free once every 20 minutes. Three finer meals, bought with contribution, add +5%, +10% or +15% on top of it.
- **Large doors.** A stone post stands between a pair of doors, and the leaves swing round on their hinges.
- **Client test:** `MT_TEST=travel`.

## 4zf. What version 2.4.49 adds: volcano and lake sects (new worlds only)

- **Volcanoes in clusters.** Volcanoes stand in clusters of 2 to 4, with thousands of blocks between clusters. Some are inert; the rest hold a lava lake in their caldera.
- **The fire sects** (Crimson Furnace, Heavenly Cauldron, Phoenix Nirvana) are built up a volcano of their own by rank: the outer sect at the foot, the inner and core sects up the slope, the elders on the rim's peaks and the sect leader on a dais in the caldera.
- **The water sects** (Blood Moon, Abyssal Dragon) are built round a lake: the outer sect on the land, the inner sect on the shore and on piers, the core sect on a ring of islands, the elders on promontories and the sect leader on the central island.
- **Their lands** reach about 1,000 blocks out: fields, rivers, and a rough edge, sometimes a ring of mountains. Crops there grow half as fast again.
- Worlds made before 2.4.49 keep their land as it was.
- **Client test:** `MT_TEST=lands`.

## 4zg. What version 2.4.52 adds: sect landforms, sects under the rock, cave lodgings (new worlds only)

- **Every sect has lands of its own** with villages on its outskirts (from 2.4.47 and 2.4.48), and every main sect is built into a landform from the layout sheet: a peak, a mesa, a ravine, a plateau, a saddle, a quarry pit, a glacial cirque (2.4.49), a stepped tomb, a valley, a bowl, a ridge, a crater, a basin of eight hills and a tableland (2.4.50 and 2.4.51).
- **Sects under the rock.** Soul-Reaping's courts lie in catacombs under its tomb, deeper by rank. Poison's cells are cut into its valley walls, the Star Palace's into its ridge, and Vajra's into its crater rim. Blood Moon's whole sect lies in a cavern round its lake, with a skylight over the leader's island and a gorge in from the south. The Abyssal Dragon's northern halls are cut into a sea cliff.
- **Cave lodgings.** Small rooms with a door, windows, a mat and a chest are cut into the steps of Heavenly Cauldron's and Phoenix Nirvana's volcanoes. Evergreen's elders live in hollow trees.
- **Under the rock** soul lanterns stand every 6 blocks (lanterns every 8 in Blood Moon's hall), and every cave and spring round the rooms is stone, so no water comes in.
- Worlds made before 2.4.52 keep their land as it was. A world made with 2.4.47 to 2.4.49 keeps that batch's sects.
- **Client test:** `MT_TEST=lands`.

## 4zh. What version 2.4.55 adds: towns at full size, the way into a sect, closed doors

- **Towns, cities and the capital (new worlds only)** are built in wards on the land they stand on, at the layout sheet's size:
  - small towns of about 220 by 180;
  - large towns of about 300 by 310;
  - cities of about 600 by 670, with two walls;
  - the capital, about 880 by 1,240, with three walls on one axis, a canal, docks and manors in its fields.

  Each sect office in a town has a recruiter.
- **The way into a sect (new lives).** Your spirit root and body are fixed at birth, with no rerolls, and unknown until measured. Any of these can measure you:
  - a liaison hut's measuring stone;
  - a shuttered village's watcher;
  - a town recruiter;
  - a capital envoy;
  - a sect's gate guard;
  - its examiner.

  The reading for each sect is poor, fair, good or exceptional:
  - **Poor:** three tasks of menial work in the outer court, then the assessment.
  - **Fair or good:** the assessment.
  - **Exceptional:** you join as an inner disciple under an elder.

  The liaison hut and the recruiter offer the sect's carriage to its gate, free. A failed combat assessment waits ten minutes.
- **Closed doors and guards.** One rule decides who may be where in a sect. The main gate is shut to a stranger whose root is unread, and the gate guard reads it. Shut doors open only for those who may pass, and always for someone on the way out. If you are somewhere you may no longer be, a guard shows you out, and after 10 seconds you are set down on open ground. Nothing in the rule ever hurts you.
- **Commands:** `/myriad unstuck` (anyone) and `/myriad doors open` or `shut` (operators).
- **Client test:** `MT_TEST=access`.

## 4zi. What version 2.4.58 adds: duties, sect events and effortless flight

- **Duties (2.4.56).** An outer or inner disciple keeps a duty by turns: the morning chores (in a dining hall, the pens or by a farmer in the fields, from about half past nine to half past eleven) or the night watch (by a gate guard's post, from midnight to about half past two), with a day of rest one day in three. A minute of it pays 3 contribution once a day; missing it costs nothing. About one in six of the sect's own disciples keeps the gates each night.
- **Sect events (2.4.57).** About one day in five, while you are in your sect's grounds:
  - a **beast tide** at dusk: three waves at the main gate from outside the wall, the last led by a great beast (none on peaceful);
  - a **rival sect's spy** by night near the library, who fights when found;
  - a **visiting elder** from midday in the plaza, who gives each disciple a word of guidance once (faster insight for 20 minutes).

  Each beast, the held gate and the taken spy pay contribution. An event with none of the sect's players there for a minute passes by.
- **Effortless flight (2.4.58).** From Heavenly Being (or its martial equal) flying costs nothing and needs nothing in hand. The Light Streak still costs.
- **Command:** `/myriad event tide`, `spy` or `visitor` (operators) begins one now where you stand.
- **Client tests:** `MT_TEST=duty`, `MT_TEST=events`.

## 4zj. What version 2.4.59 fixes: the first polish runs

- **The Wandering Wind Brotherhood.** Its great camp's captain now measures you, sets the test, takes you in and hears you ask for promotion, as a sect's examiner and elders do. Captains of other camps point you to the great camp.
- **Peaceful.** Any beast of 8 health or more counts toward the altar masters' rest, so master cores and breakthrough pills can still be had. No hunting task is given; one already held is set aside at no cost.
- **Hermits.** A hermit counts a sectless disciple's realm as their rank, and never takes in someone it has nothing to teach.
- **Strangers who have not begun.** A player who never pressed Begin is kept out of a sect's grounds like any stranger, and shown out of anywhere closed. A guard with no open ground nearby walks you to the main gate.
- **The Myriad Sword Pavilion.** A martial artist there is ranked by martial realm, as in a body sect.
- **Client test:** `MT_TEST=run` plays a run-through of every sect and three lives outside any sect (`MT_RUN` picks sect ids or `vanilla`, `rogue`, `reclusive`; `MT_PEACEFUL=1` plays on peaceful). Its report is `build/run/clientGameTest/run-report.md`.

## 4zk. What version 2.4.60 adds: the rogue's road

- **Renown.** A cultivator of no sect earns renown wherever a disciple would earn contribution. It is kept if you later join a sect.
- **Scriptures in towns.** Any town merchant sells the common canons to a cultivator of no sect for renown ("Ask after scriptures"), up to the rank your realm would hold.
- **The wanderer's way.** A cultivator of no sect gathers qi as a disciple of the rank their realm would hold.
- **Balance check:** `./gradlew roguecheck` reports the hours to the end for a cultivator who never joins a sect.

## 4zl. What version 2.4.61 fixes: each sect's own features, and peaceful play

- **Brewing in the sect.** The furnaces of your sect's alchemy pavilion serve as Pill Furnaces for brewing and for the Heavenly Cauldron's Pill Refinement.
- **Body Trials (Iron Mountain Fist Hall).** Ask the trial keeper or an elder to "Stand a Body Trial in the arena", once an hour: break a trial puppet of your own strength within 60 seconds to raise your physique's purity.
- **The sword cemetery and the sealed abyss.** Use one of the cemetery's great iron blades (with three floors of the pagoda cleared) to be chosen by a blade, and a soul lantern or chain of the abyss to reinforce or break the seal.
- **Still Mind (Profound Frost Palace).** While you are away your qi gathers at 10%, and your methods and insight grow at 35%.
- **Peaceful.** The masters also rest with time on peaceful: each two minutes of play counts as one foe toward the ten they need, and the altar says how long is left.
- **Checks:** `./gradlew peacefulcheck` reports the hours to the end with no hostile creatures. For the client run, `MT_FEATURES=0` skips each sect's features and `MT_CLIMB=0` skips the climb; `MT_PEACEFUL=1` plays on peaceful.

## 4zm. What version 2.5.1.1 adds: family homes in every town, market towns and named houses (new worlds only)

- **Every town has family homes.** Towns and small towns now hold walled family compounds as the cities and the capital do: up to 4 in a small town, 8 in a town, 14 in a city and 16 in the capital.
- **Market towns.** Seventeen sects keep a market town just outside their lands (every sect but the Vajra Monastery and the Phoenix Sect): Leixia below Azure Thunder Peak, Jianmen by the Sword Pavilion, Caishi, the quarry town of Iron Mountain, Hehu by the Tiger-Crane Dojo, Danshi, the pill market of the Furnace Valley, Qingquan below Verdant Spring, Hanhu by the Frost Palace, Gukou on the Poison Valley road, Yinlu on the funeral road of Soul-Reaping Hall, Yuehu outside Blood Moon's lake lands, Tuoling, the Wandering Wind's caravan town, and Longtan, Jiuding, Taolin, Guanxing, Baita and Liangyi by the hidden sects. Where one of the world's towns already stands near a sect, that town is its market town instead. A market town keeps its sect's office first, where that sect keeps offices in towns.
- **Named houses.** Sixty of the empire's houses and their branches live in these towns, each where its story puts it, under its own name: walk into the yard and its name shows, and its head tells you whose house it is. Their compounds fly the house's colour at the gate. Nameless families still live beside them, and in a new world they never share a named house's surname.
- **Old worlds** keep their towns and families exactly as they were. The market towns and named houses come with a new world.

## 4zn. What version 2.5.1.2 adds: simpler screens and the Codex

A new life used to meet the whole game on the first screen. From this version the game opens onto three things only, a notebook that writes down what you meet, and screens that grow as you do. Items marked † are proposals that wait for approval.

- **The Codex.** A notebook the game keeps for you, in six categories: first steps, your body and root, arts and laws, crafts and gear, the world, sects and people. Each entry has a page for each stage you reach with it: heard of, seen, met, understood. The game writes the page when you meet the subject, from what you have done and not from a script. A dot marks what is new or has grown, and opening an entry clears its dot. Every entry you meet holds one optional line of your own (200 characters, up to 64 entries †), and there is a free journal page. It is a section of the K screen; from 2.5.1.5 it has no key of its own (K is the only default key), and you can give it one under Options, Controls, Key Binds, Myriad Thunder.
- **The K screen grows with you.** A new life lists Cultivate, Codex and Options. Body appears when you have points to spend or are measured, Alchemy when the pill advice first comes up, Methods, Laws, Sect, Gear and the Chronicle as their subject does, and Martial at once on the martial path. A section is shown no later than the first line of advice that names it, it never goes away (the Martial section is not listed once a Dual commits to the Cultivator path), and a section the game opens itself (a talk, an item) is shown from then on. Nothing is hidden by rule: under Options, **Every section** (†) lists them all. On a wide window the sections are a list down the left; on a narrow one they are rows of tabs.
- **Pages with folds.** Techniques, life, the world's numbers, the ladder of realms, the sects you know of and the rest sit under headings you open and close (kept while the game runs). The first thing on a page is what you do now.
- **A compact HUD (†).** The corner panel shows the realm, the qi bar with its numbers inside it, and only what matters now: the circulation bar while a charge is ready, buffs while you have them, qi density when it is out of the ordinary, and the advice line in the first hour and a half or when something waits on you (points to spend, a breakthrough, a mission to hand in, a rank to ask for). The Taiji bar shows only once Taiji matters. Under Options, **HUD detail** brings back the full panel. F1 hides both.
- **Notices (†).** A short line under the HUD panel when a Codex entry is new or has grown, or a section appears. Several at once make one line. Turn them off under Options.
- **The first minutes.** The creation page is shorter, with the path buttons in view, and it points at the Codex. A welcome entry waits on the Cultivate page. The Codex and the options are on the K screen even before you choose a path.
- **Saves and worlds.** Your saves load as they were and worlds are unchanged. A life you already have meets its Codex the first time you play: it fills in from what you have done (your sect, your realm, your gear), and the sections you have already earned all appear at once.
- **Checks:** `MT_TEST=ui` runs the client tour of the new screens (creation page, notices, the section list, a Codex entry with a typed line that survives a save, the options, a narrow window). Screenshots are written at 1280 by 720, 854 by 480 and 480 by 270.

## 4zo. What version 2.5.1.3 adds: the established houses at home (new worlds only)

- **Compounds of their own.** The eleven established houses that live in towns (Hu, Fu, Du, Kong, Bao, Rong, Sheng, Ding, Tan, Yin and Yang) each have a walled compound of 56 by 56 blocks: a gate with the house's banners, a spirit screen, a main hall with the head's chair, an ancestral hall with the altar, two wings of bedrooms, a kitchen, a store and a court with a well. Each house has one thing of its own from its story, such as the Fu dispensary's counter windows, the Rong court of 24 lanterns with one unlit, or the Bao arch that lacks its keystone. The Hu gate faces the Tiger-Crane Dojo's office across the street; Yin and Yang share a street in Liangyi Town, Yin's roof dark and Yang's white. In a small town the compound stands on the inn's old ground, and the inn moves.
- **Whole households.** An established house has the 10 to 16 people its story gives it, each with a bed and a place in the compound; a branch has five or eight.
- **Every sect's look.** A family home wears the look of the sect the family is friendliest with, for all 19 sects.
- **Roads and market towns.** Roads keep off the hidden sects' lands, and a market town is never put nearer another sect's lands than its own, nor mostly in water.
- **Old worlds** keep their towns and families exactly as they were. The compounds come with a new world.

## 4zp. What version 2.5.1.4 adds: the Anping Town playtest fixes (new worlds, and the HUD for all)

- **A real Town hall.** A ward town's Town hall is a house of rooms, not one empty hall: a reception hall at the door with two clerks' counters, the great hall behind it (a dais, the lord's seat, benches, banners), the Town Lord's Office behind that, and two wings off a corridor either side with six rooms each. West: the Hall of Records, the Financier's Office, the Treasury, the Clerks' Hall, the West Meeting Hall and the Petitions Office. East: the Envoys' Office, the Guest Rooms, the Magistrate's Office, the Watch Office, the East Meeting Hall and the Works Office. Every room is its own zone, so the HUD names it.
- **Gentler banks.** The land round a town is eased back to its own height over as long a bank as the cut needs (about 2.2 blocks across for each block of height, 20 at least, 56 at most), so a town on a hillside no longer ends in a wall of earth and stone. Where two banks meet the one that bends the column most wins; a bank never ends in a cliff at the plan's edge; a bank never cuts into water (it ends as a beach) and one that rises from under water is built up there; fields keep clear of the whole bank.
- **No floating roof corners.** The turned-up corner of a hip roof's eave sits on its block.
- **The town's name on the HUD** is held to the walls and the streets just outside them (24 blocks), not the whole survey box.
- **The HUD** (all worlds): the panel is as wide as its widest line and the advice wraps to three lines.
- **Old worlds** keep their towns exactly as they were. These changes come with a new world.
- **Checks:** `MT_TEST=townhall` walks the new rooms and takes a picture in each; `MT_TEST=townedge` draws a whole town, counts the town-made cliffs and floating blocks, checks how far the label reaches and takes pictures of the worst places; `./gradlew townhall` checks that every room can be walked to from the door.

## 4zq. What version 2.5.1.5 adds: a new character begins in a town, and K is the only key

- **Every life begins in a town, picked by chance.** When you join with no life begun, and each time a new life begins (old age, or the choice of an ascended cultivator), the game sets you down in a town or city that keeps sect offices (never the capital), drawn at random from all of the world's, as soon as the place is built. Each life draws again. In a new world the first character's town has its plan drawn before any other place's, so it takes about ten seconds, with the creation screen open meanwhile; press Begin at any time and you begin at once, as a player does. A message tells you that sect offices stand in the town, and a sect office's recruiter there measures your spirit root and body.
- **In front of a fountain or the town hall.** Each town has a fountain in its market square (a city has two markets, so two fountains) and a town hall (a city has none). You are set down in front of one of them, chosen by chance: seven blocks from the middle of a fountain on its north, south or west side, or seven blocks out from the town hall's door, turned to face it.
- **That place is your spawn.** You wake there if you fall before you have a bed (a sect bed replaces it).
- **The first life of a new world begins in a town, not a city.** A city's land takes about forty-five seconds to survey, a town's about ten, so the first start in a new world is drawn from the towns only. Every later life may begin in a city.
- **Who is moved.** A first life of at most five minutes' play, with no sect and no bed, within 300 blocks of the world's spawn, in the overworld and not riding (this keeps every life begun before the rule from being moved). A new life: at most five minutes' play, no sect, wherever the last life ended and bed or no bed, in the overworld (a life that begins in the Nether or the End stays where it is). On a mount you are set down once you get off, and if you die meanwhile, after the respawn. If you settle first, by sleeping in a bed, joining a sect or walking away, you stay where you are. If the town is not built within five minutes of waiting you stay where you are too.
- **The world's spawn and every site stay where they were.** A world made before the ward towns of 2.4.53 has no such town, so a new character there stays at the spawn as before.
- **Your root and body show when you are measured.** The Body section of the K screen appears the moment a recruiter, a measuring stone, a watcher or an examiner reads you, even while the body is still asleep, and a notice says a new section has appeared.
- **K is the only default key.** The Codex is a section of the K screen. Its key is still listed under Options, Controls, Key Binds, Myriad Thunder, with no key set, so you can give it one.
- **Saves and worlds.** Your saves load as they were, no world already made changes, and a life that has already begun is never moved.
- **Checks:** `MT_TEST=start` runs a client tour of a new world (the first life set down in a town within 25 seconds, in front of a fountain or the town hall and looking at it, the respawn point, a dead character still waiting, the Body section at measuring, sixty draws giving different towns and places, and two new lives each set down in a town of their own).

## 4zr. What version 2.5.1.6 adds: the family estates (new worlds only, robes for all)

- **Thirty-eight walled estates.** The six great houses, the four princely lines of House Xuan, the twelve major houses, ten estate branches and six established houses each have a walled estate of their own outside a town's walls: 140 blocks across for a great house or a Xuan line, 90 for a major house or a branch, 56 for an established house. Each stands on its own levelled terraces with a gate facing its town, a forecourt, the wardens' lodges, a hall for the head, dormitories, a kitchen, a store and one piece from the house's story (Murong's nine flags, Ouyang's canal and lock, Hou's lamp court of 400 candles, Yue's stage, Rao's salt cone and more). The great houses always stand by a full town, a city or the capital.
- **Whole households.** Every estate has the number of people its story gives it (45 to 70 for a great house, 35 for a Xuan line, 26 to 35 for a major house, 18 for a branch, 10 to 14 for an established house), each with a bed and a place. A great house keeps at most 30 at home on a day and a major house 22 (†); the rest are away on the house's business and come back in turn. Armed wardens stand watch inside the gate (†), office holders carry their titles (†), and when a head dies the heir takes the seat (†).
- **Roads.** Each open or guarded estate has a road from its gate to its town's nearest gate (†). The closed houses keep their gate shut, with a wicket door anyone may open.
- **Plain family homes.** A family home wears its friend sect's colours and materials but none of the sect's marked blocks, and its banner is a colour near its sect's, never the sect's own: bolder for a great house, softer for a small one. Town sizes vary a little from world to world.
- **Robes (all worlds).** Family members wear their sect's outer robe with no emblem; the head of the house wears the inner uniform.
- **Old worlds** keep everything they have already drawn. The estates come with a new world.
- **Checks:** `MT_TEST=estatepeople` walks the Murong estate's household at home and times the tick; the sect plan audit (`MT_AUDIT=1`) now also checks that all 38 estates are sited, that none meets another site or a sect's lands, and that every estate road is laid without passing through an estate.

## 4zs. What version 2.5.1.7 adds: households from the family trees, the Charter Courts and Imperial Support (new worlds, and some for all)

- **The people of the family trees.** In a new world every estate, every named house's compound in a town and House Xuan's household is the people of the family trees (1,674 people): their names, ages, realms and titles, a talk line each, and a fixed look that matches their physical description. A nameless family in a town or village is a small tree of its own, 4 to 8 living people. Six officers who married out of their house in the trees live away from their seat (†).
- **Looks (all worlds).** Every family member has a look of their own (face, hair, eyes, brows, marks, beard, robe cut, shade, trim, accessory, mark of rank and a height from 0.96 to 1.04 of a player's), drawn over the house's robe; no robe gains an emblem. Older worlds' families get new faces too (†).
- **The Codex family pages (all worlds).** The Codex in the K screen has a **Families** category: a page for each of the 44 houses, opened when you talk to one of its people, with the house's paragraph and a family tree that fills in as you meet people. In an older world only named people who match the trees by name and sex count.
- **The Charter Courts.** In a new world's Tianjing, six walled courts stand on the north side of the Avenue of Seats (the cross avenue between the middle ward's side gates), one for each Pillar of the Charter, with an envoy, two guards, and a bed and chest for that Pillar's disciples only (†).
- **The Inner Court.** House Xuan's 119 people live in a walled court in the palace's east band; at most 30 are at home on a day (†). The Emperor is the trees' Emperor, at Integration (†).
- **Imperial Support (all worlds).** A disciple of one of the six Pillars deals 10 % more (15 % inside a walled town, city or the capital) and takes 5 % less in a fight with an unorthodox sect, for 15 seconds from the last blow, shown on the HUD's buffs line (†).
- **The Mu and Ren trails.** In a new world the two estates by hidden lands have a trail of beaten earth from their gate to the edge of their friend sect's lands (†).
- **Wen Yin** is the matriarch of House Wen in new worlds.
- **Old worlds** keep everything they have already drawn: no courts, no Inner Court, no trails, no change to any name tag or talk line. They get Imperial Support, the new faces and the Codex pages.
- **Client tests** (each is `MT_TEST=<name> LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 xvfb-run -a ./gradlew runClientGameTest -PclientTests`, one at a time, in a new world on the seed "myriad thunder"):

| `MT_TEST=` | What it checks |
| --- | --- |
| `charter` | The six courts (envoy and guards at their posts, robes, titles, greetings), the bed and chest for a Pillar's own disciple and refused to another, the Inner Court's rota (30 of 119 at home) and that the palace stays open with the Emperor at Integration. With `MT_PROF=1` it also times the server tick by the courts. |
| `familycodex` | Talks to three Murong people, then checks the Codex page, the tree (met, past heads, "?"), a click on the head and the time a tree draw takes (under 1 ms). |
| `looks` | That the 901 people pictures are as in 2.5.1.6, that every family member has a look and no two in a household are too alike, that looks stay the same after a restart, a death, a succession and a new family, the time a look costs (under 2 µs a body, under 200 µs of the render thread's own time a new face), and that the faces' video memory is freed. |
| `trails` | Both trails laid or stopped at water, none given up, none against a wall or on a site or a sect's lands, the trail's end outside the lands' edge, and three samples of beaten earth that lay the same again. |
| `estatepeople` | Now also that the world is a 2.5.1.7 world and every member is the trees' person with their tree title. `MT_ESTATE=xuan_b1` (or any estate id) walks another estate in place of Murong's. |
| `damage` | Now also Imperial Support: the 1.10, 0.95 and 1.15 figures, every case where it must not act, its withdrawal, the 15 second fade and the HUD line. |

- **Probes** (no game needed):
  - `./gradlew probe -Psect=estate -Ppiece=xuan_b1:0:trees,lei:2:trees` draws estates with the trees' household at generation 21 (a third word `kit`, or none, draws the 2.5.1.6 household).
  - `./gradlew townprints` now also runs the court checks (`townprints: charter, 0 failures`), the generation 21 prints (`townprints: plan 21, 20 prints, 0 changed`), the 2.5.1.6 households with their name tags (`rosters 2.5.1.6`) and the 2.5.1.6 world fixture (`old world 2.5.1.6`). With `MT_PLOTMAP=1` it writes a map of each plan it draws (`plot-<id>.png` in the project folder, a pixel a block); the last `plot-print_3.png` is the generation 21 capital.
  - `./gradlew townhall` walks a Town hall at the current generation (21) from its door to every room.
  - `MT_BENCH=town_0,family_estate_wen,family_estate_xuan_b1 ./gradlew runServer --args=nogui` builds the capital and two estates and proves them (fluids, a second draw, plants); run it on 2.5.1.6 too to compare the capital's build time (the rule is at most 10 % slower †).
- **The release script.** `tools/release.sh <drop> <previous-drop> [--tests a,b] [--pacing] [--audit] [--version V] [--oldworld world.zip] [--dry]` (set `JAVA_HOME_25` to a Java 25 JDK). An unknown option is now an error. `--audit` also checks the trail line (2 wanted, every one laid or stopped at water, none given up, none against a wall or inside a site).
- **The old world check.** `tools/release.sh ... --oldworld /mnt/project-files/v6-mod-update-2026-11-10/fixtures/2.5.1.6/world.zip` unpacks a world made with 2.5.1.6 (seed "myriad thunder", 305 places, 5,203 people) into `run/oldworld`, runs it on a dedicated server with `MT_OLDWORLD=check`, and compares every person's title, robe and saved fields and the roads' line with `oldworld-people.txt` beside the zip, the world file's fields with the zip's own copy (time fields aside), and the player files byte for byte. It prints `[oldworld] people N same, roads same, keys same, player files same`. By hand: `MT_OLDWORLD=check ./gradlew runServer --offline --args="--nogui --world oldworld"` (`MT_OLDWORLD_WANT=<file>` names the file to compare with). To make a fixture of another save, unzip it into `run/oldworld` (its contents at the zip's root) and run `MT_OLDWORLD=record` on the build that made it, then keep `run/oldworld-people.txt` beside the zip as `oldworld-people.txt`. The world's own JSON and proofs are kept in `fixtures/2.5.1.6/` and checked by `townprints`.
- **The trees resource.** `src/main/resources/myriadthunder_family_trees.json` (573 KB) holds the trees' structure and looks, no prose. It is packed from the reviewed trees in `tools/derive/families-trees/` (`trees.json`, `looks.json`, `physical.json`, `descriptions.json`; their `README.md` has the revisions and rules):
  1. Only for a new revision of the trees: `python3 tools/derive/family_trees.py tools/derive/families-trees/anchors.json tools/derive/families-trees/trees.json`. **The trees are lore, not world data:** a revision may only add people and links, never move, rename or remove one; `TreeChecks` in the core test fails otherwise.
  2. Only when the estate or town seat lists change: build, then `java -cp build/classes/java/main:<gson jar> tools/derive/SeatLists.java > tools/derive/families-trees/seats.json`.
  3. `python3 tools/derive/trees_pack.py tools/derive/families-trees/trees.json src/main/resources/myriadthunder_family_trees.json --looks tools/derive/families-trees/looks.json --seats tools/derive/families-trees/seats.json --physical tools/derive/families-trees/physical.json --lang tools/v6/lang_extra/98-people-looks-keys.json` (run on this source it gives the shipped files byte for byte).
  4. Then the text tools and the language files below, and `./gradlew build coretest townprints`.
- **The text tools.** `python3 tools/ui/people_text.py --check` checks every person's paragraph and talk line (each pid exists, lines only for the living and at most 140 characters, no dashes, no lone %, British spelling); without `--check` it writes `tools/v6/lang_extra/99-people-keys.json` (paragraphs, talk lines, the role lines, branch texts), `core/TitleText.java` (the 74 titles) and the Codex family keys in `tools/ui/codex_text.json`, then runs `tools/ui/codex_text.py`. Its inputs are the trees, `tools/ui/people_lines.json` and the `handoff/haiku-2517-*.json` files. Then the language files: `./gradlew langdump` writes every game key to `build/lang-v6-en_gb.json`; new keys go into `tools/v6/lang_extra/1-o-lang-keys.json` (game text) or `2-ui-lang-keys.json` (the Codex and the screens); `python3 tools/resources.py src/main/resources` builds `en_gb.json` and `en_us.json` (it should change nothing else; check that no person's name changes in `en_us`). `tools/v6/looks.py` (run by `resources.py`) draws the looks' 97 part pictures and `looks.json` in `textures/entity/npc_parts/`.
- **Costs (measured):**
  - 1,674 people of the trees in a new world; the world file 4 % larger (80 KB on the seed "myriad thunder").
  - `en_gb.json` and `en_us.json` 2.5 MB each (338 KB before); the jar 1.3 MB larger.
  - The trees resource read once at start.
  - Estate siting 684 to 710 ms; the capital built 2.7 % faster than in 2.5.1.6.
  - The trail search once in a world's life: 1.6 s (Mu) and 4.2 s (Ren), at most five searches of 1,000 cells an estate.
  - Looks: 374 ns a body a frame, 51 µs to make a new face, at most two a tick and 512 kept (16 KB of video memory each).
  - A Codex tree draw 0.047 ms.

## 4zt. What versions 2.5.1.8 and 2.5.1.9 add: ages that move, the drawn sect skins and fallen disciples (all worlds, some for new)

- **Ages from simulated play (2.5.1.8).** The youngest age at each realm comes from 1,440 simulated players and depends on the house's tier (tier 6 reaches Core Formation at 23 and Integration at 79, tier 1 at 43 and 171). About 3 in 100 people of the trees are prodigies and 5 in 100 late bloomers. Nameless families in new towns follow the same ages (households generation 5).
- **Looks by age (all worlds).** A cultivator looks 18 + 62 times the cube of their share of their realm's lifespan, never above their true age; heads, past heads and ancestors look 30 + 50 times their share.
- **Ages that move (all worlds).** The Codex family tree adds a year to each person for each year of world time (two an hour of play) since the world first ran 2.5.1.8 (`agesFrom` in the world file), stopping a year short of the realm's lifespan.
- **Rulings of 2.5.1.7.** Envoys at Nascent Soul or, one in four, Spirit Severing (new worlds); court chests with the Pillar's outer robe, 2 to 5 lowest qi crystals and 3 to 8 emeralds (new worlds); 95 of House Xuan's 119 at home a day; married-out people of the trees wear their new or their birth house's robes; Xuan Chuan in the Inner Court or at the Eastern Palace on a day.
- **The code review's first batch (all worlds).** Statuses no longer carry over after reopening a world; a damaged world file falls back to the last good `.bak`; a damaged character is kept untouched and you are told; smaller fixes to failed plans, network sends, large plans' ground, spies and the message on your return.
- **The drawn sect skins (2.5.1.9, all worlds).** Every outer, inner and core disciple of the 19 sects wears the hand-drawn skin of their sect, rank and sex in four looks, with wear and ways of wearing it; leaders, first grand elders and two elders of each sect are the 76 drawn figures. Hair, crowns, hats, beards and scabbards are 3D pieces (`assets/myriadthunder/npc_extras/<skin>.json`, drawn by `NpcExtras` on the client). The robe a player wears is the same drawn robe.
- **Yin or yang.** An Eight Trigrams Hall disciple chooses the yang (white) or yin (black) robe at the registrar; men of the Hall wear yang and women yin.
- **Fallen disciples (all worlds).** About one disciple in twenty works at chores in the outer yards during lessons and tells you how they fell (150 stories, none repeated in a world while they last).
- **Client test:** `MT_TEST=skins` checks that every skin name a sect member can be given has its texture and pieces, how long the pieces take to bake, that the drawn figures go to the first leader, grand elder and elders of their sex, and that fallen disciples wear the fallen look; it takes three pictures of Thunder, Eight Trigrams and Frost (`skins-0-front`, `skins-1-back`, `skins-2-close`).
- **Making the skins again.** `python3 -I -B tools/v6/skins25.py /mnt/project-files/art-concepts .` writes the disciple skins, the worn robes, the pieces JSONs and their pictures from the art kits; `python3 tools/v6/fallen_text.py` writes the fallen stories' class from `tools/v6/fallen-lines.json`.

## 4zu. What versions 2.5.1.10 to 2.5.1.12 add: 32 px items, the effects framework and attack graphics (all worlds)

- **Every item at 32 px (2.5.1.10).** 214 item pictures at twice the old size from the art set `tools/art/items32/` (191 pictures and `SOURCES.json`). Graded pills select on `myriadthunder:grade` to a whole picture per grade; a tier pip (bottom right) carries the region colour, and martial pills add a grade pip (bottom left). `tools/v6/items32.py` installs the art last in `v6.generate`, and no generator may write an item picture the art covers. `python3 tools/items32_check.py hash` proves the generators leave the 191 files alone; `python3 tools/items32_check.py sheets` draws contact sheets.
- **The effects framework (2.5.1.11).** The server sends one small message (`mt_fx`) to players within 160 blocks for each cast, chain hop, combo, status and point strike; the client draws the effect (`client/effects/`, an additive pipeline with its own shader `shaders/core/fx_add.fsh`). Options in the K screen: **Qi effects** full, light or off, and **Foundation ring** while releasing qi, always or hidden. The effects keep themselves under 2 ms a frame. The API for other builds is in `f5-effects-api.md` beside the drops.
- **Attack graphics (2.5.1.12).** Each of the 110 techniques has its effect from the pixel art strips (`fx/strips.json`, `fx/abilities.json`, `fx/combos.json`, 266 strips; generator `tools/fx/make_fx_data.py`). Size follows the realm staircase (`core/fx/FxReach`); hit areas, damage and timing are unchanged.
- **Client tests:** `MT_TEST=items32` (every item's definition, model and lang key, and 13 inventory pages of pictures) and `MT_TEST=effects` (all 330 effects made, the cost of thirty at once, light and off, culling, and pictures by kind and an ultimate per tier).

## 4zv. What versions 2.5.1.13 to 2.5.1.15 add: the cultivation aura, attack movement and pill effects (all worlds)

- **The cultivation aura (2.5.1.13).** Each body's aura state (released, fighting, cultivating, idle) is a synced attachment (`AuraSync`); the client draws the forms with the effects framework (`client/effects/AuraFx`) and the skin films with `AuraFilmLayer` (its own film model, layers `myriadthunder:aura_film#wide` and `#slim`). **M** releases or draws back your aura (payload `mt_aura_release`). Sect members within 48 blocks of a player carry one by realm and sect element.
- **Attack movement (2.5.1.14).** The server sends a short message (`mt_motion`) for each cast, strike, talisman, flying sword and pill; melee needs no message (the pose follows the weapon in hand, timed by the game's own swing). Poses are data (`assets/myriadthunder/motion/poses.json`, 40 poses); `client/motion/` applies them through two client mixins in `myriadthunder.motion.mixins.json` (the end of `LivingEntityRenderer.extractRenderState` and of `HumanoidModel.setupAnim`).
- **Pill effects (2.5.1.15).** `client/motion/PillFx` builds one effect per pill from the strips `pill_low`, `_mid`, `_high`, `_peak` and `pill_tempering`; `python3 -I tools/v6/pillfx.py <art fx folder> src/main/resources` rewrites the strips from the cut art.
- **Client tests:** `MT_TEST=aura` (states, twelve realms, breakthroughs, sect members, cost) and `MT_TEST=motion` (every pose on two bodies, every technique, server moves, NPC and monster swings, pills, first person).

## 4zw. What version 2.5.1.16 adds: family skins and the beards and adornment engine

- **Family skins (worlds made with 2.5.1.7 or later).** Every living person of the family trees, and 17 dead who matter to a story, has a drawn skin `textures/entity/npc/fam_<house>_<n>.png`, and 2,051 of them have 3D pieces (`npc_extras/fam_*.json`, pictures in `textures/entity/npc/extra/`). `world/FamilySkins.of(pid)` names the skin when the picture is in the jar; `People.skin` gives it to the person anywhere but in a sect or camp, where the sect's robes rule. The look composer (`NpcLooks`) keeps serving the families the trees do not hold and still sets every person's height. House Xuan wears red, gold and black.
- **Disciples (all worlds).** The four looks of every sect, rank (outer, inner, core) and sex are drawn again with the beards and adornment engine: 456 looks, 577 engine pieces. The fallen looks stay as 2.5.1.9 drew them.
- **Generators.** `python3 -I -B tools/v6/famskins.py <art-concepts folder> .` rewrites every `fam_*` file from the family kit (`2026-11-29/beards/kit/family_adorn.py`); `python3 -I -B tools/v6/discadorn.py <art-concepts folder> .` redraws the disciples after `tools/v6/skins25.py`. Both are deterministic.
- **Small changes.** A 151st fallen disciple's story (`tools/v6/fallen-lines.json`, then `tools/v6/fallen_text.py`). Unarmed Vajra monks strike with palms (`motion/poses.json`, `npcStyle`).
- **Tests.** coretest checks that every living person of the trees has a skin. `MT_TEST=skins` names all 2,723 skins and draws a family row (the Emperor, House Xuan and House Murong); `MT_TEST=looks` checks the Murong household of 30 in their drawn skins.

## 5. What version 2 added to the world

Version 2 puts the cultivation world into the map itself. Everything below is worked out from the world seed when a world first starts (this takes a few seconds once) and is then built as you come near it, so it works in new worlds and in worlds you already play.

### Flight

From Core Formation, double-tap jump to fly. Flight burns Qi every second you are in the air and stops when you run dry (you drift down safely). Each realm makes you faster. The cost rises with realm too, but by less and less each time, so flight grows cheaper next to the Qi you gather. Using a flying sword strikes at range for a little Qi.

### Qi density

The HUD shows the density of the qi where you stand, for example `Qi density x1.85 Water`. Density multiplies how fast you gather Qi, and it has an element: what counts for you is the density of the elements in your own spirit root.

| The land | Thicker qi |
| --- | --- |
| Glaciers and snowy peaks | Water |
| Jungle | Water and Wood |
| Forest | Wood |
| Desert | Earth and Fire |
| Plains | Earth |
| Caves and deep underground | Earth and Metal |
| Villages and towns | Metal |
| The Nether | Fire |

Body training takes half of the benefit of thick qi, and all of the benefit of a tempering ground or a herbal bath.

### Qi veins, crystals, mats, formations and baths

- **Qi veins** occur naturally, about one to a biome-sized area, each with a grade and an element: Lowest, Low, Medium, High, Supreme and Immortal, each far rarer than the one before. Density climbs as you walk towards the heart of a vein. Two veins in one place are uncommon, three rarer still, and so on. A vein shows at the surface as an outcrop of **spirit vein stone**, with more underground. Mine it with a pickaxe (iron for Medium and High, diamond above) for qi crystals.
- **Qi crystals** thicken the qi for 8 blocks around where you set them down. Several together add up, each one after the strongest counting for less. Nine crystals craft into one of the next grade.
- **Lay your own vein**: four crystals of one grade (2 by 2) craft into a block of vein stone, which gives two and a half times what a loose crystal does.
- **Cultivation mats** multiply your gathering while you sit still on them: Reed (six sugar cane) x1.2, Spirit Silk (a reed mat, three string and a Low crystal) x1.4, Jade (a silk mat, seven emeralds and a High crystal) x1.7.
- **Formation core**: two gold ingots, three Low crystals, a diamond and three stone bricks. Set 4 to 8 crystals within 3 blocks of it and it spreads their strength, multiplied by 2.5, over 24 blocks. Right-click it to read it.
- **Herbal bath** (the body cultivator's mat): planks around a cauldron. Right-click it with spirit herbs to steep them, then meditate beside it. Stronger and rarer herbs make a stronger bath; it is used up as you soak.

### Spirit weapons

Swords, sabres, spears and flying swords, each with its own texture, in three grades: Spirit Iron, Mystic Steel and Heaven Gold. Craft the Spirit Iron ones from iron and a qi crystal (the recipe book shows the shapes). A **spirit forge** (three iron ingots, two Low crystals, a blast furnace, three stone bricks) reforges a weapon you hold into the next grade for 8 qi crystals. Right-click with a flying sword to send it at what you are looking at, up to 30 blocks away.

### Sects

Ten sects stand in the world. The six open ones are within 10,000 blocks of where the world begins, and the four hidden ones lie between 10,000 and 25,000 blocks out. Every qi cultivation sect is built on a High qi vein, and every hidden one on a Supreme vein. The body cultivation sects stand wherever the land allowed, on a tempering ground that speeds martial training.

The Sect tab (K) lists the sects you know of and which way they lie. You start knowing the nearest qi sect and the nearest body sect. Innkeepers, family heads and camp captains will tell you of others. Hidden sects answer "..." until you meet their conditions.

**Joining.** Walk in through the gate and speak to the examiner by the proving ring in the outer courtyard. Each sect has its own test: a realm, a training puppet to break, or proof of alchemy. A Core Formation cultivator (or a Peak Master, at a body sect) is taken straight in as a core disciple.

**Rising.** Outer disciple, inner disciple, core disciple, elder, grand elder, sect leader, ancestor. Promotion is never automatic: earn contribution, reach the realm the rank asks for, then ask an elder in person. From core disciple upwards the rank is fought for in the arena. A grand elder can challenge the leader for the seat, and inherits it if the leader dies and no grand elder is stronger. After a hundred years as leader you step down and become an ancestor. When a sect's own leader dies, its strongest grand elder (or failing that, elder) takes the seat.

**Who lives there.** About 100 outer disciples, 10 inner disciples and one or two core disciples, with four to six elders, two or three grand elders, a leader and sometimes an ancestor or two. Their realms follow the rules of the setting: in a qi sect the leader is at least Nascent Soul and usually a Heavenly Being, grand elders and ancestors are Heavenly Beings or above, elders are Nascent Soul or above, core disciples never outrank the weakest elder and inner disciples stop at Core Formation. In a body sect the leader stands between Five Energies Converging at the Origin and Entering Heavens Beyond the Path, elders and core disciples between Peak Master and Five Energies, inner disciples between First-Rate and Peak, and outer disciples below that. Hidden sects are a step or two stronger throughout.

**What is inside**, from the gate in the south to the mountains in the north:

| Place | What it is for |
| --- | --- |
| Sect gate and wall | The **sect array** lets strangers in only through the gate and only as far as the outer courtyard, and guards the sect's stones from being broken. A cultivator a full realm above the strongest person in the sect can ignore it. |
| Outer courtyard | The examiner and proving ring, the **mission pavilion** (missions for contribution), the **meditation field** (a training ground in a body sect), the **library pavilion**, the **arena**, the **trial pagoda**, the **spirit herb gardens**, the **spirit beast pens** (the beasts leave the sect's own alone) and four dormitories where outer disciples sleep five to a room. |
| Inner courtyard | Rooms for the inner disciples (one each, five by five, with a mat), the **alchemy pavilion** with its furnaces, and the sunken **forging hall** beside its channel of lava. |
| Grand meeting hall | The throne, between the **ancestral shrine** (bow to the soul plaques once a day for +10% cultivation for ten minutes) and the **sect vault**. |
| Core courtyard | The **spirit vein cultivation rooms**: four closed chambers on the vein itself, the densest qi in the sect. Around them, small walled courtyards for the core disciples, with spares for you. |
| Elder peaks | Six summits, each with an elder's palace, garden, crystals and mats for their disciples. |
| Sect leader's courtyard | With the grand elders' pavilions beside it. |
| The back mountains | Behind the north wall: **seclusion caves** (resting here counts double while you are away), the **sword cemetery** (a blade may choose a disciple who has cleared three floors of the pagoda), the **punishment cliff** (endure the wind for insight; strike a fellow disciple outside the arena and you are chained here) and the **sealed abyss** (tend the seal for contribution; only the leader may break it). |

- **Library.** Each floor is open to one rank and above. Use the scripture shelves, then read methods from the Sect tab. Every sect keeps two methods of its own on the upper floors.
- **Vault.** Open to the sect leader, and to anyone with a token: one on becoming a core disciple (up to five for contribution beyond what was asked), one every ten years as an elder. Grand elders and ancestors can buy tokens with contribution.
- **Camps.** Sects keep small camps in the wild. A camp of your own sect lets you rest and report missions; a neutral one will trade and tell you where its sect lies; a camp of a rival sect, or of one you have wronged, attacks on sight.

### Towns, cities and the capital

Beside the ordinary villages there are now walled towns and cities with gates, avenues, a market square with stallholders (herbs, crystals, weapons, tools; they buy your spare herbs and cores), inns (a meal, a room, and the talk of the road), two- and three-storey shop-houses and a population of villagers to match.

One city within 10,000 blocks of the start is **Tianjing, the imperial capital**. Its whole north side is the emperor's palace: a throne hall on a terrace, a treasury and an armoury. The chests hold emeralds, gold, qi crystals, herbs and spirit weapons, which is a fortune for an early cultivator, and the imperial guard (Qi Refining and Foundation, under a Core Formation captain) will not let you simply walk in.

### Cultivator families

Towns hold cultivator families (villages none, one or two), each in its own walled compound: from 2.5.1.1 up to 4 in a small town, 8 in a town, 14 in a city and 16 in the capital, some of them named houses of the empire (section 4zm). From 2.5.1.3 the eleven established houses live in larger compounds of their own beside them (section 4zo), from 2.5.1.6 the great houses in walled estates (section 4zr), and from 2.5.1.7 every named family is the people of the family trees, each with a look of their own (section 4zs). The patriarch or matriarch is the strongest of the family; most are of Qi Refining or Qi Building, and each higher realm is far rarer. Nobody in a family stands more than four realms below its head. The head will trade crystals, tell you of sects nearby, and give pointers in a bout.

## 6. Build from source

1. Install a **Java 25 JDK**, for example Eclipse Temurin 25 from https://adoptium.net/.
   - Windows and macOS: run the installer and tick "Set JAVA_HOME".
   - Linux: use your package manager (for example `sudo apt install openjdk-25-jdk`) or the Temurin archive.
   - Check with `java -version`; it should say 25.
2. Unzip `myriad-thunder-source.zip` and open a terminal in that folder.
3. Build:
   - Windows: `gradlew.bat build`
   - macOS and Linux: `./gradlew build`

   The first build downloads Gradle, Minecraft and Fabric, which takes a few minutes. The mod appears in `build/libs/myriad-thunder-2.5.1.16.jar`.
4. Useful tasks:

| Command | What it does |
| --- | --- |
| `./gradlew runClient` | Starts Minecraft with the mod, for testing |
| `./gradlew runServer` | Starts a test server with the mod (set `eula=true` in `run/eula.txt` first) |
| `./gradlew pacing` | Runs the balance bot and prints hours to the first gate and to the end on every path |
| `./gradlew physcheck` | Checks the physique balance: every Legendary within 20% of the Ordinary Body, Severed Meridians and Vajra Body within 10% of the martial mean |
| `./gradlew coretest` | Runs the rule tests, including the 2.0.0 save fixtures |
| `./gradlew townprints` | Draws test towns as 2.4.61 drew them and checks that nothing changed for old worlds, then that 2.5.1.1 towns draw as before, that every family home of a new town is drawn, and that every established house's compound sits inside its town with its gate reached and a bed for each person, and that the ground a plan 18 town shapes (levelled heights, eased banks, zones) is as 2.5.1.3 left it, that a 2.5.1.3 world's 245 plans draw as they did, that the 38 estates and four plan 20 towns draw as 2.5.1.6 pinned them, that a 2.5.1.6 world's 287 plans and its households and name tags are as they were, and that the generation 21 capital, Charter Courts, Inner Court and tree estates draw as 2.5.1.7 pinned them (section 4zs) |
| `./gradlew townhall` | Draws a Town hall of the current plan generation and walks from its door to every one of its rooms |
| `./gradlew probe -Psect=estate -Ppiece=murong:1,pei:0` | Draws estates without the game (a seat, and the side its gate faces, 0 to 3; add `:trees` for the household of the family trees, as a 2.5.1.7 world has it) and checks their walls, beds, posts and gate; `MT_ESTATE_MAP=<folder>` also writes a map picture of each |
| `./gradlew langdump` | Writes every game text key with its British English to `build/lang-v6-en_gb.json` (section 4zs) |
| `./gradlew calibrate` | Reruns the balance bot until the pacing targets hold, and rewrites `myriadthunder_tune.json` |
| `./gradlew runClientGameTest -PclientTests` | Plays through the mod in a real client and saves screenshots (needs a display; on a headless Linux machine use `LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 xvfb-run -a ./gradlew runClientGameTest -PclientTests`). Screenshots land in `build/run/clientGameTest/screenshots` |

Project layout:

- `src/main/java/com/myriadthunder/core`: the rules, ported from the browser game, in plain Java. The balance bot uses the same code as the game.
- `src/main/java/com/myriadthunder`: the Minecraft side (items, blocks, player data, tribulations, duels, masters, combat).
- `src/main/java/com/myriadthunder/world`: version 2's world: qi density and veins, the plans for sects, towns, the capital, family compounds and camps (`SectPlan`, `TownPlan`, drawn with `Blueprint`), where they stand (`Sites`), the people in them (`People`) and sect life (`SectLife`).
- `src/client/java`: the HUD (including the ability bar), keys, the cultivation screen, the Methods tab, particles and the conversation screen.
- `src/main/resources`: textures (all original, drawn for this mod), models, language files, recipes and the calibrated tune.
- `tools/resources.py`: regenerates the item and block textures and data files (needs Python 3 and Pillow). It also runs `tools/v6`, which draws the ability, status, grade, physique, pressure point, aura, particle and item textures and builds the English (GB and US) language files.
- `tools/derive/palette.py`: samples colour palettes from the concept art (reference only; nothing painted is ever copied). `tools/derive/ASSETS.md` logs every texture and its state.
- `tools/creatures`: builds the masters' models and textures (needs Python 3, NumPy and Pillow). Their palettes and motifs come from the game's art: the bestiary drawings for regions 1 to 6 and the painted boss art for regions 7 to 10. Run `python3 tools/creatures/beasts.py src/main/resources/assets/myriadthunder`, or add a folder name at the end to also get preview pictures. `python3 tools/creatures/sheet.py thunder_qilin` draws one creature from five sides, and `python3 tools/creatures/contact.py build/run/clientGameTest/screenshots creatures.png` puts the in-game test's creature shots on one sheet.
- `src/client/java/com/myriadthunder/client/loading` and `mixin/client`: the loading animation (`ThunderBackdrop` draws it, `LoadingArt` loads the pictures, four small mixins put it on the game's screens). `tools/loading` holds the scripts that made its pictures from the concept art and `preview.py`, the same animation in Python; see `tools/loading/README.md`.

**Balance rule.** Never edit the numbers in `myriadthunder_tune.json` by hand. Change the rules in `core/Rules.java` or `core/Data.java`, then run `./gradlew calibrate` and `./gradlew pacing`.

## 7. Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/myriad status` | everyone | One line on your path, realm, power, age and play time |
| `/myriad give <recipe> [grade]` | operators | Gives a pill, for example `/myriad give bt_2 3` (grades 0 Low to 3 Peak) |
| `/myriad herbs <tier>` | operators | Gives a stack of herbs and cores of that tier |
| `/myriad away <hours>` | operators | Counts time away, to try the offline catch-up |
| `/myriad reset` | operators | Starts your cultivation over |
| `/myriad unstuck` | everyone | If a sect's rule does not allow you where you stand (2.4.55), moves you to the nearest open ground at once |
| `/myriad doors open` / `shut` | operators | Opens every sect door and array to everyone (until a restart), or gives them back their rule |
| `/myriad event tide` / `spy` / `visitor` | operators | Begins a sect event now in the sect you stand in (2.4.58), to try it |
| `/myriad locate` | operators | Lists where every sect, city, town and camp stands in this world |
| `/myriad method <id>` | operators | Teaches you a method by id (tab-complete lists them) |
| `/myriad ability <id>` | operators | Teaches you an ability by id |
| `/summon myriadthunder:<master>` | operators | Calls a master outside a gate, to look at it or fight it for fun (no rewards). Masters: `crimson_serpent`, `jadewing_roc`, `flamecrown_lion`, `thunder_qilin`, `glacier_kun`, `four_axis_titan`, `storm_phoenix`, `star_devouring_toad`, `abyssal_devil_lord`, `will_of_heaven`. Add `{NoAI:1b}` to keep it still |

## 8. Troubleshooting

- **The game says Fabric API is missing.** Put the Fabric API jar for 26.3 in the `mods` folder next to the mod.
- **"Incompatible mods" or a version error.** Check that the launcher profile is `fabric-loader-26.3` and that both jars are for 26.3.
- **A section is missing from the K screen.** Sections appear as their subject comes up (version 2.5.1.2). Under Options, turn on **Every section** to list them all now.
- **I do not know where to be measured.** A new character begins in a town: ask any sect office's recruiter there. Anywhere else, a sect's liaison hut or its examiner will measure you.
- **Nothing happens when I press K.** Another mod may use the same key. Change it under Options, Controls, Key Binds, Myriad Thunder.
- **The server will not start: "Unsupported class file".** The server needs Java 25. Check `java -version`.
- **A friend cannot join.** Every player needs the same mod version as the server.
- **Updating from an older version.** Delete the older `myriad-thunder-<version>.jar` from `mods` before adding the new one. With two in the folder the game will not start (it reports a duplicate mod).
- **A key does nothing.** Z, R, H, Y, N and U cast abilities, so another mod or a changed binding may clash. Rebind them under Options, Controls, Key Binds, Myriad Thunder.
- **The loading picture stutters or the game runs short of video memory.** Set `"quality": "half"` in `config/myriadthunder-loading.json`, or turn parts of it off there (section 4q).
