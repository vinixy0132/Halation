"""Gives slivers the shading of the surface they lie in. The step inside a notch can point straight at the sun while
everything around it faces sideways, and in the game that is a white speck. Only for soft things like feathers and fur
(soft=True in PIECES): on metal and stone a small step is a real edge."""
import collections
import gzip
import struct
import sys
import numpy as np

# In square units of the model. Larger faces are part of the shape and keep their own light.
SMALL = 1.1
# Set on the first normal of a face that borrows, so that Sculpt.java leaves it out when it works out the normals.
BORROWS = 0x8000


def settle(points, faces):
    """points in any units of 1/32 block, faces as (four points, four normals). Returns the faces and how many changed."""
    p = np.asarray(points, float)
    v = np.array([f[0] for f in faces])
    k = np.array([f[1] for f in faces])
    d = np.cross(p[v[:, 2]] - p[v[:, 0]], p[v[:, 3]] - p[v[:, 1]]) / 2
    area = np.linalg.norm(d, axis=1)
    way = d / np.maximum(area, 1e-12)[:, None]
    spot = np.unique(np.round(p, 2), axis=0, return_inverse=True)[1].ravel()
    corners = [set(spot[q]) for q in v]
    at = collections.defaultdict(list)
    for j, c in enumerate(corners):
        for s in c:
            at[s].append(j)
    out, borrows = k.copy(), np.zeros(len(v), bool)
    # Largest first, so that whatever a face borrows from has settled already.
    for j in sorted(np.nonzero(area < SMALL)[0], key=lambda j: -area[j]):
        near = {i for s in corners[j] for i in at[s] if len(corners[i] & corners[j]) > 1} - {j}
        big = [i for i in near if area[i] > 1.5 * area[j]]
        if not big:
            continue
        lean = way[big] @ way[j]
        if lean.max() > .97:
            continue
        # A face that is folded over looks away from the surface it lies on, so its own direction says nothing.
        host = big[int(lean.argmax())] if lean.max() > 0 else max(big, key=lambda i: area[i])
        for c in range(4):
            same = [n for n in range(4) if spot[v[host][n]] == spot[v[j][c]]]
            n = same[0] if same else min(range(4), key=lambda n: np.linalg.norm(p[v[host][n]] - p[v[j][c]]))
            out[j, c] = out[host][n]
        borrows[j] = True
    out[borrows, 0] |= BORROWS
    return [(f[0], tuple(int(n) for n in row)) for f, row in zip(faces, out)], int(borrows.sum())


def repair(path, write):
    raw = gzip.open(path).read()
    _, _, n, _, q, _ = struct.unpack(">HHHHHb", raw[:11])
    points = np.frombuffer(raw, '>i2', n * 3, 11).reshape(3, n).T / 480
    start = 11 + n * 6
    rows = [struct.unpack('>10H2B', raw[start + i * 22:start + i * 22 + 22]) for i in range(q)]
    faces, changed = settle(points, [(r[:4], r[4:8]) for r in rows])
    if changed and write:
        body = b"".join(struct.pack('>10H2B', *f[0], *f[1], *r[8:]) for f, r in zip(faces, rows))
        with open(path, 'wb') as f:
            f.write(gzip.compress(raw[:start] + body + raw[start + q * 22:], 9, mtime=0))
    return changed, q


if __name__ == "__main__":
    for path in sys.argv[2:]:
        changed, q = repair(path, sys.argv[1] == "write")
        if changed:
            print(f"{path.replace(chr(92), '/').split('/')[-1]}: {changed} of {q}")
