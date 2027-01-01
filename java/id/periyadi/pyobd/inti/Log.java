package id.periyadi.pyobd.inti;

import java.util.ArrayDeque;

/** Catatan percakapan dengan adaptor, hanya di memori, untuk mencari sebab masalah sambungan. */
public final class Log {
    private static final int MAKS = 500;
    private final ArrayDeque<String> baris = new ArrayDeque<String>();
    private final long awal = System.nanoTime();

    public synchronized void tulis(String s) {
        long ms = (System.nanoTime() - awal) / 1000000L;
        if (baris.size() >= MAKS) baris.removeFirst();
        baris.addLast(String.format(java.util.Locale.US, "%.3f %s", ms / 1000.0, s));
    }

    public synchronized String semua() {
        StringBuilder b = new StringBuilder();
        for (String s : baris) b.append(s).append('\n');
        return b.toString();
    }
}
