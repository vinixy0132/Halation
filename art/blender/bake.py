"""Turns a detailed Blender model into the light one the mod reads (see Sculpt.java).

bake() welds the parts into one closed shape, thins it out, and paints the fine detail onto it with Cycles. The light
in the picture follows the same rule as art/sculpt/Baker.java, so new and old pieces look alike next to each other.
"""
import bmesh, bpy, gzip, math, os, struct, time
import numpy as np
from settle import settle

SCALE = 480


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def joined(objects, name):
    """One mesh of everything, with all modifiers and places applied."""
    dg = bpy.context.evaluated_depsgraph_get()
    bm = bmesh.new()
    mats = []
    for o in objects:
        me = bpy.data.meshes.new_from_object(o.evaluated_get(dg), depsgraph=dg)
        me.transform(o.matrix_world)
        slots = []
        for m in me.materials:
            if m not in mats:
                mats.append(m)
            slots.append(mats.index(m))
        before = len(bm.faces)
        bm.from_mesh(me)
        bm.faces.ensure_lookup_table()
        for f in bm.faces[before:]:
            f.material_index = slots[f.material_index] if slots else 0
        bpy.data.meshes.remove(me)
    out = bpy.data.meshes.new(name)
    bm.to_mesh(out)
    bm.free()
    for m in mats:
        out.materials.append(m)
    ob = bpy.data.objects.new(name, out)
    bpy.context.scene.collection.objects.link(ob)
    return ob


def modify(ob, kind, **values):
    m = ob.modifiers.new(kind, kind)
    for k, v in values.items():
        setattr(m, k, v)
    dg = bpy.context.evaluated_depsgraph_get()
    me = bpy.data.meshes.new_from_object(ob.evaluated_get(dg))
    ob.modifiers.clear()
    old, ob.data = ob.data, me
    bpy.data.meshes.remove(old)


def light_model(high, quads, voxel, longest, crease, shape=None):
    low = joined([shape or high], "low")
    low.data.materials.clear()
    if voxel:
        modify(low, 'REMESH', mode='VOXEL', voxel_size=voxel, adaptivity=0)
    for _ in range(3):
        count = sum(len(p.vertices) - 2 for p in low.data.polygons)
        if count <= quads * 2.05:
            break
        modify(low, 'DECIMATE', ratio=quads * 2 / count)
    bm = bmesh.new()
    bm.from_mesh(low.data)
    bmesh.ops.dissolve_degenerate(bm, dist=1e-4, edges=bm.edges)
    bmesh.ops.triangulate(bm, faces=bm.faces)
    # On a flat ring a cut can leave another edge as long as the last one, so there is an end to it.
    for _ in range(9 if longest else 0):
        long = [e for e in bm.edges if e.calc_length() > longest]
        if not long:
            break
        bmesh.ops.subdivide_edges(bm, edges=long, cuts=1)
        bmesh.ops.triangulate(bm, faces=bm.faces)
    bmesh.ops.join_triangles(bm, faces=bm.faces, angle_face_threshold=math.radians(60), angle_shape_threshold=math.radians(120))
    bmesh.ops.delete(bm, geom=[v for v in bm.verts if not v.link_faces], context='VERTS')
    bm.verts.ensure_lookup_table()
    bm.verts.index_update()
    # Around each point, faces that meet softly share a direction.
    limit = math.radians(crease)
    normal = {}
    count = 0
    for v in bm.verts:
        for loop in v.link_loops:
            if loop in normal:
                continue
            normal[loop] = count
            todo = [loop]
            while todo:
                a = todo.pop()
                for e in (a.edge, a.link_loop_prev.edge):
                    if len(e.link_faces) != 2 or e.calc_face_angle(4) > limit:
                        continue
                    for b in v.link_loops:
                        if b not in normal and b.face in e.link_faces:
                            normal[b] = count
                            todo.append(b)
            count += 1
    points = [v.co.copy() for v in bm.verts]
    faces = []
    for f in bm.faces:
        l = list(f.loops)
        # The game splits a quad between its first and third corner. That has to be the flatter way.
        if len(l) == 4:
            a, b, c, d = (x.vert.co for x in l)
            one = (b - a).cross(c - a).normalized().dot((c - a).cross(d - a).normalized())
            two = (c - b).cross(d - b).normalized().dot((d - b).cross(a - b).normalized())
            if two > one:
                l = l[1:] + l[:1]
        else:
            l.append(l[2])
        faces.append(([x.vert.index for x in l], [normal[x] for x in l]))
    bm.free()
    bpy.data.objects.remove(low)
    return points, faces, count


def pack(sizes):
    """A skyline: every quad goes where it ends up highest."""
    area = sum(w * h for w, h in sizes)
    width = max(max(w for w, _ in sizes), math.ceil(math.sqrt(area * 1.06)))
    line = np.zeros(width, int)
    at = [None] * len(sizes)
    for i in sorted(range(len(sizes)), key=lambda i: (-sizes[i][1], -sizes[i][0])):
        w, h = sizes[i]
        tops = np.lib.stride_tricks.sliding_window_view(line, w).max(1)
        x = int(tops.argmin())
        at[i] = (x, int(tops[x]))
        line[x:x + w] = tops[x] + h
    return at, width, int(line.max())


def principled(m):
    return next(n for n in m.node_tree.nodes if n.type == 'BSDF_PRINCIPLED')


class Emit:
    """Lets every material shine with one of its values for a moment, so that Cycles can write it down."""

    def __init__(self, mats):
        self.mats = []
        for m in mats:
            t = m.node_tree
            out = next(n for n in t.nodes if n.type == 'OUTPUT_MATERIAL' and n.is_active_output)
            self.mats.append((m, t, out, t.nodes.new('ShaderNodeEmission'), out.inputs[0].links[0].from_socket))

    def show(self, what):
        for m, t, out, e, _ in self.mats:
            e.inputs[1].default_value = 1
            for l in list(e.inputs[0].links):
                t.links.remove(l)
            b = principled(m)
            if what == 'color':
                source = b.inputs["Base Color"]
                if source.links:
                    t.links.new(source.links[0].from_socket, e.inputs[0])
                else:
                    e.inputs[0].default_value = source.default_value
            elif what == 'surface':
                e.inputs[0].default_value = (b.inputs["Metallic"].default_value, m.get("gloss", .1), m.get("wear", .15), 1)
            elif what == 'kind':
                e.inputs[0].default_value = (m.get("stuff", 0) / 10, m.get("wear", .15), m.get("gloss", .1), 1)
            elif what == 'tone':
                t.links.new(t.nodes["tone"].outputs[0], e.inputs[0])
            elif what == 'marks':
                e.inputs[0].default_value = (m.get("dye", 0), m.get("shade", 1), 0, 1)
            elif what == 'glow':
                source = b.inputs["Emission Color"]
                much = b.inputs["Emission Strength"].default_value
                e.inputs[0].default_value = (0, 0, 0, 1)
                e.inputs[1].default_value = much
                if much and source.links:
                    t.links.new(source.links[0].from_socket, e.inputs[0])
                elif much:
                    e.inputs[0].default_value = source.default_value
            elif what == 'edge':
                g = t.nodes.get("edge") or t.nodes.new('ShaderNodeNewGeometry')
                g.name = "edge"
                t.links.new(g.outputs["Pointiness"], e.inputs[0])
            t.links.new(e.outputs[0], out.inputs[0])

    def back(self):
        for m, t, out, e, old in self.mats:
            t.links.new(old, out.inputs[0])


def bake(name, objects, folder, quads=1300, sharp=9.0, voxel=.2, longest=0, crease=48, reach=.35, contrast=1.0, glows=False, soft=False,
         shape=None, samples=12, steel=None):
    """objects: the detailed parts. shape: other parts to take the outline from, if the detail is too thin to weld.
    steel: for the knives, where each point of the straightened blade is, see steel_picture()."""
    start = time.time()
    scene = bpy.context.scene
    high = joined(objects, name + " high")
    outline = joined(shape, name + " outline") if shape else None
    points, faces, normals = light_model(high, quads, voxel, longest, crease, outline)
    if outline:
        bpy.data.objects.remove(outline)

    def far(a, b):
        return (points[a] - points[b]).length
    sizes = []
    for v, _ in faces:
        w = max(far(v[0], v[1]), 0 if v[2] == v[3] else far(v[3], v[2]))
        h = max(far(v[1], v[2]), 0 if v[2] == v[3] else far(v[0], v[3]))
        sizes.append((min(250, max(1, math.ceil(w * sharp))), min(250, max(1, math.ceil(h * sharp)))))
    at, wide, tall = pack(sizes)

    # Every quad gets its own part of the picture. Two samples each way for every pixel.
    n = 2
    me = bpy.data.meshes.new(name + " low")
    tris, uv = [], []
    for (v, _), (w, h), (x, y) in zip(faces, sizes, at):
        c = [(x / wide, 1 - y / tall), ((x + w) / wide, 1 - y / tall), ((x + w) / wide, 1 - (y + h) / tall), (x / wide, 1 - (y + h) / tall)]
        for t in ((0, 1, 2), (0, 2, 3)):
            if t == (0, 2, 3) and v[2] == v[3]:
                continue
            tris.append([v[i] for i in t])
            uv += [c[i] for i in t]
    me.from_pydata(points, [], tris)
    layer = me.uv_layers.new(name="picture")
    layer.data.foreach_set("uv", np.array(uv, 'f').ravel())
    me.shade_smooth()
    low = bpy.data.objects.new(name + " low", me)
    scene.collection.objects.link(low)
    mat = bpy.data.materials.new(name + " target")
    mat.use_nodes = True
    me.materials.append(mat)
    node = mat.node_tree.nodes.new('ShaderNodeTexImage')
    mat.node_tree.nodes.active = node

    scene.render.engine = 'CYCLES'
    scene.cycles.device = 'CPU'
    scene.cycles.use_denoising = False
    scene.world = scene.world or bpy.data.worlds.new("bake")
    scene.world.light_settings.distance = 6
    for o in bpy.context.view_layer.objects:
        o.select_set(o in (high, low))
        o.hide_render = o not in (high, low)
    bpy.context.view_layer.objects.active = low

    # Four samples for every pixel already even out the shadows in the corners.
    for m in high.data.materials:
        for x in m.node_tree.nodes:
            if x.type == 'AMBIENT_OCCLUSION':
                x.samples = 4
    spent = {}

    def shot(kind, count):
        began = time.time()
        img = bpy.data.images.new("shot", wide * n, tall * n, alpha=True, float_buffer=True, is_data=True)
        node.image = img
        scene.cycles.samples = count
        bpy.ops.object.bake(type=kind, use_selected_to_active=True, cage_extrusion=reach, max_ray_distance=reach * 2.6,
                            normal_space='OBJECT', margin=2, use_clear=True)
        px = np.empty(wide * n * tall * n * 4, 'f')
        img.pixels.foreach_get(px)
        bpy.data.images.remove(img)
        spent[kind] = spent.get(kind, 0) + time.time() - began
        return px.reshape(tall * n, wide * n, 4)[::-1].copy()
    nor = shot('NORMAL', 1)[..., :3] * 2 - 1
    ao = shot('AO', samples)[..., 0]
    emit = Emit(high.data.materials)
    passes = {}
    if steel:
        for what in ('kind', 'tone', 'edge'):
            emit.show(what)
            passes[what] = shot('EMIT', 1)[..., :3]
        emit.back()
        steel_picture(name, folder, points, faces, normals, sizes, at, wide, tall, nor, ao, passes, contrast, steel)
        for o in (low, high):
            bpy.data.objects.remove(o)
        print(f"  {time.time() - start:.0f} s", flush=True)
        return
    for what in ['color', 'surface', 'marks', 'edge'] + (['glow'] if glows else []):
        emit.show(what)
        passes[what] = shot('EMIT', 1)[..., :3]
    emit.back()

    linear = np.clip(passes['color'], 0, 1)
    c = np.where(linear <= .0031308, linear * 12.92, 1.055 * linear ** (1 / 2.4) - .055)
    length = np.linalg.norm(nor, axis=2, keepdims=True)
    # A ray that hits nothing leaves zeros, which read as the direction (-1, -1, -1).
    missed = np.abs(length[..., 0] - 1) > .4
    nor = nor / np.maximum(length, 1e-6)
    # Blender's z points up, the game's y points down.
    nx, ny, nz = nor[..., 0], -nor[..., 2], nor[..., 1]
    metal, gloss, wear = (passes['surface'][..., k] for k in range(3))
    dye, shade = passes['marks'][..., 0], passes['marks'][..., 1]
    free = .2 + .8 * np.clip(ao, 0, 1)
    opened = 1 + (free - 1) * shade
    edge = np.clip((passes['edge'][..., 0] - .505) * 9, 0, 1)
    up = -ny
    light = 1 + ((.86 + .2 * up) * opened ** .85 * 1.12 - 1) * shade * contrast
    level = np.maximum(1e-4, c.max(2))
    flat = np.maximum(1e-6, np.hypot(nx, nz))
    ry = 2 * flat * ny
    side = np.arctan2(nz, nx)
    sky = -ry
    mirror = (.34 + .36 * smooth(-.9, -.1, sky) - .34 * smooth(-.08, .06, sky) * (1 - smooth(.12, .5, sky)) + .42 * smooth(.2, .62, sky)
              - .2 * smooth(.75, 1, sky) + .07 * np.sin(side * 3 + 1) + .05 * np.sin(side * 7))
    glint = 0
    for i in range(3):
        a = i * math.tau / 3 - 2.1
        glint = glint + np.maximum(0, nx * math.cos(a) * .62 + nz * math.sin(a) * .62 + up * .78) ** 42
    out = np.empty_like(c)
    tone = np.clip(mirror * (.45 + .55 * opened), 0, 1)
    for k in range(3):
        v0 = c[..., k]
        pure = v0 / level
        plain = v0 * light * pure ** (np.maximum(0, 1 - light) * .9)
        shine = np.where(tone < .5, v0 * tone * 2 * pure ** (np.maximum(0, .5 - tone) * 1.6), v0 + (1 - v0) * (tone - .5) * (.5 + .7 * pure))
        v = plain + (shine - plain) * metal
        v = v + (1 - v) * np.clip(wear * edge * .6 * opened + gloss * glint * opened, 0, 1) * (.55 + .45 * pure)
        out[..., k] = v
    glow = None
    if glows:
        g = np.clip(passes['glow'], 0, 1)
        glow = np.where(g <= .0031308, g * 12.92, 1.055 * g ** (1 / 2.4) - .055)
        much = glow.max(2, keepdims=True)
        out = out + (glow - out) * much * .85

    def shrink(a):
        return a.reshape(tall, n, wide, n, -1).mean((1, 3))
    # Where no ray hit, the neighbours in the same quad fill in.
    good = shrink((~missed).astype('f')[..., None])[..., 0]
    art = shrink(np.where(missed[..., None], 0, out)) / np.maximum(good, 1e-6)[..., None]
    mark = shrink(dye[..., None])[..., 0] >= .5
    lit = shrink(glow) if glows else None
    lost = 0
    for (v, _), (w, h), (x, y) in zip(faces, sizes, at):
        rows = [art[y:y + h, x:x + w], mark[y:y + h, x:x + w]] + ([lit[y:y + h, x:x + w]] if glows else [])
        ok = good[y:y + h, x:x + w] > .2
        if v[2] == v[3]:
            j, i = np.mgrid[0:h, 0:w]
            under = (i + .5) / w < (j + .5) / h
            j2 = np.minimum(j, ((i + .5) / w * h).astype(int))
            for r in rows:
                r[:] = np.where(under[..., None] if r.ndim == 3 else under, r[j2, i], r)
            ok = np.where(under, ok[j2, i], ok)
        if not ok.all():
            lost += int((~ok).sum())
            rows[0][~ok] = rows[0][ok].mean(0) if ok.any() else np.nan
    if np.isnan(art).any():
        art[np.isnan(art).any(2)] = np.nanmedian(art.reshape(-1, 3), 0)

    mirrors = polish(points, faces, high)
    if soft:
        faces, _ = settle(np.array(points) * 1.0, faces)
    raw = write(points, faces, normals, sizes, at, wide, tall, art, mark, lit, mirrors)
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, name + ".gz"), "wb") as f:
        f.write(raw)
    bpy.data.objects.remove(low)
    bpy.data.objects.remove(high)
    p = np.array(points)
    print(f"BAKED {name}: {len(faces)} quads ({sum(v[2] == v[3] for v, _ in faces)} half), picture {wide} x {tall}, "
          f"{len(raw) // 1024} kB, unseen {100 * lost / (wide * tall):.1f}%, dyed {100 * mark.mean():.0f}%, "
          f"from {[round(float(a), 1) for a in (p[:, 0].min(), -p[:, 2].max(), p[:, 1].min())]} "
          f"to {[round(float(a), 1) for a in (p[:, 0].max(), -p[:, 2].min(), p[:, 1].max())]}, {time.time() - start:.0f} s "
          f"({', '.join(f'{k.lower()} {v:.0f}' for k, v in spent.items())})", flush=True)


def reflects(m):
    """How much of the world a material throws back seen from the front, and how much of its own colour is in that."""
    b = principled(m)
    metal, rough, coat = (b.inputs[k].default_value for k in ("Metallic", "Roughness", "Coat Weight"))
    gloss = m.get("gloss", .1)
    clear = .05 + .22 * gloss * (1 - 2 * rough) + .05 * coat if gloss >= .5 and rough <= .35 else 0
    return metal * .8 * (1 - rough) + (1 - metal) * clear, metal


def polish(points, faces, high):
    """Five bytes for each quad: how much of its own colour is in what it reflects, and how much it reflects at each corner.
    None if nothing on the model is polished."""
    from mathutils.bvhtree import BVHTree
    table = [reflects(m) for m in high.data.materials]
    if max(a for a, _ in table) < .08:
        return None
    me = high.data
    tree = BVHTree.FromPolygons([v.co for v in me.vertices], [tuple(p.vertices) for p in me.polygons])
    stuff = [p.material_index for p in me.polygons]
    out = np.zeros((len(faces), 5))
    for q, (v, _) in enumerate(faces):
        a, b, c, d = (points[i] for i in v)
        own = []
        for corner, (cu, cv) in enumerate(((0, 0), (1, 0), (1, 1), (0, 1))):
            much = []
            for i in (.08, .34):
                for j in (.08, .34):
                    s, t = abs(cu - i), abs(cv - j)
                    p = (a * (1 - s) + b * s) * (1 - t) + (d * (1 - s) + c * s) * t
                    hit = tree.find_nearest(p)[2]
                    m, metal = table[stuff[hit]]
                    much.append(m)
                    own.append((m, metal))
            out[q, 1 + corner] = sum(much) / 4
        full = sum(m for m, _ in own)
        out[q, 0] = sum(m * k for m, k in own) / full if full else 0
    return np.round(np.clip(out, 0, 1) * 255).astype(np.uint8)


def write(points, faces, normals, sizes, at, wide, tall, art, mark, glow, polished=None):
    if len(points) > 0xFFFF or normals > 0x7FFF:
        raise ValueError("too many points")
    out = [struct.pack('>HHHHHb', wide, tall, len(points), normals, len(faces), 0 if glow is None else 1)]
    p = np.array(points)
    for axis in (p[:, 0], -p[:, 2], p[:, 1]):
        out.append(np.round(np.clip(axis, -68, 68) * SCALE).astype('>i2').tobytes())
    for (v, k), (w, h), (x, y) in zip(faces, sizes, at):
        out.append(struct.pack('>10H2B', *v, *k, x, y, w, h))
    for picture in (art, glow):
        if picture is None:
            continue
        t = np.round(np.clip(picture, 0, 1) * 85).astype(int)
        planes = [t[..., 1], t[..., 0] - t[..., 1], t[..., 2] - t[..., 1]] + ([mark.astype(int)] if picture is art else [])
        for plane in planes:
            for (w, h), (x, y) in zip(sizes, at):
                a = plane[y:y + h, x:x + w]
                left, above, both = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
                left[:, 1:] = a[:, :-1]
                above[1:] = a[:-1]
                both[1:, 1:] = a[:-1, :-1]
                guess = np.maximum(np.minimum(left, above), np.minimum(np.maximum(left, above), left + above - both))
                guess[0] = left[0]
                guess[:, 0] = above[:, 0]
                out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    if polished is not None:
        out.append(polished.T.tobytes())
    return gzip.compress(b"".join(out), 9, mtime=0)


# ---- knives

# How strongly each stuff of steel.py throws back the room around it.
MIRROR = (.62, 1, .78, .14, .62, .95, .1)
# Which of them are metal and show more of the light and the dark around them.
METAL = (0, 1, 2, 5)


def steel_picture(name, folder, points, faces, normals, sizes, at, wide, tall, nor, ao, passes, contrast, flat, soft=None):
    """A knife gets its colours in the game, from the skin. The file only says for every pixel what it is made of and how
    light it is, 0.5 being the plain colour. x is Blender's x, y its z and z its -y, as in KnifeModel.java."""
    n = 2
    long = np.linalg.norm(nor, axis=2)
    missed = np.abs(long - 1) > .4
    nor = nor / np.maximum(long, 1e-6)[..., None]
    kind = np.round(passes['kind'][..., 0] * 10).astype(int)
    wear = passes['kind'][..., 1]
    metal = np.isin(kind, METAL)
    free = np.clip(ao, 0, 1)
    edge = np.clip((passes['edge'][..., 0] - .505) * 9, 0, 1)
    # Light comes from the back of the blade and from the tip, so every ground surface has a tone of its own.
    lean = nor[..., 0] * .66 + nor[..., 2] * .36
    tone = .5 + np.tanh(2.3 * lean) * np.where(metal, .40, .30) * contrast
    tone = tone * passes['tone'][..., 0] * 2
    tone = tone * (.22 + .78 * free ** .9) * 1.06
    tone = np.clip(tone + (1 - tone) * wear * edge * .55 * free, 0, 1)

    good = (~missed).reshape(tall, n, wide, n).sum((1, 3))
    level = np.where(missed, 0, tone).reshape(tall, n, wide, n).sum((1, 3)) / np.maximum(good, 1)
    dim = np.where(missed, 0, free).reshape(tall, n, wide, n).sum((1, 3)) / np.maximum(good, 1)
    votes = np.stack([((kind == k) & ~missed).reshape(tall, n, wide, n).sum((1, 3)) for k in range(len(MIRROR))])
    kinds = votes.argmax(0)
    main, shine, lost = [], [], 0
    for (v, _), (w, h), (x, y) in zip(faces, sizes, at):
        part = np.s_[y:y + h, x:x + w]
        ok = good[part] > 0
        if v[2] == v[3]:
            # The empty half of a triangle's place shows its nearest row again.
            j, i = np.mgrid[0:h, 0:w]
            under = (i + .5) / w < (j + .5) / h
            j2 = np.minimum(j, ((i + .5) / w * h).astype(int))
            for r in (level, kinds, dim):
                r[part] = np.where(under, r[part][j2, i], r[part])
            ok = np.where(under, ok[j2, i], ok)
        if not ok.all():
            lost += int((~ok).sum())
            level[part][~ok] = level[part][ok].mean() * .8 if ok.any() else .1
            kinds[part][~ok] = np.bincount(kinds[part][ok]).argmax() if ok.any() else len(MIRROR) - 1
        main.append(int(np.bincount(kinds[part].ravel()).argmax()))
        m = np.array(MIRROR)[kinds[part]] * np.clip(dim[part] * 1.15 - .1, 0, 1)
        a, b = max(1, h // 2), max(1, w // 2)
        shine.append([m[:a, :b].mean(), m[:a, -b:].mean(), m[-a:, -b:].mean(), m[-a:, :b].mean()])

    p = np.array(points)
    p = np.column_stack([p[:, 0], p[:, 2], -p[:, 1]])
    normal = np.zeros((normals, 3))
    for v, k in faces:
        c = np.cross(p[v[2]] - p[v[0]], p[v[3]] - p[v[1]])
        for i in set(k):
            normal[i] += c
    normal /= np.maximum(1e-9, np.linalg.norm(normal, axis=1, keepdims=True))
    if soft:
        # The true direction of a round surface, where the light model is not cut into an edge.
        owner = np.zeros(normals, int)
        for v, k in faces:
            owner[list(k)] = v
        true = soft(p[owner])
        true /= np.maximum(1e-9, np.linalg.norm(true, axis=1, keepdims=True))
        near = ((true * normal).sum(1) > .8)[:, None]
        normal = np.where(near, true, normal)
    straight = flat(p) if callable(flat) else p[:, :2]
    out = [struct.pack('>HHHHH', wide, tall, len(p), normals, len(faces))]
    for a in (p[:, 0], p[:, 1], p[:, 2], straight[:, 0], straight[:, 1]):
        out.append(np.round(np.clip(a, -136, 136) * 240).astype('>i2').tobytes())
    out.append(np.round(normal * 127).astype('i1').T.tobytes())
    for (v, k), (w, h), (x, y), m, s in zip(faces, sizes, at, main, shine):
        out.append(struct.pack('>10H7B', *v, *k, x, y, w, h, m, *(int(round(255 * min(1, max(0, q)))) for q in s)))
    for plane in (kinds.astype(int), np.round(level * 127).astype(int)):
        for (w, h), (x, y) in zip(sizes, at):
            a = plane[y:y + h, x:x + w]
            left, above, both = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
            left[:, 1:] = a[:, :-1]
            above[1:] = a[:-1]
            both[1:, 1:] = a[:-1, :-1]
            guess = np.maximum(np.minimum(left, above), np.minimum(np.maximum(left, above), left + above - both))
            guess[0] = left[0]
            guess[:, 0] = above[:, 0]
            out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    raw = gzip.compress(b"".join(out), 9, mtime=0)
    os.makedirs(folder, exist_ok=True)
    with open(os.path.join(folder, name + ".gz"), "wb") as f:
        f.write(raw)
    print(f"BAKED {name}: {len(faces)} quads ({sum(v[2] == v[3] for v, _ in faces)} half), picture {wide} x {tall}, {len(raw) // 1024} kB, "
          f"unseen {100 * lost / (wide * tall):.1f}%, from {p.min(0).round(1).tolist()} to {p.max(0).round(1).tolist()}", flush=True)
