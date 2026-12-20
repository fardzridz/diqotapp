# Status Fase 1C — Notifikasi, Alarm Exact, Reschedule & Diagnostik

**Tanggal:** 19 Desember 2026  
**Status:** infrastruktur notifikasi & alarm selesai; suara adzan masih placeholder (aset resmi belum dibundel).

---

## 1. Yang sudah selesai

### `:core:preferences`
- Model `PrayerNotificationSettings` untuk 6 waktu: **Imsak, Subuh, Dzuhur, Ashar, Maghrib, Isya**.
- Mode per waktu: **Mati → Senyap → Getar → Suara** (`PrayerNotificationMode`).
- Default: Fajr/Dhuhr/Asr/Maghrib/Isha = **Suara**; Imsak = **Mati**.
- Persistensi DataStore untuk semua mode notifikasi.

### `:platform:notification`
- Tiga notification channel:
  - `adzan_sound_v1` — importance HIGH, sound alarm sistem (`alarm_alert`, AudioAttributes USAGE_ALARM). **Placeholder**, bukan rekaman adzan resmi.
  - `adzan_vibrate_v1` — importance HIGH, sound null, pola getar.
  - `adzan_silent_v1` — importance DEFAULT, tanpa suara/getar.
- `AdzanNotifier`:
  - Menampilkan notifikasi waktu sholat dengan ikon kecil kustom.
  - Aksi **Hentikan** + swipe/delete intent untuk menutup notifikasi.
  - Content intent membuka aplikasi.
  - Cek izin `POST_NOTIFICATIONS` + status notifikasi aplikasi sebelum notify.
  - `showTestNotification()` untuk tes.
- `AdzanActionReceiver` (exported=false) menangani aksi stop.

### `:platform:alarm`
- `PrayerAlarmScheduler`:
  - Membaca `UserSettings` dari DataStore.
  - Menghitung jadwal hari ini & besok via Rust core (UniFFI).
  - Menjadwalkan satu exact alarm per waktu yang aktif (`AlarmManager.setExactAndAllowWhileIdle`, `RTC_WAKEUP`).
  - Fallback `setAndAllowWhileIdle` bila izin exact alarm belum ada (Android 12+).
  - Membatalkan alarm lama sebelum menjadwalkan ulang.
- `PrayerAlarmReceiver` (exported=false):
  - Menampilkan notifikasi sesuai mode & label (Jumat untuk Dzuhur).
  - Guard alarm basi (>15 menit diabaikan).
  - Reschedule semua alarm setelah berbunyi.
- `AlarmRescheduleReceiver` (exported=false) untuk:
  - `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`, `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
- Reschedule otomatis dipanggil saat aplikasi mulai dan setiap pengaturan disimpan (lokasi, parameter, notifikasi).

### Android UI & manifest
- `SettingsScreen`:
  - Bagian **Notifikasi & adzan**: mode per waktu (tap untuk ganti), info jumlah waktu aktif, pesan tersimpan.
  - Bagian **Izin & diagnostik**:
    - Status notifikasi + tombol izin (`POST_NOTIFICATIONS` runtime Android 13+).
    - Status alarm exact + tombol buka pengaturan `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`.
    - Status optimasi baterai + tombol pengaturan baterai.
    - Tombol **Tes notifikasi adzan**.
    - Tombol **Periksa ulang** & **Info aplikasi**.
- Manifest menambahkan:
  - `POST_NOTIFICATIONS`
  - `SCHEDULE_EXACT_ALARM`
  - `RECEIVE_BOOT_COMPLETED`
  - `VIBRATE`
- Wiring `FarFajrApp`:
  - Menyimpan perubahan notifikasi ke DataStore + reschedule alarm.
  - Reschedule saat startup.

---

## 2. Bukti runtime (emulator x86_64 API 36, 19 Des 2026)

- Build `:app:assembleDebug` sukses.
- Izin diberikan via ADB untuk pengujian: `POST_NOTIFICATIONS` granted, `SCHEDULE_EXACT_ALARM` appop allow.
- Setelah aplikasi dibuka dengan pengaturan default, `dumpsys alarm` menunjukkan 5 exact alarm terdaftar:
  - Ashar 15:18:50
  - Maghrib 18:06:27
  - Isya 19:22:20
  - Subuh besok 04:12:11
  - Dzuhur besok 11:52:03
  - Semua `exactAllowReason=permission`.
- `dumpsys notification` mengonfirmasi channel `adzan_sound_v1` memakai `content://settings/system/alarm_alert`, `USAGE_ALARM`, satu aksi “Hentikan”.
- Tombol **Tes notifikasi adzan** berhasil memposting notifikasi id `1099`; muncul di shade dengan aksi “Hentikan”.
- Diagnostik UI menampilkan:
  - Notifikasi: Diizinkan
  - Alarm exact: Diizinkan
  - Optimasi baterai: Dioptimalkan — OEM dapat menunda alarm
- `AlarmRescheduleReceiver` terdaftar di package manager untuk `BOOT_COMPLETED` dll. Setelah `adb reboot`, broadcast tercatat masuk antrean sistem (`PENDING OFFLOAD ... AlarmRescheduleReceiver`), tetapi verifikasi bahwa alarm benar-benar terjadwal ulang setelah reboot belum tuntas karena emulator lambat/SystemUI ANR.
- Screenshot:
  - `docs/design/preview/settings-fase1c-notifications.png`
  - `docs/design/preview/notification-fase1c-test.png`

---

## 3. Batasan & yang belum selesai

- **Suara adzan masih placeholder** memakai alarm sistem. Belum ada aset rekaman adzan/tarhim berlisensi.
- Belum ada pemilihan muadzin, volume aplikasi, tarhim sebelum imsak, atau dialog stop mengapung.
- Aksi “Hentikan” menutup notifikasi; belum ada playback audio panjang/foreground service untuk menghentikan rekaman adzan.
- Belum ada uji alarm benar-benar berbunyi pada waktu sholat (baru tes notifikasi & inspeksi jadwal AlarmManager).
- Uji perangkat fisik/OEM (Samsung, Xiaomi, Oppo, vivo, dll) belum dilakukan.
- Boot/timezone reschedule sudah diimplementasikan, tetapi verifikasi reboot di emulator belum tuntas.
- Belum ada diagnostik riwayat error atau panduan auto-start per OEM di dalam aplikasi (baru teks panduan umum).

---

## 4. Berikutnya

1. Siapkan aset audio adzan/tarhim berlisensi + `MediaPlayer`/foreground service & dialog stop (jika aset sudah tersedia).
2. Uji alarm nyata di perangkat fisik/OEM, termasuk layar mati, Doze, reboot, perubahan zona waktu.
3. Lanjut fitur MVP berikutnya: kalender Hijriyah & Buku Sholawat reader atau validasi parameter ahli.
