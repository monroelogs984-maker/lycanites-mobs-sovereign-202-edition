#!/usr/bin/env python3
"""Pact class staves (32x32): the Lycanites summoning staff recoloured per class. Gem pixels (the green/teal head) and
frame pixels (the gold shaft and claws) are split by hue, then each is reshaded by luminance rank onto its own ramp,
so the base staff's shading survives. The _fire variant (shown while charging) uses the base _fire staff."""
import colorsys, os, subprocess, sys
sys.path.insert(0, os.path.expanduser('~/.claude/skills/pixelart/scripts'))
import pngio
HERE = os.path.dirname(os.path.abspath(__file__))
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts/px.py')
TEX = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'item')
# class: (frame stops dark->light, gem stops dark->light)
CLASSES = {
    'paladin': (['#5a4a2a', '#a8946a', '#e4d8b8', '#fffef4'], ['#a05a00', '#ffa818', '#ffe070', '#fffbe0']),
    'rogue': (['#141018', '#3a3044', '#6e6278', '#b0a6b8'], ['#3a0a52', '#8a2ab8', '#d070ff', '#f4d4ff']),
    'warlock': (['#1a0c08', '#4e2a1c', '#8a6a52', '#d8c4a4'], ['#4a0404', '#a81414', '#ff4a2a', '#ffc2a0']),
    'pyromancer': (['#2a1006', '#7a3412', '#c8702e', '#ffc080'], ['#8a2000', '#f06010', '#ffb030', '#fff0a0']),
    'frostcaller': (['#22303c', '#5a7088', '#a8c0d4', '#f4fbff'], ['#0a5070', '#28a8d8', '#9ce8ff', '#effdff']),
    'warden': (['#1e1810', '#4e3e26', '#8a7046', '#cdb487'], ['#0a3a24', '#1e8a58', '#5ad89a', '#d4ffe8']),
    'stormcaller': (['#101a3a', '#2e4490', '#6a8ae0', '#d8e4ff'], ['#2a1a8a', '#5a4af0', '#a8a0ff', '#f0eeff']),
    'venomancer': (['#0c1008', '#262e1a', '#4e5a36', '#8a9a68'], ['#2a5a00', '#6ac010', '#c0ff40', '#f4ffc8']),
}


def gem_colours(path):
    w, h, rows = pngio.read(path)
    gem, frame = set(), set()
    for row in rows:
        for c in row:
            if c[3] == 0:
                continue
            hue, sat, val = colorsys.rgb_to_hsv(*(v / 255 for v in c[:3]))
            (gem if 0.33 <= hue <= 0.58 and sat > 0.2 else frame).add(pngio.tohex(c))
    return w, h, sorted(gem), sorted(frame)


def build(name, base, frame_stops, gem_stops, out):
    w, h, gem, frame = gem_colours(base)
    script = f"""size {w} {h}
gradramp frame 10 {' '.join(frame_stops)}
gradramp gem 8 {' '.join(gem_stops)}
layer base
import {base}
layer frame
take base {' '.join(frame)}
remap frame
layer gem
take base {' '.join(gem)}
remap gem
"""
    px = os.path.join(HERE, 'staffs', name + '.px')
    open(px, 'w').write(script)
    subprocess.run(['python3', PX, 'build', px, out], check=True, stdout=subprocess.DEVNULL)


for cid, (frame, gem) in CLASSES.items():
    for suffix in ('', '_fire'):
        base = os.path.abspath(os.path.join(TEX, 'staffs', f'summoningstaff{suffix}.png'))
        build(f'pact_staff_{cid}{suffix}', base, frame, gem, os.path.join(TEX, 'staffs', f'pact_staff_{cid}{suffix}.png'))
    print('built', cid)
