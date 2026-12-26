// The capes with the most in them. kit is what draw.js draws with.
module.exports = function (kit) {
  const { W, H, FINE, TAU, rnd, range, layer, sky, halo, disc, path, glow, spark, stars, frame, hill, pine, cloud, petal, blossom, flames } = kit;
  const rgb = hex => [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16));
  const mix = (a, b, t) => a.map((v, i) => v + (b[i] - v) * Math.max(0, Math.min(1, t)));
  const css = (a, alpha = 1) => `rgba(${a.map(v => Math.round(v)).join(',')},${alpha})`;
  /** Tones from dark to light, t from 0 to 1. */
  const ramp = (tones, t) => { const k = Math.max(0, Math.min(0.9999, t)) * (tones.length - 1), i = Math.floor(k); return mix(tones[i], tones[i + 1], k - i); };
  /** Light or shade that falls into a shape from its edge. */
  const inner = (c, p, col, blur, dx, dy) => {
    c.save(); c.clip(p); c.shadowColor = col; c.shadowBlur = blur * FINE; c.shadowOffsetX = dx * FINE; c.shadowOffsetY = dy * FINE;
    const hole = new Path2D(); hole.rect(-900, -900, 2000, 2000); hole.addPath(p); c.fillStyle = '#000'; c.fill(hole, 'evenodd'); c.restore();
  };
  /** A rounded shape: a middle colour, light from the upper left, shade at the lower right, and an outline. */
  const solid = (c, d, [light, mid, dark, line], size = 4, width = 1) => {
    const p = d instanceof Path2D ? d : new Path2D(d);
    if (line) { c.strokeStyle = line; c.lineWidth = width * 2; c.stroke(p); }
    c.fillStyle = mid; c.fill(p); inner(c, p, dark, size, -size * 0.45, -size * 0.55); inner(c, p, light, size * 0.6, size * 0.25, size * 0.3); return p;
  };
  const circle = (x, y, r) => { const p = new Path2D(); p.arc(x, y, r, 0, TAU); return p; };
  /** A smooth way through points of [x, y, half width], as many small steps. */
  const way = (points, steps = 1600) => {
    const out = [], n = points.length - 1;
    for (let i = 0; i <= steps; i++) {
      const k = i / steps * n, j = Math.min(n - 1, Math.floor(k)), t = k - j;
      const p = o => points[Math.max(0, Math.min(n, j + o))];
      out.push([0, 1, 2].map(q => { const [a, b, c, d] = [p(-1)[q], p(0)[q], p(1)[q], p(2)[q]]; return b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a))); }));
    }
    let run = 0;
    out.forEach((p, i) => { const a = out[Math.max(0, i - 1)], b = out[Math.min(steps, i + 1)], l = Math.hypot(b[0] - a[0], b[1] - a[1]) || 1; if (i) run += Math.hypot(p[0] - a[0], p[1] - a[1]); p.push((b[0] - a[0]) / l, (b[1] - a[1]) / l, run); });
    return out;
  };
  /** Fills a round body along a way. look(along, side from -1 to 1, light from 0 to 1) gives the colour. */
  const tube = (c, steps, look, line) => {
    // The margin keeps what sticks out on the left and at the top when c is moved.
    const M = 40, l = document.createElement('canvas').getContext('2d'); l.canvas.width = (W + 2 * M) * FINE; l.canvas.height = (H + 2 * M) * FINE;
    const S = l.canvas.width, img = l.createImageData(S, l.canvas.height), sun = [-0.45, -0.62, 0.64];
    for (let i = 1; i < steps.length; i++) {
      const a = steps[i - 1], b = steps[i], sub = Math.max(1, Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) * FINE * 2.2));
      for (let q = 0; q < sub; q++) {
        const p = a.map((v, k) => v + (b[k] - v) * q / sub), [x, y, r, tx, ty, s] = p, m = Math.max(1, Math.ceil(r * FINE * 2.4));
        for (let k = -m; k <= m; k++) {
          const u = k / m, px = Math.round((x + M - ty * u * r) * FINE), py = Math.round((y + M + tx * u * r) * FINE);
          if (px < 0 || py < 0 || px >= S || py >= l.canvas.height) continue;
          const nz = Math.sqrt(1 - u * u), lit = Math.max(0, -ty * u * sun[0] + tx * u * sun[1] + nz * sun[2]);
          const col = look(s, u, lit), o = (py * S + px) * 4; img.data[o] = col[0]; img.data[o + 1] = col[1]; img.data[o + 2] = col[2]; img.data[o + 3] = 255;
        }
      }
    }
    l.putImageData(img, 0, 0);
    c.save(); c.shadowColor = line; c.shadowBlur = 0;
    for (let i = 0; i < 12; i++) { c.shadowOffsetX = Math.cos(i * TAU / 12) * FINE * 0.8; c.shadowOffsetY = Math.sin(i * TAU / 12) * FINE * 0.8; c.drawImage(l.canvas, -M, -M, W + 2 * M, H + 2 * M); }
    c.restore(); c.drawImage(l.canvas, -M, -M, W + 2 * M, H + 2 * M);
  };
  /** Overlapping scales: the colour of a place on them. */
  const scales = (s, u, size, round) => {
    const a = Math.asin(Math.max(-1, Math.min(1, u))) / size * round; let best = [0, 0];
    for (let row = Math.floor(s / size) + 1; row >= Math.floor(s / size) - 1; row--) {
      const off = row & 1 ? 0.5 : 0, across = a - off - Math.round(a - off), down = s / size - row;
      const d = Math.hypot(across * 1.75, down * 0.95); if (down >= -0.1 && d < 1.02) { best = [d, across]; break; }
    }
    return best;
  };

  Object.assign(kit, { rgb, mix, css, ramp, inner, solid, circle, way, tube, scales });

  /** The lines of the board. The game lets light run along them, so the second layer only has what shines. */
  const tracks = (c, lit) => {
    const lines = [['M80 90L80 60L66 46L66 8', 66, 8], ['M86 90L86 66L98 54L98 14', 98, 14], ['M74 90L74 68L48 42L48 10', 48, 10], ['M68 90L68 76L36 60L10 60', 10, 60], ['M92 90L92 74L118 62L118 8', 118, 8], ['M98 90L98 80L124 70L150 70', 150, 70], ['M50 104L36 104L24 92L8 92', 8, 92], ['M50 112L30 112L18 124L18 150', 18, 150], ['M50 120L36 120L30 126L30 160', 30, 160], ['M50 128L42 136L42 190L30 202', 30, 202], ['M110 104L126 104L138 92L152 92', 152, 92], ['M110 112L132 112L144 124L144 180', 144, 180], ['M110 120L122 120L128 126L128 136', 128, 136], ['M110 130L116 136L116 190L130 204L152 204', 152, 204], ['M62 148L62 168L52 178L52 234', 52, 234], ['M70 148L70 196L66 200L66 234', 66, 234], ['M80 148L80 196', 80, 196], ['M90 148L90 180L94 184L94 234', 94, 234], ['M98 148L98 168L108 178L108 234', 108, 234], ['M8 20L30 20L36 26L36 64', 8, 20], ['M152 236L152 214', 152, 214], ['M8 160L8 236', 8, 160]];
    for (const [d, x, y] of lines) { if (!lit) { path(c, d, null, 'rgba(0,12,8,.8)', 2.6); path(c, d, null, '#1f8f6c', 1.6); path(c, d, null, '#54d0a0', 0.5); disc(c, x, y, 2.8, '#d8b45c'); disc(c, x, y, 1.3, '#020806'); } else { glow(c, '#1affb0', 4, () => path(c, d, null, '#5affca', 1.3)); path(c, d, null, '#eafff8', 0.6); } }
  };
  const circleOfRunes = (c, col, w) => {
    const signs = ['M0 -5L0 5M0 -5L4 -1L0 1', 'M-3 -5L-3 5M3 -5L3 5M-3 -2L3 2', 'M0 5L0 -5L-4 -1M0 -5L4 -1', 'M-3 5L-3 -5L3 -2L-3 1L3 5', 'M0 -5L4 0L0 5L-4 0Z', 'M-3 -5L3 5M3 -5L-3 5', 'M0 -5L0 5M-4 -4L0 -1L4 -4', 'M-2 -5L-2 5M-2 -5L3 -2M-2 -1L3 2', 'M3 -5L-2 0L3 5', 'M-4 5L0 -5L4 5M-2 1L2 1', 'M-3 -5L-3 5L3 5M-3 0L2 -4', 'M0 -5L0 5M-4 0L4 0M-3 -4L3 4'];
    const ring = (x, y, r, k = 1) => { c.strokeStyle = col; c.lineWidth = w * k; c.beginPath(); c.arc(x, y, r, 0, TAU); c.stroke(); };
    const X = 80, Y = 112; ring(X, Y, 68, 1.2); ring(X, Y, 65, 0.6); ring(X, Y, 50); ring(X, Y, 47, 0.6); ring(X, Y, 24); ring(X, Y, 11, 0.8);
    for (let i = 0; i < 12; i++) { const a = i / 12 * TAU; c.save(); c.translate(X + Math.cos(a) * 57.5, Y + Math.sin(a) * 57.5); c.rotate(a + TAU / 4); path(c, signs[i], null, col, w); c.restore(); const b = a + TAU / 24; path(c, `M${X + Math.cos(b) * 53} ${Y + Math.sin(b) * 53}L${X + Math.cos(b) * 62} ${Y + Math.sin(b) * 62}`, null, col, w * 0.5); }
    for (const o of [0, TAU / 8]) { let d = ''; for (let i = 0; i < 4; i++) { const a = -TAU / 4 + o + i / 4 * TAU; d += (i ? 'L' : 'M') + (X + Math.cos(a) * 47) + ' ' + (Y + Math.sin(a) * 47); } path(c, d + 'Z', null, col, w); }
    for (let i = 0; i < 8; i++) { const a = -TAU / 4 + i / 8 * TAU, x = X + Math.cos(a) * 37, y = Y + Math.sin(a) * 37; ring(x, y, 4.4, 0.7); c.save(); c.translate(x, y); c.scale(0.5, 0.5); path(c, signs[(i * 5 + 1) % 12], null, col, w * 1.3); c.restore(); path(c, `M${X + Math.cos(a) * 11} ${Y + Math.sin(a) * 11}L${X + Math.cos(a) * 24} ${Y + Math.sin(a) * 24}`, null, col, w * 0.7); }
    path(c, `M${X - 7} ${Y}Q${X} ${Y - 7} ${X + 7} ${Y}Q${X} ${Y + 7} ${X - 7} ${Y}Z`, null, col, w * 0.8); disc(c, X, Y, 2.2, col);
    for (let i = 0; i < 7; i++) { c.save(); c.translate(23 + i * 19, 216); c.scale(1.35, 1.35); path(c, signs[(i * 7 + 3) % 12], null, col, w * 0.8); c.restore(); } path(c, 'M12 203L148 203M12 229L148 229', null, col, w * 0.8); path(c, 'M80 180L80 196M80 44L80 34M80 34L86 26L80 14L74 26ZM80 236L84 242L80 248L76 242Z', null, col, w * 0.8);
  };

  return {
    dragon() {
      const c = layer(); sky(c, [0, '#2a0610'], [0.5, '#5e0c1a'], [1, '#1d040b']);
      // Rings of waves in the silk, hardly brighter than it.
      c.lineWidth = 0.7;
      for (let y = 0; y < 27; y++) for (let x = -1; x < 9; x++) for (const r of [10, 7.2, 4.4, 1.8]) { const X = x * 20 + (y & 1 ? 10 : 0), Y = 266 - y * 10; if (r === 10) disc(c, X, Y, 10, 'rgba(58,8,20,.55)'); c.strokeStyle = 'rgba(214,92,62,.17)'; c.beginPath(); c.arc(X, Y, r, Math.PI, TAU); c.stroke(); }
      const shade = c.createRadialGradient(80, 120, 40, 80, 128, 160); shade.addColorStop(0, 'rgba(20,0,6,0)'); shade.addColorStop(1, 'rgba(14,0,5,.85)'); c.fillStyle = shade; c.fillRect(0, 0, W, H);
      halo(c, 84, 112, 90, '255,120,40', 0.4);
      const gold = ['#3a1406', '#7c360a', '#c8741a', '#f2b338', '#ffe48a', '#fffbe0'].map(rgb), cream = ['#5b2410', '#a8602a', '#e6b56a', '#ffe9b4', '#fffdf0'].map(rgb);
      const body = way([[36, 247, 0.6], [58, 240, 3], [86, 238, 6], [112, 226, 9], [122, 204, 11.5], [104, 186, 13], [74, 182, 14], [44, 172, 14.5], [28, 148, 15], [40, 124, 15.5], [70, 116, 16], [104, 112, 16], [130, 96, 15.5], [134, 70, 14.5], [116, 52, 13.5], [96, 50, 12]]);
      // Which side the back is on: the outside of the last bend, all the way down.
      const flame = (x, y, a, l, w, tones, bend = 0.4) => {
        c.save(); c.translate(x, y); c.rotate(a); const g = c.createLinearGradient(0, 0, l, 0); tones.forEach((t, i) => g.addColorStop(i / (tones.length - 1), t));
        const p = new Path2D(`M0 ${-w}C${l * 0.4} ${-w * 1.1} ${l * 0.7} ${-w * 0.4 + l * bend * 0.3} ${l} ${l * bend}C${l * 0.55} ${l * bend * 0.75 + w * 0.6} ${l * 0.25} ${w * 1.2} 0 ${w}Z`);
        c.strokeStyle = '#06231f'; c.lineWidth = 1.4; c.stroke(p); c.fillStyle = g; c.fill(p);
        c.strokeStyle = 'rgba(214,255,232,.55)'; c.lineWidth = 0.5; c.beginPath(); c.moveTo(l * 0.1, -w * 0.4); c.quadraticCurveTo(l * 0.6, -w * 0.1 + l * bend * 0.2, l * 0.88, l * bend * 0.8); c.stroke(); c.restore();
      };
      const jade = ['#0b4a43', '#17917a', '#53d6a6', '#d4ffe2'];
      const fins = (from, to) => { for (let i = from; i < to; i += 34) { const [x, y, r, tx, ty] = body[i]; const a = Math.atan2(ty, tx); flame(x - -ty * r * 0.86, y - tx * r * 0.86, a - Math.PI + 0.8, 5 + r * 1.05, 1.6 + r * 0.24, jade, -0.3); } };
      const look = (s, u, lit) => {
        if (u > 0.42) { const k = s / 4.2 % 1; return ramp(cream, (0.18 + lit * 0.86) * (k < 0.16 ? 0.45 : 0.82 + 0.3 * k)); }
        const [d] = scales(s, u, 4.6, 5.2); const edge = d > 0.86 ? 0.42 : 1; return ramp(gold, (0.06 + lit * 0.8) * edge * (1.18 - 0.42 * d) + (d < 0.35 ? 0.06 : 0));
      };
      const t = ['#ffe48a', '#d08420', '#6b2b08', '#2a0d04'];
      // A leg from the shoulder over the knee to the wrist, then the toes.
      const leg = (points, a, size) => {
        const [x, y] = points[points.length - 1];
        c.save(); c.translate(x, y); c.rotate(a); c.scale(size, size);
        for (const [fx, fy, fa, l] of [[-2, 5, 2.1, 0.8], [5, -5, -0.7, 1], [8, -1, -0.12, 1.1], [6, 4, 0.5, 1]]) {
          c.save(); c.translate(fx, fy); c.rotate(fa); c.scale(l, l); solid(c, 'M-5 -2.6C-1 -4.6 2 -2 5 -3.6C9 -4.2 11 -1.6 10 1C8 3 5 1.6 2 2.6C-1 3.4 -4 3 -5 2Z', t, 2.4, 0.8);
          solid(c, 'M8 -3C13 -4 17.5 -0.6 18.6 5C15 2 11.6 1.8 8.4 1.8Z', ['#ffffff', '#f0e8d4', '#8b7c66', '#2a0d04'], 1.4, 0.7); c.restore();
        }
        solid(c, 'M-7 -5C-2 -7 5 -7 8 -4C10 0 8 5 4 6.4C-1 7.4 -6 6 -7 4Z', t, 3, 0.8); c.restore();
        const l = way(points, 500), big = points[0][2] * 1.3;
        l.forEach(p => { if (p[5] < big) p[2] *= Math.sqrt(1 - Math.pow(1 - p[5] / big, 2)); });
        tube(c, l, (s, u, lit) => { const [d] = scales(s, u, 3.4, 4.2); return ramp(gold, (0.06 + lit * 0.8) * (d > 0.86 ? 0.5 : 1) * (1.16 - 0.4 * d)); }, '#2a0d04');
      };
      const fire = (list, tones) => list.forEach(([x, y, a, l, w, bend]) => flame(x, y, a, l, w, tones, bend));
      // The tuft at the end of the tail.
      fire([[40, 245, 3.75, 26, 3, 0.3], [40, 247, 2.75, 24, 3, -0.3], [40, 246, 3.2, 34, 3.4, 0.12]], jade);
      leg([[116, 210, 7], [130, 218, 6], [132, 232, 4.4]], 1.5, 0.8); leg([[34, 158, 7], [17, 166, 6], [14, 182, 4.4]], 1.75, 0.8);
      fins(50, 1560); tube(c, body, look, '#2a0d04');
      leg([[78, 184, 9], [66, 196, 7.4], [80, 212, 5]], 1.1, 0.95); leg([[70, 118, 10], [84, 134, 8], [70, 148, 5.4]], 2.3, 1);
      // The pearl it is after, with small flames around it.
      halo(c, 40, 96, 40, '150,255,225', 0.75);
      fire([[42, 90, -1.0, 16, 2.8, 0.3], [47, 95, -0.4, 17, 2.6, 0.3], [35, 91, -2.1, 13, 2.4, -0.3]], ['#2bb596', '#8ff5d2', '#f2fff9']);
      solid(c, circle(40, 97, 8.4), ['#ffffff', '#a9f7e0', '#1f8f86', '#073a36'], 6, 0.8); disc(c, 37.2, 93.4, 2.4, '#ffffff');
      // The head, 100 wide, looking to the left.
      c.save(); c.translate(17, 9); c.scale(0.92, 0.92);
      fire([[84, 62, 1.25, 34, 6, 0.3], [90, 58, 0.95, 44, 7, -0.3], [92, 24, -0.2, 40, 6.5, 0.45], [94, 52, 0.62, 52, 7.5, 0.28], [94, 32, 0.02, 48, 7.5, -0.35], [96, 42, 0.32, 54, 8, 0.3], [76, 64, 1.6, 26, 5, -0.25]], jade);
      const horn = ['#4a2a16', '#9a6c40', '#e2c391', '#fff6dc'].map(rgb), ring = (s, u, lit) => ramp(horn, (0.12 + lit * 0.9) * (s / 3.1 % 1 < 0.2 ? 0.6 : 1));
      for (const [dx, dy] of [[-15, 1], [0, 0]]) {
        tube(c, way([[84 + dx, 12 + dy, 3.4], [88 + dx, 3 + dy, 2.6], [97 + dx, -3 + dy, 0.6]], 300), ring, '#1f0f08');
        tube(c, way([[104 + dx, 11 + dy, 3], [114 + dx, 4 + dy, 2.2], [126 + dx, 3 + dy, 0.5]], 300), ring, '#1f0f08');
        tube(c, way([[66 + dx, 24 + dy, 6], [80 + dx, 15 + dy, 5.4], [98 + dx, 13 + dy, 4.4], [116 + dx, 17 + dy, 3], [134 + dx, 13 + dy, 0.6]], 600), ring, '#1f0f08');
      }
      const skin = ['#fff0a8', '#e09a2a', '#74300a', '#2a0d04'];
      // Mouth, tongue and lower jaw.
      path(c, 'M8 40C24 40 48 40 70 48L62 60C44 62 28 62 16 58Z', '#3d0410');
      solid(c, 'M66 54C52 50 44 56 36 52C28 48 20 50 12 45C18 55 26 57 34 58C46 62 58 60 66 54Z', ['#ff9c93', '#d8323f', '#7a0a1e', null], 3);
      fire([[24, 64, 1.9, 20, 3.4, 0.3], [34, 66, 1.6, 23, 3.8, 0.25], [45, 66, 1.35, 20, 3.6, 0.2]], jade);
      const tooth = (x, y, l, w, lean) => solid(c, `M${x - w} ${y}Q${x - w * 0.4} ${y + l * 0.5} ${x + lean} ${y + l}Q${x + w * 0.9} ${y + l * 0.45} ${x + w} ${y}Z`, ['#ffffff', '#f7efda', '#a08f72', '#2a0d04'], 1.2, 0.5);
      for (const [x, l] of [[26, 6], [33, 5], [40, 5], [47, 6], [54, 5]]) tooth(x, 58.5, -l, 1.7, 0.4); tooth(19, 59, -12, 2.4, -2);
      solid(c, 'M74 46C66 56 52 57 40 58C30 59 22 58 15 54C11 56 11 62 16 66C26 72 44 71 56 69C68 67 78 62 84 56Z', skin, 5, 1);
      for (let i = 0; i < 7; i++) path(c, `M${24 + i * 7} ${69.5 - i * 0.15}Q${26 + i * 7} 65 ${24.5 + i * 7} 61`, null, 'rgba(90,36,6,.6)', 0.8);
      // Upper teeth, then the upper half of the head over them.
      tooth(13, 42, 14, 2.8, 2.5); for (const [x, l] of [[22, 6], [29, 5], [36, 6], [44, 9], [52, 5.5], [59, 5]]) tooth(x, 43 + (x > 40 ? 1.5 : 0), l, 2, 0.6);
      const top = 'M98 26C90 16 78 13 68 15C60 16 55 20 50 25C44 28 38 26 33 22C27 16 17 15 11 20C5 24 3 31 6 37C8 42 13 45 19 44C27 42 33 45 40 47C48 49 56 45 64 49C70 53 72 60 80 64C90 68 98 66 102 58Z';
      const face = solid(c, top, skin, 7, 1.1);
      c.save(); c.clip(face);
      for (let y = 0; y < 9; y++) for (let x = 0; x < 9; x++) { const X = 66 + x * 5 + (y & 1) * 2.5, Y = 18 + y * 5.4; if (X < 74 && Y < 44) continue; const g = c.createRadialGradient(X - 1, Y - 1, 0, X, Y, 4); g.addColorStop(0, 'rgba(255,240,170,.75)'); g.addColorStop(0.7, 'rgba(226,150,40,.25)'); g.addColorStop(1, 'rgba(90,36,6,.0)'); disc(c, X, Y, 3.6, g); c.strokeStyle = 'rgba(80,30,6,.8)'; c.lineWidth = 0.8; c.beginPath(); c.arc(X, Y, 3, -1.1, 1.5); c.stroke(); }
      inner(c, face, 'rgba(70,24,4,.8)', 5, -2, -3); c.restore();
      // Folds over the nose, and the lip.
      for (const d of ['M37 25C34 30 34 34 37 38', 'M43 28C40 32 40 36 43 40', 'M49 27C46 32 46 37 49 42']) { path(c, d, null, 'rgba(84,32,6,.85)', 1.3); }
      path(c, 'M8 38C14 42 22 38 30 40C40 45 50 43 62 45', null, 'rgba(255,240,180,.8)', 1.2); path(c, 'M9 36C15 39.5 22 35.5 30 37.4C40 42 50 40 61 42', null, 'rgba(84,32,6,.6)', 0.9);
      fire([[24, 20, -1.1, 13, 2.8, 0.4], [30, 22, -0.8, 14, 2.8, 0.4], [36, 25, -0.65, 13, 2.6, 0.4]], jade);
      solid(c, 'M3 32C-1 22 8 11 20 14C31 17 32 30 22 34C16 36 12 33 13 30C10 33 6 34 3 32Z', skin, 4, 0.9); path(c, 'M12 27C13 21.5 21 21 23 25.4C21 30 15 30.6 12 27Z', '#2a0508'); path(c, 'M8 19C12 15.6 18 15.6 22 18.4', null, '#fffbe0', 1.6);
      // The eye under a burning brow.
      path(c, 'M47 36C52 27 62 23 73 24C73 32 68 38 60 39C55 39.6 50 38.6 47 36Z', '#1c0506'); c.save(); c.clip(new Path2D('M49.5 35.4C55 28.6 62 26 71 26.6C70.4 32 66 36.4 60 37.2C56 37.6 52 37 49.5 35.4Z'));
      c.fillStyle = '#f3ffe2'; c.fillRect(46, 20, 30, 22); const iris = c.createRadialGradient(61, 32, 0, 61, 32, 6.4); iris.addColorStop(0, '#fff6a0'); iris.addColorStop(0.5, '#ff9c1c'); iris.addColorStop(1, '#a01208'); disc(c, 61, 32, 6, iris); path(c, 'M61 25Q63 32 61 39Q59 32 61 25Z', '#140204'); disc(c, 58.8, 30.4, 1.3, '#fff');
      const lid = c.createLinearGradient(0, 24, 0, 33); lid.addColorStop(0, 'rgba(30,4,4,.85)'); lid.addColorStop(1, 'rgba(30,4,4,0)'); c.fillStyle = lid; c.fillRect(46, 20, 30, 14); c.restore();
      fire([[54, 24, -1.0, 17, 3.2, 0.35], [61, 20, -0.8, 22, 3.8, 0.35], [68, 17, -0.6, 28, 4.4, 0.35], [74, 18, -0.35, 32, 4.6, 0.3]], jade); solid(c, 'M43 35C46 24 58 14 78 15C74 20 64 23 57 27C52 30 49 34 43 35Z', ['#d4ffe2', '#1fa084', '#0a4a41', '#06231f'], 2.6, 0.8);
      fire([[70, 51, 0.7, 24, 4, 0.25], [66, 48, 1.1, 18, 3.2, 0.2], [76, 46, 0.25, 26, 4.4, -0.2]], jade);
      // Whiskers.
      for (const p of [[[12, 35, 1.8], [0, 42, 1.6], [-8, 56, 1.4], [-3, 72, 1.1], [-10, 88, 0.8], [-8, 100, 0.3]], [[8, 20, 1.7], [-2, 12, 1.5], [-10, 18, 1.2], [-9, 32, 0.9], [-12, 42, 0.3]]]) tube(c, way(p, 500), (s, u, lit) => ramp(gold, 0.35 + lit * 0.65), '#2a0d04');
      c.restore();
      for (let i = 0; i < 34; i++) disc(c, range(6, 154), range(8, 250), range(0.4, 1.1), `rgba(255,${range(150, 220)},90,${range(0.25, 0.8)})`);
      frame(c, '#d99a34'); return c;
    },
    skull() {
      const c = layer(); c.fillStyle = '#07080b'; c.fillRect(0, 0, W, H); halo(c, 80, 96, 104, '40,190,140', 0.34);
      // Smoke.
      for (let i = 0; i < 70; i++) { const y = range(150, 270), g = range(12, 30); halo(c, range(-10, 170), y, g, '60,96,96', 0.1 + 0.1 * rnd()); }
      const bone = ['#fffdf0', '#ddd0b0', '#6f5c48', '#0a0908'];
      const femur = (x0, y0, x1, y1) => {
        c.save(); c.translate(x0, y0); c.rotate(Math.atan2(y1 - y0, x1 - x0)); const l = Math.hypot(x1 - x0, y1 - y0);
        solid(c, `M0 -5C-5 -13 -16 -11 -15 -3C-20 1 -16 12 -7 9C-3 9 0 7 3 5.5C${l * 0.3} 3 ${l * 0.7} 3 ${l - 3} 5.5C${l} 8 ${l + 4} 11 ${l + 9} 9C${l + 17} 7 ${l + 17} -1 ${l + 13} -3C${l + 14} -12 ${l + 3} -13 ${l} -5C${l * 0.7} -3 ${l * 0.3} -3 0 -5Z`, bone, 5, 1);
        c.strokeStyle = 'rgba(90,72,52,.55)'; c.lineWidth = 0.6; for (let i = 0; i < 7; i++) { const x = range(8, l - 22); c.beginPath(); c.moveTo(x, range(-2.4, 2.6)); c.lineTo(x + range(5, 16), range(-2.4, 2.6)); c.stroke(); } c.restore();
      };
      femur(24, 172, 134, 232); c.save(); c.shadowColor = '#000'; c.shadowBlur = 24; femur(136, 172, 26, 232); c.restore();
      // The lower jaw behind, then the skull.
      const tooth = (x, y, w, h, up) => solid(c, `M${x - w} ${y}C${x - w * 1.1} ${y + h * 0.6} ${x - w * 0.8} ${y + h} ${x} ${y + h}C${x + w * 0.8} ${y + h} ${x + w * 1.1} ${y + h * 0.6} ${x + w} ${y}Z`, ['#fffef4', '#e9dcbc', '#8d7657', '#1a130e'], 1.6, 0.6);
      solid(c, 'M36 128C38 150 46 168 58 174C70 179 90 179 102 174C114 168 122 150 124 128L112 126C110 142 104 150 96 152L64 152C56 150 50 142 48 126Z', bone, 7, 1.2);
      path(c, 'M52 132L108 132L104 156L56 156Z', '#0b0706'); for (let i = 0; i < 8; i++) tooth(56.4 + i * 6.75, 160, 3, -12 + Math.abs(i - 3.5) * 0.8);
      const top = 'M80 20C40 20 20 46 21 78C21 92 25 100 30 106C32 112 31 118 35 122C40 127 48 126 52 128C54 134 54 140 57 142C66 146 94 146 103 142C106 140 106 134 108 128C112 126 120 127 125 122C129 118 128 112 130 106C135 100 139 92 139 78C140 46 120 20 80 20Z';
      const head = solid(c, top, bone, 13, 1.4); c.save(); c.clip(head);
      halo(c, 62, 46, 40, '255,255,248', 0.8); for (const [x, y, r] of [[28, 100, 18], [132, 100, 20], [80, 82, 14], [116, 60, 30]]) halo(c, x, y, r, '84,62,44', 0.6);
      c.strokeStyle = 'rgba(96,74,52,.35)'; c.lineWidth = 0.5; for (let i = 0; i < 60; i++) { const x = range(26, 134), y = range(24, 120); c.beginPath(); c.moveTo(x, y); c.lineTo(x + range(-5, 5), y + range(-3, 3)); c.stroke(); }
      // Cheekbones and temples.
      path(c, 'M30 106C38 114 48 114 54 122', null, 'rgba(84,62,44,.8)', 2.4); path(c, 'M130 106C122 114 112 114 106 122', null, 'rgba(70,50,36,.8)', 2.4); path(c, 'M32 103C40 110 50 110 57 118', null, 'rgba(255,253,236,.8)', 1.2); path(c, 'M27 64C33 74 32 84 28 94', null, 'rgba(84,62,44,.5)', 2.6); path(c, 'M133 64C127 74 128 84 132 94', null, 'rgba(84,62,44,.6)', 2.6); c.restore();
      const crack = 'M98 22L94 32L101 38L95 47L100 53L96 60M101 38L110 41L113 48M95 47L88 50'; path(c, crack, null, '#fff9e2', 2.4); path(c, crack, null, '#150d09', 1.5);
      // Eyes and nose, dark with a green fire inside.
      for (const s of [-1, 1]) {
        c.save(); c.translate(80, 0); c.scale(s, 1); const d = 'M12 82C10 70 22 64 34 66C46 68 50 78 47 89C44 101 34 107 24 105C15 103 13 94 12 82Z'; const p = new Path2D(d);
        path(c, 'M8 72C16 58 36 56 50 68', null, s < 0 ? 'rgba(255,253,236,.95)' : 'rgba(255,250,228,.7)', 3); solid(c, d, ['#2a1c14', '#090607', '#000', '#3a2a1e'], 5, 1.4); c.clip(p);
        halo(c, 30, 92, 24, '20,220,150', 0.9); c.restore();
        c.save(); c.translate(80 + s * 30, 100); glow(c, '#18ffa8', 7, () => { path(c, 'M-8 0C-12 -10 -4 -14 -6 -24C0 -20 -1 -32 4 -40C3 -30 10 -26 9 -16C13 -12 12 -4 7 1C2 4 -4 4 -8 0Z', '#12c987'); path(c, 'M-4 0C-7 -8 0 -12 0 -22C5 -16 7 -10 5 -2C2 2 -1 2 -4 0Z', '#9dffdc'); disc(c, 1, -4, 2.6, '#ffffff'); }); c.restore();
      }
      solid(c, 'M80 96C74 102 69 112 72 117C75 119 78 115 80 113C82 115 85 119 88 117C91 112 86 102 80 96Z', ['#2a1c14', '#090607', '#000', '#5a4636'], 3, 1); path(c, 'M80 97L80 112', null, '#7a624a', 1);
      for (let i = 0; i < 8; i++) tooth(54.6 + i * 7.25, 131, 3.4, 15.5 - Math.abs(i - 3.5) * 1.1);
      path(c, 'M50 130C60 126 100 126 110 130', null, 'rgba(84,62,44,.75)', 1.6); for (let i = 0; i < 7; i++) path(c, `M${58.2 + i * 7.25} 130L${58.2 + i * 7.25} 124`, null, 'rgba(84,62,44,.6)', 1);
      for (let i = 0; i < 40; i++) disc(c, range(8, 152), range(10, 240), range(0.4, 1.3), `rgba(70,255,190,${range(0.2, 0.9)})`); return c;
    },
    swords() {
      const c = layer(); sky(c, [0, '#0b1838'], [0.5, '#173069'], [1, '#080f26']);
      // Woven diamonds with small stars between them.
      for (let y = 0; y < 15; y++) for (let x = 0; x < 9; x++) { const X = x * 20, Y = y * 20 - 10 + (x & 1) * 10; path(c, `M${X} ${Y - 9}L${X + 9} ${Y}L${X} ${Y + 9}L${X - 9} ${Y}Z`, 'rgba(120,160,240,.05)', 'rgba(140,176,255,.13)', 0.6); spark(c, X, Y, 2.6, 'rgba(178,204,255,.22)'); }
      halo(c, 80, 124, 110, '120,170,255', 0.45);
      const gold = ['#fff3b0', '#d99c2e', '#6d3a0c', '#1c0d05'], steel = ['#ffffff', '#b4c2d4', '#4a5870', '#0a0f1a'];
      const shieldPath = k => `M80 ${122 - 58 * k}C${80 + 14 * k} ${122 - 50 * k} ${80 + 30 * k} ${122 - 48 * k} ${80 + 46 * k} ${122 - 50 * k}C${80 + 50 * k} ${122 - 4 * k} ${80 + 40 * k} ${122 + 42 * k} 80 ${122 + 66 * k}C${80 - 40 * k} ${122 + 42 * k} ${80 - 50 * k} ${122 - 4 * k} ${80 - 46 * k} ${122 - 50 * k}C${80 - 30 * k} ${122 - 48 * k} ${80 - 14 * k} ${122 - 50 * k} 80 ${122 - 58 * k}Z`;
      solid(c, shieldPath(1), gold, 5, 1.4); const field = new Path2D(shieldPath(0.86)); c.strokeStyle = '#3c1c06'; c.lineWidth = 1.6; c.stroke(field);
      c.save(); c.clip(field); c.fillStyle = '#b3202e'; c.fillRect(0, 0, W, H); c.fillStyle = '#e8ecf4'; c.fillRect(80, 40, 60, 80); c.fillRect(20, 120, 60, 90);
      // Fine patterns in the quarters.
      for (let y = 0; y < 30; y++) for (let x = 0; x < 20; x++) { const X = 30 + x * 5 + (y & 1) * 2.5, Y = 62 + y * 5, red = (X < 80) === (Y < 120); c.fillStyle = red ? 'rgba(255,150,140,.22)' : 'rgba(80,104,150,.2)'; c.beginPath(); c.moveTo(X, Y - 1.8); c.lineTo(X + 1.3, Y); c.lineTo(X, Y + 1.8); c.lineTo(X - 1.3, Y); c.fill(); }
      inner(c, field, 'rgba(10,6,20,.85)', 9, -4, -5); inner(c, field, 'rgba(255,255,255,.5)', 4, 2, 2); c.restore();
      path(c, 'M80 73L80 178M39 120L121 120', null, '#3c1c06', 5); path(c, 'M80 73L80 178M39 120L121 120', null, '#e0a83c', 3.4); path(c, 'M79 73L79 178M39 119L121 119', null, '#fff0ae', 0.9);
      for (const [x, y] of [[80, 69.5], [41, 76], [119, 76], [37, 104], [123, 104], [43, 142], [117, 142], [60, 169], [100, 169], [80, 183]]) solid(c, circle(x, y, 2.5), gold, 1.6, 0.5);
      const sword = () => {
        solid(c, 'M-6 0L-5 -118L0 -134L5 -118L6 0Z', steel, 2, 1); path(c, 'M0 -132L5 -118L6 0L0 0Z', 'rgba(50,64,92,.6)'); path(c, 'M-1.8 0L-1.4 -106L0 -112L1.4 -106L1.8 0Z', '#6f8098'); path(c, 'M-1.8 0L-1.4 -106', null, '#2c3a52', 0.6); path(c, 'M-4.6 -2L-3.8 -117', null, 'rgba(255,255,255,.95)', 0.9);
        for (let i = 0; i < 6; i++) path(c, `M0 ${-14 - i * 8}L1 ${-11 - i * 8}L0 ${-8 - i * 8}L-1 ${-11 - i * 8}Z`, '#ffd873');
        solid(c, 'M-24 -7C-20 -3 -12 -4 -7 -4L7 -4C12 -4 20 -3 24 -7C29 -3 27 4 21 4C15 3 11 5 7 6L-7 6C-11 5 -15 3 -21 4C-27 4 -29 -3 -24 -7Z', gold, 3, 1);
        solid(c, 'M-4.2 6L4.2 6L3.6 32L-3.6 32Z', ['#ff8c7a', '#8f1d28', '#33060c', '#120305'], 2, 1); for (let i = 0; i < 6; i++) { path(c, `M-4 ${11 + i * 4}L4 ${8 + i * 4}`, null, '#e0a83c', 1.1); }
        solid(c, circle(0, 37.5, 6), gold, 3, 1); solid(c, circle(0, 37.5, 2.8), ['#d6fff2', '#27b98e', '#064a3a', '#1c0d05'], 1.5, 0.5); solid(c, circle(0, 0.6, 4), ['#ffd3cc', '#e02a3e', '#5c0612', '#1c0d05'], 2, 0.7);
      };
      for (const s of [-1, 1]) { c.save(); c.shadowColor = 'rgba(0,0,8,.85)'; c.shadowBlur = 26; c.shadowOffsetY = 10; c.fillStyle = '#000'; c.translate(80 + s * 40, 186); c.rotate(-s * 0.46); c.fill(new Path2D('M-6 0L-5 -118L0 -134L5 -118L6 0Z')); c.shadowColor = 'transparent'; sword(); c.restore(); }
      // A ribbon over the crossing.
      const rib = ['#ff9a8c', '#c22536', '#5a0815', '#160307']; c.save(); c.translate(0, 13); solid(c, 'M20 212L36 206L40 222L24 232L28 221Z', rib, 4, 1); solid(c, 'M140 212L124 206L120 222L136 232L132 221Z', rib, 4, 1); solid(c, 'M32 204C56 216 104 216 128 204L132 219C106 232 54 232 28 219Z', rib, 5, 1);
      for (let i = -2; i <= 2; i++) spark(c, 80 + i * 17, 218.5 - Math.abs(i) * 1.7 * Math.abs(i) * 0.5, i ? 4 : 6.4, '#ffe49a'); c.restore();
      // A small crown above.
      solid(c, 'M58 48L52 24L66 35L72 17L80 32L88 17L94 35L108 24L102 48C90 52 70 52 58 48Z', gold, 4, 1); for (const [x, y] of [[52, 23], [72, 16], [88, 16], [108, 23]]) solid(c, circle(x, y, 2.6), gold, 1.5, 0.6); for (const [x, col] of [[66, '#27b98e'], [80, '#e02a3e'], [94, '#27b98e']]) solid(c, circle(x, 44, 2.4), ['#ffffff', col, '#1c0d05', '#1c0d05'], 1.4, 0.4);
      frame(c, '#e0a83c'); return c;
    },
    royal() {
      const c = layer(); sky(c, [0, '#2a0a52'], [0.5, '#4d1690'], [1, '#22073f']);
      // Damask: large leaves and buds in the velvet.
      const bud = (x, y, k, a) => { c.save(); c.translate(x, y); c.scale(k, k); for (const s of [1, -1]) { c.save(); c.scale(s, 1); path(c, 'M0 -20C8 -14 9 -4 0 4C5 -4 4 -12 0 -20ZM2 5C10 0 17 -6 15 -15C22 -7 17 6 6 9C14 9 21 14 19 20C15 15 8 14 2 13ZM0 14C6 17 7 24 0 30Z', `rgba(190,120,255,${a})`); c.restore(); } c.restore(); };
      for (let y = 0; y < 7; y++) for (let x = 0; x < 5; x++) bud(x * 40 + (y & 1 ? 20 : 0), y * 38 + 4, 0.92, 0.2);
      halo(c, 80, 104, 96, '216,150,255', 0.42);
      const gold = ['#fff6c0', '#e0a434', '#6d3a0c', '#1f0d06'];
      // Scrolls down both sides.
      for (const s of [1, -1]) { c.save(); c.translate(80, 0); c.scale(s, 1);
        for (let i = 0; i < 4; i++) { const y = 20 + i * 47; for (const [col, w] of [['#1f0d06', 4.4], ['#c98a28', 3], ['#fff0ae', 0.9]]) path(c, `M66 ${y}C78 ${y + 10} 74 ${y + 26} 64 ${y + 26}C56 ${y + 26} 55 ${y + 16} 62 ${y + 15}C66 ${y + 15} 67 ${y + 20} 63 ${y + 21}M64 ${y + 26}C74 ${y + 30} 74 ${y + 40} 66 ${y + 47}`, null, col, w); solid(c, `M70 ${y + 8}C60 ${y + 6} 56 ${y - 1} 58 ${y - 6}C64 ${y - 4} 70 ${y} 70 ${y + 8}Z`, gold, 2, 0.7); solid(c, circle(66, y, 2.2), ['#ffffff', '#f3ecff', '#8b78b8', '#1f0d06'], 1.4, 0.5); }
        c.restore(); }
      // The crown.
      const gem = (x, y, rx, ry, col, dark) => { const p = new Path2D(); p.ellipse(x, y, rx + 1.3, ry + 1.3, 0, 0, TAU); solid(c, p, gold, 1.4, 0.4); const q = new Path2D(); q.ellipse(x, y, rx, ry, 0, 0, TAU); solid(c, q, ['#ffffff', col, dark, '#1f0d06'], 1.8, 0.5); disc(c, x - rx * 0.3, y - ry * 0.35, rx * 0.26, '#fff'); };
      path(c, 'M38 112C52 100 108 100 122 112L118 128C100 118 60 118 42 128Z', '#12041f'); c.save(); c.shadowColor = 'rgba(8,0,20,.8)'; c.shadowBlur = 24; c.shadowOffsetY = 10;
      const vel = ['#ff9db0', '#b01e3c', '#3e0414', '#1f0d06']; solid(c, 'M44 112C36 84 52 62 66 70C70 60 90 60 94 70C108 62 124 84 116 112C100 104 60 104 44 112Z', vel, 8, 1); c.restore();
      for (const d of ['M42 112C30 84 40 58 58 56C70 55 78 60 80 54', 'M118 112C130 84 120 58 102 56C90 55 82 60 80 54', 'M80 106C78 88 78 70 80 54']) { path(c, d, null, '#1f0d06', 8); path(c, d, null, '#c98a28', 6); path(c, d, null, '#ffeaa0', 1.4); const pts = d.match(/-?\d+/g).map(Number), B = t => [0, 1].map(k => (1 - t) ** 3 * pts[k] + 3 * (1 - t) ** 2 * t * pts[k + 2] + 3 * (1 - t) * t * t * pts[k + 4] + t ** 3 * pts[k + 6]); for (const t of [0.16, 0.34, 0.52, 0.7, 0.88]) solid(c, circle(...B(t), 2), ['#ffffff', '#f0eaff', '#8b78b8', '#1f0d06'], 1.2, 0.5); }
      solid(c, circle(80, 49, 6), gold, 3, 1); solid(c, 'M78 44L77 38L72 39L72 34L77 35L76 29L84 29L83 35L88 34L88 39L83 38L82 44Z', gold, 2, 0.8);
      solid(c, 'M38 110C56 100 104 100 122 110L119 130C102 121 58 121 41 130Z', gold, 4, 1.1); path(c, 'M40 114C57 104 103 104 120 114M42 126C59 117 101 117 118 126', null, '#7a430f', 0.9);
      gem(80, 112.4, 5, 4, '#e8283f', '#5a0412'); gem(62, 114, 3.6, 3.2, '#2f8bff', '#07205e'); gem(98, 114, 3.6, 3.2, '#2f8bff', '#07205e'); gem(48, 118.6, 2.8, 2.6, '#22b98a', '#04402e'); gem(112, 118.6, 2.8, 2.6, '#22b98a', '#04402e');
      for (const [x, y] of [[42, 105], [60, 99.5], [100, 99.5], [118, 105]]) { solid(c, `M${x} ${y + 3}C${x - 7} ${y} ${x - 6} ${y - 8} ${x} ${y - 13}C${x + 6} ${y - 8} ${x + 7} ${y} ${x} ${y + 3}Z`, gold, 2, 0.8); solid(c, circle(x, y - 14, 2), ['#ffffff', '#f0eaff', '#8b78b8', '#1f0d06'], 1.2, 0.5); }
      // The lily.
      c.save(); c.translate(80, 176); c.scale(1.05, 1.05); c.shadowColor = 'rgba(8,0,20,.7)'; c.shadowBlur = 16; c.shadowOffsetY = 8;
      for (const s of [1, -1]) { c.save(); c.scale(s, 1); solid(c, 'M4 8C6 -8 14 -24 25 -22C35 -19 33 -5 24 -6C28 -10 25 -15 21 -13C14 -9 12 0 11 8Z', gold, 3.4, 1); solid(c, 'M3 14C8 16 16 20 14 28C9 28 4 22 2 18Z', gold, 2.6, 0.9); c.restore(); }
      solid(c, 'M0 -40C10 -26 12 -14 6 0L5 8L-5 8L-6 0C-12 -14 -10 -26 0 -40Z', gold, 4, 1); solid(c, 'M-4 13L4 13C5 22 4 30 0 36C-4 30 -5 22 -4 13Z', gold, 2.6, 0.9); path(c, 'M0 -34C2 -20 2 -8 0 4', null, '#8a4c12', 0.9); solid(c, 'M-14 7L14 7L14 14L-14 14Z', gold, 2, 0.9); c.shadowColor = 'transparent'; gem(0, 10.5, 2.4, 2, '#e8283f', '#5a0412'); c.restore();
      // Ermine along the hem.
      const fur = c.createLinearGradient(0, 214, 0, H); fur.addColorStop(0, '#ffffff'); fur.addColorStop(1, '#cfc6dc'); c.fillStyle = fur; c.beginPath(); c.moveTo(0, H); c.lineTo(0, 224); for (let x = 0; x <= W; x += 2) c.lineTo(x, 224 + range(-3, 2)); c.lineTo(W, H); c.fill();
      for (let i = 0; i < 700; i++) { const x = range(0, W), y = range(223, H); c.strokeStyle = rnd() > 0.5 ? 'rgba(255,255,255,.9)' : 'rgba(150,138,176,.45)'; c.lineWidth = 0.5; c.beginPath(); c.moveTo(x, y); c.lineTo(x + range(-1.4, 1.4), y + range(2, 5)); c.stroke(); }
      for (const [x, y] of [[16, 236], [44, 236], [72, 236], [100, 236], [128, 236], [152, 236], [30, 248], [58, 248], [86, 248], [114, 248], [142, 248]]) path(c, `M${x} ${y - 5}C${x + 3} ${y} ${x + 2} ${y + 4} ${x + 1.4} ${y + 7}L${x} ${y + 4}L${x - 1.4} ${y + 7}C${x - 2} ${y + 4} ${x - 3} ${y} ${x} ${y - 5}Z`, '#1a1420');
      return c;
    },
    hearts() {
      const c = layer(); sky(c, [0, '#3d0626'], [0.5, '#8a1148'], [1, '#2c041c']);
      const shape = (x, y, k) => new Path2D(`M${x} ${y + 34 * k}C${x - 20 * k} ${y + 18 * k} ${x - 38 * k} ${y + 4 * k} ${x - 38 * k} ${y - 14 * k}C${x - 38 * k} ${y - 29 * k} ${x - 27 * k} ${y - 36 * k} ${x - 18 * k} ${y - 36 * k}C${x - 9 * k} ${y - 36 * k} ${x - 3 * k} ${y - 30 * k} ${x} ${y - 23 * k}C${x + 3 * k} ${y - 30 * k} ${x + 9 * k} ${y - 36 * k} ${x + 18 * k} ${y - 36 * k}C${x + 27 * k} ${y - 36 * k} ${x + 38 * k} ${y - 29 * k} ${x + 38 * k} ${y - 14 * k}C${x + 38 * k} ${y + 4 * k} ${x + 20 * k} ${y + 18 * k} ${x} ${y + 34 * k}Z`);
      // Quilted silk with a pearl on every knot.
      for (let y = -1; y < 12; y++) for (let x = -1; x < 7; x++) { const X = x * 27 + (y & 1 ? 13.5 : 0), Y = y * 23; const p = new Path2D(`M${X} ${Y - 23}L${X + 13.5} ${Y}L${X} ${Y + 23}L${X - 13.5} ${Y}Z`); inner(c, p, 'rgba(20,0,14,.5)', 5, -1.5, -2.5); inner(c, p, 'rgba(255,150,200,.22)', 4, 1.2, 1.6); }
      for (let y = -1; y < 12; y++) for (let x = -1; x < 7; x++) for (const o of [0]) { const X = x * 27 + (y & 1 ? 0 : 13.5), Y = y * 23 + o; if (Y < 232) solid(c, circle(X, Y, 1.9), ['#ffffff', '#ffd3e6', '#a04a78', '#2c041c'], 1.4, 0.4); }
      halo(c, 80, 106, 108, '255,60,130', 0.7);
      const gold = ['#fff3c4', '#e2a548', '#7a4010', '#2a0c08'];
      // A lace of gold around the stone.
      for (let i = 0; i < 44; i++) { const a = i / 44 * TAU, k = 1.36, x = 80 + 38 * k * 1.04 * Math.pow(Math.sin(a), 3), y = 101 - k * (29 * Math.cos(a) - 11.6 * Math.cos(2 * a) - 4.6 * Math.cos(3 * a) - 2.2 * Math.cos(4 * a)); solid(c, circle(x, y, i % 2 ? 2.1 : 3.4), i % 2 ? ['#ffffff', '#ffeaf3', '#b07a98', '#2a0c08'] : gold, 2, 0.7); }
      c.save(); c.shadowColor = 'rgba(30,0,14,.9)'; c.shadowBlur = 30; c.shadowOffsetY = 12; solid(c, shape(80, 108, 1.42), gold, 4, 1.2); c.restore();
      const stone = shape(80, 107.4, 1.26); c.strokeStyle = '#3a0410'; c.lineWidth = 2; c.stroke(stone); c.save(); c.clip(stone);
      // Facets: a flat table in the middle and three rings of cuts around it.
      const rim = [], girth = []; for (let i = 0; i <= 720; i++) { const a = i / 720 * TAU; rim.push([80 + 48 * Math.pow(Math.sin(a), 3), 104 - (36.8 * Math.cos(a) - 14.7 * Math.cos(2 * a) - 5.8 * Math.cos(3 * a) - 2.8 * Math.cos(4 * a))]); girth.push(i ? girth[i - 1] + Math.hypot(rim[i][0] - rim[i - 1][0], rim[i][1] - rim[i - 1][1]) : 0); }
      const edge = (i, k) => { const l = ((i / 24) % 1) * girth[720], p = rim[girth.findIndex(v => v >= l)]; return [80 + (p[0] - 80) * k, 100 + (p[1] - 100) * k]; };
      const reds = ['#3e0010', '#8d0426', '#d8123f', '#ff4a6e', '#ff9db0', '#fff0f4'].map(rgb); const tri = (a, b, d, t) => { c.fillStyle = css(ramp(reds, t)); c.strokeStyle = c.fillStyle; c.lineWidth = 0.5; c.beginPath(); c.moveTo(...a); c.lineTo(...b); c.lineTo(...d); c.closePath(); c.fill(); c.stroke(); };
      const rings = [1.12, 0.8, 0.52, 0]; for (let r = 0; r < 3; r++) for (let i = 0; i < 24; i++) { const o = r * 0.5, a = edge(i + o, rings[r]), b = edge(i + 1 + o, rings[r]), m = edge(i + 0.5 + o, rings[r + 1]), n = edge(i + 1.5 + o, rings[r + 1]); const an = (i + o) / 24 * TAU, sun = 0.5 + 0.34 * Math.cos(an + 0.75); tri(a, b, m, Math.min(1, sun * range(0.55, 1.25))); tri(b, n, m, Math.min(1, sun * range(0.4, 1.05))); }
      c.strokeStyle = 'rgba(255,200,214,.4)'; c.lineWidth = 0.5; for (let r = 0; r < 3; r++) for (let i = 0; i < 24; i++) { c.beginPath(); c.moveTo(...edge(i + r * 0.5, rings[r])); c.lineTo(...edge(i + 0.5 + r * 0.5, rings[r + 1])); c.stroke(); }
      halo(c, 54, 80, 26, '255,230,238', 0.65); halo(c, 96, 128, 30, '255,40,90', 0.6); inner(c, stone, 'rgba(50,0,14,.8)', 8, -3, -4); inner(c, stone, 'rgba(255,220,230,.8)', 3, 1.5, 1.5); c.restore();
      for (const p of [[50, 74, 13], [104, 88, 8], [84, 140, 6]]) glow(c, '#fff', 3, () => spark(c, ...p, '#fff'));
      for (const [x, y, k, a] of [[24, 34, 0.24, -0.3], [136, 30, 0.28, 0.25], [80, 24, 0.18, 0], [22, 186, 0.28, 0.25], [138, 188, 0.24, -0.25], [80, 192, 0.32, 0]]) { c.save(); c.translate(x, y); c.rotate(a); solid(c, shape(0, 0, k * 1.18), gold, 2, 0.8); const q = solid(c, shape(0, -0.2, k), ['#ffd3dd', '#ee2456', '#6d0420', '#3a0410'], 3, 0.6); disc(c, -16 * k, -20 * k, 4.4 * k, 'rgba(255,255,255,.9)'); c.restore(); }
      // Lace at the hem.
      c.fillStyle = '#fff4f8'; for (let x = -10; x <= 170; x += 20) { disc(c, x, 236, 11.4, '#fff4f8'); } c.fillRect(0, 238, W, 18);
      for (let x = -10; x <= 170; x += 20) { for (let i = 0; i < 9; i++) { const a = Math.PI + i / 8 * Math.PI; disc(c, x + Math.cos(a) * 8.6, 236 + Math.sin(a) * 8.6, 1, '#a02860'); } c.fillStyle = '#a02860'; c.fill(shape(x, 236, 0.11)); for (let i = 0; i < 6; i++) { const a = i / 6 * TAU; const p = new Path2D(); p.ellipse(x + 10 + Math.cos(a) * 3.4, 247 + Math.sin(a) * 3.4, 2, 1.1, a, 0, TAU); c.fill(p); } disc(c, x + 10, 247, 0.9, '#a02860'); }
      return c;
    },
    moon() {
      const c = layer(); sky(c, [0, '#070a20'], [0.5, '#1a2154'], [0.8, '#3a3f86'], [1, '#141533']); stars(c, 150, 4, 170); halo(c, 80, 88, 130, '190,200,255', 0.55);
      const m = layer(), R = 60, X = 80, Y = 88, disk = circle(X, Y, R); const g = m.createRadialGradient(X - 20, Y - 22, 4, X, Y, R); g.addColorStop(0, '#fffdf0'); g.addColorStop(0.6, '#ece4c8'); g.addColorStop(1, '#b9ac94'); m.fillStyle = g; m.fill(disk); m.clip(disk);
      // Seas, craters with a bright and a dark rim, and rays from the youngest one.
      for (const [x, y, r, k] of [[60, 66, 20, 6], [78, 58, 14, 5], [96, 72, 15, 5], [58, 92, 18, 6], [104, 96, 11, 4], [82, 84, 10, 4]]) for (let i = 0; i < k * 4; i++) halo(m, x + range(-r, r) * 0.6, y + range(-r, r) * 0.6, r * range(0.5, 0.9), '132,124,126', 0.2);
      for (let i = 0; i < 26; i++) { const a = i / 26 * TAU + range(-0.1, 0.1), l = range(14, 44); m.strokeStyle = `rgba(255,253,240,${range(0.15, 0.45)})`; m.lineWidth = range(0.5, 1.5); m.beginPath(); m.moveTo(92 + Math.cos(a) * 4, 126 + Math.sin(a) * 4); m.lineTo(92 + Math.cos(a) * l, 126 + Math.sin(a) * l); m.stroke(); }
      const crater = (x, y, r) => { const q = m.createRadialGradient(x + r * 0.25, y + r * 0.25, 0, x, y, r); q.addColorStop(0, 'rgba(226,216,190,.9)'); q.addColorStop(0.75, 'rgba(140,128,116,.8)'); q.addColorStop(1, 'rgba(140,128,116,0)'); disc(m, x, y, r, q); m.lineWidth = Math.max(0.4, r * 0.18); m.strokeStyle = 'rgba(255,253,240,.95)'; m.beginPath(); m.arc(x, y, r, 0.1, 2.0); m.stroke(); m.strokeStyle = 'rgba(92,82,82,.75)'; m.beginPath(); m.arc(x, y, r * 0.92, 3.2, 5.3); m.stroke(); };
      crater(92, 126, 5); crater(46, 112, 5.6); crater(118, 78, 4.4); crater(66, 122, 4); crater(110, 112, 3.4); crater(36, 80, 3.6); for (let i = 0; i < 70; i++) crater(X + range(-56, 56), Y + range(-56, 56), 0.5 + 2.6 * Math.pow(rnd(), 3));
      inner(m, disk, 'rgba(40,34,70,.75)', 12, -5, -6); glow(c, '#e6e4ff', 10, () => c.drawImage(m.canvas, 0, 0, W, H));
      // Thin clouds across it.
      for (const [y, a] of [[70, 0.3], [112, 0.5], [146, 0.6]]) for (let i = 0; i < 16; i++) { c.save(); c.translate(range(-10, 170), y + range(-3, 3)); c.scale(1, 0.13); halo(c, 0, 0, range(16, 38), '58,62,128', a); c.restore(); }
      cloud(c, 18, 178, 90, ['#8288cc', '#555a9e', '#30346e']); cloud(c, 146, 184, 100, ['#8d92d6', '#5a5fa6', '#343876']);
      hill(c, 200, 5, 17, 0.8, '#1c1d4a');
      // The castle: towers with battlements, roofs, windows and a bridge.
      const wall = '#0c0c22', lit = '#ffcf63';
      const window = (x, y, w, h) => glow(c, '#ff9d2e', 2.4, () => path(c, `M${x - w} ${y + h}L${x - w} ${y}C${x - w} ${y - w * 1.6} ${x + w} ${y - w * 1.6} ${x + w} ${y}L${x + w} ${y + h}Z`, lit));
      const tower = (x, y, w, roof, base = 236) => {
        const q = c.createLinearGradient(x - w, 0, x + w, 0); q.addColorStop(0, '#3b3d78'); q.addColorStop(0.3, '#1b1b40'); q.addColorStop(1, wall); c.fillStyle = q; c.fillRect(x - w, y, w * 2, base - y); c.fillRect(x - w - 1.4, y, w * 2 + 2.8, 3);
        c.strokeStyle = 'rgba(120,126,200,.2)'; c.lineWidth = 0.4; for (let r = 0, yy = y + 6; yy < base; yy += 3.4, r++) { c.beginPath(); c.moveTo(x - w, yy); c.lineTo(x + w, yy); for (let xx = x - w + (r & 1) * 2; xx < x + w; xx += 4) { c.moveTo(xx, yy); c.lineTo(xx, yy + 3.4); } c.stroke(); }
        if (roof) { const h = c.createLinearGradient(x - w, 0, x + w, 0); h.addColorStop(0, '#6a5fb4'); h.addColorStop(0.4, '#33296a'); h.addColorStop(1, '#110d2a'); path(c, `M${x - w - 2.6} ${y + 0.6}C${x - w * 0.5} ${y - roof * 0.45} ${x - w * 0.2} ${y - roof * 0.7} ${x} ${y - roof}C${x + w * 0.2} ${y - roof * 0.7} ${x + w * 0.5} ${y - roof * 0.45} ${x + w + 2.6} ${y + 0.6}Z`, h); path(c, `M${x} ${y - roof}L${x} ${y - roof - 6}`, null, wall, 0.8); path(c, `M${x} ${y - roof - 6}L${x + 5} ${y - roof - 4.4}L${x} ${y - roof - 2.6}Z`, '#d83a56'); }
        else for (let xx = x - w - 1.4; xx < x + w; xx += 4) { c.fillStyle = '#1b1b40'; c.fillRect(xx, y - 3, 2.4, 3.2); }
      };
      tower(80, 178, 34, 0); tower(56, 160, 6.5, 24); tower(106, 154, 7, 28); tower(92, 142, 5.4, 26); tower(70, 134, 8, 36); tower(80, 170, 5, 16); tower(44, 186, 6, 18); tower(118, 182, 6.4, 20); tower(128, 202, 5, 0); tower(34, 206, 5, 0);
      for (const [x, y, w, h] of [[70, 144, 1.8, 5], [70, 160, 1.6, 4], [56, 170, 1.4, 4], [56, 186, 1.4, 4], [92, 152, 1.3, 4], [106, 166, 1.6, 4.4], [106, 182, 1.4, 4], [44, 196, 1.3, 3.6], [118, 194, 1.4, 4], [80, 178, 1.3, 3.6], [66, 198, 1.5, 4.4], [94, 198, 1.5, 4.4], [66, 214, 1.4, 4], [94, 214, 1.4, 4]]) window(x, y, w, h);
      path(c, 'M73 236L73 216C73 206 87 206 87 216L87 236Z', '#05050f'); glow(c, '#ff9d2e', 3, () => path(c, 'M75.6 236L75.6 217C75.6 210 84.4 210 84.4 217L84.4 236Z', '#e88a2a')); path(c, 'M80 212L80 236M76 219L84 219M76 226L84 226', null, '#3b1c10', 0.8);
      const land = (y, a, l, o, col) => hill(c, y, a, l, o, col); land(234, 4, 15, 2.2, '#11122e'); for (let i = 0; i < 16; i++) { const x = i < 8 ? range(-4, 40) : range(118, 166); pine(c, x, range(238, 252), range(18, 44), i & 1 ? '#0a0b20' : '#0e1029'); }
      path(c, 'M76 236C70 242 92 246 84 252C80 256 70 258 60 262L112 262C106 254 100 248 92 244C86 241 85 239 84 236Z', '#3a3c78'); land(252, 2, 9, 1, '#070818');
      const bat = (x, y, k, a) => { c.save(); c.translate(x, y); c.rotate(a); c.scale(k, k); path(c, 'M0 -2L1.4 -4L2 -1.6C6 -5 11 -6 16 -4C13 -2 12 0 12 3C9 0.6 7 1 6 4C4 2 2 3 0 6C-2 3 -4 2 -6 4C-7 1 -9 0.6 -12 3C-12 0 -13 -2 -16 -4C-11 -6 -6 -5 -2 -1.6L-1.4 -4Z', '#0a0a1c'); c.restore(); };
      bat(48, 60, 0.8, -0.2); bat(110, 48, 0.62, 0.25); bat(120, 116, 0.7, 0.1); bat(34, 128, 0.6, -0.1); bat(84, 34, 0.42, 0.1); bat(66, 100, 0.4, 0.2);
      frame(c, '#a9a6e6'); return c;
    },
    galaxy() {
      const c = layer(); sky(c, [0, '#05041a'], [0.5, '#100a34'], [1, '#04030f']);
      for (let i = 0; i < 46; i++) halo(c, range(-10, 170), range(-10, 266), range(20, 60), ['70,40,170', '30,70,190', '150,40,150', '20,110,160'][i % 4], range(0.06, 0.17));
      stars(c, 420, 2, 254);
      // The same place for everybody: a planet with rings and its moon.
      const ring = (front) => { c.save(); c.translate(112, 214); c.rotate(-0.36); c.scale(1, 0.27); c.beginPath(); c.rect(-90, front ? 0 : -90, 180, 90); c.clip(); for (let r = 26; r < 41; r += 0.45) { const v = 0.5 + 0.5 * Math.sin(r * 2.1) * Math.sin(r * 0.9 + 1); if (Math.abs(r - 34) < 0.9) continue; c.strokeStyle = `rgba(${200 + 50 * v},${170 + 50 * v},${190 + 50 * v},${0.25 + 0.65 * v})`; c.lineWidth = 0.55; c.beginPath(); c.arc(0, 0, r, 0, TAU); c.stroke(); } c.restore(); };
      ring(false); const ball = circle(112, 214, 20); c.save(); c.clip(ball); c.translate(112, 214); c.rotate(-0.36); const bands = ['#6fe3d4', '#3fb3bd', '#a6f2dc', '#2b8ea6', '#7fe0d0', '#d7fff0', '#46b9b8', '#2a7f9c', '#8eeadb', '#3a9fb0'];
      for (let y = -21; y < 21; y += 0.5) { c.fillStyle = bands[Math.floor((y + 21) / 4.2 + 0.35 * Math.sin(y * 1.7))] || bands[0]; c.fillRect(-22, y, 44, 0.6); } for (let i = 0; i < 40; i++) { c.fillStyle = `rgba(255,255,255,${range(0.05, 0.25)})`; const p = new Path2D(); p.ellipse(range(-18, 18), range(-18, 18), range(2, 7), 0.5, 0, 0, TAU); c.fill(p); } const spot = new Path2D(); spot.ellipse(6, 6, 4.4, 2.4, 0, 0, TAU); solid(c, spot, ['#fff0dc', '#ff9e7c', '#a03c5a', null], 1.6); c.restore();
      inner(c, ball, 'rgba(4,4,30,.95)', 13, -8, -8); inner(c, ball, 'rgba(220,255,250,.8)', 3, 1, 1.2); ring(true); solid(c, circle(140, 184, 4), ['#ffffff', '#c4bcd8', '#3a3058', null], 3); disc(c, 141, 185, 0.9, 'rgba(90,80,120,.6)');
      [[24, 26, 7], [140, 40, 5], [22, 196, 5], [50, 236, 4], [132, 150, 4]].forEach(s => glow(c, '#9fc0ff', 4, () => spark(c, ...s, '#fff'))); frame(c, '#8f86e8'); return c;
    },
    'galaxy-over'() {
      // Turned by the game around its middle at 80, 98.
      const c = layer(); c.save(); c.translate(80, 98); c.globalCompositeOperation = 'lighter';
      const swirl = (a, r) => [Math.cos(a) * r, Math.sin(a) * r];
      for (let i = 0; i < 900; i++) { const arm = i & 1, k = Math.pow(rnd(), 0.8), a = arm * Math.PI + k * 5.4 + range(-0.6, 0.6), r = 4 + k * 66; const [x, y] = swirl(a, r); halo(c, x, y, 4 + 11 * k, k < 0.3 ? '255,190,220' : k < 0.65 ? '220,90,230' : '90,90,255', 0.075); }
      for (let i = 0; i < 15000; i++) { const arm = i & 1, k = Math.pow(rnd(), 0.75), w = 0.34 + 0.9 * rnd() * rnd(), a = arm * Math.PI + k * 5.4 + (rnd() + rnd() + rnd() - 1.5) * w * 1.6, r = 2 + k * 70; const [x, y] = swirl(a, r); const v = rnd(); disc(c, x, y, 0.22 + 0.6 * v * v * v, k < 0.25 ? `rgba(255,236,214,${range(0.3, 0.9)})` : v > 0.93 ? 'rgba(255,255,255,.95)' : k < 0.6 ? `rgba(255,150,235,${range(0.25, 0.75)})` : `rgba(140,160,255,${range(0.2, 0.7)})`); }
      for (let i = 0; i < 40; i++) { const arm = i & 1, k = range(0.25, 0.95), a = arm * Math.PI + k * 5.4 + range(-0.12, 0.12); const [x, y] = swirl(a, 4 + k * 66); halo(c, x, y, range(2, 4), i % 3 ? '255,120,190' : '120,230,255', 0.7); }
      c.globalCompositeOperation = 'source-over'; for (let i = 0; i < 260; i++) { const arm = i & 1, k = range(0.12, 0.85), a = arm * Math.PI + k * 5.4 - 0.36 + range(-0.06, 0.06); const [x, y] = swirl(a, 4 + k * 66); halo(c, x, y, range(2, 4.6), '16,6,40', 0.16); }
      halo(c, 0, 0, 30, '255,214,190', 0.9); halo(c, 0, 0, 14, '255,250,236', 1); disc(c, 0, 0, 3.4, '#ffffff'); c.restore(); return c;
    },
    aurora() {
      const c = layer(); sky(c, [0, '#030817'], [0.5, '#08263c'], [0.72, '#135058'], [1, '#04101c']); stars(c, 190, 3, 150); return c;
    },
    'aurora-over'() {
      // Curtains of light. The game lets them sway.
      const c = layer(); c.globalCompositeOperation = 'lighter';
      const curtain = (pts, tall, cols, a) => { const w = way(pts, 900); for (let i = 0, last = -99; i < w.length; i++) { const [x, y, k] = w[i]; if (x < last + 0.22) continue; last = x; const h = tall * k * (0.75 + 0.25 * Math.sin(i * 0.045) + 0.16 * Math.sin(i * 0.21) + 0.1 * Math.sin(i * 0.9)); const g = c.createLinearGradient(0, y - h, 0, y + 5); g.addColorStop(0, `rgba(${cols[2]},0)`); g.addColorStop(0.35, `rgba(${cols[2]},${a * 0.35})`); g.addColorStop(0.72, `rgba(${cols[1]},${a * 0.75})`); g.addColorStop(0.93, `rgba(${cols[0]},${a * (0.8 + 0.2 * Math.sin(i * 0.33))})`); g.addColorStop(1, `rgba(${cols[0]},0)`); c.fillStyle = g; c.fillRect(x - 0.6, y - h, 1.2, h + 5); } };
      curtain([[-20, 96, 0.7], [30, 70, 0.8], [70, 92, 0.9], [110, 62, 0.8], [180, 84, 0.7]], 84, ['80,255,190', '60,190,255', '170,70,255'], 0.13);
      curtain([[-20, 128, 0.8], [18, 140, 1], [52, 112, 1.1], [40, 96, 0.9], [84, 104, 1], [120, 134, 1.1], [150, 118, 1], [185, 130, 0.8]], 92, ['140,255,170', '40,240,170', '120,90,255'], 0.24);
      curtain([[-20, 150, 0.5], [40, 158, 0.6], [96, 146, 0.7], [130, 156, 0.6], [185, 146, 0.5]], 60, ['190,255,190', '50,255,160', '40,170,220'], 0.17); return c;
    },
    'aurora-front'() {
      const c = layer(); const peak = (pts, lit, dark, snow) => {
        path(c, 'M' + pts.map(p => p.join(' ')).join('L') + `L170 214L-10 214Z`, dark);
        for (let i = 1; i < pts.length - 1; i++) { const [x, y] = pts[i], a = pts[i - 1], b = pts[i + 1]; if (y > a[1] || y > b[1]) continue; const low = Math.min(a[1], b[1], 208);
          path(c, `M${x} ${y}L${a[0]} ${a[1]}L${x - 6} ${low + 10}L${x + 3} ${y + (low - y) * 0.7}L${x - 2} ${y + (low - y) * 0.35}Z`, lit);
          const h = (low - y) * 0.62; let d = `M${x} ${y}`; const L = t => [x + (a[0] - x) * t, y + (a[1] - y) * t], R = t => [x + (b[0] - x) * t, y + (b[1] - y) * t]; d += `L${L(0.6).join(' ')}L${x - h * 0.42} ${y + h * 0.62}L${x - h * 0.34} ${y + h}L${x - h * 0.16} ${y + h * 0.68}L${x - 1} ${y + h * 1.12}L${x + h * 0.14} ${y + h * 0.7}L${x + h * 0.32} ${y + h * 0.96}L${x + h * 0.4} ${y + h * 0.6}L${R(0.56).join(' ')}Z`;
          path(c, d, snow[0]); path(c, `M${x} ${y}L${R(0.56).join(' ')}L${x + h * 0.4} ${y + h * 0.6}L${x + h * 0.32} ${y + h * 0.96}L${x + h * 0.14} ${y + h * 0.7}L${x + 2} ${y + h * 0.5}L${x + 3} ${y + h * 0.24}Z`, snow[1]); } };
      peak([[-10, 180], [18, 146], [34, 168], [58, 132], [82, 166], [104, 142], [128, 172], [148, 150], [170, 176]], '#2b6a7c', '#123a50', ['#a9e4e2', '#4d93a4']);
      peak([[-10, 196], [6, 176], [26, 194], [44, 172], [66, 196], [90, 166], [116, 196], [138, 176], [170, 200]], '#1c4d62', '#0b2638', ['#d6fff2', '#5fa7ae']);
      // The lake holds the light of the sky.
      const g = c.createLinearGradient(0, 204, 0, 246); g.addColorStop(0, '#2ec493'); g.addColorStop(0.3, '#1b7f7e'); g.addColorStop(1, '#0a2740'); c.fillStyle = g; c.fillRect(0, 204, W, 60);
      for (let i = 0; i < 130; i++) { const y = 206 + 44 * Math.pow(rnd(), 1.2), w = range(4, 22); c.fillStyle = rnd() > 0.45 ? `rgba(160,255,214,${range(0.1, 0.5)})` : `rgba(4,20,40,${range(0.15, 0.5)})`; c.fillRect(range(-10, W), y, w, range(0.4, 1)); }
      const snowy = (x, b, h) => { pine(c, x, b, h, '#051520'); const n = Math.round(h / 5); for (let k = 1; k < n; k++) { const y = b - h + h * 0.93 * k / n, w = h * 0.17 * k / n; for (const s of [-1, 1]) path(c, `M${x + s * 0.4} ${y - 2.6}Q${x + s * w * 0.6} ${y - 1.4} ${x + s * w} ${y + 1}Q${x + s * w * 0.5} ${y - 0.2} ${x + s * 0.4} ${y - 0.4}Z`, s < 0 ? '#c9fbee' : '#5d9ea6'); } };
      for (const [x, b, h] of [[4, 222, 50], [18, 226, 38], [30, 224, 26], [154, 222, 56], [140, 226, 40], [127, 224, 26], [10, 250, 66], [150, 252, 72], [28, 250, 40], [132, 250, 38]]) snowy(x, b, h);
      const s = c.createLinearGradient(0, 236, 0, H); s.addColorStop(0, '#d8fff4'); s.addColorStop(1, '#5aa3ae'); c.fillStyle = s; c.beginPath(); c.moveTo(0, 240); c.bezierCurveTo(40, 232, 62, 246, 92, 246); c.bezierCurveTo(120, 246, 136, 234, 160, 238); c.lineTo(W, H); c.lineTo(0, H); c.fill();
      // A cabin with light in its window.
      path(c, 'M44 236L62 236L62 246L44 246Z', '#2a1a18'); for (let i = 0; i < 4; i++) path(c, `M44 ${238 + i * 2.4}L62 ${238 + i * 2.4}`, null, '#5a3a2a', 0.5); path(c, 'M40 237.4L53 226L66 237.4L62 238L53 230L44 238Z', '#eafffa'); path(c, 'M45 237L53 230L61 237Z', '#2a1a18'); glow(c, '#ffb03a', 4, () => { path(c, 'M47 239.6L51 239.6L51 243.4L47 243.4Z', '#ffdc7a'); path(c, 'M55 239L58.6 239L58.6 246L55 246Z', '#ffb84a'); }); path(c, 'M58 231L58 226L60.6 226L60.6 233Z', '#2a1a18'); for (let i = 0; i < 7; i++) halo(c, 59.4 + i * 0.9 + Math.sin(i) * 1.4, 224 - i * 4, 2 + i * 0.8, '200,240,240', 0.3 - i * 0.03);
      frame(c, '#8ff0d2'); return c;
    },
    ocean() {
      const c = layer(); sky(c, [0, '#7fe9ea'], [0.12, '#2fbcd8'], [0.45, '#0f6fae'], [0.8, '#07315f'], [1, '#041a38']);
      // The light of the surface falls down in beams.
      c.save(); c.globalCompositeOperation = 'lighter'; for (let i = 0; i < 13; i++) { const x = range(-10, 170), w = range(4, 15), g = c.createLinearGradient(0, 0, 0, range(130, 220)); g.addColorStop(0, `rgba(190,255,250,${range(0.14, 0.34)})`); g.addColorStop(1, 'rgba(120,220,255,0)'); path(c, `M${x} -4L${x + w} -4L${x + w * 2.6 - 34} 230L${x - w - 34} 230Z`, g); } c.restore();
      for (let i = 0; i < 80; i++) { const y = 2 + 20 * rnd() * rnd(), x = range(0, W); c.strokeStyle = `rgba(255,255,255,${range(0.25, 0.8)})`; c.lineWidth = range(0.5, 1.3); c.beginPath(); c.moveTo(x, y); c.quadraticCurveTo(x + 5, y + range(-2.4, 2.4), x + range(8, 15), y); c.stroke(); }
      // Far away: a school of fish.
      const fish = (x, y, k, a, cols) => { c.save(); c.translate(x, y); c.rotate(a); c.scale(k, k); path(c, 'M8 0L15 -5L13.4 0L15 5Z', cols[1]); path(c, 'M-3 -4.6C1 -8 5 -7 6 -3.4ZM-1 4.4C1 7.6 4 7 4 3Z', cols[1]); solid(c, 'M-10 0C-6 -5.4 4 -6 9 0C4 6 -6 5.4 -10 0Z', [cols[2], cols[0], cols[3], null], 2.6); path(c, 'M-3.6 -4.6C-2.4 -1.6 -2.4 1.6 -3.6 4.6L-1.4 4.8C-0.2 1.6 -0.2 -1.6 -1.4 -4.8Z', '#fff'); disc(c, -6.4, -1, 1.2, '#fff'); disc(c, -6.6, -1, 0.7, '#05111c'); c.restore(); };
      for (let i = 0; i < 34; i++) { const a = rnd() * TAU, r = Math.sqrt(rnd()); path(c, (x => `M${x[0] - 3} ${x[1]}Q${x[0]} ${x[1] - 1.7} ${x[0] + 2.4} ${x[1]}L${x[0] + 4} ${x[1] - 1.3}L${x[0] + 4} ${x[1] + 1.3}L${x[0] + 2.4} ${x[1]}Q${x[0]} ${x[1] + 1.7} ${x[0] - 3} ${x[1]}Z`)([34 + Math.cos(a) * r * 26, 60 + Math.sin(a) * r * 11]), `rgba(8,66,112,${range(0.5, 0.9)})`); }
      const rock = (d, l) => solid(c, d, l, 7, 0); rock('M-4 262L-4 202C6 196 14 206 22 212C30 214 34 226 44 232C54 236 60 250 66 262Z', ['#3d7fa0', '#123d5e', '#041a30', null]); rock('M166 262L166 190C156 188 150 198 142 206C134 210 132 224 122 230C112 236 104 250 98 262Z', ['#3d7fa0', '#103656', '#041a30', null]);
      const sand = c.createLinearGradient(0, 236, 0, H); sand.addColorStop(0, '#6fb3b4'); sand.addColorStop(1, '#1d4c66'); c.fillStyle = sand; c.beginPath(); c.moveTo(0, 244); for (let x = 0; x <= W; x++) c.lineTo(x, 243 + 2.6 * Math.sin(x / 13 + 1) + 0.8 * Math.sin(x / 3)); c.lineTo(W, H); c.lineTo(0, H); c.fill();
      // Kelp, fan coral, branches and tubes.
      const kelp = (x, h, o) => { const p = way([[x, 252, 0.8], [x + 4 * Math.sin(o), 252 - h * 0.35, 0.8], [x + 6 * Math.sin(o + 2), 252 - h * 0.7, 0.7], [x + 4 * Math.sin(o + 4), 252 - h, 0.4]], 260); for (let i = 14; i < 260; i += 13) { const [px, py, , tx, ty] = p[i], a = Math.atan2(ty, tx) + (i % 2 ? 0.75 : -0.75), l = 7.5 * (1.1 - i / 420); c.save(); c.translate(px, py); c.rotate(a); solid(c, `M0 0C${l * 0.4} -2.4 ${l * 0.8} -1.6 ${l} 0C${l * 0.7} 1.8 ${l * 0.3} 1.8 0 0Z`, ['#b9f28a', '#3f9c56', '#0c4038', null], 1.4); c.restore(); } path(c, 'M' + p.map(v => v[0] + ' ' + v[1]).join('L'), null, '#1f6b48', 1); };
      for (const [x, h, o] of [[8, 96, 0], [17, 70, 1.4], [152, 108, 2.2], [143, 74, 4], [156, 60, 1]]) kelp(x, h, o);
      const branch = (x, y, a, l, w, cols, n) => { const X = x + Math.cos(a) * l, Y = y + Math.sin(a) * l; c.lineWidth = w * 2 + 1; c.strokeStyle = cols[2]; c.beginPath(); c.moveTo(x, y); c.lineTo(X, Y); c.stroke(); if (n > 0) { branch(X, Y, a - range(0.3, 0.6), l * 0.8, w * 0.78, cols, n - 1); branch(X, Y, a + range(0.3, 0.6), l * 0.8, w * 0.78, cols, n - 1); } c.lineWidth = w * 2; c.strokeStyle = cols[1]; c.beginPath(); c.moveTo(x, y); c.lineTo(X, Y); c.stroke(); c.lineWidth = w * 0.6; c.strokeStyle = cols[0]; c.beginPath(); c.moveTo(x - w * 0.4, y); c.lineTo(X - w * 0.4, Y); c.stroke(); if (!n) disc(c, X, Y, w * 1.2, cols[0]); };
      branch(34, 250, -1.6, 12, 2, ['#ffd0c4', '#ff6f6a', '#8a1c3c'], 4); branch(122, 250, -1.45, 11, 1.9, ['#ffe0a8', '#ff9c3e', '#8c3a14'], 4); branch(64, 252, -1.7, 7, 1.4, ['#ffc6f0', '#e05ac0', '#6a1668'], 3);
      for (const [x, y, w, h] of [[90, 252, 3.4, 18], [97, 253, 3, 13], [84, 253, 2.8, 11]]) { solid(c, `M${x - w * 0.7} ${y}L${x - w} ${y - h}L${x + w} ${y - h}L${x + w * 0.7} ${y}Z`, ['#ecd0ff', '#9a62d8', '#3a1a70', '#200c44'], 2.4, 0.6); const e = new Path2D(); e.ellipse(x, y - h, w, w * 0.4, 0, 0, TAU); c.fillStyle = '#2a1050'; c.fill(e); c.strokeStyle = '#e4c4ff'; c.lineWidth = 0.7; c.stroke(e); }
      c.save(); c.translate(76, 249); solid(c, 'M0 -5L1.6 -1.6L5.4 -1.4L2.4 1L3.4 4.6L0 2.4L-3.4 4.6L-2.4 1L-5.4 -1.4L-1.6 -1.6Z', ['#fff0b0', '#ffae3c', '#a04c10', '#3a1a08'], 1.4, 0.5); c.restore();
      const reef = ['#ff9430', '#ff7a1c', '#ffd08a', '#a83408']; fish(112, 192, 0.95, 0.12, reef); fish(130, 180, 0.7, -0.1, reef); fish(48, 206, 0.72, 3.0, ['#ffd83e', '#f0a81c', '#fff4b0', '#a8640c']); fish(28, 180, 0.6, 3.3, ['#ffd83e', '#f0a81c', '#fff4b0', '#a8640c']);
      for (let i = 0; i < 46; i++) { const x = range(4, W - 4), y = range(24, 236), r = 0.5 + 2 * rnd() * rnd(); c.strokeStyle = 'rgba(214,250,255,.7)'; c.lineWidth = 0.45; c.beginPath(); c.arc(x, y, r, 0, TAU); c.stroke(); disc(c, x - r * 0.35, y - r * 0.35, r * 0.3, '#fff'); }
      frame(c, '#8ff0ee'); return c;
    },
    'ocean-over'() {
      // The whale. It rises and sinks a little.
      const c = layer(); c.save(); c.translate(78, 122); c.rotate(-0.1); c.scale(0.92, 0.92);
      const tail = ['#7fb6dc', '#2c638f', '#0a2744', '#04101e']; solid(c, 'M50 -6C58 -12 62 -22 72 -26C72 -16 68 -10 64 -6C70 -4 76 0 78 8C70 8 60 4 52 1Z', tail, 4, 0.9);
      const body = 'M-66 4C-68 -16 -48 -30 -20 -31C10 -32 36 -20 54 -7C57 -4 57 1 53 2C38 6 24 20 2 26C-22 32 -58 28 -66 4Z'; solid(c, 'M20 -26C24 -33 31 -35 36 -34C33 -29 33 -24 35 -19Z', tail, 2.4, 0.9); const p = solid(c, body, ['#9fd0ee', '#33709e', '#0b2b4a', '#04101e'], 11, 1); c.save(); c.clip(p);
      const belly = new Path2D('M-70 6C-50 8 -34 12 -20 10C0 8 20 10 54 0L54 40L-70 40Z'); c.fillStyle = '#d9eef4'; c.fill(belly); inner(c, belly, 'rgba(60,110,150,.8)', 8, -2, -4); c.strokeStyle = 'rgba(42,86,124,.75)'; c.lineWidth = 0.7; for (let i = 0; i < 11; i++) { c.beginPath(); c.moveTo(-68 + i, 8 + i * 2.1); c.bezierCurveTo(-44, 11 + i * 2.3, -18, 13 + i * 1.8, 18 - i * 3, 12 + i * 0.9); c.stroke(); }
      path(c, 'M-68 5C-52 6 -38 12 -30 6', null, '#08243f', 1.3); for (let i = 0; i < 80; i++) disc(c, range(-60, 46), range(-30, 2), range(0.4, 1.4), `rgba(190,232,250,${range(0.12, 0.45)})`); for (let i = 0; i < 9; i++) { c.strokeStyle = 'rgba(190,240,255,.4)'; c.lineWidth = 0.8; const x = range(-46, 30); c.beginPath(); c.moveTo(x, -29 + Math.abs(x) * 0.08); c.bezierCurveTo(x + 6, -22, x - 4, -16, x + range(-6, 8), -8); c.stroke(); } inner(c, p, 'rgba(4,20,44,.7)', 8, -2, -5); c.restore();
      path(c, 'M-34 1C-32 -3 -26 -3 -24 1C-26 4 -32 4 -34 1Z', '#04101e'); disc(c, -29.4, 0.2, 1.7, '#c8f2ff'); disc(c, -29, 0.4, 1.1, '#04101e'); disc(c, -29.8, -0.5, 0.5, '#fff'); path(c, 'M-36 -3C-32 -7 -25 -6 -22 -2', null, '#a9dcf4', 0.9);
      solid(c, 'M-18 12C-10 10 -4 12 0 16C2 30 -8 44 -20 50C-22 40 -26 24 -18 12Z', tail, 5, 1); path(c, 'M-14 16C-8 26 -12 38 -18 46', null, 'rgba(180,226,248,.6)', 0.8); c.restore(); return c;
    },
    sunrise() {
      const c = layer(); sky(c, [0, '#2b2358'], [0.2, '#7a3a7c'], [0.38, '#e0616a'], [0.52, '#ffae62'], [0.6, '#ffe39a'], [1, '#ffe39a']); stars(c, 40, 4, 44);
      c.save(); c.translate(80, 138); c.globalCompositeOperation = 'lighter'; for (let i = 0; i < 26; i++) { const a = Math.PI + (i + 0.5) / 26 * Math.PI, w = range(0.012, 0.045), g = c.createRadialGradient(0, 0, 20, 0, 0, 150); g.addColorStop(0, `rgba(255,214,130,${range(0.12, 0.3)})`); g.addColorStop(1, 'rgba(255,150,100,0)'); path(c, `M0 0L${Math.cos(a - w) * 170} ${Math.sin(a - w) * 170}L${Math.cos(a + w) * 170} ${Math.sin(a + w) * 170}Z`, g); } c.restore();
      halo(c, 80, 138, 96, '255,236,170', 0.9); glow(c, '#ffd98a', 10, () => disc(c, 80, 136, 27, '#fff6cf')); const sun = c.createLinearGradient(0, 108, 0, 164); sun.addColorStop(0, '#fffbe6'); sun.addColorStop(1, '#ffc95c'); disc(c, 80, 136, 26, sun);
      const warm = ['#ffd9b0', '#e8838a', '#8a4680'], gold = ['#fff0c4', '#ffb27c', '#c4606c']; cloud(c, 34, 66, 92, warm); cloud(c, 134, 54, 74, warm); cloud(c, 128, 96, 84, gold); cloud(c, 22, 108, 66, gold);
      // Ridge after ridge, each with light on its sunny edge.
      const ridge = (y, amp, seedling, col, rim, foot) => { const pts = []; for (let x = -2; x <= W + 2; x += 1.6) { let v = 0; for (let o = 1; o < 7; o++) v += (1 - Math.abs(Math.sin(x * 0.021 * o * 1.7 + seedling * o))) / o; pts.push([x, y - amp * (v - 1.2) + range(-0.5, 0.5)]); } const line = pts.map(p => p.join(' ')).join('L'); const g = c.createLinearGradient(0, y - amp * 1.4, 0, y + 30); g.addColorStop(0, col); g.addColorStop(1, foot); path(c, `M${line}L170 ${H}L-10 ${H}Z`, g);
        for (let i = 1; i < pts.length; i++) { const up = pts[i][1] - pts[i - 1][1], toSun = pts[i][0] < 80 ? up < 0 : up > 0; if (toSun) path(c, `M${pts[i - 1].join(' ')}L${pts[i].join(' ')}`, null, rim, 0.9); if (rnd() > 0.55) path(c, `M${pts[i].join(' ')}l${range(-5, 5)} ${range(5, 16)}`, null, 'rgba(60,20,60,.14)', 0.8); } };
      ridge(156, 13, 1.3, '#c4657a', '#ffd9a0', '#ffc08a'); ridge(168, 14, 2.7, '#8d4676', '#ffb48a', '#e88a84');
      // The lake with the way of the sun on it.
      const g = c.createLinearGradient(0, 176, 0, 240); g.addColorStop(0, '#ffd68c'); g.addColorStop(0.35, '#e8767a'); g.addColorStop(1, '#4a2a66'); c.fillStyle = g; c.fillRect(0, 176, W, 80);
      for (let i = 0; i < 260; i++) { const k = Math.pow(rnd(), 1.1), y = 177 + 66 * k, near = 80 + range(-1, 1) * (9 + 22 * k), w = range(3, 9) * (0.6 + k); c.fillStyle = `rgba(255,${range(226, 250)},${range(160, 215)},${range(0.35, 0.95)})`; c.fillRect(near - w / 2, y, w, 0.6 + 0.7 * k); }
      for (let i = 0; i < 170; i++) { const y = 178 + 66 * rnd(), w = range(6, 22); c.fillStyle = rnd() > 0.5 ? 'rgba(70,30,90,.28)' : 'rgba(255,190,150,.3)'; c.fillRect(range(-10, W), y, w, 0.7); }
      // A sailing boat.
      c.save(); c.translate(112, 196); path(c, 'M1 -22L1 -2L13 -2C12 -10 8 -17 1 -22Z', '#5a2450'); path(c, 'M-1 -19L-1 -2L-9 -2C-8 -8 -5 -14 -1 -19Z', '#7a345c'); path(c, 'M1 -22C5 -17 8 -10 9 -2', null, '#ffc48a', 0.7); path(c, 'M-12 -0.6L15 -0.6L11 4L-8 4Z', '#2a1034'); path(c, 'M-12 -0.6L15 -0.6', null, '#ffb27c', 0.7); for (let i = 0; i < 9; i++) { c.fillStyle = `rgba(50,18,60,${0.5 - i * 0.05})`; c.fillRect(-9 + range(-2, 2) + i * 0.4, 5 + i * 2, 20 - i * 1.6, 1); } c.restore();
      for (const [x, b, h] of [[-2, 250, 84], [14, 252, 62], [28, 254, 44], [40, 256, 28], [162, 250, 92], [146, 252, 58], [132, 255, 36], [120, 257, 22]]) pine(c, x, b, h, '#1f0c2e'); hill(c, 246, 2.6, 15, 1, '#1f0c2e');
      c.lineWidth = 0.5; for (let i = 0; i < 90; i++) { const x = range(0, W); path(c, `M${x} 250q${range(-2, 2)} ${range(-4, -9)} ${range(-3, 3)} ${range(-7, -13)}`, null, rnd() > 0.75 ? '#c4607a' : '#1f0c2e', 0.6); }
      for (const [x, y, r] of [[58, 86, 4], [68, 80, 3], [76, 90, 3.4], [50, 78, 2.6], [96, 82, 2.6]]) path(c, `M${x - r} ${y - r * 0.6}Q${x - r * 0.4} ${y - r * 0.9} ${x} ${y}Q${x + r * 0.4} ${y - r * 0.9} ${x + r} ${y - r * 0.6}`, null, '#3a1440', 1);
      frame(c, '#ffcf8c'); return c;
    },
    flame() {
      // Black plates of cooling lava. The gaps between them glow, most of all at the bottom.
      const c = layer(); c.fillStyle = '#0a0506'; c.fillRect(0, 0, W, H); const pts = []; for (let i = 0; i < 110; i++) pts.push([range(-16, 176), range(-16, 272), rnd(), range(-0.5, 0.5), range(-0.5, 0.5)]);
      const F = FINE, img = c.createImageData(W * F, H * F); const heat = ['#120404', '#5c0d06', '#d8340a', '#ff8a1c', '#ffe070', '#fffbe0'].map(rgb), stone = ['#0c0809', '#1c1416', '#33272a', '#5a474a'].map(rgb); const table = []; for (let i = 0; i < 4096; i++) table.push(rnd()); const rough = (x, y) => { const X = Math.floor(x), Y = Math.floor(y), q = (a, b) => table[(a * 57 + b * 131) & 4095], u = x - X, v = y - Y; return (q(X, Y) * (1 - u) + q(X + 1, Y) * u) * (1 - v) + (q(X, Y + 1) * (1 - u) + q(X + 1, Y + 1) * u) * v; };
      for (let j = 0; j < H * F; j++) for (let i = 0; i < W * F; i++) { const n = rough(i / F / 5, j / F / 5) * 5 + rough(i / F / 1.7, j / F / 1.7) * 2; const x = i / F + n, y = j / F + n * 0.7; let a = 1e9, b = 1e9, p = pts[0]; for (const q of pts) { const d = (q[0] - x) ** 2 + (q[1] - y) ** 2; if (d < a) { b = a; a = d; p = q; } else if (d < b) b = d; }
        const gap = Math.sqrt(b) - Math.sqrt(a), low = j / F / H, wide = 0.5 + 3.4 * low * low, o = (j * W * F + i) * 4; let col; if (gap < wide) col = ramp(heat, (1 - gap / wide) * (0.45 + 0.6 * low) + 0.12); else { const bevel = Math.max(0, 1 - (gap - wide) / 3.2), side = ((x - p[0]) * -0.5 + (y - p[1]) * -0.7) / 14; col = ramp(stone, 0.3 + p[2] * 0.16 + (p[3] * (x - p[0]) + p[4] * (y - p[1])) * 0.018 + bevel * side * 0.8 + 0.16 * (rough(i / 5, j / 5) - 0.5)); const warm = Math.exp(-(gap - wide) / (2 + 5 * low)) * (0.15 + 0.75 * low); col = [col[0] + 210 * warm, col[1] + 52 * warm, col[2] + 8 * warm].map(v => Math.min(255, v)); }
        img.data[o] = col[0]; img.data[o + 1] = col[1]; img.data[o + 2] = col[2]; img.data[o + 3] = 255; }
      c.putImageData(img, 0, 0); c.save(); c.globalCompositeOperation = 'lighter'; halo(c, 80, 256, 150, '255,90,20', 0.42); c.restore(); const top = c.createLinearGradient(0, 0, 0, 110); top.addColorStop(0, 'rgba(6,2,4,.55)'); top.addColorStop(1, 'rgba(6,2,4,0)'); c.fillStyle = top; c.fillRect(0, 0, W, 110); return c;
    },
    'flame-over'() {
      const c = layer(); flames(c, 8, 262, 60, 92, 15, [[0, 'rgba(200,40,10,0)'], [0.3, 'rgba(216,52,10,.85)'], [1, '#ff6a14']], '#ff4a0c'); flames(c, 9, 262, 36, 62, 12, [[0, 'rgba(255,120,20,.2)'], [0.4, '#ff8a1c'], [1, '#ffc040']], '#ff8a1c'); flames(c, 8, 262, 16, 34, 9, [[0, '#ffc84a'], [0.5, '#fff0a0'], [1, '#ffffff']], '#ffe070'); return c;
    },
    blossom() {
      const c = layer(); sky(c, [0, '#9fd4e8'], [0.4, '#dff0ee'], [0.62, '#ffe6e0'], [1, '#ffd0d8']); halo(c, 48, 62, 70, '255,170,150', 0.6); disc(c, 48, 62, 24, '#f2525a'); inner(c, circle(48, 62, 24), 'rgba(255,200,160,.7)', 8, 3, 4);
      const mist = (y, a, h = 14) => { for (let i = 0; i < 14; i++) { c.save(); c.translate(range(-10, 170), y + range(-3, 3)); c.scale(1, 0.18); halo(c, 0, 0, range(24, 46), '255,246,246', a); c.restore(); } };
      // The mountain with snow running down its folds.
      const m = c.createLinearGradient(0, 74, 0, 176); m.addColorStop(0, '#7f93bd'); m.addColorStop(1, '#b9b6d4'); path(c, 'M-20 178C24 160 58 120 84 80L90 78L97 81L103 78L110 81C134 122 160 156 200 176L200 200L-20 200Z', m); path(c, 'M97 81L103 78L110 81C134 122 160 156 200 176L200 190L112 186C116 150 108 112 97 81Z', 'rgba(70,82,134,.35)');
      path(c, 'M84 80L90 78L97 81L103 78L110 81C116 92 122 101 129 111L123 108L125 121L117 109L116 128L108 108L104 134L98 109L92 126L88 108L80 122L80 108L68 116L74 104C78 96 81 88 84 80Z', '#ffffff'); path(c, 'M103 78L110 81C116 92 122 101 129 111L123 108L125 121L117 109L116 128L108 108L105 120C107 104 106 90 103 78Z', '#c3cfe8');
      mist(160, 0.6); hill(c, 178, 5, 18, 2, '#a9b9b8'); for (let x = -4; x < 168; x += 6) pine(c, x + range(-2, 2), 184 + range(-2, 2), range(10, 20), '#8fa8a6'); mist(186, 0.6); hill(c, 200, 5, 23, 0.4, '#6f9486');
      // The pagoda, five roofs.
      const red = ['#ff8f78', '#c92f35', '#6b0f1e', '#2c0810'], roof = ['#7f93a8', '#39495f', '#141d2c', '#0a0f18']; c.save(); c.translate(112, 238);
      solid(c, 'M-30 0L30 0L27 -5L-27 -5Z', ['#ffffff', '#cfc8c4', '#7a7078', '#2c2028'], 2, 0.7); for (let i = 0; i < 5; i++) { const w = 19 - i * 2.3, y = -5 - i * 18.5; c.fillStyle = '#fbe9d8'; c.fillRect(-w, y - 13, w * 2, 13); for (let k = -2; k <= 2; k++) { c.fillStyle = '#c92f35'; c.fillRect(k * w / 2.05 - 1, y - 13, 2, 13); c.fillStyle = 'rgba(255,170,150,.8)'; c.fillRect(k * w / 2.05 - 1, y - 13, 0.6, 13); } for (const k of [-1.5, 0.5]) { const X = (k + 0.5) * w / 2.05; c.fillStyle = '#ffcf6e'; c.fillRect(X - w / 5.4, y - 10, w / 2.7, 8); c.strokeStyle = '#7a1a20'; c.lineWidth = 0.45; c.strokeRect(X - w / 5.4, y - 10, w / 2.7, 8); path(c, `M${X} ${y - 10}L${X} ${y - 2}M${X - w / 5.4} ${y - 6}L${X + w / 5.4} ${y - 6}`, null, '#7a1a20', 0.45); }
        c.fillStyle = 'rgba(40,8,24,.35)'; c.fillRect(-w, y - 13, w * 2, 2.6); path(c, `M${-w - 2} ${y - 1}L${w + 2} ${y - 1}`, null, '#8a1c26', 1.6); const q = w + 11, Y = y - 13; solid(c, `M${-q} ${Y - 1.6}C${-q + 6} ${Y - 1} ${-w * 0.7} ${Y - 5} ${-w * 0.56} ${Y - 7.6}L${w * 0.56} ${Y - 7.6}C${w * 0.7} ${Y - 5} ${q - 6} ${Y - 1} ${q} ${Y - 1.6}C${q - 3} ${Y + 2.4} ${w} ${Y + 1.6} ${w * 0.6} ${Y + 1.2}L${-w * 0.6} ${Y + 1.2}C${-w} ${Y + 1.6} ${-q + 3} ${Y + 2.4} ${-q} ${Y - 1.6}Z`, roof, 2.4, 0.7);
        for (let k = -6; k <= 6; k++) path(c, `M${k * w * 0.088} ${Y - 7.2}Q${k * w * 0.1} ${Y - 3} ${k * w * 0.15} ${Y + 1}`, null, 'rgba(10,16,26,.6)', 0.45); path(c, `M${-q + 0.6} ${Y - 1.4}C${-q + 6} ${Y - 0.6} ${-w * 0.7} ${Y + 1} 0 ${Y + 0.6}C${w * 0.7} ${Y + 1} ${q - 6} ${Y - 0.6} ${q - 0.6} ${Y - 1.4}`, null, '#e0a83c', 0.7); }
      path(c, 'M0 -104L0 -128', null, '#2c2028', 2.4); path(c, 'M0 -104L0 -128', null, '#e0a83c', 1.4); for (let i = 0; i < 6; i++) path(c, `M${-3.4 + i * 0.35} ${-107 - i * 3}L${3.4 - i * 0.35} ${-107 - i * 3}`, null, '#e0a83c', 1); disc(c, 0, -128, 1.6, '#ffe49a'); c.restore();
      const bush = (x, y, w, tones) => cloud(c, x, y, w, tones); const pink = ['#fff0f5', '#ffb3cb', '#d9668f']; bush(92, 246, 60, pink); bush(148, 250, 66, pink); bush(20, 252, 74, pink); hill(c, 248, 2.4, 14, 1.2, '#4a7a62'); for (let i = 0; i < 120; i++) { c.fillStyle = ['#fff4f8', '#ffc2d6', '#f28fb0'][i % 3]; const p = new Path2D(); p.ellipse(range(0, W), range(246, 256), 1.3, 0.7, rnd() * 3, 0, TAU); c.fill(p); }
      // A branch close to us, with bark, buds and flowers.
      const limb = pts => tube(c, way(pts, 700), (s, u, lit) => ramp(['#1c0c10', '#4a2a28', '#8a5a4c', '#c99a80'].map(rgb), 0.1 + lit * 0.75 + 0.14 * Math.sin(s * 1.9 + u * 3) * Math.sin(s * 0.7)), '#1c0c10');
      limb([[-6, 6, 7], [18, 16, 6], [40, 14, 5], [66, 24, 4], [92, 20, 3], [122, 30, 1.8], [140, 28, 0.6]]); limb([[26, 16, 4], [32, 34, 3.4], [26, 58, 2.6], [32, 80, 1.8], [26, 100, 0.6]]); limb([[66, 24, 2.8], [80, 38, 2.2], [84, 54, 1.4], [94, 64, 0.5]]); limb([[4, 12, 4], [6, 36, 3], [2, 56, 2], [8, 74, 0.6]]);
      const spots = [[14, 12, 11], [34, 20, 10], [52, 12, 11], [70, 26, 12], [90, 16, 10], [108, 28, 11], [128, 26, 9], [140, 30, 7], [30, 40, 11], [22, 58, 10], [34, 72, 9], [26, 90, 8], [27, 103, 6], [82, 42, 10], [88, 58, 8], [95, 66, 6], [6, 32, 11], [2, 52, 10], [10, 70, 8], [60, 34, 7], [44, 28, 7]]; for (const [x, y, r] of spots) { c.save(); c.shadowColor = 'rgba(120,20,60,.4)'; c.shadowBlur = 8; c.shadowOffsetY = 4; blossom(c, x, y, r, rnd() * 6); c.restore(); }
      for (const [x, y] of [[118, 36], [100, 34], [40, 88], [18, 82], [76, 12], [134, 38]]) { disc(c, x, y, 2.2, '#d64f7f'); disc(c, x - 0.6, y - 0.7, 1.1, '#ffb3cb'); } frame(c, '#f28fb0'); return c;
    },
    storm() {
      const c = layer(); sky(c, [0, '#0c1322'], [0.45, '#27395a'], [0.68, '#5b7894'], [1, '#0d1a2a']); halo(c, 74, 150, 90, '170,205,226', 0.5);
      // Heavy clouds: from the back to the front, each a heap of soft lumps with light on top and dark, torn bottoms.
      const heap = (x, y, w, h, tones) => { const l = layer(), puffs = []; for (let i = 0; i < 46; i++) { const a = rnd() * TAU, k = Math.sqrt(rnd()); puffs.push([x + Math.cos(a) * k * w, y + Math.sin(a) * k * h * (Math.sin(a) > 0 ? 0.55 : 1), range(0.16, 0.34) * w * (1 - 0.4 * k)]); } puffs.sort((p, q) => q[1] - p[1] + range(-6, 6)); puffs.forEach(([px, py, q]) => { const g = l.createRadialGradient(px - q * 0.25, py - q * 0.5, 0, px, py, q), dark = Math.max(0, Math.min(1, (py - y + h) / (h * 1.5))), t = [2, 1, 0].map(i => rgb(tones[i])), top = mix(t[2], t[1], dark), low = mix(t[1], t[0], dark); g.addColorStop(0, css(top)); g.addColorStop(0.5, css(mix(top, low, 0.6))); g.addColorStop(0.8, css(low, 0.92)); g.addColorStop(1, css(low, 0)); disc(l, px, py, q, g); }); c.drawImage(l.canvas, 0, 0, W, H); };
      heap(120, 120, 60, 20, ['#a9c2d4', '#5f7d98', '#35506c']); heap(30, 118, 58, 22, ['#9ab4ca', '#55738f', '#2f4862']); heap(84, 92, 80, 26, ['#8ba7c0', '#456280', '#22384f']); heap(8, 74, 56, 26, ['#7d99b4', '#3b5672', '#1b2e43']); heap(150, 72, 62, 28, ['#819db8', '#3d5975', '#1c3046']); heap(76, 48, 84, 28, ['#6c88a4', '#2f475f', '#132233']); heap(20, 18, 74, 26, ['#4f6880', '#22364a', '#0d1825']); heap(138, 16, 76, 28, ['#556f88', '#253a4f', '#0e1a28']);
      for (let i = 0; i < 26; i++) { const x = range(-10, 170), y = range(118, 150); path(c, `M${x} ${y}l-16 52l${range(6, 14)} 0L${x + range(12, 24)} ${y}Z`, 'rgba(150,184,206,.05)'); }
      const swell = (y, h, tones, n, o) => { const p = new Path2D(); p.moveTo(-10, H + 10); const top = []; for (let x = -10; x <= 170; x += 1) { const k = ((x + o) / (160 / n)) % 1, v = k < 0.7 ? Math.pow(k / 0.7, 2.2) : 1 - Math.pow((k - 0.7) / 0.3, 0.6); top.push([x, y - h * v]); p.lineTo(x, y - h * v); } p.lineTo(170, H + 10); const g = c.createLinearGradient(0, y - h, 0, y + 26); g.addColorStop(0, tones[0]); g.addColorStop(0.4, tones[1]); g.addColorStop(1, tones[2]); c.fillStyle = g; c.fill(p); c.save(); c.clip(p); for (let i = 0; i < 70; i++) { const x = range(-10, 170), yy = y + range(-h, 26); path(c, `M${x} ${yy}q${range(4, 9)} ${range(-4, 0)} ${range(10, 18)} ${range(-2, 3)}`, null, `rgba(190,226,236,${range(0.08, 0.35)})`, range(0.4, 1)); } c.restore(); path(c, 'M' + top.map(v => v.join(' ')).join('L'), null, 'rgba(236,250,255,.85)', 1.3); for (let i = 0; i < 190; i++) { const [x, yy] = top[Math.floor(rnd() * top.length)]; if (yy < y - h * 0.5) disc(c, x + range(-4, 5), yy + range(-4, 3), range(0.4, 1.6), `rgba(244,252,255,${range(0.4, 1)})`); } };
      swell(204, 9, ['#54809a', '#2c5570', '#143046'], 3, 20);
      // The lighthouse on its rock.
      const beam = (s, a) => { c.save(); c.translate(118, 121); c.rotate(a); const g = c.createLinearGradient(0, 0, s * 130, 0); g.addColorStop(0, 'rgba(255,242,176,.85)'); g.addColorStop(1, 'rgba(255,232,150,0)'); path(c, `M0 -2L${s * 130} -22L${s * 130} 18L0 2Z`, g); c.restore(); }; beam(-1, 0.1); beam(1, 0.1);
      const rocks = ['#8fa4b4', '#435666', '#141f2b', '#070c12']; solid(c, 'M76 232C82 220 90 214 98 208L106 200L132 200L142 208C152 214 160 222 166 232L166 262L70 262Z', rocks, 6, 0.8); for (const d of ['M88 232L96 218L104 224L100 236Z', 'M112 228L118 212L130 216L132 230Z', 'M136 232L142 216L154 226L152 238Z', 'M104 208L112 203L122 206L116 212Z']) solid(c, d, rocks, 3, 0.5);
      const tower = new Path2D('M108 132L128 132L133 204L103 204Z'); c.save(); c.clip(tower); for (let i = 0; i < 6; i++) { c.fillStyle = i & 1 ? '#f4f1ea' : '#d8343a'; c.beginPath(); c.moveTo(98, 132 + i * 12.4); c.quadraticCurveTo(118, 136 + i * 12.4, 138, 132 + i * 12.4); c.lineTo(138, 146 + i * 12.4); c.quadraticCurveTo(118, 150 + i * 12.4, 98, 146 + i * 12.4); c.fill(); } const t = c.createLinearGradient(103, 0, 133, 0); t.addColorStop(0, 'rgba(255,255,255,.3)'); t.addColorStop(0.35, 'rgba(255,255,255,0)'); t.addColorStop(1, 'rgba(10,16,34,.72)'); c.fillStyle = t; c.fillRect(98, 130, 40, 80); c.restore(); c.strokeStyle = '#070c12'; c.lineWidth = 1; c.stroke(tower);
      for (const [x, y] of [[116, 150], [120, 172]]) glow(c, '#ffc04a', 3, () => path(c, `M${x - 2} ${y + 5}L${x - 2} ${y}Q${x} ${y - 3} ${x + 2} ${y}L${x + 2} ${y + 5}Z`, '#ffe49a')); path(c, 'M114 204L114 195Q118 190 122 195L122 204Z', '#2a1a1a');
      solid(c, 'M103 128L133 128L130 134L106 134Z', ['#8fa4b4', '#39495a', '#141f2b', '#070c12'], 2, 0.8); glow(c, '#ffe890', 9, () => path(c, 'M110 114L126 114L126 128L110 128Z', '#fff3b4')); path(c, 'M110 114L110 128M115.3 114L115.3 128M120.6 114L120.6 128M126 114L126 128M110 121L126 121', null, '#2a3644', 0.9); for (let x = 103; x <= 133; x += 3.75) path(c, `M${x} 122L${x} 128`, null, '#1a2430', 0.7); path(c, 'M103 122L133 122', null, '#1a2430', 0.9); solid(c, 'M106 115C108 106 114 102 118 101C122 102 128 106 130 115Z', ['#ff9a8c', '#c0272f', '#4a0a14', '#070c12'], 3, 0.9); path(c, 'M118 101L118 93', null, '#070c12', 1.3); disc(c, 118, 100.4, 2, '#e0a83c');
      // Spray at the rock, a ship in trouble, and the nearest waves.
      c.save(); c.translate(38, 198); c.rotate(-0.22); path(c, 'M0 0L0 -30M-11 0L-11 -22M11 0L11 -24', null, '#0a121c', 1.2); for (const [x, y, w, h] of [[0, -29, 9, 10], [0, -17, 11, 12], [-11, -21, 7, 8], [-11, -11, 8, 8], [11, -23, 7, 9], [11, -12, 8, 9]]) solid(c, `M${x - w / 2} ${y}Q${x} ${y + 1.5} ${x + w / 2} ${y}Q${x + w / 2 + 3} ${y + h / 2} ${x + w / 2} ${y + h}Q${x} ${y + h - 2} ${x - w / 2} ${y + h}Q${x - w / 2 + 3} ${y + h / 2} ${x - w / 2} ${y}Z`, ['#ffffff', '#b8c4cc', '#5a6c7c', '#0a121c'], 2, 0.5); solid(c, 'M-21 -4C-19 6 -14 9 -8 9L12 9C18 8 21 0 24 -5C16 0 -8 1 -21 -4Z', ['#c08a5a', '#5a3420', '#1c0f0a', '#0a0608'], 3, 0.8); path(c, 'M22 -4L33 -11', null, '#0a121c', 1); path(c, 'M-18 1C-8 5 10 5 20 -1', null, '#e0b070', 0.6); path(c, 'M0 -30L8 -33L0 -35Z', '#d8343a'); c.restore();
      swell(222, 14, ['#4d8096', '#214e68', '#0e2a40'], 2.4, 62); for (let i = 0; i < 160; i++) { const a = range(-2.8, -0.35), l = 26 * rnd() * rnd(); disc(c, 92 + Math.cos(a) * l * 0.9, 224 + Math.sin(a) * l * 1.3, range(0.4, 1.5), `rgba(244,252,255,${range(0.4, 1)})`); } swell(244, 17, ['#3f7890', '#173f5a', '#081c30'], 1.8, 10); return c;
    },
    'storm-over'() {
      // The lightning, which the game only shows for a moment.
      const c = layer(); halo(c, 48, 96, 92, '190,220,255', 0.7); const bolt = (x, y, a, l, w, n) => { const pts = [[x, y]]; for (let i = 0; i < n; i++) { a += range(-0.75, 0.75); a = Math.max(1.15, Math.min(2.5, a)); x += Math.cos(a) * l; y += Math.sin(a) * l; pts.push([x, y]); if (w > 1 && rnd() > 0.45) bolt(x, y, a + (rnd() > 0.5 ? 0.8 : -0.8), l * 0.7, w * 0.45, Math.round(n * 0.45)); } const d = 'M' + pts.map(p => p.join(' ')).join('L'); glow(c, '#8fc4ff', 7, () => path(c, d, null, '#a9d2ff', w * 1.6)); path(c, d, null, '#ffffff', w * 0.9); };
      bolt(66, 44, 1.6, 9, 2.4, 15); bolt(140, 40, 1.8, 6, 1.3, 9); return c;
    },
    circuit() {
      const c = layer(); sky(c, [0, '#04261f'], [0.5, '#0a4a38'], [1, '#03201a']); c.strokeStyle = 'rgba(120,255,200,.05)'; c.lineWidth = 0.4; for (let i = 0; i < 64; i++) { c.beginPath(); c.moveTo(i * 2.5, 0); c.lineTo(i * 2.5, H); c.stroke(); } for (let i = 0; i < 103; i++) { c.beginPath(); c.moveTo(0, i * 2.5); c.lineTo(W, i * 2.5); c.stroke(); } halo(c, 80, 118, 100, '40,255,180', 0.22); tracks(c, 0);
      const smd = (x, y, w, h, col, v) => { c.save(); c.translate(x, y); if (v) c.rotate(Math.PI / 2); c.shadowColor = 'rgba(0,0,0,.6)'; c.shadowBlur = 5; c.shadowOffsetY = 3; solid(c, `M${-w} ${-h}L${w} ${-h}L${w} ${h}L${-w} ${h}Z`, col, 1.4, 0.5); c.shadowColor = 'transparent'; for (const s of [-1, 1]) solid(c, `M${s * w} ${-h}L${s * (w - 1.6)} ${-h}L${s * (w - 1.6)} ${h}L${s * w} ${h}Z`, ['#ffffff', '#c8ccd2', '#6c727c', '#1a1e24'], 0.8, 0.3); c.restore(); };
      const tan = ['#ffe9c0', '#c49a60', '#6b4a22', '#1a1008'], dark = ['#7a8088', '#2c3038', '#0c0e12', '#050608']; for (const [x, y, v, k] of [[22, 34, 0, 1], [22, 42, 0, 0], [22, 50, 0, 1], [138, 200, 1, 0], [146, 200, 1, 1], [16, 176, 1, 0], [24, 176, 1, 1], [104, 24, 0, 0], [104, 32, 0, 1], [58, 206, 0, 1], [100, 206, 0, 0], [80, 206, 0, 0]]) smd(x, y, 4.4, 2.4, k ? tan : dark, v);
      const legs = (x0, y0, x1, y1, n, a) => { for (let i = 0; i < n; i++) { const x = x0 + (x1 - x0) * i / (n - 1), y = y0 + (y1 - y0) * i / (n - 1); c.save(); c.translate(x, y); c.rotate(a); solid(c, 'M-0.9 0L0.9 0L0.9 5L-0.9 5Z', ['#ffffff', '#d8b45c', '#7a5416', '#1a1008'], 0.8, 0.3); c.restore(); } };
      const chip = (x, y, w, h, n, m) => { legs(x - w + 4, y + h - 1, x + w - 4, y + h - 1, n, 0); legs(x - w + 4, y - h + 1, x + w - 4, y - h + 1, n, Math.PI); if (m) { legs(x - w + 1, y - h + 4, x - w + 1, y + h - 4, m, Math.PI / 2); legs(x + w - 1, y - h + 4, x + w - 1, y + h - 4, m, -Math.PI / 2); } c.save(); c.shadowColor = 'rgba(0,0,0,.8)'; c.shadowBlur = 12; c.shadowOffsetY = 6; solid(c, `M${x - w} ${y - h}L${x + w} ${y - h}L${x + w} ${y + h}L${x - w} ${y + h}Z`, ['#6a7480', '#23282f', '#090b0e', '#040506'], 2.4, 0.7); c.restore(); disc(c, x - w + 4, y - h + 4, 1.3, '#0a0c10'); };
      chip(134, 44, 11, 15, 4, 6); chip(28, 214, 15, 9, 7, 0); for (let i = 0; i < 4; i++) { c.fillStyle = 'rgba(200,214,224,.4)'; c.fillRect(127, 40 + i * 3, 10 - i * 1.6, 0.8); c.fillRect(19, 211 + i * 2, 15 - i * 2.5, 0.7); }
      for (const [x, y, r] of [[36, 74, 7], [128, 164, 8], [128, 146, 6]]) { c.save(); c.shadowColor = 'rgba(0,0,0,.7)'; c.shadowBlur = 8; c.shadowOffsetY = 4; solid(c, circle(x, y, r), ['#9fc4ff', '#2a4c9a', '#0c1838', '#04060e'], 2, 0.6); c.restore(); solid(c, circle(x, y, r * 0.78), ['#ffffff', '#c4ccd6', '#6a7482', '#2a303a'], 2.4, 0.4); path(c, `M${x - r * 0.5} ${y}L${x + r * 0.5} ${y}M${x} ${y - r * 0.5}L${x} ${y + r * 0.5}`, null, '#5a6472', 0.6); path(c, `M${x - r} ${y}A${r} ${r} 0 0 0 ${x} ${y + r}L${x} ${y + r * 0.78}A${r * 0.78} ${r * 0.78} 0 0 1 ${x - r * 0.78} ${y}Z`, '#0c1838'); }
      // The large processor with its shining heart.
      chip(80, 118, 30, 30, 13, 13); solid(c, 'M58 96L102 96L102 140L58 140Z', ['#dfe6ec', '#7c8894', '#2c343e', '#0a0c10'], 3, 0.6); solid(c, 'M63 101L97 101L97 135L63 135Z', ['#2c5a50', '#0c2c26', '#031410', '#020806'], 3, 0.6); c.strokeStyle = 'rgba(110,255,206,.55)'; c.lineWidth = 0.5; for (let i = 0; i < 6; i++) c.strokeRect(65.5 + i * 2.2, 103.5 + i * 2.2, 29 - i * 4.4, 29 - i * 4.4); for (let i = 0; i < 8; i++) { const a = i / 8 * TAU; path(c, `M${80 + Math.cos(a) * 6} ${118 + Math.sin(a) * 6}L${80 + Math.cos(a) * 15} ${118 + Math.sin(a) * 15}`, null, 'rgba(110,255,206,.6)', 0.6); }
      glow(c, '#1affb0', 9, () => path(c, 'M80 110L87 114L87 122L80 126L73 122L73 114Z', '#3dffc0')); path(c, 'M80 113L84.4 115.6L84.4 120.4L80 123L75.6 120.4L75.6 115.6Z', '#e4fff6');
      for (let i = 0; i < 14; i++) solid(c, `M${6 + i * 10.7} 236L${14 + i * 10.7} 236L${14 + i * 10.7} 260L${6 + i * 10.7} 260Z`, ['#fff3b8', '#e0b04a', '#8a5a14', '#2a1a06'], 2, 0.5); for (const [x, y] of [[9, 9], [151, 9], [9, 226], [151, 226]]) { disc(c, x, y, 4.4, '#d8b45c'); disc(c, x, y, 2.6, '#020806'); } return c;
    },
    'circuit-over'() { const c = layer(); tracks(c, 1); return c; },
    runes() {
      const c = layer(); c.fillStyle = '#22222c'; c.fillRect(0, 0, W, H); const F = FINE, img = c.createImageData(W * F, H * F), table = []; for (let i = 0; i < 4096; i++) table.push(rnd()); const rough = (x, y) => { const X = Math.floor(x), Y = Math.floor(y), q = (a, b) => table[(a * 57 + b * 131) & 4095], s = v => v * v * (3 - 2 * v), u = s(x - X), v = s(y - Y); return (q(X, Y) * (1 - u) + q(X + 1, Y) * u) * (1 - v) + (q(X, Y + 1) * (1 - u) + q(X + 1, Y + 1) * u) * v; }; const field = (x, y) => rough(x / 22, y / 22) * 6 + rough(x / 8, y / 8) * 2.6 + rough(x / 2.6, y / 2.6) * 1.1 + rough(x / 0.9, y / 0.9) * 0.5;
      const tones = ['#0b0b12', '#24242f', '#454554', '#7c7c8e'].map(rgb); for (let j = 0; j < H * F; j++) for (let i = 0; i < W * F; i++) { const x = i / F, y = j / F, e = field(x + 0.5, y + 0.6) - field(x - 0.5, y - 0.6), col = ramp(tones, 0.4 + e * 0.16 + (rough(x / 30, y / 30) - 0.5) * 0.3), o = (j * W * F + i) * 4; img.data[o] = col[0]; img.data[o + 1] = col[1]; img.data[o + 2] = col[2]; img.data[o + 3] = 255; } c.putImageData(img, 0, 0);
      const crack = (x, y, a, n) => { const pts = [[x, y]]; for (let i = 0; i < n; i++) { a += range(-0.6, 0.6); x += Math.cos(a) * range(3, 7); y += Math.sin(a) * range(3, 7); pts.push([x, y]); if (n > 6 && rnd() > 0.72) crack(x, y, a + range(-1.2, 1.2), Math.floor(n / 2.4)); } const d = 'M' + pts.map(p => p.join(' ')).join('L'); c.save(); c.translate(0.7, 0.8); path(c, d, null, 'rgba(170,170,196,.35)', 1); c.restore(); path(c, d, null, '#07070c', 1.2); }; crack(0, 40, 0.5, 10); crack(160, 70, 2.8, 8); crack(20, 256, -1.2, 9); crack(140, 256, -1.9, 12); crack(110, 0, 1.4, 7);
      const vig = c.createRadialGradient(80, 118, 40, 80, 128, 160); vig.addColorStop(0, 'rgba(6,6,14,0)'); vig.addColorStop(1, 'rgba(4,4,10,.8)'); c.fillStyle = vig; c.fillRect(0, 0, W, H); c.save(); c.translate(0.9, 1); circleOfRunes(c, 'rgba(180,184,214,.4)', 1); c.restore(); circleOfRunes(c, '#06070d', 1.9); return c;
    },
    'runes-over'() { const c = layer(); halo(c, 80, 112, 90, '30,150,255', 0.35); glow(c, '#1f9dff', 7, () => circleOfRunes(c, '#4cc4ff', 1.4)); circleOfRunes(c, '#e2f8ff', 0.7); return c; },
    checker() {
      const c = layer(); sky(c, [0, '#7d0c18'], [0.4, '#c4182a'], [1, '#4a0610']); for (let i = 0; i < 60; i++) { const y = range(0, 160); c.fillStyle = `rgba(255,120,110,${range(0.02, 0.09)})`; path(c, `M-10 ${y}L170 ${y - 60}L170 ${y - 60 + range(1, 5)}L-10 ${y + range(1, 5)}Z`, c.fillStyle); }
      for (const [x, w, col] of [[62, 12, '#f6f4f0'], [86, 12, '#f6f4f0'], [77.6, 4.8, '#14141a']]) { c.fillStyle = col; c.fillRect(x, 0, w, 90); c.fillStyle = 'rgba(0,0,0,.18)'; c.fillRect(x + w - 1.4, 0, 1.4, 90); }
      // The flag, waving: every point is pushed about, and its slope gives the light.
      const F = FINE, l = document.createElement('canvas').getContext('2d'); l.canvas.width = W * F; l.canvas.height = H * F; const img = l.createImageData(W * F, H * F); const wave = (x, y) => 7 * Math.sin(x * 0.055 + y * 0.022 + 0.6) + 3 * Math.sin(x * 0.11 - y * 0.05 + 2); for (let j = 100 * F; j < H * F; j++) for (let i = 0; i < W * F; i++) { const x = i / F, y = j / F, w = wave(x, y), top = 156 - x * 0.12 + w; if (y < top) continue; const slope = wave(x + 1, y) - wave(x - 1, y), u = (x + 3 * Math.sin(y * 0.05)) / 16, v = (y - w * 1.0 + x * 0.12) / 16, on = (Math.floor(u) + Math.floor(v)) & 1, thread = ((i + j) & 3) === 0 ? 0.03 : 0, lit = Math.max(0.16, Math.min(1.14, 0.84 - slope * 0.42)) + thread, o = (j * W * F + i) * 4, b = on ? 246 : 30, near = y - top < 1.4; const col = near ? [224, 168, 60] : [b, b, b + (on ? 4 : 8)]; img.data[o] = col[0] * lit + (on ? 0 : 26 * Math.max(0, lit - 0.8)); img.data[o + 1] = col[1] * lit; img.data[o + 2] = col[2] * lit + 6; img.data[o + 3] = 255; } l.putImageData(img, 0, 0); c.save(); c.shadowColor = 'rgba(20,0,4,.8)'; c.shadowBlur = 26; c.shadowOffsetY = -8; c.drawImage(l.canvas, 0, 0, W, H); c.restore();
      const gold = ['#fff6c0', '#e0a434', '#7a430f', '#1f0d06']; c.save(); c.translate(80, 104); halo(c, 0, 0, 70, '255,210,120', 0.4);
      // Laurels.
      for (const s of [1, -1]) { c.save(); c.scale(s, 1); const p = way([[4, 50, 1], [30, 42, 1], [47, 18, 1], [47, -12, 1], [32, -38, 1]], 300); path(c, 'M' + p.map(v => v[0] + ' ' + v[1]).join('L'), null, '#1f0d06', 3); path(c, 'M' + p.map(v => v[0] + ' ' + v[1]).join('L'), null, '#c98a28', 1.7); for (let i = 16; i <= 300; i += 24) for (const q of [-1, 1]) { const [x, y, , tx, ty] = p[i], a = Math.atan2(ty, tx) + q * 0.62; c.save(); c.translate(x, y); c.rotate(a); solid(c, 'M0 0C3 -5 11 -5 15 0C11 4 4 4 0 0Z', gold, 2, 0.7); path(c, 'M1 0L13 0', null, '#8a4c12', 0.5); c.restore(); if (q > 0 && i % 48 === 16) solid(c, circle(x + 3, y + 1, 1.7), ['#ffd0c8', '#d8283a', '#5a0412', '#1f0d06'], 1, 0.4); } c.restore(); }
      // The medal: a notched rim, a black field and a cut star.
      c.save(); c.shadowColor = 'rgba(20,0,4,.8)'; c.shadowBlur = 22; c.shadowOffsetY = 8; const cog = new Path2D(); for (let i = 0; i <= 96; i++) { const a = i / 96 * TAU, r = i & 1 ? 34 : 32.4; i ? cog.lineTo(Math.cos(a) * r, Math.sin(a) * r) : cog.moveTo(r, 0); } solid(c, cog, gold, 4, 1); c.restore(); solid(c, circle(0, 0, 27.5), ['#5a5a68', '#1a1a22', '#050508', '#1f0d06'], 4, 0.8); for (let i = 0; i < 60; i++) { const a = i / 60 * TAU; path(c, `M${Math.cos(a) * 24.5} ${Math.sin(a) * 24.5}L${Math.cos(a) * 26.4} ${Math.sin(a) * 26.4}`, null, i % 5 ? '#8a6a30' : '#ffe49a', i % 5 ? 0.4 : 1); }
      const tip = (i, r) => { const a = -TAU / 4 + i / 10 * TAU; return [Math.cos(a) * r, Math.sin(a) * r]; }; const star = new Path2D(); for (let i = 0; i < 10; i++) star[i ? 'lineTo' : 'moveTo'](...tip(i, i & 1 ? 9.4 : 22)); star.closePath(); c.strokeStyle = '#1f0d06'; c.lineWidth = 2.4; c.lineJoin = 'miter'; c.stroke(star); c.lineJoin = 'round'; const tones = ['#7a430f', '#c98a28', '#ffd873', '#fffbe0'].map(rgb); for (let i = 0; i < 10; i++) { const a = -TAU / 4 + (i + 0.5) / 10 * TAU + (i & 1 ? 0.5 : -0.5); c.fillStyle = css(ramp(tones, 0.5 + 0.48 * Math.cos(a + 2.2))); c.beginPath(); c.moveTo(0, 0); c.lineTo(...tip(i, i & 1 ? 9.4 : 22)); c.lineTo(...tip(i + 1, i & 1 ? 22 : 9.4)); c.fill(); } glow(c, '#fff', 3, () => spark(c, -9, -12, 6, '#fff')); c.restore();
      frame(c, '#e0a83c'); return c;
    },
    stripes() {
      const c = layer(); sky(c, [0, '#073c42'], [0.5, '#0d6468'], [1, '#052a30']); const gold = ['#fff6c8', '#dca848', '#7a4c14', '#101c1c'];
      // Fans of gold lines, row over row.
      for (let y = 0; y < 14; y++) for (let x = -1; x < 6; x++) { const X = x * 32 + (y & 1 ? 16 : 0), Y = 4 + y * 20.5, p = new Path2D(); p.arc(X, Y, 20, Math.PI, TAU); p.lineTo(X, Y + 13); p.closePath(); const g = c.createRadialGradient(X, Y + 4, 2, X, Y, 21); g.addColorStop(0, '#052a30'); g.addColorStop(0.7, '#0f6a6c'); g.addColorStop(1, '#1f9a94'); c.save(); c.shadowColor = 'rgba(0,14,18,.8)'; c.shadowBlur = 8; disc(c, X, Y, 19.4, g); c.restore(); for (const [r, w] of [[19, 1.1], [16.6, 0.45], [6.4, 0.7]]) { c.strokeStyle = r === 19 ? '#e4b458' : '#c08a34'; c.lineWidth = w; c.beginPath(); c.arc(X, Y, r, 0, TAU); c.stroke(); } for (let i = 0; i <= 12; i++) { const a = Math.PI + i / 12 * Math.PI; path(c, `M${X + Math.cos(a) * 6.4} ${Y + Math.sin(a) * 6.4}L${X + Math.cos(a) * 16.6} ${Y + Math.sin(a) * 16.6}`, null, i % 2 ? '#8a6424' : '#e4b458', i % 2 ? 0.35 : 0.6); if (i < 12) { const b = a + Math.PI / 24; disc(c, X + Math.cos(b) * 14.2, Y + Math.sin(b) * 14.2, 0.75, '#ffe9a8'); } } disc(c, X, Y - 2.4, 1.5, '#ffe9a8'); }
      // Two broad sashes across, with ornaments between gold cords.
      const sash = (dy, w, tones) => { c.save(); c.translate(80, 128 + dy); c.rotate(-0.83); c.shadowColor = 'rgba(0,10,14,.85)'; c.shadowBlur = 18; c.shadowOffsetY = 8; const g = c.createLinearGradient(0, -w, 0, w); tones.forEach((t, i) => g.addColorStop(i / (tones.length - 1), t)); c.fillStyle = g; c.fillRect(-190, -w, 380, w * 2); c.shadowColor = 'transparent';
        for (const s of [-1, 1]) { for (const [k, r] of [[w - 0.4, 1.7], [w - 4.4, 0.8]]) { path(c, `M-190 ${s * k}L190 ${s * k}`, null, '#101c1c', r * 2 + 1); path(c, `M-190 ${s * k}L190 ${s * k}`, null, '#dca848', r * 2); for (let x = -190; x < 190; x += 2.6) path(c, `M${x} ${s * k + r}L${x + 1.8} ${s * k - r}`, null, x % 5.2 ? '#fff6c8' : '#fff0b0', 0.5); } }
        for (let x = -176; x < 190; x += 32) { const k = w / 15; for (const s of [-1, 1]) for (const q of [-1, 1]) { c.save(); c.translate(x, 0); c.scale(s * k, q * k); solid(c, 'M3 0C6 -7 13 -8 15 -3C15.6 1 10 2 10 -1.4C8 -1 6 1 3 0Z', gold, 1.4, 0.5); solid(c, 'M0 -3C3 -5 3 -9 0 -11.4C-0.6 -8 -0.6 -5 0 -3Z', gold, 1.2, 0.4); c.restore(); } solid(c, `M${x} ${-4.4 * k}L${x + 4 * k} 0L${x} ${4.4 * k}L${x - 4 * k} 0Z`, ['#e6fff8', '#22c4a4', '#04584e', '#101c1c'], 2, 0.8); solid(c, circle(x + 16, 0, 1.8 * k), ['#ffffff', '#fbeedd', '#a88e6c', '#101c1c'], 1.2, 0.4); } c.restore(); };
      sash(-66, 17, ['#fff8e8', '#efdcb8', '#cdb084']); sash(40, 21, ['#0b4a54', '#07323c', '#04222a']); frame(c, '#e4b458'); return c;
    },
    rose() {
      const c = layer(); c.fillStyle = '#060507'; c.fillRect(0, 0, W, H); halo(c, 80, 96, 100, '225,30,60', 0.42); halo(c, 80, 210, 80, '30,120,80', 0.16);
      const green = ['#8fe0a4', '#2c7d4e', '#0b3324', '#03100b'];
      const stem = pts => tube(c, way(pts, 700), (s, u, lit) => ramp(['#06231a', '#1f6b43', '#59b878', '#c4f0c0'].map(rgb), 0.08 + lit * 0.8), '#03100b');
      const thorn = (x, y, s) => solid(c, `M${x} ${y - 4}Q${x + s * 4} ${y - 3} ${x + s * 8} ${y - 6}Q${x + s * 5} ${y + 1} ${x} ${y + 4}Z`, ['#f0b0a0', '#8a5a3c', '#2a2414', '#03100b'], 1.4, 0.6);
      const leaf = (x, y, a, l) => { c.save(); c.translate(x, y); c.rotate(a); let d = 'M0 0'; const n = 9; for (const s of [-1, 1]) for (let i = 1; i <= n; i++) { const k = s < 0 ? i / n : 1 - i / n, v = Math.pow(Math.sin(Math.PI * Math.pow(Math.min(1, Math.max(0, k)), 0.8)), 0.85) * l * 0.32; d += `Q${(k - 0.03 * -s) * l} ${s * v * 1.16} ${k * l} ${s * v}`; } const p = solid(c, d + 'Z', green, 4, 0.9); c.save(); c.clip(p); path(c, `M0 0Q${l * 0.5} ${l * 0.05} ${l} 0`, null, '#c4f0c0', 1); for (let k = 0.12; k < 0.9; k += 0.12) for (const s of [-1, 1]) { path(c, `M${l * k} ${l * 0.03}Q${l * (k + 0.12)} ${s * l * 0.1} ${l * (k + 0.2)} ${s * l * 0.3}`, null, 'rgba(196,240,192,.6)', 0.6); path(c, `M${l * k} ${l * 0.03 + 1}Q${l * (k + 0.12)} ${s * l * 0.1 + 1} ${l * (k + 0.2)} ${s * l * 0.3 + 1}`, null, 'rgba(3,16,11,.4)', 0.7); } c.restore(); c.restore(); };
      stem([[118, 214, 2.4], [112, 190, 2.2], [122, 172, 2], [128, 160, 2]]); stem([[78, 268, 3.6], [82, 226, 3.4], [74, 184, 3.2], [80, 130, 3.4]]); stem([[80, 236, 3], [98, 226, 2.6], [118, 214, 2.4]]); thorn(80, 206, 1); thorn(73, 186, -1); thorn(82, 236, -1); thorn(76, 164, 1); thorn(113, 192, -1);
      leaf(77, 196, 3.55, 52); leaf(80, 214, 2.9, 40); leaf(118, 212, 0.55, 40); leaf(78, 172, -0.32, 46); leaf(80, 244, 0.35, 44); leaf(80, 246, 2.7, 46);
      const reds = [['#ff8a9c', '#c4163a', '#4a0418'], ['#ff94a4', '#d61c42', '#560519'], ['#ffa2b0', '#e4284e', '#63061d'], ['#ffb0bc', '#e83256', '#5c051b']];
      // A flower seen a little from the side: rings of petals, each lying over the one before, with a curled lip.
      const flower = (x, y, k, rings) => { c.save(); c.translate(x, y); c.scale(k, k * 0.94); rings.forEach(([n, r, wide, turn, drop], q) => { for (let i = 0; i < n; i++) { const a = turn + i / n * TAU; c.save(); c.translate(0, drop); c.rotate(a); c.save(); c.shadowColor = 'rgba(24,0,8,.9)'; c.shadowBlur = 12; const t = reds[Math.min(3, q)];
          const p = solid(c, `M0 4C${-wide * 0.9} ${-r * 0.1} ${-wide * 1.25} ${-r * 0.86} ${-wide * 0.62} ${-r * 0.98}C${-wide * 0.3} ${-r * 1.08} ${-wide * 0.12} ${-r * 0.96} ${wide * 0.06} ${-r * 1.02}C${wide * 0.4} ${-r * 1.1} ${wide * 1.2} ${-r * 0.92} ${wide * 0.94} ${-r * 0.4}C${wide * 0.8} ${-r * 0.12} ${wide * 0.4} 2 0 4Z`, [...t, '#2a0410'], 5, 0.7); c.restore();
          c.save(); c.clip(p); const g = c.createLinearGradient(0, 0, 0, -r); g.addColorStop(0, 'rgba(40,0,14,.95)'); g.addColorStop(0.55, 'rgba(60,0,20,.35)'); g.addColorStop(1, 'rgba(255,120,140,0)'); c.fillStyle = g; c.fillRect(-80, -90, 160, 100); for (let v = -4; v <= 4; v++) path(c, `M0 0Q${v * wide * 0.12} ${-r * 0.5} ${v * wide * 0.24} ${-r}`, null, 'rgba(255,170,184,.13)', 0.6); c.restore();
          path(c, `M${-wide * 0.86} ${-r * 0.8}C${-wide * 0.5} ${-r * 1.0} ${-wide * 0.2} ${-r * 0.9} ${wide * 0.06} ${-r * 0.96}C${wide * 0.4} ${-r * 1.04} ${wide * 0.86} ${-r * 0.88} ${wide * 0.9} ${-r * 0.6}`, null, 'rgba(255,190,200,.75)', 1.3); c.restore(); } });
        solid(c, 'M-6 2C-9 -5 -3 -11 4 -9C10 -7 10 2 4 5C0 7 -4 6 -6 2Z', ['#ff9aa8', '#a80f30', '#3a0212', '#2a0410'], 3, 0.6); path(c, 'M-3 1C-5 -4 0 -7 4 -5C7 -3 6 2 2 2.4C-1 2 0 -2 2.4 -1.4', null, '#ffb4c0', 1); c.restore(); };
      for (const [a, l] of [[2.5, 42], [0.64, 42], [1.9, 32], [1.2, 32]]) { c.save(); c.translate(80, 104); c.rotate(a); solid(c, `M0 -7C${l * 0.5} -9 ${l * 0.8} -5 ${l + 14} 0C${l * 0.8} 4 ${l * 0.5} 8 0 7Z`, green, 3, 0.7); c.restore(); }
      flower(80, 92, 1, [[5, 57, 38, 0.3, 4], [5, 49, 33, 0.95, 2], [5, 39, 27, 0.35, 0], [5, 30, 21, 1.0, -1], [4, 21, 15, 0.4, -1], [3, 13, 10, 0.9, -1]]);
      // A bud beside it.
      c.save(); c.translate(129, 154); c.rotate(0.22); for (const [d, t] of [['M-11 2C-15 -12 -6 -24 1 -28C10 -22 15 -10 11 2C6 9 -6 9 -11 2Z', reds[0]], ['M-11 2C-14 -10 -8 -20 -1 -24C5 -14 6 -2 2 7C-4 9 -8 7 -11 2Z', reds[1]], ['M11 2C14 -8 9 -17 4 -21C-1 -12 -3 0 1 7C5 9 9 7 11 2Z', reds[2]]]) solid(c, d, [...t, '#2a0410'], 4, 0.8); for (const d of ['M-3 8C-14 6 -15 -6 -17 -13C-9 -9 -3 -1 1 8Z', 'M3 8C14 6 14 -6 17 -13C9 -9 3 -1 -1 8Z', 'M-5 8C-4 0 -1 -6 1 -11C4 -5 5 1 5 8Z', 'M-6 5C-6 12 6 12 6 5Z']) solid(c, d, green, 2.4, 0.7); c.restore();
      for (const [x, y, r] of [[52, 70, 2.4], [112, 104, 2.8], [66, 126, 2], [96, 56, 1.7], [46, 180, 1.8], [104, 164, 1.6]]) { solid(c, circle(x, y, r), ['rgba(255,255,255,.9)', 'rgba(255,220,230,.35)', 'rgba(60,0,20,.7)', null], 1.4); disc(c, x - r * 0.35, y - r * 0.4, r * 0.32, '#fff'); }
      [[24, 40, 4], [138, 34, 3.4], [22, 142, 3], [146, 116, 2.6]].forEach(p => spark(c, ...p, 'rgba(255,180,194,.85)')); for (let i = 0; i < 26; i++) disc(c, range(6, 154), range(6, 250), range(0.3, 0.9), `rgba(255,150,170,${range(0.2, 0.7)})`); return c;
    },
    wave() {
      const c = layer(); sky(c, [0, '#061428'], [0.4, '#0f3a5e'], [0.75, '#2f8296'], [1, '#0a2c48']); stars(c, 90, 4, 104); halo(c, 122, 44, 66, '255,240,200', 0.55); disc(c, 122, 44, 18, '#fff3cf'); for (const [x, y, r] of [[116, 40, 3.4], [127, 50, 4.4], [128, 38, 2.2], [118, 52, 1.8]]) disc(c, x, y, r, 'rgba(206,178,116,.5)');
      for (const [y, a] of [[66, 0.25], [78, 0.35], [160, 0.5]]) for (let i = 0; i < 12; i++) { c.save(); c.translate(range(-10, 170), y + range(-3, 3)); c.scale(1, 0.1); halo(c, 0, 0, range(16, 40), '170,214,226', a); c.restore(); }
      // Far mountain and sea.
      path(c, 'M84 182L112 148L117 146L122 148L156 182Z', '#1b5274'); path(c, 'M112 148L117 146L122 148L129 156L124 154L121 160L117 154L112 159L110 153L105 157Z', '#d8f2f4'); hill(c, 184, 3, 14, 0.6, '#0f4468');
      for (let i = 0; i < 90; i++) { const y = range(182, 206); c.fillStyle = `rgba(190,240,240,${range(0.1, 0.45)})`; c.fillRect(range(70, W), y, range(3, 12), 0.6); }
      // A boat between the waves.
      c.save(); c.translate(128, 190); c.rotate(-0.16); solid(c, 'M-20 -4C-12 2 10 2 24 -9C22 2 14 7 4 7L-8 7C-14 6 -18 2 -20 -4Z', ['#ffd49a', '#a8623a', '#3c1c14', '#0a1420'], 2.6, 0.8); for (let i = 0; i < 5; i++) { disc(c, -9 + i * 5.4, -3 - i * 0.4, 1.9, '#0a1420'); path(c, `M${-11.4 + i * 5.4} ${2 - i * 0.4}Q${-9 + i * 5.4} ${-3 - i * 0.4} ${-6.6 + i * 5.4} ${2 - i * 0.4}Z`, '#d8e6ee'); } c.restore();
      const body = 'M-4 260L-4 146C10 100 50 70 92 76C128 82 146 110 140 138C136 156 116 162 105 151C113 147 117 136 110 126C98 110 74 116 68 138C61 164 80 192 114 198C134 200 150 196 164 188L164 260Z', p = new Path2D(body);
      const g = c.createLinearGradient(30, 80, 100, 240); g.addColorStop(0, '#7fe6e2'); g.addColorStop(0.3, '#2aa3c0'); g.addColorStop(0.65, '#125a8c'); g.addColorStop(1, '#072a50'); c.strokeStyle = '#041a30'; c.lineWidth = 1.6; c.stroke(p); c.fillStyle = g; c.fill(p); c.save(); c.clip(p);
      // Strands of water that follow the curl from the foot of the wave up into the lip.
      for (let i = 0; i < 46; i++) { const k = i / 45, e = 1 - k, off = range(-1.5, 1.5); const d = `M${-20 + 130 * k * k} ${268}C${-14 + 76 * k} ${206 - 24 * k + off} ${-2 + 66 * k} ${138 - 2 * k} ${36 + 40 * k} ${96 + 14 * k + off}C${70 + 18 * k} ${76 + 26 * k} ${118 - 4 * k} ${84 + 24 * k} ${134 - 16 * k} ${132 - 4 * k}`; const lit = i % 3; path(c, d, null, lit === 0 ? `rgba(214,255,250,${range(0.35, 0.75)})` : lit === 1 ? `rgba(6,40,84,${range(0.3, 0.65)})` : `rgba(90,214,224,${range(0.3, 0.6)})`, range(0.5, 2)); }
      inner(c, p, 'rgba(4,26,60,.8)', 12, -3, -5); inner(c, p, 'rgba(220,255,252,.7)', 4, 1.5, 2); const shade = c.createRadialGradient(92, 140, 14, 92, 140, 46); shade.addColorStop(0, 'rgba(2,18,44,.8)'); shade.addColorStop(1, 'rgba(2,18,44,0)'); c.fillStyle = shade; c.fillRect(40, 90, 110, 110);
      c.restore();
      // Foam: fingers that reach out of the lip, every one ending in small claws.
      const lip = way([[26, 104, 1], [48, 86, 1], [74, 75, 1], [98, 76, 1], [122, 87, 1], [139, 108, 1], [142, 132, 1], [134, 150, 1], [118, 158, 1], [106, 153, 1]], 400); const foam = [];
      const finger = (x, y, a, l, r) => { const parts = Math.max(5, Math.round(l / 1.5)); for (let q = 0; q <= parts; q++) { foam.push([x, y, r * (1 - 0.72 * q / parts)]); x += Math.cos(a) * l / parts; y += Math.sin(a) * l / parts; a += 1.3 / parts; if (q > parts * 0.45 && q % 2) for (const v of [-1, 1]) for (const w of [1.5, 2.9]) foam.push([x + Math.cos(a + v) * w, y + Math.sin(a + v) * w, 1 - w * 0.17]); } };
      for (let i = 4; i < 400; i += 9) { const [x, y, , tx, ty] = lip[i], k = i / 400, a = Math.atan2(ty, tx); finger(x + ty * 1.5, y - tx * 1.5, a + range(0.25, 0.75), (6 + 15 * Math.sin(Math.PI * Math.min(1, k * 0.8 + 0.12))) * range(0.65, 1.1), 2.5 + 1.2 * k); if (i % 2) finger(x, y, a + range(0.9, 1.3), 5 + 9 * k * rnd(), 2); }
      // Every lump throws a blue shade on the one behind it, which keeps the fingers apart.
      foam.forEach(([x, y, r]) => disc(c, x, y, r + 0.8, '#0c466e')); foam.forEach(([x, y, r], i) => { disc(c, x + 0.35, y + 0.7, r + 0.15, i % 3 ? '#8ecbdf' : '#5fa9ca'); disc(c, x - 0.1, y - 0.2, r * 0.86, '#ffffff'); });
      for (let i = 0; i < 130; i++) { const [x, y] = foam[Math.floor(rnd() * foam.length)]; disc(c, x + range(-5, 14), y + range(-15, 12), 0.35 + 1.3 * rnd() * rnd(), `rgba(244,255,255,${range(0.5, 1)})`); }
      for (const [y, amp, l, o, col, dark] of [[226, 5, 13, 1.2, '#17608c', '#0a3460'], [243, 4, 11, 3, '#0f4673', '#06203f']]) { const pts = []; for (let x = -4; x <= W + 4; x += 2) pts.push([x, y - amp * (1.6 * Math.pow(Math.abs(Math.sin(x / l / 1.5 + o)), 0.7) - 0.6)]); const line = pts.map(q => q.join(' ')).join('L'), f = c.createLinearGradient(0, y - 8, 0, y + 26); f.addColorStop(0, col); f.addColorStop(1, dark); path(c, `M${line}L170 270L-10 270Z`, f); path(c, 'M' + line, null, '#eafffd', 1.7); for (let q = 1; q < 4; q++) { c.save(); c.translate(q * 1.4, q * 3.4); path(c, 'M' + line, null, `rgba(150,226,232,${0.5 - q * 0.12})`, 0.7); c.restore(); } for (let i = 0; i < 60; i++) { const [x, yy] = pts[Math.floor(rnd() * pts.length)]; disc(c, x, yy + range(-3, 1.5), range(0.4, 1.4), '#ffffff'); } }
      frame(c, '#8fe6e6'); return c;
    },
  };
};
