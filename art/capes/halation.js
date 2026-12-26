// The client's own capes: one for each of its looks, and two that go with its weapons. kit is what draw.js draws with.
module.exports = function (kit) {
  const { W, H, FINE, TAU, rnd, range, layer, sky, halo, disc, path, glow, spark, stars, frame, cloud, rgb, ramp, inner, solid, circle, way, tube } = kit;
  const shade = (c, x0, y0, x1, y1, tones) => { const g = c.createLinearGradient(x0, y0, x1, y1); tones.forEach((t, i) => g.addColorStop(i / (tones.length - 1), t)); return g; };
  const round = (c, x, y, r, tones) => { const g = c.createRadialGradient(x, y, 0, x, y, r); tones.forEach((t, i) => g.addColorStop(i / (tones.length - 1), t)); return g; };
  /** Draws the same twice: as it is and mirrored at x. */
  const both = (c, x, y, size, f) => { for (const s of [-1, 1]) { c.save(); c.translate(x, y); c.scale(s * size, size); f(s); c.restore(); } };

  /** A feather from its root to its tip, with a shaft and barbs. a is where it points. */
  const feather = (c, x, y, a, l, w, tones, line) => {
    c.save(); c.translate(x, y); c.rotate(a);
    const p = new Path2D(`M0 0C${l * 0.12} ${-w * 0.95} ${l * 0.7} ${-w * 1.2} ${l} ${w * 0.25}C${l * 0.84} ${w * 0.95} ${l * 0.35} ${w * 0.9} 0 0Z`);
    c.save(); c.shadowColor = 'rgba(14,2,44,.75)'; c.shadowBlur = 2.2 * FINE; c.shadowOffsetY = 0.8 * FINE; c.fillStyle = shade(c, 0, 0, l, 0, tones); c.fill(p); c.restore();
    c.save(); c.clip(p);
    for (let i = 1; i < l * 0.9; i += 1.3) { path(c, `M${i} 0Q${i + w * 0.5} ${-w * 0.5} ${i + w * 1.5} ${-w * 1.2}M${i} 0Q${i + w * 0.5} ${w * 0.5} ${i + w * 1.5} ${w}`, null, line, 0.28); }
    path(c, `M0 0Q${l * 0.5} ${-w * 0.15} ${l} ${w * 0.25}`, null, 'rgba(255,255,255,.75)', 0.7); c.restore();
    c.strokeStyle = 'rgba(255,255,255,.35)'; c.lineWidth = 0.4; c.stroke(p); c.restore();
  };

  /** A flat shape made of cut faces, each a little lighter or darker than the next. */
  const facets = (c, list) => list.forEach(([points, col, tilt = 0]) => {
    const d = 'M' + points.map(p => p.join(' ')).join('L') + 'Z', p = new Path2D(d), xs = points.map(q => q[0]), ys = points.map(q => q[1]);
    c.fillStyle = col; c.strokeStyle = col; c.lineWidth = 0.5; c.fill(p); c.stroke(p);
    c.save(); c.clip(p); c.fillStyle = shade(c, Math.min(...xs), Math.min(...ys), Math.max(...xs), Math.max(...ys), tilt >= 0 ? [`rgba(255,255,255,${0.1 + tilt})`, 'rgba(255,255,255,0)', 'rgba(40,0,10,.22)'] : ['rgba(40,0,10,.3)', 'rgba(40,0,10,.05)', 'rgba(255,255,255,.08)']); c.fillRect(-200, -200, 400, 400); c.restore();
    path(c, d, null, 'rgba(255,236,205,.28)', 0.35);
  });

  return {
    /** Halation: a ring of light with six wings below it. */
    halation() {
      const c = layer(); sky(c, [0, '#090218'], [0.42, '#251058'], [0.75, '#3b1a86'], [1, '#12062e']);
      halo(c, 80, 92, 120, '150,90,255', 0.75); halo(c, 80, 84, 66, '255,150,220', 0.4); stars(c, 90, 4, 250, '226,208,255');
      // Long rays, each with a warm edge as light has on film.
      c.save(); c.translate(80, 72);
      for (let i = 0; i < 72; i++) { const a = i / 72 * TAU, l = i % 6 === 0 ? 128 : i % 3 === 0 ? 92 : range(54, 78), w = i % 6 === 0 ? 0.02 : 0.01; c.fillStyle = round(c, 0, 0, l, ['rgba(255,190,235,.55)', 'rgba(190,140,255,.28)', 'rgba(160,107,255,0)']); c.beginPath(); c.moveTo(0, 0); c.lineTo(Math.cos(a - w) * l, Math.sin(a - w) * l); c.lineTo(Math.cos(a + w) * l, Math.sin(a + w) * l); c.fill(); }
      c.restore();
      const pale = ['#6a3fd0', '#b79bff', '#efe6ff', '#ffffff'], mid = ['#4a22b0', '#9470f0', '#d9c6ff', '#fff4ff'], low = ['#2c1080', '#6d45d6', '#b795ff', '#ffb8e6'];
      // The lower pair hangs, the middle pair is spread, the upper pair is raised.
      const pair = (y, size, from, to, longest, tones, n, arch) => both(c, 80, y, size, () => {
        const arm = k => [3 + 37 * k, -26 * Math.sin(k * 1.9) * (from < -0.6 ? 1 : 0.5)];
        for (let row = 0; row < 3; row++) {
          const m = n - row * 2;
          for (let i = 0; i < m; i++) {
            const k = i / (m - 1), f = 1 - k * 0.94, [x, yy] = arm(f), a = from + (to - from) * Math.pow(k, 0.85);
            feather(c, x, yy, a, longest * (1 - 0.46 * k) * [1, 0.66, 0.38][row], [4.6, 4.4, 3.8][row], tones, 'rgba(70,30,170,.35)');
          }
        }
        if (arch) path(c, `M1 2Q${arm(0.5)[0] - 6} ${arm(0.5)[1] - 5} ${arm(1)[0] + 2} ${arm(1)[1]}`, null, '#ffffff', 1.6);
      });
      pair(150, 0.86, 0.75, 1.5, 88, low, 11); pair(128, 0.94, -0.12, 1.25, 66, mid, 11); pair(112, 0.98, -1.22, 0.7, 72, pale, 12, true);
      // The stone in the middle where they meet.
      halo(c, 80, 132, 34, '255,170,226', 0.8);
      solid(c, 'M80 106L89 124L80 160L71 124Z', ['#ffffff', '#c79bff', '#5b25c8', '#1b0a48'], 4, 0.8); path(c, 'M80 106L80 160M71 124L80 129L89 124', null, 'rgba(255,255,255,.75)', 0.6); path(c, 'M80 106L71 124L80 129Z', 'rgba(255,255,255,.4)');
      // The ring, in front of the raised wings.
      const ring = (w, col, blur, power = 1) => { for (let i = 0; i < power; i++) glow(c, col, blur, () => { c.strokeStyle = col; c.lineWidth = w; c.beginPath(); c.ellipse(80, 58, 41, 14.5, 0, 0, TAU); c.stroke(); }); };
      ring(7, 'rgba(255,90,150,.5)', 9, 2); ring(5.4, '#a06bff', 8, 2); ring(3.4, '#ffd0f4', 4); ring(1.8, '#ffffff', 2);
      for (let i = 0; i < 12; i++) { const a = i / 12 * TAU + 0.26; spark(c, 80 + Math.cos(a) * 41, 58 + Math.sin(a) * 14.5, i % 3 === 0 ? 8 : 4.4, '#ffffff'); }
      for (const [x, y, a, l] of [[26, 212, 0.5, 13], [124, 226, 2.2, 15], [58, 236, 0.1, 10], [138, 186, 1.9, 9]]) feather(c, x, y, a, l, 2.6, pale, 'rgba(70,30,170,.35)');
      [[24, 36, 5], [138, 30, 6], [18, 186, 4.4], [142, 206, 5], [80, 224, 6], [46, 178, 3.4], [112, 184, 3.4]].forEach(p => spark(c, ...p, '#f7eeff'));
      frame(c, '#a06bff'); return c;
    },

    /** Emberfox: a fox's face cut like a stone, with nine tails of fire behind it. */
    emberfox() {
      const c = layer(); sky(c, [0, '#120607'], [0.5, '#3a100c'], [1, '#6e1c0a']); halo(c, 80, 104, 120, '255,120,40', 0.7); halo(c, 80, 110, 60, '255,200,110', 0.45);
      for (let i = 0; i < 70; i++) disc(c, range(4, 156), range(6, 250), range(0.3, 1), `rgba(255,${range(130, 210)},80,${range(0.25, 0.8)})`);
      const tail = (a, l, w, bend) => {
        c.save(); c.translate(80, 132); c.rotate(a);
        const d = `M0 0C${-w * 1.2} ${-l * 0.25} ${-w * 1.5 + bend} ${-l * 0.62} ${bend * 1.6} ${-l}C${w * 0.9 + bend} ${-l * 0.72} ${w * 1.5} ${-l * 0.3} 0 0Z`, p = new Path2D(d);
        c.save(); c.shadowColor = 'rgba(20,2,0,.8)'; c.shadowBlur = 3 * FINE; c.fillStyle = shade(c, 0, 0, bend, -l, ['#7c1d08', '#c93f0e', '#ff7a24', '#ffb45c', '#fff0d0']); c.fill(p); c.restore();
        c.save(); c.clip(p); for (let i = -5; i <= 5; i++) path(c, `M${i * 0.6} 0Q${i * w * 0.24} ${-l * 0.5} ${bend * 1.6 + i * w * 0.07} ${-l * 0.98}`, null, i % 2 ? 'rgba(90,16,4,.3)' : 'rgba(255,232,180,.35)', 0.8);
        // The end of a tail is light, and the border is ragged like fur.
        const rag = []; for (let i = 0; i <= 10; i++) rag.push(`${-w * 1.6 + i * w * 0.32 + bend} ${-l * (i % 2 ? 0.64 : 0.74)}`); path(c, `M${-w * 3} ${-l * 1.2}L${rag.join('L')}L${w * 3} ${-l * 1.2}Z`, 'rgba(255,246,226,.82)'); inner(c, p, 'rgba(90,16,4,.7)', 3, -1.2, -1.4); c.restore();
        path(c, d, null, 'rgba(255,214,150,.6)', 0.6); c.restore();
      };
      for (const [k, l] of [[4, 82], [3, 94], [2, 104], [1, 110]]) for (const s of [-1, 1]) tail(s * k * 0.37, l, 11.5, s * 7); tail(0, 112, 12, 3);
      const o = '#f2741d', deep = '#c94d10', dark = '#8e2c0a', light = '#ff9a45', cream = '#fff0d8', grey = '#ecd2b4', ink = '#2a100c';
      halo(c, 80, 124, 74, '40,6,0', 0.95);
      both(c, 80, 134, 1.2, () => facets(c, [
        [[[42, -12], [59, 8], [48, 12]], deep], [[[48, 12], [59, 8], [52, 20]], cream, 0.1], [[[48, 12], [52, 20], [33, 25]], cream, 0.2], [[[33, 25], [52, 20], [40, 31]], grey, -1], [[[33, 25], [40, 31], [23, 34]], cream, 0.1], [[[33, 25], [23, 34], [11, 36]], grey], [[[11, 36], [23, 34], [12, 45]], cream, -1],
        [[[7, -22], [34, -70], [23, -18]], deep, 0.1], [[[34, -70], [44, -12], [23, -18]], o, 0.15], [[[15, -23], [32, -57], [31, -17]], ink], [[[22, -26], [32, -57], [31, -17]], '#6a2416'], [[[26, -56], [34, -70], [37, -52]], ink, 0.2], [[[26, -56], [37, -52], [31, -47]], '#1a0a0a'],
        [[[0, -24], [7, -22], [16, -12]], light, 0.2], [[[0, -24], [16, -12], [0, 4]], o, 0.2], [[[7, -22], [23, -18], [16, -12]], o, 0.12], [[[23, -18], [44, -12], [30, -4]], light, 0.1], [[[16, -12], [23, -18], [30, -4]], deep], [[[16, -12], [30, -4], [14, 3]], dark],
        [[[0, 4], [16, -12], [14, 3]], light, 0.1], [[[0, 4], [14, 3], [8, 22]], o], [[[0, 4], [8, 22], [0, 32]], light, 0.25], [[[30, -4], [44, -12], [48, 12]], o, 0.1], [[[30, -4], [48, 12], [29, 9]], deep], [[[14, 3], [30, -4], [29, 9]], o],
        [[[14, 3], [29, 9], [15, 20]], cream, 0.2], [[[29, 9], [48, 12], [33, 25]], cream, 0.2], [[[29, 9], [33, 25], [15, 20]], grey], [[[14, 3], [15, 20], [8, 22]], grey, -1], [[[15, 20], [33, 25], [11, 36]], cream], [[[8, 22], [15, 20], [11, 36]], cream, 0.2],
        [[[0, 32], [8, 22], [11, 36]], grey], [[[0, 32], [11, 36], [12, 45]], cream, 0.1], [[[0, 32], [12, 45], [0, 55]], grey, -1]]));
      both(c, 80, 134, 1.2, () => {
        path(c, 'M12 3L20 -5L32 -5L25 3.4Z', '#1c0806'); glow(c, '#ffd24a', 4, () => path(c, 'M15.4 1.8L21 -3.2L29.4 -3.4L24 2.2Z', shade(c, 15, 0, 30, 0, ['#fff6b0', '#ffc02e', '#ff7a12']))); path(c, 'M22 -3.6L23.6 -0.6L22 2.4L20.6 -0.6Z', '#1c0806'); disc(c, 20, -1.8, 0.8, '#ffffff');
        path(c, 'M0 30L6.4 28.4L4.4 34.4L0 37.6Z', '#1c0806'); path(c, 'M0 31.2L4 30L2.2 32.2L0 32.8Z', 'rgba(255,255,255,.55)'); path(c, 'M0 37.6L0 42L7.4 45.6', null, '#6a2a18', 0.9); for (const [x, y] of [[13, 31], [17, 32], [14.6, 34.6]]) disc(c, x, y, 0.55, '#8a4a2c');
        path(c, 'M0 -22L3 -13L0 -4L-3 -13Z', '#fff3d4'); path(c, 'M5.5 -17L7.6 -12.6L5.5 -8Z', '#fff3d4');
      });
      frame(c, '#ff8a3d'); return c;
    },
    'emberfox-over'() {
      const c = layer();
      for (const [n, low, high, wide, stops, col] of [[8, 40, 74, 15, [[0, 'rgba(200,40,8,0)'], [0.3, '#c23a0c'], [1, '#e85a14']], '#d63a0c'], [8, 26, 50, 12, [[0, '#ff7a1c'], [0.6, '#ffa136'], [1, '#ffc65a']], '#ff8a2a'], [8, 10, 28, 9, [[0, '#ffd46a'], [0.6, '#fff0b4'], [1, '#ffffff']], '#ffe08a']]) kit.flames(c, n, 262, low, high, wide, stops, col);
      return c;
    },

    /** Moonmoth: a luna moth in front of the moon. */
    moonmoth() {
      const c = layer(); sky(c, [0, '#070b1c'], [0.45, '#1a2450'], [0.8, '#3a3f86'], [1, '#141b3a']); stars(c, 120, 4, 236, '224,232,255'); halo(c, 80, 88, 104, '190,200,255', 0.55);
      const m = layer(); disc(m, 80, 84, 54, round(m, 66, 66, 92, ['#ffffff', '#e4e8ff', '#aab2e6'])); m.globalCompositeOperation = 'source-atop';
      for (const [x, y, r] of [[56, 58, 11], [98, 52, 8], [110, 84, 12], [60, 108, 9], [84, 122, 10], [44, 86, 6], [78, 40, 5], [104, 112, 6], [72, 76, 7]]) { disc(m, x, y, r, 'rgba(120,130,190,.3)'); disc(m, x - r * 0.12, y - r * 0.14, r * 0.8, 'rgba(210,216,250,.35)'); }
      for (let i = 0; i < 500; i++) disc(m, range(26, 134), range(30, 138), range(0.2, 0.8), `rgba(${rnd() > 0.5 ? '255,255,255' : '90,100,170'},${range(0.05, 0.22)})`);
      glow(c, 'rgba(200,210,255,.9)', 12, () => c.drawImage(m.canvas, 0, 0, W, H));
      cloud(c, 22, 206, 92, ['#8a8fd6', '#5a60ac', '#363c7c']); cloud(c, 142, 216, 100, ['#9a9fe2', '#666cba', '#3e4488']); cloud(c, 76, 252, 170, ['#a9b0f0', '#7378c8', '#474d96']);
      const fore = 'M1 -6C8 -22 26 -42 52 -50C62 -53 71 -51 70 -44C68 -35 61 -29 58 -19C55 -8 47 0 34 4C22 7 10 6 1 5Z';
      const hind = 'M1 2C14 4 34 2 45 11C53 19 50 33 40 40C35 45 35 55 40 66C45 77 48 88 42 94C35 99 29 90 26 80C22 68 22 58 18 48C12 36 5 24 1 14Z';
      halo(c, 80, 122, 84, '150,255,200', 0.42);
      both(c, 80, 118, 1.02, () => {
        for (const [d, x0, y0, x1, y1] of [[hind, 4, 6, 38, 90], [fore, 4, 0, 66, -46]]) {
          const p = new Path2D(d); c.save(); c.shadowColor = 'rgba(8,20,40,.8)'; c.shadowBlur = 4 * FINE; c.shadowOffsetY = 1.4 * FINE; c.fillStyle = shade(c, x0, y0, x1, y1, ['#f6fff4', '#bdf5cf', '#86dcae', '#a4ecc0', '#d6c8ff']); c.fill(p); c.restore();
          c.save(); c.clip(p);
          const veins = d === fore ? [[60, -48], [66, -40], [60, -28], [55, -15], [46, -2], [32, 6]] : [[46, 14], [48, 28], [40, 40], [38, 66], [40, 92], [26, 76], [16, 44]];
          for (const [x, y] of veins) { path(c, `M3 ${d === fore ? 0 : 6}Q${x * 0.5} ${y * 0.32} ${x} ${y}`, null, 'rgba(60,140,110,.55)', 0.9); path(c, `M3 ${d === fore ? 0 : 6}Q${x * 0.5} ${y * 0.32 - 0.8} ${x} ${y - 0.8}`, null, 'rgba(255,255,255,.6)', 0.5); }
          for (let i = 0; i < 240; i++) { const a = rnd() * TAU, r = range(6, 90); disc(c, Math.cos(a) * r, Math.sin(a) * r, 0.35, 'rgba(255,255,255,.35)'); }
          inner(c, p, 'rgba(48,120,104,.75)', 5, -1.5, -2); inner(c, p, 'rgba(255,255,255,.8)', 2.4, 0.8, 1); c.restore();
          path(c, d, null, '#cdb8ff', 1.5); path(c, d, null, 'rgba(255,255,255,.55)', 0.5);
        }
        // The dark front edge, and an eye on every wing.
        path(c, 'M1 -6C8 -22 26 -42 52 -50C62 -53 71 -51 70 -44', null, '#8a62d8', 3); path(c, 'M1 -6.6C8 -22.6 26 -42.6 52 -50.6C62 -53.6 70 -51.6 70 -45', null, '#e6d6ff', 0.9);
        for (const [x, y, r, a] of [[38, -26, 5, -0.7], [27, 24, 4.6, 0.5]]) { c.save(); c.translate(x, y); c.rotate(a); c.scale(1, 0.82); disc(c, 0, 0, r + 1.4, '#5a3aa8'); disc(c, 0, 0, r, '#ffe08a'); disc(c, 0, 0, r * 0.7, round(c, -1, -1, r, ['#ffb0d8', '#c04a9c', '#3a1a5c'])); path(c, `M${-r * 0.5} ${-r * 0.2}Q0 ${-r * 0.7} ${r * 0.5} ${-r * 0.2}`, null, '#ffffff', 0.9); c.restore(); }
      });
      // Its thick coat and the feathered feelers.
      const hair = (x, y, a, l, col, w = 0.7) => path(c, `M${x} ${y}q${Math.cos(a) * l * 0.5 + 0.6} ${Math.sin(a) * l * 0.5} ${Math.cos(a) * l} ${Math.sin(a) * l}`, null, col, w);
      path(c, 'M80 104C86 106 87 124 84 142C82 150 78 150 76 142C73 124 74 106 80 104Z', '#cfd4f4');
      for (let i = 0; i < 560; i++) { const k = rnd(), y = 104 + k * 42, w = 6.4 * Math.sin(Math.PI * Math.min(1, 0.2 + k * 0.76)), u = range(-1, 1); hair(80 + u * w, y, TAU / 4 + u * 0.8, range(2.4, 4.6), u > 0.4 ? '#a8aede' : rnd() > 0.4 ? '#ffffff' : '#dfe4ff', 0.6); }
      disc(c, 80, 103, 4.6, '#f4f6ff'); disc(c, 77, 101.6, 1.5, '#1a1438'); disc(c, 83, 101.6, 1.5, '#1a1438'); disc(c, 76.6, 101.2, 0.5, '#fff'); disc(c, 82.6, 101.2, 0.5, '#fff');
      both(c, 80, 100, 1, () => { const f = way([[2, -2, 0], [7, -9, 0], [14, -15, 0], [22, -17, 0]], 60); path(c, 'M' + f.map(p => p[0] + ' ' + p[1]).join('L'), null, '#ffe6a6', 1.1); f.forEach((p, i) => { if (i % 4 === 0 && i > 4) { const l = 5 * Math.sin(Math.PI * i / 60) + 1.2; for (const s of [-1, 1]) path(c, `M${p[0]} ${p[1]}l${-p[4] * l * s + p[3] * l * 0.5} ${p[3] * l * s + p[4] * l * 0.5}`, null, '#ffe6a6', 0.7); } }); });
      [[20, 34, 5], [140, 28, 4.4], [16, 150, 4], [146, 158, 5], [30, 118, 3], [134, 124, 3]].forEach(p => spark(c, ...p, '#eafff2')); frame(c, '#a6ecbd'); return c;
    },

    /** Glowtide: a jellyfish in deep water. The game lets it float. */
    glowtide() {
      const c = layer(); sky(c, [0, '#0e6f86'], [0.3, '#0a4460'], [0.7, '#05203a'], [1, '#020a18']); halo(c, 80, -10, 150, '150,255,246', 0.6);
      for (let i = 0; i < 9; i++) { const x = range(20, 140), l = range(110, 220), w = range(5, 13); c.fillStyle = shade(c, x, 0, x, l, ['rgba(190,255,250,.26)', 'rgba(120,230,240,.08)', 'rgba(120,230,240,0)']); c.beginPath(); c.moveTo(80 + (x - 80) * 0.6 - 3, -2); c.lineTo(80 + (x - 80) * 0.6 + 3, -2); c.lineTo(x + w, l); c.lineTo(x - w, l); c.fill(); }
      halo(c, 80, 100, 92, '40,220,230', 0.4);
      // Small ones far behind.
      for (const [x, y, s, a] of [[24, 60, 0.2, 0.5], [138, 84, 0.26, 0.6], [30, 172, 0.24, 0.55], [134, 196, 0.18, 0.45]]) { c.save(); c.globalAlpha = a; c.translate(x, y); c.scale(s, s); glow(c, '#4ff0f0', 5, () => path(c, 'M-34 6C-34 -34 34 -34 34 6C24 2 18 10 10 5C4 10 -4 10 -10 5C-18 10 -24 2 -34 6Z', '#7df5f2')); for (let i = -3; i <= 3; i++) path(c, `M${i * 8} 6C${i * 8 + 8} 30 ${i * 8 - 8} 50 ${i * 8 + 4} 84`, null, '#7df5f2', 3); c.restore(); }
      for (let i = 0; i < 46; i++) { const x = range(5, 155), y = range(8, 250), r = 0.6 + 2.6 * Math.pow(rnd(), 3); c.strokeStyle = 'rgba(190,255,255,.55)'; c.lineWidth = 0.45; c.beginPath(); c.arc(x, y, r, 0, TAU); c.stroke(); disc(c, x - r * 0.35, y - r * 0.35, r * 0.28, 'rgba(255,255,255,.85)'); }
      // Coral at the bottom.
      const branch = (x, y, a, l, w, col) => { if (l < 4) { disc(c, x, y, w * 0.8, col); return; } const X = x + Math.cos(a) * l, Y = y + Math.sin(a) * l; path(c, `M${x} ${y}L${X} ${Y}`, null, col, w); branch(X, Y, a - range(0.25, 0.6), l * 0.76, w * 0.78, col); branch(X, Y, a + range(0.25, 0.6), l * 0.72, w * 0.78, col); };
      for (const [x, l, col] of [[12, 17, '#0a3346'], [148, 19, '#0a3346'], [34, 13, '#0f4a58'], [124, 14, '#0f4a58']]) branch(x, 260, -TAU / 4, l, 5, col); for (const [x, l] of [[4, 11], [154, 12], [60, 8], [98, 8]]) branch(x, 260, -TAU / 4, l, 4, '#e8604f');
      frame(c, '#37dbe4'); return c;
    },
    'glowtide-over'() {
      const c = layer(), dome = 'M36 98C32 54 56 34 80 34C104 34 128 54 124 98C119 104 114 95 108 99C103 106 97 97 91 101C87 108 84 101 80 103C76 101 73 108 69 101C63 97 57 106 52 99C46 95 41 104 36 98Z';
      // Long threads first, then the frilled arms, then the bell in front of them.
      for (let i = 0; i < 15; i++) { const x = 40 + i * 5.7, sway = Math.sin(i * 1.9) * 9, l = 104 + 34 * Math.sin(i * 2.3 + 1), d = `M${x} 97C${x + sway} ${97 + l * 0.3} ${x - sway * 1.3} ${97 + l * 0.62} ${x + sway * 0.8} ${97 + l}`; glow(c, '#35e6ea', 2.4, () => path(c, d, null, i % 3 ? 'rgba(120,246,244,.85)' : 'rgba(255,150,130,.9)', i % 3 ? 0.8 : 1)); for (let k = 1; k < 9; k++) { const t = k / 9, u = 1 - t, bx = u * u * u * x + 3 * u * u * t * (x + sway) + 3 * u * t * t * (x - sway * 1.3) + t * t * t * (x + sway * 0.8), by = 97 + l * (3 * u * u * t * 0.3 + 3 * u * t * t * 0.62 + t * t * t); disc(c, bx, by, 0.85, '#eaffff'); } }
      for (const [x, sway, l, w] of [[58, 5, 92, 5.6], [102, 6, 98, 5.6], [72, 5, 120, 6.4], [88, 6, 112, 6.4]]) {
        const mid = way([[x, 94, 0], [x + sway, 94 + l * 0.3, 0], [x - sway, 94 + l * 0.62, 0], [x + sway * 0.6, 94 + l, 0]], 130), side = s => mid.map((p, i) => { const k = i / 130, r = w * (1 - 0.8 * k) * (0.78 + 0.22 * Math.sin(i * 0.5 + s)); return `${p[0] - p[4] * r * s} ${p[1] + p[3] * r * s}`; });
        const d = 'M' + side(1).join('L') + 'L' + side(-1).reverse().join('L') + 'Z'; glow(c, 'rgba(255,133,112,.7)', 4, () => path(c, d, shade(c, 0, 94, 0, 94 + l, ['#fff3ec', '#ffb39e', '#ff8570', 'rgba(255,120,110,.35)']))); path(c, d, null, 'rgba(255,255,255,.7)', 0.5); path(c, 'M' + mid.map(p => p[0] + ' ' + p[1]).join('L'), null, 'rgba(210,70,70,.6)', 0.8);
      }
      const p = new Path2D(dome); glow(c, '#2fe6ea', 11, () => { c.fillStyle = round(c, 80, 58, 66, ['#f2ffff', '#9afaf6', '#35d2dc', '#0f86a4', '#0a5c80']); c.fill(p); });
      c.save(); c.clip(p);
      // Light through the bell: four petals inside, ribs, and a pale rim.
      for (let i = 0; i < 4; i++) { c.save(); c.translate(80 + (i - 1.5) * 11.5, 70 + Math.abs(i - 1.5) * 1.6); c.rotate((i - 1.5) * 0.2); glow(c, '#ff8a78', 5, () => path(c, 'M0 -12C7 -10 7 4 0 9C-7 4 -7 -10 0 -12Z', round(c, 0, -2, 12, ['#fff4e6', '#ffab94', '#f0665c']))); path(c, 'M0 -8C3 -6 3 2 0 5C-3 2 -3 -6 0 -8Z', 'rgba(255,255,255,.6)'); c.restore(); }
      for (let i = -6; i <= 6; i++) path(c, `M80 34Q${80 + i * 8.6} 52 ${80 + i * 7.2} 106`, null, i % 2 ? 'rgba(255,255,255,.3)' : 'rgba(4,70,100,.35)', i % 2 ? 0.7 : 1.1);
      inner(c, p, 'rgba(3,60,92,.85)', 7, -2, -4); inner(c, p, 'rgba(255,255,255,.9)', 4, 1.4, 2);
      for (let i = 0; i < 70; i++) disc(c, range(38, 122), range(38, 96), range(0.3, 0.9), `rgba(255,255,255,${range(0.2, 0.7)})`);
      c.restore(); path(c, dome, null, '#e4ffff', 1); path(c, 'M50 64C54 50 64 43 74 41', null, 'rgba(255,255,255,.9)', 3); disc(c, 47.6, 72, 1.6, 'rgba(255,255,255,.9)');
      for (let i = 0; i < 9; i++) { const x = 42 + i * 9.5; disc(c, x, 96 + (i % 2) * 2.4, 1.7, '#ff8570'); disc(c, x - 0.4, 95.6 + (i % 2) * 2.4, 0.6, '#ffffff'); } return c;
    },

    /** Duskwing: a bat in front of the evening sun, above an old castle. */
    duskwing() {
      const c = layer(); sky(c, [0, '#1a0c2c'], [0.24, '#5a1f58'], [0.46, '#d2447c'], [0.62, '#ff8a62'], [0.76, '#ffc873'], [1, '#ffdf9c']); stars(c, 60, 4, 70, '255,220,240'); halo(c, 80, 116, 118, '255,214,140', 0.8);
      disc(c, 80, 116, 46, shade(c, 0, 70, 0, 162, ['#fff6cc', '#ffd98a', '#ff9a62', '#ff6a7a']));
      c.save(); for (const [x, y, w, h, a] of [[80, 138, 62, 2, 0.55], [70, 146, 54, 2.4, 0.6], [94, 153, 48, 2.2, 0.6]]) { c.fillStyle = `rgba(214,72,120,${a})`; c.beginPath(); c.ellipse(x, y, w, h, 0, 0, TAU); c.fill(); } c.restore();
      cloud(c, 18, 96, 70, ['#ff9aa4', '#b9487e', '#6c2a66']); cloud(c, 146, 76, 80, ['#ff8a9c', '#a63f78', '#5e2560']); cloud(c, 136, 168, 84, ['#ffd4a4', '#ff8f80', '#c9527e']); cloud(c, 20, 176, 78, ['#ffdcae', '#ff9a84', '#d05c80']);
      // Hills and the castle, one behind the other.
      kit.hill(c, 206, 6, 21, 1.2, '#7c2c5c'); const stone = '#2a1230', far = '#4c1c48';
      const tower = (x, y, w, roof, col) => { c.fillStyle = col; c.fillRect(x, y, w, H - y); path(c, `M${x - 2} ${y}L${x + w / 2} ${y - roof}L${x + w + 2} ${y}Z`, col); path(c, `M${x + w / 2} ${y - roof}L${x + w / 2} ${y - roof - 6}`, null, col, 0.8); path(c, `M${x + w / 2} ${y - roof - 6}l6 1.6l-6 1.8Z`, '#ff5f8f'); };
      const wall = (x, y, w, col) => { c.fillStyle = col; c.fillRect(x, y, w, H - y); for (let i = 0; i < w - 2; i += 5) c.fillRect(x + i, y - 3, 3, 4); };
      tower(28, 194, 9, 15, far); tower(120, 190, 10, 16, far); wall(30, 208, 98, far);
      wall(46, 214, 70, stone); tower(44, 196, 12, 20, stone); tower(66, 182, 16, 27, stone); tower(88, 200, 10, 17, stone); tower(104, 192, 13, 22, stone); wall(20, 230, 122, stone);
      for (const [x, y] of [[49, 204], [73, 192], [73, 206], [92, 208], [109, 202], [60, 222], [84, 222], [100, 224], [34, 240], [124, 240], [73, 240]]) glow(c, '#ffc24a', 3, () => path(c, `M${x - 1.5} ${y + 5}L${x - 1.5} ${y + 1.4}Q${x} ${y - 1.4} ${x + 1.5} ${y + 1.4}L${x + 1.5} ${y + 5}Z`, '#ffe08a'));
      kit.hill(c, 250, 3, 14, 2, '#180a1e');
      const wing = 'M4 -7C10 -17 15 -22 23 -24L25 -31L29 -24C46 -28 62 -20 75 4C70 0 64 -1 58 9C52 0 44 0 38 13C33 4 25 4 19 18C15 11 9 11 4 16Z';
      c.save(); c.translate(80, 108); c.scale(0.98, 0.98); halo(c, 0, 0, 60, '90,14,60', 0.5);
      both(c, 0, 0, 1, () => {
        const p = new Path2D(wing); c.save(); c.shadowColor = 'rgba(40,6,40,.6)'; c.shadowBlur = 5 * FINE; c.shadowOffsetY = 2 * FINE; c.fillStyle = shade(c, 4, -20, 70, 14, ['#2a0f30', '#4a1746', '#7a2358', '#a83466']); c.fill(p); c.restore();
        c.save(); c.clip(p); for (const [x, y] of [[75, 4], [58, 9], [38, 13], [19, 18]]) { path(c, `M27 -24Q${(27 + x) / 2 + 5} ${(y - 24) / 2 - 3} ${x} ${y}`, null, '#1c0a22', 2); path(c, `M26.6 -24.6Q${(27 + x) / 2 + 4.4} ${(y - 24) / 2 - 3.8} ${x - 0.4} ${y - 0.6}`, null, 'rgba(255,150,170,.75)', 0.6); }
        for (let i = 0; i < 26; i++) { const x = range(10, 68), y = range(-20, 12); path(c, `M${x} ${y}q${range(-3, 3)} ${range(2, 5)} ${range(-4, 4)} ${range(5, 9)}`, null, 'rgba(255,130,150,.2)', 0.45); }
        inner(c, p, 'rgba(255,170,150,.85)', 2.4, 0, 1.3); inner(c, p, 'rgba(20,4,24,.8)', 4, 0, -1.6); c.restore(); path(c, wing, null, '#1c0a22', 1.1); path(c, 'M4 -7C10 -17 15 -22 23 -24L25 -31L29 -24C46 -28 62 -20 75 4', null, '#ff8fae', 0.8);
      });
      const body = new Path2D('M-8 -14L-13 -35C-7 -31 -4 -27 -3 -22L3 -22C4 -27 7 -31 13 -35L8 -14C11 -4 9 14 0 26C-9 14 -11 -4 -8 -14Z'); c.fillStyle = shade(c, 0, -34, 0, 26, ['#5c1f4e', '#3a1238', '#1c0a22']); c.strokeStyle = '#1c0a22'; c.lineWidth = 1.4; c.stroke(body); c.fill(body);
      c.save(); c.clip(body); for (let i = 0; i < 170; i++) { const x = range(-10, 10), y = range(-10, 24); path(c, `M${x} ${y}q${x * 0.05} 1.4 ${x * 0.08} ${range(1.8, 3.4)}`, null, rnd() > 0.5 ? 'rgba(255,140,170,.26)' : 'rgba(20,4,24,.35)', 0.5); } inner(c, body, 'rgba(255,150,170,.7)', 2.4, 0.8, 1.2); c.restore();
      both(c, 0, 0, 1, () => { path(c, 'M4.6 -20C6 -25 8.4 -28.6 11 -31.4L7.4 -18Z', '#ff7aa0'); glow(c, '#ffc24a', 3, () => path(c, 'M1.8 -13.6C3 -16.4 6 -16.8 7.4 -15.2C6.8 -12.4 3.6 -11.6 1.8 -13.6Z', '#ffe27a')); disc(c, 4.7, -14.2, 0.9, '#2a0a20'); path(c, 'M1 -6.6L2.4 -2.8L3.4 -6.8Z', '#ffffff'); }); path(c, 'M-1.8 -9.8Q0 -11.4 1.8 -9.8Q0 -7.8 -1.8 -9.8Z', '#ff9ab6'); path(c, 'M-4.4 -7Q0 -5.2 4.4 -7', null, '#1c0a22', 0.8); c.restore();
      for (const [x, y, s, a] of [[34, 40, 0.22, -0.2], [124, 34, 0.18, 0.25], [54, 24, 0.13, 0.1], [104, 52, 0.12, -0.1], [142, 128, 0.15, 0.3], [18, 136, 0.14, -0.25]]) { c.save(); c.translate(x, y); c.rotate(a); both(c, 0, 0, s, () => path(c, wing, '#1c0a22')); disc(c, 0, 0, 14 * s, '#1c0a22'); c.restore(); }
      frame(c, '#ff6f9c'); return c;
    },

    /** Two carp that follow each other around. */
    koi() {
      const c = layer(); sky(c, [0, '#0a1030'], [0.5, '#122a56'], [1, '#081024']); halo(c, 80, 122, 110, '60,130,210', 0.55);
      for (let i = 0; i < 40; i++) { const x = range(0, W), y = range(0, H); c.save(); c.translate(x, y); c.scale(1, 0.3); halo(c, 0, 0, range(10, 34), '120,190,255', range(0.05, 0.2)); c.restore(); }
      for (const [x, y, n] of [[80, 122, 6], [34, 212, 3], [130, 34, 3]]) for (let i = 1; i <= n; i++) { c.strokeStyle = `rgba(190,226,255,${0.34 - i * 0.04})`; c.lineWidth = 0.7; c.beginPath(); c.ellipse(x, y, i * 13, i * 12.4, 0, 0, TAU); c.stroke(); }
      const noise = (x, y, k) => Math.sin(x * 0.21 * k + 1.3) * Math.cos(y * 0.17 * k - 0.6) + 0.5 * Math.sin(x * 0.47 * k - y * 0.31 * k + 2) + 0.3 * Math.sin(x * 0.9 * k + y * 0.7 * k);
      const fish = (cx, cy, R, from, base, patch, ink, k, off) => {
        const wide = [5.4, 9.8, 12, 13.2, 13.5, 12.8, 11.4, 9.4, 7.2, 5, 3.4, 2.4], line = way(wide.map((w, i) => { const a = from + i / (wide.length - 1) * 2.5; return [cx + Math.cos(a) * (R + 2.5 * Math.sin(i * 0.9)), cy + Math.sin(a) * (R + 2.5 * Math.sin(i * 0.9)), w]; }), 1000), at = f => line[Math.round(f * 1000)]; line.forEach(p => { if (p[5] < 6) p[2] *= Math.sqrt(1 - Math.pow(1 - p[5] / 6, 2)); });
        const fin = (f, side, l, w, lean, rays) => { const [x, y, r, tx, ty] = at(f); c.save(); c.translate(x - ty * r * 0.8 * side, y + tx * r * 0.8 * side); c.rotate(Math.atan2(ty, tx) + side * lean); const d = `M${-w * 0.4} 0C${l * 0.2} ${-w * 0.9} ${l * 0.8} ${-w * 1.1} ${l} ${-w * 0.2}C${l * 0.86} ${w * 0.2} ${l * 0.9} ${w * 0.6} ${l * 0.66} ${w * 0.9}C${l * 0.4} ${w * 0.8} ${l * 0.1} ${w * 0.6} ${-w * 0.4} 0Z`, p = new Path2D(d); c.fillStyle = shade(c, 0, 0, l, 0, [patch + 'ee', '#ffffffcc', '#ffffff77']); c.fill(p); c.save(); c.clip(p); for (let i = 0; i < rays; i++) path(c, `M0 0L${l * 1.1} ${-w * 1.2 + i / (rays - 1) * w * 2.3}`, null, 'rgba(255,255,255,.65)', 0.45); c.restore(); path(c, d, null, 'rgba(255,255,255,.7)', 0.5); c.restore(); };
        c.save(); c.shadowColor = 'rgba(2,6,24,.8)'; c.shadowBlur = 7 * FINE; c.shadowOffsetX = 3 * FINE; c.shadowOffsetY = 5 * FINE; const rim = s => line.filter((_, i) => i % 20 === 0).map(p => `${p[0] - p[4] * p[2] * s * 0.9} ${p[1] + p[3] * p[2] * s * 0.9}`); path(c, 'M' + rim(1).join('L') + 'L' + rim(-1).reverse().join('L') + 'Z', base[1]); c.restore();
        // Tail first, then the fins under the body.
        for (const s of [-1, 1]) fin(0.985, s, 27, 9, 0.28, 9); fin(0.985, 1, 20, 7, 0, 7); for (const s of [-1, 1]) { fin(0.26, s, 21, 9, 0.85, 9); fin(0.56, s, 12, 5, 0.7, 6); }
        const tones = base.map(rgb), red = [ink[0], patch, ink[1]].map(rgb);
        tube(c, line, (s, u, lit) => { const row = s / 3.1, a = Math.asin(u) * 3 + (Math.floor(row) & 1 ? 0.5 : 0), d = Math.hypot((a - Math.round(a)) * 1.5, (row % 1) - 0.15), edge = s > 17 && d > 0.8 ? 0.86 : 1, n = noise(s + off, u * 16, k); return ramp(n > 0.28 ? red : tones, (0.16 + lit * 0.86) * edge); }, 'rgba(4,8,28,.9)');
        // The fin along the back, eyes, mouth and barbels.
        const top = []; for (let i = 300; i <= 640; i += 10) { const [x, y, , tx, ty] = line[i], h = 4.4 * Math.sin(Math.PI * (i - 300) / 340); top.push(`${x - ty * h} ${y + tx * h}`); } const mid = line.slice(300, 641).filter((_, i) => i % 10 === 0).map(p => p[0] + ' ' + p[1]); path(c, 'M' + mid.join('L') + 'L' + top.reverse().join('L') + 'Z', '#ffffffb0', 'rgba(255,255,255,.8)', 0.5);
        const [hx, hy, , tx, ty] = at(0.03), turn = Math.atan2(ty, tx); c.save(); c.translate(hx, hy); c.rotate(turn); for (const s of [-1, 1]) { disc(c, 10, s * 6.6, 2.1, '#fdf6da'); disc(c, 9.8, s * 7, 1.4, '#0a0c1c'); disc(c, 9.4, s * 7.4, 0.5, '#ffffff'); path(c, `M0 ${s * 2.4}Q-5 ${s * 4} -7 ${s * 8}`, null, base[1], 0.9); path(c, `M17 ${s * 9.4}Q21 ${s * 4} 19 0`, null, 'rgba(90,40,50,.35)', 0.8); } path(c, 'M1 -2Q-1.4 0 1 2', null, 'rgba(120,40,50,.8)', 1); c.restore();
      };
      fish(80, 122, 43, -2.7, ['#8fa0c8', '#f4f2f6', '#ffffff'], '#ec3f2c', ['#8c1420', '#ff8a6a'], 1, 11); fish(80, 122, 43, 0.44, ['#7a4208', '#f0a428', '#fff0b0'], '#1c2036', ['#0a0c1c', '#5a628c'], 0.86, 47);
      const pad = (x, y, r, a) => { c.save(); c.translate(x, y); c.rotate(a); c.shadowColor = 'rgba(2,6,24,.7)'; c.shadowBlur = 5 * FINE; c.shadowOffsetY = 3 * FINE; const p = new Path2D(); p.moveTo(0, 0); p.arc(0, 0, r, 0.22, TAU - 0.22); p.closePath(); c.fillStyle = round(c, 0, 0, r, ['#8fe0a0', '#3fa878', '#1c6a5c']); c.fill(p); c.restore(); c.save(); c.translate(x, y); c.rotate(a); for (let i = 1; i < 13; i++) { const b = 0.22 + i / 13 * (TAU - 0.44); path(c, `M0 0L${Math.cos(b) * r * 0.94} ${Math.sin(b) * r * 0.94}`, null, 'rgba(200,255,210,.4)', 0.5); } c.strokeStyle = 'rgba(210,255,214,.7)'; c.lineWidth = 0.7; c.beginPath(); c.arc(0, 0, r - 0.4, 0.22, TAU - 0.22); c.stroke(); disc(c, r * 0.3, -r * 0.4, 1.3, 'rgba(255,255,255,.85)'); c.restore(); };
      const lotus = (x, y, r) => { halo(c, x, y, r * 2.4, '255,170,210', 0.45); for (const [n, l, w, o, t] of [[9, 1, 0.34, 0, ['#e0609c', '#ff9cc4', '#ffe0ee']], [8, 0.78, 0.3, 0.3, ['#ee78ac', '#ffb4d2', '#fff0f6']], [6, 0.52, 0.26, 0.1, ['#f79ac2', '#ffd0e2', '#ffffff']]]) for (let i = 0; i < n; i++) { c.save(); c.translate(x, y); c.rotate(o + i / n * TAU); const L = r * l, q = r * w; path(c, `M0 0C${L * 0.3} ${-q} ${L * 0.8} ${-q * 0.8} ${L} 0C${L * 0.8} ${q * 0.8} ${L * 0.3} ${q} 0 0Z`, shade(c, 0, 0, L, 0, t), 'rgba(170,40,100,.45)', 0.5); path(c, `M${L * 0.2} 0L${L * 0.88} 0`, null, 'rgba(255,255,255,.6)', 0.4); c.restore(); } disc(c, x, y, r * 0.2, '#ffd65a'); for (let i = 0; i < 10; i++) disc(c, x + Math.cos(i) * r * 0.2, y + Math.sin(i * 1.7) * r * 0.2, 0.7, '#ff9c2a'); };
      pad(26, 32, 17, 0.6); pad(48, 18, 10, 2.4); pad(136, 222, 19, 3.6); pad(112, 240, 12, 5); pad(148, 198, 9, 1); pad(16, 236, 11, 5.4); lotus(33, 36, 14); lotus(130, 220, 16);
      for (const [x, y, a] of [[122, 52, 0.4], [24, 178, 2.2], [68, 226, 4], [140, 132, 1.2], [96, 24, 5]]) { c.save(); c.translate(x, y); c.rotate(a); path(c, 'M0 0C3 -4 9 -3 10 0C8 3 3 3 0 0Z', shade(c, 0, 0, 10, 0, ['#ff9cc4', '#fff0f6'])); c.restore(); }
      frame(c, '#8cc8ff'); return c;
    },

    /** Reaper: a hooded figure with its scythe in front of a violet moon. */
    reaper() {
      const c = layer(); sky(c, [0, '#07050f'], [0.5, '#1c1236'], [0.85, '#37205c'], [1, '#0b0716']); stars(c, 80, 4, 150, '214,196,255'); halo(c, 80, 86, 116, '170,120,255', 0.65);
      const m = layer(); disc(m, 80, 84, 60, round(m, 62, 62, 100, ['#fbf6ff', '#d4c0ff', '#8d6be0'])); m.globalCompositeOperation = 'source-atop'; for (const [x, y, r] of [[52, 58, 12], [104, 46, 9], [116, 92, 12], [48, 104, 9], [92, 128, 10], [76, 36, 6]]) { disc(m, x, y, r, 'rgba(90,60,170,.3)'); disc(m, x - 1.4, y - 1.6, r * 0.8, 'rgba(230,214,255,.35)'); } for (let i = 0; i < 420; i++) disc(m, range(20, 140), range(24, 144), range(0.2, 0.9), `rgba(${rnd() > 0.5 ? '255,255,255' : '80,50,160'},${range(0.05, 0.2)})`);
      glow(c, 'rgba(180,140,255,.95)', 13, () => c.drawImage(m.canvas, 0, 0, W, H));
      const branch = (x, y, a, l, w) => { if (l < 3) return; const X = x + Math.cos(a) * l, Y = y + Math.sin(a) * l; path(c, `M${x} ${y}Q${(x + X) / 2 + range(-1.5, 1.5)} ${(y + Y) / 2 + range(-1.5, 1.5)} ${X} ${Y}`, null, '#0b0716', w); branch(X, Y, a + range(-0.75, -0.15), l * range(0.66, 0.84), w * 0.7); branch(X, Y, a + range(0.15, 0.75), l * range(0.6, 0.8), w * 0.68); };
      branch(-4, 214, -0.9, 27, 6); branch(166, 204, -2.2, 25, 5.4); for (const [x, y, s] of [[34, 34, 1], [122, 26, 0.8], [140, 62, 0.65], [20, 76, 0.6]]) { c.save(); c.translate(x, y); c.scale(s, s); path(c, 'M0 0C-3 -5 -9 -7 -14 -5C-10 -4 -8 -2 -6 1C-3 1 -1 2 0 4C1 2 3 1 6 1C8 -2 10 -4 14 -5C9 -7 3 -5 0 0Z', '#0b0716'); c.restore(); }
      const mist = (y, a, col = '150,110,230') => { for (let i = 0; i < 9; i++) { c.save(); c.translate(range(0, W), y + range(-6, 6)); c.scale(1, 0.24); halo(c, 0, 0, range(30, 60), col, a); c.restore(); } }; mist(206, 0.3);
      // The robe, in heavy folds that end in rags.
      const robe = 'M80 78C96 80 108 94 113 112C122 138 130 178 140 226L133 219L131 238L122 226L118 246L108 230L102 252L93 233L86 256L78 234L69 254L62 231L52 248L48 228L38 242L36 222L27 230L22 222C32 178 40 138 48 112C53 94 64 80 80 78Z', p = new Path2D(robe);
      glow(c, 'rgba(170,120,255,.8)', 5, () => { c.fillStyle = shade(c, 30, 80, 130, 250, ['#3a2866', '#1d1338', '#0e0820', '#07040f']); c.fill(p); });
      c.save(); c.clip(p); for (const [x0, x1, w, a] of [[62, 30, 7, 0.55], [68, 52, 6, 0.5], [76, 72, 5, 0.35], [88, 94, 6, 0.4], [96, 116, 7, 0.5], [102, 134, 6, 0.45]]) { const g = `M${x0} 104C${(x0 * 2 + x1) / 3} 150 ${(x0 + x1 * 2) / 3} 196 ${x1} 256`; path(c, g, null, `rgba(4,2,12,${a + 0.2})`, w); c.save(); c.translate(-w * 0.55, 0); path(c, g, null, `rgba(176,140,255,${a * 0.75})`, 1.1); c.restore(); } inner(c, p, 'rgba(196,160,255,.85)', 3, 1.1, 1); inner(c, p, 'rgba(2,0,8,.8)', 8, -3, -2); c.restore();
      // The scythe stands behind the hand but in front of the robe.
      c.save(); c.translate(116, 146); c.rotate(0.1); solid(c, 'M-2 -112C0 -60 1 0 -3 104L2 104C6 0 5 -60 3 -112Z', ['#a88ad8', '#4a3270', '#1c1032', '#07040f'], 2, 0.8); for (const y of [-94, -40, 44, 88]) solid(c, `M-3.6 ${y}L4.6 ${y}L4.2 ${y + 5}L-3.4 ${y + 5}Z`, ['#ffe9b0', '#c9963c', '#5c3a10', '#07040f'], 1.4, 0.6);
      const blade = 'M4 -112C-22 -131 -66 -128 -104 -92C-74 -108 -40 -110 -8 -92L4 -96Z', b = new Path2D(blade); glow(c, '#b48cff', 6, () => { c.fillStyle = shade(c, -100, -96, 4, -120, ['#ffffff', '#cdbcf4', '#6c56a4', '#332454']); c.fill(b); }); c.save(); c.clip(b); path(c, 'M-104 -92C-74 -108 -40 -110 -8 -92', null, '#ffffff', 5); path(c, 'M-96 -99C-66 -116 -36 -118 -2 -103', null, 'rgba(50,30,90,.7)', 1); for (let i = 0; i < 26; i++) path(c, `M${-90 + i * 3.6} -120l-3 16`, null, 'rgba(255,255,255,.13)', 0.5); c.restore(); path(c, blade, null, '#0b0716', 1); path(c, 'M4 -112C14 -118 20 -114 24 -106C17 -109 10 -106 3 -100Z', '#8d78c4', '#0b0716', 0.9); solid(c, circle(0.6, -103, 5), ['#fff0c0', '#c9963c', '#5c3a10', '#07040f'], 2, 0.7); glow(c, '#c08cff', 5, () => disc(c, 0.6, -103, 2.2, '#f0dcff')); c.restore();
      // Hood with nothing in it but two lights.
      const hood = 'M80 54C98 56 108 76 107 100C105 114 97 124 80 130C63 124 55 114 53 100C52 76 62 56 80 54Z', h = new Path2D(hood); glow(c, 'rgba(170,120,255,.7)', 5, () => { c.fillStyle = shade(c, 56, 56, 104, 130, ['#584090', '#2c1c52', '#130b26']); c.fill(h); }); c.save(); c.clip(h); inner(c, h, 'rgba(206,176,255,.95)', 3, 1.2, 1.4); for (const d of ['M80 54C66 66 60 82 60 104', 'M80 54C94 66 100 82 100 104', 'M80 54C73 62 68 70 66 80', 'M80 54C87 62 92 70 94 80']) path(c, d, null, 'rgba(8,4,20,.6)', 1.2); c.restore();
      const hole = new Path2D('M80 68C92 70 98 84 97 100C95 112 90 118 80 123C70 118 65 112 63 100C62 84 68 70 80 68Z'); c.fillStyle = round(c, 80, 98, 32, ['#05030c', '#05030c', '#150c2c']); c.fill(hole); c.save(); c.clip(hole); inner(c, hole, 'rgba(150,110,230,.6)', 3, -0.6, -1.2); c.restore(); path(c, 'M80 68C92 70 98 84 97 100C95 112 90 118 80 123C70 118 65 112 63 100C62 84 68 70 80 68Z', null, '#7a5cc0', 0.9);
      for (const s of [-1, 1]) { halo(c, 80 + s * 7, 94, 13, '190,130,255', 0.95); path(c, `M${80 + s * 2.6} 95.6L${80 + s * 11.4} 90.4C${80 + s * 11.6} 95.4 ${80 + s * 7} 98.4 ${80 + s * 2.6} 95.6Z`, '#f6ecff'); }
      // Sleeve and the bones of the hand around the shaft.
      solid(c, 'M88 128C100 126 110 130 119 139L114 157C106 158 98 154 90 160C84 150 84 138 88 128Z', ['#8a6cc8', '#2c1c52', '#0e0820', '#07040f'], 4, 0.8); for (let i = 0; i < 4; i++) { const y = 138 + i * 4.4; path(c, `M112 ${y}Q118 ${y - 1.6} 123 ${y + 0.8}`, null, '#0b0716', 4); path(c, `M112 ${y}Q118 ${y - 1.6} 123 ${y + 0.8}`, null, '#e8dcf6', 2.5); disc(c, 117.4, y - 0.8, 1.6, '#fffaff'); }
      mist(236, 0.42); mist(252, 0.55, '190,150,255'); for (let i = 0; i < 30; i++) disc(c, range(8, 152), range(150, 250), range(0.4, 1.2), `rgba(206,170,255,${range(0.3, 0.9)})`); frame(c, '#8d6be0'); return c;
    }
  };
};
