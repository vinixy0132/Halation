"""The companions: a wisp, a small planet, a stone with a golden band and a ghost with a lantern. They look towards -z."""
import math
import numpy as np
from kit import *
from trim import *
import ice
from ice import stone, hull

scene = open_scene("Halation - Companions")
FIRE = painted("Spirit fire", rough=.5, gloss=.15, wear=.1, dye=1, shade=.25, corner=1.2, deep=.8, glows=True)
GLOSS = painted("Glossy eye", rough=.05, gloss=1.0, wear=.05, shade=.25, corner=.5, deep=.8, glows=True)
CLOTH = painted("Ghost cloth", rough=.6, gloss=.12, wear=.15, dye=1, shade=.55, corner=1.4, deep=.62, glows=True)
ROCK = painted("Planet", rough=.45, gloss=.25, wear=.1, dye=1, shade=.4, corner=1.0, deep=.7)
DUST = painted("Planet ring", rough=.4, gloss=.35, wear=.2, shade=.3, corner=1.0, deep=.8, glows=True)
MOON = painted("Moon", rough=.7, gloss=.08, wear=.35, shade=.8, corner=.8, deep=.5)
AMETHYST = painted("Amethyst", metal=.12, rough=.05, gloss=.95, wear=.3, dye=1, shade=.34, corner=.8, deep=.72, glows=True)
BRASS = material("Old brass", 0xE6B45C, 0x5E3410, metal=.95, rough=.22, gloss=.75, wear=.7, grain=.2, size=1.2, corner=.7)
IRON = material("Lantern iron", 0x5A5560, 0x17141C, metal=.8, rough=.35, gloss=.5, wear=.8, grain=.25, corner=.7)
PANE = painted("Lantern glass", rough=.08, gloss=.9, wear=.1, shade=.2, corner=.8, deep=.9, glows=True)
GOLD = gold()
SIGN = material("Lit sign", 0xF6DCFF, rough=.3, gloss=.5, dye=1, shade=.1, glow=0xD07CFF, much=1.0)


# ---------------------------------------------------------------- wisp
TONGUES = [(0, .3, 3.5, 14.8, 1.0), (1.35, 4.0, 1.9, 10.2, .55), (2.6, 3.8, 1.8, 8.6, .6), (3.75, 3.9, 1.8, 9.4, -.6), (4.95, 4.0, 1.9, 9.0, -.55), (.62, 4.3, 1.3, 7.2, .5), (5.75, 4.3, 1.3, 7.8, -.5)]


def tongue(a, out, r, high, twist, n=14):
    """A lick of fire that rises beside the body and leans over at its end."""
    t = np.linspace(0, 1, n)
    b = a + twist * .55 * t
    # The outer ones swing out first and curl back over their tips.
    q = out * (1 + (.42 * np.sin(PI * t * .8) - .10 * t) * (out > 1))
    x = q * np.sin(b) + 2.6 * twist * t ** 3 * (out < 1)
    z = q * np.cos(b) * .9 + 1.2 * t ** 2 * (out < 1)
    return np.column_stack([x, .5 - t * high, z, np.maximum(.10, r * (1 - t) ** .75 * (1 + .25 * np.sin(PI * t)))])


def wisp_form(x, y, z, fat=0.0):
    d = egg(x, y - 1.0, z, 5.9 + fat, 5.5 + fat, 5.35 + fat)
    for a in TONGUES:
        p = tongue(*a)
        e = None
        for q, w in zip(p[:-1], p[1:]):
            v = w[:3] - q[:3]
            h = np.clip(((x - q[0]) * v[0] + (y - q[1]) * v[1] + (z - q[2]) * v[2]) / v.dot(v), 0, 1)
            s = length(x - q[0] - v[0] * h, y - q[1] - v[1] * h, z - q[2] - v[2] * h) - q[3] - (w[3] - q[3]) * h - fat * .7
            e = s if e is None else np.minimum(e, s)
        d = melt(d, e, .75)
    return d


def fire_paint(ob, face, high, low):
    x, y, z = (q.astype(float) for q in spots(ob))
    up = np.clip((low - y) / (low + high), 0, 1)
    side = np.arctan2(x, z)
    flow = cloud(np.cos(side) * 3 + 7, y * .30 + np.sin(side) * 3, 111)
    thread = cloud(side * 5 + .22 * y + 2.2 * flow, y * .16, 112, 3)
    t = np.clip(up + .20 * (flow - .5), 0, 1)
    c = ramp(t, (0, 0x8AF4FF), (.22, 0x35C8FF), (.48, 0x1C8CFF), (.72, 0x2A54F0), (.9, 0x4A34D8), (1, 0x7A50F0))
    c = over(c, 0xE0FFFF, .60 * smooth(.56, .72, thread) * smooth(1, .3, t))
    c = over(c, 0x123CC8, .45 * smooth(.42, .26, thread) * smooth(.05, .4, t))
    c = over(c, 0xFFFFFF, .5 * smooth(.70, .78, thread))
    light = c * (.42 + .30 * smooth(.45, .75, thread))[:, None]
    if face:
        f = smooth(-1.5, -3.6, z)
        d = np.hypot(x / 4.5, (y - 1.6) / 3.7) + .16 * (cloud(side * 6, y * .8, 113) - .5)
        on = smooth(1.12, .72, d) * f
        c = over(c, 0xF2FEFF, on)
        c = over(c, 0x9CEBFF, .5 * smooth(.62, 1.0, d) * on)
        c = over(c, 0xFF9CC0, .55 * f * smooth(1.05, .3, np.hypot((np.abs(x) - 3.3) / .95, (y - 2.6) / .60)))
        light = light * (1 - on)[:, None] + on[:, None] * np.array((.34, .42, .46))
    return paint(ob, c, light)


def wisp():
    ob = volume("fire", wisp_form, (-8, -16, -7), (8, 8, 8.5), .11, FIRE, 60)
    x, y, z = (q.astype(float) for q in spots(ob))
    side = np.arctan2(x, z)
    flow = cloud(np.cos(side) * 3 + 7, y * .30 + np.sin(side) * 3, 111)
    relief(ob, .34 * (cloud(side * 5 + .22 * y + 2.2 * flow, y * .16, 112, 3) - .5) * smooth(-2.2, .5, z + .25 * y * (y < 0)))
    fire_paint(ob, True, 14.6, 6.6)


def wisp_shape():
    volume("fire", lambda x, y, z: wisp_form(x, y, z, .06), (-8, -16, -7), (8, 8, 8.5), .42, FIRE, 60)


def wisp_hand():
    def form(x, y, z):
        d = egg(x, y - .2, z, 1.7, 1.7, 1.6)
        for q, r in (((0, -1.0, 0), 1.35), ((.2, -2.4, .1), .95), ((.7, -3.7, .2), .50), ((1.4, -4.7, .3), .14)):
            d = melt(d, length(x - q[0], y - q[1], z - q[2]) - r, 1.1)
        return d
    fire_paint(volume("flame", form, (-3, -6, -3), (3, 3, 3), .07, FIRE, 60), False, 5.0, 2.0)


# ---------------------------------------------------------------- faces
def eye():
    ob = volume("eye", lambda x, y, z: egg(x, y, z, 1.18, 1.72, .56), (-1.5, -2, -.8), (1.5, 2, .8), .03, GLOSS, 60)
    x, y, z = (q.astype(float) for q in spots(ob))
    u, v = x / 1.18, y / 1.72
    r = np.hypot(u, v)
    front = smooth(.05, -.12, z)
    c = ramp(np.clip(.5 + .5 * v + .1 * r, 0, 1), (0, 0x05030E), (.45, 0x120A30), (.75, 0x3A2A8E), (1, 0x7A6CF0))
    star = cloud(x * 6, y * 6, 121, 2)
    c = over(c, 0xA8B4FF, .65 * smooth(.70, .82, star) * smooth(-.1, .5, v) * smooth(.95, .7, r))
    c = over(c, 0x04020A, smooth(.86, .97, r))
    dot = np.maximum(smooth(1.08, .92, np.hypot((u + .30) / .34, (v + .42) / .30)), .85 * smooth(1.1, .85, np.hypot((u - .34) / .15, (v - .30) / .13))) * front
    moon = .55 * smooth(.10, .02, np.abs(np.hypot(u, v + .06) - .72)) * smooth(.35, .75, v) * front
    c = over(over(c, 0xB9C2FF, moon), 0xFFFFFF, dot)
    paint(ob, c, (dot * .9 + moon * .5)[:, None] * np.array((.9, .92, 1.)))


def mouth():
    ob = volume("mouth", lambda x, y, z: np.maximum(egg(x, y + .05, z, 1.0, .82, .36), -(y + .62 - .10 * x * x)), (-1.3, -1.1, -.6), (1.3, 1.1, .6), .025, GLOSS, 60)
    x, y, z = (q.astype(float) for q in spots(ob))
    c = ramp(np.clip(y + .5, 0, 1), (0, 0x16040E), (1, 0x4A1026))
    c = over(c, 0xF0688C, smooth(1.05, .85, np.hypot(x / .62, (y - .62) / .42)))
    c = over(c, 0xFFB0C4, .7 * smooth(1.0, .6, np.hypot((x + .15) / .26, (y - .48) / .13)))
    c = over(c, 0xFFFFFF, smooth(-.42, -.47, y) * smooth(.62, .54, np.abs(x)))
    paint(ob, c)


# ---------------------------------------------------------------- ghost
def sheet(n, m, fat=0.0, calm=False):
    """The cloth that hangs over nothing: points of its outside, rows from the crown down to the hem."""
    t, a = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, TAU, m, False), indexing='ij')
    k = np.clip(t / .42, 0, 1)
    r = np.where(t < .42, 5.45 * np.sin(k * PI / 2) ** .92, 5.45 + 1.0 * ((t - .42) / .58) ** 1.8)
    y = np.where(t < .42, -8.3 + 6.6 * (1 - np.cos(k * PI / 2)), -1.7 + 9.0 * (t - .42) / .58)
    fall = np.clip((t - .30) / .70, 0, 1)
    # Folds begin at the shoulders and get deeper; the front stays smooth for the face.
    front = np.exp(-((a - PI * 1.5) / .75) ** 2)
    way = a + .34 * np.sin(2 * a + 1) + .16 * np.sin(5 * a + 2) + .25 * fall * np.sin(a + .6)
    fold = np.cos(way * 7) * .5 + .5
    deep = 1.75 * fall ** 1.5 * (1 - .75 * front * smooth(1, .72, t))
    r = r + deep * (fold ** 1.25 - .52)
    if not calm:
        r = r + .16 * fall * np.sin(way * 21 + 2 * t) + .05 * np.sin(way * 47) * fall
    y = y + 1.5 * fall ** 3 * (fold - .35) + .35 * fall ** 2 * np.sin(3 * a + 1)
    r = np.maximum(.02, r + fat)
    return np.stack([r * np.cos(a), y, r * np.sin(a)], -1), t, a, fold


def cloth_mesh(name, n, m, thick, fat=0.0, calm=False):
    p, t, a, fold = sheet(n, m, fat, calm)
    q = p.copy()
    flat = np.hypot(p[..., 0], p[..., 2])
    k = np.maximum(.02, flat - thick) / np.maximum(.02, flat)
    q[..., 0] *= k
    q[..., 2] *= k
    q[..., 1] += thick * smooth(.4, 0, t)
    # Down the outside and up again on the inside.
    pts = np.concatenate([p, q[::-1]])
    ob = mesh(name, pts.reshape(-1, 3), [g[::-1] for g in grid(2 * n, m, wrap_c=True)], CLOTH, 60)
    return ob, np.concatenate([p, p[::-1]]), np.concatenate([t, t[::-1]]), np.concatenate([a, a]), np.concatenate([fold, fold[::-1]]), np.arange(2 * n)[:, None] * np.ones(m) >= n


def ghost():
    ob, p, t, a, fold, inside = cloth_mesh("sheet", 250, 620, .34)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    fall = np.clip((t - .30) / .70, 0, 1)
    c = ramp(t + .10 * (cloud(np.cos(a) * 3 + 5, y * .4 + np.sin(a) * 3, 131) - .5), (0, 0xFFFFFF), (.45, 0xF4F6FF), (.68, 0xD6DFFF), (.86, 0xA2B2FC), (1, 0x7C7CF0))
    c = over(c, 0x6A74D8, .40 * smooth(.45, .0, fold) * fall ** 1.2)
    c = over(c, 0xFFFFFF, .45 * smooth(.6, 1, fold) * fall)
    weave = .5 + .5 * np.sin(a * 190) * np.sin(y * 17)
    c = over(c, 0x9AA6E0, .13 * weave)
    # A band of embroidered stars and moons follows the hem between two seams.
    s = a / TAU * 14
    i = np.floor(s)
    u, w = (s - i - .5) * 2.75, (.868 - t) * 14.5
    q = np.hypot(u, w)
    b = np.arctan2(w, u)
    star = q * (1 + .42 * np.cos(4 * b)) - .62
    moon = np.maximum(q - .62, .52 - np.hypot(u - .28, w - .10))
    sign = np.where(i % 2 == 0, star, moon)
    on = smooth(.05, -.05, sign)
    seam = np.maximum(smooth(.0032, .0018, np.abs(t - .800)), smooth(.0032, .0018, np.abs(t - .936))) * smooth(-.35, .0, np.sin(a * 110))
    c = over(c, 0x5C54D0, .9 * seam)
    c = over(c, 0xFFE08A, on)
    edge = smooth(.978, .990, t)
    c = over(c, 0xE8ECFF, .8 * edge)
    front = z < 0
    blush = smooth(1.05, .25, np.hypot((np.abs(x) - 3.35) / 1.0, (y - .55) / .58)) * front
    c = over(c, 0xFF9CBE, .55 * blush)
    c = over(c, 0x2A2468, inside * .90)
    c = over(c, 0x5A54C0, inside * .5 * smooth(.6, 1, t))
    light = c * (.10 + .20 * fall)[..., None] * (~inside)[..., None] + (on * ~inside)[..., None] * np.array((1., .76, .34)) * .75
    paint(ob, c.reshape(-1, 3), light.reshape(-1, 3))


def ghost_shape():
    cloth_mesh("sheet", 15, 42, .34, .05, True)


def ghost_arm():
    """A sleeve with nothing in it: it starts inside the cloth and ends in a soft point."""
    n, m = 150, 220
    t, a = np.meshgrid(np.linspace(0, 1, n), np.linspace(0, TAU, m, False), indexing='ij')
    x = -3.3 + 8.1 * t
    r = np.interp(t, (0, .06, .2, .5, .75, .92, 1), (.02, 1.05, 1.55, 1.65, 1.25, .62, .02))
    way = a + .4 * np.sin(2 * a) + 1.1 * t
    r = r * (1 + .10 * np.cos(way * 5) * smooth(0, .3, t) * smooth(1, .7, t) + .02 * np.sin(way * 17))
    p = np.stack([x, r * np.cos(a) + .5 * t ** 2, r * np.sin(a)], -1)
    ob = mesh("sleeve", p.reshape(-1, 3), grid(n, m, wrap_c=True), CLOTH, 60)
    c = ramp(t, (0, 0xF8FAFF), (.55, 0xE4EAFF), (1, 0xA8B6FC))
    c = over(c, 0x6A74D8, .30 * smooth(0, -1, np.cos(way * 5)) * smooth(0, .3, t))
    c = over(c, 0x9AA6E0, .13 * (.5 + .5 * np.sin(a * 60) * np.sin(x * 17)))
    paint(ob, c.reshape(-1, 3), (c * .16).reshape(-1, 3))


def lantern():
    six = TAU * (np.arange(6) + .5) / 6

    def ring6(r):
        return [(r * math.cos(a), r * math.sin(a)) for a in six]

    def layer(name, rows, mat):
        """A six sided part: rows of height and radius."""
        pts = np.concatenate([np.column_stack([[q[0] for q in ring6(r)], [y] * 6, [q[1] for q in ring6(r)]]) for y, r in rows])
        return mesh(name, pts, grid(len(rows), 6, wrap_c=True, caps=True), mat, 20)
    layer("foot", [(4.85, 2.3), (4.75, 2.5), (4.35, 2.5), (4.2, 2.35), (4.1, 2.95), (3.6, 3.05), (3.45, 2.9), (3.35, 2.5)], BRASS)
    layer("sill", [(3.4, 2.62), (3.3, 2.72), (3.05, 2.72), (2.95, 2.6)], IRON)
    layer("head", [(-1.35, 2.6), (-1.45, 2.75), (-1.7, 2.75), (-1.8, 3.1), (-2.05, 3.2), (-2.2, 3.05), (-2.35, 2.55), (-2.9, 1.9), (-3.3, 1.35), (-3.45, 1.0), (-3.7, .95)], BRASS)
    turned("crown", (0, 0, 0), [(-3.3, .5), (-3.6, .82), (-3.8, .82), (-3.95, .5), (-4.2, .42), (-4.3, .30)], BRASS, 32, (0, 1, 0))
    ringed = np.linspace(0, TAU, 50, False)
    tube("ring", np.stack([.78 * np.cos(ringed), -4.72 + .62 * np.sin(ringed), 0 * ringed], 1) * (1, 1, 1), .17, BRASS, 12, True)
    for k, a in enumerate(six):
        x, z = 2.5 * math.cos(a), 2.5 * math.sin(a)
        turned(f"post {k}", (x, 0, z), [(-1.5, .30), (-1.3, .30), (-1.2, .18), (.6, .18), (.7, .28), (.95, .28), (1.05, .18), (2.9, .18), (3.0, .30), (3.1, .30)], BRASS, 16, (0, 1, 0))
        ball(f"knob {k}", (3.02 * math.cos(a), -2.35, 3.02 * math.sin(a)), (.24, .30, .24), BRASS, 10, 12)
        # A thin cross in front of every pane.
        b = a + TAU / 12
        w = np.array((math.cos(b), 0, math.sin(b)))
        s = np.array((-math.sin(b), 0, math.cos(b)))
        q = w * 2.24
        tube(f"bar {k}", [q + (0, -1.4, 0), q + (0, 3.1, 0)], .075, IRON, 8, up=(1, 0, .1))
        tube(f"bar b {k}", [q - s * 1.2 + (0, .85, 0), q + s * 1.2 + (0, .85, 0)], .075, IRON, 8)
    # The panes take their light from the flame behind them.
    n = 60
    y, u = np.meshgrid(np.linspace(-1.5, 3.2, n), np.linspace(-1, 1, 24), indexing='ij')
    for k in range(6):
        b = six[k] + TAU / 12
        w, s = np.array((math.cos(b), math.sin(b))), np.array((-math.sin(b), math.cos(b)))
        p = w[None, None] * 2.10 + s[None, None] * (u * 1.24)[..., None]
        ob = mesh(f"pane {k}", np.stack([p[..., 0], y, p[..., 1]], -1).reshape(-1, 3), grid(n, 24), PANE, 60)
        x = u * 1.24
        flame = np.hypot(x / (.62 * np.clip((y + 1.1) / 1.6, .12, 1) ** .7), (y - 1.35) / 1.75)
        glow = np.exp(-np.hypot(x / 1.3, (y - 1.2) / 2.0) ** 2)
        c = ramp(glow, (0, 0x7A2A08), (.35, 0xD8641A), (.7, 0xFFA83A), (1, 0xFFD880))
        c = over(c, 0xFFE9A8, smooth(1.10, .80, flame))
        c = over(c, 0xFFFFFF, smooth(.72, .45, np.hypot(x / .42, (y - 1.75) / .95)))
        c = over(c, 0x6AB8FF, .6 * smooth(.5, .2, np.hypot(x / .5, (y - 2.75) / .35)))
        c = over(c, 0xFFF4D8, .35 * smooth(.10, .0, np.abs(x * .8 + y * .5 - 1.0) - .16))
        paint(ob, c.reshape(-1, 3), (c * (.35 + .65 * glow)[..., None]).reshape(-1, 3))


def lantern_shape():
    six = TAU * (np.arange(6) + .5) / 6
    rows = [(4.85, 2.45), (4.2, 2.5), (4.1, 3.02), (3.5, 3.02), (3.3, 2.70), (-1.5, 2.70), (-1.8, 3.16), (-2.2, 3.16), (-3.4, 1.15), (-3.75, .85), (-4.25, .40)]
    pts = np.concatenate([np.column_stack([r * np.cos(six), np.full(6, y), r * np.sin(six)]) for y, r in rows])
    mesh("body", pts, grid(len(rows), 6, wrap_c=True, caps=True), BRASS, 20)
    a = np.linspace(0, TAU, 10, False)
    tube("ring", np.stack([.78 * np.cos(a), -4.72 + .62 * np.sin(a), 0 * a], 1), .20, BRASS, 5, True)


# ---------------------------------------------------------------- planet
def warp(a, y, seed, k):
    """Bands torn into swirls by the wind."""
    x, z = np.cos(a), np.sin(a)
    n = cloud(x * 2.2 + 5, z * 2.2 + y * .55, seed) - .5
    m = cloud(x * 5 + 9, z * 5 + y * 1.6 + 2 * n, seed + 1) - .5
    return y + k * (1.1 * n + .55 * m)


def planet():
    n, m = 420, 760
    h, a = np.meshgrid(np.linspace(0, PI, n), np.linspace(0, TAU, m, False), indexing='ij')
    r, y = 6.15 * np.sin(h), -6.0 * np.cos(h)
    # A great storm pushes the bands apart.
    da = (a - 4.55 + PI) % TAU - PI
    su, sv = da * r / 1.75, (y - 1.75) / .92
    storm = np.hypot(su, sv)
    turn = np.arctan2(sv, su)
    b = warp(a, y, 141, 1.0) + .75 * np.sign(sv) * np.exp(-(storm / 1.5) ** 2)
    small = warp(a * 1.0, y, 144, .6)
    band = .5 + .5 * np.sin(b * 2.05 + .8 * np.sin(b * .9 + 1)) + .22 * (np.sin(small * 9.5) * .5) + .20 * (cloud(np.cos(a) * 9 + 11, np.sin(a) * 9 + small * 4, 147) - .5)
    c = ramp(np.clip(band, 0, 1), (0, 0x6E2C16), (.18, 0xA8502A), (.38, 0xD98A4C), (.58, 0xF2C48C), (.78, 0xFCE8C8), (1, 0xFFF8EA))
    fine = cloud(np.cos(a) * 7 + 3, np.sin(a) * 7 + small * 7, 150, 5)
    c = over(c, 0x8A3A1C, .34 * smooth(.42, .25, fine))
    c = over(c, 0xFFFFFF, .32 * smooth(.62, .8, fine))
    # Small white storms run in a row along one band.
    for k in range(9):
        q = np.hypot(((a - .3 - k * .48 + PI) % TAU - PI) * r / .42, (y + 2.55 + .10 * math.sin(k * 2.1)) / .27)
        c = over(c, 0xFFF4E2, .9 * smooth(1.1, .5, q))
    swirl = .5 + .5 * np.sin(storm * 9 - turn * 2)
    c = over(c, 0xFFEFD6, .85 * smooth(1.55, 1.15, storm))
    c = over(c, 0xC2452A, smooth(1.08, .92, storm))
    c = over(c, 0xF08A5C, .65 * swirl * smooth(1.05, .85, storm))
    c = over(c, 0x8A2416, .7 * smooth(.35, .1, storm))
    pole = smooth(.62, .20, np.sin(h))
    c = over(c, 0x7A5A6A, .55 * pole)
    c = over(c, 0xE8D8D8, .4 * pole * (.5 + .5 * np.sin(a * 5 + 9 * np.sin(h))))
    c = np.clip(c, 0, 1)
    paint(mesh("ball", np.stack([r * np.cos(a), y, r * np.sin(a)], -1).reshape(-1, 3), [g[::-1] for g in grid(n, m, wrap_c=True)], ROCK, 60), c.reshape(-1, 3))


def planet_shape():
    h, a = np.meshgrid(np.linspace(0, PI, 14), np.linspace(0, TAU, 24, False), indexing='ij')
    mesh("ball", np.stack([6.2 * np.sin(h) * np.cos(a), -6.05 * np.cos(h), 6.2 * np.sin(h) * np.sin(a)], -1).reshape(-1, 3), [g[::-1] for g in grid(14, 24, wrap_c=True)], ROCK, 60)


BELT = ((7.75, 9.55), (9.95, 11.7))


def belt(n, m, high):
    out = []
    for low, top in BELT:
        r, a = np.meshgrid(np.linspace(low, top, n), np.linspace(0, TAU, m, False), indexing='ij')
        side = [np.stack([r * np.cos(a), np.full(r.shape, s * high), r * np.sin(a)], -1) for s in (-1, 1)]
        out.append((np.concatenate([side[0], side[1][::-1]]), np.concatenate([r, r[::-1]]), np.concatenate([a, a])))
    return out


def planet_ring():
    for i, (p, r, a) in enumerate(belt(90, 1100, .20)):
        n = len(p)
        # Hundreds of thin rings, each with its own shade, and lumps of ice between them.
        lane = cloud(r * 9.0, 0 * r + 3, 161, 4)
        thin = cloud(r * 34.0, 0 * r + 8, 163, 2)
        c = ramp(lane * .8 + .35 * thin - .05, (0, 0x4A3626), (.3, 0x9C7650), (.55, 0xD9B684), (.8, 0xF6E4C2), (1, 0xFFFFFF))
        if i:
            c = over(c, 0xA9C6F0, .45 + .35 * lane)
        ice_ = cloud(a * 60, r * 7, 165, 2)
        c = over(c, 0xFFFFFF, .85 * smooth(.72, .80, ice_))
        c = over(c, 0x3A2A20, .5 * smooth(.28, .20, ice_))
        rim = np.minimum(r - BELT[i][0], BELT[i][1] - r)
        c = over(c, 0x4A3A34, .5 * smooth(.12, .02, rim))
        light = (smooth(.72, .80, ice_) * .9 + .12 * lane)[..., None] * np.array((.92, .96, 1.))
        ob = mesh(f"belt {i}", p.reshape(-1, 3), grid(n, 1100, wrap_r=True, wrap_c=True), DUST, 60)
        relief(ob, (.05 * (thin - .5)).ravel())
        paint(ob, c.reshape(-1, 3), light.reshape(-1, 3))


def planet_ring_shape():
    for i, (p, _, _) in enumerate(belt(2, 40, .24)):
        mesh(f"belt {i}", p.reshape(-1, 3), grid(4, 40, wrap_r=True, wrap_c=True), DUST, 60)


def planet_moon():
    n, m = 260, 440
    h, a = np.meshgrid(np.linspace(0, PI, n), np.linspace(0, TAU, m, False), indexing='ij')
    d = np.stack([np.sin(h) * np.cos(a), -np.cos(h), np.sin(h) * np.sin(a)], -1)
    rng = np.random.default_rng(17)
    high = .10 * (cloud(d[..., 0] * 3 + 5, d[..., 1] * 3 + d[..., 2] * 2, 171) - .5)
    tone = cloud(d[..., 0] * 1.5 + 3, d[..., 1] * 1.5 + d[..., 2] * 1.3, 172)
    c = ramp(tone, (0, 0x6A6472), (.4, 0x9A94A2), (.6, 0xCFC9D2), (1, 0xF4F0F2))
    for k in range(70):
        q = rng.normal(size=3)
        q /= np.linalg.norm(q)
        size = .10 + .34 * rng.random() ** 3
        w = np.arccos(np.clip(d @ q, -1, 1)) / size
        high = high + size * (-.34 * smooth(1.0, .55, w) + .20 * np.exp(-((w - 1.05) / .16) ** 2))
        c = over(c, 0x5E5866, .55 * smooth(.95, .6, w))
        c = over(c, 0xFFFFFF, .5 * np.exp(-((w - 1.06) / .13) ** 2))
        if k < 3:
            ray = smooth(.5, .9, cloud(np.arctan2(d @ np.cross(q, (0, 1, .1)), d @ np.cross(np.cross(q, (0, 1, .1)), q)) * 5, 0 * w + k, 173))
            c = over(c, 0xFFFFFF, .5 * ray * smooth(3.6, 1.1, w) * (w > 1))
    paint(mesh("moon", (d * (2.36 + high)[..., None]).reshape(-1, 3), [g[::-1] for g in grid(n, m, wrap_c=True)], MOON, 60), np.clip(c, 0, 1).reshape(-1, 3))


# ---------------------------------------------------------------- stone with a golden band
VIOLET = dict(colors=((0, 0x240A5E), (.20, 0x4A1AB4), (.45, 0x8A3CF0), (.70, 0xBE78FF), (.88, 0xE2BCFF), (1, 0xFBEEFF)), deepest=0x1C0650, shine=(.52, .16, 1.), tip=(.80, .56, 1.), mat=AMETHYST)


def spike(long, r, seed, sides=6):
    """A crystal that starts at the origin and points up."""
    rng = np.random.default_rng(seed)
    pts = [(0, .25, 0), (.25 * rng.uniform(-1, 1), -long, .25 * rng.uniform(-1, 1))]
    for j in range(sides):
        # Straight up from corner to corner, so that every side is flat.
        a = TAU * j / sides + .15 + rng.uniform(-.13, .13)
        q = r * rng.uniform(.88, 1.04)
        pts += [(q * math.cos(a), -long * (y + rng.uniform(-.045, .045)), q * math.sin(a)) for y in (.17, .68)]
    return pts


def pointed(long, r, seed):
    points = [(x, -y, z) for x, y, z in spike(long, r, seed)]

    def build():
        # stone() measures downwards, so the crystal is made upside down and turned over.
        ob = stone("stone", points, seed, long, .055, -.4, 0, **VIOLET)
        over_(ob)

    def shape():
        # Turning it over also swapped front and back.
        hull([(x, y, -z) for x, y, z in spike(long, r, seed)], "face", AMETHYST)
    return build, shape


# The dark splinters that float around the void wings.
VOID = dict(colors=((0, 0x12042E), (.20, 0x2A0E66), (.45, 0x4E1FA8), (.70, 0x6A46E0), (.88, 0x9A78FF), (1, 0xDCC8FF)), deepest=0x0C0320, shine=(.40, .14, 1.), tip=(.62, .44, 1.), mat=AMETHYST)


def splinter_points():
    rng = np.random.default_rng(23)
    pts = [(.12, -4.12, 0), (-.05, 7.22, 0)]
    for j in range(6):
        # Straight up from corner to corner, so that every side is flat.
        a = TAU * j / 6 + .15 + rng.uniform(-.14, .14)
        q = 1.42 * rng.uniform(.90, 1.06)
        pts += [(q * math.cos(a), y + rng.uniform(-.6, .6), q * math.sin(a)) for y in (-1.8, 2.8)]
    return pts


def night_shard():
    stone("stone", splinter_points(), 23, 11.3, .05, -.4, -4.1, **VOID)


def over_(ob):
    """Turns a mesh upside down around the x axis."""
    me = ob.data
    v = np.empty(len(me.vertices) * 3, 'f')
    me.vertices.foreach_get("co", v)
    v = v.reshape(-1, 3) * (1, -1, -1)
    me.vertices.foreach_set("co", v.ravel())
    me.update()


def ball_points(r, seed):
    rng = np.random.default_rng(seed)
    pts = []
    for h, k, o in ((.30, 5, 0), (.80, 8, .2), (1.35, 9, .5), (1.80, 9, .1), (2.35, 8, .4), (2.85, 5, .2)):
        pts += [(r * math.sin(h) * math.cos(TAU * j / k + o), -r * math.cos(h), r * math.sin(h) * math.sin(TAU * j / k + o)) for j in range(k)]
    return [tuple(np.array(p) * rng.uniform(.97, 1.02)) for p in pts]


def pal_core():
    stone("core", ball_points(2.75, 5), 77, 5.5, .055, -.4, -2.75, **dict(VIOLET, shine=(.9, .5, 1.), tip=(1., .85, 1.)))


SIGNS = [[[(-.5, -.7, .11), (-.5, .7, .11)], [(-.5, -.6, .11), (.45, -.1, .11), (-.5, .3, .11)]],
         [[(0, -.75, .11), (0, .75, .11)], [(-.5, -.35, .11), (0, -.75, .11), (.5, -.35, .11)], [(-.35, .3, .11), (.35, .3, .11)]],
         [curl(0, 0, .62, 0, 1.4, .13)],
         [[(-.45, .7, .11), (0, -.7, .11), (.45, .7, .11)], [(-.28, .2, .11), (.28, .2, .11)]],
         [[(-.5, -.7, .11), (.5, .7, .11)], [(.5, -.7, .11), (-.5, .7, .11)]],
         [[(-.4, -.7, .11), (-.4, .7, .11), (.4, .7, .11)], [(.4, -.7, .11), (.4, .1, .11)]]]


def pal_band():
    r = 9.35
    n = 18
    lines, dots = [], []
    wide = TAU * r / n
    for k in range(6):
        lines += [[(wide * (k + .5) + x, y * .92, w) for x, y, w in line] for line in SIGNS[k]]
        dots += [(wide * k, 0, .17), (wide * k, -.55, .09), (wide * k, .55, .09)]
    runes = Tile(wide * 6, 2.2, lines, dots, .03)
    prof = [(-1.02, r - .38), (-1.02, r)] + [(y, r) for y in np.linspace(-1.0, 1.0, 74)] + [(1.02, r), (1.02, r - .38)]
    seg = 1900
    a = np.linspace(0, TAU, seg, False)
    y = np.array([q[0] for q in prof])
    d = runes(a[None] * r, y[:, None])
    d = np.where((np.array([q[1] for q in prof]) > r - .1)[:, None] & (np.abs(y) < 1.01)[:, None], d, 9)
    h = np.array([q[1] for q in prof])[:, None] - .17 * smooth(.05, -.05, d)
    pts = np.stack([h * np.cos(a), np.repeat(y[:, None], seg, 1), h * np.sin(a)], -1)
    ob = mesh("band", pts.reshape(-1, 3), grid(len(prof), seg, wrap_r=True, wrap_c=True), GOLD, 30)
    inlay(ob, SIGN, -d)
    ringed = np.linspace(0, TAU, 220, False)
    for s in (-1, 1):
        rope(f"rim {s}", np.stack([(r + .05) * np.cos(ringed), 0 * ringed + s * 1.16, (r + .05) * np.sin(ringed)], 1), .30, [GOLD, GOLD], True, .55, 8, up=(0, 1, 0))
    for k in range(3):
        b = TAU * k / 3 + .2
        w = np.array((math.cos(b), 0, math.sin(b)))
        s = np.array((-math.sin(b), 0, math.cos(b)))
        q = w * (r + .12)
        turned(f"seat {k}", q, [(-.2, 1.15), (.22, 1.15), (.34, 1.0), (.34, .86)], GOLD, 40, w)
        turned(f"gem {k}", q, [(0, .84), (.42, .80), (.68, .52), (.74, 0)], SIGN, 24, w)
        for j in range(4):
            c = TAU * (j + .5) / 4
            o = s * math.cos(c) + np.array((0, 1, 0)) * math.sin(c)
            tube(f"claw {k} {j}", [q + o * 1.02 + w * .2, q + o * .86 + w * .62, q + o * .58 + w * .80], (.16, .14, .06), GOLD, 8, up=(0, 1, .1))


def pal_band_shape():
    r = 9.35
    seg = 40
    a = np.linspace(0, TAU, seg, False)
    prof = [(-1.46, r - .32), (-1.46, r + .32), (-.98, r + .1), (.98, r + .1), (1.46, r + .32), (1.46, r - .32)]
    pts = np.stack([np.stack([h * np.cos(a), 0 * a + y, h * np.sin(a)], -1) for y, h in prof])
    mesh("band", pts.reshape(-1, 3), grid(6, seg, wrap_r=True, wrap_c=True), GOLD, 30)
    for k in range(3):
        b = TAU * k / 3 + .2
        w = np.array((math.cos(b), 0, math.sin(b)))
        turned(f"seat {k}", w * (r + .12), [(-.2, 1.18), (.34, 1.1), (.78, .5), (.80, 0)], GOLD, 9, w)


big, big_shape = pointed(12.6, 2.75, 5)
small, small_shape = pointed(7.9, 1.8, 9)
CUT = dict(voxel=0, sharp=13, crease=8, reach=.35, glows=True)
PIECES = [
    ("wisp", wisp, dict(shape=wisp_shape, voxel=0, quads=1000, sharp=9, reach=.6, glows=True)),
    ("wisp-hand", wisp_hand, dict(voxel=.22, quads=120, sharp=10, reach=.3, glows=True)),
    ("pal-eye", eye, dict(voxel=.12, quads=90, sharp=22, reach=.25, glows=True)),
    ("pal-mouth", mouth, dict(voxel=.09, quads=60, sharp=22, reach=.2)),
    ("ghost", ghost, dict(shape=ghost_shape, voxel=0, quads=1300, sharp=10, reach=.8, glows=True)),
    ("ghost-arm", ghost_arm, dict(voxel=.22, quads=120, sharp=10, reach=.4, glows=True)),
    ("ghost-lantern", lantern, dict(shape=lantern_shape, voxel=0, quads=300, sharp=13, reach=.9, crease=30, glows=True)),
    ("planet", planet, dict(shape=planet_shape, voxel=0, quads=420, sharp=11, reach=.3)),
    ("planet-ring", planet_ring, dict(shape=planet_ring_shape, voxel=0, quads=240, sharp=11, reach=.3, crease=30, glows=True)),
    ("planet-moon", planet_moon, dict(voxel=.24, quads=190, sharp=13, reach=.35)),
    ("pal-shard", big, dict(CUT, shape=big_shape, quads=70)),
    ("pal-splint", small, dict(CUT, shape=small_shape, quads=70)),
    ("night-shard", night_shard, dict(CUT, shape=lambda: hull(splinter_points(), "face", AMETHYST), quads=70)),
    ("pal-core", pal_core, dict(CUT, sharp=10, shape=lambda: hull(ball_points(2.75, 5), "face", AMETHYST), quads=90)),
    ("pal-band", pal_band, dict(shape=pal_band_shape, voxel=0, quads=460, sharp=11, reach=.7, crease=35, glows=True)),
]
