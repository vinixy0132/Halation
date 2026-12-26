"""Things for the back: wings of a luna moth, wings of a bat, the ring behind the six wings, and a scythe.
The wings lie in the plane z = 0 with the shoulder at the origin, x to the outside and y down."""
import math
import numpy as np
import bpy
from kit import *
from trim import *

scene = open_scene("Halation - Wings")
GOLD = gold()


def where(ob):
    v = np.empty(len(ob.data.vertices) * 3, 'f')
    ob.data.vertices.foreach_get("co", v)
    v = v.reshape(-1, 3)
    return v[:, 0].astype(float), -v[:, 2].astype(float), v[:, 1].astype(float)


def outline(x, y, p):
    """Distance to a shape drawn flat as points, below zero inside."""
    x, y = np.broadcast_arrays(x, y)
    best = np.full(x.shape, 1e9)
    inside = np.zeros(x.shape, bool)
    for a, b in zip(p, np.roll(p, -1, 0)):
        dx, dy = b[0] - a[0], b[1] - a[1]
        t = np.clip(((x - a[0]) * dx + (y - a[1]) * dy) / max(1e-9, dx * dx + dy * dy), 0, 1)
        best = np.minimum(best, (x - a[0] - dx * t) ** 2 + (y - a[1] - dy * t) ** 2)
        if a[1] != b[1]:
            inside ^= ((a[1] > y) != (b[1] > y)) & (x < dx * (y - a[1]) / dy + a[0])
    return np.where(inside, -1, 1) * np.sqrt(best)


def along(x, y, p):
    """How far along a line drawn flat as points the nearest place on it is."""
    p = np.asarray(p, float)[:, :2]
    x, y = np.broadcast_arrays(x, y)
    best, far = np.full(x.shape, 1e9), np.zeros(x.shape)
    start = 0.
    for a, b in zip(p[:-1], p[1:]):
        dx, dy = b - a
        l = max(1e-9, math.hypot(dx, dy))
        t = np.clip(((x - a[0]) * dx + (y - a[1]) * dy) / l / l, 0, 1)
        d = (x - a[0] - dx * t) ** 2 + (y - a[1] - dy * t) ** 2
        far = np.where(d < best, start + t * l, far)
        best = np.minimum(best, d)
        start += l
    return far


def dust(u, v, long, wide, seed):
    """The rows of tiny scales on a moth: how light each one is and how close a place is to its end, both 0 to 1."""
    row = np.floor(u / long)
    for _ in range(2):
        side = v / wide + .5 * (row % 2)
        who = np.floor(side)
        # Their ends are round, so what lies beyond the end belongs to the next row.
        a = u / long + 1.6 * (side - who - .5) ** 2
        row = np.floor(a)
    tone = np.sin(row * 127.1 + who * 311.7 + seed) * 43758.5453
    return tone - np.floor(tone), a - row


# ---------------------------------------------------------------- luna moth
def soft(points, n):
    return curve(points, n, True)


FORE = soft([(-.4, 2.5), (5, -10), (14, -21), (25, -30), (36, -36), (42.6, -36.6), (42.4, -32.6), (38.6, -26), (36.6, -18.5), (33, -10), (25, -3), (13, 1.4), (4, 4)], 150)
HIND = soft([(-.4, -2), (10, -4.4), (22, -4.6), (30, .6), (33.6, 8), (32, 16.4), (26.4, 22), (24.4, 29), (26.6, 37), (30.6, 45), (33.4, 52.4), (31.4, 57), (26.6, 56), (22.6, 50),
             (19.6, 42), (17.6, 33), (14.4, 26.4), (8, 18), (2, 8)], 190)


def moth_wing(shape, veins, eye, front):
    def build():
        low, high = shape.min(0) - 1, shape.max(0) + 1
        loop = np.concatenate([shape, shape[:1]])

        def form(x, y, z):
            d = outline(x, y, shape)
            # Hair stands out along the hem in small tufts.
            d = d + .34 * (.5 + .5 * np.sin(along(x, y, loop) * 5.2)) * (1 - front(x, y))
            # The rim is a little thicker, and the front edge a real rib.
            rib = .30 * np.exp(-((d + .8) / .7) ** 2) + (.55 * np.exp(-((d + 1.0) / 1.0) ** 2) * front(x, y))
            wave = .35 * np.sin(np.hypot(x, y) * .22) * smooth(6, 20, np.hypot(x, y))
            net = 0
            for v in veins:
                net = np.maximum(net, np.exp(-(stroke(x, y, [(q[0], q[1], 0) for q in v]) / .28) ** 2))
            thick = .30 + rib + .22 * net * smooth(-.4, -1.6, d)
            return np.maximum(d + .1, np.abs(z - wave) - thick) * .8
        ob = volume("wing", form, (low[0], low[1], -1.9), (high[0], high[1], 1.9), .13, MOTH, 60)
        x, y, z = where(ob)
        d = -outline(x, y, shape)
        r = np.hypot(x, y)
        far = r / r.max()
        n = cloud(x * .5, y * .5, 21)
        fine = cloud(np.arctan2(y, x + 1) * 60, r * .8, 22, 3)
        c = ramp(far + .12 * (n - .5), (0, 0xF6FFF4), (.18, 0xD2F8DC), (.45, 0xA6ECC2), (.72, 0x8ADFB6), (.9, 0xB4E6D2), (1, 0xD6C8FA))
        c = over(c, 0xFFFFFF, .45 * smooth(.5, .8, fine))
        c = over(c, 0x5CB898, .30 * smooth(.5, .2, fine))
        net = np.zeros_like(x)
        for v in veins:
            net = np.maximum(net, np.exp(-(stroke(x, y, [(q[0], q[1], 0) for q in v]) / .34) ** 2))
        c = over(c, 0x4FA88C, .75 * net * smooth(.6, 1.6, d))
        # Every scale has its own shade and a darker end.
        way = -.62 if shape is FORE else .75
        u, v = x * math.cos(way) + y * math.sin(way), y * math.cos(way) - x * math.sin(way)
        tone, end = dust(u, v, .62, .58, 23)
        c = over(c, 0xFFFFFF, .20 * smooth(.62, 1, tone))
        c = over(c, 0x3E9A80, .15 * smooth(.35, 0, tone) + .24 * smooth(.70, .98, end))
        s = along(x, y, loop)
        hem = 1 - front(x, y)
        # A rosy line follows the hem, and small moons with golden hearts lie between it and the edge.
        swing = 5.6 + .55 * np.sin(s * TAU / 4.4)
        c = over(c, 0xB07AD8, .85 * hem * smooth(.62, .30, np.abs(d - swing)) * smooth(9, 14, r))
        c = over(c, 0xFFF2C8, .80 * hem * smooth(.26, .08, np.abs(d - swing - .75)) * smooth(9, 14, r))
        a, b = (s / 4.4 % 1 - .5) * 4.4, d - 3.4
        moons = np.maximum(np.hypot(a, b * 1.15) - 1.25, .95 - np.hypot(a, b * 1.15 + .75))
        c = over(c, 0x7446C8, .95 * hem * smooth(.12, -.10, moons) * smooth(9, 14, r))
        c = over(c, 0xFFD27A, .95 * hem * smooth(.12, -.08, np.hypot(a, b + .72) - .42) * smooth(9, 14, r))
        # A lavender hem, darker where the wing cuts the air.
        c = over(c, 0xC6A8FF, .92 * smooth(1.7, .9, d))
        hairs = .5 + .5 * np.sin(s * 9.5 + 1.5 * np.sin(s * 2.3))
        c = over(c, 0xFFFFFF, .75 * hem * hairs * smooth(1.3, .4, d))
        c = over(c, 0x8E66D6, .60 * hem * (1 - hairs) * smooth(1.5, .7, d))
        c = over(c, 0x7C50D2, front(x, y) * smooth(2.6, 1.5, d))
        c = over(c, 0xEADCFF, front(x, y) * smooth(.75, .3, d))
        light = (.10 + .20 * smooth(.2, .7, far))[:, None] * c * (1 - .7 * net[:, None])
        light = light + smooth(1.7, .9, d)[:, None] * (1 - front(x, y))[:, None] * np.array((.24, .18, .36))
        ex, ey, er, ea = eye
        dx, dy = x - ex, y - ey
        u, v = dx * math.cos(ea) + dy * math.sin(ea), (dy * math.cos(ea) - dx * math.sin(ea)) / .80
        q = np.hypot(u, v)
        c = over(c, 0x4A2A90, smooth(er + 1.15, er + .75, q))
        c = over(c, 0xFFD86E, smooth(er + .25, er - .05, q))
        c = over(c, 0xF07AB4, smooth(er * .74, er * .62, q))
        # Fine rays run through the iris.
        spin = np.arctan2(v, u)
        c = over(c, 0xFFF6D8, .7 * smooth(.35, .9, np.sin(spin * 22)) * smooth(er * .70, er * .80, q) * smooth(er + .1, er - .1, q))
        c = over(c, 0xA83A86, .6 * smooth(.2, .9, np.sin(spin * 17 + 1)) * smooth(er * .50, er * .56, q) * smooth(er * .74, er * .66, q))
        c = over(c, 0x431A62, smooth(er * .52, er * .40, np.hypot(u + .3, v - .35)))
        moon = smooth(.42, .22, np.abs(np.hypot(u, v + .3) - er * .62)) * smooth(-.1, -.6, v)
        c = over(c, 0xFFFFFF, moon)
        ring = smooth(er + .35, er, q)
        light = light * (1 - smooth(er + 1.1, er + .7, q))[:, None] + ring[:, None] * c * .40
        paint(ob, c, light)
        # Long hair where it grows out of the body.
        rng = np.random.default_rng(31)
        n = 420
        root = np.column_stack([rng.uniform(-.2, 5.2, n), rng.uniform(-3.2, 3.4, n), np.where(np.arange(n) % 2 == 0, .45, -.45)])
        keep = outline(root[:, 0], root[:, 1], shape) < -.5
        root = root[keep]
        out = np.column_stack([np.zeros(len(root)), np.zeros(len(root)), np.sign(root[:, 2])])
        way = root * (1, 1, 0) + (3.0, 0, 0)
        fur("hair", root, out, way, 4.6, .30, DOWN, 32, .22, .32, 6)
    return build


MOTH = painted("Moth wing", rough=.6, gloss=.12, wear=.2, dye=1, shade=.55, corner=1.0, deep=.6, glows=True)
DOWN = material("Down", 0xFFFFFF, 0xC9C6EC, shade=.5, rough=.8, gloss=.05, wear=.25, grain=.12, size=2, corner=1.0)
DOWN2 = material("Down, lilac", 0xDCD2FF, 0x9A8CD8, shade=.5, rough=.8, gloss=.05, wear=.25, dye=1, corner=1.0)
FORE_VEINS = [[(2, 0), (12, -9.5), (24, -20), (40, -34.5)], [(2, 0), (14, -8), (26, -16.5), (38.6, -27)], [(2, 0), (14, -6.2), (25, -11.6), (36.4, -18.6)], [(2, 0), (13, -4.2), (23, -7), (33, -10.6)],
              [(2, 1), (12, -2), (19, -3), (26, -3.4)], [(2, 1.6), (8, .6), (14, .8)], [(17, -14.6), (19.4, -10.6), (19, -6)]]
HIND_VEINS = [[(2, 0), (12, -1.6), (22, -2.2), (30, 1)], [(2, 1), (13, 2.2), (23, 4.2), (33, 9)], [(2, 2), (12, 5.6), (21, 10.4), (31, 17)], [(2, 2.4), (10, 8), (17, 14), (24, 23), (26, 37), (31.6, 53)],
              [(2, 3), (9, 10.6), (15, 19), (20, 30), (22.6, 42), (28.4, 54.6)], [(2, 4), (7, 11.6), (12, 20), (16, 28.6)], [(15.6, -1.8), (17.4, 3.4), (15.4, 8), (13.4, 10.4)]]
moth_fore = moth_wing(FORE, FORE_VEINS, (25.6, -20.4, 2.5, -.7), lambda x, y: smooth(1.2, -1.2, y + .92 * x - 3.0) * smooth(-1, 3, x))
moth_hind = moth_wing(HIND, HIND_VEINS, (20.6, 8.6, 2.3, .5), lambda x, y: 0 * x)


def moth_body():
    def core(x, y, z):
        return melt(egg(x, y - 5.0, z - 3.6, 2.7, 4.4, 2.6), egg(x, y - 11.8, z - 3.0, 1.8, 5.2, 1.8), 1.4)
    ob = volume("under", core, (-4, -1, -.5), (4, 18, 7.5), .2, DOWN)
    p, out = surface(ob, 2600, 5)
    lie = np.column_stack([p[:, 0] * .22, np.ones(len(p)), .10 * np.ones(len(p))])
    long = np.where(p[:, 1] < 9, 2.6, 1.7)
    band = (np.sin(p[:, 1] * 1.7) > .35) & (p[:, 1] > 8.4)
    for k, (m, w) in enumerate(((DOWN, ~band), (DOWN2, band))):
        fur(f"coat {k}", p[w], out[w], lie[w], long[w], .34, m, 6 + k, .30, .62)


def moth_body_shape():
    volume("outline", lambda x, y, z: melt(egg(x, y - 5.2, z - 3.6, 3.5, 5.2, 3.3), egg(x, y - 12.2, z - 3.0, 2.3, 5.8, 2.2), 1.4), (-5, -1, -1), (5, 19, 8), .3, DOWN)


# ---------------------------------------------------------------- bat
class Arm:
    """The bones of a leathery wing as the game spreads them in flight."""

    def __init__(self, upper, fore, hand, part, curve_):
        turn = np.radians((24, 36, 18))
        bones = np.array((upper, fore, hand)) * 32
        self.joints = np.concatenate([[(0, 0)], np.cumsum(np.column_stack([np.cos(turn), -np.sin(turn)]) * bones[:, None], 0)])
        self.f = np.linspace(0, 1, 49)
        s = np.where(self.f < part, self.f / part * 2, 2 + (self.f - part) / (1 - part))
        line = 0
        for k in (-1, 0, 1):
            at = np.clip(s + k * .22, 0, 3)
            line = line + np.column_stack([np.interp(at, range(4), self.joints[:, i]) for i in (0, 1)]) / 3
        a = np.radians(-88 + 115 * self.f ** curve_)
        self.line = np.column_stack([line, np.cos(a), -np.sin(a)])

    def root(self, f):
        return np.stack([np.interp(f, self.f, self.line[:, k]) for k in range(4)], -1)


BAT = Arm(.27, .34, .03, .44, 1.25)
FINGERS = np.array((0, .44, .63, .82, 1))
LENGTHS = np.array((21, 32, 37.5, 42, 46.))
SKIN = painted("Bat skin", rough=.5, gloss=.22, wear=.25, dye=1, shade=.6, corner=1.2, deep=.55, glows=True)
COAT = material("Bat fur", 0x54244F, 0x1C0A20, shade=.6, rough=.8, gloss=.08, wear=.35, dye=1, grain=.35, size=1.6, corner=1.0)
COAT2 = material("Bat fur, bright", 0x8C3E70, 0x34122E, shade=.6, rough=.8, gloss=.08, wear=.35, dye=1, corner=1.0)
BONE = material("Bat bone", 0x6A2C56, 0x200A20, rough=.4, gloss=.35, wear=.6, dye=1, grain=.3, size=1.2, corner=.8)
CUFF = material("Bat cuff", 0x4A2A44, 0x140812, rough=.5, gloss=.3, wear=.8, dye=1, grain=.5, size=1.4, corner=.8)
STONE = material("Bat stone", 0xFFB0D8, rough=.15, gloss=.9, dye=1, shade=.3, glow=0xFF4C94, much=.5)
CLAW = material("Bat claw", 0xFFE6C8, 0x9A5A48, rough=.25, gloss=.6, wear=.4, grain=.2, size=1.2, corner=.6)


def membrane():
    n, m = 640, 190
    f, t = np.linspace(0, 1, n), np.linspace(0, 1, m)
    i = np.clip(np.searchsorted(FINGERS, f, 'right') - 1, 0, 3)
    k = (f - FINGERS[i]) / (FINGERS[i + 1] - FINGERS[i])
    open_ = np.sin(PI * k)
    # The skin is stretched between the fingers and hangs through in clean arcs.
    reach = LENGTHS[i] + (LENGTHS[i + 1] - LENGTHS[i]) * k - np.array((7.5, 7.6, 8.2, 8.6))[i] * np.maximum(0, open_) ** .72
    # The hem is worn, with a few real tears.
    worn = .45 * smooth(.35, .8, cloud(f * 60, 0 * f + 3, 48)) + sum(w * np.maximum(0, 1 - np.abs(f - at) / .006) for at, w in ((.17, 1.3), (.31, 2.0), (.525, 1.5), (.70, 2.2), (.76, 1.0), (.93, 1.7)))
    reach = reach - worn * smooth(.05, .25, open_)
    r = BAT.root(f)
    ff, tt = np.meshgrid(f, t, indexing='ij')
    far = reach[:, None] * tt
    x, y = r[:, 0][:, None] + r[:, 2][:, None] * far, r[:, 1][:, None] + r[:, 3][:, None] * far
    o = np.repeat(open_[:, None], m, 1)
    z = .9 * o * smooth(.05, .6, tt)
    wx, wy = x + 2.4 * (cloud(x * .3, y * .3, 41) - .5), y + 2.4 * (cloud(x * .3, y * .3, 42) - .5)
    big, _ = cells(wx * .15, wy * .12, 0 * wx, 43)
    small, _ = cells(wx * .40, wy * .34, 0 * wx, 44)
    vein = np.maximum(smooth(.085, .015, big), .55 * smooth(.10, .015, small)) * smooth(1, 6, far) * smooth(.02, .35, o)
    tiny, _ = cells(wx * .95, wy * .85, 0 * wx, 46)
    hair = smooth(.13, .03, tiny) * smooth(1, 6, far) * smooth(.02, .35, o)
    rim = np.exp(-(((1 - tt) * reach[:, None] - .5) / .55) ** 2)
    fold = .5 + .5 * np.sin(ff * 120 + 1.2 * np.sin(far * .18))
    z = z + .24 * vein + .06 * hair + .12 * fold * o * tt
    p = np.stack([x, y, z], -1)
    du, dv = np.gradient(p, axis=1), np.gradient(p, axis=0)
    out = np.cross(dv, du)
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=2, keepdims=True))
    thick = (.28 + .30 * rim + .14 * vein)[..., None]
    pts = np.concatenate([(p + out * thick).reshape(-1, 3), (p - out * thick).reshape(-1, 3)])
    faces = grid(n, m) + [tuple(n * m + q for q in g[::-1]) for g in grid(n, m)]
    edge = [(0, j) for j in range(m)] + [(a, m - 1) for a in range(1, n)] + [(n - 1, j) for j in range(m - 2, -1, -1)] + [(a, 0) for a in range(n - 2, 0, -1)]
    for a, b in zip(edge, edge[1:] + edge[:1]):
        a, b = a[0] * m + a[1], b[0] * m + b[1]
        faces.append((a, b, b + n * m, a + n * m))
    ob = mesh("skin", pts, faces, SKIN, 60)
    n1 = cloud(x * .16, y * .16, 45)
    # Evening light shines through: dark at the arm, pink in the middle, amber at the hem.
    c = ramp(tt + .22 * (n1 - .5) + .10 * (o - .6), (0, 0x2A0E30), (.22, 0x5C1A50), (.48, 0xB4336E), (.70, 0xF05C82), (.88, 0xFF9468), (1, 0xFFC27A))
    c = over(c, 0x3A0E34, .62 * smooth(.42, .02, o))
    c = over(c, 0xFFD9A0, .16 * smooth(.6, 1, fold) * o * tt)
    c = over(c, 0xFFE0A8, .22 * smooth(.10, .20, big) * smooth(.30, .20, big) * tt * o)
    c = over(c, 0x7A1840, .42 * hair)
    c = over(c, 0x5A1038, .82 * vein)
    # Pale scars, and freckles that get denser towards the arm.
    freckle, who = cells(x * .8, y * .8, 0 * x, 47)
    c = over(c, 0x2E0A2A, .55 * smooth(.60, .80, freckle) * (who > .55) * smooth(.9, .2, tt))
    scar = np.minimum(np.abs(y + .42 * x - 1.8 + .5 * np.sin(x * .8)) + 9 * (np.abs(x - 27) > 5), np.abs(y + .1 * x + 6.4 + .4 * np.sin(x)) + 9 * (np.abs(x - 38) > 4))
    c = over(c, 0xE890A0, .5 * smooth(.26, .06, scar))
    c = over(c, 0x3E1030, .85 * smooth(.35, .75, rim))
    light = c * (.30 * o * smooth(.30, .95, tt) * (1 - vein) * (1 - rim))[..., None]
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2), np.concatenate([light.reshape(-1, 3)] * 2))


def membrane_shape():
    n, m = 140, 30
    f = np.linspace(0, 1, n)
    i = np.clip(np.searchsorted(FINGERS, f, 'right') - 1, 0, 3)
    k = (f - FINGERS[i]) / (FINGERS[i + 1] - FINGERS[i])
    reach = LENGTHS[i] + (LENGTHS[i + 1] - LENGTHS[i]) * k - np.array((7.5, 7.6, 8.2, 8.6))[i] * np.maximum(0, np.sin(PI * k)) ** .72
    r = BAT.root(f)
    way = np.concatenate([r[:, :2] - r[:, 2:] * .2, (r[:, :2] + r[:, 2:] * (reach + .3)[:, None])[::-1]])

    def form(x, y, z):
        a = np.clip(z * 0 + .45, 0, 9)
        return np.maximum(outline(x, y, way), np.abs(z - .45) - .62)
    volume("outline", form, (-4, -46, -1), (66, 34, 2), .40, SKIN)


def bat_arm():
    f = np.linspace(0, .52, 90)
    r = BAT.root(f)
    line = np.column_stack([r[:, 0] - r[:, 2] * .3, r[:, 1] - r[:, 3] * .3, np.zeros(90)])
    t = np.linspace(0, 1, 90)
    wide = 2.6 - 1.1 * t + .75 * np.sin(PI * np.clip(t / .46, 0, 1)) ** 1.5 + .55 * np.sin(PI * np.clip((t - .46) / .42, 0, 1)) ** 1.5
    ob = tube("under", line, wide * .85, COAT, 20)
    p, out = surface(ob, 3000, 7)
    q = np.array([np.argmin(((line - a) ** 2).sum(1)) for a in p])
    along = np.gradient(line, axis=0)[q]
    along /= np.linalg.norm(along, axis=1, keepdims=True)
    along = along + np.column_stack([r[q, 2], r[q, 3], np.zeros(len(q))]) * .35
    rng = np.random.default_rng(8)
    pick = rng.random(len(p)) < .35
    size = np.interp(q, (0, 60, 89), (1.25, 1, .55))
    for k, m in enumerate((COAT, COAT2)):
        w = pick if k else ~pick
        fur(f"coat {k}", p[w], out[w], along[w], 2.3 * size[w], .34, m, 9 + k, .22, .42)
    # A bracer of dark leather between golden cords, with a stone on both sides.
    cuff = line[50:66]
    tube("cuff", cuff, 2.72, CUFF, 40)
    for at_ in (0, 5, 10, 15):
        ring = tube(f"cuff ring {at_}", [cuff[at_] - along[0] * 0, cuff[at_] + (cuff[min(15, at_ + 1)] - cuff[max(0, at_ - 1)]) * .12], 3.0 if at_ in (0, 15) else 2.86, GOLD, 40)
    a, b = cuff[7], cuff[8]
    run = (b - a) / np.linalg.norm(b - a)
    for s in (-1, 1):
        ball(f"cuff stone {s}", a + (0, 0, s * 2.75), (1.15, 1.15, .75), STONE, 14, 20)
        tube(f"cuff lid {s}", [a + run * 1.32 * math.cos(t) + np.array((-run[1], run[0], 0)) * 1.32 * math.sin(t) + (0, 0, s * 2.8) for t in np.linspace(0, TAU, 44, False)], .26, GOLD, 8, True)
        for t in np.linspace(0, TAU, 9)[:-1]:
            for k in (3, 12):
                q = cuff[k]
                ball(f"stud {s} {k} {t:.2f}", q + np.array((-run[1], run[0], 0)) * 2.8 * math.cos(t) + (0, 0, 2.8 * math.sin(t)), .24, GOLD, 6, 9)
    # A ruff at the shoulder and a bare wrist.
    s = BAT.joints[2]
    ball("wrist", (s[0], s[1] + .3, 0), (2.0, 1.9, 1.7), BONE, 16, 22)


def bat_arm_shape():
    f = np.linspace(0, .52, 26)
    r = BAT.root(f)
    line = np.column_stack([r[:, 0] - r[:, 2] * .3, r[:, 1] - r[:, 3] * .3, np.zeros(26)])
    t = np.linspace(0, 1, 26)
    tube("outline", line, 3.2 - 1.25 * t + .6 * np.sin(PI * np.clip(t / .46, 0, 1)), COAT, 10)


def bat_finger():
    def bone(x, y, z):
        t = np.clip(y / 41, 0, 1)
        knot = np.exp(-(t / .045) ** 2) + .75 * np.exp(-((t - .40) / .028) ** 2) + .55 * np.exp(-((t - .74) / .024) ** 2)
        r = .95 - .55 * t + .60 * knot * (1 - .4 * t)
        bend = .5 * np.sin(PI * t)
        return (length(x - bend, np.maximum(0, np.maximum(-y, y - 41)), z * .9) - r) * .8
    ob = volume("bone", bone, (-2.4, -2.2, -2.2), (3, 44, 2.2), .10, BONE)
    x, y, z = spots(ob)
    # Rings like on an old horn, and small cracks along it.
    relief(ob, .05 * np.sin(y * 4.2 + np.sin(x * 2)) * smooth(2, 5, y) - .09 * smooth(.62, .80, cloud(np.arctan2(z, x) * 2.2 + 9, y * .22, 49)))
    for t in (.40, .74):
        r = .95 - .55 * t + (.60 * .75 if t < .5 else .60 * .55) * (1 - .4 * t)
        o = lathe(f"cap {t}", [(-.75, r * .8), (-.65, r + .16), (-.35, r + .20), (-.22, r + .06), (.22, r + .06), (.35, r + .20), (.65, r + .16), (.75, r * .8)], GOLD, 30)
        copies(o, [place((.5 * math.sin(PI * t), 41 * t, 0), (1, 0, 0), (0, 1, 0))])
    p = curve([(0, 40.4, 0, .60), (-.1, 42.2, 0, .55), (-.9, 44.0, 0, .34), (-2.2, 45.4, 0, .05)], 40)
    tube("claw", p[:, :3], p[:, 3], CLAW, 12)


def bat_thumb():
    p = curve([(0, -.4, 0, 1.35), (.4, 2.6, 0, 1.15), (.2, 5.6, 0, .85), (-1.4, 8.8, 0, .48), (-3.8, 10.8, 0, .04)], 70)
    ob = tube("claw", p[:, :3], p[:, 3], CLAW, 18)
    x, y, z = spots(ob)
    relief(ob, .05 * np.sin(y * 6) * smooth(7, 3, y))
    tube("claw ring", [(.36, 2.5, 0), (.41, 3.3, 0)], 1.34, GOLD, 24)
    q = curve([(0, -1.4, 0, 1.5), (.1, .2, 0, 1.75), (.35, 1.9, 0, 1.45), (.4, 2.7, 0, 1.0)], 30)
    tube("knuckle", q[:, :3], q[:, 3], BONE, 18)


# ---------------------------------------------------------------- the ring behind six wings
RAY = material("Ring light", 0xC79CFF, 0x8A4CEE, rough=.3, gloss=.6, dye=1, shade=.45, glow=0x9A5CFF, much=.62, corner=.6)
ENAMEL = material("Enamel", 0x4A2A96, 0x1C0E44, rough=.15, gloss=.8, dye=1, shade=.7, wear=.3)
GEM = material("Ring stone", 0xF6EEFF, 0xB69AF0, rough=.12, gloss=.9, shade=.6, glow=0xD8C2FF, much=.40, corner=.5)
GEM2 = material("Small ring stone", 0xA872FF, 0x5A24B8, rough=.12, gloss=.9, dye=1, shade=.6, glow=0x8A48F0, much=.40, corner=.5)
CORE = material("Ring core", 0xF4EAFF, 0xCBB0FF, rough=.3, gloss=.5, shade=.35, glow=0xE0CCFF, much=.75)


def aureole():
    a = np.linspace(0, TAU, 260, False)

    def circle(r, z=0.0):
        return np.stack([r * np.cos(a), r * np.sin(a), np.full(len(a), z)], 1)
    tube("ring", circle(12.5), .80, RAY, 14, True)
    tube("heart", circle(12.5, .55), .38, CORE, 10, True)
    for r in (11.35, 15.5):
        rope(f"wire {r}", circle(r), .36, [GOLD, GOLD], True, 1.1, 7)
    # Golden scrollwork between the light and the outer cord, seen from both sides.
    scroll = vine(TAU * 14.4 / 12, 2.1, .14, .04)

    def lace(x, y, z):
        r = np.hypot(x, y)
        return np.maximum(scroll(np.arctan2(y, x) * 14.4, r - 14.4), np.abs(z) - .34) * .8
    # Without enamel behind it the gold would be full of tiny holes.
    volume("enamel", lambda x, y, z: np.maximum(np.abs(np.hypot(x, y) - 14.1) - 1.5, np.abs(z) - .14) * .8, (-16, -16, -.5), (16, 16, .5), .1, ENAMEL)
    volume("scrolls", lace, (-16, -16, -.6), (16, 16, .6), .075, GOLD)
    # Golden clasps hold the light, evenly like the marks of a dial.
    for i in range(48):
        t = TAU * i / 48
        q = np.array((math.sin(t), -math.cos(t), 0))
        if i % 6:
            far = .95 if i % 2 else 1.25
            tube(f"clasp {i}", [q * 12.5 + (q * far * math.cos(a) + np.array((0, 0, 1.02)) * math.sin(a)) for a in np.linspace(0, TAU, 26, False)], .15, GOLD, 6, True)
    for i in range(24):
        t = TAU * i / 24
        q = np.array((math.sin(t), -math.cos(t), 0))
        big = i % 6 == 0
        far = 25 if big else 20.2 if i % 3 == 0 else 18.2
        w = 1.35 if big else .85 if i % 3 == 0 else .55
        s = np.array((q[1], -q[0], 0))
        mid = 16 + (far - 16) * .22

        def ray(x, y, z, q=q, s=s, w=w, far=far, mid=mid):
            u, v = x * q[0] + y * q[1], np.abs(x * s[0] + y * s[1])
            d = np.maximum((v - w * np.clip((far - u) / (far - mid), 0, 1)), (v - w * np.clip((u - 15.7) / (mid - 15.7), 0, 1)))
            # The big rays are cut like blades and have a slot of light in the middle.
            slot = .30 * smooth(.20, .06, v) * smooth(16.6, 17.4, u) * smooth(far - 1.6, far - 3, u) if w > .6 else 0
            return np.maximum(d, np.abs(z) - .20 - .6 * np.clip(-d, 0, 1) + slot) * .8
        c = q * (15.4 + far) / 2
        e = (far - 15.4) / 2 + 1.2
        lo, hi = c - np.abs(q) * e - np.abs(s) * 1.8 - (0, 0, 1), c + np.abs(q) * e + np.abs(s) * 1.8 + (0, 0, 1)
        volume(f"ray {i}", ray, lo, hi, .08, GOLD if i % 3 == 0 else RAY)
        if i % 3 == 0:
            for lift in (-1, 1):
                w = 1.25 if big else .85
                ball(f"stone {i} {lift}", q * 12.5 + (0, 0, .55 * lift), (w, w, .85), GEM if big else GEM2, 14, 20)
                rim = [q * (12.5 + (w + .15) * math.cos(a)) + s * (w + .15) * math.sin(a) + (0, 0, .72 * lift) for a in np.linspace(0, TAU, 40, False)]
                rope(f"setting {i} {lift}", rim, .20, [GOLD, GOLD], True, 1.4, 6)


# ---------------------------------------------------------------- scythe
IRON = material("Dark iron", 0x7C798C, 0x1C1A26, metal=.9, rough=.28, gloss=.6, wear=.7, grain=.25, corner=.7)
WOOD = material("Dark wood", 0x342C3C, 0x0E0A14, rough=.45, gloss=.35, wear=.7, grain=.5, size=1.2, corner=.8)
SILVER = material("Old silver", 0xDAD8E6, 0x55526A, metal=.9, rough=.22, gloss=.7, wear=.6, grain=.2, corner=.7)
CLAWS = material("Old bone", 0xE9DCC2, 0x7A6248, rough=.4, gloss=.35, wear=.5, grain=.4, size=1.4, corner=.8)
RIBBON = painted("Ribbon", rough=.7, gloss=.08, wear=.3, dye=1, shade=.7, corner=.8, deep=.6)
WRAP = material("Wrap", 0x4A348C, 0x160C38, rough=.6, gloss=.15, wear=.5, dye=1, grain=.25, size=1.8, corner=.6)
STEEL = painted("Scythe steel", metal=.75, rough=.22, gloss=.7, wear=.6, shade=.9, corner=1.0, deep=.6, glows=True)
EYE = material("Scythe eye", 0xE2C8FF, rough=.2, gloss=.9, dye=1, shade=.2, glow=0xA05CFF, much=.95)
OUTER = curve([(3.4, -31.2), (-1, -35.4), (-8, -38.4), (-16, -38.6), (-24, -35), (-30.6, -28.4), (-34.8, -20)], 70)
INNER = curve([(-34.8, -20), (-29.6, -25), (-23, -29), (-15.6, -30.8), (-8.4, -30.2), (-2.4, -27.6), (2.4, -26.6)], 70)


def scythe():
    way = curve([(1.2, 38, 0), (.2, 24, 0), (-.6, 8, 0), (0, -8, 0), (.9, -22, 0), (.6, -31, 0)], 260)
    k = np.linspace(0, 1, 260)
    ob = tube("shaft", way, 1.15 + .10 * np.sin(k * 40) * np.sin(k * 7) + .12 * np.cos(k * 90) ** 8, WOOD, 40)
    x, y, z = spots(ob)
    a = np.arctan2(z, x - np.interp(y, way[::-1, 1], way[::-1, 0]))
    # Deep grain that bends around two knots.
    grain = cloud(a * 2.6 + 9 + .9 * np.exp(-((y - 27) / 2.2) ** 2) + .8 * np.exp(-((y + 11) / 2) ** 2), y * .10, 53)
    relief(ob, .16 * (smooth(.3, .55, grain) - .5) - .10 * smooth(.62, .74, cloud(a * 5 + 9, y * .07, 54)))
    # Signs burnt into the wood glow faintly.
    signs = Tile(3.2, 1.9, [[(.7, -.7, .13), (.7, .7, .13)], [(.7, -.1, .13), (1.3, -.7, .13)], [(2.2, .7, .13), (2.2, -.6, .13), (2.8, 0, .13), (2.2, .3, .13)]], [(1.5, .5, .16)])
    burn = signs(y, (a % PI - PI / 2) * 1.2)
    burn = np.where((np.abs(y - 1.0) < 3.6) | (np.abs(y - 29) < 6.5), burn, 9)
    inlay(ob, material("Burnt sign", 0xC79BFF, rough=.4, dye=1, shade=.3, glow=0x8A48F0, much=.55), -burn)
    for lo, hi in ((60, 112), (150, 196)):
        q = way[lo:hi]
        rope(f"wrap {lo}", q, 1.75, [WRAP, WRAP, WRAP], False, .16, 8)
        # A thin silver cord is wound over the leather in the other direction.
        turn = np.linspace(0, TAU * len(q) / 11, 160)
        mid = np.stack([np.interp(np.linspace(0, len(q) - 1, 160), range(len(q)), q[:, j]) for j in range(3)], 1)
        for s in (0, PI):
            tube(f"cord {lo} {s:.0f}", mid + np.stack([np.cos(-turn + s), 0 * turn, np.sin(-turn + s)], 1) * 1.93, .17, SILVER, 6)
        for e in (q[0], q[-1]):
            o = lathe(f"band {lo} {e[1]:.0f}", [(-.9, 1.3), (-.8, 1.95), (-.3, 1.95), (-.2, 1.75), (.2, 1.75), (.3, 1.95), (.8, 1.95), (.9, 1.3)], SILVER, 40)
            copies(o, [place(e, (1, 0, 0), (0, 1, 0))])
    lathe("foot", [(36.6, 1.2), (36.8, 2.0), (37.6, 2.1), (38.0, 1.6), (39.0, 1.5), (41.8, .06)], IRON, 40, at=(1.2, 0, 0))
    # A short grip of bone stands out from the shaft.
    tube("grip", [(0, 9.4, 0), (1.6, 9.0, 0), (4.4, 8.7, 0), (6.8, 8.9, 0)], [.95, .80, .86, .72], CLAWS, 20)
    ball("grip end", (7.4, 8.95, 0), (1.05, 1.15, 1.15), CLAWS, 14, 20)
    for x_ in (1.9, 5.6):
        tube(f"grip ring {x_}", [(x_ - .3, 8.95, 0), (x_ + .3, 8.88, 0)], 1.0, SILVER, 24)
    # Two torn ribbons are tied below the head.
    for i, (far, side, turn) in enumerate(((17.0, 2.4, .5), (11.5, -2.0, -.6))):
        t = np.linspace(0, 1, 130)
        u = np.linspace(-1, 1, 30)
        tt, uu = np.meshgrid(t, u, indexing='ij')
        ends = far * (1 - .16 * smooth(.2, .9, cloud(uu * 3 + 5, uu * 0 + i, 55)) - .10 * np.abs(uu))
        yy = -23.4 + tt * ends
        mid = 1.3 + side * np.sin(tt * 2.6 + .2) * 1.5 + .5 * np.sin(tt * 9 + i)
        lie = turn * tt * 1.5 + .4 * np.sin(tt * 7 + i * 2)
        half = .95 * (1 - .18 * tt)
        high, tone = woven(uu * half * 1.2, yy, .34, 57)
        fold = .20 * np.sin(uu * 3 + tt * 11)
        px, pz = mid + uu * half * np.cos(lie), uu * half * np.sin(lie) + (1.25 - .4 * i) * (1 if i == 0 else -1) * smooth(0, .15, tt) + fold
        out = np.stack([-np.sin(lie), 0 * lie, np.cos(lie)], -1)
        p = np.stack([px, yy, pz], -1)
        w = (.15 + .05 * high)[..., None]
        pts = np.concatenate([(p + out * w).reshape(-1, 3), (p - out * w).reshape(-1, 3)])
        nn, mm = 130, 30
        faces = grid(nn, mm) + [tuple(nn * mm + q for q in g[::-1]) for g in grid(nn, mm)]
        edge = [(0, j) for j in range(mm)] + [(a, mm - 1) for a in range(1, nn)] + [(nn - 1, j) for j in range(mm - 2, -1, -1)] + [(a, 0) for a in range(nn - 2, 0, -1)]
        for a, b in zip(edge, edge[1:] + edge[:1]):
            a, b = a[0] * mm + a[1], b[0] * mm + b[1]
            faces.append((a, b, b + nn * mm, a + nn * mm))
        ob = mesh(f"ribbon {i}", pts, faces, RIBBON, 60)
        c = ramp(tone * .7 + high * .5, (0, 0x2A1660), (.5, 0x5732B8), (1, 0x8A62EE))
        c = over(c, 0xD8CCF4, .9 * smooth(.10, .03, np.abs(np.abs(uu) - .74)) * smooth(-.2, .3, np.sin(tt * far * 5)))
        c = over(c, 0x160A38, .6 * smooth(.84, 1, tt))
        paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    rope("knot", [(.95 + 1.55 * math.cos(t), -23.6 + .25 * math.sin(2 * t), 1.55 * math.sin(t)) for t in np.linspace(0, TAU, 60, False)], .62, [WRAP, WRAP, WRAP], True, .5, 8)
    shape = np.concatenate([OUTER, INNER[1:-1]])
    nicks = ((13, .4), (19.5, .7), (21, .35), (31, .5))
    ornament = vine(6.4, 3.0, .15)

    def signs_on(x, y, back):
        fade = smooth(-26.5, -23.5, x) * smooth(1.0, -1.5, x)
        return ornament(along(x, y, OUTER), back - 4.35) + 2 * (1 - fade)

    def blade(x, y, z):
        # The point is thinner than one step of the grid, which would leave it hanging in the air.
        d = outline(x, y, shape) - .16 * smooth(-29, -34, x)
        # It has been used: a few nicks along the edge.
        run = along(x, y, INNER)
        d = d + sum(w * np.maximum(0, 1 - np.abs(run - at) / .55) for at, w in nicks)
        edge = stroke(x, y, [(q[0], q[1], 0) for q in INNER[::7]])
        back = stroke(x, y, [(q[0], q[1], 0) for q in OUTER[::7]])
        thick = .10 + .62 * smooth(0, 3.4, edge) + .34 * smooth(1.5, .7, back)
        # A groove with signs runs along the back.
        groove = .16 * (smooth(.34, .18, np.abs(back - 1.9)) + smooth(.06, -.06, signs_on(x, y, back))) * smooth(-31, -27, x) * smooth(.9, 1.8, edge)
        # Notches run along the spine like on a saw.
        teeth = .22 * smooth(.2, .8, np.sin(along(x, y, OUTER) * 2.6)) * smooth(1.1, .5, back) * smooth(-30, -26, x)
        return np.maximum(d + teeth, np.abs(z) - thick + groove) * .8
    ob = volume("blade", blade, (-36, -40, -1.6), (4.6, -18.6, 1.6), .085, STEEL)
    x, y, z = where(ob)
    edge = stroke(x, y, [(q[0], q[1], 0) for q in INNER[::7]])
    back = stroke(x, y, [(q[0], q[1], 0) for q in OUTER[::7]])
    n = cloud(x * .9 + y * .5, y * 2.6 - x * .8, 51)
    c = ramp(edge / 6 + .3 * (n - .5), (0, 0xFFFFFF), (.18, 0xDAD2F2), (.4, 0x7E70A8), (.8, 0x3E3260), (1, 0x2A2046))
    # Folded steel shows as fine wavy bands.
    fold = np.sin(edge * 5.2 + 9 * cloud(x * .32, y * .32, 52) + .8 * np.sin(x * 1.3))
    c = over(c, 0xB9AEDC, .34 * smooth(.2, .9, fold) * smooth(.6, 1.6, edge))
    c = over(c, 0x1E1636, .30 * smooth(-.2, -.9, fold) * smooth(.6, 1.6, edge))
    c = over(c, 0xF4EEFF, .9 * smooth(1.0, .4, edge))
    # Fine lines from the whetstone.
    c = over(c, 0x8E84B4, .4 * smooth(.62, .75, cloud((x + y) * 3.2, (x - y) * .25, 56)) * smooth(1.6, .5, edge))
    groove = np.maximum(smooth(.34, .20, np.abs(back - 1.9)) * smooth(-33.0, -29.0, x), smooth(.07, -.05, signs_on(x, y, back)))
    c = over(c, 0xB47CFF, groove)
    light = groove[:, None] * np.array((.62, .34, 1.0)) + smooth(.75, .2, edge)[:, None] * np.array((.40, .28, .62))
    paint(ob, c, light)

    # The head that holds the blade, with an eye in it and a spike at the back.
    def socket(x, y, z):
        d = melt(egg(x - .6, y + 29.6, z, 3.4, 4.0, 2.1), rod(x, y, z, (.8, -25.6, 0), (.6, -34.6, 0), 1.9, 1.5), .8)
        d = melt(d, rod(x, y, z, (2.6, -30.6, 0), (9.6, -33.6, 0), 1.5, .06), .7)
        d = melt(d, rod(x, y, z, (2.4, -28.6, 0), (6.8, -26.6, 0), 1.0, .05), .5)
        return carve(d, length(x - .4, y + 29.6, np.abs(z) - 2.2) - 1.5, .2)
    ob = volume("socket", socket, (-4, -37, -3), (11, -23, 3), .085, IRON)
    x, y, z = spots(ob)
    # Lines cut around the eye and along the spikes, filled with silver.
    r = np.hypot(x - .4, y + 29.6)
    cut = np.minimum(np.abs(r - 2.55) - .12, np.abs(np.hypot(x - .4, y + 29.6) - 2.95) - .06)
    cut = np.where(x > 3.0, np.abs((x * .9 + (y + 31.6) * .3) % 1.1 - .55) - .14, cut)
    relief(ob, -.10 * smooth(.08, -.04, cut) + .05 * (cloud(x * 1.6 + 5, y * 1.6 + z, 58) - .5))
    inlay(ob, SILVER, -cut)
    for s in (-1, 1):
        for t in np.linspace(0, TAU, 11)[:-1]:
            ball(f"rivet {s} {t:.2f}", (.4 + 2.1 * math.cos(t), -29.6 + 2.1 * math.sin(t), s * 1.72), .20, SILVER, 7, 10)
    for s in (-1, 1):
        ball(f"eye {s}", (.4, -29.6, s * 1.45), (1.35, 1.35, .75), EYE, 14, 20)
        tube(f"lid {s}", [(.4 + 1.65 * math.cos(t), -29.6 + 1.65 * math.sin(t), s * 1.75) for t in np.linspace(0, TAU, 50, False)], .30, IRON, 8, True)


PIECES = [
    ("moth-fore", moth_fore, dict(voxel=.36, quads=520, sharp=9, longest=5, reach=.55, glows=True)),
    ("moth-hind", moth_hind, dict(voxel=.36, quads=540, sharp=9, longest=5, reach=.55, glows=True)),
    ("moth-body", moth_body, dict(shape=moth_body_shape, voxel=0, quads=520, sharp=10, reach=1.3)),
    ("bat-membrane", membrane, dict(shape=membrane_shape, voxel=0, quads=640, sharp=8, longest=8, reach=1.0, glows=True)),
    ("bat-arm", bat_arm, dict(shape=bat_arm_shape, voxel=0, quads=560, sharp=10, longest=3.5, reach=1.2)),
    ("bat-finger", bat_finger, dict(voxel=.16, quads=260, sharp=10, longest=4.5, reach=.3)),
    ("bat-thumb", bat_thumb, dict(voxel=.14, quads=220, sharp=12, longest=3, reach=.3)),
    ("aureole", aureole, dict(voxel=.20, quads=1200, sharp=12, longest=6, reach=.45, glows=True)),
    ("scythe", scythe, dict(voxel=.17, quads=3400, sharp=10, longest=5, reach=.4, glows=True)),
]
