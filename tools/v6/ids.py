"""The id contract of the brief (section 1.8) as data, plus the colour ramps sampled from the concept art by tools/derive/palette.py."""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
PALETTES = json.load(open(os.path.join(HERE, '..', 'derive', 'palettes.json'), encoding='utf-8'))

ELEMENTS = ['metal', 'wood', 'water', 'fire', 'earth', 'lightning', 'wind', 'ice']
KINDS = ['strike', 'area', 'ward', 'buff', 'movement', 'ultimate']
VARIANTS = ['a', 'b', 'c']
STATUSES = ['sunder', 'entangle', 'chill', 'burn', 'stagger', 'paralyse', 'gale', 'frost', 'poison']
STATUS_EL = {'sunder': 'metal', 'entangle': 'wood', 'chill': 'water', 'burn': 'fire', 'stagger': 'earth', 'paralyse': 'lightning', 'gale': 'wind', 'frost': 'ice', 'poison': 'poison'}
# (name, from element, to element), in the order Wood into Fire, Fire into Earth, Earth into Metal, Metal into Water, Water into Wood
COMBOS = [('wildfire', 'wood', 'fire'), ('magma', 'fire', 'earth'), ('ironmountain', 'earth', 'metal'), ('mercury', 'metal', 'water'), ('springrain', 'water', 'wood')]
GRADES = ['mortal', 'yellow', 'mystic', 'earth', 'heaven']
RARITIES = ['common', 'uncommon', 'rare', 'epic', 'legendary']
SECTS = ['thunder', 'furnace', 'sword', 'frost', 'verdant', 'ironmountain', 'bloodmoon', 'poison', 'soul', 'wind',
         'vajra', 'cauldron', 'bagua', 'evergreen', 'starpalace', 'taijisword', 'phoenix', 'dragon']
# art key (library cut names, Appendix A) of each sect
ART_KEY = {s: s for s in SECTS}
ART_KEY.update({'verdant': 'spring', 'ironmountain': 'fist', 'taijisword': 'taiji'})
SECT_EL = {'thunder': 'lightning', 'furnace': 'fire', 'sword': 'metal', 'frost': 'ice', 'verdant': 'wood', 'ironmountain': 'earth',
           'bloodmoon': 'water', 'poison': 'wood', 'soul': 'metal', 'wind': 'wind', 'vajra': 'earth', 'cauldron': 'fire', 'bagua': None,
           'evergreen': 'wood', 'starpalace': 'metal', 'taijisword': None, 'phoenix': 'fire', 'dragon': 'water'}
PHYSIQUES = ['ordinary', 'ironbone', 'spiritsensing', 'herbkin', 'goldenbone', 'woodspirit', 'profoundwater', 'firespirit', 'greatearth',
             'thunderspirit', 'windspirit', 'icesoul', 'nineyang', 'nineyin', 'innatesword', 'thundertempered', 'asurablood',
             'evergreenlife', 'heavenfavoured', 'severed', 'chaos', 'heavendao', 'vajrabody', 'twinpath']


def hx(s): s = s.lstrip('#'); return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16))
def mix(a, b, t): return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))
def shade(c, k): return tuple(max(0, min(255, int(round(c[i] * k)))) for i in range(3))


def ramp(group, fallback=None):
    """Five roles sampled from the references plus an outline: l light, m mid, d between mid and shadow, s shadow, r rim, g glow, o outline."""
    p = PALETTES.get(group) or PALETTES[fallback]
    r = {k: hx(v) for k, v in p['roles'].items()}
    # a coloured shadow, never black: push the outline toward violet
    o = mix(shade(r['shadow'], 0.45), (22, 12, 40), 0.55)
    return {'l': r['light'], 'm': r['mid'], 'd': mix(r['mid'], r['shadow'], 0.5), 's': r['shadow'], 'r': r['rim'], 'g': r['glow'], 'o': o}


def custom(light, mid, shadow, rim=None, glow=None):
    l, m, s = hx(light), hx(mid), hx(shadow)
    r = hx(rim) if rim else mix(l, (255, 255, 255), 0.3)
    g = hx(glow) if glow else mix(m, (255, 255, 255), 0.25)
    return {'l': l, 'm': m, 'd': mix(m, s, 0.5), 's': s, 'r': r, 'g': g, 'o': mix(shade(s, 0.45), (22, 12, 40), 0.55)}


RAMP = {e: ramp(e) for e in ELEMENTS}
# the sampled hues of some neighbours are too close (metal and earth both brown, water and ice both blue): pull them apart
RAMP['metal'] = custom('#fff8d8', '#d2bc72', '#4a4234', '#ffffff', '#ffe9a0')
RAMP['earth'] = custom('#f6d9a0', '#a8703a', '#3a2314', '#f5be7f', '#eaa25b')
RAMP['water'] = custom('#cfeaff', '#3d7bd6', '#0c2a6a', '#a6e4ff', '#55a2f1')
RAMP['ice'] = custom('#f4fdff', '#8fd9ef', '#2c4d7e', '#ffffff', '#bff2ff')
RAMP['wind'] = custom('#d8fff4', '#2fb8a2', '#0b4448', '#b3fdfe', '#6febf1')
# the poison status has no element sheet: sickly green over violet
RAMP['poison'] = custom('#d8f59a', '#7fb83a', '#2c1e5a', '#e6ffb0', '#a4e04e')
RAMP['yin'] = custom('#d6e4ff', '#5d6fbf', '#1a1a4a', '#ffffff', '#8aa0ff')
RAMP['yang'] = custom('#fff0b0', '#e6a032', '#7a1e10', '#ffffff', '#ffd25a')
RAMP['deviation'] = custom('#ffb0c0', '#c0284e', '#3a0c3c', '#ffd0d8', '#ff5a7e')
RAMP['taiji'] = ramp('taiji')
GRADE_RAMP = {g: ramp('scroll_' + g) for g in GRADES}
RARITY_RAMP = {r: ramp('talisman_' + r) for r in RARITIES}
FRAGMENT_RAMP = ramp('fragment')
# target palettes of Appendix A: light, mid, shadow, accent
_SECT_PAL = {
    'thunder': ('#8fb0ff', '#6a4fd0', '#23222f', '#c9a24a'), 'furnace': ('#ff8a3a', '#c0462c', '#2a1c1a', '#c9a24a'),
    'sword': ('#e6e9ef', '#aeb8c8', '#2c4a52', '#7fb0e0'), 'frost': ('#eaf6ff', '#7fc4ff', '#27468a', '#6fd8d0'),
    'verdant': ('#f2efe0', '#4a9e56', '#2a5230', '#f2b7c4'), 'ironmountain': ('#b8893f', '#6b6a68', '#3a3836', '#8f6a32'),
    'bloodmoon': ('#e8d8c0', '#a01828', '#1b1214', '#5a0f1c'), 'poison': ('#7be04a', '#b855d8', '#3d2a6a', '#7be04a'),
    'soul': ('#cfd6e6', '#6fd0ff', '#2c2226', '#5d8a52'), 'wind': ('#e6d8b0', '#8bb26a', '#4a5a38', '#b0352c'),
    'vajra': ('#e0a82e', '#a67c3a', '#3d2a14', '#4e9a86'), 'cauldron': ('#d8b04a', '#7a5a34', '#2e2218', '#4e8f86'),
    'bagua': ('#f4f4f0', '#b02a30', '#1c1c22', '#4aa7a8'), 'evergreen': ('#f0a6b6', '#4e9e6a', '#2b4a3a', '#8cae7a'),
    'starpalace': ('#e8c56a', '#3a3aa0', '#14183a', '#c8c8ff'), 'taijisword': ('#f4f4f0', '#8a8a90', '#1a1a1e', '#b0352c'),
    'phoenix': ('#f0b82e', '#c8281e', '#3a0e0c', '#ff7a24'), 'dragon': ('#e8f4f0', '#2fa8a4', '#1a3d6a', '#e8708c'),
}
SECT_RAMP = {s: custom(p[0], p[1], p[2], glow=p[3]) for s, p in _SECT_PAL.items()}
SECT_ACCENT = {s: hx(p[3]) for s, p in _SECT_PAL.items()}
