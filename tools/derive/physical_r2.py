"""physical_r2.py <physical r1.json> <edits.json> <looks r2.json> <looks r1.json> <trees r2.json> <out physical r2.json>

r2 (2.5.1.8): curve D (apparent age 18 + 62 x share cubed) and the outlier ages give most people a younger apparent age and
some a new hair colour or facial hair. Applies the re-touches ([old, new] pairs per person, each must apply exactly once)
and checks every living person whose look moved with the r1 rules (physical_r1.check), plus: a stated apparent age is the
new one, and nobody under a look of 45 keeps signs of age."""
import json, re, sys
from physical_r1 import check

ONES = 'zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen'.split()
TENS = '_ _ twenty thirty forty fifty sixty seventy eighty ninety'.split()
def words(n): return ONES[n] if n < 20 else TENS[n // 10] + ('' if n % 10 == 0 else '-' + ONES[n % 10])
NUM = r'((?:twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)(?:-(?:one|two|three|four|five|six|seven|eight|nine))?|\d+|' + '|'.join(ONES[10:]) + r')'
AGED = r"\b(wrinkl\w*|weathered|age-spotted|liver spots|elderly|stooped|sagging|creased|crow's feet|grizzled|hoary|(?<!un)lined|lines at the (?:eyes|corners)|fine lines)\b"


def check2(q, t, L):
    bad = check(q, t, L)
    la = L.get('looks_age')
    for m in re.finditer(r'looks?\s+(?:about\s+|nearly\s+|barely\s+|past\s+|over\s+|under\s+|no more than\s+)?' + NUM + r'\b', t, re.I):
        n = m.group(1).lower()
        if n != words(la) and n != str(la): bad.append(f'stated look {n}, wants {words(la)}')
    if la is not None and la < 45 and re.search(AGED, t, re.I) and not any('signs of age' in b for b in bad): bad.append(f'signs of age at a look of {la}')
    return bad


def main():
    phys, edits, l2, l1, trees = (json.load(open(a)) for a in sys.argv[1:6])
    P = trees['people']
    out = dict(phys); bad = []
    for q, pairs in edits.items():
        t = out[q]
        for old, new in pairs:
            if t.count(old) != 1: bad.append((q, 'edit does not apply once: ' + old)); continue
            t = t.replace(old, new)
        out[q] = t
    moved = [q for q in l2 if l2[q] != l1.get(q) and P[q]['alive']]
    for q in moved:
        for b in check2(q, out[q], l2[q]): bad.append((q, b))
    json.dump(out, open(sys.argv[6], 'w'), ensure_ascii=False, indent=0)
    print(f'{len(moved)} living looks moved, {len(edits)} descriptions re-touched, {len(bad)} problems')
    for b in bad: print(*b)
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
