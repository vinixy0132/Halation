// Plain capes for PvP: one idea each, flat colours and nothing that moves. kit is what draw.js draws with.
module.exports = function (kit) {
  const { W, H, TAU, range, layer, sky, disc, path } = kit;

  /** Fine cloth and a stitched hem, so that a flat colour does not look like plastic. */
  const cloth = (c, hem) => {
    for (let y = 0; y < H; y += 2) for (let x = y % 4 / 2; x < W; x += 2) { c.fillStyle = `rgba(255,255,255,${range(0, 0.035)})`; c.fillRect(x, y, 1, 1); }
    c.strokeStyle = 'rgba(0,0,0,.35)'; c.lineWidth = 3; c.strokeRect(1.5, 1.5, W - 3, H - 3);
    if (hem) { c.strokeStyle = hem; c.lineWidth = 0.8; c.setLineDash([3, 2.4]); c.strokeRect(6, 6, W - 12, H - 12); c.setLineDash([]); }
    return c;
  };
  const flat = (col) => { const c = layer(); c.fillStyle = col; c.fillRect(0, 0, W, H); return c; };
  const poly = (c, pts, col) => { c.fillStyle = col; c.beginPath(); pts.forEach(([x, y], i) => i ? c.lineTo(x, y) : c.moveTo(x, y)); c.closePath(); c.fill(); };
  const fade = (hem, ...stops) => { const c = layer(); sky(c, ...stops); return cloth(c, hem); };

  return {
    red_fade: () => fade('rgba(255,120,120,.28)', [0, '#0c0b0d'], [0.38, '#16090c'], [0.72, '#7d0f1a'], [1, '#e0202f']),
    ice_fade: () => fade('rgba(40,90,140,.35)', [0, '#f7fbff'], [0.35, '#d9eefc'], [0.7, '#7cc4f0'], [1, '#2f86cf']),
    purple_fade: () => fade('rgba(200,160,255,.26)', [0, '#0c0b10'], [0.38, '#130c1f'], [0.72, '#45209a'], [1, '#8a4dff']),
    slash() {
      const c = flat('#121215');
      poly(c, [[-6, 196], [166, 70], [166, 88], [-6, 222]], '#e0202f'); poly(c, [[-6, 230], [166, 96], [166, 100], [-6, 236]], '#e0202f');
      poly(c, [[-6, 184], [166, 60], [166, 62.5], [-6, 188]], '#5c1018'); return cloth(c);
    },
    split() {
      const c = flat('#121215'); poly(c, [[0, H], [0, 196], [W, 60], [W, H]], '#f0f0f3');
      poly(c, [[0, 190], [W, 54], [W, 60], [0, 196]], '#7c7c86'); return cloth(c);
    },
    outline() {
      const c = cloth(flat('#111114')); c.strokeStyle = '#f2f2f5'; c.lineWidth = 3; c.lineJoin = 'miter';
      c.strokeRect(11, 11, W - 22, H - 22); return c;
    },
    carbon() {
      // Two threads that go over and under each other, each lit from one side.
      const c = flat('#0e0e11'), s = 8;
      for (let y = 0; y < H / s; y++) for (let x = 0; x < W / s; x++) {
        const over = (x + y) % 4 < 2, X = x * s, Y = y * s, g = over ? c.createLinearGradient(X, 0, X + s, 0) : c.createLinearGradient(0, Y, 0, Y + s);
        const [a, b] = over ? ['#3d3e45', '#25262b'] : ['#1d1e22', '#111215'];
        g.addColorStop(0, b); g.addColorStop(0.45, a); g.addColorStop(1, b); c.fillStyle = g; c.fillRect(X, Y, s - 0.4, s - 0.4);
      }
      c.fillStyle = '#0c0c0e'; c.fillRect(66, 0, 28, H); c.fillStyle = '#e0202f'; c.fillRect(70, 0, 20, H); c.fillStyle = '#b01522'; c.fillRect(79, 0, 2, H);
      c.strokeStyle = 'rgba(0,0,0,.4)'; c.lineWidth = 3; c.strokeRect(1.5, 1.5, W - 3, H - 3); return c;
    },
    bolt() {
      const c = flat('#121215'); poly(c, [[96, 50], [46, 138], [76, 138], [60, 206], [116, 112], [84, 112], [108, 50]], '#f2f2f5');
      return cloth(c);
    },
    crescent() {
      const c = flat('#10131c'), m = layer(); disc(m, 78, 112, 42, '#eef1f8'); m.globalCompositeOperation = 'destination-out'; disc(m, 94, 102, 37, '#000');
      c.drawImage(m.canvas, 0, 0, W, H); return cloth(c);
    },
    chevron() {
      const c = flat('#16171b');
      [['#2a2c33', 40], ['#3d4049', 78], ['#e8e9ee', 116], ['#3d4049', 154], ['#2a2c33', 192]].forEach(([col, y]) => poly(c, [[0, y - 14], [80, y + 34], [W, y - 14], [W, y + 6], [80, y + 54], [0, y + 6]], col));
      return cloth(c);
    },
    dark_camo() {
      const c = flat('#1b1d21');
      for (const [col, n, r] of [['#2a2d32', 22, 26], ['#0f1012', 20, 22], ['#3a3e44', 15, 17]]) for (let i = 0; i < n; i++) {
        const x = range(-6, W + 6), y = range(-6, H + 6), p = [], k = 9, turn = range(0, TAU);
        for (let j = 0; j < k; j++) { const a = j / k * TAU, q = r * range(0.45, 1.1); const u = Math.cos(a) * q * 1.5, v = Math.sin(a) * q * 0.62; p.push([x + u * Math.cos(turn * 0.12) - v * Math.sin(turn * 0.12), y + u * Math.sin(turn * 0.12) + v * Math.cos(turn * 0.12)]); }
        // Rounded through the middles, which gives the soft blots of cloth camouflage.
        c.fillStyle = col; c.beginPath(); const mid = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2]; c.moveTo(...mid(p[k - 1], p[0]));
        for (let j = 0; j < k; j++) c.quadraticCurveTo(...p[j], ...mid(p[j], p[(j + 1) % k])); c.fill();
      }
      return cloth(c);
    },
    lone_blade() {
      const c = flat('#121215'), light = '#f2f2f5', dim = '#a9abb5';
      poly(c, [[80, 218], [73.5, 204], [73.5, 86], [80, 86]], light); poly(c, [[80, 218], [86.5, 204], [86.5, 86], [80, 86]], dim);
      poly(c, [[56, 78], [104, 78], [100, 86], [60, 86]], light); c.fillStyle = dim; c.fillRect(76.5, 48, 7, 30);
      for (let y = 52; y < 76; y += 6) { c.fillStyle = '#121215'; c.fillRect(76.5, y, 7, 1.6); }
      path(c, 'M80 38L86 44L80 50L74 44Z', light); return cloth(c);
    },
  };
};
