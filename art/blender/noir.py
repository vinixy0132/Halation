"""The fox mask with its cord, bow and tassels, and the strap of the katanas."""
import math
import numpy as np
import bpy
from kit import *

scene = open_scene("Halation - Noir")
GOLD = gold()
SHELL = material("White lacquer", 0xF8F2EC, 0xC9B4C2, rough=.2, gloss=.8, wear=.1, coat=1, grain=.10, size=.35, corner=2.5)
RED = material("Red lacquer", 0xD21C30, 0x7C0818, rough=.25, gloss=.6, wear=.2, dye=1, coat=1, grain=.25, size=1.4, corner=.6)
INK = material("Black lacquer", 0x1A1016, 0x08040A, rough=.15, gloss=1, coat=1)
WOOD = material("Wood", 0x7A5236, 0x3A2214, rough=.7, gloss=.05, grain=.7, size=1.2)
SILK = material("Red silk", 0xDA2436, 0x8E1022, rough=.55, gloss=.12, wear=.25, dye=1, grain=.18, size=6, corner=.7)
PALE = material("Bright silk", 0xEC4552, 0xAA1A2C, rough=.55, gloss=.12, wear=.25, dye=1, corner=.7)
LEATHER = material("Leather", 0x43363F, 0x1A1219, rough=.5, gloss=.35, wear=.5, grain=.5, size=2.2, corner=.8)
STITCH = material("Stitches", 0xE8BC68, 0x8A5A20, rough=.6, gloss=.2)
GEM = material("Gem", 0xE0203A, 0x6A0418, rough=.05, gloss=1, wear=.6, dye=1, coat=1, shade=.6, corner=1.5)


# ---------------------------------------------------------------- mask
EYE = [(1.75, 11.35, .05), (2.6, 10.85, .42), (4.0, 10.1, .62), (5.5, 9.1, .38), (6.6, 8.2, .03)]
RIM = [(1.2, 12.1, .05), (2.2, 10.5, .42), (4.0, 9.1, .72), (5.9, 7.7, .62), (7.9, 5.9, .02)]
UNDER = [(2.2, 12.2, .02), (3.6, 11.6, .30), (5.2, 10.8, .36), (6.8, 9.6, .02)]
BROW = [(1.5, 7.2, .04), (2.3, 5.6, .55), (3.5, 4.4, .62), (4.6, 3.9, .04)]
CHEEKS = [[(3.6, 13.6, .02), (5.0, 13.1, .42), (6.4, 12.9, .30), (7.6, 12.4, .02)], [(3.5, 14.9, .02), (4.8, 14.7, .40), (6.1, 14.6, .26), (7.1, 14.3, .02)],
          [(3.3, 16.2, .02), (4.3, 16.2, .32), (5.3, 16.2, .20), (6.1, 16.0, .02)]]
LIPS = [(0, 16.75, .12), (.8, 17.1, .20), (1.7, 16.9, .18), (2.9, 15.9, .02)]


def face(x, y, z):
    a = np.abs(x)
    d = egg(x, y - 8.8, z - 1.7, 8.2, 8.4, 6.6)
    d = melt(d, egg(a - 4.5, y - 12.6, z + 1.2, 3.7, 3.5, 3.3), 1.6)
    d = melt(d, rod(a, y, z, (1.6, 8.6, -3.7), (6.2, 5.9, -1.4), .85, .25), 2.2)
    # A long, slim snout with a straight bridge.
    d = melt(d, rod(x, y, z, (0, 10.4, -3.4), (0, 15.6, -6.1), 2.0, 1.15), 1.5)
    d = melt(d, rod(a, y, z, (.75, 15.9, -5.0), (1.5, 15.4, -3.4), 1.05, 1.7), .7)
    d = melt(d, rod(x, y, z, (0, 17.35, -4.3), (0, 16.4, -1.2), 1.15, 2.4), 1.0)
    # Ears: a leaf that is hollow in front.
    ex, ey = a - 5.6 - .16 * (4.5 - y), y - 4.5
    t = np.clip(-ey / 7.4, 0, 1)
    wide = 2.45 * (1 - t ** 1.7) + .12
    ear = np.maximum(length(ex / wide, (z - .7 - .5 * t) / (.42 * wide + .35)) - 1, 0) * 0 + (length(ex / wide, (z - .7 - .5 * t) / (.42 * wide + .35)) - 1) * (.42 * wide + .3)
    ear = np.maximum(ear, np.maximum(-ey - 7.4, ey - 1.5))
    return melt(d, ear, .8)


def ear_inside(x, y):
    a = np.abs(x)
    ex, ey = a - 5.6 - .16 * (4.5 - y), y - 4.5
    t = np.clip(-ey / 7.4, 0, 1)
    return np.maximum(np.abs(ex) - 1.72 * (1 - (t / .84).clip(0, 1) ** 1.5), np.maximum(ey + .55, -ey - 6.2))


def solid(x, y, z):
    a = np.abs(x)
    d = face(x, y, z)
    s = carve(np.maximum(d, z - 2.4), np.maximum(d + 1.1, -1.8 - z), .3)
    s = np.maximum(s, -np.maximum(np.maximum(stroke(a, y, EYE), d * -1 - .85), z + .5))
    ear = ear_inside(x, y)
    return np.maximum(s, -np.maximum(np.maximum(ear, -d - .55), z - 1.2))


def on_face(pattern, high, deep=.5, back=1.2, more=None):
    """A thin layer on the front of the mask wherever the flat pattern is."""
    def f(x, y, z):
        d = face(x, y, z)
        p = pattern(np.abs(x), y)
        # Its edges are soft, like thick paint.
        return np.maximum(np.maximum(d - high * smooth(0, .22, -p) + .02, -d - deep), np.maximum(p, z - back))
    return f


LOW, HIGH = (-9.6, -4.2, -8.4), (9.6, 20.6, 3)
STEP = .085


def mask():
    volume("shell", solid, LOW, HIGH, STEP, SHELL)
    # The back is bare wood, set just inside the lacquer.
    volume("wood", lambda x, y, z: np.maximum(np.abs(np.maximum(face(x, y, z) + 1.12, -1.82 - z)) - .10, z - 2.3), LOW, HIGH, .14, WOOD)
    volume("eyes", lambda x, y, z: np.maximum(np.maximum(np.abs(face(x, y, z) + .85) - .16, stroke(np.abs(x), y, EYE) - .35), z), LOW, HIGH, STEP, INK)

    def red(a, y):
        d = np.minimum(stroke(a, y, RIM), stroke(a, y, UNDER))
        d = np.maximum(d, .14 - stroke(a, y, EYE))
        for s in [BROW, LIPS] + CHEEKS:
            d = np.minimum(d, stroke(a, y, s))
        return d
    volume("paint", on_face(red, .11, back=0), LOW, HIGH, STEP, RED)
    volume("ear paint", lambda x, y, z: np.maximum(np.maximum(np.abs(face(x, y, z) + .52) - .14, ear_inside(x, y) + .02), z - 1.1), LOW, HIGH, STEP, RED)
    volume("ear rim", lambda x, y, z: np.maximum(np.maximum(np.abs(ear_inside(x, y) - .10) - .13, np.abs(face(x, y, z) + .1) - .24), z - .9), LOW, HIGH, STEP, GOLD)
    volume("eye rim", on_face(lambda a, y: np.abs(stroke(a, y, EYE) - .10) - .10, .17, back=0), LOW, HIGH, STEP, GOLD)

    # A flame between the brows inside a thin halo, with three pearls below.
    def crest(a, y):
        t = np.clip((8.0 - y) / 6.2, 0, 1)
        flame = np.maximum(a - 1.05 * np.sin(PI * t ** .72).clip(0) ** .9 - .02, np.maximum(y - 8.0, 1.8 - y))
        inner = np.maximum(a - .52 * np.sin(PI * np.clip((7.3 - y) / 3.9, 0, 1) ** .75), np.maximum(y - 7.3, 3.4 - y))
        return np.maximum(flame, -inner)
    volume("crest", on_face(crest, .30, back=0), (-3, -1, -8.4), (3, 10, 0), .07, GOLD)
    volume("crest heart", on_face(lambda a, y: np.maximum(a - .44 * np.sin(PI * np.clip((7.2 - y) / 3.7, 0, 1) ** .75), np.maximum(y - 7.2, 3.5 - y)), .2, back=0),
           (-3, -1, -8.4), (3, 10, 0), .07, RED)
    side = [(1.55, 6.9, .02), (1.75, 5.2, .15), (1.5, 3.4, .13), (.95, 2.2, .02)]
    volume("crest sides", on_face(lambda a, y: stroke(a, y, side), .22, back=0), (-3, -1, -8.4), (3, 10, 0), .07, GOLD)
    for y, r in ((8.75, .30), (9.65, .24), (10.4, .18)):
        volume(f"pearl {y}", lambda x, y_, z, y0=y, r0=r: egg(x, y_ - y0, face(x, y_, z), r0, r0, r0) + 0 * z, (-1, y - 1, -8.4), (1, y + 1, -2), .05, GOLD)
    volume("nose", lambda x, y, z: melt(egg(x, y - 15.35, z + 7.0, 1.1, .66, .75), rod(x, y, z, (0, 15.6, -7.1), (0, 16.6, -6.4), .22, .12), .35), (-2, 13.5, -8.6), (2, 17.6, -5), .05, INK)
    for s in (-1, 1):
        ball(f"nostril {s}", (.62 * s, 15.45, -7.62), (.20, .14, .10), WOOD)


# ---------------------------------------------------------------- cord round the head
def head_cord():
    def at(a):
        c, s = math.cos(a), math.sin(a)
        k = 9.65 * (abs(c) ** 8 + abs(s) ** 8) ** (-1 / 8)
        return c * k, s * k
    # It starts and ends under the mask, which sits on the front right.
    a = np.linspace(-PI / 2 - math.atan2(5.2, 9.65), PI + -math.atan2(-.4, 9.65) - .1, 700)
    p = np.array([(x, -14.6 + (z + 9) * .22, z) for x, z in map(at, a)])
    even = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    n = np.linspace(0, even[-1], 1100)
    p = np.column_stack([np.interp(n, even, p[:, k]) for k in range(3)])
    rope("cord", p, .66, [SILK, SILK, PALE], turns=.42, up=(0, 1, 0))


# ---------------------------------------------------------------- bow
def crest_ball(at, r, deep):
    """A gold button with a blossom on it, seen from the front (-z)."""
    def f(x, y, z):
        q = np.hypot(x, y) / r
        a = np.arctan2(y, x) + PI / 2
        petal = np.abs(np.cos(a * 2.5)) ** .55 * .55 + .25
        flower = np.where(q < .92, .12 * smooth(.06, -.06, q - petal) - .10 * smooth(.05, 0, np.abs(((a * 5 / TAU) % 1) - .5) * q) * (q < petal), 0)
        rim = .14 * smooth(.10, .02, np.abs(q - .93))
        return egg(x, y, z, r, r, deep) - (flower + rim) * r * smooth(0, -.3, z)
    k = r * 1.35
    ob = volume("button", f, (-k, -k, -deep * 1.5), (k, k, deep * 1.3), r / 32, GOLD)
    ob.location = (at[0], at[2], -at[1])
    ball("button heart", (at[0], at[1], at[2] - deep * 1.02), (r * .2, r * .2, r * .16), RED)


def bow():
    big = [(.5, .1, .1), (2.6, -1.9, .1), (5.2, -2.5, .2), (6.75, -1.0, .3), (6.3, 1.0, .3), (4.4, 1.75, .1), (2.2, 1.0, -.1), (.5, .2, -.1)]
    small = [(.5, .2, .5), (2.0, -.6, .6), (3.6, -.95, .7), (4.7, -.2, .7), (4.0, .75, .6), (2.2, .75, .5), (.5, .4, .4)]
    for s in (-1, 1):
        for name, line, r in (("outer", big, .62), ("inner", small, .46)):
            rope(f"{name} {s}", curve([(x * s, y, z) for x, y, z in line], 420), r, [SILK, SILK, PALE], turns=.45)
    crest_ball((0, 0, -.5), 1.55, 1.15)


# ---------------------------------------------------------------- tassel
def tassel():
    rope("string", [(0, y, 0) for y in np.linspace(-.1, 8.4, 260)], .42, [SILK, SILK, PALE], turns=.62)
    prof = [(7.35, .45), (7.5, .95), (7.75, 1.18), (8.2, 1.28), (8.6, 1.2), (8.85, .95), (9.0, .92), (9.12, 1.22), (9.3, 1.3), (9.48, 1.22), (9.6, 1.12)]
    lathe("bead", prof, GOLD, 120, lambda a, y: .07 * math.cos(a * 8) * (7.6 < y < 8.8))
    prof = [(y, 1.12 + .42 * ((y - 9.6) / 1.7) ** 1.5) for y in np.linspace(9.6, 11.3, 26)] + [(11.42, 1.78), (11.62, 1.84), (11.82, 1.76), (11.9, 1.5)]
    lathe("bell", prof, GOLD, 144, lambda a, y: .085 * abs(math.sin(a * 8)) ** .6 * (9.7 < y < 11.3) + .07 * math.cos(a * 30) * (y > 11.35))
    rng = np.random.default_rng(7)
    for ring, (n, r0, r1) in enumerate(((34, 1.42, 2.28), (26, 1.05, 1.85), (16, .6, 1.2))):
        for k in range(n):
            a = TAU * (k + rng.uniform(-.25, .25)) / n
            end = 19.5 + rng.uniform(-.55, .35) - ring * .1
            y = np.linspace(11.5, end, 14)
            t = (y - 11.5) / 8
            r = r0 + (r1 - r0) * np.sin(np.clip(t * 1.25 + .05, 0, 1) * PI / 2) - .22 * t ** 3 + rng.uniform(-.05, .05)
            turn = a + rng.uniform(-.09, .09) * t + .03 * np.sin(t * 7 + k)
            tube(f"thread {ring} {k}", np.column_stack([r * np.cos(turn), y, r * np.sin(turn)]), np.full(14, .215) * (1 - .35 * t ** 4),
                 PALE if rng.random() < .22 else SILK, 7)


# ---------------------------------------------------------------- strap of the katanas
def strap():
    back = 4.3

    def band(first):
        def f(x, y, z):
            a, b = (x - (y - 12)) * .7071, (x + (y - 12)) * .7071
            u = a if first else b
            lift = 0 if first else .55 * smooth(3.4, 1.6, np.abs(a))
            side = np.abs(u)
            thick = .36 + .10 * smooth(1.02, 1.2, side) - .06 * smooth(.0, .25, .35 - np.abs(side - .55))
            d = length(np.maximum(side - 1.25, 0), np.maximum(np.abs(z - back - lift) - thick + .12, 0)) - .12
            return np.maximum(d, np.maximum(np.abs(x) - 8.1, np.abs(y - 12) - 9.4))
        return f
    for i in (0, 1):
        volume(f"band {i}", band(i == 0), (-8.6, 2, 3.2), (8.6, 22, 5.8), .075, LEATHER)
        for side in (-1, 1):
            for v in np.arange(-10.6, 10.7, .92):
                u = .86 * side
                a, b = (u, v) if i == 0 else (v, u)
                x, y = (a + b) * .7071, (b - a) * .7071 + 12
                if abs(x) > 7.6 or abs(y - 12) > 8.9:
                    continue
                lift = 0 if i == 0 else .55 * float(smooth(3.4, 1.6, np.float64(abs(v))))
                d = np.array((.7071, .7071)) if i == 0 else np.array((.7071, -.7071))
                z = back + lift + .36
                tube(f"stitch {i} {side} {v:.1f}", [(x + d[0] * k, y + d[1] * k, z + h) for k, h in ((-.30, -.06), (-.15, .05), (0, .08), (.15, .05), (.30, -.06))], .085, STITCH, 8)

    def disc(x, y, z):
        r = np.hypot(x, y - 12)
        a = np.arctan2(y - 12, x)
        rays = .16 * smooth(.10, -.10, np.abs(((a * 16 / TAU) % 1) - .5) - .28) * smooth(1.45, 1.65, r) * smooth(2.62, 2.42, r)
        rim = .22 * smooth(.30, .12, np.abs(r - 2.98)) + .16 * smooth(.2, .06, np.abs(r - 1.32)) + .05 * np.cos(a * 40) * smooth(.3, .1, np.abs(r - 2.98))
        top = back + 1.72 + rays + rim
        return np.maximum(r - 3.3, np.maximum(z - top, back + .3 - z)) * .8
    volume("disc", disc, (-3.6, 8.4, 4.3), (3.6, 15.6, 6.6), .05, GOLD)
    lathe("gem", [(0, 1.12), (.25, 1.1), (.55, .82), (.74, .42), (.78, .02)], GEM, 8, angle=5)
    g = scene.collection.all_objects["gem"]
    g.location = (0, back + 1.62, -12)
    g.rotation_euler = (PI / 2, 0, 0)


PIECES = []
for name, build, options in (("mask", mask, dict(quads=1900, sharp=9.0, voxel=.17, reach=.45)), ("cord", head_cord, dict(quads=620, sharp=9.0, voxel=.18, longest=5, reach=.4)),
                             ("knot", bow, dict(quads=900, sharp=10.0, voxel=.14, reach=.35)),
                             ("tassel", tassel, dict(quads=620, sharp=9.0, voxel=.2, longest=2.4, reach=.45)),
                             ("katana-strap", strap, dict(quads=600, sharp=6.5, voxel=.15, reach=.4))):
    PIECES.append((name, build, options))
