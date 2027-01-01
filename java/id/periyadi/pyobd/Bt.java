package id.periyadi.pyobd;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

import id.periyadi.pyobd.inti.Saluran;

/** Bluetooth klasik, profil serial (SPP). */
@SuppressWarnings("MissingPermission")
final class Bt implements Saluran {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final BluetoothAdapter bt;
    private final String alamat;
    private volatile BluetoothSocket s;
    private volatile boolean tutup;

    Bt(BluetoothAdapter bt, String alamat) { this.bt = bt; this.alamat = alamat; }

    @Override
    public void buka() throws IOException {
        try {
            if (bt == null || !bt.isEnabled()) throw new IOException("Bluetooth mati");
            BluetoothDevice d = bt.getRemoteDevice(alamat);
            try { bt.cancelDiscovery(); } catch (SecurityException e) { /* tanpa izin cari, tidak ada pencarian yang perlu dihentikan */ }
            IOException sebab = null;
            // Banyak adaptor tiruan hanya menerima salah satu dari tiga cara ini.
            for (int i = 0; i < 3 && !tutup; i++) {
                BluetoothSocket x = null;
                try {
                    if (i == 0) x = d.createRfcommSocketToServiceRecord(SPP);
                    else if (i == 1) x = d.createInsecureRfcommSocketToServiceRecord(SPP);
                    else x = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                    s = x;
                    x.connect();
                    return;
                } catch (IOException e) {
                    sebab = e;
                } catch (ReflectiveOperationException e) {
                    // cara ketiga tidak tersedia di Android ini
                }
                if (x != null) try { x.close(); } catch (IOException e) { /* memang gagal terbuka */ }
            }
            throw sebab != null ? sebab : new IOException("dibatalkan");
        } catch (SecurityException e) {
            throw new IOException("izin Bluetooth belum diberikan");
        } catch (IllegalArgumentException e) {
            throw new IOException("alamat tidak sah");
        }
    }

    @Override public InputStream masuk() throws IOException { return s.getInputStream(); }
    @Override public OutputStream keluar() throws IOException { return s.getOutputStream(); }

    @Override
    public void tutup() {
        tutup = true;
        BluetoothSocket x = s;
        if (x != null) try { x.close(); } catch (IOException e) { /* sudah tertutup */ }
    }
}
