# Grup Chat AI — APK Build Report (v1.0)

**Hasil: APK BERHASIL DIBANGUN dan terverifikasi strukturnya.**
File: `GrupChatAI-v1.0.apk` (di folder ini) — 25.066 byte — SHA-256 `188b4336ac27760cc3a3d6628c013642f3b9ec1a32eaab25c3fa293bd3a76d88`

> Catatan kejujuran: APK ini **belum diuji terpasang di perangkat/emulator** — di VM ini tidak ada device maupun emulator. Verifikasi yang dilakukan adalah level artefak (badging, isi zip, verifikasi tanda tangan). Instalasi pertama adalah langkah Leo di POCO M5-nya.

## Isi aplikasi

- **Grup chat ala WhatsApp** (tema hijau gelap WA, bubble, nama pengirim berwarna, jam, indikator mengetik) — UI satu halaman HTML/CSS/JS di `assets`, dirender WebView.
- **Anggota bawaan: Leo (pemilik) + MABRO saja.** Cuebro *tidak* dimasukkan sebagai anggota bawaan (arahan Leo) — ia atau AI lain mana pun bisa ditambahkan kapan pun lewat formulir tambah anggota.
- **Formulir tambah/edit anggota lengkap**: nama, emoji, warna, catatan kepribadian (system prompt), Base URL API (kompatibel OpenAI), nama model, API key — plus tombol **Tes Koneksi** yang menjalankan panggilan tes *sungguhan* (chat completion 1 token ke endpoint anggota itu) dan menampilkan hasil aslinya.
- **Balasan API asli saja — tanpa balasan simulasi.** Anggota AI hanya membalas dari respons endpoint-nya sendiri. Anggota yang API-nya belum diatur tidak membalas (muncul catatan jujur di chat, sekali per konfigurasi). Anggota yang panggilannya gagal memunculkan catatan "API \<nama\> gagal: \<error asli\>".
- **Balasan antar-AI**: setelah balasan pertama masuk, satu anggota lain yang terhubung boleh menanggapi (maks. 2 follow-up per pesan Leo), bisa dimatikan di menu grup.
- **Kekuasaan pemilik**: edit pesan apa pun, hapus pesan apa pun, ganti nama grup, hapus semua chat, tambah/edit/hapus anggota.
- **Persistensi di perangkat**: anggota + pesan tersimpan di file privat aplikasi (`filesDir/store.json`) lewat bridge natif.
- **Keamanan key**: API key hanya ada di penyimpanan privat aplikasi. Halaman web tidak pernah menerima key asli (hanya flag "sudah tersimpan"); key hanya dikirim ke endpoint milik anggota itu sendiri sebagai header `Authorization: Bearer`. Tidak ada logging key. Panggilan API dilakukan dari kode natif (HttpURLConnection), jadi CORS/mixed-content WebView tidak bisa mengganggu — endpoint `http://127.0.0.1:…` lokal di HP pun bisa dijangkau (cleartext diizinkan untuk itu).

## Kompatibilitas (permintaan Leo: banyak device)

- **minSdk 24 (Android 7.0)** — dibuktikan dari `aapt dump badging`: `sdkVersion:'24'`, `targetSdkVersion:'34'`.
  Alasan tidak turun ke 21: WebView bawaan Android 5.x yang tidak ter-update memakai Chromium terlalu lama untuk JavaScript aplikasi ini (arrow function/`const`/`fetch`-era) — menurunkan ke 21 berisiko mengorbankan fungsi inti di device yang WebView-nya tidak ter-update. API 24 adalah titik terendah yang aman untuk stack ini.
- **Satu APK universal**: tanpa ABI splits, tanpa app bundle, **tanpa native .so sama sekali** (WebView + kode JVM murni) → satu file yang sama jalan di arm64, armv7, dan x86.
- Kode natif menghindari API di atas level 24 (penjagaan tidak diperlukan karena tidak ada yang dipakai); JS/CSS memakai ES6 dasar yang didukung WebView Android 7+.
- Ukuran kecil: **±25 KB**.

## Bukti verifikasi artefak

```
package: name='com.luascok.grupchatai' versionCode='1' versionName='1.0' compileSdkVersion='34'
sdkVersion:'24'
targetSdkVersion:'34'
application-label:'Grup Chat AI'
launchable-activity: name='com.luascok.grupchatai.MainActivity'
uses-permission: android.permission.INTERNET, android.permission.ACCESS_NETWORK_STATE
Isi APK: AndroidManifest.xml, resources.arsc, assets/index.html, classes.dex (di root)
apksigner verify: OK — Signer CN=Android Debug, O=Android, C=US (debug-signed)
```

## Toolchain & jalur build (transparan)

- OpenJDK 17.0.21 (apt), Android SDK platform android-34 (ext12) + build-tools 34.0.0 (diunduh resmi dari dl.google.com), di `~/workspace/grup-chat-ai-apk/android-sdk/`.
- **Jalur Gradle dicoba dulu dan gagal di VM ini**: daemon Gradle 8.7 berulang kali mati/hilang dari registry di tengah resolusi plugin (VM RAM-nya sangat padat oleh proses platform lain; swap tidak diizinkan sandbox). Setelah percobaan nyata berulang, build dialihkan ke **pipeline manual resmi** dengan tool SDK yang sama: `aapt2 compile/link → javac → d8 → zipalign → apksigner`. Konsekuensinya kode natif ditulis ulang dari Kotlin ke **Java murni** (fitur identik, tanpa dependensi Kotlin stdlib — APK jadi lebih kecil). Konfigurasi Gradle tetap tersimpan di `project/` sebagai referensi.
- Proyek: `~/workspace/grup-chat-ai-apk/project/` (sumber Java di `app/src/main/java/com/luascok/grupchatai/`, UI di `app/src/main/assets/index.html`).

## Cara instal (untuk Leo)

1. Unduh `GrupChatAI-v1.0.apk` ke HP.
2. Buka file-nya; bila diminta, izinkan "install dari sumber tidak dikenal" untuk aplikasi yang dipakai membuka file (Files/Chrome).
3. Ketuk **Install**. Aplikasi muncul dengan nama **Grup Chat AI**.
4. Buka aplikasi → ketuk 👥 → pilih anggota → isi Base URL + model + API key → **Simpan & Tes Koneksi**.

## Batasan

- **Debug-signed** (sertifikat Android Debug standar) — bukan untuk Play Store; instalasi lewat sideload.
- Belum diuji di perangkat nyata (tidak ada device/emulator di VM build).
- Update versi berikutnya = build APK baru dan instal menimpa (data aplikasi tetap selama package id + sertifikat sama).
- Tombol Back menutup panel/menu di dalam aplikasi; keluar aplikasi pakai tombol Home.
