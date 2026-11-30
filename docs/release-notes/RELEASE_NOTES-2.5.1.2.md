# Myriad Thunder 2.5.1.2 release notes

2026-11-25. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the simpler-screens build (2.5.0.0 in the plan, numbered 2.5.1.2 because the families build 2.5.1.1 is already out): a new life opens onto three things only, a Codex that writes down what you meet, and screens that grow as you do. Items marked † are my proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.5.1.2-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.5.1.2.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were, and worlds are unchanged: nothing in this build touches world generation. A life you already have meets its Codex the first time you play: it fills in from what you have already done (your sect, your realm, your gear), and the sections of the K screen you have already earned all appear at once.

## What was wrong

A new player met the whole game on the first screen: ten tabs, a corner panel of a dozen lines (circulation, buffs, qi density and advice at all times) and no notebook to say what any of it meant.

## What 2.5.1.2 adds

- **The Codex (key I †).** A notebook the game keeps for you, in six categories (first steps, your body and root, arts and laws, crafts and gear, the world, sects and people). Each entry has a page for each stage you reach with it: heard of, seen, met, understood. The game writes the page when you meet the subject (from what you have done, not from a script), a dot marks what is new or has grown, and opening an entry clears its dot. Every entry you meet holds one optional line of your own (200 characters, up to 64 entries †), and there is a free journal page. The entries are plain data, so later systems (the families) add theirs.
- **The K screen grows with you.** A new life lists Cultivate, Codex and Options. Body appears when you have points to spend or have been measured, Alchemy when the pill advice first comes up, Methods, Laws, Sect, Gear and the Chronicle as their subject does, Martial at once on the martial path. The rule is that a section is shown no later than the first line of advice that names it. A section never goes away (the Martial section is not listed once a Dual commits to the Cultivator path), and a section the game opens itself (a talk, an item) is shown from then on. Nothing is hidden by rule: the options page has "Every section", which lists them all (†). On a wide window the sections are a list down the left; on a narrow one, rows of tabs.
- **Pages with folds.** Techniques, life, the world's numbers, the ladder of realms, the sects you know of and the rest are under headings you open and close (kept while the game runs). The first thing on a page is what you do now.
- **A compact HUD (†).** The corner panel is now the realm, the qi bar with its numbers inside it, and only what matters now: the circulation bar while a charge is ready, buffs while you have them, qi density when it is out of the ordinary, and the advice line in the first hour and a half or when something waits on you (points to spend, a breakthrough, a mission to hand in, a rank to ask for). The Taiji bar shows only once Taiji matters. The old full panel is one option away. F1 now hides both.
- **Notices (†).** A short line under the HUD panel when a Codex entry is new or has grown, or a section appears; several at once make one line, and no more than three lines show. They can be turned off.
- **The first minutes.** The creation page is shorter (the path buttons stay in view), points at the Codex (key I opens it, and the options, even before you choose a path), and a welcome entry waits on the Cultivate page. The ten first-steps entries are in your Codex from the start: welcome, controls, qi, meditation, circulation, breath, realms, paths, root and abilities.

## Gate

- Build and core test: pass (17869 checks, 0 failed). Old worlds' land files unchanged (the four sha lists pass).
- Client tests (MT_TEST): ui (new, screenshots at 1280 by 720, 854 by 480 and 480 by 270), gates, gear, storage, forge, formations and martial all pass.
- Review: six reviewers read the whole diff, and about thirty findings were fixed before this build (the Taiji entry that opened as Understood in every new life, a scroll that stayed too far down after a fold closed, notices that sat over the HUD text, Codex lines that pointed at a section not yet shown, and the like).
- Pacing not run, no progression change.

## Needs your approval (†)

1. **Q2 (the Codex's two kinds of note) and Q11 (how much to hide).** I took the defaults: the game writes entries by itself, and you may add one line of your own to each entry you meet (200 characters, up to 64 entries, one free journal page); only tabs and stats are shown progressively, no rule is hidden, and "Every section" in the options lists every section at once.
2. **Key I opens the Codex.** Rebindable under Options, Controls, Key Binds, Myriad Thunder.
3. **The compact HUD is the default.** The full panel is one option away ("HUD detail"). The advice line shows in the first 90 minutes, and after that only while something waits on you.
4. **Notices are on by default** (up to three lines under the HUD panel for 6.5 seconds); they can be turned off in the options.
5. **When each section appears** (see the list in the K screen paragraph above): Body at the first point to spend or when you are measured, Alchemy at the first pill advice (about 7 minutes of play, or a pill effect, a furnace or a first brew), Methods at the first cast or three methods or the first realm, Sect at the first mention of one, and so on.
6. **What a life you already have gets.** The Codex fills in from what you have done on the first play, and every section you have already earned shows at once; nothing is lost, and no number or rule changes.
7. **Wording of the Codex entries** (176 entry texts and six category titles, British English). They are plain data, so the families build adds its own.
