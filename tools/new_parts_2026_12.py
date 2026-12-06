"""S202 socketing expansion (Glenn picked pitches B + C, 2026-12-06): 12 element-gap parts + 3 level-3 boss parts.
Writes src/main/resources/common/lycanitesmobs/equipment/<name>.json and the English names. Re-runnable."""
import json, os, collections
ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
EQ = os.path.join(ROOT, 'common', 'lycanitesmobs', 'equipment')
LANG = os.path.join(ROOT, 'assets', 'lycanitesmobs', 'lang', 'en_us.json')

def eff(t, dur, strength=1, target='target', lmin=1, lmax=None, pool=None):
    f = {'featureType': 'effect', 'levelMin': lmin, 'effectType': 'random' if pool else t,
         'effectTarget': target, 'effectDuration': dur, 'effectStrength': strength}
    if lmax: f['levelMax'] = lmax
    if pool: f['effectPool'] = pool
    return f
def dmg(amount, lmin=1, lmax=None):  # imprints add 25% of damageAmount (min 1)
    f = {'featureType': 'damage', 'levelMin': lmin, 'damageAmount': amount, 'damageKnockback': 0,
         'damageCooldown': 1, 'damageRange': 1, 'damageSweep': 45}
    if lmax: f['levelMax'] = lmax
    return f
def proc(name, chance, bonus=0, lmin=1, lmax=None):
    f = {'featureType': 'projectile', 'levelMin': lmin, 'projectileName': name, 'projectileTrigger': 'hit',
         'projectilePattern': 'simple', 'hitChance': chance, 'count': 1, 'bonusDamage': bonus}
    if lmax: f['levelMax'] = lmax
    return f
def lv(fn, *per_level):  # one feature per level: per_level = (args for L1, L2, L3)
    return [fn(*a, lmin=i + 1, lmax=i + 1) for i, a in enumerate(per_level)]

S = 'self'
PARTS = [
 # name, english, creature, model donor, elements, drop chance, levels, features
 ('aegisshard', 'Aegis Shard', 'aegis', 'vapulacrystal', ['order', 'aether'], 0.15, (1, 3),
  [dmg(4, 2)] + lv(lambda d, s, **k: eff('minecraft:absorption', d, s, S, **k), (100, 1), (120, 1), (160, 2))),
 ('roctalon', 'Roc Talon', 'roc', 'grueclaw', ['order', 'air'], 0.15, (1, 3),
  [dmg(4), eff('minecraft:slow_falling', 60, 1, S, 2)] + lv(lambda d, **k: eff('minecraft:levitation', d, 1, **k), (10,), (14,), (20,))),
 ('salamanderscale', 'Salamander Scale', 'salamander', 'sylphwing', ['lava'], 0.15, (1, 3),
  lv(lambda d, **k: eff('burning', d, 1, **k), (40,), (60,), (80,)) + [eff('minecraft:fire_resistance', 80, 1, S, 3)]),
 ('volcancore', 'Volcan Core', 'volcan', 'cherufecore', ['lava', 'earth'], 0.1, (1, 3),
  [dmg(4), eff('burning', 40)] + lv(lambda c, b, **k: proc('magma', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2))),
 ('chupacabrafang', 'Chupacabra Fang', 'chupacabra', 'vespidstinger', ['chaos'], 0.15, (1, 3),
  lv(lambda d, s, **k: eff('lycanitesmobs:bleed', d, s, **k), (20, 1), (30, 1), (40, 2)) + [eff('lycanitesmobs:leech', 20, 1, S, 2)]),
 ('pixendust', 'Pixen Dust', 'pixen', 'gammasphere', ['chaos'], 0.15, (1, 3),
  lv(lambda d, s, **k: eff(None, d, s, pool=['minecraft:weakness', 'minecraft:slowness', 'minecraft:blindness',
     'minecraft:poison', 'lycanitesmobs:aphagia', 'lycanitesmobs:weight', 'lycanitesmobs:instability'], **k),
     (40, 1), (50, 1), (60, 2))),
 ('nymphpetal', 'Nymph Petal', 'nymph', 'zephyrcloud', ['aether'], 0.15, (1, 3),
  lv(lambda d, s, **k: eff('minecraft:regeneration', d, s, S, **k), (40, 1), (60, 1), (60, 2))),
 ('tremorshard', 'Tremor Shard', 'tremor', 'geonachfist', ['quake'], 0.1, (1, 3),
  [eff('lycanitesmobs:weight', 40)] + lv(lambda c, b, **k: proc('boulderblast', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2))),
 ('trollknuckle', 'Troll Knuckle', 'troll', 'ettinclub', ['earth', 'quake'], 0.15, (1, 3),
  [dmg(12, 1, 2), dmg(16, 3), eff('lycanitesmobs:weight', 40, 1, 'target', 2)]),
 ('maugfang', 'Maug Fang', 'maug', 'wendigoantler', ['frost'], 0.15, (1, 3),
  lv(lambda d, s, **k: eff('minecraft:slowness', d, s, **k), (40, 1), (50, 1), (60, 2))
  + lv(lambda c, b, **k: proc('frostbolt', c, b, **k), (0.15, 0), (0.2, 1), (0.25, 2))),
 ('geistwisp', 'Geist Wisp', 'geist', 'spectretendril', ['shadow'], 0.15, (1, 3),
  [eff('minecraft:blindness', 40)] + lv(lambda s, **k: eff('lycanitesmobs:decay', 40, s, **k), (1,), (1,), (2,))[1:]),
 ('cockatricefeather', 'Cockatrice Feather', 'cockatrice', 'epionwing', ['arcane', 'air'], 0.15, (1, 3),
  lv(lambda d, **k: eff('lycanitesmobs:paralysis', d, 1, **k), (10,), (20,), (20,)) + [eff('minecraft:weakness', 40, 1, 'target', 3)]),
 # Boss parts: level 3 only (Master Forge), guaranteed drop.
 ('rahovarthorn', 'Rahovart Horn', 'rahovart', 'reiverhorns', ['nether', 'fire'], 1, (3, 3),
  [dmg(8, 3), eff('burning', 80, 1, 'target', 3), eff('minecraft:strength', 60, 1, S, 3), proc('hellfireball', 0.3, 4, 3)]),
 ('asmodeuseye', 'Asmodeus Eye', 'asmodeus', 'naxiriseye', ['nether', 'void'], 1, (3, 3),
  [{'featureType': 'projectile', 'levelMin': 3, 'projectileName': 'devilstar', 'projectileTrigger': 'secondary',
    'projectilePattern': 'spread', 'cooldown': 30, 'count': 5, 'spreadX': 10, 'spreadY': 1, 'bonusDamage': 4}]),
 ('amalgalichcrown', 'Amalgalich Crown', 'amalgalich', 'darklingskull', ['nether', 'shadow'], 1, (3, 3),
  [dmg(8, 3), eff('minecraft:wither', 60, 2, 'target', 3),
   {'featureType': 'summon', 'levelMin': 3, 'summonMobId': 'lycanitesmobs.ghoul', 'summonTrigger': 'kill',
    'summonChance': 0.35, 'summonDuration': 30, 'summonCountMin': 1, 'summonCountMax': 1}]),
]

lang = json.load(open(LANG), object_pairs_hook=collections.OrderedDict)
for name, english, mob, donor, elements, chance, (lmin, lmax), features in PARTS:
    donor_json = json.load(open(os.path.join(EQ, donor + '.json')))
    part = collections.OrderedDict([
        ('itemName', name), ('loadDefault', True), ('modelName', donor), ('slotType', donor_json['slotType']),
        ('dropMobId', 'lycanitesmobs:' + mob), ('dropChance', chance), ('levelMin', lmin), ('levelMax', lmax),
        ('elements', elements), ('features', features)])
    if name == 'asmodeuseye':
        part['imprintMode'] = 'ability'
    json.dump(part, open(os.path.join(EQ, name + '.json'), 'w'), indent=2)
    lang['item.lycanitesmobs.' + name] = english
lang['equipment.feature.effect.random'] = 'Random debuff'
lang['equipment.feature.summon.onkill'] = '(on kill)'
json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False); open(LANG, 'a').write('\n')
print(len(PARTS), 'parts written')
