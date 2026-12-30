"""Headbands: a strip of cloth close to the head, tied at the back. One shape, a paint for each.
A paint gets the place on the cloth in half units, along it and down it, and how many of those it is high."""
from things import *

BLACK, WHITE = 0x17181E, 0xECEDF2
# The pattern of an old neckerchief. # is a line, + a fainter one.
NECKERCHIEF = ["+.+.+.+.+.+.+.+.", "................", "..###.......+...", ".#...#.....+#+..", ".#.#.#......+...", "..##.#..........", "....#.....+...+.", "+.+.+.+.+.+.+.+."]


def cloth(color, i, j, high):
    """One colour with a soft weave, a lit upper and a shaded lower hem."""
    light = 1 + .045 * ((i // 2 + j // 2) % 2) + .10 * (j == 0) - .16 * (j == high - 1)
    return rgb(color)[0] * light[..., None]


def plain(color):
    return lambda i, j, high: cloth(color, i, j, high)


def paisley(color):
    marks = np.array([[".+#".index(k) for k in row] for row in NECKERCHIEF])

    def paint(i, j, high):
        # One of the drops sits in the middle of the forehead. The narrow ends show the pattern without its hems.
        mark = marks[(j + (high < 8)) % 8, (i + 4) % 16][..., None]
        base = cloth(color, i, j, high)
        return np.where(mark == 2, rgb(WHITE)[0] * .96, np.where(mark == 1, base * .45 + rgb(WHITE)[0] * .5, base))
    return paint


def end(paint, high, long, hand):
    """Hangs down from y = 0 and is cut off at a slant. hand is the side it hangs on."""
    s = Solid((-3, 0, -1), (3, long + 2, 1), .5)
    wide = min(high, 1.5)
    on = (np.abs(s.x) < wide) & (s.y < long + hand * s.x * .8) & (s.z > 0) & (s.z < .5)
    # The cloth runs down here, so along and down change places.
    i, j = np.floor(s.y * 2).astype(int), np.floor((s.x + wide) * 2).astype(int)
    color = paint(i, np.clip(j, 0, int(wide * 4) - 1), int(wide * 4))
    s.g.put(on, np.clip(color, 0, 1))
    return s.g


# Paint, half its height, length of the ends.
BANDS = {'black': (plain(BLACK), 2, 15), 'white': (plain(WHITE), 2, 15), 'paisley': (paisley(BLACK), 2, 15)}
