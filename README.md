# LumiTube 2.1 · Projek Lumi

Aplikasi Android native berbasis [Flow](https://github.com/Flow-Tube/Flow/tree/3ed077f7311aacf1df9bd1ac2b743e6c6eaabd91). Kotlin, Jetpack Compose dan Media3 menggantikan pembungkus web versi pertama. Tema laut, dua logo LumiTube dan jalur pembaruan khusus untuk paket id.lumitube.app.

[Unduh APK stabil](https://github.com/vickvam/Projek-Lumi/releases/latest/download/LumiTube.apk) · [Perubahan](CHANGELOG.md)

## Build

Gunakan JDK 21, Android SDK dan Python 3. Jalankan dari folder repo ini dengan folder kerja baru. Versi hulu dikunci agar perubahan dapat ditinjau dan dibangun ulang.

```sh
git clone https://github.com/Flow-Tube/Flow.git native
git -C native checkout --detach 3ed077f7311aacf1df9bd1ac2b743e6c6eaabd91
python3 prepare.py native
cd native
bash gradlew :app:assembleGithubRelease
```

Workflow membuat arsip kode lengkap termasuk perubahan dan APK tanpa tanda tangan. Penandatanganan dilakukan terpisah. Kunci privat tidak masuk repo.

## Kredit

Flow © 2025–2026 A-EDev dan kontributor. Perubahan LumiTube oleh Projek Lumi, 27 Desember 2026. Distribusi kode di bawah GNU GPL v3, lihat LICENSE dan pemberitahuan dependensi di sumber lengkap. Logo disediakan pemilik proyek. [Sonavelt](https://github.com/Agapenordev/sonavelt) menjadi referensi pengalaman pemutaran.

## Pemeriksaan rilis

`LegacyImport.kt` membawa riwayat dan Tonton Nanti dari instalasi lama ke profil utama. `LumiTest.kt` memeriksa format tautan, pemilihan APK dan nomor versi. Pengujian juga mencakup gestur dan status pembaruan dari Flow.

Berkas JSON di folder release menyimpan ID build, checksum dan selisih biner BSDIFF antara APK tanpa tanda tangan dan APK yang ditandatangani secara lokal. Selisih hanya berlaku untuk hasil build tersebut dan tidak memuat kunci privat. Alur publikasi memeriksa kedua checksum dan sertifikat, mencoba pembaruan dari versi 1.0.0 di Android 15, lalu menerbitkan APK, checksum dan arsip sumber lengkap. Unduh arsip LumiTube-source.tar.gz dari rilis untuk membangun langsung dengan Gradle tanpa langkah persiapan ulang.

## Akun YouTube

[Pengaturan akun dan privasi](AKUN.md) menjelaskan aktivasi klien Android, izin baca, data yang bisa diambil dan batas sinkronisasi. Tampilan masuk dan beranda ada di Tide.kt. Permintaan API ada di YouTubeLibrary.kt. Kode tambahan ini disalin ke modul aplikasi oleh prepare.py. Pilih **Lanjut sebagai tamu** untuk menonton tanpa akun.
