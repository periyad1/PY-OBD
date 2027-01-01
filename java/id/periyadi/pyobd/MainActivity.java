package id.periyadi.pyobd;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.location.LocationManager;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/** Layar tunggal: WebView untuk tampilan, Java untuk sambungan dan berkas. */
@SuppressWarnings({"MissingPermission", "deprecation"})
public final class MainActivity extends Activity {
    private static final String ASAL = "https://pyobd.lokal/";
    private static final int IZIN_BT = 1, IZIN_LOKASI = 2, IZIN_TULIS = 3;
    private final Handler utama = new Handler(Looper.getMainLooper());
    private Pusat p;
    private WebView web;
    private FrameLayout akar;
    private boolean penuh;
    private ScanCallback cari;
    private String eksporTunda;
    private boolean eksporBagi;

    static JSONObject obj(Object... a) {
        JSONObject o = new JSONObject();
        try { for (int i = 0; i < a.length; i += 2) o.put((String) a[i], a[i + 1]); } catch (JSONException e) { throw new IllegalArgumentException(e); }
        return o;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Pusat.ambil(this);
        akar = new FrameLayout(this);
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        akar.addView(web, new FrameLayout.LayoutParams(-1, -1));
        akar.setBackgroundColor(gelap() ? 0xFF0A0D10 : 0xFFD9DEE2);
        setContentView(akar);
        // Target SDK 35 menggambar sampai tepi layar: sisakan ruang bilah sistem dan papan ketik.
        akar.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                if (penuh) v.setPadding(0, 0, 0, 0);
                else v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                return i.consumeSystemWindowInsets();
            }
        });
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setTextZoom(Math.round(100 * Math.min(1.2f, getResources().getConfiguration().fontScale)));
        web.addJavascriptInterface(new Jembatan(), "HP");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                return u.startsWith(ASAL) ? aset(r.getUrl().getPath()) : new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { return !u.startsWith(ASAL); }
        });
        web.loadUrl(ASAL + "index.html");
    }

    private boolean gelap() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private WebResourceResponse aset(String jalur) {
        try {
            String n = jalur == null ? "index.html" : jalur.substring(1);
            if (n.contains("..")) throw new IOException("jalur");
            if (n.equals("foto/mobil") || n.equals("foto/mentah")) {
                // JPEG untuk foto biasa, PNG untuk potongan transparan; PNG selalu diawali byte 0x89.
                InputStream in = new BufferedInputStream(new FileInputStream(n.endsWith("mobil") ? Foto.mobil(this) : Foto.mentah(this)));
                in.mark(1);
                int awal = in.read();
                in.reset();
                return new WebResourceResponse(awal == 0x89 ? "image/png" : "image/jpeg", null, in);
            }
            String t = n.endsWith(".html") ? "text/html" : n.endsWith(".js") ? "application/javascript" : n.endsWith(".css") ? "text/css"
                    : n.endsWith(".woff2") ? "font/woff2" : n.endsWith(".png") ? "image/png" : n.endsWith(".webp") ? "image/webp" : "application/octet-stream";
            return new WebResourceResponse(t, "utf-8", getAssets().open(n));
        } catch (IOException e) {
            WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
            r.setStatusCodeAndReasonPhrase(404, "Not Found");
            return r;
        }
    }

    void kirim(final String nama, final JSONObject isi) {
        utama.post(new Runnable() {
            @Override public void run() {
                if (web != null) web.evaluateJavascript("window.dari&&dari(" + JSONObject.quote(nama) + "," + isi + ")", null);
            }
        });
    }

    @Override protected void onStart() { super.onStart(); web.onResume(); }
    @Override protected void onStop() { web.onPause(); super.onStop(); }
    @Override protected void onResume() { super.onResume(); kirim("segarkan", new JSONObject()); }
    @Override protected void onPause() { hentiCari(); p.simpanTrip(); super.onPause(); }
    @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); kirim("tema", new JSONObject()); }

    @Override
    protected void onDestroy() {
        WebView w = web;
        web = null;
        akar.removeAllViews();
        w.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.mundur?mundur():false", new ValueCallback<String>() {
            @Override public void onReceiveValue(String v) { if (!"true".equals(v)) moveTaskToBack(true); }
        });
    }

    // ---------- Izin dan Bluetooth ----------

    private boolean punyaIzin(String n) { return Build.VERSION.SDK_INT < 23 || checkSelfPermission(n) == PackageManager.PERMISSION_GRANTED; }

    private boolean izinBt() {
        return Build.VERSION.SDK_INT < 31 || punyaIzin(Manifest.permission.BLUETOOTH_CONNECT) && punyaIzin(Manifest.permission.BLUETOOTH_SCAN);
    }

    private void mintaIzinBt() {
        if (Build.VERSION.SDK_INT >= 31) requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, IZIN_BT);
    }

    @Override
    public void onRequestPermissionsResult(int kode, String[] izin, int[] hasil) {
        boolean ok = hasil.length > 0 && hasil[0] == PackageManager.PERMISSION_GRANTED;
        if (kode == IZIN_BT) {
            // Ditolak permanen: Android tidak menampilkan dialog lagi, jadi buka halaman izinnya.
            if (!ok && hasil.length > 0 && !shouldShowRequestPermissionRationale(izin[0])) buka(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            kirim("segarkan", new JSONObject());
        } else if (kode == IZIN_LOKASI) {
            if (ok) mulaiCari(); else kirim("bleSelesai", obj("galat", "izin"));
        } else if (kode == IZIN_TULIS && eksporTunda != null) {
            String n = eksporTunda;
            eksporTunda = null;
            if (ok) ekspor(n, eksporBagi); else kirim("ekspor", obj("ok", false));
        }
    }

    // ---------- Foto mobil ----------

    private static final int ALBUM = 11, KAMERA = 12;
    /** Bertahan bila halaman dimuat ulang sementara aplikasi kamera di depan. */
    private static volatile boolean fotoSiap;

    private void pilihFoto(boolean kamera) {
        try {
            if (kamera) {
                File f = FotoProvider.berkas(this);
                f.delete();
                if (!f.createNewFile()) throw new IOException("berkas sementara");
                Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, FotoProvider.URI)
                        .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                i.setClipData(ClipData.newRawUri("", FotoProvider.URI));
                startActivityForResult(i, KAMERA);
            } else startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), ALBUM);
        } catch (IOException e) {
            kirim("foto", obj("hasil", "gagal"));
        } catch (RuntimeException e) {
            kirim("foto", obj("hasil", kamera ? "tanpaKamera" : "tanpaAlbum"));
        }
    }

    @Override
    protected void onActivityResult(final int kode, int hasil, final Intent data) {
        super.onActivityResult(kode, hasil, data);
        if (kode != ALBUM && kode != KAMERA) return;
        final File k = FotoProvider.berkas(this);
        if (hasil != RESULT_OK || kode == ALBUM && (data == null || data.getData() == null)) { k.delete(); return; }
        new Thread() {
            @Override public void run() {
                try {
                    if (kode == ALBUM) Foto.salin(getContentResolver().openInputStream(data.getData()), k);
                    Foto.siapkan(MainActivity.this, k);
                    fotoSiap = true;
                    kirim("foto", obj("hasil", "ok"));
                } catch (IOException e) {
                    kirim("foto", obj("hasil", "gagal"));
                } catch (RuntimeException e) {
                    kirim("foto", obj("hasil", "gagal"));
                } catch (OutOfMemoryError e) {
                    kirim("foto", obj("hasil", "gagal"));
                } finally {
                    k.delete();
                }
            }
        }.start();
    }

    private void mulaiCari() {
        hentiCari();
        try {
            BluetoothAdapter bt = p.bluetooth();
            if (bt == null || !bt.isEnabled() || !izinBt()) { kirim("bleSelesai", obj("galat", "izin")); return; }
            if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 31) {
                if (!punyaIzin(Manifest.permission.ACCESS_FINE_LOCATION)) { requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, IZIN_LOKASI); return; }
                LocationManager l = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                if (!l.isProviderEnabled(LocationManager.GPS_PROVIDER) && !l.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { kirim("bleSelesai", obj("galat", "lokasi")); return; }
            }
            BluetoothLeScanner s = bt.getBluetoothLeScanner();
            if (s == null) { kirim("bleSelesai", obj("galat", "izin")); return; }
            final ScanCallback c = new ScanCallback() {
                @Override public void onScanResult(int t, ScanResult r) {
                    String n = r.getScanRecord() == null ? null : r.getScanRecord().getDeviceName();
                    if (n == null) try { n = r.getDevice().getName(); } catch (SecurityException e) { /* nama tidak boleh dibaca */ }
                    // Perangkat tanpa nama hampir selalu bukan adaptor OBD.
                    if (n != null && n.trim().length() > 0) kirim("ble", obj("nama", n.trim(), "alamat", r.getDevice().getAddress()));
                }
                @Override public void onScanFailed(int e) { cari = null; kirim("bleSelesai", obj("galat", "gagal")); }
            };
            cari = c;
            s.startScan(c);
            utama.postDelayed(new Runnable() { @Override public void run() { if (cari == c) { hentiCari(); kirim("bleSelesai", new JSONObject()); } } }, 12000);
        } catch (SecurityException e) {
            kirim("bleSelesai", obj("galat", "izin"));
        }
    }

    private void hentiCari() {
        ScanCallback c = cari;
        cari = null;
        if (c == null) return;
        try {
            BluetoothLeScanner s = p.bluetooth().getBluetoothLeScanner();
            if (s != null) s.stopScan(c);
        } catch (RuntimeException e) {
            // Bluetooth dimatikan atau izin dicabut: pencarian sudah berhenti sendiri
        }
    }

    private void buka(Intent i) {
        try { startActivity(i); } catch (RuntimeException e) { kirim("segarkan", new JSONObject()); }
    }

    // ---------- Rekaman ----------

    private File folder() { File f = new File(getFilesDir(), "rekaman"); f.mkdirs(); return f; }

    private File berkas(String n) { return n.matches("PY-OBD-[0-9-]+\\.csv") ? new File(folder(), n) : null; }

    private void salin(File a, OutputStream o) throws IOException {
        InputStream in = new FileInputStream(a);
        try { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } finally { in.close(); o.close(); }
    }

    private void ekspor(final String nama, final boolean bagi) {
        final File f = berkas(nama);
        if (f == null || !f.exists()) { kirim("ekspor", obj("ok", false)); return; }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT < 29 && !punyaIzin(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            eksporTunda = nama; eksporBagi = bagi;
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, IZIN_TULIS);
            return;
        }
        new Thread() {
            @Override public void run() {
                try {
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues v = new ContentValues();
                        v.put(MediaStore.MediaColumns.DISPLAY_NAME, nama);
                        v.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
                        v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PY-OBD");
                        Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                        if (u == null) throw new IOException("ditolak");
                        salin(f, getContentResolver().openOutputStream(u));
                        terkirim(u, bagi);
                    } else {
                        File d = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "PY-OBD");
                        d.mkdirs();
                        File t = new File(d, nama);
                        salin(f, new FileOutputStream(t));
                        MediaScannerConnection.scanFile(MainActivity.this, new String[]{t.getPath()}, new String[]{"text/csv"}, new MediaScannerConnection.OnScanCompletedListener() {
                            @Override public void onScanCompleted(String s, Uri u) { terkirim(u, bagi && u != null); }
                        });
                    }
                } catch (IOException e) {
                    kirim("ekspor", obj("ok", false));
                } catch (RuntimeException e) {
                    kirim("ekspor", obj("ok", false));
                }
            }
        }.start();
    }

    private void terkirim(Uri u, boolean bagi) {
        kirim("ekspor", obj("ok", true, "bagi", bagi));
        if (bagi) buka(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null));
    }

    private void pasangPenuh() {
        akar.setSystemUiVisibility(penuh ? View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE : bilah);
        akar.requestApplyInsets();
    }
    private int bilah;

    // ---------- Jembatan ke halaman ----------
    private final class Jembatan {
        @JavascriptInterface public void pilihFoto(final String dari) { utama.post(new Runnable() { @Override public void run() { MainActivity.this.pilihFoto(dari.equals("kamera")); } }); }
        /** true sekali setelah foto baru siap disunting. */
        @JavascriptInterface public boolean fotoSiap() { boolean b = fotoSiap; fotoSiap = false; return b; }
        @JavascriptInterface public boolean simpanFoto(String data) { return Foto.simpan(MainActivity.this, data); }
        @JavascriptInterface public String versi() { return BuildInfo.VERSI; }
        @JavascriptInterface public String bahasa() { return Locale.getDefault().getLanguage(); }
        @JavascriptInterface public boolean gelap() { return MainActivity.this.gelap(); }
        @JavascriptInterface public String baca(String k) { return p.sp.getString("ui." + k, ""); }
        @JavascriptInterface public void simpan(String k, String v) { p.sp.edit().putString("ui." + k, v).apply(); }

        @JavascriptInterface public String keadaan() { return p.mesin.keadaan(); }
        @JavascriptInterface public String sensor() { return p.mesin.sensor(); }
        @JavascriptInterface public void bersihkanBbm() { p.mesin.bersihkanBbm(); p.simpanTrip(); }
        @JavascriptInterface public String harian() { return p.mesin.harian(); }
        @JavascriptInterface public String hasil() { return p.mesin.hasil(); }
        @JavascriptInterface public void pantau(String s) { p.mesin.pantau(s); }
        @JavascriptInterface public void minta(String s) { p.mesin.minta(s); }
        @JavascriptInterface public String protokol() { return String.valueOf(p.mesin.protokol()); }
        @JavascriptInterface public void resetTrip(String s) { p.mesin.resetTrip(s); p.simpanTrip(); }
        @JavascriptInterface public void sprint(boolean b) { p.mesin.sprint(b); }
        @JavascriptInterface public String log() { return p.mesin.log.semua(); }

        @JavascriptInterface public void setel(String s) {
            try {
                JSONObject o = new JSONObject(s);
                p.bahasa = o.optString("bahasa", "id");
                p.mesin.setelBensin(o.optDouble("bSilinder", 1.6), o.optDouble("bVe", 80), o.optDouble("bKoreksi", 0));
                p.mesin.setelSolar(o.optDouble("sSilinder", 2), o.optDouble("sTorsi", 240), o.optDouble("sTenaga", 100), o.optDouble("sKoreksi", 0));
                p.mesin.setelBbm(o.optString("bbm", "auto"));
                p.mesin.setel(o.optDouble("suhu", 105), o.optDouble("laju", 0), o.optDouble("rpm", 0), o.optBoolean("aki", true));
            } catch (JSONException e) {
                p.mesin.log.tulis("setelan rusak diabaikan");
            }
        }

        @JavascriptInterface public String adaptor() {
            try {
                BluetoothAdapter bt = p.bluetooth();
                if (bt == null) return "{\"galat\":\"tiada\"}";
                if (!izinBt()) return "{\"galat\":\"izin\"}";
                if (!bt.isEnabled()) return "{\"galat\":\"mati\"}";
                JSONArray a = new JSONArray();
                Set<BluetoothDevice> d = bt.getBondedDevices();
                if (d != null) for (BluetoothDevice x : d) {
                    if (Build.VERSION.SDK_INT >= 18 && x.getType() == BluetoothDevice.DEVICE_TYPE_LE) continue;
                    a.put(obj("nama", x.getName() == null ? x.getAddress() : x.getName(), "alamat", x.getAddress()));
                }
                return obj("daftar", a).toString();
            } catch (SecurityException e) {
                return "{\"galat\":\"izin\"}";
            }
        }

        @JavascriptInterface public void izin() { utama.post(new Runnable() { @Override public void run() { mintaIzinBt(); } }); }
        @JavascriptInterface public void bukaBluetooth() { buka(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        @JavascriptInterface public void cariBle(final boolean mulai) { utama.post(new Runnable() { @Override public void run() { if (mulai) mulaiCari(); else hentiCari(); } }); }

        @JavascriptInterface public void sambung(final String jenis, final String nama, final String alamat, final String protokol) {
            p.sambung(jenis, nama, alamat, protokol);
            utama.post(new Runnable() { @Override public void run() {
                // Sekali saja: tanpa izin ini sambungan tetap jalan, hanya notifikasinya tidak tampil.
                if (Build.VERSION.SDK_INT >= 33 && !p.sp.getBoolean("tanyaNotif", false) && !punyaIzin(Manifest.permission.POST_NOTIFICATIONS)) {
                    p.sp.edit().putBoolean("tanyaNotif", true).apply();
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
                }
            } });
        }
        @JavascriptInterface public void putus() { p.putus(); }

        @JavascriptInterface public boolean rekam(boolean mulai, String kolom) {
            if (!mulai) { p.mesin.tutupRekaman(); return true; }
            File f = new File(folder(), "PY-OBD-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".csv");
            return p.mesin.mulaiRekam(f, kolom);
        }
        @JavascriptInterface public String rekaman() {
            JSONArray a = new JSONArray();
            String[] l = folder().list();
            if (l != null) {
                Arrays.sort(l, Collections.reverseOrder());
                for (String n : l) if (berkas(n) != null) a.put(obj("nama", n, "ukuran", berkas(n).length()));
            }
            return a.toString();
        }
        @JavascriptInterface public String isiRekaman(String n) {
            File f = berkas(n);
            if (f == null || f.length() > 20000000) return "";
            try { ByteArrayOutputStream b = new ByteArrayOutputStream(); salin(f, b); return b.toString("UTF-8"); } catch (IOException e) { return ""; }
        }
        @JavascriptInterface public void hapusRekaman(String n) { File f = berkas(n); if (f != null) f.delete(); }
        @JavascriptInterface public void eksporRekaman(final String n, final boolean bagi) { utama.post(new Runnable() { @Override public void run() { ekspor(n, bagi); } }); }

        @JavascriptInterface public void bagikan(String s) { buka(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), null)); }
        @JavascriptInterface public void bukaTautan(String u) { if (u.startsWith("https://")) buka(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }

        @JavascriptInterface public void layar(final boolean nyala) {
            utama.post(new Runnable() { @Override public void run() {
                if (nyala) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } });
        }
        @JavascriptInterface public void penuh(final boolean b) { utama.post(new Runnable() { @Override public void run() { penuh = b; pasangPenuh(); } }); }
        @JavascriptInterface public void warna(final boolean g) {
            utama.post(new Runnable() { @Override public void run() {
                akar.setBackgroundColor(g ? 0xFF0A0D10 : 0xFFD9DEE2);
                bilah = g || Build.VERSION.SDK_INT < 23 ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
                getWindow().setStatusBarColor(Build.VERSION.SDK_INT < 23 && !g ? 0xFF52606A : Color.TRANSPARENT);
                if (!penuh) akar.setSystemUiVisibility(bilah);
            } });
        }

        @JavascriptInterface public void cekVersi() { new Thread() { @Override public void run() { kirim("versi", Pembaruan.cek()); } }.start(); }
        @JavascriptInterface public void unduhVersi() {
            new Thread() { @Override public void run() {
                String h = Pembaruan.unduh(MainActivity.this);
                kirim("unduh", obj("hasil", h));
                if (h.equals("selesai")) Pembaruan.bukaUnduhan(MainActivity.this);
            } }.start();
        }
    }
}
