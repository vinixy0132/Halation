"""Kitsunebi: a black band that burns with cold blue fire and never burns away. Everything is drawn in half units but built from
quarter ones, as the mod halves the picture of the light: this way each drawn square stays sharp in it."""
import blocks
from living import *

FOLDER = "../../core/src/main/resources/vista/sculpts/px-foxfire"
FINE = .25
# Dark blue, blue, pale cyan and the white core.
FIRE = rgb(0x0F2F9E, 0x1E6CFF, 0x74D8FF, 0xF6FEFF)
EMBER = rgb(0x1246C8, 0x3C9CFF)
COAL = rgb(0x05070C, 0x0A0D15, 0x111723, 0x1C2536, 0x303E58)
# How much of a flame's colour the daylight gives and how much shines by itself.
DAY, OWN = .34, .74

# Flames as curves with a radius at each point, in units. Downstream is +x and up is -y. The first curve is the hottest.
FLAMES = [
    [[(-1.9, .5, .9), (-.4, .0, 1.75), (1.1, -1.2, 1.4), (1.8, -2.6, .85), (3.1, -4.1, .15)], [(-1.3, -.1, 1.1), (-1.2, -1.7, .75), (-.2, -3.0, .15)]],
    [[(-1.7, .4, .9), (-.3, .0, 1.65), (.8, -1.4, 1.2), (.7, -2.8, .75), (1.7, -4.2, .15)], [(1.0, .3, 1.25), (2.7, -.8, .8), (3.8, -2.5, .15)]],
    [[(-1.3, .4, .9), (.0, .0, 1.5), (1.0, -1.4, .95), (2.2, -3.4, .15)]],
    [[(-1.8, .4, .9), (-.4, .0, 1.65), (1.2, -1.2, 1.3), (2.2, -2.5, .75), (1.6, -3.9, .15)], [(-.9, -.2, 1.1), (-.8, -1.6, .7), (-1.5, -2.8, .15)]]]


def strokes(curves, x, y):
    """How deep inside a place is, and how far along the nearest curve."""
    deep, along = np.full(x.shape, -9.), np.zeros(x.shape)
    for points in curves:
        q = np.array(points)
        t = np.linspace(0, len(q) - 1, 90)
        # Smooth through the points.
        i = np.clip(t.astype(int), 0, len(q) - 2)
        f = (t - i)[:, None]
        m = np.gradient(q, axis=0)
        k = (2 * f**3 - 3 * f**2 + 1) * q[i] + (f**3 - 2 * f**2 + f) * m[i] + (3 * f**2 - 2 * f**3) * q[i + 1] + (f**3 - f**2) * m[i + 1]
        d = k[:, 2] - np.hypot(x[..., None] - k[:, 0], y[..., None] - k[:, 1])
        best = d.max(-1)
        along = np.where(best > deep, t[d.argmax(-1)] / t[-1], along)
        deep = np.maximum(deep, best)
    return deep, along


def heat(deep, along):
    """Which of the four colours: hot inside and near the root, dark blue around it and at the tips."""
    h = np.minimum(deep / .44, 3.6 * (1.15 - along))
    return np.clip(np.floor(h), 0, 3).astype(int)


every_face = blocks.faces


def seen(g, *cuts):
    """Leaves out what costs time but is never seen: the inner side of the band and the light on the narrow sides of flames."""
    for at, look, side in every_face(g, *cuts):
        axis, way, _ = side
        middle = at.mean(0)
        if g.kind == 'band' and (axis == 0 or axis == 2) and middle[axis] * way < 0:
            continue
        if g.kind == 'flame' and (axis, way) != (2, -1):
            look = [np.clip(look[0] * (1.4, 1.9, 2.4), 0, 1), look[1] * 0, look[2]]
        yield at, look, side


blocks.faces = seen
blocks.Grid.kind = None


def flame(curves):
    """A thin flame that looks to -z. The hot middle is thicker."""
    q = np.concatenate([np.array(k) for k in curves])
    x0, x1 = np.floor((q[:, 0] - q[:, 2]).min()) - 1, np.ceil((q[:, 0] + q[:, 2]).max()) + 1
    y0, y1 = np.floor((q[:, 1] - q[:, 2]).min()) - 1, np.ceil((q[:, 1] + q[:, 2]).max()) + 1
    s = Solid((x0, y0, -.75), (x1, y1, .5), FINE)
    x, y = np.floor(s.x * 2) / 2 + .25, np.floor(s.y * 2) / 2 + .25
    deep, along = strokes(curves, x, y)
    hot = heat(deep, along)
    s.g.put((deep > .02) & (s.z > np.where(hot > 1, -.25, 0)), FIRE[hot] * DAY, FIRE[hot] * OWN)
    s.g.kind = 'flame'
    return s.g


def waves(p, seed, parts, around=AROUND):
    """Soft noise from 0 to 1 that ends where it began."""
    r = np.random.default_rng(seed)
    v = sum(r.uniform(.5, 1) * np.sin(np.asarray(p) * 2 * np.pi * k / around + r.uniform(0, 7)) for k in parts)
    return np.clip(.5 + .5 * v / (len(parts) * .6), 0, 1)


def burnt(p):
    """How many half units of the upper hem the fire has eaten."""
    return np.round(2.6 * waves(p, 5, (4, 7, 11))).astype(int)


def cloth(p, j):
    """Black cloth in a wide weave with one thread in four that can glow. Where it does is decided while it moves."""
    deep = j - burnt(p)
    twill = (p + 2 * j) % 8
    v = np.where(j >= ROWS - 1, 3, np.where(j == ROWS - 2, 0, 1 + (twill > 4)))
    thread = (twill < 2) & (deep > 1) & (j < ROWS - 1)
    base = np.where((deep <= 1)[..., None], FIRE[np.where(deep <= 0, 1, 0)] * DAY, COAL[v])
    core = twill < 1
    glow = np.where((deep <= 1)[..., None], FIRE[np.where(deep <= 0, 1, 0)] * OWN, np.where(thread[..., None], np.where(core[..., None], EMBER[1], EMBER[0]), 0))
    return base, glow


def band():
    s = Solid((-11, -14, -11), (11, -8, 12), FINE)
    x, z = s.x, s.z
    side = np.maximum(np.abs(x), np.abs(z))
    way = np.where(np.abs(z) >= np.abs(x), np.where(z < 0, x + 9.5, 47.5 - x), np.where(x > 0, 28.5 + z, 66.5 - z))
    p = np.floor(way * 2).astype(int) % AROUND
    j = np.floor((s.y + 11 + HIGH) * 2).astype(int)
    on = (side > 9) & (side < 9.5) & (j >= burnt(p)) & (j < ROWS)
    base, glow = cloth(p, np.clip(j, 0, ROWS - 1))
    s.g.put(on, base, glow)
    s.g.kind = 'band'
    return s.g


def knot():
    """One turn of the cloth over the ends, with a crease that still burns."""
    s = Solid((-3, -14, 9), (3, -8, 12), FINE)
    x, y, z = np.floor(s.x * 2) / 2 + .25, np.floor((s.y + 11) * 2) / 2 + .25, s.z
    round_ = np.maximum(np.abs(x) - 1, 0) * .5 + np.maximum(np.abs(y) - 1, 0) * .5
    on = (np.abs(x) + .35 * np.abs(y) < 2.3) & (np.abs(y) < 2.5) & (z > 9) & (z < 11.5 - round_)
    lean = x + y * .5
    crease = (np.abs(lean - .25) < .3) & (np.abs(y) < 2)
    v = np.where(np.abs(x) + .35 * np.abs(y) > 1.8, 4, np.where(lean > .8, 1, np.where(lean < -.8, 3, 2)))
    level = np.where(np.abs(y) < 1, 1, 0)
    s.g.put(on, np.where(crease[..., None], FIRE[level] * DAY, COAL[v]), np.where(crease[..., None], FIRE[level] * OWN, 0))
    return s.g


def tail(hand, long=19):
    """Cloth that turns into a flame. Its edges burn first, so a dark point reaches into the fire."""
    s = Solid((-4, 0, -1), (4, long + 1, 1), FINE)
    x, y = (np.floor(s.x * 2) / 2 + .25) * hand, np.floor(s.y * 2) / 2 + .25
    # It widens on one side first, then on the other.
    half = np.where(x > 0, np.interp(y, (0, 1.4, 1.6, 3.4, 3.6), (1, 1, 1.5, 1.5, 2)), np.interp(y, (0, 2.4, 2.6, 5.9, 6.1), (1, 1, 1.5, 1.5, 2)))
    deep, along = strokes([[(0, 6.0, 2.0), (.0, 9.5, 2.05), (-.2, 12.0, 1.75), (-.6, 14.2, 1.25), (-.4, 16.4, .75), (.8, 18.7, .15)],
                           [(.8, 10.4, 1.3), (1.9, 12.4, .85), (2.4, 14.8, .15)]], x, y)
    edge = 11.2 - 2.0 * np.abs(x - .25)
    fire = y > edge
    on = np.where(y > 7, deep > .02, np.abs(x) < half) & (s.z > 0) & (s.z < .5)
    i, k = np.floor(y * 2).astype(int), np.floor(x * 2).astype(int)
    twill = (k + 2 * i) % 8
    rim = half - np.abs(x) < .5
    # The heat counts from where the cloth ends.
    hot = np.clip(np.floor(np.minimum(np.minimum(deep / .5, (y - edge) / .5 + 1), (18.9 - y) / 1.2)), 0, 3).astype(int)
    level = np.where(fire, hot, np.where(rim & (y > 5.5), 0, -1))
    v = np.where(rim, 3, 1 + (twill > 4))
    thread = (twill < 2) & ~rim & ~fire
    ember = np.where((twill < 1)[..., None], EMBER[1], EMBER[0])
    s.g.put(on, np.where((level >= 0)[..., None], FIRE[level] * DAY, COAL[v]),
            np.where((level >= 0)[..., None], FIRE[level] * OWN, np.where(thread[..., None], ember, 0)))
    return s.g


if __name__ == "__main__":
    save(FOLDER + "-band.gz", band(), cut=4, rows=4, deep=4)
    save(FOLDER + "-knot.gz", knot(), cut=4)
    for hand, side in ((1, "left"), (-1, "right")):
        save(f"{FOLDER}-{side}.gz", tail(hand), rows=4, edge=4)
    for n, curves in enumerate(FLAMES):
        save(f"{FOLDER}-flame-{n}.gz", flame(curves), cut=6, rows=4)
