/* Layar Sensor, Kode, Perjalanan, Lainnya, dan awal mula aplikasi. */
'use strict';
function gulir(h) { $('#isi').innerHTML = '<div class="gulir"><div class="lebar">' + h + '</div></div>'; return $('#isi .lebar'); }
function belumAktif() { return '<div class="kartu isi"><p>' + t('Sambungkan ke mobil dulu untuk memakai layar ini.', 'Connect to the car first to use this screen.') + '</p><button class="tb" style="margin-top:12px" id="sb">' + t('Sambungkan', 'Connect') + '</button></div>'; }
function pasangSb() { if ($('#sb')) $('#sb').onclick = function () { ke('lain', 'adaptor'); }; }

/* ---------- Sensor ---------- */
function layarSensor() {
  kepala(t('Sensor', 'Sensors'));
  var ada = URUT.filter(function (s) { return s.ada; });
  window.saatTahapLayar = function () { layarSensor(); };
  if (K.tahap !== 'aktif') { gulir(belumAktif()); pasangSb(); return; }
  gulir('<p class="redup kecil" style="margin-bottom:10px">' + ada.length + t(' sensor tersedia. Yang dibaca hanya yang terlihat di layar, supaya angkanya cepat berganti.', ' sensors available. Only the ones on screen are read, so they update quickly.') + '</p><div class="kartu">' + ada.map(function (s) {
    return '<button class="baris" data-id="' + s.id + '"><div><span>' + e(t(s.nama, s.name)) + '</span><div class="bar"><div></div></div></div><span class="nilai">–</span></button>'; }).join('') + '</div>');
  var g = $('.gulir'), b = $$('.baris[data-id]'), lalu = '';
  function lihat() {
    var a = g.getBoundingClientRect(), l = b.filter(function (x) { var r = x.getBoundingClientRect(); return r.bottom > a.top && r.top < a.bottom; }).map(function (x) { return x.dataset.id; }).join(',');
    if (l !== lalu) { lalu = l; HP.pantau(l); }
  }
  g.onscroll = function () { clearTimeout(g.t); g.t = setTimeout(lihat, 120); }; lihat();
  b.forEach(function (x) { x.onclick = function () { rincian(x.dataset.id, function () { lalu = ''; lihat(); }); }; });
  window.saatDenyut = function () {
    b.forEach(function (x) {
      var id = x.dataset.id; if (lalu.split(',').indexOf(id) < 0) return;
      var v = nilai(id), p = parameter(id), h = '<span class="' + status(id, v) + '">' + tulis(id, v) + '</span><i>' + e(p.satuan) + '</i>', n = $('.nilai', x);
      if (n._h !== h) { n._h = h; n.innerHTML = h; var u = ubah(id, v); $('.bar div', x).style.width = u === null ? 0 : Math.max(0, Math.min(100, 100 * (u - p.min) / (p.maks - p.min))) + '%'; }
    });
  };
  saatDenyut();
}
function rincian(id, tutup) {
  var p = parameter(id), d = lembar('<h2>' + e(p.nama) + '</h2><div class="nilai" id="rn" style="font-size:52px;line-height:1.1"></div><canvas class="grafik" style="margin:10px 0"></canvas><div class="angka4" id="rs"></div>');
  var cv = $('canvas', d); HP.pantau(id);
  var tm = setInterval(function () {
    if (!document.body.contains(cv)) { clearInterval(tm); if (tutup) tutup(); else if (layar === 'dasbor') susunPapan(); return; }
    var v = nilai(id), k = Meter.siap(cv), r = (riwayat[id] || []).map(function (x) { return [x[0], ubah(id, x[1])]; }).filter(function (x) { return x[0] > kini() - 60; });
    $('#rn', d).innerHTML = '<span class="' + status(id, v) + '">' + tulis(id, v) + '</span><i>' + e(p.satuan) + '</i>';
    Meter.grafik(k.c, k.w, k.h, p, r, kini(), 60, '', '', true);
    var a = Infinity, b = -Infinity, j = 0; r.forEach(function (x) { a = Math.min(a, x[1]); b = Math.max(b, x[1]); j += x[1]; });
    $('#rs', d).innerHTML = [[t('Terendah', 'Lowest'), a], [t('Rata-rata', 'Average'), j / r.length], [t('Tertinggi', 'Highest'), b], [t('Rentang waktu', 'Window'), null]].map(function (x) { return '<div><small>' + x[0] + '</small><span class="nilai">' + (x[1] === null ? '60 <i>' + t('detik', 's') + '</i>' : ang(x[1], desimal(id))) + '</span></div>'; }).join('');
  }, 150);
}

/* ---------- Kode kerusakan ---------- */
var PANTAU = { misfire: ['Gagal pembakaran', 'Misfire'], bbm: ['Sistem BBM', 'Fuel system'], komponen: ['Komponen umum', 'Components'], katalis: ['Katalis', 'Catalyst'], katalisPanas: ['Pemanas katalis', 'Heated catalyst'], evap: ['Uap BBM (EVAP)', 'EVAP system'], udaraSekunder: ['Udara sekunder', 'Secondary air'], gpf: ['Filter partikel bensin', 'Gasoline particulate filter'], o2: ['Sensor O2', 'O2 sensor'], o2Panas: ['Pemanas sensor O2', 'O2 sensor heater'], egr: ['EGR / VVT', 'EGR / VVT'], nmhc: ['Katalis NMHC', 'NMHC catalyst'], nox: ['NOx / SCR', 'NOx / SCR'], boost: ['Tekanan turbo', 'Boost pressure'], sensorGas: ['Sensor gas buang', 'Exhaust gas sensor'], pm: ['Filter partikel', 'Particulate filter'] };
var JENIS = { tersimpan: ['Tersimpan', 'Stored', 'merah'], tertunda: ['Tertunda', 'Pending', 'kuning'], permanen: ['Permanen', 'Permanent', 'merah'] };
function kelompok() {
  var m = {}, l = []; ((HASIL.kode || {}).daftar || []).forEach(function (k) { if (!m[k.kode]) { m[k.kode] = { kode: k.kode, jenis: [] }; l.push(m[k.kode]); } if (m[k.kode].jenis.indexOf(k.jenis) < 0) m[k.kode].jenis.push(k.jenis); });
  return l;
}
function layarKode() {
  kepala(t('Kode kerusakan', 'Fault codes'));
  window.saatTahapLayar = function () { layarKode.sudah = 0; layarKode(); }; window.saatHasil = function () { if (!K.tugas) layarKode.minta = ''; layarKode(); if (HASIL.hapus && HASIL.hapus.waktu !== layarKode.h) { layarKode.h = HASIL.hapus.waktu; kabarHapus(HASIL.hapus.hasil); } };
  if (K.tahap !== 'aktif') { gulir(belumAktif()); pasangSb(); return; }
  var g = $('.gulir'), pos = g ? g.scrollTop : 0, H = HASIL.kode, st = (HASIL.status || []), mil = st.some(function (s) { return s.mil; }), l = kelompok(), kerja = K.tugas || layarKode.minta, h;
  if (!HASIL.beku && !layarKode.sudah) { layarKode.sudah = 1; HP.minta('kode'); kerja = 'kode'; }
  var warna = !H || H.galat ? '' : l.length || mil ? (mil || l.some(function (k) { return k.jenis.indexOf('tersimpan') >= 0; }) ? 'merah' : 'kuning') : 'hijau';
  h = '<div class="kartu isi"><div class="kepala"><span class="' + warna + '">' + i(!H || H.galat ? 'tanya' : l.length || mil ? 'awas' : 'baik') + '</span><div><strong>' + (kerja ? t('Membaca…', 'Reading…') : !H ? t('Belum dibaca', 'Not read yet') : H.galat ? t('Mobil tidak menjawab permintaan kode', 'The car did not answer the code request') : l.length ? l.length + t(' kode ditemukan', l.length > 1 ? ' codes found' : ' code found') : t('Tidak ada kode kerusakan', 'No fault codes')) + '</strong><span class="redup">' + (mil ? t('ECU meminta lampu cek mesin menyala', 'The ECU is asking for the check engine light') : st.length ? t('Lampu cek mesin: mati', 'Check engine light: off') : '') + '</span></div></div><div class="deret" style="margin-top:14px"><button class="tb" id="pd"' + (kerja ? ' disabled' : '') + '>' + t('Baca ulang', 'Read again') + '</button>' + (l.length || mil ? '<button class="tb bahaya" id="hp"' + (kerja ? ' disabled' : '') + '>' + t('Hapus kode', 'Clear codes') + '</button><button class="tb dua" id="bg">' + t('Bagikan', 'Share') + '</button>' : '') + '</div></div>';
  if (l.length) h += '<div class="kartu">' + l.map(function (k) { var a = artiKode(k.kode); return '<button class="kodeb" data-k="' + e(k.kode) + '"><b>' + e(k.kode) + '</b>' + k.jenis.map(function (j) { return '<span class="cap ' + JENIS[j][2] + '">' + t(JENIS[j][0], JENIS[j][1]) + '</span> '; }).join('') + '<p>' + e(t(a.id, a.en)) + '</p></button>'; }).join('') + '</div>';
  var B = HASIL.beku;
  if (B && B.kode) h += '<h2>' + t('Keadaan saat ', 'Conditions when ') + e(B.kode) + t(' muncul', ' was set') + '</h2><div class="kartu">' + URUT.map(function (s) { return s.id; }).filter(function (id) { return id in B.nilai; }).map(function (id) { return '<div class="baris" style="min-height:46px"><span>' + e(t(SENSOR[id].nama, SENSOR[id].name)) + '</span><span class="nilai">' + tulis(id, B.nilai[id]) + '<i>' + e(satuan(id)) + '</i></span></div>'; }).join('') + '</div>';
  if (st.length) { var pm = {}; st.filter(function (s) { return s.utama !== false; }).forEach(function (s) { Object.keys(s.pemantau).forEach(function (n) { pm[n] = (pm[n] === undefined ? true : pm[n]) && s.pemantau[n]; }); });
    h += '<h2>' + t('Kesiapan uji emisi', 'Emission readiness') + '</h2><div class="kartu">' + Object.keys(pm).map(function (n) { return '<div class="baris" style="min-height:46px"><span>' + e(t(PANTAU[n][0], PANTAU[n][1])) + '</span><b class="' + (pm[n] ? 'hijau' : 'kuning') + '">' + (pm[n] ? t('Selesai', 'Ready') : t('Belum selesai', 'Not ready')) + '</b></div>'; }).join('') + '</div><p class="redup kecil">' + t('ECU menguji sendiri bagian-bagian ini selama mobil dipakai. Setelah kode dihapus, semuanya dimulai dari awal.', 'The ECU tests these parts itself while you drive. Clearing codes starts them all over.') + '</p>'; }
  gulir(h); $('.gulir').scrollTop = pos;
  $('#pd').onclick = function () { mintaKode('kode'); };
  if ($('#hp')) $('#hp').onclick = function () { tanya(t('Hapus semua kode?', 'Clear all codes?'), '<p>' + t('Lampu cek mesin padam, tetapi penyebabnya tidak ikut diperbaiki. Kode akan muncul lagi bila kerusakannya masih ada.', 'The check engine light goes off, but the cause is not fixed. The code returns if the fault is still there.') + '</p><p>' + t('Data keadaan saat kode muncul dan hasil uji emisi juga terhapus, jadi catat atau bagikan dulu bila mobil akan dibawa ke bengkel.', 'The recorded conditions and emission test results are erased too, so share them first if the car is going to a workshop.') + '</p><p><b>' + t('Lakukan dengan kontak ON dan mesin mati.', 'Do this with the ignition on and the engine off.') + '</b></p>', t('Hapus kode', 'Clear codes'), true, function () { mintaKode('hapus'); }); };
  if ($('#bg')) $('#bg').onclick = function () { HP.bagikan(laporan()); };
  $$('.kodeb').forEach(function (b) { b.onclick = function () { rincianKode(b.dataset.k); }; });
  var tg = K.tugas; window.saatDenyut = function () { if (K.tugas !== tg) { if (!K.tugas) layarKode.minta = ''; layarKode(); } };
}
function mintaKode(n) { layarKode.minta = n; HP.minta(n); layarKode(); setTimeout(function () { if (layarKode.minta && !K.tugas) { layarKode.minta = ''; if (layar === 'kode') layarKode(); } }, 2500); }
function kabarHapus(h) { kabar({ ok: t('Kode dihapus', 'Codes cleared'), sebagian: t('Sebagian modul menolak dihapus', 'Some modules refused'), berjalan: t('Mobil sedang berjalan. Berhenti dulu, lalu coba lagi.', 'The car is moving. Stop first, then try again.'), ditolak: t('ECU menolak. Matikan mesin, putar kontak ke ON, lalu coba lagi.', 'The ECU refused. Turn the engine off, ignition on, and try again.') }[h] || t('ECU tidak menjawab perintah hapus', 'The ECU did not answer the clear request')); }
function laporan() {
  var s = 'PY-OBD' + (M().mobil ? ', ' + M().mobil : '') + '\n' + new Date().toLocaleString(S.bahasa === 'id' ? 'id-ID' : 'en-US') + '\n\n';
  kelompok().forEach(function (k) { var a = artiKode(k.kode); s += k.kode + ' (' + k.jenis.map(function (j) { return t(JENIS[j][0], JENIS[j][1]); }).join(', ') + ')\n' + t(a.id, a.en) + '\n'; });
  var B = HASIL.beku; if (B && B.kode) { s += '\n' + t('Keadaan saat ', 'Conditions when ') + B.kode + t(' muncul', ' was set') + ':\n'; URUT.map(function (q) { return q.id; }).forEach(function (id) { if (id in B.nilai) s += t(SENSOR[id].nama, SENSOR[id].name) + ': ' + tulis(id, B.nilai[id]) + ' ' + satuan(id) + '\n'; }); }
  return s;
}
function rincianKode(c) {
  var a = artiKode(c), d = lembar('<h2>' + e(c) + '</h2><p style="font-size:19px">' + e(t(a.id, a.en)) + '</p>' + (S.bahasa === 'id' && a.ada ? '<p class="redup">' + e(a.en) + '</p>' : '') + (KODE_GAWAT.test(c) ? '<p class="merah" style="font-weight:600">' + t('Jangan dibawa jalan jauh sebelum diperiksa; kerusakan bisa merembet.', 'Avoid long drives until this is checked; the damage can spread.') + '</p>' : '') + '<p class="redup kecil">' + t('Kode menunjukkan gejala yang dilihat ECU, belum tentu bagian yang rusak.', 'A code shows the symptom the ECU saw, not necessarily the part that failed.') + '</p><button class="tb penuh" style="margin-top:16px" id="cr">' + t('Cari di web', 'Search the web') + (M().mobil ? ': ' + e(c + ' ' + M().mobil) : '') + '</button>');
  $('#cr', d).onclick = function () { HP.bukaTautan('https://www.google.com/search?q=' + encodeURIComponent(c + ' ' + M().mobil)); };
}

/* ---------- Perjalanan ---------- */
function layarJalan() {
  if (sub === 'sprint') return layarSprint();
  if (sub.indexOf('rek:') === 0) return layarRekaman(sub.slice(4));
  kepala(t('Perjalanan', 'Trips'));
  function trip(n) { return '<div class="kartu isi"><div style="display:flex;align-items:center;margin-bottom:12px"><h2 style="margin:0;flex:1">' + t('Trip ', 'Trip ') + n + '</h2><button class="tb dua" style="min-height:44px" data-r="' + n + '">' + t('Mulai dari nol', 'Reset') + '</button></div><div class="angka4" id="t' + n + '"></div></div>'; }
  gulir('<div class="kartu isi"><small class="redup" id="ij"></small><div class="nilai" id="ir" style="font-size:38px;line-height:1.25"></div><small class="redup" id="ik"></small></div>' + trip('A') + trip('B') + '<h2>' + t('Rekaman', 'Recordings') + '</h2><div class="kartu"><div class="baris"><div id="rk"></div><button class="tb" id="rb"></button></div><div id="dr"></div></div><h2>' + t('Uji percepatan', 'Acceleration test') + '</h2><button class="kartu baris" id="sp"><div><b>0–100 km/h</b><small>' + t('Waktu 0–60, 0–100 km/h, dan 400 meter', 'Times for 0–60, 0–100 km/h and 400 m') + '</small></div>' + i('lanjut') + '</button>');
  $$('[data-r]').forEach(function (b) { b.onclick = function () { tanya(t('Mulai Trip ', 'Reset Trip ') + b.dataset.r + t(' dari nol?', '?'), '<p>' + t('Jarak, waktu, dan konsumsi yang tercatat akan hilang.', 'The recorded distance, time and fuel will be lost.') + '</p>', t('Mulai dari nol', 'Reset'), true, function () { HP.resetTrip(b.dataset.r); denyut(); }); }; });
  $('#sp').onclick = function () { ke('jalan', 'sprint'); };
  $('#rb').onclick = function () {
    if (K.rekam) { HP.rekam(false, ''); denyut(); daftarRekaman(); return; }
    var k = ['0D', '0C', '05', 'BAT', 'LPH']; PAPAN.forEach(function (p) { p.forEach(function (w) { if (k.indexOf(w.id) < 0) k.push(w.id); }); });
    if (K.tahap !== 'aktif' || !HP.rekam(true, k.join(','))) kabar(t('Sambungkan ke mobil dulu', 'Connect to the car first')); denyut();
  };
  daftarRekaman();
  window.saatDenyut = function () {
    ['A', 'B'].forEach(function (n) {
      var d = K[n.toLowerCase()], h = [[t('Jarak', 'Distance'), ang(d.km, 1), 'km'], [t('Waktu', 'Time'), jam(d.s), ''], [t('BBM terpakai', 'Fuel used'), d.l > 0 ? ang(d.l, 2) : '–', 'L'], [t('Konsumsi rata-rata', 'Average economy'), d.kml === null ? '–' : S.konsumsi === 'l100' ? ang(100 / d.kml, 1) : ang(d.kml, 1), S.konsumsi === 'l100' ? 'L/100km' : 'km/L'], [t('Rata-rata saat berjalan', 'Average while moving'), d.sj > 0 ? ang(d.km / d.sj * 3600) : '–', 'km/h'], [t('Tertinggi', 'Top speed'), ang(d.maks), 'km/h']];
      if (+M().harga > 0) h.push([t('Biaya ', 'Cost, ') + namaBbm(jenisBbm()).toLowerCase(), 'Rp' + ang(d.l * M().harga), '']);
      h = h.map(function (x) { return '<div><small>' + x[0] + '</small><span class="nilai">' + x[1] + '<i>' + x[2] + '</i></span></div>'; }).join('');
      var o = $('#t' + n); if (o._h !== h) { o._h = h; o.innerHTML = h; }
    });
    var q = K.irit || {}, kosong = q.kml === null || q.kml === undefined; $('#ij').textContent = t('Konsumsi terakhir, ', 'Latest economy, ') + namaBbm(jenisBbm()).toLowerCase(); $('#ir').textContent = t('1 liter = ', '1 litre = ') + (kosong ? '–' : ang(q.kml, 1)) + ' km';
    $('#ik').textContent = !kosong ? t('Rata-rata dari ', 'Average over the last ') + ang(Math.min(1, q.l), 2) + t(' liter terakhir, termasuk saat macet.', ' litres, including idling.') + caraHitung() : K.tahap === 'aktif' && !punya('KMT') ? t('Mobil ini tidak mengirim data yang cukup untuk menghitung konsumsi.', 'This car does not send enough data to work out fuel economy.') : t('Muncul setelah mobil memakai sekitar 0,1 liter.', 'Appears after the car has used about 0.1 litre.');
    var r = K.rekam ? '<b class="merah">' + t('Merekam ', 'Recording ') + jam(K.rekam.s) + '</b><small>' + K.rekam.baris + t(' baris', ' rows') + '</small>' : '<b>' + t('Rekam data sensor', 'Record sensor data') + '</b><small>' + t('Satu baris per detik, bisa dibuka di Excel', 'One row per second, opens in Excel') + '</small>';
    if ($('#rk')._h !== r) { $('#rk')._h = r; $('#rk').innerHTML = r; $('#rb').textContent = K.rekam ? t('Hentikan', 'Stop') : t('Rekam', 'Record'); }
  };
  saatDenyut();
}
/* Cara hitung ditampilkan supaya jelas seberapa teliti angkanya. */
function caraHitung() {
  var c = K.tahap === 'aktif' && K.bbm ? { ecu: t('laju BBM dari ECU', 'the ECU fuel rate'), maf: t('sensor aliran udara', 'the air flow sensor'), map: t('tekanan dan suhu udara masuk', 'intake pressure and temperature'), lambda: t('aliran udara dan sensor O2', 'air flow and the O2 sensor'), torsi: t('torsi mesin; perkiraan', 'engine torque; an estimate'), beban: t('beban mesin; perkiraan', 'engine load; an estimate') }[K.bbm.cara] : '';
  return c ? t(' Dihitung dari ', ' Based on ') + c + '.' : '';
}
function namaRekam(n) { var m = n.match(/(\d{4})(\d\d)(\d\d)-(\d\d)(\d\d)/); return m ? +m[3] + '/' + +m[2] + '/' + m[1] + ', ' + m[4] + '.' + m[5] : n; }
function daftarRekaman() {
  var l = JSON.parse(HP.rekaman()), kini = K.rekam && K.rekam.nama;
  $('#dr').innerHTML = l.filter(function (r) { return r.nama !== kini; }).map(function (r) { return '<button class="baris" data-n="' + e(r.nama) + '" style="border-top:1px solid var(--garis)"><div>' + e(namaRekam(r.nama)) + '<small>' + ang(r.ukuran / 1024, 0) + ' KB</small></div>' + i('lanjut') + '</button>'; }).join('');
  $$('#dr .baris').forEach(function (b) { b.onclick = function () { ke('jalan', 'rek:' + b.dataset.n); }; });
}
function layarRekaman(n) {
  kepala(namaRekam(n), function () { ke('jalan'); });
  var b = HP.isiRekaman(n).split('\n').filter(Boolean), kol = (b[0] || '').split(',').slice(1).map(function (k, x) { var m = k.match(/^(.*) \[(.*)\]\{(.*)\}$/) || [0, k, '', '']; return { nama: m[1], satuan: m[2], id: m[3], n: x + 1 }; });
  var data = b.slice(1).map(function (r) { return r.split(','); }), akhir = data.length ? +data[data.length - 1][0] : 0;
  gulir('<p class="redup" style="margin-bottom:10px">' + jam(akhir) + ', ' + data.length + t(' baris', ' rows') + '</p>' + kol.map(function () { return '<div class="kartu"><canvas class="grafik" style="height:170px"></canvas></div>'; }).join('') + '<div class="deret rata"><button class="tb" id="ek">' + t('Simpan ke Unduhan', 'Save to Downloads') + '</button><button class="tb dua" id="bk">' + t('Bagikan', 'Share') + '</button><button class="tb bahaya" id="hr">' + t('Hapus', 'Delete') + '</button></div>');
  $$('canvas').forEach(function (cv, x) {
    var c = kol[x], s = SENSOR[c.id], d = data.filter(function (r) { return r[c.n] !== '' && r[c.n] !== undefined; }).map(function (r) { return [+r[0], s ? ubah(c.id, +r[c.n]) : +r[c.n]]; }).filter(function (q) { return q[1] !== null; });
    var k = Meter.siap(cv), p = s ? parameter(c.id) : { nama: c.nama, satuan: c.satuan, min: 0, maks: 100 }, m = d.reduce(function (a, q) { return Math.max(a, q[1]); }, -Infinity);
    Meter.grafik(k.c, k.w, k.h, p, d, akhir, akhir || 1, d.length ? t('maks ', 'max ') + ang(m, s ? desimal(c.id) : 1) : '–', '');
  });
  $('#ek').onclick = function () { HP.eksporRekaman(n, false); }; $('#bk').onclick = function () { HP.eksporRekaman(n, true); };
  $('#hr').onclick = function () { tanya(t('Hapus rekaman ini?', 'Delete this recording?'), '<p>' + t('Berkas yang sudah disimpan ke Unduhan tidak ikut terhapus.', 'Copies already saved to Downloads stay there.') + '</p>', t('Hapus', 'Delete'), true, function () { HP.hapusRekaman(n); ke('jalan'); }); };
}
function layarSprint() {
  kepala(t('Uji percepatan', 'Acceleration test'), function () { ke('jalan'); });
  window.saatTahapLayar = layarSprint;
  if (K.tahap !== 'aktif') { gulir(belumAktif()); pasangSb(); return; }
  gulir('<div class="kartu isi" style="text-align:center"><strong id="sk" style="font-size:20px"></strong><div class="nilai" id="sv" style="font-size:104px;line-height:1.1"></div><div class="redup">km/h</div></div><div class="kartu isi"><div class="angka4" id="sh" style="grid-template-columns:repeat(3,1fr)"></div></div><button class="tb penuh" id="su">' + t('Ulangi', 'Start over') + '</button><p class="redup kecil" style="margin-top:14px">' + t('Lakukan hanya di lintasan tertutup, dan biarkan penumpang yang memegang HP. Kecepatan dari ECU dibulatkan ke 1 km/h, jadi selisih sekitar 0,2 detik itu wajar.', 'Use a closed track only, and let a passenger hold the phone. ECU speed is rounded to 1 km/h, so expect about 0.2 s of error.') + '</p>');
  HP.sprint(true); $('#su').onclick = function () { HP.sprint(true); };
  window.saatDenyut = function () {
    var s = K.sprint; $('#sk').textContent = { tunggu: t('Berhenti dulu', 'Come to a stop'), siap: t('Siap. Waktu berjalan begitu mobil bergerak', 'Ready. Timing starts when the car moves'), lari: ang(s.kini, 1) + t(' detik', ' s'), selesai: t('Selesai', 'Finished') }[s.tahap] || '';
    $('#sv').textContent = ang(nilai('0D'));
    $('#sh').innerHTML = [['0–60 km/h', s.t60], ['0–100 km/h', s.t100], ['400 m', s.t400]].map(function (x) { return '<div><small>' + x[0] + '</small><span class="nilai">' + ang(x[1], 1) + '<i>' + t('dtk', 's') + '</i></span></div>'; }).join('');
  }; saatDenyut();
}

/* ---------- Lainnya ---------- */
function layarLain() {
  var f = { adaptor: layarAdaptor, info: layarInfo, setelan: layarSetelan, log: layarLog, foto: layarFoto, tentang: layarTentang }[sub];
  if (f) return f();
  kepala(t('Lainnya', 'More'));
  gulir('<div class="kartu">' + [['adaptor', 'adaptor', t('Adaptor', 'Adapter'), S.adaptor ? S.adaptor.nama : t('Belum dipilih', 'Not chosen')], ['info', 'mobil', t('Info kendaraan', 'Vehicle info'), t('Nomor rangka, ECU, protokol', 'VIN, ECU, protocol')], ['setelan', 'lain', t('Setelan', 'Settings'), t('Mesin, peringatan, satuan, tampilan', 'Engine, alerts, units, display')], ['log', 'log', t('Catatan sambungan', 'Connection log'), t('Untuk mencari sebab bila gagal tersambung', 'For finding out why a connection fails')], ['tentang', 'tentang', t('Tentang PY-OBD', 'About PY-OBD'), t('Versi ', 'Version ') + HP.versi()]].map(function (x) { return '<button class="baris" data-s="' + x[0] + '">' + i(x[1]) + '<div><b>' + e(x[2]) + '</b><small>' + e(x[3]) + '</small></div>' + i('lanjut') + '</button>'; }).join('') + '</div>');
  $$('[data-s]').forEach(function (b) { b.onclick = function () { ke('lain', b.dataset.s); }; });
}
function balikLain() { layarSetelan.j = ''; ke('lain'); }
var BLE = [], jalur = S.adaptor && S.adaptor.jenis !== 'demo' ? S.adaptor.jenis : 'bt';
function layarAdaptor() {
  kepala(t('Adaptor', 'Adapter'), balikLain);
  window.saatTahapLayar = layarAdaptor;
  var g = $('.gulir'), pos = g ? g.scrollTop : 0, k = ketTahap(), h = '<div class="kartu isi"><div class="kepala"><span class="titik ' + k[0] + '" style="width:16px;height:16px;margin-right:14px"></span><div style="flex:1"><strong>' + e(k[1]) + '</strong><span class="redup" id="ka"></span></div></div>' + (sebab() ? '<p class="redup" style="margin-top:8px">' + e(sebab()) + '</p>' : '') + '<div class="deret" style="margin-top:12px">' + (K.tahap !== 'putus' && K.tahap !== 'galat' ? '<button class="tb dua" id="pt">' + t('Putuskan', 'Disconnect') + '</button>' : (S.adaptor ? '<button class="tb" id="sg">' + t('Sambungkan ke ', 'Connect to ') + e(S.adaptor.nama) + '</button>' : '')) + '<button class="tb dua" id="dm">' + t('Contoh mobil bensin', 'Petrol demo') + '</button><button class="tb dua" id="ds">' + t('Contoh mobil solar', 'Diesel demo') + '</button></div></div>';
  var cb = Object.keys(K.coba || {});
  h += '<div class="kartu"><button class="baris" id="pp"><div><b>' + t('Protokol mobil', 'Car protocol') + '</b><small>' + (S.paksa ? PROTO_NAMA[S.paksa] : t('Otomatis', 'Automatic')) + '</small></div>' + i('lanjut') + '</button>' + (cb.length ? cb.map(function (c) { return '<div class="baris" style="min-height:46px"><div>' + PROTO_NAMA[c] + '<small>' + e(artiCoba(K.coba[c])) + '</small></div></div>'; }).join('') + '<div class="isi" style="border-top:1px solid var(--garis)"><button class="tb dua" id="bc">' + t('Bagikan catatan', 'Share log') + '</button></div>' : '') + '</div>';
  h += '<h2>' + t('Pilih adaptor', 'Choose an adapter') + '</h2><div class="pilihan" id="jl" style="background:var(--garis);margin-bottom:12px">' + [['bt', 'Bluetooth'], ['ble', 'Bluetooth LE'], ['wifi', 'Wi-Fi']].map(function (x) { return '<button data-j="' + x[0] + '" class="' + (jalur === x[0] ? 'kini' : '') + '">' + x[1] + '</button>'; }).join('') + '</div>';
  if (jalur === 'wifi') { var w = (S.wifi || '192.168.0.10:35000').split(':'); h += '<div class="kartu isi"><p style="margin-bottom:12px">' + t('Sambungkan HP ke Wi-Fi adaptor lebih dulu, misalnya "WiFi_OBDII". Alamat di bawah cocok untuk sebagian besar adaptor.', 'Join the adapter’s Wi-Fi first, for example “WiFi_OBDII”. The address below fits most adapters.') + '</p><div class="dua-kolom"><label class="medan"><span>' + t('Alamat IP', 'IP address') + '</span><input type="text" id="ip" value="' + e(w[0]) + '"></label><label class="medan"><span>Port</span><input type="number" id="pr" value="' + e(w[1]) + '"></label></div><button class="tb" id="sw">' + t('Sambungkan', 'Connect') + '</button></div>'; }
  else {
    var d = JSON.parse(HP.adaptor());
    if (d.galat) h += '<div class="kartu isi"><p>' + ({ izin: t('PY-OBD perlu izin Perangkat di sekitar untuk memakai Bluetooth.', 'PY-OBD needs the Nearby devices permission to use Bluetooth.'), mati: t('Bluetooth sedang mati.', 'Bluetooth is off.'), tiada: t('Perangkat ini tidak punya Bluetooth.', 'This device has no Bluetooth.') }[d.galat]) + '</p>' + (d.galat === 'tiada' ? '' : '<button class="tb" style="margin-top:12px" id="iz">' + (d.galat === 'izin' ? t('Beri izin', 'Allow') : t('Nyalakan Bluetooth', 'Turn on Bluetooth')) + '</button>') + '</div>';
    else if (jalur === 'bt') h += (d.daftar.length ? '<div class="kartu">' + d.daftar.map(barisAdaptor).join('') + '</div>' : '<p style="margin-bottom:12px">' + t('Belum ada perangkat yang dipasangkan.', 'No paired devices yet.') + '</p>') + '<button class="tb dua" id="ps">' + t('Pasangkan adaptor baru', 'Pair a new adapter') + '</button><p class="redup kecil">' + t('Di setelan Bluetooth, pilih nama seperti OBDII atau V-LINK. PIN biasanya 1234 atau 0000. Setelah itu kembali ke sini.', 'In Bluetooth settings, pick a name like OBDII or V-LINK. The PIN is usually 1234 or 0000. Then come back here.') + '</p>';
    else h += '<div class="kartu" id="bl">' + BLE.map(barisAdaptor).join('') + '</div><button class="tb" id="cr">' + (layarAdaptor.cari ? t('Mencari…', 'Searching…') : t('Cari adaptor', 'Search')) + '</button><p class="redup kecil">' + t('Untuk adaptor BLE. Jangan dipasangkan di setelan HP, cukup dicari dari sini.', 'For BLE adapters. Do not pair them in phone settings, just search here.') + '</p>';
  }
  gulir(h); $('.gulir').scrollTop = pos;
  window.saatDenyut = function () { var s = K.tahap === 'putus' ? '' : [K.adaptor, K.elm, K.protokol, K.tahap === 'aktif' && K.laju ? K.laju + t(' bacaan/detik', ' readings/s') : ''].filter(Boolean).join(', '); if ($('#ka')) $('#ka').textContent = s; }; saatDenyut();
  $$('#jl button').forEach(function (b) { b.onclick = function () { jalur = b.dataset.j; layarAdaptor(); }; });
  function pas(id, f) { if ($(id)) $(id).onclick = f; }
  pas('#pt', function () { HP.putus(); denyut(); }); pas('#sg', function () { sambungkan(S.adaptor); }); pas('#dm', function () { demo(); ke(S.awal); }); pas('#ds', function () { demo(true); ke(S.awal); });
  pas('#pp', pilihProtokol); pas('#bc', bagikanCatatan);
  pas('#ps', function () { HP.bukaBluetooth(); }); pas('#iz', function () { if (d.galat === 'izin') HP.izin(); else HP.bukaBluetooth(); });
  pas('#cr', function () { BLE = []; layarAdaptor.cari = true; HP.cariBle(true); layarAdaptor(); });
  pas('#sw', function () { var ip = $('#ip').value.trim(), pr = +$('#pr').value; if (!/^[\w.-]+$/.test(ip) || !(pr > 0 && pr < 65536)) return kabar(t('Periksa alamat IP dan port', 'Check the IP address and port')); S.wifi = ip + ':' + pr; sambungkan({ jenis: 'wifi', nama: 'Wi-Fi ' + ip, alamat: S.wifi }); ke(S.awal); });
  $$('[data-a]').forEach(function (b) { b.onclick = function () { HP.cariBle(false); layarAdaptor.cari = false; sambungkan({ jenis: jalur, nama: b.dataset.n, alamat: b.dataset.a }); ke(S.awal); }; });
}
var PROTO_NAMA = ['', 'SAE J1850 PWM', 'SAE J1850 VPW', 'ISO 9141-2', 'ISO 14230-4 KWP (5 baud)', 'ISO 14230-4 KWP (fast)', 'ISO 15765-4 CAN (11 bit, 500 kbps)', 'ISO 15765-4 CAN (29 bit, 500 kbps)', 'ISO 15765-4 CAN (11 bit, 250 kbps)', 'ISO 15765-4 CAN (29 bit, 250 kbps)'];
function artiCoba(g) {
  return ({ 'BUS INIT': t('ECU tidak membalas salam pembuka', 'The ECU did not answer the opening handshake'), BUSINIT: t('ECU tidak membalas salam pembuka', 'The ECU did not answer the opening handshake'), TERBUKA: t('Jalur terbuka, tetapi pertanyaan tidak dijawab', 'The line opened, but questions went unanswered'), DITOLAK: t('Adaptor tidak mendukung protokol ini', 'The adapter does not support this protocol'), DIAM: t('Adaptor tidak selesai menjawab', 'The adapter did not finish answering') }[g] || t('Tidak ada jawaban', 'No answer')) + (g ? ' (' + g + ')' : '');
}
function pilihProtokol() {
  var d = lembar('<h2>' + t('Protokol mobil', 'Car protocol') + '</h2><p class="redup kecil">' + t('Otomatis mencoba semuanya bergiliran. Pilih satu bila Anda sudah tahu protokolnya, supaya lebih cepat dan dicoba berulang.', 'Automatic tries them all in turn. Choose one if you already know it; it connects faster and is retried several times.') + '</p><div style="margin:8px -18px 0">' + [0, 5, 4, 3, 6, 7, 8, 9, 1, 2].map(function (n) { return '<button class="baris" data-n="' + n + '" style="min-height:52px"><span>' + (n ? PROTO_NAMA[n] : t('Otomatis', 'Automatic')) + '</span>' + ((S.paksa || 0) === n ? '<span style="color:var(--aksen)">' + i('selesai') + '</span>' : '') + '</button>'; }).join('') + '</div>');
  $$('[data-n]', d).forEach(function (b) { b.onclick = function () { tutupLembar(); S.paksa = +b.dataset.n; simpanSetelan(); if (S.adaptor && !contoh()) sambungkan(S.adaptor); gambarLayar(); }; });
}
function bagikanCatatan() { HP.bagikan('PY-OBD ' + HP.versi() + ', ' + M().mobil + ', ' + (S.paksa ? PROTO_NAMA[S.paksa] : t('protokol otomatis', 'automatic protocol')) + '\n' + HP.log()); }
function barisAdaptor(a) { var k = /obd|elm|link|vgate|icar|veepeak|konnwei|kw9|car/i.test(a.nama); return '<button class="baris" data-a="' + e(a.alamat) + '" data-n="' + e(a.nama) + '">' + i('bt') + '<div>' + (k ? '<b>' + e(a.nama) + '</b>' : e(a.nama)) + '<small>' + e(a.alamat) + '</small></div>' + i('lanjut') + '</button>'; }

var BBM = { 1: ['Bensin', 'Gasoline'], 2: ['Metanol', 'Methanol'], 3: ['Etanol', 'Ethanol'], 4: ['Diesel', 'Diesel'], 5: ['LPG', 'LPG'], 6: ['CNG', 'CNG'], 8: ['Listrik', 'Electric'], 17: ['Hybrid bensin', 'Hybrid gasoline'], 19: ['Hybrid diesel', 'Hybrid diesel'] };
function layarInfo() {
  kepala(t('Info kendaraan', 'Vehicle info'), balikLain); window.saatTahapLayar = layarInfo; window.saatHasil = layarInfo; window.saatDenyut = null;
  if (K.tahap !== 'aktif') { layarInfo.m = 0; gulir((M().vin ? '<div class="kartu"><div class="baris"><div><small>' + t('Nomor rangka tersimpan', 'Saved VIN') + '</small><b style="word-break:break-all;-webkit-user-select:text;user-select:text">' + e(M().vin) + '</b></div></div></div>' : '') + belumAktif()); pasangSb(); return; }
  var I = HASIL.info; if (!I) { if (!layarInfo.m) { layarInfo.m = 1; HP.minta('info'); } gulir('<p class="redup">' + t('Membaca…', 'Reading…') + '</p>'); return; }
  var vin = I.vin || (contoh() ? '' : M().vin), baris = [[t('Nomor rangka (VIN)', 'VIN'), vin ? vin + (I.vin ? '' : t(' (diisi sendiri)', ' (entered by you)')) : ''], [t('Bahan bakar', 'Fuel'), BBM[I.bbm] ? t(BBM[I.bbm][0], BBM[I.bbm][1]) : namaBbm(jenisBbm()) + (S.bbm === 'auto' ? t(', dikenali dari sensornya', ', recognised from its sensors') : t(', dipilih sendiri', ', chosen by you'))], [t('Nama ECU', 'ECU name'), I.ecu], [t('Nomor kalibrasi', 'Calibration ID'), I.kalibrasi], [t('Protokol', 'Protocol'), K.protokol], [t('ECU yang menjawab', 'ECUs answering'), I.jumlahEcu], [t('Adaptor', 'Adapter'), K.elm], [t('Sensor tersedia', 'Sensors available'), URUT.filter(function (s) { return s.ada; }).length], [t('Kecepatan baca', 'Reading speed'), t('Mengukur…', 'Measuring…')]];
  var kosong = baris.filter(function (r) { return !r[1]; }).map(function (r) { return r[0]; });
  gulir('<div class="kartu">' + baris.filter(function (r) { return r[1]; }).map(function (r) { return '<div class="baris"><div><small>' + e(r[0]) + '</small><b style="word-break:break-all;-webkit-user-select:text;user-select:text">' + e(r[1]) + '</b></div></div>'; }).join('') + '</div>' + (kosong.length ? '<div class="kartu isi"><p><b>' + t('Tidak dikirim mobil ini: ', 'Not sent by this car: ') + e(kosong.join(', ')) + '</b></p><p class="redup kecil" style="margin-top:4px">' + t('Ini wajar untuk mobil awal 2000-an dan bukan tanda kerusakan.', 'This is normal for early-2000s cars and not a sign of a fault.') + '</p>' + (vin ? '' : '<button class="tb dua" style="margin-top:12px" id="iv">' + t('Isi nomor rangka sendiri', 'Enter the VIN yourself') + '</button>') + '</div>' : ''));
  // Diukur dengan dua sensor cepat, sama seperti saat jarum kecepatan dan putaran mesin tampil.
  HP.pantau('0D,0C'); window.saatDenyut = function () { var b = $$('.lebar .kartu:first-child .baris b').pop(); if (b && K.laju) isiH(b, K.laju + t(' bacaan/detik', ' readings/s')); };
  if ($('#iv')) $('#iv').onclick = function () { ke('lain', 'setelan'); };
}
function layarSetelan() {
  kepala(t('Setelan', 'Settings'), balikLain);
  function pil(k, l) { return '<div class="pilihan" data-p="' + k + '">' + l.map(function (x) { return '<button data-v="' + x[0] + '" class="' + (String(S[k]) === String(x[0]) ? 'kini' : '') + '">' + e(x[1]) + '</button>'; }).join('') + '</div>'; }
  function bar(n, s, k) { return '<div class="baris"><div>' + n + (s ? '<small>' + s + '</small>' : '') + '</div>' + k + '</div>'; }
  var j = layarSetelan.j || jenisBbm(), m = S.mesin[j];
  function ketBbm() {
    if (S.bbm !== 'auto') return t('Dipilih sendiri. Trip dan konsumsi dicatat terpisah untuk bensin dan solar.', 'Chosen by you. Trips and economy are kept separately for petrol and diesel.');
    var b = K.bbm || {}, n = b.sumber ? t('Terdeteksi: ', 'Detected: ') + namaBbm(jenisBbm()).toLowerCase() + (b.sumber === 'tebak' ? t(', ditebak dari sensor yang ada. Pilih sendiri bila keliru.', ', guessed from the available sensors. Choose it yourself if this is wrong.') : '.') : t('Dikenali saat mobil tersambung.', 'Recognised when the car connects.');
    return n + t(' Trip dan konsumsi dicatat terpisah untuk bensin dan solar.', ' Trips and economy are kept separately for petrol and diesel.');
  }
  function ang1(k, n, s, o) { o = o || S; return '<label class="medan"><span>' + n + (s ? ' (' + s + ')' : '') + '</span><input type="number" step="any" data-k="' + k + '" value="' + (+o[k] ? e(o[k]) : '') + '"></label>'; }
  function sak(k) { return '<button class="sakelar ' + (S[k] ? 'ya' : '') + '" role="switch" aria-checked="' + !!S[k] + '" data-s="' + k + '"></button>'; }
  gulir('<h2 style="margin-top:4px">' + t('Mobil', 'Car') + '</h2><div class="kartu isi"><p class="redup kecil" style="margin-bottom:6px">' + t('Bahan bakar mobil yang tersambung', 'Fuel of the connected car') + '</p>' + pil('bbm', [['auto', t('Otomatis', 'Auto')], ['bensin', namaBbm('bensin')], ['solar', namaBbm('solar')]]) + '<p class="redup kecil" id="kb" style="margin-top:8px">' + ketBbm() + '</p></div><div class="kartu isi"><div class="pilihan" id="mj">' + ['bensin', 'solar'].map(function (x) { return '<button data-m="' + x + '" class="' + (x === j ? 'kini' : '') + '">' + t('Mobil ', '') + (S.bahasa === 'id' ? namaBbm(x).toLowerCase() : namaBbm(x) + ' car') + '</button>'; }).join('') + '</div><label class="medan" style="margin-top:14px"><span>' + t('Merek dan tipe, dipakai saat mencari arti kode', 'Make and model, used when searching codes') + '</span><input type="text" data-k="mobil" value="' + e(m.mobil) + '"></label><label class="medan"><span>' + t('Nomor rangka (VIN), terisi sendiri bila ECU mengirimnya', 'VIN, filled in by itself if the ECU sends it') + '</span><input type="text" maxlength="17" autocapitalize="characters" data-k="vin" value="' + e(m.vin) + '"></label><div class="dua-kolom">' + ang1('silinder', t('Isi silinder', 'Displacement'), t('L atau cc', 'L or cc'), m) + ang1('harga', t('Harga ', 'Price of ') + namaBbm(j).toLowerCase() + t(' per liter', ' per litre'), 'Rp', m) + (j === 'solar' ? ang1('torsi', t('Torsi puncak', 'Peak torque'), 'Nm', m) + ang1('tenaga', t('Tenaga puncak', 'Peak power'), 'hp', m) : '') + ang1('koreksi', t('Koreksi konsumsi', 'Fuel correction'), '%', m) + (j === 'solar' ? '' : ang1('ve', t('Efisiensi volumetrik', 'Volumetric efficiency'), '%', m)) + ang1('merahRpm', t('Garis merah mesin', 'Redline'), 'rpm', m) + ang1('maksRpm', t('Ujung skala putaran', 'Tachometer maximum'), 'rpm', m) + '</div><p class="redup kecil">' + (j === 'solar' ? t('Bila ECU tidak memberi laju BBM, konsumsi diperkirakan dari beban mesin, torsi, dan tenaga. Isi torsi dan tenaga sesuai brosur mobil, lalu cocokkan dengan isi penuh di SPBU lewat koreksi.', 'If the ECU gives no fuel rate, fuel use is estimated from engine load, torque and power. Enter both from the car’s brochure, then match a full tank fill using the correction.') : t('Konsumsi dihitung dari sensor udara. Cocokkan sekali dengan isi penuh di SPBU, lalu betulkan lewat koreksi.', 'Fuel use is worked out from the air sensors. Compare it once with a full tank fill, then adjust the correction.')) + '</p></div><h2>' + t('Peringatan', 'Alerts') + '</h2><div class="kartu isi"><p class="redup kecil" style="margin-bottom:10px">' + t('Berbunyi juga saat aplikasi lain terbuka. Kosongkan untuk mematikan.', 'They also sound while another app is open. Leave blank to turn off.') + '</p><div class="dua-kolom">' + ang1('suhu', t('Suhu mesin', 'Engine temperature'), '°C') + ang1('laju', t('Kecepatan', 'Speed'), 'km/h') + ang1('rpm', t('Putaran mesin', 'Engine speed'), 'rpm') + '</div></div><div class="kartu">' + bar(t('Aki tidak terisi', 'Battery not charging'), t('Di bawah 12,6 V selama 20 detik saat mesin menyala', 'Below 12.6 V for 20 s with the engine running'), sak('aki')) + '</div><h2>' + t('Tampilan', 'Display') + '</h2><div class="kartu">' + '<div class="isi"><p style="margin-bottom:8px">' + t('Gambar mobil di Beranda', 'Car picture on Home') + '</p>' + pil('gambar', [['307', '307 SW'], ['garis', t('307 garis', '307 lines')], ['sendiri', t('Foto sendiri', 'My photo')]]) + (S.gambar === 'sendiri' ? '<div class="deret" style="margin-top:5px"><button class="tb dua" id="gf">' + t('Ganti foto', 'Change photo') + '</button>' + (fotoAda() ? '<button class="tb dua" id="af">' + t('Atur letak dan titik', 'Adjust fit and dots') + '</button>' : '') + '</div>' : '') + '</div><div style="border-top:1px solid var(--garis)"></div>' + bar(t('Tema', 'Theme'), '', pil('tema', [['auto', t('Ikut HP', 'Auto')], ['terang', t('Terang', 'Light')], ['gelap', t('Gelap', 'Dark')]])) + bar(t('Bahasa', 'Language'), '', pil('bahasa', [['id', 'ID'], ['en', 'EN']])) + bar(t('Tekanan', 'Pressure'), '', pil('tekanan', [['kPa', 'kPa'], ['bar', 'bar'], ['psi', 'psi']])) + bar(t('Konsumsi', 'Economy'), '', pil('konsumsi', [['kml', 'km/L'], ['l100', 'L/100km']])) + bar(t('Layar awal', 'Start screen'), '', pil('awal', [['beranda', t('Beranda', 'Home')], ['dasbor', t('Dasbor', 'Gauges')]])) + bar(t('Sambungkan otomatis', 'Connect automatically'), t('Saat aplikasi dibuka', 'When the app opens'), sak('otomatis')) + '</div><h2>' + t('Dasbor', 'Gauges') + '</h2><div class="deret"><button class="tb dua" id="hb">' + t('Tambah halaman', 'Add page') + '</button>' + (PAPAN.length > 1 ? '<button class="tb dua" id="hh">' + t('Hapus halaman terakhir', 'Remove last page') + '</button>' : '') + '<button class="tb dua" id="ha">' + t('Kembalikan susunan awal', 'Restore default layout') + '</button></div>');
  function ulang() { var p = $('.gulir').scrollTop; simpanSetelan(); denyut(); rangkaDiam(); layarSetelan(); $('.gulir').scrollTop = p; gambarKet(); }
  $$('[data-p]').forEach(function (d) { $$('button', d).forEach(function (b) { b.onclick = function () { var v = b.dataset.v; if (v === 'sendiri' && !fotoAda()) { pilihSumberFoto(); return; } S[d.dataset.p] = v === 'true' ? true : v === 'false' ? false : v; ulang(); }; }); });
  $$('#mj button').forEach(function (b) { b.onclick = function () { layarSetelan.j = b.dataset.m; ulang(); }; });
  $$('[data-s]').forEach(function (b) { b.onclick = function () { S[b.dataset.s] = !S[b.dataset.s]; ulang(); }; });
  $$('input[data-k]').forEach(function (x) { x.onchange = function () { if (x.dataset.k === 'silinder' && +x.value > 20) { x.value = keLiter(x.value); kabar(t('Disimpan sebagai ', 'Saved as ') + ang(+x.value, 2) + ' L'); } if (x.dataset.k === 'vin') { x.value = x.value.replace(/[\s-]/g, '').toUpperCase(); if (x.value && !vinSah(x.value)) { kabar(t('Nomor rangka harus 17 karakter, tanpa huruf I, O, dan Q', 'A VIN has 17 characters and never uses I, O or Q')); return; } } var o = x.dataset.k in m ? m : S; o[x.dataset.k] = x.type === 'number' ? Math.max(x.dataset.k === 'koreksi' ? -50 : 0, +x.value || 0) : x.value.trim(); if (!m.maksRpm) m.maksRpm = j === 'solar' ? 6000 : 7000; if (!m.merahRpm) m.merahRpm = j === 'solar' ? 4500 : 6000; if (m.maksRpm < m.merahRpm) m.maksRpm = Math.ceil((+m.merahRpm + 500) / 1000) * 1000; simpanSetelan(); }; });
  if ($('#gf')) $('#gf').onclick = pilihSumberFoto; if ($('#af')) $('#af').onclick = function () { bukaPenyunting(false); };
  $('#hb').onclick = function () { if (PAPAN.length >= 6) return kabar(t('Paling banyak 6 halaman', '6 pages at most')); PAPAN.push([]); simpanPapan(); hal = PAPAN.length - 1; ke('dasbor'); aturPapan = true; layarDasbor(); };
  if ($('#hh')) $('#hh').onclick = function () { tanya(t('Hapus halaman terakhir?', 'Remove the last page?'), '<p>' + t('Susunan alat ukur di halaman itu ikut hilang.', 'The gauges on that page are lost.') + '</p>', t('Hapus', 'Remove'), true, function () { PAPAN.pop(); hal = 0; simpanPapan(); layarSetelan(); }); };
  $('#ha').onclick = function () { tanya(t('Kembalikan susunan awal?', 'Restore the default layout?'), '<p>' + t('Semua perubahan dasbor hilang.', 'All your gauge changes are lost.') + '</p>', t('Kembalikan', 'Restore'), true, function () { HP.simpan('papan', ''); location.reload(); }); };
}
function rangkaDiam() { $$('#nav button').forEach(function (b, n) { b.lastChild.textContent = t(NAV[n][1], NAV[n][2]); }); }
function layarLog() {
  kepala(t('Catatan sambungan', 'Connection log'), balikLain);
  gulir('<p class="redup" style="margin-bottom:12px">' + t('Percakapan antara aplikasi dan adaptor sejak aplikasi dibuka. Nomor rangka tidak dicatat.', 'What the app and adapter said since the app opened. The VIN is never logged.') + '</p><div class="deret" style="margin-bottom:10px"><button class="tb" id="bg">' + t('Bagikan', 'Share') + '</button><button class="tb dua" id="mu">' + t('Muat ulang', 'Refresh') + '</button></div><div class="kartu isi"><pre></pre></div>');
  var l = HP.log(); $('pre').textContent = l || t('Masih kosong', 'Empty'); $('#bg').onclick = function () { HP.bagikan('PY-OBD ' + HP.versi() + ', ' + M().mobil + '\n' + l); }; $('#mu').onclick = layarLog;
}
function layarTentang() {
  kepala(t('Tentang', 'About'), balikLain);
  gulir('<div class="kartu isi"><div class="kepala"><img src="logo.png" alt="" style="width:72px;height:72px;margin-right:16px"><div><strong>PY-OBD</strong><span class="redup">' + t('Versi ', 'Version ') + e(HP.versi()) + '<br>' + t('Dibuat oleh Periyadi', 'Made by Periyadi') + '</span></div></div><div class="deret" style="margin-top:16px"><button class="tb" id="ck">' + t('Periksa pembaruan', 'Check for updates') + '</button><button class="tb dua" id="gh">GitHub</button></div><p id="pb" class="redup"></p></div><div class="kartu isi" style="text-align:center"><h2 style="margin-top:0">' + t('Dukung pengembangan', 'Support development') + '</h2><p class="redup">' + t('Pindai dengan DANA, GoPay, OVO, ShopeePay, atau m-banking.', 'Scan with DANA, GoPay, OVO, ShopeePay or mobile banking.') + '</p><img class="qris" src="qris.png" alt="QRIS">' + '</div><div class="kartu isi"><p>' + t('Data mobil, perjalanan, dan rekaman hanya disimpan di perangkat ini. Internet dipakai untuk memeriksa pembaruan saja.', 'Car data, trips and recordings stay on this device. The internet is used only to check for updates.') + '</p><p class="redup kecil">' + t('Hasil bacaan adalah petunjuk awal, bukan pengganti pemeriksaan bengkel. Jangan mengoperasikan aplikasi saat menyetir.', 'Readings are a starting point, not a replacement for a workshop inspection. Do not operate the app while driving.') + '</p><p class="redup kecil">' + t('Huruf: Barlow (lisensi OFL). PY-OBD dibuat mandiri, tidak terkait dengan Peugeot, Torque, atau ELM Electronics.', 'Typeface: Barlow (OFL license). PY-OBD is independent and not affiliated with Peugeot, Torque or ELM Electronics.') + '</p></div>');
  $('#ck').onclick = function () { $('#pb').textContent = t('Memeriksa…', 'Checking…'); HP.cekVersi(); }; $('#gh').onclick = function () { HP.bukaTautan('https://github.com/periyad1/PY-OBD'); };
}

/* ---------- Kabar dari Android ---------- */
window.dari = function (n, d) {
  if (n === 'ble') { if (!BLE.some(function (x) { return x.alamat === d.alamat; })) { BLE.push(d); if (layar === 'lain' && sub === 'adaptor' && jalur === 'ble') layarAdaptor(); } }
  else if (n === 'bleSelesai') { layarAdaptor.cari = false; if (layar === 'lain' && sub === 'adaptor') { layarAdaptor(); if (d.galat) kabar(d.galat === 'lokasi' ? t('Nyalakan Lokasi untuk mencari adaptor BLE di versi Android ini', 'Turn on Location to search for BLE adapters on this Android version') : t('Pencarian gagal. Pastikan Bluetooth menyala dan izinnya diberikan.', 'Search failed. Check that Bluetooth is on and allowed.')); else if (!BLE.length) kabar(t('Tidak ada perangkat ditemukan', 'No devices found')); } }
  else if (n === 'segarkan') { if (layar === 'lain' && sub === 'adaptor' && !$('input:focus')) layarAdaptor(); }
  else if (n === 'ekspor') { if (!d.ok) kabar(t('Gagal menyimpan rekaman', 'Could not save the recording')); else if (!d.bagi) kabar(t('Tersimpan di folder Unduhan', 'Saved to Downloads')); }
  else if (n === 'foto') { if (d.hasil === 'ok') { HP.fotoSiap(); bukaPenyunting(true); } else kabar({ tanpaKamera: t('Perangkat ini tidak punya aplikasi kamera', 'This device has no camera app'), tanpaAlbum: t('Tidak ada aplikasi album di perangkat ini', 'This device has no gallery app') }[d.hasil] || t('Foto tidak bisa dibuka', 'The photo could not be opened')); }
  else if (n === 'tema') { terapkan(); if (layar === 'dasbor') susunPapan(); }
  else if (n === 'versi') versiBaru(d);
  else if (n === 'unduh') kabar({ selesai: t('Unduhan selesai. Buka berkasnya untuk memasang.', 'Downloaded. Open the file to install it.'), tandaTangan: t('Berkas ditolak: tanda tangannya tidak cocok', 'File rejected: its signature does not match') }[d.hasil] || t('Unduhan gagal', 'Download failed'));
};
function lebihBaru(a, b) { a = a.split('.'); b = b.split('.'); for (var n = 0; n < 3; n++) if (+a[n] !== +b[n]) return +a[n] > +b[n]; return false; }
function versiBaru(d) {
  var p = $('#pb'), baru = d.status === 200 && lebihBaru(d.versi, HP.versi().replace(/-.*/, ''));
  if (p) p.textContent = baru ? t('Versi ', 'Version ') + d.versi + t(' tersedia', ' is available') : d.status === 200 ? t('Sudah versi terbaru', 'You have the latest version') : d.status === 404 ? t('Belum ada rilis di GitHub', 'No GitHub release yet') : t('Tidak bisa tersambung ke GitHub', 'Could not reach GitHub');
  if (baru && (p || !K.nilai['0D'])) tanya(t('Versi ', 'Version ') + d.versi + t(' tersedia', ' is available'), '<p style="white-space:pre-wrap">' + e(d.catatan) + '</p>', t('Unduh', 'Download'), false, function () { kabar(t('Mengunduh…', 'Downloading…')); HP.unduhVersi(); });
}

/* ---------- Mulai ---------- */
// Catatan konsumsi dan jenis BBM sudah ada sebelum tersambung; tahapnya dibiarkan 'putus' supaya denyut pertama mengurus perubahannya.
layar = S.awal; try { K = JSON.parse(HP.keadaan()); K.tahap = 'putus'; } catch (x) { /* dibaca lagi oleh denyut */ }
muatSensor(); terapkan();
// Liter yang tercatat saat isi silinder masih dalam cc ikut salah seribu kali.
if (S.salahCc) { delete S.salahCc; HP.bersihkanBbm(); simpan('setelan', S); }
rangka();
var ukur; window.addEventListener('resize', function () { clearTimeout(ukur); ukur = setTimeout(function () {
  var a = document.activeElement; if (a && a.tagName === 'INPUT') return; // papan ketik muncul, bukan layar diputar
  terapkan(); if (layar === 'dasbor') layarDasbor(); }, 120); });
function putaran() { denyut(); setTimeout(putaran, K.tahap === 'putus' || K.tahap === 'galat' ? 400 : 60); }
putaran(); requestAnimationFrame(bingkai);
if (document.fonts && document.fonts.load) Promise.all([500, 600, 700].map(function (w) { return document.fonts.load(w + ' 20px B'); })).then(function () { if (layar === 'dasbor') susunPapan(); });
if (S.otomatis && S.adaptor && K.tahap === 'putus') sambungkan(S.adaptor);
if (HP.fotoSiap()) bukaPenyunting(true);
// Pembaruan dicek paling sering tiap 12 jam, dan hasilnya hanya tampil bila ada versi baru saat mobil belum tersambung.
if (Date.now() - (S.cek || 0) > 432e5) setTimeout(function () { S.cek = Date.now(); simpan('setelan', S); HP.cekVersi(); }, 4000);
