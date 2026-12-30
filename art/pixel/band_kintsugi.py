"""Black lacquer that broke once and is held together by light. The band is made flat, as a strip that starts at the right
end of the forehead (76 units once around, v runs down, w away from the head), and the mod lays it around the head.
Shards have straight edges, as broken ceramic has, so they are not made of cubes but of flat pieces with a pixel picture.
Each shard sits in a row and a layer of its own, so that the mod can tell them apart and lift them."""
from living import *

LONG, HALF, SIDE = 76, 2.5, 19
FINE = .125
BEVEL = .22
ROW, LAYER, IN_LAYER = 8, 20, 15
# Lines of the break: places along the band and down it, and how wide half of the gap is there.
CRACKS = [
    [(12.4, -.3, .34), (11.75, -1.4, .26), (11.0, -2.5, .22)],
    [(12.4, -.3, .32), (16.8, -2.5, .20)],
    [(12.4, -.3, .34), (14.5, .15, .32), (17.0, .7, .26), (21.6, 2.5, .20)],
    [(12.4, -.3, .32), (12.8, 1.1, .26), (13.4, 2.5, .22)],
    [(12.8, 1.1, .16), (14.5, .15, .18)],
    [(12.4, -.3, .34), (10.4, .15, .34), (8.0, .7, .32), (4.4, 2.5, .20)],
    [(11.75, -1.4, .15), (10.4, .15, .18)],
    [(8.0, .7, .30), (3.0, -.7, .26), (.9, -2.5, .20)],
    [(25.4, -2.5, .20), (27.2, -.5, .30), (29.4, .2, .28), (31.6, .9, .28), (34.0, 2.5, .20)],
    [(27.2, -.5, .26), (24.9, .9, .22), (23.9, 2.5, .18)],
    [(29.4, .2, .15), (33.8, .2, .17)],
    [(31.6, .9, .26), (33.8, .2, .26), (36.0, -.5, .24), (41.9, -.8, .20)],
    [(-7.6, -2.5, .20), (-6.2, -.2, .30), (-8.8, 2.5, .20)],
    [(-6.2, -.2, .28), (-3.2, .8, .22), (-1.8, 2.5, .18)],
    [(-6.2, -.2, .28), (-12.4, .7, .28), (-16.8, -.5, .26), (-22.2, .1, .20)],
    [(-12.4, .7, .22), (-14.4, 2.5, .18)],
    [(-16.8, -.5, .22), (-15.4, -2.5, .18)],
]
# At the back the lacquer ends in a broken edge and the silk begins.
ENDS = [[(40.4, -2.5), (41.5, -1.7), (41.9, -.8), (43.2, .5), (42.7, 2.5)], [(-21.2, -2.5), (-22.6, -1.3), (-22.2, .1), (-23.8, 1.2), (-23.2, 2.5)]]
# Fine cracks inside a shard, healed with a thread of gold. They run out of a seam and get thinner.
GOLD = [[(3.9, -1.0), (5.6, -1.5), (9.0, -1.75)], [(24.3, .75), (22.4, .2), (20.0, .45)], [(-11.9, .2), (-10.4, -.9), (-10.0, -1.7)],
        [(36.3, .05), (37.1, .9), (36.7, 1.7)]]
# How far each shard stands out, large shards first. Neighbours differ, so that every seam is a step.
TOPS = [1.2, 1.15, 1.0, 1.3, 1.3, 1.3, 1.0, 1.15, 1.05, 1.1, .95, .95, 1.3, 1.05, .9, .85, .9]
LACQUER = rgb(0x03050B, 0x070B19, 0x0C142D, 0x14244F, 0x24468E, 0x6A9DEA, 0xD4E8FF)
SILK = rgb(0x05070F, 0x0A0F20, 0x111935, 0x1B2850, 0x2C4078)
SEAM = rgb(0x0B2FA0, 0x1C66EE, 0x63B4FF, 0xE6F6FF)
GILT = rgb(0x8A6420, 0xD9A640)


class Mesh:
    """Flat pieces with four corners. Their pictures are made so that nothing in them is bent when a corner is not square."""

    def __init__(self):
        self.points, self.normals, self.quads = {}, {}, []

    def add(self, at, flat, paint, light, away=None, pixel=FINE):
        """at has the corners, flat where they are for the paint, light a name for the direction of each, away points outside."""
        at, flat, light = np.array(at, float), np.array(flat, float), list(light)
        turned = np.cross(at[2] - at[0], at[3] - at[1])
        if np.linalg.norm(turned) < 1e-6:
            return
        if away is not None and turned @ away < 0:
            order = [1, 0, 3, 2]
            at, flat, light = at[order], flat[order], [light[k] for k in order]
        far = lambda a, b: np.linalg.norm(at[a] - at[b])
        w = max(1, int(np.ceil(max(far(0, 1), far(3, 2)) / pixel - .01)))
        h = max(1, int(np.ceil(max(far(0, 3), far(1, 2)) / pixel - .01)))
        s, t = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
        s, t = s[..., None], t[..., None]
        # The game draws two triangles, and each has its own way of stretching a picture.
        upper = flat[0] + (flat[1] - flat[0]) * s + (flat[2] - flat[1]) * t
        lower = flat[0] + (flat[3] - flat[0]) * t + (flat[2] - flat[3]) * s
        p = np.where(s >= t, upper, lower)
        color, glow = paint(p[..., 0], p[..., 1])
        color, glow = (np.broadcast_to(a, (h, w, 3)) for a in (color, glow))
        spots = [self.points.setdefault(tuple(np.round(p * SCALE).astype(int)), len(self.points)) for p in at]
        lights = [self.normals.setdefault(k, len(self.normals)) for k in light]
        self.quads.append((spots, lights, (color, glow, np.ones((h, w), bool))))

    def sheet(self, us, vs, bend, paint, name, away, smooth=True, flat=None, pixel=FINE):
        """A cloth over a net of places. bend puts it where it belongs."""
        flat = flat or (lambda a, b: (a, b))
        for i in range(len(us) - 1):
            for j in range(len(vs) - 1):
                net = [(i, j), (i + 1, j), (i + 1, j + 1), (i, j + 1)]
                at = [bend(us[a], vs[b]) for a, b in net]
                if np.linalg.norm(np.subtract(at[0], at[3])) + np.linalg.norm(np.subtract(at[1], at[2])) < 1e-6:
                    continue
                self.add(at, [flat(us[a], vs[b]) for a, b in net], paint, [(name, *(k if smooth else (0, 0))) for k in net], away, pixel)

    def save(self, path, polish=None):
        pack(path, self.points, self.normals, self.quads, polish)


def pack(path, points, normals, quads, polish):
    """The mod's own format, the same as in blocks.save."""
    order = sorted(range(len(quads)), key=lambda i: -quads[i][2][0].shape[0])
    area = sum(q[2][2].size for q in quads)
    wide = max(16, int(np.sqrt(area) * 1.03) + 2, max(q[2][0].shape[1] for q in quads))
    x = y = row = 0
    place = {}
    for i in order:
        h, w = quads[i][2][2].shape
        if x + w > wide:
            x, y, row = 0, y + row, 0
        place[i] = (x, y, w, h)
        x, row = x + w, max(row, h)
    tall = y + row
    lit = any(q[2][1].any() for q in quads)
    p = np.array(list(points))
    assert np.abs(p).max() < 32767, "a point is too far away"
    out = [struct.pack('>HHHHHb', wide, tall, len(p), len(normals), len(quads), lit)]
    out += [p[:, a].astype('>i2').tobytes() for a in range(3)]
    out += [struct.pack('>10H2B', *v, *k, *place[i]) for i, (v, k, _) in enumerate(quads)]
    for which in (0, 1) if lit else (0,):
        pics = [np.round(np.clip(q[2][which], 0, 1) * 85).astype(int) for q in quads]
        planes = [[t[..., 1] for t in pics], [t[..., 0] - t[..., 1] for t in pics], [t[..., 2] - t[..., 1] for t in pics]]
        if which == 0:
            planes.append([q[2][2].astype(int) for q in quads])
        for plane in planes:
            for a in plane:
                l, o, b = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
                l[:, 1:], o[1:], b[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
                guess = np.maximum(np.minimum(l, o), np.minimum(np.maximum(l, o), l + o - b))
                guess[0], guess[:, 0] = l[0], o[:, 0]
                out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    if polish:
        much, own = polish
        shares = [much * (1 - min(1, look[1].mean() * 3)) for _, _, look in quads]
        out.append(bytes([round(own * 255)]) * len(quads) + bytes(round(k * 255) for k in shares) * 4)
    raw = gzip.compress(b"".join(out), 9, mtime=0)
    with open(path, "wb") as f:
        f.write(raw)
    print(f"{os.path.basename(path)}: {len(quads)} quads, {len(p)} points, picture {wide} x {tall}, {len(raw) // 1024} kB, "
          f"from {(p.min(0) / SCALE).round(1).tolist()} to {(p.max(0) / SCALE).round(1).tolist()}")


def near(points, u, v):
    """How far away a line is, and how wide it is at the nearest place."""
    best, wide = np.full(np.shape(u), 99.), np.ones(np.shape(u))
    for a, b in zip(points, points[1:]):
        d = np.array(b[:2]) - a[:2]
        k = np.clip(((u - a[0]) * d[0] + (v - a[1]) * d[1]) / (d @ d), 0, 1)
        r = np.hypot(u - a[0] - k * d[0], v - a[1] - k * d[1])
        if len(a) > 2:
            wide = np.where(r < best, a[2] + k * (b[2] - a[2]), wide)
        best = np.minimum(r, best)
    return best, wide


def gap(u, v):
    """How far it is to the edge of the nearest gap, and how deep inside a gap a place is, from 0 to 1."""
    out, deep = np.full(np.shape(u), 99.), np.zeros(np.shape(u))
    for line in CRACKS:
        d, w = near(line, u, v)
        out, deep = np.minimum(out, d - w), np.maximum(deep, 1 - d / w)
    for line in ENDS:
        out = np.minimum(out, near(line, u, v)[0])
    return out, deep


def shards():
    """The pieces between the lines: corners in a round, and how wide the gap is at both ends of each side.
    Sides on the rim of the band have no gap, broken ends have none either but are marked."""
    links = {}

    def link(a, b, wa, wb, kind):
        a, b = tuple(a[:2]), tuple(b[:2])
        links.setdefault(a, {})[b] = (wa, wb, kind)
        links.setdefault(b, {})[a] = (wb, wa, kind)
    for line in CRACKS:
        for a, b in zip(line, line[1:]):
            link(a, b, a[2], b[2], 'gap')
    for line in ENDS:
        for a, b in zip(line, line[1:]):
            link(a, b, 0, 0, 'end')
    for v in (-HALF, HALF):
        rim = sorted(p for p in links if p[1] == v)
        for a, b in zip(rim, rim[1:]):
            link(a, b, 0, 0, 'rim')
    seen, out = set(), []
    for a in links:
        for b in links[a]:
            if (a, b) in seen:
                continue
            path, p, q = [], a, b
            while (p, q) not in seen:
                seen.add((p, q))
                path.append((p, q, links[p][q]))
                # Always the next way to the same hand, which leads around one piece.
                back = np.arctan2(p[1] - q[1], p[0] - q[0])
                turn = lambda n: (np.arctan2(n[1] - q[1], n[0] - q[0]) - back) % (2 * np.pi) or 2 * np.pi
                p, q = q, min(links[q], key=turn)
            area = sum(p[0] * q[1] - q[0] * p[1] for p, q, _ in path) / 2
            if area < 0:
                out.append((-area, path))
    return [path for _, path in sorted(out, key=lambda k: -k[0])]


def inset(path, more):
    """Moves every side inwards by its half of the gap and more, and returns the new corners."""
    lines = []
    for p, q, (wa, wb, kind) in path:
        d = np.subtract(q, p)
        n = np.array([d[1], -d[0]]) / np.linalg.norm(d)
        lines.append((np.array(p) + n * (wa + more), np.array(q) + n * (wb + more)))
    out = []
    for (a, b), (c_, d) in zip([lines[-1]] + lines[:-1], lines):
        r, s = b - a, d - c_
        x = r[0] * s[1] - r[1] * s[0]
        if abs(x) < .06 * np.linalg.norm(r) * np.linalg.norm(s):
            out.append((b + c_) / 2)
        else:
            k = ((c_ - a)[0] * s[1] - (c_ - a)[1] * s[0]) / x
            out.append(a + r * k)
    return np.array(out)


def cuts(lo, hi, step):
    """Places where flat pieces must be cut: at the corners of the head, and every so often in between."""
    out = {lo, hi}
    for k in range(-3, 5):
        edge = k * SIDE
        n = round(SIDE / step)
        out |= {edge + SIDE * i / n for i in range(n) if lo + .02 < edge + SIDE * i / n < hi - .02}
    return sorted(out)


def slabs(ring, step):
    """Covers a piece with upright strips whose upper and lower ends follow its sides."""
    us = sorted({round(p[0], 6) for p in ring})
    us = [u for a, b in zip(us, us[1:]) for u in cuts(a, b, step)[:-1]] + us[-1:]
    for a, b in zip(us, us[1:]):
        if b - a < 1e-5:
            continue
        m, hits = (a + b) / 2, []
        for p, q in zip(ring, np.roll(ring, -1, 0)):
            if min(p[0], q[0]) < m < max(p[0], q[0]):
                at = lambda u: p[1] + (q[1] - p[1]) * (u - p[0]) / (q[0] - p[0])
                hits.append((at(m), at(a), at(b)))
        hits.sort()
        for top, low in zip(hits[::2], hits[1::2]):
            yield (a, top[1]), (b, top[2]), (b, low[2]), (a, low[1])


def bed():
    """What lies under the shards: dark, with the light in the gaps."""
    m = Mesh()

    def paint(u, v):
        g, deep = gap(u, v)
        color = pick((deep > .60, SEAM[1]), (deep > .22, SEAM[0]), (g < .3, SEAM[0] * .55), other=LACQUER[0])
        glow = pick((deep > .60, SEAM[3]), (deep > .22, SEAM[1] * 1.1), (g < .0, SEAM[0]), (g < .45, SEAM[0] * .7), other=np.zeros(3))
        return color, glow
    # It ends under the broken edges, so that nothing of it shows beside the silk.
    rim = lambda v: [np.interp(v, [p[1] for p in line], [p[0] for p in line]) for line in ENDS[::-1]]
    us, vs = cuts(-25, 45, 1), [-HALF, -HALF / 3, HALF / 3, HALF]
    spot = lambda u, v: (min(max(u, rim(v)[0] + .1), rim(v)[1] - .1), v)
    m.sheet(us, vs, lambda u, v: (spot(u, v)[0] - LONG / 2, v, -.25), paint, 'bed', (0, 0, -1), False, spot, pixel=1 / 12)
    for v in (-HALF, HALF):
        m.sheet(us, (0, .25), lambda u, w: (spot(u, v)[0] - LONG / 2, v, -w), paint, ('rim', v), (0, v, 0), False, lambda u, w: spot(u, v))
    return m


def lacquer(u, v, um, vm, wide, lean, at):
    """The world in the lacquer: a sky that ends at a slanted line, and one window. Each shard lies at another angle and so
    shows them elsewhere, which is what makes the band look broken."""
    u, v = np.floor(u / FINE) * FINE, np.floor(v / FINE) * FINE
    sky = v - vm - at - (u - um) * .10 * lean
    tone = np.where(sky < -.35, 2, np.where(sky < 1.1, 1, 0))
    for k in ((0,) if wide < 9 else (-.27, .27)):
        x = u - um - (k + .1 * at) * wide + (v - vm) * lean
        tone = tone + ((x > -.9) & (x < .9)) + ((x > 1.3) & (x < 1.7)) + ((x > .45) & (x < .9)) * (sky < .4)
    return tone


def inside(path, at):
    odd = False
    for p, q, _ in path:
        if (p[1] > at[1]) != (q[1] > at[1]) and at[0] < p[0] + (q[0] - p[0]) * (at[1] - p[1]) / (q[1] - p[1]):
            odd = not odd
    return odd


def ribbon(m, line, put, n):
    """A thread of gold on a lid."""
    line = np.array(line, float)
    step = np.diff(line, axis=0)
    ways = step / np.linalg.norm(step, axis=1)[:, None]
    turned = [ways[0]] + [a + b for a, b in zip(ways, ways[1:])] + [ways[-1]]
    side = [np.array([-t[1], t[0]]) / np.linalg.norm(t) for t in turned]
    thick = np.linspace(.11, .05, len(line))
    a, b = line + np.multiply(side, thick[:, None]), line - np.multiply(side, thick[:, None])
    for i in range(len(line) - 1):
        corners = [a[i], a[i + 1], b[i + 1], b[i]]
        m.add([put(p) for p in corners], corners, lambda u, v: (GILT[1], GILT[0] * .35), [(n, 'gold', i)] * 4, (0, 0, -1))


def pieces():
    m, r = Mesh(), np.random.default_rng(11)
    for n, path in enumerate(shards()):
        foot, rim = inset(path, 0), inset(path, .04)
        lid = inset(path, .04 + BEVEL)
        um, vm = (foot.max(0) + foot.min(0)) / 2
        wide = np.ptp(foot[:, 0])
        top = TOPS[n]
        slope = r.choice([-1, 1]) * min(.04, .5 / wide), r.choice([-1, 1]) * r.uniform(.05, .10)
        lean, at = np.sign(slope[1]), r.uniform(-.5, .5)
        row, layer = n % IN_LAYER - IN_LAYER // 2, n // IN_LAYER - 1

        def put(p, w):
            """w is 0 on the bed, 1 on the edge of the bevel and 2 on the lid."""
            high = top + slope[0] * (p[0] - um) + slope[1] * (p[1] - vm)
            w = (.25, high - .16, high)[w]
            return p[0] - LONG / 2, p[1] + row * ROW, layer * LAYER - w

        def face(u, v):
            tone = lacquer(u, v, um, vm, wide, lean, at)
            return LACQUER[tone], pick((gap(u, v)[0] < .62, SEAM[0] * .2), other=np.zeros(3))
        for q in slabs(lid, 2.4):
            side = np.floor((q[0][0] + q[1][0]) / 2 / SIDE)
            m.add([put(p, 2) for p in q], q, face, [(n, 'lid', side)] * 4, (0, 0, -1))
        for i, (p, q, (_, _, kind)) in enumerate(path):
            j = (i + 1) % len(path)
            rings = [(ring[i], ring[j]) for ring in (foot, rim, lid)]
            d = np.subtract(q, p)
            out = np.array([-d[1], d[0]]) / np.linalg.norm(d)
            # Each ring is cut at the same places along the band. A steep side needs no cut.
            a, b = rings[0]
            if abs(b[0] - a[0]) > .5:
                lo, hi = max(min(s[0], e[0]) for s, e in rings), min(max(s[0], e[0]) for s, e in rings)
                spots = [u for u in cuts(lo - 1, hi + 1, 2.4) if lo + .05 < u < hi - .05]
                spots = spots if b[0] > a[0] else spots[::-1]
            else:
                spots = []

            def along(ring, k):
                s, e = ring
                if k in ('s', 'e'):
                    return s if k == 's' else e
                return s + (e - s) * (k - s[0]) / (e[0] - s[0])
            chain = ['s', *spots, 'e']
            # The upper edges catch the sky, brightest where the window is.
            bright = 4 if out[1] < -.5 else 3 if out[1] < .4 else 2
            lit = kind != 'rim'

            def edge(u, v):
                seen = lacquer(u, v, um, vm, wide, lean, at) - lacquer(u, v, um, vm, 0, lean, 99) > 2
                return LACQUER[bright + seen], np.broadcast_to(SEAM[0] * (.55 if lit else 0), (*u.shape, 3))
            for k, l in zip(chain, chain[1:]):
                f = [along(rings[0], k), along(rings[0], l)]
                e = [along(rings[1], k), along(rings[1], l)]
                t = [along(rings[2], k), along(rings[2], l)]
                side = np.floor((f[0][0] + f[1][0]) / 2 / SIDE)
                m.add([put(e[0], 1), put(e[1], 1), put(t[1], 2), put(t[0], 2)], [e[0], e[1], t[1], t[0]], edge,
                      [(n, i, 'bevel', side)] * 4, (out[0], out[1], -1))
                wall = lambda a, b: (pick((b > .5, SEAM[0]), other=LACQUER[3]), pick((b > .5, SEAM[1] * .8), other=SEAM[0] * .8)) if lit \
                    else (np.broadcast_to(LACQUER[2], (*a.shape, 3)), np.zeros(3))
                m.add([put(e[0], 1), put(e[1], 1), put(f[1], 0), put(f[0], 0)], [(0, 0), (1, 0), (1, 1), (0, 1)], wall,
                      [(n, i, 'wall', side)] * 4, (out[0], out[1], 0))
        for line in GOLD:
            if inside(path, line[1]):
                ribbon(m, line, lambda p: np.subtract(put(p, 2), (0, 0, .05)), n)
        print(f"shard {n}: row {row}, layer {layer}, middle {um:.1f} {vm:.1f}, half as wide {wide / 2:.1f}, top {top}")
    return m


def silk(tone):
    return SILK[np.clip(np.floor(tone).astype(int), 0, len(SILK) - 1)]


def gathered():
    """The silk at the back: as high as the band at the sides and drawn together into folds at the knot."""
    m = Mesh()

    def bend(u, v):
        k = abs(u - 47.5)
        e = min(1, max(0, (k - 1) / 5.2))
        e = e * e * (3 - 2 * e)
        w = .3 + (1 - e) * (.5 + .28 * np.sin(v / HALF * 7.2 + 1.2 + .25 * k))
        return u - LONG / 2, v * (.56 + .40 * e), -w

    def paint(u, v):
        k = np.abs(u - 47.5)
        ease = np.clip((k - 1) / 5.2, 0, 1)
        return silk(1.6 + 1.7 * np.sin(v / HALF * 7.2 + 1.2 + .25 * k) * (1 - ease * .6) - .8 * (k < 1.8)), np.zeros(3)
    left, right = ([np.interp(v, [p[1] for p in line], [p[0] for p in line]) for v in np.linspace(-HALF, HALF, 13)] for line in ENDS)

    def place(k, v):
        i = (v + HALF) / HALF * 6
        a, b = np.interp(i, range(13), left) - .35, np.interp(i, range(13), right) + LONG + .35
        return a + (b - a) * k, v

    def glow(u, v):
        d = np.minimum(near(ENDS[0], u, v)[0], near(ENDS[1], u - LONG, v)[0])
        return paint(u, v)[0], pick((d < .5, SEAM[0] * .9), (d < 1, SEAM[0] * .35), other=np.zeros(3))
    ks, vs = np.linspace(0, 1, 14), np.linspace(-HALF, HALF, 13)
    m.sheet(ks, vs, lambda k, v: bend(*place(k, v)), glow, 'silk', (0, 0, -1), True, place)
    for v in (-HALF, HALF):
        m.sheet(ks, (0, 1), lambda k, w: np.multiply(bend(*place(k, v)), (1, 1, w)), glow, v, (0, v, 0), False, lambda k, w: place(k, v))
    return m


def knot():
    """One turn of the silk around the two ends, pulled tight."""
    m = Mesh()

    def bend(x, y, z):
        a, b, d = x / 1.75, y / 2.25, z / 2
        # Round at the edges, narrow in the middle, a little askew.
        full = np.sqrt(max(0, 1 - .55 * abs(a) ** 3 - .55 * abs(b) ** 4))
        qx, qy = x * (.78 + .22 * abs(b)) * (1 - .12 * d), y * (1 - .15 * d - .1 * a * a)
        return qx + .16 * qy, qy - .16 * qx, z * (.55 + .45 * full)

    def paint(x, y):
        color = silk(2.1 + 1.5 * np.sin(x * 2.6 + .5 * y + .6) - .25 * y)
        return np.where((np.abs(x + .2 * y - .9) < .12)[..., None], GILT[1], color), np.zeros(3)
    xs, ys, zs = np.linspace(-1.75, 1.75, 9), np.linspace(-2.25, 2.25, 9), np.linspace(0, 2, 3)
    m.sheet(xs, ys, lambda x, y: bend(x, y, 2), paint, 'knot', (0, 0, 1), pixel=1 / 16)
    for k in (-1, 1):
        m.sheet(ys, zs, lambda y, z: bend(k * 1.75, y, z), paint, ('side', k), (k, 0, 0), True, lambda y, z: (k * 1.75, y))
        m.sheet(xs, zs, lambda x, z: bend(x, k * 2.25, z), paint, ('top', k), (0, k, 0), True, lambda x, z: (x, k * 2.25), 1 / 16)
    return m


def hanging(hand, long, tear):
    """Hangs down from y = 0. Torn once from edge to edge, and mended with light."""
    m = Mesh()
    rip = lambda s: tear + hand * s * 1.5 + .5 * np.interp(s, (-1, -.5, 0, .5, 1), (.2, -.7, .5, -.5, .3))
    end = lambda s: long + hand * s * 2.0
    wide = lambda y: 1.0 + .95 * np.clip(y / 7, 0, 1) ** .8
    fold = lambda s, y: np.sin(s * 3.6 + hand * .8 + y * .05)
    ss = np.linspace(-1, 1, 9)

    def spot(s, y, low, back):
        deep = .42 * (1.2 - y / long * .7) * fold(s, y)
        return s * wide(y) + (.3 * hand if low else 0), y, deep + (.3 if back else 0)

    def paint(s, y):
        tone = 1.7 + 1.6 * fold(s, y) * np.clip(1.25 - y / long * .7, 0, 1)
        color = silk(np.where(np.abs(s) > .86, 3.2, tone))
        r = np.abs(y - rip(s))
        return color, pick((r < .75, SEAM[0] * .7), (r < 1.1, SEAM[0] * .25), other=np.zeros(3))
    for low in (False, True):
        a, b = (lambda s: rip(s) + .22, end) if low else (lambda s: 0 * s, lambda s: rip(s) - .22)
        rows = np.linspace(0, 1, round((long - tear) if low else tear) + 1)
        at = lambda s, k: a(s) + (b(s) - a(s)) * k
        for back in (False, True):
            m.sheet(ss, rows, lambda s, k: spot(s, at(s, k), low, back), paint, (low, back), (0, 0, 1 if back else -1), True, lambda s, k: (s, at(s, k)))
        for s in (-1, 1):
            m.sheet(rows, (False, True), lambda k, z: spot(s, at(s, k), low, z), paint, (low, 'edge', s), (s, 0, 0), False, lambda k, z: (s * .9, at(s, k)))
        for k in (0, 1):
            m.sheet(ss, (False, True), lambda s, z: spot(s, at(s, k), low, z), paint, (low, 'cut', k), (0, k * 2 - 1, 0), False, lambda s, z: (s, at(s, k)))

    def light(s, y):
        r = np.abs(y - rip(s))
        return pick((r < .15, SEAM[1]), other=SEAM[0]), pick((r < .15, SEAM[3]), other=SEAM[1] * 1.1)
    for back in (False, True):
        m.sheet(ss, (-.36, .36), lambda s, k: np.add(spot(s, rip(s) + k, False, False), (.15 * hand, 0, .22 if back else .08)), light, ('light', back),
                (0, 0, 1 if back else -1), True, lambda s, k: (s, rip(s) + k))
    return m


if __name__ == "__main__":
    path = "../../core/src/main/resources/vista/sculpts/px-band-kintsugi"
    bed().save(path + "-bed.gz")
    pieces().save(path + ".gz", polish=(.6, .35))
    gathered().save(path + "-silk.gz")
    knot().save(path + "-knot.gz")
    hanging(1, 17, 9.5).save(path + "-left.gz")
    hanging(-1, 14.5, 6.5).save(path + "-right.gz")
