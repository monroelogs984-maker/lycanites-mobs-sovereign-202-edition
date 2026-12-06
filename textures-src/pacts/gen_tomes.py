"""16x16 Pact Tome sprites, one per class: cover shaded per pixel on a hue-shifted ramp of the class colour (lit from
top-left), darker spine, cream page edges, gold corner studs and a glowing diamond emblem in the accent colour."""
import os, subprocess, sys
PX = os.path.expanduser('~/.claude/skills/pixelart/scripts')
sys.path.insert(0, PX)
import pngio
OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'item', 'pacts')

CLASSES = {  # cover colour, emblem accent
    'paladin': ('#A87A22', '#F4FBFF'), 'rogue': ('#5A2C78', '#D04070'), 'warlock': ('#7A1616', '#9AF070'),
    'pyromancer': ('#C8501A', '#FFD040'), 'frostcaller': ('#5A9AD8', '#FFFFFF'), 'warden': ('#6A5A3A', '#F0A030'),
    'stormcaller': ('#2E8A8A', '#FFF070'), 'venomancer': ('#3E7A2A', '#D8FF50'),
}
def ramp(hexc, n):
    out = subprocess.run(['python3', os.path.join(PX, 'px.py'), 'ramp', hexc, str(n)], capture_output=True, text=True).stdout.split()
    return [pngio.hexrgb(c) for c in out]

# x 2 = spine, 3..11 = cover, 12 = page edge; y 1 = top outline, 2..13 = cover, 14 = page bottom
def build(cover_hex, accent_hex):
    cover = ramp(cover_hex, 8)      # dark -> light
    accent = ramp(accent_hex, 6)
    pages = [pngio.hexrgb(c) for c in ('#8C7A5C', '#C8B890', '#EEE4C4')]
    gold = [pngio.hexrgb(c) for c in ('#7A5418', '#E0B040', '#FFF0A0')]
    outline = cover[0]
    img = pngio.blank(16, 16)
    for y in range(16):
        for x in range(16):
            c = None
            if 3 <= x <= 11 and 2 <= y <= 13:
                # per-pixel light from top-left plus a soft rounded edge
                t = 1 - ((x - 3) / 8 * 0.55 + (y - 2) / 11 * 0.45)
                edge = min(x - 3, 11 - x, y - 2, 13 - y)
                t = t * 0.75 + (0.25 if edge >= 1 else 0.05)
                c = cover[max(1, min(7, round(1 + t * 5.5)))]
            elif x == 2 and 2 <= y <= 13:
                c = cover[1] if y % 3 else cover[2]          # spine with bands
            elif x == 12 and 3 <= y <= 14:
                c = pages[2] if y % 2 else pages[1]          # page edge stripes
            elif y == 14 and 3 <= x <= 11:
                c = pages[1] if x % 2 else pages[0]
            elif (y == 1 and 2 <= x <= 11) or (x == 1 and 2 <= y <= 13) or (y == 14 and x == 2) or (x == 13 and 4 <= y <= 14) or (y == 15 and 3 <= x <= 12) or (x == 12 and y == 2):
                c = outline
            if c is not None:
                img[y][x] = c + (255,) if len(c) == 3 else c
    # gold corner studs
    for (x, y) in ((3, 2), (11, 2), (3, 13), (11, 13)):
        img[y][x] = gold[1]
    img[2][3] = gold[2]
    # emblem: diamond at (7, 7), radius 2, glowing centre
    for dy in range(-3, 4):
        for dx in range(-3, 4):
            d = abs(dx) + abs(dy)
            if d <= 3:
                x, y = 7 + dx, 7 + dy
                if d == 3:
                    img[y][x] = cover[1]                     # engraved rim
                else:
                    img[y][x] = accent[[5, 4, 2][d]]
    img[6][6] = accent[5]
    return img

for name, (cover, accent) in CLASSES.items():
    pngio.write(os.path.join(OUT, 'pact_tome_%s.png' % name), build(cover, accent))
print('ok')
