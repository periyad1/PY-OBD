package id.periyadi.pyobd.inti;

import java.io.*;
import java.util.*;

/** Uji mesin. Vektor header/VIN diambil dari contoh lembar data ELM327. */
public final class IntiTest {
    static int ok, gagal;
    static void cek(String n, boolean b) { if (b) ok++; else { gagal++; System.out.println("GAGAL: " + n); } }
    static void dekat(String n, double a, double b, double tol) { cek(n + " = " + a + " (harap " + b + ")", Math.abs(a - b) <= tol); }
    static String vin(List<Elm.Pesan> l) { StringBuilder s = new StringBuilder(); for (Elm.Pesan m : l) for (int i = 3; i < m.data.length; i++) if (m.data[i] > 31) s.append((char) m.data[i]); return s.toString(); }

    static double angka(String j, String k) { java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"" + k + "\":([-0-9.]+)").matcher(j); return q.find() ? Double.parseDouble(q.group(1)) : Double.NaN; }
    static String tunggu(Mesin m, String tahap, int dt) throws Exception {
        long a = System.currentTimeMillis();
        while (System.currentTimeMillis() - a < dt && !m.tahap().equals(tahap)) Thread.sleep(50);
        return m.tahap();
    }

    public static void main(String[] x) throws Exception {
        // --- perakitan pesan ---
        List<Elm.Pesan> p = Elm.rakit(Arrays.asList("7E81014490201314434", "7E82147503030523535", "7E82242313233343536"), true, false);
        cek("VIN CAN", p.size() == 1 && p.get(0).data.length == 20 && vin(p).equals("1D4GP00R55B123456"));
        p = Elm.rakit(Arrays.asList("87F110490201000000319F", "87F110490202443447502C".replace("2C", "00"), "87F1104902033030523500", "87F1104902043542313200", "87F1104902053334353600"), false, false);
        cek("VIN KWP", p.size() == 5 && vin(p).equals("1D4GP00R55B123456"));
        p = Elm.rakit(Arrays.asList("7E8064100BE3FA813", "7E9064100801800010"), true, false);
        cek("dua ECU", p.size() == 1 && p.get(0).ecu.equals("7E8")); // baris kedua sengaja ganjil -> dibuang
        p = Elm.rakit(Arrays.asList("7E8064100BE3FA813AA", "7E906410080180001AA"), true, false);
        cek("dua ECU utuh", p.size() == 2 && p.get(1).ecu.equals("7E9"));
        p = Elm.rakit(Arrays.asList("18DAF110037F0322AAAAAAAA"), true, true);
        cek("29 bit", p.size() == 1 && p.get(0).data[0] == 0x7F && p.get(0).ecu.equals("18DAF110"));
        p = Elm.rakit(Arrays.asList("7E81014490201314434", "7E82242313233343536"), true, false);
        cek("bingkai hilang dibuang", p.isEmpty());
        p = Elm.rakit(Arrays.asList("7E81014490201314434", "7E91014490201414243", "7E82147503030523535", "7E921444546474849", "7E82242313233343536"), true, false);
        cek("berselang-seling", p.size() == 1 && vin(p).equals("1D4GP00R55B123456"));
        p = Elm.rakit(Arrays.asList("486B10410C1AF8C2"), false, false);
        cek("ISO rpm", p.size() == 1 && Pid.hitung(0x0C, new int[]{p.get(0).data[2], p.get(0).data[3]}) == 1726);
        cek("rapikan", Elm.rapikan("0100\rSEARCHING...\r41 00\r\r", "0100").equals(Arrays.asList("41 00")));
        cek("rapikan init", Elm.rapikan("BUS INIT: ...OK\r4100", "0100").equals(Arrays.asList("4100")));

        // --- rumus, contoh dari SAE J1979 / lembar data ---
        dekat("suhu 7B", Pid.hitung(5, new int[]{0x7B}), 83, 0);
        dekat("trim", Pid.hitung(6, new int[]{0}), -100, 0);
        dekat("MAF", Pid.hitung(0x10, new int[]{0xFF, 0xFF}), 655.35, 0.001);
        dekat("timing", Pid.hitung(0x0E, new int[]{0xFF}), 63.5, 0);
        dekat("katalis", Pid.hitung(0x3C, new int[]{0xFF, 0xFF}), 6513.5, 0);
        dekat("evap negatif", Pid.hitung(0x32, new int[]{0xFF, 0xFC}), -1, 0);
        dekat("BBM", Pid.hitung(0x5E, new int[]{1, 0}), 12.8, 0.001);
        dekat("odometer", Pid.hitung(0xA6, new int[]{0, 0x12, 0xD6, 0x87}), 123456.7, 0.01);
        dekat("gas", Pid.hitung(0x11, new int[]{255}), 100, 0);

        // --- kode kerusakan ---
        cek("dtc P0133", Dtc.kode(1, 0x33).equals("P0133"));
        cek("dtc U0100", Dtc.kode(0xC1, 0).equals("U0100"));
        cek("dtc C/B", Dtc.kode(0x41, 0x23).equals("C0123") && Dtc.kode(0x92, 0x34).equals("B1234"));
        cek("dtc P3", Dtc.kode(0x34, 0x01).equals("P3401"));
        cek("lama padding", Dtc.urai(new int[]{0x43, 1, 0x33, 0, 0, 0, 0}, false).equals(Arrays.asList("P0133")));
        cek("CAN jumlah", Dtc.urai(new int[]{0x43, 1, 1, 0x33, 0xAA, 0xAA}, true).equals(Arrays.asList("P0133")));
        cek("CAN kosong", Dtc.urai(new int[]{0x43, 0}, true).isEmpty());
        String st = Dtc.status(new int[]{0x81, 7, 0x65, 4});
        cek("status " + st, st.contains("\"mil\":true") && st.contains("\"jumlah\":1") && st.contains("\"evap\":false") && st.contains("\"katalis\":true") && !st.contains("gpf"));

        // --- perhitungan ---
        Trip t = new Trip();
        for (int i = 0; i < 3600; i++) t.tambah(60, 60, 1, 5);
        dekat("jarak 1 jam", t.km, 60, 1e-6); dekat("liter", t.liter, 5, 1e-6);
        Trip u = new Trip(); u.muat(t.simpan()); dekat("simpan trip", u.km, t.km, 1e-9);
        Trip z = new Trip(); z.muat("rusak"); dekat("trip rusak", z.km, 0, 0);
        Irit ir = new Irit();
        cek("irit awal kosong", Double.isNaN(ir.kml()));
        for (int i = 0; i < 2000; i++) ir.tambah(0.005, 0.001); // 2 liter pada 5 km/L
        dekat("irit lama", ir.kml(), 5, 1e-6);
        for (int i = 0; i < 500; i++) ir.tambah(0.015, 0.001);  // setengah liter pada 15 km/L
        dekat("irit campur", ir.kml(), 10, 0.25);
        for (int i = 0; i < 600; i++) ir.tambah(0.015, 0.001);
        dekat("irit hanya 1 liter terakhir", ir.kml(), 15, 1e-6);
        Irit i2 = new Irit(); i2.muat(ir.simpan()); dekat("irit tersimpan", i2.kml(), ir.kml(), 1e-9);
        i2.muat(""); cek("irit kosong", Double.isNaN(i2.kml()) && i2.terpakai() == 0);
        Mesin mm = new Mesin(); mm.muatTrip("1;2;3;4;5;6;7|1;2;3;4;5;6;7"); cek("data 0.1.0 terbaca", mm.keadaan().contains("\"irit\":{\"kml\":null,\"l\":0}") && mm.keadaan().contains("\"km\":1"));
        mm.muatTrip("0|0|" + ir.simpan()); cek("simpan lewat mesin", mm.simpanTrip().split("\\|")[2].equals(ir.simpan()));
        Harian ha = new Harian(); java.util.Calendar cal = new java.util.GregorianCalendar(2027, 0, 2);
        ha.tambah("20261231", 10, 1, 60); ha.tambah("20270102", 5, Double.NaN, 30); ha.tambah("20270102", 5, 0.5, 30);
        String hj = ha.json(cal, 7); cek("harian lintas tahun " + hj, hj.startsWith("[{\"tgl\":\"20261227\",\"hari\":0,") && hj.contains("\"20261231\",\"hari\":4,\"km\":10") && hj.endsWith("{\"tgl\":\"20270102\",\"hari\":6,\"km\":10,\"l\":0.5,\"s\":60}]"));
        Harian hb = new Harian(); hb.muat(ha.simpan() + ",rusak,20270101:x:1:1"); cek("harian tersimpan", hb.simpan().equals(ha.simpan()));
        for (int i = 0; i < 90; i++) hb.tambah(String.format("2028%02d%02d", 1 + i / 28, 1 + i % 28), 1, 1, 1); cek("harian dibatasi 60", hb.simpan().split(",").length == 60);
        Sprint s = new Sprint(); s.siapkan();
        s.sampel(0, 20); cek("harus berhenti dulu", s.tahap.equals("tunggu"));
        for (double w = 1; w < 40; w += 0.15) s.sampel(w, w < 2 ? 0 : Math.floor((w - 2) * 10)); // percepatan tetap 10 km/jam per detik
        dekat("0-60", s.t60, 6, 0.25); dekat("0-100", s.t100, 10, 0.25);
        dekat("400 m", s.t400, Math.sqrt(2 * 400 / (10 / 3.6)), 0.3); cek("selesai", s.tahap.equals("selesai"));

        // --- ujung ke ujung dengan mobil demo ---
        final Mesin m = new Mesin();
        m.setelBensin(2.0, 80, 0); m.setel(105, 0, 0, true);
        m.pantau("0C,0D,05,LPH,KML,BST,BAT");
        m.sambung("Demo", '0', new Mesin.Pabrik() { public Saluran buat() { return new Tiruan(5); } }, true);
        cek("demo aktif", tunggu(m, "aktif", 8000).equals("aktif"));
        cek("bensin terdeteksi", m.keadaan().contains("\"solar\":false,\"cara\":\"maf\",\"sumber\":\"tebak\""));
        File f = File.createTempFile("rek", ".csv");
        cek("mulai rekam", m.mulaiRekam(f, "0C,0D,05,BAT,5C"));
        m.minta("info"); m.minta("kode");
        Thread.sleep(6000);
        String h = m.hasil(), k = m.keadaan();
        cek("info " + h, h.contains("PYDEMO00000000001") && h.contains("ECM-EngineControl"));
        cek("kode", h.contains("\"P0301\"") && h.contains("\"P0420\"") && h.contains("\"P0171\"") && h.contains("permanen"));
        cek("beku", h.contains("\"beku\":{\"kode\":\"P0301\",\"nilai\":{\"04\":43.1373"));
        cek("rpm beku", h.contains("\"0C\":1875"));
        dekat("aki", m.nilai("BAT"), 14.1, 0.2);
        cek("nilai " + k, m.nilai("0C") > 700 && !Double.isNaN(m.nilai("LPH")));
        Thread.sleep(9000);
        m.minta("hapus"); Thread.sleep(700);
        cek("tolak hapus saat berjalan", m.hasil().contains("\"hasil\":\"berjalan\""));
        m.tutupRekaman();
        BufferedReader br = new BufferedReader(new FileReader(f)); String kep = br.readLine(); int n = 0; String akhir = "", r; while ((r = br.readLine()) != null) { n++; akhir = r; }
        cek("csv " + kep + " / " + akhir, n >= 13 && n <= 17 && kep.split(",").length == 5 && akhir.split(",").length == 5);
        m.putus(); cek("putus", m.tahap().equals("putus"));

        // --- mobil solar: dikenali sendiri, konsumsi dari beban mesin ---
        final Mesin so = new Mesin();
        so.muatTrip("10;1;60;60;50;10;5|0|0;0.5;9;0.9|0|0|0;0|0"); // bensin sudah punya catatan 10 km
        so.setelSolar(2.0, 240, 109, 0); so.setel(105, 0, 0, true); so.pantau("0C,0D,LPH,KMT");
        so.sambung("solar", '0', new Mesin.Pabrik() { public Saluran buat() { return new Tiruan(3, true); } }, false);
        cek("solar aktif", tunggu(so, "aktif", 8000).equals("aktif"));
        cek("solar terdeteksi " + so.keadaan(), so.keadaan().contains("\"bbm\":{\"solar\":true,\"cara\":\"beban\",\"sumber\":\"tebak\"}"));
        Thread.sleep(1500); dekat("solar langsam L/h", so.nilai("LPH"), 0.6, 0.2);
        so.minta("kode"); Thread.sleep(1000); cek("kode solar", so.hasil().contains("P0401") && so.hasil().contains("P2463") && so.hasil().contains("P0299") && so.hasil().contains("\"beku\":{\"kode\":\"P0401\""));
        Thread.sleep(12000); cek("solar jalan " + so.nilai("LPH"), so.nilai("LPH") > 1 && so.nilai("LPH") < 22);
        String sj = so.keadaan(); cek("trip solar terpisah", !sj.contains("\"a\":{\"km\":10"));
        so.setelBbm("bensin"); cek("pindah ke bensin", so.keadaan().contains("\"a\":{\"km\":10") && so.keadaan().contains("\"cara\":\"maf\",\"sumber\":\"atur\""));
        so.setelBbm("auto"); cek("kembali otomatis", so.keadaan().contains("\"solar\":true"));
        String tr = so.simpanTrip(); so.putus(); Mesin s2 = new Mesin(); s2.muatTrip(tr); cek("bahan bakar terakhir diingat", s2.keadaan().contains("\"solar\":true") && s2.simpanTrip().equals(tr));

        // --- mobil solar modern dengan sensor O2 lebar ---
        final String[] lam = {"C000"}; // lambda 1,5
        final Mesin sl = new Mesin(); sl.setelSolar(2.0, 240, 109, 0); sl.pantau("LPH,10,24");
        sl.sambung("solar lambda", '0', new Mesin.Pabrik() { public Saluran buat() { return new Tiruan(3, true) { @Override String jawab(String c) {
            if (c.startsWith("0101")) return "7E8064101000F0000"; // penanda mesin kompresi
            if (c.startsWith("0120")) return "7E8064120B001A001"; // 24 ada
            if (c.startsWith("0124")) return "7E8064124" + lam[0] + "8000";
            if (c.startsWith("0110")) return "7E804411007D0";     // 20 g/s
            if (c.startsWith("010C")) return "7E804410C1F40"; if (c.startsWith("0104")) return "7E8034104" + "40";
            return super.jawab(c); } }; } }, false);
        tunggu(sl, "aktif", 8000); Thread.sleep(1200);
        cek("lambda dipakai " + sl.keadaan(), sl.keadaan().contains("\"cara\":\"lambda\",\"sumber\":\"ecu\""));
        dekat("solar lambda 1,5", sl.nilai("LPH"), 20 * 3600 / (14.5 * 1.5 * 840), 0.02);
        lam[0] = "FFFF"; Thread.sleep(800);
        double tg = 64 / 255.0 * Math.min(240, 109 * 745.7 / (2000 * Math.PI / 30)) * (2000 * Math.PI / 30) / 1000 * 210 / 840;
        dekat("lambda mentok dibatasi tenaga", sl.nilai("LPH"), Math.min(20 * 3600 / (14.5 * 2 * 840), tg), 0.02); sl.putus();

        // --- mobil lama KWP2000 dengan adaptor yang gagal mencari protokol sendiri ---
        final Mesin q = new Mesin();
        q.setelBensin(2.0, 80, 0); q.setel(105, 0, 0, true);
        q.pantau("0C,0D,05");
        q.sambung("KWP", '0', new Mesin.Pabrik() { public Saluran buat() { return new Kwp(); } }, true);
        cek("kwp aktif", tunggu(q, "aktif", 20000).equals("aktif"));
        q.minta("info"); q.minta("kode"); Thread.sleep(3000);
        h = q.hasil();
        cek("kwp protokol " + q.keadaan(), q.keadaan().contains("KWP2000 (fast)") && q.nilai("0C") > 700);
        cek("kwp vin " + h, h.contains("1D4GP00R55B123456"));
        cek("kwp kode", h.contains("\"daftar\":[{\"kode\":\"P0301\",\"jenis\":\"tersimpan\",\"ecu\":\"10\"},{\"kode\":\"P0420\"") && h.contains("\"permanen\":false"));
        Kwp.mati = true;
        cek("kontak mati " + q.tahap(), tunggu(q, "tunggu", 30000).equals("tunggu"));
        Kwp.mati = false;
        cek("kontak nyala lagi", tunggu(q, "aktif", 30000).equals("aktif"));
        Kwp.terakhir.tutup();
        cek("adaptor lepas", tunggu(q, "ulang", 5000).equals("ulang"));
        cek("tersambung ulang", tunggu(q, "aktif", 20000).equals("aktif"));
        q.putus();

        // --- K-line yang rewel, seperti Peugeot 307 dengan KWP fast ---
        final KwpSulit[] ks = {null};
        final Mesin r5 = new Mesin(); r5.pantau("0C,0D,05");
        r5.sambung("sulit", '5', true, new Mesin.Pabrik() { public Saluran buat() { return ks[0] = new KwpSulit(); } }, true);
        cek("kwp fast rewel tersambung " + r5.tahap(), tunggu(r5, "aktif", 25000).equals("aktif")); Thread.sleep(1200);
        cek("kwp fast terbaca", r5.nilai("0C") > 700 && r5.keadaan().contains("KWP2000 (fast)"));
        cek("paksa tidak mencoba yang lain", !ks[0].dengar.toString().contains("ATSP6") && !ks[0].dengar.toString().contains("ATSP0")); r5.putus();
        final Mesin r6 = new Mesin();
        r6.sambung("sulit auto", '0', new Mesin.Pabrik() { public Saluran buat() { return new KwpSulit(); } }, true);
        cek("kwp rewel otomatis", tunggu(r6, "aktif", 25000).equals("aktif")); r6.putus();
        final Kwp307[] k7 = {null};
        for (char awal : new char[]{'0', '5'}) {
            final Mesin r7 = new Mesin(); r7.setelBensin(2.0, 80, 0); r7.setel(105, 0, 0, true); r7.pantau("0C,0D,05,0B,LPH");
            r7.sambung("307", awal, awal == '5', new Mesin.Pabrik() { public Saluran buat() { return k7[0] = new Kwp307(); } }, true);
            cek("307 tersambung " + r7.tahap(), tunggu(r7, "aktif", 15000).equals("aktif")); r7.minta("kode"); Thread.sleep(7000);
            String kd = r7.keadaan(), hz = r7.hasil();
            cek("307 suhu dari ECU mesin " + kd, r7.nilai("05") == 90); cek("307 rpm", r7.nilai("0C") == 800);
            cek("307 bensin dari MAP", kd.contains("\"solar\":false,\"cara\":\"map\"") && r7.nilai("LPH") > 0.5 && r7.nilai("LPH") < 2);
            cek("307 kode dua ECU " + hz, hz.contains("\"P0301\"") && hz.contains("\"P0730\"") && hz.contains("\"ecu\":\"24\"") && !hz.contains("P0000"));
            int la = (int) angka(kd, "laju"); cek("307 laju " + la, Kwp307.tanpaN ? la >= 4 : la >= 6);
            r7.minta("status"); Thread.sleep(600); hz = r7.hasil(); cek("307 status utama " + hz, hz.contains("\"utama\":true") && hz.contains("\"utama\":false"));
            r7.setelBensin(1997, 80, 0); Thread.sleep(6000); cek("cc tidak menghasilkan angka mustahil", Double.isNaN(r7.nilai("LPH")) || r7.nilai("LPH") < 5); r7.putus();
            Kwp307.tanpaN = true;
        }
        // --- kunci baru diputar ke ON setelah aplikasi menunggu; mesin tidak dinyalakan ---
        Kwp307.rpm = 0;
        for (int tunda : new int[]{6000, 24000}) { // saat diketuk, dan saat protokol lain sedang dicari
            Kwp307.off = true;
            final Mesin r8 = new Mesin(); r8.pantau("0C,05");
            r8.sambung("307", '5', new Mesin.Pabrik() { public Saluran buat() { return new Kwp307(); } }, true);
            Thread.sleep(tunda); cek("menunggu kunci " + r8.tahap(), r8.tahap().equals("tunggu"));
            Kwp307.off = false; long t8 = System.currentTimeMillis();
            String h8 = tunggu(r8, "aktif", 30000); long lama = System.currentTimeMillis() - t8;
            System.out.println("kunci ON setelah " + tunda + " ms: dikenali dalam " + lama + " ms");
            cek("dikenali cepat: " + lama + " ms", h8.equals("aktif") && lama < 9000);
            Thread.sleep(6000); cek("rpm nol terbaca", r8.nilai("0C") == 0 && r8.nilai("05") == 90); r8.putus();
        }
        Kwp307.rpm = 800;
        Mesin bb = new Mesin(); bb.muatTrip("10;99;60;60;50;10;5|1;99;1;1;1;1;1|1;5|0|0|0|0|20270101:10:99:60|"); bb.bersihkanBbm();
        cek("liter dibersihkan, jarak tetap", bb.keadaan().contains("\"a\":{\"km\":10,\"l\":0,") && bb.simpanTrip().contains("20270101:10.0:0.0:60.0"));
        p = Elm.rakit(Arrays.asList("486B10410C1AF8"), false, false, false); cek("ISO tanpa checksum", p.get(0).data.length == 4);
        p = Elm.rakit(Arrays.asList("86F1104100BE3EF811", "86F124410098180000"), false, false); cek("baris asli 307", p.size() == 2 && p.get(0).data.length == 6 && p.get(0).data[5] == 0x11 && p.get(1).ecu.equals("24"));
        p = Elm.rakit(Arrays.asList("86F1104100BE3E"), false, false); cek("KWP terpotong dibuang", p.isEmpty());
        cek("awalan sebaris", Elm.rapikan("BUS INIT: ....OK83F110410C1", "x").get(0).equals("83F110410C1") && Elm.rapikan("BUSINIT: OK", "x").isEmpty() && Elm.rapikan("BUS INIT: ...ERROR", "x").size() == 1 && Elm.rapikan("BUS INIT: 86F1104100", "x").get(0).equals("86F1104100"));

        // --- ELM327-emulator (program pihak lain) lewat TCP ---
        if (x.length > 0) {
            final int port = Integer.parseInt(x[0]);
            final Mesin e = new Mesin();
            e.setelBensin(1.8, 80, 0); e.setel(105, 0, 0, true);
            e.pantau("0C,0D,05,10,11,LPH");
            e.sambung("emulator", '0', new Mesin.Pabrik() { public Saluran buat() { return new Tcp("127.0.0.1", port); } }, false);
            cek("emulator aktif: " + e.keadaan(), tunggu(e, "aktif", 40000).equals("aktif"));
            e.minta("info"); e.minta("kode");
            Thread.sleep(6000);
            System.out.println(e.keadaan()); System.out.println(e.hasil());
            System.out.println(e.log.semua());
            e.putus();
        }
        System.out.println(ok + " lolos, " + gagal + " gagal");
        System.exit(gagal == 0 ? 0 : 1);
    }

    /** K-line: kepala 3 byte + checksum, ATSP0 tidak bekerja, hanya protokol 5 yang menjawab. */
    static class Kwp extends Tiruan {
        static volatile boolean mati; static Kwp terakhir; char p = '0';
        Kwp() { super(5); terakhir = this; }
        static String b(String data) {
            String s = String.format("%02XF110", 0x80 + data.length() / 2) + data; int n = 0;
            for (int i = 0; i < s.length(); i += 2) n += Integer.parseInt(s.substring(i, i + 2), 16);
            return s + String.format("%02X", n & 255);
        }
        @Override String jawab(String c) {
            if (c.startsWith("ATSP")) { p = c.charAt(4); return "OK"; }
            if (c.equals("ATDPN")) return "A0";
            if (c.startsWith("AT")) return super.jawab(c);
            if (p != '5' || mati) return p <= '5' && p > '0' ? "BUS INIT: ...ERROR" : "SEARCHING...\rUNABLE TO CONNECT";
            if (c.equals("03")) return b("43030104200000");
            if (c.equals("07") || c.equals("0A")) return "NO DATA";
            if (c.equals("0902")) return b("49020100000031") + "\r" + b("49020244344750") + "\r" + b("49020330305235") + "\r" + b("49020435423132") + "\r" + b("49020533343536");
            String r = super.jawab(c);
            if (!r.startsWith("7E8") || r.contains("\r")) return "NO DATA";
            int n = Integer.parseInt(r.substring(3, 5), 16);
            return b(r.substring(5, 5 + 2 * n));
        }
    }

    /** ECU K-line lambat: salam pertama gagal, pertanyaan pertama hilang, awalan BUS INIT sebaris dengan data, panjang di byte keempat. */
    static final class KwpSulit extends Kwp {
        int salam, tanya; boolean buka; final StringBuilder dengar = new StringBuilder();
        @Override String jawab(String c) {
            dengar.append(c).append(' ');
            if (c.startsWith("ATSP") || c.equals("ATPC")) { buka = false; return super.jawab(c); }
            if (c.startsWith("AT") && !c.equals("ATFI")) return super.jawab(c);
            if (p != '5') return super.jawab(c);
            String awal = "";
            if (!buka) { if (++salam == 1) return "BUS INIT: ...ERROR"; buka = true; awal = "BUS INIT: ....OK"; if (c.equals("ATFI")) return "BUSINIT: OK"; }
            if (c.equals("ATFI")) return "BUS INIT: OK";
            if (++tanya == 1) return "NO DATA";
            String r = super.jawab(c);
            if (r.length() < 8 || !r.startsWith("8") || r.contains("\r")) return awal + r;
            String d = r.substring(6, r.length() - 2), s = "80F110" + String.format("%02X", d.length() / 2) + d; int n = 0;
            for (int i = 0; i < s.length(); i += 2) n += Integer.parseInt(s.substring(i, i + 2), 16);
            return awal + s + String.format("%02X", n & 255);
        }
    }
    /** Adaptor hidup, mobil bungkam di semua protokol; aki 13,7 V. */
    static final class KwpMati extends Kwp {
        @Override String jawab(String c) {
            if (c.equals("ATRV")) return "13.7V"; if (c.startsWith("AT")) return super.jawab(c);
            return p == '5' ? "BUS INIT: ...ERROR" : p == '4' || p == '3' ? "BUS INIT: ...OK\rNO DATA" : p == '0' ? "SEARCHING...\rUNABLE TO CONNECT" : "CAN ERROR";
        }
    }

    /** Peugeot 307 SW asli menurut catatan 1 Jan 2027: dua ECU (10 dan 24), ELM327 v2.1 tiruan tanpa checksum dan tanpa ATFI. */
    static final class Kwp307 extends Kwp {
        boolean buka; int tanpaAkhiran, st = 50; static boolean tanpaN; static volatile boolean off; static volatile int rpm = 800; static volatile long aktifSejak;
        static String k(String ecu, String data) { return String.format("%02XF1%s", 0x80 + data.length() / 2, ecu) + data; }
        @Override String jawab(String c) {
            if (c.equals("ATZ") || c.equals("ATI")) return "ELM327 v2.1";
            if (c.equals("ATFI") || c.equals("ATSI")) return "?";
            if (c.startsWith("ATST")) { st = Integer.parseInt(c.substring(4), 16); return "OK"; }
            if (c.startsWith("ATSP")) { buka = false; return super.jawab(c); }
            if (c.startsWith("AT")) return super.jawab(c);
            if (c.startsWith("01")) {
                if (tanpaN && c.length() > 4) return "?";
                // Waktu khas K-line: jeda 55 ms, tiap ECU sekitar 30 ms, lalu ELM menunggu batas ST bila tidak tahu jumlah jawabannya.
                try { Thread.sleep(55 + 60 + (c.length() > 4 ? 0 : st * 4)); } catch (InterruptedException x) { return ""; }
            }
            if (p == '4' || p == '3') return "BUS INIT:  . . .UNABLE TO CONNECT";
            if (p != '5') return "CAN ERROR";
            if (off) { buka = false; return "BUS INIT: ...ERROR"; }
            String awal = buka ? "" : "BUS INIT: OK\r"; buka = true;
            if (c.startsWith("01") && c.length() == 4 && !c.equals("0100")) tanpaAkhiran++;
            String q = c.length() > 4 ? c.substring(0, 4) : c;
            if (q.equals("0100")) return awal + k("10", "4100BE3EF811") + "\r" + k("24", "410098180000");
            if (q.equals("0120")) return k("10", "412080000000");
            if (q.equals("0101")) return k("10", "410181076504") + "\r" + k("24", "410100080000");
            if (q.equals("03")) return k("10", "43030100000000") + "\r" + k("24", "43073000000000");
            if (q.equals("07")) return k("10", "47000000000000") + "\r" + k("24", "47000000000000");
            if (q.equals("0105")) return k("24", "41056E") + "\r" + k("10", "410582"); // transmisi 70, mesin 90
            if (q.equals("010C")) return k("24", String.format("410C%04X", rpm * 4)) + "\r" + k("10", String.format("410C%04X", rpm * 4));
            if (q.equals("010D")) return k("10", "410D00") + "\r" + k("24", "410D00");
            if (q.equals("010B")) return k("10", "410B1E"); if (q.equals("010F")) return k("10", "410F4B");
            return "NO DATA";
        }
    }

    static final class Tcp implements Saluran {
        final String h; final int p; java.net.Socket s;
        Tcp(String h, int p) { this.h = h; this.p = p; }
        public void buka() throws IOException { s = new java.net.Socket(h, p); }
        public InputStream masuk() throws IOException { return s.getInputStream(); }
        public OutputStream keluar() throws IOException { return s.getOutputStream(); }
        public void tutup() { try { if (s != null) s.close(); } catch (IOException e) { } }
    }
}
