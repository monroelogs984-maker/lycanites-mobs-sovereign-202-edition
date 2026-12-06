#!/usr/bin/env python3
"""Offline preview of creature-part mob armour (mirrors client/mobarmor/CreatureArmorRenderer's grouping + fit).
Renders front + side views of a standing player outline wearing all 4 pieces, textured from the creature texture.
Usage: armor_preview.py out.png creature [creature ...] [--assets DIR] (DIR = an assets/lycanitesmobs folder, e.g. Redux)"""
import math, os, sys
sys.path.insert(0, os.path.expanduser('~/.claude/skills/pixelart/scripts'))
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import pngio
from creature_palette import _read_any

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs')
if '--assets' in sys.argv:
    i = sys.argv.index('--assets'); ASSETS = sys.argv[i + 1]; del sys.argv[i:i + 2]

STRETCH = {'TASSET': 2.6, 'HEAD': 1.3, 'TORSO': 2.6, 'RARM': 2.5, 'LARM': 2.5, 'LEG': 2.5, 'BOOT': 2.0}
TARGETS = {'TASSET': ((0, 0.78, 0), (0.62, 0.5, 0.42)), 'HEAD': ((0, -0.27, 0), (0.62, 0.62, 0.8)), 'TORSO': ((0, 0.37, 0), (0.62, 0.82, 0.45)),
           'RARM': ((-0.06, 0.25, 0), (0.32, 0.78, 0.32)), 'LARM': ((0.06, 0.25, 0), (0.32, 0.78, 0.32)),
           'LEG': ((0, 0.34, 0), (0.3, 0.68, 0.3)), 'BOOT': ((0, 0.62, -0.02), (0.34, 0.3, 0.42))}
PIVOT = {'HEAD': (0, 0, 0), 'BODY': (0, 0, 0), 'RIGHT_ARM': (-5 / 16, 2 / 16, 0), 'LEFT_ARM': (5 / 16, 2 / 16, 0),
         'RIGHT_LEG': (-1.9 / 16, 12 / 16, 0), 'LEFT_LEG': (1.9 / 16, 12 / 16, 0)}
# player cubes (bone-local, blocks): for the grey outline
CUBES = {'HEAD': ((-4, -8, -4), (4, 0, 4)), 'BODY': ((-4, 0, -2), (4, 12, 2)), 'RIGHT_ARM': ((-3, -2, -2), (1, 10, 2)),
         'LEFT_ARM': ((-1, -2, -2), (3, 10, 2)), 'RIGHT_LEG': ((-2, 0, -2), (2, 12, 2)), 'LEFT_LEG': ((-2, 0, -2), (2, 12, 2))}

def any_in(n, *w): return any(x in n for x in w)

def load_obj(path):
    vs, vts, parts, cur = [], [], {}, 'default'
    for line in open(path, errors='ignore'):
        t = line.split()
        if not t: continue
        if t[0] in ('o', 'g'): cur = ' '.join(t[1:]) or 'default'
        elif t[0] == 'v': vs.append(tuple(map(float, t[1:4])))
        elif t[0] == 'vt': vts.append((float(t[1]), float(t[2])))
        elif t[0] == 'f':
            idx = []
            for c in t[1:]:
                s = c.split('/'); v = int(s[0]); vt = int(s[1]) if len(s) > 1 and s[1] else 0
                idx.append((v - 1 if v > 0 else len(vs) + v, (vt - 1 if vt > 0 else len(vts) + vt) if vt else None))
            for k in range(1, len(idx) - 1):
                parts.setdefault(cur, []).append((idx[0], idx[k], idx[k + 1]))
    return vs, vts, parts

def group(parts):
    names = list(parts)
    quad = any('leg' in n.lower() and 'front' in n.lower() for n in names)
    head, chest, legs, feet, body = {}, {}, {}, {}, []
    def add(m, b, n): m.setdefault(b, []).append(n)
    def sided(m, n, l, r, lb, rb):
        if l or not r: add(m, lb, n)
        if r or not l: add(m, rb, n)
    for n in names:
        ln = n.lower()
        if any_in(ln, 'effect', 'glow', 'aura', 'overlay', 'fire', 'flame', 'pulse', 'saddle', 'particle', 'light', 'shadowfire'): continue
        l, r = 'left' in ln, 'right' in ln
        ear = ln.startswith('ear') or any_in(ln, 'earleft', 'earright', 'leftear', 'rightear')
        if not any_in(ln, 'leg', 'foot', 'feet', 'paw') and (ear or any_in(ln, 'head', 'mouth', 'jaw', 'horn', 'eye', 'beak', 'snout', 'crown', 'hair', 'face', 'mask', 'antenna', 'mandible', 'hood')):
            add(head, 'HEAD', n)
        elif any_in(ln, 'foot', 'feet', 'paw', 'hoof', 'toe'): sided(feet, n, l, r, 'LEFT_LEG', 'RIGHT_LEG')
        elif any_in(ln, 'leg', 'thigh', 'shin', 'knee'):
            if quad and 'front' in ln: sided(chest, n, l, r, 'LEFT_ARM', 'RIGHT_ARM')
            else: sided(legs, n, l, r, 'LEFT_LEG', 'RIGHT_LEG')
        elif any_in(ln, 'arm', 'hand', 'claw', 'fist', 'pincer', 'shoulder'):
            if l or r: sided(chest, n, l, r, 'LEFT_ARM', 'RIGHT_ARM')
            else: body.append(n)
        else: body.append(n)
    tails = []
    if len(body) > 1 and any('tail' not in b.lower() for b in body):
        tails = [b for b in body if 'tail' in b.lower()]
        body = [b for b in body if 'tail' not in b.lower()]
    out = []
    if 'HEAD' in head: out.append(('HEAD', head['HEAD'], 'HEAD'))
    elif body and not legs and 'LEFT_ARM' not in chest: out.append(('HEAD', body, 'HEAD'))
    if body: out.append(('BODY', body, 'TORSO'))
    if 'RIGHT_ARM' in chest: out.append(('RIGHT_ARM', chest['RIGHT_ARM'], 'RARM'))
    if 'LEFT_ARM' in chest: out.append(('LEFT_ARM', chest['LEFT_ARM'], 'LARM'))
    if not legs and tails: out.append(('BODY', tails, 'TASSET'))
    for b in ('RIGHT_LEG', 'LEFT_LEG'):
        if b in legs: out.append((b, legs[b], 'LEG'))
        src = feet.get(b) or legs.get(b)
        if src: out.append((b, src, 'BOOT'))
    return out

def placements(vs, parts):
    res = []
    for bone, names, tgt in group(parts):
        pts = [vs[i[0]] for n in names for tri in parts[n] for i in tri]
        if not pts: continue
        mn = [min(p[k] for p in pts) for k in range(3)]; mx = [max(p[k] for p in pts) for k in range(3)]
        c = [(mn[k] + mx[k]) / 2 for k in range(3)]; sz = [max(0.01, mx[k] - mn[k]) for k in range(3)]
        stand = bone == 'BODY' and sz[2] > sz[1] * 1.4
        w, h, d = sz[0], (sz[2] if stand else sz[1]), (sz[1] if stand else sz[2])
        center, size = TARGETS[tgt]
        s0 = min(size[0] / w, size[1] / h, size[2] / d)
        k = STRETCH[tgt]
        s = (min(size[0] / w, s0 * k), min(size[1] / h, s0 * k), min(size[2] / d, s0 * k))
        res.append((bone, names, c, s, stand, center))
    return res

def xf(v, bone, c, s, stand, center):
    x, y, z = v[0] - c[0], v[1] - c[1], v[2] - c[2]
    if stand: y, z = -z, y
    y, z = -y, -z
    x, y, z = x * s[0] + center[0], y * s[1] + center[1], z * s[2] + center[2]
    p = PIVOT[bone]
    return (x + p[0], y + p[1], z + p[2])

def render(creature, W=150, H=170, S=64):
    obj = os.path.join(ASSETS, 'modelparts', 'entity', creature + '.obj')
    tex = os.path.join(ASSETS, 'textures', 'entity', creature + '.png')
    tw, th, trows = _read_any(tex)
    vs, vts, parts = load_obj(obj)
    pl = placements(vs, parts)
    views = []
    for view in ('front', 'side'):
        img = [[(40, 40, 46, 255)] * W for _ in range(H)]
        zb = [[1e9] * W for _ in range(H)]
        ox, oy = W / 2, 20 + 0.5 * S
        def proj(p):
            if view == 'front': return (ox - p[0] * S, oy + p[1] * S, p[2])
            return (ox + p[2] * S, oy + p[1] * S, -p[0])
        for bone, (a, b) in CUBES.items():  # player outline
            pv = PIVOT[bone]
            if bone == 'HEAD' or bone == 'BODY' or True:
                x0, y0, z0 = [a[k] / 16 + pv[k] for k in range(3)]; x1, y1, z1 = [b[k] / 16 + pv[k] for k in range(3)]
                for (px0, py0, _), (px1, py1, _) in [(proj((x0, y0, z0)), proj((x1, y1, z1)))]:
                    for yy in range(int(min(py0, py1)), int(max(py0, py1))):
                        for xx in range(int(min(px0, px1)), int(max(px0, px1))):
                            if 0 <= xx < W and 0 <= yy < H: img[yy][xx] = (78, 78, 88, 255)
        for bone, names, c, s, stand, center in pl:
            for n in names:
                for tri in parts[n]:
                    P = [proj(xf(vs[i[0]], bone, c, s, stand, center)) for i in tri]
                    UV = [vts[i[1]] if i[1] is not None and i[1] < len(vts) else (0, 0) for i in tri]
                    xs = [p[0] for p in P]; ys = [p[1] for p in P]
                    x0, x1 = max(0, int(min(xs))), min(W - 1, int(max(xs)) + 1); y0, y1 = max(0, int(min(ys))), min(H - 1, int(max(ys)) + 1)
                    (ax, ay, az), (bx, by, bz), (cx, cy, cz) = P
                    den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
                    if abs(den) < 1e-9: continue
                    for yy in range(y0, y1 + 1):
                        for xx in range(x0, x1 + 1):
                            px, py = xx + 0.5, yy + 0.5
                            l1 = ((by - cy) * (px - cx) + (cx - bx) * (py - cy)) / den
                            l2 = ((cy - ay) * (px - cx) + (ax - cx) * (py - cy)) / den
                            l3 = 1 - l1 - l2
                            if l1 < 0 or l2 < 0 or l3 < 0: continue
                            z = l1 * az + l2 * bz + l3 * cz
                            if z >= zb[yy][xx]: continue
                            u = l1 * UV[0][0] + l2 * UV[1][0] + l3 * UV[2][0]; v = l1 * UV[0][1] + l2 * UV[1][1] + l3 * UV[2][1]
                            tx = min(tw - 1, max(0, int(u * tw))); ty = min(th - 1, max(0, int((1 - v) * th)))
                            col = trows[ty][tx]
                            if col[3] < 128: continue
                            zb[yy][xx] = z; img[yy][xx] = col[:3] + (255,)
        views.append(img)
    return [a + b for a, b in zip(*views)], pl

if __name__ == '__main__':
    out, creatures = sys.argv[1], sys.argv[2:]
    rows = []
    for c in creatures:
        try:
            img, pl = render(c)
            print(c, [(p[0], len(p[1]), 'stand' if p[4] else '') for p in pl])
        except Exception as e:
            print(c, 'FAILED', e); continue
        rows.append(img)
    # tile horizontally, 2x upscale
    H = max(len(r) for r in rows); sheet = []
    for y in range(H):
        line = []
        for img in rows:
            line += [p for p in img[y] for _ in range(2)] + [(20, 20, 24, 255)] * 4
        sheet.append(line); sheet.append(list(line))
    pngio.write(out, sheet)
