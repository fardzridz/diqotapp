# Status Fase 1A — Lokasi & Pengaturan Waktu Sholat

**Tanggal:** 19 Desember 2026  
**Status:** selesai untuk scope Fase 1A (kecuali validasi ahli & pengujian GPS di perangkat fisik).

---

## 1. Yang sudah selesai

### Rust core

- `TimeStandard` baru: `LocalCivil`, `Istiwak`, `Ghurubiyah`.
- `PrayerTime` memiliki jam sipil (`local_hhmm/ss`) dan jam tampilan (`display_hhmm/ss`).
- `PrayerSchedule` memiliki `time_standard` dan `display_offset_seconds`.
- Export UniFFI baru: `compute_prayer_schedule_with_standard(...)`; fungsi lama tetap kompatibel.
- **14 test lulus** (11 prayer-engine + 3 bindings):
  - termasuk Istiwak (zawal = 12:00), Ghurubiyah (sunset dasar = 12:00), dan golden solar reference Jakarta Desember 2026 dari timeanddate.com (toleransi 90 detik).
- Lihat `docs/product/prayer-validation-plan.md` untuk batas validasi: **Fajr/Isya fikih belum divalidasi ahli**.

### Android — modul baru

- **`:core:preferences`**
  - Model `UserSettings`, `LocationSettings`, `PrayerCalculationSettings`, `PrayerIhtiyatiSettings`, `PrayerTimeFormat`, `PrayerTimeStandard`.
  - Preset metode: Indonesia 20°/18° (umum), MWL 18°/17°, ISNA 15°/15°, Mesir 19,5°/17,5°, Karachi 18°/18°, Kustom.
  - Persistensi **DataStore Preferences** (`far_fajr_settings`).
- **`:platform:location`**
  - `DeviceLocationProvider` berbasis `LocationManager` (GPS/Network), izin fine/coarse, timeout 8 detik, fallback last-known.
- **`:feature:settings`**
  - Layar Pengaturan lengkap:
    - Lokasi: ringkasan, tombol **Gunakan lokasi GPS** (izin runtime), form lokasi manual (nama, lintang, bujur, ketinggian, zona waktu) dengan validasi.
    - Metode & parameter: preset, Fajr/Isya/Maghrib/Ashar, Imsak/Dhuha interval, koreksi ketinggian, ihtiyati per 8 waktu.
    - Tampilan waktu: format 12/24 jam, standar Waktu Setempat / Istiwak (WIS) / Ghurubiyah.
    - Tombol simpan dengan pesan sukses/error.
- **`:feature:home`** diperbarui:
  - Membaca `UserSettings` dari DataStore.
  - Memanggil Rust dengan konfigurasi & standar terpilih.
  - Jam header, countdown, detail berikutnya, dan timeline mengikuti format/standar.
  - Tombol **Atur** membuka Pengaturan.
- **App**: wiring `SettingsRepository` + navigasi Home ↔ Settings + BackHandler.
- Manifest: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, feature GPS `required=false`.

---

## 2. Bukti runtime (emulator x86_64 API 36)

- Default (Waktu Setempat, 24 jam): Imsak 03:59, Subuh 04:11, Terbit 05:34, Dhuha 05:49, Dzuhur 11:51, Ashar 15:18, Maghrib 18:06, Isya 19:22 (19 Des 2026).
- Setelah memilih **Istiwak (WIS)** dan simpan:
  - Dzuhur 12:02, Ashar 15:29, Maghrib 18:16, Isya 19:32.
  - Jam header ikut berubah ke WIS.
- Setelah memilih **Ghurubiyah + 12 jam** dan simpan:
  - Maghrib 12:02 PM, Ashar 9:14 AM, Isya 1:17 PM; format 12 jam diterapkan.
- DataStore bertahan setelah aplikasi ditutup dan dibuka kembali.
- Screenshot:
  - `docs/design/preview/settings-fase1a-dark.png`
  - `docs/design/preview/home-fase1a-ghurubiyah-12h.png`

---

## 3. Belum diuji / batasan

- Tombol GPS & alur izin sudah diimplementasikan, tetapi belum diuji dengan fix GPS nyata di perangkat fisik.
- Reverse geocoding nama lokasi belum ada (GPS memakai label “Lokasi saat ini”).
- Onboarding lokasi pertama kali belum dibuat; default awal Jakarta.
- Zona waktu GPS memakai `TimeZone.getDefault().id`; perlu fallback/manual jika perangkat mengembalikan ID non-IANA.
- Golden test fikih resmi & validasi ahli falak belum selesai; semua preset masih pembanding.
- Konvensi Ghurubiyah (sunset dasar = 12:00) masih asumsi yang perlu dikonfirmasi ahli.
- Font masih fallback sistem.
- Belum ada notifikasi/adzan/exact alarm.

---

## 4. Berikutnya

1. Validasi parameter & kumpulkan data referensi (lihat `prayer-validation-plan.md`).
2. Lanjut **Fase 1B/1C**: notifikasi/adzan, exact alarm, reschedule boot/timezone, diagnostik izin.
3. Setelah itu kalender Hijriyah & Buku Sholawat reader.
