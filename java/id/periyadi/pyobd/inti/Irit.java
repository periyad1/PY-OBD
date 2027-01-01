package id.periyadi.pyobd.inti;

import java.util.ArrayDeque;

/** Jarak yang dicapai dengan satu liter BBM terakhir. Disimpan per potongan kecil supaya bagian lama bisa dilepas. */
final class Irit {
    private static final double POTONG = 0.02;
    private final ArrayDeque<double[]> isi = new ArrayDeque<double[]>(); // {km, liter}
    private double km, liter, kmKini, literKini;

    void reset() { isi.clear(); km = liter = kmKini = literKini = 0; }

    void tambah(double dKm, double dLiter) {
        kmKini += dKm;
        literKini += dLiter;
        if (literKini < POTONG) return;
        isi.addLast(new double[]{kmKini, literKini});
        km += kmKini; liter += literKini;
        kmKini = literKini = 0;
        while (liter - isi.peekFirst()[1] >= 1) { double[] x = isi.removeFirst(); km -= x[0]; liter -= x[1]; }
    }

    double terpakai() { return liter + literKini; }

    /** NaN sebelum 0,1 liter terpakai; angkanya belum berarti. */
    double kml() { return terpakai() < 0.1 ? Double.NaN : (km + kmKini) / terpakai(); }

    String json() { return new Json().a("kml", kml()).a("l", terpakai()).toString(); }

    String simpan() {
        StringBuilder s = new StringBuilder().append(kmKini).append(';').append(literKini);
        for (double[] x : isi) s.append(';').append(x[0]).append(';').append(x[1]);
        return s.toString();
    }

    void muat(String s) {
        reset();
        try {
            String[] p = s.split(";");
            for (int i = 2; i + 1 < p.length; i += 2) {
                double[] x = {Double.parseDouble(p[i]), Double.parseDouble(p[i + 1])};
                isi.addLast(x); km += x[0]; liter += x[1];
            }
            kmKini = Double.parseDouble(p[0]); literKini = Double.parseDouble(p[1]);
        } catch (RuntimeException e) {
            reset(); // belum pernah disimpan atau rusak
        }
    }
}
