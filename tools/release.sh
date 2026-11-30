#!/bin/bash
# One release step (Daniel 2026-11-18): build, the focused tests, packaging and a short pass/fail summary.
#
#   tools/release.sh <drop-name> <previous-drop-name> [options]
#     --tests walk,materials   client tests to run (MT_TEST names; only the ones the change touches)
#     --pacing                 run the pacing bot (only for releases that change progression)
#     --audit                  run the sect plan audit (only when plans or siting change)
#     --landforms N            with --audit: make N x N chunks and count the landforms
#     --version 2.4.23         set mod_version in gradle.properties first (the jar name and fabric.mod.json follow it)
#     --dry                    run the checks, package nothing
#     --oldworld <world.zip>   2.5.1.7: run a saved world (a zip of its folder, contents at the root, with oldworld-people.txt
#                              beside it) on a dedicated server with MT_OLDWORLD=check: every member's title, skin and JSON and
#                              the roads line as recorded, the world JSON's keys the same (time and touch fields excepted),
#                              player files byte identical
# Any other option is an error (2.5.1.7: before, an unknown flag such as --test ran nothing and reported PASS).
#
# For a published batch also update RELEASE_NOTES.md, SETUP.md and tools/derive/assets_log.py (then run it), and use
# Sonnet's package_rel.sh (in /mnt/project-files/tools/) to write the release to /mnt/project-files/minecraft-mod-2026-11-10/.
#
# Writes the drop to /mnt/project-files/v6-mod-update-2026-11-10/<drop-name>/ (source zip, jar zip, Java patch
# against the previous drop's source zip, SUMMARY.md) and prints the summary. Never runs two Gradle tasks at once.
set -u
usage() { echo "usage: tools/release.sh <drop-name> <previous-drop-name> [--tests a,b] [--pacing] [--audit] [--landforms N] [--version V] [--oldworld world.zip] [--dry]" >&2; exit 2; }
[ $# -ge 2 ] || usage
case $1$2 in -*) usage ;; esac
DROP=$1; PREV=$2; shift 2
TESTS=""; PACING=0; AUDIT=0; LAND=""; DRY=0; VERSION=""; OLDWORLD=""
need() { [ $# -ge 2 ] && [ -n "$2" ] && case $2 in --*) false ;; *) true ;; esac || { echo "release.sh: $1 needs a value" >&2; exit 2; }; }
while [ $# -gt 0 ]; do
	case $1 in
		--tests) need "$@"; TESTS=$2; shift ;;
		--pacing) PACING=1 ;;
		--audit) AUDIT=1 ;;
		--landforms) need "$@"; LAND=$2; shift ;;
		--version) need "$@"; VERSION=$2; shift ;;
		--oldworld) need "$@"; OLDWORLD=$(readlink -f "$2"); [ -f "$OLDWORLD" ] || { echo "release.sh: no world zip at $2" >&2; exit 2; }; shift ;;
		--dry) DRY=1 ;;
		*) echo "release.sh: unknown option $1" >&2; usage ;;
	esac
	shift
done
ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
export JAVA_HOME=${JAVA_HOME_25:-/home/user/work/jdk/jdk-25.0.5.0.3}
OUT=/mnt/project-files/v6-mod-update-2026-11-10/$DROP
LOGS=$(mktemp -d)
SUM=$LOGS/SUMMARY.md
ok=1
line() { echo "$1" >> "$SUM"; echo "$1"; }
[ -n "$VERSION" ] && sed -i "s/^mod_version=.*/mod_version=$VERSION/" gradle.properties
echo "# $DROP ($(date -u +%Y-%m-%d\ %H:%MZ))" > "$SUM"

rm -f build/libs/myriad-thunder-*.jar   # only this build's jar goes in the drop
./gradlew build coretest compileGametestJava -PclientTests --offline -q > "$LOGS/build.log" 2>&1
CT=$(grep -o "coretest: [0-9]* checks, [0-9]* failed" "$LOGS/build.log")
if grep -q "FAILED\|error:" "$LOGS/build.log" || [ -z "$CT" ] || ! echo "$CT" | grep -q " 0 failed"; then line "- FAIL build or coretest: ${CT:-no coretest line} (see build.log)"; ok=0; else line "- pass build, $CT"; fi
# 2.5.1.6: towns of older plan generations draw byte for byte as they did (gaps review: townprints was run by hand only)
if [ $ok = 1 ]; then
	./gradlew townprints --offline -q > "$LOGS/townprints.log" 2>&1
	TP=$(grep -o "townprints: [^[]*checks failed\|townprints: [^[]*changed\|townprints: [a-z ]*, [0-9]* failures\|townprints: lone family[^(]*" "$LOGS/townprints.log" | sed 's/townprints: //' | paste -sd ';' -)
	if grep -q "townprints: FAIL\|BUILD FAILED" "$LOGS/townprints.log" || [ -z "$TP" ]; then line "- FAIL town prints: ${TP:-no townprints lines} (see townprints.log)"; ok=0; else line "- pass town prints: $TP"; fi
	# 2.5.1.7: PRINTS21 (world/Prints21.java, design 5.2) and the 2.5.1.6 rosters (ROSTERS2516, D-M3), each on its own line
	P21=$(grep -o "townprints: plan 21, [0-9]* prints, [0-9]* changed" "$LOGS/townprints.log" | tail -1 | sed 's/townprints: //')
	if [ -z "$P21" ] || ! echo "$P21" | grep -q ", 0 changed$"; then line "- FAIL town prints ${P21:-plan 21: no summary line}"; ok=0; else line "- pass town prints $P21"; fi
	RO=$(grep -o "townprints: rosters 2.5.1.6, [0-9]* prints, [0-9]* changed" "$LOGS/townprints.log" | tail -1 | sed 's/townprints: //')
	if [ -z "$RO" ] || ! echo "$RO" | grep -q ", 0 changed$"; then line "- FAIL ${RO:-rosters 2.5.1.6: no summary line}"; ok=0; else line "- pass $RO"; fi
fi
# 2.4.46 (Fable 74): worlds made from 2.4.23 to 2.4.45 keep their land only while these files stay byte for byte as mountains.py wrote them
if (cd src/main/resources/data/myriadthunder/worldgen && sha256sum --quiet -c "$ROOT/tools/overworld-2.4.45.sha256" > "$LOGS/overworld.log" 2>&1); then line "- pass old worlds' land files unchanged (13)"; else line "- FAIL old worlds' land files changed (see overworld.log)"; ok=0; fi
# 2.4.47: and worlds made with 2.4.46 keep theirs (overworld2, the fire and water sects' lands)
if (cd src/main/resources/data/myriadthunder/worldgen && sha256sum --quiet -c "$ROOT/tools/overworld-2.4.46.sha256" > "$LOGS/overworld2.log" 2>&1); then line "- pass 2.4.46 worlds' land files unchanged (16)"; else line "- FAIL 2.4.46 worlds' land files changed (see overworld2.log)"; ok=0; fi
if (cd src/main/resources/data/myriadthunder/worldgen && sha256sum --quiet -c "$ROOT/tools/overworld-2.4.49.sha256" > "$LOGS/overworld3.log" 2>&1); then line "- pass 2.4.47 to 2.4.49 worlds' land files unchanged ($(wc -l < "$ROOT/tools/overworld-2.4.49.sha256"))"; else line "- FAIL 2.4.49 worlds' land files changed (see overworld3.log)"; ok=0; fi
if (cd src/main/resources/data/myriadthunder/worldgen && sha256sum --quiet -c "$ROOT/tools/overworld-2.4.52.sha256" > "$LOGS/overworld4.log" 2>&1); then line "- pass 2.4.50 to 2.4.52 worlds' land files unchanged ($(wc -l < "$ROOT/tools/overworld-2.4.52.sha256"))"; else line "- FAIL 2.4.52 worlds' land files changed (see overworld4.log)"; ok=0; fi

if [ $PACING = 1 ] && [ $ok = 1 ]; then
	./gradlew pacing --offline -q > "$LOGS/pacing.log" 2>&1
	P=$(grep "mean end" "$LOGS/pacing.log" | sed 's/.*mean end \([0-9.]*\) h.*/\1/' | tr '\n' ' ')
	line "- pacing, mean end hours (dual, cultivator, martial): $P"
fi

if [ $AUDIT = 1 ] && [ $ok = 1 ]; then
	# the audit must site a fresh world: remove the world server.properties names (2.5.1.1: run/audit20 was a stale name, so
	# the audit reused whatever world a bench left behind)
	W=$(grep -m1 '^level-name=' run/server.properties 2>/dev/null | cut -d= -f2); [ -n "$W" ] && rm -rf "run/$W"
	MT_LANDFORMS=$LAND MT_BENCH=none MT_AUDIT=1 timeout 1700 ./gradlew runServer --offline --args=nogui > "$LOGS/audit.log" 2>&1
	A=$(grep "\[prof\] audit of" "$LOGS/audit.log" | tail -1 | sed 's/.*\[prof\] //')
	if [ -z "$A" ] || echo "$A" | grep -q "=[1-9]"; then line "- FAIL plan audit: ${A:-no audit line}"; ok=0; else line "- pass plan $A"; fi
	grep -E "\[audit\] (land|landforms|roads)" "$LOGS/audit.log" | sed 's/.*\[audit\] /- /' >> "$SUM"
	# 2.5.1.6: the family estates' siting (world/Estates.java) and their spurs (world/Roads.java), design 8.3: every seat sited,
	# the ten great houses by a full town or larger, the one-worker replay the same, no estate box meeting another site's or on a
	# sect's lands; no spur given up, no road point inside a foreign estate or in a spur's own ground past its edge, no road crossing.
	# The counts stand before their words ("0 skipped", "0 given up") except "boxes meeting", "on lands" and "inside".
	E=$(grep "\[audit\] estates: [0-9]* sited" "$LOGS/audit.log" | tail -1 | sed 's/.*\[audit\] //')
	G=$(echo "$E" | sed -n 's/.*great houses by a full town or larger \([0-9]*\) of \([0-9]*\).*/\1 \2/p')
	if [ -z "$E" ] || echo "$E" | grep -qE "(^|[^0-9])[1-9][0-9]* skipped|same: no|boxes meeting [1-9]|on lands [1-9]" || [ "$G" != "10 10" ]; then line "- FAIL ${E:-estates: no audit line}"; ok=0; else line "- pass $E"; fi
	EMS=$(echo "$E" | sed -n 's/.* fallbacks, \([0-9]*\) ms.*/\1/p')
	[ -n "$EMS" ] && [ "$EMS" -gt 1000 ] && line "- warning: the estates' siting took $EMS ms, over 1,000 (machines differ; not a fail)"
	R=$(grep "\[audit\] estate roads: [0-9]* wanted" "$LOGS/audit.log" | tail -1 | sed 's/.*\[audit\] //')
	if [ -z "$R" ] || echo "$R" | grep -qE "(^|[^0-9])[1-9][0-9]* given up|inside [1-9]|(^|[^0-9])[1-9][0-9]* in a spur's own ground|(^|[^0-9])[1-9][0-9]* roads crossing"; then line "- FAIL ${R:-estate roads: no audit line}"; ok=0; else line "- pass $R"; fi
	# 2.5.1.7: the Mu and Ren trails to the edge of their friend sects' lands (world/Trails.AUDIT, design 2.4 and D-R5): none
	# given up, none inside a site or on a sect's lands, none through a wall, every wanted trail laid or stopped at water.
	# The line is required once WP-T has replaced WP-0's stub of Trails.java.
	TR=$(grep "\[audit\] estate trails: [0-9]* wanted" "$LOGS/audit.log" | tail -1 | sed 's/.*\[audit\] //')
	if [ -n "$TR" ]; then
		set -- $(echo "$TR" | sed -n 's/^estate trails: \([0-9]*\) wanted, \([0-9]*\) laid, \([0-9]*\) given up, \([0-9]*\) stopped at water, \([0-9]*\) fords, \([0-9]*\) blocks, walls \([0-9]*\), inside \([0-9]*\), \([0-9]*\) ms$/\1 \2 \3 \4 \7 \8/p')
		if [ $# != 6 ] || [ "$3" != 0 ] || [ "$5" != 0 ] || [ "$6" != 0 ] || [ $(($2 + $4)) != "$1" ]; then line "- FAIL $TR"; ok=0; else line "- pass $TR"; fi
	elif ! grep -q "STUB written by WP-0" src/main/java/com/myriadthunder/world/Trails.java; then line "- FAIL estate trails: no audit line"; ok=0; fi
	D=$(grep "large doors" "$LOGS/audit.log" | sed 's/.*large doors \([0-9]*\) leaves, \([0-9]*\) broken.*/\1 \2/' | awk '{l+=$1; b+=$2; n++} END {if (n) print n, l, b}')
	if [ -n "$D" ]; then set -- $D; if [ "$3" = 0 ]; then line "- pass large doors: $2 leaves in $1 sects, none broken"; else line "- FAIL large doors: $3 of $2 leaves broken (see audit.log)"; ok=0; fi; fi
fi

if [ -n "$OLDWORLD" ] && [ $ok = 1 ]; then
	# 2.5.1.7 (design D-M5): the saved world through a dedicated server run. The want file and the world JSON are compared
	# with the zip's own copies; nobody joins, so the player files must not change at all.
	WANT=$(dirname "$OLDWORLD")/oldworld-people.txt
	rm -rf run/oldworld "$LOGS/oldworld-in" run/oldworld-people.txt && mkdir -p run/oldworld "$LOGS/oldworld-in"
	unzip -q "$OLDWORLD" -d run/oldworld && unzip -q "$OLDWORLD" -d "$LOGS/oldworld-in"
	if [ ! -f "$WANT" ] || [ ! -f run/oldworld/data/myriadthunder_world.json ]; then line "- FAIL old world: no oldworld-people.txt beside the zip or no data/myriadthunder_world.json in it"; ok=0
	else
		MT_OLDWORLD=check MT_OLDWORLD_WANT="$WANT" timeout 1700 ./gradlew runServer --offline --args="--nogui --world oldworld" > "$LOGS/oldworld.log" 2>&1
		OW=$(grep -o "\[oldworld\] people [0-9]* same, roads [a-z]*" "$LOGS/oldworld.log" | tail -1)
		KEYS=$(python3 -I - "$LOGS/oldworld-in/data/myriadthunder_world.json" run/oldworld/data/myriadthunder_world.json <<'PYKEYS'
import json, re, sys
def keys(at, e, out):
    if isinstance(e, dict):
        for k, v in e.items(): out.add(at + "." + k); keys(at + "." + k, v, out)
    elif isinstance(e, list):
        for v in e: keys(at + "[]", v, out)
a, b = set(), set()
keys("", json.load(open(sys.argv[1], encoding="utf-8")), a)
keys("", json.load(open(sys.argv[2], encoding="utf-8")), b)
ok = lambda k: re.search(r"(?i)(time|touch)[^.\[\]]*$", k.rsplit(".", 1)[-1]) is not None
d = sorted(k for k in a ^ b if not ok(k))
print("same" if not d else "differ " + " ".join(d[:10]))
PYKEYS
)
		PL=same
		for f in $(cd "$LOGS/oldworld-in" && find . -path '*player*' -type f); do cmp -s "$LOGS/oldworld-in/$f" "run/oldworld/$f" || PL="differ $f"; done
		[ -n "$(cd run/oldworld && find . -path '*player*' -type f | while read -r f; do [ -f "$LOGS/oldworld-in/$f" ] || echo "$f"; done)" ] && PL="differ (new player files)"
		OWL="old world $(basename "$(dirname "$OLDWORLD")"): ${OW:-no [oldworld] line}, keys ${KEYS:-unread}, player files $PL"
		if [ -z "$OW" ] || grep -q "\[oldworld\] FAIL" "$LOGS/oldworld.log" || ! echo "$OW" | grep -q "roads same$" || [ "$KEYS" != same ] || [ "$PL" != same ]; then line "- FAIL $OWL (see oldworld.log)"; ok=0; else line "- pass $OWL"; fi
	fi
fi

for t in ${TESTS//,/ }; do
	[ $ok = 1 ] || break
	MT_TEST=$t LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 timeout 1700 xvfb-run -a ./gradlew runClientGameTest -PclientTests --offline > "$LOGS/test-$t.log" 2>&1
	if [ $? = 0 ]; then line "- pass client test $t"; else line "- FAIL client test $t: $(grep -m1 'AssertionError' "$LOGS/test-$t.log" | sed 's/.*AssertionError: //')"; ok=0; fi
done

if [ $ok = 1 ] && [ $DRY = 0 ]; then
	mkdir -p "$OUT"
	PREVZIP=$(ls /mnt/project-files/v6-mod-update-2026-11-10/$PREV/*src.zip 2>/dev/null | head -1)
	if [ -n "$PREVZIP" ]; then
		mkdir -p "$LOGS/prev" && (cd "$LOGS/prev" && unzip -q "$PREVZIP" 'src/main/java/*' 'src/gametest/java/*')
		(diff -ruN "$LOGS/prev/src/main/java" src/main/java; diff -ruN "$LOGS/prev/src/gametest/java" src/gametest/java) | sed "s|$LOGS/prev/||" > "$OUT/$DROP-java.patch"
		line "- patch against $PREV: $(grep -c '^+++' "$OUT/$DROP-java.patch") files"
	fi
	(cd build/libs && zip -q -o "$OUT/myriadthunder-$DROP-jar.zip" *.jar)
	zip -qr "$OUT/myriadthunder-$DROP-src.zip" . -x 'build/*' 'run/*' '.gradle/*' '*/__pycache__/*' 'bin/*'
	line "- packaged in $DROP/"
fi
[ $ok = 1 ] && line "RESULT: PASS" || line "RESULT: FAIL (logs in $LOGS)"
[ $DRY = 0 ] && [ -d "$OUT" ] && cp "$SUM" "$OUT/SUMMARY.md"
[ $ok = 1 ]
