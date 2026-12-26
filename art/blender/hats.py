"""Hats: top hat, fedora, ronin hat, cowboy hat, pirate hat, samurai helmet and headbands. The head reaches from -8 to 8 and up to y = -16, the
outer layer of a skin one unit further, so everything around it is a rounded square of about 10 and only gets round above it."""
import math
import numpy as np
import bpy
from kit import *
from trim import *

scene = open_scene("Halation - Hats")
GOLD = gold()
SILVER = material("Silver", 0xE6E9F2, 0x6A6E84, metal=.9, rough=.25, gloss=.6, wear=.5, grain=.12, corner=.7)
SILK = material("Silk", 0x26222F, 0x0A080E, rough=.3, gloss=.5, wear=.35, grain=.3, size=1.4, corner=1.2)
GEM = material("Hat gem", 0xB98CFF, 0x4A1CB0, metal=.2, rough=.05, gloss=1, wear=1, dye=1, grain=.5, size=.8, corner=.5)
QUILL = material("Quill", 0xF2EEFA, 0x9A92B4, rough=.5, gloss=.2, corner=.5)
THREADS = material("Silver thread", 0xDCD8EA, 0x4E4866, metal=.6, rough=.35, gloss=.5, wear=.4, corner=.4)
GILT = material("Gold thread", 0xF2B63C, 0x7A4210, metal=.75, rough=.3, gloss=.55, wear=.4, corner=.4)
LINING = material("Satin lining", 0x5C3EAC, 0x180A3C, rough=.25, gloss=.6, wear=.3, dye=1, corner=.6)
PLUMAGE = painted("Plumage", rough=.6, gloss=.15, wear=.2, shade=.7, corner=.5, deep=.5)
DYED = painted("Dyed plumage", rough=.6, gloss=.15, wear=.2, dye=1, shade=.7, corner=.5, deep=.5)


# ---------------------------------------------------------------- shapes that go around a head
def sq(x, z, k):
    return (np.abs(x) ** k + np.abs(z) ** k) ** (1 / k)


def both(d, e, r):
    """Inside of both, with an edge rounded by r."""
    a, b = d + r, e + r
    return np.minimum(np.maximum(a, b), 0) + np.hypot(np.maximum(a, 0), np.maximum(b, 0)) - r


def loop(w, k, y, n=240):
    """Even steps around a rounded square, starting at the player's left."""
    a = np.linspace(0, TAU, 4001)
    r = w / sq(np.cos(a), np.sin(a), k)
    p = np.stack([r * np.cos(a), r * np.sin(a)], 1)
    s = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    q = np.linspace(0, s[-1], n, False)
    return np.stack([np.interp(q, s, p[:, 0]), np.full(n, float(y)), np.interp(q, s, p[:, 1])], 1)


_a = np.linspace(-PI, PI, 4001)
_p = np.stack([np.cos(_a), np.sin(_a)], 1) * (10 / sq(np.cos(_a), np.sin(_a), 6))[:, None]
_s = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(_p, axis=0), axis=1))])


def around(x, z):
    """How far along its outline a place is, 0 at the back right corner side and 1 all the way round. The front is .25."""
    return np.interp(np.arctan2(z, x), _a, _s / _s[-1]).astype('f')


ROUND = float(_s[-1])


def where(ob):
    return spots(ob)


def side_of(x, z):
    """How far along the outline of the head a place is, in units."""
    return around(x, z) * ROUND


def twice(v):
    """The same value on both faces of a sheet()."""
    return np.concatenate([np.asarray(v, float).ravel()] * 2)


def quill(name, path, wide, tones, bars, mat, up=(0, 0, 1), cup=.28, seed=1, dark=0x1A100C):
    """A real feather: barbs that run to the tip, small gaps between them and bars across. wide(t): half its width."""
    n, m = 260, 61
    p = curve(path, n)
    _, s, b = frames(p, False, up)
    along = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    w = np.array([wide(q) for q in np.linspace(0, 1, n)])[:, None]
    lie = along[:, None] - np.abs(u) * w * .95
    hand = np.sign(u) * 7 + 20
    gap = smooth(.70, .82, cloud(lie * .55, hand, seed, 2)) * np.abs(u) ** 2
    ragged = 1 - .10 * cloud(lie * 3.1, hand, seed + 1, 2) - .42 * gap
    k = u * w * ragged
    pts = p[:, None] + b[:, None] * k[..., None] + s[:, None] * (cup * w * u ** 2 + .03 * ribs(lie, .40))[..., None]
    ob = sheet(name, pts, .17, mat)
    c = ramp(.5 + .5 * (cloud(lie * .7, hand + u, seed + 2) - .5) + .30 * (ribs(lie, .40) - .5), *tones)
    for size, much, phase in bars:
        c = over(c, dark, much * smooth(.15, .75, np.sin((lie / size + phase) * TAU)) * smooth(0, .15, np.abs(u)))
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    tube(name + " shaft", p + s * .05, np.linspace(.20, .05, n), QUILL, 8)


def sheet(name, p, thick, mat, wrap=False):
    """A bent plate through a net of points."""
    n, m, _ = p.shape
    du = np.roll(p, -1, 1) - np.roll(p, 1, 1) if wrap else np.gradient(p, axis=1)
    out = np.cross(np.gradient(p, axis=0), du)
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=2, keepdims=True))
    pts = np.concatenate([(p + out * thick / 2).reshape(-1, 3), (p - out * thick / 2).reshape(-1, 3)])
    f = grid(n, m, wrap_c=wrap)
    f = f + [tuple(n * m + q for q in g[::-1]) for g in f]
    ends = [[(i, j) for j in range(m)] + ([(i, 0)] if wrap else []) for i in (0, n - 1)] + ([] if wrap else [[(i, j) for i in range(n)] for j in (0, m - 1)])
    for line in ends:
        for a, b in zip(line, line[1:]):
            a, b = a[0] * m + a[1], b[0] * m + b[1]
            f.append((a, b, b + n * m, a + n * m))
    return mesh(name, pts, f, mat, 50)


def strands(name, lines, r, mat, seg=4, up=(0, 1, .01)):
    """Many thin threads at once: n lines of m points."""
    lines = np.asarray(lines, float)
    n, m, _ = lines.shape
    r = np.broadcast_to(np.asarray(r, float), (n, m))
    t = np.gradient(lines, axis=1)
    t /= np.maximum(1e-9, np.linalg.norm(t, axis=2, keepdims=True))
    s = np.cross(t, up)
    s /= np.maximum(1e-6, np.linalg.norm(s, axis=2, keepdims=True))
    b = np.cross(t, s)
    a = TAU * np.arange(seg) / seg
    pts = lines[:, :, None] + r[:, :, None, None] * (np.cos(a)[:, None] * s[:, :, None] + np.sin(a)[:, None] * b[:, :, None])
    one = np.array(grid(m, seg, wrap_c=True))
    faces = (one[None] + (np.arange(n) * m * seg)[:, None, None]).reshape(-1, 4)
    return mesh(name, pts.reshape(-1, 3), faces.tolist(), mat, 180)


def brim(name, edge, height, mat, thick=.34, hole=8.2, step=.11):
    """A flat ring that follows height(x, z). edge(angle) is how far out it goes."""
    def form(x, y, z):
        r = np.hypot(x, z)
        d = both(r - edge(np.arctan2(z, x)), np.abs(y - height(x, z)) * .82 - thick, .25)
        return np.maximum(d, hole - sq(x, z, 8))
    return volume(name, form, (-20, -24, -20), (20, -11, 20), step, mat)


def lined(ob, edge, height, mat):
    """Quilted satin under the brim."""
    x, y, z = spots(ob)
    r = np.hypot(x, z)
    under = y > height(x, z) + .06
    seam = np.minimum(np.abs((x + z) / 2.7 % 1 - .5), np.abs((x - z) / 2.7 % 1 - .5)) * 2.7
    inside = under & (r < edge(np.arctan2(z, x)) - 1.2)
    relief(ob, np.where(inside, .15 * smooth(0, .75, seam) - .09, 0))
    return inlay(ob, mat, np.where(inside, 1, -1))


def rim(edge, height, less=0.0, n=360, lift=0.0):
    a = np.linspace(0, TAU, n, False)
    r = np.array([edge(k) for k in a]) - less
    x, z = r * np.cos(a), r * np.sin(a)
    return np.stack([x, height(x, z) - lift, z], 1)


def plume(name, path, wide, shaft, vane, n, lean, droop, thick, seed, curl=0.0, up=(0, 0, 1)):
    """A feather along a path. wide(t): how long its barbs are, lean: how far they point to the tip, droop: how they hang."""
    rng = np.random.default_rng(seed)
    p = curve(path, 200)
    t, s, b = frames(p, False, up)
    k = np.linspace(.04, .995, n)
    i = (k * 199).astype(int)
    lines, radius = [], []
    m = 9
    u = np.linspace(0, 1, m)
    for hand in (-1, 1):
        far = np.array([wide(v) for v in k]) * rng.uniform(.88, 1.08, n)
        one = lean + rng.normal(0, .05, n)
        d = hand * b[i] * (1 - .35 * one)[:, None] + t[i] * one[:, None] + s[i] * rng.normal(0, .06, n)[:, None]
        q = p[i][:, None] + far[:, None, None] * (d[:, None] * u[None, :, None] + t[i][:, None] * (.35 * u ** 2)[None, :, None])
        q[:, :, 1] += droop * far[:, None] * u ** 2
        if curl:
            q += far[:, None, None] * curl * (s[i][:, None] * (u ** 3)[None, :, None])
        lines.append(q)
        radius.append(np.broadcast_to(thick * (1 - .8 * u ** 2), (n, m)))
    strands(name + " vane", np.concatenate(lines), np.concatenate(radius), vane)
    tube(name + " shaft", p, np.linspace(.26, .06, 200), shaft, 8)


def leaf(name, path, wide, mat, flat=.16, up=(0, 0, 1), n=26):
    """The outline of a plume."""
    p = curve(path, n)
    tube(name, p, [max(.12, wide(t)) for t in np.linspace(0, 1, n)], mat, 8, flat=flat, up=up)


def star2(x, y, big, small, n=5):
    """Distance to a flat star with a point upwards."""
    a = np.arctan2(x, -y)
    w = PI / n
    a = np.abs((a + w) % (2 * w) - w)
    r = np.hypot(x, y)
    px, py = r * np.cos(a), r * np.sin(a)
    ax, ay, bx, by = big, 0, small * math.cos(w), small * math.sin(w)
    nx, ny = by - ay, ax - bx
    q = math.hypot(nx, ny)
    return (px - ax) * nx / q + (py - ay) * ny / q


# ---------------------------------------------------------------- top hat
RIBBON = material("Ribbon", 0x3C2874, 0x120830, rough=.35, gloss=.35, wear=.25, dye=1, grain=.2, size=1.4, corner=.8)
EDGE = material("Black satin", 0x3A3446, 0x100C18, rough=.25, gloss=.55, wear=.4, grain=.2, size=1.4, corner=.7)
CARD = painted("Card", rough=.4, gloss=.2, wear=.2, shade=.7, corner=.8, deep=.6)


def bow(at, turn, high, mat, stone=True):
    """A flat bow as on a hat band: three folds of ribbed ribbon over each other and a jewel on the knot."""
    parts = []
    for i, (w, h, z) in enumerate(((3.6, .96, .30), (2.7, .84, .62), (1.8, .72, .92))):
        def fold(x, y, zz, w=w, h=h, z=z):
            ends = w - .35 * np.abs(y) / high
            return both(both(np.abs(x) - ends, np.abs(y) - high * h, .3), np.abs(zz + z - .10 * np.cos(x / w * 1.4)) - .17, .10)
        q = volume(f"fold {i}", fold, (-4.4, -high - .8, -2), (4.4, high + .8, .6), .06, mat)
        x, y, zz = spots(q)
        relief(q, -.05 * ribs(y, .42))
        inlay(q, THREADS, .07 - np.abs(np.abs(y) - high * h + .30))
        parts.append(q)
    knot = volume("knot", lambda x, y, z: both(both(np.abs(x) - .75, np.abs(y) - high * 1.04, .3), np.abs(z + .85) - .45, .2), (-1.6, -high - .8, -2), (1.6, high + .8, .6), .06, mat)
    relief(knot, -.05 * ribs(spots(knot)[0], .36))
    parts.append(knot)
    for q in parts:
        copies(q, [place(at, turn, (0, 1, 0))])
    if stone:
        out = np.cross(np.asarray(turn, float), (0, 1, 0))
        brooch(np.asarray(at, float) - out * 1.35, turn, (0, 1, 0), 1.0, 1.3, SILVER, GEM, "bow jewel")


def spade(x, y, s):
    """Distance to a spade of size s, its point up."""
    x, y = np.abs(x) / s, y / s
    leaf_ = np.maximum(np.hypot(x - .42, y - .28) - .47, -y - 9)
    top = np.maximum(x * .80 + (-y) * .60 - .60 + 0 * x, np.maximum(y - .35, -y - 1.0))
    stem = np.maximum(x - .07 - .25 * np.clip((y - .5) / .5, 0, 1) ** 2, np.maximum(.2 - y, y - 1.0))
    return np.minimum(np.minimum(leaf_, top), stem) * s


def silk_edge(a):
    return 15.6 - .9 * np.cos(a) ** 2


def silk_high(x, z):
    return -14.5 - 3.2 * smooth(9.8, 15.4, np.abs(x)) ** 1.5 * (1 - .45 * (z / 15) ** 2) + 1.0 * smooth(10, 15.6, np.abs(z)) * (1 - smooth(4, 12, np.abs(x)))


def tophat_brim():
    lined(brim("brim", silk_edge, silk_high, SILK, .30), silk_edge, silk_high, LINING)
    tube("binding", rim(silk_edge, silk_high), .56, EDGE, 10, True)
    rope("cord", rim(silk_edge, silk_high, .80, 720, .40), .20, [THREADS, THREADS], True, .55, 6)
    for less in (1.75, 2.35):
        stitches(f"row {less}", rim(silk_edge, silk_high, less, 720, .26), .085, LINING, .62, out=(0, -1, 0))


def silk_top(x, y, z, more=0.0):
    up = -14 - y
    k = np.interp(up, (0, 3.6, 8.5, 20), (8, 7, 3.4, 2.5))
    w = np.interp(up, (0, 4, 8, 12, 16, 20.4), (10.1, 9.8, 9.2, 9.05, 9.5, 10.6)) + more
    return sq(x, z, k) - w, up


FLOWER = damask(ROUND / 6, 13.2, .15)
BRANCH = vine(ROUND / 10, 2.7, .115)


def tophat_top():
    def crown(x, y, z):
        d, up = silk_top(x, y, z)
        # The lid lies a little lower than its edge.
        lid = up - 20.4 + .5 * smooth(9.2, 7.8, np.hypot(x, z))
        return both(d * .9, np.maximum(lid, -up - .3), .40)
    ob = volume("crown", crown, (-12, -35.5, -12), (12, -13, 12), .10, SILK)
    # A flower pattern woven into the silk, only visible because it shines.
    x, y, z = spots(ob)
    d = np.where(np.hypot(x, z) > 8.4, FLOWER(side_of(x, z), -14 - y - 12.3), 9)
    relief(ob, .07 * smooth(.06, -.06, d) - .02 * ribs(side_of(x, z), .33))
    inlay(ob, EDGE, -d)
    tube("lid", loop(9.95, 2.6, -34.15, 300), .30, EDGE, 8, True)

    def band(x, y, z):
        d, up = silk_top(x, y, z, .30)
        return both(d * .9, np.abs(up - 2.5) - 1.9, .16)
    ob = volume("band", band, (-12, -19, -12), (12, -13, 12), .08, RIBBON)
    x, y, z = spots(ob)
    d = BRANCH(side_of(x, z), -14 - y - 2.5)
    relief(ob, .09 * smooth(.06, -.06, d) - .05 * ribs(side_of(x, z), .46) * smooth(-.02, .1, d))
    inlay(ob, THREADS, -d)
    for up in (.72, 4.28):
        rope(f"band cord {up}", loop(10.42, 7, -14 - up, 900), .19, [THREADS, THREADS], True, .55, 6)
    bow((10.35, -16.5, 1.0), (0, 0, 1), 1.9, RIBBON)


def one_card(name, sign, ink_, at, lean):
    n, m = 210, 148
    v, u = np.meshgrid(np.linspace(-3.5, 3.5, n), np.linspace(-2.45, 2.45, m), indexing='ij')
    face = np.stack([u, v, .10 * (u / 2.45) ** 2 - .12], -1)
    back = face + (0, 0, .24)
    f = grid(n, m)
    side = [(0, j) for j in range(m)] + [(i, m - 1) for i in range(1, n)] + [(n - 1, j) for j in range(m - 2, -1, -1)] + [(i, 0) for i in range(n - 2, 0, -1)]
    faces = f + [tuple(n * m + q for q in g[::-1]) for g in f]
    for a, b in zip(side, side[1:] + side[:1]):
        a, b = a[0] * m + a[1], b[0] * m + b[1]
        faces.append((a, b, b + n * m, a + n * m))
    ob = mesh(name, np.concatenate([face.reshape(-1, 3), back.reshape(-1, 3)]), faces, CARD, 50)
    c = ramp(.5 + .5 * (cloud(u * 1.2, v * 1.2, 61) - .5), (0, 0xE8E0D0), (1, 0xFFFBF2))
    # A thin frame with a small branch in every corner.
    frame = np.maximum(np.abs(u) - 1.86, np.abs(v) - 2.92)
    c = over(c, ink_, .8 * smooth(.055, .02, np.abs(frame)))
    leaf_ = np.minimum(np.abs(np.hypot(np.abs(u) - .95, np.abs(v) - 2.1) - .55), np.abs(np.hypot(np.abs(u) - 1.35, np.abs(v) - 1.55) - .28))
    c = over(c, ink_, .55 * smooth(.07, .02, leaf_) * (frame < -.1))
    ink = np.maximum(smooth(.05, -.05, sign(u, v - .1, 1.30)), .8 * smooth(.05, .01, np.abs(sign(u, v - .1, 1.30) - .22)))
    cut = smooth(.04, -.04, sign(u, v - .1, .62))
    for s in (-1, 1):
        # A small A with a sign under it in two corners, one of them upside down.
        x, y = (u + s * 2.10) * s, (v + s * 3.02) * s
        a_ = np.minimum(np.abs(np.abs(x) - .22 * np.clip((y + .32) / .64, 0, 1)) - .06, np.maximum(np.abs(y - .10) - .05, np.abs(x) - .16))
        ink = np.maximum(ink, smooth(.03, -.03, np.maximum(a_, np.abs(y) - .32)))
        ink = np.maximum(ink, smooth(.04, -.04, sign(x, y - .68, .25)))
    c = over(c, ink_, ink)
    c = over(c, 0xF4ECDC, .75 * cut)
    c = over(c, 0xB8AE9C, .7 * smooth(.16, .04, np.minimum(2.45 - np.abs(u), 3.5 - np.abs(v))))
    c = over(c, 0x8A7C64, .35 * smooth(.62, .80, cloud(u * .9 + 3, v * .9, 62)))
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    a = math.radians(lean)
    copies(ob, [place(at, (math.cos(a), math.sin(a), .10), (-math.sin(a), math.cos(a), -.05))])


def diamond(x, y, s):
    """Distance to a diamond of size s with hollow sides."""
    x, y = np.abs(x) / s, np.abs(y) / s
    return (np.sqrt(np.maximum(x / .72, 0)) * .5 + x / .72 * .5 + np.sqrt(y) * .3 + y * .7 - 1) * .55 * s


def card():
    """Two aces stuck behind the band, the ace of spades in front."""
    one_card("ace of diamonds", diamond, 0xB02038, (-3.5, -20.7, -9.72), 9)
    one_card("ace of spades", spade, 0x17131F, (-5.2, -19.9, -10.15), -14)


# ---------------------------------------------------------------- fedora
CHARCOAL = painted("Charcoal felt", rough=.85, gloss=.05, wear=.30, shade=.95, corner=1.6, deep=.42)


def charcoal(ob):
    """Felt: thousands of short hairs pressed in every direction."""
    x, y, z = where(ob)
    n = cloud(x * .5 + y * .3, z * .5 - y * .4, 15)
    fine = cloud(x * 3.2 + y, z * 3.2 - y * 2, 16, 3)
    hair = np.maximum(cloud(x * 5 + y * 3, (z - x) * 1.1 + y * .6, 17, 2), cloud((x + z) * 1.1 - y * .7, z * 5 - y * 3, 18, 2))
    relief(ob, .035 * (hair - .6) + .05 * (fine - .5))
    return paint(ob, over(ramp(.40 * n + .40 * fine + .20 * hair, (.2, 0x1B1820), (.5, 0x2F2B36), (.8, 0x474250)), 0x6A6476, .35 * smooth(.74, .92, hair)))


def snap_edge(a):
    return 16.4 - .9 * np.cos(a) ** 2


def snap_high(x, z):
    """Down over the eyes, up at the back, almost level at the sides."""
    return -14.5 + 1.7 * smooth(8.5, 16.4, -z) - 2.3 * smooth(8.5, 16.4, z) - 1.5 * smooth(9.5, 15.5, np.abs(x)) * smooth(-13, 2, z)


def fedora_brim():
    ob = brim("brim", snap_edge, snap_high, CHARCOAL, .28)
    lined(ob, snap_edge, snap_high, LINING)
    charcoal(ob)
    tube("binding", rim(snap_edge, snap_high), .42, EDGE, 10, True)
    for i, less in enumerate((1.0, 1.7, 2.4, 3.1)):
        stitches(f"row {i}", rim(snap_edge, snap_high, less, 720, .25), .08, THREADS if i == 0 else EDGE, .58, out=(0, -1, 0))


def fedora_top():
    def crown(x, y, z):
        up = -14 - y
        k = np.interp(up, (0, 3.6, 7.5, 13), (8, 7, 3.2, 2.5))
        w = np.interp(up, (0, 4, 8, 12, 15), (10.1, 9.8, 9.35, 8.8, 8.2))
        w = w - 2.1 * np.exp(-((up - 10.6) / 2.6) ** 2 - ((z + 5.8) / 3.4) ** 2) * smooth(1.0, 4.5, np.abs(x))
        narrow = 1 - .17 * smooth(3, -9, z) * smooth(3, 10, up)
        # The crease along the top is wide behind and comes to a point in front.
        wide = 3.6 + .16 * z
        top = 13.6 - 3.0 * np.exp(-(x / wide) ** 2) * smooth(8.6, 4.0, np.abs(z - .6)) - .012 * z * z + .05 * z
        return both((sq(x / narrow, z, k) - w) * .8, np.maximum((up - top) * .74, -up - .3), 1.1)
    charcoal(volume("crown", crown, (-12, -30, -12), (12, -13, 12), .09, CHARCOAL))

    def band(x, y, z):
        up = -14 - y
        return both((sq(x, z, 7) - 10.12) * .9, np.abs(up - 2.6) - 2.0, .16)
    ob = volume("band", band, (-12, -19.2, -12), (12, -13, 12), .08, RIBBON)
    x, y, z = spots(ob)
    up = -14 - y - 2.6
    relief(ob, -.06 * ribs(side_of(x, z), .46))
    inlay(ob, THREADS, .075 - np.minimum(np.abs(np.abs(up - .1) - 1.45), np.abs(np.abs(up - .1) - 1.15)))
    bow((10.35, -16.6, .6), (0, 0, 1), 2.0, RIBBON)
    # Two feathers behind the bow, one of a pheasant and one dyed.
    brown = ((.2, 0x5A3018), (.5, 0xA8683A), (.8, 0xE2B87A))
    violet = ((.2, 0x2A1460), (.5, 0x6A45C8), (.8, 0xB79AF8))
    quill("dyed feather", [(10.9, -16.4, 2.6), (11.3, -19.6, 5.0), (11.2, -23.6, 7.6), (10.4, -27.6, 9.6)], lambda t: 1.55 * math.sin(PI * min(1, .10 + t * .90)) ** .6, violet, ((1.9, .45, 0),), DYED, (1, 0, 0), seed=31, dark=0x160A34)
    quill("pheasant feather", [(11.5, -16.2, 1.6), (12.0, -19.4, 3.2), (12.2, -23.0, 4.6), (12.0, -26.4, 5.4)], lambda t: 1.35 * math.sin(PI * min(1, .10 + t * .90)) ** .6, brown, ((1.5, .85, 0), (.75, .25, .3)), PLUMAGE, (1, 0, 0), seed=32)
    # A thin chain that hangs in loose bows from pin to pin.
    ring = loop(10.62, 7, 0, 1200)
    s = np.arange(1200) / 1200
    pins = 5
    y = -18.0 + 1.9 * np.abs(np.sin(PI * (s * pins + .30))) ** 1.0
    line = np.column_stack([ring[:, 0], y, ring[:, 2]])
    keep = [i for i in range(0, 1200, 8) if not (line[i][0] > 9 and abs(line[i][2] - .6) < 3.6)]
    t = np.roll(line, -1, 0) - np.roll(line, 1, 0)
    a = np.linspace(0, TAU, 14, False)
    link = tube("link", np.stack([.46 * np.cos(a), .27 * np.sin(a), 0 * a], 1), .10, SILVER, 6, True)
    places = []
    for q, i in enumerate(keep):
        out = np.array((line[i][0], 0, line[i][2])) / max(1e-6, math.hypot(line[i][0], line[i][2]))
        side = np.cross(t[i], out)
        places.append(place(line[i], t[i], side if q % 2 else side * .35 + out))
    copies(link, places)
    for j in range(pins):
        i = int(((j - .30) / pins % 1) * 1200)
        q = line[i]
        if q[0] > 9 and abs(q[2] - .6) < 3.6:
            continue
        ball(f"pin {j}", (q[0] * 1.01, q[1], q[2] * 1.01), .42, SILVER, 10, 14)


# ---------------------------------------------------------------- ronin hat
STRAW = painted("Old straw", rough=.75, gloss=.08, wear=.35, shade=.95, corner=1.1, deep=.40)
CLOTH = material("Old cloth", 0x43307C, 0x150A30, rough=.8, gloss=.06, wear=.45, dye=1, grain=.45, size=1.1, corner=.9)


def ronin_high(r):
    return -27.4 + 14.4 * (np.clip(r, 0, 30) / 19.6) ** 1.12


def ronin_edge(a):
    """Old and worn: pieces have broken off the rim."""
    e = 19.4 + .12 * np.sin(a * 7) + .10 * np.sin(a * 17 + 1)
    for at, wide, deep in ((2.35, .12, 2.0), (.55, .05, 1.0)):
        e = e - deep * np.exp(-(((a - at + PI) % TAU - PI) / wide) ** 2)
    return e


def ronin():
    ribs = 64

    def form(x, y, z):
        r = np.hypot(x, z)
        a = np.arctan2(z, x)
        # Split bamboo side by side, held by rows of thread.
        s = a / TAU * ribs * np.where(r > 10.4, 2, 1)
        strip = np.abs(np.sin(PI * s)) ** .45
        thread = np.exp(-(((r - 1.6) % 2.9 - 1.45) / .16) ** 2)
        bump = .34 * strip * (1 - .8 * thread) - .20
        d = np.abs(y - ronin_high(r)) * .80 - .36 - bump * smooth(1.5, 3.5, r)
        return np.maximum(d, (r - ronin_edge(a)) * .8)
    ob = volume("straw", form, (-20.6, -28.6, -20.6), (20.6, -11.6, 20.6), .105, STRAW, 70)
    x, y, z = where(ob)
    r, a = np.hypot(x, z), np.arctan2(z, x)
    s = a / TAU * ribs * np.where(r > 10.4, 2, 1)
    one = cloud(np.floor(s) * 7.3 + .5, 0 * s + .5, 71, 1)
    n = cloud(x * .22, z * .22, 72)
    grain = cloud(a * 60, r * .5, 73, 3)
    c = ramp(.42 * one + .40 * n + .30 * grain, (.1, 0x17120F), (.4, 0x33281F), (.7, 0x54422F), (1, 0x7E6646))
    c = over(c, 0x0C0908, .85 * smooth(.30, .10, np.abs(np.sin(PI * s))) * smooth(2, 4, r))
    c = over(c, 0x8A7048, .55 * np.exp(-(((r - 1.6) % 2.9 - 1.45) / .20) ** 2) * smooth(3, 4, r))
    c = over(c, 0x120E0C, .60 * smooth(ronin_high(r) + .1, ronin_high(r) + .5, y))
    paint(ob, c)
    # Straws that came loose at the rim.
    rng = np.random.default_rng(9)
    a = rng.uniform(0, TAU, 44)
    r0 = ronin_edge(a) - 1.4
    r1 = ronin_edge(a) + rng.uniform(.1, 1.0, 44)
    b = a + rng.normal(0, .05, 44)
    q = np.stack([np.stack([r0 * np.cos(a), ronin_high(r0) + rng.uniform(-.2, .3, 44), r0 * np.sin(a)], 1),
                  np.stack([(r0 + r1) / 2 * np.cos((a + b) / 2), ronin_high((r0 + r1) / 2) + rng.uniform(-.1, .3, 44), (r0 + r1) / 2 * np.sin((a + b) / 2)], 1),
                  np.stack([r1 * np.cos(b), ronin_high(r1) + rng.uniform(-.2, .9, 44), r1 * np.sin(b)], 1)], 1)
    loose = material("Loose straw", 0x5E4A32, 0x241A12, rough=.7, gloss=.1, corner=.5)
    strands("loose", q, np.tile((.17, .15, .08), (44, 1)), loose, 5)
    # Hoops that hold it together, a knot of cord on the point.
    a = np.linspace(0, TAU, 260, False)
    for r, w in ((3.4, .34), (11.6, .26)):
        rope(f"hoop {r}", np.stack([r * np.cos(a), np.full(260, ronin_high(r) - .50), r * np.sin(a)], 1), w, [LEATHER, LEATHER], True, .5, 7)
    lathe("cap", [(-26.2, 2.7), (-26.9, 2.6), (-27.9, 1.8), (-28.5, 1.0), (-28.7, .3)], LEATHER, 60, lambda a, y: .12 * math.cos(a * 14))
    # A strip of cloth tied around it, creased and torn at the edges.
    n, m = 84, 1500
    a, u = np.meshgrid(np.linspace(0, TAU, m, False), np.linspace(0, 1, n))
    tear = .55 * (cloud(np.cos(a) * 9 + 20, np.sin(a) * 9 + 20, 74, 3) - .5)
    r = 6.0 + 3.6 * u + tear * (np.abs(u - .5) * 2) ** 3
    high, _ = woven(a * 44, u * 11, 1)
    lift = .62 + .20 * np.sin(u * 13 + 2.2 * np.sin(a * 3) + a * 2) * np.sin(PI * u) ** .5 + .03 * high
    p = np.stack([r * np.cos(a), ronin_high(r) - lift, r * np.sin(a)], -1)
    ob = sheet("strip", p, .34, CLOTH, True)
    inlay(ob, material("Faded print", 0x8468C8, 0x2E1E60, rough=.8, gloss=.04, wear=.15, dye=1, grain=.5, size=1.2, corner=.6), twice(waves(a * 15 / TAU * 2.9, u * 3.6, 2.9) - .62 - .5 * smooth(.55, .72, cloud(np.cos(a) * 5 + 9, np.sin(a) * 5 + 9 + u, 75))))
    # Wooden prayer beads around the point.
    wood = material("Bead wood", 0x7A3420, 0x1E0A06, rough=.25, gloss=.6, wear=.6, grain=.6, size=2.2, corner=.6)
    for i in range(30):
        b = TAU * i / 30
        big = i == 23
        ball(f"bead {i}", (4.75 * math.cos(b), ronin_high(4.75) - .66 - .25 * big, 4.75 * math.sin(b)), .72 if big else .47, GEM if big else wood, 12, 18)
    # A patch sewn over an old hole.
    v, w = np.meshgrid(np.linspace(-1, 1, 70), np.linspace(-1, 1, 70), indexing='ij')
    r2, a2 = 14.6 + v * 2.3 + .12 * np.sin(w * 7), -1.02 + w * .165 + .012 * np.sin(v * 6)
    high, _ = woven(v * 9, w * 9, 1)
    q = np.stack([r2 * np.cos(a2), ronin_high(r2) - .52 - .07 * high - .08 * np.sin(v * 4) * np.sin(w * 3), r2 * np.sin(a2)], -1)
    sheet("patch", q, .26, CLOTH)
    edge = np.concatenate([q[4:-4, 4], q[-5, 4:-4], q[-5:4:-1, -5], q[4, -5:4:-1]])
    stitches("patch seam", edge, .13, THREAD, .80, .55, out=(0, -1, 0))
    k = np.array((0, ronin_high(8.0) - 1.0, 8.0))
    volume("knot", lambda x, y, z: melt(egg(x, y - k[1], z - k[2], 1.7, 1.5, 1.4), egg(x - .9, y - k[1] - .5, z - k[2] - .5, 1.1, 1.2, 1.1), .4) - .14 * np.sin(x * 5 + y * 3), k - 3.2, k + 3.2, .10, CLOTH)


# ---------------------------------------------------------------- cowboy hat
FELT = painted("Felt", rough=.8, gloss=.06, wear=.30, shade=.85, corner=1.6, deep=.45)
LEATHER = material("Leather", 0x6A3A1E, 0x24100A, rough=.5, gloss=.25, wear=.6, grain=.4, size=1.6, corner=.7)
THREAD = material("Thread", 0xF0D8A8, 0x9A7A48, rough=.7, corner=.4)
CORD = material("Cord", 0x9A6CF6, 0x3A1886, rough=.6, gloss=.15, wear=.4, dye=1, grain=.2, size=2, corner=.6)


def felt(ob, dark):
    x, y, z = where(ob)
    n = cloud(x * .5 + y * .3, z * .5 - y * .4, 3) - .5
    fine = cloud(x * 3 + y, z * 3 - y * 2, 5, 3) - .5
    hair = np.maximum(cloud(x * 5 + y * 3, (z - x) * 1.1 + y * .6, 17, 2), cloud((x + z) * 1.1 - y * .7, z * 5 - y * 3, 18, 2))
    relief(ob, .035 * (hair - .6) + .05 * fine)
    c = ramp(.5 + n * .8 + fine * .45 + .25 * (hair - .6), (0, 0x6E4524), (.5, 0x9A6638), (1, 0xC08C58))
    c = over(c, 0xD8AE7E, .28 * smooth(.74, .92, hair))
    return paint(ob, over(c, 0x3C2010, dark(x, y, z) * (.75 + .5 * n)))


def west_edge(a):
    return 17.4 - 1.4 * np.cos(a) ** 2 + .35 * np.cos(a * 4)


def west_high(x, z):
    side = smooth(8.6, 17.5, np.abs(x)) ** 1.25
    return -14.6 - 8.2 * side * (1 - .42 * (z / 17) ** 2) + 1.5 * smooth(10, 17.5, np.abs(z)) * (1 - smooth(3, 13, np.abs(x)))


def cowboy_brim():
    ob = brim("brim", west_edge, west_high, FELT, .36)
    felt(ob, lambda x, y, z: .55 * smooth(12.5, 9.5, sq(x, z, 6)) + .25 * smooth(15.2, 17, np.hypot(x, z)))
    tube("binding", rim(west_edge, west_high), .58, LEATHER, 10, True)
    for s in (-1, 1):
        inner = rim(west_edge, west_high, 1.2, lift=s * .34)
        i = np.linspace(0, 359, 130).astype(int)
        strands(f"stitches {s}", np.stack([inner[i], (inner[i] + inner[(i + 1) % 360]) / 2, inner[(i + 1) % 360]], 1), .11, THREAD)
        stitches(f"second row {s}", rim(west_edge, west_high, 2.0, 720, s * .36), .09, THREAD, .70, out=(0, -s, 0))
    # A strip of rawhide wound around the edge.
    a = np.linspace(0, TAU, 150, False)
    turns = []
    for less, lift, on in ((1.05, .42, 0), (.35, .74, .25), (-.42, .42, .5), (-.62, 0, .6), (-.42, -.42, .7), (.35, -.74, .85), (1.05, -.42, 1)):
        b = a + on * TAU / 150 * .9
        r = np.array([west_edge(k) for k in b]) - less
        x, z = r * np.cos(b), r * np.sin(b)
        turns.append(np.stack([x, west_high(x, z) - lift, z], 1))
    strands("lacing", np.stack(turns, 1), .20, material("Rawhide", 0xC08A54, 0x4A2810, rough=.6, gloss=.15, wear=.5, grain=.3, size=2, corner=.5), 6)


TOOLED = painted("Tooled leather", rough=.45, gloss=.3, wear=.6, shade=.9, corner=.6, deep=.45)
ROSES = vine(ROUND / 9, 2.5, .15)


def cowboy_top():
    def crown(x, y, z):
        up = -14 - y
        k = np.interp(up, (0, 3.6, 7.5, 14), (8, 7, 3.0, 2.3))
        w = np.interp(up, (0, 4, 8, 12, 16), (10.1, 9.8, 9.3, 8.6, 7.8))
        # Two dents in front where a hand would take it, and a long crease along the top.
        w = w - 2.4 * np.exp(-((up - 11.4) / 3.0) ** 2 - ((z + 6.2) / 4.0) ** 2)
        wide = np.interp(up, (0, 6, 14), (1, 1, .90))
        top = 15.4 - 3.4 * np.exp(-(x / 2.5) ** 2) * smooth(9.5, 5.5, np.abs(z - .5)) - .016 * (z - 2) ** 2 + .5 * np.exp(-((np.abs(x) - 4.4) / 2) ** 2)
        return both((sq(x / wide, z, k) - w) * .8, np.maximum((up - top) * .72, -up - .3), 1.5)
    ob = volume("crown", crown, (-12, -31, -12), (12, -13, 12), .13, FELT)
    felt(ob, lambda x, y, z: .6 * smooth(-20.6, -18.2, y) + .35 * np.exp(-(x / 1.6) ** 2) * smooth(-22, -25, y))

    def band(x, y, z):
        up = -14 - y
        return both((sq(x, z, 7) - 10.2) * .9, np.abs(up - 2.5) - 1.9, .3)
    ob = volume("band", band, (-12, -19.5, -12), (12, -13, 12), .08, TOOLED)
    # Flowers and leaves cut into the leather, dark where it was pressed down.
    x, y, z = spots(ob)
    d = ROSES(side_of(x, z), -14 - y - 2.5)
    relief(ob, .14 * smooth(.10, -.10, d) - .11)
    n = cloud(side_of(x, z) * 2, y * 2, 21)
    c = over(ramp(n, (.2, 0x7A431F), (.8, 0xB06C36)), 0x24110A, .92 * smooth(-.04, .10, d) * (.8 + .4 * n))
    paint(ob, over(c, 0xE0A468, .5 * smooth(-.14, -.22, d)))
    for h in (1.45, 4.0):
        rope(f"braid {h}", loop(10.42, 7, -14 - h, 420), .42, [CORD, LEATHER, CORD], True, .22, 7)
    ring = loop(10.45, 7, -16.5, 400)
    t, _, _ = frames(ring, True)
    for j, i in enumerate(np.linspace(0, 400, 12, False).astype(int)):
        if abs(ring[i][0]) < 3 and ring[i][2] < 0:
            continue
        out = np.cross(t[i], (0, 1, 0))
        out = out if out.dot(ring[i]) > 0 else -out
        o = lathe(f"concho {j}", [(-.4, 1.15), (.05, 1.22), (.25, 1.12), (.32, .86), (.24, .70), (.40, .52), (.62, .30), (.68, .02)], SILVER, 48, lambda a, y: .09 * math.cos(a * 12))
        copies(o, [place(ring[i], t[i], out)])
    # A star in front.
    z0 = -11.0

    def badge(x, y, z):
        d = star2(x, y + 17.0, 3.7, 1.75)
        thick = .22 + .80 * np.clip(-d / 1.5, 0, 1) - .13 * smooth(.10, .02, np.abs(d + .42)) - .10 * smooth(.09, .02, np.abs(np.hypot(x, y + 17.0) - 1.28))
        return np.maximum(d, np.abs(z - z0) - thick) * .8
    volume("star", badge, (-4.4, -21.6, z0 - 1.6), (4.4, -13, z0 + 1.4), .08, GOLD)
    for i in range(5):
        a = TAU * i / 5
        ball(f"tip {i}", (3.75 * math.sin(a), -17.0 - 3.75 * math.cos(a), z0 - .1), .46, GOLD, 10, 14)
    ball("star stone", (0, -17.0, z0 - .95), (.86, .86, .55), GEM, 14, 22)
    a = np.linspace(0, TAU, 90, False)
    rope("star ring", np.stack([1.02 * np.cos(a), -17.0 + 1.02 * np.sin(a), np.full(90, z0 - 1.02)], 1), .15, [GOLD, GOLD], True, 1.0, 6)
    # Air holes in the felt and a feather in the band.
    for s in (-1, 1):
        for q in (-2.2, 2.2):
            tube(f"eyelet {s} {q}", np.stack([np.full(90, s * 9.42), -21.6 + .52 * np.cos(a), q + .52 * np.sin(a)], 1), .17, SILVER, 8, True)
            ball(f"hole {s} {q}", (s * 9.25, -21.6, q), (.2, .42, .42), SILK, 8, 12)
    quill("feather", [(11.0, -16.2, 3.4), (11.4, -19.2, 6.2), (11.2, -22.8, 9.2), (10.2, -26.0, 11.8)], lambda t: 1.6 * math.sin(PI * min(1, .10 + t * .90)) ** .6, ((.2, 0xB8A890), (.5, 0xE8DCC8), (.8, 0xFFFAF0)), ((3.2, .9, .1),), PLUMAGE, (1, 0, 0), seed=33, dark=0x241814)


# ---------------------------------------------------------------- pirate hat
HIDE = painted("Hide", rough=.5, gloss=.25, wear=.55, shade=.9, corner=1.6, deep=.4)
BONE = material("Bone", 0xF4EAD4, 0x7A6648, rough=.5, gloss=.25, wear=.4, grain=.2, size=1.6, corner=.9)


def flap(a, u):
    """The brim, turned up in front and behind, so that it ends in a point on both sides."""
    c, s = np.cos(a), np.sin(a)
    front, back = np.maximum(0, -s), np.maximum(0, s)
    base = 9.8 / sq(c, s, 7)
    rise = 2.6 + 11.4 * front ** 1.25 + 7.2 * back ** 1.4 + .35 * np.sin(a * 9 + 1)
    out = 9.4 * np.abs(c) ** 3.2 + 2.9 * front ** 2 + 2.2 * back ** 2
    r = base + out * (1 - (1 - u) ** 1.8) + .22 * np.sin(a * 14) * u ** 2
    return np.stack([r * c, -14.1 - rise * u ** 1.45 + .8 * np.sin(PI * u) * np.abs(c) ** 2, r * s], -1)


GARLAND = vine(7.6, 5.0, .15)


def pirate():
    def crown(x, y, z):
        up = -14 - y
        k = np.interp(up, (0, 3.6, 8, 11), (8, 7, 3, 2.2))
        w = 9.9 * np.maximum(.02, 1 - np.clip((up - 3) / 8.6, 0, 1) ** 2.8) ** (1 / 2.8)
        return np.maximum((sq(x, z, k) - w) * .7, np.maximum(-up - .3, up - 11.35))
    ob = volume("crown", crown, (-11, -27, -11), (11, -13, 11), .16, HIDE)

    def worn(ob):
        x, y, z = where(ob)
        n = cloud(x * .6 + y * .5, z * .6 - y * .3, 7)
        c = ramp(n + .35 * (cloud(x * 3 - y, z * 3 + y * 2, 9, 3) - .5), (.1, 0x18121C), (.5, 0x2E2430), (.85, 0x57444E))
        return paint(ob, c)
    worn(ob)
    a, u = np.meshgrid(np.linspace(0, TAU, 1700, False), np.linspace(0, 1, 170))
    q = flap(a, u)
    ob = worn(sheet("flap", q, .55, HIDE, True))
    # Gold embroidery on both sides of the skull and along the back.
    way = np.linalg.norm(np.diff(q[100], axis=0, append=q[100][:1]), axis=1)
    s = np.broadcast_to(np.cumsum(way) - way[:1], a.shape)
    tall = np.linalg.norm(q[-1] - q[0], axis=1)[None]
    free = np.minimum(smooth(.56, .64, np.abs((a - 1.5 * PI + PI) % TAU - PI)), smooth(.0, .05, np.abs((a - 1.5 * PI + PI) % TAU - PI)))
    line_ = GARLAND(s * GARLAND.wide * round(float(way.sum()) / GARLAND.wide) / float(way.sum()), (u - .50) * tall * .62 * 5.2 / np.maximum(4.2, tall * .44))
    mask = twice(np.where((free > .5) & (u > .14) & (u < .78), -line_, -1))
    relief(ob, .11 * smooth(-.05, .08, mask) + .05 * (twice(cloud(s * 1.6, u * tall * 1.6, 22, 3)) - .5))
    inlay(ob, GILT, mask)
    line = np.linspace(0, TAU, 640, False)
    rope("braid", flap(line, np.ones(640)), .74, [GOLD, GOLD, material("Braid", 0xC87C14, 0x6A3606, metal=.8, rough=.35, gloss=.5, wear=.4, corner=.5)], True, .26, 7)
    for v, r in ((.90, .13), (.84, .20)):
        tube(f"line {v}", flap(line, np.full(640, v)) , r + .22, GOLD, 8, True)
    fine = np.linspace(0, TAU, 1600, False)
    out = np.stack([np.cos(fine), 0 * fine, np.sin(fine)], 1)
    stitches("seam", flap(fine, np.full(1600, .955)), .12, THREAD, .62, out=out * 3.2)
    # Skull and bones on the front, tilted like the leather behind them.
    m, up = flap(np.array(-PI / 2), np.array(.60)), flap(np.array(-PI / 2), np.array(.80)) - flap(np.array(-PI / 2), np.array(.45))
    lean = place(m + np.array((0, 0, -.45)), (1, 0, 0), -up)

    def skull(x, y, z):
        d = melt(egg(x, y + 1.5, z, 3.2, 2.9, 1.7), egg(x, y - 1.5, z, 2.0, 1.9, 1.25), .8)
        d = melt(d, egg(np.abs(x) - 2.0, y - .1, z, 1.1, .7, 1.2), .4)
        for s in (-1, 1):
            d = carve(d, egg(x - s * 1.30, y + .95, z + 1.5, 1.02, 1.0, 1.4), .15)
        d = carve(d, np.maximum(egg(x, y - .55, z + 1.4, .50, .80, 1.1), -(y - .1) - .3), .1)
        for q in (-1.05, -.35, .35, 1.05):
            d = carve(d, np.maximum(np.abs(x - q) - .10, np.abs(y - 2.3) - .75), .10)
        return np.maximum(d, z - .3)
    head = volume("skull", skull, (-3.8, -4.8, -2.2), (3.8, 3.8, .6), .055, BONE)
    x, y, z = spots(head)
    crack = np.minimum(stroke(x, y, [(1.3, -4.4, .07), (.9, -3.6, .06), (1.35, -3.0, .05), (.95, -2.3, .02)]), stroke(x, y, [(1.1, -3.3, .04), (1.7, -3.2, .03), (2.0, -2.8, .01)]))
    crack = np.minimum(crack, stroke(x, y, [(-2.7, -2.6, .05), (-2.1, -2.3, .04), (-2.0, -1.8, .01)]))
    pits = cloud(x * 2.4, y * 2.4 + z, 23, 3)
    relief(head, -.16 * smooth(.07, .0, crack) - .10 * smooth(.62, .78, pits))
    copies(head, [lean])
    tooth = volume("gold tooth", lambda x, y, z: both(both(np.abs(x + .70) - .27, np.abs(y - 2.42) - .60, .12), np.abs(z + .72) - .62, .12), (-1.3, 1.5, -1.7), (-.1, 3.4, .2), .05, GOLD)
    copies(tooth, [lean])

    def bones(x, y, z):
        d = 99.
        for s in (-1, 1):
            p, q = (-5.6 * s, -3.0, .15), (5.6 * s, 3.4, .15)
            d = np.minimum(d, rod(x, y, z, p, q, .62, .62))
            for e, w in ((p, -1), (q, 1)):
                for k in (-.62, .62):
                    d = melt(d, length(x - e[0] - w * s * .3 - k * .55 * s, y - e[1] - w * .25 + k * .85, z - .15) - .92, .25)
        return d
    copies(volume("bones", bones, (-7.8, -5.4, -1.2), (7.8, 5.8, 1.5), .08, BONE), [lean])
    eye = ball("eye", (0, 0, 0), (.52, .52, .4), GEM, 10, 14)
    copies(eye, [lean @ np.vstack([np.column_stack([np.eye(3), (s * 1.3, -.95, -.55)]), (0, 0, 0, 1)]) for s in (-1, 1)])
    for s in (-1, 1):
        for k in range(13):
            q = flap(np.array(-PI / 2 + s * (.10 + .085 * k)), np.array(.075))
            ball(f"stud {s} {k}", q + np.array((s * .15 * (k > 6), 0, -.30)), .27, GOLD, 8, 12)
    # A rosette of pleated silk on the left, where the feather is held.
    c = flap(np.array(-PI / 2 + .98), np.array(.56))
    n = np.cross(flap(np.array(-PI / 2 + 1.0), np.array(.56)) - flap(np.array(-PI / 2 + .96), np.array(.56)), flap(np.array(-PI / 2 + .98), np.array(.60)) - flap(np.array(-PI / 2 + .98), np.array(.52)))
    n = n / np.linalg.norm(n) * (1 if n[2] < 0 else -1)
    side = np.cross((0, 1., 0), n)
    turned = place(c + n * .45, -side, np.cross(n, side))
    turned = turned if turned[:, 2].dot(n) < 0 else place(c + n * .45, side, np.cross(n, side))
    for i, (size, z, mat) in enumerate(((2.7, 0, LINING), (1.95, -.32, GILT), (1.5, -.50, LINING))):
        b, k = np.meshgrid(np.linspace(0, TAU, 700, False), np.linspace(.12, 1, 22))
        pleat = .24 * (np.abs((b * 26 / TAU) % 1 - .5) * 2 - .5) * k
        copies(sheet(f"rosette {i}", np.stack([size * k * np.cos(b), size * k * np.sin(b), z + pleat], -1), .16, mat, True), [turned])
    brooch(c + n * 1.10, turned[:, 0], turned[:, 1], .95, .95, GOLD, GEM, "rosette jewel")


OSTRICH = [(0, 0, 0), (1.6, -5.4, 1.2), (2.4, -10.6, 4.6), (2.0, -14.0, 9.6), (.6, -14.6, 15.0), (-.8, -12.2, 19.2), (-1.4, -8.6, 20.6)]


def ostrich_wide(t):
    return 4.4 * math.sin(PI * min(1, .12 + t * .88)) ** .75


def ostrich():
    vane = material("Plume", 0x9A6EF6, 0x3C1890, rough=.6, gloss=.12, wear=.3, dye=1, shade=.6, grain=.3, size=1.2, corner=1.0, field=('z', 8, 21, 0xEBDDFF))
    plume("plume", OSTRICH, ostrich_wide, QUILL, vane, 260, .45, .42, .17, 8, .12, up=(1, 0, 0))
    plume("plume under", OSTRICH, lambda t: ostrich_wide(t) * .78, QUILL, vane, 200, .30, .75, .17, 9, -.35, up=(1, 0, 0))


def ostrich_shape():
    leaf("outline", OSTRICH, lambda t: ostrich_wide(t) * .92, QUILL, .30, up=(1, 0, 0), n=20)


# ---------------------------------------------------------------- samurai helmet
LACQUER = material("Lacquer", 0x2C2440, 0x0A0712, metal=.25, rough=.12, gloss=.9, wear=.7, grain=.25, size=1.3, coat=.6, corner=1.0)
PLATE = material("Lacquer plate", 0x352B4C, 0x0C0916, metal=.25, rough=.15, gloss=.8, wear=.8, grain=.25, size=1.6, coat=.5, corner=.7)
LACE = material("Lacing", 0x9466F2, 0x34147E, rough=.6, gloss=.15, wear=.4, dye=1, grain=.2, size=2.2, corner=.5)
LIGHT = material("Ring light", 0xD9BEFF, rough=.4, gloss=.4, dye=1, shade=.2, glow=0x9A5CFF, much=.95)


def bowl_w(up):
    return 10.3 * np.maximum(1e-3, 1 - np.clip(up / 12.2, 0, 1) ** 2.5) ** (1 / 2.5)


GROWTH = vine(6.4, 2.1, .105)
EDGING = vine(4.4, 2.3, .11)


def bowl():
    def dome(x, y, z):
        up = -12.6 - y
        k = np.interp(up, (0, 4.6, 8, 12), (7, 6.5, 3.0, 2.0))
        w = bowl_w(up)
        s = around(x, z) * 24
        ridge = np.abs(s % 1 - .5) * 2
        d = sq(x, z, k) - w - (.42 * smooth(.72, .98, ridge) + .10 * (1 - ridge)) * smooth(1.5, 5, w)
        return np.maximum(d * .75, -up)
    ob = volume("dome", dome, (-12, -25.4, -12), (12, -11.8, 12), .08, LACQUER)
    # A branch of gold leaf grows up every plate.
    x, y, z = spots(ob)
    s = around(x, z) * 24
    up = -12.6 - y
    d = GROWTH(up + 1.6 * np.floor(s), (s % 1 - .5) * 3.0 * np.interp(up, (0, 7, 12), (1, 1.1, 2.4))) + smooth(6.6, 8.2, up) + smooth(1.5, 1.1, up)
    relief(ob, .06 * smooth(.05, -.05, d))
    inlay(ob, GOLD, -d)
    rivets = []
    for i in range(24):
        for up, k in [(u, k) for u in (1.9, 3.4, 4.9, 6.4, 7.8, 9.0) for k in (.14, .86)]:
            q = loop(1.0, float(np.interp(up, (0, 4.6, 8, 12), (7, 6.5, 3.0, 2.0))), 0, 2400)[int((i + k) * 100) % 2400] * float(bowl_w(np.array(up)) + .14)
            rivets.append((q[0], -12.6 - up, q[2]))
    # Which plate a rivet is on follows the same count as the ridges.
    fixed = []
    for x, y, z in rivets:
        s = float(around(np.array(x), np.array(z))) * 24
        fixed.append((x, y, z)) if abs(s % 1 - .5) < .47 else None
    copies(ball("rivet", (0, 0, 0), .20, GOLD, 8, 10), [np.column_stack([np.eye(3), q]) for q in fixed])
    rope("edge", loop(10.55, 7, -12.7, 420), .55, [GOLD, GOLD], True, .20, 8)
    lathe("crown", [(-24.0, 3.2), (-24.6, 3.3), (-24.9, 2.9), (-25.0, 2.5), (-25.7, 2.4), (-26.0, 2.0), (-26.1, 1.5), (-26.9, 1.3), (-27.1, .9)], GOLD, 96,
          lambda a, y: .22 * abs(math.cos(a * 8)) if y > -25 else .08 * math.cos(a * 12))
    ball("crown stone", (0, -27.2, 0), (.95, 1.1, .95), GEM, 14, 20)
    # A narrow roof over the forehead.
    a, u = np.meshgrid(np.linspace(-1, 1, 420), np.linspace(0, 1, 90))
    x = a * 9.6
    z = -9.7 - 4.2 * u * np.sqrt(np.maximum(0, 1 - .55 * a ** 2)) + .9 * np.abs(a) ** 5 * (1 - u)
    y = -13.5 + .9 * u ** 1.5 + .012 * x * x * u
    ob = sheet("roof", np.stack([x, y, z], -1), .5, PLATE)
    d = twice(np.minimum(EDGING(x, (u - .5) * 3.6), np.abs(np.abs(u - .5) - .40) * 3.6 - .06))
    relief(ob, .06 * smooth(.05, -.05, d))
    inlay(ob, GOLD, -d)
    e = np.stack([x[-1], y[-1], z[-1]], 1)
    tube("roof edge", e, .36, GOLD, 8)
    # The wings beside the face, rolled to the outside.
    for s in (-1, 1):
        v, u = np.meshgrid(np.linspace(0, 1, 121), np.linspace(0, 1, 121))
        ang = u * 2.5
        x = s * (10.6 + 2.5 * (1 - np.cos(ang)) * .9 + .9 * u)
        z = -8.4 - 2.3 * np.sin(ang) + 3.4 * np.maximum(0, u - .45) ** 1.2
        y = -13.6 + v * (7.4 - 1.4 * u) + .8 * u
        p = np.stack([x, y, z], -1)
        ob = sheet(f"wing {s}", p, .5, PLATE)
        d = GROWTH(v * 6.4, (u - .5) * 5.6 - .1)
        d = twice(np.minimum(np.where(np.hypot((v - 20 / 39) * 7, (u - 26 / 39) * 6.4) < 2.1, 9, d), np.abs(np.maximum(np.abs(v - .5) * 6.6 - 2.7, np.abs(u - .5) * 5.8 - 2.35)) - .06))
        relief(ob, .06 * smooth(.05, -.05, d))
        inlay(ob, GOLD, -d)
        edge = np.concatenate([p[:, 0], p[-1, 1:], p[::-1, -1][1:]])
        tube(f"wing edge {s}", edge, .34, GOLD, 8)
        mid = p[80, 62]
        n = np.cross(p[83, 62] - p[77, 62], p[80, 65] - p[80, 59])
        n = n / np.linalg.norm(n) * (1 if n[2] < 0 else -1)
        t = np.linspace(0, TAU, 60, False)
        one = p[80, 65] - p[80, 59]
        one /= np.linalg.norm(one)
        two = np.cross(n, one)
        tube(f"wing sign {s}", mid + n * .38 + 1.5 * (np.cos(t)[:, None] * one + np.sin(t)[:, None] * two), .24, GOLD, 8, True)
        ball(f"wing stone {s}", mid + n * .40, .55, GEM, 10, 14)


def neck():
    rows = 5
    for i in range(rows):
        a = np.linspace(-.62, PI + .62, 1300)
        u = np.linspace(0, 1, 40)
        aa, uu = np.meshgrid(a, u)
        w = 10.5 + 1.15 * i + 1.75 * uu
        r = w / sq(np.cos(aa), np.sin(aa), 4.6 - .35 * i)
        ends = smooth(.62, .30, np.abs(aa - PI / 2) - PI / 2 + .3)
        y = -12.9 + 2.45 * i + 3.0 * uu * (.72 + .28 * ends)
        # Every row is made of narrow scales side by side.
        count = 60 + 6 * i
        scale = (aa - a[0]) / (a[-1] - a[0]) * count
        r = r + .15 * np.abs(np.sin(PI * scale)) ** .5 - .10
        p = np.stack([r * np.cos(aa), y, r * np.sin(aa)], -1)
        ob = sheet(f"row {i}", p, .42, PLATE)
        inlay(ob, GOLD, twice(np.where(np.hypot(((scale % 1) - .5) * .62, (uu - .80) * 2.6) < .17, 1, -1)))
        rope(f"row edge {i}", p[-1][::2], .36, [GOLD, GOLD], False, .34, 7)
        out = np.stack([np.cos(a), 0 * a, np.sin(a)], 1)
        # Silk cords hold every row to the one above.
        n = 50 + 4 * i
        k = np.linspace(20, 1275, n).astype(int)
        for s in (-1, 1):
            k2 = np.clip(k + s * 9, 0, 1299)
            line = np.stack([p[3, k] + out[k] * .30, p[11, k] + out[k] * .52, p[19, (k + k2) // 2] + out[k] * .54, p[28, k2] + out[k] * .30], 1)
            soft = np.stack([curve(q, 13) for q in line])
            for h in (-.12, .12):
                strands(f"lace {i} {s} {h}", soft + np.stack([-np.sin(a[k]), 0 * k, np.cos(a[k])], 1)[:, None] * h, .15, LACE, 6)
        rope(f"cord {i}", (p[5] + out * .32)[::3], .30, [LACE, LACE, GILT], False, .45, 6)


def crest():
    z0 = -11.9

    def moon(x, y, z):
        yy = y + 27.5
        d = np.maximum(np.hypot(x, yy) - 14.2, 13.3 - np.hypot(x, yy + 4.4))
        # Waves are engraved into the moon, inside a plain edge.
        thick = .20 + .75 * np.clip(-d / 1.7, 0, 1) - .16 * waves(x, y, 1.9) * smooth(-.30, -.50, d) - .10 * smooth(.09, .02, np.abs(d + .28))
        lean = z - z0 - .10 * (y + 14)
        return both(d * .9, np.abs(lean) - thick, .08) * .85
    volume("moon", moon, (-15, -36, z0 - 4), (15, -12.6, z0 + 1.6), .075, GOLD)
    a = np.linspace(0, TAU, 120, False)
    ring = np.stack([3.3 * np.cos(a), -19.4 + 3.3 * np.sin(a), np.full(120, z0 - 1.0)], 1)
    tube("ring", ring, .62, LIGHT, 12, True)
    for s in (-1, 1):
        tube(f"ring edge {s}", ring * (1, 1, 1) + np.stack([np.cos(a) * .85 * s, np.sin(a) * .85 * s, 0 * a + .1], 1), .22, GOLD, 8, True)
    for i in range(8):
        t = TAU * i / 8
        q = np.array((math.cos(t), math.sin(t), 0))
        far = 7.0 if i % 2 == 0 else 5.6
        c = np.array((0, -19.4, z0 - .75))
        tube(f"ray {i}", np.array([c + q * 4.1, c + q * (4.1 + (far - 4.1) * .5), c + q * far]), [.42, .30, .05], GOLD, 8)
    ball("stone", (0, -19.4, z0 - .9), (1.7, 1.7, .9), GEM, 14, 22)
    tube("stem", [(0, -12.6, z0 + .6), (0, -14.4, z0 - .2), (0, -16.2, z0 - .7)], [1.1, .8, .5], GOLD, 12)


# ---------------------------------------------------------------- headbands
LINEN = painted("Linen", rough=.85, gloss=.04, wear=.25, shade=.8, corner=1.1, deep=.5)
DARK = painted("Dark linen", rough=.85, gloss=.05, wear=.35, dye=1, shade=.9, corner=1.1, deep=.42)
SUN = painted("Sun", rough=.8, gloss=.05, wear=.15, dye=1, shade=.7, corner=.8, deep=.6)
IRON = painted("Iron", metal=.8, rough=.3, gloss=.6, wear=.7, shade=.9, corner=.7, deep=.5)
PALE = ((.1, 0xCFC3B0), (.5, 0xEEE7DA), (.9, 0xFFFDF6))
DUSK = ((.1, 0x1E1236), (.5, 0x38245E), (.9, 0x58408C))
RED = ((.1, 0xA81428), (.5, 0xD42A3C), (.9, 0xF04C54))


def linen(ob, tones, s=None, t=None, mark=None):
    """Woven from single threads, a little different after many washes. s and t: along and across the cloth."""
    x, y, z = where(ob)
    s = x if s is None else s
    t = y if t is None else t
    n = cloud(s * .45, t * .45, 81)
    high, tone = woven(s, t, .33)
    relief(ob, .055 * (high - .5))
    c = ramp(.44 * n + .30 * tone + .26 * high, *tones)
    if mark is not None:
        # Colour printed on cloth stays off the deepest places between the threads.
        c = over(c, mark[0], mark[1] * (.55 + .45 * high))
    return paint(ob, c)


def headband(mat, tones, thread, print_=None):
    """Around the forehead, above the eyes. The creases run together at the knot behind."""
    n, m = 60, 1500
    ring = loop(9.5, 7, 0, m)
    u, s = np.meshgrid(np.linspace(0, 1, n), np.arange(m) / m, indexing='ij')
    x, z = ring[:, 0][None], ring[:, 2][None]
    back = smooth(-6, 9, z)
    knot = np.exp(-(x / 3.4) ** 2) * (z > 0)
    high = 3.9 - 2.1 * knot
    y = -13.75 + (u - .5) * high + .55 * back
    crease = .22 * np.sin(u * 12 + 2.2 * np.sin(s * TAU * 2) + 5 * cloud(s * 16, u * 1.4, 84)) * (.30 + .9 * back)
    roll = .20 * np.cos((u - .5) * PI)
    k = 1 + (crease + roll) / 9.5
    p = np.stack([x * k, y, z * k], -1)
    along = s * float(np.linalg.norm(np.diff(ring, axis=0), axis=1).sum())
    # Waves are printed on both sides and fade out towards the knot.
    front = np.abs((s - .75 + .5) % 1 - .5) * along.max()
    mark = None if print_ is None else (print_, twice(.9 * (waves(along, y, 2.0) > .5) * smooth(6.2, 6.8, front) * smooth(27, 15, front) * smooth(.30, .42, cloud(along * .8, y * .8, 89))))
    linen(sheet("band", p, .46, mat, True), tones, twice(along), twice(y), mark)
    out = np.stack([ring[:, 0], 0 * s[0], ring[:, 2]], 1) / 9.5
    for q in (4, -5):
        stitches(f"seam {q}", p[q] + out * .25, .095, thread, .60, out=out)
    k = np.array((0, -13.2, 10.2))

    def tied(x, y, z):
        d = egg(x, y - k[1], z - k[2], 1.5, 1.75, 1.2)
        for q in (-1, 1):
            d = melt(d, egg(x - q * 1.9, y - k[1] + .1, z - k[2] + .4, 1.5, 1.35, .8), .35)
        return d - .13 * np.sin(x * 3.2 + y * 4.4 + 1.5 * np.sin(y * 2))
    linen(volume("knot", tied, k - (4.4, 3, 2.4), k + (4.4, 3, 2.4), .07, mat), tones)


def tail_end(mat, tones, thread, marks=None):
    """A loose end that hangs down from the origin. The game lets it blow in the wind."""
    def build():
        n, m = 520, 70
        v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
        torn = 1.5 * (cloud(u * 4 + 9, 0 * u, 85, 3) - .5) + .7 * u
        y = -.4 + v * (26 + torn)
        wide = 1.0 + .75 * smooth(0, .3, v) + .10 * np.sin(v * 21) + .06 * np.sin(v * 47)
        z = .26 * np.sin(u * 2.6 + v * 5) * (1 - .4 * v) + .14 * np.sin(v * 26 + u * 2)
        p = np.stack([u * wide, y, z], -1)
        linen(sheet("end", p, .34, mat), tones)
        for q in (4, -5):
            for f in (-1, 1):
                stitches(f"hem {q} {f}", p[:500, q] + (0, 0, f * .20), .085, thread, .60, out=(0, 0, f))
        # Threads that came loose where the cloth is torn.
        rng = np.random.default_rng(12)
        j = rng.integers(2, m - 2, 26)
        a = p[-1, j]
        long = rng.uniform(.4, 1.7, 26)
        strands("fringe", np.stack([a, a + np.stack([rng.normal(0, .12, 26), long * .5, rng.normal(0, .1, 26)], 1), a + np.stack([rng.normal(0, .35, 26), long, rng.normal(0, .2, 26)], 1)], 1), .075, thread, 5)
        if marks:
            for lo, hi in ((.74, .80), (.83, .855)):
                i = (v[:, 0] >= lo) & (v[:, 0] <= hi)
                q = p[i]
                linen(sheet(f"mark {lo}", q * (1.01, 1, 1), .46, SUN), marks)
    return build


def end_shape():
    y = np.linspace(-.4, 25.8, 15)
    u = np.array((-1., 1.))
    w = 1.05 + .75 * smooth(0, 7.8, y)
    sheet("outline", np.stack([u[None] * w[:, None], np.repeat(y[:, None], 2, 1), np.zeros((15, 2))], -1), .40, LINEN)


THREAD_RED = material("Red thread", 0xE0404E, 0x6A0E1C, rough=.6, gloss=.2, wear=.3, dye=1, corner=.4)


def hachimaki():
    headband(LINEN, PALE, THREAD_RED, 0xC43044)
    # The sun, put on with a wide brush.
    n, m = 40, 120
    r, a = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, TAU, m, False), indexing='ij')
    q = 1.72 * r * (1 + .035 * np.sin(a * 9 + 1) + .05 * (cloud(np.cos(a) * 3 + 9, np.sin(a) * 3 + 9, 86) - .5))
    x, y = q * np.cos(a), -13.75 + q * np.sin(a)
    z = -9.98 - .20 * np.cos((y + 13.75) / 3.9 * PI)
    linen(sheet("sun", np.stack([x, y, z], -1), .22, SUN, True), RED)
    for s in (-1, 1):
        for i, (at, w) in enumerate(((3.4, .34), (4.5, .20))):
            yy, k = np.meshgrid(np.linspace(-1.55, 1.55, 40), np.linspace(-1, 1, 8), indexing='ij')
            wide = w * (1 - .25 * np.abs(yy) + .15 * np.sin(yy * 5 + i))
            linen(sheet(f"stroke {s} {i}", np.stack([s * (at + .10 * yy) + k * wide, -13.75 + yy, -9.98 - .20 * np.cos(yy / 3.9 * PI)], -1), .22, SUN), RED)


ARMS = vine(4.8, 2.5, .10)


def hachigane():
    headband(DARK, DUSK, THREADS)
    z0 = -10.35

    def plate(x, y, z):
        yy = y + 13.95
        d = both(np.abs(x) - 5.7 + .12 * yy * yy, np.abs(yy) - 1.95, .7)
        thick = .20 + .26 * smooth(0, .5, -d)
        ring = np.abs(np.hypot(x / 1.9, yy / .92) - 1)
        cut_ = .15 * smooth(.20, .10, ring)
        # A branch on both sides of the ring and a thin line along the edge.
        branch = np.maximum(ARMS(np.abs(x) - 2.15, yy), np.maximum(2.25 - np.abs(x), np.abs(x) - 4.45))
        cut_ = np.maximum(cut_, .14 * smooth(.05, -.05, branch))
        cut_ = np.maximum(cut_, .12 * smooth(.09, .02, np.abs(d + .36)))
        spark = np.sqrt(np.abs(x) / .85) + np.sqrt(np.abs(yy) / .62) - 1
        cut_ = np.maximum(cut_, .15 * smooth(.05, -.10, spark))
        return np.maximum(d, np.abs(z - z0) - thick + cut_) * .85
    ob = volume("plate", plate, (-6.6, -16.4, z0 - 1), (6.6, -11, z0 + 1), .05, IRON)
    x, y, z = where(ob)
    n = cloud(x * .9 + y * .4, y * 2.2, 87)
    line = cloud(x * 1.4 + y * 9, y * 1.1 - x * .2, 88, 2)
    c = ramp(.7 * n + .3 * line, (.2, 0x4E4C56), (.5, 0x7E7C88), (.8, 0xB4B3C0))
    c = over(c, 0x0E0B14, smooth(z0 - .40, z0 - .33, z) * (np.abs(x) < 5.5) * (np.abs(y + 13.95) < 1.75))
    c = over(c, 0xF4F4FA, .5 * smooth(.80, .84, line))
    paint(ob, c)
    for sx in (-1, 1):
        for sy in (-1, 1):
            ball(f"rivet {sx} {sy}", (sx * 4.95, -13.95 + sy * 1.10, z0 - .42), (.38, .38, .30), SILVER, 10, 16)
    # Leather behind the plate, with its seam showing, and smaller plates over the temples.
    pad = volume("pad", lambda x, y, z: both(both(np.abs(x) - 6.35, np.abs(y + 13.95) - 2.35, .8), np.abs(z - z0 - .30) - .22, .12), (-7, -17, z0 - .6), (7, -10.6, z0 + 1), .08, LEATHER)
    x, y, z = spots(pad)
    relief(pad, .10 * (cloud(x * 1.8, y * 1.8, 90, 3) - .5))
    a = np.linspace(0, TAU, 900, False)
    c, s = np.cos(a), np.sin(a)
    r = 1 / (np.abs(c) ** 9 + np.abs(s) ** 9) ** (1 / 9)
    stitches("pad seam", np.stack([6.06 * r * c, -13.95 + 2.13 * r * s, np.full(900, z0 + .06)], 1), .085, THREAD, .52, out=(0, 0, -1))
    for side in (-1, 1):
        for i, at in enumerate((-4.6, -.6, 3.4)):
            def small(x, y, z):
                d = both(np.abs(x) - 1.70, np.abs(y) - 1.75, .45)
                cut = np.maximum(.12 * smooth(.09, .02, np.abs(d + .34)), .12 * smooth(.09, .02, np.abs(np.hypot(x, y) - .62)))
                cut = np.maximum(cut, .12 * smooth(.09, .02, np.abs(np.abs(x) + np.abs(y) - 1.05)))
                return np.maximum(d, np.abs(z) - .16 - .20 * smooth(0, .5, -d) + cut) * .85
            q = volume(f"small plate {side} {i}", small, (-2.2, -2.3, -.8), (2.2, 2.3, .8), .06, IRON)
            x, y, z = spots(q)
            n = cloud(x * .9 + 9 * i, y * 2.2 + side * 5, 87)
            line = cloud(x * 1.4 + y * 9, y * 1.1 + side * 9 + i, 88, 2)
            c = ramp(.7 * n + .3 * line, (.2, 0x4E4C56), (.5, 0x7E7C88), (.8, 0xB4B3C0))
            d = np.maximum(np.abs(x) - 1.70, np.abs(y) - 1.75)
            groove = np.minimum(np.minimum(np.abs(d + .34), np.abs(np.hypot(x, y) - .62)), np.abs(np.abs(x) + np.abs(y) - 1.05))
            paint(q, over(c, 0x0E0B14, smooth(.10, .05, groove)))
            m = place((side * 10.25, -13.70 + .06 * i, at), (0, 0, side), (0, 1, 0))
            copies(q, [m])
            studs = ball(f"stud {side} {i}", (0, 0, 0), .20, SILVER, 8, 12)
            copies(studs, [m @ np.vstack([np.column_stack([np.eye(3), (u * 1.22, v * 1.25, -.34)]), (0, 0, 0, 1)]) for u in (-1, 1) for v in (-1, 1)])


PIECES = [
    ("tophat-brim", tophat_brim, dict(voxel=.24, quads=1000, sharp=11, longest=4, reach=.4)),
    ("tophat-top", tophat_top, dict(voxel=.20, quads=1700, sharp=11, longest=5, reach=.4)),
    ("tophat-card", card, dict(voxel=.10, quads=170, sharp=20, longest=0, reach=.2)),
    ("fedora-brim", fedora_brim, dict(voxel=.24, quads=1100, sharp=10.5, longest=4, reach=.4)),
    ("fedora-top", fedora_top, dict(voxel=.18, quads=2600, sharp=11.5, longest=5, reach=.45)),
    ("ronin-hat", ronin, dict(voxel=.26, quads=3400, sharp=11, longest=4, reach=.6)),
    ("cowboy-brim", cowboy_brim, dict(voxel=.24, quads=1500, sharp=10.5, longest=4, reach=.4)),
    ("cowboy-top", cowboy_top, dict(voxel=.20, quads=2400, sharp=11.5, longest=5, reach=.4)),
    ("pirate-hat", pirate, dict(voxel=.24, quads=4200, sharp=10.5, longest=5, reach=.45)),
    ("pirate-plume", ostrich, dict(shape=ostrich_shape, voxel=0, quads=260, sharp=13, reach=2.2)),
    ("kabuto-bowl", bowl, dict(voxel=.20, quads=3000, sharp=11, longest=4, reach=.4)),
    ("kabuto-neck", neck, dict(voxel=.24, quads=3000, sharp=10.5, longest=4, reach=.45)),
    ("kabuto-crest", crest, dict(voxel=.18, quads=1100, sharp=14, longest=4, reach=.35, glows=True)),
    ("hachimaki", hachimaki, dict(voxel=.20, quads=1300, sharp=13, longest=4, reach=.4)),
    ("hachimaki-end", tail_end(LINEN, PALE, THREAD_RED, RED), dict(shape=end_shape, voxel=0, quads=90, sharp=13, longest=2.6, reach=.75)),
    ("hachigane", hachigane, dict(voxel=.18, quads=2000, sharp=13, longest=4, reach=.4)),
    ("hachigane-end", tail_end(DARK, DUSK, THREADS), dict(shape=end_shape, voxel=0, quads=90, sharp=13, longest=2.6, reach=.75)),
]
