"""Halation katana, built in the game's own measure: 1 unit is 1/32 block, y runs down the sword, +z looks away from the back."""
import bpy, math
import numpy as np
from mathutils import noise, Vector

NAME = "Halation - Katana"
PI, TAU = math.pi, math.tau
scene = bpy.data.scenes.get(NAME) or bpy.data.scenes.new(NAME)
bpy.context.window.scene = scene
# Only this script's own scene is cleared, so that it can be run again.
for o in list(scene.collection.all_objects):
    bpy.data.objects.remove(o, do_unlink=True)

def bow(y):
    return 0.0035 * (y - 6) ** 2

def mesh(name, pts, faces, mat, smooth=True, angle=35):
    me = bpy.data.meshes.new(name)
    p = np.asarray(pts, float)
    me.from_pydata(np.stack([p[:, 0], p[:, 2], -p[:, 1]], 1).tolist(), [], faces)
    me.materials.append(mat)
    ob = bpy.data.objects.new(name, me)
    scene.collection.objects.link(ob)
    import bmesh
    b = bmesh.new(); b.from_mesh(me)
    bmesh.ops.recalc_face_normals(b, faces=b.faces); b.to_mesh(me); b.free()
    if smooth:
        me.shade_smooth()
        me.set_sharp_from_angle(angle=math.radians(angle))
    return ob

def grid(rows, cols, wrap_r=False, wrap_c=False, caps=False):
    f = []
    for i in range(rows - (0 if wrap_r else 1)):
        for j in range(cols - (0 if wrap_c else 1)):
            a, b = (i + 1) % rows, (j + 1) % cols
            f.append((i * cols + j, i * cols + b, a * cols + b, a * cols + j))
    if caps:
        f += [tuple(range(cols)), tuple(range((rows - 1) * cols, rows * cols))]
    return f

def lathe(name, prof, mat, seg=96, bump=None, power=2.0, angle=35):
    """prof: (y, half width, half depth). Follows the bow of the sword."""
    pts = []
    for i, (y, rx, rz) in enumerate(prof):
        for j in range(seg):
            a = TAU * j / seg
            c, s = math.cos(a), math.sin(a)
            k = (abs(c) ** power + abs(s) ** power) ** (-1 / power)
            h = bump(a, y) if bump else 0
            pts.append((bow(y) + (rx + h) * c * k, y, (rz + h) * s * k))
    return mesh(name, pts, grid(len(prof), seg, wrap_c=True, caps=True), mat, angle=angle)

def tube(name, path, r, mat, seg=14, closed=False, flat=1.0, up=None):
    P = np.asarray(path, float); n = len(P)
    T = (np.roll(P, -1, 0) - np.roll(P, 1, 0)) if closed else np.gradient(P, axis=0)
    T /= np.linalg.norm(T, axis=1, keepdims=True)
    pts = []
    u = np.array([0, 0, 1.0]) if up is None else np.asarray(up, float)
    for i in range(n):
        ref = u if u.ndim == 1 else u[i]
        s = ref - T[i] * ref.dot(T[i]); s /= max(1e-9, np.linalg.norm(s))
        b = np.cross(T[i], s)
        rr = r(i / (n - 1)) if callable(r) else r
        for j in range(seg):
            a = TAU * j / seg
            pts.append(P[i] + rr * (math.cos(a) * b + flat * math.sin(a) * s))
    return mesh(name, pts, grid(n, seg, wrap_r=closed, wrap_c=True, caps=not closed), mat)

# ---------------------------------------------------------------- materials
def material(name, color, metal=0, rough=.5, coat=0, sheen=0):
    m = bpy.data.materials.get(name)
    if m: bpy.data.materials.remove(m)
    m = bpy.data.materials.new(name)
    try: m.use_nodes = True
    except Exception: pass
    b = next(n for n in m.node_tree.nodes if n.type == 'BSDF_PRINCIPLED')
    b.inputs["Base Color"].default_value = (*color, 1); b.inputs["Metallic"].default_value = metal
    b.inputs["Roughness"].default_value = rough; b.inputs["Coat Weight"].default_value = coat
    b.inputs["Coat Roughness"].default_value = .06; b.inputs["Sheen Weight"].default_value = sheen
    return m, m.node_tree, b

def add(t, kind, **v):
    n = t.nodes.new(kind)
    for k, x in v.items():
        if k in n.inputs: n.inputs[k].default_value = x
        else: setattr(n, k, x)
    return n

def bumpy(t, b, source, strength, distance=.1):
    n = add(t, "ShaderNodeBump", Strength=strength, Distance=distance)
    t.links.new(source, n.inputs["Height"]); t.links.new(n.outputs["Normal"], b.inputs["Normal"])

GOLD, t, b = material("Gold", (.86, .50, .13), 1, .24)
ao = add(t, "ShaderNodeAmbientOcclusion", Distance=.55)
mix = add(t, "ShaderNodeMix", data_type='RGBA')
mix.inputs[6].default_value = (.36, .095, .006, 1); mix.inputs[7].default_value = (.90, .41, .025, 1)
ramp = add(t, "ShaderNodeValToRGB"); ramp.color_ramp.elements[0].position = .35; ramp.color_ramp.elements[1].position = .85
t.links.new(ao.outputs["AO"], ramp.inputs[0]); t.links.new(ramp.outputs[0], mix.inputs[0]); t.links.new(mix.outputs[2], b.inputs["Base Color"])
nz = add(t, "ShaderNodeTexNoise", Scale=5.0, Detail=4.0); bumpy(t, b, nz.outputs[0], .07)

LACQUER, t, b = material("Lacquer", (.30, .004, .012), 0, .22, 1)
geo = add(t, "ShaderNodeNewGeometry"); sep = add(t, "ShaderNodeSeparateXYZ")
rng = add(t, "ShaderNodeMapRange"); rng.inputs[1].default_value = -13; rng.inputs[2].default_value = -31
ramp = add(t, "ShaderNodeValToRGB"); e = ramp.color_ramp.elements
e[0].color = (.52, .010, .026, 1); e[1].color = (.055, .003, .018, 1)
t.links.new(geo.outputs["Position"], sep.inputs[0]); t.links.new(sep.outputs[2], rng.inputs[0])
t.links.new(rng.outputs[0], ramp.inputs[0]); t.links.new(ramp.outputs[0], b.inputs["Base Color"])

IRON, t, b = material("Dark iron", (.035, .03, .045), .9, .38)
nz = add(t, "ShaderNodeTexNoise", Scale=3.5, Detail=8.0); bumpy(t, b, nz.outputs[0], .25)
SILK, t, b = material("Silk wrap", (.050, .026, .115), 0, .55, 0, .10)
ATT = add(t, "ShaderNodeAttribute", attribute_name="weave"); bumpy(t, b, ATT.outputs["Fac"], .55, .06)
SKIN, t, b = material("Ray skin", (.90, .84, .70), 0, .42, .3)
vo = add(t, "ShaderNodeTexVoronoi", Scale=3.4); inv = add(t, "ShaderNodeMath", operation='SUBTRACT'); inv.inputs[0].default_value = 1
t.links.new(vo.outputs["Distance"], inv.inputs[1]); bumpy(t, b, inv.outputs[0], .8, .12)
CORD, *_ = material("Cord", (.085, .030, .200), 0, .5, 0, .10)
THREAD, *_ = material("Gold thread", (.80, .40, .09), .8, .35)

for m, gloss, wear, dye in ((GOLD, .6, .5, 0), (LACQUER, .85, .12, 1), (IRON, .35, .4, 0), (SILK, .08, .1, 0), (SKIN, .3, .1, 0),
                            (CORD, .12, .1, 0), (THREAD, .35, .2, 0)):
    m["gloss"], m["wear"], m["dye"] = gloss, wear, dye

# ---------------------------------------------------------------- sheath
RX, RZ = 1.86, 1.30
def sheath_r(y):
    k = 1 - .10 * max(0, (y - 10) / 23)
    return RX * k, RZ * k

prof = []
for y in np.linspace(1.4, 31.4, 420):
    rx, rz = sheath_r(y)
    # The upper part is carved into fine rings, the rest is polished flat.
    if 1.9 < y < 7.9:
        r = abs(math.sin(PI * (y - 1.9) / .5)) ** .55
        rx -= .15 * (1 - r); rz -= .15 * (1 - r)
    prof.append((y, rx, rz))
lathe("sheath", prof, LACQUER, 112, power=2.25)

def collar(name, y0, y1, out, mat=GOLD, r=.16, bump=None, seg=128):
    """A ring with rounded edges around the sheath or the grip."""
    rx, rz = sheath_r((y0 + y1) / 2); rx += out; rz += out
    p = []
    for k in range(7):
        a = PI / 2 * k / 6; p.append((y0 + r - r * math.cos(a), rx - r + r * math.sin(a), rz - r + r * math.sin(a)))
    n = max(2, int((y1 - y0) * 14))
    p += [(y, rx, rz) for y in np.linspace(y0 + r, y1 - r, n)[1:-1]]
    for k in range(7):
        a = PI / 2 * k / 6; p.append((y1 - r + r * math.sin(a), rx - r + r * math.cos(a), rz - r + r * math.cos(a)))
    return lathe(name, p, mat, seg, bump, 2.25)

collar("mouth", .15, 1.75, .30)
for i, y in enumerate((.42, 1.42)):
    collar(f"mouth line {i}", y - .11, y + .11, .38, IRON, .09)
collar("ring low", 7.95, 8.35, .22, r=.14)

# The end of the sheath: a gold cap with scrolls cut into it, closed by a dome.
def scroll(a, y):
    u, v = a / TAU * 10, (y - 30.7) / 1.35
    if abs(v) > 1: return 0
    x = (u % 1) - .5; w = v * .55 * (1 if int(u // 1) % 2 else -1)
    d = math.hypot(x, w); s = abs(((math.atan2(w, x) / TAU + d * 3.1) % 1) - .5) * 2
    return -.10 * max(0, 1 - s * 2.6) * min(1, (1 - abs(v)) * 6) * min(1, d * 9)
rx, rz = sheath_r(31)
cap = [(y, rx + .27, rz + .27) for y in np.linspace(29.0, 32.5, 76)]
cap = [(28.92, rx, rz), (28.94, rx + .2, rz + .2)] + cap
for k in range(1, 15):
    a = PI / 2 * k / 14.3; cap.append((32.5 + .95 * math.sin(a), (rx + .27) * math.cos(a) ** .55, (rz + .27) * math.cos(a) ** .55))
lathe("cap", cap, GOLD, 220, scroll, 2.25)
for i, y in enumerate((29.2, 32.2)):
    collar(f"cap line {i}", y - .16, y + .16, .42, r=.13)

# ---------------------------------------------------------------- blossoms on the lacquer
def on_sheath(u, y, h, face=1):
    rx, rz = sheath_r(y)
    a = PI / 2 - u / 1.72
    c, s = math.cos(a), math.sin(a)
    k = (abs(c) ** 2.25 + abs(s) ** 2.25) ** (-1 / 2.25)
    return (bow(y) + (rx + h) * c * k * face, y, (rz + h) * s * k * face)

def blossom(name, u, y, r, turn, face):
    rings, seg = 13, 100
    pts, f = [on_sheath(u, y, .10, face)], []
    for i in range(1, rings + 1):
        q = i / rings
        for j in range(seg):
            a = TAU * j / seg; p = ((a * 5 / TAU) % 1) - .5
            edge = (.52 + .48 * abs(math.cos(p * PI)) ** .5) * (1 - .13 * math.exp(-(p / .045) ** 2))
            d = r * q * edge
            h = .10 + .13 * abs(math.sin(PI * min(1, q * .96))) ** .6 * (.30 + .70 * abs(math.cos(p * PI)) ** .6) - .012 * math.exp(-(p / .03) ** 2) * q
            if q > .97: h = -.06
            pts.append(on_sheath(u + d * math.cos(a + turn), y + d * math.sin(a + turn), h, face))
    for j in range(seg): f.append((0, 1 + j, 1 + (j + 1) % seg))
    for i in range(rings - 1):
        for j in range(seg):
            a, b_ = 1 + i * seg + j, 1 + i * seg + (j + 1) % seg; f.append((a, b_, b_ + seg, a + seg))
    mesh(name, pts, f, GOLD, angle=60)
    for k in range(5):
        a = turn + TAU * (k + .5) / 5 + PI
        line = [on_sheath(u + r * q * math.cos(a), y + r * q * math.sin(a), .25, face) for q in np.linspace(.05, .42, 6)]
        tube(name + f" thread {k}", line, .028, IRON, 6)
        bead(name + f" bead {k}", line[-1], .055 * r + .03, GOLD)
    bead(name + " heart", on_sheath(u, y, .22, face), .15 * r, GOLD)

def bead(name, at, r, mat):
    pts = [(at[0] + r * math.sin(PI * i / 8) * math.cos(TAU * j / 12), at[1] + r * math.sin(PI * i / 8) * math.sin(TAU * j / 12),
            at[2] + r * math.cos(PI * i / 8)) for i in range(9) for j in range(12)]
    mesh(name, pts, grid(9, 12, wrap_c=True), mat)

def petal(name, u, y, r, turn, face):
    pts = []
    for i in range(9):
        q = i / 8; w = .52 * math.sin(PI * q ** .75) ** .8
        for j in range(7):
            s = (j / 6 - .5) * 2; d = r * (q - .5) * 2; e = r * w * s
            notch = .22 * r * max(0, q - .8) / .2 * (1 - abs(s))
            d -= notch
            h = -.05 if i in (0, 8) or j in (0, 6) else .11 - .04 * abs(s)
            pts.append(on_sheath(u + d * math.cos(turn) - e * math.sin(turn), y + d * math.sin(turn) + e * math.cos(turn), h, face))
    mesh(name, pts, grid(9, 7), GOLD, angle=60)

for face in (1, -1):
    s = "front" if face > 0 else "back"
    def sway(y): return .78 * math.sin((y - 11) * .46) * (1 - .25 * (y - 12) / 14)
    tube(f"branch {s}", [on_sheath(sway(y), y, .0, face) for y in np.linspace(13.2, 24.6, 90)],
         lambda q: .17 * (1 - .72 * q) + .025 * math.sin(q * 60) ** 8, GOLD, 10)
    for k, (y0, du, dy) in enumerate(((13.6, -1.2, 1.5), (17.4, 1.25, 1.2), (20.6, -1.15, 1.6), (23.0, .9, 1.3))):
        tube(f"twig {k} {s}", [on_sheath(sway(y0) + du * q ** .8, y0 + dy * q, .02, face) for q in np.linspace(0, 1, 16)],
             lambda q: .10 * (1 - .6 * q), GOLD, 8)
    for k, (u, y, r, a) in enumerate(((.35, 13.1, 1.22, .3), (-.85, 15.6, .88, 1.1), (.72, 17.0, 1.02, .8), (-.40, 19.6, 1.24, 2.0),
                                      (-.95, 22.4, .74, .2), (.62, 22.3, .94, 1.4))):
        blossom(f"blossom {k} {s}", u, y, r, a, face)
    for k, (u, y, r, a) in enumerate(((.55, 24.9, .42, .9), (-.55, 25.6, .36, 2.3), (.05, 26.9, .40, .4), (.85, 27.4, .30, 1.9), (-.75, 28.0, .28, 1.0))):
        petal(f"petal {k} {s}", u, y, r, a, face)

# ---------------------------------------------------------------- guard, seen as a halo: rays between two rings
def loop(r, n=160, lobes=0.0):
    return [((r + lobes * math.cos(4 * a)) * math.cos(a) * 1.03, (r + lobes * math.cos(4 * a)) * math.sin(a)) for a in np.linspace(0, TAU, n, False)]
def slot(a0, a1, r0, r1, n=16):
    c = [(r1 * math.cos(a), r1 * math.sin(a)) for a in np.linspace(a0, a1, n)]
    return c + [(r0 * math.cos(a), r0 * math.sin(a)) for a in np.linspace(a1, a0, n)]
def plate(name, loops, y, thick, bevel, mat):
    cu = bpy.data.curves.new(name, 'CURVE'); cu.dimensions = '2D'; cu.fill_mode = 'BOTH'
    cu.extrude = thick; cu.bevel_depth = bevel; cu.bevel_resolution = 3
    for l in loops:
        s = cu.splines.new('POLY'); s.points.add(len(l) - 1); s.use_cyclic_u = True
        for p, (u, v) in zip(s.points, l): p.co = (u, v, 0, 1)
    ob = bpy.data.objects.new(name, cu); scene.collection.objects.link(ob)
    ob.location = (bow(y), 0, -y); cu.materials.append(mat)
    dg = bpy.context.evaluated_depsgraph_get(); me = bpy.data.meshes.new_from_object(ob.evaluated_get(dg))
    ob2 = bpy.data.objects.new(name, me); ob2.location = ob.location; scene.collection.objects.link(ob2)
    bpy.data.objects.remove(ob); bpy.data.curves.remove(cu); me.name = name
    me.shade_smooth(); me.set_sharp_from_angle(angle=math.radians(35))
    return ob2
slots = []
for k in range(16):
    a = TAU * (k + .5) / 16; slots.append(slot(a - .125, a + .125, 2.45, 3.18 if k % 2 else 3.02))
plate("guard", [loop(3.72, lobes=.16)] + slots, -.35, .20, .08, IRON)
ring = lambda r, l: [(bow(-.35) + x, -.35, z) for x, z in loop(r, 260, l)]
tube("guard rim", ring(3.80, .17), .33, GOLD, 18, True, 1.0, (0, 1, 0))
for side in (-1, 1):
    tube(f"guard inner {side}", [(x, -.35 + side * .30, z) for x, y, z in ring(2.28, 0)], .10, GOLD, 10, True, 1, (0, 1, 0))
    for k in range(16):
        a = TAU * k / 16
        bead(f"guard stud {side} {k}", (bow(-.35) + 3.33 * math.cos(a) * 1.03, -.35 + side * .27, 3.33 * math.sin(a)), .13, GOLD)
collar("spacer top", -.95, -.62, .52, r=.12); collar("spacer low", -.08, .2, .52, r=.12)

# ---------------------------------------------------------------- grip
GX, GZ = 1.50, 1.04
def grip_r(y):
    k = 1 - .07 * math.sin(PI * (y + 14) / 12.6)
    return GX * k, GZ * k
lathe("ray skin", [(y, *grip_r(y)) for y in np.linspace(-14.2, -1.2, 60)], SKIN, 80, power=2.3)

def wrap(theta, y, h):
    rx, rz = grip_r(y); c, s = math.cos(theta), math.sin(theta)
    k = (abs(c) ** 2.3 + abs(s) ** 2.3) ** (-1 / 2.3)
    return np.array((bow(y) + (rx + h) * c * k, y, (rz + h) * s * k))
TOP, LOW, TURNS = -13.35, -2.15, 7
PITCH = (LOW - TOP) / TURNS
for strand in range(4):
    hand = 1 if strand % 2 else -1; start = PI / 2 + (PI if strand > 1 else 0)
    n, across = 620, 15
    pts, weave = [], []
    for i in range(n):
        q = TURNS * i / (n - 1); th = start + hand * PI * q
        # Flatter over the narrow edges, steeper over the two faces, like silk pulled tight.
        y = TOP + PITCH * (q - .085 * math.sin(TAU * q) * -1)
        near = math.cos(PI * q) ** 2
        over = hand * math.cos(PI * q)
        lift = .12 + .10 * over * near ** 1.5 + .05 * near ** 6
        half = .53 - .15 * near ** 2
        slope = .62
        for j in range(across):
            s = (j / (across - 1) - .5) * 2
            e = math.sqrt(max(0, 1 - abs(s) ** 5))
            yy = min(max(y + half * s, TOP - .5), LOW + .5)
            pts.append(wrap(th - hand * s * half * .25, yy, lift + .15 * e + .035 * math.cos(s * PI * 3.5) * e))
            weave.append(.5 + .5 * math.sin(i * 1.9 + (j % 2) * PI))
    base = len(pts)
    for i in range(n):
        for j in range(across): pts.append(tuple(np.asarray(pts[i * across + j]) * 1))
    # The underside only closes the ribbon.
    for i in range(n):
        q = TURNS * i / (n - 1)
        for j in range(across):
            p = np.asarray(pts[base + i * across + j]); cx = bow(p[1]); v = np.array((p[0] - cx, 0, p[2])); v /= np.linalg.norm(v)
            pts[base + i * across + j] = p - v * .13
    top = grid(n, across); low = [tuple(base + k for k in f[::-1]) for f in top]
    rim = []
    for i in range(n - 1):
        for j in (0, across - 1):
            a, b_ = i * across + j, (i + 1) * across + j; rim.append((a, b_, b_ + base, a + base))
    ob = mesh(f"wrap {strand}", pts, top + low + rim, SILK, angle=70)
    at = ob.data.attributes.new("weave", 'FLOAT', 'POINT'); at.data.foreach_set("value", weave + [.5] * base)

# A gold ornament lies under the wrap on each side, held by its crossings.
for face in (1, -1):
    y0 = TOP + PITCH * (3.5 if face > 0 else 2.5); rx, rz = grip_r(y0); pts = []
    for i in range(25):
        v = (i / 24 - .5) * 2
        for j in range(17):
            u = (j / 16 - .5) * 2; w = .50 * (1 - v * v) ** .5
            h = .20 * ((1 - v * v) * (1 - u * u)) ** .5 - .03 * (abs(math.sin(v * 9 + abs(u) * 3)) < .3)
            pts.append((bow(y0 + v) + u * w, y0 + v * 1.0, face * (rz * (1 - (u * w / rx) ** 2) ** .5 + h)))
    mesh(f"ornament {face}", pts, grid(25, 17), GOLD, angle=60)

def grip_collar(name, y0, y1, out, dome=0, bump=None):
    rx, rz = grip_r((y0 + y1) / 2); rx += out; rz += out; r = .16; p = []
    if dome:
        for k in range(15):
            a = PI / 2 * k / 14; p.append((y0 - dome * math.cos(a), max(.02, rx * math.sin(a) ** .5), max(.02, rz * math.sin(a) ** .5)))
    else:
        for k in range(6):
            a = PI / 2 * k / 5; p.append((y0 + r - r * math.cos(a), rx - r + r * math.sin(a), rz - r + r * math.sin(a)))
    p += [(y, rx, rz) for y in np.linspace(y0 + (0 if dome else r), y1 - r, int((y1 - y0) * 18) + 3)[1:-1]]
    for k in range(6):
        a = PI / 2 * k / 5; p.append((y1 - r + r * math.sin(a), rx - r + r * math.cos(a), rz - r + r * math.cos(a)))
    return lathe(name, p, GOLD, 200, bump, 2.3)
def engraved(mid, high):
    def f(a, y):
        v = (y - mid) / high
        if abs(v) > 1: return 0
        d = abs(math.sin(a * 6)) ; line = abs(v - .62 * math.sin(a * 6)) ; line2 = abs(v + .62 * math.sin(a * 6))
        return -.085 * max(0, 1 - min(line, line2) * 5)
    return f
grip_collar("pommel", -14.75, -13.45, .42, .55, engraved(-14.1, .55))
grip_collar("pommel line", -13.62, -13.34, .54)
grip_collar("grip collar", -2.05, -.9, .46, 0, engraved(-1.47, .42))
grip_collar("grip line", -2.2, -1.94, .56)

# ---------------------------------------------------------------- the cord around the sheath
def rope(name, path, r, closed=False, twist=1.7):
    P = np.asarray(path, float)
    T = (np.roll(P, -1, 0) - np.roll(P, 1, 0)) if closed else np.gradient(P, axis=0)
    T /= np.linalg.norm(T, axis=1, keepdims=True)
    L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))])
    turns = max(1, round(L[-1] * twist / TAU / r * .55)) * TAU / L[-1]
    ref = np.array([0, .3, 1.0]) if not closed else np.array([0, 1.0, 0])
    for k in range(3):
        out = []
        for i in range(len(P)):
            s = ref - T[i] * ref.dot(T[i]); s /= max(1e-9, np.linalg.norm(s)); b_ = np.cross(T[i], s)
            a = L[i] * turns + TAU * k / 3
            out.append(P[i] + .52 * r * (math.cos(a) * s + math.sin(a) * b_))
        tube(f"{name} strand {k}", out, r * .56, THREAD if k == 0 else CORD, 9, False, 1, (.2, 1, .1))
def around(y, h, n=300, a0=0, a1=TAU, slant=0):
    out = []
    for a in np.linspace(a0, a1, n):
        yy = y + slant * (a - a0) / TAU; rx, rz = sheath_r(yy); c, s = math.cos(a), math.sin(a)
        k = (abs(c) ** 2.25 + abs(s) ** 2.25) ** (-1 / 2.25)
        out.append((bow(yy) + (rx + h) * c * k, yy, (rz + h) * s * k))
    return out
rope("cord", around(8.72, .27, 1300, -PI / 2, -PI / 2 + TAU * 4, .66), .33)
rx, rz = sheath_r(9.9)
knot = []
for a in np.linspace(0, TAU, 420):
    knot.append((bow(9.9) + .43 * (math.sin(a) + 2 * math.sin(2 * a)), 9.95 - .43 * (math.cos(a) - 2 * math.cos(2 * a)), rz + .92 - .24 * math.sin(3 * a)))
rope("knot", knot, .29)

PIECES = [("katana", [o for o in scene.collection.all_objects], dict(quads=1500, sharp=10.0, voxel=.16, reach=.4))]

# The same pair as in the game: crossed on the back, one of them mirrored.
PAIR = "Halation - Katana pair"
two = bpy.data.scenes.get(PAIR) or bpy.data.scenes.new(PAIR)
for o in list(two.collection.all_objects): bpy.data.objects.remove(o, do_unlink=True)
from mathutils import Matrix
for side in (-1, 1):
    turn = Matrix.Translation((0, 3.2 if side > 0 else 0, 0)) @ Matrix.Rotation(math.radians(46 * side), 4, 'Y') @ Matrix.Diagonal((side, 1, 1, 1)) @ Matrix.Translation((0, 0, 9))
    for o in scene.collection.all_objects:
        c = bpy.data.objects.new(o.name + (" L" if side < 0 else " R"), o.data); two.collection.objects.link(c)
        c.matrix_world = turn @ Matrix.Translation(o.location)
tris = sum(sum(len(p.vertices) - 2 for p in o.data.polygons) for o in scene.collection.all_objects if o.type == 'MESH')
P = np.array([o.matrix_world @ v.co for o in scene.collection.all_objects if o.type == 'MESH' for v in o.data.vertices])
result = {"objects": len(scene.collection.all_objects), "triangles": tris, "low": P.min(0).round(2).tolist(), "high": P.max(0).round(2).tolist()}
