"""Plain pieces for PvP: small wings, a cloth over the mouth and a thin halo. One idea each, few parts, no ornaments.
For the wings the shoulder is the origin, x runs to the outside and y down."""
import math
import numpy as np
from kit import *
from trim import *

scene = open_scene("Halation - Plain")
BLACK = material("Plain black", 0x26262C, 0x0A0A0D, metal=.15, rough=.42, gloss=.35, wear=.35, dye=1, shade=.8, corner=1.0)
GREY = material("Plain grey", 0x8C8E9A, 0x3A3B44, metal=.3, rough=.35, gloss=.4, wear=.4, dye=1, shade=.7, corner=.8)
WHITE = material("Plain white", 0xF4F5FA, 0xA9AFC4, rough=.45, gloss=.3, wear=.2, dye=1, shade=.75, corner=1.1)
SHADE = material("Plain white, shaded", 0xD3D8E8, 0x8D94AE, rough=.5, gloss=.25, wear=.2, dye=1, shade=.75, corner=1.0)
STEEL = material("Plain steel", 0x34353D, 0x101116, metal=.85, rough=.28, gloss=.6, wear=.6, dye=0, shade=.8, corner=.8)
RED = material("Plain red", 0xE0202F, 0x6E0A14, metal=.1, rough=.4, gloss=.35, wear=.3, dye=1, shade=.7, corner=.9)
SKIN = material("Plain membrane", 0x8E1420, 0x2A0509, rough=.55, gloss=.2, wear=.2, dye=1, shade=.8, corner=1.6, grain=.25, size=.5)
LIGHT = material("Plain light", 0xFFFFFF, rough=.4, gloss=0, dye=1, shade=.05, glow=0xFFFFFF, much=.95)
CLOTH = material("Plain cloth", 0x232329, 0x08080A, rough=.8, gloss=.08, wear=.15, dye=1, shade=.9, corner=1.2, grain=.2, size=3)


def feather(name, line, z, thick, mat, rim=None, every=.09):
    """A smooth feather along a line of x, y and half its width. A ridge runs down its middle."""
    p = np.array(line, float)
    w = p[:, 2].max()
    low, high = p[:, :2].min(0) - w - .4, p[:, :2].max(0) + w + .4

    def form(x, y, zz):
        d = stroke(x, y, line)
        return np.maximum(d, np.abs(zz - z) - thick * (.35 + .65 * smooth(0, -w, d))) * .85
    ob = volume(name, form, (low[0], low[1], z - thick - .3), (high[0], high[1], z + thick + .3), every, mat, 40)
    if rim:
        x, y, _ = spots(ob)
        inlay(ob, rim, stroke(x, y, line) + .34)
    return ob


def fan(roots, tips, wide, bend, z0, step, thick, mat, rim=None):
    """Feathers next to each other, every one a little in front of the last."""
    for i, (a, b) in enumerate(zip(roots, tips)):
        a, b = np.array(a, float), np.array(b, float)
        d = b - a
        side = np.array([-d[1], d[0]]) * bend
        w = wide[i] if hasattr(wide, '__len__') else wide
        line = [(*a, w * .55), (*(a + d * .3 + side * .7), w * .95), (*(a + d * .65 + side), w), (*(a + d * .88 + side * .5), w * .62), (*b, .05)]
        feather(f"feather {i}", line, z0 + step * i, thick, mat, rim)


def slim():
    """Folded, sharp and close to the back."""
    feather("arm", [(0, 1, 1.1), (4, -5, 1.35), (9.5, -10.6, 1.25), (15, -12.6, .8), (18.4, -11.8, .1)], 0, .95, BLACK, GREY)
    fan([(14.6, -11.8), (12.4, -11.0), (10.2, -9.6), (8.0, -7.4), (5.8, -4.8), (3.8, -2.4)],
        [(24.0, 11.0), (20.4, 15.6), (16.4, 17.6), (12.4, 16.6), (8.8, 13.8), (5.6, 10.6)], 2.2, -.055, .1, .22, .42, BLACK, GREY)


def small():
    """Short and white, in two rows."""
    feather("arm", [(0, .6, 1.0), (4, -4.4, 1.7), (9, -8.4, 1.75), (13.4, -9.2, 1.1), (15.6, -8.2, .2)], 0, 1.0, WHITE)
    fan([(13.4, -8.2), (11.6, -7.6), (9.6, -6.8), (7.6, -5.4), (5.6, -3.6), (3.8, -1.6)],
        [(23.4, 1.0), (21.0, 6.4), (17.2, 9.8), (13.0, 11.2), (9.0, 10.4), (5.6, 8.2)], 2.05, -.07, .1, .2, .42, WHITE, SHADE)
    fan([(12.2, -8.4), (10.2, -8.0), (8.2, -6.8), (6.2, -5.2), (4.2, -3.2)],
        [(17.4, -1.6), (14.8, 1.2), (11.8, 2.8), (8.8, 3.6), (5.8, 3.6)], 1.7, -.07, -.75, .1, .4, WHITE, SHADE)


def edge():
    """Three flat plates with one bright edge."""
    plates = [[(1.6, -1.0), (6.4, -13.6), (13.4, -20.6), (13.0, -8.8), (7.0, -.4)], [(3.4, -.2), (14.6, -8.2), (23.4, -9.6), (17.4, 1.0), (7.2, 3.0)],
              [(3.0, 2.2), (13.4, 3.4), (19.4, 8.4), (12.0, 10.2), (4.2, 6.6)]]
    for i, p in enumerate(plates):
        z = .28 * i
        panel(f"plate {i}", p, z, z + .62, STEEL, .3)
        panel(f"back {i}", p, z, z - .62, STEEL, .3)
        a, b = np.array(p[1], float), np.array(p[2], float)
        # The edge runs along the upper side, from the root to the tip.
        q = [np.array(p[0], float), a, b]
        tube(f"edge {i}", np.array([(*v, z) for v in q]), np.array([.30, .42, .10]), RED, 8)
    ball("joint", (2.6, 1.0, .4), (1.7, 1.7, 1.3), STEEL, 14, 24)
    ball("light", (2.6, 1.0, .4), (.85, .85, 1.55), RED, 12, 20)


FINGERS = [[(12.4, -13.2), (19.0, -9.8), (24.6, -2.6)], [(12.4, -13.2), (16.6, -4.6), (18.6, 6.4)], [(12.4, -13.2), (11.6, -3.0), (10.8, 9.4)]]


def demon():
    """A short bat wing with three fingers."""
    hem = [(0, .8), (6, -7.4), (12.4, -13.2), (19.0, -9.8), (24.6, -2.6), (20.4, -.4), (18.6, 6.4), (14.2, 3.4), (10.8, 9.4), (7.4, 4.8), (2.2, 6.4)]
    p = np.array(hem)

    def inside(x, y):
        x, y = np.broadcast_arrays(x, y)
        d, odd = np.full(x.shape, 1e9), np.zeros(x.shape, bool)
        for a, b in zip(p, np.roll(p, -1, 0)):
            e = b - a
            t = np.clip(((x - a[0]) * e[0] + (y - a[1]) * e[1]) / e.dot(e), 0, 1)
            d = np.minimum(d, np.hypot(x - a[0] - e[0] * t, y - a[1] - e[1] * t))
            if e[1]:
                odd = odd ^ (((a[1] > y) != (b[1] > y)) & (x < e[0] * (y - a[1]) / e[1] + a[0]))
        return np.where(odd, -d, d)
    volume("membrane", lambda x, y, z: np.maximum(inside(x, y), np.abs(z - .25 * np.sin(np.hypot(x - 12.4, y + 13.2) * .55)) - .30) * .85, (-1, -14.5, -1), (26, 11, 1), .1, SKIN, 50)
    bone = lambda name, pts, r: tube(name, curve([(x, y, 0, q) for (x, y), q in zip(pts, r)], 60)[:, :3], curve([(x, y, 0, q) for (x, y), q in zip(pts, r)], 60)[:, 3], BLACK, 12)
    bone("arm", [(0, .8), (6, -7.0), (12.4, -13.2)], [1.25, .95, 1.05])
    for i, f in enumerate(FINGERS):
        bone(f"finger {i}", f, [.85, .6, .16])
    bone("claw", [(12.2, -12.8), (11.6, -15.6), (13.2, -18.0)], [.9, .6, .06])


def lines():
    """Only the outline of a wing, drawn with light."""
    shape = [(1.6, 2), (6.4, -8.6), (13.6, -16.4), (22.8, -20.4), (21.0, -11.4), (24.0, -9.2), (19.2, -2.0), (20.6, 1.4), (14.0, 5.4), (13.6, 9.6), (6.4, 9.0)]
    def rod_(name, pts, r, closed=False):
        pts = pts + pts[:1] if closed else pts
        for i, (a, b) in enumerate(zip(pts[:-1], pts[1:])):
            tube(f"{name} {i}", np.array([(*a, 0), (*b, 0)], float), np.array([r, r]), LIGHT, 8)
            ball(f"{name} corner {i}", (*a, 0), (r, r, r), LIGHT, 8, 12)
    rod_("outline", shape, .40, True)
    rod_("vein a", [(5.0, .4), (13.0, -8.6), (21.0, -11.4)], .24)
    rod_("vein b", [(5.0, .4), (12.0, -2.6), (19.2, -2.0)], .24)
    rod_("vein c", [(5.0, .4), (9.6, 3.6), (14.0, 5.4)], .24)


BLOCKS = [".........111", ".......11221", ".....1122231", "...112223321", "..1122333321", ".11223333221", ".1223332221.", "1223322321..", "1223213221..", ".121.12211..", ".11..1221...", ".....111...."]


def pixel():
    """Made of cubes like the rest of the game. Each cube is as large as a pixel of a skin."""
    tones = {'1': BLACK, '2': GREY, '3': WHITE}
    for r, row in enumerate(BLOCKS):
        for c, k in enumerate(row):
            if k == '.':
                continue
            x, y, h = c * 2 + .2, r * 2 - 15, {'1': .8, '2': 1.0, '3': 1.2}[k]
            e = [(x + a, y + b, d) for d in (-h, h) for a, b in ((0, 0), (2, 0), (2, 2), (0, 2))]
            mesh(f"cube {r} {c}", e, [(0, 1, 2, 3), (7, 6, 5, 4), (0, 4, 5, 1), (1, 5, 6, 2), (2, 6, 7, 3), (3, 7, 4, 0)], tones[k], 20)


def around(a, k):
    """A square with round corners around the head, k from the middle."""
    c, s = np.cos(a), np.sin(a)
    r = k * (np.abs(c) ** 9 + np.abs(s) ** 9) ** (-1 / 9)
    return c * r, s * r


def bandana():
    """A black cloth over nose and mouth, tied behind the head."""
    n, m = 420, 90
    a = np.linspace(0, TAU, n, False)
    front = np.clip(-np.sin(a), 0, 1) ** 1.5
    # The eyes of a skin end six above the chin and have to stay free.
    top = -4.4 - 1.3 * front
    low = -1.3 + 1.7 * front
    v = np.linspace(0, 1, m)[:, None]
    y = top + (low - top) * v
    # Folds run from the knot to the nose and fade there.
    fold = .30 * np.sin(v * PI * 5 + 1.4 * np.cos(a)) * (1 - .55 * front) + .16 * np.sin(v * PI * 11 + 3 * np.cos(a))
    nose = .7 * np.exp(-((a - 1.5 * PI) / .16) ** 2) * np.exp(-((v - .22) / .22) ** 2)
    k = 9.45 + fold + nose + .35 * np.sin(v * PI)
    x, z = around(a, 1.0)
    out = np.stack([x * k, y + 0 * k, z * k], -1).reshape(-1, 3)
    inner = np.stack([x * 9.0 + 0 * k, y, z * 9.0 + 0 * k], -1).reshape(-1, 3)
    f = grid(m, n, wrap_c=True)
    g = [(j * n + i, j * n + (i + 1) % n) for j in (0, m - 1) for i in range(n)]
    q = m * n
    mesh("cloth", np.concatenate([out, inner]), [tuple(t) for t in f] + [tuple(q + i for i in t[::-1]) for t in f] + [(b, a_, q + a_, q + b) for a_, b in g], CLOTH, 60)
    ball("knot", (0, -3.2, 10.3), (1.7, 1.5, 1.2), CLOTH, 16, 28)
    for s in (-1, 1):
        line = curve([(s * .5, -3.0, 10.6, .5), (s * 2.0, -1.2, 11.3, 1.0), (s * 2.6, 2.4, 11.4, 1.25), (s * 3.4, 5.8, 12.0, .5)], 60)
        tube(f"end {s}", line[:, :3], line[:, 3], CLOTH, 14, flat=.3, up=(0, 0, 1))


def ring():
    a = np.linspace(0, TAU, 240, False)
    tube("ring", np.column_stack([7.2 * np.cos(a), 0 * a, 7.2 * np.sin(a)]), .46, LIGHT, 14, True)


PIECES = [
    ("slim-wing", slim, dict(voxel=.22, quads=620, sharp=9, longest=6, reach=.4)),
    ("small-wing", small, dict(voxel=.22, quads=760, sharp=9, longest=6, reach=.4)),
    ("edge-wing", edge, dict(voxel=.16, quads=420, sharp=9, crease=30, reach=.3)),
    ("demon-wing", demon, dict(voxel=.22, quads=480, sharp=9, longest=5, reach=.4)),
    ("line-wing", lines, dict(voxel=.13, quads=420, sharp=6, longest=6, reach=.25, glows=True)),
    ("pixel-wing", pixel, dict(voxel=0, quads=1600, sharp=5, crease=20, reach=.2, contrast=.6)),
    ("bandana", bandana, dict(voxel=.22, quads=900, sharp=9, longest=4, reach=.5)),
    ("thin-halo", ring, dict(voxel=.13, quads=360, sharp=6, longest=4, reach=.25, glows=True)),
]
