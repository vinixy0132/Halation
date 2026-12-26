"""What the knives are made with. Measure and directions are those of KnifeModel.java: x from the edge to the back, y from
the handle to the tip, z out of the flat side. A knife is about 130 long."""
import bpy, math
import numpy as np
import bake, kit
from kit import PI, TAU, grid, smooth, length

# What a surface is made of. The mod gives each its colour, which depends on the skin.
BLADE, EDGE, METAL, GRIP, ACCENT, STEEL, DARK = range(7)
LOOKS = {BLADE: (0x9BA3AE, 1, .24), EDGE: (0xE6EAF0, 1, .12), METAL: (0x767E8B, 1, .32), GRIP: (0x24262D, 0, .6),
         ACCENT: (0xB0302E, .5, .4), STEEL: (0xC4CAD2, 1, .2), DARK: (0x0C0D11, .2, .6)}


def stuff(name, kind, gloss=.25, wear=.3, streak=0.0, size=(1, 1, 1), scale=3.0, grain=0.0, level=.5):
    """level: how light it is, .5 being the plain colour. streak: how much fine lines lighten and darken it. size stretches them along x, y or z. grain: small dents."""
    old = bpy.data.materials.get(name)
    if old:
        bpy.data.materials.remove(old)
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    t = m.node_tree
    b = next(n for n in t.nodes if n.type == 'BSDF_PRINCIPLED')
    color, metal, rough = LOOKS[kind]
    b.inputs["Base Color"].default_value = kit.srgb(color)
    b.inputs["Metallic"].default_value = metal
    b.inputs["Roughness"].default_value = rough
    m["stuff"], m["gloss"], m["wear"] = kind, gloss, wear
    tone = t.nodes.new("ShaderNodeMapRange")
    tone.name = "tone"
    tone.inputs[0].default_value = .5
    tone.inputs[1].default_value, tone.inputs[2].default_value = .25, .75
    tone.inputs[3].default_value, tone.inputs[4].default_value = level - streak, level + streak
    # Pictures of the detailed parts show it as well.
    shown = t.nodes.new("ShaderNodeVectorMath")
    shown.operation = 'SCALE'
    shown.inputs[0].default_value = kit.srgb(color)[:3]
    double = t.nodes.new("ShaderNodeMath")
    double.operation = 'MULTIPLY'
    double.inputs[1].default_value = 2
    t.links.new(tone.outputs[0], double.inputs[0])
    t.links.new(double.outputs[0], shown.inputs["Scale"])
    t.links.new(shown.outputs[0], b.inputs["Base Color"])
    if streak or grain:
        where = t.nodes.new("ShaderNodeNewGeometry").outputs["Position"]
        v = t.nodes.new("ShaderNodeVectorMath")
        v.operation = 'MULTIPLY'
        t.links.new(where, v.inputs[0])
        v.inputs[1].default_value = (size[0], size[2], size[1])
        n = t.nodes.new("ShaderNodeTexNoise")
        n.inputs["Scale"].default_value = scale
        n.inputs["Detail"].default_value = 4
        t.links.new(v.outputs[0], n.inputs["Vector"])
        if streak:
            t.links.new(n.outputs[0], tone.inputs[0])
        if grain:
            u = t.nodes.new("ShaderNodeBump")
            u.inputs["Strength"].default_value = grain
            u.inputs["Distance"].default_value = .4
            t.links.new(n.outputs[0], u.inputs["Height"])
            t.links.new(u.outputs["Normal"], b.inputs["Normal"])
    return m


def mesh(name, pts, faces, mat, angle=30):
    p = np.asarray(pts, float)
    return kit.mesh(name, np.column_stack([p[:, 0], -p[:, 1], -p[:, 2]]), faces, mat, angle)


def volume(name, form, low, high, step, mat, angle=35):
    """A solid from a rule in the knife's own directions."""
    (x0, y0, z0), (x1, y1, z1) = low, high
    return kit.volume(name, lambda x, y, z: form(x, -y, -z), (x0, -y1, -z1), (x1, -y0, -z0), step, mat, angle)


# ---- flat shapes: distances, below zero inside

def bar(x, y, x0, y0, x1, y1, r):
    """A line with round ends."""
    dx, dy = x1 - x0, y1 - y0
    t = np.clip(((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy), 0, 1)
    return np.hypot(x - x0 - dx * t, y - y0 - dy * t) - r


def box(x, y, cx, cy, w, h, r=0.0):
    a, b = np.abs(x - cx) - w + r, np.abs(y - cy) - h + r
    return np.hypot(np.maximum(a, 0), np.maximum(b, 0)) + np.minimum(np.maximum(a, b), 0) - r


def star(x, y, r, deep, n=6):
    """The hole for a screwdriver with six round teeth."""
    return np.hypot(x, y) - r - deep * np.cos(n * np.arctan2(y, x))


def slab(d, z, z0, z1, c=.4):
    """A flat shape d made thick from z0 to z1, with both rims cut off by c."""
    h = np.abs(z - (z0 + z1) / 2) - (z1 - z0) / 2
    return np.maximum(np.maximum(d, h), (d + h + c) * .7071)


def rounded(x, y, w, r):
    """The end of a bar that is w wide to each side and ends at y = r, with corners as round as r."""
    return np.hypot(np.maximum(np.abs(x) - w + r, 0), np.maximum(y, 0)) - r


def both(a, b, k):
    """Where a and b meet, with a round corner between them."""
    return -kit.melt(-a, -b, k)


def oval(x, z, w, t, p=2.4):
    """The outline of a handle cut through, w and t to each side. A larger p makes it more square."""
    r = (np.abs(x / w) ** p + np.abs(z / t) ** p) ** (1 / p)
    return (r - 1) * np.minimum(w, t) * .92


def dome(d, a, low, top, r, p=2.0):
    """A flat shape d from low to top, whose upper rim is round over a width of r."""
    h = low + (top - low) * (1 - np.clip((d + r) / r, 0, 1) ** p) ** (1 / p)
    return np.maximum(np.maximum((a - h) * .8, d), low - a)


def line(f, deep, wide):
    """A groove with soft sides where f is zero."""
    return deep * np.cos(np.clip(np.abs(f) / wide, 0, 1) * PI / 2) ** 2


def etch(ob, mat, inside):
    """Gives the flat sides another material where the rule for x and y is below zero."""
    me = ob.data
    n = len(me.polygons)
    c, w = np.empty(n * 3), np.empty(n * 3)
    me.polygons.foreach_get("center", c)
    me.polygons.foreach_get("normal", w)
    c, w = c.reshape(-1, 3), w.reshape(-1, 3)
    old = np.empty(n, int)
    me.polygons.foreach_get("material_index", old)
    me.materials.append(mat)
    hit = (np.abs(w[:, 1]) > .8) & (inside(c[:, 0], c[:, 2]) < 0)
    me.polygons.foreach_set("material_index", np.where(hit, len(me.materials) - 1, old))
    return ob


def mark(cx, cy, size):
    """The mark, upright when the tip points up as it does in the hand."""
    return lambda x, y: cat((x - cx) / size, (y - cy) / size) * size


def cut(a, b, c=0.0):
    """a without b. c cuts off the rim between them."""
    out = np.maximum(a, -b)
    return np.maximum(out, (a - b + c) * .7071) if c else out


def cat(x, y):
    """The mark of the client: a cat's head under a ring of light. About 6 high and 4 wide."""
    a = np.abs(x)
    head = np.hypot(x / 1.3, y + .55) - 1.45
    # Each ear is a corner between two straight lines.
    ears = np.maximum(np.maximum((a - 1.92) * .97 + (y - .2) * .16, (y - 1.95) * .75 - (a - 1.62) * .66), -y - .4)
    ears = np.maximum(ears, (.35 - a) * .5 + (y - .75) * .8)
    halo = np.abs(np.hypot(x / 1.05, (y - 3.05) * 2.4) - 1.75) / 1.7 - .2
    eyes = np.hypot((a - .8) * .8, y + .5) - .42
    return np.minimum(np.maximum(np.minimum(head, ears), -eyes), halo)


# ---- blades

class Blade:
    """edge and back: rows of y and x, the same as in the mod. thick: half its thickness."""

    def __init__(self, edge, back, thick, sharp, twin=False, swedge=None, notches=(), teeth=None, bevel=1.15, high=None, groove=None,
                 mark=None, holes=(), ridge=0.0):
        self.edge, self.back = np.asarray(edge, float), np.asarray(back, float)
        self.thick, self.sharp, self.twin, self.swedge, self.notches, self.teeth = thick, sharp, twin, swedge, notches, teeth
        self.bevel, self.high, self.groove, self.mark, self.holes, self.ridge = bevel, high or (.5 if twin else .52), groove, mark, holes, ridge
        self.low, self.tip = self.edge[0][0], self.edge[-1][0]

    @staticmethod
    def line(p, at):
        """The same soft line as KnifeModel.curve."""
        at = np.asarray(at, float)
        i = np.clip(np.searchsorted(p[:, 0], at, 'left') - 1, 0, len(p) - 2)
        k = np.arange(len(p))
        a, b = np.maximum(0, k - 1), np.minimum(len(p) - 1, k + 1)
        slope = (p[b, 1] - p[a, 1]) / (p[b, 0] - p[a, 0])
        h = p[i + 1, 0] - p[i, 0]
        s = np.clip((at - p[i, 0]) / h, 0, 1)
        return (p[i, 1] * (1 + 2 * s) * (1 - s) ** 2 + slope[i] * h * s * (1 - s) ** 2 + p[i + 1, 1] * s * s * (3 - 2 * s)
                + slope[i + 1] * h * s * s * (s - 1))

    def sides(self, y, fine=True):
        e, b = self.line(self.edge, y), self.line(self.back, y)
        if fine:
            for lo, hi, every, deep in self.notches:
                f = ((y - lo) / every) % 1
                b = b - np.where((y > lo) & (y < hi), deep * np.clip(1.6 * np.sin(f * PI), 0, 1), 0)
        if self.teeth:
            lo, hi, every, deep = self.teeth
            f = ((y - lo) / every) % 1
            b = b - np.where((y > lo) & (y < hi), deep * np.where(f < .62, f / .62, (1 - f) / .38), 0)
        return e, b

    def half(self, x, y, fine=True):
        """How thick it is on one side of the middle at each place."""
        # What is cut into the back leaves the ground surfaces and the groove alone.
        b = self.sides(y, fine)[1]
        e, whole = self.line(self.edge, y), self.line(self.back, y)
        wide = np.maximum(whole - e, 1e-3)
        t = self.thick * (1 - .62 * smooth(self.tip * .55, self.tip, y))
        lip = np.minimum(self.bevel, wide * .24)
        behind = np.minimum(.30, t * .5)
        # The grind starts in a round step in front of the handle.
        side = np.minimum(x - e, whole - x) if self.twin else x - e
        ground = smooth(self.sharp - .2, self.sharp + 2.6, y - .22 * side)
        rise = np.maximum(wide * self.high - lip, .05)

        def cutting(a):
            up = np.clip((a - lip) / rise, 0, 1)
            if self.ridge:
                up = up ** (1 - self.ridge)
            return np.where(a < lip, behind * np.clip(a / np.maximum(lip, 1e-6), 0, 1), behind + (t - behind) * up)
        z = t + (cutting(x - e) - t) * ground
        if self.twin:
            z = np.minimum(z, t + (cutting(whole - x) - t) * ground)
        else:
            z = np.minimum(z, .42 * t + (b - x) * .9)
            if self.swedge:
                # The back is ground towards the tip as well, but not sharp.
                s = smooth(self.swedge, self.swedge + 5, y + .5 * (whole - x))
                w = np.minimum(3.4, wide * .34) * smooth(self.swedge - 1, self.swedge + 9, y) + .3
                z = np.minimum(z, t + (behind * .7 + (t - behind * .7) * np.clip((whole - x) / w, 0, 1) - t) * s)
        z = np.where(y < self.sharp + 3, np.minimum(z, .42 * t + side * .9 + 9 * ground), z)
        if self.groove:
            lo, hi, at, r, deep = self.groove
            mid = e + wide * at if np.isscalar(at) else at(y)
            d = np.hypot(x - mid, y - np.clip(y, lo + r, hi - r)) / r
            if fine:
                z = z - deep * np.clip(1 - d * d, 0, 1) ** .8
        return np.maximum(z, .012)

    def zones(self, x, y):
        """Which part of the blade a place belongs to: 0 flat, 1 edge, 2 ground, 3 ground back, 4 mark."""
        e, b = self.line(self.edge, y), self.line(self.back, y)
        wide = np.maximum(b - e, 1e-3)
        lip = np.minimum(self.bevel, wide * .24)
        a = np.minimum(x - e, b - x) if self.twin else x - e
        out = np.where((a < wide * self.high) & (y - .22 * a > self.sharp + 1.2), 2, 0)
        if self.swedge:
            w = np.minimum(3.4, wide * .34) * smooth(self.swedge - 1, self.swedge + 9, y) + .3
            out = np.where((b - x < w) & (y + .5 * (b - x) > self.swedge + 2.5), 3, out)
        out = np.where((a < lip) & (y > self.sharp + 1.3), 1, out)
        if self.mark:
            out = np.where(mark(*self.mark)(x, y) < 0, 4, out)
        return out

    def rows(self, n, across, fine=True):
        """Places on the blade: at each y the same number of points from the edge to the back. n: how many, or where."""
        across = np.linspace(0, 1, across)[1:-1] if np.isscalar(across) else across
        if np.isscalar(n):
            y = np.linspace(0, 1, n)
            y = self.low + (self.tip - self.low) * (y + .12 * np.sin(PI * 2 * y) / TAU)
        else:
            y = np.asarray(n, float)
        real = self.sides(y, fine)[1]
        e, b = self.line(self.edge, y), self.line(self.back, y)
        lip = np.minimum(self.bevel, (b - e) * .24)
        if self.twin:
            w = np.concatenate([[0, .5, 1], 1 + across, [2, 2.5, 3]])
            x = np.where(w <= 1, e[:, None] + lip[:, None] * w, np.where(w >= 2, b[:, None] - lip[:, None] * (3 - w),
                                                                         (e + lip)[:, None] + (b - e - 2 * lip)[:, None] * (w - 1)))
        else:
            w = np.concatenate([[0, .5, 1], 1 + across, [2]])
            x = np.where(w <= 1, e[:, None] + lip[:, None] * w, (e + lip)[:, None] + (b - e - lip)[:, None] * (w - 1))
            # Only the last part gives way to notches and teeth.
            x = x + (real - b)[:, None] * np.clip((w - 1.72) / .28, 0, 1)
        return x, np.repeat(y[:, None], x.shape[1], 1), w

    def light(self, name, mats, place=None, also=()):
        """The light model: rows are close together where the grind starts, and columns where it ends."""
        s = self.sharp
        y = [*np.linspace(self.low, s - 1, max(3, math.ceil((s - 1 - self.low) / 3.5))), *np.arange(s - .2, s + 5.2, .75)]
        t = np.linspace(0, 1, max(12, round((self.tip - s) / 2.3)))
        y += [k for k in s + 6 + (self.tip - s - 6) * (1 - (1 - t) ** 1.3) if not any(abs(k - a) < .5 for a in also)] + list(also)
        middle = (s + self.tip) / 2
        wide = self.line(self.back, middle) - self.line(self.edge, middle)
        lip = min(self.bevel, wide * .24)
        b = (wide * self.high - lip) / (wide - lip * (2 if self.twin else 1))
        t = [b * .5, b - .035, b + .035]
        t += [1 - k for k in reversed(t)] if self.twin else [b + (1 - b) * .4, b + (1 - b) * .72]
        return self.build(name, mats, np.array(sorted(y)), np.array(t), False, place)

    def build(self, name, mats, n=700, across=230, fine=True, place=None):
        """The detailed blade, or with few rows its light model. place bends it into its real form."""
        x, y, w = self.rows(n, across, fine)
        z = self.half(x, y, fine)
        rows, cols = x.shape
        front = np.stack([x, y, z], 2).reshape(-1, 3)
        back = front * (1, 1, -1)
        one = np.array(grid(rows, cols))
        two = one[:, ::-1] + rows * cols
        ends = []
        a = np.arange(rows)
        for c in (0, cols - 1):
            f, g = a * cols + c, a * cols + c + rows * cols
            ends.append(np.column_stack([f[:-1], f[1:], g[1:], g[:-1]]))
        for r in (0, rows - 1):
            f = r * cols + np.arange(cols)
            g = f + rows * cols
            ends.append(np.column_stack([f[:-1], f[1:], g[1:], g[:-1]]))
        faces = np.concatenate([one, two] + ends)
        pts = np.concatenate([front, back])
        if place:
            pts = place(pts)
        ob = mesh(name, pts, faces.tolist(), mats[0], 24 if fine else 30)
        for m in mats[1:]:
            ob.data.materials.append(m)
        zone = self.zones(x.reshape(-1)[one].mean(1), y.reshape(-1)[one].mean(1))
        zone = np.concatenate([zone, zone, np.zeros(sum(len(k) for k in ends), int)])
        ob.data.polygons.foreach_set("material_index", np.minimum(zone, len(mats) - 1))
        return ob


# ---- light models that are put together from rings

def loft(name, rings, mat):
    """Joins rings with the same number of points, one after the other, and closes both ends."""
    return mesh(name, np.concatenate(rings), grid(len(rings), len(rings[0]), wrap_c=True, caps=True), mat)


def turned(y, w, t=None, x=0.0, p=2.0, seg=24):
    """A ring around the handle at y, w wide to each side and t deep."""
    a = np.linspace(0, TAU, seg, False)
    c, s = np.cos(a), np.sin(a)
    r = (np.abs(c) ** p + np.abs(s) ** p) ** (-1 / p)
    return np.column_stack([x + w * r * c, np.full(seg, float(y)), (w if t is None else t) * r * s])


def band(low, high, w, t, x=0.0, p=2.0, c=.25, seg=24):
    """The rings of a short sleeve with its rims cut off."""
    return [turned(y, w - k, t - k, x, p, seg) for y, k in ((low, c), (low + c, 0), (high - c, 0), (high, c))]


def plank(name, outline, z, c, mat):
    """A flat piece with the outline and its rims cut off. outline: corners, one after the other."""
    o = np.asarray(outline, float)
    along = np.roll(o, -1, 0) - np.roll(o, 1, 0)
    out = np.column_stack([along[:, 1], -along[:, 0]]) / np.maximum(np.linalg.norm(along, axis=1), 1e-9)[:, None]
    turn = np.sign(np.sum(o[:, 0] * np.roll(o[:, 1], -1) - np.roll(o[:, 0], -1) * o[:, 1]))
    inner = o - out * turn * c
    return loft(name, [np.column_stack([q, np.full(len(o), h)]) for q, h in ((inner, -z), (o, c - z), (o, z - c), (inner, z))], mat)


def capsule(x0, y0, x1, y1, r, n=5):
    """The outline of a line with round ends."""
    a = math.atan2(y1 - y0, x1 - x0)
    ends = [(x1, y1, a + k) for k in np.linspace(-PI / 2, PI / 2, n)] + [(x0, y0, a + PI + k) for k in np.linspace(-PI / 2, PI / 2, n)]
    return [(x + r * math.cos(k), y + r * math.sin(k)) for x, y, k in ends]


def corners(cx, cy, w, h, r, n=3):
    """The outline of a box with round corners."""
    return [(cx + sx * (w - r) + r * math.cos(a + k), cy + sy * (h - r) + r * math.sin(a + k))
            for sx, sy, a in ((1, 1, 0), (-1, 1, PI / 2), (-1, -1, PI), (1, -1, PI * 1.5)) for k in np.linspace(0, PI / 2, n)]


def hoop(name, x, y, inner, outer, z, c, mat, seg=40, lying=False):
    """A flat ring. lying: around the handle's own direction instead of the flat side's."""
    cut = [(inner, -z + c), (inner, z - c), (inner + c, z), (outer - c, z), (outer, z - c), (outer, c - z), (outer - c, -z), (inner + c, -z)]
    a = np.linspace(0, TAU, seg, False)
    if lying:
        pts = np.concatenate([np.column_stack([x + r * np.cos(a), np.full(seg, y + h), -r * np.sin(a)]) for r, h in cut])
    else:
        pts = np.concatenate([np.column_stack([x + r * np.cos(a), y + r * np.sin(a), np.full(seg, h)]) for r, h in cut])
    return mesh(name, pts, grid(len(cut), seg, wrap_r=True, wrap_c=True), mat)


def fewer(ob, quads):
    """Takes corners out of a volume where they are missed least."""
    count = sum(len(p.vertices) - 2 for p in ob.data.polygons)
    if count > quads * 2:
        bake.modify(ob, 'DECIMATE', ratio=quads * 2 / count)
    return ob


# ---- small parts

def screw(name, x, y, z, r, mats, side=1, high=.55, drive=.46, ring=None):
    """A round head with six teeth cut into it. z: where the surface is that it sits on."""
    out = []

    def head(a, b, c):
        c = (c - z * side) * side
        d = np.hypot(a - x, b - y)
        h = np.maximum(np.maximum(d - r, c - high), (d - r + c - high + .34) * .7071)
        h = np.maximum(h, -c - .5)
        return np.maximum(h, -np.maximum(star(a - x, b - y, r * drive, r * .085), high - .42 - c))
    pad = r + .6
    lo, hi = sorted(((z - .8) * side, (z + high + .4) * side))
    out.append(volume(name, head, (x - pad, y - pad, lo), (x + pad, y + pad, hi), .06, mats[0]))
    if ring:
        lo, hi = sorted(((z - .5) * side, (z + .6) * side))
        out.append(volume(name + " ring", lambda a, b, c: slab(np.abs(np.hypot(a - x, b - y) - r - ring / 2) - ring / 2, c * side, z - .3, z + .22, .12),
                          (x - pad - ring, y - pad - ring, lo), (x + pad + ring, y + pad + ring, hi), .07, mats[1]))
    return out


def button(name, x, y, z, r, mat, side=1, high=.55, seg=18):
    """The light model of a screw: a flat round head."""
    pts, a = [], np.linspace(0, TAU, seg, False)
    for k, h in ((r, -.3), (r, high - .26), (r - .26, high)):
        pts.append(np.column_stack([x + k * np.cos(a), y + k * np.sin(a), np.full(seg, (z + h) * side)]))
    return mesh(name, np.concatenate(pts), grid(3, seg, wrap_c=True) + [tuple(range(seg * 2, seg * 3))], mat)
