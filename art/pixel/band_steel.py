"""A brow guard forged like a blade, laced scales behind the temples and dark cloth with steel tips. Unlike the bands made of
cubes this one is laid out as sheets of points, because steel only shines like steel when its bevels really lean."""
from living import *

HALF, ROUND = 9.5, 1.2
STRAIGHT, TURN = HALF - ROUND, ROUND * np.pi / 2
QUARTER = 2 * STRAIGHT + TURN


def way(s, out):
    """The place s units around the head from the middle of the forehead towards +x, and out units off the cloth."""
    s, out = np.broadcast_arrays(np.asarray(s, float), np.asarray(out, float))
    side = np.floor((s + STRAIGHT) / QUARTER)
    r = s + STRAIGHT - side * QUARTER
    a = np.clip((r - 2 * STRAIGHT) / ROUND, 0, np.pi / 2)
    x = np.minimum(r, 2 * STRAIGHT) - STRAIGHT + (ROUND + out) * np.sin(a)
    z = -STRAIGHT - (ROUND + out) * np.cos(a)
    turn = side * np.pi / 2
    c, n = np.cos(turn), np.sin(turn)
    return x * c - z * n, x * n + z * c


def wrap(s, y, out):
    s, y, out = np.broadcast_arrays(*(np.asarray(k, float) for k in (s, y, out)))
    x, z = way(s, out)
    return np.stack([x, y, z], -1)


class Mesh:
    """Bent sheets with a picture on them. Each patch says which way is outside, how round it is and how much it reflects."""

    def __init__(self):
        self.quads, self.patches = [], 0

    def sheet(self, p, look, away, smooth="", glow=None, polish=(0, 0)):
        """p has rows and columns of points, look the picture for all of it. smooth is u, v or both: where the light runs on."""
        rows, cols = p.shape[0] - 1, p.shape[1] - 1
        h, w = look.shape[0] // rows, look.shape[1] // cols
        glow = np.zeros_like(look) if glow is None else glow
        self.patches += 1
        for j in range(rows):
            for i in range(cols):
                spots = [(j, i), (j, i + 1), (j + 1, i + 1), (j + 1, i)]
                at = np.array([p[k] for k in spots])
                part = [k[j * h:(j + 1) * h, i * w:(i + 1) * w] for k in (look, glow)]
                keys = [(self.patches, b if "v" in smooth else -1 - j, a if "u" in smooth else -1 - i) for b, a in spots]
                n = np.cross(at[2] - at[0], at[3] - at[1])
                if np.linalg.norm(n) < 1e-6:
                    continue
                middle = at.mean(0)
                if n @ (away(middle) if callable(away) else np.asarray(away, float)) < 0:
                    at, keys = at[[1, 0, 3, 2]], [keys[k] for k in (1, 0, 3, 2)]
                    part = [k[:, ::-1] for k in part]
                self.quads.append((at, keys, part, polish))

    def save(self, name):
        points, normals, quads = {}, {}, []
        for at, keys, part, polish in self.quads:
            v = [points.setdefault(tuple(np.round(p * SCALE).astype(int)), len(points)) for p in at]
            quads.append((v, [normals.setdefault(k, len(normals)) for k in keys], part, polish))
        order = sorted(range(len(quads)), key=lambda i: -quads[i][2][0].shape[0])
        area = sum(q[2][0].shape[0] * q[2][0].shape[1] for q in quads)
        wide = max(16, int(np.sqrt(area) * 1.03) + 2, max(q[2][0].shape[1] for q in quads))
        x = y = row = 0
        place = {}
        for i in order:
            h, w = quads[i][2][0].shape[:2]
            if x + w > wide:
                x, y, row = 0, y + row, 0
            place[i] = (x, y, w, h)
            x, row = x + w, max(row, h)
        lit = any(q[2][1].any() for q in quads)
        p = np.array(list(points))
        out = [struct.pack('>HHHHHb', wide, y + row, len(p), len(normals), len(quads), lit)]
        out += [p[:, a].astype('>i2').tobytes() for a in range(3)]
        out += [struct.pack('>10H2B', *q[0], *q[1], *place[i]) for i, q in enumerate(quads)]
        for which in (0, 1) if lit else (0,):
            pics = [np.round(np.clip(q[2][which], 0, 1) * 85).astype(int) for q in quads]
            planes = [[t[..., 1] for t in pics], [t[..., 0] - t[..., 1] for t in pics], [t[..., 2] - t[..., 1] for t in pics]]
            if which == 0:
                planes.append([np.ones(t.shape[:2], int) for t in pics])
            for plane in planes:
                for a in plane:
                    l, o, b = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
                    l[:, 1:], o[1:], b[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
                    guess = np.maximum(np.minimum(l, o), np.minimum(np.maximum(l, o), l + o - b))
                    guess[0], guess[:, 0] = l[0], o[:, 0]
                    out.append(((a - guess) & 255).astype(np.uint8).tobytes())
        if any(q[3][0] for q in quads):
            # First what is its own colour in it for every quad, then how much it reflects, once for each corner.
            out += [bytes(round(q[3][1] * 255) for q in quads), bytes(round(q[3][0] * 255) for q in quads) * 4]
        raw = gzip.compress(b"".join(out), 9, mtime=0)
        os.makedirs(FOLDER, exist_ok=True)
        with open(f"{FOLDER}/px-band-steel{name}.gz", "wb") as f:
            f.write(raw)
        print(f"steel{name}: {len(quads)} quads, {len(p)} points, picture {wide} x {y + row}, {len(raw) // 1024} kB, "
              f"from {(p.min(0) / SCALE).round(1).tolist()} to {(p.max(0) / SCALE).round(1).tolist()}")


FOLDER = "../../core/src/main/resources/vista/sculpts"
STEEL = rgb(0x070D1E, 0x0B1730, 0x12264A, 0x1E4074, 0x3767A4, 0x6B9BD0, 0xA9CCEC, 0xEAF5FF)
CLOTH = rgb(0x05070F, 0x090E1E, 0x0E162E, 0x162245, 0x203260, 0x2F4785)
SILK = rgb(0x060A18, 0x0E1A3A, 0x1A2E5E, 0x264489, 0x3963B8)
CORD = rgb(0x1746B0)[0]
FINE = 4


def ramped(tone, colors):
    return colors[np.clip((tone * len(colors)).astype(int), 0, len(colors) - 1)]


def outward(p):
    """Away from the head on all four sides."""
    x, z = p[0], p[2]
    return np.array([np.sign(x) * max(0, abs(x) - 8), 0, np.sign(z) * max(0, abs(z) - 8)])


def bevels(m, s, lines, paint, polish=(0, 0), away=outward, light=None, high=None):
    """Lays strips between lines around the head. Each line is y and out at every place of s, paint gets the number of the strip,
    s and how far down it from 0 to 1 for each pixel. light is a second mesh of the same form for what the light finds there."""
    wide = max(1, int(round(abs(s[1] - s[0]) * FINE)))
    along = np.concatenate([a + (b - a) * (np.arange(wide) + .5) / wide for a, b in zip(s, s[1:])])
    for k, (a, b) in enumerate(zip(lines, lines[1:])):
        p = np.stack([wrap(s, *a), wrap(s, *b)])
        tall = high or max(1, int(round(np.linalg.norm(p[1] - p[0], axis=-1).max() * FINE)))
        u, v = np.meshgrid(along, (np.arange(tall) + .5) / tall)
        if k == 0 and np.mean(b[1] - a[1]) > .3:
            face = lambda q: np.array([0, -1, 0]) + .01 * outward(q)
        elif k == len(lines) - 2 and np.mean(a[1] - b[1]) > .3:
            face = lambda q: np.array([0, 1, 0]) + .01 * outward(q)
        else:
            face = away
        look, shine = paint(k, u, v)
        m.sheet(p, look, face, "u", polish=polish)
        if light is not None:
            light.sheet(p, np.repeat(shine[..., None], 3, -1), face, "u")


def full(s, k):
    return np.full(len(s), float(k))


def tones(u, k):
    return np.full(u.shape, float(k))


def hamon(s):
    """How far down the edge the temper line runs: a long slow wave, on which round teeth swell up and calm down again."""
    teeth = np.abs(np.cos(s * 1.05 + .7 * np.sin(s * .43 + 1))) ** .7
    return .50 + .11 * np.sin(s * .37 + 2.2) - .26 * teeth * (.35 + .65 * np.sin(s * .21 + .9) ** 2)


END, COLLAR = 14.4, 1.8


def shape(s):
    """Top, height, how far it stands off and how much more it does in the middle, where the steel comes to a ridge."""
    far = np.abs(s) / END
    return -13.55 + .4 * far ** 2, 4.6 - 1.1 * far ** 1.8, .68 - .10 * far ** 2, .25 * np.clip(1 - np.abs(s) / 8.0, 0, 1)


def guard(m, light, temper):
    s = np.linspace(-END, END, 49)
    top, high, thick, crest = shape(s)
    low, back = top + high, full(s, -.2)
    lines = [(top, back), (top, .7 * thick + crest * .8), (top + .6, 1.05 * thick + crest), (top + high * .44, 1.35 * thick + crest),
             (top + high * .49, 1.33 * thick + crest), (low - .25, .72 * thick + crest * .8), (low, .5 * thick + crest * .7), (low, back)]

    def paint(k, u, v):
        far = np.abs(u) / END
        # The grain of folded steel: a few long threads that swing together and break off now and then.
        fold = sum((np.floor(v * 9) == np.floor(9 * (h + .07 * np.sin(u * .5 + 5 * h)))) & (np.sin(u * .45 + 9 * h) > -.2) for h in (.18, .82))
        if k == 2:
            # Dark and mirror smooth, with the grain of the folded steel and one groove, as in the back of a blade.
            row = np.floor(v * 8)
            groove = np.where(np.abs(u) < 10.5, (row == 3) + 2 * (row == 4), 0)
            tone = np.where(groove == 1, .05, np.where(groove == 2, .42, .30 - .10 * (v > .55) + .09 * fold))
            return ramped(tone, STEEL), np.where(groove == 1, .15, np.where(groove == 2, 1, .62 + .3 * fold))
        if k == 4:
            line = hamon(u)
            tone = np.where(v < line - .10, .32, np.where(v < line, .56, np.where(v < line + .11, .97, np.where(v < line + .24, .80, .70))))
            return ramped(tone, STEEL), np.where(v < line, .6, np.where(v < line + .11, 1, .5))
        tone, shine = {0: (.33, .5), 1: (np.where(v < .5, .56, .84), 1), 3: (.85, 1), 5: (.99, 1), 6: (.15, .1)}[k]
        return ramped(tone * np.ones_like(u), STEEL), tones(u, shine)
    bevels(m, s, lines, paint, (.85, .5), light=light)

    def along(k, u, v):
        d = v - hamon(u) - .055
        return ramped(tones(u, 0), STEEL), np.where(np.abs(d) < .09, 1, np.where(d > 0, .45 - .4 * d, 0))
    bevels(Mesh(), s, lines[4:6], along, light=temper)


def ring(m, light, hand, a, b, y0, y1, out, bright, filed=False):
    """A fitting that goes around the band from a to b, with a bevel along both sides."""
    s = hand * np.linspace(a, b, 3)
    lines = [(full(s, y0), full(s, -.2)), (full(s, y0), full(s, out - .35)), (full(s, y0 + .35), full(s, out)),
             (full(s, y1 - .35), full(s, out)), (full(s, y1), full(s, out - .35)), (full(s, y1), full(s, -.2))]

    def paint(k, u, v):
        tone = {0: .5, 1: .9, 2: bright - .12 * v, 3: .45, 4: .15}[k] * np.ones_like(u)
        if k == 2 and filed:
            tone = tone - .16 * ((np.floor(np.abs(u) * 4) + np.floor(v * 14)) % 4 == 0)
        return ramped(tone, STEEL), tones(u, .9 if k in (1, 2) else .5)
    bevels(m, s, lines, paint, (.85, .4), light=light)
    ys = np.array([[y0, y0 + .35, y1 - .35, y1]]).T
    rim = np.array([[out - .35, out, out, out - .35]]).T
    for e, step in ((a, -.1), (b, .1)):
        p = np.concatenate([wrap(np.full((4, 1), e * hand), ys, np.full((4, 1), -.2)), wrap(np.full((4, 1), e * hand), ys, rim)], 1)
        to = np.array(way((e + step) * hand, 0)) - np.array(way(e * hand, 0))
        m.sheet(p, np.broadcast_to(STEEL[3], (3, 1, 3)), (to[0], 0, to[1]), polish=(.8, .5))


def fittings(m, light, hand):
    """Two steps of steel between the blade and the grip, and a narrow ring where the grip ends."""
    top, high, _, _ = (float(k[0]) for k in shape(np.array([END])))
    ring(m, light, hand, END - .5, END + COLLAR, top, top + high, 1.0, .52, True)
    ring(m, light, hand, END + COLLAR - .1, END + COLLAR + .6, top - .2, top + high + .2, 1.2, .74)
    ring(m, light, hand, GRIP + 4 * WOUND - .2, GRIP + 4 * WOUND + .45, -13.35, -8.6, 1.0, .66)


GRIP, WOUND, KNOT = END + COLLAR + .5, 3.75, QUARTER * 2


def gathered(s):
    """0 where the cloth lies flat, 1 where the knot holds it together."""
    return np.clip((np.abs(s) - (KNOT - 4.9)) / 3.6, 0, 1) ** 1.5


def cloth(m):
    edge = GRIP + 4 * WOUND
    top, low = -13.3, -8.7
    rows = [0, .10, .16, .33, .5, .67, .84, .90, 1]
    lift = [.10, .22, .02, .06, .08, .06, .02, .22, .10]

    def paint(k, u, v):
        tone = {0: .5, 1: .85, 2: .15, 7: .5, 8: .62, 9: .1}.get(k)
        tone = .42 + .10 * np.sin(k * 2.4 + 1) * gathered(u) if tone is None else tones(u, tone)
        return ramped(tone, CLOTH), tones(u, 0)

    # Only the corners and the folds need many small pieces.
    corner = [np.linspace(q * QUARTER + STRAIGHT, q * QUARTER + STRAIGHT + TURN, 5) for q in range(-2, 2)]
    flat = [np.linspace(a[-1], b[0], 2) for a, b in zip(corner, corner[1:])]
    ends = [np.linspace(-KNOT, -edge, 9), np.linspace(-edge, corner[0][0], 2), np.linspace(corner[-1][-1], edge, 2), np.linspace(edge, KNOT, 9)]
    for s in corner + flat + ends:
        g = gathered(s)
        high = low - top - 2.1 * g
        ply = [.45 * g * np.sin(k * 2.4 + 1) + .35 * g for k in range(len(rows))]
        at = [(top + 1.1 * g + high * r, l + p) for r, l, p in zip(rows, lift, ply)]
        bevels(m, s, [(at[0][0] + .1, full(s, -.45))] + at + [(at[-1][0] - .1, full(s, -.45))], paint)


def grip(m, light, hand):
    """Flat cord wound crosswise over the band. Where it leaves a gap, polished steel shows."""
    turns = 4
    s = hand * (GRIP + np.arange(turns * 4 + 1) * WOUND / 4)
    ys = np.linspace(0, 1, 5)
    top, low = -13.0, -8.95
    q = np.arange(turns * 4 + 1) % 4 / 4
    # Highest where the cords cross, lowest in the gaps.
    d = lambda y: np.abs(q - .5) * 2 + abs(y - .5) * 2
    out = [np.where(d(y) < .3, .42, .55 + .40 * np.clip(d(y) - .5, 0, .6)) * (1 - .25 * abs(y - .5) * 2) for y in ys]
    lines = [(full(s, top), full(s, 0))] + [(full(s, top + (low - top) * y), o) for y, o in zip(ys, out)] + [(full(s, low), full(s, 0))]

    def paint(k, u, v):
        i = np.floor((np.abs(u) - GRIP) * 16 / WOUND + .01).astype(int)
        j = np.clip(k - 1, 0, 3) * 4 + np.floor(v * 4).astype(int)
        slants = (i + j + 1) % 16, (i - j) % 16
        up, down = (np.minimum(n, 16 - n) for n in slants)
        in_up, in_down = up > 4, down > 4
        # Which of the two cords lies on top changes from crossing to crossing.
        first = ((i + 8) // 16 + (np.abs(j - 7.5) > 4)) % 2 == 0
        first = in_up & (first | ~in_down)
        across = np.where(first, up, down)
        tone = np.where(across == 5, .10, np.where(first, .52, .42) + .2 * np.where(first, slants[0] == 6, slants[1] == 10))
        a, b = (i % 16) - 7.5, j - 7.5
        gap = ~in_up & ~in_down
        steel = gap & (np.abs(a) + np.abs(b) < 5)
        stud = np.where((np.abs(a) < 1) & (b < 0) & (b > -2), .97, np.where(b < 0, np.where(a < 0, .80, .64), np.where(a < 0, .54, .40)))
        look = np.where(gap[..., None], np.where(steel[..., None], ramped(stud, STEEL), CLOTH[0]), ramped(tone, SILK))
        if k in (0, 5):
            look, steel = ramped(tones(u, .7 if k == 0 else .1), SILK), steel & False
        return look, steel * 1.0
    bevels(m, s, lines, paint, (.25, .4), light=light, high=4)


def knot(m):
    """One end of the cloth goes over the others and holds them."""
    a = np.linspace(-1.75, 1.75, 11)
    mid = np.array([0, -11.0, 10.0])
    w0, w1, tall, deep, lean = -1.7, 1.7, 1.95, 1.55, .16
    cols = np.array([w0, w0 * .82, w0 * .25, w1 * .30, w1 * .82, w1])
    swell = np.array([-.35, .05, -.10, .12, .05, -.35])
    p = np.array([[mid + (x * (1 + .10 * np.sin(t) ** 2) + lean * t * 1.2, tall * np.sin(t) * 1.0, (deep + h) * max(np.cos(t), -.2)) for x, h in zip(cols, swell)] for t in a])
    i, j = np.meshgrid(np.arange(20), np.arange(40))
    tone = .55 - .35 * ((i == 7) | (i == 13)) + .20 * ((i == 8) | (i == 14)) - .2 * (j > 28)
    look = np.where(((i == 1) | (i == 18))[..., None], CORD, ramped(tone, CLOTH))
    m.sheet(p, look, lambda q: q - mid, "v")
    for x, side in ((0, -1), (-1, 1)):
        rim = p[:, [x]]
        inner = rim * np.array([1, 0, 0]) + np.array([-side * .3, 0, 0]) + (rim - mid) * np.array([0, .7, .7]) + mid * np.array([0, 1, 1])
        m.sheet(np.concatenate([inner, rim], 1), np.broadcast_to(CLOTH[0], (10, 1, 3)), (side, 0, 0), "v")


def tail(m, hand, long):
    """A strip with a fold down its middle. The end is weighted with steel cut like the tip of a blade."""
    y = np.linspace(0, long, int(long) + 1)
    r = y / long
    wide = 1.05 + .75 * np.clip(r * 2.2, 0, 1) - .25 * np.clip(r - .5, 0, 1)
    fold = .55 - .25 * r
    for face in (1, -1):
        z = [.3 * (face > 0) + k for k in (0 * y, fold, 0 * y)]
        p = np.stack([np.stack([x * wide, y, k], -1) for x, k in zip((-1, .12 * hand, 1), z)], 1)
        i, j = np.meshgrid(np.arange(12), np.arange((len(y) - 1) * 4))
        tone = .42 + .12 * (i > 5) * hand * face - .16 * (i == 5) + .14 * (i == 6)
        look = ramped(tone, CLOTH)
        look = np.where(((i == 1) | (i == 10))[..., None], CORD, look)
        m.sheet(p, look, (0, 0, face), "v")
    for x in (-1, 1):
        p = np.stack([np.stack([x * wide, y, k + 0 * y], -1) for k in (0, .3)], 1)
        m.sheet(p, np.broadcast_to(CLOTH[4], ((len(y) - 1) * 4, 1, 3)), (x, 0, 0), "v")
    w = wide[-1]
    # The collar, then the tip: one side stays straight and the other one runs into it.
    for y0, rows, grow in ((long - .5, np.array([0, .25, .95, 1.2]), np.array([.05, .22, .22, .05])), (long + .6, np.linspace(0, 2.8, 8), None)):
        t = rows / rows[-1]
        a, b = (-w - grow, w + grow) if grow is not None else (-w * np.ones(8) * hand, hand * w * (1 - 2 * np.clip((t - .12) / .88, 0, .97) ** 1.15))
        rise = .45 + grow if grow is not None else .55 * (1 - t ** 2)
        for face in (1, -1):
            ridge = a + (b - a) * (.5 if grow is not None else .38)
            base = .15 + face * (.12 + (grow if grow is not None else 0 * t))
            p = np.stack([np.stack([x, y0 + rows, base + k], -1) for x, k in ((a, 0 * t), (ridge, face * rise), (b, 0 * t))], 1)
            n = len(rows) - 1
            i, j = np.meshgrid(np.arange(12), np.arange(n * 2))
            if grow is not None:
                tone = np.where(j < 2, .9, np.where(j > 3, .4, .62)) - .1 * (i > 5)
            else:
                tone = np.where(i < 6, .30, np.where(i == 6, .9, np.where(i < 9, .48, .92)))
            m.sheet(p, ramped(tone, STEEL), (0, 0, face), "v" if grow is None else "", polish=(.85, .5))


if __name__ == "__main__":
    band, light, temper = Mesh(), Mesh(), Mesh()
    cloth(band)
    guard(band, light, temper)
    for hand in (1, -1):
        fittings(band, light, hand)
        grip(band, light, hand)
    knot(band)
    band.save("")
    light.save("-light")
    temper.save("-temper")
    for name, hand, long in (("left", 1, 14), ("right", -1, 11)):
        end = Mesh()
        tail(end, hand, long)
        end.save("-" + name)
