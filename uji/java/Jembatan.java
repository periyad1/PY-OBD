package id.periyadi.pyobd.inti;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Menjalankan mesin asli di komputer dan menyajikan tampilan, supaya layar bisa diuji di peramban. */
public final class Jembatan {
    static Mesin m = new Mesin(); static Map<String, String> sp = new HashMap<String, String>(); static File dir; static String adaptor = "{\"galat\":\"izin\"}"; static StringBuilder jejak = new StringBuilder();
    public static void main(String[] x) throws Exception {
        final Path aset = Paths.get(x[0]); dir = Files.createTempDirectory("rek").toFile();
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", Integer.parseInt(x[1])), 0);
        s.createContext("/", new HttpHandler() { public void handle(HttpExchange h) throws IOException {
            String p = h.getRequestURI().getPath(); byte[] r; String t = "text/plain; charset=utf-8";
            if (p.startsWith("/HP/")) {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] q = new byte[8192]; int n; while ((n = h.getRequestBody().read(q)) > 0) b.write(q, 0, n);
                String v; try { v = panggil(p.substring(4), b.toString("UTF-8").split("\u0001", -1)); } catch (Exception e) { e.printStackTrace(); v = "GALAT " + e; }
                r = v.getBytes("UTF-8");
            } else {
                Path f = p.equals("/foto/mobil") ? new File(dir.getParentFile(), "pyobd-foto-mobil").toPath() : p.equals("/foto/mentah") ? Paths.get("/tmp/pyobd-foto-mentah") : aset.resolve(p.equals("/") ? "index.html" : p.substring(1)); if (!Files.exists(f)) { h.sendResponseHeaders(404, -1); return; }
                r = Files.readAllBytes(f); t = p.endsWith("css") ? "text/css" : p.endsWith("js") ? "application/javascript" : p.startsWith("/foto/") ? "image/*" : p.endsWith("webp") ? "image/webp" : p.endsWith("png") ? "image/png" : p.endsWith("woff2") ? "font/woff2" : "text/html; charset=utf-8";
            }
            h.getResponseHeaders().set("Content-Type", t); h.sendResponseHeaders(200, r.length == 0 ? -1 : r.length); if (r.length > 0) h.getResponseBody().write(r); h.close();
        } });
        s.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4)); s.start(); System.out.println("siap");
    }
    static double d(String j, String k) { java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"" + k + "\":([-0-9.]+)").matcher(j); return q.find() ? Double.parseDouble(q.group(1)) : 0; }
    static String panggil(String n, final String[] a) throws Exception {
        if (n.equals("baca")) return sp.containsKey(a[0]) ? sp.get(a[0]) : "";
        if (n.equals("simpan")) sp.put(a[0], a[1]);
        else if (n.equals("keadaan")) return m.keadaan();
        else if (n.equals("sensor")) return m.sensor();
        else if (n.equals("fotoSiap")) return "false";
        else if (n.equals("simpanFoto")) { Files.write(new File(dir.getParentFile(), "pyobd-foto-mobil").toPath(), Base64.getDecoder().decode(a[0].substring(a[0].indexOf("base64,") + 7))); return "true"; }
        else if (n.equals("ujiKunci")) { IntiTest.Kwp307.off = a[0].equals("off"); IntiTest.Kwp307.rpm = a[0].equals("mesin") ? 800 : 0; }
        else if (n.equals("bersihkanBbm")) m.bersihkanBbm();
        else if (n.equals("harian")) return m.harian();
        else if (n.equals("muatTrip")) m.muatTrip(a[0]);
        else if (n.equals("hasil")) return m.hasil();
        else if (n.equals("pantau")) m.pantau(a[0]);
        else if (n.equals("minta")) m.minta(a[0]);
        else if (n.equals("protokol")) return "" + m.protokol();
        else if (n.equals("resetTrip")) m.resetTrip(a[0]);
        else if (n.equals("sprint")) m.sprint(a[0].equals("true"));
        else if (n.equals("log")) return m.log.semua();
        else if (n.equals("putus")) m.putus();
        else if (n.equals("adaptor")) return adaptor;
        else if (n.equals("ujiAdaptor")) adaptor = a[0];
        else if (n.equals("jejak")) return jejak.toString();
        else if (n.equals("setel")) { m.setelBensin(d(a[0], "bSilinder"), d(a[0], "bVe"), d(a[0], "bKoreksi")); m.setelSolar(d(a[0], "sSilinder"), d(a[0], "sTorsi"), d(a[0], "sTenaga"), d(a[0], "sKoreksi")); m.setelBbm(a[0].replaceAll(".*\"bbm\":\"(\\w+)\".*", "$1")); m.setel(d(a[0], "suhu"), d(a[0], "laju"), d(a[0], "rpm"), a[0].contains("\"aki\":true")); }
        else if (n.equals("sambung")) { final String j = a[0]; jejak.append(j + "," + a[2] + ";"); m.sambung(a[1], a[3].charAt(a[3].length() - 1), a[3].startsWith("P"), new Mesin.Pabrik() { public Saluran buat() { return a[1].equals("Mati") ? new IntiTest.KwpMati() : a[1].equals("P307") ? new IntiTest.Kwp307() : a[1].equals("Sulit") ? new IntiTest.KwpSulit() : j.equals("demo") ? new Tiruan(18, a[2].endsWith("solar")) : j.equals("wifi") && a[2].startsWith("127.") ? new IntiTest.Tcp("127.0.0.1", Integer.parseInt(a[2].split(":")[1])) : new IntiTest.Tcp("127.0.0.1", 9); } }, !j.equals("bt")); }
        else if (n.equals("rekam")) { if (a[0].equals("true")) return "" + m.mulaiRekam(new File(dir, "PY-OBD-20270101-0812" + (10 + dir.list().length) + ".csv"), a[1]); m.tutupRekaman(); return "true"; }
        else if (n.equals("rekaman")) { StringBuilder s = new StringBuilder("["); for (File f : dir.listFiles()) s.append(s.length() > 1 ? "," : "").append("{\"nama\":\"" + f.getName() + "\",\"ukuran\":" + f.length() + "}"); return s + "]"; }
        else if (n.equals("isiRekaman")) return new String(Files.readAllBytes(new File(dir, a[0]).toPath()), "UTF-8");
        else if (n.equals("hapusRekaman")) new File(dir, a[0]).delete();
        else jejak.append(n + "(" + String.join(",", a) + ");");
        return "";
    }
}
