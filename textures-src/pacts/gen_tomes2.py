#!/usr/bin/env python3
"""Pact Tomes, Redux-style (16x16): lit cover in the class hue, darker spine, gold corner caps, cream page edge, and a
glowing class glyph (sun, dagger, horns, flame, snowflake, mountain, bolt, droplet). Replaces gen_tomes.py output."""
import os, subprocess
HERE = os.path.dirname(os.path.abspath(__file__))
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts/px.py')
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'item', 'pacts')
BOOK = """................
..GGCCCCCCCCGG..
..GSCCCCCCCCCGP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..SSCCCCCCCCCCP.
..GSCCCCCCCCCGP.
..GGCCCCCCCCGGP.
...PPPPPPPPPPPP."""
GLYPHS = {
 'paladin': "..XX..\n..XX..\nXXXXXX\nXXXXXX\n..XX..\n..XX..",
 'rogue': ".....X\n....XX\n...XX.\n.XXX..\n..X...\n.X.X..",
 'warlock': "X....X\nXX..XX\n.XXXX.\n.XXXX.\n..XX..\n..XX..",
 'pyromancer': "..X...\n..XX..\n.XXX.X\n.XXXXX\nXXXXXX\n.XXXX.",
 'frostcaller': "..X..\nX.X.X\n.XXX.\nXXXXX\n.XXX.\nX.X.X\n..X..",
 'warden': "...X..\n..XXX.\n..XXX.\n.XXXXX\nXXXXXX\nXXXXXX",
 'stormcaller': "...XX\n..XX.\n.XXXX\n...XX\n..XX.\n.XX..",
 'venomancer': "..X..\n..X..\n.XXX.\nXXXXX\nXXXXX\n.XXX.",
}
# class: (cover stops dark->light, glyph stops dark->light)
COLOURS = {
 'paladin': (['#5a4628', '#a8905a', '#e8dcb0', '#fffaea'], ['#a86a00', '#ffb820', '#ffe890', '#ffffff']),
 'rogue': (['#1e0c2c', '#4a1e6a', '#7a3fa0', '#b884d8'], ['#6a7080', '#a8b0c0', '#e0e6f0', '#ffffff']),
 'warlock': (['#1e0404', '#520a0a', '#8a1a1a', '#c85040'], ['#8a6a4a', '#c8b090', '#f0e4cc', '#ffffff']),
 'pyromancer': (['#3a1004', '#8a2e08', '#e0601a', '#ffa860'], ['#c86000', '#ffb020', '#fff080', '#ffffe0']),
 'frostcaller': (['#0e3048', '#2a6a94', '#6ab0dc', '#c8ecff'], ['#8ac8e8', '#d0f0ff', '#f4fcff', '#ffffff']),
 'warden': (['#1e160c', '#4a3820', '#7a6a4a', '#b8a47c'], ['#1e5a20', '#4aa040', '#9ae070', '#e4ffd0']),
 'stormcaller': (['#0c0c3a', '#262a8a', '#4a5ad0', '#9aa8ff'], ['#c8a000', '#ffe030', '#fff8a0', '#ffffff']),
 'venomancer': (['#0c2008', '#24481a', '#4a7a2e', '#8ab85a'], ['#5aa000', '#a8f020', '#e0ff70', '#f8ffd8']),
}
GOLD = ['#5a3a08', '#a8740e', '#e8b830', '#fff0a0']
PAGE = ['#8a7a5a', '#d8cca8', '#f8f2dc']


def grid_layer(name, key, ch, rows, x=0, y=0):
    return f"layer {name}\nkey {ch} {key}\ngrid {x} {y}\n" + '\n'.join(''.join(c if c == ch else '.' for c in r) for r in rows) + "\nend\n"


for cid, (cover, glyph) in COLOURS.items():
    rows = BOOK.split('\n')
    g = GLYPHS[cid].split('\n')
    gw, gh = max(len(r) for r in g), len(g)
    gx, gy = 4 + (10 - gw) // 2, 1 + (14 - gh) // 2
    script = f"""size 16 16
gradramp cover 9 {' '.join(cover)}
gradramp spine 6 {cover[0]} {cover[1]} {cover[2]}
gradramp gold 6 {' '.join(GOLD)}
gradramp page 4 {' '.join(PAGE)}
gradramp glyph 7 {' '.join(glyph)}
""" + grid_layer('cover', 'cover.5', 'C', rows) + "shade cover light=-1,-1 depth=2 contrast=1.1 grad=4,1,13,14,0.35\n" \
        + grid_layer('spine', 'spine.3', 'S', rows) + "shade spine light=-1,-1 depth=1 contrast=0.8\n" \
        + grid_layer('page', 'page.2', 'P', rows) + "shade page light=-1,-1 depth=1 contrast=0.6\n" \
        + grid_layer('gold', 'gold.3', 'G', rows) + "shade gold light=-1,-1 depth=1 contrast=1.2\n" \
        + f"layer glyph\nkey X glyph.4\ngrid {gx} {gy}\n" + '\n'.join(r.ljust(gw, '.') for r in g) + "\nend\n" \
        + f"shade glyph light=-1,-1 depth=1 contrast=0.9\noutline {cover[0]} outer\n" \
        + "layer edge\ncopy cover\noutline #00000000 outer\n"
    script = script.replace("layer edge\ncopy cover\noutline #00000000 outer\n", "")
    px = os.path.join(HERE, 'tomes', cid + '.px')
    os.makedirs(os.path.dirname(px), exist_ok=True)
    open(px, 'w').write(script)
    subprocess.run(['python3', PX, 'build', px, os.path.join(OUT, f'pact_tome_{cid}.png')], check=True, stdout=subprocess.DEVNULL)
    print('built', cid)
