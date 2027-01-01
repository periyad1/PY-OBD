package id.periyadi.pyobd.inti;

import java.util.LinkedHashMap;
import java.util.Map;

/** Daftar sensor baku SAE J1979 (mode 01) dan nilai turunan. */
public final class Pid {
    public final String id, nama, name, satuan;
    /** Nomor PID, atau -1 untuk nilai turunan. */
    public final int kode;
    public final int byteIsi;
    public final double min, maks;
    public final int desimal;
    /** 0 = cepat berubah, 1 = sedang, 2 = lambat. */
    public final int kelas;

    private Pid(String id, int kode, int n, String nama, String name, String satuan, double min, double maks, int des, int kelas) {
        this.id = id; this.kode = kode; this.byteIsi = n; this.nama = nama; this.name = name; this.satuan = satuan;
        this.min = min; this.maks = maks; this.desimal = des; this.kelas = kelas;
    }

    public static final Map<String, Pid> SEMUA = new LinkedHashMap<String, Pid>();

    private static void p(int kode, int n, String nama, String name, String sat, double min, double maks, int des, int kelas) {
        String id = String.format("%02X", kode);
        SEMUA.put(id, new Pid(id, kode, n, nama, name, sat, min, maks, des, kelas));
    }

    private static void v(String id, String nama, String name, String sat, double min, double maks, int des, int kelas) {
        SEMUA.put(id, new Pid(id, -1, 0, nama, name, sat, min, maks, des, kelas));
    }

    static {
        p(0x0C, 2, "Putaran mesin", "Engine speed", "rpm", 0, 7000, 0, 0);
        p(0x0D, 1, "Kecepatan", "Vehicle speed", "km/h", 0, 220, 0, 0);
        p(0x05, 1, "Suhu air radiator", "Coolant temperature", "°C", 40, 130, 0, 2);
        v("BAT", "Tegangan aki", "Battery voltage", "V", 9, 16, 1, 2);
        p(0x04, 1, "Beban mesin", "Engine load", "%", 0, 100, 0, 0);
        p(0x11, 1, "Bukaan gas", "Throttle position", "%", 0, 100, 0, 0);
        v("LPH", "Konsumsi sesaat", "Fuel flow", "L/h", 0, 25, 1, 0);
        v("KML", "Efisiensi sesaat", "Instant economy", "km/L", 0, 30, 1, 0);
        v("KMT", "1 liter terakhir", "Last litre", "km/L", 0, 30, 1, 1);
        v("BST", "Tekanan turbo / vakum", "Boost / vacuum", "kPa", -100, 200, 0, 0);
        p(0x0B, 1, "Tekanan manifold", "Manifold pressure", "kPa", 0, 255, 0, 0);
        p(0x0F, 1, "Suhu udara masuk", "Intake air temperature", "°C", 0, 100, 0, 2);
        p(0x10, 2, "Aliran udara (MAF)", "Mass air flow", "g/s", 0, 200, 1, 0);
        p(0x0E, 1, "Waktu pengapian", "Timing advance", "°", -20, 60, 1, 0);
        p(0x2F, 1, "Isi tangki", "Fuel level", "%", 0, 100, 0, 2);
        p(0x5C, 1, "Suhu oli mesin", "Engine oil temperature", "°C", 40, 150, 0, 2);
        p(0x5E, 2, "Laju BBM dari ECU", "Engine fuel rate", "L/h", 0, 25, 1, 0);
        p(0x42, 2, "Tegangan modul ECU", "Control module voltage", "V", 9, 16, 1, 2);
        p(0x46, 1, "Suhu luar", "Ambient temperature", "°C", 0, 50, 0, 2);
        p(0x33, 1, "Tekanan udara luar", "Barometric pressure", "kPa", 60, 110, 0, 2);
        p(0x06, 1, "Trim BBM jangka pendek, bank 1", "Short fuel trim, bank 1", "%", -30, 30, 1, 1);
        p(0x07, 1, "Trim BBM jangka panjang, bank 1", "Long fuel trim, bank 1", "%", -30, 30, 1, 1);
        p(0x08, 1, "Trim BBM jangka pendek, bank 2", "Short fuel trim, bank 2", "%", -30, 30, 1, 1);
        p(0x09, 1, "Trim BBM jangka panjang, bank 2", "Long fuel trim, bank 2", "%", -30, 30, 1, 1);
        p(0x0A, 1, "Tekanan BBM", "Fuel pressure", "kPa", 0, 765, 0, 1);
        p(0x22, 2, "Tekanan rel BBM (relatif)", "Fuel rail pressure (relative)", "kPa", 0, 5200, 0, 1);
        p(0x23, 2, "Tekanan rel BBM", "Fuel rail pressure", "kPa", 0, 200000, 0, 1);
        for (int i = 0; i < 8; i++) p(0x14 + i, 2, "Sensor O2 " + (i + 1) + ", tegangan", "O2 sensor " + (i + 1) + " voltage", "V", 0, 1.3, 2, 1);
        for (int i = 0; i < 8; i++) p(0x24 + i, 4, "Sensor O2 " + (i + 1) + ", lambda", "O2 sensor " + (i + 1) + " lambda", "λ", 0, 2, 2, 1);
        for (int i = 0; i < 8; i++) p(0x34 + i, 4, "Sensor O2 " + (i + 1) + ", lambda (arus)", "O2 sensor " + (i + 1) + " lambda (current)", "λ", 0, 2, 2, 1);
        p(0x44, 2, "Lambda yang diminta", "Commanded lambda", "λ", 0, 2, 2, 1);
        p(0x2C, 1, "EGR yang diminta", "Commanded EGR", "%", 0, 100, 0, 1);
        p(0x2D, 1, "Selisih EGR", "EGR error", "%", -100, 100, 0, 1);
        p(0x2E, 1, "Pembuangan uap BBM", "Evaporative purge", "%", 0, 100, 0, 1);
        p(0x32, 2, "Tekanan uap BBM", "Evap vapor pressure", "Pa", -8192, 8192, 0, 1);
        for (int i = 0; i < 4; i++) p(0x3C + i, 2, "Suhu katalis, bank " + (i % 2 + 1) + " sensor " + (i / 2 + 1),
                "Catalyst temperature, bank " + (i % 2 + 1) + " sensor " + (i / 2 + 1), "°C", 0, 1000, 0, 2);
        p(0x43, 2, "Beban mutlak", "Absolute load", "%", 0, 200, 0, 0);
        p(0x45, 1, "Bukaan gas relatif", "Relative throttle", "%", 0, 100, 0, 0);
        p(0x47, 1, "Bukaan gas B", "Throttle position B", "%", 0, 100, 0, 0);
        p(0x48, 1, "Bukaan gas C", "Throttle position C", "%", 0, 100, 0, 0);
        p(0x49, 1, "Pedal gas D", "Accelerator pedal D", "%", 0, 100, 0, 0);
        p(0x4A, 1, "Pedal gas E", "Accelerator pedal E", "%", 0, 100, 0, 0);
        p(0x4B, 1, "Pedal gas F", "Accelerator pedal F", "%", 0, 100, 0, 0);
        p(0x4C, 1, "Aktuator gas yang diminta", "Commanded throttle actuator", "%", 0, 100, 0, 0);
        p(0x5A, 1, "Pedal gas relatif", "Relative accelerator pedal", "%", 0, 100, 0, 0);
        p(0x61, 1, "Torsi yang diminta", "Demanded torque", "%", -125, 130, 0, 0);
        p(0x62, 1, "Torsi nyata", "Actual torque", "%", -125, 130, 0, 0);
        p(0x63, 2, "Torsi acuan mesin", "Reference torque", "Nm", 0, 1000, 0, 2);
        p(0x5D, 2, "Waktu injeksi", "Injection timing", "°", -210, 302, 1, 0);
        p(0x52, 1, "Kadar etanol", "Ethanol content", "%", 0, 100, 0, 2);
        p(0x5B, 1, "Sisa baterai hybrid", "Hybrid battery remaining", "%", 0, 100, 0, 2);
        p(0x1F, 2, "Lama mesin menyala", "Run time since start", "s", 0, 7200, 0, 2);
        p(0x21, 2, "Jarak dengan lampu mesin menyala", "Distance with check light on", "km", 0, 65535, 0, 2);
        p(0x31, 2, "Jarak sejak kode dihapus", "Distance since codes cleared", "km", 0, 65535, 0, 2);
        p(0x30, 1, "Jumlah pemanasan sejak kode dihapus", "Warm-ups since codes cleared", "", 0, 255, 0, 2);
        p(0x4D, 2, "Lama berjalan dengan lampu mesin menyala", "Time run with check light on", "min", 0, 65535, 0, 2);
        p(0x4E, 2, "Waktu sejak kode dihapus", "Time since codes cleared", "min", 0, 65535, 0, 2);
        p(0xA6, 4, "Odometer", "Odometer", "km", 0, 999999, 1, 2);
    }

    /** d = byte isi setelah mode dan nomor PID. */
    public static double hitung(int k, int[] d) {
        int a = d[0], b = d.length > 1 ? d[1] : 0, ab = a * 256 + b;
        if (k >= 0x14 && k <= 0x1B) return a / 200.0;
        if (k >= 0x24 && k <= 0x2B || k >= 0x34 && k <= 0x3B || k == 0x44) return ab * 2 / 65536.0;
        if (k >= 0x3C && k <= 0x3F) return ab / 10.0 - 40;
        switch (k) {
            case 0x05: case 0x0F: case 0x46: case 0x5C: return a - 40;
            case 0x06: case 0x07: case 0x08: case 0x09: case 0x2D: return (a - 128) * 100 / 128.0;
            case 0x0A: return a * 3;
            case 0x0B: case 0x0D: case 0x30: case 0x33: return a;
            case 0x0C: return ab / 4.0;
            case 0x0E: return a / 2.0 - 64;
            case 0x10: return ab / 100.0;
            case 0x1F: case 0x21: case 0x31: case 0x4D: case 0x4E: case 0x63: return ab;
            case 0x22: return ab * 0.079;
            case 0x23: return ab * 10.0;
            case 0x32: return (short) ab / 4.0;
            case 0x42: return ab / 1000.0;
            case 0x43: return ab * 100 / 255.0;
            case 0x5D: return ab / 128.0 - 210;
            case 0x5E: return ab / 20.0;
            case 0x61: case 0x62: return a - 125;
            case 0xA6: return (a * 16777216.0 + d[1] * 65536.0 + d[2] * 256.0 + d[3]) / 10.0;
            default: return a * 100 / 255.0; // semua PID persen satu byte
        }
    }
}
