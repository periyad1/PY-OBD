package id.periyadi.pyobd.inti;

/** Uji percepatan dari berhenti: 0-60, 0-100 km/jam, dan 400 m. Waktu dihitung dengan interpolasi antarsampel. */
final class Sprint {
    /** mati, tunggu (harus berhenti dulu), siap, lari, selesai */
    String tahap = "mati";
    double t60 = Double.NaN, t100 = Double.NaN, t400 = Double.NaN, v400 = Double.NaN, kini, maks;
    private double tNol, tAkhir, vAkhir, meter;

    void siapkan() { tahap = "tunggu"; t60 = t100 = t400 = v400 = Double.NaN; kini = maks = meter = 0; }
    void matikan() { tahap = "mati"; }

    /** t dalam detik, v dalam km/jam. */
    void sampel(double t, double v) {
        if (tahap.equals("mati") || tahap.equals("selesai")) return;
        if (tahap.equals("tunggu") || tahap.equals("siap")) {
            if (v == 0) { tahap = "siap"; tNol = t; vAkhir = 0; tAkhir = t; meter = 0; return; }
            if (tahap.equals("tunggu")) return;
            tahap = "lari";
        }
        double dt = t - tAkhir;
        double dm = (vAkhir + v) / 2 / 3.6 * dt;
        if (Double.isNaN(t60) && v >= 60) t60 = potong(60, t, v);
        if (Double.isNaN(t100) && v >= 100) t100 = potong(100, t, v);
        if (Double.isNaN(t400) && meter + dm >= 400) {
            double f = (400 - meter) / dm;
            t400 = tAkhir + f * dt - tNol;
            v400 = vAkhir + f * (v - vAkhir);
        }
        meter += dm;
        tAkhir = t; vAkhir = v;
        kini = t - tNol;
        if (v > maks) maks = v;
        boolean lengkap = !Double.isNaN(t100) && !Double.isNaN(t400);
        // Berhenti bila semua tercapai, mobil mengerem jelas, atau terlalu lama.
        if (lengkap || v < maks - 15 || v == 0 || kini > 90) tahap = "selesai";
    }

    private double potong(double batas, double t, double v) {
        return tAkhir + (batas - vAkhir) / (v - vAkhir) * (t - tAkhir) - tNol;
    }

    String json() {
        return new Json().t("tahap", tahap).a("t60", t60).a("t100", t100).a("t400", t400).a("v400", v400)
                .a("kini", kini).a("maks", maks).toString();
    }
}
