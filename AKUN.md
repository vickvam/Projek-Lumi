# Mengaktifkan akun YouTube untuk LumiTube

LumiTube memakai izin baca Google melalui Google Play Services. Paket Android dan sertifikat yang didaftarkan harus sama dengan rilis GitHub. Pendaftaran cukup sekali oleh pengelola aplikasi. Pengguna tidak perlu membuat API key sendiri.

## Pengaturan pengelola

1. Di [Google Cloud](https://console.cloud.google.com/), pilih proyek khusus LumiTube. [Aktifkan YouTube Data API v3](https://console.cloud.google.com/apis/library/youtube.googleapis.com).
2. Atur nama aplikasi serta kontak di [Google Auth Platform](https://console.cloud.google.com/auth/branding). Tetapkan audiens dan tambahkan akun penguji bila proyek masih dalam mode pengujian.
3. Di [Data Access](https://console.cloud.google.com/auth/scopes), tambahkan scope `https://www.googleapis.com/auth/youtube.readonly`.
4. Di [Clients](https://console.cloud.google.com/auth/clients), buat klien **Android**. Gunakan nama paket `id.lumitube.app` dan SHA-1 `E6:BB:FE:E0:2A:22:19:97:19:11:22:DA:E3:2C:E9:02:37:F8:2D:48`.
5. Pasang APK rilis. Tekan **Masuk dengan Google** dan pilih akun penguji yang memiliki channel YouTube. Untuk distribusi umum, lengkapi persyaratan verifikasi Google dan tinjau kebijakan penggunaan data YouTube.

Tidak ada kolom client secret di aplikasi. Jangan bagikan sandi, kode login, token, data cookie, atau kunci penandatanganan.

## Cara kerja

- Buka Pengaturan → Akun YouTube → Kelola. Pilih Masuk dengan Google atau Sinkronkan lagi.
- Setelah persetujuan, perangkat menghubungi API YouTube langsung. Aplikasi meminta channel, langganan, playlist yang dimiliki, video dalam playlist, dan daftar video yang disukai. Setiap permintaan mengambil maksimal 50 entri per halaman dan berlanjut selama ada halaman berikutnya.
- Data tersalin ke profil aktif. Sinkronisasi menambah item baru dan mempertahankan perubahan lokal. Penghapusan dari YouTube tidak menghapus salinan di LumiTube. Video tak tersedia bisa dilewati. Jika proses terganggu, ulangi dari profil yang sama.
- Profil yang sudah dikaitkan tidak akan mencampur data dari channel berbeda. Gunakan profil baru untuk channel lain. Kelola atau cabut izin di [Koneksi akun Google](https://myaccount.google.com/connections). Mencabut izin tidak menghapus salinan lokal. Kelola salinan melalui koleksi dan pengaturan profil.
- Aplikasi tidak menyimpan token ke penyimpanan aplikasi. Google Play Services mengelola izin akun. Riwayat dan Tonton Nanti memakai data lokal karena kedua daftar ini tidak tersedia lewat YouTube Data API.
- Rekomendasi di perangkat dibuat oleh mesin lokal. Perpindahan akun tidak memindahkan beranda personalisasi YouTube.

[Otorisasi Android](https://developer.android.com/identity/authorization) · [Kebijakan OAuth](https://developers.google.com/identity/protocols/oauth2/policies) · [Daftar yang didukung](https://developers.google.com/youtube/v3/docs/playlistItems/list)
