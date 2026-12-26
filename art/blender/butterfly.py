"""The butterfly wings: a swallowtail in morpho blue. The shoulder is the origin, x runs to the outside and y down."""
import math
import numpy as np
from kit import *
from wings import where, outline, along, dust, soft

scene = open_scene("Halation - Butterfly")
WING = painted("Butterfly wing", metal=.15, rough=.34, gloss=.45, wear=.2, dye=1, shade=.45, corner=1.0, deep=.6, glows=True)
COAT = material("Butterfly fur", 0x3A3276, 0x0D0A24, shade=.6, rough=.7, gloss=.15, wear=.3, dye=1, grain=.3, size=2, corner=1.0)
BLUE = material("Butterfly fur, blue", 0x4EB4F4, 0x163C96, shade=.6, rough=.7, gloss=.15, wear=.3, dye=1, grain=.3, size=2, corner=1.0)
GOLD_ = material("Butterfly fur, gold", 0xFFD27A, 0x9A6420, shade=.6, rough=.7, gloss=.15, wear=.3, grain=.2, size=2, corner=1.0)
EYE = material("Butterfly eye", 0x2C2550, 0x050410, metal=.3, rough=.08, gloss=.95, shade=.5)
FEEL = material("Feeler", 0x241C44, 0x07050F, rough=.4, gloss=.4, wear=.4, dye=1)

FORE = soft([(-.4, 1.6), (4, -7), (11, -16.6), (20, -25.4), (30, -31.8), (38, -34.6), (41.2, -33.6), (41.2, -29.6), (38.4, -23), (35.4, -16.6), (32.2, -10), (28.0, -3.2), (21, .8), (12, 2.4), (4, 3)], 220)
HIND = soft([(-.2, -1.6), (9, -2.7), (20, -2.4), (28.6, .6), (32.8, 6.4), (32.6, 13), (29.6, 19), (26.6, 23.4), (25.0, 26.8), (25.4, 31), (27.8, 35.6), (28.8, 39.4), (26.6, 41.4), (23.4, 39.6), (21.2, 34.6),
             (19.6, 29.0), (16.6, 25.6), (11.4, 21.8), (6.0, 14.6), (2, 6)], 260)
# Where the veins start and where they meet the hem.
FORE_CELL = [(1.4, .4), (9, -10.4), (17.6, -18.2), (21.6, -15.6), (19.6, -9.6), (12, -4), (1.4, .4)]
FORE_VEINS = [[(14, -15.2), (24, -24.6), (37.6, -33.8)], [(18.4, -18), (28, -25.4), (40.6, -30.6)], [(21, -17), (29, -21.6), (39.2, -24.8)], [(21.6, -15.2), (28.6, -17.4), (36.8, -19.0)],
              [(20.8, -12.6), (27, -13.2), (34.4, -13.6)], [(19.2, -9.2), (25, -8.4), (31.6, -8.2)], [(14, -5), (21, -3.2), (27.4, -2.4)], [(2, 1), (10, .8), (19.6, 1.4)]]
HIND_CELL = [(1.2, .4), (9, .6), (16, 4.0), (16.8, 9.2), (12.4, 11.6), (6, 7.6), (1.2, .4)]
HIND_VEINS = [[(7, .2), (17, -.4), (29.8, 1.6)], [(14.6, 2.8), (23, 4.2), (33, 8.6)], [(16.8, 6.4), (24, 9.4), (32, 15)], [(16.6, 9.6), (22.6, 14.0), (28.4, 21.2)], [(14.8, 11), (19.6, 18.6), (23.4, 28), (26.0, 38.6)],
              [(12, 11.4), (15.4, 18), (18.6, 27.6)], [(8, 9.4), (11, 15.6), (13.4, 23.4)], [(3, 3.4), (5, 8.4), (8, 17.8)]]


def wing(shape, cell, veins, front, eyes, colors):
    loop = np.concatenate([shape, shape[:1]])
    ends = np.sort([along(np.array(v[-1][0]), np.array(v[-1][1]), loop) for v in veins])
    total = np.linalg.norm(np.diff(loop, axis=0), axis=1).sum()
    marks = np.concatenate([[ends[-1] - total], ends, [ends[0] + total]])

    def cells_(x, y):
        """Where a place lies between two veins: -1 to 1, and how wide the field is there."""
        s = along(x, y, loop)
        i = np.clip(np.searchsorted(marks, s, 'right') - 1, 0, len(marks) - 2)
        half = (marks[i + 1] - marks[i]) / 2
        return (s - marks[i] - half) / half, half, s

    def net(x, y, w, deep):
        n = np.exp(-(stroke(x, y, [(*p, 0) for p in cell]) / w) ** 2)
        for v in veins:
            n = np.maximum(n, np.exp(-(stroke(x, y, [(*p, 0) for p in v]) / w) ** 2))
        return n

    def build():
        low, high = shape.min(0) - 1, shape.max(0) + 1

        def form(x, y, z):
            d = outline(x, y, shape)
            u, half, _ = cells_(x, y)
            # The hem swings in between the veins.
            d = d + .95 * np.minimum(1, half / 3) * np.cos(u * PI / 2) * (1 - front(x, y))
            rib = .30 * np.exp(-((d + .9) / .8) ** 2) + .55 * np.exp(-((d + 1.0) / 1.0) ** 2) * front(x, y)
            wave = .38 * np.sin(np.hypot(x, y) * .23) * smooth(6, 20, np.hypot(x, y))
            thick = .30 + rib + .26 * net(x, y, .30, 0) * smooth(-.4, -1.6, d)
            return np.maximum(d, np.abs(z - wave) - thick) * .8
        ob = volume("wing", form, (low[0], low[1], -1.9), (high[0], high[1], 1.9), .13, WING, 60)
        x, y, z = where(ob)
        u, half, s = cells_(x, y)
        f = front(x, y)
        d = -outline(x, y, shape) - .95 * np.minimum(1, half / 3) * np.cos(u * PI / 2) * (1 - f)
        r = np.hypot(x, y)
        n = cloud(x * .4, y * .4, 21)
        ray = cloud(np.arctan2(y, x + 1) * 70, r * .5, 22, 3)
        lines = net(x, y, .33, 0)
        field = net(x, y, 1.5, 0)
        # Morpho blue that turns to violet towards the hem, brightest in the middle of every field.
        t = np.clip(r / 44 + .22 * smooth(12, 3, d) + .10 * (n - .5), 0, 1)
        c = ramp(t, *colors) * 1.12
        c = over(c, 0xE8FFFF, .38 * smooth(.55, .9, ray) * (1 - field) * smooth(1, 5, d))
        c = over(c, 0x1230A0, .26 * smooth(.45, .1, ray))
        c = over(c, 0x0E2C96, .42 * field * smooth(1.5, 4, d))
        c = over(c, 0x9FF4FF, .30 * (1 - smooth(.02, .5, field)) * smooth(9, 15, r))
        way = -.70 if shape is FORE else .65
        a, b = x * math.cos(way) + y * math.sin(way), y * math.cos(way) - x * math.sin(way)
        tone, end = dust(a, b, .66, .56, 23)
        c = over(c, 0xFFFFFF, .16 * smooth(.6, 1, tone))
        c = over(c, 0x06103C, .20 * smooth(.35, 0, tone) + .30 * smooth(.70, .98, end))
        # The dark border reaches further in along the veins, as if ink had run down them.
        ink = d - 4.4 - 1.5 * np.cos(u * PI / 2) * np.minimum(1, half / 3) + 9 * f * smooth(39, 33, x) + 7 * (smooth(29, 19, r) if shape is FORE else smooth(17, 8, r))
        if shape is FORE:
            ink = ink - 5.5 * smooth(30, 41, x) * smooth(-24, -33, y)
        border = smooth(1.1, -.5, ink + .9 * (cloud(x * 1.6, y * 1.6, 25) - .5)) * (1 - .3 * f)
        c = over(c, 0x5A2CC0, .55 * smooth(3.4, .6, ink) * (1 - border))
        c = over(c, 0x0A0716, .97 * border)
        c = over(c, 0x2A2258, .5 * border * smooth(.55, 1, tone))
        c = over(c, 0x07050F, .97 * smooth(.35, .75, lines))
        c = over(c, 0x07050F, f * smooth(2.4, 1.3, d))
        c = over(c, 0x5E54A8, .8 * f * smooth(.7, .25, d))
        hem = (1 - f) * smooth(6, 11, r)
        a = u * half
        # A pearl and a crescent between every two veins.
        size = np.minimum(1, half / 2.4) * smooth(12, 16, r)
        pearl = np.hypot(a, (d - 1.75) * 1.25) - .78 * size
        c = over(c, 0xF4F0FF, hem * smooth(.16, -.14, pearl))
        moon = np.maximum(np.hypot(a, d - 4.3) - 1.75 * size, 1.55 * size - np.hypot(a, d - 5.15)) + 9 * (size < .5)
        sun = 0xFFB648 if shape is HIND else 0x7FE8FF
        c = over(c, sun, hem * .97 * smooth(.16, -.12, moon) * (half > 1.4))
        fringe = .5 + .5 * np.sin(s * 8)
        c = over(c, 0xD8D0F4, .7 * hem * fringe * smooth(.42, .1, d))
        light = c * (.16 + .22 * smooth(.2, .8, 1 - field))[:, None] * (1 - np.maximum(border, smooth(.3, .7, lines)))[:, None]
        light = light + (hem * smooth(.1, -.2, moon) * (half > 1.4))[:, None] * rgb_(sun) * .5 + (hem * smooth(.1, -.2, pearl))[:, None] * .30
        for ex, ey, er in eyes:
            q = np.hypot(x - ex, y - ey)
            on = smooth(er + .5, er + .2, q)
            c = over(c, 0x07050F, on)
            c = over(c, 0xFFC24A, smooth(er + .08, er - .10, q))
            c = over(c, 0xF0562C, smooth(er * .80, er * .68, q))
            spin = np.arctan2(y - ey, x - ex)
            c = over(c, 0xFFE9A0, .6 * smooth(.3, .9, np.sin(spin * 18)) * smooth(er * .7, er * .84, q) * smooth(er, er * .92, q))
            c = over(c, 0x1A1050, smooth(er * .56, er * .44, q))
            c = over(c, 0x6EDCFF, smooth(er * .46, er * .30, np.hypot(x - ex + .12 * er, y - ey - .16 * er)) * smooth(er * .12, er * .26, np.hypot(x - ex - .1 * er, y - ey + .18 * er)))
            c = over(c, 0xFFFFFF, smooth(er * .20, er * .10, np.hypot(x - ex + .16 * er, y - ey + .22 * er)))
            light = light * (1 - on)[:, None] + (smooth(er + .1, er - .1, q) * .42)[:, None] * c
        paint(ob, c, light)
        rng = np.random.default_rng(31)
        root = np.column_stack([rng.uniform(-.2, 4.6, 360), rng.uniform(-3.4, 3.4, 360), np.where(np.arange(360) % 2 == 0, .45, -.45)])
        root = root[outline(root[:, 0], root[:, 1], shape) < -.5]
        out = np.column_stack([0 * root[:, 0], 0 * root[:, 0], np.sign(root[:, 2])])
        fur("hair", root, out, root * (1, 1, 0) + (3.0, 0, 0), 4.2, .28, COAT, 32, .22, .30, 6)
    return build


def rgb_(c):
    return np.array([(c >> 16 & 255) / 255, (c >> 8 & 255) / 255, (c & 255) / 255])


BLUES = ((0, 0x1A48D0), (.16, 0x1C74F2), (.36, 0x26B2FC), (.56, 0x4ADCFA), (.74, 0x6E9CFA), (.88, 0xA66AF6), (1, 0xD47CF6))
fore = wing(FORE, FORE_CELL, FORE_VEINS, lambda x, y: smooth(1.4, -1.4, y + .90 * x - 1.6) * smooth(-1, 3, x) * smooth(41, 38, x), (), BLUES)
hind = wing(HIND, HIND_CELL, HIND_VEINS, lambda x, y: smooth(1.5, -1, y) * smooth(29, 22, x), ((20.6, 24.2, 1.9), (14.6, 20.2, 1.35)), BLUES)


def body():
    def core(x, y, z):
        return melt(egg(x, y - 4.4, z - 3.5, 2.3, 3.2, 2.4), egg(x, y - 11.4, z - 2.9, 1.55, 5.2, 1.65), 1.2)
    ob = volume("under", core, (-4, -1, -.5), (4, 18, 7.5), .2, COAT)
    p, out = surface(ob, 2700, 5)
    lie = np.column_stack([p[:, 0] * .22, np.ones(len(p)), .10 * np.ones(len(p))])
    long = np.where(p[:, 1] < 7.6, 2.4, 1.25)
    ring = (p[:, 1] - 7.8) / 1.75
    band = (p[:, 1] > 7.8) & (ring % 1 > .62)
    glow = (p[:, 1] < 7.2) & (np.abs(np.abs(p[:, 0]) - 1.0) < .42) & (p[:, 2] > 3)
    for k, (m, w) in enumerate(((COAT, ~band & ~glow), (GOLD_, band), (BLUE, glow))):
        fur(f"coat {k}", p[w], out[w], lie[w], long[w], .30, m, 6 + k, .28, .55)
    ball("head", (0, 1.3, 4.3), (1.5, 1.15, 1.35), COAT, 14, 20)
    for s in (-1, 1):
        ball(f"eye {s}", (s * 1.15, 1.25, 4.9), (.78, .82, .78), EYE, 14, 20)
        q = feeler(s, 60)
        tube(f"feeler {s}", q[:, :3], q[:, 3] * (1 + .12 * np.sin(np.arange(60) * 1.6)), FEEL, 10)


def feeler(s, n):
    return curve([(s * .45, .6, 5.2, .22), (s * 1.6, -.9, 7.2, .19), (s * 3.4, -1.7, 9.4, .17), (s * 5.2, -1.5, 11.0, .20), (s * 6.0, -1.1, 11.6, .40), (s * 6.5, -.7, 12.0, .10)], n)


def body_shape():
    volume("outline", lambda x, y, z: melt(melt(egg(x, y - 4.6, z - 3.5, 3.0, 3.9, 3.0), egg(x, y - 11.9, z - 2.9, 1.95, 5.6, 2.05), 1.2), egg(x, y - 1.3, z - 4.4, 1.9, 1.3, 1.6), .6), (-5, -1, -1), (5, 19, 8), .3, COAT)
    for s in (-1, 1):
        q = feeler(s, 9)
        tube(f"feeler {s}", q[:, :3], q[:, 3] + .10, FEEL, 4)


PIECES = [
    ("butterfly-fore", fore, dict(voxel=.36, quads=470, sharp=9.5, longest=5, reach=.55, glows=True)),
    ("butterfly-hind", hind, dict(voxel=.34, quads=500, sharp=9.5, longest=5, reach=.55, glows=True)),
    ("butterfly-body", body, dict(shape=body_shape, voxel=0, quads=520, sharp=10, reach=1.2)),
]
