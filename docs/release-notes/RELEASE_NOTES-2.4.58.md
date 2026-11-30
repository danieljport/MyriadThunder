# Myriad Thunder 2.4.58 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build. This batch (2.4.56 to 2.4.58) has three parts:

- **Sect daily life:** a disciple keeps a duty by turns, the morning chores or the night watch.
- **Sect events:** now and then a beast tide at the gate, a rival sect's spy by night, or a visiting elder.
- **Effortless flight:** from Heavenly Being, flying costs nothing.

Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.58-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.58.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were, and everything in this batch works in old worlds as well as new ones. Nothing in it changes the land.

## What is new

### 2.4.56: sect daily life

The sect's day was already kept: the dawn lesson, meals, meditation, sparring, reading, lectures and festivals. Now an outer or inner disciple also keeps a **duty**, by turns:

- **The morning chores** (from about half past nine to half past eleven in the morning): in a dining hall, the pens, or near a farmer at work in the fields.
- **The night watch** (from midnight to about half past two): near a gate guard's post.
- **A day of rest** one day in three.

You are told the day's duty when you first come into the grounds that day. A minute of it, in its place and its hours, earns 3 contribution, once a day.† Missing it costs nothing.† Core disciples and above keep no duty.

The sect's own disciples keep the watch too. About one in six of the outer and inner disciples stands by a gate each night instead of going to bed,† so the gates are never left empty.

### 2.4.57: sect events

About one day in five,† something out of the ordinary happens in a sect while you are at home. Each sect keeps its own days. An event begins only when one of the sect's players is in its grounds at the right hour. If no one is there for a minute, it passes by, and its beasts or guests go with it. Missing one costs nothing.

- **A beast tide** (at dusk). The bell rings at the gate. Three waves of beasts (3, then 4, then 5) come at the main gate from the land outside the wall, and a great beast leads the last.† The next wave comes when one is driven off, or after 45 seconds anyway. Each beast you fell pays half a bout's contribution, and holding the gate to the end pays two bouts more to everyone who fought.† The beasts are as tough as a mission's beasts for your rank. On peaceful, no tide comes.
- **A rival sect's spy** (by night, in sects that have a rival or an enemy). Word goes round that a figure in dark robes was seen near the library. The spy sets on no one until a disciple comes within 8 blocks and sees them. Then they draw, and they run when beaten, as rival disciples do. Taking them pays three bouts' contribution† (on top of what any rival pays) and sours the two sects' standing. If no one finds them, they slip away.
- **A visiting elder** (from midday) from a sect on good or neutral terms. They wait in the plaza. Speak to them once for a word of guidance: insight comes faster for 20 minutes, as after a whole lecture, and their sect thinks a little better of you.† A guest cannot be hurt.

Operators can begin one at once to try it: `/myriad event tide`, `/myriad event spy` or `/myriad event visitor`, standing in a sect's grounds.

### 2.4.58: effortless flight

- **From Heavenly Being** (or its martial equal), flying costs nothing at all.† You need nothing in hand to take off, and nothing burns in the air. You are told the moment it happens.
- Flight below that is as before: it opens late in Qi Building, and each second in the air burns qi (or training on the martial path).
- The flying sword still carries you faster, and a wind root still flies faster.
- The Light Streak still costs, as before.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,673 checks, 0 failed. New checks cover the duty roster, the events (one day in five, each sect its own days, no spy without a foe, the hours, the waves and rewards) and effortless flight (free from Heavenly Being with no qi, still paid at Nascent Soul) |
| Client test `duty` | pass. A minute of the night watch by a gate pays once. The next minute pays nothing more. At night most of the roster sleeps and a few keep the gates |
| Client test `events` (new) | pass. The tide's three waves come whole, outside the wall, and tagged; each beast and the held gate pay as they should; a tide with no one there passes by and leaves no beast in the world. The spy lurks and sets on no one, is found by a disciple beside them, and pays when taken. The visitor cannot be hurt and gives guidance once. At Heavenly Being with no qi you may still fly, and are told so |
| Pacing (duty and events pay contribution, and flight costs less at the top) | dual 38.1 h, cultivator 44.1 h, martial 43.6 h: unchanged. The bot keeps no duty and meets no events, and its flying at the top was too little to move the hours |
| Old worlds | pass: the land files of every published generation are unchanged (13, 16, 18 and 18) |
| Fable audit | not asked: no mixins, rendering or worldgen in this batch |

## Proposals awaiting your approval (†)

- Duties: 3 contribution for a minute's duty, once a day; nothing lost for missing it; one in six disciples on the night watch.
- Events: one day in five; the tide's waves (3, 4, 5, 45 seconds apart, a great beast leading the last); the rewards (half a bout a beast, two for the held gate, three for the spy); the visitor's 20 minutes of faster insight.
- Effortless flight from Heavenly Being.
- Still open from batch C (2.4.55): the town sizes, the reading grades and bonuses, menial work and the retake wait, the free carriage, the guard's 10 second escort, operators exempt on dedicated servers only.
- From earlier batches, still open: the ten forms' sizes and lanterns, the cave lodgings, the sects' edges and climates, the villages, batch A's form sizes, and 2.4.46's volcano clusters and lake.

## Not yet done

- The sect's own disciples do not fight the tide's beasts beside you.
- Next is the polish pass: a full run as a disciple of each of the 19 sects, then a rogue cultivator, a vanilla player and a reclusive cultivator, with one run on peaceful to hunt softlocks. Its fixes ship in small batches with notes of what each run found.
