#!/usr/bin/env python3
"""Boss sigil icons (16x16): a lit metal rim, a recessed dark face, and the boss's emblem glowing in it."""
import os, subprocess
HERE = os.path.dirname(os.path.abspath(__file__))
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts/px.py')
OUT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'item', 'pacts')
DISC = """.....XXXX.....
...XXXXXXXX...
..XXXXXXXXXX..
.XXXXXXXXXXXX.
.XXXXXXXXXXXX.
XXXXXXXXXXXXXX
XXXXXXXXXXXXXX
XXXXXXXXXXXXXX
XXXXXXXXXXXXXX
.XXXXXXXXXXXX.
.XXXXXXXXXXXX.
..XXXXXXXXXX..
...XXXXXXXX...
.....XXXX....."""
FACE = """...XXXX...
.XXXXXXXX.
.XXXXXXXX.
XXXXXXXXXX
XXXXXXXXXX
XXXXXXXXXX
XXXXXXXXXX
.XXXXXXXX.
.XXXXXXXX.
...XXXX..."""
SIGILS = {
    'rahovart': {  # horned flame
        'rim': ['#1e0c0a', '#4a1c16', '#8a3a24', '#c87a4a'], 'face': ['#0a0302', '#260806'], 'glow': ['#e0601a', '#ffc050', '#fff6c8'],
        'emblem': """X......X
X......X
XX....XX
.XX..XX.
..XXXX..
..XXXX..
...XX...
........"""},
    'asmodeus': {  # the machine demon's eye
        'rim': ['#1c1824', '#4a4258', '#8c84a0', '#d8d4e8'], 'face': ['#0c0a12', '#2a2238'], 'glow': ['#a01818', '#ff4a3a', '#ffd0b0'],
        'emblem': """........
..XXXX..
.X....X.
X..XX..X
X..XX..X
.X....X.
..XXXX..
........"""},
    'amalgalich': {  # the lich's skull
        'rim': ['#2a2418', '#6e6448', '#b8ac86', '#f0e8cc'], 'face': ['#0a140e', '#1e3428'], 'glow': ['#2a9a5a', '#6cf0a0', '#e0ffe8'],
        'emblem': """..XXXX..
.XXXXXX.
.X.XX.X.
.X.XX.X.
.XXXXXX.
..XXXX..
..X.X.X.
........"""},
}
os.makedirs(OUT, exist_ok=True)
for name, s in SIGILS.items():
    script = f"""size 16 16
gradramp rim 9 {' '.join(s['rim'])}
gradramp face 6 {' '.join(s['face'])}
gradramp glow 5 {' '.join(s['glow'])}
layer rim
key X rim.4
grid 1 1
{DISC}
end
shade rim light=-1,-1 depth=2 contrast=1.3
outline {s['rim'][0]} outer
layer face
key X face.3
grid 3 3
{FACE}
end
shade face light=1,1 depth=3 contrast=1.0
layer emblem
key X glow.3
grid 4 4
{s['emblem']}
end
shade glow light=-1,-1 depth=1 contrast=0.8 grad=4,11,11,4,0.4
px 3 3 rim.8
px 4 2 rim.8
"""
    path = os.path.join(HERE, 'sigils', name + '.px')
    open(path, 'w').write(script)
    subprocess.run(['python3', PX, 'build', path, os.path.join(OUT, f'pact_sigil_{name}.png')], check=True, stdout=subprocess.DEVNULL)
    print('built', name)
