"""The hands in gloves that hold the knives, and the sleeve they come out of.

    blender -b --factory-startup -P hands.py -- FOLDER [name]... : a knife, or sleeve. All of them without a name.

A hand is a formula for how far every point is from its surface. The fingers close around the real handle, which is
measured from the finished knife. Hand space: a to the knuckles, u to the thumb, b out of the back of the hand.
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
# What it is made of, the numbers the mod reads: 1 hard plate, 2 the jacket, 3 leather, 4 piping, 5 cloth, 6 rubber.
PLATE, JACKET, LEATHER, PIPING, CLOTH, RUBBER = 1, 2, 3, 4, 5, 6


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
    """Sums up what lies on the skin of one bone chain: how much it rises, and what it is made of."""

    def __init__(self, n, stuff=CLOTH):
        self.up = np.zeros(n, 'f')
        self.kind = np.full(n, stuff, np.int8)

    def panel(self, q, where, stuff, high=.45, cord=True, stitch=None):
        q = np.where(where, q, 9)
        self.up += high * step(.05, -.55, q)
        self.kind[q < 0] = stuff
        if cord:
            self.up += .34 * bump(q - .34, .42)
            self.kind[np.abs(q - .34) < .30] = PIPING
        if stitch is not None:
            seam = bump(q + 1.15, .34)
            self.up += seam * (.30 * step(-.35, .35, np.sin(stitch * 4.6)) - .16)

    def ribs(self, s, mid, half, where, n=4):
        """Folds that let a joint bend."""
        x = (s - mid) / half
        self.up += np.where(where & (np.abs(x) < 1), -.42 * np.abs(np.sin(x * n * np.pi / 2)) ** .7 * 1 + .34, 0) * step(1, .8, np.abs(x))


class Fist:
    """Bones of a hand that holds a bar. w and t are its half width and thickness at each finger, top where the first finger is."""
    PITCH = 8.9
    SIZE = (.98, 1.04, .98, .85)
    REACH = (.4, 1.5, .9, -.8)

    def __init__(self, w, t, top, lean=.30, shift=0.0, gap=0.0, across=False):
        self.w, self.t, self.top, self.lean, self.shift, self.across = w, t, top, lean, shift, across
        self.fingers = []
        for i, s in enumerate(self.SIZE):
            u = top - i * self.PITCH + (.5 if i == 3 else 0) + (gap / 2 if i < 2 else -gap / 2)
            r = 4.75 * s
            wi, ti = w[i], t[i]
            root = u + (-gap * .3 if i < 2 else gap * .3)
            y = lambda a: lean * (a - shift)
            tip = -wi * .15 - self.REACH[i]
            pts = [V(-7.0 - abs(1 - i) * .7, root + y(-7), ti + 6.4), V(wi + r * .80, u + y(wi + r), ti + r * .34),
                   V(wi + r * .66, u + y(wi + r), -ti - r * .50), V(tip, u + y(tip), -ti - r * .72)]
            self.fingers.append((pts, (r * 1.10, r * 1.05, r * .97, r * .84), u, r))
        self.wrist = V(-26.5, top - 33.5, t[1] + 2.0)
        w0, t0 = w[0], t[0]
        if across:
            # A push dagger: the thumb lies over the first two fingers.
            self.thumb = [V(-25, top - 18, t0 - 1), V(-13.5, top - 3, -t0 - 6.5), V(-3, top + 1.0, -t0 - 13.0), V(6.5, top - 5.5, -t0 - 13.0)]
        else:
            self.thumb = [V(-23.0, top - 21, t0 + 1.5), V(-w0 - 9.6, top - 4.5, -t0 + 1.0), V(-w0 - 2.0, top + 7.0, -t0 - 4.4), V(w0 * .55, top + 10.2, -t0 - 3.4)]

    # ---- one finger

    def finger(self, p, i):
        """Its distance, and the relief of the glove on it."""
        j, r, u, big = self.fingers[i]
        d = None
        best = np.full(len(p), 1e9, 'f')
        s = np.zeros(len(p), 'f')
        lens = [np.linalg.norm(j[k + 1] - j[k]) for k in range(3)]
        start = np.cumsum([0] + lens)
        for k in range(3):
            c, f = cone(p, j[k], j[k + 1], r[k], r[k + 1])
            d = c if d is None else smin(d, c, 1.5)
            f = np.clip(f, 0 if k else -9, 1 if k < 2 else 9)
            near = c < best
            s = np.where(near, start[k] + f * lens[k], s)
            best = np.where(near, c, best)
        # The big knuckles stand out a little.
        for k, much in ((1, .10), (2, .05)):
            c = np.sqrt(((p - j[k]) ** 2).sum(-1)) - r[k] * (1 + much)
            d = smin(d, c, 1.2)
        v = p[:, 1] - u - self.lean * (p[:, 0] - self.shift)
        # Away from the bar.
        outer = np.maximum(p[:, 0] - j[1][0], np.maximum(p[:, 2] - j[1][2], j[2][2] - p[:, 2]))
        outer = np.where(p[:, 0] > j[1][0] - 3, np.maximum(outer, p[:, 0] - j[1][0]), outer) > -.5
        k1, k2, end = start[1], start[2], start[3]
        R = Relief(len(p))
        w = r[1]
        # A hard shell on the big knuckle, ribs next to it, leather to the tip.
        R.panel(oval(s, v, k1 - 5.4, k1 + 4.2, w * .74, 2.2), outer, PLATE, .85, False)
        R.panel(oval(s, v, k1 - 6.6, k1 + 5.4, w * .88, 2.6), outer & (R.kind != PLATE), RUBBER, .3, False)
        R.ribs(s, (k1 + 5.6 + k2 + 1.5) / 2, max(1.6, (k2 + 1.5 - k1 - 5.6) / 2), outer)
        R.panel(oval(s, v, k2 + 2.6, end + r[3] * 1.35, r[3] * .74, 2.4), outer, LEATHER, .42, i == 0, s + v)
        return d - R.up, R.kind

    def thumb_shape(self, p):
        a, b, c, e = self.thumb
        flat = (e - b) / np.linalg.norm(e - b)
        up = V(-.35, .35, -1) if not self.across else V(0, 0, -1)
        up = up - (up @ flat) * flat
        up = up / np.linalg.norm(up)
        wide = np.cross(flat, up)
        l1, l2 = np.linalg.norm(c - b), np.linalg.norm(e - c)
        d1, f1 = cone(p, b, c, 6.0, 5.2)
        d2, f2 = cone(p, c, e, 5.25, 4.5, .86, up)
        d = smin(d1, d2, 1.8)
        s = np.where(d1 < d2, np.minimum(f1, 1) * l1, l1 + np.maximum(f2, 0) * l2)
        axis = np.where((d1 < d2)[:, None], b + np.clip(f1, 0, 1)[:, None] * (c - b), c + np.clip(f2, 0, 1)[:, None] * (e - c))
        o = p - axis
        v, outer = o @ wide, (o @ up) > -.8
        R = Relief(len(p))
        R.panel(oval(s, v, l1 + 3.4, l1 + l2 + 6.2, 3.7, 2.8), outer, LEATHER, .45, True, s + v)
        R.ribs(s, l1 + .4, 2.6, outer, 4)
        R.panel(oval(s, v, -3.5, l1 - 2.8, 4.1, 2.4), outer, PLATE, .6, False)
        R.up -= np.where(R.kind == PLATE, .34 * (bump(s - l1 + 5.6, .42) + bump(s - l1 + 7.6, .42)), 0)
        R.panel(oval(s, v, -4.8, l1 - 1.5, 5.5, 3.2), outer & (R.kind != PLATE), RUBBER, .3, False)
        return d - R.up, R.kind

    def palm(self, p):
        out = None
        for i, (j, r, u, big) in enumerate(self.fingers):
            root = self.wrist + V(2.5, (1.5 - i) * 3.1, 1.0)
            c, _ = cone(p, j[0], root, r[0] * 1.03, 5.7)
            out = c if out is None else smin(out, c, 4)
        w, t, top = self.w, self.t, self.top
        # The two cushions that press against the handle, below the thumb and below the little finger.
        c, _ = cone(p, V(-w[1] - 6.9, top - 13, -t[1] * .2), self.wrist + V(5, 4, -2.5), 6.6, 5.6)
        out = smin(out, c, 4)
        c, _ = cone(p, V(-w[3] - 6.9, top - 30, t[3] * .2), self.wrist + V(5, -2.5, -2), 6.6, 5.6)
        out = smin(out, c, 4)
        a, b, *_ = self.thumb
        c, _ = cone(p, a, b, 7.2, 6.1)
        out = smin(out, c, 4.5)
        R = Relief(len(p))
        x, y = p[:, 0], p[:, 1] - top
        inside = p[:, 2] < 2
        k = -w[1]
        # Grip patches on both cushions, with small raised dots.
        for field in ([(k - 5, -9), (k - 5.5, -19), (-20, -25.5), (-24, -24), (-21, -15), (-15, -7.5)], [(k - 5, -24), (k - 5, -37), (-19, -37), (-23, -31), (-19, -28.5)]):
            q = polygon(x, y, field) - 1.2
            R.panel(q, inside, RUBBER, .35, False, x + y)
            a1, a2 = (x * .866 + y * .5) * 1.9, y * 1.9
            R.up += np.where(inside & (q < -1.9), .27 * step(.30, .62, np.sin(a1 * 1.35) * np.sin(a2 * 1.35)), 0)
        # The back is one padded shield, a seam runs along the edge of the hand.
        back = p[:, 2] > t[1] + 6
        q = polygon(x, y, [(-9.5, 1), (-8.5, -26), (-20, -33), (-25.5, -28), (-20, -7)]) - 1.6
        R.panel(q, back & (R.kind == CLOTH), LEATHER, .6, True, x + y)
        for i, (j, r, u, big) in enumerate(self.fingers):
            root = self.wrist + V(2.5, (1.5 - i) * 3.1, 1.0)
            _, f = cone(p, j[0], root, 1, 1)
            on = j[0] + f[:, None] * (root - j[0])
            # The bones come together at the wrist, and the bars get narrower with them.
            v = (p[:, 1] - on[:, 1]) / np.clip(1 - .62 * f, .3, 1)
            R.panel(np.maximum(oval(f * 24, v, 3.4, 15.5 - 1.8 * abs(i - 1), 3.1, 1.5), q + 1.9), back, PLATE, .6, False)
        # Cloth bunches up between the thumb and the first finger, and where the wrist bends.
        cloth = (R.kind == CLOTH) & (p[:, 2] < t[1] + 9)
        far = np.sqrt(((p - self.wrist) ** 2).sum(-1))
        web = np.sqrt(((p - V(-w[0] - 9, top + 1, t[0] + 3)) ** 2).sum(-1))
        R.up += np.where(cloth, creases(p, V(.6, .8, .2), 1.5, 4) * (.38 * step(17, 9, far) + .30 * step(11, 4, web)), 0)
        return out - R.up, R.kind

    def distance(self, p, kinds=False):
        p = p.astype('f')
        out = kind = None
        parts = [self.finger(p, i) for i in range(4)]
        for d, k in parts:
            if out is None:
                out, kind, near = d, k, d
            else:
                kind = np.where(d < near, k, kind)
                near = np.minimum(near, d)
                out = smin(out, d, .7)
        palm, k = self.palm(p)
        kind = np.where(palm < near, k, kind)
        near = np.minimum(near, palm)
        out = smin(out, palm, 2.2)
        d, k = self.thumb_shape(p)
        kind = np.where(d < near, k, kind)
        near = np.minimum(near, d)
        out = smin(out, d, 1.6)
        # A ball in the cuff of the sleeve, so the wrist can bend any way.
        d = np.sqrt((((p - self.wrist) / V(1.08, 1.08, .92)) ** 2).sum(-1)) - 9.2
        kind = np.where(d < near, CLOTH, kind)
        out = smin(out, d, 3)
        return (out, kind) if kinds else out

    def box(self):
        return np.array([-40., self.top - 48, -24]), np.array([22., self.top + 18, 26])


class Sleeve:
    """The knitted cuff of the glove, its strap and the sleeve of a jacket. The wrist is at 0, a runs to the elbow, b out of
    the back of the hand."""
    LONG = 235

    def distance(self, p, kinds=False):
        p = p.astype('f')
        a = p[:, 0]
        turn = np.arctan2(p[:, 1], -p[:, 2])
        far = np.hypot(p[:, 1] / 1.12, p[:, 2] / .97)
        # The cuff is a tube, open towards the hand.
        R = Relief(len(p))
        R.up += .34 * np.sin(turn * 30) * step(-4.2, -2.6, a) + .55 * step(-3.0, -3.6, a)
        R.panel(np.abs(a - 4.6) - 2.9, a > -99, LEATHER, .85, True, turn * 10)
        tab = oval(a, (turn - .75) * 10, 2.4, 6.8, 6.5, 1.2)
        R.panel(tab, a > -99, RUBBER, .5, False)
        R.up += np.where((tab < -1) & (np.abs(np.sin((turn - .75) * 10 * 1.3)) > .6), .25, 0)
        tube = far - 10.8 - R.up
        cuff = np.maximum(np.maximum(tube, np.abs(a - 5) - 9), -np.maximum(far - 9.1, a - 3))
        # The sleeve: a hem, then folds that get softer towards the elbow.
        S = Relief(len(p))
        wide = 12.4 + 2.6 * step(9, 55, a)
        S.panel(np.abs(a - 11.4) - 1.7, a > -99, CLOTH, .5, False)
        S.kind[np.abs(a - 13.9) < .34] = PIPING
        S.up += .3 * bump(a - 13.9, .5)
        # Two sets of folds that cross each other and fade in and out, so that no ring goes all the way around.
        one = creases(p * V(1, 1.5, 1.5), V(1, .45, .2), 3.1, 9) * step(-.5, .7, noise(p * V(.10, .13, .13), 5))
        two = creases(p * V(1, 1.3, 1.3), V(1, -.6, .35), 4.4, 12) * step(-.4, .8, noise(p * V(.08, .12, .12), 7))
        S.up += (one * 1.25 + two * 1.1 + noise(p * V(.09, .16, .16), 3) * .5) * step(14.6, 21, a) * step(130, 60, a)
        # Stitches next to the hem.
        S.up += np.where(np.abs(a - 10.5) < .3, .26 * step(-.3, .3, np.sin(turn * 52)) - .12, 0)
        shell = np.maximum(np.maximum(far - wide - 1.0 - S.up, np.abs(a - 9.4 - self.LONG / 2) - self.LONG / 2), -np.maximum(far - wide + 1.0, a - 13))
        out = np.minimum(cuff, shell)
        kind = np.where(cuff < shell, R.kind, np.where(S.kind == CLOTH, JACKET, S.kind))
        return (out, kind) if kinds else out

    def box(self):
        return np.array([-6., -22, -22]), np.array([self.LONG + 12., 22, 22])


# Where the first finger lies, for each knife.
TOP = {"butterfly": -20, "karambit": -17, "bayonet": -22, "flip": -20, "hunting": -21, "kunai": -14}


def handle(knife):
    """The corners of a finished handle."""
    with gzip.open(os.path.join(KNIVES, knife + "-handle.gz")) as f:
        raw = f.read()
    n = struct.unpack(">5H", raw[:10])[2]
    p = np.frombuffer(raw, ">i2", n * 5, 10).reshape(5, n)[:3].T / 240
    # The butterfly knife has two, on both sides of the middle.
    return np.concatenate([p + (5.4, 0, 0), p * (-1, 1, -1) - (5.4, 0, 0)]) if knife == "butterfly" else p


def fist(knife):
    if knife == "daggers":
        return Fist([5.0] * 4, [4.8] * 4, 13.5, lean=.0, gap=6.0, across=True)
    p, top = handle(knife), TOP[knife]
    near = [p[np.abs(p[:, 1] - top + i * Fist.PITCH) < 4] for i in range(4)]
    return Fist([-s[:, 0].min() for s in near], [s[:, 2].max() for s in near], top)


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


# How strongly each stuff throws back the world: plate, jacket, leather, piping, cloth, rubber.
MIRROR = (0, .32, .02, .15, .10, .02, .08)
WEAR = (0, .5, .1, .34, .2, .1, .25)
# Four directions that together say which way a surface faces.
AROUND = np.array([(1, 1, 1), (1, -1, -1), (-1, 1, -1), (-1, -1, 1)], 'f') * .11


def paint(name, f, folder, axes, origin=0.0, bar=None, sharp=6.5, quads=1500, size=1):
    """Makes the light model and paints it straight from the formula. axes turns hand space into the space of the knife,
    origin is what lies at 0 there, and bar is the handle, which throws a shadow too. size: how large it is in the file."""
    start = time.time()
    # The knife's x is Blender's x, its y Blender's z and its z the way to the front.
    axes = np.array([axes[0], [-x for x in axes[2]], axes[1]], float)
    to = lambda p: np.asarray(p) @ axes.T
    fro = lambda p: np.asarray(p) @ axes
    local, faces = surface(f, .3)
    me = bpy.data.meshes.new(name)
    me.from_pydata(to(local - origin).tolist(), [], faces)
    high = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(high)
    points, faces, normals = bake.light_model(high, quads, 0, 0, 62)
    P = np.array(points)
    full = f.distance if bar is None else lambda q: np.minimum(f.distance(q), bar(q))
    far = lambda a, b: np.linalg.norm(P[a] - P[b])

    # What only the handle can see, and the sleeve far from the hand, needs less detail.
    middle = np.array([P[list(dict.fromkeys(v))].mean(0) for v, _ in faces])
    out = np.array([np.cross(P[v[2]] - P[v[0]], P[v[3]] - P[v[1]]) for v, _ in faces])
    out /= np.maximum(1e-9, np.linalg.norm(out, axis=1, keepdims=True))
    room = full(fro(middle + out * 2.6) + origin) / 2.6
    sizes = []
    for (v, _), free, m in zip(faces, room, middle):
        s = 1.5 if free < .12 else sharp * .4 if name == "sleeve" and m[2] > 48 else sharp
        half = v[2] == v[3]
        w = max(far(v[0], v[1]), 0 if half else far(v[3], v[2]))
        h = max(far(v[1], v[2]), 0 if half else far(v[0], v[3]))
        sizes.append(tuple(min(250, max(1, int(np.ceil(x * s)))) for x in (w, h)))
    at, wide, tall = bake.pack(sizes)
    n = 2
    where = np.full((tall * n, wide * n, 3), np.nan, 'f')
    for (v, _), (w, h), (x, y) in zip(faces, sizes, at):
        b, a = np.mgrid[0:h * n, 0:w * n]
        a, b = ((a + .5) / (w * n))[..., None], ((b + .5) / (h * n))[..., None]
        c = P[list(v)]
        where[y * n:(y + h) * n, x * n:(x + w) * n] = np.where(
            a >= b, c[0] + a * (c[1] - c[0]) + b * (c[2] - c[1]), c[0] + b * (c[3] - c[0]) + a * (c[2] - c[3]))
    used = ~np.isnan(where[..., 0])
    q = (fro(where[used]) + origin).astype('f')

    # For every spot: the true surface below it, which way that faces, what it is made of and how much light gets there.
    N, K, C, A = [], [], [], []
    for part in np.array_split(q, max(1, len(q) // 60000)):
        for last in (False, True):
            ds = [f.distance(part + t) for t in AROUND]
            g = sum(d[:, None] * t for d, t in zip(ds, AROUND)) / (4 * .11 ** 2)
            steep = np.maximum(np.linalg.norm(g, axis=1, keepdims=True), 1e-6)
            g, mean = g / steep, sum(ds) / 4
            if not last:
                part = part - g * np.clip(mean / steep[:, 0], -1.2, 1.2)[:, None]
        d, kind = f.distance(part, True)
        few, up, dark = part[::2], g[::2], 0
        for h, much in ((.5, .55), (1.3, .42), (3.0, .26), (5.5, .12)):
            dark = dark + much * np.clip(1 - full(few + up * h) / h, 0, 1)
        A.append(np.repeat(np.clip(1 - dark, 0, 1), 2)[:len(part)])
        N.append(g)
        K.append(kind)
        C.append((mean - d) / .11 ** 2)
    N, K, C, A = map(np.concatenate, (N, K, C, A))

    def picture(*values):
        p = np.zeros((*used.shape, 3), 'f')
        for i, v in enumerate(values):
            p[used, i] = v
        return p
    knit = 1 + .10 * np.sin(q[:, 0] * 5.1 + q[:, 2] * 3) * np.sin(q[:, 1] * 5.1 - q[:, 2] * 2.2)
    grain = 1 + .05 * noise(q * 2.6, 3)
    level = .5 * np.where(np.isin(K, (CLOTH, JACKET)), knit, grain) * (1 + .035 * noise(q * .3, 8))
    passes = {'kind': picture(K / 10, np.choose(K, WEAR)), 'tone': picture(level), 'edge': picture(.505 + np.clip(C, 0, 3) * .045)}
    knife = lambda p: np.column_stack([p[:, 0], p[:, 2], -p[:, 1]])
    blender = lambda p: np.column_stack([p[:, 0], -p[:, 2], p[:, 1]])

    def soft(p):
        p = (fro(blender(p / size)) + origin).astype('f')
        return knife(to(sum(f.distance(p + t * 5)[:, None] * t for t in AROUND)))
    bake.MIRROR = MIRROR
    bake.steel_picture(name, folder, P * size, faces, normals, sizes, at, wide, tall, picture(*to(N).T), picture(A)[..., 0], passes, .62,
                       lambda p: p[:, :2] * 0, soft)
    bpy.data.objects.remove(high)
    print(f"  {time.time() - start:.0f} s", flush=True)


def make(name, folder):
    if name == "sleeve":
        # x out of its back, y to the elbow. The numbers in the file end at 136, so it is saved at half its size.
        paint(name, Sleeve(), folder, [(0, 0, 1), (1, 0, 0), (0, 1, 0)], size=.5)
        return
    f = fist(name)
    w, t = max(f.w) - 1.5, max(f.t) - 1.5
    bar = lambda p: np.hypot(np.maximum(np.abs(p[:, 0]) - w, 0), np.maximum(np.abs(p[:, 2]) - t, 0)) - 1.5
    if name == "daggers":
        # They lie across the fist, 20 below their blade.
        axes, origin = np.array([(0, -1, 0), (1, 0, 0), (0, 0, 1)]), np.array([20.0, 0, 0])
    else:
        axes, origin = np.array([(-1, 0, 0), (0, 1, 0), (0, 0, -1)]), np.zeros(3)
    paint("hand-" + name, f, folder, axes, origin, bar)
    print("wrist for KnifeHand.java:", name, (axes @ (f.wrist - origin)).round(1).tolist(), flush=True)


folder, *names = sys.argv[sys.argv.index("--") + 1:]
for o in list(bpy.data.objects):
    bpy.data.objects.remove(o)
for name in names or [*TOP, "daggers", "sleeve"]:
    make(name, folder)
