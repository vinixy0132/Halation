"""The furry tails: fox, cat and kitsune. They lie straight, z runs along them and y points to the lower side. The game bends them."""
import math
import numpy as np
import bpy
from kit import *

scene = open_scene("Halation - Tails")
FUR = painted("Fur", gloss=.05, wear=.22, dye=1, shade=.36, corner=.9, deep=.66)
PURE = painted("Fur, own colour", gloss=.05, wear=.22, dye=0, shade=.32, corner=.9, deep=.78)
SPIRIT = painted("Spirit fur", gloss=.05, wear=.2, dye=1, shade=.32, corner=.9, deep=.76, glows=True)
SPIRIT2 = painted("Spirit fur, own colour", gloss=.05, wear=.2, dye=0, shade=.32, corner=.9, deep=.76, glows=True)


def tail(long, radius, stand, columns, ring, tufts, size, wide, look, coats, seed, glows=False):
    """look(t, down, tone, along the hair) gives colours, light, and which tufts keep their own colour."""
    n = len(radius)

    def r_at(z):
        t = np.clip(z / long, 0, 1) * (n - 1)
        return np.interp(t, np.linspace(0, n - 1, 200), curve([[v] for v in radius], 200)[:, 0])

    def locks(x, y, z):
        # Big pointed locks in rings, each a little apart from the body at its end.
        turn = (np.arctan2(y, x) / TAU + .5) * columns
        c = np.floor(turn).astype(int) % columns
        f = (z / ring + (c & 1) * .5 + .35 * np.sin(c * 12.9 + seed) ** 2) % 1
        across = np.abs(turn - np.floor(turn) - .5) * 2
        return np.maximum(0, f * smooth(1, .84, f) * (1 - (across / (1.05 - .75 * f)) ** 2))

    def form(x, y, z):
        r = r_at(z)
        d = np.hypot(x, y) - r - .30 - stand * .75 * locks(x, y, z) * np.minimum(1, r / 2.4)
        return np.maximum(d * .7, np.maximum(-z - .5, z - long - .1))

    def shape():
        w = max(radius) + stand + .8
        volume("outline", form, (-w, -w, -1), (w, w, long + .6), .26, coats[0])

    def build():
        w = max(radius) + 1
        core = volume("core", lambda x, y, z: np.maximum(np.hypot(x, y) - r_at(z) + .35, np.maximum(-z - .4, z - long + .8)), (-w, -w, -1), (w, w, long + .4), .3, coats[0])
        v = np.empty(len(core.data.vertices) * 3, 'f')
        core.data.vertices.foreach_get("co", v)
        v = v.reshape(-1, 3)
        q = np.hypot(v[:, 0], v[:, 2]) + 1e-6
        c, g, _ = look(v[:, 1] / long, -v[:, 2] / q, np.full(len(v), .4), np.zeros(len(v)))
        paint(core, c * .92, g)
        p, out = surface(core, tufts, seed)
        rng = np.random.default_rng(seed)
        t = p[:, 2] / long
        keep = t < .985
        p, out, t = p[keep], out[keep], t[keep]
        a = np.arctan2(p[:, 1], p[:, 0])
        # Neighbours lean the same way, which makes the locks.
        sway = .36 * np.sin(a * 3 + p[:, 2] * .55 + seed) + .2 * np.sin(a * 5 - p[:, 2] * .9)
        lie = np.column_stack([-np.sin(a) * sway, np.cos(a) * sway, np.ones(len(p))])
        lie /= np.linalg.norm(lie, axis=1, keepdims=True)
        thin = np.clip(r_at(p[:, 2]) / max(radius), .30, 1)
        tone, down = rng.random(len(p)), p[:, 1] / (np.hypot(p[:, 0], p[:, 1]) + 1e-6)
        rows, seg = 6, 5
        own = look(t, down, tone, np.full(len(p), .5))[2]
        for k, mat in enumerate(coats):
            w = own if k else ~own
            if not w.any():
                continue
            # No hair reaches past the end of the tail.
            size_ = np.minimum(size * thin[w], (long + .3 - p[w, 2]) * .95 + .25)
            ob = fur(f"coat {k}", p[w], out[w], lie[w], size_, wide * thin[w], mat, seed + k, .10, stand * .42, rows, seg)
            m = int(w.sum())
            h = np.broadcast_to(np.linspace(0, 1, rows)[None], (m, rows))
            c, g, _ = look((t[w][:, None] + h * size * .75 / long), down[w][:, None] * np.ones((1, rows)), tone[w][:, None] * np.ones((1, rows)), h)
            paint(ob, np.repeat(c[:, :, None], seg, 2), None if g is None else np.repeat(g[:, :, None], seg, 2))
    return build, shape


def fox(t, down, tone, h):
    c = ramp(.62 * h + .42 * tone, (0, 0xA8440E), (.35, 0xDC6A1E), (.7, 0xF59038), (1, 0xFFC27A))
    c = over(c, 0x5A2210, .62 * smooth(.40, .95, -down + .25 * (tone - .5)) * smooth(.62, .35, t))
    c = over(c, 0xFFE9CC, .62 * smooth(.30, .95, down + .25 * (tone - .5)))
    c = over(c, 0x6E2C14, .45 * smooth(.60, .66, t) * smooth(.74, .68, t))
    white = t + .07 * (tone - .5) + .02 * h > .685
    c = np.where(np.asarray(white)[..., None], ramp(.6 * h + .4 * tone, (0, 0xDCCBC0), (.4, 0xF6ECE4), (1, 0xFFFFFF)), c)
    return c, None, np.asarray(white)


def cat(t, down, tone, h):
    c = ramp(.55 * h + .45 * tone, (0, 0x8E705A), (.4, 0xC4A78C), (1, 0xF4E2CC))
    c = over(c, 0xFFF4E4, .35 * smooth(.3, .95, down))
    z = t * 42 + 1.0 * (tone - .5)
    band = np.maximum(smooth(.10, .35, np.sin(z * TAU / 7)), smooth(36, 37.2, z))
    c = over(c, ramp(.5 * h + .5 * tone, (0, 0x2E1A14), (1, 0x74503C)), .93 * band)
    return c, None, np.zeros(np.shape(c)[:-1], bool)


def kitsune(t, down, tone, h):
    c = ramp(.55 * h + .45 * tone, (0, 0xC9BCD2), (.4, 0xF3EDF5), (1, 0xFFFFFF))
    red = np.abs(t * 34 + .7 * (tone - .5) - 15.8 - 1.5 * (8 * down ** 4 - 8 * down ** 2 + 1)) < 1.0
    c = np.where(np.asarray(red)[..., None], ramp(.5 * h + .5 * tone, (0, 0x9E1626), (1, 0xF25058)), c)
    tip = smooth(.60, .84, t + .08 * (tone - .5))
    blue = ramp(.6 * h + .4 * tone, (0, 0x2F86EA), (.5, 0x5CB8FF), (1, 0xD6F2FF))
    c = over(c, blue, .92 * tip)
    return c, blue * (.42 * tip * smooth(.1, .8, h))[..., None], np.asarray(red)


f_build, f_shape = tail(40, [1.7, 2.3, 3.3, 4.4, 5.1, 5.2, 4.6, 3.5, 2.1, .3], 1.7, 9, 7.5, 5200, 5.2, .62, fox, (FUR, PURE), 5)
c_build, c_shape = tail(42, [2, 2.05, 1.9, 1.8, 1.75, 1.75, 1.8, 1.85, 1.75, .8], .62, 7, 4.6, 4200, 2.2, .30, cat, (FUR,), 6)
k_build, k_shape = tail(34, [1, 1.25, 1.65, 2.25, 3.05, 3.5, 3.4, 2.4, .3], .7, 8, 6.4, 3600, 4.0, .46, kitsune, (SPIRIT, SPIRIT2), 7)
PIECES = [
    ("tail-fox", f_build, dict(shape=f_shape, voxel=0, quads=1050, longest=3, sharp=6.2, reach=1.3)),
    ("tail-cat", c_build, dict(shape=c_shape, voxel=0, quads=700, longest=2.6, sharp=6.6, reach=.7)),
    ("tail-kitsune", k_build, dict(shape=k_shape, voxel=0, quads=480, longest=3.4, sharp=5.8, reach=1.1, glows=True)),
]
