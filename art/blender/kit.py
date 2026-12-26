"""What the models are made with. Everything is in the game's own measure: 1 unit is 1/32 block, x to the player's left,
y down, z to the back. Blender shows it upright."""
import bmesh, bpy, math
import numpy as np

PI, TAU = math.pi, math.tau


def open_scene(name):
    s = bpy.data.scenes.get(name) or bpy.data.scenes.new(name)
    bpy.context.window.scene = s
    for o in list(s.collection.all_objects):
        bpy.data.objects.remove(o, do_unlink=True)
    return s


def mesh(name, pts, faces, mat, angle=35):
    p = np.asarray(pts, float)
    me = bpy.data.meshes.new(name)
    me.from_pydata(np.stack([p[:, 0], p[:, 2], -p[:, 1]], 1).tolist(), [], faces)
    me.materials.append(mat)
    b = bmesh.new()
    b.from_mesh(me)
    bmesh.ops.recalc_face_normals(b, faces=b.faces)
    b.to_mesh(me)
    b.free()
    me.shade_smooth()
    me.set_sharp_from_angle(angle=math.radians(angle))
    ob = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(ob)
    return ob


def copies(ob, places):
    """The same thing at other places. places: 3x4 matrices in the game's measure."""
    flip = np.array([[1, 0, 0], [0, 0, 1], [0, -1, 0]], float)
    from mathutils import Matrix
    out = []
    for i, m in enumerate(places):
        m = np.asarray(m, float)
        turn = flip @ m[:, :3] @ flip.T
        move = flip @ m[:, 3]
        c = bpy.data.objects.new(f"{ob.name} {i}", ob.data)
        c.matrix_world = Matrix([[*turn[r], move[r]] for r in range(3)] + [[0, 0, 0, 1]])
        bpy.context.scene.collection.objects.link(c)
        out.append(c)
    bpy.data.objects.remove(ob)
    return out


def place(at, x=(1, 0, 0), y=(0, 1, 0), size=1.0):
    """A matrix for copies: where to, and where its own x and y point."""
    x, y = np.asarray(x, float), np.asarray(y, float)
    y = y / np.linalg.norm(y)
    x = x - y * x.dot(y)
    x = x / np.linalg.norm(x)
    s = np.ones(3) * size
    return np.column_stack([x * s[0], y * s[1], np.cross(x, y) * s[2], at])


def grid(rows, cols, wrap_r=False, wrap_c=False, caps=False):
    f = []
    for i in range(rows - (not wrap_r)):
        for j in range(cols - (not wrap_c)):
            a, b = (i + 1) % rows, (j + 1) % cols
            f.append((i * cols + j, i * cols + b, a * cols + b, a * cols + j))
    if caps:
        f += [tuple(range(cols)), tuple(range((rows - 1) * cols, rows * cols))]
    return f


def lathe(name, prof, mat, seg=96, bump=None, at=(0, 0, 0), angle=35):
    """prof: (y, radius) around the y axis. bump(angle, y) raises the surface."""
    a = np.linspace(0, TAU, seg, False)
    pts = []
    for y, r in prof:
        h = np.array([bump(k, y) for k in a]) if bump else 0
        pts.append(np.column_stack([(r + h) * np.cos(a), np.full(seg, y), (r + h) * np.sin(a)]))
    return mesh(name, np.concatenate(pts) + np.asarray(at), grid(len(prof), seg, wrap_c=True, caps=True), mat, angle)


def curve(points, n, closed=False):
    """A soft line through points. Any number of values for each, so a radius can come along."""
    p = np.asarray(points, float)
    q = np.concatenate([p[-1:], p, p[:2]]) if closed else np.concatenate([[2 * p[0] - p[1]], p, [2 * p[-1] - p[-2]]])
    parts = len(p) - (not closed)
    t = np.linspace(0, parts, n, not closed)
    i = np.minimum(t.astype(int), parts - 1)
    f = (t - i)[:, None]
    a, b, c, d = q[i], q[i + 1], q[i + 2], q[i + 3]
    return .5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f ** 2 + (3 * b - a - 3 * c + d) * f ** 3)


def frames(path, closed=False, up=(0, 0, 1)):
    """Two directions across the line that never twist against each other."""
    p = np.asarray(path, float)
    t = np.roll(p, -1, 0) - np.roll(p, 1, 0) if closed else np.gradient(p, axis=0)
    t /= np.linalg.norm(t, axis=1, keepdims=True)
    s = np.empty_like(p)
    last = np.asarray(up, float)
    if abs(last.dot(t[0])) > .95:
        last = np.array([1., 0, 0]) if abs(t[0][0]) < .9 else np.array([0, 1., 0])
    for i in range(len(p)):
        last = last - t[i] * last.dot(t[i])
        last = last / max(1e-9, np.linalg.norm(last))
        s[i] = last
    return t, s, np.cross(t, s)


def tube(name, path, r, mat, seg=12, closed=False, flat=1.0, up=(0, 0, 1)):
    p = np.asarray(path, float)
    _, s, b = frames(p, closed, up)
    r = np.broadcast_to(np.asarray(r, float), (len(p),))
    a = np.linspace(0, TAU, seg, False)
    pts = p[:, None] + r[:, None, None] * (np.cos(a)[None, :, None] * b[:, None] + flat * np.sin(a)[None, :, None] * s[:, None])
    return mesh(name, pts.reshape(-1, 3), grid(len(p), seg, wrap_r=closed, wrap_c=True, caps=not closed), mat)


def rope(name, path, r, mats, closed=False, turns=1.0, seg=9, up=(0, 0, 1)):
    """Strands wound around each other, one for each material. turns: how often they go round for each unit of length."""
    p = np.asarray(path, float)
    _, s, b = frames(p, closed, up)
    r = np.broadcast_to(np.asarray(r, float), (len(p),))
    along = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))])
    if closed:
        turns = max(1, round(turns * along[-1])) / along[-1]
    n = len(mats)
    out = []
    for k, m in enumerate(mats):
        a = along * turns * TAU + TAU * k / n
        line = p + .50 * r[:, None] * (np.cos(a)[:, None] * s + np.sin(a)[:, None] * b)
        out.append(tube(f"{name} strand {k}", line, r * .58, m, seg, closed))
    return out


def ball(name, at, r, mat, rows=12, seg=20):
    r = np.ones(3) * r
    pts = [(at[0] + r[0] * math.sin(PI * i / rows) * math.cos(TAU * j / seg), at[1] - r[1] * math.cos(PI * i / rows),
            at[2] + r[2] * math.sin(PI * i / rows) * math.sin(TAU * j / seg)) for i in range(rows + 1) for j in range(seg)]
    return mesh(name, pts, grid(rows + 1, seg, wrap_c=True), mat)


def volume(name, form, low, high, step, mat, angle=40):
    """A solid from a rule: form(x, y, z) is below zero inside. Works on whole arrays at once."""
    import openvdb
    low, high = np.asarray(low, float), np.asarray(high, float)
    n = np.ceil((high - low) / step).astype(int) + 1
    axes = [(low[k] + np.arange(n[k]) * step).astype('f') for k in range(3)]
    d = np.empty(n, 'f')
    for i in range(0, n[0], 32):
        x, y, z = np.meshgrid(axes[0][i:i + 32], axes[1], axes[2], indexing='ij', sparse=True)
        d[i:i + 32] = form(x, y, z)
    d = np.clip(d, -4 * step, 4 * step)
    for k in range(3):
        for e in (0, -1):
            np.moveaxis(d, k, 0)[e] = np.maximum(np.moveaxis(d, k, 0)[e], step * .2)
    g = openvdb.FloatGrid(4 * step)
    g.copyFromArray(d)
    points, quads = g.convertToQuads(isovalue=0)
    if not len(points):
        raise ValueError(name + " is empty")
    return mesh(name, points * step + low, quads.tolist(), mat, angle)


# ---- shapes for volume(): distances, below zero inside

def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def length(*v):
    return np.sqrt(sum(a * a for a in v))


def egg(x, y, z, a, b, c):
    k = length(x / a, y / b, z / c)
    return (k - 1) * min(a, b, c) * .5 + (k - 1) * k / np.maximum(1e-6, length(x / a ** 2, y / b ** 2, z / c ** 2)) * .5


def rod(x, y, z, a, b, ra, rb):
    a, b = np.asarray(a, float), np.asarray(b, float)
    d = b - a
    t = np.clip(((x - a[0]) * d[0] + (y - a[1]) * d[1] + (z - a[2]) * d[2]) / d.dot(d), 0, 1)
    return length(x - a[0] - d[0] * t, y - a[1] - d[1] * t, z - a[2] - d[2] * t) - (ra + (rb - ra) * t)


def melt(a, b, k):
    """Both together with a soft seam."""
    h = np.clip(.5 + .5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def carve(a, b, k):
    """a without b, with a soft edge."""
    return -melt(-a, b, k)


def stroke(x, y, line):
    """Distance to a brush line drawn flat: rows of x, y and half its width."""
    best = None
    p = curve(line, 8 * len(line))
    for a, b in zip(p[:-1], p[1:]):
        dx, dy = b[0] - a[0], b[1] - a[1]
        t = np.clip(((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy), 0, 1)
        d = np.hypot(x - a[0] - dx * t, y - a[1] - dy * t) - np.maximum(0, a[2] + (b[2] - a[2]) * t)
        best = d if best is None else np.minimum(best, d)
    return best


# ---- materials

def srgb(h):
    c = np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255
    return tuple(np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)) + (1,)


def material(name, light, dark=None, metal=0.0, rough=.4, gloss=.2, wear=.15, dye=0, shade=1.0, coat=0.0, grain=0.0, size=4.0,
             glow=None, much=0.0, corner=1.2, field=None):
    """light and dark: colours as in the game. dark shows in corners. grain: how much the light one changes from place to place.
    field: (axis, from, to, colour) lets it turn into another colour along an axis of the game."""
    old = bpy.data.materials.get(name)
    if old:
        bpy.data.materials.remove(old)
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    b = next(n for n in t.nodes if n.type == 'BSDF_PRINCIPLED')
    b.inputs["Metallic"].default_value = metal
    b.inputs["Roughness"].default_value = rough
    b.inputs["Coat Weight"].default_value = coat
    m["gloss"], m["wear"], m["dye"], m["shade"] = gloss, wear, dye, shade

    def mix(amount, one, two):
        n = t.nodes.new("ShaderNodeMix")
        n.data_type = 'RGBA'
        for at, v in ((0, amount), (6, one), (7, two)):
            if isinstance(v, bpy.types.NodeSocket):
                t.links.new(v, n.inputs[at])
            else:
                n.inputs[at].default_value = v
        return n.outputs[2]

    def spread(value, a, b_):
        n = t.nodes.new("ShaderNodeMapRange")
        n.interpolation_type = 'SMOOTHSTEP'
        t.links.new(value, n.inputs[0])
        n.inputs[1].default_value, n.inputs[2].default_value = a, b_
        return n.outputs[0]
    color = srgb(light)
    where = None
    if field or grain:
        where = t.nodes.new("ShaderNodeNewGeometry").outputs["Position"]
    if field:
        axis, a, b_, other = field
        sep = t.nodes.new("ShaderNodeSeparateXYZ")
        t.links.new(where, sep.inputs[0])
        sign = -1 if axis == 'y' else 1
        color = mix(spread(sep.outputs[{'x': 0, 'y': 2, 'z': 1}[axis]], a * sign, b_ * sign), color, srgb(other))
    if grain:
        n = t.nodes.new("ShaderNodeTexNoise")
        n.inputs["Scale"].default_value = size
        n.inputs["Detail"].default_value = 5
        t.links.new(where, n.inputs["Vector"])
        s = t.nodes.new("ShaderNodeMath")
        s.operation = 'MULTIPLY'
        t.links.new(spread(n.outputs[0], .35, .7), s.inputs[0])
        s.inputs[1].default_value = grain
        color = mix(s.outputs[0], color, srgb(dark if dark is not None else 0))
    if dark is not None:
        ao = t.nodes.new("ShaderNodeAmbientOcclusion")
        ao.inputs["Distance"].default_value = corner
        color = mix(spread(ao.outputs["AO"], .25, .9), srgb(dark), color)
    if isinstance(color, tuple):
        b.inputs["Base Color"].default_value = color
    else:
        t.links.new(color, b.inputs["Base Color"])
    if glow is not None:
        b.inputs["Emission Color"].default_value = srgb(glow)
        b.inputs["Emission Strength"].default_value = much
    return m


def gold(name="Gold"):
    return material(name, 0xF2A822, 0x9A4E0C, metal=.9, rough=.26, gloss=.6, wear=.5, grain=.12, corner=.7)


# ---- fur, cracks and stones

def surface(ob, n, seed=1):
    """n places spread evenly over a shape, and which way it faces there, in the game's measure."""
    me = ob.data
    me.calc_loop_triangles()
    t = np.empty(len(me.loop_triangles) * 3, int)
    me.loop_triangles.foreach_get("vertices", t)
    v = np.empty(len(me.vertices) * 3, 'f')
    me.vertices.foreach_get("co", v)
    v = v.reshape(-1, 3)
    v = np.stack([v[:, 0], -v[:, 2], v[:, 1]], 1).astype(float)
    a, b, c = (v[t.reshape(-1, 3)[:, k]] for k in range(3))
    normal = np.cross(b - a, c - a)
    area = np.linalg.norm(normal, axis=1)
    rng = np.random.default_rng(seed)
    pick = rng.choice(len(a), n, p=area / area.sum())
    r = np.sqrt(rng.random((n, 1)))
    s = rng.random((n, 1))
    p = a[pick] * (1 - r) + b[pick] * r * (1 - s) + c[pick] * r * s
    return p, normal[pick] / area[pick][:, None]


def fur(name, roots, out, lie, long, wide, mat, seed=2, curl=.25, rise=.55, rows=5, seg=5):
    """Tufts that start upright and lie down along a direction. long and wide may differ for every tuft."""
    rng = np.random.default_rng(seed)
    n = len(roots)
    long = np.broadcast_to(np.asarray(long, float), (n,)) * rng.uniform(.75, 1.2, n)
    wide = np.broadcast_to(np.asarray(wide, float), (n,)) * rng.uniform(.8, 1.15, n)
    lie = np.broadcast_to(np.asarray(lie, float), (n, 3)) + rng.normal(0, curl, (n, 3))
    lie = lie - out * (lie * out).sum(1, keepdims=True)
    lie /= np.maximum(1e-6, np.linalg.norm(lie, axis=1, keepdims=True))
    side = np.cross(out, lie)
    pts = np.empty((n, rows, seg, 3))
    for i in range(rows):
        t = i / (rows - 1)
        mid = roots + long[:, None] * (out * (rise * (t - .55 * t * t) - .08) + lie * (t * t * .55 + t * .35))
        r = wide * (1 - t ** 1.6) * (.75 + .5 * t) + .004
        for j in range(seg):
            a = TAU * j / seg
            pts[:, i, j] = mid + r[:, None] * (np.cos(a) * side + .6 * np.sin(a) * out)
    one = np.array(grid(rows, seg, wrap_c=True))
    faces = (one[None] + (np.arange(n) * rows * seg)[:, None, None]).reshape(-1, 4)
    return mesh(name, pts.reshape(-1, 3), faces.tolist(), mat, 180)


def cells(x, y, z, seed=3):
    """Broken ground: how far a place is from the nearest crack between two stones, and which stone it is on."""
    x, y, z = np.broadcast_arrays(x, y, z)
    bx, by, bz = (np.floor(v).astype(int) for v in (x, y, z))
    one = np.full(x.shape, 9., 'f')
    two = np.full(x.shape, 9., 'f')
    who = np.zeros(x.shape, 'f')

    def rnd(a, b, c, k):
        h = (a * 73856093 ^ b * 19349663 ^ c * 83492791 ^ (seed * 7 + k) * 2654435) & 0xFFFFFF
        return ((h * 1103515 + 12345 >> 3) & 0xFFFF) / 65535
    for i in (-1, 0, 1):
        for j in (-1, 0, 1):
            for k in (-1, 0, 1):
                a, b, c = bx + i, by + j, bz + k
                d = length(a + rnd(a, b, c, 1) - x, b + rnd(a, b, c, 2) - y, c + rnd(a, b, c, 3) - z).astype('f')
                near = d < one
                two = np.where(near, one, np.minimum(two, d))
                who = np.where(near, rnd(a, b, c, 4), who)
                one = np.where(near, d, one)
    return two - one, who


def planes_of(bottom, top, r, sides=6, turn=0.0, tip=.3, tail=.22, seed=5):
    """The flat faces of a cut stone: which way each looks, and how far out it lies."""
    rng = np.random.default_rng(seed)
    bottom, top = np.asarray(bottom, float), np.asarray(top, float)
    axis = top - bottom
    high = np.linalg.norm(axis)
    axis /= high
    s = np.cross(axis, (0, 0, 1.) if abs(axis[2]) < .8 else (1., 0, 0))
    s /= np.linalg.norm(s)
    b = np.cross(axis, s)
    planes = []
    for k in range(sides):
        a = TAU * k / sides + turn + rng.uniform(-.12, .12)
        n = math.cos(a) * s + math.sin(a) * b
        w = r * rng.uniform(.86, 1.08)
        planes.append((n, n.dot(bottom) + w))
        for end, way, much in ((top, 1, tip), (bottom, -1, tail)):
            slope = high * much * rng.uniform(.8, 1.15)
            m = n * slope + axis * way * w
            m /= np.linalg.norm(m)
            planes.append((m, m.dot(end)))
    return planes


def crystal(name, bottom, top, r, mat, sides=6, turn=0.0, tip=.3, tail=.22, seed=5, crisp=False, step=.09):
    """A cut stone with a point at both ends. crisp: only its flat faces, as the light model's outline."""
    planes = planes_of(bottom, top, r, sides, turn, tip, tail, seed)
    bottom, top = np.asarray(bottom, float), np.asarray(top, float)
    high = np.linalg.norm(top - bottom)
    if crisp:
        bm = bmesh.new()
        bmesh.ops.create_cube(bm, size=high * 4)
        mid = (bottom + top) / 2
        for v in bm.verts:
            v.co = (v.co.x + mid[0], v.co.y + mid[2], v.co.z - mid[1])
        for n, d in planes:
            q = np.array((n[0], n[2], -n[1]))
            cut = bmesh.ops.bisect_plane(bm, geom=bm.verts[:] + bm.edges[:] + bm.faces[:], plane_co=q * d, plane_no=q, clear_outer=True)
            edges = [e for e in cut["geom_cut"] if isinstance(e, bmesh.types.BMEdge)]
            if edges:
                bmesh.ops.contextual_create(bm, geom=edges)
        bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=.02)
        p = [(v.co.x, -v.co.z, v.co.y) for v in bm.verts]
        bm.verts.index_update()
        f = [[v.index for v in x.verts] for x in bm.faces]
        bm.free()
        return mesh(name, p, f, mat, 5)
    box = np.array([bottom - r * 1.2, top + r * 1.2, bottom + r * 1.2, top - r * 1.2])
    return volume(name, lambda x, y, z: np.maximum.reduce([n[0] * x + n[1] * y + n[2] * z - d for n, d in planes]),
                  box.min(0), box.max(0), step, mat, 20)


# ---- things with a colour of their own at every point

def ramp(t, *stops):
    """Colours of the game between stops: (place, 0xRRGGBB) with rising places. Gives numbers from 0 to 1 a channel."""
    t = np.asarray(t, float)
    x = [s[0] for s in stops]
    c = np.array([[s[1] >> 16 & 255, s[1] >> 8 & 255, s[1] & 255] for s in stops]) / 255
    return np.stack([np.interp(t, x, c[:, k]) for k in range(3)], -1)


def over(c, color, much):
    """color laid over c, much from 0 to 1."""
    o = np.array([color >> 16 & 255, color >> 8 & 255, color & 255]) / 255 if isinstance(color, int) else color
    m = np.clip(np.asarray(much, float), 0, 1)[..., None]
    return c + (o - c) * m


def paint(ob, color, glow=None):
    """Gives every point of a mesh its colour for a painted() material."""
    for name, c in (("c", color), ("e", np.zeros_like(color) if glow is None else glow)):
        c = np.clip(np.asarray(c, float).reshape(-1, 3), 0, 1)
        c = np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
        a = ob.data.attributes.new(name, 'FLOAT_COLOR', 'POINT')
        a.data.foreach_set("color", np.column_stack([c, np.ones(len(c))]).astype('f').ravel())
    return ob


def painted(name, metal=0.0, rough=.6, gloss=.1, wear=.2, dye=0, shade=.6, corner=1.0, deep=.5, glows=False):
    """A material that takes its colours from paint(). deep: how light it still is in corners."""
    m = material(name, 0xFFFFFF, metal=metal, rough=rough, gloss=gloss, wear=wear, dye=dye, shade=shade)
    t = m.node_tree
    b = next(n for n in t.nodes if n.type == 'BSDF_PRINCIPLED')
    a = t.nodes.new("ShaderNodeAttribute")
    a.attribute_name = "c"
    ao = t.nodes.new("ShaderNodeAmbientOcclusion")
    ao.inputs["Distance"].default_value = corner
    r = t.nodes.new("ShaderNodeMapRange")
    t.links.new(ao.outputs["AO"], r.inputs[0])
    for i, v in ((1, .2), (2, .9), (3, deep), (4, 1)):
        r.inputs[i].default_value = v
    s = t.nodes.new("ShaderNodeVectorMath")
    s.operation = 'SCALE'
    t.links.new(a.outputs["Color"], s.inputs[0])
    t.links.new(r.outputs[0], s.inputs["Scale"])
    t.links.new(s.outputs[0], b.inputs["Base Color"])
    if glows:
        e = t.nodes.new("ShaderNodeAttribute")
        e.attribute_name = "e"
        t.links.new(e.outputs["Color"], b.inputs["Emission Color"])
        b.inputs["Emission Strength"].default_value = 1
    return m


def cloud(x, y, seed=0, parts=4):
    """Soft noise from 0 to 1, about .5 in the middle."""
    x, y = np.broadcast_arrays(np.asarray(x, float), np.asarray(y, float))
    out, much, whole = 0, 1, 0
    for k in range(parts):
        i, j = np.floor(x).astype(int), np.floor(y).astype(int)
        f, g = x - i, y - j
        f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g)

        def at(a, b):
            h = (a * 73856093 ^ b * 19349663 ^ (seed * 31 + k) * 83492791) & 0xFFFFFF
            return ((h * 1103515 + 12345 >> 3) & 0xFFFF) / 65535
        out = out + much * ((at(i, j) * (1 - f) + at(i + 1, j) * f) * (1 - g) + (at(i, j + 1) * (1 - f) + at(i + 1, j + 1) * f) * g)
        whole += much
        much *= .5
        x, y = x * 2.03 + 5.1, y * 2.03 + 1.7
    return out / whole
