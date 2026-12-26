"""Everything with scales: the dragon wings, the dragon tail and the small dragon. The skin of the wings lies in the plane
z = 0 with the shoulder at the origin, x to the outside and y down, as in wings.py. The tail runs along z."""
import math
import numpy as np
import bpy
from kit import *
from trim import *
from wings import Arm, outline

scene = open_scene("Halation - Dragons")
SCALE = painted("Dragon scale", rough=.25, gloss=.75, wear=.55, dye=1, shade=.9, corner=.7, deep=.34)
HORN = painted("Dragon horn", rough=.3, gloss=.6, wear=.4, shade=.9, corner=1.0, deep=.45)
SKIN = painted("Dragon skin", rough=.5, gloss=.2, wear=.25, dye=1, shade=.7, corner=1.2, deep=.5, glows=True)


def rgb_(c):
    return np.array([(c >> 16 & 255) / 255, (c >> 8 & 255) / 255, (c & 255) / 255])


def slab(n, m):
    """Faces of a sheet with two sides: first all points of its top, then those of its underside."""
    k = n * m
    faces = grid(n, m) + [tuple(k + q for q in g[::-1]) for g in grid(n, m)]
    edge = [(0, j) for j in range(m)] + [(a, m - 1) for a in range(1, n)] + [(n - 1, j) for j in range(m - 2, -1, -1)] + [(a, 0) for a in range(n - 2, 0, -1)]
    for a, b in zip(edge, edge[1:] + edge[:1]):
        a, b = a[0] * m + a[1], b[0] * m + b[1]
        faces.append((a, b, b + k, a + k))
    return faces


def scales(name, path, r, long, wide, colors, lift=.42, seed=3, up=(0, 0, 1), flat=1.0, edge=0x9A3028, size=None, keep=None, mat=None):
    """Rows of overlapping scales around a line, each a small plate with a ridge. colors: a ramp for how dark each one is.
    size: how large the scales are along the line, from 0 to 1."""
    p = np.asarray(path, float)
    far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    t, s, b = frames(p, up=up)
    r = np.broadcast_to(np.asarray(r, float), (len(p),))
    size = np.ones(len(p)) if size is None else np.broadcast_to(np.asarray(size, float), (len(p),))
    rng = np.random.default_rng(seed)
    n, m = 7, 7
    v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    half = np.where(v < .45, .82 + .18 * v / .45, np.sqrt(np.maximum(0, 1 - ((v - .45) / .56) ** 2)))
    at, angle, radius, big, odd = [], [], [], [], []
    a, row = 0., 0
    while a < far[-1]:
        k = np.interp(a, far, size)
        rad = np.interp(a, far, r)
        count = max(5, round(TAU * rad / (wide * k)))
        for i in range(count):
            at.append(a + rng.normal(0, .05) * long * k)
            angle.append(TAU * (i + .5 * (row % 2)) / count + rng.normal(0, .03))
            radius.append(rad)
            big.append(k)
            odd.append(TAU * rad / count / 2)
        a += long * k * .62
        row += 1
    at, angle, big, odd = (np.array(q)[:, None, None] for q in (at, angle, big, odd))
    along = at + (v - .12) * long * big * 1.25
    rad = np.stack([np.interp(along, far, r)])[0]
    turn = angle + u * half * odd * 1.16 / np.maximum(.2, rad)
    ridge = np.exp(-(u / .30) ** 2)
    top = rad + big * (lift * v ** 1.2 + .13 * ridge * smooth(0, .4, v) - .10 * u * u + .02)
    pts = []
    for h in (top, top - .20 * big):
        mid = np.stack([np.interp(along, far, p[:, k]) for k in range(3)], -1)
        side = np.stack([np.interp(along, far, s[:, k]) for k in range(3)], -1)
        over_ = np.stack([np.interp(along, far, b[:, k]) for k in range(3)], -1)
        pts.append(mid + h[..., None] * (np.cos(turn)[..., None] * over_ + flat * np.sin(turn)[..., None] * side))
    pts = np.stack(pts, 1)
    if keep:
        pts = pts[keep(*pts[:, 0, n // 2, m // 2].T)]
    return shingles(name, pts, u, v, colors, edge, rng, mat or SCALE)


def shingles(name, pts, u, v, colors, edge, rng, mat):
    """Turns the points of many small plates, tops and undersides, into painted scales."""
    count, _, n, m, _ = pts.shape
    u, v = np.broadcast_to(u, (count, n, m)), np.broadcast_to(v, (count, n, m))
    one = np.array(slab(n, m))
    faces = (one[None] + (np.arange(count) * 2 * n * m)[:, None, None]).reshape(-1, 4)
    ob = mesh(name, pts.reshape(-1, 3), faces.tolist(), mat, 60)
    ridge = np.exp(-(u / .30) ** 2)
    tone = np.clip(rng.normal(.45, .22, count), 0, 1)[:, None, None] * np.ones_like(v)
    c = ramp(tone + .25 * v - .12, *colors)
    rim = np.maximum(smooth(.74, .98, v), smooth(.80, 1, np.abs(u)) * smooth(.2, .6, v))
    c = over(c, edge, .55 * rim)
    c = over(c, edge, .28 * ridge * smooth(.25, .8, v))
    c = over(c, 0x060304, .7 * smooth(.35, .05, v))
    paint(ob, np.stack([c, c], 1).reshape(-1, 3))
    return ob


NIGHT = ((0, 0x0C0809), (.45, 0x230E11), (.75, 0x451216), (1, 0x6E181A))


def horn(name, points, r, seg=20, rings=9.0, seed=1):
    """points: x, y, z and how thick, 1 being r. Dark at the root, worn to pale bone at the tip."""
    p = curve(points, 90)
    ob = tube(name, p[:, :3], np.maximum(.03, p[:, 3] * r), HORN, seg)
    x, y, z = spots(ob)
    q = np.stack([x, y, z], -1)
    k = np.array([np.argmin(((p[:, :3] - a) ** 2).sum(1)) for a in q]) / 89
    ring = .5 + .5 * np.sin(k * rings * TAU)
    relief(ob, (.10 * r * ring * smooth(.75, .1, k)) * smooth(0, .06, k))
    crack = cloud(k * 3 + seed, np.arctan2(y - y.mean(), z) * 3, 61 + seed)
    c = ramp(k + .10 * (crack - .5), (0, 0x120C0E), (.35, 0x2E2022), (.62, 0x6E5648), (.85, 0xC9AE8C), (1, 0xF2E2C4))
    c = over(c, 0x0A0607, .5 * (1 - ring) * smooth(.75, .1, k))
    c = over(c, 0xE8D0A8, .22 * smooth(.62, .8, crack))
    return paint(ob, c)


WING = Arm(.27, .34, .03, .44, 1.25)
FINGERS = np.array((0, .44, .63, .82, 1))
LENGTHS = np.array((24, 33.5, 39, 44, 48.5))
SAG = np.array((8.4, 8.8, 9.2, 9.4))


def reach_of(f):
    """How far the skin goes from the arm, and how far the place is from the next finger: 0 on one, 1 in the middle."""
    i = np.clip(np.searchsorted(FINGERS, f, 'right') - 1, 0, 3)
    k = (f - FINGERS[i]) / (FINGERS[i + 1] - FINGERS[i])
    o = np.maximum(0, np.sin(PI * k))
    return LENGTHS[i] + (LENGTHS[i + 1] - LENGTHS[i]) * k - SAG[i] * o ** .70, o, i, k


# Where the skin is torn: how far along the arm, how wide the tear is there and how deep it goes.
TEARS = ((.095, .020, 3.0), (.205, .030, 7.5), (.232, .012, 2.6), (.345, .020, 3.6), (.500, .016, 5.0), (.585, .012, 3.0), (.700, .017, 8.0), (.726, .009, 3.2), (.785, .010, 2.6), (.880, .015, 5.4), (.940, .010, 2.6))


def torn(f):
    d = .55 * smooth(.35, .8, cloud(f * 70, 0 * f + 3, 48))
    for at, w, deep in TEARS:
        t = (f - at) / w
        d = d + deep * np.maximum(0, 1 - np.abs(t + .25 * np.sin(t * 3))) ** 1.25
    return d


# Holes: along the arm, share of the way to the hem, half the width and half the length in units.
HOLES = ((.275, .66, .9, 2.0), (.655, .70, .65, 2.4), (.755, .60, .5, 1.2), (.905, .72, .6, 2.0))


def hole(x, y):
    d = np.full(np.shape(x), 99.)
    for f, t, a, b in HOLES:
        r = WING.root(np.array(f))
        l = reach_of(np.array([f]))[0][0] * t
        dx, dy = x - r[0] - r[2] * l, y - r[1] - r[3] * l
        u, v = dx * r[2] + dy * r[3], dy * r[2] - dx * r[3]
        q = np.maximum(1e-6, length(u / b, v / a))
        d = np.minimum(d, (q - 1 - .16 * np.sin(np.arctan2(v, u) * 5 + f * 40)) * np.maximum(.3, length(u, v)) / q)
    return d


def membrane():
    n, m = 760, 210
    f, t = np.linspace(0, 1, n), np.linspace(0, 1, m)
    reach, open_, i, k = reach_of(f)
    reach = reach - torn(f) * smooth(.02, .2, open_)
    r = WING.root(f)
    ff, tt = np.meshgrid(f, t, indexing='ij')
    far = reach[:, None] * tt
    x, y = r[:, 0][:, None] + r[:, 2][:, None] * far, r[:, 1][:, None] + r[:, 3][:, None] * far
    o = np.repeat(open_[:, None], m, 1)
    near = np.minimum(k, 1 - k)[:, None] * np.ones(m)
    wx, wy = x + 2.6 * (cloud(x * .25, y * .25, 41) - .5), y + 2.6 * (cloud(x * .25, y * .25, 42) - .5)
    # Vessels leave the fingers at an angle and get thinner towards the middle.
    beside = near * np.maximum(6, far) * .62
    wave = (far - 1.35 * beside + 3.0 * (cloud(x * .12, y * .12, 40) - .5)) / 5.6
    branch = np.abs(wave - np.round(wave)) * 5.6
    vein = smooth(.62 * smooth(1.05, .1, o) + .10, .02, branch) * smooth(3, 8, far)
    big, _ = cells(wx * .22, wy * .22, 0 * wx, 43)
    small, who = cells(wx * .85, wy * .85, 0 * wx, 46)
    net = .55 * smooth(.09, .015, big) * smooth(2, 7, far) * smooth(.05, .4, o)
    pebble = smooth(.02, .30, small)
    cleft = hole(x, y)
    hem = np.minimum((1 - tt) * reach[:, None], cleft)
    rim = np.exp(-((hem - .45) / .5) ** 2)
    fold = .5 + .5 * np.sin(ff * 96 + 1.4 * np.sin(far * .15) + 3 * cloud(ff * 9, far * .05, 49))
    z = 1.1 * o * smooth(.05, .6, tt) + .30 * vein + .14 * net + .07 * pebble * smooth(.9, .2, tt) + .20 * fold * o * tt
    p = np.stack([x, y, z], -1)
    out = np.cross(np.gradient(p, axis=0), np.gradient(p, axis=1))
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=2, keepdims=True))
    thick = (.28 + .26 * rim + .16 * vein)[..., None]
    pts = np.concatenate([(p + out * thick).reshape(-1, 3), (p - out * thick).reshape(-1, 3)])
    inside = cleft < 0
    gone = inside[:-1, :-1] & inside[1:, :-1] & inside[:-1, 1:] & inside[1:, 1:]
    lost = np.concatenate([gone.ravel()] * 2)
    faces = slab(n, m)
    faces = [g for g, no in zip(faces, lost) if not no] + faces[len(lost):]
    ob = mesh("skin", pts, faces, SKIN, 60)

    tone = cloud(x * .13, y * .13, 45)
    c = ramp(tt + .30 * (tone - .5) + .12 * (o - .6), (0, 0x120A0C), (.20, 0x2E0C10), (.45, 0x6C1216), (.68, 0xA81E1A), (.86, 0xCF3E1E), (1, 0xD8581F))
    c = over(c, 0x16090B, .75 * smooth(.40, .02, o) * smooth(1.1, .3, tt))
    c = over(c, 0xF08A4A, .16 * smooth(.55, 1, fold) * o * tt)
    c = over(c, 0x2A0A0C, .30 * (1 - pebble) * smooth(1.1, .3, tt))
    c = over(c, 0xE0603A, .14 * (who > .7) * pebble * smooth(.1, .5, tt))
    c = over(c, 0x3A0A10, .85 * np.maximum(vein, net))
    c = over(c, 0xC8503A, .30 * smooth(.95, .30, np.abs(branch - .55) / .4) * vein)
    # The hem is burnt: charred to a crust, with embers still eating into the skin.
    eat = hem - 1.7 * cloud(x * .45, y * .45, 50) ** 2 * 1.6 - .5 * cloud(x * 1.7, y * 1.7, 51)
    char = smooth(.75, .40, eat)
    ember = smooth(.30, .10, np.abs(eat - .72)) * smooth(.30, .55, cloud(x * .4 + 9, y * .4, 52))
    crust, _ = cells(x * 1.5, y * 1.5, 0 * x, 53)
    c = over(c, 0x5A120E, .75 * smooth(2.6, .9, eat))
    c = over(c, 0x0D0808, char)
    c = over(c, 0x3A2A28, .5 * char * smooth(.10, .35, crust))
    c = over(c, 0xFF9A38, .95 * ember)
    spark = char * smooth(.07, .015, crust) * smooth(.5, .7, cloud(x * .5, y * .5 + 7, 54))
    c = over(c, 0xFF6A1C, .85 * spark)
    light = ember[..., None] * np.array((1., .46, .10)) * .95 + spark[..., None] * np.array((.9, .30, .05)) * .8
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2), np.concatenate([light.reshape(-1, 3)] * 2))


def membrane_shape():
    f = np.linspace(0, 1, 420)
    reach, open_, _, _ = reach_of(f)
    reach = reach - torn(f) * smooth(.02, .2, open_)
    r = WING.root(f)
    way = np.concatenate([r[:, :2] - r[:, 2:] * .2, (r[:, :2] + r[:, 2:] * (reach + .15)[:, None])[::-1]])

    def form(x, y, z):
        x, y = np.broadcast_arrays(x, y)
        d = np.maximum(outline(x, y, way), -hole(x, y) - .1)
        return np.maximum(d, np.abs(z - .55) - .62)
    volume("outline", form, (-4, -46, -1), (68, 34, 2.2), .34, SKIN)


def bones(n, end=.52):
    f = np.linspace(0, end, n)
    r = WING.root(f)
    line = np.column_stack([r[:, 0] - r[:, 2] * .3, r[:, 1] - r[:, 3] * .3, np.zeros(n)])
    t = np.linspace(0, 1, n)
    wide = 2.5 - 1.05 * t + .85 * np.sin(PI * np.clip(t / .46, 0, 1)) ** 1.5 + .55 * np.sin(PI * np.clip((t - .46) / .42, 0, 1)) ** 1.5
    # The shoulder is round, so that nobody looks into an open end where the wings meet.
    wide *= np.sqrt(np.clip((t + .004) / .075, 0, 1) * (2 - np.clip((t + .004) / .075, 0, 1)))
    return f, r, line, t, wide


def arm():
    _, r, line, t, wide = bones(120)
    paint(tube("under", line, wide * .92, SCALE, 24), np.tile((.05, .03, .035), (120 * 24, 1)))
    scales("scales", line, wide * .90, 1.75, 1.65, NIGHT, .50, 5, size=1.12 - .42 * t)
    # A row of horns on the leading edge, bent outwards.
    way = np.gradient(line, axis=0)
    way /= np.linalg.norm(way, axis=1, keepdims=True)
    for j, (q, high) in enumerate(((9, 2.4), (22, 3.4), (36, 4.4), (50, 5.2), (66, 4.6), (82, 3.8), (97, 2.9))):
        up = -np.array((r[q, 2], r[q, 3], 0))
        a = line[q] + up * wide[q] * .55
        horn(f"horn {j}", [(*a, 1.0), (*(a + up * high * .45 + way[q] * .3), .82), (*(a + up * high * .85 + way[q] * 1.2), .48), (*(a + up * high * 1.15 + way[q] * 2.7), .04)], .34 + high * .13, 16, 5, j)
        # Each one grows out of a collar of skin.
        paint(tube(f"collar {j}", [a - up * .1, a + up * .55], (.34 + high * .13) * 1.25, SCALE, 16), np.tile((.17, .07, .08), (32, 1)))
    s = WING.joints[2]
    paint(ball("wrist", (s[0], s[1] + .2, 0), (1.9, 1.8, 1.7), SCALE, 16, 22), np.tile((.06, .035, .04), (17 * 22, 1)))


def arm_shape():
    _, r, line, t, wide = bones(26)
    tube("outline", line, wide + .45, SCALE, 11)
    _, r, line, t, wide = bones(120)
    way = np.gradient(line, axis=0)
    way /= np.linalg.norm(way, axis=1, keepdims=True)
    for q, high in ((9, 2.4), (22, 3.4), (36, 4.4), (50, 5.2), (66, 4.6), (82, 3.8), (97, 2.9)):
        up = -np.array((r[q, 2], r[q, 3], 0))
        a, k = line[q] + up * wide[q] * .55, .34 + high * .13
        p = curve([(*a, 1.1), (*(a + up * high * .45 + way[q] * .3), .92), (*(a + up * high * .85 + way[q] * 1.2), .56), (*(a + up * high * 1.15 + way[q] * 2.7), .06)], 6)
        tube("spike", p[:, :3], p[:, 3] * k, HORN, 6)


def finger():
    y = np.linspace(-1.4, 41.4, 170)
    t = np.clip(y / 41, 0, 1)
    line = np.column_stack([.5 * np.sin(PI * t), y, 0 * y])
    knot = 1.0 * np.exp(-(t / .045) ** 2) + .80 * np.exp(-((t - .40) / .030) ** 2) + .60 * np.exp(-((t - .74) / .026) ** 2)
    r = (.92 - .50 * t + .55 * knot * (1 - .4 * t)) * np.sqrt(np.clip((y + 1.5) / .9, 0, 1))
    paint(tube("bone", line, np.maximum(.05, r * .92), SCALE, 16), np.tile((.06, .035, .04), (170 * 16, 1)))
    scales("scales", line, r * .86, 1.35, .95, NIGHT, .24, 11, size=1 - .38 * t)
    horn("claw", [(0, 40.0, 0, 1), (-.1, 42.0, 0, .92), (-.9, 44.0, 0, .60), (-2.6, 45.8, 0, .05)], .62, 14, 3, 3)
    for j, (at, big) in enumerate(((.40, 1.0), (.74, .75))):
        a = np.array((.5 * math.sin(PI * at) + .8 * big, 41 * at, 0))
        horn(f"spur {j}", [(*a, 1), (*(a + (1.0 * big, .5, 0)), .7), (*(a + (1.7 * big, 1.9 * big, 0)), .05)], .42 * big, 10, 2, 5 + j)


def thumb():
    q = curve([(0, -1.6, 0, .5), (0, -.9, 0, 1.5), (.1, .4, 0, 1.75), (.35, 2.0, 0, 1.45), (.45, 3.0, 0, 1.2)], 40)
    paint(tube("knuckle", q[:, :3], q[:, 3] * .92, SCALE, 18), np.tile((.06, .035, .04), (40 * 18, 1)))
    scales("scales", q[:, :3], q[:, 3] * .88, 1.3, 1.15, NIGHT, .30, 13)
    horn("claw", [(.40, 2.2, 0, 1), (.45, 5.0, 0, .86), (-.5, 8.4, 0, .56), (-3.6, 11.6, 0, .04)], 1.28, 20, 6, 7)


# ---------------------------------------------------------------- the tail
def tail_r(z):
    """How thick the tail is at a place along it."""
    return np.interp(z, (-.6, 0, 6, 14, 24, 34, 42, 46), (4.3, 4.5, 4.35, 3.6, 2.6, 1.9, 1.35, .45))


def plates(name, path, r, arc, every, down, colors, mat, lift=.35, seed=4):
    """Broad plates over the belly, each one tucked under the next."""
    p = np.asarray(path, float)
    far = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    way = np.gradient(p, axis=0)
    way /= np.linalg.norm(way, axis=1, keepdims=True)
    low = np.asarray(down, float) - way * (way @ np.asarray(down, float))[:, None]
    low /= np.linalg.norm(low, axis=1, keepdims=True)
    side = np.cross(way, low)
    r = np.broadcast_to(np.asarray(r, float), (len(p),))
    rng = np.random.default_rng(seed)
    n, m = 8, 25
    v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    at = np.arange(0, far[-1], every)
    a = at[:, None, None] + (v - .1) * every * 1.35 - every * .30 * u * u
    pick = lambda q: np.interp(a, far, q)
    high = pick(r) * 1.01 + lift * v ** 1.5 + .10 * smooth(.75, 1, v) - .12 * smooth(.8, 1, np.abs(u))
    pts = []
    for h in (high, high - .22):
        pts.append(np.stack([pick(p[:, k]) + h * (np.cos(u * arc) * pick(low[:, k]) + np.sin(u * arc) * pick(side[:, k])) for k in range(3)], -1))
    pts = np.stack(pts, 1)
    one = np.array(slab(n, m))
    faces = (one[None] + (np.arange(len(at)) * 2 * n * m)[:, None, None]).reshape(-1, 4)
    ob = mesh(name, pts.reshape(-1, 3), faces.tolist(), mat, 60)
    tone = rng.uniform(-.1, .1, len(at))[:, None, None] + .16 * (cloud(u * 5 + at[:, None, None], v * 2, 71) - .5)
    c = ramp(np.clip(.30 + .50 * v + tone - .25 * u * u, 0, 1) * np.ones_like(a), *colors)
    c = over(c, colors[-1][1], .5 * smooth(.80, .98, v) * np.ones_like(a))
    c = over(c, 0x0A0607, .75 * smooth(.16, .02, v) * np.ones_like(a))
    return paint(ob, np.stack([c, c], 1).reshape(-1, 3))


ASH = ((0, 0x1C1214), (.35, 0x4A3430), (.7, 0x8C6A54), (1, 0xC8A684))
CREST = [(1.6, 4.1), (6.4, 4.6), (11.4, 4.3), (16.2, 3.9), (20.8, 3.4), (25.2, 3.0), (29.4, 2.6), (33.2, 2.2), (36.8, 1.8), (40.0, 1.4)]


def crest_horn(z, high):
    r = float(tail_r(z))
    return [(0, -r * .7, z, 1.15), (0, -r - high * .40, z + high * .16, .95), (0, -r - high * .80, z + high * .55, .55), (0, -r - high, z + high * 1.15, .04)], .22 + .17 * high


SPURS = [(3.8, 2.6, 1.0), (9.0, 2.4, 1.05), (14.0, 2.0, 1.1), (18.8, 1.6, 1.15)]


def spur(z, high, a, s):
    r = float(tail_r(z))
    x, y = s * math.sin(a), -math.cos(a)
    return [(x * r * .7, y * r * .7, z, 1.1), (x * (r + high * .4), y * (r + high * .4), z + high * .25, .85), (x * (r + high * .8), y * (r + high * .8), z + high * .8, .45), (x * (r + high * .95), y * (r + high * .95), z + high * 1.5, .04)], .20 + .15 * high


def spade(n, m):
    """The blade at the end: how wide it is along its length. Rows of x and z, from the middle to the rim on both sides."""
    t = np.linspace(0, 1, n)
    wide = np.interp(t, (0, .10, .24, .36, .60, .82, 1), (.4, 3.4, 7.0, 6.2, 4.0, 1.9, .10))
    # The two shoulders sweep forward to points like the barbs of an arrow.
    back = np.interp(t, (0, .10, .24, .36, 1), (3.0, .6, -1.8, -.6, 0))
    return t, wide, back


def tail():
    z = np.linspace(-.6, 46, 260)
    line = np.column_stack([0 * z, 0 * z, z])
    r = tail_r(z)
    paint(tube("under", line, r * .94, SCALE, 26, up=(0, 1, 0)), np.tile((.05, .03, .035), (260 * 26, 1)))
    # The belly has plates of its own.
    scales("scales", line, r * .92, 2.35, 2.15, NIGHT, .46, 7, up=(0, 1, 0), size=np.interp(z, (0, 14, 30, 46), (1.12, .98, .72, .50)),
           keep=lambda x, y, q: y < .62 * tail_r(q))
    plates("belly", line, r * .96, .98, 1.9, (0, 1, 0), ASH, HORN)
    for i, (q, high) in enumerate(CREST):
        p, k = crest_horn(q, high)
        horn(f"crest {i}", p, k, 18, 5, i)
        # Small ones stand between them.
        if i < len(CREST) - 1:
            m = (q + CREST[i + 1][0]) / 2 + .3
            p, k = crest_horn(m, high * .42)
            horn(f"crest small {i}", p, k * 1.1, 12, 3, 20 + i)
    for i, (q, high, a) in enumerate(SPURS):
        for s in (-1, 1):
            p, k = spur(q, high, a, s)
            horn(f"spur {i} {s}", p, k, 14, 4, 40 + i)
    # The blade is skin over a rim and ribs, burnt along its hem like the wings.
    n, m = 220, 200
    t, wide, back = spade(n, m)
    u = np.linspace(-1, 1, m)
    tt, uu = np.meshgrid(t, u, indexing='ij')
    w = wide[:, None]
    w = w - .55 * smooth(.35, .8, cloud(tt * 40, uu * 0 + 2, 81)) * smooth(.04, .2, tt)
    for at, size, deep in ((.44, .012, 1.4), (.62, .016, 1.2), (.75, .010, .8)):
        w = w - deep * np.maximum(0, 1 - np.abs((tt - at) / size)) ** 1.2
    x, q = uu * w, 41.6 + tt * 11.4 + back[:, None] * np.abs(uu) ** 1.4
    a = np.abs(uu)
    rib = np.zeros_like(x)
    for at in (.14, .30, .46, .62, .78):
        rib = np.maximum(rib, np.exp(-((tt - at + .10 * a - .05) / .012) ** 2) * smooth(.98, .7, a))
    big, _ = cells(x * .9, q * .9, 0 * x, 83)
    vein = .6 * smooth(.10, .02, big) * smooth(.1, .3, a)
    keel = np.exp(-(x / .55) ** 2)
    hem = (1 - a) * w
    y = .10 * np.sin(q * 1.3 + x * .6) * a
    thick = (.24 + .22 * rib + .60 * keel * (1 - .7 * tt) + .12 * vein + .16 * np.exp(-((hem - .3) / .3) ** 2)) * smooth(1.0, .985, tt) + .03
    pts = np.concatenate([np.stack([x, y - thick, q], -1).reshape(-1, 3), np.stack([x, y + thick, q], -1).reshape(-1, 3)])
    ob = mesh("blade", pts, [f[::-1] for f in slab(n, m)], SKIN, 60)
    c = ramp(a * .85 + .25 * (cloud(x * .5, q * .5, 84) - .5) + .1, (0, 0x1A0C0E), (.28, 0x5C1014), (.55, 0xA81E1A), (.80, 0xD2441E), (1, 0xD8581F))
    c = over(c, 0x2A0A0E, .8 * np.maximum(rib, vein))
    c = over(c, 0x241216, keel)
    eat = hem - 1.2 * cloud(x * .9, q * .9, 85) ** 2 - .35 * cloud(x * 2.4, q * 2.4, 86)
    char, ember = smooth(.45, .20, eat), smooth(.18, .05, np.abs(eat - .42)) * smooth(.25, .5, cloud(x * .7 + 9, q * .7, 87))
    c = over(c, 0x5A120E, .7 * smooth(1.6, .5, eat))
    c = over(c, 0x0D0808, char)
    c = over(c, 0xFF9A38, .95 * ember)
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2), np.concatenate([(ember[..., None] * np.array((1., .46, .10)) * .95).reshape(-1, 3)] * 2))


def tail_shape():
    z = np.array((-.6, 2, 5, 8.5, 12, 15.5, 19, 22.5, 26, 29.5, 33, 36.5, 40, 43, 46))
    tube("under", np.column_stack([0 * z, 0 * z, z]), tail_r(z) + np.interp(z, (0, 40, 46), (.38, .18, .02)), SCALE, 12, up=(0, 1, 0))
    for q, high in CREST:
        p, k = crest_horn(q, high)
        p = curve(p, 6)
        tube("crest", p[:, :3], np.maximum(.03, p[:, 3] * k * 1.06), HORN, 5, up=(1, 0, 0))
    for (q, high), (q2, _) in zip(CREST, CREST[1:]):
        p, k = crest_horn((q + q2) / 2 + .3, high * .42)
        p = curve(p, 3)
        tube("small", p[:, :3], np.maximum(.03, p[:, 3] * k * 1.2), HORN, 4, up=(1, 0, 0))
    for q, high, a in SPURS:
        for s in (-1, 1):
            p, k = spur(q, high, a, s)
            p = curve(p, 5)
            tube("spur", p[:, :3], np.maximum(.03, p[:, 3] * k * 1.06), HORN, 5, up=(0, 1, 0))
    n, m = 15, 5
    t = np.array((0, .06, .10, .17, .24, .30, .36, .44, .52, .60, .68, .76, .82, .91, 1))
    _, wide, back = spade(10, m)
    wide = np.interp(t, (0, .10, .24, .36, .60, .82, 1), (.4, 3.4, 7.0, 6.2, 4.0, 1.9, .10))
    back = np.interp(t, (0, .10, .24, .36, 1), (3.0, .6, -1.8, -.6, 0))
    tt, uu = np.meshgrid(t, np.array((-1, -.35, 0, .35, 1)), indexing='ij')
    x, q = uu * wide[:, None], 41.6 + tt * 11.4 + back[:, None] * np.abs(uu) ** 1.4
    thick = .22 + .55 * np.exp(-(x / .8) ** 2) * (1 - .6 * tt)
    mesh("blade", np.concatenate([np.stack([x, -thick, q], -1).reshape(-1, 3), np.stack([x, thick, q], -1).reshape(-1, 3)]), [f[::-1] for f in slab(n, m)], SKIN, 60)


# ---------------------------------------------------------------- the small dragon
JADE = painted("Jade scale", rough=.24, gloss=.75, wear=.55, dye=1, shade=.9, corner=.6, deep=.4)
FIN = painted("Jade skin", rough=.45, gloss=.3, wear=.3, dye=1, shade=.7, corner=1.0, deep=.55)
IRIS = painted("Dragon eye", rough=.08, gloss=.95, wear=.1, shade=.3, corner=.5, deep=.7, glows=True)
TOOTH = material("Tooth", 0xFFF8E6, 0xB09A78, rough=.25, gloss=.7, wear=.3, corner=.6)
GREEN = ((0, 0x06262A), (.4, 0x0C5A58), (.7, 0x1C9A88), (1, 0x5CE8C4))
SAND = ((0, 0x4A3420), (.35, 0x9A7446), (.7, 0xD8B478), (1, 0xFFE8B4))
SHINE = 0x9CFFDC


def cover(name, ob, n, lie, long, wide, colors, edge, mat, bend=4.0, seed=5, lift=.30, near=.62):
    """Lays scales over any shape. lie(p) is the way they point there; long and wide may differ from place to place."""
    p, out = surface(ob, n, seed)
    rng = np.random.default_rng(seed)
    size = np.broadcast_to(np.asarray(long(p) if callable(long) else long, float), (len(p),))
    held = []
    for i in range(len(p)):
        if not held or (np.linalg.norm(p[held] - p[i], axis=1) > near * size[i]).all():
            held.append(i)
    p, out, size = p[held], out[held], size[held]
    t = lie(p)
    t = t - out * np.sum(t * out, 1, keepdims=True)
    t /= np.maximum(1e-6, np.linalg.norm(t, axis=1, keepdims=True))
    s = np.cross(out, t)
    k, m = 7, 7
    v, u = np.meshgrid(np.linspace(0, 1, k), np.linspace(-1, 1, m), indexing='ij')
    half = np.where(v < .45, .82 + .18 * v / .45, np.sqrt(np.maximum(0, 1 - ((v - .45) / .56) ** 2)))
    l, z = size[:, None, None], size[:, None, None]
    a, b = (v - .42) * l * 1.35, u * half * z * wide * .62
    high = z * (lift * v ** 1.3 + .10 * np.exp(-(u / .3) ** 2) * smooth(0, .4, v) - .02) - (a * a + b * b) / (2 * bend)
    pts = np.stack([p[:, None, None] + a[..., None] * t[:, None, None] + b[..., None] * s[:, None, None] + (high - d * z)[..., None] * out[:, None, None] for d in (0, .16)], 1)
    return shingles(name, pts, u, v, colors, edge, rng, mat)


def under(name, form, low, high, step=.12, mat=None):
    """The body below the scales, dark so that nothing shines through."""
    ob = volume(name, form, low, high, step, mat or JADE, 40)
    x, _, _ = spots(ob)
    return paint(ob, np.tile((.02, .10, .10), (len(x), 1)))


def drake_body():
    form = lambda x, y, z: melt(egg(x, y + .5, z + .6, 3.45, 3.7, 5.6), egg(x, y + 1.3, z + 4.6, 2.3, 2.6, 2.0), 1.6)
    ob = under("body", form, (-5, -6, -8), (5, 5, 7))
    cover("scales", ob, 9000, lambda p: np.tile((0, .12, 1.), (len(p), 1)), 1.25, .95, GREEN, SHINE, JADE, 4)
    z = np.linspace(-5.4, 5.0, 60)
    r = 3.7 * np.sqrt(np.maximum(.05, 1 - ((z + .6) / 5.9) ** 2)) + .12
    plates("belly", np.column_stack([0 * z, 0 * z - .5, z]), r, .85, 1.25, (0, 1, 0), SAND, HORN, .22)
    for i, (q, high) in enumerate(((-4.6, 1.5), (-2.6, 2.0), (-.4, 2.2), (1.9, 1.9), (4.0, 1.4))):
        y = -.5 - 3.7 * math.sqrt(max(.05, 1 - ((q + .6) / 5.9) ** 2))
        horn(f"spine {i}", [(0, y + .5, q, 1.1), (0, y - high * .45, q + .3, .85), (0, y - high * .85, q + high * .55, .4), (0, y - high, q + high * .95, .04)], .26 + .14 * high, 14, 5, i)


def drake_body_shape():
    volume("body", lambda x, y, z: melt(egg(x, y + .5, z + .6, 3.95, 4.2, 6.0), egg(x, y + 1.3, z + 4.6, 2.75, 3.0, 2.4), 1.6), (-5, -6, -8), (5, 5, 7), .4, JADE)
    for q, high in ((-4.6, 1.5), (-2.6, 2.0), (-.4, 2.2), (1.9, 1.9), (4.0, 1.4)):
        y = -.5 - 3.7 * math.sqrt(max(.05, 1 - ((q + .6) / 5.9) ** 2))
        p = curve([(0, y + .5, q, 1.1), (0, y - high * .45, q + .3, .85), (0, y - high * .85, q + high * .55, .4), (0, y - high, q + high * .95, .04)], 4)
        tube("spine", p[:, :3], np.maximum(.03, p[:, 3] * (.30 + .15 * high)), HORN, 5, up=(1, 0, 0))


HORNS = [([(1.9, -3.3, .8, 1.1), (2.5, -5.0, 2.2, .95), (3.0, -6.7, 4.0, .65), (2.7, -8.2, 6.4, .05)], .98), ([(3.3, -2.2, 1.8, 1.1), (4.5, -3.0, 3.4, .85), (5.2, -3.6, 5.0, .5), (5.2, -4.4, 6.4, .05)], .62),
         ([(3.2, 1.7, .6, 1.1), (4.1, 2.1, 1.8, .8), (4.7, 2.3, 3.2, .04)], .52)]


def head_form(fat=0.0):
    def form(x, y, z):
        a = np.abs(x)
        d = egg(x, y + .7, z - .2, 4.0 + fat, 3.6 + fat, 4.6 + fat)
        d = melt(d, egg(x, y - 1.0, z + 5.2, 2.6 + fat, 1.75 + fat, 3.3 + fat), 1.3)
        d = melt(d, egg(x, y - 2.7, z + 3.4, 2.3 + fat, 1.2 + fat, 3.8 + fat), .5)
        # Brows, cheeks and two bumps for the nostrils.
        d = melt(d, egg(a - 3.0, y + 2.7, z + 2.9, 1.25 + fat, .75 + fat, 2.1 + fat), .7)
        d = melt(d, egg(a - 3.1, y - 1.5, z + .9, 1.3 + fat, 1.3 + fat, 2.0 + fat), .8)
        return melt(d, egg(a - 1.15, y + .15, z + 7.5, .75 + fat, .6 + fat, .85 + fat), .5)
    return form


def fan(s, n, m):
    """The fin at the side of the head: three spines with skin between them."""
    f, t = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, 1, m), indexing='ij')
    a = -1.0 + 2.0 * f
    long = 3.7 - .7 * np.abs(np.sin(PI * f * 3)) - .6 * np.abs(f - .5)
    r = .3 + long * t
    return s * (3.4 + r * .86), .3 + r * np.sin(a) * .95, .9 + r * np.cos(a) * .72, f, t


def drake_head():
    ob = under("skull", head_form(), (-6, -6, -10), (6, 5, 6), .10)
    x, y, z = spots(ob)
    # The gap between the jaws, the nostrils and the sockets are dark and lie bare.
    c = np.tile((.02, .10, .10), (len(x), 1))
    lip = 2.05 + .10 * np.cos(z * 1.1) - .05 * (z + 6)
    paint(ob, c)
    size = lambda p: .62 + .40 * smooth(-6.5, 1.5, p[:, 2])
    cover("scales", ob, 16000, lambda p: np.column_stack([p[:, 0] * .10, -.10 * np.ones(len(p)), np.ones(len(p))]), size, 1.0, GREEN, SHINE, JADE, 3.4, 8, .26)
    # Lips and gums follow the mouth, and teeth stand between them.
    q = np.linspace(-1, 1, 90)
    for name, dy, fat, col in (("lip", -.02, .30, 0x0E5450), ("gap", .34, .18, 0x1A0608), ("lower lip", .66, .26, 0xD8B478)):
        a = q * 2.15
        line = np.column_stack([2.72 * np.sin(a) * (1 + .20 * smooth(.5, 1, np.abs(q))), 2.0 + dy - .55 * smooth(.55, 1, np.abs(q)), -5.0 - 3.35 * np.cos(a)])
        ob = tube(name, line, fat, JADE, 10, up=(0, 1, 0))
        paint(ob, np.tile(rgb_(col), (90 * 10, 1)))
    for s in (-1, 1):
        for a, h, r in ((.42, 1.5, .40), (.80, .75, .24), (1.10, .95, .27), (1.40, .65, .22)):
            x0, z0 = s * 2.74 * math.sin(a), -5.0 - 3.45 * math.cos(a)
            p = curve([(x0, 1.95, z0, 1), (x0 * 1.03, 2.0 + h * .5, z0 - .08, .8), (x0 * .98, 2.0 + h, z0 + .10, .06)], 16)
            tube(f"tooth {s} {a}", p[:, :3], p[:, 3] * r, TOOTH, 10, up=(0, 0, 1))
        paint(ball(f"nostril {s}", (s * 1.25, .0, -8.22), (.34, .24, .20), JADE, 10, 14), np.tile((.01, .02, .02), (11 * 14, 1)))
        # A bony ring holds the eye.
        a = np.linspace(0, TAU, 60, False)
        yaw = -s * .62
        u, w = 1.62 * np.cos(a), 1.95 * np.sin(a) * (1 - .12 * np.sin(a))
        ring = np.column_stack([s * 3.05 + u * math.cos(yaw), -.7 + w, -3.35 - u * math.sin(yaw) * -1 * -1])
        paint(tube(f"socket {s}", ring, .42 + .16 * np.maximum(0, -np.sin(a)), JADE, 12, True, up=(0, 1, 0)), np.tile(rgb_(0x0A3E40), (60 * 12, 1)))
        for i, (p, r) in enumerate(HORNS):
            horn(f"horn {s} {i}", [(s * a, b, c, d) for a, b, c, d in p], r, 20, 7 - 2 * i, i + 3)
        X, Y, Z, f, t = fan(s, 130, 60)
        rib = np.exp(-((f * 3 - np.round(f * 3)) / .10) ** 2)
        n = np.array((s * .55, 0, -.83))
        P = np.stack([X, Y, Z], -1)
        h = (.08 + .20 * rib * (1 - .5 * t))[..., None]
        ob = mesh(f"fin {s}", np.concatenate([(P + n * h).reshape(-1, 3), (P - n * h).reshape(-1, 3)]), slab(130, 60) if s > 0 else [q[::-1] for q in slab(130, 60)], FIN, 60)
        c = ramp(t + .1 * cloud(f * 20, t * 4, 91), (0, 0x0C4E4E), (.35, 0xB4502A), (.7, 0xF28A34), (1, 0xFFC868))
        c = over(c, 0x5A2414, .7 * rib)
        paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    for i, (q, h) in enumerate(((-3.6, .7), (-2.0, 1.0), (-.2, 1.2))):
        y = -.7 - 3.6 * math.sqrt(max(.1, 1 - ((q - .2) / 4.6) ** 2))
        horn(f"crest {i}", [(0, y + .4, q, 1.1), (0, y - h * .5, q + .3, .8), (0, y - h, q + h * .9, .04)], .24 + .14 * h, 12, 3, 12 + i)


def drake_head_shape():
    volume("skull", head_form(.36), (-6, -6, -10), (6, 5, 6), .36, JADE)
    for s in (-1, 1):
        for i, (p, r) in enumerate(HORNS):
            q = curve([(s * a, b, c, d) for a, b, c, d in p], 5)
            tube("horn", q[:, :3], np.maximum(.03, q[:, 3] * r * 1.06), HORN, 6)
        x0, z0 = s * 2.74 * math.sin(.42), -5.0 - 3.45 * math.cos(.42)
        p = curve([(x0, 1.9, z0, 1), (x0 * 1.03, 2.75, z0 - .08, .9), (x0 * .98, 3.5, z0 + .10, .06)], 3)
        tube("tooth", p[:, :3], p[:, 3] * .46, TOOTH, 4, up=(0, 0, 1))
        X, Y, Z, _, _ = fan(s, 7, 3)
        n = np.array((s * .55, 0, -.83)) * .16
        P = np.stack([X, Y, Z], -1)
        mesh("fin", np.concatenate([(P + n).reshape(-1, 3), (P - n).reshape(-1, 3)]), slab(7, 3) if s > 0 else [q[::-1] for q in slab(7, 3)], FIN, 60)
    for q, h in ((-3.6, .7), (-2.0, 1.0), (-.2, 1.2)):
        y = -.7 - 3.6 * math.sqrt(max(.1, 1 - ((q - .2) / 4.6) ** 2))
        p = curve([(0, y + .4, q, 1.1), (0, y - h * .5, q + .3, .8), (0, y - h, q + h * .9, .04)], 3)
        tube("crest", p[:, :3], np.maximum(.03, p[:, 3] * (.30 + .15 * h)), HORN, 4, up=(1, 0, 0))


def drake_eye():
    ob = volume("eye", lambda x, y, z: egg(x, y, z, 1.18, 1.62, 1.05), (-1.5, -2, -1.4), (1.5, 2, 1.4), .035, IRIS, 60)
    x, y, z = (q.astype(float) for q in spots(ob))
    front = smooth(.1, -.2, z)
    u, v = x / 1.02, y / 1.40
    r = np.hypot(u, v)
    a = np.arctan2(v, u)
    c = ramp(r, (0, 0xFFF0A0), (.35, 0xFFC93A), (.7, 0xF28414), (1, 0x8E2A08))
    c = over(c, 0xFFF6C0, .55 * smooth(.4, .95, np.sin(a * 26 + 3 * np.sin(a * 5))) * smooth(.95, .4, r) * smooth(.15, .35, r))
    c = over(c, 0x7A2408, .5 * smooth(.4, .95, np.sin(a * 19 + 2)) * smooth(.4, .8, r))
    slit = np.abs(u) / (.055 + .20 * np.sqrt(np.maximum(0, 1 - (v / .86) ** 2)))
    pupil = smooth(1.12, .92, slit) * smooth(.88, .80, np.abs(v))
    c = over(c, 0x120406, pupil)
    c = over(c, 0x1A0808, 1 - front * smooth(1.02, .90, r))
    light = c * (.45 * (1 - pupil) * front * smooth(1, .8, r))[:, None]
    dot = np.maximum(smooth(.34, .26, np.hypot((u + .34) / .9, (v + .40) / 1.1)), .7 * smooth(.16, .10, np.hypot(u - .36, v - .38))) * front
    paint(ob, over(c, 0xFFFFFF, dot), light + dot[:, None] * .5)


def drake_foot():
    form = lambda x, y, z: melt(melt(egg(x, y + .1, z - .1, 1.45, 1.6, 1.55), egg(x, y - 1.9, z, .95, 1.7, 1.0), .7), egg(x, y - 3.4, z + .7, 1.35, .75, 1.6), .5)
    ob = under("leg", form, (-2.4, -2.4, -3.4), (2.4, 5, 2.4), .09)
    cover("scales", ob, 4000, lambda p: np.tile((0, 1., -.15), (len(p), 1)), .78, .95, GREEN, SHINE, JADE, 1.7, 9, .22)
    for i, x in enumerate((-.95, 0, .95)):
        horn(f"claw {i}", [(x, 3.3, -1.7, 1.2), (x * 1.12, 3.1, -2.4, 1.0), (x * 1.18, 3.5, -3.1, .6), (x * 1.18, 4.2, -3.5, .05)], .42, 12, 2, 30 + i)


def drake_foot_shape():
    volume("leg", lambda x, y, z: melt(melt(egg(x, y + .1, z - .1, 1.68, 1.8, 1.78), egg(x, y - 1.9, z, 1.18, 1.9, 1.22), .7), egg(x, y - 3.4, z + .7, 1.6, .92, 1.85), .5), (-2.6, -2.6, -3.6), (2.6, 5, 2.6), .28, JADE)
    for x in (-.95, 0, .95):
        p = curve([(x, 3.3, -1.7, 1.2), (x * 1.12, 3.1, -2.4, 1.05), (x * 1.18, 3.5, -3.1, .7), (x * 1.18, 4.2, -3.5, .05)], 4)
        tube("claw", p[:, :3], p[:, 3] * .45, HORN, 5, up=(1, 0, 0))


def drake_tail_r(y):
    return np.interp(-np.asarray(y, float), (-.8, 0, 3, 7, 11, 14.5, 17), (2.9, 3.05, 2.6, 1.9, 1.25, .8, .4))


def drake_tail():
    y = np.linspace(.8, -15.4, 160)
    line = np.column_stack([0 * y, y, 0 * y])
    r = drake_tail_r(y)
    paint(tube("under", line, r * .92, JADE, 20, up=(0, 0, 1)), np.tile((.02, .10, .10), (160 * 20, 1)))
    scales("scales", line, r * .9, 1.35, 1.35, GREEN, .30, 9, up=(0, 0, 1), edge=SHINE, size=np.interp(-y, (0, 8, 15.4), (1.1, .85, .55)), keep=lambda a, b, c: c < .6 * drake_tail_r(b), mat=JADE)
    plates("belly", line, r * .95, .98, 1.2, (0, 0, 1), SAND, HORN, .20)
    for i, (q, h) in enumerate(((1.0, 1.7), (3.8, 1.7), (6.6, 1.5), (9.2, 1.25), (11.6, 1.0))):
        k = float(drake_tail_r(-q))
        horn(f"spine {i}", [(0, -q, -k * .7, 1.1), (0, -q - .3, -k - h * .45, .85), (0, -q - h * .55, -k - h * .85, .4), (0, -q - h, -k - h, .04)], .22 + .16 * h, 12, 3, 50 + i)
    # A small flame shaped fin at the end.
    t, u = np.meshgrid(np.linspace(0, 1, 100), np.linspace(-1, 1, 70), indexing='ij')
    w = 1.9 * np.sin(PI * np.minimum(1, t ** .7 * 1.02)) ** .8 * (1 - .25 * t) - .22 * np.abs(np.sin(t * 13)) * smooth(.05, .2, t)
    z, q = u * w, -13.6 - 5.0 * t + .8 * np.abs(u) ** 1.5
    rib = np.maximum(np.exp(-(z / .22) ** 2), .8 * np.exp(-((((t * 7 - np.abs(u) * 1.2) % 1) - .5) / .14) ** 2))
    h = .08 + .16 * rib
    ob = mesh("fin", np.concatenate([np.stack([h, q, z], -1).reshape(-1, 3), np.stack([-h, q, z], -1).reshape(-1, 3)]), slab(100, 70), FIN, 60)
    c = ramp(np.abs(u) * .7 + .3 * t, (0, 0xA8482A), (.45, 0xF28A34), (1, 0xFFD070))
    paint(ob, np.concatenate([over(c, 0x6A2814, .6 * rib).reshape(-1, 3)] * 2))


def drake_tail_shape():
    y = np.array((.8, -1.4, -3.8, -6.2, -8.6, -11, -13.2, -15.2))
    tube("under", np.column_stack([0 * y, y, 0 * y]), drake_tail_r(y) + .20, JADE, 10, up=(0, 0, 1))
    for q, h in ((1.0, 1.7), (3.8, 1.7), (6.6, 1.5), (9.2, 1.25), (11.6, 1.0)):
        k = float(drake_tail_r(-q))
        p = curve([(0, -q, -k * .7, 1.1), (0, -q - .3, -k - h * .45, .85), (0, -q - h * .55, -k - h * .85, .4), (0, -q - h, -k - h, .04)], 4)
        tube("spine", p[:, :3], np.maximum(.03, p[:, 3] * (.26 + .17 * h)), HORN, 4, up=(1, 0, 0))
    t, u = np.meshgrid(np.array((0, .12, .3, .5, .7, .86, 1)), np.array((-1, 0, 1.)), indexing='ij')
    w = 1.9 * np.sin(PI * np.minimum(1, t ** .7 * 1.02)) ** .8 * (1 - .25 * t)
    z, q = u * w, -13.6 - 5.0 * t + .8 * np.abs(u) ** 1.5
    mesh("fin", np.concatenate([np.stack([0 * z + .15, q, z], -1).reshape(-1, 3), np.stack([0 * z - .15, q, z], -1).reshape(-1, 3)]), slab(7, 3), FIN, 60)


# The wing lies flat: x to the outside, z to the back. Shoulder, elbow, wrist, then the ends of its fingers.
W_ARM = np.array([(-.6, .6), (3.2, -1.6), (7.0, -5.2)])
W_ENDS = np.array([(16.4, 2.4), (12.9, 8.0), (7.6, 8.9), (3.0, 7.0), (-.2, 5.2)])


def wing_at(f, t):
    """f runs along the hem from the tip to the body, t from the arm to the hem."""
    k = np.clip(f * 4, 0, 3.9999)
    i, g = k.astype(int), k - k.astype(int)
    end = W_ENDS[i] * (1 - g)[..., None] + W_ENDS[i + 1] * g[..., None]
    o = np.sin(PI * g)
    # The skin springs from the wrist, then from further and further down the arm.
    s = np.clip((f - .5) / .5, 0, 1)
    root = W_ARM[2] + (W_ARM[0] + (.2, 1.0) - W_ARM[2]) * s[..., None] + np.array((0, 1.0)) * (4 * s * (1 - s))[..., None]
    p = root + (end - root) * (t * (1 - .17 * o ** .75))[..., None]
    # The first finger is bent forward, and the skin goes with it.
    p = p + np.array((.9, -1.0)) * (np.sin(PI * t) * np.clip(1 - 4 * f, 0, 1))[..., None]
    return p, o


def drake_wing():
    n, m = 420, 120
    f, t = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, 1, m), indexing='ij')
    p, o = wing_at(f, t)
    x, z = p[..., 0], p[..., 1]
    big, _ = cells(x * .8, z * .8, 0 * x, 95)
    vein = .7 * smooth(.10, .02, big) * smooth(.1, .5, o) * smooth(.15, .4, t)
    y = -.35 * o * smooth(.1, .7, t)
    h = .10 + .08 * vein + .10 * smooth(.93, .97, t)
    ob = mesh("skin", np.concatenate([np.stack([x, y - h, z], -1).reshape(-1, 3), np.stack([x, y + h, z], -1).reshape(-1, 3)]), slab(n, m), FIN, 60)
    c = ramp(t + .25 * (cloud(x * .5, z * .5, 96) - .5), (0, 0x0A3C40), (.3, 0x14706A), (.52, 0xB8642E), (.75, 0xF08A34), (1, 0xFFC45E))
    c = over(c, 0x0C4444, .7 * smooth(.35, .0, o))
    c = over(c, 0x6A2A18, .65 * vein)
    c = over(c, 0xFFE6A0, .7 * smooth(.94, .98, t))
    paint(ob, np.concatenate([c.reshape(-1, 3)] * 2))
    a = curve(np.column_stack([W_ARM[:, 0], 0 * W_ARM[:, 0], W_ARM[:, 1]]), 70)
    r = np.interp(np.linspace(0, 1, 70), (0, .35, .55, 1), (1.05, .95, .72, .80))
    paint(tube("arm", a, r * .9, JADE, 16, up=(0, 1, 0)), np.tile((.02, .10, .10), (70 * 16, 1)))
    scales("arm scales", a, r * .88, .95, .85, GREEN, .22, 14, up=(0, 1, 0), edge=SHINE, mat=JADE)
    for i, e in enumerate(W_ENDS[:4]):
        w = W_ARM[2] if i < 3 else W_ARM[1]
        mid = (w + e) / 2 + np.array(((.9, -1.0), (.7, 0), (.3, 0), (.2, 0))[i])
        q = curve([(w[0], 0, w[1], .62), (mid[0], -.06, mid[1], .42), (e[0], 0, e[1], .20)], 60)
        ob = tube(f"finger {i}", q[:, :3], q[:, 3], JADE, 12, up=(0, 1, 0))
        k = np.repeat(np.linspace(0, 1, 60), 12)
        paint(ob, over(ramp(k, (0, 0x0E5C58), (.6, 0x167C70), (1, 0xE8B45A)), 0x9CFFDC, .3 * smooth(.6, 1, np.sin(k * 60))))
    horn("thumb", [(6.8, 0, -4.8, 1), (7.0, 0, -5.8, .9), (7.8, 0, -6.6, .6), (9.0, 0, -6.7, .05)], .58, 14, 3, 70)


def drake_wing_shape():
    f, t = np.meshgrid(np.array((0, .06, .125, .19, .25, .31, .375, .44, .5, .56, .625, .69, .75, .81, .875, .94, 1)), np.array((0, .35, .7, 1.)), indexing='ij')
    p, o = wing_at(f, t)
    y = -.35 * o * smooth(.1, .7, t)
    mesh("skin", np.concatenate([np.stack([p[..., 0], y - .16, p[..., 1]], -1).reshape(-1, 3), np.stack([p[..., 0], y + .16, p[..., 1]], -1).reshape(-1, 3)]), slab(17, 4), FIN, 60)
    a = curve(np.column_stack([W_ARM[:, 0], 0 * W_ARM[:, 0], W_ARM[:, 1]]), 7)
    tube("arm", a, np.interp(np.linspace(0, 1, 7), (0, .35, .55, 1), (1.05, .95, .72, .80)) + .12, JADE, 7, up=(0, 1, 0))
    for i, e in enumerate(W_ENDS[:4]):
        w = W_ARM[2] if i < 3 else W_ARM[1]
        mid = (w + e) / 2 + np.array(((.9, -1.0), (.7, 0), (.3, 0), (.2, 0))[i])
        q = curve([(w[0], 0, w[1], .66), (mid[0], -.06, mid[1], .46), (e[0], 0, e[1], .24)], 6)
        tube("finger", q[:, :3], q[:, 3], JADE, 5, up=(0, 1, 0))
    p = curve([(6.8, 0, -4.8, 1), (7.0, 0, -5.8, .95), (7.8, 0, -6.6, .7), (9.0, 0, -6.7, .05)], 4)
    tube("thumb", p[:, :3], p[:, 3] * .62, HORN, 5, up=(0, 1, 0))


PIECES = [
    ("dragon-membrane", membrane, dict(shape=membrane_shape, voxel=0, quads=820, sharp=7, longest=10, reach=1.0, glows=True)),
    ("dragon-arm", arm, dict(shape=arm_shape, voxel=0, quads=640, sharp=9.5, longest=3.5, reach=1.1)),
    ("dragon-finger", finger, dict(voxel=.17, quads=320, sharp=10, longest=4.5, reach=.4)),
    ("dragon-thumb", thumb, dict(voxel=.15, quads=230, sharp=11, longest=3, reach=.4)),
    ("tail-dragon", tail, dict(shape=tail_shape, voxel=0, quads=1250, sharp=9.5, longest=4.5, reach=1.0, glows=True)),
    ("drake-body", drake_body, dict(shape=drake_body_shape, voxel=0, quads=420, sharp=11, reach=.9)),
    ("drake-head", drake_head, dict(shape=drake_head_shape, voxel=0, quads=900, sharp=12, reach=.8)),
    ("drake-eye", drake_eye, dict(voxel=.12, quads=90, sharp=20, reach=.3, glows=True)),
    ("drake-foot", drake_foot, dict(shape=drake_foot_shape, voxel=0, quads=150, sharp=11, reach=.6)),
    ("drake-tail", drake_tail, dict(shape=drake_tail_shape, voxel=0, quads=380, sharp=11, longest=3, reach=.7)),
    ("drake-wing", drake_wing, dict(shape=drake_wing_shape, voxel=0, quads=420, sharp=11, longest=3, reach=.7)),
]
