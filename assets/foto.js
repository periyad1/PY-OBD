/* Foto mobil sendiri: memilih dari album atau kamera, mengatur letaknya, dan menaruh tiga titik kondisi. */
'use strict';
var FL = 1116, FT = 492; // ukuran hasil; perbandingannya sama dengan bingkai 372 x 164 di Beranda
var TITIK_AWAL = { Tangki: [0.1, 0.35], Aki: [0.68, 0.3], Mesin: [0.83, 0.36] };
function fotoAda() { return S.foto && S.foto.v; }

/* Gambar di Beranda. Label kiri, tengah, kanan mengikuti urutan titiknya, jadi mobil boleh menghadap ke mana saja. */
function mobilSendiri() {
  var T = S.foto.titik, urut = Object.keys(T).sort(function (a, b) { return T[a][0] - T[b][0]; }), h = '', garis = '';
  function px(n) { return [14 + 372 * T[n][0], 50 + 164 * T[n][1]]; }
  var tengah = Math.max(140, Math.min(262, px(urut[1])[0])), x = [14, tengah, 386], ujung = [34, tengah, 366], rata = ['', 'tg', 'kn'];
  urut.forEach(function (n, i) {
    var p = px(n); garis += 'M' + p[0].toFixed(1) + ' ' + (p[1] - 11).toFixed(1) + 'L' + ujung[i].toFixed(1) + ' 43';
    h += '<g id="b' + n + '"><circle class="pijar" cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="26"/><circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="10" class="cincin"/><circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="5.500" class="inti"/></g>' +
      '<text x="' + x[i].toFixed(1) + '" y="14" class="nm ' + rata[i] + '"' + (n === 'Tangki' ? ' id="nTangki"' : '') + '>' + (n === 'Aki' ? t('Aki', 'Battery') : n === 'Mesin' ? t('Mesin', 'Engine') : '') + '</text><text x="' + x[i].toFixed(1) + '" y="37" id="t' + n + '" class="ni ' + rata[i] + '"></text>';
  });
  var u = 'foto/mobil?v=' + S.foto.v;
  return '<svg id="mobil" class="foto sendiri" viewBox="0 0 400 222" xmlns:xlink="http://www.w3.org/1999/xlink" role="img" aria-label="' + t('Gambar keadaan mobil', 'Car status picture') + '"><defs><clipPath id="sudut"><rect x="14" y="50" width="372" height="164" rx="' + (S.foto.tembus ? 0 : 12) + '"/></clipPath></defs>' +
    '<image href="' + u + '" xlink:href="' + u + '" x="14" y="50" width="372" height="164" preserveAspectRatio="none" clip-path="url(#sudut)"/><path class="tunjuk" d="' + garis + '"/>' + h + '</svg>';
}

function pilihSumberFoto() {
  var d = lembar('<h2>' + t('Foto mobil sendiri', 'Your own car photo') + '</h2><p class="redup kecil">' + t('Foto dari samping paling pas. Supaya mobilnya tampil tanpa latar, potong dulu di Galeri Samsung: tekan lama mobilnya, lalu simpan sebagai gambar.', 'A side view fits best. To show the car without its background, cut it out in Samsung Gallery first: touch and hold the car, then save it as an image.') + '</p><div class="deret rata" style="margin-top:14px"><button class="tb" id="fa">' + t('Dari album', 'From album') + '</button><button class="tb" id="fk">' + t('Kamera', 'Camera') + '</button></div><p class="redup kecil" style="margin-top:12px">' + t('Foto hanya disimpan di perangkat ini.', 'The photo stays on this device.') + '</p>');
  $('#fa', d).onclick = function () { tutupLembar(); HP.pilihFoto('album'); }; $('#fk', d).onclick = function () { tutupLembar(); HP.pilihFoto('kamera'); };
}

/* ---------- Penyunting ---------- */
var sunting = null;
function bukaPenyunting(baru) { sunting = { src: baru ? 'foto/mentah' : 'foto/mobil', baru: baru, titik: JSON.parse(JSON.stringify(!baru && fotoAda() ? S.foto.titik : TITIK_AWAL)), putar: 0 }; ke('lain', 'foto'); }
function layarFoto() {
  if (!sunting) { ke('lain', 'setelan'); return; }
  kepala(t('Atur foto mobil', 'Adjust car photo'), function () { ke('lain', 'setelan'); });
  gulir('<p class="redup kecil" style="margin-bottom:10px">' + t('Geser foto sampai mobilnya pas, lalu tarik tiap titik ke tempatnya.', 'Drag the photo until the car fits, then drag each dot to its place.') + '</p><div id="bingkai"><canvas width="' + FL + '" height="' + FT + '"></canvas>' + ['Tangki', 'Aki', 'Mesin'].map(function (n) { return '<button class="titikAtur" data-t="' + n + '"><i></i><span>' + ({ Tangki: t('Tangki', 'Tank'), Aki: t('Aki', 'Battery'), Mesin: t('Mesin', 'Engine') })[n] + '</span></button>'; }).join('') + '</div><label class="medan" style="margin-top:14px"><span>' + t('Ukuran', 'Size') + '</span><input type="range" id="zm" min="0" max="100" value="0"></label><div class="deret rata"><button class="tb dua" id="pr">' + t('Putar 90°', 'Rotate 90°') + '</button><button class="tb dua" id="gt">' + t('Foto lain', 'Another photo') + '</button></div><button class="tb penuh" style="margin-top:10px" id="sf" disabled>' + t('Simpan', 'Save') + '</button>');
  var Q = sunting, B = $('#bingkai'), cv = $('canvas', B), g = cv.getContext('2d'), im = new Image(), dasar = 1, zum = 1, x = 0, y = 0;
  function ukuran() { var miring = Q.putar % 2; return [miring ? im.height : im.width, miring ? im.width : im.height]; }
  function gambarF() {
    var u = ukuran(), s = dasar * zum, w = u[0] * s, h = u[1] * s;
    // Foto berlatar harus menutup bingkai; potongan transparan boleh digeser bebas asal tidak hilang.
    if (Q.tembus) { x = Math.max(60 - w, Math.min(FL - 60, x)); y = Math.max(40 - h, Math.min(FT - 40, y)); } else { x = Math.min(0, Math.max(FL - w, x)); y = Math.min(0, Math.max(FT - h, y)); }
    g.clearRect(0, 0, FL, FT); g.save(); g.translate(x + w / 2, y + h / 2); g.rotate(Q.putar * Math.PI / 2); g.drawImage(im, -im.width * s / 2, -im.height * s / 2, im.width * s, im.height * s); g.restore();
  }
  /* Batas isi yang tidak transparan, supaya mobil yang sudah dipotong langsung pas di bingkai. */
  function isiTampak() {
    var n = 120, c = document.createElement('canvas'), u = ukuran(); c.width = n; c.height = n; var k = c.getContext('2d'); k.translate(n / 2, n / 2); k.rotate(Q.putar * Math.PI / 2);
    k.drawImage(im, -n / 2, -n / 2, n, n); var d = k.getImageData(0, 0, n, n).data, a = n, b = -1, p = n, q = -1, kosong = 0;
    for (var j = 0; j < n; j++) for (var i = 0; i < n; i++) { if (d[(j * n + i) * 4 + 3] > 24) { a = Math.min(a, i); b = Math.max(b, i); p = Math.min(p, j); q = Math.max(q, j); } else kosong++; }
    Q.tembus = kosong > n * n * 0.04 && b >= 0;
    return Q.tembus ? [a / n * u[0], p / n * u[1], (b - a + 1) / n * u[0], (q - p + 1) / n * u[1]] : null;
  }
  function pas() {
    var u = ukuran(), b = isiTampak(); zum = 1; $('#zm').value = 0;
    if (b) { dasar = Math.min(FL * 0.99 / b[2], FT * 0.97 / b[3]); x = (FL - b[2] * dasar) / 2 - b[0] * dasar; y = (FT - b[3] * dasar) / 2 - b[1] * dasar; }
    else { dasar = Math.max(FL / u[0], FT / u[1]); x = (FL - u[0] * dasar) / 2; y = (FT - u[1] * dasar) / 2; }
    gambarF();
  }
  function perbesar(z, px, py) { z = Math.max(Q.tembus ? 0.5 : 1, Math.min(4, z)); x = px - (px - x) * z / zum; y = py - (py - y) * z / zum; zum = z; gambarF(); }
  im.onload = function () { pas(); $('#sf').disabled = false; };
  im.onerror = function () { kabar(t('Foto tidak bisa dibuka', 'The photo could not be opened')); ke('lain', 'setelan'); };
  im.src = Q.src + '?v=' + Date.now();
  // Geser dan cubit
  var jari = {}, jarak = 0;
  function skala() { return FL / B.clientWidth; }
  B.onpointerdown = function (v) { if (v.target !== cv) return; jari[v.pointerId] = [v.clientX, v.clientY]; jarak = 0; if (B.setPointerCapture) B.setPointerCapture(v.pointerId); };
  B.onpointermove = function (v) {
    var l = jari[v.pointerId]; if (!l) return; var id = Object.keys(jari), s = skala();
    if (id.length === 1) { x += (v.clientX - l[0]) * s; y += (v.clientY - l[1]) * s; jari[v.pointerId] = [v.clientX, v.clientY]; gambarF(); return; }
    jari[v.pointerId] = [v.clientX, v.clientY]; var a = jari[id[0]], b = jari[id[1]], r = B.getBoundingClientRect(), n = Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2));
    if (jarak) { perbesar(zum * n / jarak, ((a[0] + b[0]) / 2 - r.left) * s, ((a[1] + b[1]) / 2 - r.top) * s); $('#zm').value = (zum - 1) / 3 * 100; } jarak = n;
  };
  B.onpointerup = B.onpointercancel = function (v) { delete jari[v.pointerId]; jarak = 0; };
  $('#zm').oninput = function () { perbesar(1 + this.value / 100 * 3, FL / 2, FT / 2); };
  $('#pr').onclick = function () { Q.putar = (Q.putar + 1) % 4; pas(); }; $('#gt').onclick = pilihSumberFoto;
  // Titik
  $$('.titikAtur', B).forEach(function (b) {
    var n = b.dataset.t, mulai = null;
    function taruh() { b.style.left = Q.titik[n][0] * 100 + '%'; b.style.top = Q.titik[n][1] * 100 + '%'; }
    taruh();
    b.onpointerdown = function (v) { mulai = [v.clientX, v.clientY, Q.titik[n][0], Q.titik[n][1]]; if (b.setPointerCapture) b.setPointerCapture(v.pointerId); v.stopPropagation(); };
    b.onpointermove = function (v) { if (!mulai) return; Q.titik[n] = [Math.max(0.03, Math.min(0.97, mulai[2] + (v.clientX - mulai[0]) / B.clientWidth)), Math.max(0.08, Math.min(0.94, mulai[3] + (v.clientY - mulai[1]) / B.clientHeight))]; taruh(); };
    b.onpointerup = b.onpointercancel = function () { mulai = null; };
  });
  $('#sf').onclick = function () {
    var d = Q.tembus ? cv.toDataURL('image/png') : cv.toDataURL('image/jpeg', 0.9);
    if (!HP.simpanFoto(d)) return kabar(t('Foto gagal disimpan', 'Could not save the photo'));
    S.foto = { v: Date.now(), tembus: !!Q.tembus, titik: Q.titik }; S.gambar = 'sendiri'; simpanSetelan(); sunting = null; ke('beranda'); kabar(t('Foto mobil disimpan', 'Car photo saved'));
  };
}
