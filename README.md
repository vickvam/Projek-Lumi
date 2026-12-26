<p align="center"><img src="res/drawable-nodpi/logo.png" width="96" alt="LumiTube"></p>

# LumiTube · Projek Lumi

Aplikasi Android berbahasa Indonesia dengan warna biru laut dan toska. Navigasi dan koleksi dibuat di Android. Video, hasil pencarian, komentar dan Shorts menggunakan situs seluler YouTube di WebView.

[Unduh APK stabil](https://github.com/vickvam/Projek-Lumi/releases/latest/download/LumiTube.apk) · [Catatan versi](CHANGELOG.md)

## Mulai menonton

Gunakan Android 10 ke atas dengan Android System WebView yang diperbarui dan koneksi internet. Cari judul lewat kaca pembesar atau bagikan tautan YouTube ke LumiTube.

| Aksi | Cara |
|---|---|
| Melompat | Ketuk dua kali sisi kiri atau kanan. Pilih 5, 10, 15 atau 30 detik di pengaturan. |
| Mempercepat | Tahan video untuk 2× lalu lepaskan. |
| Zoom | Cubit dengan dua jari. Pilih Ukuran asli dari tombol ▶ untuk mengatur ulang. |
| Menyimpan | Buka video, pilih ▶ lalu Simpan ke Tonton nanti. |
| Timer | Pilih ▶ lalu Timer tidur. Timer berlaku selama halaman tetap aktif. |
| Memperbarui | Pilih Pengaturan → Cek update. Versi stabil lebih baru diunduh otomatis. Pilih Pasang setelah verifikasi. |

## Privasi dan batasan

Koleksi tersimpan di perangkat. Riwayat lokal mencatat hingga 100 tautan video terakhir yang dibuka. Menonaktifkannya tidak menghapus cookie atau histori layanan YouTube. Pencarian suara memakai pengenal suara perangkat. Aplikasi menghubungi GitHub saat diminta memeriksa versi. Izin pemasangan aplikasi diperlukan untuk memasang pembaruan dari dalam aplikasi.

Fungsi situs, login, Shorts, kualitas dan iklan diatur oleh YouTube. Beberapa alur masuk dapat ditolak di WebView. Buka di luar akan meneruskan tautan ke aplikasi lain. Gestur, kontrol dan PiP bergantung pada struktur pemutar web dan perangkat. Belum ada perekaman, editor kreator, unduhan video offline atau sinkronisasi akun native. Aplikasi independen ini tidak menyertakan kode dari APK YouTube.

## Build dan pengujian

Gunakan JDK 17, Android SDK platform 35, Build Tools 35.0.0, zip dan Node 20. Atur ANDROID_HOME. Untuk paket uji, siapkan kunci sendiri di direktori privat di luar repo. Jangan menimpa kunci rilis.

```bash
export LUMI_KEYS="$(mktemp -d)"
openssl rand -hex 24 > "$LUMI_KEYS/pass"
keytool -genkeypair -alias lumi -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Test" -keystore "$LUMI_KEYS/key.p12" -storepass:file "$LUMI_KEYS/pass"
bash build.sh
npm install --no-save --no-package-lock jsdom@24
node tests/player.cjs
javac -d build/tests src/id/lumitube/app/Version.java tests/Versions.java
java -cp build/tests Versions
```

Hasil uji di build/LumiTube.apk memakai tanda tangan berbeda. Untuk rilis gunakan kunci asli, naikkan versi manifest dengan rumus mayor × 10000 + minor × 100 + patch. Salin hasil bertanda tangan ke dist/LumiTube.apk, jalankan `sha256sum dist/LumiTube.apk > dist/SHA256SUMS`, perbarui catatan perubahan, lalu push ke main. Workflow memeriksa build, tes, dan paket distribusi sebelum menerbitkan tag vX.Y.Z.

Inspirasi proyek dapat dilihat di [Sonavelt](https://github.com/Agapenordev/sonavelt) dan [Flow](https://github.com/Flow-Tube/Flow). Logo disediakan oleh pemilik proyek.
