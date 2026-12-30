"""New capes, 160 x 256, drawn at four times that size and made smaller."""
import gzip
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H, F = 160, 256, 4
rng = np.random.default_rng(12)
X, Y = np.meshgrid((np.arange(W * F) + .5) / F, (np.arange(H * F) + .5) / F)


def load(path):
    """The colours of a cape that is in the mod already."""
    with open(path, 'rb') as f:
        d = np.frombuffer(gzip.decompress(f.read()), np.uint8).reshape(4, -1)
    return np.cumsum(d, 1, dtype=np.uint8).T.reshape(H, W, 4)


def noise(size, seed, octaves=4):
    """Soft noise from 0 to 1."""
    r = np.random.default_rng(seed)
    out, total = np.zeros((H * F, W * F)), 0
    for o in range(octaves):
        n = max(2, int(H / size * 2 ** o)), max(2, int(W / size * 2 ** o))
        a = Image.fromarray((r.random(n) * 255).astype(np.uint8)).resize((W * F, H * F), Image.BICUBIC)
        out += np.asarray(a) / 255 / 2 ** o
        total += 1 / 2 ** o
    return out / total


def mix(a, b, k):
    k = np.clip(k, 0, 1)[..., None] if np.ndim(k) else k
    return a * (1 - k) + b * k


def col(h):
    return np.array([h >> 16 & 255, h >> 8 & 255, h & 255]) / 255


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def paint(draw):
    """What draw does on a grey picture, as numbers from 0 to 1."""
    im = Image.new('L', (W * F, H * F))
    draw(ImageDraw.Draw(im))
    return np.asarray(im) / 255


def blur(a, r):
    return np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(r * F))) / 255


def ribbon(d, line, wide, fill=255):
    """A stroke that gets thinner. line and wide have one entry for each step."""
    p = np.array(line, float)
    t = np.gradient(p, axis=0)
    n = np.stack([-t[:, 1], t[:, 0]], 1)
    n /= np.maximum(1e-6, np.linalg.norm(n, axis=1, keepdims=True))
    w = np.array(wide)[:, None]
    d.polygon([tuple(q * F) for q in np.vstack([p + n * w, (p - n * w)[::-1]])], fill=fill)


def bezier(*p, n=60):
    p = np.array(p, float)
    t = np.linspace(0, 1, n)[:, None]
    while len(p.shape) == 2 or len(p) > 1:
        if len(p.shape) == 2:
            p = p[:, None, :] * np.ones((1, n, 1))
        p = p[:-1] * (1 - t) + p[1:] * t
    return p[0]


def depth(on, most):
    """How far each place of a shape is from its rim, up to a limit."""
    d = np.where(on, most ** 2, 0).astype(np.float32)
    for axis in (0, 1):
        best = d.copy()
        for k in range(1, most + 1):
            best = np.minimum(best, np.minimum(np.roll(d, k, axis), np.roll(d, -k, axis)) + k * k)
        d = best
    return np.sqrt(d)


def soften(a, r):
    k = np.arange(-int(3 * r), int(3 * r) + 1)
    w = np.exp(-k ** 2 / (2 * r * r)); w /= w.sum()
    for axis in (0, 1):
        a = sum(np.roll(a, int(i), axis) * v for i, v in zip(k, w))
    return a


def lily():
    """Red spider lilies at night."""
    im = mix(col(0x050407), col(0x1A060C), smooth(20, 230, Y + 30 * (noise(60, 1) - .5)))
    im = im + .012 * (noise(2, 5, 1)[..., None] - .5)

    def flower(im, cx, cy, size, seed, dim, foot):
        r = np.random.default_rng(seed)
        glow = np.exp(-(((X - cx) / (52 * size)) ** 2 + ((Y - cy) / (46 * size)) ** 2))
        im = im + (glow * .34 * dim)[..., None] * col(0xFF1E36)
        stem = bezier((cx, cy), (cx + 5, cy + 60), foot, (foot[0], 262))
        m = paint(lambda d: ribbon(d, stem, np.linspace(1.5, 2.3, 60) * size ** .5))
        im = mix(im, col(0x27402A) * dim, m)
        im = mix(im, col(0x5E8A52) * dim, paint(lambda d: ribbon(d, stem - [.6, 0], np.full(60, .45))))
        angles = np.r_[np.linspace(-118, 118, 9), np.linspace(-72, 72, 6)]
        for k, a in enumerate(angles):
            a = np.radians(a + r.uniform(-6, 6))
            long = size * r.uniform(40, 50) * (1 if k < 9 else .72)
            side, up = np.sin(a), np.cos(a)
            tip = np.array([cx + side * long * 1.12, cy - up * long * .62 - 4 * size])
            hook = tip + np.array([np.sign(side + .001) * 9 * size, (15 + 9 * abs(side)) * size])
            line = bezier((cx, cy), (cx + side * long * .30, cy - up * long * .75 - 9 * size), tip + [side * 4, -10 * size], hook, n=70)
            t = np.linspace(0, 1, 70)
            # The edges of a petal are wavy.
            wide = size * (3.5 if k < 9 else 3.0) * np.sin(np.pi * np.clip(t * .93 + .05, 0, 1)) ** .75 * (1 + .13 * np.sin(t * 34 + k)) + .1
            body = paint(lambda d: ribbon(d, line, wide))
            edge = paint(lambda d: ribbon(d, line, wide * .62))
            core = paint(lambda d: ribbon(d, line, np.full(70, .42 * size)))
            far = np.clip(np.hypot(X - cx, Y - cy) / (long * 1.1), 0, 1)
            c = mix(col(0x7A0416), col(0xF01B34), far ** .7) * dim
            im = im * (1 - .55 * blur(body, .9)[..., None])
            im = mix(im, np.minimum(1, c * 1.0 + .22 * dim * (far ** 2)[..., None]), body)
            im = mix(im, c * .78, edge * .8)
            im = mix(im, np.minimum(1, c + .25 * dim), core * .75)
        for k, a in enumerate(np.linspace(-98, 98, 13)):
            a = np.radians(a + r.uniform(-4, 4))
            long = size * r.uniform(60, 70)
            tip = np.array([cx + np.sin(a) * long * .98, cy - np.cos(a) * long * .92 - 5 * size])
            line = bezier((cx, cy), (cx + np.sin(a) * long * .62, cy + 5 - np.cos(a) * long * .20), tip + [np.sin(a) * 8, 16 * size], tip)
            im = mix(im, col(0xFF6A6E) * dim, paint(lambda d: ribbon(d, line, np.linspace(.62, .34, 60) * size ** .5)))
            im = mix(im, col(0xFFE3B8) * dim, paint(lambda d: d.ellipse([(tip[0] - 1.5 * size) * F, (tip[1] - 1.0 * size) * F, (tip[0] + 1.5 * size) * F, (tip[1] + 1.0 * size) * F], fill=255)))
        return im
    im = flower(im, 128, 142, .52, 4, .42, (122, 200))
    im = flower(im, 30, 168, .60, 9, .55, (40, 215))
    im = flower(im, 80, 92, 1.12, 2, 1, (76, 190))
    for _ in range(16):
        x, y, s = rng.uniform(8, 152), rng.uniform(120, 250), rng.uniform(.6, 1.5)
        im = mix(im, col(0xE0263C), paint(lambda d: d.ellipse([(x - s * 1.6) * F, (y - s * .7) * F, (x + s * 1.6) * F, (y + s * .7) * F], fill=int(rng.uniform(70, 230)))))
    return im


def torii():
    """Ink on paper: a gate in the mist in front of a red sun."""
    fibre = noise(3, 21, 2) * .5 + noise(40, 22) * .5
    im = mix(col(0xE4DACA), col(0xF6F0E4), fibre) - .10 * smooth(60, 130, np.hypot(X - 80, (Y - 128) * .62))[..., None]
    rough = noise(5, 23, 4)
    d = np.hypot(X - 80, Y - 86) - 45 + 5 * (rough - .5)
    streak = np.asarray(Image.fromarray((np.random.default_rng(3).random((H * F // 5, 6)) * 255).astype(np.uint8)).resize((W * F, H * F), Image.BICUBIC)) / 255
    dry = smooth(.70, .55, streak + .55 * smooth(-14, 2, d) * rough * 1.4)
    im = mix(im, mix(col(0xB3121D), col(0xDF2C2A), rough), smooth(.6, -.6, d) * (.62 + .38 * dry))
    for level, tall, dark, seed in ((172, 46, .20, 31), (190, 36, .36, 32), (207, 24, .58, 33)):
        ridge = level - tall * (noise(46, seed, 5)[0] - .35)[None, :] * 1.3
        wash = smooth(-.6, .8, Y - ridge) * np.clip(1 - (Y - ridge) / 46, 0, 1) ** 1.2
        im = mix(im, col(0x23262E), wash * dark * (.8 + .4 * (rough - .5)))
        im = mix(im, col(0xF2ECE0), smooth(level + 2, level + 34, Y) * .5)
    ink = np.zeros_like(X)
    wob = 1.5 * (noise(7, 41, 3) - .5)
    def bar(x0, x1, y, h, curve=0., taper=0.):
        yy = y + curve * ((X - 80) / 60) ** 2
        s = np.maximum(np.maximum(x0 - X, X - x1) + taper * (Y - yy), np.abs(Y - yy) - h) + wob * .7
        return smooth(.35, -.35, s)
    ink = np.maximum(ink, bar(22, 138, 117, 5.0, -7, .5))
    ink = np.maximum(ink, bar(29, 131, 127, 2.6, -5))
    ink = np.maximum(ink, bar(33, 127, 147, 3.0))
    ink = np.maximum(ink, bar(76, 84, 137, 9))
    for side in (-1, 1):
        cx = 80 + side * (34 + (Y - 130) * .055)
        s = np.maximum(np.abs(X - cx) - 4.2 - (Y > 214) * 1.6, np.maximum(125 - Y, Y - 224)) + wob
        ink = np.maximum(ink, smooth(.35, -.35, s))
    bare = smooth(.74, .60, noise(2.4, 44, 2) * .6 + np.asarray(streak) * .4)
    im = mix(im, col(0x121318), ink * (.72 + .28 * bare))
    im = mix(im, col(0x3A3D47), ink * smooth(3, -3, X - 80 - np.sign(X - 80) * 31) * .25)
    water = smooth(222, 226, Y)
    im = mix(im, col(0xD8D0C2), water * .5)
    for _ in range(26):
        y = rng.uniform(226, 252)
        x, l = rng.uniform(0, 150), rng.uniform(12, 46)
        im = mix(im, col(0x20232B), paint(lambda d: ribbon(d, bezier((x, y), (x + l / 2, y + rng.uniform(-1, 1)), (x + l, y)), .9 * np.sin(np.linspace(0, np.pi, 60)) + .02, 200)) * .6)
    for x, y, s in ((104, 52, 1), (117, 60, .8), (112, 44, .6), (126, 50, .55), (40, 66, .6)):
        for side in (-1, 1):
            im = mix(im, col(0x14151B), paint(lambda d: ribbon(d, bezier((x, y), (x + side * 4 * s, y - 5 * s), (x + side * 9 * s, y - 2.4 * s)), np.linspace(1.1, .1, 60) * s)))
    # A plain red seal, as painters leave one.
    seal = smooth(.5, -.5, np.maximum(np.abs(X - 139), np.abs(Y - 236)) - 6 + wob) * (1 - .9 * smooth(.6, -.6, np.abs(np.hypot(X - 139, Y - 236) - 3) - .6))
    return mix(im, col(0xB8161F), seal * (.8 + .2 * rough))


def chrome():
    """A sign of polished metal."""

    def star(d, cx, cy, up, side, waist, turn=0., down=None):
        pts = []
        tips = [(0, -up), (side, 0), (0, down or up), (-side, 0)]
        c, s = np.cos(turn), np.sin(turn)
        for i, t in enumerate(tips):
            b = np.array(tips[(i + 1) % 4])
            k = np.array([np.sign(t[0] + b[0]), np.sign(t[1] + b[1])]) * waist
            pts += list(bezier(t, k, k, k, b, n=40))
        d.polygon([((cx + x * c - y * s) * F, (cy + x * s + y * c) * F) for x, y in pts], fill=255)

    def shape(d):
        star(d, 80, 120, 108, 66, 1.5, down=112)
        star(d, 80, 120, 46, 46, 3.5, np.pi / 4)
        for side in (-1, 1):
            for y, k, up in ((74, 1, -1), (166, 1, 1)):
                line = bezier((80 + side * 6, y - up * 22), (80 + side * 24 * k, y - up * 6), (80 + side * 46 * k, y + up * 4), (80 + side * 38 * k, y + up * 44), n=60)
                ribbon(d, line, 5.4 * np.sin(np.pi * np.linspace(.05, 1, 60)) ** .8 + .05)
                line = bezier((80 + side * 8, y + up * 14), (80 + side * 18, y + up * 24), (80 + side * 24, y + up * 40), (80 + side * 12, y + up * 62), n=60)
                ribbon(d, line, 3.6 * np.sin(np.pi * np.linspace(.05, 1, 60)) ** .8 + .05)
    m = paint(shape)
    ring = smooth(.35, -.35, np.abs(np.hypot(X - 80, Y - 120) - 33) - 3.0)
    m = np.maximum(m, ring)
    inside = depth(m > .5, 7 * F) / F
    tall = soften(np.sqrt(np.clip(inside, 0, 7) * 7), .7 * F)
    ny, nx = np.gradient(tall, 1 / F)
    nz = 1 / np.sqrt(1 + (nx * 1.5) ** 2 + (ny * 1.5) ** 2)
    nx, ny = -nx * 1.5 * nz, -ny * 1.5 * nz
    # What a room looks like in polished metal: a bright ceiling, a dark line at the horizon and a lit floor.
    v = np.clip(.5 + .5 * (ny * .86 + nx * .34) + .05 * np.sin(X * .21 + Y * .07), 0, 1)
    stops = [(0, 0xFFFFFF), (.14, 0xEAF0FF), (.30, 0x8E9BC4), (.43, 0x2A2C46), (.49, 0x08080F), (.54, 0x4B3F75), (.66, 0xB9A9E8), (.78, 0xFFFFFF), (.88, 0x7D86AC), (1, 0x20222F)]
    c = np.stack([np.interp(v, [a for a, _ in stops], [col(b)[k] for _, b in stops]) for k in range(3)], -1)
    im = mix(col(0x09090D), col(0x15141F), smooth(130, 10, np.hypot(X - 80, (Y - 120) * .8)))
    im = im + .010 * (noise(1.5, 7, 1)[..., None] - .5) + (blur(m, 9) * .20)[..., None] * col(0x8A7BFF)
    im = mix(im, col(0x020203), blur(np.roll(m, (2 * F, F), (0, 1)), 1.6) * .8)
    im = mix(im, c, m)
    for x, y, s in ((80, 34, 15), (117, 88, 11), (52, 150, 9), (80, 120, 13)):
        a, b = np.abs(X - x), np.abs(Y - y)
        flare = np.exp(-a / (s * .30)) * np.exp(-(b / .55) ** 2) + np.exp(-b / (s * .42)) * np.exp(-(a / .55) ** 2) + .7 * np.exp(-(a ** 2 + b ** 2) / (s * .16) ** 2)
        im = im + np.clip(flare, 0, 1)[..., None]
    return im


def glitch():
    """The winged halo of the mod in plain white. The game tears it apart now and then."""
    a = load('../../core/src/main/resources/vista/capes/halation.gz')[..., :3].astype(float) / 255
    light = a @ [.35, .45, .2]
    yy, xx = np.mgrid[0:H, 0:W]
    keep = smooth(118, 70, np.hypot(xx - 80, (yy - 96) * .9)) * smooth(196, 178, yy) * smooth(6, 14, np.minimum(xx, 159 - xx)) * smooth(6, 14, yy)
    v = smooth(.52, .80, light) * keep
    im = mix(np.broadcast_to(col(0x08080B), (H, W, 3)), col(0xF4F2FA), v)
    im = im * (1 - .10 * (yy % 2))[..., None]
    return np.repeat(np.repeat(im, F, 0), F, 1)


def rift():
    """Only the first picture and what the menu shows; the game works out the rest while it moves."""
    return np.broadcast_to(col(0x10061F), (H * F, W * F, 3))


BUILD = {'spider_lily': lily, 'ink_gate': torii, 'chrome': chrome, 'glitch': glitch, 'rift': rift}
if __name__ == "__main__":
    names = sys.argv[1:] or list(BUILD)
    pics = []
    for n in names:
        # Every cape starts afresh, so that it looks the same whichever others are drawn.
        rng = np.random.default_rng(12)
        a = np.clip(BUILD[n](), 0, 1).reshape(H, F, W, F, 3).mean((1, 3))
        a = (a * 255 + .5).astype(np.uint8)
        raw = np.concatenate([a.reshape(-1, 3).T, np.full((1, W * H), 255, np.uint8)])
        d = raw.copy(); d[:, 1:] = raw[:, 1:] - raw[:, :-1]
        with open(f'../../core/src/main/resources/vista/capes/{n}.gz', 'wb') as f:
            f.write(gzip.compress(d.tobytes(), 9, mtime=0))
        pics.append(Image.fromarray(a).resize((W * 2, H * 2), Image.LANCZOS))
    s = Image.new('RGB', (W * 2 * len(pics) + 8 * len(pics), H * 2), (90, 100, 120))
    for i, p in enumerate(pics):
        s.paste(p, (i * (W * 2 + 8), 0))
    s.save('capes.png')
