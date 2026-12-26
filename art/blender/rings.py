"""The halo and the headphones."""
import math
import numpy as np
import bpy
from kit import *

scene = open_scene("Halation - Rings")
GOLD = material("Halo gold", 0xFFA81C, 0xA8480A, metal=.75, rough=.24, gloss=.65, wear=.6, dye=1, shade=.7, grain=.12, corner=.6, glow=0xFF9A14, much=.05)
PALE = material("Halo gold, bright", 0xFFB42A, 0xCC6A10, metal=.55, rough=.2, gloss=.7, wear=.6, dye=1, shade=.6, corner=.5, glow=0xFFB428, much=.09)
DEEP = material("Halo ground", 0x8E2E0C, 0x4A1404, metal=.3, rough=.5, gloss=.15, wear=.2, dye=1, shade=.7, corner=.5)
GEM = material("Halo stone", 0x46E8F4, 0x0B6E92, metal=.2, rough=.05, gloss=1.0, wear=1.0, shade=.6, corner=.5, glow=0x2CD8EC, much=.40)
SHELL = material("Phones shell", 0x7D5CFF, 0x2C1A7A, metal=.25, rough=.2, gloss=.85, wear=.6, dye=1, corner=.6)
TRIM = material("Phones trim", 0xC4CCE2, 0x5A6078, metal=.9, rough=.22, gloss=.8, wear=.7, corner=.5)
HIDE = material("Phones leather", 0x343748, 0x12131C, rough=.6, gloss=.22, wear=.35, grain=.3, size=3, corner=.8)
THREAD = material("Phones thread", 0xBDB0FF, 0x5A4AA8, rough=.6, gloss=.1, dye=1, corner=.4)
BLACK = material("Phones black", 0x141622, 0x05060A, rough=.3, gloss=.45, wear=.3, corner=.5)
LAMP = material("Phones light", 0x4DF0E0, rough=.5, gloss=0, dye=1, shade=.1, glow=0x4DF0E0, much=.8)
BIG = 9.1


# ---------------------------------------------------------------- halo
def fold(a, n):
    """The angle to the nearest of n arms."""
    w = TAU / n
    return a - w * np.round(a / w)


def halo_form(x, y, z, less=0.0):
    p, a = np.hypot(x, z), np.arctan2(z, x)
    d = np.maximum(np.abs(p - BIG) - 1.25, np.abs(y) - .30)
    for n, off, long, wide, thick, bend in ((6, 0, 7.4, 1.25, .62, 0), (12, PI / 12, 4.4, .85, .46, .28), (24, PI / 24, 2.1, .46, .34, 0)):
        q = fold(a + off, n)
        t = np.clip((p - BIG - .8) / long, 0, 1)
        side = p * np.sin(q) + bend * np.sin((p - BIG) * 1.7)
        w = wide * (1 - t) ** .85 * (1 + .25 * np.sin(PI * np.clip(t * 1.4, 0, 1))) + .02
        # A blade has a ridge along its middle.
        blade = np.maximum(np.abs(side) / w + np.abs(y) / (thick * (1 - .75 * t)) - 1, 0) * w * .5
        blade = np.where(blade > 0, blade, (np.abs(side) / w - 1 + np.abs(y) / thick) * w * .5)
        blade = np.maximum(blade, np.maximum(p - BIG - .8 - long, BIG + .5 - p))
        blade = np.where(np.cos(q) > 0, blade, 9)
        d = np.minimum(d, blade)
    return d + less


def halo():
    low, high = (-17.4, -1.3, -17.4), (17.4, 1.3, 17.4)
    volume("rays", lambda x, y, z: np.maximum(halo_form(x, y, z), BIG + .9 - np.hypot(x, z)), low, high, .10, PALE, 25)
    a = np.linspace(0, TAU, 540, False)
    # A flat ground, a rope along both edges and a leaf scroll that stands out on both faces.
    volume("ground", lambda x, y, z: np.maximum(np.abs(np.hypot(x, z) - BIG) - 1.15, np.abs(y) - .24), low, high, .12, DEEP)
    for i, r in enumerate((BIG - 1.18, BIG + 1.18)):
        rope(f"edge {i}", np.column_stack([r * np.cos(a), 0 * a, r * np.sin(a)]), .42, (GOLD, PALE), True, .9, 8, (0, 1, 0))
    for face in (-1, 1):
        wave = BIG + .52 * np.sin(a * 18)
        tube(f"vine {face}", np.column_stack([wave * np.cos(a), np.full(540, face * .27), wave * np.sin(a)]), .15, PALE, 8, True, 1.0, (0, 1, 0))
        for k in range(36):
            b = TAU * (k + .5) / 36
            s = 1 if k % 2 else -1
            t = np.linspace(0, 1, 14)
            # Every bend of the vine sends out a small curled leaf.
            turn = b + .055 * (1 - np.cos(t * 4.4)) - .02
            r = BIG + s * (.50 - .62 * np.sin(t * 2.6) * (1 - .3 * t))
            tube(f"leaf {face} {k}", np.column_stack([r * np.cos(turn), np.full(14, face * .27), r * np.sin(turn)]), .16 * np.sin(PI * (.15 + .8 * t)) + .02, PALE, 7, False, .8, (0, 1, 0))
    pearl = [ball("pearl", (0, 0, 0), .40, PALE, 8, 12)]
    copies(pearl[0], [place(((BIG - 1.95) * math.cos(TAU * k / 48), 0, (BIG - 1.95) * math.sin(TAU * k / 48))) for k in range(48)])
    for k in range(6):
        b = TAU * k / 6
        c, s = math.cos(b), math.sin(b)
        at = np.array([BIG * c, 0, BIG * s])

        def local(x, y, z):
            return ((x - at[0]) * c + (z - at[2]) * s) * .82, y, -(x - at[0]) * s + (z - at[2]) * c

        def stone(x, y, z):
            u, y, w = local(x, y, z)
            q, h = np.hypot(u, w), np.abs(y)
            an = np.arctan2(w, u)
            side = q * np.cos(fold(an, 8))
            half = q * np.cos(fold(an + PI / 8, 8))
            return np.maximum.reduce(np.broadcast_arrays(side - 1.28, side * .62 + h * .80 - 1.42, half * .42 + h * .92 - 1.24, h - 1.12)) * .9

        def bed(x, y, z):
            u, y, w = local(x, y, z)
            q, an = np.hypot(u, w), np.arctan2(w, u)
            cup = np.maximum(np.abs(q - 1.52) - .24, np.abs(y) - .62)
            bead = length((q - 1.78), y) - .30 + .10 * np.cos(an * 20)
            claw = fold(an + PI / 4, 4)
            claws = length(q * np.cos(claw) - 1.34, (np.abs(y) - .72) * .8, q * np.sin(claw)) - .30
            return melt(np.minimum(cup, bead), claws, .15)
        box = at - 2.6, at + 2.6
        volume(f"stone {k}", stone, *box, .06, GEM, 12)
        volume(f"bed {k}", bed, *box, .06, GOLD)


# ---------------------------------------------------------------- headphones
def box2(a, b, w, h):
    q, r = np.abs(a) - w, np.abs(b) - h
    return np.hypot(np.maximum(q, 0), np.maximum(r, 0)) + np.minimum(np.maximum(q, r), 0)


def cup():
    my = -7.5
    a = np.linspace(0, TAU, 240, False)

    def ring(x, r):
        return np.column_stack([np.broadcast_to(x, a.shape), my + r * np.cos(a), r * np.sin(a)])

    def flat(x, y, z):
        return np.hypot(y - my, z)

    def round_(x, y, z):
        return np.arctan2(y - my, z)

    def cushion(x, y, z):
        r, an = flat(x, y, z), round_(x, y, z)
        fold_ = .16 * np.abs(np.sin(an * 11 + 1.6 * np.sin(an * 4))) ** 8 * smooth(9.6, 8.9, x)
        return np.maximum(np.hypot(r - 4.3, (x - 10) * .95) - 1.55 + fold_, 8.8 - x)
    low, high = (8.4, my - 7.2, -7.2), (14.6, my + 7.2, 7.2)
    volume("cushion", cushion, low, high, .09, HIDE)
    for k in range(44):
        b = TAU * k / 44
        t = np.linspace(-.042, .042, 5) + b
        tube(f"stitch {k}", np.column_stack([np.full(5, 9.72), my + 5.82 * np.cos(t), 5.82 * np.sin(t)]), .10, THREAD, 6)
    volume("inside", lambda x, y, z: np.maximum(flat(x, y, z) - 3.4, np.abs(x - 10.2) - .3 + .10 * (np.sin(y * 6) * np.sin(z * 6) > .3)), low, high, .10, BLACK)

    def shell(x, y, z):
        r, an = flat(x, y, z), round_(x, y, z)
        d = box2(r - 2.75, x - 12.1, 3, .55) - 1
        d = np.maximum(d, -np.maximum(r - 4.85, 12.9 - x))
        # Cooling slots around the side, in four groups.
        slot = np.maximum(np.maximum(np.abs(fold(an, 48)) * 6.7 - .17, np.abs(x - 12.35) - .55), 6.35 - r)
        slot = np.where(np.abs(fold(an, 4)) < .42, slot, 9)
        return np.maximum(d, -slot)
    volume("shell", shell, low, high, .07, SHELL)
    tube("rim", ring(13.2, 5.2), .50, TRIM, 16, True, 1.0, (1, 0, 0))
    tube("lip", ring(13.45, 4.82), .16, LAMP, 8, True, 1.0, (1, 0, 0))
    tube("seam", ring(11.1, 6.1), .40, TRIM, 14, True, 1.0, (1, 0, 0))
    volume("glass", lambda x, y, z: np.maximum(flat(x, y, z) - 4.85, np.abs(x - 12.95) - .25), low, high, .12, BLACK)
    for k in range(4):
        b = TAU * (k + .5) / 4
        ball(f"screw {k}", (13.55, my + 5.2 * math.cos(b), 5.2 * math.sin(b)), (.22, .34, .34), TRIM, 8, 12)


def arch(x, y):
    return (np.abs(x) ** 4.6 + np.abs((y + 8) * 1.08) ** 4.6) ** (1 / 4.6)


def band():
    low, high = (-14.6, -21.4, -8.6), (14.6, -6, 8.6)

    def top(x, y, z):
        d = np.maximum(box2(arch(x, y) - 12.45, z, .4, 1.55) - .45, y + 13)
        slot = np.maximum(np.maximum(np.abs(z) - .75, np.abs(x) - 9.4), 13.05 - arch(x, y))
        groove = np.maximum(np.abs(np.abs(z) - 1.36) - .07, 13.16 - arch(x, y))
        return np.maximum(np.maximum(d, -slot), -groove)
    volume("top", top, low, high, .08, SHELL)
    volume("slot", lambda x, y, z: np.maximum(np.maximum(np.abs(arch(x, y) - 12.9) - .16, np.abs(z) - .8), np.abs(x) - 9.45), low, high, .10, BLACK)

    def pad(x, y, z):
        puff = .34 * np.abs(np.cos(x * .8)) ** .6
        tufts = -.05 * np.abs(np.sin(z * 2.2)) ** 6
        return np.maximum(box2(arch(x, y) - 11.1, z, .35, 1.9) - .4 - puff - tufts, np.maximum(y + 14.5, np.abs(x) - 9.6)) * .9
    volume("pad", pad, low, high, .09, HIDE)
    for s in (-1, 1):
        for k in range(38):
            x = -9.1 + 18.2 * k / 37
            q = np.linspace(x - .15, x + .15, 4)
            f = -8 - (11.05 ** 4.6 - np.abs(q) ** 4.6) ** (1 / 4.6) / 1.08
            tube(f"stitch {s} {k}", np.column_stack([q, f, np.full(4, s * (2.33 + .30 * abs(math.cos(x * .8)) ** .6))]), .09, THREAD, 6)

        def slide(x, y, z):
            d = np.maximum(np.maximum(np.abs(np.abs(x) - 12.3) - .72, np.abs(y + 13) - 3.0), np.abs(z) - 1.3)
            notch = np.maximum(np.maximum(np.abs(np.abs(x) - 13.05) - .16, np.abs(z) - .7), np.abs((y + 11.6) % .72 - .36) - .13)
            return np.maximum(d, -np.where(y > -14.8, notch, 9))
        volume(f"slide {s}", lambda x, y, z: np.maximum(slide(x, y, z), -s * x), low, high, .08, TRIM, 25)

        def fork(x, y, z):
            r = np.hypot(y + 7.5, z)
            return np.maximum(np.maximum(box2(r - 7.4, np.abs(x) - 12.3, .25, .55) - .2, y + 7), -s * x)
        volume(f"fork {s}", fork, low, high, .09, TRIM)
        for e in (-1, 1):
            ball(f"joint {s} {e}", (s * 12.3, -7.4, e * 7.4), (1.05, .72, .72), TRIM, 12, 20)
            ball(f"pin {s} {e}", (s * 13.25, -7.4, e * 7.4), (.24, .36, .36), LAMP, 8, 12)


PIECES = [
    ("halo", halo, dict(quads=1500, sharp=7.5, voxel=.17, longest=5, crease=30, reach=.3, glows=True)),
    ("phones-cup", cup, dict(quads=900, sharp=8, voxel=.17, crease=40, reach=.3)),
    ("phones-band", band, dict(quads=1000, sharp=7.5, voxel=.17, crease=40, reach=.3)),
]
