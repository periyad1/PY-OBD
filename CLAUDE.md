# PY-OBD: aturan kerja

1. Tanpa Gradle (`build.sh`), Java 8 tanpa lambda, minimal Android 5 (head unit), target SDK 35. `sdk/android-34.jar` hanya untuk kompilasi, tidak ikut ke APK.
2. `java/.../inti/` harus tetap Java murni (tanpa kelas Android) supaya bisa diuji di komputer. Uji: `uji/uji-inti.sh [port ELM327-emulator]` dan `python3 uji/uji.py`.
3. Header ELM selalu menyala (ATH1); kode mobil CAN dan non-CAN berbeda bentuk, jangan disatukan.
4. Ke mobil hanya boleh mengirim permintaan baca, kecuali hapus kode (mode 04) yang harus dikonfirmasi dan ditolak saat mobil berjalan.
5. Warna status tetap: hijau aman, kuning waspada, merah bahaya; jangan ikut aksen tema.
6. Kode khusus pabrikan (P1xxx, dst.) tidak diberi arti tebakan.
7. Jangan menambah REQUEST_INSTALL_PACKAGES (memicu blokir Play Protect).
8. Semua teks dari adaptor, mobil, atau pengguna lewat `e()` sebelum masuk HTML.
