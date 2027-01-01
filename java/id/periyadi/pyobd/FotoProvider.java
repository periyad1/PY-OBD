package id.periyadi.pyobd;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** Meminjamkan satu berkas sementara kepada aplikasi kamera untuk menaruh hasil jepretan. Tidak ada berkas lain yang bisa dibuka. */
public final class FotoProvider extends ContentProvider {
    static final Uri URI = Uri.parse("content://id.periyadi.pyobd.foto/kamera.jpg");

    static File berkas(Context c) { return new File(c.getCacheDir(), "kamera.jpg"); }

    @Override public boolean onCreate() { return true; }
    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        if (!URI.equals(u)) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(berkas(getContext()), ParcelFileDescriptor.parseMode(mode));
    }
    @Override public String getType(Uri u) { return "image/jpeg"; }
    @Override public Cursor query(Uri u, String[] a, String b, String[] c, String d) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String a, String[] b) { return 0; }
    @Override public int update(Uri u, ContentValues v, String a, String[] b) { return 0; }
}
