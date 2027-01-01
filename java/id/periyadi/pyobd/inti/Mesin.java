package id.periyadi.pyobd.inti;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Jantung aplikasi: menyambung, menyiapkan adaptor, mencari protokol mobil, lalu membaca sensor bergiliran.
 * Java murni, jadi bisa diuji di komputer terhadap ELM327 tiruan.
 */
public final class Mesin {
    /** Membuat saluran baru setiap kali menyambung (ulang). */
    public interface Pabrik { Saluran buat(); }

    public final Log log = new Log();
    private final Object kunci = new Object();
    private volatile Thread kerja;
    private volatile int sesi;
    private volatile Saluran saluran;

    // Keadaan yang dibaca tampilan; dijaga oleh kunci.
    private String tahap = "putus", pesan = "", namaAdaptor = "", versiElm = "", namaProtokol = "";
    private char protokolIngat = '0';
    private final Map<String, Double> nilai = new LinkedHashMap<String, Double>();
    private final Map<String, Long> waktu = new HashMap<String, Long>();
    private final TreeSet<Integer> dukung = new TreeSet<Integer>();
    private int seriSensor, seriHasil, laju;
    private String tugasJalan = "";
    private final Map<String, String> hasil = new LinkedHashMap<String, String>();

    // Permintaan tampilan
    private final Set<String> pantau = new LinkedHashSet<String>();
    private final LinkedBlockingQueue<String> tugas = new LinkedBlockingQueue<String>();
    private boolean modeSprint;

    // Setelan
    /** Setelan mesin per bahan bakar: 0 = bensin, 1 = solar. */
    private final double[] isiSilinder = {1.6, 2.0}, koreksi = {1, 1};
    private double ve = 80, torsi = 240, tenaga = 100;
    private String modeBbm = "auto";
    private boolean terdeteksiSolar;
    /** Bahan bakar yang sedang dipakai menghitung; trip dan konsumsi kedua jenis dicatat terpisah. */
    private int f;
    /** atur, ecu, tebak, atau kosong bila belum pernah tersambung. */
    private String sumberBbm = "";
    private double batasSuhu = 105, batasLaju, batasRpm;
    private boolean cekAki = true;

    // Perhitungan
    private final Trip[] a = {new Trip(), new Trip()}, b = {new Trip(), new Trip()};
    private final Irit[] irit = {new Irit(), new Irit()};
    private final Harian[] harian = {new Harian(), new Harian()};
    private final Sprint sprint = new Sprint();
    private double lajuLalu;
    private long waktuLaju;
    private final Map<String, Long> ingat = new LinkedHashMap<String, Long>();
    private long akiRendahSejak;

    // Rekaman
    private Writer tulis;
    private File berkas;
    private List<String> kolom = new ArrayList<String>();
    private long rekAwal, rekLalu;
    private int rekBaris;

    private final Map<Integer, Long> jatuhTempo = new HashMap<Integer, Long>();
    private final Map<Integer, Integer> kosong = new HashMap<Integer, Integer>();
    private int ecuMenjawab;
    private boolean akhiran;
    private String batasTunggu = "32";
    /** ECU dengan sensor terbanyak, yaitu ECU mesin; jawabannya didahulukan dari modul lain seperti transmisi. */
    private String ecuUtama = "";
    /** Berapa ECU yang menjawab tiap sensor. */
    private final Map<Integer, Integer> penjawab = new HashMap<Integer, Integer>();
    private int jedaUlang = 2000;

    private static long ms() { return System.nanoTime() / 1000000L; }

    // ---------- Kendali dari tampilan ----------

    public void sambung(String nama, char protokolTerakhir, Pabrik pabrik, boolean sambungUlang) { sambung(nama, protokolTerakhir, false, pabrik, sambungUlang); }

    /** hanyaItu = pakai protokol yang dipilih pengguna, jangan mencoba yang lain. */
    public void sambung(String nama, char protokolTerakhir, boolean hanyaItu, final Pabrik pabrik, final boolean sambungUlang) {
        putus();
        synchronized (kunci) {
            namaAdaptor = nama;
            protokolIngat = protokolTerakhir;
            paksa = hanyaItu;
            hasilCoba = "{}";
            bersihkan();
            tahap = "menyambung"; pesan = "";
        }
        final int s = ++sesi;
        Thread t = new Thread("mesin-obd") {
            @Override public void run() { jalankan(s, pabrik, sambungUlang); }
        };
        kerja = t;
        t.start();
    }

    public void putus() {
        sesi++;
        Saluran x = saluran;
        if (x != null) x.tutup();
        Thread t = kerja;
        if (t != null) t.interrupt();
        kerja = null;
        tugas.clear();
        synchronized (kunci) { tahap = "putus"; pesan = ""; tugasJalan = ""; nilai.clear(); waktu.clear(); ingat.clear(); sprint.matikan(); modeSprint = false; }
        tutupRekaman();
    }

    private void bersihkan() {
        nilai.clear(); waktu.clear(); dukung.clear(); hasil.clear(); ingat.clear();
        versiElm = ""; namaProtokol = ""; laju = 0; seriSensor++; seriHasil++;
        waktuLaju = 0; akiRendahSejak = 0;
    }

    /** Daftar id sensor yang sedang tampil di layar. */
    public void pantau(String daftar) {
        synchronized (kunci) {
            pantau.clear();
            for (String s : daftar.split(",")) if (Pid.SEMUA.containsKey(s)) pantau.add(s);
        }
    }

    /** kode, hapus, info, beku */
    public void minta(String nama) {
        if (!tugas.contains(nama)) tugas.add(nama);
    }

    /** Membuang catatan liter yang salah hitung; jarak dan waktu tetap. */
    public void bersihkanBbm() {
        synchronized (kunci) {
            a[f].liter = a[f].kmBbm = b[f].liter = b[f].kmBbm = 0;
            irit[f].reset();
            harian[f].hapusLiter();
            nilai.remove("KMT"); waktu.remove("KMT");
        }
    }

    public void setelBensin(double liter, double ve, double koreksiPersen) {
        synchronized (kunci) { isiSilinder[0] = liter; this.ve = ve; koreksi[0] = 1 + koreksiPersen / 100; }
    }

    /** torsi puncak dalam Nm dan tenaga puncak dalam hp, dari brosur mobil. */
    public void setelSolar(double liter, double torsi, double tenaga, double koreksiPersen) {
        synchronized (kunci) { isiSilinder[1] = liter; this.torsi = torsi; this.tenaga = tenaga; koreksi[1] = 1 + koreksiPersen / 100; }
    }

    /** auto, bensin, atau solar. */
    public void setelBbm(String mode) {
        synchronized (kunci) { modeBbm = mode; pakaiBbm(); }
    }

    private void pakaiBbm() {
        int baru = modeBbm.equals("solar") ? 1 : modeBbm.equals("bensin") ? 0 : sumberBbm.length() == 0 ? f : terdeteksiSolar ? 1 : 0;
        if (baru == f) return;
        f = baru;
        seriSensor++;
        nilai.remove("LPH"); nilai.remove("KML"); nilai.remove("KMT");
        waktu.remove("LPH"); waktu.remove("KML"); waktu.remove("KMT");
    }

    public void setel(double batasSuhu, double batasLaju, double batasRpm, boolean cekAki) {
        synchronized (kunci) {
            this.batasSuhu = batasSuhu; this.batasLaju = batasLaju; this.batasRpm = batasRpm; this.cekAki = cekAki;
        }
    }

    public void resetTrip(String yang) { synchronized (kunci) { ("B".equals(yang) ? b : a)[f].reset(); } }
    public String simpanTrip() { synchronized (kunci) { 
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 2; i++) s.append(a[i].simpan()).append('|').append(b[i].simpan()).append('|').append(irit[i].simpan()).append('|');
        return s.append(f).append('|').append(harian[0].simpan()).append('|').append(harian[1].simpan()).toString();
    } }
    public void muatTrip(String s) {
        // Sebelum 0.1.2 hanya ada satu kelompok (bensin); bagian yang tidak ada dimulai dari nol.
        String[] p = s.split("\\|");
        synchronized (kunci) {
            for (int i = 0; i < 2; i++) {
                a[i].muat(p.length > 3 * i ? p[3 * i] : "");
                b[i].muat(p.length > 3 * i + 1 ? p[3 * i + 1] : "");
                irit[i].muat(p.length > 3 * i + 2 ? p[3 * i + 2] : "");
            }
            for (int i = 0; i < 2; i++) harian[i].muat(p.length > 7 + i ? p[7 + i] : "");
            f = p.length > 6 && p[6].equals("1") ? 1 : 0;
            pakaiBbm();
        }
    }

    public void sprint(boolean nyala) {
        synchronized (kunci) { modeSprint = nyala; if (nyala) sprint.siapkan(); else sprint.matikan(); }
    }

    public String tahap() { synchronized (kunci) { return tahap; } }
    public boolean merekam() { synchronized (kunci) { return tulis != null; } }
    public char protokol() { synchronized (kunci) { return protokolIngat; } }

    /** Peringatan yang sedang aktif, dipisah koma. */
    public String peringatan() {
        synchronized (kunci) {
            StringBuilder s = new StringBuilder();
            for (String k : ingat.keySet()) { if (s.length() > 0) s.append(','); s.append(k); }
            return s.toString();
        }
    }

    public double nilai(String id) { synchronized (kunci) { Double d = nilai.get(id); return d == null ? Double.NaN : d; } }

    public String keadaan() {
        long k = ms();
        synchronized (kunci) {
            Json n = new Json();
            for (Map.Entry<String, Double> e : nilai.entrySet()) {
                n.mentah(e.getKey(), "[" + Json.angka(e.getValue()) + "," + (k - waktu.get(e.getKey())) + "]");
            }
            Json j = new Json().t("tahap", tahap).t("pesan", pesan).t("adaptor", namaAdaptor).t("elm", versiElm)
                    .t("protokol", namaProtokol).a("laju", laju).a("seriSensor", seriSensor).a("seriHasil", seriHasil)
                    .t("tugas", tugasJalan).mentah("coba", hasilCoba).y("paksa", paksa).t("ingat", peringatan()).mentah("nilai", n.toString())
                    .mentah("a", a[f].json()).mentah("b", b[f].json()).mentah("irit", irit[f].json())
                    .mentah("bbm", new Json().y("solar", f == 1).t("cara", cara()).t("sumber", modeBbm.equals("auto") ? sumberBbm : "atur").toString()).mentah("sprint", sprint.json());
            if (tulis != null) j.mentah("rekam", new Json().t("nama", berkas.getName()).a("s", (k - rekAwal) / 1000).a("baris", rekBaris).toString());
            return j.toString();
        }
    }

    /** Sensor yang bisa dibaca di mobil ini, termasuk nilai turunan. */
    public String sensor() {
        synchronized (kunci) {
            StringBuilder s = new StringBuilder("[");
            for (Pid p : Pid.SEMUA.values()) {
                if (s.length() > 1) s.append(',');
                s.append(new Json().t("id", p.id).t("nama", p.nama).t("name", p.name).t("satuan", p.satuan)
                        .a("min", p.min).a("maks", p.maks).a("desimal", p.desimal).y("ada", ada(p.id)));
            }
            return s.append("]").toString();
        }
    }

    /** Pemakaian per hari selama 7 hari terakhir untuk bahan bakar yang aktif. */
    public String harian() { synchronized (kunci) { return harian[f].json(java.util.Calendar.getInstance(), 7); } }

    public String hasil() {
        synchronized (kunci) {
            Json j = new Json();
            for (Map.Entry<String, String> e : hasil.entrySet()) j.mentah(e.getKey(), e.getValue());
            return j.toString();
        }
    }

    private boolean punya(int k) { return dukung.contains(k); }

    /** Sensor O2 lebar pertama yang memberi lambda, atau 0. */
    private int lambda() {
        for (int i = 0; i < 8; i++) { if (punya(0x24 + i)) return 0x24 + i; if (punya(0x34 + i)) return 0x34 + i; }
        return 0;
    }

    private String caraTenaga() {
        if (!punya(0x0C)) return "";
        return punya(0x62) && punya(0x63) ? "torsi" : punya(0x04) ? "beban" : "";
    }

    /** Cara menghitung konsumsi di mobil ini, dari yang paling teliti. Kosong = tidak bisa. */
    private String cara() {
        if (punya(0x5E)) return "ecu";
        if (f == 0) return punya(0x10) ? "maf" : punya(0x0B) && punya(0x0F) && punya(0x0C) ? "map" : "";
        // Mesin solar selalu kelebihan udara, jadi aliran udara saja tidak menunjukkan banyaknya BBM.
        return punya(0x10) && lambda() > 0 ? "lambda" : caraTenaga();
    }

    private boolean ada(String id) {
        if (id.equals("BAT")) return true;
        if (id.equals("LPH")) return cara().length() > 0;
        if (id.equals("KML") || id.equals("KMT")) return ada("LPH") && punya(0x0D);
        if (id.equals("BST")) return punya(0x0B);
        Pid p = Pid.SEMUA.get(id);
        return p != null && punya(p.kode);
    }

    // ---------- Rekaman ----------

    public boolean mulaiRekam(File f, String idKolom) {
        tutupRekaman();
        synchronized (kunci) {
            try {
                kolom = new ArrayList<String>();
                for (String s : idKolom.split(",")) if (Pid.SEMUA.containsKey(s) && ada(s) && !kolom.contains(s)) kolom.add(s);
                if (kolom.isEmpty()) return false;
                Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8");
                StringBuilder h = new StringBuilder("detik");
                for (String s : kolom) {
                    Pid p = Pid.SEMUA.get(s);
                    h.append(',').append(p.nama.replace(",", "")).append(" [").append(p.satuan).append("]{").append(p.id).append('}');
                }
                w.write(h + "\n");
                berkas = f; rekAwal = ms(); rekLalu = rekAwal - 1000; rekBaris = 0;
                tulis = w;
                return true;
            } catch (IOException e) {
                return false;
            }
        }
    }

    public void tutupRekaman() {
        synchronized (kunci) {
            if (tulis != null) try { tulis.close(); } catch (IOException e) { /* penyimpanan penuh; baris sebelumnya tetap ada */ }
            tulis = null;
        }
    }

    private void rekam(long k) {
        synchronized (kunci) {
            if (tulis == null || k - rekLalu < 1000 || !tahap.equals("aktif")) return;
            rekLalu = k;
            StringBuilder s = new StringBuilder(String.format(java.util.Locale.US, "%.1f", (k - rekAwal) / 1000.0));
            for (String id : kolom) {
                Long w = waktu.get(id);
                s.append(',');
                // Nilai yang sudah basi dikosongkan, bukan diulang seolah baru.
                if (w != null && k - w < 15000) s.append(Json.angka(nilai.get(id)).replace("null", ""));
            }
            try { tulis.write(s.append('\n').toString()); rekBaris++; if (rekBaris % 10 == 0) tulis.flush(); }
            catch (IOException e) { tutupRekaman(); pesan = "rekamGagal"; }
        }
    }

    // ---------- Thread mesin ----------

    private boolean hidup(int s) { return s == sesi; }

    private void tahap(int s, String t, String p) {
        synchronized (kunci) { if (hidup(s)) { tahap = t; pesan = p; } }
    }

    private void jalankan(int s, Pabrik pabrik, boolean ulang) {
        boolean pernah = false;
        jedaUlang = 2000;
        while (hidup(s)) {
            Saluran x = pabrik.buat();
            saluran = x;
            String sebab;
            try {
                tahap(s, "menyambung", "");
                log.tulis("menyambung ke " + namaAdaptor);
                x.buka();
                if (!hidup(s)) { x.tutup(); return; }
                Elm elm = new Elm(x.masuk(), x.keluar(), log);
                tahap(s, "menyiapkan", "");
                siapkan(elm);
                pernah = true;
                jedaUlang = 2000;
                layani(s, elm);
                sebab = "";
            } catch (BukanElm e) {
                sebab = "bukanElm";
            } catch (Elm.Bisu e) {
                sebab = "bisu";
            } catch (IOException e) {
                log.tulis("galat: " + e.getMessage());
                sebab = pernah ? "terputus" : "takTersambung";
            } catch (RuntimeException e) {
                log.tulis("galat program: " + e);
                sebab = "terputus";
            }
            x.tutup();
            if (!hidup(s)) return;
            synchronized (kunci) { nilai.clear(); waktu.clear(); ingat.clear(); waktuLaju = 0; tugasJalan = ""; laju = 0; }
            if (!ulang || sebab.equals("bukanElm")) { tahap(s, "galat", sebab); return; }
            tahap(s, "ulang", sebab);
            try { Thread.sleep(jedaUlang); } catch (InterruptedException e) { if (!hidup(s)) return; }
            jedaUlang = Math.min(15000, jedaUlang * 2);
        }
    }

    private static final class BukanElm extends IOException { BukanElm() { super("bukan ELM327"); } }

    private void siapkan(Elm e) throws IOException {
        // Sisa jawaban dari sambungan sebelumnya bisa menggeser semua jawaban berikutnya; biarkan masuk dulu lalu dibuang.
        tidur(300);
        List<String> r = e.perintah("ATZ", 6000);
        if (r.isEmpty()) r = e.perintah("ATZ", 6000);
        // Sebagian tiruan menjawab ATZ dengan sampah; ATI lebih bisa dipercaya.
        String v = "";
        for (String t : r) if (t.toUpperCase().contains("ELM")) v = t;
        e.perintah("ATE0", 2000);
        if (v.length() == 0) for (String t : e.perintah("ATI", 2000)) if (!t.equals("?")) v = t;
        if (v.length() == 0) throw new BukanElm();
        e.perintah("ATL0", 2000);
        e.perintah("ATS0", 2000);
        List<String> h = e.perintah("ATH1", 2000);
        if (!h.contains("OK")) throw new BukanElm();
        e.perintah("ATAT1", 2000);
        synchronized (kunci) { versiElm = v; }
        bacaAki(e);
    }

    private void bacaAki(Elm e) throws IOException {
        e.senyap = true;
        List<String> r = e.perintah("ATRV", 2000);
        e.senyap = false;
        for (String t : r) {
            try {
                double v = Double.parseDouble(t.toUpperCase().replace("V", "").trim());
                if (v > 3 && v < 40) simpan("BAT", v);
            } catch (NumberFormatException x) {
                // adaptor tanpa pengukur tegangan
            }
        }
    }

    /** Urutan mencoba: CAN yang paling umum, lalu K-line mobil awal 2000-an, lalu sisanya. */
    private static final String COBA = "654387912";
    /** Hasil putaran pencarian terakhir, {nomor protokol: galat}, untuk ditampilkan bila gagal. */
    private final Map<String, String> percobaan = new LinkedHashMap<String, String>();
    private String hasilCoba = "{}";
    private boolean paksa;
    /** Adaptor tidak mengenal ATFI/ATSI; salam tetap dikirim sendiri bersama permintaan pertama. */
    private boolean tanpaSalam;

    private static boolean sah(char p) { return p >= '1' && p <= '9'; }

    /**
     * Menunggu sampai mobil menjawab. Protokol yang pernah berhasil (atau dipilih pengguna) terus diketuk, termasuk di sela
     * pencarian protokol lain, supaya mobil dikenali beberapa detik setelah kunci diputar ke ON. false = sesi dihentikan.
     */
    private boolean cari(int s, Elm e) throws IOException {
        tahap(s, "mencari", "");
        for (int putaran = 0; hidup(s); putaran++) {
            char p = protokolIngat;
            percobaan.clear();
            if (sah(p)) {
                if (putaran == 0 && coba(s, e, p, paksa ? 3 : 2)) return true;
                catatCoba();
                tahap(s, "tunggu", "");
                tugas.clear();
                // Mobil yang sama hampir selalu hanya belum di-ON-kan; protokol lain baru dicari setelah cukup lama diketuk.
                if (ketuk(s, e, p, ms() + (putaran == 0 ? 15000 : 60000))) return true;
            }
            if (!paksa && hidup(s)) {
                if (!sah(p)) tahap(s, "mencari", "");
                if (cariSemua(s, e, p)) return true;
                catatCoba();
            }
            if (!sah(p)) {
                tahap(s, "tunggu", "");
                tugas.clear();
                long sampai = ms() + 4000;
                while (hidup(s) && ms() < sampai) { bacaAki(e); tidur(1300); }
            }
        }
        return false;
    }

    private void catatCoba() {
        Json j = new Json();
        for (Map.Entry<String, String> x : percobaan.entrySet()) j.t(x.getKey(), x.getValue());
        synchronized (kunci) { hasilCoba = j.toString(); }
    }

    /** Mengetuk satu protokol sampai batas waktu; paling sedikit sekali. */
    private boolean ketuk(int s, Elm e, char p, long sampai) throws IOException {
        boolean kline = p >= '3' && p <= '5';
        e.perintah("ATPC", 2000);
        if (!e.perintah("ATSP" + p, 2000).contains("OK")) { percobaan.put("" + p, "DITOLAK"); tidur(1000); return false; }
        e.perintah(kline ? "ATSTFF" : "ATST32", 2000);
        do {
            e.jalurTerbuka = false;
            if (sapa(e, p, 12000)) return true;
            percobaan.put("" + p, e.jalurTerbuka && e.galat.equals("NO DATA") ? "TERBUKA" : e.galat);
            if (ms() >= sampai) break;
            bacaAki(e);
            tidur(e.jalurTerbuka ? 5300 : 1200);
        } while (hidup(s));
        return false;
    }

    private boolean cariSemua(int s, Elm e, char p) throws IOException {
        for (int i = 0; i < COBA.length() && hidup(s); i++) {
            char c = COBA.charAt(i);
            if (c == p) continue;
            if (coba(s, e, c, c >= '3' && c <= '5' ? 2 : 1)) return true;
            if (sah(p) && hidup(s) && ketuk(s, e, p, 0)) return true;
        }
        if (!hidup(s)) return false;
        // Terakhir, serahkan pencarian kepada adaptor.
        e.perintah("ATSP0", 2000);
        e.perintah("0100", 35000);
        char d = nomorProtokol(e);
        return d != '0' && sapa(e, d, 12000);
    }

    private boolean coba(int s, Elm e, char p, int kali) throws IOException {
        synchronized (kunci) { if (hidup(s)) pesan = "coba" + p; }
        boolean kline = p >= '3' && p <= '5';
        e.perintah("ATPC", 2000);
        if (!e.perintah("ATSP" + p, 2000).contains("OK")) { percobaan.put("" + p, "DITOLAK"); return false; }
        // ECU K-line lama bisa butuh hampir satu detik untuk jawaban pertama.
        e.perintah(kline ? "ATSTFF" : "ATST32", 2000);
        e.jalurTerbuka = false;
        for (int i = 0; i < kali && hidup(s); i++) {
            if (i > 0) {
                // Sesi yang sempat terbuka baru ditutup ECU setelah 5 detik; sebelum itu salam baru ditolak.
                tidur(!kline ? 300 : e.jalurTerbuka ? 5300 : 1500);
                e.jalurTerbuka = false;
                if (kline && !tanpaSalam) tanpaSalam = e.perintah(p == '5' ? "ATFI" : "ATSI", 12000).contains("?");
            }
            if (sapa(e, p, 12000)) return true;
            percobaan.put("" + p, e.jalurTerbuka && e.galat.equals("NO DATA") ? "TERBUKA" : e.galat);
        }
        return false;
    }

    /**
     * Mengukur cara tercepat yang tetap menerima jawaban semua ECU. Angka di belakang perintah (mis. 010C2) memberi tahu ELM
     * berapa jawaban yang ditunggu; bila adaptor tidak mengenalnya, batas tunggunya yang dipendekkan.
     */
    private void aturKecepatan(Elm e, int pid, boolean kline) throws IOException {
        int n = pid == 0 || !penjawab.containsKey(pid) ? ecuMenjawab : penjawab.get(pid);
        // {pakai akhiran, batas tunggu x 4 ms}. Di K-line ECU wajib menjawab dalam 50 ms, jadi 100 ms sudah cukup longgar.
        String[][] cara = kline ? new String[][]{{"1", "32"}, {"", "19"}, {"", "32"}, {"", "64"}} : new String[][]{{"1", "32"}, {"", "32"}};
        long terbaik = Long.MAX_VALUE;
        akhiran = false;
        batasTunggu = kline ? "64" : "32";
        for (String[] c : cara) {
            e.perintah("ATST" + c[1], 2000);
            boolean utuh = true;
            long mulai = ms();
            for (int i = 0; i < 3 && utuh; i++) {
                int dapat = 0;
                for (Elm.Pesan m : e.minta(String.format("01%02X", pid) + (c[0].length() > 0 ? Integer.toHexString(Math.min(9, n)) : ""), 4000)) {
                    if (m.data.length > 1 && m.data[0] == 0x41 && m.data[1] == pid) dapat++;
                }
                utuh = c[0].length() > 0 ? dapat == n : dapat >= n;
            }
            long lama = (ms() - mulai) / 3;
            log.tulis("ukur: " + (c[0].length() > 0 ? "akhiran " + n : "tanpa akhiran") + ", ST" + c[1] + " = " + (utuh ? lama + " ms" : "tidak utuh"));
            // Harus jelas lebih cepat supaya pilihan tidak ditentukan oleh naik turunnya Bluetooth.
            if (utuh && lama < terbaik * 0.9) { terbaik = lama; akhiran = c[0].length() > 0; batasTunggu = c[1]; }
        }
        e.perintah("ATST" + batasTunggu, 2000);
    }

    private char nomorProtokol(Elm e) throws IOException {
        for (String t : e.perintah("ATDPN", 2000)) {
            t = t.trim().toUpperCase();
            if (t.length() == 2 && t.charAt(0) == 'A') t = t.substring(1);
            if (t.length() == 1 && t.charAt(0) >= '1' && t.charAt(0) <= '9') return t.charAt(0);
        }
        return '0';
    }

    private static final String[] PROTOKOL = {"", "SAE J1850 PWM", "SAE J1850 VPW", "ISO 9141-2", "KWP2000 (5 baud)", "KWP2000 (fast)",
            "CAN 11 bit, 500 kbps", "CAN 29 bit, 500 kbps", "CAN 11 bit, 250 kbps", "CAN 29 bit, 250 kbps"};

    private boolean sapa(Elm e, char p, int batas) throws IOException {
        e.protokol = p;
        TreeSet<Integer> punya = new TreeSet<Integer>();
        Map<String, Integer> ecu = new LinkedHashMap<String, Integer>();
        Map<Integer, Integer> jawab = new HashMap<Integer, Integer>();
        int dasar = 0;
        while (dasar <= 0xC0) {
            boolean lanjut = false;
            int k = dasar;
            List<Elm.Pesan> r = new ArrayList<Elm.Pesan>();
            for (int ulang = 0; ulang < 3 && r.isEmpty(); ulang++) {
                for (Elm.Pesan m : e.minta(String.format("01%02X", k), dasar == 0 ? batas : 4000)) {
                    if (m.data.length >= 6 && m.data[0] == 0x41 && m.data[1] == k) r.add(m);
                }
                // Pertanyaan pertama sering hilang setelah jalur K-line baru terbuka, jadi diulang; selain itu langsung menyerah.
                if (dasar == 0 && r.isEmpty() && !e.jalurTerbuka && !e.galat.equals("STOPPED") && !e.galat.equals("DATA ERROR")) break;
            }
            for (Elm.Pesan m : r) {
                if (!ecu.containsKey(m.ecu)) ecu.put(m.ecu, 0);
                for (int i = 0; i < 32; i++) {
                    if ((m.data[2 + i / 8] >> (7 - i % 8) & 1) == 0) continue;
                    int id = k + i + 1;
                    if (i == 31) { lanjut = true; continue; }
                    punya.add(id);
                    ecu.put(m.ecu, ecu.get(m.ecu) + 1);
                    jawab.put(id, jawab.containsKey(id) ? jawab.get(id) + 1 : 1);
                }
            }
            if (dasar == 0 && ecu.isEmpty()) return false;
            if (!lanjut) break;
            dasar += 0x20;
        }
        ecuMenjawab = ecu.size();
        ecuUtama = "";
        for (Map.Entry<String, Integer> x : ecu.entrySet()) if (ecuUtama.length() == 0 || x.getValue() > ecu.get(ecuUtama)) ecuUtama = x.getKey();
        penjawab.clear();
        penjawab.putAll(jawab);
        aturKecepatan(e, punya.contains(0x0C) ? 0x0C : 0x00, p >= '3' && p <= '5');
        synchronized (kunci) {
            dukung.clear();
            dukung.addAll(punya);
            seriSensor++;
            namaProtokol = PROTOKOL[p - '0'];
            protokolIngat = p;
        }
        jatuhTempo.clear();
        kosong.clear();
        log.tulis("mobil tersambung: " + PROTOKOL[p - '0'] + ", " + ecuMenjawab + " ECU, " + punya.size() + " sensor");
        return true;
    }

    /** Mengenali bensin atau solar dari jawaban ECU. */
    private void kenaliBbm(Elm e) throws IOException {
        int solar = -1;
        String dari = "ecu";
        if (punya(0x51)) for (Elm.Pesan m : e.minta("0151", 3000)) {
            if (m.data.length < 3 || m.data[0] != 0x41 || m.data[2] == 0) continue;
            solar = m.data[2] == 4 || m.data[2] == 19 || m.data[2] == 23 ? 1 : 0;
            break;
        }
        if (solar < 0) for (Elm.Pesan m : e.minta("0101", 4000)) {
            if (m.ecu.equals(ecuUtama) && m.data.length >= 6 && m.data[0] == 0x41 && (m.data[3] & 8) != 0) solar = 1;
        }
        if (solar < 0) {
            // Mobil lama belum mengisi penanda itu. Trim BBM, pengapian, dan sensor O2 biasa hanya ada di mesin bensin.
            dari = "tebak";
            solar = punya(0x06) || punya(0x07) || punya(0x0E) || punya(0x14) || punya(0x15) ? 0 : 1;
        }
        synchronized (kunci) { terdeteksiSolar = solar == 1; sumberBbm = dari; pakaiBbm(); }
        log.tulis("bahan bakar: " + (solar == 1 ? "solar" : "bensin") + " (" + dari + ")");
    }

    private void layani(int s, Elm e) throws IOException {
        while (hidup(s)) {
            if (!cari(s, e)) return;
            synchronized (kunci) { hasilCoba = "{}"; }
            kenaliBbm(e);
            tahap(s, "aktif", "");
            minta("ringkas");
            baca(s, e);
            synchronized (kunci) { nilai.clear(); waktu.clear(); ingat.clear(); waktuLaju = 0; if (modeSprint) sprint.siapkan(); }
        }
    }

    private void tidur(long m) throws IOException {
        try { Thread.sleep(m); } catch (InterruptedException x) { throw new IOException("dihentikan"); }
    }

    /** Membaca sensor sampai mobil berhenti menjawab (kontak dimatikan). */
    private void baca(int s, Elm e) throws IOException {
        int diam = 0, hitung = 0, jendelaKe = 0;
        long akiBerikut = 0, jendela = ms();
        while (hidup(s)) {
            String t = tugas.poll();
            if (t != null) {
                kerjakan(e, t);
                if (!hidup(s)) return;
                continue;
            }
            long k = ms();
            if (k >= akiBerikut) { bacaAki(e); akiBerikut = ms() + 5000; }
            Integer p = pilih(k);
            if (p == null) {
                // Tidak ada yang perlu dibaca; jangan membebani mobil.
                tidur(100);
                rekam(ms());
                continue;
            }
            boolean ok = bacaSensor(e, p);
            hitung++;
            k = ms();
            if (k - jendela >= 2000) {
                synchronized (kunci) { laju = (int) Math.round(hitung * 1000.0 / (k - jendela)); }
                if (++jendelaKe % 15 == 1) log.tulis(String.format(java.util.Locale.US, "laju: %.1f bacaan/detik", hitung * 1000.0 / (k - jendela)));
                hitung = 0; jendela = k;
            }
            if (ok) diam = 0;
            else {
                diam++;
                int n = (kosong.containsKey(p) ? kosong.get(p) : 0) + 1;
                kosong.put(p, n);
                // Sensor yang diaku ada tetapi tidak pernah menjawab: jarangkan.
                if (n >= 5) jatuhTempo.put(p, k + 60000);
                if (diam >= 6) {
                    // Pastikan dengan permintaan paling dasar sebelum menganggap kontak mati.
                    boolean ada = false;
                    for (Elm.Pesan m : e.minta("0100", 5000)) if (m.data[0] == 0x41) ada = true;
                    if (!ada) { log.tulis("mobil berhenti menjawab: " + e.galat); return; }
                    diam = 0;
                }
            }
            rekam(k);
        }
    }

    private void butuh(Map<Integer, Integer> m, String id, int jeda) {
        if (id.equals("BAT") || !ada(id)) return;
        if (id.equals("KMT")) jeda = Math.max(jeda, 1000);
        if (id.equals("LPH") || id.equals("KML") || id.equals("KMT")) {
            // Bahan hitungan cukup sekitar sekali tiap 0,7 detik; giliran cepat disisakan untuk jarum yang sedang dilihat.
            jeda = Math.max(jeda, 700);
            String c = cara();
            if (c.equals("ecu")) taruh(m, 0x5E, jeda);
            if (c.equals("maf") || c.equals("lambda")) taruh(m, 0x10, jeda);
            if (c.equals("map")) { taruh(m, 0x0B, jeda); taruh(m, 0x0C, jeda); taruh(m, 0x0F, 5000); }
            if (c.equals("lambda")) { taruh(m, lambda(), jeda); c = caraTenaga(); }
            if (c.equals("torsi")) { taruh(m, 0x62, jeda); taruh(m, 0x63, 10000); taruh(m, 0x0C, jeda); }
            if (c.equals("beban")) { taruh(m, 0x04, jeda); taruh(m, 0x0C, jeda); }
            if (!id.equals("LPH")) taruh(m, 0x0D, jeda);
        } else if (id.equals("BST")) {
            taruh(m, 0x0B, jeda);
            if (punya(0x33)) taruh(m, 0x33, 10000);
        } else {
            Pid p = Pid.SEMUA.get(id);
            taruh(m, p.kode, p.kelas == 0 ? jeda : Math.max(jeda, p.kelas == 1 ? 700 : 3000));
        }
    }

    private static void taruh(Map<Integer, Integer> m, int k, int jeda) {
        Integer l = m.get(k);
        if (l == null || jeda < l) m.put(k, jeda);
    }

    /** Memilih sensor yang paling lama menunggu di antara yang sudah jatuh tempo. */
    private Integer pilih(long k) {
        Map<Integer, Integer> m = new LinkedHashMap<Integer, Integer>();
        synchronized (kunci) {
            if (modeSprint) {
                if (punya(0x0D)) return 0x0D; // semua waktu untuk kecepatan supaya hasil teliti
            }
            for (String id : pantau) butuh(m, id, 0);
            if (tulis != null) for (String id : kolom) butuh(m, id, 900);
            butuh(m, "0D", 1000);
            butuh(m, "LPH", 1000);
            if (batasSuhu > 0) butuh(m, "05", 3000);
            if (batasRpm > 0) butuh(m, "0C", 1000);
            if (cekAki) butuh(m, "0C", 4000);
        }
        Integer terbaik = null;
        long t = Long.MAX_VALUE;
        for (Map.Entry<Integer, Integer> x : m.entrySet()) {
            Long l = jatuhTempo.get(x.getKey());          // kapan terakhir dibaca (atau ditunda sampai)
            long tempo = l == null ? 0 : l + x.getValue();
            if (tempo <= k && tempo < t) { t = tempo; terbaik = x.getKey(); }
        }
        return terbaik;
    }

    private boolean bacaSensor(Elm e, int k) throws IOException {
        Pid p = Pid.SEMUA.get(String.format("%02X", k));
        e.senyap = true;
        List<Elm.Pesan> r = e.minta(String.format("01%02X", k) + (akhiran && penjawab.containsKey(k) ? Integer.toHexString(Math.min(9, penjawab.get(k))) : ""), 3000);
        e.senyap = false;
        long t = ms();
        jatuhTempo.put(k, t);
        for (int putaran = 0; putaran < 2; putaran++) for (Elm.Pesan m : r) {
            if (putaran == 0 && !m.ecu.equals(ecuUtama)) continue;
            if (m.data.length < 2 + p.byteIsi || m.data[0] != 0x41 || m.data[1] != k) continue;
            int[] d = new int[m.data.length - 2];
            System.arraycopy(m.data, 2, d, 0, d.length);
            kosong.remove(k);
            synchronized (kunci) { terima(k, p.id, Pid.hitung(k, d), t); }
            return true;
        }
        return false;
    }

    private void simpan(String id, double v) {
        synchronized (kunci) { nilai.put(id, v); waktu.put(id, ms()); }
    }

    private double baru(String id, long t, long umur) {
        Long w = waktu.get(id);
        return w == null || t - w > umur ? Double.NaN : nilai.get(id);
    }

    /** Dipanggil sambil memegang kunci. */
    private void terima(int k, String id, double v, long t) {
        nilai.put(id, v);
        waktu.put(id, t);
        if (k == 0x0B) simpan("BST", v - (Double.isNaN(baru("33", t, 60000)) ? 101.3 : nilai.get("33")));
        if (k == 0x5E || k == 0x10 || k == 0x0B || k == 0x0C || k == 0x04 || k == 0x62) hitungBbm(t);
        if (k == 0x0D) {
            if (modeSprint) sprint.sampel(t / 1000.0, v);
            double dt = (t - waktuLaju) / 1000.0;
            // Jeda panjang (kontak mati, adaptor putus) tidak dihitung sebagai perjalanan.
            if (waktuLaju > 0 && dt > 0 && dt < 5) {
                double l = baru("LPH", t, 5000);
                a[f].tambah(lajuLalu, v, dt, l);
                b[f].tambah(lajuLalu, v, dt, l);
                harian[f].tambah(Harian.tanggal(java.util.Calendar.getInstance()), (lajuLalu + v) / 2 * dt / 3600, l * dt / 3600, dt);
                if (!Double.isNaN(l)) {
                    irit[f].tambah((lajuLalu + v) / 2 * dt / 3600, l * dt / 3600);
                    if (!Double.isNaN(irit[f].kml())) simpan("KMT", irit[f].kml());
                }
            }
            lajuLalu = v;
            waktuLaju = t;
            hitungKml(t);
        }
        awasi(t);
    }

    private void hitungBbm(long t) {
        double l = Double.NaN;
        if (punya(0x5E)) l = baru("5E", t, 5000);
        else if (f == 1) l = hitungSolar(t);
        else {
            double maf = Double.NaN;
            if (punya(0x10)) maf = baru("10", t, 5000);
            else {
                double map = baru("0B", t, 5000), rpm = baru("0C", t, 5000), iat = baru("0F", t, 20000);
                // Kerapatan udara di silinder: massa = PV/RT, satu langkah isap tiap dua putaran.
                maf = rpm * map / (iat + 273.15) / 120 * (ve / 100) * isiSilinder[0] * 28.97 / 8.314;
            }
            l = maf * 3600 / (14.7 * 745); // campuran stoikiometri, massa jenis bensin 745 g/L
        }
        // Mobil penumpang tidak mungkin memakai sebanyak ini; biasanya isi silinder yang salah diisi.
        if (Double.isNaN(l) || l * koreksi[f] > 150) return;
        simpan("LPH", l * koreksi[f]);
        hitungKml(t);
    }

    private double hitungSolar(long t) {
        double tenaga = solarDariTenaga(t);
        if (!cara().equals("lambda")) return tenaga;
        int o = lambda();
        double la = baru(String.format("%02X", o), t, 5000);
        double l = baru("10", t, 5000) * 3600 / (14.5 * la * RHO_SOLAR);
        // Sensor mentok di lambda 2, padahal beban ringan bisa jauh di atasnya: batasi dengan hitungan tenaga.
        if (la >= 1.95 && !Double.isNaN(tenaga)) l = Math.min(l, tenaga);
        return l;
    }

    private static final double RHO_SOLAR = 840; // g/L

    /** Tenaga mesin dikalikan pemakaian khas mesin solar injeksi langsung, 210 g/kWh. */
    private double solarDariTenaga(long t) {
        double rpm = baru("0C", t, 5000), nm;
        if (Double.isNaN(rpm)) return Double.NaN;
        if (rpm < 300) return 0;
        double w = rpm * Math.PI / 30;
        if (caraTenaga().equals("torsi")) nm = baru("62", t, 5000) / 100 * baru("63", t, 30000);
        else {
            // PID 04 = torsi sekarang dibanding torsi puncak pada putaran yang sama.
            double puncak = torsi * Math.max(0.4, Math.min(1, 0.4 + 0.6 * (rpm - 800) / 950));
            nm = baru("04", t, 5000) / 100 * Math.min(puncak, tenaga * 745.7 / w);
        }
        double l = Math.max(0, nm) * w / 1000 * 210 / RHO_SOLAR;
        // Langsam tetap membakar BBM walau ECU melaporkan beban mendekati nol.
        return rpm < 1000 ? Math.max(l, 0.28 * isiSilinder[1]) : l;
    }

    private void hitungKml(long t) {
        double l = baru("LPH", t, 5000), v = baru("0D", t, 5000);
        if (Double.isNaN(l) || Double.isNaN(v)) return;
        simpan("KML", l < 0.05 ? (v > 5 ? 99 : 0) : Math.min(99, v / l));
    }

    private void awas(String nama, boolean aktif) {
        if (!aktif) ingat.remove(nama);
        else if (!ingat.containsKey(nama)) ingat.put(nama, ms());
    }

    private void awasi(long t) {
        double suhu = baru("05", t, 20000), v = baru("0D", t, 5000), rpm = baru("0C", t, 8000), aki = baru("BAT", t, 15000);
        // Jarak antara batas nyala dan padam supaya peringatan tidak berkedip di ambang.
        awas("suhu", batasSuhu > 0 && suhu >= batasSuhu - (ingat.containsKey("suhu") ? 3 : 0));
        awas("laju", batasLaju > 0 && v >= batasLaju - (ingat.containsKey("laju") ? 3 : 0));
        awas("rpm", batasRpm > 0 && rpm >= batasRpm - (ingat.containsKey("rpm") ? 200 : 0));
        boolean rendah = cekAki && rpm > 600 && aki < 12.6;
        if (!rendah) akiRendahSejak = 0; else if (akiRendahSejak == 0) akiRendahSejak = t;
        awas("aki", rendah && t - akiRendahSejak > 20000);
    }

    // ---------- Tugas sekali jalan ----------

    private void taruhHasil(String nama, String json) {
        synchronized (kunci) { hasil.put(nama, json); seriHasil++; }
    }

    private void kerjakan(Elm e, String t) throws IOException {
        synchronized (kunci) { tugasJalan = t.equals("status") || t.equals("ringkas") || t.equals("info") ? "" : t; }
        // Kode dan nomor rangka butuh waktu lebih lama daripada sensor; batas pendek bisa memotong jawabannya.
        boolean longgar = batasTunggu.compareTo("64") < 0 && !t.equals("status");
        if (longgar) e.perintah("ATST64", 2000);
        try {
            if (t.equals("ringkas")) { bacaStatus(e); bacaKode(e); }
            else if (t.equals("kode")) { bacaStatus(e); bacaKode(e); bacaBeku(e); }
            else if (t.equals("hapus")) hapus(e);
            else if (t.equals("info")) { bacaStatus(e); bacaInfo(e); }
            else if (t.equals("status")) bacaStatus(e);
            if (longgar) e.perintah("ATST" + batasTunggu, 2000);
        } finally {
            synchronized (kunci) { tugasJalan = ""; }
        }
    }

    private void bacaStatus(Elm e) throws IOException {
        StringBuilder s = new StringBuilder("[");
        for (Elm.Pesan m : e.minta("0101", 4000)) {
            if (m.data.length < 6 || m.data[0] != 0x41 || m.data[1] != 1) continue;
            if (s.length() > 1) s.append(',');
            String x = Dtc.status(new int[]{m.data[2], m.data[3], m.data[4], m.data[5]});
            // Pemantau emisi hanya berarti dari ECU mesin; modul lain mengisinya sembarang.
            s.append(x.substring(0, x.length() - 1)).append(",\"utama\":").append(ecuUtama.length() == 0 || m.ecu.equals(ecuUtama)).append('}');
        }
        taruhHasil("status", s + "]");
    }

    private void bacaKode(Elm e) throws IOException {
        String[][] jenis = {{"03", "tersimpan"}, {"07", "tertunda"}, {"0A", "permanen"}};
        StringBuilder s = new StringBuilder("[");
        boolean[] dibaca = new boolean[3];
        String galat = "";
        for (int i = 0; i < 3; i++) {
            if (i == 2 && !e.can()) break; // kode permanen hanya ada di mobil ber-CAN
            List<Elm.Pesan> r = e.minta(jenis[i][0], 8000);
            int harap = Integer.parseInt(jenis[i][0], 16) + 0x40;
            Set<String> sudah = new LinkedHashSet<String>();
            for (Elm.Pesan m : r) {
                if (m.data[0] != harap) continue;
                dibaca[i] = true;
                for (String k : Dtc.urai(m.data, e.can())) {
                    if (!sudah.add(m.ecu + k)) continue;
                    if (s.length() > 1) s.append(',');
                    s.append(new Json().t("kode", k).t("jenis", jenis[i][1]).t("ecu", m.ecu));
                }
            }
            // Mobil lama menjawab NO DATA bila tidak ada kode.
            if (!dibaca[i] && !e.can() && e.galat.equals("NO DATA")) dibaca[i] = true;
            if (i == 0 && !dibaca[i]) galat = e.galat.length() > 0 ? e.galat : "TOLAK";
        }
        taruhHasil("kode", new Json().mentah("daftar", s + "]").t("galat", galat).y("tertunda", dibaca[1])
                .y("permanen", dibaca[2]).a("waktu", System.currentTimeMillis()).toString());
    }

    private void bacaBeku(Elm e) throws IOException {
        TreeSet<Integer> ada = new TreeSet<Integer>();
        for (int dasar = 0; dasar <= 0x40; dasar += 0x20) {
            boolean lanjut = false;
            for (Elm.Pesan m : e.minta(String.format("02%02X00", dasar), 4000)) {
                if (m.data.length < 7 || m.data[0] != 0x42 || m.data[1] != dasar) continue;
                for (int i = 0; i < 32; i++) if ((m.data[3 + i / 8] >> (7 - i % 8) & 1) != 0) { if (i == 31) lanjut = true; else ada.add(dasar + i + 1); }
            }
            if (!lanjut) break;
        }
        String kode = "";
        if (ada.contains(2)) for (Elm.Pesan m : e.minta("020200", 4000)) {
            if (m.data.length >= 5 && m.data[0] == 0x42 && m.data[1] == 2 && (m.data[3] | m.data[4]) != 0) kode = Dtc.kode(m.data[3], m.data[4]);
        }
        Json n = new Json();
        if (kode.length() > 0) for (int k : ada) {
            Pid p = Pid.SEMUA.get(String.format("%02X", k));
            if (p == null) continue;
            for (Elm.Pesan m : e.minta(String.format("02%02X00", k), 3000)) {
                if (m.data.length < 3 + p.byteIsi || m.data[0] != 0x42 || m.data[1] != k) continue;
                int[] d = new int[m.data.length - 3];
                System.arraycopy(m.data, 3, d, 0, d.length);
                n.a(p.id, Pid.hitung(k, d));
                break;
            }
        }
        taruhHasil("beku", new Json().t("kode", kode).mentah("nilai", n.toString()).toString());
    }

    private void hapus(Elm e) throws IOException {
        String st = "";
        // Pengaman kedua setelah konfirmasi di layar: jangan saat mobil berjalan.
        if (punya(0x0D)) for (Elm.Pesan m : e.minta("010D", 3000)) if (m.data.length > 2 && m.data[0] == 0x41 && m.data[2] > 0) st = "berjalan";
        if (st.length() == 0) {
            boolean ok = false, tolak = false;
            for (Elm.Pesan m : e.minta("04", 10000)) {
                if (m.data[0] == 0x44) ok = true;
                if (m.data[0] == 0x7F && !(m.data.length > 2 && m.data[2] == 0x78)) tolak = true;
            }
            st = ok ? (tolak ? "sebagian" : "ok") : tolak ? "ditolak" : "gagal";
        }
        log.tulis("hapus kode: " + st);
        taruhHasil("hapus", new Json().t("hasil", st).a("waktu", System.currentTimeMillis()).toString());
        if (st.equals("ok") || st.equals("sebagian")) { tidur(1000); bacaStatus(e); bacaKode(e); bacaBeku(e); }
    }

    private void bacaInfo(Elm e) throws IOException {
        Json j = new Json();
        j.t("vin", teks09(e, 0x02)).t("kalibrasi", teks09(e, 0x04)).t("ecu", teks09(e, 0x0A));
        for (Elm.Pesan m : e.minta("011C", 3000)) if (m.data.length > 2 && m.data[0] == 0x41) { j.a("standar", m.data[2]); break; }
        if (punya(0x51)) for (Elm.Pesan m : e.minta("0151", 3000)) if (m.data.length > 2 && m.data[0] == 0x41) { j.a("bbm", m.data[2]); break; }
        j.a("jumlahEcu", ecuMenjawab);
        taruhHasil("info", j.toString());
    }

    /** Mode 09 dalam bentuk teks. Mobil lama mengirim 4 byte per pesan bernomor urut. */
    private String teks09(Elm e, int pid) throws IOException {
        Map<String, StringBuilder> per = new LinkedHashMap<String, StringBuilder>();
        for (Elm.Pesan m : e.minta(String.format("09%02X", pid), 6000)) {
            if (m.data.length < 4 || m.data[0] != 0x49 || m.data[1] != pid) continue;
            StringBuilder t = per.get(m.ecu);
            if (t == null) per.put(m.ecu, t = new StringBuilder());
            for (int i = 3; i < m.data.length; i++) if (m.data[i] >= 32 && m.data[i] < 127) t.append((char) m.data[i]);
        }
        StringBuilder r = new StringBuilder();
        for (StringBuilder t : per.values()) {
            String x = t.toString().trim();
            if (x.length() == 0 || r.indexOf(x) >= 0) continue;
            if (r.length() > 0) r.append(" / ");
            r.append(x);
        }
        return r.toString();
    }
}
