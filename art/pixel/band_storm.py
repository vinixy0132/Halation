"""Headband of black cloth with thunderclouds and lightning. The cloth is drawn unrolled, 304 quarter units around the head from
the right end of the forehead and 20 down, and then laid around the head with the clouds standing out of it."""
from living import *

WIDE, TALL = 304, 20
U0, V0 = np.meshgrid(np.arange(WIDE) + .5, np.arange(TALL) + .5, indexing='ij')


def off(u, middle):
    return (u - middle + WIDE / 2) % WIDE - WIDE / 2


# Clouds as on old folding screens: rounds that lie in front of each other and fade away towards the foot.
# Middle along the band, foot, whether it is in front, and the rounds: place, height over the foot of the middle, radius.
BIG = ((0, 3.6, 8), (-11.5, 1.2, 6.6), (12, .6, 6.8), (21.5, -2, 5), (-21, -2.6, 4.8), (3, -4.6, 7.6))
LOW = ((0, 1.8, 6.6), (9.5, -.6, 5.2), (-9, -1.6, 4.8), (1.5, -5, 6))
PEAK = ((0, .6, 5), (-8, -.8, 4), (8, -.8, 4.2), (15, -2, 3.2))
CLOUDS = (
    (54, 19, 0, LOW, -1), (140, 19, 0, BIG, 1), (248, 19, 0, LOW, -1), (300, 19, 0, BIG, -1),
    (150, 7, 0, PEAK, 1), (258, 7, 0, PEAK, 1),
    (25, 19, 1, BIG, 1), (66, 7.6, 1, PEAK, -1), (118, 19, 1, BIG, -1), (156, 19, 1, LOW, -1), (228, 7.6, 1, PEAK, 1),
    (226, 19, 1, LOW, 1), (274, 19, 1, BIG, 1),
)
KNOT = 190
# Black silk throws back a little of the sky.
SILK = (.16, .6)
INK, HEM = 0x070912, 0x111938
FAR, FAR_RIM = (0x10183C, 0x0C1230, 0x0A0E22), 0x1F2C64
BODY, RIM, TOP, LAMP = (0x1C2A66, 0x131D4A, 0x0B1230), 0x3049A0, 0x6B8AD8, 0x3C7CFF


def sky():
    """The unrolled cloth: its colours, what glows from inside, and how many steps each place stands out."""
    base = np.broadcast_to(c(INK), (WIDE, TALL, 3)).copy(); h = np.zeros((WIDE, TALL), int)
    glow = np.zeros_like(base)
    hem = (V0 < 1) | (V0 > TALL - 1)
    base[hem] = c(HEM); h[hem] = 1
    for x, foot, front, rounds, hand in CLOUDS:
        for a, up, r in rounds:
            du, dv = off(U0, x + a * hand), V0 - (foot - up)
            q = np.hypot(du, dv)
            on = (q < r) & (V0 < foot)
            rim = on & (q > r - 1.05) & (dv < r * .35)
            low = np.clip(((dv + r) / (r * .62)), 0, 2.99).astype(int)
            paint = pick((rim & bool(front) & (dv < -r * .6) & (du < r * .45), c(TOP)), (rim & (dv < 0) & bool(front), c(RIM)), (rim, c(FAR_RIM)), other=rgb(*(BODY if front else FAR))[low])
            light = np.array((.42, .66, 1, .55, .2))[np.clip((dv + r) / (r * .4), 0, 4.99).astype(int)] * ~rim * (1 if front else .3)
            base = np.where(on[..., None], paint, base)
            glow = np.where(on[..., None], c(LAMP) * light[..., None], glow)
            h = np.where(on, 1 + front, h)
    # The cloth runs together at the knot, in creases that open away from it.
    du = off(U0, KNOT); far = np.abs(du)
    for slope, long in ((-.17, 15), (.02, 22), (.19, 13)):
        d = V0 - 10 - slope * far
        on = (far < long) & (np.abs(d) < 1.7 * (1 - far / long) + .3)
        base = np.where(on[..., None], pick((d < -.4, c(0x1E2B60)), other=c(0x111A3E)), base)
        glow[on] = 0; h = np.where(on, 1, h)
    # At the corners of the head nothing stands out far, so that the band keeps a clean outline.
    h = np.where(np.abs((U0 + 38) % 76 - 38) < 4, np.minimum(h, 1), h)
    return base, glow, h


def lay(color, light, height, low=9., out=9.25):
    """Lays the unrolled cloth around the head. Each step of height stands out by a quarter unit."""
    s = Solid((-11, -13.5, -11), (11, -8.5, 11), .25)
    x, z = s.x, s.z
    side = np.maximum(np.abs(x), np.abs(z))
    way = np.where(np.abs(z) >= np.abs(x), np.where(z < 0, np.clip(x + 9.5, 0, 18.99), 38 + np.clip(9.5 - x, 0, 18.99)),
                   np.where(x > 0, 19 + np.clip(z + 9.5, 0, 18.99), 57 + np.clip(9.5 - z, 0, 18.99)))
    p, j = (way * 4).astype(int) % WIDE, np.floor((s.y + 13.5) * 4).astype(int)
    up = height[p, j]
    s.g.put((side > low) & (side < out + up * .25) & (up >= 0), np.clip(color[p, j], 0, 1), np.clip(light[p, j], 0, 1))
    return s.g


def bolt(seed, middle, back, fore, course):
    """A bolt that starts at middle and runs to both sides, as a picture of light on nothing."""
    r = np.random.default_rng(seed)
    core, wide = np.zeros((WIDE, TALL)), np.zeros((WIDE, TALL))

    def walk(u, v, long, hand, much, goal, sway):
        """Goes on in short straight pieces that turn sharply, back towards its goal when it strays."""
        at, went, places, turn = v, 0, [], r.choice((-1, 1))
        while went < long:
            step = r.integers(3, 8)
            turn = -turn if r.random() < .75 else turn
            to = at + turn * r.uniform(1., 3.4) * sway
            to = np.clip(to + (goal(u + hand * (went + step)) - to) * .38, 1.5, TALL - 2.5)
            for k in range(step):
                a, b = at + (to - at) * k / step, at + (to - at) * (k + 1) / step
                w = much * np.clip((long - went - k) / (long * .5), 0, 1)
                q = int(u + hand * (went + k)) % WIDE
                for y in range(int(min(a, b)), int(max(a, b)) + 1):
                    core[q, y] = max(core[q, y], w)
                places.append((u + hand * (went + k), a))
            at, went = to, went + step
        return places
    for hand, long in ((1, fore), (-1, back)):
        main = walk(middle, course[middle % WIDE], long, hand, 1, lambda u: course[int(u) % WIDE], 1)
        side = r.choice((-1, 1))
        for part in (.16, .38, .6):
            u, at = main[int(len(main) * (part + r.uniform(0, .1)))]
            side = -side
            # A branch leaves at a slant and gets thin on its way.
            walk(u + hand, at, r.integers(12, 22), hand, .55, lambda _: at + side * 9, .5)
    for dx in range(-4, 5):
        for dy in range(-4, 5):
            q = np.hypot(dx, dy)
            if 0 < q < 4.3:
                m = np.zeros_like(core)
                m[:, max(0, dy):TALL + min(0, dy)] = np.roll(core, dx, 0)[:, max(0, -dy):TALL - max(0, dy)]
                wide = np.maximum(wide, m * (.60 if q <= 1 else .30 if q < 1.5 else .20 if q < 2.3 else .09 if q < 3.3 else .04))
    hot = pick((core > .62, c(0xF6FBFF)), (core > .36, c(0x9CCBFF)), other=c(0x4F90FF) * (.35 + 1.5 * core)[..., None])
    return np.where(core[..., None] > .05, hot, c(0x2A70FF) * wide[..., None])


def tail(hand, long):
    """One end. It comes gathered out of the knot, opens, and is cut at a slant with a few loose threads.
    Returns the cloth and, on the same shape, the lightning in it."""
    s = Solid((-2.5, 0, -.5), (2.5, long + 4, 1), .25)
    x, y = s.x * hand, s.y
    half = np.interp(y, [0, 2, long * .6, long + 2], [.8, .95, 1.72, 1.6])
    # The outer edge is the longer one.
    end = long + 1.35 * x
    on = (np.abs(x) < half) & (y < end)
    col, row = np.floor(s.x * 4).astype(int) + 10, np.floor(y * 4).astype(int)
    thread = (np.abs(x) < 1.4) & np.isin(col, (6, 9, 13)) & (y < end + np.array((0, 1.0, .5, 1.5))[col % 4]) & ~on
    pleat = np.abs(x + .15) < .62 * np.clip(1 - y / (long * .5), 0, 1)
    hem = (np.abs(x) > half - .27) | (y > end - .4)
    base = pick((thread, c(0x1B2750)), (hem, c(0x131C40)), (pleat, c(0x10162F)), other=c(INK))
    up, light = 1 + pleat, np.zeros_like(base)
    # The clouds rise from the tip and lie one in front of the other.
    foot = end - .2
    for a, b, r in ((.7, 5.3, 1.35), (-.75, 4.3, 1.5), (.95, 3.0, 1.5), (-.7, 1.9, 1.45)):
        dv = y - (long - b)
        q = np.hypot(x - a, dv)
        cloud = (q < r) & on & (y < foot)
        rim = cloud & (q > r - .27) & (dv < r * .2)
        low = np.clip((dv + r) / (r * .62), 0, 2.99).astype(int)
        base = pick((rim & (dv < -r * .6), c(TOP)), (rim, c(RIM)), (cloud, rgb(*BODY)[low]), other=base)
        light = np.where(cloud[..., None], c(LAMP) * (np.array((.42, 1, .4))[low] * ~rim)[..., None], light)
        up = np.where(cloud, 2, up)
    base = base * np.clip(.55 + y / 3, 0, 1)[..., None]
    shape = (on | thread) & (s.z > 0) & (s.z < .25 + .25 * np.where(thread, 0, up))
    s.g.put(shape, base, light)
    r = np.random.default_rng(5 if hand > 0 else 8)
    rows = s.g.full.shape[1]
    turns = np.cumsum(r.integers(3, 7, 40)); places = np.where(np.arange(40) % 2, 1, -1) * r.uniform(1, 3.4, 40)
    vein = np.interp(np.arange(rows), turns, places) * np.linspace(.5, 1, rows) + 9.5
    q = np.abs(col - np.round(vein[row]))
    jump = np.abs(np.round(vein[row]) - np.round(vein[np.maximum(row - 1, 0)])) > 1
    arc = pick((q < 1, c(0xD6ECFF)), ((q < 2) & jump, c(0x9CCBFF)), (q < 2, c(0x2F78FF) * .55), (q < 3, c(0x2F78FF) * .18), other=c(0))
    v = Solid((-2.5, 0, -.5), (2.5, long + 4, 1), .25)
    v.g.put(shape, arc)
    return s.g, v.g


def knot():
    """Cloth pulled tight and wrapped once: a round body with folds that run over it at a slant."""
    s = Solid((-3, -15, 9), (3, -7, 12.5), .25)
    x, y = s.x + .12 * (s.y + 11), s.y + 11
    wide = 1.75 + .12 * np.abs(y)
    high = 2.2 * np.clip(1 - np.abs(x / wide) ** 2.6, 0, 1) ** .5 * np.clip(1 - np.abs(y / 2.55) ** 5, 0, 1) ** .5
    # Three folds, bent like the round they lie on.
    lean = x - .18 * y + .07 * y * y * np.sign(x)
    groove = np.minimum(np.abs(lean + .62), np.abs(lean - .55)) < .15
    lit = (np.abs(lean + .32) < .15) | (np.abs(lean - .85) < .15) | (np.abs(lean + 1.2) < .15)
    high = np.round((high - .4 * groove) * 4) / 4
    base = pick((groove, c(0x070A18)), (lit & (y < 1.4), c(0x2B3F86)), (y < -1.9, c(0x22336F)), (y > 1.5, c(0x0D1431)), other=c(0x172150))
    s.g.put((s.z < 9.5 + high) & (high > .3), base)
    return s.g


# Where each bolt strikes and how far it runs to both sides. BandStorm knows the places too.
BOLTS = ((3, 52, 48, 44), (4, 112, 44, 48), (9, 20, 52, 40), (12, 190, 46, 46), (21, 262, 46, 46))


def way(h):
    """The way of the lightning: along the middle of the open sky, cutting short where that jumps."""
    free = np.array([np.flatnonzero(h[u, 1:-1] < 2) for u in range(WIDE)], dtype=object)
    middle = np.array([np.median(f[f < 14]) + 1.6 if len(f) else 8 for f in free])
    soft = np.exp(-(np.arange(-24, 25) / 9.) ** 2)
    return np.convolve(np.concatenate([middle] * 3), soft / soft.sum(), 'same')[WIDE:2 * WIDE]


def crawl():
    """The small arcs that creep along the lower hem."""
    r = np.random.default_rng(31)
    at = np.array([17 + r.choice((-2, -1, 0, 0, 1)) for _ in range(WIDE // 2)]).repeat(2)
    q = np.abs(np.arange(TALL)[None] - at[:, None])
    return pick((q < 1, c(0xD6ECFF)), (q < 2, c(0x2F78FF) * .6), (q < 3, c(0x2F78FF) * .2), other=c(0))


if __name__ == "__main__":
    folder = "../../core/src/main/resources/vista/sculpts/px-band-storm"
    base, blue, h = sky()
    save(folder + ".gz", lay(base, blue, h), cut=8, deep=8, polish=SILK)
    save(folder + "-knot.gz", knot(), polish=SILK)
    even, course = np.ones_like(h), way(h)
    for n, (seed, m, a, b) in enumerate(BOLTS):
        pic = bolt(seed, m, a, b, course)
        save(f"{folder}-bolt-{n}.gz", lay(pic, 0 * pic, even), cut=4, deep=4)
    save(folder + "-crawl.gz", lay(crawl(), 0 * base, even), cut=2, deep=2)
    for hand, side, long in ((1, "left", 17), (-1, "right", 14)):
        cloth, vein = tail(hand, long)
        save(f"{folder}-{side}.gz", cloth, rows=6, edge=6, polish=SILK)
        save(f"{folder}-{side}-vein.gz", vein, rows=6, edge=6)
