"""The feathers of the angel, seraph, phoenix and void wings. Every barb is its own thin blade with its own colour."""
import math
import numpy as np
import bpy
from kit import *

scene = open_scene("Halation - Plumes")
ANGEL = painted("Angel feather", gloss=.14, wear=.3, dye=1, shade=.40, corner=.7, deep=.74)
FIRE = painted("Fire feather", gloss=.12, wear=.15, dye=1, shade=.45, corner=.9, deep=.6, glows=True)
NIGHT = painted("Night feather", gloss=.4, wear=.3, dye=1, shade=.5, corner=.9, deep=.5, glows=True)
STAR = material("Star", 0xFFFFFF, gloss=0, dye=1, shade=.1, glow=0xE8DCFF, much=1.0)
DOWN = painted("Down", gloss=.05, wear=.2, dye=1, shade=.45, corner=1.0, deep=.65)
GLASS = material("Black glass", 0x4A2A2E, 0x140608, rough=.2, gloss=.8, wear=.8, grain=.4, size=1, corner=.8)
EMBER = material("Ember", 0xFF8A20, rough=.6, gloss=0, dye=1, shade=.15, glow=0xFF7A18, much=.9)
SHELL = material("Night shell", 0x3A2C78, 0x0C0820, metal=.3, rough=.2, gloss=.9, wear=1.0, dye=1, grain=.4, size=.9, corner=.8)
RUNE = material("Night light", 0xA05CF8, rough=.6, gloss=0, dye=1, shade=.15, glow=0x9A55FF, much=.9)


class Feather:
    """Hangs down from the origin: u across (its leading edge at +), y along."""
    steep = 1.25

    def __init__(self, length, lead, trail, seed):
        self.length, self.lead, self.trail, self.seed = length, lead, trail, seed

    def shaft(self, y):
        return -.9 * (y / self.length) ** 2

    def quill(self, t):
        return .60 - .44 * np.clip(t, 0, 1)

    def lift(self, u, y):
        return .055 * u * u + .05 * np.abs(u)

    def split(self, u, y):
        return np.full(np.broadcast(u, y).shape, -9.)

    def plan(self, u, y):
        t = np.clip(y / self.length, 0, 1)
        w = np.where(u > 0, self.half(True, t), self.half(False, t))
        return np.maximum(np.maximum((np.abs(u) - w) * .8, np.maximum(-y, y - self.length)), self.split(u, y))


def barbs(f, close, mat, look, put=None, jag=.10, seed=0, stars=0):
    """The vanes of a feather. close: barbs for each unit of length. put turns (u, y, z) into the wing's own places."""
    rng = np.random.default_rng(f.seed * 17 + seed)
    rows, seg, n = 10, 4, int(f.length * close)
    for side in (1, -1):
        b = np.linspace(-.6, f.length - .25, n) + rng.normal(0, .15 / close, n)
        # A barb ends where the outline does.
        s = np.linspace(0, 9, 180)
        out = f.plan(side * s[None], b[:, None] + f.steep * s[None]) > 0
        out[:, 0] = False
        ends = np.where(out.any(1), s[np.argmax(out, 1)], 9)
        ends = np.maximum(.15, ends * (1 - jag * rng.random(n) ** 2))
        k = np.linspace(0, 1, rows)[None]
        u = side * ends[:, None] * k
        y = b[:, None] + f.steep * np.abs(u)
        tone = rng.random(n)[:, None]
        # Barbs hold together in small bundles, which show as fine steps in the light.
        bundle = np.sin(b * 5.1 + side) * .5 + np.sin(b * 11.7 + 2) * .5
        z = f.lift(u, y) + (.05 * bundle[:, None] + rng.normal(0, .022, (n, 1))) * k
        d = np.array([side, f.steep]) / math.hypot(1, f.steep)
        wide = .5 / close * 1.45 / math.hypot(1, f.steep) * (1 - .55 * k ** 3)
        pts = np.empty((n, rows, seg, 3))
        for j, (a, c) in enumerate(((1, 0), (0, 1), (-1, 0), (0, -1))):
            pts[:, :, j] = np.stack([u + f.shaft(np.clip(y, 0, f.length)) - d[1] * wide * a, y + d[0] * wide * a, z + .10 * c], -1)
        color, glow = look(u, y, y / f.length, np.broadcast_to(tone, u.shape), f.plan(u, y), k * np.ones((n, 1)))
        many = np.repeat(color[:, :, None], seg, 2), None if glow is None else np.repeat(glow[:, :, None], seg, 2)
        p = pts.reshape(-1, 3)
        faces = np.array(grid(rows, seg, wrap_c=True))[None] + (np.arange(n) * rows * seg)[:, None, None]
        paint(mesh("barbs", put(p) if put else p, faces.reshape(-1, 4).tolist(), mat, 180), *many)
    if not put:
        def sheet(x, y, z):
            u = x - f.shaft(np.clip(y, 0, f.length))
            return np.maximum(f.plan(u, y) + .10, np.abs(z - f.lift(u, y)) - .07)
        ob = volume("sheet", sheet, (-10, -.5, -1.6), (7, f.length + .5, 5), .13, mat)
        v = np.empty(len(ob.data.vertices) * 3, 'f')
        ob.data.vertices.foreach_get("co", v)
        v = v.reshape(-1, 3)
        q = -v[:, 2].astype(float)
        u = v[:, 0] - f.shaft(np.clip(q, 0, f.length))
        paint(ob, *look(u, q, np.clip(q / f.length, 0, 1), np.full(len(q), .3), f.plan(u, q), np.clip(np.abs(u) / 4, 0, .9)))
    y = np.linspace(-1.7, f.length - .8, 40)
    r = f.quill(y / f.length)
    line = np.column_stack([f.shaft(np.clip(y, 0, None)), y, f.lift(0, y) + .06 + 0 * y])
    line[:, 2] *= 1
    ob = tube("shaft", put(line) if put else line, r, mat, 10)
    color, glow = look(np.zeros((40, 1)), y[:, None], y[:, None] / f.length, np.full((40, 1), .5), np.full((40, 1), -2.), np.full((40, 1), -1.))
    paint(ob, np.repeat(color, 10, 1), None if glow is None else np.repeat(glow, 10, 1))
    if stars:
        spots = []
        while len(spots) < stars:
            u, q = rng.uniform(-f.trail, f.lead), rng.uniform(.12, .97) * f.length
            if f.plan(np.array(u), np.array(q)) < -.25:
                spots.append((u, q))
        for i, (u, q) in enumerate(spots):
            r = rng.choice([.10, .13, .22], p=[.5, .35, .15])
            at = np.array([[u + f.shaft(q), q, f.lift(u, q)]])
            ball(f"star {i}", (put(at) if put else at)[0], (r, r, .26), STAR, 6, 8)


def outline(f, mat):
    def g(x, y, z):
        u = x - f.shaft(np.clip(y, 0, f.length))
        d = np.maximum(f.plan(u, y) - .05, np.abs(z - f.lift(u, y)) - .26)
        r = f.quill(np.clip(y / f.length, 0, 1)) + .05
        return melt(d, np.maximum(np.hypot(u, z * .8) - r, np.maximum(-y - 1.75, y - f.length + 1.2)), .25)
    return lambda: volume("outline", g, (-10, -2.6, -1.6), (7, f.length + .8, 5), .2, mat)


# ---------------------------------------------------------------- angel
SPLITS = ((.42, .63, .83), (.52, .74, .9), (.36, .7, 2), (.55, .8, 2))


class Angel(Feather):
    def __init__(self, kind):
        self.hand = kind < 2
        self.kind = kind
        super().__init__(36 if self.hand else 29, 1.9 if self.hand else 3, 4.4 if self.hand else 4.6, kind)

    def half(self, front, t):
        grow = smooth(-.02, .2, t) * .85 + .15
        end = np.sqrt(np.maximum(0, 1 - t ** (5 if self.hand else 9)))
        if front:
            return self.lead * (1 - .3 * smooth(.45, .75, t) if self.hand else 1) * grow * end
        return self.trail * (1 - .22 * smooth(.5, .9, t) if self.hand else 1) * grow * end

    def split(self, u, y):
        b = (y - np.abs(u) * self.steep) / self.length
        best = np.full(np.broadcast(u, y).shape, -9.)
        front = u > 0
        deep = np.abs(u) / np.where(front, self.lead, self.trail)
        wide = .55 * np.where(front, smooth(.55, 1.1, deep), smooth(.4, 1.1, deep))
        for at in SPLITS[self.kind]:
            best = np.maximum(best, (wide - np.abs(b - at - np.where(front, .11, 0)) * self.length) * .6)
        return best


def ivory(u, y, t, tone, edge, k, tip=.80, dust=1.0):
    c = ramp(tone + .5 * (cloud(y * .9 - np.abs(u) * 1.1, u * .1, 8) - .5), (0, 0xE8DCCA), (.35, 0xFCF7EE), (.7, 0xFFFFFF))
    c = over(c, 0xD0BCA2, .65 * smooth(.24, 0, t))
    c = over(c, 0xEBDECB, .25 * smooth(.55, .1, np.abs(u) / 2.2))
    gold = smooth(tip - .26, tip + .16, t + .10 * (tone - .5)) * dust
    c = over(c, 0xFFCB62, .70 * gold)
    c = over(c, 0xE8962A, .62 * smooth(tip + .02, 1.05, t + .07 * (tone - .5)) * dust)
    c = over(c, 0xFFFDF4, .5 * smooth(.75, 1, k) * (1 - gold))
    return over(c, ramp(t, (0, 0xB89C7C), (.35, 0xFFF1D6), (1, 0xF0AE4C)), k < 0), None


# ---------------------------------------------------------------- phoenix
class Flame(Feather):
    def __init__(self, kind):
        self.kind = kind
        super().__init__(27 if kind == 2 else 37, 2.9, 4.6, 20 + kind)

    def quill(self, t):
        return .40 - .28 * np.clip(t, 0, 1)

    def shaft(self, y):
        t = y / self.length
        return (1.1 if self.kind == 1 else -.7) * np.sin(t * 5.2 + self.kind) * t

    def half(self, front, t):
        return (self.lead if front else self.trail) * (.2 + .8 * smooth(-.02, .24, t)) * np.maximum(0, 1 - t ** 2.3) ** .85

    def split(self, u, y):
        front = u > 0
        # Tongues of uneven length lick out along the barbs.
        b = (y - np.abs(u) * self.steep + np.where(front, 2.1, 0) + self.kind + 1.3 * np.sin(y * .23 + self.kind * 2)) / 4.6
        i = np.floor(b)
        k = b - i
        w = np.where(front, self.half(True, np.clip(y / self.length, 0, 1)), self.half(False, np.clip(y / self.length, 0, 1)))
        deep = np.abs(u) / np.maximum(.6, w)
        gap = .5 * smooth(.25 + .2 * np.sin(i * 2.7 + self.kind) ** 2, 1.1, deep) ** .9
        # The gap lies behind each tongue, so its front stays one long curve.
        return np.where(y < self.length * .12, -9, (gap - np.minimum(k * 1.6, (1 - k) * .8)) * 4.6 * .55)


FLAMES = ((0, 0x5A0C16), (.18, 0x9C1420), (.40, 0xE23C16), (.60, 0xFF8420), (.80, 0xFFCE48), (1, 0xFFEFAE))


def fiery(kind):
    f = Flame(kind)

    def look(u, y, t, tone, edge, k):
        part = (y - np.abs(u) * f.steep + np.where(u > 0, 2.1, 0) + kind + 1.3 * np.sin(y * .23 + kind * 2)) / 4.6
        part = part - np.floor(part)
        out = np.clip(np.abs(u) / 3.4, 0, 1)
        heat = .06 + .70 * t + .22 * (tone - .5) + .30 * (cloud(u * .5, y * .28, 5) - .5)
        heat = heat + .26 * (smooth(.95, .35, part) - .5) * out + .20 * smooth(.7, 1, k) * smooth(.1, .4, t)
        heat = heat + .52 * smooth(1.7, 0, np.abs(u)) * smooth(-.1, .25, t) * (1 - .35 * t)
        c = ramp(heat, *FLAMES)
        return c, c * np.clip(.06 + .52 * smooth(.4, .9, heat), 0, 1)[..., None]
    return look


# ---------------------------------------------------------------- void
class Dark(Feather):
    def __init__(self, kind):
        self.kind = kind
        super().__init__(28 if kind == 2 else 39, 3.4, 7, 30 + kind)

    def shaft(self, y):
        return 1.6 - 3 * (y / self.length) ** 2

    def half(self, front, t):
        w = self.lead * (1 - .3 * t) if front else self.trail
        return w * (.2 + .8 * smooth(-.02, .22, t)) * np.maximum(0, 1 - t ** 2.1) ** .8

    def split(self, u, y):
        b = (y + u * self.steep + self.kind * 1.7) / 4.3
        i = np.floor(b)
        k = np.abs(b - i - .5)
        one, two = np.sin(i * 12.99 + self.kind * 4.1) ** 2, np.sin(i * 7.23 + self.kind * 2.7 + 1) ** 2
        w = self.half(False, np.clip(y / self.length, 0, 1))
        gap = .40 * smooth(.35 + .5 * one, 1.1, -u / np.maximum(.6, w))
        torn = np.maximum((gap - (.5 - k)) * 4.3 * .62, np.where(y < self.length * .2, -9, (-u - w * (.74 + .28 * two)) * .8))
        return np.where(u > 0, -9, torn)


def nightly(kind):
    def look(u, y, t, tone, edge, k):
        q = y + kind * 31
        warp = u + 3 * cloud(u * .12, q * .12, 3)
        gas, veil = cloud(warp * .22, q * .14, 11), cloud(warp * .34 + 7, q * .2, 12)
        c = ramp(tone, (0, 0x0C0624), (1, 0x1C1044))
        c = over(c, 0x4A22A8, .95 * smooth(.42, .62, gas))
        c = over(c, 0x9A48FA, .80 * smooth(.54, .74, gas))
        c = over(c, 0x3578FA, .75 * smooth(.52, .72, veil))
        c = over(c, 0xF68CEC, .65 * smooth(.64, .80, gas + .1 * veil))
        c = over(c, 0x05030C, .8 * smooth(.24, 0, t))
        g = (.30 * smooth(.5, .8, gas) + .16 * smooth(.55, .78, veil)) * smooth(.04, .3, t)
        rim = np.where(u > 0, smooth(.55, .92, k), .8 * smooth(.84, 1, k)) * smooth(.02, .2, t) * (np.abs(u) > .8)
        c = over(c, 0xA868FF, .85 * rim)
        g = np.maximum(g, .62 * rim)
        g = np.where(k < 0, 0, g)
        c = over(c, 0x2A1C50, k < 0)
        return c, c * g[..., None]
    return look


# ---------------------------------------------------------------- seraph
class Seraph(Angel):
    """Long and whole. The six wings have so many of these that each one has to be simple."""
    def __init__(self, kind):
        super().__init__(kind)
        self.trail = 4.0

    def split(self, u, y):
        return np.full(np.broadcast(u, y).shape, -9.)


def lilac(u, y, t, tone, edge, k, tip=.62):
    c = ramp(tone + .5 * (cloud(y * .9 - np.abs(u) * 1.1, u * .1, 8) - .5), (0, 0xD9D2F0), (.35, 0xF3EFFD), (.7, 0xFFFFFF))
    c = over(c, 0xA99AD6, .60 * smooth(.24, 0, t))
    c = over(c, 0xC4A6FF, .75 * smooth(tip - .30, tip + .10, t + .10 * (tone - .5)))
    c = over(c, 0x7E4DF0, .80 * smooth(tip, 1.0, t + .09 * (tone - .5)))
    c = over(c, 0x46209E, .55 * smooth(.88, 1.04, t))
    c = over(c, 0xFFFFFF, .45 * smooth(.75, 1, k) * (1 - .6 * smooth(tip, 1, t)))
    # Pale bars across the feather as on a falcon, and gold dust where the colour begins.
    bars = np.sin(y * 1.9 - np.abs(u) * .9 + 1.2 * cloud(y * .3, u * .3, 9))
    c = over(c, 0x9A84DC, .26 * smooth(.35, .85, bars) * smooth(.12, .3, t) * smooth(1.05, .5, k))
    grains = np.sin(np.floor(y * 3.1) * 127.1 + np.floor(u * 3.7) * 311.7) * 43758.5453
    c = over(c, 0xFFD88A, .85 * ((grains - np.floor(grains)) > .86) * np.exp(-((t - tip + .06) / .16) ** 2))
    return over(c, ramp(t, (0, 0x8A7CB4), (.35, 0xFFF4D8), (1, 0xF0CC80)), k < 0), None


# ---------------------------------------------------------------- the short feathers over the arm
class Arm:
    """The spread wing as the game lays it out (Wings.Rig, the same numbers)."""
    FLY = (24, 36, 18, 27, -88)

    def __init__(self, upper, fore, hand, part, bend):
        joint = np.zeros((4, 2))
        for i, bone in enumerate((upper, fore, hand)):
            a = math.radians(self.FLY[i])
            joint[i + 1] = joint[i] + np.array([math.cos(a), -math.sin(a)]) * bone * 32
        f = np.linspace(0, 1, 49)
        s = np.where(f < part, f / part * 2, 2 + (f - part) / (1 - part))
        at = np.zeros((49, 2))
        for k in (-1, 0, 1):
            q = np.clip(s + k * .22, 0, 3)
            at += np.stack([np.interp(q, range(4), joint[:, c]) for c in (0, 1)], 1) / 3
        a = np.radians(self.FLY[4] + (self.FLY[3] - self.FLY[4]) * f ** bend)
        self.line = np.column_stack([at, np.cos(a), -np.sin(a)])

    def root(self, f):
        return np.array([np.interp(np.clip(f, 0, 1) * 48, range(49), self.line[:, k]) for k in range(4)])

    def chain(self, a, b, off, r0, r1, n=26):
        out = []
        for t in np.linspace(0, 1, n + 1):
            r = self.root(a + (b - a) * t)
            out.append((r[0] + r[2] * off, r[1] + r[3] * off, 0, r0 + (r1 - r0) * t))
        return np.array(out)


class Short(Feather):
    steep = 1.2

    def __init__(self, length, half, point, level, ragged, seed):
        super().__init__(length, half, half, seed)
        self.w, self.point, self.level, self.ragged = half, point, level, ragged

    def shaft(self, y):
        return 0 * y

    def quill(self, t):
        return .26 - .16 * np.clip(t, 0, 1)

    def lift(self, u, y):
        return self.level + .26 * u + .055 * y - .09 * u * u + .25 * smooth(.6, 1, y / self.length)

    def half(self, front, t):
        return self.w * (.55 + .45 * smooth(0, .4, t)) * np.sqrt(np.maximum(0, 1 - t ** self.point))

    def split(self, u, y):
        if not self.ragged:
            return np.full(np.broadcast(u, y).shape, -9.)
        b = (y - np.abs(u) * 1.2) / 2.6 + np.where(u > 0, .5, 0) + self.seed * .37
        k = b - np.floor(b)
        return (self.ragged * smooth(.45, 1.1, np.abs(u) / self.w) - np.minimum(k * 1.5, (1 - k) * .9)) * 1.6


def coverts(arm, rows, base, long0, half0, point, ragged, mat, look, close, edge, filling, fluff, soft, stars=0):
    """fluff: colour of the tufts between the two sides, at the root, dark and light. soft: what they are made of."""
    rng = np.random.default_rng(210)
    all_ = []
    for row in range(rows):
        count = base + 2 * row
        for i in range(count):
            f = (i + .4 + row * .2) / count
            r = arm.root(min(1, f + .006 * rng.uniform(-1, 1)))
            turn = .06 * rng.uniform(-1, 1)
            q2 = r[2] * math.cos(turn) - r[3] * math.sin(turn)
            q3 = r[3] * math.cos(turn) + r[2] * math.sin(turn)
            s = Short((long0 - 3 * row) * (.8 + .34 * f) * rng.uniform(.95, 1.06), half0 - .42 * row, point, 1.5 + .62 * row, ragged, row * 40 + i)
            off = 3.2 - 2.35 * row
            all_.append((s, r[0] + q2 * off, r[1] + q3 * off, q2, q3, row))
    chain = arm.chain(0, .985, *edge)

    def build():
        for s, x0, y0, q2, q3, row in all_:
            for side in (1, -1):
                def put(p):
                    return np.column_stack([x0 + p[:, 0] * q3 + p[:, 1] * q2, y0 - p[:, 0] * q2 + p[:, 1] * q3, side * p[:, 2]])

                def tint(u, y, t, tone, e, k):
                    return look(u, y, t, tone, e, k, row, x0)
                barbs(s, close, mat, tint, put, .12, side + 1, stars)
        # What lies below the barbs is filled.
        ob = volume("filling", lambda x, y, z: form(x, y, z) + .34, (-5, -25, -5.2), (41, 16, 5.2), .3, mat)
        paint(ob, np.repeat(ramp([0], (0, filling)), len(ob.data.vertices), 0))
        p, out = surface(ob, 9000, 31)
        # Only where the filling shows: not under the feathers and not through what covers the arm.
        between = (np.abs(out[:, 2]) < .45) & (along(p[:, 0], p[:, 1], p[:, 2], chain) > .5)
        p, out = p[between], out[between]
        roots, ways = np.array([a[1:3] for a in all_]), np.array([(a[3], a[4], 0) for a in all_])
        lie = ways[np.argmin(((p[:, None, :2] - roots[None]) ** 2).sum(2), 1)]
        ob = fur("tufts", p, out, lie, 2.6, .62, soft, 33, .16, .26)
        t = np.repeat(np.tile(np.linspace(0, 1, 5), len(p)), 5)
        tone = np.repeat(np.random.default_rng(35).random(len(p)), 25)
        paint(ob, over(ramp(tone, (0, fluff[1]), (1, fluff[2])), fluff[0], .75 * (1 - t) ** 1.4))

    def form(x, y, z):
        d = np.full(np.broadcast(x, y, z).shape, 9., 'f')
        for s, x0, y0, q2, q3, row in all_:
            dx, dy = x - x0, y - y0
            u, v = dx * q3 - dy * q2, dx * q2 + dy * q3
            # Near its tip a feather is thin, further up everything below it is solid.
            p, high = s.plan(u, v) - .06, s.lift(u, v)
            top = np.maximum(p, np.abs(np.abs(z) - high) - .30)
            full = np.maximum(np.maximum(p + .3, np.abs(z) - high), v - s.length * .72)
            d = np.minimum(d, np.minimum(top, full))
        return np.minimum(d, along(x, y, z, chain))
    return build, lambda: volume("outline", form, (-5, -25, -5.2), (41, 16, 5.2), .3, mat), chain


def along(x, y, z, chain):
    d = 9.
    for a, b in zip(chain[:-1], chain[1:]):
        d = np.minimum(d, rod(x, y, z, a[:3], b[:3], a[3], b[3]))
    return d


def ivory_row(u, y, t, tone, e, k, row, x):
    c, _ = ivory(u, y, t, tone, e, k, .90, .75 if row == 0 else .35)
    return over(c, 0xCDB79A, .45 * smooth(-.35, 0, e) * (k > .5) * (1 - .5 * t)), None


def lilac_row(u, y, t, tone, e, k, row, x):
    c, _ = lilac(u, y, t, tone, e, k, .74 if row == 0 else .95)
    return over(c, 0x8E7CC4, .45 * smooth(-.35, 0, e) * (k > .5) * (1 - .5 * t)), None


def fiery_row(u, y, t, tone, e, k, row, x):
    heat = .06 + .70 * t + .26 * (tone - .5) + .30 * smooth(.5, 0, np.abs(u)) - .08 * row + .16 * smooth(.75, 1, k) * t
    c = ramp(heat, *FLAMES)
    return c, c * (.40 * smooth(.5, .95, heat))[..., None]


def night_row(u, y, t, tone, e, k, row, x):
    c = ramp(tone, (0, 0x0D0722), (1, 0x20134A))
    c = over(c, 0x5A30C4, .38 * smooth(.45, 1, t) * (.4 + .6 * tone))
    c = over(c, 0x3F84F0, .45 * smooth(.5, .75, cloud(x * .3 + u * .3, y * .3, 21)) * tone)
    c = over(c, 0x05030C, .6 * smooth(.3, 0, t))
    rim = smooth(.78, .97, k) * smooth(.2, .5, t)
    c = over(c, 0xA868FF, .8 * rim)
    c = over(c, 0x2A1C50, k < 0)
    return c, c * (.60 * rim)[..., None]


def soft_edge(chain):
    """White down along the front of the wing."""
    core = tube("down core", chain[:, :3], chain[:, 3] - .55, DOWN, 20)
    paint(core, np.full((len(core.data.vertices), 3), .93))
    ends = []
    for i in (0, -1):
        end = ball(f"end {i}", chain[i][:3], chain[i][3] - .5, DOWN, 12, 20)
        paint(end, np.full((len(end.data.vertices), 3), .93))
        ends.append(surface(end, 260, 8))
    p, out = (np.concatenate(v) for v in zip(surface(core, 2600, 5), *ends))
    way = np.gradient(chain[:, :3], axis=0)
    near = np.argmin(((p[:, None] - chain[None, :, :3]) ** 2).sum(2), 1)
    lie = way[near] / np.linalg.norm(way[near], axis=1, keepdims=True) * .75 + np.array([.15, .55, 0])
    ob = fur("down", p, out, lie, 1.9, .46, DOWN, 6, .22, .75)
    t = np.repeat(np.tile(np.linspace(0, 1, 5), len(p)), 5)
    tone = np.repeat(np.random.default_rng(3).random(len(p)), 25)
    paint(ob, over(ramp(tone, (0, 0xF3E9DA), (1, 0xFFFFFF)), 0xD9C6AA, .7 * (1 - t) ** 1.5))


def shell(chain, crust, light, size, seed):
    """Hard broken plates along the front of the wing, with light between them."""
    low, high = chain[:, :3].min(0) - 3, chain[:, :3].max(0) + 3

    def f(x, y, z):
        d = along(x, y, z, chain)
        c, who = cells(x * size, y * size, z * size, seed)
        return np.maximum(d - .10 - .16 * who, -np.maximum((c - .12) * 1.4, -d - .5))
    volume("shell", f, low, high, .11, crust)
    volume("light", lambda x, y, z: along(x, y, z, chain) + .30, low, high, .2, light)


a_build, a_shape, a_chain = coverts(Arm(.24, .28, .16, .6, 1.9), 3, 10, 11.6, 2.5, 5, 0, ANGEL, ivory_row, 5.0, (-1.3, 2.7, 1.1), 0xE9DDCB, (0xD9C6AA, 0xF3EADD, 0xFFFFFF), DOWN)
s_build, s_shape, s_chain = coverts(Arm(.24, .28, .16, .6, 1.9), 3, 9, 11.6, 2.7, 5, 0, ANGEL, lilac_row, 5.0, (-1.3, 2.7, 1.1), 0xD9D0F0, (0x9C8CD0, 0xE4DCF8, 0xFFFFFF), DOWN)
p_build, p_shape, p_chain = coverts(Arm(.25, .30, .17, .6, 1.8), 3, 9, 12.6, 2.7, 2.6, .55, FIRE, fiery_row, 4.6, (-1.6, 2.5, .9), 0x8E1A18, (0x6E1210, 0xA82414, 0xD8581C), FIRE)
v_build, v_shape, v_chain = coverts(Arm(.25, .30, .18, .56, 1.7), 3, 9, 13, 2.8, 2.2, .45, NIGHT, night_row, 4.6, (-1.7, 2.6, .9), 0x160D34, (0x080414, 0x20134A, 0x5230A8), NIGHT)


def both(*steps):
    return lambda: [s() for s in steps]


LONG = dict(voxel=0, longest=11, reach=.45, crease=28, soft=True)
WIDE = dict(voxel=0, longest=5, reach=.6, quads=1000)
PIECES = (
    [("feather-" + "abcd"[i], lambda f=Angel(i): barbs(f, 6.5, ANGEL, ivory), dict(LONG, shape=outline(Angel(i), ANGEL), quads=88, sharp=5.6)) for i in range(4)]
    + [("seraph-" + "ab"[i], lambda f=Seraph(i * 2): barbs(f, 8.5, ANGEL, lilac), dict(LONG, shape=outline(Seraph(i * 2), ANGEL), quads=38, sharp=8.5, longest=17)) for i in range(2)]
    + [("flame-" + "abc"[i], lambda f=Flame(i), k=i: barbs(f, 6, FIRE, fiery(k)), dict(LONG, shape=outline(Flame(i), FIRE), quads=84, sharp=5.4, glows=True)) for i in range(3)]
    + [("night-" + "abc"[i], lambda f=Dark(i), k=i: barbs(f, 5.5, NIGHT, nightly(k), stars=34), dict(LONG, shape=outline(Dark(i), NIGHT), quads=64, sharp=5.2, glows=True)) for i in range(3)]
    + [("feather-coverts", both(a_build, lambda: soft_edge(a_chain)), dict(WIDE, shape=a_shape, sharp=5)),
       ("seraph-coverts", both(s_build, lambda: soft_edge(s_chain)), dict(WIDE, shape=s_shape, sharp=8.5, quads=420, longest=8)),
       ("flame-coverts", both(p_build, lambda: shell(p_chain, GLASS, EMBER, .62, 222)), dict(WIDE, shape=p_shape, quads=820, sharp=4.8, glows=True)),
       ("night-coverts", both(v_build, lambda: shell(v_chain, SHELL, RUNE, .60, 242)), dict(WIDE, shape=v_shape, quads=760, sharp=4.8, glows=True))])
