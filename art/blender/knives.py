"""The seven knives for the hand. Outlines, hinges and rings are where Knife.java and its moves expect them."""
import math
import numpy as np
from kit import PI, TAU, melt, open_scene, smooth
from steel import *

scene = open_scene("Halation - Knives")
PIN = 5.4

# The ground surfaces of a blade are brushed across, everything else along.
FLAT = stuff("Flat steel", BLADE, streak=.035, size=(2.6, .12, .12), scale=2.2, level=.47)
WHET = stuff("Sharp edge", EDGE, streak=.04, size=(.3, 3, .3), scale=2)
GROUND = stuff("Ground steel", BLADE, streak=.045, size=(.12, 2.6, .12), scale=2.2, level=.55)
SWEDGE = stuff("Ground back", BLADE, streak=.04, size=(.12, 2.6, .12), scale=2.2, level=.6)
ETCHED = stuff("Mark", BLADE, wear=0, level=.17)
STEELS = (FLAT, WHET, GROUND, SWEDGE, ETCHED)
FRAME = stuff("Frame", METAL, streak=.045, size=(3, .10, 1), scale=2, wear=.5)
MILLED = stuff("Milled", METAL, streak=.03, size=(2, 2, 2), scale=3, wear=.6)
G10 = stuff("Grip", GRIP, streak=.07, size=(1, 1, 1), scale=5, wear=.12, grain=.25)
LINER = stuff("Liner", ACCENT, streak=.03, scale=3, wear=.3)
SCREW = stuff("Screw", STEEL, streak=.02, scale=2, wear=.4)
HOLE = stuff("Hole", DARK, wear=0)
LEATHER = stuff("Leather", GRIP, streak=.17, size=(.08, 2.4, .08), scale=1.3, wear=.2, grain=.15, level=.56)
CORD = stuff("Cord", GRIP, streak=.08, size=(1.4, .5, 1.4), scale=6, wear=.3, grain=.2, level=.55)
SCRIBED = stuff("Mark on metal", METAL, wear=0, level=.2)
KNIFE = dict(steel=True, voxel=0, sharp=7.0, crease=32, reach=.9, samples=16)


# ---- Butterfly knife

BALI = Blade([(-5, -5.6), (-3, -7.6), (0, -8.6), (8, -8.6), (10.5, -6.9), (13, -8.7), (24, -9.2), (38, -9), (48, -7), (56, -3.4), (61, .6), (63, 2.6)],
             [(-5, 5.6), (-3, 7.6), (0, 8.6), (8, 8.6), (13, 7.4), (24, 6.6), (34, 7.2), (37, 7.4), (44, 5.6), (52, 4.2), (59, 3.4), (63, 2.8)],
             1.3, 12.5, swedge=37, groove=(15.5, 37, .74, 1.35, .62), notches=[(14, 22, 1.33, .42)], mark=(-.3, 7.9, .92))


def half(y):
    """How far a handle reaches to each side."""
    y = np.asarray(y, float)
    return 4.75 + .35 * np.cos((y + 8) / 60 * TAU) + .35 * smooth(0, 1, (-y - 50) / 12)


SLOTS = [(-11.45 - 17 * k, -20.15 - 17 * k) for k in range(3)]


def handle_flat(x, y):
    d = np.where(y > 0, np.hypot(x, y * 1.037) - 4.98, np.abs(x) - half(y))
    return np.where(y < -65, rounded(x, -65 - y, half(-65), 4), d)


def slots(x, y, r=2.3):
    return np.minimum.reduce([bar(x, y, 0, a, 0, b, r) for a, b in SLOTS])


def panel(x, y):
    """Where the grip is let into the metal: a long field with a waist between the slots."""
    return bar(x, y, 0, -10.2, 0, -55.4, 3.55) + .25 * np.cos((y + 15.8) / 17 * TAU) - .1


def plates(x, y, z, fine):
    f = handle_flat(x, y)
    a = np.abs(z)
    d = slab(f, a, 1.95, 3.8, .55)
    if fine:
        # A fine line follows the rim, and the end has notches for the thumb.
        d = np.maximum(d, a - 3.8 + line(f + 1.15, .26, .4))
        d = np.maximum(d, -np.maximum(np.hypot(np.abs(x) - half(y) - .28, ((y + 61.5) % 1.5) - .75) - .55, np.abs(y + 60) - 4.5))
        d = np.maximum(d, -np.maximum(panel(x, y), 3.35 - a))
    return cut(d, np.maximum(slots(x, y), 1.8 - a), .28)


def scales(x, y, z):
    """The grip itself: cut crosswise into small pyramids."""
    a = np.abs(z)
    p = panel(x, y) + .16
    u, v = (x + y) / 1.5, (x - y) / 1.5
    tip = np.minimum(np.abs((u % 1) - .5), np.abs((v % 1) - .5)) * 2
    rough = np.clip((-p - .35) * 2, 0, 1) * np.clip((slots(x, y) - .75) * 2, 0, 1)
    d = slab(p, a, 3, 3.86 - .30 * rough * (1 - np.clip(tip * 1.5, 0, 1)), .18)
    return cut(d, slots(x, y) - .12, .16)


def handle_parts():
    lo, hi = (-5.6, -69.6, -4.1), (5.6, 5.4, 4.1)
    volume("frame", lambda x, y, z: plates(x, y, z, True), lo, hi, .10, FRAME)
    volume("scales", scales, (-4.4, -60, -4.2), (4.4, -5.6, 4.2), .085, G10)
    # Coloured layers under the metal show through the slots.
    volume("liners", lambda x, y, z: cut(slab(handle_flat(x, y) + .4, np.abs(z), 1.4, 2.25, .1), slots(x, y, 1.35), .15), lo, hi, .11, LINER)
    volume("spacer", lambda x, y, z: slab(np.maximum(handle_flat(x, y) + .35, y + 59.5 - .9 * np.cos(x * .9)), np.abs(z), -1.5, 1.5, .1), (-5.6, -69.6, -2), (5.6, -57, 2), .1, MILLED)
    for s in (-1, 1):
        screw(f"pivot {s}", 0, 0, 3.7, 2.35, (SCREW, LINER), s, .62, ring=.75)
        screw(f"end {s}", 0, -63, 3.7, 1.35, (SCREW, LINER), s, .42, .5)


def handle_shape():
    lo, hi = (-5.7, -69.7, -4.2), (5.7, 5.5, 4.2)
    volume("light frame", lambda x, y, z: np.minimum(plates(x, y, z, False), np.maximum(cut(slab(handle_flat(x, y) + .4, np.abs(z), 1.4, 2.4, 0), slots(x, y, 1.35)), -9)),
           lo, hi, .2, FRAME)
    volume("light spacer", lambda x, y, z: slab(np.maximum(handle_flat(x, y) + .5, y + 59.3), np.abs(z), -1.5, 1.5, 0), (-5.6, -69.6, -2), (5.6, -57, 2), .3, FRAME)
    for s in (-1, 1):
        button(f"light pivot ring {s}", 0, 0, 3.7, 3.1, LINER, s, .26, 20)
        button(f"light pivot {s}", 0, 0, 3.7, 2.35, SCREW, s, .62, 20)
        button(f"light end {s}", 0, -63, 3.7, 1.35, SCREW, s, .42, 14)


def bali_blade():
    BALI.build("bali", STEELS)


def bali_shape():
    BALI.light("light bali", STEELS)


def latch(x, y, z, fine):
    """The hook that holds both handles together."""
    a = np.abs(z)
    stem = slab(bar(x, y, 0, 1.2, .3, -5.2, 1.35), a, -1.1, 1.1, .3)
    hook = slab(np.minimum(box(x, y, .5, -6.3, 3.7, 1.15, .7), bar(x, y, 0, -4.6, .5, -6.2, 1.8)), a, -2.2, 2.2, .45)
    d = np.minimum(stem, hook)
    if fine:
        d = np.maximum(d, -np.maximum(np.abs(((x + .1) % 1.2) - .6) - .2, np.maximum(np.abs(x - .5) - 2.7, -6.95 - y)))
        d = np.maximum(d, .62 - np.hypot(x - .15, y + 2.2))
    return d


def latch_parts():
    volume("latch", lambda x, y, z: latch(x, y, z, True), (-4, -8, -2.6), (5, 3.2, 2.6), .07, MILLED)


def latch_shape():
    plank("light stem", capsule(.3, -5.6, 0, 1.2, 1.35), 1.1, .25, MILLED)
    plank("light hook", corners(.5, -6.3, 3.7, 1.15, .7), 2.2, .4, MILLED)
    plank("light heel", capsule(.5, -6.2, 0, -4.6, 1.8), 2.2, .4, MILLED)


# ---- Karambit

CLAW = 66


def claw_width(s):
    return 8.6 * np.power(1 - s, .62) * (1 + .16 * np.sin(PI * np.minimum(1, s * 1.5))) + .05


def claw_turn(s):
    return np.radians(-8 + 116 * np.power(s, 1.12))


# The middle line of the claw: how far along, where, and which way it runs.
_s = np.linspace(0, 1, 2001)
_t = claw_turn((_s[1:] + _s[:-1]) / 2)
MIDDLE = np.column_stack([_s * CLAW, np.concatenate([[0], np.cumsum(-np.sin(_t))]) * CLAW / 2000,
                          np.concatenate([[0], np.cumsum(np.cos(_t))]) * CLAW / 2000, claw_turn(_s)])


def bent(p):
    """From the straightened blade to the claw."""
    at = np.clip(p[:, 1], 0, CLAW)
    x, y, turn = (np.interp(at, MIDDLE[:, 0], MIDDLE[:, k]) for k in (1, 2, 3))
    over = p[:, 1] - at
    return np.column_stack([x + np.cos(turn) * p[:, 0] - np.sin(turn) * over, y + np.sin(turn) * p[:, 0] + np.cos(turn) * over, p[:, 2]])


def straightened(p):
    """And back again."""
    m = MIDDLE[::4]
    near = np.array([np.hypot(m[:, 1] - a, m[:, 2] - b).argmin() for a, b in p[:, :2]])
    m = m[near]
    x, y = p[:, 0] - m[:, 1], p[:, 1] - m[:, 2]
    return np.column_stack([np.cos(m[:, 3]) * x + np.sin(m[:, 3]) * y, m[:, 0] - np.sin(m[:, 3]) * x + np.cos(m[:, 3]) * y])


_y = np.concatenate([[-2], np.linspace(0, .9, 40) * CLAW, (1 - np.geomspace(.1, .0006, 26)[1:]) * CLAW, [CLAW]])
_w = claw_width(np.clip(_y / CLAW, 0, 1))
TALON = Blade(np.column_stack([_y, -_w]), np.column_stack([_y, _w]), 1.6, 10.5, swedge=27, groove=(12.5, 37, .72, 1.3, .7),
              notches=[(4, 12, 1.33, .45)], mark=(-.5, 5.6, .92))


def talon_blade():
    TALON.build("talon", STEELS, place=bent)


def talon_shape():
    TALON.light("light talon", STEELS, bent)


def grip_middle(y):
    t = np.clip(-y / 50, 0, 1.2)
    return -1.2 * np.sin(t * PI) + 5.4 * t * t


def grip_front(y):
    t = np.clip((-y - 3) / 42, 0, 1)
    return grip_middle(y) - 8.4 + 2.1 * np.abs(np.sin(t * PI * 3)) + 1.6 * smooth(38, 48, -y)


def grip_back(y):
    return grip_middle(y) + 7.8 - 1.3 * smooth(6, 20, -y) + .6 * smooth(26, 38, -y) - 1.6 * smooth(40, 49, -y)


def tang(x, y, more=.25):
    return both(np.maximum(grip_front(y) - more - x, x - grip_back(y) - more) * .93, np.maximum(y - 2.5, -50.5 - y), 1.2)


def ring_steel(x, y, z, fine):
    a = np.abs(z)
    r = np.hypot(x - 5.4, y + 58)
    d = np.maximum(melt(tang(x, y), np.abs(r - 8.3) - 1.9, 1.6), 6.4 - r)
    thick = 1.7 + .5 * smooth(-49, -53, y)
    if fine:
        # Notches for the thumb on the back, and a line around the ring.
        d = np.maximum(d, .52 - np.hypot(x - grip_back(y) - .55, np.where((y > -9.5) & (y < 1.8), ((y + 9.5) % 1.5) - .75, 9)))
        d = np.maximum(d, .6 - np.hypot(r - 10.55, np.where((y < -60) & (x > 3), ((np.arctan2(y + 58, x - 5.4) / .17) % 1 - .5) * 1.75, 9)))
        thick = thick - line(r - 8.3, .3, .42)
    return slab(d, a, -9, thick, .42)


TURNS = [(-7, 4.6), (-24, 4.57), (-41, 4.3)]


def grip_top(y):
    return 4.6 - .5 * smooth(.6, 1, (-y - 1.5) / 46.5)


def scale_flat(x, y):
    return both(np.maximum(grip_front(y) + .5 - x, x - grip_back(y) + .5) * .93, np.maximum(y + 1.5, -48 - y), 3)


def claw_scale(x, y, z, fine):
    """The grip is milled in steps that follow its outline, like the lines on a map."""
    d = scale_flat(x, y)
    top = grip_top(y)
    if fine:
        free = np.minimum.reduce([np.hypot(x - grip_middle(y0), y - y0) for y0, _ in TURNS]) - 3
        f = (d / 1.12) % 1
        step = np.where(f < .72, .30 * f / .72, .30 * (1 - f) / .28)
        top = top - step * np.clip(free * 1.5, 0, 1) * np.clip((-d - .9) * 2, 0, 1)
    return dome(d, np.abs(z), 2, top, 2.6, 2.2)


def talon_handle():
    lo, hi = (-9.6, -69, -5), (16.4, 3, 5)
    volume("tang", lambda x, y, z: ring_steel(x, y, z, True), lo, hi, .11, FRAME)
    volume("liner", lambda x, y, z: slab(np.maximum(scale_flat(x, y) - .5, tang(x, y, .1)), np.abs(z), 1.5, 2.15, .12), (-9, -50, -2.5), (13, 0, 2.5), .09, LINER)
    volume("scales", lambda x, y, z: claw_scale(x, y, z, True), (-9, -49, -5), (13, -1, 5), .1, G10)
    for s in (-1, 1):
        for y, z in TURNS:
            screw(f"bolt {y} {s}", float(grip_middle(y)), y, z, 1.75, (SCREW, LINER), s, .42, .46, ring=.55)


def talon_handle_shape():
    lo, hi = (-9.6, -69, -5), (16.4, 3, 5)
    volume("light tang", lambda x, y, z: ring_steel(x, y, z, False), lo, hi, .24, FRAME)
    volume("light scales", lambda x, y, z: claw_scale(x, y, z, False), (-9, -49, -5), (13, -1, 5), .24, G10)
    for s in (-1, 1):
        for y, z in TURNS:
            button(f"light bolt {y} {s}", float(grip_middle(y)), y, z, 1.9, SCREW, s, .42, 14)


# ---- Bayonet

SPIKE = Blade([(-3, -7.4), (0, -8.4), (8, -8.4), (40, -8.4), (54, -7.4), (65, -4.2), (74, .8), (78, 3.2)],
              [(-3, 6.6), (0, 7.6), (8, 7.6), (40, 7.6), (46, 7.5), (53, 5.2), (62, 3.4), (70, 3), (78, 3.5)],
              1.5, 10, swedge=43, groove=(12.5, 46, .72, 1.5, .7), notches=[(1.2, 9.6, 1.4, .5)], mark=(-.4, 2.6, 1.12))


def spike_blade():
    SPIKE.build("spike", STEELS)


def spike_shape():
    SPIKE.light("light spike", STEELS)


def guard(x, y, z, fine):
    """The cross piece and the ring that goes around a barrel."""
    a, up = np.abs(z), np.abs(y + 3.8)
    r = np.hypot(x - 18.6, z)
    top = 4.4
    if fine:
        top = top - .4 * np.clip(1 - np.abs(((x - 6.2) % 1.5) - .75) / .4, 0, 1) * ((x > 6.2) & (x < 10.7)) - line(up - 1.05, .22, .3) * (x < 5.4) * (x > -5.8)
    d = slab(box(x, y, .2, -3.8, 11.7, 1.8, .7), a, -top, top, .55)
    wall = np.abs(r - 6.75) - 1.55 + (line(up, .35, .6) * (r > 6.75) if fine else 0)
    d = melt(d, slab(wall, up, -2.6, 2.6, .5), .7)
    return np.maximum(d, 5.2 - r)


def ribbed(x, y, z, fine):
    """Hard rubber: ribs, each cut into blocks."""
    s = np.clip((-5.4 - y) / 43, 0, 1)
    more = .7 * np.sin(PI * s) + .9 * smooth(.8, 1, s) + .5 * smooth(.1, 0, s)
    d = oval(x + .4, z, 6.5 + more, 4.75 + .6 * more, 2.5)
    if fine:
        n = np.floor((y + 9) / 3.6)
        f = (y + 9) / 3.6 - n
        here = smooth(-8.6, -9.2, y) * smooth(-45.4, -44.8, y)
        d = d + here * .8 * smooth(.33, .43, np.abs(f - .5))
        g = ((x + .4) / 2.5 + .5 * (n % 2)) % 1
        d = d + here * .42 * smooth(.36, .45, np.abs(g - .5)) * (np.abs(z) > 1.6)
    return both(d, np.maximum(y + 6.6, -47.6 - y), .5)


def pommel(x, y, z, fine):
    a = np.abs(z)
    d = np.minimum.reduce([slab(box(x, y, -.1, -49.9, 7.5, 1.7, .6), a, -5.4, 5.4, .6), slab(box(x, y, -.1, -55, 6.5, 4.2, .4), a, -4.6, 4.6, .6),
                           slab(box(x, y, -1.45, -60, 8.35, 1.4, .6), a, -5, 5, .6)])
    # The catch that holds it on a rifle.
    d = np.minimum(d, slab(box(x, y, 6.2, -55.4, 1.4, 2.1, .5), a, -2.6, 2.6, .5))
    if fine:
        d = np.maximum(d, np.where(y < -51.6, -9, a - 5.4 + line(y + 49.9, .3, .5)))
        d = np.maximum(d, -np.maximum(np.maximum(np.abs(((y + 55.4) % .95) - .475) - .2, np.abs(y + 55.4) - 1.7), 7.2 - x))
        for x0 in (-4.4, 4):
            d = np.maximum(d, -np.maximum(bar(x, y, x0, -53.2, x0, -56.8, .55), 4.1 - a))
    return d


def spike_handle():
    volume("guard", lambda x, y, z: guard(x, y, z, True), (-12, -7, -8.8), (27.4, -.6, 8.8), .1, FRAME)
    volume("grip", lambda x, y, z: ribbed(x, y, z, True), (-9.6, -48.4, -7), (9, -6, 7), .11, G10)
    for n, y in (("upper", -6.1), ("lower", -47.9)):
        volume(n + " collar", lambda x, y1, z, y=y: slab(oval(x + .4, z, 7.6, 5.4, 2.5), np.abs(y1 - y), -.75, .75, .25), (-9, y - 1, -6.4), (8.4, y + 1, 6.4), .1, LINER)
    volume("pommel", lambda x, y, z: pommel(x, y, z, True), (-10.4, -62, -5.8), (8.4, -47.6, 5.8), .1, FRAME)
    for s in (-1, 1):
        screw(f"end {s}", 0, -55, 4.6, 2, (SCREW, LINER), s, .5, ring=.55)
        screw(f"cross {s}", -8.2, -3.8, 4.4, 1.2, (SCREW, LINER), s, .35, .5)


def spike_handle_shape():
    plank("light guard", corners(.2, -3.8, 11.7, 1.8, .7), 4.4, .4, FRAME)
    hoop("light barrel ring", 18.6, -3.8, 5.2, 8.3, 2.6, .4, FRAME, 48, lying=True)
    rings = []
    for y in np.linspace(-6.6, -47.6, 15):
        s = min(1, max(0, (-5.4 - y) / 43))
        more = .7 * np.sin(PI * s) + .9 * smooth(.8, 1, s) + .5 * smooth(.1, 0, s)
        rings.append(turned(y, 6.5 + more, 4.75 + .6 * more, -.4, 2.5, 28))
    loft("light grip", rings, G10)
    for n, y in (("upper", -6.1), ("lower", -47.9)):
        loft(f"light {n} collar", band(y - .75, y + .75, 7.6, 5.4, -.4, 2.5, seg=28), LINER)
    fewer(volume("light pommel", lambda x, y, z: pommel(x, y, z, False), (-10.4, -62, -5.8), (8.4, -47.6, 5.8), .2, FRAME), 420)
    for s in (-1, 1):
        button(f"light end {s}", 0, -55, 4.6, 2.2, SCREW, s, .5, 14)
        button(f"light cross {s}", -8.2, -3.8, 4.4, 1.2, SCREW, s, .35, 10)


# ---- Flip knife

FOLDER = Blade([(-5, -4.6), (-2, -6.4), (5, -6.4), (8, -5), (10.5, -7), (28, -7.8), (40, -7), (50, -3.4), (57, 1.6), (62, 6.6)],
               [(-5, 4.6), (-2, 6.4), (8, 6.6), (18, 5.4), (34, 4.4), (46, 4.6), (55, 6), (62, 7)],
               1.15, 11, high=.5, swedge=33, groove=(17, 34, .72, 1.05, .5), notches=[(9.4, 17.4, 1.33, .42)])


def folder_blade():
    FOLDER.build("folder", STEELS)


def folder_shape():
    FOLDER.light("light folder", STEELS)


def flip_front(y):
    return -7.4 + 1.5 * np.sin(np.clip((-y - 8) / 54, 0, 1) * PI) - 1.1 * smooth(54, 64, -y)


def flip_back(y):
    return 7.6 + 1.7 * np.sin(np.clip((-y - 2) / 66, 0, 1) * PI) - .6 * smooth(50, 64, -y)


def folder_flat(x, y):
    mid, wide = (flip_front(y) + flip_back(y)) / 2, (flip_back(y) - flip_front(y)) / 2
    d = np.where(y > .5, rounded(x - mid, y - .5, wide, 5.6), np.abs(x - mid) - wide)
    return np.where(y < -63, rounded(x - mid, -63 - y, wide, 6.4), d)


def lanyard(x, y):
    return np.hypot(x + .4, y + 64) - 1.7


def bolsters(x, y, z, fine):
    a = np.abs(z)
    f = folder_flat(x, y)
    d = np.minimum(slab(f, a, 1.4, 2.4, .12), np.minimum(dome(both(f, -14 - y, .5), a, 2.2, 4.1, 1.5), dome(both(f, y + 58, .5), a, 2.2, 4.1, 1.5)))
    if fine:
        # Slanted cuts next to the coloured layers.
        slant = y + .35 * x
        for at in (-11.2, -8.9):
            d = np.maximum(d, np.where(y < -20, -9, a - 4.1 + line(slant - at, .4, .75)))
        d = np.maximum(d, np.where(y > -20, -9, a - 4.1 + line(slant + 60.8, .4, .75)))
    return cut(d, lanyard(x, y), .3)


def dimples(x, y):
    """Distance to the nearest of many points that lie in rows, each row shifted by half."""
    step, row = 2.7, 2.7 * .866
    best = 9.0
    for k in (0, 1):
        v = (y / row - k) / 2
        n = np.round(v)
        u = x / step - .5 * k
        best = np.minimum(best, np.hypot((u - np.round(u)) * step, (v - n) * 2 * row))
    return best


def folder_scale(x, y, z, fine):
    f = folder_flat(x, y)
    d = np.maximum(f + .12, np.maximum(y + 16, -56 - y))
    top = 4.4
    if fine:
        free = np.minimum(np.hypot(x - .8, y + 20.5), np.hypot(x - .8, y + 51.5)) - 2.9
        there = np.clip((-f - 1.9) * 2, 0, 1) * np.clip(free * 2, 0, 1) * np.clip((-16.9 - y) * 2, 0, 1) * np.clip((y + 55.1) * 2, 0, 1)
        r = dimples(x - .8, y + 36)
        top = top - there * .5 * np.sqrt(np.clip(1 - (r / 1.02) ** 2, 0, 1))
    return dome(d, np.abs(z), 2.2, top, 1.5)


def folder_handle():
    lo, hi = (-9.4, -70, -4.8), (10, 6.6, 4.8)
    volume("bolsters", lambda x, y, z: bolsters(x, y, z, True), lo, hi, .11, FRAME)
    volume("scales", lambda x, y, z: folder_scale(x, y, z, True), (-9, -57, -4.8), (10, -15, 4.8), .1, G10)
    for a, b in ((-14.25, -15.75), (-56.25, -57.75)):
        volume(f"layer {a}", lambda x, y, z, a=a, b=b: dome(np.maximum(folder_flat(x, y) + .1, np.maximum(y - a, b - y)), np.abs(z), 2.2, 4.15, 1.5), (-9, b - .3, -4.6), (10, a + .3, 4.6), .09, LINER)

    def spine(x, y, z):
        d = np.maximum(np.maximum(flip_back(y) - 1.9 - x, folder_flat(x, y) + .35), np.maximum(y + 10, -64.5 - y))
        d = np.maximum(d, -np.maximum(np.abs(((y + 13) % 3) - 1.5) - .35, flip_back(y) - 1.0 - x))
        return slab(d, np.abs(z), -1.5, 1.5, 0)
    volume("spine", spine, (5, -67, -1.8), (10, -9.6, 1.8), .1, LINER)
    for s in (-1, 1):
        screw(f"hinge {s}", 0, 0, 4.1, 2.8, (SCREW, LINER), s, .62, ring=.75)
        for y in (-20.5, -51.5):
            screw(f"bolt {y} {s}", .8, y, 4.4, 1.25, (SCREW, LINER), s, .35, .5)


def folder_handle_shape():
    lo, hi = (-9.4, -70, -4.8), (10, 6.6, 4.8)

    def whole(x, y, z):
        f = folder_flat(x, y)
        top = 4.1 + .3 * (smooth(-15.4, -16.2, y) - smooth(-55.8, -56.6, y))
        return cut(np.minimum(slab(f, np.abs(z), 1.4, 2.4, 0), dome(f, np.abs(z), 2.2, top, 1.5)), lanyard(x, y))
    volume("light sides", whole, lo, hi, .22, FRAME)
    volume("light spine", lambda x, y, z: slab(np.maximum(np.maximum(flip_back(y) - 1.9 - x, folder_flat(x, y) + .35), np.maximum(y + 10, -64.5 - y)), np.abs(z), -1.5, 1.5, 0),
           (5, -67, -1.8), (10, -9.6, 1.8), .25, LINER)
    for s in (-1, 1):
        button(f"light hinge ring {s}", 0, 0, 4.1, 3.55, LINER, s, .24, 20)
        button(f"light hinge {s}", 0, 0, 4.1, 2.8, SCREW, s, .62, 20)
        for y in (-20.5, -51.5):
            button(f"light bolt {y} {s}", .8, y, 4.4, 1.25, SCREW, s, .35, 12)


def stud(x, y, z, fine):
    """For the thumb: a small stepped wheel on each side."""
    a, r = np.abs(z), np.hypot(x - 1.4, y - 9.5)
    d = np.minimum(np.maximum(r - .95, a - 2.8), slab(r - 1.5, a, 1.75, 3, .25))
    if fine:
        d = np.maximum(d, -np.maximum(np.abs(((np.arctan2(y - 9.5, x - 1.4) / TAU * 14) % 1) - .5) - .22, 1.32 - r))
        d = np.maximum(d, a - 3 + .35 * (r < .8) + line(r - 1.05, .2, .2))
    return d


def folder_stud():
    volume("stud", lambda x, y, z: stud(x, y, z, True), (-.4, 7.7, -3.3), (3.2, 11.3, 3.3), .05, MILLED)


def folder_stud_shape():
    volume("light stud", lambda x, y, z: stud(x, y, z, False), (-.4, 7.7, -3.3), (3.2, 11.3, 3.3), .16, MILLED)


# ---- Hunting knife

HUNTER = Blade([(-3, -7.6), (0, -8.8), (7, -8.8), (10, -7.2), (13.5, -10.4), (34, -12), (50, -11.4), (62, -7.6), (72, -.8), (78, 5)],
               [(-3, 8), (0, 9), (40, 9), (52, 8.8), (62, 7.6), (71, 5.8), (78, 5.4)],
               1.7, 13.5, high=.5, swedge=47, teeth=(14, 38, 4, 2.3), groove=(14, 54, .655, 1.35, .75), mark=(0, 3.6, 1.2))


def hunter_blade():
    HUNTER.build("hunter", STEELS, 900)


def hunter_shape():
    HUNTER.light("light hunter", STEELS, also=[14 + 4 * k + d for k in range(6) for d in (.02, 2.48, 3.98)])


def cross(x, y, z, fine):
    """The guard bends towards the blade where the finger lies."""
    bend = 3.2 * smooth(7, 14, -x)
    end = box(x, z, -1, 0, 12.5, 4.7, 3.6)
    v = y + 3.6 - bend
    if fine:
        end = end + line(v, .3, .5)
    return slab(end, np.abs(v), -1.6, 1.6, .5)


def hunter_front(s):
    return -6.6 + 1.7 * np.abs(np.sin(np.clip((s - .04) / .72, 0, 1) * PI * 3)) - 2.4 * smooth(.76, .96, s)


def washers(x, y, z, fine):
    """Leather rings pressed together and ground into shape."""
    s = np.clip((-6.8 - y) / 47, 0, 1)
    a, b = hunter_front(s), 6.8 + .9 * np.sin(s * PI) - 1.2 * smooth(.7, 1, s)
    d = oval(x - (a + b) / 2, z, (b - a) / 2, 4.7 + .5 * np.sin(s * PI), 2.15)
    if fine:
        d = d + line(((y + 7) % 1.88) - .94, .24, .3)
    return both(d, np.maximum(y + 7.1, -53.4 - y), .3)


def cap(x, y, z, fine):
    s = np.clip((-55 - y) / 7.8, 0, 1)
    end = np.sqrt(np.maximum(.0004, 1 - (np.maximum(0, s - .3) / .7) ** 2))
    d = (oval(x + 1.8 + 1.2 * s, z, 7.7, 5.3, 2.2) + (1 - end) * 6) * np.where(s > .5, .6, 1)
    if fine:
        d = d + line(y + 56.6, .32, .4) + line(y + 57.8, .32, .4)
    return np.maximum(d, np.maximum(y + 55, -62.8 - y))


def collar(x, y, z, x0, w, t, low, high):
    return slab(oval(x - x0, z, w, t, 2.2), np.abs(y - (low + high) / 2), -(high - low) / 2, (high - low) / 2, .2)


COLLARS = [("guard", .2, 7.3, 5.15, -5.95, -5.1, 0), ("guard line", .2, 7.0, 4.95, -6.5, -5.9, 1), ("grip", .2, 7.3, 5.15, -7.2, -6.45, 0),
           ("end", -1.5, 7.55, 5.15, -54.0, -53.25, 0), ("end line", -1.5, 7.3, 4.95, -54.6, -53.9, 1), ("cap", -1.6, 7.55, 5.15, -55.2, -54.5, 0)]


def hunter_handle():
    volume("guard", lambda x, y, z: cross(x, y, z, True), (-14.4, -5.8, -5.4), (12.4, 2, 5.4), .1, FRAME)
    volume("leather", lambda x, y, z: washers(x, y, z, True), (-10, -54, -6), (9, -6.6, 6), .1, LEATHER)
    volume("cap", lambda x, y, z: cap(x, y, z, True), (-11.6, -63.2, -6), (6.8, -54.4, 6), .1, FRAME)
    for n, x0, w, t, low, high, metal in COLLARS:
        volume(n + " collar", lambda x, y, z, k=(x0, w, t, low, high): collar(x, y, z, *k), (x0 - w - .5, low - .3, -t - .5), (x0 + w + .5, high + .3, t + .5), .08, MILLED if metal else LINER)


def hunter_handle_shape():
    rings = []
    for x in [-13.5, -13.2, -12.4, -11.2, -9.9, -9, -8, -7, -4, 1, 5, 7.9, 9.2, 10.4, 11.2, 11.5]:
        deep = 1.1 + math.sqrt(max(0, 3.6 ** 2 - max(0, abs(x + 1) - 8.9) ** 2))
        mid = 3.2 * smooth(7, 14, -x) - 3.6
        end = .5 if x in (-13.5, 11.5) else 0
        h, c = 1.6 - end * .6, min(.5, deep * .4)
        rings.append(np.array([(x, mid + a, b) for a, b in ((-h, c - deep), (-h, deep - c), (c - h, deep), (h - c, deep), (h, deep - c), (h, c - deep), (h - c, -deep), (c - h, -deep))]))
    loft("light guard", rings, FRAME)
    rings = []
    for y in np.linspace(-7.1, -53.4, 34):
        s = min(1, max(0, (-6.8 - y) / 47))
        a, b = hunter_front(s), 6.8 + .9 * np.sin(s * PI) - 1.2 * smooth(.7, 1, s)
        rings.append(turned(y, (b - a) / 2, 4.7 + .5 * np.sin(s * PI), (a + b) / 2, 2.15))
    loft("light leather", rings, LEATHER)
    rings = []
    for s in (0, .15, .3, .45, .6, .73, .84, .92, .97, 1):
        end = math.sqrt(max(0, 1 - (max(0, s - .3) / .7) ** 2)) * .97 + .03
        rings.append(turned(-55 - 7.8 * s, 7.7 * end, 5.3 * end, -1.8 - 1.2 * s, 2.2))
    loft("light cap", rings, FRAME)
    for n, x0, w, t, low, high in (("upper", .2, 7.3, 5.15, -7.2, -5.1), ("lower", -1.55, 7.55, 5.15, -55.2, -53.25)):
        loft(f"light {n} collar", band(low, high, w, t, x0, 2.2), LINER)


# ---- Kunai

LEAF = Blade([(0, -3.2), (3, -4), (7, -8.4), (13, -12), (20, -12), (40, -7.4), (58, -2.4), (66, -.1)],
             [(0, 3.2), (3, 4), (7, 8.4), (13, 12), (20, 12), (40, 7.4), (58, 2.4), (66, .1)], 2.3, 7.4, twin=True, high=.44, mark=(0, 5.6, .72))


def leaf_blade():
    LEAF.build("leaf", STEELS)


def leaf_shape():
    LEAF.light("light leaf", STEELS)


def cord(x, y, z):
    """Two flat cords wound against each other. They cross in the middle of each side and leave gaps in between."""
    r = np.hypot(x / 3.75, z / 3.45)
    turn = np.arctan2(x, np.abs(z)) / TAU * np.where(z > 0, 1, -1)
    v = (y + 4.4) / 6.3
    d = (r - 1) * 3.5
    best = d + .62
    for way in (-1, 1):
        u = v + way * turn
        n = np.floor(u)
        f = np.abs(u - n - .5) * 6.3
        # Which of the two lies on top changes from one crossing to the next.
        over = .2 * way * np.cos(PI * n)
        thread = .07 * np.cos(f * TAU / .62)
        best = np.minimum(best, np.maximum(d - .38 - over + thread + .5 * np.clip(f / 1.62, 0, 1) ** 4, (f - 1.68) * .8))
    return np.maximum(best, np.maximum(y + 4.3, -42.4 - y))


def kunai_steel(x, y, z, fine):
    a = np.abs(z)
    r = np.hypot(x, y + 57)
    loop = slab(np.abs(r - 8.65) - 2.05, a, -2.1 + 0 * r, 2.1 - (line(r - 8.65, .3, .45) if fine else 0), .6)
    s = np.clip((2.5 - y) / 7, 0, 1)
    ferrule = np.hypot(x, z * 1.12) - 4.1 - .5 * np.sin(s * PI)
    if fine:
        ferrule = ferrule + line(y - .9, .3, .4) + line(y + 2.9, .3, .4)
    ferrule = both(ferrule, np.maximum(y - 2.5, -4.6 - y), .4)
    neck = np.maximum(np.hypot(x, z * 1.15) - 3.1, np.maximum(y + 45, -48.6 - y))
    return np.maximum(np.minimum(melt(loop, neck, 1.2), ferrule), 6.6 - r)


def leaf_handle():
    volume("steel", lambda x, y, z: kunai_steel(x, y, z, True), (-11.2, -68.2, -5.2), (11.2, 3, 5.2), .11, FRAME)
    volume("cord", cord, (-5, -43, -4.8), (5, -4, 4.8), .075, CORD)
    volume("under the cord", lambda x, y, z: np.maximum((np.hypot(x / 3.4, z / 3.1) - 1) * 3.1, np.maximum(y + 4, -43 - y)), (-4, -43.4, -4), (4, -3.6, 4), .12, LINER)
    volume("collar", lambda x, y, z: both(np.hypot(x, z * 1.12) - 4.3 + line(y + 44.1, .4, .5), np.maximum(y + 42.1, -46.1 - y), .5), (-5, -46.6, -4.6), (5, -41.6, 4.6), .09, LINER)


def leaf_handle_shape():
    hoop("light ring", 0, -57, 6.6, 10.7, 2.1, .55, FRAME)
    loft("light neck", [turned(y, 3.1, 2.7) for y in (-45, -48.4)], FRAME)
    rings = [turned(2.5, 3.75, 3.35)]
    for s in np.linspace(.06, .94, 7):
        r = 4.1 + .5 * math.sin(s * PI)
        rings.append(turned(2.5 - 7.1 * s, r, r / 1.12))
    loft("light ferrule", rings + [turned(-4.6, 3.75, 3.35)], FRAME)
    loft("light cord", [turned(y, 4.05, 3.75) for y in np.linspace(-4.3, -42.4, 7)], CORD)
    loft("light collar", band(-46.1, -42.1, 4.3, 3.84, c=.4), LINER)


# ---- Push daggers

FANG = Blade([(0, -6), (3, -9), (7, -10.6), (24, -10.2), (38, -7.6), (50, -3.4), (58, -.1)],
             [(0, 6), (3, 9), (7, 10.6), (24, 10.2), (38, 7.6), (50, 3.4), (58, .1)], 1.9, 6, twin=True, high=.36, groove=(9, 41, .5, 1.6, .9))


def fang_blade():
    FANG.build("fang", STEELS)


def fang_shape():
    FANG.light("light fang", STEELS)


def neck(x, y, z, fine):
    wide = 4.2 + 3.4 * smooth(-7, 0, y) + 2.4 * smooth(11, 16, -y)
    f = np.maximum(np.abs(x) - wide, np.maximum(y - 1.5, -18.5 - y))
    top = 2.6 - (line(f + 1.1, .24, .36) * (y > -15) if fine else 0)
    return slab(f, np.abs(z), -top, top, .45)


def fist(x, y, z, fine):
    """The handle across the palm, with room for the fingers and cut into small pyramids."""
    t = np.abs(x) / 20.5
    finger = .7 * np.abs(np.cos(x / 10.25 * PI))
    d = oval(y + 21.2, z, 4.7 + finger + 1.2 * t * t, 4.2 + .7 * finger, 2.2)
    if fine:
        round_ = np.arctan2(z, y + 21.2) * 4.6
        u, v = (x + round_) / 1.8, (x - round_) / 1.8
        tip = np.minimum(np.abs((u % 1) - .5), np.abs((v % 1) - .5)) * 2
        d = d + .34 * (1 - np.clip(tip * 1.6, 0, 1)) * np.clip((17.6 - np.abs(x)) * 2, 0, 1)
    return np.maximum(d, np.abs(x) - 19.4)


def fist_end(x, y, z, fine):
    a = np.abs(x)
    s = np.clip((a - 20.2) / 4, 0, 1)
    d = (oval(y + 21.2, z, 5.6, 4.7, 2.2) + (1 - np.sqrt(np.maximum(.0004, 1 - s ** 2.6))) * 4.2) * np.where(s > .55, .6, 1)
    if fine:
        d = d + line(a - 21.2, .28, .35)
        d = np.maximum(d, np.where(a > 22, .001 - np.maximum(np.hypot(y + 21.2, z) - 1.5, 23.2 - a), -9))
    return np.maximum(d, np.maximum(19.9 - a, a - 24.2))


def fang_handle():
    etch(volume("neck", lambda x, y, z: neck(x, y, z, True), (-8.2, -19, -3), (8.2, 2, 3), .09, FRAME), SCRIBED, mark(0, -5.6, 1))
    volume("fist", lambda x, y, z: fist(x, y, z, True), (-20, -28.4, -5.8), (20, -14, 5.8), .09, G10)
    volume("ends", lambda x, y, z: fist_end(x, y, z, True), (-24.8, -28, -5.6), (24.8, -14.4, 5.6), .1, FRAME)
    volume("rings", lambda x, y, z: slab(oval(y + 21.2, z, 5.9, 4.95, 2.2), np.abs(np.abs(x) - 19.65), -.45, .45, .15), (-20.6, -28, -5.8), (20.6, -14.4, 5.8), .1, LINER)
    for s in (-1, 1):
        screw(f"bolt {s}", 0, -11.6, 2.6, 1.7, (SCREW, LINER), s, .45, ring=.5)


def fang_handle_shape():
    y = np.concatenate([[-18.5, -16], np.linspace(-14, 0, 11), [1.5]])
    wide = 4.2 + 3.4 * smooth(-7, 0, y) + 2.4 * smooth(11, 16, -y)
    plank("light neck", [*zip(wide, y), *zip(-wide[::-1], y[::-1])], 2.6, .4, FRAME)

    def across(x, high, deep):
        r = turned(0, high, deep, p=2.2)
        return np.column_stack([np.full(len(r), float(x)), r[:, 0] - 21.2, r[:, 2]])
    rings = []
    for x in np.linspace(-19.4, 19.4, 30):
        f, s = .7 * abs(math.cos(x / 10.25 * PI)), abs(x) / 20.5
        rings.append(across(x, 4.7 + f + 1.2 * s * s, 4.2 + .7 * f))
    loft("light fist", rings, G10)
    for k in (-1, 1):
        rings = [across(k * 19.2, 5.9, 4.95), across(k * 20.1, 5.9, 4.95)]
        for s in (0, .25, .45, .62, .76, .87, .95, 1):
            less = (1 - math.sqrt(max(0, 1 - s ** 2.6))) * 4.4
            rings.append(across(k * (20.2 + 4 * s), 5.6 - less, 4.7 - less))
        loft(f"light end {k}", rings, FRAME)
        button(f"light bolt {k}", 0, -11.6, 2.6, 1.95, SCREW, k, .45, 14)


PIECES = [
    ("butterfly-blade", bali_blade, dict(KNIFE, shape=bali_shape, quads=4000)),
    ("butterfly-handle", handle_parts, dict(KNIFE, shape=handle_shape, quads=1500, longest=16)),
    ("butterfly-latch", latch_parts, dict(KNIFE, shape=latch_shape, quads=4000)),
    ("karambit-blade", talon_blade, dict(KNIFE, shape=talon_shape, quads=4000, steel=straightened)),
    ("karambit-handle", talon_handle, dict(KNIFE, shape=talon_handle_shape, quads=1800, longest=16)),
    ("bayonet-blade", spike_blade, dict(KNIFE, shape=spike_shape, quads=4000)),
    ("bayonet-handle", spike_handle, dict(KNIFE, shape=spike_handle_shape, quads=4000, longest=16)),
    ("flip-blade", folder_blade, dict(KNIFE, shape=folder_shape, quads=4000)),
    ("flip-handle", folder_handle, dict(KNIFE, shape=folder_handle_shape, quads=1800, longest=16)),
    ("flip-stud", folder_stud, dict(KNIFE, shape=folder_stud_shape, quads=140)),
    ("hunting-blade", hunter_blade, dict(KNIFE, shape=hunter_shape, quads=4000)),
    ("hunting-handle", hunter_handle, dict(KNIFE, shape=hunter_handle_shape, quads=4000, longest=16)),
    ("kunai-blade", leaf_blade, dict(KNIFE, shape=leaf_shape, quads=4000)),
    ("kunai-handle", leaf_handle, dict(KNIFE, shape=leaf_handle_shape, quads=4000, longest=16)),
    ("daggers-blade", fang_blade, dict(KNIFE, shape=fang_shape, quads=4000)),
    ("daggers-handle", fang_handle, dict(KNIFE, shape=fang_handle_shape, quads=4000, longest=16)),
]

# How the parts sit together, for pictures: where to, and whether turned round.
LOOK = {
    "butterfly": [("bali_blade", (0, 0)), ("handle_parts", (PIN, 0)), ("handle_parts", (-PIN, 0, 1)), ("latch_parts", (-PIN, -69))],
    "karambit": [("talon_blade", (0, 0)), ("talon_handle", (0, 0))],
    "bayonet": [("spike_blade", (0, 0)), ("spike_handle", (0, 0))],
    "flip": [("folder_blade", (0, 0)), ("folder_handle", (0, 0)), ("folder_stud", (0, 0))],
    "hunting": [("hunter_blade", (0, 0)), ("hunter_handle", (0, 0))],
    "kunai": [("leaf_blade", (0, 0)), ("leaf_handle", (0, 0))],
    "daggers": [("fang_blade", (0, 0)), ("fang_handle", (0, 0))],
}
