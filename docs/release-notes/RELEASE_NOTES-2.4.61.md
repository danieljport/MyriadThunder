# Myriad Thunder 2.4.61 release notes

2026-11-21. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the third batch of the polish pass: each sect's own features played through, and longer play on peaceful. Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.61-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.61.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. Nothing in this batch changes the land.

## What the runs found

The run now plays, as a new disciple of each of the 19 sects: the signature method given on joining; every station in the grounds; every posting on the mission board taken and given up, and one handed in; a master taken and their errand asked for; a canon copied at the library and the slip read; the day's chores or night watch; the sect's own mechanic; and, after the climb, the sect treasure held and awake. Then three sects and the three outsiders were played again on peaceful.

- **No sect could brew in its own alchemy pavilion (fixed).** Brewing needs a Pill Furnace, and the alchemy keeper says the furnaces are free to any disciple, but the pavilions hold blast furnaces and no Pill Furnace. So a disciple had to craft or buy one before brewing anything, the Heavenly Cauldron's Pill Refinement included. Now the furnaces of your sect's alchemy pavilion serve as Pill Furnaces for brewing and refining.
- **The Iron Mountain's Body Trials could not be stood (fixed).** The mechanic asked for a trial pillar, but none stands in the grounds and one cannot be crafted or bought. Now the trial keeper and the elders offer "Stand a Body Trial in the arena", once an hour as before. The run stood one and won it.
- **The sword cemetery and the sealed abyss did nothing in 18 of the 19 sects (fixed).** Since sects were set on plots, the cemetery's great iron swords and the abyss's ring of soul lanterns were drawn without the old station blocks. So no blade could choose a disciple, no one could reinforce the seal, and no leader could break it and fight the Sealed Demon King. Now a blade of the cemetery, and a lantern or chain of the abyss, answer as those stations did.
- **The Profound Frost Palace finished 16% faster than the other sects (balance, fixed †).** Its Still Mind let qi gather at 35% while you are away, when since 2.4.12 no one else's gathers at all. Now its qi gathers at 10% while away†; its methods and insight still grow at 35% instead of 25%. It now finishes 7% faster than the rest, inside the gate.
- **On peaceful, a cultivator who meets no beasts was held at the second breakthrough for ever (softlock, fixed †).** The breakthrough pill needs a master core, and the masters only rest after ten foes. On peaceful in a bare land, or for a player who will not kill, there are none. Now on peaceful the masters also rest with time: each two minutes of play counts as one foe†, so ten foes' worth takes 20 minutes. The altar says so. Normal difficulty is unchanged.
- **Checked and fine in all 19 sects:** every posting on the board, the tablet's blessing, the pagoda's first floor, a vault token spent, a master and their errand, a library copy, the chores and the night watch, Storm Charge, Blood Debt, the spirit garden, Pill Refinement, and every treasure awake at the top.
- **Peaceful, played through:** the Iron Mountain, the Blood Moon Cult and the Verdant sect each joined and climbed to the leader's seat; the vanilla player left alone; the hermit's disciple taken in and released; the rogue broke through twice with no foes to kill. No softlock.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,700 checks, 0 failed |
| Pacing (Still Mind and the peaceful rest touch progression) | dual 37.9 h, cultivator 44.9 h, martial 43.4 h: unchanged (the bot plays on normal difficulty in an open sect) |
| Sect check (`gradlew sectcheck`) | every sect reaches the end in 12 of 12 runs; the Frost Palace 34.9 h (was 30.5 h) |
| Peaceful check (new, `gradlew peacefulcheck`) | with no beasts at all: 44.4 h Dual, 52.5 h Cultivator, 64.1 h Martial (before the fix, Dual and Cultivator never passed Qi Building); with a few beasts 42 to 56 h |
| Client test `run`, sect features | all 19 sects: 0 findings after the fixes |
| Client test `run` on peaceful | Iron Mountain, Blood Moon, Verdant, vanilla, rogue, reclusive: 0 findings after one test fault was fixed (the test looked for a small town's recruiter only near its middle) |
| Client test `access` | pass: closed doors, guards and the escort |
| Old worlds | pass: the land files of every published generation are unchanged (13, 16, 18 and 18) |
| Fable audit | not asked: no mixins, rendering or worldgen |

## Proposals awaiting your approval (†)

- New in this batch: Still Mind's qi at 10% while away; on peaceful, one foe toward the masters' rest for each two minutes of play.
- From 2.4.60: the scripture seller's price (one and a half times the library's), and the wanderer's way (the qi of the rank your realm would hold).
- From 2.4.59: on peaceful, beasts of 8 health or more count toward the masters' rest; a hermit counts a sectless disciple's realm as their rank; a martial artist in the Sword Pavilion is ranked by martial realm.
- From batch D (2.4.56 to 2.4.58): the duty pay and the night watch share; the events' rate, waves and rewards; the visitor's 20 minutes; effortless flight from Heavenly Being.
- From batch C (2.4.55) and earlier, as listed in the 2.4.58 notes.

## Notes, no action taken

- The Wandering Wind has no master and no library at its great camp, and its core and grand ranks have no trial there. That fits a brotherhood with no sect home; say if you want them added.

## Not yet done

- The polish pass is otherwise complete. Next is whatever you choose from the plan.
