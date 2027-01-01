/* Beranda: keadaan mobil sekali lihat. Warna bagian mobil mengikuti hasil pemeriksaan. */
'use strict';
var RINGKAS = baca('ringkas', null), putarRoda = 0;
var HARI = [['Min', 'Sun'], ['Sen', 'Mon'], ['Sel', 'Tue'], ['Rab', 'Wed'], ['Kam', 'Thu'], ['Jum', 'Fri'], ['Sab', 'Sat']];
function contoh() { return /^(Mobil contoh|Demo car)/.test(K.adaptor || ''); }
function isiH(q, h) { var x = typeof q === 'string' ? $(q) : q; if (x && x._h !== h) { x._h = h; x.innerHTML = h; } }
function kapan(ms) {
  var d = new Date(ms), n = new Date(), h = Math.round((new Date(n.getFullYear(), n.getMonth(), n.getDate()) - new Date(d.getFullYear(), d.getMonth(), d.getDate())) / 864e5);
  return (h === 0 ? t('hari ini', 'today') : h === 1 ? t('kemarin', 'yesterday') : d.getDate() + '/' + (d.getMonth() + 1) + '/' + d.getFullYear()) + ' ' + ('0' + d.getHours()).slice(-2) + (S.bahasa === 'id' ? '.' : ':') + ('0' + d.getMinutes()).slice(-2);
}

/* ---------- Pemeriksaan ---------- */
function periksaKode(l, mil) {
  if (!l) return { st: '', nilai: '–', ket: K.tahap === 'aktif' ? (HASIL.kode && HASIL.kode.galat ? t('Mobil tidak menjawab permintaan kode', 'The car did not answer') : t('Sedang dibaca…', 'Reading…')) : t('Dibaca saat mobil tersambung', 'Read when the car connects') };
  if (!l.length && !mil) return { st: 'hijau', nilai: '0', ket: t('Tidak ada kode tersimpan', 'No codes stored') };
  return { st: mil || l.some(function (k) { return k.parah; }) ? 'merah' : 'kuning', nilai: String(l.length), ket: l.length ? l.slice(0, 3).map(function (k) { return k.kode; }).join(', ') + (l.length > 3 ? '…' : '') : t('Lampu cek mesin menyala', 'Check engine light is on') };
}
/* kunciOn: lampu, pompa BBM, dan layar sedang memakai aki, jadi tegangannya wajar turun sedikit. */
function periksaAki(v, rpm, kunciOn) {
  var habis = kunciOn ? 11.5 : 11.8, lemah = kunciOn ? 12 : 12.4;
  if (v === null || v === undefined) return { st: '', nilai: '–', ket: t('Dibaca saat adaptor tersambung', 'Read when the adapter connects') };
  var r = { nilai: ang(v, 1) + '<i>V</i>' };
  if (rpm > 600) { r.st = v < 12.6 || v > 15.5 ? 'merah' : v < 13.2 || v > 15 ? 'kuning' : 'hijau'; r.ket = v < 12.6 ? t('Aki tidak terisi, periksa alternator', 'Not charging, check the alternator') : v < 13.2 ? t('Pengisian rendah', 'Charging is low') : v > 15 ? t('Tegangan pengisian terlalu tinggi', 'Charging voltage is too high') : t('Terisi normal oleh alternator', 'Charging normally'); }
  else if (v >= 13.2 && K.tahap !== 'putus') { r.st = 'hijau'; r.ket = t('Sedang terisi, mesin tampaknya menyala', 'Charging, the engine seems to be running'); }
  else { r.st = v < habis ? 'merah' : v < lemah ? 'kuning' : 'hijau'; r.ket = v < habis ? t('Hampir habis, mesin mungkin sulit hidup', 'Nearly flat, the engine may not start') : v < lemah ? t('Mulai lemah', 'Getting weak') : t('Cukup, mesin mati', 'Good, engine off'); }
  return r;
}
function periksaSuhu(v, mati) {
  if (v === null) return { st: '', nilai: '–', ket: t('Dibaca saat mesin menyala', 'Read while the engine runs') };
  return { nilai: ang(v) + '<i>°C</i>', st: v >= 108 ? 'merah' : v >= 100 ? 'kuning' : v >= 70 ? 'hijau' : '', ket: v >= 108 ? t('Terlalu panas! Menepi dan matikan mesin', 'Overheating! Pull over and stop the engine') : v >= 100 ? t('Lebih panas dari biasanya', 'Hotter than usual') : mati ? (v >= 50 ? t('Mesin mati, masih hangat', 'Engine off, still warm') : t('Mesin mati dan dingin', 'Engine off and cold')) : v >= 70 ? t('Suhu kerja normal', 'Normal operating temperature') : t('Mesin masih pemanasan', 'Engine is warming up') };
}
function periksa() {
  var hidup = K.tahap === 'aktif', R = hidup || contoh() ? null : RINGKAS, H = HASIL.kode, mil = hidup ? (HASIL.status || []).some(function (s) { return s.mil; }) : R && R.mil;
  var l = hidup ? (H && !H.galat ? kelompok().map(function (k) { return { kode: k.kode, parah: k.jenis.indexOf('tersimpan') >= 0 || k.jenis.indexOf('permanen') >= 0 }; }) : null) : R ? R.kode : null;
  var bat = nilai('BAT'); if (bat === null && R) bat = R.bat;
  return { kode: periksaKode(l, mil), aki: periksaAki(bat, hidup ? nilai('0C') : R ? R.rpm : 0, hidup || R && R.kunci), suhu: periksaSuhu(hidup ? nilai('05') : null, mesinMati()), tangki: hidup ? nilai('2F') : R ? R.tangki : null, lalu: R };
}
/* Kunci ON tetapi mesin belum dinyalakan: ECU menjawab dengan putaran nol. */
function mesinMati() { return K.tahap === 'aktif' && nilai('0C') === 0; }
function putusan(P) {
  if (P.suhu.st === 'merah') return ['merah', t('Mesin terlalu panas', 'Engine overheating')];
  if (P.kode.st) { var n = +P.kode.nilai; if (P.kode.st !== 'hijau') return [P.kode.st, n ? n + t(' kode perlu diperiksa', n > 1 ? ' codes need a look' : ' code needs a look') : t('Lampu cek mesin menyala', 'Check engine light is on')]; }
  if (P.aki.st === 'merah' || P.aki.st === 'kuning') return [P.aki.st, t('Aki perlu diperhatikan', 'Battery needs attention')];
  if (P.suhu.st === 'kuning') return ['kuning', t('Mesin lebih panas dari biasanya', 'Engine hotter than usual')];
  if (mesinMati() && P.kode.st === 'hijau') return ['', t('Kontak ON, mesin mati', 'Key ON, engine off')];
  return P.kode.st === 'hijau' ? ['hijau', t('Semua normal', 'All normal')] : ['', t('Memeriksa mobil…', 'Checking the car…')];
}
/* Keadaan terakhir disimpan supaya beranda tetap berisi saat mobil mati. Mobil contoh tidak ikut. */
function simpanRingkas() {
  if (K.tahap !== 'aktif' || contoh() || !HASIL.kode || HASIL.kode.galat || Date.now() - simpanRingkas.t < 10000) return;
  simpanRingkas.t = Date.now();
  RINGKAS = { waktu: Date.now(), mil: (HASIL.status || []).some(function (s) { return s.mil; }), kode: kelompok().map(function (k) { return { kode: k.kode, parah: k.jenis.indexOf('tersimpan') >= 0 || k.jenis.indexOf('permanen') >= 0 }; }), bat: nilai('BAT'), rpm: nilai('0C') || 0, kunci: mesinMati(), tangki: nilai('2F') };
  simpan('ringkas', RINGKAS);
}
simpanRingkas.t = 0;

/* Nomor rangka: diminta sekali tiap tersambung, disimpan hanya di perangkat ini. */
function vinSah(v) { return /^[A-HJ-NPR-Z0-9]{17}$/.test(v); }
function simpanVin() {
  if (K.tahap !== 'aktif') { simpanVin.minta = false; return; }
  if (!simpanVin.minta && HASIL.kode) { simpanVin.minta = true; if (!HASIL.info) HP.minta('info'); }
  var v = HASIL.info && String(HASIL.info.vin || '').split(' / ')[0].toUpperCase();
  if (contoh() || !v || !vinSah(v) || M().vin === v) return;
  M().vin = v; simpan('setelan', S); kabar(t('Nomor rangka terisi otomatis dari ECU', 'VIN filled in from the ECU'));
}

/* ---------- Gambar mobil ---------- */
/* Peugeot 307 SW milik Periyadi, sebagai foto atau gambar garis (garis.js) yang dijiplak dari foto itu. Titik dihitung dari koordinat foto asli (2576x1449). */
function mobil() {
  if (S.gambar === 'sendiri' && fotoAda()) return mobilSendiri();
  var k = 372 / 2283; function X(x) { return (14 + (x - 172) * k).toFixed(1); } function Y(y) { return (50 + (y - 292) * k).toFixed(1); }
  function gambar(n, x, y, l, g) { return '<image href="mobil/' + n + '.webp" xlink:href="mobil/' + n + '.webp" x="' + x + '" y="' + y + '" width="' + l + '" height="' + g + '" preserveAspectRatio="none"/>'; }
  function velg(n, x, y, a, b) { return '<g transform="translate(' + X(x) + ' ' + Y(y) + ') rotate(-4) scale(' + (a * k) + ' ' + (b * k) + ')"><g class="putar">' + gambar('velg-' + n, -1, -1, 2, 2) + '</g></g>'; }
  function titik(x, y) { return '<circle cx="' + X(x) + '" cy="' + Y(y) + '" r="10" class="cincin"/><circle cx="' + X(x) + '" cy="' + Y(y) + '" r="5.500" class="inti"/>'; }
  function label(id, x, rata, nama) { return '<text x="' + x + '" y="14" class="nm ' + rata + '"' + (id === 'Tangki' ? ' id="nTangki"' : '') + '>' + nama + '</text><text x="' + x + '" y="37" id="t' + id + '" class="ni ' + rata + '"></text>'; }
  var kap = [[1535, 645], [1985, 618], [2190, 685], [2330, 760], [2385, 812], [2145, 862], [1840, 782], [1445, 682]].map(function (p) { return X(p[0]) + ' ' + Y(p[1]); }).join(' ');
  return '<svg id="mobil" class="foto' + (S.gambar === 'garis' ? ' gambarGaris' : '') + '" viewBox="0 0 400 222" xmlns:xlink="http://www.w3.org/1999/xlink" role="img" aria-label="' + t('Gambar keadaan mobil', 'Car status picture') + '">' +
    (S.gambar === 'garis' ? '<g class="garis">' + GARIS + '</g>' : gambar('307sw', X(150), Y(270), (2330 * k).toFixed(1), (1060 * k).toFixed(1)) + velg('belakang', 411, 962, 84, 116) + velg('depan', 1608, 1086, 119, 137)) +
    '<path class="tunjuk" d="M' + X(385) + ' ' + (Y(640) - 12) + 'V44M' + X(1760) + ' ' + (Y(690) - 12) + 'V44M' + X(2080) + ' ' + (Y(745) - 12) + 'V44"/>' +
    '<g id="bMesin"><polygon class="ruang" points="' + kap + '"/>' + titik(2080, 745) + '</g><g id="bAki">' + titik(1760, 690) + '</g><g id="bTangki"><ellipse class="ruang" cx="' + X(385) + '" cy="' + Y(640) + '" rx="5.200" ry="6.400"/>' + titik(385, 640) + '</g>' +
    label('Tangki', 14, '', '') + label('Aki', X(1760), 'tg', t('Aki', 'Battery')) + label('Mesin', 386, 'kn', t('Mesin', 'Engine')) + '</svg>';
}
function gerakMobil(dt) {
  var v = K.tahap === 'aktif' ? nilai('0D') || 0 : 0, s = $('#mobil'); if (!s || !v || gerakMobil.diam) return;
  putarRoda = (putarRoda + v * dt * 9) % 360;
  $$('.putar', s).forEach(function (g) { g.setAttribute('transform', 'rotate(' + putarRoda.toFixed(1) + ')'); });
}
gerakMobil.diam = !!(window.matchMedia && matchMedia('(prefers-reduced-motion:reduce)').matches);

/* ---------- Layar ---------- */
function layarBeranda() {
  kepala('PY-OBD');
  function baris(id, ikon, nama) { return '<button class="baris cek" id="' + id + '">' + i(ikon) + '<div><b>' + nama + '</b><small></small></div><span class="nilai"></span></button>'; }
  $('#isi').innerHTML = '<div class="beranda"><section class="hero"><div class="hkata"><span id="hn"></span><h2 id="hj"></h2><p id="hk"></p></div>' + mobil() + '<div id="hb2"></div></section><div class="sisi"><div class="kartu">' +
    baris('cKode', 'kode', t('Kode kerusakan', 'Fault codes')) + baris('cAki', 'aki', t('Aki dan pengisian', 'Battery and charging')) + baris('cSuhu', 'suhu', t('Suhu mesin', 'Engine temperature')) + '</div>' +
    '<button class="kartu isi" id="cBbm" style="display:block;width:100%"><div id="bb"></div><div id="gr"></div></button></div></div>';
  $('#cKode').onclick = function () { ke('kode'); }; $('#cBbm').onclick = function () { ke('jalan'); };
  $('#cAki').onclick = function () { if (K.tahap === 'aktif') rincian('BAT', layarPantau); else ke('lain', 'adaptor'); };
  $('#cSuhu').onclick = function () { if (K.tahap === 'aktif' && punya('05')) rincian('05', layarPantau); else ke('lain', 'adaptor'); };
  layarPantau(); layarBeranda.h = 0; window.saatDenyut = isiBeranda; window.saatTahapLayar = function () { layarBeranda.h = 0; }; isiBeranda();
}
function layarPantau() { if (layar === 'beranda') HP.pantau('0D,0C,05,BAT,2F,LPH'); }
function warnai(id, st) { var x = $('#' + id); if (x) x.setAttribute('class', 'bagian ' + (st || 'netral')); }
function isiBeranda() {
  if (layar !== 'beranda' || !$('#mobil')) return;
  var P = periksa(), hidup = K.tahap === 'aktif', p = hidup || P.lalu ? putusan(P) : ['', ''], sibuk = /^(menyambung|menyiapkan|mencari)$/.test(K.tahap), km = nilai('KMT');
  var judul = hidup ? p[1] : K.tahap === 'putus' ? (P.lalu ? p[1] : t('Sambungkan ke mobil', 'Connect to your car')) : ketTahap()[1];
  var ket = hidup ? (contoh() ? t('Ini data contoh, bukan mobil Anda.', 'This is demo data, not your car.') : mesinMati() ? (P.kode.st === 'hijau' ? t('Tidak ada kode kerusakan. Nyalakan mesin untuk melihat pengisian aki dan konsumsi BBM.', 'No fault codes. Start the engine to see battery charging and fuel use.') : t('Kontak ON, mesin mati.', 'Key ON, engine off.')) : S.bbm === 'auto' || K.bbm ? namaBbm(jenisBbm()) + ', ' + K.protokol : K.protokol)
    : K.tahap === 'putus' ? (P.lalu ? t('Keadaan terakhir, ', 'Last seen ') + kapan(P.lalu.waktu) : t('Pasang adaptor ELM327, lalu putar kontak ke ON.', 'Plug in an ELM327 adapter and turn the ignition on.')) : sebab();
  isiH('#hn', e(M().mobil || (S.gambar === 'sendiri' ? t('Mobil Anda', 'Your car') : 'Peugeot 307 SW'))); isiH('#hj', e(judul)); $('#hj').className = hidup || K.tahap === 'putus' ? p[0] : ''; isiH('#hk', e(ket));
  // Warna bagian mobil: mesin mengikuti yang terburuk dari suhu dan kode.
  var urut = ['', 'hijau', 'kuning', 'merah'], m = urut[Math.max(urut.indexOf(P.suhu.st), urut.indexOf(P.kode.st))];
  warnai('bMesin', m); warnai('bAki', P.aki.st); var tk = P.tangki === undefined ? null : P.tangki; warnai('bTangki', tk === null ? '' : status('2F', tk) || 'hijau');
  // Bila merahnya karena kode, tulis kodenya; suhu normal dengan gambar merah akan membingungkan.
  isiH('#tMesin', P.suhu.st !== 'merah' && /kuning|merah/.test(P.kode.st) ? P.kode.nilai + t(' kode', P.kode.nilai === '1' ? ' code' : ' codes') : hidup && nilai('05') !== null ? ang(nilai('05')) + ' °C' : P.kode.st ? t('Normal', 'Normal') : '–');
  isiH('#tAki', P.aki.nilai === '–' ? '–' : P.aki.nilai.replace(/<i>/, ' ').replace('</i>', ''));
  isiH('#nTangki', tk !== null ? t('Tangki', 'Tank') : namaBbm(jenisBbm())); isiH('#tTangki', tk !== null ? ang(tk) + '%' : km ? tulis('KMT', km) + ' ' + satuan('KMT') : hidup && nilai('LPH') !== null ? tulis('LPH', nilai('LPH')) + ' L/h' : '–');
  // Bawah gambar: angka langsung saat tersambung, tombol saat belum.
  var b = $('#hb2');
  if (hidup) { if (b._m !== 1) { b._m = 1; b._h = ''; b.innerHTML = '<button class="langsung" aria-label="' + t('Buka dasbor', 'Open gauges') + '">' + ['km/h', 'rpm', 'L/h'].map(function (x) { return '<span><b></b>' + x + '</span>'; }).join('') + '</button>'; b.firstChild.onclick = function () { ke('dasbor'); }; }
    var L = $$('b', b); L[0].textContent = tulis('0D', nilai('0D')); L[1].textContent = tulis('0C', nilai('0C')); L[2].textContent = tulis('LPH', nilai('LPH')); }
  else { var q = (sibuk ? 'sibuk' : K.tahap) + (S.adaptor ? S.adaptor.nama : ''); if (b._m !== q) { b._m = q;
    b.innerHTML = '<div class="deret rata">' + (sibuk ? '<button class="tb dua" id="h3">' + t('Batalkan', 'Cancel') + '</button>' : (K.tahap === 'putus' || K.tahap === 'galat' ? '<button class="tb" id="h1">' + (S.adaptor ? t('Sambungkan', 'Connect') : t('Pilih adaptor', 'Choose adapter')) + '</button>' : K.tahap === 'tunggu' ? '<button class="tb" id="h5">' + t('Pilih protokol', 'Choose protocol') + '</button><button class="tb dua" id="h6">' + t('Bagikan catatan', 'Share log') + '</button>' : '<button class="tb" id="h4">' + t('Pilih adaptor lain', 'Choose another adapter') + '</button>') + (S.adaptor && K.tahap === 'galat' ? '<button class="tb dua" id="h4">' + t('Adaptor lain', 'Other adapter') + '</button>' : S.adaptor || K.tahap === 'tunggu' ? '' : '<button class="tb dua" id="h2">' + t('Lihat contoh', 'See a demo') + '</button>')) + '</div>';
    [['#h1', function () { if (S.adaptor) sambungkan(S.adaptor); else ke('lain', 'adaptor'); }], ['#h2', function () { demo(); }], ['#h3', function () { HP.putus(); denyut(); }], ['#h4', function () { ke('lain', 'adaptor'); }], ['#h5', pilihProtokol], ['#h6', bagikanCatatan]].forEach(function (x) { var y = $(x[0], b); if (y) y.onclick = x[1]; }); } }
  [['#cKode', P.kode], ['#cAki', P.aki], ['#cSuhu', P.suhu]].forEach(function (x) { var c = $(x[0]); isiH($('small', c), e(x[1].ket)); isiH($('.nilai', c), '<span class="' + x[1].st + '">' + x[1].nilai + '</span>'); var g = $('svg', c); g.setAttribute('class', 'i ' + x[1].st); });
  if (Date.now() - layarBeranda.h > 4000) { layarBeranda.h = Date.now(); grafikMinggu(); }
}
function grafikMinggu() {
  var d = []; try { d = JSON.parse(HP.harian()); } catch (x) { return; }
  var maks = 0, km = 0, l = 0, v = nilai('KMT'), h = +M().harga; d.forEach(function (x) { maks = Math.max(maks, x.km); km += x.km; l += x.l; });
  isiH('#bb', '<small class="redup">' + t('Konsumsi terakhir, ', 'Latest economy, ') + namaBbm(jenisBbm()).toLowerCase() + '</small><div class="nilai" style="font-size:32px;line-height:1.25">' + (v ? t('1 liter = ', '1 litre = ') + ang(v, 1) + ' km' : t('Belum ada', 'None yet')) + '</div>' + (v ? '' : '<small class="redup">' + t('Muncul setelah mobil memakai sekitar 0,1 liter.', 'Appears after the car has used about 0.1 litre.') + '</small>'));
  if (km < 0.05) { isiH('#gr', ''); isiH('#bb', v ? $('#bb').innerHTML : '<b>' + t('Konsumsi dan jarak harian', 'Economy and daily distance') + '</b><p class="redup kecil" style="margin-top:4px">' + t('Grafik 7 hari dan “1 liter = … km” terisi sendiri setelah mobil dipakai.', 'A 7-day chart and “1 litre = … km” fill in by themselves once you drive.') + '</p>'); return; }
  isiH('#gr', '<div class="minggu" role="img" aria-label="' + t('Jarak per hari, 7 hari terakhir', 'Distance per day, last 7 days') + '">' + d.map(function (x, n) { return '<div class="' + (n === d.length - 1 ? 'kini' : '') + '"><em>' + (x.km >= 0.05 ? ang(x.km, x.km < 10 ? 1 : 0) : '') + '</em><span style="height:' + (maks ? Math.max(x.km > 0 ? 3 : 0, x.km / maks * 72) : 0) + 'px"></span><small>' + t(HARI[x.hari][0], HARI[x.hari][1]) + '</small></div>'; }).join('') + '</div><small class="redup">' + (t('7 hari: ', '7 days: ') + ang(km, km < 100 ? 1 : 0) + ' km' + (l > 0.005 ? ', ' + ang(l, l < 10 ? 2 : 1) + t(' liter', ' litres') + (h > 0 ? ', Rp' + ang(l * h) : '') : '')) + '</small>');
}
