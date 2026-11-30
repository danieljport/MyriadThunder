# Family trees (2026-11-27)

- trees.json: 151 families (44 houses, 104 branches, 3 nameless examples), 2,584 people, 2,077 living. Made by family_trees.py from anchors.json; the same in every world for the named houses.
- descriptions.json: {people: {id: text}, lines: {family id: text}}. Keyed by person id, so never regenerate the trees without remapping descriptions by name.
- anchors.json: what the house lore fixes for each house (heads, heirs, partners, named kin, offices, past heads).
- family_trees.py: the generator (copy of tools/derive/family_trees.py in the mod tree). Run: python3 family_trees.py anchors.json trees.json
- page/: the review page and its data file.

New rules in the generator are proposals until Daniel approves them: realm minimum ages (8, 14, 18, 30, 50, 80, 120, 180), heads at least 48, no lone parents (a late partner is added), lore-named people never get a chance spouse.

## Looks and physical descriptions (added 2026-11-27 20:06Z)
- looks.json: every person's fixed look (skin, hair colour and style, face, eyes, brows, mark, facial hair, build, height, robe cut, shade, trim, accessory, mark of rank, the age they look). Made by looks.py from trees.json, deterministic per person id; no two people of one family or seat share fewer than two visible differences. These are the parts the game will compose in 2.5.1.7. All rules †.
- physical.json: {person id: physical description}, written from looks.json and checked to name every listed part.

## Revision r1 (2.5.1.7, 2026-11-27)
- trees-r1.json (in the mod tree: tools/derive/families-trees/trees.json, sha256 bd3c92c133e296cceef4e47296a899b5687fe86cc965f799aa0bc93a0f5feda9): r0 plus the lore_realms pass (D-H2). The families data wins for the named officers: 59 people take the data's realm, clamped to their head's, and five are raised to their realm's minimum age (xuan:13 71 to 80, yue:13 28 to 30, qiao:13 27 to 30, hou:14 24 to 30, cui:14 20 to 30). No pid, name or link moved. Run in the mod tree: python3 tools/derive/family_trees.py tools/derive/families-trees/anchors.json tools/derive/families-trees/trees.json
- looks-r1.json: looks.py run on r1. The apparent age reads realm and age, so 51 of the 59 moved people have a new apparent age and some a new hair colour, facial hair or (xuan:13) face and style; nobody else changed.
- physical-r1.json: physical.json with 37 of those descriptions re-touched to the r1 looks (tools/derive/families-trees/physical-r1-edits.json, applied and checked by tools/derive/physical_r1.py).
- trees-r1-changed.json: every moved person (old and new realm and age) and every description sentence or family line that states an old realm or age, by sentence match, plus the looks that moved.
- The mod ships the trees as src/main/resources/myriadthunder_family_trees.json, packed by tools/derive/trees_pack.py (structure, seat classes and looks; no prose).

## The trees are lore, not world data (D-H9)
From r1 on, pids are frozen. A later revision may only append people and links: it never moves, renames or deletes a person, and never removes or changes a father, mother, partner or child link of an r1 person. TreeChecks pins a digest (LINKS_R1) over every r1 pid's father, mother, partners, children, sex and name, computed only over pids present in r1, so appends pass and any move fails. A revision that breaks this rule needs a new pack version and a plan for the worlds that already hold the old one.
