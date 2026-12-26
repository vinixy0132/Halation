"""Small things worn on the head, on the tail and on the wings: holly, a bell, bows, flowers, a note and golden feathers.
Flowers and bows look towards -z."""
import math
import numpy as np
from kit import *
from trim import *
from hats import sq, sheet, strands
from crowns import sunflower_at, PEARL

scene = open_scene("Halation - Garden")
GOLD = gold()
LEAF = painted("Glossy leaf", rough=.28, gloss=.45, wear=.3, shade=.8, corner=.8, deep=.5)
PETAL = painted("Soft petal", rough=.6, gloss=.12, wear=.15, shade=.6, corner=.7, deep=.6)
BERRY = painted("Berry", rough=.07, gloss=.95, wear=.1, shade=.7, corner=.7, deep=.5)
BARK = painted("Bark", rough=.8, gloss=.06, wear=.45, shade=.95, corner=.8, deep=.35)
SATIN = painted("Dyed satin", rough=.28, gloss=.5, wear=.25, dye=1, shade=.85, corner=.9, deep=.5)
VELVET = painted("Dyed velvet", rough=.5, gloss=.2, wear=.2, dye=1, shade=.85, corner=.9, deep=.45)
ENAMEL = painted("Enamel", metal=.35, rough=.08, gloss=.95, wear=.3, dye=1, shade=.6, corner=.6, deep=.6)
DOWN = painted("Down", rough=.7, gloss=.08, wear=.1, shade=.6, corner=.5, deep=.6)
SKY_GEM = material("Sky stone", 0x6AD0FF, 0x0A4AA0, metal=.2, rough=.05, gloss=1, wear=1, dye=1, grain=.5, size=.8, corner=.5)
SHADOW = material("Inside", 0x3A2208, 0x120802, rough=.9)


def lens(name, p, thick, mat):
    """A thin closed shape for the outline: both sides meet at the edge, so it needs few faces."""
    n, m, _ = p.shape
    du, dv = np.gradient(p, axis=1), np.gradient(p, axis=0)
    out = np.cross(dv, du)
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=2, keepdims=True))
    back = {}
    pts = list((p + out * thick / 2).reshape(-1, 3))
    for i in range(n):
        for j in range(m):
            if 0 < i < n - 1 and 0 < j < m - 1:
                back[i * m + j] = len(pts)
                pts.append(p[i, j] - out[i, j] * thick / 2)
            else:
                back[i * m + j] = i * m + j
                pts[i * m + j] = p[i, j]
    f = grid(n, m)
    return mesh(name, np.array(pts), f + [tuple(back[q] for q in g[::-1]) for g in f], mat, 60)


def blunt(w):
    """A leaf that ends in an exact point can turn inside out, so its tip stays a hair wide."""
    return np.maximum(w, .045)


def both_sides(c):
    return np.concatenate([np.asarray(c).reshape(-1, 3)] * 2)


def moved(p, m):
    return p @ m[:, :3].T + m[:, 3]


# ---------------------------------------------------------------- holly
def holly_leaf(n, m):
    """From its stem at the origin to its point at x = 6.8, y across. Eight spines, and the skin rises between them."""
    v, u = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    k = v * 4.5
    f = np.abs(2 * (k - np.floor(k)) - 1)
    wide = 2.35 * np.sin(PI * np.clip(.06 + .94 * v, 0, 1) ** .82) ** .75 * (.52 + .48 * f ** 1.5)
    wide = blunt(wide * (1 - v ** 14))
    x = 6.8 * v + .25 * np.abs(u) ** 3 * f
    y = u * wide + .5 * np.sin(v * 2.2)
    z = -.75 * np.sin(PI * v) + .30 * np.abs(u) ** 1.4 - .30 * f * np.abs(u) ** 3 + .16 * np.cos(k * TAU) * np.abs(u) ** 1.5 + .5 * v ** 3
    return np.stack([x, y, z], -1), v, u


LEAVES = [((.45, .55, .1), (1, -.42, .05), (.42, 1, .1), 1.0), ((-.45, .55, .1), (-1, -.42, .05), (.42, -1, -.1), 1.0), ((.35, -.2, .35), (.62, -.70, .10), (.8, .6, .1), .60), ((-.35, -.2, .35), (-.62, -.70, .10), (.8, -.6, -.1), .60)]


def holly():
    rng = np.random.default_rng(41)
    for i, (at, x, y, size) in enumerate(LEAVES):
        p, v, u = holly_leaf(260, 121)
        s = np.sign(u)
        vein = np.abs((v * 9 - 1.9 * np.abs(u) + 40) % 1 - .5) * 2
        rib = smooth(.12, .02, np.abs(u))
        side = smooth(.86, .98, vein) * (np.abs(u) < .93)
        p[..., 2] += -.09 * np.sin(PI * vein) * np.sin(PI * np.abs(u)) + .10 * rib
        ob = sheet(f"leaf {i}", moved(p, place(at, x, y, size)), .16 * size, LEAF)
        n = cloud(v * 7 + i * 3, u * 3 + 9, 301 + i)
        c = ramp(.45 + .8 * (n - .5) + .22 * vein - .12, (0, 0x04200F), (.4, 0x0C4A24), (.7, 0x1E7A3A), (1, 0x58B85C))
        c = over(c, 0xA8DC8C, .55 * side + .85 * rib)
        # A pale rim, and a little frost on the upper half.
        c = over(c, 0xBAD486, .42 * smooth(.90, .98, np.abs(u) + .08 * (n - .5)))
        frost = smooth(.70, .82, cloud(v * 22, u * 10 + i * 7, 311 + i, 2) + .06 * s * (1 if x[0] < 0 else -1))
        c = over(c, 0xF4FAFF, .55 * frost)
        paint(ob, both_sides(c))
    for i, (x, y, r) in enumerate(((0, -1.35, 1.32), (-1.38, .72, 1.28), (1.40, .80, 1.24))):
        at = np.array((x, y, -1.15 - .12 * i))
        ob = ball(f"berry {i}", at, r, BERRY, 60, 90)
        a, b, d = (q.astype(float) for q in spots(ob))
        up = (b - at[1]) / r
        n = cloud(a * 2 + 5 * i, b * 2, 321)
        c = ramp(.5 - .30 * up + .5 * (n - .5), (0, 0x5A0410), (.45, 0xC01022), (.75, 0xEE2A34), (1, 0xFF7466))
        w = np.array((.25 * x, .30 + .2 * i, -1.0))
        w /= np.linalg.norm(w)
        q = np.hypot((a - at[0]) / r - w[0], (b - at[1]) / r - w[1]) + 5 * (d - at[2] > 0)
        spin = np.arctan2((b - at[1]) / r - w[1], (a - at[0]) / r - w[0])
        c = over(c, 0x2A0E08, smooth(.24, .16, q * (1 + .28 * np.cos(5 * spin))))
        c = over(c, 0xFFE6DC, .9 * smooth(1.1, .7, np.hypot(((a - at[0]) / r + .36) / .24, ((b - at[1]) / r + .42) / .15)) * (d < at[2]))
        paint(ob, c)


def holly_shape():
    for i, (at, x, y, size) in enumerate(LEAVES):
        v = np.array((0, 1, 2, 3, 4, 5, 6, 7, 8, 9)) / 9
        fine, _, _ = holly_leaf(181, 3)
        lens(f"leaf {i}", moved(fine[(v * 180).round().astype(int)], place(at, x, y, size)), .34 * size, LEAF)
    for i, (x, y, r) in enumerate(((0, -1.35, 1.32), (-1.38, .72, 1.28), (1.40, .80, 1.24))):
        ball(f"berry {i}", (x, y, -1.15 - .12 * i), r + .04, BERRY, 7, 10)


# ---------------------------------------------------------------- bell
def bell():
    a = np.linspace(0, TAU, 720, False)
    y = np.linspace(-2.58, 2.58, 420)
    r = 2.55 * np.sqrt(np.maximum(1e-4, 1 - (y / 2.6) ** 2))
    q = r[:, None] * np.ones(720)
    v = y[:, None] * np.ones(720)
    d = VINE((a / TAU * TAU * 2.55)[None] * np.ones_like(q), v + 1.0)
    band = np.abs(v + 1.0) < .62
    q = q + np.where(band, -.10 + .13 * smooth(.04, -.06, d), 0)
    for at, w, h in ((-.18, .16, .16), (.20, .16, .16), (-1.82, .09, .09)):
        q = q + h * np.sqrt(np.maximum(0, 1 - ((v - at) / w) ** 2))
    # The cross cut in the bottom, with a round hole at each end.
    x, z = q * np.cos(a), q * np.sin(a)
    low = v > .3
    slit = np.minimum(np.where(np.hypot(x, z) < 9, np.minimum(np.abs(x), np.abs(z)), 9), 9) - .16
    slit = np.where(v > 1.0, slit, 9)
    for b in range(4):
        n = np.array((math.cos(b * PI / 2), math.sin(b * PI / 2)))
        hole = np.sqrt((x - n[0] * 2.38) ** 2 + (z - n[1] * 2.38) ** 2 + (v - 1.0) ** 2) - .40
        slit = np.minimum(slit, hole)
    slit = np.where(low, slit, 9)
    k = 1 - .13 * smooth(.02, -.08, slit) + .035 * smooth(.20, .06, slit) * (slit > 0)
    pts = np.stack([x * k, v * np.where(slit < 9, 1 - .02 * smooth(.02, -.08, slit), 1), z * k], -1)
    ob = mesh("bell", pts.reshape(-1, 3), grid(420, 720, wrap_c=True, caps=True), GOLD, 40)
    inlay(ob, SHADOW, (-slit - .01).ravel())
    turned("cap", (0, 0, 0), [(2.30, 1.1), (2.50, 1.1), (2.66, .8), (2.78, .42), (3.0, .34)], GOLD, 40, (0, -1, 0), bump=lambda b: .07 * np.cos(b * 10))
    b = np.linspace(0, TAU, 60, False)
    tube("ring", np.stack([.68 * np.cos(b), -3.42 + .62 * np.sin(b), 0 * b], 1), .19, GOLD, 14, True)


VINE = vine(TAU * 2.55 / 5, 1.3, .075)


def bell_shape():
    lathe("bell", [(y, 2.66 * math.sqrt(max(0, 1 - (y / 2.66) ** 2)) + .01) for y in (-2.62, -2.2, -1.4, -.5, .5, 1.4, 2.2, 2.62)], GOLD, 14)
    b = np.linspace(0, TAU, 10, False)
    tube("ring", np.stack([.68 * np.cos(b), -3.40 + .62 * np.sin(b), 0 * b], 1), .23, GOLD, 5, True)


# ---------------------------------------------------------------- bows
BLUES = ((0, 0x0A1450), (.35, 0x1E3CB0), (.65, 0x3E6CEC), (1, 0x9CC0FF))
REDS = ((0, 0x38040E), (.35, 0x8C0E22), (.65, 0xCE2A3C), (1, 0xFF8A84))


def loop_net(s, n, m, wide, high, puff):
    """One loop of a bow, seen from the front: narrow at the knot, full at its round end. Returns front and back."""
    u, v = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    x = wide * (.06 + .94 * u) - .55 * np.abs(v) ** 3 * smooth(.6, 1, u) * wide / 6 - .20 * wide / 6 * (1 - v ** 2) * smooth(.7, 1, u)
    h = high * (.24 + .76 * np.sin(PI / 2 * np.clip(u * 1.12, 0, 1)) ** 1.15) * (1 - .10 * smooth(.75, 1, u))
    y = v * h - .38 * u * high * .6
    deep = puff * np.sin(PI * np.clip(u, 0, 1)) ** .6 * (1 - np.abs(v) ** 2.4)
    pleat = np.sin(v * 9 + 1.5 * np.sin(u * 3)) * (1 - u) ** 1.3 * .30 * puff + np.sin(v * 4 + 2 + s) * .16 * puff * np.sin(PI * u)
    edge = (1 - np.abs(v) ** 8) * np.sin(PI * np.clip(u, 0, 1)) ** .3
    front = np.stack([s * x, y, -.12 - deep - pleat * edge], -1)
    back = np.stack([s * x, y, .12 + deep * .7 + pleat * edge * .5], -1)
    return front, back, u, v


def cloth_colors(tones, u, v, fold, seed):
    n = cloud(u * 4 + 3, v * 3 + 8, seed)
    return ramp(.48 + .42 * (n - .5) + .30 * fold, *tones)


def dots_on(c, x, y, every, r, color=0xFFFFFF):
    row = np.round(y / (every * .87))
    off = (row % 2) * every / 2
    q = np.hypot(x - off - np.round((x - off) / every) * every, y - row * every * .87)
    on = smooth(r + .035, r - .035, q)
    return over(c, color, on * .96), on


def make_bow(m, wide, high, puff, tails, tones, mat, dotted, seed, tail_way=0.0):
    """Two loops, two ends and a gathered knot with golden edges."""
    for s in (-1, 1):
        front, back, u, v = loop_net(s, 170, 150, wide, high, puff)
        for name, p in (("front", front), ("back", back)):
            fold = -np.sin(v * 9 + 1.5 * np.sin(u * 3)) * (1 - u) ** 1.3 * -1 + .35 * np.sin(PI * u) * (1 - v ** 2)
            c = cloth_colors(tones, u, v + s * 3, fold, seed)
            if dotted:
                c, on = dots_on(c, p[..., 0], p[..., 1], 1.62, .33, 0xFFF8EC)
                p = p + np.stack([0 * on, 0 * on, (-.05 if name == "front" else .05) * on], -1)
            ob = sheet(f"{name} {s}", moved(p, m), .10, mat)
            paint(ob, both_sides(c))
        line = np.concatenate([front[:, 0], front[-1, 1:], front[-2::-1, -1]])
        line = (line + np.concatenate([back[:, 0], back[-1, 1:], back[-2::-1, -1]])) / 2
        rope(f"piping {s}", moved(line, m), .23, [GOLD, GOLD], False, .9, 7)
        # An end of ribbon, cut like a swallow's tail.
        p, u, v = end_net(s, 170, 70, *tails, tail_way)
        c = cloth_colors(tones, u, v + s * 5, .5 * np.sin(v * 3 + u * 5), seed + 1)
        if dotted:
            c, on = dots_on(c, p[..., 0] + .4, p[..., 1], 1.62, .33, 0xFFF8EC)
        ob = sheet(f"end {s}", moved(p, m), .16, mat)
        paint(ob, both_sides(c))
        line = np.concatenate([p[:, 0], p[-1, 1:], p[-2::-1, -1]])
        rope(f"end piping {s}", moved(line, m), .17, [GOLD, GOLD], False, 1.1, 6)
    r = np.array((.95, 1.12, .92)) * high / 2.9
    ob = ball("knot", (0, 0, 0), 1, mat, 70, 110)
    x, y, z = (q.astype(float) for q in spots(ob))
    fold = np.cos(np.arctan2(y, np.abs(x) + .001) * 7 + 2 * x)
    p = np.stack([x * r[0], y * r[1], z * r[2]], 1) * (1 + .05 * fold * (1 - np.abs(y)))[:, None]
    q = moved(p + (0, 0, -.35 * high / 2.9), m)
    ob.data.vertices.foreach_set("co", np.stack([q[:, 0], q[:, 2], -q[:, 1]], 1).astype('f').ravel())
    ob.data.update()
    paint(ob, ramp(.52 + .36 * fold - .15 * y, *tones))


def end_net(s, n, m, long, wide, spread, way):
    u, v = np.meshgrid(np.linspace(0, 1, n), np.linspace(-1, 1, m), indexing='ij')
    w = wide * (.45 + .55 * u ** .7)
    x = s * (.35 + spread * u ** .8 + v * w * .95 + .18 * np.sin(u * 5))
    y = .3 + long * u - (1 - np.abs(v)) * wide * .75 * u ** 10 + v * w * .28
    z = .25 - .25 * np.sin(u * 4 + 1) - .20 * np.sin(v * 3 + u * 5) * u + way * u ** 1.6
    return np.stack([x, y, z], -1), u, v


def bow_shape(m, wide, high, puff, tails, mat, tail_way=0.0):
    for s in (-1, 1):
        front, back, _, _ = loop_net(s, 7, 7, wide + .12, high + .12, puff + .06)
        pts = np.concatenate([front.reshape(-1, 3), back.reshape(-1, 3)])
        f = grid(7, 7)
        f = f + [tuple(49 + q for q in g[::-1]) for g in f]
        rim = [(0, j) for j in range(7)] + [(i, 6) for i in range(1, 7)] + [(6, j) for j in range(5, -1, -1)] + [(i, 0) for i in range(5, 0, -1)]
        for a, b in zip(rim, rim[1:] + rim[:1]):
            a, b = a[0] * 7 + a[1], b[0] * 7 + b[1]
            f.append((a, b, b + 49, a + 49))
        mesh(f"loop {s}", moved(pts, m), f, mat, 60)
        p, _, _ = end_net(s, 7, 3, tails[0] + .1, tails[1] + .12, tails[2], tail_way)
        lens(f"end {s}", moved(p, m), .42, mat)
    k = high / 2.9
    a = ball("knot", (0, 0, 0), 1, mat, 6, 10)
    x, y, z = spots(a)
    q = moved(np.stack([x * k, y * 1.16 * k, z * .96 * k - .35 * k], 1), m)
    a.data.vertices.foreach_set("co", np.stack([q[:, 0], q[:, 2], -q[:, 1]], 1).astype('f').ravel())
    a.data.update()


UPRIGHT = place((0, 0, 0))
HEAD_BOW = (UPRIGHT, 6.5, 2.95, 1.15, (6.0, 1.25, 2.6))
# On the tail it lies on top: what was the front looks up.
ON_TOP = place((0, -3.45, 0), (1, 0, 0), (0, 0, 1))
TAIL_BOW = (ON_TOP, 5.2, 2.25, .75, (2.3, .95, 2.5))


def bunny_bow():
    make_bow(*HEAD_BOW, BLUES, SATIN, True, 331)
    ball("pearl", (0, 0, -1.35), .52, PEARL, 20, 28)
    turned("seat", (0, 0, -1.12), [(0, .60), (.14, .66), (.26, .58)], GOLD, 40, (0, 0, -1), bump=lambda b: .05 * np.cos(b * 12))


def tail_bow():
    make_bow(*TAIL_BOW, REDS, VELVET, False, 341)
    # A collar of velvet around the tail with two golden braids.
    n, w = 700, 60
    a, v = np.meshgrid(np.linspace(0, TAU, n, False), np.linspace(-1, 1, w), indexing='ij')
    r = 2.85 + .22 * (1 - v ** 4) + .05 * np.sin(a * 16 + 3 * v)
    ob = sheet("collar", np.stack([r * np.cos(a), r * np.sin(a), .92 * v], -1).transpose(1, 0, 2), .22, VELVET, True)
    c = ramp(.5 + .6 * (cloud(np.cos(a) * 4 + 6, np.sin(a) * 4 + v, 343) - .5) + .12 * np.sin(a * 16 + 3 * v), *REDS).transpose(1, 0, 2)
    paint(ob, both_sides(c))
    b = np.linspace(0, TAU, 300, False)
    for s in (-1, 1):
        rope(f"braid {s}", np.stack([3.0 * np.cos(b), 3.0 * np.sin(b), 0 * b + s * .84], 1), .21, [GOLD, GOLD], True, .9, 7)
    studs = ball("stud", (0, 0, 0), .19, GOLD, 8, 12)
    copies(studs, [np.column_stack([np.eye(3), (3.1 * math.cos(q), 3.1 * math.sin(q), 0)]) for q in TAU * np.arange(18) / 18])
    # A small heart in the middle of the knot.
    ob = volume("heart", lambda x, y, z: np.maximum(np.hypot(x * 1.0, (z + .12) * 1.0 + .55 * np.sqrt(np.abs(x) + .02) - .18) - .62, np.abs(y + 4.55) - .26), (-1, -5.1, -1.2), (1, -4.0, 1.2), .03, GOLD)


def tail_bow_shape():
    bow_shape(*TAIL_BOW[:5], VELVET)
    a = np.linspace(0, TAU, 14, False)
    rows = [np.stack([r * np.cos(a), r * np.sin(a), 0 * a + z], 1) for r, z in ((2.72, -.98), (3.16, -.98), (3.22, 0), (3.16, .98), (2.72, .98))]
    mesh("collar", np.concatenate(rows), grid(5, 14, wrap_r=True, wrap_c=True), VELVET, 40)


ARCH = [(-9.62, -9.0, 0), (-9.62, -12.0, 0), (-9.35, -14.9, 0), (-8.0, -16.9, 0), (-5.2, -17.55, 0), (0, -17.62, 0), (5.2, -17.55, 0), (8.0, -16.9, 0), (9.35, -14.9, 0), (9.62, -12.0, 0), (9.62, -9.0, 0)]


def arch_net(n, m, fat=0.0):
    p = curve(ARCH, n)
    t = np.gradient(p, axis=0)
    t /= np.linalg.norm(t, axis=1, keepdims=True)
    out = np.stack([t[:, 1], -t[:, 0], 0 * t[:, 0]], 1)
    along = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    a = np.linspace(0, TAU, m, False)
    return p, out, along, a


def bunny_band():
    """Satin over a padded band, with the dots of the bow and a golden braid along both edges."""
    n, m = 1900, 110
    p, out, along, a = arch_net(n, m)
    s = along[:, None] * np.ones(m)
    # Fine creases where the satin is pulled around the bends.
    n1 = cloud(s * .9, np.sin(a) * 1.5 + 5, 351)
    fold = np.sin(s * 2.1 + .8 * np.sin(a) + 5 * n1) * (.35 + .65 * n1)
    # The front and the outside show the dots, each turned with the band.
    side = a[None] * .92 * np.ones((n, 1))
    c = ramp(.50 + .16 * fold + .30 * (n1 - .5), *BLUES)
    c, on = dots_on(c, s - along[-1] / 2, side - .92 * PI, 1.62, .33, 0xFFF8EC)
    r = 1 + .022 * fold + .03 * on
    pts = p[:, None] + out[:, None] * (.60 * np.sin(a) * r)[..., None] + np.array((0, 0, 1.)) * (1.06 * np.cos(a) * r)[..., None]
    ob = mesh("band", pts.reshape(-1, 3), grid(n, m, wrap_c=True, caps=True), SATIN, 70)
    paint(ob, c.reshape(-1, 3))
    for s in (-1, 1):
        rope(f"edge {s}", p + out * .52 + (0, 0, s * .66), .15, [GOLD, GOLD], False, 1.1, 6)
    for s in (-1, 1):
        turned(f"end {s}", (s * 9.62, -9.55, 0), [(-.05, .4), (.05, .78), (.35, .84), (.72, .80), (.80, .72)], GOLD, 40, (0, -1, 0))
        ball(f"end pearl {s}", (s * 9.62, -9.45, 0), .42, PEARL, 14, 20)


def bunny_band_shape():
    p, out, _, _ = arch_net(27, 8)
    a = np.linspace(0, TAU, 8, False) + PI / 8
    pts = p[:, None] + out[:, None] * (.70 * np.sin(a))[None, :, None] + np.array((0, 0, 1.)) * (1.22 * np.cos(a))[None, :, None]
    mesh("band", pts.reshape(-1, 3), grid(27, 8, wrap_c=True, caps=True), SATIN, 60)


# ---------------------------------------------------------------- twigs and a leaf
def ring_at(a):
    """The middle of the wreath: a rounded square around the head."""
    r = 11.15 / sq(np.cos(a), np.sin(a), 5)
    return np.stack([r * np.cos(a), -16.0 + .25 * np.sin(3 * a + 1), r * np.sin(a)], -1)


def twigs():
    rng = np.random.default_rng(7)
    n = 1500
    a = np.linspace(0, TAU, n, False)
    base = ring_at(a)
    out = np.stack([np.cos(a), 0 * a, np.sin(a)], 1)
    up = np.array((0, -1., 0))
    for k, (r, turns, far, phase) in enumerate(((.66, 5, .58, 0), (.58, 5, .66, 2.1), (.52, 5, .66, 4.2), (.30, 8, 1.02, 1.0), (.26, -7, 1.04, 3.3))):
        b = a * turns + phase + .5 * np.sin(3 * a + k)
        d = far * (1 + .22 * np.sin(5 * a + k * 2))
        line = base + out * (d * np.cos(b))[:, None] + up * (d * 1.05 * np.sin(b))[:, None]
        m = 34
        knots = np.zeros(n)
        for q in rng.uniform(0, TAU, 9):
            knots += np.exp(-(((a - q + PI) % TAU - PI) / .03) ** 2)
        ob = tube(f"twig {k}", line, r * (1 + .10 * np.sin(a * 23 + k) + .22 * knots), BARK, m, True)
        s = np.repeat(a * 11.5, m)
        w = np.tile(np.linspace(0, TAU, m, False), n)
        ridge = cloud(np.cos(w) * 3 + 9 + k, s * .45 + np.sin(w) * 3, 361 + k, 3)
        relief(ob, .20 * r * (ridge - .5) * 2)
        young = k > 2
        c = ramp(ridge + .1, (0, 0x1E0F08), (.35, 0x4E2C18), (.6, 0x8A5A34), (1, 0xD2A070)) if not young else ramp(ridge + .1, (0, 0x2A2A10), (.4, 0x5A5A24), (.7, 0x8E9440), (1, 0xC4CC78))
        moss = smooth(.62, .74, cloud(s * .25 + k * 7, np.sin(w + .5) * 1.2 + 3, 371)) * smooth(-.2, .6, spots(ob)[1] * -1 - 16.0)
        c = over(c, 0x5E8A2E, .85 * moss * (not young))
        paint(ob, c)
    buds = rng.uniform(0, TAU, 30)
    for i, q in enumerate(buds):
        p = ring_at(np.array(q))
        o = np.array((math.cos(q), 0, math.sin(q)))
        t = np.array((-math.sin(q), 0, math.cos(q)))
        e = o * rng.uniform(.4, 1) + up * rng.uniform(-.2, 1) + t * rng.uniform(-.8, .8)
        e /= np.linalg.norm(e)
        g = p + e * 1.05
        if i % 3:
            m = place(g, np.cross(e, t) + .01, -e, .22 if i % 3 == 1 else .19)
            v, u = np.meshgrid(np.linspace(0, 1, 60), np.linspace(-1, 1, 31), indexing='ij')
            ob = sheet(f"small leaf {i}", moved(leaf_net(v, u), m), .09, LEAF)
            paint(ob, both_sides(leaf_colors(v, u, .1)))
        else:
            tube(f"stem {i}", [p + e * .4, g + e * .2], (.14, .10), BARK, 8)
            ob = ball(f"bud {i}", g + e * .42, (.36, .42, .36), PETAL, 16, 20)
            y = spots(ob)[1].astype(float)
            paint(ob, ramp((g[1] + .8 - y) / 1.4, (0, 0x6E8E3A), (.35, 0xE89AB4), (1, 0xFFE6EE)))
            if i == 0:
                continue
    for ob in scene.collection.objects:
        if ob.name.startswith(("stem", "twig")) and ob.data.attributes.get("c") is None:
            paint(ob, np.tile((.30, .34, .14), (len(ob.data.vertices), 1)))


def leaf_net(v, u):
    """y from 0 at the stem to -8.2 at the tip."""
    w = blunt(2.35 * np.sin(PI * np.clip(v, 0, 1) ** .78) ** .85 * (1 - .035 * np.abs(np.sin(v * 30))))
    x = u * w + .35 * np.sin(v * 2.6)
    z = .42 * np.abs(u) ** 1.3 * np.sin(PI * v) - .30 * np.sin(PI * v) + 1.4 * v ** 2.6 + .07 * np.sin(v * 22 - 5 * np.abs(u)) * np.abs(u) * (1 - v)
    return np.stack([x, -8.2 * v, z * .95], -1)


def leaf_colors(v, u, light=0.0):
    vein = np.abs((v * 8 - 1.7 * np.abs(u) + 40) % 1 - .5) * 2
    n = cloud(v * 6, u * 2 + 5, 381)
    c = ramp(.45 + light + .7 * (n - .5) + .18 * (.5 - vein) + .10 * np.abs(u), (0, 0x0C3A14), (.4, 0x237A2C), (.7, 0x4CAE44), (1, 0xA6E07C))
    c = over(c, 0xCFF0A0, .60 * smooth(.88, .99, vein) * (np.abs(u) < .9) + .85 * smooth(.09, .02, np.abs(u)) * (v < .95))
    return over(c, 0x9A5A2A, .45 * smooth(.92, 1, np.abs(u)) * smooth(.4, .9, v))


def leaf():
    v, u = np.meshgrid(np.linspace(0, 1, 220), np.linspace(-1, 1, 111), indexing='ij')
    p = leaf_net(v, u)
    vein = np.abs((v * 8 - 1.7 * np.abs(u) + 40) % 1 - .5) * 2
    p[..., 2] += -.10 * np.sin(PI * vein) * np.sin(PI * np.abs(u)) + .10 * smooth(.09, .02, np.abs(u))
    paint(sheet("leaf", p, .14, LEAF), both_sides(leaf_colors(v, u)))


def leaf_shape():
    v, u = np.meshgrid(np.array((0, .12, .3, .5, .72, .88, 1)), np.linspace(-1, 1, 5), indexing='ij')
    lens("leaf", leaf_net(v, u), .30, LEAF)


# ---------------------------------------------------------------- flowers
def petal_net(a, v, u, near, far, wide, lift, back, notch=0.0, cup=.0, full=False):
    """One petal that points in the direction a. lift: how far it stands up at the middle, back: how far its tip bends away."""
    if full:
        # Round and wide at its end, like a cherry petal.
        w = wide * (.12 + .88 * np.sin(PI / 2 * np.clip(v * 1.25, 0, 1)) ** 1.1) * (1 - .10 * v ** 6)
        r = near + (far - near) * v * (1 - .34 * np.abs(u) ** 2.6 * v ** 4 - notch * np.exp(-(u / .16) ** 2) * v ** 8)
    else:
        w = blunt(wide * np.sin(PI * np.clip(.04 + .96 * v, 0, 1) ** 1.06) ** .7)
        r = near + (far - near) * v
    s = u * w
    z = -lift * (1 - v) - .25 * lift * np.sin(PI * v) + back * v ** 2 - cup * np.abs(u) ** 2 * np.sin(PI * v ** .8)
    return np.stack([r * math.cos(a) - s * math.sin(a), r * math.sin(a) + s * math.cos(a), z], -1)


def daisy_petals():
    rng = np.random.default_rng(12)
    out = []
    for count, near, far, wide, lift, back, turn in ((15, .9, 4.0, .84, .25, .20, 0), (13, .8, 3.45, .76, .62, .10, .2)):
        for k in range(count):
            out.append((TAU * k / count + turn + rng.normal(0, .035), near, far * rng.uniform(.93, 1.0), wide * rng.uniform(.92, 1.06), lift, back + rng.normal(0, .08)))
    return out


def daisy():
    v, u = np.meshgrid(np.linspace(0, 1, 90), np.linspace(-1, 1, 41), indexing='ij')
    for k, q in enumerate(daisy_petals()):
        p = petal_net(q[0], v, u, *q[1:], .0, .10)
        p[..., 2] += .05 * np.cos(u * 13) * np.sin(PI * v)
        c = ramp(v + .10 * np.cos(u * 13) * .5, (0, 0xD8D49C), (.22, 0xF4F0E4), (.6, 0xFFFFFF), (1, 0xFFF4F6))
        c = over(c, 0xB8B4CC, .28 * smooth(.2, -.9, np.cos(u * 13)))
        c = over(c, 0xF6B4C4, .55 * smooth(.86, 1, v))
        paint(sheet(f"petal {k}", p, .08, PETAL), both_sides(c))
    florets(1.32, .82, 240, .115, ((0, 0xB87008), (.5, 0xF2B418), (1, 0xFFE05A)))


def florets(r, high, n, size, tones):
    """The heart of a flower: small cups in spirals over a dome."""
    i = np.arange(n)
    q, a = r * np.sqrt((i + .5) / n), i * 2.39996
    for part in range(3):
        one = ball(f"floret {part}", (0, 0, 0), (size, size, size * 1.5), PETAL, 7, 9)
        z = spots(one)[2].astype(float) / size
        c = ramp(.30 + .22 * part - .22 * z, *tones)
        paint(one, c)
        copies(one, [np.column_stack([np.eye(3), (d * math.cos(b), d * math.sin(b), -high * (1 - .75 * (d / r) ** 2) - .05)]) for d, b in zip(q[part::3], a[part::3])])
    v, b = np.meshgrid(np.linspace(0, 1, 16), np.linspace(0, TAU, 40, False), indexing='ij')
    ob = mesh("heart", np.stack([r * v * np.cos(b), r * v * np.sin(b), -high * (1 - .75 * v ** 2)], -1).reshape(-1, 3), grid(16, 40, wrap_c=True), PETAL, 60)
    paint(ob, np.tile(ramp(np.array([.05]), *tones), (len(ob.data.vertices), 1)))


def dome_shape(r, high, seg=10):
    a = np.linspace(0, TAU, seg, False)
    rows = [np.stack([w * r * np.cos(a), w * r * np.sin(a), 0 * a + z], 1) for w, z in ((.02, -high - .22), (.55, -high * .86 - .2), (1.02, -high * .28 - .12), (.95, .05))]
    mesh("dome", np.concatenate(rows), grid(4, seg, wrap_c=True), PETAL, 60)


def daisy_shape():
    v, u = np.meshgrid(np.array((0, .45, .85, 1)), np.linspace(-1, 1, 3), indexing='ij')
    for k, q in enumerate(daisy_petals()[:15]):
        lens(f"petal {k}", petal_net(q[0], v, u, q[1], q[2], q[3] * 1.05, q[4] + .15, q[5], .0, .10), .30, PETAL)
    dome_shape(1.38, .82)


def cherry(k):
    return TAU * k / 5 - PI / 2


def blossom():
    v, u = np.meshgrid(np.linspace(0, 1, 150), np.linspace(-1, 1, 101), indexing='ij')
    for k in range(5):
        p = petal_net(cherry(k), v, u, .25, 4.45, 2.25, .30, -.55, .13, .35, True)
        n = cloud(u * 9 + k, v * 1.4, 391, 3)
        p[..., 2] += .10 * np.sin(u * 5 + 3 * v + k) * v + .06 * (n - .5) + (.10 if k % 2 else -.06) * (1 - v)
        c = ramp(v + .22 * (n - .5), (0, 0xC22C62), (.18, 0xEE7AA2), (.5, 0xFFC0D4), (.85, 0xFFE8F0), (1, 0xFFF6FA))
        c = over(c, 0xE0608E, .42 * smooth(.62, .75, cloud(u * 14 + k * 3, v * .8, 393, 2)) * smooth(1, .2, v))
        c = over(c, 0xFFFFFF, .5 * smooth(.93, 1, np.maximum(np.abs(u), v)))
        paint(sheet(f"petal {k}", p, .09, PETAL), both_sides(c))
    rng = np.random.default_rng(3)
    for k in range(18):
        a = TAU * k / 18 + rng.normal(0, .08)
        r = rng.uniform(1.0, 1.85)
        tip = np.array((r * math.cos(a), r * math.sin(a), -1.75 + .35 * r + rng.uniform(-.2, .1)))
        ob = tube(f"thread {k}", curve([(.2 * math.cos(a), .2 * math.sin(a), -.3), tip * (.55, .55, .72), tip], 12), .055, PETAL, 6, up=(0, .1, 1))
        paint(ob, np.tile(ramp(np.array([.5]), (0, 0xFFD8E4), (1, 0xFFF0C8)), (len(ob.data.vertices), 1)))
        ob = ball(f"grain {k}", tip, (.17, .17, .13), PETAL, 8, 10)
        paint(ob, np.tile(ramp(np.array([rng.random()]), (0, 0xE89A18), (1, 0xFFE070)), (len(ob.data.vertices), 1)))
    ob = ball("heart", (0, 0, -.25), (.62, .62, .45), PETAL, 16, 24)
    paint(ob, np.tile(ramp(np.array([.5]), (0, 0x9A1C4C), (1, 0xD84A7C)), (len(ob.data.vertices), 1)))


def blossom_shape():
    v, u = np.meshgrid(np.array((0, .3, .6, .85, 1)), np.linspace(-1, 1, 5), indexing='ij')
    for k in range(5):
        lens(f"petal {k}", petal_net(cherry(k), v, u, .20, 4.5, 2.3, .30, -.55, .13, .35, True), .30, PETAL)
    rng = np.random.default_rng(3)
    for k in range(18):
        a = TAU * k / 18 + rng.normal(0, .08)
        r = rng.uniform(1.0, 1.85)
        tip = np.array((r * math.cos(a), r * math.sin(a), -1.75 + .35 * r + rng.uniform(-.2, .1)))
        if k % 2 == 0:
            ball(f"grain {k}", tip, (.22, .22, .18), PETAL, 2, 4)
            tube(f"thread {k}", [(.2 * math.cos(a), .2 * math.sin(a), -.3), tip], .08, PETAL, 3, up=(0, .1, 1))
    dome_shape(.75, .45, 8)


def sunflower():
    sunflower_at((0, 0, 0), (1, 0, 0), (0, 1, 0), 1.0)
    v, u = np.meshgrid(np.linspace(0, 1, 50), np.linspace(-1, 1, 21), indexing='ij')
    for k in range(9):
        p = petal_net(TAU * k / 9 + .2, v, u, .3, 2.5, .8, .0, .12)
        p[..., 2] = .42 + .06 * v
        paint(sheet(f"green {k}", p, .10, LEAF), both_sides(leaf_colors(v, u)))


def sunflower_shape():
    n = 34
    a = TAU * np.arange(n) / n
    r = np.where(np.arange(n) % 2 == 0, 4.75, 4.05)
    rows = [np.stack([w * r * np.cos(a), w * r * np.sin(a), 0 * a + z], 1) for w, z in ((.02, -1.2), (.42, -1.05), (.78, -.62), (1, .15), (.72, .50), (.02, .55))]
    mesh("flower", np.concatenate(rows), grid(6, n, wrap_c=True), PETAL, 60)


# Small blue flowers: place, how each one is tipped, and size.
POSY = [((-2.75, -2.2, -.9), (-.25, -.2), 1.55), ((1.55, -2.45, -1.0), (.2, -.25), 1.42), ((-.45, -.2, -1.35), (0, 0), 1.62), ((-3.05, 1.35, -.55), (-.35, .15), 1.28), ((2.45, .75, -.8), (.32, .1), 1.50), ((-.35, 2.55, -.5), (0, .32), 1.20)]


def posy_place(at, tip, size):
    y = np.array((0, 1, tip[1]))
    return place(at, (1, 0, tip[0]), y, size)


def bluebells():
    v, u = np.meshgrid(np.linspace(0, 1, 60), np.linspace(-1, 1, 41), indexing='ij')
    foot = np.array((.1, .3, 1.15))
    for i, (at, tip, size) in enumerate(POSY):
        m = posy_place(at, tip, size)
        for k in range(5):
            p = petal_net(TAU * k / 5 + i, v, u, .10, 1.0, .58, .10, -.06, .06, .08, True)
            c = ramp(v + .25 * (cloud(u * 6 + k, v * 2 + i, 401) - .5), (0, 0x2A46C8), (.4, 0x4C86F4), (.8, 0x86BCFF), (1, 0xC4E2FF))
            c = over(c, 0xFFFFFF, .9 * smooth(.40, .28, v) * smooth(.5, .2, np.abs(u)))
            c = over(c, 0x1E34A8, .35 * smooth(.1, .02, np.abs(np.abs(u) - .35)) * smooth(.95, .5, v))
            paint(sheet(f"petal {i} {k}", moved(p, m), .07, PETAL), both_sides(c))
        a = np.linspace(0, TAU, 40, False)
        ob = tube(f"eye {i}", moved(np.stack([.17 * np.cos(a), .17 * np.sin(a), 0 * a - .17], 1), m), .09 * size, PETAL, 10, True)
        paint(ob, np.tile(ramp(np.array([.6]), (0, 0xE8A010), (1, 0xFFE468)), (len(ob.data.vertices), 1)))
        at = np.asarray(at, float)
        ob = tube(f"stem {i}", curve([foot, (foot + at) / 2 + (0, .2, .45), at + (0, 0, .10)], 24), .13, LEAF, 10)
        paint(ob, np.tile(ramp(np.array([.5]), (0, 0x2E7A34), (1, 0x7CC45C)), (len(ob.data.vertices), 1)))
    for i, (way, size) in enumerate((((.9, .9, -.1), .44), ((-.7, .9, 0), .36), ((.95, -.35, .05), .36))):
        y = -np.array(way) / np.linalg.norm(way)
        vv, uu = np.meshgrid(np.linspace(0, 1, 90), np.linspace(-1, 1, 51), indexing='ij')
        ob = sheet(f"leaf {i}", moved(leaf_net(vv, uu), place(foot + (0, 0, -.2), np.cross(y, (0, 0, 1.)), y, size)), .10, LEAF)
        paint(ob, both_sides(leaf_colors(vv, uu)))


def bluebells_shape():
    foot = np.array((.1, .3, 1.15))
    for i, (at, tip, size) in enumerate(POSY):
        m = posy_place(at, tip, size)
        a = TAU * np.arange(10) / 10 + i
        r = np.where(np.arange(10) % 2 == 0, 1.03, .80)
        rows = [np.stack([w * r * np.cos(a), w * r * np.sin(a), 0 * a + z], 1) for w, z in ((.02, -.26), (.45, -.17), (1, -.04), (.02, .10))]
        mesh(f"flower {i}", moved(np.concatenate(rows), m), grid(4, 10, wrap_c=True), PETAL, 60)
        at = np.asarray(at, float)
        tube(f"stem {i}", curve([foot, (foot + at) / 2 + (0, .2, .45), at + (0, 0, .10)], 4), .18, LEAF, 3)
    for i, (way, size) in enumerate((((.9, .9, -.1), .44), ((-.7, .9, 0), .36), ((.95, -.35, .05), .36))):
        y = -np.array(way) / np.linalg.norm(way)
        v, u = np.meshgrid(np.array((0, .25, .55, .82, 1)), np.linspace(-1, 1, 3), indexing='ij')
        lens(f"leaf {i}", moved(leaf_net(v, u), place(foot + (0, 0, -.2), np.cross(y, (0, 0, 1.)), y, size)), .22, LEAF)


# ---------------------------------------------------------------- note
def note():
    def form(x, y, z):
        c, s = math.cos(-.42), math.sin(-.42)
        u, w = (x + .95) * c - (y - 2.6) * s, (x + .95) * s + (y - 2.6) * c
        d = egg(u, w, z, 1.72, 1.18, .86)
        d = melt(d, np.maximum(np.hypot(x - .52, z * .85) - .27, np.maximum(y - 2.5, -4.15 - y)), .12)
        # The flag swings down from the top of the stem.
        t = np.clip((y + 4.1) / 4.4, 0, 1)
        mid = .55 + 2.55 * np.sin(PI / 2 * t) ** 1.25 - .75 * smooth(.72, 1, t)
        thick = .62 * (1 - t) ** .8 * (.35 + .65 * smooth(0, .25, t)) + .10
        flag = np.maximum(np.maximum((np.abs(x - mid) - thick) * .72, np.abs(z) - .24 - .10 * (1 - t)), np.maximum(-4.12 - y, y - .30))
        return melt(d, flag, .18)
    ob = volume("note", form, (-3.2, -4.6, -1.2), (3.8, 4.4, 1.2), .045, ENAMEL, 60)
    x, y, z = (q.astype(float) for q in spots(ob))
    n = cloud(x * 1.4 + 6, y * 1.1 + 4, 411)
    c = ramp((y + 4.2) / 8.2 + .25 * (n - .5), (0, 0xFFB8F0), (.35, 0xF45AD0), (.7, 0xC42CC0), (1, 0x7A1AA0))
    c = over(c, 0xFFFFFF, .85 * smooth(1.1, .75, np.hypot((x + 1.55) / .62, (y - 2.05) / .22 + (x + 1.55) * .9)) * (np.abs(z) > .3))
    c = over(c, 0xFFE4FA, .55 * smooth(.34, .10, np.abs(cloud(x * .8 + 3, y * .5, 413) - .62) * 6))
    paint(ob, c)
    turned("cap", (.52, -4.12, 0), [(-.12, .30), (0, .36), (.14, .30), (.22, .12)], GOLD, 24, (0, -1, 0))
    a = np.linspace(0, TAU, 160, False)
    c, s = math.cos(-.42), math.sin(-.42)
    u, w = 1.70 * np.cos(a), 1.16 * np.sin(a)
    tube("rim", np.stack([-.95 + u * c + w * s, 2.6 - u * s + w * c, 0 * a], 1), .13, GOLD, 10, True)


# ---------------------------------------------------------------- feathers
def down_net(v, u):
    w = blunt(2.15 * np.sin(PI * np.clip(.08 + .92 * v, 0, 1) ** .8) ** .8)
    x = u * w + .35 * np.sin(v * 3)
    return np.stack([x, -4.1 + 8.8 * v + .36 * np.abs(u) * (1 - v), .35 * np.abs(u) ** 1.6 + .30 * np.sin(PI * v) - .2], -1)


def feather_down():
    v, u = np.meshgrid(np.linspace(0, 1, 260), np.linspace(-1, 1, 101), indexing='ij')
    lie = v * 8.8 - np.abs(u) * 2.2
    side = np.sign(u) * 5 + 9
    gap = smooth(.62, .78, cloud(lie * .7, side, 421, 2)) * np.abs(u) ** 2
    p = down_net(v, u * (1 - .10 * cloud(lie * 3, side, 422, 2) - .32 * gap))
    p[..., 2] += .04 * ribs(lie, .34)
    c = ramp(.55 + .45 * (cloud(lie * .8, side + u, 423) - .5) + .22 * (ribs(lie, .34) - .5), (0, 0xB4A48E), (.4, 0xE9E0D0), (.7, 0xFFFBF2), (1, 0xFFFFFF))
    c = over(c, 0xE8C27A, .55 * smooth(.80, 1, v + .10 * np.abs(u)))
    paint(sheet("vane", p, .08, DOWN), both_sides(c))
    q = down_net(np.linspace(0, .96, 60), np.zeros(60))
    line = np.concatenate([[(-.05, -5.15, .10)], q])
    ob = tube("shaft", line + (0, 0, -.02), np.linspace(.15, .04, 61), DOWN, 10)
    y = spots(ob)[1]
    paint(ob, ramp((y + 5) / 9, (0, 0xC8A878), (.3, 0xF6EEDC), (1, 0xFFFFFF)))
    rng = np.random.default_rng(5)
    fluff = []
    for i in range(54):
        t = rng.uniform(0, .22)
        s = rng.choice((-1, 1))
        k = np.linspace(0, 1, 9)
        base = down_net(np.array([t]), np.array([0.]))[0]
        fluff.append(np.stack([base[0] + s * 1.7 * k, base[1] + 1.4 * k ** 1.6 + rng.uniform(-.7, .5) * k, base[2] + rng.uniform(-.25, .35) * k + .12 * np.sin(k * 9 + i)], 1))
    ob = strands("fluff", fluff, .03, DOWN)
    paint(ob, np.ones((len(ob.data.vertices), 3)))


def feather_down_shape():
    v, u = np.meshgrid(np.array((0, .12, .3, .5, .7, .88, 1)), np.linspace(-1, 1, 4), indexing='ij')
    lens("vane", down_net(v, u), .24, DOWN)
    tube("shaft", [(-.05, -5.2, .10), (.0, -3.6, .0)], (.18, .16), DOWN, 4)


ARM = [(1.55, -4.45, .62, 1.0), (3.4, -5.35, .95, 2.0), (6.0, -6.70, 1.18, 3.0), (9.0, -8.25, 1.30, 3.3), (11.6, -9.65, 1.32, 3.3)]
GILDED = [(12.6, -9.7, 20.9, -5.9, 1.05), (12.8, -9.0, 20.7, -3.0, 1.05), (12.8, -8.6, 18.9, -2.2, 1.0), (12.6, -8.2, 16.6, -2.1, .92), (12.9, -10.2, 19.6, -8.7, .95)]


def arm_net(n, m, fat=0.0):
    """The golden sleeve along the front of the wing: an oval that is much deeper than it is high."""
    q = curve(ARM, n)
    t = np.gradient(q[:, :2], axis=0)
    t /= np.linalg.norm(t, axis=1, keepdims=True)
    out = np.stack([t[:, 1], -t[:, 0]], 1)
    a = np.linspace(0, TAU, m, False)
    k = 2.6
    c, s = np.sign(np.cos(a)) * np.abs(np.cos(a)) ** (2 / k), np.sign(np.sin(a)) * np.abs(np.sin(a)) ** (2 / k)
    return q, out, a, c, s


def gilded_net(g, side, v, u):
    x0, y0, x1, y1, wide = g
    d = np.array((x1 - x0, y1 - y0))
    long = np.linalg.norm(d)
    d /= long
    n = np.array((-d[1], d[0]))
    w = blunt(wide * np.sin(PI * np.clip(.16 + .84 * v, 0, 1) ** .9) ** .75)
    bow_ = .55 * np.sin(PI * v)
    x = x0 + d[0] * long * v + n[0] * (u * w - bow_)
    y = y0 + d[1] * long * v + n[1] * (u * w - bow_)
    z = side * (3.45 + .85 * np.sin(PI * np.clip(v * .8, 0, 1)) - .25 * np.abs(u) ** 1.5 - .1 * v)
    return np.stack([x, y, z * np.ones_like(x)], -1)


GOLDEN = painted("Golden feather", metal=.92, rough=.2, gloss=.75, wear=.6, shade=.8, corner=.6, deep=.45)
SCROLL = vine(5.2, 2.5, .15)


def feather_gold():
    n, m = 900, 420
    q, out, a, c, s = arm_net(n, m)
    along = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(q[:, :2], axis=0).T))])
    face = q[:, 3][:, None] * c
    rise = q[:, 2][:, None] * s
    u, w = along[:, None] * np.ones(m), rise * 1.25
    # Plates that overlap like armour, with leaves on them.
    step = along[:, None] / 1.9 + .22 * np.cos(rise / q[:, 2][:, None] * PI / 2)
    f = step - np.floor(step)
    high = .20 * f ** 1.5 - .10 * smooth(.92, 1, f)
    d = SCROLL(u, w)
    high = high + .10 * smooth(.05, -.08, d) * (np.abs(c) > .5)
    nx = s * out[:, :1]
    ny = s * out[:, 1:]
    p = np.stack([q[:, :1] + out[:, :1] * rise + nx * high, q[:, 1:2] + out[:, 1:] * rise + ny * high, face + np.sign(c) * high * np.abs(c)], -1)
    ob = mesh("sleeve", p.reshape(-1, 3), grid(n, m, wrap_c=True, caps=True), GOLD, 45)
    for side in (-1, 1):
        # Scrolls hang below the sleeve.
        for k, (x, y, r, start, turns) in enumerate(((4.0, -3.9, .82, -PI * .6, 1.2), (6.2, -4.9, .95, -PI * .6, 1.25), (8.6, -6.2, 1.02, -PI * .6, 1.25), (10.7, -7.5, .85, -PI * .6, 1.15))):
            line = np.array(curl(x, y, r, start, turns, .20, 40))
            tube(f"scroll {side} {k}", np.column_stack([line[:, 0], line[:, 1], 0 * line[:, 0] + side * (2.35 + .22 * k)]), line[:, 2] * 1.25, GOLD, 10)
            ball(f"scroll eye {side} {k}", (x, y, side * (2.42 + .22 * k)), .26, GOLD, 12, 16)
        rail = curve([(2.0, -3.4, 0), (4.8, -4.0, 0), (7.4, -5.2, 0), (9.8, -6.6, 0), (11.8, -8.0, 0)], 160)
        rope(f"rail {side}", rail + (0, 0, side * 2.6), .24, [GOLD, GOLD], False, .7, 7)
        v, uu = np.meshgrid(np.linspace(0, 1, 170), np.linspace(-1, 1, 61), indexing='ij')
        for k, g in enumerate(GILDED):
            p = gilded_net(g, side, v, uu)
            lie = v * 8 - np.abs(uu) * 1.4
            p[..., 2] += side * (.09 * (ribs(lie, .42) - .5) + .16 * smooth(.14, .03, np.abs(uu)) + .10 * (k % 2))
            c_ = ramp(.42 + .30 * ribs(lie, .42) + .25 * (cloud(lie, uu * 2 + k * 3, 431) - .5), (0, 0x5A2A04), (.4, 0xAC680E), (.7, 0xE0A028), (1, 0xFBCC58))
            c_ = over(c_, 0xFFE69A, .7 * smooth(.14, .03, np.abs(uu)))
            paint(sheet(f"golden {side} {k}", p, .22, GOLDEN), both_sides(c_))
        brooch((12.55, -9.75, side * 3.95), (1, 0, 0) if side < 0 else (-1, 0, 0), (0, 1, 0), 1.75, 1.95, GOLD, SKY_GEM, f"wrist {side}")


def feather_gold_shape():
    q, out, a, c, s = arm_net(9, 10)
    p = np.stack([q[:, :1] + out[:, :1] * (q[:, 2][:, None] + .16) * s, q[:, 1:2] + out[:, 1:] * (q[:, 2][:, None] + .16) * s, (q[:, 3][:, None] + .16) * c], -1)
    mesh("sleeve", p.reshape(-1, 3), grid(9, 10, wrap_c=True, caps=True), GOLD, 45)
    for side in (-1, 1):
        for k, (x, y, r, start, turns) in enumerate(((4.0, -3.9, .82, -PI * .6, 1.2), (6.2, -4.9, .95, -PI * .6, 1.25), (8.6, -6.2, 1.02, -PI * .6, 1.25), (10.7, -7.5, .85, -PI * .6, 1.15))):
            line = np.array(curl(x, y, r, start, turns, .20, 9))
            tube(f"scroll {side} {k}", np.column_stack([line[:, 0], line[:, 1], 0 * line[:, 0] + side * (2.35 + .22 * k)]), line[:, 2] * 1.35, GOLD, 4)
        rail = curve([(2.0, -3.4, 0), (4.8, -4.0, 0), (7.4, -5.2, 0), (9.8, -6.6, 0), (11.8, -8.0, 0)], 6)
        tube(f"rail {side}", rail + (0, 0, side * 2.6), .27, GOLD, 4)
        v, u = np.meshgrid(np.array((0, .2, .45, .75, 1)), np.linspace(-1, 1, 3), indexing='ij')
        for k, g in enumerate(GILDED):
            lens(f"golden {side} {k}", gilded_net(g, side, v, u) + (0, 0, side * .1 * (k % 2)), .55, GOLDEN)
        m = place((12.55, -9.75, side * 3.95), (1, 0, 0) if side < 0 else (-1, 0, 0), (0, 1, 0))
        b = np.linspace(0, TAU, 14, False)
        rows = [np.stack([w * 1.85 * np.cos(b), w * 2.05 * np.sin(b), 0 * b + z], 1) for w, z in ((.05, -.95), (.55, -.82), (.92, -.36), (1.06, -.16), (1.06, .28))]
        mesh(f"brooch {side}", moved(np.concatenate(rows), m), grid(5, 14, wrap_c=True), GOLD, 40)


PIECES = [
    ("holly", holly, dict(shape=holly_shape, voxel=0, quads=460, sharp=12, reach=.5)),
    ("bell", bell, dict(shape=bell_shape, voxel=0, quads=260, sharp=14, reach=.35)),
    ("bunny-band", bunny_band, dict(shape=bunny_band_shape, voxel=0, quads=260, sharp=12, reach=.45)),
    ("bunny-bow", bunny_bow, dict(shape=lambda: bow_shape(*HEAD_BOW[:5], SATIN), voxel=0, quads=520, sharp=12, reach=.6)),
    ("tail-bow", tail_bow, dict(shape=tail_bow_shape, voxel=0, quads=520, sharp=12, reach=.6)),
    ("twigs", twigs, dict(voxel=.24, quads=1450, sharp=9.5, reach=.45)),
    ("leaf", leaf, dict(shape=leaf_shape, voxel=0, quads=60, sharp=13, reach=.4)),
    ("daisy", daisy, dict(shape=daisy_shape, voxel=0, quads=300, sharp=14, reach=.45)),
    ("blossom", blossom, dict(shape=blossom_shape, voxel=0, quads=330, sharp=13, reach=.5)),
    ("sunflower", sunflower, dict(shape=sunflower_shape, voxel=0, quads=250, sharp=13, reach=1.0)),
    ("bluebells", bluebells, dict(shape=bluebells_shape, voxel=0, quads=330, sharp=13, reach=.4)),
    ("note", note, dict(voxel=.15, quads=240, sharp=13, reach=.3)),
    ("feather-down", feather_down, dict(shape=feather_down_shape, voxel=0, quads=80, sharp=13, reach=.35)),
    ("feather-gold", feather_gold, dict(shape=feather_gold_shape, voxel=0, quads=700, sharp=11, reach=.6)),
]
