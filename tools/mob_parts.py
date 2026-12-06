#!/usr/bin/env python3
"""Equipment parts for every Lycanites mob that had none (Glenn 2026-12-06: mob armour for all mobs needs a level-2
part from each). The name and borrowed model come from the creature type, the 3-level feature from its first element.
Writes equipment/<part>.json, the English names, and mob_parts.json (texture specs for part_textures.py). Re-runnable."""
import collections, glob, json, os
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..', 'src', 'main', 'resources')
EQ = os.path.join(ROOT, 'common', 'lycanitesmobs', 'equipment')
CR = os.path.join(ROOT, 'common', 'lycanitesmobs', 'creatures')
LANG = os.path.join(ROOT, 'assets', 'lycanitesmobs', 'lang', 'en_us.json')
SKIP = {'concapedesegment', 'joustealpha', 'makaalpha', 'fear'}  # segments/alphas share their base mob; Fear is an effect
# creature type -> (part noun, donor part model)
KIND = {
    'beast': ('Fang', 'vespidstinger'), 'arachnid': ('Fang', 'vespidstinger'), 'avian': ('Talon', 'grueclaw'),
    'reptile': ('Claw', 'apollyonclaw'), 'dragon': ('Horn', 'wendigoantler'), 'aquatic': ('Fin', 'sylphwing'),
    'amphibian': ('Gland', 'gammasphere'), 'insect': ('Mandible', 'serpixmandible'), 'worm': ('Tooth', 'erepededrill'),
    'undead': ('Skull', 'darklingskull'), 'demon': ('Claw', 'astarothclaw'), 'imp': ('Horn', 'reiverhorns'),
    'elemental': ('Core', 'cherufecore'), 'aberration': ('Eye', 'naxiriseye'), 'plant': ('Root', 'sprigganroot'),
    'slime': ('Core', 'gammasphere'), 'anthronian': ('Fist', 'geonachfist'), 'golem': ('Core', 'cherufecore'),
    'angel': ('Talon', 'epionwing'),
}

def eff(t, dur, s=1, target='target', lmin=1, lmax=None):
    f = {'featureType': 'effect', 'levelMin': lmin, 'effectType': t, 'effectTarget': target, 'effectDuration': dur, 'effectStrength': s}
    if lmax: f['levelMax'] = lmax
    return f
def dmg(amount, lmin=1, lmax=None):
    f = {'featureType': 'damage', 'levelMin': lmin, 'damageAmount': amount, 'damageKnockback': 0, 'damageCooldown': 1, 'damageRange': 1, 'damageSweep': 45}
    if lmax: f['levelMax'] = lmax
    return f
def proc(name, chance, bonus=0, lmin=1, lmax=None):
    f = {'featureType': 'projectile', 'levelMin': lmin, 'projectileName': name, 'projectileTrigger': 'hit', 'projectilePattern': 'simple', 'hitChance': chance, 'count': 1, 'bonusDamage': bonus}
    if lmax: f['levelMax'] = lmax
    return f
def per_level(fn, *args):
    return [fn(*a, lmin=i + 1, lmax=i + 1) for i, a in enumerate(args)]

# element -> features (levels 1-3), in the style of the 2026-12 parts.
ELEMENT = {
    'fire': lambda: per_level(lambda d, **k: eff('burning', d, **k), (40,), (60,), (80,)),
    'lava': lambda: [eff('burning', 40)] + per_level(lambda c, b, **k: proc('magma', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2)),
    'water': lambda: [dmg(4)] + per_level(lambda c, b, **k: proc('waterjet', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2)),
    'frost': lambda: per_level(lambda d, s, **k: eff('minecraft:slowness', d, s, **k), (40, 1), (50, 1), (60, 2)),
    'order': lambda: [dmg(4)] + per_level(lambda d, s, **k: eff('lycanitesmobs:smited', d, s, **k), (40, 1), (60, 1), (60, 2)),
    'aether': lambda: per_level(lambda d, s, **k: eff('minecraft:regeneration', d, s, 'self', **k), (40, 1), (60, 1), (60, 2)),
    'chaos': lambda: per_level(lambda d, s, **k: eff('lycanitesmobs:bleed', d, s, **k), (20, 1), (30, 1), (40, 2)),
    'shadow': lambda: [eff('minecraft:blindness', 30)] + per_level(lambda s, **k: eff('lycanitesmobs:decay', 40, s, **k), (1,), (1,), (2,))[1:],
    'nether': lambda: [dmg(4)] + per_level(lambda c, b, **k: proc('hellfireball', c, b, **k), (0.1, 0), (0.15, 1), (0.2, 2)),
    'void': lambda: per_level(lambda d, s, **k: eff('lycanitesmobs:instability', d, s, **k), (20, 1), (30, 1), (40, 1)),
    'earth': lambda: [dmg(6, 1, 2), dmg(8, 3), eff('lycanitesmobs:weight', 40, 1, 'target', 2)],
    'quake': lambda: [eff('lycanitesmobs:weight', 30)] + per_level(lambda c, b, **k: proc('boulderblast', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2)),
    'air': lambda: [dmg(4)] + per_level(lambda d, **k: eff('minecraft:levitation', d, 1, **k), (10,), (14,), (20,)),
    'arcane': lambda: [dmg(4)] + per_level(lambda c, b, **k: proc('crystalshard', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2)),
    'poison': lambda: per_level(lambda d, s, **k: eff('minecraft:poison', d, s, **k), (40, 1), (60, 1), (80, 2)),
}

if __name__ == '__main__':
    lang = json.load(open(LANG), object_pairs_hook=collections.OrderedDict)
    have = set()
    for p in glob.glob(os.path.join(EQ, '*.json')):
        pj = json.load(open(p))
        if pj.get('generatedBy') != 'mob_parts':
            have.add(pj.get('dropMobId', '').split(':')[-1])
    specs = {}
    for f in sorted(glob.glob(os.path.join(CR, '*.json'))):
        c = json.load(open(f))
        mob = c['name']
        if mob in SKIP or mob in have:
            continue
        noun, donor = KIND[c['creatureType']]
        elements = c.get('elements') or ['earth']
        name = mob + noun.lower()
        donor_json = json.load(open(os.path.join(EQ, donor + '.json')))
        part = collections.OrderedDict([
            ('itemName', name), ('loadDefault', True), ('generatedBy', 'mob_parts'), ('modelName', donor),
            ('slotType', donor_json['slotType']), ('dropMobId', 'lycanitesmobs:' + mob), ('dropChance', 0.12),
            ('levelMin', 1), ('levelMax', 3), ('elements', elements), ('features', ELEMENT[elements[0]]())])
        json.dump(part, open(os.path.join(EQ, name + '.json'), 'w'), indent=2)
        lang['item.lycanitesmobs.' + name] = lang.get('entity.lycanitesmobs.' + mob, mob.title()) + ' ' + noun
        specs[name] = [mob, donor]
    json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False); open(LANG, 'a').write('\n')
    json.dump(specs, open(os.path.join(HERE, 'mob_parts.json'), 'w'), indent=1)
    print(len(specs), 'parts')
