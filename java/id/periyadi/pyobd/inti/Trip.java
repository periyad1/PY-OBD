package id.periyadi.pyobd.inti;

/** Penghitung perjalanan: jarak, waktu, BBM, kecepatan tertinggi. */
final class Trip {
    double km, liter, detik, detikJalan, maks;
    /** Jarak yang ditempuh saat konsumsi diketahui; hanya ini yang dipakai untuk km/L. */
    double kmBbm;
    long mulai;

    void reset() { km = liter = detik = detikJalan = maks = kmBbm = 0; mulai = System.currentTimeMillis(); }

    void tambah(double v0, double v1, double dt, double lph) {
        if (mulai == 0) mulai = System.currentTimeMillis();
        double d = (v0 + v1) / 2 * dt / 3600;
        km += d;
        detik += dt;
        if (v1 > 0) detikJalan += dt;
        if (v1 > maks) maks = v1;
        if (!Double.isNaN(lph)) { liter += lph * dt / 3600; kmBbm += d; }
    }

    String json() {
        return new Json().a("km", km).a("l", liter).a("s", detik).a("sj", detikJalan).a("maks", maks)
                .a("kml", liter > 0.02 && kmBbm > 0.2 ? kmBbm / liter : Double.NaN)
                .a("mulai", mulai).toString();
    }

    String simpan() { return km + ";" + liter + ";" + detik + ";" + detikJalan + ";" + maks + ";" + kmBbm + ";" + mulai; }

    void muat(String s) {
        reset();
        mulai = 0;
        try {
            String[] p = s.split(";");
            double[] d = new double[6];
            for (int i = 0; i < 6; i++) d[i] = Double.parseDouble(p[i]);
            long m = Long.parseLong(p[6]);
            km = d[0]; liter = d[1]; detik = d[2]; detikJalan = d[3]; maks = d[4]; kmBbm = d[5]; mulai = m;
        } catch (RuntimeException e) {
            // belum pernah disimpan atau rusak: mulai dari nol
        }
    }
}
