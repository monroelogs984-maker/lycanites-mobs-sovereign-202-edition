#!/usr/bin/env python3
"""Port 8 Lycanites Kin armour sets (Glenn's MIT work) as S202 Pact class armour.

Usage: tools/pact_armor.py <extracted lycaniteskin jar dir>
Copies item icons + armour layers, writes item models, crafting recipes (Kin's shapes, with the class's element
charge), and adds the material drop to each creature's JSON. Lang lives in tools/pact_lang.py.
"""
import json, os, shutil, sys

KIN = sys.argv[1]
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'lycanitesmobs')
SETS = {  # material: (creature, class charge)
    'roc_feather': ('roc', 'lightballcharge'),
    'argus_scale': ('argus', 'chaosorbcharge'),
    'reaper_bone': ('reaper', 'hellfireballcharge'),
    'salamander_scale': ('salamander', 'magmacharge'),
    'frostweaver_silk': ('frostweaver', 'frostwebcharge'),
    'jouste_shell': ('jouste', 'boulderblastcharge'),
    'ioray_membrane': ('ioray', 'crystalshardcharge'),
    'vespid_chitin': ('vespid', 'poisonraycharge'),
}
PIECES = ['helmet', 'chestplate', 'leggings', 'boots']

os.makedirs(os.path.join(ASSETS, 'textures', 'item', 'pact_armor'), exist_ok=True)
os.makedirs(os.path.join(ASSETS, 'textures', 'models', 'armor'), exist_ok=True)
for material, (creature, charge) in SETS.items():
    for name in [material] + [f'{material}_{p}' for p in PIECES]:
        shutil.copy(os.path.join(KIN, 'assets', 'lycaniteskin', 'textures', 'item', name + '.png'),
                    os.path.join(ASSETS, 'textures', 'item', 'pact_armor', name + '.png'))
        json.dump({'parent': 'item/generated', 'textures': {'layer0': f'lycanitesmobs:item/pact_armor/{name}'}},
                  open(os.path.join(ASSETS, 'models', 'item', name + '.json'), 'w'), indent=2)
    for layer in (1, 2):
        shutil.copy(os.path.join(KIN, 'assets', 'lycaniteskin', 'textures', 'models', 'armor', f'{material}_layer_{layer}.png'),
                    os.path.join(ASSETS, 'textures', 'models', 'armor', f'{material}_layer_{layer}.png'))
    for piece in PIECES:
        recipe = json.load(open(os.path.join(KIN, 'data', 'lycaniteskin', 'recipes', f'{material}_{piece}.json')))
        for key, value in recipe['key'].items():
            item = value['item']
            if item == f'lycaniteskin:{material}':
                value['item'] = f'lycanitesmobs:{material}'
            elif item.startswith('lycanitesmobs:') and item.endswith('charge'):
                value['item'] = f'lycanitesmobs:{charge}'
            elif item.startswith('lycaniteskin:'):
                raise SystemExit(f'unexpected Kin item {item} in {material}_{piece}')
        recipe['category'] = 'equipment'
        recipe['result'] = {'id': f'lycanitesmobs:{material}_{piece}', 'count': 1}
        json.dump(recipe, open(os.path.join(ROOT, 'data', 'lycanitesmobs', 'recipe', f'{material}_{piece}.json'), 'w'), indent=2)

    creature_file = os.path.join(ROOT, 'common', 'lycanitesmobs', 'creatures', creature + '.json')
    data = json.load(open(creature_file))
    if not any(d.get('item') == f'lycanitesmobs:{material}' for d in data.get('drops', [])):
        data.setdefault('drops', []).append({'item': f'lycanitesmobs:{material}', 'minAmount': 1, 'maxAmount': 2, 'chance': 0.35})
        open(creature_file, 'w').write(json.dumps(data, indent=2, ensure_ascii=False) + '\n')
    print('ported', material, '->', creature)
