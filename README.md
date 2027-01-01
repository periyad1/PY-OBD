<p align="center"><img src="assets/logo.png" width="110" alt="Logo PY-OBD"></p>

# PY-OBD

Pemindai OBD-II untuk Android. Hubungkan HP ke mobil lewat adaptor ELM327, lalu lihat kondisi mobil, baca kode kerusakan, dan hitung konsumsi BBM. Gratis, tanpa iklan, tanpa akun. Dibuat oleh Periyadi.

*[English below](#english)*

<p align="center"><img src="gambar/beranda.png" width="250" alt="Beranda"> <img src="gambar/dasbor.png" width="250" alt="Dasbor"> <img src="gambar/kode.png" width="250" alt="Kode kerusakan"></p>

## Fitur

- **Beranda:** gambar mobil dengan penanda kondisi mesin, aki, dan BBM. Bisa memakai foto mobil sendiri.
- **Dasbor:** jarum, angka, dan grafik yang bisa diatur, plus mode HUD.
- **Kode kerusakan:** baca dan hapus, dengan 369 arti kode dalam bahasa Indonesia dan Inggris.
- **Konsumsi BBM:** "1 liter = … km" untuk mobil bensin dan solar, lengkap dengan biaya.
- **Perjalanan:** Trip A/B, rekaman CSV, dan uji 0–100 km/jam.
- **Peringatan berbunyi:** mesin panas, aki tidak terisi, batas kecepatan.
- Tampilan potret untuk HP dan lanskap untuk head unit.

## Yang diperlukan

- Android 5.0 ke atas.
- Adaptor ELM327: Bluetooth, Bluetooth LE, atau Wi-Fi.
- Mobil dengan OBD-II standar. Umumnya mobil bensin Eropa sejak 2001 dan solar sejak 2004; mobil lain belum tentu.

Sudah dicoba di Peugeot 307 SW bensin (ISO 14230-4 KWP fast) dengan ELM327 v2.1. Mobil lain belum diuji, jadi laporan lewat Issues sangat membantu. Sertakan isi **Lainnya > Catatan sambungan**; nomor rangka tidak ikut tercatat di sana.

## Memasang

1. Unduh APK dari halaman [Releases](https://github.com/periyad1/PY-OBD/releases/latest), lalu buka dari folder Unduhan.
2. Pasang adaptor di soket OBD dan putar kunci ke ON. Mesin tidak perlu dinyalakan.
3. Pasangkan adaptor di setelan Bluetooth HP (PIN biasanya 1234 atau 0000), lalu pilih di aplikasi.

Belum punya adaptor? Ketuk **Lihat contoh** untuk mencoba semuanya dengan data contoh.

## Batasan

- Konsumsi BBM dihitung dari sensor, jadi perlu dicocokkan sekali dengan isi penuh di SPBU.
- Kode khusus pabrikan (misalnya P1xxx) tampil tanpa arti, dan kode ABS atau airbag umumnya tidak terbaca.
- Hasil bacaan adalah petunjuk awal, bukan pengganti pemeriksaan bengkel. Jangan mengoperasikan aplikasi saat menyetir.

## Merakit sendiri

`bash build.sh` (Android SDK platform 34, atau paket Debian `aapt2 dalvik-exchange zipalign apksigner` dan `sdk/android-34.jar`). Uji: `bash uji/uji-inti.sh` dan `python3 uji/uji.py`.

<a name="english"></a>

# English

An OBD-II scanner for Android. Connect your phone to your car through an ELM327 adapter to see its condition, read fault codes and work out fuel economy. Free, no ads, no account. Made by Periyadi.

- **Home:** a car picture with live status for engine, battery and fuel. Use your own photo if you like.
- **Gauges:** dials, numbers and graphs you can arrange, plus a HUD mode.
- **Fault codes:** read and clear, with 369 code descriptions in English and Indonesian.
- **Fuel economy:** "1 litre = … km" for petrol and diesel cars, with cost.
- **Trips:** Trip A/B, CSV recording and a 0–100 km/h timer.
- **Audible alerts:** overheating, battery not charging, speed limit.

**Needs:** Android 5.0 or later, an ELM327 adapter (Bluetooth, Bluetooth LE or Wi-Fi) and a car with standard OBD-II.

**Install:** download the APK from [Releases](https://github.com/periyad1/PY-OBD/releases/latest), plug in the adapter, turn the key to ON, pair the adapter in Bluetooth settings (PIN usually 1234 or 0000) and choose it in the app. No adapter yet? Tap **See a demo**.

Tested so far on one car, a petrol Peugeot 307 SW (ISO 14230-4 KWP fast) with an ELM327 v2.1. Reports about other cars are welcome in Issues. Readings are a starting point, not a replacement for a workshop inspection. Do not operate the app while driving.

---

Lisensi / License: MIT. Huruf / Typeface: Barlow (SIL Open Font License). PY-OBD dibuat mandiri, tidak terkait dengan / is not affiliated with Peugeot, Torque, or ELM Electronics.
