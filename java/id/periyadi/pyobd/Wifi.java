package id.periyadi.pyobd;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

import id.periyadi.pyobd.inti.Saluran;

/** Adaptor Wi-Fi: soket TCP biasa, umumnya 192.168.0.10:35000. */
final class Wifi implements Saluran {
    private final Context c;
    private final String host;
    private final int port;
    private volatile Socket s;

    Wifi(Context c, String alamat) {
        this.c = c;
        int i = alamat.lastIndexOf(':');
        host = alamat.substring(0, i);
        port = Integer.parseInt(alamat.substring(i + 1));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void buka() throws IOException {
        // Wi-Fi adaptor tidak punya internet, jadi Android mengarahkan soket ke data seluler.
        // Soket harus diikat langsung ke jaringan Wi-Fi.
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities k = cm.getNetworkCapabilities(n);
            if (k != null && k.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !k.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) s = n.getSocketFactory().createSocket();
        }
        if (s == null) s = new Socket();
        s.setTcpNoDelay(true);
        s.connect(new InetSocketAddress(host, port), 8000);
    }

    @Override public InputStream masuk() throws IOException { return s.getInputStream(); }
    @Override public OutputStream keluar() throws IOException { return s.getOutputStream(); }
    @Override public void tutup() { Socket x = s; if (x != null) try { x.close(); } catch (IOException e) { /* sudah tertutup */ } }
}
