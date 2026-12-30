"""The koi headband: a strip of cloth that holds water between two cords, its knot and ends, three fish and a petal.
The water itself moves and is painted by the mod. Everything here is a quarter of a unit fine."""
from living import *

OUT = "../../core/src/main/resources/vista/sculpts/px-"
CLOTH = (0x070A18, 0x0C1228, 0x141D40, 0x20306A, 0x32509C, 0x5A86D0)
SILK = (0x080E24, 0x0D1838, 0x142858, 0x1D3F86, 0x2F68BC, 0x64A0E0, 0xB0D6F6, 0xEEF7FF)
WHITE_FISH = (0x5E7AAA, 0x94ACD0, 0xC6D5E8, 0xEAF0F7, 0xFFFFFF)
RED = (0x6E1018, 0xA31C1C, 0xD2301F, 0xEE4C2C, 0xFF7A54)
GOLD = (0x7A3E0E, 0xB56C14, 0xE0981E, 0xF6BC38, 0xFFE28C)
BLUE = (0x111B44, 0x1C3576, 0x2B52AA, 0x3F72D6, 0x7EA8F2)


def tones(colors, v):
    return rgb(*colors)[np.clip((v * len(colors)).astype(int), 0, len(colors) - 1)]


def band():
    s = Solid((-11, -14.5, -11), (11, -7.5, 13), .25)
    x, z, y = s.x, s.z, s.y + 11
    side, high = np.maximum(np.abs(x), np.abs(z)), np.abs(y)
    way = np.where((z < 0) & (np.abs(z) >= np.abs(x)), x + 9.5, np.where((x > 0) & (np.abs(x) > np.abs(z)), 28.5 + z,
          np.where(z > 0, 47.5 - x, 66.5 - z)))
    bed = (side > 9) & (side < 9.25) & (high < 2.5)
    s.g.put(bed, rgb(0x050914)[0])
    # Two cords hold the water. Their upper sides catch the light, and a twist runs along them.
    cord = (side > 9) & (high > 2) & (side < 9.75) & (high < 2.5)
    twist = np.floor(way * 4 + (high - 2) * 4).astype(int) % 8 < 2
    v = np.where(y < 0, .46, .30) + .20 * (twist & (side > 9.5)) + .16 * ((y < 0) & (high > 2.25))
    s.g.put(cord, tones(CLOTH, v))
    knot(s, x, y, z)
    return s.g


def knot(s, x, y, z):
    """The cloth is pulled together over the water, one end goes around it and a second time across."""
    side = np.abs(x)
    high = .95 + .30 * side - .02 * side ** 2
    k = y / high
    fold = np.cos(np.pi * 3.2 * k + .5 * np.sign(x))
    deep = np.interp(side, (0, 1.2, 3, 4.6), (1.5, 1.3, .75, .35)) * np.sqrt(np.clip(1.08 - k ** 2, 0, 1)) + .15 * (fold > .2)
    pulled = (np.abs(k) < 1) & (side < 4.7 - .9 * k ** 2) & (z > 9) & (z < 9.45 + deep)
    v = .40 + .20 * fold - .16 * k + .05 * side / 4.7 - .22 * (side < 1.9) + .10 * (side > 4.2 - .9 * k ** 2)
    s.g.put(pulled, tones(CLOTH, v))

    def turn(rx, ry, rz, lean, cz, lift):
        a, b = x * np.cos(lean) + y * np.sin(lean), y * np.cos(lean) - x * np.sin(lean)
        d = np.abs(a / rx) ** 3 + np.abs(b / ry) ** 3 + np.abs((z - cz) / rz) ** 2.2
        ridge = np.cos(np.pi * 1.5 * b / ry * (1 if ry < 1.5 else 0) + np.pi * 1.6 * a / rx * (0 if ry < 1.5 else 1))
        s.g.put((d < 1) & (z > 9), tones(CLOTH, lift + .13 * ridge - .20 * y / 2.3 - .10 * np.abs(a / rx) ** 3))
    turn(1.45, 2.45, 1.7, .10, 10.2, .46)
    turn(2.0, .95, 1.75, -.55, 10.65, .62)


def end(hand, long):
    """Dark silk that gets as thin and light as a fin at its end, with rays and a fork. The mod makes it wider towards the end."""
    s = Solid((-2, 0, -.5), (2, long, .5), .25)
    x, y = s.x * hand, s.y
    a, t = x / 2, y / long
    # The outer lobe is the longer one.
    lobe = np.interp(a, (-1, -.80, -.12, .02, .75, 1), (long - 2.4, long - 2.1, long - 5.2, long - 5.2, long - .1, long - .9))
    on = y < lobe
    fold = np.abs(a + .15 - .15 * np.sin(t * 4)) < .14
    on &= (s.z > 0) & (s.z < np.where(fold & (t < .75), .5, .25))
    ray = np.floor(np.abs(a + .05) * 8 / 2) % 2 == 0
    late = np.clip((t - .34) / .62, 0, 1)
    v = .13 + .50 * late ** 1.25 + .125 * (ray & (t > .3)) + .09 * fold - .07 * (np.abs(a) > .85) * (t < .5) + .13 * (y > lobe - .6)
    s.g.put(on, tones(SILK, v), tones(SILK, v) * (.40 * late)[..., None])
    return s.g


def blot(x, y, *spots):
    """Patches with a slightly uneven edge. A spot is its middle, half its length and half its width."""
    d = np.min([((x - a) / w) ** 2 + ((y - b) / h) ** 2 for a, b, w, h in spots], 0)
    return d + .22 * np.sin(x * 3.1 + y * 2.3) * np.sin(y * 3.7 - x * 1.3) < 1


def fish(kind):
    """Seen from above, head to +x. It looks to -z and lies on z = 0. The mod adds the fins and lets it bend."""
    s = Solid((-5, -2, -1.25), (5, 2, 0), .25)
    x, y, z = s.x, s.y, -s.z
    at = (-4.4, -3.4, -1.8, 0, 1.6, 2.8, 3.6, 4.1, 4.5)
    wide = np.interp(x, at, (.24, .38, .76, 1.14, 1.30, 1.18, .98, .80, .50))
    r = np.abs(y) / wide
    tall = wide * .80 * np.sqrt(np.clip(1 - r ** 2, 0, 1)) + .12
    on = (r < 1) & (z < tall) & (x < 4.5)
    v = .56 - .30 * y / wide + .26 * (1 - r) - .24 * (r > .72)
    # Behind the head the edge of the gills, and a line of wet light on the back.
    gill = (np.abs(x - 2.35 + .5 * r ** 2) < .13) & (r > .4)
    wet = (np.abs(y + .38 * wide) < .13) & (np.floor(x * 4) % 7 < 5) & (x < 2)
    v = v - .16 * gill + .22 * wet
    if kind == 0:
        spots = blot(x, y, (2.95, 0, .72, .62), (.55, .15, 1.30, 1.15), (-2.7, -.1, 1.0, .8), (-4.2, 0, .6, .7))
        color = np.where(spots[..., None], tones(RED, v), tones(WHITE_FISH, v))
    elif kind == 1:
        scale = ((np.floor(x * 4) + 2 * (np.floor(y * 4) % 2)) % 4 == 0) & (x < 2) & (x > -3) & (r < .85)
        color = tones(GOLD, v - .18 * scale)
    else:
        spots = blot(x, y, (1.0, -.45, 1.0, .75), (-1.0, .40, .9, .65), (-4.0, 0, .9, .7), (3.2, .35, .45, .4))
        color = np.where(spots[..., None], tones(BLUE, v), tones(WHITE_FISH, v))
    # Its sides lie deeper in the water.
    color = np.where((z < .25)[..., None], color * .70 + rgb(0x1A3E78)[0] * .22, color)
    s.g.put(on, color, color * .08)
    # The fin on its back is a low ridge of rays.
    ridge = (np.abs(y) < .25) & (x > -2.3) & (x < 1.2) & (z < tall + .28 - .05 * np.abs(x))
    rays = np.floor(x * 4) % 3 == 0
    s.g.put(ridge & ~on, np.where(rays[..., None], color * .84, color * .86 + .14), color * .08)
    eye = (np.abs(x - 3.5) < .26) & (np.abs(np.abs(y) - .66) < .12) & on
    s.g.put(eye, rgb(0x080A14)[0])
    return s.g


def petal():
    s = Solid((-1.5, -1, -.25), (1.5, 1, 0), .25)
    x, y = s.x, s.y
    # Pointed where it grew, wide and notched at the other end.
    on = (np.abs(y) < np.interp(x, (-1, -.5, .1, .6, .8), (.1, .4, .6, .5, .3))) & (x > -1) & (x < .8) & ~((x > .5) & (np.abs(y) < .13))
    s.g.put(on, tones((0xD9688E, 0xF193B0, 0xFBBCCE, 0xFFE4EC), .30 + .28 * (x + 1.2) - .3 * y))
    return s.g


if __name__ == "__main__":
    save(OUT + "band-koi.gz", band(), cut=8, deep=0, polish=(.12, .5))
    for hand, side, long in ((1, "left", 17), (-1, "right", 14)):
        save(f"{OUT}band-koi-{side}.gz", end(hand, long), cut=4, rows=4, edge=4, polish=(.16, .5))
    for kind in range(3):
        save(f"{OUT}koi-{kind}.gz", fish(kind), cut=4, polish=(.22, .5))
    save(OUT + "koi-petal.gz", petal())
