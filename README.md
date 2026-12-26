# LumiTube 2 · Projek Lumi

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
