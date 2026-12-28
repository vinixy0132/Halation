// The cape of Halation Plus. kit is what draw.js draws with. The matter around the black hole is painted by the game.
module.exports = function (kit) {
  const { W, H, FINE, TAU, rnd, range, layer, sky, halo, disc, path, glow, spark, stars } = kit;
  const X = 80, Y = 104, TILT = -0.26;

  /** A broken piece of black stone with a lit upper edge and golden breaks. */
  const shard = (c, x, y, w, h, turn, lit) => {
    c.save(); c.translate(x, y); c.rotate(turn);
    const n = 5, top = [], low = [];
    for (let i = 0; i <= n; i++) { const k = i / n; top.push([(k - 0.5) * w * range(0.85, 1), -h * (0.1 + Math.sin(k * Math.PI)) * range(0.45, 1.15)]); low.push([(k - 0.5) * w * 0.8, h * (0.2 + 1.5 * Math.sin(k * Math.PI)) * range(0.5, 1.2)]); }
    const all = [...top, ...low.reverse()]; const p = new Path2D(); all.forEach(([a, b], i) => i ? p.lineTo(a, b) : p.moveTo(a, b)); p.closePath();
    const g = c.createLinearGradient(0, -h, 0, h); g.addColorStop(0, '#3a2c5c'); g.addColorStop(0.35, '#1a1230'); g.addColorStop(1, '#07040f'); c.fillStyle = g; c.fill(p);
    c.save(); c.clip(p);
    for (let i = 0; i < 9; i++) { const a = range(-w / 2, w / 2), b = range(-h, h); c.fillStyle = `rgba(${rnd() < 0.5 ? '120,96,180' : '4,2,10'},${range(0.08, 0.28)})`; c.beginPath(); c.moveTo(a, b); c.lineTo(a + range(4, w * 0.4), b + range(-5, 5)); c.lineTo(a + range(-6, 6), b + range(4, h * 0.8)); c.fill(); }
    for (let i = 0; i < Math.max(1, w / 16); i++) {
      let a = range(-w / 2, w / 2) * 0.8, b = -h; const q = new Path2D(); q.moveTo(a, b);
      while (b < h) { a += range(-4, 4); b += range(2, 5); q.lineTo(a, b); }
      glow(c, '#ff9d2e', 2.5, () => { c.strokeStyle = '#d98a2c'; c.lineWidth = range(0.25, 0.6); c.stroke(q); });
    }
    c.restore();
    const e = new Path2D(); top.forEach(([a, b], i) => i ? e.lineTo(a, b) : e.moveTo(a, b)); c.strokeStyle = `rgba(255,205,140,${lit})`; c.lineWidth = 0.45; c.stroke(e); c.restore();
  };

  return {
    event_horizon() {
      const c = layer(); sky(c, [0, '#070310'], [0.4, '#130728'], [0.75, '#0d051d'], [1, '#040208']);
      for (const [x, y, r, col, p] of [[30, 60, 70, '96,40,190', 0.42], [136, 150, 80, '130,44,170', 0.36], [120, 40, 60, '58,44,180', 0.34], [40, 180, 70, '210,110,40', 0.16], [80, 104, 96, '150,84,230', 0.3]]) halo(c, x, y, r, col, p);
      // Gas that is drawn into a spiral.
      c.save(); c.translate(X, Y);
      for (let i = 0; i < 900; i++) {
        const r = 34 + 118 * Math.pow(rnd(), 0.8), arm = (i % 3) * TAU / 3, a = arm + Math.log(r) * 2.1 + range(-0.55, 0.55) * range(0.3, 1), l = range(0.08, 0.36);
        c.strokeStyle = `rgba(${['150,90,255', '255,170,90', '214,110,255', '110,80,230'][Math.floor(rnd() * 4)]},${range(0.02, 0.13) * (1 - r / 175)})`; c.lineWidth = range(0.4, 2.6);
        c.beginPath(); for (let k = 0; k <= 8; k++) { const b = a + l * k / 8, q = r * (1 + 0.45 * l * k / 8); k ? c.lineTo(Math.cos(b) * q, Math.sin(b) * q) : c.moveTo(Math.cos(b) * q, Math.sin(b) * q); } c.stroke();
      }
      // Stars close to the hole are bent into arcs.
      for (let i = 0; i < 46; i++) { const r = range(47, 74), a = rnd() * TAU, l = range(0.05, 0.3) * 50 / r; c.strokeStyle = `rgba(${rnd() < 0.3 ? '255,220,170' : '226,212,255'},${range(0.25, 0.8)})`; c.lineWidth = range(0.3, 0.8); c.beginPath(); c.arc(0, 0, r, a, a + l); c.stroke(); }
      c.restore();
      stars(c, 120, 6, 246, '236,226,255'); for (const [x, y, r] of [[22, 30, 4.4], [134, 22, 5.4], [146, 74, 3.4], [14, 92, 3], [58, 14, 3], [108, 60, 2.6]]) glow(c, '#b98cff', 5, () => spark(c, x, y, r, '#fff'));
      // A world that breaks apart below, its pieces are already on their way up.
      halo(c, 80, 214, 70, '255,150,60', 0.2);
      for (const [x, y, w, h, t] of [[26, 176, 13, 5, 0.4], [44, 162, 6, 3, -0.5], [128, 170, 15, 5.5, -0.5], [112, 158, 5, 2.6, 0.6], [146, 152, 7, 3, 0.3], [60, 180, 8, 3.6, 0.2], [98, 178, 10, 4, -0.2], [16, 154, 5, 2.4, 0.9], [78, 170, 4, 2, 0.5]]) shard(c, x, y, w, h, t, 0.75);
      for (const [x, y, w, h, t] of [[34, 202, 38, 10, 0.16], [122, 200, 42, 11, -0.18], [80, 206, 30, 9, 0.04]]) shard(c, x, y, w, h, t, 0.85);
      for (const [x, y, w, h, t] of [[10, 234, 60, 20, 0.12], [150, 232, 60, 21, -0.14], [80, 238, 76, 22, 0.02], [44, 250, 60, 16, 0], [118, 251, 64, 16, 0]]) shard(c, x, y, w, h, t, 0.7);
      for (let i = 0; i < 90; i++) { const a = range(0, W), y = range(140, 240); disc(c, a + (80 - a) * 0.15, y, range(0.3, 0.9), `rgba(255,${range(170, 230)},${range(110, 190)},${range(0.25, 0.85)})`); }
      // A thin golden frame with a small eclipse in the middle of the hem.
      const gold = c.createLinearGradient(0, 0, W, H); ['#ffe3a0', '#c77f22', '#ffd983', '#9a5a14', '#ffe9b4'].forEach((t, i) => gold.addColorStop(i / 4, t));
      c.strokeStyle = 'rgba(4,2,8,.8)'; c.lineWidth = 6; c.strokeRect(1.5, 1.5, W - 3, H - 3); c.strokeStyle = gold; c.lineWidth = 1.5; c.strokeRect(2.6, 2.6, W - 5.2, H - 5.2); c.lineWidth = 0.6; c.strokeRect(5.4, 5.4, W - 10.8, H - 10.8);
      for (const [x, y, a, b] of [[5, 5, 1, 1], [155, 5, -1, 1], [5, 251, 1, -1], [155, 251, -1, -1]]) { c.save(); c.translate(x, y); c.scale(a, b); path(c, 'M0 0H15A15 15 0 0 1 0 15Z', '#0b0614', gold, 0.7); path(c, 'M0 0H10A10 10 0 0 1 0 10Z', null, gold, 0.5); for (let i = 1; i < 6; i++) { const q = i * TAU / 24; path(c, `M${Math.cos(q) * 10} ${Math.sin(q) * 10}L${Math.cos(q) * 15} ${Math.sin(q) * 15}`, null, gold, 0.6); } disc(c, 4, 4, 1.7, '#ffe2a0'); c.restore(); }
      disc(c, 80, 250, 6.4, '#0b0614'); c.strokeStyle = gold; c.lineWidth = 1.1; c.beginPath(); c.arc(80, 250, 5.6, 0, TAU); c.stroke(); glow(c, '#b07bff', 4, () => disc(c, 80, 250, 3.2, '#d9bcff')); disc(c, 80, 250, 2.6, '#0b0614');
      return c;
    }
  };
};
