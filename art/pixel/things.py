"""Pixel pieces for the head, the body and the feet. The head reaches from -8 to 8 and from -16 to 0, its face is at z = -8.
The body starts at y = 0, is 16 wide and 8 deep. A leg is 8 wide and ends at y = 24."""
import sys
import numpy as np
from blocks import *

LIGHT = np.array([-.35, -.80, -.48])


class Solid:
    def __init__(self, low, high, cell=1):
        size = [int(round((b - a) / cell)) for a, b in zip(low, high)]
        self.g = Grid(low, size, (cell,) * 3)
        self.x, self.y, self.z = (np.arange(n)[tuple(slice(None) if k == i else None for k in range(3))] * cell + low[i] + cell / 2 for i, n in enumerate(size))
        self.x, self.y, self.z = np.broadcast_arrays(self.x, self.y, self.z)
        self.cell = cell

    def lay(self, form, colors, base=.5, much=.34, light=None, detail=None, dye=True):
        """form tells the distance to a surface, detail adds to how light a place is."""
        at = (self.x, self.y, self.z)
        d = form(*at)
        e = .6
        n = np.stack([form(*(p + e * (k == i) for i, p in enumerate(at))) - form(*(p - e * (k == i) for i, p in enumerate(at))) for k in range(3)], -1)
        n /= np.maximum(1e-9, np.linalg.norm(n, axis=-1, keepdims=True))
        v = base + much * (n @ LIGHT) + (detail(*at, d) if detail else 0)
        c = rgb(*colors)
        i = np.clip((v * len(c)).astype(int), 0, len(c) - 1)
        shine = None if light is None else c[i] * np.array(light)[i][..., None]
        self.g.put(d < 0, c[i], shine, dye)

    def cut(self, form):
        off = form(self.x, self.y, self.z) < 0
        self.g.full &= ~off


def box(x0, y0, z0, x1, y1, z1, round_=0):
    c, h = np.array([x0 + x1, y0 + y1, z0 + z1]) / 2, np.array([x1 - x0, y1 - y0, z1 - z0]) / 2 - round_

    def form(x, y, z):
        q = [np.abs(p - m) - k for p, m, k in zip((x, y, z), c, h)]
        return np.sqrt(sum(np.maximum(k, 0) ** 2 for k in q)) + np.minimum(np.maximum(np.maximum(*q[:2]), q[2]), 0) - round_
    return form


def tube(points, mirror=False):
    """points has x, y, z and a radius. The second result tells how far along the nearest point is."""
    from wings import curve
    c = curve(points, 40)
    step = np.r_[0, np.cumsum(np.linalg.norm(np.diff(c[:, :3], axis=0), axis=1))]

    def near(x, y, z):
        x = np.abs(x) if mirror else x
        d = sum((p[..., None] - c[:, k]) ** 2 for k, p in enumerate((x, y, z)))
        return d.argmin(-1), np.sqrt(d.min(-1))

    def form(x, y, z):
        i, d = near(x, y, z)
        return d - c[i, 3]
    return form, lambda x, y, z: step[near(x, y, z)[0]] / step[-1], step[-1]


VIOLET = (0x1A0B3D, 0x35177A, 0x5A2BC4, 0x8447F5, 0xB57CFF, 0xE0BAFF, 0xFFF6FF)
GLOWS = [.2, .35, .5, .65, .75, .8, .7]
IRON = (0x08080C, 0x111219, 0x1D1F2A, 0x2D303F, 0x454A5E, 0x6A7189, 0x9CA4BC)
GOLD = (0x5A2E0A, 0x8E5310, 0xC47D18, 0xEBAA28, 0xFFD24A, 0xFFEE96, 0xFFFFE8)


def horns():
    s = Solid((-22, -42, -10), (22, -10, 10))
    form, far, long = tube([(5.0, -15, -1, 3.6), (8.8, -19.8, -1, 3.5), (15.4, -25, 0, 2.8), (16.5, -32, 1, 1.9), (13.5, -38.5, 1.5, .5)], True)
    s.lay(form, (0x08070C, 0x14121B, 0x231F2E, 0x373045, 0x544A66, 0x7B6F92), .50, .40,
          detail=lambda x, y, z, d: -.22 * ((far(x, y, z) * long % 4.2) < 1.1) * (far(x, y, z) < .62))
    glow = lambda x, y, z: np.maximum(form(x, y, z), .66 + .05 * np.sin(np.arctan2(z, np.abs(x) - 15) * 3) - far(x, y, z))
    s.lay(glow, VIOLET, .28, .16, GLOWS, lambda x, y, z, d: (far(x, y, z) - .62) * 1.5)
    # A plate at the root, where the horn comes out of the head.
    ring, _, _ = tube([(5.4, -15, -1, 4.7), (7.0, -18.6, -1, 4.4)], True)
    s.lay(lambda x, y, z: np.maximum(ring(x, y, z), np.abs(y + 17.0) - 1.1), IRON, .56, .34)
    s.cut(box(-8.6, -16.6, -8.6, 8.6, 4, 8.6))
    return s.g


def visor():
    s = Solid((-11, -14, -12), (11, -2, 5))
    shell = box(-9.8, -12, -10.6, 9.8, -4, 3.4)
    s.lay(shell, IRON, .34, .16, detail=lambda x, y, z, d: .30 * (((x * 1.0 + y * 1.4 + 30) % 26 < 3.2) & (z < -9)) + .12 * ((x + y * 1.4 + 24) % 26 < 1.6) + .16 * (y < -11) - .1 * (y > -5))
    s.cut(box(-8.7, -20, -8.7, 8.7, 5, 9))
    s.cut(lambda x, y, z: np.maximum(-(z + 6), -np.maximum(-(y + 9.6), y + 6.4)))
    # The frame stands out a little and carries one bright line.
    for y0, y1 in ((-13, -11.9), (-4.1, -3)):
        s.lay(box(-10.6, y0, -11.4, 10.6, y1, -5), IRON, .52, .24)
        s.cut(box(-8.7, -20, -8.7, 8.7, 5, 9))
    s.lay(lambda x, y, z: np.minimum(box(-11, -10, -7, -9.7, -6, -2)(x, y, z), box(9.7, -10, -7, 11, -6, -2)(x, y, z)), VIOLET, .5, .1, GLOWS)
    return s.g


FACES = {
    'open': ["................", "..##........##..", "..##........##..", "..##........##..", "..##........##..", "................"],
    'shut': ["................", "................", "................", ".####......####.", "................", "................"],
    'glad': ["................", "...#........#...", "..#.#......#.#..", ".#...#....#...#.", "................", "................"],
    'mean': ["................", ".##..........##.", ".####......####.", "..###......###..", "...##......##...", "................"],
    'love': [".#.#........#.#.", "#####......#####", "#####......#####", ".###........###.", "..#..........#..", "................"],
}


def face(name):
    def make():
        s = Solid((-9, -12, -11.6), (9, -4, -10.6))
        rows = FACES[name]
        on = np.zeros(s.g.full.shape, bool)
        for j, r in enumerate(rows):
            for i, k in enumerate(r):
                on[i + 1, j + 1, 0] = k == '#'
        c = rgb(0xC58BFF, 0xF1DDFF)
        tone = np.where((s.y < -8)[..., None], c[1], c[0])
        s.g.put(on, tone, tone * .9)
        return s.g
    return make


def headset():
    s = Solid((-14, -30, -13), (14, 1, 9))
    arch = box(-10.4, -18.8, -2, 10.4, -8, 2, .1)
    s.lay(arch, IRON, .45, .30, detail=lambda x, y, z, d: .22 * (np.abs(z) < 1) * (y < -18))
    s.cut(box(-8.9, -17.2, -9, 8.9, 5, 9))
    cup = lambda r, a, b: lambda x, y, z: np.maximum(np.hypot(y + 7.5, z) - r, np.maximum(a - np.abs(x), np.abs(x) - b))
    s.lay(cup(5.4, 8.7, 10), IRON, .24, .14)
    s.lay(cup(4.9, 10, 12), IRON, .48, .30)
    s.lay(lambda x, y, z: np.maximum(np.abs(np.hypot(y + 7.5, z) - 3.2) - .7, np.maximum(11.2 - np.abs(x), np.abs(x) - 12.6)), VIOLET, .62, .1, GLOWS)
    # Ears of a cat on the band.
    ear = lambda k, z0, z1: lambda x, y, z: np.maximum(np.maximum(np.abs(np.abs(x) - 6.2 - (y + 18) * -.10) * 1.7 + (-(y + 18.4)) * 1.0 - k, y + 18.2), np.maximum(z0 - z, z - z1))
    s.lay(ear(9.4, -1.6, 1.6), IRON, .46, .26)
    for z in (-2.6, 1.4):
        s.lay(ear(5.9, z, z + 1.2), VIOLET, .60, .0, GLOWS, lambda x, y, z, d: (y + 20) * .035)
    boom, _, _ = tube([(-11.4, -5, -3, .8), (-11.6, -1.5, -8, .8), (-10.4, -1.2, -10.6, .8), (-8.8, -1.6, -11.4, 1.0)])
    s.lay(boom, IRON, .55, .26)
    s.lay(lambda x, y, z: np.sqrt((x + 8.4) ** 2 + (y + 1.6) ** 2 + (z + 11.5) ** 2) - 1.4, VIOLET, .62, .1, GLOWS)
    return s.g


def chain():
    s = Solid((-9, -1, -8), (9, 18, -3), .5)
    from wings import curve
    c = curve([(-6.6, -.6), (-6.0, 3), (-3.6, 7.2), (0, 9.4), (3.6, 7.2), (6.0, 3), (6.6, -.6)], 60)
    step = np.r_[0, np.cumsum(np.hypot(*np.diff(c, axis=0).T))]
    d2 = (s.x[..., None] - c[:, 0]) ** 2 + (s.y[..., None] - c[:, 1]) ** 2
    i = d2.argmin(-1)
    off, at = np.sqrt(d2.min(-1)), step[i] / step[-1] * 13
    turn = at % 1 - .5
    even = at.astype(int) % 2 == 0
    link = step[-1] / 13
    # Links lie flat and stand on edge by turns.
    ring = np.abs(np.hypot(off, np.maximum(0, np.abs(turn) * link - .45)) - .85) - .42
    flat = np.maximum(ring, np.abs(s.z + 5.1) - .5)
    edge = np.maximum(np.maximum(off - .45, np.abs(turn) * link - 1.35), np.abs(s.z + 5.1) - 1.0)
    d = np.where(even, flat, edge)
    v = .56 + .34 * np.where(off > 0, np.sign(c[i, 1] - s.y), 0) * np.clip(off, 0, 1) + .12 * even - .1 * (s.z > -5)
    col = rgb(*GOLD)
    s.g.put(d < 0, col[np.clip((v * len(col)).astype(int), 0, len(col) - 1)], None, True)
    # What hangs from it: a dark sun in a ring of gold.
    r = lambda x, y: np.hypot(x, y - 13)
    s.lay(lambda x, y, z: np.maximum(np.hypot(x, y - 9.9) - .9, np.abs(z + 5.2) - .8), GOLD, .6, .3)
    s.lay(lambda x, y, z: np.maximum(np.abs(r(x, y) - 2.9) - .75, np.abs(z + 5.3) - 1.0), GOLD, .56, .34, detail=lambda x, y, z, d: .16 * np.sin(np.arctan2(y - 13, x) * 2 + 2.3))
    s.lay(lambda x, y, z: np.maximum(r(x, y) - 2.2, np.abs(z + 5.1) - .6), VIOLET, .34, .1, GLOWS, lambda x, y, z, d: .5 * (np.hypot(x + .7, y - 12.3) < .7) + .10 * (y > 13))
    return s.g


def lantern():
    s = Solid((-10, -3, 3), (10, 25, 20))
    post = lambda x, y, z: np.maximum(np.maximum(np.abs(np.abs(x) - 5.5) - 1, np.abs(np.abs(z - 11.5) - 4.5) - 1), np.maximum(3 - y, y - 19))
    s.lay(box(-7, 18, 5, 7, 21, 18), IRON, .46, .30, detail=lambda x, y, z, d: .16 * (y < 19))
    s.lay(box(-5.5, 21, 6.5, 5.5, 22.5, 16.5), IRON, .30, .2)
    s.lay(box(-7, 2, 5, 7, 4, 18), IRON, .46, .30, detail=lambda x, y, z, d: .16 * (y < 3))
    s.lay(box(-5, 0, 7, 5, 2, 16), IRON, .48, .30)
    s.lay(lambda x, y, z: np.maximum(np.abs(np.hypot(x, (y + .2) * 1.1) - 2.4) - .7, np.abs(z - 11.5) - .8), GOLD, .5, .3)
    s.lay(post, IRON, .52, .30)
    # Bars in the middle of three sides.
    s.lay(lambda x, y, z: np.maximum(np.minimum(np.maximum(np.abs(x) - .5, np.abs(z - 16.5) - .5), np.maximum(np.abs(np.abs(x) - 6) - .5, np.abs(z - 11.5) - .5)), np.maximum(3 - y, y - 19)), IRON, .42, .26)
    for y in (4.5, 17.5):
        s.lay(lambda x, y_, z: np.maximum(np.maximum(np.abs(np.maximum(np.abs(x) - 6, np.abs(z - 11.5) - 5)) - .5, np.abs(y_ - y) - .5), -1), GOLD, .5, .26)
    # Straps over the shoulders.
    s.lay(lambda x, y, z: np.maximum(np.maximum(np.abs(np.abs(x) - 5) - 1, np.abs(z - 4.5) - .5), np.maximum(-y, y - 20)), (0x20130C, 0x3A2416, 0x5B3A22, 0x80562F), .5, .2, dye=False)
    return s.g


def soul(k, n=6):
    """The fire inside of the lantern, one of n pictures that follow each other."""
    def make():
        s = Solid((-5, 4, 7), (5, 18, 16))
        a = 2 * np.pi * k / n
        lean = lambda y: np.clip(15 - y, 0, 12) / 12
        def form(x, y, z):
            h = lean(y)
            cx, cz = 1.1 * np.sin(a + h * 5) * h, .9 * np.cos(a + h * 4 + 1) * h
            r = 3.5 * np.clip((17.6 - y) / 3, 0, 1) ** .5 * np.clip(1.12 - h, 0, 1) ** .75 * (1 + .12 * np.sin(a * 2 + y))
            return np.hypot(x - cx, z - 11.5 - cz) - r
        eye = lambda x, y, z: (np.abs(np.abs(x) - 1.5) < .6) & (np.abs(y - 13) < 1.1) & (z > 11.5)
        s.lay(form, VIOLET, .86, .0, GLOWS, lambda x, y, z, d: -.46 * lean(y) - .10 * np.abs(x) / 3 - .8 * eye(x, y, z))
        return s.g
    return make


def fire(k, n=6, colors=(0x5A0A08, 0xA81A08, 0xE8400A, 0xFF7A14, 0xFFB52A, 0xFFE678, 0xFFFFE0)):
    """Flames around a foot, one of n pictures that follow each other."""
    def make():
        s = Solid((-7, 2, -7), (7, 26, 7))
        a = 2 * np.pi * k / n
        side = np.maximum(np.abs(s.x), np.abs(s.z))
        way = np.arctan2(s.z, s.x)
        # Tongues of their own height, each rising and falling at its own moment.
        high = 9 + 3.2 * np.sin(way * 5 + 1.3 + np.sin(a)) + 2.6 * np.sin(way * 9 - 2 * a) + 2.0 * np.sin(way * 3 + a + 2)
        up = 24.4 - s.y
        lick = up + 1.3 * np.sin(way * 7 + a + up * .5)
        on = (side > 4.3) & (side < 5.6 + .9 * np.sin(up * .5 + a + way * 2) * (up > 3)) & (lick < high) & (up > .6 * np.sin(way * 6 + a))
        # Loose sparks above.
        for i in range(5):
            w, h = 2 * np.pi * (i / 5 + .07 * i), (i * 3.1 + 11 * k / n * 1.0) % 11 + 9
            on |= (np.abs(s.x - np.round(5.4 * np.cos(w)) - .5) < .6) & (np.abs(s.z - np.round(5.4 * np.sin(w)) - .5) < .6) & (np.abs(up - np.round(h) - .5) < .6)
        v = np.clip(.88 - .86 * lick / np.maximum(high, 4), .05, .98)
        c = rgb(*colors)
        i = np.clip((v * len(c)).astype(int), 0, len(c) - 1)
        s.g.put(on, c[i], c[i] * np.array(GLOWS)[i][..., None])
        return s.g
    return make


# How much each piece reflects in high quality mode, and how much of its own colour is in it.
POLISH = {'chain': (.75, .9), 'visor': (.55, .1), 'headset': (.32, .3), 'lantern': (.5, .6), 'horns': (.22, .2)}

BUILD = {'horns': horns, 'visor': visor, 'headset': headset, 'chain': chain, 'lantern': lantern,
         **{f'face-{k}': face(k) for k in FACES}, **{f'soul-{k}': soul(k) for k in range(6)}, **{f'fire-{k}': fire(k) for k in range(6)}, **{f'soulfire-{k}': fire(k, colors=VIOLET) for k in range(6)}}

if __name__ == "__main__":
    from look import picture, sheet
    made = {}
    for name in sys.argv[1:] or BUILD:
        made[name] = BUILD[name]()
        save(f"../../core/src/main/resources/vista/sculpts/px-{name}.gz", made[name], polish=POLISH.get(name))
    show = lambda gs, t, box: picture(gs, t, 9, True, mirror=False, box=box)
    head, body = (-26, -44, 26, 8), (-26, -10, 26, 42)
    m = made
    def moved(g, x, y, z):
        h = Grid(g.low + (x, y, z), g.full.shape, g.cell); h.full, h.color, h.glow, h.dye = g.full, g.color, g.glow, g.dye
        return h
    feet = lambda k: [moved(m[f'fire-{k}'], -4, 24, 0), moved(m[f'fire-{(k + 2) % 6}'], 4, 24, 0)]
    if set(BUILD) <= set(m):
        sheet([show([m['horns']], 155, head), show([m['visor'], m['face-open']], 155, head), show([m['visor'], m['face-love']], 200, head),
               show([m['headset']], 155, head), show([m['chain']], 160, body), show([m['lantern'], m['soul-1']], 25, body),
               show(feet(0), 155, (-26, 8, 26, 60)), show(feet(3), 155, (-26, 8, 26, 60))], 3, 'things.png')
