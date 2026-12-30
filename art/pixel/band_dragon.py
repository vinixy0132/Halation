"""An azure dragon of light on black silk. All pieces are laid out flat: x runs forward, y down, and what has a low z stands
out from the head. The mod lays them around the band."""
import gzip
import struct
import blocks
from living import *

CELL = .25
ALONG, HALF = 76, 2.5
SILK = (0x05070F, 0x080B17, 0x0C1122, 0x121930, 0x1B2747)
CLOUD = (0x070D22, 0x0C1838, 0x132654)
CORD = (0x18357A, 0x2856B8, 0x4482E6, 0x74ACF8, 0xB4D8FF)
AZURE = (0x05123F, 0x08237A, 0x0C3EBE, 0x1467EE, 0x379CFF, 0x86D2FF)
BELLY = (0x2B6FC4, 0x5CA8EC, 0x9AD6FF, 0xD6F3FF)
MANE = (0x0F4FC4, 0x2C86EE, 0x6CC0FF, 0xB4E6FF, 0xEFFBFF)
HORN = (0x8A6F4C, 0xC9AE7E, 0xF0DFB4, 0xFFF8E2)
INK = 0x040A1E
SUN = np.array([-.30, -.72, .62])


def curve(points, steps=24):
    """A smooth way through the points. Radii, if there are any, change along with it."""
    p = np.array(points, float)
    p = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for a, b, c_, d in zip(p, p[1:], p[2:], p[3:]):
        t = np.linspace(0, 1, steps, endpoint=False)[:, None]
        out.append(.5 * (2 * b + (c_ - a) * t + (2 * a - 5 * b + 4 * c_ - d) * t * t + (3 * b - a - 3 * c_ + d) * t ** 3))
    return np.vstack(out + [p[-2:-1]])


class Relief:
    def __init__(self, x0, y0, x1, y1):
        self.low = x0, y0
        w, h = round((x1 - x0) / CELL), round((y1 - y0) / CELL)
        self.x, self.y = np.meshgrid(np.arange(w) * CELL + x0 + CELL / 2, np.arange(h) * CELL + y0 + CELL / 2, indexing='ij')
        self.high = np.full((w, h), -9.)
        self.color, self.light = np.zeros((w, h, 3)), np.zeros((w, h, 3))

    def put(self, where, high, color, light=0):
        """light is how much of the colour shines by itself."""
        where = where & (high > self.high)
        color = np.broadcast_to(color, self.color.shape)
        self.high = np.where(where, high, self.high)
        self.color[where] = color[where]
        self.light[where] = (color * np.broadcast_to(np.asarray(light, float), self.high.shape)[..., None])[where]
        return where

    def solid(self, floor=-.75, dark=.72, dye=True):
        """Fills everything below the relief down to the floor. The walls are darker than what lies on top."""
        top = self.high.max()
        n = round((top - floor) / CELL)
        g = Grid((*self.low, -top), (*self.high.shape, n), (CELL,) * 3)
        up = top - (np.arange(n) + .5) * CELL
        full = up[None, None] < self.high[..., None]
        first = full & (up[None, None] > self.high[..., None] - CELL)
        g.put(full, np.clip(self.color[:, :, None] * np.where(first, 1, dark)[..., None], 0, 1),
              np.clip(self.light[:, :, None] * first[..., None], 0, 1), dye)
        return g


def tube(points, colors, base=0., squash=1., tone=.42, much=.42, light=0, detail=None, parts=6, rings=(-1, -.8, -.3, .3, .8, 1), skin=None):
    """The outer half of a round branch with smooth sides. Its picture still has cells of the usual size. rings are the
    lines along it, from its upper to its lower edge. detail(t, v) adds to how light a place is, and skin(t, v, column, row,
    color, glow) may change both."""
    way = curve(points)
    step = np.r_[0, np.cumsum(np.hypot(*np.diff(way[:, :2], axis=0).T))]
    long = step[-1]
    side = np.gradient(way[:, :2], axis=0)
    side = np.stack([-side[:, 1], side[:, 0]], 1) / np.maximum(1e-9, np.linalg.norm(side, axis=1, keepdims=True))
    if side[0, 1] < 0:
        side = -side

    def on(where):
        s = where * long
        return [np.interp(s, step, k) for k in (way[:, 0], way[:, 1], way[:, 2], side[:, 0], side[:, 1])]

    def spot(where, v):
        x, y, r, a, b = on(where)
        return np.array([x + a * r * v, y + b * r * v, -base - r * squash * np.sqrt(max(0, 1 - v * v))])

    fat = way[:, 2].max()
    wide = max(1, round(long / parts / CELL))
    colors, light = rgb(*colors), np.broadcast_to(np.asarray(light, float), (len(colors),))
    out, row = [], 0
    name = object()
    for j, (v0, v1) in enumerate(zip(rings, rings[1:])):
        rows = max(1, round((np.arcsin(v1) - np.arcsin(v0)) * fat / CELL))
        for i in range(parts):
            t = (i + (np.arange(wide) + .5) / wide) / parts
            v = np.sin(np.arcsin(v0) + (np.arcsin(v1) - np.arcsin(v0)) * (np.arange(rows) + .5) / rows)
            t, v = np.meshgrid(t, v)
            _, _, _, a, b = on(t)
            shade = tone + much * (a * v * SUN[0] + b * v * SUN[1] + np.sqrt(1 - v * v) * SUN[2]) + (0 if detail is None else detail(t, v))
            k = np.clip((shade * len(colors)).astype(int), 0, len(colors) - 1)
            color, glow = colors[k], colors[k] * light[k][..., None]
            if skin:
                column, line = np.meshgrid(np.arange(wide) + i * wide, np.arange(rows) + row)
                color, glow = skin(t, v, column, line, color, glow)
            at = np.array([spot(p / parts, q) for p, q in ((i, v0), (i + 1, v0), (i + 1, v1), (i, v1))])
            keys = [(name, p, q) for p, q in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))]
            out.append(outward(at, [color, glow, np.ones(k.shape, bool)], keys, (0, 0, -1)))
        row += rows
    return out


def outward(at, look, keys, way):
    """Turns a quad so that it is seen from outside."""
    if np.dot(np.cross(at[2] - at[0], at[3] - at[1]), way) < 0:
        at, look, keys = at[[1, 0, 3, 2]], [x[:, ::-1] for x in look], [keys[i] for i in (1, 0, 3, 2)]
    return at, look, keys


def write(name, *parts, along=0, back=False, cut=0, rows=0, polish=None):
    """The same file as blocks.save writes, but the light runs smoothly along the axis the piece bends on, and the sides
    that lie on the head are left out, as nobody sees them. The parts are cubes or lists of quads."""
    points, normals, quads = {}, {}, []
    for n, part in enumerate(parts):
        if isinstance(part, Grid):
            part = [(at, look, [(n, *side[:2], round(p[along] * 4)) for p in at]) for at, look, side in blocks.faces(part, cut, rows)
                    if back or side[:2] != (2, 1)]
        for at, look, keys in part:
            v = [points.setdefault(tuple(np.round(p * blocks.SCALE).astype(int)), len(points)) for p in at]
            quads.append((v, [normals.setdefault(k, len(normals)) for k in keys], look))
    order = sorted(range(len(quads)), key=lambda i: -quads[i][2][0].shape[0])
    wide = max(16, int(np.sqrt(sum(q[2][2].size for q in quads)) * 1.03) + 2, max(q[2][0].shape[1] for q in quads))
    x = y = row = 0
    place = {}
    for i in order:
        h, w = quads[i][2][2].shape
        if x + w > wide:
            x, y, row = 0, y + row, 0
        place[i] = (x, y, w, h)
        x, row = x + w, max(row, h)
    p = np.array(list(points))
    lit = any(q[2][1].any() for q in quads)
    out = [struct.pack('>HHHHHb', wide, y + row, len(p), len(normals), len(quads), lit)]
    out += [p[:, a].astype('>i2').tobytes() for a in range(3)]
    out += [struct.pack('>10H2B', *v, *k, *place[i]) for i, (v, k, _) in enumerate(quads)]
    for which in (0, 1) if lit else (0,):
        pics = [np.round(np.clip(q[2][which], 0, 1) * 85).astype(int) for q in quads]
        planes = [[i[..., 1] for i in pics], [i[..., 0] - i[..., 1] for i in pics], [i[..., 2] - i[..., 1] for i in pics]]
        if which == 0:
            planes.append([q[2][2].astype(int) for q in quads])
        for a in (a for plane in planes for a in plane):
            left, up, both = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
            left[:, 1:], up[1:], both[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
            guess = np.maximum(np.minimum(left, up), np.minimum(np.maximum(left, up), left + up - both))
            guess[0], guess[:, 0] = left[0], up[:, 0]
            out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    if polish:
        much = [polish[0] * (1 - min(1, look[1].mean() * 3)) for _, _, look in quads]
        out.append(bytes([round(polish[1] * 255)]) * len(quads) + bytes(round(k * 255) for k in much) * 4)
    with open(f"../../core/src/main/resources/vista/sculpts/px-{name}.gz", "wb") as f:
        f.write(gzip.compress(b"".join(out), 9, mtime=0))
    lit = sum(q[2][1].max() > .12 for q in quads)
    print(f"{name}: {len(quads)} quads, {lit} of them shine, picture {wide} x {y + row}, {(p.min(0) / 480).tolist()} to {(p.max(0) / 480).tolist()}")


# ---------------------------------------------------------------- the dragon

LONG = 58
# Only what faces up shines, so that the shaded side stays deep.
LIT = (0, 0, 0, 0, .14, .30)
FLOW = (0, .04, .10, .20, .36)
BONE = (0x8FA9C8, 0xF4FBFF)


def thick(x):
    """The body gets thin toward the tail and a little toward the neck. x is 0 at the neck and runs backwards below it."""
    return np.interp(x, (-LONG, -LONG * .82, -LONG * .55, -LONG * .28, -4, 0), (.38, .72, 1.18, 1.42, 1.30, 1.25))


def body():
    def scales(t, v, column, row, color, glow):
        # They lie in rows that are moved by half a scale each time, with a bright rim at the lower edge.
        a, b = (column + 3 * (row // 3 % 2)) % 6, row % 3
        rim = (b == 2) & (a > 0) & (a < 5) | (b == 1) & ((a == 0) | (a == 5))
        i = np.clip(((.47 - .43 * v + .13 * rim) * 6).astype(int), 0, 5)
        color, glow = rgb(*AZURE)[i], rgb(*AZURE)[i] * np.array(LIT)[i][..., None]
        # The belly has broad plates instead.
        under = (v > .52)[..., None]
        plate = np.clip(2 - (v > .84) - (column % 6 == 0), 0, 3)
        return np.where(under, rgb(*BELLY)[plate], color), np.where(under, 0, glow)

    where = np.linspace(-LONG, 1, 13)
    out = tube([(x, 0, thick(x)) for x in where], AZURE, 0, 1.05, parts=47, rings=(-1, -.86, -.5, .1, .52, .86, 1), skin=scales)
    # A crest of small flames along the back.
    for k in np.arange(-LONG + 5, -7, 2.6):
        r = thick(k)
        out += tube([(k + 1.7, -r * .62, .62), (k + .2, -r * 1.10, .56), (k - 1.1, -r * 1.42, .34), (k - 2.4, -r * 1.75, .04)], (0x0C3EBE, 0x2C86EE, 0x6CC0FF, 0xC4ECFF), .3, .7, .16, .30,
                    (0, 0, .08, .25), lambda t, v: .55 * t, 3, (-1, 0, 1))
    return out


def lock(points, base, tone=.20, tip=.50, parts=6):
    """Hair: deep blue at its root and nearly white at its end."""
    return tube(points, MANE, base, .7, tone, .46, FLOW, lambda t, v: tip * t - .12, parts, (-1, -.45, .45, 1))


def flame():
    """The end of the tail: a brush of tongues."""
    out = []
    for y, long, bend, r, base in ((-1.5, 5.6, -1.2, .50, .0), (1.5, 6.4, 1.1, .50, .0), (-.9, 8.4, .1, .60, .15), (.8, 9.4, .5, .60, .1), (0, 11, -.5, .74, .3)):
        out += lock([(1.2, 0, .5), (-1.6, y * .8, r * 1.2), (-long * .6, y + bend * .25, r * .85), (-long, y + bend, .03)], base, .28, .44)
    return out


def head():
    """In profile, looking to +x, with a high brow, a long wavy snout and a round nose."""
    nine = (-1, -.85, -.5, 0, .5, .85, 1)
    five = (-1, -.6, 0, .6, 1)
    # Broad scales on the cheek, none on the snout.
    scales = lambda t, v: .09 * ((np.floor(t * 14) + np.floor(v * 3)) % 2) * (t < .62)
    out = tube([(-1.4, .1, 1.15), (.4, -.15, 1.50), (2.2, -.45, 1.72), (3.8, -.45, 1.45), (5.2, -.15, .95), (6.0, -.05, .5)], AZURE, .25, .85, .16, .60, LIT, scales, 8, nine)
    # The snout with the nose that rises at its end.
    out += tube([(3.6, -.35, 1.10), (5.2, -.10, .92), (6.8, -.10, .80), (8.2, -.45, .92), (9.2, -.70, .88), (9.85, -.72, .10)], AZURE, .35, .9, .18, .60, LIT, None, 8, nine)
    # The upper lip curls up at the nose, with fangs behind it.
    for a, b, r in (((8.3, .55), (8.0, 1.95), .34), ((6.9, .6), (6.7, 1.35), .26), ((5.6, .8), (5.5, 1.4), .24)):
        out += tube([(*a, r), ((a[0] + b[0]) / 2 + .1, (a[1] + b[1]) / 2, r * .8), (*b, .03)], BONE, .75, .8, .55, .5, 0, None, 2, (-1, 0, 1))
    out += tube([(2.8, 1.05, .20), (4.4, .95, .34), (6.4, .62, .34), (8.2, .55, .38), (9.5, .0, .30), (9.8, -.3, .04)], BELLY, .65, .8, .24, .55, 0, None, 7, (-1, 0, 1))
    # Cheek, brow and nose stand out.
    out += tube([(.2, .9, .30), (1.6, 1.15, .66), (3.0, .85, .52), (4.0, .4, .05)], AZURE, .95, .8, .20, .58, LIT, None, 4, five)
    out += tube([(8.1, -1.15, .30), (8.9, -1.2, .52), (9.5, -.95, .10)], AZURE, .9, .8, .36, .5, LIT, None, 3, (-1, 0, 1))
    out += tube([(8.85, -.55, .10), (9.15, -.62, .28), (9.45, -.7, .05)], (INK, INK), 1.25, .3, parts=2, rings=(-1, 0, 1))
    # The eye lies deep under the brow.
    out += tube([(2.7, -.95, .10), (3.6, -.70, .70), (4.9, -.42, .10)], (INK, INK), 1.35, .3, parts=4, rings=(-1, 0, 1))
    out += tube([(3.05, -.76, .04), (3.8, -.60, .48), (4.55, -.44, .04)], (0xC8650F, 0xFFA928, 0xFFDC82), 1.55, .3, .10, .5, (.25, .4, .5), lambda t, v: .3 * (np.abs(t - .6) < .2) - .3 * (v > .3), 4, (-1, 0, 1))
    out += tube([(-1.6, -2.45, .04), (.4, -2.10, .44), (2.6, -1.80, .60), (4.2, -1.22, .52), (5.4, -.60, .06)], MANE, 1.05, .8, .16, .5, FLOW, lambda t, v: .30 * (1 - t), 7, five)
    # An ear in front of the mane.
    return out + tube([(1.5, -.8, .30), (.0, -1.15, .56), (-2.6, -1.85, .03)], AZURE, 1.05, .8, .30, .5, LIT, None, 4, five)


def horns():
    """Swept back, with one branch."""
    ridge = lambda t, v: .10 * (np.abs(t * 7 % 1 - .5) < .25) * (t < .7) - .05
    return tube([(1.8, -1.7, .60), (-.4, -2.85, .56), (-3.2, -3.35, .44), (-6.8, -2.95, .05)], HORN, .8, .9, .30, .50, (0, .04, .10, .2), ridge, 6, (-1, -.4, .4, 1)) \
        + tube([(-1.0, -2.95, .42), (-2.6, -3.95, .34), (-4.9, -4.35, .04)], HORN, .75, .9, .30, .50, (0, .04, .10, .2), None, 4, (-1, 0, 1))


def jaw():
    """It hangs at x = 1.6, so that the mouth can open."""
    five = (-1, -.6, 0, .6, 1)
    out = tube([(2.0, .9, .8), (4.0, 1.25, .85), (6.2, 1.3, .66), (7.6, 1.2, .06)], (INK, 0x0A1B4C), -.1, .3, .3, .3, parts=5, rings=five)
    out += tube([(3.0, 1.75, .30), (5.0, 1.55, .42), (6.6, 1.15, .32), (7.7, 1.25, .03)], (0x1F62C8, 0x5CB4FF, 0xA6E0FF), .1, .8, .30, .5, parts=5, rings=(-1, 0, 1))
    for a, b, r in (((6.9, 2.1), (7.15, .85), .32), ((5.6, 2.2), (5.7, 1.45), .24)):
        out += tube([(*a, r), ((a[0] + b[0]) / 2 - .05, (a[1] + b[1]) / 2, r * .8), (*b, .03)], BONE, .45, .8, .55, .5, 0, None, 2, (-1, 0, 1))
    out += tube([(1.0, .9, .85), (2.4, 1.75, .86), (4.2, 2.35, .62), (6.0, 2.35, .52), (7.2, 1.95, .48), (7.7, 1.75, .05)], AZURE, .2, .9, .16, .60, LIT, None, 8, (-1, -.8, -.3, .3, .8, 1))
    return out + tube([(2.6, 2.35, .20), (4.4, 2.88, .32), (6.2, 2.78, .28), (7.4, 2.25, .04)], BELLY, .35, .8, .24, .55, 0, None, 6, (-1, 0, 1))


def mane():
    """Locks that begin at the back of the head and stream backwards."""
    out = []
    for a, b, c_, d, r, base in (((1.2, -1.5), (-2.4, -2.3), (-6.0, -2.1), (-9.4, -2.7), .54, .35), ((.6, -.7), (-3.0, -1.2), (-7.4, -1.1), (-12.0, -1.5), .70, .75), ((.4, .2), (-3.2, .2), (-7.0, .5), (-11.0, .2), .70, .95),
                                 ((.8, 1.1), (-2.2, 1.5), (-5.4, 1.5), (-9.0, 1.8), .62, .65), ((1.4, 1.7), (-.8, 2.3), (-3.2, 2.4), (-6.4, 2.7), .52, .35), ((3.0, 2.3), (1.8, 2.8), (.2, 2.9), (-1.8, 3.2), .38, .25)):
        out += lock([(*a, r), (*b, r * 1.12), (*c_, r * .72), (*d, .03)], base, parts=8)
    return out


def whisker():
    """Straight here. It begins at x = 0, and the mod lets it curl."""
    return tube([(.2, 0, .27), (-6, 0, .20), (-13, 0, .05)], MANE, 0, 1, .52, .30, .15, lambda t, v: .3 * t, 14, (-1, 0, 1))


def leg():
    """Shoulder, elbow and a paw with claws that reach forward. x = 0 is the shoulder."""
    four = (-1, -.6, 0, .6, 1)
    out = tube([(.8, -.4, .9), (-.8, .5, .98), (-2.3, 1.5, .55)], AZURE, .7, .7, .20, .56, LIT, None, 3, four)
    out += tube([(-2.4, 1.3, .55), (-.8, 2.05, .56), (1.2, 2.15, .50)], AZURE, .95, .8, .20, .56, LIT, None, 3, four)
    for a, b, d in (((1.4, 1.7), (2.5, 1.35), (3.7, 1.95)), ((1.6, 2.2), (2.8, 2.2), (3.8, 2.9)), ((1.0, 2.4), (1.8, 2.8), (2.1, 3.6))):
        out += tube([(.9, 2.15, .42), (*a, .40), (*b, .36)], AZURE, 1.05, .8, .30, .52, LIT, None, 2, (-1, 0, 1))
        out += tube([(a[0] * .3 + b[0] * .7, a[1] * .3 + b[1] * .7, .36), (b[0] + .5 * (d[0] - b[0]) + .15, b[1] + .4 * (d[1] - b[1]), .28), (*d, .02)], BONE, 1.2, .8, .45, .5, 0, None, 2, (-1, 0, 1))
    return out + lock([(-1.6, 1.2, .42), (-3.0, 1.2, .34), (-4.8, .4, .03)], .8, .25, .4, 3)


def pearl():
    """A ball of rings around the axis that looks at the viewer."""
    out = []
    ramp_ = rgb(0xB87428, 0xEBA740, 0xFFD27C, 0xFFF0C8, 0xFFFFFF)
    for j in range(6):
        for i in range(10):
            a, b = np.meshgrid((i + (np.arange(3) + .5) / 3) / 10 * 2 * np.pi, (j + (np.arange(2) + .5) / 2) / 6 * np.pi)
            n = np.stack([np.sin(b) * np.sin(a), -np.cos(b), -np.sin(b) * np.cos(a)], -1)
            k = np.clip(((.42 + .5 * n @ (SUN * (1, 1, -1))) * 5).astype(int), 0, 4)
            keys = [((i + p) % 10, j + q) for p, q in ((0, 0), (1, 0), (1, 1), (0, 1))]
            at = 1.3 * np.array([(np.sin(q * np.pi / 6) * np.sin(p * np.pi / 5), -np.cos(q * np.pi / 6), -np.sin(q * np.pi / 6) * np.cos(p * np.pi / 5)) for p, q in ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))])
            out.append(outward(at, [ramp_[k], ramp_[k] * .16, np.ones(k.shape, bool)], [('ball', *k_) for k_ in keys], at.mean(0)))
    return out


# ---------------------------------------------------------------- silk and clouds

def curl(x, y, r, turns, hand, start, base, thick_, parts):
    """A cord that winds inward."""
    a = np.linspace(0, 1, 9)
    way = start + a * turns * 2 * np.pi
    far = r * (1 - .80 * a)
    return tube([(x + hand * f * np.cos(w), y + f * np.sin(w), thick_ * (1 - .35 * k)) for f, w, k in zip(far, way, a)], CORD, base, .9, .16, .60, (0, 0, .15, .30, .45), None, parts, (-1, 0, 1))


def cloud(x, y, size, base, hand=1):
    """As on old silk: cords that curl, laid on a dark cushion, with a long tail."""
    def at(dx, dy, r):
        return x + hand * dx * size, y + dy * size, r * size

    cushion = tube([at(-3.0, 1.0, .12), at(-1.9, .55, .82), at(-.5, .05, 1.30), at(.5, .05, 1.30), at(1.9, .6, .85), at(2.9, 1.0, .12)], CLOUD[:3], base, .16, .1, .55, parts=6, rings=(-1, -.7, 0, .7, 1))
    # Its lower edge ends on the tail.
    out = cushion + tube([at(-5.4, 1.30, .04), at(-3.2, 1.12, .24), at(-1.0, 1.30, .28), at(1.4, 1.22, .26), at(3.6, 1.35, .04)], CORD, base + .1, .9, .10, .55, (0, 0, .1, .2, .3), None, 6, (-1, 0, 1))
    for dx, dy, r, turns, start, parts in ((-1.75, .55, .72, 1.1, .5, 8), (1.75, .60, .68, 1.1, np.pi + .4, 8), (0, -.15, 1.36, 1.55, .7, 14)):
        a, b, _ = at(dx, dy, 0)
        out += curl(a, b, r * size, turns, hand, start if dx > 0 else start + np.pi * .15, base + (.25 if dx == 0 else .12) * size, .21 * size + .04, parts)
    return out


def clouds():
    out = []
    for x, y, size, base, hand in ((4.75, .95, .95, 1.25, 1), (15.0, 1.15, .72, .45, -1), (23.75, .95, .95, 1.25, 1), (36.5, 1.15, .72, .45, 1), (61.75, .95, .95, 1.25, 1)):
        out += cloud(x - ALONG / 2, y, size, base, hand)
    return out


def silk():
    s = Relief(0, -HALF, ALONG, HALF)
    x, y = s.x, s.y
    pull = np.clip(1 - np.abs(x - 47.5) / 13, 0, 1)
    hem = np.abs(y) > HALF - .5
    # Threads that shimmer, and folds that run together where the cloth is tied.
    weave = (np.floor(x * 4) + 2 * np.floor(y * 4)) % 8 == 0
    v = .28 + .22 * np.sin(y * (3.4 + 1.6 * pull)) * pull + .2 * weave * (pull == 0)
    color = np.where(hem[..., None], rgb(0x1A3478)[0], rgb(*SILK)[np.clip((v * 5).astype(int), 0, 4)])
    line = np.abs(np.abs(y) - HALF + .375) < .13
    s.put(np.ones_like(hem), np.where(hem, .75, .5), np.where(line[..., None], rgb(0x2E63D0)[0], color), .35 * line)
    return s


def knot():
    """Two sides that are drawn together, a band across them, and folds that run into it. Seen from behind, x = 0 is the middle."""
    six = (-1, -.8, -.45, 0, .45, .8, 1)
    out = []
    for hand in (-1, 1):
        out += tube([(hand * .3, 0, 1.0), (hand * 1.5, -.05, 1.60), (hand * 2.8, .05, 1.55), (hand * 4.1, .1, .90), (hand * 5.2, .1, .05)], SILK, -.1, .80, .20, .50, 0,
                    lambda t, v: .20 * (np.sin(v * 8) > .55), 6, six)
        for y0, y1, r in ((-.9, -1.55, .30), (.1, .2, .34), (1.0, 1.6, .30)):
            out += tube([(hand * 3.6, y0, r), (hand * 5.6, y1 * .92, r * .9), (hand * 9.5, y1, .04)], SILK, .45, .7, .34, .50, 0, None, 4, (-1, 0, 1))
    return out + tube([(-.15, -2.35, .95), (.1, -1.1, 1.18), (.1, 1.1, 1.18), (-.15, 2.35, .95)], (*SILK[1:], 0x2B4F9E), .75, .95, .16, .52, 0,
                      lambda t, v: .22 * (np.sin(v * 7 + .5) > .7), 5, six)


def end(hand):
    """Gathered at the knot, then wide with soft folds, and cut to a slanted point. The silk gets blue toward its end."""
    long, slant, across, down = (17, 3.6, 7, 13) if hand > 0 else (14.5, 3.2, 7, 11)

    def spot(u, t, over):
        """u from -1 to 1 across the cloth, t from 0 to 1 down it."""
        wide = np.interp(t, (0, .15, .5, 1), (.70, 1.25, 1.75, 1.95))
        deep = .55 * (1 - t) ** 1.5 * np.cos(u * 6.3) + .30 * np.sin(u * 3.4 + hand * .9 + t * 3) * (.4 + .6 * t)
        return np.array([u * wide, t * long - slant * (.5 + .5 * hand * u) * max(0, (t - .55) / .45) ** 1.4, -deep - over])

    out = []
    deep = rgb(0x0B1533, 0x0D2257, 0x113382, 0x1546B0, 0x2B6BE0)
    for over in (.0, .28):
        for i in range(across):
            for j in range(down):
                n, m = 2, 5
                u, t = np.meshgrid(((i + (np.arange(n) + .5) / n) / across) * 2 - 1, (j + (np.arange(m) + .5) / m) / down)
                fold = np.cos(u * 6.3 + 1.2) * (1 - t) ** 1.5 + .8 * np.cos(u * 3.4 + hand * .9 + t * 3) * (.4 + .6 * t)
                a, b = i * n + np.arange(n), j * m + np.arange(m)[:, None]
                step = np.floor(np.clip((t - .42) / .58, 0, .99) * 5 + .5 * ((a + b) % 2)).astype(int)
                color = rgb(*SILK)[np.clip(((.30 + .24 * fold) * 5).astype(int), 0, 4)]
                color = np.where((step > 0)[..., None], np.clip(deep[np.clip(step - 1, 0, 4)] * (1 + .30 * fold)[..., None], 0, 1), color)
                hem = (a == 0) | (a == across * n - 1) | (b == down * m - 1)
                hem = np.broadcast_to(hem, t.shape)
                # Two fine lines of light above the point.
                line = np.broadcast_to((b == down * m - 5) | (b == down * m - 7), t.shape) & ~hem
                color = np.where(hem[..., None], rgb(0x2E63D0)[0], np.where(line[..., None], rgb(0x86D2FF)[0], color))
                corners = ((i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1))
                at = np.array([spot(p / across * 2 - 1, q / down, over) for p, q in corners])
                out.append(outward(at, [color, color * (.30 * hem + .45 * line)[..., None], np.ones(t.shape, bool)], [(over, *k) for k in corners], (0, 0, -1 if over else 1)))
    return out


def shifted(part, dx):
    return [(at + (dx, 0, 0), look, keys) for at, look, keys in part]


if __name__ == "__main__":
    shiny = (.35, .5)
    write("dragon-body", body(), polish=shiny)
    write("dragon-flame", flame())
    write("dragon-head", head(), horns(), polish=shiny)
    write("dragon-jaw", jaw(), polish=shiny)
    write("dragon-mane", mane())
    write("dragon-whisker", whisker())
    write("dragon-leg", leg())
    write("dragon-pearl", pearl())
    # The middle of the flat band is at x = 0, as the file has no room for places further than 68 from there.
    cloth = silk().solid(0)
    cloth.low[0] -= ALONG / 2
    write("dragon-clouds", clouds(), polish=(.2, .6))
    write("band-dragon", cloth, shifted(knot(), 47.5 - ALONG / 2), back=True, cut=19, polish=(.18, .5))
    for hand, side in ((1, "left"), (-1, "right")):
        write(f"band-dragon-{side}", end(hand), polish=(.18, .5))
