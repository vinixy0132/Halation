"""blender -b --factory-startup -P preview.py -- OUT.png FOLDER:model[:yaw[:pitch[:roll]]]... : baked models in the game's plain light."""
import bpy, gzip, math, os, struct, sys
import numpy as np
from mathutils import Euler

out, *items = sys.argv[sys.argv.index("--") + 1:]
sc = bpy.context.scene
for o in list(sc.objects):
    bpy.data.objects.remove(o)


def read(path):
    d = gzip.decompress(open(path, "rb").read())
    w, h, np_, nn, nq, glow = struct.unpack_from(">HHHHHb", d)
    o = 11
    p = np.frombuffer(d, ">i2", np_ * 3, o).reshape(3, np_).T / 480
    o += np_ * 6
    rows = [struct.unpack_from(">10H2B", d, o + 22 * i) for i in range(nq)]
    o += 22 * nq
    planes = np.zeros((3, h, w), int)
    for k in range(3):
        for r in rows:
            x, y, pw, ph = r[8:12]
            a = np.frombuffer(d, np.int8, pw * ph, o).reshape(ph, pw).tolist()
            o += pw * ph
            for j in range(ph):
                for i in range(pw):
                    l = a[j][i - 1] if i else 0
                    u = a[j - 1][i] if j else 0
                    b = a[j - 1][i - 1] if i and j else 0
                    g = u if i == 0 else l if j == 0 else max(min(l, u), min(max(l, u), l + u - b))
                    a[j][i] = (a[j][i] + g + 128) % 256 - 128
            planes[k, y:y + ph, x:x + pw] = a
    rgb = np.stack([planes[0] + planes[1], planes[0], planes[0] + planes[2]], 2) / 85
    return p, rows, rgb, w, h


def show(path, x, turn):
    p, rows, rgb, w, h = read(path)
    pts = np.stack([p[:, 0], p[:, 2], -p[:, 1]], 1)
    name = os.path.basename(path)
    me = bpy.data.meshes.new(name)
    tris, uv = [], []
    for r in rows:
        u, v, pw, ph = r[8:12]
        c = [(u + .03, v + .03), (u + pw - .03, v + .03), (u + pw - .03, v + ph - .03), (u + .03, v + ph - .03)]
        for t in ((0, 1, 2), (0, 2, 3)):
            if len({r[i] for i in t}) == 3:
                tris.append([r[i] for i in t])
                uv += [(c[i][0] / w, 1 - c[i][1] / h) for i in t]
    me.from_pydata(pts.tolist(), [], tris)
    me.uv_layers.new().data.foreach_set("uv", np.array(uv, "f").ravel())
    me.shade_smooth()
    img = bpy.data.images.new(name, w, h, is_data=True)
    px = np.ones((h, w, 4), "f")
    px[..., :3] = rgb[::-1]
    img.pixels.foreach_set(px.ravel())
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    t.nodes.clear()
    tex = t.nodes.new("ShaderNodeTexImage")
    tex.image = img
    tex.interpolation = 'Closest'
    # The game lights everything worn from two fixed sides and never lets it go fully dark.
    geo = t.nodes.new("ShaderNodeNewGeometry")
    total = None
    for d in ((.16, .57, .81), (-.16, -.57, .81)):
        dot = t.nodes.new("ShaderNodeVectorMath")
        dot.operation = 'DOT_PRODUCT'
        l = math.sqrt(sum(k * k for k in d))
        dot.inputs[1].default_value = [k / l for k in d]
        t.links.new(geo.outputs["Normal"], dot.inputs[0])
        cut = t.nodes.new("ShaderNodeMath")
        cut.operation = 'MAXIMUM'
        cut.inputs[1].default_value = 0
        t.links.new(dot.outputs["Value"], cut.inputs[0])
        if total:
            add = t.nodes.new("ShaderNodeMath")
            t.links.new(total.outputs[0], add.inputs[0])
            t.links.new(cut.outputs[0], add.inputs[1])
            cut = add
        total = cut
    mul = t.nodes.new("ShaderNodeMath")
    mul.operation = 'MULTIPLY_ADD'
    mul.use_clamp = True
    mul.inputs[1].default_value = .6
    mul.inputs[2].default_value = .4
    t.links.new(total.outputs[0], mul.inputs[0])
    scale = t.nodes.new("ShaderNodeVectorMath")
    scale.operation = 'SCALE'
    t.links.new(tex.outputs[0], scale.inputs[0])
    t.links.new(mul.outputs[0], scale.inputs["Scale"])
    e = t.nodes.new("ShaderNodeEmission")
    t.links.new(scale.outputs[0], e.inputs[0])
    end = t.nodes.new("ShaderNodeOutputMaterial")
    t.links.new(e.outputs[0], end.inputs[0])
    me.materials.append(m)
    ob = bpy.data.objects.new(name, me)
    q = Euler([math.radians(a) for a in turn]).to_matrix().to_4x4()
    me.transform(q)
    c = np.array([v.co for v in me.vertices])
    ob.location = (x - c[:, 0].min(), 0, -(c[:, 2].min() + c[:, 2].max()) / 2)
    sc.collection.objects.link(ob)
    return c[:, 0].max() - c[:, 0].min(), c[:, 2].max() - c[:, 2].min()


x, high = 0, 0
for item in items:
    path, *turn = item.replace(":/", "|", 1).split(":")
    path = path.replace("|", ":/")
    yaw, pitch, roll = [float(a) for a in turn] + [0] * (3 - len(turn))
    wide, tall = show(path, x, (pitch, roll, yaw))
    x += wide + 2
    high = max(high, tall)
cam = bpy.data.cameras.new("c")
cam.type = 'ORTHO'
cam.clip_end = 1000
cam.ortho_scale = max(x, high + 2)
co = bpy.data.objects.new("c", cam)
co.location = (x / 2 - 1, 200, 0)
co.rotation_euler = (math.radians(90), 0, math.radians(180))
sc.collection.objects.link(co)
sc.camera = co
sc.world = bpy.data.worlds.new("w")
sc.world.use_nodes = True
sc.world.node_tree.nodes["Background"].inputs[0].default_value = (.35, .42, .55, 1)
sc.render.engine = 'BLENDER_EEVEE'
sc.view_settings.view_transform = 'Raw'
f = 1800 / max(x, high + 2)
sc.render.resolution_x = int(x * f)
sc.render.resolution_y = int((high + 2) * f)
sc.render.filepath = out
bpy.ops.render.render(write_still=True)
