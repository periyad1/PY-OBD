package id.periyadi.pyobd;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.util.Base64;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** Foto mobil pengguna: dikecilkan, ditegakkan, lalu disimpan di dalam aplikasi saja. */
final class Foto {
    private static final int SISI = 1800;
    private static final long MAKS = 80L << 20;
    private Foto() { }

    static File folder(Context c) { File f = new File(c.getFilesDir(), "foto"); f.mkdirs(); return f; }
    static File mentah(Context c) { return new File(folder(c), "mentah"); }
    static File mobil(Context c) { return new File(folder(c), "mobil"); }

    static void salin(InputStream in, File f) throws IOException {
        if (in == null) throw new IOException("tidak bisa dibuka");
        OutputStream o = new FileOutputStream(f);
        try {
            byte[] b = new byte[65536];
            long jumlah = 0;
            int n;
            while ((n = in.read(b)) > 0) { jumlah += n; if (jumlah > MAKS) throw new IOException("terlalu besar"); o.write(b, 0, n); }
        } finally { in.close(); o.close(); }
    }

    /** Membaca berkas gambar apa pun yang dikenal Android dan menaruh hasilnya di mentah(). Transparansi dipertahankan. */
    static void siapkan(Context c, File asal) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(asal.getPath(), o);
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("bukan gambar");
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= SISI) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        Bitmap b = BitmapFactory.decodeFile(asal.getPath(), o);
        if (b == null) throw new IOException("gambar rusak");
        Matrix m = new Matrix();
        float k = Math.min(1f, SISI / (float) Math.max(b.getWidth(), b.getHeight()));
        m.postScale(k, k);
        int arah = ExifInterface.ORIENTATION_NORMAL;
        try { arah = new ExifInterface(asal.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, arah); } catch (IOException e) { /* PNG dan sejenisnya tidak punya EXIF */ }
        if (arah == ExifInterface.ORIENTATION_ROTATE_90) m.postRotate(90);
        else if (arah == ExifInterface.ORIENTATION_ROTATE_180) m.postRotate(180);
        else if (arah == ExifInterface.ORIENTATION_ROTATE_270) m.postRotate(270);
        b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        File t = new File(folder(c), "sementara");
        OutputStream w = new FileOutputStream(t);
        // JPEG tidak menyimpan data lokasi dari foto asli karena gambar ditulis ulang.
        try { b.compress(b.hasAlpha() ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 90, w); } finally { w.close(); }
        b.recycle();
        if (!t.renameTo(mentah(c))) throw new IOException("gagal menyimpan");
    }

    /** data = isi base64 dari canvas. */
    static boolean simpan(Context c, String data) {
        try {
            int i = data.indexOf("base64,");
            if (i < 0 || data.length() > 12000000) return false;
            byte[] b = Base64.decode(data.substring(i + 7), Base64.DEFAULT);
            File t = new File(folder(c), "sementara");
            FileOutputStream w = new FileOutputStream(t);
            try { w.write(b); } finally { w.close(); }
            mentah(c).delete();
            return t.renameTo(mobil(c));
        } catch (IOException e) {
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
