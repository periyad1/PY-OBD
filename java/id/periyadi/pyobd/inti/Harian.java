package id.periyadi.pyobd.inti;

import java.util.Calendar;
import java.util.Map;
import java.util.TreeMap;

/** Jarak, BBM, dan waktu per hari, untuk grafik di beranda. Menyimpan 60 hari terakhir. */
final class Harian {
    private static final int MAKS = 60;
    private final TreeMap<String, double[]> hari = new TreeMap<String, double[]>(); // yyyyMMdd -> {km, liter, detik}

    static String tanggal(Calendar c) {
        return String.format(java.util.Locale.US, "%04d%02d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    void tambah(String tgl, double km, double liter, double detik) {
        double[] d = hari.get(tgl);
        if (d == null) {
            hari.put(tgl, d = new double[3]);
            while (hari.size() > MAKS) hari.remove(hari.firstKey());
        }
        d[0] += km;
        if (!Double.isNaN(liter)) d[1] += liter;
        d[2] += detik;
    }

    /** n hari terakhir berurutan, hari tanpa pemakaian bernilai nol. */
    String json(Calendar akhir, int n) {
        Calendar c = (Calendar) akhir.clone();
        c.add(Calendar.DAY_OF_MONTH, 1 - n);
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < n; i++) {
            double[] d = hari.get(tanggal(c));
            if (i > 0) s.append(',');
            s.append(new Json().t("tgl", tanggal(c)).a("hari", c.get(Calendar.DAY_OF_WEEK) - 1)
                    .a("km", d == null ? 0 : d[0]).a("l", d == null ? 0 : d[1]).a("s", d == null ? 0 : d[2]));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return s.append(']').toString();
    }

    void hapusLiter() { for (double[] d : hari.values()) d[1] = 0; }

    String simpan() {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<String, double[]> e : hari.entrySet()) {
            double[] d = e.getValue();
            if (s.length() > 0) s.append(',');
            s.append(e.getKey()).append(':').append(d[0]).append(':').append(d[1]).append(':').append(d[2]);
        }
        return s.toString();
    }

    void muat(String s) {
        hari.clear();
        for (String x : s.split(",")) {
            String[] p = x.split(":");
            if (p.length != 4 || !p[0].matches("\\d{8}")) continue;
            try { hari.put(p[0], new double[]{Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3])}); }
            catch (NumberFormatException e) { /* hari yang rusak dilewati, sisanya tetap dipakai */ }
        }
    }
}
