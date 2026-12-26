"""The mecha wings: armoured blades with a line of light, the folding arm with its pistons, the engines and the pack on the
back. Every plate is a part of its own, so the gaps between them are real gaps."""
import math
import numpy as np
from kit import *
from trim import *
from wings import Arm

scene = open_scene("Halation - Mecha")
WHITE = material("Armour", 0xE9ECF2, 0x6A7484, metal=.25, rough=.24, gloss=.7, wear=.55, dye=0, grain=.06, size=.6, corner=.7)
DARK = material("Graphite", 0x3B424F, 0x0B0D12, metal=.6, rough=.34, gloss=.5, wear=.75, grain=.16, size=1.0, corner=.7)
BLACK = material("Black", 0x14171E, 0x050609, metal=.3, rough=.5, gloss=.3, wear=.5, grain=.1, corner=.6)
CHROME = material("Chrome", 0xE2E9F2, 0x56657A, metal=1.0, rough=.10, gloss=.95, wear=.3, corner=.6)
STEEL_ = material("Mecha steel", 0xA7B2C2, 0x343D4B, metal=.95, rough=.24, gloss=.75, wear=.6, grain=.12, corner=.6)
ORANGE = material("Signal paint", 0xFF8A26, 0x9A3C08, metal=.1, rough=.3, gloss=.55, wear=.7, dye=1, corner=.6)
LIGHT = material("Light line", 0x8FF4FF, 0x2CC4F0, rough=.3, gloss=.5, dye=1, shade=.1, glow=0x35D8FF, much=1.0)
LENS = material("Lens", 0xDDFDFF, 0x39C8F4, rough=.08, gloss=.95, dye=1, shade=.2, glow=0x63E4FF, much=1.0)


def both(name, poly, low, high, mat, bevel=.16):
    for s in (1, -1):
        panel(f"{name} {s}", poly, s * low, s * high, mat, bevel)


def screw(name, at, r, side=1):
    """A socket screw in a countersunk ring."""
    x, y, z = at
    z = z * side
    turned(f"{name} ring", (x, y, z), [(-.1 * side, r * 1.35), (.04 * side, r * 1.35), (.07 * side, r * 1.2)], DARK, 28, bump=None)
    turned(f"{name} head", (x, y, z), [(0, r), (.16 * side, r), (.24 * side, r * .84)], CHROME, 28)
    turned(f"{name} hole", (x, y, z), [(.1 * side, r * .46), (.255 * side, r * .46)], BLACK, 6)


def blade(long):
    """One wing blade; long: how far the tip is away from the arm. The light sits at x 4.4, close to the tip."""
    tip = long - 9.6
    hull = [(-2.9, 3.6), (3.1, 3.6), (5.5, 7.4), (5.5, long - 3.4), (4.5, long), (-4.6, tip + .6), (-5.5, tip - 1.4), (-5.5, 8.6)]

    def build():
        panel("core", inset(hull, .34), -.42, .42, DARK, .1)
        # The cutting edge: ground steel that catches the light.
        edge = [(5.05, long - 3.3), (4.42, long - .1), (-4.5, tip + .72), (-5.12, tip - .7), (-3.7, tip - 1.9), (3.1, long - 5.2)]
        both("edge", edge, .2, .72, CHROME, .5)
        # The armour in front of it, in plates.
        large = long > 30
        mid = 3.6 + (tip - 3.6) * (.46 if large else .52)
        gap = 3.6 + (mid - 3.6) * .6
        left = lambda y: (max(-5.25, -2.65 - (y - 3.6) * .52), y)
        corner = [left(8.75)]
        both("shoulder", [(-2.75, 3.8), (1.55, 3.8), (1.55, gap - 1.3), (.3, gap), left(gap)] + corner * (gap > 9), .3, 1.18, WHITE)
        both("upper", [left(gap + .45), (.5, gap + .45), (1.55, gap - .6), (1.55, mid - 1.2), (.4, mid), (-3.1, mid), (-3.9, mid - .9), (-5.25, mid - .9)] + corner * (gap < 8), .3, 1.18, WHITE)
        both("stripe", [(-5.25, mid - .5), (-4.1, mid - .5), (-3.3, mid + .42), (.55, mid + .42), (1.55, mid - .65), (1.55, mid + .55), (.75, mid + 1.35), (-5.25, mid + 1.35)], .3, 1.08, ORANGE, .12)
        both("lower", [(-5.25, mid + 1.8), (.95, mid + 1.8), (1.55, mid + 1.1), (1.55, long - 7.2), (1.0, long - 7.0), (-3.55, tip - 2.4), (-5.25, tip - 1.6)], .3, 1.18, WHITE)
        both("rail", [(3.1, 3.95), (5.25, 7.5), (5.25, long - 3.9), (3.15, long - 5.75), (2.75, long - 6.1), (2.75, 3.95)], .3, 1.18, WHITE)
        # Between them runs the light, in a dark channel.
        both("channel", box(1.72, 5.0, 2.62, long - 6.9, .2), .3, .62, BLACK, .08)
        both("light", box(1.93, 6.0, 2.41, long - 8.2, .2), .5, .84, LIGHT, .1)
        for k in range(3):
            y = 8.4 + (long - 18.5) * (k + .5) / 3
            both(f"bridge {k}", box(1.62, y, 2.72, y + .62, .1), .5, 1.02, STEEL_, .1)
        # Vents in the lower plate and small things to look at.
        n, x0, x1, y0 = (5, -3.9, -.3, mid + 3.4) if large else (2, -2.1, .8, mid + 2.9)
        both("vent", box(x0, y0 - .4, x1, y0 + n * .95 + .15, .3), 1.0, 1.21, BLACK, .04)
        for k in range(n):
            both(f"slat {k}", box(x0 + .2, y0 + k * .95, x1 - .2, y0 + k * .95 + .52), 1.0, 1.36, STEEL_, .16)
        if large:
            both("mark", box(-4.65, 11.0, -4.25, 12.9), 1.1, 1.215, ORANGE, .02)
            both("mark b", box(-3.95, 11.0, -3.7, 12.1), 1.1, 1.215, DARK, .02)
            both("hatch", box(-2.4, 10.9, .5, mid - 1.0, .4), 1.1, 1.32, WHITE, .12)
        for s in (1, -1):
            for k, at in enumerate(((-4.35, 9.0), (.65, 5.0), (-1.9, 5.0), (-4.45, mid + 2.7), (.7, mid + 2.9), (4.1, 8.0), (4.35, long - 5.9))):
                if not large and k in (0, 4):
                    continue
                screw(f"screw {k} {s}", (*at, 1.14), .34, s)
        turned("lamp seat", (4.35, long - 1.62, 0), [(-.95, .55), (-.86, .72), (.86, .72), (.95, .55)], DARK, 28)
        turned("lamp", (4.35, long - 1.62, 0), [(-1.12, .25), (-1.0, .46), (1.0, .46), (1.12, .25)], LENS, 24)
        # What it slides out on.
        turned("sleeve", (0, 0, 0), [(1.4, 1.05), (1.5, 1.2), (2.2, 1.2), (2.3, 1.0), (2.7, 1.0), (2.8, 1.25), (4.2, 1.25), (4.3, 1.1)], DARK, 40, (0, 1, 0))
        turned("rod", (0, 0, 0), [(-1.3, .52), (-1.2, .68), (1.6, .68)], CHROME, 32, (0, 1, 0))
        turned("collar", (0, 0, 0), [(-.55, .75), (-.45, .92), (.05, .92), (.15, .75)], STEEL_, 32, (0, 1, 0))

    def shape():
        panel("hull", hull, 0, 1.24, WHITE, .42)
        panel("back", hull, 0, -1.24, WHITE, .42)
        turned("sleeve", (0, 0, 0), [(1.4, 1.28), (4.2, 1.28)], DARK, 8, (0, 1, 0))
        turned("rod", (0, 0, 0), [(-1.3, .8), (1.6, .8)], CHROME, 8, (0, 1, 0))
        turned("lamp", (4.35, long - 1.62, 0), [(-1.1, .62), (1.1, .62)], LENS, 6)
    return build, shape


long_, long_shape = blade(36)
short, short_shape = blade(26)

# ---------------------------------------------------------------- the folding arm
ARM = Arm(.28, .30, .10, .50, 1.35)
JOINTS = [(*ARM.joints[0], 3.3), (*ARM.joints[1], 2.85), (*ARM.joints[2], 2.35), (*(ARM.joints[3] + (.3, -.1)), 1.6)]


def frame():
    for k, (x, y, r) in enumerate(JOINTS):
        teeth = lambda a, r=r: .13 * r * smooth(.0, .25, np.sin(a * (14 if r > 2 else 10)))
        turned(f"gear {k}", (x, y, 0), [(-.52, r * .9), (-.44, r * .96), (.44, r * .96), (.52, r * .9)], STEEL_, 168, bump=teeth, angle=25)
        for s in (1, -1):
            h = .62 + .30 * r
            turned(f"drum {k} {s}", (x, y, 0), [(s * .3, r * .90), (s * h * .8, r * .90), (s * h * .92, r * .82), (s * h * .92, r * .74), (s * h * .78, r * .72)], DARK, 64)
            turned(f"face {k} {s}", (x, y, 0), [(s * .3, r * .70), (s * h * .98, r * .70), (s * h * 1.08, r * .62), (s * h * 1.08, r * .50), (s * h * .9, r * .48)], WHITE, 64)
            turned(f"ring {k} {s}", (x, y, 0), [(s * .3, r * .47), (s * h * 1.0, r * .47), (s * h * 1.04, r * .43), (s * h * 1.0, r * .34)], LIGHT, 56)
            turned(f"hub {k} {s}", (x, y, 0), [(s * .3, r * .33), (s * h * 1.16, r * .33), (s * h * 1.24, r * .24), (s * h * 1.24, .0)], CHROME, 48)
            for j in range(6):
                a = TAU * j / 6 + .3
                screw(f"bolt {k} {s} {j}", (x + r * .60 * math.cos(a), y + r * .60 * math.sin(a), h * 1.05), r * .058, s)
    for k in range(2):
        a, b = np.array(JOINTS[k][:2]), np.array(JOINTS[k + 1][:2])
        way = (b - a) / np.linalg.norm(b - a)
        up = np.array((way[1], -way[0]))
        l = np.linalg.norm(b - a)

        def to(t, h):
            return tuple(a + way * l * t + up * h)
        w = 1.75 - .25 * k
        panel(f"beam {k}", [to(.05, .55), to(.95, .5), to(.95, -.75), to(.05, -.8)], -.8, .8, DARK, .1)
        panel(f"beam back {k}", [to(.05, .55), to(.95, .5), to(.95, -.75), to(.05, -.8)], .8, -.8, DARK, .1)
        for s in (1, -1):
            top = 1.62 - .25 * k
            panel(f"shell {k} {s}", [to(.22, w * .95), to(.44, w * 1.22), to(.60, w * 1.18), to(.60, -.42), to(.22, -.42)], s * .2, s * top, WHITE, .34)
            panel(f"shell b {k} {s}", [to(.635, w * 1.17), to(.78, w * 1.0), to(.78, -.42), to(.635, -.42)], s * .2, s * top, WHITE, .34)
            panel(f"accent {k} {s}", [to(.665, w * .72), to(.75, w * .62), to(.75, .15), to(.665, .15)], s * .5, s * (top + .04), ORANGE, .03)
            panel(f"glow {k} {s}", [to(.28, .38), to(.55, .38), to(.55, .12), to(.28, .12)], s * .5, s * (top + .05), LIGHT, .05)
        # A piston under every bone.
        p, q = np.array((*to(.10, -1.85 + .2 * k), 0)), np.array((*to(.98, -1.45 + .15 * k), 0))
        d = q - p
        n = np.linalg.norm(d)
        turned(f"cylinder {k}", p, [(0, .55), (.12, .74), (n * .5, .74), (n * .52, .86), (n * .57, .86), (n * .59, .6)], DARK, 32, d)
        turned(f"piston {k}", p, [(n * .5, .40), (n * 1.0, .40)], CHROME, 24, d)
        for t in (.12, .3):
            turned(f"clamp {k} {t}", p, [(n * t, .80), (n * t + .28, .80)], STEEL_, 32, d)
        # Cables run along the top.
        for j, z in enumerate((-.75, .75)):
            c = curve([(*to(.12, .8), z), (*to(.24, w * 1.05), z * 1.3), (*to(.5, w * 1.32), z * 1.2), (*to(.80, w * 1.02), z * 1.3), (*to(.9, .8), z)], 50)
            tube(f"cable {k} {j}", c, .19 * (1 + .12 * np.sin(np.arange(50) * 2.1)), BLACK, 10)


def frame_shape():
    for k, (x, y, r) in enumerate(JOINTS):
        h = .62 + .30 * r
        n = 12 if r > 2 else 10
        turned(f"drum {k}", (x, y, 0), [(-h * 1.12, r * .55), (-h * .85, r * .92), (h * .85, r * .92), (h * 1.12, r * .55)], DARK, n)
        turned(f"gear {k}", (x, y, 0), [(-.52, r * 1.07), (.52, r * 1.07)], STEEL_, n)
    for k in range(2):
        a, b = np.array(JOINTS[k][:2]), np.array(JOINTS[k + 1][:2])
        way = (b - a) / np.linalg.norm(b - a)
        up = np.array((way[1], -way[0]))
        l = np.linalg.norm(b - a)

        def to(t, h):
            return tuple(a + way * l * t + up * h)
        w, top = 1.75 - .25 * k, 1.68 - .25 * k
        poly = [to(.14, w * .9), to(.44, w * 1.30), to(.62, w * 1.26), to(.86, w * .9), to(.86, -.8), to(.14, -.8)]
        for s in (1, -1):
            panel(f"shell {k} {s}", poly, 0, s * top, WHITE, .36)
        p, q = np.array((*to(.10, -1.85 + .2 * k), 0)), np.array((*to(.98, -1.45 + .15 * k), 0))
        turned(f"piston {k}", p, [(0, .84), (np.linalg.norm(q - p) * .59, .84), (np.linalg.norm(q - p) * .6, .46), (np.linalg.norm(q - p), .46)], DARK, 7, q - p)


# ---------------------------------------------------------------- engines
HEAT = [material(f"Hot metal {i}", a, b, metal=.95, rough=.22, gloss=.75, wear=.5, grain=.15, size=1.4, corner=.6, field=f) for i, (a, b, f) in enumerate(
    ((0xC9B48E, 0x4A3A2A, ('y', 3.2, 6.8, 0x4450A8)), (0x9AA3B4, 0x2E3440, ('y', 2.6, 5.4, 0xB98A4A))))]


def nozzle():
    petals = lambda a: -.16 * smooth(.90, .99, np.cos(a * 12)) + .05 * np.cos(a * 12)
    turned("neck", (0, 0, 0), [(0, 1.5), (.1, 1.75), (.7, 1.75), (.8, 1.45), (1.1, 1.45), (1.2, 1.9), (1.9, 1.9), (2.0, 1.6), (2.3, 1.6)], DARK, 64, (0, 1, 0))
    turned("band", (0, 0, 0), [(1.4, 1.96), (1.7, 1.96)], ORANGE, 64, (0, 1, 0))
    turned("ring", (0, 0, 0), [(2.15, 1.72), (2.25, 2.02), (2.75, 2.12), (2.85, 1.9)], CHROME, 72, (0, 1, 0))
    turned("bell", (0, 0, 0), [(2.6, 1.75), (3.4, 2.0), (4.4, 2.34), (5.4, 2.72), (6.2, 2.98), (6.6, 3.05), (6.7, 2.92), (6.3, 2.78), (5.2, 2.4), (4.0, 1.9), (3.0, 1.2)], HEAT[0], 192, (0, 1, 0), petals, 22)
    turned("hem", (0, 0, 0), [(6.55, 3.0), (6.62, 3.2), (6.95, 3.22), (7.0, 3.05), (6.7, 2.85)], HEAT[1], 96, (0, 1, 0))
    turned("fire", (0, 0, 0), [(3.0, .2), (3.6, 1.5), (4.1, 1.82)], LENS, 48, (0, 1, 0))
    for k in range(6):
        a = TAU * k / 6
        c = curve([(1.7 * math.cos(a), .9, 1.7 * math.sin(a)), (2.35 * math.cos(a), 2.0, 2.35 * math.sin(a)), (2.5 * math.cos(a), 3.4, 2.5 * math.sin(a)), (2.55 * math.cos(a), 4.3, 2.55 * math.sin(a))], 20)
        tube(f"pipe {k}", c, .15, CHROME, 8)


def nozzle_shape():
    turned("outline", (0, 0, 0), [(0, 1.7), (.75, 1.78), (1.2, 1.95), (2.6, 2.12), (4.4, 2.55), (6.2, 3.05), (6.95, 3.22), (6.9, 2.9), (5.2, 2.36), (3.4, 1.4), (3.3, .1)], DARK, 14, (0, 1, 0))


# ---------------------------------------------------------------- the pack
MID = (0, 6.1)


def pack():
    panel("base", [(-3.6, 1.5), (3.6, 1.5), (5.3, 3.4), (5.3, 9.6), (3.3, 14.3), (-3.3, 14.3), (-5.3, 9.6), (-5.3, 3.4)], 3.0, 6.0, DARK, .4)
    for s in (-1, 1):
        def side(poly):
            return [(s * x, y) for x, y in poly][::s]
        panel(f"shell {s}", side([(1.2, 1.6), (3.5, 1.6), (5.2, 3.5), (5.2, 6.6), (3.9, 6.6), (3.5, 4.6), (2.3, 3.0), (1.2, 2.6)]), 4.5, 7.4, WHITE, .5)
        panel(f"shell b {s}", side([(5.2, 7.0), (5.2, 9.5), (4.35, 11.45), (2.5, 11.45), (2.0, 10.1), (3.4, 8.7), (3.9, 7.0)]), 4.5, 7.4, WHITE, .5)
        panel(f"tail {s}", side([(4.2, 11.85), (3.2, 14.1), (.5, 14.1), (.5, 11.85)]), 4.5, 7.0, WHITE, .4)
        panel(f"line {s}", side([(4.45, 3.6), (4.8, 3.95), (4.8, 6.2), (4.45, 6.2)]), 6.5, 7.45, LIGHT, .06)
        panel(f"accent {s}", side([(4.8, 7.3), (4.8, 9.4), (4.3, 10.6), (3.95, 10.6), (4.45, 9.3), (4.45, 7.3)]), 6.5, 7.44, ORANGE, .04)
        for k in range(4):
            y = 12.25 + k * .45
            panel(f"slot {s} {k}", side([(.85, y), (3.5 - k * .2, y), (3.4 - k * .2, y + .22), (.85, y + .22)]), 6.5, 7.03, BLACK, .02)
        for k, at in enumerate(((3.1, 2.3), (4.5, 10.0), (2.9, 10.95), (4.55, 6.45 - .4))):
            screw(f"screw {s} {k}", (s * at[0], at[1], 7.36), .27)
        turned(f"pipe {s}", (s * 5.0, 8.6, 4.6), [(-3.6, .35), (-3.5, .5), (2.6, .5), (2.7, .35)], CHROME, 24, (0, 1, 0))
        for k in range(3):
            turned(f"pipe clamp {s} {k}", (s * 5.0, 5.8 + k * 1.9, 4.6), [(0, .62), (.35, .62)], DARK, 24, (0, 1, 0))
    c = (*MID, 0)
    turned("socket", c, [(5, 3.55), (7.2, 3.55), (7.6, 3.3), (7.6, 2.95), (6.9, 2.9)], DARK, 72, bump=lambda a: .16 * smooth(0, .3, np.sin(a * 12)))
    turned("ring", c, [(5, 2.85), (8.0, 2.85), (8.3, 2.6), (8.3, 2.25), (7.7, 2.15)], CHROME, 72)
    turned("coil", c, [(5, 2.12), (7.8, 2.12), (7.8, 1.9), (7.2, 1.85)], LIGHT, 64)
    turned("inner", c, [(5, 1.82), (8.4, 1.82), (8.6, 1.66), (8.6, 1.42), (8.2, 1.38)], STEEL_, 64, bump=lambda a: -.10 * smooth(.6, .9, np.cos(a * 16)))
    turned("lens", c, [(5, 1.35), (8.3, 1.35), (8.75, 1.05), (8.98, .6), (9.05, 0)], LENS, 48)
    for k in range(6):
        a = TAU * (k + .5) / 6
        q = np.array((math.cos(a), math.sin(a), 0))
        o = np.array((*MID, 0)) + q * 2.5
        turned(f"grip {k}", (o[0], o[1], 7.9), [(0, .34), (.55, .34), (.66, .24)], DARK, 6)
    panel("spine", box(-.9, 9.5, .9, 11.5, .3), 5, 7.6, STEEL_, .3)
    panel("spine light", box(-.35, 9.95, .35, 11.05, .1), 7, 7.72, LIGHT, .1)


def pack_shape():
    panel("body", [(-3.6, 1.5), (3.6, 1.5), (5.3, 3.4), (5.3, 9.6), (3.3, 14.3), (-3.3, 14.3), (-5.3, 9.6), (-5.3, 3.4)], 3.0, 7.42, WHITE, .5)
    turned("reactor", (*MID, 0), [(6, 3.68), (7.3, 3.68), (7.7, 3.0), (8.35, 2.75), (8.35, 2.1), (8.7, 1.5), (9.05, .5), (9.05, 0)], DARK, 18)
    for s in (-1, 1):
        turned(f"pipe {s}", (s * 5.0, 8.6, 4.6), [(-3.6, .58), (2.7, .58)], CHROME, 7, (0, 1, 0))


HARD = dict(voxel=0, sharp=11, crease=30, glows=True)
PIECES = [
    ("plate-a", long_, dict(HARD, shape=long_shape, quads=240, reach=1.3)),
    ("plate-b", short, dict(HARD, shape=short_shape, quads=240, reach=1.3)),
    ("mecha-frame", frame, dict(HARD, shape=frame_shape, quads=700, reach=1.1)),
    ("mecha-nozzle", nozzle, dict(HARD, shape=nozzle_shape, quads=330, reach=.8)),
    ("mecha-pack", pack, dict(HARD, shape=pack_shape, quads=520, reach=1.4)),
]
