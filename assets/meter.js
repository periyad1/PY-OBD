/* Menggambar alat ukur di canvas. Muka jam digambar sekali, yang digambar ulang hanya jarum dan angka. */
var Meter = (function () {
  var warna = {};
  function bacaWarna() {
    var g = getComputedStyle(document.body);
    ['latar', 'panel', 'muka', 'garis', 'tinta', 'redup', 'aksen', 'hijau', 'kuning', 'merah'].forEach(function (n) { warna[n] = g.getPropertyValue('--' + n).trim(); });
  }
  function huruf(px, tebal) { return (tebal || 600) + ' ' + Math.round(px) + 'px B,sans-serif'; }
  var A0 = Math.PI * 0.75, SAPU = Math.PI * 1.5;

  function langkah(rentang, kira) {
    var k = Math.pow(10, Math.floor(Math.log(rentang / kira) / Math.LN10)), c = [1, 2, 2.5, 5, 10];
    for (var i = 0; i < c.length; i++) if (rentang / (k * c[i]) <= kira) return k * c[i];
    return k * 10;
  }
  function koma(v) { var s = String(Math.round(v * 100) / 100); return S.bahasa === 'id' ? s.replace('.', ',') : s; }
  function jepit(v, a, b) { return v < a ? a : v > b ? b : v; }

  /* p: {min,maks,satuan,nama,zona:[[dari,sampai,warna]],bagi} */
  function muka(c, w, h, p) {
    var r = Math.min(w, h) / 2 - 2, x = w / 2, y = h / 2;
    c.beginPath(); c.arc(x, y, r, 0, 7); c.fillStyle = warna.muka; c.fill();
    c.lineWidth = Math.max(1.5, r * 0.022); c.strokeStyle = warna.garis; c.stroke();
    function sudut(v) { return A0 + SAPU * (v - p.min) / (p.maks - p.min); }
    (p.zona || []).forEach(function (z) {
      var a = jepit(z[0], p.min, p.maks), b = jepit(z[1], p.min, p.maks);
      if (b <= a) return;
      c.beginPath(); c.arc(x, y, r * 0.93, sudut(a), sudut(b)); c.lineWidth = r * 0.055; c.strokeStyle = warna[z[2]]; c.stroke();
    });
    var L = langkah(p.maks - p.min, r > 120 ? 11 : r > 70 ? 7 : 4), kecil = r > 70 ? 5 : 2, v, i;
    c.strokeStyle = warna.tinta; c.fillStyle = warna.tinta; c.textAlign = 'center'; c.textBaseline = 'middle';
    c.font = huruf(r * (r > 70 ? 0.135 : 0.17), 600);
    for (i = 0; (v = p.min + i * L / kecil) <= p.maks + 1e-9; i++) {
      var besar = i % kecil === 0, a = sudut(v), ca = Math.cos(a), sa = Math.sin(a);
      c.lineWidth = besar ? r * 0.022 : r * 0.01;
      c.beginPath(); c.moveTo(x + ca * r * 0.89, y + sa * r * 0.89); c.lineTo(x + ca * r * (besar ? 0.79 : 0.84), y + sa * r * (besar ? 0.79 : 0.84)); c.stroke();
      if (besar) { var t = v / (p.bagi || 1); c.fillText(koma(t), x + ca * r * 0.645, y + sa * r * 0.645); }
    }
    c.fillStyle = warna.redup;
    c.font = huruf(r * 0.125, 500);
    c.fillText(p.satuan, x, y + r * 0.64);
    if (p.bagi > 1) c.fillText('×' + p.bagi, x, y - r * 0.3);
    pas(c, p.nama, x, y + r * 0.83, r * 0.9, r * 0.12);
  }
  /* Menulis teks dan mengecilkannya (lalu memotong) supaya muat. */
  function pas(c, s, x, y, lebar, px) {
    c.font = huruf(px, 500);
    while (c.measureText(s).width > lebar && px > 11) { px -= 1; c.font = huruf(px, 500); }
    if (c.measureText(s).width > lebar) { while (s.length > 2 && c.measureText(s + '…').width > lebar) s = s.slice(0, -1); s = s.trim() + '…'; }
    c.fillText(s, x, y);
  }
  function jarum(c, w, h, p, v, teks, status) {
    var r = Math.min(w, h) / 2 - 2, x = w / 2, y = h / 2;
    c.textAlign = 'center'; c.textBaseline = 'middle';
    c.fillStyle = status ? warna[status] : warna.tinta;
    c.font = huruf(r * 0.34, 700);
    c.fillText(teks, x, y + r * 0.4);
    if (v === null) return;
    var a = A0 + SAPU * (jepit(v, p.min, p.maks) - p.min) / (p.maks - p.min);
    c.save(); c.translate(x, y); c.rotate(a);
    c.beginPath(); c.moveTo(-r * 0.16, -r * 0.03); c.lineTo(r * 0.77, -r * 0.011); c.lineTo(r * 0.77, r * 0.011); c.lineTo(-r * 0.16, r * 0.03); c.closePath();
    c.fillStyle = warna.aksen; c.fill(); c.restore();
    c.beginPath(); c.arc(x, y, r * 0.085, 0, 7); c.fillStyle = warna.tinta; c.fill();
  }
  function angka(c, w, h, p, v, teks, status) {
    var d = Math.min(w * 0.9, h * 1.5);
    c.textAlign = 'left'; c.textBaseline = 'alphabetic'; c.fillStyle = warna.redup;
    var t = jepit(h * 0.125, 13, 24);
    pas(c, p.nama, 12, 10 + t, w - 24, t);
    c.fillStyle = status ? warna[status] : warna.tinta;
    var px = Math.min(h * 0.5, d * 0.4);
    c.font = huruf(px, 700);
    while (c.measureText(teks).width > w - 24 - px * 0.5 && px > 14) { px *= 0.92; c.font = huruf(px, 700); }
    var y = h * 0.72, lb = c.measureText(teks).width;
    c.fillText(teks, 12, y);
    c.fillStyle = warna.redup; c.font = huruf(jepit(px * 0.36, 13, 30), 500); c.fillText(p.satuan, 12 + lb + px * 0.12, y);
    var by = h - 17, bw = w - 24, bh = 5;
    c.fillStyle = warna.garis; c.fillRect(12, by, bw, bh);
    if (v !== null) {
      // Batang dimulai dari nol bila rentangnya melewati nol, supaya trim dan turbo terbaca arahnya.
      var n = jepit(0, p.min, p.maks), f = function (q) { return 12 + bw * (jepit(q, p.min, p.maks) - p.min) / (p.maks - p.min); };
      c.fillStyle = status ? warna[status] : warna.aksen;
      c.fillRect(Math.min(f(n), f(v)), by, Math.max(2, Math.abs(f(v) - f(n))), bh);
    }
  }
  /* data: [[t,v],...], rentang detik */
  function grafik(c, w, h, p, data, kini, detik, teks, status, polos) {
    var atas = polos ? 10 : 46, kiri = 12, kanan = w - 44, bawah = h - 12, i;
    if (!polos) {
      c.textBaseline = 'alphabetic'; c.textAlign = 'right'; c.font = huruf(21, 700); c.fillStyle = status ? warna[status] : warna.tinta;
      var q = teks + ' ' + p.satuan; c.fillText(q, w - 12, 25); var lq = c.measureText(q).width;
      c.textAlign = 'left'; c.fillStyle = warna.redup; pas(c, p.nama, 12, 24, w - 36 - lq, 15);
    }
    var a = Infinity, b = -Infinity, ada = data.filter(function (d) { return d[0] >= kini - detik; });
    ada.forEach(function (d) { if (d[1] < a) a = d[1]; if (d[1] > b) b = d[1]; });
    if (!ada.length) { a = p.min; b = p.maks; }
    var min = (p.maks - p.min) * 0.08; if (b - a < min) { var m = (a + b) / 2; a = m - min / 2; b = m + min / 2; }
    if (a < 0 && p.min >= 0) { b -= a; a = 0; }
    var L = langkah(b - a, 3); a = Math.floor(a / L) * L; b = Math.ceil(b / L) * L;
    c.font = huruf(13, 500); c.textAlign = 'right'; c.textBaseline = 'middle'; c.lineWidth = 1;
    for (i = 0; a + i * L <= b + 1e-9; i++) {
      var g = a + i * L, y = bawah - (bawah - atas) * (g - a) / (b - a);
      c.strokeStyle = warna.garis; c.beginPath(); c.moveTo(kiri, y); c.lineTo(kanan, y); c.stroke();
      c.fillStyle = warna.redup; c.fillText(koma(g), w - 8, jepit(y, atas + 2, bawah - 2));
    }
    c.strokeStyle = warna.aksen; c.lineWidth = 2.5; c.lineJoin = 'round'; c.beginPath();
    var lalu = null;
    ada.forEach(function (d) {
      var X = kiri + (kanan - kiri) * (1 - (kini - d[0]) / detik), Y = bawah - (bawah - atas) * (d[1] - a) / (b - a);
      if (lalu === null || d[0] - lalu > Math.max(8, detik / 15)) c.moveTo(X, Y); else c.lineTo(X, Y);
      lalu = d[0];
    });
    c.stroke();
  }
  function siap(cv) {
    var s = Math.min(window.devicePixelRatio || 1, 2), w = cv.clientWidth, h = cv.clientHeight;
    if (cv.width !== Math.round(w * s) || cv.height !== Math.round(h * s)) { cv.width = Math.round(w * s); cv.height = Math.round(h * s); cv._muka = null; }
    var c = cv.getContext('2d'); c.setTransform(s, 0, 0, s, 0, 0); c.clearRect(0, 0, w, h);
    return { c: c, w: w, h: h, s: s };
  }
  function gambar(cv, jenis, p, v, teks, status, data, kini) {
    var k = siap(cv); if (!k.w || !k.h) return;
    if (jenis === 'jarum') {
      if (!cv._muka) {
        var m = document.createElement('canvas'); m.width = cv.width; m.height = cv.height;
        var mc = m.getContext('2d'); mc.setTransform(k.s, 0, 0, k.s, 0, 0); muka(mc, k.w, k.h, p); cv._muka = m;
      }
      k.c.drawImage(cv._muka, 0, 0, k.w, k.h); jarum(k.c, k.w, k.h, p, v, teks, status);
    } else if (jenis === 'grafik') grafik(k.c, k.w, k.h, p, data || [], kini, 60, teks, status);
    else angka(k.c, k.w, k.h, p, v, teks, status);
  }
  return { gambar: gambar, bacaWarna: bacaWarna, warna: warna, huruf: huruf, siap: siap, grafik: grafik, pas: pas };
})();
