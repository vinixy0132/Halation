"""The crown, the straw hat, the witch hat with its charm and the pointed part of the Santa hat. They sit on the head like
the hats in hats.py."""
import math
import numpy as np
from kit import *
from trim import *
from hats import sq, both, loop, around, side_of, ROUND, sheet, strands, brim, bow, star2, SILVER, GEM, THREADS, GILT, LEATHER, THREAD

scene = open_scene("Halation - Crowns")
GOLD = gold()
VELVET = painted("Velvet", rough=.55, gloss=.18, wear=.12, dye=1, shade=.8, corner=1.6, deep=.40)
PEARL = material("Pearl", 0xFFFBF4, 0xC8B4C4, metal=.1, rough=.12, gloss=.9, shade=.5, corner=.6)
RUBY = material("Ruby", 0xFF3C5E, 0x7A0420, metal=.2, rough=.05, gloss=1, wear=1, grain=.5, size=.8, corner=.5)
SAPPHIRE = material("Sapphire", 0x4A8CFF, 0x0A2490, metal=.2, rough=.05, gloss=1, wear=1, grain=.5, size=.8, corner=.5)
STRAW = painted("Fresh straw", rough=.55, gloss=.16, wear=.30, shade=.9, corner=.9, deep=.45)
SATIN = painted("Satin ribbon", rough=.3, gloss=.45, wear=.25, dye=1, shade=.85, corner=1.0, deep=.5)
FELT = painted("Witch felt", rough=.8, gloss=.06, wear=.35, dye=1, shade=.9, corner=1.5, deep=.42)
BRASS = material("Hat brass", 0xE2B052, 0x5A3210, metal=.95, rough=.22, gloss=.75, wear=.7, grain=.2, size=1.2, corner=.7)

SIDE = ROUND / 4


def across(x, z):
    """How far a place is from the middle of its side of the head, to the left and right."""
    return (side_of(x, z) + SIDE / 2) % SIDE - SIDE / 2


# ---------------------------------------------------------------- crown
def lis():
    """The outline of one side: a lily in the middle, a tall point on each corner and small points between them."""
    m = SIDE / 2
    lines = []
    for s in (-1, 1):
        lines.append([(m + s * a, b - 8, w) for a, b, w in ((.4, 5.2, .55), (1.5, 7.2, .85), (3.0, 9.1, .98), (4.35, 9.0, .72), (4.55, 7.9, .45), (3.9, 7.4, .28))])
        lines.append([(m + s * a, b - 8, w) for a, b, w in ((6.55, 4.2, 1.15), (6.55, 5.6, .80), (6.55, 7.4, .22))])
    lines.append([(m, b - 8, w) for b, w in ((4.6, .8), (7.4, 1.45), (9.2, 1.70), (11.2, 1.05), (13.6, .10))])
    lines.append([(m - 2.2, -1.85, .50), (m, -1.75, .58), (m + 2.2, -1.85, .50)])
    lines.append([(0, b - 8, w) for b, w in ((4.0, 2.5), (6.0, 1.5), (8.6, .85), (11.4, .20))])
    return Tile(SIDE, 16, lines, (), .03)


LIS = lis()
LEAFAGE = vine(SIDE / 3, 2.5, .13)


def crown():
    def form(x, y, z):
        q, t = across(x, z) + SIDE / 2, -14 - y
        cut = np.minimum(LIS(q, t - 8), t - 4.75)
        r = sq(x, z, 6) - 11.0
        puff = .42 * smooth(0, -1.1, cut) * smooth(4.4, 5.6, t)
        return both(np.maximum(cut, -t - .15), np.abs(r) - .42 - puff, .22)
    ob = volume("crown", form, (-12.6, -28.4, -12.6), (12.6, -13.6, 12.6), .11, GOLD, 40)
    x, y, z = (v.astype(float) for v in spots(ob))
    q, t = across(x, z) + SIDE / 2, -14 - y
    out = sq(x, z, 6) > 11.0
    d = LEAFAGE(q, (t - 2.42) * 1.0)
    cut = np.minimum(LIS(q, t - 8), 9)
    # Leaves stand on a sunken band, and a fine line follows the edge of every point.
    high = np.where((t > 1.05) & (t < 3.80), -.20 + .24 * smooth(.05, -.08, d), 0)
    high = high - .13 * smooth(.10, .04, np.abs(cut + .48)) * (t > 5.0)
    high = high - .16 * smooth(.16, .06, np.abs(np.abs(q - SIDE / 2) - .0)) * smooth(7.4, 8.4, t) * smooth(12.6, 11.6, t)
    relief(ob, high * out)
    ring = lambda w, up: loop(w, 6, -14 - up, 400)
    for name, w, up, r in (("low", 11.38, .28, .42), ("top", 11.38, 4.42, .36)):
        rope(name, ring(w, up), r, [GOLD, GOLD], True, .62, 8, up=(0, 1, 0))
    beads = ball("bead", (0, 0, 0), .20, GOLD, 7, 10)
    copies(beads, [np.column_stack([np.eye(3), p]) for up in (.95, 3.88) for p in loop(11.42, 6, -14 - up, 170)])
    pearl = ball("pearl", (0, 0, 0), .62, PEARL, 14, 20)
    where_ = []
    for k in range(4):
        b = TAU * k / 4
        n, along = np.array((math.sin(b), 0, -math.cos(b))), np.array((math.cos(b), 0, math.sin(b)))
        for s, kind in ((0, 0), (-6, 1), (6, 1)):
            at = n * 11.55 + along * s + np.array((0, -16.4, 0))
            brooch(at, along, (0, 1, 0), 1.75 if kind == 0 else 1.15, 1.45 if kind == 0 else 1.15, GOLD, RUBY if kind == 0 else SAPPHIRE, f"jewel {k} {s}")
        brooch(n * 11.75 + np.array((0, -23.0, 0)), along, (0, 1, 0), .72, 1.0, GOLD, RUBY, f"lily jewel {k}")
        where_ += [(n * 11.0 + along * s + np.array((0, -14 - h, 0)), r) for s, h, r in ((0, 14.0, 1.0), (-6.55, 7.9, .72), (6.55, 7.9, .72))]
        c = np.array((math.sin(b + TAU / 8), 0, -math.cos(b + TAU / 8)))
        where_.append((c * 11.0 / float(sq(c[0], c[2], 6)) + np.array((0, -26.2, 0)), 1.25))
    copies(pearl, [np.column_stack([np.eye(3) * r, p]) for p, r in where_])
    # A soft cap in eight puffs, drawn together under a gold button.
    def cap(x, y, z):
        a = np.arctan2(z, x)
        puff = .55 * np.abs(np.sin(4 * a)) ** .6 * smooth(1.0, 5.0, np.hypot(x, z)) * smooth(-14.5, -18, y)
        h = np.maximum(0, -14.5 - y) / (8.6 + puff)
        return np.maximum(((sq(x, z, 5) / (10.45 + .2 * puff)) ** 4 + h ** 2.6) ** .33 * 9 - 9, y + 15.6)
    ob = volume("cap", cap, (-11, -25, -11), (11, -13.8, 11), .14, VELVET, 60)
    x, y, z = (v.astype(float) for v in spots(ob))
    a = np.arctan2(z, x)
    seam = np.abs(np.sin(4 * a)) * np.hypot(x, z)
    n = cloud(a * 8, y * .5 + np.hypot(x, z) * .3, 201)
    nap = cloud(x * 5, z * 5 + y * 4, 202, 2)
    c = ramp(.5 + .5 * (n - .5) + .25 * (nap - .5) + .2 * smooth(0, 3, seam) - .1, (0, 0x32030C), (.4, 0x74081E), (.7, 0xA81434), (1, 0xDE3C5C))
    c = over(c, 0x22020A, .7 * smooth(.45, .05, seam))
    paint(ob, c)
    turned("button", (0, -22.7, 0), [(.3, 1.3), (-.1, 1.5), (-.5, 1.2), (-.8, .7)], GOLD, 40, (0, 1, 0), bump=lambda b: .10 * np.cos(b * 12))
    ball("button pearl", (0, -23.7, 0), .62, PEARL, 14, 20)


# ---------------------------------------------------------------- straw hat
def braid(row, v):
    """One braid beside the other: how high the straw stands and its colour. row counts them, v runs along in straws."""
    i = np.floor(row)
    f = row - i
    lean = np.where(f < .5, f, 1 - f) * 2.4
    k = v + lean + .5 * (i % 2)
    who = np.floor(k)
    g = k - who
    straw = np.sqrt(np.maximum(0, 1 - (2 * g - 1) ** 2))
    high = .10 * np.sin(PI * f) ** .6 + .09 * straw
    tone = np.sin(who * 91.7 + i * 47.3 + (f > .5) * 13.1) * 43758.5
    tone = tone - np.floor(tone)
    grain = cloud(k * 7, row * 1.3, 211, 2)
    c = ramp(.18 + .42 * tone + .38 * straw + .22 * (grain - .5), (0, 0x5A3A12), (.3, 0xA87428), (.55, 0xD8A84C), (.8, 0xF2D488), (1, 0xFFF0BE))
    c = over(c, 0x3E260A, .75 * smooth(.34, .05, straw) + .5 * smooth(.10, .02, np.minimum(f, 1 - f)))
    return high, c


def straw_edge(a):
    return 18.2 + .35 * np.cos(2 * a + .4) + .25 * np.cos(3 * a + 1)


def straw_brim():
    n, m = 150, 2300
    t, a = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, TAU, m, False), indexing='ij')
    hole = 8.15 / sq(np.cos(a), np.sin(a), 8)
    edge = straw_edge(a)
    r = hole + (edge - hole) * t
    row = (edge - r) / 1.02
    many = np.round(TAU * (18.2 - 1.02 * (np.floor(row) + .5)) / .50)
    h, c = braid(row, a / TAU * many)
    y = -14.35 - .22 * np.cos(2 * a) * t ** 2 - .30 * smooth(.75, 1, t)
    p = np.stack([r * np.cos(a), y, r * np.sin(a)], -1)
    up = p - np.stack([0 * h, h + .16, 0 * h], -1)
    low = p + np.stack([0 * h, h + .16, 0 * h], -1)
    ob = mesh("weave", np.concatenate([up.reshape(-1, 3), low[::-1].reshape(-1, 3)]), grid(2 * n, m, wrap_r=True, wrap_c=True), STRAW, 60)
    shade = smooth(12.6, 10.2, r)
    c = over(c, 0x6A4010, .35 * shade)
    paint(ob, np.concatenate([c.reshape(-1, 3), c[::-1].reshape(-1, 3)]))
    # The hem is wrapped with straw.
    q = np.linspace(0, TAU, 900, False)
    e = straw_edge(q)
    line = np.stack([e * np.cos(q), -14.35 - .22 * np.cos(2 * q) - .30 + 0 * q, e * np.sin(q)], 1)
    for i, ob in enumerate(rope("hem", line, .46, [STRAW] * 3, True, .42, 9, up=(0, 1, 0))):
        x, _, z = spots(ob)
        s = np.arctan2(z, x)
        paint(ob, ramp(.45 + .5 * cloud(s * 70, 0 * s + i, 213, 2) - .1, (0, 0x7A5018), (.5, 0xD2A046), (1, 0xFBE6A8)))
    rng = np.random.default_rng(6)
    loose = []
    for _ in range(60):
        b = rng.uniform(0, TAU)
        e = float(straw_edge(b)) - .1
        o = np.array((math.cos(b), 0, math.sin(b)))
        s = np.array((-math.sin(b), 0, math.cos(b)))
        k = np.linspace(0, 1, 6)[:, None]
        long = rng.uniform(.5, 1.5)
        loose.append(o * e + (0, -14.75, 0) + (o * .8 + s * rng.uniform(-1, 1) + np.array((0, rng.uniform(-.4, .4), 0))) * long * k)
    ob = strands("loose", loose, .055, STRAW)
    paint(ob, np.tile(ramp(np.array([.8]), (0, 0xD2A046), (1, 0xFBE6A8)), (len(ob.data.vertices), 1)))


def straw_brim_shape():
    a = np.linspace(0, TAU, 36, False)
    rows = []
    for t, y in ((0, -.30), (.5, -.30), (.93, -.30), (1.02, 0), (.93, .30), (.5, .30), (0, .30)):
        hole = 8.15 / sq(np.cos(a), np.sin(a), 8)
        r = hole + (straw_edge(a) + .3 - hole) * min(t, 1.0)
        k = min(t, 1)
        rows.append(np.stack([r * np.cos(a), -14.35 + y - .22 * np.cos(2 * a) * k ** 2 - .30 * float(smooth(.75, 1, k)), r * np.sin(a)], 1))
    mesh("brim", np.concatenate(rows), grid(7, 36, wrap_r=True, wrap_c=True), STRAW, 60)


HEAD = [(10.45, -13.9, 7), (10.4, -16, 6.6), (10.2, -20, 5.6), (9.8, -23.0, 4.6), (8.7, -24.8, 3.7), (6.6, -25.4, 3.0), (3.2, -25.0, 2.5), (.05, -24.7, 2)]


def straw_top():
    n, m = 330, 1700
    q = curve(HEAD, n)
    far = np.concatenate([[0], np.cumsum(np.hypot(np.diff(q[:, 0]), np.diff(q[:, 1])))])
    q = np.stack([np.interp(np.linspace(0, far[-1], n), far, q[:, k]) for k in range(3)], 1)
    a = np.linspace(0, TAU, m, False)
    r = q[:, 0][:, None] / sq(np.cos(a)[None], np.sin(a)[None], q[:, 2][:, None])
    y = np.repeat(q[:, 1][:, None], m, 1)
    row = np.linspace(0, far[-1], n)[:, None] / 1.02 * np.ones(m)
    mid = np.interp((np.floor(row) + .5) * 1.02, np.linspace(0, far[-1], n), q[:, 0])
    many = np.maximum(3, np.round(TAU * mid * 1.08 / .50))
    h, c = braid(row, a[None] / TAU * many)
    p = np.stack([r * np.cos(a), y, r * np.sin(a)], -1)
    way = np.gradient(q[:, :2], axis=0)
    way /= np.linalg.norm(way, axis=1, keepdims=True)
    out = np.stack([-way[:, 1][:, None] * np.cos(a), np.repeat(way[:, 0][:, None], m, 1), -way[:, 1][:, None] * np.sin(a)], -1)
    ob = mesh("weave", (p + out * h[..., None]).reshape(-1, 3), grid(n, m, wrap_c=True), STRAW, 60)
    paint(ob, over(c, 0x6A4010, .4 * smooth(-19.2, -18.0, y)).reshape(-1, 3))
    # A satin ribbon with soft creases, tied in a bow behind the head.
    v, a = np.meshgrid(np.linspace(0, 1, 60), np.linspace(0, TAU, 900, False), indexing='ij')
    crease = cloud(np.cos(a) * 4 + 6, v * 2.6 + np.sin(a) * 4, 221)
    fold = .16 * np.sin(v * 3 * PI + 3 * crease + 1) + .20 * (crease - .5)
    w = 10.95 + fold - .10 * np.abs(2 * v - 1) ** 6
    k = 1 / sq(np.cos(a), np.sin(a), 6.4)
    ob = sheet("ribbon", np.stack([w * k * np.cos(a), -14.35 - 3.7 * v, w * k * np.sin(a)], -1), .22, SATIN, True)
    c = ribbon_tones(v, crease)
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    satin_bow((0, -16.4, 11.7))
    sunflower_at((-7.2, -19.2, -11.3), (1, .05, .08), (0, 1, -.10), .95)


def ribbon_tones(v, crease):
    c = ramp(.50 + 1.0 * (crease - .5) + .12 * np.sin(v * 3 * PI + 3 * crease + 1), (0, 0x4E0616), (.4, 0x9A1430), (.7, 0xC82C48), (1, 0xF0667A))
    c = over(c, 0x5E0A1E, .55 * smooth(.055, .03, np.abs(np.abs(v - .5) - .42)))
    return over(c, 0xFFB0B8, .30 * smooth(.62, .75, crease))


def satin_bow(at):
    """Two loops and a knot, seen from behind the head."""
    at = np.asarray(at, float)
    for s in (-1, 1):
        u, v = np.meshgrid(np.linspace(0, 1, 150), np.linspace(-1, 1, 60), indexing='ij')
        # Out along the front of the loop and back behind it.
        x = s * 4.9 * np.sin(PI * u) ** .8 * (1 - .10 * v ** 2)
        z = .85 * np.sin(TAU * u) * (.6 + .4 * np.sin(PI * u)) + .5 * np.sin(PI * u)
        high = .55 + 1.75 * np.sin(PI * u) ** .7
        crease = cloud(u * 5 + 3, v * 3 + s * 7, 223)
        y = v * high + .7 * np.sin(PI * u) + .22 * np.sin(v * 7 + u * 4) * (1 - np.sin(PI * u))
        ob = sheet(f"loop {s}", np.stack([x, y, z + .25 * np.sin(v * 5 + 2 * crease) * (1 - .6 * np.sin(PI * u))], -1) + at, .20, SATIN)
        paint(ob, np.concatenate([ribbon_tones(v * .5 + .5, crease).reshape(-1, 3)] * 2))
    ob = volume("knot", lambda x, y, z: np.maximum(egg(x - at[0], y - at[1], z - at[2] - .5, 1.25, 1.5, 1.05), -9) + .10 * np.sin((x - at[0]) * 5 + .4 * np.sin(y * 2)), at - 2.2, at + 2.6, .07, SATIN)
    x, y, z = (v.astype(float) for v in spots(ob))
    paint(ob, ramp(.5 + .5 * np.sin((x - at[0]) * 5 + .4 * np.sin(y * 2)) * -.6, (0, 0x4E0616), (.5, 0xB02040), (1, 0xF0667A)))


PETAL = painted("Petal", rough=.55, gloss=.14, wear=.2, dye=0, shade=.65, corner=.7, deep=.55)
SEED = painted("Seeds", rough=.6, gloss=.2, wear=.4, shade=.9, corner=.5, deep=.4)


def sunflower_at(at, turn, down, size):
    """Three rings of petals around a heart of seeds in spirals. It looks towards -z before it is turned."""
    m = place(at, turn, down, size)

    def put(p):
        return p @ m[:, :3].T + m[:, 3]
    rng = np.random.default_rng(23)
    for ring, (count, long, wide, lift) in enumerate(((17, 4.5, 1.05, .15), (16, 4.1, .98, .45), (14, 3.3, .80, .80))):
        for k in range(count):
            a = TAU * (k + .5 * (ring % 2)) / count + rng.normal(0, .05)
            v, u = np.meshgrid(np.linspace(0, 1, 40), np.linspace(-1, 1, 17), indexing='ij')
            l = long * rng.uniform(.9, 1.06)
            # An exact point can turn a petal inside out.
            w = np.maximum(.045, wide * np.sin(PI * np.clip(v, 0, 1) ** .72) ** .75 * (1 - .15 * v))
            r = 1.2 + (l - 1.2) * v
            tilt = rng.normal(0, .10)
            z = -lift * (1 - v) ** 1.2 - .35 * np.sin(PI * v) + .55 * v ** 2 * rng.uniform(.2, 1.2) + .30 * np.abs(u) ** 1.5 * -np.sin(PI * v) + tilt * u * w
            side = u * w
            p = np.stack([r * math.cos(a) - side * math.sin(a), r * math.sin(a) + side * math.cos(a), z], -1)
            ob = sheet(f"petal {ring} {k}", put(p), .10 * size, PETAL)
            vein = .5 + .5 * np.cos(u * 16)
            c = ramp(v + .08 * rng.normal(), (0, 0xB8560A), (.28, 0xF0920E), (.6, 0xFFC124), (1, 0xFFE468))
            c = over(c, 0xC86A08, .35 * vein * (1 - v))
            c = over(c, 0xFFF3A8, .25 * smooth(.3, 0, np.abs(u)) * v)
            paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    n = 420
    i = np.arange(n)
    r, a = 1.95 * np.sqrt((i + .5) / n), i * 2.39996
    dome = -.95 + .30 * (r / 1.95) ** 2 - .18 * smooth(.9, .4, r / 1.95) * -1
    one = ball("seed", (0, 0, 0), (.105, .15, .13), SEED, 5, 7)
    paint(one, np.tile((.30, .17, .08), (len(one.data.vertices), 1)))
    mats = []
    for q, b, d in zip(r, a, dome):
        e = np.array([[math.sin(b), math.cos(b), 0], [-math.cos(b), math.sin(b), 0], [0, 0, 1.]])
        s = np.column_stack([e, (q * math.cos(b), q * math.sin(b), d)])
        mats.append(np.column_stack([m[:, :3] @ s[:, :3], put(s[:, 3])]))
    copies(one, mats)
    v, b = np.meshgrid(np.linspace(0, 1, 20), np.linspace(0, TAU, 50, False), indexing='ij')
    ob = mesh("heart", put(np.stack([2.1 * v * np.cos(b), 2.1 * v * np.sin(b), -.80 + .55 * v ** 3], -1)).reshape(-1, 3), grid(20, 50, wrap_c=True), SEED, 60)
    paint(ob, ramp(v, (0, 0x5A3210), (.4, 0x2A1408), (1, 0x7A4410)).reshape(-1, 3))


def straw_top_shape():
    a = np.linspace(0, TAU, 32, False)
    q = curve(HEAD, 14)
    pts = np.concatenate([np.stack([(w + .22) / sq(np.cos(a), np.sin(a), k) * np.cos(a), 0 * a + y - .18 * (w < 9), (w + .22) / sq(np.cos(a), np.sin(a), k) * np.sin(a)], 1) for w, y, k in q])
    mesh("top", pts, grid(14, 32, wrap_c=True), STRAW, 60)
    b = np.linspace(0, TAU, 32, False)
    k = 1 / sq(np.cos(b), np.sin(b), 6.4)
    rows = [np.stack([w * k * np.cos(b), 0 * b + y, w * k * np.sin(b)], 1) for w, y in ((10.5, -14.2), (11.18, -14.3), (11.18, -18.1), (10.5, -18.2))]
    mesh("ribbon", np.concatenate(rows), grid(4, 32, wrap_c=True), SATIN, 60)
    volume("bow", lambda x, y, z: np.minimum(egg(np.abs(x) - 3.0, y + 15.9, z - 12.3, 2.5, 2.4, 1.15), egg(x, y + 16.4, z - 12.3, 1.5, 1.7, 1.2)), (-6, -19.5, 10.5), (6, -13, 14.2), .3, SATIN)
    m = place((-7.2, -19.2, -11.3), (1, .05, .08), (0, 1, -.10), .95)
    n = 34
    c = TAU * np.arange(n) / n
    r = np.where(np.arange(n) % 2 == 0, 4.75, 4.1)
    rows = []
    for w, z in ((0, -1.15), (.42, -1.05), (.78, -.62), (1, .15), (.9, .50), (.3, .35)):
        rows.append(np.stack([w * r * np.cos(c), w * r * np.sin(c), 0 * c + z], 1) @ m[:, :3].T + m[:, 3])
    mesh("flower", np.concatenate(rows), grid(6, n, wrap_c=True, caps=True), PETAL, 60)


def ribbon_end():
    """One end of the ribbon: it hangs down from y = 0 and is cut like a swallow's tail."""
    v, u = np.meshgrid(np.linspace(0, 1, 260), np.linspace(-1, 1, 70), indexing='ij')
    crease = cloud(u * 2 + 4, v * 5, 225)
    x = u * (1.6 + 1.2 * v ** .8) + .35 * np.sin(v * 5)
    y = 16.2 * v - 2.0 * v ** 8 * (1 - np.abs(u)) * 1.0
    z = .22 * np.sin(u * 4 + v * 5) + .14 * np.sin(u * 9 + 2 * crease)
    ob = sheet("end", np.stack([x, y, z], -1), .16, SATIN)
    paint(ob, np.concatenate([ribbon_tones(u * .5 + .5, crease).reshape(-1, 3)] * 2))


def ribbon_end_shape():
    v, u = np.meshgrid(np.linspace(0, 1, 12), np.array((-1, -.5, 0, .5, 1)), indexing='ij')
    p = np.stack([u * (1.65 + 1.2 * v ** .8) + .35 * np.sin(v * 5), 16.25 * v - 2.0 * v ** 8 * (1 - np.abs(u)), .22 * np.sin(u * 4 + v * 5)], -1)
    sheet("end", p, .30, SATIN)


# ---------------------------------------------------------------- witch hat
def witch(ob, tone=0.0, seed=231):
    """Old felt: fibres in every direction, rubbed light on the edges and darker in the folds."""
    x, y, z = (v.astype(float) for v in spots(ob))
    n = cloud(x * .5 + y * .3, z * .5 + y * .4, seed)
    f = cloud(x * 4 + z * 3, y * 5 + z * 2, seed + 1, 2)
    g = cloud(x * 9, z * 9 + y * 7, seed + 2, 2)
    c = ramp(.45 + tone + .7 * (n - .5) + .30 * (f - .5) + .25 * (g - .5), (0, 0x0E0720), (.35, 0x231249), (.65, 0x3F2478), (1, 0x7050B4))
    return paint(ob, c), c


def witch_edge(a):
    return 17.4 + .55 * np.cos(2 * a + .5) + .45 * np.cos(3 * a + 2) + .20 * np.cos(5 * a)


def witch_high(x, z):
    a, r = np.arctan2(z, x), np.hypot(x, z)
    return -14.45 + (.22 * np.cos(3 * a + 1) - .25) * smooth(11, 17, r)


def moon(u, w, r):
    return np.maximum(np.hypot(u, w) - r, r * .86 - np.hypot(u - r * .46, w + r * .14))


def witch_brim():
    ob = brim("brim", witch_edge, witch_high, FELT, .30, 8.2, .11)
    witch(ob)
    x, y, z = (v.astype(float) for v in spots(ob))
    a, r = np.arctan2(z, x), np.hypot(x, z)
    e = witch_edge(a)
    s = a / TAU * 14
    i = np.round(s)
    u, w = (s - i) * TAU * 14.4 / 14, r - (e - 3.2)
    k = i % 14
    big = np.where(k % 2 == 0, star2(u, w, 1.10, .42, 5), moon(u, w, 1.0))
    # Small stars and a thread that links them all.
    t = s - np.floor(s) - .5
    small = np.hypot(t * TAU * 14.4 / 14, w - .9 * np.where(np.floor(s) % 2 == 0, 1, -1)) - .20
    link = np.abs(w - .9 * np.sin(s * PI) * np.sin(s * TAU) * .8) - .055
    link = np.where(np.minimum(big, small) < .45, 9, link)
    lines = np.minimum(np.abs(r - (e - 1.35)) - .10, np.abs(r - (e - 5.2)) - .10)
    top = y < witch_high(x, z)
    d = np.where(top, np.minimum.reduce([big, small, link, lines]), 9)
    relief(ob, .10 * smooth(.04, -.10, d))
    inlay(ob, THREADS, -d)
    q = np.linspace(0, TAU, 500, False)
    e = witch_edge(q)
    line = np.stack([e * np.cos(q), witch_high(e * np.cos(q), e * np.sin(q)), e * np.sin(q)], 1)
    rope("hem", line, .50, [SILVER, FELT_CORD, FELT_CORD], True, .42, 8, up=(0, 1, 0))


FELT_CORD = material("Hat cord", 0x6A46B8, 0x1E0E44, rough=.6, gloss=.15, wear=.4, dye=1, grain=.2, size=2, corner=.6)
CONE = [(10.45, 0, 6.5), (10.3, -3, 6), (9.7, -6.5, 5), (8.6, -10.5, 4), (7.0, -15, 3), (5.3, -19.5, 2.4), (3.7, -24, 2.1), (2.1, -28.4, 2), (.9, -31.4, 2), (.12, -32.6, 2)]


def cone_grid(points, n, m, creases):
    """A pointed hat that has been worn for years: rings of creases that lean and do not close."""
    q = curve(points, n)
    a = np.linspace(0, TAU, m, False)
    y = np.repeat(q[:, 1][:, None], m, 1)
    r = q[:, 0][:, None] / sq(np.cos(a)[None], np.sin(a)[None], np.maximum(2, q[:, 2])[:, None])
    h = np.zeros_like(r)
    for at, deep, lean, turn, wide in creases:
        d = y - at - lean * np.sin(a + turn) - .5 * np.sin(2 * a + turn * 2)
        much = .45 + .55 * np.cos(a - turn * 1.7) ** 2
        h = h + deep * much * (np.exp(-(d / wide) ** 2) - 1.35 * np.exp(-((d - wide * 1.25) / (wide * .55)) ** 2))
    r = np.maximum(.02, r + h * smooth(0, 2.5, r))
    return np.stack([r * np.cos(a), y, r * np.sin(a)], -1), np.repeat(a[None], n, 0), h


WITCH_FOLDS = [(-9.0, .75, 1.1, .4, 1.3), (-13.6, .95, 1.4, 2.2, 1.25), (-17.6, 1.0, 1.3, 4.1, 1.1), (-21.2, .95, 1.1, 5.6, .95), (-24.4, .75, .9, 1.4, .8), (-27.2, .5, .7, 3.4, .6)]
SKY = [(4.35, -8.6, 1.15, 0), (4.95, -10.6, .62, 1), (5.45, -8.8, .75, 1), (3.75, -11.4, .60, 1), (4.15, -14.0, .72, 1), (4.75, -15.6, 1.0, 2), (5.3, -13.4, .58, 1), (.9, -9.4, .85, 1), (1.5, -11.6, 1.15, 0), (2.2, -9.2, .62, 1), (2.6, -12.8, .8, 1), (1.9, -15.2, .62, 1), (.4, -13.0, .60, 1), (5.9, -11.6, .62, 1), (3.1, -9.0, .85, 1), (3.3, -15.8, .55, 1)]
PATHS = [(1, 2), (1, 0), (0, 3), (3, 4), (4, 5), (5, 6), (7, 8), (8, 9), (9, 10), (10, 11), (12, 7), (2, 13), (10, 14), (14, 3), (4, 15)]


def witch_cone():
    p, a, h = cone_grid(CONE, 620, 1050, WITCH_FOLDS)
    ob = mesh("cone", p.reshape(-1, 3), grid(620, 1050, wrap_c=True), FELT, 60)
    _, c = witch(ob, -.02, 241)
    y = p[..., 1]
    r = np.hypot(p[..., 0], p[..., 2])
    c = c.reshape(*y.shape, 3)
    c = over(c, 0x080412, .55 * smooth(-.05, -.7, h))
    c = over(c, 0x8468C8, .22 * smooth(.25, .7, h))
    # Stars, moons and the lines between them, stitched in silver.
    d = np.full(y.shape, 9.)
    for b, q, size, kind in SKY:
        u, w = ((a - b + PI) % TAU - PI) * np.interp(-q, [-v[1] for v in CONE], [v[0] for v in CONE]), y - q
        d = np.minimum(d, moon(u, w, size * 1.1) if kind == 0 else star2(u, w, size * (1.35 if kind == 2 else 1), size * .36, 8 if kind == 2 else 4))
    link = np.full(y.shape, 9.)
    for i, j in PATHS:
        (b, q, s1, _), (b2, q2, s2, _) = SKY[i], SKY[j]
        rad = np.interp(-(q + q2) / 2, [-v[1] for v in CONE], [v[0] for v in CONE])
        u, w = ((a - b + PI) % TAU - PI) * rad, y - q
        du, dw = ((b2 - b + PI) % TAU - PI) * rad, q2 - q
        l = math.hypot(du, dw)
        t = (u * du + w * dw) / l
        far = np.abs(u * dw - w * du) / l
        link = np.minimum(link, np.where((t > s1 + .35) & (t < l - s2 - .35) & (np.sin(t * 11) > -.35), far - .06, 9))
    d = np.minimum(d, link)
    on = smooth(.05, -.05, d)
    thread = .5 + .5 * np.sin((a * r + y) * 14)
    c = over(over(c, 0x9C94B8, on), 0xF4F0FF, on * thread)
    for name in ("c", "e"):
        ob.data.attributes.remove(ob.data.attributes[name])
    relief(ob, (.09 * on).ravel())
    paint(ob, c.reshape(-1, 3))
    # A belt with stitched edges and a buckle.
    v, b = np.meshgrid(np.linspace(0, 1, 40), np.linspace(0, TAU, 700, False), indexing='ij')
    k = 1 / sq(np.cos(b), np.sin(b), 6)
    w = 10.85 + .10 * np.sin(b * 5 + v * 2) + .14 * (1 - (2 * v - 1) ** 8)
    sheet("belt", np.stack([w * k * np.cos(b), -.55 - 4.0 * v + .15 * np.sin(b * 3), w * k * np.sin(b)], -1), .36, BELT, True)
    for q in (-1.0, -4.1):
        ring = loop(11.16, 6, q, 600)
        ring[:, 1] += .15 * np.sin(np.arctan2(ring[:, 2], ring[:, 0]) * 3)
        stitches("stitch", ring, .10, THREADS, .78, .6)

    def buckle(x, y, z):
        u, w = np.abs(x), np.abs(y + 3.0)
        frame_ = both(np.maximum(u - 3.1, w - 2.35), -np.maximum(u - 1.95, w - 1.3), .15)
        return both(frame_, np.abs(z + 11.75) - .42 + .16 * np.abs(np.maximum(u - 2.5, w - 1.8)), .14)
    ob = volume("buckle", buckle, (-3.6, -5.8, -12.6), (3.6, .6, -11), .05, BRASS)
    x, y, z = (q.astype(float) for q in spots(ob))
    turn = np.arctan2(y + 3.0, x)
    relief(ob, -.07 * smooth(.6, .9, np.cos(turn * 20)) * (z < -11.9))
    tube("prong", [(-2.4, -3.0, -12.0), (0, -3.0, -12.45), (2.45, -3.0, -12.15)], (.38, .33, .26), BRASS, 14)
    for s in (-1, 1):
        for t in (-1, 1):
            ball(f"stud {s} {t}", (s * 2.55, -3.0 + t * 1.82, -12.2), (.36, .36, .26), GEM, 12, 18)


BELT = material("Belt leather", 0x3A2430, 0x120810, rough=.45, gloss=.3, wear=.7, grain=.4, size=1.5, corner=.8)


def cone_shape(points, creases, rows, m, fat, belt):
    p, _, _ = cone_grid(points, rows, m, creases)
    n = p.copy()
    r = np.maximum(.05, np.hypot(p[..., 0], p[..., 2]))
    n[..., 0] *= 1 + fat / r
    n[..., 2] *= 1 + fat / r
    mesh("cone", n.reshape(-1, 3), grid(rows, m, wrap_c=True), FELT, 60)
    if belt:
        b = np.linspace(0, TAU, m, False)
        k = 1 / sq(np.cos(b), np.sin(b), 6)
        rows_ = [np.stack([w * k * np.cos(b), 0 * b + y, w * k * np.sin(b)], 1) for w, y in ((10.5, -.2), (11.3, -.35), (11.3, -4.8), (10.3, -4.95))]
        mesh("belt", np.concatenate(rows_), grid(4, m, wrap_c=True), BELT, 60)
        pts = [(x, y, z) for z, w in ((-11.0, 1.0), (-12.05, 1.0), (-12.3, .9)) for x, y in ((-3.15 * w, -3.0 - 2.4 * w), (3.15 * w, -3.0 - 2.4 * w), (3.15 * w, -3.0 + 2.4 * w), (-3.15 * w, -3.0 + 2.4 * w))]
        mesh("buckle", pts, grid(3, 4, wrap_c=True, caps=True), BRASS, 30)


def witch_star():
    """A golden star with cut faces on a ring, and a small stone in its heart."""
    k = np.arange(10)
    a = -PI / 2 + TAU * k / 10
    r = np.where(k % 2 == 0, 4.0, 1.75)
    pts = [(0, 0, -1.25)] + [(q * math.cos(b), q * math.sin(b), 0) for q, b in zip(r, a)] + [(0, 0, 1.25)]
    faces = [(0, 1 + i, 1 + (i + 1) % 10) for i in range(10)] + [(11, 1 + (i + 1) % 10, 1 + i) for i in range(10)]
    mesh("star", pts, faces, BRASS, 10)
    p = np.array([(q * math.cos(b), q * math.sin(b), 0) for q, b in zip(r, a)])
    tube("rim", p, .24, BRASS, 8, True)
    for s in (-1, 1):
        turned(f"seat {s}", (0, 0, 0), [(s * .9, .95), (s * 1.2, .95), (s * 1.32, .75)], BRASS, 32)
        turned(f"gem {s}", (0, 0, 0), [(s * 1.0, .72), (s * 1.5, .60), (s * 1.72, .30), (s * 1.75, 0)], GEM, 8)
    b = np.linspace(0, TAU, 40, False)
    tube("ring", np.stack([.85 * np.cos(b), -5.35 + .95 * np.sin(b), 0 * b], 1), .20, BRASS, 10, True)
    ball("bead", (0, -4.25, 0), (.42, .36, .42), BRASS, 12, 16)


# ---------------------------------------------------------------- Santa hat
XMAS = [(10.05, 0, 6.5), (9.9, -4, 6), (9.3, -9, 5), (8.2, -14.5, 4), (6.7, -20, 3), (5.0, -25.5, 2.4), (3.4, -30.5, 2.1), (2.2, -34.5, 2), (1.6, -36, 2)]
XMAS_FOLDS = [(-14.6, .65, 1.3, .6, 1.4), (-18.8, .9, 1.4, 2.5, 1.3), (-23.0, 1.0, 1.3, 4.4, 1.2), (-27.0, .85, 1.1, 5.9, 1.0), (-30.8, .6, .8, 1.7, .8)]


def flake(u, w, size):
    """A snowflake with six arms."""
    r, a = np.hypot(u, w), np.arctan2(w, u)
    a = (a + PI / 6) % (PI / 3) - PI / 6
    x, y = r * np.cos(a), np.abs(r * np.sin(a))
    d = np.maximum(y - .085 * size, x - size)
    for at, l in ((.42, .30), (.68, .22)):
        q = (x - at * size) * .5 - y * .866, (x - at * size) * .866 + y * .5
        along = (x - at * size) * .5 + y * .866
        far = np.abs((x - at * size) * .866 - y * .5)
        d = np.minimum(d, np.where((along > 0) & (along < l * size), far - .07 * size, 9))
    return np.minimum(d, np.abs(r - .20 * size) - .06 * size)


def santa_cone():
    p, a, h = cone_grid(XMAS, 640, 1050, XMAS_FOLDS)
    ob = mesh("cone", p.reshape(-1, 3), grid(640, 1050, wrap_c=True), VELVET, 60)
    y = p[..., 1]
    r = np.hypot(p[..., 0], p[..., 2])
    n = cloud(np.cos(a) * 3 + 6, y * .25 + np.sin(a) * 3, 251)
    nap = cloud(a * r * 3, y * 3, 252, 2)
    c = ramp(.50 + .8 * (n - .5) + .32 * (nap - .5), (0, 0x3E040C), (.35, 0x8E0E1C), (.65, 0xC41E2C), (1, 0xEE5652))
    c = over(c, 0x2A0208, .6 * smooth(-.05, -.7, h))
    c = over(c, 0xFF8A80, .22 * smooth(.25, .7, h))
    # A woven border of snowflakes between two golden braids.
    turn = np.linspace(0, TAU, 721)
    ring = np.stack([np.cos(turn), np.sin(turn)]) / sq(np.cos(turn), np.sin(turn), 5)
    way = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(ring, axis=1)))])
    s = np.interp(a, turn, way / way[-1] * 16)
    i = np.round(s)
    u, w = (s - i) * 4.35, y + 9.1
    d = np.where(i % 2 == 0, flake(u, w, 1.75), flake(u, w, 1.15))
    dot = np.hypot((s - np.floor(s) - .5) * 4.35, np.abs(w) - 1.3) - .20
    d = np.minimum(d, dot)
    on = smooth(.05, -.05, d)
    border = np.abs(w) < 2.55
    c = over(c, 0x6A0814, .55 * border)
    c = over(c, 0xFFFDF6, on * border)
    braid_ = smooth(.42, .36, np.abs(np.abs(w) - 2.75))
    twist = .5 + .5 * np.sin(s * 34 + np.sign(w) * w * 7)
    c = over(over(c, 0x8A5410, braid_), 0xFFD878, braid_ * twist)
    # One seam runs up the back.
    seam = np.abs((a - PI / 2 + PI) % TAU - PI) * r
    c = over(c, 0x5A0810, .5 * smooth(.16, .05, seam))
    relief(ob, (.10 * on * border + .16 * braid_ * (.6 + .4 * twist) - .16 * smooth(.25, .0, seam)).ravel())
    paint(ob, c.reshape(-1, 3))


PIECES = [
    ("crown", crown, dict(voxel=.21, quads=3000, sharp=10.5, longest=4, reach=.45)),
    ("straw-brim", straw_brim, dict(shape=straw_brim_shape, voxel=0, quads=620, sharp=11, longest=4.5, reach=.7)),
    ("straw-top", straw_top, dict(shape=straw_top_shape, voxel=0, quads=1350, sharp=12, longest=5, reach=1.0)),
    ("ribbon-end", ribbon_end, dict(shape=ribbon_end_shape, voxel=0, quads=110, sharp=12, longest=2.4, reach=.6)),
    ("witch-brim", witch_brim, dict(voxel=.27, quads=1200, sharp=10.5, longest=4, reach=.4)),
    ("witch-cone", witch_cone, dict(shape=lambda: cone_shape(CONE, WITCH_FOLDS, 34, 40, .10, True), voxel=0, quads=1700, sharp=11.5, longest=4, reach=.8)),
    ("witch-star", witch_star, dict(voxel=.14, quads=260, sharp=15, reach=.3)),
    ("santa-cone", santa_cone, dict(shape=lambda: cone_shape(XMAS, XMAS_FOLDS, 34, 36, .10, False), voxel=0, quads=1300, sharp=12, longest=4, reach=.8)),
]
