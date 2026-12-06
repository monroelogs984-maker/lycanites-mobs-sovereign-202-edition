"""Creature palettes for generated textures: ramps sampled from a Lycanites creature texture (see part_textures.py)."""
import colorsys, os, sys
sys.path.insert(0, os.path.expanduser('~/.claude/skills/pixelart/scripts'))
import pngio

ENTITY = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'entity')



def _read_any(path):
    """pngio.read, converting interlaced PNGs through ImageMagick into a temp copy first (originals untouched)."""
    import pngio, subprocess, tempfile
    try:
        return pngio.read(path)
    except ValueError:
        tmp = tempfile.NamedTemporaryFile(suffix='.png', delete=False).name
        subprocess.run(['magick', path, '-interlace', 'none', 'PNG32:' + tmp], check=True)
        return pngio.read(tmp)


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


# Hand-picked ramps for creatures whose own colours don't carry one (pure red bodies go neon, flat cyan, low-contrast
# brown); same picks as part_textures.py OVERRIDES, keyed by creature.
OVERRIDES = {
    'rahovart': ['#1a0d0c', '#4a1410', '#8a2a1a', '#c47a52', '#eedcb8'],
    'amalgalich': ['#2a1018', '#6e1c2c', '#a83a3a', '#d2b898', '#f6efdc'],
    'pixen': ['#1a0b3a', '#4a2190', '#8a3fd0', '#d58ae8', '#fff0b0'],
    'aegis': ['#0d2430', '#1d5f78', '#2fa3c4', '#9fd9de', '#f3eccc'],
    'geist': ['#22252a', '#4e525a', '#868a8e', '#b8b8b0', '#ececdf'],
}


def stops(creature, targets=(28, 70, 115, 160, 210), saturate=1.0, entity_dir=ENTITY):
    """One stop per target luminance, coloured like the creature's pixels nearest that brightness (rescaled to hit
    it). saturate > 1 pushes colours towards Redux's vivid look. Returns None if the creature has no texture."""
    if creature in OVERRIDES and entity_dir == ENTITY:
        return OVERRIDES[creature]
    path = os.path.join(entity_dir, creature + '.png')
    if not os.path.exists(path):
        return None
    w, h, rows = _read_any(path)
    px = [p[:3] for row in rows for p in row if p[3] > 200]
    if not px:
        return None
    out = []
    for t in targets:
        near = sorted(px, key=lambda p: abs(lum(p) - t))[:max(8, len(px) // 50)]
        r, g, b = (sum(p[k] for p in near) / len(near) for k in range(3))
        hh, ll, ss = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
        r, g, b = (v * 255 for v in colorsys.hls_to_rgb(hh, ll, min(1.0, ss * saturate)))
        f = t / max(1.0, lum((r, g, b)))
        c = [r * f, g * f, b * f]
        if max(c) > 255:
            m = max(c)
            c = [v * 255 / m for v in c]
            short = t - lum(c)
            if short > 0:
                c = [v + (255 - v) * short / (255 - lum(c) + 1e-6) for v in c]
        out.append('#%02x%02x%02x' % tuple(max(0, min(255, int(v))) for v in c))
    return out
