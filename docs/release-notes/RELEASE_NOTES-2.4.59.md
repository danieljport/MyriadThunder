# Myriad Thunder 2.4.59 release notes

2026-11-20. Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25 to build.

This is the first batch of the polish pass: what the first run-throughs found, and the fixes. Items marked † are Opus's proposals and wait for your approval.

## How to install

1. Delete the older `myriad-thunder-*.jar` from your `mods` folder first. Two copies of the mod stop the game (duplicate mod id).
2. Unzip `myriad-thunder-2.4.59-jar.zip` straight into `mods`. It holds one file, `myriad-thunder-2.4.59.jar`.
3. Keep Fabric API in `mods` as before. Full steps are in `SETUP.md`.

Your saves load as they were. Nothing in this batch changes the land.

## How the runs were made

A new automated run plays the game through its own menus, as a player would, on one world:

- **Each of the 19 sects:** a new life on a path that suits the sect (and differs from sect to sect), its entry condition read and met, the gate guard and the examiner by their menus, the route your reading gives (menial work, the test, or straight in), joined. Then everyone in the grounds spoken to, with every line and option checked for missing text or a fault; 14 places tried (an open one must keep you, a closed one must show you out, never trap you); the spy and the visiting elder called; and promotion asked of an elder, trial and all.
- **Three lives outside any sect:** a vanilla player who never presses Begin; a rogue cultivator who is measured in a town, breaks through, roams, and visits a grave, a hermit and the Wandering Wind's camp; and a reclusive cultivator who becomes a hermit's disciple and takes a lesson a day.
- **Peaceful:** the three outside lives and one sect run again on peaceful, after a sweep of the code for anything that needs a hostile creature.

## What the runs found, and what changed

### Softlocks

- **The Wandering Wind Brotherhood could not be joined at all.** It has no sect home, only its great camp, and no one there took disciples: the captain spoke of trade and directions, and pointed at an examiner the brotherhood does not have. Its members could not be promoted either. Now the great camp's captain does what a sect's examiner and elders do: measures you, sets the test or the menial work (which counts anywhere in the camp), takes you in, and hears you when you ask for the next rank. Captains of other camps point you to the great camp.
- **No breakthrough pill after the first on peaceful.** Every breakthrough pill needs a master core of its tier, and the altar's masters only fight again after 10 kills since the last win. Only hostile creatures counted, and none live on peaceful. Now on peaceful any beast of 8 health or more counts toward the masters' rest.†
- **Hunting tasks on peaceful.** Hunts, the night guard and the named beast need hostile creatures that never come, so a task taken could only fail and cost contribution. On peaceful the board and the masters no longer give them, and one already held is set aside at no cost.
- **A hermit could take a disciple with nothing to teach, for ever.** A hermit teaches one rank above what your sect rank opens. With no sect that is the ground floor, so half the qi hermits took a sectless disciple and then had "nothing for you now" until their rank rose, which never happens without a sect. Now a hermit counts a sectless disciple's realm as their rank (Qi Building as an inner disciple, Core Formation as a core disciple),† and never takes in someone it has nothing to teach. The run then learned a canon from the hermit in three daily lessons.

### Faults

- **A vanilla player walked into sects unchallenged.** The grounds ignored anyone who had not begun, so they could climb any wall and then, being where they might not be, open every door to the treasury. Now they are strangers like anyone else: turned back at the wall and gate ("its grounds are for cultivators. Press K to begin your cultivation"), and shown out of anywhere closed. Breaking a sect's stones was already refused.
- **Shown out with nowhere to go.** Deep inside a great sect that is closed to you (as it is to an unread stranger), the nearest open ground could lie beyond the guard's search, and the failsafe said "no open ground is near enough". Now the guard walks you to the main gate instead. In the vanilla run all 14 places showed the player out.
- **A martial artist in the Myriad Sword Pavilion was ranked by qi realms.** The Sword Pavilion is the one qi sect that takes the martial path, but it asked a martial disciple for "Core Formation" by name and held them about four martial realms behind a body sect's disciple. Now a pure martial artist there is ranked by martial realm, as in a body sect, and told the martial realm by name.†

### Wording

- The hint about a wandering martial master said "stand up to him", though the master may be a woman. It now names no one.

### Checked and fine

- The other 17 sects joined cleanly by their menus. No raw text, broken format or fault in any talk; no place trapped the player; the spy and the visitor appeared in every sect; promotion to inner disciple by the three phantoms worked.
- The vanilla player cannot break through or be given a cultivation unasked, and fights and is hurt as a mortal with no fault. Townspeople speak a line and offer nothing.
- The rogue was measured by a sect's envoy in the capital and by a sect office in a town, broke through twice with no sect, and its sectless time counts toward the Wandering Wind. An inheritance grave gave its fragment.
- On peaceful: the gate creatures (region masters, heart demons) and the sects' people stay, so tribulations, duels, the altar, spars and spies all work; the beast tide does not come.
- The Wandering Wind's camp has no spy or visiting elder, as it has no sect grounds.

## Gate and checks

| Check | Result |
| --- | --- |
| Build and `coretest` | pass: 3,682 checks, 0 failed. New checks: a martial artist in the Sword Pavilion ranked by martial realm, and told it by name; a hermit counts a sectless disciple's realm as their rank, and every qi hermit has something for a sectless disciple of Qi Building |
| Client test `run` (new, the run-throughs) | all 19 sects, then vanilla, rogue and reclusive, then thunder, vanilla, rogue and reclusive on peaceful: 0 findings left after the fixes |
| Client tests `access` and `events` | pass: closed doors, guards and the escort; the sect events |
| Pacing | not run: the pacing bot joins Azure Thunder Peak or the Iron Mountain, keeps no hermit and plays on normal, so nothing here moves its hours |
| Old worlds | pass: the land files of every published generation are unchanged (13, 16, 18 and 18) |
| Fable audit | not asked: no mixins, rendering or worldgen. The access change reuses the one rule and its tested escort |

## Proposals awaiting your approval (†)

- New in this batch: on peaceful, beasts of 8 health or more count toward the masters' rest; a hermit counts a sectless disciple's realm as their rank; a martial artist in the Sword Pavilion is ranked by martial realm.
- From batch D (2.4.56 to 2.4.58): the duty pay (3 contribution, once a day) and the night watch share; events one day in five, the tide's waves and rewards, the visitor's 20 minutes; effortless flight from Heavenly Being.
- From batch C (2.4.55) and earlier: as listed in the 2.4.58 notes.

## Not yet done

- The next polish batches go deeper in each sect: the sect's own features (its storm or duel trials, missions, duties, way in and signature arts), a full rogue climb, and longer play on peaceful.
