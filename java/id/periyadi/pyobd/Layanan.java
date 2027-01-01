package id.periyadi.pyobd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

/** Menjaga sambungan, rekaman, dan peringatan tetap berjalan saat aplikasi lain dibuka. */
public final class Layanan extends Service implements Runnable {
    private static final String KANAL = "sambungan", PUTUS = "putus";
    private final Handler h = new Handler(Looper.getMainLooper());
    private Pusat p;
    private PowerManager.WakeLock kunci;
    private int nomor;
    private String teksLalu = "", ingatLalu = "";
    private long aktifTerakhir, bunyiTerakhir, simpanTerakhir;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        p = Pusat.ambil(this);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel k = new NotificationChannel(KANAL, p.t("Sambungan mobil", "Car connection"), NotificationManager.IMPORTANCE_LOW);
            k.setShowBadge(false);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(k);
        }
        kunci = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "pyobd:baca");
        kunci.setReferenceCounted(false);
        aktifTerakhir = simpanTerakhir = SystemClock.elapsedRealtime();
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) {
        nomor = id;
        teksLalu = teks();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(1, kabar(teksLalu), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            else startForeground(1, kabar(teksLalu));
        } catch (RuntimeException e) {
            p.mesin.log.tulis("layanan latar gagal: " + e.getMessage());
            stopSelf();
            return START_NOT_STICKY;
        }
        if (i != null && PUTUS.equals(i.getAction())) p.putus();
        aktifTerakhir = SystemClock.elapsedRealtime();
        h.removeCallbacks(this);
        h.postDelayed(this, 1000);
        return START_NOT_STICKY;
    }

    private String teks() {
        String s = p.mesin.tahap();
        if (s.equals("aktif")) return p.mesin.merekam() ? p.t("Tersambung, sedang merekam", "Connected, recording") : p.t("Tersambung", "Connected");
        if (s.equals("tunggu")) return p.t("Menunggu kunci diputar ke ON", "Waiting for the key to be turned to ON");
        if (s.equals("ulang")) return p.t("Menyambung ulang", "Reconnecting");
        return p.t("Menyambung", "Connecting");
    }

    private Notification kabar(String isi) {
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, KANAL) : new Notification.Builder(this);
        return b.setSmallIcon(R.drawable.ikon_kecil).setContentTitle("PY-OBD, " + p.nama).setContentText(isi).setOngoing(true).setShowWhen(false)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), fl))
                .addAction(new Notification.Action.Builder(0, p.t("Putuskan", "Disconnect"),
                        PendingIntent.getService(this, 1, new Intent(this, Layanan.class).setAction(PUTUS), fl)).build())
                .build();
    }

    @Override
    public void run() {
        long k = SystemClock.elapsedRealtime();
        String s = p.mesin.tahap();
        if (s.equals("putus") || s.equals("galat")) { stopSelf(nomor); return; }
        if (s.equals("aktif")) {
            aktifTerakhir = k;
            kunci.acquire(60000); // diperpanjang tiap detik; lepas sendiri bila layanan mati
        } else {
            if (kunci.isHeld()) kunci.release();
            if (k - aktifTerakhir > 10 * 60000L) { p.mesin.log.tulis("10 menit tanpa mobil, diputus"); p.putus(); }
        }
        if (k - simpanTerakhir > 20000) { simpanTerakhir = k; p.simpanTrip(); }
        String t = teks();
        if (!t.equals(teksLalu)) { teksLalu = t; ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, kabar(t)); }
        String g = p.mesin.peringatan();
        if (g.length() > 0 && (!g.equals(ingatLalu) && k - bunyiTerakhir > 3000 || k - bunyiTerakhir > 30000)) { bunyiTerakhir = k; bunyi(); }
        ingatLalu = g;
        h.postDelayed(this, 1000);
    }

    private void bunyi() {
        try {
            final ToneGenerator g = new ToneGenerator(AudioManager.STREAM_MUSIC, 95);
            g.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 1400);
            h.postDelayed(new Runnable() { @Override public void run() { g.release(); } }, 1600);
        } catch (RuntimeException e) {
            // jalur suara sedang dipakai penuh; peringatan tetap tampil di layar
        }
    }

    @Override public void onTaskRemoved(Intent i) { p.putus(); stopSelf(); }

    @Override
    public void onDestroy() {
        h.removeCallbacks(this);
        if (kunci.isHeld()) kunci.release();
        p.simpanTrip();
        super.onDestroy();
    }
}
