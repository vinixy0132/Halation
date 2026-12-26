"""The ice wings: blades cut like gems, and the crystals in a silver ring that sit on the joint. A blade starts at the
origin and points along y."""
import math
import bmesh, bpy
import numpy as np
from kit import *
from trim import *

scene = open_scene("Halation - Ice")
ICE = painted("Clear ice", metal=.12, rough=.05, gloss=.95, wear=.3, dye=1, shade=.34, corner=.8, deep=.72, glows=True)
FROST = painted("Frost", rough=.7, gloss=.25, wear=.4, dye=1, shade=.6, corner=.7, deep=.6)
SILVER = material("Frosted silver", 0xB4C6DA, 0x3E5470, metal=.92, rough=.2, gloss=.7, wear=.6, grain=.15, corner=.6)


def hull(points, name=None, mat=None):
    """The planes around some points, or their skin as a mesh."""
    bm = bmesh.new()
    for p in points:
        bm.verts.new((p[0], p[2], -p[1]))
    r = bmesh.ops.convex_hull(bm, input=bm.verts)
    bmesh.ops.delete(bm, geom=[v for v in r["geom_interior"] + r["geom_unused"] if isinstance(v, bmesh.types.BMVert)], context='VERTS')
    bmesh.ops.dissolve_limit(bm, angle_limit=.02, verts=bm.verts, edges=bm.edges)
    bm.normal_update()
    if name:
        bm.verts.index_update()
        pts, faces = [(v.co.x, -v.co.z, v.co.y) for v in bm.verts], [[v.index for v in f.verts] for f in bm.faces]
        bm.free()
        return mesh(name, pts, faces, mat, 5)
    out = [(np.array((f.normal.x, -f.normal.z, f.normal.y)), f.normal.dot(f.verts[0].co)) for f in bm.faces]
    bm.free()
    return out


def far(planes, x, y, z):
    """For each place how far out it lies, on which face it is, and how close the next face is."""
    d = np.stack([n[0] * x + n[1] * y + n[2] * z - k for n, k in planes], -1)
    order = np.argpartition(-d, 1, axis=-1)[..., :2]
    two = np.take_along_axis(d, order, -1)
    first = np.argmax(d, -1)
    # Faces that are nearly parallel part slowly, so the angle between them says how far away the edge really is.
    n = np.array([n for n, _ in planes])
    return two.max(-1), first, (two.max(-1) - two.min(-1)) / np.maximum(.05, np.linalg.norm(n[order[..., 0]] - n[order[..., 1]], axis=-1))


def blade_points(long, half, thick, lean, seed, belly=.36, base=1.0):
    rng = np.random.default_rng(seed)
    out = [(lean, long, 0)]
    for y, w, sides, turn in ((.10, .52 * base, 5, .2), (belly, 1.0, 6, .05), (belly + .26, .74, 6, .55)):
        for k in range(sides):
            a = TAU * k / sides + turn + rng.uniform(-.16, .16)
            q = rng.uniform(.90, 1.06)
            out.append((lean * (y / 1.0) ** 2 + half * w * q * math.cos(a), long * (y + rng.uniform(-.035, .035)), thick * w * rng.uniform(.88, 1.05) * math.sin(a)))
    return out + [(0, -.6, 0)]


BLUE = ((0, 0x06307C), (.20, 0x0A55BE), (.45, 0x148CEC), (.70, 0x3CBEFF), (.88, 0x8CE2FF), (1, 0xD8F8FF))


def stone(name, points, seed, long, step, frost=.15, low=0.0, colors=BLUE, deepest=0x04246E, shine=(.05, .46, 1.), tip=(.40, .80, 1.), mat=None):
    """Clear ice. What is behind shines through: the edges of the far side, clouds, bubbles and a few old cracks."""
    planes = hull(points)
    p = np.array(points)
    ob = volume(name, lambda x, y, z: far(planes, x, y, z)[0], p.min(0) - .5, p.max(0) + .5, step, mat or ICE, 20)
    x, y, z = spots(ob)
    x, y, z = x.astype(float), y.astype(float), z.astype(float)
    rng = np.random.default_rng(seed)
    _, face, edge = far(planes, x, y, z)
    mid = p.mean(0)
    # Seen through the front, the far side looks closer and shifted.
    fx, fy, fz = mid[0] + (x - mid[0]) * 1.28 + .18 * z, mid[1] + (y - mid[1]) * 1.05 + .5 * z, -z * 1.0
    _, back, inner = far(planes, fx, fy, fz)
    t = np.clip((y - low) / long, 0, 1)
    tone = rng.uniform(0, 1, len(planes))[face]
    deep = rng.uniform(0, 1, len(planes))[back]
    c = ramp(t + .30 * (tone - .5) + .26 * (deep - .5), *colors)
    c = over(c, deepest, .46 * smooth(.60, .95, deep) * smooth(1.1, .5, t))
    c = over(c, colors[-1][1], .34 * smooth(.40, .05, tone))
    c = over(c, colors[-1][1], .22 * smooth(.35, .05, deep))
    c = over(c, 0xE6FAFF, .60 * smooth(.16, .05, inner))
    c = over(c, colors[1][1], .30 * smooth(.55, .20, inner) * smooth(.16, .22, inner))
    # Clouds hang in the ice in sheets, and a row of bubbles rises through it.
    veil = smooth(.52, .78, cloud(x * .55 + y * .10 + 3, y * .16 + z * .5, seed)) * smooth(.95, .5, t)
    c = over(c, colors[-1][1], .34 * veil)
    for k in range(3):
        n = rng.normal(size=3) * (1, .55, 1)
        n /= np.linalg.norm(n)
        at = (x * n[0] + y * n[1] + z * n[2]) - n.dot(mid + rng.normal(size=3) * (.5, long * .16, .3)) + .35 * (cloud(y * .8, x * .8 + z, seed + k) - .5)
        one = smooth(.10, .02, np.abs(at)) * smooth(.40, .62, cloud(x * .7 + z, y * .4, seed + 11 + k))
        c = over(c, 0xFFFFFF, .75 * one)
        c = over(c, colors[-1][1], .22 * smooth(0, .12, at) * smooth(1.2, .1, at))
    drop, who = cells(x * 1.6, y * .9, z * 1.6, seed + 5)
    c = over(c, 0xFFFFFF, .65 * smooth(.72, .88, drop) * (who > .70) * smooth(.75, .2, t))
    c = over(c, 0xFFFFFF, .95 * smooth(.15, .05, edge))
    # Frost creeps up from the root.
    rime = smooth(frost + .10, frost - .10, t + .22 * (cloud(x * .9 + z, y * .5, seed + 7) - .5))
    grain, _ = cells(x * 2.4, y * 2.0, z * 2.4, seed + 8)
    c = over(c, 0xA9D3F0, .8 * rime * (.35 + .65 * smooth(.05, .35, grain)))
    relief(ob, .10 * rime * smooth(.0, .4, grain))
    line = np.maximum(smooth(.20, .05, edge), .6 * smooth(.18, .05, inner))
    light = np.array(shine) * (.10 + .30 * smooth(.7, .1, deep) * smooth(.05, .5, t) + .42 * line * smooth(.1, .4, t))[:, None] * (1 - rime)[:, None]
    light = light + np.array(tip) * (.34 * smooth(.72, 1, t))[:, None]
    return paint(ob, c, light)


def splinters(seed, n, out, high, big):
    """Little crystals that grew at the root: where they start, where they point and how thick they are."""
    rng = np.random.default_rng(seed)
    parts = []
    for k in range(n):
        a = TAU * (k + rng.uniform(-.25, .25)) / n + .5
        r = big * rng.uniform(.75, 1.2)
        h = high * rng.uniform(.6, 1.15)
        way = np.array((math.cos(a) * rng.uniform(.28, .55), 1, math.sin(a) * .34))
        way /= np.linalg.norm(way)
        root = np.array((math.cos(a) * out, rng.uniform(.2, 1.6), math.sin(a) * out * .42))
        side = np.cross(way, (0, 0, 1.))
        side /= np.linalg.norm(side)
        up = np.cross(way, side)
        pts = [root - way * .5, root + way * h]
        for y, w in ((.16, .9), (.55, 1.0)):
            for j in range(5):
                b = TAU * j / 5 + k + y
                pts.append(root + way * h * (y + rng.uniform(-.05, .05)) + (side * math.cos(b) + up * math.sin(b)) * r * w * rng.uniform(.88, 1.08))
        parts.append((pts, h, root[1]))
    return parts


def blade(long, half, thick, lean, seed, small, **more):
    points = blade_points(long, half, thick, lean, seed, **more)
    side = splinters(seed + 40, *small)

    def build():
        stone("blade", points, seed, long, .09)
        for i, (pts, h, low) in enumerate(side):
            stone(f"splinter {i}", pts, seed + 60 + i, h, .07, .04, low)

    def shape():
        hull(points, "face", ICE)
        for i, (pts, _, _) in enumerate(side):
            hull(pts, f"face {i}", ICE)
    return build, shape


KINDS = [blade(38.4, 4.3, 1.75, -1.6, 3, (5, 2.5, 8.6, 1.05)), blade(33.4, 4.5, 1.8, 1.3, 14, (5, 2.6, 7.6, 1.05)),
         blade(27.4, 4.2, 1.7, -1.0, 25, (4, 2.4, 6.6, 1.0)), blade(15.2, 3.6, 1.45, .6, 36, (3, 1.9, 5.0, .85), base=1.3)]


RING = np.stack([2.9 * np.cos(np.linspace(0, TAU, 60, False)), 0 * np.arange(60) + 1.6, 2.6 * np.sin(np.linspace(0, TAU, 60, False))], 1)


def cluster():
    """Crystals that grew upwards out of the wing's joint: where each starts, where it points, how long and thick it is."""
    rng = np.random.default_rng(12)
    parts = []
    for k, (a, out, tilt, h, r) in enumerate(((0, 0, 0, 10.4, 1.75), (.5, 1.5, .42, 7.2, 1.15), (1.75, 1.5, .50, 5.6, 1.0), (2.9, 1.6, .46, 7.6, 1.2), (4.1, 1.5, .55, 5.2, .95), (5.3, 1.5, .44, 6.4, 1.1))):
        way = np.array((math.cos(a) * tilt, -1, math.sin(a) * tilt))
        way /= np.linalg.norm(way)
        root = np.array((math.cos(a) * out, 2.6, math.sin(a) * out))
        side = np.cross(way, (.3, 0, 1.))
        side /= np.linalg.norm(side)
        up = np.cross(way, side)
        pts = [root - way * .4, root + way * h]
        for y, w in ((.12, .85), (.62, 1.0)):
            for j in range(6):
                b = TAU * j / 6 + k + y * .5
                pts.append(root + way * h * (y + rng.uniform(-.05, .05)) + (side * math.cos(b) + up * math.sin(b)) * r * w * rng.uniform(.9, 1.06))
        parts.append((pts, h))
    # One hangs below the ring.
    pts = [(0, 1.2, 0), (0, 8.0, 0)] + [(1.9 * w * math.cos(b), y, 1.8 * w * math.sin(b)) for y, w, o in ((2.2, 1, 0), (4.2, .8, .5)) for b in TAU * (np.arange(6) + o) / 6]
    return parts + [(pts, 7)]


def core():
    for i, (pts, h) in enumerate(cluster()):
        # Upside down the frost would sit at the tips, so these are measured from the ring.
        stone(f"stone {i}", pts, 71 + i, h, .06, -.4, min(q[1] for q in pts))
    rope("rim", RING, .62, [SILVER, SILVER], True, .55, 8)
    tube("seat", RING * (1.0, 1.0, 1), .50, SILVER, 12, True)
    for k in range(6):
        t = TAU * (k + .5) / 6
        p = curve([(2.9 * math.cos(t), 2.0, 2.6 * math.sin(t), .42), (3.0 * math.cos(t), .4, 2.7 * math.sin(t), .36), (2.45 * math.cos(t), -1.1, 2.2 * math.sin(t), .12)], 14)
        tube(f"claw {k}", p[:, :3], p[:, 3], SILVER, 8)


def core_shape():
    for i, (pts, _) in enumerate(cluster()):
        hull(pts, f"face {i}", ICE)
    tube("rim", RING[::5], .86, SILVER, 6, True)
    for k in range(6):
        t = TAU * (k + .5) / 6
        p = curve([(2.9 * math.cos(t), 2.0, 2.6 * math.sin(t), .5), (3.0 * math.cos(t), .4, 2.7 * math.sin(t), .42), (2.45 * math.cos(t), -1.1, 2.2 * math.sin(t), .10)], 3)
        tube(f"claw {k}", p[:, :3], p[:, 3], SILVER, 4)


CUT = dict(voxel=0, sharp=8.5, crease=8, reach=.35, glows=True)
PIECES = [(f"ice-{'abcd'[i]}", build, dict(CUT, shape=shape, quads=q)) for i, ((build, shape), q) in enumerate(zip(KINDS, (230, 230, 200, 160)))] + [
    ("ice-core", core, dict(CUT, shape=core_shape, quads=420, sharp=11, crease=30))]
