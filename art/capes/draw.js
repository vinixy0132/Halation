// Draws the poster capes. Run with: node draw.js PNG_FOLDER [GAME_FOLDER] (needs Playwright with Chromium).
// The game's own files are gzipped: all of red, green, blue and alpha, each pixel as the difference to the one before.
// Every picture is 160 x 256 pixels, 16 for each pixel of a normal cape. "over" layers are moved by the game.
const { chromium } = require('playwright');
const fs = require('fs');
const zlib = require('zlib');

function pictures(names) {
  const W = 160, H = 256, FINE = 4;
  const TAU = Math.PI * 2;
  let seed = 1;
  const rnd = () => { seed = (seed * 16807) % 2147483647; return seed / 2147483647; };
  const range = (a, b) => a + (b - a) * rnd();
  const layer = () => {
    const e = document.createElement('canvas'); e.width = W * FINE; e.height = H * FINE;
    const c = e.getContext('2d'); c.scale(FINE, FINE); c.lineCap = c.lineJoin = 'round'; return c;
  };
  const sky = (c, ...stops) => {
    const g = c.createLinearGradient(0, 0, 0, H);
    stops.forEach(([at, col]) => g.addColorStop(at, col)); c.fillStyle = g; c.fillRect(0, 0, W, H);
  };
  const halo = (c, x, y, r, col, power = 1) => {
    const g = c.createRadialGradient(x, y, 0, x, y, r);
    for (let i = 0; i <= 8; i++) { const k = i / 8; g.addColorStop(k, `rgba(${col},${power * Math.pow(1 - k, 2.2)})`); }
    c.fillStyle = g; c.fillRect(x - r, y - r, 2 * r, 2 * r);
  };
  const disc = (c, x, y, r, col) => { c.fillStyle = col; c.beginPath(); c.arc(x, y, r, 0, TAU); c.fill(); };
  const path = (c, d, fill, stroke, width) => {
    const p = new Path2D(d);
    if (fill) { c.fillStyle = fill; c.fill(p); }
    if (stroke) { c.strokeStyle = stroke; c.lineWidth = width; c.stroke(p); }
  };
  const glow = (c, col, blur, f) => { c.save(); c.shadowColor = col; c.shadowBlur = blur * FINE; f(); c.restore(); };
  const spark = (c, x, y, r, col) => {
    c.fillStyle = col; c.beginPath();
    for (let i = 0; i < 4; i++) {
      const a = i * TAU / 4 - TAU / 4, b = a + TAU / 4;
      if (i === 0) c.moveTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
      c.quadraticCurveTo(x, y, x + Math.cos(b) * r, y + Math.sin(b) * r);
    }
    c.fill();
  };
  const stars = (c, n, y0, y1, col = '255,255,255') => {
    for (let i = 0; i < n; i++) disc(c, range(4, W - 4), range(y0, y1), range(0.35, 0.95), `rgba(${col},${range(0.35, 1)})`);
  };
  const frame = (c, col) => { c.strokeStyle = col; c.lineWidth = 2; c.strokeRect(1, 1, W - 2, H - 2); };
  // A hill line from soft waves.
  const hill = (c, y, amp, len, off, fill) => {
    c.fillStyle = fill; c.beginPath(); c.moveTo(0, H);
    for (let x = 0; x <= W; x++) c.lineTo(x, y + amp * (Math.sin(x / len + off) + 0.45 * Math.sin(x / len * 2.3 + off * 2)));
    c.lineTo(W, H); c.fill();
  };
  const pine = (c, x, base, h, col) => {
    c.fillStyle = col; c.beginPath(); c.moveTo(x, base - h);
    const tiers = Math.max(5, Math.round(h / 8));
    for (let side = 1; side >= -1; side -= 2) {
      for (let k = 0; k < tiers; k++) {
        const i = side > 0 ? k : tiers - 1 - k;
        const wide = h * 0.2 * (i + 1) / tiers * (0.85 + 0.3 * rnd());
        const y = base - h + h * 0.95 * (i + 1) / tiers;
        if (side > 0) { c.lineTo(x + wide, y + 1); c.lineTo(x + wide * 0.42, y - 0.5); }
        else { c.lineTo(x - wide * 0.42, y - 0.5); c.lineTo(x - wide, y + 1); }
      }
    }
    c.closePath(); c.fill(); c.fillRect(x - h * 0.018, base - h * 0.08, h * 0.036, h * 0.1);
  };
  const cloud = (c, x, y, w, tones) => {
    // One silhouette from many puffs, then soft light on their upper left sides and shade towards the flat base.
    const l = layer(); const puffs = [];
    for (let i = 0; i < 15; i++) {
      const t = (i + 0.5) / 15 + range(-0.03, 0.03), k = Math.pow(Math.sin(Math.PI * Math.min(0.97, Math.max(0.03, t))), 0.8);
      const r = w * (0.045 + 0.115 * k * range(0.6, 1.1));
      puffs.push([x + (t - 0.5) * w * 0.9, y - r * 0.55 - k * w * 0.13 * range(0.2, 1.5), r]);
    }
    puffs.sort((p, q) => p[1] - q[1]);
    l.beginPath(); l.rect(-W, 0, W * 3, y); l.clip();
    for (const [px, py, r] of puffs) { disc(l, px, py, r, tones[1]); l.fillStyle = tones[1]; l.fillRect(px - r * 0.8, py, r * 1.6, y - py); }
    l.globalCompositeOperation = 'source-atop';
    const clear = hex => hex + '00';
    for (const [px, py, r] of puffs) {
      // The shade a puff throws on the ones behind it, then its own light.
      let g = l.createRadialGradient(px, py - r * 0.1, r * 0.75, px, py - r * 0.1, r * 1.35); g.addColorStop(0, tones[2] + '66'); g.addColorStop(1, clear(tones[2])); disc(l, px, py, r * 1.35, g);
      g = l.createRadialGradient(px, py, r * 0.2, px, py, r); g.addColorStop(0, tones[1]); g.addColorStop(0.75, tones[1] + 'e0'); g.addColorStop(1, clear(tones[1])); disc(l, px, py, r, g);
      g = l.createRadialGradient(px - r * 0.25, py - r * 0.4, 0, px - r * 0.25, py - r * 0.4, r * 0.85); g.addColorStop(0, tones[0]); g.addColorStop(0.45, tones[0] + 'c0'); g.addColorStop(1, clear(tones[0])); disc(l, px - r * 0.25, py - r * 0.4, r * 0.85, g);
    }
    const g = l.createLinearGradient(0, y - w * 0.2, 0, y); g.addColorStop(0, clear(tones[2])); g.addColorStop(1, tones[2]); l.fillStyle = g; l.fillRect(-W, y - w * 0.2, W * 3, w * 0.2);
    c.drawImage(l.canvas, 0, 0, W, H);
  };
  const petal = (c, cx, cy, r, a, fill) => {
    c.save(); c.translate(cx, cy); c.rotate(a); c.fillStyle = fill; c.beginPath(); c.moveTo(0, 0);
    c.bezierCurveTo(r * 0.75, -r * 0.35, r * 0.6, -r * 1.05, r * 0.14, -r); c.lineTo(0, -r * 0.84); c.lineTo(-r * 0.14, -r);
    c.bezierCurveTo(-r * 0.6, -r * 1.05, -r * 0.75, -r * 0.35, 0, 0); c.fill(); c.restore();
  };
  const blossom = (c, x, y, r, a) => {
    for (let i = 0; i < 5; i++) {
      const g = c.createRadialGradient(x, y, 0, x, y, r); g.addColorStop(0, '#f2799f'); g.addColorStop(0.45, '#ffc2d6'); g.addColorStop(1, '#fff0f5');
      petal(c, x, y, r, a + i * TAU / 5, g);
    }
    for (let i = 0; i < 7; i++) {
      const b = a + i * TAU / 7, q = r * 0.42;
      c.strokeStyle = '#d64f7f'; c.lineWidth = 0.5; c.beginPath(); c.moveTo(x, y); c.lineTo(x + Math.cos(b) * q, y + Math.sin(b) * q); c.stroke();
      disc(c, x + Math.cos(b) * q, y + Math.sin(b) * q, 0.75, '#ffd36b');
    }
  };
  const flames = (c, n, base, low, high, wide, stops, glowing) => {
    for (let i = 0; i < n; i++) {
      const x = (i + 0.5) / n * W + range(-5, 5), h = range(low, high) * (1 - 0.35 * Math.abs(x / W - 0.5) * 2), w = wide * range(0.75, 1.2), l = range(-0.5, 0.5) * w;
      const g = c.createLinearGradient(0, base - h, 0, base); stops.forEach(([at, col]) => g.addColorStop(at, col));
      glow(c, glowing, 5, () => {
        c.fillStyle = g; c.beginPath(); c.moveTo(x - w, base + 4);
        c.bezierCurveTo(x - w * 1.1, base - h * 0.35, x - w * 0.1 + l, base - h * 0.45, x + l * 1.6, base - h);
        c.bezierCurveTo(x + w * 0.35 + l, base - h * 0.6, x + w * 1.2, base - h * 0.4, x + w, base + 4); c.fill();
      });
    }
  };

  const art = {
    synthwave() {
      const c = layer(); sky(c, [0, '#12062e'], [0.3, '#3a0f63'], [0.52, '#a3237f'], [0.64, '#ff5f7e']); stars(c, 60, 6, 90);
      const hy = 164; halo(c, 80, 112, 96, '255,90,150', 0.75);
      c.save(); c.beginPath(); c.arc(80, 112, 47, 0, TAU); c.clip();
      const g = c.createLinearGradient(0, 65, 0, 159); g.addColorStop(0, '#fff07a'); g.addColorStop(0.45, '#ffa14d'); g.addColorStop(1, '#ff2e88'); c.fillStyle = g;
      let y = 64; for (const [solid, gap] of [[44, 2], [9, 3], [8, 4], [7, 5], [6, 6], [4, 9]]) { c.fillRect(30, y, 100, solid); y += solid + gap; }
      c.restore();
      const ridge = (pts, col, line) => { const d = 'M' + pts.map(p => p.join(' ')).join('L'); path(c, d + `L160 ${hy}L0 ${hy}Z`, col); path(c, d, null, line, 1); };
      ridge([[0, 142], [14, 132], [26, 146], [38, 136], [54, 158], [66, 164]], '#2a0b4d', '#ff5fd0');
      ridge([[98, 164], [112, 150], [124, 156], [138, 134], [150, 144], [160, 130]], '#2a0b4d', '#ff5fd0');
      const f = c.createLinearGradient(0, hy, 0, H); f.addColorStop(0, '#4a1175'); f.addColorStop(1, '#0d0424'); c.fillStyle = f; c.fillRect(0, hy, W, H - hy);
      glow(c, '#ff4fd8', 3, () => {
        c.strokeStyle = '#ff6be6'; c.lineWidth = 0.9;
        for (let i = -14; i <= 14; i++) { c.beginPath(); c.moveTo(80 + i * 7, hy); c.lineTo(80 + i * 34, H); c.stroke(); }
        for (let i = 0; i < 9; i++) { const yy = hy + (H - hy) * Math.pow(i / 8.4, 1.9); c.lineWidth = 0.6 + i * 0.09; c.beginPath(); c.moveTo(0, yy); c.lineTo(W, yy); c.stroke(); }
        c.strokeStyle = '#ffd1f7'; c.lineWidth = 1.2; c.beginPath(); c.moveTo(0, hy); c.lineTo(W, hy); c.stroke();
      });
      frame(c, '#ff7ad9'); return c;
    },
    midnight() {
      const c = layer(); sky(c, [0, '#070b24'], [0.5, '#152457'], [1, '#33478f']); stars(c, 120, 6, 200);
      halo(c, 82, 92, 92, '255,232,170', 0.42);
      const m = layer(); disc(m, 82, 92, 36, '#ffedb5'); m.globalCompositeOperation = 'source-atop';
      halo(m, 60, 104, 34, '255,205,110', 0.8); disc(m, 58, 82, 3.4, 'rgba(226,170,80,.45)'); disc(m, 64, 112, 4.6, 'rgba(226,170,80,.4)'); disc(m, 54, 98, 2.4, 'rgba(226,170,80,.4)');
      m.globalCompositeOperation = 'destination-out'; disc(m, 97, 84, 32, '#000'); c.save(); c.setTransform(1, 0, 0, 1, 0, 0);
      c.shadowColor = '#ffe9a8'; c.shadowBlur = 26; c.drawImage(m.canvas, 0, 0); c.restore();
      [[30, 40, 6], [128, 52, 8], [122, 128, 5], [34, 146, 7], [104, 26, 4]].forEach(s => glow(c, '#bcd2ff', 4, () => spark(c, ...s, '#fff')));
      cloud(c, 34, 214, 104, ['#8fa3e4', '#5e74c0', '#3c5099']); cloud(c, 128, 228, 112, ['#a5b6ef', '#6d83cd', '#4358a6']); cloud(c, 52, 256, 160, ['#c3cff8', '#8a9de0', '#5468b6']); cloud(c, 140, 258, 90, ['#d5defc', '#9badea', '#6177c4']);
      frame(c, '#a9bdf5'); return c;
    },
    wave() {
      const c = layer(); sky(c, [0, '#071a33'], [0.55, '#0f4468'], [1, '#1b7a94']); stars(c, 60, 6, 110); halo(c, 118, 48, 56, '255,240,200', 0.5); disc(c, 118, 48, 17, '#fff3cf'); disc(c, 112, 44, 3, 'rgba(214,190,130,.5)'); disc(c, 123, 54, 4, 'rgba(214,190,130,.45)');
      hill(c, 176, 5, 20, 0.6, '#0c3f62');
      const g = c.createLinearGradient(40, 80, 90, 230); g.addColorStop(0, '#58d3dc'); g.addColorStop(0.45, '#1f8fb4'); g.addColorStop(1, '#0a3f6e');
      const body = 'M0 256L0 150C14 104 52 76 92 82C124 87 141 112 136 138C133 154 116 160 106 151C113 147 116 137 110 128C100 113 76 116 68 138C60 162 78 190 112 196C132 199 148 194 160 188L160 256Z';
      path(c, body, g); c.save(); c.clip(new Path2D(body));
      [['M-6 176C8 122 48 90 90 94C112 97 126 112 126 130', '#8be9e6', 2.6], ['M-6 200C8 144 44 104 82 105C96 105 106 109 113 117', '#3fb7cb', 2.2], ['M-6 224C12 176 34 130 64 122', '#69d6da', 1.8],
        ['M4 256C14 214 34 166 58 146', '#2f9fbe', 2.4], ['M26 256C32 226 42 194 58 172', '#5accd6', 1.6], ['M52 256C54 236 58 216 68 200', '#2f9fbe', 2.2], ['M84 256C84 240 86 226 92 214', '#5accd6', 1.6], ['M116 256C114 240 116 228 122 218', '#2f9fbe', 2]]
        .forEach(([d, col, w]) => path(c, d, null, col, w)); c.restore();
      // Foam along the lip, with drops flying off.
      const lip = [[42, 95, 5], [51, 90, 6], [61, 85, 6.5], [72, 82, 7], [83, 80, 7], [94, 81, 7.5], [105, 84, 7.5], [115, 89, 8], [124, 96, 8], [131, 105, 8], [136, 116, 7.5], [138, 127, 7], [137, 138, 6.5], [132, 147, 6], [125, 153, 5.5], [117, 156, 4.5], [109, 155, 3.5]];
      lip.forEach(([x, y, r]) => disc(c, x, y + 1.6, r, '#9adfe6')); lip.forEach(([x, y, r]) => { disc(c, x, y, r * 0.88, '#ffffff'); });
      for (let i = 0; i < 46; i++) { const [x, y, r] = lip[Math.floor(rnd() * lip.length)]; disc(c, x + range(-4, 13), y + range(-15, 6), range(0.6, 2), '#f4ffff'); }
      hill(c, 224, 4, 13, 1.2, '#0d4a78'); hill(c, 238, 4, 11, 3, '#0a3863');
      c.strokeStyle = 'rgba(190,244,245,.75)'; c.lineWidth = 1.2;
      for (const [y, l, o] of [[224, 13, 1.2], [238, 11, 3]]) { c.beginPath(); for (let x = 0; x <= W; x++) { const yy = y + 4 * (Math.sin(x / l + o) + 0.45 * Math.sin(x / l * 2.3 + o * 2)); x ? c.lineTo(x, yy) : c.moveTo(x, yy); } c.stroke(); }
      frame(c, '#7fe0e4'); return c;
    },
    sakura() {
      const c = layer(); sky(c, [0, '#2c1440'], [0.55, '#8d3f74'], [1, '#f08fa8']); halo(c, 66, 92, 88, '255,220,225', 0.55); disc(c, 66, 92, 42, '#ffe3dc'); halo(c, 80, 106, 40, '245,160,170', 0.4);
      hill(c, 226, 6, 22, 2, '#6b2f62'); hill(c, 240, 5, 17, 4.4, '#4a1f4c');
      const b = '#2a1220'; c.strokeStyle = b;
      [['M164 40C138 58 122 60 106 78C92 94 78 98 58 100', 6], ['M120 62C112 50 100 42 88 40', 3], ['M106 78C104 98 96 112 84 124', 3.2], ['M58 100C48 100 40 106 32 114', 2], ['M88 40C80 38 74 34 68 28', 1.8], ['M84 124C80 130 78 136 78 144', 1.8], ['M138 57C140 72 136 84 130 94', 2.4]].forEach(([d, w]) => path(c, d, null, b, w));
      [[68, 28, 9], [88, 41, 11], [106, 50, 8], [122, 60, 12], [84, 92, 9], [62, 99, 12], [30, 117, 7], [97, 108, 9], [83, 126, 11], [78, 145, 7], [142, 48, 10], [148, 62, 8], [116, 74, 7], [133, 95, 7]].forEach(([x, y, r]) => blossom(c, x, y, r, rnd() * 6));
      frame(c, '#ffc9d8'); return c;
    },
    ember() { const c = layer(); sky(c, [0, '#0d0608'], [0.45, '#1f0a0a'], [1, '#6a1a08']); halo(c, 80, 262, 150, '255,110,30', 0.75); frame(c, '#c4521c'); return c; },
    'ember-over'() {
      const c = layer();
      flames(c, 6, 260, 100, 142, 17, [[0, 'rgba(190,30,10,0)'], [0.22, '#b3240c'], [1, '#e0480f']], '#d63a0c');
      flames(c, 7, 260, 70, 108, 14, [[0, '#e8500f'], [0.5, '#ff8a1c'], [1, '#ffab2b']], '#ff7a18');
      flames(c, 6, 260, 40, 72, 12, [[0, '#ffb12e'], [0.6, '#ffdc5a'], [1, '#ffe98a']], '#ffc23d');
      flames(c, 5, 260, 18, 42, 10, [[0, '#ffe97a'], [0.5, '#fff8cf'], [1, '#ffffff']], '#fff0a0'); return c;
    },
    pines() {
      const c = layer(); sky(c, [0, '#17353a'], [0.35, '#4c7f78'], [0.62, '#d9d6a0'], [1, '#f4e3ae']); halo(c, 80, 104, 100, '255,244,196', 0.9); disc(c, 80, 104, 21, '#fffbe2');
      const mist = (y, a) => { const g = c.createLinearGradient(0, y - 34, 0, y + 14); g.addColorStop(0, 'rgba(232,232,190,0)'); g.addColorStop(1, `rgba(232,232,190,${a})`); c.fillStyle = g; c.fillRect(0, y - 34, W, 48); };
      hill(c, 146, 9, 26, 1, '#8fb09a'); mist(170, 0.6);
      for (let x = -4; x < 168; x += 9) pine(c, x + range(-3, 3), 184 + range(-3, 3), range(26, 44), '#5f8f81'); hill(c, 180, 2, 20, 1, '#5f8f81'); mist(200, 0.55);
      for (let x = -4; x < 168; x += 13) pine(c, x + range(-4, 4), 214 + range(-3, 3), range(44, 72), '#2f6259'); hill(c, 204, 2, 20, 3, '#2f6259'); mist(230, 0.35);
      [[-2, 150], [20, 108], [142, 126], [164, 168], [120, 74], [42, 66], [80, 44]].forEach(([x, h]) => pine(c, x, 250, h, '#0f2d2d')); hill(c, 240, 3, 24, 2, '#0f2d2d');
      c.strokeStyle = '#1d4444'; c.lineWidth = 1.3; [[62, 62, 5], [74, 54, 4], [92, 66, 4.5]].forEach(([x, y, r]) => { c.beginPath(); c.moveTo(x - r, y - r * 0.5); c.quadraticCurveTo(x - r * 0.4, y - r * 0.7, x, y); c.quadraticCurveTo(x + r * 0.4, y - r * 0.7, x + r, y - r * 0.5); c.stroke(); });
      frame(c, '#cfe0b8'); return c;
    },
    rose() {
      const c = layer(); c.fillStyle = '#050506'; c.fillRect(0, 0, W, H); halo(c, 80, 100, 84, '225,30,60', 0.42);
      const stem = '#1f6b43', leaf = (x, y, a, l) => {
        c.save(); c.translate(x, y); c.rotate(a); const g = c.createLinearGradient(0, -l * 0.3, 0, l * 0.3); g.addColorStop(0, '#46b277'); g.addColorStop(1, '#0f4a30'); c.fillStyle = g;
        c.beginPath(); c.moveTo(0, 0); c.bezierCurveTo(l * 0.3, -l * 0.42, l * 0.75, -l * 0.3, l, 0); c.bezierCurveTo(l * 0.7, l * 0.32, l * 0.3, l * 0.34, 0, 0); c.fill(); c.strokeStyle = '#8fe0b0'; c.lineWidth = 0.7; c.beginPath(); c.moveTo(0, 0); c.lineTo(l * 0.92, 0);
        for (let k = 0.25; k < 0.85; k += 0.18) { c.moveTo(l * k, 0); c.lineTo(l * (k + 0.12), -l * 0.15); c.moveTo(l * k, 0); c.lineTo(l * (k + 0.12), l * 0.14); } c.stroke(); c.restore();
      };
      path(c, 'M80 128C84 156 74 178 80 214', null, stem, 4); path(c, 'M79 128C83 156 73 178 79 214', null, '#4fbd82', 1);
      leaf(80, 160, -0.55, 34); leaf(77, 178, 3.6, 32); [[81, 146, 5, -3], [77, 170, -5, -3], [79, 194, 5, -3]].forEach(([x, y, dx, dy]) => path(c, `M${x} ${y - 2}L${x + dx} ${y + dy}L${x} ${y + 2}Z`, stem));
      path(c, 'M62 122C66 134 74 137 80 137C86 137 94 134 98 122L104 134L90 134L80 146L70 134L56 134Z', '#2f8a58');
      // Outer petals first, then ever smaller ones that wrap around the heart of the flower.
      const p = (d, hi, lo, x, y, r) => { const g = c.createRadialGradient(x, y, 1, x, y, r); g.addColorStop(0, lo); g.addColorStop(1, hi); c.save(); c.shadowColor = 'rgba(30,0,8,.85)'; c.shadowBlur = 9; path(c, d, g); c.restore(); path(c, d, null, 'rgba(255,150,165,.55)', 0.7); };
      p('M80 132C46 134 34 110 40 86C46 74 58 76 66 84Z', '#e02a4c', '#6d0a20', 76, 112, 44); p('M80 132C114 134 126 110 120 86C114 74 102 76 94 84Z', '#d62445', '#6d0a20', 84, 112, 44);
      p('M54 92C44 74 58 56 74 58C86 58 88 70 84 82Z', '#f0486a', '#8a0f2b', 72, 88, 34); p('M106 92C118 74 104 54 86 58C74 60 72 72 78 82Z', '#e43c5e', '#7d0c26', 88, 88, 34);
      p('M50 88C54 116 68 130 82 130C70 118 66 104 70 90C64 82 54 80 50 88Z', '#ff6480', '#a11433', 74, 114, 38); p('M110 88C106 116 94 130 78 130C92 118 96 104 90 90C96 82 106 80 110 88Z', '#f65472', '#93102d', 86, 114, 38);
      p('M62 84C62 104 72 116 82 116C92 114 100 102 98 84C90 92 72 94 62 84Z', '#ff7d95', '#b01a3a', 80, 88, 32); p('M64 80C66 66 92 62 97 80C92 92 70 94 64 80Z', '#d92f50', '#5d081b', 80, 82, 18);
      path(c, 'M70 80C72 72 88 70 91 79C89 86 76 87 74 81C76 76 84 76 86 80C84 83 80 83 79 81', null, '#ff93a7', 1.5);
      [[30, 60, 3], [132, 74, 4], [126, 160, 3], [26, 148, 3.5]].forEach(s => spark(c, ...s, 'rgba(255,170,185,.8)')); return c;
    },
    'neon_heart'() {
      const c = layer(); c.fillStyle = '#060509'; c.fillRect(0, 0, W, H); halo(c, 80, 118, 100, '255,30,110', 0.34);
      const d = 'M80 166C52 144 34 126 34 104C34 88 46 77 59 77C69 77 76 83 80 91C84 83 91 77 101 77C114 77 126 88 126 104C126 126 108 144 80 166Z', e = 'M80 151C60 135 46 121 46 105C46 96 52 89 60 89C70 89 76 97 80 107C84 97 90 89 100 89C108 89 114 96 114 105C114 121 100 135 80 151Z';
      glow(c, '#ff1f6b', 14, () => { path(c, d, null, '#ff2f78', 4.5); path(c, d, null, '#ff2f78', 4.5); }); path(c, d, null, '#ffe3ee', 1.8);
      glow(c, '#8a3bff', 9, () => path(c, e, null, '#a45cff', 2.6)); path(c, e, null, '#eadbff', 1); return c;
    },
    'black_cat'() {
      const c = layer(); sky(c, [0, '#ffd3df'], [1, '#ff9dba']); c.fillStyle = 'rgba(255,255,255,.34)';
      for (let y = 0; y < 11; y++) for (let x = 0; x < 7; x++) { const X = x * 26 + (y % 2 ? 13 : 0), Y = y * 24 + 10; c.beginPath(); c.moveTo(X, Y + 4); c.bezierCurveTo(X - 9, Y - 3, X - 3, Y - 8, X, Y - 3); c.bezierCurveTo(X + 3, Y - 8, X + 9, Y - 3, X, Y + 4); c.fill(); }
      const k = '#17141d'; path(c, 'M128 262C160 236 158 196 138 186C130 182 124 190 131 195C143 203 140 226 118 244Z', k);
      path(c, 'M20 262C16 214 40 186 80 186C120 186 144 214 140 262Z', k); path(c, 'M22 156C16 126 20 100 27 84C40 90 50 98 56 106C70 101 90 101 104 106C110 98 120 90 133 84C140 100 144 126 138 156C134 188 110 202 80 202C50 202 26 188 22 156Z', k);
      path(c, 'M30 95C27 107 27 116 29 124C35 117 41 112 47 109C42 104 36 99 30 95Z', '#ff8fb0'); path(c, 'M130 95C133 107 133 116 131 124C125 117 119 112 113 109C118 104 124 99 130 95Z', '#ff8fb0');
      halo(c, 80, 112, 44, '110,100,140', 0.35);
      for (const x of [52, 108]) { disc(c, x, 150, 15, '#ffd84a'); const g = c.createRadialGradient(x, 156, 2, x, 150, 15); g.addColorStop(0, '#ffef9a'); g.addColorStop(1, '#f2a91f'); disc(c, x, 150, 14.2, g); c.fillStyle = '#0c0a10'; c.beginPath(); c.ellipse(x, 150, 8.6, 11.4, 0, 0, TAU); c.fill(); disc(c, x + 3.4, 144.5, 3.8, '#fff'); disc(c, x - 3.4, 155.5, 1.9, '#fff'); }
      path(c, 'M76 168Q80 166 84 168Q83 172 80 173Q77 172 76 168Z', '#ff8fb0'); path(c, 'M80 173C80 179 72 181 69 176M80 173C80 179 88 181 91 176', null, '#ff8fb0', 1.5);
      path(c, 'M34 168L8 163M34 174L9 177M126 168L152 163M126 174L151 177', null, '#4a4356', 1.2); disc(c, 38, 171, 5.5, 'rgba(255,120,160,.4)'); disc(c, 122, 171, 5.5, 'rgba(255,120,160,.4)');
      for (const x of [56, 104]) { path(c, `M${x - 16} 262C${x - 18} 238 ${x - 10} 232 ${x} 232C${x + 10} 232 ${x + 18} 238 ${x + 16} 262Z`, '#221e2b'); disc(c, x, 250, 5, '#ff8fb0'); [[-8, 242], [0, 239], [8, 242]].forEach(([dx, y]) => disc(c, x + dx, y, 2.5, '#ff8fb0')); }
      glow(c, 'rgba(230,40,90,.5)', 3, () => path(c, 'M80 62C62 48 56 40 56 31C56 24 61 20 67 20C73 20 78 24 80 30C82 24 87 20 93 20C99 20 104 24 104 31C104 40 98 48 80 62Z', '#ff3f74')); path(c, 'M63 32C63 28 65 26 68 26', null, '#ffc3d4', 2.2); return c;
    },
    skyline() {
      const c = layer(); sky(c, [0, '#1c1b4b'], [0.35, '#5d3a86'], [0.6, '#e0688a'], [0.78, '#ffb27a'], [1, '#ffd9a0']); stars(c, 46, 6, 80); halo(c, 48, 176, 80, '255,225,160', 0.8); disc(c, 48, 170, 18, '#fff0c4');
      cloud(c, 124, 118, 80, ['#ff9fb0', '#c9648f', '#8d4a89']); cloud(c, 40, 92, 60, ['#d77fa6', '#93508f', '#6b417f']);
      const block = (x, y, w, col, lit) => { c.fillStyle = col; c.fillRect(x, y, w, H - y); if (lit) for (let yy = y + 6; yy < 248; yy += 7) for (let xx = x + 3; xx < x + w - 4; xx += 5) if (rnd() > 0.52) { c.fillStyle = rnd() > 0.3 ? '#ffdf8f' : '#ffb35c'; c.fillRect(xx, yy, 2.2, 3.2); } };
      [[-2, 190, 20], [16, 178, 16], [30, 200, 22], [54, 184, 14], [70, 194, 20], [92, 172, 16], [110, 188, 22], [134, 176, 28]].forEach(([x, y, w]) => block(x, y, w, '#8a4c86')); [[-2, 214, 24], [24, 204, 18], [44, 222, 26], [72, 208, 20], [94, 218, 24], [120, 206, 18], [140, 216, 22]].forEach(([x, y, w]) => block(x, y, w, '#33234f', true));
      const pole = (x, top, s) => { c.fillStyle = '#130f24'; c.fillRect(x - 2.4 * s, top, 4.8 * s, H); for (const [y, l] of [[12, 27], [27, 21]]) { c.fillRect(x - l * s, top + y * s, 2 * l * s, 3.2 * s); for (const k of [-0.9, -0.45, 0.45, 0.9]) c.fillRect(x + k * l * s - 1.1 * s, top + (y - 5) * s, 2.2 * s, 5 * s); } c.fillRect(x + 3 * s, top + 40 * s, 8 * s, 14 * s); };
      c.strokeStyle = '#130f24'; for (const [k, y] of [[-0.9, 7], [-0.45, 7], [0.45, 7], [0.9, 7]]) { c.lineWidth = 0.9; c.beginPath(); c.moveTo(118 + k * 27, 54 + y); c.quadraticCurveTo(70 + k * 12, 158, 22 + k * 11, 150 + y * 0.4); c.quadraticCurveTo(8, 166, -4, 158 + k * 2); c.stroke(); c.beginPath(); c.moveTo(118 + k * 27, 54 + y); c.quadraticCurveTo(150, 74 + k * 4, 170, 50 + k * 6); c.stroke(); }
      pole(118, 54, 1); pole(22, 150, 0.42); [[84, 124], [90, 126]].forEach(([x, y]) => { disc(c, x, y, 2.4, '#130f24'); disc(c, x + 1.6, y - 2.2, 1.5, '#130f24'); path(c, `M${x - 1} ${y}L${x - 6} ${y + 2.5}L${x} ${y + 2}Z`, '#130f24'); }); return c;
    },
    butterfly() {
      const c = layer(); c.fillStyle = '#04060c'; c.fillRect(0, 0, W, H); halo(c, 80, 118, 104, '30,120,255', 0.5);
      const up = 'M0 0C10 -34 36 -62 62 -58C74 -54 70 -24 52 -8C36 6 14 8 0 6Z', low = 'M0 4C18 6 42 12 46 32C48 46 38 60 28 56C14 50 6 26 0 12Z';
      c.save(); c.translate(80, 122); c.rotate(0.14); c.scale(0.9, 0.9);
      for (const s of [1, -1]) { c.save(); c.scale(s, 1);
        for (const [d, x, y, r] of [[low, 6, 10, 56], [up, 4, 0, 84]]) {
          const g = c.createRadialGradient(x, y, 2, x, y, r); g.addColorStop(0, '#e8fbff'); g.addColorStop(0.28, '#5fd0ff'); g.addColorStop(0.66, '#1c6dff'); g.addColorStop(1, '#0a1f7a');
          glow(c, '#2f8bff', 11, () => path(c, d, g)); path(c, d, null, '#050a1c', 3.2); path(c, d, null, '#7fd4ff', 0.9);
        }
        ['M2 -2C18 -16 36 -34 58 -52', 'M2 -1C20 -10 42 -22 66 -38', 'M2 1C22 -2 40 -8 58 -18', 'M2 -4C12 -22 24 -40 42 -54', 'M2 8C16 14 32 22 44 34', 'M2 10C12 24 22 38 32 54'].forEach(d => path(c, d, null, 'rgba(5,16,60,.8)', 1));
        [[60, -50, 1.8], [65, -42, 1.5], [65, -32, 1.4], [50, -55, 1.5], [42, 33, 1.7], [40, 43, 1.5], [33, 50, 1.3]].forEach(([x, y, r]) => disc(c, x, y, r, '#f2fdff')); c.restore(); }
      path(c, 'M0 -9C3 -6 3 18 0 30C-3 18 -3 -6 0 -9Z', '#081027', '#a8e4ff', 0.7); path(c, 'M-1 -9C-4 -20 -10 -26 -15 -28M1 -9C4 -20 10 -26 15 -28', null, '#a8e4ff', 1); disc(c, -15, -28, 1.4, '#e8fbff'); disc(c, 15, -28, 1.4, '#e8fbff'); c.restore();
      for (let i = 0; i < 44; i++) { const a = rnd() * TAU, r = range(40, 98); disc(c, 80 + Math.cos(a) * r * 0.8, 122 + Math.sin(a) * r * 1.15, range(0.4, 1.4), `rgba(150,215,255,${range(0.25, 0.9)})`); } return c;
    },
    glitter() {
      const c = layer(); c.fillStyle = '#08080b'; c.fillRect(0, 0, W, H);
      for (let i = 0; i < 5200; i++) { const v = Math.pow(rnd(), 5); const t = 45 + v * 210; const w = range(0.5, 1.25); c.fillStyle = `rgb(${t},${t},${Math.min(255, t * 1.06 + 4)})`; c.save(); c.translate(rnd() * W, rnd() * H); c.rotate(rnd() * 3); c.fillRect(-w / 2, -w / 2, w, w * range(0.6, 1)); c.restore(); }
      for (let i = 0; i < 34; i++) spark(c, rnd() * W, rnd() * H, range(1.8, 4), 'rgba(255,255,255,.9)'); return c;
    },
    clouds() { const c = layer(); sky(c, [0, '#3f8fe8'], [0.6, '#86c5fb'], [1, '#d3ecff']); halo(c, 122, 40, 60, '255,255,240', 0.7); return c; },
    'clouds-over'() {
      // Wraps around: what leaves on one side comes back on the other.
      const c = layer(); const t = ['#ffffff', '#f2f8ff', '#b9d8f7'];
      for (const [x, y, w] of [[46, 78, 78], [130, 128, 92], [30, 178, 96], [118, 226, 100], [40, 262, 90]]) { const s = seed; for (const o of [-160, 0, 160]) { seed = s; cloud(c, x + o, y, w, t); } } return c;
    },
    ghost() { const c = layer(); sky(c, [0, '#17122b'], [1, '#3b2a68']); stars(c, 70, 6, 236, '214,200,255'); halo(c, 80, 124, 92, '178,150,255', 0.5); [[30, 48, 6], [130, 70, 5], [126, 206, 6], [28, 196, 5]].forEach(s => spark(c, ...s, '#e9deff')); return c; },
    'ghost-over'() {
      const c = layer(); const d = 'M34 176L34 118C34 84 54 64 80 64C106 64 126 84 126 118L126 176C126 190 116 192 110 182C106 176 100 176 96 184C92 194 84 194 80 184C76 176 70 176 65 184C61 194 53 192 49 183C45 176 34 190 34 176Z';
      const g = c.createLinearGradient(40, 64, 120, 190); g.addColorStop(0, '#ffffff'); g.addColorStop(0.6, '#efeaff'); g.addColorStop(1, '#bcaeec'); glow(c, '#b79cff', 10, () => path(c, d, g));
      path(c, 'M36 128C24 126 18 134 20 142C22 148 30 146 36 142Z', '#f4f0ff'); path(c, 'M124 128C136 126 142 118 140 110C138 104 128 108 124 114Z', '#e3dbfb');
      for (const x of [62, 98]) { c.fillStyle = '#231a3e'; c.beginPath(); c.ellipse(x, 114, 7, 9.4, 0, 0, TAU); c.fill(); disc(c, x + 2.4, 110, 2.7, '#fff'); disc(c, x - 2, 118, 1.4, '#fff'); disc(c, x + (x < 80 ? -9 : 9), 128, 5, 'rgba(255,130,175,.55)'); }
      path(c, 'M73 124Q80 135 87 124Q80 127 73 124Z', '#231a3e'); path(c, 'M50 92C54 82 62 76 70 74', null, 'rgba(255,255,255,.95)', 3); return c;
    },
    eclipse() {
      const c = layer(); c.fillStyle = '#030305'; c.fillRect(0, 0, W, H); stars(c, 60, 6, 250); halo(c, 80, 112, 108, '255,255,255', 0.5);
      c.save(); c.translate(80, 112); for (let i = 0; i < 150; i++) { const a = rnd() * TAU, l = range(50, 60 + 24 * Math.pow(Math.abs(Math.cos(a * 1.5 + 0.4)), 3)); c.strokeStyle = `rgba(255,255,255,${range(0.03, 0.16)})`; c.lineWidth = range(0.6, 2.2); c.beginPath(); c.moveTo(Math.cos(a) * 38, Math.sin(a) * 38); c.lineTo(Math.cos(a + 0.04) * l, Math.sin(a + 0.04) * l); c.stroke(); } c.restore();
      glow(c, '#fff', 14, () => { disc(c, 80, 112, 41, '#fff'); disc(c, 80, 112, 41, '#fff'); }); disc(c, 80, 112, 39.4, '#030305'); glow(c, '#fff', 12, () => { disc(c, 107, 83, 4.4, '#fff'); disc(c, 107, 83, 4.4, '#fff'); }); spark(c, 107, 83, 19, '#fff'); return c;
    }
  };
  const out = {};
  for (const n of names || Object.keys(art)) {
    seed = 1; for (const ch of n) seed = seed * 31 % 2147483647 + ch.charCodeAt(0);
    const e = document.createElement('canvas'); e.width = W; e.height = H; const c = e.getContext('2d');
    c.imageSmoothingQuality = 'high'; c.drawImage(art[n]().canvas, 0, 0, W, H);
    const d = c.getImageData(0, 0, W, H).data; const plain = [];
    for (let k = 0; k < 4; k++) for (let i = 0, last = 0; i < W * H; i++) { const v = d[i * 4 + 3] || k === 3 ? d[i * 4 + k] : 0; plain.push(v - last & 255); last = v; }
    out[n] = [e.toDataURL('image/png'), plain];
  }
  return out;
}

(async () => {
  const folder = process.argv[2]; const browser = await chromium.launch(); const page = await browser.newPage();
  const all = await page.evaluate(pictures, null); fs.mkdirSync(folder, { recursive: true });
  const game = process.argv[3]; if (game) fs.mkdirSync(game, { recursive: true });
  for (const [name, [url, plain]] of Object.entries(all)) {
    fs.writeFileSync(`${folder}/${name}.png`, Buffer.from(url.split(',')[1], 'base64'));
    if (game) fs.writeFileSync(`${game}/${name}.gz`, zlib.gzipSync(Buffer.from(plain), { level: 9 }));
  }
  await browser.close();
})();
