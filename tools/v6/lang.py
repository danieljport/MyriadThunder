"""Language skeleton for v6. GB spelling is the source; the US file is derived with a word map. No em dashes and no en dashes anywhere.
Key shape: myriadthunder.<system>.<id>[.<part>]. Names come from the contents file; ids the contents file does not name are left to the Opus thread."""
import re
from .ids import *

SECT_DATA = {
    # id: (name, han, kind, element, path, signature method, signature ability, treasure, mechanic name, mechanic text, rival id, entry)
    'thunder': ('Azure Thunder Peak', '雷', 'open', 'Lightning, Yang', 'Qi', 'Nine Heavens Thunder Scripture', "Heaven's Judgement Bolt", 'Thunder-Calling Banner', 'Storm Charge', 'Every 10 kills store a free Thunder Wrath.', 'frost', 'Open to anyone.'),
    'furnace': ('Crimson Furnace Valley', '丹', 'open', 'Fire, Yang', 'Qi and alchemy', 'Furnace Heart Method', 'Pill Flame Burst', 'Nine-Dragon Furnace', 'Pill Fire', 'Hold 2 more pills of each kind, and every 5th brew comes out one grade finer.', 'poison', 'Open to anyone.'),
    'sword': ('Myriad Sword Pavilion', '劍', 'open', 'Metal, Yang', 'Both paths', 'Myriad Swords Return', 'Ten Thousand Swords Rain', 'Sword Embryo', 'Sword Intent', 'Stacks with each hit, then releases as a sword rain.', 'bloodmoon', 'Open to anyone.'),
    'frost': ('Profound Frost Palace', '寒', 'open', 'Ice, Yin', 'Qi', 'Frozen Heart Sutra', 'Glacial Prison', 'Frost Jade Bed', 'Still Mind', 'Immune to qi deviation, and time away counts at 40% instead of 25%.', 'thunder', 'Open to anyone.'),
    'verdant': ('Verdant Spring Sect', '青', 'open', 'Wood, Balanced', 'Qi', 'Evergreen Breath', 'Spring Rebirth Bloom', 'Eternal Spring Seed', 'Spirit Garden', 'Plant herbs that grow while you play and while you are away.', 'soul', 'Open to anyone.'),
    'ironmountain': ('Iron Mountain Fist Hall', '拳', 'open', 'Earth, Yin', 'Martial', 'Mountain-Bearing Fist', 'Collapsing Mountain Fist', 'Mountain Gauntlets', 'Body Trials', 'Timed fights that raise physique purity.', 'wind', 'Open to anyone.'),
    'bloodmoon': ('Blood Moon Cult', '血', 'unorthodox', 'Water, Yin', 'Both paths', 'Blood Refining Art', 'Crimson Moon Harvest', 'Blood Lotus', 'Blood Debt', 'Each kill adds 0.01% attack permanently, up to +50%.', 'sword', 'Defeat 300 beasts above your realm.'),
    'poison': ('Ten-Thousand Poison Valley', '毒', 'unorthodox', 'Wood, Yin', 'Qi and alchemy', 'Myriad Venom Canon', 'Hundred Poison Mist', 'Gu Mother Worm', 'Poison', 'A sixth status effect that ignores defence.', 'furnace', 'Reach alchemy level 8.'),
    'soul': ('Soul-Reaping Hall', '魂', 'unorthodox', 'Metal, Yin', 'Qi', 'Soul-Severing Scripture', "Soul Reaper's Toll", 'Soul Bell', 'Soul Strikes', 'Deal 10% of damage straight to health, ignoring shields.', 'verdant', 'Hold a Taiji balance of -60 or lower.'),
    'wind': ('Wandering Wind Brotherhood', '風', 'unorthodox', 'Wind, Balanced', 'Both paths', 'Free Wind Steps', 'Thousand Mile Gust', 'Wind-Walking Boots', 'Roam', 'Twice as many encounters, but no sect home and so no sect tasks.', 'ironmountain', 'Belong to no sect for 2 hours of play.'),
    'vajra': ('Vajra Body Monastery', '剛', 'hidden', 'Earth, Yang', 'Martial', 'Indestructible Vajra Sutra', 'Vajra Subduing Palm', 'Vajra Prayer Beads', 'Unbroken', 'Survive the first lethal blow of each fight. This stacks with Seated Liberation.', None, 'Reveals itself at Five Energies Converging at the Origin, on the martial path.'),
    'cauldron': ('Heavenly Cauldron Pavilion', '鼎', 'hidden', 'Fire, Balanced', 'Alchemy', 'Heaven and Earth Furnace Art', 'Cauldron Suppression', 'Heavenly Cauldron', 'Pill Refinement', 'Combine 3 pills into one of the next grade.', None, 'Reveals itself at Core Formation with alchemy level 12.'),
    'bagua': ('Eight Trigrams Hall', '卦', 'hidden', 'Taiji', 'Qi', 'Eight Trigrams Mind Method', 'Bagua Formation', 'Bagua Mirror', 'Divination', 'See the next encounter and choose to keep or skip it.', None, 'Reveals itself at Nascent Soul.'),
    'evergreen': ('Evergreen Immortal Valley', '壽', 'hidden', 'Wood, Yin', 'Qi', 'Long Life Scripture', 'Withering Spring', 'Peach of Ten Thousand Years', 'Long Life', '+25% lifespan, and once per life, refuse death for 50 years.', None, 'Reveals itself at Heavenly Being.'),
    'starpalace': ('Primordial Star Palace', '星', 'hidden', 'Metal, Yang', 'Qi', 'Star-Swallowing Canon', 'Falling Star Seal', 'Star Map', 'Starfall', 'An extra ability slot that copies your strongest ability at half power.', None, 'Reveals itself at Four Axis.'),
    'taijisword': ('Taiji Sword Palace', '太極', 'hidden', 'Taiji', 'Both paths', 'Taiji Sword Art', 'Yin-Yang Sword Circle', 'Yin-Yang Sword Pair', 'Reversal', 'Turns 20% of damage taken back on the attacker.', None, 'Reveals itself at Nascent Soul, after holding the Taiji balance for 3 hours.'),
    'phoenix': ('Phoenix Nirvana Sect', '凰', 'hidden', 'Fire, Yang', 'Both paths', 'Nirvana Fire Scripture', 'Phoenix Ascends', 'Phoenix Feather', 'Rebirth Flame', 'Once per life, death in battle or by age restores you to full.', None, 'Reveals itself at Core Formation, with a Fire-only root or the Nine Yang Body.'),
    'dragon': ('Abyssal Dragon Palace', '龍', 'hidden', 'Water, Yang', 'Martial', 'Dragon Elephant Prajna', 'Dragon Elephant Stomp', 'Dragon Pearl', 'Dragon Blood', 'Physique purity +1, and every martial perk 10% stronger.', None, 'Reveals itself at Shattering Heavens Beyond the Path on the martial path, or by defeating a dragon master.'),
}

ELEMENT_DATA = {
    # id: (name, han, trigram, role, status, rule name, rule text)
    'metal': ('Metal', '金', 'Qian, Heaven', 'Precision, armour break', 'Sunder', 'Edge', 'Every 5th hit is a guaranteed critical.'),
    'wood': ('Wood', '木', 'Zhen, Thunder (shared)', 'Growth, sustain', 'Entangle', 'Growth', '+2% damage per 5 s in a fight, up to +40%.'),
    'water': ('Water', '水', 'Kan, Water', 'Control, counter', 'Chill', 'Tide', 'Stores 20% of damage taken and releases it on your next skill.'),
    'fire': ('Fire', '火', 'Li, Fire', 'Burst, damage over time', 'Burn', 'Overheat', 'Spend 10% health for +50% damage for 6 s.'),
    'earth': ('Earth', '土', 'Kun, Earth and Gen, Mountain', 'Defence, weight', 'Stagger', 'Bulwark', '15% of defence is added to attack.'),
    'lightning': ('Lightning', '雷', 'Zhen, Thunder', 'Speed, chain', 'Paralyse', 'Tribulation affinity', '-10% tribulation damage.'),
    'wind': ('Wind', '風', 'Xun, Wind', 'Evasion, many hits', 'Gale', 'Slipstream', 'Each dodge adds 5% speed for 5 s.'),
    'ice': ('Ice', '冰', 'Dui, Lake', 'Freeze, shatter', 'Frost', 'Shatter', 'A frozen target takes +60% from the next hit.'),
}

STATUS_DATA = {
    'sunder': ('Sunder', '-4% defence per stack, up to 10 stacks.'), 'entangle': ('Entangle', 'Attack speed -20%.'), 'chill': ('Chill', 'Attack speed -15%.'),
    'burn': ('Burn', '4% of attack per second, stacking up to 5 times.'), 'stagger': ('Stagger', "Interrupts the enemy's next skill."),
    'paralyse': ('Paralyse', '15% chance of a 1 second stun.'), 'gale': ('Gale', 'Hits strike twice at half power.'),
    'frost': ('Frost', 'Frozen for 2 seconds at 5 stacks.'), 'poison': ('Poison', 'Ignores defence.'),
    'yin_extreme': ('Extreme Yin', '+25% defence, life drain of 3% of damage. Yang methods cost double.'),
    'yang_extreme': ('Extreme Yang', '+25% attack, Burn on every hit. Yin methods cost double.'),
    'qi_deviation': ('Qi Deviation', 'A 10 minute injury that halves cultivation.'),
}

PHYSIQUE_DATA = {
    'ordinary': ('Ordinary Body', '凡體', '+10% to all experience, +1 reroll at creation', 'None'),
    'ironbone': ('Iron Bone Body', '鐵骨', '+20% health, +15% martial experience', '-5% cultivation'),
    'spiritsensing': ('Spirit-Sensing Body', '靈感', '+10% insight, and wisps last twice as long', '-10% health'),
    'herbkin': ('Herb-Kin Body', '藥體', '+10% alchemy success, and pills are 10% stronger', '-10% attack'),
    'goldenbone': ('Golden Bone Body', '金骨', 'Metal: +20% critical damage, Sunder stacks to 12', '-5% health'),
    'woodspirit': ('Wood Spirit Body', '木靈', 'Wood: +1% health regeneration per second, Growth caps at +55%', '-5% attack speed'),
    'profoundwater': ('Profound Water Body', '玄水', 'Water: Tide stores 30%, +10% insight', '-5% attack'),
    'firespirit': ('Fire Spirit Body', '火靈', 'Fire: Burn stacks to 6, +5% alchemy success', '-5% defence'),
    'greatearth': ('Great Earth Body', '厚土', 'Earth: +15% defence, Bulwark adds 20% of defence', '-5% speed'),
    'thunderspirit': ('Thunder Spirit Body', '雷靈', 'Lightning: Paralyse chance 20%, +5% attack speed', '-5% health'),
    'windspirit': ('Wind Spirit Body', '風靈', 'Wind: +6% dodge, Slipstream lasts 8 s', '-8% defence'),
    'icesoul': ('Ice Soul Body', '冰魄', 'Ice: Frost freezes at 4 stacks, Shatter +80%', '-5% attack speed'),
    'nineyang': ('Nine Yang Body', '九陽', '+30% attack, Burn on every hit', 'Balance cannot fall below +40, and Yin methods are refused'),
    'nineyin': ('Nine Yin Meridians', '九陰', '+30% defence, 5% life drain', 'Balance cannot rise above -40, and Yang methods are refused'),
    'innatesword': ('Innate Sword Body', '劍體', '+40% weapon damage, and sword methods level twice as fast', 'Talisman slot disabled'),
    'thundertempered': ('Thunder-Tempered Body', '雷體', 'Tribulations heal 20% of the damage they deal', '-15% defence against beasts'),
    'asurablood': ('Asura Blood Body', '修羅', 'Berserk: below 50% health, +40% attack and +20% speed', '-20% healing. Taiji drifts 1 toward Yang per kill.'),
    'evergreenlife': ('Evergreen Longevity Body', '長生', '+50% lifespan, and injuries heal twice as fast', '-10% attack'),
    'heavenfavoured': ('Heaven-Favoured Body', '天運', '+25% luck, encounter rewards one grade finer', '10% more tribulation strikes'),
    'severed': ('Severed Meridians', '絕脈', 'Martial experience x2.5, and every martial perk is 50% stronger', 'Cannot gather Qi at all, so the martial path is required'),
    'chaos': ('Primordial Chaos Body', '混沌', 'No Clash between phases, and every phase counts for combos', 'Steps need 30% more Qi before Core Formation'),
    'heavendao': ('Heavenly Dao Body', '道體', 'Balance drifts to Taiji by itself, and Laws cost 30% less', 'No martial realms above Peak Master'),
    'vajrabody': ('Indestructible Vajra Body', '金剛', 'Martial experience x2, and damage taken -30%', 'Cannot form a golden core'),
    'twinpath': ('Twin Path Body', '雙修', 'Both paths cost half', 'Both paths level at 65%'),
}

REGIONS = [('Feet', 'Bubbling Spring', '湧泉'), ('Legs', 'Leg Three Miles', '足三里'), ('Hips', 'Jumping Circle', '環跳'), ('Hands', 'Joining Valley', '合谷'),
           ('Arms', 'Inner Pass', '內關'), ('Shoulders', 'Shoulder Well', '肩井'), ('Abdomen', 'Sea of Qi', '氣海'), ('Back and Spine', 'Gate of Life', '命門'),
           ('Chest', 'Chest Centre', '膻中'), ('Throat and Neck', 'Wind Pool', '風池'), ('Face and Eyes', 'Hall of Impression', '印堂'), ('Crown', 'Hundred Meetings', '百會')]
SEAS = [('Cracked Pool', '裂池'), ('Mortal Spring', '凡泉'), ('Inner Force Lake', '內力湖'), ('Jade Lake', '玉湖'), ('Purple Tide Sea', '紫潮海'), ('Boundless Sea', '無涯海')]
SOULS = [('Hazy Image', '虛影'), ('Martial Soul', '武魂'), ('Iron Soul', '鐵魂'), ('Golden-Body Soul', '金身魂'), ('Element Soul', '元素魂'), ('Dao Soul', '道魂')]
INTENTS = [('sword', 'Sword Intent', '劍意', 'Pierces: +15% armour penetration, and sword abilities cost less.'), ('blade', 'Blade Intent', '刀意', 'Cleaves: strikes hit a second foe for 40%.'),
           ('fist', 'Fist Intent', '拳意', 'Each consecutive hit adds +2% damage, up to +30%.'), ('palm', 'Palm Intent', '掌意', 'Palms push internal force: 10% of damage ignores defence.'),
           ('spear', 'Spear Intent', '槍意', 'The first hit of each fight deals triple damage.'), ('body', 'Body Intent', '體意', '+20% health, and 10% of damage taken is reflected.'),
           ('taiji', 'Taiji Intent', '太極意', 'Requires the Taiji state. Every 4th incoming hit is redirected back at the attacker.')]
ENCOUNTERS = [('sealed_cave_abode', 'Sealed Cave Abode', 'A hidden method or treasure.'), ('dying_elder', "A Dying Elder's Legacy", 'A method passed to you.'),
              ('jade_slip', 'Jade Slip in a Beast Den', 'An ability scroll.'), ('inheritance_trial', 'Inheritance Trial', 'A test that grants a high-grade method.'),
              ('heaven_defying', 'Heaven-Defying Encounter', 'A reward for wins above your realm.'), ('sect_war', 'Sect War', 'Battles against rival disciples, paying merit.'),
              ('body_trial', 'Body Trial', 'Timed fights at the Iron Mountain Fist Hall that raise purity.')]
GRADE_DATA = [('Mortal', '凡'), ('Yellow', '黃'), ('Mystic', '玄'), ('Earth', '地'), ('Heaven', '天')]
STARTERS = {'m_metal': ('Iron Edge Breathing', '鐵刃息'), 'm_wood': ('Green Sprout Breathing', '青芽息'), 'm_water': ('Still Pool Breathing', '靜水息'),
            'm_fire': ('Ember Heart Breathing', '燼心息'), 'm_earth': ('Grounded Root Breathing', '厚土息'), 'm_lightning': ('Spark Pulse Breathing', '雷脈息'),
            'm_wind': ('Drifting Leaf Breathing', '飄葉息'), 'm_ice': ('Frost Breath Method', '霜息法'), 'm_mortal_body': ('Mortal Body Tempering', '凡體鍛')}
CANONS = {'c0': 'Plain Breathing Method', 'y_earth': 'Stone-Root Breathing Canon', 'y_heaven': 'Starlight Gazing Canon', 'canon_m_earth': 'Mountain-Bearing Canon',
          'm_heaven': 'Cloud-Reading Canon', 'e_earth': 'Earth Axis Heart Canon', 'e_heaven': 'Heaven-Gazing Heart Canon', 'h_earth': 'Four-Pillar Foundation Canon',
          'h_heaven': 'Myriad Stars Canon', 'i_earth': 'Vestige of the Immortals Canon', 'i_heaven': 'Primordial Thunder Canon'}
V5_ABILITIES = {'palm': 'Palm Strike', 'art': 'Element Art', 'bell': 'Golden Bell', 'wrath': 'Thunder Wrath'}
COMBO_NAMES = {'wildfire': ('Wildfire', 'Wood into Fire'), 'magma': ('Magma Seal', 'Fire into Earth'), 'ironmountain': ('Iron Mountain', 'Earth into Metal'),
               'mercury': ('Mercury Tide', 'Metal into Water'), 'springrain': ('Spring Rain', 'Water into Wood')}


def build():
    L = {}
    # ---- creative tabs, keys
    L.update({'itemGroup.myriadthunder.scrolls': 'Myriad Thunder: Scrolls and Methods', 'itemGroup.myriadthunder.treasures': 'Myriad Thunder: Sect Treasures',
              'itemGroup.myriadthunder.banners': 'Myriad Thunder: Sect Banners', 'block.myriadthunder.festival_lantern': 'Festival lantern', 'block.myriadthunder.festival_banner': 'Festival banner', 'itemGroup.myriadthunder.stations': 'Myriad Thunder: Stations'})
    for i in range(1, 7): L[f'key.myriadthunder.ability_{i}'] = f'Ability {i}'
    # ---- items and blocks
    L.update({'item.myriadthunder.blood_essence_pill': 'Blood Essence Pill', 'item.myriadthunder.bloodline_awakening_pill': 'Bloodline Awakening Pill',
              'item.myriadthunder.body_tempering_pill': 'Body Tempering Pill', 'item.myriadthunder.ability_scroll': 'Ability Scroll', 'item.myriadthunder.method_scroll': 'Method Scroll',
              'item.myriadthunder.method_fragment': 'Method Fragment', 'item.myriadthunder.sect_talisman': 'Sect Talisman',
              'block.myriadthunder.pressure_dummy': 'Pressure Point Dummy', 'block.myriadthunder.body_trial_pillar': 'Body Trial Pillar',
              'block.myriadthunder.treasure_pedestal': 'Treasure Pedestal', 'block.myriadthunder.auction_block': 'Auction Block'})
    for s in SECTS:
        d = SECT_DATA[s]
        L[f'item.myriadthunder.sect_treasure_{s}'] = d[7]
        L[f'block.myriadthunder.sect_banner_{s}'] = d[0] + ' Banner'
        base = f'myriadthunder.sect.{s}'
        L[base] = d[0]; L[base + '.han'] = d[1]; L[base + '.kind'] = d[2].capitalize(); L[base + '.element'] = d[3]; L[base + '.path'] = d[4]
        L[base + '.method'] = d[5]; L[base + '.ability'] = d[6]; L[base + '.treasure'] = d[7]; L[base + '.mechanic'] = d[8]; L[base + '.mechanic_text'] = d[9]
        L[base + '.entry'] = d[11]
        if d[10]: L[base + '.rival'] = SECT_DATA[d[10]][0]
        L[f'myriadthunder.method.sig_{s}'] = d[5]
        L[f'myriadthunder.ability.sigabil_{s}'] = d[6]
    L['myriadthunder.sect.tigercrane'] = 'Tiger-Crane Dojo'; L['myriadthunder.sect.tigercrane.han'] = '虎'; L['myriadthunder.sect.tigercrane.kind'] = 'Legacy'
    for k, v in (('open', 'Open'), ('unorthodox', 'Unorthodox'), ('hidden', 'Hidden'), ('legacy', 'Legacy')): L[f'myriadthunder.sect.kind.{k}'] = v
    # ---- elements, statuses, combos, taiji
    for e, d in ELEMENT_DATA.items():
        b = f'myriadthunder.element.{e}'
        L[b] = d[0]; L[b + '.han'] = d[1]; L[b + '.trigram'] = d[2]; L[b + '.role'] = d[3]; L[b + '.status'] = d[4]; L[b + '.rule'] = d[5]; L[b + '.rule_text'] = d[6]
    L['myriadthunder.element.taiji'] = 'Taiji'; L['myriadthunder.element.taiji.han'] = '太極'
    for sid, (name, desc) in STATUS_DATA.items(): L[f'myriadthunder.status.{sid}'] = name; L[f'myriadthunder.status.{sid}.desc'] = desc
    for cid, (name, seq) in COMBO_NAMES.items(): L[f'myriadthunder.combo.{cid}'] = name; L[f'myriadthunder.combo.{cid}.sequence'] = seq; L[f'myriadthunder.combo.{cid}.desc'] = seq + ': +40% damage and both status effects.'
    for k, v in (('extreme_yin', 'Extreme Yin'), ('yin_leaning', 'Yin-Leaning'), ('balanced', 'Taiji'), ('yang_leaning', 'Yang-Leaning'), ('extreme_yang', 'Extreme Yang')): L[f'myriadthunder.taiji.{k}'] = v
    # ---- grades, rarities, paths
    for i, (n, han) in enumerate(GRADE_DATA): L[f'myriadthunder.grade.{GRADES[i]}'] = n; L[f'myriadthunder.grade.{GRADES[i]}.han'] = han
    for i, r in enumerate(RARITIES): L[f'myriadthunder.talisman.{r}'] = r.capitalize()
    for k, v in (('common', 'Common'), ('uncommon', 'Uncommon'), ('rare', 'Rare'), ('legendary', 'Legendary')): L[f'myriadthunder.rarity.{k}'] = v
    for k, v in (('cultivator', 'Cultivator'), ('martial', 'Martial Artist'), ('dual', 'Dual')): L[f'myriadthunder.path.{k}'] = v
    # ---- physiques
    for pid in PHYSIQUES:
        n, han, eff, dr = PHYSIQUE_DATA[pid]
        b = f'myriadthunder.physique.{pid}'
        L[b] = n; L[b + '.han'] = han; L[b + '.effect'] = eff; L[b + '.drawback'] = dr
    L['myriadthunder.physique.unknown'] = 'Unknown body'
    L['myriadthunder.physique.purity'] = 'Purity'
    # ---- the pure martial path
    for i, (reg, pt, han) in enumerate(REGIONS, 1):
        L[f'myriadthunder.pressure.region.{i}'] = reg; L[f'myriadthunder.pressure.point.{i}'] = pt; L[f'myriadthunder.pressure.point.{i}.han'] = han
    L['myriadthunder.pressure.unity'] = 'Hundred Points Unity'; L['myriadthunder.pressure.unity.han'] = '百穴歸一'
    for i, (n, han) in enumerate(SEAS, 1): L[f'myriadthunder.sea.{i}'] = n; L[f'myriadthunder.sea.{i}.han'] = han
    for i, (n, han) in enumerate(SOULS, 1): L[f'myriadthunder.soul.{i}'] = n; L[f'myriadthunder.soul.{i}.han'] = han
    for iid, n, han, eff in INTENTS: L[f'myriadthunder.intent.{iid}'] = n; L[f'myriadthunder.intent.{iid}.han'] = han; L[f'myriadthunder.intent.{iid}.effect'] = eff
    for eid, n, desc in ENCOUNTERS: L[f'myriadthunder.encounter.{eid}'] = n; L[f'myriadthunder.encounter.{eid}.desc'] = desc
    # ---- methods and abilities the contents file names
    for mid, (n, han) in STARTERS.items(): L[f'myriadthunder.method.{mid}'] = n; L[f'myriadthunder.method.{mid}.han'] = han
    for mid, n in CANONS.items(): L[f'myriadthunder.method.{mid}'] = n
    for aid, n in V5_ABILITIES.items(): L[f'myriadthunder.ability.{aid}'] = n
    L['myriadthunder.method.meth_blazing_sun'] = 'Blazing Sun Scripture'; L['myriadthunder.method.meth_blazing_sun.han'] = '烈陽經'
    # ---- ability kinds
    for k, v in (('strike', 'Strike'), ('area', 'Area'), ('ward', 'Ward'), ('buff', 'Buff'), ('movement', 'Movement'), ('ultimate', 'Ultimate')): L[f'myriadthunder.ability.kind.{k}'] = v
    return L


# ------------------------------------------------------------------ US spelling, derived from the GB source
_US = [('colour', 'color'), ('armour', 'armor'), ('defence', 'defense'), ('centre', 'center'), ('paralyse', 'paralyze'), ('honour', 'honor'), ('favour', 'favor'),
       ('sabre', 'saber'), ('grey', 'gray'), ('practise', 'practice'), ('travelling', 'traveling'), ('judgement', 'judgment'), ('catalogue', 'catalog'),
       ('neighbour', 'neighbor'), ('lustre', 'luster'), ('metre', 'meter'), ('mould', 'mold'), ('ageing', 'aging'), ('storey', 'story'),
       ('vigour', 'vigor'), ('rumour', 'rumor'), ('labour', 'labor'), ('behaviour', 'behavior'), ('flavour', 'flavor'), ('harbour', 'harbor'), ('licence', 'license')]


def to_us(text):
    def rep(word_gb, word_us, s):
        def f(m):
            g = m.group(0)
            if g.isupper() and len(g) > 1: return word_us.upper()
            if g[0].isupper(): return word_us.capitalize()
            return word_us
        return re.sub(r'(?i)' + word_gb, f, s)
    for gb, us in _US: text = rep(gb, us, text)
    return text


def check_dashes(d):
    dashes = (chr(0x2014), chr(0x2013))
    bad = [k for k, v in d.items() if any(x in v or x in k for x in dashes)]
    if bad: raise SystemExit('em or en dash in lang keys: ' + ', '.join(bad[:5]))
