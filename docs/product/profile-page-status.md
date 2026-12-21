# Status Halaman Saya (Tab Profile)

**Tanggal:** 22 Desember 2026  
**Lingkup:** merapikan `feature:profile/ProfileScreen.kt` menjadi ringkasan pribadi yang fokus, tanpa duplikasi shortcut, sesuai diskusi produk.

---

## 1. Masalah sebelumnya

- 4 jalur ke Pengaturan (pill Lokasi, 3 baris hub, tombol gear) semuanya hanya membuka root Pengaturan.
- 2 jalur ke Buku Sholawat (pill + kartu koleksi).
- Info aplikasi dobel (tombol info kanan atas + kartu Tentang + dialog info), padahal halaman Info lengkap sudah ada di Pengaturan → Info far-fajr.
- Versi `0.2.0-poc` ditulis hardcoded di kartu Tentang.
- Tidak ada data khas "Saya" — isinya hanya kumpulan shortcut.

## 2. Struktur baru

Prinsip: **Saya = ringkasan pribadi + satu pintu ke Pengaturan**, satu aksi satu pintu.

1. **Header**: hanya tombol kaca **Pengaturan** di kanan atas; avatar ikon + judul "Saya" + subjudul "Tersimpan lokal di perangkat ini."
2. **Kartu "Catatan sholat"** (data nyata dari `WorshipTrackerRepository`):
   - Ringkasan `N/35 waktu tercatat` untuk 7 hari terakhir (termasuk hari ini) + "Hari ini X/5".
   - Grafik 7 hari dengan 5 segmen per hari (terisi dari bawah sesuai jumlah waktu wajib; hari ini disorot).
   - Tata letak: `summarizeTrackerWeek(entries, today)` di `:core:common` (hanya menghitung 5 waktu wajib; validasi key; batas jendela hari).
   - Jika belum ada catatan: judul "Belum ada catatan sholat" + petunjuk "Catat sholat harian lewat kartu di Beranda."
3. **Kartu "Koleksi sholawat"**: 4 statistik — **Favorit · Bookmark · Riwayat · Majelis**; ketuk kartu → tab Sholawat.
4. **Footer teks kecil**: `far-fajr <versi> · offline · data lokal`, versi dibaca dari `PackageManager` (bukan hardcoded).

Dihapus dari Saya: pill Lokasi/Buku Sholawat, 3 baris hub Pengaturan duplikat, kartu Tentang, dialog Info, tombol info kanan atas. Info aplikasi/bantuan/sumber/privasi/lisensi tetap di Pengaturan.

## 3. File yang berubah

- `android/core/common/src/main/kotlin/id/farfajr/core/common/PrayerTrackerSummary.kt` (baru: `PrayerDaySummary`, `PrayerWeekSummary`, `summarizeTrackerWeek`).
- `android/core/common/src/test/kotlin/id/farfajr/core/common/PrayerTrackerSummaryTest.kt` (baru: 4 test).
- `android/feature/profile/src/main/kotlin/id/farfajr/feature/profile/ProfileScreen.kt` (ditulis ulang, 289 baris; tidak lagi menerima `settings`).
- `android/feature/profile/build.gradle.kts` (+`:core:common`).
- `android/app/src/main/kotlin/id/farfajr/app/FarFajrApp.kt` (mengirim `trackerEntries` dan `today` dari `calendarToday` yang diperbarui tengah malam).

## 4. Bukti verifikasi

- `scripts/verify.ps1` → exit 0: Rust fmt/clippy + 40 test lulus; 53 unit test JVM lulus (0 gagal); `:app:assembleDebug` sukses.
- APK final `23.227.230` byte (22 Des 2026 05:26).
- Smoke test emulator x86_64 API 36: toggle tracker di Beranda (`1/5`) → halaman Saya menampilkan `1/35 waktu tercatat`, `7 hari terakhir · Hari ini 1/5`, 7 kolom hari dengan 5 segmen/hari (kolom hari ini disorot), 4 statistik koleksi, footer versi; tombol gear membuka Pengaturan; kartu koleksi membuka tab Buku Sholawat; tidak ada `FATAL EXCEPTION`.
- Verifikasi di **HP fisik** Xiaomi 2602DPT53G (Android 17): APK terpasang (`install -r` sukses, update 22 Des 05:30), halaman Saya tampil rapi pada skala layar asli — kartu "Catatan sholat" (empty state "Belum ada catatan sholat" + petunjuk "Catat sholat harian lewat kartu di Beranda."), kartu "Koleksi sholawat" (Favorit/Bookmark/Riwayat/Majelis), footer `far-fajr 0.2.0-poc · offline · data lokal`; tidak ada `FATAL EXCEPTION`.
