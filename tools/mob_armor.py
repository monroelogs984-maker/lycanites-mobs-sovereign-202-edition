#!/usr/bin/env python3
"""Mob armour (Glenn 2026-12-06): an armour set for every Lycanites mob that lacks a Pact class set.

Per mob: a material item (<mob>_<noun>, dropped 35%, 1-2) and 4 pieces crafted from the material in the normal armour
shape with a level 2+ equipment part of that mob in the gap. Iron tier; a full set gives its element's bonus (MobArmor).
Writes: MobArmorSets.java (registration list), creature drops, recipes, item models, icons (armor_icons.py), worn armour
layers (a Kin layer per material kind recoloured to the creature's palette: placeholders until stitched textures), and
English names. Re-runnable."""
import collections, glob, json, os, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import armor_icons, creature_palette, mob_armor_names
import importlib.util as _ilu
_spec = _ilu.spec_from_file_location('armor_preview', os.path.join(HERE, 'armor_preview.py'))
_saved_argv = sys.argv; sys.argv = ['armor_preview', '/dev/null']
armor_preview = _ilu.module_from_spec(_spec); _spec.loader.exec_module(armor_preview)
sys.argv = _saved_argv
ROOT = os.path.join(HERE, '..', 'src', 'main', 'resources')
JAVA = os.path.join(HERE, '..', 'src', 'main', 'java', 'com', 'lycanitesmobs', 'core', 'mobarmor', 'MobArmorSets.java')
ASSETS = os.path.join(ROOT, 'assets', 'lycanitesmobs')
EQ = os.path.join(ROOT, 'common', 'lycanitesmobs', 'equipment')
CR = os.path.join(ROOT, 'common', 'lycanitesmobs', 'creatures')
LANG = os.path.join(ASSETS, 'lang', 'en_us.json')
BASES = os.path.join(HERE, '..', 'textures-src', 'armor', 'bases')
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts/px.py')
SKIP = {'concapedesegment', 'joustealpha', 'makaalpha', 'fear', 'roc', 'argus', 'reaper', 'salamander', 'frostweaver', 'ioray', 'vespid', 'jouste'}
ALPHAS = {'makaalpha': 'maka'}  # alphas also drop their base mob's material
LAYER_BASE = {'pelt': 'warg_pelt', 'scale': 'salamander_scale', 'feather': 'roc_feather', 'chitin': 'vespid_chitin',
              'bone': 'reaper_bone', 'essence': 'ioray_membrane', 'horn': 'argus_scale', 'bark': 'spriggan_bark', 'gel': 'ioray_membrane'}
PIECES = ['helmet', 'chestplate', 'leggings', 'boots']
SHAPES = {'helmet': ['XXX', 'XPX'], 'chestplate': ['XPX', 'XXX', 'XXX'], 'leggings': ['XXX', 'XPX', 'X X'], 'boots': ['X X', 'XPX']}


def parts_by_mob():
    found = {}
    for f in sorted(glob.glob(os.path.join(EQ, '*.json'))):
        p = json.load(open(f))
        mob = p.get('dropMobId', '').split(':')[-1]
        if mob:
            # prefer hand-made parts over generated ones
            if mob not in found or (found[mob][1] and p.get('generatedBy') != 'mob_parts'):
                found[mob] = (p['itemName'], p.get('generatedBy') == 'mob_parts')
    return {m: v[0] for m, v in found.items()}


def layer(kind, creature, out_dir, material):
    body = creature_palette.stops(creature, saturate=1.2)
    for n in (1, 2):
        base = os.path.abspath(os.path.join(BASES, f'{LAYER_BASE[kind]}_layer_{n}.png'))
        w, h, _ = creature_palette._read_any(base)
        script = f"size {w} {h}\ngradramp body 10 {' '.join(body)}\nlayer main\nimport {base}\nremap body\n"
        px = os.path.join(HERE, '..', 'textures-src', 'armor', f'{material}_layer_{n}.px')
        open(px, 'w').write(script)
        subprocess.run(['python3', PX, 'build', px, os.path.join(out_dir, f'{material}_layer_{n}.png')], check=True, stdout=subprocess.DEVNULL)


if __name__ == '__main__':
    lang = json.load(open(LANG), object_pairs_hook=collections.OrderedDict)
    parts = parts_by_mob()
    sets = []
    for f in sorted(glob.glob(os.path.join(CR, '*.json'))):
        c = json.load(open(f))
        mob = c['name']
        if mob in SKIP or c.get('creatureType') not in armor_icons.MATERIAL_KIND:
            continue
        if mob not in parts:
            print('no part for', mob); continue
        kind, noun = armor_icons.MATERIAL_KIND[c['creatureType']]
        element = (c.get('elements') or ['earth'])[0]
        material = f'{mob}_{noun.lower()}'
        sets.append((material, mob, element, parts[mob]))
        name = lang.get('entity.lycanitesmobs.' + mob, mob.title())

        # Drops (the mob, plus its alpha):
        for dropper in [mob] + [a for a, base in ALPHAS.items() if base == mob]:
            cf = os.path.join(CR, dropper + '.json')
            cj = json.load(open(cf), object_pairs_hook=collections.OrderedDict)
            if not any(d.get('item') == 'lycanitesmobs:' + material for d in cj.get('drops', [])):
                cj.setdefault('drops', []).append({'item': 'lycanitesmobs:' + material, 'minAmount': 1, 'maxAmount': 2, 'chance': 0.35})
                open(cf, 'w').write(json.dumps(cj, indent=2, ensure_ascii=False) + '\n')

        # Names: the material from the creature's description, each piece after what it actually shows when worn
        # (same grouping as CreatureArmorRenderer, via armor_preview.group).
        material_name, template = mob_armor_names.MATERIAL[mob]
        kind = template
        groups = armor_preview.group(armor_preview.load_obj(os.path.join(ASSETS, 'modelparts', 'entity', mob + '.obj'))[2])
        shows = {t for _b, _n, t in groups}
        body_hat = any(t == 'HEAD' for _b, _n, t in groups) and any(t == 'TORSO' and n == hn for _b, n, t in groups for _b2, hn, t2 in groups if t2 == 'HEAD')
        feet_word = mob_armor_names.FEET_OVERRIDE.get(mob, mob_armor_names.FEET_BY_TYPE.get(c['creatureType'], 'Foot'))
        piece_names = {
            'helmet': f'{name} Head Helm' if 'HEAD' in shows and not body_hat else f'{material_name} Helm',
            'chestplate': f'{material_name} Cuirass',
            'leggings': f'{name} Leg Greaves' if 'LEG' in shows else f'{name} Tail Tasset' if 'TASSET' in shows else f'{material_name} Leggings',
            'boots': ({'Foot': f'{name} Footguards', 'Barb': f'{name} Barbed Boots'}.get(feet_word, f'{name} {feet_word} Boots'))
                     if 'BOOT' in shows else f'{material_name} Boots',
        }
        lang['item.lycanitesmobs.' + material] = material_name
        for item in [material] + [f'{material}_{p}' for p in PIECES]:
            json.dump({'parent': 'item/generated', 'textures': {'layer0': f'lycanitesmobs:item/mob_armor/{item}'}},
                      open(os.path.join(ASSETS, 'models', 'item', item + '.json'), 'w'), indent=2)
        for piece in PIECES:
            recipe = {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': SHAPES[piece],
                      'key': {'X': {'item': 'lycanitesmobs:' + material},
                              'P': {'type': 'lycanitesmobs:part_level', 'item': 'lycanitesmobs:equipmentpart_' + parts[mob], 'level': 2}},
                      'result': {'id': f'lycanitesmobs:{material}_{piece}', 'count': 1}}
            json.dump(recipe, open(os.path.join(ROOT, 'data', 'lycanitesmobs', 'recipe', f'{material}_{piece}.json'), 'w'), indent=2)
            lang[f'item.lycanitesmobs.{material}_{piece}'] = piece_names[piece]

        # Textures:
        armor_icons.icons(material, mob, armor_icons.ELEMENT_ACCENT[element], kind, os.path.join(ASSETS, 'textures', 'item', 'mob_armor'))
        os.makedirs(os.path.join(ASSETS, 'textures', 'models', 'armor'), exist_ok=True)
        layer(kind, mob, os.path.join(ASSETS, 'textures', 'models', 'armor'), material)
        print('set', material, element, parts[mob])

    lang['mob_armor.lycanitesmobs.set'] = 'Full set (%s): %s'
    for element, text in {
        'fire': 'fire resistance', 'lava': 'fire resistance', 'water': 'water breathing', 'frost': 'no freezing or slowness',
        'air': 'half fall damage', 'earth': '+2 armour toughness', 'quake': '+20% knockback resistance',
        'order': 'slowly regenerate health', 'aether': '15% less damage from undead', 'chaos': '5% faster movement',
        'shadow': 'night vision', 'nether': 'immune to wither', 'void': 'immune to blindness and darkness',
        'arcane': '+1 luck', 'poison': 'immune to poison'}.items():
        lang['mob_armor.lycanitesmobs.bonus.' + element] = text
    json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False); open(LANG, 'a').write('\n')
    rows = ',\n'.join(f'            new Entry("{m}", "{mob}", "{e}", "{p}")' for m, mob, e, p in sets)
    open(JAVA, 'w').write(f"""package com.lycanitesmobs.core.mobarmor;

import java.util.List;

/** GENERATED by tools/mob_armor.py: one armour set per Lycanites mob without a Pact class set. Don't edit by hand. **/
public final class MobArmorSets {{
    public record Entry(String material, String creature, String element, String part) {{}}

    public static final List<Entry> SETS = List.of(
{rows});

    private MobArmorSets() {{}}
}}
""")
    print(len(sets), 'sets')
