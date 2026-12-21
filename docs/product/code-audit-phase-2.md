# Audit Kode — Tahap 2 (Duplikasi, State, & Perbaikan Bug)

**Tanggal:** 21 Desember 2026  
**Lingkup:** memusatkan logika sholat yang terduplikasi, menyatukan codec data pengguna, memindahkan tracker sholat ke DataStore, menghilangkan blocking di receiver, memperbaiki bug kompas & tanggal, dan menahan render awal sampai pengaturan selesai dimuat.

---

## 1. Yang dikerjakan

### Modul baru `:core:common`
Didaftarkan di `android/settings.gradle.kts`; bergantung pada `:core:preferences` + `:core:nativebridge` (`api`).
- `PrayerMapping.kt`: `LocationSettings.toPrayerLocation()`, `UserSettings.toPrayerLocation()`, `PrayerCalculationSettings.toCalculationConfig()`, `UserSettings.toCalculationConfig()`, `PrayerTimeStandard.toNativeStandard()`, dan `ObligatoryPrayerKeys` (5 waktu wajib).
- `IslamicFormat.kt`: `HijriMonthNames`, `formatHijriDate(...)` (3 argumen / `CalendarHijriDate`), `hijriDateLabel(LocalDate)` (Rust core → fallback `java.time` → null), `hijriDateLabelOrGregorian`, `formatDisplayTime` (12/24 jam), `prayerLabel(slot/key, isFriday)`, `indonesianZoneLabel`, `prayerZoneBadge`.
- Helper di `:core:preferences` (`SettingsDateTime.kt`): `GENERIC_LOCATION_CURRENT`, `GENERIC_LOCATION_GPS`, `String.isGenericLocationName()`, `timezoneOrSystem()`, `UserSettings.dateZone()` (pengaturan "Tanggal ikut zona ponsel"), `todayInDateZone()`.

Pemakai yang direfaktor:
- `feature/home` (`HomeScreen.kt`, `HomeComponents.kt`): pakai common untuk konfigurasi/lokasi/standar waktu, label sholat, format jam, badge zona, bulan/format Hijriah; `SharedPreferences` tracker dihapus dari UI.
- `platform/widget` (`PrayerWidgetData.kt`): pakai common + `ObligatoryPrayerKeys`; duplikat `toCalculationConfig`, `formatDisplayTime`, `prayerLabel`, daftar bulan Hijriah, dan mapping standar waktu dihapus (193 → 108 baris).
- `platform/alarm` (`PrayerAlarmScheduler.kt`, `PrayerAlarmReceiver.kt`): pakai common; receiver memakai `prayerLabel` yang sama.
- `feature/calendar` (`CalendarFormat.kt`, `CalendarComponents.kt`): memakai `HijriMonthNames` + `formatHijriDate(CalendarHijriDate)` dari common.

### Codec data Sholawat & cadangan disatukan
- `SholawatUserDataCodec` (`core:sholawat`) kini `public` dan menjadi satu-satunya codec JSON data pengguna: potongan field untuk DataStore + `encodeUserState(JSONObject)` / `decodeUserState(JSONObject)` untuk cadangan. Batas `MAX_BOOKMARKS`/`MAX_HISTORY`/`MAX_MAJELIS_LISTS` dipindah ke codec dan dipakai `SholawatRepository`.
- `BackupCodec` (`app`) menghapus ±130 baris implementasi `encodeSholawat`/`decodeSholawat` (file 387 → 294 baris) dan memanggil codec tersebut. Format cadangan tetap `format: 1`; field baru `tracker` bersifat aditif (cadangan lama tanpa `tracker` terbaca sebagai peta kosong).

### Tracker sholat → DataStore
- Baru: `WorshipTrackerRepository` (`core:preferences`, DataStore `far_fajr_worship`) — `entries: Flow<Map<String, Set<String>>>`, `toggle(date, slotKey)`, `replaceAll(entries)`, `clear()`, `migrateLegacyPrefs()`.
  - Key lebih tua dari 60 hari dipangkas saat data diubah.
  - Migrasi satu kali dari SharedPreferences lama `far_fajr_home_tracker` (key `tracker_<tanggal>`) ke DataStore, lalu key lama dihapus dan ditandai `migrated_to_datastore`.
- `FarFajrApp` membuat `WorshipTrackerRepository`, mengumpulkan `entries`, meneruskan ke `HomeScreen` (`trackedPrayers`, `onToggleTrackedPrayer`), menyertakan tracker di backup/restore (`BackupCodec.encode(..., trackerEntries)`, `replaceAll(payload.tracker)` saat restore penuh), dan aksi `clearPrayerTracker` lewat `AppOverlayActions`.
- `HomeScreen`:
  - Tracker reaktif dari DataStore, tanggal mengikuti `dateFollowsPhoneZone` (sama dengan label Hijriah), bukan lagi tanggal zona lokasi.
  - `activePrayer` tidak lagi jatuh ke Fajr sebelum waktunya → sebelum Subuh kartu berjudul "Catat sholat hari ini" dan tidak menanyakan "Sudah sholat Subuh?".
  - `HeroPrayerKeys` diganti `ObligatoryPrayerKeys`; label Jumat konsisten via `prayerLabel`.
- `SettingsDataPage` + `SettingsScreen` + `SettingsInfoPages`: baris **"Hapus catatan sholat harian…"** dengan dialog konfirmasi; teks cadangan & privasi diperbarui (semua data di DataStore, cadangan mencakup catatan sholat).
- `SettingsLocationSection` memakai konstanta `GENERIC_LOCATION_CURRENT`; `FarFajrApp` memakai `isGenericLocationName()`.

### Receiver non-blocking
- `PrayerAlarmScheduler.rescheduleAll()` kini `suspend` dan memakai `SettingsRepository.current()` — tidak ada lagi `runBlocking` di scheduler.
- `AlarmRescheduleReceiver`: `goAsync()` + `CoroutineScope(Dispatchers.IO)` (sebelumnya jalan sinkron di main thread).
- `PrayerAlarmReceiver`: tetap `goAsync()`, seluruh pembacaan pengaturan + notifikasi + reschedule dipindah ke `Dispatchers.IO` (sebelumnya `runBlocking` di main thread), `pendingResult.finish()` di `finally`.
- `PrayerWidgetData.load` + `PrayerWidgetUpdater.updateAll/updateWidgets` kini `suspend` (memakai `SettingsRepository.current()`); `PrayerWidgetProvider` memanggilnya lewat coroutine `Dispatchers.IO`. Tidak ada lagi `runBlocking` di kode produksi.

### Perbaikan kompas
- `CompassProvider`: registrasi fallback accel+magnetometer kini mencatat status per sensor; bila magnetometer gagal setelah accel terdaftar, listener accel langsung di-unregister; fallback dicoba juga bila rotation vector gagal didaftarkan.
- `QiblaScreen`: mendeteksi flow sensor yang selesai tanpa data (`compassFailed`) dan menampilkan kartu **"Sensor kompas tidak dapat diakses"** + status banner tanpa sensor, bukan tertahan di "Menunggu data kompas…".

### Tanggal & loading state
- `FarFajrApp`: `calendarToday` kini state yang diperbarui otomatis saat tengah malam (delay dihitung sampai 00:00 berikutnya, di-reset saat zona tanggal berubah), sehingga Kalender tidak basi bila aplikasi dibiarkan terbuka melewati hari.
- `HomeScreen`: label Hijriah dihitung dari `displayToday` (zona ponsel bila opsi aktif / zona lokasi bila tidak) dan di-`remember` per tanggal → tidak basi saat tengah malam zona ponsel berbeda dari zona lokasi.
- `FarFajrApp`: konten tab/overlay baru dirender setelah `loadedSettings != null`; sebelumnya sempat tampil `UserSettings()` default Jakarta sebelum DataStore memuat pengaturan.

---

## 2. Bukti verifikasi

- `:app:assembleDebug --no-daemon` → `BUILD SUCCESSFUL`; APK final `23.023.891` byte (21 Des 2026 16:23). Smoke test di bawah dijalankan pada build 16:18 (`23.024.109` byte); rebuild final hanya mengubah widget menjadi `suspend` + menghapus helper tak terpakai.
- Smoke test emulator x86_64 API 36 (headless SwiftShader, 540×1200 @ 210 dpi):
  - Beranda baru tampil setelah pengaturan dimuat; menampilkan "Sudah sholat Ashar?" · "0/5 waktu sholat tercatat hari ini".
  - Ketuk tombol tracker → "1/5 waktu sholat tercatat hari ini"; **force-stop + buka ulang** → tetap "1/5" (persistensi DataStore `far_fajr_worship` berhasil).
  - Pengaturan → Data: baris "Hapus catatan sholat harian…" tampil; dialog konfirmasi "Hapus catatan sholat harian?"; setelah konfirmasi dan kembali ke Beranda → "0/5" (hapus dari Data berhasil).
  - Overlay Kiblat: tampil "Arah Kiblat · Putar ponsel ke kiri 65° · Arah ponsel 0°" — flow sensor rotation vector berjalan normal.
  - Tidak ada `FATAL EXCEPTION` di logcat selama seluruh alur.
- Rust tidak diubah pada tahap ini (tetap 40 test lulus, `fmt`/`clippy` bersih dari Tahap 1).
- APK belum dipasang ke HP fisik (tidak terhubung); uji widget/alarm real-time di HP tetap menjadi pekerjaan verifikasi manual.

---

## 3. Belum dikerjakan (Tahap 3)

- Unit test JVM + CI (codec round-trip, `SettingsDraft`, formatter, mapper, snapshot widget, `WorshipTrackerRepository`), termasuk uji khusus `BackupCodec` dengan field `tracker`.
- State holder/ViewModel + `rememberSaveable` untuk navigasi/overlay.
- Hardening backup (batas ukuran file/string, validasi koordinat), lifecycle `SholawatCatalog`, token bayangan (`Color.Black` alpha).
- Verifikasi runtime widget & alarm setelah refaktor mapper/tracker di HP fisik.
