/* Arti kode kerusakan baku SAE J2012, ditulis sendiri dalam dua bahasa. Kode khusus pabrikan (P1xxx dst.) tidak ditebak. */
var KODE = (function () {
  var k = {};
  function s(teks) { teks.trim().split('\n').forEach(function (b) { var p = b.trim().split('|'); if (p.length === 3) k[p[0]] = [p[1], p[2]]; }); }
  function no(h, n) { return h + ('000' + n).slice(-(5 - h.length)); }
  /* Keluarga rangkaian: umum, jangkauan, rendah, tinggi, putus-putus */
  function rangkaian(awal, id, en, n) {
    var i = ['rangkaian bermasalah', 'nilai di luar jangkauan wajar', 'sinyal terlalu rendah', 'sinyal terlalu tinggi', 'sinyal putus-putus'];
    var g = ['circuit malfunction', 'range/performance', 'circuit low', 'circuit high', 'circuit intermittent'];
    for (var x = 0; x < (n || 5); x++) k[no('P0', awal + x)] = [id + ': ' + i[x], en + ': ' + g[x]];
  }
  rangkaian(100, 'Sensor aliran udara (MAF)', 'Mass air flow sensor');
  rangkaian(105, 'Sensor tekanan manifold (MAP)', 'Manifold pressure sensor');
  rangkaian(110, 'Sensor suhu udara masuk', 'Intake air temperature sensor');
  rangkaian(115, 'Sensor suhu air radiator', 'Coolant temperature sensor');
  rangkaian(120, 'Sensor posisi gas A', 'Throttle/pedal position sensor A');
  rangkaian(180, 'Sensor suhu BBM A', 'Fuel temperature sensor A');
  rangkaian(190, 'Sensor tekanan rel BBM', 'Fuel rail pressure sensor');
  rangkaian(220, 'Sensor posisi gas B', 'Throttle/pedal position sensor B');
  rangkaian(225, 'Sensor posisi gas C', 'Throttle/pedal position sensor C');
  rangkaian(235, 'Sensor tekanan turbo A', 'Turbo boost sensor A', 4);
  rangkaian(325, 'Sensor ketukan (knock) 1, bank 1', 'Knock sensor 1, bank 1');
  rangkaian(330, 'Sensor ketukan (knock) 2, bank 2', 'Knock sensor 2, bank 2');
  rangkaian(335, 'Sensor putaran kruk as (CKP)', 'Crankshaft position sensor A');
  rangkaian(340, 'Sensor poros bubungan (CMP), bank 1', 'Camshaft position sensor A, bank 1');
  rangkaian(345, 'Sensor poros bubungan (CMP), bank 2', 'Camshaft position sensor A, bank 2');
  rangkaian(460, 'Sensor isi tangki', 'Fuel level sensor');
  rangkaian(500, 'Sensor kecepatan kendaraan', 'Vehicle speed sensor', 4);
  rangkaian(520, 'Sensor tekanan oli', 'Oil pressure sensor', 4);
  rangkaian(710, 'Sensor suhu oli transmisi', 'Transmission fluid temperature sensor');

  [[130, 1, 1], [136, 1, 2], [142, 1, 3], [150, 2, 1], [156, 2, 2], [162, 2, 3]].forEach(function (o) {
    var i = ['rangkaian bermasalah', 'tegangan rendah', 'tegangan tinggi', 'respons lambat', 'tidak ada aktivitas', 'pemanas bermasalah'];
    var g = ['circuit malfunction', 'low voltage', 'high voltage', 'slow response', 'no activity', 'heater circuit'];
    i.forEach(function (x, n) { k[no('P0', o[0] + n)] = ['Sensor O2 bank ' + o[1] + ' sensor ' + o[2] + ': ' + x, 'O2 sensor bank ' + o[1] + ' sensor ' + o[2] + ': ' + g[n]]; });
  });
  [[30, 1, 1], [36, 1, 2], [50, 2, 1], [56, 2, 2]].forEach(function (o) {
    ['rangkaian bermasalah', 'sinyal rendah', 'sinyal tinggi'].forEach(function (x, n) {
      k[no('P0', o[0] + n)] = ['Pemanas sensor O2 bank ' + o[1] + ' sensor ' + o[2] + ': ' + x, 'O2 heater control bank ' + o[1] + ' sensor ' + o[2] + ': ' + ['circuit', 'circuit low', 'circuit high'][n]];
    });
  });
  for (var n = 1; n <= 8; n++) {
    k[no('P0', 200 + n)] = ['Injektor silinder ' + n + ': rangkaian bermasalah', 'Injector circuit, cylinder ' + n];
    k[no('P0', 300 + n)] = ['Silinder ' + n + ' gagal pembakaran (misfire)', 'Cylinder ' + n + ' misfire detected'];
    k[no('P0', 350 + n)] = ['Koil pengapian ' + n + ': rangkaian bermasalah', 'Ignition coil ' + n + ' circuit'];
    k[no('P0', 258 + 3 * n)] = ['Injektor silinder ' + n + ': sinyal rendah', 'Cylinder ' + n + ' injector circuit low'];
    k[no('P0', 259 + 3 * n)] = ['Injektor silinder ' + n + ': sinyal tinggi', 'Cylinder ' + n + ' injector circuit high'];
    k[no('P0', 260 + 3 * n)] = ['Silinder ' + n + ': sumbangan tenaga tidak seimbang', 'Cylinder ' + n + ' contribution/balance'];
    k[no('P0', 670 + n)] = ['Busi pijar silinder ' + n + ': rangkaian bermasalah', 'Glow plug circuit, cylinder ' + n];
    if (n <= 5) k[no('P0', 730 + n)] = ['Rasio gigi ' + n + ' tidak tepat', 'Gear ' + n + ' incorrect ratio'];
  }
  s(`
P0010|Aktuator katup variabel masuk, bank 1: rangkaian|Intake camshaft actuator circuit, bank 1
P0011|Katup variabel masuk bank 1 terlalu maju|Intake camshaft timing over-advanced, bank 1
P0012|Katup variabel masuk bank 1 terlalu mundur|Intake camshaft timing over-retarded, bank 1
P0013|Aktuator katup variabel buang, bank 1: rangkaian|Exhaust camshaft actuator circuit, bank 1
P0014|Katup variabel buang bank 1 terlalu maju|Exhaust camshaft timing over-advanced, bank 1
P0015|Katup variabel buang bank 1 terlalu mundur|Exhaust camshaft timing over-retarded, bank 1
P0016|Posisi kruk as dan poros bubungan tidak selaras, bank 1 sensor A|Crankshaft/camshaft correlation, bank 1 sensor A
P0017|Posisi kruk as dan poros bubungan tidak selaras, bank 1 sensor B|Crankshaft/camshaft correlation, bank 1 sensor B
P0018|Posisi kruk as dan poros bubungan tidak selaras, bank 2 sensor A|Crankshaft/camshaft correlation, bank 2 sensor A
P0019|Posisi kruk as dan poros bubungan tidak selaras, bank 2 sensor B|Crankshaft/camshaft correlation, bank 2 sensor B
P0020|Aktuator katup variabel masuk, bank 2: rangkaian|Intake camshaft actuator circuit, bank 2
P0021|Katup variabel masuk bank 2 terlalu maju|Intake camshaft timing over-advanced, bank 2
P0022|Katup variabel masuk bank 2 terlalu mundur|Intake camshaft timing over-retarded, bank 2
P0033|Katup bypass turbo: rangkaian|Turbo bypass valve control circuit
P0034|Katup bypass turbo: sinyal rendah|Turbo bypass valve control circuit low
P0035|Katup bypass turbo: sinyal tinggi|Turbo bypass valve control circuit high
P0045|Kendali tekanan turbo: rangkaian terbuka|Turbo boost control circuit open
P0046|Kendali tekanan turbo: di luar jangkauan|Turbo boost control range/performance
P0047|Kendali tekanan turbo: sinyal rendah|Turbo boost control circuit low
P0048|Kendali tekanan turbo: sinyal tinggi|Turbo boost control circuit high
P0068|Sensor MAP/MAF tidak cocok dengan bukaan gas|MAP/MAF and throttle position correlation
P0069|Tekanan manifold tidak cocok dengan tekanan udara luar|Manifold and barometric pressure correlation
P0087|Tekanan rel BBM terlalu rendah|Fuel rail pressure too low
P0088|Tekanan rel BBM terlalu tinggi|Fuel rail pressure too high
P0089|Pengatur tekanan BBM tidak bekerja semestinya|Fuel pressure regulator performance
P0090|Pengatur tekanan BBM: rangkaian|Fuel pressure regulator control circuit
P0091|Pengatur tekanan BBM: sinyal rendah|Fuel pressure regulator control circuit low
P0092|Pengatur tekanan BBM: sinyal tinggi|Fuel pressure regulator control circuit high
P0093|Kebocoran besar di sistem BBM|Large fuel system leak
P0125|Air radiator kurang panas untuk kendali campuran BBM|Insufficient coolant temperature for closed loop
P0128|Mesin terlalu lama dingin, biasanya termostat macet terbuka|Coolant below thermostat regulating temperature
P0170|Trim BBM bank 1 bermasalah|Fuel trim malfunction, bank 1
P0171|Campuran terlalu miskin (kurang BBM), bank 1|System too lean, bank 1
P0172|Campuran terlalu kaya (kelebihan BBM), bank 1|System too rich, bank 1
P0173|Trim BBM bank 2 bermasalah|Fuel trim malfunction, bank 2
P0174|Campuran terlalu miskin (kurang BBM), bank 2|System too lean, bank 2
P0175|Campuran terlalu kaya (kelebihan BBM), bank 2|System too rich, bank 2
P0200|Rangkaian injektor bermasalah|Injector circuit malfunction
P0217|Mesin terlalu panas|Engine overtemperature condition
P0219|Putaran mesin melewati batas|Engine overspeed condition
P0230|Pompa BBM: rangkaian utama|Fuel pump primary circuit
P0231|Pompa BBM: sinyal rendah|Fuel pump secondary circuit low
P0232|Pompa BBM: sinyal tinggi|Fuel pump secondary circuit high
P0234|Tekanan turbo berlebih|Turbo overboost condition
P0243|Solenoid wastegate A: rangkaian|Wastegate solenoid A circuit
P0244|Solenoid wastegate A: di luar jangkauan|Wastegate solenoid A range/performance
P0245|Solenoid wastegate A: sinyal rendah|Wastegate solenoid A low
P0246|Solenoid wastegate A: sinyal tinggi|Wastegate solenoid A high
P0299|Tekanan turbo kurang|Turbo underboost condition
P0300|Gagal pembakaran acak di beberapa silinder|Random/multiple cylinder misfire detected
P0315|Variasi putaran kruk as belum dipelajari ECU|Crankshaft position variation not learned
P0350|Koil pengapian: rangkaian bermasalah|Ignition coil circuit
P0380|Busi pijar/pemanas: rangkaian A|Glow plug/heater circuit A
P0381|Lampu indikator busi pijar: rangkaian|Glow plug indicator circuit
P0400|Aliran EGR bermasalah|EGR flow malfunction
P0401|Aliran EGR kurang|EGR flow insufficient
P0402|Aliran EGR berlebih|EGR flow excessive
P0403|Kendali EGR: rangkaian|EGR control circuit
P0404|Kendali EGR: di luar jangkauan|EGR control range/performance
P0405|Sensor EGR A: sinyal rendah|EGR sensor A circuit low
P0406|Sensor EGR A: sinyal tinggi|EGR sensor A circuit high
P0410|Sistem udara sekunder bermasalah|Secondary air injection system
P0411|Aliran udara sekunder tidak tepat|Secondary air injection incorrect flow
P0412|Katup udara sekunder A: rangkaian|Secondary air valve A circuit
P0420|Kerja katalis di bawah batas, bank 1|Catalyst efficiency below threshold, bank 1
P0421|Kerja katalis pemanasan di bawah batas, bank 1|Warm-up catalyst efficiency below threshold, bank 1
P0430|Kerja katalis di bawah batas, bank 2|Catalyst efficiency below threshold, bank 2
P0431|Kerja katalis pemanasan di bawah batas, bank 2|Warm-up catalyst efficiency below threshold, bank 2
P0440|Sistem uap BBM (EVAP) bermasalah|EVAP system malfunction
P0441|Aliran pembuangan uap BBM tidak tepat|EVAP incorrect purge flow
P0442|Kebocoran kecil di sistem uap BBM|EVAP small leak detected
P0443|Katup purge uap BBM: rangkaian|EVAP purge valve circuit
P0444|Katup purge uap BBM: rangkaian terbuka|EVAP purge valve circuit open
P0445|Katup purge uap BBM: hubung singkat|EVAP purge valve circuit shorted
P0446|Ventilasi uap BBM: rangkaian|EVAP vent control circuit
P0450|Sensor tekanan uap BBM: rangkaian|EVAP pressure sensor circuit
P0451|Sensor tekanan uap BBM: di luar jangkauan|EVAP pressure sensor range/performance
P0452|Sensor tekanan uap BBM: sinyal rendah|EVAP pressure sensor low
P0453|Sensor tekanan uap BBM: sinyal tinggi|EVAP pressure sensor high
P0455|Kebocoran besar di sistem uap BBM|EVAP large leak detected
P0456|Kebocoran sangat kecil di sistem uap BBM|EVAP very small leak detected
P0457|Uap BBM bocor, periksa tutup tangki|EVAP leak detected, check fuel cap
P0470|Sensor tekanan gas buang: rangkaian|Exhaust pressure sensor circuit
P0480|Kipas radiator 1: rangkaian kendali|Cooling fan 1 control circuit
P0481|Kipas radiator 2: rangkaian kendali|Cooling fan 2 control circuit
P0482|Kipas radiator 3: rangkaian kendali|Cooling fan 3 control circuit
P0505|Kendali putaran langsam bermasalah|Idle control system malfunction
P0506|Putaran langsam terlalu rendah|Idle speed lower than expected
P0507|Putaran langsam terlalu tinggi|Idle speed higher than expected
P0513|Kunci immobilizer tidak dikenali|Incorrect immobilizer key
P0524|Tekanan oli mesin terlalu rendah|Engine oil pressure too low
P0530|Sensor tekanan freon AC: rangkaian|A/C refrigerant pressure sensor circuit
P0544|Sensor suhu gas buang bank 1 sensor 1: rangkaian|Exhaust gas temperature sensor circuit, bank 1 sensor 1
P0560|Tegangan listrik mobil bermasalah|System voltage malfunction
P0561|Tegangan listrik mobil tidak stabil|System voltage unstable
P0562|Tegangan listrik mobil rendah|System voltage low
P0563|Tegangan listrik mobil tinggi|System voltage high
P0571|Sakelar rem A: rangkaian|Brake switch A circuit
P0600|Komunikasi serial antarmodul bermasalah|Serial communication link
P0601|Memori ECU: kesalahan checksum|Control module memory checksum error
P0602|ECU belum diprogram dengan benar|Control module programming error
P0603|Memori tetap ECU (KAM) bermasalah|Control module keep-alive memory error
P0604|RAM ECU bermasalah|Control module RAM error
P0605|ROM ECU bermasalah|Control module ROM error
P0606|Prosesor ECU bermasalah|Control module processor fault
P0607|Kinerja ECU bermasalah|Control module performance
P0615|Relai starter: rangkaian|Starter relay circuit
P0620|Kendali alternator: rangkaian|Generator control circuit
P0627|Kendali pompa BBM A: rangkaian terbuka|Fuel pump A control circuit open
P0638|Aktuator gas elektronik: di luar jangkauan, bank 1|Throttle actuator control range/performance, bank 1
P0641|Tegangan acuan sensor A: rangkaian terbuka|Sensor reference voltage A circuit open
P0650|Lampu cek mesin: rangkaian|Check engine lamp control circuit
P0651|Tegangan acuan sensor B: rangkaian terbuka|Sensor reference voltage B circuit open
P0670|Modul busi pijar: rangkaian|Glow plug module control circuit
P0685|Relai daya ECU: rangkaian terbuka|ECM power relay control circuit open
P0700|Modul transmisi melaporkan gangguan; baca kode transmisi|Transmission control system reports a fault
P0703|Sakelar rem B: rangkaian|Brake switch B circuit
P0705|Sensor posisi tuas transmisi (PRNDL): rangkaian|Transmission range sensor circuit
P0715|Sensor putaran masuk transmisi: rangkaian|Transmission input speed sensor circuit
P0720|Sensor putaran keluar transmisi: rangkaian|Transmission output speed sensor circuit
P0725|Sinyal putaran mesin ke transmisi: rangkaian|Engine speed input circuit
P0730|Rasio gigi tidak tepat|Incorrect gear ratio
P0736|Rasio gigi mundur tidak tepat|Reverse incorrect ratio
P0740|Kopling torque converter: rangkaian|Torque converter clutch circuit
P0741|Kopling torque converter tidak mengunci|Torque converter clutch performance or stuck off
P0742|Kopling torque converter macet mengunci|Torque converter clutch stuck on
P0743|Kopling torque converter: kelistrikan|Torque converter clutch circuit electrical
P0745|Solenoid tekanan transmisi A bermasalah|Pressure control solenoid A
P0750|Solenoid pindah gigi A bermasalah|Shift solenoid A
P0755|Solenoid pindah gigi B bermasalah|Shift solenoid B
P0760|Solenoid pindah gigi C bermasalah|Shift solenoid C
P0765|Solenoid pindah gigi D bermasalah|Shift solenoid D
P0770|Solenoid pindah gigi E bermasalah|Shift solenoid E
P2002|Kerja filter partikel (DPF/FAP) di bawah batas, bank 1|Particulate filter efficiency below threshold, bank 1
P2096|Trim BBM setelah katalis terlalu miskin, bank 1|Post catalyst fuel trim too lean, bank 1
P2097|Trim BBM setelah katalis terlalu kaya, bank 1|Post catalyst fuel trim too rich, bank 1
P2100|Motor gas elektronik: rangkaian terbuka|Throttle actuator motor circuit open
P2101|Motor gas elektronik: di luar jangkauan|Throttle actuator motor range/performance
P2106|Tenaga dibatasi paksa oleh sistem gas elektronik|Throttle actuator: forced limited power
P2111|Gas elektronik macet terbuka|Throttle actuator stuck open
P2112|Gas elektronik macet tertutup|Throttle actuator stuck closed
P2119|Rumah katup gas: di luar jangkauan|Throttle body range/performance
P2122|Sensor pedal gas D: sinyal rendah|Pedal position sensor D low
P2123|Sensor pedal gas D: sinyal tinggi|Pedal position sensor D high
P2127|Sensor pedal gas E: sinyal rendah|Pedal position sensor E low
P2128|Sensor pedal gas E: sinyal tinggi|Pedal position sensor E high
P2135|Dua sensor posisi gas tidak cocok (A/B)|Throttle position A/B voltage correlation
P2138|Dua sensor pedal gas tidak cocok (D/E)|Pedal position D/E voltage correlation
P2177|Campuran terlalu miskin di atas langsam, bank 1|System too lean off idle, bank 1
P2178|Campuran terlalu kaya di atas langsam, bank 1|System too rich off idle, bank 1
P2187|Campuran terlalu miskin saat langsam, bank 1|System too lean at idle, bank 1
P2188|Campuran terlalu kaya saat langsam, bank 1|System too rich at idle, bank 1
P2195|Sensor O2 bank 1 sensor 1 tertahan miskin|O2 sensor stuck lean, bank 1 sensor 1
P2196|Sensor O2 bank 1 sensor 1 tertahan kaya|O2 sensor stuck rich, bank 1 sensor 1
P2263|Kinerja tekanan turbo tidak sesuai|Turbo boost system performance
P2270|Sensor O2 bank 1 sensor 2 tertahan miskin|O2 sensor stuck lean, bank 1 sensor 2
P2271|Sensor O2 bank 1 sensor 2 tertahan kaya|O2 sensor stuck rich, bank 1 sensor 2
P2452|Sensor tekanan filter partikel A: rangkaian|Particulate filter pressure sensor A circuit
P2453|Sensor tekanan filter partikel A: di luar jangkauan|Particulate filter pressure sensor A range/performance
P2463|Jelaga menumpuk di filter partikel (DPF/FAP)|Particulate filter soot accumulation
U0001|Jaringan CAN kecepatan tinggi bermasalah|High speed CAN communication bus
U0073|Jaringan komunikasi antarmodul mati|Control module communication bus off
U0100|Hubungan dengan ECU mesin terputus|Lost communication with ECM/PCM
U0101|Hubungan dengan modul transmisi terputus|Lost communication with TCM
U0121|Hubungan dengan modul ABS terputus|Lost communication with ABS module
U0140|Hubungan dengan modul bodi terputus|Lost communication with body control module
U0151|Hubungan dengan modul airbag terputus|Lost communication with restraints module
U0155|Hubungan dengan panel instrumen terputus|Lost communication with instrument cluster
`);
  return k;
})();

/** Kode yang sebaiknya tidak dibawa jalan jauh sebelum diperiksa. */
var KODE_GAWAT = /^P(0217|0524|0087|0093|030[0-8]|2111|2106)$/;

function artiKode(c) {
  if (KODE[c]) return { ada: true, id: KODE[c][0], en: KODE[c][1] };
  var khusus = /^P(1|3[0-3])/.test(c) || /^[BCU][12]/.test(c);
  if (khusus) return { ada: false, id: 'Kode khusus pabrikan. Artinya berbeda tiap merek, jadi cari bersama nama mobil Anda.', en: 'Manufacturer-specific code. The meaning differs by brand, so search for it with your car model.' };
  var g = [[/^P0[012]/, 'Pengaturan BBM dan udara', 'Fuel and air metering'], [/^P03/, 'Pengapian atau gagal pembakaran', 'Ignition or misfire'],
    [/^P04/, 'Pengendali emisi', 'Emission controls'], [/^P05/, 'Kecepatan, putaran langsam, atau masukan lain', 'Speed, idle, or auxiliary inputs'],
    [/^P06/, 'Komputer mobil (ECU)', 'Control module'], [/^P0[789]/, 'Transmisi', 'Transmission'], [/^P2/, 'Mesin: BBM, udara, atau emisi', 'Powertrain: fuel, air, or emissions'],
    [/^C/, 'Sasis: rem, ABS, atau kemudi', 'Chassis: brakes, ABS, or steering'], [/^B/, 'Bodi: airbag, AC, atau kelistrikan kabin', 'Body: airbag, A/C, or cabin electrics'],
    [/^U/, 'Komunikasi antarmodul', 'Module communication']];
  for (var i = 0; i < g.length; i++) if (g[i][0].test(c)) return { ada: false, id: g[i][1] + ' (rincian kode ini belum ada di aplikasi)', en: g[i][2] + ' (this code is not in the app yet)' };
  return { ada: false, id: 'Belum ada di aplikasi', en: 'Not in the app yet' };
}
if (typeof module !== 'undefined') module.exports = { KODE: KODE, artiKode: artiKode };
