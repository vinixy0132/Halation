"""Draws pixel pieces next to a player, front or back, in the game's flat light."""
import sys
import numpy as np
from PIL import Image


def picture(grids, turn=0, scale=6, player=True, back=(150, 178, 214), mirror=True, sweep=20, box=(-68, -52, 68, 52)):
    """Points are drawn as small squares, far ones first. turn is the camera's yaw, 0 is from behind."""
    cubes = []
    for g in grids:
        i = np.argwhere(g.full)
        p = (i + .5) * g.cell + g.low
        c = np.clip(g.color[g.full] + g.glow[g.full] * .5, 0, 1)
        for side in ((1, -1) if mirror else (1,)):
            q = p.copy()
            if mirror:
                a = np.radians(sweep)
                x, z = 1.5 + q[:, 0] * np.cos(a) - q[:, 2] * np.sin(a), 6 + q[:, 0] * np.sin(a) + q[:, 2] * np.cos(a)
                q[:, 0], q[:, 1], q[:, 2] = x * side, q[:, 1] + 6, z
            cubes.append((q, c, g.cell.max()))
    if player:
        def block(x0, y0, z0, x1, y1, z1, col):
            r = np.stack(np.meshgrid(np.arange(x0, x1) + .5, np.arange(y0, y1) + .5, np.arange(z0, z1) + .5, indexing='ij'), -1).reshape(-1, 3)
            n = ((r[:, 0] // 2 + r[:, 1] // 2 + r[:, 2] // 2) % 2)[:, None] * .03
            cubes.append((r, np.array(col) / 255 - n, 1))
        block(-8, -16, -8, 8, 0, 8, (92, 70, 58)); block(-8, 0, -4, 8, 24, 4, (74, 84, 104))
        block(-16, 0, -4, -8, 24, 4, (84, 94, 114)); block(8, 0, -4, 16, 24, 4, (84, 94, 114)); block(-8, 24, -4, 8, 48, 4, (52, 54, 70))
    p = np.concatenate([a for a, _, _ in cubes]); c = np.concatenate([b for _, b, _ in cubes])
    s = np.concatenate([np.full(len(a), k) for a, _, k in cubes])
    a = np.radians(turn)
    x, z = p[:, 0] * np.cos(a) + p[:, 2] * np.sin(a), -p[:, 0] * np.sin(a) + p[:, 2] * np.cos(a)
    y = p[:, 1] - z * .12
    x0, y0, x1, y1 = box
    im = np.empty(((y1 - y0) * scale, (x1 - x0) * scale, 3)); im[:] = np.array(back) / 255
    h = np.ceil(s * scale / 2 + .5).astype(int)
    px, py = ((x - x0) * scale).round().astype(int), ((y - y0) * scale).round().astype(int)
    ok = (px > 9) & (py > 9)
    for i in np.argsort(z):
        if not ok[i]:
            continue
        im[max(0, py[i] - h[i]):py[i] + h[i], max(0, px[i] - h[i]):px[i] + h[i]] = c[i]
    return Image.fromarray((im * 255).astype(np.uint8))


def sheet(pics, across, path):
    w, h = pics[0].size
    out = Image.new('RGB', (w * across, h * -(-len(pics) // across)))
    for i, p in enumerate(pics):
        out.paste(p, (i % across * w, i // across * h))
    out.save(path)
