package id.periyadi.pyobd.inti;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Bicara dengan adaptor ELM327: satu perintah, satu jawaban yang diakhiri '>'.
 * Header selalu dinyalakan (ATH1) supaya jawaban beberapa ECU bisa dipisahkan.
 */
public final class Elm {
    /** Satu pesan utuh dari satu ECU. data[0] = mode + 0x40, atau 0x7F bila ditolak. */
    public static final class Pesan {
        public final String ecu;
        public final int[] data;
        Pesan(String ecu, int[] data) { this.ecu = ecu; this.data = data; }
    }

    /** Adaptor tidak menjawab lagi walau sudah diketuk ulang. */
    public static final class Bisu extends IOException {
        Bisu() { super("adaptor tidak menjawab"); }
    }

    private final OutputStream keluar;
    private final Log log;
    private final LinkedBlockingQueue<Integer> antre = new LinkedBlockingQueue<Integer>();
    private volatile boolean putus;
    private int gagalBeruntun;
    /** true setelah ECU K-line membalas salam pembuka (BUS INIT: OK). */
    boolean jalurTerbuka;
    /** Adaptor menampilkan checksum di akhir baris (ISO 9141-2 dan J1850). */
    private boolean ekor = true;
    /** true selama membaca sensor bergiliran. */
    boolean senyap;
    /** '1'..'9' sesuai ATDPN; '0' = belum diketahui. */
    public char protokol = '0';
    /** Kata galat terakhir dari ELM, mis. "NO DATA"; kosong bila tidak ada. */
    public String galat = "";

    public Elm(final InputStream masuk, OutputStream keluar, Log log) {
        this.keluar = keluar;
        this.log = log;
        Thread t = new Thread("elm-baca") {
            @Override public void run() {
                byte[] b = new byte[512];
                try {
                    while (true) {
                        int n = masuk.read(b);
                        if (n < 0) break;
                        for (int i = 0; i < n; i++) if (b[i] != 0) antre.add(b[i] & 0xFF);
                    }
                } catch (IOException e) {
                    // ditangani lewat penanda putus
                }
                putus = true;
                antre.add(-1);
            }
        };
        t.setDaemon(true);
        t.start();
    }

    public boolean can() { return protokol >= '6' && protokol <= '9'; }

    /** Mengirim perintah dan mengembalikan baris jawaban yang sudah dirapikan. */
    public List<String> perintah(String cmd, int batasMs) throws IOException {
        buang();
        keluar.write((cmd + "\r").getBytes("US-ASCII"));
        keluar.flush();
        String teks = tunggu(batasMs);
        if (teks == null) {
            log.tulis("> " + cmd + "  (tidak ada jawaban " + batasMs + " ms)");
            if (++gagalBeruntun >= 3) throw new Bisu();
            // Satu karakter menghentikan perintah yang masih berjalan di ELM.
            keluar.write('\r');
            keluar.flush();
            tunggu(1500);
            buang();
            galat = "DIAM";
            return new ArrayList<String>();
        }
        gagalBeruntun = 0;
        if (teks.matches("(?s).*INIT:[ .]*OK.*")) jalurTerbuka = true;
        List<String> baris = rapikan(teks, cmd);
        boolean rahasia = cmd.startsWith("0902");
        // Pembacaan sensor yang lancar tidak dicatat: ratusan per menit akan menenggelamkan baris yang penting.
        boolean lancar = senyap && !baris.isEmpty() && baris.get(0).matches("[0-9A-Fa-f ]+|[0-9.]+V?");
        if (!lancar) log.tulis("> " + cmd + "  < " + (rahasia ? "(nomor rangka, tidak dicatat)" : teks.trim().replaceAll("[\\r\\n]+", " | ")));
        return baris;
    }

    private String tunggu(int batasMs) throws IOException {
        StringBuilder b = new StringBuilder();
        long akhir = System.nanoTime() + batasMs * 1000000L;
        while (true) {
            long sisa = (akhir - System.nanoTime()) / 1000000L;
            if (sisa <= 0) return null;
            Integer c;
            try {
                c = antre.poll(sisa, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                throw new IOException("dihentikan");
            }
            if (c == null) return null;
            if (c < 0) throw new IOException("sambungan terputus");
            if (c == '>') return b.toString();
            b.append((char) (int) c);
            if (b.length() > 20000) return b.toString();
        }
    }

    private void buang() throws IOException {
        antre.clear();
        if (putus) throw new IOException("sambungan terputus");
    }

    static List<String> rapikan(String teks, String cmd) {
        List<String> r = new ArrayList<String>();
        for (String s : teks.split("[\\r\\n]+")) {
            s = s.trim();
            // Adaptor tiruan menulis awalan ini dengan spasi dan jumlah titik yang berbeda-beda, kadang sebaris dengan datanya.
            s = s.replaceFirst("^SEARCHING\\.*", "").trim();
            s = s.replaceFirst("^BUS ?INIT:[ .]*(OK|(?=[0-9A-F]{6}))", "").trim();
            if (s.length() == 0 || s.equalsIgnoreCase(cmd)) continue;
            r.add(s);
        }
        return r;
    }

    private static final String[] GALAT = {"UNABLE TO CONNECT", "NO DATA", "BUS INIT", "BUSINIT", "BUS BUSY", "BUS ERROR",
            "CAN ERROR", "DATA ERROR", "RX ERROR", "FB ERROR", "BUFFER FULL", "STOPPED", "ACT ALERT", "LV RESET", "LP ALERT", "ERR"};

    /** Mengirim permintaan OBD dan merakit jawabannya per ECU. Daftar kosong = tidak ada data; lihat galat. */
    public List<Pesan> minta(String hex, int batasMs) throws IOException {
        galat = "";
        List<String> baris = perintah(hex, batasMs);
        if (baris.isEmpty() && galat.length() == 0) galat = "KOSONG";
        List<String> isi = new ArrayList<String>();
        for (String s : baris) {
            String g = "";
            if (s.equals("?")) g = "?";
            for (String k : GALAT) if (g.length() == 0 && s.contains(k)) g = k;
            if (g.length() > 0) { galat = g; continue; }
            s = s.replace(" ", "");
            if (s.matches("[0-9A-Fa-f]+")) isi.add(s);
        }
        // Jawaban 0100 selalu berisi 6 byte; panjang barisnya menunjukkan apakah adaptor ini menampilkan checksum.
        if (hex.startsWith("0100") && !isi.isEmpty()) ekor = isi.get(0).length() != 18;
        return rakit(isi, can(), protokol == '7' || protokol == '9', ekor);
    }

    static List<Pesan> rakit(List<String> baris, boolean can, boolean panjang) {
        return rakit(baris, can, panjang, true);
    }

    static List<Pesan> rakit(List<String> baris, boolean can, boolean panjang, boolean ekor) {
        return can ? rakitCan(baris, panjang ? 8 : 3) : rakitLama(baris, ekor);
    }

    private static int[] hex(String s) {
        int[] r = new int[s.length() / 2];
        for (int i = 0; i < r.length; i++) r[i] = Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return r;
    }

    private static List<Pesan> rakitCan(List<String> baris, int kepala) {
        List<Pesan> hasil = new ArrayList<Pesan>();
        Map<String, int[]> sedang = new LinkedHashMap<String, int[]>();   // isi yang sedang dirakit
        Map<String, int[]> posisi = new LinkedHashMap<String, int[]>();   // {terisi, nomor urut berikutnya}
        for (String s : baris) {
            if (s.length() < kepala + 2 || (s.length() - kepala) % 2 != 0) continue;
            String ecu = s.substring(0, kepala).toUpperCase(java.util.Locale.US);
            int[] b = hex(s.substring(kepala));
            int jenis = b[0] >> 4;
            if (jenis == 0) {
                int n = b[0] & 15;
                if (n == 0 || n > b.length - 1) continue;
                int[] d = new int[n];
                System.arraycopy(b, 1, d, 0, n);
                hasil.add(new Pesan(ecu, d));
            } else if (jenis == 1 && b.length >= 3) {
                int[] d = new int[((b[0] & 15) << 8) | b[1]];
                int n = Math.min(d.length, b.length - 2);
                System.arraycopy(b, 2, d, 0, n);
                sedang.put(ecu, d);
                posisi.put(ecu, new int[]{n, 1});
            } else if (jenis == 2 && sedang.containsKey(ecu)) {
                int[] d = sedang.get(ecu), p = posisi.get(ecu);
                if ((b[0] & 15) != p[1]) { sedang.remove(ecu); continue; } // ada bingkai hilang: jangan menebak
                int n = Math.min(d.length - p[0], b.length - 1);
                System.arraycopy(b, 1, d, p[0], n);
                p[0] += n;
                p[1] = (p[1] + 1) & 15;
                if (p[0] >= d.length) { hasil.add(new Pesan(ecu, d)); sedang.remove(ecu); }
            }
        }
        return hasil;
    }

    /**
     * ISO 9141-2, KWP2000, J1850: 3 byte kepala lalu isi. Sebagian adaptor (mis. ELM327 v2.1 tiruan) tidak menampilkan
     * byte checksum di belakang, jadi byte terakhir tidak boleh dibuang begitu saja.
     */
    private static List<Pesan> rakitLama(List<String> baris, boolean ekor) {
        List<Pesan> hasil = new ArrayList<Pesan>();
        for (String s : baris) {
            if (s.length() < 8 || s.length() % 2 != 0) continue;
            int[] b = hex(s);
            int mulai = 3, n;
            if ((b[0] & 0x80) != 0) {
                // KWP: panjang isi tertulis di enam bit terakhir byte pertama, atau di byte keempat bila nol.
                n = b[0] & 0x3F;
                if (n == 0) { n = b[3]; mulai = 4; }
            } else n = b.length - 3 - (ekor ? 1 : 0);
            if (n < 1 || b.length < mulai + n) continue;
            int[] d = new int[n];
            System.arraycopy(b, mulai, d, 0, n);
            hasil.add(new Pesan(String.format("%02X", b[2]), d));
        }
        return hasil;
    }
}
