"""The companions: a foil star, a flame, a hooded ghost and a dragon. The planet, the crystal and the koi come from Blender.
Every part is drawn around the point it turns about, and its front looks to -z."""
import sys
from things import *

PATH = "../../core/src/main/resources/vista/sculpts/px-pet-"


def ball(x0, y0, z0, r, rx=1, ry=1, rz=1):
    return lambda x, y, z: (np.sqrt(((x - x0) / rx) ** 2 + ((y - y0) / ry) ** 2 + ((z - z0) / rz) ** 2) - r) * min(rx, ry, rz)


def join(*forms, soft=1.5):
    """One surface over several shapes, with a round corner where they meet."""
    def form(x, y, z):
        d = forms[0](x, y, z)
        for f in forms[1:]:
            e = f(x, y, z)
            k = np.clip(.5 + .5 * (e - d) / soft, 0, 1)
            d = e + (d - e) * k - soft * k * (1 - k)
        return d
    return form


def both(form):
    return lambda x, y, z: form(np.abs(x), y, z)


def blotch(x, y, z, seed, size):
    """Soft random patches in space."""
    r = np.random.default_rng(seed)
    table = r.random((32, 32, 32))
    out = 0
    for much, s in ((.65, size), (.35, size / 2)):
        p = [np.asarray(k) / s + 40 for k in (x, y, z)]
        i = [np.floor(k).astype(int) for k in p]
        f = [(k - j) ** 2 * (3 - 2 * (k - j)) for k, j in zip(p, i)]
        for c in range(8):
            o = [c >> b & 1 for b in range(3)]
            w = np.prod([np.where(b, k, 1 - k) for b, k in zip(o, f)], 0)
            out = out + much * w * table[tuple((j + b) % 32 for j, b in zip(i, o))]
    return out


def tones(s, where, colors, tone, light=None, dye=True):
    """Paints cubes that are there already."""
    c = rgb(*colors)
    i = np.clip((np.broadcast_to(tone, s.x.shape) * len(c)).astype(int), 0, len(c) - 1)
    where = where & s.g.full
    s.g.put(where, c[i], None if light is None else c[i] * np.array(light)[i][..., None], dye)


# ---------------------------------------------------------------------------------------------------- foil star

FOIL = (0x120729, 0x251050, 0x3C1A82, 0x5B2BB8, 0x8148E0, 0xB07CFA, 0xDDBBFF, 0xFFF4FF)


def star():
    s = Solid((-14.7, -14.7, -5.6), (14.7, 14.7, 5.6), .7)
    r, way = np.hypot(s.x, s.y), np.arctan2(s.x, -s.y)
    turn = way / (2 * np.pi / 5) + .5
    part = np.abs(turn % 1 - .5) * 2 * np.pi / 5
    # The straight edge from a point to the corner between two points, with both rounded.
    a, b = np.array([15.6, 0]), 7.2 * np.array([np.cos(np.pi / 5), np.sin(np.pi / 5)])
    n = np.array([b[1] - a[1], a[0] - b[0]])
    n = n / np.hypot(*n)
    deep = -((r * np.cos(part) - a[0]) * n[0] + (r * np.sin(part) - a[1]) * n[1])
    deep = -np.log(np.exp(-deep / .9) + np.exp((r - 13.6) / .9)) * .9
    puff = np.sqrt(np.clip(deep - .6, 0, 99) / 5) * 4.6
    skin = (deep > .6) & (np.abs(s.z) < puff)
    seam = (deep > -.5) & (np.abs(s.z) < .6)
    # Every point is folded along its middle. Each of the two slopes looks its own way and has one plain tone.
    arm = np.floor(turn) * 2 * np.pi / 5
    face = arm + np.where(turn % 1 > .5, 1, -1) * 1.0
    lit = np.cos(face + .75)
    tone = .47 + .27 * lit + .016 * (deep - 6)
    ridge = (part < .055 + .25 / np.maximum(r, 1)) & (r > 2)
    tone = np.where(ridge, tone + .16, tone)
    crimp = np.sin(way * 34) > .1
    tone = np.where(deep < 1.5, .30 + .15 * crimp + .12 * lit, tone)
    shine = ((s.x + 2.6) * .8 + (s.y + 4.4) * .6) ** 2 / 1.9 + ((s.x + 2.6) * -.6 + (s.y + 4.4) * .8) ** 2 / 9 < 1
    tone = np.where(shine | (np.hypot(s.x + 5.4, s.y + 1.3) < .9), .99, tone)
    c = rgb(*FOIL)
    pick = lambda t: c[np.clip((t * len(c)).astype(int), 0, len(c) - 1)]
    s.g.put(seam, pick(np.where(crimp, .55, .33)))
    s.g.put(skin, pick(tone))
    return s.g


def neck():
    """Where the ribbon is tied: the gathered foil and a small bow."""
    s = Solid((-5, -1, -3), (5, 7, 3), .5)
    s.lay(lambda x, y, z: np.maximum(np.hypot(x, z) - (.7 + np.abs(y - 2.6) * .42), np.maximum(-y - 1, y - 4.8)), FOIL, .5, .3)
    loop = lambda x, y, z: np.maximum(np.abs(np.hypot((np.abs(x) - 2.0) * .75, y - 2.4 + .3 * np.abs(x)) - 1.1) - .42, np.abs(z + .6) - .7)
    s.lay(loop, GOLD, .55, .35, dye=False)
    s.lay(box(-.8, 1.7, -1.6, .8, 3.3, .8), GOLD, .72, .3, dye=False)
    return s.g


# ---------------------------------------------------------------------------------------------------- flame

FLAME = (0x1C0F52, 0x2B1C93, 0x2F45D0, 0x2C7DF0, 0x3BB9FA, 0x7FE6FF, 0xCFF9FF, 0xFFFFFF)


def wisp():
    s = Solid((-12, -27, -12), (12, 9, 12))
    way, up = np.arctan2(s.x, -s.z), -s.y
    # Tongues of their own height stand around the long one in the middle.
    tongues = [(2.25, 17), (-1.7, 14), (1.15, 11.5), (-.62, 13.5), (3.5, 12)]
    core = lambda x, y, z: np.hypot(x, z) - np.where(-y < 1, np.sqrt(np.clip(62 - np.minimum(-y - 1, 0) ** 2, 0, 99)),
                                                     7.9 * np.clip(1 - (-y - 1) / 25, 0, 1) ** 1.35)
    forms = [core]
    for a, h in tongues:
        p = lambda k, out: (np.sin(a) * out, -k, -np.cos(a) * out)
        forms.append(tube([(*p(0, 5.4), 3.2), (*p(h * .5, 8.2), 2.4), (*p(h * .8, 9.0), 1.35), (*p(h, 8.0), .6)])[0])
    body = join(*forms, soft=1.2)
    d = body(s.x, s.y, s.z)
    on = d < 0
    # Hard steps of heat climb up the surface like the outlines in a drawn flame.
    lick = 1.6 * np.sin(way * 3 + .6) + 1.1 * np.sin(way * 5 + 2 + up * .25)
    heat = .80 - (up + lick + 4) / 33 - .012 * np.clip(-up - 3, 0, 9) ** 1.5
    face = np.sqrt((s.x / 6.1) ** 2 + ((up + .6) / 5.0) ** 2)
    heat = np.where((s.z < -2) & (face < 1), .66 + .13 * (face < .80), heat)
    s.g.put(on, rgb(0)[0])
    tones(s, on, FLAME, np.where((s.z < -2) & (face < 1), heat, np.clip(heat, 0, .74)), (.45, .5, .5, .42, .34, .22, .14, .1))
    return s.g


def wisp_eye():
    """Tall and dark, with the light of the flame at the bottom."""
    s = Solid((-2, -3, -1), (2, 3, 1), .5)
    s.g.put((np.abs(s.x) < 1.5) & (np.abs(s.y) < 3) & ~((np.abs(s.x) > 1) & (np.abs(s.y) > 2.5)) & (np.abs(s.z) < .5), rgb(0x0E0A38)[0], dye=False)
    tones(s, s.y > .5, (0x2430A8, 0x2C6CF0, 0x3BB9FA), (s.y - .5) / 2.5, (.3, .4, .4), dye=False)
    tones(s, (s.x < 0) & (s.x > -1) & (s.y < -.5) & (s.y > -2), (0xF4FDFF,), 0, (.8,), dye=False)
    return s.g


# ---------------------------------------------------------------------------------------------------- ghost

CLOTH = (0x20213F, 0x343A66, 0x4F5B90, 0x7787B8, 0xA6B8DA, 0xD2E0F2, 0xF6FBFF)
TRIM = (0x0C3B4A, 0x14697A, 0x2BA5A8, 0x74E0CF)


def ghost():
    s = Solid((-11, -12, -10), (11, 17, 13))
    way = np.arctan2(s.x, -s.z)
    hood = join(ball(0, -3.2, .3, 7.4, 1, 1.06, 1), tube([(0, -7, 3, 4.4), (0, -9, 7, 2.6), (0, -7.6, 10.4, 1.0)])[0], soft=2.5)

    def cloak(x, y, z):
        a = np.arctan2(x, -z)
        low = np.clip((y - 1) / 14, 0, 1)
        fold = np.sin(a * 7 + 1.2 * np.sin(y * .22)) * (.2 + .65 * low)
        wide = 6.4 + 1.3 * np.sin(np.clip(y / 6, 0, 1) * np.pi / 2) + 1.4 * low ** 2
        hem = 13.0 + 2.4 * np.sin(a * 3 + .7) * .8 + .8 * np.sign(np.sin(a * 9))
        return np.maximum(np.hypot(x, z) - wide - fold, np.maximum(-y, y - hem))
    all_ = join(hood, cloak, soft=1.6)
    d = all_(s.x, s.y, s.z)
    s.lay(all_, CLOTH, .53, .34, detail=lambda x, y, z, d: np.where(y > 2, .13 * np.sin(np.arctan2(x, -z) * 7 + 1.2 * np.sin(y * .22)), 0)
          - .10 * np.clip((y - 6) / 9, 0, 1) - .1 * (np.abs(y - 2.6) < 1.2))
    # Below, the cloth is hollow and dark.
    s.cut(lambda x, y, z: np.maximum(np.hypot(x, z) - 5.4, 10.6 - y))
    dark = (np.hypot(s.x, s.z) < 6.0) & (s.y > 8)
    tones(s, dark, (0x0E0E22, 0x20213F), .3)
    # The opening of the hood: an edge that stands out and a hole behind it.
    ring = np.sqrt((s.x / 5.1) ** 2 + ((s.y + 2.7) / 5.6) ** 2)
    rim = (ring < 1.22) & (ring > .92) & (s.z < -2.5) & (s.z > -8.6) & (d < 1.1)
    s.g.put(rim, rgb(*TRIM)[np.clip((2.6 - s.y * .22 - s.x * .08 + .5 * (np.floor(np.arctan2(s.x, s.y + 2.7) * 6) % 2)).astype(int), 0, 3)], dye=True)
    s.g.full &= ~((ring < .95) & (s.z < -2.6))
    tones(s, (ring < 1.0) & (s.z < -1.4), (0x05050F, 0x0B0A1C, 0x15132E), np.clip((ring - .45) * 1.4, 0, .99), dye=False)
    # A row of stitches above the hem.
    stitch = (np.abs(s.y - 9.0 - 1.2 * np.sin(way * 3 + .7)) < .55) & (np.sin(way * 21) > -.3) & (d > -1.5)
    tones(s, stitch, TRIM, .7, (.2, .3, .4, .4))
    return s.g


def ghost_eye():
    s = Solid((-2, -2, -1), (2, 2, 1), .5)
    s.lay(ball(0, 0, 0, 1, 1.05, 1.7, .9), (0x2BA5A8, 0x4FE8DC, 0xA8FFF0), .62, .3, (.5, .5, .5))
    return s.g


def sleeve():
    """Hangs from its shoulder at 0 and opens in front, with nothing in it but dark."""
    s = Solid((-4, -3, -10), (4, 5, 3))
    s.lay(lambda x, y, z: np.maximum(np.hypot(x, (y - .9 * np.clip(-z / 9, 0, 1)) * .9) - (2.0 + 1.3 * np.clip(-z / 9, 0, 1)), np.maximum(z - 2, -z - 9)),
          CLOTH, .55, .34)
    s.cut(lambda x, y, z: np.maximum(np.hypot(x, y - .9) - 2.2, z + 7.5))
    tones(s, (np.hypot(s.x, s.y - .9) < 2.4) & (s.z < -6), (0x0B0A1C,), 0, dye=False)
    tones(s, (s.z < -8) & (np.hypot(s.x, s.y - .9) >= 2.4), TRIM, .55)
    return s.g


def lamp():
    """Hangs from a hook at 0."""
    s = Solid((-4, 0, -4), (4, 12, 4))
    s.lay(lambda x, y, z: np.maximum(np.abs(np.hypot(x, y - 1.8) - 1.5) - .55, np.abs(z) - .6), IRON, .6, .3, dye=False)
    s.lay(lambda x, y, z: np.maximum(np.maximum(np.abs(x), np.abs(z)) - (1.2 + (y - 3) * 1.1), np.maximum(3 - y, y - 5)), IRON, .62, .35, dye=False)
    s.lay(box(-3, 10, -3, 3, 11.6, 3), IRON, .5, .35, dye=False)
    s.lay(box(-2.4, 5, -2.4, 2.4, 10, 2.4), (0xC4561A, 0xF08A24, 0xFFC04A, 0xFFE58A, 0xFFFBE0), .5, 0,
          (.7, .8, .9, .9, .9), lambda x, y, z, d: .42 - .16 * np.hypot(np.minimum(np.abs(x), np.abs(z)), (y - 8) * .8), dye=False)
    for i in (-1, 1):
        for j in (-1, 1):
            s.lay(box(i * 2.5 - .5, 5, j * 2.5 - .5, i * 2.5 + .5, 10, j * 2.5 + .5), IRON, .55, .3, dye=False)
    return s.g


# ---------------------------------------------------------------------------------------------------- dragon

HIDE = (0x0B0B16, 0x161728, 0x23253D, 0x353857, 0x4D5278, 0x7179A0, 0xA3AECB)
BELLY = (0x5E1B12, 0x93311A, 0xC85523, 0xEB8436, 0xFFB65C)
BONE = (0x3B3038, 0x6E5F63, 0xA5968F, 0xD8CDBB, 0xF8F2E2)
SAIL = (0x3A0A18, 0x6B1220, 0xA32324, 0xD84A26, 0xF7832F, 0xFFBE5A)


def scales(x, y, z, d=0):
    row = np.floor((y + z * .5) / 1.5)
    return np.where((np.floor(x / 1.5 + row * .5) + row) % 3 == 0, .09, 0)


def drake_body():
    s = Solid((-6, -9, -8), (6, 7, 9))
    form = join(ball(0, 0, 1, 5, 1, .98, 1.35), tube([(0, -1, -3, 3.8), (0, -4, -5.2, 2.9), (0, -7, -6, 2.4)])[0], soft=3)
    s.lay(form, HIDE, .48, .34, detail=lambda x, y, z, d: scales(x, y, z))
    chest = (np.abs(s.x) < 2.9) & ((s.y > 2.6) | (s.z < -5.2 + .35 * (s.y + 3)))
    tones(s, chest, BELLY, .62 - .05 * (s.y + 1) + .16 * ((np.floor(s.y * .5 + s.z * .25)) % 2), (.0, .05, .1, .1, .1), dye=False)
    for z, h in ((-3.6, 3.0), (-.6, 3.4), (2.4, 3.0), (5.2, 2.4)):
        at = -6.2 + .10 * (z - .5) ** 2 + (1.0 if z < -3 else 0)
        s.lay(lambda x, y, k: np.maximum(np.abs(x) - .9, np.maximum(np.abs(k - z - (y - at) * -.5) - (y - at + h) * .55, np.maximum(at - h - y, y - at - 1.5))), SAIL, .66, .3, dye=False)
    return s.g


def drake_head():
    """The neck holds it at 0."""
    s = Solid((-8, -13, -12), (8, 5, 7))
    skull = join(ball(0, -2.6, -2, 5.1, 1.02, .9, .98), box(-2.9, -2.4, -11, 2.9, 1.6, -4, 1.4), soft=2.2)
    s.lay(skull, HIDE, .52, .34, detail=lambda x, y, z, d: scales(x, y, z) * (z > -5))
    s.lay(box(-2.5, 1.6, -10, 2.5, 3.0, -2, .6), BELLY, .5, .3, dye=False)
    # Brows that make it look sure of itself, nostrils and two teeth.
    s.lay(both(tube([(1.8, -4.2, -6.6, .9), (4.2, -5.6, -5.0, 1.2), (5.4, -6.2, -2.0, .9)])[0]), HIDE, .7, .3)
    tones(s, (np.abs(np.abs(s.x) - 1.5) < .55) & (s.z < -10) & (np.abs(s.y + 1.5) < .6), (0xFF9A3A,), 0, (.6,), dye=False)
    s.lay(both(box(1.9, 1.5, -10, 2.9, 3.2, -9)), BONE, .8, .1, dye=False)
    horn, along, _ = tube([(2.8, -6.2, -.6, 1.7), (4.4, -9.4, 1.8, 1.35), (5.0, -11.2, 5.2, .75)])
    s.lay(both(horn), BONE, .5, .3, detail=lambda x, y, z, d: .42 * along(np.abs(x), y, z) - .2, dye=False)
    # Fins behind the cheeks.
    fin = lambda x, y, z: np.maximum(np.abs(np.abs(x) - 5.0 - .25 * (z + 1)) - .7, np.maximum(np.abs(y + .8) - (1.0 + .75 * (z + 1)) * (z < 4.6), np.maximum(-z - 1.5, z - 5 + .7 * np.abs((y + .8) % 2 - 1))))
    s.lay(fin, SAIL, .62, .2, dye=False)
    return s.g


def drake_eye():
    s = Solid((-2, -2, -1), (2, 2, 1), .5)
    s.lay(ball(0, 0, .2, 1, 1.75, 1.75, .9), (0xE8741A, 0xFFB02E, 0xFFE36E), .55, .4, (.3, .5, .5), lambda x, y, z, d: .1 * y, dye=False)
    tones(s, (np.abs(s.x) < .6) & (np.abs(s.y) < 1.6), (0x1A0A10,), 0, dye=False)
    tones(s, (s.x < -.4) & (s.x > -1.1) & (s.y < -.4) & (s.y > -1.1), (0xFFFFFF,), 0, (.8,), dye=False)
    return s.g


def drake_tail():
    """Hangs straight down from 0 and is bent along a curve later. The upper side looks to +z."""
    s = Solid((-5, 0, -4), (5, 24, 5))
    s.lay(lambda x, y, z: np.maximum(np.hypot(x, z) - (3.6 - .155 * y), y - 19), HIDE, .5, .32, detail=scales)
    tones(s, (s.z < -.9 + .04 * s.y) & (np.abs(s.x) < 1.9 - .05 * s.y), BELLY, .5 + .2 * (np.floor(s.y / 2) % 2), dye=False)
    for y in (3, 7, 11, 15):
        h = 5.2 - y * .17
        s.lay(lambda x, k, z: np.maximum(np.abs(x) - .7, np.maximum(np.abs(k - y - .5 * (z - 2)) - (h - z) * .6, z - h)), SAIL, .66, .2, dye=False)
    s.lay(lambda x, y, z: np.maximum(np.abs(z) - .7, np.maximum(np.abs(x) - (23.6 - y) * .85, np.abs(x) * -.45 + 18.2 - y)), SAIL, .55, 0,
          detail=lambda x, y, z, d: .3 - .13 * np.abs(x), dye=False)
    return s.g


def drake_foot():
    s = Solid((-3, -2, -4), (3, 6, 3))
    s.lay(join(ball(0, 1, 0, 2.3, .9, 1.2, 1), box(-1.7, 2.6, -2.8, 1.7, 4.6, 1.2, .5), soft=1), HIDE, .52, .34)
    s.lay(lambda x, y, z: np.maximum(np.abs(np.abs(x) - 1.1) - .55, np.maximum(np.abs(z + 3) - .9, np.abs(y - 4.2) - .5)), BONE, .8, .1, dye=False)
    return s.g


def drake_wing():
    """The left one, spread flat to +x. The fingers fan out behind the arm."""
    s = Solid((0, -2, -7), (24, 2, 15))
    arm = [(0, 0, 0), (8, 0, -4.5), (11, 0, -3.5)]
    tips = [(23, 0, 2.5), (17.5, 0, 9.5), (9.5, 0, 13)]
    x, z = s.x, s.z

    def seg(a, b):
        a, b = np.array(a)[[0, 2]], np.array(b)[[0, 2]]
        k = np.clip(((x - a[0]) * (b - a)[0] + (z - a[1]) * (b - a)[1]) / ((b - a) ** 2).sum(), 0, 1)
        return np.hypot(x - a[0] - k * (b - a)[0], z - a[1] - k * (b - a)[1]), k
    # The skin: the corners of the hand and its fingers, with a round bite between every two tips.
    corner = np.array([(0, 0), (8, -4.5), (11, -3.5), (23, 2.5), (17.5, 9.5), (9.5, 13), (1, 7.5)], float)
    inside = np.zeros(x.shape, bool)
    for i in range(len(corner)):
        a, b = corner[i], corner[i - 1]
        with np.errstate(divide='ignore', invalid='ignore'):
            inside ^= ((a[1] > z) != (b[1] > z)) & (x < (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1]) + a[0])
    for a, b in zip(corner[3:6], corner[4:7]):
        m = (a + b) / 2 + (a + b - 2 * np.array([9, 0])) * .16
        inside &= np.hypot(x - m[0], z - m[1]) > np.hypot(*(a - b)) * .40
    bones = np.full(x.shape, 9.)
    for a, b, w in ((arm[0], arm[1], 1.5), (arm[1], arm[2], 1.4), *((arm[2], t, 1.0) for t in tips)):
        d, k = seg(a, b)
        bones = np.minimum(bones, d - w * (1 - .4 * k * (b in tips)))
    far = np.hypot(x - 10, z + 3) / 15
    c = rgb(*SAIL)
    tone = .16 + .62 * far + .14 * ((np.floor(np.arctan2(z + 3.5, x - 10.5) * 9)) % 2) - .16 * (bones < .9)
    i = np.clip((tone * len(c)).astype(int), 0, len(c) - 1)
    s.g.put(inside & (np.abs(s.y) < .6) & (s.y > 0), c[i], c[i] * .22, False)
    c = rgb(*HIDE)
    i = np.clip(((.62 - .25 * (bones > -.4) + .1 * (s.y < 0)) * len(c)).astype(int), 0, len(c) - 1)
    s.g.put((bones < 0) & (np.abs(s.y) < 1.1), c[i])
    s.lay(tube([(8, 0, -5, 1), (9.5, 0, -6.6, .5)])[0], BONE, .8, .2, dye=False)
    return s.g


BUILD = {
    'star': (star, dict(polish=(.75, .8))), 'star-neck': (neck, dict(polish=(.5, .8))),
    'wisp': (wisp, dict(rows=3, cut=4)), 'wisp-eye': (wisp_eye, {}),
    'ghost': (ghost, dict(rows=4, cut=6)), 'ghost-eye': (ghost_eye, {}), 'ghost-sleeve': (sleeve, {}), 'ghost-lamp': (lamp, dict(polish=(.4, .7))),
    'drake-body': (drake_body, dict(polish=(.22, .3))), 'drake-head': (drake_head, dict(polish=(.22, .3))), 'drake-eye': (drake_eye, {}),
    'drake-tail': (drake_tail, dict(rows=3)), 'drake-foot': (drake_foot, {}), 'drake-wing': (drake_wing, dict(cut=4, deep=0)),
}

if __name__ == "__main__":
    for name, (make, how) in BUILD.items():
        if len(sys.argv) < 2 or any(name.startswith(a) for a in sys.argv[1:]):
            save(PATH + name + ".gz", make(), **how)
