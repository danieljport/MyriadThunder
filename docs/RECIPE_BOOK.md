# Myriad Thunder: the recipe book (version 2.4.45)

Generated from the mod's own data, so it matches the game: the crafting recipes come from `data/myriadthunder/recipe/`, the alchemy tables from `Data.RECIPES` (`./gradlew recipedump`). Rebuild with `python3 tools/recipe_book.py <root> RECIPE_BOOK.md`.

Contents: 1. Crafting and stonecutting. 2. Alchemy: ingredients by region, grades, brewing, every pill. 3. Other ways to get pills and what is not crafted.

## 1. Crafting and stonecutting

### Stations and mats

**Formation Core**  (`formation_core`)

```
GCG
CDC
SSS
```
`G` = Gold Ingot, `C` = Low-Grade Qi Crystal, `D` = Diamond, `S` = Stone Bricks

**Herbal Bath**  (`herbal_bath`)

```
P P
PCP
PPP
```
`P` = Planks (any), `C` = Cauldron

**Jade Cultivation Mat**  (`jade_mat`)

```
EEE
EME
ECE
```
`E` = Emerald, `M` = Spirit Silk Cultivation Mat, `C` = High-Grade Qi Crystal

**Heaven-Challenging Altar**  (`master_altar`)

```
G G
BLB
BBB
```
`G` = Gold Ingot, `L` = Lapis Lazuli, `B` = Stone Bricks

**Pill Furnace**  (`pill_furnace`)

```
C C
CFC
SSS
```
`C` = Copper Ingot, `F` = Furnace, `S` = Cobblestone

**Reed Cultivation Mat**  (`reed_mat`)

```
SSS
SSS
```
`S` = Sugar Cane

**Reed Cultivation Mat**  (`reed_mat_wheat`)

```
SSS
SSS
```
`S` = Wheat

**Spirit Silk Cultivation Mat**  (`silk_mat`)

```
 S 
SMS
 C 
```
`S` = String, `M` = Reed Cultivation Mat, `C` = Low-Grade Qi Crystal

**Spirit Forge**  (`spirit_forge`)

```
III
CBC
SSS
```
`I` = Iron Ingot, `C` = Low-Grade Qi Crystal, `B` = Blast Furnace, `S` = Stone Bricks

### Qi crystals

**High-Grade Qi Crystal**  (`qi_crystal_high`)

```
CCC
CCC
CCC
```
`C` = Medium-Grade Qi Crystal

**Immortal-Grade Qi Crystal**  (`qi_crystal_immortal`)

```
CCC
CCC
CCC
```
`C` = Supreme-Grade Qi Crystal

**Low-Grade Qi Crystal**  (`qi_crystal_low`)

```
CCC
CCC
CCC
```
`C` = Lowest-Grade Qi Crystal

**Medium-Grade Qi Crystal**  (`qi_crystal_medium`)

```
CCC
CCC
CCC
```
`C` = Low-Grade Qi Crystal

**Supreme-Grade Qi Crystal**  (`qi_crystal_supreme`)

```
CCC
CCC
CCC
```
`C` = High-Grade Qi Crystal

### Qi vein stones

**High-Grade Qi Vein Stone**  (`spirit_vein_high`)

```
CC
CC
```
`C` = High-Grade Qi Crystal

**Immortal-Grade Qi Vein Stone**  (`spirit_vein_immortal`)

```
CC
CC
```
`C` = Immortal-Grade Qi Crystal

**Low-Grade Qi Vein Stone**  (`spirit_vein_low`)

```
CC
CC
```
`C` = Low-Grade Qi Crystal

**Lowest-Grade Qi Vein Stone**  (`spirit_vein_lowest`)

```
CC
CC
```
`C` = Lowest-Grade Qi Crystal

**Medium-Grade Qi Vein Stone**  (`spirit_vein_medium`)

```
CC
CC
```
`C` = Medium-Grade Qi Crystal

**Supreme-Grade Qi Vein Stone**  (`spirit_vein_supreme`)

```
CC
CC
```
`C` = Supreme-Grade Qi Crystal

### Spirit iron weapons

**Spirit Iron Flying Sword**  (`spirit_iron_flying_sword`)

```
  I
 I 
C  
```
`I` = Iron Ingot, `C` = Low-Grade Qi Crystal

**Spirit Iron Sabre**  (`spirit_iron_sabre`)

```
 I
II
C 
```
`I` = Iron Ingot, `C` = Lowest-Grade Qi Crystal

**Spirit Iron Spear**  (`spirit_iron_spear`)

```
  I
 S 
C  
```
`I` = Iron Ingot, `S` = Stick, `C` = Lowest-Grade Qi Crystal

**Spirit Iron Sword**  (`spirit_iron_sword`)

```
I
I
C
```
`I` = Iron Ingot, `C` = Lowest-Grade Qi Crystal

### Sect building blocks

Eighteen sects, eight blocks each, all decorative. The four base blocks are cut at a **stonecutter** (pick the sect in its list), because crafting grids made of vanilla items could not tell sects apart. Stairs and slabs can also be crafted from the sect's own roof tiles.

| Block | How | Gives |
|---|---|---|
| Bagua Paving | Stonecutter: Stone Bricks | 1 |
| Bagua Paving Slab | Crafting: PPP with `P` = Bagua Paving | 6 |
| Bagua Paving Slab | Stonecutter: Bagua Paving | 2 |
| Bagua Paving Stairs | Crafting: P   / PP  / PPP with `P` = Bagua Paving | 4 |
| Bagua Paving Stairs | Stonecutter: Bagua Paving | 1 |
| Bagua Pillar | Stonecutter: Logs (any) | 1 |
| Bagua Plaster | Stonecutter: Smooth Sandstone | 1 |
| Bagua Roof Tile | Stonecutter: Bricks | 1 |
| Bagua Roof Tile Slab | Crafting: TTT with `T` = Bagua Roof Tile | 6 |
| Bagua Roof Tile Slab | Stonecutter: Bagua Roof Tile | 2 |
| Bagua Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Bagua Roof Tile | 4 |
| Bagua Roof Tile Stairs | Stonecutter: Bagua Roof Tile | 1 |
| Blood Moon Paving | Stonecutter: Stone Bricks | 1 |
| Blood Moon Paving Slab | Crafting: PPP with `P` = Blood Moon Paving | 6 |
| Blood Moon Paving Slab | Stonecutter: Blood Moon Paving | 2 |
| Blood Moon Paving Stairs | Crafting: P   / PP  / PPP with `P` = Blood Moon Paving | 4 |
| Blood Moon Paving Stairs | Stonecutter: Blood Moon Paving | 1 |
| Blood Moon Pillar | Stonecutter: Logs (any) | 1 |
| Blood Moon Plaster | Stonecutter: Smooth Sandstone | 1 |
| Blood Moon Roof Tile | Stonecutter: Bricks | 1 |
| Blood Moon Roof Tile Slab | Crafting: TTT with `T` = Blood Moon Roof Tile | 6 |
| Blood Moon Roof Tile Slab | Stonecutter: Blood Moon Roof Tile | 2 |
| Blood Moon Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Blood Moon Roof Tile | 4 |
| Blood Moon Roof Tile Stairs | Stonecutter: Blood Moon Roof Tile | 1 |
| Cauldron Paving | Stonecutter: Stone Bricks | 1 |
| Cauldron Paving Slab | Crafting: PPP with `P` = Cauldron Paving | 6 |
| Cauldron Paving Slab | Stonecutter: Cauldron Paving | 2 |
| Cauldron Paving Stairs | Crafting: P   / PP  / PPP with `P` = Cauldron Paving | 4 |
| Cauldron Paving Stairs | Stonecutter: Cauldron Paving | 1 |
| Cauldron Pillar | Stonecutter: Logs (any) | 1 |
| Cauldron Plaster | Stonecutter: Smooth Sandstone | 1 |
| Cauldron Roof Tile | Stonecutter: Bricks | 1 |
| Cauldron Roof Tile Slab | Crafting: TTT with `T` = Cauldron Roof Tile | 6 |
| Cauldron Roof Tile Slab | Stonecutter: Cauldron Roof Tile | 2 |
| Cauldron Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Cauldron Roof Tile | 4 |
| Cauldron Roof Tile Stairs | Stonecutter: Cauldron Roof Tile | 1 |
| Dragon Paving | Stonecutter: Stone Bricks | 1 |
| Dragon Paving Slab | Crafting: PPP with `P` = Dragon Paving | 6 |
| Dragon Paving Slab | Stonecutter: Dragon Paving | 2 |
| Dragon Paving Stairs | Crafting: P   / PP  / PPP with `P` = Dragon Paving | 4 |
| Dragon Paving Stairs | Stonecutter: Dragon Paving | 1 |
| Dragon Pillar | Stonecutter: Logs (any) | 1 |
| Dragon Plaster | Stonecutter: Smooth Sandstone | 1 |
| Dragon Roof Tile | Stonecutter: Bricks | 1 |
| Dragon Roof Tile Slab | Crafting: TTT with `T` = Dragon Roof Tile | 6 |
| Dragon Roof Tile Slab | Stonecutter: Dragon Roof Tile | 2 |
| Dragon Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Dragon Roof Tile | 4 |
| Dragon Roof Tile Stairs | Stonecutter: Dragon Roof Tile | 1 |
| Evergreen Paving | Stonecutter: Stone Bricks | 1 |
| Evergreen Paving Slab | Crafting: PPP with `P` = Evergreen Paving | 6 |
| Evergreen Paving Slab | Stonecutter: Evergreen Paving | 2 |
| Evergreen Paving Stairs | Crafting: P   / PP  / PPP with `P` = Evergreen Paving | 4 |
| Evergreen Paving Stairs | Stonecutter: Evergreen Paving | 1 |
| Evergreen Pillar | Stonecutter: Logs (any) | 1 |
| Evergreen Plaster | Stonecutter: Smooth Sandstone | 1 |
| Evergreen Roof Tile | Stonecutter: Bricks | 1 |
| Evergreen Roof Tile Slab | Crafting: TTT with `T` = Evergreen Roof Tile | 6 |
| Evergreen Roof Tile Slab | Stonecutter: Evergreen Roof Tile | 2 |
| Evergreen Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Evergreen Roof Tile | 4 |
| Evergreen Roof Tile Stairs | Stonecutter: Evergreen Roof Tile | 1 |
| Frost Paving | Stonecutter: Stone Bricks | 1 |
| Frost Paving Slab | Crafting: PPP with `P` = Frost Paving | 6 |
| Frost Paving Slab | Stonecutter: Frost Paving | 2 |
| Frost Paving Stairs | Crafting: P   / PP  / PPP with `P` = Frost Paving | 4 |
| Frost Paving Stairs | Stonecutter: Frost Paving | 1 |
| Frost Pillar | Stonecutter: Logs (any) | 1 |
| Frost Plaster | Stonecutter: Smooth Sandstone | 1 |
| Frost Roof Tile | Stonecutter: Bricks | 1 |
| Frost Roof Tile Slab | Crafting: TTT with `T` = Frost Roof Tile | 6 |
| Frost Roof Tile Slab | Stonecutter: Frost Roof Tile | 2 |
| Frost Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Frost Roof Tile | 4 |
| Frost Roof Tile Stairs | Stonecutter: Frost Roof Tile | 1 |
| Furnace Paving | Stonecutter: Stone Bricks | 1 |
| Furnace Paving Slab | Crafting: PPP with `P` = Furnace Paving | 6 |
| Furnace Paving Slab | Stonecutter: Furnace Paving | 2 |
| Furnace Paving Stairs | Crafting: P   / PP  / PPP with `P` = Furnace Paving | 4 |
| Furnace Paving Stairs | Stonecutter: Furnace Paving | 1 |
| Furnace Pillar | Stonecutter: Logs (any) | 1 |
| Furnace Plaster | Stonecutter: Smooth Sandstone | 1 |
| Furnace Roof Tile | Stonecutter: Bricks | 1 |
| Furnace Roof Tile Slab | Crafting: TTT with `T` = Furnace Roof Tile | 6 |
| Furnace Roof Tile Slab | Stonecutter: Furnace Roof Tile | 2 |
| Furnace Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Furnace Roof Tile | 4 |
| Furnace Roof Tile Stairs | Stonecutter: Furnace Roof Tile | 1 |
| Iron Mountain Paving | Stonecutter: Stone Bricks | 1 |
| Iron Mountain Paving Slab | Crafting: PPP with `P` = Iron Mountain Paving | 6 |
| Iron Mountain Paving Slab | Stonecutter: Iron Mountain Paving | 2 |
| Iron Mountain Paving Stairs | Crafting: P   / PP  / PPP with `P` = Iron Mountain Paving | 4 |
| Iron Mountain Paving Stairs | Stonecutter: Iron Mountain Paving | 1 |
| Iron Mountain Pillar | Stonecutter: Logs (any) | 1 |
| Iron Mountain Plaster | Stonecutter: Smooth Sandstone | 1 |
| Iron Mountain Roof Tile | Stonecutter: Bricks | 1 |
| Iron Mountain Roof Tile Slab | Crafting: TTT with `T` = Iron Mountain Roof Tile | 6 |
| Iron Mountain Roof Tile Slab | Stonecutter: Iron Mountain Roof Tile | 2 |
| Iron Mountain Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Iron Mountain Roof Tile | 4 |
| Iron Mountain Roof Tile Stairs | Stonecutter: Iron Mountain Roof Tile | 1 |
| Phoenix Paving | Stonecutter: Stone Bricks | 1 |
| Phoenix Paving Slab | Crafting: PPP with `P` = Phoenix Paving | 6 |
| Phoenix Paving Slab | Stonecutter: Phoenix Paving | 2 |
| Phoenix Paving Stairs | Crafting: P   / PP  / PPP with `P` = Phoenix Paving | 4 |
| Phoenix Paving Stairs | Stonecutter: Phoenix Paving | 1 |
| Phoenix Pillar | Stonecutter: Logs (any) | 1 |
| Phoenix Plaster | Stonecutter: Smooth Sandstone | 1 |
| Phoenix Roof Tile | Stonecutter: Bricks | 1 |
| Phoenix Roof Tile Slab | Crafting: TTT with `T` = Phoenix Roof Tile | 6 |
| Phoenix Roof Tile Slab | Stonecutter: Phoenix Roof Tile | 2 |
| Phoenix Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Phoenix Roof Tile | 4 |
| Phoenix Roof Tile Stairs | Stonecutter: Phoenix Roof Tile | 1 |
| Poison Paving | Stonecutter: Stone Bricks | 1 |
| Poison Paving Slab | Crafting: PPP with `P` = Poison Paving | 6 |
| Poison Paving Slab | Stonecutter: Poison Paving | 2 |
| Poison Paving Stairs | Crafting: P   / PP  / PPP with `P` = Poison Paving | 4 |
| Poison Paving Stairs | Stonecutter: Poison Paving | 1 |
| Poison Pillar | Stonecutter: Logs (any) | 1 |
| Poison Plaster | Stonecutter: Smooth Sandstone | 1 |
| Poison Roof Tile | Stonecutter: Bricks | 1 |
| Poison Roof Tile Slab | Crafting: TTT with `T` = Poison Roof Tile | 6 |
| Poison Roof Tile Slab | Stonecutter: Poison Roof Tile | 2 |
| Poison Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Poison Roof Tile | 4 |
| Poison Roof Tile Stairs | Stonecutter: Poison Roof Tile | 1 |
| Soul Paving | Stonecutter: Stone Bricks | 1 |
| Soul Paving Slab | Crafting: PPP with `P` = Soul Paving | 6 |
| Soul Paving Slab | Stonecutter: Soul Paving | 2 |
| Soul Paving Stairs | Crafting: P   / PP  / PPP with `P` = Soul Paving | 4 |
| Soul Paving Stairs | Stonecutter: Soul Paving | 1 |
| Soul Pillar | Stonecutter: Logs (any) | 1 |
| Soul Plaster | Stonecutter: Smooth Sandstone | 1 |
| Soul Roof Tile | Stonecutter: Bricks | 1 |
| Soul Roof Tile Slab | Crafting: TTT with `T` = Soul Roof Tile | 6 |
| Soul Roof Tile Slab | Stonecutter: Soul Roof Tile | 2 |
| Soul Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Soul Roof Tile | 4 |
| Soul Roof Tile Stairs | Stonecutter: Soul Roof Tile | 1 |
| Star Palace Paving | Stonecutter: Stone Bricks | 1 |
| Star Palace Paving Slab | Crafting: PPP with `P` = Star Palace Paving | 6 |
| Star Palace Paving Slab | Stonecutter: Star Palace Paving | 2 |
| Star Palace Paving Stairs | Crafting: P   / PP  / PPP with `P` = Star Palace Paving | 4 |
| Star Palace Paving Stairs | Stonecutter: Star Palace Paving | 1 |
| Star Palace Pillar | Stonecutter: Logs (any) | 1 |
| Star Palace Plaster | Stonecutter: Smooth Sandstone | 1 |
| Star Palace Roof Tile | Stonecutter: Bricks | 1 |
| Star Palace Roof Tile Slab | Crafting: TTT with `T` = Star Palace Roof Tile | 6 |
| Star Palace Roof Tile Slab | Stonecutter: Star Palace Roof Tile | 2 |
| Star Palace Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Star Palace Roof Tile | 4 |
| Star Palace Roof Tile Stairs | Stonecutter: Star Palace Roof Tile | 1 |
| Sword Paving | Stonecutter: Stone Bricks | 1 |
| Sword Paving Slab | Crafting: PPP with `P` = Sword Paving | 6 |
| Sword Paving Slab | Stonecutter: Sword Paving | 2 |
| Sword Paving Stairs | Crafting: P   / PP  / PPP with `P` = Sword Paving | 4 |
| Sword Paving Stairs | Stonecutter: Sword Paving | 1 |
| Sword Pillar | Stonecutter: Logs (any) | 1 |
| Sword Plaster | Stonecutter: Smooth Sandstone | 1 |
| Sword Roof Tile | Stonecutter: Bricks | 1 |
| Sword Roof Tile Slab | Crafting: TTT with `T` = Sword Roof Tile | 6 |
| Sword Roof Tile Slab | Stonecutter: Sword Roof Tile | 2 |
| Sword Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Sword Roof Tile | 4 |
| Sword Roof Tile Stairs | Stonecutter: Sword Roof Tile | 1 |
| Taiji Sword Paving | Stonecutter: Stone Bricks | 1 |
| Taiji Sword Paving Slab | Crafting: PPP with `P` = Taiji Sword Paving | 6 |
| Taiji Sword Paving Slab | Stonecutter: Taiji Sword Paving | 2 |
| Taiji Sword Paving Stairs | Crafting: P   / PP  / PPP with `P` = Taiji Sword Paving | 4 |
| Taiji Sword Paving Stairs | Stonecutter: Taiji Sword Paving | 1 |
| Taiji Sword Pillar | Stonecutter: Logs (any) | 1 |
| Taiji Sword Plaster | Stonecutter: Smooth Sandstone | 1 |
| Taiji Sword Roof Tile | Stonecutter: Bricks | 1 |
| Taiji Sword Roof Tile Slab | Crafting: TTT with `T` = Taiji Sword Roof Tile | 6 |
| Taiji Sword Roof Tile Slab | Stonecutter: Taiji Sword Roof Tile | 2 |
| Taiji Sword Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Taiji Sword Roof Tile | 4 |
| Taiji Sword Roof Tile Stairs | Stonecutter: Taiji Sword Roof Tile | 1 |
| Thunder Paving | Stonecutter: Stone Bricks | 1 |
| Thunder Paving Slab | Crafting: PPP with `P` = Thunder Paving | 6 |
| Thunder Paving Slab | Stonecutter: Thunder Paving | 2 |
| Thunder Paving Stairs | Crafting: P   / PP  / PPP with `P` = Thunder Paving | 4 |
| Thunder Paving Stairs | Stonecutter: Thunder Paving | 1 |
| Thunder Pillar | Stonecutter: Logs (any) | 1 |
| Thunder Plaster | Stonecutter: Smooth Sandstone | 1 |
| Thunder Roof Tile | Stonecutter: Bricks | 1 |
| Thunder Roof Tile Slab | Crafting: TTT with `T` = Thunder Roof Tile | 6 |
| Thunder Roof Tile Slab | Stonecutter: Thunder Roof Tile | 2 |
| Thunder Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Thunder Roof Tile | 4 |
| Thunder Roof Tile Stairs | Stonecutter: Thunder Roof Tile | 1 |
| Vajra Paving | Stonecutter: Stone Bricks | 1 |
| Vajra Paving Slab | Crafting: PPP with `P` = Vajra Paving | 6 |
| Vajra Paving Slab | Stonecutter: Vajra Paving | 2 |
| Vajra Paving Stairs | Crafting: P   / PP  / PPP with `P` = Vajra Paving | 4 |
| Vajra Paving Stairs | Stonecutter: Vajra Paving | 1 |
| Vajra Pillar | Stonecutter: Logs (any) | 1 |
| Vajra Plaster | Stonecutter: Smooth Sandstone | 1 |
| Vajra Roof Tile | Stonecutter: Bricks | 1 |
| Vajra Roof Tile Slab | Crafting: TTT with `T` = Vajra Roof Tile | 6 |
| Vajra Roof Tile Slab | Stonecutter: Vajra Roof Tile | 2 |
| Vajra Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Vajra Roof Tile | 4 |
| Vajra Roof Tile Stairs | Stonecutter: Vajra Roof Tile | 1 |
| Verdant Paving | Stonecutter: Stone Bricks | 1 |
| Verdant Paving Slab | Crafting: PPP with `P` = Verdant Paving | 6 |
| Verdant Paving Slab | Stonecutter: Verdant Paving | 2 |
| Verdant Paving Stairs | Crafting: P   / PP  / PPP with `P` = Verdant Paving | 4 |
| Verdant Paving Stairs | Stonecutter: Verdant Paving | 1 |
| Verdant Pillar | Stonecutter: Logs (any) | 1 |
| Verdant Plaster | Stonecutter: Smooth Sandstone | 1 |
| Verdant Roof Tile | Stonecutter: Bricks | 1 |
| Verdant Roof Tile Slab | Crafting: TTT with `T` = Verdant Roof Tile | 6 |
| Verdant Roof Tile Slab | Stonecutter: Verdant Roof Tile | 2 |
| Verdant Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Verdant Roof Tile | 4 |
| Verdant Roof Tile Stairs | Stonecutter: Verdant Roof Tile | 1 |
| Wind Paving | Stonecutter: Stone Bricks | 1 |
| Wind Paving Slab | Crafting: PPP with `P` = Wind Paving | 6 |
| Wind Paving Slab | Stonecutter: Wind Paving | 2 |
| Wind Paving Stairs | Crafting: P   / PP  / PPP with `P` = Wind Paving | 4 |
| Wind Paving Stairs | Stonecutter: Wind Paving | 1 |
| Wind Pillar | Stonecutter: Logs (any) | 1 |
| Wind Plaster | Stonecutter: Smooth Sandstone | 1 |
| Wind Roof Tile | Stonecutter: Bricks | 1 |
| Wind Roof Tile Slab | Crafting: TTT with `T` = Wind Roof Tile | 6 |
| Wind Roof Tile Slab | Stonecutter: Wind Roof Tile | 2 |
| Wind Roof Tile Stairs | Crafting: T   / TT  / TTT with `T` = Wind Roof Tile | 4 |
| Wind Roof Tile Stairs | Stonecutter: Wind Roof Tile | 1 |

### Other

**Attack Array** (`attack_array`): S = Smooth Stone or Polished Andesite, C = Low-Grade Qi Crystal or Medium-Grade Qi Crystal or High-Grade Qi Crystal or Supreme-Grade Qi Crystal or Immortal-Grade Qi Crystal, I = Cold Iron Ingot

**Attack Talisman** (`attack_talisman`): minecraft:crafting_shapeless

**Barrier Array** (`barrier_array`): S = Smooth Stone or Polished Andesite, C = Low-Grade Qi Crystal or Medium-Grade Qi Crystal or High-Grade Qi Crystal or Supreme-Grade Qi Crystal or Immortal-Grade Qi Crystal, I = Jade

**Barrier Talisman** (`barrier_talisman`): minecraft:crafting_shapeless

**Cold Iron Belt Clasp** (`cold_iron_belt_clasp`): I = Cold Iron Ingot, L = Leather

**Cold Iron Ingot** (`cold_iron_ingot_from_blasting_deepslate_ore`): minecraft:blasting

**Cold Iron Ingot** (`cold_iron_ingot_from_blasting_ore`): minecraft:blasting

**Cold Iron Ingot** (`cold_iron_ingot_from_blasting_raw`): minecraft:blasting

**Cold Iron Ingot** (`cold_iron_ingot_from_smelting_deepslate_ore`): minecraft:smelting

**Cold Iron Ingot** (`cold_iron_ingot_from_smelting_ore`): minecraft:smelting

**Cold Iron Ingot** (`cold_iron_ingot_from_smelting_raw`): minecraft:smelting

**Cold Iron Pendant** (`cold_iron_pendant`): I = Cold Iron Ingot, Q = Lowest-Grade Qi Crystal, S = String

**Cold Iron Ring** (`cold_iron_ring`): I = Cold Iron Ingot, Q = Lowest-Grade Qi Crystal

**Cold Iron Spirit Boots** (`cold_iron_spirit_boots`): I = Cold Iron Ingot, Q = Low-Grade Qi Crystal

**Cold Iron Spirit Greaves** (`cold_iron_spirit_greaves`): I = Cold Iron Ingot, Q = Low-Grade Qi Crystal

**Cold Iron Spirit Helm** (`cold_iron_spirit_helm`): I = Cold Iron Ingot, Q = Low-Grade Qi Crystal

**Cold Iron Spirit Vest** (`cold_iron_spirit_vest`): I = Cold Iron Ingot, Q = Low-Grade Qi Crystal

**Cotton** (`cotton`): minecraft:crafting_shapeless

**Cotton Robe** (`cotton_robe`): C = Cotton

**Formation Token** (`formation_token`): minecraft:crafting_shapeless

**Gold-Essence Copper Ingot** (`gold_essence_copper_ingot`): minecraft:crafting_shapeless

**Grand Cherry Door** (`grand_door_cherry`): T = Tall Cherry Door, I = Iron Ingot

**Grand Dark Oak Door** (`grand_door_dark_oak`): T = Tall Dark Oak Door, I = Iron Ingot

**Grand Red Lacquer Door** (`grand_door_red_lacquer`): T = Tall Red Lacquer Door, I = Iron Ingot

**Grand Spruce Door** (`grand_door_spruce`): T = Tall Spruce Door, I = Iron Ingot

**Healing Array** (`healing_array`): S = Smooth Stone or Polished Andesite, C = Low-Grade Qi Crystal or Medium-Grade Qi Crystal or High-Grade Qi Crystal or Supreme-Grade Qi Crystal or Immortal-Grade Qi Crystal, I = Spirit Herb

**Healing Talisman** (`healing_talisman`): minecraft:crafting_shapeless

**Herb Infuser** (`herb_infuser`): C = Copper Ingot, F = Campfire, H = Spirit Herb

**Incense Burner** (`incense_burner`): C = Copper Ingot, K = Charcoal

**Jade Belt Clasp** (`jade_belt_clasp`): I = Jade, L = Leather

**Jade Formation Core** (`jade_formation_core`): J = Jade, C = Low-Grade Qi Crystal

**Jade Pendant** (`jade_pendant`): I = Jade, Q = Low-Grade Qi Crystal, S = String

**Jade Pillar** (`jade_pillar`): T = Jade Tiles

**Jade Ring** (`jade_ring`): I = Jade, Q = Low-Grade Qi Crystal

**Jade Silk** (`jade_silk`): minecraft:crafting_shapeless

**Jade Silk Robe** (`jade_silk_robe`): C = Jade Silk

**Jade Tiles** (`jade_tiles`): J = Jade

**Lecture Podium** (`lecture_podium`): minecraft:crafting_shapeless

**Meteorite Steel Spirit Boots** (`meteorite_steel_spirit_boots`): I = Meteorite Steel Ingot, Q = Medium-Grade Qi Crystal

**Meteorite Steel Spirit Greaves** (`meteorite_steel_spirit_greaves`): I = Meteorite Steel Ingot, Q = Medium-Grade Qi Crystal

**Meteorite Steel Spirit Helm** (`meteorite_steel_spirit_helm`): I = Meteorite Steel Ingot, Q = Medium-Grade Qi Crystal

**Meteorite Steel Spirit Vest** (`meteorite_steel_spirit_vest`): I = Meteorite Steel Ingot, Q = Medium-Grade Qi Crystal

**Qiankun Pouch** (`qiankun_pouch`): S = String, C = Silk Cloth, Q = Low-Grade Qi Crystal

**Sacrifice Array Core** (`sacrifice_array`): S = Smooth Stone or Polished Andesite, C = Bone Block, I = Spirit Herb

**Sealing Array** (`sealing_array`): S = Smooth Stone or Polished Andesite, C = Low-Grade Qi Crystal or Medium-Grade Qi Crystal or High-Grade Qi Crystal or Supreme-Grade Qi Crystal or Immortal-Grade Qi Crystal, I = Ender Pearl

**Sealing Talisman** (`sealing_talisman`): minecraft:crafting_shapeless

**Silk Cloth** (`silk_cloth`): C = Cotton

**Silk Robe** (`silk_robe`): C = Silk Cloth

**Spatial Ring** (`spatial_ring`): E = Ender Pearl, M = Meteorite Steel Ingot, R = Jade Ring, Q = Medium-Grade Qi Crystal

**Spirit Steel Belt Clasp** (`spirit_steel_belt_clasp`): I = Spirit Steel Ingot, L = Leather

**Spirit Steel Ingot** (`spirit_steel_ingot`): minecraft:crafting_shapeless

**Spirit Steel Pendant** (`spirit_steel_pendant`): I = Spirit Steel Ingot, Q = Medium-Grade Qi Crystal, S = String

**Spirit Steel Ring** (`spirit_steel_ring`): I = Spirit Steel Ingot, Q = Medium-Grade Qi Crystal

**Spirit Steel Spirit Boots** (`spirit_steel_spirit_boots`): I = Spirit Steel Ingot, Q = High-Grade Qi Crystal

**Spirit Steel Spirit Greaves** (`spirit_steel_spirit_greaves`): I = Spirit Steel Ingot, Q = High-Grade Qi Crystal

**Spirit Steel Spirit Helm** (`spirit_steel_spirit_helm`): I = Spirit Steel Ingot, Q = High-Grade Qi Crystal

**Spirit Steel Spirit Vest** (`spirit_steel_spirit_vest`): I = Spirit Steel Ingot, Q = High-Grade Qi Crystal

**Sumeru Ring** (`sumeru_ring`): E = Ender Eye, S = Spirit Steel Ingot, R = Spatial Ring, Q = High-Grade Qi Crystal

**Tall Cherry Door** (`tall_door_cherry`): D = Cherry Door

**Tall Dark Oak Door** (`tall_door_dark_oak`): D = Dark Oak Door

**Tall Red Lacquer Door** (`tall_door_red_lacquer`): D = Crimson Door, N = Gold Nugget

**Tall Spruce Door** (`tall_door_spruce`): D = Spruce Door

**Thermal Array Core** (`thermal_array`): S = Smooth Stone or Polished Andesite, C = Blaze Powder, I = Cold Iron Ingot

**Tribulation Array Core** (`tribulation_array`): S = Smooth Stone or Polished Andesite, C = Lightning Rod, I = Jade

**Wanderer's Journal** (`wanderers_journal`): minecraft:crafting_shapeless

## 2. Alchemy

Brewed in the Pill Furnace. A brew takes the ingredients, runs for its brew time (shorter with furnace speed boosts) and succeeds with a chance that starts at the recipe's base and rises with your alchemy level; a recipe opens once you have reached its region. Every successful pill has a grade:

| Grade | Han | Strength |
|---|---|---|
| Low | 下品 | x0.75 |
| Mid | 中品 | x1 |
| High | 上品 | x1.3 |
| Peak | 極品 | x1.7 |

### Ingredients by region

Each region (tier) has two herbs, a beast core from its creatures and a master core from its master. A tier-N recipe asks for ingredients of tier N.

| Tier | Region | Common herb | Rare herb | Beast core | Master core (from) |
|---|---|---|---|---|---|
| 1 | Misty Pine Foothills | Spirit Grass | Dewdrop Lotus | Beast Core | Twin-Serpent Core (Twin-Headed Crimson Serpent) |
| 2 | Jade Cloud Valley | Cloud Mushroom | Jade Bamboo Heart | Demon Core | Roc Spirit Core (Jadewing Roc) |
| 3 | Crimson Ember Wastes | Fire Lotus | Sunstone Root | Flame Core | Flamecrown Core (Flamecrown Lion) |
| 4 | Thunderclap Highlands | Thunder Bamboo | Storm Orchid | Thunder Core | Qilin Thunder Core (Thunder Qilin) |
| 5 | Frostmirror Lake | Moon Kelp | Frost Pearl Lily | Frost Core | Kun Abyss Core (Glacier Kun) |
| 6 | Four-Pillar Ruins | Axis Moss | Earthblood Ginseng | Stone Core | Titan Heart Core (Four-Axis Titan) |
| 7 | Galeborn Sky Islands | Windchime Lily | Cloudsilk Fruit | Gale Core | Phoenix Core (Storm Phoenix) |
| 8 | Starfall Desert | Star Moss | Meteor Fern | Star Core | Star-Devourer Core (Star-Devouring Toad) |
| 9 | Abyssal Rift | Shadow Lotus | Netherbloom | Abyss Core | Devil Lord Core (Abyssal Devil Lord) |
| 10 | Heavenpiercing Peak | Tribulation Thunderwood | Heaven Dew | Heaven Core | Heart of Heaven's Will (Will of Heaven) |

### Breakthrough pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Qi Building Pill | 1 | 6 x Spirit Grass, 4 x Dewdrop Lotus, 2 x Beast Core, 1 x Twin-Serpent Core | 3 min 36 s | 60% | Needed to break through from Qi Refining to Qi Building. A finer grade softens the tribulation. |
| Core Formation Pill | 2 | 6 x Cloud Mushroom, 4 x Jade Bamboo Heart, 2 x Demon Core, 1 x Roc Spirit Core | 4 min 12 s | 60% | Needed to break through from Qi Building to Core Formation. A finer grade softens the tribulation. |
| Nascent Soul Pill | 3 | 6 x Fire Lotus, 4 x Sunstone Root, 2 x Flame Core, 1 x Flamecrown Core | 4 min 48 s | 60% | Needed to break through from Core Formation to Nascent Soul. A finer grade softens the tribulation. |
| Heaven-Completing Pill | 4 | 6 x Thunder Bamboo, 4 x Storm Orchid, 2 x Thunder Core, 1 x Qilin Thunder Core | 5 min 24 s | 60% | Needed to break through from Nascent Soul to Heavenly Being. A finer grade softens the tribulation. |
| Axis-Founding Pill | 5 | 6 x Moon Kelp, 4 x Frost Pearl Lily, 2 x Frost Core, 1 x Kun Abyss Core | 6 min | 60% | Needed to break through from Heavenly Being to Four Axis. A finer grade softens the tribulation. |
| Integration Pill | 6 | 6 x Axis Moss, 4 x Earthblood Ginseng, 2 x Stone Core, 1 x Titan Heart Core | 6 min 36 s | 60% | Needed to break through from Four Axis to Integration. A finer grade softens the tribulation. |
| Star-Shattering Pill | 7 | 6 x Windchime Lily, 4 x Cloudsilk Fruit, 2 x Gale Core, 1 x Phoenix Core | 7 min 12 s | 60% | Needed to break through from Integration to Star Shattering. A finer grade softens the tribulation. |
| Sacred Vessel Pill | 8 | 6 x Star Moss, 4 x Meteor Fern, 2 x Star Core, 1 x Star-Devourer Core | 7 min 48 s | 60% | Needed to break through from Star Shattering to Sacred Vessel. A finer grade softens the tribulation. |
| True Person Pill | 9 | 6 x Shadow Lotus, 4 x Netherbloom, 2 x Abyss Core, 1 x Devil Lord Core | 8 min 24 s | 60% | Needed to break through from Sacred Vessel to Quasi-Immortal. A finer grade softens the tribulation. |
| Vestige Liberation Pill | 10 | 6 x Tribulation Thunderwood, 4 x Heaven Dew, 2 x Heaven Core, 1 x Heart of Heaven's Will | 9 min | 60% | Needed to break through from Quasi-Immortal to True Immortal. A finer grade softens the tribulation. |

### Qi Gathering pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Qi Gathering Pill | 1 | 3 x Spirit Grass | 20 s | 75% | Cultivation x1.92 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 2 | 3 x Cloud Mushroom | 20 s | 75% | Cultivation x2.04 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 3 | 3 x Fire Lotus | 20 s | 75% | Cultivation x2.16 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 4 | 3 x Thunder Bamboo | 20 s | 75% | Cultivation x2.28 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 5 | 3 x Moon Kelp | 20 s | 75% | Cultivation x2.40 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 6 | 3 x Axis Moss | 20 s | 75% | Cultivation x2.52 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 7 | 3 x Windchime Lily | 20 s | 75% | Cultivation x2.64 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 8 | 3 x Star Moss | 20 s | 75% | Cultivation x2.76 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 9 | 3 x Shadow Lotus | 20 s | 75% | Cultivation x2.88 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Qi Gathering Pill | 10 | 3 x Tribulation Thunderwood | 20 s | 75% | Cultivation x3.00 for 5 minutes of play at Mid grade (stacks to 60 minutes). |

### Enlightenment pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Enlightenment Pill | 1 | 2 x Spirit Grass, 1 x Dewdrop Lotus | 45 s | 75% | Insight x1.92 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 2 | 2 x Cloud Mushroom, 1 x Jade Bamboo Heart | 45 s | 75% | Insight x2.04 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 3 | 2 x Fire Lotus, 1 x Sunstone Root | 45 s | 75% | Insight x2.16 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 4 | 2 x Thunder Bamboo, 1 x Storm Orchid | 45 s | 75% | Insight x2.28 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 5 | 2 x Moon Kelp, 1 x Frost Pearl Lily | 45 s | 75% | Insight x2.40 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 6 | 2 x Axis Moss, 1 x Earthblood Ginseng | 45 s | 75% | Insight x2.52 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 7 | 2 x Windchime Lily, 1 x Cloudsilk Fruit | 45 s | 75% | Insight x2.64 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 8 | 2 x Star Moss, 1 x Meteor Fern | 45 s | 75% | Insight x2.76 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 9 | 2 x Shadow Lotus, 1 x Netherbloom | 45 s | 75% | Insight x2.88 for 5 minutes of play at Mid grade (stacks to 60 minutes). |
| Enlightenment Pill | 10 | 2 x Tribulation Thunderwood, 1 x Heaven Dew | 45 s | 75% | Insight x3.00 for 5 minutes of play at Mid grade (stacks to 60 minutes). |

### Thunder Ward pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Thunder Ward Pill | 2 | 1 x Jade Bamboo Heart, 2 x Demon Core | 90 s | 75% | +12% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 3 | 1 x Sunstone Root, 2 x Flame Core | 90 s | 75% | +13% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 4 | 1 x Storm Orchid, 2 x Thunder Core | 90 s | 75% | +14% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 5 | 1 x Frost Pearl Lily, 2 x Frost Core | 90 s | 75% | +15% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 6 | 1 x Earthblood Ginseng, 2 x Stone Core | 90 s | 75% | +16% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 7 | 1 x Cloudsilk Fruit, 2 x Gale Core | 90 s | 75% | +17% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 8 | 1 x Meteor Fern, 2 x Star Core | 90 s | 75% | +18% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 9 | 1 x Netherbloom, 2 x Abyss Core | 90 s | 75% | +19% resistance at your next tribulation or duel at Mid grade (hold up to 2). |
| Thunder Ward Pill | 10 | 1 x Heaven Dew, 2 x Heaven Core | 90 s | 75% | +20% resistance at your next tribulation or duel at Mid grade (hold up to 2). |

### Martial Essence pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Martial Essence Pill | 1 | 2 x Spirit Grass, 2 x Beast Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 2 | 2 x Cloud Mushroom, 2 x Demon Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 3 | 2 x Fire Lotus, 2 x Flame Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 4 | 2 x Thunder Bamboo, 2 x Thunder Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 5 | 2 x Moon Kelp, 2 x Frost Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 6 | 2 x Axis Moss, 2 x Stone Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 7 | 2 x Windchime Lily, 2 x Gale Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 8 | 2 x Star Moss, 2 x Star Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 9 | 2 x Shadow Lotus, 2 x Abyss Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |
| Martial Essence Pill | 10 | 2 x Tribulation Thunderwood, 2 x Heaven Core | 50 s | 75% | Martial experience worth about 30 fights, at Mid grade. |

### Longevity pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Longevity Pill | 1 | 3 x Spirit Grass, 2 x Dewdrop Lotus, 1 x Beast Core | 2 min | 70% | +12 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 2 | 3 x Cloud Mushroom, 2 x Jade Bamboo Heart, 1 x Demon Core | 2 min | 70% | +18 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 3 | 3 x Fire Lotus, 2 x Sunstone Root, 1 x Flame Core | 2 min | 70% | +24 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 4 | 3 x Thunder Bamboo, 2 x Storm Orchid, 1 x Thunder Core | 2 min | 70% | +30 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 5 | 3 x Moon Kelp, 2 x Frost Pearl Lily, 1 x Frost Core | 2 min | 70% | +36 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 6 | 3 x Axis Moss, 2 x Earthblood Ginseng, 1 x Stone Core | 2 min | 70% | +42 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 7 | 3 x Windchime Lily, 2 x Cloudsilk Fruit, 1 x Gale Core | 2 min | 70% | +48 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 8 | 3 x Star Moss, 2 x Meteor Fern, 1 x Star Core | 2 min | 70% | +54 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 9 | 3 x Shadow Lotus, 2 x Netherbloom, 1 x Abyss Core | 2 min | 70% | +60 years of lifespan at Mid grade. Your body takes three of each tier. |
| Longevity Pill | 10 | 3 x Tribulation Thunderwood, 2 x Heaven Dew, 1 x Heaven Core | 2 min | 70% | +66 years of lifespan at Mid grade. Your body takes three of each tier. |

### Yin-Yang Harmony pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Yin-Yang Harmony Pill | 1 | 2 x Spirit Grass, 2 x Dewdrop Lotus | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 2 | 2 x Cloud Mushroom, 2 x Jade Bamboo Heart | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 3 | 2 x Fire Lotus, 2 x Sunstone Root | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 4 | 2 x Thunder Bamboo, 2 x Storm Orchid | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 5 | 2 x Moon Kelp, 2 x Frost Pearl Lily | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 6 | 2 x Axis Moss, 2 x Earthblood Ginseng | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 7 | 2 x Windchime Lily, 2 x Cloudsilk Fruit | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 8 | 2 x Star Moss, 2 x Meteor Fern | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 9 | 2 x Shadow Lotus, 2 x Netherbloom | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |
| Yin-Yang Harmony Pill | 10 | 2 x Tribulation Thunderwood, 2 x Heaven Dew | 60 s | 75% | Moves your Taiji balance 20 toward the centre at Mid grade. |

### Attribute pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Ox Strength Pill (Strength) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 1 | 2 x Dewdrop Lotus, 1 x Beast Core | 60 s | 75% | +2 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 2 | 2 x Jade Bamboo Heart, 1 x Demon Core | 60 s | 75% | +2.5 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 3 | 2 x Sunstone Root, 1 x Flame Core | 60 s | 75% | +3 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 4 | 2 x Storm Orchid, 1 x Thunder Core | 60 s | 75% | +3.5 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 5 | 2 x Frost Pearl Lily, 1 x Frost Core | 60 s | 75% | +4 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 6 | 2 x Earthblood Ginseng, 1 x Stone Core | 60 s | 75% | +4.5 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 7 | 2 x Cloudsilk Fruit, 1 x Gale Core | 60 s | 75% | +5 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 8 | 2 x Meteor Fern, 1 x Star Core | 60 s | 75% | +5.5 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 9 | 2 x Netherbloom, 1 x Abyss Core | 60 s | 75% | +6 Will at Mid grade. Your body takes five of each tier. |
| Ox Strength Pill (Strength) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Strength at Mid grade. Your body takes five of each tier. |
| Iron Bone Pill (Constitution) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Constitution at Mid grade. Your body takes five of each tier. |
| Swallow Flight Pill (Agility) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Agility at Mid grade. Your body takes five of each tier. |
| Spirit Gathering Pill (Spirit) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Spirit at Mid grade. Your body takes five of each tier. |
| Clear Mind Pill (Comprehension) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Comprehension at Mid grade. Your body takes five of each tier. |
| Lucky Clover Pill (Fortune) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Fortune at Mid grade. Your body takes five of each tier. |
| Steel Heart Pill (Will) | 10 | 2 x Heaven Dew, 1 x Heaven Core | 60 s | 75% | +6.5 Will at Mid grade. Your body takes five of each tier. |

### Blood Essence pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Blood Essence Pill | 2 | 2 x Jade Bamboo Heart, 3 x Demon Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 3 | 2 x Sunstone Root, 3 x Flame Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 4 | 2 x Storm Orchid, 3 x Thunder Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 5 | 2 x Frost Pearl Lily, 3 x Frost Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 6 | 2 x Earthblood Ginseng, 3 x Stone Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 7 | 2 x Cloudsilk Fruit, 3 x Gale Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 8 | 2 x Meteor Fern, 3 x Star Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 9 | 2 x Netherbloom, 3 x Abyss Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |
| Blood Essence Pill | 10 | 2 x Heaven Dew, 3 x Heaven Core | 2 min 30 s | 60% | Doubles your damage for 60 seconds, at a cost of 5 years of lifespan. The essence holds only at High grade or finer: a lesser brew is lost. |

### Martial pills

| Pill | Tier | Ingredients | Brew time | Base success | Effect |
|---|---|---|---|---|---|
| Blood-Stirring Pill | 1 | 3 x Spirit Grass, 1 x Beast Core | 3 min | 65% | Needed to enter Third-Rate on the martial path. Swallowed by itself once your martial experience is full. |
| Sinew-Forging Pill | 1 | 4 x Spirit Grass, 2 x Beast Core | 3 min | 65% | Needed to enter Second-Rate on the martial path. Swallowed by itself once your martial experience is full. |
| Marrow-Cleansing Pill | 1 | 5 x Spirit Grass, 3 x Beast Core | 3 min | 65% | Needed to enter First-Rate on the martial path. Swallowed by itself once your martial experience is full. |
| Peak Vitality Pill | 1 | 5 x Spirit Grass, 3 x Dewdrop Lotus, 4 x Beast Core | 3 min | 65% | Needed to enter Peak Master on the martial path. Swallowed by itself once your martial experience is full. |
| Three Flowers Pill | 1 | 5 x Spirit Grass, 3 x Dewdrop Lotus, 4 x Beast Core | 3 min | 65% | Needed to enter Three Flowers Gather at the Summit on the martial path. Swallowed by itself once your martial experience is full. |
| Origin-Returning Pill | 2 | 5 x Cloud Mushroom, 3 x Jade Bamboo Heart, 4 x Demon Core | 3 min 30 s | 65% | Needed to enter Five Energies Converging at the Origin on the martial path. Swallowed by itself once your martial experience is full. |
| Pinnacle Marrow Pill | 2 | 5 x Cloud Mushroom, 3 x Jade Bamboo Heart, 4 x Demon Core | 3 min 30 s | 65% | Needed to enter Ultimate Pinnacle on the martial path. Swallowed by itself once your martial experience is full. |
| Heaven-Entering Pill | 3 | 5 x Fire Lotus, 3 x Sunstone Root, 4 x Flame Core | 4 min | 65% | Needed to enter Entering Heavens Beyond the Path on the martial path. Swallowed by itself once your martial experience is full. |
| Heaven-Treading Pill | 4 | 5 x Thunder Bamboo, 3 x Storm Orchid, 4 x Thunder Core | 4 min 30 s | 65% | Needed to enter Treading Heavens Beyond the Path on the martial path. Swallowed by itself once your martial experience is full. |
| Heaven-Shattering Pill | 5 | 5 x Moon Kelp, 3 x Frost Pearl Lily, 4 x Frost Core | 5 min | 65% | Needed to enter Shattering Heavens Beyond the Path on the martial path. Swallowed by itself once your martial experience is full. |
| Seated Liberation Pill | 6 | 5 x Axis Moss, 3 x Earthblood Ginseng, 4 x Stone Core | 5 min 30 s | 65% | Needed to enter Seated Liberation on the martial path. Swallowed by itself once your martial experience is full. |
| Void-Shattering Pill | 7 | 5 x Windchime Lily, 3 x Cloudsilk Fruit, 4 x Gale Core | 6 min | 65% | Needed to enter Shattering the Void on the martial path. Swallowed by itself once your martial experience is full. |
| Heaven-Severing Pill | 8 | 5 x Star Moss, 3 x Meteor Fern, 4 x Star Core | 6 min 30 s | 65% | Needed to enter Severing Heaven on the martial path. Swallowed by itself once your martial experience is full. |
| Limitless Pill | 9 | 5 x Shadow Lotus, 3 x Netherbloom, 4 x Abyss Core | 7 min | 65% | Needed to enter Limitless on the martial path. Swallowed by itself once your martial experience is full. |

Sect help with brewing: Pill Fire (Crimson Furnace Sect: two more furnace slots, and every 5th brew comes out one grade finer). Pill Refinement (Heavenly Cauldron Sect: sneak-use a Pill Furnace and three pills of one kind and grade become one of the next grade; it does not take Blood Essence).

Success chance in play: base + 3% for each alchemy level above `3 x (tier - 1)`, plus Luck and gear bonuses, kept between 20% and 98%.

## 3. Other ways to get pills and what is not crafted

- Blood Essence Pill: brewed from the second region on (only a High or Peak brew holds; a lesser one is lost), and region masters drop one 12% of the time on a win.
- Sect treasures, signature methods and scrolls are earned, not crafted.
