package id.periyadi.pyobd.inti;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.LinkedBlockingQueue;

/** Mobil dan ELM327 tiruan untuk mode demo: perjalanan kota berulang dengan dua kode kerusakan contoh. */
public class Tiruan implements Saluran {
    private final LinkedBlockingQueue<Integer> kirim = new LinkedBlockingQueue<Integer>();
    private final StringBuilder cmd = new StringBuilder();
    private final long awal = System.nanoTime();
    private final int jeda;
    private volatile boolean tutup;
    private boolean bersih;

    private final boolean solar;

    public Tiruan(int jedaMs) { this(jedaMs, false); }
    /** Mobil solar contoh sengaja tanpa penanda bahan bakar dan tanpa PID 5E, seperti banyak mobil lama. */
    public Tiruan(int jedaMs, boolean solar) { jeda = jedaMs; this.solar = solar; }

    @Override public void buka() { }
    @Override public void tutup() { tutup = true; kirim.add(-1); }

    @Override public InputStream masuk() {
        return new InputStream() {
            @Override public int read() throws IOException {
                if (tutup) return -1;
                try { return kirim.take(); } catch (InterruptedException e) { throw new IOException("henti"); }
            }
            @Override public int read(byte[] b, int o, int n) throws IOException {
                int c = read();
                if (c < 0) return -1;
                b[o] = (byte) c;
                int i = 1;
                Integer x;
                while (i < n && (x = kirim.poll()) != null) { if (x < 0) { tutup = true; break; } b[o + i++] = (byte) (int) x; }
                return i;
            }
        };
    }

    @Override public OutputStream keluar() {
        return new OutputStream() {
            @Override public void write(int c) throws IOException {
                if (tutup) throw new IOException("tutup");
                if (c != '\r') { cmd.append((char) c); return; }
                String s = cmd.toString();
                cmd.setLength(0);
                try { Thread.sleep(jeda); } catch (InterruptedException e) { throw new IOException("henti"); }
                String j = jawab(s) + "\r\r>";
                for (int i = 0; i < j.length(); i++) kirim.add((int) j.charAt(i));
            }
        };
    }

    // ---------- Mobil ----------

    private double t() { return (System.nanoTime() - awal) / 1e9; }

    /** Siklus 120 detik: berhenti, kota, jalan raya, melambat. */
    static double laju(double t) {
        double x = t % 120;
        double[][] k = {{0, 0}, {6, 0}, {16, 42}, {28, 48}, {34, 20}, {40, 25}, {56, 92}, {62, 104}, {84, 99}, {92, 60}, {102, 35}, {112, 0}, {120, 0}};
        for (int i = 1; i < k.length; i++) if (x <= k[i][0]) {
            double f = (x - k[i - 1][0]) / (k[i][0] - k[i - 1][0]);
            f = f * f * (3 - 2 * f);
            return k[i - 1][1] + f * (k[i][1] - k[i - 1][1]);
        }
        return 0;
    }

    private static double gigi(double v) { return v < 18 ? 125 : v < 38 ? 68 : v < 62 ? 46 : v < 88 ? 36 : 29; }

    private double gas(double t) {
        double v = laju(t), dv = laju(t + 0.5) - laju(t - 0.5);
        return Math.max(0, Math.min(1, v < 1 && dv < 0.1 ? 0.04 : 0.1 + v / 900 + dv / 9));
    }

    private double rpm(double t) { double v = laju(t); return Math.max(820 + 15 * Math.sin(t * 3), v * gigi(v) * (solar ? 0.78 : 1)); }

    private static String h(double v, int n) {
        long x = Math.max(0, Math.min((1L << (8 * n)) - 1, Math.round(v)));
        return String.format("%0" + n * 2 + "X", x);
    }

    private String isi(int pid) {
        double t = t(), v = laju(t), r = rpm(t), g = gas(t), map = 28 + 70 * g, suhu = Math.min(91 + 2 * Math.sin(t / 30), 62 + t / 2);
        double maf = r * map / (38 + 273.15) / 120 * 0.82 * 1.997 * 28.97 / 8.314;
        if (solar) switch (pid) {
            case 0x00: return "983B0013";
            case 0x20: return "A001A001";
            case 0x40: return "44C00000";
            case 0x01: return bersih ? "00040000" : "82040000";
            case 0x02: return bersih ? "0000" : "0401";
            case 0x04: return h(Math.min(255, (v < 1 ? 0.2 : Math.max(0, g * 1.15 - 0.04)) * 255), 1);
            case 0x0B: return h(100 + 90 * g, 1);
            case 0x10: return h(r * (100 + 90 * g) / 313 / 120 * 0.85 * 1.997 * 28.97 / 8.314 * 100, 2);
            case 0x23: return h(3000 + 9000 * g, 2);
        }
        switch (pid) {
            case 0x00: return "BE3FB813";
            case 0x20: return "8005B011";
            case 0x40: return "6CD00000";
            case 0x01: return bersih ? "00076565" : "81076504";
            case 0x02: return bersih ? "0000" : "0301";
            case 0x03: return "0200";
            case 0x04: return h(g * 200 + 25, 1);
            case 0x05: return h(suhu + 40, 1);
            case 0x06: return h(128 + 4 * Math.sin(t), 1);
            case 0x07: return h(128 + 6, 1);
            case 0x0B: return h(map, 1);
            case 0x0C: return h(r * 4, 2);
            case 0x0D: return h(v, 1);
            case 0x0E: return h((12 + 22 * (1 - g)) * 2 + 128, 1);
            case 0x0F: return h(38 + 40, 1);
            case 0x10: return h(maf * 100, 2);
            case 0x11: return h(g * 255, 1);
            case 0x13: return "03";
            case 0x14: return h((0.45 + 0.35 * Math.sin(t * 5)) * 200, 1) + "80";
            case 0x15: return h(0.68 * 200, 1) + "FF";
            case 0x1C: return "06";
            case 0x1F: return h(t, 2);
            case 0x21: return bersih ? "0000" : "0025";
            case 0x2E: return h(30, 1);
            case 0x30: return h(bersih ? 0 : 41, 1);
            case 0x31: return h(bersih ? 0 : 1284, 2);
            case 0x33: return h(100, 1);
            case 0x34: return "80008000";
            case 0x3C: return h((480 + 120 * g + 40) * 10, 2);
            case 0x42: return h(13980 + 60 * Math.sin(t), 2);
            case 0x43: return h(g * 200, 2);
            case 0x45: return h(g * 230, 1);
            case 0x46: return h(31 + 40, 1);
            case 0x49: return h(g * 220, 1);
            case 0x4A: return h(g * 220, 1);
            case 0x4C: return h(g * 255, 1);
            default: return null;
        }
    }

    private static String bingkai(String data) {
        int n = data.length() / 2;
        if (n <= 7) { StringBuilder s = new StringBuilder("7E8" + h(n, 1) + data); while (s.length() < 19) s.append("00"); return s.toString(); }
        StringBuilder r = new StringBuilder("7E8" + String.format("1%03X", n) + data.substring(0, 12));
        int seq = 1;
        for (int i = 12; i < data.length(); i += 14) {
            String b = data.substring(i, Math.min(data.length(), i + 14));
            while (b.length() < 14) b += "00";
            r.append("\r7E8").append(String.format("2%X", seq++ & 15)).append(b);
        }
        return r.toString();
    }

    private static String ascii(String s, int panjang) {
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < panjang; i++) r.append(String.format("%02X", i < s.length() ? (int) s.charAt(i) : 0));
        return r.toString();
    }

    String jawab(String c) {
        c = c.replace(" ", "").toUpperCase();
        if (c.equals("ATZ") || c.equals("ATI")) return "ELM327 v1.5";
        if (c.equals("ATRV")) return String.format(java.util.Locale.US, "%.1fV", 14.1 + 0.1 * Math.sin(t() / 4));
        if (c.equals("ATDPN")) return "A6";
        if (c.startsWith("AT")) return "OK";
        if (c.equals("03")) return bingkai(bersih ? "4300" : solar ? "430204012463" : "430203010420");
        if (c.equals("07")) return bingkai(bersih ? "4700" : solar ? "47010299" : "47010171");
        if (c.equals("0A")) return bingkai(bersih ? "4A00" : solar ? "4A00" : "4A010420");
        if (c.equals("04")) { if (laju(t()) >= 0.5) return bingkai("7F0422"); bersih = true; return bingkai("44"); }
        if (c.equals("0902")) return bingkai("490201" + ascii("PYDEMO00000000001", 17));
        if (c.equals("0904")) return bingkai("490401" + ascii("PY-DEMO-CAL-01", 16));
        if (c.equals("090A")) return bingkai("490A01" + ascii("ECM", 4) + ascii("-EngineControl", 16));
        if (c.startsWith("01") && c.length() >= 4) {
            String d = isi(Integer.parseInt(c.substring(2, 4), 16));
            return d == null ? "NO DATA" : bingkai("41" + c.substring(2, 4) + d);
        }
        if (c.startsWith("02") && c.length() >= 4) {
            String p = c.substring(2, 4);
            if (bersih && !p.equals("00")) return "NO DATA";
            String[][] bs = {{"00", "581B0000"}, {"02", "0401"}, {"04", "5A"}, {"05", "80"}, {"0C", "1F40"}, {"0D", "42"}, {"0F", "52"}, {"10", "0E10"}};
            String[][] b = solar ? bs : new String[][]{{"00", "7E1F0000"}, {"02", "0301"}, {"03", "0200"}, {"04", "6E"}, {"05", "7F"}, {"06", "8C"}, {"07", "8A"},
                    {"0C", "1D4C"}, {"0D", "3A"}, {"0E", "9C"}, {"0F", "4C"}, {"10", "09C4"}};
            for (String[] x : b) if (x[0].equals(p)) return bingkai("42" + p + "00" + x[1]);
            return "NO DATA";
        }
        return "?";
    }
}
