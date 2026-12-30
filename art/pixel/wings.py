"""Pixel wings. The shoulder is the origin."""
import sys
import numpy as np
from blocks import *

W, TOP, H, D = 68, 52, 104, 14
CELL = (1, 1, .7)
X, Y = np.meshgrid(np.arange(W) + .5, np.arange(H) + .5 - TOP, indexing='ij')


def curve(points, n=80):
    """A smooth line through the points."""
    p = np.array(points, float)
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for i in range(1, len(p) - 2):
        t = np.linspace(0, 1, n, endpoint=False)[:, None]
        a, b, c, d = p[i - 1:i + 3]
        out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    return np.vstack([*out, p[-2:-1]])


def along(line):
    """For each pixel: how far along the line its nearest point is (0 to 1), how far away, and on which side."""
    step = np.r_[0, np.cumsum(np.hypot(*np.diff(line[:, :2], axis=0).T))]
    d2 = (X[..., None] - line[:, 0]) ** 2 + (Y[..., None] - line[:, 1]) ** 2
    i = d2.argmin(-1)
    t = np.gradient(line[:, :2], axis=0)
    side = np.sign((X - line[i, 0]) * t[i, 1] - (Y - line[i, 1]) * t[i, 0])
    return step[i] / step[-1], np.sqrt(d2.min(-1)), side, step[-1], i


class Wing:
    """Pictures one behind the other. Every one has a place in depth and lies on what was there before."""

    def __init__(self):
        self.g = Grid((0, -TOP, -D / 2 * CELL[2]), (W, H, D), CELL)
        self.tone = np.zeros((W, H, D))
        self.kind = np.zeros((W, H, D), int)
        self.ramps, self.lights = [], []

    def stuff(self, *hexes, light=None):
        """A ramp from dark to light, and how brightly each of its colours shines."""
        self.ramps.append(rgb(*hexes))
        self.lights.append(np.zeros(len(hexes)) if light is None else np.array(light, float))
        return len(self.ramps) - 1

    def lay(self, where, tone, kind, z, thick=1):
        for k in range(z, z + thick):
            self.g.full[..., k] |= where
            self.tone[..., k][where] = tone[where]
            self.kind[..., k][where] = kind[where] if np.ndim(kind) else kind

    def feather(self, root, tip, wide, bend, kind, z, tone=(.35, .8), notch=.0, vane=1.0, sharp=.70, thick=1, blunt=.5):
        """A broad vane with a shaft. tone is the light at its root and near its tip."""
        a, b = np.array(root, float), np.array(tip, float)
        d = b - a
        n = np.array([-d[1], d[0]])
        line = curve([a, a + d * .35 + n * bend * .8, a + d * .7 + n * bend, b])
        t, away, side, long, _ = along(line)
        half = wide * np.minimum(np.clip(t / .2 + .6, 0, 1), np.clip((1 - t) / (1 - sharp), 0, 1) ** blunt)
        inside = (away < half + .1) & ~((t >= 1) & (away > .8))
        s = np.where(half > 0, away / np.maximum(half, 1e-6), 1) * side
        # One half looks at the light. The other lies in the shade of the shaft.
        v = tone[0] + (tone[1] - tone[0]) * np.clip(t * 1.15, 0, 1) ** 1.2 + np.where(s > 0, .07, -.07)
        v += .13 * (away < .6) * (t < .8)
        # A few slanted cuts, further apart than wide, so that they read as barbs and not as noise.
        v -= .10 * vane * ((((t * long + away * .9) % 7.5) < 1.0) & (away > 1.0) & (t > .3) & (t < .85))
        # The rim that faces down is dark and the other light: that is what keeps feathers apart.
        rim = away > half - .9
        v = np.where(rim & (side <= 0), v - .26, np.where(rim, v + .10, v))
        if notch:
            inside &= ~((((t * long) % 8) < 1.3) & (away > half * (1 - notch)) & (t > .35) & (side < 0))
        self.lay(inside, np.clip(v, .02, .98), kind, z, thick)

    def limb(self, line, kind, z, thick, light=.62):
        """A round bone or arm. line has x, y and half its width."""
        c = curve(line)
        _, away, side, long, i = along(c)
        half = c[i, 2]
        s = np.clip(away / np.maximum(half, 1e-6), 0, 1) * side
        v = light + .30 * s - .30 * np.clip(-s, 0, 1) ** 2
        for k in range(thick):
            # Narrower towards the front and the back, which makes it round.
            r = half * np.sqrt(max(0, 1 - ((k - (thick - 1) / 2) / (thick / 2 + .25)) ** 2))
            self.lay(away < r + .1, np.clip(v, .03, .98), kind, z + k)

    def shade(self, amount=.22):
        """What lies deeper gets darker beside what lies on top of it, on both sides of the wing."""
        full = self.g.full
        for order in (1, -1):
            f = full[..., ::order]
            top = np.where(f.any(-1), D - 1 - f[..., ::-1].argmax(-1), -1)
            t = self.tone[..., ::order]
            for dx, dy, k in ((0, 1, 1), (0, 2, .6), (1, 1, .8), (-1, 1, .8), (1, 0, .5), (-1, 0, .5)):
                over = np.roll(np.roll(top, dx, 0), dy, 1) > top
                i, j = np.nonzero(over & (top >= 0))
                t[i, j, top[i, j]] -= amount * k * .5

    def done(self):
        g = self.g
        for k, (r, l) in enumerate(zip(self.ramps, self.lights)):
            on = g.full & (self.kind == k)
            i = np.clip((self.tone[on] * len(r)).astype(int), 0, len(r) - 1)
            g.color[on] = r[i]
            g.glow[on] = r[i] * l[i][:, None]
            g.dye[on] = True
        return g


def spread(a, b, n):
    return [np.array(a) + (np.array(b) - np.array(a)) * i / (n - 1) for i in range(n)]


def on_arm(arm, f):
    c = curve(arm)
    step = np.r_[0, np.cumsum(np.hypot(*np.diff(c[:, :2], axis=0).T))]
    return np.array([np.interp(f * step[-1], step, c[:, k]) for k in range(2)])


def fan(w, arm, tips, wide, bend, kind, z, start=.98, end=.12, **more):
    """Feathers from the hand to the shoulder, each a little lower in depth than the next."""
    n = len(tips)
    for i in range(n - 1, -1, -1):
        f = start + (end - start) * i / (n - 1)
        k = wide[i] if np.ndim(wide) else wide
        b = bend[i] if np.ndim(bend) else bend
        w.feather(on_arm(arm, f), tips[i], k, b, kind, z + i % 2, **more)


ARM = [(0, 3, 2.2), (6, -9, 2.9), (15, -20, 2.9), (27, -27, 2.4), (36, -27, 1.4)]


def arc(points, n):
    c = curve(points)
    step = np.r_[0, np.cumsum(np.hypot(*np.diff(c, axis=0).T))]
    return [np.array([np.interp(f * step[-1], step, c[:, k]) for k in range(2)]) for f in np.linspace(0, 1, n)]


def feathered(main, cover, limb, arm, long, mid, small, notch=0., size=(4.1, 3.6, 3.1), **more):
    """Three rows of feathers under a round arm. The two upper rows lie on both sides."""
    w = Wing()
    m, c, a = w.stuff(*main), w.stuff(*cover), w.stuff(*limb)
    fan(w, arm, arc(*long), size[0], -.10, m, 5, tone=(.12, .84), notch=notch, **more)
    for z in (3, 7):
        fan(w, arm, arc(*mid), size[1], -.10, c, z, tone=(.18, .84), notch=notch * .8, **more)
    for z in (1, 9):
        fan(w, arm, arc(*small), size[2], -.08, c, z, tone=(.34, .92), vane=.5, **more)
    w.limb(arm, a, 2, 10, .66)
    w.shade(.30)
    return w.done()


def angel():
    arm = [(0, 4, 2.6), (6, -8, 3.4), (14, -20, 3.5), (25, -29, 3.0), (35, -33, 1.8)]
    return feathered((0x7F8FC4, 0xA9B9E4, 0xCFDBF6, 0xEEF3FE, 0xFFFFFF, 0xFFFFFF), (0x93A3D4, 0xBBC9EE, 0xDEE7FB, 0xF6F9FF, 0xFFFFFF, 0xFFFFFF),
                     (0xA9B7DF, 0xD2DCF4, 0xF0F4FD, 0xFFFFFF, 0xFFFFFF), arm,
                     ([(60, -44), (63, -26), (58, -2), (46, 16), (31, 25), (15, 23)], 9),
                     ([(47, -35), (49, -19), (42, -2), (30, 9), (17, 13), (8, 10)], 8),
                     ([(40, -31), (38, -20), (30, -9), (19, -1), (8, 4)], 7))


def raven():
    arm = [(0, 3, 2.4), (6, -9, 3.0), (15, -19, 3.1), (27, -23, 2.5), (36, -20, 1.4)]
    return feathered((0x040408, 0x0A0B12, 0x11131D, 0x1A1D2D, 0x24293F, 0x363E5E), (0x06060B, 0x0C0E16, 0x141723, 0x1D2133, 0x2A304A, 0x434D74),
                     (0x08080E, 0x12141F, 0x1E2233, 0x2F3650, 0x4A5479), arm,
                     ([(62, -4), (57, 14), (48, 28), (36, 37), (22, 38), (10, 30)], 9),
                     ([(50, -6), (45, 7), (36, 17), (25, 21), (14, 21), (6, 15)], 8),
                     ([(42, -13), (36, -3), (27, 4), (17, 7), (7, 8)], 7), notch=.6, blunt=.8, sharp=.55)


def inside(points):
    """Which pixels lie in the outline, and how far every one is from it."""
    p = np.array(points, float)
    odd, d = np.zeros(X.shape, bool), np.full(X.shape, 1e9)
    for a, b in zip(p, np.roll(p, -1, 0)):
        e = b - a
        t = np.clip(((X - a[0]) * e[0] + (Y - a[1]) * e[1]) / max(1e-9, e @ e), 0, 1)
        d = np.minimum(d, np.hypot(X - a[0] - e[0] * t, Y - a[1] - e[1] * t))
        if e[1]:
            odd ^= ((a[1] > Y) != (b[1] > Y)) & (X < e[0] * (Y - a[1]) / e[1] + a[0])
    return odd, d


def leather(bone, skin, fingers, wrist, arm, hem, light=None, holes=(), claw=True, torn=0., soft=.0, knuckle=.8):
    """Long finger bones with skin between them that hangs in bows."""
    w = Wing()
    b, m = w.stuff(*bone), w.stuff(*skin, light=light)
    edges = [curve([wrist, *f]) for f in fingers]
    root = np.array(hem[-1], float)
    rng = np.random.default_rng(4)
    for i in range(len(edges)):
        one = edges[i]
        last = i + 1 == len(edges)
        two = np.linspace(wrist, root, 60) if last else edges[i + 1]
        if last:
            c = curve(arm)[:, :2]
            two = c[::-1]
        a, z = one[-1], root if last else two[-1]
        middle = (a + z) / 2 + (np.array(wrist) - (a + z) / 2) * hem[i]
        bow = curve([a, a + (middle - a) * .55 + (z - a) * .06, middle, z + (middle - z) * .55 + (a - z) * .06, z], 20)
        ragged = bow.copy()
        if torn:
            ragged += (rng.random((len(bow), 1)) ** 3 * torn) * (np.array(wrist) - bow) / 10
        shape = np.vstack([one, ragged, two[::-1] if not last else np.vstack([[root], c])])
        on, _ = inside(shape)
        d_hem = np.sqrt(((X[..., None] - bow[:, 0]) ** 2 + (Y[..., None] - bow[:, 1]) ** 2).min(-1))
        d_one = np.sqrt(((X[..., None] - one[:, 0]) ** 2 + (Y[..., None] - one[:, 1]) ** 2).min(-1))
        d_two = np.sqrt(((X[..., None] - two[:, 0]) ** 2 + (Y[..., None] - two[:, 1]) ** 2).min(-1))
        far = np.hypot(X - wrist[0], Y - wrist[1])
        # Folds run from the wrist to the hem. The skin sags between two bones and is thin and bright near its end.
        angle = np.arctan2(Y - wrist[1], X - wrist[0])
        fold = np.sin(angle * 34 + i) * .5 + np.sin(angle * 61 + far * .05) * .5
        sag = d_one / np.maximum(1e-6, d_one + d_two)
        v = .16 + .62 * np.clip(far / 52, 0, 1) ** 1.5 + .13 * fold * np.clip(far / 18, 0, 1) + .16 * (.5 - sag)
        v += .16 * (d_hem < 1.6) - .20 * (d_one < 3) - .10 * (d_two < 2.4) + soft
        for x, y, r in holes:
            q = np.hypot((X - x) * 1.25, Y - y) + .8 * np.sin(np.arctan2(Y - y, X - x) * 5)
            on &= q > r
            v += .2 * (q < r + 1.3)
        w.lay(on, np.clip(v, .02, .98), m, 6, 2)
    for i, f in enumerate(fingers):
        pts = [wrist, *f]
        w.limb([(*p, k) for p, k in zip(pts, (1.9, 1.75, 1.35, .25))], b, 4, 6, .56)
        for (x, y), k in zip(f[:2], (2.7, 2.2)):
            w.lay(np.hypot(X - x, Y - y) < k * knuckle, np.clip(.66 - .11 * ((Y - y) + (X - x) * .5) / k, 0, .98), b, 3, 8)
    w.limb(arm, b, 3, 8, .60)
    x, y = wrist
    w.lay(np.hypot(X - x, Y - y) < 3.4, .62 - .09 * ((Y - y) / 3.4) + .1 * ((x - X) / 3.4), b, 2, 10)
    if claw:
        w.limb([(x, y, 2.2), (x - 1.5, y - 6, 1.7), (x + 2.5, y - 11.5, .4)], b, 5, 4, .74)
    w.shade(.16)
    return w.done()


def devil():
    wrist = (25, -27)
    return leather((0x0B090C, 0x17131A, 0x261F2A, 0x3A303E, 0x574A5B, 0x7D6E80), (0x1C0206, 0x3D050C, 0x680A13, 0x9A111A, 0xCC1F20, 0xF2452C, 0xFF8A4A),
                   [[(44, -34), (57, -24), (62, -6)], [(41, -16), (50, 4), (52, 26)], [(33, -4), (37, 18), (35, 38)], [(23, 0), (22, 18), (17, 33)]], wrist,
                   [(0, 5, 2.6), (7, -10, 3.0), (15, -20, 2.7), (25, -27, 2.6)], [.40, .42, .40, .34, (2, 16)], holes=[(46, 2, 2.6), (43, 11, 1.7), (28, 17, 2.0)], torn=2.2)


def grave():
    """Only bones and what the moths left of the skin."""
    wrist = (24, -28)
    g = leather((0x4A4238, 0x7A6E5C, 0xA89B82, 0xD0C5AA, 0xEBE3CD, 0xFBF7EA), (0x0A0A0E, 0x121218, 0x1B1A24, 0x272534, 0x363348, 0x4A465F),
                [[(43, -36), (56, -27), (63, -9)], [(41, -17), (50, 2), (54, 23)], [(33, -5), (38, 16), (37, 37)], [(23, -1), (22, 17), (17, 34)]], wrist,
                [(0, 5, 2.4), (5, -9, 2.0), (13, -19, 2.0), (24, -28, 2.6)], [.62, .66, .64, .58, (3, 10)],
                holes=[(45, -14, 3.4), (39, 1, 4.2), (31, 5, 3.6), (18, -1, 3.8), (12, -5, 2.4), (47, 1, 2.2), (26, -9, 2.6), (30, 15, 2.6)], torn=5.5, knuckle=1.15)
    return g


def shard(w, a, b, wide, kind, z, tone, thick=2):
    """A long cut crystal: one half light, the other dark, with a bright edge."""
    a, b = np.array(a, float), np.array(b, float)
    t, away, side, long, _ = along(np.linspace(a, b, 60))
    half = wide * np.minimum(np.clip(t / .28, 0, 1), np.clip((1 - t) / .72, 0, 1)) + .15
    on = (away < half) & (t > 0) & (t < 1)
    v = tone + .26 * t + np.where(side > 0, .14, -.10) + .16 * (away > half - .9) * (side > 0) + .10 * (away < .5)
    w.lay(on, np.clip(v, .02, .98), kind, z, thick)


def astral():
    """Cut out of the light of a dying star. The pieces do not touch each other."""
    w = Wing()
    light = [.1, .2, .4, .6, .75, .8, .7]
    k = w.stuff(0x1A0B3D, 0x35177A, 0x5A2BC4, 0x8447F5, 0xB57CFF, 0xE0BAFF, 0xFFF6FF, light=light)
    c = w.stuff(0x2A0A4A, 0x5C1690, 0x9A2BD0, 0xD74CF0, 0xFF86EC, 0xFFC4F2, 0xFFFFFF, light=light)
    spine = arc([(4, 2), (9, -11), (19, -22), (32, -28), (42, -29)], 9)
    long = arc([(8, 30), (22, 38), (38, 33), (52, 16), (60, -6), (63, -28), (58, -44)], 9)
    mid = arc([(5, 15), (15, 20), (28, 16), (39, 3), (47, -13), (49, -27), (46, -37)], 9)
    for i, (s, t) in enumerate(zip(spine, long)):
        d = t - s
        shard(w, s + d * .40, t, 3.7, k, 5 + i % 2 * 2, .16)
    for i, (s, t) in enumerate(zip(spine, mid)):
        d = t - s
        shard(w, s + d * .16, s + d * .92, 3.1, c, 3 + i % 2 * 6, .30)
    for i in range(8):
        a, b = spine[i], spine[i + 1]
        shard(w, a, a + (b - a) * 1.25, 2.3, k, 4, .56, 6)
    # Small splinters between the long ones.
    rng = np.random.default_rng(3)
    for i in range(8):
        p = (long[i] + long[i + 1]) / 2 * (.80 + .10 * rng.random())
        d = p / np.linalg.norm(p) * 5
        shard(w, p - d * .5, p + d * .5, 1.1, c, 6, .62)
    w.shade(.06)
    return w.done()


def flame(w, a, b, wide, bend, kind, z, tone, seed, thick=1):
    a, b = np.array(a, float), np.array(b, float)
    d = b - a
    n = np.array([-d[1], d[0]])
    t0 = np.linspace(0, 1, 60)[:, None]
    line = a + d * t0 + n * (bend * np.sin(t0 * np.pi) + .055 * np.sin(t0 * 8 + seed) * t0)
    t, away, side, long, _ = along(line)
    half = wide * np.minimum(np.clip(t / .25 + .55, 0, 1), (1 - t) ** .8 * 1.25)
    half = half * (1 + .30 * np.sin(t * long * .55 + seed * 2 + side) * np.clip(t * 2, 0, 1))
    heat = tone - .62 * t ** .9 - .30 * np.clip(away / np.maximum(half, 1e-6), 0, 1) ** 1.6 + .05 * side
    w.lay((away < half) & (t < .995), np.clip(heat, .02, .98), kind, z, thick)


def packed(g):
    """Closes the gaps between the layers, where nobody can look in. That saves the game half of the surfaces."""
    n = g.full.shape[2]
    deep = np.arange(n)
    first = np.where(g.full, deep, n).min(2)
    last = np.where(g.full, deep, -1).max(2)
    for z in range(1, n):
        gap = ~g.full[:, :, z] & (first < z) & (z < last)
        for a in (g.color, g.glow, g.dye):
            a[:, :, z][gap] = a[:, :, z - 1][gap]
        g.full[:, :, z] |= gap
    return g


def ember():
    w = Wing()
    k = w.stuff(0x5A0A08, 0x9A1608, 0xD8330A, 0xF8620F, 0xFF9A1F, 0xFFD04A, 0xFFF3B0, light=[.25, .4, .55, .65, .7, .75, .75])
    dark = w.stuff(0x140A0A, 0x2A0F0C, 0x4C140C, 0x7A1D0C, 0xB5330E, 0xF06A18, 0xFFC050, light=[0, 0, .1, .2, .4, .6, .7])
    arm = [(0, 4, 2.2), (6, -9, 2.8), (15, -20, 2.7), (26, -27, 2.2), (36, -29, 1.2)]
    long = arc([(60, -46), (64, -22), (58, 4), (46, 24), (30, 34), (12, 30)], 11)
    mid = arc([(48, -38), (50, -17), (43, 2), (31, 14), (18, 18), (7, 14)], 10)
    small = arc([(40, -32), (37, -19), (29, -7), (18, 2), (7, 6)], 8)
    n = 10
    for i, t in enumerate(long):
        flame(w, on_arm(arm, .98 - .86 * i / n), t, 4.2, -.10, k, 5 + i % 2, .86, i * 1.7)
    for z in (3, 7):
        for i, t in enumerate(mid):
            flame(w, on_arm(arm, .98 - .88 * i / 9), t, 3.7, -.10, k, z + i % 2, 1.0, i * 2.3 + 1)
    for z in (2, 9):
        for i, t in enumerate(small):
            flame(w, on_arm(arm, .98 - .9 * i / 7), t, 2.9, -.08, k, z, 1.16, i * 1.3 + 2)
    w.limb(arm, dark, 3, 8, .34)
    w.shade(.05)
    return packed(w.done())


BUILD = {f.__name__: f for f in (angel, raven, devil, grave, astral, ember)}

if __name__ == "__main__":
    from look import picture, sheet
    pics = []
    names = sys.argv[1:] or list(BUILD)
    for name in names:
        g = BUILD[name]()
        save(f"../../core/src/main/resources/vista/sculpts/px-{name}.gz", g, cut=4, rows=16, polish=(.45, .3) if name == 'astral' else None)
        pics += [picture([g], scale=5)]
    sheet(pics, 2, "wings.png")
