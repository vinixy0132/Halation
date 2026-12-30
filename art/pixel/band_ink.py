"""A white cotton headband and a stroke of ink for it. Cloth and stroke are made flat: x is the way around the head from the
right end of the forehead, minus 38, and what faces -z ends up outside. BandInk.java wraps them and lets the ink come and go."""
from bands import *

ROUND, HALF, KNOT = 76, 2.5, 47.5
COTTON = (0xBDB8B4, 0xD3CEC6, 0xE3DFD6, 0xEDEAE2, 0xF6F4EE)
FOLDER = "../../core/src/main/resources/vista/sculpts/px-band-ink"


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def tint(color):
    return rgb(color)[0]


def ring_noise(w, seed, waves, count=5):
    """Soft noise from -1 to 1 that is the same again after one way around."""
    r = np.random.default_rng(seed)
    out = sum(r.uniform(.5, 1) * np.sin(np.asarray(w) * 2 * np.pi * k / ROUND + r.uniform(0, 7)) for k in r.integers(waves[0], waves[1], count))
    return out / count * 1.6


def threads(i, j, seed=0):
    """The weave of rough cotton: a few threads are thicker than the others and run on for a while."""
    r = np.random.default_rng(seed)
    warp, weft = r.random((64, 400)), r.random((400, 64))
    along = warp[j % 64, (i + 7 * (j % 5)) // 11 % 28]
    across = weft[i % 304, (j + 3 * (i % 3)) // 7 % 5]
    return .5 * (along > .80) - .5 * (along < .14) + .35 * (across > .88) - .35 * (across < .08)


def patch(name, corner, us, vs, paint, side=None):
    """A bent sheet: corner(u, v) is a place on it. Neighbours share their light, so it looks soft. The picture has quarter units."""
    grid = {(i, k): np.array(corner(u, v), float) for i, u in enumerate(us) for k, v in enumerate(vs)}
    out = []
    for i in range(len(us) - 1):
        for k in range(len(vs) - 1):
            keys = [(i + 1, k), (i, k), (i, k + 1), (i + 1, k + 1)]
            at = [grid[q] for q in keys]
            wide = (np.linalg.norm(at[0] - at[1]) + np.linalg.norm(at[3] - at[2])) / 2
            high = (np.linalg.norm(at[2] - at[1]) + np.linalg.norm(at[3] - at[0])) / 2
            px, py = max(1, round(wide * 4)), max(1, round(high * 4))
            u = (us[i + 1] + (us[i] - us[i + 1]) * (np.arange(px) + .5) / px)[None].repeat(py, 0)
            v = (vs[k] + (vs[k + 1] - vs[k]) * (np.arange(py) + .5) / py)[:, None].repeat(px, 1)
            color, shine, dye = paint(u, v)
            part = side(u.mean(), v.mean()) if side else 0
            out.append((at, [(name, part, *q) for q in keys], (color, np.zeros_like(color) if shine is None else shine, np.full(u.shape, dye))))
    return out


def pack(path, quads, polish=None):
    """Writes quads of any shape: four corners as in blocks.faces, a name for the direction at each, colours, light and dye."""
    points, normals, rows = {}, {}, []
    for at, names, look in quads:
        v = [points.setdefault(tuple(np.round(np.asarray(p) * SCALE).astype(int)), len(points)) for p in at]
        rows.append((v, [normals.setdefault(n, len(normals)) for n in names], look))
    order = sorted(range(len(rows)), key=lambda i: -rows[i][2][0].shape[0])
    wide = max(16, int(np.sqrt(sum(q[2][2].size for q in rows)) * 1.03) + 2, max(q[2][0].shape[1] for q in rows))
    x = y = row = 0
    place = {}
    for i in order:
        h, w = rows[i][2][2].shape
        if x + w > wide:
            x, y, row = 0, y + row, 0
        place[i] = (x, y, w, h)
        x, row = x + w, max(row, h)
    p, lit = np.array(list(points)), any(q[2][1].any() for q in rows)
    out = [struct.pack('>HHHHHb', wide, y + row, len(p), len(normals), len(rows), lit)]
    out += [np.clip(p[:, a], -32767, 32767).astype('>i2').tobytes() for a in range(3)]
    out += [struct.pack('>10H2B', *v, *k, *place[i]) for i, (v, k, _) in enumerate(rows)]
    for which in (0, 1) if lit else (0,):
        pics = [np.round(np.clip(q[2][which], 0, 1) * 85).astype(int) for q in rows]
        planes = [[t[..., 1] for t in pics], [t[..., 0] - t[..., 1] for t in pics], [t[..., 2] - t[..., 1] for t in pics]]
        if which == 0:
            planes.append([q[2][2].astype(int) for q in rows])
        for a in (a for plane in planes for a in plane):
            l, o, b = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
            l[:, 1:], o[1:], b[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
            guess = np.maximum(np.minimum(l, o), np.minimum(np.maximum(l, o), l + o - b))
            guess[0], guess[:, 0] = l[0], o[:, 0]
            out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    if polish:
        out.append(bytes([round(polish[1] * 255)]) * len(rows) + bytes([round(polish[0] * 255)]) * 4 * len(rows))
    raw = gzip.compress(b"".join(out), 9, mtime=0)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(raw)
    print(f"{os.path.basename(path)}: {len(rows)} quads, {len(p)} points, picture {wide} x {y + row}, {len(raw) // 1024} kB")


# ------------------------------------------------------------------------------------------------ cloth

def face(w, *_):
    """Which side of the head a place is on. The light changes at once there."""
    return int(w // 19)


def tall(w):
    """The cloth is gathered at the knot, so it is lower there."""
    return HALF - .8 * (1 - smooth(1, 9, np.abs(w - KNOT)))


def cotton(v):
    return ramp(rgb(*COTTON), np.clip(v, 0, .999))


# Across the band, from the lining over the rolled hem to the other hem: height and how far it stands out.
PROFILE = [(-2.35, -.6), (-2.5, .02), (-2.22, .22), (-1.88, 0), (-.65, 0), (.65, 0), (1.88, 0), (2.22, .22), (2.5, .02), (2.35, -.6)]


def band():
    def corner(w, k):
        y, off = PROFILE[int(k)]
        return w - 38, y * tall(w) / HALF, -off

    def paint(w, k):
        y = np.interp(k, range(len(PROFILE)), [p[0] for p in PROFILE])
        i, j = np.floor(w * 4).astype(int), np.floor((y + 3) * 4).astype(int)
        v = .72 + .11 * threads(i, j, 4)
        flat = np.abs(y) < 1.84
        # A stitch every unit and a half holds the hem. Above and below it the cloth lies in the shade.
        v = np.where(~flat & (np.abs(y) < 2.1) & (np.abs(y) > 1.9) & (i % 6 < 2), v - .20, v)
        v = np.where(flat & (y < -1.6), v - .20, v)
        return cotton(v), None, True
    return patch('band', corner, np.arange(33) * 19 / 8, np.arange(len(PROFILE)), paint, face)


def knot():
    """The band is pulled through one loop of itself. x to the right seen from behind, z to the back."""
    q = []
    for hand in (1, -1):
        def cheek(u, v):
            # From the loop to where the folds are flat again.
            x = .9 + 5.2 * u
            high = 1.35 + .55 * smooth(0, 1, u)
            fold = np.cos(v * 7.5 + hand * .8 + u * 1.2) * .30 * (1 - u) ** 1.1
            z = (1.25 * (1 - u) ** 1.5 + .30 * (1 - u) + fold) * (1 - abs(v) ** 4) - .12 - .3 * (abs(v) > .99)
            return hand * x, v * high + hand * .22 * (1 - u), z

        def paint(u, v):
            i, j = np.floor(u * 21).astype(int), np.floor((v + 2) * 8).astype(int)
            shade = np.cos(v * 7.5 + hand * .8 + u * 1.2) * .26 * (1 - u)
            return cotton(.70 + shade + .08 * threads(i, j, 20) - .22 * (u < .16)), None, True
        us, vs = np.linspace(0, 1, 7), np.linspace(-1, 1, 11)
        q += patch(('cheek', hand), cheek, us[::-hand], vs, paint)
    turn = np.linspace(-1, 1, 9)

    def loop(u, v):
        # u goes across the loop, v over it from top to bottom.
        a = v * np.pi / 2 * 1.12
        fat = (1 - abs(u) ** 3.2)
        fold = .20 * np.cos(u * 6.2 + v * 1.3)
        r = .35 + (1.55 + fold) * fat
        y = np.sin(a) * (1.35 + .62 * r)
        return u * (1.32 + .16 * v) - .30 * np.sin(a) * 1.5, y, np.cos(a) * (.55 + .95 * r) + .25

    def paint(u, v):
        i, j = np.floor((u + 1) * 6).astype(int), np.floor((v + 1) * 10).astype(int)
        return cotton(.74 + .24 * np.cos(u * 6.2 + v * 1.3) * (1 - np.abs(u) ** 3) + .07 * threads(i, j, 23) - .24 * (np.abs(u) > .86) - .08 * v), None, True
    q += patch('loop', loop, turn[::-1], np.linspace(-1, 1, 9), paint)
    return q


SOAK = (0x0F1F58, 0x1B3C8C, 0x3C6CBE, 0x86A9DE, 0xC3D5EC)


def tail(hand, long):
    q = []
    slant = hand * .85

    def width(y):
        return .95 + .72 * smooth(0, 7, y)

    def corner(u, v, back=0):
        x = v * width(u * long)
        y = u * (long + slant * x)
        fold = .30 * np.cos(v * 4.4 + .5) * (1 - .75 * smooth(0, 9, y)) + .10 * np.sin(y * .45 + v * 1.5)
        return x, y, fold + (-.11 if back else .11)

    def paint(u, v):
        x = v * width(u * long)
        y = u * (long + slant * x)
        i, j = np.floor(y * 4).astype(int), np.floor((x + 3) * 4).astype(int)
        color = cotton(.72 + .06 * threads(i, j, 12 + hand) + .20 * np.cos(v * 4.4 + .5) * (1 - smooth(0, 8, y)) - .16 * (np.abs(np.abs(v) - .74) < .07) * (i % 6 < 2))
        # Ink that climbed up from the end. It dries in steps, each with a dark line where it stood still.
        climb = long + slant * x - y
        for reach, tone, seed in ((6.4, 4, 1), (4.5, 3, 2), (2.9, 2, 3), (1.5, 1, 4)):
            top = reach + .45 * np.sin(x * 1.5 + seed * 2.2) + .22 * np.sin(x * 4.1 + seed)
            color = np.where((climb < top)[..., None], tint(SOAK[tone]), color)
            color = np.where(((climb < top) & (climb > top - .26))[..., None], tint(SOAK[tone]) * .55 + tint(SOAK[tone - 1]) * .45, color)
        return color * (1 - .05 * (threads(i, j, 12 + hand) < -.3))[..., None], None, True
    us, vs = np.linspace(0, 1, round(long * .7) + 1), np.linspace(-1, 1, 5)
    q += patch(('front', hand), corner, us, vs, paint)
    # The other side, and the two edges between them.
    q += patch(('back', hand), lambda u, v: corner(u, -v, 1), us, vs, lambda u, v: paint(u, -v))
    for v in (1, -1):
        q += patch(('edge', hand, v), lambda u, k, v=v: corner(u, v, (k > 0) == (v > 0)), us, (-1, 1), lambda u, k, v=v: paint(u, np.full(u.shape, v * .99)))
    r = np.random.default_rng(3 + hand)
    for n in range(7):
        v0, more = -1 + (n + .2) * 2 / 7, r.uniform(.35, 1.0)

        def thread(u, k, v0=v0, more=more):
            x, y, z = corner(1, v0 + .13 * k)
            return x + u * more * .12 * np.sin(n * 2.4), y + u * more - .05, z - .11
        dark = lambda u, k: (np.broadcast_to(tint(SOAK[0]), (*u.shape, 3)).copy(), None, True)
        q += patch(('thread', hand, n), thread, (0, 1), (0, 1), dark)
        q += patch(('daerht', hand, n), lambda u, k, t=thread: t(u, 1 - k), (0, 1), (0, 1), dark)
    return q


# ------------------------------------------------------------------------------------------------ ink

def curve(*knots):
    """A smooth curve through points of (place, value)."""
    x, y = np.array(knots, float).T
    m = np.gradient(y, x)

    def at(w):
        w = np.clip(w, x[0], x[-1])
        i = np.clip(np.searchsorted(x, w) - 1, 0, len(x) - 2)
        h = x[i + 1] - x[i]
        t = (w - x[i]) / h
        return (1 + 2 * t) * (1 - t) ** 2 * y[i] + t * (1 - t) ** 2 * h * m[i] + t * t * (3 - 2 * t) * y[i + 1] + t * t * (t - 1) * h * m[i + 1]
    return at


MIDDLE = curve((2, .35), (7, .1), (13, -.45), (18, -.35), (26, .25), (36, .1), (47, .1), (58, -.25), (74, .45))
WIDE = curve((2, 1.45), (5.5, 1.85), (10, 1.6), (15, 1.05), (19, 1.15), (26, 1.65), (33, 1.55), (42, 1.2), (50, 1.15), (60, 1.35), (74, 1.1))
DRY = curve((2, 0), (9, .05), (16, .34), (24, .30), (36, .48), (48, .66), (60, .80), (74, 1))
HAIRS = 12
COLUMNS = np.arange(4 * 14 + 1) * 19 / 14


def gap(k, w):
    """How far the ink on both sides of a line between two hairs has drawn back, from 0 to 1. The brush runs dry on its way."""
    n = .5 + .5 * float(ring_noise(w, 100 + k, (3, 10)))
    need = 1.06 - .80 * float(DRY(w))
    if k in (0, HAIRS):
        need -= .12 + .1 * smooth(6, 14, w)
    return float(smooth(need - .12, need + .16, n))


def stroke():
    r, q = np.random.default_rng(8), []
    lines = np.linspace(-1, 1, HAIRS + 1) + np.r_[0, r.uniform(-.045, .045, HAIRS - 1), 0]
    for k in range(HAIRS):
        a, b = lines[k], lines[k + 1]
        # A flat brush set down at a slant, and lifted hair by hair.
        first = 3.1 - .75 * (a + b) / 2 + r.uniform(-.25, .25)
        last = 73 - 4 * abs((a + b) / 2 + .2) - r.uniform(0, 9) * (k % 3 != 1)

        def corner(w, v, a=a, b=b, k=k):
            ends = min(1, ((w - first) / .9) ** .5 if w > first else 0) * float(smooth(last, last - 5, w))
            line, back = (a, gap(k, w)) if v < 0 else (b, -gap(k + 1, w))
            # What would be thinner than a hair is not there at all.
            left = 1 - (gap(k, w) + gap(k + 1, w)) / 2
            thin = max(0, left - .22) / .78 / max(left, .01) * ends
            middle = (a + gap(k, w) * (b - a) * .5 + b - gap(k + 1, w) * (b - a) * .5) / 2
            at = middle + (line + back * (b - a) * .5 - middle) * thin
            high = (1 - abs(line) ** 3) * (1 - .8 * abs(back)) * (.25 + .75 * ends)
            return w - 38, float(MIDDLE(w) + at * WIDE(w)), -max(0., high)

        def paint(w, v, a=a, b=b, k=k):
            line = a + (b - a) * (v + 1) / 2
            tone = marks(w, MIDDLE(w) + line * WIDE(w))
            shine = (np.abs(line + .55) < .1) & (np.sin(w * .9) + np.sin(w * .37 + 1) > -.4)
            return tone[..., None] * np.ones(3), shine[..., None] * tint(0xBFD8FF), False
        q += patch('ink', corner, np.r_[first, COLUMNS[(COLUMNS > first + .2) & (COLUMNS < last - .3)], last], (-1, 1), paint, lambda w, v, k=k: (k, face(w)))
    # Hairs that carry no ink here leave nothing to draw.
    return [t for t in q if max(abs(t[0][3][1] - t[0][0][1]), abs(t[0][2][1] - t[0][1][1])) > .03]


def marks(w, y):
    """Lines that the single hairs leave, along the stroke. 1 is full ink."""
    lane = np.floor(y * 4).astype(int) + 200
    r = np.random.default_rng(1)
    begin, long, much = r.uniform(0, 7, 400), r.uniform(.15, .45, 400), r.random(400)
    wave = np.sin(w * long[lane] + begin[lane]) + .5 * np.sin(w * long[lane] * 2.3 + 2 * begin[lane])
    return np.where((wave > .45) & (much[lane] < .7), .62, np.where(wave < -.8, .84, 1))


def drops():
    q = []
    for n, (w, y, r, long) in enumerate(((1.5, 1.25, .34, 1), (.75, .55, .17, 1), (12.4, 1.05, .30, 1.3), (14.6, 1.45, .19, 1.6), (17.4, 1.35, .36, 1.7), (20.6, -1.75, .20, 1.8), (22.6, -1.55, .30, 1.5),
                                         (40.4, -1.65, .24, 1.6), (62, 1.7, .26, 1.5), (74.4, -.75, .2, 1.5))):
        def corner(u, v):
            return w - 38 + u * r * long, y + v * r * max(.05, np.sqrt(1 - u * u)), -.5 * (1 - u * u) * (v == 0)
        q += patch(('drop', n), corner, (-1, -.6, 0, .6, 1), (-1, 0, 1), lambda u, v: (np.ones((*u.shape, 3)), None, False))
    return q


if __name__ == "__main__":
    pack(FOLDER + ".gz", band())
    pack(FOLDER + "-knot.gz", knot())
    pack(FOLDER + "-left.gz", tail(1, 17))
    pack(FOLDER + "-right.gz", tail(-1, 14))
    pack(FOLDER + "-stroke.gz", stroke() + drops(), polish=(.45, .25))
