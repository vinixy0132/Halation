"""Cherry blossoms at night: silk with a branch and flowers that stand out from it. Everything is laid out flat first, on a
sheet that goes once around the head, and then pushed out of the cloth by as many quarter units as each place is high."""
from living import *

CELL = .25
LONG, TOP, TALL = 304, -15.0, 30          # the sheet in cells, 6 of them above the cloth and 4 below
KNOT = 47.5
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 - .47
SILK = rgb(0x060A1E, 0x090F2E, 0x0C1640, 0x112056, 0x1A3274, 0x2A4C98, 0x5079BE)
FINE = np.concatenate([[a, (2 * a + b) / 3, (a + 2 * b) / 3] for a, b in zip(SILK, SILK[1:])] + [SILK[-1:]])
BARK = rgb(0x0B0710, 0x1B1119, 0x33212B, 0x573C47, 0x8C7384)
ROSE = rgb(0x6A3A78, 0xA8568F, 0xDB7BA6, 0xEE9DBA, 0xF6C0D2, 0xFBE2EA)
HEART, STAMEN = rgb(0x9E2356)[0], rgb(0xFFE2A6)[0]
MOON = rgb(0x93A6D0, 0xB7C6E4, 0xD3DEF0, 0xEAEFF8)


class Sheet:
    """Flat places p along the cloth and y down it, both in units. Later things lie on earlier ones."""

    def __init__(self, long=LONG, tall=TALL, top=TOP, round_=True):
        self.i, self.j = np.meshgrid(np.arange(long), np.arange(tall), indexing='ij')
        self.p, self.y = (self.i + .5) * CELL, (self.j + .5) * CELL + top
        self.color, self.glow = np.zeros((long, tall, 3)), np.zeros((long, tall, 3))
        self.high = np.zeros((long, tall))
        self.way = long * CELL if round_ else 0
        self.edge = np.ceil((2.5 - np.abs(self.y + 11)) / CELL - .01) * CELL if round_ else np.full(self.p.shape, 9.)

    def off(self, p, y):
        d = self.p - p
        return ((d + self.way / 2) % self.way - self.way / 2 if self.way else d), self.y - y

    def lay(self, on, color, high=None, glow=0.):
        self.color[on] = color[on] if np.ndim(color) == 3 else color
        # Light is deeper in colour than what it falls on, so that it warms the petals and does not bleach them.
        g = self.color ** 2.4 * (np.asarray(glow)[..., None] if np.ndim(glow) == 2 else glow)
        self.glow[on] = g[on]
        if high is not None:
            self.high[on] = high[on] if np.ndim(high) == 2 else high

    def tone(self, colors, v, grain=1.):
        """Steps between the colours of a ramp, woven into each other where they meet."""
        n = len(colors) - 1
        return colors[np.clip(np.floor(v * n + .5 + grain * BAYER[self.i % 4, self.j % 4]), 0, n).astype(int)]


def turn_of(a):
    return (a + np.pi) % (2 * np.pi) - np.pi


def shade(s, on):
    """What stands out takes the moonlight from the places to its right and below, and so it reads against anything."""
    near = on | np.roll(on, 1, 0) | np.roll(on, 1, 1) | np.roll(on, 2, (0, 1)) | np.roll(on, -1, 0)
    s.color[near & ~on] *= .5


def flower(s, p, y, r, turn=0., flat=1., lean=0., high=2, light=0., glow=.44):
    """Five petals with a notch each. flat below 1 shows the flower from the side, tipped over in the direction lean."""
    dx, dy = s.off(p, y)
    c, n = np.cos(lean), np.sin(lean)
    a, b = (dx * c + dy * n) / flat, -dx * n + dy * c
    rho = np.hypot(a, b)
    on = np.zeros(rho.shape, bool)
    color, level = np.zeros((*rho.shape, 3)), np.zeros(rho.shape)
    for k in (0, 2, 4, 1, 3):
        way = turn + k * 2 * np.pi / 5
        d = turn_of(np.arctan2(b, a) - way)
        u, v = rho * np.cos(d) / r, rho * np.sin(d) / r
        wide = np.where(u < .62, .08 + .31 * np.sin(np.clip(u / .62, 0, 1) * np.pi / 2), .39 * np.sqrt(np.clip(1 - ((u - .62) / .42) ** 2, 0, 1)))
        petal = (u > 0) & (u < 1.02) & (np.abs(v) < wide) & ((r < 1.4) | (u < .84 + 1.6 * np.abs(v)))
        # The moon stands to the left and above: petals on that side are pale, the others turn to mauve.
        lit = np.cos(way + lean + 2.45)
        bright = .66 + .15 * lit + light - .17 * (u < .46) - .17 * (u < .31) + .11 * (u > .68)
        # A dark line where one petal lies on the next, or five of them would melt into one spot.
        bright = np.where((v > wide - .30 / r) & (u < .80), .30 + .10 * lit + light, bright)
        color[petal] = ROSE[np.clip((bright * 6).astype(int), 0, 5)][petal]
        level[petal] = (high - (r > 1.6) * (u < .40))[petal]
        on |= petal
    shade(s, on)
    s.lay(on, color, np.maximum(level, 1), glow)
    s.lay(rho < max(.17 * r, .3), HEART, high - 1, .2)
    if r > 1.9:
        for k in range(5):
            w = turn + (k + .5) * 2 * np.pi / 5
            ex, ey = .36 * r * np.cos(w) * flat, .36 * r * np.sin(w)
            s.lay((np.abs(dx - ex * c + ey * n) < .13) & (np.abs(dy - ex * n - ey * c) < .13), STAMEN, high, .5)
    s.lay((np.abs(dx) < .26) & (np.abs(dy) < .26), STAMEN, high, .5)


def bud(s, p, y, way, r=.8, high=2):
    """A closed flower at the end of its stalk, which points in the direction way."""
    dx, dy = s.off(p, y)
    u, v = dx * np.cos(way) + dy * np.sin(way), -dx * np.sin(way) + dy * np.cos(way)
    drop = (u > 0) & (u < 1.9 * r) & (np.abs(v) < r * .72 * np.sqrt(np.clip(np.sin(np.clip(u / (1.9 * r), 0, 1) ** .8 * np.pi), 0, 1)))
    s.lay((u > -1.6 * r) & (u <= .1) & (np.abs(v) < .16), BARK[3], 1)
    s.lay(drop, ROSE[np.clip(2 + (v < 0) * 1 + (u > r) * 1 - (v > .3 * r) * 1, 0, 5)], high, .3)
    s.lay(drop & (u < .55 * r), HEART * .8, high, .1)


def branch(s, points, seed=1):
    """points has p, y and how thick it is there. Straight pieces with bends in between, as old wood grows."""
    q = np.array(points, float)
    r = np.random.default_rng(seed)
    best, tone = np.full(s.p.shape, 9.), np.zeros(s.p.shape)
    way = 0
    for (p0, y0, t0), (p1, y1, t1) in zip(q[:-1], q[1:]):
        dx, dy = s.off(p0, y0)
        ex, ey = p1 - p0, y1 - y0
        long = np.hypot(ex, ey)
        k = np.clip((dx * ex + dy * ey) / long ** 2, 0, 1)
        ox, oy = dx - k * ex, dy - k * ey
        thick = t0 + (t1 - t0) * k
        d = np.hypot(ox, oy) / thick
        on = d < best
        grain = np.sin((way + k * long) * 2.3 + oy * 5 + r.random() * 6)
        best, tone = np.where(on, d, best), np.where(on, .42 - .5 * oy / thick + .10 * grain, tone)
        way += long
    on = best < 1
    s.lay(on, BARK[np.clip((tone * 5).astype(int), 0, 4)], 1)


def moon(s, p, y, r):
    dx, dy = s.off(p, y)
    seas = .5 * np.exp(-((dx - .4) ** 2 + (dy + .7) ** 2) / .7) + .45 * np.exp(-((dx + .8) ** 2 + (dy - .5) ** 2) / .5)
    rim = np.hypot(dx + .55, dy + .45) > r - .1
    s.lay((np.hypot(dx, dy) < r) & (s.edge > 0), MOON[np.clip(((.92 - seas - .28 * rim) * 4).astype(int), 0, 3)], 1, .3)


def silk(s, light):
    """light is 0 to 1. A twill so fine that it is only seen from close up, and folds that run to the knot."""
    near = np.clip(1 - far(s, KNOT) / 9, 0, 1)
    fold = np.cos((s.y + 11) * 3.1 + .5 * np.sin(s.p * .5))
    v = light + .03 * (((s.i + s.j) % 6) < 2) + .22 * near * fold
    s.lay(s.edge > 0, s.tone(FINE, v), 1. * ((fold > .35) & (near > .1)), np.clip(light - .5, 0, 1) * .35)


def hems(s):
    s.lay((s.edge > 0) & (s.edge <= .5), SILK[1], 1)
    s.lay((s.edge > 0) & (s.edge <= .25) & (s.y < -11), SILK[6], 1)
    s.lay((s.edge > .25) & (s.edge <= .5) & (s.y > -11), SILK[5], 1)


def far(s, p):
    return np.abs(s.off(p, 0)[0])


def branch_and_moon():
    """The branch comes out of the folds at the knot, is heavy at the left temple and ends in front of the moon."""
    s = Sheet()
    mx, my = 5.4, -11.2
    dx, dy = s.off(mx, my)
    light = .26 + .05 * (s.y + 11) / 2.5 + .50 * np.exp(-(np.hypot(dx * .8, dy * 1.2) / 5.5) ** 1.5) + .10 * np.exp(-(s.off(20, 0)[0] / 7) ** 2)
    # Mist in long flat banks, as old painters left it between things.
    for p, y, long, high in ((-6, -9.9, 8, .55), (-11, -11.2, 5, .45), (1.5, -12.6, 5, .4), (13, -12.4, 3.5, .4), (33, -9.4, 4.5, .5)):
        ox, oy = s.off(p, y)
        light = light + .13 * (np.abs(oy) < high * np.sqrt(np.clip(1 - (ox / long) ** 2, 0, 1)))
    silk(s, light)
    moon(s, mx, my, 1.9)
    branch(s, [(44, -8.0, 1.1), (40, -11.0, 1.0), (36.5, -11.9, .95), (32, -9.9, .9), (28.5, -11.2, .8), (24.5, -11.3, .75), (20.5, -9.8, .65),
               (16.5, -10.6, .55), (12.5, -9.9, .45), (8.6, -11.5, .36), (4.6, -10.8, .28), (1.8, -12.0, .22)])
    for q in ([(36.5, -11.9, .4), (34.2, -13.4, .3)], [(28.5, -11.2, .45), (26, -12.8, .28)], [(16.5, -10.6, .4), (15.2, -12.4, .26), (12.7, -12.5, .2)],
              [(8.6, -11.5, .3), (6.5, -9.9, .2)], [(55.4, -13.6, .5), (58.4, -11.8, .4), (61.6, -12.1, .3), (64.2, -10.8, .2)], [(58.4, -11.8, .3), (59.6, -9.8, .2)]):
        branch(s, q)
    for f in ((23.9, -12.5, 1.75, .3, .9, .2, 2, -.27, .3), (17.5, -12.8, 1.5, 1.0, .9, 2.6, 2, -.14, .4), (25.2, -9.8, 1.25, .8, .8, .9, 2, -.24, .3), (20.8, -10.8, 2.5, .1, 1, 0, 2, .03), (14.6, -10.4, 1.65, .32, 1, 0, 2, .02),
              (31.4, -10.6, 1.75, .2, 1, 0, 2, -.04), (38.4, -11.2, 1.3, .5, .8, 1., 2, -.10), (9.8, -11.2, 1.4, .1, 1, 0, 2, .02), (61.8, -11.6, 1.7, .5, .95, .4, 2, -.04)):
        flower(s, *f)
    for q in ((12.7, -12.5, 3.4, .6), (2.0, -11.9, 3.6, .8), (6.6, -10.0, 2.7, .55), (26.2, -12.5, 3.9, .7), (34.4, -13, 3.8, .7), (64.2, -10.8, .7, .75), (59.6, -9.9, 1.3, .6)):
        bud(s, *q)
    s.high[s.edge <= 0] = 0
    hems(s)
    return s


def around(s):
    """Wraps the sheet around the head. What is high reaches out in steps, and its walls are darker than its top."""
    g = Solid((-12, TOP, -12), (12, TOP + TALL * CELL, 13), CELL)
    x, z = g.x, g.z
    side = np.maximum(np.abs(x), np.abs(z))
    way = np.where((z < -9) & (np.abs(x) <= -z), np.clip(x + 9.5, 0, 18.99), np.where((x > 9) & (x >= np.abs(z)), np.clip(28.5 + z, 19, 37.99),
                   np.where(z > 9, np.clip(47.5 - x, 38, 56.99), np.clip(66.5 - z, 57, 75.99))))
    i, j = np.clip(np.floor(way / CELL).astype(int), 0, LONG - 1), np.clip(np.floor((g.y - TOP) / CELL + 1e-6).astype(int), 0, TALL - 1)
    out = np.floor((side - 9.5) / CELL + 1e-6).astype(int)
    on = (side > 9) & np.where(out < 0, s.edge[i, j] > 0, out < s.high[i, j])
    top = out >= s.high[i, j] - 1
    g.g.put(on, np.clip(s.color[i, j] * np.where(top, 1, .62)[..., None], 0, 1), np.clip(s.glow[i, j] * top[..., None], 0, 1))
    return g.g


def knot():
    """A lump of folded silk with one turn of the cloth wrapped over it."""
    g = Solid((-4, -15, 9), (4, -7, 13), CELL)
    x, y, z = g.x, g.y + 11, g.z
    lump = lambda x, y, z: (np.abs(x / 2.7) ** 3 + np.abs((y + 11) / 1.95) ** 3 + np.abs((z - 9.6) / 1.9) ** 3) ** (1 / 3) * 2 - 2
    wrap = lambda x, y, z: np.maximum((np.abs((x + .22 * (y + 11)) / 1.35) ** 5 + np.abs((y + 11) / 2.35) ** 5 + np.abs((z - 9.6) / 2.55) ** 5) ** .2 * 2 - 2, 9 - z)
    colors = (0x080E2A, 0x0C163E, 0x112055, 0x172C70, 0x20408F, 0x3058AE)
    g.lay(lump, colors, .40, .34, detail=lambda x, y, z, d: .20 * np.cos((y + 11) * 4.6 * (1 + .12 * np.abs(x))))
    g.lay(wrap, colors, .50, .36, detail=lambda x, y, z, d: .16 * np.cos((x + .22 * (y + 11)) * 5.2 + .5))
    g.g.full &= g.z > 9
    return g.g


def end(hand, long):
    """A straight strip that hangs down from y = 0. The mod draws it together at the knot and cuts it to a point, so that its
    hems stay smooth. The back is lined with plum."""
    s = Sheet(16, int(long / CELL), 0., False)
    x = s.p - 2
    e = np.minimum(2 - np.abs(x), long - s.y)
    fold = np.cos(x * 3.1) * np.clip(1 - s.y / 8, 0, 1)
    silk_ = .24 + .30 * np.clip(s.y / long, 0, 1) ** 1.5 + .22 * fold + .03 * (((s.i + s.j) % 6) < 2)
    s.lay(e > 0, s.tone(FINE, silk_), 0)
    if hand > 0:
        branch(s, [(.6, 5.6, .32), (1.7, 7.6, .3), (1.3, 9.4, .26), (2.6, 11.6, .2)])
        bud(s, 2.4, 8.0, -.5, .6, 1)
        flower(s, 1.7, 10.6, 1.6, .1, high=2)
        bud(s, 2.7, 11.8, 1.2, .6, 1)
    else:
        bud(s, 2.4, 9.8, 1.9, .7, 1)
    s.lay(e <= .25, SILK[5], 0)
    g = Solid((-2, 0, 0), (2, long, 1), CELL)
    out = np.floor(g.z / CELL + 1e-6).astype(int)
    high = s.high[:, :, None]
    lining = (out == 0)[..., None]
    g.g.put(out < 2 + high, np.where(lining, rgb(0x3D1A3A)[0], s.color[:, :, None] * np.where(out > high, 1, .62)[..., None]), s.glow[:, :, None] * (out > high)[..., None])
    return g.g


PETAL = ["bb.cc", "bbbcc", "abbbc", ".abb."]


def petal():
    return drawn_fine(PETAL, {'a': 0xD9709F, 'b': 0xF7B4CB, 'c': 0xFFE1EA}, .3, (-.625, -.625, -.125))


def drawn_fine(rows, colors, glow, low):
    """drawn from living.py with cubes half as large."""
    g = Solid(low, (low[0] + len(rows[0]) * CELL, low[1] + len(rows) * CELL, low[2] + CELL), CELL)
    for y, row in enumerate(rows):
        for x, k in enumerate(row):
            if k in colors:
                g.g.full[x, y], g.g.color[x, y], g.g.glow[x, y] = True, c(colors[k]), c(colors[k]) * glow
    return g.g


if __name__ == "__main__":
    folder = "../../core/src/main/resources/vista/sculpts/px-band-blossom"
    s = branch_and_moon()
    save(folder + ".gz", around(s), cut=8, deep=8, polish=(.25, .5))
    save(folder + "-knot.gz", knot(), polish=(.25, .5))
    for hand, long, side in ((1, 16.5, "left"), (-1, 13.5, "right")):
        save(f"{folder}-{side}.gz", end(hand, long), cut=8, rows=6, edge=6, polish=(.25, .5))
    save(folder + "-petal.gz", petal())
