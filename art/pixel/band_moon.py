"""A night sea under the moon. x runs once around the head from the right end of the forehead, y down from the middle of
the band and z to the back, all in half pixels of a skin. The mod wraps the waves around the head."""
import blocks
from living import *

ROUND, TOP, LOW = 76, -2.75, 2.75
FOAM, DISC, PALE, GLITTER = 0xF6F4EC, 0xCFC5AD, 0x8FBCE6, 0xFFE9B8
MOON = (12.75, -.88)
STARS = ((4.6, -1.4), (21.1, -1.9), (24.4, -.6), (33.6, -2.1), (39.4, -1.1), (43.9, -1.9), (52.6, -1.9), (57.1, -.9), (65.4, -2.1), (70.4, -1.1))
FILES = "../../core/src/main/resources/vista/sculpts/px-moon-"
# One wave that runs to the right: up its back, over the crest and down into the hollow. Length and height are 1.
BACK = [(-.12, 0), (0, .03), (.14, .10), (.30, .30), (.44, .60), (.56, .88), (.68, 1.0)]
CURL = [(.80, .98), (.91, .86), (.97, .66), (.95, .50), (.90, .56), (.85, .66), (.77, .66), (.71, .54), (.69, .38), (.73, .20), (.82, .08), (.95, .02), (1.08, 0)]
# Drops of foam that hang from the edge of the crest.
CLAWS = [(.99, .50, .16), (.905, .47, .13), (.83, .62, .13)]

KNOT = rgb(0x080B16, 0x101A38, 0x1A2B5A, 0x27407E, 0x3A5AA4)


def curve(points, n=14):
    p = np.array(points, float)
    q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    t = np.arange(n)[:, None] / n
    out = [.5 * (2 * b + (c_ - a) * t + (2 * a - 5 * b + 4 * c_ - d) * t ** 2 + (3 * b - a - 3 * c_ + d) * t ** 3)
           for a, b, c_, d in zip(q, q[1:], q[2:], q[3:])]
    return np.vstack(out + [p[-1:]])


def inside(poly, x, y):
    hit = np.zeros(x.shape, bool)
    for (x0, y0), (x1, y1) in zip(poly, np.roll(poly, -1, 0)):
        over = (y0 > y) != (y1 > y)
        if over.any():
            hit ^= over & (x < (x1 - x0) * (y - y0) / (y1 - y0 if y1 != y0 else 1) + x0)
    return hit


def water(x, y, waves, level, round_=ROUND):
    """Where the sea is, how far each place is from its surface and how high up in its wave. waves has start, length, height."""
    full, far, up, foam = y > level, y - level, np.zeros(x.shape), np.zeros(x.shape, bool)
    for start, long, high in waves:
        line = curve(BACK + CURL)
        for turn in ((-round_, 0, round_) if round_ else (0,)):
            p = np.stack([start + turn + line[:, 0] * long, level - line[:, 1] * high], 1)
            if p[:, 0].max() < x.min() or p[:, 0].min() > x.max():
                continue
            full |= inside(np.vstack([p, [p[-1, 0], y.max() + 9], [p[0, 0], y.max() + 9]]), x, y)
            for a, b, r in CLAWS:
                claw = np.hypot(x - start - turn - a * long, y - level + b * high) < r * high ** .6
                full, foam = full | claw, foam | claw
            near = np.min(np.hypot(x[..., None] - p[:, 0], y[..., None] - p[:, 1]), -1)
            far = np.where(full, np.minimum(np.where(far < 0, 99, far), near), near)
            on = (x >= start + turn) & (x < start + turn + long)
            up = np.where(on, np.clip((level - y) / high, 0, 1), up)
    return full, np.where(foam, 0, far), np.where(foam, 1, up)


def swell(x, y, waves, level):
    """Long low waves that do not break."""
    top = np.full(x.shape, float(level))
    for start, long, high in waves:
        d = np.abs((x - start + ROUND / 2) % ROUND - ROUND / 2) / long
        top = np.minimum(top, level - high * np.where(d < .5, .5 + .5 * np.cos(2 * np.pi * d), 0) ** 1.4)
    return y > top, np.maximum(y - top, 0), np.clip(level - y, 0, 1)


def run(lengths, heights, start=0):
    at = start + np.r_[0, np.cumsum(lengths)[:-1]]
    return list(zip(at, lengths, heights))


def tint(x, y, far, up, body, line, foamy=True, heavy=.42):
    """Flat colours like printed ones: foam on the crest, a pale line that follows the surface, darker water below."""
    base = rgb(*body)[(np.clip((far - .2) / 3, 0, .999) * len(body)).astype(int)]
    foam = foamy & ((far < heavy + .16 * np.sin(x * 2.4)) & (up > .42) | (far < .24) & (up > .16))
    echo = (np.abs(far - 1.02) < .15) & (up > .02)
    more = (np.abs(far - 1.8) < .13) & (up > .1)
    color = pick((foam, c(FOAM)), (far < .3, c(PALE)), (echo, c(line)), (more, c(line) * .55 + c(body[1]) * .45), other=base)
    light = pick((foam, c(GLITTER) * .7), (far < .3, c(PALE) * .6), other=(0, 0, 0))
    return color, light, foam


def sea(full, far, up, x, y, body, line, foamy=True):
    """A thin sheet of water. The foam stands out by one cube more, so it catches the light."""
    # A file holds places up to 68 only, so what goes all the way round lies on both sides of 0.
    half = ROUND / 2 if x[-1, 0] > ROUND / 2 else 0
    g = Grid((x[0, 0] - .125 - half, y[0, 0] - .125, -.25 * (1 + foamy)), (*x.shape, 1 + foamy), (.25,) * 3)
    color, light, foam = tint(x, y, far, up, body, line, foamy)
    first = int(foamy)
    g.full[:, :, first:] = full[..., None]
    if first:
        g.full[:, :, 0] = full & foam & (up > .4)
    g.color[:], g.glow[:] = color[:, :, None], light[:, :, None]
    g.dye[:], g.back = g.full, (2, 1)
    return g


def plane(x0, x1, low=TOP, high=LOW):
    return np.meshgrid(np.arange(x0 + .125, x1, .25), np.arange(low + .125, high, .25), indexing='ij')


def night(p, y):
    """Printed in few flat steps from near black down to indigo, lighter around the moon."""
    step = np.clip((y - TOP) / 3.6 * 5, 0, 4.99).astype(int)
    sky = rgb(0x06080F, 0x090D1E, 0x0E1530, 0x152146, 0x1E3060)[step]
    r = np.hypot((p - MOON[0] + 38) % ROUND - 38, y - MOON[1])
    sky = pick((r < 2.2, sky * .55 + c(0x5673AE) * .45), (r < 3.1, sky * .75 + c(0x3E5A96) * .25), other=sky)
    for a, b in STARS:
        star = (np.floor(p * 4) == np.floor(a * 4)) & (np.floor(y * 4) == np.floor(b * 4))
        sky = pick((star, c(0xC9D8F2)), other=sky)
    return sky


def band():
    s = Solid((-10.5, TOP, -10.5), (10.5, LOW, 10.5), .25)
    x, y, z = s.x, s.y, s.z
    side = np.maximum(np.abs(x), np.abs(z))
    way = np.where((z < -9) & (np.abs(x) < 9.5), x + 9.5, np.where(x > 9, 28.5 + z, np.where(z > 9, 47.5 - x, 66.5 - z))) % ROUND
    cloth = (side > 9) & (np.abs(x) + np.abs(z) < 18.1)
    s.g.put(cloth & (side < 9.25), night(way, y))
    s.g.put(cloth & (side < 9.5) & (y < TOP + .25), c(0x22356A))
    r = np.hypot(way - MOON[0], y - MOON[1])
    disc = cloth & (z < 0) & (side < 9.5) & (r < 1.52)
    # The grey seas of the moon.
    grey = (np.hypot((way - MOON[0] + .45) / 1.2, y - MOON[1] + .3) < .52) | (np.hypot(way - MOON[0] - .55, y - MOON[1] - .35) < .4)
    s.g.put(disc, pick((grey, c(0xA89F8C)), other=c(DISC)), pick((grey, c(0xC9BFA6)), other=c(0xFFF6E0)))
    return s.g


def knot():
    """Both ends of the band run together in folds under one slanted loop of cloth."""
    s = Solid((-4, -3, 0), (4, 3, 1), .25)
    x, y = s.x[:, :, 0], s.y[:, :, 0]
    g = Grid((-4, -3, 9), (*x.shape, 8), (.25, .25, .5))
    side = np.abs(x)
    # The cloth opens like a fan away from the loop, a little lower on the right.
    mid = .12 * x
    high = 1.25 + .36 * side - .9 * np.clip(side - 3, 0, 1) ** 2
    across = (y - mid) / high
    fold = np.sin(across * 5.2 + .9 * np.sign(x))
    lobe = np.where((np.abs(across) < 1) & (side < 3.7), 2.0 - .22 * side + .45 * fold - .5 * across ** 2, 0)
    tone = np.clip(.52 - .16 * across + .26 * fold - .16 * (side < 1.6), 0, .999)
    tint_ = np.where((np.abs(across) > 1 - .3 / high)[..., None], c(0x35549C), ramp(KNOT, tone))
    lean = x + .22 * y
    loop_ = np.where((np.abs(lean) < 1.05) & (np.abs(y) < 2.3), 3.6 - .28 * y ** 2, 0)
    crease = np.sin(lean * 4.4 + .5)
    wrap = pick((np.abs(np.abs(lean) - .9) < .16, c(0x7FA9E4)), other=ramp(KNOT, np.clip(.62 - .13 * y + .2 * crease, 0, .999)))
    top = np.round(np.maximum(lobe, loop_) * 2)
    g.full[:] = np.arange(8) < top[..., None]
    g.color[:] = np.where((loop_ > lobe)[..., None], wrap, tint_)[:, :, None]
    g.dye[:], g.back = g.full, (2, -1)
    return g


def tail(hand):
    """Narrow at the knot, wide at the end, where a small sea lies in two sheets on the cloth. Runs down from y = 0."""
    long = 17
    s = Solid((-2.75, 0, 0), (2.75, long + 1.5, .5), .25)
    x, y = s.x[:, :, 0], s.y[:, :, 0]
    wide = 1.1 + 1.25 * np.clip(y / 13, 0, 1) ** 1.2
    shape = (np.abs(x) < wide) & (y < long + np.floor((hand * x + 2.75) * 2) * .3 - .8)
    step = np.clip(y / 13.2 * 5, 0, 4.99).astype(int)
    sky = rgb(0x070A14, 0x0A0F22, 0x0F1835, 0x162550, 0x1F3468)[step]
    crease = (np.abs(x + .25 * hand - .02 * y) < .15) & (y < 8)
    sky = pick((np.abs(x) > wide - .3, c(0x27407E)), (crease, sky * .55), other=sky)
    for a, b in ((-.6 * hand, 9.1), (.9 * hand, 6.9)):
        star = (np.floor(x * 4) == np.floor(a * 4)) & (np.floor(y * 4) == np.floor(b * 4))
        sky = pick((star, c(0xC9D8F2)), other=sky)
    s.g.put(np.repeat(shape[..., None], 2, 2), np.repeat(sky[:, :, None], 2, 2))
    out = [s.g]
    blues = (0x2D68C4, 0x2153A8, 0x17408A, 0x102F6C), (0x163E88, 0x102F6C, 0x0B2352)
    for k in (0, 1):
        # A wave that breaks, and in front of it only the back of the next one.
        full, far, up = water(x * hand, y, [(-2.5, 5.2, 2.5)], 14.4, 0) if k == 0 else swell(x * hand, y, [(-1.2, 5, 1.1)], 15.4)
        color, light, foam = tint(x, y, far, up, blues[k], (0x72AEF0, 0x3F80D4)[k], k == 0, .26)
        g = Grid((-2.75, 0, .5 + k * .25), (*x.shape, 1), (.25,) * 3)
        g.full[:, :, 0] = full & shape
        g.color[:], g.glow[:] = color[:, :, None], light[:, :, None]
        g.dye[:], g.back = g.full, (2, -1)
        out.append(g)
    return out


def sheets():
    x, y = plane(0, ROUND)
    yield sea(*swell(x, y, run([9, 12, 10, 13, 9, 12, 11], [1.3, 1.0, 1.5, 1.1, 1.3, 1.5, 1.0], 2), 1), x, y, (0x3A6DB6, 0x2D5AA0, 0x234A8A, 0x1B3B74), 0x5E93D4, False)
    waves = [(3, 12, 2.7), (22, 10, 2.1), (40, 12.5, 2.9), (60, 11, 2.4)]
    # The sea between the crests rises and falls a little too.
    rise = .28 * np.sin(2 * np.pi * 5 * x / ROUND + 1) + .2 * np.sin(2 * np.pi * 8 * x / ROUND)
    yield sea(*water(x, y + rise, waves, 1.6), x, y, (0x2459AE, 0x1B4894, 0x14387A, 0x0F2B60), 0x5C9AE4)
    yield sea(*swell(x, y, run([10, 13, 11, 16, 12, 14], [1.0, 1.4, .9, 1.5, 1.1, 1.3], 5), 2.1), x, y, (0x163E88, 0x102F6C, 0x0B2352, 0x08193E), 0x3F80D4, False)
    x, y = plane(-6, 11, -2.25)
    yield sea(*water(x, y, [(-6, 15, 4.3)], 2.4, 0), x, y, (0x2D68C4, 0x2153A8, 0x17408A, 0x102F6C), 0x72AEF0)


def glints():
    """Strokes of light on the water below the moon, longer the nearer they are."""
    s = Solid((-3, 0, -.25), (3, 3, 0), .25)
    x, row = s.x, np.floor(s.y * 4).astype(int)
    for k, (at, half) in enumerate(((0, .6), (.4, .9), (-.6, 1.1), (.5, 1.3))):
        s.g.put((row == 1 + 2 * k) & (np.abs(x - at) < half), c(0), c(GLITTER))
    s.g.only = 2, -1
    return s.g


def drop():
    s = Solid((-.5, -.5, -.5), (.5, .5, .5), .5)
    s.g.put(np.maximum(np.abs(s.x), np.abs(s.y)) < 9, c(FOAM))
    return s.g


def shown(g, *rest):
    """Leaves out the backs of the sheets, nobody ever sees them."""
    back, only = getattr(g, 'back', None), getattr(g, 'only', None)
    return (f for f in every(g, *rest) if f[2][:2] != back and only in (None, f[2][:2]))


every, blocks.faces = blocks.faces, shown

if __name__ == "__main__":
    save(FILES + "band.gz", band(), cut=8, deep=8)
    save(FILES + "knot.gz", knot(), cut=0)
    save(FILES + "glint.gz", glints())
    save(FILES + "drop.gz", drop())
    for hand, side in ((1, "left"), (-1, "right")):
        save(f"{FILES}tail-{side}.gz", *tail(hand), cut=8, rows=8, edge=8, polish=(.2, .5))
    for name, g in zip(('far', 'mid', 'near', 'great'), sheets()):
        save(f"{FILES}{name}.gz", g, cut=8, polish=(.42, .5))
