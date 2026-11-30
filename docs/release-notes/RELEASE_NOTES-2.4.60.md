# Myriad Thunder 2.4.60 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the second batch of the polish pass. It adds the rogue's road you chose, and reports the climb through every sect's ranks. Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.60-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.60.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. Nothing in this batch changes the land.

## What the runs found

- **The climb, in every sect.** Each sect's run now asks for every rank in turn and wins its trial: the pagoda's three phantoms, the duel with a core disciple, a minute under the lightning (stepping aside from each spark), and the bout with the leader for the seat. All 19 sects were climbed to the top: Sect Leader in 18, and Grand Elder in the Wandering Wind, which has no leader's seat. As leader, every place in the grounds kept the player. Nothing needed fixing.
- **The rogue's whole road.** A new balance check plays a cultivator who never joins a sect. There was no softlock: every Dual and Martial run reached True Immortal, and 8 of 12 Cultivator runs did within 400 h. But it took 254 h on the Dual path, 278 h on the Cultivator path and 299 h on the Martial path, against 38 to 46 h in a sect. Even free canons left a rogue at 120 to 140 h, so most of the gap is what a sect's grounds give. You chose the small rules below.

## The rogue's road (2.4.60)

- **Renown.** A cultivator of no sect earns renown wherever a disciple would earn contribution: from beasts felled, steps and realms reached, pills brewed and masters beaten. Renown is kept if you later join a sect.
- **Scriptures in towns.** Every town merchant now offers "Ask after scriptures" to a cultivator of no sect. They sell copies of the common canons (never a sect's own) for renown, at one and a half times the library's price.† The seller will not sell a canon above the rank your realm would hold. A disciple is sent back to their own library.
- **The wanderer's way.** A cultivator of no sect gathers qi as a disciple of the rank their realm would hold† (Qi Building as an inner disciple, Core Formation as a core disciple, and so on).

With these, and a rogue who meditates on a mat of their own over a vein in the wild, the rogue reaches the end in about 94 h on the Dual path, 110 h on the Cultivator path and 138 h on the Martial path.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,698 checks, 0 failed. New checks: renown earned where a disciple earns contribution; the seller's rank limit and price; a disciple sent to their library; the wanderer's way matching a core disciple's qi |
| Pacing (renown and the wanderer's way touch progression) | dual 37.9 h, cultivator 44.9 h, martial 43.4 h (was 38.1, 44.1 and 43.6): still in the 38 to 46 h band. The bot spends a few minutes without a sect before it joins, and now earns renown and the wanderer's way in them |
| Rogue check (new, `gradlew roguecheck`) | 94 h Dual, 110 h Cultivator, 138 h Martial (was 254, 278 and 299 h) |
| Client test `run` | all 19 sects climbed to the top rank; the rogue bought a canon from a town merchant; vanilla and the hermit's disciple as before: 0 findings |
| Client test `access` | pass: closed doors, guards and the escort |
| Old worlds | pass: the land files of every published generation are unchanged (13, 16, 18 and 18) |
| Fable audit | not asked: no mixins, rendering or worldgen |

## Proposals awaiting your approval (†)

- New in this batch: the scripture seller's price (one and a half times the library's), and the wanderer's way (the qi of the rank your realm would hold).
- From 2.4.59: on peaceful, beasts of 8 health or more count toward the masters' rest; a hermit counts a sectless disciple's realm as their rank; a martial artist in the Sword Pavilion is ranked by martial realm.
- From batch D (2.4.56 to 2.4.58): the duty pay and the night watch share; the events' rate, waves and rewards; the visitor's 20 minutes; effortless flight from Heavenly Being.
- From batch C (2.4.55) and earlier, as listed in the 2.4.58 notes, except the town sizes: you chose the sheet's full size, which is how the towns, cities and capital are already built.

## Not yet done

- More polish runs: longer play on peaceful, and each sect's own features (its missions, duties, signature arts and treasures) played through.
