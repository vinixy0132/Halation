"""Pixel pieces: models made of small cubes with a colour each, written in the mod's own format.
A cube is half a pixel of a skin wide. x runs to the outside, y down and z to the back, all in 1/32 of a block."""
import gzip
import os
import struct
import numpy as np

SCALE = 480


class Grid:
    """Cubes in a box. low is the corner with the smallest numbers and cell how large a cube is."""

    def __init__(self, low, size, cell=(1, 1, 1)):
        self.low, self.cell = np.array(low, float), np.array(cell, float)
        self.full = np.zeros(size, bool)
        self.color = np.zeros((*size, 3))
        self.glow = np.zeros((*size, 3))
        self.dye = np.zeros(size, bool)

    def put(self, where, color, glow=None, dye=True):
        self.full |= where
        self.color[where] = color[where] if np.ndim(color) == 4 else color
        self.glow[where] = 0 if glow is None else glow[where] if np.ndim(glow) == 4 else glow
        self.dye[where] = dye


def rectangles(mask, cut, rows=0):
    """Covers a flat shape with few rectangles. None of them crosses a column that is a multiple of cut, or such a row."""
    left = mask.copy()
    w, h = mask.shape
    for a in range(w):
        for b in range(h):
            if not left[a, b]:
                continue
            end = w if not cut else min(w, (a // cut + 1) * cut)
            i = a
            while i + 1 < end and left[i + 1, b]:
                i += 1
            low = h if not rows else min(h, (b // rows + 1) * rows)
            j = b
            while j + 1 < low and left[a:i + 1, j + 1].all():
                j += 1
            left[a:i + 1, b:j + 1] = False
            yield a, b, i + 1, j + 1


def faces(g, cut, rows, edge=0, deep=0):
    """Every visible side of the cubes: its four corners, its picture, its light and what it lies in the direction of."""
    for axis in range(3):
        u, v = [k for k in range(3) if k != axis]
        for way in (-1, 1):
            open_ = g.full & ~np.roll(np.pad(g.full, 1), -way, axis)[1:-1, 1:-1, 1:-1]
            for layer in range(g.full.shape[axis]):
                flat = np.take(open_, layer, axis)
                if not flat.any():
                    continue
                for a, b, c, d in rectangles(flat, cut if u == 0 else edge, rows if v == 1 else deep):
                    at = np.empty((4, 3))
                    at[:, axis] = layer + (way > 0)
                    # Left to right and top to bottom in the picture, seen from outside.
                    for i, (p, q) in enumerate(((a, b), (c, b), (c, d), (a, d))):
                        at[i, u], at[i, v] = p, q
                    pick = [slice(None)] * 3
                    pick[axis], pick[u], pick[v] = layer, slice(a, c), slice(b, d)
                    look = [np.swapaxes(x[tuple(pick)], 0, 1) for x in (g.color, g.glow, g.dye)]
                    normal = np.cross(at[2] - at[0], at[3] - at[1])[axis]
                    if normal * way < 0:
                        at = at[[1, 0, 3, 2]]
                        look = [x[:, ::-1] for x in look]
                    strip = a // cut if cut and u == 0 else layer // cut if cut else 0
                    yield at * g.cell + g.low, look, (axis, way, strip)


def save(path, *grids, cut=0, rows=0, edge=0, deep=0, polish=None):
    """polish is how much the piece reflects in high quality mode and how much of its own colour is in that, as metal has.
    What glows does not reflect. edge cuts the narrow sides of cloth, which bends along them, and deep cuts from front to back."""
    points, normals, quads = {}, {}, []
    for n, g in enumerate(grids):
        for at, look, side in faces(g, cut, rows, edge, deep):
            # Pictures wider than a byte can tell are not needed: the largest piece is 136 cubes wide.
            v = [points.setdefault(tuple(np.round(p * SCALE).astype(int)), len(points)) for p in at]
            k = normals.setdefault((n, side), len(normals))
            quads.append((v, [k] * 4, look))
    order = sorted(range(len(quads)), key=lambda i: -quads[i][2][0].shape[0])
    area = sum(q[2][2].size for q in quads)
    wide = max(16, int(np.sqrt(area) * 1.03) + 2, max(q[2][0].shape[1] for q in quads))
    x = y = row = 0
    place = {}
    for i in order:
        h, w = quads[i][2][2].shape
        if x + w > wide:
            x, y, row = 0, y + row, 0
        place[i] = (x, y, w, h)
        x, row = x + w, max(row, h)
    tall = y + row
    lit = any(q[2][1].any() for q in quads)
    p = np.array(list(points))
    out = [struct.pack('>HHHHHb', wide, tall, len(p), len(normals), len(quads), lit)]
    out += [np.clip(p[:, a], -32767, 32767).astype('>i2').tobytes() for a in range(3)]
    out += [struct.pack('>10H2B', *v, *k, *place[i]) for i, (v, k, _) in enumerate(quads)]
    for which in (0, 1) if lit else (0,):
        pics = [np.round(np.clip(q[2][which], 0, 1) * 85).astype(int) for q in quads]
        planes = [[t[..., 1] for t in pics], [t[..., 0] - t[..., 1] for t in pics], [t[..., 2] - t[..., 1] for t in pics]]
        if which == 0:
            planes.append([q[2][2].astype(int) for q in quads])
        for plane in planes:
            for a in plane:
                l, o, b = np.zeros_like(a), np.zeros_like(a), np.zeros_like(a)
                l[:, 1:], o[1:], b[1:, 1:] = a[:, :-1], a[:-1], a[:-1, :-1]
                guess = np.maximum(np.minimum(l, o), np.minimum(np.maximum(l, o), l + o - b))
                guess[0], guess[:, 0] = l[0], o[:, 0]
                out.append(((a - guess) & 255).astype(np.uint8).tobytes())
    if polish:
        much, own = polish
        # Sculpt.java wants one list for all quads after the other: its own colour, then how much each of the four corners reflects.
        shares = [much * (1 - min(1, look[1].mean() * 3)) for _, _, look in quads]
        out.append(bytes([round(own * 255)]) * len(quads) + bytes(round(k * 255) for k in shares) * 4)
    raw = gzip.compress(b"".join(out), 9, mtime=0)
    os.makedirs(os.path.dirname(path) or '.', exist_ok=True)
    with open(path, "wb") as f:
        f.write(raw)
    print(f"{os.path.basename(path)}: {len(quads)} quads, {len(p)} points, picture {wide} x {tall}, {len(raw) // 1024} kB, "
          f"from {(p.min(0) / SCALE).round(1).tolist()} to {(p.max(0) / SCALE).round(1).tolist()}")


def rgb(*hexes):
    return np.array([[h >> 16 & 255, h >> 8 & 255, h & 255] for h in hexes]) / 255


def ramp(colors, tone):
    """Picks one of the colours, dark to light. No colours in between, which is what makes it pixel art."""
    return colors[np.clip((tone * len(colors)).astype(int), 0, len(colors) - 1)]
