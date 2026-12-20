# Status Fase 0 — fondasi & vertical slice

**Tanggal:** 18 Desember 2026  
**Status:** selesai untuk scope kecil POC; siap masuk Fase 1A.

---

## 1. Yang sudah selesai

### Rust core

- Workspace `rust-core` dengan crate:
  - `far-fajr-domain` — tipe domain & error.
  - `far-fajr-prayer-engine` — mesin waktu sholat.
  - `far-fajr-bindings` — facade UniFFI.
  - `calendar-engine`, `qibla-engine`, `time-engine`, `sholawat-engine` — placeholder untuk fase berikutnya.
- `prayer-engine` menghitung:
  - Imsak, Subuh, Terbit, Dhuha, Dzuhur, Ashar, Maghrib, Isya.
  - Timezone IANA via `chrono-tz`.
  - Parameter Fajr/Isya/Maghrib, faktor Ashar, ihtiyati per waktu, koreksi ketinggian.
  - Error terstruktur untuk input tidak valid dan high-latitude.
- Unit test:
  - 7 test `prayer-engine` + 2 test bindings = **9 test lulus**.
  - Mencakup urutan waktu, rentang wajar Jakarta, ihtiyati, ketinggian, Ashar Hanafi/Shafi, high-latitude, input invalid.
- **Golden test dengan data referensi ahli masih pending**; test saat ini adalah regression/plausibility awal.

### UniFFI & native Android

- Bindings Kotlin di-generate dari library host (`uniffi-bindgen`).
- Library native dibangun untuk:
  - `arm64-v8a`
  - `armeabi-v7a`
  - `x86_64`
- API yang diekspor: `defaultPrayerParams()` dan `computePrayerSchedule(...)`.
- Error Rust dipetakan ke exception Kotlin (`InvalidInput`, `Unsupported`).

### Android

- Project Gradle multi-module:
  - `:app`
  - `:core:designsystem`
  - `:core:nativebridge`
  - `:feature:home`
- Compose theme “Monochrome Dawn” (near-black/off-white + `#B9D849`) dengan token warna, spacing, radius, typography fallback, dan motion constants.
- Beranda POC:
  - Lokasi hardcoded Jakarta.
  - Tanggal Indonesia + pasaran belum (pasaran menyusul).
  - Countdown ke sholat berikutnya (termasuk besok Subuh).
  - Timeline 8 waktu; label Jumat untuk Dzuhur.
  - Memakai hasil Rust via UniFFI, bukan data hardcoded.
- APK debug berhasil dibangun dan dijalankan di emulator x86_64 API 36.
- Screenshot: `docs/design/preview/home-poc-light.png` dan `home-poc-dark.png`.

---

## 2. Cara build

```powershell
cd far-fajr-app/rust-core
cargo test --workspace

cd ..
powershell -ExecutionPolicy Bypass -File scripts/generate-uniffi-bindings.ps1
powershell -ExecutionPolicy Bypass -File scripts/build-rust-android.ps1
powershell -ExecutionPolicy Bypass -File scripts/build-android.ps1

adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n id.farfajr.app/.MainActivity
```

Prasyarat: Rust + target Android, cargo-ndk, Android SDK/NDK, JDK 21 (Android Studio JBR).

---

## 3. Nilai POC Jakarta (18 Des 2026)

Hasil engine pada emulator:

| Waktu | Jam |
|---|---|
| Imsak | 03:59 |
| Subuh | 04:11 |
| Terbit | 05:34 |
| Dhuha | 05:49 |
| Jumat/Dzuhur | 11:51 |
| Ashar | 15:18 |
| Maghrib | 18:05 |
| Isya | 19:21 |

Parameter: `far-fajr-poc`, Fajr -20°, Isya -18°, Maghrib 0,8°, Ashar 1×, ihtiyati 2 menit untuk Fajr/Dzuhur/Ashar/Maghrib/Isya, koreksi ketinggian aktif.

**Nilai ini belum diverifikasi sebagai jadwal resmi.** Fungsinya membuktikan pipeline, bukan menggantikan validasi ahli falak.

---

## 4. Batasan POC

- Lokasi masih hardcoded; belum GPS/manual.
- Belum ada pengaturan metode/parameter di UI.
- Belum ada notifikasi, adzan, exact alarm, atau reschedule boot.
- Belum ada kalender Hijriyah, Buku Sholawat, kiblat, tasbih, atau widget.
- Font masih fallback sistem; Plus Jakarta Sans/Amiri/Noto Naskh Arabic belum dibundel.
- UI baru satu layar; belum ada navigasi.
- Belum ada Room/DataStore/Hilt; sengaja ditunda sampai fitur membutuhkannya.
- Runtime baru diuji di emulator, belum di perangkat fisik/OEM.

---

## 5. Fase 1A berikutnya

1. Input lokasi manual + GPS permission.
2. Pengaturan metode/parameter + ringkasan metode.
3. Golden test dengan data referensi yang disepakati.
4. Pengaturan format 12/24 jam & standar waktu (WIB/Istiwak/Ghurubiyah).
5. Baru masuk notifikasi/adzan & exact alarm.
