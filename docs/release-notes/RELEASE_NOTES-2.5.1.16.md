# Myriad Thunder 2.5.1.16 release notes

2026-11-30. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This build gives the people of the family trees faces of their own. Every one of the 2,077 living people of the trees now wears a hand-style drawn skin with 3D pieces, beards and adornments, and no two in a family look alike. House Xuan, the Emperor included, wears red, gold and black. The beards and adornment engine also dresses the sect disciples. It also brings the fallen disciple who took an arrow to the knee, and Vajra monks who fight with palms. No rule, number or piece of land changes. Items marked † are my choices; following your ruling of 2026-11-29 they stand as approved unless you say otherwise.

**Your answers of 2026-11-30:** the drawn skins replace the composed faces for the people of the trees, and the composed faces stay for families the trees do not hold (your pick on the card). The Eight Trigrams yin and yang wording is approved. The fallen disciples' stories stay as written, set aside for you to flesh out. You left fists and palms to me (below).

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.16-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.16.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. The family skins show in any world made with 2.5.1.7 or later, which holds the people of the trees; the disciples' new looks, the arrow and the palms reach every world.

## How to see it in game

1. **A great house.** Walk into House Murong's estate (west of Luofeng City on the seed "myriad thunder"). Every person there wears their own drawn skin: their hair, beard, robe, wear and finery as their description in the Codex says, with hair buns, crowns, sleeves and beards standing out in 3D.
2. **House Xuan.** In Tianjing's palace, the Emperor and the 119 of the Inner Court wear red, gold and black.
3. **Disciples.** Walk into any sect. Older disciples may wear a beard (light growth from 18, no long beards under 30, more often the higher the rank), and core disciples a little more finery. Unorthodox sects look wilder.
4. **The arrow.** Talk to fallen disciples in the outer yards. Somewhere among them one used to walk the immortal path like you.
5. **Palms.** Watch an unarmed Vajra monk fight: open palms, as their Vajra Subduing Palm.

There are pictures of the Murong household, House Xuan and a gallery of disciples in `screenshots-2.5.1.16/`.

## What it adds

### Family skins (people of the trees)
- **Every living person of the trees has a drawn skin**: 2,094 skins (2,077 living and 17 dead who matter to a story), 2,051 with 3D pieces, about 13,800 cubes in all. They are drawn from the trees' looks and physical descriptions, with no two in a family or seat alike.
- **Where they show.** A person of the trees wears their drawn skin in their estate, their compound in a town, the palace and anywhere else outside a sect. In a sect the sect's robes rule †.
- **Composed faces stay** for the families the trees do not hold (nameless families made with each world), as in 2.5.1.7. A person's height still comes from their look.
- **House Xuan** wears red, gold and black (your ruling of 29 November), the Emperor included. Wear follows standing: the imperial house and core people unworn, family people lightly, servants more.
- **Eight Trigrams families**: men in the yang robe, women in the yin robe.

### The beards and adornment engine
- **Family people**: their written beard and accessory, plus quiet extras by rank (finery, a scar for some wardens and servants, a realm glint in the eye from Core Formation). No sect marks, paint or veils on family people.
- **Disciples**: each of the four looks of every sect, rank and sex is drawn again by the engine: beards by age and rank, brows, hair (a forelock from inner, side locks from core), women's finery by rank, personal trim from core, wilder parts for the unorthodox sects, forearm wraps for the martial sects. 456 looks, 577 of the engine's pieces. The fallen look stays as 2.5.1.9 drew it.

### Small changes
- **An arrow to the knee.** A 151st fallen disciple's story: "I used to walk the immortal path like you, until I took an arrow to the knee."
- **Fists and palms** (you left this to me). Unarmed Vajra monks now strike with palms, after their Vajra Subduing Palm. Fists stay with Iron Mountain, Tiger Crane, Blood Moon and the Dragon Palace (whose founders were the Tide Fist); every other sect, townsfolk and family people use palms.

## Gate and checks

| Check | Result |
|---|---|
| Build and core test | pass, 25,864 checks, 0 failed (2.5.1.15: 25,861). New: every living person of the trees has a drawn skin, and names follow the person's key |
| Old towns, estates and worlds (town prints) | pass: every older set draws as before, 0 changed, including the 2.5.1.3 and 2.5.1.6 worlds, the 2.5.1.6 households and the plan 21 capital and estates |
| Client tests | pass: `skins` (2,723 skin names, none missing a picture; family skins and adorned disciples baked in 0.12 ms each; the drawn figures and fallen look as before; a gallery of Thunder, Eight Trigrams, Frost and the families), `looks` (all 30 of the Murong household in their drawn skins, every picture present; composed faces for the other families as before, 300 at once, none failed; the 445 older skins byte for byte), `estatepeople` (Murong, 70 of 70 tree people, titles), `charter` (the courts, the Inner Court 80 bodies and 95 of 119 at home, the Emperor), `familycodex` |
| Pacing | not run: no progression change |

## Costs (measured)

- **The jar** grows from 17.3 MB to 25.0 MB (2,094 skins, 2,051 pictures of 3D pieces and their files, and the redrawn disciples).
- **Loading:** a skin and its pieces are read the first time a person is seen, 0.12 ms each; a household of 30 is about 4 ms, spread over the frames they come into view.
- **Drawing:** the same as any NPC with 3D pieces since 2.5.1.9; the composer no longer runs for the people of the trees, so their faces cost no video memory of their own.

## Known and left for later

- **243 young men of the trees** (18 to 21 apparent) are drawn with light growth rather than the beard their description gives; the descriptions were not changed.
- **More base faces and hair styles per sect** are still wanted: some disciples differ only in their engine parts.
- **Elders past the four drawn figures** keep their generated looks.

## Proposals for you (†)

1. A person of the trees who is in a sect wears the sect's robes, not their family skin.
2. Homespun for hearth and nameless families, and a 7 to 8 % shade step between people (from the family skins review).

Closes #4, #5 and #6.
