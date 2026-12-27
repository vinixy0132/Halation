"""The hands in gloves around the knives, the empty one next to them, and the bare arm they sit on.

    blender -b --factory-startup -P hands.py -- FOLDER [name]... : a knife, free or arm. All of them without a name.

A hand is a formula for how far every point is from its surface. The fingers close around the real handle, which is
measured from the finished knife. Hand space: x to the knuckles, y to the thumb, z out of the back. A right hand.
"""
import bpy, gzip, os, struct, sys, time
import numpy as np
import openvdb
here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, here)
sys.dont_write_bytecode = True
import bake
KNIVES = os.path.join(here, "../../core/src/main/resources/vista/knives")
V = lambda *a: np.array(a, 'f')
unit = lambda v: np.asarray(v, 'f') / np.linalg.norm(v)
# What it is made of, the numbers the mod reads: 1 the coloured leather, 2 the knitted back, 3 the light palm, 4 the band
# around the wrist, 5 thread, 6 holes, 7 skin.
COLOR, KNIT, LIGHT, TRIM, STITCH, DARK, SKIN = 1, 2, 3, 4, 5, 6, 7


def smin(a, b, k):
    h = np.clip(.5 + .5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def step(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def bump(x, w):
    return np.clip(1 - (x / w) ** 2, 0, 1) ** 2


def cone(p, a, b, ra, rb, flat=1.0, side=None):
    """A rounded cone, flat squeezes it along side. Also gives how far along each point is, not cut off at the ends."""
    d = b - a
    f = ((p - a) @ d) / (d @ d)
    t = np.clip(f, 0, 1)
    q = p - a - t[..., None] * d
    if side is not None:
        s = side / np.linalg.norm(side)
        q = q + (q @ s)[..., None] * s * (1 / flat - 1)
    return np.sqrt((q * q).sum(-1)) - (ra + (rb - ra) * t), f


def oval(s, v, s0, s1, w, r):
    """How far inside (below 0) a rounded field from s0 to s1 and w to both sides."""
    x = np.abs(s - (s0 + s1) / 2) - (s1 - s0) / 2 + r
    y = np.abs(v) - w + r
    return np.hypot(np.maximum(x, 0), np.maximum(y, 0)) + np.minimum(np.maximum(x, y), 0) - r


def polygon(x, y, pts):
    """Distance to the outline, below 0 inside."""
    d, inside = np.full(x.shape, 1e9, 'f'), np.zeros(x.shape, bool)
    for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
        ex, ey = bx - ax, by - ay
        t = np.clip(((x - ax) * ex + (y - ay) * ey) / (ex * ex + ey * ey), 0, 1)
        d = np.minimum(d, np.hypot(x - ax - t * ex, y - ay - t * ey))
        inside ^= ((ay > y) != (by > y)) & (x < (bx - ax) * (y - ay) / ((by - ay) or 1e-9) + ax)
    return np.where(inside, -d, d)


def noise(p, seed=0):
    """Soft waves without a pattern, about -1 to 1."""
    out = 0
    r = np.random.default_rng(seed)
    for k in range(7):
        w = r.normal(size=3)
        w *= (.75 + .11 * k) / np.linalg.norm(w)
        out = out + np.sin(p @ w.astype('f') + r.uniform(0, 7))
    return out / 2.6


def creases(p, way, wide, seed):
    """Folds that lie across a direction, thin on top and wide below."""
    way = way / np.linalg.norm(way)
    along = p @ way
    x = along / wide + .9 * noise(p * .16, seed)
    return (1 - np.abs(np.sin(x))) ** 1.6 - .36


class Relief:
    def __init__(self, n, stuff):
        self.up = np.zeros(n, 'f')
        self.kind = np.full(n, stuff, np.int8)

    def panel(self, q, where, stuff, high=.4, seam=.35):
        """Inside q < 0 lies another piece, sunk in at a seam."""
        q = np.where(where, q, 9)
        self.up += high * step(.0, -.5, q) - seam * bump(q, .55)
        self.kind[q < 0] = stuff

    def thread(self, d, along, where, wide=.26, pitch=1.9):
        """A row of stitches where d is 0."""
        on = where & (np.abs(d) < wide * 2.2)
        dash = step(-.8, -.5, np.sin(along * 2 * np.pi / pitch))
        self.up += np.where(on, bump(d, wide * 2.2) * (.3 * dash - .1), 0)
        self.kind[on & (np.abs(d) < wide) & (dash > .4)] = STITCH


class Hand:
    SIZE = (1.0, 1.05, .99, .86)

    def __init__(self, fingers, thumb, wrist, elbow=None, nail=None):
        self.fingers = [[V(*p) for p in f] for f in fingers]
        self.thumb = [V(*p) for p in thumb]
        self.wrist = V(*wrist)
        mid = (self.fingers[1][0] * .6 + self.fingers[2][0] * .4)
        self.A = unit(mid - self.wrist)
        side = self.fingers[0][0] - self.fingers[3][0]
        self.L = unit(side - (side @ self.A) * self.A)
        self.B = np.cross(self.A, self.L)
        self.long = float(np.linalg.norm(mid - self.wrist))
        self.r = [np.array([5.45, 4.85, 4.3, 3.75]) * s for s in self.SIZE]
        # Out of the back of the thumb.
        self.nail = self.B * .75 + self.L * .55 - self.A * .15 if nail is None else V(*nail)
        # The cuff points to the elbow, which can lie to the side of a straight arm.
        x = -self.A if elbow is None else unit(V(*elbow))
        z = unit(self.B - (self.B @ x) * x)
        self.cuff_at = np.array([x, unit(self.L - (self.L @ x) * x - (self.L @ z) * z), z])

    def frame(self):
        return np.array([self.A, self.L, self.B])

    # ---- one finger

    def finger(self, p, i):
        j, r = self.fingers[i], self.r[i]
        lens = [np.linalg.norm(j[k + 1] - j[k]) for k in range(3)]
        start = np.cumsum([0] + lens)
        d, best = None, np.full(len(p), 1e9, 'f')
        s, o, v = (np.zeros(len(p), 'f') for _ in range(3))
        plane = np.cross(j[1] - j[0], j[2] - j[1]) + np.cross(j[2] - j[1], j[3] - j[2])
        # To the side the thumb is on; the back of the finger is on the outside of its bends.
        side = unit(plane) if np.linalg.norm(plane) > 1e-3 else self.L
        side = side if side @ self.L > 0 else -side
        for k in range(3):
            c, f = cone(p, j[k], j[k + 1], r[k], r[k + 1])
            d = c if d is None else smin(d, c, 1.3)
            along = unit(j[k + 1] - j[k])
            out = np.cross(along, side)
            q = p - j[k] - np.clip(f, 0, 1)[:, None] * (j[k + 1] - j[k])
            near = c < best
            s = np.where(near, start[k] + np.clip(f, 0 if k else -9, 1 if k < 2 else 9) * lens[k], s)
            o, v = np.where(near, q @ out, o), np.where(near, q @ side, v)
            best = np.where(near, c, best)
        for k, much in ((1, .07), (2, .04)):
            d = smin(d, np.sqrt(((p - j[k]) ** 2).sum(-1)) - r[k] * (1 + much), 1.2)
        turn = np.arctan2(v, o)
        w = np.interp(s, start, r)
        arc = np.abs(turn) * w
        k1, k2, end = start[1], start[2], start[3]
        R = Relief(len(p), COLOR if i == 0 else KNIT)
        if i:
            # Leather on top of the finger, knitted sides that stretch.
            R.panel(oval(s, turn * w, k1 - 11, end + 2.0, 4.6 * self.SIZE[i], 2.2), o > -1, COLOR, .42)
        # The side that touches things, down into the palm: an open hand shows where the finger begins.
        R.panel(np.maximum(1.98 - np.abs(turn), (-6 - s) * .2) * w, s > -8, LIGHT, .25)
        grip = (R.kind == LIGHT) & (np.abs(turn) > 2.25)
        R.up += np.where(grip, -.16 * step(.45, .85, np.sin(s * 2.6) * np.sin(turn * w * 2.6)), 0)
        # Folds over the joints.
        for mid, half, n in ((k1, 3.6, 4), (k2, 2.4, 3)):
            x = (s - mid) / half
            fold = np.abs(np.sin(x * n * np.pi / 2)) ** .8
            R.up += np.where((np.abs(x) < 1) & (np.abs(turn) < 1.5), .30 - .52 * fold, 0) * step(1, .75, np.abs(x)) * step(1.5, 1.1, np.abs(turn)) * .8
        # A seam around the tip.
        x = s - (k2 + 3.4)
        R.up -= .26 * bump(x, .45) * (np.abs(turn) < 1.95)
        R.thread(x - 1.0, turn * w, np.abs(turn) < 1.8)
        return d - R.up, R.kind, s - k1 * .5

    def thumb_shape(self, p):
        a, b, c, e = self.thumb
        d1, f1 = cone(p, b, c, 6.1, 5.3)
        along = unit(e - c)
        up = unit(self.nail - (self.nail @ along) * along)
        d2, f2 = cone(p, c, e, 5.35, 4.35, .84, up)
        d = smin(d1, d2, 1.8)
        l1, l2 = np.linalg.norm(c - b), np.linalg.norm(e - c)
        first = d1 < d2
        s = np.where(first, np.minimum(f1, 1) * l1, l1 + np.maximum(f2, 0) * l2)
        axis = np.where(first[:, None], b + np.clip(f1, 0, 1)[:, None] * (c - b), c + np.clip(f2, 0, 1)[:, None] * (e - c))
        q = p - axis
        wide = np.cross(along, up)
        turn = np.arctan2(q @ wide, q @ up)
        R = Relief(len(p), COLOR)
        R.panel((1.75 - np.abs(turn)) * 5, s > 1, LIGHT, .25)
        R.up += np.where((R.kind == LIGHT) & (np.abs(turn) > 2), -.16 * step(.45, .85, np.sin(s * 2.6) * np.sin(turn * 12.5)), 0)
        x = (s - l1) / 3.4
        R.up += np.where((np.abs(x) < 1) & (np.abs(turn) < 1.3), .26 - .46 * np.abs(np.sin(x * 2 * np.pi)) ** .8, 0) * step(1, .75, np.abs(x)) * step(1.4, 1.0, np.abs(turn)) * .8
        R.up -= .26 * bump(s - l1 - 4.4, .45) * (np.abs(turn) < 1.7)
        R.thread(s - l1 - 5.4, turn * 5, np.abs(turn) < 1.6)
        # Below the joint it is part of the palm, however far to the side.
        below = np.where(first, (p - b) @ unit(c - b), l1)
        return d - R.up, R.kind, below - 3

    def palm(self, p):
        W, A, L, B, G = self.wrist, self.A, self.L, self.B, self.long
        out = None
        for i, j in enumerate(self.fingers):
            c, _ = cone(p, j[0], W + A * 4 + L * (1.5 - i) * 4.6 + B * .8, self.r[i][0] * 1.10, 6.6)
            out = c if out is None else smin(out, c, 4.5)
        a, b, *_ = self.thumb
        c, _ = cone(p, a, b, 8.4, 6.6)
        out = smin(out, c, 5)
        c, _ = cone(p, W + A * 7 - L * 6.5 - B * 3.5, self.fingers[3][0] - A * 9 - B * 5, 7.4, 6.2)
        out = smin(out, c, 5)
        c, _ = cone(p, W + A * 8 - B * 3.5, self.fingers[1][0] - A * 9 - B * 5, 7.6, 6.0)
        out = smin(out, c, 5)
        # The skin between the thumb and the first finger.
        c, _ = cone(p, b * .55 + self.fingers[0][0] * .45 - A * 3, a * .4 + self.fingers[0][0] * .6 - A * 6, 3.6, 5.4)
        out = smin(out, c, 6)
        q = p - W
        x, y, z = q @ A, q @ L, q @ B
        xn = x / G
        edge = np.interp(xn, [0, .35, 1], [10.5, 14.5, 19.5])
        yn = y / edge
        S = lambda pts: polygon(xn * G, yn * 16, [(u * G, w * 16) for u, w in pts])
        R = Relief(len(p), COLOR)
        back = z > -1.5
        # The back is knitted and dark, with seams that run to the knuckles.
        knit = S([(-.4, .62), (.10, .46), (.34, .20), (.62, .16), (.86, .34), (1.16, .30), (1.2, -1.6), (-.4, -1.6)]) - .3
        R.panel(np.maximum(knit, (-1.2 - z) * .8), z > -4, KNIT, -.12, .3)
        on = (knit < -1.1) & back
        R.up += np.where((knit < -.4) & back, .075 * np.sin(yn * 16 * 4.4), 0)
        for lane in (.02, -.34, -.70):
            u = yn * 16 - (lane + .10 * (1 - xn)) * 16
            R.up += np.where(on & (xn > .22), .42 * bump(u, .8), 0)
            R.thread(np.abs(u) - 1.15, x, on & (xn > .22))
        for at in (.10, .19):
            u = (xn - at) * G + .8 * (yn + .3) ** 2
            R.up += np.where(on, .3 * bump(u, .7), 0)
            R.thread(np.abs(u) - .95, y, on)
        # A light inlay where the back meets the side.
        lay = S([(.24, .40), (.40, .235), (.62, .20), (.78, .33), (.60, .42), (.42, .52)]) - .5
        R.panel(lay, back, LIGHT, .35, .3)
        # Stitches next to the edge of the leather.
        R.thread(knit - 1.0, x * .8 + y, back & (R.kind == COLOR))
        # The coloured side is sewn from three pieces. Their seams run from the cuff to the thumb and to the first finger.
        flank = np.arctan2(z + 1.5, y)
        for at, bend in ((.62, .22), (-.42, -.10)):
            u = (flank - at - bend * np.sin(xn * 2.6)) * 11
            here = (y > 4) & (xn > -.2) & (xn < 1.1)
            R.up += np.where(here, .34 * bump(u + .9, 1.6) - .5 * bump(u, .5), 0)
            R.thread(u - 1.25, x, here & (R.kind == COLOR), .2)
        # The palm.
        low = np.interp(yn, [-1.2, -.5, .5, 1.3], [-3.4, -5.2, -7.2, -9.5])
        R.panel(z - low, xn < 1.7, LIGHT, .3)
        # Small holes let air in at the heel of the thumb.
        row = np.sin(x * 1.75) * np.sin((y - z) * 1.25)
        inside = (R.kind == LIGHT) & (z < low - 1.2) & (y > -2) & (xn < .75)
        hole = inside & (row > .72)
        R.up += np.where(inside, -.5 * step(.55, .85, row), 0)
        R.kind[hole] = DARK
        # A halo on the side of the thumb.
        c0 = W + A * G * .30 + L * 10.5 + B * 1.0
        n = unit(L * .80 + B * .55 - A * .10)
        e1 = unit(A - (A @ n) * n)
        e2 = np.cross(n, e1)
        h = p - c0
        hx, hy = h @ e1, h @ e2
        ring = np.abs(np.hypot(hx / 1.55, hy) - 2.35) - .42
        near = (h @ n) > -5
        R.panel(ring, near & (R.kind == COLOR), TRIM, .38, .12)
        # Cloth bunches up around the root of the thumb.
        web = np.sqrt(((p - (b + self.fingers[0][0]) / 2) ** 2).sum(-1))
        R.up += np.where(R.kind == COLOR, creases(p, A * .7 + L * .5, 1.7, 4) * .22 * step(15, 5, web), 0)
        return out - R.up, R.kind

    def cuff(self, p):
        """The end of the glove: the dark back goes on, then an elastic band. Below it the arm comes out."""
        x, y, z = ((p - self.wrist) @ self.cuff_at.T).T
        turn = np.arctan2(y, z)
        wide, flat = np.interp(x, [-2, 5, 15], [11.4, 11.9, 13.4]), np.interp(x, [-2, 5, 15], [9.0, 9.5, 10.9])
        far, size = np.hypot(y / wide, z / flat), np.sqrt(wide * flat)
        R = Relief(len(p), COLOR)
        edge = .60 - .035 * x
        R.panel(np.where(turn > -1.9, np.maximum((turn - edge) * size, (-1.9 - turn) * size), 9), x < 9.6, KNIT, -.12, .3)
        on = R.kind == KNIT
        R.up += np.where(on, .075 * np.sin(turn * size * 4.4), 0)
        for lane in (.02, -.42, -.86):
            u = (turn - lane) * size
            R.up += np.where(on, .42 * bump(u, .8), 0)
            R.thread(np.abs(u) - 1.15, x, on)
        R.thread((turn - edge) * size - 1.0, x, (R.kind == COLOR) & (x < 9))
        R.up += np.where(x < 9, creases(p * V(1, .5, .5), V(1, .3, .1), 2.3, 6) * .30, 0) * step(9, 6, x)
        band = np.abs(x - 11.4) - 1.8
        R.panel(band, x > -99, TRIM, .75, .4)
        R.up += np.where(band < -.2, .10 * np.sin(turn * 60), 0)
        d = np.maximum((far - 1) * size - R.up, x - 13.2)
        hole = (far - 1) * size + 1.2
        return np.maximum(np.maximum(d, -3 - x), -np.maximum(hole, 7 - x)), R.kind

    def distance(self, p, kinds=False):
        """The whole hand."""
        p = p.astype('f')
        return self.joined(p, [self.finger(p, i)[:2] for i in range(4)], self.thumb_shape(p)[:2], kinds)

    def body(self, p, kinds=False):
        """The palm with the cuff and the first bit of each finger, up to the skin between them."""
        p = p.astype('f')
        cut = lambda d, k, s: (np.maximum(d, s), k)
        return self.joined(p, [cut(*self.finger(p, i)) for i in range(4)], cut(*self.thumb_shape(p)), kinds)

    def loose(self, p, i, kinds=False):
        """A finger alone, 4 being the thumb. It begins inside the bit that belongs to the palm, a little thinner there."""
        d, k, s = self.finger(p.astype('f'), i) if i < 4 else self.thumb_shape(p.astype('f'))
        d = np.maximum(d + .35 * step(.6, -.6, s), -3 - s)
        return (d, k) if kinds else d

    def pieces(self):
        """What moves on its own, each closed all around."""
        return [Piece(self.body, self.box)] + [
            Piece(lambda p, kinds=False, i=i: self.loose(p, i, kinds), self.box) for i in range(5)]

    def joined(self, p, parts, thumb, kinds):
        out, kind = parts[0]
        near = out
        for d, k in parts[1:]:
            kind = np.where(d < near, k, kind)
            near = np.minimum(near, d)
            out = smin(out, d, .6)
        for (d, k), soft in ((self.palm(p), 2.4), (thumb, 1.8)):
            kind = np.where(d < near, k, kind)
            near = np.minimum(near, d)
            out = smin(out, d, soft)
        d, k = self.cuff(p)
        kind = np.where(d < near, k, kind)
        # Melts into the hand, but the band stays sharp.
        x = (p - self.wrist) @ self.cuff_at[0]
        out = np.where(x < 8, smin(out, d, 5), np.minimum(out, d))
        # Nothing of the hand reaches into the opening.
        q = (p - self.wrist) @ self.cuff_at.T
        out = np.where(x > 7, d, out)
        return (out, kind) if kinds else out

    def box(self):
        every = np.array([q for f in self.fingers for q in f] + self.thumb + [self.wrist, self.wrist + self.cuff_at[0] * 13])
        return every.min(0) - 14, every.max(0) + 14


class Piece:
    def __init__(self, distance, box):
        self.distance, self.box = distance, box


class Arm:
    """The bare arm. The wrist is at 0, x runs to the elbow, y away from
    the thumb, z out of the back of the hand."""
    LONG = 235

    def distance(self, p, kinds=False):
        p = p.astype('f')
        x, y, z = p.T
        turn = np.arctan2(-y, z)
        # Wider and rounder to the elbow, with the muscle on the side of the thumb.
        at = np.linspace(0, 235, 48)
        soft = lambda v: np.interp(x, at, np.convolve(np.pad(np.interp(at, [0, 14, 40, 75, 110, 150, 235], v), 3, 'edge'), np.ones(7) / 7, 'valid'))
        w, t = soft([10.0, 10.6, 13.2, 18.0, 20.6, 21.0, 21.5]), soft([7.6, 8.2, 10.8, 15.8, 18.6, 19.6, 20.5])
        r = np.hypot(y / w, z / t)
        much = step(24, 95, x)
        swell = 1.5 * much * np.maximum(0, np.cos(turn - 1.0)) ** 2 - .9 * much * bump(turn - .15, .5) + .7 * much * bump(turn + .6, .7)
        # Two cords on the inside of the wrist, and the bone on the outside.
        cords = .30 * step(60, 22, x) * bump(np.abs(np.abs(turn) - np.pi) - .20, .14)
        bone = .8 * bump(np.hypot(x - 19, (turn + .75) * 10), 6)
        d = (r - 1) * np.sqrt(w * t) - swell - cords - bone - .18 * noise(p * .07, 3)
        d = np.maximum(d, np.abs(x - 6 - self.LONG / 2) - self.LONG / 2)
        return (d, np.full(len(p), SKIN, np.int8)) if kinds else d

    def pieces(self):
        return [self]

    def box(self):
        return np.array([-1., -25, -25]), np.array([self.LONG + 9., 25, 25])


def bent(roots, sizes, curls, splay, tilt=(0, 0, 0, 0)):
    """Fingers from their knuckles, how far each joint is bent and how far they spread, all in degrees."""
    out = []
    for m, lens, c, s in zip(roots, sizes, curls, splay):
        s = np.radians(s)
        d = V(np.cos(s), np.sin(s), 0)
        at, angle, pts = V(*m), 0, [V(*m)]
        for much, long in zip(c, lens):
            angle += np.radians(much)
            at = at + long * (np.cos(angle) * d - np.sin(angle) * V(0, 0, 1))
            pts.append(at)
        out.append(pts)
    return out


LENGTHS = [(20, 12.5, 7.5), (22, 14, 8), (20.5, 13.2, 8), (16, 9.8, 6.8)]


def relaxed(elbow=None):
    """An empty hand, held loosely."""
    roots = [(38, 13.2, 2.6), (40, 4.2, 3.8), (37.5, -4.8, 3.0), (33.5, -13, .9)]
    f = bent(roots, LENGTHS, [(16, 22, 16), (24, 30, 20), (31, 36, 24), (38, 38, 26)], [3, 1, -2, -6])
    return Hand(f, [(7, 9.5, -4.5), (19.5, 21, -9.5), (33.5, 27.5, -13), (43.5, 29.0, -15)], (0, 0, 0), elbow)


def karambit(elbow=None):
    """Around a karambit held with its blade down, the first finger in the ring. The handle runs along y through 0."""
    top, t = 0.0, 5.0
    f = []
    for i, (w, at) in enumerate(((8.4, 3.4), (7.6, 2.6), (7.6, .4), (7.8, -2.0))):
        s = Hand.SIZE[i]
        r = 4.75 * s
        u = top - i * 9.6 + (.6 if i == 3 else 0)
        f.append([(at - 9.5 - abs(1 - i) * .8, u + (1.5 - i) * .5, t + 7.6), (at + w + r * .75, u, t + r * .55), (at + w + r * .60, u, -t - r * .55), (at - 2 - i * .4, u, -t - r * .85)])
    return Hand(f, [(-33, 1.5, -1.5), (-17.5, 11.5, -5.5), (-4.5, 10.5, -13.5), (7.0, 6.0, -16.0)], (-46, -16.5, 5.5), elbow)


# ---- Around the handles

# Where the first finger lies, for each knife.
TOP = {"butterfly": -20, "bayonet": -22, "flip": -20, "hunting": -21, "kunai": -14}
# From the wrist to the elbow when the knife is held still, on the knife. KnifeHand.java has the same numbers.
AIM = {"butterfly": (.519, -.855, .008), "karambit": (.792, .508, -.338), "bayonet": (.381, -.923, .054),
       "flip": (.440, -.896, -.063), "hunting": (.413, -.898, .156), "kunai": (.336, -.940, -.055),
       "daggers": (.139, -.969, -.205), "free": (-.991, -.011, .136)}


def handle(knife):
    """The corners of a finished handle."""
    with gzip.open(os.path.join(KNIVES, knife + "-handle.gz")) as f:
        raw = f.read()
    n = struct.unpack(">5H", raw[:10])[2]
    p = np.frombuffer(raw, ">i2", n * 5, 10).reshape(5, n)[:3].T / 240
    # The butterfly knife has two, on both sides of the middle.
    return np.concatenate([p + (5.4, 0, 0), p * (-1, 1, -1) - (5.4, 0, 0)]) if knife == "butterfly" else p


PITCH = 8.9


def fist(w, t, top, elbow, gap=0.0, across=False):
    """A hand that holds a bar. w and t are its half width and thickness at each finger, top where the first finger is."""
    lean = 0 if across else .30
    fingers = []
    for i, s in enumerate(Hand.SIZE):
        u = top - i * PITCH + (.5 if i == 3 else 0) + (gap / 2 if i < 2 else -gap / 2)
        r, wi, ti = 4.75 * s, w[i], t[i]
        root = u + (-gap * .3 if i < 2 else gap * .3)
        tip = -wi * .15 - (.4, 1.5, .9, -.8)[i]
        fingers.append([(-7.0 - abs(1 - i) * .7, root - lean * 7, ti + 6.4), (wi + r * .80, u + lean * (wi + r), ti + r * .34),
                        (wi + r * .66, u + lean * (wi + r), -ti - r * .50), (tip, u + lean * tip, -ti - r * .72)])
    w0, t0 = w[0], t[0]
    if across:
        # A push dagger: the thumb lies over the first two fingers.
        thumb = [(-27, top - 18, t0 - 1), (-13.5, top - 3, -t0 - 6.5), (-3, top + 1.0, -t0 - 13.0), (6.5, top - 5.5, -t0 - 13.0)]
    else:
        thumb = [(-25.0, top - 23, t0 + 1.5), (-w0 - 9.6, top - 4.5, -t0 + 1.0), (-w0 - 2.0, top + 7.0, -t0 - 4.4), (w0 * .55, top + 10.2, -t0 - 3.4)]
    return Hand(fingers, thumb, (-33, top - 38.5, t[1] + 1.5) if not across else (-40, top - 17, t[1] + 1.5), elbow,
                (0, 0, -1) if across else (-.35, .35, -1))


def grip(name):
    """A hand, its axes on the knife, and what lies at 0 there."""
    if name == "free":
        h = relaxed()
        h = relaxed(V(*AIM[name]) @ h.frame())
        return h, h.frame().astype(float), h.wrist.astype(float)
    if name == "karambit":
        # The blade comes out below the hand. The ring lies around the first finger.
        c, s = np.cos(np.radians(13)), np.sin(np.radians(13))
        axes = (np.array([[c, s, 0], [-s, c, 0], [0, 0, 1]]) @ np.diag([-1., -1, 1])).T
        origin = np.array([15.2, 0, 0]) - axes.T @ np.array([5.4, -58, 0])
        return karambit(V(*AIM[name]) @ axes), axes, origin
    if name == "daggers":
        # They lie across the fist, 20 below their blade.
        axes, origin = np.array([(0, -1, 0), (1, 0, 0), (0, 0, 1.)]), np.array([20.0, 0, 0])
        return fist([5.0] * 4, [4.8] * 4, 13.5, V(*AIM[name]) @ axes, 6.0, True), axes, origin
    p, top = handle(name), TOP[name]
    near = [p[np.abs(p[:, 1] - top + i * PITCH) < 4] for i in range(4)]
    axes = np.diag([-1., 1, -1])
    return fist([-s[:, 0].min() for s in near], [s[:, 2].max() for s in near], top, V(*AIM[name]) @ axes), axes, np.zeros(3)


def surface(f, step):
    """The surface as points and faces. The fine grid is only worked out near it."""
    lo, hi = f.box()
    n = np.ceil((hi - lo) / step / 8).astype(int)
    c = lo + (np.stack(np.meshgrid(*[np.arange(k) for k in n], indexing='ij'), -1).reshape(-1, 3) * 8 + 3.5) * step
    near = np.concatenate([f.distance(x) for x in np.array_split(c, 8)])
    keep = np.abs(near) < 8 * step * .87 + 1.6
    out = np.where(near < 0, -9, 9).astype('f').reshape(n)
    for axis in range(3):
        out = np.repeat(out, 8, axis)
    cell = np.stack(np.meshgrid(*[np.arange(8)] * 3, indexing='ij'), -1).reshape(-1, 3)
    at = np.argwhere(keep.reshape(n)) * 8
    for part in np.array_split(at, max(1, len(at) // 900)):
        i = (part[:, None] + cell[None]).reshape(-1, 3)
        out[i[:, 0], i[:, 1], i[:, 2]] = f.distance(lo + i * step)
    g = openvdb.FloatGrid()
    g.copyFromArray(out)
    p, tris, quads = g.convertToPolygons(0, 0)
    return p * step + lo, [list(map(int, q)) for q in quads] + [list(map(int, q)) for q in tris]


# How strongly each stuff throws back the world: leather, knit, palm, band, thread, holes, skin.
MIRROR = (0, .10, .01, .06, .03, .03, 0, .02)
WEAR = (0, .20, .08, .10, .10, .10, 0, .0)
# Four directions that together say which way a surface faces.
AROUND = np.array([(1, 1, 1), (1, -1, -1), (-1, 1, -1), (-1, -1, 1)], 'f') * .11


def owners(P, faces, hand, pieces):
    """Which piece each point of the light model belongs to."""
    head = np.arange(len(P))
    for _ in range(len(P)):
        before = head.copy()
        for v, _ in faces:
            head[list(v)] = head[list(v)].min()
        head = head[head]
        if (head == before).all():
            break
    out = np.zeros(len(P), int)
    for h in np.unique(head):
        here = head == h
        out[here] = np.argmin([np.abs(piece.distance(hand(P[here]))).mean() for piece in pieces])
    return out


def paint(name, f, folder, axes, origin=0.0, bar=None, sharp=6.5, quads=2100, size=1):
    """Makes the light model and paints it straight from the formula. axes turns hand space into the space of the knife,
    origin is what lies at 0 there, and bar is the handle, which throws a shadow too. size: how large it is in the file."""
    start = time.time()
    # The knife's x is Blender's x, its y Blender's z and its z the way to the front.
    axes = np.array([axes[0], [-x for x in axes[2]], axes[1]], float)
    to = lambda p: np.asarray(p) @ axes.T
    fro = lambda p: np.asarray(p) @ axes
    pieces, local, faces = f.pieces(), [], []
    for piece in pieces:
        p, new = surface(piece, .3)
        faces += [[k + sum(map(len, local)) for k in face] for face in new]
        local.append(p)
    local = np.concatenate(local)
    me = bpy.data.meshes.new(name)
    me.from_pydata(to(local - origin).tolist(), [], faces)
    high = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(high)
    points, faces, normals = bake.light_model(high, quads, 0, 0, 62)
    P = np.array(points)
    piece_of = owners(P, faces, lambda p: fro(p) + origin, pieces)
    full = f.distance if bar is None else lambda q: np.minimum(f.distance(q), bar(q))
    far = lambda a, b: np.linalg.norm(P[a] - P[b])

    # What only the handle can see needs less detail.
    middle = np.array([P[list(dict.fromkeys(v))].mean(0) for v, _ in faces])
    out = np.array([np.cross(P[v[2]] - P[v[0]], P[v[3]] - P[v[1]]) for v, _ in faces])
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=1, keepdims=True))
    room = full(fro(middle + out * 2.6) + origin) / 2.6
    sizes = []
    for (v, _), free, m in zip(faces, room, middle):
        s = (1.5 if len(pieces) == 1 else 3.2) if free < .12 else sharp
        half = v[2] == v[3]
        w = max(far(v[0], v[1]), 0 if half else far(v[3], v[2]))
        h = max(far(v[1], v[2]), 0 if half else far(v[0], v[3]))
        sizes.append(tuple(min(250, max(1, int(np.ceil(x * s)))) for x in (w, h)))
    at, wide, tall = bake.pack(sizes)
    n = 2
    where = np.full((tall * n, wide * n, 3), np.nan, 'f')
    whose = np.zeros((tall * n, wide * n), np.int8)
    for (v, _), (w, h), (x, y) in zip(faces, sizes, at):
        b, a = np.mgrid[0:h * n, 0:w * n]
        a, b = ((a + .5) / (w * n))[..., None], ((b + .5) / (h * n))[..., None]
        c = P[list(v)]
        whose[y * n:(y + h) * n, x * n:(x + w) * n] = piece_of[v[0]]
        where[y * n:(y + h) * n, x * n:(x + w) * n] = np.where(
            a >= b, c[0] + a * (c[1] - c[0]) + b * (c[2] - c[1]), c[0] + b * (c[3] - c[0]) + a * (c[2] - c[3]))
    used = ~np.isnan(where[..., 0])
    q = (fro(where[used]) + origin).astype('f')

    # For every spot: the true surface below it, which way that faces, what it is made of and how much light gets there.
    N, K, C, A = (np.zeros((len(q), 3), 'f'), np.zeros(len(q), int), *np.zeros((2, len(q)), 'f'))
    whose = whose[used]
    for own, some in ((pieces[k], some) for k in range(len(pieces))
                      for some in np.array_split(np.flatnonzero(whose == k), max(1, (whose == k).sum() // 60000))):
        part = q[some]
        if not len(part):
            continue
        for last in (False, True):
            ds = [own.distance(part + t) for t in AROUND]
            g = sum(d[:, None] * t for d, t in zip(ds, AROUND)) / (4 * .11 ** 2)
            steep = np.maximum(np.linalg.norm(g, axis=1, keepdims=True), 1e-6)
            g, mean = g / steep, sum(ds) / 4
            if not last:
                part = part - g * np.clip(mean / steep[:, 0], -1.2, 1.2)[:, None]
        d, kind = own.distance(part, True)
        few, up, dark = part[::2], g[::2], 0
        for h, much in ((.5, .55), (1.3, .42), (3.0, .26), (5.5, .12)):
            dark = dark + much * np.clip(1 - full(few + up * h) / h, 0, 1)
        # What touches a finger now may be far from it when that opens, so it is not all black there.
        A[some] = 1 - (np.where(whose[some] > 0, .55, .8) if len(pieces) > 1 else 1) * (1 - np.repeat(np.clip(1 - dark, 0, 1), 2)[:len(part)])
        N[some], K[some], C[some] = g, kind, (mean - d) / .11 ** 2

    def picture(*values):
        p = np.zeros((*used.shape, 3), 'f')
        for i, v in enumerate(values):
            p[used, i] = v
        return p
    knit = 1 + .10 * np.sin(q[:, 0] * 5.1 + q[:, 2] * 3) * np.sin(q[:, 1] * 5.1 - q[:, 2] * 2.2)
    grain = 1 + .05 * noise(q * 2.6, 3)
    level = .5 * np.where(K == KNIT, knit, grain) * (1 + .035 * noise(q * .3, 8))
    passes = {'kind': picture(K / 10, np.choose(K, WEAR)), 'tone': picture(level), 'edge': picture(.505 + np.clip(C, 0, 3) * .045)}
    knife = lambda p: np.column_stack([p[:, 0], p[:, 2], -p[:, 1]])
    blender = lambda p: np.column_stack([p[:, 0], -p[:, 2], p[:, 1]])

    def soft(p):
        p = blender(p / size)
        own = np.concatenate([piece_of[((P[None] - some[:, None]) ** 2).sum(-1).argmin(1)] for some in np.array_split(p, len(p) // 500 + 1)])
        p = (fro(p) + origin).astype('f')
        way = np.zeros((len(p), 3))
        for k, piece in enumerate(pieces):
            way[own == k] = sum(piece.distance(p[own == k] + t * 5)[:, None] * t for t in AROUND)
        return knife(to(way))
    bake.MIRROR, bake.METAL = MIRROR, ()
    bake.steel_picture(name, folder, P * size, faces, normals, sizes, at, wide, tall, picture(*to(N).T), picture(A)[..., 0], passes, .62,
                       lambda p: p[:, :2] * 0, soft)
    bpy.data.objects.remove(high)
    print(f"  {time.time() - start:.0f} s", flush=True)


def make(name, folder):
    if name == "arm":
        # x out of its back, y to the elbow. The numbers in the file end at 136, so it is saved at half its size.
        paint(name, Arm(), folder, [(0, 0, 1), (1, 0, 0), (0, 1, 0)], sharp=3, quads=420, size=.5)
        return
    f, axes, origin = grip(name)
    w, t = (3.6, 3.2) if name == "karambit" else (max(abs(f.fingers[i][1][0]) for i in range(4)) - 5.5, 3.2)
    bar = lambda p: np.hypot(np.maximum(np.abs(p[:, 0]) - w, 0), np.maximum(np.abs(p[:, 2]) - t, 0)) - 1.5
    paint("hand-" + name, f, folder, axes, origin, None if name == "free" else bar)
    # The joints: four fingers from their knuckle to their tip, then the thumb.
    joints = np.array([q for finger in [*f.fingers, f.thumb] for q in finger])
    with open(os.path.join(folder, "joints-" + name + ".txt"), "w", newline="\n") as out:
        out.write(name + " " + " ".join(f"{x:.2f}" for x in ((joints - origin) @ axes.T).ravel()) + "\n")
    print("for KnifeHand.java:", name, "wrist", (axes @ (f.wrist - origin)).round(1).tolist(), "back", (axes @ f.cuff_at[2]).round(3).tolist(),
          "elbow", (axes @ f.cuff_at[0]).round(3).tolist(), flush=True)


if __name__ == "__main__":
    folder, *names = sys.argv[sys.argv.index("--") + 1:]
    for o in list(bpy.data.objects):
        bpy.data.objects.remove(o)
    for name in names or [*TOP, "karambit", "daggers", "free", "arm"]:
        make(name, folder)
