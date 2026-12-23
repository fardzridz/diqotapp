# Status Widget Jadwal Sholat (Fase 3 — awal)

**Tanggal:** 21 Desember 2026  
**Lingkup:** modul baru `:platform:widget` (RemoteViews/AppWidget), integrasi `DiqotApp`, teks bantuan Pengaturan.

---

## 1. Ringkasan

Widget layar utama **"Jadwal Sholat"** (4×2 sel, dapat diubah ukuran) menampilkan waktu sholat berikutnya, hitung mundur langsung, progres menuju waktu berikutnya, lima waktu sholat hari ini, tanggal Hijriah, dan nama lokasi. Semua data dihitung offline dari pengaturan tersimpan + Rust core (`prayer-engine`, `calendar-engine`). Memakai **RemoteViews** (tanpa dependensi Glance/web).

---

## 2. Modul `:platform:widget`

Didaftarkan di `android/settings.gradle.kts` dan `android/app/build.gradle.kts`.

### `PrayerWidgetData.kt` (177 baris)
`PrayerWidgetData.load(context): PrayerWidgetSnapshot?`:
- Membaca `UserSettings` lewat `SettingsRepository.settingsFlow.first()`.
- Menghitung jadwal kemarin, hari ini, dan besok via `PrayerNativeBridge.computeDay(...)` memakai lokasi, parameter hisab, dan **standar waktu tampilan** yang dipilih pengguna (Waktu Setempat / Istiwak / Ghurubiyah) — sehingga angka jam di widget sama dengan Beranda.
- Waktu berikutnya = kejadian pertama > sekarang di antara 5 waktu wajib (Fajr, Dhuhr, Asr, Maghrib, Isha; Imsak/Terbit/Dhuha tidak diikutkan). Label Jumat untuk Dzuhur di hari Jumat.
- Progres = (sekarang − waktu sebelumnya) / (berikutnya − sebelumnya) × 100; bila belum ada waktu sebelumnya (sebelum Subuh) memakai jendela 6 jam ke belakang.
- Lima baris waktu hari ini dengan format 12/24 jam sesuai pengaturan; baris yang menjadi waktu berikutnya ditandai `isNext`.
- Tanggal Hijriah memakai `CalendarNativeBridge.gregorianToHijri` dengan aturan zona "Tanggal ikut zona ponsel".
- `PrayerWidgetSnapshot(locationName, hijriDateLabel, nextPrayerName, nextPrayerTime, nextPrayerEpochSeconds, progressPercent, prayers)`.

### `PrayerWidgetUpdater.kt` (108 baris)
- `updateAll(context)` — cari semua id widget milik `PrayerWidgetProvider` lewat `AppWidgetManager`; jika tidak ada widget, langsung kembali (tanpa kerja).
- `updateWidgets(context, ids)` — memuat snapshot, membangun `RemoteViews`, memanggil `updateAppWidget` untuk tiap id, lalu menjadwalkan penyegaran berikutnya.
- `buildRemoteViews`:
  - Teks lokasi, tanggal Hijriah, nama & jam sholat berikutnya; sembunyikan tanggal Hijriah bila gagal dihitung.
  - **Chronometer** `widget_countdown` diset `setChronometer(id, elapsedRealtime + sisa, "%s lagi", true)` dan `setChronometerCountDown(true)` → hitung mundur berjalan setiap detik tanpa pembaruan app.
  - `ProgressBar` horizontal (`max 100`, progress persen).
  - Lima kolom waktu: label & jam; kolom waktu berikutnya berwarna lime (`widget_lime`), lainnya putih/putih redup.
  - Klik seluruh widget membuka aplikasi lewat `packageManager.getLaunchIntentForPackage`.
- `scheduleRefresh(context, nextPrayerEpochSeconds)` — `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, epoch*1000 + 1000 ms, PendingIntent broadcast ACTION_REFRESH)`; tanpa izin exact alarm.
- `cancelRefresh(context)` — dipanggil saat widget terakhir dihapus (`onDisabled`).
- `ACTION_REFRESH = "id.far.diqot.platform.widget.action.REFRESH"`.

### `PrayerWidgetProvider.kt` (50 baris)
- `onUpdate` → `updateWidgets`; `onEnabled` → `updateAll`; `onDisabled` → `cancelRefresh`.
- `onReceive` menangani `ACTION_REFRESH`, `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED` → `updateAll`.
- Semua pekerjaan berat berjalan di `Dispatchers.IO` dengan `goAsync()` + `pendingResult.finish()` di `finally`.

### Resource XML
- `res/layout/widget_prayer_schedule.xml` — tata letak RemoteViews: jade gradient rounded 24 dp; baris atas lokasi + tanggal Hijriah (10 sp); baris kedua nama + jam waktu berikutnya (17 sp bold, jam lime) dan Chronometer rata kanan (11 sp); progress 4 dp; baris lima waktu (label 9 sp, jam 11 sp bold). Tinggi konten ±105 dp sehingga muat di `minHeight 110 dp`.
- `res/drawable/widget_background.xml` — shape gradient jade `#2F846D → #246B57` (token hero, disalin karena XML widget tidak memakai Compose).
- `res/values/colors.xml` — `widget_lime #C4D945`, `widget_track #264A32`, teks putih 100/80/65%.
- `res/values/strings.xml` — label "Jadwal Sholat", deskripsi widget.
- `res/xml/prayer_widget_info.xml` — `minWidth 250dp`, `minHeight 110dp`, `minResizeWidth 180dp`, `minResizeHeight 80dp`, `targetCellWidth 4`, `targetCellHeight 2`, `resizeMode horizontal|vertical`, `updatePeriodMillis 0`, `previewLayout` = layout widget, `widgetCategory home_screen`, `description`.
- `AndroidManifest.xml` modul — receiver `PrayerWidgetProvider` (`exported=true`, label `@string/widget_label`) dengan intent-filter `APPWIDGET_UPDATE`, `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED` dan meta-data `android.appwidget.provider`.

### Integrasi aplikasi
- `DiqotApp`: `LaunchedEffect(loadedSettings)` memanggil `PrayerWidgetUpdater.updateAll(context)` di `Dispatchers.IO` setiap pengaturan selesai dimuat/berubah (lokasi, hisab, format jam, standar waktu, zona tanggal, hasil pulihkan cadangan) → widget langsung mengikuti pengaturan baru dan alarm refresh dijadwalkan ulang ke waktu sholat berikutnya.
- Pengaturan → Panduan & FAQ: bagian **"Widget jadwal sholat"** menjelaskan cara menambah widget.

---

## 3. Bukti build & uji

- `:app:assembleDebug` sukses — APK final `25.239.156` byte (21 Des 2026 15:28).
- `adb shell dumpsys appwidget` (emulator x86_64 API 36): provider terdaftar — `cmp=ComponentInfo{id.far.diqot.app/id.far.diqot.platform.widget.PrayerWidgetProvider}`, `min=(64001x28161)` (250×110 dp), `minResize=(46081x20481)` (180×80 dp), `updatePeriodMillis=0`, `resizeMode=3`, `widgetCategory=1`.
- **Uji render RemoteViews di HP fisik** (Xiaomi 2602DPT53G, Android 17, 1268×2756, 520 dpi) memakai Activity debug sementara `WidgetPreviewActivity` yang memanggil `RemoteViews.apply(...)` di wadah setinggi **110 dp** (setara tinggi minimum widget):
  - Tampil kartu jade rounded dengan lokasi nyata **"Kecamatan Bugul Kidul, Kota Pasuruan"**, tanggal **"12 Rajab 1448 H"**, waktu berikutnya **"Maghrib 18:20"** (lime), chronometer hidup **"2.19.07 lagi"** (berjalan mundur), progress bar lime, dan lima kolom **Subuh 04:18 · Dzuhur 12:02 · Ashar 15:29 · Maghrib 18:20 (lime) · Isya 19:35** — seluruh teks muat tanpa terpotong pada tinggi 110 dp.
  - Waktu yang tampil sama dengan standar **Istiwak (WIS)** yang dipilih pengguna di aplikasi (Beranda menampilkan 04:18/12:02/15:29/18:19–18:20/19:36), membuktikan pembacaan pengaturan + Rust core + standar waktu bekerja; hitung mundur memakai waktu sipil absolut (epoch) sehingga tetap benar.
  - Percobaan pertama dengan tata letak awal (132 dp) menunjukkan baris waktu terpotong → tata letak dipadatkan (lokasi + Hijriah satu baris, chronometer pindah ke baris waktu berikutnya, font & margin diperkecil) lalu diuji ulang pada 110 dp dan tampil utuh.
- Activity debug `WidgetPreviewActivity` (+ `buildPreview`) sudah **dihapus** sebelum build final; build final diverifikasi ulang tanpa `WidgetPreviewActivity` di manifest gabungan.
- Tidak ada `FATAL EXCEPTION` saat uji preview di HP.

---

## 4. Batasan & yang belum diuji

- **Penempatan widget di launcher nyata belum diuji otomatis** (launcher emulator tidak stabil pada sesi uji; menambah widget ke layar utama HP fisik tidak dilakukan otomatis agar tidak mengubah layar pengguna). Uji render memakai `RemoteViews.apply` pada Activity — mekanisme inflasi & aksi RemoteViews yang sama, tetapi tata letak sel 4×2 aktual, perilaku resize, dan pemilihan dari daftar widget perlu dicoba langsung di HP (tahan layar utama → Widget → "Jadwal Sholat").
- Pembaruan otomatis saat waktu sholat tiba (alarm `ACTION_REFRESH`), setelah boot/perubahan zona, dan saat ketuk widget membuka aplikasi belum diamati berjalan real-time di launcher; logika penjadwalan & broadcast sudah terpasang.
- Chronometer berformat "H:MM:SS lagi" mengikuti format durasi sistem (di HP uji tampil "2.19.07 lagi"); setelah mencapai 0 sebelum alarm refresh dieksekusi (AlarmManager inexact bisa tertunda saat Doze), chronometer dapat sementara menghitung naik sampai refresh berikutnya menggantinya.
- Widget memakai palet jade terang yang sama di tema terang/gelap (tidak ada varian gelap terpisah), hanya menampilkan 5 waktu wajib (tanpa Imsak/Dhuha/Terbit), dan belum punya layar konfigurasi/per-widget (lokasi mengikuti pengaturan aplikasi).
- Belum ada widget jam/ kalender terpisah maupun pratinjau kustomisasi widget.
