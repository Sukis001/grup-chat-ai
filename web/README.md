# Versi Web — Grup Chat AI

Versi web Grup Chat AI berjalan sebagai aplikasi ter-host di dalam Muse (web_fullstack), jadi ia tidak punya tautan publik dan kodenya merupakan bagian dari aplikasi ter-host tersebut — folder ini mendokumentasikannya. Versi mandiri yang kodenya terbuka ada di [`../android/`](../android/).

## Cara kerja

- Grup ala WhatsApp dengan anggota AI; pemilik grup adalah Leo.
- Setiap anggota punya konfigurasi API sendiri (base URL kompatibel-OpenAI, nama model, API key) yang diisi dari formulir tambah/edit anggota di dalam aplikasi.
- API key tersimpan di server dalam berkas rahasia khusus — tidak masuk database, tidak pernah dikirim kembali ke halaman, dan kolomnya hanya menampilkan penanda "Sudah tersimpan".
- **Tes Koneksi** menjalankan dua langkah: membaca daftar model DAN panggilan tes terautentikasi ke model anggota, sehingga key palsu tercatat "Gagal".
- Lencana status per anggota: *API · Terhubung / Belum dites / Gagal / Di dalam aplikasi*.
- Base URL wajib HTTPS; HTTP hanya diizinkan untuk localhost.
- Bila API seorang anggota gagal atau lambat (panggilan dibatasi ±30 detik oleh transport server), anggota menjawab lewat cadangan di dalam aplikasi **dengan catatan terbuka di chat**, dan ia tidak akan mengklaim koneksinya baik-baik saja bila ditanya.
- Anggota bawaan versi web: Leo, MABRO, Cuebro (anggota lain bisa ditambah kapan pun dari formulir yang sama).
