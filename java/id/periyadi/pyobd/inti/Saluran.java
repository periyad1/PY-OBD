package id.periyadi.pyobd.inti;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Jalur byte dua arah ke adaptor: Bluetooth, BLE, Wi-Fi, atau demo. */
public interface Saluran {
    /** Membuka sambungan; boleh memblokir. Dipanggil di thread mesin. */
    void buka() throws IOException;
    InputStream masuk() throws IOException;
    OutputStream keluar() throws IOException;
    void tutup();
}
