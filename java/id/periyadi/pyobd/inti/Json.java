package id.periyadi.pyobd.inti;

/** Penyusun JSON kecil supaya mesin tidak bergantung pada pustaka Android. */
final class Json {
    private final StringBuilder b = new StringBuilder("{");
    private boolean isi;

    private void k(String n) { if (isi) b.append(','); isi = true; b.append(teks(n)).append(':'); }
    Json t(String n, String v) { k(n); b.append(v == null ? "null" : teks(v)); return this; }
    Json a(String n, double v) { k(n); b.append(angka(v)); return this; }
    Json y(String n, boolean v) { k(n); b.append(v); return this; }
    Json mentah(String n, String v) { k(n); b.append(v); return this; }
    @Override public String toString() { return b + "}"; }

    static String angka(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "null";
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return Long.toString((long) v);
        return Double.toString(Math.rint(v * 10000) / 10000);
    }

    static String teks(String s) {
        StringBuilder r = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') r.append('\\').append(c);
            else if (c < 32 || c == 0x2028 || c == 0x2029 || c == '<') r.append(String.format("\\u%04x", (int) c));
            else r.append(c);
        }
        return r.append('"').toString();
    }
}
