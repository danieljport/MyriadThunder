# Myriad Thunder 2.5.1.1 release notes

2026-11-24. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the first families build: every town now has family homes, each sect that the families lore names has a market town nearby, and 60 of the named houses and branches live in the towns where their lore puts them. Items marked † are my proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.1-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.1.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. **This release only changes new worlds**: towns, families and roads in a world made before 2.5.1.1 stay exactly as they were (checked, see the gate). To see the market towns and named houses, start a new world.

## What was wrong

Since the full-size towns (built in 2.4.53, published with 2.4.55), only the capital and the three cities drew family homes. The towns and small towns rolled a number of families but had no lots set aside for them, so none was ever built. A world held about 25 family homes, not the 43 the families design counted on, and all of them were nameless families.

## What 2.5.1.1 adds (new worlds)

- **Family homes in every town.** Towns and small towns now give some of their south-facing house lots to families. Each kind holds at most: small town 4, town 8, city 14, capital 16 †. Beside its named houses a town keeps a few nameless families (small town 1 to 2, town 1 to 3, city 4 to 6, capital 6 to 8 †) while it has room; a small town that its named houses fill keeps none.
- **Market towns beside the sects.** Each sect that a seat text in the families lore names keeps a market town just outside its lands: 17 sects, every one but the Vajra Monastery and the Phoenix Sect, whose families live in villages (a later build). If one of the world's towns already stands that close, it becomes the market town; otherwise a new town is built on a ring just outside the sect's lands, on dry and level land clear of every other place. The six open sects, the Tiger-Crane Dojo and the Wandering Wind get a town, the others a small town †. A market town also keeps that sect's office first, where the sect keeps offices in towns (the hidden sects do not).
- **The named houses take their seats.** 60 houses and branches from the families data live in towns now: the 49 branches whose seat is a city or a town, and the 11 established houses whose home is a house in a town. Each goes where its seat text, name or story puts it: the Lei notary of the court town below Azure Thunder Peak in the Thunder market town, the Tie quarry branch in the Iron Mountain's, the Hu family next to the Tiger-Crane Dojo, the Fu pharmacy and the Cui office of the Valley Road in the Poison Valley's, the Tie yard of the Wandering Road in the Wandering Wind's caravan town, the capital branches in Tianjing, and so on (table below). Yin and Yang stand at the two ends of one street, Yang's house white-roofed and Yin's grey, and their cadet branches ("a town far from the Palace") two streets apart in the city farthest from the Taiji Sword Palace, white and grey again. If a sect's market town is full, a family goes to the town nearest that sect with room; a capital or city seat with no room goes to the city with the fewest named houses.
- **Their homes and people.** A named family's compound wears its house's colour on two banners at the gate and one over the hearth, and the building palette of the sect it is friendliest with (its branch's first friendly tie, else its house's) where that sect has one. So far the family homes can draw the palettes of nine sects (Crimson Furnace, Myriad Sword, Iron Mountain, Tiger-Crane, Vajra, Heavenly Cauldron, Eight Trigrams, Evergreen and Star Palace); a family whose sect is not among them yet, such as the Lei notary below Azure Thunder Peak, wears the plain town palette rather than borrow another sect's. Its head is the named person of the data (Hu Biyao of the Wandering Branch, for one), with the heir or steward the data names, and kin drawn with the house's surname (never the name of another of the house's named people). Walking into the yard shows its name, and the head says "This is the Hu Courtyard of the Wandering Branch, a branch of the Hu Family of the Old Square." Nameless families never take a named house's surname in a new world.
- **Small fixes on the way.** The gate lanterns of a family compound stand on the gate's lintel instead of floating beside it (new towns only), and a town that loses a family zone no longer drops every family after it.

## Where the named houses live (seed "myriad thunder")

A new world on seed "myriad thunder" holds 27 towns (the capital, three cities, nine towns and small towns of the old kinds, and 14 new market towns; three sects claimed a town already close to them). 60 named houses and branches, 0 left without a home, 112 family homes in all.

| Town | Kind | Market town of | Named houses | Nameless families |
|---|---|---|---|---|
| Tianjing, the imperial capital | capital |  | Lei Desk of the Hall of Sects; Wei Hall of Copies; Tian Gatehouse of the Peak Road; Cui Quiet Office of the Hall of Sects | 7 |
| Yunlai City | city | Myriad Sword Pavilion | Shangguan Vault of the Eight Gates; Lei Notary of the Sword Hall; Pei Ninefold Forge, Pavilion Branch | 5 |
| Wutong Town | town |  | Fu Antidote House | 1 |
| Changle Town | small town |  | Du Ninefold Wine House | 1 |
| Pingyao Town | town |  | Kong Teaching House | 2 |
| Baishui City | city |  | Yue Theatre of the Painted Quarter | 5 |
| Luofeng City | city |  | Yin Hall of the Far Town; Yang Hall of the Far Town | 4 |
| Anping Town | town | Azure Thunder Peak | Lei Notary of the Peak Road; Wei Reading-room of the Peak; Sheng Teahouse near the Peak | 2 |
| Tongshan Town | small town |  | Ouyang Toll-house of the Old Bridge | 2 |
| Linjiang Town | town |  | Wen Shop of the Long Way | 1 |
| Heyang Town | small town | Ten-Thousand Poison Valley | Ning Hall of the Quiet Antidote; Wen Shop of the Poison Road; Fu Pharmacy of the Valley Road; Cui Quiet Office of the Poison Road | 0 |
| Songlin Town | town |  | none | 1 |
| Jinsha Town | small town |  | none | 2 |
| Baita Town | small town | Eight Trigrams Hall | Pei Mirror-shop | 1 |
| Yuehu Town | small town | Blood Moon Cult | Sheng Red Tea House; Sheng Teahouse by the Red Lake | 2 |
| Jiuding Town | small town | Heavenly Cauldron Pavilion | Ding Household; Ning Hall at the Cauldron Gate | 2 |
| Longtan Town | small town | Abyssal Dragon Palace | Yue Songhouse by the Lake | 1 |
| Taolin Town | small town | Evergreen Immortal Valley | Ning Hall of the Peach Orchard | 2 |
| Hanhu Town | town | Profound Frost Palace | Ouyang Ferry of the Wide Water; Lei Neutral Desk | 1 |
| Danshi Town | town | Crimson Furnace Valley | Qiao Hall by the Furnace Road; Pei Smithy at the Furnace Gate | 2 |
| Caishi Town | town | Iron Mountain Fist Hall | Ouyang Lock of the Quarry Road; Tie Practice Yard of the Quarry; Bao Masons | 2 |
| Yinlu Town | small town | Soul-Reaping Hall | Rong Last Lantern House; Wen Shop of the Last Hour; Yue Theatre of the Lantern Road; Rong Lantern Court of the Hall Road | 0 |
| Guanxing Town | small town | Primordial Star Palace | Tan Almanac House; Zeng Survey House of the Star Hill; Wei Reading-room of the Star Hill; Tan Print-house of the Hill | 0 |
| Liangyi Town | small town | Taiji Sword Palace | Yin House; Yang House; Wei Scriptorium of the Taiji Palace | 1 |
| Hehu Town | town | Tiger-Crane Dojo | Hu Family of the Old Square; Lei Desk of the Tiger-Crane Dojo; Tie Yard of the Crane Road; Meng Stable Yard of the Crane Pens; Kong Academy at the Dojo | 1 |
| Qingquan Town | town | Verdant Spring Sect | Ning Herb-stall; Fu Pharmacy of the Spring Road | 2 |
| Tuoling Town | town | Wandering Wind Brotherhood | Shangguan Counting-house of the Silent Road; Yue Songhouse of the Wind Inn; Qiao Jade Dice Hall at the Wind Inn; Sheng Teahouse of the Wind Road; Hu Courtyard of the Wandering Branch; Tie Yard of the Wandering Road | 2 |

## Gate and checks

Drop o-2.5.1.1a, `tools/release.sh` with the plan audit: **PASS**.

| Check | Result |
|---|---|
| Build and core tests | 17,151 checks, 0 failed (new: the families data, all 60 seats, names, palettes, Yin and Yang, kin names) |
| Old towns draw as before | `./gradlew townprints`: 11 town prints taken from the unchanged 2.4.61 tree, 0 changed |
| New family zones | every kind holds its full count (4, 8, 14, 16); Yin and Yang 185 to 260 blocks apart on one street, their branches 77 to 78 apart |
| Old worlds' land files | 13, 16, 18 and 18 files unchanged |
| Plan audit, fresh world | 93 plans (all 27 towns among them): 0 wall gaps, roof gaps, blocked doors, dark cells or other faults |
| Large doors | none broken |
| Roads | 39 roads between 37 places, 0 given up, 0 walls |
| Benches (building in a world) | a small town, a city, the Tiger-Crane, Soul-Reaping, Taiji and Poison Valley market towns: every proof line 0, apart from the known flake of mobs trampling farmland in two of them |
| Siting time | 1.8 s for the market towns and seats, 7.1 s for all 263 places |
| Pacing | not run, no progression change |
| Reviews | three rounds of independent review, each finding checked by three skeptics; every confirmed finding fixed |

## Proposals awaiting your approval (†)

- The 17 market towns and the names of the new ones, each "<name> Town": Leixia (Azure Thunder Peak), Jianmen (Myriad Sword Pavilion), Caishi (Iron Mountain Fist Hall), Hehu (Tiger-Crane Dojo), Danshi (Crimson Furnace Valley), Qingquan (Verdant Spring Sect), Hanhu (Profound Frost Palace), Gukou (Ten-Thousand Poison Valley), Yinlu (Soul-Reaping Hall), Yuehu (Blood Moon Cult), Tuoling (Wandering Wind Brotherhood), Longtan (Abyssal Dragon Palace), Jiuding (Heavenly Cauldron Pavilion), Taolin (Evergreen Immortal Valley), Guanxing (Primordial Star Palace), Baita (Eight Trigrams Hall) and Liangyi (Taiji Sword Palace). A sect that claims a town already near it keeps that town's name (on the test seed Anping Town for Azure Thunder Peak, Yunlai City for the Myriad Sword Pavilion and Heyang Town for the Poison Valley).
- Which sects get a town rather than a small town, the ring just outside a sect's lands (up to 900 blocks beyond them, doubled once if nothing fits), and claiming a town already that near.
- The most family homes per kind (4, 8, 14, 16) and the nameless families kept beside the named ones.
- Where each of the 60 seats goes (the seat table in `core/Families.java`, read from the seat texts).
- A named family has five to nine people, like any family, not the `members_target` of the data, so a town of named houses costs no more to keep.
- Banner colour from the house's first colour; building palette from the sect a family is friendliest with, or the plain one where family homes cannot draw that sect's palette yet (ten sects, whose own buildings keep their looks; their palettes can come to family homes in a later build); Yang's white roof on both Yang seats.
- Still open from earlier batches: the items listed in the 2.4.61 notes.

## Not yet done

- **Estates** for the six great and twelve major houses and the 14 estate branches (2.5.1.1a and b), the **six Charter Courts** in the capital (2.5.1.1d), the **41 hamlet branches** and the **hearth families** in villages.
- Signs over the gates (the text comes from the Haiku jobs), standing with families, their quests and joining (2.5.1.2 to 2.5.1.5).
- A Fable siting audit of the market towns (the families design asks for one before the estates).
