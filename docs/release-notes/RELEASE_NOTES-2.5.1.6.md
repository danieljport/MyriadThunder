# Myriad Thunder 2.5.1.6 release notes

2026-11-27. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the third families build. The six great houses, the twelve major houses, the four Xuan princely lines, ten estate branches and six established houses now have walled estates of their own beside their towns, 38 in all, each with its full household. Family homes lose the sects' marks, banners take colours near their sect's, robes lose their emblems, and town sizes vary a little from world to world. This build also holds the Anping Town fixes (2.5.1.4) and the start in a town (2.5.1.5), so one jar brings all three. Items marked † are my proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.6-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.6.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **The estates, the plain family homes, the new banner colours, the town fortunes and the pond rim come only in new worlds**: everything a world made before 2.5.1.6 has already drawn stays exactly as it was (checked, see the gate). Two things reach every world: family members' robes lose their emblems (your ruling), and the fixes of 2.5.1.4 and 2.5.1.5 work as their notes say. To see the estates, start a new world.

## Three builds in one jar

| Build | What | Notes |
|---|---|---|
| 2.5.1.4 | The Anping Town fixes: no sheer cuts or raw earth round towns, no floating blocks by the roofs, the town's name shown only inside the town, the HUD hint line kept in its box, and a Town hall of rooms | `previous/RELEASE_NOTES-2.5.1.4.md` |
| 2.5.1.5 | A new character begins in a town, K is the only key, and your answers on the screens and the Codex kept | `previous/RELEASE_NOTES-2.5.1.5.md` |
| 2.5.1.6 (this one) | The family estates, plain family homes, banners, robes, town fortunes and the Jiuding pond rim | this file |

Those two builds came from other threads and were not published on their own, so this jar is the first that has them.

## The build numbers moved again

The Anping fixes took 2.5.1.4 and the start in a town 2.5.1.5, so the estates are 2.5.1.6 and the rest of the families builds move up:

| Build | What |
|---|---|
| 2.5.1.6 (this one) | Estates of the great and major houses, the estate branches and the established houses outside towns |
| 2.5.1.7 | The six Charter Courts in the capital, and Xuan's family wing in the palace |
| 2.5.1.8 | The 41 hamlet branches and the hearth families in villages |
| 2.5.1.9 | Families remember you: standing with each house |
| 2.5.1.10 | Signs over the gates and the families' quests |
| 2.5.1.11 | The hidden quests |
| 2.5.1.12 | Joining a family (with the pacing bot) |

## Your rulings this build follows

- **Robes:** "just remove any emblems on it, but keep the colour scheme, of the outer sect, unless it is the patriarch then make it the inner sect uniform." Every family member now wears their sect's outer robe with no emblem, and the head of the house the inner uniform. This reaches people in every world, old ones too.
- **Banners:** "similar but not the same to a sect they are affiliated with ... randomise the colours, they should be bolder the higher tier they are and more muted the lower." A family tied to a sect flies one of the four dyes nearest its sect's colour, never the nearest itself (that would read as the sect's own banner): a great or major house leans to the strongest of the four, an established house to a middling one, and a hearth family or branch to the softest. A family tied to no sect, and every nameless family, draws a dye at random: the softest five for the smallest, the middling five for established houses, the strongest six for great and major houses. The same house can fly a slightly different colour in another world.
- **Town sizes:** "they should vary a bit from world to world." In about two worlds in three, one old sect's market town wanes to a small town; in about two in three, one young sect's market town rises to a full town. The Wandering Wind and any sect a great house stands near never wane.
- **The seven major families:** "should always get a full town or small city as their compounds will be the largest." I read this as House Xuan and the six great houses. Every great house's estate stands by a full town, a city or the capital, and that town never wanes. Xuan's four princely lines stand by the capital or a city. (A card asks where exactly; see the end.)
- **Approved, marks cleared:** the Ding gate ("Sounds good."), the per-world town sizes above, and the 17 market town names of 2.5.1.1.

## What 2.5.1.6 adds (new worlds)

### The 38 estates

Each estate is a walled square of its own: 140 blocks across for a great house or a Xuan line, 90 for a major house or a branch, 56 for an established house. It stands on its own levelled terraces, with a gate facing its town, a forecourt, lodges for the wardens, a hall for the head, dormitories, a kitchen and a store, and one signature piece drawn from the house's lore. Every person of the household has a bed and a place of their own.

| Tier | Estates | Drawn as |
|---|---|---|
| Great houses (140, 45 to 70 people) | Shangguan, Ouyang, Murong, Dugu, Ning, Wen | a counting house, a harbour, a gatehouse, a mountain stronghold, a medicine market, walled lane quarters |
| Xuan's princely lines (140, 35 each) | the Eastern Palace, the Jade Seal, the Southern Granaries, the Western Observatory | courts on a raised marble terrace, each with a mark of its own (the oath rod, the seal court, four granaries, the observatory rings) |
| Major houses (90, 26 to 35) | Lei, Yue, Qiao, Hou, Tie, Pei, Wei, Zeng, Tian, Cui, Meng, Jin | a courthouse, a theatre, a gaming hall, a stone fort, a quarry fort, a foundry, a library, an observatory, a gatehouse, the Censorate, a ranch, a fortress |
| Estate branches (90, 18 each) | two each of Shangguan, Ouyang, Murong, Ning and Wen | their house's form, with one mark of their own in place of the house's piece † |
| Established houses outside towns (56, 10 to 14) | Rao, Mu, Gong, Lan, Shou, Ren | a salt-road station, a farm steading, stilt houses over a pearl pond, an orchard, an orchard house, a foundry yard round a square of trees |

Some of the pieces you will find: Murong's nine flags on the gatehouse ridge and its wagon yard; Ouyang's canal and basin with a lock; Hou's tomb hall, its lamp court of 400 candles and its hospital ward; Yue's stage, with the envoys' seats three rows apart and an empty hall apart; Cui's bare court with a single stone bench; Rao's salt cone and the pay office with fifteen blank signs; Gong's offering ledge at the water's edge; Lan's barren cutting. Each estate also marks the places its quests will use (2.5.1.10 and 2.5.1.11) †. Nothing happens there yet.

### Where they stand (seed "myriad thunder")

In the audit world every estate was sited, and every great house and Xuan line stands by a full town, a city or Tianjing. Another seed gives other towns and distances.

| Estate | Stands by | Side | Blocks beyond the town's ground |
|---|---|---|---|
| House Shangguan (140) | Tianjing | west | 567 |
| House Ouyang (140) | Baishui City | east | 335 |
| House Murong (140) | Luofeng City | west | 374 |
| House Dugu (140) | Tuoling Town | west | 108 |
| House Ning (140) | Qingquan Town | east | 256 |
| House Wen (140) | Yunlai City | west | 173 |
| Xuan of the Eastern Palace (140) | Tianjing | east | 262 |
| Xuan of the Jade Seal (140) | Tianjing | east | 275 |
| Xuan of the Southern Granaries (140) | Luofeng City | west | 111 |
| Xuan of the Western Observatory (140) | Tianjing | west | 214 |
| House Lei (90) | Anping Town | east | 183 |
| Yue Pavilion (90) | Yunlai City | west | 246 |
| House Qiao (90) | Tuoling Town | north | 148 |
| Hou Memorial Hall (90) | Danshi Town | north | 104 |
| Tie Clan (90) | Caishi Town | south | 112 |
| Pei Artificers (90) | Yunlai City | south | 172 |
| Wei Archive (90) | Baita Town | north | 184 |
| Zeng Geomancers (90) | Guanxing Town | south | 197 |
| Tian House (90) | Heyang Town | east | 344 |
| Cui House (90) | Tianjing | west | 99 |
| Meng Beast-Keepers (90) | Hanhu Town | south | 173 |
| Jin House (90) | Yuehu Town | west | 255 |
| Shangguan Mint-House (90) | Tianjing | east | 601 |
| Shangguan Vault of the Furnace Market (90) | Luofeng City | east | 137 |
| Ouyang Harbour of the Lower Reach (90) | Longtan Town | east | 255 |
| Ouyang Canal House (90) | Luofeng City | south | 192 |
| Murong Capital Gate-house (90) | Tianjing | south | 163 |
| Murong Gate-house of the Sword Road (90) | Yunlai City | east | 154 |
| Ning Pharmacy Hall of the Spring Road (90) | Qingquan Town | south | 230 |
| Ning Pharmacy Hall at the Furnace Gate (90) | Danshi Town | south | 150 |
| Wen Night Ledger of the Capital (90) | Tianjing | south | 171 |
| Wen Shop of the Third Moon (90) | Yuehu Town | east | 114 |
| Rao Salt Road Escorts (56) | Tongshan Town | east | 376 |
| Mu Harvest Hands (56) | the lands of Vajra Body Monastery | north | 120 |
| Gong Pearl-Tide Fishers (56) | Longtan Town | east | 164 |
| Ren Ash Town Family (56) | the lands of Phoenix Nirvana Sect | north | 127 |
| Lan Orchard Family (56) | Qingquan Town | north | 131 |
| Shou Family of the Peach Stone (56) | Taolin Town | south | 166 |

### The households

- **Full size.** Each estate has exactly the number of people its data gives: 45 to 70 for a great house, 35 for a Xuan line, 26 to 35 for a major house, 18 for a branch, 10 to 14 for an established house. The head, heir, steward and office holders are the named people of the data, and kin with the house's surname make up the rest.
- **A daily rota †.** A great house keeps at most 30 people at home on a given day and a major house 22; the rest are away on the house's business and come back in turn. An established house is always all at home. The head, heir, steward, office holders and wardens are always home.
- **Wardens †.** Four in a great house, two in a major house, one in a guarded or closed established house. They are armed, titled "Warden", sleep in the lodges by the gate and stand their watch just inside it.
- **Titles †.** Office holders carry their data titles ("Captain of the Nine Flags Murong Yuan"), and heirs and stewards are called so.
- **Succession †.** When an estate's head dies, the heir takes the seat, then the steward, then the strongest of the living.

### Roads †

Each open or guarded estate gets one road from its gate to its town's nearest gate: 30 roads in a world. The seven closed houses and Ren get none. No estate is a stop on the great roads, so the great roads are drawn exactly as they would be without the estates, and no road passes through an estate.

### Also new in this build (new worlds)

- **Family homes with no sect's mark.** Family homes wear their friend sect's colours and materials but none of its marked blocks (Azure Thunder's and the Blood Moon's patterned tiles, the Taiji, Bagua and Star Palace pavings), so a house no longer looks like a sect building. Nameless family homes fly three banners by their gate.
- **The Jiuding pond rim.** A spring of the land's own beside Jiuding Town's pond ran down the eased bank and flooded the levelled ground. The pond's bank now has a kerb on its high side, level with the eased ground, so the spring stops there.

## Proposals for you (†)

**Where estates stand**
1. Every estate stands outside its town's walls, as a walled quarter of its own 96 to 384 blocks beyond the town's ground (up to 768 when that ring is full). That includes the seats the lore puts inside Tianjing or a city. Places inside the capital's walls wait for 2.5.1.7, with the Charter Courts.
2. Ning's market town is always a full town: the Verdant Spring never claims a small town as its market town.
3. Dugu stands by the highest-lying full town or city of the rim. Tian, Meng, Jin and Rao stand by other rim towns, with Jin by the one farthest east of the capital.
4. Ouyang stands by the city on the lowest land ("a river-mouth city"), Murong by the city nearest the capital ("the busiest road"), Wen and Yue by the city with the fewest estates, and the Southern Granaries by the city south of the capital. The Shangguan and Ouyang branches stand by the city nearest the Furnace and the Verdant Spring.
5. Mu and Ren stand just outside the Vajra and Phoenix lands, with no road.
6. No estate stands north of the capital (the altar mountain), and none stands in front of any town's gate, so the great roads always have their way out.

**How they look**
7. Frames from the data, content from the lore: Hou is a stone fort holding the tomb hall, the lamp court and the hospital ward; Tie is the quarry fort; Ren is a foundry yard round the square of trees; Mu, Lan and Shou are the farm and orchard forms of the ranch; Rao is the salt-road station form of the gatehouse. No estate is drawn as a memorial in this build.
8. Wen and its branches are walled lane quarters with a ledger cellar under the main shop, not warrens under a market, and their lanes are unlit outside the halls (so mobs may walk them at night).
9. A branch wears its own friend sect's colours and banner, and draws one small mark of its own in place of its house's signature piece.
10. Closed estates (Dugu, Wen and its two branches, Mu, Gong, Shou) fly no banner, carry no sign, and keep their gate shut with a wicket door that anyone may open.
11. One named roof each, from the lore: Shangguan's green counting house, Tian's red gatehouse, Cui's black-tiled halls, Wei's white pagoda, and imperial yellow on the Xuan audience halls. Every other roof is in the friend sect's plain colours.
12. Water is drawn inside the estates and never joined to the land's water: the harbour canals, basins and lock, the quench pool and wheel channel, the herb canals, Qiao's ford and Tie's bath. Harbours prefer a site at the sea's edge.
13. No sect stations in estates: forges, vaults and shrines are plain vanilla blocks.
14. Each estate marks the places its quests will use, with no behaviour yet.

**The people**
15. The daily rota above (30 at home for a great house, 22 for a major house, everyone for an established house).
16. Estate kin stand two to four realms under their head, as the families design says ("most two or three under"). Today's town households stand one to four under.
17. The wardens, titles and succession above.
18. Eighty more given names (forty men's, forty women's) for estates only, so that no two people of one household share a name, and no one's given name is the house's surname (no "Xuan Xuan").

**Roads and cost**
19. The roads above.
20. Siting the estates adds about 0.8 seconds to a new world's first tick (measured 0.72 to 0.82 s on four cores; the land is read on worker threads).

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 21,765 checks, 0 failed |
| Old towns (town prints) | pass: towns of plans 16, 17 and 18 draw byte for byte as before (11, 15, 15 and 22 prints, 0 changed; the plan 18 ground, 11 prints, 0 changed); compounds and plain looks 0 failures; the lone family at plan 20 draws as at plan 19 |
| A 2.5.1.3 world | pass: its 245 plans draw as they did, 0 changed |
| The estates' prints | pass: the 38 estates with their gate on the first side, six more turned or on other land, and four towns at plan 20 (96 values pinned), 0 changed, 0 checks failed |
| Old worlds' land files | pass: the 13, 16, 18 and 18 files of earlier worlds unchanged |
| Estate probes | pass: all 38 estates with the gate on each of the four sides (152 drawings): a post and a bed for each person, every post firm to stand on, water held inside, the quest and sign marks, the road starting at the gate, and the plan audit's faults all 0 |
| Sect plan audit | pass: 131 plans, every fault 0 (wall and roof gaps, furnishing, doors, symmetry, dark cells, floors, openings, style, bare ground at gates) |
| Estate siting | pass: 38 of 38 sited, none skipped, no fallback, in 727 ms; the great houses and Xuan lines by a full town or larger 10 of 10; the same with one worker; no estate box meets another site, none on a sect's lands |
| Estate roads | pass: 30 of 30 laid, none given up; no road point inside another estate, none crossing an estate; the great roads unchanged |
| Large doors | pass: 140 leaves in 34 sects, none broken |
| Client test `estatepeople` | pass: the Murong household, 30 of 70 at home (the cap), 24 in sight indoors, none dead, none stacked, none below their post; the server tick 7.4 ms inside against 8.3 ms outside |
| Client test `access` | pass |
| Client test `gates` | pass on the second run; the first run failed one check (a rival disciple had not yet taken the zombie as its target after 40 ticks). Nothing that check runs changed in this build, and the second run, with no file changed, passed |
| Client test `start` | pass: a new character was set down in the market square 10.9 seconds after the creation screen opened |
| Bench of the estates | fluids settled and a second draw identical on every estate benched, but one: a single wall rail on the Eastern Palace (see Known); plans take 2 to 23 ms each |
| Review | four reviews (old worlds, threads, people, blocks), each checked by a second reader, found 10 real faults; all 10 are fixed and the prints pinned after the fixes |
| Pacing | not run, no progression change |

## Known and left for later

- **One wall joint.** On a bench of the Eastern Palace, one diorite wall rail at a chunk edge kept a loose end when the chunk beside it was built much later. The cause is in the building engine and can touch any site, not only estates: a chunk that comes back into play without being reloaded does not get its edge joins mended. A one-line fix is tested and works, but it changes the building engine, so it waits for a Fable audit in a later build.
- **Long estate roads.** Estates stand 99 to 601 blocks from their town's edge, and a road runs to the town's nearest gate, so some estate roads are long (about 760 blocks on average).

## For you to look at

A card in the families thread asks where each great house's estate should stand: beside an existing big town (what this build does), or in a new town of its own. If you choose a town of its own, I will change it in 2.5.1.7.
