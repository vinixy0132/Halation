"""Ornament for the models: patterns that are drawn once as a tile and then laid over a shape as relief, as another
material or as paint. Everything is in the game's own measure, as in kit.py."""
import math
import bpy
import numpy as np
from kit import *


def spots(ob):
    """The points of a mesh, in the game's measure."""
    v = np.empty(len(ob.data.vertices) * 3, 'f')
    ob.data.vertices.foreach_get("co", v)
    v = v.reshape(-1, 3)
    return v[:, 0], -v[:, 2], v[:, 1]


def facing(ob):
    """The direction of the surface at every point, in the game's measure."""
    n = np.empty(len(ob.data.vertices) * 3, 'f')
    ob.data.vertex_normals.foreach_get("vector", n)
    n = n.reshape(-1, 3)
    return n[:, 0], -n[:, 2], n[:, 1]


def relief(ob, high):
    """Raises the surface at every point, or lowers it."""
    me = ob.data
    v = np.empty(len(me.vertices) * 3, 'f')
    me.vertices.foreach_get("co", v)
    n = np.empty(len(me.vertices) * 3, 'f')
    me.vertex_normals.foreach_get("vector", n)
    me.vertices.foreach_set("co", (v.reshape(-1, 3) + n.reshape(-1, 3) * np.asarray(high, 'f').reshape(-1, 1)).ravel())
    me.update()
    return ob


def inlay(ob, mat, on):
    """Gives the faces another material where on is above zero at their corners."""
    me = ob.data
    me.materials.append(mat)
    slot = len(me.materials) - 1
    start = np.empty(len(me.polygons), int)
    count = np.empty(len(me.polygons), int)
    me.polygons.foreach_get("loop_start", start)
    me.polygons.foreach_get("loop_total", count)
    corner = np.empty(len(me.loops), int)
    me.loops.foreach_get("vertex_index", corner)
    level = np.add.reduceat(np.asarray(on, float).ravel()[corner], start) / count
    old = np.empty(len(me.polygons), int)
    me.polygons.foreach_get("material_index", old)
    me.polygons.foreach_set("material_index", np.where(level > 0, slot, old))
    me.update()
    return ob


class Tile:
    """Distance to the lines of a pattern, below zero on a line. It repeats every wide units along s; t runs from
    -high / 2 to high / 2."""

    def __init__(self, wide, high, lines, dots=(), step=.03):
        self.wide, self.high = wide, high
        self.nx, self.ny = max(8, round(wide / step)), max(8, round(high / step)) + 1
        self.dx, self.dy = wide / self.nx, high / (self.ny - 1)
        x, y = np.meshgrid(np.arange(self.nx) * self.dx, np.linspace(-high / 2, high / 2, self.ny))
        d = np.full(x.shape, 9.)
        for shift in (-wide, 0, wide):
            for line in lines:
                d = np.minimum(d, stroke(x - shift, y, line))
            for a, b, r in dots:
                d = np.minimum(d, np.hypot(x - shift - a, y - b) - r)
        self.d = d

    def __call__(self, s, t):
        s, t = np.broadcast_arrays(np.asarray(s, float), np.asarray(t, float))
        a = s / self.dx % self.nx
        b = np.clip((t + self.high / 2) / self.dy, 0, self.ny - 1.001)
        i, j = a.astype(int) % self.nx, b.astype(int)
        f, g = a - a.astype(int), b - j
        k = (i + 1) % self.nx
        d = self.d
        out = (d[j, i] * (1 - f) + d[j, k] * f) * (1 - g) + (d[j + 1, i] * (1 - f) + d[j + 1, k] * f) * g
        return np.where(np.abs(t) > self.high / 2, 9., out)


def curl(x, y, r, start, turns, thick, n=22):
    """A line that rolls up around x, y."""
    t = np.linspace(0, 1, n)
    a = start + turns * TAU * t
    q = r * (1 - t) ** .85 + .02
    return [(x + q[i] * math.cos(a[i]), y + q[i] * math.sin(a[i]), thick * (1.1 - .55 * t[i])) for i in range(n)]


def vine(wide, high, thick=.12, step=.03):
    """A stem that swings from side to side, with a curl in every bend and leaves on its other side."""
    sway = .20 * high
    lines = [[(wide * k / 16, sway * math.sin(TAU * k / 16), thick) for k in range(17)]]
    dots = []
    for k, way in ((0, 1), (1, -1)):
        x = wide * (.25 + .5 * k)
        r = min(.27 * high, wide * .17)
        y = way * (sway - r * 1.02)
        lines.append(curl(x, y, r, way * PI / 2, -way * 1.45, thick))
        dots.append((x, y, thick * 1.7))
        for s, far in ((-1, .15), (1, .15)):
            a = (x + s * wide * far, way * sway * .80)
            b = (a[0] + s * wide * .055, way * high * .36)
            m = ((a[0] + b[0]) / 2 - s * wide * .02, (a[1] + b[1]) / 2)
            lines.append([(*a, thick * .4), (*m, thick * 1.5), (*b, thick * .2)])
        lines.append([(x, way * sway, thick * .5), (x + wide * .012, way * high * .36, thick * 1.7), (x, way * high * .46, thick * .2)])
    return Tile(wide, high, lines, dots, step)


def damask(wide, high, thick=.14, step=.04):
    """A flower in a pointed frame, the same on its left and right."""
    m = wide / 2
    lines, dots = [], []
    for s in (-1, 1):
        def at(*q):
            return [(m + s * a * wide, b * high, c * thick) for a, b, c in q]
        lines.append(at((0, -.50, .8), (.12, -.40, 1.2), (.30, -.22, 1.5), (.42, 0, 1.6), (.30, .22, 1.5), (.12, .40, 1.2), (0, .50, .8)))
        lines.append(at((0, -.30, .5), (.07, -.20, 2.2), (.05, -.08, 1.6), (0, -.02, .5)))
        lines.append(at((.02, .02, .6), (.14, -.06, 1.6), (.22, -.14, 1.2), (.17, -.20, .8), (.12, -.15, .5)))
        lines.append(at((.02, .08, .6), (.15, .05, 1.8), (.27, .02, 1.2), (.27, -.06, .7), (.21, -.06, .4)))
        lines.append(at((.01, .14, .6), (.12, .16, 1.7), (.20, .13, 1.1), (.18, .08, .4)))
        lines.append(at((0, .20, .6), (.05, .27, 1.8), (0, .34, .4)))
        for a, b in ((.36, -.32), (.36, .32), (.47, -.44), (.47, .44)):
            dots.append((m + s * a * wide, b * high, thick * 1.5))
    dots += [(m, -.38 * high, thick * 1.7), (m, .06 * high, thick * 2.2), (m, .41 * high, thick * 1.5)]
    return Tile(wide, high, lines, dots, step)


def waves(s, t, size):
    """The old Japanese pattern of overlapping waves: 0 to 1, high on its lines. size: how wide one wave is."""
    s, t = np.broadcast_arrays(np.asarray(s, float) / size, np.asarray(t, float) / size)
    out = np.zeros(s.shape)
    done = np.zeros(s.shape, bool)
    row = np.floor(t * 4)
    # The lowest wave that covers a place lies on top of the others.
    for k in (2, 1, 0):
        r = row + k
        x = (s + .5 * (r % 2)) % 1 - .5
        d = np.hypot(x, t - (r + 1) / 4) * 2
        here = (d < 1) & ~done
        line = np.maximum.reduce([smooth(.085, .03, np.abs(d - q)) for q in (.94, .68, .42)] + [smooth(.20, .12, d)])
        out = np.where(here, line, out)
        done |= here
    return out


def ribs(s, size):
    """Fine ribs as in silk ribbon, 0 to 1."""
    return .5 + .5 * np.cos(np.asarray(s, float) * TAU / size)


def woven(s, t, size, seed=91):
    """Threads over and under each other. Gives the height from 0 to 1 and how light every single thread is."""
    a, b = np.asarray(s, float) / size, np.asarray(t, float) / size
    i, j = np.floor(a), np.floor(b)
    over_ = (i + j) % 2 < 1
    f, g = np.abs(a - i - .5) * 2, np.abs(b - j - .5) * 2
    high = np.where(over_, (1 - f ** 2) * (1 - .35 * g ** 2), (1 - g ** 2) * (1 - .35 * f ** 2))
    tone = np.where(over_, cloud(i * 3.7 + .5, b * .13 + .5, seed, 1), cloud(a * .13 + .5, j * 3.7 + .5, seed + 1, 1))
    return high, tone


def stitches(name, line, r, mat, every, fill=.62, sink=.0, out=None):
    """A row of stitches along a closed or open line. every: how far they are apart. out: the direction away from the cloth."""
    p = np.asarray(line, float)
    along = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    n = max(2, int(along[-1] / every))
    q = (np.arange(n)[:, None] + np.linspace(0, fill, 5)[None]) * along[-1] / n
    pts = np.stack([np.interp(q, along, p[:, k]) for k in range(3)], -1)
    if out is not None:
        o = np.asarray(out, float)
        o = np.stack([np.interp(q, along, o[:, k]) for k in range(3)], -1) if o.ndim == 2 else o
        pts = pts + o * (np.array([-.6, .35, .55, .35, -.6]) * r - sink)[None, :, None]
    t = np.gradient(pts, axis=1)
    t /= np.maximum(1e-9, np.linalg.norm(t, axis=2, keepdims=True))
    s = np.cross(t, (.03, 1, .02))
    s /= np.maximum(1e-6, np.linalg.norm(s, axis=2, keepdims=True))
    b = np.cross(t, s)
    a = TAU * np.arange(6) / 6
    k = r * np.array([.45, .95, 1, .95, .45])
    pts = pts[:, :, None] + k[None, :, None, None] * (np.cos(a)[:, None] * s[:, :, None] + np.sin(a)[:, None] * b[:, :, None])
    one = np.array(grid(5, 6, wrap_c=True, caps=False))
    faces = (one[None] + (np.arange(n) * 30)[:, None, None]).reshape(-1, 4)
    return mesh(name, pts.reshape(-1, 3), faces.tolist(), mat, 180)


def brooch(at, turn, down, wide, high, metal, stone, name="brooch"):
    """An oval stone in a setting of pearls and claws. It looks towards -z before it is turned."""
    a = np.linspace(0, TAU, 80, False)
    parts = [ball(name + " stone", (0, 0, -.30), (wide * .74, high * .74, .62), stone, 16, 28)]
    parts.append(volume(name + " plate", lambda x, y, z: np.maximum(np.hypot(x / wide, y / high) - 1 - .07 * np.abs(np.cos(8 * np.arctan2(y / high, x / wide))), np.abs(z - .05) - .20) * min(wide, high),
                        (-wide * 1.3, -high * 1.3, -.5), (wide * 1.3, high * 1.3, .5), .07, metal))
    parts.append(rope(name + " rim", np.stack([np.cos(a) * wide * .80, np.sin(a) * high * .80, 0 * a - .22], 1), .16, [metal, metal], True, .9, 6))
    pearls = ball(name + " pearl", (0, 0, 0), .15, metal, 7, 10)
    where_ = []
    for k in range(16):
        q = TAU * (k + .5) / 16
        where_.append(np.column_stack([np.eye(3), (math.cos(q) * wide * 1.0, math.sin(q) * high * 1.0, -.20)]))
    parts.append(copies(pearls, where_))
    for k in range(4):
        q = TAU * (k + .5) / 4
        c, s = math.cos(q), math.sin(q)
        parts.append(tube(f"{name} claw {k}", [(c * wide * .86, s * high * .86, -.1), (c * wide * .74, s * high * .74, -.62), (c * wide * .52, s * high * .52, -.80)], [.17, .13, .08], metal, 8))
    flat = []
    for p in parts:
        flat += p if isinstance(p, list) else [p]
    m = place(at, turn, down)
    flip = np.array([[1, 0, 0], [0, 0, 1], [0, -1, 0]], float)
    from mathutils import Matrix
    r, move = flip @ m[:, :3] @ flip.T, flip @ m[:, 3]
    whole = Matrix([[*r[k], move[k]] for k in range(3)] + [[0, 0, 0, 1]])
    for p in flat:
        p.matrix_world = whole @ p.matrix_world
    return flat


def inset(poly, by):
    """The outline moved inwards on all sides by the same distance."""
    p = np.asarray(poly, float)
    a, b = p - np.roll(p, 1, 0), np.roll(p, -1, 0) - p
    a, b = a / np.linalg.norm(a, axis=1, keepdims=True), b / np.linalg.norm(b, axis=1, keepdims=True)
    turn = np.sign(np.sum(p[:, 0] * np.roll(p[:, 1], -1) - np.roll(p[:, 0], -1) * p[:, 1]))
    na, nb = turn * np.column_stack([-a[:, 1], a[:, 0]]), turn * np.column_stack([-b[:, 1], b[:, 0]])
    m = na + nb
    m /= np.maximum(.35, np.sum(m * na, 1))[:, None]
    return p + m * by


def panel(name, poly, low, high, mat, bevel=.16):
    """A flat plate with bevelled edges on its upper side. low and high: from where to where it reaches along z."""
    p = np.asarray(poly, float)
    s = 1 if high > low else -1
    rows = [(0, low), (0, high - s * bevel), (bevel * .45, high - s * bevel * .4), (bevel, high)]
    pts = np.concatenate([np.column_stack([inset(p, i), np.full(len(p), z)]) for i, z in rows])
    return mesh(name, pts, grid(len(rows), len(p), wrap_c=True, caps=True), mat, 20)


def box(x0, y0, x1, y1, cut=0):
    if not cut:
        return [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
    return [(x0 + cut, y0), (x1 - cut, y0), (x1, y0 + cut), (x1, y1 - cut), (x1 - cut, y1), (x0 + cut, y1), (x0, y1 - cut), (x0, y0 + cut)]


def turned(name, at, prof, mat, seg=48, axis=(0, 0, 1), bump=None, angle=30):
    """prof: how far along the axis, and the radius there. bump(angle) raises it."""
    n = np.asarray(axis, float) / np.linalg.norm(axis)
    u = np.cross(n, (0, 1, .01) if abs(n[1]) < .9 else (1, 0, 0))
    u /= np.linalg.norm(u)
    v = np.cross(n, u)
    a = np.linspace(0, TAU, seg, False)
    h = bump(a) if bump else 0 * a
    pts = [np.asarray(at) + n * z + (r + h * (r > .1))[:, None] * (np.cos(a)[:, None] * u + np.sin(a)[:, None] * v) for z, r in prof]
    return mesh(name, np.concatenate(pts), grid(len(prof), seg, wrap_c=True, caps=True), mat, angle)
