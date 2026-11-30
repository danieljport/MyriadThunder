# Myriad Thunder 2.4.44 release notes

2026-11-19. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. **2.4.44 is the wrap-up of 2.4 (The Nineteen Sects Rise): the puzzles of the ways in.** It is built on 2.4.43. Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.44-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.44.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.43 saves load as they were (save version 4). The puzzles work in every world, old or new. A story you have already ended stays ended; a story whose way you know but have not ended now asks its puzzle first.

## What is new

**The ways in have locks (Opus).** Knowing the way (all three clues) is no longer enough. At the place where the way opens (the grand hall over a dungeon, or the place the story ends) the way first asks a **deed**, or puts a **riddle** in front of you on a screen. Once you have opened it, it stays open to you. The Wanderer's Journal shows what the way asks as soon as you know it.

- **Riddles (13 stories).** Press the pieces in the right order. The journal's inscription gives the first piece and which piece comes right after which, in a shuffled list, so the order has to be worked out. A wrong piece sends you back to the start. Each world draws its own answers from its seed, so every player of a world meets the same lock.
  - Soul-Reaping: the lanterns on the rotating shelf. Myriad Sword: the archive's shelves (the hidden plate). Eight Trigrams: four of the eight trigram levers. Heavenly Cauldron: the order of the brew. Evergreen: the turns of the root maze. Blood Moon: the volunteers' marks on the altar door. Poison Valley: the jars. Tiger-Crane: the two founders' marks. Wandering Wind: the camp's old route markers. Taiji Sword: the tiles of the yin-yang floor. Primordial Star: the mirrors. Vajra Body: the notes of the chant.
  - Iron Mountain's is a **weighing scale**: lay stones (1, 2, 3, 5, 8 and 13) on it until it balances at the inscription's weight; too much tips it back.
- **Deeds (7 stories).** Azure Thunder: hold a lightning rod there in the rain, and the storm answers it. Crimson Furnace: come protected from fire (Fire Resistance; a fire root needs nothing). Profound Frost: bring packed or blue ice in your hand for the ice bridge. Verdant Spring and Abyssal Dragon: come able to breathe under water (Water Breathing or Conduit Power). Phoenix Nirvana: carry a lit torch through the burned hall. Poison Valley also wants a poison potion in your pack to wake its jars.
- († the lock for each story, the pieces' names, the deeds, and a lock not answered being put before you again after 20 seconds.)

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,399 checks, 0 failed. Every story has its lock, every lock's pieces have names, a lock is the same each time it is drawn, the right answer opens every lock, every shuffled inscription rebuilds its one order, a wrong lever goes back to the start, too much tips the scale |
| Client test `story` | pass: the trigram levers stay shut to a wrong lever and open in the inscription's order; the Thunder seal stays shut with no storm and no copper, and opens to a lightning rod held in the rain; then the confrontation and the choice as before |
| Client test `dungeon` | pass (the way opened, the hatch, the shaft, the guard, the sanctum, the choice) |
| Client test `arts` | pass: every one of the nineteen endings teaches its art the right way, and every art does its work and takes its price |
| Full run proof | the pacing bot does not play stories, so the rewards are proved by the `arts` test (every ending, both ways) instead. Pacing not run: the locks add no progression |
| Fable audit | not asked: no mixins, rendering or world generation changed |

## Proposals awaiting your approval (†)

- The locks above.
- From 2.4.43 and 2.4.40: every story art's numbers, and the ending numbers.
- From 2.4.37: the trials' numbers, the rules' ladder, and a hint in one talk in 12.

## Not yet done

- Nothing more is planned for 2.4. Next is 2.5 (visuals, families, the cultivation overhaul) when you are ready.

## What 2.4.43 added (for reference)

Each art is taught by its story's ending: a **lost art** whichever way you choose, a **forbidden art** only by the dark way (its sect hunts you for 3 days if its people see you use it), and a **relic's art** only by the dark way and only while you carry the relic. Every number below is †.

**2.4.41: wave 3**
- **Absolute Zero Heart** (Profound Frost Palace, lost): a stare at one foe up to 12 blocks away for 400% and 5 Frost, enough to freeze it. Then you feel nothing for ten minutes: when people talk to you, no answer will come (every talk option is greyed out), and you lose 2 standing with your own sect each use.
- **Spring's Embrace** (Verdant Spring Sect, lost): 60% of your health back at once, 30% to every player within 8 blocks, and your ailments clear. The spring takes a memory in return: one of your other arts (a slotted one first) is forgotten for ten minutes.
- **Crimson Eclipse** (Blood Moon Cult, forbidden): 30% more damage for 15 seconds and a fifth of the harm you deal comes back as health. Each use is a blood debt: 5% less maximum health (up to five), one paid off each day. Orthodox sects whose people see it hunt you too, not only the Blood Moon.
- **King Gu Pact** (Ten-Thousand Poison Valley, relic: the **King Gu Vessel**): for 12 seconds every foe within 5 blocks takes a Poison each second. The gu feeds on you as well: you are poisoned for 20 seconds.

**2.4.42: wave 4**
- **Tiger-Crane Unity** (Tiger-Crane Dojo, lost, martial): 650% and Stagger. It pushes your Taiji balance 30 further the way it already leans, and if that leaves it extreme there is a 1 in 10 chance of qi deviation (ten minutes injured).
- **Rootless Wind** (Wandering Wind Brotherhood, lost): for five minutes a fifth of blows miss you and you move a quarter faster. While the wind is in you no bed will hold you: you cannot sleep or set your respawn point.
- **Wuji Extreme** (Taiji Sword Palace, lost): 900% and 5 Sunder at one foe up to 8 blocks away. It throws your balance to its extreme every time, with a 1 in 4 chance of qi deviation. (Profound Frost's Still Mind still keeps its own members from deviation.)
- **Star Devouring** (Primordial Star Palace, lost): your reserve fills, every other art is ready at once, and you strike 25% harder for 20 seconds. Then night falls on you (Darkness) for a minute. Once in five minutes. It gives no cultivation, so pacing is unchanged.

**2.4.43: wave 5**
- **Wrathful Vajra Form** (Vajra Body Monastery, lost, martial): 50% more damage, 30% less taken and no knockback for 15 seconds. Then the body collapses: ten seconds of Slowness III, Weakness II and Mining Fatigue II.
- **Nirvana Rebirth** (Phoenix Nirvana Sect, lost): kindle the flame for five minutes; if you die while it burns you rise again at half health. Each rebirth costs five years of life and leaves a scar (3% less maximum health, up to five; one fades every ten days). Once in a day of play.
- **Dragon's Wrath** (Abyssal Dragon Palace, relic: the **Relic of the Dragon King**, martial): 700% and Stagger to every foe within 5 blocks. Ten seconds of dragon-blood madness follow (Nausea and Hunger).

## What 2.4.40 added (for reference)

**2.4.38: every story has an ending (Opus)**
- With the third clue the way in is known. Go to where the story ends: a **guardian** waits first in a dungeon, then **the keeper of the secret** steps out to meet you (a fight of three minutes, a little above your realm, †). Lose and you may try again after half a minute.
- Win and the story asks you to choose: **the light way** (bring the truth out: +25 standing with the sect, †) or **the dark way** (keep the secret and what it guarded: 10 standing lost, †). Either way you take a cache of 6 qi crystals of your grade and a long night's insight (†). The first ending in a world is the one the world remembers.
- Every story has its own foe, its own choice and its own outcome, written by Haiku: for example "Put the ancestor to rest" or "Wake it and feed it" in Soul-Reaping Hall.
- **Eight sects end their story in a dungeon under the grand hall** (new sects only): Soul-Reaping Hall, Crimson Furnace Valley, Heavenly Cauldron Pavilion, Eight Trigrams Hall, Iron Mountain Fist Hall, Profound Frost Palace, Abyssal Dragon Palace and Taiji Sword Palace. When you know the way and stand in the hall, an iron hatch in the floor grinds open. A ladder goes down 40 blocks or more to a corridor, a guard hall and the sanctum, each in the sect's own stone, with the sect's relic on a plinth. The hatch shuts again when nobody who knows the way is near, so the sect's own people never fall in.
- The other eleven end in places they already have: the archive room, the field stone in a storm, the cave on the founders' trail, the way station, the bell tower, the root cellar, the observatory, the spring pool, the altar, the jar cellar and the burned hall.

**2.4.39 and 2.4.40: the arts of the stories (Opus)**
- Each ending teaches its art. A **lost art** is learned whichever way you choose. A **forbidden art** is learned only by the dark way, and if the sect's own people see you use it, they hunt you for 3 days (a sect member instead commits an offence that counts double; even elders answer for it) (†). A **relic** is taken only by the dark way, and its art answers only while you carry it.
- Wave 1 (2.4.39), all † in their numbers:
  - **Soul Devour** (Soul-Reaping Hall, forbidden): a strike at 10 blocks for 550% and 3 Sunder; a kill gives back a quarter of your health. Each soul you take follows you: at night they come close (darkness, and weakness from five souls). One leaves each day.
  - **Ten-Thousand Blades Return** (Myriad Sword Pavilion, lost): 340% and 3 Sunder to every foe within 6 blocks. The blade in your hand loses a tenth of its durability each time.
  - **Unchained Tribulation** (Azure Thunder Peak, relic: the **Storm Core**): 420% and three rolls to paralyse within 6 blocks. A moment and a half later heaven strikes where you stood, for a fifth of your health: move.
  - **Magma Heart** (Crimson Furnace Valley, lost): half a step of cultivation at once, for five years of your life. Once in three days.
- Wave 2 (2.4.40), all † in their numbers:
  - **Fate Reversal** (Eight Trigrams Hall, lost): your health returns to what it was five seconds ago and your ailments clear. Ten minutes of ill luck follow.
  - **Mountain-Swallowing Body** (Iron Mountain Fist Hall, lost, martial): damage taken falls by 35%, a ward of 30% of your health and no knockback for 12 seconds, but you move as slowly as a mountain.
  - **Root-Harvest Pill Method** (Heavenly Cauldron Pavilion, forbidden): a quarter step at once for three years of your life. Once a day.
  - **Heartwood Graft** (Evergreen Immortal Valley, forbidden): heal 4% of your health each second for 15 seconds. Each graft leaves a grain of wood in you (up to five, one fades a day), and while you burn, each grain costs 2% of your health a second.
- Story arts are never handed out by ability scrolls or encounters: only their stories teach them.

**Fixed**
- Losing a rank to punishment no longer shows the "You rise" fanfare.

## What 2.4.37 added (for reference)


**2.4.35: promotion trials (Opus)**
- Each rank is now won by its own trial in the sect's arena, once its realm and contribution are met. An elder tells you which trial waits.
  - **Outer to inner disciple:** three phantoms of the trial pagoda, back to back, each a little below your realm, 90 seconds each (†).
  - **Inner to core disciple:** the duel with a core disciple, as before.
  - **Core disciple to elder:** a **trial by heavenly lightning**: stand 60 seconds on the arena while bolts fall. Sparks on the ground mark where each will land, so step out of the mark. From half time two bolts fall at once. Each strike takes a fifth of your health; falling to a quarter fails the trial (†). Nobody dies in it.
  - **Elder to grand elder:** the **sect leader's own test**, a bout with the leader holding back to half a realm above you, 180 seconds (†).
- **Onlookers:** up to ten disciples of the sect gather on a ring round the arena to watch, then go back to their day.
- A failed trial waits **three days** before the elders hear you again (†).
- Pacing with the trials in: dual 38.6 h, pure qi 45.4 h, martial 44.6 h, inside the 38 to 46 h band.

**2.4.36: sect rules and punishment (Opus)**
- Four rules, which any elder will read to you (with your record): do not strike a fellow disciple outside the arena, take nothing that is not yours, walk only where your rank may, and never kill a fellow disciple.
- **An offence counts when someone of the sect sees it** (16 blocks, a clear line of sight). Striking a fellow disciple is always seen, by the one you strike; one fight counts once.
  - **Theft:** a chest emptied in a room or house someone else has claimed, or in a court above your rank.
  - **Trespass:** walking by strength into a court above your rank (or an elder's reception court) where the array would turn a weaker disciple back.
  - **Killing** a fellow disciple: in an orthodox sect you are cast out at once; in the unorthodox sects it weighs as two offences (†).
- **The ladder** (†): the first offence is a fine (60 contribution for an outer disciple, more by rank), the second 5 minutes chained to the punishment cliff, the third the loss of your rank, the fourth expulsion. Ten quiet days forgive one offence, and an elder hears an atonement for three fines' worth of contribution.
- **Expulsion** frees your bed, takes your rank, master and contribution, and makes you an enemy of the sect for **30 days**: its people turn on you and it will not take you back until the ban runs out (†).
- Elders and above answer only for killing.

**2.4.37: the storyline engine (Opus)**
- Every sect keeps one hidden story. Talk with its people and now and then (one talk in 12, †) someone lets a hint slip. From then on the story has a page in the **Wanderer's Journal** ("Stories").
- Each story has three clues: one told by the right person (the smith, the shrine keeper, the library keeper and so on), one found by standing in the right place, some only at night. A sect from an older plan without that person or place gives the clue through its library keeper or main hall. With the third clue, the way in is known.
- **All nineteen stories are in**, one for each sect, from your plan: among them The Ancestor's Descent (Soul-Reaping Hall), The Great Merit Theft (Myriad Sword Pavilion), The Chained Storm (Azure Thunder Peak), The Unquenched Furnace (Crimson Furnace Valley) and The Two Masters' Feud (Tiger-Crane Dojo). A hidden sect's story starts only once you have found the sect.
- The ways in (dungeons and their puzzles), the confrontations, the choices and the arts come next: this release finds the trail, the next ones open the door.

## What 2.4.34 added (for reference)

**2.4.32: spiritual storage (Opus; Sonnet's three items)**
- A **storage slot** on the equipment page (Gear tab). Wear a **qiankun pouch** (27 places), a **spatial ring** (54) or a **sumeru ring** (108) there, then press **O**, or right-click the pouch or ring, to open your storage. Places show 54 to a page, with page buttons.
- What you store is **kept with you, bound to your soul**, not inside the pouch or ring: it stays with you when you die, and a pouch someone else picks up is empty to them. Wearing a smaller pouch closes the extra places; what they hold can still be taken out, never lost.
- A **martial body** (martial path) carries **9 places** of its own, with or without a pouch; this is the martial path's extra slots from 2.4.27.
- A pouch or ring cannot be stored inside another. Recipes (, Sonnet): the pouch from silk cloth, a string and a Low qi crystal; the spatial ring from a jade ring, meteorite steel, a Medium crystal and an ender pearl; the sumeru ring from a spatial ring, spirit steel, High crystals and an eye of ender. Tab "Spiritual gear".

**2.4.32: encounters answer a click (fix, from the encounters thread)**
- You reported that right-clicking an encounter did nothing: nothing had ever been written behind them. Now each pays: a cave abode crystals (or a method scroll), an elder's legacy a method at once (else crystals), a jade slip an ability scroll (else crystals), a Heaven-Defying chance its jump; an inheritance trial or Body Trial raises a guardian at your own realm for a 60 second bout, and a win pays a method one grade finer (or the Body Trial's prize). A Heaven-Favoured body gets one grade finer. The sect war standard says what to do; the raiders are the encounter.
- A claimed scene stays as a **spent ruin** (seal broken, candles out, stele cracked, slip taken), as you chose, and cannot be claimed again.
- Numbers: 2 to 4 crystals, their grade one per two tiers (at most 5); the method's grade by tier; the trial's prize one grade finer.

**2.4.33: digging quickens with realm (Opus)**
- Your body digs faster as it rises, on either path: x1.15 at Qi Refining, x1.35 at Qi Building, x1.6 at Core Formation, x2 at Nascent Soul, rising to x16 at True Immortal. The first hour is barely changed. Near the top a good pick breaks stone at once, while obsidian still takes a moment. It adds to the earth root's digging. The Body tab shows your speed.

**2.4.34: roadside masters and inheritance graves (Opus; Sonnet's six skins)**
- **Twelve hermitages** stand in the countryside of each world, 150 to 400 blocks out from a town or sect: a hut, a well, a garden and a drying rack, and one master. Six are **qi hermits**, six **wandering martial masters**. Townsfolk now and then say which way the nearest one lies, and the Wanderer's Journal records one once you find it.
- From Qi Building (or Second-Rate), ask to become a disciple: the master tests you in a bout, a little stronger than you. Win it and come back each day for a lesson: **one fragment a day, three make a method**.
  - A **qi hermit** teaches the general canon **one rank above what your sect rank lets you read** (an outer disciple, or one with no sect, gets the Mystic canon; an inner disciple the Earth canon). Never two ranks. The Heaven canon cannot be hurried: **one lesson every third day**.
  - A **martial master** teaches Iron Body, Tiger Fist and Hundred Battles in turn, never more than one grade above your realm.
  - You follow one roadside master at a time; leaving lets another take you in.
- **Three inheritance graves** per world: a forgotten master's mound and stele, a cache chest, and the master's lingering will. Kneel and receive the inheritance, **once for each cultivator**: a fragment of a lost method and half an hour of insight.

## What 2.4.31 added (for reference)

**2.4.29: the equipment page and spiritual gear (Opus; the 21 items are Sonnet's)**
- A new **Gear** tab in the cultivation screen (K) opens the **equipment page**: four spiritual armour slots (helm, vest, greaves, boots), two rings, a pendant, a belt clasp, a soul artifact slot (for the treasures to come) and a **charging slot**. Your inventory sits below, as in any chest.
- **21 pieces**: spirit helm, vest, greaves and boots in cold iron, meteorite steel and spirit steel; rings, pendants and belt clasps in cold iron, jade and spirit steel. They are crafted at a table (Sonnet's recipes, ) or forged (below), in the new "Spiritual gear" tab.
- **Every piece holds qi and works only while it lasts**: armour turns 3%, 5% or 8% of each blow by grade (spending 1 qi a blow), a ring makes your ability reserve fill 10%, 20% or 35% faster, a pendant shortens harmful effects by 10% to 30%, a belt clasp adds 1 to 3 hearts. At no qi a piece gives nothing (never less) until you charge it. **Meditate to charge**: the charging slot fills in two minutes, worn pieces a quarter as fast, and charging costs a little of your ability reserve. Gear touches only combat, never the qi you gather, so the pacing is unchanged.
- **Sect robes now hold qi** by their cloth (cotton 30, silk 90, jade silk 300). A robe with qi turns 2%, 4% or 6% of a blow and charges like the rest.
- A **blue qi bar** shows on every item that holds qi (one row above the durability bar), and its tooltip gives the qi.
- The worn pieces' total is shown above the page.
- Your gear falls with your inventory when you die, unless keep-inventory is on.

**2.4.29: Light Streak (Opus)**
- From **Nascent Soul**, your body can become a streak of light and cross the land by itself. In the Cultivate tab (and the Gear tab), choose a place from your Wanderer's Journal or type coordinates. You fly over the land at a height above the ground ahead and are set down at the place.
- **Speed:** twice your sprinting flight at Nascent Soul (about 37 blocks a second) rising to eight times at True Immortal (about 530). It is always faster than flight. Over land not yet made it slows to keep the world loading (at least 24 blocks a second, and still faster than flight). In the test it crossed 200 blocks in 5.5 seconds.
- **Cost:** half what flight spends for the same distance. You need the qi for the whole way before you set off. 64 to 30,000 blocks, overworld only.
- You must start under open sky. It breaks if you are struck, run out of qi, crouch, mount or sleep; you get slow falling if it breaks in the air, and if it breaks over a hillside you are set on top of it, never inside. Not checked against pacing, as you said.

**2.4.30: the forge (Opus)**
- The **spirit forge** now opens a menu and a **forge screen**. Pump the bellows (B) to keep the heat in the gold band, **strike** (Space) five times as the hammer's mark crosses the gold, then **quench** at a cherry red. You can: reforge a spirit weapon up a grade (8 crystals, as before), **temper** a weapon or gear piece again for purity (2 crystals; the better purity is kept), **forge spiritual gear** from metal (its ingots or jade and one crystal), and **set a beast core in a socket**.
- **Purity:** 100 is the grade's base, and every weapon or piece you own already counts as 100. Forging makes 70 to 120: a poor attempt at an easy forge still makes about 90 to 100, and only skill reaches the top. Purity scales a weapon's damage and durability and a piece's qi. At 105 a piece has one **socket**, at 115 two: a beast core set in one adds a little damage (0.35 a core tier) or qi (3% a tier).
- Leaving the screen early, or a minute with no strike, still makes the piece, at the least purity. A reforged weapon keeps its name, enchantments and set cores. A piece on the anvil is kept with you, so a crash gives it back when you join.
- Known: repairing two forged pieces together in the crafting grid makes a plain piece (the game's own repair recipe drops the purity and cores). Use the anvil or the grindstone instead.

**2.4.30: Formations II (Opus; the three cores are Sonnet's)**
- **Thermal array:** by a spirit forge it holds the heat longer and widens the gold band; by a pill furnace brews finish a quarter sooner.
- **Tribulation array:** it takes 12% to 30% of each heavenly bolt that falls within its reach, by its strength. Lean on it more than two tribulations in a row and your foundation pays.
- **Sacrifice array:** offer what you hold (crystals, herbs, pills, beast cores, spirit weapons, gear) or slay a creature within its reach. Its owner chooses the way: **orthodox** turns offerings into regeneration, luck, clear skies for a great offering, and merit for your sect; **demonic** turns them into qi at once. Values are minutes of your own meditation (a Lowest crystal a quarter minute, a zombie about half a minute, a cultivator more the higher above you, a fellow sect member twice), capped at **8 minutes a game day** with each offering worth a little less than the last.
- **Arrays of arrays:** each other awake core within 16 blocks strengthens a core by a quarter (up to two). **Focus** (a micro-formation the owner sets in the core's menu): spread wide (reach +4, strength -25%) or drawn in (reach -4, strength +25%).

**2.4.31: the full-length robe and the look slot (Opus's renderer, Sonnet's 57 skirts)**
- **Sect robes now hang to the ankle.** The robe used to stop at the waist because its art had no legs layer; it is now drawn by the mod with a skirt for each of the 57 robes (rank shows on the hem). Leggings you wear keep their own look.
- A **look slot** on the equipment page: put any sect robe there and everyone sees it in place of the robe you wear. Your sect and rank stay those of the worn robe.

## What 2.4.28 added (for reference)


**2.4.26: world roads and bridges (Opus; new land only)**
- **Great roads** now join every open sect, the capital and the cities. They form a network that spans the map, with a few shortcuts where the way round is much longer. A road is three blocks wide: a dirt path on earth, cobbles and stone on rock, sandstone on sand. It starts at each sect's main gate and each town's gate. It keeps off every other site.
- Where a road crosses water it becomes a **bridge**: a spruce deck a block above the water, rails on both sides, and posts down to the bed every fourth block. The sea and lakes deeper than 10 blocks are never crossed.
- **No walls on the road:** it climbs or drops at most one block per block. Through a rise it runs in a cutting, and over a dip on an embankment. A single rise gets a cobblestone slab, so you walk up it without jumping. A run of rises gets **stone brick steps** (sandstone steps on sand). There are no ladders, as you asked.
- In the test world: 23 roads, 108,772 blocks, 244 bridges (the longest 467 blocks), 0 walls and 2,696 stone steps. The roads are planned once, off the server thread, in about 23 seconds after the sects are sited. They are laid chunk by chunk as players come near, in at most 3 ms a tick.

**2.4.26: herbal baths and the great bath (Opus; the infuser is Sonnet's; every world)**
- A **herbal bath no longer needs you to crouch.** Keep still beside it (or in it) for two seconds and it works.
- **The great bath:** make a pool of still water, 9 to 100 blocks, and set a **herb infuser** at its waterline or on its rim a block up. Charge the infuser with herbs the way you charge a bath. Soaking anywhere in the pool trains **1.5 times** as much as a herbal bath (†). Right-click the infuser to see the bath's state; a lake is too big to count. Recipe: a spirit herb over a campfire between copper ingots (†).

**2.4.27: elemental and path traits, breath by realm (Opus; every world)**
Your root's elements and your path now change your body, as you set out. The numbers are Opus's (†):
- **Breath:** a breath lasts 1.5 times as long at Qi Refining, 2 times at Qi Building and 4 times at Core Formation. From Nascent Soul you need no breath at all. A water root is one realm ahead.
- **Fire:** fire does not burn you; from Core Formation lava does not either.
- **Ice:** water freezes underfoot as you walk (radius 2, growing with realm). Hostile creatures near you are slowed by the realms between you. Powder snow does not chill you.
- **Earth:** less knockback (10% plus 6% a realm, up to 60%) and faster digging (10% a realm, up to double).
- **Wind:** you fall slowly (crouch to drop). Your flight is faster, 1.2 times plus 5% a realm above Qi Building.
- **Lightning:** twice the damage against the undead and spirits, and half the damage from them. Lightning Step is known from the start.
- **Wood:** you heal in sunlight (a quarter of a heart a second, a little more each realm), and crops near you grow faster.
- **Martial path:** 30% knockback resistance. The extra slots come with spiritual storage later in 2.4.
- **Demonic path** (a member of an unorthodox sect): night vision, and 8% of the damage you deal heals you. Orthodox sects' guards are wary of you: their outer courts are closed to you (unless your sect is an ally, or you are their spy).
- **High realms:** you need less food from Qi Refining and none from Core Formation. From Nascent Soul you need no sleep, so phantoms never come.

**2.4.28: large doors (Opus's behaviour, Sonnet's art; every world)**
- **Tall doors** (one block wide, three high) and **grand doors** (two wide, four high) in four sect styles: dark oak with iron straps, spruce with bands, cherry with a lattice top, and red lacquer with gold studs and ring pulls. Set two side by side for a double door: the second takes the other hinge by itself, and one click opens both leaves. Something in the way of the swing stops it. Breaking any part takes the whole leaf and drops it once; a piston breaks it too. Recipes (†): a tall door is three doors of the wood in a column (red lacquer: crimson doors and a gold nugget); a grand door is two tall doors and two iron ingots. They are at the end of the "Sect building" tab.
- **Colossal gate leaves** (five wide, seven high) in red lacquer, green bronze and carved stone. They cannot be broken or crafted. A pair swings open slowly, a column at a time, with a grinding of stone and bronze.
- **New sects** (plan generation 11) hang a pair of colossal leaves in the main gate: red lacquer for the open sects, bronze for the others. Their halls' arched ways have a pair of tall doors (three wide) or grand doors (five wide) in the sect's style: red lacquer for the orthodox, dark oak for the unorthodox, spruce for the body sects, cherry for wood and water (†). All of them stand open, so sect members come and go. Over 34 sects that is 136 leaves, none broken. The dungeons later in 2.4 will use the stone gates.

**Fixed (Fable's audit of the roads, handoff 60)**
- A chunk is laid only once its four neighbours are loaded. Otherwise, the edge of a road could make the server load a neighbour chunk while laying (up to 385 ms in one tick).
- A road now reaches the sect's gate. Before, it stopped about 96 blocks short, at the edge of the sect's grounds.
- Land you have lived in is never cut through (see above).
- About 590 walls of two or more blocks on the roads (the most 78) are now ramps and steps.
- Flowers, saplings, sugar cane and mushrooms on the road are cleared instead of stopping it; a tree on the road leaves no stump; a failed road search is tried again on the next start instead of leaving the world without roads.

## What 2.4.25 added (for reference)

**2.4.21: streams and docks (Opus; new sects only)**
- A **stream** runs through each sect's outer court between two ponds, in the sect's own water style: natural banks for the rough sects, garden banks with lilies for the gentle ones, stone-edged channels for the formal ones. It lies still: it never runs or floods. Where it crosses a path, a **bridge** with rails carries the way over it. The Tiger-Crane Dojo and the Wind Brotherhood's camp have none.
- A sect whose main gate faces open water within 48 blocks gets a **dock**: a paved road on to the shore, a spruce dock on posts with rails and a lantern, and **two spruce boats** moored beside it. The token's guide shows the way to the docks. A dock is built once, and is never built twice, even after a crash.

**2.4.23: mountain ranges, volcanoes, landslides and waterfalls (Opus; new worlds only)**
- New worlds have **mountain ranges with valleys** over large areas: about 15% of the land stands 110 blocks or higher (the game's own land: 3%), and the sea covers 36% (46%). Sects are sited among them as before.
- **Volcanoes** (rare, about one in 300 to 700 chunks of land): a cone of basalt, blackstone and tuff 10 to 14 blocks round and 12 to 22 high, with a still pool of lava in its crater and magma about it. The lava cannot escape. Volcanoes stand only in the wild or in the grounds of a fire sect (Phoenix Nirvana, Crimson Furnace, Heavenly Cauldron), as you asked.
- **Old landslides:** fans of scree and boulders below steep slopes. **Waterfalls:** springs set in cliff faces that pour down the cliff.
- New worlds generate 2% to 15% slower per chunk (Fable's measurement); old worlds not at all.

**2.4.24: the sect qi network and the qi of the courts (Opus; every world)**
- The **spirit arrays** in each court relay the sect vein's qi from the heart outwards. Break an array's core, or take its crystals, and the courts behind it lose qi until it is set right (in the test: 3.00 to 2.49). A vein feeds so many arrays; more than that thins every court's share. A siphon can draw a share off (for the storylines later).
- **Your court floors are now true multiples of the land's qi:** the outer court at least 1.5 times, inner and core courts at least 2 times, vein and seclusion rooms 5 times, never above 10 times. Each court's qi rises smoothly towards the heart (outer 1.5 to 1.7, inner 2.0 to 2.3, core 2.0 to 2.6, the high court 2.5 to 3.0,). Measured over five sects, sitting in a court now gives about 0.16 (outer), 0.58 (inner) and 1.0 (core) more qi than before.
- Because sitting in a sect is richer, the tuning is recalibrated: Dual 39.1 h, Cultivator 45.6 h, Martial 44.9 h to True Immortal (target 38 to 46).

**2.4.25: Formations I (Opus's rules, Sonnet's blocks and items; every world)**
- Four **array cores**: **Barrier Array, Killing Array (attack), Healing Array, Sealing Array** (new tab "Formations"; plinth of smooth stone or polished andesite, a qi crystal, and jade, a cold iron ingot, a spirit herb or an ender pearl,). A core sleeps until 4 to 8 qi crystals stand within three blocks; then it is a **single-core formation** reaching 8 blocks. Ring it with **array inlay** (light grey, blue, yellow or red concrete) five blocks out, a block below the core, and it becomes a **full array** reaching 16 blocks, half as strong again. Right-click a core to see its state.
- **Barrier:** no one passes but its owner, the people it lets in, anyone carrying its **formation token**, and (if the owner chooses) members of the owner's sect. Everyone else, and every creature that means harm, is set back down outside it. The owner's menu lets in the people near them, binds a blank token, turns the barrier (old tokens die) and strikes names off.
- **Killing Array:** strikes every hostile creature within reach every two seconds (2 + 3 × its strength, through the damage pipeline,). **Healing Array:** heals everything that is not hostile within reach and draws out poison and withering. **Sealing Array:** a creature caught inside cannot leave and moves as if through mud.
- **Paper talismans** (tier 1, used from the hand, stack of 16, four from paper, an ink sac and the same ingredient,): barrier (a ward: absorption and resistance for 30 seconds), attack (thrown at the hostile creature you look at, 8 damage), healing (regeneration for 10 seconds, poison and withering drawn out), sealing (binds the creature you look at for 10 seconds).

**2.4.25: sects sited by element (Opus; new worlds only, as you asked)**
- Each sect looks for land that suits its element: wind and lightning on mountains (Azure Thunder now stands at 113 in the test world), ice on high ground, earth in a bowl ringed by higher land, wood in valleys, water by a lake (Abyssal Dragon, Blood Moon, Verdant Spring). Fire sects may hold a volcano. Sects with no element (Eight Trigrams, Taiji Sword) and the Tiger-Crane Dojo site as before. In the test world: Azure Thunder at height 113 and Profound Frost at 90; Abyssal Dragon, Blood Moon and Verdant Spring each have water on two or more sides; Evergreen sits in a valley; Iron Mountain, Vajra and Poison Valley found no true bowl or valley within reach and took the best land they found.
- Siting a new world now takes about 12 seconds instead of 8, once, when the world is made.

**Fixed (Fable's audits)**
- A sugar cane or cactus that has grown no longer makes a sect's second draw fail.
- A dock is its own mark, so it is never built twice after a crash; a boat no longer sits perched on a post.
- Landslide boulders stay inside the chunks a feature may write; a waterfall is never set under gravel or sand (it plugged itself).
- A sect member walks the last stretch to its place instead of stalling a few blocks short.

## What 2.4.22 added (for reference)

**2.4.18: long walks, the sect guide and the Wanderer's Journal (Opus; the journal item is Sonnet's)**
- People who walk a long way go in legs and no longer snap across the map. They are put back only if stuck in a wall, below the world, or stuck for 30 seconds out of every player's sight.
- Listeners sit on lecture cushions, one to a cushion.
- Shift and right-click with the residence token opens the **sect guide**: the places by rank and what each rank asks.
- **Wanderer's Journal** (`myriadthunder:wanderers_journal`): a leather-bound travel journal with a strap (a book, a compass and string, or given with the first token). It lists the sects, towns, families and the peak you know, lights the way to one and shows a bearing in the off-hand.

**2.4.19: materials and cloth (Sonnet's blocks and items, Opus's qi table)**
- **Jade** (jade ore and deepslate jade ore, about as rich as redstone, between Y -48 and 48, 1 to 2 jade and more with Fortune) and **cold iron** (cold iron ore and deepslate cold iron ore, rarer than iron, below Y 0; smelts or blasts to cold iron ingots). They are found in new chunks only. Measured on one seed, 81 chunks round spawn held about 28 jade ore and 12 cold iron ore blocks a chunk.
- **Meteorite steel ingot** (no source yet), **gold-essence copper ingot** (copper, gold ingot and a spirit herb) and **spirit steel ingot** (cold iron, meteorite steel and a medium qi crystal).
- **Jade blocks:** jade tiles (4 from 4 jade), jade pillar and jade formation core (light 7; 4 jade and a low qi crystal).
- **Cloth:** cotton (9 string), silk cloth (4 cotton), jade silk (4 silk cloth and 4 jade). The **cotton bush** grows from cotton seeds (3% from grass) in four ages and gives string and seeds. **Cotton, silk and jade silk robes** (4 cloth each) are chest armour of leather, chain and iron strength (3, 5, 6); they carry no sect.
- **Qi in materials:** each material holds qi for the later item qi bars: vanilla 4 to 10, cold iron 60, jade 150, meteorite steel 180, gold-essence copper 120, spirit steel 500, cotton 30, silk 90, jade silk 300. The `myriadthunder:qi` data component (current and most) is registered and carried by nothing yet.

**2.4.20: the lecture pavilion and sect quarters (Opus's plans, Sonnet's blocks; new sects only)**
- A **lecture pavilion** with a **lecture podium** and **incense burner** (new blocks, tab "Stations"), jade pillars and a formation core; meeting-hall seats in tiers; the sect leader teaches in the hall every third lecture day.
- **Four barracks of bunk beds** for outer disciples; **walled inner quarters**; jade tile floors round the meditation mats and jade pillars at elder palaces and the leader's hall.
- **Sect chests** in alchemy, library, forge and armoury rooms stock themselves once when first opened (old sects too; no blocks change).

**2.4.22: wide qi veins and qi-depleted land (Opus)**
- Qi veins spread much wider (radius 256 to 512, smooth falloff), and a **Low vein lies near spawn**. The same spot gives about 15% less qi per field point than before; the tuning is recalibrated, so every path still takes 38.7 to 45.1 hours and the first gate 0.96 hours.
- **Qi-depleted land** has no veins, a slower reserve and normal hunger; the HUD shows a red line there. New sects are not sited on it.

## What 2.4.17 added (for reference)
**The mission board (Opus, with Haiku's postings)**
- **A new board every day.** Each sect's board posts 6 to 10 missions each dawn, some for any disciple, some only for inner or core disciples (pay ×1.5 and ×2.2, asking for a quarter and a half more). A posting taken is gone for the day. Each must be done by the end of the day, or by the end of the next for a journey ; one not done in time, or given up, costs half its pay .
- **New missions.**
  - **Escort a merchant** to the nearest town. Raiders of a hostile sect (four) waylay them once on the road; if the merchant falls, the mission fails.
  - **Carry a letter** to an allied sect (or the friendliest one) and hand it to an elder or the gate. The sects think a little better of each other.
  - **Hunt a named beast**, such as the Scar-Tusk Boar or the Ghost-Eye Silk Demon, seen somewhere beyond the sect's walls (three to five times a beast's strength).
  - **Guard the herb fields**: after dusk, beasts come for the fields in waves; drive off six .
  - **Gather in the beast garden**: wool, feathers and hides from the sect's creatures, each once a minute.
  - Hunting, herbs, cores, pills, tending the fields and feeding the beasts are now posted on the board too.
- **Spying pays more.** A spy mission into a rival or enemy sect now pays twice as much as before (60 before the realm's scaling), more than any posting on the board.
- **Tasks from masters and elders.** Your master gives a run of three tasks, one after another ; each pays half again as much as the board and brings favour (3, and 6 more at the end of the run with 3 qi crystals). Any other elder gives an inner disciple or above one task a day, for favour with that elder; at 10 favour  they give runs of three too. Failing one costs favour (3).

**Board art and the letter (Sonnet)**
- **The board and its notes.** The mission board screen now has a wooden notice board (a thin frame of lighter wood with a nail in each corner, over a plain dark grained backing) and three pinned paper notes: plain for any disciple, with a blue ribbon and seal for inner disciples, with a gold ribbon and seal for core disciples. The screen stretches them to its panel and keeps its text clear of the pin and the left edge.
- **Sealed letter** (`myriadthunder:sealed_letter`): a folded letter tied with a cord and sealed in red wax, stack of 16, in the creative tab "Scrolls". It takes the place of the paper that the letter mission used; the name, the lore and the target of a letter are written by the game as before.

## What 2.4.16 added (for reference)
**Tournaments and wars (Opus, with Sonnet's Peak of Gathered Heavens, invitation and blessed vein heart)**
- **Three tournaments.**
  - **The sect tournament**, every 10 days in the sect's arena: ask an elder. Three bouts against the sect's own disciples of your rank, weakest first. Each win pays contribution, and the champion takes a vault token. (Tournament Day keeps its festival.)
  - **The town tournament**, every 5 days at each town with grounds: enter with the judge. Three bouts against disciples of other sects. The champion takes qi crystals, the sect's spirit vein is blessed (+5% qi for 7 days), and the judge hands over a **sealed invitation** to the peak.
  - **The grand tournament**, every 15 days on the **Peak of Gathered Heavens**: six bouts against the strongest disciples of every sect. The champion takes qi crystals and a weapon, and the sect's vein is blessed (+20% qi for 15 days). (A world that has no peak holds it at a town's grounds.)
- **Finding the peak.** It is not on any map. Win a town tournament for the invitation, come within 64 blocks of the mountain, or listen: townsfolk, guards and disciples now and then (1 talk in 10) mention it and point the way; an elder's directions are near exact. Whoever finds the peak may fight on it; no invitation is asked.
- **The champion's blessing.** The champion's sect draws more qi from its own vein while it lasts; the vein heart burns gold and the Sect screen shows the days left. Blessings do not stack: a larger one is never replaced by a smaller. A damaged vein is boosted by the same factor.
- **A mark of promise.** A grand champion with no sect may join any sect without its entry test, once. A grand champion in a sect may ask an elder to be raised one rank: no trial, realm or contribution asked, but never to elder or above. Once per championship.
- **Wars that reach the sect.** Wars are fought at the sects' camps (border wars). A sect that wins two border wars against the same enemy (the side that lost fewer raiders at the truce) has the upper hand, and its next war is a **siege**: once a day, when a member of the besieged sect is near home, the raiders gather outside the gate. A siege raid that is not driven off strikes the spirit vein and tramples the herbs, as raids did in 2.4.15; raids on the camps no longer do. A won siege ends the run; a lost or drawn war takes one from the count, and it fades by one every 30 days without a war. Members hear when either side gains the upper hand.
- **Sieges at the main gate.** A siege always gathers at the sect's main gate, wherever in the sect the member stands (deep inside the walls too), and never comes on top of a camp raid for the same player. Finding the gate no longer scans the sect (it cost about 120 ms a look).
- **The martial path no longer stops at Third-Rate.** The pills for Third-Rate, Second-Rate and First-Rate (Blood-Stirring, Sinew-Forging and Marrow-Cleansing) asked for herbs of a tier that does not exist, so they could never be brewed. They now take the first region's Spirit Grass and Beast Cores (brewing takes 3 minutes). A player waiting at the gate simply brews the pill and goes on. The recipe book is regenerated (three rows change).
- **Fences stay as planned.** A planned fence or wall in a newly built sect no longer joins itself to the paving beside it when the land around it settles (the cause of Sword's flaky second draw).
- **Text.** 20 lines of hints about the peak (Haiku). 56 older lines that only existed where they were spoken now reach the language file, so a game joined to a dedicated server no longer shows their bare keys.

**The Peak of Gathered Heavens, the invitation and the blessed vein heart (Sonnet)**
- **The Peak** (site kind `peak`, one per world, 1,800 to 9,000 blocks from spawn and at least 400 from every other place): a lone mountain of banded rock 64 blocks high standing on a levelled square of grass. A stair of stone bricks, three wide, with a low wall and a lantern every eight blocks, winds more than three quarters of the way round it and comes out through a red gate on the south edge of the flat top. On top: **the ring** (a disc of smooth sandstone with a quartz middle, an andesite rim and a dark oak fence with a gate on the south), two **stands** of three rows facing it, with spruce stairs for seats, **the judges' pavilion** on the north (a raised floor, six pillars, a roof of the palace's tiles, a judges' table with a lectern), a balustrade round the edge and lanterns. Behind each stand a screen wall nine blocks high carries the **great banners of the sects**, the eighteen open sects taking the two screens by turns; a **war flag** and a white **flag of truce** hang on the two pillars of the gate, facing the stair. Zones `peak` and `peak_ring`; posts `peak_judge`, `peak_fighter` (two, eight blocks apart) and `peak_seat` (30). Pictures: `60-peak-from-afar.png` to `64-peak-pavilion.png`, `66-peak-banner-screen.png` and `67-peak-gate-flags.png`.
- **People of the peak:** a judge in a pale robe with gold trim (new skins `judge_m` and `judge_f`, which the town's tournament judge wears as well) and thirty onlookers, one for each seat, who sit in the stands.
- **Sealed invitation** (`myriadthunder:invitation`): a cream letter with a red wax seal, one to a stack, in the creative tab "Scrolls". The game writes the peak's name and the way to it on it.
- **Blessed vein heart:** the vein heart gains a `blessed` state: golden crystals and light 15 whatever its health, while its sect is blessed.

## What 2.4.15 added (for reference)
**Sect resources (Opus, with Sonnet's spirit herbs, pens and vein heart)**
- Every game day each sect's **herb fields and gardens, beast pens and spirit vein** add to the sect's stores. How much depends on their size, on the farmers, herb keeper and beast keepers being alive, on the season and, for the vein, on its health.
- **Four seasons** in the 30-day year: spring (8 days), summer (7), autumn (8) and winter (7). Herbs grow at x1.0, x1.2, x1.4 and x0.4.
- **The vault's goods shelf** now sells spirit herbs, rare herbs, beast cores and low- and medium-grade crystals from the stores, so its stock grows and shrinks with what the sect makes. A usual sect, fully staffed, in spring makes about the old shelf's week in seven days. The stores hold at most three weeks' output, and a new sect starts with one week. Mats, baths, formation cores and the weapon keep their weekly stock.
- **The spirit vein** (or a body sect's tempering ground) has a health. While it is damaged, the sect's own vein gives less qi (at worst 40%), the vein rooms' bonus falls with it, and fewer crystals are made. The vein heart in the vein rooms glows dimmer as it weakens. It mends by 5% a day by itself, but not on the day after a raid.
- **Raids.** In a war, a skirmish whose raiders are not all driven off within its five minutes gets through: the vein loses 20% and half a day's herbs are trampled. Every member of the sect hears of it.
- **New missions** at the board (not counted by the balance bot):
  - **Tend the fields** (+7 base): right-click 12 ripe crops in the sect's farms and herb gardens. Each one cut back adds a herb to the stores and helps that day's harvest.
  - **Feed the beasts** (+8 base): feed 5 of the sect's beasts with spirit herbs or wheat (each beast once a minute).
  - **Mend the spirit vein** (+12 base, only while it is damaged): sit 60 s in the vein rooms. The mission lets any member in, and it restores 25%.
- The Cultivation screen shows the season, the vein's health and each store with its daily output.

**Spirit herbs, beast pens and the vein heart (Sonnet)**
- **Spirit herb** (`myriadthunder:spirit_herb`): a crop with four stages (a low rosette, taller leaves, buds, a ripe herb with a glow). It grows by itself on wet farmland like any crop. It drops nothing and cannot be picked up: it belongs to the sect, whose stores it feeds, and a ripe herb is cut back by right-click (the Tend the fields mission). The redraw leaves a herb's age alone, so a grown or cut-back herb is still "the plan's".
- **Herb fields.** New sects (plan generation 7) have rows of spirit herbs on farmland in the herb gardens, with a water channel in every fourth row; the cherry tree and walks stay. The gen 1 square plan (Tiger-Crane) has its terraces planted with spirit herbs.
- **Beast pens.** In each of the three pens of a new sect: a trough along the back rail (three hay bales and a water cauldron) and a little straw (yellow carpet). Tiger-Crane's pens gain straw.
- **Vein heart** (`myriadthunder:vein_heart`): a crystal cluster on a stone base, health 0 to 3, from dull grey through teal and blue to bright white-cyan, giving light 4, 8, 11 and 14. It stands in the middle of the vein rooms (the tempering hall of a body sect) and dims as the vein is struck by raids. Hardness 50: it counts as the building's structure, so only the leader and the grand elder may break it. Creative tab "Stations". Pictures: `v6-herb-and-heart.png`, `sect-thunder-yard-herbs*.png`, `sect-thunder-yard-pens*.png`, `sect-thunder-in-veinrooms.png`.

## What 2.4.14 added (for reference)
**Relations between sects (Opus)**
- Every pair of sects has a standing from -100 to 100, shown in bands: allied, friendly, neutral, rival, enemy. The Cultivation screen lists your sect's standing with every sect that is not neutral to it, any war first.
- Where pairs start: sworn rivals -50; orthodox against unorthodox -30; two sects of the same kind +25; hidden sects 0. Standing drifts back toward its start by 1 a day.
- **Wars.** Two enemies at peace may go to war (a 25% chance each day), for 3 to 5 days. Members hear of it; their raiders come for the sect's camps; war banners fly over both sects. The war ends in a truce (standing set to at least -40): the side that lost more raiders pays two crystal lines from its vault to the winner, and truce banners fly that day and the next.
- In a war the raiders come once every day of the war, at their own hour, never two raids at one camp at once, and a truce ends any raid under way. A raider lost in a feud counts only in a war between its sect and the sect it raided.
- **War missions.** While your sect is at war the mission board offers "Fight in the war": defeat 5 of their raiders.
- **Allies** may walk each other's outer courts.
- **Spies.** On some days (35%, in a sect that has a rival or an enemy) one outer or inner disciple is a spy, and word goes round the sect. Question disciples; the spy draws, and taking them pays 3 bouts' worth of contribution and lowers standing with their sect by 10.
- **Spy missions.** The board offers "Spy on" your sect's worst rival: take their robe, walk into their outer court, reach the ground floor of their library and come home. Near one of their elders the disguise may fail (about once in 40 s): the robe is torn off, a fine of 3 bouts' worth, standing -10, and the sect turns on you.
- **The grand tournament** is held every 15 days (day 7 of each fifteen, never on a festival) at the towns with tournament grounds. Enter with the judge: three bouts against disciples of other sects, each a little harder; a win pays 2 bouts' worth of contribution and +2 standing with the sect beaten; the champion takes 8 crystals and a treasure weapon.
- Felling a disciple of another sect lowers standing between the two by 1.

**Tournament grounds, the disguise robe and war banners (Sonnet)**
- **Tournament grounds** in every new city and the capital (plan generation 6), on the lot nearest the market square: a 15 by 15 piece with a fenced ring of sand (9 by 9 inside, a gate in the front rail), stands of two steps on the long sides seated with spruce stairs (20 seats), and the judge's table by the gate. Zone `tourney`; posts `tourney_judge`, `tourney_fighter` (two) and `tourney_seat`. Picture: `52t-tournament-grounds.png`, `52u-tournament-ring.png`.
- **The disguise robe:** a sect robe carrying the component `myriadthunder:disguise`; the tooltip reads "Worn, you pass for a disciple of the <sect>."
- **War and truce banners:** blocks `war_banner` (dark red, a black 戰) and `truce_banner` (white, a pale blue 和), hung like the festival banner on the sect's festival poles. Creative tab "Stations". Picture: `v6-festival-decor.png`.

**The loading animation (Fable, from 2.4.13.1)**
- A live-drawn scene, the thunder peak at night above a sea of cloud with lightning, mist, leaves and qi motes and a seated cultivator, shows while a world loads (with a progress bar, the percentage and a line of advice), while the game starts and when resource packs reload, and behind the title screen and the menus in place of the panorama. It stays sharp at 4K. It is client only: a server needs nothing. `config/myriadthunder-loading.json` turns each part off and sets the quality and the figure (SETUP.md, section 4q).
- † The scene behind the menus; † the animation in place of the Mojang Studios logo at start-up; † no chunk map on the world loading screen; † ten lines of advice under the bar (listed below); † the seated cultivator, a man or a woman at random.
- The ten lines: Thunder tempers what it does not break. / Qi gathers where the mind is still. / A firm foundation outlasts a swift ascent. / The heart demon wears your own face. / Every tribulation survived is a step towards heaven. / Even a master began as a mortal. / Brew with patience and the furnace repays you. / The martial path asks for sweat before it gives strength. / Where a vein runs rich, cultivation quickens. / A sect gives shelter and asks loyalty in return.
- The preview video is in `loading-screen-2026-11-15/`.

## What 2.4.13 added (for reference)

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

