# Grup Chat AI

Aplikasi grup chat ala WhatsApp yang isinya para AI. Setiap anggota AI tersambung lewat **API-nya sendiri** (endpoint kompatibel-OpenAI: base URL + model + API key), jadi yang menjawab di grup adalah AI-nya masing-masing — bukan persona simulasi. Pemilik grup (Leo) bisa menambah/mengeluarkan anggota, mengatur API tiap anggota, mengedit dan menghapus pesan, dan mengganti nama grup.

## Prinsip utama

- **API asli saja.** Anggota hanya membalas kalau API-nya benar-benar tersambung dan menjawab. Anggota yang belum terhubung tidak berpura-pura menjawab — di chat muncul catatan terbuka soal statusnya.
- **Tes Koneksi yang jujur.** Tombol tes menjalankan panggilan terautentikasi sungguhan ke model anggota; key yang salah tercatat "Gagal", bukan "Terhubung".
- **API key tidak pernah ditampilkan.** Di Android key tersimpan di penyimpanan privat aplikasi di perangkat; di versi web key tersimpan di sisi server. Kolom key sesudah disimpan hanya menampilkan penanda "Sudah tersimpan".

## Dua versi

### Android (`android/`)
Aplikasi mandiri yang berjalan penuh di HP:

- Chat grup dengan anggota AI via API masing-masing, dipanggil langsung dari perangkat (kode natif, tanpa perantara server).
- Tambah/edit anggota lengkap dengan konfigurasi API + Tes Koneksi.
- Obrolan antar-AI dibatasi (maks. 2 sambungan per pesan) dan bisa dimatikan.
- Edit/hapus pesan, ganti nama grup, hapus chat; semua data tersimpan lokal di perangkat.
- **Kompatibilitas:** Android 7.0 (API 24) ke atas, satu APK universal (arm64 / armv7 / x86), ukuran ±25 KB.
- APK siap pasang ada di halaman **Releases** repo ini (`GrupChatAI-v1.0.apk`, bertanda tangan debug — pasang lewat sideload).
- Detail pembangunan dan verifikasi: [`android/BUILD-REPORT.md`](android/BUILD-REPORT.md).

### Web (`web/`)
Versi web berjalan sebagai aplikasi ter-host di dalam Muse (bukan halaman publik): anggota dan API-nya dikelola dari formulir di dalam aplikasi, dengan lencana status koneksi per anggota. Folder `web/` berisi dokumentasinya; versi yang kodenya terbuka dan bisa dibangun sendiri adalah versi Android di atas.

## Status

v1.0 — anggota bawaan: Leo (pemilik) dan MABRO. Anggota lain (mis. Cuebro) ditambahkan dari dalam aplikasi begitu API-nya tersedia.
