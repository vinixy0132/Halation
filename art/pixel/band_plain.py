"""Three plain cloth headbands with one shape. Unlike the other bands they are bent sheets and not cubes, as cloth has no
steps. Lengths are half skin pixels. A sheet knows for every place on the cloth where that is, and its picture is lit by that."""
import sys
from bands import *

TEXEL = .125
# The band lies on a square with round corners: half a side without them, and their radius.
FLAT, BEND = 8.75, 2 / np.pi
AROUND = 8 * FLAT + 2 * np.pi * BEND
# Where the folds of the cloth are in the picture, counted in pixels from the upper edge.
UPPER, LOWER, HIGH = 10, 30, 38

# Dark to light, in steps that the file can tell apart, so that no step changes the hue.
NIGHT = np.array([(r, r + r // 9, r + 3 + r // 4) for r in range(6, 63, 3)]) // 3 * 3 / 255
CHALK = rgb(0x8B8C96, 0xAEAFB7, 0xCBCCD1, 0xDFDFE2, 0xECECEC, 0xF5F4F2, 0xFCFBF7)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def way(s, d):
    """A place around the head: s from the middle of the forehead to the left, d off the cloth."""
    s = (s + AROUND / 2) % AROUND - AROUND / 2
    side = 2 * FLAT + np.pi / 2 * BEND
    k = np.floor(s / side + .5)
    r = s - k * side
    turn = np.clip((np.abs(r) - FLAT) / BEND, 0, np.pi / 4) * np.sign(r)
    x = np.clip(r, -FLAT, FLAT) + (BEND + d) * np.sin(turn)
    z = -(FLAT + (BEND + d) * np.cos(turn))
    a = k * np.pi / 2
    return x * np.cos(a) - z * np.sin(a), x * np.sin(a) + z * np.cos(a)


# Creases that start at the knot: where they start and end from the upper to the lower edge, how long, how deep, how wide.
CREASES = {1: ((.18, .10, 11, .20, .10), (.42, .36, 19, .34, .10), (.62, .70, 13, .30, .09), (.84, .88, 8, .22, .09)),
           -1: ((.22, .16, 8, .24, .10), (.46, .55, 15, .34, .10), (.70, .80, 20, .30, .09), (.88, .93, 7, .18, .08))}


# Soft creases in the wide middle fold: from where to where, how deep, how wide.
TENSION = ((-9.5, .72, 4, .38, .13, .07), (3, .70, 13, .42, .10, .06), (-27, .40, -12, .66, .13, .07), (12, .36, 27, .62, .14, .07),
           (-20, .36, -9.5, .44, .09, .05))


def edges(s):
    """Upper edge, the two folds and the lower edge."""
    away = AROUND / 2 - np.abs(s)
    tight = 1 - smooth(0, 15, away)
    top = -13.15 + .10 * np.sin(s * .23 + 1) + .07 * np.sin(s * .61)
    low = -8.55 + .08 * np.sin(s * .19 + 2.4) + .06 * np.sin(s * .53 + 1)
    top, low = top + tight * (-12.45 - top), low + tight * (-9.75 - low)
    one = .265 + .035 * np.sin(s * .13 + .6) + .012 * np.sin(s * .47)
    # The lowest fold slips under the middle one at the left temple.
    two = .79 + .03 * np.sin(s * .11 + 2.2) + .012 * np.sin(s * .41) + .12 * np.exp(-((s - 13) / 6) ** 2)
    return top, top + (low - top) * one, top + (low - top) * two, low


def height(s, v):
    """How far down a place of the picture is and how far it stands off."""
    y = np.stack(np.broadcast_arrays(*edges(s)))
    at = np.array([0, UPPER, LOWER, HIGH])
    i = np.clip(np.searchsorted(at, v, 'right') - 1, 0, 2)
    f = (v - at[i]) / (at[i + 1] - at[i])
    down = np.take_along_axis(y, i[None], 0)[0] * (1 - f) + np.take_along_axis(y, i[None] + 1, 0)[0] * f
    # Each layer lies on the one below it and is round at its lower fold.
    off = np.choose(i, [np.interp(f, (0, .10, .3, .84, 1), (-.02, .16, .24, .30, .16)),
                        np.interp(f, (0, .2, .6, .93, 1), (-.06, -.02, .05, .09, -.02)),
                        np.interp(f, (0, .5, .85, 1), (-.20, -.16, -.16, -.30))])
    part = (down - y[0]) / (y[3] - y[0])
    away = AROUND / 2 - np.abs(s)
    for hand, lines in CREASES.items():
        for start, end, long, deep, wide in lines:
            t = np.clip(away / long, 0, 1)
            middle = start + (end - start) * t
            much = 1.35 * deep * (1 - t) ** 1.1 * np.exp(-((part - middle) / (wide * (1 + .5 * t))) ** 2)
            off = off + np.where((s >= 0) == (hand > 0), much, 0)
    for a, pa, b, pb, deep, wide in TENSION:
        t = np.clip((s - a) / (b - a), 0, 1)
        off = off + deep * np.sin(np.pi * t) * np.exp(-((part - pa - (pb - pa) * t) / wide) ** 2) * (i == 1)
    # The cloth rises where it runs into the knot.
    off = off + .75 * (1 - smooth(0, 4, away)) * np.sin(np.pi * np.clip(part, 0, 1)) ** .5
    return down, off


def band(s, v):
    y, d = height(s, v)
    x, z = way(s, d)
    return np.stack([x, y, z], -1)


class Mesh:
    def __init__(self):
        self.points, self.normals, self.quads = {}, 0, []

    def point(self, p):
        return self.points.setdefault(tuple(np.round(np.asarray(p) * SCALE).astype(int)), len(self.points))

    def sheet(self, at, us, vs, art, flip=False):
        """at has a point for each pair of us and vs, and art a picture with a pixel for each step between them."""
        n = self.normals
        self.normals += len(us) * len(vs)
        name = lambda i, j: n + i * len(vs) + j
        for i in range(len(us) - 1):
            for j in range(len(vs) - 1):
                around = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
                look = np.swapaxes(art[us[i] - us[0]:us[i + 1] - us[0], vs[j] - vs[0]:vs[j + 1] - vs[0]], 0, 1)
                if flip:
                    around, look = [around[k] for k in (1, 0, 3, 2)], look[:, ::-1]
                v = [self.point(at[a]) for a in around]
                if len(set(v)) > 2:
                    self.quads.append((v, [name(*a) for a in around], look))

    def save(self, path):
        used = {k: i for i, k in enumerate(sorted({k for _, n, _ in self.quads for k in n}))}
        order = sorted(range(len(self.quads)), key=lambda i: -self.quads[i][2].shape[0])
        area = sum(q[2].shape[0] * q[2].shape[1] for q in self.quads)
        wide = max(16, int(np.sqrt(area) * 1.03) + 2, max(q[2].shape[1] for q in self.quads))
        x = y = row = 0
        place = {}
        for i in order:
            h, w = self.quads[i][2].shape[:2]
            if x + w > wide:
                x, y, row = 0, y + row, 0
            place[i] = (x, y, w, h)
            x, row = x + w, max(row, h)
        p = np.array(list(self.points))
        out = [struct.pack('>HHHHHb', wide, y + row, len(p), len(used), len(self.quads), 0)]
        out += [np.clip(p[:, a], -32767, 32767).astype('>i2').tobytes() for a in range(3)]
        out += [struct.pack('>10H2B', *v, *(used[k] for k in n), *place[i]) for i, (v, n, _) in enumerate(self.quads)]
        pics = [np.round(np.clip(q[2], 0, 1) * 85).astype(int) for q in self.quads]
        planes = [[t[..., 1] for t in pics], [t[..., 0] - t[..., 1] for t in pics], [t[..., 2] - t[..., 1] for t in pics], [np.ones(t.shape[:2], int) for t in pics]]
        for plane in planes:
            for a in plane:
                l, o, b = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
                l[:, 1:], o[1:], b[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
                guess = np.maximum(np.minimum(l, o), np.minimum(np.maximum(l, o), l + o - b))
                guess[0], guess[:, 0] = l[0], o[:, 0]
                out.append(((a - guess) & 255).astype(np.uint8).tobytes())
        raw = gzip.compress(b"".join(out), 9, mtime=0)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "wb") as f:
            f.write(raw)
        print(f"{os.path.basename(path)}: {len(self.quads)} quads, {len(p)} points, picture {wide} x {y + row}, {len(raw) // 1024} kB, "
              f"from {(p.min(0) / SCALE).round(1).tolist()} to {(p.max(0) / SCALE).round(1).tolist()}")


def spread(a, r):
    """Soft average over r pixels to each side."""
    for axis in (0, 1):
        q = np.pad(a, [(r, r) if k == axis else (0, 0) for k in (0, 1)], 'edge')
        a = sum(np.roll(q, k, axis) for k in range(-r, r + 1)) / (2 * r + 1)
        a = a[r:-r] if axis == 0 else a[:, r:-r]
    return a


def lit(form, us, vs, out, up=(0, -1, 0)):
    """How light each pixel of a sheet is, from 0 to 1. out is the direction away from what it lies on."""
    u, v = np.meshgrid((np.arange(us[0], us[-1]) + .5), (np.arange(vs[0], vs[-1]) + .5), indexing='ij')
    e = .9
    a, b = form(u + e, v) - form(u - e, v), form(u, v + e) - form(u, v - e)
    n = np.cross(a, b)
    n /= np.maximum(1e-9, np.linalg.norm(n, axis=-1, keepdims=True))
    way_out = out(u, v)
    n *= np.sign((n * way_out).sum(-1, keepdims=True) + 1e-9)
    return .60 * (n * way_out).sum(-1) + .62 * (n @ np.array(up, float)), u, v


def tone(colors, t, mixed=True):
    """The colour for how light a place is, mixed or the nearest one."""
    t = np.clip(t, 0, 1) * (len(colors) - 1)
    t = t if mixed else np.round(t)
    return np.stack([np.interp(t, np.arange(len(colors)), colors[:, k]) for k in range(3)], -1)


def twill(s, v):
    """1 on the fine slanted lines of a dense weave."""
    return (np.floor(s / TEXEL + .01).astype(int) + np.floor(v / TEXEL + .01).astype(int)) % 4 < 2


def hem(s, v, part):
    """1 on the small stitches of the hems."""
    x, y = np.floor(s / TEXEL + .01).astype(int), np.floor(v / TEXEL + .01).astype(int)
    row = y == UPPER - 4 if part == 'band' else (y == 3) | (y == ACROSS - 4) if part in TAILS or part == 'inside' else y < 0
    return row & (x % 4 < 3)


def black(t, s, v, part):
    return tone(NIGHT, .06 + .62 * t - .035 * twill(s, v) + .07 * hem(s, v, part), False)


def white(t, s, v, part):
    return tone(CHALK, .22 + .84 * t - .06 * twill(s, v) - .16 * hem(s, v, part))


# The print of the paisley one. A drop with a bent tip and a small flower.
DROP = [".................##...", ".............##...##..", ".............##...#.#.", "...#######........#.#.", "..##.....###.....#..#.", ".#...###....#####...#.",
        ".#..#####.......##..#.", "#..##...#####.####..#.", "#..#..#..########..#..", "#..##...########..##..", "#...###########...#...", ".#...########...##....",
        ".##............##.....", "...##.......###.......", ".....#######.........."]
FLOWER = ["...#...", "..###..", ".#.#.#.", "###.###", ".#.#.#.", "..###..", "...#..."]


def stamp(rows, x, y):
    """Whether a place is on a small picture that has its middle at 0, 0."""
    marks = np.pad(np.array([[k == '#' for k in r] for r in rows]), 1)
    h, w = marks.shape
    i, j = np.floor(x + w / 2).astype(int), np.floor(y + h / 2).astype(int)
    return marks[np.clip(j, 0, h - 1), np.clip(i, 0, w - 1)]


def pattern(x, y):
    """The print between the borders, the same on both sides of x = 0. x and y are in pixels, y from the middle."""
    x = np.abs(x)
    n = np.floor(x / 37)
    a, up = x - n * 37, np.where(n % 2 == 0, 1, -1)
    b = np.minimum(a, 37 - a)
    return stamp(DROP, a - 18.5, y * up) | stamp(FLOWER, b, y) | (np.hypot(b, np.abs(y) - 7) < .9)


def paisley(t, s, v, part):
    x, y = s / TEXEL, v / TEXEL
    border = np.zeros(t.shape)
    if part == 'band':
        ink = pattern(x, y - (UPPER + LOWER) / 2) & (y > UPPER) & (y < LOWER)
        border = .85 * ((np.floor(y) == 2) | (np.floor(y) == HIGH - 3))
        border += .55 * (((np.abs(y - 6) < 1) | (np.abs(y - 33) < 1)) & (np.abs(np.abs(x) % 6 - 3) < 1))
    elif part == 'knot':
        ink = pattern(y * .97 + x * .26 + 3, x * .97 - y * .26 - 21)
    elif part == 'lip':
        ink = border > 0
    else:
        ink = pattern(x + 9, y - ACROSS / 2) & (np.abs(y - ACROSS / 2) < 9)
        border = .85 * ((np.floor(y) == 1) | (np.floor(y) == ACROSS - 2))
    # Less of it comes through to the other side.
    much = np.maximum(ink * .94, border)[..., None] * (.4 if part == 'inside' else 1)
    return black(t, s, v, 'print') * (1 - much) + white(t - .05, s, v, 'print') * much


def make_band(paint):
    m = Mesh()
    n = int(round(AROUND / TEXEL))
    half = [0, 14, 28, 42, 56, 70, 74, 78, 94, 110, 128, 146, 164, 182, 200, 218, 222, 226, 234, 242, 250, 258, 266, 274, 282, 290, 296]
    us = [-k for k in half[:0:-1]] + half
    real = lambda u, v: band(u * TEXEL, v)
    around = lambda u, v: np.stack([way(u * TEXEL, 1)[0] - way(u * TEXEL, 0)[0], u * 0, way(u * TEXEL, 1)[1] - way(u * TEXEL, 0)[1]], -1)
    layers = ([0, 1, 3, 8, 10], [10, 14, 18, 22, 26, 29, 30], [30, 34, 37, 38])
    small = 1e-6
    for vs in layers:
        low, high = vs[0] + small, vs[-1] - small
        inside = lambda u, v: real(u, np.clip(v, low, high))
        light, u, v = lit(inside, us, vs, around)
        off = height(u * TEXEL, v)[1]
        light = light + .9 * (off - spread(off, 6))
        # The layer above throws a soft shadow.
        light = light - (vs[0] > 0) * .26 * np.exp(-(v - vs[0]) / 2.2)
        art = paint(light, u * TEXEL, v * TEXEL, 'band')
        g = np.array([[inside(np.float64(a), np.float64(b)) for b in vs] for a in us])
        m.sheet(g, us, vs, art)
        if vs[-1] < HIGH:
            under = np.array([[inside(np.float64(a), np.float64(vs[-1])), real(np.float64(a), np.float64(vs[-1] + small))] for a in us])
            m.sheet(under, us, [0, 1], art[:, -1:] * .45)
    # From the edges in to the head, so that nobody looks behind the cloth.
    for v, flip in ((small, True), (HIGH - small, False)):
        edge = np.array([real(np.float64(a), np.float64(v)) for a in us])
        side = np.maximum(np.abs(edge[:, 0]), np.abs(edge[:, 2]))[:, None]
        back = edge * np.where(np.arange(3) == 1, 1, 8.04 / side) + (0, .25 if flip else -.25, 0)
        art = paint(np.full((n, 1), .30 if flip else -.25), (np.arange(us[0], us[-1]) + .5)[:, None] * TEXEL, np.full((n, 1), v), 'lip')
        m.sheet(np.stack([edge, back], 1), us, [0, 1], art, flip)
    knot(m, paint)
    return m


def loop(u, v):
    """The cloth that goes over the knot, down it and across it. It is wide in front and drawn in where it goes under."""
    a, b = (u / 52 - .5) * np.radians(196), v / 24 * 2 - 1
    wide = 1.62 - .50 * np.abs(np.sin(a)) ** 3
    # Its creases run together towards the upper left.
    folds = .21 * np.cos(b * 6.4 + 1.1 + .7 * np.sin(a)) + .09 * np.cos(b * 11 - 1 - .8 * np.sin(a))
    r = 1 + .5 * folds - .52 * np.abs(b) ** 4.5
    flat = np.sign(np.sin(a)) * np.abs(np.sin(a)) ** .8
    x = b * wide + .42 * np.sin(a) + .10
    y = -11.05 + 1.62 * flat * (.9 + .1 * r) * (1 - .16 * np.abs(b) ** 4) + .12 * b
    z = 9.55 + 1.45 * np.sign(np.cos(a)) * np.abs(np.cos(a)) ** .75 * r
    return np.stack(np.broadcast_arrays(x, y, z), -1)


def knot(m, paint):
    us, vs = [0, 6, 12, 17, 22, 26, 30, 35, 40, 46, 52], [0, 2, 5, 8, 11, 14, 17, 20, 22, 24]
    middle = np.array([.1, -11.05, 9.3])
    light, u, v = lit(loop, us, vs, lambda u, v: (lambda d: d / np.linalg.norm(d, axis=-1, keepdims=True))(loop(u, v) - middle))
    light = light - .22 * (np.abs(v / 12 - 1) ** 4) + .05
    g = np.array([[loop(np.float64(a), np.float64(b)) for b in vs] for a in us])
    m.sheet(g, us, vs, paint(light, u * TEXEL, v * TEXEL, 'knot'), flip=True)
    # Its sides reach down to the band.
    for j, flip in ((0, False), (24, True)):
        edge = np.array([loop(np.float64(a), np.float64(j)) for a in us])
        deep = edge * (.8, 1, 0) + (0, 0, 9.3) + (edge - middle) * (0, -.3, 0)
        m.sheet(np.stack([edge, deep], 1), us, [0, 2], paint(np.full((52, 2), .05), u[:, :2] * TEXEL, v[:, :2], 'lip'), flip)


# The left end and the right one: how long, how slanted the cut is, where the lengthwise fold is.
TAILS = {'left': (18.5, .55, .64), 'right': (14, -.75, .36)}
ACROSS = 24


def tail_form(long, slant, fold):
    """Seen from behind: the cloth is folded over along a line that runs down it, layer 1 lies on layer 0. Layer -1 is the front."""
    rows = int(round(long / TEXEL))

    def form(u, v, layer):
        t, line = u / rows, fold + (.10 if fold > .5 else -.10) * u / rows
        crease = int(round(fold * ACROSS))
        b = np.where(v < crease, v / crease * line, line + (v - crease) / (ACROSS - crease) * (1 - line))
        near = np.exp(-t * long / 3.2)
        wide = 3.0 + .4 * t - 2.15 * near
        x = (b - .5) * wide + .14 * np.sin(t * 5 + fold * 9) * t
        y = t * long + smooth(.72, 1, t) * slant * (b - .5) * wide
        round_ = np.sin(np.pi * np.clip(b, 0, 1))
        if layer < 0:
            z = -.12 * round_ ** .5
        else:
            c = b / line if fold > .5 else (1 - b) / (1 - line)
            z = np.interp(c, (0, .12, .5, .86, 1), (0, .13, .15, .24, .13)) if layer else np.interp((c - 1) / (1 / max(fold, 1 - fold) - 1), (0, .4, .85, 1), (.0, .05, .07, 0))
            z = z + (.34 * near + .05) * np.cos((b - .5) * 10 + 1.2 * t) * round_ + .07 * np.sin(b * 9 - t * 7) * round_ * t
        return np.stack(np.broadcast_arrays(x, y, z), -1)
    return form, rows


def make_tail(side, paint):
    long, slant, fold = TAILS[side]
    m = Mesh()
    steps = max(1, int(round(long / 1.25)))
    form, rows = tail_form(long, slant, fold)
    us = [int(round(rows * k / steps)) for k in range(steps + 1)]
    crease = int(round(fold * ACROSS))
    first, second = [0, 2, 4, 8, 12, 14, 15], [15, 18, 22, 24]
    if crease != 15:
        first, second = [0, 2, 6, 9], [9, 10, 12, 16, 20, 22, 24]
    keep = 1 if crease == 15 else 0
    line = []
    for vs, layer in ((first, keep), (second, 1 - keep), ([0, 2, 8, 16, 22, 24], -1)):
        out = 1 if layer >= 0 else -1
        at = lambda u, v: form(u, np.clip(v, vs[0], vs[-1]), layer)
        light, u, v = lit(at, us, vs, lambda u, v: np.broadcast_to((0, 0, out), (*u.shape, 3)), (-.7, -.2, 0))
        z = at(u, v)[..., 2] * out
        light = light + .8 * (z - spread(z, 4)) - .3 * np.exp(-u / 8) - .1 * (layer < 0)
        if layer == 0:
            light = light - .22 * np.exp(-np.abs(v - crease) / 2.2)
        g = np.array([[at(np.float64(a), np.float64(b)) for b in vs] for a in us])
        art = paint(light, u * TEXEL, v * TEXEL, side if layer >= 0 else 'inside')
        m.sheet(g, us, vs, art, flip=out > 0)
        if layer >= 0:
            line.append(g[:, -1 if vs is first else 0])
            if layer:
                dark = art[:, [-1 if vs is first else 0]] * .6
    m.sheet(np.stack(line, 1), us, [0, 1], dark, flip=True)
    # Loose threads at the cut.
    r = np.random.default_rng(5 if side == 'left' else 9)
    for b in np.sort(r.choice(np.arange(1, 40), 20, False)) / 40 * ACROSS:
        p = form(np.float64(rows), b, -1)
        size, lean = r.uniform(.15, .55) + .3 * (r.random() < .15), r.uniform(-.12, .12)
        g = np.array([[p + (dx + lean * k, size * k - .1 * (k == 0), 0) for k in (0, 1)] for dx in (0, .09)])
        art = paint(np.full((1, 2), .35), np.full((1, 2), long), np.full((1, 2), 1.5), 'lip')
        m.sheet(g, [0, 1], [0, 2], art)
        m.sheet(g, [0, 1], [0, 2], art, flip=True)
    return m


BANDS = {'black': black, 'white': white, 'paisley': paisley}

if __name__ == "__main__":
    for name in sys.argv[1:] or BANDS:
        path = f"../../core/src/main/resources/vista/sculpts/px-band-{name}"
        make_band(BANDS[name]).save(path + ".gz")
        for side in TAILS:
            make_tail(side, BANDS[name]).save(f"{path}-{side}.gz")
