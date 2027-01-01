/* Inti tampilan: keadaan, pembacaan dari mesin, navigasi, dan dasbor. */
'use strict';
var K = { tahap: 'putus', nilai: {}, ingat: '', a: {}, b: {}, sprint: {} }, SENSOR = {}, URUT = [], HASIL = {}, riwayat = {}, layar = 'beranda', sub = '';
function baca(k, bawaan) { try { var s = HP.baca(k); return s ? JSON.parse(s) : bawaan; } catch (e) { return bawaan; } }
function simpan(k, v) { HP.simpan(k, JSON.stringify(v)); }
function gabung(a, b) { Object.keys(b || {}).forEach(function (k) { a[k] = b[k]; }); return a; }

var S = gabung({
  bahasa: /^(in|id)/.test(HP.bahasa()) ? 'id' : 'en', tema: 'auto', tekanan: 'kPa', konsumsi: 'kml', bbm: 'auto', paksa: 0, awal: 'beranda', gambar: '307', maksLaju: 220, suhu: 105, laju: 0, rpm: 0, aki: true, otomatis: true, adaptor: null, protokol: {}
}, baca('setelan', {}));
/* Setelan mesin per bahan bakar, supaya mobil bensin dan mobil solar bisa dipakai bergantian. */
S.mesin = S.mesin || {};
S.mesin.bensin = gabung({ mobil: '', vin: '', silinder: 1.6, ve: 80, koreksi: 0, harga: 0, merahRpm: 6000, maksRpm: 7000 }, S.mesin.bensin);
S.mesin.solar = gabung({ mobil: '', vin: '', silinder: 2, torsi: 240, tenaga: 100, koreksi: 0, harga: 0, merahRpm: 4500, maksRpm: 6000 }, S.mesin.solar);
if (S.merahRpm) { // pindahan dari 0.1.1, yang hanya punya satu kelompok
  ['mobil', 'silinder', 've', 'koreksi', 'harga', 'merahRpm', 'maksRpm'].forEach(function (k) { if (S[k] !== undefined && (!S.diesel || k !== 've')) S.mesin[S.diesel ? 'solar' : 'bensin'][k] = S[k]; delete S[k]; });
  if (S.diesel) S.bbm = 'solar'; delete S.diesel; simpan('setelan', S);
}
/* Isi silinder sering diketik dalam cc (1997), padahal hitungannya liter (2,0). */
function keLiter(v) { v = +v || 0; return v > 20 ? Math.round(v / 10) / 100 : v; }
['bensin', 'solar'].forEach(function (j) { var m = S.mesin[j]; if (+m.silinder > 20) { m.silinder = keLiter(m.silinder); S.salahCc = 1; simpan('setelan', S); } });
function jenisBbm() { return K.bbm && K.bbm.solar ? 'solar' : 'bensin'; }
function namaBbm(j) { return j === 'solar' ? t('Solar', 'Diesel') : t('Bensin', 'Petrol'); }
function M() { return S.mesin[jenisBbm()]; }
function simpanSetelan() { simpan('setelan', S); terapkan(); }
function t(id, en) { return S.bahasa === 'id' ? id : en; }
function e(s) { return String(s === null || s === undefined ? '' : s).replace(/[&<>"']/g, function (c) { return '&#' + c.charCodeAt(0) + ';'; }); }
function $(q, a) { return (a || document).querySelector(q); }
function $$(q, a) { return Array.prototype.slice.call((a || document).querySelectorAll(q)); }
function ang(v, d) {
  if (v === null || v === undefined || !isFinite(v)) return '–';
  var s = Math.abs(v).toFixed(d || 0), b = s.split('.');
  if (S.bahasa === 'id') s = b[0].replace(/\B(?=(\d{3})+$)/g, '.') + (b[1] ? ',' + b[1] : ''); else s = b[0].replace(/\B(?=(\d{3})+$)/g, ',') + (b[1] ? '.' + b[1] : '');
  return (v < 0 && Number(Math.abs(v).toFixed(d || 0)) !== 0 ? '−' : '') + s;
}
function jam(s) { s = Math.floor(s || 0); var h = Math.floor(s / 3600), m = Math.floor(s / 60) % 60; return h ? h + ':' + ('0' + m).slice(-2) + ':' + ('0' + s % 60).slice(-2) : m + ':' + ('0' + s % 60).slice(-2); }
function i(n) { return '<svg class="i" viewBox="0 0 24 24" aria-hidden="true">' + IKON[n] + '</svg>'; }
var IKON = {
  beranda: '<path d="M4 11 12 4l8 7"/><path d="M6 9.500V20h12V9.500"/><path d="M10 20v-6h4v6"/>', aki: '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M7 7V4M17 7V4M6.500 13h4M15.500 11v4M13.500 13h4"/>', suhu: '<path d="M14 14.500V5a2 2 0 0 0-4 0v9.500a4 4 0 1 0 4 0z"/><path d="M12 9v8"/>',
  dasbor: '<path d="M4.2 18a9 9 0 1 1 15.6 0"/><path d="M12 13.5 16 8"/><circle cx="12" cy="14" r="1.4"/>',
  sensor: '<path d="M3 13h4l2.5-7 4.5 13 2.6-6H21"/>',
  kode: '<path d="M7 8h7l3 3h2.5v6H17l-2 2H8l-2.5-3H3v-5h2.500z"/><path d="M9 5h4"/><path d="M11 5v3"/>',
  jalan: '<path d="M8 21 10.500 3"/><path d="M16 21 13.500 3"/><path d="M12 6v2M12 12v2M12 18v2"/><path d="M3 21h18"/>',
  lain: '<path d="M4 7h10M18 7h2M4 17h2M10 17h10"/><circle cx="16" cy="7" r="2"/><circle cx="8" cy="17" r="2"/>',
  tambah: '<path d="M12 5v14M5 12h14"/>', atur: '<path d="M4 20h4L19 9l-4-4L4 16z"/>', hud: '<path d="M4 15 8 6h8l4 9z"/><path d="M8 19h8"/>', selesai: '<path d="m5 13 4.500 4.500L19 7"/>',
  awas: '<path d="M12 4 2.500 20h19z"/><path d="M12 10v4.500M12 17.300v.1"/>', baik: '<circle cx="12" cy="12" r="9"/><path d="m8 12.500 3 3 5-6"/>', tanya: '<circle cx="12" cy="12" r="9"/><path d="M12 8v5M12 16v.1"/>',
  adaptor: '<path d="M4 7h16l-2 10H6z"/><path d="M8 11v.1M11 11v.1M14 11v.1M9.500 14v.1M12.500 14v.1"/>', mobil: '<path d="M3 16v-4l3-1 2-4h8l2 4 3 1v4z"/><circle cx="7.500" cy="16.500" r="1.800"/><circle cx="16.500" cy="16.500" r="1.800"/>',
  log: '<path d="M6 3h9l4 4v14H6z"/><path d="M9 11h7M9 15h7"/>', tentang: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8v.1"/>', kembali: '<path d="M15 5l-7 7 7 7"/>', lanjut: '<path d="m9 5 7 7-7 7"/>', bt: '<path d="m7 7.500 10 9-5 4.500V3l5 4.500-10 9"/>', wifi: '<path d="M4 10a12 12 0 0 1 16 0M7 13.500a7.500 7.500 0 0 1 10 0"/><path d="M12 17.500v.1"/>', rekam: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="3" fill="currentColor"/>'
};

/* K = keadaan terakhir dari mesin. */
var seriS = -1, seriH = -1;
function kini() { return (window.performance && performance.now ? performance.now() : Date.now()) / 1000; }

/* ---------- Satuan, batas warna ---------- */
function satuan(id) {
  var s = SENSOR[id]; if (!s) return '';
  if (s.satuan === 'kPa' && S.tekanan !== 'kPa') return S.tekanan;
  if (/^KM[LT]$/.test(id) && S.konsumsi === 'l100') return 'L/100km';
  return s.satuan;
}
function ubah(id, v) {
  var s = SENSOR[id]; if (v === null || v === undefined || !s) return null;
  if (s.satuan === 'kPa') return S.tekanan === 'bar' ? v / 100 : S.tekanan === 'psi' ? v * 0.1450377 : v;
  if (/^KM[LT]$/.test(id) && S.konsumsi === 'l100') return v > 0.5 && v < 99 ? 100 / v : v >= 99 ? 0 : null;
  return v;
}
function desimal(id) {
  var s = SENSOR[id]; if (s.satuan === 'kPa') return S.tekanan === 'bar' ? (s.maks > 1000 ? 1 : 2) : S.tekanan === 'psi' ? 1 : s.desimal;
  return s.desimal;
}
function zona(id) {
  var r = M().merahRpm;
  return { '0C': [[r * 0.88, r, 'kuning'], [r, 99999, 'merah']], '05': [[75, 100, 'hijau'], [100, 108, 'kuning'], [108, 999, 'merah']], '5C': [[75, 120, 'hijau'], [120, 135, 'kuning'], [135, 999, 'merah']],
    'BAT': [[0, 11.8, 'merah'], [11.8, 12.4, 'kuning'], [12.4, 14.9, 'hijau'], [14.9, 15.5, 'kuning'], [15.5, 99, 'merah']], '42': [[0, 11.8, 'merah'], [11.8, 12.4, 'kuning'], [12.4, 14.9, 'hijau'], [14.9, 15.5, 'kuning'], [15.5, 99, 'merah']],
    '2F': [[0, 8, 'merah'], [8, 15, 'kuning']] }[id] || [];
}
/* Hijau tidak dipakai di angka: normal = warna biasa, hanya kuning dan merah yang menonjol. */
function status(id, v) {
  if (v === null) return '';
  var z = zona(id); for (var n = 0; n < z.length; n++) if (v >= z[n][0] && v < z[n][1]) return z[n][2] === 'hijau' ? '' : z[n][2];
  return '';
}
function parameter(id) {
  var s = SENSOR[id]; if (!s) return { min: 0, maks: 100, satuan: '', nama: id };
  var maks = id === '0C' ? M().maksRpm : id === '0D' ? S.maksLaju : s.maks, p = { nama: t(s.nama, s.name), satuan: satuan(id) };
  p.min = /^KM[LT]$/.test(id) ? 0 : ubah(id, s.min); p.maks = /^KM[LT]$/.test(id) && S.konsumsi === 'l100' ? 30 : ubah(id, maks);
  p.bagi = id === '0C' ? 1000 : p.maks > 5000 ? 1000 : 1;
  p.zona = s.satuan === 'kPa' ? [] : zona(id);
  return p;
}
function punya(id) { return SENSOR[id] && SENSOR[id].ada; }
/* Nilai terkini, atau null bila belum ada atau sudah basi. */
/* Konsumsi 1 liter terakhir tersimpan, jadi tetap ada walau mobil sudah mati. */
function nilai(id) { if (id === 'KMT') return K.irit ? K.irit.kml : null; var n = K.nilai[id]; return n && n[0] !== null && n[1] < 12000 ? n[0] : null; }
function tulis(id, v) { return ang(ubah(id, v), desimal(id)); }

/* ---------- Denyut: mengambil keadaan dari mesin ---------- */
function denyut() {
  var lama = K.tahap, jenis = jenisBbm();
  try { K = JSON.parse(HP.keadaan()); } catch (x) { return; }
  var k = kini();
  Object.keys(K.nilai).forEach(function (id) {
    var n = K.nilai[id], w = k - n[1] / 1000, r = riwayat[id] || (riwayat[id] = []);
    if (n[0] !== null && (!r.length || w - r[r.length - 1][0] > 0.03)) { r.push([w, n[0]]); if (r.length > 900) r.splice(0, 200); }
  });
  if (K.seriSensor !== seriS) { seriS = K.seriSensor; muatSensor(); if (layar === 'sensor') gambarLayar(); else if (layar === 'dasbor') susunPapan(); }
  if (K.seriHasil !== seriH) { seriH = K.seriHasil; try { HASIL = JSON.parse(HP.hasil()); } catch (x) { HASIL = {}; } if (window.saatHasil) saatHasil(); }
  if (K.tahap !== lama) saatTahap(lama);
  if (jenisBbm() !== jenis && layar === 'dasbor') susunPapan(); // skala putaran mesinnya berbeda
  gambarKet(); gambarPeringatan(); simpanRingkas(); simpanVin();
  if (window.saatDenyut) saatDenyut();
}
function muatSensor() { URUT = JSON.parse(HP.sensor()); SENSOR = {}; URUT.forEach(function (s) { SENSOR[s.id] = s; }); }
function saatTahap(lama) {
  HP.layar(K.tahap !== 'putus' && K.tahap !== 'galat');
  if (K.tahap === 'aktif') { riwayat = {}; var p = HP.protokol(); if (ALAMAT && ALAMAT.indexOf('demo') !== 0 && p !== '0' && S.protokol[ALAMAT] !== p) { S.protokol[ALAMAT] = p; simpan('setelan', S); } }
  if (layar === 'dasbor') gambarAjak();
  if (window.saatTahapLayar) saatTahapLayar(lama);
}
var PROTO = ['', 'J1850 PWM', 'J1850 VPW', 'ISO 9141-2', 'KWP2000', 'KWP2000 fast', 'CAN 11/500', 'CAN 29/500', 'CAN 11/250', 'CAN 29/250'];
function ketTahap() {
  var p = K.pesan || '';
  switch (K.tahap) {
    case 'aktif': return ['hijau', /^(Mobil contoh|Demo car)/.test(K.adaptor) ? t('Mobil contoh', 'Demo car') : t('Tersambung', 'Connected')];
    case 'menyambung': return ['kuning', t('Menyambung…', 'Connecting…')];
    case 'menyiapkan': return ['kuning', t('Menyiapkan adaptor…', 'Setting up adapter…')];
    case 'mencari': return ['kuning', /^coba/.test(p) ? t('Mencoba ', 'Trying ') + PROTO[+p.slice(4)] : t('Mencari mobil…', 'Looking for the car…')];
    case 'tunggu': return ['kuning', mesinMenyala() ? t('Mobil tidak menjawab', 'Car not answering') : t('Putar kunci ke ON', 'Turn the key to ON')];
    case 'ulang': return ['merah', t('Menyambung ulang…', 'Reconnecting…')];
    case 'galat': return ['merah', t('Gagal tersambung', 'Connection failed')];
  }
  return ['', t('Belum tersambung', 'Not connected')];
}
/* Alternator yang mengisi menaikkan tegangan di atas 13,2 V, jadi mesin hidup bisa dikenali walau ECU bungkam. */
function mesinMenyala() { var v = nilai('BAT'); return v !== null && v >= 13.2; }
function sebab() {
  var p = { takTersambung: t('Adaptor tidak bisa dihubungi. Pastikan terpasang di soket OBD, lampunya menyala, dan tidak sedang dipakai aplikasi lain.', 'Could not reach the adapter. Check that it is plugged in, its light is on, and no other app is using it.'),
    bukanElm: t('Perangkat ini tersambung tetapi tidak menjawab sebagai ELM327. Pilih perangkat lain.', 'This device connected but does not answer as an ELM327. Choose another device.'),
    bisu: t('Adaptor berhenti menjawab. Cabut, tunggu 5 detik, lalu pasang lagi.', 'The adapter stopped answering. Unplug it, wait 5 seconds, and plug it back in.'),
    terputus: t('Sambungan ke adaptor terputus.', 'The adapter connection dropped.') };
  if (K.tahap === 'tunggu' && mesinMenyala()) return t('Mesin tampaknya menyala (', 'The engine seems to be running (') + ang(nilai('BAT'), 1) + ' V' + (K.paksa ? t('), tetapi ECU tidak membalas lewat protokol yang dipilih.', '), but the ECU does not reply on the chosen protocol.') : t('), tetapi ECU tidak membalas di semua protokol. Tutup aplikasi OBD lain, lalu coba pilih protokolnya sendiri.', '), but the ECU does not reply on any protocol. Close other OBD apps, then try choosing the protocol yourself.'));
  if (K.tahap === 'tunggu') return t('Putar kunci ke ON sampai lampu panel menyala. Mesin tidak perlu dinyalakan.', 'Turn the key to ON until the dashboard lights come on. The engine does not need to run.');
  return p[K.pesan] || '';
}
function gambarKet() {
  var k = ketTahap(); document.body.classList.toggle('sibuk', K.tahap !== 'aktif');
  $$('.ket').forEach(function (b) { var h = '<span class="titik ' + k[0] + '"></span>' + e(k[1]); if (b._h !== h) { b._h = h; b.innerHTML = h; } });
}
function gambarPeringatan() {
  var w = $('#peringatan'), a = (K.ingat || '').split(',').filter(Boolean)[0], s = '';
  if (a === 'suhu') s = t('Mesin terlalu panas: ', 'Engine overheating: ') + tulis('05', nilai('05')) + ' °C';
  if (a === 'aki') s = t('Aki tidak terisi: ', 'Battery not charging: ') + tulis('BAT', nilai('BAT')) + ' V';
  if (a === 'laju') s = t('Melewati batas ', 'Over the limit of ') + S.laju + ' km/h';
  if (a === 'rpm') s = t('Putaran mesin di atas ', 'Engine speed above ') + ang(S.rpm) + ' rpm';
  if (!s) { if (w) { w.remove(); susunPapan(); } return; }
  if (!w) { w = document.createElement('div'); w.id = 'peringatan'; w.setAttribute('role', 'alert'); $('#tengah').insertBefore(w, $('#isi')); w.innerHTML = i('awas') + e(s); susunPapan(); }
  s = i('awas') + e(s); if (w._h !== s) { w._h = s; w.innerHTML = s; }
}

/* ---------- Rangka dan navigasi ---------- */
var NAV = [['beranda', 'Beranda', 'Home'], ['dasbor', 'Dasbor', 'Gauges'], ['sensor', 'Sensor', 'Sensors'], ['kode', 'Kode', 'Codes'], ['jalan', 'Trip', 'Trips'], ['lain', 'Lainnya', 'More']];
function terapkan() {
  document.documentElement.lang = S.bahasa;
  var g = S.tema === 'gelap' || S.tema === 'auto' && HP.gelap();
  document.body.className = (g ? 'gelap ' : '') + (window.innerWidth > window.innerHeight ? 'rebah' : 'tegak');
  Meter.bacaWarna(); HP.warna(g);
  var B = S.mesin.bensin, D = S.mesin.solar;
  HP.setel(JSON.stringify({ bahasa: S.bahasa, bbm: S.bbm, bSilinder: +B.silinder || 1.6, bVe: +B.ve || 80, bKoreksi: +B.koreksi || 0, sSilinder: +D.silinder || 2, sTorsi: +D.torsi || 240, sTenaga: +D.tenaga || 100, sKoreksi: +D.koreksi || 0, suhu: +S.suhu || 0, laju: +S.laju || 0, rpm: +S.rpm || 0, aki: !!S.aki }));
}
function rangka() {
  $('#akar').innerHTML = '<div id="rangka"><div id="tengah"><div id="atas"></div><div id="isi"></div></div><div id="nav" role="tablist">' + NAV.map(function (n) {
    return '<button data-l="' + n[0] + '" role="tab">' + i(n[0]) + t(n[1], n[2]) + '</button>'; }).join('') + '</div></div>';
  $$('#nav button').forEach(function (b) { b.onclick = function () { ke(b.dataset.l); }; });
  ke(layar, sub);
}
function ke(l, s) {
  if (layar === 'jalan' && K.sprint && K.sprint.tahap !== 'mati' && (l !== 'jalan' || s !== 'sprint')) HP.sprint(false);
  layar = l; sub = s || ''; aturPapan = false;
  $$('#nav button').forEach(function (b) { b.className = b.dataset.l === l ? 'kini' : ''; b.setAttribute('aria-selected', b.dataset.l === l); });
  $('#tengah').className = l === 'dasbor' ? 'dasbor-atas' : '';
  window.saatDenyut = window.saatHasil = window.saatTahapLayar = null; $('#isi').innerHTML = ''; HP.pantau('');
  gambarLayar(); gambarKet(); gambarPeringatan();
}
function kepala(judul, kembali, aksi) {
  $('#atas').innerHTML = (kembali ? '<button class="ikonb" style="margin-left:-12px" aria-label="' + t('Kembali', 'Back') + '" id="balik">' + i('kembali') + '</button>' : '') + '<h1>' + e(judul) + '</h1>' + (aksi || '') + '<button class="ket"></button>';
  if (kembali) $('#balik').onclick = function () { kembali(); };
  $('#atas .ket').onclick = function () { ke('lain', 'adaptor'); };
}
function gambarLayar() { ({ beranda: layarBeranda, dasbor: layarDasbor, sensor: layarSensor, kode: layarKode, jalan: layarJalan, lain: layarLain })[layar](); gambarKet(); }
/* Tombol kembali Android: true bila sudah ditangani. */
function mundur() {
  if ($('#hud')) { tutupHud(); return true; }
  if ($('#tirai')) { tutupLembar(); return true; }
  if (aturPapan) { aturPapan = false; layarDasbor(); return true; }
  if (sub) { ke(layar); return true; }
  if (layar !== S.awal) { ke(S.awal); return true; }
  return false;
}
function kabar(s) { var k = $('#kabar') || document.body.appendChild(Object.assign(document.createElement('div'), { id: 'kabar' })); k.innerHTML = '<div role="status">' + e(s) + '</div>'; clearTimeout(kabar.t); kabar.t = setTimeout(function () { k.innerHTML = ''; }, 3600); }
function lembar(isi) {
  tutupLembar(); var d = document.createElement('div'); d.id = 'tirai'; d.innerHTML = '<div class="lembar" role="dialog">' + isi + '</div>';
  d.onclick = function (x) { if (x.target === d) tutupLembar(); }; document.body.appendChild(d); return d.firstChild;
}
function tutupLembar() { var d = $('#tirai'); if (d) d.remove(); }
function tanya(judul, isi, ya, bahaya, lanjut) {
  var d = lembar('<h2>' + e(judul) + '</h2>' + isi + '<div class="deret rata" style="margin-top:18px"><button class="tb dua" id="tdk">' + t('Batal', 'Cancel') + '</button><button class="tb ' + (bahaya ? 'bahaya' : '') + '" id="ya">' + e(ya) + '</button></div>');
  $('#tdk', d).onclick = tutupLembar; $('#ya', d).onclick = function () { tutupLembar(); lanjut(); };
}

/* ---------- Dasbor ---------- */
var PAPAN = baca('papan', null) || [
  [{ id: '0D', j: 'jarum', b: 1 }, { id: '0C', j: 'jarum', b: 1 }, { id: '05', j: 'angka' }, { id: 'BAT', j: 'angka' }, { id: 'KMT', j: 'angka' }, { id: 'KML', j: 'angka' }],
  [{ id: '0C', j: 'grafik', b: 1 }, { id: '04', j: 'jarum', b: 1 }, { id: '11', j: 'angka' }, { id: '0F', j: 'angka' }, { id: '0B', j: 'angka' }, { id: '0E', j: 'angka' }]
];
/* Susunan yang sudah diubah sebelum 0.1.1: tambahkan alat ukur baru sekali saja. */
if (!S.kmt) { S.kmt = 1; if (!PAPAN.some(function (p) { return p.some(function (w) { return w.id === 'KMT'; }); })) { PAPAN[0].push({ id: 'KMT', j: 'angka' }); simpan('papan', PAPAN); } simpan('setelan', S); }
var hal = 0, aturPapan = false, tampil = {}, susunan = [];
function simpanPapan() { simpan('papan', PAPAN); }
function layarDasbor() {
  kepala(aturPapan ? t('Atur dasbor', 'Edit gauges') : 'PY-OBD', null,
    aturPapan ? '<button class="ikonb" id="tb" aria-label="' + t('Tambah alat ukur', 'Add gauge') + '">' + i('tambah') + '</button><button class="ikonb" id="sl" style="color:var(--aksen)" aria-label="' + t('Selesai', 'Done') + '">' + i('selesai') + '</button>'
      : '<div id="hal"></div><button class="ikonb" id="hd" aria-label="HUD">' + i('hud') + '</button><button class="ikonb" id="at" aria-label="' + t('Atur dasbor', 'Edit gauges') + '">' + i('atur') + '</button>');
  if (aturPapan) { $('#tb').onclick = function () { pilihSensor(t('Tambah alat ukur', 'Add gauge'), function (id) { PAPAN[hal].push({ id: id, j: 'angka' }); simpanPapan(); susunPapan(); }); }; $('#sl').onclick = function () { aturPapan = false; layarDasbor(); }; $('#atas .ket').style.display = 'none'; }
  else {
    $('#hal').innerHTML = PAPAN.map(function (x, n) { return '<button aria-label="' + t('Halaman ', 'Page ') + (n + 1) + '" class="' + (n === hal ? 'kini' : '') + '"></button>'; }).join('');
    $$('#hal button').forEach(function (b, n) { b.onclick = function () { hal = n; layarDasbor(); }; });
    $('#hd').onclick = bukaHud; $('#at').onclick = function () { aturPapan = true; layarDasbor(); };
  }
  $('#isi').innerHTML = '<div id="papan"><div class="kisi"></div></div>';
  geser($('#papan')); susunPapan(); gambarAjak(); gambarKet(); gambarPeringatan();
}
function geser(d) {
  var x0, y0; d.ontouchstart = function (x) { x0 = x.touches[0].clientX; y0 = x.touches[0].clientY; };
  d.ontouchend = function (x) { var dx = x.changedTouches[0].clientX - x0, dy = x.changedTouches[0].clientY - y0; if (aturPapan || Math.abs(dx) < 70 || Math.abs(dy) > Math.abs(dx) * 0.6) return; var n = hal + (dx < 0 ? 1 : -1); if (n >= 0 && n < PAPAN.length) { hal = n; layarDasbor(); } };
}
/* Menempatkan alat ukur: besar = 2x2, kecil = 1x1. Mencari jumlah kolom yang membuat semuanya muat sebesar mungkin. */
function tata(isi, kol) {
  var penuh = {}, r = [], baris = 0;
  function kosong(x, y, n) { for (var a = 0; a < n; a++) for (var b = 0; b < n; b++) if (x + a >= kol || penuh[(x + a) + ',' + (y + b)]) return false; return true; }
  isi.forEach(function (w) {
    var n = w.b ? 2 : 1;
    for (var y = 0; ; y++) { for (var x = 0; x < kol; x++) if (kosong(x, y, n)) { for (var a = 0; a < n; a++) for (var b = 0; b < n; b++) penuh[(x + a) + ',' + (y + b)] = 1; r.push([x, y, n]); baris = Math.max(baris, y + n); return; } }
  });
  return { r: r, baris: baris };
}
function susunPapan() {
  var k = $('.kisi'); if (!k || layar !== 'dasbor') return;
  var P = $('#papan'), W = P.clientWidth - 16, H = P.clientHeight - 8, isi = PAPAN[hal] || [], pilih = null;
  if (!isi.length) { k.innerHTML = '<p class="redup" style="padding:40px 16px;text-align:center">' + t('Halaman ini kosong. Ketuk ikon pensil untuk menambah alat ukur.', 'This page is empty. Tap the pencil to add a gauge.') + '</p>'; susunan = []; HP.pantau(''); return; }
  for (var c = 2; c <= 10; c++) {
    var d = tata(isi, c), sel = Math.min(W / c, H / d.baris), lw = W / c, lh = Math.min(H / d.baris, lw * (W < H ? 1.3 : 1.15));
    if (!pilih || sel > pilih.sel + 1) pilih = { sel: sel, d: d, c: c, w: Math.min(lw, lh * 1.7), h: lh };
  }
  // Di layar potret boleh digulir, asal alat ukur tidak mengecil sampai sulit dibaca.
  if (pilih.h < 118 && W < H) { var dd = tata(isi, 2); pilih = { d: dd, c: 2, w: W / 2, h: Math.min(W / 2, 150) }; }
  k.style.width = pilih.c * pilih.w + 'px'; k.style.height = pilih.d.baris * pilih.h + 'px';
  var sisa = H - pilih.d.baris * pilih.h; k.style.marginTop = sisa > 0 && W > H ? Math.floor(sisa / 2) + 'px' : '0';
  k.innerHTML = isi.map(function (w, n) { var p = pilih.d.r[n]; return '<div class="alat ' + w.j + (aturPapan ? ' pilih' : '') + '" data-n="' + n + '" style="left:' + p[0] * pilih.w + 'px;top:' + p[1] * pilih.h + 'px;width:' + p[2] * pilih.w + 'px;height:' + p[2] * pilih.h + 'px"><div><canvas></canvas></div></div>'; }).join('');
  susunan = $$('canvas', k).map(function (cv, n) { return { cv: cv, w: isi[n], p: parameter(isi[n].id) }; });
  $$('.alat', k).forEach(function (a) { a.onclick = function () { var n = +a.dataset.n; if (aturPapan) aturAlat(n); else if (punya(isi[n].id)) rincian(isi[n].id); }; });
  HP.pantau(isi.map(function (w) { return w.id; }).join(','));
  terakhirGambar = 0;
}
function aturAlat(n) {
  var w = PAPAN[hal][n], jenis = [['jarum', 'Jarum', 'Dial'], ['angka', 'Angka', 'Number'], ['grafik', 'Grafik', 'Graph']];
  var d = lembar('<h2>' + e(parameter(w.id).nama) + '</h2><div class="pilihan" id="jn">' + jenis.map(function (x) { return '<button data-j="' + x[0] + '" class="' + (w.j === x[0] ? 'kini' : '') + '">' + t(x[1], x[2]) + '</button>'; }).join('') + '</div><div class="pilihan" id="uk" style="margin-top:10px"><button data-b="0" class="' + (w.b ? '' : 'kini') + '">' + t('Kecil', 'Small') + '</button><button data-b="1" class="' + (w.b ? 'kini' : '') + '">' + t('Besar', 'Large') + '</button></div><div class="deret rata" style="margin-top:10px"><button class="tb dua" id="kr">' + t('Geser ke depan', 'Move earlier') + '</button><button class="tb dua" id="kn">' + t('Geser ke belakang', 'Move later') + '</button></div><div class="deret rata" style="margin-top:0"><button class="tb dua" id="gs">' + t('Ganti sensor', 'Change sensor') + '</button><button class="tb bahaya" id="hp">' + t('Hapus', 'Remove') + '</button></div>');
  function ok() { simpanPapan(); susunPapan(); }
  $$('#jn button', d).forEach(function (b) { b.onclick = function () { w.j = b.dataset.j; ok(); aturAlat(n); }; });
  $$('#uk button', d).forEach(function (b) { b.onclick = function () { w.b = +b.dataset.b; ok(); aturAlat(n); }; });
  function pindah(a) { var m = n + a, P = PAPAN[hal]; if (m < 0 || m >= P.length) return; P.splice(n, 1); P.splice(m, 0, w); ok(); aturAlat(m); }
  $('#kr', d).onclick = function () { pindah(-1); }; $('#kn', d).onclick = function () { pindah(1); };
  $('#gs', d).onclick = function () { pilihSensor(t('Ganti sensor', 'Change sensor'), function (id) { w.id = id; ok(); }); };
  $('#hp', d).onclick = function () { PAPAN[hal].splice(n, 1); ok(); tutupLembar(); };
}
function pilihSensor(judul, lanjut) {
  var kenal = URUT.some(function (s) { return s.ada && s.id !== 'BAT'; });
  var l = URUT.filter(function (s) { return !kenal || s.ada; });
  var d = lembar('<h2>' + e(judul) + '</h2>' + (kenal ? '' : '<p class="redup kecil">' + t('Mobil belum tersambung, jadi semua sensor ditampilkan. Tidak semuanya ada di mobil Anda.', 'The car is not connected, so every sensor is listed. Your car may not have them all.') + '</p>') + '<div style="margin:0 -18px">' + l.map(function (s) { return '<button class="baris" data-id="' + s.id + '"><span>' + e(t(s.nama, s.name)) + '</span><span class="redup">' + e(satuan(s.id)) + '</span></button>'; }).join('') + '</div>');
  $$('.baris', d).forEach(function (b) { b.onclick = function () { tutupLembar(); lanjut(b.dataset.id); }; });
}
function gambarAjak() {
  var a = $('#ajak'), perlu = layar === 'dasbor' && !aturPapan && (K.tahap === 'putus' || K.tahap === 'galat' || K.tahap === 'tunggu' || K.tahap === 'ulang');
  if (!perlu) { if (a) a.remove(); return; }
  if (!a) { a = document.createElement('div'); a.id = 'ajak'; $('#isi').appendChild(a); }
  var ada = S.adaptor, h;
  if (K.tahap === 'putus') h = '<h2>' + (ada ? t('Siap menyambung ke ', 'Ready to connect to ') + e(ada.nama) : t('Sambungkan ke mobil', 'Connect to your car')) + '</h2><p class="redup">' + (ada ? t('Pasang adaptor di soket OBD dan putar kontak ke ON.', 'Plug the adapter in and turn the ignition on.') + (nilai('KMT') ? '</p><p><b>' + t('Konsumsi terakhir: 1 liter = ', 'Latest economy: 1 litre = ') + ang(nilai('KMT'), 1) + ' km</b>' : '') : t('Anda perlu adaptor ELM327 yang terpasang di soket OBD mobil.', 'You need an ELM327 adapter plugged into the car’s OBD socket.')) + '</p><div class="deret" style="margin-top:12px"><button class="tb" id="a1">' + (ada ? t('Sambungkan', 'Connect') : t('Pilih adaptor', 'Choose adapter')) + '</button><button class="tb dua" id="a2">' + t('Coba tanpa mobil', 'Try without a car') + '</button></div>';
  else h = '<h2>' + e(ketTahap()[1]) + '</h2><p class="redup">' + e(sebab()) + '</p><div class="deret" style="margin-top:12px">' + (K.tahap === 'galat' ? '<button class="tb" id="a1">' + t('Coba lagi', 'Try again') + '</button>' : '') + '<button class="tb dua" id="a3">' + t('Pilih adaptor lain', 'Choose another adapter') + '</button></div>';
  a.innerHTML = h;
  if ($('#a1')) $('#a1').onclick = function () { if (S.adaptor) sambungkan(S.adaptor); else ke('lain', 'adaptor'); };
  if ($('#a2')) $('#a2').onclick = function () { demo(); };
  if ($('#a3')) $('#a3').onclick = function () { ke('lain', 'adaptor'); };
}
var ALAMAT = '';
function sambungkan(a) { ALAMAT = a.alamat; if (a.jenis !== 'demo') { S.adaptor = a; simpan('setelan', S); } HP.sambung(a.jenis, a.nama, a.alamat, S.paksa && a.jenis !== 'demo' ? 'P' + S.paksa : S.protokol[a.alamat] || '0'); setTimeout(denyut, 60); }
function demo(solar) { sambungkan({ jenis: 'demo', nama: t('Mobil contoh', 'Demo car') + (solar ? t(' solar', ', diesel') : t(' bensin', ', petrol')), alamat: solar ? 'demo-solar' : 'demo' }); }

/* ---------- Gambar bergerak ---------- */
var terakhirGambar = 0;
function bingkai(ts) {
  requestAnimationFrame(bingkai);
  if (ts - terakhirGambar < 31) return; // 30 gambar per detik cukup dan ringan di head unit
  var dt = Math.min(0.2, (ts - terakhirGambar) / 1000), paksa = !terakhirGambar; terakhirGambar = ts;
  if ($('#hud')) { gambarHud(dt); return; }
  if (layar === 'beranda') { gerakMobil(dt); return; }
  if (layar !== 'dasbor') return;
  susunan.forEach(function (g) {
    var v = nilai(g.w.id), sasar = v === null ? null : ubah(g.w.id, v);
    var l = tampil[g.w.id], m;
    if (sasar === null) m = null; else if (l === null || l === undefined) m = sasar; else m = l + (sasar - l) * (1 - Math.exp(-dt * 16));
    if (m !== null && Math.abs(m - sasar) < (g.p.maks - g.p.min) * 0.0004) m = sasar;
    g.baru = m;
    var teks = v === null ? (K.tahap === 'aktif' && !punya(g.w.id) ? '×' : '–') : tulis(g.w.id, v), st = status(g.w.id, v);
    var kunci = m + teks + st + (g.w.j === 'grafik' ? ts : '');
    if (!paksa && g.kunci === kunci) return;
    g.kunci = kunci;
    Meter.gambar(g.cv, g.w.j, g.p, m, teks, st, (riwayat[g.w.id] || []).map(function (x) { return [x[0], ubah(g.w.id, x[1])]; }), kini());
  });
  susunan.forEach(function (g) { tampil[g.w.id] = g.baru; });
}

/* ---------- HUD: dipantulkan di kaca depan, jadi gambarnya dibalik ---------- */
function bukaHud() {
  var d = document.createElement('div'); d.id = 'hud'; d.innerHTML = '<canvas></canvas>'; d.dataset.b = S.hudBiasa ? '' : '1'; document.body.appendChild(d);
  HP.penuh(true); HP.pantau('0D,0C,05,KML'); kabar(t('Ketuk untuk membalik gambar, tombol kembali untuk keluar', 'Tap to flip, back button to exit'));
  d.onclick = function () { d.dataset.b = d.dataset.b ? '' : '1'; S.hudBiasa = !d.dataset.b; simpan('setelan', S); };
}
function tutupHud() { $('#hud').remove(); HP.penuh(false); susunPapan(); }
function gambarHud() {
  var d = $('#hud'), k = Meter.siap($('canvas', d)), c = k.c, w = k.w, h = k.h;
  c.save(); if (d.dataset.b) { c.translate(w, 0); c.scale(-1, 1); }
  c.textAlign = 'center'; c.textBaseline = 'alphabetic';
  var v = nilai('0D'), r = nilai('0C'), s = nilai('05'), lw = Math.min(w * 0.92, h * 1.7), x0 = (w - lw) / 2;
  c.fillStyle = S.laju && v >= S.laju ? '#ff5a4d' : '#d6ffe6'; c.font = Meter.huruf(Math.min(h * 0.56, lw * 0.44), 700); c.fillText(ang(v), w / 2, h * 0.5 + Math.min(h * 0.2, lw * 0.15));
  c.font = Meter.huruf(lw * 0.045, 500); c.fillStyle = '#7fb897'; c.fillText('km/h', w / 2, h * 0.5 + Math.min(h * 0.2, lw * 0.15) + lw * 0.065);
  var n = 28, y = h * 0.1, t1 = lw / n;
  for (var q = 0; q < n; q++) { var R = q / n * M().maksRpm; c.fillStyle = r !== null && r > R ? (R >= M().merahRpm ? '#ff5a4d' : R >= M().merahRpm * 0.88 ? '#f4c033' : '#43cf72') : '#16211b'; c.fillRect(x0 + q * t1, y, t1 * 0.72, h * 0.06); }
  c.font = Meter.huruf(lw * 0.05, 600); c.textAlign = 'left'; var st = status('05', s); c.fillStyle = st ? (st === 'merah' ? '#ff5a4d' : '#f4c033') : '#7fb897'; c.fillText(ang(s) + ' °C', x0, h * 0.94);
  c.textAlign = 'right'; c.fillStyle = '#7fb897'; c.fillText(tulis('KML', nilai('KML')) + ' ' + satuan('KML'), x0 + lw, h * 0.94); c.restore();
}
