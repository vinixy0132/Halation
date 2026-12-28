"""The pieces of Halation Plus: the eclipse behind the head, the oni mask, the blades that fly as wings, and the two koi.
Black lacquer and dark steel, gold work, and violet light."""
import math
import bpy
import numpy as np
from kit import *
from trim import *

scene = open_scene("Halation - Plus")
GOLD = material("Plus gold", 0xF6B032, 0x8E4A0C, metal=.9, rough=.22, gloss=.7, wear=.6, grain=.10, corner=.6)
PALE = material("Plus gold, bright", 0xFFD272, 0xB8741C, metal=.8, rough=.18, gloss=.8, wear=.7, corner=.5)
LACQUER = material("Plus lacquer", 0x17131F, 0x060409, metal=.1, rough=.14, gloss=.95, wear=.35, coat=1, grain=.2, size=.5, corner=1.2)
NIGHT = material("Plus night", 0x140F20, 0x050309, metal=.1, rough=.42, gloss=.45, wear=.3, grain=.2, size=.5, corner=1.2)
STEEL = material("Plus steel", 0x3A3648, 0x120F1A, metal=.9, rough=.22, gloss=.7, wear=.5, grain=.25, size=1.4, corner=.7)
EDGE = material("Plus edge", 0xD9D4EA, 0x7C749A, metal=.9, rough=.12, gloss=1, wear=.9, corner=.4)
LIGHT = material("Plus light", 0xB48CFF, rough=.4, gloss=0, dye=1, shade=.1, glow=0x9A5CFF, much=.95)
CORONA = material("Plus corona", 0xE6D4FF, rough=.4, gloss=0, dye=1, shade=.05, glow=0xC9A2FF, much=1)
GEM = material("Plus stone", 0x8A4DFF, 0x2A0E6A, metal=.2, rough=.05, gloss=1, wear=.8, dye=1, shade=.6, corner=.6, glow=0x7A3CFF, much=.55)
DEEP = material("Plus ground", 0x241A38, 0x0B0714, metal=.3, rough=.4, gloss=.3, wear=.2, corner=.6)
BONE = material("Plus bone", 0xF3E2BE, 0x9A7440, metal=.15, rough=.28, gloss=.6, wear=.3, grain=.2, size=1.5, corner=.7)


def fold(a, n):
    """The angle to the nearest of n arms."""
    w = TAU / n
    return a - w * np.round(a / w)


def circle(r, n=360, z=0.0):
    a = np.linspace(0, TAU, n, False)
    return np.column_stack([r * np.cos(a), r * np.sin(a), np.full(n, z)])


# ---------------------------------------------------------------- eclipse: it stands upright and looks to -z and +z
SUN = 9.4


def disc():
    """The black sun. A star map is cut into both faces and laid out with gold."""
    def form(x, y, z):
        r = np.hypot(x, y)
        return np.maximum(r - SUN, np.abs(z) - .34 - .62 * np.sqrt(np.clip(1 - (r / (SUN + .3)) ** 2, 0, 1))) * .8
    ob = volume("sun", form, (-9.9, -9.9, -1.4), (9.9, 9.9, 1.4), .055, NIGHT, 40)
    x, y, z = spots(ob)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    line = np.minimum.reduce([np.abs(r - 8.45) - .13, np.abs(r - 7.75) - .06, np.abs(r - 5.1) - .07, np.abs(r - 2.0) - .09])
    ticks = np.maximum(np.abs(fold(a, 72)) * r - .055, np.abs(r - 8.1) - .24)
    hours = np.maximum(np.abs(fold(a, 12)) * r - .10, np.abs(r - 8.1) - .34)
    # A star with eight long points over eight short ones.
    long, short = fold(a + PI / 2, 8), fold(a + PI / 8 + PI / 2, 8)
    star = np.abs(np.abs(r * np.sin(long)) - .82 * np.clip(1 - (r - 2) / 3.1, 0, 1)) - .07
    star = np.where((r > 2) & (r < 5.1), star, 9)
    ray = np.where((r > 2) & (r < 3.7), np.abs(r * np.sin(short)) - .30 * np.clip(1 - (r - 2) / 1.7, 0, 1), 9)
    # Constellations between the star and the scale.
    rng = np.random.default_rng(12)
    dots, ways = np.full(r.shape, 9.), np.full(r.shape, 9.)
    for k in range(9):
        base = TAU * k / 9 + .2
        p = [(q * math.cos(base + w), q * math.sin(base + w)) for q, w in zip(rng.uniform(5.7, 7.2, 4), np.linspace(-.27, .27, 4))]
        for i, (px, py) in enumerate(p):
            dots = np.minimum(dots, np.hypot(x - px, y - py) - (.21 if i % 2 else .13))
        for (ax, ay), (bx, by) in zip(p[:-1], p[1:]):
            t = np.clip(((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2), 0, 1)
            ways = np.minimum(ways, np.hypot(x - ax - (bx - ax) * t, y - ay - (by - ay) * t) - .035)
    gold_ = np.minimum.reduce([line, ticks, hours, star, ray, ways])
    relief(ob, .07 * smooth(.05, -.03, gold_) + .10 * smooth(.05, -.05, dots))
    inlay(ob, GOLD, -gold_)
    inlay(ob, CORONA, -np.maximum(dots, 0 * dots - 9))
    for s in (-1, 1):
        ball(f"heart {s}", (0, 0, s * .82), (1.25, 1.25, .62), GEM, 20, 40)
        rope(f"heart rim {s}", circle(1.42, 200, s * 1.0), .19, (GOLD, PALE), True, 1.2, 7)
    tube("corona", circle(SUN + .05), .30, CORONA, 12, True)


def rays():
    """The ring of rays that turns around the sun. Straight blades and flames take turns."""
    inner = SUN + 1.25

    def form(x, y, z):
        r, a = np.hypot(x, y), np.arctan2(y, x)
        d = 9 + 0 * r
        for n, off, far, wide, thick, bend in ((8, 0, 7.6, 1.15, .62, 0), (8, PI / 8, 5.6, 1.0, .5, .62), (16, PI / 16, 3.0, .60, .42, .24), (32, PI / 32, 1.45, .30, .32, 0)):
            q = fold(a + off, n)
            t = np.clip((r - inner - .3) / far, 0, 1)
            side = r * np.sin(q) + bend * np.sin((r - inner) * 1.45) * smooth(0, .3, t)
            w = wide * (1 - t) ** .8 * (.62 + .55 * np.sin(PI * np.clip(t * 1.25 + .12, 0, 1))) + .03
            high = thick * (1 - .7 * t)
            blade = (np.abs(side) / w - 1 + np.abs(z) / high) * w * .55
            # A groove runs down the middle of the large ones.
            if n == 8:
                blade = np.maximum(blade, -np.maximum(np.abs(side) - .16, np.maximum(.55 * high - np.abs(z), np.abs(t - .38) - .30)))
            blade = np.maximum(blade, np.maximum(r - inner - .3 - far, inner - .2 - r))
            d = np.minimum(d, np.where(np.cos(q) > 0, blade, 9))
        return d
    k = inner + 8.3
    ob = volume("rays", form, (-k, -k, -.9), (k, k, .9), .075, PALE, 25)
    x, y, z = spots(ob)
    r, a = np.hypot(x, y), np.arctan2(y, x)
    groove = np.minimum(np.abs(r * np.sin(fold(a, 8))), 9)
    inlay(ob, LIGHT, np.where((np.abs(groove) < .15) & (r > inner + 1.0) & (r < inner + 5.3) & (np.abs(z) < .5), 1, -1))
    band = volume("band", lambda x, y, z: np.maximum(np.abs(np.hypot(x, y) - inner) - .82, np.abs(z) - .40), (-k, -k, -.6), (k, k, .6), .09, DEEP)
    scroll = vine(TAU * inner / 16, 1.4, .11)
    for s in (-1, 1):
        x, y, z = spots(band)
        on = scroll(np.arctan2(y, x) * inner, np.hypot(x, y) - inner)
        relief(band, np.where(z * s > .3, .10 * smooth(.05, -.03, on), 0))
        inlay(band, GOLD, np.where(z * s > .3, -on, -1))
    for i, r0 in enumerate((inner - .86, inner + .86)):
        rope(f"edge {i}", circle(r0, 700), .36, (GOLD, PALE), True, 1.0, 8)
    for k in range(8):
        b = TAU * k / 8
        for s in (-1, 1):
            at = (inner * math.cos(b), inner * math.sin(b), s * .42)
            ball(f"stone {k} {s}", at, (.66, .66, .5), GEM, 14, 22)
            rope(f"bed {k} {s}", circle(.80, 90) + np.array(at), .15, (GOLD, PALE), True, 1.4, 6)


# ---------------------------------------------------------------- blades: root at the top, point down, flat side to z
LONG = 40.0


def spine_x(y):
    return .0040 * np.asarray(y, float) ** 2 - .05 * np.asarray(y, float)


def half(y):
    t = np.clip(np.asarray(y, float) / LONG, 0, 1)
    return (1.55 + 1.05 * np.sin(PI * np.clip(t * 1.15 + .02, 0, 1)) ** 1.4) * np.clip((1 - t) / .30, 0, 1) ** .72


def blade():
    def form(x, y, z):
        w = np.maximum(half(y), .02)
        u = (x - spine_x(y)) / w
        # The outer edge swells three times and falls back, which leaves barbs like on a feather.
        for a, b in ((7.0, 14.5), (14.5, 21.5), (21.5, 28.0)):
            w = np.where((u > 0) & (y >= a) & (y < b), w * (1 + .42 * ((y - a) / (b - a)) ** 1.6), w)
        u = (x - spine_x(y)) / w
        ground = .66 * np.clip(1 - np.abs(u), 0, 1) ** .7
        fuller = .20 * smooth(.30, .16, np.abs(u)) * smooth(3, 5, y) * smooth(33, 27, y)
        d = np.maximum(np.abs(z) - ground + fuller, (np.abs(u) - 1) * w * .8)
        return np.maximum(d, np.maximum(1.4 - y, y - LONG)) * .8
    ob = volume("blade", form, (-3.4, .8, -1), (6.6, LONG + .3, 1), .05, STEEL, 25)
    x, y, z = spots(ob)
    u = (x - spine_x(y)) / np.maximum(half(y), .02)
    inlay(ob, EDGE, np.where((np.abs(u) > .74) & (np.abs(z) < .34), 1, -1))
    inlay(ob, LIGHT, np.where((np.abs(u) < .13) & (y > 5) & (y < 30), 1, -1))
    scroll = vine(5.2, 1.5, .12)
    # Gold vines on both sides of the groove, as far as the blade is broad.
    for s in (-1, 1):
        on = scroll(y + (0 if s > 0 else 2.6), (np.abs(u) - .45) * half(y) * 1.75)
        here = (y > 3.4) & (y < 26) & (np.sign(u) == s) & (np.abs(u) < .70) & (np.abs(u) > .19)
        relief(ob, np.where(here, .05 * smooth(.05, -.03, on), 0))
        inlay(ob, GOLD, np.where(here, -on, -1))


def hilt():
    """The gold head of a blade: a collar, two horns that curl outwards and a stone on both sides."""
    volume("collar", lambda x, y, z: np.maximum(length(x / 2.15, z / 1.05) - 1 + .05 * np.cos(np.arctan2(z, x) * 14), np.abs(y - 1.5) - .85) * .9, (-2.7, .3, -1.5), (2.7, 2.7, 1.5), .06, GOLD)
    for y in (.62, 2.38):
        a = np.linspace(0, TAU, 160, False)
        rope(f"ring {y}", np.column_stack([2.25 * np.cos(a), np.full(160, y), 1.15 * np.sin(a)]), .24, (GOLD, PALE), True, 1.1, 7, (0, 1, 0))
    for s in (-1, 1):
        line = curve([(s * 1.2, .8, 0), (s * 2.6, .2, 0), (s * 3.7, -1.2, 0), (s * 3.6, -2.9, 0), (s * 2.6, -3.5, 0), (s * 2.1, -2.7, 0), (s * 2.6, -2.2, 0)], 90)
        tube(f"horn {s}", line, .56 * np.linspace(1, .22, 90) ** .8, PALE, 14)
        line = curve([(s * 1.4, 2.1, 0), (s * 2.9, 2.7, 0), (s * 3.5, 4.2, 0), (s * 3.0, 5.6, 0)], 60)
        tube(f"thorn {s}", line, .42 * np.linspace(1, .06, 60), PALE, 12)
        brooch((0, 1.2, s * .95), (-s, 0, 0), (0, 1, 0), 1.25, 1.55, GOLD, GEM, f"stone {s}")
    tube("spike", [(0, .8, 0), (0, -2, 0), (0, -5.2, 0)], [.85, .55, .05], PALE, 8)
    ball("knob", (0, -1.3, 0), (.95, .55, .95), GOLD, 12, 24)


def whole_blade():
    blade()
    hilt()


def core():
    """What the blades fly around: a small eclipse between the shoulders, looking to the back (+z)."""
    turned("plate", (0, 0, 0), [(-1.2, .1), (-1.2, 3.0), (-.6, 4.3), (.2, 4.5), (.55, 4.1), (.6, 3.4), (.35, 3.2), (.35, .1)], LACQUER, 120)
    turned("dome", (0, 0, 0), [(.3, 3.0), (.8, 2.8), (1.25, 2.1), (1.5, 1.1), (1.58, .1)], GEM, 96)
    rope("rim", circle(4.45, 420, .25), .42, (GOLD, PALE), True, 1.0, 8)
    rope("lip", circle(3.15, 320, .55), .26, (GOLD, PALE), True, 1.2, 7)
    for k in range(12):
        a = TAU * k / 12
        c, s, far = math.cos(a), math.sin(a), 8.2 if k % 3 == 0 else 6.2
        tube(f"ray {k}", [(c * 4.4, s * 4.4, .1), (c * (far + 4.4) / 2, s * (far + 4.4) / 2, .15), (c * far, s * far, .1)], [.55, .42, .04], PALE, 8, flat=.6)
        ball(f"pearl {k}", (3.8 * math.cos(a + .26), 3.8 * math.sin(a + .26), .55), .26, PALE, 8, 12)


# ---------------------------------------------------------------- oni mask: worn on the face, in the space of the head
SOCKET = [(1.9, -8.35, .10), (3.0, -8.75, .62), (4.6, -9.55, .66), (6.2, -10.5, .12)]
GRIN = [(0, -2.75, .85), (1.8, -2.80, .95), (3.6, -3.35, .95), (5.1, -4.45, .62), (5.95, -5.7, .10)]
FACE_BACK = -8.45


def oni(x, y, z):
    a = np.abs(x)
    d = egg(x, y + 7.7, z + 6.9, 9.1, 9.0, 4.3)
    # Heavy brows that run down to the nose, cheekbones, a broad nose and a chin that sticks out.
    d = melt(d, rod(a, y, z, (1.1, -9.55, -11.6), (4.1, -11.4, -11.5), 1.15, 1.25), 1.0)
    d = melt(d, rod(a, y, z, (4.1, -11.4, -11.5), (7.6, -13.7, -9.6), 1.25, .45), .9)
    d = melt(d, egg(a - 5.5, y + 6.8, z + 10.0, 2.1, 1.5, 1.7), 1.1)
    d = melt(d, rod(x, y, z, (0, -9.6, -11.4), (0, -6.5, -12.9), .85, 1.15), .8)
    d = melt(d, egg(a - 1.35, y + 6.1, z + 12.0, 1.05, .85, 1.0), .5)
    d = melt(d, rod(a, y, z, (1.2, -5.3, -11.9), (5.4, -6.0, -10.6), .55, .45), .7)
    d = melt(d, egg(x, y + .4, z + 10.4, 2.7, 1.6, 1.9), 1.0)
    d = melt(d, rod(a, y, z, (2.0, -.7, -10.8), (6.6, -3.6, -9.3), .75, .65), .8)
    # Lips around the open mouth.
    lips = np.maximum(np.abs(stroke(a, y, GRIN) - .28) - .34, z + 9.2)
    d = melt(d, np.maximum(lips, d - .55), .35)
    # Folds over the brows and beside the nose.
    folds = .16 * np.sin((y + a * .55) * 3.6) * smooth(-10.9, -12.2, y) * smooth(5.6, 3.0, a)
    return d - folds


def mask():
    low, high = (-10, -18, -15.2), (10, 2.8, -8)

    def shell(x, y, z):
        a = np.abs(x)
        d = oni(x, y, z)
        eye, mouth = stroke(a, y, SOCKET), stroke(a, y, GRIN)
        s = np.maximum(d, -np.maximum(np.minimum(eye, mouth), -d - 1.5))
        return np.maximum(s, z - FACE_BACK)
    ob = volume("shell", shell, low, high, .05, LACQUER, 40)
    x, y, z = spots(ob)
    a = np.abs(x)
    eye, mouth = stroke(a, y, SOCKET), stroke(a, y, GRIN)
    # Gold leaf around the eyes and the mouth, and painted flames on brow and cheeks.
    lines = np.minimum(np.abs(eye - .16) - .13, np.abs(mouth - .15) - .14)
    marks = [[(0, -16.2, .04), (.0, -14.6, .42), (0, -13.2, .08)], [(1.2, -15.9, .03), (1.35, -14.4, .26), (.9, -13.0, .04)],
             [(4.9, -7.9, .04), (6.4, -7.7, .30), (7.6, -8.7, .24), (8.2, -10.2, .02)], [(5.6, -6.6, .03), (7.0, -6.2, .28), (8.1, -6.9, .16), (8.6, -8.0, .02)],
             [(6.2, -4.2, .03), (7.1, -4.4, .22), (7.9, -5.2, .03)], [(1.6, -.6, .03), (2.9, -.9, .22), (4.3, -1.9, .03)], [(0, -1.1, .20), (0, .6, .34), (0, 1.3, .04)]]
    for m in marks:
        lines = np.minimum(lines, stroke(a, y, m))
    lines = np.where(z < -8.7, lines, 9)
    relief(ob, .08 * smooth(.05, -.05, lines))
    inlay(ob, GOLD, -lines)
    volume("eyes", lambda x, y, z: np.maximum(np.maximum(np.abs(oni(x, y, z) + 1.25) - .22, stroke(np.abs(x), y, SOCKET) - .3), z - FACE_BACK), low, high, .08, CORONA)
    volume("throat", lambda x, y, z: np.maximum(np.maximum(np.abs(oni(x, y, z) + 1.35) - .2, stroke(np.abs(x), y, GRIN) - .3), z - FACE_BACK), low, high, .1, DEEP)

    def front(px, py):
        q = np.linspace(-14.5, -8.5, 240)
        d = oni(np.full(240, px), np.full(240, py), q)
        return float(q[np.argmax(d < 0)])
    for s in (-1, 1):
        # Four teeth and a fang above, three teeth and a shorter fang below.
        for way, row in ((-1, ((.62, .85, .36), (1.62, .85, .36), (2.85, 2.3, .56), (4.0, .8, .32))), (1, ((.60, .62, .34), (1.72, 1.35, .44), (2.85, .62, .32), (3.75, .6, .28)))):
            for px, far, r in row:
                mid, wide = (np.interp(px, [g[0] for g in GRIN], [g[k] for g in GRIN]) for k in (1, 2))
                f = front(px, mid) + .55
                root = mid + way * (wide + .12)
                fang = far > 1
                t = np.linspace(0, 1, 12)
                tube(f"tooth {s} {way} {px}", np.column_stack([s * px * (1 + .05 * t), root - way * far * t, f - (.75 if fang else .15) * np.sin(t * PI * .6)]),
                     r * (1 - t ** (1.3 if fang else 3)) ** (.8 if fang else .5) + .03, PALE if fang else BONE, 14, flat=.8)
        # Horns with rings at the root, black below and gold towards the tip.
        line = curve([(s * 4.2, -14.2, -10.2), (s * 5.4, -16.6, -11.3), (s * 7.4, -19.4, -11.4), (s * 8.9, -22.8, -10.0), (s * 8.7, -26.4, -7.9), (s * 7.6, -28.6, -6.6)], 220)
        t = np.linspace(0, 1, 220)
        r = 1.55 * (1 - t) ** .72 + .03 + .10 * np.abs(np.sin(t * 34)) ** .5 * (1 - t) ** 2
        horn = tube(f"horn {s}", line, r, LACQUER, 28)
        inlay(horn, PALE, spots(horn)[1] * -1 - 20.8)
        for q in (3, 12, 78):
            _, side, b = frames(line)
            n = np.linspace(0, TAU, 90, False)
            rope(f"horn ring {s} {q}", line[q] + (r[q] + .1) * (np.cos(n)[:, None] * side[q] + np.sin(n)[:, None] * b[q]), .27, (GOLD, PALE), True, 1.1, 7)
    ball("third eye", (0, -12.35, front(0, -12.35) + .1), (.62, .95, .55), GEM, 16, 26)
    rope("third rim", np.array([(0, -12.35, front(0, -12.35) + .12)]) + circle(1, 120) * np.array([.78, 1.12, 1]), .15, (GOLD, PALE), True, 1.4, 6)


def oni_cord():
    def at(a):
        c, s = math.cos(a), math.sin(a)
        k = 9.0 * (abs(c) ** 8 + abs(s) ** 8) ** (-1 / 8)
        return c * k, s * k
    silk = material("Plus silk", 0x2A2138, 0x0E0A16, rough=.55, gloss=.15, wear=.3, grain=.2, size=6, corner=.6)
    a = np.linspace(-PI / 2 + .74, PI * 1.5 - .74, 700)
    p = np.array([(x, -9.4 - .06 * (z + 9), z) for x, z in map(at, a)])
    rope("cord", p, .62, [silk, silk, GOLD], turns=.42, up=(0, 1, 0))


# ---------------------------------------------------------------- koi: nose at y = 0, tail at y = 30, back towards -z
def girth(t):
    """How wide and how high the fish is along its body, t from the nose to the root of the tail."""
    k = np.interp(t, [0, .03, .10, .22, .38, .55, .75, .90, 1], [.25, .95, 1.75, 2.45, 2.75, 2.45, 1.55, .85, .70])
    return k * .92, k * 1.10


def koi(ground, patch, belly, fin, seed):
    body = 19.0
    rows, seg = 420, 220
    t, a = np.meshgrid(np.linspace(0, 1, rows), np.linspace(0, TAU, seg, False), indexing='ij')
    wide, tall = girth(t)
    y = t * body
    scale = waves(a / TAU * 15, y / 1.25, 1.0)
    on_scales = smooth(.20, .26, t) * smooth(1.0, .92, t)
    # The gills: a rounded edge behind the head.
    gill = smooth(.16, .0, np.abs(t - .19 - .02 * np.cos(a * 2)) * body) * (np.abs(np.sin(a)) < .97)
    r = 1 + .030 * on_scales * (1 - scale) + .05 * gill
    pts = np.stack([wide * r * np.cos(a), y, tall * r * np.sin(a)], -1)
    skin = painted(f"Koi skin {seed}", rough=.25, gloss=.7, wear=.3, shade=.6, corner=.6, glows=True)
    ob = mesh("body", pts.reshape(-1, 3), grid(rows, seg, wrap_c=True, caps=True), skin, 60)
    up = -np.sin(a)
    c = over(ramp(up * .5 + .5, (0, belly), (.42, belly), (.62, ground), (1, ground)), patch,
             smooth(.49, .53, cloud(t * 4.2 + np.cos(a) * .9 + seed, np.cos(a) * 1.6 - t * 2.1 + 7, seed, 5)) * smooth(-.30, .10, up + .3 * (cloud(t * 9, a * 1.5, seed + 3) - .5)))
    edge = smooth(.55, .95, scale) * on_scales
    c = over(c, 0x120C1C if seed != 4 else 0xA88C78, .5 * edge)
    c = over(c, 0xFFF0C8, .16 * on_scales * smooth(.35, 0, scale) * smooth(0, .8, up))
    line = smooth(.11, .03, np.abs(np.sin(a) - .05) * tall) * smooth(.24, .30, t)
    paint(ob, over(c, 0xB48CFF, line * .9), ramp(line, (0, 0), (1, 0x8A4CFF)))
    for s in (-1, 1):
        ball(f"eye {s}", (s * 1.42, 1.75, -.62), (.40, .46, .46), CORONA, 12, 18)
        ball(f"pupil {s}", (s * 1.70, 1.70, -.64), (.16, .26, .26), LACQUER, 10, 14)
        rope(f"eye rim {s}", np.array([(s * 1.55, 1.75, -.62)]) + circle(.50, 70)[:, [2, 0, 1]], .10, (GOLD, PALE), True, 1.4, 6, (1, 0, 0))
        tube(f"barbel {s}", curve([(s * .7, .7, .55), (s * 1.6, .2, 1.1), (s * 2.3, .9, 1.7), (s * 2.5, 2.0, 1.9)], 40), .16 * np.linspace(1, .2, 40), GOLD, 8)

    def veil(name, root, tip, rays_, thick=.17, wave=.0):
        """A fin between two lines: thin, ribbed, with a hem that glows."""
        n, m = 90, 150
        v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, 1, m), indexing='ij')
        A, B = curve(root, m), curve(tip, m)
        p = A[None] * (1 - v[..., None]) + B[None] * v[..., None]
        d1, d2 = np.gradient(p, axis=0), np.gradient(p, axis=1)
        nn = np.cross(d1, d2)
        nn /= np.maximum(1e-9, np.linalg.norm(nn, axis=2, keepdims=True))
        rib = .5 + .5 * np.cos(u * TAU * rays_)
        p = p + nn * (wave * np.sin(u * 9 + v * 4) * v)[..., None]
        # The hem is cut into soft points, one for every ray.
        p = p - (B[None] - A[None]) * (.06 * (1 - rib) ** 2 * v ** 5)[..., None]
        h = np.maximum(.105, thick * (.6 + .4 * rib) * (1 - .4 * v))
        both = np.concatenate([(p + nn * h[..., None]).reshape(-1, 3), (p - nn * h[..., None]).reshape(-1, 3)])
        f = grid(n, m)
        k = n * m
        faces = f + [tuple(k + i for i in reversed(q)) for q in f]
        rim = [i * m for i in range(n)] + [(n - 1) * m + j for j in range(1, m)] + [i * m + m - 1 for i in range(n - 2, -1, -1)] + list(range(m - 2, 0, -1))
        faces += [(rim[i], rim[(i + 1) % len(rim)], k + rim[(i + 1) % len(rim)], k + rim[i]) for i in range(len(rim))]
        ob = mesh(name, both, faces, painted(f"{name} {seed}", rough=.4, gloss=.3, wear=.1, shade=.4, corner=.5, deep=.7, glows=True), 60)
        col = over(ramp(v, (0, ground), (.35, fin), (1, 0xC9A2FF)), 0xFFE7B0, .35 * rib * (1 - v))
        lit = ramp(np.clip(smooth(.45, 1, v) * (.35 + .65 * rib), 0, 1), (0, 0), (1, 0x8E50FF))
        paint(ob, np.concatenate([col.reshape(-1, 3)] * 2), np.concatenate([lit.reshape(-1, 3)] * 2))
    veil("back fin", [(0, 5.6, -2.7), (0, 9, -2.8), (0, 13.4, -1.7)], [(0, 7.6, -5.6), (0, 11.6, -5.5), (0, 16.4, -3.4)], 11)
    for s in (-1, 1):
        veil(f"arm fin {s}", [(s * 2.0, 4.6, 1.3), (s * 2.2, 5.4, 1.5), (s * 2.2, 6.2, 1.6)], [(s * 6.6, 5.6, 2.9), (s * 7.4, 9.0, 3.3), (s * 4.6, 11.2, 2.9)], 8)
        veil(f"belly fin {s}", [(s * 1.2, 10.6, 2.0), (s * 1.2, 11.2, 1.9), (s * 1.1, 11.8, 1.8)], [(s * 3.0, 12.4, 3.9), (s * 3.2, 14.4, 4.1), (s * 2.0, 15.8, 3.5)], 6)
        # The tail is two long veils, one up and one down.
        veil(f"tail {s}", [(0, 18.2, s * .1), (0, 18.7, s * .45), (0, 18.4, s * .75)], [(0, 25.6, s * .9), (0, 30.4, s * 4.0), (0, 26.0, s * 6.4)], 6, wave=.35)
    veil("low fin", [(0, 14.2, 1.55), (0, 15.2, 1.2), (0, 16.2, .9)], [(0, 16.4, 3.9), (0, 18.4, 3.9), (0, 19.8, 2.6)], 6)


PIECES = [
    ("eclipse-sun", disc, dict(quads=520, sharp=12, voxel=.16, crease=40, reach=.35, glows=True)),
    ("eclipse-rays", rays, dict(quads=1800, sharp=10, voxel=.13, crease=36, reach=.3, glows=True)),
    ("plus-blade", whole_blade, dict(quads=310, sharp=11, voxel=.12, crease=34, reach=.3, glows=True)),
    ("plus-core", core, dict(quads=420, sharp=9, voxel=.15, crease=36, reach=.3, glows=True)),
    ("oni", mask, dict(quads=2200, sharp=11, voxel=.13, crease=46, reach=.35, glows=True)),
    ("oni-cord", oni_cord, dict(quads=420, sharp=8, voxel=.17, longest=5, reach=.35)),
    ("koi-light", lambda: koi(0xF7F1EA, 0xF0A020, 0xFFFFFF, 0xF4D9A0, 4), dict(quads=950, sharp=11, voxel=.11, longest=3.2, crease=60, reach=.3, glows=True)),
    ("koi-dark", lambda: koi(0x1C1626, 0xF0A020, 0x3A2C50, 0x4A3568, 9), dict(quads=950, sharp=11, voxel=.11, longest=3.2, crease=60, reach=.3, glows=True)),
]
