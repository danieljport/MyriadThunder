# Myriad Thunder 2.4.3 release notes

2026-11-11. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. Release 2.4.3 of the v6 plan: **the building and banner texture overhaul**. It includes 2.4.1 and 2.4.2 and everything before them.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.3-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.3.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your 2.0.0 to 2.4.2 saves load as they were (save version 4).

## What is new

- **Sect building blocks.** Each of the eighteen sects has six blocks of its own: roof tile, tile stairs, tile slab, plaster, pillar and paving (108 blocks, 16 px textures drawn in the sect's colours: roofs of curved tile, stone slab, metal plate, marble, scale (Verdant, Evergreen, Dragon), spots (Poison) or swirl (Wind); plaster with a coloured band; lacquered pillars with trim; paving, with the Bagua trigram, the Star Palace star and the Taiji yin-yang on theirs). They are in the new creative tab "Sect building", drop themselves when mined, and the stairs and slabs behave like vanilla ones (including double slabs).
- **The sect layouts use them.** Roofs, walls, pillars, plaza and landmark floors now come from the sect's own blocks, so a sect's look no longer depends on vanilla block colours. New worlds draw with them; sects already built in a world stay as they were.
- **Banner overhaul.** The wall banners are 32 by 64 pixels, four times the pixels: a seal with the sect's glyph on a gold-ringed disc, a patterned border, a swallow tail and gold tassels. The banner poles on the sect halls use them.
- **Resource files.** Block models map the texture by fraction, so no model changed; the texture is simply larger.

## Gate and checks

| Check | Result |
| --- | --- |
| Pacing (balance bot) | Dual 39.0 h, Cultivator 45.8 h, Martial 39.5 h (unchanged) |
| `./gradlew build coretest` | clean, 1350 checks, 0 failed |
| `./gradlew physcheck` | passes |
| Client game test (`MT_TEST=gates`) | passes |
| Asset tour (`MT_TEST=assets`) | passes, with the new "sect building" picture (every sect's six blocks) and the banners |
| Layout tours | Thunder, Furnace and Bagua drawn with the new blocks, no "No room" or registry error (the earlier tours of Thunder, Bagua, Star Palace and Phoenix also ran) |
| Resource generation | rerun gives no file differences |

## Known gaps

- The blocks are decorative only (no crafting recipes yet; they are in the creative tab).
- The sects drawn before 2.4.3 in a world already played keep their old blocks.
- Treasures and the four stations are still placeholder art.

## Proposals (†) for you to approve

- † Six blocks per sect, decorative, in the creative tab only, as described above.
- † The banner design (seal, border, swallow tail, tassels) at 32 by 64.
