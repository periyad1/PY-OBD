package id.periyadi.pyobd;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import id.periyadi.pyobd.inti.Mesin;
import id.periyadi.pyobd.inti.Saluran;
import id.periyadi.pyobd.inti.Tiruan;

/** Mesin tunggal yang dipakai bersama layar dan layanan latar. */
final class Pusat {
    private static Pusat satu;
    final Mesin mesin = new Mesin();
    final Context c;
    final SharedPreferences sp;
    volatile String nama = "", bahasa = "id";
    private volatile boolean demo;

    static synchronized Pusat ambil(Context c) {
        if (satu == null) satu = new Pusat(c.getApplicationContext());
        return satu;
    }

    private Pusat(Context c) {
        this.c = c;
        sp = c.getSharedPreferences("pyobd", Context.MODE_PRIVATE);
        mesin.muatTrip(sp.getString("trip", ""));
    }

    String t(String id, String en) { return "en".equals(bahasa) ? en : id; }

    BluetoothAdapter bluetooth() {
        BluetoothManager m = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
        return m == null ? null : m.getAdapter();
    }

    void simpanTrip() { if (!demo) sp.edit().putString("trip", mesin.simpanTrip()).apply(); }

    void sambung(final String jenis, String nama, final String alamat, String protokol) {
        simpanTrip();
        mesin.putus();
        // Perjalanan mobil contoh tidak boleh mengotori catatan perjalanan sungguhan.
        mesin.muatTrip(jenis.equals("demo") ? "" : sp.getString("trip", ""));
        demo = jenis.equals("demo");
        this.nama = nama;
        // "P5" = pengguna memilih protokol 5; "5" = protokol 5 hanya dicoba lebih dulu.
        mesin.sambung(nama, protokol.isEmpty() ? '0' : protokol.charAt(protokol.length() - 1), protokol.startsWith("P"), new Mesin.Pabrik() {
            @Override public Saluran buat() {
                if (jenis.equals("bt")) return new Bt(bluetooth(), alamat);
                if (jenis.equals("ble")) return new Ble(c, bluetooth(), alamat);
                if (jenis.equals("wifi")) return new Wifi(c, alamat);
                return new Tiruan(18, alamat.endsWith("solar"));
            }
        }, true);
        try {
            Intent i = new Intent(c, Layanan.class);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
        } catch (RuntimeException e) {
            mesin.log.tulis("layanan latar ditolak Android: " + e.getMessage());
        }
    }

    void putus() {
        simpanTrip();
        mesin.putus();
        if (demo) { demo = false; mesin.muatTrip(sp.getString("trip", "")); }
        // Layanan berhenti sendiri begitu melihat mesin putus. Menghentikannya dari sini bisa mendahului
        // startForeground() dan membuat Android menutup paksa aplikasi.
    }
}
