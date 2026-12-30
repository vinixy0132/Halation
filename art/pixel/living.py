"""Headbands on which something moves. Places are half units: along the band from the right end of the forehead once around
the head (152 of them), and down it. What shines is a picture of its own, the mod decides how bright it is where and when."""
from bands import *

AROUND, NIGHT, SKY, PINK = 152, 0x0B0E18, 0x2C7BF0, 0xF59AB8
HIGH, ROWS = 2.5, 10


def c(color):
    return rgb(color)[0]


def pick(*cases, other):
    """The colour of the first case that holds."""
    out = np.broadcast_to(np.asarray(other, float), (*cases[0][0].shape, 3)).copy()
    for where, color in reversed(cases):
        out = np.where(where[..., None], color, out)
    return out


def noise(p, seed, step=1):
    r = np.random.default_rng(seed).random(4096)
    return r[(np.asarray(p) // step) % 4096]


def night(p, j):
    """For the dragon: black silk with small clouds."""
    r = np.hypot((p % 19 - 9) * .55, j - 6.5 + 3 * ((p // 19) % 2))
    cloud = (np.abs(r - 2.2) < .5) & (j < 8 - 3 * ((p // 19) % 2))
    return pick((cloud, c(0x1C2C58)), ((j == 0) | (j == ROWS - 1), c(0x27448E)), other=c(NIGHT)), ((j == 0) | (j == ROWS - 1))[..., None] * c(0x163C9A)


def navy(p, j):
    """The cloth behind the steel, with a thin line of light along both hems."""
    line = (j == 1) | (j == ROWS - 2)
    return pick((line, c(0x2A66D8)), other=c(0x0B1330)) * (1 + .12 * ((p // 2 + j // 2) % 2))[..., None], line[..., None] * c(0x1E62E0)


def loop(paint):
    s = Solid((-11, -16, -11), (11, -6, 12), .5)
    x, z = s.x, s.z
    side = np.maximum(np.abs(x), np.abs(z))
    on = (side > 9) & (side < 9.5) & (np.abs(s.y + 11) < HIGH)
    way = np.where((z < -9) & (np.abs(x) < 9.5), x + 9.5, np.where(x > 9, 28.5 + z, np.where(z > 9, 47.5 - x, 66.5 - z)))
    p, j = np.floor(way * 2).astype(int) % AROUND, np.clip(np.floor((s.y + 11 + HIGH) * 2).astype(int), 0, ROWS - 1)
    base, glow = paint(p, j)
    s.g.put(on, np.clip(base, 0, 1), np.clip(glow, 0, 1))
    knot = np.maximum(np.maximum(np.abs(x) - 1.5, np.abs(s.y + 11) - 1.6), np.abs(z - 10) - 1) < 0
    base, glow = paint(np.floor(47.5 * 2 - x * 2).astype(int), j)
    s.g.put(knot, np.clip(base * .92, 0, 1), np.clip(glow, 0, 1))
    return s.g


def tail(paint, hand, long=16):
    s = Solid((-3, 0, -1), (3, long + 2, 1), .5)
    on = (np.abs(s.x) < 1.5) & (s.y < long + hand * s.x * .8) & (s.z > 0) & (s.z < .5)
    # The cloth runs down here.
    run, over = np.floor(s.y * 2).astype(int), np.floor((s.x + 1.5) * 2).astype(int)
    j = np.clip(over + 2, 0, ROWS - 1)
    if paint in (night, navy):
        # The lines along the hems belong at the edges here too.
        hem = 0 if paint is night else 1
        j = np.where(over <= 0, hem, np.where(over >= 5, ROWS - 1 - hem, j))
    base, glow = paint(run + 60 + 38 * (hand > 0), j)
    s.g.put(on, np.clip(base, 0, 1), np.clip(glow, 0, 1))
    return s.g


def plate():
    """Blue steel for the forehead: a bright rim, rivets at both ends."""
    s = Solid((-8, -14, -11), (8, -8, -9), .5)
    x, y = s.x, s.y + 11
    on = (np.abs(x) < 7.5) & (np.abs(y) < 2) & (np.abs(x) + np.abs(y) < 8.6) & (s.z < -9.5) & (s.z > -10.5)
    # Two slanted streaks of sky on dark blue, as in a polished blade.
    lean = x + y * 1.2
    v = .30 - .06 * y + .55 * (np.abs(lean + 3.4) < 1.3) + .32 * (np.abs(lean + .9) < .5) + .30 * (np.abs(lean - 4.4) < .8)
    base = rgb(0x0E2350, 0x1B3F86, 0x2F66C2, 0x4F92EA, 0x8CC4FF, 0xDDF1FF)[(np.clip(v, 0, .999) * 6).astype(int)]
    rivet = np.hypot(np.abs(x) - 6.3, y) < .6
    rim = (np.abs(y) > 1.5) | (np.abs(x) > 7)
    base = pick((rivet, c(0xEAF6FF)), (rim, c(0x9FD0FF) * (.95 - .13 * (y > 0))[..., None]), other=base)
    s.g.put(on, np.clip(base, 0, 1))
    return s.g
