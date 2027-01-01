package id.periyadi.pyobd.inti;

import java.util.ArrayList;
import java.util.List;

/** Mengurai kode kerusakan dan status pemeriksaan emisi. */
final class Dtc {
    private Dtc() { }

    static String kode(int a, int b) {
        return "PCBU".charAt(a >> 6) + String.format("%d%X%02X", (a >> 4) & 3, a & 15, b);
    }

    /** data dari mode 03/07/0A, termasuk byte mode. Di CAN ada byte jumlah kode. */
    static List<String> urai(int[] d, boolean can) {
        List<String> r = new ArrayList<String>();
        int i = can ? 2 : 1;
        int akhir = can && d.length > 1 ? Math.min(d.length, 2 + d[1] * 2) : d.length;
        for (; i + 1 < akhir; i += 2) {
            if (d[i] == 0 && d[i + 1] == 0) continue;
            String k = kode(d[i], d[i + 1]);
            if (!r.contains(k)) r.add(k);
        }
        return r;
    }

    private static final String[] BENSIN = {"katalis", "katalisPanas", "evap", "udaraSekunder", "gpf", "o2", "o2Panas", "egr"};
    private static final String[] DIESEL = {"nmhc", "nox", null, "boost", null, "sensorGas", "pm", "egr"};

    /** Empat byte PID 01 menjadi JSON: lampu, jumlah, dan pemantau {nama: selesai}. */
    static String status(int[] s) {
        boolean diesel = (s[1] & 8) != 0;
        Json m = new Json();
        String[] umum = {"misfire", "bbm", "komponen"};
        for (int i = 0; i < 3; i++) if ((s[1] >> i & 1) != 0) m.y(umum[i], (s[1] >> (i + 4) & 1) == 0);
        String[] n = diesel ? DIESEL : BENSIN;
        for (int i = 0; i < 8; i++) if (n[i] != null && (s[2] >> i & 1) != 0) m.y(n[i], (s[3] >> i & 1) == 0);
        return new Json().y("mil", (s[0] & 128) != 0).a("jumlah", s[0] & 127).y("diesel", diesel)
                .mentah("pemantau", m.toString()).toString();
    }
}
