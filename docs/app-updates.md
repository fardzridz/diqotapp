# Pembaruan APK Diqot

Rilis pertama memakai **Diqot 0.2.0 Beta 1** dengan kode versi 2. Mekanisme ini ditujukan untuk distribusi APK langsung. Untuk distribusi Google Play, gunakan mekanisme pembaruan Google Play dan keluarkan izin `REQUEST_INSTALL_PACKAGES` dari varian Play.

## Di HP

Buka **Pengaturan → Info Diqot → Pembaruan aplikasi** untuk memeriksa rilis kapan saja. Diqot juga memeriksa saat dibuka jika data sudah berumur 12 jam. Android menjadwalkan pemeriksaan berkala dengan syarat jaringan tersedia. Waktu aktual bergantung pada koneksi, penghemat baterai, dan pembatasan latar belakang.

Notifikasi memakai kanal **Pembaruan aplikasi** dan memerlukan izin notifikasi. Ketuk notifikasi untuk melihat versi dan ukuran. **Nanti** menunda pengingat untuk kode versi tersebut. Pemeriksaan manual tetap tersedia. **Unduh** menyimpan APK di ruang privat aplikasi. Progres bisa disembunyikan atau dibatalkan. Jika proses aplikasi dihentikan saat transfer, unduhan yang belum selesai perlu dimulai lagi.

Diqot memeriksa ukuran, SHA-256, nama paket, kode versi, nama versi, dan sertifikat penanda tangan. Setelah verifikasi, pilih **Buka izin** bila Android meminta izin pemasangan dari Diqot. Kembali ke Diqot, ketuk **Pasang**, lalu konfirmasi di layar Android. Izin dapat dimatikan kembali setelah pemasangan. Berkas APK lama dibersihkan setelah pemeriksaan berhasil dan tidak ada pembaruan berikutnya.

## Menyiapkan rilis

1. Naikkan `versionCode` di `android/app/build.gradle.kts`. Untuk beta berikutnya, misalnya, gunakan kode 3 dan `versionName = "0.2.0-beta.2"`. Versi stabil memakai tiga angka tanpa akhiran.
2. Buat APK universal untuk paket `id.far.diqot.app`. Distribusi publik memakai APK release dengan kunci penandatangan produksi yang sama untuk setiap pembaruan. Simpan kunci di luar repositori. APK debug di HP pengembangan memerlukan sertifikat debug yang sama.
3. Jalankan perintah sesuai jalur dari akar repositori. Skrip memeriksa APK, menyiapkan nama aset dan menampilkan tag serta SHA-256. Skrip tidak mengunggah apa pun.

```powershell
./scripts/prepare-app-update.ps1 -Channel release -Apk 'C:\rilis\diqot-signed.apk'
```

Untuk pengujian pribadi dengan kunci debug lokal, gunakan perintah berikut.

```powershell
Set-Location android
./gradlew.bat :app:assembleDebug
Set-Location ..
./scripts/prepare-app-update.ps1 -Channel debug
```

4. Buat [GitHub Release](https://github.com/fardzridz/diqotapp/releases) untuk versi tersebut. Pakai tag persis seperti keluaran skrip, misalnya `v0.2.0-beta.1`. Centang **Set as a pre-release** untuk Beta. Lampirkan APK bertanda tangan yang sesuai dari `android/app/build/updates/<tag>/`. Nama contoh untuk kode 2 ialah `diqot-release-2.apk` atau `diqot-debug-2.apk`. Hindari membagikan APK debug sebagai distribusi publik.
5. Setelah publikasi, pastikan GitHub menampilkan aset dengan status `uploaded` dan digest SHA-256 yang sesuai. Uji dari kode versi yang lebih rendah. Jangan menimpa aset lama untuk menerbitkan perbaikan. Gunakan kode versi dan tag baru.

Diqot membaca 30 rilis terbaru lewat API publik GitHub. Rust memilih kode versi tertinggi yang sesuai dengan jenis build. Pengguna beta menerima beta dan versi stabil yang lebih baru. Pengguna stabil hanya menerima versi stabil. Draf, tag yang tidak sesuai, aset modul, dan APK dengan kode lama diabaikan. Setiap APK dibatasi hingga 512 MiB.

## Simulasi lokal

Build debug dengan opsi Gradle `-PdiqotUpdateTestPort=48931` menghasilkan versi uji `0.2.0-beta.0` kode 1. Gunakan hanya untuk uji pengembangan di HP yang menerima kode 1. Jangan memaksa penurunan versi pada instalasi pengguna.

Gunakan `adb reverse tcp:48931 tcp:48931` ke server lokal yang menyediakan `/releases` dengan respons JSON berbentuk daftar rilis GitHub dan `/update.apk` dengan APK tujuan. URL aset dalam JSON harus tetap mengikuti format GitHub yang valid. Digest dan sertifikat tetap diperiksa. Setelah pengujian, hapus penerusan dengan `adb reverse --remove tcp:48931`. Build biasa tidak memiliki pengalihan lokal.

Referensi teknis tersedia pada [GitHub Releases API](https://docs.github.com/en/rest/releases/releases), [penandatanganan Android](https://developer.android.com/studio/publish/app-signing), [izin pemasangan](https://developer.android.com/reference/android/content/pm/PackageManager#canRequestPackageInstalls()) dan [kebijakan Google Play](https://support.google.com/googleplay/android-developer/answer/12085295).
