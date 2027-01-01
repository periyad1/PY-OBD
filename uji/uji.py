"""Uji layar: tampilan asli + mesin asli di JVM + mobil contoh. Jalankan: python3 uji/uji.py [folder-gambar]"""
import glob, json, os, subprocess, sys, tempfile
from playwright.sync_api import sync_playwright
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); K = tempfile.mkdtemp(); F = sys.argv[1] if len(sys.argv) > 1 else tempfile.mkdtemp(); os.makedirs(F, exist_ok=True)
subprocess.run(['javac', '-nowarn', '-Xlint:-options', '-source', '8', '-target', '8', '-encoding', 'UTF-8', '-d', K] + glob.glob(R + '/java/id/periyadi/pyobd/inti/*.java') + glob.glob(R + '/uji/java/*.java'), check=True, stderr=subprocess.DEVNULL)
ok = 0; gagal = []
def cek(n, b):
    global ok
    if b: ok += 1
    else: gagal.append(n); print('GAGAL', n)
def server(port):
    p = subprocess.Popen(['java', '-cp', K, 'id.periyadi.pyobd.inti.Jembatan', R + '/assets', str(port)], stdout=subprocess.PIPE, stderr=subprocess.DEVNULL); p.stdout.readline(); return p
def buka(b, port, w, h, gelap=False, bhs='id', skala=1):
    g = b.new_context(viewport={'width': w, 'height': h}, device_scale_factor=skala, has_touch=True).new_page()
    g.add_init_script(f"window.__gelap={str(gelap).lower()};window.__bhs='{bhs}';" + open(R + '/uji/tiruan.js').read()); g.goto(f'http://127.0.0.1:{port}/'); g.wait_for_timeout(500); return g
def foto(g, n): g.screenshot(path=f'{F}/{n}.png')
def muat(g, n):
    # Tidak ada yang keluar dari sisi layar, dan tidak ada tombol yang teksnya terpotong.
    r = g.evaluate("""()=>{var W=innerWidth,b=[];document.querySelectorAll('button,p,h1,h2,.nilai,strong,input').forEach(function(x){var r=x.getBoundingClientRect();if(!r.width||getComputedStyle(x).visibility==='hidden')return;
      if(r.right>W+1||r.left<-1||(x.tagName!=='INPUT'&&x.scrollWidth>x.clientWidth+2&&getComputedStyle(x).display!=='inline'))b.push((x.textContent||x.id).slice(0,40))});return b}""")
    cek(f'muat {n}: {r}', not r)
s1, s2, s3, s4 = server(8111), server(8112), server(8113), server(8114)
try:
    with sync_playwright() as p:
        b = p.chromium.launch(); g = buka(b, 8111, 412, 870, skala=1.5)
        cek('beranda awal', 'Sambungkan ke mobil' in g.inner_text('#hj')); muat(g, 'beranda-awal'); foto(g, 'beranda-awal'); g.click('[data-l=dasbor]'); g.wait_for_timeout(200); cek('ajakan awal', g.is_visible('#ajak')); muat(g, 'awal')
        g.click('#a1'); g.wait_for_timeout(300); cek('minta izin', g.is_visible('#iz')); foto(g, 'adaptor-izin'); g.click('#iz'); cek('izin terkirim', 'izin()' in g.evaluate('HP.jejak()'))
        g.evaluate("""HP.ujiAdaptor(JSON.stringify({daftar:[{nama:'Galaxy Buds',alamat:'AA:BB:CC:00:11:22'},{nama:'OBDII',alamat:'00:1D:A5:68:98:8B'}]}));dari('segarkan',{})"""); g.wait_for_timeout(200)
        cek('dua perangkat', g.locator('[data-a]').count() == 2); foto(g, 'adaptor'); muat(g, 'adaptor')
        g.click('[data-a="00:1D:A5:68:98:8B"]'); g.wait_for_timeout(1200); cek('beranda gagal', 'Gagal' in g.inner_text('#hj') and g.is_visible('#h1')); foto(g, 'beranda-gagal'); g.click('[data-l=dasbor]'); g.wait_for_timeout(300)
        cek('gagal dijelaskan', 'Adaptor tidak bisa dihubungi' in g.inner_text('#ajak')); foto(g, 'gagal')
        cek('adaptor diingat', json.loads(g.evaluate("HP.baca('setelan')"))['adaptor']['nama'] == 'OBDII')
        g.click('#a3'); g.click('[data-j=ble]'); g.click('#cr'); g.evaluate("dari('ble',{nama:'<b>IOS-Vlink</b>',alamat:'D2:E0:2F:8D:5A:11'})"); g.wait_for_timeout(150)
        cek('nama BLE tidak jadi HTML', g.locator('#bl b b').count() == 0 and '<b>IOS-Vlink</b>' in g.inner_text('#bl')); g.evaluate("dari('bleSelesai',{})")
        g.click('[data-j=wifi]'); g.fill('#ip', 'bukan alamat'); g.click('#sw'); cek('alamat salah ditolak', 'Periksa' in g.inner_text('#kabar')); foto(g, 'wifi')
        g.click('#dm'); g.wait_for_selector('.titik.hijau', timeout=9000); g.wait_for_timeout(1500)
        g.wait_for_timeout(2500); cek('gambar mobil termuat', g.evaluate("fetch('mobil/307sw.webp').then(r=>r.status)") == 200 and g.locator('#mobil image').count() == 3); cek('beranda: ' + g.inner_text('#hj'), '3 kode perlu' in g.inner_text('#hj') and 'P0301' in g.inner_text('#cKode')); muat(g, 'beranda'); foto(g, 'beranda')
        g.click('#cAki'); g.wait_for_timeout(500); cek('rincian aki', g.is_visible('#rn')); g.evaluate('mundur()'); cek('contoh tidak disimpan', not g.evaluate("HP.baca('ringkas')")); g.click('.langsung'); g.wait_for_timeout(300)
        cek('protokol demo tidak disimpan', 'demo' not in json.loads(g.evaluate("HP.baca('setelan')"))['protokol']); cek('adaptor asli tetap', json.loads(g.evaluate("HP.baca('setelan')"))['adaptor']['nama'] == 'OBDII')
        cek('ajakan hilang', not g.is_visible('#ajak')); foto(g, 'dasbor'); muat(g, 'dasbor')
        # dasbor: sentuh alat = rincian
        g.click('.alat >> nth=1'); g.wait_for_timeout(1500); cek('rincian rpm', 'rpm' in g.inner_text('#rn') and '–' not in g.inner_text('#rn')); foto(g, 'rincian'); cek('kembali menutup lembar', g.evaluate('mundur()') and not g.is_visible('#tirai'))
        # atur
        g.click('#at'); n = g.locator('.alat').count(); g.click('.alat >> nth=2'); foto(g, 'atur'); muat(g, 'atur'); g.click('[data-j=jarum]'); g.click('[data-b="1"]'); g.click('#kr'); g.evaluate('tutupLembar()')
        P = json.loads(g.evaluate("HP.baca('papan')")); cek('atur tersimpan', P[0][1] == {'id': '05', 'j': 'jarum', 'b': 1})
        g.click('#tb'); g.click('.lembar [data-id="10"]'); cek('tambah alat', g.locator('.alat').count() == n + 1); g.click('.alat >> nth=6'); g.click('#hp'); cek('hapus alat', g.locator('.alat').count() == n); g.click('#sl')
        # hud
        g.click('#hd'); g.wait_for_timeout(900); foto(g, 'hud'); cek('hud kembali', g.evaluate('mundur()') and not g.is_visible('#hud'))
        # sensor
        g.click('[data-l=sensor]'); g.wait_for_timeout(2500); foto(g, 'sensor'); muat(g, 'sensor'); a = g.inner_text('.baris >> nth=0'); cek('sensor terisi ' + a, '–' not in a)
        g.evaluate("document.querySelector('.gulir').scrollTop=99999"); g.wait_for_timeout(5000); a = g.inner_text('.baris >> nth=-1'); cek('sensor bawah terisi ' + a, '–' not in a)
        # kode
        g.click('[data-l=kode]'); g.wait_for_timeout(3000); cek('3 kode', '3 kode' in g.inner_text('.kepala')); foto(g, 'kode'); muat(g, 'kode'); g.click('[data-k=P0301]'); foto(g, 'kode-rinci'); cek('gawat', 'Jangan dibawa' in g.inner_text('.lembar')); g.click('#cr'); cek('cari', 'q=P0301' in g.evaluate('HP.jejak()')); g.evaluate('tutupLembar()')
        g.evaluate("document.querySelector('.gulir').scrollTop=99999"); foto(g, 'kode-bawah')
        g.click('#bg'); cek('laporan', 'P0420 (Tersimpan, Permanen)' in g.evaluate('HP.jejak()'))
        for _ in range(200):
            if (g.evaluate("nilai('0D')") or 0) > 20: break
            g.wait_for_timeout(500)
        g.click('#hp'); foto(g, 'hapus'); g.click('#ya'); g.wait_for_timeout(1000); cek('hapus ditolak saat jalan', 'sedang berjalan' in g.inner_text('#kabar') and '3 kode' in g.inner_text('.kepala'))
        for _ in range(260):
            if g.evaluate("nilai('0D')") == 0: break
            g.wait_for_timeout(500)
        g.click('#hp'); g.click('#ya'); g.wait_for_timeout(3500); cek('terhapus: ' + g.inner_text('.kepala'), 'Tidak ada kode' in g.inner_text('.kepala')); foto(g, 'bersih')
        # perjalanan
        g.click('[data-l=jalan]'); g.wait_for_timeout(300); g.click('#rb'); g.wait_for_timeout(4300); cek('merekam', 'Merekam' in g.inner_text('#rk')); foto(g, 'jalan'); muat(g, 'jalan'); g.click('#rb'); g.wait_for_timeout(200)
        cek('ada rekaman', g.locator('#dr .baris').count() == 1); g.click('#dr .baris'); g.wait_for_timeout(300); foto(g, 'rekaman'); muat(g, 'rekaman'); cek('grafik rekaman', g.locator('canvas').count() >= 8); g.click('#ek'); cek('ekspor', 'eksporRekaman(PY-OBD-' in g.evaluate('HP.jejak()')); g.click('#hr'); g.click('#ya'); cek('rekaman terhapus', g.locator('#dr .baris').count() == 0)
        g.click('#sp'); g.wait_for_timeout(600); foto(g, 'sprint'); muat(g, 'sprint')
        for _ in range(300):
            if g.evaluate("K.sprint.tahap") == 'selesai': break
            g.wait_for_timeout(500)
        t60 = g.evaluate("K.sprint.t60"); print('sprint demo', g.evaluate("K.sprint")); cek('sprint selesai', g.evaluate("K.sprint.tahap") == 'selesai'); g.click('[data-l=dasbor]'); g.wait_for_timeout(300); cek('sprint mati', g.evaluate("K.sprint.tahap") == 'mati')
        # lain
        g.click('[data-l=lain]'); foto(g, 'lain'); muat(g, 'lain'); g.click('[data-s=info]'); g.wait_for_timeout(1500); cek('vin', 'PYDEMO' in g.inner_text('.lebar')); foto(g, 'info'); muat(g, 'info'); g.click('#balik')
        g.click('[data-s=setelan]'); foto(g, 'setelan'); muat(g, 'setelan'); g.fill('[data-k=harga]', '10000'); g.fill('[data-k=laju]', '5'); g.evaluate("document.activeElement.blur()"); g.evaluate("document.querySelector('.gulir').scrollTop=99999"); foto(g, 'setelan-bawah')
        g.click('[data-v=garis]'); cek('gambar garis', json.loads(g.evaluate("HP.baca('setelan')"))['gambar'] == 'garis'); g.click('[data-v="307"]'); g.click('[data-v=bar]'); g.click('[data-v=gelap]'); g.wait_for_timeout(200); cek('gelap', 'gelap' in g.evaluate('document.body.className'))
        for _ in range(300):
            if g.is_visible('#peringatan'): break
            g.wait_for_timeout(300)
        cek('peringatan laju', 'Melewati batas 5' in g.inner_text('#peringatan')); g.click('[data-l=jalan]'); g.wait_for_timeout(400); foto(g, 'peringatan'); cek('biaya', 'Rp' in g.inner_text('#tA')); ir = g.inner_text('#ir'); print(ir, '|', g.inner_text('#ik')); cek('1 liter ' + ir, '–' not in ir and '1 liter = ' in ir)
        g.click('[data-l=lain]'); g.click('[data-s=tentang]'); g.wait_for_timeout(300); foto(g, 'tentang'); muat(g, 'tentang')
        g.evaluate("dari('versi',{status:404})"); cek('belum rilis', 'Belum ada rilis' in g.inner_text('#pb')); g.evaluate("dari('versi',{status:200,versi:'9.0.0',catatan:'<img src=x onerror=__galat.push(1)>'})"); cek('versi baru', g.is_visible('#ya')); g.evaluate('tutupLembar()')
        g.evaluate('mundur()'); g.click('[data-s=log]'); g.wait_for_timeout(200); foto(g, 'log'); cek('log', 'ATSP6' in g.inner_text('pre') and 'PYDEMO' not in g.inner_text('pre'))
        g.evaluate("ke('dasbor');HP.putus()"); g.wait_for_timeout(700); cek('putus', 'Siap menyambung ke OBDII' in g.inner_text('#ajak')); foto(g, 'putus'); cek('konsumsi terakhir tetap tampil', 'Konsumsi terakhir: 1 liter = ' in g.inner_text('#ajak')); muat(g, 'putus'); g.click('[data-l=jalan]'); g.wait_for_timeout(600); cek('tetap ada di perjalanan', '–' not in g.inner_text('#ir')); cek('galat JS ' + str(g.evaluate('__galat')), not g.evaluate('__galat'))
        # mobil bungkam, lalu protokol dipilih sendiri
        g = buka(b, 8114, 412, 870, skala=1.5); g.evaluate("HP.simpan('setelan',JSON.stringify({bahasa:'id',otomatis:false,adaptor:{jenis:'bt',nama:'Mati',alamat:'A'}}))"); g.reload(); g.wait_for_timeout(500); g.click('#h1')
        g.wait_for_selector('#h5', timeout=60000); g.wait_for_timeout(300); cek('mesin menyala dikenali: ' + g.inner_text('#hk'), 'tidak menjawab' in g.inner_text('#hj') and '13,7 V' in g.inner_text('#hk') and 'tampaknya menyala' in g.inner_text('#cAki')); foto(g, 'bungkam'); muat(g, 'bungkam')
        g.click('#atas .ket'); g.wait_for_timeout(300); a = g.inner_text('.lebar'); cek('hasil tiap protokol', 'salam pembuka (BUS INIT)' in a and 'Jalur terbuka' in a); foto(g, 'protokol-hasil'); muat(g, 'protokol-hasil')
        g.evaluate("S.adaptor.nama='Sulit'"); g.evaluate("pilihProtokol()"); foto(g, 'protokol'); g.click('.lembar [data-n="5"]'); g.wait_for_selector('.titik.hijau', timeout=30000); cek('KWP fast dipilih', g.evaluate("K.protokol") == 'KWP2000 (fast)' and json.loads(g.evaluate("HP.baca('setelan')"))['paksa'] == 5); g.evaluate("HP.putus()")
        g.evaluate("HP.simpan('ringkas','')")
        # isi silinder terlanjur diisi cc
        g = buka(b, 8114, 412, 870, skala=1.5); g.evaluate("HP.simpan('setelan',JSON.stringify({bahasa:'id',otomatis:false,mesin:{bensin:{silinder:1997}}}));HP.muatTrip('10;99;60;60;50;10;5|0|1;5|0|0|0|0|20270101:10:99:60|')"); g.reload(); g.wait_for_timeout(500)
        cek('cc jadi liter', g.evaluate("S.mesin.bensin.silinder") == 2 and g.evaluate("K.a.l") == 0 and g.evaluate("K.a.km") == 10 and not g.evaluate("S.salahCc"))
        g.evaluate("ke('lain','setelan')"); g.fill('[data-k=silinder]', '1587'); g.evaluate('document.activeElement.blur()'); cek('ketik cc', g.evaluate("S.mesin.bensin.silinder") == 1.59 and '1,59 L' in g.inner_text('#kabar')); g.evaluate("HP.muatTrip('')")
        g.evaluate("sambungkan({jenis:'bt',nama:'P307',alamat:'Z'});ke('lain','info')"); g.wait_for_selector('#iv', timeout=40000); g.wait_for_timeout(4500); foto(g, 'info-lama'); muat(g, 'info-lama'); cek('laju tampil ' + g.evaluate("$$('.lebar .kartu:first-child .baris b').pop().textContent"), 'bacaan/detik' in g.inner_text('.lebar')); cek('tidak dikirim', 'Tidak dikirim mobil ini' in g.inner_text('.lebar')); g.evaluate("HP.putus();HP.simpan('ringkas','')")
        # foto mobil sendiri: berlatar, lalu potongan transparan
        from PIL import Image, ImageDraw
        def mentah(tembus):
            im = Image.new('RGBA' if tembus else 'RGB', (1000, 1500) if tembus else (1600, 1200), (0, 0, 0, 0) if tembus else (90, 140, 90)); d = ImageDraw.Draw(im); w = (200, 60, 50, 255) if tembus else (200, 60, 50)
            d.rounded_rectangle((150, 700, 850, 950) if tembus else (200, 500, 1400, 950), 60, fill=w); im.save('/tmp/pyobd-foto-mentah', 'PNG' if tembus else 'JPEG')
        g = buka(b, 8114, 412, 870, skala=1.5); g.evaluate("HP.simpan('setelan',JSON.stringify({bahasa:'id',otomatis:false}))"); g.reload(); g.wait_for_timeout(500); cek('bawaan 307 SW', g.evaluate("S.gambar") == '307' and g.locator('#mobil image').count() == 3)
        g.evaluate("ke('lain','setelan')"); g.click('[data-v=sendiri]'); g.wait_for_timeout(200); foto(g, 'foto-sumber'); cek('belum ada foto: tetap 307', g.evaluate("S.gambar") == '307'); g.click('#fk'); cek('kamera diminta', 'pilihFoto(kamera)' in g.evaluate('HP.jejak()')); g.evaluate("pilihSumberFoto()"); g.click('#fa'); cek('album diminta', 'pilihFoto(album)' in g.evaluate('HP.jejak()'))
        g.evaluate("dari('foto',{hasil:'tanpaKamera'})"); cek('tanpa kamera', 'tidak punya aplikasi kamera' in g.inner_text('#kabar'))
        mentah(False); g.evaluate("dari('foto',{hasil:'ok'})"); g.wait_for_selector('#sf:not([disabled])'); g.wait_for_timeout(200)
        k = g.locator('.titikAtur[data-t=Mesin]').bounding_box(); g.mouse.move(k['x'] + 30, k['y'] + 30); g.mouse.down(); g.mouse.move(70, k['y'] + 60, steps=5); g.mouse.up(); cek('titik mesin pindah', g.evaluate("sunting.titik.Mesin[0]") < 0.25)
        q = g.locator('#bingkai canvas').bounding_box(); g.mouse.move(q['x'] + 190, q['y'] + 20); g.mouse.down(); g.mouse.move(q['x'] + 190, q['y'] + 400, steps=4); g.mouse.up(); cek('foto tetap menutup bingkai', g.evaluate("$('#bingkai canvas').getContext('2d').getImageData(5,5,1,1).data[3]") == 255); foto(g, 'foto-atur'); muat(g, 'foto-atur')
        g.click('#sf'); g.wait_for_timeout(700); cek('foto dipakai', g.evaluate("S.gambar") == 'sendiri' and g.locator('#mobil.sendiri image').count() == 1 and not g.evaluate("S.foto.tembus")); foto(g, 'foto-beranda'); muat(g, 'foto-beranda')
        cek('gambar termuat', g.evaluate("new Promise(r=>{var i=new Image();i.onload=()=>r(i.width);i.onerror=()=>r(0);i.src='foto/mobil?x'})") == 1116); g.reload(); g.wait_for_timeout(600); cek('foto bertahan', g.locator('#mobil.sendiri').count() == 1)
        mentah(True); g.evaluate("dari('foto',{hasil:'ok'})"); g.wait_for_selector('#sf:not([disabled])'); g.wait_for_timeout(200); cek('transparan dikenali', g.evaluate("sunting.tembus") and g.evaluate("$('#bingkai canvas').getContext('2d').getImageData(2,2,1,1).data[3]") == 0 and g.evaluate("$('#bingkai canvas').getContext('2d').getImageData(558,246,1,1).data[3]") == 255); g.click('#sf'); g.wait_for_timeout(500)
        g.click('#h2'); g.wait_for_selector('.titik.hijau', timeout=9000); g.wait_for_timeout(3000); foto(g, 'foto-tembus'); g.evaluate("HP.putus();ke('lain','setelan')"); g.click('#af'); g.wait_for_selector('#sf:not([disabled])'); cek('atur ulang memuat titik lama', g.evaluate("sunting.titik.Aki[0]") == 0.68); g.evaluate("ke('lain','setelan')"); g.click('[data-v=\"307\"]'); g.evaluate("ke('beranda')"); cek('kembali ke 307', g.locator('#mobil image').count() == 3); cek('galat JS ' + str(g.evaluate('__galat')), not g.evaluate('__galat')); g.evaluate("HP.simpan('ringkas','')")
        # kunci OFF, ON tanpa mesin, lalu mesin menyala
        g = buka(b, 8114, 412, 870, skala=1.5); g.evaluate("HP.ujiKunci('off');HP.simpan('setelan',JSON.stringify({bahasa:'id',otomatis:false,protokol:{Z:'5'},adaptor:{jenis:'bt',nama:'P307',alamat:'Z'}}))"); g.reload(); g.wait_for_timeout(500); g.click('#h1')
        g.wait_for_selector('#h5', timeout=30000); g.evaluate("nilaiAsli=nilai;nilai=function(i){return i==='BAT'?12.3:nilaiAsli(i)}"); g.wait_for_timeout(900); cek('pesan kunci: ' + g.inner_text('#hj'), 'Putar kunci ke ON' in g.inner_text('#hj') and 'tidak perlu dinyalakan' in g.inner_text('#hk')); foto(g, 'kunci-off'); muat(g, 'kunci-off')
        g.evaluate("HP.ujiKunci('on')"); g.wait_for_selector('.titik.hijau', timeout=12000); g.wait_for_timeout(9000); cek('kunci ON: ' + g.inner_text('#hj'), 'mesin mati' in g.inner_text('#hj') or 'kode' in g.inner_text('#hj')); cek('suhu saat mesin mati', 'Mesin mati' in g.inner_text('#cSuhu')); cek('aki tidak dituduh lemah', 'Cukup' in g.inner_text('#cAki'))
        g.evaluate("kelompokAsli=kelompok;kelompok=function(){return[]};HASIL.status=[]"); g.wait_for_timeout(500); cek('judul kunci ON', 'Kontak ON, mesin mati' in g.inner_text('#hj')); foto(g, 'kunci-on'); muat(g, 'kunci-on')
        g.evaluate("HP.ujiKunci('mesin')"); g.wait_for_timeout(4000); cek('mesin menyala: ' + g.inner_text('#hj'), 'mesin mati' not in g.inner_text('#hj') and '800' in g.inner_text('.langsung')); g.evaluate("HP.putus();HP.simpan('ringkas','')")
        # nomor rangka
        g = buka(b, 8114, 412, 870, skala=1.5); g.evaluate("HP.simpan('setelan',JSON.stringify({bahasa:'id',gambar:'garis',mesin:{bensin:{vin:''}}}))"); g.reload(); g.wait_for_timeout(500)
        g.evaluate("window.contoh=function(){return false};sambungkan({jenis:'demo',nama:'X',alamat:'demo'})"); g.wait_for_selector('.titik.hijau', timeout=9000); g.wait_for_timeout(5000); foto(g, 'beranda-garis'); cek('gambar garis tampil', g.locator('#mobil .garis .putar').count() == 2)
        cek('VIN contoh berhuruf O ditolak', g.evaluate("S.mesin.bensin.vin") == ''); g.evaluate("HASIL.info.vin='VF33HRFNC84123456'"); g.wait_for_timeout(400); cek('VIN otomatis', json.loads(g.evaluate("HP.baca('setelan')"))['mesin']['bensin']['vin'] == 'VF33HRFNC84123456' and 'otomatis dari ECU' in g.inner_text('#kabar'))
        g.click('[data-l=lain]'); g.click('[data-s=setelan]'); cek('VIN di setelan', g.input_value('[data-k=vin]') == 'VF33HRFNC84123456'); foto(g, 'vin'); muat(g, 'vin'); g.evaluate("HASIL.info.vin=''"); g.fill('[data-k=vin]', 'abc'); g.evaluate('document.activeElement.blur()'); cek('VIN salah ditolak', '17 karakter' in g.inner_text('#kabar') and g.evaluate("S.mesin.bensin.vin") == 'VF33HRFNC84123456')
        g.evaluate("HP.putus();ke('lain','info')"); g.wait_for_timeout(700); cek('VIN saat terputus', 'VF33HRFNC84123456' in g.inner_text('.lebar')); foto(g, 'vin-info'); g.evaluate("HP.simpan('ringkas','')")
        # beranda saat mobil mati, dengan catatan sebelumnya
        g = buka(b, 8114, 412, 870, skala=1.5)
        g.evaluate('''()=>{HP.simpan('setelan',JSON.stringify({bahasa:'id',otomatis:false,adaptor:{jenis:'bt',nama:'OBDII',alamat:'A'},mesin:{bensin:{mobil:'Peugeot 307 SW',harga:10000}}}));
          HP.simpan('ringkas',JSON.stringify({waktu:Date.now()-864e5,mil:false,kode:[],bat:12.1,rpm:0,tangki:12}));
          var h=[],k=[18.2,42,0,31.5,64,12.4,26];for(var n=0;n<7;n++){var d=new Date(Date.now()-(6-n)*864e5);h.push(''+d.getFullYear()+('0'+(d.getMonth()+1)).slice(-2)+('0'+d.getDate()).slice(-2)+':'+k[n]+':'+k[n]/11+':900')}
          HP.muatTrip('0|0|0;0;5.5;0.5|0|0|0|0|'+h.join(',')+'|')}'''); g.reload(); g.wait_for_timeout(900); foto(g, 'beranda-mati'); muat(g, 'beranda-mati')
        cek('catatan terakhir', 'Aki perlu' in g.inner_text('#hj') and 'kemarin' in g.inner_text('#hk') and '12,1' in g.inner_text('#cAki')); cek('grafik 7 hari', '194' in g.inner_text('#gr') and 'Rp' in g.inner_text('#gr')); g.evaluate("document.querySelector('.beranda').scrollTop=9999"); foto(g, 'beranda-bawah'); cek('1 liter beranda', '11,0 km' in g.inner_text('#bb'))
        g.evaluate("HP.simpan('ringkas','');HP.muatTrip('')")
        # bensin dan solar bergantian
        g = buka(b, 8114, 412, 870, skala=1.5)
        g.evaluate("HP.simpan('setelan',JSON.stringify({bahasa:'id',merahRpm:6200,maksRpm:8000,silinder:1.8,mobil:'Avanza',harga:10000,diesel:false}))"); g.reload(); g.wait_for_timeout(500)
        cek('setelan lama pindah', g.evaluate("S.mesin.bensin.mobil==='Avanza'&&S.mesin.bensin.merahRpm===6200&&S.mesin.solar.merahRpm===4500&&S.merahRpm===undefined"))
        g.click('#atas .ket'); g.click('#ds'); g.click('[data-l=dasbor]'); g.wait_for_selector('.titik.hijau', timeout=9000); g.wait_for_timeout(1000)
        cek('solar terdeteksi', g.evaluate('K.bbm.solar') and g.evaluate("parameter('0C').maks") == 6000); foto(g, 'solar-dasbor')
        g.click('[data-l=lain]'); g.click('[data-s=setelan]'); g.wait_for_timeout(200); cek('tab solar', g.is_visible('[data-k=torsi]') and 'Terdeteksi: solar' in g.inner_text('#kb')); foto(g, 'solar-setelan'); muat(g, 'solar-setelan')
        g.fill('[data-k=harga]', '6800'); g.evaluate('document.activeElement.blur()'); g.click('[data-m=bensin]'); cek('harga bensin tetap', g.input_value('[data-k=harga]') == '10000' and g.input_value('[data-k=mobil]') == 'Avanza'); g.click('[data-m=solar]'); cek('harga solar tersimpan', g.input_value('[data-k=harga]') == '6800')
        g.click('[data-l=kode]'); g.wait_for_timeout(2500); cek('kode solar', 'P2463' in g.inner_text('.lebar')); foto(g, 'solar-kode'); g.click('[data-l=jalan]')
        for _ in range(400):
            if g.evaluate("nilai('KMT')") and g.evaluate("K.a.s") > 118: break
            g.wait_for_timeout(500)
        g.wait_for_timeout(300); foto(g, 'solar-jalan'); muat(g, 'solar-jalan'); print(g.inner_text('#ij'), g.inner_text('#ir'), g.inner_text('#ik')); cek('cara hitung', 'beban mesin' in g.inner_text('#ik')); km = g.evaluate('K.a.km')
        g.click('[data-l=lain]'); g.click('[data-s=setelan]'); g.click('[data-v=bensin]'); g.wait_for_timeout(300); cek('trip bensin terpisah', g.evaluate('K.a.km') < km / 2); g.click('[data-v=auto]'); g.wait_for_timeout(300); cek('trip solar utuh', g.evaluate('K.a.km') >= km); cek('galat JS ' + str(g.evaluate('__galat')), not g.evaluate('__galat'))
        # head unit, lanskap
        for w, h, port, gl, bh in [(1280, 720, 8112, True, 'id'), (960, 540, 8113, False, 'en')]:
            o = buka(b, port, w, h, gl, bh); foto(o, f'orca{w}-beranda-awal'); muat(o, f'beranda awal {w}'); o.click('[data-l=dasbor]'); o.wait_for_timeout(200); muat(o, f'awal {w}'); foto(o, f'orca{w}-awal'); o.click('#a2'); o.wait_for_selector('.titik.hijau', timeout=9000); o.wait_for_timeout(9000); foto(o, f'orca{w}-dasbor'); muat(o, f'dasbor {w}')
            cek('semua muat tanpa gulir', o.evaluate("document.querySelector('#papan').scrollHeight<=document.querySelector('#papan').clientHeight+1")); o.click('#hal button >> nth=1'); o.wait_for_timeout(3500); foto(o, f'orca{w}-dua')
            for l in ['beranda', 'sensor', 'kode', 'jalan', 'lain']: o.click(f'[data-l={l}]'); o.wait_for_timeout(2500); foto(o, f'orca{w}-{l}'); muat(o, f'{l} {w}')
            o.click('[data-l=dasbor]'); o.click('#hd'); o.wait_for_timeout(900); foto(o, f'orca{w}-hud'); o.evaluate('mundur()'); o.click('#at'); o.click('.alat >> nth=0'); foto(o, f'orca{w}-atur'); cek('galat JS ' + str(o.evaluate('__galat')), not o.evaluate('__galat'))
        b.close()
finally:
    for s in (s1, s2, s3, s4): s.kill()
print(ok, 'lolos,', len(gagal), 'gagal'); sys.exit(bool(gagal))
