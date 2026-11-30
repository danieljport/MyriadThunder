"""Family trees for every named house and branch, down to the hearth families (Daniel 2026-11-27).

  python3 tools/derive/family_trees.py <anchors.json> <out.json> [--descriptions descs.json]

Reads the families data (src/main/resources/myriadthunder_families.json) and the lore anchors (one object per house: founder,
generations, how the head and heir stand, partners, branch founders, named people), and writes one tree per house: the line of
heads back to the founder, the living household at each seat (exactly members_target people: kin, partners who married in,
wardens and servants), the branch lines and where they leave the main line, and the house's vassals. The same tree in every
world: the generator is seeded by the house id only. Nameless (tier 1) families are drawn per world by the same rules; three
examples are added. Descriptions are filled in later from a second file keyed by person id.

All rules here are proposals (†) until Daniel approves them.
"""
import json, random, re, sys, zlib
from collections import defaultdict, Counter

ROOT = __file__.rsplit('/tools/', 1)[0]
DATA = json.load(open(ROOT + '/src/main/resources/myriadthunder_families.json'))
REALM = ['Qi Gathering', 'Qi Refining', 'Qi Building', 'Core Formation', 'Nascent Soul', 'Heavenly Being', 'Four Axis', 'Integration']
LIFE = [80, 100, 130, 220, 450, 700, 1000, 1500]   # core.Data.LIFESPAN by realm
MIN_AGE = [8, 14, 18, 30, 50, 80, 120, 180]   # † youngest plausible age at each realm
# r2 (2.5.1.8, Daniel 2026-11-29): minimum ages by house tier from 1,440 balance-bot runs on the player's clock (2 years an
# hour played, 0.5 an hour away, 12 h cap; three one-hour sessions a day). Tier 6 = one root and a legendary body, then a
# root more per tier down (tier 1 = five roots, cultivator path). Minimum = start age (6, 8 or 10 †) + the 10th percentile of
# years to the realm. MIN_AGE above is kept for the first draws only, so r2 moves no pid, name or link.
TIER_MIN_AGE = {6: [6, 7, 8, 23, 38, 54, 70, 79], 5: [6, 7, 8, 23, 40, 60, 79, 92], 4: [8, 9, 10, 29, 50, 75, 96, 113],
                3: [8, 9, 10, 30, 57, 81, 106, 122], 2: [10, 11, 15, 36, 67, 100, 132, 159], 1: [10, 11, 15, 43, 75, 109, 143, 171]}
PRODIGY_MIN_AGE = [6, 7, 8, 21, 32, 48, 64, 78]   # 5th percentile of the best profile over the three legendary bodies
LATE_MIN_AGE = {6: [16, 17, 18, 41, 57, 80, 98, 113], 5: [16, 17, 18, 42, 74, 109, 138, 161], 4: [16, 17, 18, 50, 89, 129, 161, 186],
                3: [16, 17, 24, 57, 97, 137, 177, 206], 2: [16, 17, 25, 64, 106, 162, 210, 257], 1: [16, 17, 25, 65, 114, 177, 229, 274]}
PRODIGY, LATE = 0.03, 0.05   # † one roll per living person; never guaranteed in a house

SURNAMES = ["Li", "Wang", "Zhang", "Liu", "Chen", "Zhao", "Huang", "Zhou", "Wu", "Xu", "Sun", "Ma", "Zhu", "Guo", "Lin", "He", "Gao", "Luo",
            "Xiao", "Ye", "Su", "Han", "Tang", "Feng", "Bai", "Mo", "Shen", "Qin", "Jiang", "Lu", "Fang", "Shi", "Duan", "Song", "Xie", "Deng",
            "Cao", "Peng", "Zeng" , "Cheng", "Yuan", "Pan", "Du", "Dai", "Xia", "Zhong", "Tian", "Jia", "Wei", "Fu", "Qiu", "Yao", "Jin", "Kang"]
GIVEN_M = ["Wei", "Jun", "Ming", "Feng", "Long", "Hai", "Shan", "Chen", "Bo", "Kai", "Tao", "Yi", "Hao", "Zhen", "Yuan", "Qiang", "Gang", "Rui",
           "Chang", "Zhong", "Ping", "Hong", "Jian", "Wuji", "Qingshan", "Tianhe", "Yunfei", "Zihan", "Changfeng",
           "Anjun", "Baoshan", "Bowen", "Chengyu", "Dahai", "Dexin", "Fengyi", "Guangming", "Haoran", "Heng", "Jiahao", "Jingyu", "Junjie",
           "Kang", "Liang", "Minghao", "Mingyuan", "Peng", "Qiming", "Renjie", "Shaoqing", "Shengli", "Shaohua", "Songtao", "Tianyou",
           "Wenbo", "Wenhao", "Xiang", "Xiaobo", "Xingyu", "Yanbin", "Yaozu", "Yong", "Yuhang", "Zemin", "Zhaolin", "Zhihao", "Zhiyuan",
           "Zhuo", "Zixin"]
GIVEN_F = ["Fang", "Hua", "Lan", "Xue", "Yan", "Yu", "Qing", "Ling", "Xin", "Yue", "Jing", "An", "Ning", "Mei", "Rou", "Shu", "Wan", "Zhi",
           "Lian", "Yao", "Ruoxi", "Qingyi", "Xiyue", "Yuning", "Zixuan", "Hanyan", "Biyao", "Lingsu",
           "Ailing", "Baozhu", "Chunhua", "Cuilan", "Danni", "Fei", "Guiying", "Hanxue", "Huiling", "Jiayi", "Jinghua", "Juan", "Lihua",
           "Lingyun", "Meilin", "Mingyue", "Mudan", "Nuan", "Peiyu", "Qianyu", "Ruolan", "Shiyu", "Shuang", "Suyin", "Tingting", "Wanru",
           "Xiaoyu", "Xiaoqing", "Xinyi", "Xiumei", "Yanling", "Yingying", "Yiran", "Youlan", "Yunxi", "Yuxuan", "Zhenzhen", "Zhilan",
           "Ziyi", "Zhuoran"]
# second syllables for two-syllable names beyond the curated lists
SYL_M1 = ["Wen", "Zhi", "Jian", "Hao", "Ming", "Rui", "Cheng", "Hong", "Jun", "Yong", "Kang", "Ze", "Guo", "Shou", "De", "Bo", "Tian",
          "Yun", "Qi", "Shi", "Zhen", "Hai", "Song", "Liang", "Xiu", "Jing", "Yu", "Han", "Chao", "Wei"]
SYL_M2 = ["an", "bin", "chen", "feng", "gang", "hui", "jie", "kai", "lin", "long", "ning", "peng", "qiang", "rong", "sheng", "tao",
          "wei", "xiang", "yang", "yi", "yuan", "zhong", "zhou", "heng", "quan", "shan", "chuan", "lang"]
SYL_F1 = ["Mei", "Lan", "Ling", "Yue", "Xue", "Hua", "Qing", "Yan", "Jing", "Xin", "Rou", "Shu", "Wan", "Yao", "Ning", "Hui", "Li", "Ting",
          "Qian", "Xia", "Yun", "Zhu", "Lu", "Ru", "Xiu", "Ya", "Qiu", "Su", "Chun", "Yi"]
SYL_F2 = ["er", "fang", "hua", "juan", "lan", "li", "lian", "lin", "ling", "na", "ning", "qing", "rou", "shuang", "ting", "wan", "xia",
          "xue", "yan", "ying", "yu", "yue", "yun", "zhen", "zhu", "qi", "xi", "mei"]


def pool(female):
    seen, out = set(), []
    for g in (GIVEN_F if female else GIVEN_M):
        if g not in seen: seen.add(g); out.append(g)
    for a in (SYL_F1 if female else SYL_M1):
        for b in (SYL_F2 if female else SYL_M2):
            g = a + b
            if g.lower() != a.lower() + a.lower() and g not in seen: seen.add(g); out.append(g)
    return out


POOL_M, POOL_F = pool(False), pool(True)
HOUSES = {h['id']: h for h in DATA['houses']}
BRANCHES = {b['id']: b for b in DATA['branches']}
HOUSE_SURNAMES = {h['id']: (h['head']['name'].split()[0] if not h['head']['name'].startswith('The') else h['id'].capitalize()) for h in DATA['houses']}
NAMED_SURNAMES = set(HOUSE_SURNAMES.values())
COMMON = [s for s in SURNAMES if s not in NAMED_SURNAMES]


def surname_of(full, fallback):
    parts = full.split()
    if len(parts) >= 2 and parts[0] in NAMED_SURNAMES | set(SURNAMES): return parts[0], ' '.join(parts[1:])
    return fallback, full


class Gen:
    """One house's clan: the house, its branches, everyone born into or married into it."""
    def __init__(self, house, anchor, people, taken):
        self.h, self.a, self.people, self.taken = house, anchor or {}, people, taken
        self.sur = HOUSE_SURNAMES[house['id']]
        self.r = random.Random(zlib.crc32(('tree:' + house['id']).encode()))
        self.n = 0

    # ---- people
    def pid(self):
        self.n += 1
        return f"{self.h['id']}:{self.n}"

    def name(self, female, surname=None):
        sur = surname or self.sur
        pl = POOL_F if female else POOL_M
        start = self.r.randrange(len(pl))
        for k in range(len(pl)):
            # the curated names first: a quarter of the time look past them
            i = (start + k) % (len(pl) if self.r.random() < 0.25 else min(len(pl), 140))
            g = pl[i]
            full = sur + ' ' + g
            if g.lower() == sur.lower() or full in self.taken: continue
            self.taken.add(full)
            return full
        raise RuntimeError('names ran out for ' + sur)

    def person(self, full, female, realm, *, alive=True, age=None, role='kin', title=None, family=None, born=None, seat=None,
               gen=None, note=None, fixed=False):
        sur, given = surname_of(full, self.sur)
        self.taken.add(full)
        p = {'id': self.pid(), 'name': full, 'surname': sur, 'given': given, 'female': bool(female), 'alive': alive,
             'realm': max(0, min(7, realm)), 'role': role, 'title': title, 'family': family or self.h['id'],
             'born_into': born or (self.h['id'] if sur == self.sur else 'commoner'), 'seat': seat if alive else None,
             'gen': gen, 'father': None, 'mother': None, 'partners': [], 'children': [], 'fixed': fixed, 'note': note}
        p['realm_name'] = REALM[p['realm']]
        if alive: p['age'] = age if age is not None else self.age_for(p['realm'])
        self.people[p['id']] = p
        return p

    def age_for(self, realm, lo=0.2, hi=0.55):
        L = LIFE[max(0, min(7, realm))]
        return max(14, int(L * self.r.uniform(lo, hi)))

    def partner_realm(self, spouse_realm, spouse_age, lo=0, hi=2):
        """A partner's realm: a little under their spouse's, but high enough to have lived as long as the spouse has."""
        pr = max(0, spouse_realm - self.r.randint(lo, hi))
        while pr < spouse_realm and LIFE[pr] * 0.8 < (spouse_age or 0) * 0.9: pr += 1
        return pr

    def link_child(self, parent, child):
        if parent is None: return
        child['mother' if parent['female'] else 'father'] = parent['id']
        if child['id'] not in parent['children']: parent['children'].append(child['id'])
        for q in parent['partners']:
            o = self.people[q]
            if o['alive'] is not None and child['father' if not o['female'] else 'mother'] is None and not o.get('former'):
                child['mother' if o['female'] else 'father'] = o['id']
                if child['id'] not in o['children']: o['children'].append(child['id'])

    def marry(self, a, b):
        if b['id'] not in a['partners']: a['partners'].append(b['id'])
        if a['id'] not in b['partners']: b['partners'].append(a['id'])

    def child_age(self, parent, realm):
        ages = [q['age'] for q in [parent] + [self.people[x] for x in parent['partners']] if q.get('alive') and q.get('age')]
        top = min((min(ages) if ages else 10 ** 6) - 18, int(LIFE[max(0, realm)] * 0.8))
        if top < 16: return max(4, top) if top >= 4 else None
        lo = min(top, max(16, MIN_AGE[max(0, min(7, realm))]))   # nobody reaches a high realm young
        return self.r.randint(lo, top) if top > lo else top


def timeline(g, realm, years, gens):
    """(head's age, years since the head took the seat, years a generation): the founder founded the house `years` ago at about
    forty; each generation after was born `gap` years on; the head is the `gens`-th. The head's age is held inside their realm's
    life (an eighth to three fifths of it)."""
    L = LIFE[max(0, min(7, realm))]
    lo, hi = max(48, int(L * 0.12)), max(48, int(L * 0.6))   # a head is old enough to have a grown heir
    age = years + 40 - int(g.r.uniform(26, 42)) * max(0, gens - 1) if gens > 1 else years + g.r.randint(30, 45)
    age = max(lo, min(hi, age))
    gap = (years + 40 - age) / max(1, gens - 1)
    seat = max(3, min(age - 24, int(years / max(1, gens) * g.r.uniform(0.3, 0.9)))) if gens > 1 else years
    return age, seat, gap


def build_family(g, fam, tier, head_spec, heir_spec, steward, offices, members_target, openness, a_head, a_heir, named_others,
                 line_parent_head, gen_head, kind, head_age=None):
    """Fill one seat's household (a house or a branch) to exactly members_target. Returns the family record."""
    people, r, sid = g.people, g.r, fam
    R = head_spec['realm']
    floor = max(0, R - 4)
    rec = {'id': fam, 'household': [], 'elsewhere': []}

    def realm_under(lo, hi):
        return max(floor, R - r.randint(lo, hi))

    wardens = {6: 10, 5: 4, 4: 2}.get(tier, 1 if tier == 3 and openness in ('guarded', 'closed') else 0)
    servants = {6: 30}.get(tier, round(members_target * {5: 0.2, 4: 0.15}.get(tier, 0)) if tier >= 4 else (1 if tier == 3 and members_target >= 10 else 0))
    retainer_offices = [o for o in offices if o.get('relation_to_head') == 'retainer' and not o['name'].startswith(g.sur + ' ')]
    kin_target = members_target - wardens - servants - len(retainer_offices)
    home = []   # kin and partners living at the seat

    def at(p):
        p['seat'] = sid
        home.append(p)
        return p

    # the head
    if head_age is None: head_age = g.age_for(R, 0.3, 0.55) if R >= 3 else r.randint(42, 62)
    head = at(g.person(head_spec['name'], head_spec['female'], R, age=head_age, role='head', family=fam, gen=gen_head, fixed=True))
    rec['head'] = head['id']
    if line_parent_head is not None and a_head.get('relation_to_previous_head', 'child') in ('child',):
        g.link_child(line_parent_head, head)
    # partner
    ps = a_head.get('partner', 'living')
    if ps in ('living', 'widowed') and len(home) < kin_target:
        pfem = a_head.get('partner_female')
        pfem = (not head['female']) if pfem is None else pfem
        pname = a_head.get('partner_name') or g.name(pfem, r.choice(COMMON))
        pborn = a_head.get('partner_from_house') or 'commoner'
        pr = max(floor, g.partner_realm(R, head_age, 1, 2))
        if ps == 'living':
            p = at(g.person(pname, pfem, pr, age=min(int(head_age * r.uniform(0.85, 1.05)), int(LIFE[pr] * 0.8)), role='partner',
                            family=fam, born=pborn, gen=gen_head))
        else:
            p = g.person(pname, pfem, pr, alive=False, role='partner', family=fam, born=pborn, gen=gen_head, note='died before the present day')
        g.marry(head, p)
        rec['head_partner'] = p['id']

    def new_child(parent, realm, female=None, role='kin', name=None, fixed=False, alive=True, title=None):
        female = r.random() < 0.5 if female is None else female
        if not alive:
            c = g.person(name or g.name(female), female, realm, alive=False, role=role, family=fam, gen=(parent.get('gen') or 0) + 1, fixed=fixed)
        else:
            age = g.child_age(parent, realm)
            if age is None:   # too young a parent for that realm: raise the realm until the ages fit
                realm = max(realm, 1)
                age = max(4, (parent.get('age') or 60) - 18)
            c = g.person(name or g.name(female), female, realm, age=age, role=role, family=fam, gen=(parent.get('gen') or 0) + 1, fixed=fixed, title=title)
        g.link_child(parent, c)
        if not parent['partners'] and not parent.get('betrothed_to'):   # nobody has a child alone: a late partner
            g.link_child(new_partner(parent, alive=False), c)
        return c

    def new_partner(of, from_house=None, name=None, female=None, alive=True, status='living'):
        female = (not of['female']) if female is None else female
        pr = max(floor, g.partner_realm(of['realm'], of.get('age') or 30, 0, 1))
        nm = name or g.name(female, r.choice(COMMON))
        if alive:
            age = max(16, min(int((of.get('age') or 30) * r.uniform(0.85, 1.12)), int(LIFE[pr] * 0.8)))
            kids = [people[c].get('age') or 0 for c in of['children'] if people[c].get('alive')]
            if kids: age = max(age, max(kids) + 18)
            p = g.person(nm, female, pr, age=age, role='partner', family=fam, born=from_house or 'commoner', gen=of.get('gen'))
        else:
            p = g.person(nm, female, pr, alive=False, role='partner', family=fam, born=from_house or 'commoner', gen=of.get('gen'))
        if status == 'betrothed':
            p['betrothed'] = True
            if of['id'] not in p.get('betrothed_to', []): p['betrothed_to'] = [of['id']]
            of.setdefault('betrothed_to', []).append(p['id'])
        else:
            g.marry(of, p)
        return p

    # the head's parents: the previous head and their partner (the caller links the line); a younger head may still have a parent
    hp = None
    if line_parent_head is not None and line_parent_head.get('alive'):
        hp = line_parent_head

    siblings, children, nephews, uncles, cousins = [], [], [], [], []

    def sibling(female=None, name=None, role='kin', fixed=False, title=None, alive=True):
        female = r.random() < 0.5 if female is None else female
        pr = realm_under(1, 3)
        if alive:
            age = max(18, min(int(head_age * r.uniform(0.75, 1.2)), int(LIFE[pr] * 0.8)))
            s = g.person(name or g.name(female), female, pr, age=age, role=role, family=fam, gen=gen_head, fixed=fixed, title=title)
        else:
            s = g.person(name or g.name(female), female, pr, alive=False, role=role, family=fam, gen=gen_head, fixed=fixed, title=title)
        if line_parent_head is not None: g.link_child(line_parent_head, s)
        siblings.append(s)
        return s

    def child(female=None, name=None, role='kin', fixed=False, title=None, realm=None, alive=True):
        c = new_child(head, realm if realm is not None else realm_under(1, 3), female, role, name, fixed, alive, title)
        children.append(c)
        return c

    def uncle(female=None, name=None, role='kin', fixed=False, title=None):
        female = r.random() < 0.5 if female is None else female
        pr = realm_under(1, 2)
        age = max(head_age + 18, min(int(head_age * r.uniform(1.15, 1.5)), int(LIFE[pr] * 0.85)))
        if age > LIFE[pr] * 0.9:
            u = g.person(name or g.name(female), female, pr, alive=False, role=role, family=fam, gen=gen_head - 1, fixed=fixed, title=title)
        else:
            u = g.person(name or g.name(female), female, pr, age=age, role=role, family=fam, gen=gen_head - 1, fixed=fixed, title=title)
        u['uncle_of'] = head['id']
        if line_parent_head is not None and line_parent_head.get('father_id_for_uncles'):
            pass
        # an uncle is a child of the head's grandparent: the line above the previous head
        gp = people.get(line_parent_head['father'] or line_parent_head['mother'] or '') if line_parent_head else None
        if gp: g.link_child(gp, u)
        uncles.append(u)
        return u

    def cousin(female=None, name=None, role='kin', fixed=False, title=None):
        par = next((u for u in uncles if u['alive'] is not None), None) or uncle()
        c = new_child(par, realm_under(2, 4), female, role, name, fixed, True, title)
        cousins.append(c)
        return c

    def nephew(female=None, name=None, role='kin', fixed=False, title=None):
        par = next((s for s in siblings), None) or sibling()
        c = new_child(par, realm_under(2, 4), female, role, name, fixed, True, title)
        nephews.append(c)
        return c

    def grandchild(female=None, name=None, role='kin', fixed=False, title=None):
        par = next((c for c in children if c['alive'] and c['role'] != 'heir'), None) or child()
        c = new_child(par, realm_under(2, 4), female, role, name, fixed, True, title)
        return c

    def by_relation(rel, female, name, role, title=None, fixed=True):
        f = {'sibling': sibling, 'child': child, 'nephew_or_niece': nephew, 'cousin': cousin, 'uncle_or_aunt': uncle,
             'grandchild': grandchild}.get(rel)
        if rel == 'partner' and 'head_partner' not in rec:
            pr = max(floor, g.partner_realm(R, head_age, 1, 1))
            p = g.person(name, female, pr, age=min(head_age, int(LIFE[pr] * 0.8)), role=role, family=fam,
                         gen=gen_head, fixed=fixed, title=title)
            g.marry(head, p); rec['head_partner'] = p['id']
            return p
        if rel == 'parent':
            pr = R
            p = g.person(name, female, pr, age=min(int(head_age * 1.35) + 20, int(LIFE[pr] * 0.85)), role=role, family=fam, gen=gen_head - 1,
                         fixed=fixed, title=title)
            g.link_child(p, head)
            return p
        return (f or cousin)(female, name, role, fixed, title)

    # the heir
    if heir_spec:
        rel = a_heir.get('relation_to_head', 'child')
        hr = max(floor, R - 1)
        if rel == 'child':
            heir = child(heir_spec['female'], heir_spec['name'], 'heir', True, realm=hr)
        elif rel == 'sibling':
            heir = sibling(heir_spec['female'], heir_spec['name'], 'heir', True)
        else:
            heir = by_relation(rel, heir_spec['female'], heir_spec['name'], 'heir')
        heir['realm'] = hr; heir['realm_name'] = REALM[hr]
        if heir.get('age') and heir['age'] > LIFE[hr] * 0.8: heir['age'] = int(LIFE[hr] * 0.6)
        at(heir)
        rec['heir'] = heir['id']
        st = a_heir.get('partner', 'living' if r.random() < 0.55 else 'none')
        if st in ('living', 'betrothed', 'widowed'):
            fh = a_heir.get('partner_from_house')
            pf = a_heir.get('partner_female')
            hp_ = new_partner(heir, fh, a_heir.get('partner_name'), (not heir['female']) if pf is None else pf, alive=(st != 'widowed'), status=st)
            rec['heir_partner'] = hp_['id']
            if st == 'living': at(hp_)
            elif st == 'betrothed': rec['elsewhere'].append(hp_['id'])
    # steward and offices
    if steward:
        rel = steward.get('relation', 'sibling')
        s = by_relation(rel, steward['female'], steward['name'], 'steward', 'Steward')
        if s['seat'] is None or s not in home: at(s) if s['alive'] else None
        rec['steward'] = s['id']
    for o in offices:
        if o in retainer_offices: continue
        rel = o.get('relation_to_head', 'cousin')
        if rel == 'retainer': rel = 'cousin'
        s = by_relation(rel, o['female'], o['name'], 'office', o.get('title'))
        if s not in home and s['alive']: at(s)
    # people the lore names
    for o in named_others:
        # a name already on this house's tree is skipped; one another house made (a bride, a shared ancestor) is made again here
        # and the two are joined into one person once every house is built (join_houses)
        if any(p['name'] == o['name'] and (p['family'] == fam or p['family'].split('_b')[0] == fam.split('_b')[0]) for p in people.values()):
            continue
        rel = o.get('relation', '')
        p = lore_person(g, o, head, rec, fam, gen_head, siblings, children, by_relation, new_partner, realm_under)
        if p is not None: p['lore'] = True   # the lore says who they are: no partner or child of chance
        if p is not None and p['alive'] and o.get('lives_at_seat') and p not in home: at(p)
        elif p is not None and p['alive']: rec['elsewhere'].append(p['id'])

    # fill the household to its size: children, grandchildren, siblings and theirs, uncles and cousins
    steps = 0
    want_children = a_head.get('children')
    if want_children is None: want_children = r.randint(2, 5) if tier >= 3 else r.randint(2, 4)
    while len(home) < kin_target and steps < 400:
        steps += 1
        need = kin_target - len(home)
        live_children = [c for c in children if c['alive']]
        if len(children) < want_children:
            at(child())
        elif hp is None and steps == 3 and tier >= 3 and r.random() < 0.35 and line_parent_head is not None and line_parent_head.get('alive') is False:
            # a surviving parent of the head (the previous head's partner)
            par = next((people[q] for q in line_parent_head['partners'] if people[q]['alive']), None)
            if par is None:
                pr = R
                par = g.person(g.name(not line_parent_head['female'], r.choice(COMMON)), not line_parent_head['female'], max(floor, R - 1),
                               age=min(int(head_age * 1.3) + 20, int(LIFE[max(floor, R - 1)] * 0.85)), role='partner', family=fam, gen=gen_head - 1)
                g.marry(line_parent_head, par)
                g.link_child(par, head)
                for s in siblings: g.link_child(par, s)
            if par['age'] > LIFE[par['realm']] * 0.9: par['age'] = int(LIFE[par['realm']] * 0.85)
            at(par); hp = par
        elif any(c.get('age', 0) >= 20 and not c['partners'] and not c.get('betrothed_to') and not c.get('lore') for c in live_children) and need >= 1 and r.random() < 0.7:
            c = next(c for c in live_children if c.get('age', 0) >= 20 and not c['partners'] and not c.get('betrothed_to') and not c.get('lore'))
            if c['female'] and r.random() < 0.35:
                c['married_out'] = True   # a daughter married into another family: listed, living elsewhere
                p = new_partner(c); p['seat'] = None; p['elsewhere'] = True
                if c in home: home.remove(c); c['seat'] = None; rec['elsewhere'].append(c['id'])
            else:
                at(new_partner(c))
        elif live_children and r.random() < 0.45 and need >= 1:
            wed = [c for c in live_children if c.get('age', 0) >= 34 and c['partners']]   # grandchildren come of a married child
            par = r.choice(wed or live_children)
            if par in wed:
                at(new_child(par, realm_under(2, 4)))
            else:
                at(sibling()) if len(siblings) < 4 else at(cousin())
        elif len(siblings) < (3 if tier >= 4 else 2):
            s = at(sibling())
        elif siblings and r.random() < 0.5:
            s = r.choice([s for s in siblings if s['alive']] or siblings)
            if s['alive'] and not s['partners'] and s.get('age', 0) >= 22 and not s.get('lore'): at(new_partner(s))
            else: at(new_child(s, realm_under(2, 4)) if s.get('age', 0) >= 34 or not s['alive'] else cousin())
        elif len(uncles) < 2:
            u = uncle()
            if u['alive']: at(u)
        else:
            at(cousin())
    while len(home) > kin_target:   # the lore named more people than the house holds: the furthest kin live elsewhere
        far = next((p for p in reversed(home) if p['role'] == 'kin'), None)
        if far is None: break
        home.remove(far); far['seat'] = None; rec['elsewhere'].append(far['id'])

    staff = []
    for o in retainer_offices:
        sur, _ = surname_of(o['name'], r.choice(COMMON))
        s = g.person(o['name'], o['female'], max(0, R - 3), role='office', title=o.get('title'), family=fam, born='commoner', fixed=True)
        s['seat'] = sid; staff.append(s)
    for i in range(wardens):
        f = r.random() < 0.3
        s = g.person(g.name(f, r.choice(COMMON)), f, max(0, R - 2 - (1 if tier >= 5 else 0)), role='warden', title='Warden', family=fam,
                     born='commoner', age=0)
        s['age'] = min(int(LIFE[s['realm']] * 0.6), max(r.randint(24, 60), MIN_AGE[s['realm']] + r.randint(0, 40)))
        s['seat'] = sid; staff.append(s)
    duties = SERVANT_DUTIES[:]
    r.shuffle(duties)
    for i in range(servants):
        f = r.random() < 0.55
        rl = 0 if r.random() < 0.6 else 1
        if tier >= 5 and i < 3: rl = 2
        s = g.person(g.name(f, r.choice(COMMON)), f, rl, role='servant', title=duties[i % len(duties)], family=fam, born='commoner',
                     age=r.randint(16, 66))
        s['seat'] = sid; staff.append(s)
    rec['household'] = [p['id'] for p in home] + [p['id'] for p in staff]
    rec['kin_at_home'] = len(home)
    return rec


SERVANT_DUTIES = ['Cook', 'Kitchen hand', 'Maid', 'Chamber servant', 'Groom', 'Gatekeeper', 'Gardener', 'Clerk', 'Scribe', 'Nurse',
                  'Porter', 'Laundress', 'Runner', 'Physician', 'Tutor', 'Seamstress', 'Water-carrier', 'Lamp-keeper', 'Storekeeper',
                  'Herald', 'Archivist', 'Tea servant', 'Stable hand', 'Sweeper']

REL_WORDS = [
    (r'\b(late |deceased )?(wife|husband|partner|consort)\b', 'partner'),
    (r'\bbetrothed\b', 'betrothed'),
    (r'\b(great-)+grand(father|mother|parent)\b', 'ancestor'),
    (r'\bgrand(father|mother|parent)\b', 'grandparent'),
    (r'\bgrand(son|daughter|child)\b', 'grandchild'),
    (r'\b(father|mother|parent)\b', 'parent'),
    (r'\b(son|daughter|child)\b', 'child'),
    (r'\b(brother|sister|sibling|twin)\b', 'sibling'),
    (r'\b(nephew|niece)\b', 'nephew_or_niece'),
    (r'\b(uncle|aunt)\b', 'uncle_or_aunt'),
    (r'\bcousin\b', 'cousin'),
    (r'\b(founder|ancestor|forebear)\b', 'ancestor'),
]


def lore_person(g, o, head, rec, fam, gen_head, siblings, children, by_relation, new_partner, realm_under):
    """A person the lore names, placed by their relation to the head (or to another named person: "wife of X", "son of X")."""
    people, r_ = g.people, g.r
    text = (o.get('relation') or '').lower()
    alive = bool(o.get('alive', True))
    def top_of(p):   # the earliest ancestor on record
        seen = set()
        while True:
            q = people.get(p.get('father') or p.get('mother') or '')
            if q is None or q['id'] in seen: return p
            seen.add(q['id']); p = q
    m = re.search(r'\b(wife|husband|partner|betrothed|bride|son|daughter|child|twin sister|twin brother|sister|brother|sibling|twin) of '
                  r'(?:(?:his|her|their|the) )?(?:ancestor )?([a-z][a-z ]+)', text)
    if m:
        who = m.group(2).strip()
        if who in ('founder', 'house founder', 'first head'):
            tgt = top_of(head)
        else:
            tgt = next((p for p in people.values() if p['name'].lower() == who or p['name'].lower().startswith(who)), None)
        if tgt is not None and m.group(1) in ('twin sister', 'twin brother', 'sister', 'brother', 'sibling', 'twin'):
            par = people.get(tgt.get('father') or tgt.get('mother') or '')
            if par is None:   # brother or sister of someone with no parent on record (a founder): their late parent heads the tree
                pf = r_.random() < 0.3
                par = g.person(g.name(pf, g.sur), pf, tgt['realm'], alive=False, role='ancestor', family=tgt['family'],
                               gen=(tgt.get('gen') or 1) - 1, note='parent of ' + tgt['name'] + ' and ' + o['name'])
                g.link_child(par, tgt)
            p = g.person(o['name'], o['female'], tgt['realm'], alive=alive, role='kin', family=fam, gen=tgt.get('gen'), fixed=True,
                         age=None if not alive else tgt.get('age'))
            if par is not None: g.link_child(par, p)
            p['note'] = o.get('note'); p['relation_text'] = o.get('relation')
            return p
        if tgt is not None:
            if m.group(1) in ('wife', 'husband', 'partner', 'bride', 'betrothed'):
                p = new_partner(tgt, None, o['name'], o['female'], alive=alive, status='betrothed' if m.group(1) == 'betrothed' else 'living')
            else:
                p = g.person(o['name'], o['female'], max(0, tgt['realm'] - 1), alive=alive, role='kin', family=fam, gen=(tgt.get('gen') or 0) + 1,
                             age=None if not alive else max(6, min((tgt.get('age') or 40) - 20, int(LIFE[max(0, tgt['realm'] - 1)] * 0.7))))
                g.link_child(tgt, p)
                if not tgt['partners'] and not tgt.get('betrothed_to'):   # the other parent, long dead
                    g.link_child(new_partner(tgt, None, None, None, alive=False), p)
            p['note'] = o.get('note'); p['relation_text'] = o.get('relation'); p['fixed'] = True
            return p
    kind = next((k for pat, k in REL_WORDS if re.search(pat, text)), 'cousin')
    if kind == 'partner':
        pr = g.partner_realm(head['realm'], head.get('age', 60), 1, 1)
        p = g.person(o['name'], o['female'], pr, alive=alive, role='partner', family=fam, gen=gen_head,
                     age=None if not alive else min(head.get('age', 60), int(LIFE[pr] * 0.8)), fixed=True)
        g.marry(head, p)
        if 'head_partner' in rec and alive is False:
            p['former'] = True
    elif kind in ('ancestor', 'grandparent'):
        top = top_of(head)
        p = g.person(o['name'], o['female'], head['realm'], alive=False, role='ancestor', family=fam,
                     gen=((top.get('gen') or 1) - 1) if kind == 'ancestor' else gen_head - 2, fixed=True)
        if kind == 'ancestor' and top is not head: g.link_child(p, top)   # a forebear before the line on record: the top of the tree
    elif kind == 'betrothed':
        p = new_partner(head, None, o['name'], o['female'], alive=True, status='betrothed')
    elif kind == 'child':
        p = by_relation('child', o['female'], o['name'], 'kin', None, True) if alive else None
        if p is None:
            p = g.person(o['name'], o['female'], max(0, head['realm'] - 2), alive=False, role='kin', family=fam, gen=gen_head + 1, fixed=True)
            g.link_child(head, p); children.append(p)
    elif kind == 'sibling' and not alive:
        p = g.person(o['name'], o['female'], max(0, head['realm'] - 1), alive=False, role='kin', family=fam, gen=gen_head, fixed=True)
        hp = people.get(head['father'] or head['mother'] or '')
        if hp: g.link_child(hp, p)
        siblings.append(p)
    elif kind == 'parent':
        hp = people.get(head['father'] or head['mother'] or '')
        if hp is not None and hp['name'] == o['name']: return hp
        p = g.person(o['name'], o['female'], head['realm'], alive=alive, role='kin', family=fam, gen=gen_head - 1, fixed=True,
                     age=None if not alive else min(int(head.get('age', 60) * 1.3) + 20, int(LIFE[head['realm']] * 0.85)))
        g.link_child(p, head)
    else:
        p = by_relation(kind, o['female'], o['name'], 'kin', None, True)
        if not alive: p['alive'] = False; p.pop('age', None); p['seat'] = None
    p['note'] = o.get('note'); p['relation_text'] = o.get('relation')
    return p


def line_of_heads(g, a, house_head, G, seat_years=None, Y=None):
    """The main line from the founder to the head's parent: generation 1 .. G-1, each a child of the one before."""
    people, r = g.people, g.r
    fd = a.get('founder') or {}
    years = Y or max(40, int(fd.get('years_ago') or 120))
    named = {ph['generation']: ph for ph in a.get('past_heads', []) if isinstance(ph.get('generation'), int)}
    R = house_head['realm']
    line, prev = [], None
    for gen in range(1, G):
        ph = named.get(gen)
        if gen == 1 and fd.get('name'):
            nm, fem = fd['name'], fd.get('female', False)
        elif ph:
            nm, fem = ph['name'], ph.get('female', False)
        else:
            fem = r.random() < 0.2
            nm = g.name(fem)
        same = next((q for q in people.values() if q['name'] == nm), None)
        if same is not None and not same['alive']:   # shared ancestors (Yin and Yang): one person on both trees
            if same['role'] != 'past_head':
                same['role'] = 'past_head'; same['family'] = g.h['id']
            if same.get('led') is None:
                x = seat_years if seat_years is not None else int(years / max(2, G))
                span = (years - x) / max(1, G - 1)
                same['led'] = [int(years - span * (gen - 1)), max(int(years - span * gen), x)]
            if prev is not None and same.get('father') != prev['id'] and same.get('mother') != prev['id']: g.link_child(prev, same)
            line.append(same); prev = same
            continue
        if same is not None:
            nm = g.name(fem)
        p = g.person(nm, fem, max(0, R - (0 if gen > 1 else 0) + (1 if gen == 1 and R < 7 and r.random() < 0.3 else 0)), alive=False, role='past_head',
                     gen=gen, fixed=bool(ph or gen == 1), note=(ph or {}).get('note') or (fd.get('how') if gen == 1 else None))
        x = seat_years if seat_years is not None else int(years / max(2, G))
        span = (years - x) / max(1, G - 1)
        p['led'] = [int(years - span * (gen - 1)), max(int(years - span * gen), x)]
        if prev is not None: g.link_child(prev, p)
        line.append(p); prev = p
    return line


def build_house(h, a, people, taken):
    g = Gen(h, a, people, taken)
    tier = h['tier']
    G = max(1, int(a.get('generations_to_head') or {6: 12, 5: 7, 4: 6, 3: 5, 2: 4}[tier]))
    head_spec = dict(h['head'])
    if head_spec.get('name_generated') or '(generated)' in head_spec.get('name', ''):
        nm = a.get('head_name')
        head_spec['name'] = nm or g.name(head_spec.get('female', False))
    if head_spec['name'] == 'The Emperor': head_spec['name'] = 'The Emperor'
    rel_prev = (a.get('head') or {}).get('relation_to_previous_head', 'child')
    Y = max(40, int((a.get('founder') or {}).get('years_ago') or {6: 400, 5: 300, 4: 220, 3: 150, 2: 100}[tier]))
    head_age, seat_years, gap = timeline(g, head_spec['realm'], Y, G if rel_prev != 'founder' else 1)
    # a daughter of this house already married or betrothed into a house built earlier: her parent must be old enough
    for b in [p for p in people.values() if p['born_into'] == h['id'] and p['role'] == 'partner' and p['alive']
              and not p.get('father') and not p.get('mother')]:
        sp = people.get((b['partners'] or b.get('betrothed_to') or [''])[0])
        lo = max(18, MIN_AGE[b['realm']], int((sp.get('age') or 0) * 0.55) if sp else 18)
        b['age'] = max(lo, min(b['age'], head_age - 22))
        if head_age < b['age'] + 20:
            head_age = min(int(LIFE[head_spec['realm']] * 0.8), b['age'] + 20 + g.r.randint(2, 14))
            seat_years = min(seat_years, head_age - 24)
    line = line_of_heads(g, a, head_spec, G if rel_prev != 'founder' else 1, seat_years, Y)
    parent = line[-1] if line else None
    seeds = {x['role']: x for x in h.get('roster_seed', []) if x['role'] in ('heir', 'steward')}
    offs = [dict(x) for x in h.get('roster_seed', []) if x['role'] == 'office']
    for o in offs:
        rel = next((q.get('relation_to_head') for q in a.get('offices', []) if q.get('name') in (o.get('name'), o.get('title'))), None)
        o['relation_to_head'] = rel or 'cousin'
    stw = seeds.get('steward')
    if stw: stw = dict(stw); stw['relation'] = a.get('steward_relation', 'sibling')
    heir_spec = seeds.get('heir')
    if heir_spec is None and (a.get('heir') or {}).get('relation_to_head'):   # a hearth house: the data names no heir, the lore does
        heir_spec = {'name': None, 'female': g.r.random() < 0.45, 'realm': max(0, head_spec['realm'] - 1)}
    rec = build_family(g, h['id'], tier, head_spec, heir_spec, stw, offs, h['members_target'], h.get('openness'),
                       a.get('head') or {}, a.get('heir') or {}, a.get('named_others', []), parent, G, 'house', head_age)
    rec['founded_years_ago'] = Y; rec['head_seated_years_ago'] = seat_years
    head = people[rec['head']]
    if parent is not None and rel_prev != 'child':
        # the head came to the seat another way: hang them under the line as the lore says
        if rel_prev == 'nephew_or_niece':
            mid = g.person(g.name(g.r.random() < 0.5), g.r.random() < 0.5, head['realm'], alive=False, role='kin', gen=G - 1)
            g.link_child(line[-2] if len(line) > 1 else None, mid)
            g.link_child(mid, head)
        elif rel_prev == 'grandchild':
            mid = g.person(g.name(g.r.random() < 0.5), g.r.random() < 0.5, head['realm'], alive=False, role='kin', gen=G - 1)
            g.link_child(parent, mid); g.link_child(mid, head)
        elif rel_prev in ('younger_sibling', 'cousin', 'partner'):
            if len(line) > 1: g.link_child(line[-2], head)
            if rel_prev == 'partner': g.marry(parent, head)
    rec.update({'name': h['name'], 'tier': tier, 'tier_name': h.get('tier_name'), 'surname': g.sur, 'kind': 'house', 'parent': None,
                'seat': (h.get('placement') or {}).get('seat'), 'members_target': h['members_target'], 'line': [p['id'] for p in line] + [head['id']],
                'founder': line[0]['id'] if line else head['id'], 'generations': G, 'branches': list(h.get('branches', [])),
                'facts': a.get('facts', []), 'openness': h.get('openness')})
    fams = [rec]
    # branches
    banc = {b['branch']: b for b in a.get('branches', [])}
    for bid in h.get('branches', []):
        b = BRANCHES[bid]
        ba = banc.get(bid, {})
        k = int(ba.get('founder_child_of_generation') or max(1, G - 2))
        k = max(1, min(k, len(line) or 1))
        ancestor = line[k - 1] if line else head
        fname = ba.get('founder_name')
        bhead = b['head']
        branch_line = []
        if fname and fname == bhead['name']:
            par = ancestor
            gen_bhead = ancestor['gen'] + 1
        else:
            if not fname or (fname in g.taken and any(p['name'] == fname for p in people.values())):
                fname = g.name(bool(ba.get('founder_female', False)))
            f = g.person(fname, bool(ba.get('founder_female', False)), max(0, b['head']['realm']), alive=False, role='branch_founder', family=bid,
                         gen=ancestor['gen'] + 1, fixed=bool(ba.get('founder_name')), note=ba.get('note'))
            f['founded'] = ba.get('founded_years_ago')
            g.link_child(ancestor, f)
            branch_line.append(f)
            par = f
            gen_bhead = max(f['gen'] + 1, G - 1 + (1 if b['tier'] <= 3 else 0))
            for gg in range(f['gen'] + 1, gen_bhead):
                fem = g.r.random() < 0.25
                mid = g.person(g.name(fem), fem, b['head']['realm'], alive=False, role='past_head', family=bid, gen=gg)
                g.link_child(par, mid); branch_line.append(mid); par = mid
        bheir = b.get('heir')
        bh_a = {'relation_to_previous_head': 'child', 'partner': ba.get('head_partner', 'living'), 'partner_name': ba.get('head_partner_name'),
                'partner_female': ba.get('head_partner_female'), 'partner_from_house': None, 'children': None}
        heir_a = {'relation_to_head': ba.get('heir_relation_to_head', 'child'), 'partner': None}
        Yb = int(ba.get('founded_years_ago') or max(30, int(Y * (G - k) / max(1, G))))
        bage, bseat, _ = timeline(g, bhead['realm'], Yb, max(1, gen_bhead - (branch_line[0]['gen'] if branch_line else gen_bhead) + 1))
        for i, mid in enumerate(branch_line):
            span = (Yb - bseat) / max(1, len(branch_line))
            mid['led'] = [int(Yb - span * i), max(int(Yb - span * (i + 1)), bseat)]
        brec = build_family(g, bid, b['tier'], dict(bhead), dict(bheir) if bheir else None, None, [], b['members_target'],
                            h.get('openness'), bh_a, heir_a, [], par, gen_bhead, 'branch', bage)
        brec['head_seated_years_ago'] = bseat
        brec.update({'name': b['name'], 'tier': b['tier'], 'surname': g.sur, 'kind': 'branch', 'parent': h['id'], 'seat': b.get('seat'),
                     'members_target': b['members_target'], 'line': [p['id'] for p in branch_line] + [brec['head']],
                     'founder': (branch_line[0]['id'] if branch_line else brec['head']), 'founded_years_ago': ba.get('founded_years_ago'),
                     'branch_of_generation': k, 'seat_class': b.get('seat_class'), 'text': b.get('text'), 'note': ba.get('note')})
        fams.append(brec)
    return fams


def nameless_examples(people, taken, n=3):
    out = []
    r = random.Random(20261127)
    for i in range(n):
        sur = r.choice(COMMON)
        fake = {'id': f'nameless_{i + 1}', 'name': f'The {sur} family (an example)', 'tier': 1, 'members_target': r.randint(4, 8),
                'head': {'name': sur + ' ' + r.choice(GIVEN_M), 'female': r.random() < 0.3, 'realm': r.randint(0, 2)}, 'branches': [],
                'roster_seed': [], 'openness': 'open'}
        HOUSE_SURNAMES[fake['id']] = sur
        g = Gen(fake, {}, people, taken)
        fake['head']['name'] = g.name(fake['head']['female'], sur)
        pf = r.random() < 0.4   # the head's late parent, so brothers and sisters hang from someone on the tree
        par = g.person(g.name(pf, sur), pf, fake['head']['realm'], alive=False, role='kin', family=fake['id'], gen=1,
                       note='the late parent of the head')
        rec = build_family(g, fake['id'], 1, fake['head'], None, None, [], fake['members_target'], 'open',
                           {'partner': 'living' if r.random() < 0.8 else 'widowed'}, {}, [], par, 2, 'nameless')
        rec.update({'name': fake['name'], 'tier': 1, 'surname': sur, 'kind': 'nameless', 'parent': None, 'seat': 'a family home in a town or village (drawn per world)',
                    'members_target': fake['members_target'], 'line': [par['id'], rec['head']], 'founder': par['id'], 'generations': 2, 'branches': []})
        out.append(rec)
    return out


def same_person(A, B):
    """Two records with one name are one person when they share a parent or a partner, or when one is a daughter or son of a house
    and the other is a partner (or the betrothed) born into that same house."""
    ka = {A.get('father'), A.get('mother')} - {None}
    kb = {B.get('father'), B.get('mother')} - {None}
    if ka & kb: return True
    if set(A['partners'] + A.get('betrothed_to', [])) & set(B['partners'] + B.get('betrothed_to', [])): return True
    if A['alive'] != B['alive']: return False
    house = lambda p: p['family'].split('_b')[0]
    for x, y in ((A, B), (B, A)):
        born_there = y['born_into'] == house(x) or y['surname'] == HOUSE_SURNAMES.get(house(x))   # generated partners never carry a house surname
        if y['role'] == 'partner' and born_there and x['born_into'] == house(x) and x['role'] != 'partner': return True
    return False


def rename_namesakes(people):
    """Partners the lore did not name for themselves (an anchor's invented spouse) who share a name with someone else get a new
    given name. Lore namesakes (Qiao Wei) stay."""
    r = random.Random(20261128)
    taken = {p['name'] for p in people.values()}
    seen = {}
    tier = lambda p: -(HOUSES.get(p['family']) or BRANCHES.get(p['family']) or {'tier': 1})['tier']   # the greater house keeps the name
    key = lambda p: (not any(people[q]['role'] in ('head', 'heir') for q in p['partners'] + p.get('betrothed_to', []) if q in people), tier(p), p['id'])
    for p in sorted(people.values(), key=key):
        if p['name'] not in seen: seen[p['name']] = p; continue
        if p['role'] != 'partner' or p['born_into'] not in ('commoner', None): continue
        sur = p['surname']
        pl = POOL_F if p['female'] else POOL_M
        for _ in range(4000):
            g = pl[r.randrange(min(len(pl), 400))]
            if sur + ' ' + g not in taken and g.lower() != sur.lower(): break
        p['name'], p['given'] = sur + ' ' + g, g
        taken.add(p['name'])


def join_houses(people, fams):
    """Marriages across houses. A person two houses both name (a daughter in one, a partner in the other) becomes one person: the
    daughter keeps her parents and takes the partner's ties, and lives with her spouse if married, at home if only betrothed. A partner
    from a named house whom her own house does not name becomes a child of that house's head when the ages allow."""
    byid = {f['id']: f for f in fams}
    byname = {}
    for p in people.values(): byname.setdefault(p['name'], []).append(p)
    for nm, ps in byname.items():
        if len(ps) < 2: continue
        home = [p for p in ps if p.get('father') or p.get('mother')]
        A = home[0] if home else ps[0]
        for B in [p for p in ps if p is not A]:
            if not same_person(A, B): continue   # namesakes (the founder Qiao Wei and the living Qiao Wei), not one person
            dd = lambda xs: list(dict.fromkeys(xs))
            for q in B['partners']:
                o = people[q]; o['partners'] = dd(A['id'] if x == B['id'] else x for x in o['partners'])
                if q not in A['partners']: A['partners'].append(q)
            for q in B.get('betrothed_to', []):
                o = people[q]; o['betrothed_to'] = dd(A['id'] if x == B['id'] else x for x in o.get('betrothed_to', []))
                if q not in A.setdefault('betrothed_to', []): A['betrothed_to'].append(q)
            if A['alive'] and B['alive'] and (B['partners'] or B.get('betrothed_to')):
                # the match was made to fit the spouse: take that age and realm as far as her parents allow
                pa = [people[x].get('age') for x in (A.get('father'), A.get('mother')) if x in people and people[x]['alive'] and people[x].get('age')]
                cap = (min(pa) - 18) if pa else 10 ** 6
                A['age'] = max(A.get('age') or 0, min(B.get('age') or 0, cap))
                A['realm'] = max(A['realm'], B['realm'])
            for c in B['children']:
                ch = people[c]
                for k in ('father', 'mother'):
                    if ch.get(k) == B['id']: ch[k] = A['id']
                if c not in A['children']: A['children'].append(c)
            bf, af = byid.get(B['family']), byid.get(A['family'])
            for f in (bf, af):
                if f is None: continue
                for k in ('head_partner', 'heir_partner'):
                    if f.get(k) == B['id']: f[k] = A['id']
            if B['partners'] and bf is not None and B['family'] != A['family'] and A['alive']:
                # married into B's house: she lives there, and her own house lists her among its kin elsewhere
                if af is not None and A['id'] in af['household']:
                    af['household'].remove(A['id'])
                    back = next((people[q] for q in af['elsewhere'] if not people[q].get('married_out') and people[q]['alive']), None)
                    if back is not None:   # a cousin comes home to keep the household at its size
                        af['elsewhere'].remove(back['id']); af['household'].append(back['id']); back['seat'] = af['id']
                if B['id'] in bf['household']: bf['household'][bf['household'].index(B['id'])] = A['id']
                if af is not None and A['id'] not in af['elsewhere']: af['elsewhere'].append(A['id'])
                A['family'], A['seat'], A['married_out'] = B['family'], B['seat'], True
                A['role'] = 'partner' if A['role'] == 'kin' else A['role']
            else:
                for f in (bf,):
                    if f is not None and B['id'] in f['household']:   # only betrothed: she stays at home, her place is someone else's
                        f['household'].remove(B['id'])
                    if f is not None and B['id'] in f.get('elsewhere', []): f['elsewhere'].remove(B['id'])
            for k in ('father', 'mother'):
                par = people.get(B.get(k) or '')
                if par is not None:
                    par['children'] = [x for x in par['children'] if x != B['id']]
                    if not A.get(k): A[k] = par['id']; par['children'].append(A['id'])
            for f in fams:   # every family record that names B now names A
                for k in ('line', 'household', 'elsewhere'):
                    if B['id'] in f.get(k, []): f[k] = list(dict.fromkeys(A['id'] if x == B['id'] else x for x in f[k]))
                for k in ('founder', 'head', 'heir', 'steward', 'head_partner', 'heir_partner'):
                    if f.get(k) == B['id']: f[k] = A['id']
            if B['role'] == 'past_head' and A['role'] != 'past_head': A['role'], A['led'] = 'past_head', A.get('led') or B.get('led')
            A['fixed'] = True
            A['note'] = A.get('note') or B.get('note')
            A['relation_text'] = A.get('relation_text') or B.get('relation_text')
            del people[B['id']]
    for p in list(people.values()):
        x = byid.get(p.get('born_into'))
        if x is None or x['id'] == p['family'] or p.get('father') or p.get('mother') or not p['alive'] or x['kind'] != 'house': continue
        if p['role'] != 'partner' or (byid.get(p['family']) or {}).get('parent') == x['id']: continue
        h = people.get(x.get('head'))
        if h is not None and h['alive'] and (h.get('age') or 0) >= (p.get('age') or 0) + 18:
            p['mother' if h['female'] else 'father'] = h['id']; h['children'].append(p['id'])
            for q in h['partners']:
                o = people[q]
                if o['alive'] and p['father' if not o['female'] else 'mother'] is None:
                    p['mother' if o['female'] else 'father'] = o['id']; o['children'].append(p['id'])
            if p['partners'] and p['id'] not in x['elsewhere']: x['elsewhere'].append(p['id'])
            if p['partners']: p['married_out'] = True
            elif p.get('betrothed_to'):   # only betrothed: she lives at home until the wedding, and a cousin moves out to make room
                out = next((people[q] for q in reversed(x['household']) if people[q]['role'] == 'kin' and not people[q].get('fixed')), None)
                if out is not None:
                    x['household'].remove(out['id']); x['elsewhere'].append(out['id']); out['seat'] = None
                    old_f = byid.get(p['family'])
                    if old_f is not None and p['id'] in old_f.get('elsewhere', []): old_f['elsewhere'].remove(p['id'])
                    p['family'], p['seat'], p['role'] = x['id'], x['id'], 'kin'
                    x['household'].append(p['id'])
    # a child with one parent on record whose parent had exactly one partner: that partner is the other parent
    for c in people.values():
        for k, other in (('father', 'mother'), ('mother', 'father')):
            par = people.get(c.get(k) or '')
            if par is None or c.get(other): continue
            pts = [people[q] for q in par['partners'] if q in people]
            if len(pts) == 1 and pts[0]['female'] == (other == 'mother'):
                c[other] = pts[0]['id']
                if c['id'] not in pts[0]['children']: pts[0]['children'].append(c['id'])


def settle_ages(people):
    """A last pass: every living child at least 18 years younger than each living parent (the child is made younger)."""
    for _ in range(4):
        moved = 0
        for p in people.values():
            if not p['alive'] or not p.get('age'): continue
            for k in ('father', 'mother'):
                q = people.get(p.get(k) or '')
                if q and q['alive'] and q.get('age') and q['age'] < p['age'] + 18:
                    p['age'] = max(3, q['age'] - 18 - (zlib.crc32(p['id'].encode()) % 7)); moved += 1
        if not moved: break


def fit_realms(people):
    """After settle_ages: anyone living who is younger than their realm allows drops to the highest realm their age fits."""
    for p in people.values():
        if not p['alive'] or p.get('age') is None or p['role'] == 'head': continue
        while p['realm'] > 0 and p['age'] < MIN_AGE[p['realm']]: p['realm'] -= 1
        p['realm_name'] = REALM[p['realm']]


def lore_seated(people, h, s):
    """The tree person a roster_seed entry names: fixed, of that house, by name."""
    c = [p for p in people.values() if p['fixed'] and p['name'] == s.get('name') and p['id'].split(':')[0] == h['id']]
    return c[0] if len(c) == 1 else None


def lore_realms(people):
    """D-H2, 2.5.1.7 r1: the families data wins for the named officers. Runs after every random draw, so no pid,
    name or link moves. Each roster_seed person takes the data's realm (and sex), clamped to the head's realm, and
    is raised to MIN_AGE of that realm where younger. Returns [(pid, old realm, new realm, old age, new age)]."""
    out = []
    for h in DATA['houses']:
        top = h['head'].get('realm', 7)
        for s in h.get('roster_seed', []):
            p = lore_seated(people, h, s)
            if p is None or s.get('realm') is None: continue
            r0, a0 = p['realm'], p.get('age')
            p['realm'] = max(0, min(7, s['realm'], top))
            p['realm_name'] = REALM[p['realm']]
            if 'female' in s: p['female'] = bool(s['female'])
            if p['alive'] and p.get('age') is not None and p['age'] < MIN_AGE[p['realm']]: p['age'] = MIN_AGE[p['realm']]
            if (r0, a0) != (p['realm'], p.get('age')): out.append((p['id'], r0, p['realm'], a0, p.get('age')))
    return out


def min_age(p, tier):
    """The youngest a living person may be at their realm (r2): the prodigy row, the late bloomer's row, or the tier's."""
    t = max(1, min(6, tier or 1))
    o = p.get('outlier')
    return (PRODIGY_MIN_AGE if o == 'prodigy' else LATE_MIN_AGE[t] if o == 'late' else TIER_MIN_AGE[t])[p['realm']]


def outlier_ages(people, fams):
    """r2 (2.5.1.8): one roll per living person from the pid. Under 0.03 a prodigy is made much younger (down towards the
    prodigy row, Core Formation and up, and never a child); 0.03 to 0.08 a late bloomer is made much older (at least their tier's late row and
    over a third older than they were).
    Lore people (fixed, heads, past heads, anyone with led years or lore) keep their ages. Every move keeps 18 years to each
    living parent and child and stays under 80 % of the realm's life. Runs after every random draw, so no pid, name or link
    moves. Returns [(pid, kind, old age, new age)]."""
    tier = {f['id']: f.get('tier') or 1 for f in fams}
    out = []
    for pid in sorted(people, key=lambda q: (q.split(':')[0], int(''.join(c for c in q.split(':')[1] if c.isdigit()) or 0))):
        p = people[pid]
        if not p['alive'] or p.get('age') is None or p['fixed'] or p['role'] in ('head', 'past_head') or p.get('led') or p.get('lore'): continue
        u = zlib.crc32(('outlier|' + pid).encode()) / 2 ** 32
        if u >= PRODIGY + LATE: continue
        v = zlib.crc32(('outlier-age|' + pid).encode()) / 2 ** 32
        t = max(1, min(6, tier.get(p['family'], 1))); R = p['realm']; a0 = p['age']
        kids = [people[c]['age'] for c in p['children'] if people[c]['alive'] and people[c].get('age') is not None]
        pars = [people[q]['age'] for q in (p.get('father'), p.get('mother')) if q and people[q]['alive'] and people[q].get('age') is not None]
        if u < PRODIGY:
            if R < 3: continue   # below Core Formation a gift does not show in the years
            grown = 18 if (p['partners'] or p['children'] or p['role'] not in ('kin', 'child')) else 16
            lo = max([PRODIGY_MIN_AGE[R], grown] + [k + 18 for k in kids])
            want = PRODIGY_MIN_AGE[R] + int(v * 0.5 * (TIER_MIN_AGE[t][R] - PRODIGY_MIN_AGE[R]))
            a1 = max(lo, want)
            if a1 > a0 - 8: continue   # no room to be much younger
            p['outlier'] = 'prodigy'
        else:
            hi = min([int(LIFE[R] * 0.8)] + [q - 18 for q in pars])
            want = max(int(LATE_MIN_AGE[t][R] * (1 + 0.3 * v)), int(a0 * (1.35 + 0.35 * v)))   # well past their peers
            a1 = min(hi, want)
            if a1 < a0 + 8: continue   # already old for the realm, or no room under a parent
            p['outlier'] = 'late'
        p['age'] = a1
        out.append((pid, p['outlier'], a0, a1))
    return out


WORD_NUM = {'ten': 10, 'twenty': 20, 'thirty': 30, 'forty': 40, 'fifty': 50, 'sixty': 60, 'seventy': 70, 'eighty': 80, 'ninety': 90,
            'a hundred': 100, 'one hundred': 100, 'two hundred': 200, 'three hundred': 300}
NAME = r'([A-Z][a-z]+ [A-Z][a-z]+)'


def lore_patches(people, fams, anchors):
    """Last pass: where the lore's facts say more than the anchors' fields, the tree follows the facts. Draws nothing from the
    generator's random stream, so every other person stays as built."""
    byid = {f['id']: f for f in fams}
    byname = {}
    for p in people.values(): byname.setdefault(p['name'], []).append(p)
    nudge = lambda name, lo, hi: lo + zlib.crc32(name.encode()) % (hi - lo + 1)
    log = []

    def reparent(c):   # father and mother follow the parents' sexes
        pa = [people[x] for x in (c.get('father'), c.get('mother')) if x in people]
        c['father'] = next((q['id'] for q in pa if not q['female']), None)
        c['mother'] = next((q['id'] for q in pa if q['female']), None)

    def move_child(c, new_parents):
        for k in ('father', 'mother'):
            old = people.get(c.get(k) or '')
            if old is not None: old['children'] = [x for x in old['children'] if x != c['id']]
            c[k] = None
        for q in new_parents:
            c['mother' if q['female'] else 'father'] = c.get('mother' if q['female'] else 'father') or q['id']
            if c['id'] not in q['children']: q['children'].append(c['id'])

    def kin_of(fid, name):
        return next((p for p in byname.get(name, []) if p['family'].split('_b')[0] == fid.split('_b')[0]), None)

    for hid, a in anchors.items():
        f = byid.get(hid)
        if f is None: continue
        head = people[f['head']]
        for fact in a.get('facts', []):
            # a hearth house's head, named only in the facts
            m = re.search(r'(?:present |current )?head is ' + NAME + r'(?:,? \(?(?:a )?(male|female|man|woman))?', fact)
            if m and HOUSES[hid]['head'].get('name_generated') and m.group(1).split()[0] == head['surname'] and head['name'] != m.group(1):
                old = head['name']
                head['name'], head['given'] = m.group(1), m.group(1).split(' ', 1)[1]
                if m.group(2):
                    fem = m.group(2) in ('female', 'woman')
                    if fem != head['female']:
                        head['female'] = fem
                        other = next((people[q] for q in head['partners'] if q in people and people[q]['female'] != fem), None)
                        for c in head['children']:
                            ch = people[c]; reparent(ch)
                            if other is not None and not ch.get('mother' if other['female'] else 'father'):
                                ch['mother' if other['female'] else 'father'] = other['id']
                                if c not in other['children']: other['children'].append(c)
                log.append(f'{hid}: head {old} is {head["name"]}')
            # younger or elder brothers and sisters of the head: the person is the last kin named before the phrase
            for m in re.finditer(r"\b(?:the head's|" + head['given'] + r"'s) (younger|elder|older) (brother|sister)", fact):
                seg = fact[:m.start()].split(';')[-1]
                sib = next((k for k in (kin_of(hid, n) for n in reversed(re.findall(NAME, seg))) if k is not None and k is not head), None)
                if sib is None or not sib['alive'] or not head.get('age'): continue
                d = nudge(sib['name'], 3, 10)
                want = head['age'] - d if m.group(1) == 'younger' else head['age'] + d
                if (sib['age'] < head['age']) != (m.group(1) == 'younger'):
                    log.append(f'{hid}: {sib["name"]} {sib["age"]} -> {want} ({m.group(1)} {m.group(2)} of the head)')
                    sib['age'] = max(MIN_AGE[sib['realm']], want)
                    while sib['realm'] < head['realm'] and LIFE[sib['realm']] * 0.9 < sib['age']: sib['realm'] += 1
                    sib['realm_name'] = REALM[sib['realm']]
            # "the steward X is Y's son / daughter"
            for m in re.finditer(NAME + r" is (?:his|her|" + NAME + r"'s) (son|daughter)", fact):
                child = kin_of(hid, m.group(1))
                if child is None: continue
                if m.group(2):
                    cands = [kin_of(hid, m.group(2))]
                else:   # "his" or "her": the last person named before it in the same fact, or the head
                    prior = [kin_of(hid, n) for n in reversed(re.findall(NAME, fact[:m.start()]))]
                    cands = [k for k in prior if k is not None and k is not child][:1] + [head]
                if any(c is not None and (child.get('father') == c['id'] or child.get('mother') == c['id']) for c in cands): continue
                par = cands[0]
                if par is None or par is child: continue
                spouse = [people[q] for q in par['partners'] if q in people]
                if not spouse:   # the other parent, long dead, so nobody has a child alone
                    sur = sorted(COMMON)[zlib.crc32(child['name'].encode()) % len(sorted(COMMON))]
                    pl = POOL_M if par['female'] else POOL_F
                    k = zlib.crc32(par['name'].encode())
                    nm = next(sur + ' ' + pl[(k + i) % 300] for i in range(300) if (sur + ' ' + pl[(k + i) % 300]) not in byname)
                    pre = par['id'].split(':')[0]
                    pid = pre + ':' + str(1 + max(int(q.split(':')[1]) for q in people if q.split(':')[0] == pre))
                    late = {'id': pid, 'name': nm, 'surname': sur, 'given': nm.split(' ', 1)[1], 'female': not par['female'], 'alive': False,
                            'realm': par['realm'], 'realm_name': REALM[par['realm']], 'role': 'partner', 'title': None, 'family': par['family'],
                            'born_into': 'commoner', 'seat': None, 'gen': par.get('gen'), 'father': None, 'mother': None,
                            'partners': [par['id']], 'children': [], 'fixed': False, 'note': 'died before the present day'}
                    people[pid] = late; byname[nm] = [late]; par['partners'].append(pid); spouse = [late]
                move_child(child, [par] + spouse[:1])
                log.append(f'{hid}: {child["name"]} is now the child of {par["name"]}')
        # lore relations: "the heir's young son"
        for p in [q for q in people.values() if q['family'] == hid and (q.get('relation_text') or '')]:
            m = re.search(r"the heir's (young )?(son|daughter)", p['relation_text'])
            if m and f.get('heir') and p.get('father') != f['heir'] and p.get('mother') != f['heir']:
                heir = people[f['heir']]
                move_child(p, [heir] + [people[q] for q in heir['partners'] if q in people][:1])
                if m.group(1): p['age'] = nudge(p['name'], 8, 12); p['realm'] = 0
                log.append(f'{hid}: {p["name"]} is now the heir\'s child')
        # past heads whose notes date their time
        line = [people[q] for q in f['line'][:-1] if q in people and people[q]['role'] == 'past_head' and people[q].get('led')]
        for i, ph in enumerate(line):
            note = ph.get('note') or ''
            m = re.search(r'[Hh]ead (?:about |some |when [^.]*?)?(\d+|' + '|'.join(WORD_NUM) + r') years ago', note)
            if not m: continue
            yr = int(m.group(1)) if m.group(1).isdigit() else WORD_NUM[m.group(1)]
            lo, hi = ph['led'][1], ph['led'][0]
            if lo < yr < hi: continue
            ph['led'] = [max(hi, yr + 6), min(lo, yr - 6)]
            if i > 0: line[i - 1]['led'][1] = ph['led'][0]
            if i + 1 < len(line): line[i + 1]['led'][0] = ph['led'][1]
            for j in range(i - 1, -1, -1):   # keep every earlier reign at least six years long
                if line[j]['led'][0] - line[j]['led'][1] < 6: line[j]['led'][0] = line[j]['led'][1] + 6
                if j > 0: line[j - 1]['led'][1] = line[j]['led'][0]
            for j in range(i + 1, len(line)):
                if line[j]['led'][0] - line[j]['led'][1] < 6: line[j]['led'][1] = line[j]['led'][0] - 6
                if j + 1 < len(line): line[j + 1]['led'][0] = line[j]['led'][1]
            log.append(f'{hid}: {ph["name"]} led {ph["led"][0]} to {ph["led"][1]} years ago (note: {yr})')
    # office holders and stewards are alive: the facts speak of them at work
    for f in fams:
        for p in [q for q in people.values() if q['family'] == f['id'] and q['role'] in ('office', 'steward') and not q['alive']]:
            p['alive'] = True
            realm = p['realm']
            need = 20 + max((people[x].get('age') or 0) for x in p['children']) if p['children'] else 0
            hd = people.get(f.get('head') or '')
            if hd is not None and hd.get('age') and p.get('gen') is not None and hd.get('gen') is not None and p['gen'] < hd['gen']:
                need = max(need, hd['age'] + 18 * (hd['gen'] - p['gen']) - 6)   # an aunt or uncle of the head is older than the head
            while realm < 7 and LIFE[realm] * 0.85 < max(need, 60): realm += 1
            p['realm'], p['realm_name'] = realm, REALM[realm]
            p['age'] = max(need, min(int(LIFE[realm] * 0.6), need + 25) if need else int(LIFE[realm] * 0.6))
            p['seat'] = f['id']
            out = next((people[q] for q in reversed(f['household']) if people[q]['role'] == 'kin' and not people[q].get('fixed') and not people[q].get('lore')), None)
            if out is not None:
                f['household'].remove(out['id']); f.setdefault('elsewhere', []).append(out['id']); out['seat'] = None
            f['household'].append(p['id'])
            log.append(f'{f["id"]}: {p["name"]} is alive (age {p["age"]}, {p["realm_name"]})')
    return log


def validate(fams, people):
    errs, warns = [], []
    for f in fams:
        if len(f['household']) != f['members_target']: errs.append(f"{f['id']}: household {len(f['household'])} != {f['members_target']}")
        for q in f['household']:
            p = people[q]
            if not p['alive']: errs.append(f"{f['id']}: {p['name']} is dead but in the household")
    names = Counter(p['name'] for p in people.values())
    for nm, c in names.items():
        if c > 1: warns.append(f"name used {c} times: {nm}")
    tier = {f['id']: f.get('tier') or 1 for f in fams}
    for p in people.values():
        if p['given'].lower() == p['surname'].lower(): errs.append(f"{p['name']}: given name is the surname")
        if p['alive'] and p.get('age') is not None and p['age'] < min_age(p, tier.get(p['family'], 1)):
            errs.append(f"{p['id']}: age {p['age']} under {min_age(p, tier.get(p['family'], 1))} for {p['realm_name']} (tier {tier.get(p['family'])}, {p.get('outlier') or 'ordinary'})")
        if p['alive'] and p.get('age') and p['age'] > LIFE[p['realm']] * 0.95: warns.append(f"{p['name']}: age {p['age']} near the end of {p['realm_name']} ({LIFE[p['realm']]})")
        for k in ('father', 'mother'):
            q = p.get(k)
            if q and people[q]['alive'] and p['alive'] and people[q].get('age') and p.get('age') and people[q]['age'] < p['age'] + 14:
                warns.append(f"{p['name']}: parent {people[q]['name']} only {people[q]['age'] - p['age']} years older")
    for h in DATA['houses']:
        for s in h.get('roster_seed', []):
            if s.get('name') and not any(p['name'] == s['name'] and p['fixed'] for p in people.values()):
                errs.append(f"{h['id']}: fixed {s['role']} {s['name']} missing")
            p = lore_seated(people, h, s) if s.get('name') else None
            if p is not None and s.get('realm') is not None:
                # D-H2: the data's realm (clamped to the head's), its minimum age, and 18 years to each living parent and child
                if p['realm'] != max(0, min(7, s['realm'], h['head'].get('realm', 7))): errs.append(f"{p['id']}: realm {p['realm']} is not the data's {s['realm']}")
                if 'female' in s and p['female'] != bool(s['female']): errs.append(f"{p['id']}: sex is not the data's")
                for q in [people.get(p.get('father') or ''), people.get(p.get('mother') or '')]:
                    if q and q['alive'] and p['alive'] and q.get('age') is not None and p.get('age') is not None and q['age'] < p['age'] + 18:
                        errs.append(f"{p['id']}: parent {q['id']} only {q['age'] - p['age']} years older")
                for c in p['children']:
                    q = people[c]
                    if q['alive'] and p['alive'] and q.get('age') is not None and p.get('age') is not None and p['age'] < q['age'] + 18:
                        errs.append(f"{p['id']}: child {q['id']} only {p['age'] - q['age']} years younger")
    for b in DATA['branches']:
        for k in ('head', 'heir'):
            s = b.get(k)
            if s and not any(p['name'] == s['name'] for p in people.values()): errs.append(f"{b['id']}: {k} {s['name']} missing")
    return errs, warns


def main():
    raw = json.load(open(sys.argv[1]))
    if isinstance(raw, dict): raw = raw.get('houses', [])
    anchors = {a['house']: a for a in raw}
    out = sys.argv[2]
    people, taken, fams = {}, set(), []
    # reserve every fixed name so generated people never take one
    for h in DATA['houses']:
        taken.add(h['head']['name'])
        for s in h.get('roster_seed', []):
            if s.get('name'): taken.add(s['name'])
    for b in DATA['branches']:
        for k in ('head', 'heir'):
            if b.get(k): taken.add(b[k]['name'])
    for a in anchors.values():
        for o in a.get('named_others', []): taken.add(o['name'])
        hd = a.get('head') or {}
        if hd.get('partner_name'): taken.add(hd['partner_name'])
        hr = a.get('heir') or {}
        if hr.get('partner_name'): taken.add(hr['partner_name'])
        for o in a.get('offices', []) + a.get('past_heads', []) + [a.get('founder') or {}]:
            if o.get('name'): taken.add(o['name'])
        for ba in a.get('branches', []):
            for k in ('founder_name', 'head_partner_name', 'heir_partner_name'):
                if ba.get(k): taken.add(ba[k])
    # fixed names are added back as each person is made
    reserved = set(taken)
    taken.clear()
    for h in DATA['houses']:
        a = anchors.get(h['id'], {})
        g_taken = taken
        # a name reserved for this house is free for its own fixed people: Gen.person adds it, Gen.name skips anything reserved
        taken |= {n for n in reserved}
        fams += build_house(h, a, people, taken)
    fams += nameless_examples(people, taken)
    # vassals and patrons
    byid = {f['id']: f for f in fams}
    for c in DATA['clients']:
        if c['patron'] in byid: byid[c['patron']].setdefault('vassals', []).append({'house': c['client'], 'kind': c['kind'], 'text': c['text']})
        if c['client'] in byid: byid[c['client']]['patron'] = {'house': c['patron'], 'kind': c['kind'], 'text': c['text']}
    for t in DATA['house_ties']:
        for x, y in ((t['a'], t['b']), (t['b'], t['a'])):
            if x in byid: byid[x].setdefault('ties', []).append({'house': y, 'kind': t['kind'], 'text': t['text']})
    join_houses(people, fams)
    rename_namesakes(people)
    settle_ages(people)
    fit_realms(people)
    for line in lore_patches(people, fams, anchors): print('patch:', line)
    settle_ages(people)
    fit_realms(people)
    # D-H2 (r1): after the last random draw and the last age and realm pass, so no pid, name or link moves
    for pid, r0, r1, a0, a1 in lore_realms(people): print(f'lore_realms: {pid} realm {r0} -> {r1}, age {a0} -> {a1}')
    # r2 (2.5.1.8): outliers by chance, after r1, so again no pid, name or link moves
    for pid, kind, a0, a1 in outlier_ages(people, fams): print(f'outlier: {pid} {kind} age {a0} -> {a1}')
    errs, warns = validate(fams, people)
    for p in people.values():
        p['full'] = p['role'] in ('head', 'heir', 'partner', 'past_head', 'branch_founder') and (p['role'] != 'partner' or any(
            people[q]['role'] in ('head', 'heir') for q in p['partners'] + p.get('betrothed_to', [])))
    meta = {'generated': '2026-11-29', 'revision': 'r2 (outliers by chance and minimum ages by tier, 2.5.1.8)', 'families': len(fams), 'people': len(people), 'living': sum(1 for p in people.values() if p['alive']),
            'errors': errs, 'warnings': warns[:200], 'warning_count': len(warns),
            'rules': 'see tools/derive/family_trees.py (all †)'}
    json.dump({'meta': meta, 'families': fams, 'people': people}, open(out, 'w'), ensure_ascii=False, indent=0)
    print(json.dumps({k: v for k, v in meta.items() if k not in ('warnings',)}, indent=1)[:3000])
    print('warnings', len(warns)); print('\n'.join(warns[:25]))


if __name__ == '__main__':
    main()
