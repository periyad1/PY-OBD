package id.periyadi.pyobd;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.content.Context;
import android.os.Build;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import id.periyadi.pyobd.inti.Saluran;

/** Bluetooth LE: mencari pasangan karakteristik tulis + notifikasi yang dipakai adaptor ELM327. */
@SuppressWarnings({"MissingPermission", "deprecation"})
final class Ble extends BluetoothGattCallback implements Saluran {
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final int TULIS = BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE;
    private static final int KABAR = BluetoothGattCharacteristic.PROPERTY_NOTIFY | BluetoothGattCharacteristic.PROPERTY_INDICATE;
    private final Context c;
    private final BluetoothAdapter bt;
    private final String alamat;
    private final LinkedBlockingQueue<byte[]> terima = new LinkedBlockingQueue<byte[]>();
    private final Semaphore langkah = new Semaphore(0), tulis = new Semaphore(0);
    private volatile BluetoothGatt gatt;
    private volatile boolean putus;
    private volatile int hasil;
    private BluetoothGattCharacteristic kirim;

    Ble(Context c, BluetoothAdapter bt, String alamat) { this.c = c; this.bt = bt; this.alamat = alamat; }

    @Override
    public void buka() throws IOException {
        try {
            if (bt == null || !bt.isEnabled()) throw new IOException("Bluetooth mati");
            BluetoothDevice d = bt.getRemoteDevice(alamat);
            gatt = Build.VERSION.SDK_INT >= 23 ? d.connectGatt(c, false, this, BluetoothDevice.TRANSPORT_LE) : d.connectGatt(c, false, this);
            if (gatt == null) throw new IOException("BLE tidak tersedia");
            tunggu("menyambung", 15000);
            if (!gatt.discoverServices()) throw new IOException("layanan BLE gagal dibaca");
            tunggu("layanan", 10000);
            BluetoothGattCharacteristic dengar = pilih();
            gatt.setCharacteristicNotification(dengar, true);
            BluetoothGattDescriptor x = dengar.getDescriptor(CCCD);
            if (x != null) {
                boolean indikasi = (dengar.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0;
                x.setValue(indikasi ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                if (gatt.writeDescriptor(x)) tunggu("notifikasi", 5000);
            }
            gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH);
        } catch (SecurityException e) {
            throw new IOException("izin Bluetooth belum diberikan");
        } catch (IllegalArgumentException e) {
            throw new IOException("alamat tidak sah");
        }
    }

    /** Mengisi kirim dan mengembalikan karakteristik notifikasi. */
    private BluetoothGattCharacteristic pilih() throws IOException {
        // Layanan yang lazim dipakai adaptor OBD didahulukan, sisanya dicoba bila bentuknya cocok.
        String[] kenal = {"0000fff0", "0000ffe0", "000018f0", "e7810a71"};
        for (int putaran = 0; putaran <= kenal.length; putaran++) {
            for (BluetoothGattService s : gatt.getServices()) {
                String u = s.getUuid().toString();
                if (putaran < kenal.length ? !u.startsWith(kenal[putaran]) : u.startsWith("00001800") || u.startsWith("00001801") || u.startsWith("0000180a") || u.startsWith("0000180f")) continue;
                BluetoothGattCharacteristic n = null, w = null;
                for (BluetoothGattCharacteristic k : s.getCharacteristics()) {
                    int p = k.getProperties();
                    if (n == null && (p & KABAR) != 0) n = k;
                    // Karakteristik tulis yang terpisah lebih disukai daripada yang merangkap notifikasi.
                    if ((p & TULIS) != 0 && (w == null || (w.getProperties() & KABAR) != 0 && (p & KABAR) == 0)) w = k;
                }
                if (n != null && w != null) {
                    w.setWriteType((w.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0
                            ? BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT : BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE);
                    kirim = w;
                    return n;
                }
            }
        }
        throw new IOException("perangkat BLE ini bukan adaptor serial");
    }

    private void tunggu(String apa, int ms) throws IOException {
        try {
            if (!langkah.tryAcquire(ms, TimeUnit.MILLISECONDS)) throw new IOException("BLE " + apa + ": kehabisan waktu");
        } catch (InterruptedException e) {
            throw new IOException("dihentikan");
        }
        if (putus || hasil != BluetoothGatt.GATT_SUCCESS) throw new IOException("BLE " + apa + " gagal, kode " + hasil);
    }

    @Override
    public void onConnectionStateChange(BluetoothGatt g, int status, int baru) {
        if (status != BluetoothGatt.GATT_SUCCESS || baru == BluetoothGatt.STATE_DISCONNECTED) {
            hasil = status;
            putus = true;
            terima.add(new byte[0]);
            tulis.release();
            langkah.release();
        } else if (baru == BluetoothGatt.STATE_CONNECTED) {
            hasil = 0;
            langkah.release();
        }
    }
    @Override public void onServicesDiscovered(BluetoothGatt g, int status) { hasil = status; langkah.release(); }
    @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) { hasil = status; langkah.release(); }
    @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic k, int status) { tulis.release(); }
    @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic k) {
        byte[] b = k.getValue();
        if (b != null && b.length > 0) terima.add(b.clone());
    }

    @Override
    public InputStream masuk() {
        return new InputStream() {
            private byte[] kini = new byte[0];
            private int i;
            @Override public int read() throws IOException {
                byte[] b = new byte[1];
                return read(b, 0, 1) < 0 ? -1 : b[0] & 255;
            }
            @Override public int read(byte[] b, int o, int n) throws IOException {
                while (i >= kini.length) {
                    if (putus && terima.isEmpty()) return -1;
                    try { kini = terima.take(); } catch (InterruptedException e) { throw new IOException("dihentikan"); }
                    i = 0;
                }
                int m = Math.min(n, kini.length - i);
                System.arraycopy(kini, i, b, o, m);
                i += m;
                return m;
            }
        };
    }

    @Override
    public OutputStream keluar() {
        return new OutputStream() {
            @Override public void write(int b) throws IOException { write(new byte[]{(byte) b}, 0, 1); }
            @Override public void write(byte[] b, int o, int n) throws IOException {
                try {
                    for (int p = o; p < o + n; p += 20) {
                        if (putus) throw new IOException("BLE terputus");
                        byte[] x = new byte[Math.min(20, o + n - p)];
                        System.arraycopy(b, p, x, 0, x.length);
                        tulis.drainPermits();
                        kirim.setValue(x);
                        if (!gatt.writeCharacteristic(kirim)) throw new IOException("BLE gagal menulis");
                        tulis.tryAcquire(2000, TimeUnit.MILLISECONDS);
                    }
                } catch (InterruptedException e) {
                    throw new IOException("dihentikan");
                } catch (SecurityException e) {
                    throw new IOException("izin Bluetooth dicabut");
                }
            }
        };
    }

    @Override
    public void tutup() {
        putus = true;
        terima.add(new byte[0]);
        langkah.release();
        tulis.release();
        BluetoothGatt g = gatt;
        gatt = null;
        if (g != null) try { g.disconnect(); g.close(); } catch (SecurityException e) { /* izin dicabut: sistem yang memutus */ }
    }
}
