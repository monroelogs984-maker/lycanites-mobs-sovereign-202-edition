"""Textures for the 2026-12 parts: the donor part's UV texture remapped (luminance rank) onto a 10-step ramp whose
stops are the dropping creature's own colours (luminance percentiles of its entity texture). Writes the editable .px
scripts to textures-src/equipment/ and builds them with the pixelart skill's px.py."""
import os, subprocess, struct, zlib, colorsys, sys
HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures')
SRC = os.path.join(HERE, '..', 'textures-src', 'equipment')
OUT = os.path.join(TEX, 'equipment')
# --redux <extracted pack textures dir>: read donor + creature textures from the Lycanite Redux pack (its own UV layouts
# for its own part models) and write textures/equipment/redux/<name>.png, which ModelEquipmentPart uses whenever a
# resource pack replaces the donor's texture.
if '--redux' in sys.argv:
    i = sys.argv.index('--redux')
    TEX = sys.argv[i + 1]
    del sys.argv[i:i + 2]
    SRC = os.path.join(SRC, 'redux')
    OUT = os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'equipment', 'redux')
os.makedirs(SRC, exist_ok=True)
os.makedirs(OUT, exist_ok=True)
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts/px.py')
sys.path.insert(0, os.path.dirname(PX))


def _read_any(path):
    """pngio.read, converting interlaced PNGs through ImageMagick into a temp copy first (originals untouched)."""
    import pngio, subprocess, tempfile
    try:
        return pngio.read(path)
    except ValueError:
        tmp = tempfile.NamedTemporaryFile(suffix='.png', delete=False).name
        subprocess.run(['magick', path, '-interlace', 'none', 'PNG32:' + tmp], check=True)
        return pngio.read(tmp)

def read_png(path):  # minimal RGBA/RGB/palette reader via the skill's helper if present
    w, h, rows = _read_any(path); return (w, h), [p for row in rows for p in row]

# name -> (creature texture, donor, stop percentiles override, extra tweak)
PARTS = {
 'aegisshard': ('aegis', 'vapulacrystal'), 'roctalon': ('roc', 'grueclaw'),
 'salamanderscale': ('salamander', 'sylphwing'), 'volcancore': ('volcan', 'cherufecore'),
 'chupacabrafang': ('chupacabra', 'vespidstinger'), 'pixendust': ('pixen', 'gammasphere'),
 'nymphpetal': ('nymph', 'zephyrcloud'), 'tremorshard': ('tremor', 'geonachfist'),
 'trollknuckle': ('troll', 'ettinclub'), 'maugfang': ('maug', 'wendigoantler'),
 'geistwisp': ('geist', 'spectretendril'), 'cockatricefeather': ('cockatrice', 'epionwing'),
 'rahovarthorn': ('rahovart', 'reiverhorns'), 'asmodeuseye': ('asmodeus', 'naxiriseye'),
 'amalgalichcrown': ('amalgalich', 'darklingskull'),
}
def lum(c): return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
def stops(creature, targets=(28, 70, 115, 160, 210)):
    """One stop per target luminance, coloured like the creature's own pixels nearest that brightness (rescaled to
    hit the target), so the ramp keeps the creature's hues per band but always spans dark -> light."""
    _, px = read_png(os.path.join(TEX, 'entity', creature + '.png'))
    px = [p[:3] for p in px if p[3] > 200]
    out = []
    for t in targets:
        near = sorted(px, key=lambda p: abs(lum(p) - t))[:max(8, len(px) // 50)]
        r, g, b = (sum(p[k] for p in near) / len(near) for k in range(3))
        L = max(1.0, lum((r, g, b)))
        f = t / L
        c = [r * f, g * f, b * f]
        if max(c) > 255:  # too bright to scale: blend towards white instead
            m = max(c); c = [v * 255 / m for v in c]
            short = t - lum(c)
            if short > 0: c = [v + (255 - v) * short / (255 - lum(c) + 1e-6) for v in c]
        out.append('#%02x%02x%02x' % tuple(max(0, min(255, int(v))) for v in c))
    return out

# Hand-picked ramps where the creature's own colours don't carry a ramp (critique pass 1, 2026-12-06):
# pure-red bodies brightened into neon (Rahovart, Amalgalich), Pixen's sampled mid tones went olive, Aegis was one
# flat cyan, Geist was low-contrast brown.
OVERRIDES = {
 'rahovarthorn': ['#1a0d0c', '#4a1410', '#8a2a1a', '#c47a52', '#eedcb8'],   # charred base -> ember -> bone tip
 'amalgalichcrown': ['#2a1018', '#6e1c2c', '#a83a3a', '#d2b898', '#f6efdc'], # dark crimson -> old bone
 'pixendust': ['#1a0b3a', '#4a2190', '#8a3fd0', '#d58ae8', '#fff0b0'],      # violet -> pink -> pale gold sparkle
 'aegisshard': ['#0d2430', '#1d5f78', '#2fa3c4', '#9fd9de', '#f3eccc'],     # deep cyan -> pale cream
 'geistwisp': ['#22252a', '#4e525a', '#868a8e', '#b8b8b0', '#ececdf'],      # cold grave grey
}

# Generated parts for every other mob (tools/mob_parts.py).
_mob_parts = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mob_parts.json')
if os.path.exists(_mob_parts):
    import json as _json
    PARTS.update({k: tuple(v) for k, v in _json.load(open(_mob_parts)).items()})

only = sys.argv[1:]
for name, (creature, donor) in PARTS.items():
    if only and name not in only: continue
    (w, h), _ = read_png(os.path.join(TEX, 'equipment', donor + '.png'))
    s = OVERRIDES.get(name) or stops(creature)
    script = f"""size {w} {h}
// {name}: {donor} UV layout, remapped onto {creature}'s palette (stops = its texture's luminance percentiles)
gradramp skin 10 {' '.join(s)}
layer base
import {os.path.abspath(os.path.join(TEX, 'equipment', donor + '.png'))}
remap skin
"""
    pxf = os.path.join(SRC, name + '.px'); open(pxf, 'w').write(script)
    subprocess.run(['python3', PX, 'build', pxf, os.path.join(OUT, name + '.png')], check=True,
                   stdout=subprocess.DEVNULL)
    # Animated overlay layers (e.g. reiverhorns_pulse01..03) are looked up by the part's own name, so recolour those too.
    import glob
    for layer in sorted(glob.glob(os.path.join(TEX, 'equipment', donor + '_*.png'))):
        suffix = os.path.basename(layer)[len(donor):-4]
        (lw, lh), _ = read_png(layer)
        lscript = script.replace(f'size {w} {h}', f'size {lw} {lh}', 1).replace(os.path.abspath(os.path.join(TEX, 'equipment', donor + '.png')), os.path.abspath(layer))
        lpx = os.path.join(SRC, name + suffix + '.px'); open(lpx, 'w').write(lscript)
        subprocess.run(['python3', PX, 'build', lpx, os.path.join(OUT, name + suffix + '.png')], check=True, stdout=subprocess.DEVNULL)
    print(name, s)
