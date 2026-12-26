"""Horns, the ice crown, the fur of the santa hat, fox ears, bunny ears and the rose."""
import math
import numpy as np
import bpy
from kit import *

scene = open_scene("Halation - Heads")
GOLD = gold()
CRUST = material("Obsidian", 0x4A3A48, 0x140C12, rough=.35, gloss=.55, wear=.8, grain=.45, size=1.1, corner=.8)
TIP = material("Horn", 0x5A4250, 0x1A0F16, rough=.3, gloss=.6, wear=.6, grain=.35, size=1.3, corner=.8)
LAVA = material("Lava", 0xFF7A1C, None, rough=.6, gloss=0, dye=1, shade=.15, glow=0xFF6A14, much=1.0)
ICE = [material(f"Ice {i}", light, deep, metal=.16, rough=.05, gloss=.9, wear=1.4, dye=1, shade=.9, grain=.75, size=.42, corner=.35,
                field=('y', low, -high, 0xF6FEFF), glow=0x1E90F0, much=.30)
       for i, (light, deep, low, high) in enumerate(((0x3EC2FA, 0x1470DC, -2, 11), (0x74DCFF, 0x2E94F0, 1, 8), (0x52CCFC, 0x2080E4, 0, 4)))]
SEAM = material("Seam", 0xF4FEFF, metal=.1, rough=.1, gloss=.8, dye=1, shade=.3, glow=0x9ADCFF, much=.5)
WHITE = material("White fur", shade=.42, light=0xFBFAFF, dark=0xDCE1EE, rough=.8, gloss=.04, wear=.25, grain=.1, size=2, corner=1.1)
WHITE2 = material("White fur, bright", shade=.42, light=0xFFFFFF, dark=0xE6EAF5, rough=.8, gloss=.04, wear=.3, corner=1.0)
FOX = material("Fox fur", shade=.42, light=0xF08A2C, dark=0x9A3E0E, rough=.8, gloss=.05, wear=.25, dye=1, grain=.25, size=1.6, corner=1.0, field=('y', -9.2, -12.6, 0x3A2028))
FOX2 = material("Fox fur, bright", shade=.42, light=0xFFAA4C, dark=0xB4541A, rough=.8, gloss=.05, wear=.25, dye=1, corner=1.0, field=('y', -9.6, -13.0, 0x4A2A30))
CREAM = material("Cream fur", shade=.42, light=0xFFF0DC, dark=0xD2A98A, rough=.8, gloss=.04, wear=.2, grain=.12, size=2, corner=1.1)
SKIN = material("Ear skin", 0xE79A98, 0x8E4650, rough=.6, gloss=.12, grain=.25, size=1.0, corner=1.6)
BUNNY = material("Bunny fur", shade=.34, light=0xFAF5F4, dark=0xE2D6DE, rough=.8, gloss=.04, wear=.25, dye=1, grain=.1, size=2, corner=1.0)
PINK = material("Bunny skin", 0xF7A8B8, 0xC06478, rough=.6, gloss=.1, grain=.2, size=.9, corner=1.6)
ROSE = material("Rose", 0xE2314C, 0x6E0820, rough=.5, gloss=.15, wear=.45, dye=1, grain=.18, size=1.3, corner=1.3)
GREEN = material("Leaf", 0x4E9A3C, 0x1E4A20, rough=.5, gloss=.15, grain=.3, size=1.5)


# ---------------------------------------------------------------- horns
def horn(high, wide, rings, band):
    def r_at(up):
        t = np.clip(up / high, 0, 1)
        return wide * (1 - t) ** .78 * (1 - .10 * np.sin(PI * t)) + .10

    def form(x, y, z, less=0.0, plain=False):
        up = -y
        t = np.clip(up / high, 0, 1)
        a = np.arctan2(z, x)
        r = np.hypot(x, z)
        base = r_at(up)
        # Growth rings: they rise slowly and end in a lip, closer together towards the tip and never quite level.
        k = rings * t ** .82 + .10 * np.sin(a + 2.1) + .07 * np.sin(a * 2 - 1) + .06 * np.sin(up * 1.3)
        s = k % 1
        lip = (smooth(0, .75, s) - 1.15 * smooth(.80, 1, s)) * .46 * (1 - t) ** .5 * smooth(high * .96, high * .80, up)
        flute = .10 * np.cos(a * 5 + t * 4) * (1 - t)
        free = smooth(1.5, 2.3, np.abs(up - band))
        lip, flute = lip * free, flute * free
        return np.maximum((r - base - (0 if plain else lip + flute) + less) * .8, np.maximum(-.75 - up, up - high + .1))

    def build():
        low, top = (-wide - .9, -high - .3, -wide - .9), (wide + .9, 1.1, wide + .9)

        def crust(x, y, z):
            d = form(x, y, z)
            c, _ = cells(x * .62, y * .46, z * .62, 11)
            t = np.clip(-y / high, 0, 1)
            # The cracks are widest at the head and close before the tip.
            open_ = .115 * smooth(.95, .10, t) + .012
            return np.maximum(d, -np.maximum((c - open_) * 1.3, -d - .5))
        volume("crust", crust, low, top, .085 if high > 20 else .065, CRUST)
        volume("lava", lambda x, y, z: form(x, y, z, .34), low, top, .13, LAVA)
        mid = -band
        r = float(r_at(np.float64(band)))
        prof = [(mid + .02 - 1.5, r - .3)] + [(mid + v, r + .50 + .20 * (abs(v) > 1.02)) for v in np.linspace(-1.42, 1.42, 40)] + [(mid + 1.5, r - .3)]

        def work(a, y):
            v = (y - mid) / .92
            if abs(v) > 1:
                return .05 * math.cos(a * 26 + (y - mid) * 9)
            u = a / TAU * 6
            one = abs(v - .62 * math.sin(u * TAU / 2 * 2))
            two = abs(v + .62 * math.sin(u * TAU / 2 * 2))
            return .13 * max(0, 1 - min(one, two) * 3.6)
        lathe("band", prof, GOLD, 200, work)
        for k in range(6):
            a = TAU * (k + .5) / 6
            ball(f"stud {k}", ((r + .62) * math.cos(a), mid, (r + .62) * math.sin(a)), .24, LAVA)
    return build


# ---------------------------------------------------------------- ice
def veins(i, p):
    """Bright seams that run through the stone and show on its faces."""
    a, b = np.array(p[0], float), np.array(p[1], float)
    rng = np.random.default_rng(p[7] + 90)
    for k in range(6 if i == 0 else 2):
        n = rng.normal(size=3) * (1, .55, 1)
        n /= np.linalg.norm(n)
        d = n.dot(a + (b - a) * rng.uniform(.25, .75))
        s = p[2] * 1.3
        box = np.array([a - s, a + s, b - s, b + s])
        planes = planes_of(*p)
        volume(f"seam {i} {k}", lambda x, y, z: np.maximum(np.maximum.reduce([q[0] * x + q[1] * y + q[2] * z - e for q, e in planes]) - .035,
                                                           np.abs(n[0] * x + n[1] * y + n[2] * z - d + .12 * np.sin(x * 2.3 + y)) - .05),
               box.min(0), box.max(0), .055, SEAM)


def shards(parts, kind):
    def outline():
        for i, p in enumerate(parts):
            crystal(f"face {i}", *p[:3], ICE[0], *p[3:], crisp=True)

    def build():
        for i, p in enumerate(parts):
            veins(i, p)
            crystal(f"stone {i}", *p[:3], ICE[kind if i == 0 else 1], *p[3:], step=.06)
    return build, outline


BIG = [((-.1, 8.6, .1), (.1, -8.8, 0), 2.35, 6, .2, .36, .5, 5), ((-2.0, 5.2, -.6), (-3.2, -3.0, -1.0), 1.05, 5, .6, .4, .3, 8),
       ((2.0, 5.0, -.4), (2.7, -.6, -.8), .85, 5, .1, .4, .3, 12), ((.5, 6.2, -1.7), (1.0, .4, -2.7), .95, 6, .3, .42, .3, 21)]
MIDDLE = [((0, 5.7, 0), (.1, -5.8, 0), 1.6, 6, .1, .36, .5, 31), ((1.2, 3.6, -.5), (1.9, -1.4, -.9), .68, 5, .4, .4, .3, 35), ((-1.2, 3.2, -.4), (-1.9, .2, -.7), .55, 5, .2, .4, .3, 38)]
SMALL = [((0, 2.9, 0), (0, -2.9, 0), .92, 6, .3, .42, .42, 51)]


# ---------------------------------------------------------------- white fur of the santa hat
def fluffy(ob, n, long, wide, seed):
    p, out = surface(ob, n, seed)
    rng = np.random.default_rng(seed)
    # Whole patches lie the same way, which makes the locks.
    lie = np.stack([np.sin(p[:, 1] * 1.1 + p[:, 2] * .9 + seed), np.cos(p[:, 0] * .8 + p[:, 2] * .7) + .3, np.sin(p[:, 0] * 1.0 + p[:, 1] * .8 + 2)], 1)
    pick = rng.random(n) < .4
    for k, m in enumerate((WHITE, WHITE2)):
        w = pick if k else ~pick
        fur(f"locks {k}", p[w], out[w], lie[w], long, wide, m, seed + k, .35, .85)


def ring(x, y, z, r):
    k = (np.abs(x) ** 6 + np.abs(z) ** 6) ** (1 / 6)
    return np.hypot(k - 10.35, (y + 16.25) * .78) - r


def santa_band():
    ob = volume("under", lambda x, y, z: ring(x, y, z, 1.85), (-13, -19.5, -13), (13, -13, 13), .3, WHITE)
    fluffy(ob, 3600, 2.1, .50, 4)


def santa_band_shape():
    volume("outline", lambda x, y, z: ring(x, y, z, 2.20 + .10 * np.sin(x * 1.1 + z * .9) * np.sin(y * 1.2 + z * .6)), (-13.4, -20, -13.4), (13.4, -12.6, 13.4), .3, WHITE)


def pom():
    ob = ball("under", (0, 0, 0), 3.0, WHITE, 24, 40)
    fluffy(ob, 800, 2.0, .48, 9)


def pom_shape():
    ball("outline", (0, 0, 0), 3.5, WHITE, 24, 40)


# ---------------------------------------------------------------- ears
def ear_form(high, wide, deep, sharp, hollow, bow):
    """A leaf that is hollow in front (-z). Gives the outside and the hollow."""
    def parts(x, y, z):
        t = np.clip(-y / high, 0, 1)
        w = wide * (np.maximum(0, np.sin(PI * (t * .5 + .5))) ** sharp) * (.86 + .14 * np.sin(PI * np.clip(t * 1.6, 0, 1))) + .10
        d = deep * (.35 + .65 * w / wide) * (.22 + .78 * np.sqrt(1 - t ** 7))
        zc = z - bow * t * t
        outer = (length(x / w, zc / d) - 1) * np.minimum(w, d)
        # Cut just below the tip, where it would get too thin to be seen.
        outer = np.maximum(outer, np.maximum(-y - high + .28, y - 1.0))
        narrow = hollow * (.30 + .70 * smooth(.02, .26, t))
        inner = (length(x / (w * narrow), (zc + d * 1.02) / (d * 1.10)) - 1) * np.minimum(w, d) * hollow
        inner = np.maximum(inner, np.maximum(-y - high * .90, y + high * .06))
        return outer, inner
    return parts


def ear(high, wide, deep, sharp, hollow, bow, coat, tip, skin, tufts, seed, long, thick, n):
    parts = ear_form(high, wide, deep, sharp, hollow, bow)
    low, top = (-wide - .6, -high - .4, -deep - .8), (wide + .6, 1.2, deep + bow + 1)

    def outline():
        def f(x, y, z):
            o, i = parts(x, y, z)
            return carve(o - .22, i + .12, .25)
        volume("outline", f, low, top, .16, coat)

    def build():
        def f(x, y, z):
            o, i = parts(x, y, z)
            return carve(o, i, .15)
        body = volume("body", f, low, top, .12, coat)
        volume("skin", lambda x, y, z: np.maximum(np.abs(parts(x, y, z)[1] + .02) - .07, parts(x, y, z)[0]), low, top, .10, skin)
        p, out = surface(body, n, seed)
        inside = parts(p[:, 0], p[:, 1], p[:, 2])[1] < .12
        p, out = p[~inside], out[~inside]
        rng = np.random.default_rng(seed)
        pick = rng.random(len(p)) < .35
        lie = np.column_stack([-.18 * p[:, 0] / wide, -np.ones(len(p)), .2 * np.ones(len(p))])
        size = .55 + .45 * np.clip(1 + p[:, 1] / high, 0, 1)
        for k, m in enumerate((coat, tip)):
            w = pick if k else ~pick
            fur(f"coat {k}", p[w], out[w], lie[w], long * size[w], thick * size[w], m, seed + k, .16, .30)
        # Long hair grows from both rims over the hollow.
        if tufts:
            roots, outs, lies, longs = [], [], [], []
            for s in (-1, 1):
                for q in np.linspace(.04, .74, 150):
                    y = -high * q
                    w = wide * (math.sin(PI * min(1, q * .5 + .5)) ** sharp) * (.86 + .14 * math.sin(PI * min(1, q * 1.6))) * hollow
                    d = deep * (.35 + .65 * w / wide / hollow)
                    roots.append((s * w * rng.uniform(.70, .90), y, -d * rng.uniform(.25, .75) + bow * q * q))
                    outs.append((-s * .55, 0, -.83))
                    lies.append((-s * rng.uniform(.35, .95), -1, -.05))
                    longs.append(long * 2.7 * (1 - .45 * q))
            o = np.array(outs, float)
            o /= np.linalg.norm(o, axis=1, keepdims=True)
            fur("inner hair", np.array(roots), o, np.array(lies), np.array(longs), thick * .85, tufts, seed + 5, .14, .28, rows=7)
    return build, outline


# ---------------------------------------------------------------- rose
def rose():
    rng = np.random.default_rng(3)

    def leaf(name, turn, far, high, wide, roll, mat, base=0.0, round_=3.0, thick=.07):
        """Part of a bowl: far and high are where its rim is, wide how much of the circle it takes, roll how far the rim curls back."""
        n, m = 22, 25
        v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
        # The rim is lower at its sides, and dips a little in the middle.
        k = v * (1 - .22 * np.abs(u) ** round_ - .05 * np.exp(-(u / .16) ** 2))
        lip = np.clip((k - .70) / .30, 0, 1) ** 1.6
        r = .25 + far * k ** .62 + roll * .55 * lip + .10 * u * k + .06 * np.sin(u * 5 + turn) * lip
        h = base + high * k ** 1.55 - roll * .42 * lip * (1 + .5 * u * u)
        a = turn + u * wide / 2 * (.55 + .45 * np.sin(PI / 2 * np.clip(v * 2.2, 0, 1)))
        p = np.stack([r * np.cos(a), r * np.sin(a), -h], 2)
        du, dv = np.gradient(p, axis=1), np.gradient(p, axis=0)
        out = np.cross(du, dv)
        out /= np.maximum(1e-9, np.linalg.norm(out, axis=2, keepdims=True))
        pts = np.concatenate([(p + out * thick).reshape(-1, 3), (p - out * thick).reshape(-1, 3)])
        f = grid(n, m) + [tuple(n * m + q for q in g[::-1]) for g in grid(n, m)]
        rim = [(0, j) for j in range(m)] + [(i, m - 1) for i in range(1, n)] + [(n - 1, j) for j in range(m - 2, -1, -1)] + [(i, 0) for i in range(n - 2, 0, -1)]
        for a_, b_ in zip(rim, rim[1:] + rim[:1]):
            a_, b_ = a_[0] * m + a_[1], b_[0] * m + b_[1]
            f.append((a_, b_, b_ + n * m, a_ + n * m))
        return mesh(name, pts, f, mat, 70)
    k = 0
    for count, far, high, wide, roll in ((2, .35, 3.15, 4.2, .10), (3, .85, 3.25, 2.9, .22), (4, 1.55, 3.05, 2.3, .42), (5, 2.35, 2.5, 1.85, .66), (5, 3.15, 1.65, 1.65, .85),
                                         (6, 3.75, .75, 1.35, .75)):
        off = rng.uniform(0, TAU)
        for i in range(count):
            leaf(f"petal {k}", off + TAU * i / count + rng.uniform(-.10, .10), far * rng.uniform(.95, 1.05), high * rng.uniform(.96, 1.04), wide, roll, ROSE)
            k += 1
    for i in range(5):
        leaf(f"sepal {i}", TAU * i / 5 + .3, 4.5, -.25, .42, -.2, GREEN, -.05, 1.3)
    ball("cup", (0, 0, .05), (1.5, 1.5, .45), GREEN)


big, big_shape = shards(BIG, 0)
middle, middle_shape = shards(MIDDLE, 1)
small, small_shape = shards(SMALL, 2)
fox, fox_shape = ear(15.8, 5.1, 2.3, .72, .74, .8, FOX, FOX2, SKIN, CREAM, 6, 1.7, .36, 4200)
bunny, bunny_shape = ear(20.8, 3.8, 2.0, .36, .70, .3, BUNNY, WHITE2, PINK, None, 7, 1.35, .34, 4600)
PIECES = [
    ("horn-big", horn(27.8, 3.0, 13, 5.2), dict(quads=1100, sharp=8.5, voxel=.2, longest=2.6, reach=.5, glows=True)),
    ("horn-small", horn(13.8, 2.2, 7, 3.4), dict(quads=560, sharp=8.5, voxel=.17, longest=2.6, reach=.45, glows=True)),
    ("shard-big", big, dict(shape=big_shape, voxel=0, quads=400, sharp=9, crease=8, reach=.3, glows=True)),
    ("shard-middle", middle, dict(shape=middle_shape, voxel=0, quads=300, sharp=9, crease=8, reach=.3, glows=True)),
    ("shard-small", small, dict(shape=small_shape, voxel=0, quads=100, sharp=9, crease=8, reach=.3, glows=True)),
    ("santa-band", santa_band, dict(shape=santa_band_shape, voxel=0, quads=1200, sharp=7, reach=1.1)),
    ("santa-pom", pom, dict(voxel=.32, quads=460, sharp=7, reach=.55, soft=True)),
    ("fox-ear", fox, dict(shape=fox_shape, voxel=0, quads=1100, sharp=8, reach=.75)),
    ("bunny-ear", bunny, dict(shape=bunny_shape, voxel=0, quads=900, sharp=7.5, longest=2.2, reach=.6)),
    ("rose", rose, dict(voxel=.13, quads=1000, sharp=9, reach=.3)),
]
